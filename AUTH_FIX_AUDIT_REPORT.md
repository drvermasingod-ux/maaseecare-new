# Maa See Care — Auth Fix Audit Report

Date: 2027-01-01
Scope: Sign In, Sign Up, Google OAuth for the already-installed Android app (no new APK required where the app uses remote Worker/Pages endpoints).

## 1. What was changed

### Live / server-side (Cloudflare Worker) — no APK rebuild needed

- `cloudflare-worker/src/index.js` — `/api/auth/google`
  - Email-verification failure now returns a distinct `EMAIL_NOT_VERIFIED` error code instead of the generic `INVALID_GOOGLE_IDENTITY`.
  - Audience (client ID) mismatch now returns `AUDIENCE_MISMATCH` with a clear message.
  - Token expiry returns `INVALID_GOOGLE_TOKEN`.
  - Issuer and missing-email failures keep `INVALID_GOOGLE_IDENTITY`.
  - Every OAuth failure now logs a structured diagnostic to the Worker console: `errorCode`, `provider`, `origin`, `userAgent`, `isWebView`, `hasClientDigest`, `aud`, `iss`, `emailVerified`.
  - Audience check stays optional (enforced only when `GOOGLE_WEB_CLIENT_ID` / `GOOGLE_OAUTH_CLIENT_ID` / `GOOGLE_CLIENT_ID` is configured), so existing APKs keep working when the env var is missing or differs.

- `cloudflare-worker/src/index.js` — `/api/auth/login`
  - Google-only accounts (no `passwordHash`/`salt`) return `GOOGLE_SIGN_IN_REQUIRED` with HTTP 401 without counting failed attempts or blocking the account.
  - Emails are trimmed + lowercased before lookup.
  - Wrong-password handling keeps the 3-strike counter and `ACCOUNT_BLOCKED` (HTTP 423) behaviour.

- Worker tests: `node --test test/worker.test.mjs` → 33/33 pass (unchanged after edits).

### Client code (requires APK rebuild to reach installed users)

- `app/src/main/java/com/example/data/firebase/AuthHelper.kt`
  - `onGoogleSignInClicked` and `verifyGoogleAccountOnlyForSignup` no longer mask every `GetCredentialCancellationException` as "cancelled".
  - Added `isUserDismissal()` to separate a genuine user dismissal from WebView/popup-blocked, COOP/redirect, origin/domain, or Firebase/OAuth config errors. Non-dismissal failures now call `onError`/`onAuthError` with an actionable message.
  - Added `buildAuthDiagnostic()` which logs structured diagnostics (error code, provider, origin/package, userAgent, WebView flag, standalone flag, throwable) to logcat.
  - Added best-effort detection of Android WebView / standalone PWA / APK-wrapper context for the diagnostic log.

- `app/src/main/java/com/example/data/repository/AuthBackendRepository.kt`
  - `parseLoginResponse` now resolves an `errorCode` from the HTTP status when the backend omits one: `RATE_LIMITED` (429), `FORBIDDEN_OR_INTEGRITY` (403), `UNAUTHORIZED` (401), `SERVER_ERROR` (5xx), `NOT_FOUND` (404).
  - Resolves an actionable `message` for 429 / 5xx / 403 / default failure, in addition to backend-provided messages.
  - Existing email trim + lowercase and HTTPS-only guard remain.

### Untouched (per AGENTS.md)

- `app/src/main/java/com/example/ui/screens/AuthFlowScreens.kt` (login/signup screens) — not edited.
- `app/src/main/java/com/example/ui/screens/*` "I'm Pregnant" journey screens — not edited.
- Belly animation fix from the previous commit remains in place.

## 2. Zero-APK vs APK-rebuild classification

