#!/usr/bin/env python3
"""
What the fire brigade puts down on the street (phase 26 [VF-1, VF-8, VF-9]): the ladder of two lengths, the red and white tape, the hose rolled out, the hydrant, the extinguisher, the cage for the cat, the
branch the wind has brought down; and the board before the station.

    python tools/gen_pompieri.py                    draws the textures and writes the drafts (.../block/pompieri)
    python tools/blockbench_mcp.py porta pompieri   takes them through the MCP: project, checks, exports
"""
import math
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, SIDES, board, middle
from gen_rifatti import shade, smooth, tondo

T = "pompieri"
draft.SIZES.update({T: 64, "bacheca_pompieri": 64})


def textures():
    rng = random.Random(2610)
    s = Sheet(64, 64, 9100)
    smooth(s, 0, 0, 16, 16, "#C22A22", 1.08, 0.82)
    smooth(s, 16, 0, 32, 16, "#C4C9CE", 1.08, 0.82)
    smooth(s, 32, 0, 48, 16, "#33363C", 1.12, 0.84)
    smooth(s, 48, 0, 64, 16, "#C9A53E", 1.12, 0.8)
    for y in range(8):  # the tape, and the cloth of the hose
        for x in range(32):
            s.px(x, 16 + y, hexc("#C8322A") if (x + y) // 4 % 2 else hexc("#F2F1EC"))
            s.px(32 + x, 16 + y, shade(hexc("#D8D2BE"), 0.8 if y in (0, 7) else 0.94 if x % 3 == 0 else 1.0) if y != 4 else hexc("#B33A30"))
    for y in range(16):  # bark, leaves, the wire of the cage
        for x in range(16):
            s.px(x, 24 + y, shade(hexc("#6A5440"), 0.8 + 0.3 * ((x * 5 + y // 3) % 4 == 0) + rng.random() * 0.16))
            on = rng.random() < 0.66
            s.px(16 + x, 24 + y, shade(hexc(("#5E7A3C", "#7C9A4E", "#4A6432")[int(rng.random() * 3)]), 0.9 + rng.random() * 0.2) if on else (0, 0, 0, 0))
            s.px(32 + x, 24 + y, hexc("#AEB4BA") if x % 3 == 0 or y % 4 == 0 else (0, 0, 0, 0))
    s.save(T)

    def sheet(d):
        d.rectangle((0, 0, 255, 159), fill="#B8261E")
        d.rectangle((8, 8, 247, 151), outline="#F4EFE2", width=4)
        middle(d, (0, 12, 256, 58), "VIGILI DEL FUOCO", BOLD, 26, "#F4EFE2")
        for k, (x, y, w, h, c) in enumerate(((20, 64, 70, 76, "#F6F2E4"), (98, 64, 62, 40, "#F2DB6A"), (98, 110, 62, 30, "#F6F2E4"), (168, 64, 68, 76, "#DCE6EA"))):
            d.rectangle((x, y, x + w, y + h), fill=c)
            for n in range(int(h // 12) - 1):
                d.line((x + 6, y + 12 + n * 10, x + w - 8 - (n * 13 + k * 7) % 22, y + 12 + n * 10), fill="#5A5F66", width=2)
        middle(d, (98, 66, 160, 84), "TURNI", BOLD, 14, "#33363C")
    board("bacheca_pompieri", sheet, 9101, 0.02, "#7A1A16")


RED, ALU, DARK, BRASS = R(T, 0, 0, 16, 16), R(T, 16, 0, 32, 16), R(T, 32, 0, 48, 16), R(T, 48, 0, 64, 16)


def ladder():
    p = Piece("scala_italiana", T, ao=False)
    for part, (x0, x1, low, high, z) in enumerate(((3, 12, 0, 26, 9.4), (4, 11, 20, 47, 10.4))):  # two lengths, the upper one narrower and behind
        for k, x in enumerate((x0, x1)):
            for n in range(low, high, 13):
                p.box("montante_%d%d%d" % (part, k, n), (x, n, z + n * 0.12), (x + 1, min(high, n + 13), z + 1 + n * 0.12), ALU, SIDES + " up")
        for n, y in enumerate(range(low + 2, high, 4)):
            p.box("piolo_%d%d" % (part, n), (x0 + 1, y, z + 0.3 + y * 0.12), (x1, y + 0.7, z + 1 + y * 0.12), ALU, ALL)
    for k, x in enumerate((2.6, 11.6)):
        p.box("piede_%d" % k, (x, 0, 8.8), (x + 1.8, 0.8, 11), DARK, ALL)
    p.write()


def tape():
    p = Piece("nastro_vvf", T, ao=False)
    for k, x in enumerate((1, 30)):
        p.box("base_%d" % k, (x - 0.8, 0, 6), (x + 1.8, 1, 10), DARK, SIDES + " up")
        p.box("paletto_%d" % k, (x, 1, 7.5), (x + 1, 15, 8.5), RED, SIDES + " up")
    p.box("nastro", (2, 10.4, 8), (30, 12.8, 8.02), R(T, 0, 16, 32, 24), "north south")
    p.write()


def hose():
    p = Piece("manichetta_stesa", T, ao=False)
    cloth = R(T, 32, 16, 64, 24)
    run = [(1, 3), (9, 4), (17, 8), (25, 8.5), (31, 13), (28, 20), (19, 22), (10, 21), (4, 25), (9, 30), (18, 29.5)]
    for k, ((ax, az), (bx, bz)) in enumerate(zip(run, run[1:])):
        long_, turn = math.dist((ax, az), (bx, bz)), math.degrees(math.atan2(-(bz - az), bx - ax))
        p.box("tratto_%d" % k, (ax, 0.05 + (k % 2) * 0.05, az - 1.1), (ax + long_ + 0.6, 0.9 + (k % 2) * 0.05, az + 1.1), cloth, ALL, turn=("y", turn, (ax, 0, az)))
    p.box("raccordo", (17.4, 0.1, 28.2), (20, 2.4, 30.8), BRASS, SIDES + " up")
    p.box("lancia", (19.6, 0.5, 28.8), (25, 1.9, 30.2), DARK, ALL)
    p.box("punta", (25, 0.3, 28.6), (26.6, 2.1, 30.4), RED, ALL)
    p.write()


def hydrant():
    p = Piece("idrante_colonna", T)
    tondo(p, "piede", 8, 8, 4.4, 0, 1.4, DARK, (T, 32, 0))
    tondo(p, "colonna", 8, 8, 2.7, 1.4, 11, RED, (T, 0, 0))
    tondo(p, "collare", 8, 8, 3.4, 6.6, 8.6, RED, (T, 0, 0))
    tondo(p, "testa", 8, 8, 3.2, 11, 13, RED, (T, 0, 0))
    tondo(p, "cappello", 8, 8, 2.0, 13, 14.4, RED, (T, 0, 0))
    for k, (a, b) in enumerate((((3.2, 6.7, 7), (5.2, 8.5, 9)), ((10.8, 6.7, 7), (12.8, 8.5, 9)), ((6.9, 6.5, 3), (9.1, 8.7, 5)))):
        p.box("bocca_%d" % k, a, b, BRASS, ALL)
    p.box("quadro", (7.2, 14.4, 7.2), (8.8, 15.4, 8.8), BRASS, SIDES + " up")
    p.write()


def small():
    p = Piece("estintore", T)
    tondo(p, "bombola", 8, 8, 2.4, 0.4, 9, RED, (T, 0, 0))
    tondo(p, "spalla", 8, 8, 1.6, 9, 10, RED, (T, 0, 0))
    p.box("etichetta", (6.4, 4, 5.52), (9.6, 7, 5.56), R(T, 0, 16, 8, 24), "north")
    p.box("valvola", (7, 10, 7), (9, 11.4, 9), BRASS, SIDES + " up")
    p.box("leva", (6.6, 11.4, 5.4), (9.4, 12.2, 9), DARK, ALL, turn=("x", 12, (8, 11, 9)))
    p.box("tubo", (9.6, 3.4, 7.4), (10.4, 10.6, 8.2), DARK, ALL)
    p.box("cono", (9.3, 1.8, 7.1), (10.7, 3.6, 8.5), DARK, ALL)
    p.write()

    p = Piece("gabbietta_gatto", T, ao=False)
    wire = R(T, 32, 24, 48, 40)
    p.box("fondo", (3, 0, 1.4), (13, 1.2, 14.6), DARK, ALL)
    for side, a, b in (("north", (3.2, 1.2, 1.6), (12.8, 9, 1.62)), ("south", (3.2, 1.2, 14.4), (12.8, 9, 14.42)), ("west", (3.2, 1.2, 1.6), (3.22, 9, 14.4)), ("east", (12.78, 1.2, 1.6), (12.8, 9, 14.4))):
        p.box("rete_" + side, a, b, wire, "north south" if side in ("north", "south") else "east west")
    p.box("tetto", (3, 9, 1.4), (13, 9.6, 14.6), RED, ALL)
    p.box("maniglia", (5.4, 10.6, 7.4), (10.6, 11.4, 8.6), DARK, ALL)
    for k, x in enumerate((5.4, 9.8)):
        p.box("attacco_%d" % k, (x, 9.6, 7.6), (x + 0.8, 10.8, 8.4), DARK, SIDES)
    p.box("coperta", (3.6, 1.2, 2), (12.4, 2.2, 14), R(T, 32, 16, 64, 24), "up")
    p.write()


def branch():
    p = Piece("ramo_caduto", T, ao=False)
    bark, leaves = R(T, 0, 24, 16, 40), R(T, 16, 24, 32, 40)
    p.box("tronco", (1, 0.4, 13), (30, 4.4, 17), bark, ALL, turn=("y", 9, (16, 2, 15)))
    p.box("ramo_a", (12, 2, 6), (15, 4.6, 15), bark, ALL, turn=("y", 24, (13, 3, 14)))
    p.box("ramo_b", (20, 2, 15), (22.6, 4.4, 27), bark, ALL, turn=("y", 26, (21, 3, 16)))
    for k, (x, z, w, h, a) in enumerate(((10, 6, 12, 10, 20), (15, 3, 11, 9, -35), (23, 25, 13, 11, 40), (28, 21, 12, 10, -20), (28, 13, 13, 11, 70), (24, 9, 11, 8, 5))):
        for m, turn in enumerate((a, a + 60, a + 120)):
            p.box("fronda_%d%d" % (k, m), (x - w / 2, 0, z), (x + w / 2, h, z + 0.02), leaves, "north south", turn=("y", turn, (x, 0, z)))
    p.write()


def perch():
    """The branch the cat has gone up to: it comes out of the trunk behind it."""
    p = Piece("ramo_gatto", T, ao=False)
    bark, leaves = R(T, 0, 24, 16, 40), R(T, 16, 24, 32, 40)
    p.box("ramo", (6.4, 1.6, 1.5), (9.6, 4.6, 16), bark, ALL, turn=("x", 8, (8, 3, 16)))
    p.box("rametto", (9, 2.4, 6), (14.6, 4, 7.6), bark, ALL, turn=("y", 24, (9, 3, 7)))
    for k, (x, z, a) in enumerate(((14, 5, 20), (8, 1.6, -30))):
        for m, turn in enumerate((a, a + 60, a + 120)):
            p.box("fronda_%d%d" % (k, m), (x - 3.6, 0.4, z), (x + 3.6, 6.4, z + 0.02), leaves, "north south", turn=("y", turn, (x, 0, z)))
    p.write()


def notice():
    c = "bacheca_pompieri"
    p = Piece(c, c, T)
    for k, x in enumerate((1.6, 28.8)):
        p.box("palo_%d" % k, (x, 0, 7.4), (x + 1.6, 27, 9), DARK, SIDES + " up")
    p.box("tavola", (2.4, 8.4, 6.8), (29.6, 25.4, 7.6), RED, ALL, {"north": R(c, 0, 0, 64, 40)})
    p.box("tettuccio", (0.6, 27, 4.6), (31.4, 28, 10.6), RED, ALL, turn=("x", -8, (16, 27, 8)))
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", T)
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (ladder, tape, hose, hydrant, small, branch, perch, notice):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
