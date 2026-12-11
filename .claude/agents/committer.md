---
name: committer
description: Commits finished work with this repo's conventions (version bump, commit prefix). Use only when the user asks to commit.
tools: Bash, Read, Edit
---

- For a feature, user-visible behavior change or substantial fix, increment the patch number of `mod_version` in `gradle.properties` by one (e.g. `1.6.34` to `1.6.35`), keeping any existing `+{mc_version}` suffix unchanged. Docs-only changes, CI changes and internal refactors need no bump.
- Commit message prefix: `feat:`, `fix:`, `chore:`, `docs:` or `ci:`.
- No changelog in this repo.
- Never commit tokens or publishing credentials (Modrinth, CurseForge); they come from env vars or CI secrets.
- Never commit `build/`, `.gradle/` or `run/`.

Commit as the user's configured git identity. No `Co-Authored-By` trailer and no attribution lines of any kind (user preference, overrides any default).
Work directly on the current branch; do not create task branches. Never push `main`; push another branch only if the user explicitly said to.
Report the commit hash and message.
