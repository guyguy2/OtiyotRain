# Third-party assets

The MIT license covers the code. These assets keep their own licenses.

| Asset | Source | License |
|---|---|---|
| `assets/fonts/print.ttf` (Varela Round) | github.com/google/fonts `ofl/varelaround` | OFL 1.1, `app/src/main/assets/licenses/VarelaRound-OFL.txt` |
| `assets/fonts/cursive.ttf` (Gveret Levin) | github.com/google/fonts `ofl/gveretlevin` | OFL 1.1, `app/src/main/assets/licenses/GveretLevin-OFL.txt` |
| `assets/pictures/*.png` except `puppy.png` | github.com/googlefonts/noto-emoji `2D/svg` | Apache 2.0, see below |
| `assets/pictures/puppy.png` | HappyPuppyApps studio mascot | Studio asset, not MIT |
| `assets/images/happy_puppy_logo.png` | HappyPuppyApps studio mascot | Studio asset, not MIT |
| `res/drawable-nodpi/happy_puppy_logo_badge.webp` | HappyPuppyApps studio badge | Studio asset, not MIT |
| `res/drawable-xxxhdpi/splash_branding_happy_puppy.webp` | HappyPuppyApps studio splash branding | Studio asset, not MIT |
| Launcher and store icons | Drawn by `scripts/make-icon.py` with Gveret Levin | MIT, same as the code |
| `assets/sfx/*.wav` | Synthesized by `scripts/make-sfx.py` | MIT, same as the code |

Noto Emoji: the pictures are rendered from `2D/svg`, which carries its own Apache License 2.0
notice (`app/src/main/assets/licenses/NotoEmoji-LICENSE.txt`, checked 2026-12-02). Full text:
`app/src/main/assets/licenses/Apache-2.0.txt`.

Code libraries: libGDX and Kotlin (Apache 2.0). gdx-freetype includes the FreeType library: portions
of this software are copyright The FreeType Project (www.freetype.org). All rights reserved.

The same notices are available in the app under `About -> Open-source licenses`.
