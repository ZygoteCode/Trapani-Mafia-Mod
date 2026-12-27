"""
The vans made of free faces (phase 15 [NC3-201, NC3-213]): one nose with its cab for all of them, and behind it the box of the removals or the panels of the couriers. See gen_mezzi.
"""
import math

import caratteri
from entita_bb import hexc, mix, plain, shade
from mesh_bb import Mesh
from mezzi_comuni import (AMBER, BLACK, CHROME, CREAM, INSIDE, NIENTE, PANE, PLASTIC, SHINE, WHITE, Guscio, asta, cuscino, fanale, grips, left, lettera, persona, plancia, posteriore, right, road_wheel, sbarra, smooth, specchio,
                          targa, tornio, volante)

CARDBOARD = [hexc("#B98A55"), hexc("#A97B4A"), hexc("#C49A66")]


class Furgone:
    """
    A van: a short nose, the windscreen that leans, two doors, and a body as long as one wants. below(hand, z, y), above(hand, z, y) add to the paint of the sides, face(a, y) to that of the front, behind(a, y, up) draws the
    back: a colour, NIENTE for nothing there, None for the plain paint. rear is where the body ends, roof how high it is.
    """
    BELT, WALL, A, B = 18.6, -27.0, -44.0, -28.4  # the height the windows begin at, the back of the cab, the edges of the doors

    def __init__(self, m, coat, rear=35.4, roof=37.2, half=16.6, axles=(-40, 24), below=None, above=None, face=None, behind=None, low=6.4, r=5.4, panel=True, d=3, hole=None, grille=9.0):
        self.m, self.c, self.r, self.axles, self.roof_, self.half, self.rear, self.low = m, coat, r, axles, roof, half, rear, low
        self.dark, self.rubber, self.chrome, self.under, self.card = m.swatch(BLACK), m.swatch(PLASTIC), m.swatch(CHROME), m.swatch((34, 34, 37)), m.swatch(INSIDE)
        seam, belt, w = shade(coat, 0.66), self.BELT, half
        nose = [(0, -54.6), (w * 0.42, -54.4), (w * 0.7, -53.7), (w * 0.86, -52.3), (w - 0.8, -49.8)]
        end = rear if panel else self.WALL
        tail = [(w, end - 2.6), (w - 0.7, end - 0.9), (w - 2.4, end), (0, end + 0.2)] if panel else [(w, end - 0.4), (w - 0.6, end), (0, end)]
        top = lambda z: 14.2 + 4.4 * smooth((z + 55) / 11) if z < -44.4 else belt  # noqa: E731
        low_lean = lambda y: 0.9 * ((low + 4 - y) / 4) ** 2 if y < low + 4 else 0.0  # noqa: E731
        width = lambda z: w - 0.55 * max(0, (-44 - z) / 6) ** 1.4  # noqa: E731
        self.lower = Guscio(m, nose, tail, width, low, top, low_lean, axles=[a for a in axles if a < end], wheel=r, reach=r + 1.3, stops=(self.A, self.B, -20, -6, 8), over=8, depth=5.0)
        rows = smooth
        self.lean = 1.5

        def edges(z, y):
            for a in (self.A, self.B):
                if abs(z - a) < 0.28 and y > low + 1.4:
                    return True
            return self.A < z < self.B and abs(y - low - 1.4) < 0.28 and self.lower.bottom(z) <= low + 0.01

        def flank(hand, z, y):
            if hole and hole(hand, z, y):
                return NIENTE
            if y < low + 2.2:
                return shade(PLASTIC, 0.95)
            if edges(z, y):
                return seam
            if self.B - 4.2 < z < self.B - 1.4 and 15.6 < y < 16.7:
                return shade(PLASTIC, 1.3 if y > 16.1 else 0.8)
            more = below(hand, z, y) if below else None
            return more if more is not None else shade(coat, 1.05 - 0.008 * (belt - y))

        def front(a, y):
            x = abs(a)
            if x < grille and 9.8 < y < 13.2:
                return shade(PLASTIC, 1.3) if x > grille - 0.5 or y > 12.7 or y < 10.3 else BLACK if int(y * 2) % 2 else shade(PLASTIC, 1.0)
            if y < low + 2.2:
                return shade(PLASTIC, 0.95)
            more = face(a, y) if face else None
            return more if more is not None else shade(coat, 1.03)
        back = (lambda a, y: behind(a, y, False)) if behind else (lambda a, y: shade(coat, 0.95))
        self.lower.walls(flank, front, back, (0, 0.14, 0.4, 0.7, 1))
        self.lower.cofano(m.region(56, 22, lambda i, j: seam if abs(abs(i - 27.5) - 21) < 0.6 else BLACK if j < 3 and 8 < i < 47 else shade(coat, 1.07 - 0.002 * j)), self.A, 0.9)
        self.lower.arches(self.under, self.rubber, 0.8)
        # -- the upper part: the windscreen leans back, the sides come in towards the roof
        height = roof - belt
        rake = lambda y: 9.4 * ((y - belt) / height) ** 1.08  # noqa: E731
        lean = lambda y: self.lean * ((y - belt) / height) ** 1.9  # noqa: E731
        front_plan = [(0, -47.2), (w * 0.5, -46.9), (w * 0.8, -46.0), (w * 0.94, -44.9), (w - 0.1, -43.2)]
        self.upper = Guscio(m, front_plan, tail, lambda z: w, belt, roof, lean, rake, axles=(), stops=(self.B, -20, -6, 8) if panel else (self.B,), over=13, d=d)
        e = roof - 3.0

        def glazed(z, y):
            return self.A + 1.7 < z < self.B - 1.5 and belt + 1.0 < y < e - 1.2

        def side(hand, z, y):
            if hole and hole(hand, z, y):
                return NIENTE
            if glazed(z, y):
                return None
            if self.A + 0.9 < z < self.B - 0.7 and belt + 0.3 < y < e - 0.4:
                return BLACK
            if (abs(z - self.A) < 0.28 or abs(z - self.B) < 0.28) and y < e + 1 or self.A < z < self.B and abs(y - e - 0.9) < 0.28:
                return seam
            more = above(hand, z, y) if above and z > self.B else None
            return more if more is not None else shade(coat, 1.05 + 0.002 * (y - belt))

        def screen(a, y):
            x, k = abs(a), 0.05 * (y - belt)
            if belt + 1.2 < y < e + 0.4 and x < w - 1.9 - k:
                return None
            return BLACK if belt - 1 < y < e + 1.2 and x < w - 0.8 - k else shade(coat, 1.03)
        self.upper.walls(side, screen, (lambda a, y: behind(a, y, True)) if behind else (lambda a, y: shade(coat, 0.96)), (0, 0.2, 0.42, 0.64, 0.82, 0.93, 1))
        self.upper.roof(m.region(60, 90, lambda i, j: shade(coat, 0.95) if i % 9 == 0 and 8 < i < 52 and 6 < j < 84 else shade(coat, 1.1)), ((0.95, 0.75, 0.8), (0.72, 1.2, 2.2), (0, 1.5, 3.0)))
        m.bone("vetri", (0, belt, -44), "body")
        pane = m.region(48, 26, lambda i, j: SHINE if 40 < i * 1.2 + j < 47 else PANE, 0)
        self.upper.panes("vetri", self.A + 0.6, self.B - 0.6, belt + 0.4, e - 0.6, pane)
        self.upper.screen("vetri", w - 1.2, belt + 0.6, e + 0.8, pane, off=-0.4, cuts=4)
        self.e, self.glazed = e, glazed
        self.inside()
        self.lamps(panel)

    def inside(self):
        """The cab from within: the lining of the doors, the floor, the wall behind, the dashboard, three seats, the wheel."""
        m, w, belt = self.m, self.half, self.BELT
        self.upper.lining(lambda z, y: None if self.glazed(z, y) else INSIDE, belt, self.e + 1, -0.8, self.A - 0.4, self.WALL, levels=(0, 0.5, 1))
        for s in (1, -1):
            m.quad("body", "pannello", [(s * (w - 1.1), belt, self.A), (s * (w - 1.1), belt, self.WALL), (s * (w - 1.1), 8, self.WALL), (s * (w - 1.1), 8, self.A)], [self.card.middle()] * 4, towards=(0, 14, -36))
        self.lower.floor(self.low + 0.1, self.under, False, w - 1.4, -53, (self.rear if self.lower.z1 > -20 else self.WALL) - 0.6)
        self.lower.floor(8.2, self.rubber, True, w - 1.4, -48, self.WALL)
        m.quad("body", "cielo", [(w - 4, self.e + 1.4, -34.4), (4 - w, self.e + 1.4, -34.4), (4 - w, self.e + 1.4, self.WALL), (w - 4, self.e + 1.4, self.WALL)], [m.swatch(CREAM).middle()] * 4, towards=(0, 0, -34))
        wall = m.region(30, 28, lambda i, j: shade(INSIDE, 0.8 if i % 10 == 0 else 1.0))
        m.flat("body", "paratia", [(w - 1.2, self.roof_ - 1.4, self.WALL + 0.2), (1.2 - w, self.roof_ - 1.4, self.WALL + 0.2), (1.2 - w, 8.2, self.WALL + 0.2), (w - 1.2, 8.2, self.WALL + 0.2)], wall, towards=(0, 20, -99))
        plancia(m, "body", w - 1.8, ((belt - 0.2, -46.2), (belt + 1.4, -42.4), (belt - 1.6, -40.8), (belt - 6.6, -42.6)), (self.rubber, self.rubber, self.card))
        self.wheel_at = (-7.6, belt - 0.2, -39.4)
        volante(m, self.wheel_at, 3.6, "body", -40)
        cloth = (62, 70, 84)
        fabric, edge = m.region(18, 18, lambda i, j: shade(cloth, 0.8 if i in (0, 17) else 1.12 if i % 4 == 1 else 1.0)), m.swatch(shade(cloth, 0.86))
        for name, x, half in (("guida", -7.6, 4.6), ("panca", 5.6, 7.6)):
            cuscino(m, "body", "sedile_" + name, x, half, 8.4, 12.4, -37.4, -29.6, fabric, edge)
            cuscino(m, "body", "schienale_" + name, x, half - 0.1, 12.0, 24.2, -30.6, -28.4, fabric, edge, 0.9)
        for x in (-7.6, 2.6, 9.4):
            cuscino(m, "body", "poggiatesta", x, 2.3, 24.4, 27.4, -29.4, -28.0, fabric, edge, 0.2)

    def lamps(self, panel):
        m, low, body = self.m, self.lower, self.lower
        amber = m.region(6, 8, lambda i, j: AMBER if 0 < j < 7 and 0 < i < 5 else shade(AMBER, 0.75), 0)
        s = body.plan.at
        body.patch("faro", s[1] + 3.0, s[4] - 1.4, 9.8, 14.4, fanale(m, "faro", 24, 16), 0.45, 4, self.chrome)
        body.patch("freccia", s[4] - 1.0, s[4] + 1.6, 10.2, 14.2, amber, 0.4, 2, self.rubber)
        plastic = m.region(8, 12, lambda i, j: shade(PLASTIC, 1.2 if j == 0 else 0.8 if j > 9 else 1.0))
        body.bumper(0, body.plan.along(-47.2), ((9.2, 0.1), (8.8, 1.3), (5.4, 1.3), (4.2, 0.2)), self.rubber, 8, picture=plastic)
        targa(m, "body", 0, 7.2, -56.1, -1, 10, 2.1)
        for name, x in (("destro", 1), ("sinistro", -1)):
            specchio(m, "body", "specchio_" + name, (x * 19.4, 23.0, -43.6), (3.4, 6.2), (x * 16.0, 20.4, -43.0), self.rubber)
        for x, long_ in ((-10.5, 9.4), (0.4, 9.4)):
            z = lambda y: self.upper.skin(0, y, 0.45)[2]  # noqa: E731
            asta(m, "body", "tergi", [(x, self.BELT + 0.9, z(self.BELT + 0.9) + 0.0), (x + long_, self.BELT + 3.0, z(self.BELT + 3.0))], [0.24, 0.16], self.dark, 4)
        if panel:
            whole = s[-1]
            body.bumper(body.plan.along(self.rear - 4.4), whole, ((9.0, 0.1), (8.6, 1.4), (5.6, 1.4), (4.4, 0.2)), self.rubber, 6, picture=plastic)
            targa(m, "body", 0, 11.2, self.rear + 0.55, 1, 10, 2.1)
            body.patch("stop", s[-1] - 17.6, s[-1] - 14.8, 10.4, 18.2, posteriore(m, "stop", 6, 16), 0.4, 2, self.rubber)

    def crew(self, shirt, skin="#CFA078", hair="#3A2A20", mate=None, **more):
        persona(self.m, "driver", (-7.6, 12.0, -34.0), grips(self.wheel_at, 3.6, -40), elbows=0.15, skin=skin, hair=hair, shirt=shirt, **more)
        if mate:
            persona(self.m, "compagno", (8.6, 12.0, -34.0), ((10.6, 14.0, -40.4), (6.6, 14.0, -40.4)), elbows=0.15, **mate)

    def wheels(self):
        for n, a in enumerate(self.axles):
            for s, hand in (("l", -1), ("r", 1)):
                road_wheel(self.m, "wheel_%s%s" % ("fr"[min(n, 1)], s), (hand * (self.half - 2.2), self.r, a), self.r, 4.4)


