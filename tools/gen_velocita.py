#!/usr/bin/env python3
"""
What tells who drives how fast they go (phase 19 [NC3-125]): the panel at the gates of the towns with one's own speed and a face, the sign that says long before that the speed is checked, the camera on its post, and the same
with a bag over its head when the council wants none. Facing north: read by whoever comes from the north. Also the typeface of the lamps of the panel (font/led.json).

    python tools/gen_velocita.py                       draws the textures, the typeface, the drafts (.../block/velocita)
    python tools/blockbench_mcp.py porta velocita      takes them through the MCP: project, checks, exports
"""
import json
import os

from PIL import Image

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_interni import ALL, R, SIDES
from gen_interni_textures import Sheet
from gen_rifatti import shade, smooth
from gen_arredi_textures import hexc

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "features", "arredi", "main", "resources", "assets", "trapani_mafia")
N = "velocita"
draft.SIZES.update({N: 64})
ZINC, DARK, GREY, WHITE = (R(N, 16 * k, 0, 16 * k + 16, 16, True) for k in range(4))
ORANGE, SOLAR, SACK, LENS = (R(N, 16 * k, 16, 16 * k + 16, 32, True) for k in range(4))

DIGITS = {
    "0": "01110 10001 10011 10101 11001 10001 01110", "1": "00100 01100 00100 00100 00100 00100 01110", "2": "01110 10001 00001 00110 01000 10000 11111", "3": "01110 10001 00001 00110 00001 10001 01110",
    "4": "00010 00110 01010 10010 11111 00010 00010", "5": "11111 10000 11110 00001 00001 10001 01110", "6": "00110 01000 10000 11110 10001 10001 01110", "7": "11111 00001 00010 00100 01000 01000 01000",
    "8": "01110 10001 10001 01110 10001 10001 01110", "9": "01110 10001 10001 01111 00001 00010 01100",
}
LETTERS = {
    "A": "01110 10001 10001 11111 10001 10001 10001", "B": "11110 10001 10001 11110 10001 10001 11110", "C": "01110 10001 10000 10000 10000 10001 01110", "D": "11110 10001 10001 10001 10001 10001 11110",
    "E": "11111 10000 10000 11110 10000 10000 11111", "F": "11111 10000 10000 11110 10000 10000 10000", "G": "01110 10001 10000 10111 10001 10001 01110", "H": "10001 10001 10001 11111 10001 10001 10001",
    "I": "11100 01000 01000 01000 01000 01000 11100", "J": "00111 00010 00010 00010 00010 10010 01100", "K": "10001 10010 10100 11000 10100 10010 10001", "L": "10000 10000 10000 10000 10000 10000 11111",
    "M": "10001 11011 10101 10101 10001 10001 10001", "N": "10001 11001 10101 10011 10001 10001 10001", "O": "01110 10001 10001 10001 10001 10001 01110", "P": "11110 10001 10001 11110 10000 10000 10000",
    "Q": "01110 10001 10001 10001 10101 10010 01101", "R": "11110 10001 10001 11110 10100 10010 10001", "S": "01111 10000 10000 01110 00001 00001 11110", "T": "11111 00100 00100 00100 00100 00100 00100",
    "U": "10001 10001 10001 10001 10001 10001 01110", "V": "10001 10001 10001 10001 10001 01010 00100", "W": "10001 10001 10001 10101 10101 11011 10001", "X": "10001 10001 01010 00100 01010 10001 10001",
    "Y": "10001 10001 01010 00100 00100 00100 00100", "Z": "11111 00001 00010 00100 01000 10000 11111", ":": "00000 00000 10000 00000 10000 00000 00000", ",": "00000 00000 00000 00000 11000 01000 10000",
    ".": "00000 00000 00000 00000 00000 11000 11000", "-": "00000 00000 00000 11110 00000 00000 00000", "/": "00001 00010 00010 00100 01000 01000 10000", "€": "00111 01000 11110 01000 11110 01000 00111",
}
FACES = {"☺": "0011111100 0100000010 1010000101 1010000101 1000000001 1010000101 1001111001 0100000010 0011111100", "☹": "0011111100 0100000010 1010000101 1010000101 1000000001 1001111001 1010000101 0100000010 0011111100"}


