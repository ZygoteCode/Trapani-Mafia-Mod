#!/usr/bin/env python3
"""
The ships of the harbour, made in Blockbench through its MCP: a cruise ship, the ferry for the islands, the hydrofoil; and what flies over it from the airport of Birgi,
an airliner and a fighter. All of them are invented: no name of a company, no livery of a real one. Writes the projects in art/blockbench/navi, the textures with those of the lamps beside them, and NaviMesh.java.

    python -P -E tools/gen_navi.py [sheet.png] [name...]

What is near is drawn with the hulls of free faces of tools/mezzi_acqua.py, that take from here the decks and what stands on them (the f of these functions).

They look north (-z), the water is at y = 0; a pixel is a quarter of a block for the two large ones and an eighth for the hydrofoil (SCALES, the same as in
world/live/mare/Nave). What shines in the evening is painted with 254 in the fourth number, as for the vehicles.
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import Figure, hexc, mix, plain, shade  # noqa: E402

WORLD = os.path.join(ROOT, "src", "features", "world", "client")
OUT = os.path.join(WORLD, "resources", "assets", "trapani_mafia", "textures", "entity", "nave")
MESH = os.path.join(WORLD, "java", "it", "trapanimafia", "world", "client", "mare", "NaviMesh.java")
DOC = "The geometry of the ships, as the Blockbench MCP exports it from art/blockbench/navi. Written by tools/gen_navi.py: do not change it by hand."
SCALES = {"crociera": 4, "traghetto": 4, "aliscafo": 2, "aereo": 4, "caccia": 4, "peschereccio": 2, "chiatta": 2}
DOOR = 18  # where along the cruise ship its door is, in its pixels (Nave.CROCIERA.door)

WHITE, SNOW, GREY, DARK, GLASS = (236, 238, 238), (246, 247, 246), (168, 174, 180), (52, 57, 64), (58, 78, 96)
TEAK, DECK, STEEL = (176, 138, 96), (70, 112, 98), (196, 202, 206)
LAMP, RED, GREEN = (255, 246, 214, 254), (214, 44, 36, 254), (46, 196, 92, 254)
LIT = (255, 226, 158, 253)  # a window with the light on: by day it is glass like the others (day), and shines in the picture of the lamps (lit)
ORANGE = (226, 104, 36)


def dice(*key):
    return random.Random(hash(key) & 0xFFFFFFFF).random()


def noise(a, b, c=0):
    """The same chance for the same place, whatever the run."""
    v = math.sin(a * 127.1 + b * 311.7 + c * 74.7) * 43758.5453
    return v - math.floor(v)


def panel_bones(f, parent, name, points, y0):
    """The bones of the plates of a bow: from a point {z, half the width} to the next, on both sides. Gives back (bone, length of the plate)."""
    out = []
    for n, ((za, xa), (zb, xb)) in enumerate(zip(points, points[1:])):
        long_, turn = math.hypot(za - zb, xa - xb), math.degrees(math.atan2(xa - xb, za - zb))
        bone = "%s_%d" % (name, n)
        f.bone("right_" + bone, (xa, y0, za), parent, (0, round(turn, 3), 0))
        f.bone("left_" + bone, (-xa, y0, za), parent, (0, round(-turn, 3), 0))
        out.append((bone, xa, za, max(1, round(long_ + 0.45))))
    return out


def bow(f, parent, name, points, y0, high, paint, thick=1):
    """The plates of a bow; paint(far, y, z) has how far along the bow from its beginning, the height, and about where along the ship."""
    gone = 0
    for bone, x, z, long_ in panel_bones(f, parent, name, points, y0):
        start = gone

        def face(side, i, j, w, h, start=start, long_=long_, z=z):
            if side in ("right", "left"):
                return paint(start + i + 0.5, y0 + h - j - 0.5, z - i - 0.5)
            return shade(WHITE, 0.97) if side == "up" else shade(WHITE, 0.6) if side == "down" else paint(start + (long_ if side == "front" else 0), y0 + h - j - 0.5, z)
        f.pair(bone, name + bone[-2:], (x - thick, y0, z - long_), (thick, high, long_), face)
        gone += long_


def half_width(points, z):
    """Half the width of a bow at a place along the ship."""
    if z >= points[0][0]:
        return points[0][1]
    for (za, xa), (zb, xb) in zip(points, points[1:]):
        if zb <= z <= za:
            return xa + (xb - xa) * (za - z) / (za - zb)
    return 0


def foredeck(f, bone, name, points, y, step, paint):
    """The deck over a bow, in slices."""
    z = points[0][0]
    n = 0
    while z > points[-1][0] + 2:
        wide = int(2 * min(half_width(points, z - step), half_width(points, z)) + 1)
        if wide > 1:
            f.box(bone, "%s_%d" % (name, n), (-wide / 2, y - 1, z - step), (wide, 1, step), lambda side, i, j, w, h: paint if side == "up" else shade(WHITE, 0.8))
        z -= step
        n += 1


def tiles(f, bone, name, at, wide, long_, count, paint):
    """A deck in equal pieces, one after the other from the front, that share their picture."""
    x, y, z = at
    for n in range(count):
        f.box(bone, "%s_%d" % (name, n), (x, y, z + long_ * n), (wide, 1, long_), paint, like="%s_0" % name if n else None)


def both(f, bone, name, at, size, paint=None, like=None):
    """A box on the right side and its mirror on the left one, with the picture of another pair when like says which."""
    (x, y, z), w = at, size[0]
    f.box(bone, name + "_right", at, size, paint, like=like and like + "_right")
    f.box(bone, name + "_left", (-x - w, y, z), size, None, like=name + "_right")


def person(f, bone, name, x, y, z, shirt, hair=(60, 44, 34), trousers=(64, 70, 96), like=None):
    """Somebody at the rail, as small as they look from the quay."""
    c, skin = hexc(shirt), (224, 178, 146)
    f.box(bone, name, (x - 1, y, z - 0.5), (2, 7, 1), lambda side, i, j, w, h: hair if side == "up" or j == 0 else skin if j == 1 else c if j < 4 else trousers, like=like)


# ---------------------------------------------------------------- the cruise ship

def crociera(f=None):
    """A small ship for cruises, 148 metres: white, a blue line along the hull, balconies on three decks, the boats under them, a pool behind the funnel."""
    f = f or Figure(3001, 1024, 1024, 0.01)
    navy, sky = hexc("#1F4E79"), hexc("#3C8DBC")
    f.bone("body", (0, 0, 0))
    f.bone("hull", (0, 0, 0), "body")
    f.bone("ponti", (0, 28, 0), "body")  # what stands on the hull
    A, B = -196, 280  # the straight part of the hull
    low, high_ = [(A, 38), (-230, 31), (-262, 18), (-284, 0)], [(A, 40), (-234, 35), (-268, 22), (-298, 0)]

    def hull(z, y):
        if y < -2:
            return shade((112, 40, 40), 0.94 if math.floor(y) % 5 == 0 else 1.0)
        if y < 2:
            return navy
        if DOOR - 7 < z < DOOR + 7 and 8 < y < 22:  # the door one goes ashore by, as high as the quay
            return (206, 210, 212) if not (DOOR - 5.6 < z < DOOR + 5.6 and y < 20.6) else (*mix((120, 96, 70), (255, 214, 150), min(1, (y - 8) / 9)), 253)
        if 10 < y < 13:
            return navy if y < 12 else sky
        if math.floor(y) == 17 and math.floor(z) % 7 in (2, 3) and -232 < z < 262:  # the portholes of the crew
            return LIT if noise(math.floor(z / 7), 17) < 0.6 else GLASS
        if math.floor(y) in (6, 7) and math.floor(z) % 16 in (4, 5, 6) and -180 < z < 250:
            return LIT if noise(math.floor(z / 16), 6) < 0.45 else GLASS
        if math.floor(z) % 40 == 0:
            return shade(WHITE, 0.94)
        return shade(WHITE, 1.02 if y > 26 else 1.0)
    cut = (B - A) // 4
    for n in range(4):
        z0 = A + cut * n
        f.pair("hull", "fianco_%d" % n, (39, -22, z0), (1, 50, cut), lambda side, i, j, w, h, z0=z0: hull(z0 + cut - i - 0.5 if side in ("right", "left") else z0 + 1, 28 - j - 0.5) if side not in ("up", "down") else WHITE)
    tiles(f, "hull", "ponte", (-39, 26, A), 78, 34, 14, lambda side, i, j, w, h: shade(TEAK, 0.92 if i % 4 == 0 else 1.0) if side == "up" else GREY)
    # the bow, in two tiers, the upper one wider
    bow(f, "hull", "prua_sotto", low, -22, 30, lambda far, y, z: hull(z, y), 2)
    bow(f, "hull", "prua", high_, 8, 24, lambda far, y, z: hull(z, y) if y < 28 else shade(SNOW, 0.98), 2)
    foredeck(f, "hull", "castello", high_, 28, 9, shade(DECK, 1.0))
    for s in (1, -1):  # the anchors
        f.box("hull", "ancora_%d" % s, (s * 26 - 1.5, 15, -259), (3, 5, 2), plain((46, 50, 56)))
    f.box("hull", "argano", (-9, 28, -258), (18, 4, 8), plain((214, 216, 214)))
    f.box("hull", "gruetta", (-1, 28, -274), (2, 12, 2), plain(STEEL))
    # the stern, that falls in steps to the water

    def stern(side, i, j, w, h):
        if side != "back":
            return WHITE
        y = 28 - j - 0.5
        if y > 14 and 12 < i < w - 13 and math.floor(y) % 8 in (2, 3, 4, 5):
            return LIT if (i // 5 + j // 8) % 3 else GLASS
        return hull(300, y) if not 10 < y < 13 else navy
    f.box("hull", "poppa", (-39, -22, B), (78, 50, 2), stern)
    f.box("hull", "poppa_bassa", (-34, -22, B + 2), (68, 27, 8), lambda side, i, j, w, h: TEAK if side == "up" else hull(290, 5 - j - 0.5) if side in ("back", "right", "left") else GREY)

    # ---- the decks: promenade with the boats, three of balconies, the one with the pool
    F, PIECE, PIECES = -186, 19, (22, 21, 20, 19, 18)  # the case from its front; how many pieces of deck each floor is long
    floors = [(F + 5 * k, F + 5 * k + PIECE * n) for k, n in enumerate(PIECES)]
    G = floors[0][1]

    def wall(z, y):
        """The wall of the case, seen from the side; y from the deck it stands on."""
        deck, up = int(y // 12), y % 12
        front, back = floors[deck]
        if z < front or z > back:
            return None
        if up > 10.6:
            return shade(SNOW, 1.0)
        if deck == 0:  # the promenade: tall windows behind the boats
            lit = noise(math.floor(z / 9), 1) < 0.75
            return (LIT if lit else GLASS) if 2 < up < 9 and math.floor(z) % 9 > 1 else shade(WHITE, 0.8)
        if deck < 4:  # the balconies: a glass rail before, the door behind
            place, k = math.floor(z) % 10, math.floor(z / 10)
            if place == 0:
                return shade(WHITE, 0.94)
            if up < 4:
                return mix(GLASS, (150, 186, 204), 0.55) if up > 0.8 else WHITE
            if place in (3, 4, 5, 6, 7):
                return LIT if noise(k, deck, 3) < 0.5 else shade(GLASS, 0.8)
            return shade(WHITE, 0.62)
        return (LIT if noise(math.floor(z / 14), 9) < 0.8 else GLASS) if 2.4 < up < 8.6 and math.floor(z) % 14 > 1 else WHITE
    long_ = (G - F) // 4 + 1
    for n in range(4):
        z0 = F + long_ * n
        f.pair("ponti", "muro_%d" % n, (35, 28, z0), (1, 60, long_), lambda side, i, j, w, h, z0=z0: wall(z0 + long_ - i - 0.5, 60 - j - 0.5) if side in ("right", "left") else None)
    # the decks themselves, each shorter than the one below, with their edges
    for k in range(5):
        a, b = floors[k]
        tiles(f, "ponti", "solaio_%d" % k, (-36.5, 39 + 12 * k, a), 73, PIECE, PIECES[k], lambda side, i, j, w, h, k=k: (shade(TEAK, 0.93 if i % 4 == 0 else 1.0) if k == 4 or i < 4 or i > w - 5 else (206, 208, 204)) if side == "up" else shade(SNOW, 1.0 if side != "down" else 0.7))
        # the front and the back of each deck
        f.box("ponti", "fronte_%d" % k, (-35, 28 + 12 * k, a - 1), (70, 11, 1), lambda side, i, j, w, h, k=k: None if side not in ("front", "back") else (LIT if (i // 7) % 3 else GLASS) if 2 < j < 8 and i % 7 > 0 and 0 < k < 4 else GLASS if k == 4 and 2 < j < 8 and i % 9 else shade(WHITE, 0.98))
        f.box("ponti", "retro_%d" % k, (-35, 28 + 12 * k, b), (70, 11, 1), lambda side, i, j, w, h, k=k: None if side not in ("front", "back") else (LIT if (i // 10 + k) % 4 else GLASS) if 2 < j < 10 and i % 10 > 1 else shade(WHITE, 0.95))
    # the bridge, wider than the ship, dark glass all round
    f.box("ponti", "plancia", (-44, 76, F + 14), (88, 10, 18), lambda side, i, j, w, h: shade(SNOW, 1.0) if side in ("up", "down") or j < 2 or j > 7 else shade(GLASS, 0.62 if (i % 8) else 1.5))
    f.box("ponti", "plancia_tetto", (-40, 86, F + 15), (80, 2, 22), plain(SNOW))
    f.box("ponti", "luce_rossa", (-45, 80, F + 20), (1, 2, 2), lambda *_: RED)
    f.box("ponti", "luce_verde", (44, 80, F + 20), (1, 2, 2), lambda *_: GREEN)
    f.box("ponti", "albero", (-2, 88, F + 26), (4, 26, 4), plain(SNOW))
    f.box("ponti", "albero_traversa", (-12, 102, F + 27), (24, 2, 2), plain(SNOW))
    f.box("ponti", "radar", (-9, 108, F + 27), (18, 2, 2), plain((60, 66, 72)))
    f.box("ponti", "cupola_radar", (-5, 90, F + 36), (10, 9, 10), lambda side, i, j, w, h: shade(SNOW, 1.03 if side == "up" else 0.97 + 0.03 * math.cos(i)))
    f.box("ponti", "luce_albero", (-1, 114, F + 27), (2, 2, 2), lambda *_: LAMP)
    # on the last deck: the pool with its chairs, a glass rail round it, the lounge, the funnel
    f.box("ponti", "vasca_bordo", (-16, 88, 20), (32, 2, 46), lambda side, i, j, w, h: None if side == "up" and 2 < i < w - 3 and 2 < j < h - 3 else shade((226, 222, 208), 1.0))
    f.box("ponti", "vasca", (-13, 88.5, 23), (26, 1, 40), lambda side, i, j, w, h: (*mix((70, 190, 214), (120, 220, 232), noise(i, j)), 254) if side == "up" else None)
    for n in range(7):
        for s in (1, -1):
            f.box("ponti", "lettino_%d_%d" % (n, s), (s * 25 - 4, 88, 20 + 7 * n), (8, 2, 4), lambda side, i, j, w, h: (64, 132, 186) if side == "up" and i < 6 else SNOW, like=None if n == 0 and s == 1 else "lettino_0_1")
    f.pair("ponti", "parapetto", (34, 88, -120), (1, 5, 118), lambda side, i, j, w, h: None if side not in ("right", "left") else SNOW if j == 0 or i % 12 == 0 else (170, 204, 220, 110))
    f.box("ponti", "parapetto_dietro", (-34, 88, floors[4][1] - 1), (68, 5, 1), lambda side, i, j, w, h: None if side not in ("front", "back") else SNOW if j == 0 or i % 12 == 0 else (170, 204, 220, 110))
    f.box("ponti", "salone", (-26, 88, -96), (52, 14, 60), lambda side, i, j, w, h: SNOW if side in ("up", "down") or j < 2 or j > 11 else (LIT if noise(i // 8, j // 12, 5) < 0.8 else GLASS) if i % 8 else SNOW)
    f.bone("fumaiolo", (0, 88, 100), "ponti", (10, 0, 0))

    def funnel(side, i, j, w, h):
        if side == "up":
            return (30, 32, 36)
        if j < 5:
            return navy
        if side in ("right", "left"):  # a wave on it
            y = h - j
            edge = 17 + 4 * math.sin(i / w * math.pi * 2)
            return sky if abs(y - edge) < 2.4 else navy if y > edge else shade(SNOW, 0.98)
        return navy if j < h // 2 else SNOW
    f.box("fumaiolo", "fumaiolo_corpo", (-11, 88, 84), (22, 34, 40), funnel)
    f.box("fumaiolo", "fumaiolo_ala", (-15, 116, 90), (30, 2, 34), plain(navy))
    for n in range(3):
        f.box("fumaiolo", "scarico_%d" % n, (-6 + 5 * n, 122, 98), (3, 5, 3), plain((44, 46, 50)))
    f.box("ponti", "prendisole", (-28, 88, 130), (56, 1, 40), lambda side, i, j, w, h: shade(TEAK, 0.9 if i % 4 == 0 else 1.0))
    # the boats, orange over white, under the balconies
    for n in range(5):
        for s in (1, -1):
            z = -120 + 58 * n
            f.box("ponti", "scialuppa_%d_%d" % (n, s), (s * 41 - 5, 30, z), (10, 5, 34), lambda side, i, j, w, h: SNOW if side != "down" else GREY, like=None if n == 0 and s == 1 else "scialuppa_0_1")
            f.box("ponti", "scialuppa_tetto_%d_%d" % (n, s), (s * 41 - 4.5, 35, z + 2), (9, 4, 30), lambda side, i, j, w, h: GLASS if side in ("right", "left") and 0 < j < 3 and i % 5 > 1 else ORANGE, like=None if n == 0 and s == 1 else "scialuppa_tetto_0_1")
            for k, dz in enumerate((3, 29)):
                f.box("ponti", "gru_%d_%d_%d" % (n, s, k), (s * 38 - 4, 39.5 - 1, z + dz), (8, 1, 1), plain(STEEL), like=None if n == 0 and s == 1 and k == 0 else "gru_0_1_0")
    # some passengers at the rail
    shirts = ["#E8E2D2", "#C8483C", "#4F86B8", "#E3B04B", "#7FA56A", "#D98CA0", "#5B6C8F", "#EFEFEF"]
    for n in range(14):
        s = 1 if n % 2 else -1
        person(f, "ponti", "passeggero_%d" % n, s * 31.5, 88, -110 + 15.5 * n + 4 * math.sin(n * 2.3), shirts[n % 8], hair=[(60, 44, 34), (200, 170, 110), (34, 30, 30), (150, 150, 150)][n % 4])
    for n in range(5):
        person(f, "hull", "passeggero_prua_%d" % n, -10 + 5 * n, 28, -226 - 2 * (n % 2), shirts[(n + 3) % 8])
    return f


# ---------------------------------------------------------------- the ferry

def traghetto(f=None):
    """The ferry for the islands, 92 metres: the cars go in by the ramp behind, the people sit in front, two funnels side by side."""
    f = f or Figure(3002, 1024, 512, 0.012)
    blue, light = hexc("#24588C"), hexc("#E0B040")
    f.bone("body", (0, 0, 0))
    f.bone("hull", (0, 0, 0), "body")
    f.bone("ponti", (0, 26, 0), "body")
    A, B = -104, 176
    low, up = [(A, 30), (-134, 24), (-160, 13), (-176, 0)], [(A, 32), (-138, 28), (-166, 16), (-186, 0)]

    def hull(z, y):
        if y < -2:
            return (96, 44, 42)
        if y < 1.5:
            return (40, 46, 54)
        if y < 12:
            return shade(blue, 0.96 if math.floor(z) % 26 == 0 else 1.0)
        if y < 13.6:
            return light
        if 17 < y < 23 and -90 < z < 150 and math.floor(z) % 11 in (3, 4, 5, 6, 7):  # openings of the garage
            return (44, 50, 58)
        return shade(WHITE, 0.94 if math.floor(z) % 26 == 0 else 1.0)
    cut = (B - A) // 3 + 1
    for n in range(3):
        z0 = A + cut * n
        f.pair("hull", "fianco_%d" % n, (31, -18, z0), (1, 44, cut), lambda side, i, j, w, h, z0=z0: hull(z0 + cut - i - 0.5 if side in ("right", "left") else z0 + 1, 26 - j - 0.5) if side not in ("up", "down") else WHITE)
    bow(f, "hull", "prua_sotto", low, -18, 24, lambda far, y, z: hull(z, y), 2)
    bow(f, "hull", "prua", up, 6, 24, lambda far, y, z: hull(z, y) if y < 26 else shade(WHITE, 0.97), 2)
    foredeck(f, "hull", "castello", up, 26, 8, (92, 122, 96))
    f.box("hull", "argano", (-8, 26, -150), (16, 4, 7), plain((206, 208, 206)))
    tiles(f, "hull", "ponte", (-31, 25, A), 62, 35, 8, lambda side, i, j, w, h: (92, 122, 96) if side == "up" else GREY)
    # the stern: the mouth of the garage, dark, with the ramp drawn up
    f.box("hull", "poppa", (-31, -18, B), (62, 44, 2), lambda side, i, j, w, h: WHITE if side != "back" else (30, 34, 40) if 8 < i < w - 9 and 4 < j < 30 else hull(B, 26 - j - 0.5))
    f.bone("rampa", (0, 2, B + 2), "hull", (-14, 0, 0))
    f.box("rampa", "rampa_piano", (-21, 2, B + 2), (42, 26, 2), lambda side, i, j, w, h: (190, 60, 48) if side == "back" and (i + j) % 12 < 2 else (118, 124, 130) if side == "back" else (92, 98, 104))
    # the houses: two decks of windows in front, the bridge over them, an open deck behind
    F, G = -96, 88

    def wall(z, y):
        deck, high = int(y // 11), y % 11
        if z < F + 6 * deck or z > G - 10 * deck:
            return None
        if high > 9.6 or math.floor(z) % 8 < 2 or not 3 < high < 7.6:
            return WHITE
        return LIT if noise(math.floor(z / 8), deck, 2) < 0.65 else GLASS
    long_ = (G - F) // 2
    for n in range(2):
        z0 = F + long_ * n
        f.pair("ponti", "muro_%d" % n, (28, 26, z0), (1, 22, long_), lambda side, i, j, w, h, z0=z0: wall(z0 + long_ - i - 0.5, 22 - j - 0.5) if side in ("right", "left") else None)
    for k in range(2):
        a, b = F + 6 * k, G - 10 * k
        tiles(f, "ponti", "solaio_%d" % k, (-30, 36 + 11 * k, a), 60, (b - a) // 4, 4, lambda side, i, j, w, h: (92, 122, 96) if side == "up" else WHITE)
        f.box("ponti", "fronte_%d" % k, (-28, 26 + 11 * k, a - 1), (56, 10, 1), lambda side, i, j, w, h: None if side not in ("front", "back") else GLASS if 2 < j < 7 and i % 8 > 1 else WHITE)
        f.box("ponti", "retro_%d" % k, (-28, 26 + 11 * k, b), (56, 10, 1), lambda side, i, j, w, h: None if side not in ("front", "back") else (70, 78, 86) if j > 1 and i % 14 in (5, 6, 7) else WHITE)
    f.box("ponti", "plancia", (-33, 48, F + 14), (66, 9, 18), lambda side, i, j, w, h: WHITE if side in ("up", "down") or j < 2 or j > 6 else shade(GLASS, 0.66 if i % 7 else 1.6))
    f.box("ponti", "luce_rossa", (-34, 52, F + 18), (1, 2, 2), lambda *_: RED)
    f.box("ponti", "luce_verde", (33, 52, F + 18), (1, 2, 2), lambda *_: GREEN)
    f.box("ponti", "albero", (-2, 57, F + 24), (4, 22, 4), plain(WHITE))
    f.box("ponti", "radar", (-8, 70, F + 25), (16, 2, 2), plain((60, 66, 72)))
    f.box("ponti", "luce_albero", (-1, 79, F + 25), (2, 2, 2), lambda *_: LAMP)
    for s in (1, -1):
        f.box("ponti", "fumaiolo_%d" % s, (s * 18 - 5, 48, 34), (10, 20, 20), lambda side, i, j, w, h: (30, 32, 36) if side == "up" or j < 3 else light if 6 < j < 9 else blue, like=None if s == 1 else "fumaiolo_1")
        f.box("ponti", "scialuppa_%d" % s, (s * 31 - 4, 38, -6), (8, 5, 26), lambda side, i, j, w, h: ORANGE if side != "down" else GREY, like=None if s == 1 else "scialuppa_1")
    f.pair("ponti", "ringhiera", (29, 26, G), (1, 5, B - G), lambda side, i, j, w, h: None if side not in ("right", "left") or (j not in (0, 2) and i % 8) else WHITE)
    for n in range(4):  # benches on the open deck, and who sits outside
        f.box("ponti", "panca_%d" % n, (-18, 26, 104 + 16 * n), (36, 2, 4), plain((214, 118, 52)), like="panca_0" if n else None)
    shirts = ["#C8483C", "#4F86B8", "#E3B04B", "#E8E2D2", "#7FA56A", "#5B6C8F"]
    for n in range(8):
        person(f, "ponti", "passeggero_%d" % n, (27 if n % 2 else -27), 26, 98 + 9 * n, shirts[n % 6])
    return f


# ---------------------------------------------------------------- the hydrofoil

def aliscafo(f=None):
    """The hydrofoil for the islands, thirty-one metres: the long cabin, the wheelhouse on it, the wings that lift it out of the water."""
    f = f or Figure(3003, 1024, 512, 0.012)
    blue, yellow = hexc("#1E6AA8"), hexc("#F0B83A")
    f.bone("body", (0, 0, 0))
    f.bone("hull", (0, 0, 0), "body")
    f.bone("ali", (0, 0, 0), "body")  # the wings: they show when it runs
    A, B = -52, 116
    low, up = [(A, 20), (-78, 15), (-104, 7), (-118, 0)], [(A, 25), (-82, 20), (-110, 10), (-130, 0)]

    def hull(z, y):
        if y < 0:
            return (58, 64, 72)
        if y < 7:
            return shade(blue, 1.0 if math.floor(z) % 30 else 0.94)
        if y < 8.6:
            return yellow
        return shade(WHITE, 1.0 if math.floor(z) % 30 else 0.95)
    cut = (B - A) // 2
    for n in range(2):
        z0 = A + cut * n
        f.pair("hull", "fianco_%d" % n, (24, 2, z0), (1, 14, cut), lambda side, i, j, w, h, z0=z0: hull(z0 + cut - i - 0.5, 16 - j - 0.5) if side in ("right", "left") else WHITE)
        both(f, "hull", "carena_%d" % n, (19, -8, z0), (1, 10, cut), lambda side, i, j, w, h: (58, 64, 72) if side in ("right", "left") else None, like="carena_0" if n else None)
        both(f, "hull", "ginocchio_%d" % n, (19, 1, z0), (6, 1, cut), lambda side, i, j, w, h: (58, 64, 72), like="ginocchio_0" if n else None)
    tiles(f, "hull", "fondo", (-19, -8, A), 38, 28, 6, plain((50, 56, 64)))
    bow(f, "hull", "prua_sotto", low, -8, 12, lambda far, y, z: hull(z, y), 1)
    bow(f, "hull", "prua", up, 4, 14, lambda far, y, z: hull(z, y) if y < 16.4 else shade(WHITE, 0.95), 1)
    foredeck(f, "hull", "castello", up, 16, 7, (120, 150, 168))
    tiles(f, "hull", "ponte", (-24, 15, A), 48, 28, 6, lambda side, i, j, w, h: (120, 150, 168) if side == "up" else GREY)
    f.box("hull", "poppa", (-24, -8, B), (48, 24, 1), lambda side, i, j, w, h: hull(0, 16 - j - 0.5) if side == "back" else WHITE)
    for s in (1, -1):
        f.box("hull", "bitta_%d" % s, (s * 12 - 1, 16, -96), (2, 3, 2), plain((60, 66, 72)), like=None if s == 1 else "bitta_1")
    # the cabin: a long band of dark windows, the roof with its rafts
    F, G = -58, 96

    def cabin(z, y):
        front = F + max(0, y - 2) * 0.75
        if z < front:
            return None
        if 5 < y < 13 and z > front + 4 and z < G - 6:
            return (LIT if noise(math.floor(z / 11), 4) < 0.7 else shade(GLASS, 0.8)) if math.floor(z) % 11 else (40, 48, 58)
        return blue if 14 < y < 15.6 else WHITE
    long_ = (G - F) // 2
    for n in range(2):
        z0 = F + long_ * n
        f.pair("hull", "cabina_%d" % n, (21, 16, z0), (1, 17, long_), lambda side, i, j, w, h, z0=z0: cabin(z0 + long_ - i - 0.5, 17 - j - 0.5) if side in ("right", "left") else None)
        f.box("hull", "cabina_tetto_%d" % n, (-21, 32, z0 + (12 if n == 0 else 0)), (42, 1, long_ - (12 if n == 0 else 0)), lambda side, i, j, w, h: shade(WHITE, 1.02 if i % 10 else 0.94))
    f.bone("cabina_fronte", (0, 18, F), "hull", (37, 0, 0))
    f.box("cabina_fronte", "cabina_vetro", (-20.5, 17, F - 1), (41, 19, 1), lambda side, i, j, w, h: WHITE if side not in ("front", "back") or j < 2 or j > 14 or i < 2 or i > w - 3 else (40, 48, 58) if i % 10 == 0 else shade(GLASS, 0.85))
    f.box("hull", "cabina_retro", (-21, 16, G - 1), (42, 16, 1), lambda side, i, j, w, h: None if side not in ("front", "back") else (40, 48, 58) if 15 < i < 26 and j > 2 else WHITE)
    # the wheelhouse on the roof, forward
    f.box("hull", "timoneria", (-13, 33, -30), (26, 13, 26), lambda side, i, j, w, h: WHITE if side in ("up", "down") or j < 2 or j > 8 else shade(GLASS, 0.7) if i % 8 else (40, 48, 58))
    f.box("hull", "timoneria_tetto", (-14, 46, -32), (28, 1, 30), plain(blue))
    f.box("hull", "albero", (-1, 47, -12), (2, 18, 2), plain(WHITE))
    f.box("hull", "radar", (-6, 56, -13), (12, 2, 2), plain((60, 66, 72)))
    f.box("hull", "luce_albero", (-1, 65, -12), (2, 2, 2), lambda *_: LAMP)
    f.box("hull", "luce_rossa", (-15, 38, -24), (2, 2, 3), lambda *_: RED)
    f.box("hull", "luce_verde", (13, 38, -24), (2, 2, 3), lambda *_: GREEN)
    for n in range(4):
        f.box("hull", "zattera_%d" % n, (-17 + 23 * (n % 2), 33, 10 + 18 * (n // 2)), (10, 5, 12), lambda side, i, j, w, h: shade(SNOW, 0.9 if i % 3 == 0 else 1.0), like="zattera_0" if n else None)
    for s in (1, -1):
        f.box("hull", "scarico_%d" % s, (s * 14 - 3, 33, 62), (6, 12, 10), lambda side, i, j, w, h: (34, 36, 40) if side == "up" or j < 2 else blue if j < 5 else WHITE, like=None if s == 1 else "scarico_1")
    # the open deck behind, with its rail and those who like the wind
    f.pair("hull", "ringhiera", (23, 16, G), (1, 8, B - G), lambda side, i, j, w, h: None if side not in ("right", "left") or (j not in (0, 4) and i % 6) else STEEL)
    for n, (x, z, shirt) in enumerate(((-12, 104, "#C8483C"), (4, 108, "#4F86B8"), (14, 102, "#E3B04B"))):
        c, skin = hexc(shirt), (224, 178, 146)
        f.box("hull", "passeggero_%d" % n, (x, 16, z), (4, 14, 2), lambda side, i, j, w, h, c=c: (58, 42, 32) if side == "up" or j < 1 else skin if j < 4 else c if j < 8 else (64, 70, 96))
    # the wings: two V that cut the water, before and behind, with their struts
    red = hexc("#B8342C")
    for n, (z, wide) in enumerate(((-66, 46), (78, 42))):
        for s in (1, -1):
            f.bone("ala_%d_%s" % (n, "destra" if s > 0 else "sinistra"), (0, -30, z), "ali", (0, 0, s * 24))
            f.box("ala_%d_%s" % (n, "destra" if s > 0 else "sinistra"), "ala_%d_%d" % (n, s), (0 if s > 0 else -wide, -31, z - 4), (wide, 1, 9), lambda side, i, j, w, h: shade(red, 1.1 if side == "up" else 0.9), like=None if n == 0 and s > 0 else "ala_0_1" if n == 0 else None if s > 0 else "ala_1_1")
            f.box("ali", "montante_%d_%d" % (n, s), (s * 14 - 1, -24, z - 3), (2, 18, 6), plain(red), like=None if n == 0 and s > 0 else "montante_0_1")
    f.box("ali", "asse", (-1, -22, 70), (2, 14, 3), plain((90, 96, 102)))
    return f


# ---------------------------------------------------------------- the trawlers

# the hulls as one sees them along the canal of Mazara: the colour of the side, of the band under the rail, of the bottom
LIVREE = [("#2F6FA8", "#F2F0E8", "#7A2E2A"), ("#EDEBE2", "#B23A32", "#2E3E56"), ("#2F7D62", "#F0E6C8", "#7A2E2A"), ("#8E2F2C", "#EFE9DA", "#26323E")]


def peschereccio(livrea=0, f=None):
    """A trawler for the high sea, twenty-four metres: the high bow, the wheelhouse on it, the long deck behind with the winch, the gallows with the net and its doors."""
    side_, band, bottom = (hexc(c) for c in LIVREE[livrea])
    f = f or Figure(3010, 512, 512, 0.03)
    f.bone("body", (0, 0, 0))
    f.bone("hull", (0, 0, 0), "body")
    A, B = -34, 92
    # the plates of the bow, below and above: it opens as it goes up
    low, up = [(A, 20), (-60, 14), (-80, 6), (-90, 0)], [(A, 25), (-62, 20), (-84, 10), (-100, 0)]

    def rust(z, y, more=1.0):
        n = noise(math.floor(z / 2), math.floor(y / 3), livrea)
        return n > 1 - 0.05 * more and noise(math.floor(z / 2), 99, livrea) > 0.4

    def hull(z, y, top):
        if y < -1:
            return shade(bottom, 0.95 if math.floor(y) % 4 == 0 else 1.0)
        if y < 1:
            return (38, 42, 46)
        if y > top - 2:
            return shade(band, 0.96)
        if rust(z, y):
            return mix(side_, (140, 84, 52), 0.55)
        return shade(side_, (0.93 if math.floor(z) % 21 == 0 else 1.0) * (1.03 if y > top - 5 else 1.0))
    cut = (B - A) // 2
    for n in range(2):
        z0 = A + cut * n
        # the side with its rail over the deck, the bilge
        f.pair("hull", "fianco_%d" % n, (24, 0, z0), (1, 17, cut), lambda side, i, j, w, h, z0=z0: hull(z0 + cut - i - 0.5, 17 - j - 0.5, 17) if side in ("right", "left") else shade(band, 0.92))
        both(f, "hull", "carena_%d" % n, (19, -10, z0), (1, 10, cut), lambda side, i, j, w, h: shade(bottom, 0.9) if side in ("right", "left") else None, like="carena_0" if n else None)
        both(f, "hull", "ginocchio_%d" % n, (19, -1, z0), (6, 1, cut), lambda side, i, j, w, h: shade(bottom, 0.8), like="ginocchio_0" if n else None)
    tiles(f, "hull", "fondo", (-19, -10, A), 38, 42, 3, plain(shade(bottom, 0.7)))
    # the deck: planks of pine gone grey, with the wet where the net comes aboard
    f.box("hull", "ponte_0", (-24, 8, A), (48, 1, cut), lambda side, i, j, w, h: shade((168, 146, 112), (0.9 if i % 4 == 0 else 1.0) * (0.96 + 0.08 * noise(i // 4, j // 9))) if side == "up" else shade(side_, 0.8))
    f.box("hull", "ponte_1", (-24, 8, A + cut), (48, 1, cut), lambda side, i, j, w, h: shade((150, 134, 108), (0.88 if i % 4 == 0 else 1.0) * (0.92 + 0.1 * noise(i // 4, j // 7, 3)) * (0.86 if j > 34 and 12 < i < 36 else 1)) if side == "up" else shade(side_, 0.8))
    bow(f, "hull", "prua_sotto", low, -10, 13, lambda far, y, z: hull(z, y, 40), 1)
    bow(f, "hull", "prua", up, 2, 26, lambda far, y, z: hull(z, y, 28), 1)
    foredeck(f, "hull", "castello", [(z, max(0, x - 1.6)) for z, x in up], 21, 6, (158, 138, 108))
    f.box("hull", "castello_dietro", (-24, 9, A - 1), (48, 12, 1), lambda side, i, j, w, h: None if side not in ("back", "front") else (64, 52, 42) if 30 < i < 38 and j > 1 else shade(WHITE, 0.94 if i % 12 == 0 else 1.0))
    f.box("hull", "poppa", (-24, -10, B), (48, 27, 1), lambda side, i, j, w, h: None if side == "up" else (30, 34, 38) if side == "back" and 14 < i < 34 and j < 9 else hull(0, 17 - j - 0.5, 17))
    # on the bow: the windlass, the anchor under its hole, the rail
    f.box("hull", "salpancora", (-6, 21, -70), (12, 5, 5), lambda side, i, j, w, h: (62, 68, 74) if i in (0, 1, w - 1, w - 2) or side in ("up", "down") else (104, 88, 66))
    f.pair("hull", "ancora", (13.5, 11, -77), (2, 8, 3), lambda side, i, j, w, h: (58, 60, 64) if side not in ("up", "down") else (44, 46, 50))
    f.pair("hull", "pulpito", (18, 28, -62), (1, 7, 26), lambda side, i, j, w, h: None if side not in ("right", "left") or (j not in (0, 3) and i % 6) else STEEL)
    # the wheelhouse: two storeys, the windows leaning forward, the bridge wings
    def cabina(side, i, j, w, h):
        if side in ("up", "down"):
            return shade(WHITE, 0.98)
        if side in ("right", "left"):
            if 6 < j < 12 and i % 12 in (3, 4, 5, 6, 7):
                return LIT if noise(i // 12, 5, livrea) < 0.6 else GLASS
            return mix(WHITE, (168, 120, 84), 0.35) if rust(i, j, 0.6) else WHITE
        return (70, 54, 42) if side == "back" and 6 < i < 13 and j > 3 else WHITE
    f.box("hull", "alloggi", (-17, 21, -34), (34, 14, 32), cabina)
    f.box("hull", "alloggi_sotto", (-17, 9, -34), (34, 12, 32), lambda side, i, j, w, h: None if side in ("up", "down", "front") else (70, 54, 42) if side == "back" and 20 < i < 27 and j > 0 else (LIT if noise(i // 10, 8, livrea) < 0.5 else GLASS) if side != "back" and j in (3, 4, 5) and i % 10 in (4, 5, 6) else WHITE)
    f.box("hull", "plancia", (-15, 35, -32), (30, 13, 20), lambda side, i, j, w, h: shade(WHITE, 0.97) if side in ("up", "down") else (LIT if noise(i // 6, 2, livrea) < 0.75 else shade(GLASS, 0.8)) if 2 < j < 8 and i % 6 else (44, 50, 58) if 1 < j < 9 else WHITE)
    f.box("hull", "plancia_tetto", (-17, 48, -36), (34, 1, 26), plain(band if livrea != 1 else hexc("#B23A32")))
    f.pair("hull", "aletta", (17, 34, -30), (6, 1, 14), plain((176, 180, 182)))
    f.pair("hull", "aletta_sponda", (22, 35, -30), (1, 5, 14), lambda side, i, j, w, h: shade(WHITE, 0.95))
    f.box("hull", "luce_rossa", (-24, 37, -30), (2, 3, 3), lambda *_: RED)
    f.box("hull", "luce_verde", (22, 37, -30), (2, 3, 3), lambda *_: GREEN)
    # over it: the mast with the radar, the lamps for the night, the aerials, the raft, the funnel
    f.box("hull", "albero", (-1.5, 49, -24), (3, 34, 3), plain(hexc("#E8C24A")))
    f.box("hull", "crocetta", (-13, 70, -23.5), (26, 2, 2), plain(hexc("#E8C24A")))
    f.box("hull", "radar", (-9, 60, -28), (18, 3, 3), lambda side, i, j, w, h: SNOW if j != 1 else (60, 66, 72))
    f.box("hull", "luce_albero", (-1.5, 83, -24), (3, 3, 3), lambda *_: LAMP)
    for n, x in enumerate((-13, -8, 5, 10)):
        f.box("hull", "faro_%d" % n, (x, 67, -22), (3, 3, 3), lambda side, i, j, w, h: LAMP if side in ("back", "down") else (70, 76, 82), like="faro_0" if n else None)
    for n, x in enumerate((-14, 12)):
        f.box("hull", "antenna_%d" % n, (x, 49, -14), (1, 30, 1), plain((226, 230, 232)), like="antenna_0" if n else None)
    f.box("hull", "zattera", (-13, 49, -16), (10, 6, 6), lambda side, i, j, w, h: shade(SNOW, 0.86 if i % 4 == 0 else 1.0))
    f.box("hull", "fumaiolo", (4, 35, -10), (9, 20, 9), lambda side, i, j, w, h: (30, 32, 34) if side == "up" or j < 3 else band if 5 < j < 11 else shade(side_, 0.95))
    # lifebuoys on the house
    f.box("hull", "salvagente", (17, 24, -12), (1, 7, 7), lambda side, i, j, w, h: None if side not in ("right", "left") or (i in (2, 3, 4) and j in (2, 3, 4)) or (i in (0, 6) and j in (0, 6)) else ORANGE if (i + j) % 4 < 2 else SNOW)
    f.box("hull", "salvagente_2", (-18, 24, -12), (1, 7, 7), None, like="salvagente")
    # on the deck: the winch with its two drums of wire, the hatch of the hold, the crates, a net in a heap
    f.box("hull", "verricello_base", (-16, 9, 6), (32, 3, 12), plain((92, 98, 104)))
    for n, x in enumerate((-15, 5)):
        f.box("hull", "tamburo_%d" % n, (x, 11, 7), (10, 10, 10), lambda side, i, j, w, h: (70, 76, 82) if side in ("right", "left") else (122, 112, 98) if j % 2 else (104, 96, 84), like="tamburo_0" if n else None)
    f.box("hull", "verricello_motore", (-5, 11, 8), (10, 7, 8), plain(hexc("#3E8E6E")))
    f.box("hull", "boccaporto", (-9, 9, 27), (18, 4, 16), lambda side, i, j, w, h: (72, 112, 92) if side == "up" and 1 < i < w - 2 and 1 < j < h - 2 else (196, 200, 202))
    crate = [hexc("#3A6FB0"), hexc("#D8D6CC"), hexc("#C8503C")]
    for n, (x, y, z) in enumerate(((-21, 9, 24), (-21, 13, 24), (-21, 9, 33), (13, 9, 26), (13, 13, 26), (13, 17, 26))):
        c = crate[n % 3]
        f.box("hull", "cassetta_%d" % n, (x, y, z), (8, 4, 8), lambda side, i, j, w, h, c=c: (shade(c, 0.55) if 0 < i < w - 1 and 0 < j < h - 1 else c) if side == "up" else shade(c, 0.8 if j == 1 and i % 3 == 1 else 1.0), like="cassetta_%d" % (n % 3) if n > 2 else None)
    green, orange = hexc("#3E7A5A"), hexc("#D9762E")

    def net(colour):
        return lambda side, i, j, w, h: shade(colour, 0.7 if (i + j) % 3 == 0 else 0.94 if (i - j) % 4 else 1.1) if not (side != "down" and (i in (0, w - 1) and j == 0)) else None
    f.box("hull", "rete_mucchio", (-7, 9, 48), (18, 5, 14), net(green))
    f.box("hull", "rete_mucchio_2", (-3, 14, 51), (11, 3, 8), net(orange))
    for n, (x, z) in enumerate(((-5, 47), (0, 60), (9, 50), (6, 61))):
        f.box("hull", "sughero_%d" % n, (x, 12, z), (3, 3, 3), plain(hexc("#E3B04B")), like="sughero_0" if n else None)
    # the gallows: two legs and a beam, the drum of the net, the two doors of the trawl hung outside
    f.pair("hull", "arco_gamba", (19, 9, 76), (3, 36, 4), plain(hexc("#E8C24A")))
    f.box("hull", "arco_trave", (-22, 45, 76), (44, 4, 4), plain(hexc("#E8C24A")))
    for n, x in enumerate((-12, 9)):
        f.box("hull", "bozzello_%d" % n, (x, 40, 77), (3, 5, 2), plain((58, 62, 68)), like="bozzello_0" if n else None)
        f.box("hull", "cavo_%d" % n, (x + 1, 18, 77.5), (1, 22, 1), plain((64, 66, 70)), like="cavo_0" if n else None)
    f.box("hull", "rullo_rete", (-16, 16, 74), (32, 10, 10), lambda side, i, j, w, h: (70, 76, 82) if side in ("right", "left") else net(green if (i // 7) % 3 else orange)("back", i, j + 1, w, h + 2))
    f.pair("hull", "divergente", (25, 12, 72), (2, 14, 18), lambda side, i, j, w, h: (74, 78, 82) if i in (0, 1, w - 1, w - 2) or j in (0, h - 1) else mix((150, 104, 64), (112, 74, 46), noise(i // 3, j // 2, 7)))
    f.box("hull", "faro_poppa", (-2, 49, 77), (4, 2, 3), lambda side, i, j, w, h: LAMP if side in ("front", "down") else (70, 76, 82))
    # the flag at the stern, the tyres on the side
    f.box("hull", "asta", (-23, 17, 90), (1, 18, 1), plain((176, 138, 96)))
    f.box("hull", "bandiera", (-23, 27, 91), (0, 7, 11), lambda side, i, j, w, h: None if side not in ("right", "left") else (hexc("#2E8B57"), SNOW, hexc("#C8302C"))[min(2, (i if side == "right" else w - 1 - i) * 3 // 11)])
    for n, z in enumerate((-20, 10, 42, 70)):
        both(f, "hull", "parabordo_%d" % n, (25, 3, z), (2, 9, 9), lambda side, i, j, w, h: None if side in ("right", "left") and ((i in (0, 8) and j in (0, 8)) or (2 < i < 6 and 2 < j < 6)) else (36, 36, 38) if (i + j) % 4 else (52, 52, 54), like="parabordo_0" if n else None)
    return f


def chiatta(f=None):
    """The work barge of the restoration of the Colombaia, eighteen metres (leftover of the ninth phase [14]): a flat pontoon with tyres along its sides, a small wheelhouse behind, a crane before,
    pallets of tufa, bags, a mixer, two masons who look at the third."""
    f = f or Figure(3055, 512, 512, 0.03)
    f.bone("body", (0, 0, 0))
    f.bone("hull", (0, 0, 0), "body")
    rust, blue, yellow, tufa, wood = (142, 78, 48), (52, 92, 132), (226, 178, 58), (226, 206, 158), (150, 112, 74)

    def side(face, i, j, w, h):
        if face in ("up", "down"):
            return shade((120, 116, 108), (0.8 if i % 9 == 0 or j % 9 == 0 else 1.0) * (0.95 + 0.1 * noise(i // 3, j // 3)))
        base = blue if j < 5 else (40, 44, 48) if j < 7 else rust
        return mix(shade(base, 0.92 if i % 16 == 0 else 1.0), rust, 0.5 if noise(i // 3, j // 2, 5) > 0.82 else 0)
    f.box("hull", "scafo", (-28, -8, -72), (56, 14, 72), side)
    f.box("hull", "scafo_2", (-28, -8, 0), (56, 14, 72), side)
    f.box("hull", "prua", (-24, -4, -76), (48, 9, 4), side)
    for n, z in enumerate((-60, -34, -8, 18, 44)):
        both(f, "hull", "gomma_%d" % n, (28, -2, z), (2, 8, 8), lambda s, i, j, w, h: None if s in ("right", "left") and ((i in (0, 7) and j in (0, 7)) or (2 < i < 5 and 2 < j < 5)) else (38, 40, 44), like="gomma_0" if n else None)
    # the wheelhouse, with its lamp and its lifebuoy
    f.box("hull", "cabina", (-11, 6, 44), (22, 22, 20), lambda s, i, j, w, h: shade(WHITE, 0.95) if s in ("up", "down") else LIT if 4 < j < 11 and 2 < i < w - 3 and i % 7 else (70, 54, 42) if s == "back" and 8 < i < 14 and j > 6 else WHITE if j < 18 else blue)
    f.box("hull", "tetto", (-13, 28, 41), (26, 2, 25), plain(yellow))
    f.box("hull", "albero", (-1, 30, 52), (2, 16, 2), plain((176, 180, 184)))
    f.box("hull", "lampada", (-1.5, 46, 51.5), (3, 3, 3), lambda *_: LAMP)
    f.box("hull", "salvagente", (11, 12, 50), (1, 7, 7), lambda s, i, j, w, h: None if s not in ("right", "left") or (i in (2, 3, 4) and j in (2, 3, 4)) or (i in (0, 6) and j in (0, 6)) else ORANGE if (i + j) % 6 < 3 else SNOW)
    # the crane: a turret, the jib up, the rope with its hook
    f.box("hull", "ralla", (-8, 6, -58), (16, 4, 16), plain((92, 98, 104)))
    f.box("hull", "torretta", (-7, 10, -57), (14, 14, 14), lambda s, i, j, w, h: GLASS if s == "front" and 2 < j < 8 and 2 < i < 11 else yellow)
    f.bone("braccio", (0, 22, -50), "hull", (40, 0, 0))
    f.box("braccio", "braccio_trave", (-2, 20, -106), (4, 4, 56), lambda s, i, j, w, h: shade(yellow, 0.72 if (i + j) % 6 == 0 else 1.0))
    f.box("hull", "fune", (-0.5, 24, -93.5), (1, 34, 1), plain((60, 62, 66)))
    f.box("hull", "gancio", (-2, 19, -95), (4, 5, 4), plain((200, 60, 44)))
    # what it carries: tufa on its pallets, bags of lime, boards
    for n, (x, z, high) in enumerate(((-22, -34, 12), (2, -36, 9), (-20, -10, 9), (4, -12, 12), (-22, 14, 6))):
        f.box("hull", "pallet_%d" % n, (x, 6, z), (18, 2, 18), lambda s, i, j, w, h: shade(wood, 0.72 if i % 4 == 0 else 1.0), like="pallet_0" if n else None)
        f.box("hull", "tufo_%d" % n, (x + 1, 8, z + 1), (16, high, 16), lambda s, i, j, w, h: shade(tufa, 0.76 if j % 4 == 3 or (i + (j // 4 % 2) * 4) % 8 == 7 else 0.96 + 0.08 * noise(i // 2, j // 2, 7)))
    for n in range(3):
        f.box("hull", "sacco_%d" % n, (4 + 1.5 * (n % 2), 6 + 3 * n, 12), (14, 3, 9), lambda s, i, j, w, h: shade((214, 206, 188), 0.86 if j == 2 else 1.0), like="sacco_0" if n else None)
    f.box("hull", "betoniera", (6, 9, 25), (10, 10, 10), lambda s, i, j, w, h: None if (i in (0, w - 1) and j in (0, h - 1)) else (60, 62, 66) if s == "front" and 2 < i < 7 and 2 < j < 7 else (224, 130, 52))
    f.box("hull", "betoniera_piede", (8, 6, 27), (6, 3, 6), plain((60, 64, 70)))
    for n, (x, z, shirt) in enumerate(((-6, 20, "#D97B2E"), (-14, 34, "#D97B2E"), (20, -48, "#3E6FA0"))):
        person(f, "hull", "muratore_%d" % n, x, 6, z, shirt, hair=(236, 196, 60))
    f.box("hull", "asta", (-13, 30, 64), (1, 12, 1), plain(wood))
    f.box("hull", "bandiera", (-13, 35, 65), (0, 7, 10), lambda s, i, j, w, h: None if s not in ("right", "left") else (hexc("#2E8B57"), SNOW, hexc("#C8302C"))[min(2, (i if s == "right" else w - 1 - i) * 3 // w)])
    return f


# ---------------------------------------------------------------- what flies

def aereo():
    """A small airliner with two engines under the wings, thirty-seven metres: white, the tail blue with a yellow sun."""
    f = Figure(3005, 512, 512, 0.01)
    blue, sun = hexc("#1F5E9C"), hexc("#F2C14A")
    f.bone("body", (0, 0, 0))

    def tube(z0, long_):
        def paint(side, i, j, w, h):
            if side in ("front", "back"):
                return WHITE
            if side in ("right", "left"):
                z = z0 + long_ - i
                if j == h // 2 - 2 and -58 < z < 46 and z % 3 != 0:
                    return LIT if noise(z // 3, 2) < 0.85 else GLASS
                return shade(WHITE, 1.02 if j < h // 2 else 0.9 if j > h - 4 else 0.98)
            return shade(WHITE, 1.03 if side == "up" else 0.8)
        return paint
    # a round body, in three boxes one inside the other
    for n, (z0, long_) in enumerate(((-62, 60), (-2, 60))):
        f.box("body", "fusoliera_%d" % n, (-8, -6, z0), (16, 12, long_), tube(z0, long_))
        f.box("body", "fusoliera_alta_%d" % n, (-6, -8, z0), (12, 16, long_), lambda side, i, j, w, h: shade(WHITE, 1.03 if side == "up" else 0.8))
    for n, (wide, high, z0, long_) in enumerate(((13, 13, -67, 5), (10, 10, -71, 4), (6, 6, -74, 3))):  # the nose
        f.box("body", "muso_%d" % n, (-wide / 2, -high / 2 - 0.5, z0), (wide, high, long_), lambda side, i, j, w, h, n=n: shade(GLASS, 0.7) if n == 0 and side in ("front", "right", "left", "up") and 2 < j < 6 and side != "up" else WHITE)
    for n, (wide, z0, long_) in enumerate(((13, 58, 8), (9, 66, 7), (5, 73, 5))):  # the tail goes up
        f.box("body", "coda_%d" % n, (-wide / 2, -4 + n * 1.5, z0), (wide, 10 - 2 * n, long_), lambda side, i, j, w, h: WHITE)
    f.bone("deriva", (0, 6, 56), "body", (34, 0, 0))

    def fin(side, i, j, w, h):
        return shade(sun if side in ("right", "left") and math.hypot(i - w * 0.5, j - h * 0.42) < 4.2 else blue, 1.0)
    f.box("deriva", "deriva_piano", (-0.5, 4, 54), (1, 26, 15), fin)
    for s in (1, -1):
        side_ = "destra" if s > 0 else "sinistra"
        f.bone("ala_" + side_, (s * 7, -4, -6), "body", (0, s * 26, s * 5))
        f.box("ala_" + side_, "ala_%s_radice" % side_, (7 if s > 0 else -37, -5, -8), (30, 1, 19), lambda side, i, j, w, h: shade(STEEL, 1.05 if side == "up" else 0.85))
        f.box("ala_" + side_, "ala_%s_punta" % side_, (37 if s > 0 else -68, -5, 0), (31, 1, 10), lambda side, i, j, w, h: shade(STEEL, 1.05 if side == "up" else 0.85))
        f.box("ala_" + side_, "aletta_" + side_, (67.4 if s > 0 else -68.4, -5, 3), (1, 7, 6), plain(blue))
        f.box("ala_" + side_, "luce_" + side_, (68 if s > 0 else -69, -5, 0), (1, 1, 2), lambda *_, s=s: GREEN if s > 0 else RED)
        f.box("body", "motore_" + side_, (s * 24 - 4, -11, -18), (8, 8, 18), lambda side, i, j, w, h: (40, 44, 50) if side == "front" and math.hypot(i - 3.5, j - 3.5) < 3.4 else blue if side in ("right", "left", "up", "down") and (j if side in ("up", "down") else i) > 12 else WHITE)
        f.bone("piano_" + side_, (s * 3, 3, 64), "body", (0, s * 24, s * 5))
        f.box("piano_" + side_, "piano_%s_piano" % side_, (3 if s > 0 else -26, 3, 62), (23, 1, 10), plain(STEEL))
    f.box("body", "faro", (-1, -9, -40), (2, 1, 2), lambda *_: LAMP)
    f.box("body", "lampeggiante", (-1, 8, -8), (2, 1, 2), lambda *_: RED)
    return f


def caccia():
    """A fighter of the base of Birgi, sixteen metres, grey on grey."""
    f = Figure(3006, 256, 256, 0.01)
    grey, dark = (146, 154, 162), (112, 120, 128)
    f.bone("body", (0, 0, 0))
    f.box("body", "fusoliera", (-4, -3, -18), (8, 6, 48), lambda side, i, j, w, h: shade(grey, 1.04 if side == "up" else 0.8 if side == "down" else 0.95))
    f.box("body", "muso", (-2.5, -2, -28), (5, 4, 10), plain(grey))
    f.box("body", "punta", (-1, -1, -34), (2, 2, 6), plain(dark))
    f.box("body", "tettuccio", (-2, 3, -18), (4, 3, 12), lambda side, i, j, w, h: shade(GLASS, 0.8))
    for s in (1, -1):
        side_ = "destra" if s > 0 else "sinistra"
        f.bone("ala_" + side_, (s * 3, 0, -6), "body", (0, s * 36, 0))
        f.box("ala_" + side_, "ala_%s_piano" % side_, (3 if s > 0 else -25, -0.5, -4), (22, 1, 18), plain(grey))
        f.box("body", "scarico_" + side_, (s * 2.2 - 1.8, -2, 30), (4, 4, 3), lambda side, i, j, w, h: (255, 150, 60, 254) if side == "back" else dark)
        f.box("body", "canard_" + side_, (3 if s > 0 else -9, 1, -16), (6, 1, 5), plain(dark))
    f.box("body", "deriva", (-0.5, 3, 16), (1, 11, 13), plain(dark))
    return f


# ---------------------------------------------------------------- the wake

def scia():
    """The foam behind a ship and along its sides: a sheet on the water, white where the foam is and nothing elsewhere, as wide as the ship at the front (NaviRenderer stretches it)."""
    f = Figure(3004, 256, 160, 0.02)
    f.bone("body", (0, 0, 0))

    def foam(side, i, j, w, h):
        if side != "up":
            return None
        far, across = 1 - j / h, (i + 0.5) / w - 0.5  # from the bow to the end of the wake
        edge = 0.14 + 0.36 * far
        v = math.exp(-((abs(across) - edge) / (0.035 + 0.05 * far)) ** 2) * (1 - far) ** 0.7
        middle = math.exp(-(across / (0.13 + 0.05 * far)) ** 2) * max(0, 1 - far * 1.15) * (0.9 if far > 0.22 else 0.25)
        much = max(v, middle) * (0.65 + 0.6 * noise(i // 2, j // 3, 8)) + 0.12 * noise(i, j, 4) - 0.1
        return shade((244, 250, 250), 0.95 + 0.07 * noise(i, j)) if much > 0.42 else None
    f.box("body", "schiuma", (-24, 0, 0), (48, 0, 80), foam)
    return f


MADE = {"crociera": crociera, "traghetto": traghetto, "aliscafo": aliscafo, "scia": scia, "aereo": aereo, "caccia": caccia, "peschereccio": peschereccio, "chiatta": chiatta}


def lit(image):
    """Only the lamps of a picture: what shines in the evening."""
    out = image.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            px[x, y] = px[x, y][:3] + (255,) if px[x, y][3] in (253, 254) else (0, 0, 0, 0)
    return out


def day(image):
    """The picture as it is by day: behind the glass of the lit windows one sees only the dark of the cabins."""
    out = image.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            if px[x, y][3] == 253:
                px[x, y] = shade(mix(GLASS, (112, 138, 156), 0.45 if (x + y) % 9 < 3 else 0.12), 1) + (255,)
    return out


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.dirname(MESH), exist_ok=True)
    sheet = sys.argv[1] if len(sys.argv) > 1 else None
    only = sys.argv[2:]
    mcp = Mcp()
    try:
        bodies = []
        for name, make in MADE.items():
            f = make()
            day(f.skin.img).save(os.path.join(OUT, name + ".png"))
            if name != "scia":
                lit(f.skin.img).save(os.path.join(OUT, name + "_luci.png"))
            pictures = [(name, day(f.skin.img)), (name + "_luci", lit(f.skin.img))]
            if name == "peschereccio":  # the same hull in four colours
                for k in range(1, len(LIVREE)):
                    other = day(peschereccio(k).skin.img)
                    other.save(os.path.join(OUT, "%s_%d.png" % (name, k)))
                    pictures.append(("%s_%d" % (name, k), other))
            code = entita_bb.build(mcp, "navi", name, f.dictionary(), pictures, name.capitalize() + "Model")
            bodies.append(entita_bb.geometry(name, code))
            print(name, len(f.boxes), "boxes, sheet full up to", sum(s[1] for s in f.shelves), "of", f.size[1])
        with open(MESH, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.shape("it.trapanimafia.world.client.mare", "NaviMesh", DOC, "\n".join(bodies)))
        print(MESH)
        if sheet:
            entita_bb.sheet(mcp, sheet, [("navi/" + n, None, 0, v) for n in MADE if not only or n in only for v in ("three-quarter", "left", "front", "back")], cols=2, size=900)
    finally:
        mcp.close()
