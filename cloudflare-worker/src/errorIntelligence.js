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

function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, (char) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  })[char]);
}

async function sendAdminErrorEmail(env, incident) {
  const to = String(env.ERROR_INTELLIGENCE_ALERT_EMAIL || env.ADMIN_EMAIL || "").trim();
  if (!to) return { status: "NOT_CONFIGURED", provider: null };
  const subject = "Maa See Care Error Alert: " + incident.severity + " · " + incident.module;
  const html = '<div style="font-family:Arial,sans-serif;max-width:640px;margin:auto;padding:24px">' +
    '<h2>Maa See Care — Error Intelligence Alert</h2>' +
    '<p><b>Incident:</b> ' + escapeHtml(incident.id) + '</p>' +
    '<p><b>Module:</b> ' + escapeHtml(incident.module) + ' · <b>Severity:</b> ' + escapeHtml(incident.severity) + '</p>' +
    '<p><b>Error:</b> ' + escapeHtml(incident.error_code) + '</p>' +
    '<p>' + escapeHtml(incident.message) + '</p>' +
    '<p><b>Occurrences:</b> ' + Number(incident.occurrence_count || 1) + ' · <b>Affected clients:</b> ' + Number(incident.affected_client_count || 1) + '</p>' +
    '<p>Every fix requires Admin approval. This alert does not deploy or change production.</p></div>';
  if (env.RESEND_API_KEY) {
    const response = await fetch("https://api.resend.com/emails", {
      method: "POST",
      headers: { Authorization: "Bearer " + env.RESEND_API_KEY.trim(), "Content-Type": "application/json" },
      body: JSON.stringify({ from: env.AUTH_EMAIL_FROM || "Maa See Care <onboarding@resend.dev>", to: [to], subject, html }),
    });
    if (!response.ok) throw new Error("Resend alert delivery failed: HTTP " + response.status);
    return { status: "SENT", provider: "RESEND" };
  }
  if (env.BREVO_API_KEY) {
    const senderEmail = String(env.AUTH_EMAIL_FROM || "noreply@maaseecare.app").replace(/.*<|>|$/g, "").trim() || "noreply@maaseecare.app";
    const response = await fetch("https://api.brevo.com/v3/smtp/email", {
      method: "POST",
      headers: { "api-key": env.BREVO_API_KEY.trim(), "Content-Type": "application/json" },
      body: JSON.stringify({ sender: { name: "Maa See Care", email: senderEmail }, to: [{ email: to }], subject, htmlContent: html }),
    });
    if (!response.ok) throw new Error("Brevo alert delivery failed: HTTP " + response.status);
    return { status: "SENT", provider: "BREVO" };
  }
  return { status: "NOT_CONFIGURED", provider: null };
}

function parseSourceLocation(stack) {
  const frames = String(stack || "").split(/\r?\n/);
  for (const frame of frames) {
    const match = frame.match(/\(([^():]+\.(?:kt|java|js|ts|tsx|jsx)):(\d+)(?::\d+)?\)/i);
    if (match) return { sourceFile: match[1].slice(-180), sourceLine: Number(match[2]) };
  }
  return { sourceFile: null, sourceLine: null };
}

