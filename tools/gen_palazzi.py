#!/usr/bin/env python3
"""
The first draft of the openings of some palaces of Trapani as their photographs show them (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-19): the
old Grand Hotel on Piazza Garibaldi, with its balconies of stone under gables like shells; the Palazzo del Governo, white ashlar below,
red bricks and white pediments above; the custom house on the harbour, barred arches in the ashlar, shutters and pediments in the bricks, the
arms over its middle part; the police headquarters, narrow windows in travertine; Palazzo Lucatelli, the great windows of tufa in the white
plaster and the portal between its grey columns; the pale palace on the corner of Viale Regina Elena, white frames in the yellow; the town hall in
Palazzo D'Alì, arches in the ashlar, brown shutters under blind arches, the great door with its wicket. Each piece is a piece of wall too, in the same stone as the
blocks round it.

    python -E tools/gen_palazzi.py                     the textures (art/blockbench/textures) and the drafts (.../bozze/.../block/palazzi)
    python -P -E tools/blockbench_mcp.py porta palazzi   takes them through the MCP: projects, checks, exports
    python -P -E tools/sync_arredi.py                   brings the exports into the mod
"""
import math
import os
import random

from PIL import Image

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_interni import ALL, R
from gen_monumenti import BLOCKS, TEXTURES, hexc, tint

draft.OUT = os.path.join(PACK, "models", "block", "palazzi")
draft.SIZES.update({"grand_hotel": 96, "governo": 128, "portone_governo": (64, 128), "dogana": 128, "questura": (48, 48), "lucatelli": (192, 128), "palazzo_chiaro": 128,
                    "municipio": (192, 160), "finestra_palazzo_verde": 48, "finestra_palazzo_marrone": 48})
NOT_BACK = "north east west up down"


