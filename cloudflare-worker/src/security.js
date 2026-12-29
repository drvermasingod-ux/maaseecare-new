/**
 * Maa See Care — Cloudflare Edge Cyber-Attack Shield, WAF, Rate Limiter, Turnstile & APK Integrity Module
 *
 * Layered Defenses:
 * 1. HTTP Security Headers & Non-Unsafe-Inline CSP on Web Portal & Hosted Auth/Checkout Pages
 * 2. Edge WAF inspecting query paths, headers, scanner User-Agents & JSON payloads (SQLi, XSS, JNDI, Traversal)
 * 3. Sliding-Window Rate Limiter per IP & route bucket (AUTH, PAYMENT, ADMIN, APP) with automatic temp IP jail
 * 4. Cloudflare Turnstile human-bot verification helper (`TURNSTILE_SECRET_KEY`)
 * 5. Android APK Signed Request Integrity & Anti-Replay Shield (`X-MSC-Timestamp`, `X-MSC-Nonce`, `X-MSC-Client-Digest`)
 */

const SCANNER_UA_REGEX = /(sqlmap|nikto|nmap|masscan|zgrab|gobuster|dirbuster|acunetix|nessus|havij|wpscan|hydra|nuclei)/i;

const PAYLOAD_THREAT_RULES = [
  { id: "SQLI_UNION_SELECT", severity: "HIGH", re: /(\bunion\b\s+(all\s+)?\bselect\b|\bselect\b.+\bfrom\b.+\bwhere\b|\bdrop\b\s+\btable\b|\binto\b\s+\boutfile\b|\bsleep\s*\(\s*\d+\s*\))/i },
  { id: "XSS_SCRIPT_INJECTION", severity: "HIGH", re: /(<\s*script\b|javascript\s*:|on(error|load|mouseover|focus)\s*=|<\s*iframe\b)/i },
  { id: "PATH_TRAVERSAL", severity: "HIGH", re: /(\.\.\/|\.\.\\|%2e%2e%2f|%2e%2e\/|\/etc\/passwd|c:\\windows\\win\.ini)/i },
  { id: "JNDI_LOG4SHELL", severity: "CRITICAL", re: /\$\{\s*(jndi|ldap|rmi|dns)\s*:/i },
  { id: "CMD_INJECTION", severity: "CRITICAL", re: /(;\s*(cat|wget|curl|bash|sh|nc)\s+|&&\s*(rm|chmod|chown|python|perl)\s+)/i },
];

export function getClientIp(request) {
  const cfIp = request.headers.get("CF-Connecting-IP");
  if (cfIp && cfIp.trim()) return cfIp.trim();
  const xff = request.headers.get("X-Forwarded-For");
  if (xff && xff.trim()) return xff.split(",")[0].trim();
  return "127.0.0.1";
}

export function getDefaultSecurityPolicy(env) {
  return {
    wafMode: "BLOCK", // BLOCK | MONITOR
    rateLimitAuthPerMin: 25,
    rateLimitPaymentPerMin: 30,
    rateLimitAdminPerMin: 120,
    rateLimitAppPerMin: 180,
    autoBanThreshold: 5,
    autoBanMinutes: 15,
    enforceApkIntegrity: String(env?.ENFORCE_APK_INTEGRITY || "false").toLowerCase() === "true",
    loginProtectionEnabled: String(env?.CLOUDFLARE_LOGIN_PROTECTION || "false").toLowerCase() === "true",
    requireTurnstileOnAdmin: Boolean(env?.TURNSTILE_SITE_KEY && env?.TURNSTILE_SECRET_KEY),
    updatedAt: null,
    updatedBy: null,
  };
}

export async function getSecurityPolicy(env, store) {
  const base = getDefaultSecurityPolicy(env);
  try {
    let raw = null;
    try { raw = await store.get("security_policy"); } catch (e) { console.warn("security_policy get failed:", e && e.message); }
    if (!raw) return base;
    const parsed = JSON.parse(raw);
    return {
      ...base,
      ...parsed,
      // Always enforce if env var forces it ON
      enforceApkIntegrity:
        String(env?.ENFORCE_APK_INTEGRITY || "false").toLowerCase() === "true" ||
        Boolean(parsed.enforceApkIntegrity),
    };
  } catch {
    return base;
  }
}

export async function recordThreatEvent(store, event) {
  try {
    let raw = null;
    try { raw = await store.get("waf_threats_log"); } catch (e) { console.warn("waf_threats_log get failed:", e && e.message); }
    const list = raw ? JSON.parse(raw) : [];
    const entry = {
      id: `thr_${crypto.randomUUID().slice(0, 8)}`,
      timestamp: new Date().toISOString(),
      ip: String(event.ip || "unknown").slice(0, 64),
      country: String(event.country || "IN").slice(0, 8),
      path: String(event.path || "/").slice(0, 140),
      method: String(event.method || "GET").slice(0, 12),
      rule: String(event.rule || "SECURITY_ALERT").slice(0, 64),
      severity: String(event.severity || "MEDIUM").slice(0, 16),
      action: String(event.action || "BLOCKED").slice(0, 24),
      detail: String(event.detail || "").slice(0, 220),
    };
    const next = [entry, ...(Array.isArray(list) ? list : [])].slice(0, 150);
    await store.put("waf_threats_log", JSON.stringify(next));

    let statsRaw = null;
    try { statsRaw = await store.get("security_metrics"); } catch (e) { console.warn("security_metrics get failed:", e && e.message); }
    const stats = statsRaw ? JSON.parse(statsRaw) : {};
    const metricKey =
      entry.rule.startsWith("RATE_LIMIT")
        ? "rateLimitedCount"
        : entry.rule.startsWith("APK_")
          ? "integrityRejectedCount"
          : entry.rule.startsWith("TURNSTILE") || entry.rule.startsWith("EDGE_SHIELD") || entry.rule.startsWith("SPAM_") || entry.rule === "GOOGLE_SPAM_LOGOUT"
            ? "turnstileBlockedCount"
            : "wafBlockedCount";
    stats[metricKey] = Number(stats[metricKey] || 0) + 1;
    stats.lastThreatAt = entry.timestamp;
    await store.put("security_metrics", JSON.stringify(stats));
  } catch {
    // Non-fatal telemetry write
  }
}

async function incrementSecurityMetric(store, key) {
  try {
    const raw = await store.get("security_metrics");
    const stats = raw ? JSON.parse(raw) : {};
    stats[key] = Number(stats[key] || 0) + 1;
    await store.put("security_metrics", JSON.stringify(stats));
  } catch {
    // Ignore
  }
}

export function generateCspNonce() {
  const bytes = new Uint8Array(16);
  crypto.getRandomValues(bytes);
  return Array.from(bytes).map((b) => b.toString(16).padStart(2, "0")).join("");
}

export function applySecurityHeaders(response, opts = {}) {
  if (!response) return response;
  const headers = new Headers(response.headers);
  const contentType = (headers.get("Content-Type") || "").toLowerCase();
  const isHtml = Boolean(opts.isHtml) || contentType.includes("text/html");

  headers.set("X-Content-Type-Options", "nosniff");
  headers.set("X-Frame-Options", "DENY");
  headers.set("Referrer-Policy", isHtml ? "strict-origin-when-cross-origin" : "no-referrer");
  headers.set("Permissions-Policy", "camera=(), microphone=(), geolocation=(), payment=(), usb=()");
  headers.set("Strict-Transport-Security", "max-age=31536000; includeSubDomains; preload");
  headers.set("Cross-Origin-Opener-Policy", isHtml ? "same-origin-allow-popups" : "same-origin");
  headers.set("X-Cloudflare-Shield", "MaaSeeCare-Edge-WAF-v2");

  if (isHtml) {
    headers.set("Cross-Origin-Resource-Policy", "same-origin");
    if (opts.cspNonce) {
      headers.set(
        "Content-Security-Policy",
        `default-src 'self'; script-src 'nonce-${opts.cspNonce}'; style-src 'unsafe-inline'; img-src 'self' data: https:; connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self' https://api.zaakpay.com https://zaakstaging.zaakpay.com`
      );
    } else if (!headers.has("Content-Security-Policy")) {
      headers.set(
        "Content-Security-Policy",
        "default-src 'self'; script-src 'self' https://challenges.cloudflare.com https://accounts.google.com; style-src 'self' 'unsafe-inline' https://fonts.googleapis.com https://accounts.google.com; font-src 'self' https://fonts.gstatic.com data:; img-src 'self' data: https:; connect-src 'self' https://maaseecare-payment-gateway.drvermasingod.workers.dev https://challenges.cloudflare.com https://accounts.google.com; frame-src https://challenges.cloudflare.com https://accounts.google.com; frame-ancestors 'none'; base-uri 'self'; form-action 'self'"
      );
    }
  } else if (!headers.has("Content-Security-Policy")) {
    headers.set("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
  }

  const noBody = response.status === 204 || response.status === 304;
  return new Response(noBody ? null : response.body, {
    status: response.status,
    statusText: response.statusText,
    headers,
  });
}

function classifyRateBucket(pathname) {
  if (
    pathname.startsWith("/api/auth/") ||
    pathname === "/api/admin/auth/login" ||
    pathname === "/api/admin/auth/google" ||
    pathname === "/api/admin/auth/google/precheck" ||
    pathname === "/api/admin/auth/google/complete" ||
    pathname === "/api/admin/auth/google/cancel" ||
    pathname === "/api/admin/auth/challenge" ||
    pathname === "/api/admin/auth/claim"
  ) {
    return "AUTH";
  }
  if (pathname.startsWith("/api/payments/") && !pathname.startsWith("/api/payments/webhook/")) {
    return "PAYMENT";
  }
  if (pathname.startsWith("/api/admin/")) {
    return "ADMIN";
  }
  if (pathname.startsWith("/api/app/") || pathname.startsWith("/api/family/")) {
    return "APP";
  }
  return null;
}

function isProtectedApkIntegrityRoute(pathname) {
  return (
    pathname.startsWith("/api/auth/") ||
    pathname.startsWith("/api/family/") ||
    pathname === "/api/payments/create-order" ||
    pathname === "/api/payments/verify-order" ||
    pathname === "/api/payments/validate-voucher" ||
    pathname === "/api/payments/redeem-voucher" ||
    pathname === "/api/payments/validate-referral" ||
    pathname === "/api/app/heartbeat"
  );
}

async function sha256HexLocal(str) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(str));
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function timingSafeStrEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

function scanStringForThreats(text) {
  if (!text) return null;
  for (const rule of PAYLOAD_THREAT_RULES) {
    if (rule.re.test(text)) return rule;
  }
  return null;
}

export async function inspectIncomingRequest(request, url, env, helpers) {
  const payStore = (helpers.getKvOnlyStore ? helpers.getKvOnlyStore(env) : helpers.getPaymentsStore(env));
  const policy = await getSecurityPolicy(env, payStore);
  const clientIp = getClientIp(request);
  const country = request.cf?.country || "IN";
  const path = url.pathname;
  const method = request.method.toUpperCase();

  // Read body safely from a clone if POST/PUT so original request remains readable
  let rawBody = "";
  if ((method === "POST" || method === "PUT") && (request.headers.get("Content-Type") || "").includes("json")) {
    try {
      rawBody = await request.clone().text();
    } catch {
      rawBody = "";
    }
  }

  // Skip aggressive checks for CORS preflight & gateway webhook callbacks
  if (method === "OPTIONS" || path.startsWith("/api/payments/webhook/")) {
    return { allowed: true, policy, clientIp, rawBody, integrityVerified: false };
  }

  // 1. Check IP Banlist (auto-ban or admin manual block)
  let banRaw = null;
  try { banRaw = await payStore.get(`ip_ban:${clientIp}`); } catch (e) { console.warn("ip_ban get failed:", e && e.message); }
  if (banRaw) {
          let ban = null;
      try { ban = JSON.parse(banRaw); } catch { ban = null; }
      if (!ban) { /* ignore malformed ban record */ } else {
    if (!ban.expiresAtMs || ban.expiresAtMs > Date.now()) {
      await recordThreatEvent(payStore, {
        ip: clientIp,
        country,
        path,
        method,
        rule: "IP_BANNED",
        severity: "CRITICAL",
        action: "BLOCKED",
        detail: ban.reason || "Blocked by Cloudflare Security Shield",
      });
      return {
        allowed: false,
        response: helpers.jsonResponse(
          {
            ok: false,
            errorCode: "IP_BLOCKED_BY_CLOUDFLARE_SHIELD",
            message: "Access blocked by Maa See Care Cloudflare Security Shield.",
            reason: ban.reason || "Repeated suspicious requests",
          },
          403
        ),
      };
    } else {
      await payStore.delete(`ip_ban:${clientIp}`);
    }
  }
  }

  // 2. Malicious Automated Scanner User-Agent Block
  const ua = request.headers.get("User-Agent") || "";
  if (SCANNER_UA_REGEX.test(ua)) {
    await recordThreatEvent(payStore, {
      ip: clientIp,
      country,
      path,
      method,
      rule: "SCANNER_USER_AGENT",
      severity: "HIGH",
      action: policy.wafMode === "BLOCK" ? "BLOCKED" : "LOGGED",
      detail: `UA=${ua.slice(0, 100)}`,
    });
    if (policy.wafMode === "BLOCK") {
      return {
        allowed: false,
        response: helpers.jsonResponse(
          { ok: false, errorCode: "WAF_SCANNER_BLOCKED", message: "Automated vulnerability scanner traffic blocked." },
          403
        ),
      };
    }
  }

  // 3. WAF Payload & Query Inspection (SQLi, XSS, Traversal, JNDI, Command Injection)
  let decodedTarget = `${url.pathname}${url.search}`;
  try {
    decodedTarget = decodeURIComponent(decodedTarget);
  } catch {
    // Keep raw target if malformed URI encoding
  }
  const urlThreat = scanStringForThreats(decodedTarget);
  let bodyThreat = null;
  if (!urlThreat && rawBody && rawBody.length <= 32768) {
    try {
      const parsed = JSON.parse(rawBody);
      const inspectObject = (obj) => {
        if (!obj || typeof obj !== "object") return null;
        for (const [k, v] of Object.entries(obj)) {
          // Do not false-positive on user passwords or raw cryptographic tokens
          if (["password", "newPassword", "confirmPassword", "orderToken", "customToken", "turnstileToken"].includes(k)) {
            continue;
          }
          if (typeof v === "string") {
            const hit = scanStringForThreats(v);
            if (hit) return { ...hit, field: k };
          } else if (typeof v === "object" && v !== null) {
            const nested = inspectObject(v);
            if (nested) return nested;
          }
        }
        return null;
      };
      bodyThreat = inspectObject(parsed);
    } catch {
      bodyThreat = scanStringForThreats(rawBody);
    }
  }

  const detectedThreat = urlThreat || bodyThreat;
  if (detectedThreat) {
    await recordThreatEvent(payStore, {
      ip: clientIp,
      country,
      path,
      method,
      rule: detectedThreat.id,
      severity: detectedThreat.severity,
      action: policy.wafMode === "BLOCK" ? "BLOCKED" : "LOGGED",
      detail: bodyThreat?.field ? `Field=${bodyThreat.field}` : `Query/Path violation`,
    });
    if (policy.wafMode === "BLOCK") {
      return {
        allowed: false,
        response: helpers.jsonResponse(
          {
            ok: false,
            errorCode: "WAF_PAYLOAD_BLOCKED",
            rule: detectedThreat.id,
            message: "Suspicious payload blocked by Maa See Care Cloudflare WAF.",
          },
          403
        ),
      };
    }
  }

  // 4. Sliding-Window Rate Limiting per Bucket + Auto-Jail on Flood
  const bucket = classifyRateBucket(path);
  if (bucket) {
    const limit =
      bucket === "AUTH"
        ? Number(policy.rateLimitAuthPerMin || 25)
        : bucket === "PAYMENT"
          ? Number(policy.rateLimitPaymentPerMin || 30)
          : bucket === "ADMIN"
            ? Number(policy.rateLimitAdminPerMin || 120)
            : Number(policy.rateLimitAppPerMin || 180);

    const rlKey = `rl:${bucket}:${clientIp}`;
    const burstKey = `rlb:${bucket}:${clientIp}`;
    const nowMs = Date.now();
    let rawRl = null;
    try { rawRl = await payStore.get(rlKey); } catch (e) { console.warn("rl get failed:", e && e.message); }
    let prev = { windowStartMs: nowMs, count: 0 };
    try { if (rawRl) prev = JSON.parse(rawRl); } catch { prev = { windowStartMs: nowMs, count: 0 }; }
    const elapsedMs = nowMs - Number(prev.windowStartMs || nowMs);
    const current = elapsedMs >= 60_000 ? { windowStartMs: nowMs, count: 1 } : { windowStartMs: prev.windowStartMs, count: Number(prev.count || 0) + 1 };
    try {
      await payStore.put(rlKey, JSON.stringify(current), { expirationTtl: 120 });
    } catch (e) {
      // Best-effort rate-limit counter; never block requests on KV write quota.
      console.warn("rate-limit kv put failed:", e && e.message);
    }

    // Sudden-attack 10-second burst spike protection (auto-bans flood IPs quickly)
    const burstLimit =
      bucket === "AUTH"
        ? 12
        : bucket === "PAYMENT"
          ? 16
          : bucket === "ADMIN"
            ? 45
            : 60;
    let rawBurst = null;
    try { rawBurst = await payStore.get(burstKey); } catch (e) { console.warn("burst get failed:", e && e.message); }
    let prevBurst = { windowStartMs: nowMs, count: 0 };
    try { if (rawBurst) prevBurst = JSON.parse(rawBurst); } catch { prevBurst = { windowStartMs: nowMs, count: 0 }; }
    const burstElapsedMs = nowMs - Number(prevBurst.windowStartMs || nowMs);
    const currentBurst = burstElapsedMs >= 10_000
      ? { windowStartMs: nowMs, count: 1 }
      : { windowStartMs: prevBurst.windowStartMs, count: Number(prevBurst.count || 0) + 1 };
    try {
      await payStore.put(burstKey, JSON.stringify(currentBurst), { expirationTtl: 60 });
    } catch (e) {
      console.warn("burst kv put failed:", e && e.message);
    }

    if (currentBurst.count > burstLimit) {
      const banMinutes = Math.max(5, Number(policy.autoBanMinutes || 15));
      const expiresAtMs = nowMs + banMinutes * 60_000;
      const banObj = {
        ip: clientIp,
        reason: `Auto-blocked after sudden ${bucket} burst attack (${currentBurst.count}/${burstLimit} req in 10s)`,
        createdAt: new Date().toISOString(),
        expiresAtMs,
        auto: true,
      };
      try { await payStore.put(`ip_ban:${clientIp}`, JSON.stringify(banObj), { expirationTtl: banMinutes * 60 }); } catch (e) { console.warn("ip_ban put failed:", e && e.message); }
      let listRaw = null;
      try { listRaw = await payStore.get("sec_blocked_ips"); } catch (e) { console.warn("sec_blocked_ips get failed:", e && e.message); }
      const list = listRaw ? JSON.parse(listRaw) : [];
      const updatedList = [banObj, ...(Array.isArray(list) ? list : []).filter((b) => b.ip !== clientIp)].slice(0, 100);
      try { await payStore.put("sec_blocked_ips", JSON.stringify(updatedList)); } catch (e) { console.warn("sec_blocked_ips put failed:", e && e.message); }
      await recordThreatEvent(payStore, {
        ip: clientIp,
        country,
        path,
        method,
        rule: `RATE_LIMIT_BURST_${bucket}`,
        severity: "CRITICAL",
        action: "AUTO_BANNED",
        detail: `${currentBurst.count}/${burstLimit} req in 10s (banned ${banMinutes}m)`,
      });
      const resp = helpers.jsonResponse(
        {
          ok: false,
          errorCode: "BURST_ATTACK_BLOCKED",
          retryAfterSec: banMinutes * 60,
          message: `Sudden traffic burst detected. IP temporarily blocked for ${banMinutes} minutes by Maa See Care Cloudflare Shield.`,
        },
        429
      );
      resp.headers.set("Retry-After", String(banMinutes * 60));
      return { allowed: false, response: resp };
    }

    if (current.count > limit) {
      const overage = current.count - limit;
      await recordThreatEvent(payStore, {
        ip: clientIp,
        country,
        path,
        method,
        rule: `RATE_LIMIT_${bucket}`,
        severity: overage >= Number(policy.autoBanThreshold || 5) ? "CRITICAL" : "HIGH",
        action: "RATE_LIMITED",
        detail: `${current.count}/${limit} req in 60s`,
      });

      if (overage >= Number(policy.autoBanThreshold || 5)) {
        const banMinutes = Math.max(1, Number(policy.autoBanMinutes || 15));
        const expiresAtMs = Date.now() + banMinutes * 60_000;
        const banObj = {
          ip: clientIp,
          reason: `Auto-blocked after ${bucket} flood (${current.count}/${limit} rpm)`,
          createdAt: new Date().toISOString(),
          expiresAtMs,
          auto: true,
        };
        try { await payStore.put(`ip_ban:${clientIp}`, JSON.stringify(banObj), { expirationTtl: banMinutes * 60 }); } catch (e) { console.warn("ip_ban put failed:", e && e.message); }
        let listRaw = null;
      try { listRaw = await payStore.get("sec_blocked_ips"); } catch (e) { console.warn("sec_blocked_ips get failed:", e && e.message); }
        const list = listRaw ? JSON.parse(listRaw) : [];
        const updatedList = [banObj, ...(Array.isArray(list) ? list : []).filter((b) => b.ip !== clientIp)].slice(0, 100);
        try { await payStore.put("sec_blocked_ips", JSON.stringify(updatedList)); } catch (e) { console.warn("sec_blocked_ips put failed:", e && e.message); }
      }

      const retryAfterSec = Math.max(1, Math.ceil((60_000 - elapsedMs) / 1000));
      const resp = helpers.jsonResponse(
        {
          ok: false,
          errorCode: "RATE_LIMITED",
          retryAfterSec,
          message: `Too many requests (${bucket}). Please wait ${retryAfterSec}s before retrying.`,
        },
        429
      );
      resp.headers.set("Retry-After", String(retryAfterSec));
      return { allowed: false, response: resp };
    }
  }

  // 5. Android APK Signed Request Integrity & Replay Shield
  let integrityVerified = false;
  const apkDigestHeader = request.headers.get("X-MSC-Client-Digest") || "";
  const apkTsHeader = request.headers.get("X-MSC-Timestamp") || "";
  const apkNonceHeader = request.headers.get("X-MSC-Nonce") || "";
  const apkInstallHeader = request.headers.get("X-MSC-Install-Id") || "";
  const hasAnyApkHeader = Boolean(apkDigestHeader || apkTsHeader || apkNonceHeader);

  if (isProtectedApkIntegrityRoute(path) && (policy.enforceApkIntegrity || hasAnyApkHeader)) {
    const tsSec = Number(apkTsHeader);
    const nowSec = Math.floor(Date.now() / 1000);
    let rejectReason = "";

    if (!apkDigestHeader || !apkTsHeader || !apkNonceHeader || !apkInstallHeader) {
      rejectReason = "Missing required APK integrity headers";
    } else if (!Number.isFinite(tsSec) || Math.abs(nowSec - tsSec) > 300) {
      rejectReason = "APK request timestamp expired or skewed (>5 min)";
    } else if (!/^[a-zA-Z0-9_-]{8,64}$/.test(apkNonceHeader)) {
      rejectReason = "Malformed APK request nonce";
    } else {
      let nonceSeen = null;
      try { nonceSeen = await payStore.get(`apk_nonce:${apkNonceHeader}`); } catch (e) { console.warn("apk nonce get failed:", e && e.message); }
      if (nonceSeen) {
        rejectReason = "Replay attack detected: duplicate APK nonce";
      } else {
        const bodySha = await sha256HexLocal(rawBody || "");
        const canonical = `${method}|${path}|${apkTsHeader}|${apkNonceHeader}|${apkInstallHeader}|${bodySha}`;
        const expectedDigest = await sha256HexLocal(canonical);
        if (!timingSafeStrEqual(apkDigestHeader.toLowerCase(), expectedDigest.toLowerCase())) {
          rejectReason = "APK payload integrity digest mismatch";
        } else {
          try { await payStore.put(`apk_nonce:${apkNonceHeader}`, "1", { expirationTtl: 360 }); } catch (e) { console.warn("apk nonce put failed:", e && e.message); }
          integrityVerified = true;
          await incrementSecurityMetric(payStore, "integrityVerifiedCount");
        }
      }
    }

    if (rejectReason) {
      await recordThreatEvent(payStore, {
        ip: clientIp,
        country,
        path,
        method,
        rule: rejectReason.includes("Replay") ? "APK_REPLAY_DETECTED" : "APK_INTEGRITY_MISMATCH",
        severity: "HIGH",
        action: policy.enforceApkIntegrity ? "BLOCKED" : "MONITORED",
        detail: rejectReason,
      });
      if (policy.enforceApkIntegrity) {
        return {
          allowed: false,
          response: helpers.jsonResponse(
            {
              ok: false,
              errorCode: "APK_INTEGRITY_FAILED",
              message: `Cloudflare APK Shield rejected request: ${rejectReason}. Update to official Maa See Care APK.`,
            },
            403
          ),
        };
      }
    }
  }

  return { allowed: true, policy, clientIp, rawBody, integrityVerified };
}

export async function verifyTurnstileToken(token, clientIp, env) {
  const secret = String(env?.TURNSTILE_SECRET_KEY || "").trim();
  if (!secret) {
    return { ok: true, bypassed: true };
  }
  const cleanToken = String(token || "").trim();
  if (!cleanToken) {
    return { ok: false, error: "Please complete the Cloudflare Turnstile security challenge." };
  }
  try {
    const form = new URLSearchParams();
    form.set("secret", secret);
    form.set("response", cleanToken);
    if (clientIp) form.set("remoteip", clientIp);

    const res = await fetch("https://challenges.cloudflare.com/turnstile/v0/siteverify", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: form.toString(),
    });
    const data = await res.json().catch(() => ({}));
    if (data.success) {
      return { ok: true, bypassed: false };
    }
    return {
      ok: false,
      error: `Cloudflare Turnstile verification failed (${(data["error-codes"] || []).join(", ") || "invalid-input"}).`,
    };
  } catch (err) {
    return { ok: false, error: err?.message || "Turnstile verification unavailable." };
  }
}

