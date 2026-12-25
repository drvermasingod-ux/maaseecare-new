/**
 * Maa See Care — Growth & Clinical Reach Module
 * 1. Targeted Push Campaign Broadcaster (FCM HTTP v1 / Legacy + Instant APK Pull Delivery)
 * 2. Automated WhatsApp Cloud Renewal Reminders & Cron Sweep Engine
 * 3. Doctor / Partner Clinic Referral Portal (Discount + Commission Attribution & Payouts)
 */

const VALID_SEGMENTS = [
  "ALL",
  "PREGNANT",
  "CONCEIVE",
  "IVF_IUI",
  "POSTPARTUM",
  "PREMIUM",
  "FREE",
  "EXPIRING_7D",
  "EXPIRED",
];

function sanitizeSegment(raw) {
  const s = String(raw || "ALL").trim().toUpperCase();
  return VALID_SEGMENTS.includes(s) ? s : "ALL";
}

export function doesClientMatchCampaignSegment(campaign, client = {}) {
  if (!campaign || campaign.active === false) return false;
  if (campaign.expiresAt && new Date(campaign.expiresAt).getTime() < Date.now()) return false;
  const seg = sanitizeSegment(campaign.segment);
  if (seg === "ALL") return true;
  if (seg === "PREMIUM") return Boolean(client.isPremium || String(client.membershipTier || "").toUpperCase() === "ACTIVE");
  if (seg === "FREE") return !client.isPremium && String(client.membershipTier || "").toUpperCase() !== "ACTIVE";
  if (seg === "EXPIRING_7D") return client.daysRemaining !== null && client.daysRemaining !== undefined && client.daysRemaining > 0 && client.daysRemaining <= 7;
  if (seg === "EXPIRED") return client.expiryBucket === "EXPIRED" || (client.daysRemaining !== null && client.daysRemaining !== undefined && client.daysRemaining <= 0);
  return String(client.activeJourney || "PREGNANT").toUpperCase() === seg;
}

export async function getActiveCampaignsForApp(env, helpers, clientContext = null) {
  const payStore = helpers.getPaymentsStore(env);
  try {
    const raw = await payStore.get("admin_campaigns_store");
    const list = raw ? JSON.parse(raw) : [];
    const nowMs = Date.now();
    const active = (Array.isArray(list) ? list : []).filter(
      (c) => c && c.active !== false && (!c.expiresAt || new Date(c.expiresAt).getTime() >= nowMs)
    );
    if (!clientContext) return active.slice(0, 10);
    return active.filter((c) => doesClientMatchCampaignSegment(c, clientContext)).slice(0, 10);
  } catch {
    return [];
  }
}

async function getGoogleOAuthAccessTokenForFcm(env, helpers) {
  const creds = helpers.getFirebaseServiceAccountCreds?.(env);
  if (!creds) return null;
  const nowSec = Math.floor(Date.now() / 1000);
  const header = helpers.strToBase64Url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claim = helpers.strToBase64Url(
    JSON.stringify({
      iss: creds.clientEmail,
      scope: "https://www.googleapis.com/auth/firebase.messaging",
      aud: "https://oauth2.googleapis.com/token",
      iat: nowSec,
      exp: nowSec + 3600,
    })
  );
  const signingInput = `${header}.${claim}`;
  const key = await crypto.subtle.importKey(
    "pkcs8",
    helpers.pemToArrayBuffer(creds.privateKeyPem),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sig = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(signingInput));
  const jwt = `${signingInput}.${helpers.toBase64Url(sig)}`;

  const res = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: jwt,
    }).toString(),
  });
  const data = await res.json().catch(() => ({}));
  return res.ok && data.access_token ? { accessToken: data.access_token, projectId: creds.projectId || env?.FIREBASE_PROJECT_ID } : null;
}

