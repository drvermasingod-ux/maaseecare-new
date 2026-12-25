# Maa See Care — Complete A-to-Z Live Deployment Guide
## GitHub Push → Cloudflare Workers + D1 (Database) + R2 (Files/APK) — No Firestore Required!

> **Is guide ka maqsad**: Aap bina Firestore ke poora **Website + Admin Portal + Backend API + Security Shield + Payments + Refer & Earn + Medical Report Storage + APK Download** seedha **GitHub → Cloudflare (D1 + R2)** par 100% live aur secure kar saken.

---

## 0. Architecture Ek Nazar Me (D1 + R2 Mode)

| Layer | Technology | Kya Store / Handle Hota Hai |
| --- | --- | --- |
| **Backend API + Admin Web** | Cloudflare Workers (`cloudflare-worker/`) + Static Assets (`admin-web/`) | Auth, 3-strike lockout, Payments, Vouchers, Refer & Earn, Family Circle, Free Trial, Growth, Security Shield, Admin Portal |
| **Database (Firestore ka replacement)** | **Cloudflare D1** (`binding = "DB"`) | Saare Clients, Account IDs (`MSC27xxxxx`), Plans, Coupons, Wallet balances, Referral stats, Audit logs, R2 file metadata (`app_kv`, `r2_files`, `apk_releases`) |
| **File & APK Storage** | **Cloudflare R2** (`binding = "R2_BUCKET"`) | Clients ke medical reports/PDF/images (strictly per-UID private + DPDP delete) aur latest Android APK (`/download/maaseecare.apk`) |
| **AI Chatbot, Report OCR & Auto-Detect** | **Firebase AI Logic** (`Firebase.ai`) + **Firebase App Check** | No Gemini API key needed in code! Android app seedha App Check attestation se Gemini run karta hai |
| **Voice Assistant (Bolna & Sunna)** | Native Android `SpeechRecognizer` + `TextToSpeech` | Zero external voice API key required (Hinglish, Hindi, English, Marathi, Bengali, Tamil) |
| **CI/CD Auto-Deploy** | GitHub Actions (`.github/workflows/deploy-cloudflare.yml`) | `main` branch par push hote hi automatic Worker tests + Cloudflare deploy |

---

## 1. Jo Kami Thi Wo Ab Complete Hai (Pre-Built Ready)

1. **`cloudflare-worker/src/storage.js`**: Real Cloudflare **D1 adapter** (all existing Auth, Payments, Vouchers, Refer & Earn, Family Circle, Free Trial & Admin data ab seedha **D1 SQLite** me save hoga — zero Firestore!) + real **R2 object storage routes**:
   - `POST /api/storage/upload` (client report PDF/JPG/PNG/WEBP upload, max 10 MB, MIME allowlist)
   - `GET /api/storage/files` (sirf apni files list hongi — doosre client ki nahi!)
   - `GET /api/storage/file/:id` (strict owner check)
   - `DELETE /api/storage/file/:id` (DPDP Right to Erasure — R2 + D1 dono se permanent delete)
   - `POST /api/admin/apk/upload` (Admin signed APK R2 me upload karega)
   - `GET /download/maaseecare.apk` (Admin toggle **LIVE** ho tabhi download hoga, warna **Coming Soon** page dikhega!)
2. **`cloudflare-worker/migrations/0001_init_d1.sql`**: Ready-to-run D1 SQL schema (`app_kv`, `r2_files`, `apk_releases`).
3. **`cloudflare-worker/wrangler.toml`**: D1 (`DB`), R2 (`R2_BUCKET`), aur `/download/*` routing configured hai.
4. **`.github/workflows/deploy-cloudflare.yml`**: GitHub push hote hi automatic tests + Cloudflare deploy!

---

## 2. Step-by-Step Setup: GitHub → Cloudflare D1 & R2 → Live