export async function handleErrorIntelligenceRoutes(request, url, env, helpers) {
  const path = url.pathname;


  if (path === "/api/app/diagnostics/consent" && request.method === "POST") {
    if (!dbReady(env)) return json({ error: "Diagnostics storage is not configured" }, 503);
    const client = await helpers.validateClientToken(request.headers.get("Authorization") || "", env);
    if (!client?.valid || !client.uid) return json({ error: "Valid client session required" }, 401);
    const body = await request.json().catch(() => null);
    if (typeof body?.enabled !== "boolean") return json({ error: "Consent state must be true or false" }, 400);
    await env.DB.prepare(
      "INSERT INTO error_diagnostics_consents (client_id, enabled, updated_at) VALUES (?, ?, ?) ON CONFLICT(client_id) DO UPDATE SET enabled = excluded.enabled, updated_at = excluded.updated_at"
    ).bind(cleanText(client.uid, 128), body.enabled ? 1 : 0, new Date().toISOString()).run();
    return json({ ok: true, diagnosticsConsent: body.enabled });
  }

  if (path === "/api/app/diagnostics/events" && request.method === "POST") {
    if (!dbReady(env)) return json({ error: "Diagnostics storage is not configured" }, 503);
    const contentLength = Number(request.headers.get("content-length") || 0);
    if (contentLength > MAX_EVENT_BYTES) return json({ error: "Event payload too large" }, 413);
    const client = await helpers.validateClientToken(request.headers.get("Authorization") || "", env);
    if (!client?.valid || !client.uid) return json({ error: "Valid client session required" }, 401);
    const consent = await env.DB.prepare("SELECT enabled FROM error_diagnostics_consents WHERE client_id = ?").bind(cleanText(client.uid, 128)).first();
    if (Number(consent?.enabled || 0) !== 1) return json({ error: "Server-side diagnostics consent is not enabled" }, 403);

    const raw = await request.text();
    if (raw.length > MAX_EVENT_BYTES) return json({ error: "Event payload too large" }, 413);
    let body;
    try { body = JSON.parse(raw); } catch { return json({ error: "Invalid JSON" }, 400); }
    if (body?.diagnosticsConsent !== true) return json({ error: "Diagnostics consent required" }, 403);
    if (String(body.clientUid || "") !== String(client.uid)) return json({ error: "Diagnostic event account mismatch" }, 403);

    const moduleName = String(body.module || "OTHER").toUpperCase();
    if (!ALLOWED_MODULES.has(moduleName)) return json({ error: "Unsupported module" }, 400);
    const code = cleanText(body.errorCode || "UNCLASSIFIED", 80);
    const message = cleanText(body.message || "Client reported an error", 400);
    const level = String(body.severity || "MEDIUM").toUpperCase();
    const severity = ALLOWED_SEVERITIES.has(level) ? level : "MEDIUM";
    const appVersion = cleanText(body.appVersion || "unknown", 40);
    const buildNumber = cleanText(body.buildNumber || "unknown", 40);
    const stack = String(body.stack || "").split(/\r?\n/).filter((line) => /^\s*at\s+[\w.$<>]+\s*\([^)]*:\d+(?::\d+)?\)\s*$/.test(line)).slice(0, 20).join("\n").slice(0, 2_000);
    const id = crypto.randomUUID();
    const key = await fingerprint(moduleName, code, message);
    const now = new Date().toISOString();
    const clientId = cleanText(client.uid, 128);
    const emailHint = String(client.email || "").trim().toLowerCase();
    const maskedEmail = emailHint ? emailHint.replace(/^(.).+(@.*)$/, "$1***$2").slice(0, 120) : null;

    const priorIncident = await env.DB.prepare("SELECT id FROM error_incidents WHERE fingerprint = ?").bind(key).first();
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

    const incident = await env.DB.prepare("SELECT * FROM error_incidents WHERE fingerprint = ?").bind(key).first();
    await env.DB.prepare(
      "INSERT INTO error_event_occurrences (id, incident_id, client_id, app_version, build_number, occurred_at) VALUES (?, ?, ?, ?, ?, ?)"
    ).bind(crypto.randomUUID(), incident.id, clientId, appVersion, buildNumber, now).run();
    await env.DB.prepare(
      "UPDATE error_incidents SET affected_client_count = (SELECT COUNT(DISTINCT client_id) FROM error_event_occurrences WHERE incident_id = ?) WHERE id = ?"
    ).bind(incident.id, incident.id).run();

    if (!priorIncident) {
      const notificationId = crypto.randomUUID();
      await env.DB.prepare("INSERT OR IGNORE INTO error_intelligence_notifications (id, incident_id, title, message, email_status, created_at) VALUES (?, ?, ?, ?, 'PENDING', ?)")
        .bind(notificationId, incident.id, "New " + severity + " " + moduleName + " incident", message, now).run();
      try {
        const delivery = await sendAdminErrorEmail(env, incident);
        await env.DB.prepare("UPDATE error_intelligence_notifications SET email_status = ?, email_provider = ?, email_sent_at = ? WHERE incident_id = ?")
          .bind(delivery.status, delivery.provider, delivery.status === "SENT" ? new Date().toISOString() : null, incident.id).run();
      } catch {
        await env.DB.prepare("UPDATE error_intelligence_notifications SET email_status = ? WHERE incident_id = ?")
          .bind("FAILED", incident.id).run();
      }
    }

    return json({ ok: true, accepted: true, incidentId: incident.id, fingerprint: key });
  }

  if (!path.startsWith("/api/admin/error-intelligence/")) return null;
  if (!dbReady(env)) return json({ error: "Diagnostics storage is not configured" }, 503);


  if (request.method === "GET" && path === "/api/admin/error-intelligence/notifications") {
    const auth = await adminAuth(request, env, helpers, "view_error_intelligence");
    if (auth.response) return auth.response;
    const rows = await env.DB.prepare(
      "SELECT id, incident_id, title, message, email_status, email_provider, created_at, email_sent_at, read_at FROM error_intelligence_notifications ORDER BY created_at DESC LIMIT 50"
    ).all();
    return json({ ok: true, notifications: rows.results || [] });
  }

  const analyzeMatch = path.match(/^\/api\/admin\/error-intelligence\/incidents\/([0-9a-f-]{36})\/analyze$/i);
  if (request.method === "POST" && analyzeMatch) {
    const auth = await adminAuth(request, env, helpers, "view_error_intelligence");
    if (auth.response) return auth.response;
    const incident = await env.DB.prepare("SELECT * FROM error_incidents WHERE id = ?").bind(analyzeMatch[1]).first();
    if (!incident) return json({ error: "Incident not found" }, 404);
    const location = parseSourceLocation(incident.sample_stack);
    if (!env.AI || typeof env.AI.run !== "function") {
      return json({ error: "AI diagnosis is not configured. Add a Cloudflare Workers AI binding named AI after staging review.", sourceLocation: location }, 503);
    }
    const prompt = [
      "You are the diagnostic assistant for the Maa See Care application.",
      "Analyze only the supplied sanitized technical error. Never infer patient or medical facts.",
      "Do not invent a source file or line number. The only observed source location is supplied separately.",
      "Return valid JSON with rootCause, suggestedFix, confidence (0-1), risk (LOW|MEDIUM|HIGH|CRITICAL), and validationSteps (array of short strings).",
      JSON.stringify({ module: incident.module, code: incident.error_code, message: incident.message, appVersion: incident.app_version, buildNumber: incident.build_number, sanitizedStack: incident.sample_stack, observedSourceLocation: location }),
    ].join("\n");
    try {
      const result = await env.AI.run("@cf/meta/llama-3.1-8b-instruct", {
        messages: [
          { role: "system", content: "Return JSON only. Technical evidence only. Clearly mark uncertainty." },
          { role: "user", content: prompt },
        ],
        max_tokens: 700,
      });
      const raw = String(result?.response || result?.result?.response || "");
      const match = raw.match(/\{[\s\S]*\}/);
      if (!match) throw new Error("AI response did not contain JSON.");
      const diagnosis = JSON.parse(match[0]);
      const rootCause = cleanText(diagnosis.rootCause || "Cause not determined", 1_000);
      const suggestedFix = cleanText(diagnosis.suggestedFix || "Manual investigation required", 2_000);
      const confidence = Math.max(0, Math.min(1, Number(diagnosis.confidence || 0)));
      const risk = ALLOWED_SEVERITIES.has(String(diagnosis.risk || "").toUpperCase()) ? String(diagnosis.risk).toUpperCase() : incident.severity;
      await env.DB.prepare(
        "UPDATE error_incidents SET root_cause = ?, suggested_fix = ?, source_file = ?, source_line = ?, diagnosis_confidence = ?, diagnosis_provider = 'CLOUDFLARE_WORKERS_AI', diagnosed_at = ? WHERE id = ?"
      ).bind(rootCause, suggestedFix, location.sourceFile, location.sourceLine, confidence, new Date().toISOString(), incident.id).run();
      return json({ ok: true, diagnosis: { rootCause, suggestedFix, confidence, risk, sourceFile: location.sourceFile, sourceLine: location.sourceLine, provider: "CLOUDFLARE_WORKERS_AI", validationSteps: Array.isArray(diagnosis.validationSteps) ? diagnosis.validationSteps.slice(0, 8).map((x) => cleanText(x, 240)) : [] } });
    } catch (error) {
      return json({ error: "AI diagnosis failed safely. No source or production change was made.", detail: cleanText(error?.message || "Unknown AI error", 300) }, 502);
    }
  }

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
