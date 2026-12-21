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


def san_vito():
    """San Vito Lo Capo on the 15th of June: the white bay under Monte Monaco, the sanctuary like a fortress, the boats of the landing of the saints."""
    img = Image.new("RGB", (W, H))
    sky(img, (92, 156, 220), (200, 226, 244))
    hill(img, 96, 70, 150, 256, (176, 150, 120), 51, 0.8, (150, 126, 98))  # Monte Monaco
    sea(img, 96, (40, 140, 186), (70, 196, 206), 0.06, 52)
    draw = ImageDraw.Draw(img)
    draw.polygon([(0, 122), (90, 108), (180, 116), (256, 112), (256, 144), (0, 144)], fill=(242, 232, 206))  # the beach
    draw.rectangle((40, 92, 74, 108), fill=(236, 226, 202))  # the sanctuary, square like a fort
    draw.rectangle((52, 82, 62, 92), fill=(230, 218, 192))
    draw.polygon([(51, 82), (63, 82), (57, 76)], fill=(200, 150, 90))
    for k, x in enumerate((110, 136, 164)):
        draw.polygon([(x, 104), (x + 16, 104), (x + 13, 108), (x + 3, 108)], fill=(200, 60, 50) if k % 2 else (40, 90, 160))
        draw.line((x + 8, 104, x + 8, 96), fill=(240, 240, 236), width=1)
        draw.polygon([(x + 8, 96), (x + 8, 102), (x + 14, 101)], fill=(250, 246, 236))
    words(img, "Saluti da San Vito")
    frame(img)
    return img


def castellammare():
    """Castellammare del Golfo, the feast of the Madonna del Soccorso: the castle on its rock in the sea, the harbour, the boats in procession with their flags."""
    img = Image.new("RGB", (W, H))
    sky(img, (240, 168, 110), (250, 220, 170))
    hill(img, 88, 34, 120, 256, (150, 130, 108), 61, 0.9)
    sea(img, 88, (90, 120, 150), (40, 86, 130), 0.05, 62)
    draw = ImageDraw.Draw(img)
    draw.polygon([(30, 112), (96, 112), (88, 98), (40, 98)], fill=(140, 120, 100))  # the rock
    draw.rectangle((44, 78, 84, 98), fill=(206, 178, 140))  # the castle
    draw.rectangle((50, 70, 60, 78), fill=(196, 168, 130))
    for x in range(44, 84, 6):
        draw.rectangle((x, 75, x + 3, 78), fill=(206, 178, 140))
    for k, x in enumerate((120, 146, 172, 198, 224)):
        y = 108 + (k % 2) * 6
        draw.polygon([(x, y), (x + 18, y), (x + 15, y + 5), (x + 3, y + 5)], fill=(236, 236, 230))
        draw.line((x + 9, y, x + 9, y - 10), fill=(80, 70, 60), width=1)
        draw.rectangle((x + 10, y - 10, x + 16, y - 6), fill=(30, 80, 170) if k % 2 else (240, 240, 240))
    words(img, "Saluti da Castellammare")
    frame(img)
    return img


def mazara():
    """Mazara del Vallo by night, the Festino of San Vito: the cathedral lit, the torches of the procession along the river, the fishing boats."""
    img = Image.new("RGB", (W, H))
    sky(img, (14, 18, 46), (44, 40, 86))
    px = img.load()
    for k in range(40):
        x, y = int(noise(k, 1, 71) * W), int(noise(k, 2, 72) * 60)
        px[x, y] = (230, 230, 210)
    sea(img, 104, (20, 30, 60), (12, 18, 40), 0.0, 73)
    draw = ImageDraw.Draw(img)
    draw.rectangle((0, 70, 256, 104), fill=(36, 34, 52))  # the houses in the dark
    draw.rectangle((96, 50, 150, 104), fill=(214, 176, 110))  # the cathedral, lit
    draw.polygon([(94, 50), (152, 50), (123, 34)], fill=(196, 156, 96))
    draw.ellipse((112, 24, 134, 46), fill=(206, 168, 104))  # the dome
    for x in range(100, 150, 8):
        draw.rectangle((x, 64, x + 3, 74), fill=(110, 70, 40))
    for k in range(18):
        x = 10 + k * 13
        draw.ellipse((x, 98, x + 3, 101), fill=(255, 196, 90))  # the torches along the river
        draw.line((x + 1, 101, x + 1, 106), fill=(90, 70, 50), width=1)
    for k, x in enumerate((20, 190)):
        draw.polygon([(x, 116), (x + 44, 116), (x + 38, 124), (x + 6, 124)], fill=(220, 220, 214))
        draw.rectangle((x + 14, 108, x + 26, 116), fill=(70, 110, 170))
    words(img, "Saluti da Mazara del Vallo")
    frame(img)
    return img