### Step 1: Code Ko GitHub Par Push Karein
1. AI Studio chat me **GitHub button** dabao (ya apna GitHub repo connect karke push karo) — repo **Private** rakhein!
2. Local terminal me agar manual clone/pull karo:
   ```bash
   git clone https://github.com/<YOUR_USERNAME>/<YOUR_REPO>.git
   cd <YOUR_REPO>/cloudflare-worker
   npm install
   ```

---

### Step 2: Cloudflare Account, D1 Database & R2 Bucket Banayein
1. **Cloudflare Dashboard** open karein (`https://dash.cloudflare.com`) → Free/Paid account login karein.
2. Terminal me Wrangler login karein:
   ```bash
   cd cloudflare-worker
   npx wrangler login
   ```
3. **D1 Database create karein (Firestore ka replacement)**:
   ```bash
   npx wrangler d1 create maaseecare-db
   ```
   Output me aapko **`database_id`** milega (e.g. `a1b2c3d4-...`).
4. **R2 Bucket create karein (Reports + APK ke liye)**:
   ```bash
   npx wrangler r2 bucket create maaseecare-files
   ```
5. **`cloudflare-worker/wrangler.toml`** open karke ye dono blocks uncomment karein aur apna real `database_id` paste karein:
   ```toml
   [[d1_databases]]
   binding = "DB"
   database_name = "maaseecare-db"
   database_id = "PASTE_YOUR_REAL_D1_DATABASE_ID_HERE"
   migrations_dir = "migrations"

   [[r2_buckets]]
   binding = "R2_BUCKET"
   bucket_name = "maaseecare-files"
   ```
6. **D1 SQL Schema apply karein**:
   ```bash
   npx wrangler d1 migrations apply maaseecare-db --remote
   ```
   *(Optional: Cloudflare Dashboard → Storage & Databases → D1 → `maaseecare-db` → Console me `migrations/0001_init_d1.sql` paste karke bhi run kar sakte hain.)*

---

### Step 3: Saari Secrets & Keys Set Karein (Master Table — A to Z)

> **Security Rule**: Koi bhi Secret key GitHub ya `wrangler.toml` me **kabhi commit na karein**! Sirf `npx wrangler secret put <NAME>` se ya Cloudflare Dashboard → **Workers & Pages → maaseecare-payment-gateway → Settings → Variables and Secrets** me **Type: Secret** ke saath add karein.

#### A. Mandatory Core Security & Auth Secrets
| Secret Name | Zaroori? | Kaha Se Milega | Kya Kaam Hai |
| --- | --- | --- | --- |
| `ORDER_SIGNING_SECRET` | **YES (Must)** | Apna random 32+ char string (`openssl rand -hex 32`) | Payment orders, reset links & HMAC signatures ko tamper-proof banata hai |
| `AUTH_SIGNING_SECRET` | **YES (Recommended)** | Apna random 32+ char string (`openssl rand -hex 32`) | Auth tokens & session signing |
| `ADMIN_SESSION_SECRET` | **YES (Recommended)** | Apna random 32+ char string (`openssl rand -hex 32`) | Admin Portal JWT sessions ko sign karta hai |
| `SUPER_ADMIN_EMAIL` | **Recommended** | Aapka email (e.g. `drvermasingod@gmail.com`) | First-run Super Admin ownership lock |
| `FIREBASE_PROJECT_ID` | **YES (if Google Sign-In / AI Logic used)** | Firebase Console → Project Settings | Firebase ID tokens verify karne ke liye (Firestore ki zarurat **nahi** hai!) |
| `FIREBASE_SERVICE_ACCOUNT_JSON` | **YES (for Email/Password Custom Token & FCM v1 Push)** | Firebase Console → Project Settings → Service Accounts → Generate new private key (poora JSON) | Email/Password login par custom token mint karna & push notifications bhejna |
| `ENFORCE_FIREBASE_JWT_SIGNATURE` | **YES (Production)** | Value: `"true"` | Strict cryptographic RS256 JWKS verification on karta hai |

