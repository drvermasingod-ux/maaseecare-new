/**
 * Maa See Care — Secure Multi-Gateway Payment, Single-Use Voucher & Auth Cloudflare Worker
 *
 * Security Architecture:
 * 1. Four isolated section plans + All-Access Annual Bundle priced strictly server-side:
 *    - PREGNANT_CARE (₹399), CONCEIVE_CARE (₹299), IVF_CARE (₹499), POSTPARTUM_CARE (₹349), ALL_JOURNEYS_BUNDLE (₹1299)
 * 2. Anti-tampering protection:
 *    - Client CANNOT override plan price; create-order derives finalAmountInr on server & mints HMAC-SHA256 orderToken.
 *    - verify-order binds uid + planId + expected finalAmountInr and enforces paidAmount >= expectedAmountInr
 *      on Razorpay, Cashfree, MobiKwik, and Youpi PG.
 *    - Unverified manual 12-digit UPI UTR cannot auto-activate paid plans unless ALLOW_UNVERIFIED_MANUAL_UTR === "true".
 * 3. Single-use Voucher / Coupon enforcement:
 *    - Each voucher code can be redeemed AT MOST ONCE per user UID / email.
 * 4. Email/Password Auth + 3-Attempt Counter & Block + Email Reset Link:
 *    - PBKDF2-SHA256 salted password hashes.
 *    - Tracks failed password attempts (1/3, 2/3, 3/3) and locks account after 3 failed attempts.
 *    - /api/auth/forgot-password emails a single-use 15-minute reset link to the user's registered email ID.
 *    - Submitting /auth/reset-password updates the password AND resets failedAttempts = 0 (unblocking account).
 */

import {
  handleAdminAndAppRoutes,
  recordClientDirectoryEntry,
  getAdminVoucherCatalog,
  getEffectiveApkConfig,
  getEffectivePlanCatalog,
  resolveEffectivePlan,
  aggregateAllClients,
  readJsonKv,
  appendAuditLog,
  recordTrialConversion,
  authenticateAdminRequest,
  adminCorsHeaders,
} from "./admin.js";
import { handleErrorIntelligenceRoutes } from "./errorIntelligence.js";
import {
  createD1KvAdapter,
  createResilientKvAdapter,
  getStorageMode,
  handleStorageRoutes,
} from "./storage.js";
import { handlePublicAndClientReviewRoutes } from "./reviews.js";
import {
  applySecurityHeaders,
  generateCspNonce,
  getClientIp,
  inspectIncomingRequest,
  verifyTurnstileToken,
} from "./security.js";
import {
  runAutoRenewalSweep,
  validateDoctorReferralWithHelpers,
  attributeReferralSignup,
  attributeReferralConversion,
} from "./growth.js";
import { handleFamilyRoutes } from "./family.js";
import { handleClientProfileRoutes } from "./clientProfiles.js";
import {
  getEffectiveReferEarnConfig,
  getOrCreateUserWallet,
  validateClientReferralCode,
  lookupPublicInviteCode,
  recordClientReferralSignup,
  computeWalletDeduction,
  computeFriendWelcomeDiscount,
  consumeWalletForOrder,
  creditReferralRewardOnConversion,
} from "./referEarn.js";

export const PLANS_INR = {
  PREGNANT_CARE: {
    id: "PREGNANT_CARE",
    title: "Pregnancy Care Plan",
    amountInr: 399,
    durationDays: 90,
    journeyScope: "PREGNANT",
    maxSharedMembers: 0,
  },
  CONCEIVE_CARE: {
    id: "CONCEIVE_CARE",
    title: "Fertility & Conceive Plan",
    amountInr: 299,
    durationDays: 90,
    journeyScope: "CONCEIVE",
    maxSharedMembers: 0,
  },
  IVF_CARE: {
    id: "IVF_CARE",
    title: "IUI / IVF Treatment Plan",
    amountInr: 499,
    durationDays: 90,
    journeyScope: "IVF_IUI",
    maxSharedMembers: 1,
  },
  POSTPARTUM_CARE: {
    id: "POSTPARTUM_CARE",
    title: "Postpartum & Baby Plan",
    amountInr: 349,
    durationDays: 90,
    journeyScope: "POSTPARTUM",
    maxSharedMembers: 0,
  },
  COUPLE_SHARE_PLAN: {
    id: "COUPLE_SHARE_PLAN",
    title: "Couple Care Plan (1 Share)",
    amountInr: 499,
    durationDays: 90,
    journeyScope: "ALL",
    maxSharedMembers: 1,
  },
  FAMILY_CIRCLE_PLAN: {
    id: "FAMILY_CIRCLE_PLAN",
    title: "Family Circle Plan (3 Shares)",
    amountInr: 799,
    durationDays: 90,
    journeyScope: "ALL",
    maxSharedMembers: 3,
  },
  ALL_JOURNEYS_BUNDLE: {
    id: "ALL_JOURNEYS_BUNDLE",
    title: "All 4 Journeys Annual Pass",
    amountInr: 1299,
    durationDays: 365,
    journeyScope: "ALL",
    maxSharedMembers: 3,
  },
};

const LEGACY_PLAN_ALIASES = {
  MONTHLY_CARE: "PREGNANT_CARE",
  QUARTERLY_MATERNAL: "IVF_CARE",
  ANNUAL_FAMILY: "ALL_JOURNEYS_BUNDLE",
};

const ALL_GATEWAYS = ["YOUPI", "RAZORPAY", "CASHFREE", "MOBIKWIK", "UPI"];

// Ephemeral fallback map used only when KV namespaces aren't bound yet (e.g. unit tests / initial setup)
const EPHEMERAL_MEMORY_KV = new Map();

function createMemoryKvAdapter() {
  return {
    async get(key) {
      const entry = EPHEMERAL_MEMORY_KV.get(key);
      if (!entry) return null;
      if (entry.expiresAt && entry.expiresAt < Date.now()) {
        EPHEMERAL_MEMORY_KV.delete(key);
        return null;
      }
      return entry.value;
    },
    async put(key, value, opts = {}) {
      const expiresAt = opts?.expirationTtl ? Date.now() + Number(opts.expirationTtl) * 1000 : null;
      EPHEMERAL_MEMORY_KV.set(key, { value: String(value), expiresAt });
    },
    async delete(key) {
      EPHEMERAL_MEMORY_KV.delete(key);
    },
  };
}

export function clearEphemeralTestStore() {
  EPHEMERAL_MEMORY_KV.clear();
}

// Keep existing production auth/payment KV namespaces as the source of truth.
 // D1 is used for structured client profiles and only acts as a KV fallback when
 // the corresponding KV namespace is not bound.
function attachD1Fallback(kvStore, d1Store) {
  if (!kvStore || !d1Store || kvStore.__d1FallbackAttached) return kvStore;
  const origGet = typeof kvStore.get === "function" ? kvStore.get.bind(kvStore) : null;
  const origPut = typeof kvStore.put === "function" ? kvStore.put.bind(kvStore) : null;
  const origDelete = typeof kvStore.delete === "function" ? kvStore.delete.bind(kvStore) : null;
  const origList = typeof kvStore.list === "function" ? kvStore.list.bind(kvStore) : null;
  kvStore.get = async (key) => {
    if (d1Store) {
      try {
        const v = await d1Store.get(key);
        if (v !== null && v !== undefined) return v;
      } catch (e) {
        console.warn("d1 get failed:", e && e.message);
      }
    }
    if (origGet) {
      try { return await origGet(key); } catch (e) { console.warn("kv get failed:", e && e.message); return null; }
    }
    return null;
  };
  kvStore.put = async (key, value, opts = {}) => {
    if (origPut) {
      try {
        await origPut(key, value, opts);
        return;
      } catch (e) {
        console.warn("kv put failed, falling back to d1:", e && e.message);
      }
    }
    if (d1Store) {
      await d1Store.put(key, value, opts);
      return;
    }
    throw new Error("KV put() failed and no D1 fallback available.");
  };
  kvStore.delete = async (key) => {
    if (origDelete) {
      try { await origDelete(key); } catch (e) { console.warn("kv delete failed:", e && e.message); }
    }
    if (d1Store) {
      try { await d1Store.delete(key); } catch (e) { console.warn("d1 delete failed:", e && e.message); }
    }
  };
  kvStore.list = async (opts = {}) => {
    if (d1Store) {
      try {
        const r = await d1Store.list(opts);
        if (r && Array.isArray(r.keys) && r.keys.length > 0) return r;
      } catch (e) { console.warn("d1 list failed:", e && e.message); }
    }
    if (origList) {
      try { return await origList(opts); } catch (e) { console.warn("kv list failed:", e && e.message); }
    }
    return { keys: [], list_complete: true };
  };
  kvStore.__d1FallbackAttached = true;
  return kvStore;
}

export function getAuthStore(env) {
  if (env?.AUTH_KV) {
    if (env?.DB) attachD1Fallback(env.AUTH_KV, createD1KvAdapter(env.DB, "auth"));
    return env.AUTH_KV;
  }
  if (env?.DB) return createD1KvAdapter(env.DB, "auth");
  return env?.PAYMENTS_KV || createMemoryKvAdapter();
}

export function getPaymentsStore(env) {
  if (env?.PAYMENTS_KV) {
    if (env?.DB) attachD1Fallback(env.PAYMENTS_KV, createD1KvAdapter(env.DB, "payments"));
    return env.PAYMENTS_KV;
  }
  if (env?.DB) return createD1KvAdapter(env.DB, "payments");
  return env?.AUTH_KV || createMemoryKvAdapter();
}

export function getKvOnlyStore(env) {
  if (env?.PAYMENTS_KV) return env.PAYMENTS_KV;
  if (env?.AUTH_KV) return env.AUTH_KV;
  return createMemoryKvAdapter();
}

export function calculateAgeYearsFromIso(dobIso, refDate = new Date()) {
  const trimmed = String(dobIso || "").trim();
  if (!/^\d{4}-\d{2}-\d{2}$/.test(trimmed)) return null;
  const [y, m, d] = trimmed.split("-").map((n) => Number(n));
  const birth = new Date(Date.UTC(y, m - 1, d));
  if (
    Number.isNaN(birth.getTime()) ||
    birth.getUTCFullYear() !== y ||
    birth.getUTCMonth() !== m - 1 ||
    birth.getUTCDate() !== d
  ) {
    return null;
  }
  const refYear = refDate.getUTCFullYear();
  const refMonth = refDate.getUTCMonth() + 1;
  const refDay = refDate.getUTCDate();
  if (y > refYear || (y === refYear && (m > refMonth || (m === refMonth && d > refDay)))) {
    return null;
  }
  let age = refYear - y;
  if (refMonth < m || (refMonth === m && refDay < d)) {
    age -= 1;
  }
  return Math.max(0, age);
}

export async function allocateNextAccountId(env) {
  const store = getAuthStore(env);
  const rawSeq = await store.get("seq:account_id");
  const prevNum = rawSeq ? Number(rawSeq) : 2700000;
  const nextNum = Number.isFinite(prevNum) && prevNum >= 2700000 ? prevNum + 1 : 2700001;
  await store.put("seq:account_id", String(nextNum));
  return `MSC${nextNum}`;
}

export function resolvePlan(planId) {
  const raw = String(planId || "PREGNANT_CARE").trim().toUpperCase();
  const mappedId = LEGACY_PLAN_ALIASES[raw] || raw;
  return PLANS_INR[mappedId] || null;
}

function jsonResponse(body, status = 200) {
  return new Response(JSON.stringify(body, null, 2), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
      "Access-Control-Allow-Headers":
        "Content-Type, Authorization, X-MSC-Platform, X-MSC-App-Version, X-MSC-Timestamp, X-MSC-Nonce, X-MSC-Install-Id, X-MSC-Client-Digest",
    },
  });
}

function htmlResponse(html, status = 200, cspNonce = "") {
  const headers = { "Content-Type": "text/html; charset=utf-8" };
  if (cspNonce) {
    headers["X-MSC-CSP-Nonce"] = cspNonce;
  }
  return new Response(html, { status, headers });
}

export function getEnabledGateways(env) {
  const raw = String(env.ACTIVE_PAYMENT_GATEWAY || "YOUPI,RAZORPAY,CASHFREE,MOBIKWIK,UPI")
    .split(",")
    .map((s) => s.trim().toUpperCase())
    .filter((s) => ALL_GATEWAYS.includes(s));
  return raw.length > 0 ? Array.from(new Set(raw)) : ["YOUPI"];
}

export function getGatewaySecretStatus(env) {
  return {
    YOUPI: Boolean(env.YOUPI_BASE_URL && env.YOUPI_API_KEY),
    RAZORPAY: Boolean(env.RAZORPAY_KEY_ID && env.RAZORPAY_KEY_SECRET),
    CASHFREE: Boolean(env.CASHFREE_CLIENT_ID && env.CASHFREE_CLIENT_SECRET),
    MOBIKWIK: Boolean(env.MOBIKWIK_MERCHANT_ID && env.MOBIKWIK_SECRET_KEY),
    UPI: Boolean(env.UPI_VPA),
  };
}

function toBase64(bytes) {
  let binary = "";
  const arr = new Uint8Array(bytes);
  for (let i = 0; i < arr.byteLength; i++) {
    binary += String.fromCharCode(arr[i]);
  }
  return btoa(binary);
}

