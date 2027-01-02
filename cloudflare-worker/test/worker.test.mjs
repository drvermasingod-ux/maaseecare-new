import test from "node:test";
import assert from "node:assert/strict";
import {
  handleRequest as rawHandleRequest,
  getEnabledGateways,
  hmacSha256Hex,
  buildMobikwikChecksumString,
  clearEphemeralTestStore,
  getAuthStore,
  getPaymentsStore,
} from "../src/index.js";

async function solveEdgeChallenge(env, ip = "127.0.0.1") {
  const res = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/challenge", {
      headers: { "CF-Connecting-IP": ip },
    }),
    { ...env, MIN_CHALLENGE_DELAY_MS: "0" }
  );
  const data = await res.json();
  const m = String(data.question || "").match(/(\d+)\s*\+\s*(\d+)/);
  return {
    edgeChallengeToken: data.challengeToken,
    edgeChallengeAnswer: m ? String(Number(m[1]) + Number(m[2])) : "0",
    edgeChallengeChecked: true,
    companyTrap: "",
  };
}

async function handleRequest(request, env) {
  const url = new URL(request.url);
  if (
    request.method === "POST" &&
    !env?.STRICT_SHIELD_TEST &&
    (url.pathname === "/api/admin/auth/claim" ||
      url.pathname === "/api/admin/auth/login" ||
      url.pathname === "/api/admin/auth/google")
  ) {
    const cloned = await request.clone().json().catch(() => ({}));
    const hasExplicitShield =
      "edgeChallengeToken" in cloned ||
      "edgeChallengeChecked" in cloned ||
      "companyTrap" in cloned ||
      "turnstileToken" in cloned;
    if (!hasExplicitShield) {
      const ip = request.headers.get("CF-Connecting-IP") || "127.0.0.1";
      const shield = await solveEdgeChallenge(env, ip);
      const nextHeaders = new Headers(request.headers);
      const nextReq = new Request(request.url, {
        method: request.method,
        headers: nextHeaders,
        body: JSON.stringify({ ...cloned, ...shield }),
      });
      return rawHandleRequest(nextReq, { ...env, MIN_CHALLENGE_DELAY_MS: "0" });
    }
  }
  return rawHandleRequest(request, env);
}

function createFakeFirebaseJwt(sub = "user_123", aud = "maaseecare", email = "mother@example.com") {
  const header = btoa(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const payload = btoa(
    JSON.stringify({
      sub,
      aud,
      email,
      exp: Math.floor(Date.now() / 1000) + 3600,
    })
  );
  return `${header}.${payload}.sig`;
}

async function generateTestServiceAccountJson() {
  const kp = await crypto.subtle.generateKey(
    {
      name: "RSASSA-PKCS1-v1_5",
      modulusLength: 2048,
      publicExponent: new Uint8Array([1, 0, 1]),
      hash: "SHA-256",
    },
    true,
    ["sign", "verify"]
  );
  const pkcs8 = new Uint8Array(await crypto.subtle.exportKey("pkcs8", kp.privateKey));
  let bin = "";
  for (let i = 0; i < pkcs8.byteLength; i++) bin += String.fromCharCode(pkcs8[i]);
  const pem = `-----BEGIN PRIVATE KEY-----\n${btoa(bin)}\n-----END PRIVATE KEY-----`;
  return JSON.stringify({
    client_email: "firebase-adminsdk-test@maaseecare.iam.gserviceaccount.com",
    private_key: pem,
  });
}

test("getEnabledGateways parses Cloudflare ACTIVE_PAYMENT_GATEWAY variable cleanly", () => {
  assert.deepEqual(
    getEnabledGateways({ ACTIVE_PAYMENT_GATEWAY: "cashfree, razorpay" }),
    ["CASHFREE", "RAZORPAY"]
  );
  assert.deepEqual(
    getEnabledGateways({ ACTIVE_PAYMENT_GATEWAY: "MOBIKWIK" }),
    ["MOBIKWIK"]
  );
  assert.deepEqual(
    getEnabledGateways({ ACTIVE_PAYMENT_GATEWAY: "" }),
    ["YOUPI", "RAZORPAY", "CASHFREE", "MOBIKWIK", "UPI"]
  );
});

test("health endpoint exposes 4 section plans and enabled status without leaking secrets", async () => {
  const env = {
    ACTIVE_PAYMENT_GATEWAY: "YOUPI,RAZORPAY,UPI",
    YOUPI_BASE_URL: "https://api.youpipg.example",
    YOUPI_API_KEY: "yp_secret_never_leak",
    RAZORPAY_KEY_ID: "rzp_live_123",
    RAZORPAY_KEY_SECRET: "super_secret_should_never_leak",
    UPI_VPA: "clinic@icici",
  };
  const res = await handleRequest(new Request("https://pay.maaseecare.workers.dev/health"), env);
  assert.equal(res.status, 200);
  const text = await res.text();
  assert.equal(text.includes("super_secret_should_never_leak"), false);
  assert.equal(text.includes("yp_secret_never_leak"), false);
  const json = JSON.parse(text);
  assert.deepEqual(json.enabledGateways, ["YOUPI", "RAZORPAY", "UPI"]);
  assert.equal(json.configured.YOUPI, true);
  assert.equal(json.configured.RAZORPAY, true);
  assert.equal(json.configured.CASHFREE, false);
  assert.equal(json.plans.length, 7);
  assert.equal(json.environment.strictAmountProtection, true);
  assert.equal(json.environment.maxFailedLoginAttempts, 3);
});

test("Anti-tampering: rejects Rs 1/Rs 2 paid amount for Rs 399 Pregnancy Care plan and ignores client price override", async () => {
  clearEphemeralTestStore();
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async (url, init) => {
    const u = String(url);
    if (u === "https://api.youpipg.example/api/v1/orders" && init?.method === "POST") {
      const sentBody = JSON.parse(init.body);
      // Verify server ignored client tampered amountInr: 1 and billed exact 399
      assert.equal(sentBody.amount, 399);
      return new Response(
        JSON.stringify({
          success: true,
          order_id: "yp_tamper_1",
          payment_url: "https://pay.youpipg.example/checkout/yp_tamper_1",
          status: "PENDING",
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (u === "https://api.youpipg.example/api/v1/orders/yp_tamper_1") {
      // Simulate attacker modifying checkout amount to ₹1
      return new Response(
        JSON.stringify({
          order_id: "yp_tamper_1",
          status: "PAID",
          paid_amount: 1,
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    return new Response("Not Found", { status: 404 });
  };

  try {
    const env = {
      ACTIVE_PAYMENT_GATEWAY: "YOUPI",
      YOUPI_BASE_URL: "https://api.youpipg.example",
      YOUPI_API_KEY: "yp_live_secret_key",
      ORDER_SIGNING_SECRET: "hmac_order_signing_secret_123",
      FIREBASE_PROJECT_ID: "maaseecare",
    };
    const token = createFakeFirebaseJwt("uid_tamper", "maaseecare");
    const createRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/create-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          gateway: "YOUPI",
          planId: "PREGNANT_CARE",
          amountInr: 1, // tampered client input!
          finalAmountInr: 2,
        }),
      }),
      env
    );
    assert.equal(createRes.status, 200);
    const created = await createRes.json();
    assert.equal(created.finalAmountInr, 399);
    assert.ok(created.orderToken);

    const verifyRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          gateway: "YOUPI",
          orderId: created.orderId,
          gatewayOrderId: created.gatewayOrderId,
          orderToken: created.orderToken,
        }),
      }),
      env
    );
    const verified = await verifyRes.json();
    assert.equal(verified.paid, false);
    assert.equal(verified.amountTampered, true);
    assert.equal(verified.status, "AMOUNT_MISMATCH");

    // Wrong user UID trying to verify another user's signed orderToken must fail 403
    const otherToken = createFakeFirebaseJwt("uid_other", "maaseecare");
    const hijackRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${otherToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          gateway: "YOUPI",
          orderId: created.orderId,
          orderToken: created.orderToken,
        }),
      }),
      env
    );
    assert.equal(hijackRes.status, 403);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("Direct UPI blocks unverified manual 12-digit UTR by default and activates only when KV webhook recorded", async () => {
  clearEphemeralTestStore();
  const kvMap = new Map();
  const mockKv = {
    get: async (k) => kvMap.get(k) ?? null,
    put: async (k, v) => { kvMap.set(k, String(v)); },
    delete: async (k) => { kvMap.delete(k); },
  };
  const env = {
    ACTIVE_PAYMENT_GATEWAY: "UPI",
    UPI_VPA: "maaseecare@sbi",
    UPI_MERCHANT_NAME: "Maa See Care",
    ORDER_SIGNING_SECRET: "order_sec_upi_test",
    FIREBASE_PROJECT_ID: "maaseecare",
    PAYMENTS_KV: mockKv,
  };
  const token = createFakeFirebaseJwt("uid_upi", "maaseecare");
  const createRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/payments/create-order", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ gateway: "UPI", planId: "PREGNANT_CARE" }),
    }),
    env
  );
  assert.equal(createRes.status, 200);
  const orderJson = await createRes.json();
  assert.ok(orderJson.upiIntentUri.includes("am=399.00"));

  // Manual 12-digit UTR alone MUST be rejected when ALLOW_UNVERIFIED_MANUAL_UTR is false
  const verifyManual = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        gateway: "UPI",
        orderId: orderJson.orderId,
        orderToken: orderJson.orderToken,
        utrNumber: "412345678901",
      }),
    }),
    env
  );
  const manualJson = await verifyManual.json();
  assert.equal(manualJson.paid, false);
  assert.equal(manualJson.status, "PENDING_BANK_VERIFICATION");

  // Once bank webhook settles exact ₹399, verify-order succeeds
  await mockKv.put(`upi_webhook_paid:${orderJson.orderId}`, JSON.stringify({ amountInr: 399 }));
  const verifyWebhook = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        gateway: "UPI",
        orderId: orderJson.orderId,
        orderToken: orderJson.orderToken,
        utrNumber: "412345678901",
      }),
    }),
    env
  );
  const okJson = await verifyWebhook.json();
  assert.equal(okJson.paid, true);
  assert.equal(okJson.status, "PAID_UPI_WEBHOOK");
});

