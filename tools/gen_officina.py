#!/usr/bin/env python3
"""
The garage of a town (leftover of the seventh phase [NC3-126]): the two-post lift with a small car up on it, the bench with its vice, the trolley of the tools, the rack and the pile of tyres,
the compressor, the jack, the sign. No maker, no brand: the car is nobody's.

    python tools/gen_officina.py                      draws the textures and writes the drafts (.../block/officina)
    python tools/blockbench_mcp.py porta officina     takes them through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, SIDES, board, middle
from gen_rifatti import disc, shade, smooth, tondo

F, A, SEGNI = "officina_ferro", "officina_auto", "officina_segni"
draft.SIZES.update({F: 64, A: 64, SEGNI: (128, 64)})


def q(sheet, col, row, w=1, h=1):
    return R(sheet, 16 * col, 16 * row, 16 * (col + w), 16 * (row + h))


BLUE, STEEL, RED, YELLOW = (q(F, k, 0) for k in range(4))
TYRE, TREAD, WOOD, OIL = (q(F, k, 1) for k in range(4))
HAZARD, DRAWER, RUBBER, TANK = (q(F, k, 2) for k in range(4))
RIM, CAP = (F, 0, 48), (F, 16, 48)
BODY, GLASS, LAMP, UNDER = (q(A, k, 0) for k in range(4))
PLATE, CHROME, TAIL, BLACK = (q(A, k, 1) for k in range(4))


def textures():
    s = Sheet(64, 64, 9970)
    smooth(s, 0, 0, 16, 16, "#2C5E9E", 1.14, 0.84, stains=((3, 9, 4, 5, 0.92), (10, 3, 3, 6, 1.06)))
    smooth(s, 16, 0, 32, 16, "#AEB6BC", 1.16, 0.82)
    smooth(s, 32, 0, 48, 16, "#B7342B", 1.14, 0.84, stains=((2, 10, 5, 4, 0.9),))
    smooth(s, 48, 0, 64, 16, "#E0B23A", 1.1, 0.86, stains=((5, 8, 6, 5, 0.9),))
    # rubber, seen from the side: the shoulder in the light, the wall with its ring
    smooth(s, 0, 16, 16, 32, "#2A2B2E", 1.3, 0.8)
    for y in range(16):  # the tread, cut in blocks of two pixels
        for x in range(16):
            s.px(16 + x, 16 + y, shade(hexc("#2A2B2E"), (0.6 if x % 6 == 5 or y % 4 == 3 and x % 6 in (0, 4) else 1.15 if x % 6 == 2 else 1.0) * (1.1 - 0.02 * y)))
    for y in range(16):  # a bench that has seen everything
        for x in range(16):
            s.px(32 + x, 16 + y, shade(hexc("#8C6239"), (0.72 if y % 4 == 3 else 1.0) * (1.06 - 0.012 * y) * (1 + s.rng.uniform(-0.03, 0.03))))
    smooth(s, 48, 16, 64, 32, "#1B1A1C", 1.5, 0.9, stains=((3, 3, 7, 6, 1.25),))
    for y in range(16):
        for x in range(16):
            s.px(x, 32 + y, hexc("#E2B02C") if (x + y) // 4 % 2 else hexc("#2C2E32"))
    for y in range(16):  # the drawers of the trolley, each with its handle
        for x in range(16):
            k = 0.6 if y % 4 == 3 else 1.12 if y % 4 == 0 else 1.0
            s.px(16 + x, 32 + y, hexc("#C9CED2") if y % 4 == 1 and 4 <= x < 12 else shade(hexc("#B7342B"), k))
    smooth(s, 32, 32, 48, 48, "#3A3C40", 1.15, 0.85)
    smooth(s, 48, 32, 64, 48, "#3F7D4E", 1.18, 0.8, stains=((4, 4, 3, 8, 1.08),))
    disc(s, 0, 48, "#26272A", 1.0, 1.25)  # the tyre lying down, with its rim
    for y in range(16):
        for x in range(16):
            far = math.hypot(x - 7.5, y - 7.5)
            if far < 4.4:
                s.px(x, 48 + y, shade(hexc("#B9C0C6"), 1.12 - 0.05 * far) if far > 1.3 and int((math.atan2(y - 7.5, x - 7.5) + math.pi) / (math.tau / 10)) % 2 else hexc("#4A4E54"))
    disc(s, 16, 48, "#26272A", 1.0, 1.25)
    for y in range(16):
        for x in range(16):
            if math.hypot(x - 7.5, y - 7.5) < 3.6:
                s.px(16 + x, 48 + y, hexc("#101113"))
    smooth(s, 32, 48, 64, 64, "#8A9096", 1.1, 0.85)
    s.save(F)

    s = Sheet(64, 64, 9971)
    smooth(s, 0, 0, 16, 16, "#D9D2BC", 1.1, 0.88, stains=((0, 13, 16, 3, 0.86),))  # the paint of a car of thirty years ago, dust at the foot
    smooth(s, 16, 0, 32, 16, "#4A6478", 1.35, 0.85)
    for y in range(16):
        for x in range(16):
            if (x + y) % 11 in (4, 5):
                s.px(16 + x, y, shade(hexc("#8FB2C6"), 1.05))
    smooth(s, 32, 0, 48, 16, "#F4EFD8", 1.05, 0.9)
    smooth(s, 48, 0, 64, 16, "#33343A", 1.2, 0.85, stains=((2, 5, 5, 4, 1.2), (9, 9, 4, 4, 0.8)))
    smooth(s, 0, 16, 16, 32, "#EDEDE6", 1.03, 0.94)
    smooth(s, 16, 16, 32, 32, "#C6CCD1", 1.18, 0.82)
    smooth(s, 32, 16, 48, 32, "#C23A2E", 1.2, 0.86)
    smooth(s, 48, 16, 64, 32, "#202226", 1.3, 0.9)
    for y in range(32, 64):
        for x in range(64):
            s.px(x, y, hexc("#D9D2BC"))
    s.save(A)

    def signs(d):
        d.rectangle((0, 0, 511, 95), fill="#1F4E86")
        d.rectangle((6, 6, 505, 89), outline="#F2E9C8", width=4)
        middle(d, (0, 2, 512, 62), "OFFICINA", BOLD, 56, "#F7F3E4")
        middle(d, (0, 58, 512, 92), "gommi · freni · pacenzia", HAND, 24, "#F2D24A")
        d.rectangle((0, 96, 255, 223), fill="#F2F0E8")
        middle(d, (0, 98, 256, 142), "GOMMI USATI", BOLD, 34, "#24262B")
        middle(d, (0, 140, 256, 178), "COMU NOVI", BOLD, 34, "#B5322A")
        middle(d, (0, 178, 256, 218), "(quasi)", HAND, 30, "#24262B")
        d.rectangle((256, 96, 511, 223), fill="#E9E4D2")
        for k, line in enumerate(("PRIVINTIVU", "4 €", "SI TI SPUNTA", "U TELEFUNU 8 €")):
            middle(d, (256, 100 + 30 * k, 512, 130 + 30 * k), line, BOLD if k % 2 == 0 else HAND, 26, "#24262B" if k % 2 == 0 else "#B5322A")
        d.rectangle((0, 224, 511, 255), fill="#1F4E86")
    board(SEGNI, signs, 9972, 0.03, "#1F4E86", size=(128, 64))


def wheel(p, name, x, z, y, r=3.0, wide=2.6, side=1):
    """A wheel that hangs from the car: eight sides about the axle, which goes from left to right."""
    t = r * math.tan(math.radians(22.5))
    for k, (dy, dz, turn) in enumerate(((r, t, 0), (t, r, 0), (r, t, 45), (t, r, 45))):
        low = 0.02 if turn else 0
        p.box(name + "_%d" % k, (x + low, y - dy, z - dz), (x + wide - low, y + dy, z + dz), TREAD, ALL, {"west": R(F, 8 - dz, 48 + 8 - dy, 8 + dz, 48 + 8 + dy), "east": R(F, 8 - dz, 48 + 8 - dy, 8 + dz, 48 + 8 + dy)},
              turn=("x", turn, (x, y, z)) if turn else None)


class Forward:
    """A piece whose deeper cells come towards who uses it: drawn from its front, moved so that its last row is the one it stands on."""

    def __init__(self, piece, deep):
        self.piece, self.deep = piece, deep

    def box(self, name, a, b, *rest, turn=None, **more):
        d = self.deep
        self.piece.box(name, (a[0], a[1], a[2] - d), (b[0], b[1], b[2] - d), *rest, turn=turn and (turn[0], turn[1], (turn[2][0], turn[2][1], turn[2][2] - d)), **more)

    def write(self):
        self.piece.write()


def lift():
    """Three blocks wide, four deep: two posts with their arms, the button box, and a small car up in the air with its bonnet open."""
    p = Forward(Piece("ponte_auto", F, A), 48)
    for k, x in enumerate((0.6, 43.4)):
        p.box("base_%d" % k, (x - 0.4, 0, 24), (x + 4.4, 1, 40), HAZARD, SIDES + " up")
        p.box("colonna_%d" % k, (x, 1, 29), (x + 4, 47, 35), BLUE, SIDES + " up")
        p.box("guida_%d" % k, (x + (4 if k == 0 else -0.5), 1, 30.6), (x + (4.5 if k == 0 else 0), 46, 33.4), STEEL, SIDES)
        p.box("carrello_%d" % k, (x + (4.5 if k == 0 else -3), 24, 29.4), (x + (7 if k == 0 else -0.5), 30, 34.6), RED, ALL)
        for j, (z, turn) in enumerate(((20, 1), (42, -1))):  # the arms reach the four corners of the car
            a, b = (x + 5, x + 15) if k == 0 else (x - 11, x - 1)
            p.box("braccio_%d_%d" % (k, j), (a, 25, min(32, z)), (a + 2.4, 26.6, max(32, z)), RED, ALL, turn=("y", (22.5 if turn > 0 else -22.5) * (1 if k == 0 else -1) * -1, (a + 1.2, 26, 32)))
            tondo(p, "piattello_%d_%d" % (k, j), b - 1 if k == 0 else a + 1, z, 1.3, 26.6, 27.8, RUBBER)
    p.box("traversa", (0.6, 46, 30.6), (47.4, 47.6, 33.4), BLUE, ALL)
    p.box("comandi", (0.2, 17, 26.8), (3.6, 23, 29), STEEL, ALL)
    p.box("verde", (0.9, 20.4, 26.4), (1.9, 21.4, 26.8), TANK, ALL)
    p.box("rosso", (2, 20.4, 26.4), (3, 21.4, 26.8), RED, ALL)
    # the car, from its floor up; it looks north
    y = 27.8
    p.box("fondo_1", (10.6, y, 5), (37.4, y + 1.6, 32), UNDER, "north east west up down")
    p.box("fondo_2", (10.6, y, 32), (37.4, y + 1.6, 59), UNDER, "south east west up down")
    p.box("marmitta", (14, y - 1.2, 30), (17, y, 57), CHROME, ALL)
    p.box("scocca_1", (10, y + 1.6, 4), (38, y + 7.6, 32), BODY, "north east west up down")
    p.box("scocca_2", (10, y + 1.6, 32), (38, y + 7.6, 60), BODY, "south east west up down")
    p.box("paraurti_davanti", (9.6, y + 1.4, 2.8), (38.4, y + 3.8, 4.4), BLACK, ALL)
    p.box("paraurti_dietro", (9.6, y + 1.4, 59.6), (38.4, y + 3.8, 61.2), BLACK, ALL)
    p.box("cabina", (11.6, y + 7.6, 22), (36.4, y + 14.4, 57), GLASS, SIDES)
    p.box("tetto", (11.2, y + 14.4, 23), (36.8, y + 15.8, 56.6), BODY, ALL)
    for k, x in enumerate((11.2, 35.2)):
        for j, z in enumerate((21.6, 38, 55.4)):
            p.box("montante_%d_%d" % (k, j), (x, y + 7.6, z), (x + 1.6, y + 14.6, z + 1.8), BODY, SIDES)
        p.box("maniglia_%d" % k, (9.7 if k == 0 else 38, y + 5.6, 33), (10 if k == 0 else 38.3, y + 6.3, 35.6), CHROME, ALL)
        p.box("faro_%d" % k, (11.6 if k == 0 else 32, y + 4.4, 3.7), (16 if k == 0 else 36.4, y + 7, 4), LAMP, ALL)
        p.box("stop_%d" % k, (10.8 if k == 0 else 33.4, y + 4.4, 60), (14.6 if k == 0 else 37.2, y + 7.2, 60.3), TAIL, ALL)
        for j, z in enumerate((13.5, 48.5)):
            wheel(p, "ruota_%d_%d" % (k, j), 9.4 if k == 0 else 36, z, y + 0.6, 4.2)
    p.box("targa", (20, y + 1.8, 2.5), (28, y + 3.6, 2.8), PLATE, ALL)
    p.box("cofano", (11, y + 7.6, 6), (37, y + 8.4, 21), BODY, ALL, turn=("x", 45, (24, y + 7.8, 21)))
    p.box("motore", (14, y + 7.2, 7), (34, y + 8.6, 19), UNDER, SIDES + " up")
    p.box("tappo_olio", (22, y + 8.6, 11), (24, y + 9.4, 13), YELLOW, SIDES + " up")
    p.write()


def bench():
    """The bench: a thick top, the vice, the jars of the screws, a radio that is never off, the tariff on its back. Two blocks."""
    p = Piece("banco_morsa", F, SEGNI)
    for k, (x, z) in enumerate(((0.6, 2), (29.4, 2), (0.6, 12.6), (29.4, 12.6))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 2, 12.4, z + 2), BLUE, SIDES)
    p.box("ripiano", (1, 3.4, 2.6), (31, 4.4, 14), STEEL, ALL)
    p.box("piano_1", (0, 12.4, 1), (16, 14.4, 15.4), WOOD, "up down north south west")
    p.box("piano_2", (16, 12.4, 1), (32, 14.4, 15.4), WOOD, "up down north south east")
    p.box("morsa_base", (4, 14.4, 3), (8, 15.6, 8), BLUE, SIDES + " up")
    p.box("morsa_fissa", (3.4, 15.6, 5.6), (8.6, 19, 7.6), BLUE, ALL)
    p.box("morsa_mobile", (3.4, 15.6, 2.6), (8.6, 19, 4.4), BLUE, ALL)
    p.box("morsa_vite", (5.6, 16.4, 0.6), (6.4, 17.2, 5.6), STEEL, ALL)
    p.box("morsa_leva", (3.6, 16.6, 0.8), (8.4, 17, 1.2), STEEL, ALL)
    for k in range(4):
        tondo(p, "barattolo_%d" % k, 12 + 2.8 * k, 12.6, 1.1, 14.4, 17.2 + 0.5 * (k % 2), (RED, STEEL, YELLOW, TANK)[k], None)
        p.box("coperchio_%d" % k, (11.1 + 2.8 * k, 17.1 + 0.5 * (k % 2), 11.7), (12.9 + 2.8 * k, 17.6 + 0.5 * (k % 2), 13.5), OIL, SIDES + " up")
    p.box("radio", (23.6, 14.4, 11), (29.6, 18, 13.6), RED, ALL)
    p.box("radio_griglia", (24, 14.9, 10.8), (27, 17.5, 11), OIL, ALL)
    p.box("radio_manopola", (27.8, 16, 10.7), (28.9, 17.1, 11), STEEL, ALL)
    p.box("antenna", (29, 18, 12), (29.3, 24, 12.3), STEEL, SIDES + " up", turn=("z", -22.5, (29, 18, 12)))
    p.box("chiave_1", (13, 14.4, 4), (19, 14.8, 5), STEEL, ALL, turn=("y", 20, (16, 14.4, 4.5)))
    p.box("chiave_2", (14, 14.4, 7), (19, 14.8, 7.8), STEEL, ALL, turn=("y", -12, (16, 14.4, 7.4)))
    p.box("straccio", (21, 14.4, 4), (25.6, 14.9, 8), RED, SIDES + " up", turn=("y", 14, (23, 14.4, 6)))
    p.box("macchia", (9.4, 14.41, 3), (13, 14.46, 7), OIL, "up")
    p.box("cassetta", (4, 4.4, 5), (12, 8.4, 11), RED, ALL)
    p.box("latta", (18, 4.4, 5), (23, 9.4, 10), YELLOW, ALL)
    p.box("tariffa", (10, 5, 0.7), (22, 11.4, 1), R(SEGNI, 64, 24, 128, 56), ALL)
    p.write()


def trolley():
    """The trolley of the tools: five drawers, one never closes, the spanners laid out on top."""
    p = Piece("carrello_attrezzi", F)
    for k, (x, z) in enumerate(((2, 3), (12.4, 3), (2, 11.4), (12.4, 11.4))):
        p.box("ruota_%d" % k, (x, 0, z), (x + 1.6, 1.8, z + 1.6), RUBBER, ALL)
    p.box("corpo", (1.4, 1.8, 2.6), (14.6, 12.6, 13.4), RED, ALL, {"north": DRAWER})
    p.box("cassetto", (2, 7.4, 0.6), (14, 9.6, 2.6), RED, ALL)
    p.box("cassetto_dentro", (2.4, 9.3, 0.9), (13.6, 9.7, 2.6), OIL, "up")
    p.box("bordo", (1.2, 12.6, 2.4), (14.8, 13.4, 13.6), RUBBER, SIDES + " up")
    p.box("manico", (14.6, 10.6, 3.4), (15.6, 11.4, 12.6), STEEL, ALL)
    for k in range(5):
        p.box("chiave_%d" % k, (3 + 2.1 * k, 13.4, 4 + 0.4 * k), (3.8 + 2.1 * k, 13.8, 11.4 - 0.5 * k), STEEL, ALL)
    p.box("cacciavite", (13.2, 13.4, 5), (13.9, 14, 8), YELLOW, ALL)
    p.box("cacciavite_punta", (13.4, 13.5, 8), (13.7, 13.8, 11.4), STEEL, ALL)
    p.write()


def tyres(name, x, z, y, r=6.6, high=3.6, turn=0):
    return name, x, z, y, r, high, turn


def pile():
    """Four tyres one on another, the last one crooked, with the board that promises."""
    p = Piece("pila_gomme", F, SEGNI)
    for k, (dx, dz) in enumerate(((0, 0), (0.4, -0.3), (-0.3, 0.3), (0.6, 0.4))):
        tondo(p, "gomma_%d" % k, 8 + dx, 8.6 + dz, 6.4, 3.4 * k, 3.4 * k + 3.3, TREAD, CAP)
    p.box("cartello", (2.6, 3.2, 0.7), (13.4, 9.4, 1.1), R(SEGNI, 0, 24, 64, 56), ALL, turn=("x", -8, (8, 3.2, 1)))
    p.write()


def rack():
    """Two shelves of tyres standing up, two blocks by two."""
    p = Piece("rastrelliera_gomme", F)
    for k, x in enumerate((0.4, 30.4)):
        for j, z in enumerate((3, 13)):
            p.box("montante_%d_%d" % (k, j), (x, 0, z), (x + 1.2, 31, z + 1.2), BLUE, SIDES + " up")
    for j, y in enumerate((3, 18)):
        for i, z in enumerate((3.2, 13)):
            p.box("trave_%d_%d" % (j, i), (0.4, y, z), (31.6, y + 1, z + 1), BLUE, ALL)
    for j, y in enumerate((9.6, 24.6)):
        for k in range(6):
            x = 2.6 + 4.6 * k + (0.6 if j else 0)
            if j == 1 and k == 4:
                continue  # somebody has just bought it
            wheel(p, "gomma_%d_%d" % (j, k), x, 8.6, y, 5.8, 3.4)
    p.write()


def compressor():
    """The compressor on its two wheels, the hose wound on the wall side; two blocks."""
    p = Piece("compressore_officina", F)
    r, cy, cz = 4.6, 8.4, 8.6
    t = r * math.tan(math.radians(22.5))
    for k, (dy, dz, turn) in enumerate(((r, t, 0), (t, r, 0), (r, t, 45), (t, r, 45))):
        low = 0.05 if turn else 0
        p.box("serbatoio_%d" % k, (4 + low, cy - dy, cz - dz), (28 - low, cy + dy, cz + dz), RED, ALL, turn=("x", turn, (4, cy, cz)) if turn else None)
    p.box("culatta_1", (3, cy - 2.6, cz - 2.6), (4, cy + 2.6, cz + 2.6), RED, ALL)
    p.box("culatta_2", (28, cy - 2.6, cz - 2.6), (29, cy + 2.6, cz + 2.6), RED, ALL)
    p.box("piede", (25, 0, 5), (26.4, 4.4, 12.2), STEEL, ALL)
    for k, z in enumerate((2.4, 12.4)):
        wheel_flat(p, "ruota_%d" % k, 7, z)
    p.box("mensola", (9, 13, 5), (25, 13.8, 12.2), STEEL, ALL)
    p.box("motore", (10, 13.8, 6), (16, 19, 11.4), BLUE, ALL)
    p.box("testata", (18.4, 13.8, 6.4), (23, 20.6, 11), STEEL, ALL)
    for k in range(4):
        p.box("aletta_%d" % k, (17.9, 15 + 1.4 * k, 5.9), (23.5, 15.5 + 1.4 * k, 11.5), RUBBER, ALL)
    p.box("cinghia", (15.8, 15, 11.6), (22, 19, 12.4), OIL, ALL)
    p.box("manometro", (12, 11.8, 3.4), (14, 13.8, 4), STEEL, ALL)
    p.box("manico", (29, 11, 5), (31, 11.8, 12.2), STEEL, ALL)
    p.write()


def wheel_flat(p, name, x, z):
    """A small wheel whose axle goes from the front to the back."""
    r = 2.6
    t = r * math.tan(math.radians(22.5))
    for k, (dy, dx, turn) in enumerate(((r, t, 0), (t, r, 0), (r, t, 45), (t, r, 45))):
        low = 0.02 if turn else 0
        p.box(name + "_%d" % k, (x - dx, r - dy, z + low), (x + dx, r + dy, z + 1.8 - low), TREAD, ALL, turn=("z", turn, (x, r, z)) if turn else None)


def jack():
    """The trolley jack left where one trips over it."""
    p = Piece("cric_carrello", F)
    p.box("telaio_1", (4.6, 1.2, 2), (5.8, 3.6, 13), RED, ALL)
    p.box("telaio_2", (10.2, 1.2, 2), (11.4, 3.6, 13), RED, ALL)
    p.box("traverso", (5.8, 1.4, 10.4), (10.2, 3.2, 12.6), RED, ALL)
    p.box("braccio", (6.8, 2.4, 2.6), (9.2, 3.8, 11), STEEL, ALL, turn=("x", 22.5, (8, 3, 11)))
    tondo(p, "piattello", 8, 3.4, 1.5, 6.4, 7.4, RUBBER)
    for k, (x, z) in enumerate(((3.6, 2), (11.4, 2), (3.6, 11), (11.4, 11))):
        p.box("ruota_%d" % k, (x, 0, z), (x + 1, 2.2, z + 2.2), RUBBER, ALL)
    p.box("leva", (7.5, 3, 12), (8.5, 4, 26), YELLOW, ALL, turn=("x", -45, (8, 3.4, 12)))
    p.write()


def sign():
    """The sign over the doors: three blocks wide, on the wall behind it."""
    p = Piece("insegna_officina", SEGNI, F)
    p.box("cassone", (1, 2, 13.6), (47, 13, 16), BLUE, SIDES + " up down")
    p.box("tavola", (0.6, 1.6, 13), (47.4, 13.4, 13.6), R(SEGNI, 0, 56, 128, 64), ALL, {"north": R(SEGNI, 0, 0, 128, 24)})
    for k, x in enumerate((8, 38.4)):
        p.box("braccio_%d" % k, (x, 14, 9), (x + 0.8, 14.8, 14), STEEL, ALL)
        p.box("lampada_%d" % k, (x - 1.2, 12.8, 7.8), (x + 2, 14.6, 10), YELLOW, ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "officina")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (lift, bench, trolley, pile, rack, compressor, jack, sign):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
