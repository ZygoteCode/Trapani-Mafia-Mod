"""
The boats made of free faces (phase 15 [NC3-211]): one way to make a hull for all of them, that opens towards the bow and closes at the stern without a gap, and the round things that stand on a deck. What is square and seen from
afar, the decks and their windows, comes from gen_navi and gen_regata as it is. See gen_mezzi.

They look north (-z). The large ones have the water at 0 and a unit of a quarter of a block (cruise ship, ferry) or of an eighth (hydrofoil, trawler), as in world/live/mare/Nave; the rowing boats a sixteenth.
"""
import math

import gen_navi as navi
import gen_regata as regata
from entita_bb import hexc, mix, plain, shade
from gen_navi import DARK, GLASS, GREEN, GREY, LAMP, LIT, ORANGE, RED, SNOW, STEEL, TEAK, WHITE, noise
from mesh_bb import Mesh, cross, sub
from mezzi_comuni import Guscio, asta, away, between, carena, casco, cerchio, left, lettera, palla, right, sbarra, smooth, tornio, unit


class Senza:
    """An older model of boxes drawn into a mesh, but for the pieces whose names begin with some words: those are made anew."""

    def __init__(self, m, *names):
        self.m, self.names, self.bones = m, names, m.bones

    def out(self, name):
        for hand in ("right_", "left_"):
            name = name[len(hand):] if name.startswith(hand) else name
        return name.startswith(self.names)

    def bone(self, name, pivot, parent=None, turn=None):
        return name if self.out(name) or name in self.m.bones else self.m.bone(name, pivot, parent, turn)

    def box(self, bone, name, at, size, paint=None, swell=0, like=None):
        if not self.out(name):
            self.m.box(bone, name, at, size, paint, swell, like)

    def pair(self, bone, name, at, size, paint, swell=0):
        if not self.out(name):
            self.m.pair(bone, name, at, size, paint, swell)


# ---------------------------------------------------------------- hulls

def scafo(m, bone, zs, half, keel, rail, paint, levels, group="scafo", d=1, strakes=False, inside=False, hands=(1, -1)):
    """
    A hull through stations along z: half(z, y) is half its breadth at a height, keel(z) and rail(z) its lower and its upper edge. paint(hand, z, y) is its drawing seen from the side; with strakes its last number is how far up
    the side one is, from 0 to 1, so that the planks follow the sheer. inside draws the skin one sees from within.
    """
    y0, y1 = min(keel(z) for z in zs), max(rail(z) for z in zs)
    tall = 1.0 if strakes else y1 - y0
    h = math.ceil((y1 - y0) * d)
    for hand in hands:
        turn = right if hand > 0 else left
        region = m.region(math.ceil((zs[-1] - zs[0]) * d), h, lambda i, j, hand=hand: paint(hand, zs[0] + (i + 0.5) / d, 1 - (j + 0.5) / h if strakes else y1 - (j + 0.5) / d))
        rows = []
        for t in levels:
            row = []
            for z in zs:
                y = keel(z) + (rail(z) - keel(z)) * t
                row.append(turn((max(0.0, half(z, y)), y, z)))
            rows.append(row)
        where = {"towards": (0, (y0 + y1) / 2, (zs[0] + zs[-1]) / 2)} if inside else {"inside": lambda four: (0, sum(p[1] for p, _, _ in four) / 4 + (y1 - y0) * 0.12, max(zs[0] + (zs[-1] - zs[0]) * 0.1, sum(p[2] for p, _, _ in four) / 4))}
        m.grid(bone, group, rows, lambda p, r, c: region.at((p[2] - zs[0]) / (zs[-1] - zs[0]), 1 - levels[r] if strakes else (y1 - p[1]) / tall), **where)


def ponte(m, bone, group, zs, half, height, region, up=True):
    """A deck between the two sides: region is a picture of all of it, seen from above."""
    wide = max(half(z) for z in zs)
    for a, b in zip(zs, zs[1:]):
        four = [(half(a), height(a), a), (-half(a), height(a), a), (-half(b), height(b), b), (half(b), height(b), b)]
        m.quad(bone, group, four, [region.at(0.5 - p[0] / (2 * wide), (p[2] - zs[0]) / (zs[-1] - zs[0])) if region.w > 4 else region.middle() for p in four], towards=(0, 9999 if up else -9999, (a + b) / 2))


def specchio_poppa(m, bone, group, z, half, y0, y1, region, steps=8, way=1):
    """The flat end of a hull: the outline of its last station, closed."""
    ys = [y0 + (y1 - y0) * q / steps for q in range(steps + 1)]
    wide = max(half(y) for y in ys)
    for a, b in zip(ys, ys[1:]):
        four = [(-half(b), b, z), (half(b), b, z), (half(a), a, z), (-half(a), a, z)]
        m.quad(bone, group, four, [region.at(0.5 + p[0] / (2 * wide), (y1 - p[1]) / (y1 - y0)) for p in four], towards=(0, (y0 + y1) / 2, z + 9999 * way))


def falchetta(m, bone, group, zs, half, rail, wide, high, colour):
    """The gunwale: a square bar along the upper edge of both sides, inwards by wide."""
    for turn in (right, left):
        outer, top, inner, low = ([], [], [], [])
        for z in zs:
            x, y = max(0.0, half(z)), rail(z)
            outer.append(turn((x + 0.3, y - 0.2, z)))
            top.append(turn((x + 0.3, y + high, z)))
            inner.append(turn((max(0.0, x - wide), y + high, z)))
            low.append(turn((max(0.0, x - wide), y - 0.2, z)))
        for q in range(len(zs) - 1):
            mid = between(between(outer[q], inner[q + 1], 0.5), between(top[q], low[q + 1], 0.5), 0.5)
            for a, b in ((outer, top), (top, inner), (inner, low)):
                m.quad(bone, group, [a[q], a[q + 1], b[q + 1], b[q]], [colour.middle()] * 4, inside=mid)


def prua(points, z0, power=2.0):
    """How a breadth closes towards the bow: (breadth, where it begins to close, where it is nothing)."""
    wide, begin, end = points
    return lambda z: wide if z >= begin else 0.0 if z <= end else wide * (1 - ((begin - z) / (begin - end)) ** power)


def carena_nave(deck, water, keel, rail, bottom, flare=1.6, bilge=4.0):
    """The half breadth of a ship at a place and a height, from those at its deck and at the water: round under it, flaring over it where the bow opens."""
    def half(z, y):
        b, w, k, h = deck(z), water(z), keel(z), rail(z)
        if k >= 0:  # over the water there is only the raking stem
            return b * max(0.0, (y - k) / max(0.01, h - k)) ** 0.75
        if y >= 0:
            return w + (b - w) * min(1.0, y / h) ** flare
        return w * max(0.0, 1 - (y / k) ** bilge) ** 0.5
    return half


def salvagente(m, bone, at, r, axis=(1, 0, 0), name="salvagente"):
    """A lifebuoy: a ring, white and orange."""
    skin = m.where.setdefault("salvagente", m.region(16, 4, lambda i, j: ORANGE if i % 8 < 4 else SNOW))
    tornio(m, bone, name, at, axis, [(0, r * 0.62), (r * 0.18, r * 0.5), (r * 0.36, r * 0.62), (r * 0.36, r * 0.9), (r * 0.18, r), (0, r * 0.9), (0, r * 0.62)], 10, skin)


def gomma(m, bone, at, r, axis=(1, 0, 0), name="parabordo"):
    """An old tyre hung on the side."""
    skin = m.where.setdefault("gomma", m.region(12, 4, lambda i, j: (52, 52, 54) if (i + j) % 4 == 0 else (34, 34, 36)))
    tornio(m, bone, name, at, axis, [(0, r * 0.55), (0, r * 0.92), (r * 0.3, r), (r * 0.6, r * 0.92), (r * 0.6, r * 0.55), (r * 0.3, r * 0.5)], 10, skin)


