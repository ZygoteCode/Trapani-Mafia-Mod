#!/usr/bin/env python3
"""
The things of the land one carries (phase 25): the tools, plain and good, the picking basket, the wheelbarrow, the gloves for the prickly pears; and, further on, what the land gives. The icon of each, and
the thing in the hand through the Blockbench MCP, as tools/gen_articoli.py does for the shops.

    python -P -E tools/gen_terra_oggetti.py [name...]
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_oggetti as ogg  # noqa: E402
from blockbench_mcp import Mcp  # noqa: E402
from entita_bb import hexc, plain, shade  # noqa: E402
from gen_item_textures import Sprite, out_dir  # noqa: E402
from gen_oggetti import MADE, SIDES, Thing, banded, into_the_mod, thing  # noqa: E402

FEATURE = "provincia"
ICONE = {}
WOOD, WOOD_DARK = (190, 146, 92), (140, 100, 58)
OLIVE, OLIVE_DARK = (156, 112, 66), (104, 70, 38)
IRON, IRON_LIGHT, IRON_DARK = (164, 172, 178), (206, 214, 218), (112, 120, 128)
STEEL, STEEL_LIGHT, STEEL_DARK = (190, 200, 208), (236, 242, 246), (128, 140, 152)


def icona(name):
    def keep(function):
        ICONE[name] = function
        return function
    return keep


# ---------------------------------------------------------------- the icons

def handle(s, good, a=(1, 14), n=11):
    light, dark = (OLIVE, OLIVE_DARK) if good else (WOOD, WOOD_DARK)
    for k in range(n):
        s.px(a[0] + k, a[1] - k, light), s.px(a[0] + k + 1, a[1] - k, dark)
    if good:
        s.px(a[0] + n - 2, a[1] - n + 2, (214, 176, 86)), s.px(a[0] + n - 1, a[1] - n + 2, (170, 130, 56))


def irons(good):
    return (STEEL, STEEL_LIGHT, STEEL_DARK) if good else (IRON, IRON_LIGHT, IRON_DARK)


def zappa(good):
    def draw():
        s = Sprite(2560)
        handle(s, good)
        c, light, dark = irons(good)
        for x, y, k in ((11, 2, light), (12, 3, c), (13, 4, c), (14, 5, dark), (10, 3, light), (11, 4, c), (12, 5, c), (13, 6, dark), (9, 4, light), (10, 5, c), (11, 6, dark), (8, 5, light), (9, 6, dark), (13, 3, light), (14, 4, dark)):
            s.px(x, y, k)
        s.outline((44, 34, 26))
        return s
    return draw


def vanga(good):
    def draw():
        s = Sprite(2561)
        handle(s, good, (2, 13), 8)
        c, light, dark = irons(good)
        for x, y in ((9, 6), (10, 6), (10, 5), (11, 5), (11, 6), (9, 5), (10, 7), (12, 4), (11, 4), (12, 5), (13, 3), (12, 3), (13, 4), (11, 3), (10, 4), (12, 6), (13, 5), (14, 2), (13, 2), (14, 3)):
            s.px(x, y, c)
        for x, y in ((9, 5), (10, 4), (11, 3), (12, 3), (13, 2)):
            s.px(x, y, light)
        for x, y in ((10, 7), (11, 6), (12, 6), (13, 5), (14, 3)):
            s.px(x, y, dark)
        for x, y in ((1, 13), (2, 14), (1, 14), (3, 14), (0, 13)):
            s.px(x, y, OLIVE if good else WOOD)
        s.outline((44, 34, 26))
        return s
    return draw


def rastrello(good):
    def draw():
        s = Sprite(2562)
        handle(s, good)
        c, light, dark = irons(good)
        for k in range(7):
            s.px(8 + k, 1 + k, light if k < 3 else c)
            if k % 2 == 0:
                s.px(7 + k, 2 + k, dark), s.px(6 + k, 3 + k, dark)
        s.outline((44, 34, 26))
        return s
    return draw


def forbici(good):
    def draw():
        s = Sprite(2563)
        c, light, dark = irons(good)
        for k in range(6):
            s.px(7 + k, 7 - k, light), s.px(8 + k, 7 - k, c)
        for k in range(4):
            s.px(8 + k, 8 - k // 2, c), s.px(9 + k, 9 - k // 2 - (k > 1), dark)
        grip = (196, 58, 44) if not good else (58, 110, 72)
        low = (142, 38, 30) if not good else (36, 76, 48)
        for x, y in ((6, 8), (5, 9), (4, 10), (3, 11), (2, 12), (2, 13), (7, 9), (7, 10), (6, 11), (6, 12), (5, 13), (4, 14)):
            s.px(x, y, grip), s.px(x + 1, y, low)
        s.px(7, 8, (226, 196, 110)), s.px(8, 8, (190, 156, 74))
        s.outline((40, 28, 26))
        return s
    return draw


for tool, make in (("zappa", zappa), ("vanga", vanga), ("rastrello", rastrello), ("forbici", forbici)):
    ICONE[{"zappa": "zappa_orto", "forbici": "forbici_pota"}.get(tool, tool)] = make(False)
    ICONE[{"zappa": "zappa_buona", "vanga": "vanga_buona", "rastrello": "rastrello_buono", "forbici": "forbici_buone"}[tool]] = make(True)


@icona("cesto_raccolta")
def _():
    s = Sprite(2564)
    for y in range(8, 15):
        for x in range(2 + (y > 12), 14 - (y > 12)):
            s.px(x, y, (206, 164, 98) if (x + y) % 2 else (164, 120, 64))
    s.rect(1, 7, 14, 8, (222, 184, 118)), s.rect(2, 14, 13, 14, (128, 90, 46))
    for x, y in ((2, 6), (2, 5), (3, 4), (4, 3), (5, 2), (6, 2), (7, 1), (8, 1), (9, 2), (10, 2), (11, 3), (12, 4), (13, 5), (13, 6)):
        s.px(x, y, (186, 142, 80))
    s.rect(4, 6, 6, 7, (96, 140, 66)), s.rect(8, 6, 10, 7, (206, 62, 44)), s.px(7, 6, (232, 172, 60))
    s.outline((62, 42, 22))
    return s


@icona("carriola_orto")
def _():
    s = Sprite(2565)
    for y in range(5, 10):
        s.rect(3 + (y - 5) // 2, y, 12 - (y - 5) // 2, y, (74, 136, 88) if y > 5 else (112, 176, 124))
    s.rect(4, 4, 11, 4, (120, 82, 54)), s.rect(6, 3, 9, 3, (138, 98, 66))
    for k in range(5):
        s.px(11 + k, 9 - k // 2, WOOD), s.px(11 + k, 10 - k // 2, WOOD_DARK)
    s.rect(10, 10, 10, 13, (92, 98, 106)), s.ellipse(4, 12, 2.6, 2.6, (42, 44, 50), False), s.ellipse(4, 12, 1, 1, (176, 182, 188), False)
    s.outline((30, 40, 32))
    return s


@icona("guanti_spine")
def _():
    s = Sprite(2566)
    for dx, dy, c, low in ((6, 1, (206, 158, 86), (164, 118, 56)), (0, 3, (224, 178, 104), (182, 134, 68))):
        s.rect(dx + 2, dy + 4, dx + 7, dy + 9, c), s.rect(dx + 2, dy + 10, dx + 7, dy + 11, (92, 118, 82))
        for k in range(3):
            s.rect(dx + 3 + k * 2 - (k == 0), dy + 1 + (k == 0), dx + 3 + k * 2 - (k == 0), dy + 4, c)
        s.rect(dx + 1, dy + 6, dx + 1, dy + 7, c), s.rect(dx + 7, dy + 4, dx + 7, dy + 9, low)
    s.outline((66, 46, 24))
    return s


def frutti(seed, colour, spots, leaf=(86, 140, 62), stalk=(110, 78, 46), outline=(56, 34, 22), radius=2.9):
    """Three pieces of fruit, a leaf."""
    def draw():
        s = Sprite(seed)
        for x, y in ((5, 10.4), (10.6, 10.8), (8, 6.2)):
            s.ellipse(x, y, radius, radius, colour)
            s.px(int(x) - 1, int(y) - 1, tuple(min(255, c + 46) for c in colour))
        s.speckle(spots, 12)
        s.px(8, 3, stalk), s.px(8, 2, stalk), s.px(9, 2, leaf), s.px(10, 2, leaf), s.px(10, 1, leaf), s.px(11, 2, leaf), s.px(11, 1, leaf)
        s.outline(outline)
        return s
    return draw


ICONE["fichi"] = frutti(2570, (96, 62, 104), (132, 92, 134))
ICONE["melograni"] = frutti(2572, (196, 62, 48), (228, 116, 72), radius=3.1)
ICONE["nespole"] = frutti(2573, (238, 170, 66), (210, 132, 44), radius=2.7)


@icona("limoni")
def _():
    s = Sprite(2571)
    for x, y in ((5, 10.6), (10.8, 9.4), (7.4, 5.6)):
        s.ellipse(x, y, 3.3, 2.5, (244, 214, 58)), s.px(int(x) - 3, int(y), (222, 184, 40)), s.px(int(x) + 3, int(y), (222, 184, 40)), s.px(int(x) - 1, int(y) - 1, (255, 242, 150))
    s.px(11, 5, (86, 140, 62)), s.px(12, 4, (86, 140, 62)), s.px(12, 5, (64, 112, 48)), s.px(11, 6, (110, 78, 46))
    s.outline((92, 70, 18))
    return s


@icona("gelsi")
def _():
    s = Sprite(2574)
    for x, y in ((5, 9), (10.6, 10), (8, 5.4)):
        s.ellipse(x, y, 2.3, 3.2, (74, 30, 62))
        for dx, dy in ((-1, -1), (1, 0), (0, 1), (-1, 2), (1, -2)):
            s.px(int(x) + dx, int(y) + dy, (128, 52, 92))
        s.px(int(x), int(y) - 4, (96, 140, 66))
    s.outline((34, 14, 30))
    return s


@icona("mandorle_guscio")
def _():
    s = Sprite(2575)
    for x, y in ((5, 10), (10.8, 10.6), (8, 5.6)):
        s.ellipse(x, y, 2.6, 3.4, (188, 140, 86))
        for dy in (-2, 0, 2):
            s.px(int(x) - 1, int(y) + dy, (148, 104, 58)), s.px(int(x) + 1, int(y) + dy - 1, (150, 106, 60))
    s.outline((76, 48, 26))
    return s


@icona("ficodindia_spine")
def _():
    s = Sprite(2576)
    for x, y, c in ((5, 10, (206, 70, 46)), (11, 10, (232, 150, 52)), (8, 5, (190, 66, 92))):
        s.ellipse(x, y, 2.6, 3.4, c)
        for dx, dy in ((-1, -2), (1, -1), (-1, 1), (1, 2), (0, 0)):
            s.px(int(x) + dx, int(y) + dy, (250, 240, 196))
        s.rect(int(x) - 1, int(y) - 4, int(x) + 1, int(y) - 4, (120, 150, 80))
    s.outline((70, 30, 24))
    return s


@icona("capperi_freschi")
def _():
    s = Sprite(2577)
    for x, y in ((4, 11), (8, 12), (12, 10.6), (6, 8), (10, 7.6), (8, 4.6)):
        s.ellipse(x, y, 1.9, 2.1, (104, 140, 72)), s.px(int(x) - 1, int(y) - 1, (160, 190, 118)), s.px(int(x), int(y) - 2, (132, 98, 58))
    s.outline((38, 54, 26))
    return s


def vasetto(seed, colour, cloth, light=(255, 214, 120)):
    """A jar with a cloth on its lid and a label nobody has printed."""
    def draw():
        s = Sprite(seed)
        s.rect(3, 6, 12, 14, colour), s.rect(3, 6, 3, 13, tuple(min(255, c + 40) for c in colour)), s.rect(12, 7, 12, 14, tuple(int(c * 0.7) for c in colour))
        s.rect(5, 8, 10, 12, (244, 238, 220)), s.rect(6, 9, 9, 9, (150, 128, 104)), s.rect(6, 11, 8, 11, (170, 150, 126)), s.px(4, 7, light)
        for y in range(2, 6):
            for x in range(2 + (y < 3), 14 - (y < 3)):
                s.px(x, y, cloth if (x // 2 + y // 2) % 2 == 0 else (246, 242, 230))
        s.rect(3, 5, 12, 5, (190, 160, 104))
        s.outline((58, 38, 24))
        return s
    return draw


ICONE["marmellata_arance"] = vasetto(2580, (226, 128, 36), (190, 52, 44))
ICONE["marmellata_limoni"] = vasetto(2581, (238, 206, 62), (62, 108, 150), (255, 246, 190))


@icona("fichi_secchi")
def _():
    s = Sprite(2582)
    for x, y in ((4.4, 11), (8.4, 11.6), (12, 10.6), (6.4, 7.6), (10.4, 7.2)):
        s.ellipse(x, y, 2.4, 1.9, (150, 106, 60)), s.px(int(x), int(y), (196, 152, 96)), s.px(int(x) + 1, int(y) + 1, (112, 74, 40))
    for x in range(1, 15):
        s.px(x, 5 if x % 5 == 0 else 14, (210, 176, 112))
    s.rect(2, 13, 13, 14, (204, 168, 104))
    s.outline((66, 42, 22))
    return s


def bottiglia(seed, glass, wine, cap, label=(242, 234, 214)):
    def draw():
        s = Sprite(seed)
        s.rect(5, 6, 10, 15, wine), s.rect(5, 6, 5, 14, tuple(min(255, c + 46) for c in wine)), s.rect(10, 7, 10, 15, tuple(int(c * 0.66) for c in wine))
        s.rect(6, 4, 9, 5, glass), s.rect(7, 1, 8, 4, glass), s.rect(7, 0, 8, 1, cap)
        s.rect(5, 9, 10, 13, label), s.rect(6, 10, 9, 10, (142, 108, 74)), s.rect(6, 12, 8, 12, (176, 150, 118))
        s.outline((30, 26, 22))
        return s
    return draw


ICONE["vino_bianco"] = bottiglia(2583, (168, 186, 104), (214, 202, 116), (206, 172, 84))
ICONE["vino_rosso"] = bottiglia(2584, (58, 74, 48), (92, 26, 44), (140, 38, 52))
ICONE["vino_liquoroso"] = bottiglia(2585, (120, 78, 40), (166, 96, 40), (62, 44, 32), (232, 214, 176))


def mazzetto(seed, green, top, band):
    def draw():
        s = Sprite(seed)
        for k in range(7):
            for y in range(3 + abs(k - 3), 11):
                s.px(5 + k - (1 if y < 7 and k < 3 else 0) + (1 if y < 7 and k > 3 else 0), y, green if (k + y) % 3 else tuple(int(c * 0.8) for c in green))
            s.px(5 + k - (1 if k < 3 else -1 if k > 3 else 0), 2 + abs(k - 3), top), s.px(4 + k + (k > 3), 3 + abs(k - 3), top)
        s.rect(6, 10, 10, 11, band), s.rect(7, 12, 9, 15, tuple(int(c * 0.7) for c in green))
        s.outline((40, 52, 26))
        return s
    return draw


ICONE["origano"] = mazzetto(2578, (116, 146, 86), (160, 134, 178), (206, 172, 110))
ICONE["finocchietto"] = mazzetto(2579, (132, 176, 82), (226, 206, 66), (206, 172, 110))


# ---------------------------------------------------------------- in the hand

def staff(t, good, low=-8, high=15):
    a, b = ("#9C7042", "#6E4A28") if good else ("#C89C64", "#A2784A")
    grain = lambda side, i, j, w, h: shade(hexc(b) if (i + j * 3) % 7 == 0 else hexc(a), SIDES.get(side, 1.0))  # noqa: E731
    t.box("manico", (7.4, low, 7.4), (1.2, high - low, 1.2), grain)
    if good:
        t.box("ghiera", (7.1, high - 1.6, 7.1), (1.8, 1.2, 1.8), plain("#D2AC54"))


def metal(good):
    a, b, c = ("#EEF3F6", "#C2CCD4", "#8C98A4") if good else ("#C8D0D4", "#A2AAB0", "#727A82")
    return banded(a, b, b, c)


def in_mano(tool, name, good, seed):
    def make():
        t = Thing(name, seed, 64)
        iron = metal(good)
        if tool == "zappa":
            staff(t, good, high=16)
            t.box("occhio", (6.6, 14.6, 6.4), (2.8, 1.8, 3.2), iron)
            t.box("lama", (5.4, 13.8, 1.4), (5.2, 0.7, 5.2), iron, turn=(-24, 0, 0, (8, 14.4, 6.6)))
            t.box("filo", (5.2, 13.7, 0.8), (5.6, 0.6, 0.9), plain("#F2F6F8" if good else "#D6DCE0"), turn=(-24, 0, 0, (8, 14.4, 6.6)))
        elif tool == "vanga":
            staff(t, good, high=9)
            t.box("collo", (7, 7.6, 7), (2, 3, 2), iron), t.box("pala", (4.6, 10, 7.5), (6.8, 6.4, 0.9), iron), t.box("punta", (5.6, 16.4, 7.6), (4.8, 1.2, 0.7), plain("#F2F6F8" if good else "#D6DCE0"))
            t.box("costola", (7.4, 10, 7.1), (1.2, 4.6, 0.5), plain("#8C98A4")), t.box("impugnatura", (5.6, -9, 7.3), (4.8, 1.3, 1.4), plain("#6E4A28" if good else "#A2784A"))
        elif tool == "rastrello":
            staff(t, good, high=15)
            t.box("traversa", (2.6, 14.4, 7.2), (10.8, 1.2, 1.6), iron)
            for k in range(6 if not good else 7):
                step = 10 / (5 if not good else 6)
                t.box("dente_%d" % k, (2.7 + k * step - 0.2, 14.2, 3.6), (0.8, 0.8, 3.8), plain("#8C98A4" if good else "#727A82"), turn=(-16, 0, 0, (8, 14.6, 7.4)))
        else:
            grip = "#3E7A50" if good else "#C23C2C"
            t.box("lama_a", (6.6, 8, 7.6), (1.8, 6.6, 0.7), iron, turn=(0, 0, 9, (8, 8, 8))), t.box("lama_b", (7.7, 8, 7.2), (1.4, 5.6, 0.6), iron, turn=(0, 0, -10, (8, 8, 8)))
            t.box("perno", (7.3, 7.3, 6.9), (1.4, 1.4, 1.8), plain("#E0C070"))
            t.box("impugnatura_a", (8, 0.4, 7.4), (1.4, 7.4, 1.2), plain(grip), turn=(0, 0, 13, (8, 8, 8))), t.box("impugnatura_b", (6.6, 0.4, 7.4), (1.4, 7.4, 1.2), plain(grip), turn=(0, 0, -13, (8, 8, 8)))
            t.box("molla", (7, 5.2, 7.6), (2, 0.9, 0.8), plain("#C8D0D4"))
        return t
    return make


for k, (tool, good, name) in enumerate((("zappa", False, "zappa_orto"), ("vanga", False, "vanga"), ("rastrello", False, "rastrello"), ("forbici", False, "forbici_pota"),
                                        ("zappa", True, "zappa_buona"), ("vanga", True, "vanga_buona"), ("rastrello", True, "rastrello_buono"), ("forbici", True, "forbici_buone"))):
    MADE[name] = (in_mano(tool, name, good, 3720 + k), "dritto")


@thing("appeso")
def cesto_raccolta():
    t = Thing("cesto_raccolta", 3730, 64)
    weave = ogg.woven("#D4AC6A", "#A47C42")
    t.box("fondo", (3, 0.6, 4), (10, 0.8, 8), weave)
    t.box("lato_a", (2.4, 1, 3.4), (11.2, 5.6, 0.8), weave), t.box("lato_b", (2.4, 1, 11.8), (11.2, 5.6, 0.8), weave)
    t.box("lato_c", (2.4, 1, 4.2), (0.8, 5.6, 7.6), weave), t.box("lato_d", (12.8, 1, 4.2), (0.8, 5.6, 7.6), weave)
    t.box("orlo_a", (2, 6.4, 3), (12, 0.9, 1.2), plain("#E0BC80")), t.box("orlo_b", (2, 6.4, 11.8), (12, 0.9, 1.2), plain("#E0BC80")), t.box("orlo_c", (2, 6.4, 4.2), (1.2, 0.9, 7.6), plain("#E0BC80"))
    t.box("orlo_d", (12.8, 6.4, 4.2), (1.2, 0.9, 7.6), plain("#E0BC80"))
    t.box("manico_a", (2.2, 7, 7.4), (0.8, 5, 1.2), weave), t.box("manico_b", (13, 7, 7.4), (0.8, 5, 1.2), weave), t.box("manico_c", (2.2, 12, 7.4), (11.6, 0.9, 1.2), weave)
    t.box("verdura", (3.4, 4.8, 4.4), (4.4, 2.2, 7.2), ogg.mottled("#6E9A4A", "#8CC152", "#4E7A34", often=36)), t.box("pomodori", (8, 4.6, 4.4), (4.6, 2.2, 7.2), ogg.mottled("#CC4030", "#E8604A", "#A83022", often=36))
    return t


@thing("piatto")
def carriola_orto():
    t = Thing("carriola_orto", 3731, 64)
    green = banded("#6FAE80", "#4C8A5C", "#4C8A5C", "#38684A")
    t.box("vasca", (4.4, 4.6, 3), (7.2, 0.8, 8), green), t.box("sponda_a", (3.6, 5, 2.6), (0.8, 3.4, 8.8), green, turn=(0, 0, 12, (4, 5, 7))), t.box("sponda_b", (11.6, 5, 2.6), (0.8, 3.4, 8.8), green, turn=(0, 0, -12, (12, 5, 7)))
    t.box("sponda_c", (4.2, 5, 11), (7.6, 3.4, 0.8), green), t.box("sponda_d", (4.2, 5, 2.4), (7.6, 3, 0.8), green), t.box("terra", (4.4, 5.4, 3.2), (7.2, 2, 7.8), ogg.mottled("#7A5238", "#5A3A28", often=30))
    for k, x in enumerate((4.6, 10.6)):
        t.box("stanga_%d" % k, (x, 4, 0.6), (0.8, 0.8, 15), plain("#C89C64")), t.box("gamba_%d" % k, (x, 1.2, 9), (0.8, 3, 0.8), plain("#5A6068"))
        t.box("presa_%d" % k, (x - 0.1, 3.9, 14), (1, 1, 2), plain("#2A2C32"))
    t.box("ruota", (7.2, 1, -0.6), (1.6, 4, 1.8), plain("#2A2C32")), t.box("ruota_b", (7.21, 2.1, -1.7), (1.58, 1.8, 4), plain("#2A2C32")), t.box("mozzo", (6.4, 2.6, -0.1), (3.2, 0.8, 0.8), plain("#B0B8BE"))
    return t


@thing("dritto")
def guanti_spine():
    t = Thing("guanti_spine", 3732, 64)
    leather = ogg.mottled("#D8AA66", "#C29250", often=16)
    for k, (x, z, a) in enumerate(((2.4, 7, 5), (8.2, 8.2, -7))):
        turn = (0, 0, a, (x + 2.6, 6, z + 1))
        t.box("palmo_%d" % k, (x, 4, z), (5, 5, 1.8), leather, turn=turn), t.box("polso_%d" % k, (x - 0.2, 1, z - 0.2), (5.4, 3, 2.2), plain("#5E7A54"), turn=turn)
        for n in range(4):
            t.box("dito_%d%d" % (k, n), (x + 0.1 + n * 1.24, 9, z + 0.1), (1.1, (2.4, 3.2, 3, 2.2)[n], 1.6), leather, turn=turn)
        t.box("pollice_%d" % k, (x - 1.1, 5.4, z + 0.1), (1.2, 2.8, 1.5), leather, turn=turn)
    return t


def mucchio(name, seed, colours, r=2.7, flat=1.0, spots=None, tall=False):
    """A handful of fruit in the palm: four, one on the others, each with its light."""
    def build():
        t = Thing(name, seed, 64)
        for k, (x, y, z) in enumerate(((5.2, 4.4, 6), (10.8, 4.6, 6.6), (8, 4.4, 11), (8, 4.4 + r * 1.5 * flat, 7.8))):
            c = colours[k % len(colours)]
            paint = ogg.mottled(c, *(spots or [c]), often=18)
            if tall:
                t.box("frutto_%d" % k, (x - r * 0.62, y - r, z - r * 0.62), (r * 1.24, r * 2, r * 1.24), paint), t.box("cima_%d" % k, (x - r * 0.4, y - r * 1.2, z - r * 0.4), (r * 0.8, r * 2.4, r * 0.8), paint)
            else:
                ogg.ball(t, "frutto_%d" % k, x, y, z, r, paint, flat)
        t.box("picciolo", (7.7, 4.4 + r * 2.4 * flat, 7.5), (0.6, 1.6, 0.6), plain("#6E4E2E")), t.box("foglia", (8.2, 4.4 + r * 2.4 * flat + 0.8, 7.2), (2.8, 0.4, 1.4), plain("#568C3E"), turn=(0, 0, 18, (8.2, 10, 8)))
        return t
    return build


for name, seed, build in (("fichi", 3740, dict(colours=("#5E3E68", "#6E4A74", "#54365E"), spots=("#84608A",))), ("limoni", 3741, dict(colours=("#F4D63A",), flat=0.8, spots=("#E2BE2C", "#FBE97E"))),
                          ("melograni", 3742, dict(colours=("#C43E30", "#D4583A"), r=3, spots=("#E07A4A",))), ("nespole", 3743, dict(colours=("#EEAA42",), r=2.4, spots=("#D2842C", "#F8C870"))),
                          ("gelsi", 3744, dict(colours=("#4A1E3E", "#5E2648"), r=2.1, spots=("#80345C", "#2E1228"), tall=True)), ("mandorle_guscio", 3745, dict(colours=("#BC8C56", "#C89A64"), r=2.3, spots=("#94683A",), tall=True)),
                          ("ficodindia_spine", 3746, dict(colours=("#CE462E", "#E89634", "#BE425C"), r=2.6, spots=("#FAF0C4", "#FAF0C4"), tall=True)), ("capperi_freschi", 3747, dict(colours=("#688C48", "#76995A"), r=1.6, spots=("#A0BE76",)))):
    MADE[name] = (mucchio(name, seed, **build), "piatto")


def barattolo(name, seed, colour, cloth):
    def build():
        t = Thing(name, seed, 64)
        t.box("vetro", (4, 1, 4), (8, 8.4, 8), lambda side, i, j, w, h: hexc("#F4EFDE") if side == "front" and 2 <= i <= w - 3 and 2 <= j <= h - 3 else shade(hexc(colour), SIDES.get(side, 1.0)))
        t.box("coperchio", (3.8, 9.4, 3.8), (8.4, 1, 8.4), plain("#C6A15C"))
        check = lambda side, i, j, w, h: shade(hexc(cloth if (i // 2 + j // 2) % 2 == 0 else "#F6F2E6"), SIDES.get(side, 1.0))  # noqa: E731
        t.box("telo", (3.4, 10.2, 3.4), (9.2, 1, 9.2), check), t.box("spago", (3.5, 9.6, 3.5), (9, 0.5, 9), plain("#D8BC86"))
        for k, (x, z) in enumerate(((3.2, 3.2), (11, 3.2), (3.2, 11), (11, 11))):
            t.box("lembo_%d" % k, (x, 8.4, z), (1.8, 2, 1.8), check)
        return t
    return build


MADE["marmellata_arance"] = (barattolo("marmellata_arance", 3750, "#E28024", "#BE342C"), "dritto")
MADE["marmellata_limoni"] = (barattolo("marmellata_limoni", 3751, "#EECE3E", "#3E6C96"), "dritto")


@thing("piatto")
def fichi_secchi():
    t = Thing("fichi_secchi", 3752, 64)
    t.box("cannizzo", (1.6, 3, 2.6), (12.8, 0.6, 10.8), lambda side, i, j, w, h: shade(hexc("#D8BC86" if j % 2 else "#BE9C62"), SIDES.get(side, 1.0)))
    for k, (x, z) in enumerate(((3, 4), (7, 3.6), (11, 4.2), (4.6, 7.6), (9, 7.4), (3.4, 11), (7.6, 10.8), (11.2, 10.4))):
        t.box("fico_%d" % k, (x - 1.4, 3.6, z - 1.2), (2.8, 1.3, 2.4), ogg.mottled("#966A3C", "#C49860", "#704A28", often=30), turn=(0, k * 23, 0, (x, 4, z)))
    return t


def vetro(name, seed, glass, wine, cap, label="#F2EAD6"):
    def build():
        t = Thing(name, seed, 64)
        t.box("corpo", (5.2, 0, 5.2), (5.6, 9.4, 5.6), lambda side, i, j, w, h: hexc(label) if side == "front" and 3 <= j <= 7 else shade(hexc(wine), SIDES.get(side, 1.0) * (1.16 if i == 0 else 1)))
        t.box("spalla", (5.9, 9.4, 5.9), (4.2, 1.4, 4.2), plain(glass)), t.box("collo", (7, 10.8, 7), (2, 4, 2), plain(glass)), t.box("capsula", (6.9, 13.4, 6.9), (2.2, 2.2, 2.2), plain(cap))
        return t
    return build


MADE["vino_bianco"] = (vetro("vino_bianco", 3753, "#A8BA68", "#D6CA74", "#CEAC54"), "dritto")
MADE["vino_rosso"] = (vetro("vino_rosso", 3754, "#3A4A30", "#5C1A2C", "#8C2634"), "dritto")
MADE["vino_liquoroso"] = (vetro("vino_liquoroso", 3755, "#784E28", "#A66028", "#3E2C20", "#E8D6B0"), "dritto")


def mazzo(name, seed, green, top):
    def build():
        t = Thing(name, seed, 64)
        for k, (x, z, a, b) in enumerate(((8, 8, 0, 0), (6.4, 7.4, 12, 0), (9.8, 8.4, -13, 0), (8, 6.4, 0, 12), (8.4, 9.8, 0, -12))):
            t.box("stelo_%d" % k, (x - 0.3, 1, z - 0.3), (0.6, 10, 0.6), plain("#7A8A4A"), turn=(b, 0, a, (8, 2, 8)))
            t.box("ciuffo_%d" % k, (x - 1.2, 7 + k % 2, z - 1.2), (2.4, 6, 2.4), ogg.mottled(green, top, often=26), turn=(b, 0, a, (8, 2, 8)))
            t.box("fiore_%d" % k, (x - 1.5, 12.6 + k % 2, z - 1.5), (3, 1.4, 3), ogg.mottled(top, green, often=30), turn=(b, 0, a, (8, 2, 8)))
        t.box("legaccio", (6.4, 4.2, 6.4), (3.2, 1.2, 3.2), plain("#CEAC6E"))
        return t
    return build


MADE["origano"] = (mazzo("origano", 3748, "#74925A", "#A086B2"), "dritto")
MADE["finocchietto"] = (mazzo("finocchietto", 3749, "#84B052", "#E2CE42"), "dritto")


# ---------------------------------------------------------------- the jewels made to measure by the coral worker (phase 25 [IT-45])

GOLD, GOLD_LIGHT, GOLD_DARK, CORAL, CORAL_LIGHT, CORAL_DARK = (214, 170, 66), (246, 212, 120), (150, 108, 34), (206, 44, 50), (244, 122, 110), (140, 24, 32)


@icona("orecchini_corallo")
def orecchini_icona():
    s = Sprite(2590)
    for x in (4, 11):
        s.px(x, 1, GOLD_LIGHT), s.px(x + 1, 2, GOLD), s.px(x, 3, GOLD), s.px(x - 1, 2, GOLD_DARK)
        s.rect(x, 4, x, 5, GOLD)
        s.ellipse(x + 0.5, 7.5, 2.2, 2.2, GOLD)
        s.px(x, 7, CORAL_LIGHT), s.px(x + 1, 7, CORAL), s.px(x, 8, CORAL), s.px(x - 1, 7, CORAL_DARK)
        s.ellipse(x + 0.5, 12, 2.0, 2.8, CORAL)
        s.px(x, 11, CORAL_LIGHT), s.px(x + 1, 13, CORAL_DARK), s.px(x, 14, GOLD)
    s.outline((92, 40, 20))
    return s


@icona("spilla_corallo")
def spilla_icona():
    s = Sprite(2591)
    s.ellipse(8, 8, 7, 5.4, GOLD)
    s.ellipse(8, 8, 5.4, 4, (250, 238, 210))
    for x, y, c in ((5, 10, CORAL), (6, 9, CORAL), (7, 8, CORAL), (8, 7, CORAL), (9, 6, CORAL), (10, 5, CORAL_LIGHT), (8, 9, CORAL_DARK), (9, 9, CORAL), (10, 9, CORAL), (11, 8, CORAL_LIGHT), (6, 7, CORAL), (5, 6, CORAL_LIGHT), (7, 6, CORAL), (7, 5, CORAL_LIGHT)):
        s.px(x, y, c)
    for x, y in ((1, 8), (14, 8), (4, 3), (11, 3), (4, 12), (11, 12), (8, 2), (8, 13)):
        s.px(x, y, CORAL)
    s.outline((92, 58, 20))
    return s


@icona("specchietto_corallo")
def specchietto_icona():
    s = Sprite(2592)
    s.rect(7, 10, 8, 15, GOLD), s.rect(7, 10, 7, 15, GOLD_LIGHT), s.px(7, 14, CORAL), s.px(8, 12, CORAL)
    s.ellipse(8, 5.8, 5.6, 5.6, GOLD)
    s.ellipse(8, 5.8, 3.9, 3.9, (190, 216, 226))
    for x, y in ((6, 4), (7, 4), (6, 5)):
        s.px(x, y, (240, 250, 252))
    for x, y in ((8, 0), (4, 1), (12, 2), (2, 5), (13, 6), (3, 9), (11, 10), (12, 9)):
        s.px(x, y, CORAL)
    s.outline((92, 58, 20))
    return s


ORO, ROSSO = ogg.mottled("#D6AA42", "#F0CC6A", "#A87C24", often=20), ogg.mottled("#D2353C", "#F06A62", often=30)


@thing("dritto")
def orecchini_corallo():
    """Two drops of coral under a gold flower, on their hooks."""
    t = Thing("orecchini_corallo", 3761, 64)
    for k, x in enumerate((4.8, 11.2)):
        t.box("gancio_%d" % k, (x - 0.3, 12.2, 7.7), (0.6, 2.2, 0.6), plain("#C9A646"))
        t.box("gancio_su_%d" % k, (x - 0.3, 14.4, 6.6), (0.6, 0.6, 1.7), plain("#C9A646"))
        t.box("fiore_%d" % k, (x - 1.6, 10, 7.4), (3.2, 2.4, 1.2), ORO)
        t.box("fiore_su_%d" % k, (x - 1.1, 9.6, 7.3), (2.2, 3.2, 1.4), ORO)
        ogg.ball(t, "bottone_%d" % k, x, 11.2, 7.2, 0.9, ROSSO)
        ogg.ball(t, "goccia_%d" % k, x, 6.8, 8, 1.7, ROSSO, 1.5)
        t.box("punta_%d" % k, (x - 0.5, 3.6, 7.5), (1, 0.8, 1), ORO)
    return t


@thing("dritto")
def spilla_corallo():
    """An oval brooch: a little branch of coral on enamel, in its frame of gilded copper."""
    t = Thing("spilla_corallo", 3762, 64)
    ogg.round_(t, "cornice", 8, 4, 8, 5.4, 0.9, ORO)
    ogg.round_(t, "smalto", 8, 4.86, 8, 4.0, 0.2, plain("#F6EED8"))
    for k, (x, z, long_, a) in enumerate(((5.2, 10.2, 6.6, 42), (7.4, 8, 3.2, -12), (6.6, 8.6, 2.8, 86))):
        t.box("ramo_%d" % k, (x, 5, z - 0.5), (long_, 0.8, 1), ROSSO, turn=(0, a, 0, (x, 5, z)))
    for k in range(8):
        import math
        w = math.pi * (k + 0.5) / 4
        ogg.ball(t, "perla_%d" % k, 8 + 4.8 * math.cos(w), 5, 8 + 4.8 * math.sin(w), 0.62, ROSSO)
    return t


@thing("dritto")
def specchietto_corallo():
    """A hand mirror, its gilded frame set with coral."""
    import math
    t = Thing("specchietto_corallo", 3763, 64)
    t.box("manico", (7.2, 0.6, 7.4), (1.6, 6.4, 1.2), ORO)
    t.box("pomo", (6.8, 0, 7.2), (2.4, 1.2, 1.6), ORO)
    ogg.ball(t, "perla_manico", 8, 4, 7.2, 0.7, ROSSO)
    for name, r, z0, deep, paint in (("cornice", 4.6, 7.3, 1.4, ORO), ("vetro", 3.4, 7.16, 1.68, lambda side, i, j, w, h: shade(hexc("#EAF6FA") if (i + j) % 7 < 2 else hexc("#BFD8E2"), 1.0))):
        for part, (a, b) in {"lungo": (r, r * 0.42), "alto": (r * 0.42, r), "pieno": (r * 0.74, r * 0.74)}.items():
            t.box(name + "_" + part, (8 - a, 11 - b, z0 - (0.01 if part == "alto" else 0.02 if part == "pieno" else 0)), (2 * a, 2 * b, deep), paint)
    for k in range(10):
        w = math.tau * k / 10 + 0.3
        ogg.ball(t, "perla_%d" % k, 8 + 4.1 * math.cos(w), 11 + 4.1 * math.sin(w), 7.3, 0.6, ROSSO)
    return t


def make(names):
    folder = out_dir(FEATURE)
    os.makedirs(os.path.join(os.path.dirname(os.path.dirname(folder)), "models", "item"), exist_ok=True)
    for name in names:
        ICONE[name]().img.save(os.path.join(folder, name + ".png"))
        with open(os.path.join(os.path.dirname(os.path.dirname(folder)), "models", "item", name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "trapani_mafia:item/" + name}}, f), f.write("\n")
    mcp = Mcp()
    try:
        for name in names:
            build, held = MADE[name]
            t = build()
            t.name = name + "_in_mano"
            t.carry(mcp, "oggetti")
            t.img.save(into_the_mod(name, held))
        print(len(names), "things through the MCP")
    finally:
        mcp.close()


if __name__ == "__main__":
    make(sys.argv[1:] or list(ICONE))
