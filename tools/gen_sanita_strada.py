#!/usr/bin/env python3
"""
What the health service leaves in the street (phase 27 [OS-29, OS-30, OS-31]): a moped on its side with the helmet beside it, the board of a shop shut to be cleaned, the first-aid box of a beach, white
and green. No maker, no plate one can read, nobody hurt to be seen.

    python tools/gen_sanita_strada.py                    draws the textures and writes the drafts (.../block/sanita_strada)
    python tools/blockbench_mcp.py porta sanita_strada   takes them through the MCP: project, checks, exports
"""
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW, middle
from gen_rifatti import shade
from gen_vendere import lettering

M, W = "sanita_strada", "sanita_strada_scritte"
K = 4
W2, Q = "sanita_piazzola", 2
draft.SIZES.update({M: 64, W: (64 * K, 32 * K), W2: (96 * Q, 80 * Q)})
COLOURS = (("RED", "#B8322A"), ("DARK", "#24272C"), ("STEEL", "#AEB6BC"), ("RUBBER", "#17181B"), ("SEAT", "#33302E"), ("LAMP", "#F4EDC8"), ("AMBER", "#E79A2C"), ("HELMET", "#2C5FA0"), ("VISOR", "#8FB6C8"), ("WHITE", "#EFF2EE"),
           ("GREEN", "#2E8A56"), ("POLE", "#9AA2A6"), ("WOOD", "#A87E50"), ("ORANGE", "#E0662A"), ("LINING", "#5A5450"), ("PLATE", "#E8E6DC"))
