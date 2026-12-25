#!/usr/bin/env python3
"""
A birthday party in the street (leftover of the second phase [NC-28]): the cake with its candles, the table with the paper cloth, the balloons tied to a weight, the presents, the string of little flags.

    python tools/gen_compleanno.py                        draws the textures and writes the drafts (.../block/compleanno)
    python tools/blockbench_mcp.py porta compleanno       takes them through the MCP: project, checks, exports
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
from gen_paese import BOLD, SIDES, board, middle
from gen_rifatti import disc, shade, smooth, tondo

P, CARTA = "compleanno", "compleanno_carta"
draft.SIZES.update({P: 128, CARTA: 64})


def q(col, row):
    return R(P, 16 * col, 16 * row, 16 * col + 16, 16 * row + 16)


COLOURS = ("#D8342C", "#F2B92E", "#2F86C8", "#3FA45A", "#E077A8", "#8A5AB8")
BALLOON = [q(k, 0) for k in range(6)]
LID = [(P, 16 * k, 16) for k in range(6)]
CREAM, CHOCOLATE, SPONGE, WAX, FLAME, STRING = (q(k, 2) for k in range(6))
CLOTH, WOOD, CUP, STRIPES, DOTS, RIBBON = (q(k, 3) for k in range(6))
CHIPS, COLA, ORANGE, PLATE, WEIGHT, LEG = (q(k, 4) for k in range(6))


def textures():
    rng = random.Random(3010)
    s = Sheet(128, 128, 9950)
    for k, c in enumerate(COLOURS):
        smooth(s, 16 * k, 0, 16 * k + 16, 16, c, 1.2, 0.78, spread=0.006)
        for y in range(3, 8):  # the light on the rubber
            for x in range(3, 6):
                if (x, y) not in ((3, 3), (5, 7), (3, 7)):
                    s.px(16 * k + x, y, shade(hexc(c), 1.55))
        disc(s, 16 * k, 16, c, 1.24, 0.9)
    smooth(s, 0, 32, 16, 48, "#FBF1E4", 1.03, 0.93, spread=0.01)
    smooth(s, 16, 32, 32, 48, "#5A3320", 1.12, 0.84, spread=0.02)
    smooth(s, 48, 32, 64, 48, "#F6F3EA", 1.02, 0.95)
    smooth(s, 80, 32, 96, 48, "#E9E4D6", 1.02, 0.95)
    smooth(s, 32, 48, 48, 64, "#F4F2EC", 1.04, 0.9)
    smooth(s, 32, 64, 48, 80, "#F0902C", 1.1, 0.86)
    smooth(s, 48, 64, 64, 80, "#F6F4EE", 1.03, 0.92)
    smooth(s, 64, 64, 80, 80, "#3A3F46", 1.15, 0.8, spread=0.02)
    smooth(s, 80, 64, 96, 80, "#B8BDC2", 1.12, 0.84)
    for y in range(16):
        for x in range(16):
            s.px(32 + x, 32 + y, shade(hexc("#D9A860"), 0.86 + rng.random() * 0.24) if y % 6 not in (2, 3) else shade(hexc("#F3E3BE"), 0.98))  # sponge and cream
            s.px(48 + x, 32 + y, hexc(COLOURS[(x + y) // 3 % 4]) if (x + y) % 6 < 2 else hexc("#F6F3EA"))  # the twisted wax
            far = math.hypot((x - 7.5) / 5.0, (y - 9.0) / 7.0)
            s.px(64 + x, 32 + y, hexc("#FFF6C8") if far < 0.45 else hexc("#FFD24A") if far < 0.8 else hexc("#F08A2C"))
            v = rng.random()
            s.px(x, 48 + y, hexc(COLOURS[int(v * 97) % 6]) if v < 0.16 else shade(hexc("#FBF8F0"), 0.97 + rng.random() * 0.05))  # confetti printed on paper
            s.px(16 + x, 48 + y, shade(hexc("#C59A62"), 0.9 + 0.12 * ((x // 4) % 2) + rng.random() * 0.06))
            s.px(48 + x, 48 + y, hexc("#D8342C") if x // 3 % 2 else hexc("#F7F1E2"))
            s.px(64 + x, 48 + y, hexc("#F7F1E2") if (x % 5 - 2) ** 2 + (y % 5 - 2) ** 2 <= 2 else hexc("#2F86C8"))
            s.px(80 + x, 48 + y, shade(hexc("#F2B92E"), 1.15 if x in (7, 8) else 0.95))
            s.px(x, 64 + y, shade(hexc("#E8B64A"), 0.74 + rng.random() * 0.42))  # crisps
            s.px(16 + x, 64 + y, shade(hexc("#4A2414"), 0.86 + rng.random() * 0.2) if y > 3 else hexc("#D8342C"))
    for k, c in enumerate(COLOURS):  # the little flags are cut to a point
        for y in range(16):
            for x in range(16):
                inside = abs(x - 7.5) <= 7.6 * (1 - y / 15.5)
                dot = (x - 7.5) ** 2 + (y - 4.5) ** 2 < 5
                s.px(16 * k + x, 80 + y, (shade(hexc("#F7F1E2"), 1.0) if dot else shade(hexc(c), 1.08 - 0.02 * y)) if inside else (0, 0, 0, 0))
    s.save(P)

    def paper(d):
        d.rectangle((0, 0, 255, 255), fill="#F7F1E2")
        d.rectangle((0, 64, 255, 127), fill="#F7F1E2")
        middle(d, (0, 64, 256, 128), "BUON COMPLEANNO", BOLD, 25, "#D8342C")
        d.rectangle((0, 128, 255, 255), fill="#F7F1E2")
        middle(d, (0, 128, 256, 192), "AUGURI!", BOLD, 40, "#2F86C8")
    board(CARTA, paper, 9951, 0.01, "#D9D2BE")


def cake():
    """Two layers of sponge under the cream, chocolate running down the side, seven candles lit."""
    p = Piece("torta_compleanno", P)
    tondo(p, "vassoio", 8, 8, 6.4, 0, 0.5, PLATE, (P, 48, 64))
    tondo(p, "torta_a", 8, 8, 5.2, 0.5, 4.6, SPONGE, (P, 0, 32))
    tondo(p, "crema", 8, 8, 5.4, 4.2, 5.4, CREAM, (P, 0, 32), (P, 0, 32))
    tondo(p, "cioccolato", 8, 8, 4.4, 5.4, 5.8, CHOCOLATE, (P, 16, 32))
    for n in range(8):
        a = math.radians(45 * n + 22)
        x, z = 8 + 5.35 * math.sin(a), 8 + 5.35 * math.cos(a)
        p.box("goccia_%d" % n, (x - 0.5, 3.2 - 0.7 * (n % 3), z - 0.5), (x + 0.5, 5.5, z + 0.5), CHOCOLATE, SIDES + " down")
        x, z = 8 + 4.6 * math.sin(a + 0.39), 8 + 4.6 * math.cos(a + 0.39)
        p.box("ciuffo_%d" % n, (x - 0.7, 5.4, z - 0.7), (x + 0.7, 6.5, z + 0.7), CREAM, SIDES + " up", turn=("y", 45 if n % 2 else 0, (x, 5, z)))
    for n in range(7):
        a = math.radians(60 * n)
        r = 0 if n == 6 else 2.8
        x, z = 8 + r * math.sin(a), 8 + r * math.cos(a)
        p.box("candela_%d" % n, (x - 0.35, 5.8, z - 0.35), (x + 0.35, 9.2, z + 0.35), WAX, SIDES + " up")
        p.box("fiamma_%d" % n, (x - 0.4, 9.4, z - 0.4), (x + 0.4, 10.8, z + 0.4), FLAME, ALL)
    p.write()


def table():
    """A folding table with the paper cloth: plates, cups, crisps, two bottles; two blocks wide."""
    p = Piece("tavolo_festa", P, CARTA)
    for k, (x, z) in enumerate(((1.2, 2), (29.4, 2), (1.2, 12.6), (29.4, 12.6))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.4, 12.2, z + 1.4), LEG, SIDES)
    p.box("piano_1", (0.4, 12.2, 1), (16, 13, 15), CLOTH, "up down north south west")
    p.box("piano_2", (16, 12.2, 1), (31.6, 13, 15), CLOTH, "up down north south east")
    p.box("scritta", (0.4, 8.6, 0.8), (31.6, 12.9, 1), R(CARTA, 0, 16, 64, 32), "north south")
    p.box("orlo_2", (0.4, 9.6, 15), (31.6, 12.9, 15.2), CLOTH, "north south")
    for k, x in enumerate((0.2, 31.6)):
        p.box("lato_%d" % k, (x, 9.6, 1), (x + 0.2, 12.9, 15), CLOTH, "east west")
    for k, (x, z) in enumerate(((28.4, 4), (28.6, 11.8), (22.4, 12.6), (16.6, 12.4))):
        tondo(p, "piatto_%d" % k, x, z, 1.9, 13, 13.3, PLATE, (P, 48, 64))
    for k, (x, z) in enumerate(((2.6, 3.4), (2.4, 12.6), (25.4, 4.4), (25.9, 13.2), (14.4, 3.2), (13.6, 13.4))):
        tondo(p, "bicchiere_%d" % k, x, z, 0.75, 13, 15, CUP, (P, 32, 64) if k % 2 else (P, 16, 64))
    # the stand of the cake: what is put over it is at the height of a block
    tondo(p, "alzata_piede", 8, 8, 2.2, 13, 13.5, PLATE, (P, 48, 64))
    tondo(p, "alzata_gambo", 8, 8, 0.8, 13.5, 15.4, PLATE)
    tondo(p, "alzata_piatto", 8, 8, 5.6, 15.4, 16, PLATE, (P, 48, 64), (P, 48, 64))
    tondo(p, "ciotola", 24.2, 8.4, 2.3, 13, 14.6, BALLOON[2])
    tondo(p, "patatine", 24.2, 8.4, 2.0, 14.0, 15.0, CHIPS, (P, 0, 64))
    for k, (x, z, what) in enumerate(((18.2, 6.4, COLA), (20.6, 4.2, ORANGE))):
        tondo(p, "bottiglia_%d" % k, x, z, 1.05, 13, 17.2, what, (P, 16 if k == 0 else 32, 64))
        tondo(p, "collo_%d" % k, x, z, 0.45, 17.2, 19, what)
        tondo(p, "tappo_%d" % k, x, z, 0.55, 19, 19.7, BALLOON[k], LID[k])
    p.write()


def balloon(p, k, x, y, z, colour, big=1.0):
    """One of them: five rings, the knot below."""
    for n, (r, a, b) in enumerate(((1.0, 0, 0.7), (2.0, 0.7, 1.8), (2.7, 1.8, 4.6), (2.1, 4.6, 5.7), (1.1, 5.7, 6.4))):
        tondo(p, "palla_%d_%d" % (k, n), x, z, r * big, y + a * big, y + b * big, BALLOON[colour], LID[colour], LID[colour] if n < 3 else None)
    p.box("nodo_%d" % k, (x - 0.35, y - 0.6, z - 0.35), (x + 0.35, y, z + 0.35), BALLOON[colour], SIDES + " down")


def balloons():
    """Five balloons on their strings, tied to a weight so that the wind does not take them."""
    p = Piece("palloncini_festa", P)
    tondo(p, "peso", 8, 8, 2, 0, 1.6, WEIGHT, (P, 64, 64))
    p.box("anello", (7.4, 1.6, 7.7), (8.6, 2.6, 8.3), RIBBON, ALL)
    for k, (x, y, z, c) in enumerate(((8, 23.4, 8, 0), (3.0, 19, 8, 1), (13.0, 18.2, 8, 2), (8, 14.8, 12.6, 3), (8, 13.8, 3.2, 4))):
        balloon(p, k, x, y, z, c)
        # the string: from the knot of the balloon to the weight, leaning as much as it has to
        high, dx, dz = y - 0.6 - 2.2, x - 8, z - 8
        a = math.degrees(math.atan2(math.hypot(dx, dz), high))
        axis, turn = ("z", -math.copysign(a, dx)) if abs(dx) >= abs(dz) else ("x", math.copysign(a, dz))
        p.box("filo_%d" % k, (7.92 + 0.02 * k, 2.2, 7.92 + 0.02 * k), (8.08 + 0.02 * k, 2.2 + math.hypot(high, math.hypot(dx, dz)), 8.08 + 0.02 * k), STRING, SIDES, turn=(axis, round(turn, 1), (8, 2.2, 8)))
    p.write()


def presents():
    """Three packets one on the other, each with its ribbon."""
    p = Piece("regali_festa", P)

    def packet(name, x0, y0, z0, x1, y1, z1, paint, turn=0):
        mid = ((x0 + x1) / 2, y0, (z0 + z1) / 2)
        t = ("y", turn, mid) if turn else None
        p.box(name, (x0, y0, z0), (x1, y1, z1), paint, ALL, turn=t)
        p.box(name + "_nastro_a", (mid[0] - 0.6, y0 - 0.02, z0 - 0.08), (mid[0] + 0.6, y1 + 0.08, z1 + 0.08), RIBBON, "north south up", turn=t)
        p.box(name + "_nastro_b", (x0 - 0.08, y0 - 0.02, mid[2] - 0.6), (x1 + 0.08, y1 + 0.1, mid[2] + 0.6), RIBBON, "east west up", turn=t)
        for k, side in enumerate((-1, 1)):
            p.box(name + "_fiocco_%d" % k, (mid[0] - 0.4 + 1.1 * side - 0.7, y1 + 0.1, mid[2] - 0.5), (mid[0] + 0.4 + 1.1 * side + 0.3, y1 + 1.3, mid[2] + 0.5), RIBBON, ALL, turn=("z", -22 * side, (mid[0], y1, mid[2])))
    packet("grande", 1.4, 0, 4.4, 10.4, 6.4, 13, STRIPES)
    packet("medio", 9.8, 0, 1.6, 15, 4.4, 6.6, DOTS, 16)
    packet("piccolo", 3, 6.4, 6, 8.2, 9.6, 11, BALLOON[3], -22)
    p.write()


def bunting():
    """A string of little flags between two canes, two blocks wide."""
    p = Piece("festone_compleanno", P)
    for k, x in enumerate((0.4, 30.4)):
        p.box("base_%d" % k, (x - 0.9 * (k == 1), 0, 6.4), (x + 1.2 + 0.9 * (k == 0), 0.9, 9.6), WEIGHT, ALL)
        p.box("canna_%d" % k, (x, 0.9, 7.4), (x + 1.2, 29, 8.6), WOOD, SIDES + " up")
    for k in range(9):  # it hangs a little in the middle
        x = 1.6 + 3.2 * k
        drop = 2.6 * (1 - ((k - 4) / 4.5) ** 2)
        p.box("filo_%d" % k, (x, 27.6 - drop, 7.9), (x + 3.2, 27.9 - drop, 8.1), STRING, "north south up down")
        c = k % 6
        p.box("bandierina_%d" % k, (x + 0.2, 22.4 - drop, 7.98), (x + 3.0, 27.6 - drop, 8.02), q(c, 5), "north south")
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", P)
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (cake, table, balloons, presents, bunting):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
