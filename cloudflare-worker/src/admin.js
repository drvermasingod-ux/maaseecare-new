/**
 * Maa See Care — Admin & Staff Control Plane, Analytics, Hiring, RBAC & APK Remote Config Module
 * Imported by src/index.js
 */

import {
  getActiveCampaignsForApp,
  attributeReferralSignup,
  handleAdminGrowthRoutes,
} from "./growth.js";
import {
  getSecurityPolicy,
  handleAdminSecurityRoutes,
  recordThreatEvent,
  createEdgeSecurityChallenge,
  verifyAdminSecurityShield,
  hashClientIp,
  recordSpamStrikeAndMaybeBan,
} from "./security.js";
import {
  getEffectiveReferEarnConfig,
  handleReferEarnAdminAndAppRoutes,
} from "./referEarn.js";
import { handleAdminDeployRoutes } from "./deployTrigger.js";
import { handleAdminReviewRoutes } from "./reviews.js";

export const ALL_PERMISSIONS = [
  "view_analytics",
  "view_clients",
  "manage_memberships",
  "control_apk_features",
  "manage_payments",
  "download_reports",
  "manage_hiring",
  "manage_staff_access",
  "customize_ui",
  "apk_distribution",
  "manage_campaigns",
  "manage_referrals",
  "manage_security",
  "view_error_intelligence",
  "manage_error_proposals",
  "approve_error_fixes",
  "manage_error_settings",
];

export const PERMISSION_CATALOG = [
  { id: "view_analytics", label: "Dashboard & Graphs", description: "View app downloads, live clients, premium revenue & expiry charts" },
  { id: "view_clients", label: "Client Directory", description: "View client profiles, account IDs & plan expiry countdowns" },
  { id: "manage_memberships", label: "Memberships & Unblock", description: "Activate/extend/revoke client plans & unblock locked accounts" },
  { id: "control_apk_features", label: "APK Feature Controls", description: "Toggle AI voice, OCR, reminders, 4 journeys & Gemini models" },
  { id: "manage_payments", label: "Payments & Vouchers", description: "Configure gateways & create/toggle promo voucher codes" },
  { id: "download_reports", label: "Download Reports", description: "Export CSV, JSON & printable PDF reports" },
  { id: "manage_hiring", label: "Staff Hiring Portal", description: "Post jobs, review applicants & schedule interviews" },
  { id: "manage_staff_access", label: "Staff Access Control", description: "Create staff accounts, reset passwords & edit permission matrix" },
  { id: "customize_ui", label: "Custom UI & Theme", description: "Customize admin portal theme presets & APK announcement banner" },
  { id: "apk_distribution", label: "APK Access & Updates", description: "Manage APK download link, version force-update & maintenance lock" },
  { id: "manage_campaigns", label: "Push & WhatsApp Renewals", description: "Broadcast targeted push campaigns & automated WhatsApp expiry reminders" },
  { id: "manage_referrals", label: "Doctor & Clinic Referrals", description: "Manage partner doctor codes, discounts & commission payouts" },
  { id: "manage_security", label: "Cloudflare Cyber-Shield", description: "Monitor WAF attacks, manage rate limits & block malicious IPs" },
  { id: "view_error_intelligence", label: "Error Intelligence", description: "View client incidents, diagnostic evidence & fix impact" },
  { id: "manage_error_proposals", label: "Manage Error Fix Proposals", description: "Create and update isolated fix proposals" },
  { id: "approve_error_fixes", label: "Approve Error Fixes", description: "Approve or reject proposed fixes; approval does not bypass tests or release gates" },
  { id: "manage_error_settings", label: "Error Intelligence Settings", description: "Manage diagnostic capture and alert settings" },
];

export const ROLE_PRESETS = {
  SUPER_ADMIN: [...ALL_PERMISSIONS],
  OPERATIONS_MANAGER: [
    "view_analytics",
    "view_clients",
    "manage_memberships",
    "control_apk_features",
    "download_reports",
    "manage_hiring",
    "apk_distribution",
    "manage_campaigns",
    "manage_referrals",
    "manage_security",
  ],
  SUPPORT_STAFF: [
    "view_analytics",
    "view_clients",
    "manage_memberships",
    "download_reports",
    "manage_campaigns",
  ],
  FINANCE_ADMIN: [
    "view_analytics",
    "view_clients",
    "manage_payments",
    "download_reports",
    "manage_referrals",
  ],
  HR_COORDINATOR: [
    "view_analytics",
    "manage_hiring",
  ],
  MEDICAL_COORDINATOR: [
    "view_analytics",
    "view_clients",
    "control_apk_features",
    "manage_campaigns",
    "manage_referrals",
  ],
};

// Ephemeral fallback CSPRNG secret per isolate when ADMIN_SESSION_SECRET / ORDER_SIGNING_SECRET is unset
let _isolateRandomSecret = "";
function getIsolateRandomSecret() {
  if (!_isolateRandomSecret) {
    const bytes = new Uint8Array(32);
    crypto.getRandomValues(bytes);
    _isolateRandomSecret = Array.from(bytes)
      .map((b) => b.toString(16).padStart(2, "0"))
      .join("");
  }
  return _isolateRandomSecret;
}

export function getAdminSigningSecret(env) {
  return (
    String(
      env?.ADMIN_SESSION_SECRET ||
        env?.ORDER_SIGNING_SECRET ||
        env?.AUTH_SIGNING_SECRET ||
        ""
    ).trim() || getIsolateRandomSecret()
  );
}

const GOOGLE_OAUTH_JWKS_URL = "https://www.googleapis.com/oauth2/v3/certs";
let _googleJwksCache = { keys: [], fetchedAtMs: 0 };

function base64UrlDecodeBytes(str) {
  const norm = String(str || "").replace(/-/g, "+").replace(/_/g, "/");
  const pad = norm.length % 4 === 0 ? "" : "=".repeat(4 - (norm.length % 4));
  const bin = atob(norm + pad);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i += 1) out[i] = bin.charCodeAt(i);
  return out;
}

function base64UrlDecodeJson(str) {
  return JSON.parse(new TextDecoder().decode(base64UrlDecodeBytes(str)));
}

async function fetchGoogleOAuthJwks(env, forceRefresh = false) {
  const overrideRaw = String(env?.GOOGLE_JWKS_JSON || "").trim();
  if (overrideRaw) {
    const parsed = JSON.parse(overrideRaw);
    return Array.isArray(parsed?.keys) ? parsed.keys : [];
  }
  const nowMs = Date.now();
  if (!forceRefresh && _googleJwksCache.keys.length && nowMs - _googleJwksCache.fetchedAtMs < 3600_000) {
    return _googleJwksCache.keys;
  }
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 6000);
  try {
    const res = await fetch(GOOGLE_OAUTH_JWKS_URL, { signal: controller.signal });
    if (!res.ok) throw new Error(`Google JWKS fetch failed (${res.status})`);
    const data = await res.json();
    const keys = Array.isArray(data?.keys) ? data.keys : [];
    _googleJwksCache = { keys, fetchedAtMs: nowMs };
    return keys;
  } finally {
    clearTimeout(timer);
  }
}

async function verifyGoogleAdminIdToken(credential, env) {
  const expectedClientId = String(env?.GOOGLE_CLIENT_ID || "").trim();
  if (!expectedClientId) {
    return { ok: false, status: 503, error: "Google Sign-In is not configured yet (set GOOGLE_CLIENT_ID in Cloudflare)." };
  }
  const token = String(credential || "").trim();
  const parts = token.split(".");
  if (parts.length !== 3) {
    return { ok: false, status: 401, error: "Invalid Google ID token format." };
  }
  let header;
  let claims;
  try {
    header = base64UrlDecodeJson(parts[0]);
    claims = base64UrlDecodeJson(parts[1]);
  } catch {
    return { ok: false, status: 401, error: "Malformed Google ID token." };
  }
  if (header?.alg !== "RS256" || !header?.kid) {
    return { ok: false, status: 401, error: "Unsupported Google token signature algorithm." };
  }
  let keys;
  try {
    keys = await fetchGoogleOAuthJwks(env, false);
  } catch (err) {
    const msg = err?.name === "AbortError" ? "Google verification took too long. Please retry." : (err?.message || "Unable to reach Google signing keys.");
    return { ok: false, status: 504, error: msg };
  }
  let jwk = keys.find((k) => k && k.kid === header.kid && k.kty === "RSA");
  if (!jwk && !String(env?.GOOGLE_JWKS_JSON || "").trim()) {
    // Handle Google key rotation immediately without waiting for 1-hour cache expiry
    try {
      keys = await fetchGoogleOAuthJwks(env, true);
      jwk = keys.find((k) => k && k.kid === header.kid && k.kty === "RSA");
    } catch {
      // fall through to unrecognized key error
    }
  }
  if (!jwk) {
    return { ok: false, status: 401, error: "Google token signing key not recognized." };
  }
  try {
    const pubKey = await crypto.subtle.importKey(
      "jwk",
      jwk,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["verify"]
    );
    const signingInput = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
    const sigBytes = base64UrlDecodeBytes(parts[2]);
    const sigValid = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", pubKey, sigBytes, signingInput);
    if (!sigValid) {
      return { ok: false, status: 401, error: "Google token signature verification failed." };
    }
  } catch {
    return { ok: false, status: 401, error: "Google token signature check error." };
  }

  const nowSec = Math.floor(Date.now() / 1000);
  const validIss = claims.iss === "https://accounts.google.com" || claims.iss === "accounts.google.com";
  if (!validIss) return { ok: false, status: 401, error: "Invalid Google token issuer." };
  if (claims.aud !== expectedClientId) return { ok: false, status: 401, error: "Google token audience mismatch." };
  if (!claims.exp || Number(claims.exp) + 60 <= nowSec) return { ok: false, status: 401, error: "Google sign-in token expired. Please try again." };
  if (claims.nbf && Number(claims.nbf) > nowSec + 60) return { ok: false, status: 401, error: "Google token not yet valid." };
  const email = String(claims.email || "").trim().toLowerCase();
  if (!email || claims.email_verified !== true) {
    return { ok: false, status: 401, error: "Google account email must be verified." };
  }
  return {
    ok: true,
    email,
    name: String(claims.name || email.split("@")[0]).trim(),
    sub: String(claims.sub || "").trim(),
  };
}

export function sanitizePermissions(perms, role = "SUPPORT_STAFF") {
  if (String(role).toUpperCase() === "SUPER_ADMIN") {
    return [...ALL_PERMISSIONS];
  }
  const list = Array.isArray(perms) ? perms : [];
  const valid = list.filter((p) => ALL_PERMISSIONS.includes(String(p)));
  return Array.from(new Set(valid));
}

export function getDefaultApkConfig(env) {
  const rawGateways = String(env?.ACTIVE_PAYMENT_GATEWAY || "YOUPI,RAZORPAY,CASHFREE,MOBIKWIK,UPI")
    .split(",")
    .map((s) => s.trim().toUpperCase())
    .filter(Boolean);
  return {
    apkAccess: {
      accessMode: "OPEN", // OPEN | MAINTENANCE_LOCK | FORCE_UPDATE
      latestVersionCode: 1,
      latestVersionName: "1.0.0",
      minSupportedVersionCode: 1,
      apkDownloadUrl: "",
      apkDownloadEnabled: true,
      comingSoonMessage: "Coming Soon — Official Maa See Care Android APK release is being prepared for your clinic.",
      sha256Checksum: "",
      releaseNotes: "Maa See Care Android APK — 4 Journeys AI Assistant, OCR Reports & Secure Payments.",
      maintenanceTitle: "Scheduled Care Upgrade",
      maintenanceMessage: "Maa See Care is currently undergoing brief maintenance. Please check back shortly.",
    },
    featureControls: {
      aiVoiceEnabled: true,
      ocrReportsEnabled: true,
      remindersEnabled: true,
      partnerSharingEnabled: true,
      cryObservationPreviewEnabled: true,
    },
    aiGovernance: {
      aiProvider: "Firebase AI Logic (Gemini)",
      primaryModelId: "gemini-4-hydrogen",
      fallbackModelId: "gemini-3.5-flash-lite",
      maxMemoryItemsInPrompt: 12,
      offlineFallbackEnabled: true,
      enforceEncryptedLocalCache: true,
      enforcePartnerConsentGate: true,
      journeyConfigs: {
        PREGNANT: {
          journeyType: "PREGNANT",
          enabled: true,
          voiceEnabled: true,
          ocrEnabled: true,
          remindersEnabled: true,
          languageOverride: "USER_CHOICE",
          personaStyle: "WARM_NURTURING",
          safetyStrictness: "STRICT_CLINICAL_GUARD",
          requireActiveMembership: false,
        },
        CONCEIVE: {
          journeyType: "CONCEIVE",
          enabled: true,
          voiceEnabled: true,
          ocrEnabled: true,
          remindersEnabled: true,
          languageOverride: "USER_CHOICE",
          personaStyle: "WARM_NURTURING",
          safetyStrictness: "STRICT_CLINICAL_GUARD",
          requireActiveMembership: false,
        },
        IVF_IUI: {
          journeyType: "IVF_IUI",
          enabled: true,
          voiceEnabled: true,
          ocrEnabled: true,
          remindersEnabled: true,
          languageOverride: "USER_CHOICE",
          personaStyle: "CALM_CLINICAL",
          safetyStrictness: "STRICT_CLINICAL_GUARD",
          requireActiveMembership: false,
        },
        POSTPARTUM: {
          journeyType: "POSTPARTUM",
          enabled: true,
          voiceEnabled: true,
          ocrEnabled: true,
          remindersEnabled: true,
          languageOverride: "USER_CHOICE",
          personaStyle: "WARM_NURTURING",
          safetyStrictness: "STRICT_CLINICAL_GUARD",
          requireActiveMembership: false,
        },
      },
    },
    paymentConfig: {
      enabledGateways: rawGateways.length ? rawGateways : ["YOUPI", "RAZORPAY", "CASHFREE", "MOBIKWIK", "UPI"],
      primaryGateway: rawGateways[0] || "YOUPI",
      merchantDisplayName: env?.UPI_MERCHANT_NAME || "Maa See Care",
      fallbackUpiVpa: env?.UPI_VPA || "",
    },
    freeTrialConfig: {
      enabled: true,
      durationDays: 7,
      reminderDaysLeft: [3, 2, 1],
      voicePitchBaby: 1.25,
      allowAutoTrialOnSignup: true,
      quietHoursEnabled: true,
      quietHoursStartHour: 21,
      quietHoursEndHour: 8,
      babyReminderTemplateHi: "Mama, humara free trial khatam hone wala hai — sirf {days} din baki hain! Aap Papa ko bolkar recharge karva lo, jisse hum aur bahut saari baatein karein aur main aapki care karti rahoon.",
      babyReminderTemplateEn: "Mama, our free trial has only {days} day(s) left! Please ask Papa to recharge soon so we can keep talking and growing together.",
    },
    updatedAt: null,
    updatedBy: null,
  };
}

export const PLAN_ACCESS_FEATURE_CATALOG = [
  { id: "aiVoice", label: "AI Voice Assistant & Check-ins", shortLabel: "AI Voice" },
  { id: "ocrReports", label: "Medical Report OCR & Lab Insights", shortLabel: "OCR Reports" },
  { id: "reminders", label: "Medicine & Scan Alarms", shortLabel: "Reminders" },
  { id: "partnerSharing", label: "Husband / Partner View", shortLabel: "Partner Mode" },
  { id: "cryGuide", label: "Newborn Cry Observation Guide", shortLabel: "Cry Guide" },
  { id: "doctorPdfExport", label: "Doctor Summary PDF Export", shortLabel: "Doctor PDF" },
  { id: "unlimitedAiChat", label: "Unlimited Gemini AI Q&A", shortLabel: "Unlimited AI" },
];

const LEGACY_PLAN_ALIASES = {
  MONTHLY_CARE: "PREGNANT_CARE",
  QUARTERLY_MATERNAL: "IVF_CARE",
  ANNUAL_FAMILY: "ALL_JOURNEYS_BUNDLE",
};

const DEFAULT_PLAN_EXTRAS = {
  PREGNANT_CARE: {
    titleHi: "गर्भावस्था केयर प्लान",
    badgeEn: "I'm Pregnant • 90 Days • Solo",
    maxSharedMembers: 0,
    highlights: [
      "AI Baby Voice & Weekly Trimester Check-ins",
      "Ultrasound & Lab Report OCR Insights",
      "Medicine & Antenatal Visit Reminders",
      "Hospital Bag Checklist + Doctor PDF",
    ],
    access: {
      aiVoice: true,
      ocrReports: true,
      reminders: true,
      partnerSharing: false,
      cryGuide: false,
      doctorPdfExport: true,
      unlimitedAiChat: true,
    },
  },
  CONCEIVE_CARE: {
    titleHi: "गर्भधारण व फर्टिलिटी प्लान",
    badgeEn: "Trying to Conceive • 90 Days • Solo",
    maxSharedMembers: 0,
    highlights: [
      "Ovulation & Fertility Window AI Companion",
      "AMH / Thyroid / Follicular Scan OCR Insights",
      "Folic Acid & Cycle Tracking Alarms",
      "Cycle Calendar + Doctor PDF Summary",
    ],
    access: {
      aiVoice: true,
      ocrReports: true,
      reminders: true,
      partnerSharing: false,
      cryGuide: false,
      doctorPdfExport: true,
      unlimitedAiChat: true,
    },
  },
  IVF_CARE: {
    titleHi: "IUI / IVF ट्रीटमेंट प्लान (1 शेयर)",
    badgeEn: "IUI / IVF • 90 Days • Share 1 Person (Husband)",
    maxSharedMembers: 1,
    highlights: [
      "Exact Protocol, Injection & Trigger Shot Alarms",
      "Beta-hCG & Embryo Report OCR Analysis",
      "1-Person Husband Sync (Trigger Alerts & Clinic Visits)",
      "Calm Clinical AI Support + Doctor PDF",
    ],
    access: {
      aiVoice: true,
      ocrReports: true,
      reminders: true,
      partnerSharing: true,
      cryGuide: false,
      doctorPdfExport: true,
      unlimitedAiChat: true,
    },
  },
  POSTPARTUM_CARE: {
    titleHi: "प्रसवोत्तर माँ-शिशु प्लान",
    badgeEn: "Postpartum • 90 Days • Solo",
    maxSharedMembers: 0,
    highlights: [
      "Newborn Cry Observation & Soothing Guide",
      "Feeding, Diaper & Vaccination Alarms",
      "Postpartum Recovery AI Coach + OCR",
      "Pediatric PDF Summary",
    ],
    access: {
      aiVoice: true,
      ocrReports: true,
      reminders: true,
      partnerSharing: false,
      cryGuide: true,
      doctorPdfExport: true,
      unlimitedAiChat: true,
    },
  },
  COUPLE_SHARE_PLAN: {
    titleHi: "कपल केयर प्लान (पति के साथ 1 शेयर)",
    badgeEn: "All 4 Sections • 90 Days • Share 1 Person (Husband)",
    maxSharedMembers: 1,
    highlights: [
      "Share Live Care with Husband (1 Extra Login Seat)",
      "Live Contraction Timer & IVF Trigger Shot Alerts",
      "Missed-Dose Notifications + Shared Reports",
      "1-Tap Care Status Updates & Emergency SOS Card",
    ],
    access: {
      aiVoice: true,
      ocrReports: true,
      reminders: true,
      partnerSharing: true,
      cryGuide: true,
      doctorPdfExport: true,
      unlimitedAiChat: true,
    },
  },
  FAMILY_CIRCLE_PLAN: {
    titleHi: "फैमिली सर्कल प्लान (पति + 2 परिवार सदस्य)",
    badgeEn: "All 4 Sections • 90 Days • Share 3 Persons (Husband + 2 Family)",
    maxSharedMembers: 3,
    highlights: [
      "Add Husband + 2 Family Members (3 Extra Free Logins)",
      "Husband Mode + Mother/Saas Hindi Voice Summary",
      "Live Contraction Sync, IVF/TTC Sync & Night-Shift Baby Log",
      "All 4 Journeys + Cry Guide + Unlimited AI & Doctor PDF",
    ],
    access: {
      aiVoice: true,
      ocrReports: true,
      reminders: true,
      partnerSharing: true,
      cryGuide: true,
      doctorPdfExport: true,
      unlimitedAiChat: true,
    },
  },
  ALL_JOURNEYS_BUNDLE: {
    titleHi: "सभी 4 सेक्शन वार्षिक पास (3 शेयर)",
    badgeEn: "All 4 Sections • 365 Days • Share 3 Persons",
    maxSharedMembers: 3,
    highlights: [
      "Unlocks Pregnancy, Conceive, IVF & Postpartum",
      "3 Family Share Seats (Husband + 2 Family Members)",
      "Unlimited Gemini AI Voice & Medical OCR",
      "Full 365-Day Family Continuity Pass",
    ],
    access: {
      aiVoice: true,
      ocrReports: true,
      reminders: true,
      partnerSharing: true,
      cryGuide: true,
      doctorPdfExport: true,
      unlimitedAiChat: true,
    },
  },
};

