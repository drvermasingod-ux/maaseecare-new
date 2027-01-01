# Maa See Care — Product UI/UX Audit and Redesign Proposal

Date: 30 December 2026
Status: **Proposal only. No source, config, data or deployment changes were made.**
Preview: `design/audit-2026-12/redesign-preview.html`

Tools used: `unslop` audit passes, `ui-ux-pro-max` design direction, code review of every route and screen file.

---

## 0. Scope and limits

What was reviewed:

- Public website (`admin-web/views/publicLanding.js`, `landing.css`, `index.html`)
- Admin and Staff portal (`admin-web/app.js`, `styles.css`, `views/*.js`, `cloudflare-worker/src/admin.js`)
- Android app (`app/src/main/java/com/example/**`, 103 Kotlin files, 47k lines in screens and components)
- Cloudflare Worker API surface (read only, to map screens to endpoints)

What was **not** checked (must be reported, not hidden):

- No emulator or physical Android device was used. Android findings come from code review.
- No live admin/staff login was attempted. Login and signup flows were **not** exercised.
- No Lighthouse, screen-reader, contrast-meter or real-device performance test was run.
- No "Error Intelligence System" screen was found as a separate module in `admin-web`. Error data appears inside the Cyber-Shield and telemetry areas only. If such a module exists elsewhere, it was not reachable from the repo.
- Screens behind permission flags (Staff Access, Custom UI Studio, Hiring) were read in code, not rendered with live data.

---

## 1. Product architecture (as found)

| Part | Where | Shape |
|---|---|---|
| Public website | `admin-web/` route `#public` | One page, 10 sections, 3 overlays (policy modal, download drawer, QR poster) |
| Admin portal | `admin-web/` route `#admin` | One page app, 12 tab modules, 2-step login gate |
| Staff portal | Same app, permission-scoped | No separate staff UI. Staff see the same tabs their role allows |
| API | `cloudflare-worker/src/*.js` | D1 + R2, admin auth, clients, plans, APK, reviews, referrals, growth, security |
| Android app | `app/` Compose | Auth → Onboarding → Main shell with 4 journeys, 4 tabs each, plus shared tools |

Brand split found: the public site is warm cream / plum / rose. The admin portal defaults to **purple → pink "royal-lavender" with 3D glass effects**. The Android app is indigo. Three visual identities for one product.

---

## 2. Screen inventory

### 2.1 Public website (route `#public`)

| # | Screen / section | Location |
|---|---|---|
| W1 | Header, nav, language toggle, Login, mobile drawer | `publicLanding.js` header |
| W2 | Hero (`#top`) with reminder preview card | `nw-hero` |
| W3 | Four journeys (`#journeys`) | `nw-section` |
| W4 | How it works, 4 steps, dark band (`#how`) | `nw-dark` |
| W5 | Pregnancy tracking (`#tracking`) | `nw-split` |
| W6 | Baby week illustrations | inside tracking |
| W7 | Fertility & treatment management | `nw-shell` |
| W8 | AI companions (voice + chat) | `nw-container` |
| W9 | Records & reminders | `nw-container` |
| W10 | Reviews empty state | `nw-shell` |
| W11 | Founder message | inside reviews section |
| W12 | Download APK (`#download`) | `dl-section` |
| W13 | Download drawer | overlay |
| W14 | QR download poster | overlay |
| W15 | Policy modal (DPDP & 2027 / Privacy / Terms & PCPNDT) | overlay |
| W16 | Footer | `footer` |

Missing pages: no Contact page, no About page, no Pricing page (plans only appear inside download/policy context), no dedicated Features page. Footer states contact details are "not yet published".

### 2.2 Admin portal (route `#admin`)