function toBase64Url(bytes) {
  return toBase64(bytes).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function strToBase64Url(str) {
  return toBase64Url(new TextEncoder().encode(str));
}

function base64UrlToUint8Array(b64u) {
  const b64 = b64u.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((b64u.length + 3) % 4);
  const bin = atob(b64);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return bytes;
}

function base64UrlToStr(b64u) {
  return new TextDecoder().decode(base64UrlToUint8Array(b64u));
}

function toHex(bytes) {
  return Array.from(new Uint8Array(bytes))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

export async function hmacSha256Hex(secret, message) {
  const enc = new TextEncoder();
  const key = await crypto.subtle.importKey(
    "raw",
    enc.encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sig = await crypto.subtle.sign("HMAC", key, enc.encode(message));
  return toHex(sig);
}

export async function hmacSha256Base64(secret, message) {
  const enc = new TextEncoder();
  const key = await crypto.subtle.importKey(
    "raw",
    enc.encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sig = await crypto.subtle.sign("HMAC", key, enc.encode(message));
  return toBase64(sig);
}

async function sha256Hex(str) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(str));
  return toHex(digest);
}

function timingSafeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function escapeHtml(str) {
  return String(str || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function buildOrderId(gateway) {
  const rand = crypto.randomUUID().replace(/-/g, "").slice(0, 12).toUpperCase();
  return `MSC_${gateway.slice(0, 3)}_${Date.now()}_${rand}`;
}

function getOrderSigningSecret(env) {
  return String(
    env.ORDER_SIGNING_SECRET ||
      env.AUTH_SIGNING_SECRET ||
      env.YOUPI_API_KEY ||
      env.RAZORPAY_KEY_SECRET ||
      env.CASHFREE_CLIENT_SECRET ||
      env.MOBIKWIK_SECRET_KEY ||
      ""
  ).trim();
}

async function signPayloadToken(secret, payload) {
  const bodyB64 = strToBase64Url(JSON.stringify(payload));
  const sigHex = await hmacSha256Hex(secret, bodyB64);
  return `${bodyB64}.${sigHex}`;
}

async function verifyPayloadToken(secret, token) {
  if (!token || typeof token !== "string" || !token.includes(".")) return null;
  const parts = token.split(".");
  if (parts.length !== 2) return null;
  const [bodyB64, sigHex] = parts;
  const expectedSig = await hmacSha256Hex(secret, bodyB64);
  if (!timingSafeEqual(sigHex.toLowerCase(), expectedSig.toLowerCase())) return null;
  try {
    const parsed = JSON.parse(base64UrlToStr(bodyB64));
    if (parsed.exp && Number(parsed.exp) < Math.floor(Date.now() / 1000)) {
      return null;
    }
    return parsed;
  } catch {
    return null;
  }
}

const FIREBASE_JWKS_URL = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
let _jwksCache = { keys: [], fetchedAtMs: 0 };

async function getFirebaseJwksKeys(env, forceRefresh = false) {
  const overrideRaw = String(env?.FIREBASE_JWKS_JSON || "").trim();
  if (overrideRaw) {
    const parsed = JSON.parse(overrideRaw);
    return Array.isArray(parsed?.keys) ? parsed.keys : [];
  }
  const now = Date.now();
  if (!forceRefresh && _jwksCache.keys.length > 0 && now - _jwksCache.fetchedAtMs < 3600 * 1000) {
    return _jwksCache.keys;
  }
  const res = await fetch(FIREBASE_JWKS_URL);
  if (!res.ok) throw new Error(`Firebase JWKS fetch failed (${res.status})`);
  const data = await res.json();
  const keys = Array.isArray(data?.keys) ? data.keys : [];
  _jwksCache = { keys, fetchedAtMs: now };
  return keys;
}

/**
 * Decodes Firebase ID Token claims, enforces RS256 algorithm, expiry, project audience,
 * and verifies RSA-SHA256 cryptographic signature via Google SecureToken JWKS whenever `kid`
 * is present or `ENFORCE_FIREBASE_JWT_SIGNATURE === "true"` / `FIREBASE_JWKS_JSON` is provided.
 */
function parseAndValidateBearerToken(authHeader, env) {
  if (!authHeader || !authHeader.startsWith("Bearer ")) {
    return { valid: false, error: "Missing Authorization Bearer Firebase ID token." };
  }
  const token = authHeader.slice(7).trim();
  const parts = token.split(".");
  if (parts.length !== 3) {
    return { valid: false, error: "Malformed Firebase ID token." };
  }
  try {
    const header = JSON.parse(base64UrlToStr(parts[0]));
    if (!header || header.alg !== "RS256") {
      return { valid: false, error: "Unsupported Firebase ID token algorithm." };
    }
    const claims = JSON.parse(base64UrlToStr(parts[1]));
    const nowSec = Math.floor(Date.now() / 1000);
    if (!claims.sub || (claims.exp && claims.exp < nowSec)) {
      return { valid: false, error: "Firebase session expired. Please sign in again." };
    }
    if (env?.FIREBASE_PROJECT_ID && claims.aud && claims.aud !== env.FIREBASE_PROJECT_ID) {
      return { valid: false, error: "Token project mismatch." };
    }
    if (env?.FIREBASE_PROJECT_ID && claims.iss && claims.iss !== `https://securetoken.google.com/${env.FIREBASE_PROJECT_ID}`) {
      return { valid: false, error: "Token issuer mismatch." };
    }
    return {
      valid: true,
      uid: claims.sub,
      email: String(claims.email || "").trim().toLowerCase(),
      header,
      signingInput: `${parts[0]}.${parts[1]}`,
      signatureB64u: parts[2],
    };
  } catch {
    return { valid: false, error: "Invalid Firebase ID token encoding." };
  }
}

async function parseAndValidateBearerTokenAsync(authHeader, env) {
  const base = parseAndValidateBearerToken(authHeader, env);
  if (!base.valid) return base;

  const kid = String(base.header?.kid || "").trim();
  const mustVerifySig =
    Boolean(kid) ||
    Boolean(env?.FIREBASE_JWKS_JSON) ||
    String(env?.ENFORCE_FIREBASE_JWT_SIGNATURE || "").toLowerCase() === "true";

  if (!mustVerifySig) {
    return { valid: true, uid: base.uid, email: base.email };
  }
  if (!kid) {
    return { valid: false, error: "Firebase ID token is missing key identifier (kid)." };
  }

  try {
    let keys = await getFirebaseJwksKeys(env, false);
    let jwk = keys.find((k) => k && k.kid === kid);
    if (!jwk && !env?.FIREBASE_JWKS_JSON) {
      keys = await getFirebaseJwksKeys(env, true);
      jwk = keys.find((k) => k && k.kid === kid);
    }
    if (!jwk) {
      return { valid: false, error: "Unknown Firebase signing key (kid)." };
    }
    const cryptoKey = await crypto.subtle.importKey(
      "jwk",
      jwk,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["verify"]
    );
    const sigBytes = base64UrlToUint8Array(base.signatureB64u);
    const dataBytes = new TextEncoder().encode(base.signingInput);
    const verified = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", cryptoKey, sigBytes, dataBytes);
    if (!verified) {
      return { valid: false, error: "Invalid Firebase ID token signature." };
    }
    return { valid: true, uid: base.uid, email: base.email };
  } catch {
    return { valid: false, error: "Firebase ID token signature verification failed." };
  }
}

// ============================================================================
// SINGLE-USE VOUCHER / COUPON HELPERS
// ============================================================================

function parseVoucherCatalog(env) {
  const raw = String(env.PAYMENT_VOUCHERS_JSON || "").trim();
  if (!raw) return {};
  try {
    const parsed = JSON.parse(raw);
    const catalog = {};
    if (Array.isArray(parsed)) {
      for (const item of parsed) {
        if (item && item.code) {
          catalog[String(item.code).trim().toUpperCase()] = item;
        }
      }
    } else if (parsed && typeof parsed === "object") {
      for (const [k, v] of Object.entries(parsed)) {
        if (v && typeof v === "object") {
          catalog[String(k).trim().toUpperCase()] = { ...v, code: String(k).trim().toUpperCase() };
        }
      }
    }
    return catalog;
  } catch {
    return {};
  }
}

async function hasUserRedeemedVoucher(env, uid, email, code) {
  const store = getPaymentsStore(env);
  const cleanCode = String(code || "").trim().toUpperCase();
  if (!cleanCode) return false;
  const uidHit = await store.get(`voucher_used:${uid}:${cleanCode}`);
  if (uidHit) return true;
  if (email) {
    const emailHash = await sha256Hex(email.trim().toLowerCase());
    const emailHit = await store.get(`voucher_email:${emailHash}:${cleanCode}`);
    if (emailHit) return true;
  }
  return false;
}

async function markVoucherRedeemed(env, uid, email, code, metadata) {
  const store = getPaymentsStore(env);
  const cleanCode = String(code || "").trim().toUpperCase();
  if (!cleanCode) return;
  const record = JSON.stringify({
    uid,
    code: cleanCode,
    redeemedAt: new Date().toISOString(),
    ...metadata,
  });
  await store.put(`voucher_used:${uid}:${cleanCode}`, record);
  if (email) {
    const emailHash = await sha256Hex(email.trim().toLowerCase());
    await store.put(`voucher_email:${emailHash}:${cleanCode}`, record);
  }
}

export async function evaluateVoucherForPlan(env, { uid, email, voucherCode, plan }) {
  const cleanCode = String(voucherCode || "").trim().toUpperCase();
  if (!cleanCode) {
    return {
      valid: false,
      code: "",
      planId: plan.id,
      baseAmountInr: plan.amountInr,
      discountInr: 0,
      finalAmountInr: plan.amountInr,
      message: "Enter a voucher code first.",
      alreadyRedeemed: false,
    };
  }

  const envCatalog = parseVoucherCatalog(env);
  const dynamicCatalog = await getAdminVoucherCatalog(env, { getPaymentsStore });
  const catalog = { ...envCatalog, ...dynamicCatalog };
  const def = catalog[cleanCode];
  if (!def || def.active === false) {
    return {
      valid: false,
      code: cleanCode,
      planId: plan.id,
      baseAmountInr: plan.amountInr,
      discountInr: 0,
      finalAmountInr: plan.amountInr,
      message: `Voucher code '${cleanCode}' is invalid or currently closed.`,
      alreadyRedeemed: false,
    };
  }

  if (def.expiresAt) {
    const expMs = Date.parse(String(def.expiresAt));
    if (!Number.isNaN(expMs) && expMs < Date.now()) {
      return {
        valid: false,
        code: cleanCode,
        planId: plan.id,
        baseAmountInr: plan.amountInr,
        discountInr: 0,
        finalAmountInr: plan.amountInr,
        message: `Voucher code '${cleanCode}' has expired.`,
        alreadyRedeemed: false,
      };
    }
  }

  const allowedPlans = Array.isArray(def.plans)
    ? def.plans.map((p) => String(p).trim().toUpperCase())
    : ["ALL"];
  if (!allowedPlans.includes("ALL") && !allowedPlans.includes(plan.id)) {
    return {
      valid: false,
      code: cleanCode,
      planId: plan.id,
      baseAmountInr: plan.amountInr,
      discountInr: 0,
      finalAmountInr: plan.amountInr,
      message: `Voucher '${cleanCode}' is not valid for ${plan.title}.`,
      alreadyRedeemed: false,
    };
  }

  const alreadyUsed = await hasUserRedeemedVoucher(env, uid, email, cleanCode);
  if (alreadyUsed) {
    return {
      valid: false,
      code: cleanCode,
      planId: plan.id,
      baseAmountInr: plan.amountInr,
      discountInr: 0,
      finalAmountInr: plan.amountInr,
      message: `Voucher '${cleanCode}' can only be used once per account and has already been redeemed.`,
      alreadyRedeemed: true,
    };
  }

  const type = String(def.type || "PERCENT").trim().toUpperCase();
  const value = Number(def.value || 0);
  let discountInr = 0;
  let discountLabel = "";
  if (type === "PERCENT") {
    const pct = Math.max(0, Math.min(100, value));
    discountInr = Math.floor((plan.amountInr * pct) / 100);
    discountLabel = `${pct}% OFF`;
  } else {
    discountInr = Math.max(0, Math.min(plan.amountInr, Math.floor(value)));
    discountLabel = `₹${discountInr} OFF`;
  }

  const finalAmountInr = Math.max(0, plan.amountInr - discountInr);
  return {
    valid: discountInr > 0,
    code: cleanCode,
    planId: plan.id,
    baseAmountInr: plan.amountInr,
    discountInr,
    finalAmountInr,
    discountLabel,
    alreadyRedeemed: false,
    message:
      finalAmountInr === 0
        ? `100% Voucher applied! ${plan.title} can be activated once for free.`
        : `Voucher applied (${discountLabel}): Payable amount ₹${finalAmountInr} (saved ₹${discountInr}). Single-use per user.`,
  };
}

// ============================================================================
// PAYMENT GATEWAY ADAPTERS WITH STRICT ANTI-TAMPERING AMOUNT VERIFICATION
// ============================================================================

export function buildMobikwikChecksumString(params) {
  const keys = Object.keys(params)
    .filter((k) => k !== "checksum" && params[k] !== undefined && params[k] !== null && params[k] !== "")
    .sort();
  return keys.map((k) => `${k}=${params[k]}`).join("&");
}

function buildDirectUpiUri({ vpa, merchantName, orderId, amountInr, note }) {
  const params = new URLSearchParams({
    pa: vpa,
    pn: merchantName || "Maa See Care",
    tr: orderId,
    tn: note || "Maa See Care Membership",
    am: Number(amountInr).toFixed(2),
    cu: "INR",
  });
  return `upi://pay?${params.toString()}`;
}

const YOUPI_PAID_STATUSES = new Set([
  "PAID",
  "SUCCESS",
  "COMPLETED",
  "SETTLED",
  "CAPTURED",
  "OBSERVED_SUCCESS",
  "RECONCILED",
]);

async function createYoupiOrder(env, { orderId, plan, finalAmountInr, customerName, customerEmail, customerPhone, callbackUrl }) {
  if (!env.YOUPI_BASE_URL || !env.YOUPI_API_KEY) {
    throw new Error("YOUPI_BASE_URL and YOUPI_API_KEY are not set in Cloudflare Variables.");
  }
  const baseUrl = String(env.YOUPI_BASE_URL).trim().replace(/\/+$/, "");
  if (!baseUrl.startsWith("https://")) {
    throw new Error("YOUPI_BASE_URL must start with https://");
  }
  const res = await fetch(`${baseUrl}/api/v1/orders`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${env.YOUPI_API_KEY.trim()}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      amount: finalAmountInr,
      reference: orderId,
      currency: "INR",
      customer_name: customerName || "Maa See Care Member",
      customer_email: customerEmail || undefined,
      customer_phone: String(customerPhone || "").replace(/\D/g, "").slice(-10) || undefined,
      redirect_url: `${callbackUrl}?gateway=YOUPI&orderId=${encodeURIComponent(orderId)}`,
    }),
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data?.message || data?.error || `Youpi PG API failed (${res.status})`);
  }
  return {
    orderId,
    gatewayOrderId: data.order_id || data.orderId || orderId,
    checkoutUrl: data.payment_url || data.paymentUrl || "",
    upiIntentUri: data.intent_link || data.intentLink || "",
    status: String(data.status || "PENDING").toUpperCase(),
  };
}

async function verifyYoupiOrder(env, { orderId, gatewayOrderId, utrNumber, expectedAmountInr }) {
  if (!env.YOUPI_BASE_URL || !env.YOUPI_API_KEY) {
    throw new Error("Youpi PG Cloudflare variables (YOUPI_BASE_URL / YOUPI_API_KEY) missing.");
  }
  const baseUrl = String(env.YOUPI_BASE_URL).trim().replace(/\/+$/, "");
  const ref = gatewayOrderId || orderId;
  if (!ref) {
    return { paid: false, status: "MISSING_REFERENCE", message: "Youpi PG order ID required." };
  }
  const authHeader = { Authorization: `Bearer ${env.YOUPI_API_KEY.trim()}` };
  const statusRes = await fetch(`${baseUrl}/api/v1/orders/${encodeURIComponent(ref)}`, {
    headers: authHeader,
  });
  let data = await statusRes.json().catch(() => ({}));
  let statusStr = String(data?.status || data?.data?.status || "").toUpperCase();
  let paid = YOUPI_PAID_STATUSES.has(statusStr);

  if (!paid && /^\d{12}$/.test(String(utrNumber || "").trim())) {
    const capRes = await fetch(`${baseUrl}/api/v1/orders/${encodeURIComponent(ref)}/capture`, {
      method: "POST",
      headers: {
        ...authHeader,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ utr: String(utrNumber).trim() }),
    });
    const capData = await capRes.json().catch(() => ({}));
    if (capRes.ok) {
      data = capData;
      statusStr = String(capData?.status || capData?.data?.status || "").toUpperCase();
      paid = YOUPI_PAID_STATUSES.has(statusStr);
    }
  } else if (!statusRes.ok) {
    throw new Error(data?.message || data?.error || `Youpi PG verify failed (${statusRes.status})`);
  }

  // Anti-tampering amount assertion: reject partial/₹1-₹2 payments for ₹399+ plans
  const rawPaidAmt =
    data?.paid_amount ?? data?.data?.paid_amount ?? data?.amount ?? data?.data?.amount;
  const paidAmtNum =
    rawPaidAmt !== undefined && rawPaidAmt !== null && rawPaidAmt !== "" ? Number(rawPaidAmt) : null;
  if (paid && paidAmtNum !== null && Number.isFinite(paidAmtNum) && paidAmtNum + 0.01 < expectedAmountInr) {
    return {
      paid: false,
      amountTampered: true,
      status: "AMOUNT_MISMATCH",
      gatewayOrderId: data?.order_id || data?.orderId || ref,
      paidAmountInr: paidAmtNum,
      expectedAmountInr,
      message: `Security Alert: Paid amount ₹${paidAmtNum} is less than required plan price ₹${expectedAmountInr}. Membership NOT activated.`,
    };
  }

  return {
    paid,
    status: paid ? "PAID" : statusStr || "PENDING",
    gatewayOrderId: data?.order_id || data?.orderId || ref,
    amountInr: paidAmtNum ?? expectedAmountInr,
    message: paid
      ? `Youpi PG payment verified (${statusStr}).`
      : "Payment not confirmed on Youpi PG yet. Complete UPI/QR payment and retry Verify.",
  };
}