#### B. Forgot Password & Email Reset Links (Koi Ek Provider)
| Secret Name | Zaroori? | Kaha Se Milega | Kya Kaam Hai |
| --- | --- | --- | --- |
| `RESEND_API_KEY` | **Recommended** | `https://resend.com/api-keys` (free tier 3,000 emails/month) | Forgot Password reset link & 3-strike block alert emails bhejta hai |
| `BREVO_API_KEY` | Alternative | `https://app.brevo.com/settings/keys/api` | Resend ke bajay Brevo use karna ho to |
| `AUTH_EMAIL_FROM` | **YES (with Email)** | `wrangler.toml` `[vars]` → `Maa See Care <noreply@yourdomain.com>` | Verified sender email |

#### C. Cloudflare Cyber-Shield & Bot Protection
| Secret Name | Zaroori? | Kaha Se Milega | Kya Kaam Hai |
| --- | --- | --- | --- |
| `TURNSTILE_SITE_KEY` | **Recommended** | Cloudflare Dashboard → Turnstile → Add Site | Admin/Staff login ko bots se bachata hai |
| `TURNSTILE_SECRET_KEY` | **Recommended** | Same Turnstile site page | Server-side CAPTCHA verification |
| `ENFORCE_APK_INTEGRITY` | Optional (later) | Value: `"false"` shuru me, phir `"true"` | Anti-replay HMAC signed APK requests lock karta hai |
| `ADMIN_ALLOWED_ORIGINS` | Optional | Comma-separated origins (`https://admin.yourdomain.com`) | CORS restriction agar Admin alag domain par ho |

#### D. Payment Gateways (Jisko Chalu Karna Ho Sirf Uske Keys Daalein)
| Gateway | Secret Names | Kaha Se Milega |
| --- | --- | --- |
| **Youpi PG** | `YOUPI_BASE_URL`, `YOUPI_API_KEY`, `YOUPI_WEBHOOK_SECRET` | Youpi PG Merchant Dashboard → Developers / API Keys |
| **Razorpay** | `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET` | `https://dashboard.razorpay.com` → Settings → API Keys & Webhooks |
| **Cashfree** | `CASHFREE_CLIENT_ID`, `CASHFREE_CLIENT_SECRET`, `CASHFREE_WEBHOOK_SECRET` | `https://merchant.cashfree.com` → Developers → API Keys & Webhooks |
| **MobiKwik / Zaakpay** | `MOBIKWIK_MERCHANT_ID`, `MOBIKWIK_SECRET_KEY` | Zaakpay Merchant Dashboard → Integration Keys |
| **Direct UPI** | `UPI_VPA` (e.g. `clinic@ybl`), `UPI_MERCHANT_NAME` | Aapka business UPI ID (strict protection: `ALLOW_UNVERIFIED_MANUAL_UTR = "false"` rakhein!) |
| **Promo Vouchers (Optional seed)** | `PAYMENT_VOUCHERS_JSON` | Example: `{"MAA50":{"type":"PERCENT","value":50,"plans":["ALL"],"active":true}}` (baaki coupons seedha Admin Portal se D1 me banenge!) |

**Payment Webhook URLs** (har gateway dashboard me paste karein):
- Razorpay: `https://<YOUR-WORKER-URL>/api/payments/webhook/razorpay`
- Cashfree: `https://<YOUR-WORKER-URL>/api/payments/webhook/cashfree`
- Youpi PG: `https://<YOUR-WORKER-URL>/api/payments/webhook/youpi`

#### E. Growth: WhatsApp Auto-Renewal & Push Campaigns (Optional)
| Secret Name | Kaha Se Milega | Kya Kaam Hai |
| --- | --- | --- |
| `WHATSAPP_CLOUD_TOKEN` | Meta Developers (`https://developers.facebook.com`) → WhatsApp → Permanent System User Token | Expiry ke 7/3/1 din pehle automatic WhatsApp reminder |
| `WHATSAPP_PHONE_NUMBER_ID` | Same Meta WhatsApp dashboard | Sender Business Phone ID |
| `WHATSAPP_TEMPLATE_NAME` | Meta WhatsApp Templates | Approved template name (optional — default bilingual text ready hai) |
| `FCM_SERVER_KEY` | Legacy optional (recommended: `FIREBASE_SERVICE_ACCOUNT_JSON` above use karein jo FCM HTTP v1 chalata hai!) | Android push notifications |