def cous_cous():
    """The Cous Cous Fest at San Vito Lo Capo: the stalls under the awnings in the square by the sea, the great bowls, Monte Monaco behind, the evening light."""
    img = Image.new("RGB", (W, H))
    sky(img, (238, 150, 98), (250, 214, 160))
    hill(img, 90, 60, 160, 256, (170, 130, 104), 81, 0.8, (140, 104, 84))
    sea(img, 90, (200, 150, 110), (90, 150, 180), 0.05, 82)
    draw = ImageDraw.Draw(img)
    draw.rectangle((0, 104, 256, 144), fill=(226, 206, 170))  # the square
    for k, x in enumerate((10, 70, 130, 190)):
        colour = ((200, 60, 50), (40, 120, 90), (220, 160, 40), (60, 90, 170))[k]
        draw.polygon([(x, 84), (x + 54, 84), (x + 50, 92), (x + 4, 92)], fill=colour)  # the awning
        draw.rectangle((x + 4, 92, x + 50, 112), fill=(236, 226, 206))
        draw.ellipse((x + 12, 102, x + 42, 114), fill=(196, 120, 60))  # the bowl
        draw.ellipse((x + 16, 100, x + 38, 108), fill=(236, 196, 110))  # the couscous
    words(img, "Cous Cous Fest")
    frame(img)
    return img