def scialuppa(m, bone, at, long_, wide, high, cover=ORANGE):
    """A lifeboat with its cover, its two ends pointed."""
    x, y, z = at
    white, top = m.where.setdefault("scialuppa", m.swatch(SNOW)), m.where.setdefault("scialuppa_telo", m.region(24, 6, lambda i, j: GLASS if 1 < j < 4 and i % 6 > 1 and 2 < i < 21 else cover))
    stations = [(-1, 0.05), (-0.82, 0.6), (-0.5, 0.95), (0.5, 0.95), (0.82, 0.6), (1, 0.05)]
    for turn in (right, left):
        low, mid, up = [], [], []
        for t, f in stations:
            pz = z + t * long_ / 2
            low.append((x + turn((wide * 0.24 * f, 0, 0))[0], y + high * 0.12 * (1 - f), pz))
            mid.append((x + turn((wide * 0.5 * f, 0, 0))[0], y + high * 0.45, pz))
            up.append((x + turn((wide * 0.34 * f, 0, 0))[0], y + high * (0.55 + 0.4 * f), pz))
        m.grid(bone, "scialuppa", [mid, low], lambda *_: white.middle(), inside=(x, y + high * 0.5, z))
        m.grid(bone, "scialuppa", [up, mid], lambda p, r, c: top.at(c / 5, 0.2 + r * 0.8), inside=(x, y + high * 0.3, z))
        m.grid(bone, "scialuppa", [up, [(x, p[1] + high * 0.06, p[2]) for p in up]], lambda *_: top.at(0.02, 0.02), towards=(x, y + 999, z))


def camino(m, bone, at, long_, wide, high, side, top, rake=0.12, group="fumaiolo"):
    """A funnel: rounded, leaning back; side(z, y) is its drawing, from 0 to 1 along and up."""
    x, y, z = at
    n = 12
    skin = m.region(48, 24, lambda i, j: side((i + 0.5) / 48, 1 - (j + 0.5) / 24))
    round_ = [((abs(math.cos(t)) ** 0.75) * math.copysign(1, math.cos(t)), (abs(math.sin(t)) ** 0.75) * math.copysign(1, math.sin(t))) for t in ((q + 0.5) * 2 * math.pi / n for q in range(n + 1))]
    ring = lambda t, f: [(x + a * wide / 2 * f, y + high * t, z + b * long_ / 2 * f + high * t * rake * 2) for a, b in round_]  # noqa: E731
    rows = [ring(0, 1.0), ring(0.5, 0.96), ring(1.0, 0.9)]
    m.grid(bone, group, rows, lambda p, r, c: skin.at(0.5 + round_[c][1] / 2, 1 - (0, 0.5, 1)[r]), inside=(x, y + high / 2, z + high * rake))
    lip = [(p[0], p[1] - high * 0.03, p[2]) for p in ring(1.0, 0.72)]
    m.grid(bone, group, [rows[-1], lip], lambda *_: top.middle(), towards=(x, y + high * 9, z))
    for q in range(1, n - 1, 2):
        m.quad(bone, group, [lip[0], lip[q], lip[q + 1], lip[min(q + 2, n - 1)]], [top.middle()] * 4, towards=(x, y + high * 9, z))


# ---------------------------------------------------------------- the ferry

def traghetto(colour, k):
    """The ferry for the islands, 92 metres: a hull that flares at the bow, the garage behind its ramp, two funnels side by side. No real one's colours, no name."""
    m = Mesh(2661, 1024, 1024, 0.012)
    blue, light = hexc("#24588C"), hexc("#E0B040")
    navi.traghetto(Senza(m, "fianco_", "prua", "castello", "ponte_", "poppa", "albero", "radar", "fumaiolo_", "scialuppa_", "argano"))
    deck, water = prua((32.0, -92, -187), 0, 2.3), prua((31.0, -88, -175), 0, 1.8)
    z1, high = 178.0, 26.0
    keel = lambda z: -18.0 if z >= -150 else -18 + 18 * ((-150 - z) / 25) ** 1.6 if z > -175 else 26 * (-175 - z) / 12  # noqa: E731
    rail = lambda z: high + 3.4 * smooth((-120 - z) / 50)  # noqa: E731
    half = carena_nave(deck, water, keel, rail, -18)
    zs = [-186.6, -183, -178, -172, -164, -154, -142, -128, -112, -92, -40, 20, 90, 150, z1]

    def side(hand, z, y):
        if y < -2:
            return shade((96, 44, 42), 0.95 if int(y) % 4 == 0 else 1.0)
        if y < 1.5:
            return (40, 46, 54)
        if y < 12:
            return shade(blue, 0.95 if z % 26 < 0.5 else 1.0)
        if y < 13.6:
            return light
        if 17 < y < 23 and -90 < z < 150 and 3 <= z % 11 < 8:
            edge = 3.5 <= z % 11 < 7.5 and 17.5 < y < 22.5
            return (44, 50, 58) if edge else shade(WHITE, 0.8)  # openings of the garage
        if hand and -168 < z < -164.6 and 14.6 < y < 18:
            return (30, 34, 40)  # where the chain of the anchor goes in
        return shade(WHITE, 0.93 if z % 26 < 0.5 or 24.4 < y < 25 else 1.0)
    scafo(m, "hull", zs, half, keel, rail, side, (0, 0.12, 0.3, 0.42, 0.55, 0.7, 0.85, 1), d=2)
    fore = [z for z in zs if z <= -92]
    green = m.region(64, 96, lambda i, j: shade((92, 122, 96), 0.94 if (i + j) % 9 == 0 else 1.0))
    ponte(m, "hull", "castello", fore, lambda z: max(0, half(z, high) - 0.3), lambda z: high, green)
    ponte(m, "hull", "ponte", [-92, 40, z1], lambda z: 31.6, lambda z: high, green)
    white = m.swatch(shade(WHITE, 0.96))
    for turn in (right, left):  # the bulwark round the bow, from within
        m.grid("hull", "murata", [[turn((max(0, deck(z) - 0.5), rail(z), z)) for z in fore], [turn((max(0, half(z, high) - 0.4), high, z)) for z in fore]], lambda *_: white.middle(), towards=(0, high + 2, -110))
    dark = (30, 34, 40)
    back = m.region(126, 88, lambda i, j: dark if 17 < i < 108 and 8 < j < 60 else shade(WHITE, 0.8) if 15 < i < 110 and 6 < j < 62 else side(0, 175, 26 - (j + 0.5) / 2))
    specchio_poppa(m, "hull", "poppa", z1, lambda y: half(z1, y), -18, high, back)
    # a belt of rubber along the sides, the anchors, the windlass with its two drums
    belt = m.swatch((52, 56, 62))
    for turn in (right, left):
        for a, b in zip(zs[8:], zs[9:]):
            sbarra(m, "hull", "parabordo", turn((half(a, 14) + 0.4, 14.4, a)), turn((half(b, 14) + 0.4, 14.4, b)), 1.2, 1.4, belt, False)
        asta(m, "hull", "ancora", [turn((half(-166, 15) + 0.9, 16.6, -166)), turn((half(-166, 12) + 1.2, 11.6, -166))], 0.6, belt, 5)
        asta(m, "hull", "ancora", [turn((half(-168, 12) + 1.4, 12.6, -168.4)), turn((half(-166, 11) + 1.4, 11.0, -166)), turn((half(-164, 12) + 1.4, 12.6, -163.6))], 0.7, belt, 5)
        tornio(m, "hull", "argano", turn((4.4, 28.6, -149)), turn((1, 0, 0)), [(0, 2.4), (0.8, 2.4), (0.8, 1.6), (3.6, 1.6), (3.6, 2.4), (4.4, 2.4)], 10, m.where.setdefault("argano", m.swatch((206, 208, 206))), (belt, belt))
        for z in (-160, -138):
            tornio(m, "hull", "bitta", turn((deck(z) - 4, high, z)), (0, 1, 0), [(0, 1.0), (2, 1.0), (2.2, 1.5), (2.8, 1.5)], 8, belt, (None, belt))
    # the funnels, the mast with its radar, the domes, the boats
    F = -96
    for s in (1, -1):
        camino(m, "ponti", (s * 18, 48, 44), 20, 10, 21, lambda a, t: (30, 32, 36) if t > 0.88 else light if 0.6 < t < 0.76 else blue, m.where.setdefault("nero", m.swatch((26, 28, 30))))
        scialuppa(m, "ponti", (s * 32.6, 38, 7), 27, 9, 8.4)
        for z in (-4, 18):
            asta(m, "ponti", "gruetta", [(s * 28.4, 37, z), (s * 29, 47, z), (s * 32.4, 48.4, z)], 0.5, white, 5, False)
            asta(m, "ponti", "gruetta", [(s * 32.4, 48.4, z), (s * 32.6, 46, z)], 0.18, belt, 4, False)
    for a, b in (((-3.4, 57, F + 30), (0, 76, F + 26)), ((3.4, 57, F + 30), (0, 76, F + 26)), ((0, 57, F + 21), (0, 79, F + 26))):
        asta(m, "ponti", "albero", [a, b], [0.9, 0.6], white, 6)
    asta(m, "ponti", "albero", [(-7, 71, F + 26), (7, 71, F + 26)], 0.45, white, 5)
    m.box("ponti", "radar", (-6.5, 73.4, F + 24.4), (13, 1, 2), plain((60, 66, 72)))
    m.box("ponti", "luce_albero_testa", (-1, 79, F + 25), (2, 2, 2), lambda *_: LAMP)
    for x in (-11, 11):
        palla(m, "ponti", "cupola", (x, 60, F + 28), 2.8, white, 10)
    return m