function sanitizePlanAccess(raw, fallback = {}) {
  const src = raw && typeof raw === "object" ? raw : {};
  return {
    aiVoice: src.aiVoice !== undefined ? Boolean(src.aiVoice) : (fallback.aiVoice !== false),
    ocrReports: src.ocrReports !== undefined ? Boolean(src.ocrReports) : (fallback.ocrReports !== false),
    reminders: src.reminders !== undefined ? Boolean(src.reminders) : (fallback.reminders !== false),
    partnerSharing: src.partnerSharing !== undefined ? Boolean(src.partnerSharing) : (fallback.partnerSharing !== false),
    cryGuide: src.cryGuide !== undefined ? Boolean(src.cryGuide) : Boolean(fallback.cryGuide),
    doctorPdfExport: src.doctorPdfExport !== undefined ? Boolean(src.doctorPdfExport) : (fallback.doctorPdfExport !== false),
    unlimitedAiChat: src.unlimitedAiChat !== undefined ? Boolean(src.unlimitedAiChat) : (fallback.unlimitedAiChat !== false),
  };
}

function enrichDefaultPlan(basePlan) {
  const extras = DEFAULT_PLAN_EXTRAS[basePlan.id] || {};
  const maxSharedMembers = Math.max(0, Math.min(10, Number(basePlan.maxSharedMembers ?? extras.maxSharedMembers ?? 0)));
  return {
    id: basePlan.id,
    title: basePlan.title,
    titleHi: basePlan.titleHi || extras.titleHi || basePlan.title,
    badgeEn: basePlan.badgeEn || extras.badgeEn || `${basePlan.journeyScope} • ${basePlan.durationDays} Days`,
    amountInr: Number(basePlan.amountInr || 399),
    durationDays: Number(basePlan.durationDays || 90),
    journeyScope: String(basePlan.journeyScope || "PREGNANT").toUpperCase(),
    maxSharedMembers,
    active: true,
    isDefault: true,
    highlights: Array.isArray(extras.highlights) ? [...extras.highlights] : [],
    access: sanitizePlanAccess(extras.access, {
      partnerSharing: maxSharedMembers > 0,
      cryGuide: basePlan.journeyScope === "POSTPARTUM" || basePlan.journeyScope === "ALL",
    }),
    updatedAt: null,
    updatedBy: null,
  };
}

export async function getEffectivePlanCatalog(env, helpers) {
  const store = helpers.getPaymentsStore(env);
  const baseCatalog = {};
  for (const [id, p] of Object.entries(helpers?.PLANS_INR || {})) {
    baseCatalog[id] = enrichDefaultPlan(p);
  }
  const overrides = await readJsonKv(store, "admin_plans_catalog", {});
  if (overrides && typeof overrides === "object" && !Array.isArray(overrides)) {
    for (const [rawId, val] of Object.entries(overrides)) {
      if (!val || typeof val !== "object") continue;
      const id = String(val.id || rawId).trim().toUpperCase();
      if (!id) continue;
      const prev = baseCatalog[id];
      const scope = String(val.journeyScope || prev?.journeyScope || "PREGNANT").toUpperCase();
      const dur = Math.max(1, Number(val.durationDays || prev?.durationDays || 90));
      const access = sanitizePlanAccess(val.access, prev?.access || {});
      const rawShares = val.maxSharedMembers !== undefined ? Number(val.maxSharedMembers) : Number(prev?.maxSharedMembers ?? (access.partnerSharing ? 1 : 0));
      const maxSharedMembers = Math.max(0, Math.min(10, Number.isFinite(rawShares) ? Math.round(rawShares) : 0));
      baseCatalog[id] = {
        id,
        title: String(val.title || prev?.title || id).trim(),
        titleHi: String(val.titleHi || prev?.titleHi || val.title || id).trim(),
        badgeEn: String(val.badgeEn || prev?.badgeEn || `${scope} • ${dur} Days`).trim(),
        amountInr: Math.max(1, Number(val.amountInr ?? prev?.amountInr ?? 399)),
        durationDays: dur,
        journeyScope: ["PREGNANT", "CONCEIVE", "IVF_IUI", "POSTPARTUM", "ALL"].includes(scope) ? scope : "PREGNANT",
        maxSharedMembers,
        active: val.active !== false,
        isDefault: Boolean(prev?.isDefault),
        highlights: Array.isArray(val.highlights)
          ? val.highlights.map((h) => String(h).trim()).filter(Boolean).slice(0, 8)
          : (prev?.highlights || []),
        access: { ...access, partnerSharing: maxSharedMembers > 0 ? true : access.partnerSharing },
        updatedAt: val.updatedAt || prev?.updatedAt || null,
        updatedBy: val.updatedBy || prev?.updatedBy || null,
      };
    }
  }
  return baseCatalog;
}

export async function resolveEffectivePlan(env, helpers, planId, opts = {}) {
  const raw = String(planId || "PREGNANT_CARE").trim().toUpperCase();
  const mappedId = LEGACY_PLAN_ALIASES[raw] || raw;
  const catalog = await getEffectivePlanCatalog(env, helpers);
  const found = catalog[mappedId] || null;
  if (!found) return null;
  if (!opts.includePaused && found.active === false) return null;
  return found;
}

export function getDefaultUiTheme() {
  return {
    preset: "royal-lavender",
    accentColor: "#5B46C6",
    secondaryAccent: "#D81B60",
    darkMode: false,
    density: "comfortable",
    borderRadiusPx: 16,
    portalTitle: "Maa See Care Command Center",
    portalSubtitle: "Admin & Clinical Operations Portal",
    apkBanner: {
      enabled: false,
      title: "",
      subtitle: "",
      badge: "NEW",
      accentColorHex: "#5B46C6",
    },
    updatedAt: null,
  };
}

export function adminCorsHeaders(request, env) {
  const reqOrigin = request.headers.get("Origin");
  const url = new URL(request.url);
  const headers = {
    "Content-Type": "application/json; charset=utf-8",
    "Vary": "Origin",
    "Cache-Control": "no-store",
  };
  if (reqOrigin) {
    const defaultOrigins = [
      "https://maaseecare-new.pages.dev",
      "https://maaseecare-6f0.pages.dev",
    ];
    const envOrigins = String(env?.ADMIN_ALLOWED_ORIGINS || "")
      .split(",")
      .map((s) => s.trim())
      .filter(Boolean);
    const allowlist = Array.from(new Set([...defaultOrigins, ...envOrigins]));
    const isProjectPagesPreview = reqOrigin.startsWith("https://") && reqOrigin.endsWith(".maaseecare-new.pages.dev") && reqOrigin.split(".").length === 4;
    if (reqOrigin === url.origin || allowlist.includes(reqOrigin) || isProjectPagesPreview) {
      headers["Access-Control-Allow-Origin"] = reqOrigin;
      headers["Access-Control-Allow-Methods"] = "GET, POST, PUT, DELETE, OPTIONS";
      headers["Access-Control-Allow-Headers"] = "Content-Type, Authorization";
      headers["Access-Control-Max-Age"] = "86400";
    }
  }
  return headers;
}

export function adminJson(request, env, body, status = 200) {
  return new Response(JSON.stringify(body, null, 2), {
    status,
    headers: adminCorsHeaders(request, env),
  });
}

async function readJsonKv(store, key, fallback) {
  const raw = await store.get(key);
  if (!raw) return fallback;
  try {
    return JSON.parse(raw);
  } catch {
    return fallback;
  }
}

async function appendIndexId(store, indexKey, itemId, maxItems = 2000) {
  const clean = String(itemId || "").trim();
  if (!clean) return;
  const list = await readJsonKv(store, indexKey, []);
  const arr = Array.isArray(list) ? list : [];
  if (!arr.includes(clean)) {
    arr.unshift(clean);
    await store.put(indexKey, JSON.stringify(arr.slice(0, maxItems)));
  }
}

async function appendAuditLog(store, { actorEmail, actorRole, action, target = "", detail = "" }) {
  const logs = await readJsonKv(store, "admin_audit_logs", []);
  const arr = Array.isArray(logs) ? logs : [];
  arr.unshift({
    id: `aud_${Date.now()}_${crypto.randomUUID().slice(0, 6)}`,
    timestamp: new Date().toISOString(),
    actorEmail: String(actorEmail || "system"),
    actorRole: String(actorRole || "ADMIN"),
    action: String(action || ""),
    target: String(target || ""),
    detail: String(detail || "").slice(0, 240),
  });
  await store.put("admin_audit_logs", JSON.stringify(arr.slice(0, 200)));
}

function deepMergeApkConfig(base, override) {
  if (!override || typeof override !== "object") return base;
  const mergedJourneys = { ...base.aiGovernance.journeyConfigs };
  if (override.aiGovernance?.journeyConfigs) {
    for (const [k, v] of Object.entries(override.aiGovernance.journeyConfigs)) {
      if (mergedJourneys[k] && v && typeof v === "object") {
        mergedJourneys[k] = { ...mergedJourneys[k], ...v, journeyType: k };
      }
    }
  }
  return {
    apkAccess: { ...base.apkAccess, ...(override.apkAccess || {}) },
    featureControls: { ...base.featureControls, ...(override.featureControls || {}) },
    aiGovernance: {
      ...base.aiGovernance,
      ...(override.aiGovernance || {}),
      journeyConfigs: mergedJourneys,
    },
    paymentConfig: {
      ...base.paymentConfig,
      ...(override.paymentConfig || {}),
      enabledGateways: Array.isArray(override.paymentConfig?.enabledGateways) && override.paymentConfig.enabledGateways.length
        ? override.paymentConfig.enabledGateways
        : base.paymentConfig.enabledGateways,
    },
    freeTrialConfig: normalizeFreeTrialConfig({
      ...base.freeTrialConfig,
      ...(override.freeTrialConfig || {}),
    }),
    updatedAt: override.updatedAt || base.updatedAt,
    updatedBy: override.updatedBy || base.updatedBy,
  };
}

function normalizeFreeTrialConfig(raw) {
  const durationDays = Math.max(1, Math.min(60, Math.round(Number(raw?.durationDays ?? 7) || 7)));
  const voicePitchBaby = Math.max(1.0, Math.min(1.5, Number(raw?.voicePitchBaby ?? 1.25) || 1.25));
  const rawList = Array.isArray(raw?.reminderDaysLeft)
    ? raw.reminderDaysLeft
    : String(raw?.reminderDaysLeft || "3,2,1")
        .split(",")
        .map((s) => Number(String(s).trim()));
  const cleanedReminders = Array.from(
    new Set(
      rawList
        .map((n) => Math.round(Number(n)))
        .filter((n) => Number.isFinite(n) && n >= 1 && n <= durationDays)
    )
  ).sort((a, b) => b - a);
  const quietHoursStartHour = Math.max(0, Math.min(23, Math.round(Number(raw?.quietHoursStartHour ?? 21))));
  const quietHoursEndHour = Math.max(0, Math.min(23, Math.round(Number(raw?.quietHoursEndHour ?? 8))));
  return {
    enabled: raw?.enabled !== false,
    durationDays,
    reminderDaysLeft: cleanedReminders.length ? cleanedReminders : [Math.min(3, durationDays), 2, 1].filter((v, i, a) => v >= 1 && v <= durationDays && a.indexOf(v) === i),
    voicePitchBaby: Number(voicePitchBaby.toFixed(2)),
    allowAutoTrialOnSignup: raw?.allowAutoTrialOnSignup !== false,
    quietHoursEnabled: raw?.quietHoursEnabled !== false,
    quietHoursStartHour,
    quietHoursEndHour,
    babyReminderTemplateHi: String(
      raw?.babyReminderTemplateHi ||
        "Mama, humara free trial khatam hone wala hai — sirf {days} din baki hain! Aap Papa ko bolkar recharge karva lo, jisse hum aur bahut saari baatein karein aur main aapki care karti rahoon."
    ).trim().slice(0, 420),
    babyReminderTemplateEn: String(
      raw?.babyReminderTemplateEn ||
        "Mama, our free trial has only {days} day(s) left! Please ask Papa to recharge soon so we can keep talking and growing together."
    ).trim().slice(0, 420),
  };
}

async function sha256HexAdmin(text) {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(String(text || "")));
  return Array.from(new Uint8Array(buf))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function defaultTrialAnalytics() {
  return {
    trialsStarted: 0,
    abuseBlockedReuses: 0,
    remindersSpokenDay3: 0,
    remindersSpokenDay2: 0,
    remindersSpokenDay1: 0,
    remindersSpokenExpired: 0,
    bestPlanAsked: 0,
    papaWhatsappShares: 0,
    voiceCouponApplied: 0,
    voiceCheckoutOpened: 0,
    conversionsTotal: 0,
    conversionsFromDay3: 0,
    conversionsFromDay2: 0,
    conversionsFromDay1: 0,
    conversionsFromExpired: 0,
    conversionsDirectTrial: 0,
    updatedAt: null,
  };
}

export async function recordTrialAnalyticsEvent(env, helpers, eventName, extra = {}) {
  const payStore = helpers.getPaymentsStore(env);
  const stats = {
    ...defaultTrialAnalytics(),
    ...(await readJsonKv(payStore, "trial_conversion_analytics", {})),
  };
  const ev = String(eventName || "").trim().toUpperCase();
  const daysLeft = Number(extra?.daysLeft);
  if (ev === "TRIAL_STARTED") stats.trialsStarted += 1;
  else if (ev === "ABUSE_REUSE_LOCKED") stats.abuseBlockedReuses += 1;
  else if (ev === "BEST_PLAN_ASKED") stats.bestPlanAsked += 1;
  else if (ev === "PAPA_WHATSAPP_SHARED") stats.papaWhatsappShares += 1;
  else if (ev === "VOICE_COUPON_APPLIED") stats.voiceCouponApplied += 1;
  else if (ev === "CHECKOUT_OPENED") stats.voiceCheckoutOpened += 1;
  else if (ev === "REMINDER_SPOKEN") {
    if (daysLeft === 3) stats.remindersSpokenDay3 += 1;
    else if (daysLeft === 2) stats.remindersSpokenDay2 += 1;
    else if (daysLeft === 1) stats.remindersSpokenDay1 += 1;
    else if (daysLeft <= 0) stats.remindersSpokenExpired += 1;
  }
  stats.updatedAt = new Date().toISOString();
  await payStore.put("trial_conversion_analytics", JSON.stringify(stats));
  return stats;
}

export async function recordTrialConversion(env, helpers, uid) {
  if (!uid) return;
  const authStore = helpers.getAuthStore(env);
  const payStore = helpers.getPaymentsStore(env);
  const meta = await readJsonKv(authStore, `client_meta:${uid}`, null);
  if (!meta || meta.trialConvertedAt) return;
  const stats = {
    ...defaultTrialAnalytics(),
    ...(await readJsonKv(payStore, "trial_conversion_analytics", {})),
  };
  stats.conversionsTotal += 1;
  const stage = meta.lastTrialReminderStage;
  if (stage === 3) stats.conversionsFromDay3 += 1;
  else if (stage === 2) stats.conversionsFromDay2 += 1;
  else if (stage === 1) stats.conversionsFromDay1 += 1;
  else if (stage === 0) stats.conversionsFromExpired += 1;
  else stats.conversionsDirectTrial += 1;
  stats.updatedAt = new Date().toISOString();
  await payStore.put("trial_conversion_analytics", JSON.stringify(stats));
  await authStore.put(
    `client_meta:${uid}`,
    JSON.stringify({ ...meta, trialConvertedAt: stats.updatedAt })
  );
}

