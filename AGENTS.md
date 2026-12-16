# Otiyot Rain - AGENTS.md

Repo-specific contract for **Otiyot Rain**. Workspace rules in [../AGENTS.md](../AGENTS.md) also apply.

## Identity
- **Package ID:** `com.happypuppy.otiyotrain` (`cicd/apps.json` alias: `otiyotrain`)
- **Stack:** libGDX (Kotlin, JVM 17) with `gdx-freetype`; `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`; `portrait`; zero `INTERNET` permission

## Owner Decisions (2026-12-02)
- Falling cursive letters, tapped in reading order (RTL); audience is kids 5-8 with no game over and no lives.
- 75 concrete nouns (`scripts/words.tsv`) without nikkud; Noto Emoji pictures; SFX plus device TTS for the completed word.
- Points, combo, 1-3 stars per word, levels of 5 words.
- **Google Play Families Policy:** Declare target ages `5 and under` and `6-8` (never `13+`); keep free of ads, SDKs, and network access; keep any outbound link behind `ParentGateChallenge`.

## Architecture & Invariants
- `sim/` is pure Kotlin (no `android.*` or `com.badlogic.gdx.*` imports) and holds all rules; test it on the JVM.
- `ui/GameRenderer.kt` draws and hit-tests buttons.
- libGDX has no bidi: lay Hebrew out letter by letter from the right or use `Alefbet.visualOrder` (Hebrew-only strings), and draw cursive letters on a shared baseline so descenders distinguish letters.

## Build & Verify
See [README.md](README.md) (`emulator-5564` for `Pixel_10`).

## Agent Execution

- Use subagents (`invoke_subagent`, `run_workflow`, `/swarm`) and/or Rex panes running separate `agy` instances (`rex split` / `rex window new ... -- agy -i "..."` or `agy -p "..."`) as needed when parallelism, context isolation, or a live monitorable session makes sense. Skip delegation for trivial edits; isolate concurrent writers via `workspace: "share"` or `git worktree add`, and follow `/Users/guy/dev/android/AGENTS.md` (Section 4) and `android-orchestration`.
- Prompt the user **one decision or action at a time** (multiple choice via `ask_question` when available, with `(Recommended)` first and a brief reason; see `/Users/guy/dev/android/AGENTS.md` Section 5).
- **UI Controls:** Prefer clear, recognizable icons over text labels in buttons, toolbars, and compact controls whenever the meaning is obvious (pair icon-only controls with localized `contentDescription`, tooltips where helpful, and `>= 48.dp` touch targets; keep concise text only when an icon alone would be ambiguous).
