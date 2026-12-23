#!/usr/bin/env python3
"""
What stands about the churches (phase 23): the board with the hours and the sheet of the parish, the box for the offerings, the arch of flowers of a wedding, the crates of the food parcels. No sacred
image, no name.

    python tools/gen_parrocchia.py                    draws the textures and writes the drafts (.../block/parrocchia)
    python tools/blockbench_mcp.py porta parrocchia   takes them through the MCP: project, checks, exports
"""
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, NARROW, SIDES, board, middle, scribble
from gen_rifatti import shade, smooth

draft.SIZES.update({"bacheca_parrocchia": 64, "parrocchia_legno": 64, "arco_sposi": 64, "pacco_viveri": 64, "foglie_sagrato": 64})


def notices():
    def sheets(d):
        d.rectangle((0, 0, 255, 191), fill="#6E5236")
        d.rectangle((6, 6, 249, 185), fill="#C9A877")
        d.rectangle((14, 12, 128, 176), fill="#FBF8EF")  # the hours
        middle(d, (14, 14, 128, 44), "MESSE", BOLD, 25, "#6B2A2A")
        for k, (a, b) in enumerate((("feriali", 60), ("festivi", 104))):
            middle(d, (14, b - 14, 128, b + 6), a, NARROW, 20, "#3A342C")
            scribble(d, 28, b + 10, 114, "#4A5A7A", 11, 3 + k * 7)
        middle(d, (14, 140, 128, 170), "benvenuti", HAND, 19, "#6B2A2A")
        d.rectangle((138, 12, 242, 88), fill="#F6E8B8")  # the notices
        middle(d, (138, 14, 242, 38), "AVVISI", BOLD, 19, "#3A342C")
        for k in range(3):
            scribble(d, 146, 44 + k * 14, 234, "#5A5248", 9, 5 + k * 3)
        d.rectangle((138, 98, 242, 176), fill="#DCEBE2")
        middle(d, (138, 100, 242, 126), "GREST", BOLD, 21, "#2E7D5A")
        for k, c in enumerate(("#E2574C", "#F2B632", "#3F8AC2", "#58A65C")):
            d.ellipse((146 + k * 23, 134, 166 + k * 23, 154), fill=c)
        scribble(d, 146, 162, 234, "#4A6A5A", 8, 9)
    board("bacheca_parrocchia", sheets, 8501, 0.02, "#7A5A3A")
    s = Sheet(64, 64, 8502)
    for y in range(32):  # dark walnut, waxed
        for x in range(32):
            s.px(x, y, shade(hexc("#6B4628"), 1.08 - 0.006 * y + (0.1 if (x * 5 + y // 6) % 11 == 0 else 0) - (0.14 if x % 8 == 7 else 0)))
    smooth(s, 32, 0, 48, 16, "#C6A050", 1.25, 0.82)
    smooth(s, 48, 0, 64, 16, "#8A9A8E")
    smooth(s, 32, 16, 64, 32, "#23201C")
    s.save("parrocchia_legno")
    c, w = "bacheca_parrocchia", "parrocchia_legno"
    p = Piece(c, w, c)
    wood, brass = R(w, 0, 0, 32, 32, True), R(w, 32, 0, 48, 16, True)
    for k, x in enumerate((1, 13.6)):
        p.box("palo_%d" % k, (x, 0, 7.3), (x + 1.4, 30, 8.7), wood, SIDES + " up")
        p.box("piede_%d" % k, (x - 0.4, 0, 5.4), (x + 1.8, 1, 10.6), wood, SIDES + " up")
    p.box("quadro", (0.6, 13, 7.4), (15.4, 26.4, 8.6), wood, ALL, {"north": R(c, 0, 0, 64, 48)})
    p.box("tettuccio_a", (-0.6, 27.6, 5), (16.6, 28.4, 8.2), wood, ALL, turn=("x", -18, (8, 28, 8)))
    p.box("tettuccio_b", (-0.6, 27.6, 7.8), (16.6, 28.4, 11), wood, ALL, turn=("x", 18, (8, 28, 8)))
    p.box("lume", (7.2, 26.4, 6.4), (8.8, 27.2, 7.4), brass, SIDES + " down")
    p.write()

    p = Piece("cassetta_offerte", w)
    dark = R(w, 32, 16, 64, 32)
    p.box("colonna", (6.4, 0.8, 6.4), (9.6, 10, 9.6), wood, SIDES)
    p.box("base", (4.6, 0, 4.6), (11.4, 0.8, 11.4), wood, SIDES + " up")
    p.box("cassa", (4, 10, 4.8), (12, 15.2, 11.2), wood, SIDES + " down")
    p.box("coperchio", (3.7, 15.2, 4.5), (12.3, 16, 11.5), wood, SIDES + " up down")
    p.box("fessura", (6.4, 15.95, 7.7), (9.6, 16.05, 8.3), dark, "up north south east west")
    p.box("serratura", (7.3, 12, 4.6), (8.7, 13.6, 4.8), brass, "north east west up down")
    p.write()


def arch():
    s = Sheet(64, 64, 8503)
    rng = random.Random(23)
    for y in range(48):  # leaves with white and pink flowers among them
        for x in range(48):
            s.px(x, y, shade(hexc(("#5F8E52", "#76A766", "#4E7A44")[(x * 7 + y * 5 + rng.randrange(3)) % 3]), 1.0))
    for _ in range(64):
        x, y, c = rng.randrange(1, 46), rng.randrange(1, 46), hexc(rng.choice(("#FFFFFF", "#F6D3DA", "#FFF6E2", "#EFA9B8")))
        for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0), (0, -1)):
            s.px(x + dx, y + dy, shade(c, 1.0 if dx or dy else 0.86))
    smooth(s, 48, 0, 64, 48, "#F1ECE0", 1.05, 0.92)
    s.save("arco_sposi")
    t = "arco_sposi"
    p = Piece(t, t)
    green, ribbon = R(t, 0, 0, 48, 48, True), R(t, 48, 0, 64, 48, True)
    for k, x in enumerate((1, 43)):  # three blocks wide, three high
        p.box("montante_%d" % k, (x + 0.8, 0, 6.8), (x + 3.2, 34, 9.2), ribbon, SIDES)
        p.box("rampicante_%d" % k, (x, 6, 6), (x + 4, 34, 10), green, ALL)
        p.box("vaso_%d" % k, (x - 0.6, 0, 5.4), (x + 4.6, 5, 10.6), ribbon, SIDES + " up")
    for k, (x0, y0, x1, y1, turn) in enumerate(((1, 32, 14, 37, 38), (34, 32, 47, 37, -38))):
        p.box("spalla_%d" % k, (x0, y0, 5.8), (x1, y1, 10.2), green, ALL, turn=("z", turn, ((x0 + x1) / 2, 34.5, 8)))
    p.box("cima", (10, 38.4, 5.6), (38, 43.4, 10.4), green, ALL)
    for k, x in enumerate((12, 22.6, 33)):
        p.box("nastro_%d" % k, (x, 29 + (k == 1) * 2, 7.6), (x + 2, 38.6, 8), ribbon, SIDES)
    p.write()


def parcel():
    s = Sheet(64, 64, 8504)
    smooth(s, 0, 0, 32, 20, "#C09A66", 1.08, 0.88)
    for x in range(0, 32, 4):
        for y in range(20):
            s.px(x, y, shade(hexc("#C09A66"), 0.86))
    for n, (x0, c, band) in enumerate(((0, "#D8B13C", "#F6EFD8"), (10, "#B8382E", "#F6EFD8"), (20, "#3F6FA8", "#F0E6C8"))):  # pasta, tomatoes, a tin: of nobody
        for y in range(20):
            for x in range(8):
                s.px(x0 + x, 24 + y, shade(hexc(band if 7 <= y <= 12 else c), 1.12 - 0.02 * y - (0.12 if x in (0, 7) else 0)))
    smooth(s, 32, 0, 48, 20, "#D9A35C", 1.15, 0.85)
    smooth(s, 48, 0, 64, 20, "#7E9C4A", 1.2, 0.8)
    s.save("pacco_viveri")
    t = "pacco_viveri"
    p = Piece(t, t)
    card, bread, oil = R(t, 0, 0, 32, 20), R(t, 32, 0, 48, 20), R(t, 48, 0, 64, 20)
    pasta, tin, can = R(t, 0, 24, 8, 44), R(t, 10, 24, 18, 44), R(t, 20, 24, 28, 44)
    p.box("fondo", (1.6, 0, 3), (14.4, 0.6, 13), card, SIDES + " up")
    p.box("davanti", (1.6, 0.6, 3), (14.4, 8, 3.6), card, SIDES + " up")
    p.box("dietro", (1.6, 0.6, 12.4), (14.4, 8, 13), card, SIDES + " up")
    p.box("lato_a", (1.6, 0.6, 3.6), (2.2, 8, 12.4), card, SIDES + " up")
    p.box("lato_b", (13.8, 0.6, 3.6), (14.4, 8, 12.4), card, SIDES + " up")
    p.box("pasta", (2.8, 0.6, 8.6), (5.4, 11, 11.6), pasta, SIDES + " up")
    p.box("pomodoro", (5.8, 0.6, 9), (8.4, 9.4, 11.6), tin, SIDES + " up")
    p.box("scatola", (3, 0.6, 4.4), (6, 8.8, 7.4), can, SIDES + " up")
    p.box("olio", (11, 0.6, 9), (13.2, 12.4, 11.2), oil, SIDES + " up")
    p.box("pane", (6.8, 5.6, 4.6), (13.2, 9.6, 8), bread, ALL, turn=("y", 9, (10, 7, 6)))
    p.write()


def leaves():
    """What the night leaves before a church: dry leaves, a flyer, some petals."""
    s = Sheet(64, 64, 8505)
    rng = random.Random(2305)
    for y in range(64):
        for x in range(64):
            far = ((x - 31.5) ** 2 + (y - 31.5) ** 2) ** 0.5 / (24 + 5 * ((x * 7 + y * 3) % 5) / 4)
            if far < 1 and rng.random() < 1.2 - far * 0.75:
                s.px(x, y, shade(hexc(rng.choice(("#A8743A", "#8C5A2C", "#C08A44", "#7A5A34", "#B5602E", "#8E7A3E"))), 0.85 + rng.random() * 0.3))
    for _ in range(16):
        x, y, c = rng.randrange(14, 48), rng.randrange(14, 48), hexc(rng.choice(("#F3E9D6", "#EFA9B8", "#D9C27A", "#6E8A44")))
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            s.px(x + dx, y + dy, c)
    s.save("foglie_sagrato")
    t = "foglie_sagrato"
    p = Piece(t, t)
    sheet, small = R(t, 0, 0, 64, 64), R(t, 14, 14, 50, 50)
    p.box("strato", (0.5, 0.1, 0.5), (15.5, 0.12, 15.5), sheet, "up down")
    p.box("mucchio_a", (3, 0.12, 3.4), (12.6, 1.4, 12), small, SIDES + " up", turn=("y", 22.5, (8, 0, 8)))
    p.box("mucchio_b", (4.8, 1.4, 5), (10.8, 2.6, 10.4), small, SIDES + " up", turn=("y", -22.5, (8, 0, 8)))
    p.box("mucchio_c", (6.4, 2.6, 6.4), (9.4, 3.4, 9), small, SIDES + " up", turn=("y", 45, (8, 0, 8)))
    for k, (x, z, a) in enumerate(((2.2, 11.6, 30), (12.6, 4.2, -20), (11.6, 12.4, 45))):  # some that stand on edge
        p.box("foglia_%d" % k, (x, 0.1, z), (x + 2.2, 1.7, z + 0.1), R(t, 24, 24, 34, 32), "north south", turn=("y", a, (x + 1, 0, z)))
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "parrocchia")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    notices()
    arch()
    parcel()
    leaves()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