async function dispatchFcmCampaign(env, helpers, campaign) {
  const topic = `msc_${campaign.segment.toLowerCase()}`;
  const fcmServerKey = String(env?.FCM_SERVER_KEY || "").trim();

  if (fcmServerKey) {
    try {
      const res = await fetch("https://fcm.googleapis.com/fcm/send", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `key=${fcmServerKey}`,
        },
        body: JSON.stringify({
          to: `/topics/${topic}`,
          notification: { title: campaign.title, body: campaign.body },
          data: { campaignId: campaign.id, segment: campaign.segment, deepLinkTab: campaign.deepLinkTab || "HOME" },
        }),
      });
      const json = await res.json().catch(() => ({}));
      return { dispatched: res.ok, provider: "FCM_LEGACY", status: res.ok ? "SENT" : "FAILED", detail: json?.message_id ? `msg:${json.message_id}` : `HTTP ${res.status}` };
    } catch (e) {
      return { dispatched: false, provider: "FCM_LEGACY", status: "FAILED", detail: e.message };
    }
  }

  try {
    const oauth = await getGoogleOAuthAccessTokenForFcm(env, helpers);
    if (oauth?.accessToken && oauth?.projectId) {
      const res = await fetch(`https://fcm.googleapis.com/v1/projects/${oauth.projectId}/messages:send`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${oauth.accessToken}`,
        },
        body: JSON.stringify({
          message: {
            topic,
            notification: { title: campaign.title, body: campaign.body },
            data: { campaignId: campaign.id, segment: campaign.segment, deepLinkTab: campaign.deepLinkTab || "HOME" },
          },
        }),
      });
      const json = await res.json().catch(() => ({}));
      return { dispatched: res.ok, provider: "FCM_V1", status: res.ok ? "SENT" : "FAILED", detail: json?.name || `HTTP ${res.status}` };
    }
  } catch (e) {
    return { dispatched: false, provider: "FCM_V1", status: "FAILED", detail: e.message };
  }

  return {
    dispatched: false,
    provider: "APK_INBOX_SYNC",
    status: "QUEUED_FOR_APK_PULL",
    detail: "Delivered automatically to matching Android APKs via /api/app/remote-config & local notifications.",
  };
}

// ---------------------------------------------------------------------------
// WHATSAPP CLOUD AUTO-RENEWAL ENGINE
// ---------------------------------------------------------------------------
export function normalizeIndianPhoneE164(rawPhone) {
  const digits = String(rawPhone || "").replace(/\D+/g, "");
  if (digits.length === 10) return `91${digits}`;
  if (digits.length >= 11 && digits.length <= 15) return digits;
  return "";
}

export function buildRenewalReminderMessage(client, mode = "BILINGUAL") {
  const name = client.fullName || "Maa";
  const acct = client.accountId || "MSC";
  const plan = client.activePlanId || "Care Plan";
  const days = Number(client.daysRemaining ?? 0);
  if (days <= 0) {
    if (mode === "EN") {
      return `Namaste ${name} (${acct}), your Maa See Care ${plan} has expired. Renew inside the app to keep your AI Assistant, reports & reminders active.`;
    }
    if (mode === "HI") {
      return `नमस्ते ${name} (${acct}), आपका Maa See Care ${plan} प्लान समाप्त हो गया है। AI असिस्टेंट व रिपोर्ट्स चालू रखने के लिए ऐप से तुरंत रिन्यू करें।`;
    }
    return `Namaste ${name} (${acct}), aapka Maa See Care ${plan} expire ho gaya hai. Your care plan has expired — please renew inside Maa See Care APK today.`;
  }
  if (mode === "EN") {
    return `Namaste ${name} (${acct}), your Maa See Care ${plan} expires in ${days} day(s). Renew early inside the app so care tracking continues uninterrupted.`;
  }
  if (mode === "HI") {
    return `नमस्ते ${name} (${acct}), आपका Maa See Care ${plan} केवल ${days} दिन में समाप्त होने वाला है। कृपया ऐप में रिन्यू कर लें।`;
  }
  return `Namaste ${name} (${acct}), aapka Maa See Care ${plan} sirf ${days} din me expire hone wala hai! Renew early in Maa See Care APK so your AI voice & reports stay active.`;
}

async function sendWhatsAppCloudMessage(env, { toE164, text, templateName, clientName, planName, daysText }) {
  const token = String(env?.WHATSAPP_CLOUD_TOKEN || "").trim();
  const phoneId = String(env?.WHATSAPP_PHONE_NUMBER_ID || "").trim();
  if (!token || !phoneId) {
    return {
      sent: false,
      status: "QUEUED_MANUAL_WA",
      waLink: `https://wa.me/${toE164}?text=${encodeURIComponent(text)}`,
      detail: "WHATSAPP_CLOUD_TOKEN / WHATSAPP_PHONE_NUMBER_ID not configured; queued with 1-click WhatsApp Web link.",
    };
  }

  const endpoint = `https://graph.facebook.com/v20.0/${encodeURIComponent(phoneId)}/messages`;
  const useTemplate = Boolean(templateName && String(templateName).trim());
  const payload = useTemplate
    ? {
        messaging_product: "whatsapp",
        to: toE164,
        type: "template",
        template: {
          name: String(templateName).trim(),
          language: { code: "en" },
          components: [
            {
              type: "body",
              parameters: [
                { type: "text", text: clientName || "Member" },
                { type: "text", text: planName || "Care Plan" },
                { type: "text", text: daysText || "soon" },
              ],
            },
          ],
        },
      }
    : {
        messaging_product: "whatsapp",
        to: toE164,
        type: "text",
        text: { body: text },
      };

  try {
    const res = await fetch(endpoint, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify(payload),
    });
    const data = await res.json().catch(() => ({}));
    if (res.ok && data?.messages?.[0]?.id) {
      return {
        sent: true,
        status: "SENT_CLOUD_API",
        messageId: data.messages[0].id,
        waLink: `https://wa.me/${toE164}?text=${encodeURIComponent(text)}`,
        detail: `WhatsApp Cloud API message ID ${data.messages[0].id}`,
      };
    }
    return {
      sent: false,
      status: "FAILED_CLOUD_API",
      waLink: `https://wa.me/${toE164}?text=${encodeURIComponent(text)}`,
      detail: data?.error?.message || `Meta API HTTP ${res.status}`,
    };
  } catch (err) {
    return {
      sent: false,
      status: "FAILED_CLOUD_API",
      waLink: `https://wa.me/${toE164}?text=${encodeURIComponent(text)}`,
      detail: err?.message || "WhatsApp Cloud network error",
    };
  }
}