**Example CLI se Secrets Set Karna**:
```bash
npx wrangler secret put ORDER_SIGNING_SECRET
npx wrangler secret put AUTH_SIGNING_SECRET
npx wrangler secret put ADMIN_SESSION_SECRET
npx wrangler secret put RESEND_API_KEY
npx wrangler secret put FIREBASE_SERVICE_ACCOUNT_JSON
npx wrangler secret put RAZORPAY_KEY_ID
npx wrangler secret put RAZORPAY_KEY_SECRET
npx wrangler secret put RAZORPAY_WEBHOOK_SECRET
npx wrangler secret put TURNSTILE_SITE_KEY
npx wrangler secret put TURNSTILE_SECRET_KEY
```

---

### Step 4: AI Voice Assistant & Chatbot Kaise Live Hoga? (Important Truth!)
Is Android app me **AI aur Voice ke liye koi alag paid Voice API ya hardcoded Gemini API key ki zarurat nahi hai**:
1. **AI Chatbot, Medical Report OCR & Auto-Detect**:
   - App **`Firebase.ai.generativeModel(...)`** (Firebase AI Logic) + **Firebase App Check** use karta hai (`app/src/main/java/com/example/data/repository/AiCareRepository.kt`).
   - **Kya enable karna hai** (Firebase Console me — **Firestore ENABLE NAHI karna hai!**):
     1. Firebase Console → aapka project open karein (`maaseecare` ya apna project).
     2. **Authentication → Sign-in method → Google** enable karein (aur app ka release SHA-1 / SHA-256 fingerprint add karein).
     3. **Build → AI Logic (Gemini API)** enable karein.
     4. **App Check → Android → Play Integrity** register karein (release build ke liye; debug build automatically debug token use karta hai).
   - **Note**: Isse koi Gemini API key APK me expose nahi hoti — Google Play Integrity se sirf aapki asli app AI use kar sakti hai!
2. **Baby Voice Assistant (Bolna & Sunna)**:
   - Native Android **`SpeechRecognizer`** (mic input) + **`TextToSpeech`** (bilingual baby/care voice output) use hota hai — 100% built-in, zero extra key!
3. **Admin AI Control**:
   - Deployed Admin Portal (`https://<YOUR-WORKER-URL>/`) → **AI Controls** tab me jakar aap kabhi bhi kisi bhi journey ka AI voice, OCR, prompt rules, aur trial reminders live ON/OFF kar sakte hain!

---

### Step 5: GitHub Actions Auto-Deploy Setup
1. Cloudflare Dashboard → **My Profile → API Tokens → Create Token** → Template: **"Edit Cloudflare Workers"**.
   - Extra permissions add karein: **Account → D1 → Edit** aur **Account → Workers R2 Storage → Edit**.
2. Cloudflare Dashboard ke URL ya Overview right sidebar se apna **Account ID** copy karein.
3. GitHub Repo → **Settings → Secrets and variables → Actions → New repository secret**:
   - `CLOUDFLARE_API_TOKEN` = (token from step 1)
   - `CLOUDFLARE_ACCOUNT_ID` = (your Cloudflare Account ID)
4. Ab jaise hi aap **`main`** branch par push karenge:
   - `.github/workflows/deploy-cloudflare.yml` automatically **24/24 Worker tests** chalayega, JS syntax verify karega, aur **Cloudflare Worker + Admin Web** ko live deploy kar dega!
5. Pehli baar manual deploy verify karne ke liye:
   ```bash
   cd cloudflare-worker
   npx wrangler deploy
   ```
   Aapko live URL milega, jaise: `https://maaseecare-payment-gateway.<your-subdomain>.workers.dev`

---

