#!/usr/bin/env python3
"""
What is sold for the last night of the year (phase 31 [CB-1, CB-2, NC3-235]): thirty-eight invented things, each with its own wrapping, its emblem and its name written on it where there is room. For each one: the model one holds and that stands
on the ground, the same when it is over (black where it has burnt), the same alight for those one holds, and the little picture of the windows. Boxes painted here, made into projects, checked and exported through the Blockbench MCP
(art/blockbench/silvestro), then into the mod with the way they are held.

    python -X utf8 -P -E tools/gen_silvestro.py [name ...]      all of them, or some
    python -X utf8 -P -E tools/gen_silvestro.py icone           only the little pictures and what flies about (no Blockbench)

Half sixteenths (unit 0.5): the middle is at x = z = 16, what stands on the ground stands at y = 0. Nothing here says how such a thing is made: it is paper seen from outside.
"""
import json
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ROOT, Mcp  # noqa: E402
import facce  # noqa: E402
from entita_bb import hexc, mix, shade  # noqa: E402
from gen_arco import about, times  # noqa: E402
from gen_armi import one, write  # noqa: E402
from gen_item_textures import Sprite  # noqa: E402
from oggetto_bb import Thing  # noqa: E402

MAIN = os.path.join(ROOT, "src", "features", "silvestro", "main", "resources")
ASSETS = os.path.join(MAIN, "assets", "trapani_mafia")
CARD, SOOT, WIRE, STICK, FUSE = hexc("#B08A5C"), hexc("#2A2725"), hexc("#8D9299"), hexc("#C79A62"), hexc("#7E9A5A")

# the wrapping: its colour, that of its writing, and a third for the rest
WRAP = {
    "stellina_corso": ("#9A9FA6", "#F2D16B", "#F7E9D2"), "stellina_lunga": ("#8B9097", "#F2A53A", "#F7E9D2"), "stelline_quattro_venti": ("#9A9FA6", "#5AA7E0", "#D2402F"),
    "fiammella_corallo": ("#E0503F", "#F7E9D2", "#F0B93A"), "fiammella_saline": ("#F4F2EC", "#D98CA0", "#8FC1D8"), "fiammella_marina": ("#2C8FA8", "#F7E9D2", "#7BD6B0"), "pioggia_luce": ("#E2B33A", "#7A3B1E", "#FFF0B0"),
    "fontanella_torta": ("#F4F0E6", "#E48BA6", "#E8C46A"), "fontanella_busiata": ("#E8C46A", "#B5552B", "#F7E9D2"), "fontana_saline": ("#EAF2F5", "#3F78B8", "#D98CA0"), "strummula_luce": ("#B5713A", "#D2402F", "#F0B93A"),
    "girandola_mulino": ("#F2E4C4", "#D2402F", "#3F78B8"), "palline_luna": ("#CDB8F2", "#9AD8F2", "#FFF0B0"), "grilli_ballo": ("#7FB24A", "#F7E9D2", "#D2402F"), "schiocco_coriandoli": ("#D2402F", "#F0B93A", "#3F78B8"),
    "tromba_coriandoli": ("#E0A33A", "#7A3FA0", "#F7E9D2"), "fumo_mare": ("#2F6FB0", "#EFE6D0", "#7FC4E0"), "fumo_scirocco": ("#D9772E", "#EFE6D0", "#8E3B1E"), "fontana_favare": ("#5A2E24", "#F0A53A", "#D2402F"),
    "girandola_ficodindia": ("#C4456B", "#7FB24A", "#F0B93A"), "saltarello": ("#F0B93A", "#C8362E", "#F7E9D2"), "schiocchetti": ("#D2402F", "#F7E9D2", "#F0B93A"), "treccia_scoppiettante": ("#C8362E", "#E8C23A", "#F7E9D2"),
    "tuonetto": ("#D2402F", "#FBE6B0", "#F0B93A"), "colpo_tufo": ("#D9B36A", "#5A3A1E", "#F7E9D2"), "tuonone": ("#8E2433", "#F7D98A", "#F0B93A"), "cannoncino": ("#2E3A4A", "#E8C27A", "#C8362E"), "gran_cannone": ("#1F1F26", "#F2EDE2", "#C8362E"),
    "moscone": ("#3F7A3A", "#E8E06A", "#1F1F26"), "cerino_levante": ("#EDE4CE", "#C8362E", "#F0B93A"), "cero_tramontana": ("#2B4C7E", "#EDE4CE", "#8FC1D8"), "razzetto_rondone": ("#23262E", "#EDE4CE", "#C8362E"),
    "razzetto_gabbiano": ("#F4F2EC", "#5E7A92", "#E0A33A"), "batteria_egadi": ("#1F6FA0", "#F4F2EC", "#7BD6B0"), "batteria_mura": ("#C9A468", "#4A2E18", "#D2402F"), "batteria_tonnara": ("#16405E", "#F0C27A", "#C8DCE6"),
    "torta_colombaia": ("#7A3B52", "#F0D9A8", "#E48BA6"), "finale_tre_torri": ("#2A1E3E", "#F0C64A", "#C84A6A"),
}
# the emblems, seven by seven
SIGNS = {
    "stellina_corso": "...#...|...#...|..###..|#######|..###..|...#...|...#...", "stellina_lunga": "#..#..#|.#.#.#.|..###..|#######|..###..|.#.#.#.|#..#..#", "stelline_quattro_venti": "...#...|..###..|.#.#.#.|##.#.##|.#.#.#.|..###..|...#...",
    "fiammella_corallo": "#..#..#|#..#..#|##.#.##|.##.##.|..###..|...#...|...#...", "fiammella_saline": ".......|...#...|..###..|.#####.|.......|...#...|#######", "fiammella_marina": "...#...|...##..|...###.|...#...|#######|.#####.|.......",
    "pioggia_luce": "#.#.#.#|#.#.#.#|..#.#..|#.#.#.#|#...#.#|..#....|#...#..", "fontanella_torta": "...#...|.......|.#####.|.#.#.#.|#######|#.#.#.#|#######", "fontanella_busiata": ".##....|#..#...|..##...|..#..#.|...##..|...#..#|....##.",
    "fontana_saline": "#..#..#|.#.#.#.|...#...|..###..|.#####.|.......|#######", "strummula_luce": "...#...|.#####.|#######|#######|.#####.|..###..|...#...", "girandola_mulino": "##...##|.##.##.|..###..|...#...|..###..|.##.##.|##.#.##",
    "palline_luna": "..###..|.##....|##.....|##.....|##.....|.##....|..###..", "grilli_ballo": "#.....#|.#...#.|..###..|.#####.|#.###.#|.#...#.|#.....#", "schiocco_coriandoli": "#..#..#|..#..#.|#...#..|.#####.|..###..|..###..|...#...",
    "tromba_coriandoli": "#.....#|##...##|.##.##.|..###..|...#...|...#...|..###..", "fumo_mare": ".##....|#..#..#|....##.|.##....|#..#..#|....##.|.......", "fumo_scirocco": "#..#..#|..###..|.#####.|##.#.##|.#####.|..###..|#..#..#",
    "fontana_favare": ".#...#.|..#.#..|.#...#.|..#.#..|.......|.#####.|#######", "girandola_ficodindia": ".#.#...|.###.#.|..#..##|#.#.##.|###.#..|.####..|..#....", "saltarello": "...#...|..###..|.#.#.#.|...#...|.......|..#.#..|.#...#.",
    "schiocchetti": "#.#.#.#|.#.#.#.|#.#.#.#|.......|#.#.#.#|.#.#.#.|#.#.#.#", "treccia_scoppiettante": "##...##|.##.##.|..###..|.##.##.|##...##|.##.##.|..###..", "tuonetto": "...###.|..##...|.####..|...##..|..##...|.##....|.#.....",
    "colpo_tufo": "#######|#..#..#|#######|.#..#..|#######|#..#..#|#######", "tuonone": ".#####.|.##....|#####..|...###.|..##...|.##....|#......", "cannoncino": ".......|.....##|...###.|.####..|####...|.#.#...|..#....",
    "gran_cannone": "....###|..####.|######.|#####..|.###...|#.#.#..|.#...#.", "moscone": "##...##|###.###|.#####.|..###..|.#####.|#..#..#|...#...", "cerino_levante": "...#...|..##...|..##...|.......|..##...|..##...|..##...",
    "cero_tramontana": "..#....|.##....|.......|####.#.|.....##|.######|.......", "razzetto_rondone": "#.....#|##...##|.##.##.|..###..|...#...|..#.#..|.#...#.", "razzetto_gabbiano": ".......|##...##|..#.#..|...#...|.......|.##.##.|...#...",
    "batteria_egadi": ".......|..#....|.###...|#####.#|.....##|#######|.......", "batteria_mura": "#.#.#.#|#######|#..#..#|#######|.#..#..|#######|#######", "batteria_tonnara": ".......|..##..#|.####.#|#.#####|.####.#|..##..#|.......",
    "torta_colombaia": "#.#.#.#|.#####.|.#.#.#.|.#####.|.##.##.|#######|.......", "finale_tre_torri": "...#...|#..#..#|#..#..#|#.###.#|#.#.#.#|#######|#.#.#.#",
}
FONT = {"A": ".#.|#.#|###|#.#|#.#", "B": "##.|#.#|##.|#.#|##.", "C": ".##|#..|#..|#..|.##", "D": "##.|#.#|#.#|#.#|##.", "E": "###|#..|##.|#..|###", "F": "###|#..|##.|#..|#..", "G": ".##|#..|#.#|#.#|.##", "H": "#.#|#.#|###|#.#|#.#",
        "I": "###|.#.|.#.|.#.|###", "L": "#..|#..|#..|#..|###", "M": "#.#|###|###|#.#|#.#", "N": "##.|#.#|#.#|#.#|#.#", "O": "###|#.#|#.#|#.#|###", "P": "##.|#.#|##.|#..|#..", "R": "##.|#.#|##.|#.#|#.#", "S": ".##|#..|.#.|..#|##.",
        "T": "###|.#.|.#.|.#.|.#.", "U": "#.#|#.#|#.#|#.#|###", "V": "#.#|#.#|#.#|#.#|.#.", "Z": "###|..#|.#.|#..|###", " ": "...|...|...|...|..."}


