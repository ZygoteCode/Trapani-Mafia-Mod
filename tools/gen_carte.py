#!/usr/bin/env python3
"""
The forty Sicilian cards of the club and their back, drawn here pixel by pixel: coins, cups, swords and clubs, the lady, the horse and the king. After the manner of the old decks of
the island, without copying any of them.

    python -P -E tools/gen_carte.py [out.png]      textures/gui/carte/siciliane.png (ten cards a row, a suit a row, the backs in the fifth), and a larger sheet to look at
"""
import math
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "usi", "client", "resources", "assets", "trapani_mafia", "textures", "gui", "carte", "siciliane.png")
W, H = 34, 56
PAPER, EDGE, LINE = (247, 240, 220), (196, 184, 156), (58, 46, 40)
RED, BLUE, GOLD, GREEN, SKIN, BROWN, WHITE, DARK = (196, 48, 40), (44, 88, 156), (232, 178, 48), (62, 124, 66), (232, 190, 152), (122, 78, 44), (250, 248, 240), (44, 36, 40)
LIGHT = {RED: (226, 92, 76), BLUE: (92, 138, 200), GOLD: (250, 214, 104), GREEN: (106, 168, 96), BROWN: (164, 112, 66)}


class Card:
    def __init__(self):
        self.img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        for y in range(H):
            for x in range(W):
                corner = (x in (0, W - 1)) and (y in (0, H - 1))
                if not corner:
                    self.img.putpixel((x, y), (EDGE if x in (0, W - 1) or y in (0, H - 1) else PAPER) + (255,))

    def dot(self, x, y, c):
        x, y = round(x), round(y)
        if 1 <= x < W - 1 and 1 <= y < H - 1 and c is not None:
            self.img.putpixel((x, y), c + (255,))

    def rows(self, x, y, art, palette, flip=False):
        x, y = math.floor(x + 0.5), math.floor(y + 0.5)
        for j, row in enumerate(art):
            for i, k in enumerate(row):
                if k != ".":
                    self.dot(x + (len(row) - 1 - i if flip else i), y + j, palette[k])

    def disc(self, cx, cy, r, paint):
        if r < 8:  # the small ones all alike, on whole pixels
            cx, cy = math.floor(cx + 0.5), math.floor(cy + 0.5)
        for y in range(math.floor(cy - r) - 1, math.ceil(cy + r) + 2):
            for x in range(math.floor(cx - r) - 1, math.ceil(cx + r) + 2):
                d = math.hypot(x - cx, y - cy)
                if d <= r:
                    self.dot(x, y, paint(d, math.atan2(y - cy, x - cx)))


P = {"k": LINE, "r": RED, "b": BLUE, "g": GOLD, "G": LIGHT[GOLD], "v": GREEN, "V": LIGHT[GREEN], "s": SKIN, "m": BROWN, "M": LIGHT[BROWN], "w": WHITE, "R": LIGHT[RED], "B": LIGHT[BLUE], "d": DARK}


def coin(c, cx, cy, r):
    """A coin with its rays."""
    def paint(d, a):
        if d > r - 1:
            return LINE
        if d > r - 2 and r > 4:
            return GOLD
        if d < r * 0.34:
            return RED if r > 4 else GOLD
        return RED if math.cos(a * (8 if r > 6 else 4)) > 0.55 and r > 4 else LIGHT[GOLD]
    c.disc(cx, cy, r, paint)


CUP = ["kkkkkkk", "kRrrrRk", "kGggggk", ".krrrk.", "..kgk..", "..kgk..", ".kGggk.", "kkkkkkk"]
CUP_BIG = ["..kkkkkkkkkk..", ".kGgGgGgGgGgk.", "kRrrrrrrrrrrRk", "kRrrRrrrrRrrRk", "kRrRgRrrRgRrRk", "kRrrRrrrrRrrRk", ".kRrrrrrrrrRk.", "..kGgggggggk..", "...kkbbbbkk...", ".....kBbk.....", ".....kBbk.....", "....kGggGk....",
           "...kRrrrrRk...", "..kGgggggggk..", "..kkkkkkkkkk.."]
