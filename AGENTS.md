# Agent instructions — Maa See Care

Two design skills are installed in `.agents/skills/` for UI/UX work.

## Skills

1. **unslop** (`.agents/skills/unslop/SKILL.md`) — audits AI-looking UI and fixes it in ordered passes: spacing, color, icons, copy, type, layout, details, visuals, motion. Use it before polishing or redesigning screens.
2. **ui-ux-pro-max** (`.agents/skills/ui-ux-pro-max/SKILL.md`) — searchable design database (styles, palettes, fonts, UX rules, stack guidance). Before building or reviewing UI, run its search script from the repo root:

```bash
python .agents/skills/ui-ux-pro-max/scripts/search.py "<product/UI description>" --design-system -p "Maa See Care"
```

Use both for any UI/UX task: query `ui-ux-pro-max` for design direction, apply `unslop` to remove generic AI patterns, then implement in the project's existing Jetpack Compose style.

## Product rules

- Do not touch login/signup screens.
- Do not touch the "I'm Pregnant" journey screens/sections.
- Keep existing journeys, data and safety flows intact.