export async function hashClientIp(clientIp, extra = "") {
  const data = new TextEncoder().encode(`msc_fp_v2:${String(clientIp || "unknown").trim()}|${String(extra || "").slice(0, 120)}`);
  const digest = await crypto.subtle.digest("SHA-256", data);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("")
    .slice(0, 24);
}

async function hashChallengeAnswer(jti, answer) {
  const data = new TextEncoder().encode(`msc_ans_v1:${String(jti)}:${String(answer).trim()}`);
  const digest = await crypto.subtle.digest("SHA-256", data);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function hasPersistentStorage(env) {
  return Boolean(env?.DB || env?.AUTH_KV || env?.PAYMENTS_KV);
}

export async function recordSpamStrikeAndMaybeBan(payStore, authStore, clientIp, country, reason) {
  const ip = String(clientIp || "unknown").trim() || "unknown";
  if (!authStore || ip === "unknown") return { strikes: 1, banned: false };
  const strikeKey = `sec_spam_strike:${ip}`;
  const strikes = Number((await authStore.get(strikeKey)) || 0) + 1;
  await authStore.put(strikeKey, String(strikes), { expirationTtl: 600 });
  if (strikes >= 3 && payStore) {
    const nowMs = Date.now();
    const banMinutes = 15;
    const banObj = {
      ip,
      reason: `Auto-blocked after ${strikes} spam/bot login checks (${reason})`,
      source: "CLOUDFLARE_EDGE_SHIELD",
      bannedAt: new Date(nowMs).toISOString(),
      expiresAtMs: nowMs + banMinutes * 60_000,
    };
    await payStore.put(`ip_ban:${ip}`, JSON.stringify(banObj), { expirationTtl: banMinutes * 60 });
    const listRaw = await payStore.get("sec_blocked_ips");
    const list = listRaw ? JSON.parse(listRaw) : [];
    const updatedList = [banObj, ...(Array.isArray(list) ? list : []).filter((b) => b.ip !== ip)].slice(0, 100);
    await payStore.put("sec_blocked_ips", JSON.stringify(updatedList));
    return { strikes, banned: true };
  }
  return { strikes, banned: false };
}

function randomIntInRange(min, max) {
  const arr = new Uint32Array(1);
  crypto.getRandomValues(arr);
  return min + (arr[0] % (max - min + 1));
}

export async function createEdgeSecurityChallenge(request, env, authStore, helpers, signingSecret, purpose = "ADMIN_AUTH") {
  const turnstileSiteKey = String(env?.TURNSTILE_SITE_KEY || "").trim();
  const turnstileConfigured = Boolean(turnstileSiteKey && String(env?.TURNSTILE_SECRET_KEY || "").trim());
  const clientIp = helpers.getClientIp?.(request) || "unknown";
  const country = request.headers.get("CF-IPCountry") || "IN";
  const ua = request.headers.get("User-Agent") || "";
  const ctxHash = await hashClientIp(country, ua);
  const a = randomIntInRange(2, 9);
  const b = randomIntInRange(2, 9);
  const expectedAnswer = String(a + b);
  const issuedAtMs = Date.now();
  const expSec = Math.floor(issuedAtMs / 1000) + 600;
  const jti = crypto.randomUUID();
  const ansHash = await hashChallengeAnswer(jti, expectedAnswer);

  await authStore.put(
    `sec_chal:${jti}`,
    JSON.stringify({
      expectedAnswer,
      ctxHash,
      issuedAtMs,
      purpose: String(purpose || "ADMIN_AUTH"),
    }),
    { expirationTtl: 600 }
  );

  // Embed salted SHA-256 answer digest inside HMAC-signed token so legitimate logins
  // never break if Cloudflare routes Step 1 and Step 2 across two stateless isolates.
  const challengeToken = await helpers.signPayloadToken(signingSecret, {
    typ: "CF_EDGE_SHIELD",
    jti,
    ctxHash,
    ansHash,
    iatMs: issuedAtMs,
    purpose: String(purpose || "ADMIN_AUTH"),
    exp: expSec,
  });

  return {
    ok: true,
    mode: turnstileConfigured ? "TURNSTILE" : "EDGE_SHIELD",
    turnstileEnabled: turnstileConfigured,
    turnstileSiteKey,
    challengeToken,
    question: `${a} + ${b} = ?`,
    expiresAt: new Date(expSec * 1000).toISOString(),
  };
}

export async function verifyAdminSecurityShield(body, request, env, payStore, authStore, helpers, signingSecret, opts = {}) {
  const clientIp = helpers.getClientIp?.(request) || "unknown";
  const country = request.headers.get("CF-IPCountry") || "IN";
  const ua = request.headers.get("User-Agent") || "";
  const path = opts.path || "/api/admin/auth/login";
  const persistent = hasPersistentStorage(env);
  const fail = async (rule, error, severity = "MEDIUM") => {
    const strikeInfo = await recordSpamStrikeAndMaybeBan(payStore, authStore, clientIp, country, rule);
    await recordThreatEvent(payStore, {
      ip: clientIp,
      country,
      path,
      method: "POST",
      rule,
      severity: strikeInfo.banned ? "CRITICAL" : severity,
      detail: strikeInfo.banned ? `${error} (IP auto-banned for 15m)` : error,
    });
    return {
      ok: false,
      spamDetected: true,
      forceLogout: true,
      banned: strikeInfo.banned,
      rule,
      error: strikeInfo.banned
        ? `${error} Too many suspicious attempts — IP blocked for 15 minutes.`
        : error,
    };
  };

  // 1. Hidden honeypot trap (always active — 0ms overhead, automated spam bots auto-fill invisible fields)
  const trap = String(body?.companyTrap || body?.websiteUrl || "").trim();
  if (trap.length > 0) {
    return fail("SPAM_BOT_HONEYPOT_TRIGGERED", "Spam bot detected and blocked by Cloudflare Security Shield.", "HIGH");
  }

  // 1b. Admin-configurable Cloudflare Login Protection toggle (OFF by default so Admin ID login never gets stuck)
  const policy = await getSecurityPolicy(env, payStore);
  if (!policy.loginProtectionEnabled) {
    return { ok: true, mode: "BYPASSED_OFF", loginProtectionEnabled: false };
  }

  // 2. Official Cloudflare Turnstile check (when TURNSTILE_SECRET_KEY is configured)
  const turnstileSecret = String(env?.TURNSTILE_SECRET_KEY || "").trim();
  if (turnstileSecret) {
    const ts = await verifyTurnstileToken(body?.turnstileToken, clientIp, env);
    if (!ts.ok) {
      return fail("TURNSTILE_CHALLENGE_FAILED", ts.error || "Cloudflare Turnstile verification failed.");
    }
    return { ok: true, mode: "TURNSTILE" };
  }

  // 3. Built-in HMAC-signed single-use Edge Anti-Spam Challenge
  const token = String(body?.edgeChallengeToken || "").trim();
  const checked = body?.edgeChallengeChecked === true || body?.edgeChallengeChecked === "true";
  const answer = String(body?.edgeChallengeAnswer ?? "").trim();

  if (!checked || !token || !answer) {
    return fail("EDGE_SHIELD_INCOMPLETE", "Please complete the Cloudflare Security Check before signing in.");
  }

  const verified = await helpers.verifyPayloadToken(signingSecret, token);
  if (!verified || verified.typ !== "CF_EDGE_SHIELD" || !verified.jti) {
    return fail("EDGE_SHIELD_INVALID_TOKEN", "Cloudflare security challenge expired or invalid. Please tap New Check and retry.");
  }

  const chalKey = `sec_chal:${verified.jti}`;
  const usedKey = `sec_chal_used:${verified.jti}`;
  const alreadyUsed = await authStore.get(usedKey);
  if (alreadyUsed) {
    return fail("SPAM_CHALLENGE_REPLAYED", "Security challenge already used or expired. Please complete a fresh check.", "HIGH");
  }

  const rawRec = await authStore.get(chalKey);
  let rec = null;
  if (rawRec) {
    await authStore.delete(chalKey);
    try {
      rec = JSON.parse(rawRec);
    } catch {
      return fail("EDGE_SHIELD_CORRUPT", "Security challenge invalid. Please refresh and try again.");
    }
  } else if (persistent || !verified.ansHash) {
    // When D1/KV IS bound, missing challenge record means it was already consumed or never issued.
    return fail("SPAM_CHALLENGE_REPLAYED", "Security challenge already used or expired. Please complete a fresh check.", "HIGH");
  }

  // Mark jti consumed immediately so replays fail even across stateless fallback requests on same isolate
  await authStore.put(usedKey, "1", { expirationTtl: 600 });

  const currentCtxHash = await hashClientIp(country, ua);
  const expectedCtxHash = rec?.ctxHash || verified.ctxHash;
  if (expectedCtxHash && expectedCtxHash !== currentCtxHash) {
    return fail("SPAM_DEVICE_MISMATCH", "Security verification mismatch detected (browser changed). Signed out for safety.", "HIGH");
  }

  const issuedAtMs = Number(rec?.issuedAtMs ?? verified.iatMs ?? 0);
  const minDelayMs = Math.max(0, Number(env?.MIN_CHALLENGE_DELAY_MS ?? 600));
  if (minDelayMs > 0 && issuedAtMs > 0 && Date.now() - issuedAtMs < minDelayMs) {
    return fail("SPAM_BOT_TOO_FAST", "Automated spam submission detected (too fast). Please try again as a human.", "HIGH");
  }

  if (rec?.expectedAnswer !== undefined) {
    if (!helpers.timingSafeEqual(answer, String(rec.expectedAnswer))) {
      return fail("EDGE_SHIELD_WRONG_ANSWER", "Cloudflare Security Check answer was incorrect. Please try again.");
    }
  } else {
    const candidateHash = await hashChallengeAnswer(verified.jti, answer);
    if (!helpers.timingSafeEqual(candidateHash, String(verified.ansHash))) {
      return fail("EDGE_SHIELD_WRONG_ANSWER", "Cloudflare Security Check answer was incorrect. Please try again.");
    }
  }

  return { ok: true, mode: "EDGE_SHIELD" };
}

export async function handleAdminSecurityRoutes(request, path, env, helpers, ctx) {
  const { adminJson, authenticateAdminRequest, readJsonKv, appendAuditLog } = ctx;
  const authStore = helpers.getAuthStore(env);
  const payStore = helpers.getPaymentsStore(env);

  if (request.method === "GET" && path === "/api/admin/security/overview") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_security");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const [policy, blockedRaw, logsRaw, metricsRaw] = await Promise.all([
      getSecurityPolicy(env, payStore),
      readJsonKv(payStore, "sec_blocked_ips", []),
      readJsonKv(payStore, "waf_threats_log", []),
      readJsonKv(payStore, "security_metrics", {}),
    ]);

    const nowMs = Date.now();
    const activeBlockedIps = (Array.isArray(blockedRaw) ? blockedRaw : []).filter(
      (b) => b && (!b.expiresAtMs || Number(b.expiresAtMs) > nowMs)
    );

    return adminJson(request, env, {
      ok: true,
      policy,
      capabilities: {
        turnstileConfigured: Boolean(env?.TURNSTILE_SITE_KEY && env?.TURNSTILE_SECRET_KEY),
        turnstileSiteKey: String(env?.TURNSTILE_SITE_KEY || "").trim(),
        loginProtectionEnabled: Boolean(policy.loginProtectionEnabled),
        edgeShieldActive: Boolean(policy.loginProtectionEnabled),
        securityMode: !policy.loginProtectionEnabled
          ? "OFF"
          : Boolean(env?.TURNSTILE_SITE_KEY && env?.TURNSTILE_SECRET_KEY)
            ? "TURNSTILE"
            : "EDGE_SHIELD",
        cspStrict: true,
        httpsOnlyApkConfig: true,
        apkSigningSecretBound: Boolean(env?.ORDER_SIGNING_SECRET),
        rateLimiterActive: true,
        burstProtectionActive: true,
      },
      metrics: {
        wafBlockedCount: Number(metricsRaw.wafBlockedCount || 0),
        rateLimitedCount: Number(metricsRaw.rateLimitedCount || 0),
        integrityVerifiedCount: Number(metricsRaw.integrityVerifiedCount || 0),
        integrityRejectedCount: Number(metricsRaw.integrityRejectedCount || 0),
        turnstileBlockedCount: Number(metricsRaw.turnstileBlockedCount || 0),
        activeBlockedIpCount: activeBlockedIps.length,
        lastThreatAt: metricsRaw.lastThreatAt || null,
      },
      blockedIps: activeBlockedIps,
      threats: Array.isArray(logsRaw) ? logsRaw.slice(0, 60) : [],
    });
  }

  if (request.method === "PUT" && path === "/api/admin/security/policy") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_security");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const body = await request.json().catch(() => ({}));
    const current = await getSecurityPolicy(env, payStore);
    const updated = {
      ...current,
      wafMode: String(body.wafMode || current.wafMode).toUpperCase() === "MONITOR" ? "MONITOR" : "BLOCK",
      rateLimitAuthPerMin: Math.max(5, Math.min(300, Number(body.rateLimitAuthPerMin ?? current.rateLimitAuthPerMin) || 25)),
      rateLimitPaymentPerMin: Math.max(5, Math.min(300, Number(body.rateLimitPaymentPerMin ?? current.rateLimitPaymentPerMin) || 30)),
      rateLimitAdminPerMin: Math.max(10, Math.min(600, Number(body.rateLimitAdminPerMin ?? current.rateLimitAdminPerMin) || 120)),
      rateLimitAppPerMin: Math.max(20, Math.min(1000, Number(body.rateLimitAppPerMin ?? current.rateLimitAppPerMin) || 180)),
      autoBanThreshold: Math.max(2, Math.min(50, Number(body.autoBanThreshold ?? current.autoBanThreshold) || 5)),
      autoBanMinutes: Math.max(1, Math.min(1440, Number(body.autoBanMinutes ?? current.autoBanMinutes) || 15)),
      enforceApkIntegrity: body.enforceApkIntegrity !== undefined ? Boolean(body.enforceApkIntegrity) : current.enforceApkIntegrity,
      loginProtectionEnabled: body.loginProtectionEnabled !== undefined ? Boolean(body.loginProtectionEnabled) : Boolean(current.loginProtectionEnabled),
      updatedAt: new Date().toISOString(),
      updatedBy: auth.staff.email,
    };

    await payStore.put("security_policy", JSON.stringify(updated));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "UPDATE_CLOUDFLARE_SHIELD_POLICY",
      detail: `LoginProtection=${updated.loginProtectionEnabled ? "ON" : "OFF"}, WAF=${updated.wafMode}, EnforceAPK=${updated.enforceApkIntegrity}, AuthRPM=${updated.rateLimitAuthPerMin}`,
    });
    return adminJson(request, env, { ok: true, policy: updated });
  }

  if (request.method === "POST" && path === "/api/admin/security/block-ip") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_security");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const body = await request.json().catch(() => ({}));
    const ip = String(body.ip || "").trim();
    if (!ip || ip.length < 3 || ip.length > 64) {
      return adminJson(request, env, { ok: false, error: "Valid IPv4/IPv6 address is required." }, 400);
    }
    const requesterIp = getClientIp(request);
    if (ip === requesterIp && !body.allowSelf) {
      return adminJson(request, env, { ok: false, error: "Cannot block your own current Admin IP address." }, 400);
    }

    const durationMinutes = Math.max(5, Math.min(43200, Number(body.durationMinutes || 1440) || 1440));
    const expiresAtMs = Date.now() + durationMinutes * 60_000;
    const banObj = {
      ip,
      reason: String(body.reason || "Blocked manually by Admin Security Shield").trim().slice(0, 180),
      createdAt: new Date().toISOString(),
      createdBy: auth.staff.email,
      expiresAtMs,
      auto: false,
    };

    await payStore.put(`ip_ban:${ip}`, JSON.stringify(banObj), { expirationTtl: durationMinutes * 60 });
    const listRaw = await readJsonKv(payStore, "sec_blocked_ips", []);
    const nextList = [banObj, ...(Array.isArray(listRaw) ? listRaw : []).filter((b) => b.ip !== ip)].slice(0, 100);
    await payStore.put("sec_blocked_ips", JSON.stringify(nextList));

    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "BLOCK_IP",
      target: ip,
      detail: `${durationMinutes}m — ${banObj.reason}`,
    });
    return adminJson(request, env, { ok: true, blockedIp: banObj });
  }

  if (request.method === "POST" && path === "/api/admin/security/unblock-ip") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_security");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const body = await request.json().catch(() => ({}));
    const ip = String(body.ip || "").trim();
    if (!ip) return adminJson(request, env, { ok: false, error: "IP address is required." }, 400);

    await payStore.delete(`ip_ban:${ip}`);
    await payStore.delete(`rl:AUTH:${ip}`);
    await payStore.delete(`rl:PAYMENT:${ip}`);
    const listRaw = await readJsonKv(payStore, "sec_blocked_ips", []);
    const nextList = (Array.isArray(listRaw) ? listRaw : []).filter((b) => b.ip !== ip);
    await payStore.put("sec_blocked_ips", JSON.stringify(nextList));

    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "UNBLOCK_IP",
      target: ip,
    });
    return adminJson(request, env, { ok: true, ip });
  }

  if (request.method === "DELETE" && path === "/api/admin/security/logs") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_security");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    await payStore.put("waf_threats_log", JSON.stringify([]));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "CLEAR_SECURITY_LOGS",
    });
    return adminJson(request, env, { ok: true });
  }

  // Keep authStore referenced cleanly for future per-staff device checks
  void authStore;
  return null;
}