export async function runAutoRenewalSweep(env, helpers, ctxHelpers, opts = {}) {
  const payStore = helpers.getPaymentsStore(env);
  const { aggregateAllClients, readJsonKv, appendAuditLog } = ctxHelpers;
  const cfg = await readJsonKv(payStore, "whatsapp_auto_config", {
    enabled: true,
    triggerDays: [7, 3, 1, 0],
    templateName: String(env?.WHATSAPP_TEMPLATE_NAME || "").trim(),
    languageMode: "BILINGUAL",
    autoRunDaily: true,
    lastRunAt: null,
  });

  if (opts.fromCron && cfg.enabled === false) {
    return { ok: true, skipped: true, reason: "Auto-renewal sweep disabled in config" };
  }

  const { clients } = await aggregateAllClients(env, helpers);
  const logs = await readJsonKv(payStore, "whatsapp_renewal_log", []);
  const dryRun = Boolean(opts.dryRun);
  const results = [];

  for (const c of clients) {
    if (!c.isPremium || c.daysRemaining === null || c.daysRemaining === undefined) continue;
    const days = Number(c.daysRemaining);
    let bucket = null;
    if (days <= 0) bucket = "EXPIRED";
    else if (days <= 1) bucket = "1D";
    else if (days <= 3) bucket = "3D";
    else if (days <= 7) bucket = "7D";
    if (!bucket) continue;

    const dedupeKey = `wa_renew_sent:${c.uid}:${c.activePlanId || "PLAN"}:${bucket}`;
    const alreadySent = await payStore.get(dedupeKey);
    if (alreadySent && !opts.force) continue;

    const e164 = normalizeIndianPhoneE164(c.mobileNumber);
    const message = buildRenewalReminderMessage(c, cfg.languageMode || "BILINGUAL");
    let dispatch;
    if (!e164) {
      dispatch = { sent: false, status: "NO_PHONE", waLink: "", detail: "Client mobile number missing" };
    } else if (dryRun) {
      dispatch = {
        sent: false,
        status: "DRY_RUN_PREVIEW",
        waLink: `https://wa.me/${e164}?text=${encodeURIComponent(message)}`,
        detail: "Preview only",
      };
    } else {
      dispatch = await sendWhatsAppCloudMessage(env, {
        toE164: e164,
        text: message,
        templateName: cfg.templateName,
        clientName: c.fullName,
        planName: c.activePlanId,
        daysText: days <= 0 ? "expired" : `${days} days`,
      });
      await payStore.put(dedupeKey, new Date().toISOString(), { expirationTtl: 15 * 86400 });
    }

    const row = {
      id: `ren_${crypto.randomUUID().slice(0, 8)}`,
      timestamp: new Date().toISOString(),
      uid: c.uid,
      accountId: c.accountId || "",
      fullName: c.fullName || "Member",
      mobileNumber: c.mobileNumber || "",
      planId: c.activePlanId || "",
      daysRemaining: days,
      bucket,
      status: dispatch.status,
      waLink: dispatch.waLink,
      detail: dispatch.detail,
      message,
    };
    results.push(row);
  }

  if (!dryRun) {
    cfg.lastRunAt = new Date().toISOString();
    cfg.lastRunActor = opts.actor || "CRON_SCHEDULER";
    cfg.lastProcessedCount = results.length;
    await payStore.put("whatsapp_auto_config", JSON.stringify(cfg));
    const mergedLogs = [...results, ...(Array.isArray(logs) ? logs : [])].slice(0, 150);
    await payStore.put("whatsapp_renewal_log", JSON.stringify(mergedLogs));
    if (results.length > 0 && appendAuditLog) {
      await appendAuditLog(payStore, {
        actorEmail: opts.actor || "SYSTEM_CRON",
        actorRole: "AUTOMATION",
        action: "WHATSAPP_RENEWAL_SWEEP",
        detail: `Processed ${results.length} expiring client(s)`,
      });
    }
  }

  return {
    ok: true,
    dryRun,
    processedCount: results.length,
    sentCount: results.filter((r) => r.status === "SENT_CLOUD_API").length,
    queuedCount: results.filter((r) => r.status === "QUEUED_MANUAL_WA").length,
    results,
  };
}

