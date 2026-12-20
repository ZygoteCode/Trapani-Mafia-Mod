#!/usr/bin/env python3
"""
The bow of a birth on the front door (phase 16 [NC-28]): pink for a girl, light blue for a boy, a knot of satin with its two loops and its two tails,
hung beside the door for the week after the birth. Textures and first drafts as tools/gen_palasport.py does; facing north, its back against the wall at
z = 16, the bow looking to z < 0, at the height of a door.

    python tools/gen_fiocchi.py                      draws the textures and writes the drafts (.../block/fiocchi)
    python tools/blockbench_mcp.py porta fiocchi     takes them through the MCP: projects, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "fiocchi")
COLOURS = {"rosa": "#F2A7C4", "azzurro": "#9CCBF0"}
for c in COLOURS:
    draft.SIZES["fiocco_" + c] = 16


def textures():
    """16x16: the satin, lighter where the light catches the folds, a line of white lace along one edge."""
    for k, (name, colour) in enumerate(COLOURS.items()):
        a = Sheet(16, 16, 4150 + k)
        for y in range(16):
            for x in range(16):
                fold = 1.12 if (x + 2 * y) % 7 in (0, 1) else 0.94 if (x + 2 * y) % 7 == 4 else 1.0
                a.px(x, y, shade(hexc(colour), fold))
        for x in range(16):
            a.px(x, 15, shade(hexc("#FBF8F2"), 1.0 if x % 2 else 0.92))
        a.save("fiocco_" + name)


def bow(name):
    c = "fiocco_" + name
    p = Piece(c, c, ao=False)
    s = R(c, 0, 0, 16, 16, True)
    p.box("nodo", (6.5, 9.5, 13), (9.5, 12.5, 15.5), s, ALL)
    p.box("ansa_ovest", (1.5, 8.5, 14), (6.5, 13.5, 15.5), s, ALL, turn=("z", 18, (6.5, 11, 14.75)))
    p.box("ansa_est", (9.5, 8.5, 14), (14.5, 13.5, 15.5), s, ALL, turn=("z", -18, (9.5, 11, 14.75)))
    p.box("coda_ovest", (5.6, 2, 14.6), (7.4, 9.5, 15.6), s, ALL, turn=("z", -12, (6.5, 9.5, 15.1)))
    p.box("coda_est", (8.6, 2, 14.6), (10.4, 9.5, 15.6), s, ALL, turn=("z", 12, (9.5, 9.5, 15.1)))
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    for c in COLOURS:
        bow(c)
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