| # | Screen | Location |
|---|---|---|
| A1 | Login gate step 1 (email/password, Google, Turnstile) | `renderAuthGate` |
| A2 | Google step 2, Cloudflare verification | `renderAuthGate` |
| A3 | First-time Super Admin setup | `renderAuthGate` |
| A4 | Overview & Graphs (4 KPI, 4 charts, expiry table) | `renderOverviewView` |
| A5 | Clients & Expiry | `views/clientsAndReports.js` |
| A6 | Reviews & Founder | `views/reviewsAndFounder.js` |
| A7 | Push & WhatsApp Renewals (campaigns) | `views/growthAndSecurity.js` |
| A8 | Doctor Referrals | `views/growthAndSecurity.js` |
| A9 | Cloudflare Cyber-Shield | `views/growthAndSecurity.js` |
| A10 | Reports & Export | `views/clientsAndReports.js` |
| A11 | Plans, Vouchers & Access | `views/plansAndVouchers.js` |
| A12 | APK & Feature Control | `views/apkControls.js` |
| A13 | Staff Hiring Portal | `views/hiringAndStaff.js` |
| A14 | Staff Access Control + role preview | `views/hiringAndStaff.js` |
| A15 | Custom UI Studio (theme presets, watermark, motion) | `views/hiringAndStaff.js` |
| A16 | Shared: sidebar, topbar with live alerts, toasts, modals, 3D watermark layer | `app.js` |

### 2.3 Staff portal

Same application. A staff member sees only the tabs their permissions allow. Dedicated staff-relevant screens: Staff Hiring Portal (A13), Staff Access Control (A14), role preview, and the shared login gate. There is no separate staff home, no staff task list, no staff notification inbox, and no staff profile screen.

### 2.4 Android app

| # | Screen | File |
|---|---|---|
| D1 | Splash / auth loading, offline and maintenance states | `MainActivity.kt` |
| D2 | Welcome, Login, Signup, Google sign-in, invite code | `AuthFlowScreens.kt` — **do not change UI** |
| D3 | Account created success | `WelcomeAndSuccessScreens.kt` |
| D4 | Onboarding wizard | `AuthAndOnboardingScreens.kt` |
| D5 | Main shell: bottom nav, side rail, SOS, journey switch, payment, celebration overlay | `MainShellScreen.kt` |
| D6–D9 | I'm Pregnant: Home, Report, AI Care, More | `ImPregnant*Screen.kt` |
| D10–D13 | Try to Conceive: Home, Report, AI Care, More | `Conceive*Screen.kt` |
| D14–D17 | IUI / IVF: Home, Report, AI Care, More | `IvfIui*Screen.kt` |
| D18–D21 | Postpartum: Home, Report, AI Care, More | `Postpartum*Screen.kt` |
| D22 | Records & OCR scan | `RecordsAndOcrScreen.kt` |
| D23 | AI Voice Assistant | `AiVoiceAssistantScreen.kt` |
| D24 | Reminders | `RemindersAndSettingsScreens.kt` |
| D25 | Settings (profile, profile photo, language, privacy, app update) | `RemindersAndSettingsScreens.kt` |
| D26 | Family Companion dashboard | `FamilyCompanionDashboardScreen.kt` |
| D27 | Admin AI dashboard (in-app, permission gated) | `AdminAiDashboardScreen.kt` |
| D28 | Dialogs: SOS, family circle, journey correction, membership/payment, review card, referral wallet, DPDP consent, milestone celebration | `ui/components/*` |
| D29 | **Unused legacy dashboards** | `PregnancyDashboardScreen.kt`, `FertilityDashboardScreen.kt`, `IvfTreatmentDashboardScreen.kt`, `PostpartumDashboardScreen.kt`, `MoreHubScreen.kt` (partly) |

**Finding:** D29 screens total about 5,800 lines and are defined but not referenced from `MainShellScreen` or `MainActivity`. They are older duplicates of the journey Home screens. They add confusion and build weight.

---

## 3. Audit findings

### 3.1 Public website