async function createRazorpayOrder(env, { orderId, plan, finalAmountInr, customerName, customerEmail, customerPhone, callbackUrl }) {
  if (!env.RAZORPAY_KEY_ID || !env.RAZORPAY_KEY_SECRET) {
    throw new Error("RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET are not set in Cloudflare Variables.");
  }
  const authToken = btoa(`${env.RAZORPAY_KEY_ID}:${env.RAZORPAY_KEY_SECRET}`);
  const cleanPhone = String(customerPhone || "").replace(/\D/g, "").slice(-10);
  const res = await fetch("https://api.razorpay.com/v1/payment_links", {
    method: "POST",
    headers: {
      Authorization: `Basic ${authToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      amount: Math.round(finalAmountInr * 100),
      currency: "INR",
      accept_partial: false,
      reference_id: orderId,
      description: `${plan.title} (${plan.durationDays} days)`,
      customer: {
        name: customerName || "Maa See Care Member",
        email: customerEmail || undefined,
        contact: cleanPhone.length === 10 ? `+91${cleanPhone}` : undefined,
      },
      notify: { sms: false, email: false },
      callback_url: `${callbackUrl}?gateway=RAZORPAY&orderId=${encodeURIComponent(orderId)}`,
      callback_method: "get",
    }),
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data?.error?.description || `Razorpay API failed (${res.status})`);
  }
  return {
    orderId,
    gatewayOrderId: data.id,
    checkoutUrl: data.short_url,
    upiIntentUri: "",
    status: "CREATED",
  };
}

async function verifyRazorpayOrder(env, { gatewayOrderId, expectedAmountInr }) {
  if (!env.RAZORPAY_KEY_ID || !env.RAZORPAY_KEY_SECRET) {
    throw new Error("Razorpay Cloudflare secrets missing.");
  }
  if (!gatewayOrderId) {
    return { paid: false, status: "MISSING_REFERENCE", message: "Razorpay payment link ID required." };
  }
  const authToken = btoa(`${env.RAZORPAY_KEY_ID}:${env.RAZORPAY_KEY_SECRET}`);
  const res = await fetch(`https://api.razorpay.com/v1/payment_links/${encodeURIComponent(gatewayOrderId)}`, {
    headers: { Authorization: `Basic ${authToken}` },
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data?.error?.description || `Razorpay verify failed (${res.status})`);
  }
  const statusPaid = String(data.status || "").toLowerCase() === "paid";
  const amountPaidPaise = Number(data.amount_paid || 0);
  const expectedPaise = Math.round(expectedAmountInr * 100);
  const currencyOk = String(data.currency || "INR").toUpperCase() === "INR";

  if (statusPaid && (!currencyOk || amountPaidPaise < expectedPaise)) {
    return {
      paid: false,
      amountTampered: true,
      status: "AMOUNT_MISMATCH",
      gatewayOrderId: data.id,
      amountInr: amountPaidPaise / 100,
      expectedAmountInr,
      message: `Security Alert: Razorpay received ₹${amountPaidPaise / 100}, expected ₹${expectedAmountInr}. Membership NOT activated.`,
    };
  }

  return {
    paid: statusPaid,
    status: statusPaid ? "PAID" : String(data.status || "PENDING").toUpperCase(),
    gatewayOrderId: data.id,
    amountInr: amountPaidPaise / 100,
    message: statusPaid ? "Razorpay payment verified successfully." : "Payment not completed on Razorpay yet.",
  };
}

async function createCashfreeOrder(env, { orderId, plan, finalAmountInr, uid, customerName, customerEmail, customerPhone, callbackUrl }) {
  if (!env.CASHFREE_CLIENT_ID || !env.CASHFREE_CLIENT_SECRET) {
    throw new Error("CASHFREE_CLIENT_ID and CASHFREE_CLIENT_SECRET are not set in Cloudflare Variables.");
  }
  const isSandbox = String(env.CASHFREE_ENV || "PRODUCTION").toUpperCase() === "SANDBOX";
  const baseUrl = isSandbox ? "https://sandbox.cashfree.com/pg" : "https://api.cashfree.com/pg";
  const cleanPhone = String(customerPhone || "").replace(/\D/g, "").slice(-10) || "9999999999";

  const res = await fetch(`${baseUrl}/links`, {
    method: "POST",
    headers: {
      "x-client-id": env.CASHFREE_CLIENT_ID,
      "x-client-secret": env.CASHFREE_CLIENT_SECRET,
      "x-api-version": "2023-08-01",
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      link_id: orderId,
      link_amount: Number(finalAmountInr),
      link_currency: "INR",
      link_purpose: `${plan.title} (${plan.durationDays} days)`,
      customer_details: {
        customer_name: customerName || "Maa See Care Member",
        customer_email: customerEmail || "member@maaseecare.app",
        customer_phone: cleanPhone,
      },
      link_meta: {
        return_url: `${callbackUrl}?gateway=CASHFREE&orderId=${encodeURIComponent(orderId)}&cf_id=${encodeURIComponent(orderId)}`,
        upi_intent: true,
      },
      link_notes: { uid, planId: plan.id, journeyScope: plan.journeyScope },
    }),
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data?.message || `Cashfree API failed (${res.status})`);
  }
  return {
    orderId,
    gatewayOrderId: data.link_id || orderId,
    checkoutUrl: data.link_url,
    upiIntentUri: "",
    status: "CREATED",
  };
}

async function verifyCashfreeOrder(env, { orderId, gatewayOrderId, expectedAmountInr }) {
  if (!env.CASHFREE_CLIENT_ID || !env.CASHFREE_CLIENT_SECRET) {
    throw new Error("Cashfree Cloudflare secrets missing.");
  }
  const ref = gatewayOrderId || orderId;
  const isSandbox = String(env.CASHFREE_ENV || "PRODUCTION").toUpperCase() === "SANDBOX";
  const baseUrl = isSandbox ? "https://sandbox.cashfree.com/pg" : "https://api.cashfree.com/pg";

  const res = await fetch(`${baseUrl}/links/${encodeURIComponent(ref)}`, {
    headers: {
      "x-client-id": env.CASHFREE_CLIENT_ID,
      "x-client-secret": env.CASHFREE_CLIENT_SECRET,
      "x-api-version": "2023-08-01",
    },
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data?.message || `Cashfree verify failed (${res.status})`);
  }
  const statusPaid = String(data.link_status || "").toUpperCase() === "PAID";
  const amountPaidInr = Number(data.link_amount_paid || 0);
  const currencyOk = String(data.link_currency || "INR").toUpperCase() === "INR";

  if (statusPaid && (!currencyOk || amountPaidInr + 0.01 < expectedAmountInr)) {
    return {
      paid: false,
      amountTampered: true,
      status: "AMOUNT_MISMATCH",
      gatewayOrderId: data.link_id || ref,
      amountInr: amountPaidInr,
      expectedAmountInr,
      message: `Security Alert: Cashfree paid amount ₹${amountPaidInr} is less than plan amount ₹${expectedAmountInr}. Membership NOT activated.`,
    };
  }

  return {
    paid: statusPaid,
    status: statusPaid ? "PAID" : String(data.link_status || "ACTIVE").toUpperCase(),
    gatewayOrderId: data.link_id || ref,
    amountInr: amountPaidInr,
    message: statusPaid ? "Cashfree payment verified successfully." : "Cashfree link payment is not marked PAID yet.",
  };
}

async function createMobikwikOrder(env, { origin, orderId, plan, finalAmountInr, customerEmail, customerPhone, callbackUrl }) {
  if (!env.MOBIKWIK_MERCHANT_ID || !env.MOBIKWIK_SECRET_KEY) {
    throw new Error("MOBIKWIK_MERCHANT_ID and MOBIKWIK_SECRET_KEY are not set in Cloudflare Variables.");
  }
  const isSandbox = String(env.MOBIKWIK_ENV || "PRODUCTION").toUpperCase() === "SANDBOX";
  const endpoint = isSandbox
    ? "https://zaakstaging.zaakpay.com/api/paymentTransact/V8"
    : "https://api.zaakpay.com/api/paymentTransact/V8";

  const params = {
    merchantIdentifier: env.MOBIKWIK_MERCHANT_ID,
    orderId,
    amount: String(Math.round(finalAmountInr * 100)),
    currency: "INR",
    buyerEmail: customerEmail || "member@maaseecare.app",
    buyerPhoneNumber: String(customerPhone || "").replace(/\D/g, "").slice(-10) || "9999999999",
    productDescription: plan.title,
    returnUrl: `${callbackUrl}?gateway=MOBIKWIK&orderId=${encodeURIComponent(orderId)}`,
    txnType: "1",
  };
  const checksumString = buildMobikwikChecksumString(params);
  const checksum = await hmacSha256Hex(env.MOBIKWIK_SECRET_KEY, checksumString);

  const bridgeParams = new URLSearchParams({ ...params, checksum, endpoint });
  return {
    orderId,
    gatewayOrderId: orderId,
    checkoutUrl: `${origin}/checkout/mobikwik?${bridgeParams.toString()}`,
    upiIntentUri: "",
    status: "CREATED",
  };
}

async function verifyMobikwikOrder(env, { orderId, expectedAmountInr }) {
  if (!env.MOBIKWIK_MERCHANT_ID || !env.MOBIKWIK_SECRET_KEY) {
    throw new Error("MobiKwik / Zaakpay Cloudflare secrets missing.");
  }
  const isSandbox = String(env.MOBIKWIK_ENV || "PRODUCTION").toUpperCase() === "SANDBOX";
  const statusEndpoint = isSandbox
    ? "https://zaakstaging.zaakpay.com/checkTxn?v=5"
    : "https://api.zaakpay.com/checkTxn?v=5";

  const payload = {
    merchantIdentifier: env.MOBIKWIK_MERCHANT_ID,
    orderDetail: { orderId },
    mode: "0",
  };
  const rawData = JSON.stringify(payload);
  const checksum = await hmacSha256Hex(env.MOBIKWIK_SECRET_KEY, rawData);

  const form = new URLSearchParams({ data: rawData, checksum });
  const res = await fetch(statusEndpoint, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: form.toString(),
  });
  const data = await res.json();
  const orderObj = data?.orders?.[0] || data || {};
  const txnStatus = String(orderObj.responseCode || "");
  const paid = txnStatus === "100";

  const rawAmtPaise = orderObj.amount ?? data?.amount;
  const expectedPaise = Math.round(expectedAmountInr * 100);
  if (paid && rawAmtPaise !== undefined && rawAmtPaise !== null && Number(rawAmtPaise) < expectedPaise) {
    return {
      paid: false,
      amountTampered: true,
      status: "AMOUNT_MISMATCH",
      gatewayOrderId: orderId,
      amountInr: Number(rawAmtPaise) / 100,
      expectedAmountInr,
      message: `Security Alert: MobiKwik paid ₹${Number(rawAmtPaise) / 100}, expected ₹${expectedAmountInr}. Membership NOT activated.`,
    };
  }

  return {
    paid,
    status: paid ? "PAID" : orderObj.responseDescription || "PENDING",
    gatewayOrderId: orderId,
    amountInr: rawAmtPaise ? Number(rawAmtPaise) / 100 : expectedAmountInr,
    message: paid
      ? "MobiKwik / Zaakpay transaction verified successfully."
      : `MobiKwik payment not completed (code: ${txnStatus || "PENDING"}).`,
  };
}