function escapeHtmlSafe(val) {
  return String(val || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function computeServerTrialStatus(trialStartedAt, authTier, freeTrialConfig, nowMs = Date.now()) {
  const cfg = normalizeFreeTrialConfig(freeTrialConfig || {});
  const totalDays = cfg.durationDays;
  const isPaid = String(authTier || "").toUpperCase() === "ACTIVE";
  if (isPaid) {
    return {
      enabled: cfg.enabled,
      active: false,
      isExpired: false,
      totalDays,
      daysRemaining: 0,
      trialStartedAt: String(trialStartedAt || ""),
      expiresAt: "",
      shouldSpeakReminder: false,
    };
  }
  if (!cfg.enabled) {
    return {
      enabled: false,
      active: false,
      isExpired: false,
      totalDays,
      daysRemaining: 0,
      trialStartedAt: String(trialStartedAt || ""),
      expiresAt: "",
      shouldSpeakReminder: false,
    };
  }
  const startMs = trialStartedAt ? Date.parse(String(trialStartedAt)) : NaN;
  if (Number.isNaN(startMs)) {
    return {
      enabled: true,
      active: false,
      isExpired: false,
      totalDays,
      daysRemaining: totalDays,
      trialStartedAt: "",
      expiresAt: "",
      shouldSpeakReminder: false,
    };
  }
  const expiresMs = startMs + totalDays * 86400000;
  const remainingMs = expiresMs - nowMs;
  const daysRemaining = remainingMs <= 0 ? 0 : Math.ceil(remainingMs / 86400000);
  const active = remainingMs > 0;
  const isExpired = remainingMs <= 0;
  return {
    enabled: true,
    active,
    isExpired,
    totalDays,
    daysRemaining,
    trialStartedAt: new Date(startMs).toISOString(),
    expiresAt: new Date(expiresMs).toISOString(),
    shouldSpeakReminder: active && cfg.reminderDaysLeft.includes(daysRemaining),
  };
}

export async function getEffectiveApkConfig(env, helpers) {
  const store = helpers.getPaymentsStore(env);
  const defaults = getDefaultApkConfig(env);
  const saved = await readJsonKv(store, "admin_config:apk", null);
  return deepMergeApkConfig(defaults, saved);
}

export async function getEffectiveUiTheme(env, helpers) {
  const store = helpers.getPaymentsStore(env);
  const defaults = getDefaultUiTheme();
  const saved = await readJsonKv(store, "admin_config:ui_theme", null);
  if (!saved) return defaults;
  return {
    ...defaults,
    ...saved,
    apkBanner: { ...defaults.apkBanner, ...(saved.apkBanner || {}) },
  };
}

export async function getAdminVoucherCatalog(env, helpers) {
  const store = helpers.getPaymentsStore(env);
  const dynamic = await readJsonKv(store, "admin_vouchers_catalog", {});
  return dynamic && typeof dynamic === "object" && !Array.isArray(dynamic) ? dynamic : {};
}

export function computePlanExpiry(planActivatedAt, activePlanId, membershipTier, plansMap) {
  const isPremium = String(membershipTier || "").toUpperCase() === "ACTIVE" && Boolean(activePlanId);
  if (!isPremium) {
    return {
      isPremium: false,
      expiresAt: null,
      daysRemaining: null,
      expiryBucket: "FREE",
    };
  }
  const plan = plansMap[activePlanId] || plansMap.PREGNANT_CARE;
  const durationDays = Number(plan?.durationDays || 90);
  const parsedMs = planActivatedAt ? Date.parse(String(planActivatedAt)) : NaN;
  if (Number.isNaN(parsedMs)) {
    return {
      isPremium: true,
      expiresAt: null,
      daysRemaining: durationDays,
      expiryBucket: durationDays > 30 ? "HEALTHY_30_PLUS" : "UPCOMING_16_30",
    };
  }
  const expiresMs = parsedMs + durationDays * 86400 * 1000;
  const diffDays = Math.ceil((expiresMs - Date.now()) / (86400 * 1000));
  let bucket = "HEALTHY_30_PLUS";
  if (diffDays <= 0) bucket = "EXPIRED";
  else if (diffDays <= 3) bucket = "CRITICAL_0_3";
  else if (diffDays <= 7) bucket = "WARNING_4_7";
  else if (diffDays <= 15) bucket = "SOON_8_15";
  else if (diffDays <= 30) bucket = "UPCOMING_16_30";

  return {
    isPremium: true,
    expiresAt: new Date(expiresMs).toISOString(),
    daysRemaining: diffDays,
    expiryBucket: bucket,
  };
}

// Record client registration / login / payment / allocation into KV directory for real-time Admin visibility
export async function recordClientDirectoryEntry(env, helpers, entry, opts = {}) {
  const authStore = helpers.getAuthStore(env);
  const uid = String(entry?.uid || "").trim();
  const email = String(entry?.email || "").trim().toLowerCase();
  if (email) {
    await appendIndexId(authStore, "client_email_index", email, 3000);
  }
  if (!uid) return;
  await appendIndexId(authStore, "client_uid_index", uid, 3000);
  const existing = await readJsonKv(authStore, `client_meta:${uid}`, {});
  const merged = {
    ...existing,
    ...Object.fromEntries(Object.entries(entry).filter(([, v]) => v !== undefined && v !== "")),
    uid,
    email: email || existing.email || "",
    updatedAt: new Date().toISOString(),
  };
  if (Array.isArray(opts.clearFields)) {
    for (const field of opts.clearFields) {
      merged[field] = "";
    }
  }
  await authStore.put(`client_meta:${uid}`, JSON.stringify(merged));
}

async function fetchFirestoreUsersIfConfigured(env, helpers) {
  const sa = helpers.getFirebaseServiceAccountCreds?.(env);
  const projectId = String(env?.FIREBASE_PROJECT_ID || "").trim();
  const databaseId = String(env?.FIREBASE_DATABASE_ID || "ai-studio-android-maaseeca-fa070d37-5f33-4cf2-ada7-f83c07bc566a").trim();
  if (!sa || !projectId) return [];
  try {
    const nowSec = Math.floor(Date.now() / 1000);
    const headerB64 = helpers.strToBase64Url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
    const payloadB64 = helpers.strToBase64Url(
      JSON.stringify({
        iss: sa.clientEmail,
        scope: "https://www.googleapis.com/auth/datastore",
        aud: "https://oauth2.googleapis.com/token",
        iat: nowSec,
        exp: nowSec + 3600,
      })
    );
    const unsigned = `${headerB64}.${payloadB64}`;
    const cryptoKey = await crypto.subtle.importKey(
      "pkcs8",
      helpers.pemToArrayBuffer(sa.privateKey),
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["sign"]
    );
    const sigBytes = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", cryptoKey, new TextEncoder().encode(unsigned));
    const assertion = `${unsigned}.${helpers.toBase64Url(sigBytes)}`;

    const tokenRes = await fetch("https://oauth2.googleapis.com/token", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({
        grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
        assertion,
      }),
    });
    if (!tokenRes.ok) return [];
    const { access_token: accessToken } = await tokenRes.json();
    if (!accessToken) return [];

    const fsRes = await fetch(
      `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(projectId)}/databases/${encodeURIComponent(databaseId)}/documents/users?pageSize=200`,
      { headers: { Authorization: `Bearer ${accessToken}` } }
    );
    if (!fsRes.ok) return [];
    const data = await fsRes.json();
    const docs = Array.isArray(data?.documents) ? data.documents : [];
    return docs.map((d) => {
      const f = d.fields || {};
      const str = (k) => f[k]?.stringValue || "";
      const docUid = str("userId") || String(d.name || "").split("/").pop() || "";
      return {
        uid: docUid,
        accountId: str("accountId"),
        fullName: str("fullName"),
        spouseName: str("spouseName"),
        email: str("email").toLowerCase(),
        mobileNumber: str("mobileNumber"),
        activeJourney: str("activeJourney") || "PREGNANT",
        membershipTier: str("membershipTier") || "STANDARD",
        unlockedJourneys: str("unlockedJourneys"),
        activePlanId: str("activePlanId"),
        planActivatedAt: str("planActivatedAt"),
        language: str("language") || "en",
        createdAt: d.createTime || "",
        updatedAt: d.updateTime || "",
      };
    });
  } catch {
    return [];
  }
}

export async function aggregateAllClients(env, helpers) {
  const authStore = helpers.getAuthStore(env);
  const payStore = helpers.getPaymentsStore(env);
  const nowMs = Date.now();

  const [emailIdx, uidIdx, liveList, fsUsers, planCatalog] = await Promise.all([
    readJsonKv(authStore, "client_email_index", []),
    readJsonKv(authStore, "client_uid_index", []),
    readJsonKv(payStore, "live_clients_index", []),
    fetchFirestoreUsersIfConfigured(env, helpers),
    getEffectivePlanCatalog(env, helpers),
  ]);

  const byUid = new Map();
  const uidByEmail = new Map();

  for (const email of Array.isArray(emailIdx) ? emailIdx : []) {
    const raw = await authStore.get(`auth_user:${email}`);
    if (!raw) continue;
    try {
      const u = JSON.parse(raw);
      uidByEmail.set(email, u.uid);
      byUid.set(u.uid, {
        uid: u.uid,
        accountId: u.accountId || "",
        fullName: u.fullName || "",
        spouseName: u.spouseName || "",
        email: u.email || email,
        mobileNumber: u.mobileNumber || "",
        dateOfBirth: u.dateOfBirth || "",
        activeJourney: "PREGNANT",
        membershipTier: "STANDARD",
        unlockedJourneys: "",
        activePlanId: "",
        planActivatedAt: "",
        blocked: Boolean(u.blocked),
        failedAttempts: Number(u.failedAttempts || 0),
        referredByCode: u.referredByCode || "",
        referredByName: u.referredByName || "",
        createdAt: u.createdAt || "",
        lastSeenAt: u.lastLoginAt || u.createdAt || "",
      });
    } catch {
      // ignore corrupted entry
    }
  }

  for (const uid of Array.isArray(uidIdx) ? uidIdx : []) {
    const meta = await readJsonKv(authStore, `client_meta:${uid}`, null);
    if (!meta) continue;
    const prev = byUid.get(uid) || { uid, membershipTier: "STANDARD", activeJourney: "PREGNANT" };
    byUid.set(uid, { ...prev, ...meta, uid });
  }

  // D1 is the authoritative store for Android onboarding profiles. Reconcile it
  // with the legacy KV directory so Google/Firebase users are not omitted.
  let d1ProfileCount = 0;
  let d1CompletedOnboardingCount = 0;
  if (env?.DB) {
    try {
      const profileRows = await env.DB.prepare(
        "SELECT user_id, email, display_name, phone, journey, profile_json, created_at, updated_at FROM profiles"
      ).all();
      for (const row of profileRows?.results || []) {
        const uid = String(row.user_id || "").trim();
        if (!uid) continue;
        d1ProfileCount += 1;
        let profile = {};
        try {
          const parsed = JSON.parse(row.profile_json || "{}");
          if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) profile = parsed;
        } catch {
          profile = {};
        }
        if (profile.onboardingCompleted === true) d1CompletedOnboardingCount += 1;
        const journeyFromD1 = ({
          pregnant: "PREGNANT",
          trying: "CONCEIVE",
          ivf: "IVF_IUI",
          postpartum: "POSTPARTUM",
        })[String(row.journey || "").toLowerCase()] || "";
        const incoming = {
          uid,
          accountId: profile.accountId || "",
          email: String(row.email || profile.email || "").toLowerCase(),
          fullName: profile.fullName || row.display_name || "",
          spouseName: profile.spouseName || "",
          mobileNumber: profile.mobileNumber || row.phone || "",
          dateOfBirth: profile.dateOfBirth || "",
          activeJourney: profile.activeJourney || journeyFromD1 || "PREGNANT",
          membershipTier: profile.membershipTier || "STANDARD",
          unlockedJourneys: profile.unlockedJourneys || "",
          activePlanId: profile.activePlanId || "",
          planActivatedAt: profile.planActivatedAt || "",
          language: profile.language || "en",
          onboardingCompleted: profile.onboardingCompleted === true,
          createdAt: profile.createdAt || row.created_at || "",
          updatedAt: profile.updatedAt || row.updated_at || "",
          lastSeenAt: profile.lastSeenAt || profile.updatedAt || row.updated_at || "",
        };
        const prev = byUid.get(uid) || { uid, membershipTier: "STANDARD", activeJourney: "PREGNANT" };
        const hasAuthoritative =
          prev.membershipSource === "ADMIN_PORTAL" ||
          prev.membershipSource === "SERVER_PAYMENT";
        const merged = {
          ...prev,
          ...Object.fromEntries(Object.entries(incoming).filter(([, value]) => value !== "" && value !== undefined)),
          uid,
        };
        if (hasAuthoritative) {
          for (const key of ["membershipTier", "unlockedJourneys", "activePlanId", "planActivatedAt"]) {
            merged[key] = prev[key] ?? merged[key];
          }
        }
        byUid.set(uid, merged);
      }
    } catch (error) {
      console.error("Admin client aggregation: D1 profiles could not be read.", error);
    }
  }

  for (const fsu of fsUsers) {
    if (!fsu.uid) continue;
    const prev = byUid.get(fsu.uid) || {};
    const hasAuthoritative =
      prev.membershipSource === "ADMIN_PORTAL" ||
      prev.membershipSource === "SERVER_PAYMENT";
    const incomingFiltered = Object.fromEntries(
      Object.entries(fsu).filter(([k, v]) => {
        if (v === "" || v === undefined) return false;
        if (
          hasAuthoritative &&
          (k === "membershipTier" || k === "unlockedJourneys" || k === "activePlanId" || k === "planActivatedAt")
        ) {
          return false;
        }
        return true;
      })
    );
    byUid.set(fsu.uid, {
      ...prev,
      ...incomingFiltered,
      uid: fsu.uid,
    });
  }

  const liveMap = new Map();
  for (const entry of Array.isArray(liveList) ? liveList : []) {
    if (entry?.lastSeenMs && nowMs - Number(entry.lastSeenMs) <= 5 * 60 * 1000) {
      liveMap.set(entry.key, entry);
    }
  }

  const enriched = [];
  for (const c of byUid.values()) {
    const expiry = computePlanExpiry(c.planActivatedAt, c.activePlanId, c.membershipTier, planCatalog);
    const liveEntry = liveMap.get(c.uid) || (c.installId ? liveMap.get(c.installId) : null);
    const wallet = await readJsonKv(payStore, `refer_wallet:${c.uid}`, null);
    const qualifiedReferrals = Number(wallet?.qualifiedReferrals || 0);
    const pendingReferrals = Number(wallet?.pendingReferrals || 0);
    const totalSignupsReferred = Math.max(
      Number(wallet?.totalSignupsReferred || 0),
      qualifiedReferrals + pendingReferrals
    );
    enriched.push({
      ...c,
      isLive: Boolean(liveEntry),
      appVersion: liveEntry?.appVersion || c.appVersion || "",
      deviceModel: liveEntry?.deviceModel || c.deviceModel || "",
      lastSeenAt: liveEntry?.lastSeenAt || c.lastSeenAt || c.updatedAt || c.createdAt || "",
      inviteCode: wallet?.code || c.accountId || "",
      totalSignupsReferred,
      pendingReferrals,
      qualifiedReferrals,
      totalEarnedInr: Number(wallet?.totalEarnedInr || 0),
      totalRedeemedInr: Number(wallet?.totalRedeemedInr || 0),
      walletBalanceInr: Number(wallet?.walletBalanceInr || 0),
      referredByCode: c.referredByCode || "",
      referredByName: c.referredByName || "",
      ...expiry,
    });
  }

  enriched.sort((a, b) => String(b.lastSeenAt || b.createdAt).localeCompare(String(a.lastSeenAt || a.createdAt)));
  return {
    clients: enriched,
    liveEntries: Array.from(liveMap.values()),
    sourceCounts: {
      kvAuthAccounts: Array.isArray(emailIdx) ? emailIdx.length : 0,
      d1Profiles: d1ProfileCount,
      d1CompletedOnboardingProfiles: d1CompletedOnboardingCount,
    },
  };
}