| Area | Finding | Evidence |
|---|---|---|
| Type | Two font systems load at once: Playfair Display + Plus Jakarta Sans **and** Fraunces + Manrope. The documented design system says Playfair + Plus Jakarta; the live CSS uses Fraunces + Manrope | `index.html` lines 10–13 |
| AI look | Hero has two large blurred colour blobs (`filter: blur(100px)`), gradient text headline, gradient primary button, glass header (`backdrop-filter: blur(16px)`) | `landing.css` 43, 59, 82, 104–105 |
| AI look | Every section uses the same "eyebrow + big title + subtitle" template, eight times in a row | `heading()` helper, `publicLanding.js` |
| AI look | Decorative glows inside dark band and illustration card, gradient halos | `landing.css` 142, 179–180, 190 |
| Icons | Emoji used as product icons: 🔔 reminder, 📋 📅 📈 🔔 steps, 🔊 💬 AI cards, ♡ QR poster, ☰ menu | `publicLanding.js` 342, 391, 425, 462, 468, 562 |
| Copy | "AI Baby Voice Assistant" and "AI Chatbot" clash with the app, which now says "Pregnancy AI" / "Postpartum AI" | `COPY.en.aiVoiceTitle` |
| Copy | Download section says the app is "coming soon through the Play Store" while the site also serves a live direct APK download and QR poster. Two messages, one page | `downloadSub` vs `apkLive` |
| Copy | "Phase 1 Preview" badge and "Clinical content: pending review" badge read as internal status notes on a public page | `badge2`, `pregBadge1` |
| Nav | Desktop nav shows Home, Journeys, How it works, Get the app. Drawer adds Policy, Tracking, Staff login. The two menus do not match | header vs drawer |
| Structure | No Contact page, no About page, no standalone Plans page even though plans exist in config | footer |
| Good | Reviews section refuses to invent testimonials. Keep this honesty | `reviewsEmptyTitle` |

### 3.2 Admin portal

| Area | Finding | Evidence |
|---|---|---|
| Brand split | Default theme is "royal-lavender": purple `#5b46c6` to pink `#d81b60`, glass cards `rgba(255,255,255,.88)`, `shadow-3d`, `card-3d` tilt, KPI count-up. This is the strongest AI-template pattern in the product | `styles.css` 1–30; `app.js` state.uiTheme |
| Motion | `body::before/after` blurred blobs drift in an 18s infinite loop behind every admin screen | `styles.css` 63–102 |
| Decoration | "Living 3D watermark layer" overlay is on by default and sits above portal content | `watermark3d.js`, `app.js` 62 |
| Motion | Default motion profile is `ultra` ("Ultra 3D"). No reduced-motion check for portal tilt effects | `state.motionProfile` |
| Auth copy | Marketing line "Your maternal journey, held with care." on a staff login tool. Long security text in the card: "Protected by Cloudflare WAF, Edge Anti-Spam Shield, Rate-Limiting Auto-Ban & Instant Spam Logout." | `renderAuthGate` |
| Auth copy | Raw infrastructure warning shown to staff: "D1 / KV storage not bound in Cloudflare Worker — data will use ephemeral memory until storage is bound." | `app.js` kv warning |
| Auth copy | Placeholder "Dr. Verma / Admin Name" reads like a personal demo note | login form |
| Navigation | 12 flat text-only nav items, no icons, no grouping, no labels for rare modules | `NAV_ITEMS` |
| Copy | "Maa See Care Command Center", "Cloudflare Cyber-Shield", "3D Motion Profile", "Custom UI Studio" are product-marketing names inside an operations tool | sidebar, topbar |
| Controls | "✓" typed into gateway option labels and legends, "☰" as a text menu glyph, "↗" in KPI meta | `apkControls.js` 408, 481; `app.js` 1316, 1063 |
| Density | Overview stacks 4 KPI cards, 4 charts all in `card-3d`, then a table. Every card has the same weight, so priority is unclear | `renderOverviewView` |
| Good | Permission-based nav, role preview, audit logs, CSV export, live alerts are strong real features. Keep them | `app.js`, `views/*` |

### 3.3 Staff portal