def catalogue():
    with open(os.path.join(MAIN, "data", "trapani_mafia", "silvestro", "prodotti.json"), encoding="utf-8") as f:
        return {p["id"]: p for p in json.load(f)["prodotti"]}


GOODS = catalogue()


# ---------------------------------------------------------------- painting

def lit(side, low=0.72):
    return {"up": 1.12, "down": low, "front": 1.0, "back": 0.9, "right": 0.95, "left": 0.86}[side]


def reads(side, i, w):
    """The column as who looks at that side counts them, from the left."""
    return w - 1 - i if side in ("back", "left") else i


def sign(name, x, y, size=1):
    """Whether the emblem has a dot there."""
    rows = SIGNS[name].split("|")
    x, y = math.floor(x / size), math.floor(y / size)
    return 0 <= x < 7 and 0 <= y < 7 and rows[y][x] == "#"


def word(text, x, y, size=1):
    x, y = math.floor(x / size), math.floor(y / size)
    if x < 0 or not 0 <= y < 5 or x // 4 >= len(text) or x % 4 == 3:
        return False
    return FONT[text[x // 4]].split("|")[y][x % 4] == "#"


def down(text, x, y):
    """The same with the letters one under the other."""
    if not 0 <= x < 3 or y < 0 or y // 6 >= len(text) or y % 6 == 5:
        return False
    return FONT[text[y // 6]].split("|")[y % 6][x] == "#"


def plain(c, low=0.72):
    return lambda side, i, j, w, h: shade(c, lit(side, low) * (1.0 + 0.04 * ((i + 2 * j) % 3 - 1)))


def bands(a, b, every=4, wide=1, lean=0):
    return lambda side, i, j, w, h: shade(b if (j + lean * reads(side, i, w)) % every < wide else a, lit(side))


def octagon(t, name, cx, cz, y0, h, r, paint, dense=2, about_=None):
    """A round thing: four boxes, each with only the sides one sees; their ends lie a hair one under the other."""
    side = 0.8284 * r
    for k, (turn, across) in enumerate(((0, False), (0, True), (45, False), (45, True))):
        e = 0.05 * k
        at, size = ((cx - r, y0 + e, cz - side / 2), (2 * r, h - 2 * e, side)) if across else ((cx - side / 2, y0 + e, cz - r), (side, h - 2 * e, 2 * r))
        t.box("%s_%d" % (name, k), at, size, paint if k == 0 else (lambda s, i, j, w, h_, k=k: paint(s, -9, j, w, h_) if s not in ("up", "down") else paint(s, i, j, w, h_)), turn=(0, turn, 0, (cx, y0, cz)) if turn else None, dense=dense,
              sides=("right left" if across else "front back") + " up down")


def fuse(t, x, y, z, long_=4.5, lean=24):
    t.box("miccia", (x - 0.35, y - 0.3, z - 0.35), (0.7, long_, 0.7), lambda s, i, j, w, h: shade(FUSE, 1.25 if j == 0 else 1.0 if (i + j) % 2 else 0.8), turn=(0, 0, lean, (x, y, z)), dense=2)


# ---------------------------------------------------------------- the things, family by family

def stellina(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    long_ = 32 if name == "stellina_lunga" else 26
    head = round(long_ * 0.6)
    colours = [hexc(x) for x in p["colori"]] if len(p["colori"]) > 2 else [a]
    t.box("filo", (15.7, 0, 15.7), (0.6, long_ - head + 1, 0.6), lambda s, i, j, w, h: shade(WIRE, 1.15 if (j // 2) % 2 else 0.9), dense=2)
    t.box("testa", (15.35, long_ - head, 15.35), (1.3, head, 1.3), lambda s, i, j, w, h: shade(mix(a, colours[min(len(colours) - 1, j * len(colours) // h)], 0.55 if len(colours) > 1 else 0), lit(s) * (0.86 + 0.28 * ((i * 7 + j * 5) % 4) / 3)), dense=2)
    t.box("punta", (15.55, long_, 15.55), (0.9, 0.8, 0.9), plain(shade(b, 1.0)), dense=2)
    t.box("fascetta", (15.45, long_ - head - 0.8, 15.45), (1.1, 1.0, 1.1), plain(b), dense=2)


def bengala(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    t.box("stecco", (15.55, 0, 15.55), (0.9, 13, 0.9), plain(STICK), dense=2)

    def tube(s, i, j, w, h):
        if s in ("up", "down"):
            return shade(CARD, lit(s))
        if s == "front" and i >= 0 and sign(name, i - (w - 7) // 2, j - 10):
            return shade(b, 1.05)
        return shade(b if (j < 3 or h - 4 < j) else c if (j + max(0, i) * 0) % 9 == 4 and i < 0 else a, lit(s))
    octagon(t, "cartoccio", 16, 16, 11, 16, 2.6, tube, 4)
    t.box("ciuffo", (15.2, 27, 15.2), (1.6, 1.8, 1.6), plain(shade(b, 0.96)), dense=2)
    t.box("ciuffo_2", (15.5, 28.6, 15.5), (1.0, 1.4, 1.0), plain(shade(b, 1.1)), turn=(0, 45, 12, (16, 28.6, 16)), dense=2)


def pioggia(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    t.box("stecco", (15.55, 0, 15.55), (0.9, 12, 0.9), plain(STICK), dense=2)
    octagon(t, "cartoccio", 16, 16, 10, 21, 1.9, lambda s, i, j, w, h: shade(CARD, lit(s)) if s in ("up", "down") else shade(b if (j + (i if i >= 0 else 0)) % 12 < 3 else c if j % 12 == 6 else a, lit(s)), 3)
    for k in range(4):  # the ribbons it is tied with
        t.box("nastro_%d" % k, (15.7, 25.4, 13.2), (0.6, 5.4, 0.35), lambda s, i, j, w, h, k=k: shade((b, c)[k % 2], 0.85 + 0.3 * j / h), turn=(24, 90 * k + 45, 0, (16, 30.8, 16)), dense=2)


def fontana(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    if name == "fontanella_torta":
        t.box("piede", (15.6, 0, 15.6), (0.8, 7, 0.8), plain(hexc("#E9EEF2")), dense=2)
        t.box("piattino", (13.6, 6.6, 13.6), (4.8, 0.7, 4.8), plain(hexc("#E9EEF2")), dense=2)
        octagon(t, "cartoccio", 16, 16, 7.2, 15, 2.1, lambda s, i, j, w, h: shade(hexc("#E8C46A"), lit(s)) if s in ("up", "down") else shade(b if (j // 3 + (0 if i < 0 else 1)) % 4 == 0 else hexc("#E8C46A") if j < 4 or j > h - 5 else a, lit(s)), 3)
        t.box("punta", (15.6, 22.2, 15.6), (0.8, 1.6, 0.8), plain(hexc("#5E7FA8")), dense=2)
        return
    layers, r0, r1 = {"fontanella_busiata": (4, 5.4, 2.4), "fontana_saline": (5, 6.4, 2.6), "fontana_favare": (6, 7.6, 2.8)}[name]
    t.box("base", (16 - r0 - 0.9, 0, 16 - r0 - 0.9), (2 * r0 + 1.8, 0.9, 2 * r0 + 1.8), plain(shade(b, 0.92)), dense=1)
    high = 4.2
    for k in range(layers):
        r = r0 + (r1 - r0) * k / (layers - 1)

        def ring(s, i, j, w, h, k=k):
            if s in ("up", "down"):
                return shade(mix(a, c, 0.35), lit(s))
            if k == 1 and s == "front" and i >= 0 and sign(name, i - (w - 7) // 2, j - (h - 7) // 2):
                return shade(b, 1.05)
            return shade(b if j == h - 1 or k == 0 and j == 0 else c if k % 2 and j == 0 else a, lit(s) * (1.03 if (max(0, i) + j) % 2 else 0.98))
        octagon(t, "giro_%d" % k, 16, 16, 0.9 + high * k, high, r, ring, 2)
    top = 0.9 + high * layers
    octagon(t, "bocca", 16, 16, top, 1.1, r1 - 0.7, lambda s, i, j, w, h: shade(SOOT if s == "up" else hexc("#5E7FA8"), lit(s)), 2)
    fuse(t, 16.8, top + 1, 16, 3.6, -28)


def trottola(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    for k, (y, h, r) in enumerate(((0, 2.4, 0.8), (2.2, 2.4, 2.4), (4.4, 2.6, 4.4), (6.8, 3.4, 5.6), (10, 2.0, 4.6), (11.8, 1.6, 2.6), (13.2, 3.0, 1.0))):
        octagon(t, "legno_%d" % k, 16, 16, y, h, r, lambda s, i, j, w, h_, k=k: shade((WIRE if k == 0 else b if k in (3,) and j in (1, 2) else c if k == 4 and j == 0 else a), lit(s) * (0.94 + 0.1 * ((max(0, i) + 2 * j) % 3) / 2)), 2)
    for k in range(2):  # the two little tubes that make it turn
        t.box("canna_%d" % k, (16 - 3.4, 7.4, 16 - 7.2), (6.8, 2.0, 2.0), lambda s, i, j, w, h: shade(SOOT if s == "right" else b if i % 4 == 0 else hexc("#F7E9D2"), lit(s)), turn=(0, 180 * k + 20, 0, (16, 8, 16)), dense=2)


def girandola(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    t.box("stecco", (15.4, 0, 16.2), (1.2, 25, 1.2), plain(STICK), dense=2)
    middle = (16, 24, 15)
    for k in range(4):
        def sail(s, i, j, w, h, k=k):
            x = reads(s, i, w)
            return shade((a, b)[k % 2] if name == "girandola_mulino" else (a, b, c, a)[k], lit(s) * (0.82 if j == h - 1 or x in (0, w - 1) else 1.02 if (x + j) % 5 else 0.93))
        t.box("pala_%d" % k, (16.6, 22.7, 14.7 + 0.12 * k), (8.4, 4.4, 0.5), sail, turn=(0, 0, 90 * k + 12, middle), dense=2)
        t.box("canna_%d" % k, (22.6, 21.2, 13.9), (2.2, 7.2, 2.2), lambda s, i, j, w, h: shade(SOOT if s == "up" else hexc("#F7E9D2") if j % 5 == 2 else c, lit(s)), turn=(0, 0, 90 * k + 12, middle), dense=2)
    octagon(t, "mozzo", 16, 16, 22.4, 3.2, 1.7, lambda s, i, j, w, h: shade(b, lit(s)), 2)
    t.box("perno", (15.4, 23.4, 12.9), (1.2, 1.2, 4.2), plain(hexc("#E8C46A")), dense=2)


def palline(t, name, p):
    for k, (x, z, r) in enumerate(((12.6, 14.2, 3.0), (19.4, 13.6, 2.7), (16.4, 19.4, 3.2))):
        c = hexc(WRAP[name][k])
        for n, (dx, dy, dz) in enumerate(((1, 0.72, 0.72), (0.72, 1, 0.72), (0.72, 0.72, 1))):
            t.box("pallina_%d_%d" % (k, n), (x - r * dx, r - r * dy, z - r * dz), (2 * r * dx, 2 * r * dy, 2 * r * dz), lambda s, i, j, w, h: shade(mix(c, (255, 255, 255), 0.55 if s in ("up", "front") and i < w / 3 and j < h / 3 else 0.0), lit(s)), dense=2)


def grilli(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    for k, (x, z, turn, col) in enumerate(((12.4, 15, 20, a), (18.8, 13.4, -35, b), (17, 19.4, 70, c))):
        t.box("grillo_%d" % k, (x - 2, 0.2, z - 2), (4, 3.6, 4), lambda s, i, j, w, h, col=col: shade(col, lit(s) * (0.88 if (i + j) % 3 == 0 else 1.04)), turn=(0, turn, 0, (x, 0, z)), dense=2)
        t.box("coda_%d" % k, (x - 0.8, 3.4, z - 0.8), (1.6, 3.2, 1.6), lambda s, i, j, w, h, col=col: shade(col, lit(s) * (1.12 if (i + j) % 2 else 0.86)), turn=(14, turn + 30, 10, (x, 3.4, z)), dense=2)


def coriandoli(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    if name == "tromba_coriandoli":
        octagon(t, "impugnatura", 16, 16, 0, 12, 2.2, lambda s, i, j, w, h: shade(b if j % 6 < 2 else a, lit(s)), 2)
        for k in range(5):
            octagon(t, "campana_%d" % k, 16, 16, 12 + 3 * k, 3, 2.4 + 0.95 * k, lambda s, i, j, w, h, k=k: shade(SOOT if s == "up" and k == 4 else (b if k % 2 else a), lit(s) * (1.04 if (max(0, i) + j) % 3 else 0.94)), 2)
        octagon(t, "orlo", 16, 16, 27, 1.2, 6.8, lambda s, i, j, w, h: shade(hexc(p["colori"][(max(0, i) + j) % len(p["colori"])]) if s == "up" else c, lit(s)), 2)
        return

    def tube(s, i, j, w, h):
        if s in ("up", "down"):
            return shade(hexc(p["colori"][(i + 2 * j) % len(p["colori"])]) if s == "up" else CARD, lit(s))
        if s == "front" and i >= 0 and sign(name, i - (w - 7) // 2, j - 14):
            return shade(b, 1.05)
        return shade((b, a, a, c, a, a)[((j + (max(0, i))) // 3) % 6] if j < 12 or j > 23 else a, lit(s))
    octagon(t, "tubo", 16, 16, 2, 18, 3.2, tube, 3)
    t.box("cordicella", (15.7, -0.2, 15.7), (0.6, 2.6, 0.6), plain(hexc("#F4F1E6")), dense=2)
    t.box("anello", (14.6, -1.0, 15.7), (2.8, 0.9, 0.6), plain(b), dense=2)


def fumo(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])

    def can(s, i, j, w, h):
        if s in ("up", "down"):
            return shade(hexc("#C9CDD0"), lit(s) * (0.9 if (i + j) % 4 == 0 else 1))
        if s == "front" and i >= 0 and sign(name, i - (w - 7) // 2, j - 12):
            return shade(a, 1.0)
        return shade(b if 9 <= j <= h - 11 else c if j in (6, h - 8) else a, lit(s))
    octagon(t, "barattolo", 16, 16, 0, 14, 4.2, can, 3)
    octagon(t, "coperchio", 16, 16, 14, 1.4, 3.4, lambda s, i, j, w, h: shade(hexc("#9DA3A8"), lit(s)), 2)
    fuse(t, 16, 15.2, 16, 4.0, 18)


def saltarello(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    for k in range(7):  # folded to and fro, as a fan
        t.box("piega_%d" % k, (12.2 + (0.9 if k % 2 else -0.9), 1.9 * k, 13.6), (7.6, 1.8, 4.8), lambda s, i, j, w, h, k=k: shade(b if s == "front" and k == 3 and i % 3 == 1 else c if k % 3 == 1 else a, lit(s) * (0.96 if (i + j) % 2 else 1.03)), dense=2)
    t.box("spago", (15.4, -0.1, 13.3), (1.2, 13.6, 5.4), lambda s, i, j, w, h: shade(hexc("#E9E2CC"), lit(s) * (0.88 if j % 2 else 1.04)), dense=2)
    fuse(t, 18.6, 12.8, 16, 4.4, -26)


def raffica(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    many, long_ = (7, 1.0) if name == "schiocchetti" else (12, 1.0)
    t.box("treccia", (15.6, 0, 15.6), (0.8, many * 2.3 + 3, 0.8), lambda s, i, j, w, h: shade(hexc("#C9C2A8"), lit(s) * (0.82 if (i + j) % 3 == 0 else 1.05)), dense=2)
    for k in range(many):
        for side in (-1, 1):
            y = 1.4 + 2.3 * k
            col = a if (k + (side > 0)) % 3 else b
            t.box("colpo_%d_%d" % (k, side > 0), (16 - 0.95, y, 14.9), (1.9, 5.0, 1.9), lambda s, i, j, w, h, col=col: shade(CARD if s in ("up", "down") else c if j in (1, h - 2) else col, lit(s)), turn=(0, 45 * (k % 2), -52 * side, (16, y, 16)), dense=2)
    t.box("capo", (15.65, many * 2.3 + 2.8, 15.65), (0.7, 3.2, 0.7), plain(FUSE), turn=(0, 0, 16, (16, many * 2.3 + 2.8, 16)), dense=2)


NAMES = {"tuonetto": "TUONETTO", "colpo_tufo": "TUFO", "tuonone": "TUONONE", "cannoncino": "CANNONCINO", "gran_cannone": "GRAN CANNONE"}


def petardo(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    r, h_ = {"tuonetto": (3.0, 17), "colpo_tufo": (3.4, 16), "tuonone": (3.6, 18), "cannoncino": (3.9, 20), "gran_cannone": (4.6, 23)}[name]
    text = NAMES[name]
    assert 15 + 6 * len(text) - 1 <= h_ * 4 - 5, name + ": its name does not fit on it"

    def tube(s, i, j, w, h):
        if s in ("up", "down"):
            return shade(CARD, lit(s) * (0.88 if (i * i + j * 3) % 5 == 0 else 1.02))
        edge = j < 5 or j >= h - 5
        if edge:
            return shade(c if j in (4, h - 5) else a, lit(s) * 0.96)
        if i >= 0 and s in ("front", "back"):
            x, top = reads(s, i, w) - (w - 3) // 2, 6 + 8
            if sign(name, reads(s, i, w) - (w - 7) // 2, j - 6):
                return shade(b, 1.05)
            if down(text, x, j - top - 1):
                return shade(b, 1.08)
        if name == "colpo_tufo" and (j % 8 == 7 or i < 0 and j % 8 == 3):
            return shade(a, 0.82)
        return shade(a, lit(s) * (1.03 if (max(0, i) + j) % 4 else 0.97))
    octagon(t, "cartoccio", 16, 16, 0, h_, r, tube, 4)
    octagon(t, "tappo", 16, 16, h_, 0.7, r - 0.9, lambda s, i, j, w, h: shade(hexc("#D9D2C0"), lit(s)), 2)
    fuse(t, 16.4, h_ + 0.6, 16, 5, -22)


def moscone(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    octagon(t, "corpo", 16, 16, 0, 11, 2.8, lambda s, i, j, w, h: shade(CARD, lit(s)) if s == "down" else shade(c if (j // 3) % 2 and j > 8 else b if s == "front" and i >= 0 and sign(name, i - (w - 7) // 2, j - 2) else a, lit(s)), 3)
    octagon(t, "testa", 16, 16, 11, 2.2, 2.0, lambda s, i, j, w, h: shade(c, lit(s)), 2)
    for k, x in enumerate((-1, 1)):
        t.box("ala_%d" % k, (16 + (2.4 if x > 0 else -10.4), 5.2, 15.7), (8, 4.2, 0.4), lambda s, i, j, w, h: shade(hexc("#E8F0E4"), lit(s) * (0.8 if (i + 2 * j) % 5 == 0 else 1.0)), turn=(0, 0, 26 * x, (16 + 2.4 * x, 7, 16)), dense=2)
        t.box("occhio_%d" % k, (16 + (0.5 if x > 0 else -1.7), 11.8, 13.6), (1.2, 1.2, 0.8), plain(hexc("#C8362E")), dense=2)
    fuse(t, 16, 13, 16.4, 3.4, 14)


def candela(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    r, h_ = (1.9, 25) if name == "cerino_levante" else (2.5, 31)

    def tube(s, i, j, w, h):
        if s in ("up", "down"):
            return shade(SOOT if s == "up" else CARD, lit(s))
        k = max(0, reads(s, i, w)) if i >= 0 else 4 * ("front back right left".split().index(s))
        if s == "front" and i >= 0 and sign(name, i - (w - 7) // 2, j - 8):
            return shade(b, 1.05)
        return shade(a if 6 <= j <= 17 else b if (j + k) % 14 < 4 else c if (j + k) % 14 in (6,) else a, lit(s))
    octagon(t, "canna", 16, 16, 0, h_, r, tube, 3)
    octagon(t, "stagnola", 16, 16, h_, 1.4, r - 0.5, lambda s, i, j, w, h: shade(hexc("#C9CDD0"), lit(s) * (0.85 if (max(0, i) + j) % 2 else 1.08)), 2)
    fuse(t, 16.2, h_ + 1.2, 16, 4, -20)


def razzo(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    t.box("bacchetta", (17.6, 0, 15.6), (0.9, 30, 0.9), plain(STICK), dense=2)

    def tube(s, i, j, w, h):
        if s in ("up", "down"):
            return shade(CARD, lit(s))
        if s == "front" and i >= 0 and sign(name, i - (w - 7) // 2, j - 8):
            return shade(b, 1.05)
        return shade(c if j < 3 or j > h - 4 else b if j in (4, h - 6) else a, lit(s))
    octagon(t, "cartoccio", 15.0, 16, 20, 11, 2.7, tube, 3)
    for k, r in enumerate((2.7, 2.0, 1.2, 0.5)):
        octagon(t, "punta_%d" % k, 15.0, 16, 31 + 1.5 * k, 1.5, r, lambda s, i, j, w, h, k=k: shade(c if k % 2 == 0 else shade(c, 1.12), lit(s)), 2)
    fuse(t, 14.6, 20.6, 16, 4.6, 160)


SIZE = {"batteria_egadi": (14, 11, 14, "EGADI", 3), "batteria_mura": (17, 12, 17, "MURA", 4), "batteria_tonnara": (20, 13, 20, "TONNARA", 5), "torta_colombaia": (24, 13, 24, "COLOMBAIA", 7), "finale_tre_torri": (27, 15, 27, "TRE TORRI", 8)}


def batteria(t, name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    wide, high, deep, text, grid = SIZE[name]
    dense = 3 if wide <= 17 else 2
    big = 2 if (len(text) * 4 - 1) * 2 <= wide * dense - 6 else 1
    lights = [hexc(x) for x in p["colori"]]

    def face(s, i, j, w, h):
        if s == "down":
            return shade(CARD, 0.7)
        if s == "up":  # the mouths, under a thin paper
            cw, ch = w / grid, h / grid
            x, y = (i + 0.5) % cw - cw / 2, (j + 0.5) % ch - ch / 2
            d = math.hypot(x / cw, y / ch) * 2
            k = int((i + 0.5) / cw) + int((j + 0.5) / ch)
            return shade(SOOT, 1.0) if d < 0.42 else shade(lights[k % len(lights)], 0.95) if d < 0.78 else shade(CARD, 1.05)
        x = reads(s, i, w)
        if j in (0, h - 1) or x in (0, w - 1):
            return shade(b, 0.9 * lit(s))
        if s in ("front", "back"):
            tx, ty = x - (w - (len(text) * 4 - 1) * big) // 2, j - (h - 5 * big - 4)
            if tx >= 0 and word(text, tx, ty, big):
                return shade(b, 1.08)
            size = max(1, (h - 5 * big - 8) // 7)
            if sign(name, x - (w - 7 * size) // 2, j - 3, size):
                return shade(b, 1.06)
            if j == h - 5 * big - 6:
                return shade(c, lit(s))
            # rays behind the emblem
            ang = math.atan2(j - 3 - 3.5 * size, x - w / 2)
            return shade(a, lit(s) * (1.16 if math.floor(ang / math.pi * 9) % 2 == 0 and j < h - 5 * big - 6 else 0.98))
        if (x + j) % 11 == 0 or (x - j) % 11 == 0:
            return shade(c, 0.95 * lit(s))
        return shade(b if (x + 5) % 11 == 0 and (j + 5) % 11 == 0 else a, lit(s))
    t.box("cassetta", (16 - wide / 2, 0, 16 - deep / 2), (wide, high, deep), face, dense=dense)
    t.box("bordo", (16 - wide / 2 - 0.5, 0, 16 - deep / 2 - 0.5), (wide + 1, 1.2, deep + 1), plain(shade(b, 0.8)), dense=1, sides="front back right left up")
    t.box("linguetta", (16 + wide / 2 - 0.1, high - 4, 14), (0.7, 3.4, 4), plain(hexc("#F7E9D2")), dense=2)
    fuse(t, 16 + wide / 2 + 0.3, high - 3, 16, 5.5, -34)


MAKE = {"stellina": stellina, "bengala": bengala, "pioggia": pioggia, "fontana": fontana, "trottola": trottola, "girandola": girandola, "palline": palline, "grilli": grilli, "coriandoli": coriandoli, "fumo": fumo, "saltarello": saltarello, "raffica": raffica,
        "petardo": petardo, "moscone": moscone, "candela": candela, "razzo": razzo, "batteria": batteria}
SHEET = {"stellina": 128, "batteria": 128, "petardo": 128, "candela": 128, "coriandoli": 128, "fumo": 128, "fontana": 128, "raffica": 128, "bengala": 128, "razzo": 128, "girandola": 128, "trottola": 128, "pioggia": 128, "moscone": 128, "palline": 128, "saltarello": 128}


# ---------------------------------------------------------------- how it is held

def grip(point, turned, size, where):
    """The display that puts a point of the model (half sixteenths) where the hand is."""
    m = times(about("x", turned[0]), about("y", turned[1]), about("z", turned[2]))
    q = [v * 0.5 - 8 for v in point]
    return {"rotation": list(turned), "translation": [round(where[r] - size * sum(m[r][k] * q[k] for k in range(3)), 3) for r in range(3)], "scale": [size] * 3}


def held(p):
    fam = p["famiglia"]
    # which point of it the hand has, how large it looks to who holds it and to the others, how it leans
    y, own, others, lean = {"stellina": (4, 0.62, 0.62, -34), "bengala": (5, 0.6, 0.6, -34), "pioggia": (4, 0.58, 0.58, -58), "girandola": (6, 0.5, 0.5, -10), "razzo": (10, 0.46, 0.46, -14), "candela": (8, 0.56, 0.52, -12), "raffica": (18, 0.6, 0.55, 0),
                            "batteria": (4, 0.5, 0.52, 0), "coriandoli": (6, 0.62, 0.6, -20)}.get(fam, (5, 0.62, 0.6, 0))
    at = (16, y, 16)
    if fam == "batteria":
        first, third = grip(at, (8, 152, 0), own, (1.4, 1.6, -0.6)), grip((16, 2, 16), (0, 0, 0), others, (0, 1.6, -2.4))
    else:
        first, third = grip(at, (-lean * 0.2, 162, lean * -0.35), own, (1.1, 3.0, 0.8)), grip(at, (lean, 0, 0), others, (0, 2.2, -0.6))
    tall = {"stellina": 26, "bengala": 30, "pioggia": 31, "girandola": 30, "razzo": 37, "candela": 33, "raffica": 32}.get(fam, 18)
    middle = (16, tall / 2, 16)
    return {"thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": first, "firstperson_lefthand": first,
            "ground": grip((16, 0, 16), (0, 0, 0), 0.55, (0, 1, 0)), "fixed": grip(middle, (0, 180, 0), 0.8, (0, 0, 0)), "gui": grip(middle, (20, 145, 0), 0.7, (0, 0, 0)), "on_shelf": grip(middle, (0, 180, 0), 0.8, (0, 0, 0))}


def burnt(img, seed, glow=None):
    """The same paper when it is over: black where it has burnt; with {@code glow}, while it burns: white hot."""
    rng, out = random.Random(seed), img.copy()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = img.getpixel((x, y))
            if not a:
                continue
            c = (r, g, b)
            out.putpixel((x, y), (mix(c, glow, 0.72) if glow else shade(mix(c, SOOT, 0.45 + 0.4 * rng.random()), 0.72 + 0.3 * rng.random())) + (a,))
    return out


def into_the_mod(name, p, img):
    full = "botto_" + name
    with open(os.path.join(ROOT, "art", "blockbench", "export", "item", full + "_in_mano.json"), encoding="utf-8") as f:
        m = json.load(f)
    texture = "trapani_mafia:item/" + full + "_in_mano"
    out = {"format_version": m.get("format_version", "26.3"), "parent": "minecraft:block/block", "credit": "Trapani Mafia Mod, made with Blockbench (art/blockbench/silvestro/" + full + "_in_mano.bbmodel)"}
    if "texture_size" in m:
        out["texture_size"] = m["texture_size"]
    keys = list(m.get("textures", {}))
    out["textures"] = {**{key: texture for key in keys}, "particle": texture}
    facce.separa(m)
    out["elements"], out["display"] = m["elements"], held(p)
    write(os.path.join(ASSETS, "models", "item", full + "_in_mano.json"), out)
    for state, picture in (("spento", burnt(img, 7)), ("acceso", burnt(img, 7, (255, 244, 214)) if p["mano"] else None)):
        if picture:
            picture.save(os.path.join(ASSETS, "textures", "item", full + "_" + state + ".png"))
            look = "trapani_mafia:item/" + full + "_" + state
            write(os.path.join(ASSETS, "models", "item", full + "_" + state + ".json"), {"parent": "trapani_mafia:item/" + full + "_in_mano", "textures": {**{key: look for key in keys}, "particle": look}})


# ---------------------------------------------------------------- the little pictures

def icon(name, p):
    a, b, c = (hexc(x) for x in WRAP[name])
    s, fam = Sprite(sum(map(ord, name))), p["famiglia"]
    lights = [hexc(x) for x in p["colori"]]

    def line(points, colour):
        for x, y in points:
            s.px(x, y, colour)

    def tube(x0, y0, x1, y1, fuse_=True):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                f = 1.2 if x == x0 else 0.78 if x == x1 else 1.0
                s.px(x, y, shade(c if y in (y0, y1) else a, f))
        if fuse_:
            line(((x1 - 1, y0 - 1), (x1, y0 - 2), (x1 + 1, y0 - 3)), FUSE), s.px(x1 + 1, y0 - 3, hexc("#FFD257"))

    if fam == "stellina":
        for k in range(12):
            s.px(2 + k, 13 - k, WIRE if k < 4 else shade(lights[k % len(lights)] if len(lights) > 2 else a, 0.9 + 0.2 * (k % 2)))
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1), (2, -2), (-2, -1), (1, 2), (-2, 2), (2, 1)):
            s.px(12 + dx, 3 + dy, (255, 246, 214) if abs(dx) + abs(dy) < 2 else b)
        if name == "stellina_lunga":
            line(((9, 1), (14, 6), (8, 4)), b)
        return s
    if fam in ("bengala", "pioggia"):
        for k in range(5):
            s.px(2 + k, 13 - k, STICK)
        for k in range(7):
            for d in (0, 1):
                s.px(6 + k + d, 10 - k, shade(b if k in (1, 5) else a, 1.15 if d == 0 else 0.85))
        glow = lights[0]
        for dx, dy in ((0, 0), (1, 0), (0, -1), (1, -1), (-1, -1), (2, 0), (1, 1)):
            s.px(13 + min(dx, 2), 2 + dy, mix(glow, (255, 255, 255), 0.5 if abs(dx) + abs(dy) < 2 else 0))
        if fam == "pioggia":
            line(((13, 5), (11, 6), (14, 7), (12, 8), (13, 10), (15, 9)), glow)
        s.outline(shade(a, 0.35))
        return s
    if fam == "fontana":
        if name == "fontanella_torta":
            tube(7, 6, 9, 12, False), line(((8, 13), (8, 14)), hexc("#C9D2D8")), line(((8, 5), (7, 3), (9, 3), (8, 2), (6, 2), (10, 1)), lights[0])
        else:
            for y in range(7, 15):
                w = 1 + (y - 7) * (5 if name == "fontana_favare" else 4) // 7
                for x in range(8 - w, 8 + w):
                    s.px(x, y, shade(b if (y - 7) % 4 == 3 else a, 1.18 if x == 8 - w else 0.76 if x == 7 + w else 1.0))
            for k, (x, y) in enumerate(((8, 5), (7, 4), (9, 3), (6, 2), (8, 2), (10, 1), (5, 4), (11, 3), (8, 0), (4, 1), (12, 5))):
                s.px(x, y, lights[k % len(lights)])
        s.outline(shade(a, 0.3))
        return s
    if fam == "trottola":
        s.ellipse(8, 7.5, 6, 3.6, a), s.rect(3, 7, 12, 8, b), s.rect(6, 10, 9, 11, shade(a, 0.8)), line(((7, 12), (8, 12), (7, 13), (8, 13)), WIRE), line(((7, 3), (8, 3), (7, 2), (8, 2)), shade(a, 1.2))
        line(((1, 6), (0, 4), (14, 9), (15, 11), (2, 12), (13, 3)), lights[1])
        s.outline(shade(a, 0.35))
        return s
    if fam == "girandola":
        line([(8, y) for y in range(8, 16)], STICK)
        for k, (dx, dy) in enumerate(((1, -1), (1, 1), (-1, 1), (-1, -1))):
            for n in range(1, 6):
                for m_ in range(max(1, 4 - abs(3 - n))):
                    x, y = 7 + dx * n - (dx * m_ if dx * dy > 0 else 0), 6 + dy * n - (dy * m_ if dx * dy < 0 else 0)
                    s.px(x, y, shade((a, b, c, b)[k] if name != "girandola_mulino" else (a, b)[k % 2], 1.1 if m_ == 0 else 0.92))
        s.rect(7, 5, 8, 6, hexc("#E8C46A"))
        s.outline(shade(b, 0.3))
        return s
    if fam == "palline":
        for x, y, col in ((5, 10.5, a), (11, 10, b), (8, 5, c)):
            s.ellipse(x, y, 3.2, 3.2, col), s.px(int(x) - 1, int(y) - 2, (255, 255, 255))
        s.outline((92, 80, 120))
        return s
    if fam == "grilli":
        for x, y, col in ((3, 10, a), (9, 11, c), (7, 5, b)):
            s.rect(x, y, x + 3, y + 2, col), line(((x + 1, y - 1), (x + 2, y - 2), (x, y - 2)), shade(col, 1.15)), s.px(x + 3, y + 2, shade(col, 0.7))
        s.outline((44, 58, 28))
        return s
    if fam == "coriandoli":
        for k in range(8):
            for d in range(-1, 2 if name == "schiocco_coriandoli" else 2 + k // 3):
                s.px(3 + k + d, 13 - k + (d if name != "schiocco_coriandoli" else d), shade(b if k % 3 == 0 else a, 1.12 - 0.12 * d))
        for k, (x, y) in enumerate(((12, 2), (14, 4), (10, 2), (13, 6), (15, 1), (11, 0), (8, 1), (14, 8), (12, 4))):
            s.px(x, y, lights[k % len(lights)])
        s.outline(shade(a, 0.35))
        return s
    if fam == "fumo":
        s.rect(5, 8, 10, 14, a), s.rect(5, 10, 10, 12, b), line([(x, 7) for x in range(5, 11)], hexc("#C9CDD0"))
        for k, (x, y, r) in enumerate(((8, 5, 2), (6, 3, 2), (10, 3, 2.2), (8, 1.5, 2))):
            s.ellipse(x, y, r, r * 0.8, mix(lights[0], (255, 255, 255), 0.15 * (k % 3)))
        s.outline(shade(a, 0.35))
        return s
    if fam == "saltarello":
        for k in range(5):
            s.rect(3 + (k % 2), 12 - 2 * k, 10 + (k % 2), 13 - 2 * k, a if k % 2 else c)
        line([(7, y) for y in range(4, 14)], b), line(((11, 3), (12, 2), (13, 1)), FUSE), s.px(13, 1, hexc("#FFD257"))
        s.outline(shade(b, 0.4))
        return s
    if fam == "raffica":
        n = 5 if name == "schiocchetti" else 7
        for k in range(n):
            x, y = 3 + k * (2 if n == 5 else 1.5), 12 - k * (2 if n == 5 else 1.5)
            for d in range(3):
                s.px(int(x) - d, int(y) - d, shade(a, 1.1 - 0.15 * d)), s.px(int(x) + 1 + d, int(y) + 1 + d, shade(b if k % 2 else a, 1.0 - 0.12 * d))
        line(((13, 2), (14, 1)), FUSE), s.px(15, 0, hexc("#FFD257"))
        s.outline(shade(a, 0.35))
        return s
    if fam == "petardo":
        w, h = {"tuonetto": (4, 8), "colpo_tufo": (5, 8), "tuonone": (5, 9), "cannoncino": (6, 9), "gran_cannone": (7, 10)}[name]
        x0, y1 = 8 - (w + 1) // 2, 14
        tube(x0, y1 - h + 1, x0 + w - 1, y1)
        rows = SIGNS[name].split("|")
        for y in range(y1 - h + 3, y1 - 1):
            for x in range(x0 + 1, x0 + w - 1):
                if (x - x0 + y) % 3 == 0 or w > 5 and rows[(y - y1 + h) % 7][x - x0] == "#":
                    s.px(x, y, b)
        s.outline(shade(a, 0.32) if name != "gran_cannone" else (120, 116, 108))
        return s
    if fam == "moscone":
        s.rect(6, 5, 9, 13, a), line([(x, y) for y in (8, 11) for x in range(6, 10)], c), s.rect(6, 4, 9, 4, c), line(((6, 3), (9, 3)), hexc("#C8362E"))
        for k in range(4):
            line(((5 - k, 6 + k // 2), (5 - k, 7 + k // 2), (10 + k, 6 + k // 2), (10 + k, 7 + k // 2)), hexc("#E8F0E4"))
        s.outline((30, 44, 26))
        return s
    if fam == "candela":
        for k in range(10):
            for d in ((0, 1) if name == "cerino_levante" else (0, 1, 2)):
                s.px(3 + k + d, 13 - k + (d if d == 2 else 0), shade(b if k % 4 == 1 else a, 1.15 - 0.16 * d))
        for k, (x, y) in enumerate(((14, 2), (13, 1), (15, 1), (14, 0), (15, 3))):
            s.px(x, y, lights[k % len(lights)])
        s.outline(shade(b, 0.4))
        return s
    if fam == "razzo":
        line([(2 + k, 14 - k) for k in range(8)], STICK)
        for k in range(5):
            for d in (-1, 0, 1):
                s.px(8 + k + (d > 0), 8 - k + (d < 0) * -1 + (d > 0) * 0, shade(c if k == 4 else b if k == 1 else a, 1.1 - 0.12 * d))
        line(((13, 3), (14, 2), (13, 2)), c), line(((6, 11), (5, 12)), FUSE)
        s.outline(shade(a, 0.4) if name != "razzetto_rondone" else (128, 122, 112))
        return s
    # the batteries: a box seen from a corner, with its mouths
    w = {"batteria_egadi": 4, "batteria_mura": 5, "batteria_tonnara": 5, "torta_colombaia": 6, "finale_tre_torri": 7}[name]
    x0, y0 = 8 - w, 15 - (6 if w < 6 else 7)
    s.rect(x0, y0, x0 + 2 * w - 1, 14, a)
    for x in range(x0, x0 + 2 * w):
        s.px(x, 14, shade(b, 0.75)), s.px(x, y0, b)
        for k in range(3):
            s.px(min(15, x + (k > 1)), y0 - 1 - k, SOOT if (x + k) % 2 else mix(lights[(x + k) % len(lights)], CARD, 0.35))
    rows = SIGNS[name].split("|")
    for y in range(5 if w < 6 else 6):
        for x in range(7):
            if rows[y + (0 if w > 5 else 1)][x] == "#":
                s.px(8 - 4 + x + (w > 5) * 0, y0 + 1 + y, b)
    line(((x0 + 2 * w - 1, y0 - 4), (min(15, x0 + 2 * w), y0 - 5)), FUSE)
    s.outline(shade(a, 0.35) if name != "finale_tre_torri" else (110, 92, 140))
    return s


# ---------------------------------------------------------------- what flies about

def sparks():
    """The spark, the glow, the smoke and the little papers: drawn here, one picture for each moment."""
    folder = os.path.join(ASSETS, "textures", "particle")
    os.makedirs(folder, exist_ok=True)
    rng, names = random.Random(3101), {"scintilla": [], "bagliore": [], "fumo_botto": [], "coriandolo": []}

    def save(kind, img):
        n = "%s_%d" % (kind, len(names[kind]))
        img.save(os.path.join(folder, n + ".png"))
        names[kind].append("trapani_mafia:" + n)

    for r in (3.4, 3.0, 2.5, 2.0, 1.5, 1.0):  # white: the colour is given to each
        img = Image.new("RGBA", (8, 8))
        for y in range(8):
            for x in range(8):
                dx, dy = abs(x - 3.5), abs(y - 3.5)
                v = max(0.0, 1 - math.hypot(dx, dy) / (r * 0.8)) + 0.8 * max(0.0, 1 - dx / r) * (dy < 1) + 0.8 * max(0.0, 1 - dy / r) * (dx < 1)
                if v > 0.12:
                    img.putpixel((x, y), (255, 255, 255, min(255, int(255 * v))))
        save("scintilla", img)
    img = Image.new("RGBA", (32, 32))
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5) / 15.5
            if d < 1:
                img.putpixel((x, y), (255, 255, 255, int(235 * (1 - d) ** 2.2)))
    save("bagliore", img)
    for k in range(6):  # a puff that opens and thins
        img, r = Image.new("RGBA", (16, 16)), 4.2 + 0.62 * k
        lumps = [(8 + rng.uniform(-1, 1) * (1 + 0.55 * k), 8 + rng.uniform(-1, 1) * (1 + 0.45 * k), r * rng.uniform(0.5, 0.8)) for _ in range(6)]
        for y in range(16):
            for x in range(16):
                v = max((1 - math.hypot(x + 0.5 - cx, y + 0.5 - cy) / q for cx, cy, q in lumps), default=0)
                if v > 0.05:
                    tone = int(255 * (0.86 + 0.14 * min(1, v * 1.6) - 0.1 * (y / 15)))
                    img.putpixel((x, y), (tone, tone, tone, int(min(1, v * 2.2) * (228 - 26 * k))))
        save("fumo_botto", img)
    for shape in ("####|####|####", ".##.|####|.##.", "#...|##..|####", "####|...."):
        img, rows = Image.new("RGBA", (8, 8)), shape.split("|")
        for y, row in enumerate(rows):
            for x, d in enumerate(row):
                if d == "#":
                    f = 255 if y < 2 else 226
                    img.putpixel((2 + x, 2 + y), (f, f, f, 255))
        save("coriandolo", img)
    for kind, pictures in names.items():
        write(os.path.join(ASSETS, "particles", kind + ".json"), {"textures": pictures})
    return sum(map(len, names.values()))


def pictures():
    os.makedirs(os.path.join(ASSETS, "textures", "item"), exist_ok=True)
    for name, p in GOODS.items():
        full = "botto_" + name
        icon(name, p).img.save(os.path.join(ASSETS, "textures", "item", full + ".png"))
        write(os.path.join(ASSETS, "models", "item", full + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "trapani_mafia:item/" + full}})
        ready = one(full + "_in_mano")
        if p["mano"]:  # one that burns in the hand
            ready = {"type": "minecraft:condition", "property": "minecraft:has_component", "component": "trapani_mafia:botto_acceso", "on_true": one(full + "_acceso"), "on_false": ready}
        write(os.path.join(ASSETS, "items", full + ".json"), {"model": {"type": "minecraft:select", "property": "minecraft:display_context", "cases": [{"when": ["gui", "on_shelf"], "model": one(full)}], "fallback": ready}})
        write(os.path.join(ASSETS, "items", full + "_spento.json"), {"model": one(full + "_spento")})
    # the emblems for the label the game shows (Etichetta)
    write(os.path.join(MAIN, "data", "trapani_mafia", "silvestro", "stemmi.json"), {"nota": "Gli stemmi delle confezioni, sette per sette, con i colori dell'incarto: disegnati in tools/gen_silvestro.py, che scrive questo file.",
                                                                                    "stemmi": {k: {"incarto": list(WRAP[k]), "segno": SIGNS[k].split("|")} for k in GOODS}})
    return len(GOODS)


def main():
    assert set(GOODS) == set(WRAP) == set(SIGNS), set(GOODS) ^ set(WRAP) | set(GOODS) ^ set(SIGNS)
    assert all(len(r) == 7 for v in SIGNS.values() for r in v.split("|")) and all(v.count("|") == 6 for v in SIGNS.values()), [k for k, v in SIGNS.items() if v.count("|") != 6 or any(len(r) != 7 for r in v.split("|"))]
    print(sparks(), "pictures of what flies,", pictures(), "little pictures")
    wanted = [n for n in sys.argv[1:]]
    if wanted == ["icone"]:
        return
    mcp = Mcp()
    try:
        for name, p in GOODS.items():
            if wanted and name not in wanted:
                continue
            size = SHEET.get(p["famiglia"], 64)
            while True:  # the smallest sheet it fits on
                t = Thing("botto_" + name + "_in_mano", 3100 + list(GOODS).index(name), size, unit=0.5)
                try:
                    MAKE[p["famiglia"]](t, name, p)
                    break
                except ValueError:
                    size *= 2
                    if size > 256:
                        raise
            t.carry(mcp, "silvestro")
            t.img.save(os.path.join(ASSETS, "textures", "item", t.name + ".png"))
            into_the_mod(name, p, t.img)
    finally:
        mcp.close()
    print(len(wanted) or len(GOODS), "through the MCP")


if __name__ == "__main__":
    main()
