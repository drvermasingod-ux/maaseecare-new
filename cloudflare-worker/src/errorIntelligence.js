const MAX_EVENT_BYTES = 12_000;
const ALLOWED_MODULES = new Set(["LOGIN", "SIGNUP", "PAYMENT", "REPORT_UPLOAD", "IMAGE_UPLOAD", "AI_CHAT", "BABY_VOICE", "OTHER"]);
const ALLOWED_SEVERITIES = new Set(["LOW", "MEDIUM", "HIGH", "CRITICAL"]);

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store" },
  });
}

function cleanText(value, max = 500) {
  return String(value ?? "")
    .replace(/(password|otp|token|authorization|cookie|secret)\s*[:=]\s*[^\s,;]+/gi, "$1=[REDACTED]")
    .replace(/[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/gi, "[EMAIL]")
    .replace(/\+?\d[\d\s().-]{7,}\d/g, "[PHONE]")
    .replace(/[\r\n\t]+/g, " ")
    .slice(0, max);
}

async function fingerprint(moduleName, code, message) {
  const raw = new TextEncoder().encode([moduleName, code, message].join("|").toLowerCase());
  const digest = await crypto.subtle.digest("SHA-256", raw);
  return Array.from(new Uint8Array(digest)).map((v) => v.toString(16).padStart(2, "0")).join("");
}

function dbReady(env) {
  return Boolean(env?.DB && typeof env.DB.prepare === "function");
}

async function adminAuth(request, env, helpers, permission) {
  const result = await helpers.authenticateAdminRequest(request, env, helpers, permission);
  if (!result?.ok) return { response: json({ error: result?.error || "Admin authorization required" }, result?.status || 401) };
  return { staff: result.staff };
}

export async function handleErrorIntelligenceRoutes(request, url, env, helpers) {
  const path = url.pathname;

  if (path === "/api/app/diagnostics/events" && request.method === "POST") {
    if (!dbReady(env)) return json({ error: "Diagnostics storage is not configured" }, 503);
    const contentLength = Number(request.headers.get("content-length") || 0);
    if (contentLength > MAX_EVENT_BYTES) return json({ error: "Event payload too large" }, 413);
    const client = await helpers.validateClientToken(request.headers.get("Authorization") || "", env);
    if (!client?.valid || !client.uid) return json({ error: "Valid client session required" }, 401);

    const raw = await request.text();
    if (raw.length > MAX_EVENT_BYTES) return json({ error: "Event payload too large" }, 413);
    let body;
    try { body = JSON.parse(raw); } catch { return json({ error: "Invalid JSON" }, 400); }
    if (body?.diagnosticsConsent !== true) return json({ error: "Diagnostics consent required" }, 403);

    const moduleName = String(body.module || "OTHER").toUpperCase();
    if (!ALLOWED_MODULES.has(moduleName)) return json({ error: "Unsupported module" }, 400);
    const code = cleanText(body.errorCode || "UNCLASSIFIED", 80);
    const message = cleanText(body.message || "Client reported an error", 400);
    const level = String(body.severity || "MEDIUM").toUpperCase();
    const severity = ALLOWED_SEVERITIES.has(level) ? level : "MEDIUM";
    const appVersion = cleanText(body.appVersion || "unknown", 40);
    const buildNumber = cleanText(body.buildNumber || "unknown", 40);
    const stack = String(body.stack || "").split(/\\r?\\n/).filter((line) => /^\\s*at\\s+[\\w.$<>]+\\s*\\([^)]*:\\d+(?::\\d+)?\\)\\s*$/.test(line)).slice(0, 20).join("\\n").slice(0, 2_000);
    const id = crypto.randomUUID();
    const key = await fingerprint(moduleName, code, message);
    const now = new Date().toISOString();
    const clientId = cleanText(client.uid, 128);
    const emailHint = String(client.email || "").trim().toLowerCase();
    const maskedEmail = emailHint ? emailHint.replace(/^(.).+(@.*)$/, "$1***$2").slice(0, 120) : null;

    await env.DB.prepare(
      `INSERT INTO error_incidents
       (id, fingerprint, module, error_code, message, severity, status, first_seen_at, last_seen_at, occurrence_count, affected_client_count, app_version, build_number, sample_stack, last_client_id, last_client_email_masked)
       VALUES (?, ?, ?, ?, ?, ?, 'NEW', ?, ?, 1, 1, ?, ?, ?, ?, ?)
       ON CONFLICT(fingerprint) DO UPDATE SET
         last_seen_at = excluded.last_seen_at,
         occurrence_count = error_incidents.occurrence_count + 1,
         severity = CASE WHEN excluded.severity = 'CRITICAL' THEN 'CRITICAL' WHEN excluded.severity = 'HIGH' AND error_incidents.severity NOT IN ('CRITICAL') THEN 'HIGH' ELSE error_incidents.severity END,
         last_client_id = excluded.last_client_id,
         last_client_email_masked = excluded.last_client_email_masked`
    ).bind(id, key, moduleName, code, message, severity, now, now, appVersion, buildNumber, stack, clientId, maskedEmail).run();

    const incident = await env.DB.prepare("SELECT id FROM error_incidents WHERE fingerprint = ?").bind(key).first();
    await env.DB.prepare(
      "INSERT INTO error_event_occurrences (id, incident_id, client_id, app_version, build_number, occurred_at) VALUES (?, ?, ?, ?, ?, ?)"
    ).bind(crypto.randomUUID(), incident.id, clientId, appVersion, buildNumber, now).run();
    await env.DB.prepare(
      "UPDATE error_incidents SET affected_client_count = (SELECT COUNT(DISTINCT client_id) FROM error_event_occurrences WHERE incident_id = ?) WHERE id = ?"
    ).bind(incident.id, incident.id).run();

    return json({ ok: true, accepted: true, incidentId: incident.id, fingerprint: key });
  }

  if (!path.startsWith("/api/admin/error-intelligence/")) return null;
  if (!dbReady(env)) return json({ error: "Diagnostics storage is not configured" }, 503);

  if (request.method === "GET" && path === "/api/admin/error-intelligence/incidents") {
    const auth = await adminAuth(request, env, helpers, "view_error_intelligence");
    if (auth.response) return auth.response;
    const status = cleanText(url.searchParams.get("status") || "", 40).toUpperCase();
    const limit = Math.min(100, Math.max(1, Number(url.searchParams.get("limit") || 50)));
    const rows = status
      ? await env.DB.prepare("SELECT id, fingerprint, module, error_code, message, severity, status, first_seen_at, last_seen_at, occurrence_count, affected_client_count, app_version, build_number FROM error_incidents WHERE status = ? ORDER BY last_seen_at DESC LIMIT ?").bind(status, limit).all()
      : await env.DB.prepare("SELECT id, fingerprint, module, error_code, message, severity, status, first_seen_at, last_seen_at, occurrence_count, affected_client_count, app_version, build_number FROM error_incidents ORDER BY last_seen_at DESC LIMIT ?").bind(limit).all();
    return json({ ok: true, incidents: rows.results || [] });
  }

  const detailMatch = path.match(/^\/api\/admin\/error-intelligence\/incidents\/([0-9a-f-]{36})$/i);
  if (request.method === "GET" && detailMatch) {
    const auth = await adminAuth(request, env, helpers, "view_error_intelligence");
    if (auth.response) return auth.response;
    const incident = await env.DB.prepare("SELECT * FROM error_incidents WHERE id = ?").bind(detailMatch[1]).first();
    if (!incident) return json({ error: "Incident not found" }, 404);
    const proposals = await env.DB.prepare("SELECT id, incident_id, version, summary, proposed_change, impact_json, proposal_hash, status, created_at FROM error_fix_proposals WHERE incident_id = ? ORDER BY created_at DESC").bind(incident.id).all();
    const occurrences = await env.DB.prepare("SELECT app_version, build_number, occurred_at FROM error_event_occurrences WHERE incident_id = ? ORDER BY occurred_at DESC LIMIT 100").bind(incident.id).all();
    return json({ ok: true, incident, proposals: proposals.results || [], recentOccurrences: occurrences.results || [] });
  }

  const proposalCreate = path.match(/^\/api\/admin\/error-intelligence\/incidents\/([0-9a-f-]{36})\/proposals$/i);
  if (request.method === "POST" && proposalCreate) {
    const auth = await adminAuth(request, env, helpers, "manage_error_proposals");
    if (auth.response) return auth.response;
    const body = await request.json().catch(() => null);
    if (!body || !String(body.summary || "").trim() || !String(body.proposedChange || "").trim()) return json({ error: "Summary and proposed change are required" }, 400);
    const incident = await env.DB.prepare("SELECT id FROM error_incidents WHERE id = ?").bind(proposalCreate[1]).first();
    if (!incident) return json({ error: "Incident not found" }, 404);
    const proposalId = crypto.randomUUID();
    const summary = cleanText(body.summary, 500);
    const proposedChange = cleanText(body.proposedChange, 4_000);
    const impact = {
      measuredAffectedClients: Math.max(0, Number(body.impact?.measuredAffectedClients || 0)),
      likelyProtectedEstimate: Math.max(0, Number(body.impact?.likelyProtectedEstimate || 0)),
      regressionExposureEstimate: Math.max(0, Number(body.impact?.regressionExposureEstimate || 0)),
      assumptions: cleanText(body.impact?.assumptions || "Not assessed", 800),
    };
    const proposalHash = await fingerprint("PROPOSAL", proposalId, JSON.stringify({ summary, proposedChange, impact }));
    const now = new Date().toISOString();
    await env.DB.prepare(
      "INSERT INTO error_fix_proposals (id, incident_id, version, summary, proposed_change, impact_json, proposal_hash, status, created_by, created_at) VALUES (?, ?, 1, ?, ?, ?, ?, 'AWAITING_ADMIN_APPROVAL', ?, ?)"
    ).bind(proposalId, incident.id, summary, proposedChange, JSON.stringify(impact), proposalHash, auth.staff.email || auth.staff.id, now).run();
    await env.DB.prepare("UPDATE error_incidents SET status = 'AWAITING_ADMIN_APPROVAL' WHERE id = ?").bind(incident.id).run();
    await env.DB.prepare(
      "INSERT INTO error_intelligence_audit (id, entity_type, entity_id, action, actor_id, actor_email, detail_json, created_at) VALUES (?, 'PROPOSAL', ?, 'PROPOSAL_CREATED', ?, ?, ?, ?)"
    ).bind(crypto.randomUUID(), proposalId, auth.staff.id, auth.staff.email || "", JSON.stringify({ proposalHash }), now).run();
    return json({ ok: true, proposalId, proposalHash, status: "AWAITING_ADMIN_APPROVAL" }, 201);
  }

  const decisionMatch = path.match(/^\/api\/admin\/error-intelligence\/proposals\/([0-9a-f-]{36})\/decision$/i);
  if (request.method === "POST" && decisionMatch) {
    const auth = await adminAuth(request, env, helpers, "approve_error_fixes");
    if (auth.response) return auth.response;
    const body = await request.json().catch(() => null);
    const decision = String(body?.decision || "").toUpperCase();
    const reason = cleanText(body?.reason || "", 1_000);
    if (!["APPROVE", "REJECT"].includes(decision) || !reason) return json({ error: "Decision and mandatory admin reason are required" }, 400);
    const proposal = await env.DB.prepare("SELECT * FROM error_fix_proposals WHERE id = ?").bind(decisionMatch[1]).first();
    if (!proposal) return json({ error: "Proposal not found" }, 404);
    if (proposal.status !== "AWAITING_ADMIN_APPROVAL") return json({ error: "Proposal is no longer awaiting approval" }, 409);
    const now = new Date().toISOString();
    const nextStatus = decision === "APPROVE" ? "APPROVED_AWAITING_TESTS" : "REJECTED";
    await env.DB.prepare("UPDATE error_fix_proposals SET status = ?, decided_by = ?, decision_reason = ?, decided_at = ? WHERE id = ? AND status = 'AWAITING_ADMIN_APPROVAL'").bind(nextStatus, auth.staff.id, reason, now, proposal.id).run();
    await env.DB.prepare("UPDATE error_incidents SET status = ? WHERE id = ?").bind(decision === "APPROVE" ? "FIX_APPROVED_TESTS_PENDING" : "REJECTED", proposal.incident_id).run();
    await env.DB.prepare(
      "INSERT INTO error_intelligence_audit (id, entity_type, entity_id, action, actor_id, actor_email, detail_json, created_at) VALUES (?, 'PROPOSAL', ?, ?, ?, ?, ?, ?)"
    ).bind(crypto.randomUUID(), proposal.id, decision, auth.staff.id, auth.staff.email || "", JSON.stringify({ proposalHash: proposal.proposal_hash, reason, productionChanged: false }), now).run();
    return json({ ok: true, proposalId: proposal.id, status: nextStatus, productionChanged: false, nextStep: decision === "APPROVE" ? "Run isolated tests and staging verification; production release requires a separate gated deployment approval." : "Rejected proposal; no production change." });
  }

  return json({ error: "Error Intelligence route not found" }, 404);
}
