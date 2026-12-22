#!/usr/bin/env python3
"""
The food feast of a town (phase 20 [PV-27]): the great pot on its burner, the trestle table with the paper cloth and the plates, the bench. No brand, no name.

    python tools/gen_sagra.py                    draws the textures and writes the drafts (.../block/sagra)
    python tools/blockbench_mcp.py porta sagra   takes them through the MCP: project, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_rifatti import SIDES, disc, shade, smooth, tondo

T = "sagra"
draft.SIZES.update({T: 64})
STEEL, IRON, FLAME, WOOD, CLOTH, HEM, DISH, RED = R(T, 0, 0, 16, 16), R(T, 16, 0, 32, 16, True), R(T, 32, 0, 48, 8), R(T, 48, 0, 64, 16, True), R(T, 0, 16, 32, 32), R(T, 0, 32, 32, 40), R(T, 32, 16, 40, 24), R(T, 40, 16, 48, 24, True)
STEW = (T, 32, 32)
FOOD = R(T, 48, 16, 56, 24)


def texture():
    s = Sheet(64, 64, 7700)
    smooth(s, 0, 0, 16, 16, "#B9BFC4", 1.12, 0.84, stains=((0, 3, 16, 1, 1.12), (0, 12, 16, 1, 0.86)))
    smooth(s, 16, 0, 32, 16, "#43474D")
    for y in range(8):  # the flame of the gas: blue below, yellow at the tips
        for x in range(16):
            if y > 2 + (x % 4 in (0, 3)) * 2:
                s.px(32 + x, y, hexc("#F6D56A") if y < 4 else hexc("#6FB4F0") if y < 6 else hexc("#3C78D8"))
    for y in range(16):
        for x in range(16):
            s.px(48 + x, y, shade(hexc("#B98A55"), 1.05 - (0.2 if y % 5 == 4 else 0.02 * (y % 5))))
    for y in range(16):  # the paper cloth, checked in red
        for x in range(32):
            a, b = (x // 2) % 2, (y // 2) % 2
            s.px(x, 16 + y, shade(hexc("#F6F2E8" if not a and not b else "#C8463C" if a and b else "#E39A90"), 1.02 - 0.003 * y))
    for y in range(8):
        for x in range(32):
            a, b = (x // 2) % 2, (y // 2) % 2
            s.px(x, 32 + y, shade(hexc("#F6F2E8" if not a and not b else "#C8463C" if a and b else "#E39A90"), 0.96 - 0.02 * y))
    smooth(s, 32, 16, 40, 24, "#F7F5EE", 1.03, 0.96)
    smooth(s, 40, 16, 48, 24, "#C8463C")
    for y in range(8):  # what is on the plates
        for x in range(8):
            s.px(48 + x, 16 + y, shade(hexc(("#E0B45A", "#C8653A", "#E0B45A", "#7E9A44")[(x // 2 + (y // 2) * 3) % 4]), 1.1 - 0.02 * y))
    disc(s, 32, 32, "#C8653A", 1.18, 0.86)
    for x, y in ((37, 37), (42, 35), (40, 42), (35, 43), (45, 40)):  # basil on the stew
        s.px(x, y, hexc("#4F8A3C")), s.px(x + 1, y, hexc("#6CA84E"))
    s.save(T)


def pot():
    p = Piece("pentolone_sagra", T, ao=False)
    for k, (x, z) in enumerate(((2, 2), (12.4, 2), (2, 12.4), (12.4, 12.4))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.6, 6, z + 1.6), IRON, SIDES)
    p.box("telaio", (1.4, 6, 1.4), (14.6, 7, 14.6), IRON, ALL)
    p.box("fiamma_a", (3.4, 7, 7.99), (12.6, 9, 8.01), FLAME, "north south")
    p.box("fiamma_b", (7.99, 7, 3.4), (8.01, 9, 12.6), FLAME, "east west")
    tondo(p, "pentola", 8, 8, 7.2, 9, 19, STEEL, STEW)
    for k, x in enumerate((-0.6, 15)):
        p.box("manico_%d" % k, (x, 15.6, 6), (x + 1.6, 16.6, 10), IRON, ALL)
    p.box("mestolo", (10.6, 17, 7.6), (11.4, 27, 8.4), WOOD, SIDES + " up", turn=("z", -22.5, (11, 18, 8)))
    p.write()


def table():
    p = Piece("tavolata_sagra", T, ao=False)
    for k, x in enumerate((3, 27.6)):
        for n, z in enumerate((2.6, 12)):
            p.box("gamba_%d%d" % (k, n), (x, 0, z), (x + 1.4, 11.4, z + 1.4), WOOD, SIDES)
    for k in range(2):
        out = " west" if k == 0 else " east"
        p.box("tavola_%d" % k, (k * 16 + (0.2 if k == 0 else 0), 11.4, 1), (k * 16 + (15.8 if k else 16), 12.4, 15), WOOD, "north south down" + out)
        p.box("carta_%d" % k, (k * 16, 12.4, 0.8), (k * 16 + 16, 12.7, 15.2), CLOTH, "up" + out, {"west": HEM, "east": HEM})
        for n, z in enumerate((0.6, 15.2)):
            p.box("lembo_%d%d" % (k, n), (k * 16, 9.4, z), (k * 16 + 16, 12.7, z + 0.2), HEM, "north south")
    for k, (x, z, full) in enumerate(((3, 2.4, 1), (12, 2.4, 0), (21, 2.4, 1), (6, 9.4, 1), (16.6, 9.4, 1), (25, 9.4, 0))):
        p.box("piatto_%d" % k, (x, 12.7, z), (x + 4, 13.2, z + 4), DISH, SIDES + " up")
        if full:
            p.box("cibo_%d" % k, (x + 0.8, 13.2, z + 0.8), (x + 3.2, 14.1, z + 3.2), FOOD, SIDES + " up")
        p.box("bicchiere_%d" % k, (x + 4.6, 12.7, z + 0.4), (x + 5.8, 14.5, z + 1.6), RED if k % 2 else DISH, SIDES + " up")
    p.write()


def bench():
    p = Piece("panca_sagra", T, ao=False)
    for k, x in enumerate((3, 26.6)):
        p.box("gamba_%d" % k, (x, 0, 5), (x + 2.4, 7, 11), WOOD, SIDES)
    p.box("asse_0", (0.4, 7, 4), (16, 8.2, 12), WOOD, "north south up down west")
    p.box("asse_1", (16, 7, 4), (31.6, 8.2, 12), WOOD, "north south up down east")
    p.write()


if __name__ == "__main__":
    texture()
    shutil.rmtree(os.path.join(PACK, "models", "block", "sagra"), ignore_errors=True)
    draft.OUT = os.path.join(PACK, "models", "block", "sagra")
    pot()
    table()
    bench()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
