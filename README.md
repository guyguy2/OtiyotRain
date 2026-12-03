# Otiyot Rain

A cute libGDX Android game for learning Hebrew cursive, for ages 5-8.

A picture and its word in print letters are shown on top. Cursive letters fall in bubbles. Tap them
in reading order (right to left) until the word is written in cursive.

- 75 words, 2 to 5 letters, no nikkud
- Points with a combo bonus, 1-3 stars per word, 5 words per level
- No game over: missed letters come back, and a glow hint helps after mistakes or a long wait
- Lookalike and final-form letters appear as distractors from level 4
- Sound effects, plus the word read aloud if the device has a Hebrew text-to-speech voice
  (tap the picture to hear it again)

## Build

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :app:testDebugUnitTest :app:assembleRelease
```

Release builds use the upload key from a git-ignored `keystore.properties` (or the
`ANDROID_KEYSTORE_*` environment variables) and fall back to the debug key without it.

## Privacy

No data collected, no ads, no internet permission. [Privacy policy](docs/privacy.html).

## Assets

- Words: `sim/Words.kt`. For a new word also add a line to `scripts/words.tsv`
  (`id`, Hebrew, emoji codepoint) and run `scripts/make-pictures.sh` (needs `rsvg-convert`).
- Sounds: `python3 scripts/make-sfx.py`
- Icons: `uv run --no-project --with pillow python3 scripts/make-icon.py`

## License

[MIT](LICENSE). Third-party fonts and art: [NOTICE.md](NOTICE.md).
