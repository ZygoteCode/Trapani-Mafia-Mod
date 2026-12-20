#!/usr/bin/env python3
"""
The friggitoria of the panellaro (phase 16 [NC-40]): the steel fryer standing on the floor with its well of oil and the panelle floating golden in it,
the big aluminium pot on the gas ring with the chickpea batter and the wooden paddle, the marble table where the batter sets and is cut into squares.
Textures and first drafts as tools/gen_traslochi.py does; the pieces stand on the floor of their block, their back to the wall at z = 16.

    python tools/gen_friggitoria.py                       draws the textures and writes the drafts (.../block/friggitoria)
    python tools/blockbench_mcp.py porta friggitoria      takes them through the MCP: projects, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "friggitoria")
TEXTURES = ("acciaio_friggitrice", "olio_frittura", "panella_fritta", "impasto_ceci", "alluminio_pentola", "marmo_tavola", "legno_pala")
for texture in TEXTURES:
    draft.SIZES[texture] = 16


def textures():
    a = Sheet(16, 16, 4190)  # brushed steel: the strokes run across
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(hexc("#B9BEC4"), 1.0 + 0.05 * math.sin(y * 2.3 + x * 0.15) + a.rng.uniform(-0.02, 0.02)))
    for x in range(16):
        a.px(x, 0, shade(hexc("#D6DADF"), 1.0))
        a.px(x, 15, shade(hexc("#8E9399"), 1.0))
    a.save("acciaio_friggitrice")

    b = Sheet(16, 16, 4191)  # the oil, golden, with the bubbles round the frying
    for y in range(16):
        for x in range(16):
            b.px(x, y, shade(hexc("#C8902E"), 1.0 + 0.06 * math.sin(x * 0.9 + y * 0.7) + b.rng.uniform(-0.03, 0.03)))
    for _ in range(26):
        x, y = b.rng.randrange(16), b.rng.randrange(16)
        b.px(x, y, shade(hexc("#F2D27A"), 1.0))
    b.save("olio_frittura")

    c = Sheet(16, 16, 4192)  # a panella: pale gold in the middle, the fried edge darker, a few blisters
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            base = hexc("#D9A441") if edge < 2 else hexc("#EBC66A")
            c.px(x, y, shade(base, 1.0 + c.rng.uniform(-0.04, 0.04)))
    for _ in range(14):
        x, y = c.rng.randrange(3, 13), c.rng.randrange(3, 13)
        c.px(x, y, shade(hexc("#F6DE96"), 1.0))
    c.save("panella_fritta")

    d = Sheet(16, 16, 4193)  # the batter of chickpea flour, smooth, a ripple of the paddle
    for y in range(16):
        for x in range(16):
            ripple = 1.04 if (x - 8) ** 2 + (y - 8) ** 2 < 30 and ((x - 8) ** 2 + (y - 8) ** 2) % 9 < 2 else 1.0
            d.px(x, y, shade(hexc("#E6C35A"), ripple * (1 + d.rng.uniform(-0.015, 0.015))))
    d.save("impasto_ceci")

    e = Sheet(16, 16, 4194)  # dull aluminium, the dents of years
    for y in range(16):
        for x in range(16):
            e.px(x, y, shade(hexc("#A6ABB0"), 1.0 + 0.03 * math.cos(x * 0.8) + e.rng.uniform(-0.03, 0.03)))
    for x in range(16):
        e.px(x, 0, shade(hexc("#C9CDD1"), 1.0))
    e.save("alluminio_pentola")

    f = Sheet(16, 16, 4195)  # white marble with grey veins
    for y in range(16):
        for x in range(16):
            vein = abs(math.sin(x * 0.45 + y * 0.9 + 1.7 * math.sin(y * 0.3))) < 0.08
            f.px(x, y, shade(hexc("#9DA2A6") if vein else hexc("#ECEAE4"), 1.0 + f.rng.uniform(-0.02, 0.02)))
    f.save("marmo_tavola")

    g = Sheet(16, 16, 4196)  # the wood of the paddle, pale, worn smooth
    g.wood(0, 0, 16, 16, "#C9A26A", along="y")
    g.save("legno_pala")


STEEL, OIL, PANELLA, BATTER, ALU, MARBLE, WOOD = (R(t, 0, 0, 16, 16, True) for t in TEXTURES)


def fryer():
    p = Piece("friggitrice_panelle", "acciaio_friggitrice", "olio_frittura", "panella_fritta", ao=False)
    p.box("mobile", (1, 0, 2), (15, 11, 14), STEEL, ALL)
    p.box("bordo", (1, 11, 2), (15, 12, 14), STEEL, "north south east west")
    p.box("olio", (2, 11.4, 3), (14, 11.4, 13), OIL, "up")
    for k, (x, z, a) in enumerate(((3, 4, 10), (6.5, 6, -14), (9.5, 4.5, 24), (4.5, 8.5, -6), (8, 9.5, 16), (11, 8, -20))):
        p.box("panella_%d" % k, (x, 11.4, z), (x + 2.5, 11.9, z + 2.5), PANELLA, "up north south east west", turn=("y", a, (x + 1.25, 11.6, z + 1.25)))
    # the two baskets hooked on the back edge, their handles up
    for k, x in enumerate((4, 10)):
        p.box("manico_%d" % k, (x, 12, 12.6), (x + 2, 12.6, 13.4), STEEL, ALL)
        p.box("asta_%d" % k, (x + 0.6, 12, 13), (x + 1.4, 16, 13.8), STEEL, ALL, turn=("x", -14, (x + 1, 12, 13.4)))
    p.box("manopola_a", (4, 6, 1.4), (5.5, 7.5, 2), STEEL, "north east west up down")
    p.box("manopola_b", (10.5, 6, 1.4), (12, 7.5, 2), STEEL, "north east west up down")
    p.write()


def pot():
    p = Piece("pentolone_panelle", "alluminio_pentola", "impasto_ceci", "legno_pala", "acciaio_friggitrice", ao=False)
    p.box("fornello", (3, 0, 3), (13, 3, 13), STEEL, ALL)
    p.box("pentola", (2, 3, 2), (14, 13, 14), ALU, "north south east west down")
    p.box("dentro_n", (2.4, 4, 2.4), (13.6, 13, 2.4), ALU, "south")
    p.box("dentro_s", (2.4, 4, 13.6), (13.6, 13, 13.6), ALU, "north")
    p.box("dentro_o", (2.4, 4, 2.4), (2.4, 13, 13.6), ALU, "east")
    p.box("dentro_e", (13.6, 4, 2.4), (13.6, 13, 13.6), ALU, "west")
    p.box("impasto", (2.5, 11.8, 2.5), (13.5, 11.8, 13.5), BATTER, "up")
    for k, x in enumerate((0.6, 14)):
        p.box("ansa_%d" % k, (x, 10, 6.5), (x + 1.4, 11.2, 9.5), ALU, ALL)
    p.box("pala", (8.5, 7, 7.4), (9.7, 21, 8.6), WOOD, ALL, turn=("z", -18, (9.1, 11.8, 8)))
    p.box("pala_lama", (8, 7, 7.2), (10.2, 10, 8.8), WOOD, ALL, turn=("z", -18, (9.1, 11.8, 8)))
    p.write()


def table():
    p = Piece("tavola_panelle", "marmo_tavola", "panella_fritta", "legno_pala", ao=False)
    for k, (x, z) in enumerate(((1, 1), (14, 1), (1, 14), (14, 14))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1, 12, z + 1), WOOD, "north south east west")
    p.box("piano", (0, 12, 0), (16, 13.5, 16), MARBLE, ALL)
    # the batter set and cut into squares, still on the marble: three rows of three, one already lifted
    for row in range(3):
        for col in range(3):
            if (row, col) == (2, 2):
                continue
            x, z = 1.6 + col * 4.4, 1.6 + row * 4.4
            p.box("panella_%d_%d" % (row, col), (x, 13.5, z), (x + 3.8, 14.1, z + 3.8), PANELLA, "up north south east west")
    p.box("coltello", (11.4, 13.5, 11.2), (15, 13.8, 11.9), WOOD, "up north south east west", turn=("y", 20, (13, 13.6, 11.5)))
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    fryer()
    pot()
    table()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
