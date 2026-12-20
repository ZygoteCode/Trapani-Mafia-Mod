#!/usr/bin/env python3
"""
The letterbox of the street (phase 19 [UL-11]): the red box on its grey post as the old ones by the post offices, the slot under the little roof, the white
plate of the collection times; no logo. A block and a half high. Textures and first drafts as tools/gen_carburante.py does.

    python tools/gen_posta.py                    draws the textures and writes the draft (.../block/posta)
    python tools/blockbench_mcp.py porta posta   takes it through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "posta")
TEXTURES = ("cassetta_rossa", "cassetta_fronte", "palo_grigio")
for texture in TEXTURES:
    draft.SIZES[texture] = 16


def textures():
    a = Sheet(16, 16, 4940)
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(hexc("#B8221C"), 1.0 + 0.04 * math.sin(x * 0.7 + y * 0.3) + a.rng.uniform(-0.02, 0.02)))
    a.save("cassetta_rossa")
    b = Sheet(16, 16, 4941)  # the front: the slot with its lip, the white plate with lines of times
    for y in range(16):
        for x in range(16):
            b.px(x, y, shade(hexc("#B8221C"), 1.0 + b.rng.uniform(-0.02, 0.02)))
    for x in range(3, 13):
        b.px(x, 3, hexc("#1A1A1A"))
        b.px(x, 2, hexc("#D04A40"))
    for y in range(8, 14):
        for x in range(4, 12):
            b.px(x, y, hexc("#F0EEE6") if not (y in (10, 12) and 5 <= x <= 10) else hexc("#8A8A88"))
    b.save("cassetta_fronte")
    c = Sheet(16, 16, 4942)
    for y in range(16):
        for x in range(16):
            c.px(x, y, shade(hexc("#7C8086"), 1.0 + c.rng.uniform(-0.05, 0.05)))
    c.save("palo_grigio")


BOX, FRONT, POLE = R("cassetta_rossa", 0, 0, 16, 16, True), R("cassetta_fronte", 0, 0, 16, 16, False), R("palo_grigio", 0, 0, 16, 16, True)


def letterbox():
    p = Piece("cassetta_postale", "cassetta_rossa", "cassetta_fronte", "palo_grigio", ao=False)
    p.box("palo", (7, 0, 7), (9, 13, 9), POLE, ALL)
    p.box("cassetta", (3.5, 13, 4.5), (12.5, 24, 11.5), BOX, ALL)
    p.box("fronte", (3.7, 13.5, 4.3), (12.3, 23.5, 4.5), FRONT, "north")
    p.box("tetto", (3, 24, 4), (13, 25.4, 12), BOX, ALL)
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    letterbox()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