### Step 6: Custom Domain, WAF & Security Hardening (A-to-Z)
1. **Custom Domain**: Cloudflare Workers → **Settings → Domains & Routes → Add Custom Domain** (e.g. `api.yourdomain.com` & `admin.yourdomain.com`).
2. **SSL/TLS Mode**: Cloudflare SSL/TLS → **Full (Strict)** set karein.
3. **WAF Rules**: Cloudflare Security → **WAF** → Managed Rules / Bot Fight Mode ON karein (Worker ke andar bhi SQLi/XSS/scanner UA auto-block built-in hai!).
4. **Rate Limiting**: Worker automatically D1-backed IP rate-limiting & auto-ban chalata hai.
5. **Admin Portal First-Run Claim**:
   - Live URL browser me kholein → **Claim Super Admin** form se apna Owner email & strong password banayein (ek baar claim hote hi dobara claim permanently lock ho jata hai!).
6. **DPDP Act Compliance**:
   - Client jab report delete karega → `DELETE /api/storage/file/:id` file ko **R2 bucket aur D1 database dono se permanently erase** kar dega.
   - Har client sirf apni `uid` ke files aur records dekh sakta hai (`403 Forbidden` cross-user access!).

---

### Step 7: Android APK Build, R2 Upload & Live Website Toggle
1. **AI Studio / Build Config me Worker URL set karein**:
   - `.env` / **AI Studio Secrets Panel** me set karein:
     ```
     CLOUDFLARE_WORKER_URL="https://api.yourdomain.com"
     ```
   - *(Ya app ke andar Login Screen → **Server / Help?** button par jakar bhi live Worker URL set/test kar sakte hain!)*
2. **Signed Release APK generate karein** (AI Studio export/APK menu ya local `./gradlew :app:assembleRelease`).
3. **APK ko Cloudflare R2 me upload karein** (2 aasaan tarike):
   - **Tarika A (Wrangler CLI — sabse fast)**:
     ```bash
     npx wrangler r2 object put maaseecare-files/apk/maaseecare-latest.apk \
       --file=./app-release.apk \
       --content-type="application/vnd.android.package-archive"
     ```
   - **Tarika B (Admin API)**:
     `POST https://<YOUR-WORKER-URL>/api/admin/apk/upload?version=1.0.0` (Bearer Admin Token + binary APK body).
4. **Admin Portal → Website & APK Controls**:
   - APK Download URL set karein: `https://<YOUR-WORKER-URL>/download/maaseecare.apk`
   - Jab launch ready ho tab **APK Download Toggle = LIVE** karein (agar band karenge to automatic **Coming Soon** page dikhega!).

---

### Step 8: Final Go-Live Verification Checklist
Deploy hone ke baad ye 7 checks turant run karein:
1. **`GET https://<YOUR-WORKER-URL>/health`** open karein → confirm karein:
   ```json
   "storage": { "mode": "D1", "d1Bound": true, "r2Bound": true }
   ```
2. **Admin Portal Login**: Super Admin claim karein → test plan, coupon & Refer & Earn T&C ON karein.
3. **Client Sign-Up Test**: Naye client ka account banayein → confirm `MSC2700001` D1 me save hua aur permanent Invite Code ke roop me kaam kar raha hai.
4. **Live Invite Lookup Test**: Sign-Up screen par doosre account me `MSC2700001` daalein → pehle client ka naam niche dikhna chahiye (email/mobile nahi!).
5. **R2 Report Upload Test**: Authenticated request se PDF/image upload karein → confirm download sirf owner ko milta hai aur doosre user ko `403` milta hai → delete karne par R2 se erase hota hai.
6. **Payment Test**: ₹1/test mode payment run karein → confirm webhook verifies amount server-side aur plan expiry timestamp D1 me save hota hai.
7. **APK Download Toggle Test**: Admin me **Coming Soon** ON karein → `/download/maaseecare.apk` HTTP `503` Coming Soon dikhaye → **LIVE** karte hi real `.apk` download ho!

---

## Zaroori Note (Cron Auto-Renewal)
`wrangler.toml` me already **`[triggers] crons = ["0 9 * * *"]`** configured hai — har roz subah 9:00 UTC par Cloudflare automatic expiry/renewal sweep chalata hai!