test("Single-use vouchers work once per user/email and reject reuse with HTTP 409", async () => {
  clearEphemeralTestStore();
  const env = {
    ACTIVE_PAYMENT_GATEWAY: "YOUPI",
    ORDER_SIGNING_SECRET: "sec_voucher_test",
    FIREBASE_PROJECT_ID: "maaseecare",
    PAYMENT_VOUCHERS_JSON: JSON.stringify({
      FREE100: { type: "PERCENT", value: 100, plans: ["CONCEIVE_CARE"], active: true },
      MAA50: { type: "FLAT_INR", value: 100, plans: ["PREGNANT_CARE"], active: true },
    }),
  };

  const token = createFakeFirebaseJwt("uid_voucher_1", "maaseecare", "anita@example.com");

  // 1. Validate 100% single-use voucher
  const valRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/payments/validate-voucher", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ planId: "CONCEIVE_CARE", voucherCode: "free100" }),
    }),
    env
  );
  assert.equal(valRes.status, 200);
  const valJson = await valRes.json();
  assert.equal(valJson.valid, true);
  assert.equal(valJson.finalAmountInr, 0);

  // 2. Redeem once -> succeeds and burns voucher
  const redeemRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/payments/redeem-voucher", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ planId: "CONCEIVE_CARE", voucherCode: "FREE100" }),
    }),
    env
  );
  assert.equal(redeemRes.status, 200);
  const redeemJson = await redeemRes.json();
  assert.equal(redeemJson.paid, true);
  assert.equal(redeemJson.unlockedScope, "CONCEIVE");

  // 3. Second attempt with same UID OR same email under a new UID MUST be blocked (409)
  const reuseSameUid = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/payments/redeem-voucher", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ planId: "CONCEIVE_CARE", voucherCode: "FREE100" }),
    }),
    env
  );
  assert.equal(reuseSameUid.status, 409);
  const reuseJson = await reuseSameUid.json();
  assert.equal(reuseJson.alreadyRedeemed, true);

  const sameEmailDifferentUidToken = createFakeFirebaseJwt("uid_voucher_alt", "maaseecare", "anita@example.com");
  const reuseSameEmail = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/payments/validate-voucher", {
      method: "POST",
      headers: { Authorization: `Bearer ${sameEmailDifferentUidToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ planId: "CONCEIVE_CARE", voucherCode: "FREE100" }),
    }),
    env
  );
  assert.equal(reuseSameEmail.status, 409);
});

test("Email/Password auth counts 3 failed attempts, blocks account, emails reset link, and unblocks after password reset", async () => {
  clearEphemeralTestStore();
  const saJson = await generateTestServiceAccountJson();
  let capturedResetLink = "";
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async (url, init) => {
    if (String(url) === "https://api.resend.com/emails") {
      const payload = JSON.parse(init.body);
      const match = payload.html.match(/https:\/\/[^\s"<>]+\/auth\/reset-password\?token=[^\s"<>]+/);
      assert.ok(match, "Reset email HTML should contain reset link");
      capturedResetLink = match[0].replace(/&amp;/g, "&");
      return new Response(JSON.stringify({ id: "email_123" }), { status: 200 });
    }
    return new Response("Not Found", { status: 404 });
  };

  try {
    const env = {
      FIREBASE_SERVICE_ACCOUNT_JSON: saJson,
      RESEND_API_KEY: "re_test_123",
      AUTH_EMAIL_FROM: "Maa See Care <security@maaseecare.app>",
    };

    // 1. Register user
    const regRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/register", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          fullName: "Priya Sharma",
          email: "priya@example.com",
          mobileNumber: "9876543210",
          password: "InitialPassword123!",
        }),
      }),
      env
    );
    assert.equal(regRes.status, 200);
    const regJson = await regRes.json();
    assert.equal(regJson.ok, true);
    assert.equal(regJson.customToken.split(".").length, 3);

    // 2. Wrong password attempts 1, 2, 3
    for (let attempt = 1; attempt <= 3; attempt++) {
      const loginRes = await handleRequest(
        new Request("https://pay.maaseecare.workers.dev/api/auth/login", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ email: "priya@example.com", password: "WrongPassword!" }),
        }),
        env
      );
      const json = await loginRes.json();
      assert.equal(json.ok, false);
      assert.equal(json.failedAttempts, attempt);
      if (attempt < 3) {
        assert.equal(loginRes.status, 401);
        assert.equal(json.blocked, false);
        assert.equal(json.errorCode, "WRONG_CREDENTIALS");
      } else {
        assert.equal(loginRes.status, 423);
        assert.equal(json.blocked, true);
        assert.equal(json.errorCode, "ACCOUNT_BLOCKED");
      }
    }

    // 3. Even correct password must stay blocked (423) until reset
    const blockedEvenRightPw = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: "priya@example.com", password: "InitialPassword123!" }),
      }),
      env
    );
    assert.equal(blockedEvenRightPw.status, 423);

    // 4. Forgot password -> sends link to email
    const forgotRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/forgot-password", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: "priya@example.com" }),
      }),
      env
    );
    assert.equal(forgotRes.status, 200);
    assert.ok(capturedResetLink.includes("/auth/reset-password?token="));

    // 5. Open hosted reset page -> extracts token & submits new password
    const resetPageRes = await handleRequest(new Request(capturedResetLink), env);
    assert.equal(resetPageRes.status, 200);
    const resetHtml = await resetPageRes.text();
    assert.ok(resetHtml.includes("priya@example.com"));

    const resetToken = new URL(capturedResetLink).searchParams.get("token");
    const completeResetRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/reset-password", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ token: resetToken, newPassword: "BrandNewSecurePassword!99" }),
      }),
      env
    );
    assert.equal(completeResetRes.status, 200);
    const completeJson = await completeResetRes.json();
    assert.equal(completeJson.ok, true);

    // 6. Token is single-use: second submit returns 410
    const reuseTokenRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/reset-password", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ token: resetToken, newPassword: "AnotherPassword123!" }),
      }),
      env
    );
    assert.equal(reuseTokenRes.status, 410);

    // 7. Account is now unblocked and accepts new password
    const finalLogin = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: "priya@example.com", password: "BrandNewSecurePassword!99" }),
      }),
      env
    );
    assert.equal(finalLogin.status, 200);
    const finalJson = await finalLogin.json();
    assert.equal(finalJson.ok, true);
    assert.equal(finalJson.customToken.split(".").length, 3);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("MobiKwik checksum sorting and Razorpay HMAC webhook signature verification", async () => {
  const checksumStr = buildMobikwikChecksumString({
    orderId: "ORD1",
    amount: "39900",
    merchantIdentifier: "MID123",
  });
  assert.equal(checksumStr, "amount=39900&merchantIdentifier=MID123&orderId=ORD1");

  const secret = "whsec_test_123";
  const body = JSON.stringify({ event: "payment_link.paid", amount: 39900 });
  const sig = await hmacSha256Hex(secret, body);

  const webhookRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/payments/webhook/razorpay", {
      method: "POST",
      headers: { "X-Razorpay-Signature": sig },
      body,
    }),
    { RAZORPAY_WEBHOOK_SECRET: secret }
  );
  assert.equal(webhookRes.status, 200);
  const webhookJson = await webhookRes.json();
  assert.equal(webhookJson.verified, true);
});

test("Youpi PG order creation, status verification, and X-YouPI-Signature webhook work end-to-end", async () => {
  clearEphemeralTestStore();
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async (url, init) => {
    const u = String(url);
    if (u === "https://api.youpipg.example/api/v1/orders" && init?.method === "POST") {
      return new Response(
        JSON.stringify({
          success: true,
          order_id: "yp_ord_7788",
          payment_url: "https://pay.youpipg.example/checkout/yp_ord_7788",
          intent_link: "upi://pay?pa=merchant@okaxis&am=499.00",
          status: "PENDING",
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (u === "https://api.youpipg.example/api/v1/orders/yp_ord_7788") {
      return new Response(
        JSON.stringify({
          order_id: "yp_ord_7788",
          status: "OBSERVED_SUCCESS",
          paid_amount: 499,
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    return new Response("Not Found", { status: 404 });
  };

  try {
    const env = {
      ACTIVE_PAYMENT_GATEWAY: "YOUPI",
      YOUPI_BASE_URL: "https://api.youpipg.example",
      YOUPI_API_KEY: "yp_live_secret_key",
      YOUPI_WEBHOOK_SECRET: "yp_wh_secret_123",
      ORDER_SIGNING_SECRET: "hmac_youpi_order_sec",
      FIREBASE_PROJECT_ID: "maaseecare",
    };
    const token = createFakeFirebaseJwt("uid_youpi", "maaseecare");
    const createRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/create-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
        body: JSON.stringify({ gateway: "YOUPI", planId: "IVF_CARE" }),
      }),
      env
    );
    assert.equal(createRes.status, 200);
    const created = await createRes.json();
    assert.equal(created.ok, true);
    assert.equal(created.gatewayOrderId, "yp_ord_7788");
    assert.equal(created.journeyScope, "IVF_IUI");
    assert.equal(created.finalAmountInr, 499);

    const verifyRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          gateway: "YOUPI",
          orderId: created.orderId,
          gatewayOrderId: created.gatewayOrderId,
          orderToken: created.orderToken,
        }),
      }),
      env
    );
    assert.equal(verifyRes.status, 200);
    const verified = await verifyRes.json();
    assert.equal(verified.paid, true);
    assert.equal(verified.unlockedScope, "IVF_IUI");

    const whBody = JSON.stringify({ event: "OBSERVED_SUCCESS", order_id: "yp_ord_7788" });
    const whSig = await hmacSha256Hex(env.YOUPI_WEBHOOK_SECRET, whBody);
    const whRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/webhook/youpi", {
        method: "POST",
        headers: { "X-YouPI-Signature": `sha256=${whSig}` },
        body: whBody,
      }),
      env
    );
    assert.equal(whRes.status, 200);
    const whJson = await whRes.json();
    assert.equal(whJson.verified, true);
    assert.equal(whJson.gateway, "YOUPI");
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("Sequential Account IDs start at MSC2700001, increment per user, and reject under-18 registrations", async () => {
  clearEphemeralTestStore();
  const saJson = await generateTestServiceAccountJson();
  const env = {
    FIREBASE_SERVICE_ACCOUNT_JSON: saJson,
    FIREBASE_PROJECT_ID: "maaseecare",
  };

  // Under-18 user must be rejected
  const todayYear = new Date().getUTCFullYear();
  const under18Dob = `${todayYear - 16}-06-15`;
  const under18Res = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        fullName: "Minor User",
        spouseName: "Test Spouse",
        email: "minor@example.com",
        mobileNumber: "9876543210",
        dateOfBirth: under18Dob,
        password: "Password@123",
      }),
    }),
    env
  );
  assert.equal(under18Res.status, 400);
  const under18Json = await under18Res.json();
  assert.equal(under18Json.errorCode, "UNDER_18_NOT_ACCEPTED");

  // First valid adult signup -> MSC2700001
  const r1 = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        fullName: "Priya Sharma",
        spouseName: "Rahul Sharma",
        email: "priya1@example.com",
        mobileNumber: "9876543211",
        dateOfBirth: "1997-04-10",
        password: "Password@123",
      }),
    }),
    env
  );
  assert.equal(r1.status, 200);
  const j1 = await r1.json();
  assert.equal(j1.accountId, "MSC2700001");

  // Second valid adult signup -> MSC2700002
  const r2 = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        fullName: "Anita Verma",
        spouseName: "Vikram Verma",
        email: "anita2@example.com",
        mobileNumber: "9876543212",
        dateOfBirth: "1995-08-20",
        password: "Password@123",
      }),
    }),
    env
  );
  assert.equal(r2.status, 200);
  const j2 = await r2.json();
  assert.equal(j2.accountId, "MSC2700002");

  // Google user via /api/auth/allocate-account-id -> MSC2700003
  const googleToken = createFakeFirebaseJwt("uid_google_3", "maaseecare", "kavita3@example.com");
  const r3 = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/auth/allocate-account-id", {
      method: "POST",
      headers: { Authorization: `Bearer ${googleToken}` },
      body: "{}",
    }),
    env
  );
  assert.equal(r3.status, 200);
  const j3 = await r3.json();
  assert.equal(j3.accountId, "MSC2700003");
});

test("Admin Portal: first-run claim locks out repeat claim, supports 3-strike lockout, RBAC permissions, hiring -> staff onboard, analytics expiry & CSV report", async () => {
  clearEphemeralTestStore();
  const kvMap = new Map();
  const sharedKv = {
    get: async (k) => kvMap.get(k) ?? null,
    put: async (k, v) => { kvMap.set(k, String(v)); },
    delete: async (k) => { kvMap.delete(k); },
  };
  const env = {
    AUTH_KV: sharedKv,
    PAYMENTS_KV: sharedKv,
    ORDER_SIGNING_SECRET: "admin_test_signing_secret_xyz_987",
    FIREBASE_PROJECT_ID: "maaseecare",
  };

  // 1. Initial status requires setup when ADMIN_PASSCODE unset
  const statusRes = await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/admin/auth/status"), env);
  assert.equal(statusRes.status, 200);
  const statusJson = await statusRes.json();
  assert.equal(statusJson.requiresSetup, true);

  // 2. Claim Super Admin once -> succeeds; second claim MUST fail 403
  const claimRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/claim", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ fullName: "Dr Verma", email: "drverma832@gmail.com", password: "SuperPassword@123" }),
    }),
    env
  );
  assert.equal(claimRes.status, 200);
  const claimJson = await claimRes.json();
  assert.ok(claimJson.token);
  const adminToken = claimJson.token;

  const claimAgain = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/claim", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ fullName: "Attacker", email: "evil@example.com", password: "Password@123" }),
    }),
    env
  );
  assert.equal(claimAgain.status, 403);

  // 3. Create Job + Applicant in Hiring Portal & Onboard as Staff with restricted permissions
  const jobRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/hiring/jobs", {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ title: "Care Support", department: "Support", rolePreset: "SUPPORT_STAFF" }),
    }),
    env
  );
  assert.equal(jobRes.status, 200);
  const jobJson = await jobRes.json();

  const appRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/hiring/applicants", {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ fullName: "Neha Nurse", email: "neha@maaseecare.app", jobId: jobJson.job.id, jobTitle: "Care Support" }),
    }),
    env
  );
  assert.equal(appRes.status, 200);
  const appJson = await appRes.json();

  const onboardRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/hiring/applicants/" + appJson.applicant.id + "/onboard", {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ role: "SUPPORT_STAFF", password: "StaffPass@123", permissions: ["view_analytics", "view_clients"] }),
    }),
    env
  );
  assert.equal(onboardRes.status, 200);

  // 4. Staff login + RBAC permission enforcement
  const staffLoginRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: "neha@maaseecare.app", password: "StaffPass@123" }),
    }),
    env
  );
  assert.equal(staffLoginRes.status, 200);
  const staffToken = (await staffLoginRes.json()).token;

  // Staff with view_clients succeeds on /clients, but MUST get 403 on /reports/export and /staff
  const allowedClients = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/clients", { headers: { Authorization: `Bearer ${staffToken}` } }),
    env
  );
  assert.equal(allowedClients.status, 200);

  const deniedExport = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/reports/export?type=clients&format=csv", {
      headers: { Authorization: `Bearer ${staffToken}` },
    }),
    env
  );
  assert.equal(deniedExport.status, 403);

  // 5. Simulate APK Heartbeat (install + live premium client expiring in 5 days) + Remote Config update
  const clientToken = createFakeFirebaseJwt("uid_live_mom", "maaseecare", "mom@example.com");
  const fiveDaysLeftActivated = new Date(Date.now() - 85 * 86400 * 1000).toISOString();
  const hbRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${clientToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        installId: "apk_dev_001",
        accountId: "MSC2700001",
        fullName: "=FormulaAttackName",
        activeJourney: "PREGNANT",
        membershipTier: "ACTIVE",
        activePlanId: "PREGNANT_CARE",
        unlockedJourneys: "PREGNANT",
        planActivatedAt: fiveDaysLeftActivated,
        telemetryDelta: { turnsPregnant: 4, ocrReportsAnalyzed: 2 },
      }),
    }),
    env
  );
  assert.equal(hbRes.status, 200);

  const analyticsRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/analytics", {
      headers: { Authorization: `Bearer ${adminToken}` },
    }),
    env
  );
  assert.equal(analyticsRes.status, 200);
  const analytics = await analyticsRes.json();
  // The application total includes unique installations even without a captured download source.
  assert.equal(analytics.kpis.totalDownloads, 1);
  assert.equal(analytics.kpis.totalInstalls, 1);
  assert.equal(analytics.kpis.downloadBreakdown.installedSourceNotRecorded, 1);
  assert.equal(analytics.kpis.liveClientsNow, 1);
  assert.equal(analytics.kpis.premiumClients, 1);
  assert.equal(analytics.kpis.expiringWithin7Days, 1);
  assert.equal(analytics.expiryBuckets.WARNING_4_7, 1);
  assert.equal(analytics.featureTelemetry.turnsPregnant, 4);

  // 6. Admin CSV export works & neutralizes CSV formula injection
  const csvRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/reports/export?type=clients&format=csv", {
      headers: { Authorization: `Bearer ${adminToken}` },
    }),
    env
  );
  assert.equal(csvRes.status, 200);
  const csvText = await csvRes.text();
  assert.equal(csvText.includes("'=FormulaAttackName"), true);

  // 7. Admin Remote Config update reflects cleanly in /api/app/remote-config
  const putCfgRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/apk-config", {
      method: "PUT",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        apkAccess: { accessMode: "MAINTENANCE_LOCK", maintenanceTitle: "Server Upgrade" },
        featureControls: { aiVoiceEnabled: false },
      }),
    }),
    env
  );
  assert.equal(putCfgRes.status, 200);

  const remoteCfgRes = await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/app/remote-config"), env);
  assert.equal(remoteCfgRes.status, 200);
  const remoteCfg = await remoteCfgRes.json();
  assert.equal(remoteCfg.apkAccess.accessMode, "MAINTENANCE_LOCK");
  assert.equal(remoteCfg.featureControls.aiVoiceEnabled, false);
});

async function sha256HexTest(text) {
  const bytes = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return Array.from(new Uint8Array(bytes)).map((b) => b.toString(16).padStart(2, "0")).join("");
}

async function buildSignedApkHeaders(method, path, body = "", nonce = `nonce_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`) {
  const ts = String(Math.floor(Date.now() / 1000));
  const installId = "apk_shield_device_01";
  const bodySha = await sha256HexTest(body);
  const canonical = `${method.toUpperCase()}|${path}|${ts}|${nonce}|${installId}|${bodySha}`;
  const digest = await sha256HexTest(canonical);
  return {
    "X-MSC-Platform": "android",
    "X-MSC-App-Version": "1.0.0",
    "X-MSC-Timestamp": ts,
    "X-MSC-Nonce": nonce,
    "X-MSC-Install-Id": installId,
    "X-MSC-Client-Digest": digest,
  };
}

test("Cloudflare Security Shield: WAF blocks SQLi/scanner UA, enforces rate-limit auto-ban, verifies Turnstile & APK signed integrity", async () => {
  clearEphemeralTestStore();
  const saJson = await generateTestServiceAccountJson();
  const env = {
    AUTH_KV: undefined,
    PAYMENTS_KV: undefined,
    FIREBASE_SERVICE_ACCOUNT_JSON: saJson,
    FIREBASE_PROJECT_ID: "maaseecare",
    ORDER_SIGNING_SECRET: "sec_shield_test_123456",
    ENFORCE_APK_INTEGRITY: "true",
    YOUPI_BASE_URL: "https://api.youpipg.example",
    YOUPI_API_KEY: "yp_test",
    ACTIVE_PAYMENT_GATEWAY: "YOUPI",
  };

  // 1. Security headers must always be present
  const healthRes = await handleRequest(new Request("https://pay.maaseecare.workers.dev/health"), env);
  assert.equal(healthRes.headers.get("X-Frame-Options"), "DENY");
  assert.equal(healthRes.headers.get("X-Content-Type-Options"), "nosniff");
  assert.ok(healthRes.headers.get("Strict-Transport-Security"));

  // 2. Scanner UA blocked 403
  const scannerRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/health", {
      headers: { "User-Agent": "sqlmap/1.7.2", "CF-Connecting-IP": "198.51.100.10" },
    }),
    env
  );
  assert.equal(scannerRes.status, 403);
  const scannerJson = await scannerRes.json();
  assert.equal(scannerJson.errorCode, "WAF_SCANNER_BLOCKED");

  // 3. SQL injection in JSON body blocked 403
  const sqliBody = JSON.stringify({ fullName: "test UNION SELECT password FROM users", email: "x@y.com", password: "Password@123" });
  const sqliHeaders = await buildSignedApkHeaders("POST", "/api/auth/register", sqliBody);
  const sqliRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.11", ...sqliHeaders },
      body: sqliBody,
    }),
    env
  );
  assert.equal(sqliRes.status, 403);
  assert.equal((await sqliRes.json()).errorCode, "WAF_PAYLOAD_BLOCKED");

  // 4. APK Integrity check blocks unsigned or tampered request on protected routes when ENFORCE_APK_INTEGRITY=true
  const token = createFakeFirebaseJwt("uid_shield_user", "maaseecare", "shield@example.com");
  const unsignedHb = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.12" },
      body: JSON.stringify({ installId: "dev1" }),
    }),
    env
  );
  assert.equal(unsignedHb.status, 403);
  assert.equal((await unsignedHb.json()).errorCode, "APK_INTEGRITY_FAILED");

  // Signed APK heartbeat passes, and replaying exact same nonce MUST be blocked (anti-replay)
  const hbBody = JSON.stringify({ installId: "apk_shield_device_01", activeJourney: "PREGNANT" });
  const fixedNonce = "replay_guard_nonce_12345";
  const signedHeaders = await buildSignedApkHeaders("POST", "/api/app/heartbeat", hbBody, fixedNonce);
  const okHb = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.13", ...signedHeaders },
      body: hbBody,
    }),
    env
  );
  assert.equal(okHb.status, 200);
  const replayHb = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.13", ...signedHeaders },
      body: hbBody,
    }),
    env
  );
  assert.equal(replayHb.status, 403);

  // 5. Turnstile blocks Admin claim without valid token when TURNSTILE_SECRET_KEY & Login Protection are ON
  const tsEnv = { ...env, CLOUDFLARE_LOGIN_PROTECTION: "true", TURNSTILE_SITE_KEY: "0x4AAAAAAA_site", TURNSTILE_SECRET_KEY: "0x4AAAAAAA_secret" };
  const missingTs = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/claim", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.14" },
      body: JSON.stringify({ fullName: "Admin", email: "admin@maaseecare.app", password: "SuperPassword@123" }),
    }),
    tsEnv
  );
  assert.equal(missingTs.status, 403);

  // 6. Rate limiting triggers 429 after exceeding limit + auto-ban
  const claimOk = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/claim", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.15" },
      body: JSON.stringify({ fullName: "Dr Admin", email: "secadmin@maaseecare.app", password: "SuperPassword@123" }),
    }),
    env
  );
  assert.equal(claimOk.status, 200);
  const adminToken = (await claimOk.json()).token;

  // Lower auth rate limit to 2/min with autoBanThreshold=2 via Security Policy API
  const polRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/security/policy", {
      method: "PUT",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ rateLimitAuthPerMin: 5, autoBanThreshold: 2, autoBanMinutes: 15 }),
    }),
    env
  );
  assert.equal(polRes.status, 200);

  let hit429 = false;
  let hit403AutoBan = false;
  for (let i = 0; i < 9; i++) {
    const floodRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": "203.0.113.77" },
        body: JSON.stringify({ email: "attacker@evil.example", password: "WrongPassword!" }),
      }),
      env
    );
    if (floodRes.status === 429) hit429 = true;
    if (floodRes.status === 403) hit403AutoBan = true;
  }
  assert.equal(hit429, true);
  assert.equal(hit403AutoBan, true);

  // Admin can view security overview and unblock IP
  const secOverview = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/security/overview", {
      headers: { Authorization: `Bearer ${adminToken}` },
    }),
    env
  );
  assert.equal(secOverview.status, 200);
  const secJson = await secOverview.json();
  assert.ok(secJson.metrics.wafBlockedCount >= 2);
  assert.ok(secJson.blockedIps.some((b) => b.ip === "203.0.113.77"));

  const unblockRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/security/unblock-ip", {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ ip: "203.0.113.77" }),
    }),
    env
  );
  assert.equal(unblockRes.status, 200);
});

test("Growth Modules: Push Campaigns segment matching, WhatsApp auto-renewal cron sweep, and Doctor Referral discount + commission payouts", async () => {
  clearEphemeralTestStore();
  const saJson = await generateTestServiceAccountJson();
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async (url, init) => {
    const u = String(url);
    if (u === "https://api.youpipg.example/api/v1/orders" && init?.method === "POST") {
      const sentBody = JSON.parse(init.body);
      // ₹399 Pregnancy Care Plan with 20% doctor referral discount = ₹319
      assert.equal(sentBody.amount, 319);
      return new Response(
        JSON.stringify({ order_id: "yp_ref_001", payment_url: "https://pay.youpipg.example/yp_ref_001", status: "PENDING" }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (u === "https://api.youpipg.example/api/v1/orders/yp_ref_001") {
      return new Response(JSON.stringify({ order_id: "yp_ref_001", status: "PAID", paid_amount: 319 }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    }
    return new Response("Not Found", { status: 404 });
  };

  try {
    const env = {
      FIREBASE_SERVICE_ACCOUNT_JSON: saJson,
      FIREBASE_PROJECT_ID: "maaseecare",
      ORDER_SIGNING_SECRET: "growth_test_secret_abc",
      ACTIVE_PAYMENT_GATEWAY: "YOUPI",
      YOUPI_BASE_URL: "https://api.youpipg.example",
      YOUPI_API_KEY: "yp_growth_secret",
    };

    // Claim Super Admin
    const claimRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/auth/claim", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ fullName: "Growth Admin", email: "growth@maaseecare.app", password: "SuperPassword@123" }),
      }),
      env
    );
    const adminToken = (await claimRes.json()).token;

    // 1. Create segmented Push Campaign for PREGNANT mothers
    const cmpRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/campaigns", {
        method: "POST",
        headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          title: "Week 28 Sugar Screening",
          body: "Schedule your OGTT glucose test this week.",
          segment: "PREGNANT",
          priority: "URGENT",
          deepLinkTab: "REPORTS",
        }),
      }),
      env
    );
    assert.equal(cmpRes.status, 200);

    // 2. Register Partner Doctor referral code DRMEERA (20% client discount, 15% doctor commission)
    const refCreate = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/referrals", {
        method: "POST",
        headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          code: "DRMEERA",
          doctorName: "Dr. Meera Kulkarni",
          clinicName: "MatruCare Clinic",
          city: "Pune",
          discountPercent: 20,
          commissionPercent: 15,
        }),
      }),
      env
    );
    assert.equal(refCreate.status, 200);

    // 3. Client signs up using DRMEERA -> increments signupsCount
    const regRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/register", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          fullName: "Sneha Joshi",
          spouseName: "Amit Joshi",
          email: "sneha@example.com",
          mobileNumber: "9822001122",
          dateOfBirth: "1996-05-12",
          password: "Password@123",
          referralCode: "DRMEERA",
        }),
      }),
      env
    );
    assert.equal(regRes.status, 200);
    const regJson = await regRes.json();
    assert.equal(regJson.referralCode, "DRMEERA");

    // 4. Client heartbeats as PREGNANT expiring in 4 days -> gets matched campaign
    const clientToken = createFakeFirebaseJwt(regJson.uid, "maaseecare", "sneha@example.com");
    const fourDaysLeftActivated = new Date(Date.now() - 86 * 86400 * 1000).toISOString();
    const hbRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
        method: "POST",
        headers: { Authorization: `Bearer ${clientToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          installId: "apk_growth_01",
          accountId: regJson.accountId,
          fullName: "Sneha Joshi",
          mobileNumber: "9822001122",
          activeJourney: "PREGNANT",
          membershipTier: "ACTIVE",
          activePlanId: "PREGNANT_CARE",
          unlockedJourneys: "PREGNANT",
          planActivatedAt: fourDaysLeftActivated,
        }),
      }),
      env
    );
    assert.equal(hbRes.status, 200);
    const hbJson = await hbRes.json();
    assert.equal(hbJson.matchedCampaigns.length, 1);
    assert.equal(hbJson.matchedCampaigns[0].title, "Week 28 Sugar Screening");

    // 5. WhatsApp Auto-Renewal Sweep detects client expiring in <= 7 days & deduplicates second run
    const sweep1 = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/renewals/run", {
        method: "POST",
        headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ dryRun: false }),
      }),
      env
    );
    assert.equal(sweep1.status, 200);
    const s1Json = await sweep1.json();
    assert.equal(s1Json.processedCount, 1);
    assert.ok(s1Json.results[0].waLink.includes("https://wa.me/919822001122"));

    const sweep2 = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/renewals/run", {
        method: "POST",
        headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ dryRun: false }),
      }),
      env
    );
    assert.equal((await sweep2.json()).processedCount, 0);

    // 6. Client validates DRMEERA at checkout & completes order -> doctor earns 15% commission on ₹319 (₹48)
    const valRefRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/validate-referral", {
        method: "POST",
        headers: { Authorization: `Bearer ${clientToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ planId: "PREGNANT_CARE", referralCode: "drmeera" }),
      }),
      env
    );
    assert.equal(valRefRes.status, 200);
    const valRefJson = await valRefRes.json();
    assert.equal(valRefJson.discountInr, 80);
    assert.equal(valRefJson.finalAmountInr, 319);

    const ordRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/create-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${clientToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ gateway: "YOUPI", planId: "PREGNANT_CARE", referralCode: "DRMEERA" }),
      }),
      env
    );
    const ordJson = await ordRes.json();
    assert.equal(ordJson.finalAmountInr, 319);

    const verRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${clientToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          gateway: "YOUPI",
          orderId: ordJson.orderId,
          gatewayOrderId: ordJson.gatewayOrderId,
          orderToken: ordJson.orderToken,
        }),
      }),
      env
    );
    assert.equal((await verRes.json()).paid, true);

    const refStats = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/referrals", {
        headers: { Authorization: `Bearer ${adminToken}` },
      }),
      env
    );
    const refStatsJson = await refStats.json();
    assert.equal(refStatsJson.summary.totalSignups, 1);
    assert.equal(refStatsJson.summary.totalConversions, 1);
    assert.equal(refStatsJson.summary.totalRevenueInr, 319);
    assert.equal(refStatsJson.summary.totalCommissionEarnedInr, 48);

    // Settle doctor payout
    const settleRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/referrals/DRMEERA", {
        method: "PUT",
        headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ settlePayoutInr: 48 }),
      }),
      env
    );
    assert.equal((await settleRes.json()).doctor.commissionPaidInr, 48);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("Dynamic Subscription Plans & Per-Plan Feature Access: Admin creates custom plan + updates access, syncs to APK remote-config & checkout pricing", async () => {
  clearEphemeralTestStore();
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async (url, init) => {
    const u = String(url);
    if (u === "https://api.youpipg.example/api/v1/orders" && init?.method === "POST") {
      const sentBody = JSON.parse(init.body);
      // Verify server bills ₹599 (₹699 custom plan - ₹100 flat voucher), ignoring tampered client price
      assert.equal(sentBody.amount, 599);
      return new Response(
        JSON.stringify({ order_id: "yp_dyn_plan_1", payment_url: "https://pay.youpipg.example/yp_dyn_plan_1", status: "PENDING" }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    return new Response("Not Found", { status: 404 });
  };

  try {
    const env = {
      ORDER_SIGNING_SECRET: "dyn_plan_test_secret_123",
      FIREBASE_PROJECT_ID: "maaseecare",
      ACTIVE_PAYMENT_GATEWAY: "YOUPI",
      YOUPI_BASE_URL: "https://api.youpipg.example",
      YOUPI_API_KEY: "yp_dyn_key",
    };

    // 1. Claim Super Admin
    const claimRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/auth/claim", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ fullName: "Plans Admin", email: "plans@maaseecare.app", password: "SuperPassword@123" }),
      }),
      env
    );
    assert.equal(claimRes.status, 200);
    const adminToken = (await claimRes.json()).token;

    // 2. Create custom subscription plan VIP_PREGNANCY_180 with granular access flags
    const createPlanRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/plans", {
        method: "POST",
        headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          id: "VIP_PREGNANCY_180",
          title: "VIP Pregnancy 6-Month Pass",
          titleHi: "VIP गर्भावस्था 6-माह पास",
          badgeEn: "Pregnancy • 180 Days • Doctor PDF",
          amountInr: 699,
          durationDays: 180,
          journeyScope: "PREGNANT",
          active: true,
          highlights: ["Unlimited AI Voice", "Lab OCR + Doctor PDF", "Partner Mode"],
          access: {
            aiVoice: true,
            ocrReports: true,
            reminders: true,
            partnerSharing: true,
            cryGuide: false,
            doctorPdfExport: true,
            unlimitedAiChat: true,
          },
        }),
      }),
      env
    );
    assert.equal(createPlanRes.status, 200);
    const createdPlan = (await createPlanRes.json()).plan;
    assert.equal(createdPlan.id, "VIP_PREGNANCY_180");
    assert.equal(createdPlan.amountInr, 699);
    assert.equal(createdPlan.access.cryGuide, false);
    assert.equal(createdPlan.access.doctorPdfExport, true);

    // 3. Create voucher specifically targeting the new custom plan
    const vRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/vouchers", {
        method: "POST",
        headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          code: "VIP100OFF",
          type: "FLAT_INR",
          value: 100,
          plans: ["VIP_PREGNANCY_180"],
          active: true,
        }),
      }),
      env
    );
    assert.equal(vRes.status, 200);

    // 4. Verify APK /api/app/remote-config includes custom plan & access flags
    const rcRes = await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/app/remote-config"), env);
    assert.equal(rcRes.status, 200);
    const rc = await rcRes.json();
    const syncedCustom = rc.plans.find((p) => p.id === "VIP_PREGNANCY_180");
    assert.ok(syncedCustom);
    assert.equal(syncedCustom.amountInr, 699);
    assert.equal(syncedCustom.access.ocrReports, true);
    assert.equal(syncedCustom.access.cryGuide, false);

    // 5. Client validates voucher & creates order on custom plan -> exact ₹599 billed server-side
    const clientToken = createFakeFirebaseJwt("uid_vip_mom", "maaseecare", "vipmom@example.com");
    const ordRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/create-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${clientToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          gateway: "YOUPI",
          planId: "VIP_PREGNANCY_180",
          voucherCode: "VIP100OFF",
          amountInr: 1, // ignored tamper attempt
        }),
      }),
      env
    );
    assert.equal(ordRes.status, 200);
    const ordJson = await ordRes.json();
    assert.equal(ordJson.planId, "VIP_PREGNANCY_180");
    assert.equal(ordJson.baseAmountInr, 699);
    assert.equal(ordJson.discountInr, 100);
    assert.equal(ordJson.finalAmountInr, 599);

    // 6. Deleting custom plan removes it from active catalog
    const delRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/plans/VIP_PREGNANCY_180", {
        method: "DELETE",
        headers: { Authorization: `Bearer ${adminToken}` },
      }),
      env
    );
    assert.equal(delRes.status, 200);
    const rcAfterDel = await (await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/app/remote-config"), env)).json();
    assert.equal(rcAfterDel.plans.some((p) => p.id === "VIP_PREGNANCY_180"), false);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("Family Sharing Circle: Rs 499 allows 1 share & suggests upgrade on 2nd; Rs 799 allows Husband + 2 family members, invite redeem & bidirectional care notes", async () => {
  clearEphemeralTestStore();
  const env = {
    ADMIN_PASSCODE: "MSC_ADMIN_PASS_2027",
    ADMIN_SESSION_SECRET: "admin_secret_family_test",
    ORDER_SIGNING_SECRET: "order_secret_family_test",
    FIREBASE_PROJECT_ID: "maaseecare",
    ALLOW_TEST_ADMIN_LOGIN: "true",
  };

  // Admin login
  const adminLogin = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: "admin@maaseecare.app", password: "MSC_ADMIN_PASS_2027" }),
    }),
    env
  );
  const { token: adminToken } = await adminLogin.json();

  // Lady owner initially activated on ₹499 COUPLE_SHARE_PLAN (1 Share)
  const ladyUid = "uid_lady_owner_1";
  const ladyToken = createFakeFirebaseJwt(ladyUid, "maaseecare", "anita@example.com");
  const grant499 = await handleRequest(
    new Request(`https://pay.maaseecare.workers.dev/api/admin/clients/${ladyUid}/membership`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "ACTIVATE", planId: "COUPLE_SHARE_PLAN" }),
    }),
    env
  );
  assert.equal(grant499.status, 200);

  // Check seat limit = 1
  const circleRes1 = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/family/circle", {
      headers: { Authorization: `Bearer ${ladyToken}` },
    }),
    env
  );
  const circle1 = await circleRes1.json();
  assert.equal(circle1.seatLimit, 1);
  assert.equal(circle1.upgradeSuggestion.planId, "FAMILY_CIRCLE_PLAN");
  assert.equal(circle1.upgradeSuggestion.amountInr, 799);

  // Invite 1st member (Husband) -> succeeds
  const inv1 = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/family/invite", {
      method: "POST",
      headers: { Authorization: `Bearer ${ladyToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        name: "Rahul Verma",
        relation: "HUSBAND",
        email: "rahul@example.com",
        permissions: { reports: true, reminders: true, appointments: true, expenses: false, sos: true, cycleAndIvf: true, contractionAndBag: true },
      }),
    }),
    env
  );
  assert.equal(inv1.status, 200);
  const inv1Json = await inv1.json();
  assert.ok(inv1Json.member.inviteCode.startsWith("MSC-FAM-"));

  // Invite 2nd member (Mother) while on ₹499 (1 Share) -> 409 FAMILY_LIMIT_REACHED with ₹799 upgrade recommendation
  const inv2Fail = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/family/invite", {
      method: "POST",
      headers: { Authorization: `Bearer ${ladyToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ name: "Sunita Maa", relation: "MOTHER", email: "maa@example.com" }),
    }),
    env
  );
  assert.equal(inv2Fail.status, 409);
  const inv2FailJson = await inv2Fail.json();
  assert.equal(inv2FailJson.errorCode, "FAMILY_LIMIT_REACHED");
  assert.equal(inv2FailJson.upgradeSuggestion.planId, "FAMILY_CIRCLE_PLAN");
  assert.equal(inv2FailJson.upgradeSuggestion.maxSharedMembers, 3);

  // Upgrade Lady to ₹799 FAMILY_CIRCLE_PLAN (3 Shares) -> now 2nd & 3rd family members succeed!
  await handleRequest(
    new Request(`https://pay.maaseecare.workers.dev/api/admin/clients/${ladyUid}/membership`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "ACTIVATE", planId: "FAMILY_CIRCLE_PLAN" }),
    }),
    env
  );
  const inv2Ok = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/family/invite", {
      method: "POST",
      headers: { Authorization: `Bearer ${ladyToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ name: "Sunita Maa", relation: "MOTHER", email: "maa@example.com", permissions: { reports: false, reminders: true, expenses: false } }),
    }),
    env
  );
  assert.equal(inv2Ok.status, 200);

  // Husband redeems invite code
  const husbandToken = createFakeFirebaseJwt("uid_husband_1", "maaseecare", "rahul@example.com");
  const joinRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/family/join", {
      method: "POST",
      headers: { Authorization: `Bearer ${husbandToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ inviteCode: inv1Json.member.inviteCode, memberName: "Rahul Verma" }),
    }),
    env
  );
  assert.equal(joinRes.status, 200);

  // Lady syncs IVF_IUI snapshot (Trigger shot time + expenses hidden from Husband)
  const syncRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/family/sync-snapshot", {
      method: "POST",
      headers: { Authorization: `Bearer ${ladyToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        activeJourney: "IVF_IUI",
        ownerName: "Anita Verma",
        stageTitle: "Ovarian Stimulation • Day 9",
        ivfTriggerTime: "Tonight 09:30 PM (hCG Trigger)",
        ivfStage: "Trigger & Retrieval Prep",
        husbandTip: "Keep ice pack ready and confirm 9:30 PM trigger injection alarm.",
        expensesTotalInr: 45000,
        reminders: [{ id: "r1", title: "Ovitrelle Trigger Shot", type: "INJECTION", time: "09:30 PM", missedEscalation: true }],
      }),
    }),
    env
  );
  assert.equal(syncRes.status, 200);

  // Husband reads /api/family/feed -> sees IVF trigger & tip, expenses masked because permission=false
  const feedRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/family/feed", {
      headers: { Authorization: `Bearer ${husbandToken}` },
    }),
    env
  );
  assert.equal(feedRes.status, 200);
  const feed = await feedRes.json();
  assert.equal(feed.snapshot.activeJourney, "IVF_IUI");
  assert.equal(feed.snapshot.ivfTriggerTime, "Tonight 09:30 PM (hCG Trigger)");
  assert.equal(feed.snapshot.expensesTotalInr, null);
  assert.equal(feed.snapshot.reminders.length, 1);

  // Husband posts 1-tap care note back to Lady
  const noteRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/family/care-note", {
      method: "POST",
      headers: { Authorization: `Bearer ${husbandToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ kind: "QUICK_STATUS", message: "Medicines le aaya hoon ❤️" }),
    }),
    env
  );
  assert.equal(noteRes.status, 200);
  const noteJson = await noteRes.json();
  assert.equal(noteJson.careNotes[0].message, "Medicines le aaya hoon ❤️");
});

