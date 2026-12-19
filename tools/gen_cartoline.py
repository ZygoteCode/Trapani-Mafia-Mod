#!/usr/bin/env python3
"""
The postcards of the Egadi (phase 9 [2]): Favignana with the quarries of tufa over a cove of clear water and the fort on Monte Santa Caterina; Levanzo, the white
houses round its little harbour under the bare hill; Marettimo, the mountain out of the sea, the village at its foot, the castle of Punta Troia on its cape. Painted
here pixel by pixel from what docs/studi/PROVINCIA_AGRO_ERICINO.md tells of them, not from a photograph.

    python -E tools/gen_cartoline.py

Writes the pictures of the screen of the day on the islands (viaggi, textures/gui/cartoline) and the icons of the postcards one brings home.
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "features", "viaggi", "main", "resources", "assets", "trapani_mafia")
GUI = os.path.join(ASSETS, "textures", "gui", "cartoline")
ITEMS = os.path.join(ASSETS, "textures", "item")
MODELS = os.path.join(ASSETS, "models", "item")
FONTS = os.path.join(ROOT, "src", "features", "arredi", "main", "resources", "assets", "trapani_mafia", "font")
W, H = 256, 144


def lerp(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def noise(x, y, s):
    v = math.sin(x * 12.9898 + y * 78.233 + s * 37.719) * 43758.5453
    return v - math.floor(v)


def smooth(x, s, octaves=4):
    """A line that goes up and down without corners: the profile of a hill."""
    out, amp, f = 0.0, 1.0, 1.0
    for k in range(octaves):
        a = math.floor(x * f)
        t = x * f - a
        t = t * t * (3 - 2 * t)
        out += amp * ((1 - t) * noise(a, k, s) + t * noise(a + 1, k, s))
        amp *= 0.5
        f *= 2.1
    return out / 1.9


def sky(img, top, low):
    px = img.load()
    for y in range(H):
        for x in range(W):
            px[x, y] = lerp(top, low, min(1, y / (H * 0.62)))


def sea(img, horizon, far, near, sparkle=0.0, seed=1):
    px = img.load()
    for y in range(horizon, H):
        t = (y - horizon) / (H - horizon)
        for x in range(W):
            c = lerp(far, near, t ** 0.8)
            ripple = math.sin(x * 0.21 + y * 1.7 + noise(x // 6, y, seed) * 3) * (0.03 + 0.05 * t)
            c = tuple(max(0, min(255, round(v * (1 + ripple)))) for v in c)
            if sparkle and noise(x, y, seed + 3) < sparkle * (1 - t) and y < horizon + 18:
                c = lerp(c, (255, 252, 236), 0.7)
            px[x, y] = c


def hill(img, base, height, x0, x1, colour, seed, rough=1.0, shade=None):
    """A hill from x0 to x1, its foot at base and its top so high: lighter towards the sun, on the left."""
    px = img.load()
    for x in range(max(0, x0), min(W, x1)):
        f = (x - x0) / max(1, x1 - x0)
        dome = math.sin(math.pi * f) ** 0.8
        top = base - height * dome * (0.75 + 0.5 * smooth(x / 30 * rough, seed))
        for y in range(max(0, int(top)), base):
            light = 1.06 - 0.18 * f - 0.08 * (y - top) / max(1, base - top)
            c = tuple(min(255, round(v * light * (0.95 + 0.1 * noise(x, y, seed)))) for v in colour)
            if shade and noise(x // 2, y // 2, seed + 7) < 0.22:
                c = lerp(c, shade, 0.5)
            px[x, y] = c


def words(img, text, colour=(250, 246, 232), size=17):
    """Saluti da ...: the old-fashioned italic of postcards, with a shadow."""
    draw = ImageDraw.Draw(img)
    font = ImageFont.truetype(os.path.join(FONTS, "corsivo.ttf"), size)
    draw.text((9, 9), text, font=font, fill=(30, 40, 60))
    draw.text((8, 8), text, font=font, fill=colour)


def frame(img):
    """The white border of a printed postcard, with its rounded corners."""
    px = img.load()
    for y in range(H):
        for x in range(W):
            if x < 3 or y < 3 or x >= W - 3 or y >= H - 3:
                px[x, y] = (246, 243, 234)


def favignana():
    img = Image.new("RGB", (W, H))
    sky(img, (96, 150, 214), (214, 230, 240))
    sea(img, 70, (52, 112, 168), (60, 168, 176), 0.05, 11)
    # the island far away, flat, with Monte Santa Caterina and its fort
    hill(img, 70, 26, 120, 230, (122, 128, 108), 12, 0.6)
    draw = ImageDraw.Draw(img)
    draw.rectangle((170, 46, 178, 50), fill=(196, 182, 150))
    draw.rectangle((172, 43, 176, 46), fill=(186, 172, 140))
    # the cove: water as clear as glass over the white bottom, its edge a curve; round it the quarries of tufa, cut in steps
    px = img.load()
    for y in range(80, H):
        t = (y - 80) / (H - 80)
        half = 44 + 34 * t + 7 * (smooth(y / 9, 14) - 0.5)
        for x in range(W):
            d = abs(x - 126)
            if d < half:
                px[x, y] = lerp((40, 160, 178), (164, 226, 214), t * (1 - d / half) ** 0.6)
                if d > half - 2:
                    px[x, y] = lerp(px[x, y], (236, 246, 240), 0.6)  # the foam on the stones
                continue
            # the rock: terraces whose top is lit, whose face is in the shade, cut by straight grooves
            row = int((y - 80 + 3 * smooth(x / 23, 15)) // 7)
            within = (y - 80 + 3 * smooth(x / 23, 15)) % 7
            base = (222, 198, 150) if within < 1.6 else (196, 170, 120)
            if int(x + row * 5) % 13 == 0 and within >= 1.6:
                base = (170, 146, 102)
            px[x, y] = lerp(base, (180, 156, 112), 0.25 * noise(x, y, 13))
    words(img, "Saluti da Favignana")
    frame(img)
    return img


def levanzo():
    img = Image.new("RGB", (W, H))
    sky(img, (110, 160, 220), (226, 234, 240))
    sea(img, 96, (46, 104, 160), (38, 92, 132), 0.06, 21)
    hill(img, 98, 64, -20, 280, (150, 140, 108), 22, 0.8, (122, 130, 88))
    # the white houses round the little harbour, their blue doors, the jetty and a boat
    draw = ImageDraw.Draw(img)
    rng = random.Random(23)
    for k in range(16):
        x = 70 + k * 8 + rng.randint(-2, 2)
        y = 84 + abs(k - 8) * 0.9 + rng.randint(-2, 2)
        w, h = rng.randint(6, 9), rng.randint(5, 8)
        draw.rectangle((x, y, x + w, y + h), fill=(246, 244, 238))
        draw.rectangle((x, y, x + w, y + 1), fill=(222, 214, 196))
        draw.rectangle((x + 2, y + h - 3, x + 3, y + h), fill=(54, 98, 160))
    draw.rectangle((112, 99, 170, 102), fill=(196, 186, 164))
    draw.polygon([(150, 112), (172, 112), (168, 118), (154, 118)], fill=(214, 70, 52))
    draw.line((161, 112, 161, 104), fill=(120, 90, 60))
    words(img, "Saluti da Levanzo")
    frame(img)
    return img


def marettimo():
    img = Image.new("RGB", (W, H))
    sky(img, (86, 140, 210), (218, 228, 236))
    sea(img, 104, (34, 84, 140), (30, 70, 116), 0.05, 31)
    # the mountain, green on its slopes, grey rock on its ridges
    hill(img, 104, 92, -10, 210, (104, 120, 86), 32, 1.3, (132, 132, 124))
    # the castle of Punta Troia on its cape to the right
    hill(img, 104, 22, 200, 262, (128, 124, 104), 33, 1.0)
    draw = ImageDraw.Draw(img)
    draw.rectangle((226, 74, 236, 84), fill=(200, 188, 160))
    draw.rectangle((228, 70, 234, 74), fill=(188, 176, 150))
    # the village at the foot of the mountain
    rng = random.Random(34)
    for k in range(12):
        x, y = 30 + k * 7 + rng.randint(-2, 2), 96 + rng.randint(-3, 3)
        draw.rectangle((x, y, x + 6, y + 6), fill=(244, 242, 236))
        draw.rectangle((x + 2, y + 3, x + 3, y + 6), fill=(48, 96, 150))
    words(img, "Saluti da Marettimo")
    frame(img)
    return img


def marsala():
    """The Stagnone of Marsala at sunset: the shallow lagoon, a mill with its sails, the white heaps of salt, Mozia low on the water."""
    img = Image.new("RGB", (W, H))
    sky(img, (122, 112, 168), (248, 188, 122))
    sea(img, 92, (226, 168, 122), (120, 140, 160), 0.07, 41)
    hill(img, 92, 7, 150, 250, (96, 104, 84), 42, 0.5)  # Mozia
    draw = ImageDraw.Draw(img)
    draw.rectangle((0, 112, W, H), fill=(196, 170, 150))
    px = img.load()
    for y in range(112, H):
        for x in range(W):
            if (x // 26 + y // 9) % 3 == 0:
                px[x, y] = lerp((176, 140, 150), (232, 214, 206), 0.3 + 0.2 * noise(x, y, 43))  # the basins, pink with the brine
    for k, (x, h) in enumerate(((30, 12), (52, 9), (72, 11))):
        draw.polygon([(x - h, 112), (x + h, 112), (x, 112 - h)], fill=(250, 248, 244))
        draw.polygon([(x - h, 112), (x - h + 3, 112), (x, 112 - h)], fill=(220, 214, 206))
    # the mill: a tower of stone, its cone, four sails
    draw.rectangle((104, 76, 116, 112), fill=(226, 208, 176))
    draw.polygon([(102, 76), (118, 76), (110, 68)], fill=(150, 110, 80))
    for a in range(4):
        ang = math.radians(a * 90 + 20)
        draw.line((110, 74, 110 + 20 * math.cos(ang), 74 + 20 * math.sin(ang)), fill=(90, 70, 50), width=2)
    words(img, "Saluti da Marsala")
    frame(img)
    return img


def icon(card, seed):
    """The postcard in the inventory: the picture, small, on its white card."""
    small = card.resize((14, 9), Image.Resampling.BOX)
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(3, 14):
        for x in range(1, 15):
            out.putpixel((x, y), (246, 243, 234, 255))
    for y in range(9):
        for x in range(12):
            c = small.getpixel((x + 1, y))
            out.putpixel((x + 2, y + 4), c + (255,))
    return out


if __name__ == "__main__":
    os.makedirs(GUI, exist_ok=True)
    os.makedirs(ITEMS, exist_ok=True)
    os.makedirs(MODELS, exist_ok=True)
    for n, (name, paint) in enumerate((("favignana", favignana), ("levanzo", levanzo), ("marettimo", marettimo), ("marsala", marsala))):
        card = paint()
        card.save(os.path.join(GUI, name + ".png"))
        icon(card, n).save(os.path.join(ITEMS, "cartolina_" + name + ".png"))
        with open(os.path.join(MODELS, "cartolina_" + name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            f.write('{"parent": "minecraft:item/generated", "textures": {"layer0": "trapani_mafia:item/cartolina_%s"}}\n' % name)
        with open(os.path.join(ASSETS, "items", "cartolina_" + name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            f.write('{\n  "model": {\n    "type": "minecraft:model",\n    "model": "trapani_mafia:item/cartolina_%s"\n  }\n}\n' % name)
        print(name)