| Area | Finding |
|---|---|
| Structure | Staff reuse the admin shell. That is reasonable and should stay (one codebase, permission scoped). |
| Gap | No staff home. A staff user with `view_clients` lands on the Clients table with no summary of their own tasks. |
| Gap | No staff profile or password change screen. Credentials are managed only by Super Admin. |
| Copy | Module names are admin-flavoured ("Command Center", "Cyber-Shield") even when a staff member sees them. |
| Good | Role preview lets an admin see exactly what staff see. Keep. |

### 3.4 Android app

| Area | Finding |
|---|---|
| Done in v1.6 | Four journeys now use solid indigo accent and quiet paper surfaces. Gradients removed from Home heroes, AI cards, AI Care header/mic/orb, Report scan cards, More avatars. Fonts are 11sp minimum. Greeting headers replaced with screen titles. Profile photo works in Settings, Home and More. Nine press animation styles are in place. |
| Remaining gradients | `AlexaBabyVoiceOrb.kt`: radial + sweep gradient orb. `SharedComponents.kt`: gradient primary button. `MilestoneCelebrationOverlay.kt`: vertical gradient. `WombVisualizerCard.kt`: radial gradients (illustration, acceptable). Auth/success gradients are in protected files. |
| Emoji as icons | IVF timeline text "• 📅", family companion quick replies "💊 🏥 🍲 ❤️", referral wallet "🎉 🎁 🔥", payment dialog "🎉", good-news poster emoji, home-screen check "✓" in labels. Emoji in a patient-facing care tool reduce trust and read as AI-generated. |
| Dead code | Four old journey dashboards and part of MoreHub are unused (D29). Same content as the current Home screens, older design. |
| Motion setting | Android has no "reduce motion" switch, while the web portal has motion profiles. Press animations should also honour the system animation scale. |
| Copy | Mixed Hinglish strings in core paths (e.g. "Medicines le aaya hoon") sit beside polished bilingual copy elsewhere. That can be right for tone, but it is inconsistent: some labels are English, some Hinglish, some pure Hindi. |
| Protected | Login/Signup (`AuthFlowScreens.kt`, `AuthAndOnboardingScreens.kt`) were not changed and no change is proposed here. |

---

## 4. Redesign direction

**Name:** "Ledger of care" — a calm, exact, human healthcare product.

**One product, one identity.** The website, admin portal, staff portal and Android app share one palette, one type system, one icon family and one motion language. The public site keeps its warmth. The portal loses the purple/pink 3D show and becomes a quiet clinical console in the same plum and rose.

### 4.1 Color (web and Android tokens)

| Token | Value | Use |
|---|---|---|
| Ivory | `#FCF9F7` | Page canvas |
| Surface | `#FFFFFF` | Cards, tables, inputs |
| Blush tint | `#F6EEF1` | Quiet alternate band |
| Plum | `#2E0F29` | Headings, dark band, brand |
| Rose | `#B52354` | Primary action (5.6:1 with white) |
| Rose hover | `#961B44` | Hover, press |
| Rose soft | `#F9E9EE` | Selected state, icon tint |
| Ink | `#281425` | Body text |
| Muted ink | `#574252` | Secondary text |
| Line | `#E3DAE2` | Hairline border |
| Line strong | `#CBBCC9` | Hover border |
| Sage bg / ink | `#E8F3EE` / `#175B3E` | Verified, done |
| Ochre bg / ink | `#FBF1DE` / `#7C4D06` | Pending, advisory |
| Indigo (app only) | existing `BrandIndigo` | Journey accent, kept for continuity |

Retired: purple `#5b46c6`, pink `#d81b60`, gradient fills, glass alpha surfaces, neon glow.

### 4.2 Type

- Web display: **Fraunces** (600/700). Web UI and body: **Manrope** (400–700).
- Remove the second font link (Playfair + Plus Jakarta). Update `docs/DESIGN_SYSTEM.md` to name the fonts that actually ship.
- Android: keep the Material typography scale already in the app. No new font files.
- Scale: display 36/44, H2 28/34, H3 20/28, body 16/26, small 13/20, meta 12/18. Minimum on web 12px. Minimum on Android 11sp (already done).