// ---------------------------------------------------------------------------
// DOCTOR / PARTNER CLINIC REFERRAL PORTAL
// ---------------------------------------------------------------------------
export async function validateDoctorReferral(env, rawCode, plan = null) {
  const code = String(rawCode || "").trim().toUpperCase();
  if (!code) return { valid: false, code: "", message: "Referral code is empty." };

  const payStore = env?.PAYMENTS_KV ? env.PAYMENTS_KV : env?.AUTH_KV ? env.AUTH_KV : null;
  // Support fallback via helper store passed when needed
  const raw = payStore ? await payStore.get("doctor_referrals_store") : null;
  return evaluateReferralCatalog(raw ? JSON.parse(raw) : {}, code, plan);
}

export async function validateDoctorReferralWithHelpers(env, helpers, rawCode, plan = null) {
  const code = String(rawCode || "").trim().toUpperCase();
  if (!code) return { valid: false, code: "", message: "Referral code is empty." };
  const payStore = helpers.getPaymentsStore(env);
  const raw = await payStore.get("doctor_referrals_store");
  return evaluateReferralCatalog(raw ? JSON.parse(raw) : {}, code, plan);
}

function evaluateReferralCatalog(catalog, code, plan) {
  const doc = catalog?.[code];
  if (!doc || doc.active === false) {
    return { valid: false, code, message: `Doctor/Partner referral code '${code}' is invalid or inactive.` };
  }
  const discountPct = Math.max(0, Math.min(50, Number(doc.discountPercent || 0)));
  const baseInr = plan ? Number(plan.amountInr || 0) : 0;
  const discountInr = plan ? Math.min(baseInr, Math.round((baseInr * discountPct) / 100)) : 0;
  const finalAmountInr = plan ? Math.max(0, baseInr - discountInr) : 0;

  return {
    valid: true,
    code,
    doctorName: doc.doctorName || "",
    clinicName: doc.clinicName || "",
    city: doc.city || "",
    discountPercent: discountPct,
    commissionPercent: Math.max(0, Math.min(50, Number(doc.commissionPercent || 15))),
    baseAmountInr: baseInr,
    discountInr,
    finalAmountInr,
    message:
      discountInr > 0
        ? `Partner ${doc.doctorName} (${doc.clinicName || "Clinic"}) applied ${discountPct}% discount (-₹${discountInr}).`
        : `Referred by ${doc.doctorName} (${doc.clinicName || "Partner Clinic"}).`,
  };
}