# ---------------------------------------------------------------- the cruise ship

def crociera(colour, k):
    """A small ship for cruises, 148 metres: white, a blue line along the hull that rises at the bow, balconies on three decks, the boats under them, a pool, a funnel with a wave on it. Invented: no real company, no name."""
    m = Mesh(2662, 1024, 1024, 0.01)
    navy, sky, B = hexc("#1F4E79"), hexc("#3C8DBC"), 284.0
    navi.crociera(Senza(m, "fianco_", "prua", "castello", "ponte_", "poppa", "ancora_", "argano", "gruetta", "albero", "radar", "cupola_radar", "fumaiolo", "scarico_", "scialuppa_", "gru_"))
    fore, astern = prua((40.0, -176, -299), 0, 2.4), lambda z: 1.0 if z < 252 else max(0.0, 1 - ((z - 252) / 46) ** 2.6)
    deck, water = lambda z: fore(z) * astern(z), lambda z: prua((39.0, -170, -284), 0, 1.8)(z) * (astern(z) if z > 252 else 1)  # noqa: E731
    keel = lambda z: -22.0 if -250 <= z <= 240 else -22 + 22 * ((-250 - z) / 34) ** 1.6 if -284 < z < -250 else 28 * (-284 - z) / 15 if z <= -284 else -22 + 15 * ((z - 240) / 44) ** 1.5  # noqa: E731
    rail = lambda z: 28.0 + 3.0 * smooth((-200 - z) / 70)  # noqa: E731
    half = carena_nave(deck, water, keel, rail, -22)
    zs = [-298.6, -294, -288, -281, -272, -260, -246, -228, -206, -176, -90, 0, 90, 180, 240, 252, 262, 270, 277, B]
    door = navi.DOOR

    def side(hand, z, y):
        line = 11.5 + 9 * smooth((-150 - z) / 130)  # the blue line goes up at the bow
        if y < -2:
            return shade((112, 40, 40), 0.95 if int(y) % 5 == 0 else 1.0)
        if y < 2:
            return navy
        if door - 7 < z < door + 7 and 8 < y < 22:
            return (206, 210, 212) if not (door - 5.6 < z < door + 5.6 and y < 20.6) else (*mix((120, 96, 70), (255, 214, 150), min(1, (y - 8) / 9)), 253)
        if line - 1.5 < y < line + 1.5:
            return navy if y < line + 0.4 else sky
        if 16.6 < y < 18.4 and -232 < z < 262 and 2 <= z % 7 < 3.8:
            return LIT if noise(math.floor(z / 7), 17) < 0.6 else GLASS
        if 6 < y < 8 and -180 < z < 250 and 4 <= z % 16 < 7:
            return LIT if noise(math.floor(z / 16), 6) < 0.45 else GLASS
        return shade(WHITE, 0.93 if z % 40 < 0.5 else 1.02 if y > 26 else 1.0)
    scafo(m, "hull", zs, half, keel, rail, side, (0, 0.12, 0.28, 0.42, 0.5, 0.64, 0.82, 1), d=1.6)
    front = [z for z in zs if z <= -176]
    teak, green = m.region(78, 60, lambda i, j: shade(TEAK, 0.9 if i % 4 == 0 else 1.0)), m.region(60, 60, lambda i, j: shade(navi.DECK, 0.95 if (i + j) % 9 == 0 else 1.0))
    ponte(m, "hull", "castello", front, lambda z: max(0, half(z, 28) - 0.3), lambda z: 28.0, green)
    ponte(m, "hull", "ponte", [z for z in zs if z >= -176], lambda z: max(1.0, deck(z)) * 0.985, lambda z: 27.0 if z > -176 else 28.0, teak)
    snow, steel, dark = m.swatch(shade(SNOW, 0.98)), m.swatch(STEEL), m.swatch((46, 50, 56))
    for turn in (right, left):
        m.grid("hull", "murata", [[turn((max(0, deck(z) - 0.5), rail(z), z)) for z in front], [turn((max(0, half(z, 28) - 0.4), 28, z)) for z in front]], lambda *_: snow.middle(), towards=(0, 30, -200))
        aft = [z for z in zs if z >= 180]
        asta(m, "hull", "ringhiera", [turn((max(0.4, deck(z) * 0.97), 31.6, z)) for z in aft], 0.35, steel, 4, False)
        for z in aft:
            asta(m, "hull", "ringhiera", [turn((max(0.4, deck(z) * 0.97), 27.6, z)), turn((max(0.4, deck(z) * 0.97), 31.6, z))], 0.25, steel, 4, False)
        x = half(-259, 18)
        asta(m, "hull", "ancora", [turn((x + 1.0, 21, -259)), turn((half(-259, 13) + 1.6, 14.6, -259))], 0.8, dark, 5)
        asta(m, "hull", "ancora", [turn((half(-262, 14) + 1.8, 16.2, -262.4)), turn((half(-259, 13) + 1.8, 14.0, -259)), turn((half(-256, 14) + 1.8, 16.2, -255.6))], 0.9, dark, 5)
        tornio(m, "hull", "argano", turn((4, 31.6, -254)), turn((1, 0, 0)), [(0, 3), (1, 3), (1, 2), (5, 2), (5, 3), (6, 3)], 10, m.where.setdefault("argano", m.swatch((214, 216, 214))), (dark, dark))
    asta(m, "hull", "gruetta", [(0, 28, -274), (0, 39, -274), (0, 42, -268)], [1.0, 0.8, 0.5], steel, 6)
    stern = m.region(100, 64, lambda i, j: LIT if 26 < i < 74 and 14 < 28 - (j + 0.5) * 35 / 64 and int(28 - (j + 0.5) * 35 / 64) % 8 in (2, 3, 4, 5) and i % 6 > 1 and noise(i // 6, j // 10) < 0.6 else side(0, 262, 28 - (j + 0.5) * 35 / 64))
    specchio_poppa(m, "hull", "poppa", B, lambda y: half(B, y), keel(B), 28, stern)
    # -- over the decks: the mast, the domes, the funnel with its wing, the boats on their cranes
    F = -186
    for a, b in (((-4, 88, F + 32), (0, 112, F + 28)), ((4, 88, F + 32), (0, 112, F + 28)), ((0, 88, F + 22), (0, 115, F + 28))):
        asta(m, "ponti", "albero", [a, b], [1.3, 0.8], snow, 6)
    asta(m, "ponti", "albero", [(-12, 103, F + 28), (12, 103, F + 28)], 0.7, snow, 5)
    m.box("ponti", "radar", (-9, 107.4, F + 26.6), (18, 1, 3), plain((60, 66, 72)))
    m.box("ponti", "luce_albero_testa", (-1, 115, F + 27), (2, 2, 2), lambda *_: LAMP)
    for x, z in ((0, F + 41), (-20, -40), (20, -40)):
        palla(m, "ponti", "cupola_radar", (x, 95 if x == 0 else 106, z), 5.4 if x == 0 else 4.4, snow, 12)
        asta(m, "ponti", "cupola_piede", [(x, 88 if x == 0 else 101, z), (x, 92 if x == 0 else 103, z)], 2.0, snow, 6)
    wave = lambda a, t: (30, 32, 36) if t > 0.95 else sky if abs(t - 0.5 - 0.12 * math.sin(a * 2 * math.pi)) < 0.07 else navy if t > 0.5 + 0.12 * math.sin(a * 2 * math.pi) else SNOW  # noqa: E731
    camino(m, "ponti", (0, 88, 98), 42, 23, 35, wave, m.where.setdefault("nero", m.swatch((26, 28, 30))), 0.1)
    for turn in (right, left):
        m.quad("ponti", "fumaiolo_ala", [turn((8, 118, 96)), turn((8, 118, 128)), turn((21, 122, 128)), turn((21, 122, 108))], [m.where.setdefault("blu", m.swatch(navy)).middle()] * 4, towards=(0, 999, 110))
        m.quad("ponti", "fumaiolo_ala", [turn((8, 116.6, 96)), turn((8, 116.6, 128)), turn((21, 121, 128)), turn((21, 121, 108))], [m.where["blu"].middle()] * 4, towards=(0, -999, 110))
    for n in range(3):
        tornio(m, "ponti", "scarico", (-5 + 5 * n, 121, 108), (0, 1, 0.12), [(0, 1.5), (5, 1.5)], 8, dark, (None, dark))
    for n in range(5):
        for s in (1, -1):
            z = -103 + 58 * n
            scialuppa(m, "ponti", (s * 41.4, 30, z), 35, 11, 9.6)
            for dz in (-13, 13):
                asta(m, "ponti", "gru", [(s * 35, 39.4, z + dz), (s * 41.4, 40.6, z + dz), (s * 41.4, 38.4, z + dz)], 0.5, steel, 4, False)
    return m


# ---------------------------------------------------------------- the hydrofoil

def ala(m, bone, group, a, b, chord, thick, region):
    """A blade in the water: pointed in front and behind, from a point to another; chord is how long it is at the two ends."""
    rows = []
    for (x, y, z), c in ((a, chord[0]), (b, chord[1])):
        rows.append([(x, y, z - c / 2), (x, y + thick, z - c * 0.12), (x, y, z + c / 2), (x, y - thick, z - c * 0.12), (x, y, z - c / 2)])
    mid = between(a, b, 0.5)
    m.grid(bone, group, rows, lambda p, r, c: region.at(c / 4, r) if region.w > 4 else region.middle(), inside=mid)
    m.quad(bone, group, rows[1][:4], [region.middle()] * 4, inside=mid)


def aliscafo(colour, k):
    """The hydrofoil for the islands, thirty-one metres: a sharp hull with a knee in its side, the long cabin with its band of windows, the wheelhouse with glass all round, the two V of the wings that lift it out of the water."""
    m = Mesh(2663, 1024, 512, 0.012)
    blue, yellow, red = hexc("#1E6AA8"), hexc("#F0B83A"), hexc("#B8342C")
    navi.aliscafo(Senza(m, "fianco_", "carena_", "ginocchio_", "fondo", "prua", "castello", "ponte", "poppa", "bitta_", "cabina_", "timoneria", "albero", "radar", "zattera_", "scarico_", "ala_", "montante_", "asse"))
    A, B, high = -52, 116.0, 16.0
    deck, chine = prua((25.0, -44, -131), 0, 2.1), prua((21.0, -36, -119), 0, 1.7)
    keel = lambda z: -8.0 if z >= -70 else -8 + 8.0 * ((-70 - z) / 49) ** 1.7 if z > -119 else 16 * (-119 - z) / 12  # noqa: E731
    rail = lambda z: high + 1.8 * smooth((-70 - z) / 50)  # noqa: E731
    zs = [-130.4, -127, -122, -115, -106, -95, -82, -66, -48, 0, 58, B]

    def half(z, y):
        """The bottom is a V up to the knee, over it the side is almost upright."""
        k, b, c = keel(z), deck(z), chine(z)
        if k >= 0:
            return b * max(0.0, (y - k) / max(0.01, rail(z) - k)) ** 0.8
        knee = 1.5 + 2.5 * smooth((-50 - z) / 60)
        return c * (y - k) / (knee - k) if y < knee else c + (b - c) * min(1.0, (y - knee) / (rail(z) - knee)) ** 0.7

    def side(hand, z, y):
        if y < 0.4:
            return shade((58, 64, 72), 0.92 if z % 30 < 0.5 else 1.0)
        sweep = 7 + 5.5 * smooth((-40 - z) / 80)
        if y < sweep:
            return shade(blue, 1.0 if z % 30 > 0.5 else 0.92)
        if y < sweep + 1.6:
            return yellow
        return shade(WHITE, 1.0 if z % 30 > 0.5 else 0.94)
    scafo(m, "hull", zs, half, keel, rail, side, (0, 0.2, 0.38, 0.42, 0.6, 0.8, 1), d=2)
    fore = [z for z in zs if z <= -48]
    grey, white = m.region(50, 90, lambda i, j: shade((120, 150, 168), 0.93 if (i + j) % 7 == 0 else 1.0)), m.swatch(shade(WHITE, 0.98))
    ponte(m, "hull", "castello", fore, lambda z: max(0, half(z, high) - 0.3), lambda z: high, grey)
    ponte(m, "hull", "ponte", [-48, 40, B], lambda z: 24.6, lambda z: high, grey)
    back = m.region(100, 48, lambda i, j: side(0, 50, 16 - (j + 0.5) / 2))
    specchio_poppa(m, "hull", "poppa", B, lambda y: half(B, y), -8, high, back)
    steel, dark, black = m.swatch(STEEL), m.swatch((60, 66, 72)), m.swatch((34, 36, 40))
    for turn in (right, left):
        m.grid("hull", "murata", [[turn((max(0, deck(z) - 0.4), rail(z), z)) for z in fore], [turn((max(0, half(z, high) - 0.4), high, z)) for z in fore]], lambda *_: white.middle(), towards=(0, high + 1, -60))
        line = [-122, -110, -96, -80, -64]
        asta(m, "hull", "pulpito", [turn((deck(z) * 0.94, rail(z) + 6.4, z)) for z in line], 0.32, steel, 4, False)
        for z in line:
            asta(m, "hull", "pulpito", [turn((deck(z) * 0.94, rail(z), z)), turn((deck(z) * 0.94, rail(z) + 6.4, z))], 0.24, steel, 4, False)
        for z in (-98, 106):
            tornio(m, "hull", "bitta", turn((min(16, deck(z) * 0.6), high, z)), (0, 1, 0), [(0, 1.0), (2.2, 1.0), (2.4, 1.5), (3.2, 1.5)], 8, dark, (None, dark))
    # -- the cabin: round in front, its glass leaning back, the windows in a dark band
    F, G = -62.0, 96.0
    cabin = Guscio(m, [(0, F), (8, F + 0.6), (15, F + 3), (19.4, F + 7.4), (21, F + 13)], [(21, G - 2), (20, G), (0, G)], lambda z: 21.0, high, 32.0, lambda y: 1.6 * max(0, (y - 20) / 12) ** 1.6, lambda y: 11.5 * (y - 16) / 16, stops=(-20, 30), over=24, bone="hull", d=2)

    def windows(hand, z, y):
        if 20.6 < y < 28.6 and z > F + 15 and z < G - 6:
            pane = z % 11
            return (40, 48, 58) if pane < 0.8 or y < 21.2 or y > 28 else LIT if noise(math.floor(z / 11), 4) < 0.7 else shade(GLASS, 0.8 if (z + y) % 9 > 1.6 else 1.3)
        return blue if 29.6 < y < 31 else shade(WHITE, 1.0)

    def shield(a, y):
        if 20 < y < 30.4 and abs(a) < 26:
            return (40, 48, 58) if abs(a) % 8.6 < 0.8 or y < 20.8 or y > 29.8 else shade(GLASS, 0.85 if (a + y) % 12 > 2 else 1.35)
        return shade(WHITE, 1.0)
    cabin.walls(windows, shield, lambda a, y: (40, 48, 58) if abs(a) < 5.6 and y < 28 else shade(WHITE, 0.96), (0, 0.25, 0.55, 0.85, 1), "cabina")
    cabin.roof(m.region(42, 80, lambda i, j: shade(WHITE, 0.94 if i % 10 == 0 else 1.03)), ((0.95, 0.7, 0.6), (0.7, 1.2, 1.4), (0, 1.5, 2.0)), "cabina_tetto")
    # -- the wheelhouse on it: glass all round
    house = Guscio(m, [(0, -33), (6, -32.6), (10.4, -30.8), (12.6, -27.4)], [(13, -6), (12.4, -4), (0, -4)], lambda z: 13.0, 32.6, 45.4, lambda y: 0.9 * max(0, (y - 36) / 9), lambda y: 4.0 * (y - 33) / 12, over=16, bone="hull", d=2)
    glazed = lambda a, y: shade(WHITE, 1.0) if y < 36.4 or y > 43 else (40, 48, 58) if a % 7 < 0.8 or y < 37 or y > 42.4 else shade(GLASS, 0.72 if (a + y) % 10 > 1.6 else 1.3)  # noqa: E731
    house.walls(lambda hand, z, y: glazed(z, y), lambda a, y: glazed(a + 70, y), lambda a, y: (40, 48, 58) if abs(a) < 4 and y < 42 else shade(WHITE, 0.96), (0, 0.3, 0.6, 0.85, 1), "timoneria")
    house.roof(m.swatch(blue), ((1.04, 0.5, -0.6), (0.8, 1.6, 1.4), (0, 1.9, 2.0)), "timoneria_tetto")
    asta(m, "hull", "albero", [(-2.6, 46.6, -9), (0, 63, -12)], [0.6, 0.4], white, 6)
    asta(m, "hull", "albero", [(2.6, 46.6, -9), (0, 63, -12)], [0.6, 0.4], white, 6)
    asta(m, "hull", "albero", [(-6, 58, -11.4), (6, 58, -11.4)], 0.35, white, 5)
    m.box("hull", "radar", (-5.5, 54.6, -13), (11, 1, 2), plain((60, 66, 72)))
    palla(m, "hull", "cupola", (0, 49.8, -17), 2.4, white, 10)
    m.box("hull", "luce_albero_testa", (-1, 63, -13), (2, 2, 2), lambda *_: LAMP)
    raft = m.region(12, 12, lambda i, j: shade(SNOW, 0.8 if i in (3, 8) else 1.0))
    for n in range(4):  # the rafts in their barrels, the exhausts
        x, z = (-14.4 if n % 2 else 6.0), 16 + 17 * (n // 2)
        tornio(m, "hull", "zattera", (x, 36.4, z), (1, 0, 0), [(0, 2.0), (0.5, 2.7), (7.9, 2.7), (8.4, 2.0)], 10, raft, (white, white))
    for s in (1, -1):
        camino(m, "hull", (s * 14, 33, 67), 10, 6, 12, lambda a, t: (34, 36, 40) if t > 0.84 else blue if 0.55 < t < 0.84 else WHITE, black, 0.16, "scarico")
        salvagente(m, "hull", (s * 21.2 - (0.9 if s < 0 else 0), 24.4, 90), 2.4)
        sbarra(m, "hull", "ringhiera_corrente", (s * 23.6, 24.2, G), (s * 23.6, 24.2, B), 0.5, 0.5, steel)
    # -- the wings: two V, before and behind, with their struts; the screws on their long shafts
    skin = m.region(8, 8, lambda i, j: shade(red, 1.1 if i < 4 else 0.85))
    for z, wide, chord in ((-66, 44, (11, 6)), (78, 40, (12, 7))):
        for s in (1, -1):
            ala(m, "ali", "ala", (0, -30.4, z), (s * wide, -30.4 + wide * 0.44, z + 5), chord, 0.8, skin)
            rows = [[(s * 14 + q, y, z - 3.4 + (0 if y > -10 else 1.0)), (s * 14 + q, y, z + 3.4)] for y, q in ((-4, 0.7), (-24.4, 0.5))]
            m.grid("ali", "montante", rows, lambda *_: skin.middle(), towards=(99 * 1, -14, z))
            m.grid("ali", "montante", [[(p[0] - 1.2, p[1], p[2]) for p in row] for row in rows], lambda *_: skin.middle(), towards=(-99, -14, z))
            m.quad("ali", "montante", [(s * 14 + 0.7, -4, z - 3.4), (s * 14 - 0.5, -4, z - 3.4), (s * 14 - 0.7, -24.4, z - 2.4), (s * 14 + 0.5, -24.4, z - 2.4)], [skin.middle()] * 4, towards=(s * 14, -14, z - 99))
        asta(m, "ali", "asse", [(0, -6, z - 4), (0, -30, z)], [1.2, 0.8], dark, 6)
    for s in (1, -1):
        asta(m, "ali", "albero_elica", [(s * 9, -5, 44), (s * 9, -23, 92)], 0.7, dark, 6)
        for q in range(3):
            t = q * 2 * math.pi / 3
            m.quad("ali", "elica", [(s * 9, -23, 92.6), (s * 9 + 4 * math.cos(t) - math.sin(t), -23 + 4 * math.sin(t) + math.cos(t), 92.2), (s * 9 + 4.4 * math.cos(t), -23 + 4.4 * math.sin(t), 92.8), (s * 9 + 4 * math.cos(t) + math.sin(t), -23 + 4 * math.sin(t) - math.cos(t), 93.2)],
                   [m.where.setdefault("ottone", m.swatch((190, 156, 70))).middle()] * 4, towards=(0, -20, 999))
    return m


# ---------------------------------------------------------------- the trawler

NOMI = ("NINETTA", "LA SPERANZA", "LEVANTE", "STELLA")  # the names on the bows, invented


def mucchio(m, bone, group, at, rx, rz, high, region, seed, rings=3, sides=10):
    """A heap of something soft: a net, ropes; uneven all round."""
    x, y, z = at
    rows = []
    for q in range(rings + 1):
        t = q / rings
        f = math.cos(t * math.pi / 2) ** 0.7
        rows.append([(x + rx * f * (0.82 + 0.36 * noise(c % sides, q, seed)) * math.cos(c * 2 * math.pi / sides), y + high * math.sin(t * math.pi / 2) * (0.86 + 0.28 * noise(c % sides, q, seed + 1) if 0 < q < rings else 1), z + rz * f * (0.82 + 0.36 * noise(c % sides, q, seed)) * math.sin(c * 2 * math.pi / sides)) for c in range(sides + 1)])
    m.grid(bone, group, rows, lambda p, r, c: region.at(c / sides, 1 - r / rings), inside=(x, y, z))


def peschereccio(colour, k):
    """A trawler for the high sea, twenty-four metres: the bow that goes up, the wheelhouse on it, the long deck with the winch and its wires, the gallows with the net on its drum and the doors, the tyres along the sides."""
    m = Mesh(2664, 1024, 512, 0.03)
    side_, band, bottom = (hexc(c) for c in navi.LIVREE[k])
    navi.peschereccio(k, Senza(m, "fianco_", "carena_", "ginocchio_", "fondo", "prua", "castello_0", "castello_1", "castello_2", "castello_3", "castello_4", "castello_5", "castello_6", "castello_7", "castello_8", "castello_9", "castello_dietro", "ponte_",
                               "poppa", "salpancora", "pulpito", "fumaiolo", "albero", "crocetta", "radar", "faro_", "antenna_", "zattera", "salvagente", "tamburo_", "rete_mucchio", "sughero_", "arco_", "bozzello_", "cavo_",
                               "rullo_rete", "asta", "bandiera", "parabordo_"))
    B, yellow = 92.0, hexc("#E8C24A")
    deck, water = prua((25.0, -28, -101), 0, 2.2), prua((23.0, -24, -91), 0, 1.8)
    keel = lambda z: -10.0 if z >= -56 else -10 + 10 * ((-56 - z) / 35) ** 1.7 if z > -91 else 28 * (-91 - z) / 10  # noqa: E731
    rail = lambda z: 17 + 12 * smooth((-10 - z) / 74)  # noqa: E731
    half = carena_nave(deck, water, keel, rail, -10, 1.4, 3.0)
    zs = [-100.6, -98, -94, -88, -80, -70, -58, -44, -30, -12, 20, 56, B]
    name = NOMI[k]

    def hull(hand, z, y):
        top = rail(z)
        if y < -1:
            return shade(bottom, 0.94 if int(y) % 4 == 0 else 1.0)
        if y < 1:
            return (38, 42, 46)
        if y > top - 2:
            return shade(band, 0.96)
        if hand and lettera(name, z, y, -80, top - 4.4, hand):
            return shade(band, 1.0)
        n = noise(math.floor(z / 2), math.floor(y / 3), k)
        if n > 0.95 and noise(math.floor(z / 2), 99, k) > 0.4:
            return mix(side_, (140, 84, 52), 0.55)
        return shade(side_, (0.92 if z % 21 < 0.5 else 1.0) * (1.04 if y > top - 5 else 1.0))
    scafo(m, "hull", zs, half, keel, rail, hull, (0, 0.14, 0.34, 0.42, 0.58, 0.78, 1), d=2)
    dark, steel, white, gold, trim = m.swatch((58, 62, 68)), m.swatch(STEEL), m.swatch(WHITE), m.swatch(yellow), m.swatch(shade(band, 0.92))
    inside = m.region(60, 8, lambda i, j: shade(mix(side_, WHITE, 0.55), 0.84 if i % 6 == 0 else 1.0))
    aft, fore = [z for z in zs if z >= -44], [z for z in zs if -98.5 < z <= -30]  # before that the stem is higher than the deck
    for turn in (right, left):
        m.grid("hull", "murata", [[turn((half(z, rail(z)) - 1, rail(z), z)) for z in aft], [turn((half(z, 8.6) - 0.8, 8.6, z)) for z in aft]], lambda p, r, c: inside.at((p[2] + 44) / 136, r), towards=(0, 12, 20))
        m.grid("hull", "murata", [[turn((max(0, half(z, rail(z)) - 0.8), rail(z), z)) for z in fore], [turn((max(0, half(z, 21) - 0.6), 21, z)) for z in fore]], lambda *_: white.middle(), towards=(0, 26, -50))
        for z in (-20, 10, 42, 70):
            gomma(m, "hull", turn((half(z, 8) + 0.6, 7.6, z)), 4.6, turn((1, 0, 0)))
            asta(m, "hull", "cima", [turn((half(z, 8) + 1.6, 11.6, z)), turn((half(z, 17) + 0.6, rail(z) + 0.4, z))], 0.22, m.where.setdefault("corda", m.swatch((186, 160, 110))), 4, False)
        line = [-97, -90, -80, -68, -56, -44]
        asta(m, "hull", "pulpito", [turn((deck(z) * 0.93, rail(z) + 6.4, z)) for z in line], 0.42, steel, 4, False)
        for z in line:
            asta(m, "hull", "pulpito", [turn((deck(z) * 0.95, rail(z), z)), turn((deck(z) * 0.93, rail(z) + 6.4, z))], 0.3, steel, 4, False)
    falchetta(m, "hull", "capodibanda", zs, lambda z: half(z, rail(z)), rail, 1.7, 0.7, trim)
    planks = m.region(50, 60, lambda i, j: shade((158, 138, 108), 0.86 if i % 4 == 0 else 1.0))
    ponte(m, "hull", "castello", fore, lambda z: max(0, half(z, 21) - 0.4), lambda z: 21.0, planks)
    # the deck: planks of pine gone grey, wet where the net comes aboard
    worn = m.region(100, 136, lambda i, j: shade((152, 136, 110), (0.84 if i % 6 == 0 else 1.0) * (0.92 + 0.12 * noise(i // 6, j // 11, 3)) * (0.84 if j > 96 and 24 < i < 76 else 1)))
    ponte(m, "hull", "ponte", aft, lambda z: half(z, 8.9) - 0.6, lambda z: 9.0, worn)
    stern = m.region(96, 54, lambda i, j: (30, 34, 38) if 28 < i < 68 and j < 18 else hull(0, 50, 17 - (j + 0.5) / 2))
    specchio_poppa(m, "hull", "poppa", B, lambda y: half(B, y), -10, 17, stern)
    m.quad("hull", "murata", [(-23.4, 17, B - 1), (23.4, 17, B - 1), (23.4, 8.6, B - 1), (-23.4, 8.6, B - 1)], [inside.middle()] * 4, towards=(0, 12, 0))
    face = m.region(94, 24, lambda i, j: (64, 52, 42) if 60 < i < 76 and j > 3 else shade(WHITE, 0.92 if i % 24 == 0 else 1.0))
    specchio_poppa(m, "hull", "castello_dietro", -30.0, lambda y: half(-30, y) - 0.7, 9, 21, face, 4)
    # -- on the bow: the windlass, the chain, the roller at the stem
    tornio(m, "hull", "salpancora", (-7, 24.4, -68), (1, 0, 0), [(0, 2.6), (1.6, 2.6), (1.8, 1.8), (6, 1.8), (6.2, 3.0), (7.8, 3.0), (8, 1.8), (12.2, 1.8), (12.4, 2.6), (14, 2.6)], 10, m.region(12, 14, lambda i, j: (104, 88, 66) if j % 3 else (72, 76, 82)), (dark, dark))
    asta(m, "hull", "catena", [(0, 27.2, -69), (0, 23.4, -84), (0, 30.4, -100)], 0.4, dark, 4)
    # -- over the wheelhouse: the mast with its stays, the lamps, the radar, the raft, the funnel
    asta(m, "hull", "albero", [(0, 49, -22.6), (0, 84, -24)], [1.5, 0.9], gold, 8)
    asta(m, "hull", "crocetta", [(-14, 71, -23.4), (14, 71, -23.4)], 0.8, gold, 6)
    for s in (1, -1):
        asta(m, "hull", "strallo", [(s * 14, 71, -23.4), (s * 16, 49, -20)], 0.18, dark, 4, False)
        salvagente(m, "hull", (s * 17.2 - (0.9 if s < 0 else 0), 27.6, -8.6), 3.4)
    for end in ((0, rail(-100) + 0.6, -100), (0, 48.6, 78)):
        asta(m, "hull", "strallo", [(0, 83, -24), end], 0.2, dark, 4, False)
    lamp = m.region(8, 8, lambda i, j: LAMP if math.hypot(i - 3.5, j - 3.5) < 3.2 else (70, 76, 82), 0)
    for x in (-12, -5, 5, 12):
        tornio(m, "hull", "faro", (x, 69.8, -23), (0, -0.75, 0.66), [(0, 0.8), (1.0, 1.7), (2.4, 2.0)], 8, dark, (None, lamp))
    for x in (-14, 12):
        asta(m, "hull", "antenna", [(x, 49, -14), (x + (1.4 if x > 0 else -1.4), 80, -10)], [0.4, 0.15], white, 4)
    tornio(m, "hull", "radar", (0, 60, -26.4), (0, 1, 0), [(0, 1.8), (1.6, 1.8)], 8, white, (white, white))
    m.box("hull", "radar", (-8, 61.6, -27.4), (16, 2, 2), lambda side, i, j, w, h: SNOW if j == 0 else (60, 66, 72))
    asta(m, "hull", "radar", [(0, 60.4, -24), (0, 60.4, -26.4)], 0.8, gold, 5)
    m.box("hull", "luce_albero_testa", (-1, 84, -25), (2, 2, 2), lambda *_: LAMP)
    tornio(m, "hull", "zattera", (-13, 51.8, -12.6), (1, 0, 0), [(0, 2.0), (0.6, 2.8), (9.4, 2.8), (10, 2.0)], 10, m.region(12, 12, lambda i, j: shade(SNOW, 0.8 if i in (3, 8) else 1.0)), (white, white))
    camino(m, "hull", (8.4, 35, -6), 10, 9, 21, lambda a, t: (30, 32, 34) if t > 0.86 else band if 0.5 < t < 0.74 else shade(side_, 0.95), m.where.setdefault("nero", m.swatch((26, 28, 30))), 0.08)
    # -- on the deck: the winch with its drums of wire, a net in a heap with its floats
    wire = m.region(24, 10, lambda i, j: (122, 112, 98) if j % 2 else (98, 90, 78))
    for x in (-15.4, 4.6):
        tornio(m, "hull", "tamburo", (x, 16.6, 12), (1, 0, 0), [(0, 5.4), (0.8, 5.4), (0.8, 3.8), (10, 3.8), (10, 5.4), (10.8, 5.4)], 12, wire, (dark, dark))
    for s in (1, -1):  # the wires that go from the drums to the blocks on the gallows
        asta(m, "hull", "cavo", [(s * 10, 20.4, 12), (s * 11, 43.6, 78)], 0.22, dark, 4, False)
        asta(m, "hull", "cavo", [(s * 11, 43.6, 79), (s * 24.4, 24, 82)], 0.22, dark, 4, False)
    green, orange = hexc("#3E7A5A"), hexc("#D9762E")
    weave = lambda c: m.region(40, 16, lambda i, j: shade(c, 0.62 if (i + j) % 3 == 0 else 0.95 if (i - j) % 4 else 1.16))  # noqa: E731
    nets = weave(green), weave(orange)
    mucchio(m, "hull", "rete", (1, 8.8, 55), 10.4, 8.6, 6.6, nets[0], 3)
    mucchio(m, "hull", "rete", (4, 13.4, 55), 6.4, 5.4, 4.4, nets[1], 5)
    for x, y, z in ((-6.4, 13.2, 49), (9.4, 13.6, 50.4), (7, 13.4, 62), (-2, 15.6, 54), (2.4, 18.0, 57), (-8.8, 10.6, 58)):
        palla(m, "hull", "galleggiante", (x, y, z), 1.6, m.where.setdefault("sughero", m.swatch(hexc("#E3B04B"))), 6)
    # -- the gallows, the net on its drum, the lamp over the stern, the flag
    for s in (1, -1):
        asta(m, "hull", "arco_gamba", [(s * 20.8, 9, 77), (s * 19.4, 40, 78), (s * 16.4, 46.6, 78), (0, 47.4, 78)], [1.9, 1.7, 1.6, 1.6], gold, 8)
        asta(m, "hull", "arco_gamba", [(s * 20, 28, 77.6), (s * 20, 9, 66)], 1.1, gold, 6)
        tornio(m, "hull", "bozzello", (s * 11 - 0.7, 43.4, 78), (1, 0, 0), [(0, 1.9), (0.4, 1.5), (1.0, 1.5), (1.4, 1.9)], 8, dark, (dark, dark))
    rolled = m.region(40, 24, lambda i, j: shade(green if (j // 6) % 3 else orange, 0.64 if (i + j) % 3 == 0 else 1.0))
    tornio(m, "hull", "rullo_rete", (-16.6, 21.4, 77), (1, 0, 0), [(0, 6.8), (0.9, 6.8), (0.9, 5.0), (17, 5.8), (32.3, 5.0), (32.3, 6.8), (33.2, 6.8)], 12, rolled, (dark, dark))
    tornio(m, "hull", "faro_poppa", (0, 46.2, 79), (0, -0.8, 0.6), [(0, 0.8), (1, 1.6), (2.2, 1.9)], 8, dark, (None, lamp))
    asta(m, "hull", "asta_bandiera", [(-22, 16.6, 90), (-22, 36, 94)], 0.4, m.where["corda"], 5)
    flag = m.region(15, 9, lambda i, j: (hexc("#2E8B57"), SNOW, hexc("#C8302C"))[i // 5])
    cols = [(q / 4, 0.8 * math.sin(q * 1.6)) for q in range(5)]
    for way in (1, -1):
        m.grid("hull", "bandiera", [[(-22 + w + 0.04 * way, y + 0.3 * t, 94 + (y - 36) * 0.2 + 11 * t) for t, w in cols] for y in (35.6, 28.6)], lambda p, r, c: flag.at(c / 4, r), towards=(way * 999, 32, 99))
    return m


# ---------------------------------------------------------------- the rowing boats

def gozzo_(m, bone, y0, long_, wide, high, bow, stern, tones, planks=True):
    """The hull of a gozzo, pointed at both ends: its planks follow the sheer; inside its ribs and the boards of the bottom; the gunwale, the two stems. tones: the colour of the sides, of the stripe, of the bottom, of the inside."""
    hull, stripe, bottom, inner = tones
    e = lambda z: min(1.0, abs(z) / long_)  # noqa: E731
    breadth = lambda z: wide * (1 - e(z) ** 3.4)  # noqa: E731
    keel = lambda z: y0 + high * 0.24 * e(z) ** 5  # noqa: E731
    rail = lambda z: y0 + high + ((bow if z < 0 else stern) - high) * 0.72 * e(z) ** 3  # noqa: E731
    half = lambda z, y: breadth(z) * max(0.0, (y - keel(z)) / (rail(z) - keel(z))) ** 0.42  # noqa: E731
    zs = [t * long_ for t in (-1, -0.95, -0.87, -0.76, -0.62, -0.44, -0.2, 0.2, 0.44, 0.62, 0.76, 0.87, 0.95, 1)]

    def outside(hand, z, t):
        if t > 0.94:
            return stripe
        if t < 0.34:
            return shade(bottom, 0.94 if int(t * 40) % 5 == 0 else 1.0)
        if t < 0.4:
            return stripe
        row = (t - 0.4) / 0.135
        return shade(hull, (0.8 if row % 1 < 0.12 else 1.0) * (0.9 if (z + 13 * int(row)) % 31 < 0.5 else 1.0))
    scafo(m, bone, zs, half, keel, rail, outside, (0, 0.1, 0.28, 0.5, 0.75, 1), d=2, strakes=True)
    wood = lambda hand, z, t: shade(inner, 0.72 if z % 9 < 1.4 else 0.86 if int(t * 7) != int(t * 7 + 0.12) else 1.0)  # noqa: E731
    within = [z for z in zs if abs(z) < long_ * 0.96]
    scafo(m, bone, within, lambda z, y: max(0.0, half(z, y) - 0.9), lambda z: keel(z) + 1.4, rail, wood, (0, 0.2, 0.5, 1), "interno", d=1, strakes=True, inside=True)
    boards = m.region(24, 72, lambda i, j: shade(inner, 0.74 if i % 4 == 0 else 0.92 if (j + 7 * (i // 4)) % 24 == 0 else 1.05))
    floor = y0 + high * 0.2
    ponte(m, bone, "pagliolo", [z for z in zs if abs(z) < long_ * 0.8], lambda z: max(0.2, half(z, floor) - 1.0), lambda z: floor, boards)
    varnish = m.swatch(hexc("#7E5432"))
    falchetta(m, bone, "falchetta", zs, lambda z: half(z, rail(z)), rail, 1.5, 0.7, varnish)
    post = m.region(4, 20, lambda i, j: shade(hexc("#8A6238"), 0.86 if i in (0, 3) else 1.0))
    for z, top in ((-long_, bow), (long_, stern)):
        s = 1 if z > 0 else -1
        sbarra(m, bone, "ruota", (0, keel(z) - 0.6, z - s * 1.6), (0, y0 + top, z + s * 1.2), 1.8, 2.6, post, up=(0, 0, 1))
    for a, b in zip(zs, zs[1:]):  # the keel, along the bottom from a stem to the other
        sbarra(m, bone, "chiglia", (0, keel(a) - 0.2, a), (0, keel(b) - 0.2, b), 1.6, 1.2, post, False)
    # the two ends have a little deck
    for lo, hi in ((-1, -0.76), (0.76, 1)):
        cut = [z for z in zs if lo * long_ - 0.1 <= z <= hi * long_ + 0.1]
        ponte(m, bone, "coperta", cut, lambda z: max(0.0, half(z, rail(z)) - 0.8), lambda z: rail(z) - 0.6, varnish)
    return half, rail


def remo(m, bone, a, b, blade, trim, colour=hexc("#C9A46C")):
    """An oar from the hand to the end of its blade: round, thicker inboard."""
    loom = m.where.setdefault("remo", m.region(4, 24, lambda i, j: shade(colour, 0.9 if (i + j) % 5 == 0 else 1.0)))
    along = between(a, b, 1 - blade / math.dist(a, b))
    asta(m, bone, "girone", [a, between(a, b, 0.12), between(a, b, 0.2), along], [0.42, 0.42, 0.72, 0.5], loom, 6)
    paint = m.where.setdefault("pala", m.region(16, 6, lambda i, j: trim if i > 9 else shade(colour, 1.05)))
    n = unit(cross(sub(b, a), (0, 1, 0)))
    for way in (1, -1):
        root, tip = away(along, n, 0.2 * way), away(b, n, 0.1 * way)
        m.flat(bone, "pala", [(root[0], root[1] + 0.7, root[2]), (tip[0], tip[1] + 1.7, tip[2]), (tip[0], tip[1] - 1.7, tip[2]), (root[0], root[1] - 0.7, root[2])], paint, towards=away(root, n, 99 * way))


def gozzo_regata(colour, k):
    """The gozzo of the regatta with its crew of four and the helmsman: a hull with its planks and its ribs, the oars that bend the water; the people, and how they move, are those of gen_regata."""
    crew = list(regata.CREWS)[k]
    m = Mesh(2665, 512, 512, 0.02)
    paint, trim, _ = (hexc(c) for c in regata.CREWS[crew])
    regata.boat("gozzo_regata", crew, Senza(m, "fianco_", "prua_", "poppa_", "chiglia_", "ruota_", "fondo_", "pagliolo_", "coperta_", "banco_", "girone_", "pala_", "impugnatura_", "barra"))
    half, rail = gozzo_(m, "scafo", 0, 50, 14, 13, 19, 17, (paint, trim, hexc(regata.ANTIFOULING), hexc(regata.WOOD)))
    plank = m.region(26, 4, lambda i, j: shade(hexc("#B98A55"), 0.84 if j == 3 else 1.0))
    for z in [*regata.ROWERS, regata.COX]:
        w = half(z, 8.6) - 0.9
        for y, way in ((9.0, 99), (8.0, -99)):
            m.flat("scafo", "banco", [(w, y, z - 2), (-w, y, z - 2), (-w, y, z + 2), (w, y, z + 2)], plank, towards=(0, y + way, z))
        m.quad("scafo", "banco", [(w, 9, z + 2), (-w, 9, z + 2), (-w, 8, z + 2), (w, 8, z + 2)], [plank.middle()] * 4, towards=(0, 8, z + 99))
        m.quad("scafo", "banco", [(w, 9, z - 2), (-w, 9, z - 2), (-w, 8, z - 2), (w, 8, z - 2)], [plank.middle()] * 4, towards=(0, 8, z - 99))
    iron = m.swatch((70, 74, 80))
    for n, z in enumerate(regata.ROWERS):
        s = regata.SIDE[n]
        remo(m, "remo_%d" % n, (-7.5 * s, 13.5, z + 6), (43.5 * s, 13.5, z + 6), 12, trim)
        for dz in (-1.1, 1.1):
            asta(m, "scafo", "scalmo", [(13.2 * s, 12.6, z + 6 + dz), (13.2 * s, 15.2, z + 6 + dz)], 0.35, iron, 4)
    asta(m, "timone", "barra", [(0, 14.6, 49.4), (0, 14.2, 39.4)], [0.5, 0.65], m.where["remo"], 6)
    return m


def segno_occhio(i, j):
    """The eye the boats of these seas have on the bow, looking ahead."""
    x, y = (i - 9.5) / 9.0, (j - 7.5) / 4.6
    if j in (1, 2) and abs(x) < 0.95 and abs((j - 1.2) - 1.6 * x * x) < 1.0:
        return DARK  # the brow
    lid = 1 - x * x
    if lid <= 0 or abs(y) > lid:
        return None
    r = math.hypot(i - 9.5, j - 7.5)
    return DARK if r < 1.6 else hexc("#2F77B5") if r < 3.4 else DARK if abs(y) > lid - 0.26 else SNOW


def segno_stella(i, j):
    """A star with eight points, like the ones of the majolica."""
    x, y = i - 9.5, j - 6.5
    a, r = math.atan2(y, x), math.hypot(x, y)
    edge = 3.2 + 3.4 * abs(((a / (math.pi / 4)) % 1) - 0.5) * 2
    return None if r > edge else hexc("#1D4E80") if r > edge - 1.1 else hexc("#F4D35E") if r > 1.6 else hexc("#B3402A")


def segno_pesce(i, j):
    """A fish, going where the boat goes."""
    x, y = i - 8.0, j - 6.5
    if i >= 15:
        return hexc("#2F77B5") if abs(y) <= (i - 13.6) * 0.9 and i < 19 else None
    body = 1 - (x / 7.6) ** 2
    if body <= 0 or abs(y) > 4.4 * body ** 0.8:
        return None
    if math.hypot(i - 3.6, j - 5.6) < 1.0:
        return DARK
    return hexc("#1D4E80") if abs(y) > 4.4 * body ** 0.8 - 1 else hexc("#7FB4D8") if (i + j) % 4 == 0 else hexc("#4C93C4")


def gozzo(colour, k):
    """The gozzo one rows (arredi): five metres of painted planks with three thwarts. It lies in the bones the game gives to its own boats: the bow towards -x, the two oars that it moves by itself."""
    from gen_arredi_textures import GOZZI
    m = Mesh(2666, 512, 256, 0.03)
    tones = [hexc(t) for t in list(GOZZI.values())[k]]
    m.bone("scafo", (0, 19, 0), None, (0, 90, 0))
    half, rail = gozzo_(m, "scafo", 20, 41, 14, 14.4, 19.4, 16.6, tones)
    plank = m.region(26, 6, lambda i, j: shade(hexc("#A9855A"), 0.8 if j == 5 else 1.0 if (i + j) % 7 else 0.9))
    for z, w0 in ((-18.5, 3.5), (2, 3), (15.5, 3)):  # where the seats of the boat are
        w = half(z, 30) - 0.8
        for y, way in ((31.0, 99), (29.4, -99)):
            m.flat("scafo", "banco", [(w, y, z - w0), (-w, y, z - w0), (-w, y, z + w0), (w, y, z + w0)], plank, towards=(0, y + way, z))
        for q in (-w0, w0):
            m.quad("scafo", "banco", [(w, 31, z + q), (-w, 31, z + q), (-w, 29.4, z + q), (w, 29.4, z + q)], [plank.middle()] * 4, towards=(0, 30, z + q * 99))
    rope = m.region(16, 6, lambda i, j: shade((198, 168, 112), 0.74 if (i + j) % 3 == 0 else 1.0))
    for n in range(2):  # a coil of rope in the bottom, forward
        tornio(m, "scafo", "cima", (2.4, 23.0 + 0.9 * n, -26), (0, 1, 0), [(0.5, 1.5), (0, 2.3), (0.5, 3.1), (1.0, 2.3), (0.5, 1.5)], 10, rope)
    for n, sign in enumerate((segno_occhio, segno_stella, segno_pesce)):  # what the one made to measure has on its bow; the game shows one of them, or none (GozzoRenderer)
        name = "segno_%d" % (n + 1)
        m.bone(name, (0, 19, 0), "scafo")
        picture = m.region(20, 14, sign)  # drawn from the bow to the stern, on either side
        for hand in (1, -1):
            keel = lambda z: 20 + 14.4 * 0.24 * (abs(z) / 41) ** 5  # noqa: E731
            turn = right if hand > 0 else left
            for a in range(4):
                for b in range(3):
                    where, uv = [], []
                    for u, v in ((a / 4, b / 3), ((a + 1) / 4, b / 3), ((a + 1) / 4, (b + 1) / 3), (a / 4, (b + 1) / 3)):
                        z = -35.4 + 9.0 * u
                        y = keel(z) + (rail(z) - keel(z)) * (0.9 - 0.42 * v)
                        where.append(turn((half(z, y) + 0.22, y, z)))
                        uv.append(picture.at(u, v))
                    m.quad(name, "segno", where, uv, inside=(0, where[0][1], where[0][2] + 4))
    iron = m.swatch((70, 74, 80))
    for s in (1, -1):
        for dz in (0.7, 3.3):
            asta(m, "scafo", "scalmo", [(s * (half(2, rail(2)) - 0.6), rail(2), dz), (s * (half(2, rail(2)) - 0.6), rail(2) + 2.4, dz)], 0.35, iron, 4)
        # the oars, as AbstractBoatModel turns them: along z of a bone at the thole
        name = "left_paddle" if s > 0 else "right_paddle"
        m.bone(name, (2, 35, 13 * s), None, (0, 0 if s > 0 else 180, 11.25))
        remo(m, name, (2, 34.3, 13 * s - 9), (2, 34.3, 13 * s + 34), 11, tones[1])
    return m