def sheet(size, stones):
    """An empty sheet with, for each stone, its block repeated over a rectangle: {name: (x, y, columns, rows)}."""
    img = Image.new("RGBA", size, (0, 0, 0, 0))
    for name, (x, y, columns, rows) in stones.items():
        tile = Image.open(os.path.join(BLOCKS, name + ".png")).convert("RGBA").crop((0, 0, 16, 16))
        for k in range(columns * rows):
            img.paste(tile, (x + k % columns * 16, y + k // columns * 16))
    return img


class Pen:
    def __init__(self, img, seed):
        self.img, self.rng = img, random.Random(seed)

    def rect(self, x0, y0, x1, y1, colour, noise=0.03):
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.img.putpixel((x, y), tint(hexc(colour), 1 + self.rng.uniform(-noise, noise)))

    def moulding(self, x0, y0, x1, y1, colour):
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.img.putpixel((x, y), tint(hexc(colour), (0.88 if y % 8 == 7 else 1.05 if y % 8 == 0 else 1.0) * (1 + self.rng.uniform(-0.03, 0.03))))

    def columns(self, x0, y0, x1, y1, colour, step=4):
        """Little columns between two rails."""
        for y in range(y0, y1):
            for x in range(x0, x1):
                rail = y - y0 < 2 or y1 - y < 3
                k = (x - x0) % step
                belly = 1.06 if (y - y0) in range(4, 7) else 0.95
                f = 1.03 if rail else (belly if k < step - 1 and not (k == 0 and (y - y0) not in range(4, 7)) else 0.45)
                self.img.putpixel((x, y), tint(hexc(colour), f * (1 + self.rng.uniform(-0.03, 0.03))))

    def sash(self, x0, y0, x1, y1, frame, pane, panes, curtain=None):
        """A window of two leaves: the frame, the panes one over the other, a curtain behind the upper ones."""
        middle = (x0 + x1) // 2
        for y in range(y0, y1):
            for x in range(x0, x1):
                edge = x in (x0, x1 - 1, middle - 1, middle) or y in (y0, y1 - 1) or (y - y0) % max(1, (y1 - y0) // panes) == 0
                c, f = (frame, 1.0) if edge else (pane, 1.0)
                if not edge and curtain and (x - x0) % 8 in (1, 2, 3):
                    c, f = curtain, 0.9 + 0.06 * ((x + y) % 2)
                self.img.putpixel((x, y), tint(hexc(c), f * (1 + self.rng.uniform(-0.02, 0.02))))

    def louvres(self, x0, y0, x1, y1, colour):
        middle = (x0 + x1) // 2
        for y in range(y0, y1):
            for x in range(x0, x1):
                edge = x in (x0, x1 - 1, middle - 1, middle) or y in (y0, y1 - 1)
                f = 1.0 if edge else (1.05, 0.84, 0.66)[(y - y0) % 3]
                self.img.putpixel((x, y), tint(hexc(colour), f * (1 + self.rng.uniform(-0.03, 0.03))))


def textures():
    img = sheet((96, 96), {"tufo": (0, 0, 2, 5)})
    pen = Pen(img, 721)
    pen.moulding(32, 0, 64, 16, "#E3C08A")
    pen.columns(32, 16, 64, 28, "#DDBB88")
    pen.sash(64, 0, 80, 42, "#E9E4D6", "#4B5A5E", 3, "#D8D3C4")
    # the shop window under the arch: iron, glass, a door in the middle
    pen.rect(64, 44, 90, 96, "#46565A", 0.02)
    for x in (64, 72, 81, 89):
        pen.rect(x, 44, x + 1, 96, "#2E2A26")
    for y in (44, 58, 88, 95):
        pen.rect(64, y, 90, y + 1, "#2E2A26")
    pen.rect(65, 89, 89, 95, "#3A342E")
    # the cartouche between two garlands
    for y in range(12):
        for x in range(24):
            dx, dy = abs(x - 11.5), abs(y - 5.5)
            oval, leaf = (dx / 5.5) ** 2 + (dy / 5) ** 2, dx > 5 and abs(dy - 2 - math.sin(dx) * 1.6) < 1.5
            if oval < 1 or leaf:
                img.putpixel((32 + x, 28 + y), tint(hexc("#D9B27A"), 0.86 if 0.55 < oval < 1 else 1.08 if leaf and (x + y) % 2 else 1.0))
    img.save(os.path.join(TEXTURES, "grand_hotel.png"))

    img = sheet((128, 128), {"klinker": (0, 0, 3, 6), "bugnato_liscio": (48, 0, 3, 7)})
    pen = Pen(img, 722)
    pen.moulding(96, 0, 128, 16, "#EDE6D6")
    pen.sash(96, 16, 118, 60, "#4A3426", "#39454A", 4)
    pen.sash(96, 60, 116, 82, "#4A3426", "#39454A", 2)
    pen.louvres(96, 82, 116, 110, "#5E4330")
    pen.rect(0, 96, 18, 118, "#1E2326", 0.02)
    for x in range(1, 18, 4):
        pen.rect(x, 96, x + 1, 118, "#55504A")
    for y in (100, 107, 114):
        pen.rect(0, y, 18, y + 1, "#55504A")
    pen.columns(18, 96, 48, 106, "#E9E1D0")
    img.save(os.path.join(TEXTURES, "governo.png"))

    # the custom house: bricks, ashlar, squared stone; the window with its brown leaves, the grating, the door, the name cut in the stone
    img = sheet((128, 128), {"mattoni_rossi": (0, 0, 3, 7), "bugnato_liscio": (48, 0, 3, 5), "pietra_da_taglio": (48, 80, 3, 1)})
    pen = Pen(img, 724)
    pen.moulding(96, 0, 128, 16, "#EDE7DA")
    pen.sash(96, 16, 114, 62, "#E8E2D4", "#39454A", 4, "#D8D3C4")
    pen.louvres(96, 62, 118, 108, "#4C3122")
    pen.rect(48, 96, 74, 128, "#171B1E", 0.02)
    for x in range(49, 74, 4):
        pen.rect(x, 96, x + 1, 128, "#4B4F52")
    for y in range(99, 128, 6):
        pen.rect(48, y, 74, y + 1, "#4B4F52")
    for y in range(96, 128):  # the two leaves of the door, in planks
        for x in range(74, 96):
            pen.rect(x, y, x + 1, y + 1, "#5A3B26" if (x - 74) % 11 not in (0, 10) and y % 8 != 7 else "#3C2617")
    letters = {"D": ("110", "101", "101", "101", "110"), "O": ("111", "101", "101", "101", "111"), "G": ("111", "100", "101", "101", "111"), "A": ("111", "101", "111", "101", "101"), "N": ("1001", "1101", "1011", "1001", "1001")}
    pen.moulding(96, 108, 128, 118, "#EDE7DA")
    x = 98
    for ch in "DOGANA":
        for gy, line in enumerate(letters[ch]):
            for gx, on in enumerate(line):
                if on == "1":
                    img.putpixel((x + gx, 111 + gy), tint(hexc("#6E6658"), 1))
        x += len(letters[ch][0]) + 1 + (ch in "GA" and 1 or 0)
    # the shield: an eagle, as on every public building of those years, worn by the salt
    for y in range(10):
        for x in range(12):
            wing = abs(x - 5.5) + 0.6 * abs(y - 3) < 5.4 and y < 7
            body = abs(x - 5.5) < 1.6 and y < 9
            img.putpixel((112 + x, 118 + y), tint(hexc("#B9AF9C" if wing or body else "#E4DDCE"), 1 + pen.rng.uniform(-0.04, 0.04)))
    img.save(os.path.join(TEXTURES, "dogana.png"))

    # Palazzo Lucatelli: white plaster over a course of tufa, honey tufa worked in scrolls, grey marble, iron
    img = sheet((192, 128), {"intonaco_bianco": (0, 0, 3, 7), "tufo": (0, 112, 3, 1)})
    pen = Pen(img, 726)
    for (x0, y0, wide, colour) in ((48, 0, 32, "#C9A56C"), (100, 0, 28, "#B4B5AF"), (100, 16, 28, "#DDD6C6")):  # the mouldings of tufa, of grey marble, of pale stone: light above, worn below
        for y in range(16):
            for x in range(wide):
                f = (0.82 if y % 8 == 7 else 1.08 if y % 8 == 0 else 1.0) * (1 + pen.rng.uniform(-0.05, 0.05))
                img.putpixel((x0 + x, y0 + y), tint(hexc(colour), f))
    pen.sash(80, 0, 100, 46, "#E6DFCF", "#36434A", 4, "#D6CFBE")
    pen.columns(48, 16, 80, 28, "#C9A56C")
    for y in range(80):  # the columns of grey marble of Billiemi, round and veined
        for x in range(8):
            round_ = (0.72, 0.9, 1.04, 1.12, 1.08, 0.98, 0.84, 0.66)[x]
            vein = 0.88 if (x * 3 + y * 2) % 23 in (0, 1) else 1
            img.putpixel((48 + x, 28 + y), tint(hexc("#B7B8B2"), round_ * vein * (1 + pen.rng.uniform(-0.03, 0.03))))
    pen.rect(80, 46, 100, 66, "#1E2226", 0.02)
    for x in range(81, 100, 4):
        pen.rect(x, 46, x + 1, 66, "#565A5C")
    for y in (50, 57, 64):
        pen.rect(80, y, 100, y + 1, "#565A5C")
    for y in range(12):  # the carving under the balconies: a shell between leaves
        for x in range(24):
            dx, dy = x - 11.5, 11 - y
            r = math.hypot(dx, dy)
            shell = r < 8 and int(math.atan2(dy, dx) * 6) % 2 == 0
            img.putpixel((80 + x, 66 + y), tint(hexc("#C9A56C"), (0.8 if shell else 1.1 if r < 8 else 0.95) * (1 + pen.rng.uniform(-0.04, 0.04))))
    for y in range(14):  # the iron of the balcony over the portal
        for x in range(32):
            on = y in (0, 1, 13) or x % 4 == 0 or (x % 8 in (3, 5) and y in (6, 7)) or (x % 8 == 4 and y in (5, 8))
            if on:
                img.putpixel((48 + x, 108 + y), tint(hexc("#23262A"), 1 + pen.rng.uniform(-0.05, 0.05)))
    for y in range(58):  # the door of the stores: grey weathered boards in frames, a fence of slats nailed in the middle
        for x in range(32):
            k, j = x % 16, y % 19
            f = 0.62 if k in (0, 15) or j in (0, 18) else 1.06 if k in (2, 13) or j in (2, 16) else 0.94 if (x // 3) % 2 else 1.0
            slat = 10 <= x < 23 and 24 <= y < 52 and (x - 10) % 3 != 2
            img.putpixel((128 + x, y), tint(hexc("#8E7B62" if slat else "#7C6248"), (1.04 if slat else f) * (1 + pen.rng.uniform(-0.06, 0.06))))
    for y in range(68):  # the door of the portal: a fan of glass under the arch, two leaves of brown panels below
        for x in range(26):
            dx, dy = x - 12.5, 13 - y
            if y < 13:
                ray = int((math.atan2(dy, dx) / math.pi * 7) * 4) % 4 == 0 or math.hypot(dx, dy) < 4 or 11.4 < math.hypot(dx, dy) < 13
                colour, f = ("#5E4128", 0.9) if ray else ("#2C3438", 1.0)
            else:
                k, j = x % 13, (y - 13) % 18
                colour, f = "#6B4A30", 0.6 if k in (0, 12) or j in (0, 17) else 1.12 if k in (2, 10) or j in (2, 15) else 0.95
            img.putpixel((160 + x, y), tint(hexc(colour), f * (1 + pen.rng.uniform(-0.05, 0.05))))
    for y in range(24):  # the carving of the gable over the middle window: a shield in an oval, leaves that curl on both sides
        for x in range(32):
            dx, dy = x - 15.5, y - 12
            oval, curl = (dx / 6.5) ** 2 + (dy / 9.5) ** 2, math.hypot(abs(dx) - 11.5, dy - 4)
            f = 1.14 if oval < 0.5 else 0.74 if oval < 1 else (0.72 if int(curl * 1.1) % 2 else 1.08) if curl < 5.6 else 0.9 + 0.1 * ((x + y) % 2)
            img.putpixel((128 + x, 68 + y), tint(hexc("#C9A56C"), f * (1 + pen.rng.uniform(-0.04, 0.04))))
    img.save(os.path.join(TEXTURES, "lucatelli.png"))

    # the pale palace: yellow panels, white stone, modillions
    img = sheet((128, 128), {"intonaco_paglierino": (0, 0, 3, 5), "bugnato_liscio": (48, 0, 3, 5)})
    pen = Pen(img, 727)
    pen.moulding(96, 0, 128, 16, "#E9E3D3")
    pen.sash(96, 16, 114, 60, "#5A4632", "#3B474C", 4)
    pen.louvres(96, 60, 114, 100, "#6B7A66")
    pen.sash(0, 80, 26, 128, "#3B2E24", "#445257", 4)
    pen.columns(96, 100, 128, 110, "#E9E3D3")
    img.save(os.path.join(TEXTURES, "palazzo_chiaro.png"))

    # the town hall: pale plaster and smooth ashlar, white mouldings, brown shutters, the great door in panels, the name over the balcony
    img = sheet((192, 160), {"intonaco_paglierino": (0, 0, 3, 6), "bugnato_liscio": (48, 0, 5, 9)})
    pen = Pen(img, 728)
    pen.moulding(0, 96, 32, 112, "#EFE7D2")
    pen.louvres(128, 0, 146, 44, "#5B4332")
    pen.sash(146, 0, 164, 20, "#5B4332", "#38464C", 2)
    pen.columns(0, 112, 48, 122, "#EFE7D2")
    for y in range(20):  # the fan of glass over a window with a round head
        for x in range(28):
            r = math.hypot(x - 13.5, 19.5 - y)
            ray = int(math.atan2(19.5 - y, x - 13.5) / math.pi * 6.0 + 0.5) != int((math.atan2(19.5 - y, x - 13.5) + 0.09) / math.pi * 6.0 + 0.5)
            img.putpixel((164 + x, y), tint(hexc("#5B4332" if ray or r < 3 or r > 12.6 else "#38464C"), 1 + pen.rng.uniform(-0.03, 0.03)))
    for y in range(94):  # half of the great door: panels between rails, nails along them, a round boss in the middle of the largest
        for x in range(27):
            f = 0.6 if x in (0, 26) or y in (0, 93) else 1.0
            for (py0, py1) in ((4, 24), (28, 50), (54, 90)):
                if 4 <= x < 23 and py0 <= y < py1:
                    edge = x in (4, 22) or y in (py0, py1 - 1)
                    inner = 7 <= x < 20 and py0 + 3 <= y < py1 - 3
                    f = 0.58 if edge else 1.1 if inner else 0.82
                    r = math.hypot(x - 13, y - (py0 + py1) / 2)
                    if py1 - py0 > 30 and r < 6.5:
                        f = 1.22 if r < 2.4 else 0.66 if r < 3.6 else 1.12 if r < 5.4 else 0.6
            if (x in (2, 24)) and y % 8 == 4:
                f = 1.35
            img.putpixel((128 + x, 48 + y), tint(hexc("#4F3625"), f * (1 + pen.rng.uniform(-0.05, 0.05))))
    for y in range(28):  # the half of the wood under the arch: rays from the middle
        for x in range(27):
            r = math.hypot(26.5 - x, 27.5 - y)
            a = math.atan2(27.5 - y, 26.5 - x + 0.01)
            f = 0.58 if 8 < r < 9.6 or 25 < r or abs((a / (math.pi / 2) * 4) % 1 - 0.5) > 0.42 else 1.02
            img.putpixel((160 + x, 48 + y), tint(hexc("#4F3625"), f * (1 + pen.rng.uniform(-0.05, 0.05))))
    letters = {"M": ("10001", "11011", "10101", "10001", "10001"), "U": ("1001", "1001", "1001", "1001", "0110"), "N": ("1001", "1101", "1011", "1001", "1001"), "I": ("1", "1", "1", "1", "1"),
               "C": ("0111", "1000", "1000", "1000", "0111"), "P": ("1110", "1001", "1110", "1000", "1000"), "O": ("0110", "1001", "1001", "1001", "0110")}
    pen.rect(0, 144, 80, 160, "#EFE2B4", 0.02)
    long = sum(len(letters[ch][0]) for ch in "MUNICIPIO") + 8 * 3
    x = (80 - long) // 2
    for ch in "MUNICIPIO":
        for gy, line in enumerate(letters[ch]):
            for gx, on in enumerate(line):
                if on == "1":
                    img.putpixel((x + gx, 150 + gy), tint(hexc("#6B5F4C"), 1))
        x += len(letters[ch][0]) + 3
    img.save(os.path.join(TEXTURES, "municipio.png"))

    # the plain window of the other sides of a palace: a frame of pale stone, the leaves half open; green or brown
    for name, colour in (("verde", "#3E6B4A"), ("marrone", "#5B4332")):
        img = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
        pen = Pen(img, 731)
        pen.moulding(0, 0, 32, 16, "#E9E1CE")
        pen.sash(32, 0, 48, 42, "#EDE8DA", "#3A474D", 3, "#D8D3C4")
        pen.louvres(0, 16, 12, 48, colour)
        img.save(os.path.join(TEXTURES, "finestra_palazzo_%s.png" % name))

    # the police headquarters: travertine, bronze glass, the dark metal between two floors
    img = sheet((48, 48), {"travertino": (0, 0, 1, 3)})
    pen = Pen(img, 725)
    for y in range(48):
        for x in range(8):
            frame = x in (0, 7) or y % 24 in (0, 23)
            glint = (x * 2 + y) % 24 < 5
            img.putpixel((16 + x, y), tint(hexc("#2B2622" if frame else "#5C4F43" if glint else "#3E3832"), 1 + pen.rng.uniform(-0.03, 0.03)))
    pen.rect(24, 0, 40, 16, "#8E9288", 0.04)
    img.save(os.path.join(TEXTURES, "questura.png"))

    # the great door: two leaves of dark walnut, round carved panels below, square ones above, nails
    img = Image.new("RGBA", (64, 128), (0, 0, 0, 0))
    pen = Pen(img, 723)
    for y in range(96):
        for x in range(36):
            if y < 18 and math.hypot(x - 17.5, 17.5 - y) > 18.2:
                continue
            leaf = x % 18
            f = 0.55 if x in (17, 18) else 1.0
            if 2 <= leaf <= 15 and 66 <= y < 90:
                r = math.hypot(leaf - 8.5, y - 78)
                f = 1.15 if r < 2.6 else 0.7 if r < 4 else 1.05 if r < 5.6 else 0.62 if r < 6.8 else 0.9
            elif 2 <= leaf <= 15 and (24 <= y < 40 or 44 <= y < 62):
                inner = 3 <= leaf <= 14 and (25 <= y < 39 or 45 <= y < 61)
                f = 1.08 if inner else 0.62
            elif y in (20, 42, 64, 92):
                f = 0.7
            img.putpixel((x, y), tint(hexc("#4A3222"), f * (1 + pen.rng.uniform(-0.05, 0.05))))
    img.save(os.path.join(TEXTURES, "portone_governo.png"))


# ------------------------------------------------------------------ the pieces

def fits(y0, y1):
    """Whether what goes from one height to the other stays within a block of the one its middle is in, as a model must."""
    k = math.floor((y0 + y1) / 32)
    return y0 >= 16 * k - 16 and y1 <= 16 * k + 32


def tall(p, name, a, b, paint, faces):
    """A box or a sheet as high as one wants, cut where it must be; a paint that is stretched is cut with it."""
    y0, y1 = a[1], b[1]
    n = 1
    while not all(fits(y0 + (y1 - y0) * k / n, y0 + (y1 - y0) * (k + 1) / n) for k in range(n)):
        n += 1
    x0, v0, x1, v1 = paint.box
    for k in range(n):
        low, high = y0 + (y1 - y0) * k / n, y0 + (y1 - y0) * (k + 1) / n
        part = paint if paint.crop else R(paint.texture, x0, v1 - (v1 - v0) * (k + 1) / n, x1, v1 - (v1 - v0) * k / n)
        which = " ".join(f for f in faces.split() if not (f == "up" and k < n - 1) and not (f == "down" and k > 0))
        p.box(name + ("_%d" % k if n > 1 else ""), (a[0], low, a[2]), (b[0], high, b[2]), part, which)


class Wall:
    """A piece of wall {@code columns} blocks wide and {@code rows} high with an opening cut in it, in the stone of the sheet at (x, y)."""

    def __init__(self, name, texture, columns, rows, at=(0, 0), others=()):
        self.p, self.t, self.wide, self.high, self.at = Piece(name, texture, *others, ao=False), texture, 16 * columns, 16 * rows, at

    def stone(self, name, a, b, faces):
        """Outside the stone, joint on joint with the blocks round it; a piece taller than two blocks and a half is cut."""
        y0, y1 = a[1], b[1]
        n = 1
        while not all(fits(y0 + (y1 - y0) * k / n, y0 + (y1 - y0) * (k + 1) / n) for k in range(n)):
            n += 1
        cuts = [y0 + (y1 - y0) * k / n for k in range(n + 1)]
        for k, (low, high) in enumerate(zip(cuts, cuts[1:])):
            x0, y = self.at
            paint = R(self.t, x0 + self.wide - b[0], y + self.high - high, x0 + self.wide - a[0], y + self.high - low)
            which = " ".join(f for f in faces.split() if not (f == "up" and k < len(cuts) - 2) and not (f == "down" and k > 0))
            side = R(self.t, x0, y + self.high - high, x0 + 16, y + self.high - low)  # where the next block stands back, on a front that goes in steps, one sees the end of the wall
            which += (" west" if a[0] == 0 else "") + (" east" if b[0] == self.wide else "")
            self.p.box(name + ("_%d" % k if len(cuts) > 2 else ""), (a[0], low, a[2]), (b[0], high, b[2]), self.mould, which, {"north": paint, **({"west": side} if a[0] == 0 else {}), **({"east": side} if b[0] == self.wide else {})})

    def hole(self, x0, x1, y0, y1, mould):
        """The wall round a rectangular opening."""
        self.mould = mould
        if y0 > 0:
            self.stone("sotto", (0, 0, 0), (self.wide, y0, 16), "north south up")
        self.stone("spalla_a", (0, y0, 0), (x0, y1, 16), "north south east")
        self.stone("spalla_b", (x1, y0, 0), (self.wide, y1, 16), "north south west")
        self.stone("sopra", (0, y1, 0), (self.wide, self.high, 16), "north south down")

    def frame(self, x0, x1, y0, y1, w, out, mould):
        p = self.p
        tall(p, "stipite_a", (x0 - w, y0, -out), (x0, y1, 0), mould, "north east west")
        tall(p, "stipite_b", (x1, y0, -out), (x1 + w, y1, 0), mould, "north east west")
        p.box("architrave", (x0 - w, y1, -out), (x1 + w, y1 + w, 0), mould, NOT_BACK)


H, G, D = "grand_hotel", "governo", "portone_governo"
HM, HRAIL, HSASH, HCART = R(H, 32, 0, 64, 16, True), R(H, 32, 16, 64, 28), R(H, 64, 0, 80, 42), R(H, 32, 28, 56, 40)
GM, GSASH, GSMALL, GBLIND, GRATE, GRAIL = R(G, 96, 0, 128, 16, True), R(G, 96, 16, 118, 60), R(G, 96, 60, 116, 82), R(G, 96, 82, 116, 110), R(G, 0, 96, 18, 118), R(G, 18, 96, 48, 106)


def hotel():
    # the windows of the two noble floors: a balcony of stone on its corbels, a gable like a shell between two volutes
    w = Wall("finestra_hotel", H, 2, 5)
    p = w.p
    w.hole(8, 24, 12, 56, HM)
    tall(p, "infisso", (8, 12, 3), (24, 56, 3), HSASH, "north south")
    w.frame(8, 24, 12, 56, 3, 1.4, HM)
    for side, x in (("a", 4), ("b", 24)):
        p.box("mensola_" + side, (x, 2, -6.4), (x + 4, 9, 0), HM, NOT_BACK)
        p.box("mensola_piede_" + side, (x + 0.5, -1, -3.4), (x + 3.5, 2, 0), HM, NOT_BACK)
        p.box("orecchia_" + side, (x - 0.6 if x < 16 else x + 1.6, 48, -2.2), (x + 2.4 if x < 16 else x + 4.6, 58, 0), HM, NOT_BACK)
    p.box("lastra", (0, 9, -10), (32, 11.4, 0), HM, NOT_BACK)
    p.box("balaustra", (0.8, 11.4, -9.2), (31.2, 21, -7.6), HM, "north south east west up", {"north": HRAIL, "south": HRAIL})
    p.box("balaustra_a", (0.8, 11.4, -7.6), (2.4, 21, 0), HM, "east west up")
    p.box("balaustra_b", (29.6, 11.4, -7.6), (31.2, 21, 0), HM, "east west up")
    p.box("corrimano", (0.1, 21, -10), (31.9, 22.8, -7), HM, ALL)
    p.box("cimasa", (3, 59, -3), (29, 61, 0), HM, NOT_BACK)
    for k, (half, y) in enumerate(((9.4, 61), (8, 63.4), (6, 65.8), (3.4, 68.2))):
        p.box("conchiglia_%d" % k, (16 - half, y, -2.2 + 0.3 * k), (16 + half, y + 2.4, 0), HM, "north east west up")
    for side, x in (("a", 5.6), ("b", 26.4)):
        p.box("voluta_" + side, (x - 2.2, 61, -2.4), (x + 2.2, 65.4, 0), HM, NOT_BACK, turn=("z", 45, (x, 63.2, 0)))
    p.write()

    # the windows of the floor between: a little balustrade flat on the wall
    w = Wall("finestra_hotel_bassa", H, 2, 4)
    p = w.p
    w.hole(8, 24, 14, 46, HM)
    tall(p, "infisso", (8, 14, 3), (24, 46, 3), HSASH, "north south")
    w.frame(8, 24, 14, 46, 2.4, 1.1, HM)
    p.box("balaustrini", (4.6, 4, -1.8), (27.4, 14, 0), HM, NOT_BACK, {"north": HRAIL})
    p.box("corrimano", (4, 14, -2.6), (28, 15.4, 0), HM, NOT_BACK)
    p.box("zoccolo", (4, 2.4, -2.2), (28, 4, 0), HM, NOT_BACK)
    p.box("cimasa", (4.6, 48.4, -2.2), (27.4, 50.2, 0), HM, NOT_BACK)
    p.write()

    # the low arches of the ground floor, with the shops, and the cartouche over each
    w = Wall("arco_hotel", H, 2, 5)
    p = w.p
    w.mould = HM
    w.stone("spalla_a", (0, 0, 0), (3, 46, 16), "north south east")
    w.stone("spalla_b", (29, 0, 0), (32, 46, 16), "north south west")
    for k, cut in enumerate((11.4, 8.8, 5.6)):
        y = 46 + 2 * k
        w.stone("fianco_a_%d" % k, (0, y, 0), (16 - cut - 1.6 + 1.6 * (k == 0), y + 2, 16), "north south east down")
        w.stone("fianco_b_%d" % k, (16 + cut + 1.6 - 1.6 * (k == 0), y, 0), (32, y + 2, 16), "north south west down")
    w.stone("sopra", (0, 52, 0), (32, 80, 16), "north south down")
    tall(p, "vetrina", (3, 0, 4), (29, 52, 4), R(H, 64, 44, 90, 96), "north south")
    for side, x in (("a", 0.4), ("b", 28.6)):
        tall(p, "cornice_" + side, (x, 0, -1), (x + 3, 46, 0), HM, "north east west")
    for k, a in enumerate((-42, -28, -14, 0, 14, 28, 42)):
        p.box("ghiera_%d" % k, (16 - 2.6, 52, -1), (16 + 2.6, 55, 0), HM, NOT_BACK, turn=("z", a, (16, 33, 0)))
    p.box("cartiglio", (4, 61, -0.5), (28, 73, -0.5), HCART, "north")
    p.write()


def government():
    # the great windows between the pilasters: a pediment on two consoles, little columns under the sill
    w = Wall("finestra_governo", G, 3, 6)
    p = w.p
    w.hole(13, 35, 12, 56, GM)
    tall(p, "infisso", (13, 12, 3), (35, 56, 3), GSASH, "north south")
    w.frame(13, 35, 12, 56, 3.4, 1.2, GM)
    p.box("balaustrini", (9, 2, -1.8), (39, 12, 0), GM, NOT_BACK, {"north": GRAIL})
    p.box("davanzale", (7.6, 11.4, -3), (40.4, 13, 0), GM, NOT_BACK)
    p.box("fregio", (9, 59.4, -1.6), (39, 63, 0), GM, NOT_BACK)
    p.box("cornice", (6.4, 63, -4), (41.6, 65.4, 0), GM, NOT_BACK)
    for side, x, a in (("a", 6.4, 22), ("b", 41.6, -22)):
        long = 17.6 / math.cos(math.radians(22))
        p.box("falda_" + side, (x if a > 0 else x - long, 65.4, -4), (x + long if a > 0 else x, 67.8, 0), GM, NOT_BACK, turn=("z", a, (x, 65.4, 0)))
        p.box("mensola_" + side, (9.4 if a > 0 else 35.4, 55, -3), (12.6 if a > 0 else 38.6, 63, 0), GM, NOT_BACK)
    for k, half in enumerate((12.4, 7.6, 3)):
        p.box("timpano_%d" % k, (24 - half, 65.4 + 1.9 * k, -1), (24 + half, 67.3 + 1.9 * k, 0), GM, "north")
    p.write()

    w = Wall("finestrella_governo", G, 3, 3)
    p = w.p
    w.hole(14, 34, 12, 34, GM)
    p.box("infisso", (14, 12, 3), (34, 34, 3), GSMALL, "north south")
    w.frame(14, 34, 12, 34, 3, 1.1, GM)
    p.box("davanzale", (10, 10, -2), (38, 12, 0), GM, NOT_BACK)
    p.write()

    # in the ashlar below: square windows with their brown blinds, and under them the barred ones
    for name, paint, (x0, x1, y0, y1) in (("finestra_governo_bassa", GBLIND, (14, 34, 18, 46)), ("grata_governo", GRATE, (15, 33, 22, 44))):
        w = Wall(name, G, 3, 5 if name.endswith("bassa") else 5, at=(48, 0))
        w.hole(x0, x1, y0, y1, GM)
        tall(w.p, "infisso", (x0, y0, 2), (x1, y1, 2), paint, "north south")
        w.p.box("davanzale", (x0 - 2, y0 - 2, -1.4), (x1 + 2, y0, 0), GM, NOT_BACK)
        w.p.write()

    # the great door, its arch of long stones
    w = Wall("portone_governo", G, 3, 7, at=(48, 0), others=(D,))
    p = w.p
    w.mould = GM
    w.stone("spalla_a", (0, 0, 0), (6, 78, 16), "north south east")
    w.stone("spalla_b", (42, 0, 0), (48, 78, 16), "north south west")
    for k in range(6):
        y, half = 78 + 3 * k, math.sqrt(max(0.0, 18 * 18 - (3 * k + 1.5) ** 2))
        w.stone("fianco_a_%d" % k, (0, y, 0), (round(24 - half, 2), y + 3, 16), "north south east down")
        w.stone("fianco_b_%d" % k, (round(24 + half, 2), y, 0), (48, y + 3, 16), "north south west down")
    w.stone("sopra", (0, 96, 0), (48, 112, 16), "north south down")
    tall(p, "anta", (6, 0, 8), (42, 96, 8), R(D, 0, 0, 36, 96), "north south")
    for side, x in (("a", 1.6), ("b", 42)):
        tall(p, "cornice_" + side, (x, 0, -1.4), (x + 4.4, 78, 0), GM, NOT_BACK)
    for k in range(9):
        p.box("ghiera_%d" % k, (24 - 3.9, 96, -1.4), (24 + 3.9, 100.4, 0), GM, NOT_BACK, turn=("z", -80 + 20 * k, (24, 78, 0)))
    p.box("chiave", (21, 95, -2.6), (27, 106, 0), GM, NOT_BACK)
    p.box("soglia", (6, 0, 0), (42, 0.5, 16), GM, "north up")
    p.write()


C, Q = "dogana", "questura"
CM, CSASH, CBLIND, CGRATE, CDOOR, CSHIELD = R(C, 96, 0, 128, 16, True), R(C, 96, 16, 114, 62), R(C, 96, 62, 118, 108), R(C, 48, 96, 74, 128), R(C, 74, 96, 96, 128), R(C, 112, 118, 124, 128)


def arched(w, x0, x1, sill, spring, mould, smooth=False):
    """The wall round an opening with a round arch, in courses of three pixels, and over it the long stones of the arch, one in two standing out, or a smooth moulding."""
    p, middle, half = w.p, (x0 + x1) / 2, (x1 - x0) / 2
    w.mould = mould
    if sill > 0:
        w.stone("sotto", (0, 0, 0), (w.wide, sill, 16), "north south up")
    w.stone("spalla_a", (0, sill, 0), (x0, spring, 16), "north south east")
    w.stone("spalla_b", (x1, sill, 0), (w.wide, spring, 16), "north south west")
    n = math.ceil(half / 3)
    for k in range(n):
        y, cut = spring + 3 * k, math.sqrt(max(0.0, half * half - (3 * k + 1.5) ** 2))
        w.stone("fianco_a_%d" % k, (0, y, 0), (round(middle - cut, 2), y + 3, 16), "north south east down")
        w.stone("fianco_b_%d" % k, (round(middle + cut, 2), y, 0), (w.wide, y + 3, 16), "north south west down")
    w.stone("sopra", (0, spring + 3 * n, 0), (w.wide, w.high, 16), "north south down")
    if smooth:
        n, thick = 15, 3.6
        reach = (half + thick) * math.tan(math.radians(90 / n)) + 0.15
        for k in range(n):
            p.box("ghiera_%d" % k, (middle - reach, spring + half, -1.2), (middle + reach, spring + half + thick, 0), mould, NOT_BACK, turn=("z", -90 + 180 / n * (k + 0.5), (middle, spring, 0)))
        p.box("chiave", (middle - 2, spring + half - 0.6, -2.4), (middle + 2, spring + half + thick + 1.6, 0), mould, NOT_BACK)
        return spring + half
    for k in range(9):
        p.box("ghiera_%d" % k, (middle - 2.5, spring + half, -1.3 - 0.5 * (k % 2)), (middle + 2.5, spring + half + 6, 0), mould, NOT_BACK, turn=("z", -80 + 20 * k, (middle, spring, 0)))
    p.box("chiave", (middle - 2.6, spring + half - 1, -3), (middle + 2.6, spring + half + 8, 0), mould, NOT_BACK)
    return spring + half


def custom_house():
    # the barred arches of the ground floor
    w = Wall("grata_dogana", C, 3, 5, at=(48, 0))
    top = arched(w, 13, 35, 10, 46, CM)
    tall(w.p, "grata", (13, 10, 3), (35, top, 3), CGRATE, "north south")
    w.p.box("davanzale", (11, 7, -2.4), (37, 10, 0), CM, NOT_BACK)
    w.p.box("fascia_imposta", (0, 44, -0.8), (9.6, 47, 0), CM, NOT_BACK)
    w.p.box("fascia_imposta_b", (38.4, 44, -0.8), (48, 47, 0), CM, NOT_BACK)
    w.p.write()

    # the door in the middle one, two leaves of planks
    w = Wall("portone_dogana", C, 3, 5, at=(48, 0))
    top = arched(w, 11, 37, 0, 48, CM)
    tall(w.p, "anta", (11, 0, 6), (37, top, 6), CDOOR, "north south")
    w.p.box("soglia", (11, 0, 0), (37, 0.5, 16), CM, "north up")
    for side, x in (("a", 8), ("b", 37)):
        tall(w.p, "stipite_" + side, (x, 0, -1), (x + 3, 47, 0), CM, "north east west")
    w.p.write()

    # the windows in the bricks: open leaves, a pediment on two consoles, a panel under the sill
    w = Wall("finestra_dogana", C, 3, 7)
    p = w.p
    w.hole(15, 33, 24, 70, CM)
    tall(p, "infisso", (15, 24, 3), (33, 70, 3), CSASH, "north south")
    w.frame(15, 33, 24, 70, 3, 1.2, CM)
    for side, x in (("a", 1.5), ("b", 36)):
        half = R(C, 96 if side == "a" else 107, 62, 107 if side == "a" else 118, 108)
        tall(p, "anta_" + side, (x, 24, -1.8), (x + 10.5, 70, -0.8), half, "north south east west")
    p.box("parapetto", (12, 9, -0.9), (36, 21, 0), CM, NOT_BACK)
    p.box("davanzale", (9, 21, -3), (39, 24, 0), CM, NOT_BACK)
    p.box("fregio", (12, 73, -1.4), (36, 77, 0), CM, NOT_BACK)
    p.box("cornice", (8, 77, -4), (40, 79.4, 0), CM, NOT_BACK)
    long = 16 / math.cos(math.radians(24))
    p.box("falda_a", (8, 79.4, -4), (8 + long, 81.8, 0), CM, NOT_BACK, turn=("z", 24, (8, 79.4, 0)))
    p.box("falda_b", (40 - long, 79.4, -4), (40, 81.8, 0), CM, NOT_BACK, turn=("z", -24, (40, 79.4, 0)))
    for side, x in (("a", 10.4), ("b", 34.4)):
        p.box("mensola_" + side, (x, 69, -3), (x + 3.2, 77, 0), CM, NOT_BACK)
    for k, half in enumerate((11, 6.6, 2.6)):
        p.box("timpano_%d" % k, (24 - half, 79.4 + 1.9 * k, -1), (24 + half, 81.3 + 1.9 * k, 0), CM, "north")
    p.write()

    # those of the middle part, all in stone, closer and lower, under a little arch
    w = Wall("finestra_dogana_bianca", C, 3, 7, at=(48, 0))
    p = w.p
    w.at = (48, -32)  # the courses go on from those of the ground floor
    w.mould = CM
    for name, a, b, faces in (("sotto", (0, 0, 0), (48, 24, 16), "north south up"), ("spalla_a", (0, 24, 0), (16, 66, 16), "north south east"), ("spalla_b", (32, 24, 0), (48, 66, 16), "north south west"),
                              ("sopra", (0, 66, 0), (48, 112, 16), "north south down")):
        low = a[1]
        while low < b[1]:  # in pieces as high as the ashlar on the sheet
            high = min(b[1], (math.floor(low / 16) + 1) * 16)
            paint = R(C, 96 - b[0], 80 - 16 * (math.floor(low / 16) % 5) - (high - math.floor(low / 16) * 16), 96 - a[0], 80 - 16 * (math.floor(low / 16) % 5) - (low - math.floor(low / 16) * 16))
            which = " ".join(f for f in faces.split() if not (f == "up" and high < b[1]) and not (f == "down" and low > a[1]))
            p.box("%s_%d" % (name, low), (a[0], low, a[2]), (b[0], high, b[2]), CM, which, {"north": paint})
            low = high
    tall(p, "infisso", (16, 24, 3), (32, 66, 3), CSASH, "north south")
    w.frame(16, 32, 24, 66, 2.6, 1.2, CM)
    p.box("davanzale", (11, 21, -2.6), (37, 24, 0), CM, NOT_BACK)
    p.box("cornice", (10.6, 70, -3), (37.4, 72, 0), CM, NOT_BACK)
    for k in range(7):
        p.box("archetto_%d" % k, (24 - 2.4, 85, -3), (24 + 2.4, 87, 0), CM, NOT_BACK, turn=("z", -45 + 15 * k, (24, 69, 0)))
    p.box("conchiglia", (15, 72, -0.8), (33, 82, 0), CM, "north east west up")
    p.write()

    # the arms over the two ends of the middle part: the shield between two scrolls, under a crown of towers, on a low base
    p = Piece("stemma_dogana", C, ao=False)
    p.box("base", (3, 0, 3), (45, 7, 13), CM, ALL)
    p.box("gradino", (8, 7, 4), (40, 10, 12), CM, "north south east west up")
    p.box("scudo", (17, 10, 4.5), (31, 27, 11), CM, "north south east west up", {"north": CSHIELD, "south": CSHIELD})
    p.box("punta", (19.5, 8, 4.6), (28.5, 10, 10.9), CM, "north south")
    p.box("corona", (16, 27, 4), (32, 30, 12), CM, ALL)
    for k, x in enumerate((16, 20.4, 24.8, 29)):
        p.box("torre_%d" % k, (x, 30, 4), (x + 3, 35 if k in (1, 2) else 33.4, 12), CM, "north south east west up")
    for side, s in (("a", -1), ("b", 1)):
        x = 24 + s * 13
        p.box("voluta_%s" % side, (x - 4.4, 11, 5), (x + 4.4, 19.8, 11), CM, "north south east west up down", turn=("z", 45, (x, 15.4, 8)))
        p.box("ricciolo_%s" % side, (x - 2.2 + s * 4, 19, 5.4), (x + 2.2 + s * 4, 23.4, 10.6), CM, "north south east west up down", turn=("z", 45, (x + s * 4, 21.2, 8)))
        p.box("ghirlanda_%s" % side, (24 + s * 8.6 - 1.6, 12, 3.6), (24 + s * 8.6 + 1.6, 25, 5), CM, "north east west up down", turn=("z", -12.5 * s, (24 + s * 8.6, 18, 4.4)))
    p.write()

    # the name cut in the stone of the attic
    p = Piece("scritta_dogana", C, ao=False)
    for k in range(4):  # a part for each block
        x0, x1 = max(3, 16 * k), min(61, 16 * k + 16)
        p.box("lapide_%d" % k, (16 * k, 0, 0), (16 * k + 16, 16, 16), CM, "north south up")
        p.box("cornice_%d" % k, (x0, 1.6, -0.8), (x1, 14.4, 0), CM, "north up down" + (" west" if k == 0 else " east" if k == 3 else ""), {"north": R(C, 96 + 32 * (61 - x1) / 58, 108, 96 + 32 * (61 - x0) / 58, 118)})
    p.write()


def headquarters():
    # a slit of bronze glass between two slabs: the windows of the tower, two rows to each floor
    w = Wall("finestra_questura", Q, 1, 2, at=(0, 0))
    p = w.p
    w.mould, metal = R(Q, 0, 0, 16, 16, True), R(Q, 24, 0, 40, 16, True)
    w.stone("spalla_a", (0, 0, 0), (4, 32, 16), "north south east west")
    w.stone("spalla_b", (12, 0, 0), (16, 32, 16), "north south east west")
    tall(p, "vetro", (4, 0, 5), (12, 32, 5), R(Q, 16, 0, 24, 32), "north south")
    p.box("cielino", (4, 31, 0), (12, 32, 16), metal, "north south down")
    p.box("davanzale", (4, 0, -0.8), (12, 1, 16), metal, "north south up east west")
    p.write()


L, A = "lucatelli", "palazzo_chiaro"
LM, LG, LP = R(L, 48, 0, 80, 16, True), R(L, 100, 0, 128, 16, True), R(L, 100, 16, 128, 32, True)
LSASH, LRAIL, LCOLUMN, LGRATE, LSHELL, LIRON = R(L, 80, 0, 100, 46), R(L, 48, 16, 80, 28), R(L, 48, 28, 56, 108), R(L, 80, 46, 100, 66), R(L, 80, 66, 104, 78), R(L, 48, 108, 80, 122)
LSTORES, LPORTAL, LCARVING = R(L, 128, 0, 160, 58), R(L, 160, 0, 186, 68), R(L, 128, 68, 160, 92)
AM, ASASH, ABLIND, ASHOP, ARAIL = R(A, 96, 0, 128, 16, True), R(A, 96, 16, 114, 60), R(A, 96, 60, 114, 100), R(A, 0, 80, 26, 128), R(A, 96, 100, 128, 110)


def scrolls(p, name, x, y, s, size, out, mould):
    """A volute against the wall: two squares turned one inside the other, on the side {@code s} it curls to."""
    p.box(name, (x - size, y - size, -out), (x + size, y + size, 0), mould, NOT_BACK, turn=("z", 45, (x, y, 0)))
    p.box(name + "_cuore", (x - size * 0.55, y - size * 0.55, -out - 1), (x + size * 0.55, y + size * 0.55, 0), mould, NOT_BACK, turn=("z", 20 * s, (x, y, 0)))


def lucatelli():
    # the great windows of the two side bays: a balcony of tufa on its consoles with a shell between them, the window in its frame with ears, a broken gable, and over it a small window under a curved one
    w = Wall("finestra_lucatelli", L, 3, 8)
    p = w.p
    w.mould = LM
    for name, a, b, faces in (("sotto", (0, 0, 0), (48, 20, 16), "north south up"), ("spalla_a", (0, 20, 0), (14, 62, 16), "north south east"), ("spalla_b", (34, 20, 0), (48, 62, 16), "north south west"),
                              ("fascia", (0, 62, 0), (48, 88, 16), "north south up down"), ("spalla_c", (0, 88, 0), (17, 104, 16), "north south east"), ("spalla_d", (31, 88, 0), (48, 104, 16), "north south west"),
                              ("sopra", (0, 104, 0), (48, 128, 16), "north south down")):
        w.stone(name, a, b, faces)
    tall(p, "infisso", (14, 20, 3), (34, 62, 3), LSASH, "north south")
    w.frame(14, 34, 20, 62, 4, 1.8, LM)
    for k, x in enumerate((5, 21.5, 38)):
        p.box("mensola_%d" % k, (x, 3, -7), (x + 5, 12, 0), LM, NOT_BACK)
        p.box("mensola_piede_%d" % k, (x + 0.8, -1, -3.6), (x + 4.2, 3, 0), LM, NOT_BACK)
    p.box("conchiglia", (11, 2, -1.2), (37, 12, 0), LM, "north down", {"north": LSHELL})
    p.box("lastra", (1, 12, -10.4), (47, 14.8, 0), LM, NOT_BACK)
    p.box("balaustra", (2, 14.8, -9.6), (46, 24.8, -8), LM, "north south east west", {"north": LRAIL, "south": LRAIL})
    for side, x in (("a", 2), ("b", 44.4)):
        p.box("balaustra_" + side, (x, 14.8, -8), (x + 1.6, 24.8, 0), LM, "east west")
        p.box("pilastrino_" + side, (x - 0.6, 14.8, -10), (x + 2.2, 26, -7.4), LM, "north south east west")
    p.box("corrimano", (1.2, 24.8, -10.4), (46.8, 26.8, -7.2), LM, ALL)
    for side, x, s in (("a", 7, 1), ("b", 36, -1)):
        tall(p, "lesena_" + side, (x, 26, -1.2), (x + 5, 58, 0), LM, "north east west")
        p.box("orecchia_" + side, (x - 0.8, 52, -2.8), (x + 5.8, 64, 0), LM, NOT_BACK)
        # the two halves of the broken gable, that curl up towards the small window
        p.box("falda_" + side, (x - 3, 70, -4.6), (x + 9, 73, 0), LM, NOT_BACK, turn=("z", 26 * s, (x + 2.5, 71.5, 0)))
        scrolls(p, "voluta_" + side, x + 2.5 + 5.6 * s, 77, s, 2.6, 4, LM)
        tall(p, "stipite_alto_" + side, (x + 5.4 if s > 0 else x - 3.6, 84, -1.6), (x + 8.6 if s > 0 else x - 0.4, 104, 0), LM, "north east west")
    p.box("cornice", (4, 66, -5), (44, 69, 0), LM, NOT_BACK)
    p.box("davanzale_alto", (11, 84.6, -2.4), (37, 88, 0), LM, NOT_BACK)
    p.box("infisso_alto", (17, 88, 3), (31, 104, 3), R(L, 82, 0, 98, 18), "north south")
    p.box("architrave_alto", (12, 104, -2), (36, 107, 0), LM, NOT_BACK)
    for k in range(5):  # the curved gable
        p.box("arco_%d" % k, (24 - 4.6, 111, -3.6), (24 + 4.6, 114, 0), LM, NOT_BACK, turn=("z", -52 + 26 * k, (24, 99, 0)))
    p.box("pigna", (21, 107, -1.4), (27, 112, 0), LM, "north east west")
    p.write()

    # the portal at the head of the stairs: the arched door between two pilasters of grey marble, the entablature over it
    w = Wall("portale_lucatelli", L, 3, 6)
    p = w.p
    top = arched(w, 11, 37, 0, 55, LG)
    tall(p, "anta", (11, 0, 5), (37, top, 5), LPORTAL, "north south")
    for side, x in (("a", 5), ("b", 37)):
        tall(p, "piedritto_" + side, (x, 0, -1.6), (x + 6, 55, 0), LG, "north east west")
        p.box("imposta_" + side, (x - 0.6, 53, -2.4), (x + 6.6, 56, 0), LG, NOT_BACK)
        p.box("pennacchio_" + side, (x - 4 if x < 24 else x + 1, 60, -0.8), (x + 5 if x < 24 else x + 10, 78, 0), LG, "north east west")
    p.box("architrave", (0, 80, -4), (48, 85, 0), LG, "north down")
    p.box("fregio", (0, 85, -3.2), (48, 90, 0), LG, "north")
    p.box("cornice", (0, 90, -8), (48, 96, 0), LG, "north up down")
    p.write()

    # a pair of columns, each on its high pedestal, under their piece of entablature; a dark lozenge between them
    w = Wall("colonne_lucatelli", L, 2, 6)
    p, w.mould = w.p, LG
    w.stone("parete", (0, 0, 0), (32, 96, 16), "north south")
    for k, x in enumerate((7, 25)):
        tall(p, "parasta_%d" % k, (x - 4.4, 24, -1), (x + 4.4, 80, 0), LG, "north east west")
        p.box("piedistallo_%d" % k, (x - 5, 3, -10), (x + 5, 21, 0), LG, "north east west")
        p.box("zoccolo_%d" % k, (x - 6, 0, -11), (x + 6, 3, 0), LG, NOT_BACK)
        p.box("cimasa_%d" % k, (x - 6, 21, -11), (x + 6, 24, 0), LG, NOT_BACK)
        p.box("base_%d" % k, (x - 4, 24, -9), (x + 4, 26.4, -1), LG, NOT_BACK)
        tall(p, "colonna_%d" % k, (x - 3.2, 26.4, -8.2), (x + 3.2, 76, -1.8), LCOLUMN, "north south east west")
        p.box("collarino_%d" % k, (x - 3.6, 74, -8.6), (x + 3.6, 76, -1), LG, NOT_BACK)
        p.box("capitello_%d" % k, (x - 4.4, 76, -9.4), (x + 4.4, 80, 0), LG, NOT_BACK)
    p.box("losanga", (13.2, 55, -0.5), (18.8, 60.6, 0), LG, NOT_BACK, turn=("z", 45, (16, 57.8, 0)))
    p.box("losanga_buia", (14.2, 56, -0.7), (17.8, 59.6, -0.5), R(L, 84, 48, 88, 49), "north", turn=("z", 45, (16, 57.8, 0)))
    p.box("architrave", (0, 80, -9.4), (32, 85, 0), LG, NOT_BACK)
    p.box("fregio", (0.6, 85, -8.8), (31.4, 90, 0), LG, "north east west")
    p.box("cornice_a", (-1, 90, -13), (16, 96, 0), LG, "north west up down")  # in two halves: each within reach of its block
    p.box("cornice_b", (16, 90, -13), (33, 96, 0), LG, "north east up down")
    p.write()

    # over the portal: a round-bellied balcony of iron on its corbels, the window in a frame with ears, and a gable all carved that touches the cornice
    w = Wall("balcone_lucatelli", L, 3, 7)
    p = w.p
    w.hole(14, 34, 3, 50, LM)
    tall(p, "infisso", (14, 3, 3), (34, 50, 3), LSASH, "north south")
    w.frame(14, 34, 3, 50, 4, 1.8, LM)
    for k, (half, low, high, out) in enumerate(((17, -5, -1, 10), (11, -9, -5, 6.4), (6, -13, -9, 3.4))):
        p.box("mensola_%d" % k, (24 - half, low, -out), (24 + half, high, 0), LG, NOT_BACK)
    p.box("lastra", (5, -1, -15), (43, 1.4, 0), LG, NOT_BACK)
    for side, x in (("a", -4), ("b", 43)):
        p.box("lastra_" + side, (x, -1, -11), (x + 9, 1.4, 0), LG, NOT_BACK)
    p.box("ringhiera", (5, 1.4, -14.4), (43, 16.4, -14.4), LIRON, "north south")
    slant = math.degrees(math.atan2(4, 9))
    p.box("ringhiera_smusso_a", (-4.6, 1.4, -14.4), (5, 16.4, -14.4), R(L, 48, 108, 57, 122), "north south", turn=("y", slant, (5, 8, -14.4)))
    p.box("ringhiera_smusso_b", (43, 1.4, -14.4), (52.6, 16.4, -14.4), R(L, 48, 108, 57, 122), "north south", turn=("y", -slant, (43, 8, -14.4)))
    for side, x in (("a", -3.8), ("b", 51.8)):
        p.box("ringhiera_" + side, (x, 1.4, -10.6), (x, 16.4, 0), R(L, 48, 108, 58, 122), "east west")
    for side, x, s in (("a", 7, 1), ("b", 36, -1)):
        tall(p, "lesena_" + side, (x, 3, -1.2), (x + 5, 46, 0), LM, "north east west")
        p.box("orecchia_" + side, (x - 1, 42, -2.8), (x + 6, 54, 0), LM, NOT_BACK)
        p.box("falda_" + side, (x - 3, 61, -5), (x + 9, 64, 0), LM, NOT_BACK, turn=("z", 22 * s, (x + 2.5, 62.5, 0)))
        scrolls(p, "voluta_" + side, x + 2.5 + 5 * s, 69, s, 3.2, 4.4, LM)
        scrolls(p, "voluta_alta_" + side, x + 2.5 + 8 * s, 86, s, 2.4, 3.4, LM)
    p.box("cornice", (3, 56, -5.4), (45, 59.4, 0), LM, NOT_BACK)
    p.box("cartiglio", (10, 62, -1.8), (38, 84, 0), LM, "north east west up", {"north": LCARVING})
    p.box("testa", (19, 82, -2.4), (29, 90, 0), LM, NOT_BACK)
    for k in range(5):
        p.box("arco_%d" % k, (24 - 5, 95, -4), (24 + 5, 98, 0), LM, NOT_BACK, turn=("z", -52 + 26 * k, (24, 82, 0)))
    p.write()

    # below: the small barred window in its square of tufa, and the door of the stores in pale stone with a little window over it
    p = Piece("finestrella_lucatelli", L, ao=False)
    stone = R(L, 0, 112, 16, 128, True)
    p.box("sotto", (0, 0, 0), (16, 7, 16), stone, "north south up")
    p.box("spalla_a", (0, 7, 0), (3, 25, 16), stone, "north south east")
    p.box("spalla_b", (13, 7, 0), (16, 25, 16), stone, "north south west")
    p.box("sopra", (0, 25, 0), (16, 32, 16), stone, "north south down")
    p.box("grata", (3, 7, 2), (13, 25, 2), R(L, 81, 46, 94, 66), "north south")
    p.box("davanzale", (1.6, 5.4, -1.2), (14.4, 7, 0), LM, NOT_BACK)
    p.write()
    w = Wall("portone_lucatelli", L, 3, 6)
    p = w.p
    w.mould = LP
    for name, a, b, faces in (("spalla_a", (0, 0, 0), (8, 58, 16), "north south east"), ("spalla_b", (40, 0, 0), (48, 58, 16), "north south west"), ("fascia", (0, 58, 0), (48, 76, 16), "north south up down"),
                              ("spalla_c", (0, 76, 0), (16, 92, 16), "north south east"), ("spalla_d", (32, 76, 0), (48, 92, 16), "north south west"), ("sopra", (0, 92, 0), (48, 96, 16), "north south down")):
        w.stone(name, a, b, faces)
    tall(p, "anta", (8, 0, 5), (40, 58, 5), LSTORES, "north south")
    w.frame(8, 40, 0, 58, 5, 1.8, LP)
    p.box("fregio", (4, 63, -1.2), (44, 66.4, 0), LP, NOT_BACK)
    p.box("cornice", (1, 66.4, -4.4), (47, 69.6, 0), LP, NOT_BACK)
    p.box("grata", (16, 76, 3), (32, 92, 3), LGRATE, "north south")
    for side, x in (("a", 12.4), ("b", 32)):
        p.box("stipite_alto_" + side, (x, 76, -0.8), (x + 3.6, 92, 0), LM, "north east west")
    p.box("architrave_alto", (12.4, 92, -0.8), (35.6, 95.4, 0), LM, NOT_BACK)
    p.box("davanzale_alto", (12.4, 73, -1), (35.6, 76, 0), LM, NOT_BACK)
    p.write()


def pale():
    # the two noble floors: a pediment over the lower windows, a plain moulding over the upper ones; the shops in the white ashlar
    w = Wall("finestra_chiara", A, 3, 5)
    p = w.p
    w.hole(15, 33, 10, 56, AM)
    tall(p, "infisso", (15, 10, 3), (33, 56, 3), ASASH, "north south")
    w.frame(15, 33, 10, 56, 3.4, 1.3, AM)
    p.box("balaustrini", (12, 1, -2), (36, 9, 0), AM, NOT_BACK, {"north": ARAIL})
    p.box("davanzale", (10, 9, -3), (38, 11, 0), AM, NOT_BACK)
    p.box("cornice", (9, 61, -3.6), (39, 63.4, 0), AM, NOT_BACK)
    long = 15 / math.cos(math.radians(20))
    p.box("falda_a", (9, 63.4, -3.6), (9 + long, 65.6, 0), AM, NOT_BACK, turn=("z", 20, (9, 63.4, 0)))
    p.box("falda_b", (39 - long, 63.4, -3.6), (39, 65.6, 0), AM, NOT_BACK, turn=("z", -20, (39, 63.4, 0)))
    p.box("timpano", (15, 63.4, -0.8), (33, 66.6, 0), AM, "north")
    p.write()
    w = Wall("finestra_chiara_alta", A, 3, 4)
    p = w.p
    w.hole(15, 33, 10, 50, AM)
    tall(p, "avvolgibile", (15, 10, 3), (33, 50, 3), ABLIND, "north south")
    w.frame(15, 33, 10, 50, 3, 1.1, AM)
    p.box("davanzale", (11, 7.6, -2.4), (37, 10, 0), AM, NOT_BACK)
    p.box("cimasa", (11, 53, -2.4), (37, 55, 0), AM, NOT_BACK)
    p.write()
    w = Wall("vetrina_chiara", A, 3, 5, at=(48, 0))
    p = w.p
    w.hole(11, 37, 0, 56, AM)
    tall(p, "vetrina", (11, 0, 4), (37, 56, 4), ASHOP, "north south")
    w.frame(11, 37, 0, 56, 3, 1, AM)
    p.box("chiave", (21, 57, -2.4), (27, 68, 0), AM, NOT_BACK)
    p.write()


def plain():
    # one block wide, whatever the wall is made of: its own frame is all there is of it
    N = "finestra_palazzo_verde"
    mould, sash = R(N, 0, 0, 32, 16, True), R(N, 32, 0, 48, 42)
    p = Piece("finestra_palazzo", N, ao=False)
    p.box("soglia", (0, 0, 0), (16, 4, 16), mould, "north south up east west")
    for side, x, face in (("a", 0, "east"), ("b", 13.4, "west")):
        tall(p, "stipite_" + side, (x, 4, 0), (x + 2.6, 43, 16), mould, "north south east west")
    p.box("architrave", (0, 43, 0), (16, 48, 16), mould, "north south down east west")
    tall(p, "infisso", (2.6, 4, 3), (13.4, 43, 3), sash, "north south")
    for side, x in (("a", 2.6), ("b", 10.2)):
        tall(p, "anta_" + side, (x, 4, 1.4), (x + 3.2, 43, 2.2), R(N, 0 if side == "a" else 6, 16, 6 if side == "a" else 12, 48), "north east west")
    p.box("davanzale", (-0.8, 2.6, -1.6), (16.8, 4.2, 0), mould, NOT_BACK)
    p.box("cimasa", (-0.8, 44.6, -1.4), (16.8, 46.4, 0), mould, NOT_BACK)
    p.write()


M = "municipio"
MM, MBLIND, MSASH, MFAN, MRAIL = R(M, 0, 96, 32, 112, True), R(M, 128, 0, 146, 44), R(M, 146, 0, 164, 20), R(M, 164, 0, 192, 20), R(M, 0, 112, 48, 122)
MLEAF, MRAYS, MNAME = R(M, 128, 48, 155, 142), R(M, 160, 48, 187, 76), R(M, 0, 144, 80, 160)


def flipped(paint):
    """The same picture seen in a mirror."""
    x0, y0, x1, y1 = paint.box
    return R(paint.texture, x1, y0, x0, y1)


def town_hall():
    # at the foot, in the ashlar: small windows with their shutters closed
    w = Wall("finestra_municipio_bassa", M, 2, 3, at=(48, 0))
    p = w.p
    w.hole(8, 24, 14, 38, MM)
    tall(p, "persiana", (8, 14, 2.4), (24, 38, 2.4), R(M, 128, 0, 146, 28), "north south")
    w.frame(8, 24, 14, 38, 2, 0.9, MM)
    p.box("davanzale", (5, 11.6, -2), (27, 14, 0), MM, NOT_BACK)
    p.write()

    # over them, in the ashlar too: windows with a round head, shutters below and a fan of glass above
    w = Wall("finestra_municipio_arco", M, 2, 6, at=(48, 0))
    p = w.p
    top = arched(w, 7, 25, 12, 52, MM, True)
    tall(p, "persiana", (7, 12, 3), (25, 52, 3), MBLIND, "north south")
    p.box("lunetta", (7, 52, 3), (25, top, 3), MFAN, "north south")
    p.box("traversa", (7, 50.6, 2), (25, 53, 4), MM, "north up down")
    p.box("davanzale", (4, 9.4, -2.4), (28, 12, 0), MM, NOT_BACK)
    p.write()

    # the noble floor: a window in its frame, its leaves half open, under a blind arch as wide as the bay
    w = Wall("finestra_municipio", M, 2, 6, at=(0, 0))
    p = w.p
    arched(w, 4, 28, 6, 58, MM, True)
    tall(p, "fondo", (4, 6, 2.6), (28, 70, 2.6), R(M, 4, 0, 28, 64), "north south")
    tall(p, "infisso", (9, 10, 2), (23, 52, 2), R(M, 146, 0, 164, 20), "north")
    for side, x in (("a", 4.2), ("b", 20.6)):
        half = R(M, 128 if side == "a" else 137, 0, 137 if side == "a" else 146, 44)
        tall(p, "anta_" + side, (x, 10, 0.8), (x + 7.2, 52, 1.6), half, "north east west")
    p.box("architrave", (6, 52, 0.6), (26, 55.4, 2.6), MM, NOT_BACK)
    p.box("cimasa", (4.6, 55.4, -0.6), (27.4, 57.4, 2.6), MM, NOT_BACK)
    p.box("davanzale", (4, 6, -1.6), (28, 9, 2.6), MM, NOT_BACK)
    p.box("imposta_a", (0, 56.4, -1), (4, 59, 0), MM, NOT_BACK)
    p.box("imposta_b", (28, 56.4, -1), (32, 59, 0), MM, NOT_BACK)
    p.write()

    # the one in the middle, that opens on the balcony, down to its floor
    w = Wall("finestra_municipio_grande", M, 3, 5, at=(0, 0))
    p = w.p
    arched(w, 7, 41, 0, 56, MM, True)
    tall(p, "fondo", (7, 0, 2.6), (41, 73, 2.6), R(M, 7, 0, 41, 73), "north south")
    tall(p, "infisso", (15, 0, 2), (33, 50, 2), R(M, 146, 0, 164, 20), "north")
    for side, x in (("a", 7.6), ("b", 31.4)):
        half = R(M, 128 if side == "a" else 137, 0, 137 if side == "a" else 146, 44)
        tall(p, "anta_" + side, (x, 0, 0.8), (x + 9, 50, 1.6), half, "north east west")
    p.box("architrave", (12, 50, 0.4), (36, 54, 2.6), MM, NOT_BACK)
    p.box("cimasa", (10, 54, -1), (38, 56.4, 2.6), MM, NOT_BACK)
    p.write()

    # the great door: the arch of long stones, two leaves of walnut in panels that never open but for a procession, and in them the wicket one goes in by
    w = Wall("portone_municipio", M, 5, 9, at=(48, 0))
    p = w.p
    w.mould = MM
    w.stone("spalla_a", (0, 0, 0), (13, 94, 16), "north south east")
    w.stone("spalla_b", (67, 0, 0), (80, 94, 16), "north south west")
    for k in range(9):
        y, half = 94 + 3 * k, math.sqrt(max(0.0, 27 * 27 - (3 * k + 1.5) ** 2))
        w.stone("fianco_a_%d" % k, (0, y, 0), (round(40 - half, 2), y + 3, 16), "north south east down")
        w.stone("fianco_b_%d" % k, (round(40 + half, 2), y, 0), (80, y + 3, 16), "north south west down")
    w.stone("sopra_a", (0, 121, 0), (40, 144, 16), "north south down")
    w.stone("sopra_b", (40, 121, 0), (80, 144, 16), "north south down")
    for side in ("a", "b"):
        paint = (lambda y0, y1, x0=0, x1=27, s=side: R(M, (128 + x0) if s == "a" else (128 + x1), 48 + 94 - y1, (128 + x1) if s == "a" else (128 + x0), 48 + 94 - y0))
        x = 13 if side == "a" else 40
        tall(p, "anta_" + side, (x, 44, 6), (x + 27, 94, 7.4), paint(44, 94), "north south")
        rays = MRAYS if side == "a" else flipped(MRAYS)
        p.box("raggi_" + side, (x, 94, 6), (x + 27, 121, 7.4), rays, "north south")
        # beside the wicket the door goes on to the ground
        q0, q1 = (13, 24) if side == "a" else (56, 67)
        tall(p, "anta_bassa_" + side, (q0, 0, 6), (q1, 44, 7.4), paint(0, 44, 0, 11), "north south")
        tall(p, "stipite_portina_" + side, (24 if side == "a" else 54.4, 0, 5.4), (25.6 if side == "a" else 56, 44, 8), R(M, 128, 60, 130, 62, True), "north south east west")
        tall(p, "cornice_" + side, (8.6 if side == "a" else 67, 0, -1.4), (13 if side == "a" else 71.4, 94, 0), MM, NOT_BACK)
        p.box("imposta_" + side, (7.6 if side == "a" else 66.4, 91, -2.4), (13.6 if side == "a" else 72.4, 95, 0), MM, NOT_BACK)
    p.box("architrave_portina", (24, 42.4, 5.4), (56, 44, 8), R(M, 128, 60, 130, 62, True), "north south down up")
    for k in range(13):
        p.box("ghiera_%d" % k, (40 - 4, 121, -1.4 - 0.5 * (k % 2)), (40 + 4, 126.4, 0), MM, NOT_BACK, turn=("z", -84 + 14 * k, (40, 94, 0)))
    p.box("chiave", (36.4, 119.6, -3), (43.6, 133, 0), MM, NOT_BACK)
    p.box("soglia_a", (13, 0, 0), (40, 0.5, 16), MM, "north up")
    p.box("soglia_b", (40, 0, 0), (67, 0.5, 16), MM, "north up")
    p.write()

    # the name under the cornice, over the balcony
    p = Piece("scritta_municipio", M, ao=False)
    for k in range(5):
        p.box("fregio_%d" % k, (16 * k, 0, 0), (16 * k + 16, 16, 16), R(M, 0, 0, 16, 16, True), "north south up down" + (" west" if k == 0 else " east" if k == 4 else ""), {"north": R(M, 64 - 16 * k, 144, 80 - 16 * k, 160)})
    p.write()


if __name__ == "__main__":
    textures()
    hotel()
    government()
    custom_house()
    headquarters()
    lucatelli()
    pale()
    plain()
    town_hall()
