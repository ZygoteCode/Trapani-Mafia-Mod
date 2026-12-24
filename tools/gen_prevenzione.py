#!/usr/bin/env python3
"""
Prevention and the feast of the fire brigade (phase 26 [VF-10, VF-35, VF-43, VF-44, VF-45]): the extinguisher on its bracket, the green sign of the way out, the basket that smokes, the board of the ban on fires; the laurel wreath for the
fallen, the little house where children learn to put out a fire, the table with the caps, the cake of who says thanks.

    python tools/gen_prevenzione.py                       draws the textures and writes the drafts (.../block/prevenzione)
    python tools/blockbench_mcp.py porta prevenzione      takes them through the MCP: project, checks, exports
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
from gen_paese import BOLD, SIDES, board, font, middle
from gen_rifatti import shade, smooth, tondo

P, SEGNI, DIVIETO, CASETTA, THANKS = "prevenzione", "segni_sicurezza", "cartello_fuochi", "casetta_pompieropoli", "grazie_vvf"
draft.SIZES.update({P: 64, SEGNI: 64, DIVIETO: 64, CASETTA: 64, THANKS: 64})


def q(col, row):
    return R(P, 16 * col, 16 * row, 16 * col + 16, 16 * row + 16)


RED, STEEL, DARK, BRASS = (q(k, 0) for k in range(4))
WOOD, LEAF, RIBBON, MESH = (q(k, 1) for k in range(4))
CLOTH, CREAM, SPONGE, ASH = (q(k, 2) for k in range(4))
YELLOW, WHITE, BLUE, PAPER = (q(k, 3) for k in range(4))


def textures():
    rng = random.Random(2750)
    s = Sheet(64, 64, 9900)
    smooth(s, 0, 0, 16, 16, "#C2201C", 1.1, 0.82)
    smooth(s, 16, 0, 32, 16, "#B9BEC4", 1.12, 0.82, spread=0.015)
    smooth(s, 32, 0, 48, 16, "#2C2F34", 1.12, 0.86, spread=0.02)
    smooth(s, 48, 0, 64, 16, "#C9A53E", 1.14, 0.8)
    smooth(s, 0, 16, 16, 32, "#A9794A", 1.08, 0.86, spread=0.05)
    smooth(s, 0, 32, 16, 48, "#C2201C", 1.04, 0.92, spread=0.03)
    smooth(s, 16, 32, 32, 48, "#F7F1E2", 1.03, 0.94, spread=0.012)
    smooth(s, 0, 48, 16, 64, "#E9BE28", 1.08, 0.86)
    smooth(s, 16, 48, 32, 64, "#F2F1EC", 1.03, 0.9)
    smooth(s, 32, 48, 48, 64, "#2F5C9A", 1.08, 0.88, spread=0.02)
    for y in range(16):
        for x in range(16):
            v = rng.random()
            s.px(16 + x, 16 + y, shade(hexc(("#2F5A33", "#3E7040", "#27492B")[int(v * 3)]), 0.86 + rng.random() * 0.3) if v < 0.93 else hexc("#7A2A2A"))  # laurel, a berry here and there
            s.px(32 + x, 16 + y, hexc(("#1E8A46", "#F4F3EE", "#C8322A")[min(2, x // 5)]) if x < 15 else hexc("#C8322A"))  # the ribbon
            s.px(48 + x, 16 + y, hexc("#6E767C") if (x + y) % 4 == 0 or (x - y) % 4 == 0 else (0, 0, 0, 0))  # wire of the basket
            s.px(32 + x, 32 + y, shade(hexc("#D9A860"), 0.86 + rng.random() * 0.24) if y % 6 not in (2, 3) else shade(hexc("#F3E3BE"), 0.98))  # sponge and cream
            s.px(48 + x, 32 + y, shade(hexc("#3A3633"), 0.7 + rng.random() * 0.7))  # ash
            s.px(48 + x, 48 + y, shade(hexc("#F6F2E4"), 0.7 if y % 3 == 1 and 2 < x < 13 else 1.0))  # writing
    s.save(P)

    def signs(d):
        d.rectangle((0, 0, 127, 95), fill="#1E8A46")  # the way out: a door, somebody who runs, an arrow
        d.rectangle((84, 16, 116, 80), fill="#F4F3EE")
        d.rectangle((90, 22, 110, 80), fill="#1E8A46")
        d.ellipse((52, 16, 64, 28), fill="#F4F3EE")
        d.line([(56, 30), (50, 50), (62, 62), (58, 80)], fill="#F4F3EE", width=7)
        d.line([(50, 50), (36, 62), (24, 60)], fill="#F4F3EE", width=7)
        d.line([(54, 34), (70, 42), (78, 36)], fill="#F4F3EE", width=6)
        d.line([(52, 36), (38, 38), (32, 48)], fill="#F4F3EE", width=6)
        d.rectangle((128, 0, 255, 127), fill="#C2201C")  # the extinguisher
        d.rectangle((172, 38, 204, 108), fill="#F4F3EE")
        d.rectangle((180, 24, 196, 38), fill="#F4F3EE")
        d.line([(196, 28), (216, 40), (220, 66)], fill="#F4F3EE", width=6)
        d.rectangle((0, 128, 127, 191), fill="#F6F2E4")
        middle(d, (0, 128, 128, 192), "REVISIONE", BOLD, 20, "#C2201C")
        d.rectangle((128, 128, 255, 191), fill="#C2201C")
        middle(d, (128, 128, 256, 192), "GRAZIE!", BOLD, 27, "#F4F3EE")
        d.rectangle((0, 192, 255, 255), fill="#C2201C")
        middle(d, (0, 192, 256, 256), "BENVENUTI", BOLD, 38, "#F4F3EE")
    board(SEGNI, signs, 9901, 0.015, "#8A8780")

    def ban(d):
        d.rectangle((0, 0, 255, 191), fill="#F3EEDC")
        d.rectangle((5, 5, 250, 186), outline="#C2201C", width=5)
        middle(d, (0, 8, 256, 48), "DIVIETO", BOLD, 36, "#C2201C")
        middle(d, (0, 46, 256, 72), "DI ACCENDERE FUOCHI", BOLD, 18, "#33302C")
        d.ellipse((78, 76, 178, 176), outline="#C2201C", width=11)
        for x, w, h in ((128, 26, 58), (112, 16, 36), (144, 16, 40)):  # the flame under the bar
            d.polygon([(x - w / 2, 158), (x - w / 3, 158 - h * 0.55), (x, 158 - h), (x + w / 3, 158 - h * 0.5), (x + w / 2, 158)], fill="#E8752A")
        d.line((94, 160, 162, 92), fill="#C2201C", width=11)
        d.rectangle((0, 192, 255, 255), fill="#F3EEDC")
        middle(d, (0, 192, 256, 224), "1 GIUGNO - 15 OTTOBRE", BOLD, 18, "#33302C")
        middle(d, (0, 222, 256, 254), "SE VEDI FUMO: 112", BOLD, 20, "#C2201C")
    board(DIVIETO, ban, 9902, 0.04, "#A9794A")

    def house(d):
        d.rectangle((0, 0, 255, 127), fill="#F6E3A8")  # a front wall, painted: a door, two windows with their flames
        d.rectangle((108, 56, 148, 127), fill="#2F5C9A")
        for x in (22, 178):
            d.rectangle((x, 30, x + 56, 84), fill="#33302C")
            for k in range(4):
                a = x + 6 + 13 * k
                d.polygon([(a, 84), (a + 5, 52 - 6 * (k % 2)), (a + 12, 84)], fill="#E8752A")
                d.polygon([(a + 3, 84), (a + 6, 66), (a + 10, 84)], fill="#F5CF4A")
            d.rectangle((x - 3, 27, x + 59, 87), outline="#FFFFFF", width=4)
        d.rectangle((0, 128, 255, 175), fill="#C2201C")
        middle(d, (0, 128, 256, 176), "POMPIEROPOLI", BOLD, 30, "#F4F3EE")
        d.rectangle((0, 176, 255, 255), fill="#F6E3A8")
    board(CASETTA, house, 9903, 0.015, "#A9794A")

    def thanks(d):
        d.rectangle((0, 0, 159, 111), fill="#F8F5EA")  # a child's drawing: the truck, the ladder, somebody with a big helmet, a cat up a tree, the sun
        d.pieslice((-26, -26, 30, 30), 0, 90, fill="#F5C93A")
        for a in range(5):
            d.line((14, 14, 14 + 34 * math.cos(math.radians(8 + 18 * a)), 14 + 34 * math.sin(math.radians(8 + 18 * a))), fill="#F5C93A", width=3)
        d.line((4, 100, 156, 97), fill="#4E9A4A", width=7)
        d.polygon([(30, 62), (94, 60), (95, 88), (30, 90)], fill="#D8342C")
        d.polygon([(94, 68), (108, 70), (110, 88), (94, 88)], fill="#D8342C")
        d.rectangle((97, 72, 105, 79), fill="#9CC8E8")
        for x in (44, 80, 100):
            d.ellipse((x - 8, 83, x + 8, 99), fill="#2C2F34")
        d.line((34, 58, 88, 36), fill="#6E767C", width=4)
        d.line((38, 64, 92, 42), fill="#6E767C", width=4)
        for k in range(5):
            d.line((44 + 10 * k, 54 - 4 * k, 48 + 10 * k, 60 - 4 * k), fill="#6E767C", width=3)
        d.line((132, 98, 131, 58), fill="#8A5A2E", width=8)
        d.ellipse((112, 26, 154, 66), fill="#4E9A4A")
        d.ellipse((124, 36, 140, 50), fill="#F08A2C")  # the cat
        d.polygon([(125, 40), (127, 30), (131, 38)], fill="#F08A2C")
        d.polygon([(133, 38), (138, 30), (140, 40)], fill="#F08A2C")
        d.line((18, 94, 20, 74), fill="#2F5C9A", width=6)
        d.ellipse((12, 60, 28, 76), fill="#F2C7A0")
        d.pieslice((6, 50, 34, 78), 180, 360, fill="#D8342C")
        for k, (c, colour) in enumerate(zip("GRAZIE", ("#D8342C", "#2F5C9A", "#4E9A4A", "#F08A2C", "#8A3E9A", "#D8342C"))):
            d.text((52 + 14 * k, 16 + 3 * (k % 2)), c, fill=colour, font=font(BOLD, 21), anchor="mm")
        d.rectangle((160, 0, 255, 111), fill="#C9A53E")  # the plaque of a town: brass, a line round it
        d.rectangle((166, 6, 249, 105), outline="#8A6A1E", width=2)
        for k, (text, size) in enumerate((("AI VIGILI", 15), ("DEL FUOCO", 15), ("CON", 11), ("GRATITUDINE", 12))):
            middle(d, (160, 18 + 20 * k, 256, 38 + 20 * k), text, BOLD, size, "#4A3812")
        d.rectangle((0, 112, 255, 255), fill="#A9794A")
    board(THANKS, thanks, 9904, 0.012, "#A9794A")


def bracket():
    """The extinguisher on the wall, its label, the sign over it."""
    p = Piece("estintore_muro", SEGNI, P)
    p.box("cartello", (4.6, 12.4, 15.4), (11.4, 19.2, 15.8), RED, ALL, {"north": R(SEGNI, 32, 0, 64, 32)})
    p.box("staffa", (6.6, 4, 14.6), (9.4, 8.6, 15.8), DARK, ALL)
    tondo(p, "corpo", 8, 12.4, 2.3, 0.6, 9, RED, (P, 0, 0), (P, 0, 0))
    tondo(p, "spalla", 8, 12.4, 1.5, 9, 10, RED, (P, 0, 0))
    p.box("valvola", (7.4, 10, 11.8), (8.6, 11.2, 13), BRASS, ALL)
    p.box("leva", (7.3, 11.2, 9.8), (8.7, 11.8, 13.4), DARK, ALL, turn=("x", 8, (8, 11.2, 13)))
    p.box("manometro", (8.6, 10.2, 11.9), (9.4, 11.2, 12.9), WHITE, ALL)
    p.box("tubo", (5.4, 3.2, 11.4), (6.2, 10.4, 12.2), DARK, SIDES + " down", turn=("z", 4, (5.8, 10, 11.8)))
    p.box("etichetta", (6.8, 3.4, 10.0), (9.2, 6.6, 10.05), R(SEGNI, 0, 32, 32, 48), "north")
    p.write()


def way_out():
    p = Piece("uscita_sicurezza", SEGNI, P)
    p.box("cassa", (1.6, 4.4, 14.4), (14.4, 12.6, 16), WHITE, ALL, {"north": R(SEGNI, 0, 0, 32, 24)})
    p.box("gancio", (7, 12.6, 14.8), (9, 13.4, 16), DARK, ALL)
    p.write()


def bin_():
    """The waste basket by the door of a shop, with a small fire in it."""
    p = Piece("cestino_fuoco", P, ao=False)
    for k, (a, b) in enumerate((((3.4, 0.6, 3.4), (12.6, 11, 3.42)), ((3.4, 0.6, 12.58), (12.6, 11, 12.6)))):
        p.box("rete_%d" % k, a, b, MESH, "north south")
    for k, (a, b) in enumerate((((3.4, 0.6, 3.4), (3.42, 11, 12.6)), ((12.58, 0.6, 3.4), (12.6, 11, 12.6)))):
        p.box("rete_l%d" % k, a, b, MESH, "east west")
    p.box("fondo", (3.2, 0, 3.2), (12.8, 0.8, 12.8), DARK, ALL)
    p.box("bordo_a", (3, 10.8, 3), (13, 11.8, 4), DARK, ALL)
    p.box("bordo_b", (3, 10.8, 12), (13, 11.8, 13), DARK, ALL)
    p.box("bordo_c", (3, 10.8, 4), (4, 11.8, 12), DARK, ALL)
    p.box("bordo_d", (12, 10.8, 4), (13, 11.8, 12), DARK, ALL)
    p.box("cenere", (3.8, 0.9, 3.8), (12.2, 6.4, 12.2), ASH, ALL)
    for k, (x, z, w, turn) in enumerate(((4.4, 5, 5, 20), (7, 8, 4.6, -34), (6, 4.6, 5.4, 64))):
        p.box("carta_%d" % k, (x, 6.2 + 0.5 * k, z), (x + w, 6.7 + 0.5 * k, z + 3.6), PAPER, ALL, turn=("y", turn, (x + w / 2, 6, z + 2)))
    p.write()


def ban_board():
    p = Piece("cartello_fuochi", DIVIETO, P)
    p.box("palo_a", (1.6, 0, 8), (3, 26, 9.4), WOOD, SIDES + " up")
    p.box("palo_b", (13, 0, 8), (14.4, 26, 9.4), WOOD, SIDES + " up")
    p.box("tavola", (0.4, 9.6, 7.2), (15.6, 24.8, 8), WOOD, ALL, {"north": R(DIVIETO, 0, 0, 64, 64)})
    p.box("tettuccio", (-0.4, 26, 5.8), (16.4, 26.8, 10.6), WOOD, ALL, turn=("x", -7, (8, 26, 8)))
    p.write()


def wreath():
    """The laurel wreath on its stand, with the ribbon of three colours."""
    p = Piece("corona_vvf", P, ao=False)
    for k, (x, turn) in enumerate(((3.4, 6), (11.4, -6))):
        p.box("gamba_%d" % k, (x, 0, 9.4), (x + 1.2, 24, 10.6), WOOD, SIDES, turn=("z", turn, (x + 0.6, 12, 10)))
    p.box("gamba_dietro", (7.4, 0, 11), (8.6, 23, 12.2), WOOD, SIDES, turn=("x", 12, (8, 22, 11)))
    r, cy = 6.2, 14
    half = r * math.tan(math.radians(22.5)) + 0.8
    for n in range(8):
        a = math.radians(45 * n)
        x, y = 8 + r * math.sin(a), cy + r * math.cos(a)
        w, h = (half, 1.7) if n % 4 == 0 else (1.7, half) if n % 4 == 2 else (half, 1.7)
        turn = 0 if n % 2 == 0 else (-45 if n in (1, 5) else 45)
        p.box("alloro_%d" % n, (x - w, y - h, 7.2 - 0.1 * (n % 2)), (x + w, y + h, 9.6 + 0.1 * (n % 2)), LEAF, ALL, turn=("z", turn, (x, y, 8.4)) if turn else None)
        for m, off in enumerate((-0.9, 0.9)):  # the leaves that stick out
            p.box("foglia_%d%d" % (n, m), (x + off - 0.6, y - 1.6 + m, 6.2), (x + off + 0.6, y + 1.8 + m, 7.4), LEAF, ALL, turn=("z", 22.5 * (1 if m else -1), (x + off, y, 7)))
    p.box("nastro", (0.6, 9.4, 6.0), (15.4, 11.8, 6.3), RIBBON, ALL, turn=("z", -10, (8, 10.6, 6)))
    for k, x in enumerate((4.4, 9.4)):
        p.box("coda_%d" % k, (x, 2.6, 5.9), (x + 2, 9.6, 6.2), RIBBON, ALL, turn=("z", 8 if k else -8, (x + 1, 9.6, 6)))
    p.write()


def little_house():
    """The painted front of a house for the children: two windows with flames to hit with the water."""
    p = Piece("casetta_pompieropoli", CASETTA, P)
    p.box("facciata", (0.6, 0, 9), (31.4, 15.6, 10.2), WOOD, ALL, {"north": R(CASETTA, 0, 0, 64, 32)})
    p.box("insegna", (2, 15.6, 8.4), (30, 21, 10), RED, ALL, {"north": R(CASETTA, 0, 32, 64, 44)})
    for k, turn in enumerate((26, -26)):
        a, b = ((0, 21, 8.2), (16.4, 22.2, 12)) if k == 0 else ((15.6, 21, 8.2), (32, 22.2, 12))
        p.box("falda_%d" % k, a, b, RED, ALL, turn=("z", turn / 2, (16, 25, 10)))
    for k, x in enumerate((3, 27.4)):
        p.box("puntello_%d" % k, (x, 0, 10.2), (x + 1.6, 11, 11.8), WOOD, SIDES, turn=("x", -18, (x, 11, 10.4)))
    p.write()


def caps():
    """A table with the red caps for the children, leaflets, balloons tied to a corner."""
    p = Piece("tavolo_cappellini", P, SEGNI)
    p.box("piano", (0.6, 11.4, 2), (31.4, 12.4, 14), WOOD, ALL)
    p.box("tovaglia", (0.4, 4.6, 1.8), (31.6, 12.6, 2.2), CLOTH, ALL, {"north": R(SEGNI, 0, 48, 64, 64)})
    p.box("tovaglia_piano", (0.4, 12.4, 1.8), (31.6, 12.6, 14.2), CLOTH, "up east west south")
    for k, (x, z) in enumerate(((2, 3), (28.4, 3), (2, 12), (28.4, 12))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.4, 11.4, z + 1.4), STEEL, SIDES)
    for k, (x, z) in enumerate(((4.4, 6), (9.4, 9.6), (14.4, 6.2))):
        tondo(p, "cappellino_%d" % k, x, z, 2.1, 12.6, 14.6, RED, (P, 0, 0))
        p.box("visiera_%d" % k, (x - 1.7, 12.62, z - 3.7), (x + 1.7, 13.0, z - 1.6), RED, ALL)
    for n in range(4):
        p.box("opuscoli_%d" % n, (19.4 + 0.2 * n, 12.6 + 0.4 * n, 5), (23.6 + 0.2 * n, 13 + 0.4 * n, 10.6), PAPER if n == 3 else WHITE, ALL, turn=("y", 4 * n - 6, (21.5, 12.6, 8)))
    for k, (x, y, z, c) in enumerate(((27.4, 24, 8, RED), (30, 27, 10, YELLOW), (26, 28.4, 11, BLUE))):
        tondo(p, "palloncino_%d" % k, x, z, 2.2, y, y + 4.6, c, (P, 0, 0) if c is RED else (P, 0, 48) if c is YELLOW else (P, 32, 48), (P, 0, 0) if c is RED else (P, 0, 48) if c is YELLOW else (P, 32, 48))
        p.box("filo_%d" % k, (x - 0.1, 12.6, z - 0.1), (x + 0.1, y, z + 0.1), WHITE, SIDES)
    p.write()


def cake():
    """The cake of the neighbours, with a card."""
    p = Piece("torta_vvf", P, SEGNI)
    tondo(p, "alzata", 8, 8, 5.6, 0, 0.8, WHITE, (P, 16, 48))
    tondo(p, "torta_a", 8, 8, 4.6, 0.8, 4.4, SPONGE, (P, 16, 32))
    tondo(p, "torta_b", 8, 8, 3.0, 4.4, 6.8, CREAM, (P, 16, 32))
    for n in range(6):
        a = math.radians(60 * n)
        p.box("ciliegia_%d" % n, (7.4 + 3.7 * math.sin(a), 4.4, 7.4 + 3.7 * math.cos(a)), (8.6 + 3.7 * math.sin(a), 5.6, 8.6 + 3.7 * math.cos(a)), RED, SIDES + " up")
    p.box("casco", (6.8, 6.8, 6.8), (9.2, 8.4, 9.2), RED, ALL)
    p.box("casco_falda", (6.2, 6.7, 6.2), (9.8, 7.1, 9.8), RED, ALL)
    p.box("biglietto", (9.6, 0, 1.2), (14.6, 3.6, 1.5), PAPER, ALL, {"north": R(SEGNI, 32, 32, 64, 48)}, turn=("x", -14, (12, 0, 1.4)))
    p.write()


def ribbon():
    """The ribbon of an inauguration, between two posts, before somebody cuts it."""
    p = Piece("nastro_tricolore", P)
    for k, x in enumerate((1.4, 28.6)):
        p.box("base_%d" % k, (x - 1.2, 0, 6.8), (x + 3.2, 0.8, 11.2), DARK, ALL)
        p.box("paletto_%d" % k, (x, 0.8, 8), (x + 2, 14, 10), BRASS, SIDES + " up")
    for k, paint in enumerate((R(P, 42, 16, 47, 32), R(P, 37, 16, 42, 32), R(P, 32, 16, 37, 32))):  # who looks at it has the green on the left
        p.box("nastro_%d" % k, (3.4 + 8.4 * k, 10.2 - 0.5 * (k == 1), 8.8), (11.8 + 8.4 * k, 12.6 - 0.5 * (k == 1), 9.2), paint, ALL)
    p.box("fiocco_a", (13.2, 9.4, 8.2), (15.8, 12.6, 8.8), R(P, 32, 16, 37, 32), ALL, turn=("z", 24, (16, 11, 8.5)))
    p.box("fiocco_b", (16.2, 9.4, 8.2), (18.8, 12.6, 8.8), R(P, 42, 16, 47, 32), ALL, turn=("z", -24, (16, 11, 8.5)))
    p.write()


def on_the_wall():
    """What one hangs at home: a child's drawing in its frame, the plaque a town sends."""
    p = Piece("disegno_vvf", THANKS, P)
    p.box("cornice", (0.6, 3, 15), (15.4, 14, 16), WOOD, ALL)
    p.box("passepartout", (1.4, 3.8, 14.8), (14.6, 13.2, 15), WHITE, "north")
    p.box("disegno", (1.8, 4.1, 14.7), (14.2, 12.9, 14.8), R(THANKS, 0, 0, 40, 28), "north")
    p.box("puntina", (7.6, 13.3, 14.4), (8.4, 14.1, 15), RED, ALL)
    p.write()
    p = Piece("targa_vvf", THANKS, P)
    p.box("legno", (2.4, 2.4, 14.9), (13.6, 14.4, 16), WOOD, ALL)
    p.box("lastra", (3.4, 3.2, 14.6), (12.6, 13.4, 14.9), BRASS, ALL, {"north": R(THANKS, 40, 0, 64, 28)})
    for k, (x, y) in enumerate(((3, 2.8), (12.4, 2.8), (3, 13.2), (12.4, 13.2))):
        p.box("borchia_%d" % k, (x, y, 14.4), (x + 0.8, y + 0.8, 14.9), BRASS, ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", P)
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (bracket, way_out, bin_, ban_board, wreath, little_house, caps, cake, ribbon, on_the_wall):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
