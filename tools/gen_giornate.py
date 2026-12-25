#!/usr/bin/env python3
"""
What stands in the places of the days of the province (leftovers of the phases 9 to 25): the lecterns of a visit and the show-cases of a small museum, the wreck on the bottom of the sea, the wood of
the great fire of Saint Joseph and his altar of bread, the floats of carnival, the arch of a race, the crates of garlic, the board of the busiate. Everything is drawn from nothing; what is written on
the boards is of the game.

    python tools/gen_giornate.py                       draws the textures and writes the drafts (.../block/giornate)
    python tools/blockbench_mcp.py porta giornate      takes them through the MCP: project, checks, exports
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
from gen_paese import BOLD, HAND, NARROW, SIDES, board, middle
from gen_rifatti import disc, shade, smooth, tondo

G, W, S, B, C, K = "giornate", "giornate_legno", "giornate_segni", "giornate_pane", "giornate_carta", "giornate_mare"
draft.SIZES.update({G: 64, W: 64, S: (128, 128), B: 64, C: 64, K: 64})


def q(sheet, col, row, w=1, h=1):
    return R(sheet, 16 * col, 16 * row, 16 * (col + w), 16 * (row + h))


STEEL, DARK, BRASS, WHITE = (q(G, k, 0) for k in range(4))
GLASS, VELVET, ROPE, RED = (q(G, k, 1) for k in range(4))
TERRA, STONE, IRON, PAPER = (q(G, k, 2) for k in range(4))
BLUE, GREEN, YELLOW, CORAL = (q(G, k, 3) for k in range(4))
OAK, PINE, BARK, CUT = (q(W, k, 0) for k in range(4))
STRAW, FLOUR, GARLIC, STALK = (q(W, k, 1) for k in range(4))
LEAF, CLOTH, REED, LACE = (q(W, k, 2) for k in range(4))
RINGS, LID = (W, 0, 48), (W, 16, 48)
BREAD, CRUST, ORANGE, LEMON = (q(B, k, 0) for k in range(4))
PASTA, SHELL, RICOTTA, FRUIT = (q(B, k, 1) for k in range(4))
PINK, SKY, SUNNY, MINT = (q(C, k, 0) for k in range(4))
CORAL_C = PINK
SKIN, INK, SILVER, GRASS = (q(C, k, 1) for k in range(4))
FACE = q(C, 0, 2, 2, 2)
STARS, CHECK = q(C, 2, 2), q(C, 3, 2)
OLD, WEED, SAND, CLAY = (q(K, k, 0) for k in range(4))
HULL, STRIPE, ROPES, FLAG = (q(K, k, 1) for k in range(4))


def textures():
    rng = random.Random(4021)
    s = Sheet(64, 64, 9980)
    plain = {(0, 0): ("#A9B0B6", 1.15, 0.84), (1, 0): ("#2E3238", 1.25, 0.85), (2, 0): ("#C9A24A", 1.2, 0.8), (3, 0): ("#F0EEE6", 1.04, 0.92), (0, 1): ("#BFD6DC", 1.12, 0.94), (1, 1): ("#5A1F2E", 1.1, 0.84),
             (2, 1): ("#8E1F2B", 1.2, 0.8), (3, 1): ("#B5322A", 1.12, 0.84), (0, 2): ("#B8693F", 1.14, 0.82), (1, 2): ("#D8C9A4", 1.08, 0.88), (2, 2): ("#5C4A40", 1.15, 0.8), (3, 2): ("#EDE3C6", 1.04, 0.92),
             (0, 3): ("#2F5F93", 1.12, 0.86), (1, 3): ("#3F7D4E", 1.12, 0.84), (2, 3): ("#E2B33C", 1.1, 0.86), (3, 3): ("#D0432F", 1.2, 0.8)}
    for (c, r), (colour, top, low) in plain.items():
        smooth(s, 16 * c, 16 * r, 16 * c + 16, 16 * r + 16, colour, top, low, spread=0.02)
    for y in range(16):  # the rope is twisted, the rust eats the iron
        for x in range(16):
            s.px(32 + x, 16 + y, shade(hexc("#8E1F2B"), 1.2 if (x + y) % 5 < 2 else 0.86))
            if (x * 5 + y * 3) % 13 < 3:
                s.px(32 + x, 32 + y, shade(hexc("#8A4B2A"), 1.0 + 0.1 * math.sin(x)))
    s.save(G)

    s = Sheet(64, 64, 9981)

    def planks(x0, y0, colour, every, spread=0.04):
        for y in range(16):
            for x in range(16):
                s.px(x0 + x, y0 + y, shade(hexc(colour), (0.7 if y % every == every - 1 else 1.0) * (1.06 - 0.01 * y) * (1 + s.rng.uniform(-spread, spread) * (1 if (x // 3) % 2 else 0.4))))
    planks(0, 0, "#8A6238", 5)
    planks(16, 0, "#C9A36A", 4)
    for y in range(16):  # bark: furrows that go up
        for x in range(16):
            s.px(32 + x, y, shade(hexc("#5E4A38"), (0.66 if (x + int(1.5 * math.sin(y * 0.6))) % 5 == 0 else 1.08) * (1 + rng.uniform(-0.05, 0.05))))
    planks(48, 0, "#D9B98A", 16)
    for y in range(16):  # straw, stems that lie one way
        for x in range(16):
            s.px(x, 16 + y, shade(hexc("#D9BE6A"), (0.78 if (x * 7 + y * 3) % 11 < 2 else 1.1 if (x * 3 + y) % 7 < 2 else 0.98)))
    smooth(s, 16, 16, 32, 32, "#F4EFE2", 1.03, 0.95)
    for y in range(16):  # heads of garlic, in rows, white with a streak of violet: the red garlic of Nubia
        for x in range(16):
            far = math.hypot((x % 5) - 2, (y % 5) - 2)
            c = "#F0E6DC" if far < 1.6 else "#C98FA6" if far < 2.5 else "#8E6A5A"
            s.px(32 + x, 16 + y, shade(hexc(c), 1.06 - 0.02 * (y % 5)))
    for y in range(16):
        for x in range(16):
            s.px(48 + x, 16 + y, shade(hexc("#C2B27A"), 0.8 if (x + y // 3) % 4 == 0 else 1.05))
    for y in range(16):  # leaves of myrtle and of orange, close together
        for x in range(16):
            s.px(x, 32 + y, shade(hexc("#3E7038"), 0.72 if (x * 3 + y * 5) % 9 < 2 else 1.18 if (x * 5 + y * 2) % 11 < 2 else 1.0))
    smooth(s, 16, 32, 32, 48, "#F2ECDD", 1.04, 0.92)
    for y in range(16):
        for x in range(16):
            s.px(32 + x, 32 + y, shade(hexc("#C8B26E"), 0.74 if x % 4 == 3 else 1.06 - 0.01 * y))
    for y in range(16):  # lace: holes in a pattern
        for x in range(16):
            hole = (x % 4 in (1, 2)) and (y % 4 in (1, 2))
            s.px(48 + x, 32 + y, (0, 0, 0, 0) if hole else shade(hexc("#FBF8F0"), 1.0))
    disc(s, 0, 48, "#C49A62", 1.1, 0.86)
    for r in (2.4, 4.4, 6.4):  # the rings of a log
        for k in range(60):
            a = math.tau * k / 60
            s.px(int(7.5 + r * math.cos(a) + 0.5), int(48 + 7.5 + r * math.sin(a) + 0.5), shade(hexc("#8A6238"), 1.0))
    disc(s, 16, 48, "#F4EFE2", 1.04, 0.94)
    smooth(s, 32, 48, 64, 64, "#8A6238", 1.1, 0.85)
    s.save(W)

    s = Sheet(64, 64, 9982)
    for y in range(16):  # bread with sesame, its crust; what is baked is never flat
        for x in range(16):
            s.px(x, y, hexc("#F2E3B8") if (x * 7 + y * 5) % 17 == 0 else shade(hexc("#C98A42"), 1.12 - 0.016 * y + 0.05 * math.sin(x * 0.8)))
            s.px(16 + x, y, shade(hexc("#9C5F2A"), 1.14 - 0.02 * y))
    smooth(s, 32, 0, 48, 16, "#E8872B", 1.14, 0.86)
    smooth(s, 48, 0, 64, 16, "#EBCB3E", 1.12, 0.88)
    for y in range(16):  # busiate: long curls laid side by side
        for x in range(16):
            s.px(x, 16 + y, shade(hexc("#EBD7A0"), 0.72 if x % 4 == 3 else 1.1 if (x + y) % 4 == 1 else 0.98))
            s.px(16 + x, 16 + y, shade(hexc("#B9743A"), 1.2 - 0.03 * y + (0.14 if (x * 5 + y * 3) % 13 < 2 else 0)))
    smooth(s, 32, 16, 48, 32, "#FBF6EA", 1.02, 0.95)
    smooth(s, 48, 16, 64, 32, "#C8322E", 1.2, 0.86)
    for y in range(32, 64):
        for x in range(64):
            s.px(x, y, shade(hexc("#C98A42"), 1.0))
    s.save(B)

    s = Sheet(64, 64, 9983)
    paint = ("#E889B0", "#5FB2D9", "#F2C53A", "#7FC7A0", "#E9B48E", "#2B2D33", "#C9CED3", "#5C9E46")
    for k, colour in enumerate(paint):
        x0, y0 = 16 * (k % 4), 16 * (k // 4)
        for y in range(16):  # papier-mache: scraps laid one over the other, with their edges
            for x in range(16):
                scrap = ((x + 2 * (y // 5)) // 5 + 3 * (y // 5)) % 4
                s.px(x0 + x, y0 + y, shade(hexc(colour), 0.94 + 0.05 * scrap - 0.006 * y))
    for y in range(32):  # the face of the great clerk: tired eyes, a moustache, a mouth that says no
        for x in range(32):
            s.px(x, 32 + y, shade(hexc("#E9B48E"), 1.05 - 0.006 * y))
    def spot(x0, y0, w, h, c):
        for y in range(h):
            for x in range(w):
                s.px(x0 + x, 32 + y0 + y, hexc(c))
    for x0 in (6, 19):
        spot(x0, 9, 7, 5, "#F7F4EC"), spot(x0 + 3, 11, 3, 3, "#2B2D33"), spot(x0, 8, 7, 2, "#C98F6C"), spot(x0 - 1, 5, 9, 2, "#4A3324"), spot(x0, 14, 7, 1, "#B97C5A")
    spot(8, 20, 16, 3, "#4A3324"), spot(6, 21, 4, 3, "#4A3324"), spot(22, 21, 4, 3, "#4A3324"), spot(11, 25, 10, 2, "#8E2F2A")
    for y in range(16):
        for x in range(16):
            star = (x % 8, y % 8) in ((3, 2), (3, 3), (3, 4), (2, 3), (4, 3))
            s.px(32 + x, 32 + y, hexc("#F2C53A") if star else shade(hexc("#6A3FA0"), 1.0))
            s.px(48 + x, 32 + y, hexc("#F7F4EC") if (x // 4 + y // 4) % 2 else hexc("#2B2D33"))
    for y in range(16):
        for x in range(32):
            s.px(32 + x, 48 + y, shade(hexc(("#E889B0", "#F2C53A", "#5FB2D9", "#7FC7A0")[x // 4 % 4]), 1.0))
    s.save(C)

    s = Sheet(64, 64, 9984)
    for y in range(16):  # wood that has been in the sea for centuries; weed; sand with its ripples; the clay of the amphorae
        for x in range(16):
            s.px(x, y, shade(hexc("#5A4A36"), (0.68 if (y + int(math.sin(x * 0.5) * 1.5)) % 5 == 0 else 1.05) * (0.85 if (x * 3 + y * 7) % 19 < 3 else 1)))
            s.px(16 + x, y, shade(hexc("#4F6B3A"), 0.8 if (x + y // 2) % 3 == 0 else 1.1))
            s.px(32 + x, y, shade(hexc("#CDBB8E"), 1.06 if (y + int(2 * math.sin(x * 0.4))) % 6 < 2 else 0.95))
            s.px(48 + x, y, shade(hexc("#B5764A"), (0.8 if y % 6 == 5 else 1.0) * (1.1 - 0.015 * y)) if (x * 11 + y * 5) % 23 > 2 else hexc("#7E9470"))
            s.px(x, 16 + y, shade(hexc("#EDEDE6"), 0.86 if y % 5 == 4 else 1.02))
            s.px(16 + x, 16 + y, shade(hexc("#2F5F93"), 0.88 if y % 5 == 4 else 1.02))
            s.px(32 + x, 16 + y, shade(hexc("#D9C08A"), 1.15 if (x + y) % 5 < 2 else 0.86))
            s.px(48 + x, 16 + y, hexc(("#C8302C", "#F7F4EC", "#2E8B57")[min(2, x // 6)]))
    for y in range(32, 64):
        for x in range(64):
            s.px(x, y, hexc("#CDBB8E"))
    s.save(K)

    def signs(d):  # four times as large as the texture
        # the lectern: a map with its dots, some lines
        d.rectangle((0, 0, 255, 191), fill="#F3EEDC")
        d.rectangle((0, 0, 255, 30), fill="#7A3B2E")
        middle(d, (0, 0, 256, 31), "CHI C'È CCÀ", BOLD, 22, "#F7F0D8")
        d.polygon([(12, 150), (30, 90), (62, 60), (110, 52), (136, 84), (122, 130), (84, 168), (34, 176)], fill="#C9D8A8", outline="#5E7A4A")
        for x, y in ((40, 120), (70, 90), (104, 74), (96, 124)):
            d.ellipse((x - 6, y - 6, x + 6, y + 6), fill="#B5322A")
        d.line([(40, 120), (70, 90), (104, 74), (96, 124)], fill="#B5322A", width=3)
        for k in range(9):
            d.rectangle((150, 46 + 15 * k, 240 - 13 * (k % 3), 51 + 15 * k), fill="#6B6458")
        # the panels of a museum: a story, photographs, a map
        d.rectangle((256, 0, 383, 255), fill="#23405C")
        middle(d, (256, 10, 384, 50), "A STORIA", BOLD, 24, "#F2D98A")
        for k in range(14):
            d.rectangle((272, 66 + 13 * k, 368 - 12 * (k * 5 % 4), 70 + 13 * k), fill="#DCE4EA")
        d.rectangle((384, 0, 511, 255), fill="#E9E1CB")
        for k, y in enumerate((14, 96, 178)):
            d.rectangle((400, y, 496, y + 66), fill="#4A4540")
            d.rectangle((404, y + 4, 492, y + 62), fill=("#B9AE97", "#A79C86", "#C4B9A2")[k])
            d.polygon([(410, y + 60), (430, y + 24 + 6 * k), (452, y + 44), (470, y + 16), (490, y + 60)], fill="#7D7362")
            d.ellipse((474, y + 8, 486, y + 20), fill="#EDE6D2")
        d.rectangle((256, 256, 383, 511), fill="#CFE0E6")
        d.polygon([(270, 300), (330, 280), (372, 320), (360, 420), (310, 470), (276, 400)], fill="#E8DDB5", outline="#8A7A4A")
        d.line([(256, 360), (300, 372), (340, 350), (383, 380)], fill="#B5322A", width=4)
        middle(d, (256, 474, 384, 510), "A CARTA", BOLD, 22, "#23405C")
        # the arch of a race, twice as long as it is high
        d.rectangle((0, 192, 255, 255), fill="#C8302C")
        middle(d, (0, 192, 256, 256), "PARTENZA", BOLD, 44, "#F7F4EC")
        d.rectangle((0, 256, 255, 319), fill="#2E5FA0")
        middle(d, (0, 256, 256, 320), "ARRIVU", BOLD, 48, "#F7F4EC")
        # garlic, busiate, cannoli
        d.rectangle((0, 320, 255, 383), fill="#F2E24A")
        middle(d, (0, 320, 256, 384), "AGGHIA RUSSA", BOLD, 32, "#7A2B3A")
        d.rectangle((0, 384, 255, 447), fill="#F3EEDC")
        middle(d, (0, 384, 256, 448), "CANNOLI ×2 MANU", BOLD, 26, "#7A3B2E")
        d.rectangle((0, 448, 255, 511), fill="#2B2D33")
        middle(d, (0, 448, 256, 512), "TORNI DUMANI", BOLD, 32, "#F2C53A")
        # the four pictures of who sings a story in the street
        d.rectangle((384, 256, 511, 511), fill="#F2E6C4")
        for k in range(4):
            x, y = 390 + 60 * (k % 2), 264 + 122 * (k // 2)
            d.rectangle((x, y, x + 54, y + 112), fill=("#7FB2D0", "#E3A24A", "#9BC48A", "#D98A7A")[k], outline="#5A2B22", width=3)
            d.ellipse((x + 18, y + 26, x + 36, y + 46), fill="#E9B48E")
            d.polygon([(x + 12, y + 104), (x + 27, y + 48), (x + 42, y + 104)], fill=("#7A2B3A", "#2E5FA0", "#7A4B2A", "#3A3A44")[k])
    board(S, signs, 9985, 0.03, "#8A6238", size=(128, 128))


# ---------------------------------------------------------------- the visits

def lectern():
    p = Piece("leggio_visita", W, S)
    for k, x in enumerate((3, 11.4)):
        p.box("piede_%d" % k, (x, 0, 7), (x + 1.6, 12, 9), OAK, SIDES)
    p.box("traversa", (3, 4, 7.4), (13, 5.2, 8.6), OAK, "north south up down")
    p.box("tavola", (0.6, 11.4, 2.6), (15.4, 12.4, 13), OAK, ALL, {"up": R(S, 64, 48, 0, 0)}, turn=("x", -22.5, (8, 12, 8)))
    p.write()


def case(name, inside, *sheets):
    """A show-case: a plinth of dark wood, the glass with its corners, a small lamp, something on velvet."""
    p = Piece(name, G, W, *sheets)
    p.box("zoccolo", (1, 0, 1), (15, 1.4, 15), DARK, SIDES + " up")
    p.box("mobile", (1.6, 1.4, 1.6), (14.4, 13, 14.4), OAK, SIDES)
    p.box("cartellino", (4, 9.6, 1.2), (12, 11.6, 1.6), PAPER, "north up")
    p.box("bordo", (1, 13, 1), (15, 14.2, 15), DARK, ALL, {"up": VELVET})
    for k, (x, z) in enumerate(((1, 1), (14.4, 1), (1, 14.4), (14.4, 14.4))):
        p.box("angolo_%d" % k, (x, 14.2, z), (x + 0.6, 28, z + 0.6), DARK, SIDES)
    p.box("coperchio", (1, 28, 1), (15, 29.2, 15), DARK, ALL)
    p.box("luce", (4, 27.6, 4), (12, 28, 12), WHITE, "down north south east west")
    inside(p)
    p.write()


def amphora(p, x, z, y, high=9.0, clay=TERRA):
    tondo(p, "corpo", x, z, 2.3, y + 2, y + high * 0.72, clay, None)
    tondo(p, "punta", x, z, 1.2, y, y + 2, clay, None)
    tondo(p, "collo", x, z, 0.9, y + high * 0.72, y + high, clay, None)
    p.box("bocca", (x - 1.3, y + high, z - 1.3), (x + 1.3, y + high + 0.7, z + 1.3), clay, ALL)
    for k, d in enumerate((-2.2, 1.5)):
        p.box("ansa_%d" % k, (x + d, y + high * 0.6, z - 0.4), (x + d + 0.7, y + high * 0.95, z + 0.4), clay, ALL)


def cases():
    def pot(p):
        p.box("trespolo", (5.4, 14.2, 5.4), (10.6, 15.2, 10.6), IRON, ALL)
        amphora(p, 8, 8, 15)

    def keys(p):
        p.box("cuscino", (3, 14.2, 3), (13, 15.6, 13), RED, ALL)
        p.box("anello_a", (5, 15.7, 5), (11, 16.3, 5.8), IRON, ALL)
        p.box("anello_b", (5, 15.7, 9.2), (11, 16.3, 10), IRON, ALL)
        p.box("anello_c", (5, 15.7, 5), (5.8, 16.3, 10), IRON, ALL)
        p.box("anello_d", (10.2, 15.7, 5), (11, 16.3, 10), IRON, ALL)
        for k in range(4):
            p.box("chiave_%d" % k, (5.6 + 1.4 * k, 15.8, 9.6), (6.2 + 1.4 * k, 16.4, 13), IRON, ALL, turn=("y", (-22.5, -12, 12, 22.5)[k], (6 + 1.4 * k, 16, 9.6)))
            p.box("pettine_%d" % k, (5.6 + 1.4 * k, 15.8, 12.2), (7 + 1.4 * k, 16.4, 13), IRON, ALL, turn=("y", (-22.5, -12, 12, 22.5)[k], (6 + 1.4 * k, 16, 9.6)))
        p.box("lucchetto", (6, 16, 3.4), (10, 20, 5), IRON, ALL)

    def tower(p):
        p.box("scoglio", (3, 14.2, 3), (13, 15.4, 13), STONE, ALL)
        p.box("mura", (4, 15.4, 6.6), (12.6, 18, 12.4), STONE, ALL)
        tondo(p, "torre", 7, 6.6, 2.5, 15.4, 24.4, STONE, None)
        p.box("cima", (5.2, 24.4, 4.8), (8.8, 25, 8.4), STONE, ALL)
        p.box("torretta", (6.2, 25, 6), (7.8, 27.2, 7.6), STONE, ALL)
        for k in range(3):
            p.box("finestra_%d" % k, (6.6, 17.4 + 2.4 * k, 4), (7.4, 18.8 + 2.4 * k, 4.2), DARK, "north")

    def register(p):
        p.box("leggio", (3.4, 14.2, 4), (12.6, 16.4, 12), OAK, ALL)
        p.box("copertina", (3.2, 16.4, 3.6), (12.8, 17, 11.4), VELVET, ALL, turn=("x", -12, (8, 16.4, 11)))
        for k, x in enumerate((3.6, 8.1)):
            p.box("pagina_%d" % k, (x, 17, 4), (x + 4.3, 17.7, 11), PAPER, ALL, turn=("x", -12, (8, 16.4, 11)))
        for k in range(5):
            p.box("riga_%d" % k, (4.2, 17.71, 5 + 1.1 * k), (7.4, 17.74, 5.4 + 1.1 * k), DARK, "up", turn=("x", -12, (8, 16.4, 11)))
        p.box("penna", (9, 18, 6), (9.4, 18.4, 11), WHITE, ALL, turn=("y", 22.5, (9, 18, 8)))

    def coral(p):
        for k, (x, z, high, lean) in enumerate(((8, 8, 9, 0), (6.4, 8.6, 6, 22.5), (9.8, 7.4, 6.4, -22.5), (7.4, 6.6, 4.6, 12), (9, 9.6, 5, -12))):
            p.box("ramo_%d" % k, (x - 0.5, 14.6, z - 0.5), (x + 0.5, 14.6 + high, z + 0.5), CORAL, ALL, turn=("z", lean, (x, 14.6, z)))
            p.box("rametto_%d" % k, (x - 0.35, 16.4 + high * 0.3, z - 0.35), (x + 0.35, 14.4 + high * 0.9, z + 0.35), CORAL, ALL, turn=("x", lean + 22.5, (x, 16 + high * 0.3, z)))
        p.box("base", (6, 14.2, 6), (10, 15, 10), BRASS, ALL)

    def chasuble(p):
        p.box("gruccia", (4.4, 25.6, 7.8), (11.6, 26.2, 8.4), OAK, ALL)
        p.box("pianeta", (3.6, 14.8, 7.2), (12.4, 25.6, 9), WHITE, ALL)
        p.box("croce_v", (7.2, 15.2, 6.9), (8.8, 25.2, 7.2), BRASS, "north up down east west")
        p.box("croce_o", (5, 20.4, 6.9), (11, 21.8, 7.2), BRASS, "north up down east west")
        p.box("orlo", (3.6, 14.8, 6.9), (12.4, 15.6, 7.2), BRASS, "north up")

    def pottery(p):
        for k, (x, z, r, high, c) in enumerate(((5, 6, 1.8, 6, BLUE), (10.6, 6.6, 2.2, 3.4, GREEN), (8, 10.6, 2.4, 8, YELLOW))):
            tondo(p, "vaso_%d" % k, x, z, r, 14.2, 14.2 + high, (c, WHITE), None)
            p.box("bocca_%d" % k, (x - r * 0.7, 14.2 + high, z - r * 0.7), (x + r * 0.7, 14.9 + high, z + r * 0.7), c, ALL)

    def shells(p):
        p.box("sabbia", (2, 14.2, 2), (14, 15, 14), STONE, "up north south east west")
        for k, (x, z, c) in enumerate(((4.4, 5, WHITE), (8, 4.4, CORAL), (11.4, 6, YELLOW), (5.4, 10, BLUE), (9.6, 10.6, WHITE), (12, 11, TERRA))):
            tondo(p, "conchiglia_%d" % k, x, z, 1.3, 15, 16.2, c, None)
            p.box("spira_%d" % k, (x - 0.6, 16.2, z - 0.6), (x + 0.6, 17, z + 0.6), c, ALL)
    for name, inside in (("vetrina_anfora", pot), ("vetrina_chiavi", keys), ("vetrina_torre", tower), ("vetrina_registro", register), ("vetrina_corallo", coral), ("vetrina_pianeta", chasuble), ("vetrina_vasi", pottery),
                         ("vetrina_conchiglie", shells)):
        case(name, inside)


def panels():
    for name, region in (("pannello_storia", R(S, 64, 0, 96, 64)), ("pannello_foto", R(S, 96, 0, 128, 64)), ("pannello_carta", R(S, 64, 64, 96, 128))):
        p = Piece(name, S, G)
        p.box("piede_1", (1, 0, 5), (2, 1, 11), DARK, ALL)
        p.box("piede_2", (14, 0, 5), (15, 1, 11), DARK, ALL)
        p.box("montante_1", (1.2, 1, 7.6), (1.8, 31, 8.4), STEEL, SIDES + " up")
        p.box("montante_2", (14.2, 1, 7.6), (14.8, 31, 8.4), STEEL, SIDES + " up")
        p.box("tavola", (1.8, 3, 7.7), (14.2, 30, 8.3), region, ALL, {"south": STEEL, "up": STEEL, "down": STEEL, "east": STEEL, "west": STEEL})
        p.write()


def rope():
    p = Piece("cordone_museo", G)
    for k, x in enumerate((2, 30)):
        tondo(p, "piede_%d" % k, x, 8, 2, 0, 0.8, BRASS, None)
        p.box("asta_%d" % k, (x - 0.5, 0.8, 7.5), (x + 0.5, 13, 8.5), BRASS, SIDES)
        p.box("pomo_%d" % k, (x - 1, 13, 7), (x + 1, 15, 9), BRASS, ALL)
    for k in range(7):  # it hangs
        x = 2.5 + 27 / 7 * k
        low = 11.6 - 3.6 * math.sin(math.pi * (k + 0.5) / 7)
        p.box("corda_%d" % k, (x, low, 7.4), (x + 27 / 7 + 0.3, low + 1.2, 8.6), ROPE, ALL, turn=("z", (-22.5, -12, -5, 0, 5, 12, 22.5)[k], (x + 2, low + 0.6, 8)))
    p.write()


def cell_door():
    p = Piece("porta_cella", W, G)
    p.box("stipite_1", (0, 0, 7), (1.6, 32, 10), STONE, SIDES + " up")
    p.box("stipite_2", (14.4, 0, 7), (16, 32, 10), STONE, SIDES + " up")
    p.box("architrave", (1.6, 30, 7), (14.4, 32, 10), STONE, "north south up down")
    p.box("anta", (1.6, 0, 7.8), (14.4, 30, 9.4), OAK, ALL)
    for k, y in enumerate((4, 14, 25)):
        p.box("banda_%d" % k, (1.6, y, 7.4), (14.4, y + 1.6, 7.8), IRON, "north up down")
        for j in range(4):
            p.box("chiodo_%d_%d" % (k, j), (3 + 3 * j, y + 0.4, 7.1), (3.8 + 3 * j, y + 1.2, 7.4), STEEL, ALL)
    p.box("spioncino", (5, 19, 7.3), (11, 23.4, 7.8), DARK, "north up down east west")
    for k in range(3):
        p.box("sbarra_%d" % k, (6 + 1.8 * k, 19, 7.0), (6.5 + 1.8 * k, 23.4, 7.3), IRON, ALL)
    p.box("catenaccio", (9, 11, 6.8), (15, 12.4, 7.6), IRON, ALL)
    p.box("lucchetto", (10, 8.2, 6.4), (13, 11, 7.6), IRON, ALL)
    p.write()


# ---------------------------------------------------------------- on the bottom of the sea

def lying_amphora(p, name, x, z, y, long_, turn):
    a = ("y", turn, (x, y, z))
    p.box(name + "_corpo", (x - long_ * 0.35, y - 1.6, z - 1.6), (x + long_ * 0.3, y + 1.6, z + 1.6), CLAY, ALL, turn=a)
    p.box(name + "_corpo2", (x - long_ * 0.3, y - 1.2, z - 2), (x + long_ * 0.25, y + 1.2, z + 2), CLAY, ALL, turn=a)
    p.box(name + "_punta", (x - long_ * 0.5, y - 0.7, z - 0.7), (x - long_ * 0.35, y + 0.7, z + 0.7), CLAY, ALL, turn=a)
    p.box(name + "_collo", (x + long_ * 0.3, y - 0.8, z - 0.8), (x + long_ * 0.5, y + 0.8, z + 0.8), CLAY, ALL, turn=a)
    p.box(name + "_ansa1", (x + long_ * 0.2, y - 0.3, z - 2.3), (x + long_ * 0.44, y + 0.3, z - 1.7), CLAY, ALL, turn=a)
    p.box(name + "_ansa2", (x + long_ * 0.2, y - 0.3, z + 1.7), (x + long_ * 0.44, y + 0.3, z + 2.3), CLAY, ALL, turn=a)


def seabed():
    p = Piece("anfora_fondale", K)
    p.box("sabbia", (1, 0, 2), (15, 1.2, 14), SAND, SIDES + " up")
    p.box("sabbia_2", (4, 1.2, 5), (12, 2, 12), SAND, SIDES + " up")
    lying_amphora(p, "a", 8, 8, 2.6, 12, 22.5)
    p.box("alga_1", (12.4, 1, 3), (12.7, 7, 5), WEED, SIDES)
    p.box("alga_2", (3, 1, 11.6), (3.3, 6, 13), WEED, SIDES)
    p.write()
    p = Piece("anfore_fondale", K)
    p.box("sabbia", (0, 0, 0.6), (16, 1, 15.4), SAND, SIDES + " up")
    for k, (x, z, y, turn) in enumerate(((5, 4, 2.4, 12), (9, 8, 2.4, -22.5), (6, 12, 2.4, 0), (8, 8.6, 5.4, 40), (6.4, 6, 5.2, -12))):
        lying_amphora(p, "a%d" % k, x, z, y, 11, turn)
    p.box("coccio_1", (13, 1, 2), (15, 1.8, 4), CLAY, ALL, turn=("y", 30, (14, 1, 3)))
    p.box("coccio_2", (12.4, 1, 12), (14, 1.8, 14), CLAY, ALL, turn=("y", -18, (13, 1, 13)))
    p.box("alga", (14.4, 1, 7), (14.7, 8, 9.4), WEED, SIDES)
    p.write()
    p = Piece("relitto_costole", K)  # three blocks long, two high: the keel, the ribs worn at their ends, some planks still on
    p.box("sabbia_1", (0, 0, 0), (24, 1.4, 16), SAND, SIDES + " up")
    p.box("sabbia_2", (24, 0, 0), (48, 1.4, 16), SAND, SIDES + " up")
    p.box("chiglia_1", (0, 1.4, 6.6), (24, 3.6, 9.4), OLD, ALL)
    p.box("chiglia_2", (24, 1.4, 6.6), (47, 3.6, 9.4), OLD, ALL)
    for k in range(8):
        x = 2 + 5.8 * k
        high = (10, 15, 19, 21, 20, 17, 13, 8)[k]
        for j, (z, lean) in enumerate(((3.6, 22.5), (11, -22.5))):
            p.box("costola_%d_%d" % (k, j), (x, 2, z), (x + 1.8, high - (3 if (k + j) % 3 == 0 else 0), z + 1.8), OLD, ALL, turn=("x", lean if j else lean, (x, 2, z + 0.9)))
    for k, (x0, x1, y) in enumerate(((3, 20, 5), (22, 40, 5.4), (8, 28, 9))):
        p.box("tavola_%d" % k, (x0, y, 12.4), (x1, y + 2.4, 13.4), OLD, ALL, turn=("x", -22.5, (x0, 2, 12)))
    for k, x in enumerate((5, 19, 33, 44)):
        p.box("alga_%d" % k, (x, 1.4, 2 + 3 * (k % 2)), (x + 0.3, 8 + 2 * (k % 3), 4 + 3 * (k % 2)), WEED, SIDES)
    lying_amphora(p, "a", 14, 9, 4.4, 10, 30)
    lying_amphora(p, "b", 31, 7, 4.4, 10, -22.5)
    p.write()


# ---------------------------------------------------------------- the feasts

def bonfire():
    """The wood of the great fire, two blocks by two and nearly two high: bundles of cuttings, logs that lean on each other, an old chair on top."""
    p = Piece("catasta_falo", W)
    for k in range(4):
        y = 3.4 * k
        for j in range(2):
            z = 4 + 18 * j - 0.8 * k * (1 if j else -1) - 16
            x = 4 + 18 * j - 0.8 * k * (1 if j else -1)
            if k % 2 == 0:
                p.box("tronco_%d_%d" % (k, j), (1 + k, y, z), (31 - k, y + 3.4, z + 3.4), BARK, ALL, {"east": CUT, "west": CUT})
            else:
                p.box("tronco_%d_%d" % (k, j), (x, y, -15 + k), (x + 3.4, y + 3.4, 15 - k), BARK, ALL, {"north": CUT, "south": CUT})
    for k in range(8):
        a = math.tau * k / 8
        x, z = 16 + 8.4 * math.cos(a), 8.4 * math.sin(a)
        p.box("palo_%d" % k, (x - 1, 2, z - 1), (x + 1, 27, z + 1), BARK if k % 2 else OAK, ALL, turn=("z" if k % 4 in (0, 1) else "x", (22.5 if math.cos(a) > 0 else -22.5) if k % 4 in (0, 1) else (-22.5 if math.sin(a) > 0 else 22.5), (x, 2, z)))
    p.box("fascine_1", (9, 0.5, -7), (23, 12, 7), STALK, SIDES + " up")
    p.box("fascine_2", (11, 12, -5), (21, 18, 5), LEAF, SIDES + " up")
    p.box("sedile", (12.6, 19, -3), (19.4, 20, 3.4), REED, ALL, turn=("z", 12, (16, 19, 0)))
    p.box("schienale", (12.6, 20, 2.4), (19.4, 28, 3.4), OAK, ALL, turn=("z", 12, (16, 19, 0)))
    p.write()


def bales():
    p = Piece("balla_paglia", W)
    p.box("balla", (0, 0, 1), (16, 9, 15), STRAW, ALL)
    for k, x in enumerate((4, 11)):
        p.box("spago_%d" % k, (x, 0, 0.9), (x + 0.6, 9.1, 15.1), REED, "north south up")
    p.box("balla_2", (1.6, 9, 3), (14.6, 16, 13.6), STRAW, ALL, turn=("y", 8, (8, 9, 8)))
    p.write()


def loaf(p, name, x, y, z, w, h, d=1.2, c=None):
    p.box(name, (x, y, z), (x + w, y + h, z + d), c or BREAD, ALL)


def altar():
    """The altar of bread of Saint Joseph, three blocks wide and three high: a hut of reeds and myrtle, oranges and lemons, breads in the shape of everything, three white steps."""
    p = Piece("altare_pani", W, B, G)
    for k, x in enumerate((0.4, 44.8)):
        p.box("palo_%d" % k, (x, 0, 12), (x + 2.8, 46, 15), REED, SIDES + " up")
        p.box("mirto_%d" % k, (x - 0.4, 6, 11.6), (x + 3.2, 44, 12), LEAF, "north east west")
    p.box("fondo", (3, 0, 15), (45, 46, 15.6), LEAF, "north south up")
    p.box("telo", (6, 14, 14.4), (42, 42, 15), CLOTH, "north up east west")
    p.box("arco_1", (3, 41, 11), (45, 44, 15), LEAF, ALL)
    p.box("arco_2", (12, 44, 11.4), (36, 47, 14.6), LEAF, ALL)
    for k in range(3):  # three steps, each with its lace
        p.box("gradino_%d" % k, (4 + 3.4 * k, 6 * k, 4 + 3.2 * k), (44 - 3.4 * k, 6 * k + 6, 14.4), CLOTH, "north up east west")
        p.box("pizzo_%d" % k, (4 + 3.4 * k, 6 * k + 2.6, 3.7 + 3.2 * k), (44 - 3.4 * k, 6 * k + 6, 4 + 3.2 * k), LACE, "north")
    # the great breads: a staff, a sun, a cross, a ring; the small ones all along the arch
    p.box("bastone", (16, 19, 13.4), (17.6, 36, 14.4), BREAD, ALL)
    p.box("bastone_manico", (16, 36, 13.4), (20.6, 37.6, 14.4), BREAD, ALL)
    tondo_flat(p, "sole", 24, 31, 4.2, 13.2, 14.4)
    for k in range(8):
        a = math.tau * k / 8
        loaf(p, "raggio_%d" % k, 24 + 5.6 * math.cos(a) - 0.8, 31 + 5.6 * math.sin(a) - 0.8, 13.4, 1.6, 1.6, 0.9, CRUST)
    p.box("croce_v", (31, 21, 13.4), (32.8, 34, 14.4), BREAD, ALL)
    p.box("croce_o", (28.2, 28.6, 13.4), (35.6, 30.4, 14.4), BREAD, ALL)
    for k in range(9):
        x = 5 + 4.4 * k
        p.box("frutto_%d" % k, (x, 39.4, 10), (x + 2.2, 41.6, 12), ORANGE if k % 2 else LEMON, ALL)
    for k, (x, y, c) in enumerate(((7, 24, CRUST), (10.4, 30, BREAD), (7.4, 35, BREAD), (37.6, 24, BREAD), (40, 30, CRUST), (37.4, 35.4, BREAD))):
        loaf(p, "cucciddatu_%d" % k, x, y, 13.6, 3, 2.4, 0.9, c)
        p.box("buco_%d" % k, (x + 1, y + 0.8, 13.5), (x + 2, y + 1.6, 13.6), CLOTH, "north")
    # on the steps: what the poor were given, wine, fennel, a basin with its towel, the lamps
    for k, x in enumerate((9, 14.4, 33.4, 38)):
        tondo(p, "pane_%d" % k, x, 7, 1.7, 6, 8, BREAD, (B, 0, 0))
    for k, x in enumerate((18, 30)):
        p.box("bottiglia_%d" % k, (x - 0.8, 12, 9), (x + 0.8, 16, 10.6), GREEN, ALL)
        p.box("collo_%d" % k, (x - 0.35, 16, 9.45), (x + 0.35, 18, 10.15), GREEN, ALL)
    p.box("bacile", (21.6, 12, 8), (26.4, 13.4, 11), STEEL, ALL)
    p.box("finocchi", (23, 6, 5), (27, 8.6, 7.6), LEAF, ALL)
    for k, x in enumerate((20.6, 27.4)):
        p.box("lume_%d" % k, (x - 0.5, 18, 11.4), (x + 0.5, 20.6, 12.4), RED, ALL)
    p.write()


def tondo_flat(p, name, cx, cy, r, z0, z1):
    """A disc standing up, seen from the north."""
    t = r * math.tan(math.radians(22.5))
    for k, (dx, dy, turn) in enumerate(((r, t, 0), (t, r, 0), (r, t, 45), (t, r, 45))):
        low = 0.02 if turn else 0
        p.box(name + "_%d" % k, (cx - dx, cy - dy, z0 + low), (cx + dx, cy + dy, z1 - low), BREAD, ALL, turn=("z", turn, (cx, cy, z0)) if turn else None)


def garlic():
    p = Piece("cassa_aglio", W, S)
    for k, y in enumerate((0.4, 3.4, 6.4)):
        for j, z in enumerate((1, 14)):
            p.box("asse_%d_%d" % (k, j), (0.6, y, z), (15.4, y + 2.4, z + 1), PINE, ALL)
        for j, x in enumerate((0.6, 14.4)):
            p.box("fianco_%d_%d" % (k, j), (x, y, 2), (x + 1, y + 2.4, 14), PINE, ALL)
    p.box("fondo", (1.6, 0.4, 2), (14.4, 1, 14), PINE, "up down")
    p.box("teste", (1.6, 1, 2), (14.4, 8.4, 14), GARLIC, "up")
    for k in range(5):
        p.box("testa_%d" % k, (2.4 + 2.5 * k, 8, 3 + 2 * (k % 3)), (4.8 + 2.5 * k, 10, 5.4 + 2 * (k % 3)), GARLIC, ALL, turn=("y", 20 * (k % 3) - 20, (3.6 + 2.5 * k, 8, 4.4 + 2 * (k % 3))))
        p.box("gambo_%d" % k, (3.2 + 2.5 * k, 8.8, 5.4 + 2 * (k % 3)), (3.8 + 2.5 * k, 9.4, 12), STALK, ALL)
    p.box("cartello", (3, 1.6, 0.6), (13, 5.6, 1), R(S, 0, 80, 64, 96), "north up down east west")
    p.write()
    p = Piece("mucchio_aglio", W)
    p.box("base", (1, 0, 1), (15, 3.4, 15), GARLIC, SIDES + " up")
    p.box("mezzo", (3, 3.4, 3), (13.4, 6.6, 12.6), GARLIC, SIDES + " up", turn=("y", 12, (8, 3, 8)))
    p.box("cima", (5.4, 6.6, 5), (11, 9, 10.4), GARLIC, SIDES + " up", turn=("y", 30, (8, 6, 8)))
    for k in range(7):
        a = math.tau * k / 7
        x, z = 8 + 5 * math.cos(a), 8 + 5 * math.sin(a)
        p.box("gambi_%d" % k, (x - 0.4, 2.6, z - 3), (x + 0.4, 3.6, z + 3), STALK, ALL, turn=("y", 22.5 if k % 2 else -22.5, (x, 3, z)))
    p.write()


def pasta():
    p = Piece("tavola_busiate", W, B)
    for k, (x, z) in enumerate(((1, 2), (29.4, 2), (1, 12.4), (29.4, 12.4))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.6, 12, z + 1.6), OAK, SIDES)
    p.box("piano_1", (0, 12, 1), (16, 13.4, 15), PINE, "up down north south west")
    p.box("piano_2", (16, 12, 1), (32, 13.4, 15), PINE, "up down north south east")
    p.box("farina", (2, 13.4, 3), (10, 13.7, 12), FLOUR, "up north south east west")
    tondo(p, "impasto", 6, 7.4, 2.6, 13.6, 16, FLOUR, LID)
    p.box("strofinaccio", (13, 13.4, 2.4), (30.6, 13.7, 13.6), CLOTH, "up north south east west")
    for k in range(6):
        p.box("fila_%d" % k, (14 + 2.7 * k, 13.7, 3.2), (16 + 2.7 * k, 14.5, 12.8), PASTA, ALL)
    p.box("ferretto", (3, 13.7, 13), (12, 14.1, 13.4), CUT, ALL)
    p.box("matterello", (2, 13.4, 1.6), (11, 14.8, 2.8), OAK, ALL, turn=("y", -8, (6, 14, 2)))
    p.write()
    p = Piece("vassoio_cannoli", W, B, S)
    p.box("tavolino", (1, 10, 2), (15, 11.4, 14), OAK, ALL)
    for k, (x, z) in enumerate(((1.6, 2.6), (13.2, 2.6), (1.6, 12.2), (13.2, 12.2))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.2, 10, z + 1.2), OAK, SIDES)
    p.box("carta", (2, 11.4, 3), (14, 11.6, 13), LACE, "up")
    for k in range(3):
        z = 4 + 3.2 * k
        p.box("cannolo_%d" % k, (3, 11.7, z), (13, 14, z + 2.4), SHELL, "up down north south")
        for j, x in enumerate((2.2, 12.6)):
            p.box("ricotta_%d_%d" % (k, j), (x, 11.9, z + 0.2), (x + 1.2, 13.8, z + 2.2), RICOTTA, ALL)
            p.box("ciliegia_%d_%d" % (k, j), (x + 0.1, 13.2, z + 0.8), (x + 0.9, 14.2, z + 1.6), FRUIT, ALL)
    p.box("cannolo_sopra", (3.4, 14, 5.6), (12.6, 16.4, 8.2), SHELL, "up down north south")
    p.box("ricotta_s1", (2.6, 14.2, 5.8), (3.8, 16.2, 8), RICOTTA, ALL)
    p.box("ricotta_s2", (12.2, 14.2, 5.8), (13.4, 16.2, 8), RICOTTA, ALL)
    p.box("cartello", (4, 3.6, 1.6), (12, 7.6, 2), R(S, 0, 96, 64, 112), "north up down east west")
    p.write()


def cart(p):
    """The bed of a float: a skirt of coloured paper, wheels one hardly sees. Three blocks wide, two deep."""
    for k in range(3):
        p.box("pianale_%d" % k, (16 * k, 5, -15), (16 * k + 16, 7, 15), PINE, "up down" + (" west" if k == 0 else " east" if k == 2 else ""))
    p.box("gonna_n", (0, 1, -15.6), (48, 5.6, -15), R(C, 32, 48, 64, 64), "north up down east west")
    p.box("gonna_s", (0, 1, 15), (48, 5.6, 15.6), R(C, 32, 48, 64, 64), "south up down east west")
    p.box("gonna_e", (47.4, 1, -15), (48, 5.6, 15), SUNNY, "east")
    p.box("gonna_o", (0, 1, -15), (0.6, 5.6, 15), SUNNY, "west")
    for k, (x, z) in enumerate(((6, -13), (38, -13), (6, 9), (38, 9))):
        p.box("ruota_%d" % k, (x, 0, z), (x + 4, 4, z + 4), INK, ALL)


def floats():
    p = Piece("carro_polpo", C, W)
    cart(p)
    p.box("testa", (13, 16, -8), (35, 38, 12), PINK, ALL)
    p.box("testa_su", (15, 38, -6), (33, 42, 10), PINK, ALL)
    p.box("cappello_banda", (16, 41, -5), (32, 43.4, 9), SILVER, ALL)
    p.box("cappello", (14.4, 43.4, -6.6), (33.6, 48, 10.6), SILVER, ALL)
    for k, x in enumerate((17, 26)):
        p.box("occhio_%d" % k, (x, 24, -9), (x + 5, 31, -8), SILVER, ALL)
        p.box("pupilla_%d" % k, (x + 1.6, 25, -9.4), (x + 4, 28.4, -9), INK, ALL)
    p.box("bocca", (20, 18.6, -8.8), (28, 20.6, -8), INK, ALL)
    p.box("baffo", (18, 21, -9), (30, 22.4, -8), INK, ALL)
    for k in range(8):  # eight arms, each with something in its hand
        side = -1 if k < 4 else 1
        x = 13 - 3 * (k % 4) if side < 0 else 33 + 3 * (k % 4) - 1
        z = -11 + 6.4 * (k % 4)
        p.box("braccio_%d" % k, (x, 8, z), (x + 3.4, 21, z + 3.4), PINK, ALL, turn=("z", 22.5 * (1 if side < 0 else -1), (x + 1.7, 14, z + 1.7)))
        p.box("ventosa_%d" % k, (x + 0.8, 9, z - 0.4), (x + 2.6, 18, z), SILVER, "north", turn=("z", 22.5 * (1 if side < 0 else -1), (x + 1.7, 14, z + 1.7)))
        tip = max(1, min(43, x + (-4 if side < 0 else 4)))
        p.box("mano_%d" % k, (tip, 20, z), (tip + 4, 24, z + 4), (SUNNY, SKY, MINT, STARS)[k % 4], ALL)
    p.write()
    p = Piece("carro_impiegato", C, S, W)
    cart(p)
    p.box("scrivania", (5, 7, -13), (43, 18, -4), CHECK, ALL, {"up": SKY})
    p.box("giacca", (12, 16, 0), (36, 28, 12), INK, ALL)
    p.box("camicia", (20, 17, -0.6), (28, 28, 0), SILVER, "north up")
    p.box("cravatta", (22.6, 17, -1), (25.4, 27.6, -0.6), PINK, ALL)
    p.box("testa", (14, 28, -2), (34, 46, 12), SKIN, ALL, {"north": FACE})
    p.box("capelli", (13.6, 43, -1.4), (34.4, 47.4, 12.6), INK, ALL)
    p.box("naso", (22.4, 33.4, -4.6), (25.6, 38.4, -2), SKIN, ALL)
    p.box("orecchio_1", (12.4, 34, 3), (14, 39, 7), SKIN, ALL)
    p.box("orecchio_2", (34, 34, 3), (35.6, 39, 7), SKIN, ALL)
    p.box("braccio_1", (7, 19, -9), (13, 24, 6), INK, ALL)
    p.box("braccio_2", (35, 19, -9), (41, 24, 6), INK, ALL)
    p.box("mano_1", (7.4, 18.6, -13), (12.6, 23, -9), SKIN, ALL)
    p.box("timbro", (35.6, 18, -13.4), (40.4, 21, -9), OAK, ALL)
    p.box("timbro_manico", (37, 21, -12.4), (39, 27, -10.4), OAK, ALL)
    p.box("cartello", (15, 18, -12), (33, 26, -11), R(S, 0, 112, 64, 128), ALL)
    for k in range(5):
        p.box("pratiche_%d" % k, (43 - 0.4 * k - 6, 18 + 2.4 * k, -4), (47 - 0.4 * k, 20.4 + 2.4 * k, 5), SILVER if k % 2 else SUNNY, ALL)
    p.write()


def arch():
    for name, y0, colour in (("arco_partenza", 48, RED), ("arco_arrivo", 64, BLUE)):
        p = Piece(name, S, G)
        for k, x in enumerate((0, 73)):
            for j in range(3):
                p.box("gamba_%d_%d" % (k, j), (x, 18 * j, 5), (x + 7, 18 * j + 18, 12), colour if j % 2 == 0 else WHITE, SIDES + (" up" if j == 2 else ""))
        for j in range(2):
            p.box("trave_%d" % j, (40 * j, 52, 5.4), (40 + 40 * j, 63, 11.6), colour, ALL)
        # who stands before it, on the north, has the higher x on the left
        p.box("scritta_1", (8, 52.6, 5), (40, 62.4, 5.4), half(y0, True), "north")
        p.box("scritta_2", (40, 52.6, 5), (72, 62.4, 5.4), half(y0, False), "north")
        p.box("retro_1", (8, 52.6, 11.6), (40, 62.4, 12), half(y0, False), "south")
        p.box("retro_2", (40, 52.6, 11.6), (72, 62.4, 12), half(y0, True), "south")
        p.write()


def half(y0, right):
    """Half of a writing twice as long as a face may be: the left or the right one, as who reads it sees them."""
    return R(S, 32 if right else 0, y0, 64 if right else 32, y0 + 16)


def boat():
    """A gozzo drawn up on the beach and dressed for the feast: three blocks long, two high."""
    p = Piece("gozzo_festa", K, W, C)
    for k, x in enumerate((8, 36)):
        p.box("ceppo_%d" % k, (x, 0, 3), (x + 4, 2, 13), OAK, ALL)
    p.box("chiglia", (4, 2, 7.2), (44, 3.4, 8.8), STRIPE, ALL)
    for j, (z0, z1) in enumerate(((3.4, 4.6), (11.4, 12.6))):
        p.box("fianco_basso_%d" % j, (6, 3.4, z0), (42, 6.4, z1), STRIPE, ALL)
        p.box("fianco_alto_%d" % j, (4, 6.4, z0 - 1.2 if j == 0 else z0 + 1.2), (44, 10, z1 - 1.2 if j == 0 else z1 + 1.2), HULL, ALL)
        p.box("bordo_%d" % j, (3.4, 10, z0 - 1.5 if j == 0 else z0 + 1.1), (44.6, 11, z1 - 1.1 if j == 0 else z1 + 1.5), STRIPE, ALL)
    p.box("fondo", (6, 3.4, 4.6), (42, 4.4, 11.4), OAK, "up down")
    for j, x in enumerate((2.4, 43)):
        p.box("dritto_%d" % j, (x, 3, 6.8), (x + 2.6, 13.6, 9.2), HULL, ALL)
        for i, (z, turn) in enumerate(((3.6, 22.5), (9.4, -22.5))):
            p.box("punta_%d_%d" % (j, i), (x if j == 0 else x - 1, 6.4, z), (x + 3.6 if j == 0 else x + 2.6, 10.4, z + 3), HULL, ALL)
    for k, x in enumerate((14, 24, 34)):
        p.box("banco_%d" % k, (x, 8, 3.4), (x + 3, 9, 12.6), PINE, ALL)
    p.box("albero", (23.2, 9, 7.2), (24.8, 31.6, 8.8), PINE, SIDES + " up")
    for k in range(9):  # the string of flags from the bow over the mast to the stern
        x = 4 + 4.8 * k
        y = 30 - abs(k - 4) * 4.4
        p.box("bandierina_%d" % k, (x, y - 3, 7.9), (x + 2.6, y, 8.1), (PINK, SKY, SUNNY, MINT)[k % 4], "north south")
    p.box("bandiera", (24.8, 26, 7.9), (31, 30, 8.1), FLAG, "north south")
    p.box("cima", (38, 9, 5), (42, 10.4, 9), ROPES, ALL)
    p.write()


def singer():
    """The board of who sings stories: a pole with its cloth painted in four squares."""
    p = Piece("cartellone_cantastorie", S, W)
    p.box("palo", (15.2, 0, 8), (16.8, 32, 9.6), OAK, SIDES + " up")
    p.box("piede_1", (9, 0, 8), (23, 1.4, 9.6), OAK, ALL)
    p.box("piede_2", (15.2, 0, 3), (16.8, 1.4, 14.6), OAK, ALL)
    p.box("asta", (4, 30, 7), (28, 31, 8), OAK, ALL)
    p.box("telo", (5, 6, 7.2), (27, 30, 7.6), R(S, 96, 64, 128, 128), "north south")
    p.write()


def kites():
    p = Piece("aquiloni", C, W)
    p.box("cesto", (3, 0, 4), (13, 7, 13), REED, SIDES + " up")
    for k, (x, y, c, turn) in enumerate(((5, 10, PINK, 12), (8, 17, SKY, -12), (11, 11, SUNNY, 22.5), (6.4, 22, MINT, 0))):
        p.box("canna_%d" % k, (x - 0.3, 5, 8.4), (x + 0.3, y + 4, 9), REED, SIDES, turn=("z", turn, (x, 5, 8.6)))
        p.box("vela_%d" % k, (x - 3, y, 7.8), (x + 3, y + 6, 8.1), c, "north south up down east west", turn=("z", 45, (x, y + 3, 8)))
        for j in range(2):
            p.box("coda_%d_%d" % (k, j), (x - 0.7, y - 3 - 2.4 * j, 7.8), (x + 0.7, y - 2 - 2.4 * j, 8), c, "north south")
    p.write()


def lantern():
    """A white paper lantern on the ground, with its little flame."""
    p = Piece("lanterna_bianca", G, W)
    p.box("base", (4.4, 0, 4.4), (11.6, 1, 11.6), OAK, ALL)
    p.box("carta", (4.8, 1, 4.8), (11.2, 11, 11.2), WHITE, SIDES)
    for k, (x, z) in enumerate(((4.4, 4.4), (10.8, 4.4), (4.4, 10.8), (10.8, 10.8))):
        p.box("asta_%d" % k, (x, 1, z), (x + 0.8, 11.6, z + 0.8), OAK, SIDES + " up")
    p.box("cera", (7, 1, 7), (9, 3.4, 9), YELLOW, SIDES + " up")
    p.box("fiamma", (7.5, 3.4, 7.5), (8.5, 5.6, 8.5), CORAL, ALL)
    p.box("filo", (7.7, 12.8, 5), (8.3, 13.4, 11), OAK, ALL)
    for k, z in enumerate((5, 10.4)):
        p.box("filo_%d" % k, (7.7, 11, z), (8.3, 12.8, z + 0.6), OAK, SIDES)
    p.write()


def bust():
    """The statue found in the garden of a villa: plaster, a toga, laurels, a gold watch, sunglasses, a pigeon who has said what it thinks. Two blocks wide, three high."""
    p = Piece("statua_boss", G, W, C)
    p.box("plinto_1", (2, 0, -1), (30, 3, 15), STONE, SIDES + " up")
    p.box("plinto_2", (4, 3, 1), (28, 12, 13), STONE, SIDES + " up")
    p.box("targa", (9, 5, 0.6), (23, 10, 1), BRASS, "north up down east west")
    p.box("veste", (8, 12, 3), (24, 31, 12), PAPER, SIDES + " up")
    p.box("piega_1", (7.4, 13, 2.4), (13, 30, 3.4), WHITE, "north east west", turn=("z", 12, (10, 20, 3)))
    p.box("piega_2", (12, 12.6, 2.2), (18, 29, 3.2), WHITE, "north east west", turn=("z", 22.5, (15, 20, 3)))
    p.box("toga", (14, 24, 2), (25, 32, 12.6), WHITE, ALL, turn=("z", 22.5, (20, 28, 7)))
    p.box("petto", (9, 26, 3.4), (23, 32, 11.6), PAPER, SIDES + " up")
    p.box("braccio_giu", (4.6, 17, 5), (8.4, 31, 9.6), PAPER, ALL)
    p.box("mano_giu", (4.8, 14, 5.2), (8.2, 17, 9.4), PAPER, ALL)
    p.box("orologio", (4.3, 17, 4.7), (8.7, 18.8, 9.9), BRASS, SIDES)
    p.box("braccio_su", (23.6, 28, 5), (27.4, 41, 9.6), PAPER, ALL, turn=("z", -22.5, (25, 30, 7)))
    p.box("mano_su", (28.4, 38.6, 5.2), (32, 42.6, 9.4), PAPER, ALL)
    p.box("collo", (13.4, 32, 5), (18.6, 34, 10), PAPER, SIDES)
    p.box("testa", (11.6, 34, 3.4), (20.4, 43.4, 12), PAPER, ALL)
    p.box("mento", (12.6, 33, 3), (19.4, 35, 4), PAPER, ALL)
    p.box("naso", (15.2, 37, 2), (16.8, 40, 3.4), PAPER, ALL)
    for k, x in enumerate((12, 16.6)):
        p.box("occhiale_%d" % k, (x, 39, 2.9), (x + 3.4, 41.2, 3.4), DARK, "north up down east west")
    p.box("ponte_occhiali", (15.4, 40, 2.8), (16.6, 40.6, 3.4), BRASS, "north up down")
    p.box("alloro_1", (11.2, 42, 3), (20.8, 44, 12.4), BRASS, SIDES + " up")
    for k in range(5):
        p.box("foglia_%d" % k, (11.4 + 1.9 * k, 43.4, 2.8), (12.8 + 1.9 * k, 45.6, 3.4), BRASS, ALL, turn=("z", -20 + 10 * k, (12 + 1.9 * k, 43.4, 3)))
    p.box("piccione", (14.6, 44, 6), (17.4, 46.4, 10), STEEL, ALL)
    p.box("piccione_testa", (15.2, 45.6, 4.8), (16.8, 47.4, 6.4), DARK, ALL)
    p.box("becco", (15.7, 46.2, 4.2), (16.3, 46.7, 4.8), YELLOW, ALL)
    p.box("opinione", (14.9, 38, 3.2), (16, 44, 3.39), WHITE, "north")
    p.write()


def kite():
    """A kite parked on the sand, standing on its two tips: the tube filled with air in front, the sail behind it, the bridles, a handful of sand that keeps it down. Three blocks wide."""
    p = Piece("aquilone_kite", C, G, K)
    n, points = 9, []
    for k in range(n + 1):
        a = math.pi * k / n
        points.append((24 - 22 * math.cos(a), 1.6 + 21 * math.sin(a) ** 0.8))
    paint = (CORAL_C, SUNNY, SKY, SUNNY, CORAL_C, SUNNY, SKY, SUNNY, CORAL_C)
    for k in range(n):
        (x0, y0), (x1, y1) = points[k], points[k + 1]
        cx, cy, long, turn = (x0 + x1) / 2, (y0 + y1) / 2, math.hypot(x1 - x0, y1 - y0) + 0.7, math.degrees(math.atan2(y1 - y0, x1 - x0))
        while turn > 45: turn -= 90  # noqa: E701
        while turn < -45: turn += 90  # noqa: E701
        flat = abs(y1 - y0) < abs(x1 - x0)
        w, h = (long / 2, 1.5) if flat else (1.5, long / 2)
        p.box("tubo_%d" % k, (cx - w, cy - h, 1), (cx + w, cy + h, 4), WHITE, ALL, turn=("z", turn, (cx, cy, 2)))
        w, h = (long / 2, 0.25) if flat else (0.25, long / 2)
        p.box("vela_%d" % k, (cx - w, cy - h, 4), (cx + w, cy + h, 14.6), paint[k], ALL, turn=("z", turn, (cx, cy, 9)))
        if k in (2, 6):  # the ribs filled with air along the sail
            p.box("costa_%d" % k, (cx - 0.7, cy - 0.7, 3), (cx + 0.7, cy + 0.7, 13.4), WHITE, ALL, turn=("z", turn, (cx, cy, 9)))
    p.box("sabbia", (0.4, 0, 3), (7, 2.2, 12), SAND, SIDES + " up")
    p.box("barra", (14, 0, 13.2), (34, 0.9, 14.1), INK, ALL)
    p.box("chicken", (23.2, 0, 12.4), (24.8, 1.6, 15), CORAL_C, SIDES + " up")
    p.write()


def kite_board():
    """The board of who rides the kite, stuck upright in the sand, with its straps, and the harness hung on it."""
    p = Piece("tavola_kite", C, G)
    lean = ("x", -10, (8, 0, 8))
    p.box("tavola", (4.6, 0, 7.4), (11.4, 27, 8.2), SKY, ALL, turn=lean)
    p.box("punta", (5.6, 27, 7.4), (10.4, 28.4, 8.2), SKY, ALL, turn=lean)
    for k, y in enumerate((8, 18)):
        p.box("pedana_%d" % k, (5.2, y, 7), (10.8, y + 4, 7.4), INK, ALL, turn=lean)
        p.box("fascia_%d" % k, (5, y + 1, 5.8), (11, y + 3, 6.3), SUNNY, ALL, turn=lean)
        for j, x in enumerate((5, 10.5)):
            p.box("lato_%d_%d" % (k, j), (x, y + 1, 6.3), (x + 0.5, y + 3, 7.2), SUNNY, ALL, turn=lean)
    p.box("maniglia", (7.2, 13.4, 6.4), (8.8, 16.6, 7), WHITE, ALL, turn=lean)
    p.box("trapezio", (3.8, 19.4, 8.3), (12.2, 24, 9.5), INK, ALL, turn=lean)
    p.box("gancio", (7, 20.6, 9.5), (9, 22.6, 10.3), SILVER, ALL, turn=lean)
    p.write()


def cups():
    """The cup of who comes first, second, third: a foot of marble, a stem, a bowl with two handles."""
    for name, metal in (("coppa_oro", BRASS), ("coppa_argento", STEEL), ("coppa_bronzo", TERRA)):
        p = Piece(name, G, W)
        p.box("marmo", (4.6, 0, 4.6), (11.4, 3, 11.4), DARK, ALL)
        p.box("targa", (5.6, 0.8, 4.4), (10.4, 2.2, 4.6), metal, "north up down east west")
        p.box("piede", (6, 3, 6), (10, 4, 10), metal, ALL)
        p.box("gambo", (7.3, 4, 7.3), (8.7, 6.6, 8.7), metal, SIDES)
        p.box("nodo", (6.8, 5, 6.8), (9.2, 5.9, 9.2), metal, ALL)
        p.box("coppa_giu", (6.2, 6.6, 6.2), (9.8, 8, 9.8), metal, ALL)
        p.box("coppa", (5.2, 8, 5.2), (10.8, 13, 10.8), metal, SIDES + " down")
        p.box("fondo", (5.6, 9.4, 5.6), (10.4, 9.8, 10.4), metal, "up")
        for k, (a, b) in enumerate((((4.7, 13, 4.7), (11.3, 13.8, 5.7)), ((4.7, 13, 10.3), (11.3, 13.8, 11.3)), ((4.7, 13, 5.7), (5.7, 13.8, 10.3)), ((10.3, 13, 5.7), (11.3, 13.8, 10.3)))):
            p.box("orlo_%d" % k, a, b, metal, ALL)
        for k, x in enumerate((2.6, 11.4)):
            p.box("ansa_su_%d" % k, (x, 12, 7.5), (x + 2, 12.8, 8.5), metal, ALL)
            p.box("ansa_%d" % k, (2.6 if k == 0 else 12.6, 9, 7.5), (3.4 if k == 0 else 13.4, 12, 8.5), metal, ALL)
            p.box("ansa_giu_%d" % k, (x, 8.4, 7.5), (x + 2.8 - 0.8 * k, 9.2, 8.5), metal, ALL)
        p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "giornate")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (lectern, cases, panels, rope, cell_door, seabed, bonfire, bales, altar, garlic, pasta, floats, arch, boat, singer, kites, lantern, bust, kite, kite_board, cups):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