export async function attributeReferralSignup(env, helpers, { referralCode, uid, email, fullName }) {
  const code = String(referralCode || "").trim().toUpperCase();
  if (!code || !uid) return null;
  const payStore = helpers.getPaymentsStore(env);
  const dedupeKey = `ref_signup_uid:${uid}`;
  const already = await payStore.get(dedupeKey);
  if (already) return null;

  const raw = await payStore.get("doctor_referrals_store");
  const catalog = raw ? JSON.parse(raw) : {};
  const doc = catalog[code];
  if (!doc || doc.active === false) return null;

  doc.signupsCount = Number(doc.signupsCount || 0) + 1;
  doc.lastSignupAt = new Date().toISOString();
  catalog[code] = doc;
  await payStore.put("doctor_referrals_store", JSON.stringify(catalog));
  await payStore.put(dedupeKey, code);

  const logsRaw = await payStore.get("referral_attributions_log");
  const logs = logsRaw ? JSON.parse(logsRaw) : [];
  logs.unshift({
    id: `rat_${crypto.randomUUID().slice(0, 8)}`,
    type: "SIGNUP",
    code,
    doctorName: doc.doctorName,
    uid,
    email: email || "",
    fullName: fullName || "",
    timestamp: new Date().toISOString(),
  });
  await payStore.put("referral_attributions_log", JSON.stringify(logs.slice(0, 150)));
  return doc;
}

export async function attributeReferralConversion(env, helpers, { referralCode, uid, email, orderId, planId, paidAmountInr }) {
  const code = String(referralCode || "").trim().toUpperCase();
  if (!code || !orderId) return null;
  const payStore = helpers.getPaymentsStore(env);
  const orderDedupeKey = `ref_conv_order:${orderId}`;
  if (await payStore.get(orderDedupeKey)) return null;

  const raw = await payStore.get("doctor_referrals_store");
  const catalog = raw ? JSON.parse(raw) : {};
  const doc = catalog[code];
  if (!doc) return null;

  const gross = Math.max(0, Number(paidAmountInr || 0));
  const commPct = Math.max(0, Math.min(50, Number(doc.commissionPercent || 15)));
  const commissionInr = Math.round((gross * commPct) / 100);

  doc.conversionsCount = Number(doc.conversionsCount || 0) + 1;
  doc.grossRevenueInr = Number(doc.grossRevenueInr || 0) + gross;
  doc.commissionEarnedInr = Number(doc.commissionEarnedInr || 0) + commissionInr;
  doc.lastConversionAt = new Date().toISOString();
  catalog[code] = doc;
  await payStore.put("doctor_referrals_store", JSON.stringify(catalog));
  await payStore.put(orderDedupeKey, code);

  const logsRaw = await payStore.get("referral_attributions_log");
  const logs = logsRaw ? JSON.parse(logsRaw) : [];
  logs.unshift({
    id: `rat_${crypto.randomUUID().slice(0, 8)}`,
    type: "PURCHASE",
    code,
    doctorName: doc.doctorName,
    uid: uid || "",
    email: email || "",
    orderId,
    planId: planId || "",
    paidAmountInr: gross,
    commissionInr,
    timestamp: new Date().toISOString(),
  });
  await payStore.put("referral_attributions_log", JSON.stringify(logs.slice(0, 150)));
  return { code, commissionInr, doctorName: doc.doctorName };
}