### 4.3 Icons

- One outlined set, 24 grid, 1.75 stroke (Material Symbols Rounded for web, Material Icons Outlined for Android).
- Every emoji in navigation, section headers, buttons, badges and lists is replaced with an icon.
- Emoji stay only in free-text messages, celebration posters and review stars.

### 4.4 Spacing, radius, elevation

- 4/8/12/16/24/32/48/64 scale.
- Radius: 10 buttons and inputs, 12 rows, 18 cards, 22 sheets.
- Hairline borders first. One soft shadow for hover and modals only.
- No blur, no glow, no glass, no 3D tilt in the portal.

### 4.5 Motion

- Works on both web and Android with the same nine roles:
  - Lift (primary buttons), Sink (secondary), Squeeze (chips/toggles), Slide (list rows), Tilt (cards on hover, web), Bounce (success), Pop (FAB/AI entry), Rotate (icon buttons), Scale (icon-only controls).
- Duration 180–240ms, ease-out. Transform and opacity only.
- Remove: ambient blob drift, living watermark animation, 3D card tilt, KPI count-up on every screen.
- Honour `prefers-reduced-motion` on web and system animator scale on Android.
- Keep 3D only in the womb visualizer and the baby growth art, where it explains development.

### 4.6 Component rules

- **Buttons:** one primary per screen. Secondary is outline. Destructive is a text button that turns solid on confirm.
- **Tables:** sticky header, zebra off, row hover tint, one right-aligned action, status as hairline badge.
- **Forms:** label above field, helper text below, error below in crimson, never placeholder-only.
- **Empty states:** icon, one sentence, one action.
- **Loading:** skeleton rows for tables and lists. Spinner only inside a button.
- **Toasts:** bottom-right on desktop, bottom center on mobile, one at a time.
- **Modals:** sheet on mobile, centered 520px card on desktop, Escape and backdrop close, focus trapped.

---

## 5. Screen-by-screen redesign summary

### Public website

| Screen | Problems | Redesign | Motion |
|---|---|---|---|
| W1 Header | Two menus differ, glass blur | Solid ivory bar, hairline bottom. Same links on desktop and mobile: Home, Journeys, How it works, App. Login button unchanged in function. | Sink on links |
| W2 Hero | Blobs, gradient text, gradient button, 84vh empty height | Editorial two-column: left headline in plum, one line of serif italic in rose (no gradient). Right: real mother image card plus the reminder preview card as a flat white card. | Lift on primary CTA, subtle fade-in for the card |
| W3 Journeys | Four cards share the same frame | Keep four distinct treatments already designed (featured pregnancy banner, tinted TTC, plum IVF, warm postpartum). Replace gradient overlays with solid tone bands. | Slide on row hover |
| W4 How it works | Emoji step icons, glow blob | Dark plum band, four numbered rows (01–04) in one column on mobile, four columns on desktop. No emoji. | Staggered 40ms fade |
| W5 Tracking | Dense list, check glyph | Split layout: week counter in tabular numerals on the left, checklist with real check icons on the right. | Scale on checklist tap |
| W6 Baby illustrations | Interactive frame with halo | Clean grid of week thumbnails, selected state is a plum hairline. | Scale on select |
| W7 Fertility | Same template as W5 | Reverse split (media right), six items as a two-column grid with icons. | Slide on rows |
| W8 AI companions | Emoji icons, "AI Baby Voice Assistant" copy | Two quiet cards with mic and message icons. Copy: "Voice companion" and "Care assistant". Add one honest line: scripted in preview. | Pop on card open |
| W9 Records | Same template again | Three horizontal bands, not cards. | None |
| W10–W11 Reviews, Founder | Trustworthy empty state, good copy | Keep the honesty. Give the founder message a real portrait frame and a simple quote layout. | None |
| W12 Download | "Coming soon" contradicts live APK | One clear state: if the APK is live, show "Download for Android", size, version, and a QR button. If not, show a single "Notify me" state. Never both. | Lift on download |
| W13–W14 Drawer, QR | Works | Restyle only. Replace ♡ with a rose rule. | Sink close |
| W15 Policy modal | Works | Tabs as underline, not pills. | None |
| W16 Footer | Contact missing | Add a Contact section stub only when official details exist. Until then, do not show placeholder text in the footer. | None |