SWORD = ["..k..", ".kBk.", ".kBk.", ".kBk.", ".kBk.", ".kBk.", ".kBk.", "kgGgk", ".kRk.", ".kRk.", "..g.."]
CLUB = [".kkk.", "kVvvk", "kvVvk", ".kvk.", "kVvk.", ".kvvk", ".kvk.", "kvvk.", ".kvk.", ".kRk.", "..k.."]
SPOTS = {  # how the suits lie on the cards from the two to the seven: in parts of the card
    2: [(0.5, 0.27), (0.5, 0.73)], 3: [(0.5, 0.2), (0.5, 0.5), (0.5, 0.8)], 4: [(0.28, 0.25), (0.72, 0.25), (0.28, 0.75), (0.72, 0.75)],
    5: [(0.28, 0.22), (0.72, 0.22), (0.5, 0.5), (0.28, 0.78), (0.72, 0.78)], 6: [(0.28, 0.2), (0.72, 0.2), (0.28, 0.5), (0.72, 0.5), (0.28, 0.8), (0.72, 0.8)],
    7: [(0.28, 0.19), (0.72, 0.19), (0.5, 0.345), (0.28, 0.5), (0.72, 0.5), (0.28, 0.81), (0.72, 0.81)]}


def suit(c, which, cx, cy, big=False, upside=False):
    if which == 0:
        coin(c, cx, cy, 11.4 if big else 5.2)
        return
    if big and which == 1:
        art = CUP_BIG
    elif big:  # one long sword, one great club
        art = [r for r in (SWORD if which == 2 else CLUB)]
        wide = []
        for k, r in enumerate(art):
            twice = "".join(ch * 2 for ch in r)
            wide += [twice] * (3 if 0 < k < len(art) - 2 and which == 2 else 2 if which == 2 else 3)
        art = wide
    else:
        art = (CUP, SWORD, CLUB)[which - 1]
    if upside:
        art = art[::-1]
    c.rows(cx - (len(art[0]) - 1) / 2, cy - (len(art) - 1) / 2, art, P)


def number(c, rank):
    """A small numeral in the corners, for who has not grown up with these cards."""
    digits = {"1": ["01", "11", "01", "01", "01"], "2": ["111", "001", "111", "100", "111"], "3": ["111", "001", "011", "001", "111"], "4": ["101", "101", "111", "001", "001"], "5": ["111", "100", "111", "001", "111"],
              "6": ["111", "100", "111", "101", "111"], "7": ["111", "001", "010", "010", "010"], "8": ["111", "101", "111", "101", "111"], "9": ["111", "101", "111", "001", "111"], "0": ["111", "101", "101", "101", "111"]}
    x = 2
    for ch in str(rank):
        for j, row in enumerate(digits[ch]):
            for i, v in enumerate(row):
                if v == "1":
                    c.dot(x + i, 2 + j, LINE)
                    c.dot(W - 1 - x - i, H - 3 - j, LINE)
        x += len(digits[ch][0]) + 1


ROBES = [(RED, BLUE), (BLUE, RED), (GREEN, GOLD), (GOLD, GREEN)]


def person(c, x, y, robe, trim, crown, hair, long=True):
    """Somebody from the head to the feet, the middle at x, the top at y."""
    r, t = robe, trim
    if crown == "king":
        c.rows(x - 4, y - 3, ["g.g.g.g.g", "ggggggggg", "grgbgrgbg"], P)
    elif crown == "lady":
        c.rows(x - 4, y - 1, ["..ggggg..", ".gGrGrGg."], P)
    else:
        c.rows(x - 4, y - 2, ["...kkk.ww", "..krrrkw.", ".krrrrrk."], P)
    for j in range(8):  # the head
        for i in range(-3, 4):
            edge = abs(i) == 3
            c.dot(x + i, y + j, hair if edge or j == 0 else SKIN)
    for i in (-1, 1):
        c.dot(x + i, y + 3, DARK)
    c.dot(x, y + 5, (206, 148, 116))
    c.dot(x, y + 6, RED)
    if crown == "king":
        for j, w in ((5, 3), (6, 2), (7, 2), (8, 1)):
            for i in range(-w, w + 1):
                if not (j == 5 and abs(i) < 2):
                    c.dot(x + i, y + j, hair)
    bottom = 34 if long else 17
    for j in range(8, bottom):  # the robe, wider towards the ground
        w = 4 + (j - 8) * (0.16 if long else 0.1)
        for i in range(-math.ceil(w), math.ceil(w) + 1):
            if abs(i) <= w:
                edge = abs(i) > w - 1
                c.dot(x + i, y + j, LINE if edge else t if i == 0 or j in (14, 15) or (long and j > bottom - 4) else LIGHT.get(r, r) if (i + j) % 5 == 0 else r)
    if long:
        for i in (-2, 2):
            c.dot(x + i, y + bottom, DARK)


def arm(c, x0, y0, x1, y1, colour):
    n = 12
    for k in range(n + 1):
        for d in (0, 1):
            c.dot(x0 + (x1 - x0) * k / n, y0 + (y1 - y0) * k / n + d, colour if k < n - 2 else SKIN)


