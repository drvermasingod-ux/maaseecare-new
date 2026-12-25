# Maa See Care — Live Launch Guide (GitHub + Cloudflare Workers + Security, Vouchers & 5 Payment Gateways)

This guide walks you through pushing the downloaded codebase to **GitHub**, configuring **Cloudflare KV namespaces, secrets, anti-tampering protection, single-use vouchers, and 3-attempt login lockout / email password reset**, deploying the Worker, and taking the **Android app live** with **Youpi PG, Razorpay, Cashfree, MobiKwik (Zaakpay), and Direct UPI**.

---

## 1. Security Architecture Summary

- **4 Independent Section Plans + Annual Bundle** (priced strictly on Cloudflare, never trusted from client):
  | Plan ID | Section Unlocked | Server Price | Validity |
  |---|---|---|---|
  | `PREGNANT_CARE` | `PREGNANT` (I'm Pregnant) | ₹399 | 90 Days |
  | `CONCEIVE_CARE` | `CONCEIVE` (Trying to Conceive) | ₹299 | 90 Days |
  | `IVF_CARE` | `IVF_IUI` (IUI / IVF Treatment) | ₹499 | 90 Days |
  | `POSTPARTUM_CARE` | `POSTPARTUM` (Postpartum & Baby) | ₹349 | 90 Days |
  | `ALL_JOURNEYS_BUNDLE` | `ALL` (All 4 Journeys) | ₹1299 | 365 Days |
- **Anti-Tampering Amount Protection**:
  - Even if a modified app or API client sends `amountInr: 1` or `2` for a ₹399 plan, Cloudflare ignores client prices and generates an **HMAC-SHA256 signed `orderToken`** binding `uid + planId + expected finalAmountInr`.
  - During verification, Cloudflare checks `paidAmount >= expectedAmountInr` directly against **Youpi PG, Razorpay, Cashfree, and MobiKwik** APIs. Any partial/tampered amount fails with `AMOUNT_MISMATCH` and never activates the plan.
  - Unverified manual 12-digit UPI UTR numbers are blocked from auto-unlocking paid plans (`ALLOW_UNVERIFIED_MANUAL_UTR=false`) unless settled via webhook in `PAYMENTS_KV`.
- **Single-Use Vouchers (1 Time per User)**:
  - Redeemed coupons are permanently burned in Cloudflare `PAYMENTS_KV` (keyed by both `uid` and `sha256(email)`) **and** in Firestore write-once `/users/{uid}/redeemed_vouchers/{code}`.
- **Email/Password Login + 3-Attempt Block + Email Reset Link**:
  - Passwords use salted **PBKDF2-SHA256 (100,000 iterations)** in `AUTH_KV`.
  - Wrong email/password increments failed attempts (`1 of 3`, `2 of 3`). On the **3rd wrong attempt**, Cloudflare locks the account (`HTTP 423 ACCOUNT_BLOCKED`).
  - Tapping **Forgot Password** sends a **single-use 15-minute reset link** to the user's registered email ID. Submitting a new password on the hosted reset page updates the password and resets `failedAttempts = 0` so the user can log in again.

---

## 2. Create 2 Cloudflare KV Namespaces (Required for Auth Lockout & Vouchers)

In **Cloudflare Dashboard → Storage & Databases → KV → Create a namespace**:
1. Create namespace **`AUTH_KV`** (stores PBKDF2 login accounts, 3-strike lockouts, and 15-minute password reset tokens).
2. Create namespace **`PAYMENTS_KV`** (stores signed orders, webhook settlement records, and single-use redeemed voucher locks).
3. Bind both to your Worker under **Worker → Settings → Bindings → KV Namespace**:
   - Variable name: `AUTH_KV` → select `AUTH_KV`
   - Variable name: `PAYMENTS_KV` → select `PAYMENTS_KV`

---

## 3. Complete Cloudflare Environment Variables & Secrets Checklist

Add these in **Cloudflare Dashboard → Workers & Pages → `maaseecare-payment-gateway` → Settings → Variables and Secrets** (always pick **Type: Secret** for keys/secrets):

### A. Core Security, Vouchers & Auth Secrets (Required)
| Variable Name | Type | Example / How to Get | Purpose |
|---|---|---|---|
| `ORDER_SIGNING_SECRET` | **Secret** | Any long random 32+ char string (e.g. `openssl rand -hex 32`) | Signs tamper-proof `orderToken` HMACs binding UID + plan price. |
| `ACTIVE_PAYMENT_GATEWAY` | Text / Var | `YOUPI,RAZORPAY,CASHFREE,MOBIKWIK` | Comma-separated enabled gateways. |
| `FIREBASE_PROJECT_ID` | Text / Var | Your `project_id` from `app/google-services.json` | Verifies Firebase user ID tokens on payment calls. |
| `FIREBASE_SERVICE_ACCOUNT_JSON` | **Secret** | Firebase Console → Project Settings → Service Accounts → Generate new private key (paste full JSON) | Mints Firebase Custom Tokens after Email/Password login. |
| `RESEND_API_KEY` *(or `BREVO_API_KEY`)* | **Secret** | From [Resend](https://resend.com) or [Brevo](https://brevo.com) API Keys | Emails the 15-minute password reset link to users. |
| `AUTH_EMAIL_FROM` | Text / Var | `Maa See Care <security@yourdomain.com>` | Verified sender email address in Resend/Brevo. |
| `PAYMENT_VOUCHERS_JSON` | **Secret** | `{"MAA50":{"type":"FLAT_INR","value":100,"plans":["PREGNANT_CARE"],"active":true},"FREE100":{"type":"PERCENT","value":100,"plans":["ALL"],"active":true}}` | Defines promo/coupon codes (each code usable max 1 time per user). |
| `ALLOW_UNVERIFIED_MANUAL_UTR` | Text / Var | `false` *(Recommended!)* | Keeps manual 12-digit UTR from bypassing ₹399 amount checks. |

### B. Youpi PG Payment Gateway
| Variable Name | Type | Notes |
|---|---|---|
| `YOUPI_BASE_URL` | Text / Var | Base HTTPS URL of your Youpi PG instance (no trailing slash). |
| `YOUPI_API_KEY` | **Secret** | Youpi PG API bearer key (`yp_live_...`). |
| `YOUPI_WEBHOOK_SECRET` | **Secret** | HMAC-SHA256 webhook secret (`https://<worker>.workers.dev/api/payments/webhook/youpi`). |

### C. Razorpay
| Variable Name | Type | Notes |
|---|---|---|
| `RAZORPAY_KEY_ID` | Variable / Secret | Starts with `rzp_test_...` or `rzp_live_...`. |
| `RAZORPAY_KEY_SECRET` | **Secret** | From Razorpay Dashboard → Account & Settings → API Keys. |
| `RAZORPAY_WEBHOOK_SECRET` | **Secret** | Webhook URL: `https://<worker>.workers.dev/api/payments/webhook/razorpay`. |

### D. Cashfree Payments
| Variable Name | Type | Notes |
|---|---|---|
| `CASHFREE_ENV` | Text / Var | `SANDBOX` or `PRODUCTION`. |
| `CASHFREE_CLIENT_ID` | **Secret** | Cashfree App ID / Client ID. |
| `CASHFREE_CLIENT_SECRET` | **Secret** | Cashfree Secret Key (`cfsk_ma_prod_...`). |
| `CASHFREE_WEBHOOK_SECRET` | **Secret** | Webhook URL: `https://<worker>.workers.dev/api/payments/webhook/cashfree`. |

### E. MobiKwik / Zaakpay
| Variable Name | Type | Notes |
|---|---|---|
| `MOBIKWIK_ENV` | Text / Var | `SANDBOX` or `PRODUCTION`. |
| `MOBIKWIK_MERCHANT_ID` | **Secret** | Zaakpay / MobiKwik `merchantIdentifier`. |
| `MOBIKWIK_SECRET_KEY` | **Secret** | Zaakpay HMAC-SHA256 Secret Key. |

### F. Direct UPI Intent (Optional Fallback)
| Variable Name | Type | Notes |
|---|---|---|
| `UPI_VPA` | Variable / Secret | Merchant VPA (`clinic@icici`). Only settles automatically when webhook writes to `PAYMENTS_KV`. |
| `UPI_MERCHANT_NAME` | Text / Var | `Maa See Care`. |

---

## 4. Push Code to GitHub & Deploy Cloudflare Worker

1. Verify `.env`, `local.properties`, and `debug.keystore` are ignored (`git status`), then push to GitHub:
   ```bash
   git init && git add . && git commit -m "Maa See Care full app + secure Cloudflare worker"
   git branch -M main && git remote add origin https://github.com/<you>/<repo>.git && git push -u origin main
   ```
2. Deploy via **Cloudflare Dashboard → Workers & Pages → Import GitHub Repo**:
   - **Root directory:** `cloudflare-worker`
   - **Deploy command:** `npx wrangler deploy`
3. Bind `AUTH_KV` and `PAYMENTS_KV`, add your Secrets from Section 3, and save.
4. Set `CLOUDFLARE_WORKER_URL="https://maaseecare-payment-gateway.<subdomain>.workers.dev"` in **AI Studio Secrets** (for pre-configured APKs) OR enter it inside the app under:
   - Sign-In Screen → **Server / Help?** (required for Email/Password login & Forgot Password links), AND
   - **Settings → AI Assistant Management Dashboard → Payment Gateways & Cloudflare Backend** → tap **Verify Worker** & **Save Gateways**.

---

## 5. Deploy Firestore Rules & Verify Play Integrity

- Deploy updated `/firestore.rules` (`firebase deploy --only firestore:rules`) so `unlockedJourneys`, `activePlanId`, `planActivatedAt`, and write-once `redeemed_vouchers` rules are live.
- Ensure Google Sign-In + App Check (Play Integrity for release builds) are enabled in Firebase Console.

---

## 6. Live Admin & Staff Control Website (`/admin-web`)

The same Cloudflare Worker (`cloudflare-worker`) automatically serves your **Admin & Staff Control Website** at `https://<your-worker>.workers.dev/` via `[assets] directory = "../admin-web"`:

1. **Admin & Staff Login Only**: Public client accounts cannot sign in to this portal.
2. **First-Time Access**:
   - Either visit `https://<your-worker>.workers.dev/` to initialize your first **Super Admin** account on first boot (when `ADMIN_PASSCODE` is unset), **OR**
   - Add **`ADMIN_PASSCODE`** (Secret) + **`SUPER_ADMIN_EMAIL`** (Variable) + **`ADMIN_SESSION_SECRET`** (Secret, 32+ chars) in Cloudflare Worker Secrets.
3. **Included Capabilities**:
   - **Graphs & Analytics**: Total APK Downloads, Live Clients Now, Premium Revenue Mix across all 4 sections + bundle, Plan Expiry Countdown (`daysRemaining`), and APK AI/OCR/Safety telemetry.
   - **Report Downloads**: One-click CSV (Excel), JSON, and Print-to-PDF reports.
   - **APK Access & Feature Control**: Global `MAINTENANCE_LOCK` / `FORCE_UPDATE`, APK Download Link, 5 master toggles, 4-journey rules, Gemini models, Payment Gateways, and live single-use promo vouchers.
   - **Staff Hiring Portal & Access Control Matrix**: Create job openings, manage applicants, one-click Hire & Onboard into Staff with custom 10-permission checkboxes, plus Custom UI Theme Studio.

