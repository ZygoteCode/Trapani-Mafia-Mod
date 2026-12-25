#!/usr/bin/env python3
"""
The things of the cemetery as a service (phase 19 [UL-32]): the double ladder on wheels with its platform and rail, that the custodian lends to reach
the niches of the upper rows; the green watering can for the flowers, left by the fountain; the votive lamp, a red cup with its little lid. Sober, no
name, nothing written. Textures and first drafts as tools/gen_cumuli.py does; the ladder is two blocks high.

    python tools/gen_cimitero.py                    draws the textures and writes the drafts (.../block/cimitero)
    python tools/blockbench_mcp.py porta cimitero   takes them through the MCP: projects, checks, exports
"""
import math
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "cimitero")
TEXTURES = ("alluminio_scala", "gomma_ruote", "innaffiatoio_verde", "lumino_rosso", "ottone_lumino")
for texture in TEXTURES:
    draft.SIZES[texture] = 16
draft.SIZES["fiori_tomba"] = 32


def textures():
    a = Sheet(16, 16, 4710)
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(hexc("#C3C8CC"), 1.0 + 0.05 * math.sin(x * 1.3) + a.rng.uniform(-0.02, 0.02)))
    a.save("alluminio_scala")
    b = Sheet(16, 16, 4711)
    for y in range(16):
        for x in range(16):
            b.px(x, y, shade(hexc("#2A2A2C"), 1.0 + b.rng.uniform(-0.05, 0.05)))
    b.save("gomma_ruote")
    c = Sheet(16, 16, 4712)
    for y in range(16):
        for x in range(16):
            c.px(x, y, shade(hexc("#3C7A3A"), 1.0 + 0.04 * math.cos(x * 0.7) + c.rng.uniform(-0.03, 0.03)))
    c.save("innaffiatoio_verde")
    d = Sheet(16, 16, 4713)  # the red glass of the votive lamp, lighter where the flame is behind it
    for y in range(16):
        for x in range(16):
            glow = max(0.0, 1.0 - math.hypot(x - 7.5, y - 9) / 7)
            d.px(x, y, shade(hexc("#9E1B1B"), 0.85 + 0.55 * glow))
    d.save("lumino_rosso")
    e = Sheet(16, 16, 4714)
    for y in range(16):
        for x in range(16):
            e.px(x, y, shade(hexc("#B8913A"), 1.0 + e.rng.uniform(-0.05, 0.05)))
    e.save("ottone_lumino")


ALU, RUBBER, CAN, RED, BRASS = (R(t, 0, 0, 16, 16, True) for t in TEXTURES)


def ladder():
    p = Piece("scala_loculi", "alluminio_scala", "gomma_ruote", ao=False)
    for k, (x0, lean) in enumerate(((3, -8), (11.8, 8))):
        for z0 in (2, 13):
            p.box("montante_%d_%d" % (k, z0), (x0, 2, z0), (x0 + 1.2, 28, z0 + 1.2), ALU, ALL, turn=("z", lean, (x0 + 0.6, 2, z0 + 0.6)))
    for s in range(6):
        y = 5 + s * 4
        p.box("gradino_%d" % s, (3.0 + (y - 2) * 0.14, y, 2), (4.6 + (y - 2) * 0.14, y + 0.8, 14.2), ALU, ALL)
    p.box("piattaforma", (5.6, 26, 2), (10.4, 27, 14.2), ALU, ALL)
    p.box("ringhiera", (5.6, 27, 2), (6.4, 31, 14.2), ALU, ALL)
    for k, (x, z) in enumerate(((1.5, 1.5), (1.5, 12.5), (12.5, 1.5), (12.5, 12.5))):
        p.box("ruota_%d" % k, (x, 0, z), (x + 2, 2, z + 2), RUBBER, ALL)
    p.write()


def can():
    p = Piece("innaffiatoio", "innaffiatoio_verde", ao=False)
    p.box("corpo", (5, 0, 5), (11, 7, 11), CAN, ALL)
    p.box("manico", (7.4, 7, 5.5), (8.6, 9.5, 10.5), CAN, ALL)
    p.box("beccuccio", (10.5, 2.5, 7.3), (15, 3.9, 8.7), CAN, ALL, turn=("z", 30, (10.5, 3, 8)))
    p.box("rosa", (14, 5, 6.8), (15.2, 7.4, 9.2), CAN, ALL)
    p.write()


def lamp():
    p = Piece("lumino_votivo", "lumino_rosso", "ottone_lumino", ao=False)
    p.box("vetro", (6.3, 0, 6.3), (9.7, 4.4, 9.7), RED, ALL)
    p.box("coperchio", (6, 4.4, 6), (10, 5.2, 10), BRASS, ALL)
    p.box("pomello", (7.5, 5.2, 7.5), (8.5, 5.8, 8.5), BRASS, ALL)
    p.write()


def flowers():
    """A stone vase with fresh flowers, for the foot of a grave (phase 23 [CC-32]); nothing written on it."""
    rng = random.Random(4715)
    s = Sheet(32, 32, 4715)
    for y in range(32):
        for x in range(32):
            if y < 12:  # the marble of the vase
                s.px(x, y, shade(hexc("#D9D5CC"), 1.0 + 0.05 * math.sin(x * 0.8 + y * 0.5) + rng.uniform(-0.03, 0.03)))
            elif y < 20:
                s.px(x, y, shade(hexc("#4E7A45"), 1.0 + rng.uniform(-0.12, 0.12)))
            else:
                u, v = x % 8 - 3.5, (y - 20) % 8 - 3.5  # a head of petals, each of its colour, with its middle
                far = math.hypot(u, v)
                petal = hexc(("#F4F0E4", "#F3DC7A", "#E4D3EE", "#F6E3E0")[x // 8 % 4])
                s.px(x, y, hexc("#D9A02E") if far < 1.3 else shade(petal, 0.8 + 0.22 * abs(math.sin(math.atan2(v, u) * 4)) - 0.02 * far))
    s.save("fiori_tomba")
    t = "fiori_tomba"
    p = Piece(t, t, ao=False)
    stone, green = R(t, 0, 0, 24, 12), R(t, 0, 12, 24, 20)
    p.box("piede", (5.4, 0, 5.4), (10.6, 1, 10.6), stone, ALL), p.box("vaso", (6, 1, 6), (10, 5.6, 10), stone, ALL), p.box("orlo", (5.6, 5.6, 5.6), (10.4, 6.4, 10.4), stone, ALL)
    for k, (x, z, h, a) in enumerate(((6.4, 6.6, 5.6, -14), (8.9, 6.2, 6.6, 9), (7.4, 8.8, 7.2, -5), (9.3, 8.9, 5.2, 15), (5.9, 8.3, 4.6, -20))):
        p.box("gambo_%d" % k, (x, 6.4, z), (x + 0.7, 6.4 + h, z + 0.7), green, ALL, turn=("z", a, (x + 0.3, 6.4, z)))
        p.box("fiore_%d" % k, (x - 0.9, 5.6 + h, z - 0.9), (x + 1.6, 7.8 + h, z + 1.6), R(t, k % 4 * 8, 20, k % 4 * 8 + 8, 28), ALL, turn=("z", a, (x + 0.3, 6.4, z)))
    p.box("foglie", (5.6, 6.4, 5.6), (10.4, 8.6, 10.4), green, ALL)
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    ladder()
    can()
    lamp()
    flowers()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
