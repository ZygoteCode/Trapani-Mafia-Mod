#!/usr/bin/env python3
"""
What a great fire in the woods brings with it, and what comes after (phase 26 [VF-12, VF-13, VF-16, VF-17]): the gazebo of the command post with its map and its radio, the orange pool the helicopter drinks from, the numbered cards of who
inquires, the board of the burnt ground, the stakes and the young trees of who plants again.

    python tools/gen_bosco.py                    draws the textures and writes the drafts (.../block/bosco)
    python tools/blockbench_mcp.py porta bosco   takes them through the MCP: project, checks, exports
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
from gen_rifatti import shade, smooth, tondo

B, SIGN = "bosco", "cartello_bosco"
draft.SIZES.update({B: 64, SIGN: 64, "reperti": 64, "gazebo_comando": 64})


def textures():
    rng = random.Random(2660)
    s = Sheet(64, 64, 9400)
    for k, (colour, spread) in enumerate((("#E9EDEE", 0.02), ("#2F5C9A", 0.03), ("#B9BEC4", 0.012), ("#E8752A", 0.04))):  # canvas, blue canvas, aluminium, orange sheet
        smooth(s, 16 * k, 0, 16 * k + 16, 16, colour, 1.06, 0.88, spread=spread)
    for y in range(16):
        for x in range(16):
            s.px(x, 16 + y, shade(hexc("#3E86B8"), 0.92 + 0.2 * (math.sin(x * 0.9 + 1.6 * math.sin(y * 0.7)) > 0.7) + rng.random() * 0.04))  # water
            s.px(16 + x, 16 + y, shade(hexc("#8A6A46"), 0.8 + 0.25 * ((x * 5 + y // 4) % 4 == 0) + rng.random() * 0.12))  # bark
            leaf = rng.random()
            s.px(32 + x, 16 + y, shade(hexc(("#5C8A3A", "#6FA048", "#486F30")[int(leaf * 3)]), 0.9 + rng.random() * 0.2) if rng.random() < 0.72 else (0, 0, 0, 0))  # young leaves
            s.px(48 + x, 16 + y, shade(hexc("#4F6B3A"), 0.85 + rng.random() * 0.3) if (x + y * 2) % 5 < 3 or rng.random() < 0.2 else (0, 0, 0, 0))  # needles
            s.px(x, 32 + y, (176, 206, 150, 150) if x not in (0, 15) and y % 5 else (206, 228, 184, 215))  # the tube that keeps the goats off
            s.px(16 + x, 32 + y, shade(hexc("#4A3A2C"), 0.8 + rng.random() * 0.4))  # turned earth
            s.px(32 + x, 32 + y, hexc("#E8503F") if y % 8 < 4 else hexc("#F2F1EC"))  # the ribbon of a stake
            on = (x * 3 + y) % 7 == 0 or x in (4, 11) and y % 3
            s.px(48 + x, 32 + y, hexc("#33363C") if not on else hexc("#58C47C") if y < 5 else hexc("#8A9098"))  # the radio
    for y in range(16):  # the map on the table: green, a road, the red edge of the fire
        for x in range(32):
            far = math.hypot((x - 19) * 0.8, y - 7 + math.sin(x * 0.8))
            s.px(x, 48 + y, hexc("#D8402E") if 3.6 < far < 4.8 else hexc("#4A4038") if far <= 3.6 else hexc("#F2EEDF") if abs(y - 12 + x * 0.2) < 0.7 else shade(hexc("#9DB97A"), 0.9 + 0.2 * (math.sin(x * 0.7) * math.cos(y * 0.9) > 0.3)))
    smooth(s, 32, 48, 48, 64, "#33363C", 1.12, 0.84, spread=0.02)
    smooth(s, 48, 48, 64, 64, "#C08A4E", 1.08, 0.88, spread=0.04)
    s.save(B)

    def words(d):
        d.rectangle((0, 0, 255, 63), fill="#2F5C9A")
        middle(d, (0, 0, 256, 64), "POSTO DI COMANDO", BOLD, 25, "#F4F1E6")
        d.rectangle((0, 64, 255, 127), fill="#E9EDEE")
        d.rectangle((0, 128, 255, 215), fill="#E9EDEE")
    board("gazebo_comando", words, 9401, 0.02, "#B9BEC4")

    def sign(d):
        d.rectangle((0, 0, 255, 191), fill="#F1EBD8")
        d.rectangle((6, 6, 249, 185), outline="#5A4632", width=5)
        middle(d, (0, 14, 256, 42), "AREA PERCORSA", BOLD, 24, "#7A2A1E")
        middle(d, (0, 42, 256, 70), "DAL FUOCO", BOLD, 24, "#7A2A1E")
        for k, w in enumerate(("15 ANNI: STESSO USO", "10 ANNI: NON SI COSTRUISCE", "NIENTE PASCOLO E CACCIA")):
            middle(d, (0, 78 + k * 24, 256, 100 + k * 24), w, BOLD, 13, "#3A3128")
        d.line((24, 156, 232, 156), fill="#8A7A60", width=3)
        middle(d, (0, 158, 256, 182), "QUI SI RIPIANTA", BOLD, 15, "#3E6B2E")
    board(SIGN, sign, 9402, 0.04, "#6E563C")

    def cards(d):
        for n in range(5):
            x, y = n % 4 * 64, n // 4 * 64
            d.rectangle((x, y, x + 63, y + 63), fill="#F2C62A")
            d.rectangle((x + 3, y + 3, x + 60, y + 60), outline="#2A2A2E", width=3)
            middle(d, (x, y, x + 64, y + 64), str(n + 1), BOLD, 46, "#2A2A2E")
        d.rectangle((0, 128, 255, 215), fill="#F2C62A")
    board("reperti", cards, 9403, 0.02, "#C9A018")


CANVAS, BLUE, ALU, ORANGE = (R(B, 16 * k, 0, 16 * k + 16, 16) for k in range(4))
WATER, BARK, LEAVES, NEEDLES = (R(B, 16 * k, 16, 16 * k + 16, 32) for k in range(4))
TUBE, EARTH, RIBBON, RADIO = (R(B, 16 * k, 32, 16 * k + 16, 48) for k in range(4))
MAP, DARK, WOOD = R(B, 0, 48, 32, 64), R(B, 32, 48, 48, 64), R(B, 48, 48, 64, 64)


def deep(p, by=16):
    for e in p.elements:
        e["from"][2], e["to"][2] = round(e["from"][2] - by, 3), round(e["to"][2] - by, 3)
        if "rotation" in e:
            e["rotation"]["origin"][2] = round(e["rotation"]["origin"][2] - by, 3)
    p.write()


def gazebo():
    """Three steps wide, two deep: four legs, the roof of canvas on its frame with the name along it, under it the table with the map, the radio, a chair."""
    p = Piece("gazebo_comando", B, "gazebo_comando", ao=False)
    for n, (x, z) in enumerate(((0.6, 0.6), (46.2, 0.6), (0.6, 30.2), (46.2, 30.2))):
        for k in range(3):
            p.box("gamba_%d%d" % (n, k), (x, 16 * k, z), (x + 1.2, min(38, 16 * k + 16), z + 1.2), ALU, SIDES + " up")
        p.box("piede_%d" % n, (x - 0.6, 0, z - 0.6), (x + 1.8, 0.7, z + 1.8), DARK, ALL)
    for n, z in enumerate((0.2, 31.2)):  # the valance, with the name
        for k in range(3):
            j = 2 - k if n == 0 else k  # who reads it from the north has the east on the left
            p.box("mantovana_%d%d" % (n, k), (16 * k, 34, z), (16 * k + 16, 39, z + 0.6), CANVAS, ALL, {"north" if n == 0 else "south": R("gazebo_comando", j * 21.33, 0, (j + 1) * 21.33, 16)})
    for n, x in enumerate((0.2, 47.2)):
        for k in range(2):
            p.box("fianco_%d%d" % (n, k), (x, 34, 16 * k), (x + 0.6, 39, 16 * k + 16), CANVAS, ALL)
    for lev, (inset, y) in enumerate(((0, 39), (4, 40.6), (9, 42.2), (14, 43.8))):  # the roof, step by step
        for k in range(3):
            for j in range(2):
                x0, x1, z0, z1 = max(inset, 16 * k), min(48 - inset, 16 * k + 16), max(inset * 0.66, 16 * j), min(32 - inset * 0.66, 16 * j + 16)
                if x1 > x0 and z1 > z0:
                    p.box("tetto_%d%d%d" % (lev, k, j), (x0, y, z0), (x1, y + 1.6, z1), BLUE if lev % 2 == 0 else CANVAS, ALL)
    p.box("piano_0", (9, 12, 12), (24, 13, 25), WOOD, ALL)
    p.box("piano_1", (24, 12, 12), (39, 13, 25), WOOD, ALL)
    for n, (x, z) in enumerate(((10, 13), (36.6, 13), (10, 23), (36.6, 23))):
        p.box("cavalletto_%d" % n, (x, 0, z), (x + 1.2, 12, z + 1.2), ALU, SIDES)
    p.box("mappa_0", (12, 13, 13.4), (24, 13.2, 23.6), R(B, 0, 48, 16, 64), "up")
    p.box("mappa_1", (24, 13, 13.4), (31, 13.2, 23.6), R(B, 16, 48, 26, 64), "up")
    p.box("radio", (32.4, 13, 17), (38, 17.4, 22), RADIO, ALL)
    p.box("antenna", (37, 17.4, 20.6), (37.4, 29, 21), DARK, SIDES)
    p.box("microfono", (33.4, 13, 14.2), (34.6, 13.9, 16), DARK, ALL)
    p.box("sedile", (18, 7, 26), (27, 8, 31), BLUE, ALL)
    p.box("schienale", (18, 8, 30.4), (27, 16, 31), BLUE, ALL)
    for n, (x, z) in enumerate(((18.4, 26.4), (25.8, 26.4), (18.4, 29.8), (25.8, 29.8))):
        p.box("zampa_%d" % n, (x, 0, z), (x + 0.8, 7, z + 0.8), ALU, SIDES)
    deep(p)


def pool():
    """The pool on the ground from which the helicopter fills its bucket: a ring of orange cloth as wide as three steps, full to the brim."""
    p = Piece("vasca_elicottero", B, ao=False)
    c, r = 24, 21.5
    for n in range(12):
        a = math.radians(30 * n)
        x, z = c + r * math.cos(a), c + r * math.sin(a)
        p.box("bordo_%d" % n, (x - 6.1, 0, z - 1.2), (x + 6.1, 13, z + 1.2), ORANGE, SIDES + " up", turn=("y", -(30 * n + 90), (x, 0, z)))
        p.box("orlo_%d" % n, (x - 6.2, 13, z - 1.7), (x + 6.2, 14.4, z + 1.7), DARK, SIDES + " up", turn=("y", -(30 * n + 90), (x, 0, z)))
    for i in range(3):
        for j in range(3):
            x0, x1, z0, z1 = max(6, 16 * i), min(42, 16 * i + 16), max(6, 16 * j), min(42, 16 * j + 16)
            p.box("acqua_%d%d" % (i, j), (x0, 11.4, z0), (x1, 11.8, z1), WATER, "up")
    for n, (a, b) in enumerate((((17, 11.41, 4.6), (31, 11.81, 6)), ((17, 11.41, 42), (31, 11.81, 43.4)), ((4.6, 11.41, 17), (6, 11.81, 31)), ((42, 11.41, 17), (43.4, 11.81, 31)))):
        p.box("acqua_o%d" % n, a, b, WATER, "up")
    for e in p.elements:
        e["from"][2], e["to"][2] = round(e["from"][2] - 32, 3), round(e["to"][2] - 32, 3)
        if "rotation" in e:
            e["rotation"]["origin"][2] = round(e["rotation"]["origin"][2] - 32, 3)
    p.write()


def signs():
    p = Piece(SIGN, SIGN, B)
    for k, x in enumerate((1.4, 13)):
        p.box("palo_%d" % k, (x, 0, 7.4), (x + 1.6, 16, 9), BARK, SIDES)
        p.box("palo_s%d" % k, (x, 16, 7.4), (x + 1.6, 27, 9), BARK, SIDES + " up")
    p.box("tavola", (-0.6, 14, 6.6), (16.6, 26.4, 7.4), WOOD, ALL, {"north": R(SIGN, 0, 0, 64, 48)})
    p.box("tettuccio", (-1.6, 26.6, 5), (17.6, 27.6, 10), WOOD, ALL, turn=("x", -9, (8, 26.6, 8)))
    p.write()
    for n in range(5):
        c = "reperto_%d" % (n + 1)
        p = Piece(c, "reperti")
        face, plain = R("reperti", n % 4 * 16, n // 4 * 16, n % 4 * 16 + 16, n // 4 * 16 + 16), R("reperti", 0, 32, 16, 52)
        p.box("davanti", (4.4, 0, 6.2), (11.6, 7.2, 6.6), plain, ALL, {"north": face}, turn=("x", -20, (8, 7.2, 6.4)))
        p.box("dietro", (4.4, 0, 9.4), (11.6, 7.2, 9.8), plain, ALL, {"south": face}, turn=("x", 20, (8, 7.2, 9.6)))
        p.write()


def saplings():
    p = Piece("paletto_bosco", B)
    p.box("buca", (4, 0, 4), (12, 0.6, 12), EARTH, SIDES + " up")
    p.box("paletto", (7.3, 0, 7.3), (8.7, 13, 8.7), WOOD, SIDES + " up")
    p.box("nastro", (7.1, 9, 7.1), (8.9, 11.4, 8.9), RIBBON, SIDES)
    p.box("coda", (8.9, 8.2, 7.9), (12, 10.6, 8.1), RIBBON, "north south", turn=("z", -18, (8.9, 10, 8)))
    p.write()
    p = Piece("piantina_tubo", B, ao=False)
    p.box("buca", (3.6, 0, 3.6), (12.4, 0.8, 12.4), EARTH, SIDES + " up")
    p.box("fusto", (7.6, 0.6, 7.6), (8.4, 11, 8.4), BARK, SIDES)
    p.box("tubo", (5.8, 0.8, 5.8), (10.2, 10, 10.2), TUBE, SIDES)
    p.box("paletto", (10.4, 0, 7.4), (11.4, 12, 8.4), WOOD, SIDES + " up")
    for n, turn in enumerate((0, 90)):
        p.box("chioma_%d" % n, (4.6, 8.6, 7.9), (11.4, 14.6, 8.1), LEAVES, "north south", turn=("y", 45 + turn, (8, 8, 8)))
    p.write()
    p = Piece("alberello_giovane", B, ao=False)
    p.box("buca", (3.6, 0, 3.6), (12.4, 0.6, 12.4), EARTH, SIDES + " up")
    p.box("fusto", (7.4, 0.6, 7.4), (8.6, 14, 8.6), BARK, SIDES)
    for n, (y, r) in enumerate(((7, 6.6), (12.4, 5.4), (17, 3.6))):
        p.box("fronda_%d" % n, (8 - r, y, 8 - r), (8 + r, y + 5, 8 + r), LEAVES, ALL)
    p.write()
    p = Piece("alberello_cresciuto", B, ao=False)
    tondo(p, "tronco", 8, 8, 1.5, 0, 15, BARK)
    p.box("tronco_su", (7, 15, 7), (9, 30, 9), BARK, SIDES)
    for n, (y, r, h) in enumerate(((13, 8.6, 7), (20, 9.6, 7), (27, 7.4, 6), (33, 4.4, 5))):
        p.box("chioma_%d" % n, (8 - r, y, 8 - r), (8 + r, y + h, 8 + r), LEAVES, ALL)
        p.box("chioma_i%d" % n, (8 - r * 0.7, y + 0.6, 8 - r * 0.7), (8 + r * 0.7, y + h - 0.6, 8 + r * 0.7), NEEDLES, ALL, turn=("y", 45, (8, y, 8)))
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", B)
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (gazebo, pool, signs, saplings):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
