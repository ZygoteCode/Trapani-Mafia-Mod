#!/usr/bin/env python3
"""
The things one carries, as they are in the hand (NC-101, docs/studi/NAPULICRAFT_ANALISI.md): what one eats, the presents, the telephone, the keys, the
parcel and the slip of paper. In the inventory each keeps its flat icon (tools/gen_item_textures.py); in the hand, on the ground, in a frame and in the
windows of the shops it is the thing itself, in the colours of the icon, put together here box by box and made into a project, checked and exported by
the Blockbench MCP (tools/oggetto_bb.py).

    python -P -E tools/gen_oggetti.py [name...]        projects (art/blockbench/oggetti), exports, and into the mod: models/item/<name>_in_mano, its
                                                       texture, and items/<name>, which chooses between the icon and the thing

Where a thing lives among the features is where its icon is. Things stand upright in the model, their grip at about (8, 4, 8); dishes lie flat. No brand.
"""
import glob
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ROOT, Mcp  # noqa: E402
import facce  # noqa: E402
from entita_bb import drawn, hexc, mix, plain, shade  # noqa: E402
from oggetto_bb import Thing  # noqa: E402

MADE = {}
SIDES = {"up": 1.06, "down": 0.78, "right": 0.93, "left": 0.93, "back": 0.96}


def thing(*held):
    """How it is held: one of the names of HANDS."""
    def keep(function):
        MADE[function.__name__] = (function, held[0] if held else "dritto")
        return function
    return keep


# ---------------------------------------------------------------- painters and shapes

def dice(side, i, j, salt=0):
    return (i * 73 + j * 151 + sum(map(ord, side)) * 31 + salt * 97 + (i * j) % 7 * 13) % 101


def mottled(base, *specks, often=18):
    """A colour with dots of others, {@code often} in a hundred."""
    ground, dots = hexc(base), [hexc(s) for s in specks]
    return lambda side, i, j, w, h: shade(dots[dice(side, i, j, 3) % len(dots)] if dots and dice(side, i, j) < often else ground, SIDES.get(side, 1.0))


def woven(light, dark):
    a, b = hexc(light), hexc(dark)
    return lambda side, i, j, w, h: shade(a if (i + j) % 2 else b, SIDES.get(side, 1.0))


def banded(*rows):
    """The sides painted row by row from the top; above and below the first and the last colour."""
    colours = [hexc(r) for r in rows]
    return lambda side, i, j, w, h: shade(colours[0] if side == "up" else colours[-1] if side == "down" else colours[min(j, len(colours) - 1)], SIDES.get(side, 1.0))


def round_(t, name, cx, y, cz, r, h, paint):
    """Something round seen from above: three boxes, their tops a hair apart."""
    a, b, c = r, r * 0.42, r * 0.74
    t.box(name + "_lungo", (cx - a, y, cz - b), (2 * a, h, 2 * b), paint)
    t.box(name + "_largo", (cx - b, y - 0.01, cz - a), (2 * b, h + 0.02, 2 * a), paint)
    t.box(name + "_pieno", (cx - c, y - 0.02, cz - c), (2 * c, h + 0.04, 2 * c), paint)


def ball(t, name, cx, cy, cz, r, paint, flat=1.0):
    """Something round on every side: {@code flat} how high it is to how wide."""
    s, k, c = r * 0.44, r * 0.84, r * 0.68
    for part, (a, b, d) in {"x": (r, s, s), "y": (s, r, s), "z": (s, s, r), "xy": (k, k * 0.995, s * 1.06), "xz": (k * 0.99, s * 1.04, k), "yz": (s * 1.02, k, k * 0.985), "cuore": (c, c, c)}.items():
        t.box(name + "_" + part, (cx - a, cy - b * flat, cz - d), (2 * a, 2 * b * flat, 2 * d), paint)


CRUST, CERAMIC, BLUE, STEEL = "#C98A45", "#F4F1E8", "#3E6FA6", "#C3C9CE"


def plate(t, y=3.0, r=6.4):
    rim = lambda side, i, j, w, h: shade(hexc(BLUE) if side not in ("up", "down") and i % 3 == 1 else hexc(CERAMIC), SIDES.get(side, 1.0))  # noqa: E731
    round_(t, "piede", 8, y, 8, r * 0.6, 0.6, plain("#DAD5C8"))
    round_(t, "piatto", 8, y + 0.6, 8, r, 0.9, rim)


def bowl(t, y, r, h, colour, pattern=None):
    body = hexc(colour)
    paint = lambda side, i, j, w, rows: shade(hexc(pattern) if pattern and side not in ("up", "down") and (j == 1 and i % 2 or j == 2 and i % 4 == 0) else body, SIDES.get(side, 1.0) * (0.9 if j == rows - 1 and side not in ("up", "down") else 1))  # noqa: E731
    round_(t, "fondo", 8, y, 8, r * 0.72, 1.0, paint)
    round_(t, "ciotola", 8, y + 1, 8, r, h - 1, paint)


# ---------------------------------------------------------------- what one eats

