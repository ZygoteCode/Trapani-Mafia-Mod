#!/usr/bin/env python3
"""
The vehicles of Trapani, made through the Blockbench MCP as tools/entita_bb.py says: the scooter, the small car, the three-wheeler (with the load, the
loudspeaker and the umbrella of the street vendor) and the city bus. Generic, without brands; the windows are of real glass, with the people, the seats and the
dashboard behind them, so one can also sit inside and look out.

    python -P -E tools/gen_veicoli.py [out.png [name...]]     projects (art/blockbench/veicoli), VeicoliMesh.java, the textures of the four colours and of the lights; with some
                                                              names only those are made again, the others keep the shape they were exported with

Sixteen pixels to the block, the front towards -z, the right side at +x, the ground at 0. The seats are those of VehicleType: the eyes of who sits there are
at 1.02 blocks over them, which is what decides how high the windows are.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import Figure, drawn, hexc, mix, plain, shade  # noqa: E402

CLIENT = os.path.join(ROOT, "src", "features", "vehicles", "client")
MESH = os.path.join(CLIENT, "java", "it", "trapanimafia", "vehicles", "client", "VeicoliMesh.java")
OUT = os.path.join(CLIENT, "resources", "assets", "trapani_mafia", "textures", "entity", "veicolo")
DOC = """The vehicles as the Blockbench MCP exports them from art/blockbench/veicoli. Written by tools/gen_veicoli.py: change them there."""

TYRE, TREAD, RUBBER, CHROME, STEEL, DARK = (38, 38, 42), (28, 28, 31), (46, 46, 50), (206, 210, 214), (168, 172, 178), (58, 60, 66)
WHITE = (236, 236, 232)
# what shines in the evening has its own mark in the fourth number, one step below full: the picture of the lights is made of those pixels
LAMP, SPARK, RED, AMBER = (250, 244, 214, 254), (255, 255, 250, 254), (186, 34, 30, 254), (232, 142, 40, 254)
GLASS, STREAK = (150, 186, 204, 84), (232, 244, 248, 140)
WOOD, PLANK = (176, 132, 84), (146, 106, 66)
COLOURS = {
    "motorino": ["#C8362E", "#6FA8DC", "#8FD1B5", "#F2E2B6"],
    "utilitaria": ["#B3261E", "#E8E8E6", "#2E5FA8", "#E3B23C"],
    "motocarro": ["#7FB2D8", "#C4322C", "#4E8A4A", "#E2D6B4"],
    "autobus": ["#ECECE8", "#E88028", "#468C50", "#285096"],
    # the coach: «Autolinee Poiana» (invented) first, then the shuttle of Birgi, the trips, the coaches that stand in for the trains (phase 20 [PV-6, PV-8])
    "corriera": ["#2F6B4F", "#2F5C9A", "#A8342C", "#C08A2E"],
    # the small bus: the "pollicino" of the old town, then in the towns (phase 20 [PV-16, PV-18, PV-29]) the counter of the bank, the school bus, the shuttle of the car parks
    "minibus": ["#3E9A5A", "#2F6FB0", "#F2B619", "#C8463A"],
    # the bike of the sharing «Bici di Mare» (phase 19 [UL-25]) first, then three bikes of the town
    "bici": ["#1E8C8C", "#B8342C", "#2E3A58", "#E8E0C8"],
    # the electric scooter for hire of «Monopattini Zefiro» (phase 19 [UL-25]) first, then three of the town
    "monopattino": ["#9CCB3B", "#2A2C30", "#E6E6E2", "#B8342C"],
    # the tractors of the vineyards (phase 20 [PV-38]): red, orange, blue, green, by how old they are
    "trattore": ["#B5382C", "#D9782C", "#3E6FA8", "#4E8240"],
    # the curtains of the lorry of a player (phase 19 [UL-42]): blue, grey, red, green
    "autocarro": ["#2F5C9A", "#8C9196", "#A8342C", "#3E7A4A"],
    # the tank lorry (phase 20 [PV-14, PV-20]): the water of the Protezione civile, wine and must, oil, drinking water
    "cisterna": ["#1F4E9C", "#7A2236", "#5E7A34", "#3E8FB8"],
    # the pick-up of the country (phase 20 [PV-15]): the volunteers of the fires, the foresters, two farmers
    "fuoristrada": ["#C2352B", "#2F6B45", "#DADAD4", "#5B7FA0"],
}
FONT = {"A": "010101111101101", "F": "111100110100100", "I": "111010010010111", "N": "110101101101101", "P": "110101110100100", "R": "110101110101101", "T": "111010010010010", "U": "101101101101111",
        "X": "101101010101101", " ": "0" * 15, "S": "111100111001111", "C": "111100100100111", "O": "111101101101111", "L": "100100100100111", "G": "111100101101111",
        "D": "110101101101110", "V": "101101101101010", "B": "110101110101110", "M": "101111111101101", "E": "111100110100111",
        "Z": "111001010100111", "Q": "111101101111001"}
# the blue of the driving school (phase 19 [UL-22]): the sign on the roof and the stripe on the sides
SCHOOL_BLUE = (30, 78, 160)


def lettering(word, colour, left=0, top=0, every=None, mirrored=False):
    """A word in letters of three pixels by five, over another painter."""
    def paint(side, i, j, w, h):
        k = (w - 1 - i if mirrored else i) - left
        row = j - top
        if 0 <= row < 5 and 0 <= k < 4 * len(word) and k % 4 < 3 and FONT[word[k // 4]][row * 3 + k % 4] == "1":
            return colour
        return every(side, i, j, w, h) if callable(every) else every
    return paint


def metal(colour, top=1.07, low=0.9):
    """Painted sheet: the light from above, a bright upper edge, the lower one in the shade."""
    c = hexc(colour) if isinstance(colour, str) else colour

    def paint(side, i, j, w, h):
        if side == "up":
            return shade(c, top)
        if side == "down":
            return shade(c, 0.55)
        f = {"front": 0.99, "back": 0.93}.get(side, 1.0)
        return shade(c, f * (1.07 if j == 0 else low if j == h - 1 and h > 2 else 1.0))
    return paint


def only(sides, paint):
    """A box of which one sees some sides only."""
    return lambda side, i, j, w, h: (paint(side, i, j, w, h) if callable(paint) else paint) if side in sides else None


def glass(hole=lambda side, i, j, w, h: True, sides=("front", "back", "right", "left"), every=17):
    """Window glass, with a reflection across it."""
    return lambda side, i, j, w, h: None if side not in sides or not hole(side, i, j, w, h) else STREAK if (i + j) % every in (4, 5) else GLASS


def half(k, r):
    """Half the width of a round of radius r at the k-th row from its middle."""
    return math.floor(math.sqrt(max(0.0, r * r - (k + 0.5) ** 2)) + 0.5)


def wheel(f, bone, pivot, r, wide, hub=STEEL, cover=None, parent="body"):
    """A wheel that turns about its middle: the two round sides, and the tread in steps."""
    f.bone(bone, pivot, parent)
    x, y, z = pivot
    d = 2 * r

    def sides(side, i, j, w, h):
        if side not in ("right", "left"):
            return None
        a, b = abs(i + 0.5 - r), abs(j + 0.5 - r)
        if a > half(b - 0.5, r):
            return None
        far = math.hypot(a, b)
        if far > r * 0.62:
            return shade(TYRE, 1.25 if far > r * 0.86 and (i + j) % 3 == 0 else 1.0)
        if far > r * 0.5:
            return shade(hub, 0.62)
        if cover:
            return shade(cover, 1.1 if far < r * 0.2 else 1.0)
        return shade(hub, 0.5) if (i + j) % 2 and far > r * 0.22 else shade(hub, 1.08)
    f.box(bone, bone + "_fianchi", (x - wide / 2, y - r, z - r), (wide, d, d), sides)
    seen = set()
    for k in range(r):
        band = (2 * (k + 1), 2 * half(k, r))
        if band[1] not in seen:
            seen.add(band[1])
            high = 2 * max(n + 1 for n in range(r) if half(n, r) == half(k, r))
            f.box(bone, bone + "_battistrada_%d" % k, (x - wide / 2, y - high / 2, z - band[1] / 2), (wide, high, band[1]),
                  lambda side, i, j, w, h: None if side in ("right", "left") else TREAD if (i + j) % 2 else TYRE, -0.03)


def person(f, bone, at, skin, hair, shirt, parent="body", reach=62, helmet=None, cap=None, vest=False, legs=False, moustache=False, trousers=(58, 66, 96), arms=True):
    """Who is at the wheel: the body from the hips at the point at, the arms ahead (or none, for who makes them: mezzi_comuni.mani)."""
    x, y, z = at
    skin, hair, shirt = hexc(skin), hexc(hair), hexc(shirt)
    f.bone(bone, (x, y, z), parent)
    neck = lambda side, i, j, w, h: vest and (j < 2 and (i in (0, w - 1) or side in ("front", "back") and 2 < i < 5 and j < 2))  # noqa: E731
    f.box(bone, bone + "_busto", (x - 4, y, z - 2), (8, 9, 4), lambda side, i, j, w, h: shade(skin, 0.94) if neck(side, i, j, w, h) or side == "up" and 2 < i < 5 else shade(shirt, {"up": 1.05, "back": 0.93}.get(side, 1.0) * (0.92 if j == h - 1 else 1)))
    eyes = {"h": hair, "s": skin, "b": shade(hair, 0.8), "w": (238, 236, 230), "e": (64, 46, 34), "n": shade(skin, 0.86), "m": hair if moustache else shade(skin, 0.7), "r": shade(skin, 0.94)}
    face = ["hhhhhhhh", "hhhhhhhh", "hssssssh", "sbbssbbs", "swessews", "rssnnssr", "rsmmmmsr" if moustache else "rssmmssr", "srssssrs"]

    def head(side, i, j, w, h):
        if side == "front":
            return eyes[face[j][i]]
        if side == "up":
            return shade(hair, 1.08)
        if side == "down":
            return shade(skin, 0.8)
        if side == "back":
            return hair if j < 6 else shade(skin, 0.92)
        return hair if j < 3 or i < 3 and j < 5 else shade(skin, 0.82) if (i, j) in ((3, 4), (3, 5)) else skin
    f.box(bone, bone + "_testa", (x - 4, y + 9, z - 4), (8, 8, 8), head)
    if helmet:
        c = hexc(helmet)
        f.box(bone, bone + "_casco", (x - 4, y + 10, z - 4), (8, 7, 8), lambda side, i, j, w, h: None if side == "down" or side == "front" and j > 2 and 0 < i < w - 1 else shade(c, 1.1 if side == "up" else 1.0) if not (side in ("right", "left") and j == 3) else shade(c, 0.7), 0.7)
        f.box(bone, bone + "_visiera", (x - 4, y + 14, z - 6), (8, 1, 2), plain(DARK))
    if cap:
        c = hexc(cap)
        f.box(bone, bone + "_cappello", (x - 4, y + 14, z - 4), (8, 4, 8), lambda side, i, j, w, h: None if side == "down" else shade(c, 1.08 if side == "up" else 0.86 if j == h - 1 else 1.0), 0.45)
        f.box(bone, bone + "_tesa", (x - 4, y + 14, z - 7), (8, 1, 3), plain(c))
    for name, s in (("destro", 1), ("sinistro", -1)):
        if arms:
            arm = f.bone(bone + "_braccio_" + name, (x + s * 5, y + 8, z), bone, (reach, 0, s * 7))
            f.box(arm, arm + "_manica", (x + s * 5 - 1.5, y - 0.5, z - 1.5), (3, 9, 3), lambda side, i, j, w, h: shade(skin, 0.96) if j > (2 if not vest else -1) or side == "down" else shirt)
        if legs:
            leg = f.bone(bone + "_gamba_" + name, (x + s * 2, y + 1, z), bone, (78, 0, -s * 8))
            f.box(leg, leg + "_coscia", (x + s * 2 - 1.5, y - 6, z - 1.5), (3, 8, 3), plain(trousers))
            shin = f.bone(bone + "_stinco_" + name, (x + s * 2.6, y + 1.6, z - 7), bone)
            f.box(shin, shin + "_stinco", (x + s * 2.6 - 1.5, y - 5.4, z - 8.4), (3, 7, 3), lambda side, i, j, w, h: shade(trousers, 0.94))
            f.box(shin, shin + "_scarpa", (x + s * 2.6 - 1.5, y - 6.4, z - 10.4), (3, 1, 5), plain(WHITE))


DRIVERS = [dict(skin="#E0B48E", hair="#3A2A20", shirt="#4A6C96"), dict(skin="#CFA078", hair="#6A6A6C", shirt="#A8443A", moustache=True), dict(skin="#B88660", hair="#241C18", shirt="#E4E2DA"),
           dict(skin="#E6BE98", hair="#7A4E28", shirt="#5C8456")]


# ---------------------------------------------------------------- the three-wheeler

def crate(f, bone, name, at, fruit, light, bumps, look="tondi"):
    """An open crate full of something, with some pieces on top of the others."""
    x, y, z = at
    wood = lambda side, i, j, w, h: None if side == "up" and 0 < i < w - 1 and 0 < j < h - 1 else shade(PLANK if j == 1 and side != "up" else WOOD, {"right": 0.95, "left": 0.95, "down": 0.7}.get(side, 1.0))  # noqa: E731
    f.box(bone, name, at, (9, 3, 7), wood)

    def full(side, i, j, w, h):
        if side != "up":
            return None
        if look == "lunghi":
            return shade(light if j % 3 == 1 else fruit, 0.8 if j % 3 == 2 else 1.0)
        a, b = i % 3, (j + (i // 3) % 2) % 3
        return light if (a, b) == (0, 0) else shade(fruit, 0.72) if (a, b) == (2, 2) else fruit
    f.box(bone, name + "_pieno", (x + 1, y + 1.4, z + 1), (7, 1, 5), full)
    for k, (bx, bz, size) in enumerate(bumps):
        f.box(bone, name + "_frutto_%d" % k, (x + bx, y + 2.2, z + bz), size, lambda side, i, j, w, h: light if side == "up" and (i, j) == (0, 0) or side == "front" and i == 0 and j == 0 else shade(fruit, 1.0 if side == "up" else 0.9))


GOODS = {  # fruit, light, what lies on top, how the rest looks
    "arance": ((232, 132, 32), (252, 176, 74), [(1.4, 1.5, (2, 2, 2)), (4.2, 3.4, (2, 2, 2)), (6.2, 1.2, (2, 2, 2))]), "limoni": ((238, 206, 62), (254, 238, 130), [(2, 2, (3, 2, 2)), (5, 3.6, (2, 2, 2))]),
    "pomodori": ((204, 46, 34), (240, 96, 74), [(1.4, 3.4, (2, 2, 2)), (3.8, 1.4, (2, 2, 2)), (6, 3, (2, 2, 2))]), "melanzane": ((74, 42, 92), (122, 78, 146), [(1.4, 1.4, (3, 2, 5)), (5, 1, (2, 2, 4))], "lunghi"),
    "meloni": ((232, 196, 58), (250, 226, 112), [(1, 1, (4, 3, 5)), (5, 1.4, (3, 3, 5))], "lunghi"), "zucchine": ((84, 128, 58), (136, 178, 92), [(1.2, 1.4, (2, 1, 5)), (4.4, 1, (2, 2, 5))], "lunghi"),
}


def bancarella(f):
    """What the three-wheeler of the street vendor carries, and himself at the wheel."""
    # the street vendor: he is shown in place of the other, with his load
    person(f, "venditore", (0, 7, -11), "#C08C62", "#2C221C", "#F2F0E8", vest=True, cap="#B8342C", moustache=True)
    f.bone("load", (0, 9, 0), "body")
    f.box("load", "cassette_sotto", (-9, 9, -3), (18, 6, 21), lambda side, i, j, w, h: shade(PLANK if side == "up" or j % 3 == 2 or i % 7 == 0 else WOOD, 0.9))
    goods = list(GOODS)
    for s, side in ((1, "destra"), (-1, "sinistra")):
        row = f.bone("fila_" + side, (s * 0.5, 15, 0), "load", (0, 0, -s * 13))
        for n in range(3):
            name = goods[n if s > 0 else 3 + n]
            crate(f, row, name, (0.5 if s > 0 else -9.5, 15, -3.5 + 7 * n), *GOODS[name])
            price = ["wwwwwww", "wkwwkkw", "wkwkkww", "wkwkkww", "wkwwkkw", "wwwwwww"] if n % 2 else ["wwwwwww", "wkkwkkw", "wwkkkww", "wkwkkww", "wkkwkkw", "wwwwwww"]
            f.box(row, "prezzo_%s_%d" % (side, n), (s * 4.6, 17.6, -3.6 + 7 * n), (0, 6, 7), lambda sd, i, j, w, h, p=price, s=s: None if sd not in ("right", "left") else hexc("#B42A24") if p[j][i if sd == "right" else w - 1 - i] == "k" else hexc("#F6F2E2"))
    for s, side in ((1, "destra"), (-1, "sinistra")):
        board = lambda sd, i, j, w, h: (52, 112, 66) if j in (0, h - 1) or i in (0, w - 1) else (246, 240, 222)  # noqa: E731
        f.box("load", "insegna_" + side, (s * 11.3 - 0.5, 8.5, -5), (1, 7, 25), lettering("FRUTTA", (188, 40, 34), 1, 1, board, mirrored=s < 0))
    f.box("load", "bilancia", (-3, 15, 14.5), (6, 3, 4), lambda side, i, j, w, h: (40, 60, 48) if side == "back" and j == 1 and 0 < i < w - 1 else (206, 60, 50) if side != "up" else CHROME)
    f.box("load", "piatto", (-4, 18.4, 13.8), (8, 1, 5), plain(CHROME))
    f.box("load", "staffa", (-1, 27, -14), (2, 2, 2), plain(DARK))
    f.box("load", "altoparlante_dietro", (-1.5, 28, -14), (3, 3, 4), plain(STEEL))
    f.box("load", "altoparlante_mezzo", (-2.5, 27, -16), (5, 5, 2), plain((196, 200, 204)))
    f.box("load", "altoparlante_bocca", (-3.5, 26, -18), (7, 7, 2), lambda side, i, j, w, h: ((64, 66, 70) if 2 < i < 4 and 2 < j < 4 else (40, 41, 45)) if side == "front" and 0 < i < w - 1 and 0 < j < h - 1 else (214, 216, 220))
    # opened when he stops
    f.bone("ombrellone", (0, 9, 17), "body")
    f.box("ombrellone", "asta", (-0.5, 9, 17), (1, 28, 1), plain(WHITE))
    stripes = lambda side, i, j, w, h: None if side == "down" and False else shade(hexc("#C23A32") if (i // 3 if side in ("up", "down", "front", "back") else j) % 2 else hexc("#F4EFE0"), 0.72 if side == "down" else 1.0)  # noqa: E731
    for n, (wide, y, high) in enumerate(((24, 35, 2), (16, 37, 2), (8, 39, 1))):
        f.box("ombrellone", "telo_%d" % n, (-wide / 2, y, 17.5 - wide / 2), (wide, high, wide), stripes)
    return f


def motocarro(colour, k):
    f = Figure(2201, 256, 256, 0.022)
    c = hexc(colour)
    paint = metal(c)
    f.bone("body", (0, 0, 0))
    # under the bed, and the bed
    f.box("body", "telaio", (-4, 4, -8), (8, 2, 27), plain(DARK))
    f.box("body", "serbatoio", (5, 3, -3), (4, 4, 6), plain(STEEL))
    f.box("body", "marmitta", (-8, 2.5, 13), (2, 2, 8), lambda side, i, j, w, h: (24, 24, 26) if side == "back" else shade(STEEL, 0.8))
    f.box("body", "pianale", (-11, 8, -5), (22, 1, 25), lambda side, i, j, w, h: shade(PLANK if i % 4 == 3 else WOOD, 0.94 + 0.05 * ((i // 4 + j // 7) % 2)) if side == "up" else shade(c, 0.5 if side == "down" else 0.84))

    def boards(side, i, j, w, h):
        if side in ("right", "left"):
            return shade(c, 1.1 if j == 0 else 0.84 if i % 6 == 0 else 1.05 if i % 6 == 1 else 0.96 if j == h - 1 else 1.0)
        return shade(c, 1.1 if side == "up" else 0.92)
    f.pair("body", "sponda", (10, 9, -5), (1, 6, 25), boards)
    f.box("body", "testata", (-10, 9, -5), (20, 8, 1), lambda side, i, j, w, h: None if side in ("front", "back") and j < 3 and i % 4 in (1, 2, 3) and j > 0 else paint(side, i, j, w, h))
    f.box("body", "ribalta", (-10, 9, 19), (20, 6, 1), lambda side, i, j, w, h: CHROME if side == "back" and j in (1, 2) and i in (1, w - 2) else boards("right" if side == "back" else side, i + 1, j, w, h))
    f.pair("body", "parafango", (8.5, 6, 6), (3, 2, 12), lambda side, i, j, w, h: shade(RUBBER, 1.15 if side == "up" else 0.9))
    f.pair("body", "fanalino", (7, 5.5, 19.4), (3, 2, 1), lambda side, i, j, w, h: (AMBER if i == 0 else RED) if side == "back" else shade(RUBBER, 0.9))
    f.box("body", "targa", (-3, 5, 19.6), (6, 3, 0), lambda side, i, j, w, h: (52, 60, 92) if i in (0, w - 1) else WHITE)
    wheel(f, "front_wheel", (0, 4, -17), 4, 3)
    wheel(f, "wheel_rl", (-9.5, 4, 12), 4, 3)
    wheel(f, "wheel_rr", (9.5, 4, 12), 4, 3)
    # the cabin: what one sees through is in the other bone, with the glass
    f.bone("cabin", (0, 4, -14), "body")
    f.bone("vetri", (0, 4, -14), "body")

    def doors(side, i, j, w, h):
        if side in ("right", "left"):  # the door, with its handle behind
            if i in (2, 12) and j < 9 or j == 9 and 2 <= i <= 12:
                return shade(c, 0.78)
            if j == 2 and i in (3, 4):
                return shade(CHROME, 0.9)
            if j == 5 and 2 < i < 12:
                return shade(c, 1.1)
        if side == "up":
            return RUBBER
        return paint(side, i, j, w, h)
    f.box("cabin", "cabina_sotto", (-10, 4, -20), (20, 10, 14), doors)

    def nose(side, i, j, w, h):
        if side == "front":
            if j in (5, 6) and 5 <= i <= w - 6:
                return DARK if i % 2 else shade(c, 0.7)  # the air intake
            if j == 2:
                return shade(c, 1.12)
        return paint(side, i, j, w, h)
    f.box("cabin", "muso", (-8, 4.5, -23), (16, 9, 3), nose)
    f.box("cabin", "muso_punta", (-5, 5, -24), (10, 7, 1), lambda side, i, j, w, h: shade(c, 1.12 if j == 2 else 1.02) if side == "front" and j not in (4, 5) else DARK if side == "front" and i % 2 else paint(side, i, j, w, h))
    for name, s in (("destro", 1), ("sinistro", -1)):
        f.box("cabin", "faro_" + name, (s * 6.5 - 1.5, 9, -24), (3, 3, 1), lambda side, i, j, w, h: (LAMP if (i, j) != (0, 0) else SPARK) if side == "front" else CHROME, 0.12)
        f.box("cabin", "freccia_" + name, (s * 8 - 1, 6.5, -23.6), (2, 1, 1), lambda side, i, j, w, h: AMBER)
        f.box("cabin", "specchio_" + name, (s * 12 - 1, 16, -20.5), (2, 4, 1), lambda side, i, j, w, h: (190, 210, 220) if side == "back" else RUBBER)
        f.box("cabin", "braccetto_" + name, (s * 10.5 - 0.5, 17, -20.5), (1, 1, 1), plain(RUBBER))
    f.box("cabin", "parafango_davanti", (-3, 4, -23.5), (6, 4, 10), lambda side, i, j, w, h: None if side == "down" else shade(c, 0.9))
    lean = (7, 0, 0)
    f.bone("parabrezza", (0, 14, -20), "cabin", lean)
    f.box("parabrezza", "cornice", (-10, 14, -20.5), (20, 11, 1), lambda side, i, j, w, h: None if side in ("front", "back") and 1 < i < w - 2 and 0 < j < h - 1 else paint(side, i, j, w, h))
    f.box("parabrezza", "tergi", (-6, 15, -20.9), (9, 1, 0), lambda side, i, j, w, h: TREAD)
    f.bone("vetro_davanti", (0, 14, -20), "vetri", lean)
    f.box("vetro_davanti", "vetro_parabrezza", (-8, 15, -20), (16, 9, 0), glass())

    def window(side, i, j, w, h):  # of the doors: the front edge leans as the windscreen does
        return 2 <= i < w - 2 - (h - j) // 6 and 1 <= j < h

    def frame(side, i, j, w, h):
        if side in ("right", "left"):
            return None if window(side, i, j, w, h) or i >= w - (h - j) // 6 else paint(side, i, j, w, h)
        return None if side == "down" else paint(side, i, j, w, h) if side != "front" else None
    f.pair("cabin", "montanti", (9, 14, -20), (1, 11, 14), frame)
    f.pair("vetri", "vetro_porta", (9.5, 14, -20), (0, 11, 14), glass(window))
    f.box("cabin", "dietro", (-9, 14, -7), (18, 11, 1), lambda side, i, j, w, h: None if side in ("front", "back") and 3 < i < w - 4 and 1 < j < 8 else paint(side, i, j, w, h))
    f.box("vetri", "vetro_dietro", (-5, 17, -6.5), (10, 6, 0), glass())
    f.box("cabin", "tetto", (-10, 25, -19.5), (20, 1, 14), lambda side, i, j, w, h: shade(c, 0.8) if side == "down" else paint(side, i, j, w, h))
    f.box("cabin", "tetto_sopra", (-9, 26, -18.5), (18, 1, 12), lambda side, i, j, w, h: None if side == "down" else shade(c, 1.12 if side == "up" and i % 5 else 1.0))
    # inside
    f.box("cabin", "cruscotto", (-9, 13, -20), (18, 2, 2), lambda side, i, j, w, h: (214, 220, 206) if side == "back" and j == 0 and w // 2 - 2 <= i <= w // 2 + 1 else RUBBER)
    f.box("cabin", "piantone", (-0.5, 12, -17.6), (1, 5, 1), plain(STEEL))
    f.box("cabin", "manubrio", (-6, 16.6, -17.4), (12, 1, 1), lambda side, i, j, w, h: TREAD if i < 3 or i > w - 4 else CHROME)
    f.box("cabin", "sedile", (-8, 13.2, -9.2), (16, 6, 1), lambda side, i, j, w, h: shade((92, 62, 44), 0.86 if i % 4 == 0 else 1.0))
    d = DRIVERS[k % 4]
    person(f, "driver", (0, 7, -11), **d)
    return bancarella(f)


# ---------------------------------------------------------------- the scooter

def motorino(colour, k):
    f = Figure(2202, 128, 128, 0.022)
    c = hexc(colour)
    paint = metal(c)
    leather = hexc("#4A3226")
    f.bone("body", (0, 0, 0))
    wheel(f, "front_wheel", (0, 3, -11), 3, 2, CHROME)
    wheel(f, "rear_wheel", (0, 3, 10), 3, 2, CHROME)
    f.box("body", "pedana", (-4, 4, -8), (8, 1, 11), lambda side, i, j, w, h: RUBBER if side == "up" and i % 2 else shade(c, 0.9))
    f.box("body", "tunnel", (-1, 5, -7), (2, 1, 9), paint)
    round_top = lambda side, i, j, w, h: None if side in ("front", "back") and (j == 0 and i in (0, w - 1)) else CHROME if side == "front" and i in (0, w - 1) else shade(c, 0.86) if side == "back" else paint(side, i, j, w, h)  # noqa: E731
    f.bone("scudo", (0, 5, -8), "body", (10, 0, 0))
    f.box("scudo", "scudo_davanti", (-4, 5, -8.5), (8, 11, 1), round_top)
    f.box("scudo", "cresta", (-1, 6, -9.2), (2, 10, 1), lambda side, i, j, w, h: DARK if side == "front" and 5 < j < 8 else shade(c, 1.1))
    f.box("scudo", "bauletto", (-3, 8, -7.4), (6, 4, 2), lambda side, i, j, w, h: CHROME if side == "back" and (i, j) == (3, 1) else shade(c, 0.94))
    f.box("body", "parafango_davanti", (-1.5, 4, -14), (3, 3, 6), lambda side, i, j, w, h: None if side == "down" else paint(side, i, j, w, h))
    # what the hands hold
    f.bone("sterzo", (0, 15, -9), "body", (10, 0, 0))
    f.box("sterzo", "testa", (-2, 15.5, -10.5), (4, 3, 3), paint)
    f.box("sterzo", "faro", (-1.5, 15.6, -11.2), (3, 3, 1), lambda side, i, j, w, h: (LAMP if (i, j) != (0, 0) else SPARK) if side == "front" else CHROME, 0.1)
    f.box("sterzo", "manubrio", (-6, 17, -9.4), (12, 1, 1), lambda side, i, j, w, h: TREAD if i < 3 or i > w - 4 else CHROME)
    for name, s in (("destro", 1), ("sinistro", -1)):
        f.box("sterzo", "stelo_" + name, (s * 4 - 0.5, 18, -9.4), (1, 3, 1), plain(CHROME), -0.28)
        f.box("sterzo", "specchio_" + name, (s * 5 - 1.5, 20.6, -9.4), (3, 2, 1), lambda side, i, j, w, h: (190, 210, 220) if side == "back" else CHROME, -0.1)
        f.box("sterzo", "leva_" + name, (s * 4.5 - 1.5, 16.6, -10.3), (3, 1, 1), plain(CHROME), -0.3)
    # the engine under its round sides, the saddle
    f.box("body", "scocca", (-3, 5, 2), (6, 6, 11), paint)
    cowl = lambda side, i, j, w, h: None if side in ("right", "left") and (j == 0 and i in (0, 1, w - 1) or j == h - 1 and i in (0, w - 1)) else shade(c, 1.12) if side in ("right", "left") and j == 1 else DARK if side in ("right", "left") and j == 4 and 3 <= i <= 6 and i % 2 else paint(side, i, j, w, h)  # noqa: E731
    f.pair("body", "fianco", (2.6, 4, 3), (2, 6, 10), cowl)
    f.box("body", "sella", (-3, 11, 1), (6, 2, 12), lambda side, i, j, w, h: shade(leather, 1.35) if side == "up" and (i in (0, w - 1) or j == 5) else shade(leather, 1.12 if side == "up" else 0.9))
    f.box("body", "maniglione", (-2, 12, 13), (4, 1, 1), plain(CHROME), -0.15)
    f.box("body", "fanalino", (-1.5, 8, 12.8), (3, 2, 1), lambda side, i, j, w, h: RED if side == "back" else CHROME)
    f.box("body", "targa", (-2, 4.4, 13.4), (4, 3, 0), lambda side, i, j, w, h: WHITE)
    f.box("body", "marmitta", (2, 2, 4), (2, 2, 8), lambda side, i, j, w, h: (24, 24, 26) if side == "back" else shade(STEEL, 0.9))
    f.box("body", "cavalletto", (-3, 1, 1.5), (1, 4, 1), plain(STEEL), -0.2)
    d = dict(DRIVERS[k % 4])
    person(f, "driver", (0, 12, 4), reach=66, helmet=["#E8E4DA", "#2E3A58", "#B8342C", "#3C3C40"][k % 4], legs=True, **d)
    return f


# ---------------------------------------------------------------- the bicycle (phase 19 [UL-25])

def spoked(f, bone, pivot, r, hub=CHROME, parent="body"):
    """A bicycle wheel that turns about its middle: the black tyre, the silver rim, the spokes one sees through, the hub."""
    f.bone(bone, pivot, parent)
    x, y, z = pivot
    d = 2 * r

    def sides(side, i, j, w, h):
        if side not in ("right", "left"):
            return None
        a, b = i + 0.5 - r, j + 0.5 - r
        far = math.hypot(a, b)
        if far > r:
            return None
        if far > r * 0.8:
            return shade(TYRE, 1.2 if (i + j) % 4 == 0 else 1.0)
        if far > r * 0.66:
            return shade(hub, 0.9)
        if far < r * 0.2:
            return shade(hub, 1.1)
        angle = math.degrees(math.atan2(b, a)) % 45
        return shade(hub, 0.8) if angle < 9 or angle > 36 else None
    f.box(bone, bone + "_fianchi", (x - 0.5, y - r, z - r), (1, d, d), sides)
    f.box(bone, bone + "_mozzo", (x - 1, y - 0.5, z - 0.5), (2, 1, 1), plain(hub))


def tube(f, bone, a, b, size, paint, parent="body"):
    """A straight tube of the frame from the point a to the point b, as a box turned about a."""
    ax, ay, az = a
    bx, by, bz = b
    length = math.hypot(by - ay, bz - az)
    tilt = math.degrees(math.atan2(by - ay, bz - az))
    f.bone(bone, a, parent, (-tilt, 0, 0))
    f.box(bone, bone + "_tubo", (ax - size / 2, ay - size / 2, az), (size, size, max(1, round(length))), paint, -0.15 if size == 1 else 0)


def leg(f, parent, name, hip, foot, trousers, shoe=WHITE, thigh=7.0, shin=8.5):
    """A leg from the hip to a foot on its pedal, bent at the knee forward, in the plane of the bike: the thigh and the shin as boxes turned about the
    hip and the knee."""
    x, hy, hz = hip
    fy, fz = foot
    dy, dz = fy - hy, fz - hz
    d = min(math.hypot(dy, dz), thigh + shin - 0.01)
    # the knee: forward of the line from the hip to the foot
    a = math.acos(max(-1.0, min(1.0, (thigh * thigh + d * d - shin * shin) / (2 * thigh * d))))
    base = math.atan2(dz, dy)
    knee_angle = base - a if dz <= 0 else base + a
    ky, kz = hy + thigh * math.cos(knee_angle), hz + thigh * math.sin(knee_angle)
    # boxes hang down from their pivot (-y); turning about x by t moves the end to (cos t * -len, sin t * ...): match the hanging direction
    t_thigh = math.degrees(math.atan2(-(kz - hz), -(ky - hy)))
    t_shin = math.degrees(math.atan2(-(fz - kz), -(fy - ky)))
    b1 = f.bone(parent + "_coscia_" + name, (x, hy, hz), parent, (t_thigh, 0, 0))
    f.box(b1, b1 + "_box", (x - 1.5, hy - round(thigh), hz - 1.5), (3, round(thigh), 3), plain(trousers))
    b2 = f.bone(parent + "_stinco_" + name, (x, ky, kz), parent, (t_shin, 0, 0))
    f.box(b2, b2 + "_box", (x - 1.5, ky - round(shin), kz - 1.5), (3, round(shin), 3), lambda side, i, j, w, h: shade(trousers, 0.94) if j < h - 1 else shoe)


def bici(colour, k):
    f = Figure(2206, 128, 128, 0.018)
    c = hexc(colour)
    frame = lambda side, i, j, w, h: shade(c, {"up": 1.12, "down": 0.8}.get(side, 1.0))  # noqa: E731
    leather = hexc("#6A4428")
    f.bone("body", (0, 0, 0))
    spoked(f, "front_wheel", (0, 5, -9), 5)
    spoked(f, "rear_wheel", (0, 5, 9), 5)
    bb, head_low, head_high, seat_top, rear = (0, 4.5, 1), (0, 11.5, -6.8), (0, 15, -6.2), (0, 15, 3.4), (0, 5, 9)
    # the frame without the bar, so that anybody gets on: low down tube in two pieces, the seat tube, the stays to the back wheel
    tube(f, "tubo_giu_alto", head_low, (0, 6.2, -2.6), 1, frame)
    tube(f, "tubo_giu_basso", (0, 6.2, -2.6), bb, 1, frame)
    tube(f, "tubo_sella", bb, seat_top, 1, frame)
    tube(f, "foderi_bassi", bb, rear, 1, frame)
    tube(f, "foderi_alti", rear, (0, 13.4, 3.2), 1, frame)
    tube(f, "cannotto", head_low, head_high, 2, frame)
    for name, s in (("destra", 1), ("sinistra", -1)):
        f.bone("forcella_" + name, (s * 1.0, 11.5, -6.8), "body", (-12, 0, 0))
        f.box("forcella_" + name, "forcella_" + name + "_lama", (s * 1.0 - 0.5, 4.5, -7.3), (1, 7, 1), frame, -0.2)
        f.box("body", "parafango_dietro_" + name, (s * 0.9 - 0.5, 10, 5.5), (1, 1, 7), frame, -0.25)
    # the mudguards over the wheels, the chain guard, the kickstand
    f.box("body", "parafango_davanti", (-1.5, 10.2, -12.5), (3, 1, 7), frame, -0.25)
    f.box("body", "parafango_dietro", (-1.5, 10.4, 5.5), (3, 1, 8), frame, -0.25)
    f.box("body", "copricatena", (1.0, 3.2, 0.5), (1, 3, 9), lambda side, i, j, w, h: shade(c, 0.88) if side == "right" and j == 0 else frame(side, i, j, w, h), -0.25)
    f.box("body", "cavalletto", (-2, 1, 6.5), (1, 4, 1), plain(STEEL), -0.3)
    # the cranks and the pedals, at rest as when one lets the bike run
    f.bone("pedali", bb, "body")
    for name, s, up in (("destro", 1, 1), ("sinistro", -1, -1)):
        f.box("pedali", "pedivella_" + name, (s * 1.6 - 0.5, 4.5 if up > 0 else 1.5, 0.5), (1, 3, 1), plain(CHROME), -0.15)
        f.box("pedali", "pedale_" + name, (s * 2.6 - 1, 7.0 if up > 0 else 1.0, 0), (2, 1, 2), plain(DARK), -0.2)
    f.box("pedali", "corona", (0.9, 3, -0.5), (1, 3, 3), plain(STEEL), -0.3)
    # the handlebar swept back as on the old town bikes, the grips, the bell; the sprung leather saddle
    f.box("body", "attacco", (-0.5, 15, -6.7), (1, 2, 1), plain(CHROME))
    f.box("body", "manubrio", (-5, 17, -6.2), (10, 1, 1), plain(CHROME), -0.15)
    for name, s in (("destra", 1), ("sinistra", -1)):
        f.box("body", "piega_" + name, (s * 4.6 - 0.5, 17, -6.0), (1, 1, 3), plain(CHROME), -0.15)
        f.box("body", "manopola_" + name, (s * 4.6 - 0.5, 17, -3.4), (1, 1, 2), plain(hexc("#3A2A20")), 0.05)
    f.box("body", "campanello", (2.2, 17.6, -6.4), (1, 1, 1), plain(CHROME), -0.2)
    f.box("body", "reggisella", (-0.5, 15, 3.0), (1, 2, 1), plain(CHROME), -0.2)
    f.box("body", "sella", (-1.5, 16.6, 1.6), (3, 1, 5), lambda side, i, j, w, h: shade(leather, 1.25 if side == "up" and j in (0, h - 1) else 1.08 if side == "up" else 0.86), 0.1)
    for n, x in enumerate((-1.2, 0.2)):
        f.box("body", "molla_%d" % n, (x, 15.6, 5.2), (1, 1, 1), plain(STEEL), -0.3)
    # the wicker basket on the front with the lamp, the rack at the back, the red light
    def wicker(side, i, j, w, h):
        if side == "down":
            return shade(hexc("#8A6234"), 0.8)
        if side == "up":
            return None
        if k == 0 and side == "front" and 1 <= j <= 5 and 0 < i < w - 1:
            return lettering("BICI", c, 1, 1, WHITE)(side, i - 0, j, w, h)
        return shade(hexc("#B08A52"), 1.1 if (i + j) % 2 == 0 else 0.92 if j % 2 == 0 else 1.0)
    f.box("body", "cestino", (-3.5, 11, -12.6), (7, 5, 5), wicker)
    for n, x in enumerate((-2.5, 1.5)):
        f.box("body", "staffa_cestino_%d" % n, (x, 5, -10), (1, 6, 1), plain(STEEL), -0.35)
    f.box("body", "fanale", (-1.5, 11.2, -13.4), (3, 3, 1), lambda side, i, j, w, h: (LAMP if (i, j) != (1, 1) else SPARK) if side == "front" else CHROME, -0.35)
    f.box("body", "portapacchi", (-2, 12.2, 6), (4, 1, 6), lambda side, i, j, w, h: shade(STEEL, 1.1 if side == "up" and i % 2 == 0 else 0.9), -0.3)
    f.box("body", "catarifrangente", (-1, 11, 12.2), (2, 1, 1), lambda side, i, j, w, h: RED if side == "back" else DARK, -0.3)
    # the box of the sharing, with its lock and the plate of the service: the others have its place in the sheet and nothing in it (the shape is one for all)
    f.box("body", "box_noleggio", (-2, 13, 6.5), (4, 3, 5), lambda side, i, j, w, h: None if k else WHITE if side in ("right", "left") and j == 1 else shade(c, 1.05))
    d = dict(DRIVERS[(k + 1) % 4])
    person(f, "driver", (0, 16.6, 3.2), reach=41, **d)
    trousers = [(58, 66, 96), (70, 70, 74), (150, 130, 100), (52, 58, 84)][k % 4]
    # the feet on the pedals: the right one up ahead, the left one down
    leg(f, "driver", "destra", (2, 17.4, 3.2), (7.5, 1.6), trousers)
    leg(f, "driver", "sinistra", (-2, 17.4, 3.2), (1.6, 0.4), trousers)
    return f


def monopattino(colour, k):
    """The electric scooter: small solid wheels, the deck with its grip, the folding stem, the handlebar with the display, the lamp, the box of the hire."""
    f = Figure(2210, 128, 128, 0.018)
    c = hexc(colour)
    paint = lambda side, i, j, w, h: shade(c, {"up": 1.12, "down": 0.78}.get(side, 1.0))  # noqa: E731
    f.bone("body", (0, 0, 0))
    wheel(f, "front_wheel", (0, 2, -8), 2, 1, hub=c)
    wheel(f, "rear_wheel", (0, 2, 8), 2, 1, hub=c)
    f.box("body", "pedana", (-2, 2, -5), (4, 1, 11), lambda side, i, j, w, h: shade((38, 38, 42), 1.25 if (i + j) % 2 else 0.95) if side == "up" else paint(side, i, j, w, h))
    f.box("body", "batteria", (-1, 1, -3), (2, 1, 8), plain(DARK), -0.1)
    f.box("body", "forcella_dietro", (-1, 2, 6), (2, 1, 2), plain(DARK), -0.2)
    f.box("body", "parafango_dietro", (-1, 4, 6), (2, 1, 4), paint, -0.2)
    f.box("body", "luce_dietro", (-1, 4, 10), (2, 1, 1), lambda side, i, j, w, h: RED if side == "back" else DARK, -0.25)
    f.box("body", "cavalletto", (-2, 0, 3), (1, 2, 1), plain(STEEL), -0.3)
    tube(f, "collo", (0, 3, -5), (0, 5, -7.6), 2, paint)
    f.box("body", "parafango_davanti", (-1, 4, -10), (2, 1, 3), paint, -0.2)
    for name, x in (("destra", 0.8), ("sinistra", -1.8)):
        f.box("body", "forcella_" + name, (x, 2, -9), (1, 3, 1), plain(DARK), -0.25)
    f.bone("piantone", (0, 5, -7.6), "body", (-8, 0, 0))
    f.box("piantone", "piantone_tubo", (-1, 5, -8.6), (2, 14, 2), lambda side, i, j, w, h: WHITE if k == 0 and side == "front" and 3 <= j <= 8 else paint(side, i, j, w, h), -0.2)
    f.box("piantone", "manubrio", (-5, 19, -8.1), (10, 1, 1), plain(DARK))
    for name, x in (("destra", 3), ("sinistra", -6)):
        f.box("piantone", "manopola_" + name, (x, 19, -8.1), (3, 1, 1), plain((26, 26, 28)), 0.15)
    f.box("piantone", "schermo", (-1, 20, -8.4), (2, 1, 2), lambda side, i, j, w, h: (120, 210, 230) if side == "up" else DARK, -0.1)
    f.box("piantone", "fanale", (-1, 15, -9.4), (2, 2, 1), lambda side, i, j, w, h: (LAMP if (i, j) != (0, 0) else SPARK) if side == "front" else DARK, -0.1)
    # the box of the hire on the stem, with the helmet in it, and its plate: nothing in their place on the others
    f.box("piantone", "bauletto", (-2, 9, -11.4), (4, 5, 3), lambda side, i, j, w, h: None if k else WHITE if side == "front" and j == 2 else shade(c, 1.05 if side != "down" else 0.75))
    f.box("body", "targa", (-1, 1, 10), (2, 2, 1), lambda side, i, j, w, h: None if k else WHITE if side == "back" else DARK, -0.3)
    d = dict(DRIVERS[k % 4])
    trousers = [(70, 70, 74), (58, 66, 96), (52, 58, 84), (150, 130, 100)][k % 4]
    person(f, "driver", (0, 15, 0.4), reach=64, helmet=["#E6E6E2", "#2A2C30", "#3A6EA8", "#E6E6E2"][k % 4], **d)
    # on their feet, one ahead of the other
    f.box("driver", "driver_gamba_destra", (-1, 4, -2), (3, 12, 3), plain(trousers))
    f.box("driver", "driver_gamba_sinistra", (-2, 4, 1), (3, 12, 3), lambda side, i, j, w, h: shade(trousers, 0.94))
    f.box("driver", "driver_scarpa_destra", (-1, 3, -4), (3, 1, 5), plain(WHITE))
    f.box("driver", "driver_scarpa_sinistra", (-2, 3, 1), (3, 1, 4), plain(WHITE))
    return f


# ---------------------------------------------------------------- the small car

def utilitaria(colour, k):
    f = Figure(2203, 256, 256, 0.018)
    c = hexc(colour)
    paint = metal(c)
    plastic = (64, 66, 70)
    f.bone("body", (0, 0, 0))

    def arch(i, j, h, centre, y0):
        return math.hypot(i + 0.5 - centre, (h - j - 0.5) - (4 - y0)) < 5.4

    def flank(side, i, j, w, h):
        if side in ("right", "left"):
            if arch(i, j, h, 25 - 16.5, 5) or arch(i, j, h, 25 + 16.5, 5):
                return (22, 22, 24)
            if j == h - 1:
                return shade(plastic, 0.9)
            if j == 4:
                return plastic if 15 < i < 35 else shade(c, 0.95)
            if i in (15, 26, 37) and j < h - 1:
                return shade(c, 0.74)
            if j == 2 and i in (17, 18, 28, 29):
                return plastic
            return shade(c, 1.08 if j == 0 else 1.0)
        if side == "up":  # the floor of the cabin is dark
            return shade(c, 1.06) if j > 35 or j < 5 else (48, 48, 54)
        return paint(side, i, j, w, h)
    f.box("body", "scocca", (-14, 5, -25), (28, 8, 50), flank)
    f.bone("cofano", (0, 13, -11), "body", (3, 0, 0))
    f.box("cofano", "cofano_sopra", (-13, 12.6, -25), (26, 1, 14), lambda side, i, j, w, h: shade(c, 0.86) if side == "up" and (i in (5, w - 6)) else DARK if side == "up" and j == 0 and 7 < i < w - 8 else paint(side, i, j, w, h))

    def muzzle(side, i, j, w, h):
        if side != "front":
            return paint(side, i, j, w, h)
        a = min(i, w - 1 - i)
        if a < 2:
            return AMBER if 1 <= j <= 3 else paint(side, i, j, w, h)
        if a < 8 and 1 <= j <= 3:
            return SPARK if (a, j) == (3, 1) else LAMP if a not in (2, 7) else CHROME
        return (DARK if j % 2 else (40, 41, 45)) if a >= 8 and 1 <= j <= 4 else paint(side, i, j, w, h)
    f.box("body", "muso", (-14, 6, -26), (28, 6, 1), muzzle)

    def tail(side, i, j, w, h):
        if side != "back":
            return paint(side, i, j, w, h)
        a = min(i, w - 1 - i)
        if a < 4:
            return AMBER if j == 0 else (240, 238, 230) if j == 4 else RED if j < 4 else paint(side, i, j, w, h)
        return DARK if j == 1 and abs(i - w / 2 + 0.5) < 3 else paint(side, i, j, w, h)
    f.box("body", "coda", (-14, 6, 25), (28, 6, 1), tail)
    for name, z, back in (("davanti", -28, "front"), ("dietro", 25, "back")):
        f.box("body", "paraurti_" + name, (-15, 4, z), (30, 3, 3), lambda side, i, j, w, h: shade(plastic, 1.15 if side == "up" else 0.85 if j == h - 1 else 1.0))
        f.box("body", "targa_" + name, (-5, 4.6 if z < 0 else 7.4, z - 0.1 if z < 0 else 26.1), (10, 2, 0), lambda side, i, j, w, h: (48, 70, 150) if i in (0, w - 1) else WHITE)
    f.box("body", "marmitta", (8, 3, 22), (2, 2, 5), lambda side, i, j, w, h: (24, 24, 26) if side == "back" else STEEL)
    for name, x, z in (("wheel_fl", -12.3, -16.5), ("wheel_fr", 12.3, -16.5), ("wheel_rl", -12.3, 16.5), ("wheel_rr", 12.3, 16.5)):
        wheel(f, name, (x, 4, z), 4, 4, cover=(176, 180, 186))
    # the cabin: pillars and roof here, glass in the other bone
    f.bone("cabin", (0, 13, 0), "body")
    f.bone("vetri", (0, 13, 0), "body")
    lean, rear = (30, 0, 0), (-12, 0, 0)
    f.bone("parabrezza", (0, 13, -11), "cabin", lean)
    f.box("parabrezza", "cornice", (-13, 13, -11.5), (26, 14, 1), lambda side, i, j, w, h: None if side in ("front", "back") and 1 < i < w - 2 and 0 < j < h - 1 else shade(c, 0.94))
    for n, x in enumerate((-9, 1)):
        f.box("parabrezza", "tergi_%d" % n, (x, 13.8, -11.8), (9, 1, 0), lambda side, i, j, w, h: TREAD)
    f.bone("vetro_davanti", (0, 13, -11), "vetri", lean)
    f.box("vetro_davanti", "vetro_parabrezza", (-11, 14, -11), (22, 12, 0), glass())

    def outline(i, j, w, h):
        """How far a pixel of the side is behind the windscreen, and before the back window."""
        y = h - j - 0.5
        return (w - 1 - i + 0.5) - y * math.tan(math.radians(30)), i + 0.5 - y * math.tan(math.radians(12))

    def window(side, i, j, w, h):
        ahead, behind = outline(i, j, w, h)
        return ahead > 1.8 and behind > 3.2 and i not in (13, 14) and j > 0

    def frame(side, i, j, w, h):
        if side in ("right", "left"):
            ahead, behind = outline(i, j, w, h)
            return None if ahead < 0 or behind < 0 or window(side, i, j, w, h) else shade(c, 1.06 if j == 0 else 0.97)
        return None
    f.pair("cabin", "montanti", (13, 13, -11), (1, 12, 29), frame)
    f.pair("cabin", "montanti_dentro", (12.4, 13, -11), (1, 12, 29), lambda side, i, j, w, h: None if frame(side, i, j, w, h) is None else (74, 74, 80))
    f.pair("vetri", "vetro_fianco", (13.4, 13, -11), (0, 12, 29), glass(window))
    f.bone("lunotto", (0, 13, 18), "cabin", rear)
    f.box("lunotto", "portellone", (-13, 13, 17.4), (26, 12, 1), lambda side, i, j, w, h: None if side in ("front", "back") and 2 < i < w - 3 and 1 < j < h - 2 else paint(side, i, j, w, h))
    f.bone("vetro_lunotto", (0, 13, 18), "vetri", rear)
    f.box("vetro_lunotto", "vetro_dietro", (-10, 15, 18), (20, 8, 0), glass())
    f.box("cabin", "tetto", (-13, 25, -4.4), (26, 1, 20), lambda side, i, j, w, h: (206, 204, 196) if side == "down" else shade(c, 0.95) if side == "up" and i in (2, w - 3) else paint(side, i, j, w, h))
    f.box("cabin", "antenna", (9, 25.6, -4), (1, 8, 1), plain(TREAD), -0.36)
    for name, s in (("destro", 1), ("sinistro", -1)):
        f.box("cabin", "specchio_" + name, (s * 15.5 - 1.5, 13.6, -9), (3, 3, 1), lambda side, i, j, w, h: (190, 210, 220) if side == "back" else plastic)
    f.box("cabin", "cruscotto", (-12.4, 12.6, -11), (25, 3, 4), lambda side, i, j, w, h: ((230, 232, 220) if i in (w - 8, w - 5) and j == 1 else (120, 190, 120) if 11 <= i <= 13 and j == 1 else shade(plastic, 0.8)) if side == "back" else shade(plastic, 0.95 if side == "up" else 0.7))
    f.bone("volante", (-6, 13.6, -7), "cabin", (-30, 0, 0))
    ring = lambda side, i, j, w, h: None if side not in ("front", "back") else TREAD if 2.1 < math.hypot(i - 2.5, j - 2.5) < 3.3 or j == 3 and 1 <= i <= 4 else None  # noqa: E731
    f.box("volante", "volante_corona", (-9, 10.8, -7), (6, 6, 0), ring)
    cloth = hexc("#6A7484")
    for name, s in (("destro", 1), ("sinistro", -1)):
        f.box("cabin", "schienale_" + name, (s * 6 - 4, 12, 3.4), (8, 8, 2), lambda side, i, j, w, h: shade(cloth, 0.86 if i in (0, w - 1) else 1.08 if i % 3 == 1 else 1.0))
        f.box("cabin", "poggiatesta_" + name, (s * 6 - 2, 20.4, 3.8), (4, 3, 1), plain(cloth))
    f.box("cabin", "divano", (-11, 12, 13.6), (22, 7, 2), lambda side, i, j, w, h: shade(cloth, 0.8 if i in (0, 10, 11, w - 1) else 1.0))
    return aboard(f, k)


def aboard(f, k, roof=26, side=14.05, people=True):
    """Who and what a small car carries: who drives, the sign of the taxi, the board, the stripe and the instructor of the driving school. roof is how high it is, side how wide the half of it."""
    if people:
        person(f, "driver", (-6, 8, 0.6), reach=58, **DRIVERS[k % 4])
    f.bone("taxi_sign", (0, roof, 0), "body")
    f.box("taxi_sign", "insegna_taxi", (-8.5, roof + 0.4, 1), (17, 7, 3), lambda side, i, j, w, h: lettering("TAXI", (28, 28, 30), 1, 1, WHITE)(side, i, j, w, h) if side in ("front", "back") else WHITE)
    # the car of the driving school (phase 19 [UL-22]): «SCUOLA GUIDA» on the roof on its two magnetic feet, a blue stripe along the sides, and the
    # instructor in the other front seat, with the second pair of pedals that one does not see
    f.bone("scuola", (0, roof, 0), "body")

    def board(face, i, j, w, h):
        if face not in ("front", "back"):
            return shade(SCHOOL_BLUE, 1.12 if face == "up" else 0.86)
        if i in (0, w - 1) or j in (0, h - 1):
            return WHITE
        return lettering("SCUOLA", WHITE, 1, 1, lettering("GUIDA", WHITE, 3, 7, SCHOOL_BLUE))(face, i, j, w, h)
    f.box("scuola", "insegna_scuola", (-12.5, roof + 1, 2.5), (25, 13, 3), board)
    for n, x in enumerate((-8, 6)):
        f.box("scuola", "piede_%d" % n, (x, roof, 3), (2, 1, 2), plain((40, 40, 44)))
    f.pair("scuola", "striscia", (side, 10, -24), (0, 2, 48), lambda side, i, j, w, h: shade(SCHOOL_BLUE, 1.1 if j == 0 else 1.0) if side in ("right", "left") else None)
    if people:
        person(f, "istruttore", (6, 8, 0.6), "#D9AE88", "#4A4A4E", "#2E4A7A", reach=18)
    return f


# ---------------------------------------------------------------- the city bus

def autobus(colour, k):
    f = Figure(2204, 512, 512, 0.014)
    c = hexc(colour)
    white = WHITE if k else c
    band = c if k else hexc("#2E5C9C")  # the white ones have a blue band
    paint = metal(white)
    f.bone("body", (0, 0, 0))
    f.bone("hull", (0, 4, 0), "body")
    f.bone("vetri", (0, 4, 0), "body")
    for name, x, z in (("wheel_fl", -17.9, -50), ("wheel_fr", 17.9, -50), ("wheel_rl", -17.9, 50), ("wheel_rr", 17.9, 50)):
        wheel(f, name, (x, 6, z), 6, 5, cover=(150, 154, 160))
    DOORS = ((-67, -51), (-4, 14))  # on the right side, along z
    top, low = 38, 20  # the windows

    def where(side, i, j, z):
        """(z, y) of the middle of a pixel of a wall that begins at z, seen from outside: i runs from behind."""
        return z + 48 - i - 0.5, 42 - j - 0.5

    def door(side, z):
        for a, b in DOORS:
            if side == "right" and a <= z < b:
                return a, b
        return None

    def window(side, i, j, z0, w, h):
        z, y = where(side, i, j, z0)
        d = door(side, z)
        if d:  # two leaves of glass
            n = (z - d[0]) % ((d[1] - d[0]) / 2)
            return 8 < y < top and 1.2 < n < (d[1] - d[0]) / 2 - 1.2
        return low < y < top and math.floor(z + 72) % 18 not in (0, 17) and abs(z) < 70.5

    def wall(right, z0):
        here = "right" if right else "left"

        def colour_of(side, i, j, w, h):
            if side not in ("right", "left"):
                return None
            if window(here, i, j, z0, w, h):
                return None
            z, y = where(here, i, j, z0)
            if side != here:  # from inside
                return (196, 198, 196) if y > low - 1 else (150, 154, 160)
            d = door(here, z)
            if d:
                return (44, 46, 50) if y < 41 else shade(white, 0.9)
            if min(math.hypot(z - 50, y - 6), math.hypot(z + 50, y - 6)) < 8:
                return (24, 24, 26)
            if y < 6:
                return shade(band, 0.8)
            if here == "right" and -50 < z < -36 and y > 38.2:
                return (24, 24, 26)  # the number of the line, beside the first door: the game writes it (InsegnaLinea)
            if y < 11 or 15 < y < 17 or y > 40:
                return band
            return shade(white, 0.9 if math.floor(z + 72) % 24 == 0 and y < low else 1.06 if y > 39 else 1.0)
        return colour_of
    for n, z0 in enumerate((-72, -24, 24)):
        for right in (True, False):
            name = ("destra" if right else "sinistra") + "_%d" % n
            f.box("hull", "parete_" + name, (19 if right else -20, 4, z0), (1, 38, 48), wall(right, z0))
            f.box("vetri", "vetro_" + name, (19.5 if right else -19.5, 4, z0), (0, 38, 48),
                  lambda side, i, j, w, h, r="right" if right else "left", z=z0: None if side != r and side in ("right", "left") and False or side not in ("right", "left") or not window(r, i, j, z, w, h) else STREAK if (i + j) % 23 in (4, 5) else GLASS)
        f.box("hull", "tetto_%d" % n, (-19, 42, z0), (38, 2, 48), lambda side, i, j, w, h: (214, 214, 208) if side == "down" else shade(white, 1.05 if side == "up" and i % 12 else 0.96), like="tetto_0" if n else None)
        f.box("hull", "pavimento_%d" % n, (-19, 6, z0), (38, 1, 48), lambda side, i, j, w, h: (92, 96, 102) if side == "up" and (i + j) % 5 else (78, 82, 88) if side == "up" else DARK if side == "down" else None, like="pavimento_0" if n else None)
    f.box("hull", "clima", (-11, 44, -14), (22, 3, 34), lambda side, i, j, w, h: shade((196, 198, 200), 0.8 if side == "up" and j % 4 == 0 else 1.0))

    def front(side, i, j, w, h):
        y = 42 - j - 0.5
        if side not in ("front", "back"):
            return paint(side, i, j, w, h)
        if 17 < y < 36 and 1 < i < w - 2:
            return None
        if side == "back":
            return (150, 154, 160)
        if y > 36:
            return (24, 24, 26)  # where the game writes the number and the end of the line (InsegnaLinea)
        a = min(i, w - 1 - i)
        if 9 < y < 13 and 2 < a < 9:
            return LAMP if a != 3 else AMBER
        if y < 8:
            return shade(band, 0.85 if y < 5 else 1.0)
        if 14 < y < 16:
            return band
        return shade(white, 1.0)
    f.box("hull", "davanti", (-20, 4, -73), (40, 38, 1), front)
    f.box("vetri", "vetro_davanti", (-18, 17, -72.5), (36, 19, 0), glass(every=23))
    for n, x in enumerate((-15, 2)):
        f.box("hull", "tergi_%d" % n, (x, 18, -73.3), (14, 1, 0), lambda side, i, j, w, h: TREAD)
    f.box("hull", "paraurti", (-20, 4, -74), (40, 3, 1), plain((70, 72, 76)))
    f.box("hull", "targa_davanti", (-5, 5, -74.2), (10, 2, 0), lambda side, i, j, w, h: WHITE)

    def behind(side, i, j, w, h):
        y = 42 - j - 0.5
        if side not in ("front", "back"):
            return paint(side, i, j, w, h)
        if 24 < y < 36 and 5 < i < w - 6:
            return None
        if side == "front":
            return (150, 154, 160)
        a = min(i, w - 1 - i)
        if y > 36.5 and a > 11:
            return (24, 24, 26)
        if a in (2, 3, 4) and 10 < y < 22:
            return AMBER if y > 19 else RED if y > 13 else (238, 236, 230)
        if 9 < y < 20 and a > 8:
            return (60, 62, 66) if j % 2 else (84, 86, 90)
        return band if y < 8 or 21 < y < 23 else shade(white, 0.95)
    f.box("hull", "dietro", (-20, 4, 72), (40, 38, 1), behind)
    f.box("vetri", "vetro_dietro", (-14, 24, 72.5), (28, 12, 0), glass(every=23))
    f.box("hull", "targa_dietro", (-5, 6, 73.2), (10, 2, 0), lambda side, i, j, w, h: WHITE)
    for name, s in (("destro", 1), ("sinistro", -1)):
        f.box("hull", "specchio_" + name, (s * 22 - 1.5, 26, -74.5), (3, 8, 1), lambda side, i, j, w, h: (190, 210, 220) if side == "back" else RUBBER)
        f.box("hull", "braccetto_" + name, (s * 20.5 - 1, 34, -74.5), (2, 1, 1), plain(RUBBER))
    # inside: the seats where one sits, the rails, the driver's place
    cloth, dots = hexc("#34538A"), hexc("#D9B23C")
    for n, z in enumerate((-38.4, -9.6, 19.2, 48)):
        for s in (1, -1):
            name = "%s_%d" % ("destro" if s > 0 else "sinistro", n)
            fabric = lambda side, i, j, w, h: dots if (i * 3 + j * 5) % 11 == 0 else shade(cloth, 0.86 if side in ("right", "left") else 1.0)  # noqa: E731
            first = name == "destro_0"
            f.box("hull", "posto_" + name, (s * 11 - 7, 7, z - 4), (14, 5, 8), fabric, like=None if first else "posto_destro_0")
            f.box("hull", "spalliera_" + name, (s * 11 - 7, 12, z + 3), (14, 11, 1), fabric, 0.3, like=None if first else "spalliera_destro_0")
            f.box("hull", "maniglia_" + name, (s * 11 - 5, 23, z + 3), (10, 1, 1), plain(dots), -0.2, like=None if first else "maniglia_destro_0")
    for n, (x, z) in enumerate(((4, -46), (-4, -46), (4, -14), (4, 14), (-4, 34), (4, 34))):
        f.box("hull", "palo_%d" % n, (x - 0.5, 7, z), (1, 35, 1), plain(dots), -0.1, like="palo_0" if n else None)
    # the aisle, for who stands (phase 16): the rails along the ceiling over the tops of the poles, the straps that hang from them, the floor
    # of ribbed rubber between the seats
    for s in (1, -1):
        side = "destro" if s > 0 else "sinistro"
        for n, z in enumerate((-50, -26, -2, 22)):
            f.box("hull", "corrimano_%s_%d" % (side, n), (s * 4 - 0.5, 39.5, z), (1, 1, 24), plain(STEEL), -0.15, like=None if (s, n) == (1, 0) else "corrimano_destro_0")
        for n, z in enumerate((-40, -26, -12, 2, 16, 30, 44)):
            f.box("hull", "pendaglio_%s_%d" % (side, n), (s * 4 - 0.5, 36.5, z), (1, 3, 1), lambda side_, i, j, w, h: shade(dots, 1.1 if j == h - 1 else 0.92), -0.2,
                  like=None if (s, n) == (1, 0) else "pendaglio_destro_0")
    ribbed = lambda side, i, j, w, h: (58, 60, 66) if side == "up" and j % 3 == 0 else (72, 74, 80) if side == "up" else None  # noqa: E731
    for n, z in enumerate((-54, -28, -2, 24)):
        f.box("hull", "corsia_%d" % n, (-4, 7.02, z), (8, 0, 26), ribbed, like=None if n == 0 else "corsia_0")
    f.box("hull", "parete_autista", (-18, 7, -54), (14, 20, 1), lambda side, i, j, w, h: (120, 124, 130) if side in ("front", "back") and 0 < j else dots)
    f.box("hull", "cruscotto", (-18, 12, -72), (36, 5, 5), lambda side, i, j, w, h: (228, 230, 220) if side == "back" and j == 1 and 24 < i < 32 and i % 3 else (62, 64, 70))
    f.bone("volante", (-11, 17, -66), "hull", (-52, 0, 0))
    ring = lambda side, i, j, w, h: None if side not in ("front", "back") else TREAD if 3.4 < math.hypot(i - 4.5, j - 4.5) < 5.1 or j == 5 and 1 <= i <= 8 else None  # noqa: E731
    f.box("volante", "volante_corona", (-16, 13, -66), (10, 10, 0), ring)
    f.box("hull", "sedile_autista", (-15, 7, -62), (8, 6, 7), plain(DARK))
    f.box("hull", "spalliera_autista", (-15, 13, -56), (8, 11, 2), plain(DARK))
    person(f, "driver", (-11, 13, -58.5), DRIVERS[k % 4]["skin"], DRIVERS[k % 4]["hair"], "#A9C0D8", moustache=k == 1, reach=56)
    return f


# ---------------------------------------------------------------- the coach of the towns (phase 20 [PV-6])

# the buzzard that glides, as one sees it from the road: the fingers of the wings, the fan of the tail
BUZZARD = ("#.#.............#.#", "##.#...........#.##", ".###.#.......#.###.", "..#####.....#####..", "...######.######...", ".....#########.....", "........###........", "........###........", ".......#####.......",
           "......#######......", "...................")

def corriera(colour, k):
    """The coach that ties the towns of the province to Trapani: ten metres, a high floor with the luggage under it, large windows with their curtains, high seats
    with the rack over them, one door by the driver. Cream, with the colour of the firm that climbs along the side: «Autolinee Poiana» (invented) in green;
    the others are the shuttle of the airport, the trips, the coaches that stand in for the trains."""
    f = Figure(2420 + k, 512, 1024, 0.014)
    c, cream = hexc(colour), hexc("#EFE8D6")
    paint = metal(cream)
    f.bone("body", (0, 0, 0))
    f.bone("hull", (0, 4, 0), "body")
    f.bone("vetri", (0, 4, 0), "body")
    for name, x, z in (("wheel_fl", -17.9, -48), ("wheel_fr", 17.9, -48), ("wheel_rl", -17.9, 46), ("wheel_rr", 17.9, 46)):
        wheel(f, name, (x, 7, z), 7, 5, cover=(196, 198, 200))
    low, top, roof, bottom = 26, 43, 50, 5
    door = (-75, -60)
    word = "AUTOLINEE POIANA" if k == 0 else "BIRGI TRAPANI" if k == 1 else "GITE E FESTE" if k == 2 else "AUTOBUS SOSTITUTIVO"

    def at(side, i, j, z0):
        """(z, y) of the middle of a pixel of a wall of forty that begins at z0, seen from outside."""
        return z0 + 40 - i - 0.5, roof - j - 0.5

    def window(right, z, y):
        if right and door[0] < z < door[1]:
            return 9 < y < top and 1.5 < (z - door[0]) < door[1] - door[0] - 1.5
        n = (z + 58) % 23
        return low < y < top and -58 < z < 76 and 1 < n < 22

    def sweep(z, y):
        """The band of the firm: low at the front, it climbs behind the last windows as a wing does."""
        up = 13 + 3.2 * math.sin(z / 26) if z < 30 else 13 + 3.2 * math.sin(30 / 26) + (z - 30) ** 1.55 / 11
        wide = 4.5 + max(0, z + 20) * 0.075
        return up - wide < y < up + wide * 0.45, up + wide * 0.45 <= y < up + wide * 0.45 + 1.6

    def wall(right, z0):
        here = "right" if right else "left"

        def colour_of(side, i, j, w, h):
            if side not in ("right", "left"):
                return None
            z, y = at(here, i, j, z0)
            if window(right, z, y):
                n = (z + 58) % 23
                if y < top and z > -58 and (n < 3.4 or n > 19.6) and y > low + 3:
                    return shade(c, 0.86 if int(n * 2) % 2 else 1.05)  # the curtain, drawn aside
                return None
            if side != here:
                return (204, 200, 190) if y > low - 1 else (150, 146, 138)
            if right and door[0] < z < door[1]:
                return (40, 42, 46) if y < top + 1 else shade(cream, 0.92)
            if min(math.hypot(z + 48, y - 7), math.hypot(z - 46, y - 7)) < 9:
                return (22, 22, 24)
            if y < bottom + 1.2:
                return (58, 60, 62)
            if low - 1 < y < top + 1 and -59 < z < 77:
                return (34, 36, 40)  # the pillars between the windows are dark, as if the glass went on
            if y > top + 1 and right and -58 < z < -46 and y < top + 5.6:
                return (24, 24, 26)  # the number of the line, beside the door (InsegnaLinea)
            band, edge = sweep(z, y)
            if y < 22 and any(abs(z - q) < 0.6 for q in (-34, -17, 0, 17, 33)) or y < 22 and 21 < y + 0.5 and -34 < z < 33:
                return shade(c if band else cream, 0.7)  # the flaps of the luggage
            if y > top + 1.5:
                return shade(c, 1.0) if y < top + 2.6 else shade(cream, 1.05 if y > roof - 1.6 else 1.0)
            return shade(c, 0.95 if y < 9 else 1.0) if band else shade(mix(c, cream, 0.55), 1.0) if edge else shade(cream, 0.93 if y < 12 else 1.0)
        return colour_of
    for n, z0 in enumerate((-80, -40, 0, 40)):
        for right in (True, False):
            name = ("destra" if right else "sinistra") + "_%d" % n
            f.box("hull", "parete_" + name, (19 if right else -20, bottom, z0), (1, roof - bottom, 40), wall(right, z0))
            f.box("vetri", "vetro_" + name, (19.5 if right else -19.5, bottom, z0), (0, roof - bottom, 40),
                  lambda side, i, j, w, h, r=right, z=z0: None if side not in ("right", "left") or not window(r, *at("right" if r else "left", i, j, z)) else STREAK if (i + j) % 23 in (4, 5) else (126, 158, 170, 96))
        f.box("hull", "tetto_%d" % n, (-19, roof, z0), (38, 2, 40), lambda side, i, j, w, h: (222, 218, 206) if side == "down" else shade(cream, 1.05 if side == "up" and i % 12 else 0.96), like="tetto_0" if n else None)
        f.box("hull", "pavimento_%d" % n, (-19, 12, z0), (38, 1, 40), lambda side, i, j, w, h: (86, 84, 88) if side == "up" and (i + j) % 5 else (72, 70, 74) if side == "up" else DARK if side == "down" else None, like="pavimento_0" if n else None)
    # the name of the firm, over the windows
    for right in (True, False):
        long = 4 * 19 + 1  # as long as the longest of them, so that the sheets are laid out the same
        f.box("hull", "nome_" + ("destra" if right else "sinistra"), (20.02 if right else -20.02, top + 1.9, -4 - long / 2 + (10 if right else 6)), (0, 5, long),
              lambda side, i, j, w, h, r=right: lettering(word, shade(c, 0.8), 1 + 2 * (19 - len(word)), 0, None, not r)(side, i, j, w, h) if side == ("right" if r else "left") else None)
    for right in (True, False):  # the buzzard, on the flank behind and on the back: on those of the firm only
        def bird(side, i, j, w, h, r=right):
            return shade(c, 0.72) if k == 0 and side == ("right" if r else "left") and BUZZARD[j][i] == "#" else None
        f.box("hull", "poiana_" + ("destra" if right else "sinistra"), (20.03 if right else -20.03, 12, 57), (0, 11, 19), bird)
    f.box("hull", "clima", (-12, roof + 2, -6), (24, 3, 40), lambda side, i, j, w, h: shade((206, 206, 202), 0.8 if side == "up" and j % 4 == 0 else 1.0))
    f.box("hull", "botola", (-7, roof + 1.6, -44), (14, 1, 14), lambda side, i, j, w, h: shade((190, 190, 186), 0.86 if i in (0, w - 1) or j in (0, h - 1) else 1.0))

    def front(side, i, j, w, h):
        y = roof - j - 0.5
        if side not in ("front", "back"):
            return paint(side, i, j, w, h)
        a = min(i, w - 1 - i)
        if 20 < y < 44 and a > 1:
            return None
        if side == "back":
            return (160, 156, 148)
        if y >= 44:
            return (24, 24, 26) if a > 1 else shade(cream, 0.95)  # where the game writes where it goes (InsegnaLinea)
        if 11 < y < 15.5 and 1 < a < 9:
            return LAMP if a not in (2, 5) else (60, 62, 66)
        if 9.5 < y < 11 and 1 < a < 8:
            return AMBER
        if y < 7.5:
            return (58, 60, 62)
        if 7.5 < y < 13 and a > 11:
            return (46, 48, 52) if j % 2 else (70, 72, 76)
        return shade(c, 1.0) if 13.5 < y < 18.5 else shade(cream, 1.0)
    f.box("hull", "davanti", (-20, bottom, -81), (40, roof - bottom, 1), front)
    f.box("vetri", "vetro_davanti", (-18, 20, -80.5), (36, 24, 0), lambda side, i, j, w, h: None if side not in ("front", "back") else STREAK if (i + j) % 23 in (4, 5) else (140, 174, 188, 84))
    for n, x in enumerate((-16, 1)):
        f.box("hull", "tergi_%d" % n, (x, 20.6, -81.3), (15, 1, 0), lambda side, i, j, w, h: TREAD)
    f.box("hull", "paraurti", (-20, bottom - 1, -82), (40, 3, 1), plain((58, 60, 62)))
    f.box("hull", "targa_davanti", (-5, 5.2, -82.2), (10, 2, 0), lambda side, i, j, w, h: (48, 70, 150) if i in (0, w - 1) else WHITE)

    def behind(side, i, j, w, h):
        y = roof - j - 0.5
        if side not in ("front", "back"):
            return paint(side, i, j, w, h)
        a = min(i, w - 1 - i)
        if 31 < y < 43 and a > 4:
            return None
        if side == "front":
            return (160, 156, 148)
        if y > 44 and a > 11:
            return (24, 24, 26)
        if a in (1, 2, 3, 4) and 12 < y < 24:
            return AMBER if y > 21 else RED if y > 15 else (238, 236, 230)
        if 8 < y < 17 and a > 7:
            return (58, 60, 64) if j % 2 else (82, 84, 88)
        return shade(c, 1.0) if 18 < y < 29 else shade(cream, 0.94)
    f.box("hull", "dietro", (-20, bottom, 80), (40, roof - bottom, 1), behind)
    f.box("vetri", "vetro_dietro", (-15, 31, 80.5), (30, 12, 0), glass(every=23))
    f.box("hull", "targa_dietro", (-5, 6, 81.2), (10, 2, 0), lambda side, i, j, w, h: (48, 70, 150) if i in (0, w - 1) else WHITE)
    # the mirrors hang before the windscreen as the ears of an animal
    for name, s in (("destro", 1), ("sinistro", -1)):
        f.box("hull", "braccetto_" + name, (s * 19 - 1, 42, -86), (2, 2, 5), plain(RUBBER))
        f.box("hull", "specchio_" + name, (s * 19.6 - 2, 32, -86.4), (4, 10, 2), lambda side, i, j, w, h: (190, 210, 220) if side == "back" else shade(cream, 0.9))
    # inside: five rows of high seats with the headrest in white cloth, the rack over them, the driver's place
    cloth, dots = mix(c, (60, 62, 74), 0.45), shade(mix(c, cream, 0.5), 1.05)
    for n, z in enumerate((-46.4, -20.8, 4.8, 30.4, 56)):
        for s in (1, -1):
            name = "%s_%d" % ("destro" if s > 0 else "sinistro", n)
            first = name == "destro_0"
            fabric = lambda side, i, j, w, h: dots if (i * 5 + j * 3) % 13 == 0 else shade(cloth, 0.86 if side in ("right", "left") or i == w // 2 else 1.0)  # noqa: E731
            f.box("hull", "posto_" + name, (s * 11 - 7, 13, z - 4), (14, 5, 8), fabric, like=None if first else "posto_destro_0")
            f.box("hull", "spalliera_" + name, (s * 11 - 7, 18, z + 3), (14, 15, 2), lambda side, i, j, w, h: (232, 230, 222) if j < 4 and side in ("front", "up") and i % 7 not in (0, 6) else fabric(side, i, j, w, h), 0.3, like=None if first else "spalliera_destro_0")
    for s in (1, -1):
        side = "destra" if s > 0 else "sinistra"
        for n, z0 in enumerate((-56, -14, 28)):
            f.box("hull", "cappelliera_%s_%d" % (side, n), (13 if s > 0 else -19, 44, z0), (6, 1, 42), lambda side_, i, j, w, h: (176, 178, 180) if side_ in ("up", "down") and i % 3 == 0 or side_ not in ("up", "down") else (120, 122, 126) if side_ in ("up", "down") else None, like=None if (s, n) == (1, 0) else "cappelliera_destra_0")
    for n, z in enumerate((-58, -16, 26)):
        f.box("hull", "corsia_%d" % n, (-4, 13.02, z), (8, 0, 42), lambda side, i, j, w, h: shade(c, 0.62 if j % 4 else 0.72) if side == "up" else None, like=None if n == 0 else "corsia_0")
    f.box("hull", "parete_autista", (-18, 13, -58), (14, 16, 1), lambda side, i, j, w, h: (120, 124, 130) if side in ("front", "back") and 0 < j else dots)
    f.box("hull", "cruscotto", (-18, 17, -79), (36, 5, 6), lambda side, i, j, w, h: (228, 230, 220) if side == "back" and j == 1 and 24 < i < 32 and i % 3 else (62, 64, 70))
    f.bone("volante", (-11, 22, -72), "hull", (-52, 0, 0))
    ring = lambda side, i, j, w, h: None if side not in ("front", "back") else TREAD if 3.4 < math.hypot(i - 4.5, j - 4.5) < 5.1 or j == 5 and 1 <= i <= 8 else None  # noqa: E731
    f.box("volante", "volante_corona", (-16, 18, -72), (10, 10, 0), ring)
    f.box("hull", "sedile_autista", (-15, 13, -67), (8, 6, 7), plain(DARK))
    f.box("hull", "spalliera_autista", (-15, 19, -61), (8, 12, 2), plain(DARK))
    person(f, "driver", (-11, 19, -64), DRIVERS[(k + 1) % 4]["skin"], DRIVERS[(k + 1) % 4]["hair"], "#C9D4DE", moustache=k == 0, reach=56)
    return f


# ---------------------------------------------------------------- the lorry of a player (phase 19 [UL-42])
def rimorchio(f, c, ruota=wheel):
    """The trailer of the tractor, that turns on its hitch, with what the month brings: grapes, olives, hay."""
    f.bone("rimorchio", (0, 9, 20), "body")
    f.box("rimorchio", "timone", (-1, 8, 19), (2, 2, 16), plain(shade(c, 0.6)))
    f.box("rimorchio", "rimorchio_telaio", (-8, 9, 34), (16, 3, 40), plain(shade(DARK, 1.1)))
    wood = lambda side, i, j, w, h: shade(PLANK if j % 4 == 3 else WOOD, 0.9 + 0.1 * ((i // 9 + j // 4) % 2))  # noqa: E731
    f.box("rimorchio", "rimorchio_piano", (-14, 12, 34), (28, 1, 40), lambda side, i, j, w, h: shade(PLANK if i % 5 == 4 else WOOD, 0.92 + 0.06 * ((i // 5 + j // 11) % 2)) if side == "up" else shade(DARK, 0.9))
    f.pair("rimorchio", "rimorchio_sponda", (13, 13, 34), (1, 8, 40), lambda side, i, j, w, h: shade(c, 0.8) if i % 13 == 6 else wood(side, i, j, w, h))
    f.box("rimorchio", "rimorchio_testa", (-13, 13, 34), (26, 8, 1), wood)
    f.box("rimorchio", "rimorchio_coda", (-13, 13, 73), (26, 8, 1), lambda side, i, j, w, h: (RED if side == "back" and j == 5 and i in (1, 2, w - 2, w - 3) else wood(side, i, j, w, h)))
    f.box("rimorchio", "rimorchio_triangolo", (-3, 9, 74), (6, 4, 0), lambda side, i, j, w, h: (214, 60, 44) if abs(i - 2.5) <= j * 0.9 else None)
    ruota(f, "rimorchio_ruota_s", (-11.5, 7, 55), 7, 4, hub=STEEL, parent="rimorchio")
    ruota(f, "rimorchio_ruota_d", (11.5, 7, 55), 7, 4, hub=STEEL, parent="rimorchio")
    grape, olive, straw2 = hexc("#5E3A6E"), hexc("#6E7A3A"), hexc("#D8B866")

    def fruit(colour, leaf):
        return lambda side, i, j, w, h: (shade(leaf, 1.0) if (i * 7 + j * 5) % 11 == 0 else shade(colour, 0.78 + 0.4 * ((i * 3 + j * 5) % 7) / 7)) if side == "up" else shade(PLANK if j == 2 else WOOD, 0.95 if i % 5 else 0.7)
    for bone, paint_ in (("carico_uva", fruit(grape, hexc("#7A9A4A"))), ("carico_olive", fruit(olive, hexc("#8FA35A")))):
        f.bone(bone, (0, 13, 54), "rimorchio")
        for n in range(8):
            f.box(bone, "%s_%d" % (bone, n), (-12 + 12 * (n % 2), 13, 36 + 9 * (n // 2)), (12, 5, 9), paint_, like="%s_0" % bone if n else None)
        for n in range(4):
            f.box(bone, "%s_su_%d" % (bone, n), (-12 + 12 * (n % 2), 18, 40 + 9 * (n // 2)), (12, 5, 9), None, like="%s_0" % bone)
    f.bone("carico_fieno", (0, 13, 54), "rimorchio")
    bale = lambda side, i, j, w, h: (168, 130, 70) if j in (2, 6) and side != "up" else shade(straw2, 0.84 + 0.24 * ((i * 5 + j * 3) % 6) / 6)  # noqa: E731
    for n in range(6):
        f.box("carico_fieno", "balla_%d" % n, (-13 + 13 * (n % 2), 13, 36 + 12 * (n // 2)), (13, 9, 12), bale, like="balla_0" if n else None)
    for n in range(4):
        f.box("carico_fieno", "balla_su_%d" % n, (-13 + 13 * (n % 2), 22, 42 + 12 * (n // 2)), (13, 9, 12), None, like="balla_0")
    return f


def trattore(colour, k):
    """A small tractor of the vineyards with its trailer: the narrow bonnet, the big wheels behind, the bar over the seat, a farmer with the straw hat; on the trailer what the month brings."""
    f = Figure(2310 + k, 512, 512, 0.03)
    c = hexc(colour)
    old = k in (1, 3)  # the older ones have lost their shine

    def paint(side, i, j, w, h):
        base = metal(c)(side, i, j, w, h)
        if old and math.sin(i * 12.9 + j * 78.2 + w) * 43758.5 % 1 > 0.9:
            return mix(base, (126, 82, 54), 0.6)
        return base
    f.bone("body", (0, 0, 0))
    # the engine under its bonnet, the grille, the lamps
    f.box("body", "telaio", (-4, 7, -28), (8, 6, 44), lambda side, i, j, w, h: shade(DARK, 1.15 if (i // 3 + j) % 4 == 0 else 1.0))
    f.box("body", "motore", (-4.5, 12, -24), (9, 4, 20), lambda side, i, j, w, h: shade((84, 86, 90), 0.8 if i % 3 == 0 else 1.05))

    def bonnet(side, i, j, w, h):
        if side == "front":
            return DARK if 1 <= i <= w - 2 and 1 <= j <= h - 2 and j % 2 else shade(c, 0.92)
        if side in ("right", "left") and 3 <= j <= 6 and 4 < i < 13:
            return shade(DARK, 0.9) if i % 2 else shade(c, 0.8)  # the slits on the sides
        if side in ("right", "left") and j == 1:
            return WHITE if not old else mix(WHITE, c, 0.4)
        return paint(side, i, j, w, h)
    f.box("body", "cofano", (-5, 16, -29), (10, 9, 24), bonnet)
    f.box("body", "cofano_punta", (-4, 17, -31), (8, 7, 2), lambda side, i, j, w, h: shade(DARK, 1.0 if j % 2 else 0.8) if side == "front" and 0 < i < w - 1 and 0 < j < h - 1 else paint(side, i, j, w, h))
    for name, s in (("destro", 1), ("sinistro", -1)):
        f.box("body", "faro_" + name, (s * 6.5 - 1.5, 19, -28), (3, 3, 2), lambda side, i, j, w, h: (LAMP if (i, j) != (0, 0) else SPARK) if side == "front" else DARK)
        f.box("body", "fanalino_" + name, (s * 12 - 1.5, 26, 15.5), (3, 2, 1), lambda side, i, j, w, h: (RED if i else AMBER) if side == "back" else shade(RUBBER, 0.9))
        f.box("body", "assale_" + name, (3 if s > 0 else -8, 6, -21), (5, 2, 3), plain(DARK))
        f.box("body", "assale_dietro_" + name, (3 if s > 0 else -11, 10, 6), (8, 5, 5), plain(shade(DARK, 0.9)))
    f.box("body", "zavorra", (-4, 8, -32), (8, 5, 3), lambda side, i, j, w, h: shade((70, 72, 76), 0.8 if i % 2 else 1.0))
    # the exhaust, with its rain cap
    f.box("body", "marmitta", (3, 25, -20), (2, 5, 2), plain((74, 70, 68)))
    f.box("body", "scarico", (3.5, 30, -19.5), (1, 9, 1), plain((112, 104, 98)))
    f.box("body", "scarico_tappo", (3, 39, -20), (2, 1, 2), plain((60, 58, 56)))
    wheel(f, "wheel_fl", (-9.5, 7, -19.5), 7, 5, hub=(222, 214, 196), cover=None)
    wheel(f, "wheel_fr", (9.5, 7, -19.5), 7, 5, hub=(222, 214, 196), cover=None)
    wheel(f, "wheel_rl", (-13, 12, 8.5), 12, 7, hub=(222, 214, 196), cover=c)
    wheel(f, "wheel_rr", (13, 12, 8.5), 12, 7, hub=(222, 214, 196), cover=c)
    # the footboards, the mudguards, the seat, the wheel, the levers
    f.pair("body", "pedana", (4, 11, -7), (6, 1, 12), lambda side, i, j, w, h: (96, 98, 102) if (i + j) % 2 else (78, 80, 84))
    f.pair("body", "parafango", (8.5, 25, -3), (8, 1, 20), lambda side, i, j, w, h: shade(c, 1.08 if side == "up" else 0.8))
    f.pair("body", "parafango_davanti", (8.5, 16, -4), (8, 9, 1), paint)
    f.pair("body", "parafango_fianco", (8, 17, -3), (1, 8, 18), paint)
    f.box("body", "sotto_sedile", (-5, 13, 2), (10, 5, 11), plain(DARK))
    f.box("body", "sedile", (-5, 18, 2), (10, 2, 9), lambda side, i, j, w, h: shade((54, 54, 58), 1.1 if (i + j) % 5 else 0.8))
    f.box("body", "schienale", (-5, 20, 10), (10, 5, 2), lambda side, i, j, w, h: (196, 160, 74) if side in ("front", "back") and i in (3, 4) and j in (1, 2) else (54, 54, 58))
    f.box("body", "cruscotto", (-4, 24, -6), (8, 3, 3), lambda side, i, j, w, h: (214, 220, 206) if side == "back" and j == 0 and 1 < i < 6 else DARK)
    f.bone("volante", (0, 27, -3.5), "body", (-32, 0, 0))
    f.box("volante", "piantone", (-0.5, 21, -4), (1, 6, 1), plain(STEEL))
    f.box("volante", "corona", (-4, 27, -7.5), (8, 1, 8), lambda side, i, j, w, h: None if side in ("up", "down") and 0 < i < w - 1 and 0 < j < h - 1 and i not in (3, 4) and j != 4 else TREAD)
    f.pair("body", "leva", (5, 20, 1), (1, 6, 1), lambda side, i, j, w, h: (196, 44, 36) if j == 0 else STEEL)
    # the bar over the seat, with the lamp that turns
    f.pair("body", "arco", (7, 19, 13), (2, 27, 2), plain(shade(c, 0.72)))
    f.box("body", "arco_sopra", (-9, 46, 13), (18, 2, 2), plain(shade(c, 0.72)))
    f.box("body", "girofaro", (-1.5, 48, 12.5), (3, 3, 3), lambda *_: AMBER)
    f.box("body", "targa", (-4, 27, 15.2), (8, 3, 0), lambda side, i, j, w, h: (214, 176, 46) if 0 < i < w - 1 else (60, 60, 60))
    d = DRIVERS[(k + 1) % 4]
    person(f, "driver", (0, 20, 6), d["skin"], d["hair"], ["#B5483C", "#4A6C96", "#C8B48A", "#5E7A4A"][k], moustache=k % 2 == 0, reach=54, legs=True, trousers=(78, 66, 52))
    straw = hexc("#E0BE74")
    f.box("driver", "driver_paglia", (-4, 34, 2), (8, 4, 8), lambda side, i, j, w, h: None if side == "down" else (150, 60, 44) if side != "up" and j == 2 else shade(straw, 0.88 if (i + j) % 3 == 0 else 1.04), 0.5)
    f.box("driver", "driver_tesa", (-7, 34, -1), (14, 1, 14), lambda side, i, j, w, h: shade(straw, 0.84 if (i // 2 + j // 2) % 2 else 1.0))
    return rimorchio(f, c)


def autocarro(colour, k):
    """The lorry of who carries goods to the ferry: eight metres, a flat white cab high over the road with its windscreen, its door windows and the
    mirrors on their arms, the grille and the lamps; the box with the curtains of one colour drawn tight, their folds, buckles and straps, the doors at the
    back; three axles, two behind. No brand, no name."""
    f = Figure(2310 + k, 512, 512, 0.014)
    c = hexc(colour)
    white, black = (236, 236, 232), (30, 30, 32)
    f.bone("body", (0, 0, 0))
    for name, x, z in (("wheel_fl", -16, -50), ("wheel_fr", 16, -50), ("wheel_rl", -16, 34), ("wheel_rr", 16, 34), ("wheel_rl2", -16, 51), ("wheel_rr2", 16, 51)):
        wheel(f, name, (x, 8, z), 8, 6, cover=(178, 182, 188))

    def cab(side, i, j, w, h):
        if side == "front":
            if 3 <= j <= 22 and 2 <= i <= w - 3:
                return STREAK if (i + 2 * j) % 13 in (5, 6) else GLASS
            if 26 <= j <= 33 and 6 <= i <= w - 7:
                return (44, 46, 50) if j % 2 else (86, 90, 96)  # the grille
            if 35 <= j <= 38 and (2 <= i <= 6 or w - 7 <= i <= w - 3):
                return LAMP
            if 35 <= j <= 37 and (8 <= i <= 9 or w - 10 <= i <= w - 9):
                return AMBER
        if side in ("right", "left"):
            front = i if side == "left" else w - 1 - i  # counted from the front of the cab
            if 3 <= j <= 20 and 2 <= front <= 15:
                return STREAK if (front + j) % 9 in (3, 4) else GLASS
            if j == 18 or front == 17 and j > 18:
                return shade(white, 0.78)  # the edges of the door
            if j >= h - 6 and 18 <= front <= 24:
                return (70, 72, 76)  # the steps
        return shade(white, {"up": 1.05, "down": 0.6}.get(side, 1.0) * (0.84 if j == h - 1 and side not in ("up", "down") else 1.0))

    def box(side, i, j, w, h):
        if side in ("right", "left"):
            if j <= 1 or j >= h - 2:
                return (150, 156, 160)  # the rails
            if j == h - 5 and i % 10 in (4, 5):
                return (40, 40, 42)  # a buckle
            if i % 10 == 5 and j > 2:
                return shade(c, 0.78)  # the strap
            fold = 0.92 if i % 5 == 0 else 1.0
            return shade(c, fold * (1.03 if j < h // 3 else 1.0))
        if side == "back":
            if i in (0, w - 1, w // 2) or j in (0, h - 1):
                return (120, 124, 128)
            if (i in (w // 4, 3 * w // 4)) and 4 < j < h - 4:
                return (90, 94, 98)  # the bars of the doors
            return (176, 180, 184)
        if side == "front":
            return shade(c, 0.86)
        return (164, 168, 172) if side == "up" else (60, 62, 66)

    f.box("body", "telaio", (-12, 9, -64), (24, 6, 126), metal(black))
    f.box("body", "cabina", (-19, 14, -66), (38, 44, 28), cab)
    f.box("body", "paraurti", (-19, 10, -68), (38, 6, 3), metal((54, 56, 60)))
    for name, x, arm in (("specchio_sx", -23, -21), ("specchio_dx", 20, 19)):
        f.box("body", name, (x, 40, -64), (3, 10, 2), lambda side, i, j, w, h: (150, 170, 184) if side == "back" else (58, 60, 64))
        f.box("body", name + "_braccio", (arm, 46, -64), (2, 1, 1), metal((58, 60, 64)))
    f.box("body", "cassone", (-20, 18, -36), (40, 42, 100), box)
    f.box("body", "paracicli_sx", (-20, 9, -20), (1, 6, 44), metal((150, 156, 160)))
    f.box("body", "paracicli_dx", (19, 9, -20), (1, 6, 44), metal((150, 156, 160)))
    f.box("body", "barra_dietro", (-18, 9, 64), (36, 3, 2), metal((54, 56, 60)))
    f.box("body", "fanale_sx", (-18, 13, 64.5), (5, 3, 1), lambda side, i, j, w, h: RED if side == "back" else (60, 60, 64))
    f.box("body", "fanale_dx", (13, 13, 64.5), (5, 3, 1), lambda side, i, j, w, h: RED if side == "back" else (60, 60, 64))
    f.box("body", "serbatoio", (12, 10, -30), (6, 7, 18), metal((150, 156, 160)))
    person(f, "driver", (-9, 30, -54), DRIVERS[k % 4]["skin"], DRIVERS[k % 4]["hair"], "#5B6E8C", moustache=k % 2 == 0, reach=50)
    return f


TANKS = ("PROTEZIONE CIVILE", "VINO E MOSTO", "OLIO DI OLIVA", "ACQUA POTABILE")


def cisterna(colour, k):
    """The tank lorry that goes from the town to the villages: the chassis and the high cab of the lorry, on it a round tank with its walkway, the hatch, the ladder and the
    valve at the back; what it carries is written along both sides. The one of the Protezione civile has a blue cab, a blue and a yellow band and the amber beacon. No brand."""
    f = Figure(2330 + k, 1024, 640, 0.014)
    c = hexc(colour)
    white, black, steel, yellow = (238, 239, 236), (30, 30, 32), (188, 194, 198), (242, 197, 24)
    coat, tank = (c if k == 0 else white), (white if k in (0, 3) else steel)
    f.bone("body", (0, 0, 0))
    for name, x, z in (("wheel_fl", -16, -50), ("wheel_fr", 16, -50), ("wheel_rl", -16, 34), ("wheel_rr", 16, 34), ("wheel_rl2", -16, 51), ("wheel_rr2", 16, 51)):
        wheel(f, name, (x, 8, z), 8, 6, cover=(178, 182, 188))

    def cab(side, i, j, w, h):
        if side == "front":
            if 3 <= j <= 22 and 2 <= i <= w - 3:
                return STREAK if (i + 2 * j) % 13 in (5, 6) else GLASS
            if 26 <= j <= 33 and 6 <= i <= w - 7:
                return (44, 46, 50) if j % 2 else (86, 90, 96)
            if 35 <= j <= 38 and (2 <= i <= 6 or w - 7 <= i <= w - 3):
                return LAMP
            if 35 <= j <= 37 and (8 <= i <= 9 or w - 10 <= i <= w - 9):
                return AMBER
        if side in ("right", "left"):
            front = i if side == "left" else w - 1 - i
            if 3 <= j <= 20 and 2 <= front <= 15:
                return STREAK if (front + j) % 9 in (3, 4) else GLASS
            if j == 24:
                return yellow if k == 0 else c  # a line along the door
            if front == 17 and j > 18:
                return shade(coat, 0.78)
            if j >= h - 6 and 18 <= front <= 24:
                return (70, 72, 76)
        return shade(coat, {"up": 1.05, "down": 0.6}.get(side, 1.0) * (0.84 if j == h - 1 and side not in ("up", "down") else 1.0))

    def flank(mirrored):
        def under(side, i, j, w, h):
            if j in (h - 7, h - 6):
                return c
            if j == h - 5 and k == 0:
                return yellow
            return shade(tank, (1.06 if j == 0 else 0.84 if j == h - 1 else 1.0) - (0.06 if i % 24 == 23 else 0))
        return lettering(TANKS[k], c, 8, 6, under, mirrored)

    def shell(side, i, j, w, h):
        if side in ("right", "left"):
            return flank(side == "left")(side, i, j, w, h)
        if side in ("front", "back"):
            return shade(tank, 0.9 if (i + j) % 7 else 0.84)
        return shade(tank, 1.07 if side == "up" else 0.5)
    f.box("body", "telaio", (-12, 9, -64), (24, 6, 126), metal(black))
    f.box("body", "cabina", (-19, 14, -66), (38, 40, 28), cab)
    f.box("body", "paraurti", (-19, 10, -68), (38, 6, 3), metal((54, 56, 60)))
    for name, x, arm in (("specchio_sx", -23, -21), ("specchio_dx", 20, 19)):
        f.box("body", name, (x, 38, -64), (3, 10, 2), lambda side, i, j, w, h: (150, 170, 184) if side == "back" else (58, 60, 64))
        f.box("body", name + "_braccio", (arm, 44, -64), (2, 1, 1), metal((58, 60, 64)))
    # the round of the tank in three boxes, one through the other: the widest has the words
    for n, (wide, high) in enumerate(((36, 20), (30, 28), (22, 34))):
        f.box("body", "cisterna_%d" % n, (-wide / 2, 34 - high / 2, -34), (wide, high, 98 - 2 * n), shell if n == 0 else lambda side, i, j, w, h: shade(tank, {"up": 1.07, "down": 0.5, "front": 0.88, "back": 0.86}.get(side, 0.97) * (1.03 if j == 0 else 1.0)))
    grid = lambda side, i, j, w, h: shade((120, 126, 130), 1.12 if (i + j) % 2 else 0.86)  # noqa: E731
    f.box("body", "passerella", (-4, 51, -26), (8, 1, 82), grid)
    f.box("body", "boccaporto", (-4, 52, 6), (8, 3, 8), lambda side, i, j, w, h: shade((150, 156, 160), 1.1 if side == "up" else 0.9 if j else 1.05))
    f.box("body", "selle", (-15, 14, -20), (30, 5, 68), lambda side, i, j, w, h: (72, 76, 80) if side not in ("right", "left") or i % 22 < 6 else None)
    f.box("body", "scaletta", (8, 17, 64.6), (6, 36, 1), lambda side, i, j, w, h: (128, 134, 138) if i in (0, w - 1) or j % 5 == 2 else None)
    f.box("body", "paracicli_sx", (-20, 9, -20), (1, 6, 44), metal((150, 156, 160)))
    f.box("body", "paracicli_dx", (19, 9, -20), (1, 6, 44), metal((150, 156, 160)))
    f.box("body", "barra_dietro", (-18, 9, 64), (36, 3, 2), metal((54, 56, 60)))
    f.box("body", "fanale_sx", (-18, 13, 64.5), (5, 3, 1), lambda side, i, j, w, h: RED if side == "back" else (60, 60, 64))
    f.box("body", "fanale_dx", (13, 13, 64.5), (5, 3, 1), lambda side, i, j, w, h: RED if side == "back" else (60, 60, 64))
    f.box("body", "valvola", (-3, 14, 64), (6, 5, 3), metal(steel))
    f.box("body", "volantino", (-3, 16, 67), (6, 2, 1), lambda side, i, j, w, h: (190, 40, 36) if (i + j) % 2 or side != "back" else (150, 30, 28))
    f.box("body", "tubo_arrotolato", (13, 15, 20), (5, 9, 14), lambda side, i, j, w, h: (40, 42, 46) if side not in ("right", "left") or (i - w / 2) ** 2 / 40 + (j - h / 2) ** 2 / 18 > 0.12 else None)
    f.box("body", "serbatoio", (12, 10, -30), (6, 7, 18), metal((150, 156, 160)))
    # the beacon of a service vehicle: on the blue one only
    f.box("body", "lampeggiante", (-7, 54, -56), (14, 3, 5), lambda side, i, j, w, h: None if k else AMBER if (i // 2) % 2 or side == "up" else (150, 92, 26))
    person(f, "driver", (-9, 27, -54), DRIVERS[k % 4]["skin"], DRIVERS[k % 4]["hair"], "#D8CC3C" if k == 0 else "#5B6E8C", moustache=k % 2 == 1, reach=50)
    return f


def fuoristrada(colour, k):
    """The pick-up that climbs the tracks: a square bonnet, a cab for two, the open bed behind. The volunteers of the fires (red, with their yellow band) and the foresters (green and
    white, with their name on the doors) carry on it the small tank with the reel and the pump, and the light on the roof; the farmers a crate, a can and a coil of rope. No brand."""
    f = Figure(2350 + k, 512, 512, 0.014)
    c = hexc(colour)
    aib = k < 2
    white, black, band = (238, 238, 234), (34, 34, 38), hexc("#F0C62A") if k == 0 else (240, 240, 236)
    f.bone("body", (0, 0, 0))
    for name, x, z in (("wheel_fl", -13, -25), ("wheel_fr", 13, -25), ("wheel_rl", -13, 25), ("wheel_rr", 13, 25)):
        wheel(f, name, (x, 6, z), 6, 5, cover=(150, 154, 160))

    def sheet(side, i, j, w, h):
        base = shade(c, {"up": 1.05, "down": 0.55, "back": 0.92}.get(side, 1.0) * (1.06 if j == 0 else 0.86 if j == h - 1 else 1.0))
        return shade(band, 1.0) if aib and side in ("right", "left") and h - 6 <= j < h - 3 else base

    def bonnet(side, i, j, w, h):
        if side == "front":
            if 2 <= j <= 5 and (1 <= i <= 5 or w - 6 <= i <= w - 2):
                return LAMP if (i % 5) else (210, 210, 200)
            if 2 <= j <= 6 and 7 <= i <= w - 8:
                return (40, 42, 46) if j % 2 else (92, 96, 102)
            if 7 <= j <= 8 and (1 <= i <= 4 or w - 5 <= i <= w - 2):
                return AMBER
        if side == "up" and i in (4, w - 5):
            return shade(c, 0.88)
        return sheet(side, i, j, w, h)

    def cab(side, i, j, w, h):
        if side in ("front", "back"):
            if 1 <= j <= 8 and 1 <= i <= w - 2:
                return STREAK if (i + 2 * j) % 11 in (4, 5) else GLASS
        if side in ("right", "left"):
            front = i if side == "left" else w - 1 - i
            if 1 <= j <= 8 and (2 <= front <= 11 or 13 <= front <= 20):
                return STREAK if (front + j) % 9 in (3, 4) else GLASS
        return shade(c, {"up": 1.05, "down": 0.6}.get(side, 0.98))
    f.box("body", "telaio", (-11, 6, -40), (22, 4, 80), metal(black))
    f.box("body", "cofano", (-14, 10, -42), (28, 10, 18), bonnet)

    def door(mirrored):
        def paint(side, i, j, w, h):
            front = (w - 1 - i) if mirrored else i
            if front in (3, 23) and j > 0:
                return shade(c, 0.76)
            if j == 3 and 18 <= front <= 20:
                return (48, 50, 54)
            return sheet(side, i, j, w, h)
        return paint
    words = "AIB" if k == 0 else None

    def low(side, i, j, w, h):
        if side in ("right", "left"):
            under = door(side == "right")
            return lettering(words, white, 8, 1, under, mirrored=side == "left")(side, i, j, w, h) if words else under(side, i, j, w, h)
        return sheet(side, i, j, w, h)
    f.box("body", "cabina_bassa", (-14, 10, -24), (28, 10, 26), low)
    f.box("body", "cabina_alta", (-13, 20, -21), (26, 10, 22), cab)
    f.box("body", "paraurti", (-14, 6, -44), (28, 5, 3), metal((56, 58, 62)))
    f.box("body", "paraurti_dietro", (-14, 6, 39), (28, 4, 2), metal((56, 58, 62)))
    f.box("body", "targa", (-5, 7, 41), (10, 2, 0), lambda side, i, j, w, h: WHITE if side == "back" else None)
    for name, x in (("specchio_sx", -17), ("specchio_dx", 15)):
        f.box("body", name, (x, 20, -21), (2, 4, 1), lambda side, i, j, w, h: (150, 170, 184) if side == "back" else (52, 54, 58))
    # the open bed
    f.box("body", "pianale", (-13, 10, 2), (26, 2, 36), lambda side, i, j, w, h: (88, 92, 96) if side == "up" and i % 4 else (70, 74, 78))
    for name, x in (("sponda_sx", -14), ("sponda_dx", 12)):
        f.box("body", name, (x, 10, 2), (2, 10, 37), (lambda side, i, j, w, h: lettering("FORESTALE", white, 1, 0, sheet, mirrored=side == "left")(side, i, j, w, h) if side in ("right", "left") else sheet(side, i, j, w, h)) if k == 1 else sheet)
    f.box("body", "sponda_dietro", (-12, 11, 37), (24, 9, 2), lambda side, i, j, w, h: RED if side == "back" and (i < 2 or i >= w - 2) and 2 < j < 7 else sheet(side, i, j, w, h))
    f.box("body", "sponda_davanti", (-12, 12, 2), (24, 9, 1), sheet)
    # the module: the tank, the pump, the reel with its hose, the beaters lashed on top
    f.box("body", "serbatoio", (-10, 12, 5), (20, 13, 18), lambda side, i, j, w, h: None if not aib else shade((224, 226, 222) if k else (240, 206, 60), (1.05 if side == "up" else 0.96) * (0.9 if i % 6 == 5 else 1)))
    f.box("body", "naspo", (-8, 13, 25), (16, 11, 10), lambda side, i, j, w, h: None if not aib else (196, 44, 38) if side in ("right", "left") and math.hypot(i - w / 2 + 0.5, j - h / 2 + 0.5) < 1.6 else (58, 60, 64) if side in ("right", "left") else shade((214, 200, 60), 1.0 if (j if side in ("front", "back") else i) % 2 else 0.8))
    f.box("body", "pompa", (9, 13, 27), (3, 6, 7), lambda side, i, j, w, h: None if not aib else metal((150, 40, 34))(side, i, j, w, h))
    f.box("body", "cassetta", (-9, 12, 6), (12, 7, 10), lambda side, i, j, w, h: None if aib else WOOD if side != "up" and j % 3 != 2 else (96, 132, 60) if side == "up" else PLANK)
    f.box("body", "tanica", (5, 12, 8), (5, 9, 7), lambda side, i, j, w, h: None if aib else shade((60, 104, 150), 1.05 if side == "up" else 0.95))
    f.box("body", "corda", (-6, 12, 24), (9, 3, 9), lambda side, i, j, w, h: None if aib else shade((198, 168, 112), 1.0 if (i + j) % 2 else 0.82))
    f.box("body", "lampeggiante", (-6, 30, -14), (12, 3, 4), lambda side, i, j, w, h: None if not aib else AMBER if (i // 2) % 2 or side == "up" else (150, 92, 26))
    person(f, "driver", (-6, 13, -9), DRIVERS[k % 4]["skin"], DRIVERS[k % 4]["hair"], ("#E2CE3A", "#5E7A4A", "#B84A3A", "#7A8FB0")[k], moustache=k == 2, reach=54)
    return f


# ---------------------------------------------------------------- the small electric bus of the old town

def minibus(colour, k):
    """The "pollicino": five metres and a quarter, one door in the middle of the right side, glass all round, a wave of colour along the flanks. The other liveries have their
    trade on a board along the edges of the roof; the school bus is yellow up to the windows, with a black stripe."""
    f = Figure(2205, 512, 512, 0.014)
    trade = (None, "BANCA", "SCUOLABUS", "NAVETTA")[k]
    c = hexc(colour)
    white, light, black = (238, 239, 236), mix(c, (255, 255, 255), 0.42), (24, 24, 26)
    paint = metal(white)
    f.bone("body", (0, 0, 0))
    f.bone("hull", (0, 4, 0), "body")
    f.bone("vetri", (0, 4, 0), "body")
    for name, x, z in (("wheel_fl", -15, -28), ("wheel_fr", 15, -28), ("wheel_rl", -15, 28), ("wheel_rr", 15, 28)):
        wheel(f, name, (x, 5, z), 5, 4, cover=(206, 208, 206))
    low, top, high = 17, 34, 38  # the windows, the eaves
    door = (-9, 9)
    posts = {"right": (-24.5, 11.5, 25), "left": (-24.5, -6.5, 10, 26)}
    lean = math.radians(9)

    def edge(y):
        """Where the windscreen is at a height: it leans back."""
        return -42 + max(0.0, y - 14) * math.tan(lean)

    def wave(z):
        """The upper edge of the colour along the flank."""
        return 11.5 + 3.2 * math.sin((z + 44) / 88 * math.pi * 1.5 + 0.5)

    def at(side, z0, i, j):
        return z0 + 42 - i - 0.5, high - j - 0.5

    def window(here, z, y):
        if here == "right" and door[0] <= z < door[1]:
            n = (z - door[0]) % 9
            return 8 < y < top and 1.1 < n < 7.9
        if any(abs(z - p) < 1.1 for p in posts[here]) or here == "right" and (door[0] - 1.6 < z < door[1] + 1.6):
            return False
        return low < y < top and edge(y) + 2.6 < z < 39.5 and not (y > top - 1 and (z > 38.5 or z < edge(y) + 3.6))

    def wall(here, z0):
        def colour_of(side, i, j, w, h):
            if side not in ("right", "left"):
                return None
            z, y = at(here, z0, i, j)
            if z < edge(y) - 0.3 or window(here, z, y):
                return None
            if side != here:  # from inside
                return (198, 201, 199) if y > low - 1 else (150, 156, 158)
            if here == "right" and door[0] <= z < door[1]:
                return (40, 42, 46) if y < top + 1.5 else shade(white, 0.92)
            if min(math.hypot(z - 28, y - 5), math.hypot(z + 28, y - 5)) < 6.9:
                return black
            if here == "right" and -22 < z < -11 and y > top + 0.2:
                return black  # the number of the line: the game writes it
            if y < 5.2:
                return (74, 78, 80)
            if k == 2:
                return (30, 30, 32) if 10.2 < y < 11.6 else shade(c, 0.94 if y < 7 else 1.02) if y < low - 1 else (52, 55, 60) if y < top + 1 and z < 40.4 else c
            edge_of = wave(z)
            if y < edge_of:
                return shade(c, 0.94 if y < 7 else 1.0)
            if y < edge_of + 1.6:
                return light
            if y > low - 1 and y < top + 1 and z < 40.4:
                return (52, 55, 60)  # the dark band the windows are in
            return shade(white, 1.04 if y > high - 1.2 else 1.0)
        return colour_of
    for n, z0 in enumerate((-42, 0)):
        for here in ("right", "left"):
            name = ("destra" if here == "right" else "sinistra") + "_%d" % n
            s = 1 if here == "right" else -1
            f.box("hull", "parete_" + name, (16 if s > 0 else -17, 4, z0), (1, 34, 42), wall(here, z0))
            f.box("vetri", "vetro_" + name, (s * 16.5, 4, z0), (0, 34, 42), lambda side, i, j, w, h, r=here, z=z0: None if side not in ("right", "left") or not window(r, *at(r, z, i, j)) else STREAK if (i + j) % 21 in (4, 5) else GLASS)
        f.box("hull", "pavimento_%d" % n, (-16, 5, z0), (32, 1, 42), lambda side, i, j, w, h: ((86, 92, 96) if (i + j) % 5 else (74, 80, 84)) if side == "up" else DARK if side == "down" else None, like="pavimento_0" if n else None)
    # the roof comes in towards the top; the batteries lie on it
    f.box("hull", "tetto", (-16, 38, -38), (32, 1, 80), lambda side, i, j, w, h: (218, 219, 214) if side == "down" else shade(white, 1.04 if side == "up" else 0.97))
    f.box("hull", "tetto_alto", (-14, 39, -35), (28, 1, 74), lambda side, i, j, w, h: shade(white, 1.07 if side == "up" and i % 9 else 0.95))
    f.box("hull", "batterie", (-10, 40, 4), (20, 3, 28), lambda side, i, j, w, h: shade((206, 210, 208), 0.82 if side == "up" and j % 5 == 0 else 1.0) if side in ("up", "down") or not 5 < i < 12 or j != 1 else c)
    # the board of the trade along the two edges of the roof, clear on the "pollicino"
    def board(side, i, j, w, h):
        if not trade or side in ("up", "down", "front", "back"):
            return shade(c, 1.05) if trade else None
        ground, ink = (c, (26, 26, 28)) if k == 2 else (c, (250, 248, 240))
        if j in (0, h - 1) or i in (0, w - 1):
            return shade(ground, 0.8)
        return lettering(trade, ink, (w - 4 * len(trade) + 1) // 2, 1, lambda *a: ground, mirrored=side == "left")(side, i, j, w, h)
    for name, x in (("destra", 14.2), ("sinistra", -15.2)):
        f.box("hull", "tabella_" + name, (x, 39.4, -25), (1, 7, 40), board)
    f.box("hull", "presa_aria", (-7, 40, -20), (14, 2, 12), lambda side, i, j, w, h: shade((196, 200, 198), 0.75 if side == "front" and i % 2 else 1.0))

    # the face: a low nose with round lamps, and over it the windscreen, that leans
    def nose(side, i, j, w, h):
        if side != "front":
            return shade(white, 1.02) if side == "up" else paint(side, i, j, w, h)
        a, y = min(i, w - 1 - i), 14 - j - 0.5
        r = math.hypot(a - 4.5, y - 9.5)
        if r < 2.6:
            return SPARK if r < 0.8 else LAMP
        if r < 3.5:
            return CHROME
        if a == 9 and 8 < y < 11:
            return AMBER
        if y < 5.4:
            return (74, 78, 80)
        if a > 11 and 6 < y < 9:
            return (44, 46, 50) if j % 2 else (58, 60, 64)
        return c if y < 7.6 else light if y < 8.7 and a > 8 else white
    f.box("hull", "muso", (-17, 4, -44), (34, 10, 2), nose)
    f.box("hull", "paraurti", (-16, 3, -45), (32, 3, 1), plain((70, 73, 76)))
    f.box("hull", "targa_davanti", (-5, 3.6, -45.2), (10, 2, 0), lambda side, i, j, w, h: (48, 70, 150) if i in (0, w - 1) else WHITE)
    f.bone("fronte", (0, 14, -43), "hull", (9, 0, 0))

    def brow(side, i, j, w, h):
        y = h - j - 0.5  # over the nose
        if side not in ("front", "back"):
            return paint(side, i, j, w, h)
        if 1 < y < 18.6 and 1 < i < w - 2:
            return None
        if side == "back":
            return (150, 156, 158)
        return black if y > 18.6 and 2 < i < w - 3 else (52, 55, 60) if y < 19 else white
    f.box("fronte", "cornice", (-17, 14, -43.5), (34, 24, 1), brow)
    f.bone("vetro_fronte", (0, 14, -43), "vetri", (9, 0, 0))
    f.box("vetro_fronte", "parabrezza", (-15, 15, -43), (30, 18, 0), glass(every=23))
    f.box("fronte", "tergi", (-9, 15.2, -44), (17, 1, 0), lambda side, i, j, w, h: TREAD)

    def behind(side, i, j, w, h):
        y = high - j - 0.5
        if side not in ("front", "back"):
            return paint(side, i, j, w, h)
        a = min(i, w - 1 - i)
        if 18 < y < 33 and 3 < a:
            return None
        if side == "front":
            return (150, 156, 158)
        if y > 33.6 and a > 10:
            return black
        if a in (1, 2, 3) and 8 < y < 17:
            return AMBER if y > 14.6 else RED if y > 10 else (238, 236, 230)
        if 17 < y < 34:
            return (52, 55, 60)
        if 12 < y < 16 and abs(i - w / 2 + 0.5) < 3:  # where one plugs it in
            return (70, 74, 76) if abs(i - w / 2 + 0.5) < 2 and 12.8 < y < 15.2 else light
        return (74, 78, 80) if y < 5.2 else c if y < 9 else light if y < 10.4 else shade(white, 0.97)
    f.box("hull", "dietro", (-17, 4, 42), (34, 34, 1), behind)
    f.box("vetri", "vetro_dietro", (-13, 18, 42.5), (26, 15, 0), glass(every=23))
    f.box("hull", "targa_dietro", (-5, 6, 43.2), (10, 2, 0), lambda side, i, j, w, h: (48, 70, 150) if i in (0, w - 1) else WHITE)
    f.box("hull", "paraurti_dietro", (-16, 3, 43), (32, 2, 1), plain((70, 73, 76)))
    for name, s in (("destro", 1), ("sinistro", -1)):
        f.box("hull", "specchio_" + name, (s * 19 - 1.5, 22, -40), (3, 6, 1), lambda side, i, j, w, h: (190, 210, 220) if side == "back" else RUBBER)
        f.box("hull", "braccetto_" + name, (s * 17.6 - 1, 28, -40), (2, 1, 1), plain(RUBBER))
    # inside: single seats, yellow rails, the driver's place
    cloth, dots = hexc("#3B7C6A"), hexc("#E6C23A")
    first = None
    for n, (x, z) in enumerate(((-10, -9.6), (-10, 4.8), (-10, 19.2), (10, 19.2), (-10, 33.6), (10, 33.6))):
        fabric = lambda side, i, j, w, h: light if (i * 3 + j * 5) % 13 == 0 else shade(cloth, 0.86 if side in ("right", "left") else 1.0)  # noqa: E731
        f.box("hull", "posto_%d" % n, (x - 5, 6, z - 4), (10, 5, 8), fabric, 0.2, like=first and "posto_0")
        f.box("hull", "spalliera_%d" % n, (x - 5, 11, z + 3), (10, 11, 1), fabric, 0.3, like=first and "spalliera_0")
        f.box("hull", "maniglia_%d" % n, (x - 4, 22, z + 3), (8, 1, 1), plain(dots), -0.2, like=first and "maniglia_0")
        first = True
    for n, (x, z) in enumerate(((4, -10), (4, 10), (-3, -17), (-3, 26))):
        f.box("hull", "palo_%d" % n, (x - 0.5, 6, z), (1, 32, 1), plain(dots), -0.1, like="palo_0" if n else None)
    f.box("hull", "parete_autista", (-16, 6, -19), (12, 17, 1), lambda side, i, j, w, h: (120, 126, 130) if side in ("front", "back") and 0 < j else dots)
    f.box("hull", "cruscotto", (-15, 11, -40), (30, 4, 4), lambda side, i, j, w, h: (228, 230, 220) if side == "back" and j == 1 and 20 < i < 27 and i % 3 else (62, 64, 70))
    f.bone("volante", (-9, 16, -35.4), "hull", (-50, 0, 0))
    ring = lambda side, i, j, w, h: None if side not in ("front", "back") else TREAD if 2.7 < math.hypot(i - 3.5, j - 3.5) < 4.2 or j == 4 and 1 <= i <= 6 else None  # noqa: E731
    f.box("volante", "volante_corona", (-13, 13, -35.4), (8, 8, 0), ring)
    f.box("hull", "sedile_autista", (-13, 6, -30), (8, 6, 7), plain(DARK))
    f.box("hull", "spalliera_autista", (-13, 12, -24), (8, 11, 2), plain(DARK))
    person(f, "driver", (-9, 12, -27), DRIVERS[(k + 2) % 4]["skin"], DRIVERS[(k + 2) % 4]["hair"], "#A9C0D8", moustache=k == 2, reach=56)
    return f


MADE = {"motorino": motorino, "utilitaria": utilitaria, "motocarro": motocarro, "autobus": autobus, "corriera": corriera, "minibus": minibus, "bici": bici, "monopattino": monopattino, "autocarro": autocarro, "trattore": trattore, "cisterna": cisterna, "fuoristrada": fuoristrada}


def lit(image):
    """Only the lamps of a picture: what shines in the evening."""
    out = image.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            px[x, y] = px[x, y][:3] + (255,) if px[x, y][3] == 254 else (0, 0, 0, 0)
    return out


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    mcp = Mcp()
    try:
        bodies = []
        for name, make in MADE.items():
            if len(sys.argv) > 2 and name not in sys.argv[2:]:
                bodies.append(entita_bb.geometry(name, entita_bb.exported(name.capitalize() + "Model")))
                continue
            figures = [make(colour, k) for k, colour in enumerate(COLOURS[name])]
            for k, f in enumerate(figures):
                if f.where != figures[0].where:
                    raise ValueError("%s: the livery %d is not laid out as the first" % (name, k))
                f.skin.img.save(os.path.join(OUT, "%s_%d.png" % (name, k)))
            lit(figures[0].skin.img).save(os.path.join(OUT, name + "_luci.png"))
            code = entita_bb.build(mcp, "veicoli", name, figures[0].dictionary(), [("%s_%d" % (name, k), f.skin.img) for k, f in enumerate(figures)], name.capitalize() + "Model")
            bodies.append(entita_bb.geometry(name, code))
            print(name, len(figures[0].boxes), "boxes, sheet full up to", sum(s[1] for s in figures[0].shelves), "of", figures[0].size[1])
        with open(MESH, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.shape("it.trapanimafia.vehicles.client", "VeicoliMesh", DOC, "\n".join(bodies)))
        print(MESH)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("veicoli/" + n, None, 0, v) for n in MADE if len(sys.argv) < 3 or n in sys.argv[2:] for v in ("three-quarter", "front", "left", "back")], cols=4, size=480)
    finally:
        mcp.close()
