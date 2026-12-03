#!/usr/bin/env bash
# Renders Noto Emoji SVGs (see NOTICE.md for license) listed in words.tsv to 384px PNG assets.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
out="$here/../app/src/main/assets/pictures"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
base="https://raw.githubusercontent.com/googlefonts/noto-emoji/main/2D/svg"
while IFS=$'\t' read -r id _ code; do
  [[ "${1:-}" != "--force" && -f "$out/$id.png" ]] && continue
  curl -fsSL "$base/emoji_u${code}.svg" -o "$tmp/$id.svg"
  rsvg-convert -w 384 -h 384 --keep-aspect-ratio "$tmp/$id.svg" -o "$out/$id.png"
done < "$here/words.tsv"
