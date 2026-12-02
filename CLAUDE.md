@AGENTS.md
@CODE_RULES.md

## Claude Code specifics

- Persistent cross-session notes live under `.claude/memory/` (per-project, in this repo) and `~/.claude/memory/` (user-global). Use them for feature-specific lore that doesn't belong in the abstract `AGENTS.md`.
- During normal sessions only this file is loaded automatically; `AGENTS.md` and `CODE_RULES.md` are pulled in via the `@`-imports above. If you edit either, no further wiring is needed.
- For documentation-only tasks, the additional rules in `docs/AGENTS.md` also apply.