// ============================================================================
// EMAIL / PASSWORD AUTH, PBKDF2, 3-STRIKE ACCOUNT LOCK, EMAIL RESET LINK & CUSTOM JWT
// ============================================================================

async function hashPasswordPbkdf2(password, saltHex) {
  const enc = new TextEncoder();
  const keyMaterial = await crypto.subtle.importKey(
    "raw",
    enc.encode(password),
    { name: "PBKDF2" },
    false,
    ["deriveBits"]
  );
  const saltBytes = new Uint8Array(saltHex.match(/.{1,2}/g).map((b) => parseInt(b, 16)));
  const bits = await crypto.subtle.deriveBits(
    {
      name: "PBKDF2",
      salt: saltBytes,
      iterations: 100000,
      hash: "SHA-256",
    },
    keyMaterial,
    256
  );
  return toHex(bits);
}

function generateSaltHex() {
  const bytes = new Uint8Array(16);
  crypto.getRandomValues(bytes);
  return toHex(bytes);
}

function pemToArrayBuffer(pem) {
  const cleaned = String(pem)
    .replace(/\\n/g, "\n")
    .replace(/-----BEGIN PRIVATE KEY-----/g, "")
    .replace(/-----END PRIVATE KEY-----/g, "")
    .replace(/\s+/g, "");
  const bin = atob(cleaned);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return bytes.buffer;
}

function getFirebaseServiceAccountCreds(env) {
  if (env.FIREBASE_SERVICE_ACCOUNT_JSON) {
    try {
      const parsed = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT_JSON);
      if (parsed.client_email && parsed.private_key) {
        return {
          clientEmail: parsed.client_email,
          privateKey: parsed.private_key,
          privateKeyPem: parsed.private_key,
          projectId: parsed.project_id || env.FIREBASE_PROJECT_ID || "",
        };
      }
    } catch {
      // fall through
    }
  }
  if (env.FIREBASE_CLIENT_EMAIL && env.FIREBASE_PRIVATE_KEY) {
    return {
      clientEmail: env.FIREBASE_CLIENT_EMAIL,
      privateKey: env.FIREBASE_PRIVATE_KEY,
      privateKeyPem: env.FIREBASE_PRIVATE_KEY,
      projectId: env.FIREBASE_PROJECT_ID || "",
    };
  }
  return null;
}

async function mintFirebaseCustomToken(env, { uid, email }) {
  const sa = getFirebaseServiceAccountCreds(env);
  if (!sa) {
    throw new Error(
      "FIREBASE_SERVICE_ACCOUNT_JSON is not set in Cloudflare Secrets. Add it to enable Email/Password Firebase sign-in."
    );
  }
  const nowSec = Math.floor(Date.now() / 1000);
  const headerB64 = strToBase64Url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const payloadB64 = strToBase64Url(
    JSON.stringify({
      iss: sa.clientEmail,
      sub: sa.clientEmail,
      aud: "https://identitytoolkit.googleapis.com/google.identity.identitytoolkit.v1.IdentityToolkit",
      iat: nowSec,
      exp: nowSec + 3600,
      uid,
      claims: { email },
    })
  );
  const unsigned = `${headerB64}.${payloadB64}`;
  const cryptoKey = await crypto.subtle.importKey(
    "pkcs8",
    pemToArrayBuffer(sa.privateKey),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sigBytes = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    new TextEncoder().encode(unsigned)
  );
  return `${unsigned}.${toBase64Url(sigBytes)}`;
}

