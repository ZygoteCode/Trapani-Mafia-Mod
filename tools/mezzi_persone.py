"""
The buses made of free faces (phase 15 [NC3-212]): the city bus, the small electric one of the old town, the coach of the towns. A long body with rounded corners, glass all round, and inside the seats, the rails, the driver's
place, for who rides them. What the game writes on the signs is InsegnaLinea. See gen_mezzi.
"""
import math

import caratteri
import gen_veicoli as old
from entita_bb import hexc, mix, plain, shade
from mesh_bb import Mesh
from mezzi_comuni import (AMBER, BLACK, CHROME, CREAM, INSIDE, LAMP, PLASTIC, RED, STEEL, TREAD, WHITE, Guscio, asta, cuscino, fanale, grips, left, lettera, persona, plancia, posteriore, right, road_wheel, sbarra, specchio, targa,
                          tornio, volante)

GLASS, STREAK = (112, 148, 164, 76), (222, 236, 242, 120)
CREWS = [dict(skin="#E0B48E", hair="#3A2A20"), dict(skin="#CFA078", hair="#6A6A6C", moustache=True), dict(skin="#B88660", hair="#241C18"), dict(skin="#E6BE98", hair="#7A4E28")]


class Autobus:
    """
    The body of a bus: nose and tail are half its plan, w half its width; glazed is the height of its windows, posts where there is a pillar between two of them (hand, z), doors on the right, each from a z to another.
    paint(hand, z, y), front(a, y), back(a, y) are what is painted: a colour, or None for the plain coat; screen how far the windscreen goes from the middle, and its heights; rear the same for the window behind.
    """

    def __init__(self, m, coat, nose, tail, w, low, floor, eaves, axles, r, glazed, posts, doors, paint, front, back, screen, rear, ends, rake=lambda y: 0.0, over=10, lean=1.0, inside=(196, 198, 196), skirt=PLASTIC, band=(38, 41, 46)):
        self.m, self.c, self.w, self.floor, self.eaves, self.axles, self.r, self.doors, self.glazed, self.ends = m, coat, w, floor, eaves, axles, r, doors, glazed, ends
        self.dark, self.rubber, self.chrome, self.steel = m.swatch(BLACK), m.swatch(PLASTIC), m.swatch(CHROME), m.swatch(STEEL)
        g0, g1 = glazed
        z0, z1 = ends
        shell = self.shell = Guscio(m, nose, tail, lambda z: w, low, eaves, lambda y: 0.8 * ((low + 4 - y) / 4) ** 2 if y < low + 4 else lean * max(0, (y - g0) / (eaves - g0)) ** 2.2, rake, axles=axles, wheel=r, reach=r + 1.5,
                                    stops=(-24, 0, 24), over=over, depth=5.6)
        m.bone("hull", (0, 4, 0), "body")
        m.bone("vetri", (0, 4, 0), "body")

        def leaf(z):
            """Where a point is in a leaf of a door: how far from its edges, or None when there is no door."""
            for a, b in doors:
                if a <= z <= b:
                    n = max(1, round((b - a) / 9))
                    wide = (b - a) / n
                    q = (z - a) % wide
                    return min(q, wide - q)
            return None

        def open_(hand, z, y):
            q = leaf(z) if hand > 0 else None
            if q is not None:
                return floor + 1.4 < y < g1 - 0.2 and q > 1.1
            return g0 < y < g1 and z0 < z < z1 and not posts(hand, z) and not (hand > 0 and any(a - 1.5 < z < b + 1.5 for a, b in doors))
        self.open = open_

        def side(hand, z, y):
            if open_(hand, z, y):
                return None
            q = leaf(z) if hand > 0 else None
            if q is not None and low + 1 < y < g1 + 1.4:
                return (30, 32, 35) if q > 0.3 else (12, 13, 14)
            more = paint(hand, z, y)
            if more is not None:
                return more
            if g0 - 1 < y < g1 + 1 and z0 - 1 < z < z1 + 1:
                return band
            if y < low + 1.6:
                return shade(skirt, 0.95)
            if y < g0 - 1 and any(abs(z - s) < 0.26 for s in range(-60, 61, 20)):
                return shade(coat, 0.8)
            return shade(coat, 1.05 if y > g1 else 1.03 - 0.006 * (g0 - y))

        def ahead(a, y):
            if screen[1] < y < screen[2] and abs(a) < screen[0]:
                return None
            more = front(a, y)
            return more if more is not None else BLACK if screen[1] - 0.8 < y < screen[2] + 0.8 and abs(a) < screen[0] + 0.9 else shade(skirt, 0.95) if y < low + 1.6 else shade(coat, 1.03)

        def behind(a, y):
            if rear and rear[1] < y < rear[2] and abs(a) < rear[0]:
                return None
            more = back(a, y)
            return more if more is not None else BLACK if rear and rear[1] - 0.8 < y < rear[2] + 0.8 and abs(a) < rear[0] + 0.9 else shade(skirt, 0.95) if y < low + 1.6 else shade(coat, 0.98)
        shell.walls(side, ahead, behind, (0, 0.1, 0.28, 0.5, 0.72, 0.88, 1), "scocca")
        shell.roof(m.region(40, 40, lambda i, j: shade(coat, 0.93) if j % 10 == 0 and 4 < i < 36 or i in (10, 29) else shade(coat, 1.08)), ((0.965, 0.9, 0.7), (0.88, 1.7, 1.8), (0, 2.3, 3.0)))
        shell.arches(m.swatch((26, 27, 29)), self.rubber, 0.9)
        # inside the walls: a panel under the windows, a clear one over them
        lower = (150, 154, 160)
        shell.lining(lambda z, y: None if open_(1, z, y) or open_(-1, z, y) else shade(inside, 1.0) if y > g0 - 1 else shade(lower, 0.86 if z % 12 < 0.6 else 1.0), floor, eaves, -0.9, shell.z0 + 0.6, shell.z1 - 0.6, bone="hull", levels=(0, 0.45, 0.8, 1))
        pane = self.pane = m.region(64, 24, lambda i, j: STREAK if (i + j) % 26 in (3, 4, 5) else GLASS, 0)
        cuts = max(2, round((z1 - z0) / 36))
        for hand in (1, -1):
            shell.panes("vetri", z0, z1, g0 - 0.5, g1 + 0.5, pane, cuts, hands=(hand,), tall=2)
        for a, b in doors:
            shell.panes("vetri", a + 0.4, b - 0.4, floor + 0.8, g0 - 0.4, pane, 1, hands=(1,), tall=1, group="vetro_porta")
            m.box("hull", "soglia_%d" % a, (w - 3.4, floor - 0.6, a), (3, 1, round(b - a)), lambda side_, i, j, w_, h: (222, 190, 60) if side_ == "up" and i > 0 else PLASTIC)
        shell.screen("vetri", screen[0] + 0.4, screen[1] - 0.4, screen[2] + 0.4, pane, cuts=4, off=-0.4)
        if rear:
            shell.screen("vetri", rear[0] + 0.4, rear[1] - 0.4, rear[2] + 0.4, pane, cuts=3, off=-0.4, behind=True, group="lunotto", tall=1)
        # the floor and the ceiling with its lights, the frame under it
        f0, f1 = shell.z0 - 3, shell.z1 + 2
        m.flat("hull", "pavimento", [(w - 1, floor, f0), (w - 1, floor, f1), (1 - w, floor, f1), (1 - w, floor, f0)], m.region(144, 38, lambda i, j: shade((88, 92, 98), 0.84 if (i * 7 + j * 5) % 11 == 0 else 1.0)), towards=(0, 999, 0))
        m.quad("hull", "sotto", [(w - 1, low + 0.4, f0), (1 - w, low + 0.4, f0), (1 - w, low + 0.4, f1), (w - 1, low + 0.4, f1)], [self.dark.middle()] * 4, towards=(0, -999, 0))
        lights = m.region(144, 38, lambda j, i: (255, 250, 232, 254) if i in (10, 11, 26, 27) and j % 24 > 3 else shade(inside, 1.05 if j % 24 else 0.9))
        m.flat("hull", "soffitto", [(w - 1.6, eaves - 0.3, f0 + 2), (w - 1.6, eaves - 0.3, f1 - 1), (1.6 - w, eaves - 0.3, f1 - 1), (1.6 - w, eaves - 0.3, f0 + 2)], lights, towards=(0, 0, 0))

    def wheels(self, wide=5.0, inset=2.7, hub=(186, 188, 192)):
        for name, a in (("f", self.axles[0]), ("r", self.axles[1])):
            for s, hand in (("l", -1), ("r", 1)):
                road_wheel(self.m, "wheel_%s%s" % (name, s), (hand * (self.w - inset), self.r, a), self.r, wide, hub=hub)

    def seats(self, spots, half, fabric, side, y=None, back=11.0, rail=None, white=None):
        """Seats that look ahead, their middle at (x, z): the cushion, the back with its handle, the foot."""
        m, y = self.m, self.floor if y is None else y
        for n, (x, z) in enumerate(spots):
            cuscino(m, "hull", "posto", x, half, y + 2.6, y + 5.2, z - 4.2, z + 3.4, fabric, side)
            cuscino(m, "hull", "spalliera", x, half - 0.1, y + 4.6, y + 5.0 + back, z + 2.6, z + 4.4, fabric, side, 0.6)
            sbarra(m, "hull", "piede", (x, y, z), (x, y + 2.8, z), half * 1.1, 1.4, self.rubber, False)
            if rail:
                h = y + 5.0 + back
                asta(m, "hull", "maniglia", [(x + half - 1.2, h - 0.6, z + 4.2), (x + half - 1.6, h + 1.2, z + 4.4), (x - half + 1.6, h + 1.2, z + 4.4), (x - half + 1.2, h - 0.6, z + 4.2)], 0.36, rail, 5, False)
            if white:
                m.flat("hull", "poggiatesta", [(x + half - 1, y + 5.1 + back, z + 3.15), (x - half + 1, y + 5.1 + back, z + 3.15), (x - half + 1, y + 1.4 + back, z + 2.85), (x + half - 1, y + 1.4 + back, z + 2.85)], white, towards=(x, y, z - 99))

    def poles(self, spots, colour, top=None, stop=()):
        """Rails one holds on to, from the floor to the ceiling; on some of them the red button of the stop."""
        for n, (x, z) in enumerate(spots):
            asta(self.m, "hull", "palo", [(x, self.floor, z), (x, (top or self.eaves) - 0.3, z)], 0.42, colour, 6, False)
            if n in stop:
                self.m.box("hull", "richiesta_%d" % n, (x - 0.5 + (0.6 if x < 0 else -0.6), self.floor + 13, z - 0.5), (1, 2, 1), lambda side, i, j, w, h: (214, 40, 34) if j == 0 else (236, 200, 60), 0.1)

    def cabin(self, at, r, tilt, seat, k, shirt="#A9C0D8", wall=None, crew=0, dash=None):
        """The driver's place: the dashboard, the wheel, the seat, the partition behind; who drives."""
        m, w = self.m, self.w
        x, y, z = at
        plancia(m, "hull", w - 2.2, ((y - 0.4, self.shell.z0 - 3.6), (y + 1.2, z - 4.4), (y - 2.2, z - 2.6), (y - 8, z - 4.4)) if dash is None else dash, (self.rubber, self.rubber, self.rubber))
        volante(m, at, r, "hull", tilt)
        fabric, side = m.region(12, 16, lambda i, j: shade((58, 60, 68), 0.8 if i in (0, 11) else 1.1 if i % 3 == 1 else 1.0)), self.rubber
        sx, sy, sz = seat
        tornio(m, "hull", "sedile_colonna", (sx, self.floor, sz), (0, 1, 0), [(0, 2.8), (0.8, 2.4), (1.0, 1.2), (sy - self.floor - 2.6, 1.2)], 8, self.rubber)
        cuscino(m, "hull", "sedile_autista", sx, 4.4, sy - 2.8, sy - 0.2, sz - 4.4, sz + 4.0, fabric, side)
        cuscino(m, "hull", "spalliera_autista", sx, 4.3, sy - 0.8, sy + 12.4, sz + 3.0, sz + 5.0, fabric, side, 1.0)
        if wall:
            z_, x0, x1, high = wall
            panel = m.region(int((x1 - x0) * 2), int(high * 2), lambda i, j: (222, 190, 60) if i in (0, 1) and x0 > -w + 4 or j < 2 or i > (x1 - x0) * 2 - 3 else shade((120, 124, 130), 1.0 if j > 12 else 1.12))
            for off, way in ((0, -999), (0.8, 999)):
                m.flat("hull", "parete_autista", [(x0, self.floor + high, z_ + off), (x1, self.floor + high, z_ + off), (x1, self.floor, z_ + off), (x0, self.floor, z_ + off)], panel, towards=(0, 20, way))
        persona(m, "driver", (sx, sy, sz - 0.4), grips(at, r, tilt), shirt=shirt, elbows=0.25, **CREWS[(k + crew) % 4])

    def sign(self, half, y0, y1):
        """The board over the windscreen, flat, for the words the game writes on it (InsegnaLinea): the front is a little round, they are not."""
        m, body = self.m, self.shell
        z = lambda y: body.skin(0, y, 0.15)[2]  # noqa: E731
        face = m.where.setdefault("insegna", m.swatch((20, 20, 22)))
        front = [(half, y1, z(y1)), (-half, y1, z(y1)), (-half, y0, z(y0)), (half, y0, z(y0))]
        m.quad("hull", "insegna", front, [face.middle()] * 4, towards=(0, y0, -999))
        back = [(x, y, z(y) + 3) for x, y, _ in front]
        for a, b, way in ((0, 1, (0, 999, 0)), (2, 3, (0, -999, 0)), (3, 0, (999, 0, 0)), (1, 2, (-999, 0, 0))):
            m.quad("hull", "insegna", [front[a], front[b], back[b], back[a]], [self.dark.middle()] * 4, towards=way)

    def outside(self, plate, bars, lamps, mirror, wiper):
        """Bumpers, plates, lamps, mirrors, wipers."""
        m, body = self.m, self.shell
        s, whole = body.plan.at, body.plan.at[-1]
        soft = m.region(8, 12, lambda i, j: shade(PLASTIC, 1.2 if j == 0 else 0.8 if j > 9 else 1.0))
        for (y1, y0), a, b in ((bars[0], 0, body.plan.along(body.z0 + 2)), (bars[1], body.plan.along(body.z1 - 2), whole)):
            body.bumper(a, b, ((y1, 0.1), (y1 - 0.4, 1.1), (y0 + 1.0, 1.1), (y0, 0.2)), self.rubber, 8, picture=soft)
        targa(m, "hull", 0, plate[0], body.skin(0, plate[0])[2] - 1.35, -1, 10, 2.2)
        targa(m, "hull", 0, plate[1], body.skin(whole, plate[1])[2] + 0.35, 1, 10, 2.2)
        (a0, a1, y0, y1), (b0, b1, v0, v1) = lamps
        body.patch("faro", a0, a1, y0, y1, fanale(m, "faro", 30, 13, 2, True), 0.4, 4, self.chrome, bone="hull")
        body.patch("stop", whole - b1, whole - b0, v0, v1, posteriore(m, "stop", 8, 24), 0.35, 2, self.rubber, bone="hull")
        (mx, my, mz), size, arm = mirror
        for name, x in (("destro", 1), ("sinistro", -1)):
            specchio(m, "hull", "specchio_" + name, (x * mx, my, mz), size, (x * arm[0], arm[1], arm[2]), self.rubber)
        for x0, y_, x1 in wiper:
            z = lambda q: body.skin(0, q, 0.5)[2]  # noqa: E731
            asta(m, "hull", "tergi", [(x0, y_, z(y_)), (x1, y_ + 1.6, z(y_ + 1.6))], [0.28, 0.18], self.dark, 4)