def custonaci():
    """The living nativity in the Grotta Mangiapane at Custonaci: the mouth of the great cave, the little village of the old trades lit by lanterns, the night."""
    img = Image.new("RGB", (W, H))
    sky(img, (10, 14, 36), (30, 34, 70))
    px = img.load()
    for k in range(30):
        x, y = int(noise(k, 4, 91) * W), int(noise(k, 5, 92) * 40)
        px[x, y] = (240, 236, 210)
    draw = ImageDraw.Draw(img)
    draw.polygon([(0, 144), (0, 40), (60, 20), (196, 22), (256, 44), (256, 144)], fill=(92, 82, 70))  # the mountain
    draw.ellipse((40, 42, 216, 150), fill=(40, 30, 26))  # the mouth of the cave
    for k, (x, w) in enumerate(((60, 30), (100, 26), (136, 32), (176, 26))):
        draw.rectangle((x, 104, x + w, 128), fill=(196, 170, 130))  # the little houses
        draw.rectangle((x + w // 2 - 3, 114, x + w // 2 + 3, 128), fill=(70, 50, 36))
        draw.ellipse((x + 2, 98, x + 7, 103), fill=(255, 200, 100))  # a lantern
    draw.ellipse((118, 78, 140, 98), fill=(255, 226, 150))  # the light of the Nativity
    draw.ellipse((124, 84, 134, 94), fill=(255, 246, 210))
    words(img, "Presepe vivente di Custonaci", size=14)
    frame(img)
    return img


def paese(name, coastal, sign, seed):
    """The postcard of a comune of the province, painted from what kind of place it is: the sea or the hills, the town with its bell tower and
    its dome, and the sign of the place when it has one (the temple of Segesta, the Cretto of Burri, the columns of Selinunte, the dammusi)."""
    rnd = random.Random(seed)
    img = Image.new("RGB", (W, H))
    evening = rnd.random() < 0.35
    sky(img, (236, 150, 104) if evening else (96, 156, 214), (250, 216, 170) if evening else (206, 228, 244))
    horizon = 96 if coastal else 104
    if coastal:
        hill(img, horizon, 30 + rnd.randint(0, 30), rnd.randint(-40, 120), 256 + rnd.randint(0, 60), (150, 136, 112), seed + 1, 0.8)
        sea(img, horizon, (60, 130, 180) if not evening else (200, 150, 110), (50, 110, 160), 0.05, seed + 2)
    else:
        hill(img, horizon + 6, 34, -30, 140, (138, 150, 98), seed + 3, 1.2)
        hill(img, horizon + 10, 28, 90, 290, (150, 140, 96), seed + 4, 1.0)
        px = img.load()
        for y in range(horizon, H):
            for x in range(W):
                t = (y - horizon) / (H - horizon)
                base = lerp((176, 168, 110), (150, 128, 84), t)
                if (x + y * 3) // 7 % 5 == 0:  # the rows of the vineyards
                    base = lerp(base, (98, 118, 60), 0.5)
                px[x, y] = base
    draw = ImageDraw.Draw(img)
    # the town: houses of tufa in a heap, the bell tower, the dome
    tx = rnd.randint(40, 150)
    ground = horizon + (4 if coastal else 2)
    for k in range(16):
        w, h = rnd.randint(8, 16), rnd.randint(7, 15)
        x = tx + rnd.randint(-36, 52)
        tone = rnd.choice([(232, 214, 176), (222, 200, 160), (240, 228, 200), (214, 186, 146)])
        draw.rectangle((x, ground - h, x + w, ground), fill=tone)
        draw.rectangle((x + 2, ground - h + 3, x + 4, ground - h + 5), fill=(90, 70, 50))
    draw.rectangle((tx + 10, ground - 34, tx + 18, ground), fill=(214, 190, 150))  # bell tower
    draw.polygon([(tx + 9, ground - 34), (tx + 19, ground - 34), (tx + 14, ground - 42)], fill=(176, 120, 80))
    draw.ellipse((tx + 26, ground - 30, tx + 44, ground - 14), fill=(206, 176, 120))  # the dome of the mother church
    draw.rectangle((tx + 26, ground - 22, tx + 44, ground), fill=(226, 204, 166))
    if sign == "segesta":
        bx = 168
        draw.rectangle((bx, 70, bx + 66, 74), fill=(214, 186, 140))
        draw.polygon([(bx - 2, 70), (bx + 68, 70), (bx + 33, 60)], fill=(204, 176, 130))
        for k in range(7):
            draw.rectangle((bx + 2 + k * 10, 74, bx + 6 + k * 10, 98), fill=(226, 200, 156))
    elif sign == "cretto":
        for y in range(104, 136, 9):
            for x in range(110, 236, 14):
                draw.rectangle((x, y, x + 11, y + 6), fill=(242, 240, 232))
    elif sign == "selinunte":
        # the hill of the temples above the beach, sand and dry grass under the columns
        draw.polygon([(132, 108), (140, 99), (232, 99), (244, 108)], fill=(206, 186, 140))
        draw.rectangle((132, 104, 244, 110), fill=(190, 170, 124))
        for k in range(6):
            h = rnd.randint(16, 30)
            draw.rectangle((150 + k * 12, 100 - h, 156 + k * 12, 100), fill=(220, 196, 150))
        draw.rectangle((146, 100, 224, 104), fill=(200, 176, 132))
    elif sign == "dammusi":
        # the black lava shore, the terraces, the white domes on the dark stone
        draw.polygon([(126, 112), (138, 96), (250, 92), (256, 112)], fill=(58, 54, 52))
        for k in range(4):
            x = 142 + k * 26
            draw.rectangle((x, 86, x + 20, 100), fill=(84, 78, 72))
            draw.rectangle((x + 8, 92, x + 12, 100), fill=(40, 36, 34))
            draw.ellipse((x + 1, 79, x + 19, 93), fill=(244, 242, 234))
    elif sign == "castello":
        # the castle above the town: a square keep with its battlements and a round tower
        cx = min(tx + 70, 200)
        draw.rectangle((cx, ground - 40, cx + 22, ground - 6), fill=(196, 174, 136))
        for k in range(5):
            draw.rectangle((cx + k * 5, ground - 44, cx + k * 5 + 2, ground - 40), fill=(196, 174, 136))
        draw.rectangle((cx + 22, ground - 30, cx + 34, ground - 6), fill=(186, 164, 126))
        draw.ellipse((cx + 30, ground - 38, cx + 44, ground - 26), fill=(204, 182, 144))
        draw.rectangle((cx + 30, ground - 32, cx + 44, ground - 6), fill=(204, 182, 144))
        for k in range(3):
            draw.rectangle((cx + 31 + k * 5, ground - 41, cx + 33 + k * 5, ground - 36), fill=(204, 182, 144))
        draw.rectangle((cx + 8, ground - 30, cx + 11, ground - 25), fill=(70, 58, 46))
        draw.rectangle((cx + 35, ground - 24, cx + 38, ground - 20), fill=(70, 58, 46))
    elif sign == "mulino":
        # a mill of the salt pans with its sails, and the heaps of salt under their tiles
        for k in range(4):
            draw.polygon([(150 + k * 24, 122), (162 + k * 24, 108), (174 + k * 24, 122)], fill=(236, 232, 226))
            draw.line((150 + k * 24, 122, 162 + k * 24, 108), fill=(196, 122, 84), width=2)
        draw.polygon([(196, 104), (199, 70), (213, 70), (216, 104)], fill=(226, 206, 168))
        draw.polygon([(197, 70), (206, 58), (215, 70)], fill=(182, 74, 54))
        for k in range(6):
            a = math.pi * 2 * k / 6 + 0.3
            draw.line((206, 72, 206 + 22 * math.cos(a), 72 + 22 * math.sin(a)), fill=(120, 92, 66), width=1)
            draw.polygon([(206 + 7 * math.cos(a), 72 + 7 * math.sin(a)), (206 + 21 * math.cos(a), 72 + 21 * math.sin(a)), (206 + 18 * math.cos(a + 0.26), 72 + 18 * math.sin(a + 0.26))], fill=(244, 240, 230))
        draw.rectangle((203, 92, 209, 104), fill=(96, 72, 50))
    elif sign == "baglio":
        # a fortified farm: the high wall, the gate with its arch, the tower, two palms
        draw.rectangle((150, 88, 236, 112), fill=(218, 194, 150))
        draw.rectangle((186, 76, 200, 112), fill=(206, 180, 136))
        draw.polygon([(150, 88), (236, 88), (230, 82), (156, 82)], fill=(188, 116, 78))
        draw.rectangle((188, 98, 198, 112), fill=(92, 66, 44))
        draw.ellipse((188, 93, 198, 103), fill=(92, 66, 44))
        for x in (160, 224):
            draw.line((x, 112, x + 1, 70), fill=(120, 96, 66), width=2)
            for k in range(7):
                a = math.pi * (1.05 + k * 0.15)
                draw.line((x + 1, 70, x + 1 + 11 * math.cos(a), 70 + 8 * math.sin(a) + abs(math.cos(a)) * 5), fill=(74, 116, 58), width=1)
    elif sign == "vetta":
        # a town on a rock over the sea, with its castle on the edge and a scarf of fog
        hill(img, horizon + 14, 62, 60, 330, (132, 126, 112), seed + 9, 1.5)
        draw = ImageDraw.Draw(img)
        for k in range(12):
            x = 128 + k * 9
            draw.rectangle((x, 60 - rnd.randint(0, 7), x + 7, 70), fill=rnd.choice([(196, 188, 170), (182, 172, 152), (210, 200, 180)]))
        draw.rectangle((214, 44, 232, 66), fill=(170, 162, 146))
        for k in range(4):
            draw.rectangle((214 + k * 5, 41, 216 + k * 5, 44), fill=(170, 162, 146))
        draw.rectangle((146, 40, 152, 62), fill=(186, 176, 156))
        for k in range(3):
            draw.ellipse((90 + k * 44, 76 + k % 2 * 5, 170 + k * 44, 86 + k % 2 * 5), fill=(236, 238, 240))
    elif sign == "ruderi":
        # the old town left after the earthquake of 1968: walls without roofs on the hill, grass in the rooms
        for k in range(9):
            x = 150 + k * 10 + rnd.randint(-2, 2)
            h = rnd.randint(6, 18)
            base = ground - 10 - (k % 3) * 3
            draw.rectangle((x, base - h, x + 7, base), fill=(206, 200, 186))
            draw.rectangle((x + 2, base - h + 3, x + 4, base - h + 6), fill=(150, 150, 140))
            if k % 2 == 0:
                draw.polygon([(x, base - h), (x + 7, base - h), (x + 7, base - h + 4)], fill=(138, 150, 98))
    words(img, "Saluti da " + name if len(name) < 20 else name, size=17 if len(name) < 14 else 14)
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
    for n, (name, paint) in enumerate((("favignana", favignana), ("levanzo", levanzo), ("marettimo", marettimo), ("marsala", marsala),
                                    ("san_vito", san_vito), ("castellammare", castellammare), ("mazara", mazara), ("cous_cous", cous_cous), ("custonaci", custonaci),
                                    # the comuni round Trapani, that have a stop of the coaches as the others (phase 20)
                                    ("erice", lambda: paese("Erice", True, "vetta", 8101)), ("valderice", lambda: paese("Valderice", True, None, 8202)),
                                    ("paceco", lambda: paese("Paceco", False, "mulino", 8303)), ("misiliscemi", lambda: paese("Misiliscemi", False, "baglio", 8404)))):
        card = paint()
        card.save(os.path.join(GUI, name + ".png"))
        icon(card, n).save(os.path.join(ITEMS, "cartolina_" + name + ".png"))
        with open(os.path.join(MODELS, "cartolina_" + name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            f.write('{"parent": "minecraft:item/generated", "textures": {"layer0": "trapani_mafia:item/cartolina_%s"}}\n' % name)
        with open(os.path.join(ASSETS, "items", "cartolina_" + name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            f.write('{\n  "model": {\n    "type": "minecraft:model",\n    "model": "trapani_mafia:item/cartolina_%s"\n  }\n}\n' % name)
        print(name)
