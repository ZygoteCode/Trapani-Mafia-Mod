#!/usr/bin/env python3
"""
What the road assistance leaves on the street (phase 16 [NC-71]): the red triangle of a vehicle broken down, with its reflecting border and the
folding stand, put four blocks behind the vehicle. Textures and first drafts as tools/gen_palasport.py does; facing north, the face of the triangle
looks to z < 0, where the traffic comes from.

    python tools/gen_soccorso.py                       draws the textures and writes the drafts (.../block/soccorso)
    python tools/blockbench_mcp.py porta soccorso      takes them through the MCP: projects, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "soccorso")
draft.SIZES["triangolo_emergenza"] = 32


def textures():
    """32x32: (0,0)-(16,14) the face of the triangle, red, the reflecting border lighter, the white middle; (16,0)-(32,8) the grey of the stand."""
    a = Sheet(32, 32, 4140)
    for y in range(14):
        half = (y + 1) * 8 / 14  # the triangle widens downwards
        for x in range(16):
            d = abs(x + 0.5 - 8)
            if d > half:
                continue
            edge = half - d
            if edge < 1.6 or y >= 12:
                a.px(x, y, shade(hexc("#E23B2E"), 1.12 if (x + y) % 3 else 1.0))  # the reflecting band
            elif edge < 3.2 or y >= 10:
                a.px(x, y, shade(hexc("#B0261E"), 1.0))
            else:
                a.px(x, y, hexc("#F1EEE6"))
    a.flat(16, 0, 32, 8, "#6C7176", 0.04)
    a.save("triangolo_emergenza")


def triangle():
    c = "triangolo_emergenza"
    p = Piece("triangolo_emergenza", c, ao=False)
    face, steel = R(c, 0, 0, 16, 14), R(c, 16, 0, 32, 8, True)
    # the face: a plate standing a little leant back, on two legs and a foot behind
    p.box("faccia", (1, 1.5, 7.4), (15, 13.5, 7.4), face, "north south", turn=("x", -12, (8, 1.5, 7.4)))
    p.box("piede_ovest", (2, 0, 6.6), (4, 0.6, 9.2), steel, ALL)
    p.box("piede_est", (12, 0, 6.6), (14, 0.6, 9.2), steel, ALL)
    p.box("staffa", (7.4, 0, 8.4), (8.6, 0.6, 13.5), steel, ALL)
    p.box("asta", (7.6, 0.4, 12.8), (8.4, 6.6, 13.4), steel, ALL, turn=("x", 28, (8, 0.4, 13.1)))
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    triangle()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