AT = {name: R(M, 16 * (k % 4), 16 * (k // 4), 16 * (k % 4) + 16, 16 * (k // 4) + 16) for k, (name, _) in enumerate(COLOURS)}


def textures():
    rng = random.Random(2731)
    s = Sheet(64, 64, 9500)
    for k, (name, colour) in enumerate(COLOURS):
        for y in range(16):
            for x in range(16):
                f = 1 + rng.uniform(-0.03, 0.03) + (0.14 if y < 2 and name in ("RED", "HELMET") else 0)
                if name == "RUBBER" and (x + y) % 3 == 0 or name == "WOOD" and y % 5 == 0:
                    f *= 0.82
                if name == "RED" and (x * 7 + y * 3) % 41 == 0:  # scratched
                    f *= 1.35
                s.px(16 * (k % 4) + x, 16 * (k // 4) + y, shade(hexc(colour), f))
    s.save(M)
    s = Sheet(64 * K, 32 * K, 9501)

    def shut(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F6F4EA"), d.rectangle((0, 0, w, h * 0.2), fill="#2E8A6A"), d.rectangle((0, h * 0.86, w, h), fill="#2E8A6A")
        middle(d, (0, h * 0.24, w, h * 0.44), "CHIUSO", BOLD, 150, "#22423A"), middle(d, (0, h * 0.44, w, h * 0.6), "per sanificazione", NARROW, 82, "#22423A")
        middle(d, (0, h * 0.64, w, h * 0.8), "si riapre domani", NARROW, 74, "#4A5A54")
    lettering(s, 0, 0, 24 * K, 32 * K, shut)

    def cross(d, w, h):
        d.rectangle((0, 0, w, h), fill="#2E8A56"), d.rectangle((w * 0.05, h * 0.05, w * 0.95, h * 0.95), outline="#FFFFFF", width=12)
        d.rectangle((w * 0.4, h * 0.2, w * 0.6, h * 0.8), fill="#FFFFFF"), d.rectangle((w * 0.2, h * 0.4, w * 0.8, h * 0.6), fill="#FFFFFF")
    lettering(s, 24 * K, 0, 16 * K, 16 * K, cross)

    def words(d, w, h):
        d.rectangle((0, 0, w, h), fill="#FFFFFF")
        middle(d, (0, 0, w, h * 0.5), "PRIMO", BOLD, 88, "#2E8A56"), middle(d, (0, h * 0.46, w, h), "SOCCORSO", BOLD, 72, "#2E8A56")
    lettering(s, 40 * K, 0, 16 * K, 8 * K, words)
    s.save(W)
    s = Sheet(96 * Q, 80 * Q, 9502)
    grey = random.Random(2732)
    for y in range(80 * Q):
        for x in range(96 * Q):
            dx, dy = x / Q - 40, y / Q - 40
            d = (dx * dx + dy * dy) ** 0.5
            letter = abs(dy) < 15 and (8.6 < abs(dx) < 13.4 or abs(dy) < 2.6 and abs(dx) < 10)
            white = 32.6 < d < 36.4 or letter
            s.px(x, y, shade(hexc("#EDEEEA" if white else "#5A5F64"), 1 + grey.uniform(-0.05, 0.05) - (0.12 if (x // Q) % 16 == 0 or (y // Q) % 16 == 0 else 0)))
    s.save(W2)


def wheel(p, name, cx, y, cz, r, high):
    """A wheel lying flat: four bars across, a hub."""
    for k in range(4):
        p.box("%s_%d" % (name, k), (cx - r, y + k * 0.01, cz - r * 0.42), (cx + r, y + high + k * 0.01, cz + r * 0.42), AT["RUBBER"], ALL, turn=("y", 45 * k, (cx, y, cz)) if k in (1, 2) else ("y", -45, (cx, y, cz)) if k == 3 else None)
    p.box(name + "_mozzo", (cx - 1.5, y - 0.2 + 0.25, cz - 1.5), (cx + 1.5, y + high + 0.3, cz + 1.5), AT["STEEL"], ALL)


def pieces():
    p = Piece("motorino_a_terra", M)
    wheel(p, "ruota_dietro", 5.4, 0.3, 9.6, 4.6, 2)
    wheel(p, "ruota_davanti", 25.4, 0.3, 9.6, 4.4, 1.8)
    p.box("telaio", (7, 1, 7), (20, 4.4, 11.6), AT["RED"], ALL), p.box("coda", (3, 0.8, 4.4), (12.4, 5.2, 8.4), AT["RED"], ALL), p.box("sella", (3.8, 1.2, 2.4), (13.6, 4.8, 4.4), AT["SEAT"], ALL)
    p.box("scudo", (17.8, 0.4, 3), (20.4, 5.8, 11.4), AT["RED"], ALL), p.box("sterzo", (18.6, 0.9, 0.4), (20.4, 5.2, 3), AT["RED"], ALL), p.box("manubrio", (19, 0, 0.2), (20, 9.2, 1.2), AT["DARK"], ALL)
    p.box("manopola", (18.8, 6.6, 0), (20.2, 9.6, 1.4), AT["RUBBER"], ALL), p.box("specchio", (17.4, 7.4, 0.6), (19, 8.2, 2.6), AT["STEEL"], ALL), p.box("faro", (20.4, 1.8, 0.8), (21.6, 4.4, 3.2), AT["LAMP"], ALL)
    p.box("forcella", (20.4, 1.4, 7.6), (26, 2.8, 9), AT["STEEL"], ALL, turn=("y", -14, (20.4, 2, 8.4))), p.box("parafango", (21.8, 0.8, 5.4), (28.2, 3, 7), AT["RED"], ALL, turn=("y", -10, (25, 2, 6.2)))
    p.box("marmitta", (4, 4.4, 9), (12, 6, 10.8), AT["STEEL"], ALL), p.box("targa", (1.6, 1.6, 5), (2.2, 4.4, 8), AT["PLATE"], ALL), p.box("fanale", (2, 1.8, 3.2), (3, 4.2, 4.6), AT["AMBER"], ALL), p.box("cavalletto", (9.4, 5, 10.6), (10.2, 6, 14.6), AT["DARK"], ALL)
    # the helmet: it was on, and it has done its work
    p.box("casco", (26.6, 0, 12.2), (31.4, 4.2, 15.8), AT["HELMET"], ALL), p.box("calotta", (27, 4.2, 12.6), (31, 5, 15.4), AT["HELMET"], ALL), p.box("visiera", (27.2, 1.6, 11.6), (30.8, 3.6, 12.2), AT["VISOR"], ALL), p.box("interno", (27.4, 0.3, 11.9), (30.6, 1.6, 12.2), AT["LINING"], ALL)
    p.write()

    p = Piece("cartello_sanificazione", M, W)
    for k, (z, turn, side) in enumerate(((5.2, 10, "north"), (10, -10, "south"))):
        p.box("tavola_%d" % k, (2, 0.6, z), (14, 16.4, z + 0.8), AT["WOOD"], "south north east west up down", {side: R(W, 0, 0, 24 * K, 32 * K)}, turn=("x", turn, (8, 16, 8)))
    p.box("cerniera", (3, 15.4, 5.5), (13, 16.2, 10.5), AT["STEEL"], ALL)
    p.write()

    p = Piece("cassetta_soccorso", M, W)
    p.box("palo", (7.2, 0, 8.4), (8.8, 22, 10), AT["POLE"], ALL), p.box("base", (5, 0, 6.2), (11, 1, 12.2), AT["POLE"], ALL)
    p.box("cassetta", (2, 13, 5), (14, 25, 9), AT["WHITE"], "south east west up down north", {"north": R(W, 24 * K, 0, 40 * K, 16 * K)})
    p.box("tettuccio", (1.4, 25, 4.2), (14.6, 25.8, 9.8), AT["GREEN"], ALL), p.box("scritta", (1.8, 26.2, 6.2), (14.2, 31.4, 7), AT["WHITE"], "south east west up down north", {"north": R(W, 40 * K, 0, 56 * K, 8 * K), "south": R(W, 40 * K, 0, 56 * K, 8 * K)})
    for k, x in enumerate((3, 12.4)):
        p.box("asta_%d" % k, (x, 25.8, 6.3), (x + 0.6, 26.4, 6.9), AT["POLE"], ALL)
    p.write()


def piazzola():
    """The pad of the helicopter: five by five blocks of a thin plate with the circle and the letter, in tiles of a block; the lamps of its edge; the sleeve that says where the wind comes from."""
    p = Piece("piazzola_h", W2, ao=False)
    for i in range(5):
        for j in range(5):
            u, v = i * 16 * Q, (4 - j) * 16 * Q  # the rows go away from who puts it down
            p.box("lastra_%d%d" % (i, j), (16 * i, 0, -16 * j), (16 * i + 16, 0.7, 16 - 16 * j), R(W2, 80 * Q, 0, 84 * Q, 4 * Q), "up north south east west", {"up": R(W2, u, v, u + 16 * Q, v + 16 * Q)})
    p.write()
    p = Piece("luce_piazzola", M, ao=False)
    p.box("base", (5.4, 0, 5.4), (10.6, 1.2, 10.6), AT["DARK"], ALL), p.box("corpo", (6.2, 1.2, 6.2), (9.8, 2.4, 9.8), AT["STEEL"], ALL), p.box("vetro", (6.6, 2.4, 6.6), (9.4, 4.6, 9.4), AT["LAMP"], ALL)
    p.write()
    p = Piece("manica_vento", M, W2, ao=False)
    p.box("piede", (5, 0, 10), (11, 1, 16), AT["DARK"], ALL), p.box("palo", (7.4, 1, 12.4), (8.6, 46, 13.6), AT["POLE"], ALL), p.box("luce", (7, 46, 12), (9, 48, 14), AT["AMBER"], ALL), p.box("anello", (5.6, 38.6, 11.8), (10.4, 43.4, 12.4), AT["STEEL"], ALL)
    # the cone streams towards the front, thinner and lower: five rings, orange and white
    y, z, r = 41.0, 11.8, 2.4
    for k in range(5):
        a = 5.4
        p.box("tela_%d" % k, (8 - r, y - r, z - a), (8 + r, y + r, z), AT["ORANGE"] if k % 2 == 0 else AT["WHITE"], ALL, turn=("x", (-22.5, -22.5, 0, 0, 22.5)[k] * 0.34, (8, y, z)))
        y, z, r = y - (0.9 if k < 3 else 1.3), z - a, r * 0.88
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "sanita_strada")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    textures()
    pieces()
    piazzola()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
