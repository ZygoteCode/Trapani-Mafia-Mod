#!/usr/bin/env python3
"""
What one reads in the street and in the offices, close up: the notice board with its sheets, the panel of the bus stop, the cash machine.

    python -P -E tools/gen_avvisi.py [folder]      textures/gui/avvisi/{bacheca,palina,bancomat}.png, and larger ones to look at

bacheca   528 x 212: the board 320 x 212 at 0,0; the sheets, 98 x 92 each: white at 326,0, yellow at 428,0, squared at 326,96, pink at 428,96 (with the strips to tear off)
palina    224 x 216: the panel 220 x 212 at 0,0: the blue head is 34 high, a row every 22 from y 44
bancomat  264 x 216: the machine 260 x 212 at 0,0: its screen goes from 46,30 to 214,130; the buttons beside it are 22 x 14 at x 18 and 220, y 38, 62, 86, 110; the keys are only drawn
"""
import math
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "usi", "client", "resources", "assets", "trapani_mafia", "textures", "gui", "avvisi")


def shade(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c[:3])


def mix(a, b, t):
    return tuple(round(a[k] + (b[k] - a[k]) * t) for k in range(3))


def put(img, x, y, c, a=255):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), tuple(c[:3]) + (a,))


def rect(img, x0, y0, x1, y1, c):
    for y in range(y0, y1):
        for x in range(x0, x1):
            put(img, x, y, c)


# ---------------------------------------------------------------------- the notice board