def horse(c, x, y, coat, cloth):
    light = tuple(min(255, v + 26) for v in coat)
    c.rows(x, y, ["....kk...................", "...kcck..................", "..kcccck.................", ".kcdcccck................", "kccccccck................", "kccckcccck...............", ".kk.kcccckkkkkkkkkkk.....", ".....kccccttttttccccck...", ".....kcccctttttt cccccck.".replace(" ", "c"),
                  ".....kcccctttttttccccckk.", ".....kccccctttttcccccck.k", "......kcccccccccccccck..k", "......kcckkkkkkkkkccck..k", "......kck.kck...kck.kck..", "......kck.kck...kck.kck..", ".....kck..kck...kck..kck.", ".....kk...kk....kk...kk.."],
           {"k": LINE, "c": coat, "d": DARK, "t": cloth})
    for i in range(6):
        c.dot(x + 9 + i * 2, y + 10, light)


def card(which, rank):
    c = Card()
    if rank == 1:
        suit(c, which, (W - 1) / 2, (H - 1) / 2, big=True)
        for dx, dy in ((7, 10), (W - 8, 10), (7, H - 11), (W - 8, H - 11)):  # leaves in the corners
            c.rows(dx - 2, dy - 2, ["..V..", ".VvV.", "VvrvV", ".VvV.", "..V.."], P)
    elif rank <= 7:
        for n, (x, y) in enumerate(SPOTS[rank]):
            suit(c, which, x * (W - 1), y * (H - 1), upside=which in (2, 3) and y > 0.55)
        if which == 0 and rank == 7:  # the settebello has a garland
            for k in range(24):
                a = k * math.pi / 12
                c.dot((W - 1) / 2 + math.cos(a) * 3.4, (H - 1) * 0.655 + math.sin(a) * 3.4, RED if k % 2 else GREEN)
    else:
        robe, trim = ROBES[which]
        hair = [(94, 58, 34), (60, 44, 36), (150, 104, 50), (168, 160, 150)][(which + rank) % 4]
        if rank == 9:
            horse(c, 5, 34, [(202, 170, 128), (150, 104, 66), (214, 208, 198), (112, 80, 60)][which], trim)
            person(c, 19, 21, robe, trim, "page", hair, long=False)
            arm(c, 16, 31, 10, 25, robe)
            c.rows(13, 36, ["kk", "rk", ".k"], P)  # the rein
            hold = (8, 17)
        else:
            x = 19
            person(c, x, 12, robe, trim, "king" if rank == 10 else "lady", hair if rank == 10 else [(60, 40, 30), (150, 96, 44), (36, 28, 26), (176, 120, 56)][which])
            arm(c, x - 3, 22, 9, 19, robe)
            arm(c, x + 3, 23, x + 4, 30, robe)
            hold = (8, 14)
        if which == 0:
            coin(c, hold[0], hold[1], 5.2)
        elif which == 1:
            c.rows(hold[0] - 3, hold[1] - 4, CUP, P)
        else:
            c.rows(hold[0] - 2, hold[1] - 7, SWORD if which == 2 else CLUB, P)
    number(c, rank)
    return c.img


def back():
    c = Card()
    for y in range(2, H - 2):
        for x in range(2, W - 2):
            edge = x in (2, W - 3) or y in (2, H - 3)
            a, b = (x + y) % 8, (x - y) % 8
            c.dot(x, y, WHITE if edge else (222, 206, 160) if a == 0 or b == 0 else (36, 74, 136) if (x // 4 + y // 4) % 2 else (48, 92, 160))
    for dy, art in enumerate(["..kkk..", ".kgGgk.", "kgGrGgk", "kGrrrGk", "kgGrGgk", ".kgGgk.", "..kkk.."]):
        c.rows((W - 7) // 2, (H - 7) // 2 + dy, [art], P)
    return c.img


if __name__ == "__main__":
    random.seed(1)
    sheet = Image.new("RGBA", (W * 10, H * 5), (0, 0, 0, 0))
    for s in range(4):
        for r in range(1, 11):
            sheet.paste(card(s, r), (W * (r - 1), H * s))
    sheet.paste(back(), (0, H * 4))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    sheet.save(OUT)
    print(OUT)
    if len(sys.argv) > 1:
        page = Image.new("RGB", sheet.size, (38, 92, 62))
        page.paste(sheet, (0, 0), sheet)
        page.resize((sheet.width * 4, sheet.height * 4), Image.NEAREST).save(sys.argv[1])