test("Audit Fixes: Admin GRANT/REVOKE authoritative membership lock, stale APK heartbeat resistance, expiry auto-downgrade & family SOS auto-alert", async () => {
  clearEphemeralTestStore();
  const env = {
    ADMIN_PASSCODE: "MSC_ADMIN_PASS_2027",
    ADMIN_SESSION_SECRET: "admin_secret_audit_fix_test",
    ORDER_SIGNING_SECRET: "order_secret_audit_fix_test",
    FIREBASE_PROJECT_ID: "maaseecare",
    ALLOW_TEST_ADMIN_LOGIN: "true",
  };

  // 1. Admin login
  const adminLogin = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: "admin@maaseecare.app", password: "MSC_ADMIN_PASS_2027" }),
    }),
    env
  );
  assert.equal(adminLogin.status, 200);
  const { token: adminToken } = await adminLogin.json();

  // 2. Admin activates PREGNANT_CARE for client -> membershipSource = ADMIN_PORTAL
  const clientUid = "uid_audit_lock_1";
  const clientToken = createFakeFirebaseJwt(clientUid, "maaseecare", "audit@example.com");
  const grantRes = await handleRequest(
    new Request(`https://pay.maaseecare.workers.dev/api/admin/clients/${clientUid}/membership`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "ACTIVATE", planId: "PREGNANT_CARE" }),
    }),
    env
  );
  assert.equal(grantRes.status, 200);

  // 3. Stale APK sends heartbeat claiming STANDARD / empty plan -> MUST NOT overwrite ADMIN_PORTAL grant
  const staleHbRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${clientToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        installId: "apk_audit_01",
        fullName: "Pooja Audit",
        activeJourney: "PREGNANT",
        membershipTier: "STANDARD",
        activePlanId: "",
        unlockedJourneys: "",
      }),
    }),
    env
  );
  assert.equal(staleHbRes.status, 200);
  const staleHbJson = await staleHbRes.json();
  assert.equal(staleHbJson.clientMembership.authoritative, true);
  assert.equal(staleHbJson.clientMembership.membershipSource, "ADMIN_PORTAL");
  assert.equal(staleHbJson.clientMembership.membershipTier, "ACTIVE");
  assert.equal(staleHbJson.clientMembership.activePlanId, "PREGNANT_CARE");
  assert.equal(staleHbJson.clientMembership.isExpired, false);

  // 4. Admin REVOKE cleanly clears activePlanId and unlockedJourneys
  const revokeRes = await handleRequest(
    new Request(`https://pay.maaseecare.workers.dev/api/admin/clients/${clientUid}/membership`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "REVOKE" }),
    }),
    env
  );
  assert.equal(revokeRes.status, 200);
  const afterRevokeHb = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${clientToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        installId: "apk_audit_01",
        activeJourney: "PREGNANT",
        membershipTier: "ACTIVE",
        activePlanId: "PREGNANT_CARE",
      }),
    }),
    env
  );
  const afterRevokeJson = await afterRevokeHb.json();
  assert.equal(afterRevokeJson.clientMembership.membershipTier, "STANDARD");
  assert.equal(afterRevokeJson.clientMembership.activePlanId, "");
  assert.equal(afterRevokeJson.clientMembership.unlockedJourneys, "");

  // 5. Expired planActivatedAt (120 days ago on 90-day plan) triggers SYSTEM_EXPIRY downgrade on heartbeat
  const expiredUid = "uid_expired_1";
  const expiredToken = createFakeFirebaseJwt(expiredUid, "maaseecare", "expired@example.com");
  const oldActivatedIso = new Date(Date.now() - 120 * 86400 * 1000).toISOString();
  const expHbRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${expiredToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        installId: "apk_expired_01",
        activeJourney: "PREGNANT",
        membershipTier: "ACTIVE",
        activePlanId: "PREGNANT_CARE",
        unlockedJourneys: "PREGNANT",
        planActivatedAt: oldActivatedIso,
      }),
    }),
    env
  );
  assert.equal(expHbRes.status, 200);
  const expHbJson = await expHbRes.json();
  assert.equal(expHbJson.clientMembership.isExpired, true);
  assert.equal(expHbJson.clientMembership.membershipTier, "STANDARD");
  assert.equal(expHbJson.clientMembership.membershipSource, "SYSTEM_EXPIRY");

  // 6. Family sync-snapshot flipping sosAlertActive & contractionAlertReady to true auto-logs URGENT_ALERT
  const famOwnerUid = "uid_sos_lady";
  const famOwnerToken = createFakeFirebaseJwt(famOwnerUid, "maaseecare", "soslady@example.com");
  await handleRequest(
    new Request(`https://pay.maaseecare.workers.dev/api/admin/clients/${famOwnerUid}/membership`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "ACTIVATE", planId: "FAMILY_CIRCLE_PLAN" }),
    }),
    env
  );
  const sosSync = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/family/sync-snapshot", {
      method: "POST",
      headers: { Authorization: `Bearer ${famOwnerToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        activeJourney: "PREGNANT",
        ownerName: "Kavita",
        sosAlertActive: true,
        contractionAlertReady: true,
      }),
    }),
    env
  );
  assert.equal(sosSync.status, 200);
  const circleAfterSos = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/family/circle", {
      headers: { Authorization: `Bearer ${famOwnerToken}` },
    }),
    env
  );
  assert.equal(circleAfterSos.status, 200);
  const circleAfterSosJson = await circleAfterSos.json();
  const urgentNotes = (circleAfterSosJson.careNotes || []).filter((n) => n.kind === "URGENT_ALERT");
  assert.ok(urgentNotes.length >= 2);
});

async function generateSignedRsaJwtAndJwks(sub = "uid_signed_1", email = "signed@example.com", kid = "test-key-1") {
  const kp = await crypto.subtle.generateKey(
    {
      name: "RSASSA-PKCS1-v1_5",
      modulusLength: 2048,
      publicExponent: new Uint8Array([1, 0, 1]),
      hash: "SHA-256",
    },
    true,
    ["sign", "verify"]
  );
  const pubJwk = await crypto.subtle.exportKey("jwk", kp.publicKey);
  pubJwk.kid = kid;
  pubJwk.use = "sig";
  pubJwk.alg = "RS256";

  const toB64Url = (obj) => {
    const bytes = new TextEncoder().encode(JSON.stringify(obj));
    let bin = "";
    for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
    return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
  };

  const headerB64 = toB64Url({ alg: "RS256", typ: "JWT", kid });
  const nowSec = Math.floor(Date.now() / 1000);
  const payloadB64 = toB64Url({
    sub,
    user_id: sub,
    email,
    aud: "maaseecare",
    iss: "https://securetoken.google.com/maaseecare",
    iat: nowSec - 10,
    exp: nowSec + 3600,
  });
  const signingInput = `${headerB64}.${payloadB64}`;
  const sigBuf = await crypto.subtle.sign(
    { name: "RSASSA-PKCS1-v1_5" },
    kp.privateKey,
    new TextEncoder().encode(signingInput)
  );
  let sigBin = "";
  const sigBytes = new Uint8Array(sigBuf);
  for (let i = 0; i < sigBytes.length; i++) sigBin += String.fromCharCode(sigBytes[i]);
  const sigB64 = btoa(sigBin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");

  return {
    token: `${signingInput}.${sigB64}`,
    jwksJson: JSON.stringify({ keys: [pubJwk] }),
  };
}

test("Security Audit: Cryptographic RS256 Firebase JWKS signature verification & strict mode enforcement", async () => {
  clearEphemeralTestStore();
  const { token, jwksJson } = await generateSignedRsaJwtAndJwks("uid_crypto_ok", "crypto@example.com", "k1");
  const env = {
    FIREBASE_PROJECT_ID: "maaseecare",
    FIREBASE_JWKS_JSON: jwksJson,
    ENFORCE_FIREBASE_JWT_SIGNATURE: "true",
    ORDER_SIGNING_SECRET: "crypto_test_sec_123",
  };

  // 1. Valid cryptographically signed Firebase JWT with kid succeeds
  const okRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ installId: "dev_crypto_1", activeJourney: "PREGNANT" }),
    }),
    env
  );
  assert.equal(okRes.status, 200);

  // 2. Tampered signature MUST fail with 401
  const parts = token.split(".");
  const tamperedSig = `${parts[0]}.${parts[1]}.AAAA_tampered_signature_BBBB`;
  const badSigRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/payments/create-order", {
      method: "POST",
      headers: { Authorization: `Bearer ${tamperedSig}`, "Content-Type": "application/json" },
      body: JSON.stringify({ gateway: "UPI", planId: "PREGNANT_CARE" }),
    }),
    env
  );
  assert.equal(badSigRes.status, 401);

  // 3. Unsigned fake JWT without kid under ENFORCE_FIREBASE_JWT_SIGNATURE=true MUST fail with 401
  const forgedNoKid = createFakeFirebaseJwt("uid_attacker", "maaseecare", "attacker@example.com");
  const strictRejectRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/family/circle", {
      headers: { Authorization: `Bearer ${forgedNoKid}` },
    }),
    env
  );
  assert.equal(strictRejectRes.status, 401);
});

test("Security Audit: Unauthenticated /api/app/heartbeat cannot spoof another user's uid or email", async () => {
  clearEphemeralTestStore();
  const env = {
    ADMIN_PASSCODE: "MSC_ADMIN_PASS_2027",
    ADMIN_SESSION_SECRET: "admin_secret_spoof_test",
    FIREBASE_PROJECT_ID: "maaseecare",
    ALLOW_TEST_ADMIN_LOGIN: "true",
  };

  // Unauthenticated heartbeat tries to inject victim uid & email + ACTIVE tier
  const hbRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        installId: "spoof_device_01",
        uid: "victim_uid_999",
        email: "victim@example.com",
        membershipTier: "ACTIVE",
        activePlanId: "COMPLETE_ALL_ACCESS",
      }),
    }),
    env
  );
  assert.equal(hbRes.status, 200);
  const hbJson = await hbRes.json();
  assert.equal(hbJson.clientMembership, null);

  // Admin checks clients list -> victim_uid_999 must NOT exist in client records
  const adminLogin = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: "admin@maaseecare.app", password: "MSC_ADMIN_PASS_2027" }),
    }),
    env
  );
  const { token: adminToken } = await adminLogin.json();
  const clientsRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/clients", {
      headers: { Authorization: `Bearer ${adminToken}` },
    }),
    env
  );
  const clientsJson = await clientsRes.json();
  assert.equal((clientsJson.clients || []).some((c) => c.uid === "victim_uid_999"), false);
});

test("Website Coming Soon Toggle: Admin disables APK download -> remote-config and public website switch to Coming Soon mode", async () => {
  clearEphemeralTestStore();
  const env = {
    ADMIN_PASSCODE: "MSC_ADMIN_PASS_2027",
    ADMIN_SESSION_SECRET: "admin_secret_coming_soon",
    FIREBASE_PROJECT_ID: "maaseecare",
    ALLOW_TEST_ADMIN_LOGIN: "true",
  };

  const adminLogin = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: "admin@maaseecare.app", password: "MSC_ADMIN_PASS_2027" }),
    }),
    env
  );
  const { token: adminToken } = await adminLogin.json();

  const msg = "New v2.0 APK Launching Next Week!";
  const putRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/apk-config", {
      method: "PUT",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        apkAccess: {
          apkDownloadEnabled: false,
          comingSoonMessage: msg,
        },
      }),
    }),
    env
  );
  assert.equal(putRes.status, 200);

  const rcRes = await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/app/remote-config"), env);
  const rcJson = await rcRes.json();
  assert.equal(rcJson.apkAccess.apkDownloadEnabled, false);
  assert.equal(rcJson.apkAccess.comingSoonMessage, msg);

  // Static asset routing delegates GET / to env.ASSETS
  const envWithAssets = {
    ...env,
    ASSETS: {
      fetch: async () => new Response("<html><script type='module' src='/app.js'></script></html>", { status: 200, headers: { "Content-Type": "text/html" } }),
    },
  };
  const siteRes = await handleRequest(new Request("https://pay.maaseecare.workers.dev/"), envWithAssets);
  assert.equal(siteRes.status, 200);
  const html = await siteRes.text();
  assert.equal(html.includes("/app.js"), true);

  // Verify publicLanding.js consumes apkDownloadEnabled + DPDP 2027 modal
  const fs = await import("node:fs");
  const landingCode = fs.readFileSync(new URL("../../admin-web/views/publicLanding.js", import.meta.url), "utf8");
  assert.equal(landingCode.includes("apkDownloadEnabled"), true);
  assert.equal(landingCode.includes("Coming Soon"), true);
  assert.equal(landingCode.includes("comingSoonMessage"), true);
  assert.equal(landingCode.includes("grievance@maaseecare.app"), true);
});

test("7-Day Free Trial: Admin config syncs to remote-config & heartbeat enforces tamper-resistant server trial countdown", async () => {
  clearEphemeralTestStore();
  const kvMap = new Map();
  const mockKv = {
    get: async (k) => (kvMap.has(k) ? kvMap.get(k) : null),
    put: async (k, v) => { kvMap.set(k, String(v)); },
    delete: async (k) => { kvMap.delete(k); },
  };
  const env = {
    ADMIN_PASSCODE: "MSC_ADMIN_PASS_2027",
    ADMIN_SESSION_SECRET: "admin_secret_trial_test",
    FIREBASE_PROJECT_ID: "maaseecare",
    ALLOW_TEST_ADMIN_LOGIN: "true",
    AUTH_KV: mockKv,
    PAYMENTS_KV: mockKv,
  };

  // 1. Admin updates freeTrialConfig (7 days, reminders at 3,2,1, pitch 1.3)
  const adminLogin = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: "admin@maaseecare.app", password: "MSC_ADMIN_PASS_2027" }),
    }),
    env
  );
  const { token: adminToken } = await adminLogin.json();
  const putRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/apk-config", {
      method: "PUT",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        freeTrialConfig: {
          enabled: true,
          durationDays: 7,
          reminderDaysLeft: [3, 2, 1],
          voicePitchBaby: 1.3,
          allowAutoTrialOnSignup: true,
        },
      }),
    }),
    env
  );
  assert.equal(putRes.status, 200);

  const rcRes = await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/app/remote-config"), env);
  const rcJson = await rcRes.json();
  assert.equal(rcJson.freeTrialConfig.enabled, true);
  assert.equal(rcJson.freeTrialConfig.durationDays, 7);
  assert.deepEqual(rcJson.freeTrialConfig.reminderDaysLeft, [3, 2, 1]);
  assert.equal(rcJson.freeTrialConfig.voicePitchBaby, 1.3);

  // 2. First authenticated heartbeat initializes trialStartedAt once
  const userToken = createFakeFirebaseJwt("trial_mama_001", "maaseecare", "mama.trial@example.com");
  const hb1 = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${userToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ installId: "apk_inst_1", activeJourney: "PREGNANT", membershipTier: "STANDARD" }),
    }),
    env
  );
  const hb1Json = await hb1.json();
  assert.equal(hb1Json.trialStatus.active, true);
  assert.equal(hb1Json.trialStatus.daysRemaining, 7);
  assert.equal(hb1Json.trialStatus.shouldSpeakReminder, false);
  const originalTrialStart = hb1Json.trialStatus.trialStartedAt;
  assert.ok(originalTrialStart);

  // 3. Rewind server trialStartedAt by 4.2 days (~2.8 days left -> ceil 3 days) => shouldSpeakReminder = true
  const metaKey = "client_meta:trial_mama_001";
  const savedMeta = JSON.parse(kvMap.get(metaKey));
  savedMeta.trialStartedAt = new Date(Date.now() - 4.2 * 86400000).toISOString();
  kvMap.set(metaKey, JSON.stringify(savedMeta));

  const hb2 = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${userToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        installId: "apk_inst_reinstalled_2",
        activeJourney: "PREGNANT",
        membershipTier: "STANDARD",
        trialStartedAt: new Date().toISOString(), // spoof attempt ignored!
      }),
    }),
    env
  );
  const hb2Json = await hb2.json();
  assert.equal(hb2Json.trialStatus.active, true);
  assert.equal(hb2Json.trialStatus.daysRemaining, 3);
  assert.equal(hb2Json.trialStatus.shouldSpeakReminder, true);
  assert.equal(hb2Json.trialStatus.trialStartedAt, savedMeta.trialStartedAt);

  // 4. Rewind server trialStartedAt by 8 days => expired
  savedMeta.trialStartedAt = new Date(Date.now() - 8 * 86400000).toISOString();
  kvMap.set(metaKey, JSON.stringify(savedMeta));
  const hb3 = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${userToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ installId: "apk_inst_reinstalled_3", activeJourney: "PREGNANT", membershipTier: "STANDARD" }),
    }),
    env
  );
  const hb3Json = await hb3.json();
  assert.equal(hb3Json.trialStatus.active, false);
  assert.equal(hb3Json.trialStatus.isExpired, true);
  assert.equal(hb3Json.trialStatus.daysRemaining, 0);
  assert.equal(hb3Json.trialStatus.shouldSpeakReminder, false);
});

test("Free Trial Improvements 1, 4 & 5: Quiet Hours sync, SHA-256 Device/Phone/FP abuse lock, Papa WhatsApp link & Conversion Analytics", async () => {
  clearEphemeralTestStore();
  const kvMap = new Map();
  const mockKv = {
    get: async (k) => (kvMap.has(k) ? kvMap.get(k) : null),
    put: async (k, v) => { kvMap.set(k, String(v)); },
    delete: async (k) => { kvMap.delete(k); },
  };
  const env = {
    ADMIN_PASSCODE: "MSC_ADMIN_PASS_2027",
    ADMIN_SESSION_SECRET: "admin_secret_trial_imp_test",
    FIREBASE_PROJECT_ID: "maaseecare",
    ALLOW_TEST_ADMIN_LOGIN: "true",
    AUTH_KV: mockKv,
    PAYMENTS_KV: mockKv,
  };

  // 1. Admin configures Quiet Hours (22 -> 7) and verifies remote-config returns it
  const adminLogin = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: "admin@maaseecare.app", password: "MSC_ADMIN_PASS_2027" }),
    }),
    env
  );
  const { token: adminToken } = await adminLogin.json();

  const putCfg = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/apk-config", {
      method: "PUT",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        freeTrialConfig: {
          enabled: true,
          durationDays: 7,
          reminderDaysLeft: [3, 2, 1],
          voicePitchBaby: 1.25,
          quietHoursEnabled: true,
          quietHoursStartHour: 22,
          quietHoursEndHour: 7,
        },
        paymentConfig: {
          fallbackUpiVpa: "maaseecare@upi",
          merchantDisplayName: "Maa See Care",
        },
      }),
    }),
    env
  );
  assert.equal(putCfg.status, 200);

  const rcJson = await (await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/app/remote-config"), env)).json();
  assert.equal(rcJson.freeTrialConfig.quietHoursEnabled, true);
  assert.equal(rcJson.freeTrialConfig.quietHoursStartHour, 22);
  assert.equal(rcJson.freeTrialConfig.quietHoursEndHour, 7);

  // 2. Anti-abuse: First Gmail starts trial on device+phone+fingerprint
  const mama1Token = createFakeFirebaseJwt("trial_mama_orig", "maaseecare", "orig@example.com");
  const hbOrig = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${mama1Token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        installId: "inst_shared_phone_01",
        mobileNumber: "+91 9876543210",
        deviceFingerprintHash: "fp_abc1234567890def",
        activeJourney: "PREGNANT",
        membershipTier: "STANDARD",
      }),
    }),
    env
  );
  assert.equal(hbOrig.status, 200);
  const hbOrigJson = await hbOrig.json();
  assert.equal(hbOrigJson.trialStatus.reusedFromPriorTrial, false);

  // Verify raw phone number is NOT stored as a KV key (SHA-256 hashed only)
  for (const key of kvMap.keys()) {
    assert.equal(key.includes("9876543210"), false, `Raw phone leaked into KV key: ${key}`);
  }

  // Rewind original trial start by 5 days (2 days remaining)
  const origMeta = JSON.parse(kvMap.get("client_meta:trial_mama_orig"));
  const fiveDaysAgoIso = new Date(Date.now() - 5 * 86400000).toISOString();
  origMeta.trialStartedAt = fiveDaysAgoIso;
  kvMap.set("client_meta:trial_mama_orig", JSON.stringify(origMeta));
  // Update lock anchors to match earliest start so new Gmail inherits it
  for (const [k, v] of kvMap.entries()) {
    if (k.startsWith("trial_lock:")) {
      const parsed = JSON.parse(v);
      parsed.trialStartedAt = fiveDaysAgoIso;
      kvMap.set(k, JSON.stringify(parsed));
    }
  }

  // Second Gmail signs in on SAME device -> inherits earliest trial & flags abuse guard!
  const mama2Token = createFakeFirebaseJwt("trial_mama_new_gmail", "maaseecare", "newgmail@example.com");
  const hbReuse = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${mama2Token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        installId: "inst_shared_phone_01",
        mobileNumber: "9998887776",
        activeJourney: "PREGNANT",
        membershipTier: "STANDARD",
      }),
    }),
    env
  );
  assert.equal(hbReuse.status, 200);
  const hbReuseJson = await hbReuse.json();
  assert.equal(hbReuseJson.trialStatus.reusedFromPriorTrial, true);
  assert.equal(hbReuseJson.trialStatus.abuseGuardReason, "DEVICE_LOCKED");
  assert.equal(hbReuseJson.trialStatus.daysRemaining, 2);
  assert.equal(hbReuseJson.trialStatus.trialStartedAt, fiveDaysAgoIso);

  // Third Gmail on NEW device but SAME phone number -> PHONE_LOCKED
  const mama3Token = createFakeFirebaseJwt("trial_mama_same_phone", "maaseecare", "samephone@example.com");
  const hbPhone = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/heartbeat", {
      method: "POST",
      headers: { Authorization: `Bearer ${mama3Token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        installId: "inst_fresh_device_99",
        mobileNumber: "+91-9876543210",
        activeJourney: "PREGNANT",
        membershipTier: "STANDARD",
      }),
    }),
    env
  );
  const hbPhoneJson = await hbPhone.json();
  assert.equal(hbPhoneJson.trialStatus.reusedFromPriorTrial, true);
  assert.equal(hbPhoneJson.trialStatus.abuseGuardReason, "PHONE_LOCKED");

  // 3. Papa WhatsApp share link creation + mobile HTML checkout page
  const linkRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/papa-payment-link", {
      method: "POST",
      headers: { Authorization: `Bearer ${mama1Token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ planId: "COUPLE_SHARE_PLAN", couponCode: "MAA50", mamaName: "Priya" }),
    }),
    env
  );
  assert.equal(linkRes.status, 200);
  const linkJson = await linkRes.json();
  assert.ok(linkJson.shareUrl.includes("/api/app/papa-checkout?token="));

  const checkoutHtmlRes = await handleRequest(new Request(linkJson.shareUrl), env);
  assert.equal(checkoutHtmlRes.status, 200);
  assert.ok((checkoutHtmlRes.headers.get("Content-Type") || "").includes("text/html"));
  const html = await checkoutHtmlRes.text();
  assert.ok(html.includes("499"));
  assert.ok(html.includes("MAA50"));
  assert.ok(html.includes("Priya"));
  assert.ok(html.includes("upi://pay"));

  // 4. Trial events + 100% voucher conversion attribution -> Admin Analytics Funnel
  await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/trial-event", {
      method: "POST",
      headers: { Authorization: `Bearer ${mama1Token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ event: "REMINDER_SPOKEN", daysLeft: 2 }),
    }),
    env
  );
  await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/trial-event", {
      method: "POST",
      headers: { Authorization: `Bearer ${mama1Token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ event: "BEST_PLAN_ASKED", daysLeft: 2 }),
    }),
    env
  );
  await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/app/trial-event", {
      method: "POST",
      headers: { Authorization: `Bearer ${mama1Token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ event: "VOICE_COUPON_APPLIED", daysLeft: 2 }),
    }),
    env
  );

  // Create 100% free voucher & redeem to trigger recordTrialConversion
  const voucherCreate = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/vouchers", {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ code: "TESTFREE100", discountType: "PERCENT", value: 100, active: true }),
    }),
    env
  );
  assert.equal(voucherCreate.status, 200);

  const redeemRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/payments/redeem-voucher", {
      method: "POST",
      headers: { Authorization: `Bearer ${mama1Token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ planId: "COUPLE_SHARE_PLAN", voucherCode: "TESTFREE100" }),
    }),
    env
  );
  assert.equal(redeemRes.status, 200);

  const funnelRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/trial-analytics", {
      headers: { Authorization: `Bearer ${adminToken}` },
    }),
    env
  );
  assert.equal(funnelRes.status, 200);
  const funnel = await funnelRes.json();
  assert.equal(funnel.analytics.trialsStarted, 1);
  assert.equal(funnel.analytics.abuseBlockedReuses, 2);
  assert.equal(funnel.analytics.remindersSpokenDay2, 1);
  assert.equal(funnel.analytics.bestPlanAsked, 1);
  assert.equal(funnel.analytics.voiceCouponApplied, 1);
  assert.equal(funnel.analytics.papaWhatsappShares, 1);
  assert.equal(funnel.analytics.conversionsTotal, 1);
  assert.equal(funnel.analytics.conversionsFromDay2, 1);
  assert.equal(funnel.rates.day2RatePct, 100);
  assert.equal(funnel.rates.overallRatePct, 100);
});

test("Client Refer & Earn Wallet: Admin T&C rules, role eligibility, self-referral block, ₹399−₹200=₹199 checkout deduction, and Free Plan milestone redeem", async () => {
  clearEphemeralTestStore();
  const saJson = await generateTestServiceAccountJson();
  let lastYoupiAmountSent = null;
  let lastYoupiOrderCounter = 1;
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async (url, init) => {
    const u = String(url);
    if (u === "https://api.youpipg.example/api/v1/orders" && init?.method === "POST") {
      const sentBody = JSON.parse(init.body);
      lastYoupiAmountSent = Number(sentBody.amount);
      const oid = `yp_re_${lastYoupiOrderCounter++}`;
      return new Response(
        JSON.stringify({ order_id: oid, payment_url: `https://pay.youpipg.example/${oid}`, status: "PENDING" }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (u.startsWith("https://api.youpipg.example/api/v1/orders/yp_re_")) {
      return new Response(
        JSON.stringify({ order_id: u.split("/").pop(), status: "PAID", paid_amount: lastYoupiAmountSent }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    return new Response("Not Found", { status: 404 });
  };

  try {
    const env = {
      FIREBASE_SERVICE_ACCOUNT_JSON: saJson,
      FIREBASE_PROJECT_ID: "maaseecare",
      ORDER_SIGNING_SECRET: "refer_earn_secret_xyz",
      ACTIVE_PAYMENT_GATEWAY: "YOUPI",
      YOUPI_BASE_URL: "https://api.youpipg.example",
      YOUPI_API_KEY: "yp_refer_key",
    };

    const claimRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/auth/claim", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ fullName: "Refer Admin", email: "refadmin@maaseecare.app", password: "SuperPassword@123" }),
      }),
      env
    );
    const adminToken = (await claimRes.json()).token;

    // 1. Admin enables Refer & Earn with PER_REFERRAL ₹200 bonus (so 1 referral gives ₹200 wallet for easy ₹399−₹200=₹199 test)
    const cfgSave = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/refer-earn-config", {
        method: "PUT",
        headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          enabled: true,
          rewardMode: "PER_REFERRAL",
          rewardPerReferralInr: 200,
          requiredReferralsForMilestone: 2,
          milestoneDiscountInr: 200,
          freePlanId: "PREGNANT_CARE",
          minPlanAmountToEarnInr: 299,
          minPlanAmountToRedeemInr: 199,
          maxWalletUsePerOrderInr: 500,
          friendWelcomeDiscountInr: 0,
          streakTargetCount: 0,
          streakBonusInr: 0,
          eligibleRoles: ["MOTHER", "HUSBAND", "FAMILY_MEMBER"],
          requirePaidActivation: true,
          termsTextEn: "Refer friends & earn ₹200 per active paid plan.",
          termsTextHi: "दोस्तों को रेफर करें और हर सक्रिय प्लान पर ₹200 कमाएं।",
        }),
      }),
      env
    );
    assert.equal(cfgSave.status, 200);
    const savedCfg = (await cfgSave.json()).config;
    assert.equal(savedCfg.enabled, true);
    assert.equal(savedCfg.rewardPerReferralInr, 200);

    // 2. Remote config reflects referEarnConfig to Android app immediately
    const remoteRes = await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/app/remote-config"), env);
    const remoteJson = await remoteRes.json();
    assert.equal(remoteJson.referEarnConfig.enabled, true);
    assert.equal(remoteJson.referEarnConfig.rewardPerReferralInr, 200);

    // 3. Referrer Mama gets personal MSCR... code
    const mamaToken = createFakeFirebaseJwt("uid_mama_referrer", "maaseecare", "mama_ref@example.com");
    const statusRes1 = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/app/refer-earn/status", {
        headers: { Authorization: `Bearer ${mamaToken}` },
      }),
      env
    );
    assert.equal(statusRes1.status, 200);
    const status1 = await statusRes1.json();
    const mamaCode = status1.wallet.code;
    assert.ok(mamaCode.startsWith("MSCR"));
    assert.equal(status1.wallet.walletBalanceInr, 0);
    assert.equal(status1.eligible, true);

    // 4. Self-referral is strictly blocked
    const selfVal = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/app/refer-earn/validate-code", {
        method: "POST",
        headers: { Authorization: `Bearer ${mamaToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ code: mamaCode }),
      }),
      env
    );
    assert.equal(selfVal.status, 400);
    assert.equal((await selfVal.json()).ok, false);

    // 5. Friend buys ₹399 PREGNANT_CARE using Mama's referral code -> Mama earns ₹200 once!
    const friendToken = createFakeFirebaseJwt("uid_friend_buyer", "maaseecare", "friend@example.com");
    const friendOrdRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/create-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${friendToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ gateway: "YOUPI", planId: "PREGNANT_CARE", referralCode: mamaCode }),
      }),
      env
    );
    assert.equal(friendOrdRes.status, 200);
    const friendOrd = await friendOrdRes.json();
    assert.equal(friendOrd.finalAmountInr, 399);
    assert.equal(lastYoupiAmountSent, 399);

    const friendVerRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${friendToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          gateway: "YOUPI",
          orderId: friendOrd.orderId,
          gatewayOrderId: friendOrd.gatewayOrderId,
          orderToken: friendOrd.orderToken,
        }),
      }),
      env
    );
    assert.equal((await friendVerRes.json()).paid, true);

    // Duplicate verify does NOT double-credit Mama
    await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${friendToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          gateway: "YOUPI",
          orderId: friendOrd.orderId,
          gatewayOrderId: friendOrd.gatewayOrderId,
          orderToken: friendOrd.orderToken,
        }),
      }),
      env
    );

    const mamaAfterFriend = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/app/refer-earn/status", {
        headers: { Authorization: `Bearer ${mamaToken}` },
      }),
      env
    )).json();
    assert.equal(mamaAfterFriend.wallet.walletBalanceInr, 200);
    assert.equal(mamaAfterFriend.wallet.qualifiedReferrals, 1);

    // 6. Mama buys ₹399 PREGNANT_CARE with useWallet=true -> gateway only charged ₹199, wallet deducted ₹200 -> FULL ₹399 plan activates!
    const mamaOrdRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/create-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${mamaToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ gateway: "YOUPI", planId: "PREGNANT_CARE", useWallet: true }),
      }),
      env
    );
    assert.equal(mamaOrdRes.status, 200);
    const mamaOrd = await mamaOrdRes.json();
    assert.equal(mamaOrd.baseAmountInr, 399);
    assert.equal(mamaOrd.walletUsedInr, 200);
    assert.equal(mamaOrd.finalAmountInr, 199);
    assert.equal(lastYoupiAmountSent, 199);

    const mamaVerRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${mamaToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          gateway: "YOUPI",
          orderId: mamaOrd.orderId,
          gatewayOrderId: mamaOrd.gatewayOrderId,
          orderToken: mamaOrd.orderToken,
        }),
      }),
      env
    );
    const mamaVer = await mamaVerRes.json();
    assert.equal(mamaVer.paid, true);
    assert.equal(mamaVer.planId, "PREGNANT_CARE");

    const mamaAfterUse = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/app/refer-earn/status", {
        headers: { Authorization: `Bearer ${mamaToken}` },
      }),
      env
    )).json();
    assert.equal(mamaAfterUse.wallet.walletBalanceInr, 0);
    assert.equal(mamaAfterUse.wallet.totalRedeemedInr, 200);

    // 7. Admin switches to MILESTONE_FREE_PLAN (2 referrals = 1 Free Plan) & disables FAMILY_MEMBER role
    await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/refer-earn-config", {
        method: "PUT",
        headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          enabled: true,
          rewardMode: "MILESTONE_FREE_PLAN",
          requiredReferralsForMilestone: 2,
          freePlanId: "PREGNANT_CARE",
          minPlanAmountToEarnInr: 299,
          eligibleRoles: ["MOTHER", "HUSBAND"],
          requirePaidActivation: true,
        }),
      }),
      env
    );

    // Friend #2 pays ₹399 using Mama's code -> qualifiedReferrals becomes 2 -> triggers 1 FREE Plan Credit!
    const friend2Token = createFakeFirebaseJwt("uid_friend_buyer_2", "maaseecare", "friend2@example.com");
    const f2Ord = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/create-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${friend2Token}`, "Content-Type": "application/json" },
        body: JSON.stringify({ gateway: "YOUPI", planId: "PREGNANT_CARE", referralCode: mamaCode }),
      }),
      env
    )).json();
    await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${friend2Token}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          gateway: "YOUPI",
          orderId: f2Ord.orderId,
          gatewayOrderId: f2Ord.gatewayOrderId,
          orderToken: f2Ord.orderToken,
        }),
      }),
      env
    );

    const mamaFreeReady = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/app/refer-earn/status", {
        headers: { Authorization: `Bearer ${mamaToken}` },
      }),
      env
    )).json();
    assert.equal(mamaFreeReady.wallet.qualifiedReferrals, 2);
    assert.equal(mamaFreeReady.wallet.freePlanCredits, 1);

    // Mama redeems her FREE plan milestone credit at ₹0!
    const freeRedeemRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/redeem-wallet", {
        method: "POST",
        headers: { Authorization: `Bearer ${mamaToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ planId: "PREGNANT_CARE", useFreePlanCredit: true }),
      }),
      env
    );
    assert.equal(freeRedeemRes.status, 200);
    const freeRedeem = await freeRedeemRes.json();
    assert.equal(freeRedeem.paid, true);
    assert.equal(freeRedeem.finalAmountInr, 0);
    assert.equal(freeRedeem.status, "PAID_FREE_REFERRAL_MILESTONE");

    const overviewRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/refer-earn-overview", {
        headers: { Authorization: `Bearer ${adminToken}` },
      }),
      env
    );
    assert.equal(overviewRes.status, 200);
    const ov = await overviewRes.json();
    assert.equal(ov.stats.totalQualifiedReferrals, 2);
    assert.ok(ov.wallets.some((w) => w.uid === "uid_mama_referrer" && w.freePlanCredits === 0));
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("Double-Sided Refer & Earn Bonus, Streak Surprise Bonus & Family Milestone Badges", async () => {
  clearEphemeralTestStore();
  const { computeFamilyMilestoneBadge } = await import("../src/referEarn.js");
  assert.equal(computeFamilyMilestoneBadge("MOTHER", 0).id, "WARM_CONNECTOR");
  assert.equal(computeFamilyMilestoneBadge("MOTHER", 1).id, "GOLDEN_MAMA");
  assert.equal(computeFamilyMilestoneBadge("HUSBAND", 1).id, "PROUD_PAPA");
  assert.equal(computeFamilyMilestoneBadge("FAMILY_MEMBER", 1).id, "SUPER_DIDI");
  assert.equal(computeFamilyMilestoneBadge("MOTHER", 3).id, "STREAK_STAR");
  assert.equal(computeFamilyMilestoneBadge("MOTHER", 5).id, "AMBASSADOR");

  const saJson = await generateTestServiceAccountJson();
  let lastYoupiAmountSent = null;
  let seq = 1;
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async (url, init) => {
    const u = String(url);
    if (u === "https://api.youpipg.example/api/v1/orders" && init?.method === "POST") {
      const sentBody = JSON.parse(init.body);
      lastYoupiAmountSent = Number(sentBody.amount);
      const oid = `yp_ds_${seq++}`;
      return new Response(
        JSON.stringify({ order_id: oid, payment_url: `https://pay.youpipg.example/${oid}`, status: "PENDING" }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (u.startsWith("https://api.youpipg.example/api/v1/orders/yp_ds_")) {
      return new Response(
        JSON.stringify({ order_id: u.split("/").pop(), status: "PAID", paid_amount: lastYoupiAmountSent }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    return new Response("Not Found", { status: 404 });
  };

  try {
    const env = {
      FIREBASE_SERVICE_ACCOUNT_JSON: saJson,
      FIREBASE_PROJECT_ID: "maaseecare",
      ORDER_SIGNING_SECRET: "double_sided_secret_123",
      ACTIVE_PAYMENT_GATEWAY: "YOUPI",
      YOUPI_BASE_URL: "https://api.youpipg.example",
      YOUPI_API_KEY: "yp_ds_key",
    };

    const claimRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/auth/claim", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ fullName: "Bonus Admin", email: "bonusadmin@maaseecare.app", password: "SuperPassword@123" }),
      }),
      env
    );
    const adminToken = (await claimRes.json()).token;

    // Set minPlanAmountToEarnInr=399 so we verify discounted friend (₹349 paid on ₹399 plan) STILL qualifies referrer!
    const cfgRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/refer-earn-config", {
        method: "PUT",
        headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          enabled: true,
          rewardMode: "PER_REFERRAL",
          rewardPerReferralInr: 50,
          friendWelcomeDiscountInr: 50,
          streakTargetCount: 3,
          streakBonusInr: 75,
          minPlanAmountToEarnInr: 399,
          minPlanAmountToRedeemInr: 199,
          eligibleRoles: ["MOTHER", "HUSBAND", "FAMILY_MEMBER"],
          requirePaidActivation: true,
        }),
      }),
      env
    );
    assert.equal(cfgRes.status, 200);

    const mamaToken = createFakeFirebaseJwt("uid_ds_mama", "maaseecare", "dsmama@example.com");
    const initSt = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/app/refer-earn/status", {
        headers: { Authorization: `Bearer ${mamaToken}` },
      }),
      env
    )).json();
    const mamaCode = initSt.wallet.code;
    assert.equal(initSt.badge.id, "WARM_CONNECTOR");

    // Friend 1 validates MSCR code on /api/payments/validate-referral -> gets ₹50 welcome discount (₹349 final)
    const f1Token = createFakeFirebaseJwt("uid_ds_f1", "maaseecare", "f1@example.com");
    const valRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/validate-referral", {
        method: "POST",
        headers: { Authorization: `Bearer ${f1Token}`, "Content-Type": "application/json" },
        body: JSON.stringify({ planId: "PREGNANT_CARE", referralCode: mamaCode }),
      }),
      env
    );
    assert.equal(valRes.status, 200);
    const valJson = await valRes.json();
    assert.equal(valJson.valid, true);
    assert.equal(valJson.isClientReferral, true);
    assert.equal(valJson.discountInr, 50);
    assert.equal(valJson.finalAmountInr, 349);

    // Helper for friend checkout + verify
    async function completeFriendPurchase(idx) {
      const ft = createFakeFirebaseJwt(`uid_ds_f${idx}`, "maaseecare", `f${idx}@example.com`);
      const ordRes = await handleRequest(
        new Request("https://pay.maaseecare.workers.dev/api/payments/create-order", {
          method: "POST",
          headers: { Authorization: `Bearer ${ft}`, "Content-Type": "application/json" },
          body: JSON.stringify({ gateway: "YOUPI", planId: "PREGNANT_CARE", referralCode: mamaCode }),
        }),
        env
      );
      assert.equal(ordRes.status, 200);
      const ord = await ordRes.json();
      assert.equal(ord.finalAmountInr, 349);
      assert.equal(lastYoupiAmountSent, 349);

      const ver = await (await handleRequest(
        new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
          method: "POST",
          headers: { Authorization: `Bearer ${ft}`, "Content-Type": "application/json" },
          body: JSON.stringify({
            gateway: "YOUPI",
            orderId: ord.orderId,
            gatewayOrderId: ord.gatewayOrderId,
            orderToken: ord.orderToken,
          }),
        }),
        env
      )).json();
      assert.equal(ver.paid, true);
    }

    // Referral #1 -> GOLDEN_MAMA, ₹50 balance
    await completeFriendPurchase(1);
    const st1 = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/app/refer-earn/status", {
        headers: { Authorization: `Bearer ${mamaToken}` },
      }),
      env
    )).json();
    assert.equal(st1.wallet.qualifiedReferrals, 1);
    assert.equal(st1.wallet.walletBalanceInr, 50);
    assert.equal(st1.badge.id, "GOLDEN_MAMA");

    // Referral #2 & #3 -> 3rd triggers STREAK_BONUS (+₹75)! Total = 3*50 + 75 = ₹225, badge = STREAK_STAR
    await completeFriendPurchase(2);
    await completeFriendPurchase(3);
    const st3 = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/app/refer-earn/status", {
        headers: { Authorization: `Bearer ${mamaToken}` },
      }),
      env
    )).json();
    assert.equal(st3.wallet.qualifiedReferrals, 3);
    assert.equal(st3.wallet.streakBonusCount, 1);
    assert.equal(st3.wallet.walletBalanceInr, 225);
    assert.equal(st3.badge.id, "STREAK_STAR");

    // Referral #4 & #5 -> badge = AMBASSADOR
    await completeFriendPurchase(4);
    await completeFriendPurchase(5);
    const st5 = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/app/refer-earn/status", {
        headers: { Authorization: `Bearer ${mamaToken}` },
      }),
      env
    )).json();
    assert.equal(st5.wallet.qualifiedReferrals, 5);
    assert.equal(st5.badge.id, "AMBASSADOR");

    // Verify Admin Portal overview reports totalStreakBonusInr & badge
    const ov = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/refer-earn-overview", {
        headers: { Authorization: `Bearer ${adminToken}` },
      }),
      env
    )).json();
    assert.equal(ov.stats.totalStreakBonusInr, 75);
    const mamaWallet = ov.wallets.find((w) => w.uid === "uid_ds_mama");
    assert.ok(mamaWallet);
    assert.equal(mamaWallet.badge.id, "AMBASSADOR");
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("Account ID as permanent Invite Code, Public Name Lookup, Signup Attribution & Admin Auto-Calculations", async () => {
  clearEphemeralTestStore();
  const originalFetch = globalThis.fetch;
  let lastPaidOrderId = "";
  globalThis.fetch = async (url, init) => {
    const u = String(url);
    if (u.startsWith("https://api.youpipg.example/api/v1/orders/") && (!init?.method || init.method === "GET")) {
      return new Response(
        JSON.stringify({ order_id: lastPaidOrderId, status: "PAID", amount: 349 }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (u === "https://api.youpipg.example/api/v1/orders" && init?.method === "POST") {
      const sent = JSON.parse(init.body);
      lastPaidOrderId = `yp_acct_ref_${Date.now()}`;
      return new Response(
        JSON.stringify({
          order_id: lastPaidOrderId,
          payment_url: `https://pay.youpipg.example/${lastPaidOrderId}`,
          status: "PENDING",
          amount: sent.amount,
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    return new Response("Not Found", { status: 404 });
  };

  try {
    const saJson = await generateTestServiceAccountJson();
    const env = {
      ORDER_SIGNING_SECRET: "acct_invite_secret_987",
      FIREBASE_PROJECT_ID: "maaseecare",
      FIREBASE_SERVICE_ACCOUNT_JSON: saJson,
      ACTIVE_PAYMENT_GATEWAY: "YOUPI",
      YOUPI_BASE_URL: "https://api.youpipg.example",
      YOUPI_API_KEY: "yp_acct_key",
    };

    // 1. Admin enables Refer & Earn (₹50 per referral, ₹50 friend welcome discount)
    const claimRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/auth/claim", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ fullName: "Owner Admin", email: "owner@maaseecare.app", password: "SuperPassword@123" }),
      }),
      env
    );
    assert.equal(claimRes.status, 200);
    const adminToken = (await claimRes.json()).token;

    const cfgRes = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/refer-earn-config", {
        method: "PUT",
        headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          enabled: true,
          rewardMode: "PER_REFERRAL",
          rewardPerReferralInr: 50,
          friendWelcomeDiscountInr: 50,
          minPlanAmountToEarnInr: 299,
          eligibleRoles: ["MOTHER", "HUSBAND", "FAMILY_MEMBER"],
        }),
      }),
      env
    );
    assert.equal(cfgRes.status, 200);

    // 2. Register Client 1 (Priya) -> Account ID becomes her permanent invite code!
    const reg1Res = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/register", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          fullName: "Priya Sharma",
          email: "priya.ref@example.com",
          mobileNumber: "9876543210",
          dateOfBirth: "1996-05-10",
          password: "StrongPassword@1",
        }),
      }),
      env
    );
    assert.equal(reg1Res.status, 200);
    const reg1 = await reg1Res.json();
    assert.ok(reg1.accountId.startsWith("MSC27"));

    // 3. Public privacy-safe lookup returns ONLY Priya's name & bonus (NO email/phone/uid)
    const lookupRes = await handleRequest(
      new Request(`https://pay.maaseecare.workers.dev/api/auth/lookup-invite-code?code=${encodeURIComponent(reg1.accountId)}`),
      env
    );
    assert.equal(lookupRes.status, 200);
    const lookup = await lookupRes.json();
    assert.equal(lookup.valid, true);
    assert.equal(lookup.code, reg1.accountId);
    assert.equal(lookup.ownerName, "Priya Sharma");
    assert.equal(lookup.friendWelcomeDiscountInr, 50);
    assert.equal(lookup.email, undefined);
    assert.equal(lookup.mobileNumber, undefined);
    assert.equal(lookup.uid, undefined);

    // 4. Verify Client 1's wallet code IS her permanent Account ID
    const priyaToken = createFakeFirebaseJwt(reg1.uid, "maaseecare", reg1.email);
    const priyaStatus1 = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/app/refer-earn/status", {
        headers: { Authorization: `Bearer ${priyaToken}` },
      }),
      env
    )).json();
    assert.equal(priyaStatus1.wallet.code, reg1.accountId);
    assert.equal(priyaStatus1.wallet.accountId, reg1.accountId);

    // 5. Register Client 2 (Anjali) using Priya's permanent Account ID as invite code
    const reg2Res = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/register", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          fullName: "Anjali Verma",
          email: "anjali.ref@example.com",
          mobileNumber: "9876543211",
          dateOfBirth: "1997-08-20",
          password: "StrongPassword@2",
          referralCode: reg1.accountId,
        }),
      }),
      env
    );
    assert.equal(reg2Res.status, 200);
    const reg2 = await reg2Res.json();
    assert.equal(reg2.referredByName, "Priya Sharma");
    assert.equal(reg2.referralCode, reg1.accountId);

    // 6. Verify Admin Clients & Overview immediately reflect signup referral (1 joined, 0 paid)
    const adminClientsBefore = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/clients", {
        headers: { Authorization: `Bearer ${adminToken}` },
      }),
      env
    )).json();
    const priyaRowBefore = adminClientsBefore.clients.find((c) => c.uid === reg1.uid);
    const anjaliRowBefore = adminClientsBefore.clients.find((c) => c.uid === reg2.uid);
    assert.equal(priyaRowBefore.totalSignupsReferred, 1);
    assert.equal(priyaRowBefore.qualifiedReferrals, 0);
    assert.equal(priyaRowBefore.totalEarnedInr, 0);
    assert.equal(anjaliRowBefore.referredByCode, reg1.accountId);
    assert.equal(anjaliRowBefore.referredByName, "Priya Sharma");

    // 7. Anjali buys PREGNANT_CARE (₹399) with Priya's Account ID -> gets ₹50 friend discount (pays ₹349) & Priya earns ₹50!
    const anjaliToken = createFakeFirebaseJwt(reg2.uid, "maaseecare", reg2.email);
    const orderRes = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/create-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${anjaliToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ gateway: "YOUPI", planId: "PREGNANT_CARE", referralCode: reg1.accountId }),
      }),
      env
    )).json();
    assert.equal(orderRes.finalAmountInr, 349);

    const verRes = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/payments/verify-order", {
        method: "POST",
        headers: { Authorization: `Bearer ${anjaliToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ gateway: "YOUPI", orderId: orderRes.orderId, orderToken: orderRes.orderToken }),
      }),
      env
    )).json();
    assert.equal(verRes.paid, true);

    // 8. Admin Clients & Refer-Earn Overview auto-calculate Priya's earnings (1 joined, 1 active paid, ₹50 earned)!
    const adminClientsAfter = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/clients", {
        headers: { Authorization: `Bearer ${adminToken}` },
      }),
      env
    )).json();
    const priyaRowAfter = adminClientsAfter.clients.find((c) => c.uid === reg1.uid);
    assert.equal(priyaRowAfter.totalSignupsReferred, 1);
    assert.equal(priyaRowAfter.qualifiedReferrals, 1);
    assert.equal(priyaRowAfter.totalEarnedInr, 50);
    assert.equal(priyaRowAfter.walletBalanceInr, 50);

    const overviewAfter = await (await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/refer-earn-overview", {
        headers: { Authorization: `Bearer ${adminToken}` },
      }),
      env
    )).json();
    assert.equal(overviewAfter.stats.totalSignupsReferred, 1);
    assert.equal(overviewAfter.stats.totalQualifiedReferrals, 1);
    assert.equal(overviewAfter.stats.totalCreditedInr, 50);
    const ovPriya = overviewAfter.wallets.find((w) => w.uid === reg1.uid);
    assert.equal(ovPriya.code, reg1.accountId);
    assert.equal(ovPriya.totalEarnedInr, 50);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("Cloudflare D1 + R2 Mode: D1 persistence (no Firestore), R2 report strict UID isolation & DPDP delete, Admin APK upload & Coming Soon gate", async () => {
  clearEphemeralTestStore();

  // Minimal faithful D1 SQLite mock implementing app_kv, r2_files, apk_releases
  function createMockD1() {
    const kv = new Map();
    const r2Files = new Map();
    const apkReleases = [];
    return {
      prepare(sql) {
        let params = [];
        return {
          bind(...args) {
            params = args;
            return this;
          },
          async run() {
            const s = sql.replace(/\s+/g, " ").trim();
            if (s.startsWith("CREATE TABLE") || s.startsWith("CREATE INDEX")) return { success: true };
            if (s.startsWith("INSERT INTO app_kv")) {
              const [ns, k, v, exp, upd] = params;
              kv.set(`${ns}::${k}`, { value: v, expires_at: exp, updated_at: upd });
              return { success: true };
            }
            if (s.startsWith("DELETE FROM app_kv")) {
              const [ns, k] = params;
              kv.delete(`${ns}::${k}`);
              return { success: true };
            }
            if (s.startsWith("INSERT INTO r2_files")) {
              const [id, owner_uid, object_key, filename, content_type, size_bytes, category, created_at] = params;
              r2Files.set(id, { id, owner_uid, object_key, filename, content_type, size_bytes, category, created_at });
              return { success: true };
            }
            if (s.startsWith("DELETE FROM r2_files")) {
              r2Files.delete(params[0]);
              return { success: true };
            }
            if (s.startsWith("INSERT INTO apk_releases")) {
              apkReleases.push({ id: params[0], version_name: params[1], object_key: params[2], size_bytes: params[3], sha256_hex: params[4] });
              return { success: true };
            }
            return { success: true };
          },
          async first() {
            const s = sql.replace(/\s+/g, " ").trim();
            if (s.includes("FROM app_kv WHERE namespace = ? AND key = ?")) {
              const [ns, k] = params;
              return kv.get(`${ns}::${k}`) || null;
            }
            if (s.includes("FROM r2_files WHERE id = ?")) {
              return r2Files.get(params[0]) || null;
            }
            return null;
          },
          async all() {
            const s = sql.replace(/\s+/g, " ").trim();
            if (s.includes("FROM app_kv")) {
              const [ns, likePattern] = params;
              const prefix = String(likePattern || "").replace(/%$/, "");
              const results = [];
              for (const [ck] of kv.entries()) {
                if (ck.startsWith(`${ns}::${prefix}`)) {
                  results.push({ key: ck.slice(ns.length + 2) });
                }
              }
              return { results };
            }
            if (s.includes("FROM r2_files WHERE owner_uid = ?")) {
              const ownerUid = params[0];
              const results = Array.from(r2Files.values()).filter((r) => r.owner_uid === ownerUid);
              return { results };
            }
            return { results: [] };
          },
        };
      },
      _stats: () => ({ kvCount: kv.size, fileCount: r2Files.size, apkReleasesCount: apkReleases.length }),
    };
  }

  // Minimal faithful R2 Bucket mock
  function createMockR2() {
    const objects = new Map();
    return {
      async put(key, body, opts = {}) {
        const bytes = body instanceof ArrayBuffer ? new Uint8Array(body) : new TextEncoder().encode(String(body));
        objects.set(key, { bytes, customMetadata: opts.customMetadata || {}, httpMetadata: opts.httpMetadata || {} });
      },
      async get(key) {
        const item = objects.get(key);
        if (!item) return null;
        return {
          body: item.bytes,
          customMetadata: item.customMetadata,
          httpMetadata: item.httpMetadata,
        };
      },
      async delete(key) {
        objects.delete(key);
      },
      _has: (key) => objects.has(key),
    };
  }

  const mockD1 = createMockD1();
  const mockR2 = createMockR2();
  const saJson = await generateTestServiceAccountJson();
  const env = {
    DB: mockD1,
    R2_BUCKET: mockR2,
    ORDER_SIGNING_SECRET: "d1_r2_test_secret_abc",
    FIREBASE_PROJECT_ID: "maaseecare",
    FIREBASE_SERVICE_ACCOUNT_JSON: saJson,
  };

  // 1. /health reports D1 mode and both D1 + R2 bound
  const health = await (await handleRequest(new Request("https://pay.maaseecare.workers.dev/health"), env)).json();
  assert.equal(health.ok, true);
  assert.equal(health.storage.mode, "D1");
  assert.equal(health.storage.d1Bound, true);
  assert.equal(health.storage.r2Bound, true);

  // 2. User registration persists cleanly into D1 (zero KV or Firestore needed)
  const regRes = await (await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        fullName: "Meena D1",
        email: "meena.d1@example.com",
        mobileNumber: "9898989898",
        dateOfBirth: "1995-03-15",
        password: "StrongPassword@D1",
      }),
    }),
    env
  )).json();
  assert.equal(regRes.ok, true);
  assert.ok(regRes.accountId.startsWith("MSC27"));
  assert.ok(mockD1._stats().kvCount > 0);

  // 3. R2 Medical Report Upload by Meena
  const meenaToken = createFakeFirebaseJwt(regRes.uid, "maaseecare", regRes.email);
  const otherToken = createFakeFirebaseJwt("uid_stranger_r2", "maaseecare", "stranger@example.com");
  const samplePdf = new TextEncoder().encode("%PDF-1.4 sample ultrasound report");
  const uploadRes = await (await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/storage/upload?filename=scan.pdf&category=ULTRASOUND", {
      method: "POST",
      headers: { Authorization: `Bearer ${meenaToken}`, "Content-Type": "application/pdf" },
      body: samplePdf,
    }),
    env
  )).json();
  assert.equal(uploadRes.ok, true);
  const fileId = uploadRes.file.id;
  assert.equal(mockD1._stats().fileCount, 1);

  // 4. Cross-user isolation: stranger CANNOT view or delete Meena's medical report (403)
  const strangerGet = await handleRequest(
    new Request(`https://pay.maaseecare.workers.dev/api/storage/file/${fileId}`, {
      headers: { Authorization: `Bearer ${otherToken}` },
    }),
    env
  );
  assert.equal(strangerGet.status, 403);

  const strangerList = await (await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/storage/files", {
      headers: { Authorization: `Bearer ${otherToken}` },
    }),
    env
  )).json();
  assert.equal(strangerList.files.length, 0);

  // 5. Owner CAN download & permanently delete (DPDP Right to Erasure removes R2 + D1)
  const ownerGet = await handleRequest(
    new Request(`https://pay.maaseecare.workers.dev/api/storage/file/${fileId}`, {
      headers: { Authorization: `Bearer ${meenaToken}` },
    }),
    env
  );
  assert.equal(ownerGet.status, 200);
  const delRes = await (await handleRequest(
    new Request(`https://pay.maaseecare.workers.dev/api/storage/file/${fileId}`, {
      method: "DELETE",
      headers: { Authorization: `Bearer ${meenaToken}` },
    }),
    env
  )).json();
  assert.equal(delRes.deleted, true);
  assert.equal(mockD1._stats().fileCount, 0);

  // 6. Admin uploads APK to R2 -> Coming Soon blocks download, LIVE streams APK binary
  const claimRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/claim", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ fullName: "Owner Admin", email: "d1owner@maaseecare.app", password: "SuperPassword@123" }),
    }),
    env
  );
  const adminToken = (await claimRes.json()).token;
  const fakeApk = new Uint8Array(256).fill(0x50);
  const apkUp = await (await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/apk/upload?version=2.1.0", {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/vnd.android.package-archive" },
      body: fakeApk,
    }),
    env
  )).json();
  assert.equal(apkUp.ok, true);
  assert.equal(apkUp.versionName, "2.1.0");
  assert.equal(mockD1._stats().apkReleasesCount, 1);

  // Default apkDownloadEnabled -> streams real APK
  const dlLive = await handleRequest(new Request("https://pay.maaseecare.workers.dev/download/maaseecare.apk"), env);
  assert.equal(dlLive.status, 200);
  assert.equal(dlLive.headers.get("Content-Type"), "application/vnd.android.package-archive");

  // Disable APK download via Admin -> Coming Soon (HTTP 503)
  await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/apk-config", {
      method: "PUT",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ apkAccess: { apkDownloadEnabled: false, comingSoonMessage: "Updating APK soon" } }),
    }),
    env
  );
  const dlSoon = await handleRequest(new Request("https://pay.maaseecare.workers.dev/download/maaseecare.apk"), env);
  assert.equal(dlSoon.status, 503);
  const soonHtml = await dlSoon.text();
  assert.ok(soonHtml.includes("Coming Soon"));
});