### Admin and Staff portal

| Screen | Problems | Redesign |
|---|---|---|
| A1–A3 Login gate | Marketing copy, raw infra warning, demo placeholder | Keep logic and endpoints **exactly**. Change only text: title "Staff sign in", neutral one-line subtitle, placeholder "name@maaseecare.app", infra warning collapsed behind "Storage status" detail. |
| Portal shell | Purple/pink, glass, blobs, watermark, 12 flat nav items | Ivory canvas, white content, plum sidebar. Group nav: Operations (Overview, Clients, Plans), Growth (Campaigns, Referrals, Reviews), Platform (APK, Reports, Security), Team (Hiring, Staff, UI Studio). Icons per item. Watermark and blob layer off by default, optional in UI Studio. |
| A4 Overview | Four equal cards, four 3D charts | One priority row: KPI strip as one bordered band with four cells. Charts in plain cards, one colour role per chart, no tilt. Expiry table first, charts below. |
| A5 Clients | Functional, heavy chrome | Focused table: search and filters in one bar, sticky header, status badges, row action "Open". |
| A6 Reviews | Stars text, functional | Keep. Rating summary as one band. |
| A7 Campaigns | Works | Form sections with helper text. |
| A8 Referrals | Works | Summary band plus doctors table. |
| A9 Cyber-Shield | Name and styling are theatrical | Rename module to "Security". Plain status rows: WAF, rate limit, lockouts, blocked list. |
| A10 Reports | Works | List of export types with one action each. |
| A11 Plans & Vouchers | Dense | Table plus side sheet for plan editor. |
| A12 APK & Feature Control | ✓ in options, dense | Checkbox options as proper checklist. Version card with live APK status. |
| A13–A14 Hiring, Staff | Works | Same table rules. Role preview stays. |
| A15 UI Studio | Offers the purple preset as default | Default preset becomes "Ivory Plum". Keep saved custom themes working. |
| A16 Toasts, modals | Glass | Flat white cards, plum border. |

### Android

| Screen | Problems | Redesign |
|---|---|---|
| D1–D4 Auth, onboarding | Protected | Report only. No change. |
| D5 Shell | Works | No change to navigation. Add reduce-motion respect. |
| D6–D21 Journeys | Gradients mostly gone, still some shared components and emoji | Replace orb gradients with a flat indigo circle with one hairline ring. Replace emoji in labels and chips with Material icons. Apply press animations to the remaining buttons (payment, review, wallet, family). |
| D22 Records & OCR | Works | Skeleton rows while OCR runs. |
| D23 Voice assistant | Gradient orb, colours | Flat orb, waveform bars in indigo. |
| D24–D25 Reminders, Settings | v1.6 profile photo done | Keep. Group settings rows under clear headings. |
| D26–D28 Family, dialogs, wallets | Emoji in chips, gradient celebration | Icon chips, flat celebration card with one accent line. |
| D29 Legacy dashboards | Unused, duplicate | Delete after approval. Confirm zero references, then remove files. |

---

## 6. Design system deliverables

The live preview file shows all of this visually:

- Palette swatches with contrast notes
- Type scale, web and phone
- Icon set sample and rules
- Spacing and radius scale
- Buttons: primary, secondary, quiet, destructive, with motion role
- Inputs: default, focus, error, disabled
- Cards, tables, badges, empty, loading, error states
- Navigation: website header, admin sidebar, Android bottom bar
- Motion table for the nine press roles
- Desktop and mobile mockups for website, admin overview, admin table, staff view
- Phone mockups for all four journeys, AI Care, Settings profile, Onboarding

