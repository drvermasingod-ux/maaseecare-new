# Maa See Care — Error Intelligence & Resolution Center
## Implementation blueprint (isolated feature branch)

**Branch:** `feature/error-intelligence-approval-center`  
**Base:** `7f079eb80b7843332fd438467cc6408a87818f68`  
**Policy:** every fix requires explicit Admin approval; no AI auto-apply.  
**Alerts:** Admin Panel + Email + existing Admin Notifications.

## Scope lock
This feature is additive only. Do not modify login/signup flows, authentication behavior, payment behavior, any of the four journeys, dashboard screens, client-facing visual design, existing navigation behavior, APK distribution settings, or unrelated admin modules. Do not refactor shared code for convenience. Add a new Admin-only section and isolated Worker routes/tables. Any unavoidable shared-file edit must be limited to a small, reviewable import/route/nav registration and must preserve existing behavior.

## Admin section name
**Error Intelligence** (full title: **AI Error Intelligence & Resolution Center**).

## Admin experience
1. Summary counters: New incidents, Critical, AI analysis pending, Awaiting approval, Fix in progress, Resolved.
2. Incident list with filters: severity, module, app version, status, first seen, last seen, affected clients.
3. Incident detail:
   - Incident ID, safe client reference, display name/email only for authorized admins, client/account ID, app version/build, Android version/device model (if supplied), journey/module, error code, timestamp, occurrence count and affected-client count.
   - Sanitized stack trace and exact source file/line only when a matching source map/build commit exists. Show commit SHA and line mapping provenance. Never invent line numbers; otherwise show “Source mapping unavailable” and attach raw stack only after redaction.
   - AI diagnosis with confidence, likely root cause, evidence, proposed patch, expected benefit, regression risks, affected modules, test plan, rollback plan.
   - Impact panel with measured affected clients, projected clients protected if fixed (label estimates as estimates), possible new impact surface, confidence and calculation basis. Never present speculative numbers as exact.
4. Decision panel: **Approve Fix** or **Reject Fix**, mandatory admin reason/comment, summary of exact change, impact and test report. Separate final **Submit Decision** action. Reject closes the proposal without changing production.
5. Timeline/audit: event received, deduplicated, AI analysis, proposal version, approver, decision, CI results, deployment, verification, rollback.

## Client support ticket
Provide a separate ticket endpoint and optional client-facing entry point only after confirming the current app has an appropriate support surface. Ticket categories: Login/Signup, Payment, Report/Image Upload, AI Chat, Baby Voice Assistant, Other. Do not redesign existing screens; if no existing support entry point is available, accept tickets through a minimal API first and leave UI integration behind a separately reviewed change. A ticket may reference an incident and attach a screenshot/log with explicit consent.

## Event collection (APK and web)
- Add a small isolated diagnostics client; report uncaught exceptions, handled API failures, upload failures, AI request failures, playback/voice failures, and user-submitted reports.
- Queue events locally while offline and retry with bounded backoff; cap payload size and rate.
- Include app version/build, module/action, stable error fingerprint, timestamp, request correlation ID, safe device/OS metadata and sanitized stack.
- Never collect passwords, OTPs, auth tokens, cookies, payment credentials, full medical reports, report OCR text, or raw voice recordings. Mask email/phone in operational views; use internal client ID and reveal identity only to authorized admins.
- Respect diagnostics consent and retention settings. Security audit logs remain separate and must not be disabled by the diagnostics toggle.
- Do not block normal app operations if telemetry fails.

## Backend / storage
- Cloudflare Worker validates schema, authentication, rate limits, size limits, consent and redaction before persistence.
- Add D1 migrations for incidents, event occurrences, support tickets, AI analyses, fix proposals, approval decisions, deployments, and immutable audit events. Use indexes for fingerprint/status/created_at/client_id.
- Use existing R2 only for optional, consented, sanitized diagnostic attachments; never store secrets or clinical records in incident payloads.
- Use Cloudflare Queues (if binding is configured and provisioned) for burst buffering and asynchronous analysis; otherwise use a bounded scheduled/batch processing path. Do not silently add production bindings or secrets.

