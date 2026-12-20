#!/usr/bin/env python3
"""
The crate of the fish auction (phase 19 [UL-28]): the white polystyrene box of the boats with its rim, the crushed ice and the fish on it, silver with the
blue of the back and a few red ones, as they come off the boat at dawn. Textures and first drafts as tools/gen_carburante.py does.

    python tools/gen_pesce.py                    draws the textures and writes the draft (.../block/pesce)
    python tools/blockbench_mcp.py porta pesce   takes it through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "pesce")
TEXTURES = ("polistirolo", "pesce_ghiaccio")
for texture in TEXTURES:
    draft.SIZES[texture] = 16


def textures():
    a = Sheet(16, 16, 4950)  # the polystyrene: white with its beads
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(hexc("#F1F2EE"), 1.0 - 0.05 * ((x * 7 + y * 3) % 5 == 0) + a.rng.uniform(-0.02, 0.02)))
    a.save("polistirolo")
    b = Sheet(16, 16, 4951)  # the ice and the fish, seen from above
    for y in range(16):
        for x in range(16):
            b.px(x, y, shade(hexc("#DCEAF0"), 1.0 + b.rng.uniform(-0.06, 0.06)))
    fishes = [(1, 1, "silver"), (8, 2, "red"), (2, 6, "silver"), (8, 7, "silver"), (1, 11, "red"), (8, 12, "silver")]
    for fx, fy, kind in fishes:
        back = hexc("#3E5F7A") if kind == "silver" else hexc("#B8402E")
        side = hexc("#8EA4B4") if kind == "silver" else hexc("#D0705A")
        belly = hexc("#D8DEE2") if kind == "silver" else hexc("#F0B090")
        for i in range(6):
            for j, c in enumerate((back, side, belly)):
                x, y = fx + i, fy + j
                if 0 <= x < 16 and 0 <= y < 16 and not (j != 1 and i in (0, 5)):
                    b.px(x, y, c)
        for j in (0, 2):
            if fx + 6 < 16 and fy + j < 16:
                b.px(fx + 6, fy + j, back)
        b.px(fx + 1, fy + 1, hexc("#1A1A1A"))
    b.save("pesce_ghiaccio")


BOX, FISH = R("polistirolo", 0, 0, 16, 16, True), R("pesce_ghiaccio", 0, 0, 16, 16, False)


def crate():
    p = Piece("cassetta_pesce", "polistirolo", "pesce_ghiaccio", ao=False)
    p.box("fondo", (1, 0, 2), (15, 1, 14), BOX, ALL)
    p.box("bordo_n", (1, 1, 2), (15, 5, 3), BOX, ALL)
    p.box("bordo_s", (1, 1, 13), (15, 5, 14), BOX, ALL)
    p.box("bordo_o", (1, 1, 3), (2, 5, 13), BOX, ALL)
    p.box("bordo_e", (14, 1, 3), (15, 5, 13), BOX, ALL)
    p.box("pesce", (2, 1, 3), (14, 4.2, 13), FISH, "up")
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    crate()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