test("Client Reviews (1-5★ D1+R2), Founder Message, DPDP Delete & GitHub CI APK Upload Sync", async () => {
  clearEphemeralTestStore();

  function createReviewsMockD1() {
    const kv = new Map();
    const reviews = new Map();
    const apkReleases = [];
    return {
      prepare(sql) {
        let params = [];
        return {
          bind(...args) { params = args; return this; },
          async run() {
            const s = sql.replace(/\s+/g, " ").trim();
            if (s.startsWith("CREATE TABLE") || s.startsWith("CREATE INDEX")) return { success: true };
            if (s.startsWith("INSERT INTO app_kv")) {
              const [ns, k, v, exp, upd] = params;
              kv.set(`${ns}::${k}`, { value: v, expires_at: exp, updated_at: upd });
              return { success: true };
            }
            if (s.startsWith("DELETE FROM app_kv")) {
              kv.delete(`${params[0]}::${params[1]}`);
              return { success: true };
            }
            if (s.startsWith("INSERT INTO apk_releases")) {
              apkReleases.push({ id: params[0], version_name: params[1] });
              return { success: true };
            }
            if (s.startsWith("INSERT INTO reviews")) {
              const [
                id, owner_uid, display_name, district, state, journey, rating,
                problem_faced, expected_what, what_to_fix_next,
                what_worked_well, what_to_improve, how_it_helped, message,
                photo_object_key, photo_mime, photo_data_url,
                consent_public, status, featured, admin_reply, created_at, updated_at
              ] = params;
              const prev = reviews.get(id);
              if (prev) {
                reviews.set(id, { ...prev, status, featured, admin_reply, updated_at });
              } else {
                reviews.set(id, {
                  id, owner_uid, display_name, district, state, journey, rating,
                  problem_faced, expected_what, what_to_fix_next,
                  what_worked_well, what_to_improve, how_it_helped, message,
                  photo_object_key, photo_mime, photo_data_url,
                  consent_public, status, featured, admin_reply, created_at, updated_at,
                });
              }
              return { success: true };
            }
            if (s.startsWith("DELETE FROM reviews")) {
              reviews.delete(params[0]);
              return { success: true };
            }
            return { success: true };
          },
          async first() {
            const s = sql.replace(/\s+/g, " ").trim();
            if (s.includes("FROM app_kv WHERE namespace = ? AND key = ?")) {
              return kv.get(`${params[0]}::${params[1]}`) || null;
            }
            if (s.includes("FROM reviews WHERE id = ?")) {
              return reviews.get(params[0]) || null;
            }
            return null;
          },
          async all() {
            const s = sql.replace(/\s+/g, " ").trim();
            if (s.includes("FROM reviews")) {
              return { results: Array.from(reviews.values()) };
            }
            return { results: [] };
          },
        };
      },
      _reviewCount: () => reviews.size,
      _apkCount: () => apkReleases.length,
    };
  }

  function createMockR2() {
    const objects = new Map();
    return {
      async put(key, body, opts = {}) {
        const bytes = body instanceof ArrayBuffer ? new Uint8Array(body) : body instanceof Uint8Array ? body : new TextEncoder().encode(String(body));
        objects.set(key, { bytes, customMetadata: opts.customMetadata || {}, httpMetadata: opts.httpMetadata || {} });
      },
      async get(key) {
        const item = objects.get(key);
        if (!item) return null;
        return { body: item.bytes, customMetadata: item.customMetadata, httpMetadata: item.httpMetadata };
      },
      async delete(key) { objects.delete(key); },
      _has: (key) => objects.has(key),
    };
  }

  const mockD1 = createReviewsMockD1();
  const mockR2 = createMockR2();
  const saJson = await generateTestServiceAccountJson();
  const env = {
    DB: mockD1,
    R2_BUCKET: mockR2,
    ORDER_SIGNING_SECRET: "reviews_test_secret_987",
    APK_UPLOAD_SHARED_SECRET: "ci_apk_shared_secret_xyz",
    FIREBASE_PROJECT_ID: "maaseecare",
    FIREBASE_SERVICE_ACCOUNT_JSON: saJson,
  };

  const userToken = createFakeFirebaseJwt("uid_rev_mama", "maaseecare", "secret.email@example.com");

  // 1. 1★ feedback missing reason is rejected with 400
  const bad1 = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/reviews/submit", {
      method: "POST",
      headers: { Authorization: `Bearer ${userToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ rating: 1, displayName: "Asha", district: "Indore", state: "MP" }),
    }),
    env
  );
  assert.equal(bad1.status, 400);

  // 2. Valid 1★ critical feedback saves problem + expected + fix
  const ok1 = await (await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/reviews/submit", {
      method: "POST",
      headers: { Authorization: `Bearer ${userToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        rating: 1,
        displayName: "Asha Devi",
        district: "Indore",
        state: "MP",
        journey: "PREGNANT",
        problemFaced: "Voice mic paused twice",
        expectedWhat: "Smooth Hindi voice replies",
        whatToFixNext: "Fix mic timeout",
        consentPublic: true,
      }),
    }),
    env
  )).json();
  assert.equal(ok1.ok, true);
  assert.equal(ok1.publishedOnWebsite, true);

  // 3. Valid 5★ review WITH photo stored in R2
  const tinyPngB64 = btoa("fakepngbytes123456");
  const ok5 = await (await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/reviews/submit", {
      method: "POST",
      headers: { Authorization: `Bearer ${userToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        rating: 5,
        displayName: "Priya Sharma",
        district: "Jaipur",
        state: "Rajasthan",
        journey: "POSTPARTUM",
        whatWorkedWell: "Daily baby tracker & Hindi voice",
        howItHelped: "Reminded me of vaccines on time",
        message: "Every mother should try this!",
        consentPublic: true,
        photoBase64: tinyPngB64,
        photoMimeType: "image/png",
      }),
    }),
    env
  )).json();
  assert.equal(ok5.ok, true);
  assert.ok(ok5.review.photoUrl.includes("/api/reviews/photo/"));

  // 4. Public feed displays both reviews with ZERO email/phone/UID leaked
  const pubFeed = await (await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/reviews/public"), env)).json();
  assert.equal(pubFeed.ok, true);
  assert.equal(pubFeed.summary.totalCount, 2);
  assert.equal(pubFeed.summary.avgRating, 3);
  const pubJsonStr = JSON.stringify(pubFeed.reviews);
  assert.ok(!pubJsonStr.includes("secret.email@example.com"));
  assert.ok(!pubJsonStr.includes("uid_rev_mama"));
  assert.ok(pubJsonStr.includes("Jaipur"));
  assert.ok(pubJsonStr.includes("Rajasthan"));

  // Photo streams publicly with nosniff header
  const photoResp = await handleRequest(new Request(ok5.review.photoUrl), env);
  assert.equal(photoResp.status, 200);
  assert.equal(photoResp.headers.get("X-Content-Type-Options"), "nosniff");

  // 5. Admin updates Founder message + uploads photo to R2 + deletes 1★ review (DPDP erasure)
  const adminToken = (await (await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/claim", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ fullName: "Owner Admin", email: "revowner@maaseecare.app", password: "SuperPassword@123" }),
    }),
    env
  )).json()).token;

  const fUpdate = await (await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/founder-message", {
      method: "PUT",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ name: "Dr. Verma", title: "Founder & CEO", message: "Aap sabka vishwas hamari taqat hai!" }),
    }),
    env
  )).json();
  assert.equal(fUpdate.ok, true);
  assert.equal(fUpdate.founder.message, "Aap sabka vishwas hamari taqat hai!");

  const fPhoto = await (await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/founder-message/photo", {
      method: "POST",
      headers: { Authorization: `Bearer ${adminToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ photoBase64: tinyPngB64, mimeType: "image/png" }),
    }),
    env
  )).json();
  assert.equal(fPhoto.ok, true);
  assert.ok(fPhoto.founder.photoUrl.includes("/api/reviews/photo/founder"));

  // Delete 5★ review -> deletes D1 row AND R2 photo
  const delRev = await (await handleRequest(
    new Request(`https://pay.maaseecare.workers.dev/api/admin/reviews/${ok5.review.id}`, {
      method: "DELETE",
      headers: { Authorization: `Bearer ${adminToken}` },
    }),
    env
  )).json();
  assert.equal(delRev.deleted, true);
  assert.equal(mockD1._reviewCount(), 1);
  assert.equal(mockR2._has(`reviews/${ok5.review.id}.png`), false);

  // 6. GitHub CI APK upload via X-Deploy-Upload-Secret (rejects wrong secret, accepts right secret & syncs apkAccess)
  const fakeApk = new Uint8Array(256).fill(0x50);
  const badCi = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/apk/upload?version=3.0.0", {
      method: "POST",
      headers: { "X-Deploy-Upload-Secret": "wrong_secret", "Content-Type": "application/vnd.android.package-archive" },
      body: fakeApk,
    }),
    env
  );
  assert.equal(badCi.status, 401);

  const okCi = await (await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/apk/upload?version=3.0.0", {
      method: "POST",
      headers: { "X-Deploy-Upload-Secret": "ci_apk_shared_secret_xyz", "Content-Type": "application/vnd.android.package-archive" },
      body: fakeApk,
    }),
    env
  )).json();
  assert.equal(okCi.ok, true);
  assert.equal(okCi.uploadedBy, "github-actions-ci");
  assert.equal(okCi.versionName, "3.0.0");

  // /api/admin/deploy/status reflects latest APK release + bindings
  const depStatus = await (await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/deploy/status", {
      headers: { Authorization: `Bearer ${adminToken}` },
    }),
    env
  )).json();
  assert.equal(depStatus.ok, true);
  assert.equal(depStatus.r2Bound, true);
  assert.equal(depStatus.d1Bound, true);
  assert.equal(depStatus.uploadSecretReady, true);
  assert.equal(depStatus.latestApk.versionName, "3.0.0");
});

