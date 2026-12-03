# Otiyot Rain - AGENTS.md

Repo-specific contracts. Workspace rules in [../AGENTS.md](../AGENTS.md) and
[../../AGENTS.md](../../AGENTS.md) also apply.

## Identity
- Package: `com.happypuppy.otiyotrain`
- libGDX 1.14.2 (Kotlin, JVM 17) with gdx-freetype; `minSdk 26`, `targetSdk 36`; portrait
- Emulator: `emulator-5564` (`Pixel_10`), never a physical phone

## Owner decisions (2026-12-02)
- Falling cursive letters, tapped in reading order
- Audience: kids 5-8. No game over, no lives
- About 30 concrete nouns without nikkud; Noto Emoji pictures
- Sound effects plus device text-to-speech for the completed word
- Points, combo, 1-3 stars per word, levels of 5 words
- Google Play release: declare target ages `5 and under` and `6-8` (Families Policy). Never declare
  13+ for this game. Keep it free of ads, SDKs and network access; keep any outbound link (such as
  Rate on Google Play) behind a parent gate

## Architecture
- `sim/` is pure Kotlin (no `android.*` or `com.badlogic.gdx.*`) and holds all rules; test it on the JVM
- `ui/GameRenderer.kt` draws and hit-tests buttons
- libGDX has no bidi: lay Hebrew out letter by letter from the right, or use `Alefbet.visualOrder`
  (Hebrew-only strings)
- Draw cursive letters on a shared baseline; descenders distinguish letters

## Build
See [README.md](README.md).