// ---------------------------------------------------------------------------
// ADMIN ROUTES FOR CAMPAIGNS, RENEWALS & DOCTOR REFERRALS
// ---------------------------------------------------------------------------
export async function handleAdminGrowthRoutes(request, path, env, helpers, ctx) {
  const { adminJson, authenticateAdminRequest, readJsonKv, appendAuditLog, aggregateAllClients } = ctx;
  const payStore = helpers.getPaymentsStore(env);

  // 1. Push Campaigns
  if (request.method === "GET" && path === "/api/admin/campaigns") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_campaigns");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const campaigns = await readJsonKv(payStore, "admin_campaigns_store", []);
    return adminJson(request, env, {
      ok: true,
      campaigns,
      fcmConfigured: Boolean(env?.FCM_SERVER_KEY || helpers.getFirebaseServiceAccountCreds?.(env)),
      segments: VALID_SEGMENTS,
    });
  }

  if (request.method === "POST" && path === "/api/admin/campaigns") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_campaigns");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const body = await request.json().catch(() => ({}));
    const title = String(body.title || "").trim().slice(0, 90);
    const msgBody = String(body.body || "").trim().slice(0, 280);
    if (!title || !msgBody) {
      return adminJson(request, env, { ok: false, error: "Campaign title and notification message are required." }, 400);
    }

    const segment = sanitizeSegment(body.segment);
    const campaign = {
      id: `cmp_${crypto.randomUUID().slice(0, 8)}`,
      title,
      body: msgBody,
      ctaLabel: String(body.ctaLabel || "Open Maa See Care").trim().slice(0, 40),
      deepLinkTab: String(body.deepLinkTab || "HOME").trim().toUpperCase(),
      segment,
      priority: String(body.priority || "NORMAL").toUpperCase() === "URGENT" ? "URGENT" : "NORMAL",
      active: body.active !== false,
      expiresAt: body.expiresAt ? String(body.expiresAt).trim() : "",
      createdAt: new Date().toISOString(),
      createdBy: auth.staff.email,
      fcmStatus: "QUEUED_FOR_APK_PULL",
      fcmDetail: "",
    };

    if (body.sendFcm !== false) {
      const dispatch = await dispatchFcmCampaign(env, helpers, campaign);
      campaign.fcmStatus = dispatch.status;
      campaign.fcmProvider = dispatch.provider;
      campaign.fcmDetail = dispatch.detail;
    }

    const list = await readJsonKv(payStore, "admin_campaigns_store", []);
    const updated = [campaign, ...(Array.isArray(list) ? list : [])].slice(0, 80);
    await payStore.put("admin_campaigns_store", JSON.stringify(updated));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "BROADCAST_CAMPAIGN",
      target: campaign.segment,
      detail: `${campaign.title} (${campaign.fcmStatus})`,
    });
    return adminJson(request, env, { ok: true, campaign });
  }

  const cmpMatch = path.match(/^\/api\/admin\/campaigns\/([^/]+)$/);
  if ((request.method === "PUT" || request.method === "DELETE") && cmpMatch) {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_campaigns");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const id = decodeURIComponent(cmpMatch[1]);
    const list = await readJsonKv(payStore, "admin_campaigns_store", []);
    const idx = (Array.isArray(list) ? list : []).findIndex((c) => c.id === id);
    if (idx === -1) return adminJson(request, env, { ok: false, error: "Campaign not found." }, 404);

    if (request.method === "DELETE") {
      list.splice(idx, 1);
      await payStore.put("admin_campaigns_store", JSON.stringify(list));
      return adminJson(request, env, { ok: true });
    }
    const body = await request.json().catch(() => ({}));
    list[idx] = {
      ...list[idx],
      active: body.active !== undefined ? Boolean(body.active) : list[idx].active,
      title: body.title !== undefined ? String(body.title).trim().slice(0, 90) : list[idx].title,
      body: body.body !== undefined ? String(body.body).trim().slice(0, 280) : list[idx].body,
    };
    await payStore.put("admin_campaigns_store", JSON.stringify(list));
    return adminJson(request, env, { ok: true, campaign: list[idx] });
  }

  // 2. Automated WhatsApp Cloud Renewal Reminders
  if (request.method === "GET" && path === "/api/admin/renewals/overview") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_campaigns");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const [cfg, logs, { clients }] = await Promise.all([
      readJsonKv(payStore, "whatsapp_auto_config", {
        enabled: true,
        triggerDays: [7, 3, 1, 0],
        templateName: String(env?.WHATSAPP_TEMPLATE_NAME || "").trim(),
        languageMode: "BILINGUAL",
        autoRunDaily: true,
        lastRunAt: null,
      }),
      readJsonKv(payStore, "whatsapp_renewal_log", []),
      aggregateAllClients(env, helpers),
    ]);

    const dueClients = clients
      .filter((c) => c.isPremium && c.daysRemaining !== null && c.daysRemaining <= 7)
      .map((c) => ({
        uid: c.uid,
        accountId: c.accountId,
        fullName: c.fullName,
        mobileNumber: c.mobileNumber,
        activePlanId: c.activePlanId,
        daysRemaining: c.daysRemaining,
        message: buildRenewalReminderMessage(c, cfg.languageMode || "BILINGUAL"),
      }));

    return adminJson(request, env, {
      ok: true,
      config: cfg,
      whatsappCloudConfigured: Boolean(env?.WHATSAPP_CLOUD_TOKEN && env?.WHATSAPP_PHONE_NUMBER_ID),
      dueClients,
      logs: Array.isArray(logs) ? logs.slice(0, 80) : [],
    });
  }

  if (request.method === "PUT" && path === "/api/admin/renewals/config") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_campaigns");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const body = await request.json().catch(() => ({}));
    const current = await readJsonKv(payStore, "whatsapp_auto_config", {
      enabled: true,
      triggerDays: [7, 3, 1, 0],
      templateName: "",
      languageMode: "BILINGUAL",
      autoRunDaily: true,
    });
    const updated = {
      ...current,
      enabled: body.enabled !== undefined ? Boolean(body.enabled) : current.enabled,
      autoRunDaily: body.autoRunDaily !== undefined ? Boolean(body.autoRunDaily) : current.autoRunDaily,
      templateName: body.templateName !== undefined ? String(body.templateName).trim().slice(0, 80) : current.templateName,
      languageMode: ["BILINGUAL", "HI", "EN"].includes(String(body.languageMode || "").toUpperCase())
        ? String(body.languageMode).toUpperCase()
        : current.languageMode,
      updatedAt: new Date().toISOString(),
    };
    await payStore.put("whatsapp_auto_config", JSON.stringify(updated));
    return adminJson(request, env, { ok: true, config: updated });
  }

  if (request.method === "POST" && path === "/api/admin/renewals/run") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_campaigns");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const body = await request.json().catch(() => ({}));
    const summary = await runAutoRenewalSweep(env, helpers, ctx, {
      dryRun: Boolean(body.dryRun),
      force: Boolean(body.force),
      actor: auth.staff.email,
    });
    return adminJson(request, env, summary);
  }

  if (request.method === "POST" && path === "/api/admin/renewals/send-one") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_campaigns");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const body = await request.json().catch(() => ({}));
    const e164 = normalizeIndianPhoneE164(body.mobileNumber || body.phone || "");
    const text = String(body.message || "").trim();
    if (!e164 || !text) {
      return adminJson(request, env, { ok: false, error: "Valid client mobile number and message are required." }, 400);
    }
    const cfg = await readJsonKv(payStore, "whatsapp_auto_config", {});
    const dispatch = await sendWhatsAppCloudMessage(env, {
      toE164: e164,
      text,
      templateName: cfg.templateName || env?.WHATSAPP_TEMPLATE_NAME || "",
      clientName: body.fullName || "Member",
      planName: body.planId || "Care Plan",
      daysText: String(body.daysRemaining ?? "soon"),
    });
    const logs = await readJsonKv(payStore, "whatsapp_renewal_log", []);
    const row = {
      id: `ren_${crypto.randomUUID().slice(0, 8)}`,
      timestamp: new Date().toISOString(),
      uid: String(body.uid || ""),
      accountId: String(body.accountId || ""),
      fullName: String(body.fullName || "Member"),
      mobileNumber: String(body.mobileNumber || body.phone || ""),
      planId: String(body.planId || ""),
      status: dispatch.status,
      waLink: dispatch.waLink,
      detail: dispatch.detail,
      message: text,
    };
    await payStore.put("whatsapp_renewal_log", JSON.stringify([row, ...(Array.isArray(logs) ? logs : [])].slice(0, 150)));
    return adminJson(request, env, { ok: true, result: row });
  }

  // 3. Doctor / Partner Clinic Referral Portal
  if (request.method === "GET" && path === "/api/admin/referrals") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_referrals");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const [catalog, logs] = await Promise.all([
      readJsonKv(payStore, "doctor_referrals_store", {}),
      readJsonKv(payStore, "referral_attributions_log", []),
    ]);
    const doctors = Object.values(catalog).sort((a, b) => Number(b.commissionEarnedInr || 0) - Number(a.commissionEarnedInr || 0));
    const summary = doctors.reduce(
      (acc, d) => {
        acc.totalDoctors += 1;
        acc.totalSignups += Number(d.signupsCount || 0);
        acc.totalConversions += Number(d.conversionsCount || 0);
        acc.totalRevenueInr += Number(d.grossRevenueInr || 0);
        acc.totalCommissionEarnedInr += Number(d.commissionEarnedInr || 0);
        acc.totalCommissionPaidInr += Number(d.commissionPaidInr || 0);
        return acc;
      },
      { totalDoctors: 0, totalSignups: 0, totalConversions: 0, totalRevenueInr: 0, totalCommissionEarnedInr: 0, totalCommissionPaidInr: 0 }
    );
    return adminJson(request, env, { ok: true, summary, doctors, logs: Array.isArray(logs) ? logs.slice(0, 60) : [] });
  }

  if (request.method === "POST" && path === "/api/admin/referrals") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_referrals");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const body = await request.json().catch(() => ({}));
    const rawCode = String(body.code || "").trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "");
    const doctorName = String(body.doctorName || "").trim().slice(0, 90);
    const clinicName = String(body.clinicName || "").trim().slice(0, 110);
    if (rawCode.length < 3 || !doctorName) {
      return adminJson(request, env, { ok: false, error: "Referral code (min 3 alphanumeric chars) and doctor name are required." }, 400);
    }

    const catalog = await readJsonKv(payStore, "doctor_referrals_store", {});
    const existing = catalog[rawCode] || {};
    catalog[rawCode] = {
      code: rawCode,
      doctorName,
      clinicName: clinicName || existing.clinicName || "Partner Maternity Clinic",
      city: String(body.city || existing.city || "").trim().slice(0, 60),
      phone: String(body.phone || existing.phone || "").trim().slice(0, 20),
      email: String(body.email || existing.email || "").trim().toLowerCase().slice(0, 120),
      discountPercent: Math.max(0, Math.min(50, Number(body.discountPercent ?? existing.discountPercent ?? 10) || 0)),
      commissionPercent: Math.max(1, Math.min(50, Number(body.commissionPercent ?? existing.commissionPercent ?? 15) || 15)),
      active: body.active !== undefined ? Boolean(body.active) : existing.active ?? true,
      signupsCount: Number(existing.signupsCount || 0),
      conversionsCount: Number(existing.conversionsCount || 0),
      grossRevenueInr: Number(existing.grossRevenueInr || 0),
      commissionEarnedInr: Number(existing.commissionEarnedInr || 0),
      commissionPaidInr: Number(existing.commissionPaidInr || 0),
      createdAt: existing.createdAt || new Date().toISOString(),
      updatedAt: new Date().toISOString(),
      createdBy: existing.createdBy || auth.staff.email,
    };
    await payStore.put("doctor_referrals_store", JSON.stringify(catalog));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "UPSERT_DOCTOR_REFERRAL",
      target: rawCode,
      detail: `${doctorName} (Client -${catalog[rawCode].discountPercent}%, Comm ${catalog[rawCode].commissionPercent}%)`,
    });
    return adminJson(request, env, { ok: true, doctor: catalog[rawCode] });
  }

  const refMatch = path.match(/^\/api\/admin\/referrals\/([^/]+)$/);
  if ((request.method === "PUT" || request.method === "DELETE") && refMatch) {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_referrals");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const code = decodeURIComponent(refMatch[1]).trim().toUpperCase();
    const catalog = await readJsonKv(payStore, "doctor_referrals_store", {});
    if (!catalog[code]) return adminJson(request, env, { ok: false, error: "Doctor referral code not found." }, 404);

    if (request.method === "DELETE") {
      delete catalog[code];
      await payStore.put("doctor_referrals_store", JSON.stringify(catalog));
      await appendAuditLog(payStore, { actorEmail: auth.staff.email, actorRole: auth.staff.role, action: "DELETE_DOCTOR_REFERRAL", target: code });
      return adminJson(request, env, { ok: true });
    }

    const body = await request.json().catch(() => ({}));
    const doc = catalog[code];
    if (body.active !== undefined) doc.active = Boolean(body.active);
    if (body.discountPercent !== undefined) doc.discountPercent = Math.max(0, Math.min(50, Number(body.discountPercent) || 0));
    if (body.commissionPercent !== undefined) doc.commissionPercent = Math.max(1, Math.min(50, Number(body.commissionPercent) || 15));
    if (body.settlePayoutInr !== undefined) {
      const addPay = Math.max(0, Number(body.settlePayoutInr) || 0);
      const pending = Math.max(0, Number(doc.commissionEarnedInr || 0) - Number(doc.commissionPaidInr || 0));
      doc.commissionPaidInr = Number(doc.commissionPaidInr || 0) + Math.min(pending, addPay || pending);
      await appendAuditLog(payStore, {
        actorEmail: auth.staff.email,
        actorRole: auth.staff.role,
        action: "SETTLE_DOCTOR_PAYOUT",
        target: code,
        detail: `Paid ₹${Math.min(pending, addPay || pending)}`,
      });
    }
    doc.updatedAt = new Date().toISOString();
    catalog[code] = doc;
    await payStore.put("doctor_referrals_store", JSON.stringify(catalog));
    return adminJson(request, env, { ok: true, doctor: doc });
  }

  return null;
}