# ---------------------------------------------------------------- the city bus

def autobus(colour, k):
    """The city bus, nine metres: white with the band of its colour, two doors on the right, eight double seats, the rails with their straps in the aisle. The place of its sign is dark: the game writes it."""
    m = Mesh(2641, 512, 768, 0.01)
    c = hexc(colour)
    white, band = WHITE if k else c, c if k else hexc("#2E5C9C")
    m.bone("body", (0, 0, 0))

    def paint(hand, z, y):
        if hand > 0 and -56 < z < -42 and y > 38.4 and y < 41.8:
            return (24, 24, 26)  # the number of the line, beside the first door
        if y > 39.6 and y < 41.2:
            return band
        if 6.6 < y < 11.4:
            return band
        if 12.2 < y < 13.2:
            return shade(band, 1.25)
        return None

    def front(a, y):
        x = abs(a)
        if 36.9 < y < 41.4 and x < 18.6:
            return (20, 20, 22)
        if y < 17.6 and 14.2 < y and x < 24:
            return band
        if x < 8.5 and 8.6 < y < 11.2:
            return BLACK if int(y * 2) % 2 else shade(PLASTIC, 1.2)
        return None

    def back(a, y):
        x = abs(a)
        if 37.2 < y < 41.4 and x < 8:
            return (20, 20, 22)
        if x < 12 and 9.4 < y < 20.6:
            return shade(PLASTIC, 1.25) if x > 11.5 or y > 20.1 or y < 9.9 else BLACK if int(y * 2) % 3 else shade(PLASTIC, 1.1)
        return band if 21.8 < y < 23.4 or 6.6 < y < 8.6 else None
    bus = Autobus(m, white, [(0, -73.1), (8, -73.0), (14.6, -72.4), (18.0, -70.6), (19.7, -67.4)], [(19.8, 68.8), (18.6, 71.4), (15.6, 72.7), (8, 73.0), (0, 73.1)], 20.0, 4.6, 7, 41.8, (-49.6, 50), 6.2, (20, 37.6),
                  lambda hand, z: math.floor(z + 72) % 18 in (0,) or z % 18 > 17.4, [(-67.2, -58.0), (-4, 14)], paint, front, back, (18.4, 17.8, 36.4), (14, 24.4, 36), (-66.6, 67.6))
    # -- inside: the seats, the rails with their straps, the driver's place
    cloth, dots, yellow = hexc("#34538A"), hexc("#D9B23C"), m.swatch((226, 190, 62))
    fabric, side = m.region(28, 22, lambda i, j: shade(cloth, 0.76) if i in (0, 27) else dots if (i * 3 + j * 5) % 23 == 0 else (150, 60, 54) if (i * 5 + j * 2) % 29 == 0 else shade(cloth, 1.0 + 0.04 * (i % 2))), m.swatch(shade(cloth, 0.82))
    bus.seats([(s * 11.4, z) for z in (-38.4, -9.6, 19.2, 48) for s in (1, -1) if not (s > 0 and z == -9.6)] + [(11.4, -12.2)], 6.9, fabric, side, rail=yellow)
    bus.poles([(4, -46), (-4, -46), (4, -19), (4, 15), (-4, 34), (4, 34)], yellow, stop=(0, 2, 3, 5))
    strap = m.region(4, 10, lambda i, j: (40, 40, 44) if j < 6 else dots if j in (6, 9) or i in (0, 3) else None, 0)
    for s in (1, -1):
        asta(m, "hull", "corrimano", [(s * 4, 39.8, -50), (s * 4, 39.8, 46)], 0.4, bus.steel, 5, False)
        for z in (-40, -26, -12, 2, 16, 30, 42):
            for way in (1, -1):
                m.flat("hull", "pendaglio", [(s * 4 + 0.04 * way, 39.8, z - 1), (s * 4 + 0.04 * way, 39.8, z + 1), (s * 4 + 0.04 * way, 34.6, z + 1), (s * 4 + 0.04 * way, 34.6, z - 1)], strap, towards=(s * 4 + 99 * way, 36, z))
    ribbed = m.region(100, 8, lambda j, i: (56, 58, 64) if j % 3 == 0 else (74, 76, 82))
    m.flat("hull", "corsia", [(4, 7.06, -54), (4, 7.06, 52), (-4, 7.06, 52), (-4, 7.06, -54)], ribbed, towards=(0, 99, 0))
    m.box("hull", "obliteratrice", (4.8, 18, -20), (2, 4, 2), lambda s_, i, j, w, h: (240, 200, 60) if j else (60, 170, 90) if s_ in ("left", "back") else (52, 54, 58))
    bus.cabin((-10.6, 18.2, -63.4), 4.6, -50, (-10.6, 13.4, -55.6), k, wall=(-49.4, -19, -4.6, 21), dash=((17.2, -70.8), (18.8, -66.6), (15.4, -65.2), (9, -66.8)))
    bus.outside((7.0, 9.6), ((8.6, 3.6), (7.4, 3.8)), ((8.6, 18.6, 9.4, 13.6), (13.8, 17.8, 10.4, 22.4)), ((23.0, 29.6, -74.8), (3.4, 8.6), (19.0, 36.0, -71.6)), ((-15.4, 18.6, -1.6), (1.4, 18.6, 15.2)))
    bus.sign(15.6, 37.0, 41.2)
    vent = m.region(22, 34, lambda i, j: shade((186, 190, 192), 0.72 if j % 4 == 0 and 2 < i < 19 else 1.0))
    grey = m.swatch((176, 180, 182))
    sb = [(-14, 43.6), (-11, 46.6), (17, 46.6), (20, 43.6)]
    for (za, ya), (zb, yb) in zip(sb, sb[1:]):
        m.flat("hull", "clima", [(11, ya, za), (-11, ya, za), (-11, yb, zb), (11, yb, zb)], vent if ya == yb else grey, towards=(0, 999, (za + zb) / 2 + (za + zb - 6) * 20))
    for s in (1, -1):
        m.quad("hull", "clima", [(s * 11, y, z) for z, y in sb], [grey.middle()] * 4, towards=(s * 999, 44, 3))
    bus.wheels()
    return m


