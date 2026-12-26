#!/usr/bin/env python3
"""
What who has a licence holds (phase 29 [AR-2, AR-7]): the gun with two barrels, shut, open and loaded one barrel at a time, the carbine and the pistol for paper targets with their magazine in and out, the cases they travel in, the magazine, the
two boxes, an empty shell. Shapes of ours, with wood, a coral red ring and an olive branch where a maker would put a name: no make, no model, nothing measured. Boxes painted here, made into projects, checked and exported by the Blockbench MCP.

    python -X utf8 -P -E tools/gen_armi.py [name...]

Everything looks north with its mouth, in half sixteenths (unit 0.5): the middle of the hand is at (16, 16, 16). Icons are those of tools/gen_item_textures.py.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ROOT, Mcp  # noqa: E402
import facce  # noqa: E402
from entita_bb import hexc, mix, plain, shade  # noqa: E402
from oggetto_bb import Thing  # noqa: E402

ASSETS = os.path.join(ROOT, "src", "features", "armi", "main", "resources", "assets", "trapani_mafia")
MADE = {}
STEEL, BLUED, SILVER, WALNUT, CORAL, BLACK, RUBBER, BRASS = hexc("#5A6168"), hexc("#2B3037"), hexc("#B9BDBF"), hexc("#5C3A23"), hexc("#C8493C"), hexc("#1E2023"), hexc("#8E3A2A"), hexc("#D8B04E")


def model(function):
    MADE[function.__name__] = function
    return function


# ---------------------------------------------------------------- painters

def dice(i, j, salt):
    return (i * 73 + j * 151 + salt * 97 + (i * j) % 7 * 13) % 101


def tube(colour, hole=True):
    """Something round: light along its top, dark below; the hole at its mouth."""
    def paint(side, i, j, w, h):
        if side in ("front", "back"):
            r = math.hypot(i - (w - 1) / 2, j - (h - 1) / 2)
            return shade(BLACK, 0.7) if hole and side == "front" and r < 0.6 * (w / 3) else shade(colour, 1.25)
        if side == "up":
            return shade(colour, 1.55 if abs(i - (w - 1) / 2) < 0.6 else 1.2)
        if side == "down":
            return shade(colour, 0.7)
        return shade(colour, 1.18 - 0.42 * j / max(1, h - 1))
    return paint


def wood(colour=WALNUT, salt=0, oil=1.0):
    """Walnut: veins along it, darker where the hand has been."""
    def paint(side, i, j, w, h):
        a, b = (i, j) if side in ("right", "left") else (j, i)
        vein = math.sin(b * 1.05 + salt + 1.6 * math.sin(a * 0.07 + salt)) * 0.55 + math.sin(b * 0.43 + a * 0.05 + salt * 2) * 0.45
        c = mix(shade(colour, 0.74), shade(colour, 1.3), 0.5 + 0.5 * vein)
        return shade(c, oil * {"up": 1.14, "down": 0.74, "front": 0.96, "back": 0.9}.get(side, 1.04 - 0.16 * j / max(1, h - 1)))
    return paint


def checkered(colour=WALNUT, edge=1, salt=0):
    """Where it is held: small diamonds cut in the wood, inside a frame that is left smooth."""
    smooth = wood(colour, salt)

    def paint(side, i, j, w, h):
        if side not in ("right", "left") or i < edge or i >= w - edge or j < edge or j >= h - edge:
            return smooth(side, i, j, w, h)
        return shade(colour, 0.62 if (i + j) % 2 else 0.94)
    return paint


def engraved(colour=SILVER, salt=0):
    """Bright steel with an olive branch cut in it: a thin frame, the stem, its leaves in pairs, an olive here and there. To be painted dense."""
    def paint(side, i, j, w, h):
        base = shade(colour, {"up": 1.08, "down": 0.72, "front": 0.8, "back": 0.86}.get(side, 1.04 - 0.16 * j / max(1, h - 1)))
        if side not in ("right", "left"):
            return base
        if (i in (2, w - 3) and 2 <= j <= h - 3) or (j in (2, h - 3) and 2 <= i <= w - 3):
            return shade(colour, 0.74)
        u = i if side == "left" else w - 1 - i  # it grows towards the hand on both sides
        stem = h * 0.5 + 2.2 * math.sin(u * 0.26 + salt)
        if not 4 <= u <= w - 5:
            return base
        if abs(j - stem) < 0.55:
            return shade(colour, 0.5)
        k = u % 6
        for sign in (-1, 1):
            y = (j - stem) * sign - (1.2 + 0.75 * k)
            if k <= 3 and abs(y) < (1.25, 1.1, 0.85, 0.5)[k] and 4 <= j <= h - 5:
                return shade(colour, 0.58 if sign > 0 else 0.68)
        if math.hypot((u % 12) - 10, (j - stem) - 3.4) < 1.15 and j <= h - 5:
            return shade(BRASS, 0.92)
        return base
    return paint


def layers(*colours):
    """Sheets of coloured wood glued one on the other, as the stocks of who shoots at paper are."""
    cs = [hexc(c) for c in colours]

    def paint(side, i, j, w, h):
        k = j if side in ("right", "left", "front", "back") else 0 if side == "up" else h - 1
        c = cs[k % len(cs)]
        return shade(c, {"up": 1.12, "down": 0.74}.get(side, 1.0) * (0.93 if dice(i, j, 5) < 16 else 1.0))
    return paint


def stippled(colour=WALNUT):
    """The grip of a pistol for targets: rough all over, so that the hand stays where it is."""
    return lambda side, i, j, w, h: shade(colour, {"up": 1.12, "down": 0.7}.get(side, 1.0) * (0.68 if dice(i, j, 11) < 34 else 1.12 if dice(i, j, 12) < 14 else 0.92))


def flat(colour, **more):
    return plain("#%02X%02X%02X" % tuple(colour), **more)


# ---------------------------------------------------------------- the gun with two barrels

HINGE = (16, 12.6, 18)


def two_barrels(name, open_=False, shells=0, old=False):
    """Side by side, a straight walnut stock, a bright action with an olive branch. Open, the barrels hang from their hinge and one sees into them; {@code shells} is how many are in. {@code old}: that of the grandfather, brown barrels,
    a dull action, pale wood where the hand has been, a leather cheek sewn by hand, a small brass plate without a name."""
    t = Thing(name, 2951 if old else 2901, 256, unit=0.5)
    WALNUT, BLUED, SILVER = (hexc("#7A5232"), hexc("#46382F"), hexc("#94917F")) if old else (globals()["WALNUT"], globals()["BLUED"], globals()["SILVER"])
    down = (-30, 0, 0, HINGE) if open_ else None

    def breech(paint):
        def show(side, i, j, w, h):
            if side == "back" and open_:
                return shade(BLACK, 0.6) if 0 < i < w - 1 and 0 < j < h - 1 else shade(BLUED, 1.4)
            return paint(side, i, j, w, h)
        return show
    blued = tube(BLUED)
    t.box("canna_destra", (16.15, 16.2, -30), (3, 3, 48), breech(blued), down), t.box("canna_sinistra", (12.85, 16.2, -30), (3, 3, 48), breech(blued), down)
    t.box("bindella", (15.4, 18.9, -30), (1.2, 0.8, 48), lambda side, i, j, w, h: shade(BLUED, 1.0 if (i + j) % 2 else 1.5) if side == "up" else shade(BLUED, 0.9), down)
    t.box("bindella_sotto", (15.5, 16.0, -30), (1, 0.7, 34), flat(BLUED), down)
    t.box("mirino", (15.55, 19.6, -29.4), (0.9, 0.9, 0.9), flat(BRASS), down)
    t.box("asta", (13.2, 12.6, 1), (5.6, 3.9, 16.6), checkered(WALNUT, 3, 3), down, dense=2), t.box("asta_punta", (13.8, 13.2, -2), (4.4, 3.2, 3), wood(WALNUT, 4), down, dense=2)
    if open_:
        for k in range(shells):
            x = 16.55 if k == 0 else 13.25
            t.box("colpo_%d" % k, (x, 16.6, 16.4), (2.2, 2.2, 2.5), lambda side, i, j, w, h: (shade(SILVER, 0.7) if i == j == 1 else BRASS) if side == "back" else shade(BRASS, 1.0 if side != "down" else 0.7), down)
    t.box("bascula", (13.0, 11.6, 18), (6, 7.2 if not open_ else 5.4, 9.4), engraved(SILVER), dense=3)
    if open_:  # the standing breech, with the two pins
        t.box("culatta", (13.0, 17, 24), (6, 1.9, 3.4), lambda side, i, j, w, h: shade(SILVER, 0.6) if side == "front" and i in (1, 4) else shade(SILVER, {"up": 1.08}.get(side, 0.95)))
    t.box("chiave", (15.4, 18.5, 22), (1.2, 0.7, 7), flat(STEEL), (0, 24 if open_ else 0, 0, (16, 19, 23)))
    t.box("codetta", (15.0, 17.0, 27), (2, 0.7, 5), flat(SILVER), (9, 0, 0, (16, 16, 27)))
    for k, z in enumerate((21.4, 24.2)):
        t.box("grilletto_%d" % k, (15.7, 8.6, z), (0.7, 3.2, 0.9), flat(SILVER), (-14, 0, 0, (16, 11.8, z)))
    t.box("ponticello", (15.4, 7.2, 19.6), (1.2, 0.8, 11), flat(BLUED)), t.box("ponticello_davanti", (15.4, 7.9, 19.6), (1.2, 3.8, 0.8), flat(BLUED)), t.box("ponticello_dietro", (15.4, 7.6, 29.4), (1.2, 2.6, 0.9), flat(BLUED), (-30, 0, 0, (16, 8, 30)))
    # the stock: thin where the hand goes round it, then deeper and deeper, the comb a little lower than the barrels
    t.box("pugno", (14.0, 10.6, 26.8), (4, 6.2, 9.6), checkered(WALNUT, 2, 7), (9, 0, 0, (16, 16, 27)), dense=2)
    t.box("dorso", (13.9, 9.4, 34.4), (4.2, 5.6, 23), wood(WALNUT, 9), (7, 0, 0, (16, 15, 34)), dense=2)
    t.box("pancia", (13.8, 6.4, 35.4), (4.4, 5.2, 22), wood(WALNUT, 13, 0.96), (14, 0, 0, (16, 11, 35)), dense=2)
    t.box("pancia_fondo", (13.85, 1.7, 46.4), (4.3, 4.6, 11.2), wood(WALNUT, 17, 0.92), (6, 0, 0, (16, 4, 46)), dense=2)
    if old:
        leather = hexc("#8A5A34")
        t.box("guancia_cuoio", (13.55, 7.4, 41), (4.9, 6.2, 11), lambda side, i, j, w, h: hexc("#E2D2AE") if side in ("right", "left") and i in (0, w - 1) and j % 2 == 0 else shade(leather, 0.9 + 0.2 * (dice(i, j, 21) % 5) / 5), (7, 0, 0, (16, 15, 34)), dense=2)
        t.box("targhetta", (18.05, 4.4, 50), (0.3, 1.8, 3.4), flat(BRASS), (6, 0, 0, (16, 4, 46)))
        for k, (y, z) in enumerate(((13.9, -6), (4.2, 48))):
            t.box("anello_%d" % k, (15.5, y - 2.4, z), (1, 1.8, 1), flat(BRASS), down if k == 0 else None)
    t.box("calciolo", (13.7, -0.4, 57.2), (4.6, 13.2, 1.8), lambda side, i, j, w, h: shade(hexc("#4A3524") if old else RUBBER, 0.6 if side in ("right", "left") and i == 0 else 1.0 if side != "down" else 0.7), (4, 0, 0, (16, 6, 57)))
    return t


@model
def fucile_caccia_in_mano():
    return two_barrels("fucile_caccia_in_mano")


@model
def fucile_caccia_aperto():
    return two_barrels("fucile_caccia_aperto", True)


@model
def fucile_caccia_uno():
    return two_barrels("fucile_caccia_uno", True, 1)


@model
def fucile_caccia_due():
    return two_barrels("fucile_caccia_due", True, 2)


@model
def fucile_nonno_in_mano():
    return two_barrels("fucile_nonno_in_mano", old=True)


@model
def fucile_nonno_aperto():
    return two_barrels("fucile_nonno_aperto", True, old=True)


@model
def fucile_nonno_uno():
    return two_barrels("fucile_nonno_uno", True, 1, old=True)


@model
def fucile_nonno_due():
    return two_barrels("fucile_nonno_due", True, 2, old=True)


# ---------------------------------------------------------------- the carbine

def carbine(name, magazine=True):
    """For paper, fifty steps away: a heavy barrel with a coral red weight at its end, a glass over it, a stock of coloured sheets of wood with a hole for the thumb, a hook under the arm."""
    t = Thing(name, 2902, 256, unit=0.5)
    sheets = layers("#3E6C94", "#3E6C94", "#C9A876", "#8C9BA6", "#8C9BA6", "#C9A876")
    t.box("canna", (14.7, 16.4, -30), (2.6, 2.6, 40), tube(BLUED)), t.box("peso", (14.1, 15.8, -31), (3.8, 3.8, 5), tube(CORAL)), t.box("peso_dietro", (14.4, 16.1, -26), (3.2, 3.2, 1.2), tube(STEEL, False))
    t.box("azione", (14.1, 15.8, 9), (3.8, 4.2, 16), lambda side, i, j, w, h: shade(SILVER, 0.5) if side == "right" and 3 < i < 10 and 1 <= j <= 2 else shade(STEEL, {"up": 1.3, "down": 0.7}.get(side, 1.05)))
    t.box("manetta", (17.8, 17.2, 20), (3.2, 1.1, 1.1), tube(SILVER, False)), t.box("pomello", (20.4, 16.5, 19.3), (2.2, 2.4, 2.4), flat(BLACK, up=1.8))
    t.box("tubo", (14.7, 22.4, 3), (2.6, 2.6, 21), tube(BLACK, False)), t.box("campana", (13.9, 21.6, -4), (4.2, 4.2, 7), lambda side, i, j, w, h: hexc("#6FA8D8") if side == "front" and 0 < i < w - 1 and 0 < j < h - 1 else tube(BLACK, False)(side, i, j, w, h))
    t.box("oculare", (14.1, 21.8, 23.4), (3.8, 3.8, 5), lambda side, i, j, w, h: hexc("#486C8C") if side == "back" and 0 < i < w - 1 and 0 < j < h - 1 else tube(BLACK, False)(side, i, j, w, h))
    t.box("torretta", (15.1, 24.8, 11), (1.8, 1.5, 1.8), flat(BLACK, up=2.0))
    for k, z in enumerate((6.4, 19)):
        t.box("anello_%d" % k, (15, 19.8, z), (2, 3, 1.8), flat(STEEL))
    t.box("davanti", (13.3, 9.8, -9), (5.4, 6.4, 25), sheets), t.box("mezzo", (13.5, 9.8, 16), (5, 6.4, 11), sheets)
    t.box("guida", (15.2, 9.2, -9), (1.6, 0.7, 18), flat(BLACK, up=1.4)), t.box("fermamano", (14.3, 7.6, -5), (3.4, 1.8, 4), flat(CORAL))
    t.box("impugnatura", (13.9, 1.2, 25), (4.2, 11, 6), stippled(hexc("#6E4A2E")), (-16, 0, 0, (16, 11, 28)), dense=2)
    t.box("traversa", (14.1, 13.4, 26.8), (3.8, 3.4, 13), sheets), t.box("calcio", (13.8, 5.6, 38), (4.4, 11.2, 13), sheets), t.box("sotto", (14.1, 6.0, 33), (3.8, 2.6, 6), sheets, (18, 0, 0, (16, 7, 38)))
    t.box("guancia", (13.4, 18.6, 34), (5.2, 2.4, 12), flat(BLACK, up=1.7))
    for k, z in enumerate((36.4, 42.4)):
        t.box("perno_%d" % k, (15.3, 16.6, z), (1.4, 2.2, 1.4), flat(SILVER))
    t.box("asta_calciolo", (15, 9.4, 50.6), (2, 2, 3), flat(SILVER)), t.box("calciolo", (14.1, 4, 53), (3.8, 14, 1.6), flat(BLACK, up=1.5)), t.box("gancio", (14.6, 3.0, 54.4), (2.8, 1.3, 7), flat(SILVER)), t.box("gancio_punta", (14.6, 0.6, 60), (2.8, 2.6, 1.3), flat(SILVER))
    t.box("ponticello", (15.3, 5.8, 18.6), (1.4, 0.8, 8), flat(BLACK, up=1.6)), t.box("ponticello_davanti", (15.3, 6.4, 18.6), (1.4, 3.5, 0.8), flat(BLACK, up=1.6)), t.box("grilletto", (15.6, 6.9, 22.4), (0.8, 3, 0.8), flat(CORAL), (-10, 0, 0, (16, 9.8, 22.4)))
    if magazine:
        t.box("caricatore", (14.9, 6.4, 11.4), (2.2, 3.6, 5.6), flat(BLACK, up=1.4)), t.box("fondello", (14.6, 5.8, 11), (2.8, 0.8, 6.4), flat(CORAL))
    return t


@model
def carabina_tiro_in_mano():
    return carbine("carabina_tiro_in_mano")


@model
def carabina_tiro_vuota():
    return carbine("carabina_tiro_vuota", False)


# ---------------------------------------------------------------- the pistol

def pistol(name, magazine=True):
    """For paper, from the line of the short lanes: a long sight line, a coral red weight under the barrel, a walnut grip cut round the hand with a shelf under it. One sees at once that it is for a sport."""
    t = Thing(name, 2903, 128, unit=0.5)
    t.box("canna", (14.8, 16.6, 1), (2.4, 3.2, 14), lambda side, i, j, w, h: shade(BLACK, 0.5) if side == "front" and i == 1 and j == 1 else tube(BLUED, False)(side, i, j, w, h))
    t.box("culatta", (14.4, 16.4, 15), (3.2, 3.6, 10), lambda side, i, j, w, h: shade(STEEL, 0.6) if side in ("right", "left") and i < 4 and i % 2 == 0 else shade(BLUED, {"up": 1.5, "down": 0.8}.get(side, 1.15)))
    t.box("bindella", (15.3, 19.8, 1), (1.4, 0.6, 22), lambda side, i, j, w, h: shade(BLUED, 1.4 if j % 2 else 1.0) if side == "up" else shade(BLUED, 0.9))
    t.box("mirino", (15.6, 20.3, 1.4), (0.8, 1.4, 1.2), flat(BLACK, up=2.2)), t.box("tacca_a", (14.6, 20.3, 22.6), (1.1, 1.5, 1.2), flat(BLACK, up=1.8)), t.box("tacca_b", (16.3, 20.3, 22.6), (1.1, 1.5, 1.2), flat(BLACK, up=1.8))
    t.box("contrappeso", (14.9, 14.0, 1.6), (2.2, 2.7, 10), flat(CORAL)), t.box("fusto", (14.6, 13.6, 11.6), (2.8, 2.9, 13), flat(STEEL, up=1.3))
    t.box("ponticello", (15.3, 9.8, 13), (1.4, 0.8, 6.6), flat(STEEL)), t.box("ponticello_davanti", (15.3, 10.4, 13), (1.4, 3.4, 0.8), flat(STEEL)), t.box("grilletto", (15.6, 10.8, 16.2), (0.8, 3, 0.8), flat(SILVER), (-12, 0, 0, (16, 13.6, 16.2)))
    about = (-17, 0, 0, (16, 14, 22))
    t.box("impugnatura", (13.4, 1.8, 18.8), (5.2, 13, 7), stippled(), about, dense=2), t.box("pollice", (12.2, 10.2, 16.6), (2, 3.6, 9), wood(WALNUT, 5), about, dense=2), t.box("mensola", (12.4, 0.2, 17.2), (7.2, 2, 11), wood(WALNUT, 8), about, dense=2), t.box("dorso", (13.8, 12.6, 25), (4.4, 2.8, 2.4), wood(WALNUT, 2), about, dense=2)
    if magazine:
        t.box("caricatore", (14.8, -1.2, 20), (2.4, 1.6, 5), flat(CORAL), about)
    return t


@model
def pistola_tiro_in_mano():
    return pistol("pistola_tiro_in_mano")


@model
def pistola_tiro_vuota():
    return pistol("pistola_tiro_vuota", False)


# ---------------------------------------------------------------- the cases

def case(name, long, high, thick, seed):
    """A hard case: ribs, two latches with a click each, a label with the name of who it belongs to, a handle."""
    t = Thing(name, seed, 256, unit=0.5)
    shell, rib = hexc("#34393F"), hexc("#272B30")
    z0, y0, x0 = 16 - long / 2, 16 - high, 16 - thick / 2

    def body(side, i, j, w, h):
        if side in ("right", "left"):
            if j in (0, h - 1) or i in (0, w - 1):
                return shade(shell, 1.18)
            if abs(i - w / 2) < 5 and h // 2 - 2 <= j <= h // 2 + 1:
                return hexc("#E9E2CF") if j < h // 2 + 1 else hexc("#A9A08A")
            return shade(rib, 1.0) if i % 9 in (0, 1) else shell
        return shade(shell, {"up": 1.2, "down": 0.7}.get(side, 0.95))
    t.box("guscio", (x0, y0, z0), (thick, high, long), body)
    t.box("costa", (x0 - 0.4, y0 + high / 2 - 0.5, z0 - 0.4), (thick + 0.8, 1, long + 0.8), flat(rib, up=1.5))
    for k, z in enumerate((16 - long * 0.27, 16 + long * 0.27 - 3)):
        t.box("scatto_%d" % k, (x0 + thick / 2 - 1.6, 15.4, z), (3.2, 1.6, 3), flat(SILVER)), t.box("gancio_%d" % k, (x0 + thick / 2 - 1, 16.8, z + 0.6), (2, 0.5, 1.8), flat(BRASS))
    for k, z in enumerate((10.6, 20)):
        t.box("attacco_%d" % k, (15.2, 16, z), (1.6, 2.4, 1.4), flat(BLACK, up=1.8))
    t.box("manico", (14.9, 18, 10.6), (2.2, 1.5, 10.8), flat(BLACK, up=1.9))
    return t


@model
def custodia_lunga():
    return case("custodia_lunga", 90, 20, 8, 2904)


@model
def custodia_corta():
    return case("custodia_corta", 40, 22, 9, 2905)


# ---------------------------------------------------------------- what goes in it

@model
def caricatore_tiro_in_mano():
    """The magazine: a flat black box a little bent, slots on the side through which one counts, the coral red foot."""
    t = Thing("caricatore_tiro_in_mano", 2906, 64, unit=0.5)
    t.box("corpo", (14, 8, 12), (4, 14, 8), lambda side, i, j, w, h: BRASS if side in ("right", "left") and i == w // 2 and j >= 3 and j % 3 == 0 else shade(BLACK, {"up": 1.6, "down": 0.8}.get(side, 1.25)), (8, 0, 0, (16, 8, 16)))
    t.box("fondello", (13.4, 6.4, 11), (5.2, 1.8, 10), flat(CORAL)), t.box("colpo", (15.2, 21.6, 13), (1.6, 1.4, 5), flat(BRASS), (8, 0, 0, (16, 8, 16)))
    return t


def box_of(name, seed, base, band, word, w, h, d):
    """A small box of card with a band and a word printed on it, the lid that tucks in."""
    t = Thing(name, seed, 128, unit=0.5)
    font = {"T": ("111", "010", "010", "010", "010"), "I": ("1", "1", "1", "1", "1"), "R": ("110", "101", "110", "101", "101"), "O": ("111", "101", "101", "101", "111"), "C": ("111", "100", "100", "100", "111"), "A": ("010", "101", "111", "101", "101"), "2": ("110", "001", "010", "100", "111"), "5": ("111", "100", "110", "001", "110"), "1": ("01", "11", "01", "01", "01"), "0": ("111", "101", "101", "101", "111")}
    card, stripe, ink = hexc(base), hexc(band), hexc("#F6F0DE")

    def paint(side, i, j, cw, ch):
        c = shade(card, {"up": 1.08, "down": 0.74}.get(side, 1.0) * (0.95 if dice(i, j, 3) < 12 else 1))
        if side in ("front", "back"):
            if ch * 0.32 <= j < ch * 0.82:
                c = stripe
                x = 2
                for letter in word:
                    glyph = font[letter]
                    u, v = (i if side == "front" else i) - x, j - int(ch * 0.32) - 1
                    if 0 <= u < len(glyph[0]) and 0 <= v < 5 and glyph[v][u] == "1":
                        return ink
                    x += len(glyph[0]) + 1
        elif side in ("right", "left") and ch * 0.32 <= j < ch * 0.82:
            c = shade(stripe, 0.9)
        if side == "up" and j in (0, ch - 1):
            c = shade(c, 0.8)
        return c
    t.box("scatola", (16 - w / 2, 10, 16 - d / 2), (w, h, d), paint)
    t.box("linguetta", (14, 10 + h - 0.2, 16 - d / 2 - 0.2), (4, 0.3, 2), flat(shade(card, 0.86)))
    t.box("sigillo", (15, 10 + h * 0.86, 16 - d / 2 - 0.25), (2, 1.6, 0.3), flat(hexc("#E8E0C8")))
    return t


@model
def scatola_tiro_in_mano():
    return box_of("scatola_tiro_in_mano", 2907, "#D9CDB0", "#3E6C94", "TIRO", 20, 10, 12)


@model
def scatola_caccia_in_mano():
    return box_of("scatola_caccia_in_mano", 2908, "#C9A876", "#4E7A3E", "CACCIA", 24, 15, 13)


@model
def bossolo_in_mano():
    """An empty shell picked up from the grass: a red paper tube with its mouth open, the brass foot."""
    t = Thing("bossolo_in_mano", 2909, 32, unit=0.5)
    red = hexc("#B8392E")
    t.box("tubo", (14, 12, 14), (4, 9, 4), lambda side, i, j, w, h: shade(BLACK, 1.2) if side == "up" and 0 < i < w - 1 and 0 < j < h - 1 else shade(red, 1.15 if side == "up" else 0.96 + 0.1 * (i == 1)))
    t.box("fondo", (13.7, 9.6, 13.7), (4.6, 2.6, 4.6), flat(BRASS))
    t.box("centro", (15.2, 9.35, 15.2), (1.6, 0.5, 1.6), flat(SILVER, down=0.8))
    return t


# ---------------------------------------------------------------- how it is held

def held(third, first, gui=None, ground=0.5):
    r, m, s = third
    fr, fm, fs = first
    out = {"thirdperson_righthand": (r, m, s), "thirdperson_lefthand": (r, m, s), "firstperson_righthand": (fr, fm, fs), "firstperson_lefthand": (fr, fm, fs), "ground": ((0, 90, 0), (0, 2, 0), ground), "fixed": ((0, 90, 0), (0, 0, 0), ground * 1.1), "gui": gui or ((20, -35, 0), (0, 0, 0), 0.6)}
    return {k: {"rotation": list(a), "translation": list(b), "scale": [c] * 3} for k, (a, b, c) in out.items()}


# with the arm along the side the mouth looks at the ground, with both arms up it looks where the eyes look
LONG_THIRD, SHORT_THIRD = ((-9, -17, 0), (0.6, 1.4, -3.0), 0.82), ((-6, -8, 0), (0.2, 1.8, -1.8), 0.7)
HELD = {
    "fucile_caccia": held(LONG_THIRD, ((6, 12, 0), (0.6, 4.4, -4.6), 0.86)),
    "fucile_nonno": held(LONG_THIRD, ((6, 12, 0), (0.6, 4.4, -4.6), 0.86)),
    "carabina_tiro": held(LONG_THIRD, ((6, 12, 0), (0.6, 4.2, -4.6), 0.8)),
    "pistola_tiro": held(SHORT_THIRD, ((4, 8, 0), (-0.6, 4.2, -2.4), 0.86)),
    "custodia_lunga": held(((90, 0, 0), (0, -2.6, -2), 0.62), ((0, 10, 0), (2.4, -2.6, -2.2), 0.72)),
    "custodia_corta": held(((90, 0, 0), (0, -2.6, -2), 0.6), ((0, 14, 0), (2.0, -1.8, -2.2), 0.8)),
}
# taking aim: the line of the sights before the eye
AIM = {"fucile_caccia": ((0, 0, 0), (-8.96, 6.0, -7.6), 0.86), "fucile_nonno": ((0, 0, 0), (-8.96, 6.0, -7.6), 0.86), "pistola_tiro": ((0, 0, 0), (-8.96, 6.0, -7.0), 0.86)}
SMALL = held(((0, 0, 0), (0, 3, 1), 0.5), ((4, 158, 8), (1.1, 3.2, 1.1), 0.62))


def family(name):
    for f in ("fucile_caccia", "fucile_nonno", "carabina_tiro", "pistola_tiro"):
        if name.startswith(f):
            return f
    return name


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


@model
def piattello():
    """A clay (phase 29 [AR-15]): a shallow dome, orange above and black below, larger than a real one so that one sees it against the sky."""
    t = Thing("piattello", 2991, 64)
    orange, black = hexc("#F07A28"), hexc("#26262A")

    def dome(side, i, j, w, h):
        if side == "up":
            r = math.hypot(i - (w - 1) / 2, j - (h - 1) / 2) / (w / 2)
            return shade(orange, 1.2 if r < 0.35 else 0.8 if 0.52 < r < 0.62 else 1.0)
        return shade(black, 0.8) if side == "down" else shade(orange, 0.82)
    for k, (a, y, high) in enumerate(((7.6, 6.4, 0.9), (6.2, 7.3, 0.9), (4.4, 8.2, 0.7))):
        b = a * 0.62
        t.box("lungo_%d" % k, (8 - a, y, 8 - b), (2 * a, high, 2 * b), dome)
        t.box("largo_%d" % k, (8 - b, y - 0.01, 8 - a), (2 * b, high, 2 * a), dome)
    t.box("orlo", (8 - 6.6, 6.0, 8 - 6.6), (13.2, 0.4, 13.2), plain("#26262A"))
    return t


def into_the_mod(name):
    with open(os.path.join(ROOT, "art", "blockbench", "export", "item", name + ".json"), encoding="utf-8") as f:
        m = json.load(f)
    texture = "trapani_mafia:item/" + name
    out = {"format_version": m.get("format_version", "26.3"), "parent": "minecraft:block/block", "credit": "Trapani Mafia Mod, made with Blockbench (art/blockbench/armi/" + name + ".bbmodel)"}
    if "texture_size" in m:
        out["texture_size"] = m["texture_size"]
    out["textures"] = {**{key: texture for key in m.get("textures", {})}, "particle": texture}
    facce.separa(m)  # no two drawings on the same plane
    out["elements"], out["display"] = m["elements"], HELD.get(family(name), SMALL)
    write(os.path.join(ASSETS, "models", "item", name + ".json"), out)


def one(name):
    return {"type": "minecraft:model", "model": "trapani_mafia:item/" + name}


def choices():
    """The definitions: the icon in the windows, the case when it is in its case, the open one while it is being loaded, the one of who takes aim."""
    for gun, case_, states in (("fucile_caccia", "custodia_lunga", {2: "fucile_caccia_aperto", 3: "fucile_caccia_uno", 4: "fucile_caccia_due"}), ("fucile_nonno", "custodia_lunga", {2: "fucile_nonno_aperto", 3: "fucile_nonno_uno", 4: "fucile_nonno_due"}), ("carabina_tiro", "custodia_lunga", {5: "carabina_tiro_vuota"}), ("pistola_tiro", "custodia_corta", {5: "pistola_tiro_vuota"})):
        ready = one(gun + "_in_mano")
        if gun in AIM:
            r, m, s = AIM[gun]
            aim = {"rotation": list(r), "translation": list(m), "scale": [s] * 3}
            write(os.path.join(ASSETS, "models", "item", gun + "_mira.json"), {"parent": "trapani_mafia:item/" + gun + "_in_mano", "display": {"firstperson_righthand": aim, "firstperson_lefthand": aim}})
            ready = {"type": "minecraft:condition", "property": "minecraft:using_item", "on_true": one(gun + "_mira"), "on_false": ready}
        look = {"type": "minecraft:select", "property": "minecraft:component", "component": "trapani_mafia:arma_aspetto"}
        write(os.path.join(ASSETS, "items", gun + ".json"), {"model": {"type": "minecraft:select", "property": "minecraft:display_context", "cases": [
            {"when": ["gui", "on_shelf"], "model": {**look, "cases": [{"when": 1, "model": one(case_ + "_icona")}], "fallback": one(gun)}}],
            "fallback": {**look, "cases": [{"when": 1, "model": one(case_)}] + [{"when": k, "model": one(v)} for k, v in states.items()], "fallback": ready}}})
    write(os.path.join(ASSETS, "items", "piattello.json"), {"model": one("piattello")})
    for name in ("caricatore_tiro", "scatola_tiro", "scatola_caccia", "bossolo"):
        write(os.path.join(ASSETS, "items", name + ".json"), {"model": {"type": "minecraft:select", "property": "minecraft:display_context", "cases": [{"when": ["gui", "on_shelf"], "model": one(name)}], "fallback": one(name + "_in_mano")}})


def main():
    names = sys.argv[1:] or list(MADE)
    os.makedirs(os.path.join(ASSETS, "textures", "item"), exist_ok=True)
    mcp = Mcp() if names != ["prese"] else None
    try:
        for name in names if mcp else ():
            t = MADE[name]()
            t.carry(mcp, "armi")
            t.img.save(os.path.join(ASSETS, "textures", "item", name + ".png"))
    finally:
        if mcp:
            mcp.close()
    for name in MADE:
        if os.path.exists(os.path.join(ROOT, "art", "blockbench", "export", "item", name + ".json")):
            into_the_mod(name)
    choices()
    print(len(names), "through the MCP")


if __name__ == "__main__":
    main()
