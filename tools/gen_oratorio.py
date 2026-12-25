#!/usr/bin/env python3
"""
What a parish keeps in its courtyard and in its rooms (phase 23): the table football, the ping-pong table, the banner of the summer weeks, the rail with the clothes that have been given, the urn of the
hot tea, a bed for the night made of cardboard and a blanket, the wreath of a funeral. No name, no mark, no sacred image.

    python tools/gen_oratorio.py                    draws the textures and writes the drafts (.../block/oratorio)
    python tools/blockbench_mcp.py porta oratorio   takes them through the MCP: project, checks, exports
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
from gen_rifatti import shade, smooth

NAMES = ("calcio_balilla", "tavolo_pingpong", "striscione_grest", "appenderia", "tavolino_te", "giaciglio", "corona_fiori")
draft.SIZES.update({n: 64 for n in NAMES})
draft.SIZES["striscione_grest"] = (128, 64)


def football():
    s = Sheet(64, 64, 8601)
    for y in range(28):  # the pitch, with its lines
        for x in range(56):
            line = x in (0, 55, 27, 28) or y in (0, 27) or (x < 9 or x > 46) and y in (7, 20) or x in (8, 47) and 7 <= y <= 20 or 32 < (x - 27.5) ** 2 + (y - 13.5) ** 2 < 46
            s.px(x, y, shade(hexc("#EFEBDC" if line else "#2F8A52"), 1.0 + (0.06 if (x // 7) % 2 else -0.03)))
    smooth(s, 0, 28, 32, 44, "#8E5B33", 1.12, 0.82)
    smooth(s, 32, 28, 48, 44, "#C9CDD0", 1.2, 0.75)
    smooth(s, 48, 28, 56, 44, "#C23A32", 1.15, 0.8)
    smooth(s, 56, 28, 64, 44, "#2F62AE", 1.15, 0.8)
    smooth(s, 0, 44, 32, 60, "#23262B", 1.1, 0.9)
    smooth(s, 56, 0, 64, 28, "#F1E9D6")
    s.save("calcio_balilla")
    t = "calcio_balilla"
    p = Piece(t, t)
    grass, wood, steel, red, blue, black, white = R(t, 0, 0, 56, 28), R(t, 0, 28, 32, 44), R(t, 32, 28, 48, 44), R(t, 48, 28, 56, 44), R(t, 56, 28, 64, 44), R(t, 0, 44, 32, 60), R(t, 56, 0, 64, 28)
    p.box("campo", (3, 11.6, 2.4), (29, 12, 13.6), grass, "up down")
    for k, z in enumerate((1.4, 13.6)):
        p.box("sponda_%d" % k, (2, 9, z), (30, 15, z + 1), wood, SIDES + " up down")
    for k, x in enumerate((2, 29)):
        p.box("testata_%d" % k, (x, 9, 2.4), (x + 1, 15, 13.6), wood, SIDES + " up down")
        p.box("porta_%d" % k, (x + (1.02 if k == 0 else -0.06), 12, 6), (x + (1.06 if k == 0 else -0.02), 14, 10), black, "east west")
    for k, (x, z) in enumerate(((2.6, 2), (28, 2), (2.6, 12.6), (28, 12.6))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.4, 9, z + 1.4), black, SIDES)
    for k, x in enumerate((6, 10.6, 15.2, 19.8, 24.4)):  # five rods, in turn of one colour and of the other
        mine = k % 2 == 0
        p.box("stecca_%d" % k, (x, 13.6, -1.4 if mine else 1), (x + 0.5, 14.1, 15 if mine else 17.4), steel, SIDES + " up down")
        p.box("manopola_%d" % k, (x - 0.35, 13.2, -3 if mine else 16.6), (x + 0.85, 14.5, -1 if mine else 18.6), black, ALL)
        for j, z in enumerate((4.4, 7.6, 10.8) if k in (1, 2, 3) else (6, 9.2)):
            p.box("omino_%d_%d" % (k, j), (x - 0.15, 12.2, z), (x + 0.65, 15.4, z + 1.1), red if mine else blue, SIDES + " up")
    p.box("palla", (17, 12, 8.8), (17.8, 12.8, 9.6), white, SIDES + " up")
    p.write()


def pingpong():
    s = Sheet(64, 64, 8602)
    for y in range(32):
        for x in range(60):
            s.px(x, y, shade(hexc("#F2F4F2" if x in (0, 59) or y in (0, 31) or y in (15, 16) else "#2A5F8E"), 1.0 + 0.02 * ((x * 3 + y) % 3)))
    for y in range(8):
        for x in range(40):
            s.px(x, 34 + y, hexc("#F4F4F0") if y == 0 else shade(hexc("#2E3238"), 1.2) if (x + y) % 2 else (0, 0, 0, 0))
    smooth(s, 0, 44, 32, 60, "#4C525A", 1.15, 0.8)
    smooth(s, 40, 44, 48, 60, "#C23A32")
    smooth(s, 48, 44, 56, 60, "#C99A5E")
    smooth(s, 56, 44, 64, 52, "#F6F2E6")
    s.save("tavolo_pingpong")
    t = "tavolo_pingpong"
    p = Piece(t, t)
    top, net, leg, red, wood, white = R(t, 0, 0, 60, 32), R(t, 0, 34, 40, 42), R(t, 0, 44, 32, 60), R(t, 40, 44, 48, 60), R(t, 48, 44, 56, 60), R(t, 56, 44, 64, 52)
    p.box("piano", (0.5, 11.6, 0.8), (31.5, 12.4, 15.2), leg, ALL, {"up": top})
    p.box("rete", (16, 12.4, 0), (16, 14.6, 16), net, "east west")
    for k, (x, z) in enumerate(((3, 2), (27.6, 2), (3, 12.6), (27.6, 12.6))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.4, 11.6, z + 1.4), leg, SIDES)
    for k, x in enumerate((3, 27.6)):
        p.box("traversa_%d" % k, (x + 0.3, 3, 3.4), (x + 1.1, 3.8, 12.6), leg, "east west up down")
    for k, (x, z, a) in enumerate(((5, 5, 30), (25, 9, -40))):
        p.box("racchetta_%d" % k, (x, 12.4, z), (x + 2.6, 12.7, z + 2.6), red, SIDES + " up", turn=("y", a, (x, 12.4, z)))
        p.box("manico_%d" % k, (x + 0.9, 12.4, z + 2.6), (x + 1.7, 12.8, z + 4.4), wood, SIDES + " up", turn=("y", a, (x, 12.4, z)))
    p.box("pallina", (8.6, 12.4, 6.4), (9.3, 13.1, 7.1), white, SIDES + " up")
    p.write()


def banner():
    def sheet(d):
        d.rectangle((0, 0, 511, 191), fill="#FDF6DF")
        for k, c in enumerate(("#E2574C", "#F2B632", "#58A65C", "#3F8AC2")):
            d.rectangle((k * 128, 170, k * 128 + 127, 191), fill=c)
        middle(d, (0, 6, 512, 104), "GREST", BOLD, 104, "#2E6FA8")
        middle(d, (0, 104, 512, 164), "si gioca, si mangia, si canta", HAND, 34, "#C2483C")
        for k, (x, y, c) in enumerate(((52, 54, "#E2574C"), (462, 50, "#58A65C"))):  # two hands, painted by the children
            d.ellipse((x - 22, y - 14, x + 22, y + 30), fill=c)
            for j in range(4):
                d.rounded_rectangle((x - 20 + j * 11, y - 44 + abs(j - 1) * 5, x - 12 + j * 11, y + 4), 4, fill=c)
            d.rounded_rectangle((x + 16, y + 2, x + 40, y + 12), 4, fill=c)
    board("striscione_grest", sheet, 8603, 0.03, "#8B6A44", (128, 64))
    t = "striscione_grest"
    p = Piece(t, t, ao=False)
    pole = R(t, 0, 54, 128, 64)
    for k, x in enumerate((0.6, 46.2)):
        p.box("palo_%d" % k, (x, 0, 7.4), (x + 1.2, 31, 8.6), pole, SIDES + " up")
    p.box("telo", (1.8, 14, 8), (46.2, 30.6, 8.04), R(t, 0, 0, 128, 48), "north south")
    p.write()


def rail():
    s = Sheet(64, 64, 8604)
    smooth(s, 0, 0, 16, 16, "#B9BEC3", 1.2, 0.7)
    cloths = ("#8C3B3B", "#33506E", "#C8A24A", "#5B7A52", "#7A5B80", "#D7CDB8", "#40444C")
    for k, c in enumerate(cloths):
        x0, y0 = k % 4 * 16, 16 + k // 4 * 24
        for y in range(24):
            for x in range(16):
                s.px(x0 + x, y0 + y, shade(hexc(c), 1.12 - 0.008 * y - (0.12 if x % 5 == k % 5 else 0) - (0.1 if x in (0, 15) else 0)))
    smooth(s, 16, 0, 48, 16, "#B98B56", 1.1, 0.85)
    s.save("appenderia")
    t = "appenderia"
    p = Piece(t, t)
    steel, box = R(t, 0, 0, 16, 16), R(t, 16, 0, 48, 16)
    for k, x in enumerate((1, 30)):
        p.box("montante_%d" % k, (x, 0.6, 7.5), (x + 1, 24, 8.5), steel, SIDES + " up")
        p.box("piede_%d" % k, (x, 0, 3), (x + 1, 0.8, 13), steel, SIDES + " up")
    p.box("asta", (2, 22.6, 7.6), (30, 23.4, 8.4), steel, "north south up down")
    for k in range(9):
        c = k * 5 % 7
        cloth = R(t, c % 4 * 16, 16 + c // 4 * 24, c % 4 * 16 + 16, 40 + c // 4 * 24)
        x, low = 3 + k * 2.95, 6 + (k * 7) % 4
        p.box("capo_%d" % k, (x, low, 4.2 + k % 2 * 0.6), (x + 1.7, 21.6, 11.8 - k % 3 * 0.5), cloth, ALL)
        p.box("gruccia_%d" % k, (x + 0.7, 21.6, 7.8), (x + 1, 23.8, 8.2), steel, SIDES)
    p.box("scatola_scarpe", (19, 0, 3), (28, 4.4, 9), box, SIDES + " up")
    p.write()


def tea():
    s = Sheet(64, 64, 8605)
    smooth(s, 0, 0, 24, 32, "#C8CDD1", 1.3, 0.7)
    smooth(s, 24, 0, 32, 16, "#2B2D31")
    smooth(s, 32, 0, 48, 16, "#F4F1E8", 1.05, 0.9)
    smooth(s, 48, 0, 64, 16, "#9C5A2A")
    smooth(s, 32, 16, 64, 32, "#B0402F", 1.1, 0.85)
    smooth(s, 0, 32, 48, 64, "#C9B48A", 1.05, 0.9)
    s.save("tavolino_te")
    t = "tavolino_te"
    p = Piece(t, t)
    steel, black, cup, brew, blanket, top = R(t, 0, 0, 24, 32), R(t, 24, 0, 32, 16), R(t, 32, 0, 48, 16), R(t, 48, 0, 64, 16), R(t, 32, 16, 64, 32), R(t, 0, 32, 48, 64)
    p.box("piano", (0.6, 11, 2), (15.4, 11.8, 14), top, ALL)
    for k, (x, z) in enumerate(((1.2, 2.6), (13.8, 2.6), (1.2, 12.4), (13.8, 12.4))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1, 11, z + 1), steel, SIDES)
    p.box("bollitore", (2.2, 11.8, 5.4), (7.4, 19.4, 10.6), steel, SIDES + " up")
    p.box("coperchio", (2.8, 19.4, 6), (6.8, 20.2, 10), black, SIDES + " up")
    p.box("rubinetto", (4.4, 13, 4.2), (5.2, 13.8, 5.4), black, SIDES + " up down")
    for k, (x, z) in enumerate(((9, 4), (11.4, 4.6), (9.6, 7))):
        p.box("bicchiere_%d" % k, (x, 11.8, z), (x + 1.4, 13.8, z + 1.4), cup, SIDES, )
        p.box("te_%d" % k, (x + 0.2, 13.4, z + 0.2), (x + 1.2, 13.42, z + 1.2), brew, "up")
    p.box("coperte", (8.6, 11.8, 9.4), (14.6, 14.8, 13.4), blanket, SIDES + " up")
    p.write()


def bedding():
    s = Sheet(64, 64, 8606)
    rng = random.Random(8606)
    smooth(s, 0, 0, 64, 24, "#B98F5C", 1.05, 0.92)
    for x in range(0, 64, 13):
        for y in range(24):
            s.px(x, y, shade(hexc("#B98F5C"), 0.8))
    for y in range(24):  # a wool blanket with its stripes
        for x in range(64):
            c = "#6E7F8E" if (y // 4) % 3 else "#A5483C"
            s.px(x, 24 + y, shade(hexc(c), 1.0 + rng.uniform(-0.06, 0.06)))
    smooth(s, 0, 48, 24, 64, "#3E5A48", 1.15, 0.8)
    smooth(s, 24, 48, 40, 64, "#D8D2C2")
    smooth(s, 40, 48, 48, 64, "#A9B0B6", 1.25, 0.7)
    s.save("giaciglio")
    t = "giaciglio"
    p = Piece(t, t)
    card, wool, bag, pillow, steel = R(t, 0, 0, 64, 24), R(t, 0, 24, 64, 48), R(t, 0, 48, 24, 64), R(t, 24, 48, 40, 64), R(t, 40, 48, 48, 64)
    p.box("cartone_a", (0.5, 0, 2.4), (19, 0.5, 13.6), card, SIDES + " up")
    p.box("cartone_b", (16, 0.3, 2), (31, 0.8, 13), card, SIDES + " up", turn=("y", 3, (23, 0, 8)))
    p.box("riparo", (0.4, 0.5, 13.6), (17, 8.6, 14.2), card, ALL, turn=("x", -8, (8, 0, 14)))
    p.box("coperta", (8, 0.8, 3), (28.4, 2.4, 12.4), wool, SIDES + " up")
    p.box("piega", (6.4, 1.4, 3.2), (10.4, 3.2, 12.2), wool, SIDES + " up", turn=("z", 10, (8, 2, 8)))
    p.box("cuscino", (2, 0.6, 4.4), (6.4, 2.4, 10.8), pillow, SIDES + " up")
    p.box("borsone", (25.4, 0.6, 8.8), (30.8, 5.2, 13), bag, SIDES + " up", turn=("y", -8, (28, 0, 11)))
    p.box("thermos", (21, 0.4, 13), (22.6, 5.4, 14.6), steel, SIDES + " up")
    p.write()


def wreath():
    s = Sheet(64, 64, 8607)
    rng = random.Random(8607)
    for y in range(48):
        for x in range(48):
            s.px(x, y, shade(hexc(("#3F6A44", "#4C7A4E", "#35593A")[rng.randrange(3)]), 1.0))
    for _ in range(130):
        x, y, c = rng.randrange(1, 47), rng.randrange(1, 47), hexc(rng.choice(("#F6F3EA", "#F3E3B8", "#FFFFFF", "#D9C0CE")))
        for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0), (0, -1)):
            if x + dx < 48 and y + dy < 48:
                s.px(x + dx, y + dy, shade(c, 0.86 if not (dx or dy) else 1.0))
    smooth(s, 48, 0, 64, 32, "#5A3E6E", 1.12, 0.84)
    smooth(s, 48, 32, 64, 64, "#5C4630", 1.1, 0.8)
    s.save("corona_fiori")
    t = "corona_fiori"
    p = Piece(t, t)
    ribbon, wood = R(t, 48, 0, 64, 32), R(t, 48, 32, 64, 64)
    for k, a in enumerate(range(0, 360, 45)):  # eight pieces in a ring, each turned a little more
        p.box("ghirlanda_%d" % k, (5.4, 22.2, 5.4), (10.6, 26, 8.6), R(t, k % 4 * 12, k // 4 * 20, k % 4 * 12 + 12, k // 4 * 20 + 14), ALL, turn=("z", a if a <= 180 else a - 360, (8, 17.4, 7)))
    for k, (x, a) in enumerate(((3, 6), (12, -6))):
        p.box("gamba_%d" % k, (x, 0, 8.8), (x + 1, 21, 9.8), wood, SIDES, turn=("z", a, (x, 10, 9)))
    p.box("dietro", (7.5, 0, 12), (8.5, 19, 13), wood, SIDES, turn=("x", 14, (8, 10, 12)))
    p.box("nastro", (6.6, 5.6, 5.2), (9.4, 13, 5.4), ribbon, ALL)
    p.box("nastro_b", (4.4, 6.6, 5), (6.6, 12.6, 5.2), ribbon, ALL, turn=("z", -14, (6, 12, 5)))
    p.write()


def mural():
    """What the children of the youth centre have painted (phase 23 [CC-44]): the sea, the salt pans, a mill with five sails, themselves; on a board three metres wide, with the pots at its foot."""
    from gen_paese import HAND, board, middle
    t = "murale_ragazzi"

    def draw(d):
        for y in range(256):  # the sky, brushed by more than one hand
            k = y / 255
            d.line((0, y, 383, y), fill=tuple(int(a * (1 - k) + b * k) for a, b in zip((104, 178, 224), (196, 226, 236))))
        d.ellipse((300, 14, 356, 70), fill="#F6C93A")
        for k in range(10):
            a = math.pi * k / 5
            d.line((328 + 34 * math.cos(a), 42 + 34 * math.sin(a), 328 + 48 * math.cos(a), 42 + 48 * math.sin(a)), fill="#F6C93A", width=7)
        d.polygon([(0, 150), (60, 118), (130, 142), (190, 104), (250, 146), (383, 128), (383, 170), (0, 170)], fill="#7FA66A")  # Erice, more or less
        d.rectangle((0, 164, 383, 255), fill="#2F8FB8")
        for k in range(16):
            d.arc((k * 26 - 10, 170 + (k % 3) * 20, k * 26 + 18, 186 + (k % 3) * 20), 180, 360, fill="#DFF2F6", width=5)
        for k, c in enumerate(("#F2D6DA", "#F7F4EC", "#E9B8C4")):  # the pans, each of its colour
            d.polygon([(20 + k * 50, 196), (62 + k * 50, 196), (54 + k * 50, 232), (8 + k * 50, 232)], fill=c)
        d.polygon([(36, 168), (74, 168), (68, 96), (44, 96)], fill="#F4EDDC"), d.polygon([(40, 98), (72, 98), (56, 76)], fill="#B5482E")
        for k in range(5):  # five sails: it looks better like that
            a = math.pi * 2 * k / 5 + 0.3
            d.line((56, 104, 56 + 46 * math.cos(a), 104 + 46 * math.sin(a)), fill="#5A3B22", width=6)
        for k, (skin, cloth, hair) in enumerate((("#E0AC84", "#D8413A", "#2B2320"), ("#8A5A3C", "#F2C230", "#1E1814"), ("#F0C8A4", "#3F8552", "#C98A3A"), ("#C98F68", "#7A4FA0", "#3A261A"), ("#E8B890", "#E5872B", "#5A3420"))):
            x = 186 + k * 38
            d.rectangle((x, 176, x + 20, 214), fill=cloth), d.ellipse((x - 1, 150, x + 21, 178), fill=skin), d.pieslice((x - 3, 144, x + 23, 174), 180, 360, fill=hair)
            d.line((x + 20, 184, x + 38, 184), fill=skin, width=6), d.rectangle((x + 2, 214, x + 8, 234), fill="#3A4668"), d.rectangle((x + 12, 214, x + 18, 234), fill="#3A4668")
            d.ellipse((x + 5, 160, x + 8, 164), fill="#1B1C20"), d.ellipse((x + 12, 160, x + 15, 164), fill="#1B1C20"), d.arc((x + 5, 162, x + 15, 172), 20, 160, fill="#8A2A2A", width=3)
        middle(d, (180, 236, 380, 256), "siamo noi", HAND, 19, "#F7F4EC")
        d.rectangle((0, 260, 95, 323), fill="#9A7A4E")
        for k, c in enumerate(("#D8413A", "#F2C230", "#2F8FB8", "#3F8552")):
            d.rectangle((100 + k * 30, 260, 128 + k * 30, 288), fill=c)
        d.rectangle((224, 260, 252, 288), fill="#C9CED2")
    board(t, draw, 8608, 0.02, "#8A6A42", (96, 96))
    draft.SIZES[t] = 96
    p = Piece(t, t, ao=False)
    wood, tin = R(t, 0, 65, 24, 80), R(t, 56, 65, 63, 72)
    p.box("tavola", (0.6, 3, 9), (47.4, 30.6, 10), wood, "south east west up down", {"south": wood})
    p.elements[-1]["faces"]["north"] = {"uv": [0, 0, 16, 16 * 64 / 96], "texture": "#0"}
    for k, x in enumerate((3, 23, 43)):
        p.box("montante_%d" % k, (x, 0, 10), (x + 2, 31, 11.6), wood, "north south east west up"), p.box("puntone_%d" % k, (x + 0.4, 0, 12.6), (x + 1.6, 20, 13.8), wood, "north south east west", turn=("x", 12, (x + 1, 0, 13)))
    for k, x in enumerate((8, 13, 33, 38)):
        p.box("latta_%d" % k, (x, 0, 4 + k % 2), (x + 3, 3.2, 7 + k % 2), tin, "north south east west"), p.box("vernice_%d" % k, (x + 0.2, 2.9, 4.2 + k % 2), (x + 2.8, 3.1, 6.8 + k % 2), R(t, 25 + (k * 7.5), 65, 31 + (k * 7.5), 71), "up")
    p.box("pennello", (12.2, 3, 5.2), (12.8, 3.6, 9), wood, SIDES + " up", turn=("y", 20, (12.5, 3, 7)))
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "oratorio")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    football()
    pingpong()
    banner()
    rail()
    tea()
    bedding()
    wreath()
    mural()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
