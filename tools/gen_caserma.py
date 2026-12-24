#!/usr/bin/env python3
"""
What stands inside a fire station (phase 26 [VF-1, VF-39, VF-40, VF-42]): the bunk beds, the lockers, the coats on their pegs, the bottles of air, the rolled hoses, the desk of the operations room and the map of the province
on its wall, the pole, the wall bars and the mats, the case with the old helmet, the gong, the stone for the fallen, the leaves of the doors and the name over them. No coat of arms.

    python tools/gen_caserma.py                    draws the textures and writes the drafts (.../block/caserma)
    python tools/blockbench_mcp.py porta caserma   takes them through the MCP: project, checks, exports
"""
import json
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

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
C, MAP, NAME = "caserma", "mappa_operativa", "insegna_caserma"
draft.SIZES.update({C: 96, MAP: (128, 96), NAME: (160, 32), "stele_caduti": 64, "pompieri": 64})
PROVINCE = os.path.join(ROOT, "src", "features", "core", "main", "resources", "data", "trapani_mafia", "comuni", "provincia.json")


def textures():
    rng = random.Random(2630)
    s = Sheet(96, 96, 9300)
    for k, (colour, top, low, spread) in enumerate((("#C22A22", 1.08, 0.84, 0.012), ("#B9BEC4", 1.1, 0.84, 0.012), ("#33363C", 1.12, 0.84, 0.02), ("#C9A53E", 1.14, 0.8, 0.02), ("#2F5C9A", 1.08, 0.88, 0.03), ("#E9BE28", 1.1, 0.84, 0.012))):
        smooth(s, 16 * k, 0, 16 * k + 16, 16, colour, top, low, spread=spread)
    for y in range(16):
        for x in range(16):
            band = 5 <= y <= 6 or 11 <= y <= 12  # the cloth of the coats, with its two strips that shine
            s.px(x, 16 + y, hexc("#D8E04A") if band and x % 8 else shade(hexc("#28303E"), 0.86 + 0.2 * ((x * 3 + y) % 7 == 0) + rng.random() * 0.12))
            s.px(16 + x, 16 + y, shade(hexc("#C08A4E"), 0.84 + 0.22 * (((y // 2) * 7 + x // 5) % 3) / 2 + rng.random() * 0.06))  # wood
            far = math.hypot(x - 7.5, y - 7.5)  # a rolled hose seen from its side
            s.px(32 + x, 16 + y, (0, 0, 0, 0) if far > 7.6 else hexc("#3A3C42") if far < 1.8 else shade(hexc("#DDD7C4"), 0.72 if int(far * 1.4) % 2 else 1.0))
            s.px(48 + x, 16 + y, (0, 0, 0, 0) if far > 7.6 else hexc("#3A3C42") if far < 1.8 else shade(hexc("#B8392E"), 0.72 if int(far * 1.4) % 2 else 1.0))
            s.px(64 + x, 16 + y, shade(hexc("#5E7FA8"), 1.1 if (x + y) % 5 == 0 else 0.94 if y % 4 == 3 else 1.0))  # the blanket
            s.px(80 + x, 16 + y, shade(hexc("#EFEDE4"), 0.94 + rng.random() * 0.08))  # sheets, paper
    screens = [("#10212E", "#3FB56B"), ("#15202A", "#E08A2E"), ("#0F1E2C", "#5AA9E0")]
    for k, (back, ink) in enumerate(screens):  # the screens of the desk: a map with dots, a list, bars
        for y in range(12):
            for x in range(16):
                on = (math.sin(x * 1.3 + 2) + math.cos(y * 1.7) > 1.1) if k == 0 else (y % 2 == 1 and x > 1 and x < 6 + (y * 5) % 9) if k == 1 else (x % 3 != 2 and y > 11 - (x * 7) % 9 and y < 11)
                s.px(16 * k + x, 32 + y, hexc(ink) if on else hexc("#E23A2E") if k == 0 and (x, y) in ((5, 4), (11, 8)) else shade(hexc(back), 1.0 + 0.3 * (x == 0 or y == 0)))
    for y in range(12):  # the keys, the vents of a locker, the name on it
        for x in range(16):
            s.px(48 + x, 32 + y, shade(hexc("#3C3F46"), 1.35 if x % 2 and y % 2 else 0.8))
            s.px(64 + x, 32 + y, shade(hexc("#C22A22"), 0.6 if 2 <= y <= 6 and y % 2 == 0 and 4 <= x <= 11 else 0.8 if x in (0, 15) else 1.0) if not (8 <= y <= 10 and 5 <= x <= 10) else hexc("#F2F1EC"))
            s.px(80 + x, 32 + y, (150, 172, 180, 90) if 0 < x < 15 and 0 < y < 11 and (x + y) % 9 else shade(hexc("#B9BEC4"), 1.0))
    smooth(s, 0, 48, 32, 64, "#2F6FA8", 1.05, 0.9, spread=0.03)  # the mat
    for x in range(32):
        for y in (48, 63):
            s.px(x, y, hexc("#1E4A74"))
    smooth(s, 32, 48, 48, 64, "#F0EEE6", 1.04, 0.94, spread=0.01)
    smooth(s, 48, 48, 64, 64, "#6E4A2A", 1.1, 0.8, spread=0.05)  # old leather
    s.save(C)
    province()

    def words(d):
        d.rectangle((0, 0, 639, 127), fill="#B8261E")
        d.rectangle((8, 8, 631, 119), outline="#F4EFE2", width=5)
        middle(d, (0, 10, 640, 118), "VIGILI DEL FUOCO", BOLD, 60, "#F4EFE2")
    board(NAME, words, 9301, 0.02, "#7A1A16", size=(160, 32))

    def stone(d):
        d.rectangle((0, 0, 255, 255), fill="#E6E1D6")
        for k in range(26):
            d.line((rng.randrange(256), rng.randrange(256), rng.randrange(256), rng.randrange(256)), fill="#D6CFC2", width=2)
        middle(d, (0, 60, 256, 100), "AI NOSTRI", BOLD, 30, "#6E675A")
        middle(d, (0, 104, 256, 144), "CADUTI", BOLD, 40, "#6E675A")
    board("stele_caduti", stone, 9302, 0.02, "#BDB6A8")


def province():
    """The map of the operations room: the twenty-five towns as they are, the stations as lamps, two calls that blink."""
    from PIL import Image, ImageDraw
    towns = json.load(open(PROVINCE, encoding="utf-8"))["comuni"]
    x0, z0, x1, z1 = -18_500, -9_800, 49_000, 45_500  # the mainland and the near islands
    big = Image.new("RGB", (1024, 768), "#0E1B28")
    d = ImageDraw.Draw(big)
    k = min(1024 / (x1 - x0), 768 / (z1 - z0)) * 0.94
    ox, oz = (1024 - (x1 - x0) * k) / 2, (768 - (z1 - z0) * k) / 2
    at = lambda x, z: (ox + (x - x0) * k, oz + (z - z0) * k)  # noqa: E731
    for n in range(0, 1024, 64):
        d.line((n, 0, n, 768), fill="#13283A", width=2)
        d.line((0, n, 1024, n), fill="#13283A", width=2)
    for i, t in enumerate(towns):
        for ring_ in t["anelli"]:
            pts = [at(ring_[j], ring_[j + 1]) for j in range(0, len(ring_) - 1, 2)]
            if len(pts) > 2 and all(-400 < p[0] < 1424 for p in pts):
                d.polygon(pts, fill=("#234A3C", "#28543F", "#1F4438")[i % 3], outline="#4F8F74")
    for x, z in ((5738, 825), (214, 450), (-2050, 12643), (-6667, 24690), (22798, 39870), (39718, 5223), (6103, 40827), (24659, 22761)):
        px, py = at(x, z)
        d.ellipse((px - 15, py - 15, px + 15, py + 15), fill="#F2D24A", outline="#FFFFFF", width=4)
    for x, z in ((12_800, -4_200), (15_300, 30_500)):
        px, py = at(x, z)
        d.ellipse((px - 20, py - 20, px + 20, py + 20), fill="#E23A2E", outline="#FFB4A8", width=5)
    small = big.resize((128, 96), Image.BOX)
    s = Sheet(128, 96, 9303)
    for y in range(96):
        for x in range(128):
            edge = x in (0, 1, 126, 127) or y in (0, 1, 94, 95)
            s.px(x, y, hexc("#8A9098") if edge else (*small.getpixel((x, y)), 255))
    s.save(MAP)


q = lambda x, y, w=16, h=16: R(C, x, y, x + w, y + h)  # noqa: E731
RED, STEEL, DARK, BRASS, BLUE, YELLOW = (q(16 * k, 0) for k in range(6))
CLOTH, WOOD, HOSE, HOSE_RED, BLANKET, SHEET = (q(16 * k, 16) for k in range(6))
SCREEN_A, SCREEN_B, SCREEN_C, KEYS, LOCKER, GLASS = (q(16 * k, 32, 16, 12) for k in range(6))
MAT, WHITE, LEATHER = q(0, 48, 32, 16), q(32, 48), q(48, 48)


def deep(p, by=16):
    """The second row of cells of a piece is towards who uses it, where z is less than nothing."""
    for e in p.elements:
        e["from"][2], e["to"][2] = round(e["from"][2] - by, 3), round(e["to"][2] - by, 3)
        if "rotation" in e:
            e["rotation"]["origin"][2] = round(e["rotation"]["origin"][2] - by, 3)
    p.write()


def helmet(p, name, x, y, z, paint=RED):
    p.box(name + "_calotta", (x, y, z), (x + 4.4, y + 2.6, z + 4.8), paint, ALL)
    p.box(name + "_cresta", (x + 1.8, y + 2.6, z + 0.4), (x + 2.6, y + 3.3, z + 4.4), paint, SIDES + " up")
    p.box(name + "_visiera", (x - 0.2, y, z - 1), (x + 4.6, y + 0.6, z), DARK, ALL)
    p.box(name + "_banda", (x - 0.05, y + 0.7, z - 0.05), (x + 4.45, y + 1.3, z + 4.85), YELLOW, SIDES)


def bunk():
    p = Piece("letto_castello", C)
    for k, (x, z) in enumerate(((0.6, 0.6), (14.2, 0.6), (0.6, 30.2), (14.2, 30.2))):
        for n in range(2):
            p.box("montante_%d%d" % (k, n), (x, 14.5 * n, z), (x + 1.2, 14.5 * (n + 1), z + 1.2), STEEL, SIDES + " up")
    for n, y in enumerate((5.4, 19.4)):
        for h in range(2):  # two halves: one for each cell
            p.box("rete_%d%d" % (n, h), (1, y, 0.8 + 15.2 * h), (15, y + 0.8, 16 + 15.2 * h), DARK, ALL)
            p.box("materasso_%d%d" % (n, h), (1.4, y + 0.8, 1.2 + 14.8 * h), (14.6, y + 3.0, 16 + 14.8 * h), SHEET, ALL)
        p.box("coperta_%d_a" % n, (1.1, y + 1.6, 1.4), (14.9, y + 3.5, 16), BLANKET, ALL)
        p.box("coperta_%d_b" % n, (1.1, y + 1.6, 16), (14.9, y + 3.5, 22), BLANKET, ALL)
        p.box("cuscino_%d" % n, (3, y + 3.0, 24.4), (13, y + 4.8, 30), SHEET, ALL)
        for k, z in enumerate((0.8, 30.4)):
            p.box("testata_%d%d" % (n, k), (1.8, y + 5.2, z), (14.2, y + 6.0, z + 0.8), STEEL, ALL)
    for n in range(5):
        p.box("piolo_%d" % n, (1.8, 7 + 3 * n, 0.2), (6.6, 7.7 + 3 * n, 0.9), STEEL, ALL)
    p.box("scaletta", (6.6, 6, 0.2), (7.4, 23, 0.9), STEEL, ALL)
    deep(p)


def lockers():
    p = Piece("armadietti_vvf", C)
    for k in range(3):
        x = 0.6 + 10.3 * k
        for n in range(2):
            p.box("corpo_%d%d" % (k, n), (x, 1.4 + 12.8 * n, 6), (x + 10, 14.2 + 12.8 * n, 15.6), STEEL, SIDES + " up down")
        p.box("anta_%d" % k, (x + 0.4, 2, 5.5), (x + 9.6, 26.4, 6), LOCKER, ALL)
        p.box("maniglia_%d" % k, (x + 8, 13, 5.1), (x + 8.8, 15.6, 5.5), DARK, ALL)
    p.box("zoccolo", (0.8, 0, 6.4), (31.2, 1.4, 15.4), DARK, SIDES)
    helmet(p, "elmo_a", 3.4, 27, 8.4)
    helmet(p, "elmo_b", 13.8, 27, 8.8, YELLOW)
    p.box("borsa", (22, 27, 7.6), (30, 30.6, 13.6), BLUE, ALL)
    p.write()


def coats():
    """The coats on their pegs over the boots, ready to be jumped into."""
    p = Piece("divise_appese", C)
    p.box("tavola", (0.4, 24, 14.6), (31.6, 27, 15.6), WOOD, ALL)
    p.box("mensola", (0.4, 27, 9.6), (31.6, 28, 15.6), WOOD, ALL)
    p.box("panca", (0.4, 0.2, 11.4), (31.6, 1.0, 15.6), WOOD, ALL)
    for k in range(4):
        x = 0.9 + 7.8 * k
        p.box("piolo_%d" % k, (x + 2.9, 24.6, 12.4), (x + 3.7, 25.4, 14.6), STEEL, ALL)
        p.box("giacca_%d" % k, (x, 12.6, 11.6), (x + 6.6, 24.6, 14.5), CLOTH, ALL)
        for m, dx in enumerate((-0.5, 5.6)):
            p.box("manica_%d%d" % (k, m), (x + dx, 13.6, 12), (x + dx + 1.6, 23.8, 14.2), CLOTH, SIDES + " down")
        p.box("cerniera_%d" % k, (x + 3, 13, 11.5), (x + 3.6, 24, 11.6), YELLOW, "north")
        p.box("calzoni_%d" % k, (x + 0.6, 4.4, 11.4), (x + 6, 7.6, 14.6), CLOTH, ALL)
        for m, dx in enumerate((0.5, 3.6)):
            p.box("stivale_%d%d" % (k, m), (x + dx, 1.0, 11.0), (x + dx + 2.6, 4.8, 14.6), DARK, ALL)
            p.box("punta_%d%d" % (k, m), (x + dx, 1.0, 9.2), (x + dx + 2.6, 2.8, 11.0), DARK, ALL)
        helmet(p, "elmo_%d" % k, x + 1.2, 28, 10, RED if k != 1 else YELLOW)
    p.write()


def bottles():
    p = Piece("rastrelliera_bombole", C)
    for k, x in enumerate((0.6, 30.2)):
        p.box("fianco_%d" % k, (x, 0, 7), (x + 1.2, 28, 15.6), RED, ALL)
    for n, y in enumerate((0.8, 13.6)):
        p.box("ripiano_%d" % n, (1.8, y, 7.4), (30.2, y + 0.8, 15.4), STEEL, ALL)
        p.box("fermo_%d" % n, (1.8, y + 6.4, 7.4), (30.2, y + 7.2, 8), STEEL, ALL)
        for k in range(5):
            cx = 4.8 + 5.6 * k
            tondo(p, "bombola_%d%d" % (n, k), cx, 11.4, 2.1, y + 0.8, y + 8.6, YELLOW, (C, 80, 0))
            p.box("valvola_%d%d" % (n, k), (cx - 0.7, y + 8.6, 10.7), (cx + 0.7, y + 10.2, 12.1), DARK, ALL)
    p.write()


def hoses():
    p = Piece("scaffale_manichette", C, ao=False)
    for k, x in enumerate((0.4, 15.4, 30.4)):
        p.box("montante_%d" % k, (x, 0, 8), (x + 1.2, 30, 15.6), STEEL, ALL)
    for n, y in enumerate((1, 10.6, 20.2)):
        p.box("ripiano_%d" % n, (0.6, y, 8), (31.4, y + 0.8, 15.6), STEEL, ALL)
        for k in range(4):
            x = 1.9 + 7.4 * k + (0.4 if k > 1 else 0)
            paint = HOSE_RED if (n + k) % 3 == 0 else HOSE
            for m, z in enumerate((8.8, 12.4)):
                p.box("rotolo_%d%d%d" % (n, k, m), (x, y + 0.8, z), (x + 6.4, y + 7.2, z + 2.6), paint, "north south")
                p.box("dorso_%d%d%d" % (n, k, m), (x + 0.6, y + 6.3, z + 0.05), (x + 5.8, y + 6.9, z + 2.55), WHITE if paint is HOSE else RED, "up")
    p.write()


def desk():
    """The desk of who answers and sends: three screens, the keys, the microphone, the telephone."""
    p = Piece("consolle_operativa", C)
    for n in range(3):  # a slice for each cell
        p.box("piano_%d" % n, (16 * n, 11, 1), (16 * n + 16, 12.2, 15), WHITE, ALL)
        p.box("fronte_%d" % n, (16 * n, 3, 13), (16 * n + 16, 11, 14), BLUE, ALL)
    for k, x in enumerate((0.8, 45.2)):
        p.box("gamba_%d" % k, (x, 0, 2), (x + 2, 11, 14), DARK, ALL)
    for k, (screen, turn) in enumerate(((SCREEN_A, 14), (SCREEN_B, 0), (SCREEN_C, -14))):
        x = 2.4 + 15.2 * k
        p.box("piede_%d" % k, (x + 5.4, 12.2, 9.4), (x + 7.4, 14.6, 10.8), DARK, ALL)
        p.box("schermo_%d" % k, (x, 14.2, 9), (x + 12.8, 23.4, 10), DARK, ALL, {"north": screen}, turn=("y", turn, (x + 6.4, 14, 9.5)))
    for k, x in enumerate((6, 21)):
        p.box("tastiera_%d" % k, (x, 12.2, 3), (x + 9, 12.8, 6.4), DARK, ALL, {"up": KEYS})
    p.box("telefono", (33, 12.2, 3), (39, 13.8, 8), DARK, ALL, {"up": KEYS})
    p.box("cornetta", (33.4, 13.8, 3.4), (35, 15, 7.6), RED, ALL)
    p.box("radio", (41, 12.2, 5), (47, 17, 11), DARK, ALL, {"north": KEYS})
    p.box("microfono", (43.4, 12.2, 2), (44.2, 18, 2.8), STEEL, ALL, turn=("x", -18, (44, 12, 2.4)))
    p.box("microfono_testa", (43, 17.6, 0.2), (44.6, 19.4, 1.8), DARK, ALL)
    p.box("cuffia", (16.4, 12.3, 7), (19.4, 13.4, 9.6), DARK, ALL)
    p.write()


def wall_map():
    p = Piece("mappa_operativa", MAP, C, ao=False)
    for y in range(3):
        for x in range(4):  # a piece of it in each cell
            p.box("mappa_%d%d" % (x, y), (16 * x, 16 * y, 15), (16 * x + 16, 16 * y + 16, 15.8), STEEL, ALL, {"north": R(MAP, 128 - 32 * (x + 1), 32 * (2 - y), 128 - 32 * x, 32 * (2 - y) + 32)})
    p.write()


def pole():
    p = Piece("palo_discesa", C)
    tondo(p, "palo", 8, 8, 1.3, 0, 16, BRASS)
    p.write()


def bars():
    p = Piece("spalliera_palestra", C)
    for k, x in enumerate((0.4, 15.2, 30)):
        for n in range(2):
            p.box("montante_%d%d" % (k, n), (x, 16 * n, 12.6), (x + 1.6, 16 * n + 16, 15.8), WOOD, ALL)
    for n in range(10):
        p.box("staggio_%d" % n, (2, 1.6 + 3 * n, 13), (30, 2.7 + 3 * n, 14.2), WOOD, ALL)
    p.write()


def mat():
    p = Piece("tappeto_palestra", C)
    p.box("tappeto_a", (0.6, 0, 1), (16, 1.6, 15), MAT, ALL, {"up": q(0, 48)})
    p.box("tappeto_b", (16, 0, 1), (31.4, 1.6, 15), MAT, ALL, {"up": q(16, 48)})
    p.write()


def fallen():
    """The stone in the yard: no names; a lamp that is always lit, the laurel of the fourth of December."""
    t = "stele_caduti"
    p = Piece(t, t, C, "pompieri", ao=False)
    side = R(t, 0, 0, 16, 16)
    p.box("gradino", (0, 0, 1), (32, 3, 16), side, ALL)
    p.box("base", (4, 3, 5), (28, 7, 15), side, ALL)
    p.box("stele_a", (7, 7, 8), (25, 26, 13), side, ALL, {"north": R(t, 6, 6, 58, 52)})
    p.box("stele_b", (7, 26, 8), (25, 41, 13), side, ALL)
    p.box("cimasa", (6, 41, 7.2), (26, 43, 13.8), side, ALL)
    leaf = R("pompieri", 16, 24, 32, 40)
    for n in range(12):  # the wreath
        a = 2 * math.pi * n / 12
        cx, cy = 16 + 5.4 * math.cos(a), 32.4 + 5.4 * math.sin(a)
        p.box("alloro_%d" % n, (cx - 1.7, cy - 1.2, 7.1), (cx + 1.7, cy + 1.2, 8), leaf, ALL, turn=("z", round(math.degrees(a)) + 90, (cx, cy, 7.5)))
    p.box("nastro", (14.4, 24.6, 7.2), (17.6, 27.6, 7.6), RED, ALL)
    p.box("lampada_base", (21, 7, 5.4), (24, 7.8, 8), DARK, ALL)
    p.box("lampada", (21.4, 7.8, 5.6), (23.6, 11.6, 7.8), YELLOW, ALL)
    p.box("lampada_tappo", (21, 11.6, 5.4), (24, 12.4, 8), DARK, ALL)
    p.write()


def relics():
    """What was used a hundred years ago, behind its glass: the brass helmet, the leather bucket, the axe."""
    p = Piece("vetrina_storica", C, ao=False)
    p.box("mobile", (0.6, 0, 4), (31.4, 10, 15.6), WOOD, ALL)
    p.box("fondo", (1, 10, 14.8), (31, 29, 15.6), SHEET, ALL)
    p.box("tetto", (0.6, 29, 4), (31.4, 30.4, 15.6), WOOD, ALL)
    for k, (x, z) in enumerate(((0.6, 4), (30.4, 4), (0.6, 14.4), (30.4, 14.4))):
        p.box("spigolo_%d" % k, (x, 10, z), (x + 1, 29, z + 1), DARK, SIDES)
    p.box("vetro_a", (1.6, 10, 4.2), (16, 29, 4.22), GLASS, "north south")
    p.box("vetro_b", (16, 10, 4.2), (30.4, 29, 4.22), GLASS, "north south")
    helmet(p, "elmo", 4, 12, 8, BRASS)
    p.box("sostegno", (3.4, 10, 7.6), (9, 12, 13), LEATHER, ALL)
    tondo(p, "secchio", 16, 10.4, 3.2, 10, 16.4, LEATHER, (C, 48, 48))
    p.box("secchio_manico", (13, 19.4, 10), (19, 20.2, 10.8), LEATHER, ALL)
    for k, x in enumerate((12.8, 18.4)):
        p.box("secchio_attacco_%d" % k, (x, 16, 10), (x + 0.8, 20, 10.8), LEATHER, SIDES)
    p.box("ascia_manico", (26, 10.6, 13.4), (27, 26, 14.4), WOOD, ALL, turn=("z", 12, (26, 18, 14)))
    p.box("ascia_ferro", (22.6, 23.6, 13.2), (28.6, 26.6, 14.6), STEEL, ALL, turn=("z", 12, (26, 18, 14)))
    p.write()


def gong():
    p = Piece("gong_caserma", C)
    p.box("tavoletta", (3, 2, 15), (13, 15, 16), WOOD, ALL)
    p.box("braccio", (7.4, 12.4, 12), (8.6, 13.4, 15), DARK, ALL)
    for k, (r, z) in enumerate(((4.2, 12.6), (3.4, 11.9), (1.6, 11.4))):
        half = r * 0.414
        for m, (dx, dy, turn) in enumerate(((r, half, 0), (half, r, 0), (r, half, 45), (half, r, 45))):
            p.box("gong_%d%d" % (k, m), (8 - dx, 7 - dy, z - 0.02 * m), (8 + dx, 7 + dy, z + 0.8 - 0.02 * m), BRASS, ALL, turn=("z", turn, (8, 7, z)) if turn else None)
    p.box("mazzuolo", (12.6, 3, 13.6), (13.4, 10, 14.4), WOOD, ALL)
    p.box("mazzuolo_testa", (12.1, 1.4, 13.1), (13.9, 3.4, 14.9), LEATHER, ALL)
    p.write()


def leaf():
    """The leaf of a garage door folded back against its pier, four blocks high."""
    p = Piece("anta_rimessa", C)
    for n in range(4):
        y = 16 * n
        for k, (x, a, b) in enumerate(((0.4, 0.2, 15.8), (3.0, 0.8, 15.2))):
            p.box("pannello_%d%d" % (n, k), (x, y, a), (x + 2, y + 16, b), RED, ALL)
        if n == 2:
            p.box("vetro", (5.0, y + 3, 2.6), (5.06, y + 13, 13.4), GLASS, "east west")
            p.box("vetro_dietro", (0.32, y + 3, 2.6), (0.38, y + 13, 13.4), GLASS, "east west")
        if n == 1:
            p.box("banda", (5.0, y + 2, 0.8), (5.08, y + 7, 15.2), WHITE, "east")
        for k, z in enumerate((0.6, 14.6)):
            p.box("cerniera_%d%d" % (n, k), (2.4, y + 6, z), (3.0, y + 9, z + 0.8), DARK, ALL)
    p.write()


def sign():
    p = Piece("insegna_caserma", NAME, C, ao=False)
    for x in range(5):
        p.box("lettere_%d" % x, (16 * x, 1, 14.6), (16 * x + 16, 15, 15.6), RED, ALL, {"north": R(NAME, 160 - 32 * (x + 1), 0, 160 - 32 * x, 32)})
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "caserma")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (bunk, lockers, coats, bottles, hoses, desk, wall_map, pole, bars, mat, fallen, relics, gong, leaf, sign):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