test("Admin/Staff Login with Google (RS256 JWKS verification, RBAC allowlist) & 10s Sudden Burst Flood Shield", async () => {
  clearEphemeralTestStore();

  // Generate real RSA-2048 keypair for offline Google OAuth JWKS verification
  const kp = await crypto.subtle.generateKey(
    { name: "RSASSA-PKCS1-v1_5", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
    true,
    ["sign", "verify"]
  );
  const pubJwk = await crypto.subtle.exportKey("jwk", kp.publicKey);
  pubJwk.kid = "google-test-kid-1";
  pubJwk.use = "sig";
  pubJwk.alg = "RS256";

  const b64u = (buf) => Buffer.from(buf).toString("base64").replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
  async function signGoogleJwt(claims, kid = "google-test-kid-1") {
    const hdr = b64u(JSON.stringify({ alg: "RS256", typ: "JWT", kid }));
    const pay = b64u(JSON.stringify(claims));
    const sig = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", kp.privateKey, new TextEncoder().encode(`${hdr}.${pay}`));
    return `${hdr}.${pay}.${b64u(sig)}`;
  }

  const clientId = "1234567890-maaseecare.apps.googleusercontent.com";
  const env = {
    ADMIN_PASSCODE: "MSC_ADMIN_PASS_2027",
    ADMIN_SESSION_SECRET: "admin_google_sec_2027",
    ADMIN_EMAIL: "drvermasingod@gmail.com",
    GOOGLE_CLIENT_ID: clientId,
    GOOGLE_JWKS_JSON: JSON.stringify({ keys: [pubJwk] }),
    ALLOW_TEST_ADMIN_LOGIN: "true",
  };

  // 1. /api/admin/auth/status exposes public googleClientId + shield flags
  const stRes = await (await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/admin/auth/status"), env)).json();
  assert.equal(stRes.googleLoginEnabled, true);
  assert.equal(stRes.googleClientId, clientId);
  assert.equal(stRes.cloudflareLoginProtectionEnabled, false);
  assert.equal(stRes.cloudflareShieldActive, false);
  assert.equal(stRes.burstProtectionActive, true);

  // 2. Authorized ADMIN_EMAIL succeeds with valid RS256 Google ID Token
  const nowSec = Math.floor(Date.now() / 1000);
  const okTok = await signGoogleJwt({
    iss: "https://accounts.google.com",
    aud: clientId,
    sub: "g_sub_founder",
    email: "drvermasingod@gmail.com",
    email_verified: true,
    name: "D.R. Verma",
    iat: nowSec,
    exp: nowSec + 3600,
  });
  const okRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.20.30.1" },
      body: JSON.stringify({ credential: okTok }),
    }),
    env
  );
  assert.equal(okRes.status, 200);
  const okJson = await okRes.json();
  assert.equal(okJson.ok, true);
  assert.equal(okJson.staff.role, "SUPER_ADMIN");
  assert.equal(okJson.staff.email, "drvermasingod@gmail.com");
  assert.ok(okJson.token);

  // 2b. CRITICAL REGRESSION CHECK: follow-up authenticated Admin Portal API calls must succeed with GOOGLE_SUPER_ADMIN token!
  const meRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/me", {
      headers: { Authorization: `Bearer ${okJson.token}`, "CF-Connecting-IP": "10.20.30.1" },
    }),
    env
  );
  assert.equal(meRes.status, 200);
  const meJson = await meRes.json();
  assert.equal(meJson.staff.role, "SUPER_ADMIN");
  assert.equal(meJson.staff.email, "drvermasingod@gmail.com");

  const analyticsRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/analytics", {
      headers: { Authorization: `Bearer ${okJson.token}`, "CF-Connecting-IP": "10.20.30.1" },
    }),
    env
  );
  assert.equal(analyticsRes.status, 200);

  // 3. Unauthorized random Google user is blocked (403)
  const strangerTok = await signGoogleJwt({
    iss: "https://accounts.google.com",
    aud: clientId,
    sub: "g_sub_stranger",
    email: "randomhacker@gmail.com",
    email_verified: true,
    name: "Stranger",
    iat: nowSec,
    exp: nowSec + 3600,
  });
  const strangerRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.20.30.2" },
      body: JSON.stringify({ credential: strangerTok }),
    }),
    env
  );
  assert.equal(strangerRes.status, 403);

  // 4. Wrong audience & unverified email tokens are rejected (401)
  const wrongAudTok = await signGoogleJwt({
    iss: "https://accounts.google.com",
    aud: "other-app.apps.googleusercontent.com",
    email: "drvermasingod@gmail.com",
    email_verified: true,
    iat: nowSec,
    exp: nowSec + 3600,
  });
  const wrongAudRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.20.30.3" },
      body: JSON.stringify({ credential: wrongAudTok }),
    }),
    env
  );
  assert.equal(wrongAudRes.status, 401);

  const unverifiedTok = await signGoogleJwt({
    iss: "https://accounts.google.com",
    aud: clientId,
    email: "drvermasingod@gmail.com",
    email_verified: false,
    iat: nowSec,
    exp: nowSec + 3600,
  });
  const unverifiedRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.20.30.4" },
      body: JSON.stringify({ credential: unverifiedTok }),
    }),
    env
  );
  assert.equal(unverifiedRes.status, 401);

  // 4b. Changing ADMIN_EMAIL immediately revokes previously issued GOOGLE_SUPER_ADMIN token
  const revokedRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/me", {
      headers: { Authorization: `Bearer ${okJson.token}`, "CF-Connecting-IP": "10.20.30.1" },
    }),
    { ...env, ADMIN_EMAIL: "other-owner@gmail.com" }
  );
  assert.equal(revokedRes.status, 403);

  // 5. Sudden burst attack (>12 AUTH reqs in 10s from one IP) auto-triggers 429 BURST_ATTACK_BLOCKED + IP ban
  let hitBurst = false;
  for (let i = 0; i < 15; i += 1) {
    const r = await rawHandleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.77" },
        body: JSON.stringify({ email: "bot@evil.test", password: "guess" }),
      }),
      env
    );
    if (r.status === 429) {
      const j = await r.json();
      assert.equal(j.errorCode, "BURST_ATTACK_BLOCKED");
      hitBurst = true;
      break;
    }
  }
  assert.equal(hitBurst, true);

  // Next request from that banned IP is blocked immediately at WAF gate (403)
  const postBanRes = await handleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/status", {
      headers: { "CF-Connecting-IP": "198.51.100.77" },
    }),
    env
  );
  assert.equal(postBanRes.status, 403);
});