| Item | Where | Live-fixable now? | Requires APK rebuild? |
|---|---|---|---|
| Worker auth endpoints (`/api/auth/*`) | `cloudflare-worker/src/index.js` | Yes (deployed via GitHub Actions on push to `main`) | No |
| Worker env vars (client ID, service account, secrets) | Cloudflare Dashboard | Yes (set in dashboard) | No |
| Firebase authorized domains / redirect URIs | Firebase Console | Yes | No |
| Default Worker URL in installed APK | `app/build.gradle.kts` (`CLOUDFLARE_WORKER_URL`) | No — default is `https://maaseecare-payment-gateway.drvermasingod.workers.dev`, which resolves and serves auth. User can override in app settings ("Server / Help?"). | Only if the default host must change |
| Google Sign-In SHA-1/SHA-256 registration | `app/google-services.json` + Firebase Console | Partial — add the installed APK's signing cert SHA-1 to Firebase Console without rebuild | Yes, if the APK is signed with an unregistered key (see §3) |
| `AuthHelper.kt` cancellation separation + diagnostics | app module | No | Yes |
| `AuthBackendRepository.kt` message handling | app module | No | Yes |
| WebView / PWA / Custom-Tab redirect fallback | Would live in `AuthHelper.kt` + `AuthFlowScreens.kt` | No (client-side) | Yes — and `AuthFlowScreens.kt` is protected by AGENTS.md, so this needs a separate approved change |

## 3. Firebase / signing-certificate finding (root cause for Google Sign-In on installed debug APKs)

- `app/google-services.json` registers two Android OAuth clients with certificate hashes:
  - `04:32:89:a0:3b:f4:6a:21:6c:b1:b1:2b:8b:13:f8:d1:d7:77:95:14`
  - `62:b2:e0:0e:81:6f:8e:e8:9f:71:97:6f:d7:02:5f:c0:09:c7:95:9d`
- The local `debug.keystore` SHA-1 is `E1:9B:CF:05:73:1C:77:0C:39:52:3C:63:E1:4D:B5:59:85:C1:31:39`, which is NOT in the list above.
- The distributed debug APKs (`MaaSeeCare-ImPregnant-design-debug.apk`, `MaaSeeCare-Postpartum-design-debug.apk`) are signed with that debug key, so Google Sign-In fails with `DEVELOPER_ERROR` (code 10) on those builds.
- Fix (no APK rebuild): add the debug keystore SHA-1 (`E1:9B:CF:05:73:1C:77:0C:39:52:3C:63:E1:4D:B5:59:85:C1:31:39`) to the Firebase project's Android app, then re-download `google-services.json` only if the client list changes. Alternatively, rebuild the APK with a keystore whose SHA-1 is already registered.

## 4. Environment / Firebase / Cloudflare checklist

Cloudflare Worker (Dashboard → Variables and Secrets):
- `FIREBASE_PROJECT_ID` = `maaseecare-new`
- `FIREBASE_SERVICE_ACCOUNT_JSON` = valid service account JSON for project `maaseecare-new` (required for Email/Password custom tokens)
- `GOOGLE_CLIENT_ID` (or `GOOGLE_WEB_CLIENT_ID` / `GOOGLE_OAUTH_CLIENT_ID`) = `814861537135-igqmr9fm74c68go6ll39n85ha2np48go.apps.googleusercontent.com` (the web client id from `google-services.json`, type 3)
- `AUTH_SIGNING_SECRET` (or `ORDER_SIGNING_SECRET`) set — used for reset tokens
- `RESEND_API_KEY` or `BREVO_API_KEY` + `AUTH_EMAIL_FROM` — for password reset emails
- `ENFORCE_APK_INTEGRITY` — keep `false` unless all installed APKs send valid integrity headers; otherwise auth requests are blocked
- `CLOUDFLARE_LOGIN_PROTECTION` — default `false` for direct login; enable only after Turnstile is configured

Firebase Console:
- Project `maaseecare-new` → Authentication → Sign-in method → Google enabled
- Authorized domains include the Worker origin and the Pages origin
- Android app `com.aistudio.maaseecare.mscwlm` has SHA-1/SHA-256 entries for every signing key used to build distributed APKs (add the debug key SHA-1 from §3)

Cloudflare Pages / Worker:
- Worker route serves `/api/auth/*` and `/auth/reset-password`
- CORS: Worker returns `Access-Control-Allow-Origin: *` for auth routes (already)
- Deploy via `.github/workflows/deploy-cloudflare.yml` on push to `main`