---

## 7. Implementation plan (after approval)

| Phase | Work | Files |
|---|---|---|
| 1 | Tokens and shared CSS: one palette, one font pair, remove blobs/glass defaults | `admin-web/landing.css`, `admin-web/styles.css`, `admin-web/index.html`, `docs/DESIGN_SYSTEM.md` |
| 2 | Public website sections W1–W16 | `admin-web/views/publicLanding.js`, `landing.css` |
| 3 | Portal shell: sidebar groups, icons, topbar, default theme "Ivory Plum", watermark and motion default off | `admin-web/app.js`, `styles.css`, `watermark3d.js`, `motion3d.js` |
| 4 | Login gate text only (no logic, no endpoints) | `admin-web/app.js` `renderAuthGate` |
| 5 | Admin modules A4–A15 restyle | `admin-web/views/*.js`, `styles.css` |
| 6 | Staff view polish (same shell, permission scoped) | `admin-web/app.js`, `views/hiringAndStaff.js` |
| 7 | Android shared components: flat orb, icon replacements, remaining press animations, reduce motion | `AlexaBabyVoiceOrb.kt`, `SharedComponents.kt`, `MilestoneCelebrationOverlay.kt`, journey screens, `ReferEarnWalletCard.kt`, `MembershipPaymentDialog.kt`, `FamilyCompanionDashboardScreen.kt`, `IvfTimelineAndEmbryoComponents.kt` |
| 8 | Remove unused legacy dashboards (needs separate OK because files are deleted) | `PregnancyDashboardScreen.kt`, `FertilityDashboardScreen.kt`, `IvfTreatmentDashboardScreen.kt`, `PostpartumDashboardScreen.kt`, `MoreHubScreen.kt` |
| 9 | Checks: `node --test cloudflare-worker/test/worker.test.mjs`, `node --check` on admin-web and worker JS, `./gradlew :app:compileDebugKotlin`, manual auth smoke test on a non-production environment | CI |

No phase changes API routes, database schema, auth logic, payment flow, or Firebase config.

---

## 8. Risk report

| Change | Risk | Mitigation |
|---|---|---|
| Portal CSS token replacement | `styles.css` classes are used by all 12 modules and by dialogs. A missed variable can break one module. | Keep old variable names as aliases that point to new values. Restyle one module per commit. |
| Default theme change | Saved themes in D1 may still carry purple/pink. | Keep stored themes working. Change only the default for new sessions. |
| Login gate text | Text sits next to auth form. | Change strings only. Do not touch handlers, endpoints, Turnstile or Google flow. Test login on staging before deploy. |
| Watermark/motion defaults | `uiTheme` state keys are saved. | Keep keys and values valid. Only change the default. |
| Removing emoji strings | Some strings are used in copy arrays and exports. | Replace icon glyphs with icon nodes. Do not change test tags or labels used in logic. |
| Android orb and shared components | Shared across screens. | Compile after each component. Visual check on device needed. |
| Deleting legacy dashboards | If any deep link or preview calls them, build fails. | Grep for references first; compile; delete in one separate commit after approval. |
| Android version bump | Triggers APK release workflow. | Version bump only in the release step, with separate approval to publish. |
| Font change on web | One Google Fonts link removed. | Visual check on desktop and mobile; keep fallback stack. |

---

## 9. Open questions for the user

1. Should the admin portal default to the ivory/plum "Ivory Plum" theme, replacing "royal-lavender"?
2. Should unused legacy Android dashboards (D29) be deleted, or kept hidden for now?
3. Is there an Error Intelligence module that should be in the audit? It was not found in the repo.
4. Should the public website show only one download state (live APK or "coming soon"), never both?

---

## 10. Approval gate

No source file, config, APK, worker or deployment was changed in this step.
Only these new files were created:

- `design/audit-2026-12/audit-report.md`
- `design/audit-2026-12/redesign-preview.html`

Wait for explicit approval before starting phase 1.