def font():
    """Every lamp is a round dot of its own, as on the real ones: three pixels, one of dark between them."""
    chars, dot, gap, row_of = "".join(DIGITS) + "".join(FACES) + "".join(LETTERS), 3, 1, 12
    chars += " " * (-len(chars) % row_of)  # rows of the same length: the empty ones are nobody's
    step, wide, high = dot + gap, 10 * (dot + gap), 9 * (dot + gap)
    sheet = Image.new("RGBA", (wide * row_of, high * (len(chars) // row_of)))
    for k, c in enumerate(chars):
        if c == " ":
            continue
        rows = (DIGITS.get(c) or LETTERS.get(c) or FACES[c]).split()
        for j, row in enumerate(rows):
            for i, on in enumerate(row):
                if on == "1":
                    for y in range(dot):
                        for x in range(dot):
                            corner = (x in (0, dot - 1)) and (y in (0, dot - 1))
                            sheet.putpixel((k % row_of * wide + i * step + x, k // row_of * high + (len(rows) == 7) * step * 2 + j * step + y), (255, 255, 255, 120 if corner else 255))
    path = os.path.join(ASSETS, "textures", "font", "led.png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    sheet.save(path)
    with open(os.path.join(ASSETS, "font", "led.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"providers": [{"type": "space", "advances": {" ": 5}}, {"type": "bitmap", "file": "trapani_mafia:font/led.png", "height": 14, "ascent": 14, "chars": [chars[k:k + row_of].replace(" ", "\0") for k in range(0, len(chars), row_of)]}]}, f, ensure_ascii=False, indent=2)
        f.write("\n")


def textures():
    s = Sheet(64, 64, 9125)
    smooth(s, 0, 0, 16, 16, "#9BA3A8", 1.12, 0.86)
    smooth(s, 16, 0, 32, 16, "#16181B", 1.2, 0.85)
    smooth(s, 32, 0, 48, 16, "#737B82", 1.14, 0.84)
    smooth(s, 48, 0, 64, 16, "#EEF0EE", 1.03, 0.94)
    for y in range(16):
        for x in range(16):
            s.px(x, 16 + y, shade(hexc("#E0761E" if (x + y) // 4 % 2 else "#F1F2EE"), 1 + s.rng.uniform(-0.05, 0.05)))
            line = x % 5 == 0 or y % 5 == 0
            s.px(16 + x, 16 + y, shade(hexc("#C9D2DA" if line else "#17306B"), 1 + s.rng.uniform(-0.08, 0.08)))
            s.px(32 + x, 16 + y, shade(hexc("#1B1C1F"), 1.0 + (0.5 if (x * 2 + y) % 7 == 0 else 0) + s.rng.uniform(-0.12, 0.12)))
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            s.px(48 + x, 16 + y, shade(hexc("#0D1420" if d > 6.4 else "#4B6E93" if d > 3 else "#1D2B40"), 1.35 if x + y < 11 and d < 5 else 1.0))
    # the sign: a car, a camera and the waves between them, black on white in its frame
    for y in range(32):
        for x in range(48):
            edge = x in (0, 47) or y in (0, 31)
            s.px(x, 32 + y, hexc("#F4F4F0") if not edge else hexc("#22252A"))
    ink = hexc("#22252A")

    def fill(x0, y0, x1, y1, c=ink):
        for yy in range(y0, y1):
            for xx in range(x0, x1):
                s.px(xx, 32 + yy, c)
    fill(18, 3, 30, 11)
    fill(21, 1, 26, 3)
    for y in range(4, 10):
        for x in range(20, 28):
            d = ((x - 23.5) ** 2 + (y - 6.5) ** 2) ** 0.5
            if d < 3:
                s.px(x, 32 + y, hexc("#F4F4F0") if d > 1.6 else ink)
    for k, (x0, x1) in enumerate(((14, 16), (11, 13), (32, 34), (35, 37))):
        fill(x0, 4 + (k in (1, 3)) * -1, x1, 10 + (k in (1, 3)))
    s.save(N)


def panel():
    """Three metres: a post, the box of the lamps, the little panel for the sun over it."""
    p = Piece("pannello_velocita", N)
    p.box("piede", (5, 0, 5), (11, 1, 11), DARK, SIDES + " up")
    p.box("palo", (7.2, 1, 7.4), (8.8, 44, 9), ZINC, SIDES + " up")
    p.box("cassa", (0.6, 23, 5.6), (15.4, 42, 7.4), DARK, ALL, {"south": ZINC})
    p.box("cornice_su", (0.2, 41.6, 5.2), (15.8, 42.4, 7.6), ZINC, ALL)
    p.box("cornice_giu", (0.2, 22.6, 5.2), (15.8, 23.4, 7.6), ZINC, ALL)
    for k, x in enumerate((0.2, 15)):
        p.box("cornice_%d" % k, (x, 23.4, 5.2), (x + 0.8, 41.6, 7.6), ZINC, "north south east west")
    p.box("sole", (2.4, 46.4, 5.6), (13.6, 46.9, 13), SOLAR, ALL, {"down": DARK}, turn=("x", 22.5, (8, 46.6, 9)))
    p.box("sole_braccio", (7.4, 43.6, 7.8), (8.6, 46.8, 9), ZINC, SIDES)
    p.write()


def sign():
    p = Piece("cartello_autovelox", N)
    p.box("piede", (6.2, 0, 6.6), (9.8, 0.6, 10.2), ZINC, SIDES + " up")
    p.box("palo", (7.4, 0.6, 7.8), (8.6, 45, 9), ZINC, SIDES + " up")
    p.box("tabella", (-0.5, 32, 7.2), (16.5, 44.6, 7.2), R(N, 0, 32, 48, 64), "north")
    p.box("retro", (-0.5, 32, 7.5), (16.5, 44.6, 7.5), ZINC, "south")
    for k, y in enumerate((34.4, 41.6)):
        p.box("staffa_%d" % k, (6.4, y, 7.5), (9.6, y + 0.8, 9.3), ZINC, SIDES + " up down")
    p.write()


def camera(name, covered):
    p = Piece(name, N)
    p.box("piede", (4.6, 0, 4.6), (11.4, 0.8, 11.4), DARK, SIDES + " up")
    p.box("palo", (6.6, 0.8, 6.6), (9.4, 18, 9.4), GREY, SIDES)
    p.box("fascia", (6.4, 11, 6.4), (9.6, 15, 9.6), ORANGE, SIDES)
    if covered:
        p.box("sacco", (2.6, 16.4, 3.4), (13.4, 31.4, 12.6), SACK, ALL)
        p.box("sacco_nodo", (5.4, 15.2, 5.4), (10.6, 16.6, 10.6), SACK, SIDES + " down")
        p.box("spago", (5.2, 16, 5.2), (10.8, 16.5, 10.8), ORANGE, SIDES)
    else:
        p.box("cassa", (3.4, 18, 4.2), (12.6, 30.4, 11.8), GREY, ALL, {"up": ZINC})
        p.box("tettuccio", (2.8, 30.4, 3.2), (13.2, 31.2, 12.6), ZINC, ALL)
        for s, z in (("davanti", 4.16), ("dietro", 11.84)):
            face = "north" if s == "davanti" else "south"
            p.box("obiettivo_" + s, (4.4, 24.4, z), (8.6, 28.6, z), LENS, face)
            p.box("flash_" + s, (9.2, 24.6, z), (11.8, 28.4, z), WHITE, face)
            p.box("riga_" + s, (3.8, 20, z), (12.2, 22, z), ORANGE, face)
    p.write()


def main():
    textures()
    font()
    draft.OUT = os.path.join(PACK, "models", "block", N)
    os.makedirs(draft.OUT, exist_ok=True)
    panel()
    sign()
    camera("autovelox", False)
    camera("autovelox_coperto", True)


if __name__ == "__main__":
    main()