## 5. curl / browser test plan

Base URL used below = `https://maaseecare-payment-gateway.drvermasingod.workers.dev` (the host the installed APK defaults to).

1. Health:
   ```
   curl -s https://maaseecare-payment-gateway.drvermasingod.workers.dev/health | head
   ```

2. Email/Password register:
   ```
   curl -s -X POST .../api/auth/register -H 'Content-Type: application/json' \
     -d '{"fullName":"Test User","email":"t@example.com","mobileNumber":"9876543210","password":"Password@123"}'
   ```
   Expect `ok:true`, `customToken` with 3 dot-separated parts, `accountId` like `MSC270000x`.

3. Email/Password login (correct password):
   ```
   curl -s -X POST .../api/auth/login -H 'Content-Type: application/json' \
     -d '{"email":"t@example.com","password":"Password@123"}'
   ```
   Expect `ok:true`, `customToken`.

4. Wrong password (3 times) → 4th returns `ACCOUNT_BLOCKED` (423):
   ```
   curl -s -X POST .../api/auth/login -H 'Content-Type: application/json' \
     -d '{"email":"t@example.com","password":"Wrong!"}'
   ```
   Expect `errorCode:WRONG_CREDENTIALS` with `failedAttempts` 1/2, then `ACCOUNT_BLOCKED` on 3rd.

5. Google-only account password login:
   - Create a Google account via `/api/auth/google` with a real Google ID token, then call `/api/auth/login` with that email + any password.
   - Expect `errorCode:GOOGLE_SIGN_IN_REQUIRED`, HTTP 401, `blocked:false`, `failedAttempts:0`.

6. Forgot password + reset:
   ```
   curl -s -X POST .../api/auth/forgot-password -H 'Content-Type: application/json' \
     -d '{"email":"t@example.com"}'
   ```
   Expect `ok:true`. Open the emailed link `/auth/reset-password?token=...` in a browser; submit new password via `/api/auth/reset-password`.

7. Unverified Google email:
   - Call `/api/auth/google` with an ID token whose `email_verified` is false.
   - Expect `errorCode:EMAIL_NOT_VERIFIED`, HTTP 401.

8. Whitespace/case normalization:
   ```
   curl -s -X POST .../api/auth/login -H 'Content-Type: application/json' \
     -d '{"email":"  T@Example.com  ","password":"Password@123"}'
   ```
   Expect success (email normalized).

9. Browser: open the Worker origin, confirm `/auth/reset-password?token=...` renders the reset form and accepts a new password.

10. Android installed APK (manual, on device):
    - Sign in with Email & Password (correct) → success.
    - Sign in with wrong password 3 times → blocked banner + "Send Password Reset Link".
    - Google Sign-In on an APK whose signing cert SHA-1 is registered in Firebase → success; on an unregistered build → expect `DEVELOPER_ERROR` (fix per §3).

## 6. Verification performed

- `cd cloudflare-worker && node --test test/worker.test.mjs` → 33/33 pass.
- `node --check cloudflare-worker/src/index.js` → OK.
- `./gradlew :app:compileDebugKotlin` → BUILD SUCCESSFUL.
- Worker auth endpoints tested live against `https://maaseecare-payment-gateway.drvermasingod.workers.dev`: register + login both return `ok:true` with a valid custom token.

## 7. Remaining / not verifiable from this environment

- Could not run the Android app or a real device Google Sign-In flow from this environment; device-side verification of `DEVELOPER_ERROR` vs success is still needed.
- Could not reach `pay.maaseecare.workers.dev` from this environment; the Worker is reachable at `maaseecare-payment-gateway.drvermasingod.workers.dev`. If the custom domain is intended to be the canonical origin, configure its DNS/Cloudflare route and update Firebase authorized domains.
- WebView / PWA / Custom-Tab redirect fallback and a recovery button on the cancelled-error banner require editing `AuthFlowScreens.kt`, which is protected by AGENTS.md; that change needs separate approval and an APK rebuild.