#!/usr/bin/env python3
"""
What makes the summer last until March (phase 25): the copper pot on its bricks where the tomato sauce boils, the long board with the strattu in the sun under its veil, light on the first day and dark on
the last, the cane rack with the tomatoes cut in two, the box of vegetables of a Saturday.

    python tools/gen_dispensa.py                    draws the textures and writes the drafts (.../block/dispensa)
    python tools/blockbench_mcp.py porta dispensa   takes them through the MCP: project, checks, exports
"""
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import SIDES
from gen_rifatti import shade, smooth

T = "dispensa"
draft.SIZES.update({T: 64})


def texture():
    rng = random.Random(2511)
    s = Sheet(64, 64, 9001)
    smooth(s, 0, 0, 16, 16, "#B8703A", 1.3, 0.72, stains=((0, 2, 16, 1, 1.15), (0, 13, 16, 1, 0.8)))  # beaten copper
    for y in range(16):  # bricks, black with smoke above
        for x in range(16):
            joint = y % 4 == 3 or (x + (y // 4 % 2) * 4) % 8 == 7
            s.px(16 + x, y, shade(hexc("#6E5A4C" if joint else "#A0583C"), (0.72 if y < 4 else 1.0) * (0.92 + rng.random() * 0.16)))
    for y in range(16):  # sauce that boils, with its bubbles
        for x in range(16):
            s.px(32 + x, y, shade(hexc("#C8321F"), 1.22 if (x * 7 + y * 5) % 13 < 2 else 0.9 + rng.random() * 0.14))
            s.px(48 + x, y, shade(hexc("#F6A03A") if (x + y * 2) % 5 < 2 else hexc("#E2582A"), 1.0 + rng.random() * 0.2) if y > 3 + (x * 5) % 6 else (0, 0, 0, 0))
    for y in range(16):  # the board, the strattu of the first day and of the last
        for x in range(32):
            s.px(x, 16 + y, shade(hexc("#C9A268"), 1.06 - (0.16 if y % 8 == 7 else 0.02 * (y % 3))))
            s.px(32 + x, 16 + y, shade(hexc("#C23A22"), 0.92 + rng.random() * 0.14 + (0.1 if (x + y) % 6 == 0 else 0)))
            s.px(32 + x, 32 + y, shade(hexc("#6E1E16"), 0.9 + rng.random() * 0.16 + (0.12 if (x + y) % 6 == 0 else 0)))
            s.px(x, 32 + y, shade(hexc("#F4F2EA"), 1.0) if (x % 3 == 0 or y % 3 == 0) else (0, 0, 0, 0))  # the veil
    for y in range(16):  # tomatoes cut in two, their seeds; canes
        for x in range(32):
            a, b = x % 4, y % 4
            s.px(x, 48 + y, hexc("#F0C27A") if (a, b) in ((1, 1), (2, 2)) else shade(hexc("#C93A28"), 1.05 - 0.05 * b) if a < 3 and b < 3 else shade(hexc("#C9A15E"), 0.86 + (x % 2) * 0.1))
    for k, c in enumerate(("#5A2A6E", "#3F7A34", "#D8362B", "#8CC152")):
        smooth(s, 32 + k * 8, 48, 40 + k * 8, 56, c, 1.15, 0.85)
    smooth(s, 32, 56, 48, 64, "#D9B27A", 1.1, 0.85)
    smooth(s, 48, 56, 64, 64, "#5E8E3C", 1.15, 0.85)
    s.save(T)


def r(x0, y0, x1, y1):
    return R(T, x0, y0, x1, y1)


def pot():
    p = Piece("quadara", T, ao=False)
    brick, copper = r(16, 0, 32, 16), r(0, 0, 16, 16)
    for k, (a, b) in enumerate((((0.6, 0, 1), (4, 6, 15)), ((12, 0, 1), (15.4, 6, 15)), ((4, 0, 11.6), (12, 6, 15)))):  # the hearth, open in front
        p.box("mattoni_%d" % k, a, b, brick, SIDES + " up")
    p.box("fuoco_a", (4.4, 0.2, 7), (11.6, 5.6, 7.02), r(48, 0, 64, 16), "north south")
    p.box("fuoco_b", (8, 0.2, 3), (8.02, 5.6, 11.4), r(48, 0, 64, 16), "east west")
    for k, (x, z, a) in enumerate(((5, 4, 30), (8.6, 5, -20))):
        p.box("ceppo_%d" % k, (x, 0, z), (x + 1.4, 1.4, z + 5), r(0, 16, 16, 32), SIDES + " up", turn=("y", a, (x, 0, z + 2)))
    p.box("fondo", (2.6, 6, 2.6), (13.4, 8, 13.4), copper, ALL)
    p.box("pancia", (1.4, 8, 1.4), (14.6, 13, 14.6), copper, SIDES)
    p.box("salsa", (1.8, 12.2, 1.8), (14.2, 12.3, 14.2), r(32, 0, 48, 16), "up")
    for k, (a, b) in enumerate((((1, 13, 1), (15, 13.8, 2)), ((1, 13, 14), (15, 13.8, 15)), ((1, 13, 2), (2, 13.8, 14)), ((14, 13, 2), (15, 13.8, 14)))):
        p.box("orlo_%d" % k, a, b, copper, ALL)
    p.box("mestolo", (9, 11.6, 6), (10, 12.6, 20), r(0, 16, 16, 32), ALL, turn=("x", 40, (9.5, 12, 8)))
    p.write()


def board(name, spread):
    p = Piece(name, T, ao=False)
    wood = r(0, 16, 32, 32)
    for k, x in enumerate((3, 27)):
        p.box("cavalletto_%da" % k, (x, 0, 3), (x + 1.4, 11.6, 4.4), wood, SIDES, turn=("x", 8, (x, 11, 4)))
        p.box("cavalletto_%db" % k, (x, 0, 11.6), (x + 1.4, 11.6, 13), wood, SIDES, turn=("x", -8, (x, 11, 12)))
        p.box("cavalletto_%dc" % k, (x, 11, 2.4), (x + 1.4, 12, 13.6), wood, ALL)
    p.box("scannaturu", (0.6, 12, 1.4), (31.4, 13, 14.6), wood, ALL)
    p.box("strattu", (2, 13, 2.8), (30, 13.7, 13.2), spread, SIDES + " up")
    p.box("velo", (1.2, 15.4, 1.8), (30.8, 15.42, 14.2), r(0, 32, 32, 48), "up down")
    for k, (x, z) in enumerate(((1, 1.6), (30.2, 1.6), (1, 13.6), (30.2, 13.6))):
        p.box("stecca_%d" % k, (x, 13, z), (x + 0.8, 15.6, z + 0.8), wood, SIDES + " up")
    p.write()


def rack():
    p = Piece("graticcio_pomodori", T, ao=False)
    wood = r(0, 16, 32, 32)
    for k, (x, z) in enumerate(((1.4, 2), (29.2, 2), (1.4, 12.6), (29.2, 12.6))):
        p.box("piede_%d" % k, (x, 0, z), (x + 1.4, 9, z + 1.4), wood, SIDES)
    for k, (a, b) in enumerate((((0.6, 9, 1.4), (31.4, 10.4, 2.6)), ((0.6, 9, 13.4), (31.4, 10.4, 14.6)), ((0.6, 9, 2.6), (1.8, 10.4, 13.4)), ((30.2, 9, 2.6), (31.4, 10.4, 13.4)))):
        p.box("telaio_%d" % k, a, b, wood, ALL)
    p.box("canne", (1.8, 9.4, 2.6), (30.2, 9.9, 13.4), r(0, 48, 32, 64), "up down")
    for k in range(8):
        p.box("mezzo_%d" % k, (3.4 + k * 3.3, 9.9, 4 + (k * 5) % 7), (5.2 + k * 3.3, 10.6, 5.8 + (k * 5) % 7), r(48, 48, 56, 56), SIDES + " up")
    p.write()


def box():
    p = Piece("cassetta_ortaggi", T, ao=False)
    wood = r(32, 56, 48, 64)
    p.box("fondo", (1, 0, 3), (15, 0.8, 13), wood, SIDES + " up")
    for k, y in enumerate((0.8, 3.6)):
        p.box("asse_n%d" % k, (1, y, 3), (15, y + 2.2, 3.7), wood, ALL)
        p.box("asse_s%d" % k, (1, y, 12.3), (15, y + 2.2, 13), wood, ALL)
        p.box("asse_e%d" % k, (14.3, y, 3.7), (15, y + 2.2, 12.3), wood, "east west up")
        p.box("asse_w%d" % k, (1, y, 3.7), (1.7, y + 2.2, 12.3), wood, "east west up")
    for k, (x, z, w, h, d, c) in enumerate(((2, 4, 3, 5.6, 6, 32), (5.4, 4.2, 4, 5, 3, 48), (5.4, 7.6, 4, 5.4, 4, 56), (9.8, 4.2, 4, 5.8, 3.6, 40), (9.8, 8.2, 4, 5, 3.6, 48))):
        p.box("roba_%d" % k, (x, 0.8, z), (x + w, 0.8 + h, z + d), r(c, 48, c + 8, 56), SIDES + " up", turn=("y", (6, -8, 4, 10, -5)[k], (x + w / 2, 0, z + d / 2)))
    p.box("foglie", (9.6, 5.6, 8.6), (13.6, 7.6, 12), r(48, 56, 64, 64), SIDES + " up", turn=("y", 20, (8, 6, 8)))
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "dispensa")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    texture()
    pot()
    board("scannaturu_fresco", r(32, 16, 64, 32))
    board("scannaturu_scuro", r(32, 32, 64, 48))
    rack()
    box()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