## AI analysis and resolution lifecycle
`RECEIVED → GROUPED → ANALYSIS_PENDING → ANALYZED → AWAITING_ADMIN_APPROVAL → APPROVED/REJECTED → TESTING → READY_TO_DEPLOY → DEPLOYED → VERIFYING → RESOLVED`
Failure paths: `TEST_FAILED`, `DEPLOY_FAILED`, `ROLLED_BACK`, `NEEDS_HUMAN_REVIEW`.

AI can read sanitized evidence and propose a patch. It cannot write to production D1, modify production code, deploy, change secrets, or release an APK. Approval is bound to an immutable proposal hash and exact diff. Any change after approval invalidates approval and requires a new approval.

### Fix execution by type
- Remote configuration: create versioned candidate, validate schema, test in staging, then apply after approval.
- Worker/backend: isolated branch + PR/diff + automated tests/security checks + staging deploy; production deploy only after approval.
- Android APK: isolated branch + CI build + tests + signed candidate using the existing signing configuration; approval authorizes the exact artifact hash. Release a new version; do not imply an already-installed APK can have its embedded code patched in place.
- D1 migration: reviewed migration + backup/restore plan + staging rehearsal; explicit approval and controlled execution.
- AI prompt/config: versioned candidate + safety/regression evaluation + staged rollout after approval.

## Notifications
For every new critical incident, new approval request, failed test/deploy, successful resolution and rollback, deliver:
1. Admin Panel notification/inbox item;
2. Email using the existing configured email provider/secrets;
3. Existing Admin Notifications mechanism.
Use idempotency keys and retry/dead-letter handling. Do not create duplicate alerts for every repeated event; group by fingerprint and notify on threshold/escalation transitions.

## Impact calculation
Show three distinct values:
- **Affected now:** unique clients observed for this incident/fingerprint in the selected time window (measured).
- **Likely protected if fixed:** estimated unique clients who experienced the same fingerprint and would likely benefit (estimate with method/confidence).
- **Potential regression exposure:** clients/features touched by the proposed change based on dependency/test coverage (estimate; state gaps).
Do not promise “exactly how many future clients will never see this again.” Future prevention cannot be known exactly. Show counts, window, sample size, method and confidence.

## Security and permissions
- New granular permissions: `view_error_intelligence`, `manage_error_proposals`, `approve_error_fixes`, `manage_error_settings`.
- Admin-only access; staff denied by default unless explicitly granted. Approval should require the highest admin role and re-authentication for production-impacting actions where supported.
- Append-only audit records; record actor, timestamp, proposal hash, decision, reason, CI run, artifact hash and deployment result.
- No production action on GET; CSRF/origin checks, auth, rate limits and idempotency on mutations.
- Do not expose source code/stack traces to clients or ordinary staff.

## Master controls
- **Error Intelligence: ON/OFF** — controls optional product diagnostic event capture/AI analysis. Does not turn off security logs or support ticket handling.
- **AI Diagnosis: ON/OFF** — controls AI analysis only; event capture can continue.
- **Email Alerts: ON/OFF** — controls email channel only; Admin Panel and existing Admin Notifications remain active.
- **Client Diagnostics Consent / Retention** — separate explicit privacy controls.

## Acceptance / regression gates
- Verify the baseline build and current login/signup, all four journeys, dashboard, payment, report/image upload, AI chat, Baby Voice, existing Admin Panel, notifications, APK download/update and auth.
- Confirm new diagnostic failures never crash or delay the client app.
- Verify deduplication, offline retry, rate limits, redaction, consent, RBAC, ticket-to-incident linking, alert idempotency.
- Verify source line mapping only against exact release commit/source maps.
- Verify reject causes zero production changes.
- Verify approval cannot be reused after proposal/diff/artifact hash changes.
- Verify failed tests block deployment; failed health verification triggers rollback.
- Compare screenshots and route behavior for all out-of-scope screens; no visual or functional regression accepted.
- Run Worker tests, D1 migration tests, Admin UI tests, Android unit/instrumentation tests and emulator smoke tests.
- Production deployment and APK release remain gated until the owner reviews the preview, test report, diff and explicitly approves release.

## Current status
This commit contains the scoped blueprint only. It does not claim the feature is implemented, deployed, or live in the APK. Implementation must proceed in this branch, then be reviewed in preview/staging. Do not merge to `main` or deploy production without owner approval.