async function sendPasswordResetEmail(env, { toEmail, fullName, resetLink }) {
  const safeName = escapeHtml(fullName || "Maa See Care Member");
  const safeUrl = escapeHtml(resetLink);
  const htmlContent = `
    <div style="font-family:sans-serif;max-width:520px;margin:0 auto;padding:24px;border:1px solid #E5DDF5;border-radius:16px">
      <h2 style="color:#2E278E;margin-top:0">Maa See Care — Reset Your Password</h2>
      <p>Hello ${safeName},</p>
      <p>We received a password reset request for your Maa See Care account. Click the button below to generate a new password and unblock your login:</p>
      <p style="margin:24px 0">
        <a href="${safeUrl}" style="background:#5B46C6;color:#ffffff;padding:12px 22px;border-radius:10px;text-decoration:none;font-weight:bold;display:inline-block">
          Reset Password &amp; Unblock Account
        </a>
      </p>
      <p style="font-size:13px;color:#555">Or copy and open this link in your browser (expires in 15 minutes, single-use):<br/>
      <a href="${safeUrl}">${safeUrl}</a></p>
      <p style="font-size:12px;color:#777">If you did not request this reset, you can safely ignore this email.</p>
    </div>
  `;

  if (env.RESEND_API_KEY) {
    const res = await fetch("https://api.resend.com/emails", {
      method: "POST",
      headers: {
        Authorization: `Bearer ${env.RESEND_API_KEY.trim()}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        from: env.AUTH_EMAIL_FROM || "Maa See Care <onboarding@resend.dev>",
        to: [toEmail],
        subject: "Maa See Care: Reset Your Password Link",
        html: htmlContent,
      }),
    });
    if (!res.ok) {
      const errData = await res.json().catch(() => ({}));
      throw new Error(errData?.message || `Email delivery failed (${res.status})`);
    }
    return { provider: "RESEND" };
  }

  if (env.BREVO_API_KEY) {
    const res = await fetch("https://api.brevo.com/v3/smtp/email", {
      method: "POST",
      headers: {
        "api-key": env.BREVO_API_KEY.trim(),
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        sender: { name: "Maa See Care", email: String(env.AUTH_EMAIL_FROM || "noreply@maaseecare.app").replace(/.*<|>|$/g, "").trim() || "noreply@maaseecare.app" },
        to: [{ email: toEmail, name: fullName || "Member" }],
        subject: "Maa See Care: Reset Your Password Link",
        htmlContent,
      }),
    });
    if (!res.ok) {
      const errData = await res.json().catch(() => ({}));
      throw new Error(errData?.message || `Brevo email delivery failed (${res.status})`);
    }
    return { provider: "BREVO" };
  }

  throw new Error("RESEND_API_KEY (or BREVO_API_KEY) is not set in Cloudflare Secrets to send reset emails.");
}

// ============================================================================
// MAIN HTTP ROUTER
// ============================================================================

function buildAdminHelpers() {
  return {
    PLANS_INR,
    jsonResponse,
    getAuthStore,
    getPaymentsStore,
    allocateNextAccountId,
    getEnabledGateways,
    getGatewaySecretStatus,
    resolvePlan,
    parseVoucherCatalog,
    parseAndValidateBearerToken: parseAndValidateBearerTokenAsync,
    signPayloadToken,
    verifyPayloadToken,
    hashPasswordPbkdf2,
    generateSaltHex,
    timingSafeEqual,
    getFirebaseServiceAccountCreds,
    strToBase64Url,
    pemToArrayBuffer,
    toBase64Url,
    verifyTurnstileToken,
    getClientIp,
    getKvOnlyStore,
  };
}

export async function handleRequest(request, env) {
  try {
    const response = await handleRouteRequest(request, env);
    const cspNonce = response.headers.get("X-MSC-CSP-Nonce") || "";
    const secured = applySecurityHeaders(response, { cspNonce });
    secured.headers.delete("X-MSC-CSP-Nonce");
    return secured;
  } catch (err) {
    try {
      console.error("Unhandled worker error:", err && (err.stack || err.message || String(err)));
    } catch {
      // ignore
    }
    return new Response(JSON.stringify({ ok: false, error: "Worker exception", detail: String(err && (err.message || err)) }, null, 2), {
      status: 500,
      headers: { "Content-Type": "application/json; charset=utf-8", "Access-Control-Allow-Origin": "*" },
    });
  }
}

async function handleRouteRequest(request, env) {
  const url = new URL(request.url);
  if (request.method === "OPTIONS" && !url.pathname.startsWith("/api/admin/")) {
    return jsonResponse({ ok: true });
  }

  const adminHelpers = buildAdminHelpers();

  const inspection = await inspectIncomingRequest(request, url, env, adminHelpers);
  if (!inspection.allowed && inspection.response) {
    return inspection.response;
  }

  if (
    url.pathname.startsWith("/api/storage/") ||
    url.pathname === "/api/admin/apk/upload" ||
    url.pathname === "/download/maaseecare.apk"
  ) {
    const handled = await handleStorageRoutes(request, url, env, {
      ...adminHelpers,
      getEffectiveApkConfig,
      verifyAdminSession: authenticateAdminRequest,
    });
    if (handled) return handled;
  }

  if (url.pathname.startsWith("/api/client/")) {
    const handled = await handleClientProfileRoutes(request, url, env, adminHelpers);
    if (handled) return handled;
  }

  if (url.pathname.startsWith("/api/admin/error-intelligence/") || url.pathname === "/api/app/diagnostics/events" || url.pathname === "/api/app/diagnostics/consent") {
    const handled = await handleErrorIntelligenceRoutes(request, url, env, {
      ...adminHelpers,
      authenticateAdminRequest,
      validateClientToken: adminHelpers.parseAndValidateBearerToken,
    });
    if (handled) {
      const headers = new Headers(handled.headers);
      for (const [key, value] of Object.entries(adminCorsHeaders(request, env))) headers.set(key, value);
      return new Response(handled.body, { status: handled.status, statusText: handled.statusText, headers });
    }
  }

  if (url.pathname.startsWith("/api/admin/") || url.pathname.startsWith("/api/app/")) {
    const handled = await handleAdminAndAppRoutes(request, url, env, adminHelpers);
    if (handled) return handled;
  }

  if (url.pathname.startsWith("/api/reviews/")) {
    const handled = await handlePublicAndClientReviewRoutes(request, url, env, adminHelpers);
    if (handled) return handled;
  }

  if (url.pathname.startsWith("/api/family/")) {
    const handled = await handleFamilyRoutes(request, url, env, adminHelpers);
    if (handled) return handled;
  }

  const apkConfigOverride = await getEffectiveApkConfig(env, adminHelpers);
  const enabledGateways =
    apkConfigOverride?.paymentConfig?.enabledGateways?.length > 0
      ? apkConfigOverride.paymentConfig.enabledGateways
      : getEnabledGateways(env);
  const secretStatus = getGatewaySecretStatus(env);

  // 1. Health & Capability Check (never leaks secrets)
  if (request.method === "GET" && url.pathname === "/health") {
    const planCatalog = await getEffectivePlanCatalog(env, adminHelpers);
    return jsonResponse({
      ok: true,
      service: "Maa See Care Secure Payment, Voucher, D1/R2 & Auth Worker",
      enabledGateways,
      configured: secretStatus,
      storage: {
        mode: getStorageMode(env),
        d1Bound: Boolean(env.DB),
        r2Bound: Boolean(env.R2_BUCKET),
        kvBound: Boolean(env.AUTH_KV || env.PAYMENTS_KV),
      },
      authConfigured: {
        customTokenReady: Boolean(getFirebaseServiceAccountCreds(env)),
        resetEmailReady: Boolean(env.RESEND_API_KEY || env.BREVO_API_KEY),
        d1Bound: Boolean(env.DB),
        r2Bound: Boolean(env.R2_BUCKET),
        kvBound: Boolean(env.AUTH_KV || env.PAYMENTS_KV),
      },
      environment: {
        cashfree: env.CASHFREE_ENV || "PRODUCTION",
        mobikwik: env.MOBIKWIK_ENV || "PRODUCTION",
        strictAmountProtection: true,
        singleUseVouchers: true,
        maxFailedLoginAttempts: 3,
      },
      plans: Object.values(planCatalog).filter((p) => p.active !== false),
    });
  }

  // 2. Callback page after user finishes hosted checkout in browser
  if (request.method === "GET" && url.pathname === "/payment/callback") {
    const gateway = escapeHtml(url.searchParams.get("gateway") || "Payment");
    const orderId = escapeHtml(url.searchParams.get("orderId") || "");
    return htmlResponse(`<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"/>
      <title>Maa See Care Payment</title>
      <style>body{font-family:sans-serif;background:#F7F5FF;color:#231942;padding:32px;text-align:center}
      .card{max-width:420px;margin:40px auto;background:#fff;border-radius:18px;padding:24px;box-shadow:0 8px 24px rgba(46,39,142,.12)}
      h2{color:#2E278E}</style></head>
      <body><div class="card"><h2>Maa See Care</h2>
      <p><b>${gateway}</b> checkout finished for Order <code>${orderId}</code>.</p>
      <p>Please return to the <b>Maa See Care</b> app and tap <b>Verify &amp; Activate Membership</b>.</p>
      </div></body></html>`);
  }

  // 3. MobiKwik / Zaakpay signed HTML form auto-submit bridge
  if (request.method === "GET" && url.pathname === "/checkout/mobikwik") {
    const endpoint = url.searchParams.get("endpoint") || "https://api.zaakpay.com/api/paymentTransact/V8";
    const allowedHost = endpoint.startsWith("https://api.zaakpay.com/") || endpoint.startsWith("https://zaakstaging.zaakpay.com/");
    if (!allowedHost) {
      return jsonResponse({ error: "Invalid MobiKwik endpoint." }, 400);
    }
    const hiddenInputs = [];
    for (const [k, v] of url.searchParams.entries()) {
      if (k !== "endpoint") {
        hiddenInputs.push(`<input type="hidden" name="${escapeHtml(k)}" value="${escapeHtml(v)}" />`);
      }
    }
    const nonce = generateCspNonce();
    return htmlResponse(
      `<!doctype html><html><body>
      <p style="font-family:sans-serif;text-align:center;margin-top:40px">Connecting securely to MobiKwik / Zaakpay...</p>
      <form id="mobikwikBridgeForm" method="post" action="${escapeHtml(endpoint)}">${hiddenInputs.join("\n")}</form>
      <script nonce="${nonce}">document.getElementById('mobikwikBridgeForm')?.submit();</script>
      </body></html>`,
      200,
      nonce
    );
  }

  // 4A-0. Google Sign-In mapped to the same canonical UID used by email/password accounts.
  // The Google ID token is verified by Google before a Firebase custom token is minted.
  if (request.method === "POST" && url.pathname === "/api/auth/google") {
    const body = await request.json().catch(() => ({}));
    const idToken = String(body.idToken || "").trim();
    if (!idToken) {
      return jsonResponse({ ok: false, errorCode: "MISSING_GOOGLE_TOKEN", message: "Google credential is missing." }, 400);
    }

    try {
      const tokenInfoResponse = await fetch(
        `https://oauth2.googleapis.com/tokeninfo?id_token=${encodeURIComponent(idToken)}`
      );
      if (!tokenInfoResponse.ok) {
        return jsonResponse({ ok: false, errorCode: "INVALID_GOOGLE_TOKEN", message: "Google could not verify this sign-in. Please try again." }, 401);
      }
      const claims = await tokenInfoResponse.json();
      const email = String(claims.email || "").trim().toLowerCase();
      const issuer = String(claims.iss || "");
      const expectedAudience = String(env.GOOGLE_WEB_CLIENT_ID || env.GOOGLE_OAUTH_CLIENT_ID || env.GOOGLE_CLIENT_ID || "").trim();
      const expiresAt = Number(claims.exp || 0);
      const verified = claims.email_verified === true || String(claims.email_verified).toLowerCase() === "true";

      // Structured diagnostic logging for OAuth failures (backend console).
      const oauthDiag = (code, extra = {}) => {
        try {
          console.warn(JSON.stringify({
            module: "AUTH",
            provider: "google",
            errorCode: code,
            origin: String(request.headers.get("Origin") || request.headers.get("Referer") || "").trim(),
            userAgent: String(request.headers.get("User-Agent") || "").trim().slice(0, 200),
            isWebView: /WebView|wv\)/i.test(String(request.headers.get("User-Agent") || "")),
            hasClientDigest: Boolean(request.headers.get("X-MSC-Client-Digest")),
            aud: String(claims.aud || ""),
            iss: issuer,
            emailVerified: verified,
            ...extra,
          }));
        } catch { /* never block auth on logging */ }
      };

      // Separate actual user-dismissal (handled client-side) from config errors.
      if (!email) {
        oauthDiag("INVALID_GOOGLE_IDENTITY", { reason: "missing_email" });
        return jsonResponse({ ok: false, errorCode: "INVALID_GOOGLE_IDENTITY", message: "Google account verification failed. Please select your verified Gmail account." }, 401);
      }
      if (!verified) {
        oauthDiag("EMAIL_NOT_VERIFIED", { reason: "email_not_verified" });
        return jsonResponse({ ok: false, errorCode: "EMAIL_NOT_VERIFIED", message: "This Gmail account is not verified yet. Please verify your Gmail and try again, or continue with Email & Password." }, 401);
      }
      // Accept the configured client ID, or any OAuth client that belongs to the same
      // Google Cloud/Firebase project (shared numeric prefix). Installed APKs may embed
      // a different web/Android client ID from the same project, and that must not block
      // Google Sign-In.
      const actualAudience = String(claims.aud || "");
      const expectedProjectPrefix = expectedAudience.includes("-") ? expectedAudience.split("-")[0] : "";
      const sameProjectAudience = Boolean(
        expectedProjectPrefix &&
        actualAudience.startsWith(`${expectedProjectPrefix}-`) &&
        actualAudience.endsWith(".apps.googleusercontent.com")
      );
      const audienceOk = !expectedAudience || actualAudience === expectedAudience || sameProjectAudience;
      if (!audienceOk) {
        oauthDiag("AUDIENCE_MISMATCH", { expectedAudience, actualAudience });
        return jsonResponse({ ok: false, errorCode: "AUDIENCE_MISMATCH", message: "Google client ID mismatch. Please contact support or continue with Email & Password." }, 401);
      }
      if (!["accounts.google.com", "https://accounts.google.com"].includes(issuer)) {
        oauthDiag("INVALID_ISSUER", { issuer });
        return jsonResponse({ ok: false, errorCode: "INVALID_GOOGLE_IDENTITY", message: "Google account verification failed. Please select your verified Gmail account." }, 401);
      }
      if (expiresAt <= Math.floor(Date.now() / 1000)) {
        oauthDiag("TOKEN_EXPIRED", { expiresAt });
        return jsonResponse({ ok: false, errorCode: "INVALID_GOOGLE_TOKEN", message: "Google sign-in expired. Please try again." }, 401);
      }

      // Email/password registration already uses this deterministic UID. Reusing it
      // makes both sign-in methods open the same Firestore profile and MSC Account ID.
      const uid = `msc_${(await sha256Hex(email)).slice(0, 24)}`;
      const store = getAuthStore(env);
      const existingRaw = await store.get(`auth_user:${email}`);
      let userRecord;
      if (existingRaw) {
        let parsedRecord = null;
        try { parsedRecord = JSON.parse(existingRaw); } catch { parsedRecord = null; }
        if (!parsedRecord || typeof parsedRecord !== "object") {
          return jsonResponse({ ok: false, errorCode: "ACCOUNT_DATA_CORRUPT", message: "This account record is damaged. Please contact support." }, 500);
        }
        userRecord = parsedRecord;
        if (userRecord.uid !== uid) {
          return jsonResponse({ ok: false, errorCode: "ACCOUNT_IDENTITY_CONFLICT", message: "This email is linked to a different account. Please contact support before signing in." }, 409);
        }
        if (!userRecord.accountId) {
          userRecord.accountId = await allocateNextAccountId(env);
          await store.put(`user_account_id:${uid}`, userRecord.accountId);
        }
        userRecord.lastLoginAt = new Date().toISOString();
        await store.put(`auth_user:${email}`, JSON.stringify(userRecord));
      } else {
        const accountId = await allocateNextAccountId(env);
        userRecord = {
          uid,
          accountId,
          email,
          fullName: String(claims.name || "").trim().slice(0, 100),
          spouseName: "",
          mobileNumber: "",
          dateOfBirth: "",
          referralCode: "",
          salt: "",
          passwordHash: "",
          failedAttempts: 0,
          blocked: false,
          blockedAt: null,
          oauthProvider: "google",
          createdAt: new Date().toISOString(),
          lastLoginAt: new Date().toISOString(),
        };
        await store.put(`user_account_id:${uid}`, accountId);
        await store.put(`auth_user:${email}`, JSON.stringify(userRecord));
        await getOrCreateUserWallet(env, adminHelpers, {
          uid,
          email,
          fullName: userRecord.fullName,
          accountId,
          role: "MOTHER",
        });
        await recordClientDirectoryEntry(env, adminHelpers, {
          uid,
          accountId,
          email,
          fullName: userRecord.fullName,
          createdAt: userRecord.createdAt,
          lastSeenAt: userRecord.lastLoginAt,
        });
      }

      const customToken = await mintFirebaseCustomToken(env, { uid, email });
      return jsonResponse({
        ok: true,
        uid,
        accountId: userRecord.accountId || "",
        email,
        fullName: userRecord.fullName || String(claims.name || ""),
        customToken,
      });
    } catch (err) {
      return jsonResponse({ ok: false, errorCode: "GOOGLE_AUTH_SERVER_ERROR", message: err.message || "Google sign-in could not be completed." }, 500);
    }
  }

  // 4A. Email/Password Registration
  if (request.method === "POST" && url.pathname === "/api/auth/register") {
    const body = await request.json().catch(() => ({}));
    const fullName = String(body.fullName || "").trim();
    const spouseName = String(body.spouseName || "").trim();
    const email = String(body.email || "").trim().toLowerCase();
    const mobileNumber = String(body.mobileNumber || "").trim();
    const dateOfBirth = String(body.dateOfBirth || "").trim();
    const password = String(body.password || "");
    const referralCode = String(body.referralCode || "").trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "");

    if (!fullName || fullName.length < 2) {
      return jsonResponse({ ok: false, message: "Please enter your full name." }, 400);
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      return jsonResponse({ ok: false, message: "Please enter a valid email address." }, 400);
    }
    if (dateOfBirth) {
      const age = calculateAgeYearsFromIso(dateOfBirth);
      if (age === null) {
        return jsonResponse({
          ok: false,
          errorCode: "INVALID_DOB",
          message: "Please provide a valid Date of Birth (YYYY-MM-DD).",
        }, 400);
      }
      if (age < 18) {
        return jsonResponse({
          ok: false,
          errorCode: "UNDER_18_NOT_ACCEPTED",
          message: "This application does not accept users under 18 years of age. Please try again after turning 18.",
        }, 400);
      }
    }
    if (password.length < 8) {
      return jsonResponse({ ok: false, message: "Password must be at least 8 characters long." }, 400);
    }

    const store = getAuthStore(env);
    const existingRaw = await store.get(`auth_user:${email}`);
    if (existingRaw) {
      return jsonResponse({ ok: false, message: "An account with this email already exists. Please sign in." }, 409);
    }

    const salt = generateSaltHex();
    const passwordHash = await hashPasswordPbkdf2(password, salt);
    const uid = `msc_${(await sha256Hex(email)).slice(0, 24)}`;

    try {
      const customToken = await mintFirebaseCustomToken(env, { uid, email });
      const accountId = await allocateNextAccountId(env);
      await store.put(`user_account_id:${uid}`, accountId);

      // Register client's permanent Account ID as their invite / referral code immediately
      await getOrCreateUserWallet(env, adminHelpers, {
        uid,
        email,
        fullName,
        accountId,
        role: "MOTHER",
      });

      let referredByCode = "";
      let referredByName = "";
      let referredByUid = "";
      if (referralCode) {
        const clientSignupRef = await recordClientReferralSignup(env, adminHelpers, {
          referralCode,
          refereeUid: uid,
          refereeEmail: email,
          refereeName: fullName,
        });
        if (clientSignupRef.attributed) {
          referredByCode = clientSignupRef.code;
          referredByName = clientSignupRef.ownerName;
          referredByUid = clientSignupRef.ownerUid;
        } else {
          const docRef = await attributeReferralSignup(env, adminHelpers, {
            referralCode,
            uid,
            email,
            fullName,
          });
          if (docRef) {
            referredByCode = referralCode;
          }
        }
      }

      const userRecord = {
        uid,
        accountId,
        email,
        fullName,
        spouseName,
        mobileNumber,
        dateOfBirth,
        referralCode: referredByCode || referralCode,
        referredByCode,
        referredByName,
        referredByUid,
        salt,
        passwordHash,
        failedAttempts: 0,
        blocked: false,
        blockedAt: null,
        createdAt: new Date().toISOString(),
      };
      await store.put(`auth_user:${email}`, JSON.stringify(userRecord));
      await recordClientDirectoryEntry(env, adminHelpers, {
        uid,
        accountId,
        email,
        fullName,
        spouseName,
        mobileNumber,
        dateOfBirth,
        referralCode: referredByCode || referralCode,
        referredByCode,
        referredByName,
        referredByUid,
        createdAt: userRecord.createdAt,
      });
      return jsonResponse({
        ok: true,
        uid,
        accountId,
        email,
        fullName,
        referralCode: referredByCode || referralCode,
        referredByName,
        customToken,
      });
    } catch (err) {
      return jsonResponse({ ok: false, message: err.message || "Registration failed" }, 500);
    }
  }

  // 4A-1a. Pre-check whether an email or mobile number is already registered.
  // Kept for older installed APKs that call this endpoint before registration.
  if (request.method === "POST" && url.pathname === "/api/auth/precheck") {
    const body = await request.json().catch(() => ({}));
    const email = String(body.email || "").trim().toLowerCase();
    const mobileDigits = String(body.mobileNumber || "").replace(/\D/g, "");
    const store = getAuthStore(env);
    let emailExists = false;
    let mobileExists = false;
    if (email && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      try {
        const raw = await store.get(`auth_user:${email}`);
        if (raw) emailExists = true;
      } catch (e) {
        console.warn("precheck email get failed:", e && e.message);
      }
    }
    if (!emailExists && mobileDigits.length >= 10) {
      try {
        if (typeof store.list === "function") {
          const listed = await store.list({ prefix: "auth_user:", limit: 1000 });
          const keys = Array.isArray(listed?.keys) ? listed.keys.map((k) => k.name) : [];
          for (const key of keys) {
            let raw = null;
            try { raw = await store.get(key); } catch { raw = null; }
            if (!raw) continue;
            try {
              const parsed = JSON.parse(raw);
              if (String(parsed?.mobileNumber || "").replace(/\D/g, "") === mobileDigits) {
                mobileExists = true;
                break;
              }
            } catch {
              // ignore malformed record
            }
          }
        }
      } catch (e) {
        console.warn("precheck mobile scan failed:", e && e.message);
      }
    }
    const existing = emailExists || mobileExists;
    return jsonResponse({
      ok: true,
      existing,
      emailExists,
      mobileExists,
      message: existing
        ? (emailExists
            ? "This email is already registered to an existing client. Please sign in."
            : "This mobile number is already registered to an existing client. Please sign in.")
        : "",
    }, 200);
  }

  // 4A-1b. Public Privacy-Safe Invite Code Lookup (shows referrer display name only during Sign-Up)
  if (request.method === "GET" && url.pathname === "/api/auth/lookup-invite-code") {
    const code = url.searchParams.get("code") || "";
    const result = await lookupPublicInviteCode(env, adminHelpers, code);
    return jsonResponse(result, 200);
  }

  // 4A-2. Allocate Unique Sequential Account ID for Google / Social Sign-Ups
  if (request.method === "POST" && url.pathname === "/api/auth/allocate-account-id") {
    const authCheck = await parseAndValidateBearerTokenAsync(request.headers.get("Authorization"), env);
    if (!authCheck.valid) {
      return jsonResponse({ ok: false, error: authCheck.error }, 401);
    }
    const store = getAuthStore(env);
    const existingAccountId = await store.get(`user_account_id:${authCheck.uid}`);
    if (existingAccountId) {
      await getOrCreateUserWallet(env, adminHelpers, {
        uid: authCheck.uid,
        email: authCheck.email,
        accountId: existingAccountId,
      });
      await recordClientDirectoryEntry(env, adminHelpers, {
        uid: authCheck.uid,
        email: authCheck.email,
        accountId: existingAccountId,
      });
      return jsonResponse({ ok: true, uid: authCheck.uid, accountId: existingAccountId });
    }
    const accountId = await allocateNextAccountId(env);
    await store.put(`user_account_id:${authCheck.uid}`, accountId);
    await getOrCreateUserWallet(env, adminHelpers, {
      uid: authCheck.uid,
      email: authCheck.email,
      accountId,
    });
    await recordClientDirectoryEntry(env, adminHelpers, {
      uid: authCheck.uid,
      email: authCheck.email,
      accountId,
      createdAt: new Date().toISOString(),
    });
    return jsonResponse({ ok: true, uid: authCheck.uid, accountId });
  }

  // 4B. Email/Password Login with Wrong Credential Notice, 3-Attempt Counter & Account Block
  if (request.method === "POST" && url.pathname === "/api/auth/login") {
    const body = await request.json().catch(() => ({}));
    const email = String(body.email || "").trim().toLowerCase();
    const password = String(body.password || "");

    if (!email || !password) {
      return jsonResponse({
        ok: false,
        errorCode: "MISSING_FIELDS",
        message: "Please enter both email username and password.",
      }, 400);
    }

    const store = getAuthStore(env);
    const rawUser = await store.get(`auth_user:${email}`);
    if (!rawUser) {
      const attemptKey = `unreg_attempts:${email}`;
      const prevCount = Number((await store.get(attemptKey)) || 0) + 1;
      await store.put(attemptKey, String(prevCount), { expirationTtl: 1800 });
      const capped = Math.min(prevCount, 3);
      return jsonResponse({
        ok: false,
        errorCode: prevCount >= 3 ? "ACCOUNT_BLOCKED" : "WRONG_CREDENTIALS",
        blocked: prevCount >= 3,
        failedAttempts: capped,
        maxAttempts: 3,
        remainingAttempts: Math.max(0, 3 - capped),
        message:
          prevCount >= 3
            ? "Wrong username or password (Attempt 3 of 3). Access is blocked after 3 failed attempts. Check your email or reset password."
            : `Wrong username or password. Failed attempt ${capped} of 3 (${3 - capped} attempt left).`,
      }, prevCount >= 3 ? 423 : 401);
    }

    const user = JSON.parse(rawUser);
    // Google-only accounts have no password. Don't count failed attempts or block them;
    // guide the user to sign in with Google instead.
    if (!user.passwordHash && !user.salt) {
      return jsonResponse({
        ok: false,
        errorCode: "GOOGLE_SIGN_IN_REQUIRED",
        blocked: false,
        failedAttempts: 0,
        maxAttempts: 3,
        remainingAttempts: 3,
        message: "This account was created with Google. Please use 'Sign in with Google' to continue.",
      }, 401);
    }
    if (user.blocked || Number(user.failedAttempts || 0) >= 3) {
      return jsonResponse({
        ok: false,
        errorCode: "ACCOUNT_BLOCKED",
        blocked: true,
        failedAttempts: 3,
        maxAttempts: 3,
        remainingAttempts: 0,
        message: "Your account is blocked after 3 wrong password attempts. Tap Forgot Password to send a reset link to your email ID and generate a new password.",
      }, 423);
    }

    const candidateHash = await hashPasswordPbkdf2(password, user.salt);
    if (!timingSafeEqual(candidateHash, user.passwordHash)) {
      const nextAttempts = Number(user.failedAttempts || 0) + 1;
      const nowBlocked = nextAttempts >= 3;
      user.failedAttempts = nextAttempts;
      user.blocked = nowBlocked;
      user.blockedAt = nowBlocked ? new Date().toISOString() : null;
      await store.put(`auth_user:${email}`, JSON.stringify(user));

      if (nowBlocked) {
        return jsonResponse({
          ok: false,
          errorCode: "ACCOUNT_BLOCKED",
          blocked: true,
          failedAttempts: nextAttempts,
          maxAttempts: 3,
          remainingAttempts: 0,
          message: "Wrong username or password (Attempt 3 of 3). Your account has been blocked! Tap Forgot Password to receive a reset link on your email ID.",
        }, 423);
      }

      return jsonResponse({
        ok: false,
        errorCode: "WRONG_CREDENTIALS",
        blocked: false,
        failedAttempts: nextAttempts,
        maxAttempts: 3,
        remainingAttempts: 3 - nextAttempts,
        message: `Wrong username or password. Failed attempt ${nextAttempts} of 3 (${3 - nextAttempts} attempt${3 - nextAttempts === 1 ? "" : "s"} left before account block).`,
      }, 401);
    }

    // Successful password verification -> reset strike counter and mint Firebase Custom Token
    user.failedAttempts = 0;
    user.blocked = false;
    user.blockedAt = null;
    user.lastLoginAt = new Date().toISOString();
    await store.put(`auth_user:${email}`, JSON.stringify(user));
    await recordClientDirectoryEntry(env, adminHelpers, {
      uid: user.uid,
      accountId: user.accountId || "",
      email: user.email,
      fullName: user.fullName || "",
      lastSeenAt: user.lastLoginAt,
    });

    try {
      const customToken = await mintFirebaseCustomToken(env, { uid: user.uid, email: user.email });
      return jsonResponse({
        ok: true,
        uid: user.uid,
        accountId: user.accountId || "",
        email: user.email,
        fullName: user.fullName || "",
        customToken,
      });
    } catch (err) {
      return jsonResponse({ ok: false, message: err.message || "Sign-in token error" }, 500);
    }
  }

  // 4C. Forgot Password -> Sends Real Single-Use Reset Link to Email ID
  if (request.method === "POST" && url.pathname === "/api/auth/forgot-password") {
    const body = await request.json().catch(() => ({}));
    const email = String(body.email || "").trim().toLowerCase();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      return jsonResponse({ ok: false, message: "Please enter a valid registered email ID." }, 400);
    }

    const store = getAuthStore(env);
    const rawUser = await store.get(`auth_user:${email}`);
    if (!rawUser) {
      return jsonResponse({ ok: false, message: "No account found with this email ID." }, 404);
    }
    const user = JSON.parse(rawUser);

    const rawToken = `${crypto.randomUUID().replace(/-/g, "")}${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const tokenHash = await sha256Hex(rawToken);
    const expiresAtMs = Date.now() + 15 * 60 * 1000; // 15 min expiry
    await store.put(
      `pwdreset:${tokenHash}`,
      JSON.stringify({ email, expiresAtMs, used: false }),
      { expirationTtl: 900 }
    );

    const resetLink = `${url.origin}/auth/reset-password?token=${encodeURIComponent(rawToken)}`;
    try {
      const delivery = await sendPasswordResetEmail(env, {
        toEmail: email,
        fullName: user.fullName,
        resetLink,
      });
      return jsonResponse({
        ok: true,
        email,
        provider: delivery.provider,
        message: `Password reset link sent to ${email}. Open the email link to create a new password and unblock your account.`,
      });
    } catch (err) {
      return jsonResponse({ ok: false, message: err.message || "Could not send password reset email." }, 502);
    }
  }

  // 4D. Hosted Reset Password HTML Page (linked from the user's email)
  if (request.method === "GET" && url.pathname === "/auth/reset-password") {
    const token = String(url.searchParams.get("token") || "").trim();
    if (!token) {
      return htmlResponse("<h3>Invalid or missing password reset token.</h3>", 400);
    }
    const tokenHash = await sha256Hex(token);
    const store = getAuthStore(env);
    const rawReset = await store.get(`pwdreset:${tokenHash}`);
    const resetData = rawReset ? JSON.parse(rawReset) : null;
    if (!resetData || resetData.used || resetData.expiresAtMs < Date.now()) {
      return htmlResponse(
        "<!doctype html><html><body style='font-family:sans-serif;text-align:center;padding:40px'><h2>Reset Link Expired or Already Used</h2><p>Please request a fresh password reset link inside the Maa See Care app.</p></body></html>",
        410
      );
    }

    const nonce = generateCspNonce();
    return htmlResponse(
      `<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"/>
      <title>Reset Password - Maa See Care</title>
      <style>body{font-family:sans-serif;background:#F7F5FF;color:#231942;padding:24px}
      .card{max-width:420px;margin:32px auto;background:#fff;border-radius:18px;padding:24px;box-shadow:0 8px 24px rgba(46,39,142,.12)}
      input{width:100%;box-sizing:border-box;padding:12px;margin:8px 0 14px;border:1px solid #D9CEF3;border-radius:10px;font-size:15px}
      button{width:100%;padding:13px;background:#5B46C6;color:#fff;border:none;border-radius:12px;font-size:16px;font-weight:bold;cursor:pointer}
      .msg{margin-top:14px;font-size:14px;font-weight:600}</style></head>
      <body><div class="card">
        <h2 style="color:#2E278E;margin-top:0">Maa See Care</h2>
        <p>Create a new password for <b>${escapeHtml(resetData.email)}</b>. This will also unblock your account.</p>
        <form id="resetForm">
          <input type="hidden" id="token" value="${escapeHtml(token)}" />
          <label>New Password (min 8 characters)</label>
          <input type="password" id="pw" minlength="8" required />
          <label>Confirm New Password</label>
          <input type="password" id="pw2" minlength="8" required />
          <button type="submit">Save New Password &amp; Unblock</button>
        </form>
        <div class="msg" id="msg"></div>
      </div>
      <script nonce="${nonce}">
        document.getElementById('resetForm').addEventListener('submit', async (e) => {
          e.preventDefault();
          const pw = document.getElementById('pw').value;
          const pw2 = document.getElementById('pw2').value;
          const msg = document.getElementById('msg');
          if (pw !== pw2) { msg.style.color = '#C62828'; msg.textContent = 'Passwords do not match.'; return; }
          const res = await fetch('/api/auth/reset-password', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ token: document.getElementById('token').value, newPassword: pw })
          });
          const data = await res.json();
          msg.style.color = data.ok ? '#1B5E20' : '#C62828';
          msg.textContent = data.message || (data.ok ? 'Password updated!' : 'Failed');
          if (data.ok) document.getElementById('resetForm').reset();
        });
      </script></body></html>`,
      200,
      nonce
    );
  }

  // 4E. Complete Password Reset & Unblock Account
  if (request.method === "POST" && url.pathname === "/api/auth/reset-password") {
    const body = await request.json().catch(() => ({}));
    const token = String(body.token || "").trim();
    const newPassword = String(body.newPassword || "");

    if (!token || newPassword.length < 8) {
      return jsonResponse({ ok: false, message: "Valid reset token and password (min 8 characters) are required." }, 400);
    }

    const store = getAuthStore(env);
    const tokenHash = await sha256Hex(token);
    const rawReset = await store.get(`pwdreset:${tokenHash}`);
    if (!rawReset) {
      return jsonResponse({ ok: false, message: "Password reset link is invalid or expired." }, 410);
    }
    const resetData = JSON.parse(rawReset);
    if (resetData.used || resetData.expiresAtMs < Date.now()) {
      return jsonResponse({ ok: false, message: "This password reset link has expired or already been used." }, 410);
    }

    const rawUser = await store.get(`auth_user:${resetData.email}`);
    if (!rawUser) {
      return jsonResponse({ ok: false, message: "User account no longer exists." }, 404);
    }
    const user = JSON.parse(rawUser);

    const newSalt = generateSaltHex();
    user.salt = newSalt;
    user.passwordHash = await hashPasswordPbkdf2(newPassword, newSalt);
    user.failedAttempts = 0;
    user.blocked = false;
    user.blockedAt = null;
    user.passwordUpdatedAt = new Date().toISOString();

    resetData.used = true;
    await store.put(`pwdreset:${tokenHash}`, JSON.stringify(resetData), { expirationTtl: 60 });
    await store.put(`auth_user:${resetData.email}`, JSON.stringify(user));

    return jsonResponse({
      ok: true,
      email: user.email,
      message: "New password generated & account unblocked! You can now sign in inside the Maa See Care app.",
    });
  }

  // 5A. Validate Single-Use Voucher / Coupon Code
  if (request.method === "POST" && url.pathname === "/api/payments/validate-voucher") {
    const authCheck = await parseAndValidateBearerTokenAsync(request.headers.get("Authorization"), env);
    if (!authCheck.valid) return jsonResponse({ error: authCheck.error }, 401);

    const body = await request.json().catch(() => ({}));
    const plan = await resolveEffectivePlan(env, adminHelpers, body.planId);
    if (!plan) return jsonResponse({ error: "Invalid or paused membership plan ID." }, 400);

    const evaluation = await evaluateVoucherForPlan(env, {
      uid: authCheck.uid,
      email: authCheck.email,
      voucherCode: body.voucherCode,
      plan,
    });
    const status = evaluation.valid ? 200 : evaluation.alreadyRedeemed ? 409 : 400;
    return jsonResponse(evaluation, status);
  }

  // 5A-2. Validate Doctor / Partner Clinic Referral Code
  if (request.method === "POST" && url.pathname === "/api/payments/validate-referral") {
    const authCheck = await parseAndValidateBearerTokenAsync(request.headers.get("Authorization"), env);
    if (!authCheck.valid) return jsonResponse({ error: authCheck.error }, 401);

    const body = await request.json().catch(() => ({}));
    const plan = await resolveEffectivePlan(env, adminHelpers, body.planId);
    if (!plan) return jsonResponse({ error: "Invalid or paused membership plan ID." }, 400);

    const cleanRef = String(body.referralCode || "").trim().toUpperCase();
    const clientRefCheck = await validateClientReferralCode(env, adminHelpers, cleanRef, authCheck.uid);
    if (clientRefCheck.valid) {
      const welcome = computeFriendWelcomeDiscount({
        config: clientRefCheck.config,
        plan,
        amountAfterDiscount: plan.amountInr,
      });
      return jsonResponse({
        ok: true,
        valid: true,
        isClientReferral: true,
        code: clientRefCheck.code,
        doctorName: clientRefCheck.ownerName,
        clinicName: `Friend Welcome Bonus (${clientRefCheck.ownerRole})`,
        discountPercent: plan.amountInr > 0 ? Math.round((welcome.discountInr / plan.amountInr) * 100) : 0,
        discountInr: welcome.discountInr,
        finalAmountInr: welcome.finalAmountInr,
        message: welcome.discountInr > 0
          ? `Friend code applied! You get ₹${welcome.discountInr} Welcome Discount (Payable: ₹${welcome.finalAmountInr}).`
          : `Verified referral code from ${clientRefCheck.ownerName}!`,
      }, 200);
    }
    if (!clientRefCheck.isDoctorCodeCandidate && (cleanRef.startsWith("MSCR") || cleanRef.startsWith("MSC27"))) {
      return jsonResponse({ ok: false, valid: false, message: clientRefCheck.error }, 400);
    }

    const evaluation = await validateDoctorReferralWithHelpers(env, adminHelpers, body.referralCode, plan);
    return jsonResponse(evaluation, evaluation.valid ? 200 : 400);
  }

  // 5B. Redeem Single-Use 100%-Discount Voucher (Immediate Verified Activation)
  if (request.method === "POST" && url.pathname === "/api/payments/redeem-voucher") {
    const authCheck = await parseAndValidateBearerTokenAsync(request.headers.get("Authorization"), env);
    if (!authCheck.valid) return jsonResponse({ error: authCheck.error }, 401);

    const body = await request.json().catch(() => ({}));
    const plan = await resolveEffectivePlan(env, adminHelpers, body.planId);
    if (!plan) return jsonResponse({ error: "Invalid or paused membership plan ID." }, 400);

    const evaluation = await evaluateVoucherForPlan(env, {
      uid: authCheck.uid,
      email: authCheck.email,
      voucherCode: body.voucherCode,
      plan,
    });
    if (!evaluation.valid) {
      return jsonResponse({ paid: false, ...evaluation }, evaluation.alreadyRedeemed ? 409 : 400);
    }
    if (evaluation.finalAmountInr !== 0) {
      return jsonResponse({
        paid: false,
        ...evaluation,
        message: `Voucher reduces price to ₹${evaluation.finalAmountInr}. Please complete checkout payment.`,
      }, 400);
    }

    const orderId = buildOrderId("VOUCHER");
    await markVoucherRedeemed(env, authCheck.uid, authCheck.email, evaluation.code, {
      orderId,
      planId: plan.id,
      discountInr: evaluation.discountInr,
    });
    const nowIso = new Date().toISOString();
    await recordClientDirectoryEntry(env, adminHelpers, {
      uid: authCheck.uid,
      email: authCheck.email,
      membershipTier: "ACTIVE",
      activePlanId: plan.id,
      unlockedJourneys: plan.journeyScope,
      planActivatedAt: nowIso,
      membershipSource: "SERVER_PAYMENT",
      membershipUpdatedAt: nowIso,
    });
    await recordTrialConversion(env, adminHelpers, authCheck.uid);

    return jsonResponse({
      ok: true,
      paid: true,
      status: "PAID_VOUCHER_100",
      orderId,
      gateway: "VOUCHER",
      planId: plan.id,
      unlockedScope: plan.journeyScope,
      voucherCode: evaluation.code,
      discountInr: evaluation.discountInr,
      finalAmountInr: 0,
      message: `${plan.title} activated via single-use voucher ${evaluation.code}!`,
    });
  }

  // 5b. Redeem 100% Wallet Balance OR Earned Free Plan Milestone Credit
  if (request.method === "POST" && url.pathname === "/api/payments/redeem-wallet") {
    const authCheck = await parseAndValidateBearerTokenAsync(request.headers.get("Authorization"), env);
    if (!authCheck.valid) {
      return jsonResponse({ error: authCheck.error }, 401);
    }
    const body = await request.json().catch(() => ({}));
    const plan = await resolveEffectivePlan(env, adminHelpers, body.planId);
    if (!plan) return jsonResponse({ ok: false, error: "Invalid or paused membership plan ID." }, 400);

    const referCfg = await getEffectiveReferEarnConfig(env, adminHelpers);
    if (!referCfg.enabled) {
      return jsonResponse({ ok: false, error: "Refer & Earn redemption is currently paused by Admin." }, 403);
    }
    const wallet = await getOrCreateUserWallet(env, adminHelpers, {
      uid: authCheck.uid,
      email: authCheck.email || body.customerEmail || "",
      fullName: body.customerName || "",
    });
    const useFreeCredit = Boolean(body.useFreePlanCredit);
    const orderId = buildOrderId("WALLET");

    if (useFreeCredit) {
      if (Number(wallet.freePlanCredits || 0) < 1) {
        return jsonResponse({ ok: false, error: "No free plan milestone reward available yet." }, 400);
      }
      if (referCfg.freePlanId && referCfg.freePlanId !== plan.id) {
        return jsonResponse({ ok: false, error: `Your free milestone reward applies to ${referCfg.freePlanId}.` }, 400);
      }
      const consumeRes = await consumeWalletForOrder(env, adminHelpers, {
        uid: authCheck.uid,
        orderId,
        freePlanUsed: true,
        planId: plan.id,
      });
      if (!consumeRes.ok) return jsonResponse({ ok: false, error: consumeRes.error }, 400);
      const nowIso = new Date().toISOString();
      await recordClientDirectoryEntry(env, adminHelpers, {
        uid: authCheck.uid,
        email: authCheck.email || body.customerEmail || "",
        membershipTier: "ACTIVE",
        activePlanId: plan.id,
        unlockedJourneys: plan.journeyScope,
        planActivatedAt: nowIso,
        membershipSource: "SERVER_PAYMENT",
        membershipUpdatedAt: nowIso,
      });
      await recordTrialConversion(env, adminHelpers, authCheck.uid);
      return jsonResponse({
        ok: true,
        paid: true,
        status: "PAID_FREE_REFERRAL_MILESTONE",
        orderId,
        gateway: "WALLET",
        planId: plan.id,
        journeyScope: plan.journeyScope,
        baseAmountInr: plan.amountInr,
        walletUsedInr: 0,
        finalAmountInr: 0,
        freePlanCreditsRemaining: consumeRes.freePlanCredits,
        message: `${plan.title} activated via Refer & Earn Free Plan Milestone!`,
      });
    }

    // Full cash-free wallet redemption
    let voucherCode = "";
    let discountInr = 0;
    let amountAfterDiscount = plan.amountInr;
    if (String(body.voucherCode || "").trim()) {
      const vEval = await evaluateVoucherForPlan(env, {
        uid: authCheck.uid,
        email: authCheck.email || body.customerEmail,
        voucherCode: body.voucherCode,
        plan,
      });
      if (!vEval.valid) {
        return jsonResponse({ ok: false, error: vEval.message }, vEval.alreadyRedeemed ? 409 : 400);
      }
      voucherCode = vEval.code;
      discountInr = vEval.discountInr;
      amountAfterDiscount = vEval.finalAmountInr;
    }

    const wCalc = computeWalletDeduction({
      wallet,
      config: referCfg,
      plan,
      amountAfterDiscount,
      useWallet: true,
      requestedWalletAmount: amountAfterDiscount,
    });
    if (!wCalc.allowed) return jsonResponse({ ok: false, error: wCalc.reason }, 400);
    if (wCalc.finalAmountInr > 0) {
      return jsonResponse({
        ok: false,
        error: `Wallet covers ₹${wCalc.walletUsedInr}. Please pay remaining ₹${wCalc.finalAmountInr} via checkout.`,
        remainingAmountInr: wCalc.finalAmountInr,
      }, 400);
    }

    const consumeRes = await consumeWalletForOrder(env, adminHelpers, {
      uid: authCheck.uid,
      orderId,
      walletUsedInr: wCalc.walletUsedInr,
      planId: plan.id,
    });
    if (!consumeRes.ok) return jsonResponse({ ok: false, error: consumeRes.error }, 400);
    if (voucherCode) {
      await markVoucherRedeemed(env, authCheck.uid, authCheck.email || body.customerEmail, voucherCode, {
        orderId,
        planId: plan.id,
        discountInr,
      });
    }
    const nowIso = new Date().toISOString();
    await recordClientDirectoryEntry(env, adminHelpers, {
      uid: authCheck.uid,
      email: authCheck.email || body.customerEmail || "",
      membershipTier: "ACTIVE",
      activePlanId: plan.id,
      unlockedJourneys: plan.journeyScope,
      planActivatedAt: nowIso,
      membershipSource: "SERVER_PAYMENT",
      membershipUpdatedAt: nowIso,
    });
    await recordTrialConversion(env, adminHelpers, authCheck.uid);
    return jsonResponse({
      ok: true,
      paid: true,
      status: "PAID_WALLET_FULL",
      orderId,
      gateway: "WALLET",
      planId: plan.id,
      journeyScope: plan.journeyScope,
      baseAmountInr: plan.amountInr,
      discountInr,
      walletUsedInr: wCalc.walletUsedInr,
      finalAmountInr: 0,
      walletBalanceRemainingInr: consumeRes.walletBalanceInr,
      message: `${plan.title} activated using ₹${wCalc.walletUsedInr} Refer & Earn wallet credit!`,
    });
  }

  // 6. Create Order (requires Firebase ID token + allowed gateway + optional single-use voucher + Refer & Earn wallet)
  if (request.method === "POST" && url.pathname === "/api/payments/create-order") {
    const authCheck = await parseAndValidateBearerTokenAsync(request.headers.get("Authorization"), env);
    if (!authCheck.valid) {
      return jsonResponse({ error: authCheck.error }, 401);
    }
    const body = await request.json().catch(() => ({}));
    const gateway = String(body.gateway || "").trim().toUpperCase();
    const plan = await resolveEffectivePlan(env, adminHelpers, body.planId);

    if (!plan) return jsonResponse({ error: "Invalid or paused membership plan ID." }, 400);
    if (!enabledGateways.includes(gateway)) {
      return jsonResponse({ error: `Gateway ${gateway} is disabled in Cloudflare ACTIVE_PAYMENT_GATEWAY.` }, 403);
    }

    const signingSecret = getOrderSigningSecret(env);
    if (!signingSecret) {
      return jsonResponse({ error: "ORDER_SIGNING_SECRET is missing in Cloudflare Secrets." }, 500);
    }

    // Apply optional single-use voucher, doctor referral, OR client referral code strictly on server
    let voucherCode = "";
    let referralCode = "";
    let discountInr = 0;
    let finalAmountInr = plan.amountInr;
    if (String(body.voucherCode || "").trim()) {
      const vEval = await evaluateVoucherForPlan(env, {
        uid: authCheck.uid,
        email: authCheck.email || body.customerEmail,
        voucherCode: body.voucherCode,
        plan,
      });
      if (!vEval.valid) {
        return jsonResponse({ ok: false, error: vEval.message, alreadyRedeemed: vEval.alreadyRedeemed }, vEval.alreadyRedeemed ? 409 : 400);
      }
      voucherCode = vEval.code;
      discountInr = vEval.discountInr;
      finalAmountInr = vEval.finalAmountInr;
    }

    if (String(body.referralCode || "").trim()) {
      const cleanRefInput = String(body.referralCode).trim().toUpperCase();
      const clientRefCheck = await validateClientReferralCode(env, adminHelpers, cleanRefInput, authCheck.uid);
      if (clientRefCheck.valid) {
        referralCode = clientRefCheck.code;
        const welcome = computeFriendWelcomeDiscount({
          config: clientRefCheck.config,
          plan,
          amountAfterDiscount: plan.amountInr,
        });
        if (welcome.discountInr > 0 && (!voucherCode || welcome.discountInr > discountInr)) {
          voucherCode = "";
          discountInr = welcome.discountInr;
          finalAmountInr = welcome.finalAmountInr;
        }
      } else {
        const rEval = await validateDoctorReferralWithHelpers(env, adminHelpers, cleanRefInput, plan);
        if (rEval.valid) {
          referralCode = rEval.code;
          if (!voucherCode || Number(rEval.discountInr || 0) > discountInr) {
            voucherCode = "";
            discountInr = Number(rEval.discountInr || 0);
            finalAmountInr = Number(rEval.finalAmountInr ?? plan.amountInr);
          }
        } else if (!voucherCode && !clientRefCheck.isDoctorCodeCandidate) {
          return jsonResponse({ ok: false, error: clientRefCheck.error }, 400);
        } else if (!voucherCode) {
          return jsonResponse({ ok: false, error: rEval.message }, 400);
        }
      }
    }

    // Apply optional Refer & Earn Wallet Balance deduction strictly server-side
    let walletUsedInr = 0;
    if (body.useWallet || Number(body.requestedWalletAmount || 0) > 0) {
      const referCfg = await getEffectiveReferEarnConfig(env, adminHelpers);
      const userWallet = await getOrCreateUserWallet(env, adminHelpers, {
        uid: authCheck.uid,
        email: authCheck.email || body.customerEmail || "",
        fullName: body.customerName || "",
      });
      const wCalc = computeWalletDeduction({
        wallet: userWallet,
        config: referCfg,
        plan,
        amountAfterDiscount: finalAmountInr,
        useWallet: Boolean(body.useWallet),
        requestedWalletAmount: Number(body.requestedWalletAmount || 0),
      });
      if (!wCalc.allowed) {
        return jsonResponse({ ok: false, error: wCalc.reason }, 400);
      }
      walletUsedInr = wCalc.walletUsedInr;
      finalAmountInr = wCalc.finalAmountInr;
    }

    const orderId = buildOrderId(gateway);
    const callbackUrl = `${url.origin}/payment/callback`;

    try {
      let result;
      if (finalAmountInr === 0) {
        result = {
          orderId,
          gatewayOrderId: orderId,
          checkoutUrl: "",
          upiIntentUri: "",
          status: "VOUCHER_FREE_READY",
        };
      } else if (gateway === "YOUPI") {
        result = await createYoupiOrder(env, {
          orderId,
          plan,
          finalAmountInr,
          customerName: body.customerName,
          customerEmail: body.customerEmail || authCheck.email,
          customerPhone: body.customerPhone,
          callbackUrl,
        });
      } else if (gateway === "RAZORPAY") {
        result = await createRazorpayOrder(env, {
          orderId,
          plan,
          finalAmountInr,
          customerName: body.customerName,
          customerEmail: body.customerEmail || authCheck.email,
          customerPhone: body.customerPhone,
          callbackUrl,
        });
      } else if (gateway === "CASHFREE") {
        result = await createCashfreeOrder(env, {
          orderId,
          plan,
          finalAmountInr,
          uid: authCheck.uid,
          customerName: body.customerName,
          customerEmail: body.customerEmail || authCheck.email,
          customerPhone: body.customerPhone,
          callbackUrl,
        });
      } else if (gateway === "MOBIKWIK") {
        result = await createMobikwikOrder(env, {
          origin: url.origin,
          orderId,
          plan,
          finalAmountInr,
          customerEmail: body.customerEmail || authCheck.email,
          customerPhone: body.customerPhone,
          callbackUrl,
        });
      } else if (gateway === "UPI") {
        if (!env.UPI_VPA) {
          throw new Error("UPI_VPA is not configured in Cloudflare Variables.");
        }
        const upiUri = buildDirectUpiUri({
          vpa: env.UPI_VPA,
          merchantName: env.UPI_MERCHANT_NAME || "Maa See Care",
          orderId,
          amountInr: finalAmountInr,
          note: plan.title,
        });
        result = {
          orderId,
          gatewayOrderId: orderId,
          checkoutUrl: "",
          upiIntentUri: upiUri,
          status: "CREATED",
        };
      } else {
        return jsonResponse({ error: `Unsupported gateway: ${gateway}` }, 400);
      }

      const tokenPayload = {
        orderId,
        gatewayOrderId: result.gatewayOrderId || orderId,
        uid: authCheck.uid,
        email: authCheck.email || String(body.customerEmail || "").trim().toLowerCase(),
        gateway,
        planId: plan.id,
        journeyScope: plan.journeyScope,
        baseAmountInr: plan.amountInr,
        discountInr,
        walletUsedInr,
        finalAmountInr,
        voucherCode,
        referralCode,
        exp: Math.floor(Date.now() / 1000) + 86400,
      };
      const orderToken = await signPayloadToken(signingSecret, tokenPayload);
      const payStore = getPaymentsStore(env);
      await payStore.put(`order:${orderId}`, JSON.stringify(tokenPayload), { expirationTtl: 86400 });

      return jsonResponse({
        ok: true,
        gateway,
        planId: plan.id,
        journeyScope: plan.journeyScope,
        baseAmountInr: plan.amountInr,
        discountInr,
        walletUsedInr,
        finalAmountInr,
        amountInr: finalAmountInr,
        voucherCode,
        referralCode,
        orderToken,
        ...result,
      });
    } catch (err) {
      return jsonResponse({ ok: false, error: err.message || "Payment order creation failed" }, 502);
    }
  }

  // 7. Verify Order Status & Strictly Enforce Expected Plan Amount + Single-Use Voucher Burn
  if (request.method === "POST" && url.pathname === "/api/payments/verify-order") {
    const authCheck = await parseAndValidateBearerTokenAsync(request.headers.get("Authorization"), env);
    if (!authCheck.valid) {
      return jsonResponse({ error: authCheck.error }, 401);
    }
    const body = await request.json().catch(() => ({}));
    const gateway = String(body.gateway || "").trim().toUpperCase();
    const orderId = String(body.orderId || "").trim();
    const gatewayOrderId = String(body.gatewayOrderId || "").trim();
    const utrNumber = String(body.utrNumber || "").trim();
    const orderToken = String(body.orderToken || "").trim();

    const signingSecret = getOrderSigningSecret(env);
    if (!signingSecret) {
      return jsonResponse({ ok: false, paid: false, error: "ORDER_SIGNING_SECRET is missing on server." }, 500);
    }

    const payStore = getPaymentsStore(env);
    let tokenClaims = orderToken ? await verifyPayloadToken(signingSecret, orderToken) : null;
    if (!tokenClaims && orderId) {
      const storedOrderRaw = await payStore.get(`order:${orderId}`);
      if (storedOrderRaw) tokenClaims = JSON.parse(storedOrderRaw);
    }

    if (!tokenClaims) {
      return jsonResponse({
        ok: false,
        paid: false,
        error: "Tamper protection: Signed orderToken or valid server order record is required to verify payment.",
      }, 400);
    }
    if (tokenClaims.uid !== authCheck.uid) {
      return jsonResponse({
        ok: false,
        paid: false,
        error: "Order ownership mismatch: this order belongs to a different account.",
      }, 403);
    }
    if (orderId && tokenClaims.orderId !== orderId) {
      return jsonResponse({ ok: false, paid: false, error: "Order ID mismatch against signed token." }, 400);
    }

    const expectedAmountInr = Number(tokenClaims.finalAmountInr);
    const effectiveGateway = tokenClaims.gateway || gateway;

    // Ensure voucher hasn't been consumed in parallel before order completion
    if (tokenClaims.voucherCode) {
      const alreadyConsumed = await hasUserRedeemedVoucher(env, authCheck.uid, tokenClaims.email || authCheck.email, tokenClaims.voucherCode);
      if (alreadyConsumed) {
        return jsonResponse({
          ok: false,
          paid: false,
          error: `Voucher '${tokenClaims.voucherCode}' has already been redeemed by this account.`,
        }, 409);
      }
    }

    try {
      let verification;
      if (expectedAmountInr === 0 && (tokenClaims.voucherCode || Number(tokenClaims.walletUsedInr || 0) > 0)) {
        verification = {
          paid: true,
          status: tokenClaims.voucherCode ? "PAID_VOUCHER_100" : "PAID_WALLET_FULL",
          gatewayOrderId: tokenClaims.orderId,
          amountInr: 0,
          message: tokenClaims.voucherCode
            ? `100% single-use voucher ${tokenClaims.voucherCode} verified.`
            : `100% Refer & Earn wallet deduction (₹${tokenClaims.walletUsedInr}) verified.`,
        };
      } else if (effectiveGateway === "YOUPI") {
        verification = await verifyYoupiOrder(env, {
          orderId: tokenClaims.orderId,
          gatewayOrderId: gatewayOrderId || tokenClaims.gatewayOrderId,
          utrNumber,
          expectedAmountInr,
        });
      } else if (effectiveGateway === "RAZORPAY") {
        verification = await verifyRazorpayOrder(env, {
          gatewayOrderId: gatewayOrderId || tokenClaims.gatewayOrderId,
          expectedAmountInr,
        });
      } else if (effectiveGateway === "CASHFREE") {
        verification = await verifyCashfreeOrder(env, {
          orderId: tokenClaims.orderId,
          gatewayOrderId: gatewayOrderId || tokenClaims.gatewayOrderId,
          expectedAmountInr,
        });
      } else if (effectiveGateway === "MOBIKWIK") {
        verification = await verifyMobikwikOrder(env, {
          orderId: gatewayOrderId || tokenClaims.gatewayOrderId || tokenClaims.orderId,
          expectedAmountInr,
        });
      } else if (effectiveGateway === "UPI") {
        const pspRecordRaw = await payStore.get(`upi_webhook_paid:${tokenClaims.orderId}`);
        const pspRecord = pspRecordRaw ? JSON.parse(pspRecordRaw) : null;
        if (pspRecord && Number(pspRecord.amountInr || 0) + 0.01 >= expectedAmountInr) {
          verification = {
            paid: true,
            status: "PAID_UPI_WEBHOOK",
            gatewayOrderId: tokenClaims.orderId,
            amountInr: Number(pspRecord.amountInr),
            message: `Direct UPI ₹${pspRecord.amountInr} verified via bank webhook.`,
          };
        } else if (String(env.ALLOW_UNVERIFIED_MANUAL_UTR || "false").toLowerCase() === "true" && /^\d{12}$/.test(utrNumber)) {
          verification = {
            paid: true,
            status: "PAID_UTR_RECORDED",
            gatewayOrderId: tokenClaims.orderId,
            utrNumber,
            amountInr: expectedAmountInr,
            message: `UPI UTR ${utrNumber} recorded.`,
          };
        } else {
          verification = {
            paid: false,
            status: /^\d{12}$/.test(utrNumber) ? "PENDING_BANK_VERIFICATION" : "PENDING_UTR",
            gatewayOrderId: tokenClaims.orderId,
            message:
              "For tamper-proof instant activation (₹" +
              expectedAmountInr +
              " amount verification), please pay via Youpi PG, Razorpay, Cashfree, or MobiKwik. Manual Direct UPI UTR requires bank reconciliation.",
          };
        }
      } else {
        return jsonResponse({ error: `Unsupported gateway: ${effectiveGateway}` }, 400);
      }

      if (verification.paid && tokenClaims.voucherCode) {
        await markVoucherRedeemed(env, authCheck.uid, tokenClaims.email || authCheck.email, tokenClaims.voucherCode, {
          orderId: tokenClaims.orderId,
          planId: tokenClaims.planId,
          discountInr: tokenClaims.discountInr,
        });
      }
      if (verification.paid) {
        if (Number(tokenClaims.walletUsedInr || 0) > 0) {
          await consumeWalletForOrder(env, adminHelpers, {
            uid: authCheck.uid,
            orderId: tokenClaims.orderId,
            walletUsedInr: Number(tokenClaims.walletUsedInr),
            planId: tokenClaims.planId,
          });
        }
        const nowIso = new Date().toISOString();
        await recordClientDirectoryEntry(env, adminHelpers, {
          uid: authCheck.uid,
          email: tokenClaims.email || authCheck.email,
          membershipTier: "ACTIVE",
          activePlanId: tokenClaims.planId,
          unlockedJourneys: tokenClaims.journeyScope,
          planActivatedAt: nowIso,
          membershipSource: "SERVER_PAYMENT",
          membershipUpdatedAt: nowIso,
          referralCode: tokenClaims.referralCode || "",
        });
        await recordTrialConversion(env, adminHelpers, authCheck.uid);
        const metaFallback = await readJsonKv(getAuthStore(env), `client_meta:${authCheck.uid}`, {});
        const effectiveRefCode = String(
          tokenClaims.referralCode || metaFallback?.referredByCode || metaFallback?.referralCode || ""
        ).trim().toUpperCase();
        if (effectiveRefCode) {
          const clientCredit = await creditReferralRewardOnConversion(env, adminHelpers, {
            referralCode: effectiveRefCode,
            refereeUid: authCheck.uid,
            refereeEmail: tokenClaims.email || authCheck.email,
            orderId: tokenClaims.orderId,
            planId: tokenClaims.planId,
            paidAmountInr: verification.amountInr ?? expectedAmountInr,
            planAmountInr: Number(tokenClaims.baseAmountInr || expectedAmountInr),
          });
          if (!clientCredit.credited) {
            await attributeReferralConversion(env, adminHelpers, {
              referralCode: effectiveRefCode,
              uid: authCheck.uid,
              email: tokenClaims.email || authCheck.email,
              orderId: tokenClaims.orderId,
              planId: tokenClaims.planId,
              paidAmountInr: verification.amountInr ?? expectedAmountInr,
            });
          }
        }
      }

      return jsonResponse({
        ok: true,
        gateway: effectiveGateway,
        orderId: tokenClaims.orderId,
        planId: tokenClaims.planId,
        unlockedScope: tokenClaims.journeyScope,
        expectedAmountInr,
        discountInr: tokenClaims.discountInr,
        voucherCode: tokenClaims.voucherCode,
        referralCode: tokenClaims.referralCode || "",
        ...verification,
      });
    } catch (err) {
      return jsonResponse({ ok: false, paid: false, error: err.message || "Verification failed" }, 502);
    }
  }

  // 8. Webhook Signature Verification Endpoints (Youpi PG / Razorpay / Cashfree / MobiKwik)
  if (request.method === "POST" && url.pathname.startsWith("/api/payments/webhook/")) {
    const gateway = url.pathname.split("/").pop().toUpperCase();
    const rawBody = await request.text();

    if (gateway === "YOUPI" && env.YOUPI_WEBHOOK_SECRET) {
      const rawSig = request.headers.get("X-YouPI-Signature") || request.headers.get("X-Gateway-Signature") || "";
      const sig = rawSig.replace(/^sha256=/i, "").trim().toLowerCase();
      const expected = (await hmacSha256Hex(env.YOUPI_WEBHOOK_SECRET, rawBody)).toLowerCase();
      if (!timingSafeEqual(sig, expected)) {
        return jsonResponse({ error: "Invalid Youpi PG webhook signature" }, 401);
      }
      return jsonResponse({ received: true, gateway: "YOUPI", verified: true });
    }

    if (gateway === "RAZORPAY" && env.RAZORPAY_WEBHOOK_SECRET) {
      const sig = request.headers.get("X-Razorpay-Signature") || "";
      const expected = await hmacSha256Hex(env.RAZORPAY_WEBHOOK_SECRET, rawBody);
      if (!timingSafeEqual(sig, expected)) {
        return jsonResponse({ error: "Invalid Razorpay webhook signature" }, 401);
      }
      return jsonResponse({ received: true, gateway: "RAZORPAY", verified: true });
    }

    if (gateway === "CASHFREE" && env.CASHFREE_WEBHOOK_SECRET) {
      const ts = request.headers.get("x-webhook-timestamp") || "";
      const sig = request.headers.get("x-webhook-signature") || "";
      const expected = await hmacSha256Base64(env.CASHFREE_WEBHOOK_SECRET, ts + rawBody);
      if (!timingSafeEqual(sig, expected)) {
        return jsonResponse({ error: "Invalid Cashfree webhook signature" }, 401);
      }
      return jsonResponse({ received: true, gateway: "CASHFREE", verified: true });
    }

    return jsonResponse({ received: true, gateway, verified: false, note: "Webhook secret not configured yet." });
  }

  if (env?.ASSETS && request.method === "GET" && !url.pathname.startsWith("/api/")) {
    return env.ASSETS.fetch(request);
  }

  return jsonResponse({ error: "Route not found" }, 404);
}

export default {
  async fetch(request, env) {
    return handleRequest(request, env);
  },
  async scheduled(event, env, ctx) {
    const adminHelpers = buildAdminHelpers();
    ctx.waitUntil(
      runAutoRenewalSweep(
        env,
        adminHelpers,
        { aggregateAllClients, readJsonKv, appendAuditLog },
        { fromCron: true, actor: `CRON_${event?.cron || "DAILY"}` }
      )
    );
  },
};
