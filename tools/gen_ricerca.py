#!/usr/bin/env python3
"""
What a search for somebody lost in the country brings with it (phase 26 [VF-28, VF-47]): the folding table with the map, the rucksack of who leads the dog, the drone on its pad; and what who is lost has left behind: a straw hat, a
walking stick, a basket of wild asparagus.

    python tools/gen_ricerca.py                    draws the textures and writes the drafts (.../block/ricerca)
    python tools/blockbench_mcp.py porta ricerca   takes them through the MCP: project, checks, exports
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

C, MAP = "ricerca", "mappa_ricerca"
draft.SIZES.update({C: 64, MAP: 64})


def q(col, row):
    return R(C, 16 * col, 16 * row, 16 * col + 16, 16 * row + 16)


NYLON, STRAP, ALU, STRAW = (q(k, 0) for k in range(4))
WICKER, WOOD, DARK, CHECK = (q(k, 1) for k in range(4))
GREEN, PAD, SHELL, STONE = (q(k, 2) for k in range(4))
LEATHER, SCREEN, STEEL, ROPE = (q(k, 3) for k in range(4))


def textures():
    rng = random.Random(2680)
    s = Sheet(64, 64, 9600)
    smooth(s, 0, 0, 16, 16, "#E8752A", 1.08, 0.86, spread=0.03)
    smooth(s, 32, 0, 48, 16, "#C4C9CE", 1.08, 0.84)
    smooth(s, 16, 16, 32, 32, "#B98A55", 1.08, 0.88, spread=0.05)
    smooth(s, 32, 16, 48, 32, "#2E3137", 1.14, 0.84, spread=0.02)
    smooth(s, 32, 32, 48, 48, "#D9DCDD", 1.06, 0.88)
    smooth(s, 48, 32, 64, 48, "#A9A08E", 1.08, 0.82, spread=0.09)
    smooth(s, 0, 48, 16, 64, "#6E4A2E", 1.1, 0.84, spread=0.05)
    smooth(s, 32, 48, 48, 64, "#8E979E", 1.18, 0.8, spread=0.015)
    for y in range(16):
        for x in range(16):
            s.px(16 + x, y, shade(hexc("#27394F"), 0.8 if x % 4 == 0 else 1.0 if y % 2 else 1.12))  # the weave of the straps
            s.px(48 + x, y, shade(hexc("#DDBE78"), (0.78 if (x + y) % 4 == 0 else 1.06 if (x - y) % 4 == 0 else 0.94) + rng.random() * 0.06))  # plaited straw
            over = (x // 2 + y // 2) % 2
            s.px(x, 16 + y, shade(hexc("#A8743C"), (1.12 if over else 0.8) - (0.18 if x % 2 == 0 and over else 0) + rng.random() * 0.06))  # wicker
            band = (x % 8 < 3) + (y % 8 < 3)
            s.px(48 + x, 16 + y, hexc(("#B4302A", "#7E2420", "#3B1C1E")[band]))  # the check of the scarf
            s.px(x, 32 + y, shade(hexc("#6C8A3C"), 0.82 + 0.3 * (x % 3 == 1) + rng.random() * 0.14))  # the stalks of the asparagus
            ring = math.hypot(x - 7.5, y - 7.5)
            s.px(16 + x, 32 + y, hexc("#F2F1EC") if 4.6 < ring < 6.0 or ring < 3.2 and (x in (6, 9) or y in (7, 8) and 6 <= x <= 9) else shade(hexc("#E8752A"), 0.95 + rng.random() * 0.1))  # the pad with its H
            s.px(16 + x, 48 + y, hexc("#2E3137") if x in (0, 15) or y in (0, 15) else hexc("#7FD08A") if (y % 4 == 2 and x < 5 + (y * 5) % 9) else hexc("#1F3A2A"))
            s.px(48 + x, 48 + y, shade(hexc("#D8CBA8"), 0.78 if (x + y) % 4 == 0 else 1.02))  # rope
    s.save(C)

    def chart(d):
        d.rectangle((0, 0, 255, 255), fill="#EDE6CF")
        for k, (x0, y0, x1, y1, c) in enumerate(((10, 10, 127, 100, "#D9E3B4"), (128, 10, 245, 100, "#F0D9A6"), (10, 101, 127, 190, "#CFE0E4"), (128, 101, 245, 190, "#EBC9BC"))):
            d.rectangle((x0, y0, x1, y1), fill=c)
        for k in range(7):  # the lines of the slopes
            r = 14 + 13 * k
            pts = [(150 + (r * 1.25 + 7 * math.sin(3 * a + k)) * math.cos(a), 84 + (r * 0.86 + 6 * math.cos(2 * a + k)) * math.sin(a)) for a in [n * math.pi / 24 for n in range(49)]]
            d.line([p for p in pts if 10 < p[0] < 245 and 10 < p[1] < 190], fill="#B08D5C", width=2)
        d.line([(10, 160), (60, 150), (104, 164), (160, 172), (245, 156)], fill="#FFFFFF", width=9)
        d.line([(10, 160), (60, 150), (104, 164), (160, 172), (245, 156)], fill="#8A8378", width=2)
        d.line((128, 10, 128, 190), fill="#2F3C4C", width=4)
        d.line((10, 100, 245, 100), fill="#2F3C4C", width=4)
        for x, y, w in ((40, 30, "A"), (212, 26, "B"), (30, 124, "C"), (216, 124, "D")):
            middle(d, (x - 16, y - 16, x + 16, y + 16), w, BOLD, 30, "#2F3C4C")
        d.ellipse((92, 150, 110, 168), outline="#C8322A", width=5)
        d.line([(100, 150), (116, 128), (106, 112), (134, 92), (152, 60)], fill="#C8322A", width=4)
        d.rectangle((10, 196, 245, 246), fill="#F7F3E6", outline="#8A8378", width=2)
        middle(d, (10, 194, 246, 248), "PIANO DI RICERCA", BOLD, 23, "#C8322A")
    board(MAP, chart, 9601, 0.02, "#EDE6CF")


def table():
    """The folding table with the map of the four sectors, the radio, the thermos, the compass: one reads it from the front."""
    p = Piece("mappa_ricerca", MAP, C)
    p.box("piano", (0.6, 11.4, 1.4), (31.4, 12.4, 14.8), ALU, ALL)
    p.box("bordo", (0.3, 11.1, 1.1), (31.7, 11.5, 15.1), DARK, SIDES)
    for k, x in enumerate((2.4, 28.4)):
        for m, turn in enumerate((26, -26)):
            p.box("gamba_%d%d" % (k, m), (x + 0.3 * m, -0.6, 7.6), (x + 1.0 + 0.3 * m, 13, 8.6), STEEL, SIDES, turn=("x", turn, (x, 5.7, 8.1)))
        p.box("traversa_%d" % k, (x, 5.2, 7.7), (x + 1.4, 6.2, 8.5), DARK, ALL)
    p.box("sbarra", (3, 5.4, 7.8), (29, 6.0, 8.4), STEEL, "north south up down")
    p.box("mappa", (5.4, 12.42, 1.8), (22.6, 12.5, 14.6), R(MAP, 0, 0, 64, 62), "up", flip="up", spin="up")
    p.box("lembo", (5.4, 12.1, 0.9), (22.6, 12.45, 1.85), R(MAP, 0, 49, 64, 62), "up north", flip="up", turn=("x", -24, (14, 12.4, 1.8)))
    p.box("radio", (24.2, 12.4, 3), (27.2, 17.2, 5), DARK, ALL, {"north": SCREEN})
    p.box("radio_antenna", (26.2, 17.2, 3.6), (26.8, 24, 4.2), DARK, SIDES + " up")
    p.box("radio_manopola", (24.6, 17.2, 3.4), (25.6, 18, 4.4), STEEL, SIDES + " up")
    tondo(p, "termos", 28.8, 10.6, 1.6, 12.4, 18.6, STEEL, None)
    tondo(p, "termos_tappo", 28.8, 10.6, 1.3, 18.6, 20.4, DARK, (C, 32, 16))
    tondo(p, "bussola", 3.2, 4.4, 1.5, 12.4, 13.2, DARK, (C, 32, 32))
    p.box("ago", (3.0, 13.21, 3.3), (3.4, 13.25, 5.5), NYLON, "up", turn=("y", 24, (3.2, 13, 4.4)))
    p.box("matita", (8, 12.52, 9), (14, 13.0, 9.5), NYLON, ALL, turn=("y", 32, (11, 12.6, 9.2)))
    tondo(p, "bicchiere", 2.8, 11.2, 1.0, 12.4, 14.6, WICKER, None)
    p.write()


def rucksack():
    """The rucksack of who leads the dog: the scarf of who is lost hangs out of it, for the dog to smell; the bowl, the lead."""
    p = Piece("zaino_ricerca", C)
    p.box("sacco", (4, 0, 5.4), (12, 10.4, 10.6), NYLON, ALL)
    p.box("tasca", (4.8, 1, 3.8), (11.2, 6.4, 5.4), NYLON, ALL)
    p.box("cerniera", (4.9, 6.0, 3.7), (11.1, 6.5, 4.2), DARK, ALL)
    p.box("patta", (3.7, 10.2, 5), (12.3, 12, 11), STRAP, ALL, turn=("x", -5, (8, 11, 8)))
    p.box("fibbia", (7.3, 8.2, 5.1), (8.7, 10.6, 5.5), DARK, ALL)
    for k, x in enumerate((2.6, 12)):
        p.box("fianco_%d" % k, (x, 1.4, 6.2), (x + 1.4, 6.8, 9.8), STRAP, ALL)
    for k, x in enumerate((5, 9.6)):
        p.box("spallaccio_%d" % k, (x, 1.6, 10.6), (x + 1.4, 10.4, 11.6), STRAP, ALL)
    for n, turn in enumerate((0, 45)):  # the mat, rolled up on top
        p.box("stuoia_%d" % n, (2.8 + n * 0.02, 12, 6.8), (13.2 - n * 0.02, 14.6, 9.4), GREEN, ALL, turn=("x", turn, (8, 13.3, 8.1)) if turn else None)
    for k, x in enumerate((4.6, 10.4)):
        p.box("laccio_%d" % k, (x, 11.7, 6.4), (x + 0.8, 15, 9.8), DARK, ALL)
    p.box("sciarpa_a", (9.2, 7.4, 3.2), (11.6, 11.4, 3.8), CHECK, ALL, turn=("z", 6, (10, 11, 3.5)))
    p.box("sciarpa_b", (9.6, 3.2, 2.9), (11.8, 7.6, 3.5), CHECK, ALL, turn=("z", -5, (10.6, 7.5, 3.2)))
    tondo(p, "ciotola", 2.4, 2.8, 2.0, 0, 1.7, STEEL, (C, 32, 48))
    for k, (x, z, w, turn) in enumerate(((11.4, 1.4, 4, 12), (12.6, 2.4, 3, 70), (11, 3, 3.4, -30))):
        p.box("guinzaglio_%d" % k, (x, 0.05 + 0.1 * k, z), (x + w, 0.6 + 0.1 * k, z + 0.6), ROPE, ALL, turn=("y", turn, (x, 0, z)))
    p.write()


def drone():
    """The drone on its orange pad: four arms, the camera under its belly."""
    p = Piece("drone_vvf", C, ao=False)
    p.box("pedana", (0.6, 0.02, 0.6), (15.4, 0.14, 15.4), PAD, "up")
    p.box("corpo", (5.4, 3.2, 4.4), (10.6, 5.6, 11.6), SHELL, ALL)
    p.box("dorso", (6.2, 5.6, 5.4), (9.8, 6.4, 10.6), DARK, ALL)
    p.box("fascia", (5.35, 4.1, 5.2), (10.65, 4.8, 6.6), NYLON, SIDES)
    p.box("camera", (7, 1.5, 3.8), (9, 3.4, 5.6), DARK, ALL, {"north": SCREEN})
    for k, turn in enumerate((45, -45)):
        p.box("braccio_%d" % k, (0.2, 4.2, 7.5), (15.8, 5.1, 8.5), DARK, ALL, turn=("y", turn, (8, 4.6, 8)))
    for k, (x, z) in enumerate(((2.5, 2.5), (13.5, 2.5), (2.5, 13.5), (13.5, 13.5))):
        p.box("motore_%d" % k, (x - 0.8, 4.4, z - 0.8), (x + 0.8, 6, z + 0.8), STEEL, ALL)
        p.box("pala_%d" % k, (x - 2.9, 6.05, z - 0.3), (x + 2.9, 6.25, z + 0.3), DARK, ALL, turn=("y", 22.5 * (1 + 2 * (k % 2)), (x, 6, z)))
    for k, x in enumerate((5.2, 10)):
        p.box("pattino_%d" % k, (x, 0.2, 3.4), (x + 0.8, 0.9, 12.6), DARK, ALL)
        for m, z in enumerate((5, 10)):
            p.box("gambo_%d%d" % (k, m), (x + 0.1, 0.8, z), (x + 0.7, 3.4, z + 0.7), DARK, SIDES)
    p.write()


def pad():
    p = Piece("pedana_drone", C, ao=False)
    p.box("pedana", (0.6, 0.02, 0.6), (15.4, 0.14, 15.4), PAD, "up")
    p.write()


def hat():
    p = Piece("indizio_cappello", C)
    tondo(p, "falda", 8, 8, 6.2, 0.1, 0.9, STRAW, (C, 48, 0), (C, 48, 0))
    tondo(p, "nastro", 8, 8, 3.5, 0.9, 1.9, CHECK, None)
    tondo(p, "cupola", 8, 8, 3.3, 1.9, 4.2, STRAW, (C, 48, 0))
    for k, (x, z, turn) in enumerate(((2, 3.4, 20), (12.6, 12, -34), (13.2, 4, 60))):  # the grass it lies in
        p.box("filo_%d" % k, (x, 0, z), (x + 0.5, 3.2, z + 0.5), GREEN, SIDES + " up", turn=("y", turn, (x, 0, z)))
    p.write()


def stick():
    p = Piece("indizio_bastone", C)
    p.box("sasso_a", (4, 0, 7), (12.4, 5, 14), STONE, ALL, turn=("y", 14, (8, 0, 10)))
    p.box("sasso_b", (2, 0, 9.4), (6.4, 3, 13.4), STONE, ALL, turn=("y", -22, (4, 0, 11)))
    p.box("sasso_c", (10.4, 0, 5.6), (14, 2.2, 9), STONE, ALL, turn=("y", 30, (12, 0, 7)))
    lean = 24
    p.box("bastone", (7.4, 0, 2.6), (8.5, 17.4, 3.7), WOOD, SIDES + " up", turn=("x", lean, (8, 0, 3.1)))
    c, s_ = math.cos(math.radians(lean)), math.sin(math.radians(lean))
    y, z = 17.0 * c, 3.1 + 17.0 * s_
    p.box("manico", (6.0, y - 0.4, z - 0.6), (10, y + 0.9, z + 0.7), LEATHER, ALL)
    p.box("manico_curvo", (9.4, y - 1.7, z - 0.6), (10.5, y + 0.6, z + 0.7), LEATHER, ALL)
    p.box("puntale", (7.3, 0, 2.5), (8.6, 1, 3.8), DARK, ALL)
    p.write()


def basket():
    """The basket on its side, with two bunches of asparagus: he had found what he was looking for, then he lost the way."""
    p = Piece("indizio_cesto", C)
    def round_(name, r, x0, x1, paint, faces):  # something round lying down, its mouth to the west
        half = r * math.tan(math.radians(22.5))
        for k, (dy, dz, turn) in enumerate(((r, half, 0), (half, r, 0), (r, half, 45), (half, r, 45))):
            off = 0.01 if turn else 0
            p.box("%s_%d" % (name, k), (x0 + off, 4.6 - dy, 8.3 - dz), (x1 - off, 4.6 + dy, 8.3 + dz), paint, faces, turn=("x", turn, (10, 4.6, 8.3)) if turn else None)
    round_("cesto", 4.0, 6.4, 13.6, WICKER, "north south up down")
    round_("fondo", 3.4, 13.4, 14.2, WICKER, ALL)
    round_("bordo", 4.5, 5.8, 6.9, STRAW, "north south up down west")
    round_("bocca", 3.6, 5.74, 5.78, DARK, "west")
    p.box("manico_a", (2.4, 0.5, 3.6), (6.6, 1.3, 4.4), WICKER, ALL)
    p.box("manico_b", (2.4, 0.5, 12.2), (6.6, 1.3, 13), WICKER, ALL)
    p.box("manico_c", (1.8, 0.5, 3.6), (2.6, 1.3, 13), WICKER, ALL)
    for k, (x, z, turn) in enumerate(((0.4, 5.4, 12), (1.0, 6.6, -8), (0.2, 7.6, 4), (1.4, 8.8, -16), (0.6, 9.6, 20))):
        p.box("asparago_%d" % k, (x, 0.05 + 0.3 * (k % 2), z), (x + 7.6, 0.7 + 0.3 * (k % 2), z + 0.6), GREEN, ALL, turn=("y", turn, (x + 4, 0, z)))
    p.box("spago", (3.6, 0.4, 5.6), (4.4, 1.6, 10.4), ROPE, ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", C)
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (table, rucksack, drone, pad, hat, stick, basket):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