test("Cross-origin Pages -> Worker CORS allowlist, OPTIONS preflight & CSP connect-src allow live API", async () => {
  const envNoOrigins = {
    ADMIN_PASSCODE: "MSC_ADMIN_PASS_2027",
    ADMIN_SESSION_SECRET: "admin_cors_sec_2027",
  };
  const preflight = await handleRequest(
    new Request("https://maaseecare-payment-gateway.drvermasingod.workers.dev/api/admin/auth/status", {
      method: "OPTIONS",
      headers: {
        Origin: "https://maaseecare-new.pages.dev",
        "Access-Control-Request-Method": "GET",
      },
    }),
    envNoOrigins
  );
  assert.equal(preflight.status, 204);
  assert.equal(preflight.headers.get("Access-Control-Allow-Origin"), "https://maaseecare-new.pages.dev");
  assert.equal(preflight.headers.get("Access-Control-Max-Age"), "86400");

  const statusRes = await handleRequest(
    new Request("https://maaseecare-payment-gateway.drvermasingod.workers.dev/api/admin/auth/status", {
      headers: { Origin: "https://maaseecare-new.pages.dev" },
    }),
    envNoOrigins
  );
  assert.equal(statusRes.status, 200);
  assert.equal(statusRes.headers.get("Access-Control-Allow-Origin"), "https://maaseecare-new.pages.dev");

  const blockedOrigin = await handleRequest(
    new Request("https://maaseecare-payment-gateway.drvermasingod.workers.dev/api/admin/auth/status", {
      headers: { Origin: "https://evil-attacker.example" },
    }),
    envNoOrigins
  );
  assert.equal(blockedOrigin.headers.get("Access-Control-Allow-Origin"), null);

  const htmlCheck = await handleRequest(
    new Request("https://maaseecare-payment-gateway.drvermasingod.workers.dev/reset-password?token=abc"),
    envNoOrigins
  );
  assert.ok(htmlCheck.headers.get("Content-Security-Policy"));
});

