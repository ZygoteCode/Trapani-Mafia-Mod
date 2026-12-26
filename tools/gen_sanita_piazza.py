#!/usr/bin/env python3
"""
What the health service puts up in a square (phase 27 [OS-43, OS-47, OS-48]): the gazebo of the first aid of the feasts, with a folding bed, a table and a stack of water; the folding bed by itself, for the days when the beds are not
enough; the banner of those who work there and are too few. No emblem of any body, no cross in red: only words.

    python tools/gen_sanita_piazza.py                    draws the textures and writes the drafts (.../block/sanita_piazza)
    python tools/blockbench_mcp.py porta sanita_piazza   takes them through the MCP: project, checks, exports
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

M, W = "sanita_piazza", "sanita_piazza_scritte"
K = 4
draft.SIZES.update({M: 64, W: (96 * K, 48 * K)})
COLOURS = (("CANVAS", "#F3F2EC"), ("GREEN", "#2E8A56"), ("ALU", "#B8BEC4"), ("DARK", "#2A2E34"), ("BED", "#D96A2C"), ("SHEET", "#EFF3F4"), ("PILLOW", "#DDE8EC"), ("WOOD", "#B08A5C"), ("WATER", "#A9D2E4"), ("CAP", "#2F7FA8"), ("BOX", "#C9A472"), ("BLANKET", "#4A7FA0"),
           ("CLOTH", "#F7F4EA"), ("POLE", "#9A6B3C"), ("INK", "#23365C"), ("PAPER", "#FBFAF4"))
AT = {name: R(M, 16 * (k % 4), 16 * (k // 4), 16 * (k % 4) + 16, 16 * (k // 4) + 16) for k, (name, _) in enumerate(COLOURS)}
SIDES = "north south east west"


def textures():
    rng = random.Random(2791)
    s = Sheet(64, 64, 9540)
    for k, (name, colour) in enumerate(COLOURS):
        for y in range(16):
            for x in range(16):
                f = 1 + rng.uniform(-0.03, 0.03)
                if name in ("CANVAS", "CLOTH") and (x + y) % 7 == 0 or name in ("WOOD", "POLE") and y % 5 == 0 or name == "BLANKET" and y % 4 == 0:
                    f *= 0.93
                s.px(16 * (k % 4) + x, 16 * (k // 4) + y, shade(hexc(colour), f))
    s.save(M)
    s = Sheet(96 * K, 48 * K, 9541)

    def valance(d, w, h):
        d.rectangle((0, 0, w, h), fill="#2E8A56"), d.rectangle((0, h * 0.9, w, h), fill="#F3F2EC")
        middle(d, (0, 0, w, h * 0.9), "PRIMO SOCCORSO", BOLD, 150, "#FFFFFF")
    lettering(s, 0, 0, 64 * K, 7 * K, valance)

    def banner(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F7F4EA")
        d.rectangle((w * 0.01, h * 0.04, w * 0.99, h * 0.96), outline="#C23B2E", width=8)
        middle(d, (w * 0.02, h * 0.05, w * 0.98, h * 0.5), "PIÙ PERSONALE", BOLD, 168, "#23365C"), middle(d, (w * 0.02, h * 0.44, w * 0.98, h * 0.8), "MENO ATTESE", BOLD, 140, "#C23B2E")
        middle(d, (w * 0.02, h * 0.77, w * 0.98, h * 0.95), "Camici Stanchi - lavoratori della sanità", NARROW, 56, "#4A5560")
    lettering(s, 0, 8 * K, 80 * K, 24 * K, banner)

    def sheet(d, w, h):
        d.rectangle((0, 0, w, h), fill="#FBFAF4"), d.rectangle((0, 0, w, h * 0.2), fill="#23365C")
        middle(d, (0, 0, w, h * 0.2), "FIRME", BOLD, 90, "#FFFFFF")
        for k in range(8):
            d.line((w * 0.08, h * (0.3 + k * 0.08), w * 0.92, h * (0.3 + k * 0.08)), fill="#8A94A0", width=3)
            if k < 6:
                d.line((w * 0.12, h * (0.28 + k * 0.08), w * (0.4 + 0.06 * (k % 3)), h * (0.27 + k * 0.08)), fill="#2F4F8A", width=5)
    lettering(s, 82 * K, 8 * K, 12 * K, 16 * K, sheet)
    s.save(W)


def bed(p, x, z, key=""):
    """A folding bed, its head towards the north: four crossed legs, the cloth, the pillow, a blanket folded at the foot."""
    for n, (dx, dz) in enumerate(((0.6, 1), (10.2, 1), (0.6, 26), (10.2, 26))):
        p.box("%sgamba_%d" % (key, n), (x + dx, 0, z + dz), (x + dx + 1.2, 7, z + dz + 1.2), AT["ALU"], ALL)
    for n, dx in enumerate((0, 11)):
        p.box("%slongherone_%d" % (key, n), (x + dx, 7, z), (x + dx + 1, 8, z + 16), AT["ALU"], ALL), p.box("%slongherone_b%d" % (key, n), (x + dx, 7, z + 16), (x + dx + 1, 8, z + 28), AT["ALU"], ALL)
    p.box(key + "telo_0", (x + 1, 7.4, z), (x + 11, 8.4, z + 16), AT["BED"], ALL), p.box(key + "telo_1", (x + 1, 7.4, z + 16), (x + 11, 8.4, z + 28), AT["BED"], ALL)
    p.box(key + "lenzuolo", (x + 1.4, 8.4, z + 6), (x + 10.6, 8.9, z + 20), AT["SHEET"], ALL), p.box(key + "cuscino", (x + 2, 8.4, z + 0.8), (x + 10, 10.2, z + 5.6), AT["PILLOW"], ALL)
    p.box(key + "coperta", (x + 1.6, 8.4, z + 21), (x + 10.4, 10.4, z + 26.4), AT["BLANKET"], ALL)


def pieces():
    # the piece is seen from the front, the north: what is deep goes towards the south, and is moved a block back at the end
    p = Piece("gazebo_soccorso", M, W, ao=False)
    for n, (x, z) in enumerate(((0.6, 0.6), (46.2, 0.6), (0.6, 30.2), (46.2, 30.2))):
        for k in range(3):
            p.box("gamba_%d%d" % (n, k), (x, 16 * k, z), (x + 1.2, min(38, 16 * k + 16), z + 1.2), AT["ALU"], SIDES + " up")
        p.box("piede_%d" % n, (x - 0.6, 0, z - 0.6), (x + 1.8, 0.7, z + 1.8), AT["DARK"], ALL)
    for n, z in enumerate((0.2, 31.2)):
        for k in range(3):
            j = 2 - k if n == 0 else k
            p.box("mantovana_%d%d" % (n, k), (16 * k, 33, z), (16 * k + 16, 39, z + 0.6), AT["GREEN"], ALL, {"north" if n == 0 else "south": R(W, j * 64 * K / 3, 0, (j + 1) * 64 * K / 3, 7 * K)})
    for n, x in enumerate((0.2, 47.2)):
        for k in range(2):
            p.box("fianco_%d%d" % (n, k), (x, 33, 16 * k), (x + 0.6, 39, 16 * k + 16), AT["GREEN"], ALL)
    for lev, (inset, y) in enumerate(((0, 39), (4, 40.6), (9, 42.2), (14, 43.8))):
        for k in range(3):
            for j in range(2):
                x0, x1, z0, z1 = max(inset, 16 * k), min(48 - inset, 16 * k + 16), max(inset * 0.66, 16 * j), min(32 - inset * 0.66, 16 * j + 16)
                if x1 > x0 and z1 > z0:
                    p.box("tetto_%d%d%d" % (lev, k, j), (x0, y, z0), (x1, y + 1.6, z1), AT["CANVAS"] if lev % 2 == 0 else AT["GREEN"], ALL)
    bed(p, 32, 2, "letto_")
    p.box("piano", (4, 12, 14), (26, 13, 24), AT["WOOD"], ALL)
    for n, (x, z) in enumerate(((5, 15), (24, 15), (5, 22), (24, 22))):
        p.box("cavalletto_%d" % n, (x, 0, z), (x + 1.2, 12, z + 1.2), AT["ALU"], SIDES)
    for n in range(6):
        x, z = 6 + (n % 3) * 2.4, 16 + (n // 3) * 2.6
        p.box("bottiglia_%d" % n, (x, 13, z), (x + 1.6, 17, z + 1.6), AT["WATER"], ALL), p.box("tappo_%d" % n, (x + 0.4, 17, z + 0.4), (x + 1.2, 17.6, z + 1.2), AT["CAP"], ALL)
    p.box("scatola", (16, 13, 15.6), (23, 17, 21), AT["BOX"], ALL), p.box("fogli", (16.6, 17, 16.4), (21, 17.4, 20.4), AT["PAPER"], ALL)
    for e in p.elements:
        e["from"][2], e["to"][2] = round(e["from"][2] - 16, 3), round(e["to"][2] - 16, 3)
    p.write()

    p = Piece("brandina", M, ao=False)
    bed(p, 2, 1)
    for e in p.elements:
        e["from"][2], e["to"][2] = round(e["from"][2] - 14, 3), round(e["to"][2] - 14, 3)
    p.write()

    p = Piece("striscione_sanita", W, M, ao=False)
    for n, x in enumerate((0.4, 78)):
        for k in range(3):
            p.box("asta_%d%d" % (n, k), (x, 16 * k, 7.2), (x + 1.6, min(44, 16 * k + 16), 8.8), AT["POLE"], ALL)
        p.box("base_%d" % n, (x - 0.4 if n == 0 else x - 1.2, 0, 4), (x + 2.8 if n == 0 else x + 2, 1.4, 12), AT["DARK"], ALL)
    for k in range(5):
        x0, x1 = max(2, 16 * k), min(78, 16 * k + 16)
        a, b = (80 - x0) * K, (80 - x1) * K  # read from the north: the east is on the left
        p.box("telo_%d" % k, (x0, 18, 7.8), (x1, 42, 8.2), AT["CLOTH"], "north south up down", {"north": R(W, b, 8 * K, a, 32 * K)})
        p.box("telo_dietro_%d" % k, (x0, 18, 8.2), (x1, 42, 8.24), AT["CLOTH"], "south")
    p.box("cartellina", (1.8, 20, 6.4), (8.8, 29, 7.2), AT["DARK"], ALL, {"north": R(W, 82 * K, 8 * K, 94 * K, 24 * K)})
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "sanita_piazza")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    textures()
    pieces()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
