"""
The lorries made of free faces (phase 15 [NC3-207], phase 26 [NC3-229]): one cab over the engine for all of them, and behind it what each one carries. See gen_mezzi.
"""
import math

import caratteri
import gen_veicoli as old
from entita_bb import hexc, mix, plain, shade
from mesh_bb import Mesh
from mezzi_comuni import (AMBER, BLACK, BLUE, BLUE_SPARK, CHROME, CREAM, INSIDE, LAMP, NIENTE, PANE, PLASTIC, RED, SHINE, SPARK, STEEL, WHITE, asta, casco, cerchio, cuscino, fanale, grips, left, lettera, mani, parafango, persona, plancia, posteriore, right,
                          road_wheel, sbarra, smooth, specchio, targa, tornio, volante, written)


class Lorry:
    """
    A lorry with its cab over the engine: the shell of the cab, the windscreen that leans back, doors, steps, mirrors, seats; a straight body behind, with whatever is drawn on it. Everything is in units;
    paint(side, z, y) and nose(x, y) and tail(x, y) give the colours, None for a window. The cab is the same for every lorry.
    """

    def __init__(self, m, colour, front, back, wall, half=20, floor=8, eaves=45, axles=(), radius=7.6, sheet=2, sill=24, rake=5.2):
        """front, back: where it begins and ends; wall: the back of the cab; half: half its width; axles: the z of the front and of the others; sill: the height the windscreen begins at, and the front leans back from."""
        self.m, self.c, self.front, self.back, self.wall, self.half, self.floor, self.eaves, self.axles, self.r, self.d = m, colour, front, back, wall, half, floor, eaves, axles, radius, sheet
        self.reach, self.sill, self.rake = radius + 1.4, sill, rake
        self.over = eaves - sill
        self.dark, self.rubber, self.chrome, self.paint = m.swatch(BLACK), m.swatch(PLASTIC), m.swatch(CHROME), m.swatch(colour)

    def bottom(self, z):
        for a in self.axles:
            if abs(z - a) < self.reach - 1e-6:
                return max(self.floor, self.r + math.sqrt(self.reach ** 2 - (z - a) ** 2))
        return self.floor

    def lean(self, y):
        """How far back the front goes at a height: upright up to the windscreen, then leaning; a little under the bumper too."""
        return self.rake * ((y - self.sill) / self.over) ** 1.15 if y > self.sill else 0.7 * ((self.floor + 4 - y) / 4) ** 2 if y < self.floor + 4 else 0

    def cab(self, paint, nose):
        m, h, w = self.m, self.half, self.front
        corner = [(0, w), (h * 0.5, w + 0.15), (h - 4.2, w + 0.7), (h - 1.5, w + 2.2), (h - 0.25, w + 5)]
        zs = sorted({z for a in self.axles if a < self.wall for z in [a - self.reach * math.cos(n * math.pi / 8) for n in range(9)]} | {w + 9, self.wall - 1.4, self.wall})
        ring = corner + [(h, z) for z in zs if z > w + 5.5]
        heights = (0, 0.12, 0.3, 0.42, 0.6, 0.8, 0.93, 1)
        area = int((self.wall - w) * self.d), int((self.eaves + 3 - self.floor) * self.d)
        # the sides are two drawings, so that what is written can be read on both; the second goes from the back to the front
        side = [m.region(*area, lambda i, j, hand=hand: paint(hand, w + (i + 0.5) / self.d, self.eaves + 3 - (j + 0.5) / self.d)) for hand in (1, -1)]
        fw = int(h * 2 * self.d)
        face = m.region(fw, area[1], lambda i, j: nose(h - (i + 0.5) / self.d, self.eaves + 3 - (j + 0.5) / self.d))
        high = self.eaves + 3 - self.floor
        for n, hand in enumerate((1, -1)):
            def point(x, z, t, hand=hand):
                low = self.bottom(z)
                y = low + (self.eaves - low) * t
                back = self.lean(y) * min(1, max(0, (w + 16 - z) / 14))
                tuck = 1.5 * max(0, (y - self.sill) / self.over) ** 1.6  # narrower towards the roof
                return hand * max(0, x - (tuck if x > h * 0.4 else 0)), y, z + back
            rows = [[point(x, z, t) for x, z in ring] for t in heights]
            within = lambda four: (0, sum(p[1] for p, _, _ in four) / 4, w + 18)  # noqa: E731
            k = len(corner)
            m.grid("body", "cabina_fronte", [r[:k] for r in rows], lambda p, *_: face.at((h - p[0]) / (2 * h), (self.eaves + 3 - p[1]) / high), within)
            m.grid("body", "cabina_fianco", [r[k - 1:] for r in rows], lambda p, r, q, n=n: side[n].at((ring[k - 1 + q][1] - w) / (self.wall - w), (self.eaves + 3 - p[1]) / high), within)
            # the roof: from the eaves up over a round edge
            top = rows[-1]
            m.grid("body", "cabina_tetto", [top, [(p[0] * 0.9, p[1] + 1.5, p[2] + (1.2 if q < k else 0)) for q, p in enumerate(top)], [(0, p[1] + 2.0, p[2] + (1.6 if q < k else 0)) for q, p in enumerate(top)]], lambda *_: self.paint.middle(), towards=(0, 400, 0))
            x = top[-1][0]
            m.quad("body", "cabina_dietro", [(x, self.eaves, self.wall), (x * 0.9, self.eaves + 1.5, self.wall), (0, self.eaves + 2.0, self.wall), (0, self.eaves, self.wall)], [self.paint.middle()] * 4, towards=(0, 20, 999))
        self.ring, self.face = ring, face
        m.quad("body", "cabina_dietro", [(-h, self.floor, self.wall), (h, self.floor, self.wall), (h - 1.5, self.eaves, self.wall), (1.5 - h, self.eaves, self.wall)], [self.paint.middle()] * 4, towards=(0, 20, 400))
        for y, away in ((self.floor + 0.2, -200), (self.floor + 5, 200)):
            m.quad("body", "pianale", [(-h + 1, y, w + 2), (h - 1, y, w + 2), (h - 1, y, self.wall - 0.5), (-h + 1, y, self.wall - 0.5)], [self.dark.middle()] * 4, towards=(0, away, 0))
        inside = m.swatch(INSIDE)
        for hand in (1, -1):
            m.quad("body", "pannello", [(hand * (h - 1.3), self.sill + 1, w + 8), (hand * (h - 1.3), self.sill + 1, self.wall - 1), (hand * (h - 1.3), self.floor + 5, self.wall - 1), (hand * (h - 1.3), self.floor + 5, w + 8)], [inside.middle()] * 4, towards=(0, 20, w + 18))
        m.quad("body", "parete_dentro", [(-h + 1, self.floor + 5, self.wall - 0.6), (h - 1, self.floor + 5, self.wall - 0.6), (h - 2.4, self.eaves, self.wall - 0.6), (2.4 - h, self.eaves, self.wall - 0.6)], [inside.middle()] * 4, towards=(0, 20, w))
        m.quad("body", "cielo", [(-h + 3, self.eaves + 0.3, w + 8), (h - 3, self.eaves + 0.3, w + 8), (h - 3, self.eaves + 0.3, self.wall - 1), (3 - h, self.eaves + 0.3, self.wall - 1)], [m.swatch((198, 194, 184)).middle()] * 4, towards=(0, 0, w + 18))

    def glass(self, windows):
        """The panes: the windscreen and those of the doors (each the z from and to, the y from and to), a finger behind the sheet."""
        m, h, w = self.m, self.half, self.front
        e = self.eaves
        m.bone("vetri", (0, self.sill, w), "body")
        pane = m.region(48, 24, lambda i, j: SHINE if 40 < i * 1.2 + j < 47 else PANE, 0)
        cols = (-1, -0.75, 0, 0.75, 1)
        rows = [[(u * (h - 2.4 - 1.2 * (y > self.sill + 6)), y, w + self.lean(y) + 0.5 + (0.6 if abs(u) == 0.75 else 2.2 if abs(u) == 1 else 0)) for u in cols] for y in (e - 1.4, (e + self.sill) / 2 - 0.5, self.sill + 0.4)]
        m.grid("vetri", "parabrezza", rows, lambda p, r, q: pane.at((cols[q] + 1) / 2, r / 2), towards=(0, e - 11, -400))
        for z0, z1, y0, y1 in windows:
            for hand in (1, -1):
                tuck = lambda y: h - 0.35 - 1.5 * max(0, (y - self.sill) / self.over) ** 1.6  # noqa: E731
                ys = (y1, (y0 + y1) / 2, y0)
                m.grid("vetri", "finestrino", [[(hand * tuck(y), y, z) for z in (z0, z1)] for y in ys], lambda p, r, q: pane.at(q, r / 2), inside=(0, self.sill + 6, w + 18))

    def wells(self):
        """Inside the arches of the wheels, and the lip round them."""
        m, h = self.m, self.half
        for a in self.axles:
            curve = [(a - self.reach * math.cos(n * math.pi / 8), max(self.floor, self.r + self.reach * math.sin(n * math.pi / 8))) for n in range(9)]
            for hand in (1, -1):
                m.grid("body", "passaruota", [[(hand * (h - 0.1), y, z) for z, y in curve], [(hand * (h - 9), y, z) for z, y in curve]], lambda *_: self.dark.middle(), towards=(0, self.r, a))
                m.quad("body", "passaruota", [(hand * (h - 9), self.floor, a - self.reach), (hand * (h - 9), self.r + self.reach, a - self.reach), (hand * (h - 9), self.r + self.reach, a + self.reach), (hand * (h - 9), self.floor, a + self.reach)], [self.dark.middle()] * 4, inside=(0, self.r, a))
                lip = [(a - (self.reach + 1) * math.cos(n * math.pi / 8), max(self.floor, self.r + (self.reach + 1) * math.sin(n * math.pi / 8))) for n in range(9)]
                m.grid("body", "labbro", [[(hand * (h + 0.6), y, z) for z, y in curve], [(hand * (h + 0.1), y, z) for z, y in lip]], lambda *_: self.rubber.middle(), inside=(0, self.r, a))

    def trailer(self, paint, tail, high, z0=None):
        """The body behind the cab: straight walls with what is drawn on them, open over the wheels."""
        m, h, z0 = self.m, self.half, self.wall + 1.6 if z0 is None else z0
        zs = sorted({z0, self.back} | {z for a in self.axles if a > self.wall for z in [a - self.reach * math.cos(n * math.pi / 8) for n in range(9)]})
        area = int((self.back - z0) * self.d), int((high - self.floor) * self.d)
        for hand in (1, -1):
            region = m.region(*area, lambda i, j, hand=hand: paint(hand, z0 + (i + 0.5) / self.d, high - (j + 0.5) / self.d))
            m.grid("body", "cassa_fianco", [[(hand * h, high, z) for z in zs], [(hand * h, max(self.bottom(z), self.floor), z) for z in zs]], lambda p, *_, region=region: region.at((p[2] - z0) / (self.back - z0), (high - p[1]) / (high - self.floor)), inside=(0, 20, (z0 + self.back) / 2))
        fw = int(h * 2 * self.d)
        end = m.region(fw, area[1], lambda i, j: tail((i + 0.5) / self.d - h, high - (j + 0.5) / self.d))
        m.flat("body", "cassa_dietro", [(-h, high, self.back), (h, high, self.back), (h, self.floor, self.back), (-h, self.floor, self.back)], end, towards=(0, 20, 400))
        lid = m.region(fw // 2, 40, lambda i, j: (150, 154, 158) if (i + j) % 6 in (0, 1) else (166, 170, 174), 0.01)
        m.flat("body", "cassa_sopra", [(-h, high, z0), (h, high, z0), (h, high, self.back), (-h, high, self.back)], lid, towards=(0, 400, 0))
        m.quad("body", "cassa_davanti", [(-h, high, z0), (h, high, z0), (h, self.floor, z0), (-h, self.floor, z0)], [self.dark.middle()] * 4, towards=(0, 20, -400))
        m.quad("body", "cassa_sotto", [(-h, self.floor, z0), (h, self.floor, z0), (h, self.floor, self.back), (-h, self.floor, self.back)], [self.dark.middle()] * 4, towards=(0, -400, 0))

    def portiera(self, z, y, a, b, seam, low=None):
        """What a door between two z has at a point of the side: None for its window, black for the rubber round it, its edges; False where there is only paint."""
        s, e = self.sill, self.eaves
        if a + 1.6 < z < b - 1.4 and s + 3.4 < y < e - 3:
            return None
        if a + 0.8 < z < b - 0.6 and s + 2.6 < y < e - 2.2:
            return BLACK
        if b - 4.4 < z < b - 1.6 and s - 1.6 < y < s - 0.5:
            return (30, 31, 34) if y < s - 1.0 else shade(PLASTIC, 1.3)
        low = self.floor + 1 if low is None else low
        if (abs(z - a) < 0.3 or abs(z - b) < 0.3) and low < y < e - 1 or a < z < b and (abs(y - e + 1) < 0.3 or abs(y - low) < 0.3 and self.bottom(z) <= self.floor):
            return seam
        return False

    def muso(self, base, grille=(14, 9, 4.4)):
        """The drawing of the front: the windscreen in its rubber, the grille with its bars (half its width, how far its edges are under the windscreen), and base(x, y) for the rest."""
        h, s, e = self.half, self.sill, self.eaves
        wide, low, high = grille

        def paint(x, y):
            ax = abs(x)
            if y > s - 0.6:
                if y < e - 1.2 and ax < h - 2.6 - 0.05 * max(0, y - s - 6):
                    return None
                if y < e - 0.4 and ax < h - 1.6:
                    return BLACK
                return base(x, y)
            if s - low < y < s - high and ax < wide:
                return shade(PLASTIC, 0.62) if int(y * 2) % 2 else shade(PLASTIC, 1.3)
            return base(x, y)
        return paint

    def furniture(self, mirror=12, steps=True, dash=None):
        """Bumper, lamps, steps, mirrors, wipers, seats, the wheel."""
        m, h, w, f, s = self.m, self.half, self.front, self.floor, self.sill
        bar = [(-h - 0.3, w + 4.6), (-h + 1.6, w + 0.6), (-h + 5, w - 0.9), (h - 5, w - 0.9), (h - 1.6, w + 0.6), (h + 0.3, w + 4.6)]
        m.grid("body", "paraurti", [[(x, y, z + off) for x, z in bar] for y, off in ((f + 6.4, 0.8), (f + 5.8, -0.5), (f + 0.4, -0.5), (f - 1.4, 0.9))], lambda *_: self.rubber.middle(), inside=(0, f + 3, w + 10))
        lamp = m.region(22, 11, lambda i, j: AMBER if i > 16 and 1 < j < 9 else shade(CHROME, 0.8) if i in (0, 16, 21) or j in (0, 10) else (SPARK if (i - 5) ** 2 + (j - 4) ** 2 < 3 else LAMP) if (i - 7.5) ** 2 + (j - 5) ** 2 < 22 else (120, 126, 132), 0)
        for hand in (1, -1):
            x0, x1 = hand * max(h - 14.4, 4.7), hand * (h - (5.2 if h > 18 else 4.6))
            m.flat("body", "faro", [(x0, f + 5.4, w - 1.55), (x1, f + 5.4, w - 1.55), (x1, f + 1.0, w - 1.55), (x0, f + 1.0, w - 1.55)], lamp, towards=(0, f + 3, -400))
            for n, (y, at, long_) in enumerate(((f - 2.6, w + 5.4, 5), (f - 2.6, self.wall - 13, 9)) if steps else ()):  # before the wheel, and under the door behind
                if n and self.wall - self.axles[0] < self.reach + 13:
                    continue
                m.box("body", "gradino_%d_%d" % (n, hand), (hand * (h - 1.6) - 2, y, at), (4, 1, long_), lambda side, i, j, a, b: (150, 154, 158) if side == "up" and i % 2 else PLASTIC)
            y0 = s + 3 + (12 - mirror) * 0.2
            for a, b in (((hand * (h - 1), y0 + mirror - 2.5, w + 6.5), (hand * (h + 3.4), y0 + mirror - 1.5, w + 3.8)), ((hand * (h - 1), y0 + 2.5, w + 6.0), (hand * (h + 3.4), y0 + 1.5, w + 3.8))):
                asta(m, "body", "braccio_specchio", [a, b], 0.35, self.dark, 4)
            m.box("body", "specchio_%d" % hand, (hand * (h + 3.6) - 1.5, y0, w + 3), (3, mirror, 2), lambda side, i, j, a, b: ((150, 172, 184) if j < b * 0.66 else (120, 142, 154)) if side == "back" and 0 < j < b - 1 else PLASTIC)
        for x in (-0.6 * h, 0.075 * h):
            asta(m, "body", "tergi", [(x, s + 0.6, w + self.lean(s + 1.5) - 0.7), (x + h / 2, s + 3.8, w + self.lean(s + 3.8) - 0.6)], [0.25, 0.18], self.dark, 4, False)
        plancia(m, "body", h - 2, ((s - 0.6, w + 2), (s + 0.6, w + 5.6), (s - 3.6, w + 8), (s - 10, w + 6)), (self.rubber, self.rubber, self.rubber), dash)
        r = 4.6 * min(1, h / 19)
        self.wheel_at = (-h * 0.5, s - 1, w + 10.5)
        volante(m, self.wheel_at, r, "body", -52)
        self.holds = grips(self.wheel_at, r, -52)
        cloth = (58, 62, 74)
        fabric, edge = m.region(18, 18, lambda i, j: shade(cloth, 0.8 if i in (0, 17) else 1.12 if i % 4 == 1 else 1.0)), m.swatch(shade(cloth, 0.86))
        for n, x in enumerate((-h * 0.5, h * 0.5)):
            cuscino(m, "body", "sedile_%d" % n, x, 4.6, s - 11, s - 7.2, w + 14.4, w + 23, fabric, edge)
            cuscino(m, "body", "schienale_%d" % n, x, 4.5, s - 7.8, s + 5.4, w + 22, w + 24.2, fabric, edge, 1.0)
            cuscino(m, "body", "poggiatesta_%d" % n, x, 2.3, s + 5.6, s + 8.4, w + 23.4, w + 24.8, fabric, edge, 0.2)

    def crew(self, shirt="#5B6E8C", skin="#CFA078", hair="#4A3A2E", mate=None, **more):
        """Who is at the wheel, and with mate somebody in the other seat."""
        persona(self.m, "driver", (-self.half * 0.5, self.sill - 7.2, self.front + 18.6), self.holds, elbows=0.2, skin=skin, hair=hair, shirt=shirt, **more)
        if mate:
            x, y, z = self.half * 0.5, self.sill - 7.2, self.front + 18.6
            persona(self.m, "compagno", (x, y, z), ((x + 2.4, y + 1.6, z - 6.6), (x - 2.4, y + 1.6, z - 6.6)), elbows=0.2, **mate)

    def wheels(self, names, wide=5.0, inset=2.6):
        for name, a, hand in names:
            road_wheel(self.m, name, (hand * (self.half - inset), self.r, a), self.r, wide, hub=(188, 190, 194), sides=16)

    # ---------------------------------------------- what is under and behind

    def telaio(self, z0, z1, y, tank=None, guards=None):
        """The frame: two rails with their cross pieces, the tank on the right at a z, the bars on the sides between two z that keep people from the wheels."""
        m, h = self.m, self.half
        iron = m.where.setdefault("telaio", m.region(6, 40, lambda i, j: shade((40, 41, 45), 0.8 if j % 10 == 0 else 1.1 if i in (0, 5) else 1.0)))
        for s in (1, -1):
            sbarra(m, "body", "telaio", (s * h * 0.42, y - 1.6, z0), (s * h * 0.42, y - 1.6, z1), 2.0, 3.2, iron)
        for z in [z0 + (z1 - z0) * q / 5 for q in range(1, 5)]:
            sbarra(m, "body", "traversa", (-h * 0.42, y - 1.6, z), (h * 0.42, y - 1.6, z), 1.6, 2.2, self.dark, False)
        for a in self.axles[1:]:
            tornio(m, "body", "assale", (-h + 5, self.r, a), (1, 0, 0), [(0, 1.2), (h - 9, 1.4), (h - 7.4, 3.0), (h - 2.6, 3.0), (h - 1, 1.4), (2 * h - 10, 1.2)], 8, self.dark)
        if tank is not None:
            metal = m.where.setdefault("serbatoio", m.region(24, 12, lambda i, j: shade((166, 172, 178), 0.72 if j in (3, 8) else 1.0 - 0.012 * abs(i - 12))))
            tornio(m, "body", "serbatoio", (h - 4.4, y - 4.6, tank), (0, 0, 1), [(0, 2.6), (0.6, 3.5), (15.4, 3.5), (16, 2.6)], 10, metal, (self.chrome, self.chrome))
            m.box("body", "batterie", (-h + 1, y - 7.4, tank + 2), (6, 6, 10), lambda side, i, j, a, b: shade((56, 58, 62), 0.7 if j % 3 == 2 and side != "up" else 1.0))
        if guards:
            bars = m.where.setdefault("paracicli", m.swatch((158, 164, 168)))
            for s in (1, -1):
                for q in (0.6, 3.6):
                    sbarra(m, "body", "paracicli", (s * (h - 0.4), y - 7.6 + q, guards[0]), (s * (h - 0.4), y - 7.6 + q, guards[1]), 0.6, 1.7, bars)

    def parafanghi(self, colour=None):
        """The guards over the wheels behind, where the load is higher than they are."""
        m, inner = self.m, self.dark
        for a in self.axles[1:]:
            for s in (1, -1):
                parafango(m, "body", "parafango", s * (self.half - 2.8), 6.2, (a, self.r), self.r + 1.2, 4, 176, colour or self.rubber, inner, 7, 0.4, 0.2)

    def coda(self, z, y, plate=True, chevrons=True):
        """What is under the tail: the bar with its red and white stripes, the lamps, the plate, the flaps behind the wheels."""
        m, h = self.m, self.half
        bar = m.region(int(h * 4), 8, lambda i, j: (shade((206, 44, 36), 1.0) if ((i - j) // 6) % 2 else WHITE) if chevrons else shade(PLASTIC, 1.2 if j == 0 else 0.9))
        m.flat("body", "barra_dietro", [(-h + 1, y, z + 0.9), (h - 1, y, z + 0.9), (h - 1, y - 3, z + 0.9), (1 - h, y - 3, z + 0.9)], bar, towards=(0, y, 999))
        sbarra(m, "body", "barra_dietro", (-h + 1, y - 1.5, z), (h - 1, y - 1.5, z), 1.6, 3, self.rubber)
        lamps = m.where.setdefault("fanali", m.region(18, 7, lambda i, j: shade((70, 20, 20), 1.0) if j in (0, 6) or i in (0, 17) else AMBER if i > 12 else RED if i > 5 else (238, 236, 228), 0))
        for s in (1, -1):
            m.flat("body", "fanale", [(s * (h - 9.6), y + 3.8, z + 0.8), (s * (h - 1.0), y + 3.8, z + 0.8), (s * (h - 1.0), y + 0.6, z + 0.8), (s * (h - 9.6), y + 0.6, z + 0.8)], lamps, towards=(0, y, 999))
            m.box("body", "fanale_%d" % s, (s * (h - 5.3) - 4.5, y + 0.6, z - 0.4), (9, 3, 1), plain(PLASTIC), 0.1)
            m.box("body", "paraspruzzi_%d" % s, (s * (h - 3) - 3, 1.6, self.axles[-1] + self.r + 1.6), (6, int(self.r + 1), 1), lambda side, i, j, a, b: shade((36, 37, 40), 1.0), -0.3)
        if plate:
            targa(m, "body", 0, y + 2.2, z + 0.9, 1, 10, 2.4)


def cassone(m, z0, z1, y0, y1, h, side, back, front=None, top=(206, 208, 206), wave=0, bone="body", smusso=1.0):
    """The box of a lorry: side(hand, z, y) and back(x, y) are its drawings; wave makes the sides ripple as a curtain does; its upper edges are bevelled."""
    d, long_, tall = 2, z1 - z0, y1 - y0
    n = max(1, round(long_ / 5)) if wave else 1
    for hand in (1, -1):
        region = m.region(math.ceil(long_ * d), math.ceil(tall * d), lambda i, j, hand=hand: side(hand, z0 + (i + 0.5) / d, y1 - (j + 0.5) / d))
        out = lambda q: hand * (h + (wave if q % 2 else 0) * (0 < q < n))  # noqa: E731
        zs = [z0 + long_ * q / n for q in range(n + 1)]
        m.grid(bone, "cassa_fianco", [[(out(q), y1 - smusso, z) for q, z in enumerate(zs)], [(out(q), y0, z) for q, z in enumerate(zs)]], lambda p, r, q, region=region: region.at(q / n, (smusso / tall) if r == 0 else 1), towards=(hand * 999, (y0 + y1) / 2, (z0 + z1) / 2))
        edge = m.where.setdefault("orlo_cassa", m.swatch(shade(top, 0.95)))
        m.quad(bone, "cassa_orlo", [(hand * h, y1 - smusso, z0), (hand * h, y1 - smusso, z1), (hand * (h - smusso), y1, z1), (hand * (h - smusso), y1, z0)], [edge.middle()] * 4, inside=(0, y0, (z0 + z1) / 2))
    end = m.region(int(h * 4), math.ceil(tall * d), lambda i, j: back((i + 0.5) / d - h, y1 - (j + 0.5) / d))
    cut = lambda z: [(-h, y0, z), (-h, y1 - smusso, z), (smusso - h, y1, z), (h - smusso, y1, z), (h, y1 - smusso, z), (h, y0, z)]  # noqa: E731
    nose = m.swatch(front) if front else m.where.setdefault("cassa_davanti", m.swatch(shade(top, 0.8)))
    for z, region, way in ((z1, end, 999), (z0, nose, -999)):
        c = cut(z)
        at = lambda p: region.middle() if region.w <= 4 else region.at((p[0] + h) / (2 * h), (y1 - p[1]) / tall)  # noqa: E731
        for four in ((c[0], c[1], c[4], c[5]), (c[1], c[2], c[3], c[4])):
            m.quad(bone, "cassa_testa", four, [at(p) for p in four], towards=(0, y0 + 1, way))
    lid = m.where.setdefault("cassa_sopra", m.region(40, 40, lambda i, j: shade(top, 0.9 if j % 8 == 0 else 1.05)))
    m.flat(bone, "cassa_sopra", [(smusso - h, y1, z0), (h - smusso, y1, z0), (h - smusso, y1, z1), (smusso - h, y1, z1)], lid, towards=(0, 999, 0))
    m.quad(bone, "cassa_sotto", [(-h, y0, z0), (h, y0, z0), (h, y0, z1), (-h, y0, z1)], [m.where.setdefault("sotto", m.swatch((44, 45, 48))).middle()] * 4, towards=(0, -999, 0))


def sagoma(m, bone, group, profile, h, side, edges, x=0.0):
    """A solid with the same outline on both sides, h on each side of x: profile is a round of points (z, y), side(hand, z, y) its drawing, edges the pictures of the faces between one side and the other, one for each point
    (or one for all)."""
    zs, ys = [z for z, _ in profile], [y for _, y in profile]
    z0, z1, y0, y1 = min(zs), max(zs), min(ys), max(ys)
    mid = (sum(zs) / len(zs), sum(ys) / len(ys))
    for hand in (1, -1):
        region = m.region(math.ceil((z1 - z0) * 2), math.ceil((y1 - y0) * 2), lambda i, j, hand=hand: side(hand, z0 + (i + 0.5) / 2, y1 - (j + 0.5) / 2)) if callable(side) else side
        at = (lambda p: region.middle()) if region.w <= 4 else (lambda p: region.at((p[0] - z0) / (z1 - z0), (y1 - p[1]) / (y1 - y0)))
        n = len(profile)
        for q in range(1, n - 1, 2):
            four = [profile[0], profile[q], profile[q + 1], profile[q + 2] if q + 2 < n else profile[q + 1]]
            four = four if q + 2 < n else four[:3]
            m.quad(bone, group, [(x + hand * h, y, z) for z, y in four], [at(p) for p in four], towards=(hand * 999, mid[1], mid[0]))
    for q, (a, b) in enumerate(zip(profile, profile[1:] + profile[:1])):
        region = edges[q % len(edges)] if isinstance(edges, (list, tuple)) else edges
        if region is not None:
            m.flat(bone, group, [(x + h, a[1], a[0]), (x - h, a[1], a[0]), (x - h, b[1], b[0]), (x + h, b[1], b[0])], region, inside=(x, mid[1], mid[0]))


def botte(m, z0, z1, cy, rx, ry, paint, end, bone="body", group="cisterna", sides=7):
    """A tank that lies along the lorry: paint(hand, z, t) is its drawing, t how far up or down along the skin one is from its middle; its ends are round."""
    reach = math.pi * (rx + ry) / 4
    d = 2
    for hand in (1, -1):
        region = m.region(math.ceil((z1 - z0) * d), math.ceil(reach * 2 * d), lambda i, j, hand=hand: paint(hand, z0 + (i + 0.5) / d, reach - (j + 0.5) / d))
        angles = [math.pi / 2 - math.pi * q / (2 * sides) * 2 for q in range(sides + 1)]
        point = lambda t, z, f=1.0: (hand * rx * f * math.cos(t), cy + ry * f * math.sin(t), z)  # noqa: E731
        m.grid(bone, group, [[point(t, z) for t in angles] for z in (z0, z1)], lambda p, r, q: region.at(r, q / sides), inside=(0, cy, (z0 + z1) / 2))
        for z, way in ((z0, -1), (z1, 1)):
            rings = [[point(t, z + way * off, f) for t in angles] for off, f in ((0, 1), (1.6, 0.94), (3.0, 0.72), (3.8, 0.36))]
            m.grid(bone, group + "_fondo", rings, lambda p, r, q: end.at(0.5 + p[0] / (2 * rx), 0.5 - (p[1] - cy) / (2 * ry)), inside=(0, cy, z - way * 4))
            for a, b in zip(rings[-1], rings[-1][1:]):
                four = [a, b, (0, b[1], b[2]), (0, a[1], a[2])]
                m.quad(bone, group + "_fondo", four, [end.at(0.5 + p[0] / (2 * rx), 0.5 - (p[1] - cy) / (2 * ry)) for p in four], towards=(0, cy, z + way * 999))


def autopompa(colour, k):
    """The pumper of the fire brigade (phase 26 [VF-5]): the cab with two rows, the lockers with their shutters, the ladder on the roof, the pump behind. The institution has its name; the maker none."""
    m = Mesh(2601, 512, 512, 0.01)
    red, white, strip = hexc(colour), (238, 238, 234), (206, 226, 60)
    m.bone("body", (0, 0, 0))
    front, wall, back, axle, rear = -58, -12, 58, -38, 30
    lorry = Lorry(m, red, front, back, wall, half=20, floor=8, eaves=45, axles=(axle, rear), radius=7.8)
    seam = shade(red, 0.6)
    doors = ((front + 9.5, front + 25.5), (front + 27.5, wall - 3.5))
    label, big = "VIGILI DEL FUOCO", "115"

    def base(z, y):
        """The colours the whole truck has: grey below, a white band with a strip that shines, red above."""
        if y < 10.4:
            return shade(PLASTIC, 1.0 if y > 9 else 0.8)
        if 20.2 < y < 21.4:
            return strip if int(z * 1.4) % 7 else shade(strip, 0.86)
        if 21.4 <= y < 26.2:
            return white
        return shade(red, 1.05 - 0.004 * (45 - y))

    def cabside(hand, z, y):
        for a, b in doors:
            if a + 1.6 < z < b - 1.4 and 27.4 < y < 42:
                return None
            if a + 0.8 < z < b - 0.6 and 26.6 < y < 42.8:
                return BLACK
            if (abs(z - a) < 0.3 or abs(z - b) < 0.3) and 9 < y < 44:
                return seam
            if a < z < b and abs(y - 44) < 0.3:
                return seam
        # the number of the brigade on the door behind, in the white band
        if 21.4 <= y < 26.2:
            i, j = (z - (doors[1][0] + 2)) * 2, (25.7 - y) * 2
            if written(big, int(i), int(j), hand > 0, caratteri.larga(big)):
                return red
        return base(z, y)

    def nose(x, y):
        ax = abs(x)
        if y > 23.4:  # the windscreen in its rubber, the band over it
            if y < 43.8 and ax < 17.4 - 0.05 * max(0, y - 30):
                return None
            if y < 44.6 and ax < 18.4:
                return BLACK
            i, j = (x + caratteri.larga(label) / 4) * 2, (48 - y) * 2 - 0.5
            return shade(red, 1.03)
        if 15.2 < y < 19.6 and ax < 14:
            return shade(PLASTIC, 0.62) if int(y * 2) % 2 else shade(PLASTIC, 1.3)
        if 20.2 < y <= 23.4:
            i = int((caratteri.larga("POMPIERI") / 4 - x) * 2 + 0.5)
            j = int((23.2 - y) * 2)
            return white if y > 20.9 else strip
        return base(x, y)
    lorry.cab(cabside, nose)
    lorry.glass([(a + 1, b - 1, 27, 42.4) for a, b in doors])
    lockers = [(wall + 3.5, wall + 20), (wall + 21.6, rear - 10.6), (rear + 10.6, back - 2.4)]

    def side(hand, z, y):
        for a, b in lockers:
            low = 12.2
            if a < z < b and low < y < 41:
                if z < a + 0.8 or z > b - 0.8 or y > 40.2 or y < low + 0.6:
                    return (112, 116, 120)
                if low + 0.6 <= y < low + 1.8:
                    return (92, 96, 100) if abs(z - (a + b) / 2) < 2 else (188, 192, 196)
                slat = (y * 2) % 4
                return ((214, 217, 220), (196, 200, 204), (178, 182, 187), (142, 147, 153))[int(slat)]
        if a_over(z) and 26.6 < y < 41:
            i, j = (z - (rear - 9)) * 2, (35.4 - y) * 2
            return shade(red, 1.0) if not written(big, int(i) - 8, int(j), hand > 0, caratteri.larga(big)) else white
        if y > 41.4:
            wide = caratteri.larga(label)
            i, j = (z - (wall + back) / 2) * 2 + wide / 2, (45.2 - y) * 2
            return white if written(label, int(i), int(j), hand > 0, wide) else shade(red, 1.02)
        return base(z, y)
    a_over = lambda z: abs(z - rear) < 10  # noqa: E731

    def tail(x, y):
        ax = abs(x)
        if 16.6 < ax <= 17.4 and 12 < y < 26 or ax > 17.4 and (11.4 < y <= 12 or 26 <= y < 26.6):
            return BLACK
        if ax > 17.4 and 12 < y < 26:
            return AMBER if y > 21.5 else (240, 238, 230) if y < 15 else RED
        if ax < 13 and 13 < y < 39:  # the pump: gauges, valves, the two mouths of the water
            if ax > 12.2 or y > 38.2 or y < 13.8:
                return (112, 116, 120)
            for gx, gy in ((-6, 33), (0, 34), (6, 33)):
                far = math.hypot(x - gx, y - gy)
                if far < 2.4:
                    return (30, 30, 34) if far > 1.9 or abs((x - gx) - 0.6 * (y - gy)) < 0.3 and y > gy else (236, 236, 230)
            for gx, gy in ((-7, 19), (7, 19)):
                far = math.hypot(x - gx, y - gy)
                if far < 3.4:
                    return (60, 62, 66) if far > 2.8 else (188, 160, 70) if far > 1.6 else (30, 30, 34)
            if 25 < y < 27.6 and ax < 9 and int((x + 9) * 0.8) % 3 == 0:
                return (190, 40, 34)
            return (170, 174, 178)
        if y < 12:
            return (200, 40, 34) if int((x - y) / 3) % 2 else white
        return base(0, y)
    lorry.trailer(side, tail, 46)
    lorry.wells()
    lorry.furniture()
    # over the windscreen, in the drawing of the front: read by who comes the other way
    tag = m.region(caratteri.larga(label) + 6, 11, lambda i, j: white if caratteri.punto(label, i - 3, j - 2) else shade(red, 0.9))
    wide = (caratteri.larga(label) + 6) / 5.2
    m.flat("body", "scritta_fronte", [(wide, 22.9, front - 0.35), (-wide, 22.9, front - 0.35), (-wide, 18.8, front - 0.35), (wide, 18.8, front - 0.35)], tag, towards=(0, 20, -400))
    m.flat("body", "scritta_dietro", [(-wide, 45.2, back + 0.1), (wide, 45.2, back + 0.1), (wide, 41.0, back + 0.1), (-wide, 41.0, back + 0.1)], tag, towards=(0, 40, 400))
    plate = m.region(22, 6, lambda i, j: (40, 40, 44) if 1 < j < 5 and i % 3 != 0 and 7 < i < 20 and i not in (12, 13) else (190, 30, 30) if i < 5 and 0 < j < 5 else WHITE, 0)
    m.flat("body", "targa", [(4.5, 12.4, front - 1.65), (-4.5, 12.4, front - 1.65), (-4.5, 10, front - 1.65), (4.5, 10, front - 1.65)], plate, towards=(0, 11, -400))
    m.flat("body", "targa", [(-4.5, 11.4, back + 0.1), (4.5, 11.4, back + 0.1), (4.5, 9, back + 0.1), (-4.5, 9, back + 0.1)], plate, towards=(0, 11, 400))
    # the row behind in the cab
    m.box("body", "panca", (-16, 13, wall - 13), (32, 5, 8), plain((58, 62, 74)))
    m.box("body", "panca_schienale", (-16, 17, wall - 6), (32, 14, 2), lambda side_, i, j, a, b: shade((58, 62, 74), 0.84 if i % 11 == 0 else 1.0))
    # -- the roof: the bar of lights, two lamps behind, the ladder on its cradle, a box
    alight = lambda side_, i, j, a, b: (60, 62, 68) if side_ == "down" or j == b - 1 else BLUE_SPARK if side_ != "up" and i % 5 == 2 and j == 0 else BLUE  # noqa: E731
    for name, x in (("lampo_destro", 5), ("lampo_sinistro", -16)):
        m.bone(name, (0, 48, front + 14), "body")
        m.box(name, name + "_acceso", (x, 47.4, front + 12), (11, 3, 4), alight)
    for name, x, on in (("lampo_destro", 5, 0), ("lampo_sinistro", -16, 0)):  # the same when it is dark, always there
        m.box("body", name + "_spento", (x, 47.4, front + 12), (11, 3, 4), lambda side_, i, j, a, b: (36, 58, 120), -0.15)
    m.box("body", "barra", (-5, 47.4, front + 12), (10, 3, 4), lambda side_, i, j, a, b: (226, 228, 230))
    for n, x in enumerate((-18, 15)):
        name = "lampo_destro" if n else "lampo_sinistro"
        m.box(name, "coda_%d_accesa" % n, (x, 46, back - 5), (3, 3, 3), alight)
        m.box("body", "coda_%d_spenta" % n, (x, 46, back - 5), (3, 3, 3), lambda side_, i, j, a, b: (36, 58, 120), -0.15)
    rail = m.region(60, 3, lambda i, j: (206, 210, 214) if j != 1 else (176, 180, 186), 0)
    rung = m.region(64, 14, lambda i, j: (198, 202, 206) if i % 6 in (0, 1) else None, 0)
    for x, high in ((-6, 49.4), (3, 50.2)):  # two lengths of ladder, one over the other
        for s in (x, x + 7.4):
            m.box("body", "scala_%d_%d" % (x, s), (int(s), int(high), wall + 6), (1, 2, 60), lambda side_, i, j, a, b: (206, 210, 214) if j == 0 else (170, 174, 180))
        for way in (1, -1):
            m.flat("body", "pioli", [(x + 0.8, high + 0.9 + way * 0.03, wall + 6), (x + 0.8, high + 0.9 + way * 0.03, wall + 66), (x + 7.6, high + 0.9 + way * 0.03, wall + 66), (x + 7.6, high + 0.9 + way * 0.03, wall + 6)], rung, towards=(0, 400 * way, 30))
    for z in (wall + 14, wall + 54):
        m.box("body", "culla_%d" % z, (-8, 46, z), (20, 3, 2), plain((112, 116, 120)))
    hose = m.region(40, 6, lambda i, j: shade((186, 56, 44), 0.8 if j % 3 == 0 else 1.0))
    m.tube("body", "naspo", [((-14, 49, back - 16), (0, 3, 0), (0, 0, 3)), ((-9, 49, back - 16), (0, 3, 0), (0, 0, 3))], 12, hose, (m.swatch((60, 62, 66)), m.swatch((60, 62, 66))))
    lorry.crew("#24303E")
    lorry.wheels((("wheel_fl", axle, -1), ("wheel_fr", axle, 1), ("wheel_rl", rear, -1), ("wheel_rr", rear, 1)))
    return m


# ---------------------------------------------------------------- the big ones: the lorry with the curtains, the tank, the articulated lorry of the port

WHITE_COAT = (236, 236, 232)
CREWS = [dict(skin="#E0B48E", hair="#3A2A20"), dict(skin="#CFA078", hair="#6A6A6C", moustache=True), dict(skin="#B88660", hair="#241C18"), dict(skin="#E6BE98", hair="#7A4E28", moustache=True)]
STEEL_SHEET = (176, 180, 184)


def telo(colour, z0, y0, y1):
    """The curtain of a lorry drawn tight: its folds, the straps with their buckles, the rails above and below."""
    def paint(hand, z, y):
        a = (z - z0) % 5
        if y > y1 - 1.4 or y < y0 + 1.2:
            return shade(STEEL_SHEET, 1.05 if y > y1 - 0.6 else 0.86)
        if a < 0.9:
            if y0 + 3.0 < y < y0 + 5.4:
                return (52, 54, 58) if 3.4 < y - y0 < 5.0 else shade(STEEL_SHEET, 1.1)
            return shade(colour, 0.72)
        fold = 0.05 * math.cos((a - 0.9) / 4.1 * 2 * math.pi)
        return shade(colour, 1.0 + fold + 0.05 * (y - y0) / (y1 - y0) - 0.02)
    return paint


def porte(h, y0, y1, colour=STEEL_SHEET):
    """The two doors behind, with their hinges, the rods that hold them shut and their handles."""
    def paint(x, y):
        a = abs(x)
        if a > h - 0.8 or y > y1 - 0.9 or y < y0 + 0.9 or a < 0.3:
            return shade(colour, 0.7)
        if a > h - 2.0 and int((y - y0) / 6) % 2 == 0 and (y - y0) % 6 < 2.4:
            return (70, 72, 76)
        for rod in (3.4, h * 0.62):
            if abs(a - rod) < 0.5:
                return shade((120, 124, 128), 1.1 if a < rod else 0.85)
            if 0 < a - rod < 4 and abs(y - (y0 + (y1 - y0) * 0.32)) < 0.5:
                return (60, 62, 66)
        if y0 + 1.6 < y < y0 + 3.2:
            return (206, 44, 36) if int(a / 3) % 2 else WHITE
        return shade(colour, 1.0 + 0.04 * ((y - y0) / (y1 - y0)))
    return paint


def grande(m, colour, back, band=None, coat=WHITE_COAT, sill=36, eaves=56, axles=(-50, 34, 51), front=-66, wall=-38, half=19.4, door=None):
    """The high cab of the big lorries, painted with a band of the colour of what they carry."""
    lorry = Lorry(m, coat, front, back, wall, half=half, floor=11, eaves=eaves, axles=axles, radius=8, sill=sill, rake=4.6)
    seam, a, b = shade(coat, 0.66), front + 10, wall - 4

    def base(x, y):
        if y < 13:
            return shade(PLASTIC, 0.95)
        if band and sill - 6.4 < y < sill - 3.2:
            return band
        return shade(coat, 1.03 - 0.003 * (eaves - y))

    def side(hand, z, y):
        seen = lorry.portiera(z, y, a, b, seam)
        if seen is not False:
            return seen
        if door and door(hand, z, y):
            return door(hand, z, y)
        return base(z, y)
    lorry.cab(side, lorry.muso(base, (14, 17, 7.4)))
    lorry.glass([(a + 1, b - 1, sill + 3, eaves - 2.6)])
    lorry.wells()
    lorry.furniture()
    targa(m, "body", 0, 14.2, front - 1.65, -1, 10, 2.3)
    return lorry


def autocarro(colour, k):
    """The lorry of who carries goods to the ferry: eight metres, the high cab, the box with the curtains of one colour drawn tight. No brand, no name."""
    m = Mesh(2611, 512, 512, 0.01)
    c = hexc(colour)
    m.bone("body", (0, 0, 0))
    lorry = grande(m, c, 64, c)
    cassone(m, -35.4, 63.4, 18.4, 60, 20, telo(c, -35.4, 18.4, 60), porte(20, 18.4, 60), wave=0.3)
    sagoma(m, "body", "deflettore", [(-58, 57.6), (-50, 61.6), (-40, 63.4), (-39, 63.4), (-39, 57.6)], 15.5, m.swatch(shade(WHITE_COAT, 0.95)), m.swatch(WHITE_COAT))
    lorry.telaio(-40, 63, 18.4, -30, (-12, 23))
    lorry.parafanghi()
    lorry.coda(63.4, 14.4)
    lorry.crew("#5B6E8C", **CREWS[k % 4])
    lorry.wheels([("wheel_%s%s" % (a, s), z, h) for a, z in (("f", -50), ("r", 34)) for s, h in (("l", -1), ("r", 1))] + [("wheel_rl2", 51, -1), ("wheel_rr2", 51, 1)], 6.0, 3.2)
    return m


def scritta(text, z, t, middle, hand, px=2.0, up=3.5):
    """Whether a point of a flank is ink of a line written round a middle z, its middle at t = 0."""
    wide = caratteri.larga(text) / px
    return lettera(text, z, t, middle - wide / 2, up / px, hand, px)


def cisterna(colour, k):
    """The tank lorry that goes from the town to the villages: a round tank with its walkway, the hatches, the ladder, the valves behind; what it carries is written along both sides. The one of the Protezione civile has a blue
    cab, a blue and a yellow band and the amber lamp. No brand."""
    m = Mesh(2612, 512, 512, 0.01)
    c, steel, yellow = hexc(colour), (188, 194, 198), (242, 197, 24)
    coat, tank = (c if k == 0 else WHITE_COAT), (WHITE_COAT if k in (0, 3) else steel)
    m.bone("body", (0, 0, 0))
    lorry = grande(m, c, 64, yellow if k == 0 else c, coat, sill=34, eaves=53)
    words = old.TANKS[k]

    def skin(hand, z, t):
        if scritta(words, z, t, 14, hand):
            return c
        if -9.6 < t < -6.6:
            return c
        if k == 0 and -11.2 < t < -9.6:
            return yellow
        if (z + 34) % 24 < 0.7:
            return shade(tank, 0.84)  # the welds
        return shade(tank, 1.02 + 0.008 * t)
    end = m.region(36, 32, lambda i, j: shade(tank, 0.86 + 0.16 * (1 - j / 32)))
    botte(m, -31.5, 58, 34.2, 18.2, 15.6, skin, end)
    lorry.telaio(-40, 62, 18.0, -30, (-12, 23))
    iron = m.swatch((72, 76, 80))
    for z in (-22, 6, 34, 52):  # the saddles it lies on
        sagoma(m, "body", "sella", [(z - 1.4, 24), (z + 1.4, 24), (z + 1.4, 17), (z - 1.4, 17)], 14.5, iron, iron)
    grid = m.region(12, 80, lambda i, j: shade((126, 132, 136), 1.14 if (i + j) % 2 else 0.8))
    m.flat("body", "passerella", [(4.4, 50.6, -28), (-4.4, 50.6, -28), (-4.4, 50.6, 55), (4.4, 50.6, 55)], grid, towards=(0, 999, 0))
    for s in (1, -1):
        asta(m, "body", "corrimano", [(s * 4.6, 50.2, -28), (s * 4.6, 52.8, -26.8), (s * 4.6, 52.8, 53.8), (s * 4.6, 50.2, 55)], 0.32, m.where.setdefault("corrimano", m.swatch((150, 156, 160))), 4, False)
    lid = m.region(14, 14, lambda i, j: shade((158, 164, 168), 0.7 if 5.6 < math.hypot(i - 6.5, j - 6.5) < 6.4 or i == 7 and j < 5 else 1.05))
    for z in (-14, 13, 40):
        tornio(m, "body", "boccaporto", (0, 50.4, z), (0, 1, 0), [(0, 3.4), (1.8, 3.4), (2.2, 3.0)], 12, m.where["corrimano"], (None, lid))
    rung = m.region(12, 72, lambda i, j: (140, 146, 150) if i in (0, 1, 10, 11) or j % 8 in (3, 4) else None, 0)
    for way in (1, -1):
        m.flat("body", "scaletta", [(8, 52, 62.6 + way * 0.05), (14, 52, 62.6 + way * 0.05), (14, 15, 62.6 + way * 0.05), (8, 15, 62.6 + way * 0.05)], rung, towards=(11, 30, 62.6 + way * 999))
    lorry.parafanghi()
    lorry.coda(62, 13.6)
    brass, red = m.swatch((188, 160, 70)), m.swatch((190, 40, 36))
    for x in (-8, 0):  # the mouths of the tank with the wheels that open them
        tornio(m, "body", "valvola", (x, 19.4, 59), (0, -0.2, 1), [(0, 1.8), (2.6, 1.8), (2.8, 2.4), (4.4, 2.4)], 10, m.where["corrimano"], (None, brass))
        tornio(m, "body", "volantino", (x, 23.4, 60.4), (0, 1, 0.2), [(0.3, 1.6), (0, 2.1), (0.3, 2.5), (0.6, 2.1), (0.3, 1.6)], 10, red)
        asta(m, "body", "volantino", [(x, 20.4, 60.2), (x, 23.8, 60.5)], 0.35, brass, 5)
    hose = m.region(6, 12, lambda i, j: shade((44, 46, 50), 0.7 if j % 3 == 0 else 1.1))
    for n in range(3):  # the hose rolled up in its cradle on the left
        tornio(m, "body", "tubo_arrotolato", (-17.6 + 1.3 * n, 13.2, 8), (1, 0, 0), [(0.65, 2.6), (0, 3.3), (0.65, 4.0), (1.3, 3.3), (0.65, 2.6)], 12, hose)
    lamp = m.region(24, 6, lambda i, j: NIENTE if k else (255, 206, 120, 254) if i % 6 == 2 else AMBER, 0)
    for s in (1, -1):
        tornio(m, "body", "lampeggiante", (s * 6.4, 54.6, -54), (0, 1, 0), [(0, 1.9), (2.2, 1.7), (2.9, 0.8)], 10, lamp, (None, m.region(4, 4, NIENTE if k else AMBER, 0)))
    m.box("body", "lampeggiante_base", (-8, 54.2, -56), (16, 1, 4), lambda side, i, j, w, h: NIENTE if k else (52, 54, 58))
    lorry.crew("#D8CC3C" if k == 0 else "#5B6E8C", **CREWS[(k + 1) % 4])
    lorry.wheels([("wheel_%s%s" % (a, s), z, h) for a, z in (("f", -50), ("r", 34)) for s, h in (("l", -1), ("r", 1))] + [("wheel_rl2", 51, -1), ("wheel_rr2", 51, 1)], 6.0, 3.2)
    return m


def camion_porto(colour, k):
    """The lorry of the port: the tractor unit with its high roof, the semi-trailer with the curtains drawn tight, its legs folded up, three axles. Fourteen metres. No brand, no name."""
    m = Mesh(2613, 1024, 512, 0.01)
    c = hexc(colour)
    m.bone("body", (0, 0, 0))
    lorry = grande(m, c, -38, c, axles=(-101, -62), front=-113, wall=-84, half=18.6)
    lorry.telaio(-86, -42, 17.6, -82)
    lorry.parafanghi()
    sagoma(m, "body", "deflettore", [(-105, 57.6), (-99, 65), (-90, 73), (-85, 75), (-85, 57.6)], 15.5, m.swatch(shade(WHITE_COAT, 0.95)), m.swatch(WHITE_COAT))
    iron = m.swatch((44, 45, 49))
    sagoma(m, "body", "ralla", [(-70, 17.6), (-54, 17.6), (-52, 19.6), (-72, 19.6)], 8, iron, iron)
    for x in (-3.4, 0, 3.4):  # the pipes between the two
        asta(m, "body", "tubi", [(x, 26, -84), (x * 1.4, 22, -82.6), (x, 27, -80.4)], 0.42, m.where.setdefault("tubo_%d" % (x > 0), m.swatch(((196, 50, 40), (60, 90, 170))[x > 0])), 5, False)
    # -- the semi-trailer
    z0, z1, y0, y1 = -80, 114, 20.4, 80
    cassone(m, z0, z1, y0, y1, 20, telo(c, z0, y0, y1), porte(20, y0, y1), wave=0.3)
    rails = m.where["telaio"]
    for s in (1, -1):
        sbarra(m, "body", "telaio_rimorchio", (s * 8.4, 18.4, -52), (s * 8.4, 18.4, 113), 2.2, 4.0, rails)
        sbarra(m, "body", "zampa", (s * 12.4, 20, -37), (s * 12.4, 6.4, -37), 2.4, 2.4, m.where["corrimano" if "corrimano" in m.where else "serbatoio"])
        m.box("body", "zampa_piede_%d" % s, (s * 12.4 - 2, 5.4, -39.5), (4, 1, 5), plain((90, 94, 98)))
        for q in (0.4, 3.6, 6.8):
            sbarra(m, "body", "paracicli", (s * 19.4, 10.6 + q, -24), (s * 19.4, 10.6 + q, 56), 0.6, 1.8, m.where.setdefault("paracicli", m.swatch((158, 164, 168))))
    m.box("body", "cassetta_attrezzi", (13, 11, -20), (6, 8, 14), lambda side, i, j, w, h: shade((70, 74, 78), 0.7 if side == "right" and (j in (0, h - 1) or i in (0, w - 1)) else 1.0))
    # what a lorry has under its tail, for the trailer
    tail = Lorry(m, c, -113, z1, -84, half=20, floor=11, eaves=56, axles=(-101, 70, 87, 104), radius=8, sill=36)
    for a in tail.axles[1:]:
        tornio(m, "body", "assale", (-15, 8, a), (1, 0, 0), [(0, 1.2), (12, 1.4), (13, 2.6), (17, 2.6), (18, 1.4), (30, 1.2)], 8, iron)
    tail.parafanghi()
    tail.coda(z1, 15.6)
    lorry.crew("#6A6A5C", **CREWS[k % 4])
    for name, a in (("anteriore", -101), ("motrice", -62), ("rimorchio_0", 70), ("rimorchio_1", 87), ("rimorchio_2", 104)):
        for s, hand in (("l", -1), ("r", 1)):
            (lorry if a < 0 else tail).wheels([("wheel_%s_%s" % (s, name), a, hand)], 6.0, 3.0)
    return m


# ---------------------------------------------------------------- the ones of the city: a lower cab, two metres high

def medio(m, coat, back, axles, side_=None, seam=None, face=None, wall=-28, grille=(11.5, 7.4, 2.4), sill=18.6):
    """The low cab of the lorries of the city: side_(hand, z, y) and face(x, y) may add something to the paint."""
    lorry = Lorry(m, coat, -54, back, wall, half=17, floor=6.6, eaves=32, axles=axles, radius=5.4, sill=sill, rake=3.8)
    a, b, seam = -44.4, wall - 1.2, seam or shade(coat, 0.64)

    def base(z, y):
        return shade(PLASTIC, 0.95) if y < 8 else shade(coat, 1.04 - 0.004 * (32 - y))

    def side(hand, z, y):
        seen = lorry.portiera(z, y, a, b, seam)
        if seen is not False:
            return seen
        more = side_(hand, z, y) if side_ and y >= 8 else None
        return more if more is not None else base(z, y)

    def nose(x, y):
        more = face(x, y) if face and y >= 8 else None
        return more if more is not None else base(0, y)
    lorry.cab(side, lorry.muso(nose, grille))
    lorry.glass([(a + 1, b - 1, sill + 3, 29.6)])
    lorry.wells()
    lorry.furniture(mirror=7, steps=False)
    targa(m, "body", 0, 9.4, -55.65, -1, 8.4, 1.9)
    return lorry


def girofaro(m, bone, at, colour=AMBER, r=1.9):
    """The lamp that turns on a roof, in a bone that goes round: half of it shines more."""
    x, y, z = at
    m.bone(bone, (x, y + 1, z), "body")
    glow = m.region(16, 6, lambda i, j: (255, 214, 140, 254) if i < 4 and 0 < j < 5 else colour if i < 9 else shade(colour, 0.66), 0)
    tornio(m, bone, bone, at, (0, 1, 0), [(0, r), (r * 1.2, r * 0.9), (r * 1.6, r * 0.45)], 8, glow, (None, m.swatch(shade(colour, 0.9))))
    tornio(m, "body", bone + "_base", (x, y - 0.8, z), (0, 1, 0), [(0, r * 1.25), (0.8, r * 1.15)], 8, m.where.setdefault("nero", m.swatch((44, 45, 49))), (None, m.where["nero"]))


def barra_luci(m, y, z, x=(3, -9)):
    """The bar of two amber lamps on a roof: the bones luce_dx and luce_sx, that go on and off in turn; dark when they are off."""
    m.box("body", "barra_base", (-10.5, y, z - 2.5), (21, 1, 5), plain((44, 45, 49)))
    m.box("body", "barra_mezzo", (-2.5, y + 1, z - 2), (5, 2, 4), plain((214, 216, 218)))
    for name, x0 in (("luce_dx", x[0]), ("luce_sx", x[1])):
        m.box("body", name + "_spenta", (x0 + 0.1, y + 1, z - 2), (6, 2, 4), lambda *_: (132, 84, 34), -0.12)
        m.bone(name, (x0 + 3, y + 1, z), "body")
        m.box(name, name, (x0, y + 1, z - 2), (6, 2, 4), lambda side, i, j, w, h: (255, 214, 140, 254) if side in ("front", "back") and i % 3 == 1 and j == 0 else AMBER, 0.08)


def autobotte(colour, k):
    """The water tanker of the Protezione civile: the low cab in blue with its yellow band, a white tank with the name along both sides (the institution has its own name; no emblem), the lamp that turns, the valve behind with the
    hose the water comes out of."""
    m = Mesh(2621, 512, 512, 0.012)
    blue, yellow, white, z1 = hexc("#1F4E9C"), hexc("#F2C518"), (240, 241, 238), 44
    m.bone("body", (0, 0, 0))
    lorry = medio(m, blue, z1, (-40, 26), lambda hand, z, y: yellow if 14.0 < y < 15.8 else white if 13.0 < y <= 14.0 else None)
    words = "PROTEZIONE CIVILE"

    def skin(hand, z, t):
        if scritta(words, z, t, 9, hand):
            return blue
        if -7.4 < t < -4.8:
            return blue
        if -8.8 < t < -7.4:
            return yellow
        return shade(white, 0.86) if (z + 24) % 22 < 0.7 else shade(white, 1.0 + 0.008 * t)
    end = m.region(30, 26, lambda i, j: shade(white, 0.88 + 0.12 * (1 - j / 26)))
    botte(m, -22.4, 40.4, 24, 15.4, 13.2, skin, end)
    lorry.telaio(-30, 43, 11.4, None, (-20, 16))
    iron = m.swatch((66, 70, 74))
    for z in (-16, 6, 32):
        sagoma(m, "body", "sella", [(z - 1.2, 16), (z + 1.2, 16), (z + 1.2, 10.6), (z - 1.2, 10.6)], 11.5, iron, iron)
    m.flat("body", "passerella", [(3.4, 37.5, -20), (-3.4, 37.5, -20), (-3.4, 37.5, 38), (3.4, 37.5, 38)], m.region(10, 60, lambda i, j: shade((130, 136, 140), 1.14 if (i + j) % 2 else 0.8)), towards=(0, 999, 0))
    grey = m.swatch((150, 156, 160))
    for z in (-6, 22):
        tornio(m, "body", "boccaporto", (0, 37.2, z), (0, 1, 0), [(0, 2.9), (1.4, 2.9), (1.8, 2.5)], 10, grey, (None, grey))
    rung = m.region(10, 50, lambda i, j: (140, 146, 150) if i in (0, 1, 8, 9) or j % 7 in (3, 4) else None, 0)
    for way in (1, -1):
        m.flat("body", "scaletta", [(6, 37, 44.4 + way * 0.05), (11, 37, 44.4 + way * 0.05), (11, 9, 44.4 + way * 0.05), (6, 9, 44.4 + way * 0.05)], rung, towards=(8, 20, 44.4 + way * 999))
    lorry.parafanghi(m.swatch(blue))
    lorry.coda(z1 - 1.2, 8.8)
    girofaro(m, "lampeggiante", (0, 35.2, -39))
    # -- the valve, the hose that swings a little, the water
    brass, red = m.swatch((188, 160, 70)), m.swatch((190, 40, 36))
    tornio(m, "body", "valvola", (0, 14.6, 42.6), (0, -0.25, 1), [(0, 1.5), (2.2, 1.5), (2.4, 2.1), (3.6, 2.1)], 10, grey, (None, brass))
    tornio(m, "body", "volantino", (0, 18.2, 44.4), (0, 1, 0.2), [(0.25, 1.4), (0, 1.8), (0.25, 2.2), (0.5, 1.8), (0.25, 1.4)], 10, red)
    asta(m, "body", "volantino", [(0, 15.4, 43.8), (0, 18.6, 44.5)], 0.32, brass, 5)
    m.bone("tubo", (0, 13.4, 46.6), "body")
    asta(m, "tubo", "tubo", [(0, 13.8, 46.0), (0, 12.6, 47.6), (0, 9.4, 48.2), (0, 3.4, 48.2)], 0.95, m.region(6, 16, lambda i, j: shade((44, 46, 50), 0.7 if j % 3 == 0 else 1.15)), 8, False)
    tornio(m, "tubo", "tubo_bocca", (0, 3.8, 48.2), (0, -1, 0), [(0, 1.2), (1.2, 1.2)], 8, brass, (brass, brass))
    m.bone("getto", (0, 2.6, 48.2), "tubo")
    asta(m, "getto", "getto", [(0, 2.6, 48.2), (0, 0.9, 48.3), (0, 0.1, 48.4)], [0.5, 0.62, 1.5], m.swatch((150, 200, 236, 200)), 8)
    lorry.crew("#E8C63A", mate=dict(skin="#B88660", hair="#241C18", shirt="#E8C63A"), **CREWS[1])
    lorry.wheels([("wheel_%s%d" % (s, n), a, hand) for n, a in enumerate((-40, 26)) for s, hand in (("l", -1), ("r", 1))], 4.6, 2.4)
    return m


def carro_attrezzi(colour, k):
    """The tow truck: the low cab in white with the red stripe, the bar of the amber lamps, the steel bed that slides back and tilts until its end touches the road, the winch with its cable. No brand, no telephone number."""
    m = Mesh(2622, 512, 512, 0.012)
    red, white, steel, rib = hexc("#C0302A"), (238, 238, 233), (118, 122, 128), (156, 160, 166)
    m.bone("body", (0, 0, 0))
    lorry = medio(m, white, 48, (-40, 30), lambda hand, z, y: red if 13.2 < y < 15.6 + max(0, (z + 44) * 0.12) else None, face=lambda x, y: red if 15.8 < y < 17.2 else None)
    barra_luci(m, 33.6, -38)
    lorry.telaio(-30, 46, 10.4)
    words, z0 = "SOCCORSO STRADALE", -22

    def skirt(hand, z, y):
        if lettera(words, z, y, z0 + 22.8 - caratteri.larga(words) / 6, 9.4, hand, 3):
            return red
        return shade(red, 0.9) if y < 5.2 else shade(white, 1.05 if y > 10.4 else 0.98)
    for hand in (1, -1):
        region = m.region(137, 21, lambda i, j, hand=hand: skirt(hand, z0 + (i + 0.5) / 3, 11 - (j + 0.5) / 3))
        m.flat("body", "fiancata", [(hand * 16.6, 11, z0), (hand * 16.6, 11, 23.6), (hand * 16.6, 4.2, 23.6), (hand * 16.6, 4.2, z0)] if hand > 0 else [(hand * 16.6, 11, z0), (hand * 16.6, 11, 23.6), (hand * 16.6, 4.2, 23.6), (hand * 16.6, 4.2, z0)], region, towards=(hand * 999, 8, 0))
        m.quad("body", "fiancata", [(hand * 16.6, 4.2, z0), (hand * 16.6, 4.2, 23.6), (hand * 12, 4.2, 23.6), (hand * 12, 4.2, z0)], [m.where["telaio"].middle()] * 4, towards=(0, -999, 0))
    lorry.parafanghi()
    # -- the bed, hinged at its front
    b0, y0, long_ = -24, 11, 72
    m.bone("pianale", (0, y0, b0), "body")
    top = m.region(68, 144, lambda i, j: shade(rib, 1.06) if j % 12 < 2 else shade(steel, 0.8 if i in (12, 13, 54, 55) else 1.05 if (i + j) % 7 else 0.94))
    m.flat("pianale", "piano", [(17, y0 + 2, b0), (-17, y0 + 2, b0), (-17, y0 + 2, b0 + long_), (17, y0 + 2, b0 + long_)], top, towards=(0, 999, 12))
    under = m.region(16, 36, lambda i, j: shade((70, 73, 78), 0.8 if j % 6 == 0 or i in (3, 12) else 1.0))
    m.flat("pianale", "piano_sotto", [(17, y0 + 0.4, b0), (-17, y0 + 0.4, b0), (-17, y0 + 0.4, b0 + long_), (17, y0 + 0.4, b0 + long_)], under, towards=(0, -999, 12))
    edge = m.region(72, 4, lambda i, j: (206, 226, 60) if j in (1, 2) and i % 12 < 7 else shade(steel, 0.9))
    for s in (1, -1):
        m.flat("pianale", "bordo", [(s * 17, y0 + 2, b0), (s * 17, y0 + 2, b0 + long_), (s * 17, y0 + 0.4, b0 + long_), (s * 17, y0 + 0.4, b0)], edge, towards=(s * 999, y0 + 1, 12))
        asta(m, "pianale", "sponda", [(s * 16.4, y0 + 2.6, b0 + 1), (s * 16.4, y0 + 2.6, b0 + long_ - 5), (s * 16.4, y0 + 2.0, b0 + long_ - 1)], 0.7, m.where.setdefault("rosso", m.swatch(red)), 6)
        sbarra(m, "pianale", "longherone", (s * 6.6, y0 - 0.4, b0 + 4), (s * 6.6, y0 - 0.4, b0 + long_ - 6), 1.8, 1.6, m.where["telaio"])
        lamps = posteriore(m, "stop", 7, 7)
        m.flat("pianale", "fanale", [(s * 16, y0 + 0.2, b0 + long_ + 0.1), (s * 11, y0 + 0.2, b0 + long_ + 0.1), (s * 11, y0 - 2.4, b0 + long_ + 0.1), (s * 16, y0 - 2.4, b0 + long_ + 0.1)], lamps, towards=(0, y0, 999))
    m.quad("pianale", "bordo", [(17, y0 + 2, b0 + long_), (-17, y0 + 2, b0 + long_), (-17, y0 - 2.6, b0 + long_), (17, y0 - 2.6, b0 + long_)], [m.where["telaio"].middle()] * 4, towards=(0, y0, 999))
    targa(m, "pianale", 0, y0 - 0.9, b0 + long_ + 0.15, 1, 9, 2.0)
    # the frame at the head of it, the winch with its drum, the cable to the hook
    pipe = m.swatch((214, 178, 40))
    asta(m, "pianale", "testata", [(16, y0 + 2, b0 + 0.8), (16, y0 + 9, b0 + 0.8), (14, y0 + 11.4, b0 + 0.8), (-14, y0 + 11.4, b0 + 0.8), (-16, y0 + 9, b0 + 0.8), (-16, y0 + 2, b0 + 0.8)], 0.8, pipe, 6)
    for x in (-8, 0, 8):
        asta(m, "pianale", "testata", [(x, y0 + 2, b0 + 0.8), (x, y0 + 11.4, b0 + 0.8)], 0.5, pipe, 5, False)
    cable = m.region(12, 10, lambda i, j: shade((168, 172, 178), 0.72 if j % 2 else 1.05))
    tornio(m, "pianale", "verricello", (-4.4, y0 + 4.8, b0 + 5), (1, 0, 0), [(0, 2.7), (0.6, 2.7), (0.6, 1.8), (8.2, 1.8), (8.2, 2.7), (8.8, 2.7)], 10, cable, (m.where["telaio"], m.where["telaio"]))
    m.box("pianale", "verricello_motore", (4.6, y0 + 2, b0 + 3), (4, 5, 4), plain((196, 60, 44)))
    asta(m, "pianale", "cavo", [(0, y0 + 3.2, b0 + 6.4), (0, y0 + 2.4, b0 + 20)], 0.2, m.where["telaio"], 4)
    asta(m, "pianale", "gancio", [(0, y0 + 2.5, b0 + 20), (0.9, y0 + 2.4, b0 + 21.4), (0, y0 + 2.4, b0 + 22.4), (-0.9, y0 + 2.4, b0 + 21.8)], 0.36, m.where["rosso"], 5)
    lorry.crew("#E8752A", mate=dict(skin="#CFA078", hair="#6A6A6C", shirt="#E8752A"), **CREWS[3])
    lorry.wheels([("wheel_fl", -40, -1), ("wheel_fr", -40, 1), ("wheel_rl", 30, -1), ("wheel_rr", 30, 1)], 4.6, 2.4)
    return m


CESTELLI = (("#E8752A", "ILLUMINAZIONE", "PUBBLICA"), ("#3C8A3E", "VERDE", "PUBBLICO"))


def cestello(colour, k):
    """The truck of the electricians of the public lighting, and that of who looks after the trees: the low cab in white with the band of the crew, its words on the boards of the bed, the arm in two pieces with the basket and who
    works in it, the lamp that turns."""
    m = Mesh(2623, 512, 512, 0.012)
    band, white, yellow = hexc(CESTELLI[k][0]), (240, 241, 238), hexc("#E9D24A")
    m.bone("body", (0, 0, 0))
    lorry = medio(m, white, 34, (-40, 16), lambda hand, z, y: band if 13.0 < y < 15.4 else None, face=lambda x, y: band if 15.8 < y < 17.2 else None)
    lorry.telaio(-30, 32, 10.4)
    z0, z1, y0, y1 = -26, 32, 11, 20.6
    # -- the bed: its floor, the boards with the words
    m.flat("body", "pianale", [(16, y0 + 0.2, z0), (-16, y0 + 0.2, z0), (-16, y0 + 0.2, z1), (16, y0 + 0.2, z1)], m.region(32, 58, lambda i, j: shade((134, 140, 146), 1.12 if (i + j) % 2 else 0.86)), towards=(0, 999, 0))
    m.quad("body", "pianale_sotto", [(16.6, y0 - 1.4, z0), (-16.6, y0 - 1.4, z0), (-16.6, y0 - 1.4, z1), (16.6, y0 - 1.4, z1)], [m.where["telaio"].middle()] * 4, towards=(0, -999, 0))
    words = " ".join(CESTELLI[k][1:])

    def board(hand, z, y):
        if y < 12.4:
            return band
        if lettera(words, z, y, 3 - caratteri.larga(words) / 5, 17.8, hand, 2.5):
            return shade(band, 0.86)
        return shade(white, 0.86) if y > 20 or y < 13 or z < z0 + 1 or z > z1 - 1 else white
    plain_ = m.swatch(shade(white, 0.9))
    for hand in (1, -1):
        region = m.region(145, 28, lambda i, j, hand=hand: board(hand, z0 + (i + 0.5) / 2.5, y1 - (j + 0.5) / 2.5))
        m.flat("body", "sponda", [(hand * 17, y1, z0), (hand * 17, y1, z1), (hand * 17, y0 - 1.4, z1), (hand * 17, y0 - 1.4, z0)], region, towards=(hand * 999, 15, 0))
        m.quad("body", "sponda", [(hand * 16.2, y1, z0), (hand * 16.2, y1, z1), (hand * 16.2, y0, z1), (hand * 16.2, y0, z0)], [plain_.middle()] * 4, towards=(0, 15, 0))
        m.quad("body", "sponda", [(hand * 17, y1, z0), (hand * 17, y1, z1), (hand * 16.2, y1, z1), (hand * 16.2, y1, z0)], [plain_.middle()] * 4, towards=(0, 999, 0))
    stripes = m.region(66, 20, lambda i, j: band if ((i + j) // 7) % 2 else white)
    for z, way in ((z1, 999), (z1 - 0.8, -999), (z0, -999), (z0 + 0.8, 999)):
        m.flat("body", "sponda_testa", [(-17, y1, z), (17, y1, z), (17, y0 - 1.4, z), (-17, y0 - 1.4, z)], stripes if z == z1 else plain_, towards=(0, 15, way))
    lorry.parafanghi()
    lorry.coda(z1 - 0.4, 9.0)
    girofaro(m, "lampeggiante", (0, 35.2, -39))
    # -- the turret, the two arms, the basket
    iron, steel, orange = m.swatch((66, 70, 74)), m.swatch((160, 166, 172)), m.region(6, 24, lambda i, j: shade(band, 0.8 if i in (0, 5) else 1.04))
    tornio(m, "body", "torretta", (0, 11, 15), (0, 1, 0), [(0, 6.4), (1.6, 6.4), (1.8, 4.6), (4.0, 4.2)], 12, iron, (None, steel))
    for s in (1, -1):
        sagoma_ = [(11.6, 14.6), (18.4, 14.6), (16.8, 18.0), (13.2, 18.0)]
        m.quad("body", "torretta_guancia", [(s * 2.7, y, z) for z, y in sagoma_], [orange.middle()] * 4, towards=(s * 999, 16, 15))
        m.quad("body", "torretta_guancia", [(s * 2.2, y, z) for z, y in sagoma_], [orange.middle()] * 4, towards=(0, 16, 15))
    m.bone("braccio_1", (0, 15, 15), "body")
    sbarra(m, "braccio_1", "braccio_1", (0, 15.6, 16.6), (0, 15.6, -20.4), 3.6, 3.2, orange)
    tornio(m, "braccio_1", "perno", (-2.6, 15, 15), (1, 0, 0), [(0, 1.0), (5.2, 1.0)], 8, iron, (iron, iron))
    asta(m, "braccio_1", "pistone", [(0, 13.4, 10), (0, 13.4, -4)], 0.8, steel, 6)
    m.bone("braccio_2", (0, 15.5, -19), "braccio_1")
    sbarra(m, "braccio_2", "braccio_2", (0, 18.8, -20.6), (0, 18.8, 12.6), 2.8, 2.6, m.region(6, 24, lambda i, j: shade(white, 0.8 if i in (0, 5) or j % 12 == 0 else 0.97)))
    tornio(m, "braccio_2", "perno", (-2.3, 17, -19.2), (1, 0, 0), [(0, 1.9), (4.6, 1.9)], 8, iron, (iron, iron))
    m.bone("cestello", (0, 18, 12), "braccio_2")
    w, ya, yb, za, zb = 4.4, 11.6, 19.8, 9.6, 17.4
    bars = m.region(18, 18, lambda i, j: shade(yellow, 1.05) if i in (0, 1, 16, 17) or j in (0, 1, 8, 9) or j > 14 else shade(yellow, 0.9) if i in (6, 11) else None, 0)
    for (xa, z_a), (xb, z_b) in (((w, za), (-w, za)), ((-w, zb), (w, zb)), ((w, zb), (w, za)), ((-w, za), (-w, zb))):
        mid = ((xa + xb) / 2, 15, (z_a + z_b) / 2)
        for f, way in ((1.0, 1), (0.96, -1)):
            four = [(x * f, y, 13.5 + (z - 13.5) * f) for x, y, z in ((xa, yb, z_a), (xb, yb, z_b), (xb, ya, z_b), (xa, ya, z_a))]
            m.flat("cestello", "cestello", four, bars, **({"inside": (0, 15, 13.5)} if way > 0 else {"towards": (0, 15, 13.5)}))
    for y, way in ((ya, -999), (ya + 0.2, 999)):
        m.quad("cestello", "cestello_fondo", [(w, y, za), (-w, y, za), (-w, y, zb), (w, y, zb)], [iron.middle()] * 4, towards=(0, way, 13))
    persona_ = dict(skin="#C99A72", hair="#3A2E26")
    work = hexc("#E8752A")
    m.box("cestello", "elettricista_gambe", (-2.6, 11.9, 12), (5, 6, 3), lambda side, i, j, a, b: yellow if j == 3 else (44, 52, 64), -0.1)
    m.box("cestello", "elettricista_busto", (-3, 17.8, 11.8), (6, 6, 3), lambda side, i, j, a, b: yellow if j in (1, 4) else work)
    m.box("cestello", "elettricista_testa", (-2.5, 23.8, 11), (5, 5, 5), lambda side, i, j, a, b: hexc(persona_["skin"]) if j > 1 and side != "back" else hexc(persona_["hair"]))
    casco(m, "cestello", (0, 23.8, 13.5), WHITE, False, 2.5)
    asta(m, "cestello", "elettricista_braccio", [(-3.4, 23, 13.3), (-4.2, 19.6, 12.6), (-3.4, 19.9, 9.8)], 0.95, m.swatch(work), 5)
    m.bone("braccio_operaio", (3, 26, 13), "cestello")
    asta(m, "braccio_operaio", "elettricista_braccio", [(3.4, 23.2, 13.3), (4.0, 26.4, 11.8), (3.0, 29.4, 11.4)], [1.05, 0.95, 0.8], m.swatch(work), 5)
    lorry.crew("#E8752A", **CREWS[2])
    lorry.wheels([("wheel_%s%d" % (s, n), a, hand) for n, a in enumerate((-40, 16)) for s, hand in (("l", -1), ("r", 1))], 4.6, 2.4)
    return m


def compattatore(colour, k):
    """The garbage truck of the door-to-door collection: «NETTEZZA DREPANO» (an invented company: Drepano is the old name of the town) on its green sides, the hopper behind with the lifter that takes a bin up and tips it, the bar
    of the amber lamps, the two who stand on the steps behind with a hand on the grip."""
    m = Mesh(2624, 512, 512, 0.012)
    green, band, orange, yellow, trousers = hexc("#2E7D46"), (238, 238, 233), hexc("#E8752A"), hexc("#E9D24A"), hexc("#2C3440")
    m.bone("body", (0, 0, 0))
    lorry = medio(m, green, 52, (-40, 16, 30), lambda hand, z, y: band if 13.0 < y < 15.0 else None, face=lambda x, y: band if 15.8 < y < 17.0 else None)
    barra_luci(m, 33.6, -38)
    lorry.telaio(-30, 44, 11.4, None, (-20, 7))
    words = "NETTEZZA DREPANO"
    z0, z1, y0, y1 = -26, 40, 11.6, 44

    def flank(hand, z, y):
        if lettera(words, z, y, 7 - caratteri.larga(words) / 4, 35.4, hand):
            return band
        if 24.4 < y < 27.2:
            return band
        if (z - z0) % 11 < 1.1:
            return shade(green, 1.16 if (z - z0) % 11 < 0.6 else 0.76)  # the ribs
        return shade(green, 0.8) if y > y1 - 1.4 or y < y0 + 1.4 else shade(green, 1.02)
    side = [m.region(132, 65, lambda i, j, hand=hand: flank(hand, z0 + (i + 0.5) / 2, y1 - (j + 0.5) / 2)) for hand in (1, -1)]
    top = m.region(20, 66, lambda i, j: shade(green, 1.14 if j % 11 else 0.85))
    out = m.swatch(shade(green, 0.92))
    # the body, a little rounder than a box: its sides bulge, its upper edges are cut
    sections = ((17.0, y0), (17.6, y0 + 8), (17.6, y1 - 8), (16.4, y1 - 2.4), (13.6, y1), (0, y1 + 0.5))
    for n, hand in enumerate((1, -1)):
        rows = [[(hand * x, y, z) for z in (z0, z1)] for x, y in sections]
        m.grid("body", "cassone", rows[:5], lambda p, r, c, n=n: side[n].at((p[2] - z0) / (z1 - z0), (y1 - p[1]) / (y1 - y0)), inside=(0, 28, 7))
        m.grid("body", "cassone_sopra", rows[4:], lambda p, r, c: top.at(0.5 - p[0] / 27.2, c), towards=(0, 999, 7))
        for z, way in ((z0, -999), (z1, 999)):
            for (xa, ya), (xb, yb) in zip(sections, sections[1:]):
                m.quad("body", "cassone_testa", [(hand * xa, ya, z), (hand * xb, yb, z), (0, yb, z), (0, ya, z)], [out.middle()] * 4, towards=(0, 28, way))
    m.quad("body", "cassone_sotto", [(17, y0, z0), (-17, y0, z0), (-17, y0, z1), (17, y0, z1)], [m.where["telaio"].middle()] * 4, towards=(0, -999, 0))
    lorry.parafanghi()
    # -- the hopper: its cheeks, the mouth with the plate that presses
    hazard = m.region(32, 6, lambda i, j: (206, 44, 36) if ((i + j) // 4) % 2 else WHITE)
    cheek = [(40, 42.6), (47, 42.0), (52.4, 35.4), (53.4, 24.6), (52.4, 9.0), (49.0, 6.6), (40, 9.4)]
    skin = lambda hand, z, y: shade(green, 0.74) if abs(math.hypot(z - 41, y - 24) - 9.6) < 0.4 else shade(green, 0.86 if y < 11 else 1.0)  # noqa: E731
    dark = m.swatch((26, 28, 30))
    for hand in (1, -1):
        region = m.region(28, 74, lambda i, j, hand=hand: skin(hand, 40 + (i + 0.5) / 2, 43 - (j + 0.5) / 2))
        at = lambda z, y: region.at((z - 40) / 14, (43 - y) / 37)  # noqa: E731
        for x, way, look in ((16.6, hand * 999, at), (14.6, 0, None)):
            for q in range(1, 6, 2):
                four = [cheek[0], cheek[q], cheek[q + 1]] + ([cheek[q + 2]] if q + 2 < 7 else [])
                m.quad("body", "tramoggia_guancia", [(hand * x, y, z) for z, y in four], [look(z, y) if look else out.middle() for z, y in four], towards=(way, 24, 46))
        for a, b in zip(cheek, cheek[1:]):
            m.quad("body", "tramoggia_guancia", [(hand * 16.6, a[1], a[0]), (hand * 14.6, a[1], a[0]), (hand * 14.6, b[1], b[0]), (hand * 16.6, b[1], b[0])], [m.where.setdefault("verde", m.swatch(shade(green, 1.1))).middle()] * 4, inside=(hand * 15.6, 24, 44))
    m.quad("body", "tramoggia_sopra", [(14.6, 42.6, 40), (-14.6, 42.6, 40), (-14.6, 42.0, 47), (14.6, 42.0, 47)], [m.where["verde"].middle()] * 4, towards=(0, 999, 44))
    m.quad("body", "tramoggia_sopra", [(14.6, 42.0, 47), (-14.6, 42.0, 47), (-14.6, 36.0, 51.8), (14.6, 36.0, 51.8)], [m.where["verde"].middle()] * 4, towards=(0, 60, 999))
    m.quad("body", "tramoggia_dentro", [(14.6, 36.0, 51.8), (-14.6, 36.0, 51.8), (-14.6, 33.0, 43.0), (14.6, 33.0, 43.0)], [dark.middle()] * 4, towards=(0, -999, 48))
    m.quad("body", "tramoggia_dentro", [(14.6, 33.0, 43.0), (-14.6, 33.0, 43.0), (-14.6, 15.0, 41.4), (14.6, 15.0, 41.4)], [dark.middle()] * 4, towards=(0, 24, 999))
    m.quad("body", "tramoggia_dentro", [(14.6, 15.0, 41.4), (-14.6, 15.0, 41.4), (-14.6, 17.4, 52.6), (14.6, 17.4, 52.6)], [dark.middle()] * 4, towards=(0, 999, 48))
    m.flat("body", "tramoggia_labbro", [(-14.6, 17.6, 52.8), (14.6, 17.6, 52.8), (14.6, 12.6, 52.6), (-14.6, 12.6, 52.6)], hazard, towards=(0, 15, 999))
    m.quad("body", "tramoggia_labbro", [(-14.6, 12.6, 52.6), (14.6, 12.6, 52.6), (14.6, 6.8, 49.2), (-14.6, 6.8, 49.2)], [out.middle()] * 4, towards=(0, 0, 999))
    steel = m.swatch((150, 156, 162))
    for s in (1, -1):  # the two pistons that press, the lamps up on the cheeks
        asta(m, "body", "pistone", [(s * 13.2, 41.0, 46.4), (s * 13.2, 26.0, 44.6)], 0.9, steel, 6)
        m.flat("body", "fanale", [(s * 16.4, 35.0, 52.9), (s * 14.0, 35.0, 52.9), (s * 14.0, 27.6, 53.6), (s * 16.4, 27.6, 53.6)], posteriore(m, "stop", 6, 14), towards=(0, 30, 999))
    targa(m, "body", 0, 9.6, 51.6, 1, 9, 2.0)
    # -- the steps, and the two who ride on them
    tread = lambda side_, i, j, w, h: shade((150, 154, 160), 1.15 if (i + j) % 2 and side_ == "up" else 0.9)  # noqa: E731
    for name, x, skin_, hair in (("operatore_dx", 13, "#C99A72", "#3A2A20"), ("operatore_sx", -13, "#B5835C", "#241C18")):
        s = 1 if x > 0 else -1
        m.box("body", "pedana_%d" % s, (x - 4, 4, 52.6), (8, 1, 6), tread, like=None if s > 0 else "pedana_1")
        asta(m, "body", "maniglia", [(s * 16.4, 25.6, 53.2), (s * 16.8, 25.6, 55.4), (s * 16.8, 19.4, 55.4), (s * 16.4, 19.4, 53.2)], 0.36, m.where.setdefault("giallo", m.swatch(yellow)), 5, False)
        m.bone(name, (x, 6, 54), "body")
        first = None if s > 0 else "operatore_dx"
        for part, at, size, paint in (("gambe", (x - 2.5, 5, 54), (5, 9, 3), lambda side_, i, j, w, h: (210, 214, 200) if j in (4, 5) else (40, 34, 30) if j == h - 1 else trousers), ("busto", (x - 3, 14, 53.6), (6, 7, 4), lambda side_, i, j, w, h: yellow if j in (2, 5) else orange),
                                      ("testa", (x - 2.5, 21, 53), (5, 5, 5), lambda side_, i, j, w, h: (40, 44, 52) if j < 2 or side_ == "up" else hexc(skin_) if side_ != "back" or j > 3 else hexc(hair))):
            m.box(name, name + "_" + part, at, size, paint, like=first and first + "_" + part)
        m.box(name, name + "_visiera", (x - 2.5, 23.6, 51.2), (5, 1, 2), plain((40, 44, 52)))
        asta(m, name, name + "_braccio", [(x + s * 3.6, 20, 55.2), (x + s * 4.6, 17.0, 56.4), (s * 16.8, 22.4, 55.4)], [1.15, 1.0, 0.9], m.where.setdefault("manica", m.swatch(orange)), 5)
        asta(m, name, name + "_braccio", [(x - s * 3.6, 20, 55.2), (x - s * 4.0, 15.4, 55.0), (x - s * 3.6, 12.4, 54.2)], [1.15, 1.0, 0.9], m.where["manica"], 5)
    # -- the lifter: two arms, the comb that takes the bin
    m.bone("sollevatore", (0, 10, 52), "body")
    for s in (1, -1):
        sbarra(m, "sollevatore", "braccio", (s * 6.4, 8.4, 52.8), (s * 6.4, 20.0, 53.8), 1.8, 1.8, steel)
    sbarra(m, "sollevatore", "traversa", (-7.6, 19.6, 54.4), (7.6, 19.6, 54.4), 1.6, 1.8, steel)
    for x in (-5, -2.5, 0, 2.5, 5):
        m.box("sollevatore", "pettine_%s" % x, (x - 0.5, 20, 54.6), (1, 2, 1), plain((170, 176, 182)))
    sbarra(m, "sollevatore", "culla", (-6.6, 9.0, 54.6), (6.6, 9.0, 54.6), 1.4, 1.6, steel)
    lorry.crew("#E8752A", **CREWS[0])
    lorry.wheels([("wheel_%s%d" % (s, n), a, hand) for n, a in enumerate((-40, 16, 30)) for s, hand in (("l", -1), ("r", 1))], 4.6, 2.4)
    return m