def pin(img, x, y, c):
    for dx, dy, f in ((0, 0, 1.0), (1, 0, 1.0), (2, 0, 0.8), (0, 1, 1.0), (1, 1, 0.92), (2, 1, 0.74), (0, 2, 0.8), (1, 2, 0.74), (2, 2, 0.6)):
        put(img, x + dx, y + dy, shade(c, f))
    put(img, x, y, mix(c, (255, 255, 255), 0.65))
    for k in range(3):  # its shadow on the paper
        put(img, x + 3 + k, y + 3 + k // 2, (120, 104, 84), 150 - 40 * k)


def sheet(img, ox, oy, paper, pins, rng, lines=None, strips=False):
    w, h = 98, 92
    for y in range(h):
        for x in range(w):
            if x + y < 3 and rng.random() < 0.5:
                continue
            if strips and y >= h - 15:
                if x % 12 == 11 or (x // 12 == 5 and y > h - 13):  # cut, and one has been torn off
                    continue
            c = shade(paper, 1 + rng.uniform(-0.015, 0.015))
            if lines == "quadretti" and (x % 6 == 4 or y % 6 == 2):
                c = mix(c, (150, 178, 208), 0.45)
            if lines == "righe" and y % 9 == 8 and y > 16:
                c = mix(c, (150, 178, 208), 0.25)
            curl = math.hypot(x - w, y - h)
            if curl < 14:  # a corner that has lifted
                c = shade(c, 0.8 + curl / 70)
            if y > h - 3 or x > w - 2:
                c = shade(c, 0.84)
            if y < 1 or x < 1:
                c = shade(c, 1.05)
            if abs(y - h / 2) < 0.6:  # it had been folded
                c = shade(c, 0.95)
            put(img, ox + x, oy + y, c)
    for x, c in pins:
        pin(img, ox + x, oy + 2, c)


def bacheca():
    img = Image.new("RGBA", (528, 212), (0, 0, 0, 0))
    rng = random.Random(5)
    wood, cork = (120, 74, 42), (186, 138, 88)
    w, h = 320, 212
    for y in range(h):
        for x in range(w):
            e = min(x, y, w - 1 - x, h - 1 - y)
            if e < 9:  # the frame
                side = min(y, h - 1 - y) < min(x, w - 1 - x)
                along, across = (x, y) if side else (y, x)
                c = shade(wood, (1.3 if e == 0 else 0.62 if e == 8 else 0.86 if e == 7 else 1.0) * (1 + 0.1 * math.sin(along * 0.07 + across * 1.7) + rng.uniform(-0.03, 0.03)))
                if abs(min(x, w - 1 - x) - min(y, h - 1 - y)) < 1:
                    c = shade(c, 0.74)
            else:
                c = shade(cork, 1 + rng.uniform(-0.07, 0.07))
                if rng.random() < 0.06:
                    c = shade(cork, rng.choice((0.72, 0.8, 1.16)))
                if e < 13:
                    c = shade(c, 0.78 + 0.05 * (e - 9))
            put(img, x, y, c)
    for _ in range(46):  # the holes of all the pins there have been
        x, y = rng.randint(14, w - 15), rng.randint(14, h - 15)
        put(img, x, y, shade(cork, 0.5))
        put(img, x + 1, y + 1, shade(cork, 1.2))
    for _ in range(5):  # and the corners of the sheets that have been torn away
        x, y = rng.randint(20, w - 30), rng.randint(20, h - 30)
        for dy in range(5):
            for dx in range(6 - dy):
                put(img, x + dx, y + dy, shade((232, 226, 210), 1 - 0.03 * dy))
        pin(img, x, y, (206, 190, 60))
    red, blue, green, gold = (206, 52, 44), (52, 104, 190), (58, 150, 84), (222, 178, 60)
    sheet(img, 326, 0, (244, 242, 234), [(47, red)], rng, "righe")
    sheet(img, 428, 0, (250, 232, 140), [(4, blue), (90, blue)], rng)
    sheet(img, 326, 96, (238, 242, 240), [(4, green), (90, gold)], rng, "quadretti")
    sheet(img, 428, 96, (246, 204, 206), [(47, gold)], rng, None, True)
    return img


# ---------------------------------------------------------------------- the bus stop

def palina():
    img = Image.new("RGBA", (224, 216), (0, 0, 0, 0))
    rng = random.Random(11)
    w, h, steel, blue, white = 220, 212, (150, 156, 162), (28, 74, 140), (238, 240, 238)
    for y in range(h):
        for x in range(w):
            e = min(x, y, w - 1 - x, h - 1 - y)
            corner = min(math.hypot(x - a, y - b) for a in (6, w - 7) for b in (6, h - 7))
            if (x < 6 or x > w - 7) and (y < 6 or y > h - 7) and corner > 6.4:
                continue
            if e < 5:
                c = shade(steel, (1.25 if e == 0 and (y == 0 or x == 0) else 0.6 if e == 4 else 0.9 if e == 3 else 1.04) + rng.uniform(-0.03, 0.03))
            elif y < 39:
                c = shade(blue, 1.1 - 0.006 * y + rng.uniform(-0.02, 0.02))
                if y == 38:
                    c = shade(blue, 0.6)
            else:
                c = shade(white, 1 - 0.0004 * y + rng.uniform(-0.01, 0.01))
                k = (y - 44) // 22
                if 0 <= k < 6 and k % 2 == 1:
                    c = mix(c, (200, 214, 230), 0.5)
                if y > 178:
                    c = mix(c, (206, 208, 204), 0.6)
                if y == 178:
                    c = (150, 156, 160)
            put(img, x, y, c)
    # the bus in a square, as on the signs
    ox, oy = 12, 10
    rect(img, ox, oy, ox + 24, oy + 24, (240, 242, 240))
    for y in range(24):
        for x in range(24):
            inside = 4 <= x < 20 and 4 <= y < 18
            c = None
            if inside and not ((x in (4, 19)) and y in (4, 17)):
                c = blue
                if 6 <= y < 11 and 6 <= x < 18 and x != 12:
                    c = (206, 222, 236)
                if y == 14 and x in (6, 7, 16, 17):
                    c = (250, 214, 90)
            if 18 <= y < 21 and (6 <= x < 9 or 15 <= x < 18):
                c = (30, 34, 40)
            if c:
                put(img, ox + x, oy + y, c)
    # rust from the screws, a sticker that somebody has scratched, a name written with a key
    for sx, sy in ((7, 7), (w - 8, 7), (7, h - 8), (w - 8, h - 8)):
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            put(img, sx + dx - 1, sy + dy - 1, (96, 100, 106))
        put(img, sx - 1, sy - 1, (210, 214, 218))
        for k in range(rng.randint(8, 16)):
            x, y = sx, sy + 2 + k
            if y < h - 4:
                put(img, x, y, mix(img.getpixel((x, y)), (150, 82, 40), 0.5 - k * 0.03))
    for y in range(184, 203):
        for x in range(176, 208):
            if rng.random() < 0.62 and math.hypot((x - 192) / 16, (y - 193) / 9.5) < 1:
                put(img, x, y, mix((214, 92, 60), (236, 236, 230), rng.random() * 0.5))
    return img


# ---------------------------------------------------------------------- the cash machine

def bancomat():
    img = Image.new("RGBA", (264, 216), (0, 0, 0, 0))
    rng = random.Random(3)
    w, h, body, trim = 260, 212, (206, 210, 208), (28, 96, 88)
    for y in range(h):
        streak = rng.uniform(-0.012, 0.012)
        for x in range(w):
            e = min(x, y, w - 1 - x, h - 1 - y)
            corner = min(math.hypot(x - a, y - b) for a in (8, w - 9) for b in (8, h - 9))
            if (x < 8 or x > w - 9) and (y < 8 or y > h - 9) and corner > 8.4:
                continue
            c = shade(body, 1 + streak + rng.uniform(-0.01, 0.01) - 0.0005 * y)
            if y < 20:
                c = shade(trim, 1.12 - 0.012 * y)
                if y == 19:
                    c = shade(trim, 0.6)
            if e == 0:
                c = shade(c, 0.55)
            elif e == 1:
                c = shade(c, 1.16 if y == 1 or x == 1 else 0.82)
            put(img, x, y, c)
    # the glass
    for y in range(24, 137):
        for x in range(40, 221):
            e = min(x - 40, y - 24, 220 - x, 136 - y)
            if e < 6:
                put(img, x, y, shade((92, 98, 100), (0.7 if e == 0 else 1.1 if e == 5 else 0.9) + (0.12 if y - 24 == e else 0)))
            else:
                c = mix((16, 58, 66), (10, 36, 46), (y - 30) / 100)
                if (y - 30) % 2:
                    c = shade(c, 0.93)
                if (x - 46) + (y - 30) * 1.6 < 46:  # the reflection of the street
                    c = mix(c, (140, 190, 196), 0.1)
                put(img, x, y, c)
    # the buttons beside it, each with its mark towards the glass
    for x0 in (18, 220):
        for y0 in (38, 62, 86, 110):
            for y in range(14):
                for x in range(22):
                    e = min(x, y, 21 - x, 13 - y)
                    put(img, x0 + x, y0 + y, (58, 62, 66) if e == 0 else shade((226, 228, 224), 1.08 if y == 1 else 0.82 if y == 12 else 1))
            for k in range(3):
                tip = x0 + (13 - k if x0 > 100 else 8 + k)
                for d in range(-k, k + 1):
                    put(img, tip if x0 < 100 else x0 + 8 + k, y0 + 6 + d, (60, 120, 112)) if x0 > 100 else put(img, x0 + 13 - k, y0 + 6 + d, (60, 120, 112))
    # the keys, worn where the numbers are pressed most
    keys = ["123A", "456B", "789C", "*0#E"]
    for r, row in enumerate(keys):
        for k, ch in enumerate(row):
            x0, y0 = 52 + k * 21, 145 + r * 15
            face = {"A": (206, 66, 54), "B": (226, 182, 62), "C": (206, 206, 200), "E": (66, 152, 86)}.get(ch, (224, 226, 224))
            for y in range(12):
                for x in range(18):
                    e = min(x, y, 17 - x, 11 - y)
                    put(img, x0 + x, y0 + y, (66, 70, 74) if e == 0 else shade(face, 1.1 if y == 1 else 0.8 if y == 10 else 1 + rng.uniform(-0.02, 0.02)))
            glyph = {"1": ("010", "110", "010", "010", "111"), "2": ("110", "001", "010", "100", "111"), "3": ("110", "001", "010", "001", "110"), "4": ("101", "101", "111", "001", "001"),
                     "5": ("111", "100", "110", "001", "110"), "6": ("011", "100", "110", "101", "010"), "7": ("111", "001", "010", "010", "010"), "8": ("010", "101", "010", "101", "010"),
                     "9": ("010", "101", "011", "001", "110"), "0": ("010", "101", "101", "101", "010"), "*": ("000", "101", "010", "101", "000"), "#": ("101", "111", "101", "111", "101")}.get(ch)
            for gy, line in enumerate(glyph or ()):
                for gx, on in enumerate(line):
                    if on == "1":
                        put(img, x0 + 7 + gx, y0 + 3 + gy, (40, 44, 48) if ch not in "58" else (108, 112, 114))
    # where the card goes, with its light, and where the notes come out
    rect(img, 150, 146, 206, 158, (70, 74, 78)); rect(img, 152, 148, 204, 156, (24, 26, 28)); rect(img, 156, 151, 200, 153, (6, 8, 8))
    rect(img, 209, 149, 213, 155, (86, 214, 120)); put(img, 209, 149, (200, 255, 210))
    rect(img, 144, 170, 228, 196, (70, 74, 78)); rect(img, 146, 172, 226, 194, (34, 36, 40))
    for y in range(172, 194):
        for x in range(146, 226):
            if y > 188:
                put(img, x, y, shade((150, 154, 156), 1.1 - 0.05 * (y - 188)))
            elif 180 <= y < 183:
                put(img, x, y, (8, 9, 10))
    # somebody has left gum, somebody a sticker of a saint of their own
    for dx in range(4):
        for dy in range(3):
            put(img, 22 + dx, 150 + dy, (226, 150, 170))
    for y in range(162, 186):
        for x in range(16, 36):
            e = min(x - 16, y - 162, 35 - x, 185 - y)
            put(img, x, y, (236, 226, 190) if e > 0 else (196, 176, 120))
    for y in range(166, 182):  # a lemon
        for x in range(19, 33):
            if math.hypot((x - 26) / 6, (y - 174) / 5) < 1:
                put(img, x, y, shade((246, 214, 60), 1.1 - 0.03 * (y - 168)))
    put(img, 25, 168, (84, 140, 60)); put(img, 26, 167, (84, 140, 60)); put(img, 27, 168, (84, 140, 60))
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, img in (("bacheca", bacheca()), ("palina", palina()), ("bancomat", bancomat())):
        img.save(os.path.join(OUT, name + ".png"))
        if len(sys.argv) > 1:
            back = Image.new("RGBA", img.size, (52, 60, 66, 255))
            back.alpha_composite(img)
            back.resize((img.width * 2, img.height * 2), Image.NEAREST).convert("RGB").save(os.path.join(sys.argv[1], "avvisi-" + name + ".png"))
    print(OUT)


if __name__ == "__main__":
    main()