@thing("dritto")
def cannolo():
    """A bubbly shell of fried pastry, ricotta at both ends with a candied peel and a pistachio, sugar over it."""
    t, about = Thing("cannolo", 3101, 64), (8, 8, 8)
    turn = (0, 0, 38, about)
    shell = lambda side, i, j, w, h: shade(hexc("#E8C9A0") if side == "up" and dice(side, i, j) < 40 else hexc("#8E5526") if dice(side, i, j, 5) < 18 else hexc("#B4733A"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("cialda", (2.6, 6, 6.6), (10.8, 4, 2.8), shell, turn=turn)
    t.box("cialda_larga", (2.6, 6.6, 6), (10.8, 2.8, 4), shell, turn=turn)
    t.box("lembo", (3.4, 9.6, 6.9), (9.2, 0.7, 1.8), mottled("#8E5526", "#B4733A"), turn=turn)
    for k, (x, candy) in enumerate(((1.5, "#E58A2C"), (13.1, "#7FB56A"))):
        t.box("ricotta_%d" % k, (x, 6.5, 6.5), (1.5, 3, 3), mottled("#F6F2E4", "#E6DEC8", "#3A2418", often=20), turn=turn)
        t.box("candito_%d" % k, (x - 0.3 if k == 0 else x + 1.1, 7.4, 7.4), (0.7, 1.2, 1.2), plain(candy), turn=turn)
    return t


@thing("dritto")
def cassatella():
    """A half moon of fried pastry full of ricotta, its edge pressed with a fork, under the sugar."""
    t = Thing("cassatella", 3102, 64)
    for k, high in enumerate((2.4, 4.4, 5.6, 6.3, 6.6, 6.3, 5.6, 4.4, 2.4)):
        thick = 2.2 if k in (0, 8) else 3.2 if k in (1, 7) else 4.0
        dough = lambda side, i, j, w, h, k=k: shade(hexc("#F4EAD2") if dice(side, i + 3 * k, j, k) < (30 if side == "up" else 7) else hexc("#C98638") if dice(side, i + 2 * k, j, k + 5) < 20 else hexc("#E0A552"), SIDES.get(side, 1.0))  # noqa: E731
        t.box("spicchio_%d" % k, (2.15 + 1.3 * k, 4.2, 8 - thick / 2), (1.3, high, thick), dough)
    t.box("bordo", (1.6, 3.6, 7.3), (12.8, 0.9, 1.4), lambda side, i, j, w, h: shade(hexc("#B9742E") if i % 2 else hexc("#D9994A"), SIDES.get(side, 1.0)))
    return t


@thing("dritto")
def arancina():
    """Round, as they say it here and in the feminine: breadcrumbs fried to the colour of an orange; a bite has been taken, and the rice shows."""
    t = Thing("arancina", 3103, 64)
    ball(t, "crosta", 8, 8, 8, 5, mottled("#D98528", "#F0AC4C", "#B4641A", often=34))
    t.box("morso", (6.4, 7.6, 2.9), (3.2, 2.6, 0.9), mottled("#F3D071", "#E8B23E", "#B4452C", "#6E9A4A", often=40))
    return t


def granita(name, seed, ice, shine):
    t = Thing(name, seed, 64)
    glass = lambda side, i, j, w, h: shade(hexc("#CFE3EC") if side not in ("up", "down") and (i in (0, w - 1) or j == h - 1) else hexc(shine) if side == "front" and i == 1 else hexc(ice), SIDES.get(side, 1.0))  # noqa: E731
    round_(t, "piede", 8, 2, 8, 2.8, 0.7, plain("#BCD3DF"))
    t.box("bicchiere", (5, 2.7, 5), (6, 7.4, 6), glass)
    round_(t, "neve", 8, 10.1, 8, 3.1, 0.9, mottled(ice, shine, often=40))
    round_(t, "cima", 8, 11, 8, 1.9, 0.9, mottled(ice, shine, often=40))
    t.box("ciliegia", (7.2, 11.8, 7.2), (1.6, 1.4, 1.6), plain("#C9302C"))
    t.box("cucchiaino", (10, 8.4, 8.6), (0.7, 6.4, 0.4), plain(STEEL), turn=(0, 0, -16, (10, 9, 8.6)))
    return t


@thing("dritto")
def cuoppu_panelle():
    """The cuoppo of panelle (phase 16): a cone of brown paper, open, full of square chickpea fritters, golden, with the lemon on top."""
    t = Thing("cuoppu_panelle", 3131, 64)
    paper = lambda side, i, j, w, h: shade(hexc("#B88A58") if (i * 3 + j) % 7 else hexc("#9C7044"), SIDES.get(side, 1.0))  # noqa: E731
    for k, (y, w) in enumerate(((1, 1.6), (3, 3), (5, 4.4), (7, 5.8), (9, 7.2))):
        t.box("cono_%d" % k, (8 - w / 2, y, 8 - w / 2), (w, 2.1, w), paper)
    fried = mottled("#E2B04A", "#F2CF7A", "#B8822E", often=44)
    for k, (x, y, z, a) in enumerate(((5.2, 11, 5.6, 12), (8.2, 11.2, 5.2, -18), (6.4, 11.4, 8.4, 30), (9, 11.1, 8.6, -8), (7.2, 12.6, 6.8, 22))):
        t.box("panella_%d" % k, (x, y, z), (2.6, 2.8, 0.7), fried, turn=(0, a, 10, (x + 1.3, y + 1.4, z + 0.35)))
    t.box("limone", (9.4, 12.4, 6.2), (1.6, 1.2, 1.6), plain("#F2DC4A"))
    return t


@thing("appeso")
def tanica_benzina():
    """The can of petrol from the pump (phase 19 [UL-21]), carried by its handle: red steel with the stamped ribs, the yellow spout cap."""
    t = Thing("tanica_benzina", 3142, 64)
    steel = lambda side, i, j, w, h: shade(hexc("#962220") if side in ("right", "left") and i % 3 == 1 else hexc("#BE2C26"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("corpo", (5, 0, 6), (6, 9, 4), steel)
    grip = plain("#A8261F")
    t.box("maniglia", (6.5, 10.2, 7.5), (3, 0.9, 1), grip)
    t.box("maniglia_dietro", (6, 9, 7.5), (0.8, 2.1, 1), grip)
    t.box("maniglia_davanti", (9.2, 9, 7.5), (0.8, 2.1, 1), grip)
    t.box("tappo", (10.4, 9, 6.6), (1.4, 1.3, 1.4), plain("#E8C43C"))
    return t


@thing("piatto")
def foglio_rosa():
    """The learner permit (phase 19 [UL-22]) lying open in the hand: the pink sheet folded once, a little raised at the fold, the photograph, the lines and the stamp."""
    t = Thing("foglio_rosa", 3143, 64)

    def page(left):
        def paint(side, i, j, w, h):
            if side != "up":
                return shade(hexc("#E8B4C2"), 0.86)
            if left and 1 <= i <= 3 and 1 <= j <= 4:
                return hexc("#7A8190") if not (i == 2 and j in (2, 3)) else hexc("#E2BE9E")
            if (j % 2 == 1 and j > 5 and 1 <= i < w - 1) or (not left and j in (2, 4, 6) and 1 <= i < w - 1):
                return hexc("#B07684")
            if not left and 8 <= j <= 9 and 2 <= i <= 4:
                return hexc("#3C60AA")
            return shade(hexc("#F0BAC6"), 1.0 if (i + j) % 2 else 0.97)
        return paint
    t.box("pagina_sinistra", (3, 0, 3), (5, 0.3, 10), page(True), turn=(0, 0, 4, (8, 0, 8)))
    t.box("pagina_destra", (8, 0, 3), (5, 0.3, 10), page(False), turn=(0, 0, -4, (8, 0, 8)))
    t.box("marca", (10.6, 0.05, 10.2), (1.6, 0.18, 1.9), plain("#4C7FB4"), turn=(0, 0, -4, (8, 0, 8)))  # the duty stamp
    return t


@thing("piatto")
def patente_guida():
    """The driving licence card (phase 19 [UL-22]): pink plastic, the blue corner with the yellow letter, the photograph and the lines of the holder."""
    t = Thing("patente_guida", 3144, 64)

    def card(side, i, j, w, h):
        if side != "up":
            return shade(hexc("#D896B2"), 0.8)
        if 0 <= i <= 2 and 0 <= j <= 2:
            return hexc("#F0D246") if (i, j) == (1, 1) else hexc("#284898")
        if 0 <= i <= 2 and 3 <= j <= 6:
            return hexc("#E2BE9E") if (i, j) in ((1, 4), (1, 5)) else hexc("#7A8190")
        if j in (1, 3, 5) and 4 <= i <= w - 2:
            return hexc("#965E78")
        return shade(hexc("#ECB0C4"), 1.0 if (i * 3 + j) % 5 else 1.05)
    t.box("tessera", (4, 0, 5), (8.5, 0.4, 5.4), card)
    t.box("ologramma", (10.7, 0.38, 8.4), (1.3, 0.08, 1.3), plain("#BFD8D2"))
    t.box("banda", (4.4, -0.06, 5.5), (7.7, 0.06, 1.2), plain("#3A3A42"))  # the dark band on the back
    return t


@thing("piatto")
def constatazione_amichevole():
    """The friendly accident report (phase 19 [UL-24]) lying in the hand: the white sheet with the blue column of A, the yellow one of B, the boxes in the
    middle, the drawing of the two cars at the bottom; a corner turned up."""
    t = Thing("constatazione_amichevole", 3145, 64)

    def sheet(side, i, j, w, h):
        if side != "up":
            return shade(hexc("#E8E8E2"), 0.84)
        if i <= 1 and j < h - 3:
            return hexc("#5C82C8")
        if i >= w - 2 and j < h - 3:
            return hexc("#ECC846")
        if j >= h - 3 and 2 <= i <= 3:
            return hexc("#5C82C8")
        if j >= h - 3 and w - 4 <= i <= w - 3:
            return hexc("#ECC846")
        if j < h - 4 and j % 2 == 0 and 3 <= i <= w - 4:
            return hexc("#C83C3C") if (i, j) == (3, 4) else hexc("#9A9A9A") if i in (3, w - 4) else hexc("#C4C4C0")
        return shade(hexc("#F2F2EC"), 1.0 if (i + j) % 3 else 0.98)
    t.box("foglio", (3.5, 0, 2.5), (9, 0.3, 11), sheet)
    t.box("angolo", (11.3, 0.3, 12.3), (1.2, 0.3, 1.2), plain("#E4E4DE"), turn=(0, 0, -25, (11.3, 0.3, 12.9)))
    t.box("copia", (3.9, -0.16, 2.9), (9, 0.16, 11), plain("#DDE6F2"))  # the second sheet, the copy for the other driver
    return t


@thing("appeso")
def tanica_acqua():
    """The jerrycan full of water from the tanker (phase 19 [UL-7]), carried by its handle: white plastic, the water seen through it, the blue cap."""
    t = Thing("tanica_acqua", 3141, 64)
    plastic = lambda side, i, j, w, h: shade(hexc("#E9E6DA") if j < 3 or side in ("up", "down") else hexc("#B7D4EC"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("corpo", (5, 0, 6), (6, 9, 4), plastic)
    grip = plain("#DCD7C6")
    t.box("maniglia", (6.5, 10.2, 7.5), (3, 0.9, 1), grip)
    t.box("maniglia_dietro", (6, 9, 7.5), (0.8, 2.1, 1), grip)
    t.box("maniglia_davanti", (9.2, 9, 7.5), (0.8, 2.1, 1), grip)
    t.box("tappo", (10.4, 9, 6.6), (1.4, 1.3, 1.4), plain("#2F6DB5"))
    return t


@thing("dritto")
def pacco_consegna():
    """The parcel of a courier round (phase 19 [UL-40]): a cardboard box, the tape across it and down its sides, the white label with its lines."""
    t = Thing("pacco_consegna", 3158, 64)

    def board(side, i, j, w, h):
        c = hexc("#C49C68") if side == "up" else hexc("#AA8052")
        if abs(i - w // 2) <= 1 and side in ("up", "front", "back"):
            c = hexc("#D8BE8C")  # the tape
        return shade(c, SIDES.get(side, 1.0) * (0.96 if (i + 2 * j) % 7 == 0 else 1.0))

    def label(side, i, j, w, h):
        return hexc("#50545C") if side == "right" and j in (1, 3) and i % 5 else hexc("#F2F1EC")
    t.box("scatola", (3, 1, 4), (10, 8, 8), board)
    t.box("etichetta", (2.9, 3.6, 6), (0.2, 3.4, 4.4), label)
    t.box("etichetta_dx", (12.9, 3.6, 5.6), (0.2, 3.4, 4.4), label)
    return t


@thing("piatto")
def cartolina_liberty():
    """The postcard of the Liberty walk (phase 19 [UL-36]): the pale palace with its arches under the blue sky, the white border; the lines of the address behind."""
    t = Thing("cartolina_liberty", 3159, 64)

    def face(side, i, j, w, h):
        if side == "up":
            if i in (0, w - 1) or j in (0, h - 1):
                return hexc("#F6F4EC")
            if j < h * 0.4:
                return hexc("#78B0E0")
            if j == int(h * 0.4) or j == int(h * 0.66):
                return hexc("#C4B28C")
            return hexc("#7A5E44") if i % 3 == 1 and j > h * 0.5 else hexc("#E8D6AC")
        if side == "down":
            return hexc("#9A9688") if j % 2 and i > w * 0.55 and 0 < j < h - 1 else hexc("#F4F1E6")
        return hexc("#E4E0D2")
    t.box("cartoncino", (2.5, 0, 4.5), (11, 0.25, 7), face)
    # the stamp in its corner on the back, and a corner bent by the pocket it was in
    t.box("francobollo", (11.2, -0.08, 5), (1.7, 0.1, 2.1), lambda side, i, j, w, h: hexc("#F4F1E6") if i in (0, w - 1) or j in (0, h - 1) else hexc("#B5442E"))
    t.box("angolo", (2.5, 0.2, 10.2), (1.3, 0.35, 1.3), lambda side, i, j, w, h: hexc("#EDE8DA"))
    return t


def cartolina(name, seed, face):
    """A postcard: the drawing above, the lines of the address below, the stamp, a corner bent by the pocket it was in."""
    t = Thing(name, seed, 64)

    def paint(side, i, j, w, h):
        if side == "up":
            return hexc("#F6F4EC") if i in (0, w - 1) or j in (0, h - 1) else hexc(face(i / (w - 1), j / (h - 1)))
        if side == "down":
            return hexc("#9A9688") if j % 2 and i > w * 0.55 and 0 < j < h - 1 else hexc("#F4F1E6")
        return hexc("#E4E0D2")
    t.box("cartoncino", (2.5, 0, 4.5), (11, 0.25, 7), paint)
    t.box("francobollo", (11.2, -0.08, 5), (1.7, 0.1, 2.1), lambda side, i, j, w, h: hexc("#F4F1E6") if i in (0, w - 1) or j in (0, h - 1) else hexc("#3E6FA8"))
    t.box("angolo", (2.5, 0.2, 10.2), (1.3, 0.35, 1.3), lambda side, i, j, w, h: hexc("#EDE8DA"))
    return t


@thing("piatto")
def cartolina_repubblica():
    """The card of the second of June (phase 28 [FA-12]): the flag that waves, the laurel under it."""
    return cartolina("cartolina_repubblica", 3164, lambda x, y: ("#4A7A3E" if int(x * 12) % 2 == int(y * 14) % 2 else "#5E8A48") if y > 0.74 else ("#2C8A4B" if x < 0.42 else "#F2F0E8" if x < 0.62 else "#C4342D") if 0.22 < x < 0.86 and 0.2 + 0.06 * (0.42 < x < 0.62) < y < 0.62 + 0.06 * (0.42 < x < 0.62) else "#A8CCE6")


@thing("piatto")
def cartolina_giuramento():
    """The card of the day of the oath (phase 28 [FA-15]): a row of people in the square, the pole with its flag."""
    return cartolina("cartolina_giuramento", 3165, lambda x, y: "#E6E6E2" if 0.86 < x < 0.93 and y > 0.1 else ("#2C8A4B" if x > 0.76 else "#F2F0E8" if x > 0.68 else "#C4342D") if 0.6 < x <= 0.86 and 0.1 < y < 0.34 else ("#CEA07C" if y < 0.56 else "#5C6842" if y < 0.76 else "#343A2C") if int(x * 11) % 2 == 1 and 0.44 < y < 0.88 and x < 0.86 else "#C4B89C" if y > 0.7 else "#B0CEE2")


@thing("piatto")
def aeroplanino_carta():
    """A sheet of an exercise book folded into an aeroplane (phase 28 [FA-38]): the lines of the page on its wings; its nose looks north, the way it flies."""
    t = Thing("aeroplanino_carta", 3167, 64)

    def page(side, i, j, w, h):
        return hexc("#A9C4DC") if side in ("up", "down") and j % 3 == 2 else shade(hexc("#FBF9F1"), SIDES.get(side, 1.0))
    for s in (0, 1):  # three strips each, wider and wider towards the tail
        for n, (wide, z, long_) in enumerate(((1.4, 1.5, 4), (3.2, 5.5, 4), (5, 9.5, 5))):
            x = 8.2 if s else 7.8 - wide
            t.box("ala_%d%d" % (s, n), (x, 7, z), (wide, 0.2, long_), page, turn=(0, 0, 9 if s else -9, (8, 7, 8)))
    t.box("chiglia_a", (7.8, 5.6, 4.5), (0.4, 1.4, 10), page)
    t.box("chiglia_b", (7.8, 4.6, 9), (0.4, 1, 5.5), page)
    t.box("naso", (7.7, 6.4, 0.6), (0.6, 0.7, 4), page)
    return t


@thing("piatto")
def nastro_zefira():
    """The ribbon of a sailor's cap with the name of the ship in gold (phase 28 [FA-39]), tied, with its two ends."""
    t = Thing("nastro_zefira", 3168, 64)

    def cloth(side, i, j, w, h):
        if side == "up" and w > 8 and 1 <= i < w - 1 and h > 2 and 0 < j < h - 1 and (i * 3 + j) % 4 < 2:
            return hexc("#E2BA58")
        return shade(hexc("#22345C"), SIDES.get(side, 1.0) * (1.25 if j == 0 else 1.0))
    t.box("fascia", (2, 7, 4), (12, 0.4, 3), cloth)
    t.box("nodo", (6.6, 6.9, 6.6), (2.8, 0.8, 1.8), cloth)
    t.box("capo_a", (4.2, 7, 8), (2.4, 0.4, 6), cloth, turn=(0, 14, 0, (5.4, 7, 8)))
    t.box("capo_b", (9.4, 7, 8), (2.4, 0.4, 5.4), cloth, turn=(0, -16, 0, (10.6, 7, 8)))
    return t


@thing("piatto")
def tessera_operatore():
    """The card of who serves in the civil service (phase 28 [FA-27]), in its clear pocket with the ribbon it hangs from."""
    t = Thing("tessera_operatore", 3166, 64)

    def face(side, i, j, w, h):
        if side != "up":
            return hexc("#D8DCDC")
        x, y = i / (w - 1), j / (h - 1)
        if y < 0.2:
            return hexc("#2F6FA8")
        if y > 0.88:
            return hexc("#2C8A4B" if x < 0.34 else "#F2F0E8" if x < 0.67 else "#C4342D")
        if 0.06 < x < 0.34 and 0.3 < y < 0.8:
            return hexc("#2F6FA8") if y > 0.66 else hexc("#CEA07C") if 0.13 < x < 0.27 and y > 0.42 else hexc("#4A3426") if 0.12 < x < 0.28 and y > 0.33 else hexc("#BED2DE")
        return hexc("#828A92") if 0.42 < x < (0.92 if y < 0.5 else 0.74) and int(y * 12) % 2 == 0 and y > 0.3 else hexc("#F0F2F0")
    t.box("tessera", (3, 0, 5), (10, 0.3, 6.4), face)
    t.box("fermaglio", (7.2, 0.1, 11.2), (1.6, 0.4, 1.2), lambda *_: hexc("#9AA1A4"))
    t.box("laccio_a", (7.4, 0.1, 12.2), (0.6, 0.2, 3.4), lambda side, i, j, w, h: hexc("#2F6FA8")), t.box("laccio_b", (8.2, 0.1, 12.2), (0.6, 0.2, 3), lambda side, i, j, w, h: hexc("#285E90"))
    return t


def attestato(name, seed, ribbon):
    """A sheet with its golden frame, some lines, the rosette with its two tails (phase 28 [FA-29, FA-30])."""
    t = Thing(name, seed, 64)

    def face(side, i, j, w, h):
        if side != "up":
            return hexc("#EDE6D0")
        x, y = i / (w - 1), j / (h - 1)
        if i in (1, w - 2) or j in (1, h - 2):
            return hexc("#C9A24A")
        if 0.24 < x < 0.76 and 0.14 < y < 0.24:
            return hexc("#5C5442")
        return hexc("#A89F88") if 0.14 < x < 0.86 and 0.32 < y < 0.62 and int(y * 22) % 2 == 0 else hexc("#F8F4E6")
    t.box("foglio", (2.4, 0, 3.6), (11.2, 0.25, 8.4), face)
    t.box("coccarda", (10, 0.2, 9), (2, 0.35, 2), lambda side, i, j, w, h: hexc("#F0D678") if side == "up" and 0 < i < w - 1 and 0 < j < h - 1 else hexc(ribbon))
    t.box("nastro_a", (10, 0.15, 10.8), (0.8, 0.2, 1.8), lambda *_: hexc(ribbon)), t.box("nastro_b", (11.2, 0.15, 10.8), (0.8, 0.2, 1.5), lambda *_: hexc(ribbon))
    return t


@thing("piatto")
def attestato_servizio_civile():
    return attestato("attestato_servizio_civile", 3167, "#2F6FA8")


@thing("piatto")
def attestato_protezione_civile():
    return attestato("attestato_protezione_civile", 3168, "#E07B2C")


@thing("appeso")
def secchio_bitume():
    """The bucket of hot asphalt of the road crew (phase 19 [UL-43]), carried by its handle: battered steel, the black mass over the rim."""
    t = Thing("secchio_bitume", 3160, 64)
    steel, tar = mottled("#8E9498", "#7A8084", "#A4AAAE", often=16), mottled("#1C1C1E", "#34343A", "#0E0E10", often=34)
    t.box("fondo", (5.3, 0, 5.3), (5.4, 1, 5.4), steel)
    t.box("corpo", (4.8, 1, 4.8), (6.4, 6, 6.4), steel)
    t.box("orlo", (4.5, 6.6, 4.5), (7, 0.7, 7), plain("#A9AFB3"))
    t.box("bitume", (5.1, 7.2, 5.1), (5.8, 0.7, 5.8), tar)
    t.box("bitume_colmo", (6.2, 7.8, 6.4), (3.4, 0.6, 3), tar)
    for side, x in (("sx", 4.5), ("dx", 10.9)):
        t.box("manico_" + side, (x, 7.2, 7.6), (0.6, 3.6, 0.8), plain("#54585C"))
    t.box("manico", (4.5, 10.6, 7.6), (7, 0.7, 0.8), plain("#2A2A2C"))
    return t


@thing("dritto")
def rullo_asfalto():
    """The hand roller of the road crew (phase 19 [UL-43]): the steel drum black with tar, its fork, the long handle with the orange grip."""
    t = Thing("rullo_asfalto", 3161, 64)
    drum, fork = mottled("#7E8488", "#2A2A2C", "#9AA0A4", often=30), plain("#50545A")
    t.box("tamburo_a", (3, 0.7, 5.4), (10, 3.6, 5.2), drum)
    t.box("tamburo_b", (3.02, 0, 6.2), (9.96, 5, 3.6), drum)
    for side, x in (("sx", 2.3), ("dx", 13)):
        t.box("forca_" + side, (x, 2, 7.4), (0.7, 4.6, 1.2), fork)
    t.box("traversa", (2.3, 6.3, 7.4), (11.4, 0.8, 1.2), fork)
    t.box("asta", (7.5, 7, 7.5), (1, 9, 1), fork)
    t.box("impugnatura", (7.2, 13.4, 7.2), (1.6, 3.4, 1.6), plain("#E86A1A"))
    return t


@thing("dritto")
def fischietto():
    """The pea whistle of the officers (phase 19 [UL-44]): the round chamber with its slot, the mouthpiece, the ball seen in the slot, the ring of the cord."""
    t = Thing("fischietto", 3163, 64)
    chrome = mottled("#C4CAD0", "#DDE2E6", "#A8AEB6", often=22)
    t.box("camera_a", (5, 5, 6.2), (5, 6, 3.6), chrome)
    t.box("camera_b", (4.3, 5.8, 6.22), (6.4, 4.4, 3.56), chrome)
    t.box("bocca", (9.4, 9.2, 6.4), (4.4, 1.8, 3.2), chrome)
    t.box("fessura", (8.6, 10.92, 6.9), (1.6, 0.14, 2.2), plain("#2A2D32"))
    t.box("pallina", (6.6, 6.8, 6.1), (1.6, 1.6, 0.14), plain("#B03C2C"))
    t.box("anello", (4, 10.6, 7.6), (1.2, 1.2, 0.8), plain("#8A9098"))
    t.box("laccio", (3.4, 11.4, 7.7), (0.6, 4.2, 0.6), plain("#2E5CA0"))
    return t


@thing("dritto")
def paletta_moviere():
    """The paddle of the flagman (phase 19 [UL-19]): a disc green on one side and red on the other, both with a white rim, on a wooden handle."""
    t = Thing("paletta_moviere", 3165, 64)
    t.box("manico", (7.3, 0, 7.4), (1.4, 7, 1.2), plain("#B2844E"))
    for k, (x, y, w, h) in enumerate(((3.6, 8.4, 8.8, 5.2), (5.4, 6.6, 5.2, 8.8), (4.4, 7.4, 7.2, 7.2))):
        def face(side, i, j, iw, ih, x=x, y=y, w=w, h=h):
            u, v = x + (i + 0.5) * w / iw - 8, y + h - (j + 0.5) * h / ih - 11
            rim = math.hypot(u, v) > 3.6
            if side == "front":
                return hexc("#ECECE6") if rim else hexc("#22964E")
            if side == "back":
                return hexc("#ECECE6") if rim else hexc("#BE2C24")
            return hexc("#D8D8D2")
        t.box("disco_%d" % k, (x, y, 7.6 - 0.01 * k), (w, h, 0.8 + 0.02 * k), face)
    return t


@thing("piatto")
def blocchetto_verbali():
    """The ticket book of the officers (phase 19 [UL-44]): the pad with the blue band, the printed lines, the pink carbon sheet, the pen on it."""
    t = Thing("blocchetto_verbali", 3164, 64)

    def sheet(side, i, j, w, h):
        if side == "up":
            if j < 2:
                return hexc("#2E5CA0")
            return hexc("#8C929C") if j in (4, 6, 8) and 1 <= i <= w - 3 else hexc("#F6F6F0")
        return hexc("#ECB0B6") if side in ("right", "back") else hexc("#E4E4DC")
    t.box("blocco", (4.5, 0, 4), (6, 1.4, 8.6), sheet)
    t.box("penna", (8.6, 1.4, 5.4), (0.6, 0.6, 5.4), plain("#22283C"), turn=(0, 24, 0, (8.9, 1.7, 8)))
    t.box("punta", (8.7, 1.45, 4.9), (0.4, 0.4, 0.6), plain("#C4CAD0"), turn=(0, 24, 0, (8.9, 1.7, 8)))
    return t


@thing("dritto")
def lampadina():
    """The bulb of a street lamp (phase 19 [UL-43]): the frosted globe, the brass screw."""
    t = Thing("lampadina", 3162, 64)
    ball(t, "globo", 8, 9, 8, 3.6, mottled("#F4ECCE", "#FFFFF6", often=20))
    round_(t, "ghiera", 8, 2.6, 8, 1.7, 3.2, banded("#D8AE58", "#9A7830", "#D8AE58"))
    t.box("contatto", (7.4, 2, 7.4), (1.2, 0.7, 1.2), plain("#3A3A3E"))
    return t


@thing("piatto")
def guanti_lavoro():
    """The work gloves of the collection crew (phase 19 [UL-3]), the pair lying one on the other: grey knit, the palm dipped in black rubber, the orange cuff."""
    t = Thing("guanti_lavoro", 3140, 64)
    knit, rubber, band = plain("#B8BCC4"), plain("#2E3238"), plain("#E86A1A")
    for g, (x, z, turn) in enumerate(((4.2, 4.6, -8), (7.4, 5.4, 12))):
        y = g * 1.1
        centre = (x + 2.2, y, z + 3)
        t.box("palmo_%d" % g, (x, y, z + 2), (4.4, 1.1, 3.6), rubber, turn=(0, turn, 0, centre))
        t.box("dorso_%d" % g, (x, y + 1.1, z + 2), (4.4, 0.3, 3.6), knit, turn=(0, turn, 0, centre))
        for k in range(4):
            t.box("dito_%d_%d" % (g, k), (x + 0.15 + k * 1.05, y + 0.1, z - 1.2 + (0.4 if k in (0, 3) else 0)), (0.9, 0.9, 3.4 - (0.4 if k in (0, 3) else 0)), knit,
                  turn=(0, turn, 0, centre))
        t.box("pollice_%d" % g, (x + 4.2, y + 0.1, z + 2.6), (1.6, 0.9, 0.9), knit, turn=(0, turn + 30, 0, centre))
        t.box("polsino_%d" % g, (x - 0.1, y - 0.05, z + 5.6), (4.6, 1.3, 1.6), band, turn=(0, turn, 0, centre))
    return t


@thing("dritto")
def caldo_freddo():
    """The caldo freddo (phase 16): in a glass cup, the sponge cake soaked pink at the bottom, the white ice cream, the hot chocolate poured over the top."""
    t = Thing("caldo_freddo", 3132, 64)
    glass = lambda side, i, j, w, h: shade(hexc("#D6E6EE") if side not in ("up", "down") and (i in (0, w - 1) or j == h - 1) else hexc("#EEF4F6"), SIDES.get(side, 1.0))  # noqa: E731
    round_(t, "piede", 8, 2, 8, 2.8, 0.7, plain("#C8DAE3"))
    t.box("stelo", (7.4, 2.7, 7.4), (1.2, 1.6, 1.2), plain("#C8DAE3"))
    layers = lambda side, i, j, w, h: shade(hexc("#E7A3A0") if j >= h - 2 else hexc("#F6F0E2") if j >= 2 else hexc("#5A3424"), SIDES.get(side, 1.0)) if side not in ("up", "down") else shade(hexc("#4A2A1C"), 1.04)  # noqa: E731
    t.box("strati", (5, 4.3, 5), (6, 6, 6), layers)
    round_(t, "cioccolata", 8, 10.3, 8, 2.8, 0.8, mottled("#4A2A1C", "#6E4430", often=30))
    t.box("cialda", (9.2, 10.6, 6.4), (0.7, 3.2, 2.2), plain("#D9A85A"), turn=(0, 0, 14, (9.5, 11, 7.5)))
    t.box("cucchiaino", (5.4, 9.4, 8.6), (0.7, 6, 0.4), plain(STEEL), turn=(0, 0, 18, (5.7, 10, 8.6)))
    return t


@thing("dritto")
def granita_limone():
    return granita("granita_limone", 3104, "#F3EC8E", "#FBF7C8")


@thing("dritto")
def granita_gelsi():
    return granita("granita_gelsi", 3106, "#681E42", "#9A3A66")


@thing("dritto")
def granita_mandorla():
    return granita("granita_mandorla", 3105, "#EFE8DA", "#FBF8F0")


@thing("dritto")
def brioche():
    """The brioche col tuppo, warm: a round of soft dough and the little head on top, to dip in the granita."""
    t = Thing("brioche", 3141, 64)
    crust = mottled("#C8803A", "#E2A458", "#A8662A", often=26)
    round_(t, "base", 8, 3, 8, 5.2, 3.6, crust)
    round_(t, "spalla", 8, 6.4, 8, 4.2, 1.2, crust)
    ball(t, "tuppo", 8, 8.8, 8, 2.4, mottled("#B87030", "#D99448", often=30))
    return t


@thing("dritto")
def cornetto():
    """The cornetto of the winter mornings, curved, its layers showing, sugar over it."""
    t = Thing("cornetto", 3142, 64)
    paint = mottled("#D2944A", "#F6F0E2", "#B47434", often=22)
    for k, (x, z, r) in enumerate(((3, 9.4, 1.4), (5.2, 8.4, 2), (8, 8, 2.4), (10.8, 8.4, 2), (13, 9.4, 1.4))):
        ball(t, "spicchio_%d" % k, x, 5.4, z, r, paint, flat=0.8)
    return t


@thing("dritto")
def scursunera():
    """Granita of jasmine and cinnamon, the old speciality of Trapani that few still make: white snow, the brown of the spice, a jasmine flower on top."""
    t = granita("scursunera", 3143, "#F4F0E2", "#FFFFFF")
    t.box("cannella", (6.4, 11.6, 6.8), (3.2, 0.3, 2.4), mottled("#8E5A2C", "#B47A44", often=50))
    t.box("gelsomino", (8.6, 12, 6.6), (1.6, 0.6, 1.6), plain("#FFFFFF"))
    return t


@thing("dritto")
def pupo_zucchero():
    """The sugar doll the dead bring: a paladin of hard sugar, his clothes painted red and blue, gold on the helmet."""
    t = Thing("pupo_zucchero", 3144, 64)
    sugar = plain("#F6F2E8")
    t.box("base", (5.4, 1, 6.4), (5.2, 1, 3.2), sugar)
    t.box("gambe", (6.2, 2, 7), (3.6, 3, 2), plain("#3A6FC0"))
    t.box("corpo", (5.8, 5, 6.8), (4.4, 4, 2.4), plain("#D23A3A"))
    t.box("testa", (6.6, 9, 7.2), (2.8, 2.6, 1.6), sugar)
    t.box("elmo", (6.4, 11.4, 7), (3.2, 1.2, 2), plain("#E2B23C"))
    t.box("scudo", (4.6, 5.2, 7.2), (1.2, 3.4, 1.8), plain("#E2B23C"))
    t.box("spada", (10.4, 4.4, 7.6), (0.6, 6, 0.6), plain("#C8CCD4"))
    return t


@thing("dritto")
def frutta_martorana():
    """Fruit of almond paste, painted by hand so that it looks true: an orange, a pear, a fig, on a paper doily."""
    t = Thing("frutta_martorana", 3145, 64)
    round_(t, "centrino", 8, 2.6, 8, 5.4, 0.3, lambda side, i, j, w, h: hexc("#FFFFFF") if (i + j) % 2 else hexc("#EDE6E0"))
    ball(t, "arancia", 6, 5, 7, 2.4, mottled("#EE8A24", "#F8A440", "#C86A14", often=30))
    t.box("foglia_arancia", (5.6, 7.2, 6.6), (1.6, 0.4, 0.8), plain("#4E7A3A"))
    ball(t, "pera", 10.2, 5.2, 8.6, 2, mottled("#D8C446", "#B8A834", "#C8603A", often=20), flat=1.3)
    t.box("picciolo", (10, 7.6, 8.4), (0.4, 1.2, 0.4), plain("#6A4A2A"))
    ball(t, "fico", 7.4, 4.2, 10.6, 1.6, mottled("#6E3C60", "#8A5078", often=30))
    return t


@thing("dritto")
def buccellato():
    """The buccellato of Christmas: a ring of shortcrust full of dried figs, almonds and orange, cut on top, with coloured sugar."""
    t = Thing("buccellato", 3146, 64)
    crust = mottled("#D49448", "#E8B872", "#A8662A", often=24)
    for k in range(10):
        import math as _m
        a = k * _m.tau / 10
        x, z = 8 + _m.cos(a) * 4.6, 8 + _m.sin(a) * 4.6
        t.box("anello_%d" % k, (x - 1.6, 3, z - 1.6), (3.2, 2.4, 3.2), crust)
        if k % 3 == 0:
            t.box("confetto_%d" % k, (x - 0.4, 5.4, z - 0.4), (0.8, 0.3, 0.8), plain("#D23A48" if k % 2 else "#5EA84A"))
    return t


@thing("dritto")
def corallo_grezzo():
    """A branch of red coral, rough, its arms going up and apart."""
    t = Thing("corallo_grezzo", 3151, 64)
    coral = mottled("#C42E34", "#E85A54", "#9A2026", often=26)
    t.box("tronco", (7.2, 1, 7.2), (1.6, 6, 1.6), coral)
    for k, (x, y, a) in enumerate(((7.6, 6, -34), (8, 6.4, 30), (8.2, 9.4, -18), (7.6, 4, 52))):
        t.box("ramo_%d" % k, (x - 0.6, y, 7.4), (1.2, 4.6 - k * 0.6, 1.2), coral, turn=(0, 0, a, (x, y, 8)))
    return t


@thing("dritto")
def lamina_rame():
    """The round plate of gilded copper with its seven holes, waiting for the coral."""
    t = Thing("lamina_rame", 3152, 64)
    gold = mottled("#D6AA42", "#F0CC6A", "#A87C24", often=20)
    round_(t, "lamina", 8, 4, 8, 5.4, 0.6, gold)
    for k, (x, z) in enumerate(((8, 8), (8, 5.2), (10.4, 6.6), (10.4, 9.4), (8, 10.8), (5.6, 9.4), (5.6, 6.6))):
        t.box("foro_%d" % k, (x - 0.5, 4.62, z - 0.5), (1, 0.02, 1), plain("#3A2410"))
    return t


@thing("dritto")
def ciondolo_corallo():
    """The finished pendant: the gold flower with its seven beads of coral set from behind, the little ring, a red thread."""
    t = Thing("ciondolo_corallo", 3153, 64)
    gold = mottled("#D6AA42", "#F0CC6A", "#A87C24", often=20)
    round_(t, "fiore", 8, 4, 8, 4.6, 0.8, gold)
    for k, (x, z) in enumerate(((8, 8), (8, 5.6), (10.1, 6.8), (10.1, 9.2), (8, 10.4), (5.9, 9.2), (5.9, 6.8))):
        ball(t, "perla_%d" % k, x, 5, z, 0.9, mottled("#D2353C", "#F06A62", often=30))
    t.box("anello", (7.4, 4.2, 2.6), (1.2, 0.6, 1.2), plain("#C9A646"))
    t.box("filo", (7.7, 4.3, 0.4), (0.6, 0.3, 2.4), plain("#B8282E"))
    return t


@thing("piatto")
def caffe():
    t = Thing("caffe", 3106, 64)
    round_(t, "piattino", 8, 3, 8, 4.8, 0.8, plain(CERAMIC))
    round_(t, "tazza", 8, 3.8, 8, 2.7, 3.4, plain("#F8F6F0"))
    round_(t, "caffe", 8, 7.18, 8, 2.1, 0.1, mottled("#4A2A18", "#A8703A", often=30))
    t.box("manico", (10.6, 4.4, 7.6), (1.5, 2, 0.8), plain("#F8F6F0"))
    t.box("cucchiaino", (3.6, 3.9, 9.6), (5, 0.3, 0.8), plain(STEEL), turn=(0, 24, 0, (6, 4, 10)))
    t.box("zucchero", (9.6, 3.9, 11), (1.6, 0.8, 1), plain("#FBFAF5"), turn=(0, 18, 0, (10, 4, 11)))
    return t


@thing("piatto")
def busiate_pesto():
    """The pasta twisted on a stalk, with the red pesto of Trapani: tomato, almonds, garlic, basil."""
    t = Thing("busiate_pesto", 3107, 64)
    plate(t)
    pasta = lambda side, i, j, w, h: shade(hexc("#C8452E") if dice(side, i, j, 1) < 30 else hexc("#EBC66A") if (i + j) % 3 else hexc("#CFA046"), SIDES.get(side, 1.0))  # noqa: E731
    round_(t, "pasta", 8, 4.5, 8, 4.4, 1.5, pasta)
    round_(t, "colmo", 8, 6, 8, 2.9, 1.2, pasta)
    for k, (x, z, a) in enumerate(((5, 5.4, 30), (9.4, 8.8, -40), (6, 10, 75))):
        t.box("busiata_%d" % k, (x, 6.9 if k else 6.1, z), (4, 0.9, 0.9), lambda side, i, j, w, h: hexc("#F0D07C") if i % 2 else hexc("#CFA046"), turn=(0, a, 0, (x + 2, 6.5, z + 0.4)))
    for k, (x, z) in enumerate(((7, 6.6), (9, 9.2), (5.6, 8.6))):
        t.box("mandorla_%d" % k, (x, 7.1, z), (0.8, 0.5, 0.6), plain("#F2E6CC"))
    t.box("basilico", (7.4, 7.3, 7.4), (2.2, 0.4, 1.6), plain("#4E9A3E"), turn=(0, 35, 12, (8, 7, 8)))
    return t


@thing("piatto")
def cuscus_pesce():
    """Cuscusu: the grain wet with the broth of the rockfish, a slice of fish on it."""
    t = Thing("cuscus_pesce", 3108, 64)
    bowl(t, 2.6, 6, 3.4, CERAMIC, BLUE)
    grain = mottled("#EBC867", "#D9A93E", "#F6E2A0", "#C8562E", often=42)
    round_(t, "semola", 8, 5.7, 8, 5.2, 0.9, grain)
    round_(t, "colmo", 8, 6.6, 8, 3.6, 0.9, grain)
    t.box("trancio", (5.8, 7.4, 6.2), (4.6, 1.3, 2.8), lambda side, i, j, w, h: shade(hexc("#E9A89A") if i % 2 else hexc("#F3CBBE"), SIDES.get(side, 1.0)), turn=(0, 22, 0, (8, 8, 7.6)))
    t.box("pelle", (5.8, 7.5, 8.9), (4.6, 1, 0.4), plain("#8C97A0"), turn=(0, 22, 0, (8, 8, 7.6)))
    t.box("prezzemolo", (9.6, 7.4, 9.4), (1.4, 0.5, 1.2), mottled("#4E9A3E", "#2F6E2A", often=40))
    return t


@thing("piatto")
def cuscusu_crudo():
    """The semolina worked into grains in its bowl of earthenware, before it goes over the steam."""
    t = Thing("cuscusu_crudo", 3109, 64)
    bowl(t, 2.6, 6.2, 3.6, "#B86A3E", "#EAD7B0")
    grain = mottled("#EFDCA6", "#FBF0CC", "#D9BE78", often=50)
    round_(t, "semola", 8, 5.9, 8, 5.4, 0.9, grain)
    round_(t, "colmo", 8, 6.8, 8, 3.4, 1.0, grain)
    return t


@thing("piatto")
def pane_cunzato():
    """Bread just out of the oven, opened and dressed: tomato, pecorino, anchovies, oregano, oil."""
    t = Thing("pane_cunzato", 3110, 64)
    crust = lambda side, i, j, w, h: shade(hexc("#F0D9A6") if side == "up" and dice(side, i, j) < 24 else hexc("#A8682C") if dice(side, i, j, 4) < 14 else hexc(CRUST), SIDES.get(side, 1.0))  # noqa: E731
    t.box("sotto", (3, 4, 4.4), (10, 2.4, 7.2), crust)
    t.box("sotto_punte", (2.2, 4.3, 5.4), (11.6, 1.8, 5.2), crust)
    dressing = lambda side, i, j, w, h: hexc(("#C9302C", "#F2EAD2", "#C9302C", "#5E8E3C", "#D9493A", "#F2EAD2", "#8A5A44")[(i * 3 + j * 5 + (side in ("right", "left")) * 2) % 7])  # noqa: E731
    t.box("condimento", (2.5, 6.4, 4), (11, 0.9, 8), dressing)
    t.box("sopra", (3, 7.3, 4.4), (10, 2.2, 7.2), crust)
    t.box("cupola", (4, 9.5, 5.2), (8, 0.9, 5.6), crust)
    t.box("sopra_punte", (2.2, 7.3, 5.4), (11.6, 1.5, 5.2), crust)
    return t


@thing("piatto")
def rianata():
    """The thick pizza of Trapani, named after the oregano on it: tomato, pecorino, anchovies and no mozzarella. A square slice."""
    t = Thing("rianata", 3111, 64)
    t.box("base", (2.6, 4.6, 3.4), (10.8, 2.2, 9.2), mottled("#D9A35A", "#E9C58C", "#B4752E", often=34))
    t.box("cornicione", (2.6, 6.8, 11), (10.8, 1, 1.6), mottled("#C98638", "#A8682C", often=30))
    t.box("salsa", (2.9, 6.8, 3.6), (10.2, 0.5, 7.4), mottled("#C93A24", "#E5563A", "#3E6E2E", "#F2E3BC", "#8A5A44", often=46))
    return t


@thing("dritto")
def calia_simenza():
    """A cone of paper with roasted chickpeas and pumpkin seeds: what one eats walking at every feast."""
    t = Thing("calia_simenza", 3112, 64)
    paper = lambda side, i, j, w, h: shade(hexc("#C9302C") if (i + j) % 5 == 0 else hexc("#F0E9D6"), SIDES.get(side, 1.0))  # noqa: E731
    for k, (y, w) in enumerate(((1, 1.6), (3, 3), (5, 4.4), (7, 5.8), (9, 7))):
        t.box("cono_%d" % k, (8 - w / 2, y, 8 - w / 2), (w, 2.1, w), paper)
    heap = mottled("#E2B863", "#C08A3E", "#F4EAD2", often=48)
    t.box("calia", (5.1, 11, 5.1), (5.8, 1.2, 5.8), heap)
    t.box("colmo", (6.2, 12.2, 6.2), (3.6, 1, 3.6), heap)
    return t


@thing("piatto")
def olive_condite():
    """Cracked green olives with garlic, celery and chilli."""
    t = Thing("olive_condite", 3113, 64)
    bowl(t, 3, 5, 3.8, CERAMIC)
    round_(t, "olio", 8, 6.4, 8, 4.2, 0.5, plain("#B9A83A"))
    for k, (x, z, c) in enumerate(((5, 5.6, "#7F9A3E"), (8, 4.8, "#8FAA4A"), (10, 7, "#6E8A34"), (6.2, 8.4, "#8FAA4A"), (9, 9.4, "#7F9A3E"), (7.4, 6.6, "#9BB452"), (4.8, 10, "#6E8A34"))):
        t.box("oliva_%d" % k, (x, 6.6 + 0.3 * (k % 3), z), (1.8, 1.5, 1.6), lambda side, i, j, w, h, c=c: shade(hexc("#C8452E") if side == "front" and (i, j) == (0, 0) else hexc(c), SIDES.get(side, 1.0)), turn=(0, 37 * k % 90, 0, (x + 0.9, 7, z + 0.8)))
    t.box("peperoncino", (6.6, 7.9, 9.6), (2.6, 0.6, 0.6), plain("#C9302C"), turn=(0, 28, 0, (8, 8, 10)))
    t.box("aglio", (9.6, 7.7, 5.8), (1.2, 0.8, 0.8), plain("#F4EFE2"))
    return t


@thing("piatto")
def pecorino():
    """A wedge of the cheese of the Belice, peppercorns in it, its rind dark with oil."""
    t = Thing("pecorino", 3114, 64)
    paste = mottled("#F0DFA6", "#E2CB86", "#33291E", often=20)
    for k in range(6):
        half = 0.7 + 0.72 * k
        t.box("fetta_%d" % k, (2.6 + 1.7 * k, 4, 8 - half), (1.7, 5, 2 * half), paste)
    t.box("crosta", (12.8, 3.9, 3.7), (1, 5.2, 8.6), mottled("#B4863E", "#8E6528", often=30))
    return t


@thing("dritto")
def torrone():
    """A bar of nougat, whole almonds in it."""
    t = Thing("torrone", 3115, 64)
    body = lambda side, i, j, w, h: shade(hexc("#B8763A") if dice(side, i, j) < 26 else hexc("#F6EEDA") if dice(side, i, j, 2) < 60 else hexc("#EADCBC"), SIDES.get(side, 1.0))  # noqa: E731
    turn = (0, 0, 32, (8, 8, 8))
    t.box("barra", (2.4, 6, 6.2), (11.2, 4, 3.6), body, turn=turn)
    for k, y in enumerate((5.7, 10)):
        t.box("ostia_%d" % k, (2.4, y, 6.2), (11.2, 0.3, 3.6), plain("#FBF6E8"), turn=turn)
    return t


@thing("dritto")
def ficodindia():
    """Three prickly pears, one of each colour."""
    t = Thing("ficodindia", 3116, 64)
    for k, (x, y, z, c, d, a) in enumerate(((5.4, 4.6, 8.2, "#C9363C", "#8E2430", 14), (10.6, 4.6, 8.2, "#E58A2C", "#B4641A", -14), (8, 8.8, 7.6, "#9FB244", "#6E8A34", 0))):
        skin = lambda side, i, j, w, h, c=c, d=d: shade(hexc("#F4EFD8") if (i * 2 + j) % 5 == 0 else hexc(d) if side == "down" or j == 0 and side != "up" else hexc(c), SIDES.get(side, 1.0))  # noqa: E731
        t.box("frutto_%d" % k, (x - 1.9, y - 2.8, z - 1.9), (3.8, 5.6, 3.8), skin, turn=(0, 0, a, (x, y, z)))
        t.box("pancia_%d" % k, (x - 2.3, y - 1.8, z - 1.5), (4.6, 3.6, 3), skin, turn=(0, 0, a, (x, y, z)))
        t.box("corona_%d" % k, (x - 1.2, y + 2.8, z - 1.2), (2.4, 0.4, 2.4), plain("#5E6E2C"), turn=(0, 0, a, (x, y, z)))
    return t


@thing("appeso")
def aglio_nubia():
    """The red garlic of Nubia, plaited."""
    t = Thing("aglio_nubia", 3117, 64)
    t.box("treccia", (7.2, 2.4, 7.2), (1.6, 12.4, 1.6), lambda side, i, j, w, h: hexc("#D8C08A") if (i + j) % 2 else hexc("#B89A5C"))
    t.box("occhiello", (6.6, 14.6, 7.4), (2.8, 1, 1.2), plain("#B89A5C"))
    clove = lambda side, i, j, w, h: shade(hexc("#B65A78") if side not in ("up", "down") and i % 2 and j else hexc("#F4EFE8"), SIDES.get(side, 1.0))  # noqa: E731
    for k, (x, y, z) in enumerate(((4.6, 11, 6.6), (8.4, 10, 6.2), (6.4, 8.4, 4.6), (4.4, 6.8, 7), (8.6, 6, 7.2), (6.2, 4.6, 5), (5.2, 2.6, 7.6), (8, 2, 6.6))):
        t.box("testa_%d" % k, (x, y, z), (3.2, 2.8, 3.2), clove)
        t.box("collo_%d" % k, (x + 1, y + 2.8, z + 1), (1.2, 0.6, 1.2), plain("#E8DCC4"))
    return t


@thing("dritto")
def sale_trapani():
    """Sea salt in its sack of jute, the windmill of the salt pans on it."""
    t = Thing("sale_trapani", 3118, 64)
    jute = lambda side, i, j, w, h: shade(hexc("#C9AE7C") if (i + j) % 2 else hexc("#B89A66"), SIDES.get(side, 1.0))  # noqa: E731
    mill = ["........", "...b.b..", "....b...", "...bbb..", "...bwb..", "...bbb..", "..bbbbb.", "........"]
    t.box("sacco", (3.8, 2, 4.8), (8.4, 7.4, 6.6), lambda side, i, j, w, h: hexc("#3E6FA6") if side == "front" and j < 8 and i < 8 and mill[j][i] == "b" else jute(side, i, j, w, h))
    t.box("orlo", (3.3, 9, 4.3), (9.4, 1.4, 7.6), lambda side, i, j, w, h: None if side == "up" else jute(side, i, j, w, h))
    t.box("sale", (3.8, 9.4, 4.8), (8.4, 1.2, 6.6), mottled("#FBFBF8", "#E3EAEE", often=36))
    t.box("colmo", (5.2, 10.6, 6), (5.6, 1.2, 4.2), mottled("#FFFFFF", "#E3EAEE", often=36))
    return t


@thing("dritto")
def marca_da_bollo():
    """A duty stamp on its backing paper."""
    t = Thing("marca_da_bollo", 3171, 64)
    face = ["g.g.g.g.g.", ".gggggggg.", "gggtttgbgb", ".gtgtggbgb", "gggttgtbgb", ".ggggggggg", "ggllllllg.", ".gggggggg.", "g.g.g.g.g."]
    colour = {"g": hexc("#D6E8CE"), "t": hexc("#5C8A6C"), "b": hexc("#3A4A3E"), "l": hexc("#8EB096")}
    t.box("carta", (2.6, 3.4, 7.9), (10.8, 9.8, 0.3), plain("#F4F1E6"))
    t.box("marca", (3, 4, 7.5), (10, 9, 0.4), lambda side, i, j, w, h: colour.get(face[min(j, 8)][min(i, 9)]) if side == "front" else hexc("#D6E8CE") if side != "back" else None)
    t.box("piega", (12.2, 3.6, 7.2), (1.2, 3, 0.7), plain("#E2DCC8"))  # a corner of the paper has come up
    return t


@thing("dritto")
def mazzo_fiori():
    """A bunch of flowers in its cone of paper."""
    t = Thing("mazzo_fiori", 3181, 64)
    paper = mottled("#EEE3CA", "#E2D3B2", often=14)
    for k, (r, y, h) in enumerate(((1.2, 1, 3), (2.2, 4, 3), (3.2, 7, 2.6))):
        t.box("carta_%d" % k, (8 - r, y, 8 - r), (2 * r, h, 2 * r), paper)
    t.box("nastro", (6.4, 4.2, 6.4), (3.2, 0.9, 3.2), plain("#C43E4A"), swell=0.7)
    t.box("foglie", (4.6, 9.2, 4.6), (6.8, 1.4, 6.8), mottled("#5C9250", "#76AC62", often=40))
    for k, (x, y, z, c) in enumerate(((5, 10.4, 6, "#E24A5C"), (9.6, 10.8, 5.4, "#F6CE5C"), (7.4, 11.6, 8.4, "#EFEFE6"), (10, 10.2, 9.2, "#E278A8"), (5, 10.8, 9.6, "#F0964A"))):
        t.box("fiore_%d" % k, (x - 1.2, y, z - 1.2), (2.4, 1.6, 2.4), plain(c))
        t.box("cuore_%d" % k, (x - 0.5, y + 1.6, z - 0.5), (1, 0.4, 1), plain("#F7E27A" if c != "#F6CE5C" else "#8A5A2E"))
    return t


@thing("dritto")
def profumo():
    """A small bottle of perfume."""
    t = Thing("profumo", 3182, 64)
    glass = lambda side, i, j, w, h: shade(hexc("#F2DADD") if i == 1 or j == 0 else hexc("#FAF4EC") if side == "front" and 2 <= i <= w - 3 and 2 <= j <= h - 3 else hexc("#E2A8B0"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("boccetta", (5, 3, 6.4), (6, 6, 3.2), glass)
    t.box("collo", (7.2, 9, 7.2), (1.6, 0.8, 1.6), plain("#96763C"))
    t.box("tappo", (6.6, 9.8, 6.6), (2.8, 2.2, 2.8), banded("#E2BE6A", "#D4B05C", "#B08E44"))
    return t


@thing("dritto")
def copia_chiavi():
    """A key just cut, with its tag."""
    t = Thing("copia_chiavi", 3183, 64)
    steel = lambda side, i, j, w, h: shade(hexc("#DEE4E8") if j == 0 else hexc("#B2BAC0"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("testa", (6, 9, 7.6), (4, 4, 0.8), steel)
    t.box("gambo", (7.4, 3, 7.7), (1.2, 6, 0.6), steel)
    for k, (y, w) in enumerate(((3.4, 1.4), (4.8, 0.9), (6, 1.3))):
        t.box("dente_%d" % k, (8.6, y, 7.7), (w, 0.8, 0.6), steel)
    t.box("anello", (7.4, 13, 7.8), (1.2, 1.4, 0.4), plain("#C49E54"))
    t.box("cartellino", (3.4, 9.6, 7.3), (2.6, 3.6, 0.3), plain("#EEE2BE"))
    return t


@thing("dritto")
def olio_nuovo():
    """A tin of the new oil, a branch of olive on the label."""
    t = Thing("olio_nuovo", 3161, 64)
    tin = lambda side, i, j, w, h: shade(hexc("#4A703A") if side != "up" else hexc("#C9CED2"), SIDES.get(side, 1.0) * (1.12 if side == "front" and i == 0 else 1.0))  # noqa: E731
    branch = ["........", ".....g..", "..g.b...", "...bg...", "..b..o..", ".g.g....", "...o....", "........"]

    def label(side, i, j, w, h):
        if side != "front" or not (2 <= j < 10 and 0 <= i < 8):
            return tin(side, i, j, w, h)
        return {"g": hexc("#5C7C34"), "b": hexc("#705C34"), "o": hexc("#3E3A54")}.get(branch[j - 2][i], hexc("#F0E4B8"))
    t.box("latta", (4, 1.5, 5.4), (8, 11, 5.2), label)
    t.box("bordo_sotto", (3.8, 1.3, 5.2), (8.4, 0.7, 5.6), plain("#B8BEC2"))
    t.box("bordo_sopra", (3.8, 12.2, 5.2), (8.4, 0.7, 5.6), plain("#B8BEC2"))
    t.box("tappo", (5, 12.9, 7), (2.2, 1.5, 2.2), plain("#CEAA3E"))
    t.box("manico", (7.8, 13.6, 7.5), (3.4, 0.7, 1), plain("#8E9498"))
    t.box("manico_a", (10.6, 12.9, 7.6), (0.7, 0.8, 0.8), plain("#8E9498"))
    return t


@thing("in_braccio")
def melone_giallo():
    """The yellow melon that keeps until Christmas, wrinkled lengthwise."""
    t = Thing("melone_giallo", 3162, 64)
    skin = lambda side, i, j, w, h: shade(hexc("#D09A1E") if (i + (j // 3)) % 3 == 0 and side not in ("front", "back") else hexc("#F0C42E"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("lungo", (5.4, 3.6, 2), (5.2, 6, 12), skin)
    t.box("largo", (4.2, 4.6, 3.4), (7.6, 4, 9.2), skin)
    t.box("alto", (5, 2.8, 3.8), (6, 7.6, 8.4), skin)
    t.box("pieno", (4.6, 3.6, 3), (6.8, 6, 10), skin)
    t.box("picciolo", (7.5, 6.4, 13.9), (1, 1, 1.6), plain("#7A8A3A"))
    return t


@thing("dritto")
def capperi():
    """A jar of capers under salt, a checked cloth tied over the lid."""
    t = Thing("capperi", 3163, 64)
    caper = lambda side, i, j, w, h: shade(hexc("#54683A") if dice(side, i, j) < 40 else hexc("#768A46") if dice(side, i, j, 2) < 60 else hexc("#F4F8F6"), SIDES.get(side, 1.0))  # noqa: E731
    round_(t, "vetro", 8, 2.6, 8, 3.8, 7.4, caper)
    round_(t, "sale", 8, 10, 8, 3.7, 0.8, plain("#F4F8F6"))
    check = lambda side, i, j, w, h: shade(hexc("#C43E34") if (i + j) % 2 else hexc("#F4ECDE"), SIDES.get(side, 1.0))  # noqa: E731
    round_(t, "stoffa", 8, 10.8, 8, 4.4, 1.6, check)
    t.box("spago", (3.8, 10.5, 6.4), (8.4, 0.4, 3.2), plain("#B89A5C"))
    return t


@thing("dritto")
def arance():
    """Three oranges, one with its leaf."""
    t = Thing("arance", 3164, 64)
    peel = mottled("#F08E24", "#D6741A", "#F8AA4E", often=16)
    ball(t, "prima", 5.2, 4.8, 8.4, 2.9, peel)
    ball(t, "seconda", 10.9, 4.8, 7.6, 2.8, peel)
    ball(t, "terza", 8, 9.4, 8, 2.8, peel)
    t.box("picciolo", (7.7, 12, 7.7), (0.6, 0.9, 0.6), plain("#6E5A2C"))
    t.box("foglia", (8.1, 12.5, 6.9), (3.4, 0.3, 1.8), plain("#4A7E32"))
    return t


@thing("piatto")
def mostarda():
    """The sweet of the grape harvest: must, flour and cinnamon dried in a mould like a fish, almonds on it, on a leaf of paper."""
    t = Thing("mostarda", 3165, 64)
    must = mottled("#7C3A2C", "#8E4A38", "#6A2E24", often=26)
    t.box("carta", (1.4, 3.6, 3), (13.2, 0.3, 10), plain("#F4EBD6"))
    t.box("corpo", (3.4, 3.9, 5), (7.4, 2, 6), must)
    t.box("corpo_largo", (4.6, 3.89, 4.2), (5, 2.2, 7.6), must)
    t.box("muso", (2.2, 3.9, 6.4), (1.4, 1.6, 3.2), must)
    t.box("coda", (10.8, 3.9, 6.8), (1.4, 1.5, 2.4), must)
    t.box("pinna_a", (12, 3.9, 4.8), (1.8, 1.4, 2.6), must)
    t.box("pinna_b", (12, 3.9, 8.6), (1.8, 1.4, 2.6), must)
    for k, (x, z) in enumerate(((5.2, 5.6), (7.2, 7.4), (5.4, 9), (8.2, 5), (8.4, 9.6))):
        t.box("mandorla_%d" % k, (x, 6.05, z), (1.5, 0.5, 0.9), plain("#E0B274"))
    t.box("occhio", (3.7, 5.9, 7.4), (0.7, 0.4, 0.7), plain("#FAECCE"))
    return t


@thing("in_braccio")
def mortaio_marmo():
    """A mortar of the marble of Custonaci and its pestle."""
    t = Thing("mortaio_marmo", 3166, 64)
    marble = lambda side, i, j, w, h: shade(hexc("#C4AC8A") if (i * 2 + j * 3) % 11 == 0 or (i + j * 2) % 13 == 0 else hexc("#ECE2CE"), SIDES.get(side, 1.0))  # noqa: E731
    round_(t, "piede", 8, 2, 8, 3.4, 1.2, marble)
    round_(t, "coppa", 8, 3.2, 8, 5, 5, marble)
    round_(t, "fondo", 8, 8.2, 8, 3.7, 0.15, plain("#8E7E66"))
    for k, (x, z) in enumerate(((2.4, 7.2), (12, 7.2), (7.2, 2.4), (7.2, 12))):
        t.box("orecchio_%d" % k, (x, 6.2, z), (1.6, 1.8, 1.6), marble)
    t.box("pestello", (7.4, 5.6, 7.4), (1.6, 9, 1.6), lambda side, i, j, w, h: shade(hexc("#B0743E"), SIDES.get(side, 1.0) * (0.9 if j % 4 == 3 else 1)), turn=(0, 0, -24, (8, 8, 8)))
    return t


def sack(name, seed, label, band=None, body="#D9C49A"):
    """A bag of paper folded on top, something drawn on it."""
    t = Thing(name, seed, 64)
    paper, letters = hexc(body), {"y": hexc("#D9A93C"), "g": hexc("#8E6B2C"), "r": hexc("#B5303A"), "w": hexc("#F4EEDF"), "k": hexc("#4A2A18")}
    front = lambda side, i, j, w, h: shade(letters.get(label[j][i] if side == "front" and j < len(label) and i < len(label[j]) else ".", hexc(band) if band and side not in ("up", "down") and 3 <= j <= 5 else paper), SIDES.get(side, 1.0))  # noqa: E731
    t.box("sacchetto", (4.6, 2, 5.6), (6.8, 8.6, 4.8), front)
    t.box("piega", (4.6, 10.6, 6.6), (6.8, 1.4, 2.8), plain(body))
    t.box("risvolto", (4.6, 11.2, 5.9), (6.8, 1.6, 0.8), plain(body, up=1.1))
    return t


@thing("dritto")
def semola():
    return sack("semola", 3119, [".......", "...y...", "..yyy..", "...g...", "..yyy..", "...g...", ".yygyy.", "...g...", "......."])


@thing("dritto")
def muddica():
    """The paper cone of the bakery with the muddica of yesterday's bread, toasted golden, heaped over the rim."""
    t = Thing("muddica", 3141, 64)
    paper = lambda side, i, j, w, h: shade(hexc("#E3CDA2") if (i + j) % 3 else hexc("#CDB386"), SIDES.get(side, 1.0))  # noqa: E731
    for k, (y, r) in enumerate(((1.6, 1.2), (3.4, 2.1), (5.2, 2.9), (7.0, 3.6))):
        t.box("cartoccio_%d" % k, (8 - r, y, 8 - r), (2 * r, 1.9, 2 * r), paper)
    crumbs = mottled("#D69C48", "#A8682A", "#F0C470", "#B97A34", often=55)
    round_(t, "muddica", 8, 8.8, 8, 3.7, 0.9, crumbs)
    round_(t, "colmo", 8, 9.6, 8, 2.4, 0.8, crumbs)
    t.box("briciola", (10.6, 9.0, 7.2), (0.7, 0.5, 0.7), plain("#C98A3C"))
    return t


@thing("piatto")
def pasta_muddica():
    """Busiate dressed with oil and garlic, the toasted muddica on top: the cheese of the poor, as it is said in Trapani."""
    t = Thing("pasta_muddica", 3142, 64)
    plate(t)
    pasta = lambda side, i, j, w, h: shade(hexc("#EBC66A") if (i + j) % 3 else hexc("#CFA046"), SIDES.get(side, 1.0))  # noqa: E731
    round_(t, "pasta", 8, 4.5, 8, 4.4, 1.5, pasta)
    round_(t, "colmo", 8, 6, 8, 2.9, 1.2, pasta)
    for k, (x, z, a) in enumerate(((5, 5.4, 30), (9.4, 8.8, -40), (6, 10, 75))):
        t.box("busiata_%d" % k, (x, 6.9 if k else 6.1, z), (4, 0.9, 0.9), lambda side, i, j, w, h: hexc("#F0D07C") if i % 2 else hexc("#CFA046"), turn=(0, a, 0, (x + 2, 6.5, z + 0.4)))
    crumbs = mottled("#D69C48", "#A8682A", "#F0C470", often=60)
    round_(t, "muddica", 8, 7.2, 8, 2.4, 0.4, crumbs)
    for k, (x, z) in enumerate(((5.6, 7), (10, 7.6), (7.4, 10.4))):
        t.box("muddica_%d" % k, (x, 7.0, z), (1.2, 0.4, 1), crumbs)
    t.box("prezzemolo", (7.6, 7.6, 7.4), (1.6, 0.4, 1.2), plain("#4E9A3E"), turn=(0, 35, 0, (8, 7.6, 8)))
    return t


@thing("dritto")
def caffe_macinato():
    return sack("caffe_macinato", 3120, [".......", ".......", ".......", "wwwwwww", "wkkwkkw", "wwwwwww", "......."], band="#F0E6D2", body="#A5302E")


@thing("dritto")
def busiate():
    """A handful of busiate, tied with a red ribbon."""
    t = Thing("busiate", 3121, 64)
    twist = lambda side, i, j, w, h: shade(hexc("#F2D88C") if (i + j) % 3 else hexc("#C99C42"), SIDES.get(side, 1.0))  # noqa: E731
    for k, (x, z, a, b) in enumerate(((6.4, 7, 6, 0), (8, 7.6, -5, 3), (7.2, 8.6, 2, -4), (9, 8.4, -9, 0), (5.8, 8.2, 10, 2), (7.6, 6.2, -2, 5), (8.8, 6.8, -12, -3))):
        t.box("busiata_%d" % k, (x - 0.5, 2, z - 0.5), (1.1, 12 - k % 3, 1.1), twist, turn=(b, 0, a, (x, 7, z)))
    t.box("nastro", (5.2, 6.4, 5.4), (5.8, 1.4, 4.6), plain("#B5303A"))
    t.box("fiocco", (6.4, 6.2, 4.8), (3.4, 1.8, 0.7), plain("#C9444C"))
    return t


@thing("appeso")
def pomodori():
    """The little tomatoes with a point, on their stalk."""
    t = Thing("pomodori", 3122, 64)
    skin = lambda side, i, j, w, h: shade(hexc("#F27A66") if side in ("front", "left") and (i, j) == (1, 0) else hexc("#D93A2E"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("rametto", (7.6, 4, 7.6), (0.8, 10.4, 0.8), plain("#5E8E3C"))
    for k, (x, y, z) in enumerate(((5.2, 9.6, 8), (10.8, 8.6, 7.6), (7.2, 5.6, 5.4), (9, 4, 10), (4.8, 4.4, 8.4))):
        ball(t, "pomodoro_%d" % k, x, y, z, 2.1, skin, 1.12)
        t.box("picciolo_%d" % k, (x - 1, y + 2.1, z - 1), (2, 0.4, 2), plain("#4E8A34"))
    return t


@thing("appeso")
def melanzane():
    """Two long aubergines held by the stalk."""
    t = Thing("melanzane", 3601, 64)
    skin = lambda side, i, j, w, h: shade(hexc("#A97CC0") if side in ("front", "left") and i == 1 and 1 < j < 5 else hexc("#5E2C74"), SIDES.get(side, 1.0))  # noqa: E731
    for k, (x, y, z, a) in enumerate(((5.4, 2.6, 7, 8), (8.8, 3.4, 8.4, -10))):
        t.box("frutto_%d" % k, (x - 1.7, y, z - 1.7), (3.4, 6.4, 3.4), skin, turn=(0, 0, a, (x, y + 8, z)))
        t.box("spalla_%d" % k, (x - 1.3, y + 6.4, z - 1.3), (2.6, 1.6, 2.6), skin, turn=(0, 0, a, (x, y + 8, z)))
        t.box("cappello_%d" % k, (x - 1.5, y + 7.6, z - 1.5), (3, 0.9, 3), plain("#5E8E3C"), turn=(0, 0, a, (x, y + 8, z)))
        t.box("picciolo_%d" % k, (x - 0.4, y + 8.5, z - 0.4), (0.8, 2, 0.8), plain("#4E7A34"), turn=(0, 0, a, (x, y + 8, z)))
    return t


@thing("piatto")
def zucchine():
    """Three courgettes, one with its flower."""
    t = Thing("zucchine", 3602, 64)
    skin = lambda side, i, j, w, h: shade(hexc("#86B45E") if (i + j) % 4 == 0 else hexc("#3F7A34"), SIDES.get(side, 1.0))  # noqa: E731
    for k, (x, y, z, a) in enumerate(((3.4, 4, 5, 12), (3, 4, 9, -8), (3.6, 6, 7, 4))):
        t.box("frutto_%d" % k, (x, y, z), (9, 2, 2), skin, turn=(0, a, 0, (8, y, z + 1)))
        t.box("punta_%d" % k, (x + 9, y + 0.4, z + 0.4), (1, 1.2, 1.2), plain("#A9C88A"), turn=(0, a, 0, (8, y, z + 1)))
    t.box("fiore", (1.4, 6, 6.8), (2.2, 2.2, 2.4), plain("#F0B93A"), turn=(0, 4, 0, (8, 6, 8)))
    t.box("cuore", (0.6, 6.5, 7.4), (1, 1.2, 1.2), plain("#F6D77A"), turn=(0, 4, 0, (8, 6, 8)))
    return t


@thing("piatto")
def fave():
    """A handful of pods."""
    t = Thing("fave", 3603, 64)
    skin = lambda side, i, j, w, h: shade(hexc("#A8CC78") if i % 3 == 1 else hexc("#7FAE54"), SIDES.get(side, 1.0))  # noqa: E731
    for k, (x, y, z, a) in enumerate(((3, 4, 4.4, 14), (3.4, 4, 7, -6), (2.8, 4, 9.6, 5), (3.6, 5.4, 6, -20), (3.2, 5.4, 8.6, 24))):
        t.box("baccello_%d" % k, (x, y, z), (9, 1.4, 1.6), skin, turn=(0, a, 0, (8, y, z + 0.8)))
        t.box("coda_%d" % k, (x - 1.2, y + 0.4, z + 0.5), (1.2, 0.6, 0.6), plain("#5E8E3C"), turn=(0, a, 0, (8, y, z + 0.8)))
    return t


@thing("piatto")
def lattuga():
    """A head of lettuce."""
    t = Thing("lattuga", 3604, 64)
    leaf = lambda side, i, j, w, h: shade(hexc("#D6E8A4") if i == w // 2 else hexc("#8CC152") if (i * 3 + j) % 4 else hexc("#74AC42"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("cuore", (5.4, 4, 5.4), (5.2, 4.4, 5.2), leaf)
    t.box("cima", (6.2, 8.4, 6.2), (3.6, 1.2, 3.6), leaf)
    for k in range(8):
        a = k * 45
        x, z = 8 + 2.6 * math.cos(math.radians(a)), 8 + 2.6 * math.sin(math.radians(a))
        t.box("foglia_%d" % k, (x - 1.9, 3.6 + k % 2 * 0.5, z - 0.4), (3.8, 4.4, 0.7), leaf, turn=(18, round(90 - a, 1), 0, (x, 3.6, z)))
    return t


@thing("dritto")
def carciofi():
    """An artichoke on its stalk."""
    t = Thing("carciofi", 3605, 64)
    scale = lambda side, i, j, w, h: shade(hexc("#8A6496") if j == h - 1 or (i * 2 + j * 3) % 7 == 0 else hexc("#7E9A62") if (i + j) % 2 else hexc("#94AE78"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("gambo", (7.3, 1, 7.3), (1.4, 6, 1.4), plain("#86A268"))
    t.box("base", (5.6, 6.4, 5.6), (4.8, 1.8, 4.8), scale)
    t.box("testa", (5, 8, 5), (6, 3.4, 6), scale)
    t.box("cima", (5.8, 11.4, 5.8), (4.4, 1.6, 4.4), scale)
    t.box("punta", (6.9, 13, 6.9), (2.2, 1, 2.2), plain("#8A6496"))
    for k, a in enumerate((20, 140, 260)):
        x, z = 8 + 1.4 * math.cos(math.radians(a)), 8 + 1.4 * math.sin(math.radians(a))
        t.box("foglia_%d" % k, (x - 0.9, 3.4, z - 0.3), (1.8, 5, 0.5), plain("#9DB58A"), turn=(38, round(90 - a, 1), 0, (x, 3.4, z)))
    return t


@thing("piatto")
def mandorle():
    """Five almonds in their shell."""
    t = Thing("mandorle", 3123, 64)
    shell = lambda side, i, j, w, h: shade(hexc("#8E5A2E") if (i * 2 + j * 3) % 7 == 0 else hexc("#C08A52"), SIDES.get(side, 1.0))  # noqa: E731
    for k, (x, y, z, a) in enumerate(((4.4, 4, 5.4, 20), (8.6, 4, 4.8, -35), (5.2, 4, 9.4, -15), (9.4, 4, 9, 40), (7, 6, 7.2, 5))):
        about = (x + 1.6, y + 1, z + 1.1)
        t.box("guscio_%d" % k, (x, y, z), (3.4, 2, 2.4), shell, turn=(0, a, 0, about))
        t.box("punta_%d" % k, (x - 0.7, y + 0.3, z + 0.5), (4.8, 1.4, 1.4), shell, turn=(0, a, 0, about))
    return t


@thing("piatto")
def ricotta():
    """Still warm, in the basket of rushes it has the shape of."""
    t = Thing("ricotta", 3124, 64)
    round_(t, "fuscella", 8, 3, 8, 4.4, 4.2, woven("#C9A261", "#A07A3E"))
    round_(t, "ricotta", 8, 7.2, 8, 4, 1.5, mottled("#FBF8F0", "#EDE6D6", often=24))
    round_(t, "cupola", 8, 8.7, 8, 2.7, 0.9, mottled("#FFFFFF", "#EDE6D6", often=20))
    return t


@thing("dritto")
def basilico():
    """A bunch of basil with small leaves."""
    t = Thing("basilico", 3125, 64)
    for k, (x, z, a) in enumerate(((7.4, 7.6, 5), (8.2, 8.2, -6), (7.8, 7.2, 0))):
        t.box("stelo_%d" % k, (x, 1.6, z), (0.7, 7.4, 0.7), plain("#6E9A4A"), turn=(0, 0, a, (x, 2, z)))
    leaf = lambda side, i, j, w, h: shade(hexc("#2F7A2C") if i == w // 2 else hexc("#4FA33E") if (i + j) % 3 else hexc("#3E8E34"), SIDES.get(side, 1.0))  # noqa: E731
    for k in range(11):
        around, high = k * 137.5, 6.4 + 0.62 * k
        out = 2.5 - 0.17 * k
        x, z = 8 + out * math.cos(math.radians(around)), 8 + out * math.sin(math.radians(around))
        t.box("foglia_%d" % k, (x - 1.7, high, z - 1.2), (3.4, 0.6, 2.4), leaf, turn=(0, round(-around, 1), round(24 - 3 * k, 1), (x, high, z)))
    t.box("cima", (6.9, 13, 6.9), (2.2, 1, 2.2), leaf)
    return t


# ---------------------------------------------------------------- presents

@thing("appeso")
def coffa():
    """The bag of dwarf palm leaves, with its coloured border and its pompoms."""
    t = Thing("coffa", 3126, 64)
    border = {4: "#B5303A", 5: "#F4EEDF", 6: "#3E8E4A"}
    weave = lambda side, i, j, w, h: None if side == "up" else shade(hexc(border[j]) if side not in ("up", "down") and j in border and (i + j) % 2 else hexc("#DCC487") if (i + j) % 2 else hexc("#BFA262"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("borsa", (2.6, 1.6, 5), (10.8, 8, 6), weave)
    t.box("fondo", (3.2, 1, 5.6), (9.6, 0.8, 4.8), woven("#DCC487", "#BFA262"))
    for k, z in enumerate((5.2, 10)):
        for m, x in enumerate((5, 10)):
            t.box("manico_%d%d" % (k, m), (x, 9.2, z), (1, 4, 0.8), plain("#A8854A"))
        t.box("manico_%d" % k, (5, 13, z), (6, 1, 0.8), plain("#A8854A"))
    for k, (x, c) in enumerate(((3.4, "#B5303A"), (7.2, "#D9A93C"), (11, "#3E6FA6"))):
        t.box("nappa_%d" % k, (x, 7.2, 4.2), (1.6, 1.6, 1), plain(c))
    return t


@thing("piatto")
def pallone():
    t = Thing("pallone", 3127, 64)
    wedges = ("#F6F4EE", "#D93A2E", "#F6F4EE", "#2F62B4", "#F6F4EE", "#F0C53A")

    def panels(side, i, j, w, h):
        if side in ("up", "down"):
            x, z = i + 0.5 - w / 2, j + 0.5 - h / 2
            return shade(hexc(wedges[int((math.degrees(math.atan2(z, x)) + 180) / 60.1)]), SIDES[side])
        return shade(hexc(wedges[(int(i / max(1, w) * 2) + {"front": 0, "right": 2, "back": 4, "left": 5}[side]) % 6]), SIDES.get(side, 1.0))
    ball(t, "palla", 8, 7.4, 8, 5.6, panels)
    return t


@thing("appeso")
def pupo():
    """A paladin of the puppet theatre: armour of brass, a red skirt, the plume, the iron rod that moves him."""
    t = Thing("pupo", 3128, 64)
    brass, dark, red = "#E0B548", "#A87C24", "#B5303A"
    metal = lambda side, i, j, w, h: shade(hexc("#FFE9A0") if side == "front" and (i, j) == (1, 1) else hexc(dark) if j == h - 1 and side not in ("up", "down") else hexc(brass), SIDES.get(side, 1.0))  # noqa: E731
    for k, x in enumerate((6, 8.4)):
        t.box("gamba_%d" % k, (x, 1.4, 7.2), (1.6, 3.4, 1.8), metal)
        t.box("piede_%d" % k, (x - 0.1, 0.8, 6.4), (1.8, 0.8, 2.6), plain(dark))
    t.box("gonna", (5.2, 4.6, 6.2), (5.6, 2.2, 3.8), lambda side, i, j, w, h: shade(hexc(red) if i % 2 else hexc("#8E2430"), SIDES.get(side, 1.0)))
    t.box("corazza", (5.6, 6.8, 6.6), (4.8, 3.6, 3), metal)
    t.box("testa", (6.6, 10.4, 6.8), (2.8, 2.6, 2.6), drawn({"s": "#EBC09A", "e": "#2A1E16", "b": "#3A241A"}, every="#EBC09A", front=["sss", "ese", "bbb"]))
    t.box("elmo", (6.3, 12.2, 6.5), (3.4, 1.6, 3.2), metal)
    t.box("pennacchio", (7.4, 13.6, 7.2), (1.2, 2.2, 3), plain(red), turn=(18, 0, 0, (8, 13.8, 8)))
    for k, (x, a) in enumerate(((4, -16), (10.4, 24))):
        t.box("braccio_%d" % k, (x, 7, 7.2), (1.6, 3.4, 1.8), metal, turn=(0, 0, a, (x + 0.8, 10, 8)))
    t.box("scudo", (2.4, 5.4, 5.8), (0.8, 4.4, 4.2), lambda side, i, j, w, h: hexc(red) if side == "left" and 0 < i < w - 1 and 0 < j < h - 1 else hexc(brass))
    t.box("spada", (12.6, 5.4, 7.6), (0.6, 7, 0.9), plain(STEEL), turn=(0, 0, -18, (12.8, 7, 8)))
    t.box("elsa", (12, 6.8, 7.4), (1.8, 0.5, 1.3), plain(brass), turn=(0, 0, -18, (12.8, 7, 8)))
    t.box("ferro", (7.8, 13.8, 8.2), (0.4, 2.2, 0.4), plain("#5A5E62"))
    return t


@thing("dritto")
def strummula():
    """The wooden top with its nail, and the cord that throws it."""
    t = Thing("strummula", 3129, 64)
    wood = ["#D9AE74", "#C2925A"]
    for k, (y, r, c) in enumerate(((2.4, 1, None), (3.8, 2.1, None), (5.4, 3.3, "#3E6FA6"), (7, 4.3, None), (8.6, 4.6, "#C9302C"), (10.2, 3.6, None), (11.6, 1.8, None))):
        round_(t, "giro_%d" % k, 8, y, 8, r, 1.7 if k < 6 else 1.2, plain(c) if c else woven(*wood))
    t.box("chiodo", (7.6, 0.8, 7.6), (0.8, 1.8, 0.8), plain("#9AA2A9"))
    for k, (x, y, z) in enumerate(((12, 7.8, 6), (12.8, 5.8, 6.6), (12.2, 3.8, 7.4), (13, 2, 8))):
        t.box("lazza_%d" % k, (x, y, z), (0.7, 2.2, 0.7), lambda side, i, j, w, h: hexc("#F4EEDF") if j % 2 else hexc("#C9BFA8"), turn=(0, 0, 20 if k % 2 else -20, (x, y, z)))
    return t


# ---------------------------------------------------------------- what one is given to carry

@thing("in_braccio")
def pacco():
    """A parcel of brown cardboard, tied with string, with its label."""
    t = Thing("pacco", 3130, 64)

    def card(side, i, j, w, h):
        tape = side in ("up", "down") and abs(i + 0.5 - w / 2) < 1.2 or side in ("front", "back") and abs(i + 0.5 - w / 2) < 1.2 and j < 3
        label = side == "front" and w - 5 <= i < w - 1 and h - 4 <= j < h - 1
        return hexc("#F4EFE0") if label else hexc("#D9C08E") if tape else shade(hexc("#B98A54") if dice(side, i, j) > 12 else hexc("#A57844"), SIDES.get(side, 1.0))
    t.box("scatola", (2.6, 3, 3.4), (10.8, 8, 9.2), card)
    t.box("spago", (2.4, 2.8, 7.6), (11.2, 8.4, 0.6), plain("#7A5A32"))
    t.box("nodo", (7.2, 11.2, 7.2), (1.6, 0.6, 1.4), plain("#7A5A32"))
    return t


@thing("dritto")
def tessera_sanitaria():
    """The health card: a teal band, the chip, two lines; like no real one."""
    t = Thing("tessera_sanitaria", 2710, 64)

    def card(side, i, j, w, h):
        if side == "back" and 1 <= j <= 2:
            return hexc("#30383C")
        if side != "front":
            return shade(hexc("#E2EEF0"), SIDES.get(side, 1.0))
        if j <= 1:
            return hexc("#D6F0F0") if j == 1 and 1 <= i <= 4 else hexc("#2A8E96")
        if 1 <= i <= 3 and 3 <= j <= 4:
            return hexc("#AA863A") if i == 2 and j == 4 else hexc("#DCBA60")
        return hexc("#60747C") if j == 3 and 5 <= i <= w - 2 else hexc("#8C9EA4") if j == 5 and 1 <= i <= w - 3 else hexc("#E2EEF0")
    t.box("carta", (3.2, 5, 7.7), (9.6, 6.2, 0.5), card)
    t.box("microchip", (9, 6.1, 7.6), (2.8, 2, 0.1), lambda side, i, j, w, h: hexc("#AA863A") if (i + j) % 2 else hexc("#DCBA60"))
    t.box("banda", (3.2, 9, 8.2), (9.6, 1.3, 0.1), plain("#30383C"))
    return t


@thing("dritto")
def scatola_farmacia():
    """The box of the chemist's: white, a green band, a label written by hand; no name on it."""
    t = Thing("scatola_farmacia", 2711, 64)

    def card(side, i, j, w, h):
        if side in ("up", "down"):
            return shade(hexc("#F6F6F0"), SIDES.get(side, 1.0))
        if 1 <= j <= 2:
            return shade(hexc("#389E60"), SIDES.get(side, 1.0))
        if side == "front" and 1 <= i < w - 1 and 4 <= j <= 6:
            return hexc("#5A6082") if j == 5 and 2 <= i < w - 2 or j == 4 and i == 2 else hexc("#FAF4D6")
        return shade(hexc("#EEEEE8"), SIDES.get(side, 1.0))
    t.box("scatola", (4.2, 3, 6.4), (7.6, 8.4, 3.2), card)
    t.box("linguetta", (6.6, 11.35, 7.7), (2.8, 0.2, 1.9), plain("#DCDCD2"))
    t.box("foglietto", (5, 11, 6.9), (5.8, 1.2, 0.3), lambda side, i, j, w, h: hexc("#B9C3C9") if side == "front" and i % 2 else hexc("#FBFBF6"), turn=(-8, 0, 0, (8, 11, 7)))
    t.box("scontrino", (9.6, 4, 9.6), (1.9, 5.4, 0.15), lambda side, i, j, w, h: hexc("#C9CED2") if side == "back" and j % 2 else hexc("#FFFFFF"), turn=(6, 0, 0, (10, 9, 9.6)))
    return t


@thing("dritto")
def pizzino():
    """A slip of paper folded small, closed with tape."""
    t = Thing("pizzino", 3131, 64)
    lines = ["........", ".kkkkkk.", "........", ".kkkk...", "........", ".kkkkkk.", ".....r.."]
    sheet = lambda side, i, j, w, h: shade(hexc("#4A4238") if side == "front" and j < 7 and i < 8 and lines[j][i] == "k" else hexc("#A8342E") if side == "front" and j < 7 and i < 8 and lines[j][i] == "r" else hexc("#F2EAD2"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("foglio", (4, 4, 7.6), (8, 7, 0.4), sheet)
    t.box("piega", (4, 10.6, 7.1), (8, 2.2, 0.4), plain("#E6DCBE"), turn=(-22, 0, 0, (8, 10.8, 7.6)))
    t.box("retro", (4.4, 3.6, 8.1), (7.4, 6, 0.3), plain("#DCD0AE"), turn=(8, 0, 0, (8, 4, 8)))
    t.box("nastro", (7, 10, 7.3), (2, 1.8, 0.2), plain("#E9E0B8"))
    return t


@thing("telefono")
def telefono():
    """The telephone: the sea at sunset on its screen, the apps in a row."""
    t = Thing("telefono", 3132, 64)
    apps = {(1, 3): "#F4F6F8", (3, 3): "#8FD06A", (1, 5): "#F0C53A", (3, 5): "#F4F6F8", (1, 10): "#D9493A", (3, 10): "#F4F6F8"}

    def screen(side, i, j, w, h):
        if side != "front" or i in (0, w - 1) or j in (0, h - 1):
            return shade(hexc("#1B1E24"), {"up": 1.3, "back": 1.15}.get(side, 1.0))
        if (i, j) in apps:
            return hexc(apps[(i, j)])
        return hexc("#5AA2E0") if j < 6 else hexc("#E9955A") if j < 8 else hexc("#2A5A86")
    t.box("telefono", (5.2, 1.6, 7.6), (5.6, 12.4, 0.9), screen)
    t.box("fotocamera", (8.2, 10.6, 8.5), (2, 2.4, 0.3), lambda side, i, j, w, h: hexc("#4A5058") if side == "back" and (i + j) % 2 else hexc("#0E1014"))
    t.box("tasto", (4.9, 9.6, 7.8), (0.3, 1.8, 0.5), plain("#2E333B"))
    return t


def keys(name, seed, tag):
    """A key on its ring, with a tag of leather in the colour of the vehicle."""
    t = Thing(name, seed, 64)
    gold, dark = "#E2C35A", "#B08E2C"
    turn = (0, 0, -24, (8, 9, 8))
    for k, (x, y, w, h) in enumerate(((5.4, 12.2, 5, 1.2), (5.4, 8.2, 5, 1.2), (5.4, 9.2, 1.2, 3.2), (9.2, 9.2, 1.2, 3.2))):
        t.box("impugnatura_%d" % k, (x, y, 7.5), (w, h, 1), plain(gold), turn=turn)
    t.box("canna", (7.3, 1.6, 7.6), (1.3, 6.8, 0.8), plain(gold), turn=turn)
    for k, y in enumerate((1.8, 3.8)):
        t.box("dente_%d" % k, (8.6, y, 7.6), (1.8 - 0.5 * k, 1.1, 0.8), plain(dark), turn=turn)
    t.box("anello", (4.2, 10.4, 7.7), (1.6, 1.6, 0.6), lambda side, i, j, w, h: hexc(STEEL))
    t.box("targhetta", (1.6, 5.4, 7.4), (3.6, 5, 1), lambda side, i, j, w, h: hexc("#F4EFE0") if side in ("front", "back") and i in (1, 2) and j in (1, 2) else shade(hexc(tag), SIDES.get(side, 1.0)), turn=(0, 0, 10, (3.4, 10, 8)))
    return t


@thing("dritto")
def chiavi_motocarro():
    return keys("chiavi_motocarro", 3133, "#3E8E4A")


@thing("dritto")
def chiavi_motorino():
    return keys("chiavi_motorino", 3134, "#C9302C")


@thing("dritto")
def chiavi_utilitaria():
    return keys("chiavi_utilitaria", 3135, "#2F62B4")


# ---------------------------------------------------------------- how the game shows them

def shown(third, first, ground=0.45, fixed=0.9):
    """third, first: (turn, way, size) in the hand as others see it and as whoever holds it does."""
    out = {"ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [ground] * 3}, "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [fixed] * 3},  # in a frame, and behind the pane of a shop, the front looks out
           "gui": {"rotation": [20, -35, 0], "translation": [0, 0, 0], "scale": [0.8] * 3}}
    for hand in ("righthand", "lefthand"):
        out["thirdperson_" + hand] = {"rotation": list(third[0]), "translation": list(third[1]), "scale": [third[2]] * 3}
        out["firstperson_" + hand] = {"rotation": list(first[0]), "translation": list(first[1]), "scale": [first[2]] * 3}
    return out


HANDS = {
    # who holds a thing sees its front: the front of the model looks north, the eyes are to the south of the hand
    "dritto": shown(((0, 0, 0), (0, 3, 1), 0.5), ((4, 158, 8), (1.1, 3.2, 1.1), 0.58)),
    "piatto": shown(((72, 0, 0), (0, 3, 2.6), 0.5), ((18, 158, 0), (1.1, 2.4, 1.1), 0.62)),
    "appeso": shown(((90, 0, 0), (0, -1.6, -2.2), 0.55), ((0, 158, 4), (1.1, 1.2, 1.1), 0.6)),
    "in_braccio": shown(((76, 0, 0), (-3.4, 4.4, 3.2), 0.7), ((10, 164, 0), (0.2, 2.2, 0.6), 0.8)),
    "telefono": shown(((14, 0, 0), (0, 3.4, 1), 0.42), ((6, 178, 6), (0.6, 3.4, 1.4), 0.62)),
}


def into_the_mod(name, held):
    """The exported model with its displays beside the icon of the thing, and the choice between the two."""
    icon = glob.glob(os.path.join(ROOT, "src", "features", "*", "main", "resources", "assets", "trapani_mafia", "textures", "item", name + ".png"))
    if len(icon) != 1:
        raise SystemExit("%s: %d icons" % (name, len(icon)))
    assets = os.path.dirname(os.path.dirname(os.path.dirname(icon[0])))
    with open(os.path.join(ROOT, "art", "blockbench", "export", "item", name + "_in_mano.json"), encoding="utf-8") as f:
        model = json.load(f)
    texture = "trapani_mafia:item/" + name + "_in_mano"
    out = {"format_version": model.get("format_version", "26.3"), "parent": "minecraft:block/block", "credit": "Trapani Mafia Mod, made with Blockbench (art/blockbench/oggetti/" + name + "_in_mano.bbmodel)"}
    if "texture_size" in model:
        out["texture_size"] = model["texture_size"]
    out["textures"] = {**{key: texture for key in model.get("textures", {})}, "particle": texture}
    facce.separa(model)  # no two drawings on the same plane
    out["elements"], out["display"] = model["elements"], HANDS[held]
    choice = {"model": {"type": "minecraft:select", "property": "minecraft:display_context",
                        "cases": [{"when": ["gui", "on_shelf"], "model": {"type": "minecraft:model", "model": "trapani_mafia:item/" + name}}],
                        "fallback": {"type": "minecraft:model", "model": "trapani_mafia:item/" + name + "_in_mano"}}}
    for path, data in ((("models", "item", name + "_in_mano.json"), out), (("items", name + ".json"), choice)):
        with open(os.path.join(assets, *path), "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
    return os.path.join(assets, "textures", "item", name + "_in_mano.png")


def jar(name, seed, inside, bits=None):
    """A jar with a checked cloth tied over the lid, a label written by hand."""
    t = Thing(name, seed, 64)

    def glass(side, i, j, w, h):
        if side == "front" and 1 < i < w - 2 and h // 2 - 1 <= j <= h // 2 + 1:
            return hexc("#8A6A50") if j == h // 2 and i % 2 else hexc("#F2ECD6")
        if bits and (i * 5 + j * 3) % 7 == 0:
            return shade(hexc(bits), SIDES.get(side, 1.0))
        return shade(hexc(inside), SIDES.get(side, 1.0) * (1.2 if i == 0 else 1.0))
    cloth = lambda side, i, j, w, h: shade(hexc("#C8463C") if (i // 2 + j // 2) % 2 else hexc("#F4EFE2"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("vetro", (4.6, 1.4, 4.6), (6.8, 8, 6.8), glass)
    t.box("collo", (5.2, 9.4, 5.2), (5.6, 1, 5.6), plain("#D8D2C0"))
    t.box("stoffa", (4.4, 10.4, 4.4), (7.2, 1, 7.2), cloth)
    t.box("spago", (4.9, 9.7, 4.9), (6.2, 0.6, 6.2), plain("#B08A54"))
    return t


@thing("dritto")
def strattu():
    return jar("strattu", 3612, "#7A1C14")


@thing("dritto")
def melanzane_sottolio():
    return jar("melanzane_sottolio", 3614, "#D2B24A", "#6A3E78")


@thing("dritto")
def salsa_pomodoro():
    """A bottle of the summer's sauce, with a leaf of basil against the glass."""
    t = Thing("salsa_pomodoro", 3611, 64)

    def glass(side, i, j, w, h):
        if side == "front" and (i, j) in ((1, 2), (2, 2), (2, 3), (3, 3)):
            return hexc("#4F8A34")
        return shade(hexc("#C8301E"), SIDES.get(side, 1.0) * (1.22 if i == 0 else 1.0))
    t.box("vetro", (5.4, 1, 5.4), (5.2, 8, 5.2), glass)
    t.box("spalla", (6, 9, 6), (4, 1.4, 4), glass)
    t.box("collo", (6.8, 10.4, 6.8), (2.4, 3, 2.4), plain("#D8462E"))
    t.box("tappo", (6.5, 13.4, 6.5), (3, 1, 3), plain("#CEAA3E"))
    return t


@thing("piatto")
def pomodori_secchi():
    """Halves of tomato, dark, white with salt."""
    t = Thing("pomodori_secchi", 3613, 64)
    skin = lambda side, i, j, w, h: shade(hexc("#EFE6DA") if side == "up" and (i * 3 + j * 5) % 11 == 0 else hexc("#D88A54") if side == "up" and 0 < i < w - 1 and 0 < j < h - 1 and (i + j) % 2 else hexc("#A3281C"), SIDES.get(side, 1.0))  # noqa: E731
    for k, (x, y, z, a) in enumerate(((3, 4, 4, 12), (8.4, 4, 3.8, -18), (5.6, 4.9, 6.6, 30), (3, 4, 9.4, -10), (9, 4, 9, 22), (6.4, 5.8, 8.4, -30))):
        t.box("mezzo_%d" % k, (x, y, z), (4, 1, 3), skin, turn=(0, a, 0, (x + 2, y, z + 1.5)))
    return t


@thing("appeso")
def annaffiatoio():
    """A tin watering can, green, with its long spout and the rose."""
    t = Thing("annaffiatoio", 3606, 64)
    tin = lambda side, i, j, w, h: shade(hexc("#7FB49C") if j == h - 1 or j == 1 else hexc("#5C9278"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("corpo", (4.6, 1, 5), (6.4, 7, 6), tin)
    t.box("bocca", (5, 8, 5.4), (3.2, 0.7, 5.2), tin)
    t.box("collo", (10.6, 2.6, 7.4), (5, 1.2, 1.2), tin, turn=(0, 0, 36, (10.6, 3, 8)))
    t.box("cipolla", (13.8, 6.4, 6.6), (1.4, 2.8, 2.8), plain("#B9C2C4"), turn=(0, 0, 36, (14.4, 7.6, 8)))
    t.box("manico_a", (2.6, 3, 7.5), (0.8, 4.6, 1), tin)
    t.box("manico_b", (2.6, 7.6, 7.5), (2.4, 0.8, 1), tin)
    t.box("manico_c", (2.6, 2.4, 7.5), (2.2, 0.8, 1), tin)
    t.box("arco", (5.4, 8.6, 7.5), (0.8, 3, 1), tin)
    t.box("arco_b", (5.4, 11.4, 7.5), (4.4, 0.8, 1), tin)
    t.box("arco_c", (9, 7.8, 7.5), (0.8, 3.8, 1), tin)
    return t


# ---------------------------------------------------------------- what comes home from the country (phase 29 [AR-25, AR-26])

def parcel(name, seed, tag, ink):
    """Brown paper folded over, a string crossed on it, a tag with a drawing: what is inside is nobody's sight."""
    t = Thing(name, seed, 64)
    paper = lambda side, i, j, w, h: shade(hexc("#C79C68") if (i * 3 + j * 7) % 17 < 2 else hexc("#BA8F5C") if (i + 2 * j) % 9 else hexc("#A97E4C"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("carta", (2.6, 2, 4), (10.8, 4.2, 8), paper)
    t.box("piega", (3.4, 6.2, 5), (9.2, 0.7, 6), paper)
    t.box("orlo_a", (1.9, 2.6, 4.8), (0.8, 2.8, 6.4), plain("#D3AC7A")), t.box("orlo_b", (13.3, 2.6, 4.8), (0.8, 2.8, 6.4), plain("#D3AC7A"))
    string = plain("#F2E8CF")
    t.box("spago_lungo", (2.4, 6.86, 7.7), (11.2, 0.16, 0.6), string), t.box("spago_corto", (7.7, 6.9, 3.8), (0.6, 0.16, 8.4), string)
    t.box("spago_davanti", (7.7, 2, 3.84), (0.6, 5, 0.16), string), t.box("spago_dietro", (7.7, 2, 12), (0.6, 5, 0.16), string)
    t.box("fiocco_a", (5.7, 7.0, 7.4), (2.2, 0.5, 1.2), string, turn=(0, 24, 0, (8, 7, 8))), t.box("fiocco_b", (8.1, 7.0, 7.4), (2.2, 0.5, 1.2), string, turn=(0, -24, 0, (8, 7, 8)))
    drawing = lambda side, i, j, w, h: hexc(ink) if side in ("up", "front") and j < len(tag) and i < len(tag[0]) and tag[j][i] == "x" else shade(hexc("#FBF7E8"), SIDES.get(side, 1.0))  # noqa: E731
    t.box("cartellino", (9.4, 7.06, 4.6), (4.4, 0.24, 3.0), drawing, turn=(0, -14, 0, (11, 7, 6)))
    return t


@thing("in_braccio")
def coniglio_incartato():
    return parcel("coniglio_incartato", 3701, ("x.x..", "xxx..", ".xxx."), "#845F42")


@thing("in_braccio")
def penna_incartata():
    return parcel("penna_incartata", 3702, ("..xx.", ".xx..", "x...."), "#54708F")


@thing("in_braccio")
def cinghiale_incartato():
    return parcel("cinghiale_incartato", 3703, (".xxx.", "xxxx.", "x.x.."), "#46362E")


@thing("in_braccio")
def fagotto_senza_nome():
    """A grey cloth knotted in a hurry, without a tag: whoever carries it knows why."""
    t = Thing("fagotto_senza_nome", 3704, 64)
    cloth = lambda side, i, j, w, h: shade(hexc("#6E6E6A") if (i * 5 + j * 3) % 13 < 3 else hexc("#7E7E78"), SIDES.get(side, 1.0))  # noqa: E731
    round_(t, "fagotto", 8, 2, 8, 5.4, 4.4, cloth), round_(t, "colmo", 8, 6.4, 8, 3.6, 1.6, cloth)
    t.box("nodo", (6.9, 7.8, 6.9), (2.2, 1.4, 2.2), cloth)
    for k, a in enumerate((28, 118, 208, 298)):
        t.box("punta_%d" % k, (8, 8.4, 7.4), (3.4, 0.6, 1.2), cloth, turn=(0, a, 0, (8, 8.6, 8)))
    return t


@thing("piatto")
def coniglio_agrodolce():
    """Rabbit sweet and sour: olives, capers, raisins, celery, a gloss of vinegar and sugar."""
    t = Thing("coniglio_agrodolce", 3705, 64)
    bowl(t, 2.6, 6.2, 3.4, "#B86A3E", "#EAD7B0")
    round_(t, "sugo", 8, 5.6, 8, 5.4, 0.6, mottled("#8A4426", "#B8683A", "#6E3018", often=34))
    for k, (x, z, a, l) in enumerate(((4.4, 5, 24, 4.4), (7.6, 8.4, -18, 4), (5, 9.4, 62, 3.4), (8.6, 4.6, -52, 3.6))):
        t.box("pezzo_%d" % k, (x, 6.1, z), (l, 1.4, 1.9), mottled("#B9713F", "#D6955E", "#96552C", often=40), turn=(0, a, 0, (x + 2, 6, z + 1)))
    for k, (x, z, c) in enumerate(((6.2, 7.6, "#5E7A34"), (10.8, 7.2, "#5E7A34"), (7.8, 6.6, "#3E2C3A"), (9.8, 10.4, "#3E2C3A"), (4.4, 8, "#7C9648"), (8, 11, "#D9CFA0"))):
        ball(t, "oliva_%d" % k, x, 6.9, z, 0.62, plain(c))
    return t


@thing("piatto")
def tordi_umido():
    """Small birds stewed with onion, bay and a slice of toasted bread under them."""
    t = Thing("tordi_umido", 3706, 64)
    plate(t)
    round_(t, "sugo", 8, 4.5, 8, 5.2, 0.4, mottled("#7E4426", "#A4623A", often=30))
    t.box("crostone", (4.4, 4.8, 5), (7.2, 0.9, 6), lambda side, i, j, w, h: shade(hexc("#B87A3C") if side != "up" or i in (0, w - 1) or j in (0, h - 1) else hexc("#E6C48A"), SIDES.get(side, 1.0)), turn=(0, 14, 0, (8, 5, 8)))
    for k, (x, z, a) in enumerate(((4.8, 5.6, 16), (7.4, 7.6, -8), (5.2, 8.8, 30))):
        t.box("arrosto_%d" % k, (x, 5.7, z), (3.4, 1.7, 1.8), mottled("#A25F34", "#C98350", "#7E4422", often=36), turn=(0, a, 0, (x + 1.7, 6, z + 0.9)))
    for k, (x, z, a) in enumerate(((9.8, 5.2, 40), (4, 11, -20))):
        t.box("alloro_%d" % k, (x, 5.8, z), (2.6, 0.24, 1.0), plain("#5C7E3E"), turn=(0, a, 0, (x + 1.3, 6, z + 0.5)))
    t.box("cipolla", (10.2, 5.2, 9.6), (1.6, 0.6, 1.4), plain("#EFE0BE"))
    return t


@thing("piatto")
def busiate_cinghiale():
    """Busiate with a dark sauce that has been on the fire since the morning, pecorino over it."""
    t = Thing("busiate_cinghiale", 3707, 64)
    plate(t)
    pasta = lambda side, i, j, w, h: shade(hexc("#7A2E1E") if dice(side, i, j, 1) < 38 else hexc("#E8C168") if (i + j) % 3 else hexc("#C99A40"), SIDES.get(side, 1.0))  # noqa: E731
    round_(t, "pasta", 8, 4.5, 8, 4.4, 1.5, pasta), round_(t, "colmo", 8, 6, 8, 2.9, 1.0, pasta)
    for k, (x, z, a) in enumerate(((5, 5.4, 30), (9.2, 8.8, -40), (5.8, 10, 75))):
        t.box("busiata_%d" % k, (x, 6.8 if k else 6.1, z), (4, 0.9, 0.9), lambda side, i, j, w, h: hexc("#EFCF7A") if i % 2 else hexc("#C99A40"), turn=(0, a, 0, (x + 2, 6.5, z + 0.4)))
    round_(t, "ragu", 8, 7.0, 8, 1.9, 0.7, mottled("#6A2618", "#8C3A24", "#4E1A10", often=44))
    for k, (x, z) in enumerate(((7.2, 7), (8.8, 8.6), (7.4, 9.2), (9, 6.8))):
        t.box("pecorino_%d" % k, (x, 7.7, z), (0.7, 0.2, 0.5), plain("#FBF4DE"))
    return t


@thing("dritto")
def termos_caffe():
    """The flask of the coffee: green enamel, the steel cup for a lid, a leather strap."""
    t = Thing("termos_caffe", 3708, 64)
    round_(t, "corpo", 8, 0.6, 8, 2.4, 9.4, lambda side, i, j, w, h: shade(hexc("#D6CCB0") if side not in ("up", "down") and j == 4 else hexc("#3E684C"), SIDES.get(side, 1.0) * (1.2 if i == 0 else 1.0)))
    round_(t, "collo", 8, 10, 8, 1.9, 0.6, plain("#2E3236")), round_(t, "tazza", 8, 10.6, 8, 2.2, 3.0, lambda side, i, j, w, h: shade(hexc("#C4CACD"), SIDES.get(side, 1.0) * (1.12 if i % 3 == 0 else 1.0)))
    t.box("manico", (10.1, 11.2, 7.6), (1.2, 1.8, 0.8), plain("#AEB5B8"))
    t.box("cinghia_a", (10.3, 1.6, 7.5), (0.5, 8, 1), plain("#7A5232")), t.box("cinghia_b", (5.3, 8.6, 5.3), (5.4, 0.6, 5.4), plain("#7A5232")), t.box("cinghia_c", (5.3, 1.6, 5.3), (5.4, 0.6, 5.4), plain("#7A5232"))
    return t


@thing("dritto")
def fischietto_cane():
    """The whistle for the dog: a tip of horn with its hole, on a red cord."""
    t = Thing("fischietto_cane", 3709, 32)
    horn_ = lambda side, i, j, w, h: shade(hexc("#D9C39A") if j < h * 0.6 else hexc("#A98A5E"), SIDES.get(side, 1.0) * (1.1 if i == 0 else 1.0))  # noqa: E731
    t.box("canna", (7.1, 3, 7.1), (1.8, 5.4, 1.8), horn_), t.box("bocca", (7.3, 8.4, 7.3), (1.4, 1.2, 1.4), plain("#E9D9B4")), t.box("punta", (7.4, 2, 7.4), (1.2, 1, 1.2), plain("#7E6240"))
    t.box("tacca", (7.4, 6.4, 6.94), (1.2, 0.8, 0.2), plain("#33261A"))
    cord = plain("#A83A30")
    t.box("anello", (7.5, 4.2, 8.8), (1, 1, 0.8), plain("#B9BDBF")), t.box("cordino_a", (7.8, 4.4, 9.4), (0.4, 5.6, 0.4), cord, turn=(-14, 0, 0, (8, 4.4, 9.6))), t.box("cordino_b", (7.8, 9.8, 8.0), (0.4, 0.4, 3.4), cord), t.box("cordino_c", (7.8, 5, 11.2), (0.4, 5, 0.4), cord, turn=(10, 0, 0, (8, 10, 11.4)))
    return t


@thing("in_braccio")
def richiamo_vietato():
    """The box that says what a quail says (phase 29 [AR-29]): a tin throat, a red light, a wire that goes nowhere."""
    t = Thing("richiamo_vietato", 3710, 64)
    t.box("scatola", (3.4, 2, 5), (9.2, 5.6, 6), lambda side, i, j, w, h: shade(hexc("#545C42") if (i * 3 + j) % 11 else hexc("#626B4E"), SIDES.get(side, 1.0)))
    t.box("coperchio", (3.1, 7.6, 4.7), (9.8, 0.8, 6.6), plain("#707A58"))
    round_(t, "tromba", 6.2, 2.6, 5.2, 1.0, 0.4, plain("#2A2E26"))
    t.box("bocca", (4.4, 3.2, 4.4), (3.8, 3.4, 0.7), lambda side, i, j, w, h: shade(hexc("#6C7262"), 0.6 if i in (0, w - 1) or j in (0, h - 1) else 1.0))
    t.box("spia", (9.6, 5.6, 4.7), (1, 1, 0.4), plain("#E24A3A")), t.box("manopola", (9.4, 3.2, 4.5), (1.4, 1.4, 0.6), plain("#B0B6AA"))
    t.box("filo_a", (12.6, 3, 7.6), (1.8, 0.4, 0.4), plain("#96302A")), t.box("filo_b", (14, 0.8, 7.6), (0.4, 2.4, 0.4), plain("#96302A"))
    return t


# ---------------------------------------------------------------- the supper of the last night of the year, and after it (phase 31 [CB-15, CB-24, CB-28, CB-30, CB-34])

@thing("piatto")
def lenticchie():
    """Lentils in their bowl, two slices on them, a leaf of parsley."""
    t = Thing("lenticchie", 3721, 64)
    round_(t, "piede", 8, 1.4, 8, 2.8, 0.8, plain("#E2D8C4")), round_(t, "ciotola", 8, 2.2, 8, 5.4, 2.4, lambda side, i, j, w, h: shade(hexc("#3F78B8") if j == 1 and side not in ("up", "down") else hexc("#F1EADB"), SIDES.get(side, 1.0)))
    round_(t, "lenticchie", 8, 4.5, 8, 4.6, 0.7, mottled("#704E2C", "#92683C", "#52361E", "#A87C48", often=58))
    for k, (x, z, a) in enumerate(((5.4, 6.2, 14), (8.6, 8.4, -22))):
        t.box("fetta_%d" % k, (x - 1.7, 5.1, z - 1.5), (3.6, 0.8, 3.2), lambda side, i, j, w, h: hexc("#E8A296") if (i * 5 + j * 3) % 7 == 0 else shade(hexc("#B8564C"), SIDES.get(side, 1.0)), turn=(0, a, 0, (x, 5, z)))
    t.box("prezzemolo", (7.4, 5.9, 5.2), (1.2, 0.3, 1.2), plain("#5C8F3E")), t.box("prezzemolo_b", (8.2, 6.0, 5.9), (0.8, 0.3, 0.8), plain("#74A850"))
    return t


@thing("piatto")
def sfincione():
    """A square of it on its paper: thick, soft, more sauce than one can carry."""
    t = Thing("sfincione", 3722, 64)
    t.box("carta", (2.2, 2.6, 2.4), (11.6, 0.2, 11.2), plain("#F4EEDC"), turn=(0, 9, 0, (8, 2.6, 8)))
    t.box("pasta", (3.2, 2.8, 3.2), (9.6, 2.4, 9.6), lambda side, i, j, w, h: shade(hexc("#E2B272") if j == 0 else hexc("#F2D8A4") if j == 1 else hexc("#B9803E"), SIDES.get(side, 1.0)) if side not in ("up", "down") else hexc("#D9A860"))
    t.box("salsa", (3.6, 5.2, 3.6), (8.8, 0.5, 8.8), mottled("#B5402A", "#8E2A1C", "#D4694A", "#E9C98A", often=40))
    for k, (x, z, a) in enumerate(((4.4, 5, 20), (8.6, 4.6, -30), (6, 8.8, 60), (9.6, 9.4, 10), (4.6, 10.6, -12))):
        t.box("cipolla_%d" % k, (x, 5.7, z), (2.2, 0.35, 0.7), plain("#F3E6CE"), turn=(0, a, 0, (x + 1.1, 5.7, z)))
    for k, (x, z) in enumerate(((7.4, 6.8), (5, 7.4), (10.6, 7.2), (8, 11))):
        t.box("cacio_%d" % k, (x, 5.7, z), (1, 0.6, 1), plain("#F6EFD6"))
    return t


@thing("piatto")
def cassata():
    """A whole one, small: icing, green squares of almond paste round it, candied fruit like a stained-glass window."""
    t = Thing("cassata", 3723, 64)
    round_(t, "sottotorta", 8, 2.2, 8, 6.2, 0.4, plain("#D9B45A")), round_(t, "giro", 8, 2.6, 8, 5.5, 2.8, lambda side, i, j, w, h: shade(hexc("#7FB45E") if (i // 2) % 2 == 0 else hexc("#F7F2E2"), SIDES.get(side, 1.0)))
    round_(t, "glassa", 8, 5.4, 8, 5.2, 0.5, plain("#FCF9F0"))
    for k in range(8):
        a = k * math.tau / 8
        t.box("frutta_%d" % k, (8 + math.cos(a) * 3.4 - 0.75, 5.9, 8 + math.sin(a) * 3.4 - 0.75), (1.5, 0.6, 1.5), plain(("#E0503F", "#F0A23A", "#6FAE4E", "#F0D05A")[k % 4]), turn=(0, 45 * k, 0, (8 + math.cos(a) * 3.4, 6, 8 + math.sin(a) * 3.4)))
    t.box("mezzo_a", (7, 5.9, 7), (2, 0.8, 2), plain("#E0503F")), t.box("mezzo_b", (7.5, 6.7, 7.5), (1, 0.5, 1), plain("#F0A23A"))
    return t


@thing("dritto")
def involtini():
    """Three on a stick, with a bay leaf and a slice of onion between them."""
    t = Thing("involtini", 3724, 64)
    crumb = mottled("#A5622E", "#C98A4C", "#7E4520", "#DDAA66", often=46)
    t.box("stecco", (7.75, 0, 7.75), (0.5, 16.4, 0.5), plain("#D2B07A"))
    for k in range(3):
        round_(t, "rotolo_%d" % k, 8, 3.2 + 4.2 * k, 8, 2.1, 2.9, crumb)
        if k < 2:
            t.box("alloro_%d" % k, (6, 6.2 + 4.2 * k, 7.2), (4, 0.4, 1.6), plain("#5C7E38"), turn=(0, 40 * k + 20, 8, (8, 6.4 + 4.2 * k, 8))), t.box("cipolla_%d" % k, (6.9, 6.6 + 4.2 * k, 6.9), (2.2, 0.5, 2.2), plain("#F0DEC2"))
    return t


@thing("dritto")
def bollicine():
    """The bottle for the toast: dark glass, gold on its neck, a wire cage over the cork, a label with a star."""
    t = Thing("bollicine", 3725, 64)
    glass = lambda side, i, j, w, h: shade(hexc("#2E6A46"), SIDES.get(side, 1.0) * (1.34 if i == 0 and side in ("front", "right") else 1.0))  # noqa: E731
    round_(t, "corpo", 8, 0.4, 8, 2.7, 7.6, glass), round_(t, "spalla", 8, 8, 8, 2.1, 1.4, glass), round_(t, "collo", 8, 9.4, 8, 1.3, 1.6, glass)
    round_(t, "oro", 8, 11, 8, 1.45, 3.2, lambda side, i, j, w, h: shade(hexc("#D9AE48"), SIDES.get(side, 1.0) * (0.86 if (i + j) % 2 else 1.1))), round_(t, "tappo", 8, 14.2, 8, 1.1, 1.0, plain("#B98A52")), round_(t, "gabbia", 8, 15.2, 8, 1.25, 0.4, plain("#C9CED2"))
    t.box("etichetta", (5.9, 2.2, 5.05), (4.2, 3.8, 0.3), lambda side, i, j, w, h: hexc("#C8362E") if (i, j) in ((1, 1), (2, 1), (1, 2), (2, 2)) else hexc("#C9A24A") if j in (0, h - 1) else hexc("#F6F0DF"))
    return t


@thing("dritto")
def filo_caldo():
    """What is left of a sparkler: grey wire, black crust, and an end that still glows."""
    t = Thing("filo_caldo", 3726, 32)
    t.box("filo", (7.75, 0, 7.75), (0.5, 7, 0.5), plain("#8D9299"))
    t.box("crosta", (7.55, 6.6, 7.55), (0.9, 7.4, 0.9), mottled("#4A423C", "#2C2724", "#6A5C50", often=44), turn=(0, 0, 5, (8, 6.6, 8)))
    t.box("punta", (7.1, 13.6, 7.6), (0.8, 1.2, 0.8), lambda side, i, j, w, h: hexc("#FF8A3A" if (i + j) % 2 else "#E8503A"))
    return t


@thing("in_braccio")
def resti_botti():
    """An armful of cardboard: two burnt tubes, the side of a box, a crumpled sheet."""
    t = Thing("resti_botti", 3727, 64)
    burnt = lambda c: lambda side, i, j, w, h: shade(hexc("#2A2725") if j < 3 or (i * 7 + j * 3) % 13 == 0 else hexc(c), SIDES.get(side, 1.0))  # noqa: E731
    round_(t, "tubo_a", 5.6, 2, 7.4, 1.5, 7.4, burnt("#C2392E")), round_(t, "tubo_b", 9, 1.6, 9.2, 1.3, 8.6, burnt("#3A6FB4"))
    t.box("lato", (4.6, 2.4, 4.6), (7.4, 5, 0.6), burnt("#B98C5C"), turn=(12, 8, 6, (8, 4, 5)))
    t.box("foglio_a", (9.6, 3, 5), (3.4, 3.2, 2.6), mottled("#E9E0CC", "#C9BEA4", "#5A4E44", often=34), turn=(18, 30, 12, (11, 4, 6))), t.box("foglio_b", (3.2, 4.4, 9), (3, 2.6, 2.8), mottled("#F0C93A", "#B9942A", "#3A322C", often=34), turn=(-14, 20, 8, (4.6, 5.6, 10)))
    return t


@thing("in_braccio")
def pacco_anonimo():
    """Brown paper and string: it says nothing, and that is what is wrong with it."""
    t = Thing("pacco_anonimo", 3728, 64)
    t.box("pacco", (3, 1.6, 4.4), (10, 7, 7.2), lambda side, i, j, w, h: shade(hexc("#A47C50"), SIDES.get(side, 1.0) * (0.9 if (i * 5 + j * 3) % 17 == 0 else 1.04 if (i + j) % 4 == 0 else 1.0)))
    t.box("spago_a", (7.6, 1.5, 4.3), (0.8, 7.2, 7.4), plain("#E4D8BC")), t.box("spago_b", (2.9, 1.5, 7.6), (10.2, 7.2, 0.8), plain("#DACDAE"))
    t.box("nodo", (7.1, 8.7, 7.1), (1.8, 0.8, 1.8), plain("#E4D8BC")), t.box("cappio_a", (5.4, 8.9, 7.6), (2, 0.5, 0.7), plain("#E4D8BC"), turn=(0, 24, 14, (7, 9, 8))), t.box("cappio_b", (8.6, 8.9, 7.6), (2, 0.5, 0.7), plain("#E4D8BC"), turn=(0, -24, -14, (9, 9, 8)))
    return t


if __name__ == "__main__":
    names = sys.argv[1:] or list(MADE)
    mcp = Mcp()
    try:
        os.makedirs(os.path.join(ROOT, "art", "blockbench", "oggetti"), exist_ok=True)
        for name in names:
            make, held = MADE[name]
            t = make()
            t.name = name + "_in_mano"
            t.carry(mcp, "oggetti")
            t.img.save(into_the_mod(name, held))
        print(len(names), "things through the MCP")
    finally:
        mcp.close()
