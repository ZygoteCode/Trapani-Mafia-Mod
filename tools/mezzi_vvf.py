"""
The lorries of the fire brigade (phase 26 [VF-5], [NC3-229, NC3-230]): one red cab with its white band for all of them, and behind it what each is for: the pump, the ladder, the tank, the crane, the tools of the rescues; the big one
of the airport, the van, the pick-up of the woods, the rubber boat. The institution has its name, the makers have none; the coat of arms of the Corps is not drawn. See gen_mezzi.

What works on them has bones of its own, moved by the class Attrezzi of the game: torretta (turns), braccio_1 (goes up), braccio_2 and braccio_3 (slide out), cesta or cima (stays level), appoggio_* and piede_* (the legs), serrande (roll up),
torre_faro (goes up), cannone.
"""
import math

import caratteri
from entita_bb import hexc, plain, shade
from mesh_bb import Mesh
from mezzi_comuni import (AMBER, BLACK, BLUE, BLUE_SPARK, LAMP, PLASTIC, RED, SPARK, WHITE, asta, casco, cuscino, lettera, persona, sbarra, tornio, written)
from mezzi_acqua import scafo, specchio_poppa
from mezzi_furgoni import Furgone
from mezzi_pesanti import Lorry, botte, sagoma
from mezzi_piccoli import fuoristrada

SNOW, STRIP, STEEL_ = (238, 238, 234), (206, 226, 60), (112, 116, 120)
NAME, NUMBER = "VIGILI DEL FUOCO", "115"
DARK_LAMP = (36, 58, 120)
UNIFORM = "#24303E"
SLATS = ((214, 217, 220), (196, 200, 204), (178, 182, 187), (142, 147, 153))
LADDER, LADDER_DARK = (206, 210, 214), (170, 174, 180)


class Rossa(Lorry):
    """A lorry of the brigade: red, grey below, a white band with a strip that shines, the name over the grille, the number on the last door. doors: the z from and to of each window with its door."""

    def __init__(self, m, colour, front, back, wall, axles, doors, half=20, floor=8, eaves=45, radius=7.8, sill=24, rake=5.2):
        super().__init__(m, hexc(colour), front, back, wall, half=half, floor=floor, eaves=eaves, axles=axles, radius=radius, sill=sill, rake=rake)
        self.red, self.seam, self.doors = hexc(colour), shade(hexc(colour), 0.6), doors
        self.b0, self.b1, self.b2 = sill - 3.8, sill - 2.6, sill + 2.2  # the strip, the white band over it, its upper edge
        m.porte = doors[0], (floor + 1, eaves - 1), half  # what tools/sportelli.py cuts out

    def base(self, z, y):
        """The colours the whole truck has."""
        if y < self.floor + 2.4:
            return shade(PLASTIC, 1.0 if y > self.floor + 1 else 0.8)
        if self.b0 < y < self.b1:
            return STRIP if int(z * 1.4) % 7 else shade(STRIP, 0.86)
        if self.b1 <= y < self.b2:
            return SNOW
        return shade(self.red, 1.05 - 0.004 * (45 - y))

    def cabside(self, hand, z, y):
        s, e, f = self.sill, self.eaves, self.floor
        for a, b in self.doors:
            if a + 1.6 < z < b - 1.4 and s + 3.4 < y < e - 3:
                return None
            if a + 0.8 < z < b - 0.6 and s + 2.6 < y < e - 2.2:
                return BLACK
            if (abs(z - a) < 0.3 or abs(z - b) < 0.3) and f + 1 < y < e - 1:
                return self.seam
            if a < z < b and abs(y - e + 1) < 0.3:
                return self.seam
        if self.b1 <= y < self.b2:
            i, j = (z - (self.doors[-1][0] + 2)) * 2, (self.b2 - 0.5 - y) * 2
            if written(NUMBER, int(i), int(j), hand > 0, caratteri.larga(NUMBER)):
                return self.red
        return self.base(z, y)

    def nose(self, x, y):
        ax, s, e = abs(x), self.sill, self.eaves
        if y > s - 0.6:  # the windscreen in its rubber, the band over it
            if y < e - 1.2 and ax < self.half - 2.6 - 0.05 * max(0, y - s - 6):
                return None
            return BLACK if y < e - 0.4 and ax < self.half - 1.6 else shade(self.red, 1.03)
        if s - 8.8 < y < s - 4.4 and ax < 14:
            return shade(PLASTIC, 0.62) if int(y * 2) % 2 else shade(PLASTIC, 1.3)
        if self.b0 < y <= s - 0.6:
            return SNOW if y > self.b0 + 0.7 else STRIP
        return self.base(x, y)

    def whole(self):
        """The cab with its glass."""
        self.cab(self.cabside, self.nose)
        self.glass([(a + 1, b - 1, self.sill + 3, self.eaves - 2.6) for a, b in self.doors])

    def serranda(self, z, y, lockers, low, high):
        """The shutter of a locker at a point, or None where there is none."""
        for a, b in lockers:
            if a < z < b and low < y < high:
                if z < a + 0.8 or z > b - 0.8 or y > high - 0.8 or y < low + 0.6:
                    return STEEL_
                if low + 0.6 <= y < low + 1.8:
                    return (92, 96, 100) if abs(z - (a + b) / 2) < 2 else (188, 192, 196)
                return SLATS[int((y * 2) % 4)]
        return None

    def luci_coda(self, x, y, low=12, high=26):
        """The lamps behind, on the edges of the back, or None."""
        ax, h = abs(x), self.half
        if h - 3.4 < ax <= h - 2.6 and low < y < high or ax > h - 2.6 and (low - 0.6 < y <= low or high <= y < high + 0.6):
            return BLACK
        if ax > h - 2.6 and low < y < high:
            return AMBER if y > high - 4.5 else (240, 238, 230) if y < low + 3 else RED
        return None

    def strisce(self, x, y):
        return (200, 40, 34) if int((x - y) / 3) % 2 else SNOW

    def scritte(self, high=45.2):
        """The name over the grille and behind, the two plates."""
        m, s, f = self.m, self.sill, self.floor
        tag = m.region(caratteri.larga(NAME) + 6, 11, lambda i, j: SNOW if caratteri.punto(NAME, i - 3, j - 2) else shade(self.red, 0.9))
        wide = (caratteri.larga(NAME) + 6) / 5.2
        round_ = lambda x: 0.15 * min(1, abs(x) / (self.half / 2)) + 0.55 * max(0, (abs(x) - self.half / 2) / (self.half / 2 - 4.2))  # noqa: E731
        xs = [wide * f for f in (1, 0.8, 0.5, -0.5, -0.8, -1)]
        m.grid("body", "scritta_fronte", [[(x, y, self.front - 0.35 + round_(x)) for x in xs] for y in (s - 1.1, s - 5.2)], lambda p, r, c: tag.at(0.5 - p[0] / (2 * wide), r), towards=(0, s, -400))
        if high:
            z = self.back + 0.1
            m.flat("body", "scritta_dietro", [(-wide, high, z), (wide, high, z), (wide, high - 4.2, z), (-wide, high - 4.2, z)], tag, towards=(0, high, 400))
        plate = m.region(22, 6, lambda i, j: (40, 40, 44) if 1 < j < 5 and i % 3 != 0 and 7 < i < 20 and i not in (12, 13) else (190, 30, 30) if i < 5 and 0 < j < 5 else WHITE, 0)
        self.plate = plate
        for x, z, way, top in ((4.5, self.front - 1.65, -1, f + 4.4), (-4.5, self.back + 0.1, 1, f + 3.4)):
            m.flat("body", "targa", [(x, top, z), (-x, top, z), (-x, top - 2.4, z), (x, top - 2.4, z)], plate, towards=(0, top - 1, 400 * way))

    def lampi(self, xs=(5, -16), y=None, middle=(-5, 10), tails=None):
        """The blue lamps on the roof, by the x of the two of them, that go on and off in turn (lampo_destro, lampo_sinistro), and the same when dark; two more behind at a height."""
        m, z = self.m, self.front + 12
        y = self.eaves + 2.4 if y is None else y
        for name, x in (("lampo_destro", xs[0]), ("lampo_sinistro", xs[1])):
            m.bone(name, (0, y + 0.6, z + 2), "body")
            m.box(name, name + "_acceso", (x, y, z), (11, 3, 4), acceso)
        for name, x in (("lampo_destro", xs[0]), ("lampo_sinistro", xs[1])):
            m.box("body", name + "_spento", (x, y, z), (11, 3, 4), lambda *_: DARK_LAMP, -0.15)
        if middle:
            m.box("body", "barra", (middle[0], y, z), (middle[1], 3, 4), lambda *_: (226, 228, 230))
        for n, (x, high, at) in enumerate(tails or ()):
            m.box("lampo_destro" if n else "lampo_sinistro", "coda_%d_accesa" % n, (x, high, at), (3, 3, 3), acceso)
            m.box("body", "coda_%d_spenta" % n, (x, high, at), (3, 3, 3), lambda *_: DARK_LAMP, -0.15)

    def ruote(self, inner=None):
        """All the wheels, by the axles: wheel_fl, wheel_fr before, then wheel_rl, wheel_rr, and wheel_r2l, wheel_r2r."""
        names = ["f", "r", "r2"]
        self.wheels([("wheel_%s%s" % (names[n], s), a, hand) for n, a in enumerate(self.axles) for s, hand in (("l", -1), ("r", 1))])


