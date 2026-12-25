# Maa See Care — Design System Documentation (v2.0)

Designed for a calm, clinically credible Indian maternal and fertility healthcare platform.

## 1. Brand Color Tokens (`admin-web/landing.css`)

| Token | Value | Usage | Contrast Note |
|---|---|---|---|
| `--msc-ivory` | `#FCF9F7` | Primary page canvas | Calm warm off-white, zero glare |
| `--msc-surface` | `#FFFFFF` | Cards, panels, inputs | Crisp elevation against ivory |
| `--msc-surface-tint` | `#F6EEF1` | Subtle tinted panels, alternating bands | Restrained blush undertone |
| `--msc-plum` | `#2E0F29` | Primary brand emphasis, headings, dark sections | >14:1 on ivory |
| `--msc-plum-deep` | `#1F091C` | Footer base & dark hero accents | High authority |
| `--msc-rose` | `#B52354` | Primary action CTA & active link accents | ≥5.6:1 with white text (WCAG AA) |
| `--msc-rose-hover` | `#961B44` | Hover/active state for rose CTAs | ≥7.1:1 with white text |
| `--msc-rose-soft` | `#F9E9EE` | Subtle icon tint & highlight surfaces | Never garish |
| `--msc-ink` | `#281425` | Primary body copy | >13:1 on ivory/white |
| `--msc-ink-muted` | `#574252` | Secondary copy, captions, footnotes | ≥7.4:1 on ivory (WCAG AA/AAA) |
| `--msc-line` | `#E3DAE2` | Hairline borders & dividers | Crisp 1px structural rhythm |
| `--msc-line-strong` | `#CBBCC9` | Hover border & outline buttons | Clear focus affordance |
| `--msc-sage-bg` / `--msc-sage-ink` | `#E8F3EE` / `#175B3E` | Verified/PCPNDT safe status indicators | ≥6.8:1 contrast |
| `--msc-ochre-bg` / `--msc-ochre-ink` | `#FBF1DE` / `#7C4D06` | Pending/advisory notices | ≥5.8:1 contrast |

## 2. Typography Pairing

- **Display / Editorial Serif (`--msc-serif`)**: `Playfair Display` (600, 700), Georgia fallback. Reserved strictly for emotional brand headlines, section titles, pull quotes, and plan pricing figures.
- **UI / Body Sans (`--msc-sans`)**: `Plus Jakarta Sans` (400, 500, 600, 700), system-ui fallback. Used for navigation, body copy, checklists, forms, disclaimers, metadata, and dashboards.
- **Fluid Scale**:
  - Hero `h1`: `clamp(2.25rem, 4.4vw, 3.6rem)` / line-height `1.08`
  - Section `h2`: `clamp(1.75rem, 3.1vw, 2.5rem)` / line-height `1.16`
  - Card `h3`: `clamp(1.2rem, 1.8vw, 1.45rem)` / line-height `1.28`
  - Body: `1rem` (`16px`) / line-height `1.65`, measure capped at `62ch`
  - Micro/Disclaimer: `0.8125rem` (`13px`) / line-height `1.55`

## 3. Spacing Scale (8px Base Grid)

- `--msc-space-1`: `4px`
- `--msc-space-2`: `8px`
- `--msc-space-3`: `12px`
- `--msc-space-4`: `16px`
- `--msc-space-5`: `24px`
- `--msc-space-6`: `32px`
- `--msc-space-7`: `48px`
- `--msc-space-8`: `64px`
- `--msc-space-9`: `88px`

## 4. Radius & Elevation (Restrained Healthcare Aesthetic)

- **Radii** (avoiding excessive pills and over-rounded bubbles):
  - Buttons / Inputs / Nav items: `10px` (`--msc-r-sm`)
  - Checklist / Preview rows: `12px` (`--msc-r-md`)
  - Cards & Media frames: `18px` (`--msc-r-lg`)
  - Dark banner & Modal sheet: `22px` (`--msc-r-xl`)
  - Status badges & circular brand emblem only: `999px`
- **Elevation**:
  - Hairline-first: `1px solid var(--msc-line)` on flat cards
  - `--msc-shadow-soft`: `0 8px 24px -12px rgba(46, 15, 41, 0.12)`
  - `--msc-shadow-lift`: `0 18px 40px -16px rgba(46, 15, 41, 0.18)` (hover/hero/modal only)

## 5. Responsive Breakpoints

- Mobile-first base (`320px–639px`): single column, full-width touch targets (≥44px height)
- Small tablet / large phone (`640px+`): 2-column compact lists, expanded spacing
- Tablet / landscape (`860px+`): 2-column split layouts & journey feature grids
- Desktop (`1080px+`): full inline header navigation, asymmetric 12-col editorial layouts, `1200px` max container

## 6. Component & Journey Differentiation Rules

- **4 Healthcare Journeys** intentionally vary in visual treatment (not 4 identical cards):
  1. **Pregnancy Care** — featured horizontal editorial banner spanning full width on desktop with serene womb illustration panel (`womb-sphere.jpg`).
  2. **Trying to Conceive** — tinted blush-ivory botanical card paired with the lotus cycle artwork (`journey-ttc.jpg`).
  3. **IVF & IUI Treatment** — deep plum clinical contrast card highlighting structured stage timelines and reminders (`journey-ivf.jpg`).
  4. **Postpartum & Newborn** — warm ivory nurture card featuring mother-and-baby watercolor art (`journey-postpartum.jpg`).
- **Buttons**: Primary (solid `--msc-rose`), Secondary (1.5px `--msc-line-strong` outline), Quiet link (underline on hover), Dark-band primary (solid `--msc-plum`).

## 7. Motion & Accessibility Rules

- Subtle, hardware-accelerated transitions (`opacity`, `transform`) capped at `220ms–320ms`.
- Zero continuous distracting bouncing on reading surfaces or text containers.
- Full `@media (prefers-reduced-motion: reduce)` override disables all animations and smooth scrolling.
- Skip link, semantic `<header>` / `<nav>` / `<main>` / `<footer>` landmarks, `:focus-visible` plum/rose outlines, `aria-expanded` drawer controls, Escape-dismissible `role="dialog"` modal, and `loading="lazy"` below the fold.