test("Cloudflare Edge Shield & 2-Step Google Login: fail-closed, honeypot, replay, too-fast bot, and instant spam logout", async () => {
  clearEphemeralTestStore();
  const kp = await crypto.subtle.generateKey(
    { name: "RSASSA-PKCS1-v1_5", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
    true,
    ["sign", "verify"]
  );
  const pubJwk = await crypto.subtle.exportKey("jwk", kp.publicKey);
  pubJwk.kid = "test-gkey-2step";
  pubJwk.alg = "RS256";
  pubJwk.use = "sig";

  const signGoogleJwt = async (payload) => {
    const b64u = (str) => btoa(str).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
    const h = b64u(JSON.stringify({ alg: "RS256", typ: "JWT", kid: "test-gkey-2step" }));
    const p = b64u(JSON.stringify(payload));
    const sig = new Uint8Array(
      await crypto.subtle.sign("RSASSA-PKCS1-v1_5", kp.privateKey, new TextEncoder().encode(`${h}.${p}`))
    );
    let bin = "";
    for (let i = 0; i < sig.byteLength; i += 1) bin += String.fromCharCode(sig[i]);
    return `${h}.${p}.${b64u(bin)}`;
  };

  const clientId = "1234567890-maaseecare.apps.googleusercontent.com";
  const strictEnv = {
    STRICT_SHIELD_TEST: "true",
    CLOUDFLARE_LOGIN_PROTECTION: "true",
    ADMIN_PASSCODE: "MSC_ADMIN_PASS_2027",
    ADMIN_SESSION_SECRET: "admin_2step_sec_2027",
    ADMIN_EMAIL: "drvermasingod@gmail.com",
    GOOGLE_CLIENT_ID: clientId,
    GOOGLE_JWKS_JSON: JSON.stringify({ keys: [pubJwk] }),
  };

  // 1. Password login WITHOUT Cloudflare challenge is strictly blocked (403)
  const noShieldRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.30.0.1" },
      body: JSON.stringify({ email: "drvermasingod@gmail.com", password: "MSC_ADMIN_PASS_2027" }),
    }),
    strictEnv
  );
  assert.equal(noShieldRes.status, 403);
  const noShieldJson = await noShieldRes.json();
  assert.equal(noShieldJson.spamDetected, true);

  // 2. Honeypot trap filled -> blocked as spam bot (403)
  const honeyRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.30.0.2" },
      body: JSON.stringify({ email: "drvermasingod@gmail.com", password: "MSC_ADMIN_PASS_2027", companyTrap: "https://spam.bot" }),
    }),
    strictEnv
  );
  assert.equal(honeyRes.status, 403);

  // 3. Too-fast automated bot submission (<600ms) is rejected as spam
  const fastCRes = await (await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/challenge", { headers: { "CF-Connecting-IP": "10.30.0.3" } }),
    strictEnv
  )).json();
  const fastMatch = String(fastCRes.question).match(/(\d+)\s*\+\s*(\d+)/);
  const fastAns = String(Number(fastMatch[1]) + Number(fastMatch[2]));
  const tooFastRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.30.0.3" },
      body: JSON.stringify({
        email: "drvermasingod@gmail.com",
        password: "MSC_ADMIN_PASS_2027",
        edgeChallengeToken: fastCRes.challengeToken,
        edgeChallengeAnswer: fastAns,
        edgeChallengeChecked: true,
      }),
    }),
    strictEnv
  );
  assert.equal(tooFastRes.status, 403);

  // 4. Real human (after waiting) succeeds with valid challenge; replaying same challenge fails!
  const humanEnv = { ...strictEnv, MIN_CHALLENGE_DELAY_MS: "0" };
  const solved = await solveEdgeChallenge(humanEnv, "10.30.0.4");
  const okPassRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.30.0.4" },
      body: JSON.stringify({ email: "drvermasingod@gmail.com", password: "MSC_ADMIN_PASS_2027", ...solved }),
    }),
    humanEnv
  );
  assert.equal(okPassRes.status, 200);
  const replayRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.30.0.4" },
      body: JSON.stringify({ email: "drvermasingod@gmail.com", password: "MSC_ADMIN_PASS_2027", ...solved }),
    }),
    humanEnv
  );
  assert.equal(replayRes.status, 403);

  // 5. 2-STEP GOOGLE LOGIN — Step 1 verifies Gmail ONLY (NO session token issued!)
  const nowSec = Math.floor(Date.now() / 1000);
  const gTok = await signGoogleJwt({
    iss: "https://accounts.google.com",
    aud: clientId,
    sub: "g_sub_2step",
    email: "drvermasingod@gmail.com",
    email_verified: true,
    name: "D.R. Verma",
    iat: nowSec,
    exp: nowSec + 3600,
  });
  const preRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google/precheck", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.30.0.5" },
      body: JSON.stringify({ credential: gTok }),
    }),
    humanEnv
  );
  assert.equal(preRes.status, 200);
  const preJson = await preRes.json();
  assert.equal(preJson.step, "CLOUDFLARE_VERIFY_REQUIRED");
  assert.equal(preJson.token, undefined);
  assert.ok(preJson.pendingGoogleToken);
  assert.equal(preJson.verifiedUser.email, "drvermasingod@gmail.com");

  // 5a. If Cloudflare check fails (wrong answer / spam) -> IMMEDIATE forceLogout & precheck burned!
  const spamComplete = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google/complete", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.30.0.5" },
      body: JSON.stringify({
        pendingGoogleToken: preJson.pendingGoogleToken,
        edgeChallengeToken: preJson.challenge.challengeToken,
        edgeChallengeAnswer: "999",
        edgeChallengeChecked: true,
      }),
    }),
    humanEnv
  );
  assert.equal(spamComplete.status, 403);
  const spamJson = await spamComplete.json();
  assert.equal(spamJson.forceLogout, true);
  assert.equal(spamJson.spamDetected, true);

  // Trying to reuse the burned pendingGoogleToken is immediately rejected (401)
  const reusePre = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google/complete", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.30.0.5" },
      body: JSON.stringify({
        pendingGoogleToken: preJson.pendingGoogleToken,
        ...(await solveEdgeChallenge(humanEnv, "10.30.0.5")),
      }),
    }),
    humanEnv
  );
  assert.equal(reusePre.status, 401);

  // 5b. Clean 2-Step Google Login: precheck -> solve Cloudflare -> real SUPER_ADMIN token issued!
  const preRes2 = await (await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google/precheck", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.30.0.6" },
      body: JSON.stringify({ credential: gTok }),
    }),
    humanEnv
  )).json();
  const pm = String(preRes2.challenge.question).match(/(\d+)\s*\+\s*(\d+)/);
  const okComplete = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google/complete", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.30.0.6" },
      body: JSON.stringify({
        pendingGoogleToken: preRes2.pendingGoogleToken,
        edgeChallengeToken: preRes2.challenge.challengeToken,
        edgeChallengeAnswer: String(Number(pm[1]) + Number(pm[2])),
        edgeChallengeChecked: true,
      }),
    }),
    humanEnv
  );
  assert.equal(okComplete.status, 200);
  const okCompleteJson = await okComplete.json();
  assert.equal(okCompleteJson.staff.role, "SUPER_ADMIN");
  assert.equal(okCompleteJson.verifiedBy, "EDGE_SHIELD");
  assert.ok(okCompleteJson.token);

  // 6. 3 failed spam checks from same IP auto-ban that IP (403 on next request at WAF gate)
  for (let i = 0; i < 3; i += 1) {
    await rawHandleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.88" },
        body: JSON.stringify({ email: "bot@evil.test", password: "x", companyTrap: "spam" }),
      }),
      humanEnv
    );
  }
  const bannedCheck = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/status", {
      headers: { "CF-Connecting-IP": "198.51.100.88" },
    }),
    humanEnv
  );
  assert.equal(bannedCheck.status, 403);
});

