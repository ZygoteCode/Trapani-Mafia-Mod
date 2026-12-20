#!/usr/bin/env python3
"""
The locker of the parcels (phase 19 [UL-10]): two blocks wide and two high, the dark grey body under its little roof, the light grey doors of the cells with
their numbers, in the middle the column with the screen and the keypad of the figures; no brand, no colour of a real firm. Textures and first drafts as
tools/gen_carburante.py does.

    python tools/gen_armadietti.py                 draws the textures and writes the draft (.../block/corrieri)
    python tools/blockbench_mcp.py porta corrieri  takes it through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "corrieri")
TEXTURES = ("armadietto_celle", "armadietto_tastiera", "armadietto_corpo")
for texture in TEXTURES:
    draft.SIZES[texture] = 16
DIGITS = {"0": "111101101101111", "1": "010110010010111", "2": "111001111100111", "3": "111001111001111", "4": "101101111001001",
          "5": "111100111001111", "6": "111100111101111", "7": "111001001001001", "8": "111101111101111", "9": "111101111001111"}


def textures():
    a = Sheet(16, 16, 4930)  # eight small cells, two by four, each with its handle and the blue plate of its number
    for y in range(16):
        for x in range(16):
            edge = x in (0, 7, 8, 15) or y % 4 in (0, 3) and y in (0, 3, 4, 7, 8, 11, 12, 15)
            a.px(x, y, hexc("#5A6068") if edge else shade(hexc("#C9CED3"), 1.0 + a.rng.uniform(-0.02, 0.02)))
    for ox in (0, 8):
        for oy in (0, 4, 8, 12):
            a.px(ox + 5, oy + 1, hexc("#3A3E44"))
            a.px(ox + 2, oy + 1, hexc("#2E6DA4"))
            a.px(ox + 3, oy + 1, hexc("#2E6DA4"))
    a.save("armadietto_celle")
    b = Sheet(16, 16, 4931)  # the screen above, the keypad of twelve keys below
    for y in range(16):
        for x in range(16):
            b.px(x, y, hexc("#30343A"))
    for y in range(1, 6):
        for x in range(2, 14):
            b.px(x, y, hexc("#7FD3E8") if (x + y) % 5 else hexc("#A8E6F2"))
    for r in range(4):
        for c in range(3):
            for dy in (0, 1):
                for dx in (0, 1):
                    b.px(4 + c * 3 + dx, 7 + r * 2 + dy - (r * 0), hexc("#D8DADC") if dy == 0 else hexc("#A8ACB0"))
    b.save("armadietto_tastiera")
    c = Sheet(16, 16, 4932)
    for y in range(16):
        for x in range(16):
            c.px(x, y, shade(hexc("#3E434A"), 1.0 + 0.03 * math.sin(x * 0.9) + c.rng.uniform(-0.03, 0.03)))
    c.save("armadietto_corpo")


CELLS, KEYPAD, BODY = R("armadietto_celle", 0, 0, 16, 16, True), R("armadietto_tastiera", 0, 0, 16, 16, False), R("armadietto_corpo", 0, 0, 16, 16, True)


def locker():
    p = Piece("armadietto_ritiri", "armadietto_celle", "armadietto_tastiera", "armadietto_corpo", ao=False)
    p.box("zoccolo", (0.5, 0, 4), (31.5, 2, 13), BODY, ALL)
    p.box("corpo", (1, 2, 5), (31, 29, 13), BODY, ALL)
    p.box("celle_sinistra", (1.5, 3, 4.6), (12.5, 28.5, 5), CELLS, "north")
    p.box("celle_destra", (19.5, 3, 4.6), (30.5, 28.5, 5), CELLS, "north")
    p.box("colonna", (12.5, 2, 4.2), (19.5, 29, 5), BODY, ALL)
    p.box("tastiera", (13.2, 13, 3.9), (18.8, 22, 4.2), KEYPAD, "north")
    p.box("tetto", (0, 29, 3.4), (32, 30.5, 13.6), BODY, ALL)
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    locker()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