def acceso(side, i, j, a, b):
    """A blue lamp that is on."""
    return (60, 62, 68) if side == "down" or j == b - 1 else BLUE_SPARK if side != "up" and i % 5 == 2 and j == 0 else BLUE


def pompa(x, y, x0=0.0, wide=13.0, low=13.0, high=39.0):
    """The panel of the pump: gauges, valves, the two mouths of the water; None outside of it."""
    ax = abs(x - x0)
    if ax >= wide or not low < y < high:
        return None
    if ax > wide - 0.8 or y > high - 0.8 or y < low + 0.8:
        return STEEL_
    for gx, gy in ((-6, high - 6), (0, high - 5), (6, high - 6)):
        far = math.hypot(x - x0 - gx, y - gy)
        if far < 2.4:
            return (30, 30, 34) if far > 1.9 or abs((x - x0 - gx) - 0.6 * (y - gy)) < 0.3 and y > gy else (236, 236, 230)
    for gx in (-7, 7):
        far = math.hypot(x - x0 - gx, y - low - 6)
        if far < 3.4:
            return (60, 62, 66) if far > 2.8 else (188, 160, 70) if far > 1.6 else (30, 30, 34)
    if low + 12 < y < low + 14.6 and ax < 9 and int((x - x0 + 9) * 0.8) % 3 == 0:
        return (190, 40, 34)
    return (170, 174, 178)


def mandrino(lorry):
    """The checked plate one walks on, by its picture."""
    return lorry.m.where.setdefault("mandorlato", lorry.m.region(32, 32, lambda i, j: shade((138, 143, 148), 1.14 if (i + j) % 4 == 0 else 0.92 if (i - j) % 4 == 0 else 1.0)))


# ---------------------------------------------------------------- the pumper

def autopompa(colour, k):
    """The pumper: the cab with two rows, the lockers with their shutters, the ladder on the roof, the pump behind."""
    m = Mesh(2601, 512, 512, 0.01)
    m.bone("body", (0, 0, 0))
    front, wall, back, axle, rear = -58, -12, 58, -38, 30
    lorry = Rossa(m, colour, front, back, wall, (axle, rear), ((front + 9.5, front + 25.5), (front + 27.5, wall - 3.5)))
    lorry.whole()
    lockers = [(wall + 3.5, wall + 20), (wall + 21.6, rear - 10.6), (rear + 10.6, back - 2.4)]

    def side(hand, z, y):
        seen = lorry.serranda(z, y, lockers, 12.2, 41)
        if seen:
            return seen
        if abs(z - rear) < 10 and 26.6 < y < 41:
            i, j = (z - (rear - 9)) * 2, (35.4 - y) * 2
            return shade(lorry.red, 1.0) if not written(NUMBER, int(i) - 8, int(j), hand > 0, caratteri.larga(NUMBER)) else SNOW
        if y > 41.4:
            wide = caratteri.larga(NAME)
            i, j = (z - (wall + back) / 2) * 2 + wide / 2, (45.2 - y) * 2
            return SNOW if written(NAME, int(i), int(j), hand > 0, wide) else shade(lorry.red, 1.02)
        return lorry.base(z, y)

    def tail(x, y):
        return lorry.luci_coda(x, y) or pompa(x, y) or (lorry.strisce(x, y) if y < 12 else lorry.base(0, y))
    lorry.trailer(side, tail, 46)
    lorry.wells()
    lorry.furniture()
    lorry.scritte()
    # the row behind in the cab
    m.box("body", "panca", (-16, 13, wall - 13), (32, 5, 8), plain((58, 62, 74)))
    m.box("body", "panca_schienale", (-16, 17, wall - 6), (32, 14, 2), lambda side_, i, j, a, b: shade((58, 62, 74), 0.84 if i % 11 == 0 else 1.0))
    # -- the roof: the bar of lights, two lamps behind, the ladder on its cradle, a box
    lorry.lampi(tails=((-18, 46, back - 5), (15, 46, back - 5)))
    rung = m.region(64, 14, lambda i, j: (198, 202, 206) if i % 6 in (0, 1) else None, 0)
    for x, high in ((-6, 49.4), (3, 50.2)):  # two lengths of ladder, one over the other
        for s in (x, x + 7.4):
            m.box("body", "scala_%d_%d" % (x, s), (int(s), int(high), wall + 6), (1, 2, 60), lambda side_, i, j, a, b: LADDER if j == 0 else LADDER_DARK)
        for way in (1, -1):
            m.flat("body", "pioli", [(x + 0.8, high + 0.9 + way * 0.03, wall + 6), (x + 0.8, high + 0.9 + way * 0.03, wall + 66), (x + 7.6, high + 0.9 + way * 0.03, wall + 66), (x + 7.6, high + 0.9 + way * 0.03, wall + 6)], rung, towards=(0, 400 * way, 30))
    for z in (wall + 14, wall + 54):
        m.box("body", "culla_%d" % z, (-8, 46, z), (20, 3, 2), plain(STEEL_))
    hose = m.region(40, 6, lambda i, j: shade((186, 56, 44), 0.8 if j % 3 == 0 else 1.0))
    m.tube("body", "naspo", [((-14, 49, back - 16), (0, 3, 0), (0, 0, 3)), ((-9, 49, back - 16), (0, 3, 0), (0, 0, 3))], 12, hose, (m.swatch((60, 62, 66)), m.swatch((60, 62, 66))))
    lorry.crew(UNIFORM)
    lorry.ruote()
    return m


# ---------------------------------------------------------------- what stands on legs: the ladder and the crane

