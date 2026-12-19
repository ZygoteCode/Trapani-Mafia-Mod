#!/usr/bin/env python3
"""
The billiard table of the club seen from above, with its balls and pins: one pixel a centimetre.

    python -P -E tools/gen_biliardo.py [out.png]      textures/gui/biliardo/panno.png (320 x 200: the table 312 x 170 at 0,0; the balls and the pins in the row at y 176), and a larger one to look at

The cloth begins 14 pixels inside the frame and is 284 x 142, as Biliardo.java has it.
"""
import math
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "usi", "client", "resources", "assets", "trapani_mafia", "textures", "gui", "biliardo", "panno.png")
W, H, EDGE = 312, 170, 14


def shade(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c)


def table(img, rng):
    walnut, cloth, rail, brass, ivory = (104, 62, 36), (34, 112, 84), (28, 96, 72), (214, 176, 88), (240, 232, 208)
    for y in range(H):
        for x in range(W):
            e = min(x, y, W - 1 - x, H - 1 - y)
            corner = min(math.hypot(x - a, y - b) for a in (7, W - 8) for b in (7, H - 8))
            outside = (x < 7 or x > W - 8) and (y < 7 or y > H - 8) and corner > 7.4
            if outside:
                continue
            if e >= EDGE:  # the cloth, with its nap
                c = shade(cloth, 1 + 0.02 * math.sin(x * 0.11 + y * 0.07) + rng.uniform(-0.022, 0.022))
                lamp = 1.1 - 0.16 * math.hypot((x - W / 2) / W, (y - H / 2) / H) * 1.6  # the light over the middle
                c = shade(c, lamp)
            elif e >= EDGE - 4:  # the cushions: light on the side of the lamp
                c = shade(rail, 1.28 if e == EDGE - 4 else 0.82 if e == EDGE - 1 else 1.02)
            elif e == EDGE - 5:
                c = shade(walnut, 0.5)
            else:  # the frame, its grain along the sides
                along = x if min(y, H - 1 - y) < min(x, W - 1 - x) else y
                across = y if along == x else x
                c = shade(walnut, (1.32 if e == 0 else 0.78 if e == EDGE - 6 else 1) * (1 + 0.1 * math.sin(along * 0.05 + across * 1.9) + rng.uniform(-0.03, 0.03)))
            img.putpixel((x, y), c + (255,))
    # the marks to aim by: eight parts along, four across
    for k in range(1, 8):
        for y in (4, H - 5):
            diamond(img, EDGE + round(284 * k / 8), y, ivory)
    for k in range(1, 4):
        for x in (4, W - 5):
            diamond(img, x, EDGE + round(142 * k / 4), ivory)
    for x, y in ((6, 6), (W - 7, 6), (6, H - 7), (W - 7, H - 7)):
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                img.putpixel((x + dx, y + dy), shade(brass, 1.15 if dx + dy < 0 else 0.85) + (255,))
    # where the balls begin, where the pins stand
    for px, pz in ((0.22, 0.5), (0.78, 0.3), (0.86, 0.62)):
        x, y = EDGE + round(284 * px), EDGE + round(142 * pz)
        img.putpixel((x, y), shade(cloth, 1.5) + (255,))
    cx, cy = EDGE + 142, EDGE + 71
    for dx, dy in ((0, 0), (8, 0), (-8, 0), (0, 8), (0, -8)):
        img.putpixel((cx + dx, cy + dy), shade(cloth, 0.6) + (255,))


def diamond(img, x, y, c):
    for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        img.putpixel((x + dx, y + dy), shade(c, 1.0 if (dx, dy) == (0, 0) else 0.82) + (255,))


def ball(img, x, y, c):
    """Eight pixels across, its light at the top left."""
    for j in range(8):
        for i in range(8):
            d = math.hypot(i - 3.5, j - 3.5)
            if d < 4.1:
                light = math.hypot(i - 2.2, j - 2.2)
                img.putpixel((x + i, y + j), (255, 255, 255, 255) if light < 0.8 else shade(c, 1.12 - light * 0.11 - (0.18 if d > 3.4 else 0)) + (255,))


def pin(img, x, y, c):
    art = [".ccc.", "cLccc", "ccccd", "cccdd", ".ddd."]
    for j, row in enumerate(art):
        for i, k in enumerate(row):
            if k != ".":
                img.putpixel((x + i, y + j), shade(c, {"c": 1.0, "L": 1.3, "d": 0.72}[k]) + (255,))


def fallen(img, x, y, c):
    for i in range(9):
        for j in range(3):
            if not (i in (0, 8) and j != 1):
                img.putpixel((x + i, y + j), shade(c, (1.0, 0.86, 0.66)[j] * (0.7 if i in (3, 5) else 1)) + (255,))


if __name__ == "__main__":
    rng = random.Random(7)
    sheet = Image.new("RGBA", (320, 200), (0, 0, 0, 0))
    table(sheet, rng)
    for k, c in enumerate(((244, 242, 232), (240, 196, 48), (200, 40, 36))):
        ball(sheet, 2 + k * 12, 176, c)
    for j in range(8):  # the shadow under a ball
        for i in range(8):
            d = math.hypot(i - 3.5, j - 3.5)
            if d < 4:
                sheet.putpixel((38 + i, 176 + j), (0, 0, 0, round(110 * (1 - d / 5))))
    red, white = (206, 44, 38), (240, 236, 220)
    pin(sheet, 50, 176, red)
    pin(sheet, 58, 176, white)
    fallen(sheet, 66, 176, red)
    fallen(sheet, 78, 176, white)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    sheet.save(OUT)
    print(OUT)
    if len(sys.argv) > 1:
        page = Image.new("RGB", sheet.size, (60, 60, 66))
        page.paste(sheet, (0, 0), sheet)
        page.resize((1280, 800), Image.NEAREST).save(sys.argv[1])
