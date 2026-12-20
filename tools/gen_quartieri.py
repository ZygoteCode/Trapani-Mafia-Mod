#!/usr/bin/env python3
"""
The pieces of the quarters (phase 19 [UL-37]): what makes Fontanelle Sud and Cappuccinelli look like themselves, as choices of looks and of town planning,
not as judgements on who lives there.

  veranda_bassa, veranda_alta   the balcony closed with white aluminium and glass, as so many are on the blocks of Fontanelle Sud: the panel below, the
                                glass above, the slim cover; joined along the balcony like a railing ("fronte" always, "est" and "ovest" where it ends)
  pilastro_portico              the square pillars of plastered concrete of the porticoes of Cappuccinelli, under the balconies of the first floor:
                                base, shaft and the head that reaches up to the slab over it (tratto base, fusto, capitello)

Drawn facing north, the wall at z = 16, like tools/gen_architettura.py. Textures and first drafts as tools/gen_industria.py does.

    python tools/gen_quartieri.py                    draws the textures and writes the draft (.../block/quartieri)
    python tools/blockbench_mcp.py porta quartieri   takes it through the MCP: project, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "quartieri")
draft.SIZES["veranda_alluminio"] = 32
draft.SIZES["pilastro_cemento"] = 16


def textures():
    a = Sheet(32, 32, 5370)  # the veranda: glass above (y 0-15), the ribbed panel below (y 16-27), the white aluminium (y 28-31)
    frame = hexc("#E9E9E4")
    for y in range(32):
        for x in range(32):
            if y < 16:
                # the glass: the blue of the sky in it, a pale streak across, darker where the room is behind
                base = hexc("#9DB8C6") if (x + y // 2) % 11 not in (0, 1) else hexc("#C9DCE4")
                c = shade(base, 0.86 + 0.14 * (y / 16))
                if x in (0, 1, 15, 16, 30, 31) or y in (0, 15):
                    c = frame
            elif y < 28:
                c = shade(hexc("#EDEBE3"), 0.9 if (y - 16) % 3 == 2 else 1.0)  # the panel with its ribs
                if x in (0, 1, 30, 31):
                    c = frame
            else:
                c = shade(frame, 0.92 if y == 31 else 1.0)
            a.px(x, y, shade(c, 1.0 + a.rng.uniform(-0.02, 0.02)))
    a.save("veranda_alluminio")
    b = Sheet(16, 16, 5371)  # the plastered concrete of the pillars, a little dirtier near the ground
    for y in range(16):
        for x in range(16):
            b.px(x, y, shade(hexc("#D8D2C4"), 1.0 + b.rng.uniform(-0.05, 0.05) - (0.05 if y > 12 else 0)))
    b.save("pilastro_cemento")


GLASS, PANEL, ALU = R("veranda_alluminio", 0, 0, 32, 16, False), R("veranda_alluminio", 0, 16, 32, 28, False), R("veranda_alluminio", 0, 28, 32, 32, True)
CEMENT = R("pilastro_cemento", 0, 0, 16, 16, True)


def verande():
    def low_front(p):
        p.box("fronte_pannello", (0, 0, 0.8), (16, 7, 1.6), PANEL, "north south up")
        p.box("fronte_vetro", (0, 7, 1.1), (16, 16, 1.1), GLASS, "north south")
        p.box("fronte_traverso", (0, 6.6, 0.6), (16, 7.6, 1.8), ALU, "north south up down")
        p.box("fronte_montante", (0, 7, 0.6), (1.2, 16, 1.8), ALU, "north east west")

    def low_side(p, end, sx):
        x0, x1 = (0, 0.8) if sx else (15.2, 16)
        x = 0.4 if sx else 15.6
        p.box(end + "_pannello", (x0, 0, 1.6), (x1, 7, 16), PANEL, "east west up")
        p.box(end + "_vetro", (x, 7, 1.6), (x, 16, 16), GLASS, "east west")
        p.box(end + "_montante", (x0, 7, 14.8), (x1, 16, 16), ALU, "east west north")

    def high_front(p):
        p.box("fronte_vetro", (0, 0, 1.1), (16, 14.4, 1.1), GLASS, "north south")
        p.box("fronte_montante", (0, 0, 0.6), (1.2, 14.4, 1.8), ALU, "north east west")
        p.box("fronte_copertura", (0, 14.4, 0), (16, 16, 16), ALU, "north up down")

    def high_side(p, end, sx):
        x = 0.4 if sx else 15.6
        x0, x1 = (0, 0.8) if sx else (15.2, 16)
        p.box(end + "_vetro", (x, 0, 1.6), (x, 14.4, 16), GLASS, "east west")
        p.box(end + "_bordo", (x0, 14.4, 0), (x1, 16, 16), ALU, "east west")

    draft.railing("veranda_bassa", ["veranda_alluminio"], low_front, low_side)
    draft.railing("veranda_alta", ["veranda_alluminio"], high_front, high_side)


def pillars():
    sides = "north east west south"
    for part in ("base", "fusto", "capitello"):
        p = Piece("pilastro_portico_" + part, "pilastro_cemento")
        if part == "base":
            p.box("zoccolo", (3.4, 0, 0.4), (12.6, 1.6, 9.6), CEMENT, sides + " up")
            p.box("fusto", (4, 1.6, 1), (12, 16, 9), CEMENT, sides)
        elif part == "fusto":
            p.box("fusto", (4, 0, 1), (12, 16, 9), CEMENT, sides)
        else:
            # up to the slab of the balcony over it, whose underside is at 9.6 pixels of the next block
            p.box("fusto", (4, 0, 1), (12, 22, 9), CEMENT, sides)
            p.box("cappello", (3.2, 22, 0.2), (12.8, 25.6, 9.8), CEMENT, sides + " down")
        p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    verande()
    pillars()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