test("Cross-isolate Cloudflare routing & mobile CGNAT IP switch never falsely time out 2-step Google login", async () => {
  clearEphemeralTestStore();
  const kp = await crypto.subtle.generateKey(
    { name: "RSASSA-PKCS1-v1_5", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
    true,
    ["sign", "verify"]
  );
  const pubJwk = await crypto.subtle.exportKey("jwk", kp.publicKey);
  pubJwk.kid = "test-gkey-iso";
  pubJwk.alg = "RS256";
  pubJwk.use = "sig";

  const signGoogleJwt = async (payload) => {
    const b64u = (str) => btoa(str).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
    const h = b64u(JSON.stringify({ alg: "RS256", typ: "JWT", kid: "test-gkey-iso" }));
    const p = b64u(JSON.stringify(payload));
    const sig = new Uint8Array(
      await crypto.subtle.sign("RSASSA-PKCS1-v1_5", kp.privateKey, new TextEncoder().encode(`${h}.${p}`))
    );
    let bin = "";
    for (let i = 0; i < sig.byteLength; i += 1) bin += String.fromCharCode(sig[i]);
    return `${h}.${p}.${b64u(bin)}`;
  };

  const clientId = "1234567890-maaseecare.apps.googleusercontent.com";
  const env = {
    STRICT_SHIELD_TEST: "true",
    CLOUDFLARE_LOGIN_PROTECTION: "true",
    ADMIN_PASSCODE: "MSC_ADMIN_PASS_2027",
    ADMIN_SESSION_SECRET: "shared_edge_secret_2027_32chars",
    ADMIN_EMAIL: "drvermasingod@gmail.com",
    GOOGLE_CLIENT_ID: clientId,
    GOOGLE_JWKS_JSON: JSON.stringify({ keys: [pubJwk] }),
    MIN_CHALLENGE_DELAY_MS: "0",
  };
  const nowSec = Math.floor(Date.now() / 1000);
  const gTok = await signGoogleJwt({
    iss: "https://accounts.google.com",
    aud: clientId,
    sub: "g_sub_iso",
    email: "drvermasingod@gmail.com",
    email_verified: true,
    name: "D.R. Verma",
    iat: nowSec,
    exp: nowSec + 3600,
  });

  // Isolate A: Step 1 Google precheck on Jio IPv4
  const pre = await (await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google/precheck", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "CF-Connecting-IP": "49.36.120.11",
        "CF-IPCountry": "IN",
        "User-Agent": "Mozilla/5.0 Chrome/131.0",
      },
      body: JSON.stringify({ credential: gTok }),
    }),
    env
  )).json();
  assert.equal(pre.ok, true);

  // Simulate Cloudflare routing Step 2 to a brand-new stateless Isolate B (empty RAM) + IPv6 carrier switch!
  clearEphemeralTestStore();
  const m = String(pre.challenge.question).match(/(\d+)\s*\+\s*(\d+)/);
  const ans = String(Number(m[1]) + Number(m[2]));

  // Wrong answer on Isolate B is still rejected!
  const wrongRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google/complete", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "CF-Connecting-IP": "2409:4052:2e01::44",
        "CF-IPCountry": "IN",
        "User-Agent": "Mozilla/5.0 Chrome/131.0",
      },
      body: JSON.stringify({
        pendingGoogleToken: pre.pendingGoogleToken,
        edgeChallengeToken: pre.challenge.challengeToken,
        edgeChallengeAnswer: "999",
        edgeChallengeChecked: true,
      }),
    }),
    env
  );
  assert.equal(wrongRes.status, 403);

  // Retry cleanly with right answer on a fresh Step 1 -> Isolate B -> succeeds with SUPER_ADMIN token!
  const pre2 = await (await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google/precheck", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "CF-Connecting-IP": "49.36.120.11",
        "CF-IPCountry": "IN",
        "User-Agent": "Mozilla/5.0 Chrome/131.0",
      },
      body: JSON.stringify({ credential: gTok }),
    }),
    env
  )).json();
  clearEphemeralTestStore();
  const m2 = String(pre2.challenge.question).match(/(\d+)\s*\+\s*(\d+)/);
  const okRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google/complete", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "CF-Connecting-IP": "2409:4052:2e01::44",
        "CF-IPCountry": "IN",
        "User-Agent": "Mozilla/5.0 Chrome/131.0",
      },
      body: JSON.stringify({
        pendingGoogleToken: pre2.pendingGoogleToken,
        edgeChallengeToken: pre2.challenge.challengeToken,
        edgeChallengeAnswer: String(Number(m2[1]) + Number(m2[2])),
        edgeChallengeChecked: true,
      }),
    }),
    env
  );
  assert.equal(okRes.status, 200);
  const okJson = await okRes.json();
  assert.equal(okJson.staff.role, "SUPER_ADMIN");
  assert.ok(okJson.token);
});

test("Cloudflare Login Protection ON/OFF toggle: defaults OFF for direct Admin & Google login, enforces full shield when toggled ON", async () => {
  clearEphemeralTestStore();
  const kp = await crypto.subtle.generateKey(
    { name: "RSASSA-PKCS1-v1_5", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
    true,
    ["sign", "verify"]
  );
  const pubJwk = await crypto.subtle.exportKey("jwk", kp.publicKey);
  pubJwk.kid = "test-gkey-toggle";
  pubJwk.alg = "RS256";
  pubJwk.use = "sig";

  const signGoogleJwt = async (payload) => {
    const b64u = (str) => btoa(str).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
    const h = b64u(JSON.stringify({ alg: "RS256", typ: "JWT", kid: "test-gkey-toggle" }));
    const p = b64u(JSON.stringify(payload));
    const sig = new Uint8Array(
      await crypto.subtle.sign("RSASSA-PKCS1-v1_5", kp.privateKey, new TextEncoder().encode(`${h}.${p}`))
    );
    let bin = "";
    for (let i = 0; i < sig.byteLength; i += 1) bin += String.fromCharCode(sig[i]);
    return `${h}.${p}.${b64u(bin)}`;
  };

  const clientId = "1234567890-maaseecare.apps.googleusercontent.com";
  const env = {
    STRICT_SHIELD_TEST: "true",
    ADMIN_PASSCODE: "MSC_ADMIN_PASS_2027",
    ADMIN_SESSION_SECRET: "toggle_edge_secret_2027_32chars",
    ADMIN_EMAIL: "drvermasingod@gmail.com",
    GOOGLE_CLIENT_ID: clientId,
    GOOGLE_JWKS_JSON: JSON.stringify({ keys: [pubJwk] }),
    MIN_CHALLENGE_DELAY_MS: "0",
  };
  const nowSec = Math.floor(Date.now() / 1000);
  const gTok = await signGoogleJwt({
    iss: "https://accounts.google.com",
    aud: clientId,
    sub: "g_sub_toggle",
    email: "drvermasingod@gmail.com",
    email_verified: true,
    name: "D.R. Verma",
    iat: nowSec,
    exp: nowSec + 3600,
  });

  // 1. Default status is OFF so Admin ID login works directly without challenge timeouts
  const statusOff = await (await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/status", { headers: { "CF-Connecting-IP": "10.40.0.1" } }),
    env
  )).json();
  assert.equal(statusOff.cloudflareLoginProtectionEnabled, false);
  assert.equal(statusOff.securityMode, "OFF");

  // 2. Direct password login succeeds with NO challenge when OFF
  const directPassRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.40.0.1" },
      body: JSON.stringify({ email: "drvermasingod@gmail.com", password: "MSC_ADMIN_PASS_2027" }),
    }),
    env
  );
  assert.equal(directPassRes.status, 200);
  const directPassJson = await directPassRes.json();
  assert.ok(directPassJson.token);
  const adminToken = directPassJson.token;

  // 3. Direct Google Sign-In succeeds in 1 step when OFF (returns AUTHENTICATED + SUPER_ADMIN token)
  const directGoogleRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google/precheck", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.40.0.2" },
      body: JSON.stringify({ credential: gTok }),
    }),
    env
  );
  assert.equal(directGoogleRes.status, 200);
  const directGoogleJson = await directGoogleRes.json();
  assert.equal(directGoogleJson.step, "AUTHENTICATED");
  assert.equal(directGoogleJson.loginProtectionEnabled, false);
  assert.equal(directGoogleJson.staff.role, "SUPER_ADMIN");
  assert.ok(directGoogleJson.token);

  // 4. Honeypot spam bot is STILL blocked even while Login Protection toggle is OFF
  const honeyWhileOff = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.40.0.3" },
      body: JSON.stringify({ email: "drvermasingod@gmail.com", password: "MSC_ADMIN_PASS_2027", companyTrap: "https://bot.test" }),
    }),
    env
  );
  assert.equal(honeyWhileOff.status, 403);

  // 5. Admin flips Cloudflare Login Protection ON inside Admin Portal
  const toggleOnRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/security/policy", {
      method: "PUT",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${adminToken}`,
        "CF-Connecting-IP": "10.40.0.1",
      },
      body: JSON.stringify({ loginProtectionEnabled: true }),
    }),
    env
  );
  assert.equal(toggleOnRes.status, 200);
  const toggleOnJson = await toggleOnRes.json();
  assert.equal(toggleOnJson.policy.loginProtectionEnabled, true);

  // Status immediately reflects ON
  const statusOn = await (await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/status", { headers: { "CF-Connecting-IP": "10.40.0.1" } }),
    env
  )).json();
  assert.equal(statusOn.cloudflareLoginProtectionEnabled, true);
  assert.equal(statusOn.securityMode, "EDGE_SHIELD");

  // Password login without challenge is now strictly blocked (403)
  const blockedPass = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.40.0.4" },
      body: JSON.stringify({ email: "drvermasingod@gmail.com", password: "MSC_ADMIN_PASS_2027" }),
    }),
    env
  );
  assert.equal(blockedPass.status, 403);

  // Google precheck now strictly enforces Step 2 (no token yet)
  const preOn = await (await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/google/precheck", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.40.0.5" },
      body: JSON.stringify({ credential: gTok }),
    }),
    env
  )).json();
  assert.equal(preOn.step, "CLOUDFLARE_VERIFY_REQUIRED");
  assert.equal(preOn.token, undefined);

  // 6. Admin flips Cloudflare Login Protection back OFF -> direct login works again immediately
  const toggleOffRes = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/security/policy", {
      method: "PUT",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${adminToken}`,
        "CF-Connecting-IP": "10.40.0.1",
      },
      body: JSON.stringify({ loginProtectionEnabled: false }),
    }),
    env
  );
  assert.equal(toggleOffRes.status, 200);
  assert.equal((await toggleOffRes.json()).policy.loginProtectionEnabled, false);

  const directPassAgain = await rawHandleRequest(
    new Request("https://pay.maaseecare.workers.dev/api/admin/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.40.0.6" },
      body: JSON.stringify({ email: "drvermasingod@gmail.com", password: "MSC_ADMIN_PASS_2027" }),
    }),
    env
  );
  assert.equal(directPassAgain.status, 200);
});










class FakeClientD1 {
  constructor() {
    this.profiles = new Map();
    this.userData = new Map();
  }

  prepare(sql) {
    let params = [];
    const statement = sql.trimStart();
    const db = this;
    return {
      bind(...values) { params = values; return this; },
      async run() {
        if (statement.startsWith("INSERT INTO profiles")) {
          const [uid, email, displayName, phone, journey, profileJson, createdAt, updatedAt] = params;
          const previous = db.profiles.get(uid);
          db.profiles.set(uid, {
            user_id: uid, email, display_name: displayName, phone, journey,
            profile_json: profileJson, created_at: previous?.created_at || createdAt, updated_at: updatedAt,
          });
        } else if (statement.startsWith("INSERT INTO user_data")) {
          const [uid, itemId, payload, updatedAt] = params;
          db.userData.set(`${uid}:journey_profiles:${itemId}`, { user_id: uid, item_id: itemId, payload, updated_at: updatedAt });
        } else if (statement.startsWith("UPDATE profiles SET profile_json")) {
          const [profileJson, updatedAt, uid] = params;
          const row = db.profiles.get(uid);
          if (row) { row.profile_json = profileJson; row.updated_at = updatedAt; }
        } else if (statement.startsWith("INSERT INTO audit_events")) {
          return { success: true };
        } else if (statement.startsWith("UPDATE user_data SET payload")) {
          const [payload, updatedAt, uid, itemId] = params;
          const row = db.userData.get(`${uid}:journey_profiles:${itemId}`);
          if (row) { row.payload = payload; row.updated_at = updatedAt; }
        } else if (statement.startsWith("UPDATE profiles SET email")) {
          const [email, displayName, phone, journey, profileJson, updatedAt, uid] = params;
          const row = db.profiles.get(uid);
          if (row) Object.assign(row, { email, display_name: displayName, phone, journey, profile_json: profileJson, updated_at: updatedAt });
        }
        return { success: true };
      },
      async first() {
        if (sql.includes("FROM profiles WHERE user_id")) return db.profiles.get(params[0]) || null;
        if (sql.includes("FROM user_data") && sql.includes("item_id = ?")) {
          return db.userData.get(`${params[0]}:journey_profiles:${params[1]}`) || null;
        }
        return null;
      },
      async all() {
        if (sql.includes("FROM user_data") && sql.includes("resource = 'journey_profiles'")) {
          return { results: [...db.userData.values()].filter(row => row.user_id === params[0]) };
        }
        return { results: [] };
      },
    };
  }

  async batch(statements) {
    for (const statement of statements) await statement.run();
    return [];
  }
}

test("D1 onboarding saves all four journeys and confirms completion only after both records exist", async () => {
  for (const [code, dbJourney] of [["PREGNANT", "pregnant"], ["CONCEIVE", "trying"], ["IVF_IUI", "ivf"], ["POSTPARTUM", "postpartum"]]) {
    const db = new FakeClientD1();
    const kv = new Map();
    const env = {
      DB: db,
      FIREBASE_PROJECT_ID: "maaseecare",
      AUTH_KV: {
        async get(key) { return kv.get(key) || null; },
        async put(key, value) { kv.set(key, String(value)); },
        async delete(key) { kv.delete(key); },
      },
    };
    const uid = `uid_${code.toLowerCase()}`;
    const token = createFakeFirebaseJwt(uid, "maaseecare", "mother@example.com");
    const postpartum = code === "POSTPARTUM";
    const profile = { fullName: "Test Mother", email: "mother@example.com", mobileNumber: "9876543210", activeJourney: code };
    const journeyProfile = {
      journeyType: code,
      status: "ACTIVE",
      deliveryDate: postpartum ? "2026-12-15" : "",
      deliveryType: postpartum ? "C-section" : "",
      babyBirthWeightKg: postpartum ? "3.40" : "",
      babyCurrentWeightKg: postpartum ? "3.40" : "",
      bloodGroup: postpartum ? "B+" : "",
      medicalConditions: postpartum ? "Na" : "",
      allergies: postpartum ? "N/A" : "",
      feedingMethod: postpartum ? "Breastfeeding" : "",
    };
    const response = await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/client/onboarding", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ profile, journeyProfile }),
    }), env);
    assert.equal(response.status, 200, `${code} onboarding should succeed`);
    const saved = await response.json();
    assert.equal(saved.onboardingCompleted, true);
    assert.equal(saved.profile.onboardingCompleted, true);
    assert.equal(db.profiles.get(uid).journey, dbJourney);
    const storedJourney = JSON.parse(db.userData.get(`${uid}:journey_profiles:${dbJourney}_active`).payload);
    assert.equal(storedJourney.journeyType, code);
    if (postpartum) {
      assert.equal(storedJourney.babyBirthWeightKg, "3.40");
      assert.equal(storedJourney.bloodGroup, "B+");
      assert.equal(storedJourney.medicalConditions, "Na");
      assert.equal(storedJourney.allergies, "N/A");
      assert.equal(storedJourney.deliveryType, "C-section");
      assert.equal(storedJourney.feedingMethod, "Breastfeeding");
    }
  }
});

test("D1 onboarding rejects missing authentication and missing D1 binding with clear HTTP errors", async () => {
  const noAuth = await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/client/profile"), {
    FIREBASE_PROJECT_ID: "maaseecare",
  });
  assert.equal(noAuth.status, 401);
  const noD1 = await handleRequest(new Request("https://pay.maaseecare.workers.dev/api/client/profile", {
    headers: { Authorization: `Bearer ${createFakeFirebaseJwt("uid_no_d1", "maaseecare")}` },
  }), { FIREBASE_PROJECT_ID: "maaseecare" });
  assert.equal(noD1.status, 503);
});

test("binding D1 does not divert existing authentication or payment traffic away from bound KV namespaces", () => {
  const authKv = { name: "AUTH_KV" };
  const paymentsKv = { name: "PAYMENTS_KV" };
  const db = { prepare() { throw new Error("D1 should not be used while production KV is bound"); } };
  assert.equal(getAuthStore({ DB: db, AUTH_KV: authKv, PAYMENTS_KV: paymentsKv }), authKv);
  assert.equal(getPaymentsStore({ DB: db, AUTH_KV: authKv, PAYMENTS_KV: paymentsKv }), paymentsKv);
});

test("Google auth accepts any client ID from the configured Google project and precheck supports older APKs", async () => {
  clearEphemeralTestStore();
  const saJson = await generateTestServiceAccountJson();
  const env = {
    FIREBASE_SERVICE_ACCOUNT_JSON: saJson,
    GOOGLE_CLIENT_ID: "814861537135-igqmr9fm74c68go6ll39n85ha2np48go.apps.googleusercontent.com",
  };
  const originalFetch = globalThis.fetch;
  let claims = {};
  globalThis.fetch = async (url) => {
    if (String(url).startsWith("https://oauth2.googleapis.com/tokeninfo")) {
      return new Response(JSON.stringify(claims), { status: 200, headers: { "Content-Type": "application/json" } });
    }
    return new Response("Not Found", { status: 404 });
  };
  try {
    const now = Math.floor(Date.now() / 1000);
    const postGoogle = async (idToken) => handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/google", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ idToken }),
      }),
      env
    );

    // 1. A client ID from a different Google project is still rejected.
    claims = {
      aud: "999999999999-other.apps.googleusercontent.com",
      iss: "https://accounts.google.com",
      email: "mother-google@example.com",
      email_verified: true,
      exp: now + 600,
    };
    const bad = await postGoogle("tok");
    assert.equal(bad.status, 401);
    assert.equal((await bad.json()).errorCode, "AUDIENCE_MISMATCH");

    // 2. A different client ID from the same project (e.g. old APK) is accepted.
    claims = {
      aud: "814861537135-l2r6t48vq7h7bgj20dinhte4dhdn1kmi.apps.googleusercontent.com",
      iss: "https://accounts.google.com",
      email: "mother-google@example.com",
      email_verified: true,
      exp: now + 600,
    };
    const good = await postGoogle("tok");
    assert.equal(good.status, 200);
    const goodJson = await good.json();
    assert.equal(goodJson.ok, true);
    assert.ok(goodJson.customToken);

    // 3. Backward-compatible precheck reports the existing account.
    const pre = await handleRequest(
      new Request("https://pay.maaseecare.workers.dev/api/auth/precheck", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: "mother-google@example.com" }),
      }),
      env
    );
    assert.equal(pre.status, 200);
    const preJson = await pre.json();
    assert.equal(preJson.existing, true);
    assert.equal(preJson.emailExists, true);
  } finally {
    globalThis.fetch = originalFetch;
  }
});
