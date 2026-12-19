#!/usr/bin/env python3
"""
The cookery notebook of the house: squared paper, a cloth cover, the ring of a coffee cup, a spot of oil, a ribbon.

    python -P -E tools/gen_quaderno.py [out.png]      textures/gui/cucina/quaderno.png (320 x 212: the notebook 312 x 208 at 0,0), and a larger one to look at

The left page goes from x 8 to 153, the right one from x 159 to 304, both from y 8 to 200.
"""
import math
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "usi", "client", "resources", "assets", "trapani_mafia", "textures", "gui", "cucina", "quaderno.png")
W, H = 312, 208


def shade(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c[:3])


def mix(a, b, t):
    return tuple(round(a[k] + (b[k] - a[k]) * t) for k in range(3))


def main():
    img = Image.new("RGBA", (320, 212), (0, 0, 0, 0))
    rng = random.Random(8)
    red, white, paper, blue, margin = (170, 48, 44), (236, 224, 204), (246, 238, 216), (176, 196, 216), (214, 120, 112)
    for y in range(H):
        for x in range(W):
            e = min(x, y, W - 1 - x, H - 1 - y)
            corner = min(math.hypot(x - a, y - b) for a in (5, W - 6) for b in (5, H - 6))
            if (x < 5 or x > W - 6) and (y < 5 or y > H - 6) and corner > 5.4:
                continue
            if e < 1:
                c = shade(red, 0.45)
            elif x < 7 or x > W - 8 or y < 7 or y > H - 8:  # the cover: a tea towel in red and white checks
                a, b = (x // 4) % 2, (y // 4) % 2
                c = shade(red if a and b else mix(red, white, 0.5) if a or b else white, 1 + rng.uniform(-0.04, 0.04))
            else:
                c = shade(paper, 1 + rng.uniform(-0.012, 0.012))
                if (x - 2) % 7 == 0 or (y - 3) % 7 == 0:
                    c = mix(c, blue, 0.42)
                if x in (20, W - 21):
                    c = mix(c, margin, 0.7)
                # the pages bend towards the stitching, and the light goes
                d = abs(x - (W - 1) / 2)
                if d < 22:
                    c = shade(c, 1 - 0.42 * (1 - d / 22) ** 2.2)
                if d < 0.8:
                    c = (120, 92, 70)
                far = min(x - 7, W - 8 - x, y - 7, H - 8 - y)
                if far < 2:  # the other pages under this one
                    c = shade(c, 0.86 if far == 0 else 0.95)
                age = math.hypot((d - 150) / 60, (abs(y - H / 2) - 100) / 60)
                if age < 1:
                    c = mix(c, (214, 182, 126), 0.28 * (1 - age))
            img.putpixel((x, y), c + (255,))
    # the thread of the stitching
    for y in range(16, H - 16):
        if y % 14 < 8:
            img.putpixel((W // 2, y), (236, 226, 206, 255))
    # a cup of coffee has stood here
    for y in range(H):
        for x in range(W):
            if min(x, y, W - 1 - x, H - 1 - y) < 8:
                continue
            d, a = math.hypot(x - 268, y - 178), math.atan2(y - 178, x - 268)
            t = math.exp(-((d - 17) / 1.1) ** 2) * (0.34 + 0.2 * math.sin(a * 2 + 1)) + (0.06 if d < 17 else 0)
            for ox, oy, r, s in ((36, 182, 9, 0.16), (48, 190, 4, 0.14), (214, 20, 6, 0.12)):  # and some oil has fallen
                q = math.hypot(x - ox, y - oy) * (1 + 0.12 * math.sin(math.atan2(y - oy, x - ox) * 3))
                t = max(t, s if q < r else s * 1.6 * math.exp(-((q - r) / 0.8) ** 2))
            if t > 0.02:
                img.putpixel((x, y), mix(img.getpixel((x, y)), (136, 92, 46), min(0.5, t)) + (255,))
    # the ribbon, out of the top and of the bottom
    for y in list(range(0, 9)) + list(range(H - 10, H + 4)):
        for x in range(160, 166):
            if y > H - 1 and abs(x - 162.5) < (y - H + 1) * 0.8:
                continue
            img.putpixel((x, y), shade((62, 110, 158), 1.16 if x == 161 else 0.8 if x == 165 else 1) + (255,))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    img.save(OUT)
    print(OUT)
    if len(sys.argv) > 1:
        back = Image.new("RGBA", img.size, (52, 60, 66, 255))
        back.alpha_composite(img)
        back.resize((img.width * 3, img.height * 3), Image.NEAREST).convert("RGB").save(sys.argv[1])


if __name__ == "__main__":
    main()