# ---------------------------------------------------------------- the small electric bus of the old town

def minibus(colour, k):
    """The "pollicino": five metres and a quarter, one door in the middle of the right side, a wave of colour along its sides. The other liveries have their trade on a board along the edges of the roof; the school bus is yellow up
    to the windows, with a black stripe."""
    m = Mesh(2642, 512, 768, 0.01)
    trade = (None, "BANCA", "SCUOLABUS", "NAVETTA")[k]
    c = hexc(colour)
    white, light = (238, 239, 236), mix(c, (255, 255, 255), 0.42)
    m.bone("body", (0, 0, 0))
    wave = lambda z: 11.5 + 3.2 * math.sin((z + 44) / 88 * math.pi * 1.5 + 0.5)  # noqa: E731

    def paint(hand, z, y):
        if hand > 0 and -23 < z < -10.6 and 35.2 < y < 38:
            return (24, 24, 26)
        if y < 6.0 or 16 <= y <= 35:
            return None
        if k == 2:
            return (30, 30, 32) if 10.2 < y < 11.6 else shade(c, 1.02)
        return shade(c, 1.0) if y < wave(z) else light if y < wave(z) + 1.6 else None

    def front(a, y):
        x = abs(a)
        if 33.8 < y < 37.4 and x < 14.4:
            return (20, 20, 22)
        if x < 7 and 6.6 < y < 9.0:
            return BLACK if int(y * 2) % 2 else shade(PLASTIC, 1.2)
        if y < 6 or y > 15:
            return None
        return shade(c, 1.03) if k == 2 or y < 9.4 else light if y < 10.6 else None

    def back(a, y):
        x = abs(a)
        if 34.2 < y < 37.6 and x < 7:
            return (20, 20, 22)
        if x < 3 and 12.4 < y < 16.2:  # where one plugs it in
            return BLACK if x < 1.4 and 13.4 < y < 15.2 else light
        return None if y < 6 or y > 16 else shade(c, 1.0) if k == 2 or y < 9.6 else light if y < 11 else None
    bus = Autobus(m, white, [(0, -44.2), (6.6, -44.0), (12.0, -43.0), (15.2, -41.0), (16.7, -37.6)], [(16.8, 39.4), (15.6, 41.6), (12.8, 42.6), (6, 43.0), (0, 43.1)], 17.0, 4.0, 6, 37.8, (-28, 28), 5.2, (17, 34),
                  lambda hand, z: any(abs(z - p) < 1.0 for p in ((-24.5, 11.5, 25) if hand > 0 else (-24.5, -6.5, 10, 26))), [(-9, 9)], paint, front, back, (15.4, 15.8, 33.2), (12.6, 18.4, 33), (-36.8, 38.4),
                  rake=lambda y: max(0.0, y - 14) * 0.158, over=9)
    bus.shell.arches(bus.dark)
    cloth, yellow = hexc("#3B7C6A"), m.swatch((230, 194, 58))
    fabric, side = m.region(20, 22, lambda i, j: shade(cloth, 0.76) if i in (0, 19) else light if (i * 3 + j * 5) % 19 == 0 else shade(cloth, 1.0)), m.swatch(shade(cloth, 0.82))
    bus.seats([(-10, -9.6), (-10, 4.8), (-10, 19.2), (10, 19.2), (-10, 33.6), (10, 33.6)], 4.9, fabric, side, rail=yellow)
    bus.poles([(4, -10.4), (4, 10.4), (-3, -17), (-3, 26)], yellow, stop=(0, 1, 3))
    asta(m, "hull", "corrimano", [(4, 35.6, -10.4), (4, 35.6, 10.4)], 0.4, yellow, 5, False)
    bus.cabin((-8.6, 17.0, -34.6), 3.9, -48, (-8.6, 12.2, -26.8), k, wall=(-19.6, -16, -4, 17), crew=2, dash=((15.4, -42.0), (17.4, -38.0), (14.2, -36.4), (8, -38.2)))
    bus.outside((6.4, 8.0), ((8.0, 3.0), (6.8, 3.2)), ((7.4, 15.4, 8.8, 13.0), (12.6, 15.8, 7.4, 17.4)), ((19.4, 25.4, -42.2), (3.0, 6.4), (16.2, 31.0, -38.4)), ((-9, 16.6, 8),))
    bus.sign(13.2, 33.9, 37.3)
    # -- the batteries on the roof, the air intake, the boards with the trade
    grey, vent = m.swatch((206, 210, 208)), m.region(20, 28, lambda i, j: shade((206, 210, 208), 0.78 if j % 5 == 0 else 1.0))
    prof = [(3, 39.6), (6, 43), (31, 43), (34, 39.6)]
    for (za, ya), (zb, yb) in zip(prof, prof[1:]):
        m.flat("hull", "batterie", [(10, ya, za), (-10, ya, za), (-10, yb, zb), (10, yb, zb)], vent if ya == yb else grey, towards=(0, 999, (za + zb) / 2 + (za + zb - 37) * 20))
    for s in (1, -1):
        m.quad("hull", "batterie", [(s * 10, y, z) for z, y in prof], [grey.middle()] * 4, towards=(s * 999, 40, 18))
    ground, ink = c, (26, 26, 28) if k == 2 else (250, 248, 240)
    wide = caratteri.larga(trade) if trade else 0

    def board(i, j):
        if not trade:
            return (0, 0, 0, 0)
        if j in (0, 12) or i in (0, 79):
            return shade(ground, 0.8)
        return ink if caratteri.punto(trade, i - (80 - wide) // 2, j - 3) else ground
    sign, rear_ = m.region(80, 13, board), m.region(4, 4, (0, 0, 0, 0) if not trade else shade(ground, 0.8), 0)
    for s in (1, -1):
        a, b = (12, -26) if s > 0 else (-26, 12)
        m.flat("hull", "tabella", [(s * 14.4, 45.2, a), (s * 14.4, 45.2, b), (s * 15.0, 39.0, b), (s * 15.0, 39.0, a)], sign, towards=(s * 999, 42, -7))
        m.flat("hull", "tabella", [(s * 14.2, 45.2, b), (s * 14.2, 45.2, a), (s * 14.8, 39.0, a), (s * 14.8, 39.0, b)], rear_, towards=(0, 42, -7))
    bus.wheels(4.2, 2.3)
    return m


# ---------------------------------------------------------------- the coach of the towns

def corriera(colour, k):
    """The coach that ties the towns of the province to Trapani: ten metres, a high floor with the luggage under it, large windows with their curtains, high seats with the rack over them, one door by the driver. Cream, with the
    colour of the firm that climbs along the side: «Autolinee Poiana» (invented) in green, with its buzzard; the shuttle of the airport, the trips, the coaches that stand in for the trains."""
    m = Mesh(2643, 512, 768, 0.01)
    c, cream = hexc(colour), hexc("#EFE8D6")
    word = ("AUTOLINEE POIANA", "BIRGI TRAPANI", "GITE E FESTE", "AUTOBUS SOSTITUTIVO")[k]
    m.bone("body", (0, 0, 0))

    def sweep(z, y):
        """The band of the firm: low at the front, it climbs behind the last windows as a wing does."""
        up = 13 + 3.2 * math.sin(z / 26) if z < 30 else 13 + 3.2 * math.sin(30 / 26) + (z - 30) ** 1.55 / 11
        wide = 4.5 + max(0, z + 20) * 0.075
        return c if up - wide < y < up + wide * 0.45 else mix(c, cream, 0.55) if up + wide * 0.45 <= y < up + wide * 0.45 + 1.6 else None

    def paint(hand, z, y):
        if hand > 0 and -59 < z < -45 and 44.4 < y < 48.6:
            return (24, 24, 26)
        if lettera(word, z, y, 10 - caratteri.larga(word) / 4, 48.6, hand):
            return shade(c, 0.8)
        if k == 0 and 58 < z < 77 and 11 < y < 23:
            i, j = int((z - 58)), int((22.6 - y))
            if 0 <= j < len(old.BUZZARD) and 0 <= i < 19 and old.BUZZARD[j][i] == "#":
                return shade(c, 0.6)
        if 25 < y < 44 and (-60 if hand > 0 else -73.6) < z < 75:
            return None
        if 6.6 < y < 22.6 and -36 < z < 34 and (any(abs(z - q) < 0.28 for q in (-34, -17, 0, 17, 33)) or -34 < z < 33 and abs(y - 21.6) < 0.28):
            return shade(sweep(z, y) or cream, 0.66)  # the flaps of the luggage
        if y < 6.6:
            return None
        return sweep(z, y)

    def front(a, y):
        x = abs(a)
        if 44.2 < y < 49.4 and x < 19.4:
            return (20, 20, 22)
        if y < 6.6 or y > 19:
            return None
        if x < 10 and 8.4 < y < 11.4:
            return BLACK if int(y * 2) % 2 else shade(PLASTIC, 1.2)
        return c if 13.6 < y < 18.6 else None

    def back(a, y):
        x = abs(a)
        if 44.4 < y < 49 and x < 8:
            return (20, 20, 22)
        if x < 13 and 8.4 < y < 17:
            return shade(PLASTIC, 1.25) if x > 12.5 or y > 16.5 or y < 8.9 else BLACK if int(y * 2) % 3 else shade(PLASTIC, 1.1)
        return c if 18 < y < 29.6 else None
    bus = Autobus(m, cream, [(0, -81.3), (8, -81.1), (14.4, -80.2), (18.0, -78.0), (19.8, -74.6)], [(19.9, 76.4), (18.8, 79.0), (15.8, 80.4), (8, 80.9), (0, 81)], 20.0, 4.6, 13, 49.8, (-48, 46), 7.0, (26, 43),
                  lambda hand, z: z > -60 and (z % 23 < 1.3 or z % 23 > 21.9) or hand > 0 and z < -57 or -60 <= z < -57.4, [(-73.4, -60.6)], paint, front, back, (19.0, 20.4, 43.6), (15, 31, 43), (-72.6, 74), rake=lambda y: max(0.0, y - 20) * 0.06, over=8, inside=(206, 202, 192), lean=1.2)
    cloth, dots = mix(c, (60, 62, 74), 0.45), shade(mix(c, cream, 0.5), 1.05)
    fabric, side = m.region(28, 30, lambda i, j: shade(cloth, 0.76) if i in (0, 13, 14, 27) else dots if (i * 5 + j * 3) % 27 == 0 else shade(cloth, 1.0)), m.swatch(shade(cloth, 0.82))
    linen = m.region(24, 8, lambda i, j: (234, 232, 224) if i not in (11, 12) else shade(cloth, 0.8))
    bus.seats([(s * 11.4, z) for z in (-46.4, -20.8, 4.8, 30.4, 56) for s in (1, -1)], 6.9, fabric, side, back=15.4, white=linen)
    # -- the racks, the curtains drawn aside, the carpet
    rack = m.region(12, 40, lambda i, j: (176, 178, 180) if i in (0, 11) or j % 3 == 0 or i % 4 == 0 else None, 0)
    drape = m.region(8, 16, lambda i, j: shade(c, 0.8 if i % 2 else 1.06) if i < 8 - max(0, j - 10) * 0.6 else None)
    for s in (1, -1):
        for y, way in ((44.6, -99), (44.7, 99)):
            m.flat("hull", "cappelliera", [(s * 12.6, y, -56), (s * 18.4, y, -56), (s * 18.4, y, 70), (s * 12.6, y, 70)], rack, towards=(0, 44 + way, 0))
        asta(m, "hull", "cappelliera", [(s * 12.6, 44.9, -56), (s * 12.6, 44.9, 70)], 0.42, bus.steel, 5, False)
        for n in range(-2, 4):
            for q, flip in ((23 * n + 1.4, 1), (23 * n - 1.4, -1)):
                if -57 < q < 73:
                    m.flat("hull", "tendina", [(s * 18.6, 43.4, q), (s * 18.6, 43.4, q + 4.4 * flip), (s * 18.8, 29, q + 4.4 * flip), (s * 18.8, 29, q)], drape, towards=(0, 36, q))
    carpet = m.region(126, 8, lambda j, i: shade(c, 0.5 if i in (0, 7) else 0.62 if j % 4 else 0.72))
    m.flat("hull", "corsia", [(4, 13.06, -58), (4, 13.06, 70), (-4, 13.06, 70), (-4, 13.06, -58)], carpet, towards=(0, 99, 0))
    bus.cabin((-10.6, 23.6, -70.6), 4.6, -50, (-10.6, 19.0, -62.6), k, "#C9D4DE", wall=(-56.4, -19, -4.6, 16), crew=1, dash=((21.6, -78.8), (23.8, -74.0), (20.2, -72.4), (14, -74.2)))
    bus.outside((7.0, 7.4), ((8.4, 3.6), (7.0, 3.8)), ((9.4, 19.4, 9.6, 13.4), (13.6, 17.6, 9.6, 22.4)), ((20.6, 35.6, -87.4), (4.0, 10.4), (17.0, 46.2, -78.6)), ((-16, 21.4, -1.8), (1.4, 21.4, 15.8)))
    bus.sign(15.8, 44.6, 49.0)
    vent, grey = m.region(24, 40, lambda i, j: shade((200, 200, 196), 0.74 if j % 4 == 0 and 2 < i < 21 else 1.0)), m.swatch((196, 194, 186))
    prof = [(-8, 51.6), (-4, 54.8), (32, 54.8), (36, 51.6)]
    for (za, ya), (zb, yb) in zip(prof, prof[1:]):
        m.flat("hull", "clima", [(12, ya, za), (-12, ya, za), (-12, yb, zb), (12, yb, zb)], vent if ya == yb else grey, towards=(0, 999, (za + zb) / 2 + (za + zb - 28) * 20))
    for s in (1, -1):
        m.quad("hull", "clima", [(s * 12, y, z) for z, y in prof], [grey.middle()] * 4, towards=(s * 999, 52, 14))
    m.box("hull", "botola", (-6, 51.9, -46), (12, 1, 12), lambda side_, i, j, w, h: shade((196, 196, 190), 0.8 if i in (0, w - 1) or j in (0, h - 1) else 1.0))
    bus.wheels(5.0, 2.7, (200, 202, 204))
    return m