function csvCell(val) {
  let s = String(val ?? "");
  if (/^[=+\-@\t\r]/.test(s)) {
    s = "'" + s;
  }
  if (/[",\n\r]/.test(s)) {
    s = '"' + s.replace(/"/g, '""') + '"';
  }
  return s;
}

function toCsv(headers, rows) {
  const lines = [headers.map(csvCell).join(",")];
  for (const r of rows) {
    lines.push(r.map(csvCell).join(","));
  }
  return lines.join("\n");
}

export async function authenticateAdminRequest(request, env, helpers, requiredPermission = null) {
  const authHeader = request.headers.get("Authorization") || "";
  if (!authHeader.startsWith("Bearer ")) {
    return { ok: false, status: 401, error: "Admin/Staff session required. Please sign in." };
  }
  const token = authHeader.slice(7).trim();
  const secret = getAdminSigningSecret(env);
  const claims = await helpers.verifyPayloadToken(secret, token);
  if (!claims || claims.typ !== "ADMIN_PORTAL") {
    return { ok: false, status: 401, error: "Admin session expired or invalid. Please sign in again." };
  }

  const authStore = helpers.getAuthStore(env);
  if (claims.jti) {
    const revoked = await authStore.get(`admin_revoked_jti:${claims.jti}`);
    if (revoked) {
      return { ok: false, status: 401, error: "Session has been signed out." };
    }
  }

  // Always check live staff record in KV when not env-passcode override so suspension / permission edits apply immediately
  let effectiveStaff = {
    id: claims.sub,
    email: claims.email,
    fullName: claims.fullName || "Admin",
    role: claims.role || "SUPPORT_STAFF",
    permissions: sanitizePermissions(claims.permissions, claims.role),
    source: claims.source || "KV",
  };

  if (claims.source === "GOOGLE_SUPER_ADMIN") {
    const configuredSuperEmail = String(env?.ADMIN_EMAIL || "").trim().toLowerCase();
    const claimEmail = String(claims.email || "").trim().toLowerCase();
    if (!configuredSuperEmail || claimEmail !== configuredSuperEmail) {
      return { ok: false, status: 403, error: "Super Admin email authorization has changed. Please sign in again." };
    }
    effectiveStaff = {
      id: "google_super_admin",
      email: claimEmail,
      fullName: claims.fullName || "Super Admin",
      role: "SUPER_ADMIN",
      permissions: [...ALL_PERMISSIONS],
      source: "GOOGLE_SUPER_ADMIN",
    };
  } else if (claims.source !== "ENV_PASSCODE") {
    const liveStaff = await readJsonKv(authStore, `admin_staff:${String(claims.email).toLowerCase()}`, null);
    if (!liveStaff || liveStaff.active === false || liveStaff.blocked) {
      return { ok: false, status: 403, error: "Staff account is suspended or removed." };
    }
    effectiveStaff = {
      id: liveStaff.id,
      email: liveStaff.email,
      fullName: liveStaff.fullName,
      role: liveStaff.role,
      permissions: sanitizePermissions(liveStaff.permissions, liveStaff.role),
      source: "KV",
    };
  }

  if (requiredPermission && !effectiveStaff.permissions.includes(requiredPermission)) {
    return {
      ok: false,
      status: 403,
      error: `Access Denied: Missing '${requiredPermission}' permission for your staff role.`,
    };
  }

  return { ok: true, staff: effectiveStaff, claims };
}

export async function handleAdminAndAppRoutes(request, url, env, helpers) {
  const path = url.pathname;

  // --------------------------------------------------------------------------
  // PUBLIC APK SYNC & TELEMETRY ENDPOINTS (Used by Maa See Care Android APK)
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/app/remote-config") {
    const payStore = helpers.getPaymentsStore(env);
    const [apkConfig, uiTheme, activeCampaigns, secPolicy, planCatalog, referEarnConfig] = await Promise.all([
      getEffectiveApkConfig(env, helpers),
      getEffectiveUiTheme(env, helpers),
      getActiveCampaignsForApp(env, helpers),
      getSecurityPolicy(env, payStore),
      getEffectivePlanCatalog(env, helpers),
      getEffectiveReferEarnConfig(env, helpers),
    ]);
    return helpers.jsonResponse({
      ok: true,
      serverTime: new Date().toISOString(),
      apkAccess: apkConfig.apkAccess,
      featureControls: apkConfig.featureControls,
      aiGovernance: apkConfig.aiGovernance,
      paymentConfig: apkConfig.paymentConfig,
      freeTrialConfig: apkConfig.freeTrialConfig,
      referEarnConfig,
      plans: Object.values(planCatalog).filter((p) => p.active !== false),
      uiBanner: uiTheme.apkBanner,
      activeCampaigns,
      securityConfig: {
        wafActive: true,
        httpsRequired: true,
        enforceApkIntegrity: Boolean(secPolicy.enforceApkIntegrity),
        turnstileSiteKey: String(env?.TURNSTILE_SITE_KEY || "").trim(),
      },
    });
  }

  if (path.startsWith("/api/app/refer-earn/")) {
    const referResp = await handleReferEarnAdminAndAppRoutes(request, url, env, helpers, { adminJson, authenticateAdminRequest });
    if (referResp) return referResp;
  }

  if (request.method === "POST" && path === "/api/app/heartbeat") {
    const body = await request.json().catch(() => ({}));
    const authHeader = request.headers.get("Authorization");
    const bearer = authHeader ? await helpers.parseAndValidateBearerToken(authHeader, env) : { valid: false };

    const uid = bearer.valid ? bearer.uid : "";
    const email = bearer.valid ? bearer.email : "";
    const installId = String(body.installId || "").trim().slice(0, 80);
    const appVersion = String(body.appVersion || "1.0.0").trim().slice(0, 32);
    const deviceModel = String(body.deviceModel || "Android").trim().slice(0, 64);

    if (!uid && !installId) {
      return helpers.jsonResponse({ ok: false, error: "installId or authenticated user required." }, 400);
    }

    const payStore = helpers.getPaymentsStore(env);
    const authStore = helpers.getAuthStore(env);
    const nowIso = new Date().toISOString();
    const todayIso = nowIso.slice(0, 10);
    const clientKey = uid || installId;

    // 1. Track unique APK installs / downloads
    if (installId) {
      const installs = await readJsonKv(payStore, "app_installs_map", {});
      if (!installs[installId]) {
        installs[installId] = { installedAt: nowIso, appVersion, deviceModel };
        await payStore.put("app_installs_map", JSON.stringify(installs));
        // increment daily install
        const daily = await readJsonKv(payStore, "telemetry_daily_map", {});
        const d = daily[todayIso] || { date: todayIso, installs: 0, livePeak: 0, aiTurns: 0, ocrReports: 0, revenueInr: 0 };
        d.installs = Number(d.installs || 0) + 1;
        daily[todayIso] = d;
        await payStore.put("telemetry_daily_map", JSON.stringify(daily));
      }
    }

    // 2. Track live heartbeats (5-minute active window)
    const liveList = await readJsonKv(payStore, "live_clients_index", []);
    const nowMs = Date.now();
    const filtered = (Array.isArray(liveList) ? liveList : []).filter(
      (item) => item && item.key !== clientKey && nowMs - Number(item.lastSeenMs || 0) <= 5 * 60 * 1000
    );
    filtered.unshift({
      key: clientKey,
      uid: uid || "",
      email: email || "",
      installId,
      appVersion,
      deviceModel,
      activeJourney: String(body.activeJourney || "PREGNANT"),
      lastSeenAt: nowIso,
      lastSeenMs: nowMs,
    });
    await payStore.put("live_clients_index", JSON.stringify(filtered.slice(0, 500)));

    // 3. Update daily live peak & telemetry deltas if provided
    const dailyMap = await readJsonKv(payStore, "telemetry_daily_map", {});
    const todayBucket = dailyMap[todayIso] || { date: todayIso, installs: 0, livePeak: 0, aiTurns: 0, ocrReports: 0, revenueInr: 0 };
    todayBucket.livePeak = Math.max(Number(todayBucket.livePeak || 0), filtered.length);

    if (body.telemetryDelta && typeof body.telemetryDelta === "object") {
      const totals = await readJsonKv(payStore, "telemetry_totals", {
        turnsPregnant: 0,
        turnsConceive: 0,
        turnsIvf: 0,
        turnsPostpartum: 0,
        ocrReportsAnalyzed: 0,
        emergencyEscalations: 0,
        safetyInterceptions: 0,
        remindersScheduled: 0,
      });
      const td = body.telemetryDelta;
      const addNum = (k, max = 100) => Math.max(0, Math.min(max, Number(td[k] || 0) || 0));
      const tp = addNum("turnsPregnant");
      const tc = addNum("turnsConceive");
      const ti = addNum("turnsIvf");
      const tpo = addNum("turnsPostpartum");
      const ocr = addNum("ocrReportsAnalyzed");
      const em = addNum("emergencyEscalations");
      const sf = addNum("safetyInterceptions");
      const rm = addNum("remindersScheduled");

      totals.turnsPregnant += tp;
      totals.turnsConceive += tc;
      totals.turnsIvf += ti;
      totals.turnsPostpartum += tpo;
      totals.ocrReportsAnalyzed += ocr;
      totals.emergencyEscalations += em;
      totals.safetyInterceptions += sf;
      totals.remindersScheduled += rm;
      await payStore.put("telemetry_totals", JSON.stringify(totals));

      todayBucket.aiTurns = Number(todayBucket.aiTurns || 0) + tp + tc + ti + tpo;
      todayBucket.ocrReports = Number(todayBucket.ocrReports || 0) + ocr;
    }

    dailyMap[todayIso] = todayBucket;
    // keep latest 30 days
    const sortedDates = Object.keys(dailyMap).sort().slice(-30);
    const trimmedDaily = {};
    for (const k of sortedDates) trimmedDaily[k] = dailyMap[k];
    await payStore.put("telemetry_daily_map", JSON.stringify(trimmedDaily));

    // 4. Sync user directory snapshot + two-way authoritative membership reconciliation
    let clientMembership = null;
    let effectiveJourney = String(body.activeJourney || "PREGNANT");
    let effectiveTier = String(body.membershipTier || "STANDARD").toUpperCase();

    if (uid) {
      if (body.referralCode) {
        await attributeReferralSignup(env, helpers, {
          referralCode: body.referralCode,
          uid,
          email,
          fullName: body.fullName,
        });
      }

      const [existingMeta, planCatalog, apkConfig] = await Promise.all([
        readJsonKv(authStore, `client_meta:${uid}`, null),
        getEffectivePlanCatalog(env, helpers),
        getEffectiveApkConfig(env, helpers),
      ]);
      const hasAuthoritative =
        existingMeta?.membershipSource === "ADMIN_PORTAL" ||
        existingMeta?.membershipSource === "SERVER_PAYMENT";

      let authTier = hasAuthoritative
        ? String(existingMeta?.membershipTier || "STANDARD").toUpperCase()
        : effectiveTier;
      let authActivePlanId = hasAuthoritative
        ? String(existingMeta?.activePlanId || "")
        : String(body.activePlanId || "");
      let authUnlockedJourneys = hasAuthoritative
        ? String(existingMeta?.unlockedJourneys || "")
        : String(body.unlockedJourneys || "");
      let authPlanActivatedAt = hasAuthoritative
        ? String(existingMeta?.planActivatedAt || "")
        : String(body.planActivatedAt || "");

      const expiry = computePlanExpiry(authPlanActivatedAt, authActivePlanId, authTier, planCatalog);
      const isExpired = authTier === "ACTIVE" && expiry.expiryBucket === "EXPIRED";
      if (isExpired) {
        authTier = "STANDARD";
        authActivePlanId = "";
        authUnlockedJourneys = "";
        authPlanActivatedAt = "";
      }

      effectiveTier = authTier;

      // Tamper-resistant server-side trial anchor with UID + Device (installId) + Phone SHA-256 + Fingerprint anti-abuse guard
      const trialCfg = apkConfig.freeTrialConfig || {};
      let resolvedTrialStartedAt = String(existingMeta?.trialStartedAt || "").trim();
      let reusedFromPriorTrial = Boolean(existingMeta?.trialReusedFromPrior);
      let abuseGuardReason = String(existingMeta?.trialAbuseGuardReason || "").trim();

      const devHash = installId.length >= 6 ? await sha256HexAdmin(`dev:${installId}`) : "";
      const phoneDigits = String(body.mobileNumber || existingMeta?.mobileNumber || "").replace(/\D/g, "");
      const phoneHash = phoneDigits.length >= 10 ? await sha256HexAdmin(`phone:${phoneDigits.slice(-10)}`) : "";
      const rawFp = String(body.deviceFingerprintHash || request.headers.get("X-Device-Integrity-Hash") || "").trim();
      const fpHash = rawFp.length >= 12 ? await sha256HexAdmin(`fp:${rawFp}`) : "";
      const uidHash = await sha256HexAdmin(`uid:${uid}`);

      const lockKeys = [
        devHash ? { key: `trial_lock:dev:${devHash}`, reason: "DEVICE_LOCKED" } : null,
        phoneHash ? { key: `trial_lock:phone:${phoneHash}`, reason: "PHONE_LOCKED" } : null,
        fpHash ? { key: `trial_lock:fp:${fpHash}`, reason: "FINGERPRINT_LOCKED" } : null,
      ].filter(Boolean);

      let earliestLockMs = resolvedTrialStartedAt ? Date.parse(resolvedTrialStartedAt) : NaN;
      let shouldRecordAbuseEvent = false;
      let shouldRecordStartEvent = false;

      if (authTier !== "ACTIVE" && trialCfg.enabled !== false) {
        for (const lk of lockKeys) {
          const lockRec = await readJsonKv(authStore, lk.key, null);
          const lockMs = lockRec?.trialStartedAt ? Date.parse(String(lockRec.trialStartedAt)) : NaN;
          if (!Number.isNaN(lockMs)) {
            if (Number.isNaN(earliestLockMs) || lockMs < earliestLockMs) {
              earliestLockMs = lockMs;
              resolvedTrialStartedAt = new Date(lockMs).toISOString();
            }
            if (lockRec.ownerUidHash && lockRec.ownerUidHash !== uidHash && !reusedFromPriorTrial) {
              reusedFromPriorTrial = true;
              abuseGuardReason = lk.reason;
              shouldRecordAbuseEvent = true;
            }
          }
        }
      }

      const shouldInitTrial =
        !resolvedTrialStartedAt &&
        authTier !== "ACTIVE" &&
        trialCfg.enabled !== false &&
        trialCfg.allowAutoTrialOnSignup !== false;
      if (shouldInitTrial) {
        resolvedTrialStartedAt = nowIso;
        shouldRecordStartEvent = true;
      }

      if (resolvedTrialStartedAt && authTier !== "ACTIVE" && trialCfg.enabled !== false) {
        for (const lk of lockKeys) {
          const existingLock = await readJsonKv(authStore, lk.key, null);
          if (!existingLock) {
            await authStore.put(
              lk.key,
              JSON.stringify({ trialStartedAt: resolvedTrialStartedAt, ownerUidHash: uidHash, lockedAt: nowIso })
            );
          }
        }
      }
      if (shouldRecordStartEvent) {
        await recordTrialAnalyticsEvent(env, helpers, "TRIAL_STARTED");
      }
      if (shouldRecordAbuseEvent) {
        await recordTrialAnalyticsEvent(env, helpers, "ABUSE_REUSE_LOCKED");
      }

      const baseTrialStatus = computeServerTrialStatus(resolvedTrialStartedAt, authTier, trialCfg, nowMs);
      const trialStatus = {
        ...baseTrialStatus,
        reusedFromPriorTrial,
        abuseGuardReason,
      };

      const heartbeatEntry = {
        uid,
        accountId: body.accountId,
        email,
        fullName: body.fullName,
        spouseName: body.spouseName,
        mobileNumber: body.mobileNumber,
        activeJourney: body.activeJourney,
        referralCode: body.referralCode ? String(body.referralCode).trim().toUpperCase() : undefined,
        installId,
        appVersion,
        deviceModel,
        lastSeenAt: nowIso,
      };
      if (shouldInitTrial || shouldRecordAbuseEvent || (!existingMeta?.trialStartedAt && resolvedTrialStartedAt)) {
        heartbeatEntry.trialStartedAt = resolvedTrialStartedAt;
      }
      if (reusedFromPriorTrial) {
        heartbeatEntry.trialReusedFromPrior = true;
        heartbeatEntry.trialAbuseGuardReason = abuseGuardReason;
      }
      if (isExpired) {
        heartbeatEntry.membershipTier = "STANDARD";
        heartbeatEntry.membershipSource = "SYSTEM_EXPIRY";
        heartbeatEntry.membershipUpdatedAt = nowIso;
        await recordClientDirectoryEntry(env, helpers, heartbeatEntry, {
          clearFields: ["unlockedJourneys", "activePlanId", "planActivatedAt"],
        });
      } else if (!hasAuthoritative) {
        heartbeatEntry.membershipTier = authTier;
        heartbeatEntry.unlockedJourneys = authUnlockedJourneys;
        heartbeatEntry.activePlanId = authActivePlanId;
        heartbeatEntry.planActivatedAt = authPlanActivatedAt;
        await recordClientDirectoryEntry(env, helpers, heartbeatEntry);
      } else {
        await recordClientDirectoryEntry(env, helpers, heartbeatEntry);
      }

      clientMembership = {
        authoritative: hasAuthoritative || isExpired,
        membershipSource: isExpired ? "SYSTEM_EXPIRY" : existingMeta?.membershipSource || "CLIENT",
        membershipUpdatedAt: isExpired ? nowIso : existingMeta?.membershipUpdatedAt || "",
        membershipTier: authTier,
        activePlanId: authActivePlanId,
        unlockedJourneys: authUnlockedJourneys,
        planActivatedAt: authPlanActivatedAt,
        expiresAt: expiry.expiresAt,
        daysRemaining: expiry.daysRemaining,
        expiryBucket: expiry.expiryBucket,
        isExpired,
        trialStatus,
      };
    }

    const matchedCampaigns = await getActiveCampaignsForApp(env, helpers, {
      activeJourney: effectiveJourney,
      membershipTier: effectiveTier,
      isPremium: effectiveTier === "ACTIVE",
    });

    return helpers.jsonResponse({
      ok: true,
      liveCount: filtered.length,
      matchedCampaigns,
      clientMembership,
      trialStatus: clientMembership?.trialStatus || null,
    });
  }

  // Track Baby Voice reminder & conversational checkout conversion events
  if (request.method === "POST" && path === "/api/app/trial-event") {
    const body = await request.json().catch(() => ({}));
    const event = String(body.event || "").trim().toUpperCase();
    const allowed = [
      "REMINDER_SPOKEN",
      "BEST_PLAN_ASKED",
      "PAPA_WHATSAPP_SHARED",
      "VOICE_COUPON_APPLIED",
      "CHECKOUT_OPENED",
    ];
    if (!allowed.includes(event)) {
      return helpers.jsonResponse({ ok: false, error: "Invalid trial event." }, 400);
    }
    const daysLeft = Number.isFinite(Number(body.daysLeft)) ? Number(body.daysLeft) : undefined;
    await recordTrialAnalyticsEvent(env, helpers, event, { daysLeft });

    const authHeader = request.headers.get("Authorization");
    const bearer = authHeader ? await helpers.parseAndValidateBearerToken(authHeader, env) : { valid: false };
    if (bearer.valid && event === "REMINDER_SPOKEN" && daysLeft !== undefined) {
      const authStore = helpers.getAuthStore(env);
      const prev = (await readJsonKv(authStore, `client_meta:${bearer.uid}`, {})) || {};
      await authStore.put(
        `client_meta:${bearer.uid}`,
        JSON.stringify({ ...prev, lastTrialReminderStage: Math.max(0, Math.round(daysLeft)), updatedAt: new Date().toISOString() })
      );
    }
    return helpers.jsonResponse({ ok: true });
  }

  // Generate a signed, shareable "Ask Papa on WhatsApp" payment request page link
  if (request.method === "POST" && path === "/api/app/papa-payment-link") {
    const body = await request.json().catch(() => ({}));
    const planCatalog = await getEffectivePlanCatalog(env, helpers);
    const planId = String(body.planId || "COUPLE_SHARE_PLAN").trim().toUpperCase();
    const plan = planCatalog[planId] || planCatalog.COUPLE_SHARE_PLAN || Object.values(planCatalog)[0];
    if (!plan) {
      return helpers.jsonResponse({ ok: false, error: "Plan not found." }, 404);
    }
    const couponCode = String(body.couponCode || "").trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "").slice(0, 24);
    const mamaName = String(body.mamaName || "Mama").trim().slice(0, 50);
    const authHeader = request.headers.get("Authorization");
    const bearer = authHeader ? await helpers.parseAndValidateBearerToken(authHeader, env) : { valid: false };

    const tokenId = `plk_${crypto.randomUUID().replace(/-/g, "").slice(0, 14)}`;
    const payStore = helpers.getPaymentsStore(env);
    await payStore.put(
      `papa_link:${tokenId}`,
      JSON.stringify({
        tokenId,
        planId: plan.id,
        planTitle: plan.title,
        planTitleHi: plan.titleHi || plan.title,
        amountInr: plan.amountInr,
        durationDays: plan.durationDays,
        maxSharedMembers: plan.maxSharedMembers || 0,
        couponCode,
        mamaName,
        uid: bearer.valid ? bearer.uid : "",
        createdAt: new Date().toISOString(),
        expiresAt: new Date(Date.now() + 72 * 3600 * 1000).toISOString(),
      })
    );
    await recordTrialAnalyticsEvent(env, helpers, "PAPA_WHATSAPP_SHARED");
    const origin = new URL(request.url).origin;
    const shareUrl = `${origin}/api/app/papa-checkout?token=${encodeURIComponent(tokenId)}`;
    return helpers.jsonResponse({
      ok: true,
      tokenId,
      shareUrl,
      planId: plan.id,
      amountInr: plan.amountInr,
      planTitle: plan.title,
    });
  }

  // Hosted mobile-friendly HTML page opened by Papa from WhatsApp
  if (request.method === "GET" && path === "/api/app/papa-checkout") {
    const urlObj = new URL(request.url);
    const token = String(urlObj.searchParams.get("token") || "").trim();
    const payStore = helpers.getPaymentsStore(env);
    const data = token ? await readJsonKv(payStore, `papa_link:${token}`, null) : null;
    if (!data) {
      return new Response("<html><body style='font-family:sans-serif;padding:32px;text-align:center'><h2>Link Expired</h2><p>Please ask Mama to share a fresh payment request from Maa See Care.</p></body></html>", {
        status: 404,
        headers: { "Content-Type": "text/html; charset=utf-8" },
      });
    }
    const apkConfig = await getEffectiveApkConfig(env, helpers);
    const upiVpa = String(apkConfig?.paymentConfig?.fallbackUpiVpa || "").trim();
    const merchant = String(apkConfig?.paymentConfig?.merchantDisplayName || "Maa See Care").trim();
    const upiIntent = upiVpa
      ? `upi://pay?pa=${encodeURIComponent(upiVpa)}&pn=${encodeURIComponent(merchant)}&am=${encodeURIComponent(String(data.amountInr))}&cu=INR&tn=${encodeURIComponent(`MaaSeeCare ${data.planId}`)}`
      : "";
    const html = `<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Maa See Care — Family Recharge Request</title>
<style>body{margin:0;background:#fff7f9;font-family:system-ui,-apple-system,sans-serif;color:#1f1635;display:flex;justify-content:center;padding:24px}
.card{max-width:440px;width:100%;background:#fff;border-radius:22px;padding:24px;box-shadow:0 12px 30px rgba(91,70,198,.14);border:1px solid #f0e6f6}
.badge{display:inline-block;background:#fde7ee;color:#b42352;font-size:12px;font-weight:700;padding:5px 12px;border-radius:99px}
.price{font-size:36px;font-weight:800;color:#5b46c6;margin:10px 0}.btn{display:block;text-align:center;background:#e11d64;color:#fff;text-decoration:none;font-weight:700;padding:14px;border-radius:14px;margin-top:16px}
.note{font-size:12px;color:#5c5470;margin-top:14px;line-height:1.5}</style></head>
<body><div class="card"><span class="badge">Maa See Care • Papa Recharge Request</span>
<h2 style="margin:12px 0 6px">${escapeHtmlSafe(data.mamaName)} requested ${escapeHtmlSafe(data.planTitle)}</h2>
<div class="price">₹${escapeHtmlSafe(data.amountInr)}</div>
<p style="margin:0;font-size:14px">Validity: <strong>${escapeHtmlSafe(data.durationDays)} days</strong>${data.maxSharedMembers > 0 ? ` • Family Shares: <strong>${escapeHtmlSafe(data.maxSharedMembers)}</strong>` : ""}</p>
${data.couponCode ? `<p style="margin:8px 0 0;font-size:13px;color:#0f766e"><strong>Coupon Code to apply in app:</strong> ${escapeHtmlSafe(data.couponCode)}</p>` : ""}
${upiIntent ? `<a class="btn" href="${escapeHtmlSafe(upiIntent)}">Pay ₹${escapeHtmlSafe(data.amountInr)} via UPI App</a>` : `<div class="note" style="background:#f5f3ff;padding:12px;border-radius:12px">Please open the <strong>Maa See Care</strong> app on Mama's phone to complete payment securely using Razorpay, Cashfree, Youpi PG, MobiKwik or UPI.</div>`}
<p class="note">Security Note: This link shows the server-verified plan amount only. Membership activates automatically once payment is confirmed by the payment gateway.</p>
</div></body></html>`;
    return new Response(html, {
      status: 200,
      headers: { "Content-Type": "text/html; charset=utf-8" },
    });
  }

  // Only continue below for /api/admin/* endpoints
  if (!path.startsWith("/api/admin/")) {
    return null;
  }

  if (request.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: adminCorsHeaders(request, env) });
  }

  const authStore = helpers.getAuthStore(env);
  const payStore = helpers.getPaymentsStore(env);

  // --------------------------------------------------------------------------
  // ADMIN & STAFF AUTHENTICATION (No Public Signup Allowed)
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/admin/auth/status") {
    const claimedEmail = await authStore.get("admin_super_claimed");
    const envPasscodeConfigured = Boolean(String(env?.ADMIN_PASSCODE || "").trim());
    const googleClientId = String(env?.GOOGLE_CLIENT_ID || "").trim();
    const superAdminEmailConfigured = Boolean(String(env?.ADMIN_EMAIL || "").trim());
    const googleSuperAdminReady = Boolean(googleClientId && superAdminEmailConfigured);
    const requiresSetup = !envPasscodeConfigured && !claimedEmail && !googleSuperAdminReady;

    let sessionValid = false;
    let staff = null;
    const authCheck = await authenticateAdminRequest(request, env, helpers);
    if (authCheck.ok) {
      sessionValid = true;
      staff = authCheck.staff;
    }

    const policy = await getSecurityPolicy(env, payStore);
    const loginProtectionEnabled = Boolean(policy.loginProtectionEnabled);
    const turnstileConfigured = Boolean(env?.TURNSTILE_SITE_KEY && env?.TURNSTILE_SECRET_KEY);

    return adminJson(request, env, {
      ok: true,
      requiresSetup,
      envPasscodeConfigured,
      sessionValid,
      staff,
      kvBound: Boolean(env?.AUTH_KV || env?.PAYMENTS_KV || env?.DB),
      storageMode: env?.DB ? "D1" : env?.AUTH_KV || env?.PAYMENTS_KV ? "KV" : "MEMORY",
      signingSecretConfigured: Boolean(env?.ADMIN_SESSION_SECRET || env?.ORDER_SIGNING_SECRET),
      turnstileConfigured,
      turnstileEnabled: loginProtectionEnabled && turnstileConfigured,
      turnstileSiteKey: String(env?.TURNSTILE_SITE_KEY || "").trim(),
      googleLoginEnabled: Boolean(googleClientId),
      googleClientId,
      superAdminEmailConfigured,
      cloudflareLoginProtectionEnabled: loginProtectionEnabled,
      cloudflareShieldActive: loginProtectionEnabled,
      edgeShieldActive: loginProtectionEnabled,
      securityMode: !loginProtectionEnabled ? "OFF" : turnstileConfigured ? "TURNSTILE" : "EDGE_SHIELD",
      burstProtectionActive: true,
    });
  }

  // Fresh HMAC-signed single-use Cloudflare Edge Security Challenge (or Turnstile config)
  if (request.method === "GET" && path === "/api/admin/auth/challenge") {
    const purpose = String(url.searchParams.get("purpose") || "ADMIN_AUTH").slice(0, 32);
    const challenge = await createEdgeSecurityChallenge(request, env, authStore, helpers, getAdminSigningSecret(env), purpose);
    return adminJson(request, env, challenge);
  }

  // One-time Super Admin creation (only allowed when ADMIN_PASSCODE secret is unset & unclaimed)
  if (request.method === "POST" && path === "/api/admin/auth/claim") {
    const envPasscodeConfigured = Boolean(String(env?.ADMIN_PASSCODE || "").trim());
    const claimedEmail = await authStore.get("admin_super_claimed");
    if (envPasscodeConfigured || claimedEmail) {
      return adminJson(
        request,
        env,
        { ok: false, error: "Super Admin already initialized. Please sign in with your credentials." },
        403
      );
    }

    const body = await request.json().catch(() => ({}));
    const shield = await verifyAdminSecurityShield(body, request, env, payStore, authStore, helpers, getAdminSigningSecret(env), { path });
    if (!shield.ok) {
      return adminJson(request, env, { ok: false, spamDetected: shield.spamDetected, forceLogout: shield.forceLogout, error: shield.error }, 403);
    }
    const fullName = String(body.fullName || "").trim();
    const email = String(body.email || "").trim().toLowerCase();
    const password = String(body.password || "");

    if (fullName.length < 2) {
      return adminJson(request, env, { ok: false, error: "Enter Super Admin full name." }, 400);
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      return adminJson(request, env, { ok: false, error: "Enter a valid Admin email address." }, 400);
    }
    if (password.length < 8) {
      return adminJson(request, env, { ok: false, error: "Password must be at least 8 characters." }, 400);
    }

    const salt = helpers.generateSaltHex();
    const passwordHash = await helpers.hashPasswordPbkdf2(password, salt);
    const staffRecord = {
      id: `stf_${crypto.randomUUID().slice(0, 8)}`,
      email,
      fullName,
      role: "SUPER_ADMIN",
      department: "Executive Leadership",
      permissions: [...ALL_PERMISSIONS],
      salt,
      passwordHash,
      active: true,
      failedAttempts: 0,
      blocked: false,
      createdAt: new Date().toISOString(),
      lastLoginAt: new Date().toISOString(),
    };

    await authStore.put(`admin_staff:${email}`, JSON.stringify(staffRecord));
    await appendIndexId(authStore, "admin_staff_index", email, 200);
    await authStore.put("admin_super_claimed", email);
    await appendAuditLog(payStore, {
      actorEmail: email,
      actorRole: "SUPER_ADMIN",
      action: "CLAIMED_SUPER_ADMIN",
      detail: "First-run Super Admin initialized",
    });

    const expSec = Math.floor(Date.now() / 1000) + 12 * 3600;
    const token = await helpers.signPayloadToken(getAdminSigningSecret(env), {
      typ: "ADMIN_PORTAL",
      jti: crypto.randomUUID(),
      sub: staffRecord.id,
      email: staffRecord.email,
      fullName: staffRecord.fullName,
      role: staffRecord.role,
      permissions: staffRecord.permissions,
      source: "KV",
      exp: expSec,
    });

    return adminJson(request, env, {
      ok: true,
      token,
      expiresAt: new Date(expSec * 1000).toISOString(),
      staff: {
        id: staffRecord.id,
        email: staffRecord.email,
        fullName: staffRecord.fullName,
        role: staffRecord.role,
        permissions: staffRecord.permissions,
      },
    });
  }

  if (request.method === "POST" && path === "/api/admin/auth/login") {
    const body = await request.json().catch(() => ({}));
    const shield = await verifyAdminSecurityShield(body, request, env, payStore, authStore, helpers, getAdminSigningSecret(env), { path });
    if (!shield.ok) {
      return adminJson(request, env, { ok: false, spamDetected: shield.spamDetected, forceLogout: shield.forceLogout, error: shield.error }, 403);
    }
    const emailInput = String(body.email || "").trim().toLowerCase();
    const password = String(body.password || "");

    if (!emailInput || !password) {
      return adminJson(request, env, { ok: false, error: "Email and password are required." }, 400);
    }

    const lockKey = `admin_fail_ip:${emailInput}`;
    const envPasscode = String(env?.ADMIN_PASSCODE || "").trim();
    const configuredSuperEmail = String(env?.ADMIN_EMAIL || "").trim().toLowerCase();

    // Check if matches ENV ADMIN_PASSCODE (timing-safe)
    const rawStaff = await authStore.get(`admin_staff:${emailInput}`);
    if (envPasscode && (!configuredSuperEmail || emailInput === configuredSuperEmail || emailInput === "admin") && !rawStaff) {
      const priorFail = Number((await authStore.get(lockKey)) || 0);
      if (priorFail >= 3) {
        return adminJson(
          request,
          env,
          { ok: false, blocked: true, error: "Admin login temporarily locked after 3 failed attempts. Wait 15 minutes." },
          423
        );
      }
      if (!helpers.timingSafeEqual(password, envPasscode)) {
        const nextFail = priorFail + 1;
        await authStore.put(lockKey, String(nextFail), { expirationTtl: 900 });
        return adminJson(
          request,
          env,
          {
            ok: false,
            failedAttempts: nextFail,
            remainingAttempts: Math.max(0, 3 - nextFail),
            blocked: nextFail >= 3,
            error: nextFail >= 3
              ? "Blocked after 3 wrong password attempts."
              : `Invalid admin credentials (Attempt ${nextFail} of 3).`,
          },
          nextFail >= 3 ? 423 : 401
        );
      }
      await authStore.delete(lockKey);
      const expSec = Math.floor(Date.now() / 1000) + 12 * 3600;
      const superEmail = configuredSuperEmail || (emailInput.includes("@") ? emailInput : "admin@maaseecare.app");
      const token = await helpers.signPayloadToken(getAdminSigningSecret(env), {
        typ: "ADMIN_PORTAL",
        jti: crypto.randomUUID(),
        sub: "env_super_admin",
        email: superEmail,
        fullName: "Super Admin",
        role: "SUPER_ADMIN",
        permissions: [...ALL_PERMISSIONS],
        source: "ENV_PASSCODE",
        exp: expSec,
      });
      await appendAuditLog(payStore, {
        actorEmail: superEmail,
        actorRole: "SUPER_ADMIN",
        action: "ADMIN_LOGIN",
        detail: "Signed in with ADMIN_PASSCODE",
      });
      return adminJson(request, env, {
        ok: true,
        token,
        expiresAt: new Date(expSec * 1000).toISOString(),
        staff: {
          id: "env_super_admin",
          email: superEmail,
          fullName: "Super Admin",
          role: "SUPER_ADMIN",
          permissions: [...ALL_PERMISSIONS],
        },
      });
    }

    // Lookup KV Admin / Staff account
    if (!rawStaff) {
      const priorFail = Number((await authStore.get(lockKey)) || 0) + 1;
      await authStore.put(lockKey, String(priorFail), { expirationTtl: 900 });
      return adminJson(
        request,
        env,
        {
          ok: false,
          failedAttempts: Math.min(priorFail, 3),
          remainingAttempts: Math.max(0, 3 - priorFail),
          blocked: priorFail >= 3,
          error: priorFail >= 3
            ? "Account locked after 3 wrong password attempts."
            : `Wrong Admin/Staff email or password (Attempt ${Math.min(priorFail, 3)} of 3).`,
        },
        priorFail >= 3 ? 423 : 401
      );
    }

    const staff = JSON.parse(rawStaff);
    if (staff.active === false) {
      return adminJson(request, env, { ok: false, error: "This staff account has been deactivated by Admin." }, 403);
    }
    if (staff.blocked || Number(staff.failedAttempts || 0) >= 3) {
      return adminJson(
        request,
        env,
        {
          ok: false,
          blocked: true,
          failedAttempts: 3,
          remainingAttempts: 0,
          error: "Staff account is blocked after 3 wrong attempts. Ask Super Admin to reset & unblock.",
        },
        423
      );
    }

    const candidateHash = await helpers.hashPasswordPbkdf2(password, staff.salt);
    if (!helpers.timingSafeEqual(candidateHash, staff.passwordHash)) {
      const nextAttempts = Number(staff.failedAttempts || 0) + 1;
      const nowBlocked = nextAttempts >= 3;
      staff.failedAttempts = nextAttempts;
      staff.blocked = nowBlocked;
      await authStore.put(`admin_staff:${emailInput}`, JSON.stringify(staff));
      return adminJson(
        request,
        env,
        {
          ok: false,
          blocked: nowBlocked,
          failedAttempts: nextAttempts,
          remainingAttempts: Math.max(0, 3 - nextAttempts),
          error: nowBlocked
            ? "Wrong password (Attempt 3 of 3). Account blocked! Contact Super Admin."
            : `Wrong Admin/Staff password (Attempt ${nextAttempts} of 3).`,
        },
        nowBlocked ? 423 : 401
      );
    }

    staff.failedAttempts = 0;
    staff.blocked = false;
    staff.lastLoginAt = new Date().toISOString();
    await authStore.put(`admin_staff:${emailInput}`, JSON.stringify(staff));

    const perms = sanitizePermissions(staff.permissions, staff.role);
    const expSec = Math.floor(Date.now() / 1000) + 12 * 3600;
    const token = await helpers.signPayloadToken(getAdminSigningSecret(env), {
      typ: "ADMIN_PORTAL",
      jti: crypto.randomUUID(),
      sub: staff.id,
      email: staff.email,
      fullName: staff.fullName,
      role: staff.role,
      permissions: perms,
      source: "KV",
      exp: expSec,
    });

    await appendAuditLog(payStore, {
      actorEmail: staff.email,
      actorRole: staff.role,
      action: "STAFF_LOGIN",
      detail: `${staff.role} signed in`,
    });

    return adminJson(request, env, {
      ok: true,
      token,
      expiresAt: new Date(expSec * 1000).toISOString(),
      staff: {
        id: staff.id,
        email: staff.email,
        fullName: staff.fullName,
        role: staff.role,
        department: staff.department || "",
        permissions: perms,
      },
    });
  }

  const authorizeGoogleAdminAccount = async (email, displayName, markClaimAndLogin = false) => {
    const configuredSuperEmail = String(env?.ADMIN_EMAIL || "").trim().toLowerCase();
    const rawStaff = await authStore.get(`admin_staff:${email}`);
    if (configuredSuperEmail && email === configuredSuperEmail) {
      if (markClaimAndLogin) {
        const existingClaim = await authStore.get("admin_super_claimed");
        if (!existingClaim) await authStore.put("admin_super_claimed", email);
        if (rawStaff) {
          const existingStaff = JSON.parse(rawStaff);
          existingStaff.failedAttempts = 0;
          existingStaff.blocked = false;
          existingStaff.active = true;
          existingStaff.role = "SUPER_ADMIN";
          existingStaff.permissions = [...ALL_PERMISSIONS];
          existingStaff.lastLoginAt = new Date().toISOString();
          await authStore.put(`admin_staff:${email}`, JSON.stringify(existingStaff));
        }
      }
      return {
        ok: true,
        tokenSource: "GOOGLE_SUPER_ADMIN",
        staffOut: {
          id: "google_super_admin",
          email,
          fullName: displayName || "Super Admin",
          role: "SUPER_ADMIN",
          department: "Executive Leadership",
          permissions: [...ALL_PERMISSIONS],
        },
      };
    }
    if (rawStaff) {
      const staff = JSON.parse(rawStaff);
      if (staff.active === false) {
        return { ok: false, status: 403, error: "This staff account has been deactivated by Admin." };
      }
      if (staff.blocked || Number(staff.failedAttempts || 0) >= 3) {
        return { ok: false, status: 423, blocked: true, error: "Staff account is blocked. Ask Super Admin to unblock." };
      }
      if (markClaimAndLogin) {
        staff.failedAttempts = 0;
        staff.lastLoginAt = new Date().toISOString();
        await authStore.put(`admin_staff:${email}`, JSON.stringify(staff));
      }
      return {
        ok: true,
        tokenSource: "GOOGLE_STAFF",
        staffOut: {
          id: staff.id,
          email: staff.email,
          fullName: staff.fullName || displayName,
          role: staff.role,
          department: staff.department || "",
          permissions: sanitizePermissions(staff.permissions, staff.role),
        },
      };
    }
    return {
      ok: false,
      status: 403,
      unauthorized: true,
      error: `Google account (${email}) is not authorized for the Admin/Staff Portal.`,
    };
  };

  // Step 1 of 2-Step Google Login: verify Gmail identity & allowlist ONLY (no session token issued yet!)
  // Returns user to the login page for mandatory Step 2 Cloudflare Security verification.
  if (request.method === "POST" && path === "/api/admin/auth/google/precheck") {
    const body = await request.json().catch(() => ({}));
    const clientIp = helpers.getClientIp?.(request) || "unknown";
    const country = request.headers.get("CF-IPCountry") || "IN";

    if (String(body?.companyTrap || body?.websiteUrl || "").trim().length > 0) {
      await recordSpamStrikeAndMaybeBan(payStore, authStore, clientIp, country, "SPAM_BOT_HONEYPOT_TRIGGERED");
      await recordThreatEvent(payStore, { ip: clientIp, country, path, method: "POST", rule: "SPAM_BOT_HONEYPOT_TRIGGERED", severity: "HIGH", detail: "Bot trap filled during Google precheck" });
      return adminJson(request, env, { ok: false, spamDetected: true, forceLogout: true, error: "Spam bot detected and blocked by Cloudflare Security Shield." }, 403);
    }

    const gCheck = await verifyGoogleAdminIdToken(body.credential || body.idToken, env);
    if (!gCheck.ok) {
      await recordThreatEvent(payStore, { ip: clientIp, country, path, method: "POST", rule: "GOOGLE_TOKEN_REJECTED", severity: "MEDIUM", detail: gCheck.error });
      return adminJson(request, env, { ok: false, forceLogout: true, error: gCheck.error }, gCheck.status || 401);
    }

    const authz = await authorizeGoogleAdminAccount(gCheck.email, gCheck.name, false);
    if (!authz.ok) {
      if (authz.unauthorized) {
        await recordThreatEvent(payStore, {
          ip: clientIp,
          country,
          path,
          method: "POST",
          rule: "ADMIN_GOOGLE_UNAUTHORIZED",
          severity: "HIGH",
          detail: `Unauthorized Google email attempted Admin login: ${gCheck.email}`,
        });
      }
      return adminJson(request, env, { ok: false, forceLogout: true, blocked: authz.blocked, error: authz.error }, authz.status);
    }

    // Check Admin-controlled Cloudflare Login Protection toggle (OFF by default)
    const secPolicy = await getSecurityPolicy(env, payStore);
    if (!secPolicy.loginProtectionEnabled) {
      const finalized = await authorizeGoogleAdminAccount(gCheck.email, gCheck.name, true);
      if (!finalized.ok) {
        return adminJson(request, env, { ok: false, forceLogout: true, error: finalized.error }, finalized.status);
      }
      const expSecDirect = Math.floor(Date.now() / 1000) + 12 * 3600;
      const directToken = await helpers.signPayloadToken(getAdminSigningSecret(env), {
        typ: "ADMIN_PORTAL",
        jti: crypto.randomUUID(),
        sub: finalized.staffOut.id,
        email: finalized.staffOut.email,
        fullName: finalized.staffOut.fullName,
        role: finalized.staffOut.role,
        permissions: finalized.staffOut.permissions,
        source: finalized.tokenSource,
        exp: expSecDirect,
      });
      await appendAuditLog(payStore, {
        actorEmail: finalized.staffOut.email,
        actorRole: finalized.staffOut.role,
        action: "ADMIN_GOOGLE_LOGIN",
        detail: `${finalized.staffOut.role} signed in with Google (Cloudflare Login Protection toggle is OFF)`,
      });
      return adminJson(request, env, {
        ok: true,
        step: "AUTHENTICATED",
        loginProtectionEnabled: false,
        verifiedBy: "GOOGLE_DIRECT",
        token: directToken,
        expiresAt: new Date(expSecDirect * 1000).toISOString(),
        staff: finalized.staffOut,
      });
    }

    const jti = crypto.randomUUID();
    const expSec = Math.floor(Date.now() / 1000) + 300;
    const ua = request.headers.get("User-Agent") || "";
    const ctxHash = await hashClientIp(country, ua);
    const displayName = gCheck.name || authz.staffOut.fullName;
    await authStore.put(
      `sec_gpre:${jti}`,
      JSON.stringify({ email: gCheck.email, name: displayName, ctxHash }),
      { expirationTtl: 300 }
    );
    const pendingGoogleToken = await helpers.signPayloadToken(getAdminSigningSecret(env), {
      typ: "GOOGLE_PRECHECK",
      jti,
      email: gCheck.email,
      name: displayName,
      ctxHash,
      exp: expSec,
    });
    const challenge = await createEdgeSecurityChallenge(request, env, authStore, helpers, getAdminSigningSecret(env), "GOOGLE_STEP2");

    return adminJson(request, env, {
      ok: true,
      step: "CLOUDFLARE_VERIFY_REQUIRED",
      loginProtectionEnabled: true,
      pendingGoogleToken,
      expiresAt: new Date(expSec * 1000).toISOString(),
      verifiedUser: {
        email: authz.staffOut.email,
        fullName: authz.staffOut.fullName,
        role: authz.staffOut.role,
      },
      challenge,
    });
  }

  // Step 2 of 2-Step Google Login: verify Cloudflare Security FIRST; on spam/fail immediately log out & revoke precheck!
  if (request.method === "POST" && path === "/api/admin/auth/google/complete") {
    const body = await request.json().catch(() => ({}));
    const clientIp = helpers.getClientIp?.(request) || "unknown";
    const country = request.headers.get("CF-IPCountry") || "IN";
    const ua = request.headers.get("User-Agent") || "";
    const persistent = Boolean(env?.DB || env?.AUTH_KV || env?.PAYMENTS_KV);
    const pendingToken = String(body.pendingGoogleToken || "").trim();

    const verifiedPre = await helpers.verifyPayloadToken(getAdminSigningSecret(env), pendingToken);
    if (!verifiedPre || verifiedPre.typ !== "GOOGLE_PRECHECK" || !verifiedPre.jti) {
      return adminJson(request, env, { ok: false, forceLogout: true, error: "Google verification expired. Please sign in with Google again." }, 401);
    }

    const preKey = `sec_gpre:${verifiedPre.jti}`;
    const usedPreKey = `sec_gpre_used:${verifiedPre.jti}`;
    if (await authStore.get(usedPreKey)) {
      return adminJson(request, env, { ok: false, forceLogout: true, error: "Google verification session already used or signed out. Please sign in again." }, 401);
    }

    const rawPre = await authStore.get(preKey);
    let preRec = null;
    if (rawPre) {
      await authStore.delete(preKey);
      try {
        preRec = JSON.parse(rawPre);
      } catch {
        return adminJson(request, env, { ok: false, forceLogout: true, error: "Invalid verification state. Signed out for safety." }, 401);
      }
    } else if (persistent || !verifiedPre.email) {
      return adminJson(request, env, { ok: false, forceLogout: true, error: "Google verification session already used or signed out. Please sign in again." }, 401);
    } else {
      // Cross-isolate stateless fallback (only when D1/KV not bound yet): trust verified HMAC claims + re-check live allowlist below
      preRec = {
        email: String(verifiedPre.email).trim().toLowerCase(),
        name: String(verifiedPre.name || verifiedPre.email).trim(),
        ctxHash: verifiedPre.ctxHash,
      };
    }
    // Single-use burn: regardless of pass or spam fail, precheck token cannot be reused
    await authStore.put(usedPreKey, "1", { expirationTtl: 300 });

    const currentCtxHash = await hashClientIp(country, ua);
    if (preRec.ctxHash && preRec.ctxHash !== currentCtxHash) {
      await recordSpamStrikeAndMaybeBan(payStore, authStore, clientIp, country, "GOOGLE_PRECHECK_DEVICE_MISMATCH");
      await recordThreatEvent(payStore, { ip: clientIp, country, path, method: "POST", rule: "GOOGLE_SPAM_LOGOUT", severity: "HIGH", detail: `Browser mismatch after Google verify for ${preRec.email}; forced logout` });
      return adminJson(request, env, { ok: false, spamDetected: true, forceLogout: true, error: "Security mismatch detected after Google login. Signed out immediately for safety." }, 403);
    }

    const shield = await verifyAdminSecurityShield(body, request, env, payStore, authStore, helpers, getAdminSigningSecret(env), { path });
    if (!shield.ok) {
      await recordThreatEvent(payStore, {
        ip: clientIp,
        country,
        path,
        method: "POST",
        rule: "GOOGLE_SPAM_LOGOUT",
        severity: "HIGH",
        detail: `Signed out Google user ${preRec.email} after Cloudflare check failed: ${shield.rule}`,
      });
      await appendAuditLog(payStore, {
        actorEmail: preRec.email,
        actorRole: "PRECHECK",
        action: "GOOGLE_SPAM_FORCE_LOGOUT",
        detail: `Cloudflare security rejected login (${shield.rule}); Google session cleared immediately`,
      });
      return adminJson(
        request,
        env,
        {
          ok: false,
          spamDetected: true,
          forceLogout: true,
          rule: shield.rule,
          error: `${shield.error} Your Google session was signed out immediately for safety.`,
        },
        403
      );
    }

    // Re-check live authorization before issuing real session token
    const authz = await authorizeGoogleAdminAccount(preRec.email, preRec.name, true);
    if (!authz.ok) {
      return adminJson(request, env, { ok: false, forceLogout: true, error: authz.error }, authz.status);
    }

    const expSec = Math.floor(Date.now() / 1000) + 12 * 3600;
    const token = await helpers.signPayloadToken(getAdminSigningSecret(env), {
      typ: "ADMIN_PORTAL",
      jti: crypto.randomUUID(),
      sub: authz.staffOut.id,
      email: authz.staffOut.email,
      fullName: authz.staffOut.fullName,
      role: authz.staffOut.role,
      permissions: authz.staffOut.permissions,
      source: authz.tokenSource,
      exp: expSec,
    });

    await appendAuditLog(payStore, {
      actorEmail: authz.staffOut.email,
      actorRole: authz.staffOut.role,
      action: "ADMIN_GOOGLE_LOGIN",
      detail: `${authz.staffOut.role} completed 2-step Google + Cloudflare (${shield.mode}) verification`,
    });

    return adminJson(request, env, {
      ok: true,
      token,
      verifiedBy: shield.mode,
      expiresAt: new Date(expSec * 1000).toISOString(),
      staff: authz.staffOut,
    });
  }

  // Cancel / Sign Out from Step 2 Google pending screen
  if (request.method === "POST" && path === "/api/admin/auth/google/cancel") {
    const body = await request.json().catch(() => ({}));
    const pendingToken = String(body.pendingGoogleToken || "").trim();
    if (pendingToken) {
      const verifiedPre = await helpers.verifyPayloadToken(getAdminSigningSecret(env), pendingToken);
      if (verifiedPre && verifiedPre.typ === "GOOGLE_PRECHECK" && verifiedPre.jti) {
        await authStore.delete(`sec_gpre:${verifiedPre.jti}`);
        await authStore.put(`sec_gpre_used:${verifiedPre.jti}`, "1", { expirationTtl: 300 });
      }
    }
    return adminJson(request, env, { ok: true, signedOut: true });
  }

  // Direct Authorized Admin & Staff "Login with Google" (Cloudflare Security Shield enforced FIRST)
  if (request.method === "POST" && path === "/api/admin/auth/google") {
    const body = await request.json().catch(() => ({}));
    const shield = await verifyAdminSecurityShield(body, request, env, payStore, authStore, helpers, getAdminSigningSecret(env), { path });
    if (!shield.ok) {
      return adminJson(
        request,
        env,
        { ok: false, spamDetected: true, forceLogout: true, rule: shield.rule, error: shield.error },
        403
      );
    }

    const gCheck = await verifyGoogleAdminIdToken(body.credential || body.idToken, env);
    if (!gCheck.ok) {
      await recordThreatEvent(payStore, { ip: helpers.getClientIp?.(request), path, method: "POST", rule: "GOOGLE_TOKEN_REJECTED", severity: "MEDIUM", detail: gCheck.error });
      return adminJson(request, env, { ok: false, forceLogout: true, error: gCheck.error }, gCheck.status || 401);
    }

    const authz = await authorizeGoogleAdminAccount(gCheck.email, gCheck.name, true);
    if (!authz.ok) {
      if (authz.unauthorized) {
        await recordThreatEvent(payStore, {
          ip: helpers.getClientIp?.(request),
          path,
          method: "POST",
          rule: "ADMIN_GOOGLE_UNAUTHORIZED",
          severity: "HIGH",
          detail: `Unauthorized Google email attempted Admin login: ${gCheck.email}`,
        });
      }
      return adminJson(request, env, { ok: false, forceLogout: true, blocked: authz.blocked, error: authz.error }, authz.status);
    }

    const expSec = Math.floor(Date.now() / 1000) + 12 * 3600;
    const token = await helpers.signPayloadToken(getAdminSigningSecret(env), {
      typ: "ADMIN_PORTAL",
      jti: crypto.randomUUID(),
      sub: authz.staffOut.id,
      email: authz.staffOut.email,
      fullName: authz.staffOut.fullName,
      role: authz.staffOut.role,
      permissions: authz.staffOut.permissions,
      source: authz.tokenSource,
      exp: expSec,
    });

    await appendAuditLog(payStore, {
      actorEmail: authz.staffOut.email,
      actorRole: authz.staffOut.role,
      action: "ADMIN_GOOGLE_LOGIN",
      detail: `${authz.staffOut.role} signed in with verified Google ID token + Cloudflare (${shield.mode})`,
    });

    return adminJson(request, env, {
      ok: true,
      token,
      verifiedBy: shield.mode,
      expiresAt: new Date(expSec * 1000).toISOString(),
      staff: authz.staffOut,
    });
  }

  if (request.method === "GET" && path === "/api/admin/auth/me") {
    const auth = await authenticateAdminRequest(request, env, helpers);
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    return adminJson(request, env, { ok: true, staff: auth.staff, permissionCatalog: PERMISSION_CATALOG, rolePresets: ROLE_PRESETS });
  }

  if (request.method === "POST" && path === "/api/admin/auth/logout") {
    const auth = await authenticateAdminRequest(request, env, helpers);
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    if (auth.claims?.jti) {
      await authStore.put(`admin_revoked_jti:${auth.claims.jti}`, "1", { expirationTtl: 12 * 3600 });
    }
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "STAFF_LOGOUT",
    });
    return adminJson(request, env, { ok: true });
  }

  // --------------------------------------------------------------------------
  // DASHBOARD ANALYTICS & GRAPHS DATA
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/admin/analytics") {
    const auth = await authenticateAdminRequest(request, env, helpers, "view_analytics");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const [{ clients, liveEntries, sourceCounts }, installsMap, dailyMap, totals, apkConfig, hiringData, planCatalog, downloadStats] = await Promise.all([
      aggregateAllClients(env, helpers),
      readJsonKv(payStore, "app_installs_map", {}),
      readJsonKv(payStore, "telemetry_daily_map", {}),
      readJsonKv(payStore, "telemetry_totals", {
        turnsPregnant: 0,
        turnsConceive: 0,
        turnsIvf: 0,
        turnsPostpartum: 0,
        ocrReportsAnalyzed: 0,
        emergencyEscalations: 0,
        safetyInterceptions: 0,
        remindersScheduled: 0,
      }),
      getEffectiveApkConfig(env, helpers),
      readJsonKv(payStore, "admin_hiring_store", { jobs: [], applicants: [] }),
      getEffectivePlanCatalog(env, helpers),
      (async () => {
        if (!env?.DB) return { totalDownloads: 0, trackingAvailable: false };
        try {
          await env.DB.prepare(`CREATE TABLE IF NOT EXISTS apk_download_events (
            id TEXT PRIMARY KEY,
            version_name TEXT NOT NULL DEFAULT '',
            object_key TEXT NOT NULL,
            source TEXT NOT NULL DEFAULT 'apk',
            downloaded_at TEXT NOT NULL
          )`).run();
          try {
            await env.DB.prepare("ALTER TABLE apk_download_events ADD COLUMN source TEXT NOT NULL DEFAULT 'apk'").run();
          } catch (migrationError) {
            if (!String(migrationError?.message || migrationError).toLowerCase().includes("duplicate column")) throw migrationError;
          }
          const rows = await env.DB.prepare("SELECT source, COUNT(*) AS count FROM apk_download_events GROUP BY source").all();
          const counts = { playStore: 0, appStore: 0, qrCode: 0, apk: 0 };
          for (const item of rows?.results || []) {
            const source = String(item.source || "apk").toLowerCase();
            if (source === "play" || source === "play_store") counts.playStore += Number(item.count || 0);
            else if (source === "apple" || source === "app_store") counts.appStore += Number(item.count || 0);
            else if (source === "qr") counts.qrCode += Number(item.count || 0);
            else counts.apk += Number(item.count || 0);
          }
          const totalDownloads = Object.values(counts).reduce((sum, value) => sum + value, 0);
          return { totalDownloads, downloadBreakdown: counts, trackingAvailable: true };
        } catch (error) {
          console.error("Admin analytics: APK download event count unavailable.", error);
          return { totalDownloads: 0, trackingAvailable: false };
        }
      })(),
    ]);

    const totalInstalls = Object.keys(installsMap || {}).length;
    const trackedDownloadBreakdown = downloadStats?.downloadBreakdown || { playStore: 0, appStore: 0, qrCode: 0, apk: 0 };
    const trackedDownloadTotal = Object.values(trackedDownloadBreakdown).reduce((sum, value) => sum + Number(value || 0), 0);
    // Legacy installs were recorded independently from download events. Keep them visible
    // without falsely assigning their source to Play Store, Apple, QR, or direct APK.
    const unattributedInstalls = Math.max(0, totalInstalls - trackedDownloadTotal);
    const downloadBreakdown = { ...trackedDownloadBreakdown, installedSourceNotRecorded: unattributedInstalls };
    const totalDownloads = Math.max(Number(downloadStats?.totalDownloads || 0), totalInstalls);

    let premiumClients = 0;
    let freeClients = 0;
    let blockedClients = 0;
    let expiringWithin7Days = 0;
    let expiringWithin30Days = 0;
    let expiredPlansCount = 0;
    let estimatedRevenueInr = 0;

    const planCounts = {};
    for (const pid of Object.keys(planCatalog)) {
      planCounts[pid] = 0;
    }
    const journeyCounts = {
      PREGNANT: 0,
      CONCEIVE: 0,
      IVF_IUI: 0,
      POSTPARTUM: 0,
    };
    const expiryBuckets = {
      CRITICAL_0_3: 0,
      WARNING_4_7: 0,
      SOON_8_15: 0,
      UPCOMING_16_30: 0,
      HEALTHY_30_PLUS: 0,
      EXPIRED: 0,
    };

    for (const c of clients) {
      if (c.blocked) blockedClients += 1;
      const j = c.activeJourney || "PREGNANT";
      if (journeyCounts[j] !== undefined) journeyCounts[j] += 1;

      if (c.isPremium) {
        premiumClients += 1;
        const pid = c.activePlanId || "PREGNANT_CARE";
        planCounts[pid] = (planCounts[pid] || 0) + 1;
        estimatedRevenueInr += Number(planCatalog[pid]?.amountInr || 399);

        if (c.expiryBucket === "EXPIRED") {
          expiredPlansCount += 1;
          expiryBuckets.EXPIRED += 1;
        } else if (c.expiryBucket && expiryBuckets[c.expiryBucket] !== undefined) {
          expiryBuckets[c.expiryBucket] += 1;
          if (c.daysRemaining !== null && c.daysRemaining <= 7) expiringWithin7Days += 1;
          if (c.daysRemaining !== null && c.daysRemaining <= 30) expiringWithin30Days += 1;
        }
      } else {
        freeClients += 1;
      }
    }

    // Build 14-day timeline array with zero-filled dates
    const timeline = [];
    const now = new Date();
    for (let i = 13; i >= 0; i--) {
      const dt = new Date(now.getTime() - i * 86400 * 1000);
      const iso = dt.toISOString().slice(0, 10);
      const entry = dailyMap[iso] || {};
      timeline.push({
        date: iso,
        label: iso.slice(5),
        installs: Number(entry.installs || 0),
        livePeak: Number(entry.livePeak || 0),
        aiTurns: Number(entry.aiTurns || 0),
        ocrReports: Number(entry.ocrReports || 0),
      });
    }

    const upcomingExpiringClients = clients
      .filter((c) => c.isPremium && c.daysRemaining !== null && c.daysRemaining <= 30)
      .sort((a, b) => (a.daysRemaining ?? 999) - (b.daysRemaining ?? 999))
      .slice(0, 20);

    return adminJson(request, env, {
      ok: true,
      generatedAt: new Date().toISOString(),
      dataSources: { ...sourceCounts, apkDownloadTracking: Boolean(downloadStats?.trackingAvailable) },
      kpis: {
        totalDownloads,
        downloadBreakdown,
        totalInstalls,
        registeredAccounts: clients.length,
        liveClientsNow: liveEntries.length,
        premiumClients,
        freeClients,
        blockedClients,
        expiringWithin7Days,
        expiringWithin30Days,
        expiredPlansCount,
        estimatedRevenueInr,
        openJobsCount: (hiringData.jobs || []).filter((j) => j.status === "OPEN").length,
        applicantsCount: (hiringData.applicants || []).length,
      },
      planBreakdown: Object.values(planCatalog).map((p) => ({
        planId: p.id,
        title: p.title,
        priceInr: p.amountInr,
        durationDays: p.durationDays,
        count: planCounts[p.id] || 0,
        revenueInr: (planCounts[p.id] || 0) * p.amountInr,
      })),
      journeyCounts,
      expiryBuckets,
      timeline,
      featureTelemetry: totals,
      upcomingExpiringClients,
      apkStatus: {
        accessMode: apkConfig.apkAccess.accessMode,
        latestVersionName: apkConfig.apkAccess.latestVersionName,
        enabledGateways: apkConfig.paymentConfig.enabledGateways,
        gatewaySecretsReady: helpers.getGatewaySecretStatus(env),
      },
    });
  }

  // --------------------------------------------------------------------------
  // CLIENTS DIRECTORY & EXPIRY ACTIONS
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/admin/clients") {
    const auth = await authenticateAdminRequest(request, env, helpers, "view_clients");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const { clients } = await aggregateAllClients(env, helpers);
    const search = String(url.searchParams.get("search") || "").trim().toLowerCase();
    const filter = String(url.searchParams.get("filter") || "ALL").trim().toUpperCase();
    const planFilter = String(url.searchParams.get("planId") || "ALL").trim().toUpperCase();

    const filtered = clients.filter((c) => {
      if (search) {
        const hay = `${c.fullName} ${c.email} ${c.accountId} ${c.mobileNumber} ${c.spouseName}`.toLowerCase();
        if (!hay.includes(search)) return false;
      }
      if (planFilter !== "ALL" && c.activePlanId !== planFilter) return false;
      if (filter === "LIVE" && !c.isLive) return false;
      if (filter === "PREMIUM" && !c.isPremium) return false;
      if (filter === "FREE" && c.isPremium) return false;
      if (filter === "BLOCKED" && !c.blocked) return false;
      if (filter === "EXPIRED" && c.expiryBucket !== "EXPIRED") return false;
      if (filter === "EXPIRING_7D" && !(c.isPremium && c.daysRemaining !== null && c.daysRemaining > 0 && c.daysRemaining <= 7)) return false;
      if (filter === "EXPIRING_30D" && !(c.isPremium && c.daysRemaining !== null && c.daysRemaining > 0 && c.daysRemaining <= 30)) return false;
      return true;
    });

    return adminJson(request, env, { ok: true, total: filtered.length, clients: filtered });
  }

  const membershipMatch = path.match(/^\/api\/admin\/clients\/([^/]+)\/membership$/);
  if (request.method === "POST" && membershipMatch) {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_memberships");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const uid = decodeURIComponent(membershipMatch[1]);
    const body = await request.json().catch(() => ({}));
    const action = String(body.action || "ACTIVATE").toUpperCase();

    const existing = await readJsonKv(authStore, `client_meta:${uid}`, { uid });
    const nowIso = new Date().toISOString();
    let nextMeta;
    if (action === "REVOKE") {
      nextMeta = {
        ...existing,
        membershipTier: "STANDARD",
        unlockedJourneys: "",
        activePlanId: "",
        planActivatedAt: "",
        membershipSource: "ADMIN_PORTAL",
        membershipUpdatedAt: nowIso,
        updatedAt: nowIso,
      };
      await recordClientDirectoryEntry(env, helpers, nextMeta, {
        clearFields: ["unlockedJourneys", "activePlanId", "planActivatedAt"],
      });
    } else {
      const plan =
        (await resolveEffectivePlan(env, helpers, body.planId || existing.activePlanId || "PREGNANT_CARE", { includePaused: true })) ||
        helpers.PLANS_INR.PREGNANT_CARE;
      const customDays = Number(body.days || plan.durationDays);
      const nowMs = Date.now();
      const targetExpiresMs = nowMs + Math.max(1, customDays) * 86400 * 1000;
      const backdatedActivatedIso = new Date(targetExpiresMs - plan.durationDays * 86400 * 1000).toISOString();
      nextMeta = {
        ...existing,
        membershipTier: "ACTIVE",
        activePlanId: plan.id,
        unlockedJourneys: String(body.unlockedJourneys || plan.journeyScope),
        planActivatedAt: backdatedActivatedIso,
        membershipSource: "ADMIN_PORTAL",
        membershipUpdatedAt: nowIso,
        updatedAt: nowIso,
      };
      await recordClientDirectoryEntry(env, helpers, nextMeta);
    }
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: action === "REVOKE" ? "REVOKE_MEMBERSHIP" : "GRANT_MEMBERSHIP",
      target: uid,
      detail: `${nextMeta.activePlanId || "STANDARD"} (${nextMeta.unlockedJourneys || "NONE"})`,
    });
    return adminJson(request, env, { ok: true, client: nextMeta });
  }

  const unblockMatch = path.match(/^\/api\/admin\/clients\/([^/]+)\/unblock$/);
  if (request.method === "POST" && unblockMatch) {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_memberships");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const email = decodeURIComponent(unblockMatch[1]).trim().toLowerCase();
    const rawUser = await authStore.get(`auth_user:${email}`);
    if (!rawUser) {
      return adminJson(request, env, { ok: false, error: "Client auth account not found." }, 404);
    }
    const u = JSON.parse(rawUser);
    u.blocked = false;
    u.blockedAt = null;
    u.failedAttempts = 0;
    await authStore.put(`auth_user:${email}`, JSON.stringify(u));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "UNBLOCK_CLIENT_ACCOUNT",
      target: email,
    });
    return adminJson(request, env, { ok: true, email, message: "Client account unblocked & failed attempts reset to 0." });
  }

  // --------------------------------------------------------------------------
  // REPORT DOWNLOADS (CSV / JSON)
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/admin/reports/export") {
    const auth = await authenticateAdminRequest(request, env, helpers, "download_reports");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const type = String(url.searchParams.get("type") || "clients").toLowerCase();
    const format = String(url.searchParams.get("format") || "csv").toLowerCase();
    const { clients } = await aggregateAllClients(env, helpers);

    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "DOWNLOAD_REPORT",
      target: `${type}.${format}`,
    });

    if (type === "audit") {
      const logs = await readJsonKv(payStore, "admin_audit_logs", []);
      if (format === "json") {
        return adminJson(request, env, { ok: true, type, exportedAt: new Date().toISOString(), rows: logs });
      }
      const csv = toCsv(
        ["Timestamp", "Actor Email", "Role", "Action", "Target", "Detail"],
        logs.map((l) => [l.timestamp, l.actorEmail, l.actorRole, l.action, l.target, l.detail])
      );
      return new Response(csv, {
        status: 200,
        headers: {
          ...adminCorsHeaders(request, env),
          "Content-Type": "text/csv; charset=utf-8",
          "Content-Disposition": `attachment; filename="maaseecare-audit-report.csv"`,
        },
      });
    }

    let subset = clients;
    if (type === "premium") subset = clients.filter((c) => c.isPremium);
    else if (type === "expiring") subset = clients.filter((c) => c.isPremium && c.daysRemaining !== null && c.daysRemaining <= 30);
    else if (type === "live") subset = clients.filter((c) => c.isLive);

    if (format === "json") {
      return adminJson(request, env, { ok: true, type, count: subset.length, exportedAt: new Date().toISOString(), rows: subset });
    }

    const csv = toCsv(
      [
        "Account ID",
        "UID",
        "Full Name",
        "Spouse Name",
        "Email",
        "Mobile",
        "Active Journey",
        "Membership Tier",
        "Plan ID",
        "Unlocked Sections",
        "Activated At",
        "Expires At",
        "Days Remaining",
        "Expiry Status",
        "Live Now",
        "Blocked",
        "App Version",
        "Last Seen At",
      ],
      subset.map((c) => [
        c.accountId,
        c.uid,
        c.fullName,
        c.spouseName,
        c.email,
        c.mobileNumber,
        c.activeJourney,
        c.membershipTier,
        c.activePlanId,
        c.unlockedJourneys,
        c.planActivatedAt,
        c.expiresAt || "",
        c.daysRemaining === null ? "" : c.daysRemaining,
        c.expiryBucket,
        c.isLive ? "YES" : "NO",
        c.blocked ? "BLOCKED" : "ACTIVE",
        c.appVersion || "",
        c.lastSeenAt || "",
      ])
    );

    return new Response(csv, {
      status: 200,
      headers: {
        ...adminCorsHeaders(request, env),
        "Content-Type": "text/csv; charset=utf-8",
        "Content-Disposition": `attachment; filename="maaseecare-${type}-report.csv"`,
      },
    });
  }

  // --------------------------------------------------------------------------
  // APK ACCESS, FEATURE CONTROLS & REMOTE SETTINGS
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/admin/apk-config") {
    const auth = await authenticateAdminRequest(request, env, helpers);
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const hasAccess =
      auth.staff.permissions.includes("control_apk_features") ||
      auth.staff.permissions.includes("apk_distribution") ||
      auth.staff.permissions.includes("manage_payments");
    if (!hasAccess) {
      return adminJson(request, env, { ok: false, error: "Permission denied for APK configuration." }, 403);
    }
    const [config, planCatalog] = await Promise.all([
      getEffectiveApkConfig(env, helpers),
      getEffectivePlanCatalog(env, helpers),
    ]);
    return adminJson(request, env, {
      ok: true,
      config,
      gatewaySecretsReady: helpers.getGatewaySecretStatus(env),
      plans: Object.values(planCatalog),
    });
  }

  if (request.method === "PUT" && path === "/api/admin/apk-config") {
    const auth = await authenticateAdminRequest(request, env, helpers);
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const body = await request.json().catch(() => ({}));
    const current = await getEffectiveApkConfig(env, helpers);

    // Check granular permissions per modified section
    if (body.apkAccess && !auth.staff.permissions.includes("apk_distribution")) {
      return adminJson(request, env, { ok: false, error: "Missing 'apk_distribution' permission." }, 403);
    }
    if ((body.featureControls || body.aiGovernance) && !auth.staff.permissions.includes("control_apk_features")) {
      return adminJson(request, env, { ok: false, error: "Missing 'control_apk_features' permission." }, 403);
    }
    if (body.paymentConfig && !auth.staff.permissions.includes("manage_payments")) {
      return adminJson(request, env, { ok: false, error: "Missing 'manage_payments' permission." }, 403);
    }
    if (
      body.freeTrialConfig &&
      !auth.staff.permissions.includes("control_apk_features") &&
      !auth.staff.permissions.includes("manage_payments")
    ) {
      return adminJson(request, env, { ok: false, error: "Missing permission to update Free Trial settings." }, 403);
    }

    const updated = deepMergeApkConfig(current, {
      ...body,
      updatedAt: new Date().toISOString(),
      updatedBy: auth.staff.email,
    });

    // Validate download URL protocol if supplied
    const dlUrl = String(updated.apkAccess.apkDownloadUrl || "").trim();
    if (dlUrl && !dlUrl.startsWith("https://")) {
      return adminJson(request, env, { ok: false, error: "APK Download URL must start with https://" }, 400);
    }

    await payStore.put("admin_config:apk", JSON.stringify(updated));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "UPDATE_APK_CONFIG",
      detail: `Mode=${updated.apkAccess.accessMode}, Voice=${updated.featureControls.aiVoiceEnabled}`,
    });

    return adminJson(request, env, { ok: true, config: updated });
  }

  // Free Trial & Baby Voice Conversion Funnel Analytics
  if (request.method === "GET" && path === "/api/admin/trial-analytics") {
    const auth = await authenticateAdminRequest(request, env, helpers, "view_analytics");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const stats = {
      ...defaultTrialAnalytics(),
      ...(await readJsonKv(payStore, "trial_conversion_analytics", {})),
    };
    const pct = (num, den) => (den > 0 ? Number(((num / den) * 100).toFixed(1)) : 0);
    return adminJson(request, env, {
      ok: true,
      analytics: stats,
      rates: {
        overallRatePct: pct(stats.conversionsTotal, stats.trialsStarted),
        day3RatePct: pct(stats.conversionsFromDay3, stats.remindersSpokenDay3),
        day2RatePct: pct(stats.conversionsFromDay2, stats.remindersSpokenDay2),
        day1RatePct: pct(stats.conversionsFromDay1, stats.remindersSpokenDay1),
        expiredRatePct: pct(stats.conversionsFromExpired, stats.remindersSpokenExpired),
      },
    });
  }

  // --------------------------------------------------------------------------
  // DYNAMIC VOUCHERS & PAYMENT MANAGEMENT
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/admin/vouchers") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_payments");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const envVouchers = helpers.parseVoucherCatalog(env);
    const dynamicVouchers = await getAdminVoucherCatalog(env, helpers);
    const merged = { ...envVouchers };
    for (const [code, v] of Object.entries(dynamicVouchers)) {
      merged[code] = { ...v, code, source: "ADMIN_PORTAL" };
    }
    for (const [code, v] of Object.entries(envVouchers)) {
      if (!dynamicVouchers[code]) {
        merged[code] = { ...v, code, source: "CLOUDFLARE_SECRET" };
      }
    }
    return adminJson(request, env, { ok: true, vouchers: Object.values(merged) });
  }

  if (request.method === "POST" && path === "/api/admin/vouchers") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_payments");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const body = await request.json().catch(() => ({}));
    const code = String(body.code || "").trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "");
    if (code.length < 3 || code.length > 24) {
      return adminJson(request, env, { ok: false, error: "Voucher code must be 3-24 alphanumeric characters." }, 400);
    }
    const type = String(body.type || "PERCENT").toUpperCase() === "FLAT_INR" ? "FLAT_INR" : "PERCENT";
    const value = Math.max(1, Number(body.value || 0));
    if (type === "PERCENT" && value > 100) {
      return adminJson(request, env, { ok: false, error: "Percentage discount cannot exceed 100%." }, 400);
    }
    const plans = Array.isArray(body.plans) && body.plans.length
      ? body.plans.map((p) => String(p).toUpperCase())
      : ["ALL"];

    const dynamic = await getAdminVoucherCatalog(env, helpers);
    dynamic[code] = {
      code,
      type,
      value,
      plans,
      active: body.active !== false,
      expiresAt: body.expiresAt ? String(body.expiresAt).trim() : "",
      updatedAt: new Date().toISOString(),
      createdBy: auth.staff.email,
    };
    await payStore.put("admin_vouchers_catalog", JSON.stringify(dynamic));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "UPSERT_VOUCHER",
      target: code,
      detail: `${type} ${value} (${plans.join(",")})`,
    });
    return adminJson(request, env, { ok: true, voucher: dynamic[code] });
  }

  const voucherDelMatch = path.match(/^\/api\/admin\/vouchers\/([^/]+)$/);
  if (request.method === "DELETE" && voucherDelMatch) {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_payments");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const code = decodeURIComponent(voucherDelMatch[1]).trim().toUpperCase();
    const dynamic = await getAdminVoucherCatalog(env, helpers);
    if (!dynamic[code]) {
      return adminJson(request, env, { ok: false, error: "Dynamic voucher not found (Cloudflare Secret vouchers are edited in Secrets)." }, 404);
    }
    delete dynamic[code];
    await payStore.put("admin_vouchers_catalog", JSON.stringify(dynamic));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "DELETE_VOUCHER",
      target: code,
    });
    return adminJson(request, env, { ok: true });
  }

  // --------------------------------------------------------------------------
  // DYNAMIC SUBSCRIPTION PLANS & PER-PLAN FEATURE ACCESS CONTROL
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/admin/plans") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_payments");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const catalog = await getEffectivePlanCatalog(env, helpers);
    return adminJson(request, env, {
      ok: true,
      plans: Object.values(catalog),
      defaultPlanIds: Object.keys(helpers?.PLANS_INR || {}),
      accessFeatureCatalog: PLAN_ACCESS_FEATURE_CATALOG,
    });
  }

  if (request.method === "POST" && path === "/api/admin/plans") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_payments");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const body = await request.json().catch(() => ({}));
    const rawId = String(body.id || "").trim().toUpperCase().replace(/[^A-Z0-9_]/g, "_").replace(/^_+|_+$/g, "");
    const cleanId = LEGACY_PLAN_ALIASES[rawId] || rawId;
    if (cleanId.length < 3 || cleanId.length > 40) {
      return adminJson(request, env, { ok: false, error: "Plan ID must be 3-40 uppercase letters, digits, or underscores." }, 400);
    }

    const title = String(body.title || "").trim();
    if (title.length < 3) {
      return adminJson(request, env, { ok: false, error: "Plan English title is required (min 3 characters)." }, 400);
    }

    const amountInr = Math.round(Number(body.amountInr || 0));
    const durationDays = Math.round(Number(body.durationDays || 0));
    if (!Number.isFinite(amountInr) || amountInr < 1 || amountInr > 100000) {
      return adminJson(request, env, { ok: false, error: "Plan price (amountInr) must be between ₹1 and ₹1,00,000." }, 400);
    }
    if (!Number.isFinite(durationDays) || durationDays < 1 || durationDays > 1825) {
      return adminJson(request, env, { ok: false, error: "Plan validity (durationDays) must be between 1 and 1825 days." }, 400);
    }

    const scopeRaw = String(body.journeyScope || "PREGNANT").trim().toUpperCase();
    const journeyScope = ["PREGNANT", "CONCEIVE", "IVF_IUI", "POSTPARTUM", "ALL"].includes(scopeRaw)
      ? scopeRaw
      : "PREGNANT";

    const currentCatalog = await getEffectivePlanCatalog(env, helpers);
    const existingPlan = currentCatalog[cleanId];
    const highlights = Array.isArray(body.highlights)
      ? body.highlights.map((h) => String(h).trim()).filter(Boolean).slice(0, 8)
      : String(body.highlightsText || "")
          .split(/\r?\n|,/)
          .map((h) => h.trim())
          .filter(Boolean)
          .slice(0, 8);

    const rawShares = body.maxSharedMembers !== undefined ? Number(body.maxSharedMembers) : Number(existingPlan?.maxSharedMembers ?? 0);
    const maxSharedMembers = Math.max(0, Math.min(10, Number.isFinite(rawShares) ? Math.round(rawShares) : 0));
    const baseAccess = sanitizePlanAccess(body.access, existingPlan?.access || { cryGuide: journeyScope === "POSTPARTUM" || journeyScope === "ALL" });
    const savedRecord = {
      id: cleanId,
      title,
      titleHi: String(body.titleHi || existingPlan?.titleHi || title).trim(),
      badgeEn: String(body.badgeEn || existingPlan?.badgeEn || `${journeyScope} • ${durationDays} Days`).trim(),
      amountInr,
      durationDays,
      journeyScope,
      maxSharedMembers,
      active: body.active !== false,
      isDefault: Boolean(helpers?.PLANS_INR?.[cleanId]),
      highlights: highlights.length ? highlights : (existingPlan?.highlights || []),
      access: { ...baseAccess, partnerSharing: maxSharedMembers > 0 ? true : baseAccess.partnerSharing },
      updatedAt: new Date().toISOString(),
      updatedBy: auth.staff.email,
    };

    const overrides = await readJsonKv(payStore, "admin_plans_catalog", {});
    const safeOverrides = overrides && typeof overrides === "object" && !Array.isArray(overrides) ? overrides : {};
    safeOverrides[cleanId] = savedRecord;
    await payStore.put("admin_plans_catalog", JSON.stringify(safeOverrides));

    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "UPSERT_SUBSCRIPTION_PLAN",
      target: cleanId,
      detail: `₹${amountInr} / ${durationDays}d (${journeyScope}) • Shares=${maxSharedMembers} • Active=${savedRecord.active}`,
    });

    return adminJson(request, env, { ok: true, plan: savedRecord });
  }

  const planDelMatch = path.match(/^\/api\/admin\/plans\/([^/]+)$/);
  if (request.method === "DELETE" && planDelMatch) {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_payments");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const cleanId = decodeURIComponent(planDelMatch[1]).trim().toUpperCase();
    const overrides = await readJsonKv(payStore, "admin_plans_catalog", {});
    const safeOverrides = overrides && typeof overrides === "object" && !Array.isArray(overrides) ? overrides : {};
    if (!safeOverrides[cleanId]) {
      return adminJson(request, env, {
        ok: false,
        error: helpers?.PLANS_INR?.[cleanId]
          ? "Default plan is already using factory defaults."
          : "Custom subscription plan not found.",
      }, 404);
    }

    delete safeOverrides[cleanId];
    await payStore.put("admin_plans_catalog", JSON.stringify(safeOverrides));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: helpers?.PLANS_INR?.[cleanId] ? "RESET_DEFAULT_PLAN" : "DELETE_CUSTOM_PLAN",
      target: cleanId,
    });

    const catalog = await getEffectivePlanCatalog(env, helpers);
    return adminJson(request, env, {
      ok: true,
      resetToDefault: Boolean(helpers?.PLANS_INR?.[cleanId]),
      plans: Object.values(catalog),
    });
  }

  // --------------------------------------------------------------------------
  // STAFF HIRING PORTAL (Jobs + Applicant Pipeline + One-Click Onboard)
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/admin/hiring") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_hiring");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const storeData = await readJsonKv(payStore, "admin_hiring_store", { jobs: [], applicants: [] });
    return adminJson(request, env, { ok: true, jobs: storeData.jobs || [], applicants: storeData.applicants || [] });
  }

  if (request.method === "POST" && path === "/api/admin/hiring/jobs") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_hiring");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const body = await request.json().catch(() => ({}));
    const title = String(body.title || "").trim();
    if (title.length < 2) {
      return adminJson(request, env, { ok: false, error: "Job title is required." }, 400);
    }
    const storeData = await readJsonKv(payStore, "admin_hiring_store", { jobs: [], applicants: [] });
    const job = {
      id: `job_${crypto.randomUUID().slice(0, 8)}`,
      title,
      department: String(body.department || "Patient Support").trim(),
      rolePreset: ROLE_PRESETS[body.rolePreset] ? body.rolePreset : "SUPPORT_STAFF",
      workMode: String(body.workMode || "Remote / Hybrid").trim(),
      salaryRange: String(body.salaryRange || "").trim(),
      openings: Math.max(1, Number(body.openings || 1)),
      description: String(body.description || "").trim().slice(0, 600),
      status: ["OPEN", "PAUSED", "CLOSED"].includes(String(body.status || "OPEN").toUpperCase())
        ? String(body.status || "OPEN").toUpperCase()
        : "OPEN",
      createdAt: new Date().toISOString(),
      createdBy: auth.staff.email,
    };
    storeData.jobs = [job, ...(storeData.jobs || [])];
    await payStore.put("admin_hiring_store", JSON.stringify(storeData));
    await appendAuditLog(payStore, { actorEmail: auth.staff.email, actorRole: auth.staff.role, action: "CREATE_JOB_POSTING", target: job.title });
    return adminJson(request, env, { ok: true, job });
  }

  const jobPutMatch = path.match(/^\/api\/admin\/hiring\/jobs\/([^/]+)$/);
  if ((request.method === "PUT" || request.method === "DELETE") && jobPutMatch) {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_hiring");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const jobId = decodeURIComponent(jobPutMatch[1]);
    const storeData = await readJsonKv(payStore, "admin_hiring_store", { jobs: [], applicants: [] });
    const idx = (storeData.jobs || []).findIndex((j) => j.id === jobId);
    if (idx === -1) return adminJson(request, env, { ok: false, error: "Job not found." }, 404);
    if (request.method === "DELETE") {
      storeData.jobs.splice(idx, 1);
      await payStore.put("admin_hiring_store", JSON.stringify(storeData));
      return adminJson(request, env, { ok: true });
    }
    const body = await request.json().catch(() => ({}));
    storeData.jobs[idx] = { ...storeData.jobs[idx], ...body, id: jobId };
    await payStore.put("admin_hiring_store", JSON.stringify(storeData));
    return adminJson(request, env, { ok: true, job: storeData.jobs[idx] });
  }

  if (request.method === "POST" && path === "/api/admin/hiring/applicants") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_hiring");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const body = await request.json().catch(() => ({}));
    const fullName = String(body.fullName || "").trim();
    const email = String(body.email || "").trim().toLowerCase();
    if (!fullName || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      return adminJson(request, env, { ok: false, error: "Applicant name and valid email required." }, 400);
    }
    const storeData = await readJsonKv(payStore, "admin_hiring_store", { jobs: [], applicants: [] });
    const applicant = {
      id: `app_${crypto.randomUUID().slice(0, 8)}`,
      fullName,
      email,
      phone: String(body.phone || "").trim(),
      jobId: String(body.jobId || "").trim(),
      jobTitle: String(body.jobTitle || "").trim(),
      experienceYears: String(body.experienceYears || "").trim(),
      stage: "APPLIED",
      notes: String(body.notes || "").trim().slice(0, 500),
      interviewDate: String(body.interviewDate || "").trim(),
      onboardedStaffId: "",
      appliedAt: new Date().toISOString(),
    };
    storeData.applicants = [applicant, ...(storeData.applicants || [])];
    await payStore.put("admin_hiring_store", JSON.stringify(storeData));
    await appendAuditLog(payStore, { actorEmail: auth.staff.email, actorRole: auth.staff.role, action: "ADD_APPLICANT", target: applicant.email });
    return adminJson(request, env, { ok: true, applicant });
  }

  const appPutMatch = path.match(/^\/api\/admin\/hiring\/applicants\/([^/]+)$/);
  if ((request.method === "PUT" || request.method === "DELETE") && appPutMatch) {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_hiring");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const appId = decodeURIComponent(appPutMatch[1]);
    const storeData = await readJsonKv(payStore, "admin_hiring_store", { jobs: [], applicants: [] });
    const idx = (storeData.applicants || []).findIndex((a) => a.id === appId);
    if (idx === -1) return adminJson(request, env, { ok: false, error: "Applicant not found." }, 404);
    if (request.method === "DELETE") {
      storeData.applicants.splice(idx, 1);
      await payStore.put("admin_hiring_store", JSON.stringify(storeData));
      return adminJson(request, env, { ok: true });
    }
    const body = await request.json().catch(() => ({}));
    const validStages = ["APPLIED", "SCREENING", "INTERVIEW", "OFFERED", "HIRED", "REJECTED"];
    const nextStage = body.stage && validStages.includes(String(body.stage).toUpperCase())
      ? String(body.stage).toUpperCase()
      : storeData.applicants[idx].stage;
    storeData.applicants[idx] = {
      ...storeData.applicants[idx],
      stage: nextStage,
      notes: body.notes !== undefined ? String(body.notes).slice(0, 500) : storeData.applicants[idx].notes,
      interviewDate: body.interviewDate !== undefined ? String(body.interviewDate) : storeData.applicants[idx].interviewDate,
    };
    await payStore.put("admin_hiring_store", JSON.stringify(storeData));
    return adminJson(request, env, { ok: true, applicant: storeData.applicants[idx] });
  }

  const onboardMatch = path.match(/^\/api\/admin\/hiring\/applicants\/([^/]+)\/onboard$/);
  if (request.method === "POST" && onboardMatch) {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_hiring");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    if (!auth.staff.permissions.includes("manage_staff_access")) {
      return adminJson(request, env, { ok: false, error: "Onboarding into Staff requires 'manage_staff_access' permission." }, 403);
    }

    const appId = decodeURIComponent(onboardMatch[1]);
    const body = await request.json().catch(() => ({}));
    const tempPassword = String(body.password || "");
    if (tempPassword.length < 8) {
      return adminJson(request, env, { ok: false, error: "Temporary staff password (min 8 chars) is required." }, 400);
    }

    const storeData = await readJsonKv(payStore, "admin_hiring_store", { jobs: [], applicants: [] });
    const idx = (storeData.applicants || []).findIndex((a) => a.id === appId);
    if (idx === -1) return adminJson(request, env, { ok: false, error: "Applicant not found." }, 404);
    const applicant = storeData.applicants[idx];

    const role = String(body.role || "SUPPORT_STAFF").toUpperCase();
    const permissions = sanitizePermissions(body.permissions || ROLE_PRESETS[role] || ROLE_PRESETS.SUPPORT_STAFF, role);
    const salt = helpers.generateSaltHex();
    const passwordHash = await helpers.hashPasswordPbkdf2(tempPassword, salt);

    const staffRecord = {
      id: `stf_${crypto.randomUUID().slice(0, 8)}`,
      email: applicant.email,
      fullName: applicant.fullName,
      phone: applicant.phone || "",
      role,
      department: String(body.department || applicant.jobTitle || "Care Operations"),
      permissions,
      salt,
      passwordHash,
      active: true,
      failedAttempts: 0,
      blocked: false,
      createdAt: new Date().toISOString(),
      createdBy: auth.staff.email,
    };

    await authStore.put(`admin_staff:${applicant.email}`, JSON.stringify(staffRecord));
    await appendIndexId(authStore, "admin_staff_index", applicant.email, 200);
    storeData.applicants[idx].stage = "HIRED";
    storeData.applicants[idx].onboardedStaffId = staffRecord.id;
    await payStore.put("admin_hiring_store", JSON.stringify(storeData));

    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "ONBOARD_APPLICANT_AS_STAFF",
      target: applicant.email,
      detail: `${role} (${permissions.length} perms)`,
    });

    const { salt: _s, passwordHash: _h, ...safeStaff } = staffRecord;
    return adminJson(request, env, { ok: true, staff: safeStaff, applicant: storeData.applicants[idx] });
  }

  // --------------------------------------------------------------------------
  // STAFF DIRECTORY & GRANULAR PERMISSION MATRIX
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/admin/staff") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_staff_access");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const idx = await readJsonKv(authStore, "admin_staff_index", []);
    const list = [];
    for (const email of Array.isArray(idx) ? idx : []) {
      const s = await readJsonKv(authStore, `admin_staff:${email}`, null);
      if (!s) continue;
      const { salt: _s, passwordHash: _h, ...safe } = s;
      list.push({ ...safe, permissions: sanitizePermissions(safe.permissions, safe.role) });
    }
    return adminJson(request, env, {
      ok: true,
      staff: list,
      permissionCatalog: PERMISSION_CATALOG,
      rolePresets: ROLE_PRESETS,
    });
  }

  if (request.method === "POST" && path === "/api/admin/staff") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_staff_access");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const body = await request.json().catch(() => ({}));
    const fullName = String(body.fullName || "").trim();
    const email = String(body.email || "").trim().toLowerCase();
    const password = String(body.password || "");
    const role = String(body.role || "SUPPORT_STAFF").toUpperCase();

    if (!fullName || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      return adminJson(request, env, { ok: false, error: "Staff name and valid email required." }, 400);
    }
    if (password.length < 8) {
      return adminJson(request, env, { ok: false, error: "Password must be at least 8 characters." }, 400);
    }
    const existing = await authStore.get(`admin_staff:${email}`);
    if (existing) {
      return adminJson(request, env, { ok: false, error: "A staff account with this email already exists." }, 409);
    }

    const permissions = sanitizePermissions(body.permissions || ROLE_PRESETS[role] || ROLE_PRESETS.SUPPORT_STAFF, role);
    const salt = helpers.generateSaltHex();
    const passwordHash = await helpers.hashPasswordPbkdf2(password, salt);

    const record = {
      id: `stf_${crypto.randomUUID().slice(0, 8)}`,
      email,
      fullName,
      phone: String(body.phone || "").trim(),
      role,
      department: String(body.department || "Operations").trim(),
      permissions,
      salt,
      passwordHash,
      active: true,
      failedAttempts: 0,
      blocked: false,
      createdAt: new Date().toISOString(),
      createdBy: auth.staff.email,
    };
    await authStore.put(`admin_staff:${email}`, JSON.stringify(record));
    await appendIndexId(authStore, "admin_staff_index", email, 200);
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "CREATE_STAFF",
      target: email,
      detail: `${role} (${permissions.join(", ")})`,
    });

    const { salt: _s, passwordHash: _h, ...safe } = record;
    return adminJson(request, env, { ok: true, staff: safe });
  }

  const staffEditMatch = path.match(/^\/api\/admin\/staff\/([^/]+)$/);
  if ((request.method === "PUT" || request.method === "DELETE") && staffEditMatch) {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_staff_access");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const targetEmail = decodeURIComponent(staffEditMatch[1]).trim().toLowerCase();
    const existing = await readJsonKv(authStore, `admin_staff:${targetEmail}`, null);
    if (!existing) {
      return adminJson(request, env, { ok: false, error: "Staff account not found." }, 404);
    }

    if (request.method === "DELETE") {
      if (targetEmail === auth.staff.email) {
        return adminJson(request, env, { ok: false, error: "You cannot delete your own active session account." }, 400);
      }
      await authStore.delete(`admin_staff:${targetEmail}`);
      const idx = await readJsonKv(authStore, "admin_staff_index", []);
      await authStore.put("admin_staff_index", JSON.stringify((Array.isArray(idx) ? idx : []).filter((e) => e !== targetEmail)));
      await appendAuditLog(payStore, { actorEmail: auth.staff.email, actorRole: auth.staff.role, action: "DELETE_STAFF", target: targetEmail });
      return adminJson(request, env, { ok: true });
    }

    const body = await request.json().catch(() => ({}));
    const nextRole = body.role ? String(body.role).toUpperCase() : existing.role;
    const nextPerms = body.permissions !== undefined
      ? sanitizePermissions(body.permissions, nextRole)
      : sanitizePermissions(existing.permissions, nextRole);

    const updated = {
      ...existing,
      fullName: body.fullName !== undefined ? String(body.fullName).trim() : existing.fullName,
      department: body.department !== undefined ? String(body.department).trim() : existing.department,
      role: nextRole,
      permissions: nextPerms,
      active: body.active !== undefined ? Boolean(body.active) : existing.active,
      blocked: body.unblock ? false : existing.blocked,
      failedAttempts: body.unblock ? 0 : existing.failedAttempts,
      updatedAt: new Date().toISOString(),
    };

    if (body.newPassword && String(body.newPassword).length >= 8) {
      const salt = helpers.generateSaltHex();
      updated.salt = salt;
      updated.passwordHash = await helpers.hashPasswordPbkdf2(String(body.newPassword), salt);
      updated.blocked = false;
      updated.failedAttempts = 0;
    }

    await authStore.put(`admin_staff:${targetEmail}`, JSON.stringify(updated));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "UPDATE_STAFF_ACCESS",
      target: targetEmail,
      detail: `Active=${updated.active}, Role=${updated.role}, Perms=${updated.permissions.length}`,
    });

    const { salt: _s, passwordHash: _h, ...safe } = updated;
    return adminJson(request, env, { ok: true, staff: safe });
  }

  // --------------------------------------------------------------------------
  // CUSTOM UI THEME & APK BANNER STUDIO
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/admin/ui-theme") {
    const auth = await authenticateAdminRequest(request, env, helpers);
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const theme = await getEffectiveUiTheme(env, helpers);
    return adminJson(request, env, { ok: true, theme });
  }

  if (request.method === "PUT" && path === "/api/admin/ui-theme") {
    const auth = await authenticateAdminRequest(request, env, helpers, "customize_ui");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const body = await request.json().catch(() => ({}));
    const current = await getEffectiveUiTheme(env, helpers);
    const updated = {
      ...current,
      ...body,
      apkBanner: { ...current.apkBanner, ...(body.apkBanner || {}) },
      updatedAt: new Date().toISOString(),
      updatedBy: auth.staff.email,
    };
    await payStore.put("admin_config:ui_theme", JSON.stringify(updated));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "UPDATE_UI_THEME",
      detail: `Preset=${updated.preset}, Dark=${updated.darkMode}`,
    });
    return adminJson(request, env, { ok: true, theme: updated });
  }

  // --------------------------------------------------------------------------
  // AUDIT LOGS
  // --------------------------------------------------------------------------
  if (request.method === "GET" && path === "/api/admin/audit-logs") {
    const auth = await authenticateAdminRequest(request, env, helpers);
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    if (!auth.staff.permissions.includes("view_analytics") && !auth.staff.permissions.includes("manage_staff_access")) {
      return adminJson(request, env, { ok: false, error: "Permission denied." }, 403);
    }
    const logs = await readJsonKv(payStore, "admin_audit_logs", []);
    return adminJson(request, env, { ok: true, logs });
  }

  // --------------------------------------------------------------------------
  // GROWTH & CLOUDFLARE SECURITY SHIELD ROUTES
  // --------------------------------------------------------------------------
  const growthCtx = {
    adminJson,
    authenticateAdminRequest,
    readJsonKv,
    appendAuditLog,
    aggregateAllClients,
  };
  if (
    path.startsWith("/api/admin/campaigns") ||
    path.startsWith("/api/admin/renewals") ||
    path.startsWith("/api/admin/referrals")
  ) {
    const growthResp = await handleAdminGrowthRoutes(request, path, env, helpers, growthCtx);
    if (growthResp) return growthResp;
  }

  if (path.startsWith("/api/admin/security")) {
    const secResp = await handleAdminSecurityRoutes(request, path, env, helpers, growthCtx);
    if (secResp) return secResp;
  }

  if (path.startsWith("/api/admin/refer-earn")) {
    const referResp = await handleReferEarnAdminAndAppRoutes(request, url, env, helpers, { adminJson, authenticateAdminRequest });
    if (referResp) return referResp;
  }

  if (path.startsWith("/api/admin/deploy/")) {
    const depResp = await handleAdminDeployRoutes(request, path, env, helpers, growthCtx);
    if (depResp) return depResp;
  }

  if (path.startsWith("/api/admin/reviews") || path.startsWith("/api/admin/founder-message")) {
    const revResp = await handleAdminReviewRoutes(request, url, env, helpers, growthCtx);
    if (revResp) return revResp;
  }

  return adminJson(request, env, { error: "Admin API route not found." }, 404);
}

export { readJsonKv, appendAuditLog };
