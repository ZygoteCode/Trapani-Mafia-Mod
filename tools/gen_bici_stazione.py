#!/usr/bin/env python3
"""
The totem of a station of the bike sharing «Bici di Mare» (phase 19 [UL-25]): a slim column in the teal of the service on a grey base, the screen with the
map of the seafront path and a white bike on it, the reader of the phone, the white band of the firm (invented) down its front. Two blocks
high. Textures and first drafts as tools/gen_carburante.py does.

    python tools/gen_bici_stazione.py              draws the textures and writes the draft (.../block/bici)
    python tools/blockbench_mcp.py porta bici      takes it through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "bici")
TEXTURES = ("totem_bici", "schermo_bici", "base_grigia")
for texture in TEXTURES:
    draft.SIZES[texture] = 16
TEAL, WHITE = "#1E8C8C", "#F2F2EE"
FONT = {"B": "110101110101110", "I": "111010010010111", "C": "111100100100111", "D": "110101101101110", "M": "101111111101101", "A": "010101111101101",
        "R": "110101110101101", "E": "111100110100111", " ": "000000000000000"}


def textures():
    a = Sheet(16, 16, 4920)  # the teal column with the white band of the service down it
    for y in range(16):
        for x in range(16):
            a.px(x, y, hexc(WHITE) if x in (7, 8) else shade(hexc(TEAL), 1.0 + 0.03 * math.sin(y * 0.7) + a.rng.uniform(-0.02, 0.02)))
    a.save("totem_bici")
    b = Sheet(16, 16, 4921)  # the screen: the sea, the coast, the path and the stations, a bike
    for y in range(16):
        for x in range(16):
            b.px(x, y, hexc("#2A3A44") if x in (0, 15) or y in (0, 15) else hexc("#3C7FB0") if y < 7 - x // 4 else hexc("#E8E2C8"))
    for x in range(1, 15):
        y = 7 - x // 4
        b.px(x, y, hexc(TEAL))
        b.px(x, y + 1, hexc(TEAL))
    for x in (3, 7, 11):
        b.px(x, 7 - x // 4, hexc("#F2C230"))
    bike = ["0110000110", "1001011001", "1001111001", "0110000110"]
    for j, row in enumerate(bike):
        for i, bit in enumerate(row):
            if bit == "1":
                b.px(3 + i, 10 + j, hexc("#1A1A1A"))
    b.save("schermo_bici")
    c = Sheet(16, 16, 4922)
    for y in range(16):
        for x in range(16):
            c.px(x, y, shade(hexc("#8E9296"), 1.0 + c.rng.uniform(-0.05, 0.05)))
    c.save("base_grigia")


TOTEM, SCREEN, BASE = R("totem_bici", 0, 0, 16, 16, True), R("schermo_bici", 0, 0, 16, 16, False), R("base_grigia", 0, 0, 16, 16, True)


def totem():
    p = Piece("stazione_bici", "totem_bici", "schermo_bici", "base_grigia", ao=False)
    p.box("base", (3, 0, 4), (13, 2, 12), BASE, ALL)
    p.box("colonna", (5, 2, 6), (11, 28, 10), TOTEM, ALL)
    p.box("schermo", (5.5, 16, 5.6), (10.5, 23, 6), SCREEN, "north")
    p.box("lettore", (7, 12, 5.4), (9, 14, 6), BASE, ALL)
    p.box("cappello", (4.6, 28, 5.6), (11.4, 29.4, 10.4), TOTEM, ALL)
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    totem()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
