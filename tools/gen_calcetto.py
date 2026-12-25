#!/usr/bin/env python3
"""
The table football seen from above, with its men and its ball (phase 23 [NC3-116]): two and a quarter pixels a centimetre.

    python -P -E tools/gen_calcetto.py [out.png]      textures/gui/calcetto/campo.png (320 x 224: the table 298 x 181 at 0,0; the men and the ball in the row at y 184), and a larger picture to look at

The field begins 14 pixels inside the frame and is 270 x 153, the 120 x 68 centimetres of Calcetto.java. Nothing on it is of a maker.
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "usi", "client", "resources", "assets", "trapani_mafia", "textures", "gui", "calcetto", "campo.png")
FW, FH, EDGE = 270, 153, 14
W, H = FW + 2 * EDGE, FH + 2 * EDGE
BIG = 4  # everything is drawn four times as large and brought down


def shade(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c[:3])


def table(rng):
    img = Image.new("RGBA", (W * BIG, H * BIG), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    s = BIG
    d.rounded_rectangle((0, 0, W * s - 1, H * s - 1), 9 * s, fill=(74, 44, 26, 255))
    d.rounded_rectangle((2 * s, 2 * s, (W - 2) * s - 1, (H - 2) * s - 1), 7 * s, fill=(122, 76, 44, 255))
    d.rounded_rectangle((5 * s, 5 * s, (W - 5) * s - 1, (H - 5) * s - 1), 5 * s, fill=(140, 90, 52, 255))
    for y in range(6, H - 6):  # the grain of the frame
        if y % 2 == 0:
            a = rng.uniform(0.9, 1.08)
            d.line((6 * s, y * s, (W - 6) * s, y * s), fill=shade((140, 90, 52), a) + (255,), width=s)
    d.rectangle(((EDGE - 3) * s, (EDGE - 3) * s, (W - EDGE + 3) * s - 1, (H - EDGE + 3) * s - 1), fill=(38, 26, 18, 255))
    x0, y0 = EDGE * s, EDGE * s
    d.rectangle((x0, y0, (EDGE + FW) * s - 1, (EDGE + FH) * s - 1), fill=(46, 128, 74, 255))
    for k in range(10):  # the bands of the field
        if k % 2:
            d.rectangle((x0 + k * FW * s // 10, y0, x0 + (k + 1) * FW * s // 10 - 1, y0 + FH * s - 1), fill=(52, 138, 80, 255))
    white, line = (232, 240, 228, 255), int(1.4 * s)
    cx, cy = x0 + FW * s // 2, y0 + FH * s // 2
    d.line((cx, y0, cx, y0 + FH * s), fill=white, width=line)
    r = 22 * s
    d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=white, width=line)
    d.ellipse((cx - 2 * s, cy - 2 * s, cx + 2 * s, cy + 2 * s), fill=white)
    for side in (0, 1):
        for deep, half in ((40, 52), (18, 34)):
            a = x0 if side == 0 else x0 + (FW - deep) * s
            d.rectangle((a, cy - half * s, a + deep * s, cy + half * s), outline=white, width=line)
        # the goal: a dark mouth in the frame, eleven centimetres either way from the middle
        g = int(11 * 2.25 * s)
        a = (EDGE - 9) * s if side == 0 else (EDGE + FW) * s
        d.rectangle((a, cy - g, a + 9 * s - 1, cy + g), fill=(18, 14, 12, 255))
        for k in range(-5, 6):
            d.line((a, cy + k * g // 5, a + 9 * s, cy + k * g // 5), fill=(70, 62, 56, 255), width=max(1, s // 3))
        d.rectangle((a, cy - g - s, a + 9 * s - 1, cy - g), fill=(226, 60, 50, 255) if side == 0 else (60, 118, 212, 255))
        d.rectangle((a, cy + g, a + 9 * s - 1, cy + g + s), fill=(226, 60, 50, 255) if side == 0 else (60, 118, 212, 255))
    img = img.resize((W, H), Image.LANCZOS)
    px = img.load()
    for y in range(EDGE, EDGE + FH):  # the light over the middle, and the wear of many afternoons
        for x in range(EDGE, EDGE + FW):
            f = 1.12 - 0.3 * math.hypot((x - W / 2) / W, (y - H / 2) / H) + rng.uniform(-0.02, 0.02)
            f *= 0.8 if min(x - EDGE, y - EDGE) < 3 else 1
            px[x, y] = shade(px[x, y], f) + (255,)
    for _ in range(46):
        x, y = EDGE + rng.randrange(4, FW - 14), EDGE + rng.randrange(4, FH - 4)
        for k in range(rng.randrange(3, 10)):
            px[x + k, y] = shade(px[x + k, y], 1.12) + (255,)
    return img


def man(shirt, kick):
    """One of the men from above, looking right: head, shoulders, the block of the feet; in a kick the feet go forward."""
    s, img = 8, Image.new("RGBA", (22 * 8, 14 * 8), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    dark, light = shade(shirt, 0.62) + (255,), shade(shirt, 1.25) + (255,)
    d.ellipse((4 * s, 3 * s, 18 * s, 13.4 * s), fill=(0, 0, 0, 46))
    foot = {0: (8, 13), 1: (11, 17), 2: (13, 21)}[kick]
    d.rounded_rectangle((foot[0] * s, 4.6 * s, foot[1] * s, 9.4 * s), s, fill=(34, 30, 30, 255))
    d.rounded_rectangle((foot[0] * s, 4.6 * s, (foot[1] - 1.6) * s, 9.4 * s), s, fill=(236, 232, 222, 255))
    d.rounded_rectangle((5.2 * s, 1.2 * s, 11.6 * s, 12.8 * s), 2.4 * s, fill=dark)
    d.rounded_rectangle((5.8 * s, 1.8 * s, 11 * s, 12.2 * s), 2 * s, fill=shirt + (255,))
    d.rectangle((6 * s, 6.4 * s, 10.8 * s, 7.6 * s), fill=light)
    d.ellipse((5.9 * s, 4.4 * s, 11.1 * s, 9.6 * s), fill=(58, 38, 26, 255))
    d.ellipse((7.6 * s, 5 * s, 11.2 * s, 9 * s), fill=(222, 172, 132, 255))
    return img.resize((22, 14), Image.LANCZOS)


def ball():
    s, img = 8, Image.new("RGBA", (12 * 8, 12 * 8), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse((2.6 * s, 3.4 * s, 11.4 * s, 11.6 * s), fill=(0, 0, 0, 70))
    d.ellipse((1.4 * s, 1.4 * s, 9.8 * s, 9.8 * s), fill=(206, 202, 190, 255))
    d.ellipse((1.9 * s, 1.7 * s, 9 * s, 8.8 * s), fill=(246, 244, 236, 255))
    d.ellipse((3.4 * s, 2.8 * s, 5.6 * s, 4.8 * s), fill=(255, 255, 255, 255))
    return img.resize((12, 12), Image.LANCZOS)


def handle(colour):
    s, img = 8, Image.new("RGBA", (8 * 8, 16 * 8), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((s, 0, 7 * s, 16 * s - 1), 2.4 * s, fill=(26, 24, 26, 255))
    d.rounded_rectangle((2 * s, s, 4 * s, 15 * s), s, fill=(74, 70, 74, 255))
    d.rectangle((s, 0, 7 * s, 2 * s), fill=colour + (255,))
    return img.resize((8, 16), Image.LANCZOS)


def main():
    rng = random.Random(116)
    sheet = Image.new("RGBA", (320, 224), (0, 0, 0, 0))
    sheet.paste(table(rng), (0, 0))
    red, blue = (214, 58, 48), (52, 108, 204)
    for k in range(3):
        sheet.paste(man(red, k), (24 * k, 184))
        sheet.paste(man(blue, k).transpose(Image.FLIP_LEFT_RIGHT), (72 + 24 * k, 184))
    sheet.paste(ball(), (144, 184))
    sheet.paste(handle(red), (160, 184))
    sheet.paste(handle(blue).transpose(Image.FLIP_TOP_BOTTOM), (170, 184))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    sheet.save(OUT, optimize=True)
    if len(sys.argv) > 1:
        back = Image.new("RGBA", sheet.size, (52, 44, 40, 255))
        back.alpha_composite(sheet)
        back.resize((960, 672), Image.NEAREST).convert("RGB").save(sys.argv[1])
    print(OUT)


if __name__ == "__main__":
    main()
