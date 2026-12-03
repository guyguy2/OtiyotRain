#!/usr/bin/env python3
"""Render the launcher and store icons: a cursive alef in a bubble under a sky.

Run: uv run --no-project --with pillow python3 scripts/make-icon.py
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
FONT = ROOT / "app/src/main/assets/fonts/cursive.ttf"
RES = ROOT / "app/src/main/res"
STORE = ROOT / "docs/store-assets"
SIZE = 1728  # 4x the xxxhdpi adaptive canvas

SKY_TOP, SKY_BOTTOM = (126, 202, 255), (222, 243, 255)
INK, PINK, CREAM, WHITE = (106, 47, 184), (255, 194, 212), (255, 241, 166), (255, 255, 255)


def background():
    image = Image.new("RGBA", (SIZE, SIZE))
    draw = ImageDraw.Draw(image)
    for y in range(SIZE):
        t = y / (SIZE - 1)
        colour = tuple(round(a + (b - a) * t) for a, b in zip(SKY_TOP, SKY_BOTTOM))
        draw.line([(0, y), (SIZE, y)], fill=colour + (255,))
    return image


def circle(draw, x, y, radius, fill):
    draw.ellipse([x - radius, y - radius, x + radius, y + radius], fill=fill)


def alef(draw, x, y, height, fill):
    font = ImageFont.truetype(str(FONT), height * 2)
    left, top, right, bottom = font.getbbox("א")
    font = ImageFont.truetype(str(FONT), round(height * 2 * height / (bottom - top)))
    left, top, right, bottom = font.getbbox("א")
    draw.text((x - (left + right) / 2, y - (top + bottom) / 2), "א", font=font, fill=fill,
              stroke_width=SIZE // 200, stroke_fill=fill)


def foreground():
    image = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    middle = SIZE // 2
    radius = round(SIZE * 0.29)
    circle(draw, middle, middle, radius, WHITE)
    circle(draw, middle, middle, radius - SIZE // 48, PINK)
    circle(draw, middle - radius * 0.45, middle - radius * 0.52, radius * 0.13, WHITE)
    circle(draw, middle + radius * 0.82, middle - radius * 0.82, radius * 0.2, CREAM)
    circle(draw, middle - radius * 0.92, middle + radius * 0.68, radius * 0.15, CREAM)
    alef(draw, middle, middle, round(radius * 1.05), INK)
    return image


def monochrome():
    image = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    alef(draw, SIZE // 2, SIZE // 2, round(SIZE * 0.38), WHITE)
    return image


def main():
    layers = {"background": background(), "foreground": foreground(), "monochrome": monochrome()}
    for density, pixels in {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}.items():
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        for name, layer in layers.items():
            layer.resize((pixels, pixels), Image.LANCZOS).save(folder / f"ic_launcher_{name}.png")
    # The store icon shows the visible part of the adaptive canvas (the middle 72 of 108).
    flat = Image.alpha_composite(layers["background"], layers["foreground"])
    margin = SIZE // 6
    STORE.mkdir(parents=True, exist_ok=True)
    flat.crop((margin, margin, SIZE - margin, SIZE - margin)).resize((512, 512), Image.LANCZOS).save(
        STORE / "icon_512.png")


if __name__ == "__main__":
    main()
