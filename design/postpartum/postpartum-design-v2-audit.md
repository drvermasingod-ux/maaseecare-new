# Postpartum Mother UI audit and redesign (pending approval)

Tools used: `unslop` audit + passes, `ui-ux-pro-max` design system search and mobile pre-delivery checklist.

## Direction

- **Product:** Postpartum recovery and newborn care for Indian mothers.
- **Character:** Unhurried, exact, mother-led.
- **World:** Warm linen and morning light; indigo ink; dusty rose wrap.
- **Moments:** The AI-generated mother-and-baby hero illustration and the recovery day rule.
- **Signature:** Quiet "Day 12 of 42" counter in tabular text, not a badge or gradient pill.

## Audit findings in the old design

| Area | Sign found | Fix applied |
| --- | --- | --- |
| Color | Purple-to-pink gradients on AI entry, scan card, avatars, mic button and orb | Solid indigo accent; quiet warm paper surfaces; hairlines |
| Color | Glowing gradient orb on AI Care and pulsing loop | Static solid accent circle, no glow, no loop |
| Color | Rainbow icon chips on every tile (blue, rose, amber, indigo, sage) | One icon colour role; semantic colour only for warnings and status |
| Icons | Baby emoji in the Home hero and emoji art in cards | Real AI-generated mother-and-baby illustration + one outlined Material icon set |
| Copy | Greeting headline "Namaste, Priya / Aaj tum kaise ho?" | Screen name "Postpartum care" and plain context text |
| Copy | Question-mark suggestion chips and leftover "Baby AI" copy | Short sentence-case labels and "Postpartum AI" everywhere |
| Type | 7.5sp to 9.5sp labels, uppercase tracked labels, heavy 700+ weights | 12sp minimum meta, 13-14sp body, 15-16sp titles, weights 500-600 |
| Spacing | 6-10dp gaps and mixed paddings, small tap targets | 4dp rhythm, 16dp gutter, 56dp rows, 48dp controls |
| Layout | Four loud colored tiles plus duplicate rows, "Top 4" pills | One quiet Today summary card, clean list rows, no count pills |
| Accessibility | Muted text at 8sp, touch targets 34-40dp | Readable contrast and 48dp minimum touch targets |

## Also changed

- Report scan card: solid indigo surface, 48dp buttons, 13-16sp text.
- AI Care: flat header mark, static voice button, 12sp context chip, calmer copy.
- More: solid indigo avatar.
- Unchanged: login, signup, I'm Pregnant journey, data flows, SOS flow.

## Verification

- `./gradlew :app:compileDebugKotlin` -> BUILD SUCCESSFUL
- Preview: `repo/design/postpartum/postpartum-design-v2.html`
- Image: `repo/design/postpartum/postpartum-design-v2.png`

## Status

Local changes only. Not committed or pushed. Wait for user approval to push to `main` and release APK.


## Four-journey unslop pass (v1.6)

Checked all four journeys with `unslop` and `ui-ux-pro-max`.

- Removed purple/pink gradients from Home heroes, AI cards, AI Care header/mic/orb, Report scan cards and More avatars. Replaced with solid indigo accent and quiet paper surfaces.
- Removed the pulsing gradient orb loop on Conceive, IVF and Pregnancy AI Care. Voice orb is static.
- Raised all tiny labels (7.5-10.5sp) to 11sp minimum across the 16 journey screens.
- Replaced greeting headers ("Namaste, name / How are you today?") with screen titles: I'm Pregnant, Try to Conceive, IUI / IVF care, Postpartum care.
- Renamed Baby AI to Pregnancy AI, removed check-mark emoji from labels.
- Profile photo: Settings > Profile & Language now shows the avatar and has a Change photo button (system photo picker, saved locally). Avatar also shows in More and Home headers.
- Added nine distinct press animations (scale, sink, lift, tilt, squeeze, bounce, slide, rotate, pop) in `PressAnimations.kt`; applied per button role across Home, quick tiles, AI entry, rows, SOS, settings card and profile buttons.
- Report and AI Care cards: solid indigo, 48dp touch targets where changed.

APK 1.6 (versionCode 7) built by GitHub Actions and uploaded to the live worker.