# ---------------------------------------------------------------- the van of the couriers

DITTE = (("PONENTE", "SPEDIZIONI", "#E07A1F"), ("GRECALE", "CORRIERE", "#2E8B57"), ("LEVANTE", "PACCHI", "#C0392B"), ("FORNITURE", "ALIMENTARI", "#8A5A2B"))


def pacco(m, bone, name, at, size, k, tape=(214, 196, 150)):
    """A parcel: cardboard with its tape and a label."""
    c = CARDBOARD[k % 3]
    m.box(bone, name, at, size, lambda side, i, j, w, h: shade(tape, 0.96) if side in ("up", "front", "back") and i == w // 2 else (238, 236, 228) if side in ("right", "left") and 0 < i < 3 and 0 < j < 3 else shade(c, 0.82 if i in (0, w - 1) else 1.0))


def furgone_corriere(colour, k):
    """The van of the couriers: white, with the wave and the name of one of the invented firms down both sides, no telephone number; the side door that slides back along its rail, and behind it the shelves of parcels."""
    m = Mesh(2631, 512, 512, 0.012)
    name, word, ink = DITTE[k]
    white, ink = (240, 240, 236), hexc(ink)
    m.bone("body", (0, 0, 0))
    door = (-25.6, -11.6)
    big = 1.0 if len(name) <= 7 else 1.5
    middle = 12.4

    def swoosh(z):
        """The upper edge of the colour, that climbs towards the back."""
        return 13.4 + 4.6 * smooth((z + 20) / 58)
    hole = lambda hand, z, y: hand > 0 and door[0] + 0.5 < z < door[1] - 0.5 and 8.6 < y < 35.0  # noqa: E731

    def below(hand, z, y):
        s = swoosh(z)
        return ink if s - 3.4 < y < s else mix(ink, white, 0.55) if s <= y < s + 1.0 else None

    def above(hand, z, y):
        if lettera(name, z, y, middle - caratteri.larga(name) / big / 2, 32.0 if big == 1 else 30.6, hand, big):
            return ink
        if lettera(word, z, y, middle - caratteri.larga(word) / 3, 23.6, hand, 1.5):
            return shade(ink, 0.7)
        s = swoosh(z)
        return ink if s - 3.4 < y < s else mix(ink, white, 0.55) if s <= y < s + 1.0 else shade(white, 0.86) if hand < 0 and abs(z - 6) < 0 else None

    def behind(a, y, up):
        x = abs(a)
        if up and 21 < y < 32 and 2.2 < x < 12.4:
            return (44, 54, 62) if (x + y) % 9 > 1.4 else (92, 108, 118)  # the glass of the doors behind, dark
        if up and 20.2 < y < 32.8 and 1.4 < x < 13.2:
            return BLACK
        if x < 0.28 or x > 14.4 and x < 14.9:
            return shade(white, 0.68)
        if not up and 1.2 < x < 4.4 and 15.6 < y < 16.8:
            return PLASTIC
        return shade(PLASTIC, 0.95) if y < 8.6 else shade(white, 0.98)
    van = Furgone(m, white, below=below, above=above, behind=behind, hole=hole, face=lambda a, y: ink if 14.6 < y < 15.8 else None)
    # -- the load room: its walls, its floor, the shelves with the parcels on the other side
    z0, z1, w = van.WALL + 0.4, 34.0, 15.4
    ribs = m.region(60, 28, lambda i, j: shade((176, 178, 180), 0.8 if i % 10 == 0 else 1.0))
    boards, arch = m.region(30, 60, lambda i, j: shade((122, 104, 80), 0.9 if j % 12 == 0 else 1.0)), 16.8  # from here on the wheels are under it: a step
    for s, a in ((-1, z0), (1, door[1])):
        m.flat("body", "vano", [(s * w, 36, a), (s * w, 36, arch), (s * w, 8.4, arch), (s * w, 8.4, a)], ribs, towards=(0, 20, 4))
        m.flat("body", "vano", [(s * w, 36, arch), (s * w, 36, z1), (s * w, 12.6, z1), (s * w, 12.6, arch)], ribs, towards=(0, 20, 4))
    m.flat("body", "vano", [(-w, 8.6, z0), (w, 8.6, z0), (w, 8.6, arch), (-w, 8.6, arch)], boards, towards=(0, 99, 4))
    m.flat("body", "vano", [(-w, 12.6, arch), (w, 12.6, arch), (w, 12.6, z1), (-w, 12.6, z1)], boards, towards=(0, 99, 4))
    m.quad("body", "vano", [(-w, 12.6, arch), (w, 12.6, arch), (w, 8.6, arch), (-w, 8.6, arch)], [boards.middle()] * 4, towards=(0, 10, -99))
    for way, z in ((99, z0), (-99, z1)):
        m.flat("body", "vano", [(-w, 36, z), (w, 36, z), (w, 8.4, z), (-w, 8.4, z)], van.card, towards=(0, 20, way))
    steel = m.region(20, 4, lambda i, j: shade((150, 152, 156), 1.05 if j < 2 else 0.8))
    for y in (17.0, 25.6):
        for q, way in ((0.0, 99), (-0.5, -99)):
            m.flat("body", "scaffale", [(-w, y + q, z0 + 1), (-5.4, y + q, z0 + 1), (-5.4, y + q, 20), (-w, y + q, 20)], steel, towards=(-9, y + way, 0))
        m.quad("body", "scaffale", [(-5.4, y, z0 + 1), (-5.4, y, 20), (-5.4, y - 0.9, 20), (-5.4, y - 0.9, z0 + 1)], [steel.middle()] * 4, towards=(99, y, 0))
    spots = [(-14, 8.7, -25, (7, 7, 6)), (-13, 8.7, -18, (6, 5, 7)), (-14, 8.7, -9, (8, 6, 6)), (-13, 17.1, -25, (5, 5, 5)), (-14, 17.1, -19, (7, 7, 7)), (-12, 17.1, -10, (5, 4, 6)), (-14, 25.7, -25, (7, 5, 8)), (-13, 25.7, -15, (6, 6, 5)), (2, 8.7, -7, (7, 8, 7)), (3, 16.7, -6, (5, 4, 5))]
    for n, (x, y, z, size) in enumerate(spots):
        pacco(m, "body", "pacco_%d" % n, (x, y, z), size, n)
    # -- the door on its rail
    m.bone("porta_lato", (17, 8, -26), "body")
    ys = (35.4, 31, 25, 18.6, 12, 8.4)
    at = lambda z, y, off: (van.upper if y >= 18.6 else van.lower).skin((van.upper if y >= 18.6 else van.lower).plan.along(z), y, off)  # noqa: E731

    def leaf(i, j):
        z, y = door[0] + (i + 0.5) / 3, 35.4 - (j + 0.5) / 3
        if i in (0, 41) or j in (0, 80):
            return shade(white, 0.7)
        if 0.8 < z - door[0] < 1.8 and 16.4 < y < 19.6:
            return PLASTIC
        return (above(1, z, y) if y > 18.6 else below(1, z, y)) or shade(white, 1.04)
    skin, bare = m.region(42, 81, leaf), m.region(14, 27, lambda i, j: shade((166, 168, 172), 0.84 if j % 9 == 0 or i in (0, 13) else 1.0))
    for off, region, way in ((0.3, skin, 999), (-0.4, bare, -999)):
        m.grid("porta_lato", "anta_lato", [[at(z, y, off) for z in door] for y in ys], lambda p, r, c, region=region: region.at(c, (35.4 - p[1]) / 27), towards=(way, 20, -18))
    for a, b in (((door[0], 0), (door[0], 1)), ((door[1], 0), (door[1], 1))):
        m.grid("porta_lato", "anta_bordo", [[at(a[0], y, 0.3) for y in ys], [at(a[0], y, -0.4) for y in ys]], lambda *_: van.rubber.middle(), towards=(16, 20, 99 if a[0] > -20 else -99))
    sbarra(m, "body", "rotaia", (17.0, 19.4, door[1]), (17.0, 19.4, 8.0), 0.5, 0.9, van.rubber)
    van.crew(["#E07A1F", "#2E8B57", "#C0392B", "#E8E4DA"][k], cap=["#E07A1F", "#2E8B57", "#C0392B", "#8A5A2B"][k])
    van.wheels()
    return m


# ---------------------------------------------------------------- the van of the removals

CASSONE = (-25.4, 46.0, 8.6, 42.0, 17.0)  # the box behind: from, to, floor, top, half its width


def _cassonato(seed, white, below, face, flank, load, leaf, crew, floor=(128, 106, 78)):
    """A van with a tall box behind and two doors at its end: flank(hand, z, y) paints the sides, leaf(i, j) the doors, load(m, van) puts in it what it carries."""
    m = Mesh(seed, 512, 512, 0.012)
    m.bone("body", (0, 0, 0))
    van = Furgone(m, white, axles=(-40, 32), roof=35.4, panel=False, d=2, below=below, face=face)
    z0, z1, y0, y1, w = CASSONE
    # -- the frame, the box: the sides with the words, bevelled above, and open behind
    iron = m.region(6, 40, lambda i, j: shade((40, 41, 45), 0.8 if j % 10 == 0 else 1.1 if i in (0, 5) else 1.0))
    for s in (1, -1):
        sbarra(m, "body", "telaio", (s * 7, 7.0, -30), (s * 7, 7.0, 45), 2.0, 3.0, iron)
        for a, b in ((-24, 24.6), (39.4, 45.4)):
            sbarra(m, "body", "minigonna", (s * 16.2, 6.6, a), (s * 16.2, 6.6, b), 0.7, 3.4, van.rubber)
    tornio(m, "body", "assale", (-13, 5.4, 32), (1, 0, 0), [(0, 1.0), (10, 1.2), (11, 2.2), (15, 2.2), (16, 1.2), (26, 1.0)], 8, van.dark)
    cut, dark = 1.4, m.swatch((96, 92, 86))
    for hand in (1, -1):
        region = m.region(143, 67, lambda i, j, hand=hand: flank(hand, z0 + (i + 0.5) / 2, y1 - (j + 0.5) / 2))
        m.quad("body", "cassone", [(hand * w, y1 - cut, z0), (hand * w, y1 - cut, z1), (hand * w, y0, z1), (hand * w, y0, z0)], [region.at(0, cut / 33.4), region.at(1, cut / 33.4), region.at(1, 1), region.at(0, 1)], towards=(hand * 999, 20, 10))
        m.quad("body", "cassone", [(hand * w, y1 - cut, z0), (hand * w, y1 - cut, z1), (hand * (w - cut), y1, z1), (hand * (w - cut), y1, z0)], [m.where.setdefault("bianco", m.swatch(shade(white, 0.95))).middle()] * 4, inside=(0, y0, 10))
        wall = m.where.setdefault("dentro", m.region(72, 32, lambda i, j: shade((132, 126, 116), 0.78 if i % 12 == 0 or j in (10, 20) else 1.0)))
        m.flat("body", "cassone_dentro", [(hand * (w - 0.8), y1 - 1, z0 + 0.8), (hand * (w - 0.8), y1 - 1, z1), (hand * (w - 0.8), y0 + 0.8, z1), (hand * (w - 0.8), y0 + 0.8, z0 + 0.8)], wall, towards=(0, 20, 10))
        m.quad("body", "cassone_bordo", [(hand * w, y1 - cut, z1), (hand * (w - 1.6), y1 - cut, z1), (hand * (w - 1.6), y0, z1), (hand * w, y0, z1)], [m.where["bianco"].middle()] * 4, towards=(0, 20, 999))
    lid = m.region(34, 72, lambda i, j: shade(white, 0.92 if j % 12 == 0 else 1.06))
    m.flat("body", "cassone_sopra", [(cut - w, y1, z0), (w - cut, y1, z0), (w - cut, y1, z1), (cut - w, y1, z1)], lid, towards=(0, 999, 10))
    m.quad("body", "cassone_sotto", [(-w, y0, z0), (w, y0, z0), (w, y0, z1), (-w, y0, z1)], [dark.middle()] * 4, towards=(0, -999, 10))
    m.quad("body", "cassone_davanti", [(-w, y0, z0), (w, y0, z0), (w, y1 - cut, z0), (-w, y1 - cut, z0)], [m.where["bianco"].middle()] * 4, towards=(0, 20, -999))
    m.quad("body", "cassone_davanti", [(-w, y1 - cut, z0), (w, y1 - cut, z0), (w - cut, y1, z0), (cut - w, y1, z0)], [m.where["bianco"].middle()] * 4, towards=(0, 20, -999))
    m.quad("body", "cassone_bordo", [(-w, y1 - cut, z1), (w, y1 - cut, z1), (w - cut, y1, z1), (cut - w, y1, z1)], [m.where["bianco"].middle()] * 4, towards=(0, 20, 999))
    m.quad("body", "cassone_bordo", [(-w, y1 - cut, z1), (w, y1 - cut, z1), (w - 1.6, y1 - 2.6, z1), (1.6 - w, y1 - 2.6, z1)], [m.where["bianco"].middle()] * 4, towards=(0, 20, 999))
    m.flat("body", "cassone_dentro", [(1 - w, y0 + 0.8, z0 + 0.8), (w - 1, y0 + 0.8, z0 + 0.8), (w - 1, y0 + 0.8, z1), (1 - w, y0 + 0.8, z1)], m.region(32, 72, lambda i, j: shade(floor, 0.84 if i % 8 == 0 else 1.0)), towards=(0, 99, 10))
    m.quad("body", "cassone_dentro", [(1 - w, y1 - 1, z0 + 0.8), (w - 1, y1 - 1, z0 + 0.8), (w - 1, y1 - 1, z1), (1 - w, y1 - 1, z1)], [dark.middle()] * 4, towards=(0, 0, 10))
    m.quad("body", "cassone_dentro", [(1 - w, y0, z0 + 0.8), (w - 1, y0, z0 + 0.8), (w - 1, y1 - 1, z0 + 0.8), (1 - w, y1 - 1, z0 + 0.8)], [dark.middle()] * 4, towards=(0, 20, 99))
    # a small spoiler over the cab
    m.quad("body", "spoiler", [(-13, 36.6, -36), (13, 36.6, -36), (14, y1 - 0.6, z0), (-14, y1 - 0.6, z0)], [m.where["bianco"].middle()] * 4, towards=(0, 99, -60))
    for s in (1, -1):
        m.quad("body", "spoiler", [(s * 13, 36.6, -36), (s * 14, y1 - 0.6, z0), (s * 14, 36.6, z0)], [m.where["bianco"].middle()] * 3, towards=(s * 99, 38, -30))
    load(m, van)
    # -- the doors behind, hinged at the corners of the box
    outside, bare = m.region(30, 65, leaf), m.region(15, 32, lambda i, j: shade((150, 152, 156), 0.84 if j % 8 == 0 or i in (0, 14) else 1.0))
    for name, s in (("porta_dx", 1), ("porta_sx", -1)):
        m.bone(name, (s * 15, 8, 46.5), "body")
        a, b = s * 15.4, s * 0.06
        m.flat(name, "anta", [(a, 40.6, 47.0), (b, 40.6, 47.0), (b, 8.4, 47.0), (a, 8.4, 47.0)], outside, towards=(0, 20, 999))
        m.flat(name, "anta", [(a, 40.6, 46.2), (b, 40.6, 46.2), (b, 8.4, 46.2), (a, 8.4, 46.2)], bare, towards=(0, 20, -999))
        for x in (a, b):
            m.quad(name, "anta", [(x, 40.6, 47.0), (x, 40.6, 46.2), (x, 8.4, 46.2), (x, 8.4, 47.0)], [m.where["bianco"].middle()] * 4, inside=((a + b) / 2, 20, 46.6))
        for y, up in ((40.6, 999), (8.4, -999)):
            m.quad(name, "anta", [(a, y, 47.0), (b, y, 47.0), (b, y, 46.2), (a, y, 46.2)], [m.where["bianco"].middle()] * 4, towards=(0, up, 46.6))
    lamps = posteriore(m, "stop", 7, 12)
    sbarra(m, "body", "paraurti_dietro", (-15.6, 5.2, 46.6), (15.6, 5.2, 46.6), 2.6, 2.4, van.rubber)
    for s in (1, -1):
        m.flat("body", "fanale", [(s * 17.0, 15.0, 46.15), (s * 15.45, 15.0, 46.15), (s * 15.45, 9.2, 46.15), (s * 17.0, 9.2, 46.15)], lamps, towards=(0, 12, 999))
    targa(m, "body", 0, 5.2, 48.0, 1, 10, 2.0)
    van.crew(**crew)
    van.wheels()
    return m


def furgone_traslochi(colour, k):
    """The van of the removals: the cab, and behind it the tall box with «TRASLOCHI» on both sides; the two doors behind open wide, and in the box there is the load: boxes, a mattress in its plastic, a carpet, a chair, a lamp."""
    white, blue, inkc = (238, 238, 233), hexc("#2A5CA4"), hexc("#1F3E78")
    z0, z1, y0, y1, w = CASSONE

    def flank(hand, z, y):
        if lettera("TRASLOCHI", z, y, 10.3 - caratteri.larga("TRASLOCHI") / 2, 36.4, hand, 1):
            return inkc
        if lettera("DA CASA A CASA", z, y, 10.3 - caratteri.larga("DA CASA A CASA") / 4, 23.6, hand, 2):
            return blue
        if 25.2 < y < 27.4:
            return blue
        return shade(white, 0.88) if (z - z0) % 14.3 < 0.5 else shade(white, 0.8) if y > y1 - 1.6 or y < y0 + 0.8 else shade(white, 1.03)

    def load(m, van):
        for n, (x, y, z, size) in enumerate(((-15, 9.5, 22, (11, 9, 9)), (-14, 18.5, 23, (8, 7, 8)), (-15, 9.5, 32, (8, 7, 8)), (-15, 9.5, 8, (13, 10, 12)), (-14, 19.5, 9, (10, 8, 9)), (-13, 27.5, 10, (7, 6, 7)), (-3, 9.5, 14, (9, 8, 8)), (-15, 9.5, -14, (14, 12, 14)), (0, 9.5, -12, (12, 14, 12)), (1, 17.5, 15, (7, 6, 6)))):
            pacco(m, "body", "scatola_%d" % n, (x, y, z), size, n)
        wrap = m.region(36, 30, lambda i, j: shade((206, 214, 220), 1.1 if (i + j) % 8 == 0 else 0.9 if (i - j) % 8 == 0 else 1.0))
        edge = m.swatch((190, 198, 206))
        x0, x1 = 11.2, 15.6
        m.flat("body", "materasso", [(x0, 38, 2), (x0, 38, 38), (x0, 9.6, 38), (x0, 9.6, 2)], wrap, towards=(-99, 20, 20))
        for four, way in (([(x0, 38, 38), (x1, 38, 38), (x1, 9.6, 38), (x0, 9.6, 38)], (13, 20, 999)), ([(x0, 38, 2), (x1, 38, 2), (x1, 38, 38), (x0, 38, 38)], (13, 999, 20)), ([(x0, 38, 2), (x1, 38, 2), (x1, 9.6, 2), (x0, 9.6, 2)], (13, 20, -999))):
            m.quad("body", "materasso", four, [edge.middle()] * 4, towards=way)
        rug = m.region(24, 12, lambda i, j: (150, 52, 46) if (j // 2) % 3 else (214, 186, 120))
        curl = m.region(12, 12, lambda i, j: (150, 52, 46) if int(math.hypot(i - 5.5, j - 5.5)) % 2 else (196, 170, 130))
        tornio(m, "body", "tappeto", (8.0, 10.0, 34), (0, 1, 0.02), [(0, 2.4), (25, 2.4)], 10, rug, (curl, curl))
        wood, seat = m.swatch((134, 92, 54)), m.region(9, 9, lambda i, j: shade((196, 160, 96), 0.8 if (i + j) % 2 else 1.0))
        for x, z in ((-3.4, 30), (4.0, 30), (-3.4, 38), (4.0, 38)):  # a chair with its seat of straw
            asta(m, "body", "sedia", [(x, 9.4, z), (x, 26.4 if z < 34 else 17.4, z - (1.6 if z < 34 else 0))], 0.5, wood, 4)
        m.box("body", "sedia_piano", (-4, 16.8, 29.6), (9, 1, 9), lambda side, i, j, w_, h: shade((196, 160, 96), 0.8 if (i + j) % 2 else 1.0) if side == "up" else (134, 92, 54))
        for y in (20.6, 23.6, 25.8):
            asta(m, "body", "sedia", [(-3.4, y, 29.0), (4.0, y, 29.0)], 0.45, wood, 4)

    def leaf(i, j):
        if i in (0, 29) or j in (0, 64):
            return shade(white, 0.72)
        if i in (24, 25) or 23 < i < 28 and 38 < j < 42:
            return (112, 116, 120)
        return (206, 44, 36) if 56 < j < 60 and (i // 5) % 2 else shade(white, 0.9) if j in (20, 21, 44, 45) else shade(white, 1.03)
    return _cassonato(2632, white, lambda hand, z, y: blue if 12.6 < y < 14.6 else None, lambda a, y: blue if 14.4 < y < 15.6 else None, flank, load, leaf,
                      dict(shirt="#2A5CA4", mate=dict(skin="#B88660", hair="#241C18", shirt="#2A5CA4")))


def furgone_traduzioni(colour, k):
    """The van that takes to the prison and to court who is detained: dark blue with a pale band, two small windows with their bars high on each side, one in each door; within, two benches along the sides and a grating before the
    cab. No real livery and no coat of arms."""
    blue, pale, ink = hexc("#22385C"), hexc("#C9D3DE"), hexc("#E9EEF2")
    z0, z1, y0, y1, w = CASSONE

    def grata(x, y, x0, x1, low, high, step=2.2):
        """A window with its bars: glass, bars, frame; None out of it."""
        if not (x0 - 0.9 < x < x1 + 0.9 and low - 0.9 < y < high + 0.9):
            return None
        if not (x0 < x < x1 and low < y < high):
            return (30, 32, 36)
        return (150, 158, 166) if (x - x0) % step < 0.6 else (62, 84, 100) if (x + y) % 9 > 1.6 else (104, 128, 142)

    def flank(hand, z, y):
        for a in (-12.0, 18.0):
            c = grata(z, y, a, a + 13.0, 32.0, 37.6)
            if c:
                return c
        if lettera("TRADUZIONI", z, y, 10.3 - caratteri.larga("TRADUZIONI") / 3, 24.0, hand, 1.5):
            return ink
        if 13.4 < y < 16.0:
            return pale
        return shade(blue, 0.8) if (z - z0) % 14.3 < 0.5 else shade(blue, 0.75) if y > y1 - 1.6 or y < y0 + 0.8 else shade(blue, 1.05 - 0.004 * (y1 - y))

    def load(m, van):
        bench, back = m.region(8, 60, lambda i, j: shade((92, 98, 104), 0.86 if j % 15 == 0 else 1.05)), m.swatch((70, 75, 80))
        for s in (1, -1):
            sbarra(m, "body", "panca", (s * 12.6, 17.4, -20), (s * 12.6, 17.4, 40), 6.4, 1.2, bench)
            sbarra(m, "body", "panca_piede", (s * 15.4, 13.2, -20), (s * 15.4, 13.2, 40), 0.8, 7.4, back)
            for z in (-10, 10, 30):
                asta(m, "body", "cintura", [(s * 15.6, 30, z), (s * 14.6, 18.2, z + 1.2)], 0.4, m.where.setdefault("cinta", m.swatch((36, 38, 42))), 4)
        iron = m.where.setdefault("ferro", m.swatch((150, 156, 162)))
        for k_ in range(9):  # the grating between them and the cab
            asta(m, "body", "grata", [(-14 + 3.5 * k_, 9.4, -22.6), (-14 + 3.5 * k_, 40.8, -22.6)], 0.35, iron, 4)
        for y in (16, 25, 34):
            asta(m, "body", "grata", [(-15.8, y, -22.6), (15.8, y, -22.6)], 0.4, iron, 4)
        # the lamps on the roof of the cab
        sbarra(m, "body", "lampeggiante", (-7.4, 38.0, -32.4), (7.4, 38.0, -32.4), 2.6, 1.8, m.region(6, 16, lambda i, j: shade((40, 96, 200), 1.25 if i in (2, 3) else 0.95) if j < 6 or j > 9 else (54, 58, 62)))

    def leaf(i, j):
        if i in (0, 29) or j in (0, 64):
            return shade(blue, 0.7)
        c = grata(i / 2.0, -j / 2.0, 4.0, 11.0, -9.4, -4.4, 1.8)
        if c:
            return c
        if i in (24, 25) or 23 < i < 28 and 38 < j < 42:
            return (112, 116, 120)
        return pale if 49 < j < 55 else shade(blue, 0.9) if j in (24, 25) else shade(blue, 1.03)
    return _cassonato(2633, blue, lambda hand, z, y: pale if 13.4 < y < 16.0 else None, lambda a, y: pale if 14.4 < y < 15.6 else None, flank, load, leaf,
                      dict(shirt="#2B3E63", mate=dict(skin="#C89B74", hair="#2A211B", shirt="#2B3E63")), floor=(84, 88, 92))


def furgone_cinofili(colour, k):
    """The van of the unit with the dog (phase 30 [DD-14]): grey with a band of amber, a grille for the air high on each side, a paw as large as a hand; within, two boxes with their doors of wire, a bowl, a lead on its hook. No real livery and
    no coat of arms."""
    grey, amber, ink, dark = hexc("#5E6B76"), hexc("#E2A23A"), hexc("#F1F3F3"), hexc("#33404C")
    z0, z1, y0, y1, w = CASSONE

    def griglia(x, y, x0, x1, low, high):
        """Slats, for the air: None out of it."""
        if not (x0 - 0.8 < x < x1 + 0.8 and low - 0.8 < y < high + 0.8):
            return None
        if not (x0 < x < x1 and low < y < high):
            return shade(dark, 0.8)
        return shade(dark, 1.35) if (y - low) % 1.5 < 0.7 else shade(dark, 0.6)

    def paw(z, y, cz, cy, r):
        if ((z - cz) / 1.05) ** 2 + ((y - cy + r * 0.18) / 0.86) ** 2 < (r * 0.52) ** 2:
            return True
        return any((z - cz - dx * r) ** 2 + (y - cy - dy * r) ** 2 < (g * r) ** 2 for dx, dy, g in ((-0.72, 0.42, 0.21), (-0.26, 0.80, 0.24), (0.26, 0.80, 0.24), (0.72, 0.42, 0.21)))

    def flank(hand, z, y):
        c = griglia(z, y, -14.0, 6.0, 33.6, 38.6)
        if c:
            return c
        if paw(z, y, 33.5, 28.6, 7.0):
            return amber
        if lettera("CINOFILI", z, y, 3.0 - caratteri.larga("CINOFILI") / 3, 23.6, hand, 1.5):
            return ink
        if 13.4 < y < 17.0:
            return amber if y > 14.2 else ink
        return shade(grey, 0.8) if (z - z0) % 14.3 < 0.5 else shade(grey, 0.75) if y > y1 - 1.6 or y < y0 + 0.8 else shade(grey, 1.05 - 0.004 * (y1 - y))

    def load(m, van):
        wood, wire = m.region(10, 40, lambda i, j: shade((170, 176, 180), 0.8 if j % 10 == 0 or i in (0, 9) else 1.0)), m.where.setdefault("rete", m.swatch((150, 156, 162)))
        for s in (1, -1):  # the two boxes
            sbarra(m, "body", "box", (s * 8.4, 21.4, 2), (s * 8.4, 21.4, 34), 13.4, 24.0, wood)
            for q in range(6):
                asta(m, "body", "sbarre", [(s * 8.4 - 5.6 + 2.24 * q, 10.6, 34.6), (s * 8.4 - 5.6 + 2.24 * q, 32.4, 34.6)], 0.32, wire, 4)
            for y in (15, 21.4, 28):
                asta(m, "body", "sbarre", [(s * 8.4 - 6.2, y, 34.7), (s * 8.4 + 6.2, y, 34.7)], 0.32, wire, 4)
        steel = m.where.setdefault("ciotola", m.swatch((196, 202, 206)))
        sbarra(m, "body", "ciotola", (5.4, 9.9, 40), (9.8, 9.9, 40), 4.4, 1.6, steel)
        asta(m, "body", "guinzaglio", [(-14.6, 33, 38), (-14.2, 26, 38.4), (-13.8, 20, 38), (-14.4, 25, 37.4)], 0.42, m.where.setdefault("cuoio", m.swatch((120, 70, 36))), 5)
        sbarra(m, "body", "lampeggiante", (-7.4, 38.0, -32.4), (7.4, 38.0, -32.4), 2.6, 1.8, m.region(6, 16, lambda i, j: shade((40, 96, 200), 1.25 if i in (2, 3) else 0.95) if j < 6 or j > 9 else (54, 58, 62)))

    def leaf(i, j):
        if i in (0, 29) or j in (0, 64):
            return shade(grey, 0.7)
        c = griglia(i / 2.0, -j / 2.0, 4.0, 11.0, -9.4, -4.4)
        if c:
            return c
        if i in (24, 25) or 23 < i < 28 and 38 < j < 42:
            return (112, 116, 120)
        return amber if 48 < j < 55 else shade(grey, 0.9) if j in (24, 25) else shade(grey, 1.03)
    return _cassonato(30141, grey, lambda hand, z, y: amber if 14.2 < y < 17.0 else ink if 13.4 < y < 14.2 else None, lambda a, y: amber if 14.4 < y < 15.8 else None, flank, load, leaf,
                      dict(shirt="#3A4656", mate=dict(skin="#C89B74", hair="#2A211B", shirt="#3A4656")), floor=(84, 88, 92))


def camper_prevenzione(colour, k):
    """The van that goes round to talk (phase 30 [DD-28]): the colour of the sea at eleven in the morning, a sun half out of the water, the words of the campaign, which are invented, and a hundred small lights, one of them out. Within, a
    bench, a table that folds, a lamp, a crate of oranges."""
    sea, deep, sun, cream, night = hexc("#2FA79B"), hexc("#1F7F7C"), hexc("#F4B93E"), hexc("#FBF4E2"), hexc("#1E4A52")
    z0, z1, y0, y1, w = CASSONE

    def flank(hand, z, y):
        if lettera("UN NO STASERA", z, y, 11.0 - caratteri.larga("UN NO STASERA") / 3, 38.6, hand, 1.5):
            return cream
        if lettera("CENTO SERE IN PIU'", z, y, 11.0 - caratteri.larga("CENTO SERE IN PIU'") / 3, 31.4, hand, 1.5):
            return sun
        if 19.4 < y < 23.4 and z0 + 2.5 < z < z1 - 9.5:  # a hundred evenings, in two rows; the one that is not lit is tonight
            n, row = int((z - z0 - 2.5) / 1.33), 0 if y > 21.4 else 1
            if ((z - z0 - 2.5) % 1.33 - 0.66) ** 2 + ((y - 19.4) % 2.0 - 1.0) ** 2 < 0.30:
                return shade(night, 1.0) if row == 0 and n == 7 else sun
        wave = 13.2 + 0.9 * math.sin(z * 0.42) + 0.5 * math.sin(z * 0.17 + 1.2)
        if y < wave - 1.6:
            return shade(cream, 0.96)
        if y < wave:
            return shade(deep, 1.0)
        if (z - 39.5) ** 2 + (y - wave) ** 2 < 46 and y > wave:
            return shade(sun, 1.05)
        return shade(sea, 0.86) if (z - z0) % 14.3 < 0.4 else shade(sea, 0.8) if y > y1 - 1.6 or y < y0 + 0.8 else shade(sea, 1.06 - 0.006 * (y1 - y))

    def load(m, van):
        wood, cloth, fruit = m.region(14, 40, lambda i, j: shade((196, 156, 104), 0.86 if i % 5 == 0 else 1.0)), m.where.setdefault("cuscino", m.swatch((226, 122, 74))), m.where.setdefault("arancia", m.swatch((236, 142, 44)))
        sbarra(m, "body", "panca", (-10.4, 15.0, 0), (-10.4, 15.0, 38), 9.0, 1.6, wood), sbarra(m, "body", "panca", (-10.4, 16.4, 0.6), (-10.4, 16.4, 37.4), 8.0, 1.4, cloth)
        for z in (2, 36):
            sbarra(m, "body", "panca", (-10.4, 11.8, z - 0.8), (-10.4, 11.8, z + 0.8), 7.0, 5.0, wood)
        sbarra(m, "body", "tavolo", (8.6, 20.0, 6), (8.6, 20.0, 30), 11.0, 1.4, wood), asta(m, "body", "tavolo", [(8.6, 9.6, 18), (8.6, 19.4, 18)], 0.9, m.where.setdefault("ferro", m.swatch((150, 156, 162))), 6)
        sbarra(m, "body", "opuscoli", (7.0, 21.2, 10), (7.0, 21.2, 15), 3.6, 1.2, m.where.setdefault("carta", m.swatch((250, 246, 232)))), sbarra(m, "body", "opuscoli", (10.8, 21.4, 12), (10.8, 21.4, 17), 3.6, 1.6, m.where.setdefault("carta_b", m.swatch((120, 196, 186))))
        sbarra(m, "body", "cassetta", (8.8, 12.0, 36), (8.8, 12.0, 44), 10.0, 5.0, wood)
        for a in range(3):
            for b in range(3):
                sbarra(m, "body", "arance", (5.8 + 3.0 * a, 15.2, 37.0 + 2.6 * b), (5.8 + 3.0 * a, 15.2, 39.2 + 2.6 * b), 2.4, 2.2, fruit)
        asta(m, "body", "lampada", [(-2, y1 - 1.2, 20), (-2, 33.4, 20)], 0.24, m.where.setdefault("filo", m.swatch((60, 60, 64))), 4), sbarra(m, "body", "lampada", (-2, 32.4, 18.4), (-2, 32.4, 21.6), 3.4, 2.0, m.where.setdefault("luce", m.swatch((255, 232, 168))))

    def leaf(i, j):
        if i in (0, 29) or j in (0, 64):
            return shade(sea, 0.7)
        if i in (24, 25) or 23 < i < 28 and 38 < j < 42:
            return (112, 116, 120)
        if (i - 13) ** 2 + (j - 22) ** 2 < 58:
            return sun
        return cream if j > 54 else deep if j > 51 else shade(sea, 1.03)
    return _cassonato(30281, sea, lambda hand, z, y: cream if y < 13.0 else deep if y < 14.6 else None, lambda a, y: sun if 14.4 < y < 15.8 else None, flank, load, leaf,
                      dict(shirt="#E27A4A", mate=dict(skin="#C89B74", hair="#5A3320", shirt="#2F6F78")), floor=(170, 140, 100))
