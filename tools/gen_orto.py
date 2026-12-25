#!/usr/bin/env python3
"""
The kitchen garden (phase 25): eight vegetables of the west of Sicily in the four stages of their life, each on its square of dug earth; the earth with nothing in it, the weeds, the sign of the plot, the
tank for the water with its tap, the box of the compost, the low fence of canes.

    python tools/gen_orto.py                    draws the textures and writes the drafts (.../block/orto)
    python tools/blockbench_mcp.py porta orto   takes them through the MCP: project, checks, exports
"""
import copy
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

draft.SIZES.update({"orto": 64, "orto_foglie": 64, "cartello_orto": 64})
ORTAGGI = ("pomodori", "melanzane", "zucchine", "basilico", "fave", "lattuga", "aglio", "carciofi")
LEAF = {"pomodori": "#4F8A3A", "melanzane": "#5E8A4A", "zucchine": "#4C8A42", "basilico": "#3E9A38", "fave": "#6FA05A", "lattuga": "#8CC152", "aglio": "#7FA86A", "carciofi": "#8FA68A"}


def textures():
    rng = random.Random(2501)
    s = Sheet(64, 64, 8901)
    for y in range(16):  # dug earth in furrows, and the same when it is wet
        for x in range(16):
            ridge = 1.12 if x % 5 in (1, 2) else 0.86
            s.px(x, y, shade(hexc("#8A5A3A"), ridge * (0.92 + rng.random() * 0.16)))
            s.px(16 + x, y, shade(hexc("#5C3A26"), ridge * (0.92 + rng.random() * 0.16)))
    smooth(s, 32, 0, 48, 16, "#C9A15E", 1.1, 0.8)   # canes
    smooth(s, 48, 0, 64, 16, "#7C5232", 1.12, 0.84)  # boards
    for k, c in enumerate(("#D8362B", "#5A2A6E", "#3F7A34", "#E9B93A", "#F3F0E4", "#8DB25A", "#8A6A9A", "#EFE6CF")):  # what is ripe, what is in flower
        for y in range(8):
            for x in range(8):
                s.px(k * 8 + x, 16 + y, shade(hexc(c), 1.18 if (x, y) in ((2, 2), (3, 2), (2, 3)) else 1.06 - 0.025 * y))
    smooth(s, 0, 24, 32, 56, "#2F6E8E", 1.14, 0.78)  # the tank
    smooth(s, 32, 24, 40, 32, "#C6A050")
    smooth(s, 40, 24, 48, 32, "#3A3F45")
    for y in range(16):  # half rotten leaves
        for x in range(16):
            s.px(32 + x, 32 + y, shade(hexc(rng.choice(("#5B4328", "#6E5230", "#4B5A2C", "#7A4A2A", "#3F3420"))), 0.9 + rng.random() * 0.2))
    s.save("orto")
    s = Sheet(64, 64, 8902)
    for k, one in enumerate(ORTAGGI):  # a clump of leaves for each, with holes between them
        x0, y0, c = k % 4 * 16, k // 4 * 16, LEAF[one]
        for y in range(16):
            for x in range(16):
                r = rng.random()
                if one == "aglio":
                    on = (x * 3 + y // 5) % 4 == 0
                elif one == "lattuga":
                    on = r < 0.97
                elif one == "carciofi":
                    on = abs(x - 7.5) < 1.2 + (15 - y) * 0.1 or (y + abs(x - 8)) % 4 < 2 and r < 0.86
                else:
                    on = ((x // 2 + y // 2) % 3 != 0 or r < 0.35) and r < 0.93
                s.px(x0 + x, y0 + y, shade(hexc(c), 0.78 + rng.random() * 0.42 + (0.1 if y < 4 else 0)) if on else (0, 0, 0, 0))
    for y in range(16):  # weeds; dry leaves
        for x in range(16):
            s.px(x, 32 + y, shade(hexc("#9AA04A"), 0.8 + rng.random() * 0.4) if (x * 5 + y) % 7 < 3 and rng.random() < 0.8 else (0, 0, 0, 0))
            s.px(16 + x, 32 + y, shade(hexc("#C2A052"), 0.8 + rng.random() * 0.4) if (x * 3 + y // 5) % 4 == 0 else (0, 0, 0, 0))
    s.save("orto_foglie")


def swatch(k):
    return R("orto", k * 8, 16, k * 8 + 8, 24)


def leaf(one):
    if one == "secco":
        return R("orto_foglie", 16, 32, 32, 48)
    if one == "erbacce":
        return R("orto_foglie", 0, 32, 16, 48)
    k = ORTAGGI.index(one)
    return R("orto_foglie", k % 4 * 16, k // 4 * 16, k % 4 * 16 + 16, k // 4 * 16 + 16)


def bed(name):
    p = Piece(name, "orto", "orto_foglie", ao=False)
    p.box("terra", (0, 0, 0), (16, 2.4, 16), R("orto", 0, 0, 16, 16), SIDES + " up")
    p.box("solco_a", (0.6, 2.4, 2), (15.4, 3.4, 6), R("orto", 0, 0, 16, 16), SIDES + " up")
    p.box("solco_b", (0.6, 2.4, 10), (15.4, 3.4, 14), R("orto", 0, 0, 16, 16), SIDES + " up")
    return p


RIALZO = 4.8


def planter(p):
    """The same bed in a box of boards, for a courtyard or a terrace: what grows stands as much higher as the box does."""
    soil, wood = R("orto", 0, 0, 16, 16), R("orto", 48, 0, 64, 16)
    q = Piece(p.name.replace("orto_", "cassone_", 1), *p.textures, ao=False)
    q.box("terra", (1, 1, 1), (15, 2.4 + RIALZO, 15), soil, "up")
    q.box("solco_a", (1.4, 2.4 + RIALZO, 2.4), (14.6, 3.4 + RIALZO, 6), soil, SIDES + " up")
    q.box("solco_b", (1.4, 2.4 + RIALZO, 10), (14.6, 3.4 + RIALZO, 13.6), soil, SIDES + " up")
    for k in range(2):  # two boards a side, a little air between them
        y = 0.6 + k * 3.7
        q.box("asse_n%d" % k, (0.4, y, 0), (15.6, y + 3.4, 1), wood, ALL)
        q.box("asse_s%d" % k, (0.4, y, 15), (15.6, y + 3.4, 16), wood, ALL)
        q.box("asse_e%d" % k, (15, y, 1), (16, y + 3.4, 15), wood, "east west up down")
        q.box("asse_w%d" % k, (0, y, 1), (1, y + 3.4, 15), wood, "east west up down")
    for k, (x, z) in enumerate(((0.9, 0.9), (13.7, 0.9), (0.9, 13.7), (13.7, 13.7))):
        q.box("piantone_%d" % k, (x, 0, z), (x + 1.4, 8.4, z + 1.4), wood, SIDES + " up")
    for e in p.elements:
        if e["name"] in ("terra", "solco_a", "solco_b"):
            continue
        e = copy.deepcopy(e)
        e["from"][1], e["to"][1] = round(e["from"][1] + RIALZO, 3), round(e["to"][1] + RIALZO, 3)
        if "rotation" in e:
            e["rotation"]["origin"][1] = round(e["rotation"]["origin"][1] + RIALZO, 3)
        q.elements.append(e)
    q.write()


def clump(p, k, x, z, high, wide, what, core=0.62):
    """A plant: two sheets of leaves that cross, and a softer middle."""
    a = wide / 2
    base = 3.2
    p.box("foglie_%s_a" % k, (x - a, base, z), (x + a, base + high, z + 0.02), what, "north south", turn=("y", 45, (x, 0, z)))
    p.box("foglie_%s_b" % k, (x - a, base, z), (x + a, base + high, z + 0.02), what, "north south", turn=("y", -45, (x, 0, z)))
    if high > 3:
        c = a * core
        p.box("chioma_%s" % k, (x - c, base + high * 0.18, z - c), (x + c, base + high * 0.92, z + c), what, SIDES + " up")


def fruit(p, k, x, y, z, w, h, colour):
    p.box("frutto_%s" % k, (x - w / 2, y, z - w / 2), (x + w / 2, y + h, z + w / 2), swatch(colour), ALL)


SPOTS = ((4, 4), (12, 4), (4, 12), (12, 12))


def plant(one, stage):
    p = bed("orto_%s_%d" % (one, stage))
    what = leaf(one)
    tall = {"pomodori": (3, 7, 11, 12.4), "melanzane": (3, 5.6, 8.6, 9.6), "zucchine": (2.6, 4.6, 6.4, 7), "basilico": (2, 4, 5.6, 6.8), "fave": (3.4, 7.6, 10.6, 11.4), "lattuga": (1.4, 2.4, 3.2, 4), "aglio": (2.6, 5.4, 7.6, 7.4),
            "carciofi": (3, 6, 8.6, 9.6)}[one][stage - 1]
    wide = {"pomodori": (3, 5, 6, 6.4), "melanzane": (3, 5, 6.4, 7), "zucchine": (3.4, 6, 7.4, 7.8), "basilico": (2.4, 4, 5.4, 6.4), "fave": (2.6, 3.8, 4.6, 5), "lattuga": (2.6, 4.2, 5.8, 7), "aglio": (2, 2.6, 3, 3.2),
            "carciofi": (3.4, 6, 7.8, 8)}[one][stage - 1]
    for k, (x, z) in enumerate(SPOTS):
        if one == "pomodori" and stage > 1:  # each on its cane
            p.box("canna_%d" % k, (x - 0.3, 3, z - 0.3), (x + 0.3, 15.6, z + 0.3), R("orto", 32, 0, 48, 16), SIDES + " up")
        if one == "lattuga":
            a = wide / 2
            p.box("cespo_%d" % k, (x - a, 3.2, z - a), (x + a, 3.2 + tall * 0.55, z + a), what, SIDES + " up")
            if stage > 1:
                p.box("cuore_%d" % k, (x - a * 0.6, 3.2 + tall * 0.5, z - a * 0.6), (x + a * 0.6, 3.2 + tall, z + a * 0.6), what, SIDES + " up")
            continue
        clump(p, k, x, z, tall, wide, leaf("secco") if one == "aglio" and stage == 4 else what, 0.4 if one in ("aglio", "fave") else 0.62)
        top = 3.2 + tall
        if stage == 3:
            flower = {"pomodori": 3, "melanzane": 6, "zucchine": 3, "fave": 4, "carciofi": 2, "basilico": 4, "aglio": 6}[one]
            for j in range(2 if one != "zucchine" else 1):
                size = 2.4 if one == "zucchine" else 1.7 if one == "carciofi" else 1
                fruit(p, "fiore_%d_%d" % (k, j), x + (-1.4 if j else 1.2), top - 1.4 - j * 2.2, z + (1.3 if j else -1.5), size, size * 0.8, flower)
        if stage == 4:
            if one == "pomodori":
                for j, (dx, y, dz) in enumerate(((2.2, 5, -1.6), (-2.3, 7.4, 1.4), (1.4, 10, 2.2), (-1.6, 11.6, -2.2))):
                    fruit(p, "%d_%d" % (k, j), x + dx, y, z + dz, 1.9, 1.9, 0)
            elif one == "melanzane":
                for j, (dx, y, dz) in enumerate(((2.6, 4.4, -1.4), (-2.6, 5.4, 1.6))):
                    fruit(p, "%d_%d" % (k, j), x + dx, y, z + dz, 1.9, 4, 1)
            elif one == "zucchine":
                p.box("frutto_%d" % k, (x - 0.9, 3.4, z - 3.6), (x + 0.9, 5, z + 2), swatch(2), ALL, turn=("y", 22.5 if k % 2 else -22.5, (x, 4, z)))
                fruit(p, "fiore_%d" % k, x, 3.6, z - 4 if k > 1 else z + 2.6, 1.8, 1.4, 3)
            elif one == "fave":
                for j, (dx, y, dz) in enumerate(((1.8, 5.4, 0), (-1.9, 7.6, 0.8), (0.4, 10, -1.8))):
                    fruit(p, "%d_%d" % (k, j), x + dx, y, z + dz, 0.9, 3, 5)
            elif one == "aglio":
                fruit(p, str(k), x, 2.9, z, 2, 1.5, 6)
            elif one == "carciofi":
                fruit(p, "%d_a" % k, x, top - 0.6, z, 3, 2.8, 2)
                fruit(p, "%d_b" % k, x, top + 2, z, 1.6, 0.9, 6)
            elif one == "basilico":
                clump(p, "%d_cima" % k, x, z, tall + 1, wide * 0.6, what)
    p.write()
    planter(p)


def around():
    p = bed("orto_terra")
    p.write(), planter(p)
    p = bed("orto_erbacce")
    for k, (x, z, h) in enumerate(((3, 5, 4), (9, 3, 6), (13, 9, 5), (6, 12, 5), (12, 14, 3.6))):
        clump(p, k, x, z, h, 4.4, leaf("erbacce"), 0.3)
    p.write(), planter(p)

    def sheet(d):
        d.rounded_rectangle((0, 0, 255, 159), 10, fill="#EADFC2")
        d.rounded_rectangle((8, 8, 247, 151), 8, outline="#7C5232", width=5)
        middle(d, (0, 14, 256, 70), "ORTI", BOLD, 50, "#3F6E34")
        middle(d, (0, 70, 256, 104), "del Comune", HAND, 26, "#7C5232")
        for k, c in enumerate(("#D8362B", "#5A2A6E", "#3F7A34", "#E9B93A", "#8CC152")):
            d.ellipse((34 + k * 40, 112, 60 + k * 40, 138), fill=c)
    board("cartello_orto", sheet, 8903, 0.03, "#7C5232")
    c = "cartello_orto"
    p = Piece(c, c, "orto")
    wood = R("orto", 48, 0, 64, 16)
    p.box("palo", (7.2, 0, 8), (8.8, 24, 9.6), wood, SIDES + " up")
    p.box("tavola", (0.4, 12, 7), (15.6, 23, 8), wood, ALL, {"north": R(c, 0, 0, 64, 40)})
    p.write()

    p = Piece("cisterna_orto", "orto")
    tank, brass, black = R("orto", 0, 24, 32, 56), R("orto", 32, 24, 40, 32), R("orto", 40, 24, 48, 32)
    for k, (x, z) in enumerate(((2, 2), (12, 2), (2, 12), (12, 12))):
        p.box("piede_%d" % k, (x, 0, z), (x + 2, 6, z + 2), wood, SIDES)
    p.box("tavolato", (1, 6, 1), (15, 7, 15), wood, ALL)
    p.box("serbatoio", (2, 7, 2), (14, 25, 14), tank, SIDES + " up")
    p.box("fascia_a", (1.7, 11, 1.7), (14.3, 12, 14.3), black, SIDES + " up down")
    p.box("fascia_b", (1.7, 20, 1.7), (14.3, 21, 14.3), black, SIDES + " up down")
    p.box("tappo", (5.4, 25, 5.4), (10.6, 26.4, 10.6), black, SIDES + " up")
    p.box("rubinetto", (7.5, 8.4, 0.2), (8.5, 9.4, 2), brass, ALL)
    p.box("leva", (7.2, 9.4, 0.8), (8.8, 10, 1.4), brass, ALL)
    p.write()

    p = Piece("compostiera", "orto")
    for k in range(4):  # boards with the air between them
        y = 0.6 + k * 3
        p.box("asse_n%d" % k, (1, y, 1), (15, y + 2.2, 2), wood, ALL)
        p.box("asse_s%d" % k, (1, y, 14), (15, y + 2.2, 15), wood, ALL)
        p.box("asse_e%d" % k, (14, y, 2), (15, y + 2.2, 14), wood, "east west up down")
        p.box("asse_w%d" % k, (1, y, 2), (2, y + 2.2, 14), wood, "east west up down")
    p.box("foglie", (2, 0, 2), (14, 9.6, 14), R("orto", 32, 32, 48, 48), "up")
    p.box("mucchio", (4, 9.6, 5), (11, 11, 11.6), R("orto", 32, 32, 48, 48), SIDES + " up", turn=("y", 22.5, (8, 9, 8)))
    p.write()

    p = Piece("recinto_canne", "orto")
    cane = R("orto", 32, 0, 48, 16)
    for k in range(7):
        h = 11.4 + (k * 5) % 4 * 0.7
        p.box("canna_%d" % k, (0.6 + k * 2.2, 0, 7.6), (1.5 + k * 2.2, h, 8.5), cane, SIDES + " up")
    for k, y in enumerate((3, 9)):
        p.box("traversa_%d" % k, (0, y, 8.5), (16, y + 0.8, 9.1), cane, ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "orto")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for one in ORTAGGI:
        for stage in range(1, 5):
            plant(one, stage)
    around()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