def appoggi(lorry, zs, y0=9.4, y1=13.0, reach=16.0):
    """The legs a lorry stands on when it lifts something: beams that slide out of the sides (appoggio_*), and at their ends the feet that go down (piede_*)."""
    m, h = lorry.m, lorry.half
    ends = m.region(8, 8, lambda i, j: (206, 44, 36) if ((i + j) // 3) % 2 else SNOW)
    beam, iron = m.region(10, 6, lambda i, j: shade((176, 180, 184), 0.84 if j in (0, 5) else 1.0)), m.swatch((78, 82, 88))
    mid = (y0 + y1) / 2
    for side, s in (("destro", 1), ("sinistro", -1)):
        m.bone("appoggio_" + side, (0, mid, 0), "body")
        m.bone("piede_" + side, (s * (h - 2), mid, 0), "appoggio_" + side)
        for z in zs:
            sbarra(m, "appoggio_" + side, "trave", (s * (h - reach), mid, z), (s * (h + 0.3), mid, z), 3.4, y1 - y0, beam, False)
            m.flat("appoggio_" + side, "trave_testa", [(s * (h + 0.3), y1, z - 1.7), (s * (h + 0.3), y1, z + 1.7), (s * (h + 0.3), y0, z + 1.7), (s * (h + 0.3), y0, z - 1.7)], ends, towards=(s * 999, mid, z))
            tornio(m, "piede_" + side, "piede", (s * (h - 2), 2.4, z), (0, 1, 0), [(0, 2.7), (0.8, 2.7), (1.2, 1.1), (y1 - 3.4, 1.1)], 10, iron, (iron, None))


def tratto(m, bone, z0, z1, w, y0, y1, mark=None):
    """A length of ladder: a lattice on each side between its two chords, the rungs; mark is the colour of its end."""
    long_, tall = z1 - z0, y1 - y0

    def lattice(i, j):
        z, y = (i + 0.5) / 2, 1 - (j + 0.5) / (tall * 4)
        t = abs((z / 9) % 1 * 2 - 1)
        return LADDER_DARK if abs(t - y) < 0.12 or (z % 4.5) < 0.6 else None
    net = m.region(int(long_ * 2), int(tall * 4), lattice, 0)
    steps = m.region(8, int(long_ * 2), lambda i, j: LADDER if j % 8 < 2 else None, 0)
    bar = m.where.setdefault("corrente", m.region(4, 40, lambda i, j: shade(LADDER, 0.94 if j % 10 == 0 else 1.02)))
    for s in (1, -1):
        for y, r in ((y0 + 0.5, 1.0), (y1 - 0.4, 0.8)):
            sbarra(m, bone, "corrente", (s * w, y, z0), (s * w, y, z1), 1.0, r, bar)
        for way in (1, -1):
            x = s * w + way * 0.08
            m.flat(bone, "traliccio", [(x, y1, z0), (x, y1, z1), (x, y0, z1), (x, y0, z0)], net, towards=(x + way * 999, y0, z0))
    for way in (1, -1):
        y = y0 + 0.6 + way * 0.05
        m.flat(bone, "pioli", [(-w, y, z0), (w, y, z0), (w, y, z1), (-w, y, z1)], steps, towards=(0, 999 * way, z0))
    if mark:
        tip = m.swatch(mark)
        for s in (1, -1):
            sbarra(m, bone, "punta", (s * w, y0 + 0.5, z0 - 0.1), (s * w, y0 + 0.5, z0 + 5), 1.3, 1.3, tip)


def in_divisa(m, bone, x, y, z, coat=(40, 48, 62)):
    """One of the brigade standing in the basket: from the knees up, with the helmet."""
    trousers, skin = (34, 40, 52), hexc("#CFA078")
    m.box(bone, "gambe", (x - 2.6, y, z - 1.5), (5, 8, 3), lambda side, i, j, a, b: STRIP if j == 5 else trousers, -0.1)
    m.box(bone, "busto", (x - 3, y + 8, z - 1.6), (6, 8, 3), lambda side, i, j, a, b: STRIP if j in (3, 6) else coat)
    m.box(bone, "testa", (x - 2.5, y + 16, z - 2.5), (5, 5, 5), lambda side, i, j, a, b: skin if j > 1 and side != "back" else hexc("#3A2A20"))
    casco(m, bone, (x, y + 16, z), (206, 46, 34), False, 2.5, SNOW)
    sleeve = m.swatch(coat)
    for s in (1, -1):
        asta(m, bone, "braccio", [(x + s * 3.5, y + 15, z), (x + s * 4.4, y + 11, z - 1.6), (x + s * 3.2, y + 10.6, z - 5.0)], [1.1, 1.0, 0.8], sleeve, 5)


def autoscala(colour, k):
    """The ladder truck: a low cab, the deck with its lockers, four legs, and on the turntable the ladder in three lengths, that lies over the cab with its basket ahead."""
    m = Mesh(2602, 512, 512, 0.01)
    m.bone("body", (0, 0, 0))
    front, wall, back, axle, rear, deck = -58, -29, 66, -38, 30, 26.4
    lorry = Rossa(m, colour, front, back, wall, (axle, rear), ((front + 9.5, wall - 2.4),), eaves=41)
    lorry.whole()
    lockers = [(wall + 3.5, wall + 17.6), (wall + 19.0, rear - 10.8), (rear + 10.8, back - 2.4)]

    def side(hand, z, y):
        seen = lorry.serranda(z, y, lockers, 12.2, 21.6)
        if seen:
            return seen
        if lettera(NAME, z, y, (wall + back) / 2 - caratteri.larga(NAME) / 4, 25.9, hand):
            return SNOW
        return shade(PLASTIC, 1.0) if y < 10.4 else STRIP if 21.6 < y < 22.1 else shade(lorry.red, 1.02)

    def tail(x, y):
        return lorry.luci_coda(x, y, 11.4, 21) or lorry.strisce(x, y)
    lorry.trailer(side, tail, deck)
    lorry.wells()
    lorry.furniture()
    lorry.scritte(None)
    lorry.lampi(xs=(9, -20), middle=None, tails=((-19, deck, back - 4), (16, deck, back - 4)))
    appoggi(lorry, (wall + 7, back - 6))
    iron, steel, red = m.swatch((66, 70, 74)), m.swatch((160, 166, 172)), m.swatch(lorry.red)
    # -- on the deck: the plate one walks on, a rail, two rolled hoses, the cradle over the cab
    m.flat("body", "piano", [(17, deck + 0.1, wall + 3), (-17, deck + 0.1, wall + 3), (-17, deck + 0.1, 28), (17, deck + 0.1, 28)], mandrino(lorry), towards=(0, 999, 0))
    for s in (1, -1):
        asta(m, "body", "corrimano", [(s * 18.8, deck, -22), (s * 18.8, deck + 8, -22), (s * 18.8, deck + 8, 22), (s * 18.8, deck, 22)], 0.45, steel, 5)
        asta(m, "body", "corrimano", [(s * 18.8, deck, 0), (s * 18.8, deck + 8, 0)], 0.45, steel, 5)
    hose = m.region(24, 6, lambda i, j: shade((226, 222, 208), 0.8 if j % 2 else 1.0))
    for z in (-19, -9):
        tornio(m, "body", "manichetta", (-14, deck, z), (0, 1, 0), [(0.2, 4.4), (1.6, 4.6), (3.0, 4.4), (3.0, 1.4)], 12, hose, (None, m.where.setdefault("nero", m.swatch((44, 45, 49)))))
    m.box("body", "cassa_attrezzi", (6, int(deck), -22), (11, 7, 14), lambda s_, i, j, a, b: shade(lorry.red, 0.8) if j == 2 else shade(lorry.red, 0.96))
    for s in (1, -1):
        asta(m, "body", "culla", [(s * 9, 41, wall - 6), (s * 9, 45.0, wall - 6)], 0.9, iron, 6)
    sbarra(m, "body", "culla", (-10, 45.0, wall - 6), (10, 45.0, wall - 6), 2.4, 1.2, iron)
    # -- the turntable, with who works it on its seat
    hub = (0, deck, 45)
    m.bone("torretta", hub, "body")
    tornio(m, "torretta", "ralla", hub, (0, 1, 0), [(0, 15), (1.4, 15), (1.8, 13.4), (2.6, 13.4)], 18, iron, (None, mandrino(lorry)))
    cheek = lambda hand, z, y: shade(PLASTIC, 1.0) if y > 45 or y < 30.4 else SNOW if 37 < y < 39 else shade(lorry.red, 1.0)  # noqa: E731
    for x in (-10.6, 10.6):
        sagoma(m, "torretta", "cavalletto", [(37, deck + 2.6), (57, deck + 2.6), (58.6, 44), (55, 49.6), (49, 49.6), (44, 40)], 1.1, cheek, red, x)
    tornio(m, "torretta", "perno", (-12.2, 46.6, 52), (1, 0, 0), [(0, 1.9), (24.4, 1.9)], 10, steel, (steel, steel))
    m.box("torretta", "argano", (-8, int(deck) + 3, 47), (16, 8, 8), lambda s_, i, j, a, b: shade((84, 88, 94), 1.1 if i % 4 == 0 else 0.92))
    m.box("torretta", "quadro", (-21, int(deck) + 9, 36), (7, 5, 3), lambda s_, i, j, a, b: ((206, 60, 44), (90, 190, 90), (230, 200, 70), (60, 62, 68))[(i + j * 2) % 4] if s_ == "back" and 0 < i < a - 1 and 0 < j < b - 1 else (54, 56, 62))
    asta(m, "torretta", "quadro_gamba", [(-17.5, deck + 2, 37.4), (-17.5, deck + 9.2, 37.4)], 0.7, iron, 5)
    fabric = m.region(12, 12, lambda i, j: shade((58, 62, 74), 0.8 if i in (0, 11) else 1.0))
    cuscino(m, "torretta", "sedile", -17.5, 3.6, deck + 4.6, deck + 7.0, 43, 50, fabric, iron)
    cuscino(m, "torretta", "schienale", -17.5, 3.5, deck + 6.6, deck + 14, 49, 50.8, fabric, iron, 0.6)
    asta(m, "torretta", "sedile_gamba", [(-14.6, deck + 2, 46.5), (-17.5, deck + 4.6, 46.5)], 0.9, iron, 5)
    # -- the ladder: three lengths, one in the other, the basket ahead
    m.bone("braccio_1", (0, 46.6, 52), "torretta")
    tratto(m, "braccio_1", -42, 55, 8.4, 45.4, 51.4)
    for s in (1, -1):
        asta(m, "braccio_1", "pistone", [(s * 6.4, 45.0, 30), (s * 6.4, 45.6, 6)], [1.3, 0.8], steel, 6)
        sbarra(m, "braccio_1", "testa_tratto", (s * 9.1, 45.6, 40), (s * 9.1, 45.6, 55), 0.6, 4.4, red)
    m.bone("braccio_2", (0, 46.6, 52), "braccio_1")
    tratto(m, "braccio_2", -45, 51, 7.0, 46.2, 51.0)
    m.bone("braccio_3", (0, 46.6, 52), "braccio_2")
    tratto(m, "braccio_3", -48, 48, 5.6, 47.0, 50.6, (206, 44, 36))
    m.bone("cesta", (0, 48.4, -47), "braccio_3")
    cesta(m, "cesta", 8.0, 45.0, 57.0, -58.6, -47.6)
    m.bone("pompiere_cesta", (0, 45, -53), "cesta")
    in_divisa(m, "pompiere_cesta", -2.8, 45.4, -52.4)
    lorry.crew(UNIFORM)
    lorry.ruote()
    return m


def cesta(m, bone, w, y0, y1, z0, z1):
    """The basket at the end of the ladder: the floor, red and white boards, the rail over them, two lamps, the nozzle."""
    iron = m.where.setdefault("ferro", m.swatch((66, 70, 74)))
    for y, way in ((y0, -999), (y0 + 0.5, 999)):
        m.quad(bone, "cesta_fondo", [(w, y, z0), (-w, y, z0), (-w, y, z1), (w, y, z1)], [iron.middle()] * 4, towards=(0, way, z0))
    boards = m.region(32, 12, lambda i, j: (206, 44, 36) if ((i + j) // 5) % 2 else SNOW)
    back = m.swatch((196, 200, 204))
    top = y0 + (y1 - y0) * 0.55
    corners = [(w, z0), (w, z1), (-w, z1), (-w, z0)]
    middle = (0, (y0 + top) / 2, (z0 + z1) / 2)
    for a, b in ((corners[0], corners[1]), (corners[2], corners[3]), (corners[3], corners[0])):
        m.flat(bone, "cesta_sponda", [(a[0], top, a[1]), (b[0], top, b[1]), (b[0], y0, b[1]), (a[0], y0, a[1])], boards, inside=middle)
        f = 0.97
        m.flat(bone, "cesta_sponda", [(a[0] * f, top, middle[2] + (a[1] - middle[2]) * f), (b[0] * f, top, middle[2] + (b[1] - middle[2]) * f), (b[0] * f, y0, middle[2] + (b[1] - middle[2]) * f), (a[0] * f, y0, middle[2] + (a[1] - middle[2]) * f)], back, towards=middle)
    rail = m.where.setdefault("ringhiera", m.swatch((226, 186, 50)))
    asta(m, bone, "cesta_ringhiera", [(w, y1, z1), (w, y1, z0), (-w, y1, z0), (-w, y1, z1)], 0.5, rail, 5)
    for x, z in corners + [(0, z0)]:
        asta(m, bone, "cesta_montante", [(x, y0, z), (x, y1, z)], 0.45, rail, 5, False)
    glow = m.where.setdefault("faro_lavoro", m.region(8, 6, lambda i, j: SPARK if 2 < i < 5 and 1 < j < 4 else LAMP if 0 < i < 7 and 0 < j < 5 else (90, 94, 100), 0))
    for s in (1, -1):
        m.flat(bone, "faro_cesta", [(s * (w - 2.5) + 1.6, y1 + 2.6, z0 - 0.4), (s * (w - 2.5) - 1.6, y1 + 2.6, z0 - 0.4), (s * (w - 2.5) - 1.6, y1 + 0.2, z0 - 0.4), (s * (w - 2.5) + 1.6, y1 + 0.2, z0 - 0.4)], glow, towards=(0, y1, -999))
        m.flat(bone, "faro_cesta", [(s * (w - 2.5) - 1.6, y1 + 2.6, z0 - 0.3), (s * (w - 2.5) + 1.6, y1 + 2.6, z0 - 0.3), (s * (w - 2.5) + 1.6, y1 + 0.2, z0 - 0.3), (s * (w - 2.5) - 1.6, y1 + 0.2, z0 - 0.3)], iron, towards=(0, y1, 999))
    asta(m, bone, "lancia", [(0, y1 - 0.6, z0 + 1.0), (0, y1 + 1.4, z0 - 1.0), (0, y1 + 2.0, z0 - 4.4)], [0.9, 0.8, 0.5], m.where.setdefault("ottone", m.swatch((188, 160, 70))), 7)


def autogru(colour, k):
    """The crane truck: three axles, four legs, the cabin of who works it beside the boom, that lies over the cab in three lengths with its hook before the bumper."""
    m = Mesh(2603, 512, 512, 0.01)
    m.bone("body", (0, 0, 0))
    front, wall, back, axles, deck = -58, -29, 64, (-38, 21, 40.4), 24.0
    lorry = Rossa(m, colour, front, back, wall, axles, ((front + 9.5, wall - 2.4),), eaves=41)
    lorry.whole()
    lockers = [(wall + 3.5, axles[1] - 10.8), (axles[2] + 10.8, back - 2.4)]

    def side(hand, z, y):
        seen = lorry.serranda(z, y, lockers, 12.2, 19.4)
        if seen:
            return seen
        if lettera(NAME, z, y, 14 - caratteri.larga(NAME) / 4, 23.5, hand):
            return SNOW
        return shade(PLASTIC, 1.0) if y < 10.4 else STRIP if 19.4 < y < 19.9 else shade(lorry.red, 1.02)

    def tail(x, y):
        return lorry.luci_coda(x, y, 11.4, 20) or lorry.strisce(x, y)
    lorry.trailer(side, tail, deck)
    lorry.wells()
    lorry.furniture()
    lorry.scritte(None)
    lorry.lampi(xs=(9, -20), middle=None, tails=((-19, deck, back - 4), (16, deck, back - 4)))
    appoggi(lorry, (wall + 7, back - 6))
    iron, steel, red, black = m.swatch((66, 70, 74)), m.swatch((160, 166, 172)), m.swatch(lorry.red), m.where.setdefault("nero", m.swatch((44, 45, 49)))
    m.flat("body", "piano", [(18, deck + 0.1, wall + 3), (-18, deck + 0.1, wall + 3), (-18, deck + 0.1, back - 1), (18, deck + 0.1, back - 1)], mandrino(lorry), towards=(0, 999, 0))
    # -- on the deck: slings, blocks of wood, a box
    m.box("body", "cassa_attrezzi", (5, int(deck), -23), (12, 6, 12), lambda s_, i, j, a, b: shade(lorry.red, 0.8) if j == 2 else shade(lorry.red, 0.96))
    for n in range(3):
        m.box("body", "ceppo_%d" % n, (-16 + n, int(deck) + 3 * n, -23), (12 - 2 * n, 3, 11), lambda s_, i, j, a, b: shade((176, 134, 84), 0.84 if (i + j) % 5 == 0 else 1.0))
    for z in (-8, -3):
        tornio(m, "body", "brache", (-12, deck, z), (0, 1, 0), [(0.2, 2.0), (1.4, 3.0), (0.2, 4.0)], 10, m.where.setdefault("brache", m.region(12, 4, lambda i, j: (230, 150, 40) if i % 2 else (206, 128, 30))))
    # -- the turret: cheeks, the winch, the counterweight, the cabin on its left
    hub = (0, deck, 26)
    m.bone("torretta", hub, "body")
    tornio(m, "torretta", "ralla", hub, (0, 1, 0), [(0, 15), (1.6, 15), (2.0, 13)], 18, iron, (None, iron))
    cheek = lambda hand, z, y: SNOW if 34 < y < 37 else shade(lorry.red, 1.0)  # noqa: E731
    for x in (-6.8, 6.8):
        sagoma(m, "torretta", "cavalletto", [(18, deck + 2), (48, deck + 2), (48, 38), (44, 51.4), (37, 51.4), (28, 36)], 1.1, cheek, red, x)
    tornio(m, "torretta", "perno", (-8.4, 48.6, 40.6), (1, 0, 0), [(0, 1.9), (16.8, 1.9)], 10, steel, (steel, steel))
    rope = m.region(12, 10, lambda i, j: shade((168, 172, 178), 0.72 if j % 2 else 1.05))
    tornio(m, "torretta", "argano", (-5.4, 31.4, 38), (1, 0, 0), [(0, 4.2), (0.8, 4.2), (0.8, 3.0), (10.0, 3.0), (10.0, 4.2), (10.8, 4.2)], 12, rope, (iron, iron))
    weight = m.region(32, 14, lambda i, j: (232, 190, 40) if ((i + j) // 5) % 2 else (40, 41, 45))
    m.box("torretta", "contrappeso", (-15, int(deck) + 3, 48), (30, 13, 8), lambda s_, i, j, a, b: ((232, 190, 40) if ((i + j) // 4) % 2 else (40, 41, 45)) if s_ == "back" else shade(lorry.red, 0.92))
    del weight
    cabina_gru(m, "torretta", -19.4, -8.6, deck + 2, 44.0, 14, 32, lorry)
    # -- the boom: three boxes, one in the other, the head with its wheel, the rope, the hook
    m.bone("braccio_1", (0, 48.6, 40.6), "torretta")

    def boom(z0, z1, w, y0, y1, words):
        def paint(hand, z, y):
            if words and lettera(NAME, z, y, z0 + 20, (y0 + y1) / 2 + 1.8, hand):
                return lorry.red
            if z < z0 + 8:
                return (206, 44, 36) if int((z + y) / 3) % 2 else SNOW
            return shade(SNOW, 0.86 if y < y0 + 1 or y > y1 - 1 else 0.98)
        return paint
    lid = m.region(6, 30, lambda i, j: shade(SNOW, 0.86 if i in (0, 5) else 0.94))
    for bone, z0, z1, w, y0, y1, words in (("braccio_1", -46, 47, 5.2, 44.6, 53.4, True), ("braccio_2", -50, 44, 4.2, 45.6, 52.4, False), ("braccio_3", -54, 41, 3.3, 46.4, 51.6, False)):
        if bone != "braccio_1":
            m.bone(bone, (0, 48.6, 40.6), "braccio_%d" % (int(bone[-1]) - 1))
        sagoma(m, bone, bone, [(z0, y0), (z1, y0), (z1, y1), (z0, y1)], w, boom(z0, z1, w, y0, y1, words), lid)
    asta(m, "torretta", "pistone", [(0, deck + 6, 22), (0, 44.6, 6)], [2.0, 1.4], steel, 8)
    m.bone("cima", (0, 49, -56), "braccio_3")
    for s in (1, -1):
        sagoma(m, "cima", "testa", [(-54, 46.8), (-54, 51.2), (-60, 52.4), (-63.4, 50.2), (-61, 46.8)], 0.5, lambda hand, z, y: shade(lorry.red, 1.0), red, s * 2.6)
    for z, y in ((-61.2, 50.0), (-56.6, 49.4)):
        tornio(m, "cima", "puleggia", (-1.6, y, z), (1, 0, 0), [(0, 1.9), (0.9, 1.3), (2.3, 1.3), (3.2, 1.9)], 10, iron, (iron, iron))
    m.bone("cavo", (0, 48.6, -62.9), "cima")
    for x in (-1.0, 1.0):
        asta(m, "cavo", "cavo", [(x, 49, -62.9), (x, 21, -62.9)], 0.22, black, 4, False)
    m.bone("gancio", (0, 21, -62.9), "cima")
    m.box("gancio", "bozzello", (-2.5, 15.6, -64.4), (5, 6, 3), lambda s_, i, j, a, b: (232, 190, 40) if ((i + j) // 2) % 2 else (40, 41, 45))
    asta(m, "gancio", "uncino", [(0, 15.8, -62.9), (0, 13.6, -62.9), (1.6, 11.8, -62.9), (0.6, 10.2, -62.9), (-1.4, 11.0, -62.9)], [0.7, 0.7, 0.75, 0.65, 0.4], m.swatch((206, 60, 44)), 6)
    lorry.crew(UNIFORM)
    lorry.ruote()
    return m


def cabina_gru(m, bone, x0, x1, y0, y1, z0, z1, lorry):
    """The cabin of who works the crane: red below, glass above, a seat and two levers."""
    red, pane = m.swatch(shade(lorry.red, 0.98)), m.region(20, 20, lambda i, j: BLACK if i in (0, 19) or j in (0, 19) else (150, 172, 180, 112) if 12 < i + j < 18 else (34, 46, 52, 104), 0)
    belt = y0 + (y1 - y0) * 0.42
    ring = lambda y, f=0.0: [(x0, y, z0 + f), (x1, y, z0 + f), (x1, y, z1), (x0, y, z1), (x0, y, z0 + f)]  # noqa: E731
    mid = ((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2)
    m.grid(bone, "cabina_gru", [ring(belt), ring(y0)], lambda *_: red.middle(), inside=mid)
    if "vetri" not in m.bones:
        m.bone("vetri", (0, lorry.sill, lorry.front), "body")
    m.bone("vetri_gru", mid, bone)
    m.grid("vetri_gru", "cabina_gru_vetri", [ring(y1, 1.6), ring(belt)], lambda p, r, c: pane.at(c % 2 if c < 4 else 0, r), inside=mid)
    top = [(x0 - 0.4, y1, z0 + 1), (x1 + 0.4, y1, z0 + 1), (x1 + 0.4, y1, z1 + 0.4), (x0 - 0.4, y1, z1 + 0.4)]
    m.quad(bone, "cabina_gru", top, [red.middle()] * 4, towards=(mid[0], 999, mid[2]))
    m.quad(bone, "cabina_gru", [(x, y + 0.9, z) for x, y, z in top], [red.middle()] * 4, towards=(mid[0], 999, mid[2]))
    posts = m.where.setdefault("montanti", m.swatch((40, 41, 45)))
    for (x, y, z), (xa, ya, za) in zip(ring(belt)[:4], ring(y1, 1.6)[:4]):
        asta(m, bone, "cabina_gru_montante", [(x, y, z), (xa, ya, za)], 0.5, posts, 4, False)
    fabric = m.region(12, 12, lambda i, j: shade((58, 62, 74), 0.8 if i in (0, 11) else 1.0))
    cuscino(m, bone, "sedile", mid[0], 3.6, y0 + 4, y0 + 6.4, z1 - 9, z1 - 2.6, fabric, posts)
    cuscino(m, bone, "schienale", mid[0], 3.5, y0 + 6, y0 + 14, z1 - 3.4, z1 - 1.6, fabric, posts, 0.5)
    for x in (x0 + 2, x1 - 2):
        asta(m, bone, "leva", [(x, y0 + 3, z0 + 6), (x, y0 + 8.6, z0 + 6.8)], [0.5, 0.35], posts, 5)


# ---------------------------------------------------------------- the tank

def autobottepompa(colour, k):
    """The one that brings the water: three axles, the great red tank with its white band and the name along it, the walkway above with the nozzle, the pump behind."""
    m = Mesh(2604, 512, 512, 0.01)
    m.bone("body", (0, 0, 0))
    front, wall, back, axles, skirt = -58, -29, 68, (-38, 25, 44.4), 19.0
    lorry = Rossa(m, colour, front, back, wall, axles, ((front + 9.5, wall - 2.4),))
    lorry.whole()
    lockers = [(wall + 3.5, wall + 20), (wall + 21.4, axles[1] - 10.8)]

    def side(hand, z, y):
        seen = lorry.serranda(z, y, lockers, 11.6, skirt - 0.8)
        return seen or (shade(PLASTIC, 1.0) if y < 10.4 else shade(lorry.red, 0.98))

    def tail(x, y):
        return lorry.luci_coda(x, y, 10.6, 18.4) or lorry.strisce(x, y)
    lorry.trailer(side, tail, skirt)
    lorry.wells()
    lorry.furniture()
    lorry.scritte(None)
    lorry.lampi(tails=((-19, int(skirt), back - 4), (16, int(skirt), back - 4)))

    def skin(hand, z, t):
        if lettera(NAME, z, t, 19 - caratteri.larga(NAME) / 3, 3.0, hand, 1.5):
            return lorry.red
        if -4.4 < t < 5.4:
            return SNOW
        if -5.8 < t <= -4.4:
            return STRIP if int(z * 1.4) % 7 else shade(STRIP, 0.86)
        return shade(lorry.red, 0.82) if (z + 25) % 22 < 0.7 else shade(lorry.red, 1.0 + 0.008 * t)
    end = m.region(40, 30, lambda i, j: shade(lorry.red, 0.84 + 0.14 * (1 - j / 30)) if abs(j - 13) > 6 else shade(SNOW, 0.92))
    botte(m, wall + 6.4, back - 6.6, 32.6, 19.2, 14.0, skin, end, sides=8, d=3)
    steel, iron, brass = m.swatch((160, 166, 172)), m.swatch((66, 70, 74)), m.where.setdefault("ottone", m.swatch((188, 160, 70)))
    top = 46.8
    m.flat("body", "passerella", [(5, top, wall + 8), (-5, top, wall + 8), (-5, top, back - 9), (5, top, back - 9)], mandrino(lorry), towards=(0, 999, 0))
    for s in (1, -1):
        asta(m, "body", "corrimano", [(s * 6, top - 0.6, wall + 8), (s * 6, top + 5, wall + 8), (s * 6, top + 5, back - 9), (s * 6, top - 0.6, back - 9)], 0.42, steel, 5)
        for z in (6, 32):
            asta(m, "body", "corrimano", [(s * 6, top - 0.6, z), (s * 6, top + 5, z)], 0.42, steel, 5, False)
    for z in (8, 40):
        tornio(m, "body", "boccaporto", (0, top, z), (0, 1, 0), [(0, 3.6), (1.4, 3.6), (1.8, 3.0)], 12, iron, (None, steel))
    m.bone("cannone", (0, top + 3, wall + 13), "body")
    tornio(m, "body", "cannone_base", (0, top - 0.4, wall + 13), (0, 1, 0), [(0, 1.8), (3.0, 1.4)], 10, iron)
    asta(m, "cannone", "cannone", [(0, top + 3, wall + 14), (0, top + 5, wall + 11), (0, top + 5.6, wall + 3)], [1.3, 1.2, 0.8], brass, 8)
    asta(m, "cannone", "cannone_leva", [(-2.4, top + 6.4, wall + 16), (0, top + 4.2, wall + 12.4), (2.4, top + 6.4, wall + 16)], 0.36, iron, 5)
    # -- behind: the panel of the pump under the end of the tank, the little ladder
    panel = m.region(40, 36, lambda i, j: pompa((i + 0.5) / 2 - 10, 37.4 - (j + 0.5) / 2, 0, 10, 19.4, 37.4) or lorry.red)
    m.box("body", "vano_pompa", (-13, 19, back - 7), (26, 19, 6), lambda s_, i, j, a, b: shade(lorry.red, 1.0 if s_ != "up" else 0.9))
    m.flat("body", "pannello_pompa", [(-10, 37.4, back - 0.9), (10, 37.4, back - 0.9), (10, 19.4, back - 0.9), (-10, 19.4, back - 0.9)], panel, towards=(0, 26, 999))
    rung = m.region(10, 60, lambda i, j: (190, 194, 198) if i in (0, 1, 8, 9) or j % 7 in (3, 4) else None, 0)
    for way in (1, -1):
        m.flat("body", "scaletta", [(11.6, 46.6, back - 2 + way * 0.06), (16.6, 46.6, back - 2 + way * 0.06), (16.6, 19, back + 0.2 + way * 0.06), (11.6, 19, back + 0.2 + way * 0.06)], rung, towards=(14, 30, 999 * way))
    hose = m.region(24, 6, lambda i, j: shade((226, 222, 208), 0.8 if j % 2 else 1.0))
    for s in (1, -1):
        tornio(m, "body", "manichetta", (s * 19.6, 15, back - 12), (s, 0, 0), [(0, 3.4), (1.2, 3.6), (1.8, 3.2)], 12, hose, (None, iron))
    lorry.crew(UNIFORM)
    lorry.ruote()
    return m


# ---------------------------------------------------------------- the tools of the rescues

def attrezzo(n, u, v):
    """The drawing of a tool in its place on a shelf: u, v from 0 to 1 in the cell, from its lower left; None for the back of the locker."""
    if n == 0:  # the shears
        return (206, 60, 44) if 0.1 < u < 0.55 and 0.2 < v < 0.55 else (176, 180, 186) if 0.55 <= u < 0.92 and abs(abs(v - 0.38) - 0.4 * (u - 0.55)) < 0.1 else None
    if n == 1:  # the spreader
        return (232, 190, 40) if 0.06 < u < 0.5 and 0.18 < v < 0.6 else (196, 200, 206) if 0.5 <= u < 0.95 and abs(abs(v - 0.4) - 0.12) < 0.1 else None
    if n == 2:  # cones, one in the other
        w = 0.42 - 0.38 * v
        return ((240, 240, 236) if 0.38 < v < 0.56 else (232, 104, 34)) if v < 0.86 and abs(u - 0.5) < w or v < 0.12 and 0.04 < u < 0.96 else None
    if n == 3:  # bottles of air
        c = min((0.2, 0.5, 0.8), key=lambda x: abs(u - x))
        return ((232, 190, 40) if v < 0.72 else (120, 124, 130)) if abs(u - c) < (0.12 if v < 0.72 else 0.05) and v < 0.86 else None
    if n == 4:  # blocks of wood
        return None if v > 0.76 or (v * 4) % 1 < 0.1 or (u * 3 + int(v * 4) * 0.5) % 1 < 0.06 else (182, 140, 88)
    if n == 5:  # ropes
        d = math.hypot(u - 0.5, (v - 0.42) * 0.9)
        return ((240, 128, 40) if int(d * 22) % 2 else (250, 214, 180)) if 0.12 < d < 0.4 else None
    if n == 6:  # the generator
        return None if v > 0.72 or not 0.06 < u < 0.94 else (40, 42, 46) if v < 0.12 or 0.3 < u < 0.7 and 0.3 < v < 0.5 else (206, 44, 36)
    if n == 7:  # helmets
        c = 0.27 if u < 0.5 else 0.73
        return (206, 44, 36) if (u - c) ** 2 * 1.4 + (v - 0.14) ** 2 < 0.05 and v > 0.14 else None
    if n == 8:  # rolled hoses
        c = 0.27 if u < 0.5 else 0.73
        d = math.hypot(u - c, v - 0.32)
        return ((226, 222, 208) if int(d * 26) % 2 else (190, 186, 172)) if 0.05 < d < 0.23 else None
    return (92, 128, 168) if 0.1 < u < 0.9 and v < 0.62 and not (0.44 < u < 0.56 and 0.5 < v) else None  # a box


def carro_soccorso(colour, k):
    """The truck of the rescues: lockers all along, whose shutters roll up over the shears, the spreader, the cones, the blocks; the mast with four lamps on the roof, the winch in front."""
    m = Mesh(2605, 512, 512, 0.01)
    m.bone("body", (0, 0, 0))
    front, wall, back, axle, rear = -58, -29, 58, -38, 28
    lorry = Rossa(m, colour, front, back, wall, (axle, rear), ((front + 9.5, wall - 2.4),))
    lorry.whole()
    low, high = 12.2, 40.4
    lockers = [(wall + 3.5, wall + 24.0), (wall + 25.4, rear - 10.8), (rear + 10.8, back - 2.4)]
    words = "SOCCORSO TECNICO"
    shelves = {0: ((1, 0), (2, 3), (4, 5)), 1: ((8, 6), (7, 9), (3, 2)), 2: ((9,), (5,), (8,))}

    def inside(n, a, b, z, y):
        """What one sees in a locker with its shutter up."""
        row = min(2, int((y - low - 0.8) / ((high - low - 1.6) / 3)))
        v = ((y - low - 0.8) / ((high - low - 1.6) / 3)) - row
        if v < 0.07:
            return (150, 154, 160)
        cells = shelves[n][row]
        u = (z - a - 0.8) / (b - a - 1.6) * len(cells)
        c = min(len(cells) - 1, max(0, int(u)))
        got = attrezzo(cells[c], u - c, (v - 0.07) / 0.93)
        return got if got else shade((62, 65, 70), 1.0 - 0.25 * v)

    def side(hand, z, y):
        for n, (a, b) in enumerate(lockers):
            if a < z < b and low < y < high:
                if z < a + 0.8 or z > b - 0.8 or y > high - 0.8 or y < low + 0.8:
                    return STEEL_
                return inside(n, a, b, z, y)
        if y > 41.2:
            return SNOW if lettera(words, z, y, (wall + back) / 2 - caratteri.larga(words) / 4, 45.0, hand) else shade(lorry.red, 1.02)
        if abs(z - rear) < 10 and 27 < y < 41 and lettera(NUMBER, z, y, rear - caratteri.larga(NUMBER) / 4, 35.4, hand):
            return SNOW
        return lorry.base(z, y)

    def tail(x, y):
        ax = abs(x)
        seen = lorry.luci_coda(x, y)
        if seen:
            return seen
        if ax < 14 and 13 < y < 40:  # two doors, with their rods
            return shade(lorry.red, 0.66) if ax < 0.4 or ax > 13.4 or y > 39.4 or y < 13.6 else (190, 194, 198) if abs(ax - 3) < 0.5 else (52, 54, 58) if 3 < ax < 7 and 22 < y < 23.4 else lorry.base(0, y)
        return lorry.strisce(x, y) if y < 12 else lorry.base(0, y)
    lorry.trailer(side, tail, 46)
    lorry.wells()
    lorry.furniture()
    lorry.scritte()
    lorry.lampi(tails=((-18, 46, back - 5), (15, 46, back - 5)))
    # -- the shutters, that go up as if they rolled on a drum
    m.bone("serrande", (0, high, 0), "body")
    for hand in (1, -1):
        for a, b in lockers:
            region = m.where.setdefault("serranda_%.1f" % (b - a), m.region(int((b - a) * 2), int((high - low) * 2), lambda i, j, a=a, b=b: lorry.serranda(a + (i + 0.5) / 2, high - (j + 0.5) / 2, [(a, b)], low, high)))
            x = hand * (lorry.half + 0.3)
            m.flat("serrande", "serranda", [(x, high, a), (x, high, b), (x, low, b), (x, low, a)], region, towards=(hand * 999, 26, 0))
    # -- the mast with its four lamps
    iron, steel = m.swatch((66, 70, 74)), m.swatch((186, 190, 196))
    tornio(m, "body", "torre_base", (0, 46, -8), (0, 1, 0), [(0, 3.0), (1.6, 3.0), (1.8, 2.2)], 10, iron, (None, iron))
    m.bone("torre_faro", (0, 46, -8), "body")
    asta(m, "torre_faro", "palo", [(0, 14, -8), (0, 50, -8)], 1.3, steel, 8)
    sbarra(m, "torre_faro", "traversa", (-13, 50.4, -8), (13, 50.4, -8), 1.6, 1.6, iron)
    glow = m.region(12, 10, lambda i, j: (90, 94, 100) if i in (0, 11) or j in (0, 9) else SPARK if 3 < i < 8 and 2 < j < 7 else LAMP, 0)
    for n, x in enumerate((-10.4, -3.6, 3.6, 10.4)):
        m.box("torre_faro", "faro_%d" % n, (x - 3, 51.4, -9.4), (6, 5, 3), plain((70, 74, 80)))
        for z, way in ((-9.5, -1), (-6.3, 1)):
            m.flat("torre_faro", "faro", [(x - way * 2.9, 56.2, z), (x + way * 2.9, 56.2, z), (x + way * 2.9, 51.6, z), (x - way * 2.9, 51.6, z)], glow, towards=(x, 53, 999 * way))
    # -- on the roof: a box, a ladder; in front the winch
    m.box("body", "cassa_tetto", (6, 46, 14), (11, 5, 30), lambda s_, i, j, a, b: shade((176, 180, 184), 0.84 if j == 1 else 1.0))
    rung = m.region(60, 14, lambda i, j: (198, 202, 206) if i % 6 in (0, 1) else None, 0)
    for x in (-14, -6.6):
        sbarra(m, "body", "scala", (x, 47.6, 4), (x, 47.6, 52), 1.0, 2.0, steel)
    for way in (1, -1):
        m.flat("body", "pioli", [(-14, 47.8 + way * 0.05, 4), (-14, 47.8 + way * 0.05, 52), (-6.6, 47.8 + way * 0.05, 52), (-6.6, 47.8 + way * 0.05, 4)], rung, towards=(0, 999 * way, 20))
    rope = m.region(12, 10, lambda i, j: shade((168, 172, 178), 0.72 if j % 2 else 1.05))
    tornio(m, "body", "verricello", (-4.6, 10.6, front - 2.6), (1, 0, 0), [(0, 2.1), (0.6, 2.1), (0.6, 1.5), (8.6, 1.5), (8.6, 2.1), (9.2, 2.1)], 10, rope, (iron, iron))
    asta(m, "body", "verricello_gancio", [(0, 9.6, front - 4.2), (0.9, 8.6, front - 4.6), (0, 7.8, front - 4.2), (-0.8, 8.4, front - 4.0)], 0.35, m.swatch((206, 60, 44)), 5)
    lorry.crew(UNIFORM, mate=dict(skin="#B88660", hair="#241C18", shirt=UNIFORM))
    lorry.ruote()
    return m


# ---------------------------------------------------------------- the one of the airport

def mezzo_aeroportuale(colour, k):
    """The big one that waits by the runway: a wide cab all glass, three axles with tall wheels, the great tank in the middle of the body, a nozzle on the roof and one in the bumper."""
    m = Mesh(2606, 512, 512, 0.01)
    m.bone("body", (0, 0, 0))
    front, wall, back, axles = -66, -30, 72, (-42, 22, 48)
    lorry = Rossa(m, colour, front, back, wall, axles, ((front + 10, wall - 3.0),), half=22, floor=12, eaves=52, radius=11.0, sill=29, rake=7.0)
    lorry.reach = 12.4
    lorry.whole()
    z0, high = wall + 1.6, 54
    words = "AEROPORTO"

    def side(hand, z, y):
        seen = lorry.serranda(z, y, [(z0 + 2, z0 + 20), (z0 + 21.4, axles[1] - 13)], 17, 46)
        if seen:
            return seen
        if lettera(NAME, z, y, 24 - caratteri.larga(NAME) / 4, 52.4, hand):
            return SNOW
        if axles[1] - 10 < z < back - 3 and 32 < y < 44:  # the grille of the engine, the word
            if z > back - 20:
                return shade(PLASTIC, 0.62) if int(y * 1.4) % 2 else shade(PLASTIC, 1.3)
            if lettera(words, z, y, 32 - caratteri.larga(words) / 4, 40.0, hand):
                return SNOW
        return lorry.base(z, y)

    def tail(x, y):
        seen = lorry.luci_coda(x, y, 16, 30)
        if seen:
            return seen
        if abs(x) < 15 and 32 < y < 50:
            return shade(PLASTIC, 0.62) if int(y * 1.4) % 2 else shade(PLASTIC, 1.3)
        return lorry.strisce(x, y) if y < 30 else lorry.red
    lorry.trailer(side, tail, high)
    lorry.wells()
    lorry.furniture(mirror=14)
    lorry.scritte(None)
    lorry.lampi(xs=(8, -19), middle=(-8, 16), tails=((-20, high, back - 5), (17, high, back - 5)))
    steel, iron = m.swatch((186, 190, 196)), m.swatch((66, 70, 74))
    red = m.swatch(lorry.red)
    # -- the nozzle on the roof, on its arm; the one of the bumper
    m.bone("cannone", (0, high + 1, z0 + 8), "body")
    tornio(m, "body", "cannone_base", (0, high, z0 + 8), (0, 1, 0), [(0, 4.4), (1.8, 4.2), (2.2, 3.0)], 12, iron, (None, iron))
    sbarra(m, "cannone", "cannone_braccio", (0, high + 3.4, z0 + 10), (0, high + 4.4, front + 20), 3.4, 3.0, red)
    tornio(m, "cannone", "cannone", (0, high + 4.6, front + 22), (0, 0.02, -1), [(0, 2.2), (6, 2.2), (7, 1.6), (15, 1.8), (15.4, 2.3), (17.4, 2.3)], 10, steel, (iron, iron))
    tornio(m, "body", "cannone_basso", (0, 14.4, front - 0.4), (0, 0.1, -1), [(0, 2.4), (2.0, 2.0), (2.4, 1.4), (7.0, 1.4), (7.4, 1.8), (8.4, 1.8)], 10, steel, (iron, iron))
    # -- the roof of the body: hatches, rails
    for z in (6, 28):
        tornio(m, "body", "boccaporto", (0, high, z), (0, 1, 0), [(0, 4.6), (1.6, 4.6), (2.0, 4.0)], 12, iron, (None, steel))
    for s in (1, -1):
        asta(m, "body", "corrimano", [(s * 19, high, z0 + 18), (s * 19, high + 6, z0 + 18), (s * 19, high + 6, back - 10), (s * 19, high, back - 10)], 0.5, steel, 5)
        for z in (12, 34):
            asta(m, "body", "corrimano", [(s * 19, high, z), (s * 19, high + 6, z)], 0.5, steel, 5, False)
    lorry.crew(UNIFORM, mate=dict(skin="#E0B48E", hair="#6A6A6C", shirt=UNIFORM))
    lorry.ruote()
    return m


# ---------------------------------------------------------------- the small ones

UNITS = ("SQUADRA", "CINOFILI", "SOMMOZZATORI", "COMANDO")


def furgone_vvf(colour, k):
    """The van: for a crew of two, the dogs, the divers, the headquarters, as its livery says."""
    m = Mesh(2607, 512, 512, 0.012)
    red = hexc(colour)
    m.bone("body", (0, 0, 0))
    unit, middle = UNITS[k], 4.0

    def below(hand, z, y):
        if 14.4 < y < 15.4:
            return STRIP if int(z * 1.4) % 7 else shade(STRIP, 0.86)
        if y >= 15.4:
            return SNOW
        return None

    def above(hand, z, y):
        for words, top in (("VIGILI", 34.6), ("DEL FUOCO", 28.6)):
            if lettera(words, z, y, middle - caratteri.larga(words) / 3, top, hand, 1.5):
                return SNOW
        if y < 19.8:
            return SNOW
        if lettera(unit, z, y, middle - caratteri.larga(unit) / 6, 23.0, hand, 3):
            return SNOW
        return None

    def behind(a, y, up):
        x = abs(a)
        if up and 21 < y < 32 and 2.2 < x < 12.4:
            return (44, 54, 62) if (x + y) % 9 > 1.4 else (92, 108, 118)
        if up and 20.2 < y < 32.8 and 1.4 < x < 13.2:
            return BLACK
        if x < 0.28 or 14.4 < x < 14.9:
            return shade(red, 0.62)
        if not up and 1.2 < x < 4.4 and 15.6 < y < 16.8:
            return PLASTIC
        if y < 8.6:
            return shade(PLASTIC, 0.95)
        return SNOW if 15.4 <= y < 19.8 else STRIP if 14.4 < y < 15.4 else shade(red, 0.98)
    van = Furgone(m, red, below=below, above=above, behind=behind, face=lambda a, y: SNOW if 13.4 < y < 14.8 and abs(a) > 9 else None)
    y, z = 38.0, -31
    for name, x in (("lampo_destro", 2), ("lampo_sinistro", -12)):
        m.bone(name, (x + 5, y + 1, z), "body")
        m.box(name, name + "_acceso", (x, int(y), z - 2), (10, 3, 4), acceso)
    for name, x in (("lampo_destro", 2), ("lampo_sinistro", -12)):
        m.box("body", name + "_spento", (x, int(y), z - 2), (10, 3, 4), lambda *_: DARK_LAMP, -0.15)
    m.box("body", "barra", (-2, int(y), z - 2), (4, 3, 4), lambda *_: (226, 228, 230))
    steel = m.swatch((186, 190, 196))
    for s in (1, -1):  # the bars on the roof, and a box on them
        for za, zb in ((-18, 30),):
            asta(m, "body", "portapacchi", [(s * 11, 38.0, za), (s * 11, 40.0, za), (s * 11, 40.0, zb), (s * 11, 38.0, zb)], 0.5, steel, 5)
    m.box("body", "cassa_tetto", (-9, 39, 2), (18, 5, 24), lambda side, i, j, w, h: shade((176, 180, 184), 0.84 if j == 1 else 1.0))
    van.crew(UNIFORM, mate=dict(skin="#B88660", hair="#241C18", shirt=UNIFORM))
    van.wheels()
    return m


def fuoristrada_vvf(colour, k):
    """The pick-up of the woods with its small tank and its reel, the blue lamps on the roof."""
    return fuoristrada(colour, k, vvf=True)


def gommone(colour, k):
    """The rubber boat: two tubes that meet at the bow, a hull in a V under them, the console with its wheel and its little windscreen, the bow of the lamps, the engine behind."""
    m = Mesh(2608, 256, 256, 0.012)
    red, grey = hexc(colour), (92, 96, 104)
    m.bone("body", (0, 0, 0))
    zs = (-38, -30, -20, -8, 10, 38)
    keel = lambda z: -2.0 + 7.0 * max(0, (-z - 14) / 24) ** 1.8  # noqa: E731
    half = lambda z, y: 12.6 * (1 - max(0, (-z - 8) / 31) ** 2.4) * min(1, max(0, (y - keel(z)) / (7 - keel(z)))) ** 0.6  # noqa: E731
    scafo(m, "body", zs, half, keel, lambda z: 7.4 + 2.4 * max(0, (-z - 16) / 22) ** 1.4, lambda hand, z, y: shade(SNOW, 0.9 + 0.02 * y) if y > -0.4 else shade((60, 66, 74), 1.0), (0, 0.25, 0.6, 1))
    specchio_poppa(m, "body", "poppa", 38, lambda y: half(38, y), -2.0, 7.4, m.swatch(shade(SNOW, 0.86)), 5)
    # -- the two tubes: red, with a black strip and the rope one holds on to
    tube = m.region(24, 96, lambda i, j: (40, 41, 45) if 17 <= i <= 19 else (240, 240, 236) if j % 40 in (18, 19) else shade(red, 1.06 - 0.02 * abs(i - 6)))
    path = [(12.6, 9.0, 46), (12.8, 9.0, 40), (12.9, 9.0, 16), (12.6, 9.2, -8), (11.0, 9.9, -24), (7.6, 11.0, -34.6), (3.2, 11.9, -39.6), (0, 12.1, -40.2)]
    radii = [0.05, 4.4, 4.7, 4.7, 4.6, 4.5, 4.4, 4.4]
    stem = m.swatch(PLASTIC)
    tornio(m, "body", "parabordo_prua", (-1.3, 12.1, -40.2), (1, 0, 0), [(0, 4.5), (0.4, 4.9), (2.2, 4.9), (2.6, 4.5)], 12, stem)
    sbarra(m, "body", "dritto", (0, 3.6, -37.6), (0, 9.0, -39.0), 2.6, 1.6, m.swatch(SNOW), True, (0, 0, 1))
    for s in (1, -1):
        asta(m, "body", "tubolare", [(x * s, y, z) for x, y, z in path], radii, tube, 12, False)
        asta(m, "body", "sagola", [(s * 16.4, 12.6, 34), (s * 17.2, 10.8, 24), (s * 16.4, 12.6, 14), (s * 17.2, 10.9, 4), (s * 16.0, 12.9, -8), (s * 15.4, 11.8, -20)], 0.28, m.where.setdefault("cima", m.swatch((226, 220, 200))), 4, False)
        tag = m.where.setdefault("nome", m.region(caratteri.larga(NAME) + 4, 9, lambda i, j: SNOW if caratteri.punto(NAME, i - 2, j - 1) else red))
        x, a = s * 17.55, (-4.0, 30.0) if s < 0 else (30.0, -4.0)
        m.flat("body", "nome", [(x, 8.8, a[0]), (x, 8.8, a[1]), (x, 5.6, a[1]), (x, 5.6, a[0])], tag, towards=(s * 999, 9, 10))
    # -- inside: the floor, the seat across, the console
    iron, dark, steel = m.swatch((66, 70, 74)), m.swatch((40, 41, 45)), m.swatch((186, 190, 196))
    deck = m.region(26, 60, lambda i, j: shade(grey, 1.12 if (i + j) % 4 == 0 else 0.96))
    for a, b, wa, wb in ((-30, -8, 5.0, 10.6), (-8, 38, 10.6, 10.6)):
        m.quad("body", "pagliolo", [(wa, 6.4, a), (-wa, 6.4, a), (-wb, 6.4, b), (wb, 6.4, b)], [deck.at(0.5 - wa / 22, (a + 30) / 68), deck.at(0.5 + wa / 22, (a + 30) / 68), deck.at(0.5 + wb / 22, (b + 30) / 68), deck.at(0.5 - wb / 22, (b + 30) / 68)], towards=(0, 999, 0))
    white = m.region(12, 16, lambda i, j: shade(SNOW, 0.96 if 0 < i < 11 else 0.84))
    sagoma(m, "body", "consolle", [(-6, 6.4), (6, 6.4), (6, 17.0), (2.4, 21.6), (-4.4, 21.6)], 5.4, white, white)
    m.bone("vetri", (0, 21, -4), "body")
    pane = m.region(20, 12, lambda i, j: (150, 172, 180, 112) if 12 < i + j < 17 else (34, 46, 52, 104), 0)
    m.flat("vetri", "parabrezza", [(-5.6, 28.0, -1.0), (5.6, 28.0, -1.0), (5.6, 21.4, -4.6), (-5.6, 21.4, -4.6)], pane, towards=(0, 24, -999))
    asta(m, "body", "parabrezza_bordo", [(-5.6, 21.4, -4.6), (-5.6, 28.0, -1.0), (5.6, 28.0, -1.0), (5.6, 21.4, -4.6)], 0.36, steel, 5)
    wheel = m.region(20, 20, lambda i, j: (28, 28, 31) if 7.4 < math.hypot(i - 9.5, j - 9.5) < 10 or abs(i - 9.5) < 1 or abs(j - 9.5) < 1 and math.hypot(i - 9.5, j - 9.5) < 8 else None, 0)
    m.bone("timone", (0, 19.6, 5.4), "body")
    for way in (1, -1):
        m.flat("timone", "timone", [(-3.2 * way, 22.0, 4.0 + way * 0.05), (3.2 * way, 22.0, 4.0 + way * 0.05), (3.2 * way, 17.2, 7.6 + way * 0.05), (-3.2 * way, 17.2, 7.6 + way * 0.05)], wheel, towards=(0, 30, 999 * way))
    fabric = m.region(12, 12, lambda i, j: shade((58, 62, 74), 0.8 if i in (0, 11) else 1.0))
    cuscino(m, "body", "sedile", 0, 6.0, 6.4, 13.2, 12, 20, fabric, dark)
    cuscino(m, "body", "schienale", 0, 5.8, 12.8, 20.6, 19, 21, fabric, dark, 0.8)
    # -- the bow behind with the blue lamps
    asta(m, "body", "arco", [(11.4, 9.0, 30), (11.0, 28.0, 32.4), (8.8, 31.4, 32.8), (-8.8, 31.4, 32.8), (-11.0, 28.0, 32.4), (-11.4, 9.0, 30)], 0.9, steel, 7)
    for name, x in (("lampo_destro", 1), ("lampo_sinistro", -7)):
        m.bone(name, (x + 3, 33, 33), "body")
        m.box(name, name + "_acceso", (x, 32, 31), (6, 3, 4), acceso)
        m.box("body", name + "_spento", (x, 32, 31), (6, 3, 4), lambda *_: DARK_LAMP, -0.15)
    ring = m.region(20, 4, lambda i, j: (232, 104, 34) if i % 10 < 6 else SNOW)
    tornio(m, "body", "salvagente", (0, 24.0, 33.4), (0, 0, 1), [(0, 2.6), (0.9, 3.6), (0, 4.7), (-0.9, 3.6), (0, 2.6)], 12, ring)
    # -- the engine, that turns with the wheel
    m.bone("motore", (0, 12, 40), "body")
    cowl = m.region(14, 14, lambda i, j: shade((58, 62, 70), 1.2 if j < 2 else 1.0) if j != 6 else (206, 44, 36))
    tornio(m, "motore", "motore", (0, 11.6, 43.4), (0, 1, 0), [(0, 3.4), (1.0, 4.4), (6.4, 4.2), (8.4, 3.0)], 10, cowl, (None, dark))
    sbarra(m, "motore", "gambo", (0, 12, 43.4), (0, -3.0, 44.0), 1.8, 4.4, dark, True, (0, 0, 1))
    sbarra(m, "motore", "staffa", (0, 10.4, 38), (0, 10.4, 42), 5.0, 3.0, iron)
    tornio(m, "motore", "piede", (0, -2.8, 41.6), (0, 0, 1), [(0, 0.6), (1.4, 1.5), (5.4, 1.3), (6.0, 0.7)], 8, dark, (dark, dark))
    m.bone("elica", (0, -2.8, 48), "motore")
    blade = m.swatch((188, 160, 70))
    for q in range(3):
        t = 2 * math.pi * q / 3
        a, b = (math.cos(t), math.sin(t)), (math.cos(t + 0.7), math.sin(t + 0.7))
        m.quad("elica", "elica", [(0, -2.8, 47.4), (a[0] * 3.2, -2.8 + a[1] * 3.2, 47.2), ((a[0] + b[0]) * 2.0, -2.8 + (a[1] + b[1]) * 2.0, 48.2), (b[0] * 2.6, -2.8 + b[1] * 2.6, 48.6)], [blade.middle()] * 4, towards=(0, -2.8, 999))
    # -- two of the unit, with their life jackets: one at the wheel, one before with the rope
    vest = "#E8682A"
    persona(m, "pilota", (0, 13.4, 14.6), ((3.0, 20.0, 5.6), (-3.0, 20.0, 5.6)), elbows=0.25, shirt=vest)
    m.bone("soccorritore", (0, 6.4, -16), "body")
    in_divisa(m, "soccorritore", 0, 6.4, -15.0, hexc(vest))
    return m
