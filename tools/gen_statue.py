#!/usr/bin/env python3
"""
The statues of the city, made of free faces (phase 15 [NC3-204, NC3-221, NC2-24]): first the outline, then the body in rings, last the cloth, in long folds. The king of Piazza Vittorio Emanuele, Garibaldi
before the harbour with one of his lions, the siren with two tails of Piazza Lucatelli, Saturn over his basins, the triton with his shell, the Venus of the old fish market, the busts of the Villa, the draped
figure of the niches. Looked at on photographs, drawn from nothing: no scan and no model of anybody.

    python tools/gen_statue.py                      the faces the game reads, the sheets, the projects through the MCP of Blockbench
    python tools/gen_statue.py --foglio out.png     only a picture of all of them
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import hexc, mix  # noqa: E402
from mesh_bb import Mesh  # noqa: E402

FEATURE = "arredi"
SHEET = os.path.join(ROOT, "src", "features", FEATURE, "client", "resources", "assets", "trapani_mafia", "textures", "entity", "statue")


def lerp(a, b, t):
    return a + (b - a) * t


def smooth(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


class Statua(Mesh):
    """A mesh in one stuff: its sheet goes from the deep of the folds to the edges the rain has washed, and every corner takes its place by how deep it is."""

    def __init__(self, seed, deep, light, wet=None):
        super().__init__(seed, 64, 64)
        self.bone("statua", (0, 0, 0))
        a, b = hexc(deep), hexc(light)
        self.ramp = self.region(48, 32, lambda i, j: mix(a, b, smooth(i / 47)), 0.03)
        self.water = self.region(12, 12, wet or b, 0.02)
        self.dark = self.region(12, 12, a, 0.02)

    def tone(self, lit, seed=0.0):
        return self.ramp.at(lit, (seed * 0.618) % 1)

    def skin(self, group, rows, lit=None, inside=None, closed=True):
        """A skin through rings of points; lit(row, column) from 0, deep, to 1; by itself it is how far the point is from the middle of its ring, beside those next to it."""
        n = len(rows[0])
        mids = [tuple(sum(p[k] for p in r) / n for k in range(3)) for r in rows]

        def shade(r, c):
            if lit:
                return lit(r, c)
            c %= n
            here = math.dist(rows[r][c], mids[r])
            near = [math.dist(rows[r][(c + d) % n], mids[r]) for d in (-1, 1)] + [math.dist(rows[q][c], mids[q]) for q in (r - 1, r + 1) if 0 <= q < len(rows)]
            return 0.62 + 0.55 * (here - sum(near) / len(near))
        for r in range(len(rows) - 1):
            middle = tuple((mids[r][k] + mids[r + 1][k]) / 2 for k in range(3))
            for c in range(n if closed else n - 1):
                d = (c + 1) % n
                four = [(r, c), (r, d), (r + 1, d), (r + 1, c)]
                self.quad("statua", group, [rows[a][b] for a, b in four], [self.tone(shade(a, b), a * 3.1 + b) for a, b in four], inside or middle)

    def lathe(self, group, profile, sides=14, at=(0, 0), folds=None, turn=0.0, lit=None, caps=(False, False)):
        """Rings one over the other: (y, half width, half depth[, dx, dz]); folds(y, angle) says how much farther or nearer than its ring a point is, as a part of it."""
        rows = []
        for p in profile:
            y, rx, rz = p[:3]
            dx, dz = p[3:5] if len(p) > 3 else (0, 0)
            ring = []
            for k in range(sides):
                t = 2 * math.pi * (k + 0.5) / sides + turn
                f = 1 + (folds(y, t) if folds else 0)
                ring.append((at[0] + dx + rx * f * math.cos(t), y, at[1] + dz + rz * f * math.sin(t)))
            rows.append(ring)
        self.skin(group, rows, lit)
        for end, cap in ((0, caps[0]), (-1, caps[1])):
            if cap:
                self.lid(group, rows[end], up=end == -1)
        return rows

    def lid(self, group, ring, up=True, tone=0.8, water=False):
        n = len(ring)
        mid = tuple(sum(p[k] for p in ring) / n for k in range(3))
        away = (mid[0], mid[1] + (9 if up else -9), mid[2])
        for k in range(0, n, 2):
            four = [mid, ring[k], ring[(k + 1) % n], ring[(k + 2) % n]]
            place = self.water.middle() if water else None
            self.quad("statua", group, four, [place or self.tone(tone, q) for q in range(4)], towards=away)

    def limb(self, group, path, sides=8, lit=None, flat=1.0):
        """A tube along (x, y, z, radius): an arm, a leg, a tail, the pole of a flag."""
        rows = []
        for i, p in enumerate(path):
            a, b = path[max(0, i - 1)], path[min(len(path) - 1, i + 1)]
            d = [b[k] - a[k] for k in range(3)]
            l = math.sqrt(sum(v * v for v in d)) or 1
            d = [v / l for v in d]
            side = (0, 0, 1) if abs(d[2]) < 0.8 else (1, 0, 0)
            u = [side[1] * d[2] - side[2] * d[1], side[2] * d[0] - side[0] * d[2], side[0] * d[1] - side[1] * d[0]]
            m = math.sqrt(sum(v * v for v in u)) or 1
            u = [v / m for v in u]
            w = [d[1] * u[2] - d[2] * u[1], d[2] * u[0] - d[0] * u[2], d[0] * u[1] - d[1] * u[0]]
            rows.append([tuple(p[k] + p[3] * (math.cos(t) * u[k] + math.sin(t) * w[k] * flat) for k in range(3)) for t in (2 * math.pi * (n + 0.5) / sides for n in range(sides))])
        self.skin(group, rows, lit)
        for end in (0, -1):
            n = len(rows[end])
            mid = path[end][:3]
            beside = path[1 if end == 0 else -2][:3]
            for k in range(0, n, 2):
                self.quad("statua", group, [mid, rows[end][k], rows[end][(k + 1) % n], rows[end][(k + 2) % n]], [self.tone(0.6, q) for q in range(4)], beside)

    def block(self, group, a, b, tone=0.7):
        """A plain block of stone, its edges a little lighter."""
        (x0, y0, z0), (x1, y1, z1) = a, b
        c = [(x, y, z) for y in (y0, y1) for z in (z0, z1) for x in (x0, x1)]
        mid = tuple((p + q) / 2 for p, q in zip(a, b))
        for four in ((0, 1, 5, 4), (3, 2, 6, 7), (2, 0, 4, 6), (1, 3, 7, 5), (4, 5, 7, 6), (1, 0, 2, 3)):
            self.quad("statua", group, [c[k] for k in four], [self.tone(tone - 0.16 if q < 2 and four[0] not in (4,) else tone + 0.12, four[q]) for q in range(4)], mid)

    def head(self, at, r=3.1, look=0.0, beard=0.0, moustache=0.0, hair=None, cap=None, long_hair=False, tilt=0.0):
        """A head: a ball that has been given a chin, a nose, brows and the hollows of the eyes; hair, a beard and a moustache stand out of it. look turns it to its left."""
        x, y, z = at
        n, m = 18, 12
        rows = []

        def bump(a, b, a0, b0, wa, wb):
            d = math.remainder(a - a0, 2 * math.pi)
            return math.exp(-(d / wa) ** 2 - ((b - b0) / wb) ** 2)
        depth = {}
        for i in range(m + 1):
            v = -math.pi / 2 + math.pi * i / m  # from the neck to the crown
            ring = []
            for k in range(n):
                t = 2 * math.pi * (k + 0.5) / n
                front = math.pi * 1.5  # towards -z
                rx, ry, rz = 0.86, 1.18, 1.0
                f = 1.0
                f += 0.27 * bump(t, v, front, -0.10, 0.20, 0.17)            # the nose
                f += 0.10 * bump(t, v, front, 0.26, 0.75, 0.12)             # the brows
                f -= 0.17 * (bump(t, v, front - 0.42, 0.06, 0.24, 0.13) + bump(t, v, front + 0.42, 0.06, 0.24, 0.13))  # the eyes
                f += 0.05 * (bump(t, v, front - 0.62, -0.22, 0.3, 0.2) + bump(t, v, front + 0.62, -0.22, 0.3, 0.2))    # the cheeks
                f -= 0.06 * bump(t, v, front, -0.50, 0.30, 0.07)            # the mouth
                f += 0.10 * bump(t, v, front, -0.80, 0.5, 0.2)              # the chin
                f += moustache * 0.20 * bump(t, v, front, -0.40, 0.55, 0.09)
                f += beard * (0.34 * bump(t, v, front, -0.88, 0.95, 0.42) + 0.07 * math.sin(9 * t + 9 * v) * bump(t, v, front, -0.85, 1.1, 0.4))
                back = 1 - bump(t, v, front, -0.35, 1.05, 0.95)
                if hair is None or hair:
                    curl = 0.045 * math.sin(6 * t + 5 * v) + 0.03 * math.sin(11 * t - 7 * v)
                    f += (0.13 + curl) * smooth((back - 0.45) * 4) * smooth((v + (1.3 if long_hair else 0.75)) * 3)
                px, py, pz = r * rx * f * math.cos(v) * math.cos(t), r * ry * (math.sin(v) if v > -1.2 else math.sin(v) * 0.96), r * rz * f * math.cos(v) * math.sin(t)
                depth[(i, k)] = f
                pz, py = pz * math.cos(tilt) - py * math.sin(tilt), pz * math.sin(tilt) + py * math.cos(tilt)
                px, pz = px * math.cos(look) - pz * math.sin(look), px * math.sin(look) + pz * math.cos(look)
                ring.append((x + px, y + py, z + pz))
            rows.append(ring)

        def lit(i, k):
            k %= n
            near = [depth[(i, (k + d) % n)] for d in (-1, 1)] + [depth[(q, k)] for q in (i - 1, i + 1) if 0 <= q <= m]
            return 0.62 + 4.6 * (depth[(i, k)] - sum(near) / len(near))
        self.skin("testa", rows, lit, at)
        if cap == "corona":
            for k in range(9):
                t = 2 * math.pi * k / 9
                self.limb("corona", [(x + r * 0.95 * math.cos(t), y + r * 0.6, z + r * 1.05 * math.sin(t), r * 0.2), (x + r * 1.1 * math.cos(t), y + r * 1.25, z + r * 1.2 * math.sin(t), 0.1)], 4)
        elif cap == "papalina":  # the little round cap, with its band
            self.lathe("berretto", [(y + 1.5, 3.3, 3.5), (y + 2.4, 3.3, 3.5), (y + 3.6, 2.9, 3.1), (y + 4.3, 1.7, 1.9), (y + 4.5, 0.3, 0.3)], 14, (x, z))
        elif cap == "foglie":
            for k in range(12):
                t = 2 * math.pi * k / 12
                self.limb("foglie", [(x + r * 0.86 * math.cos(t), y + r * 0.5 + 0.4 * math.sin(3 * t), z + r * 0.98 * math.sin(t), 0.5), (x + r * 1.16 * math.cos(t + 0.3), y + r * 0.85, z + r * 1.26 * math.sin(t + 0.3), 0.18)], 4)

    def cloak(self, group, rows, a0, a1, at=(0, 0), folds=7, deep=0.09, sides=20, thick=0.5):
        """A cloth that hangs open in front: (y, half width, half depth) rings from the angle a0 to a1, in folds that open towards the hem; seen from both sides."""
        out, back = [], []
        for i, (y, rx, rz) in enumerate(rows):
            loose = 0.25 + 0.75 * i / max(1, len(rows) - 1)
            line, inner = [], []
            for k in range(sides + 1):
                t = lerp(a0, a1, k / sides)
                f = 1 + deep * loose * math.sin(folds * (t - a0) + 0.35 * math.sin(i * 0.9)) + deep * 0.35 * loose * math.sin(2.3 * folds * (t - a0) + 1.1)
                line.append((at[0] + rx * f * math.cos(t), y, at[1] + rz * f * math.sin(t)))
                inner.append((at[0] + (rx * f - thick) * math.cos(t), y, at[1] + (rz * f - thick) * math.sin(t)))
            out.append(line)
            back.append(inner)

        def lit(i, k):
            t = lerp(a0, a1, k / sides)
            return 0.6 + 0.36 * math.sin(folds * (t - a0) + 0.35 * math.sin(i * 0.9)) * (0.3 + 0.7 * i / max(1, len(rows) - 1))
        for i in range(len(out) - 1):
            mid = (at[0], (rows[i][0] + rows[i + 1][0]) / 2, at[1])
            for k in range(sides):
                four = [(i, k), (i, k + 1), (i + 1, k + 1), (i + 1, k)]
                self.quad("statua", group, [out[a][b] for a, b in four], [self.tone(lit(a, b), a + b) for a, b in four], mid)
                self.quad("statua", group, [back[a][b] for a, b in four], [self.tone(0.28, a + b) for a, b in four], towards=mid)
        for line, inner in ((out[0], back[0]), (out[-1], back[-1])):
            for k in range(sides):
                up = 1 if line is (out[0]) and rows[0][0] > rows[-1][0] or line is out[-1] and rows[-1][0] > rows[0][0] else -1
                self.quad("statua", group, [line[k], line[k + 1], inner[k + 1], inner[k]], [self.tone(0.75, q) for q in range(4)], towards=(line[k][0], line[k][1] + 9 * up, line[k][2]))
        for k in (0, sides):
            for i in range(len(out) - 1):
                t = a0 if k == 0 else a1
                s = -1 if k == 0 else 1
                away = (out[i][k][0] - 9 * s * math.sin(t), out[i][k][1], out[i][k][2] + 9 * s * math.cos(t))
                self.quad("statua", group, [out[i][k], out[i + 1][k], back[i + 1][k], back[i][k]], [self.tone(0.7, q) for q in range(4)], towards=away)

    def drape(self, group, profile, sides=20, at=(0, 0), folds=9, deep=0.08, phase=0.0):
        """A robe down to the feet, in long folds that open downwards; they never quite line up."""
        top, low = profile[-1][0], profile[0][0]

        def f(y, t):
            loose = 0.2 + 0.8 * (top - y) / max(1e-6, top - low)
            return deep * loose * (math.sin(folds * t + phase + 0.05 * y) + 0.45 * math.sin((folds * 2 - 3) * t - phase + 0.09 * y))

        def lit(r, c):
            y, t = profile[r][0], 2 * math.pi * ((c % sides) + 0.5) / sides
            return 0.6 + 3.6 * f(y, t)
        return self.lathe(group, profile, sides, at, f, lit=lit)


# ------------------------------------------------------------------ what they are made of

MARBLE, OLD, TUFA, IRON, BRONZE = ("#9C968A", "#F2EEE4"), ("#8F897C", "#DDD7C8"), ("#8E7A55", "#DCC79A"), ("#20312E", "#6E9C8E"), ("#2C4A40", "#7FA796")


def plinth(s, rows, group="piedistallo"):
    """Steps and blocks one over the other: (y0, y1, half side)."""
    for k, (y0, y1, half) in enumerate(rows):
        s.block(group, (-half, y0, -half), (half, y1, half), 0.66 + 0.05 * (k % 3))


def king():
    """The king: standing, in a tunic down to his knees, the sash, a cloak on his shoulders, one hand on the hilt of the sabre; whiskers one knows from across the square."""
    s = Statua(8101, *MARBLE)
    plinth(s, [(0, 2.4, 11.8), (2.4, 4.6, 10.2), (4.6, 6.6, 8.8), (6.6, 8, 7.4), (8, 26, 6.4), (26, 27.2, 7.2), (27.2, 28.6, 8), (28.6, 30, 6.6)])
    s.block("cartiglio", (-3.6, 13, -6.8), (3.6, 21, -6.3), 0.95)
    y = 30
    for k, x in enumerate((-1.9, 1.9)):  # the boots, one before the other
        z = -0.7 if k else 0.7
        s.limb("stivale", [(x, y + 0.7, z - 2.6, 0.8), (x, y + 0.9, z - 0.6, 1.15), (x, y + 1.2, z + 0.7, 1.1)], 8, flat=0.8)
        s.limb("gamba", [(x, y + 0.6, z + 0.3, 1.15), (x, y + 3.4, z + 0.35, 1.45), (x * 0.95, y + 6.6, z * 0.7, 1.45), (x * 0.85, y + 10.5, z * 0.4, 1.9)], 10)
    s.drape("falda", [(y + 7.6, 4.5, 3.5), (y + 9.4, 4.2, 3.2), (y + 11.6, 3.7, 2.8), (y + 13.6, 3.3, 2.5)], 20, folds=8, deep=0.05)
    s.lathe("busto", [(y + 13.4, 3.35, 2.5), (y + 14.2, 3.5, 2.6), (y + 16.6, 4.1, 2.9), (y + 19, 4.4, 2.9), (y + 20.8, 4.1, 2.5), (y + 22, 2.3, 1.9), (y + 22.8, 1.5, 1.5), (y + 24, 1.4, 1.5)], 16)
    s.lathe("cintura", [(y + 13.2, 3.7, 2.85), (y + 14.5, 3.75, 2.9)], 16)
    for k in range(5):  # the buttons, the sash from the shoulder to the hip
        s.limb("bottoni", [(0, y + 15.2 + 1.3 * k, -2.75, 0.34), (0, y + 15.2 + 1.3 * k, -3.25, 0.3)], 6)
    s.limb("fascia", [(-3.4, y + 21, -1.6, 0.75), (-1.4, y + 18.4, -3.1, 0.75), (1.6, y + 15.6, -3.0, 0.75), (3.5, y + 13.6, -1.2, 0.75)], 6, flat=0.45)
    for x in (-1, 1):  # the epaulettes, the arms: the left hand on the hilt, the right one holding his gloves
        s.lathe("spallina", [(y + 20.6, 1.9, 1.7), (y + 21.4, 1.9, 1.7), (y + 21.9, 1.0, 1.0)], 10, (4.3 * x, 0))
    s.limb("braccio", [(4.4, y + 20.8, 0, 1.45), (5.6, y + 17.6, 0.3, 1.3), (6.3, y + 14.6, 0, 1.15), (5.7, y + 13, -1.6, 0.95), (5.2, y + 12.6, -2.6, 0.95)], 9)
    s.limb("braccio", [(-4.4, y + 20.8, 0, 1.45), (-5.5, y + 17.4, 0.2, 1.3), (-5.8, y + 14.2, -0.8, 1.15), (-5.6, y + 11.6, -1.6, 0.9), (-5.5, y + 10.6, -1.8, 1.0)], 9)
    s.limb("sciabola", [(5.2, y + 13.4, -2.7, 0.55), (5.3, y + 11.2, -2.5, 0.42), (5.6, y + 5, -1.2, 0.42), (5.9, y + 0.4, -0.1, 0.34)], 6)
    s.cloak("mantello", [(y + 21.6, 3.8, 2.7), (y + 18.5, 5.0, 3.5), (y + 13, 5.7, 4.2), (y + 7, 6.2, 4.9), (y + 2.4, 6.6, 5.4)], 0.28, math.pi - 0.28, folds=6, deep=0.08, sides=22)
    s.head((0, y + 26.6, -0.3), 2.9, beard=0.45, moustache=1.7, look=0.12)
    return s


def garibaldi():
    """Garibaldi: the round cap, the poncho thrown over a shoulder, the beard, the sabre at his side, his arm along his body; he looks at the harbour."""
    s = Statua(8102, *MARBLE)
    s.block("base", (-7, 0, -6.6), (7, 2, 6.6), 0.7)
    y = 2
    for k, x in enumerate((-2.1, 2.1)):
        z = -1.1 if k else 0.9
        s.limb("stivale", [(x * 1.05, y + 0.8, z - 2.9, 0.95), (x, y + 1, z - 0.7, 1.35), (x, y + 1.3, z + 0.8, 1.25)], 8, flat=0.8)
        s.limb("gamba", [(x, y + 0.6, z + 0.3, 1.35), (x, y + 4, z + 0.4, 1.75), (x * 0.95, y + 8, z * 0.6, 1.8), (x * 0.85, y + 13, z * 0.3, 2.3), (x * 0.6, y + 15, 0, 2.4)], 10)
    s.lathe("camicia", [(y + 13, 4.0, 3.1), (y + 15, 3.9, 2.9), (y + 18, 4.5, 3.2), (y + 21.6, 5.0, 3.3), (y + 24, 4.6, 2.9), (y + 25.4, 2.6, 2.2), (y + 26.4, 1.7, 1.8), (y + 28, 1.6, 1.7)], 16, folds=lambda q, t: 0.02 * math.sin(5 * t + q))
    s.lathe("cintura", [(y + 14, 4.25, 3.3), (y + 15.4, 4.2, 3.2)], 16)
    s.block("fibbia", (-1, y + 14, -3.7), (1, y + 15.4, -3.1), 0.95)
    s.limb("fazzoletto", [(-1.5, y + 26, -1.6, 0.8), (0, y + 24.6, -2.9, 0.95), (1.5, y + 26, -1.6, 0.8)], 7)
    s.limb("braccio", [(5.0, y + 23.8, 0, 1.7), (6.3, y + 20, 0.3, 1.5), (6.9, y + 16.4, -0.4, 1.35), (6.2, y + 14.2, -2.4, 1.05), (5.4, y + 13.8, -3.4, 1.1)], 9)
    s.limb("braccio", [(-5.0, y + 23.8, 0, 1.7), (-6.4, y + 19.6, 0.4, 1.5), (-6.8, y + 15.6, 0, 1.35), (-6.4, y + 12.4, -0.9, 1.05), (-6.3, y + 11, -1.1, 1.15)], 9)
    s.limb("sciabola", [(5.3, y + 14.8, -3.6, 0.6), (5.6, y + 12.4, -2.8, 0.45), (6.4, y + 6, 0.6, 0.45), (7.0, y + 2.2, 2.6, 0.34)], 6)
    s.cloak("poncho", [(y + 25.2, 3.8, 3.0), (y + 22.6, 6.0, 4.1), (y + 18, 6.9, 4.7), (y + 12.6, 7.3, 5.2), (y + 9.4, 7.5, 5.4)], 0.0, math.pi + 0.5, folds=7, deep=0.08, sides=24)
    s.head((0, y + 31, -0.4), 3.3, beard=1.1, moustache=1.0, cap="papalina", long_hair=True, look=-0.18)
    return s


def lion():
    """One of the lions of the monument, lying down, the paws before it: awake, not angry. Its head is at the western end, as the piece of boxes had it."""
    s = Statua(8103, *BRONZE)
    # along x: the piece is three blocks long, its first block that of the head
    s.block("lastra", (-7, 0, -7.4), (40, 1.4, 7.4), 0.5)
    s.limb("corpo", [(6, 7.4, 0, 5.2), (13, 7.6, 0, 5.6), (21, 7.4, 0.2, 5.3), (29, 7.2, 0.4, 5.8), (35, 6.6, 0.4, 4.6), (38, 6, 0.4, 2.4)], 14, flat=1.0)
    s.limb("collo", [(8, 9, 0, 6), (4, 13, 0, 6.2), (0.5, 16.4, 0, 5.4)], 14)
    for z in (-1, 1):
        s.limb("zampa", [(7, 5, 4.6 * z, 2.6), (2, 3.2, 5 * z, 2.1), (-3.4, 2.7, 4.8 * z, 1.9), (-6, 2.6, 4.7 * z, 2.2)], 9, flat=0.8)
        s.limb("coscia", [(28, 6.6, 4.6 * z, 4.2), (32, 5.4, 5.2 * z, 4.0), (29, 3, 6 * z, 2.2), (24.6, 2.6, 6 * z, 2.0)], 10)
        s.limb("orecchio", [(1.2, 21, 3.3 * z, 1.2), (0.8, 23.2, 3.9 * z, 0.5)], 6)
    # the mane: locks all round the neck; the muzzle, the brow
    for ring, (x, y, r, n) in enumerate(((5.6, 14.4, 6.6, 13), (2.8, 16.4, 6.2, 12), (0.6, 17.6, 5.4, 11))):
        for k in range(n):
            t = 2 * math.pi * (k + 0.5 * (ring % 2)) / n
            cy, cz = y + r * 0.86 * math.sin(t), r * 0.9 * math.cos(t)
            s.limb("criniera", [(x, cy, cz, 1.5), (x + 1.2, y + (r + 1.6) * 0.86 * math.sin(t) - 0.6, (r + 1.6) * 0.9 * math.cos(t), 1.15), (x + 2.8, y + (r + 1.9) * 0.86 * math.sin(t) - 2, (r + 1.7) * 0.9 * math.cos(t), 0.4)], 5)
    s.limb("testa", [(2, 17.4, 0, 4.6), (-1, 17.4, 0, 4.4), (-3, 16.4, 0, 3.4), (-5.6, 15.2, 0, 2.6), (-6.6, 14.8, 0, 1.7)], 12)
    s.limb("naso", [(-3.4, 18.6, 0, 1.3), (-6.2, 17, 0, 1.1), (-7, 16.4, 0, 0.8)], 7)
    s.limb("mento", [(-3, 13.4, 0, 1.9), (-5.6, 12.6, 0, 1.3)], 7)
    s.limb("coda", [(37, 4, 0, 1.2), (39.4, 2.4, 3, 1.0), (37, 2.2, 7, 0.9), (32, 2.2, 8.2, 0.9), (29, 2.4, 8.6, 1.5)], 7)
    return s


def siren():
    """The siren of the fountain: from her hips two tails go down round the rock, one to each side, and she holds them; crowned, as on the old carts."""
    s = Statua(8104, *OLD)
    s.lathe("scoglio", [(0, 7.6, 7.4), (2.4, 7.2, 7.0), (4.6, 5.8, 5.6), (7, 4.4, 4.2), (8.6, 2.4, 2.4)], 13, folds=lambda y, t: 0.10 * math.sin(4 * t + y) + 0.07 * math.sin(7 * t - 2 * y), caps=(False, True))
    y = 8
    for x in (-1, 1):  # the tails: thick at the hips, the fin at the end up again
        s.limb("coda", [(1.2 * x, y + 1.6, -0.6, 2.3), (3.6 * x, y + 0.2, -1.8, 2.2), (6.0 * x, y - 3, -2.6, 1.8), (6.9 * x, y - 6, -1.6, 1.4), (7.4 * x, y - 5.6, 1.2, 1.0), (7.6 * x, y - 3.2, 2.4, 0.7)], 10,
               lit=lambda r, c: 0.45 + 0.4 * ((r + c) % 2))
        s.limb("pinna", [(7.6 * x, y - 3.4, 2.4, 0.6), (7.4 * x, y - 1, 3.8, 1.5), (7.0 * x, y + 1.4, 4.6, 0.3)], 6, flat=0.35)
        s.limb("pinna", [(7.6 * x, y - 3.4, 2.4, 0.6), (8.4 * x, y - 1.4, 2.0, 1.4), (9.0 * x, y + 0.8, 1.6, 0.3)], 6, flat=0.35)
        s.limb("braccio", [(3.1 * x, y + 9.4, 0, 1.05), (5.2 * x, y + 6.8, 0, 0.9), (6.2 * x, y + 3.6, -1.4, 0.8), (6.0 * x, y + 1.2, -2.6, 0.75), (5.6 * x, y - 0.6, -3.2, 0.9)], 8)
    s.lathe("busto", [(y + 0.6, 2.9, 2.3), (y + 2.4, 2.5, 2.0), (y + 4.4, 2.1, 1.7), (y + 6.6, 2.7, 1.9), (y + 8.6, 3.2, 2.0), (y + 10, 2.9, 1.7), (y + 11, 1.4, 1.2), (y + 12.4, 1.1, 1.1)], 14)
    for x in (-1, 1):  # her hair falls before her
        s.limb("ciocca", [(1.7 * x, y + 14.4, -1.2, 1.0), (2.3 * x, y + 11.4, -1.7, 1.2), (1.9 * x, y + 8.4, -2.4, 1.3), (2.1 * x, y + 5.6, -2.2, 0.8)], 7)
    s.limb("chioma", [(0, y + 16.4, 1.4, 2.0), (0, y + 12.4, 2.0, 2.4), (0, y + 8, 2.4, 2.0), (0, y + 5.4, 2.2, 0.8)], 9)
    s.head((0, y + 14.8, -0.2), 2.25, long_hair=True, cap="corona")
    return s


def basin(s, y, r, deep=3.2, sides=16, group="vasca", foot=None):
    """A round basin: sixteen sides, a lip, its water."""
    s.lathe(group, [(y - deep, r * 0.42, r * 0.42), (y - deep * 0.72, r * 0.72, r * 0.72), (y - deep * 0.3, r * 0.93, r * 0.93), (y, r, r), (y + 0.9, r * 1.04, r * 1.04), (y + 1.3, r * 1.0, r * 1.0)], sides,
            folds=lambda q, t: 0.018 * math.cos(sides / 2 * t))
    ring = [(r * 0.99 * math.cos(2 * math.pi * (k + 0.5) / sides), y + 1.3, r * 0.99 * math.sin(2 * math.pi * (k + 0.5) / sides)) for k in range(sides)]
    inner = [(r * 0.88 * math.cos(2 * math.pi * (k + 0.5) / sides), y + 1.3, r * 0.88 * math.sin(2 * math.pi * (k + 0.5) / sides)) for k in range(sides)]
    low = [(p[0], y + 0.5, p[2]) for p in inner]
    for k in range(sides):
        d = (k + 1) % sides
        s.quad("statua", group, [ring[k], ring[d], inner[d], inner[k]], [s.tone(0.92, q) for q in range(4)], towards=(0, y + 40, 0))
        s.quad("statua", group, [inner[k], inner[d], low[d], low[k]], [s.tone(0.35, q) for q in range(4)], towards=(0, y + 1, 0))
    s.lid("acqua", low, True, water=True)


def saturn():
    """The fountain of Saturn: the lower basin, the upper one held by a stem with its shells, the god on top, naked but for a cloth, his beard, the sickle down along his leg."""
    s = Statua(8105, *OLD, wet=hexc("#7FB4BE"))
    s.lathe("fusto", [(0, 5.6, 5.6), (3, 5.2, 5.2), (5, 4.0, 4.0), (12, 3.4, 3.4), (17, 4.2, 4.2), (20, 5.4, 5.4)], 14)
    basin(s, 24, 14, 4.4)
    for k in range(4):  # dolphins that hold up the higher basin, their tails up
        t = math.pi / 4 + math.pi / 2 * k
        c, q = math.cos(t), math.sin(t)
        s.limb("delfino", [(5.4 * c, 25.6, 5.4 * q, 1.4), (4.6 * c, 28, 4.6 * q, 1.9), (3.4 * c, 31.6, 3.4 * q, 1.5), (3.6 * c, 35.4, 3.6 * q, 0.9), (5.4 * c, 38, 5.4 * q, 0.5)], 8)
        s.limb("muso", [(5.4 * c, 25.8, 5.4 * q, 1.2), (7.4 * c, 25.4, 7.4 * q, 0.7)], 6)
    s.lathe("stelo", [(24, 3, 3), (30, 2.4, 2.4), (36, 2.8, 2.8), (39.4, 4.4, 4.4)], 12)
    basin(s, 42.4, 9.6, 3.4)
    s.lathe("zoccolo", [(42.6, 4.2, 4.2), (46.6, 4.0, 4.0), (47.6, 4.6, 4.6), (48.6, 4.4, 4.4)], 12, caps=(False, True))
    y = 48.6
    for k, x in enumerate((-1.5, 1.5)):
        z = -0.7 if k else 0.4
        s.limb("piede", [(x, y + 0.6, z - 2.2, 0.6), (x, y + 0.8, z, 0.95)], 7, flat=0.8)
        s.limb("gamba", [(x, y + 0.6, z + 0.2, 0.85), (x, y + 3, z + 0.3, 1.25), (x, y + 5.6, z, 1.15), (x * 0.9, y + 9.4, z * 0.4, 1.7), (x * 0.6, y + 11, 0, 1.9)], 9)
    s.drape("panno", [(y + 7.4, 3.5, 2.8), (y + 9.6, 3.3, 2.6), (y + 12.2, 2.9, 2.2)], 18, folds=7, deep=0.09)
    s.lathe("busto", [(y + 11.6, 2.7, 2.0), (y + 13.6, 2.6, 1.9), (y + 16.4, 3.4, 2.3), (y + 18.6, 3.7, 2.3), (y + 20, 3.2, 1.9), (y + 21, 1.6, 1.4), (y + 22.4, 1.3, 1.3)], 14)
    s.limb("braccio", [(3.7, y + 19, 0, 1.2), (5.0, y + 16, 0.4, 1.1), (5.2, y + 13, -0.4, 0.95), (4.6, y + 10.4, -1.6, 0.8), (4.4, y + 9.4, -2.0, 0.95)], 8)
    s.limb("braccio", [(-3.7, y + 19, 0, 1.2), (-5.4, y + 17, -0.6, 1.1), (-5.6, y + 15.4, -2.8, 0.95), (-3.6, y + 16.2, -4.0, 0.8), (-2.6, y + 16.8, -4.0, 0.95)], 8)
    s.limb("falce", [(4.4, y + 9.8, -2.2, 0.4), (4.8, y + 5, -2.4, 0.36), (5, y + 1.6, -2.4, 0.36)], 6)
    s.limb("lama", [(5, y + 1.8, -2.4, 0.4), (6.8, y + 0.8, -2.6, 0.55), (7.6, y + 2.6, -2.6, 0.45), (6.9, y + 4.4, -2.5, 0.15)], 6, flat=0.4)
    s.cloak("telo", [(y + 20, 3.2, 2.3), (y + 15, 4.0, 3.0), (y + 9, 4.4, 3.4), (y + 5, 4.6, 3.6)], 0.5, math.pi - 0.9, folds=5, deep=0.1, sides=16)
    s.head((0, y + 25, -0.3), 2.7, beard=1.35, moustache=1.0, long_hair=True, look=0.2)
    return s


def triton():
    """The triton of the station: he rises from the rocks among the backs of the horses of the sea and blows into his shell."""
    s = Statua(8106, *TUFA)
    rng = s.rng
    s.lathe("scogliera", [(0, 21, 20), (3, 20.4, 19.4), (7, 17, 16), (12, 13.4, 12.6), (18, 9.6, 9), (24, 6.8, 6.4), (29, 4.8, 4.6)], 22, folds=lambda y, t: 0.12 * math.sin(3 * t + 0.3 * y) + 0.10 * math.sin(8 * t - 0.5 * y) + 0.05 * math.sin(13 * t + y),
            caps=(False, True))
    for k in range(9):  # boulders at the foot
        t = 2 * math.pi * k / 9 + rng.uniform(-0.2, 0.2)
        r = rng.uniform(3, 4.6)
        s.lathe("masso", [(0, r, r * 0.9), (r * 0.7, r * 1.05, r), (r * 1.3, r * 0.7, r * 0.7), (r * 1.6, r * 0.2, r * 0.2)], 8, (18.4 * math.cos(t), 17.4 * math.sin(t)), folds=lambda y, a, k=k: 0.12 * math.sin(3 * a + k))
    for k in range(4):  # the horses: the neck, the head low, the mane, the breast in the water
        t = math.pi / 4 + math.pi / 2 * k
        c, q = math.cos(t), math.sin(t)
        s.limb("cavallo", [(10 * c, 8, 10 * q, 4.2), (14 * c, 14, 14 * q, 3.6), (16.4 * c, 20, 16.4 * q, 2.6), (17.8 * c, 23.6, 17.8 * q, 2.0), (20.2 * c, 23.4, 20.2 * q, 1.8), (22.6 * c, 20.6, 22.6 * q, 1.3), (23.4 * c, 19.4, 23.4 * q, 0.9)], 9)
        for j in range(6):
            h = 11 + 2.4 * j
            a = 11.6 + 0.9 * j
            s.limb("criniera", [(a * c, h + 1, a * q, 1.2), ((a - 1.8) * c, h + 3.4, (a - 1.8) * q, 0.4)], 5)
        for d in (-1, 1):
            s.limb("orecchio", [(17.6 * c - 1.1 * q * d, 25, 17.6 * q + 1.1 * c * d, 0.6), (17.2 * c - 1.4 * q * d, 27, 17.2 * q + 1.4 * c * d, 0.15)], 5)
            s.limb("zampa", [(15 * c - 2.6 * q * d, 10, 15 * q + 2.6 * c * d, 1.6), (20 * c - 3.4 * q * d, 12.4, 20 * q + 3.4 * c * d, 1.2), (22.4 * c - 3.6 * q * d, 9, 22.4 * q + 3.6 * c * d, 1.0)], 7)
    y = 27
    s.limb("coda", [(0, y + 2, 0, 3.6), (3, y - 1, 3, 3.2), (6.4, y - 5, 2, 2.4), (8, y - 8, -3, 1.6), (6, y - 6.6, -7, 1.0)], 10, lit=lambda r, c: 0.42 + 0.4 * ((r + c) % 2))
    s.lathe("busto", [(y + 1, 3.9, 3.1), (y + 4, 3.4, 2.7), (y + 8, 4.3, 3.0), (y + 11.4, 5.0, 3.1), (y + 13.4, 4.4, 2.7), (y + 14.8, 2.1, 1.9), (y + 16.4, 1.7, 1.7)], 14)
    s.limb("braccio", [(4.9, y + 12, 0, 1.6), (7.6, y + 11, -2, 1.4), (7.4, y + 13.6, -5.4, 1.2), (4.4, y + 17, -6.4, 1.05), (3.2, y + 17.8, -6.4, 1.2)], 9)
    s.limb("braccio", [(-4.9, y + 12, 0, 1.6), (-7.8, y + 9, 0.6, 1.4), (-8.4, y + 5.4, -1.4, 1.2), (-7.4, y + 2.4, -3, 1.0), (-7, y + 1.4, -3.4, 1.2)], 9)
    s.limb("conchiglia", [(0.6, y + 18.6, -3.8, 0.6), (1.6, y + 18.6, -5.4, 1.1), (3.2, y + 18.8, -7.6, 1.8), (5.0, y + 20, -9.4, 2.3), (6.4, y + 21.4, -10.6, 1.5)], 9, lit=lambda r, c: 0.5 + 0.3 * (c % 2))
    s.head((0, y + 20.2, -0.4), 3.4, beard=1.0, moustache=0.6, long_hair=True, cap="foglie")
    return s


def venus():
    """The Venus of the old fish market, of cast iron: she comes up from the sea wringing her hair, over the square pillar with its masks and its basins."""
    s = Statua(8107, *IRON, wet=hexc("#6FA7B2"))
    s.lathe("base", [(0, 11.6, 11.6), (4, 11.2, 11.2), (5, 9.4, 9.4), (7, 8.8, 8.8)], 16, caps=(False, True))
    s.lathe("piede", [(7, 6.4, 6.4), (10, 5.4, 5.4), (13, 4.6, 4.6)], 12)
    for k in range(4):  # four shells that take the water from the masks
        t = math.pi / 2 * k
        c, q = math.cos(t), math.sin(t)
        ring = [(13, 1.6, 1.6), (15.4, 4.2, 4.2), (17, 5.4, 5.4), (17.6, 5.5, 5.5)]
        rows = s.lathe("conca", [(h, a, b) for h, a, b in ring], 12, (11.6 * c, 11.6 * q), folds=lambda y, a: 0.06 * math.cos(6 * a))
        s.lid("acqua", [(p[0] * 0.9 + 11.6 * c * 0.1, 17.1, p[2] * 0.9 + 11.6 * q * 0.1) for p in rows[-1]], True, water=True)
        s.limb("maschera", [(5.0 * c, 27, 5.0 * q, 1.9), (6.2 * c, 27, 6.2 * q, 1.5), (7.2 * c, 26.4, 7.2 * q, 0.7)], 9)
        s.limb("getto", [(7.0 * c, 26.2, 7.0 * q, 0.35), (9.4 * c, 23, 9.4 * q, 0.3), (10.8 * c, 17.4, 10.8 * q, 0.35)], 5, lit=lambda r, c: 1.0)
    s.lathe("pilastro", [(13, 5.0, 5.0), (15, 5.4, 5.4), (32, 5.0, 5.0), (34, 5.8, 5.8), (36, 5.4, 5.4)], 8, turn=math.pi / 8)
    basin(s, 42, 10.2, 4.6, group="tazza")
    s.lathe("sasso", [(42.6, 4.4, 4.2), (45, 4.2, 4.0), (47, 3.0, 2.9)], 11, folds=lambda y, t: 0.1 * math.sin(4 * t + y), caps=(False, True))
    y = 47
    for k, x in enumerate((-1.0, 1.0)):
        z = -0.6 if k else 0.4
        s.limb("piede", [(x, y + 0.5, z - 1.9, 0.5), (x, y + 0.7, z, 0.8)], 7, flat=0.8)
        s.limb("gamba", [(x, y + 0.5, z + 0.1, 0.7), (x * 1.05, y + 2.8, z + 0.2, 1.05), (x, y + 5.4, z, 1.0), (x * 1.1, y + 9, z * 0.4, 1.55), (x * 1.0, y + 11, 0, 1.75)], 9)
    s.drape("panno", [(y + 1.2, 3.1, 2.8), (y + 5, 3.0, 2.6), (y + 8.4, 3.0, 2.4), (y + 10.8, 2.8, 2.1)], 18, folds=8, deep=0.11, phase=0.6)
    s.lathe("busto", [(y + 10.4, 2.7, 2.0), (y + 12.4, 2.1, 1.6), (y + 14.6, 2.5, 1.9), (y + 16.4, 2.8, 1.9), (y + 17.8, 2.6, 1.5), (y + 18.8, 1.2, 1.0), (y + 20.4, 0.95, 1.0)], 14)
    # both hands at the hair on her right
    s.limb("braccio", [(2.7, y + 17.2, 0, 0.9), (4.6, y + 15.8, -0.6, 0.8), (5.6, y + 18.4, -1.2, 0.7), (4.8, y + 20.8, -1.0, 0.65), (4.2, y + 21.4, -0.8, 0.8)], 8)
    s.limb("braccio", [(-2.7, y + 17.2, 0, 0.9), (-4.2, y + 14.6, -1.4, 0.8), (-2.2, y + 14.6, -3.4, 0.7), (1.4, y + 16.8, -3.2, 0.65), (2.6, y + 17.4, -2.6, 0.8)], 8)
    s.limb("treccia", [(1.4, y + 23, 0.4, 1.0), (3.2, y + 21.8, -0.4, 1.0), (3.4, y + 18.6, -1.8, 0.9), (2.8, y + 15.6, -2.6, 0.5)], 7)
    s.head((0, y + 22.8, -0.1), 2.15, long_hair=True, look=0.28)
    return s


def bust():
    """One of the busts along the avenues of the Villa: a gentleman of the city, whoever he was: a coat, a beard."""
    s = Statua(8108, *OLD)
    plinth(s, [(0, 2.2, 4.4), (2.2, 3.4, 3.8), (3.4, 15.6, 3.2), (15.6, 16.8, 3.8), (16.8, 17.6, 4.2)], "cippo")
    s.block("nome", (-2.2, 9.4, -3.45), (2.2, 12.6, -3.1), 0.95)
    s.lathe("peduccio", [(17.6, 2.4, 2.0), (18.6, 1.7, 1.5), (19.6, 2.2, 1.8)], 12)
    s.lathe("busto", [(19.4, 2.6, 1.9), (20.8, 4.0, 2.4), (22.4, 4.5, 2.5), (23.6, 3.9, 2.2), (24.4, 1.9, 1.6), (25.8, 1.4, 1.4)], 16, folds=lambda y, t: 0.03 * math.sin(6 * t))
    for x in (-1, 1):
        s.limb("bavero", [(1.4 * x, 24.6, -1.4, 0.7), (1.5 * x, 22.6, -2.5, 0.8), (0.4 * x, 20.6, -2.5, 0.5)], 6, flat=0.5)
    s.limb("cravatta", [(-0.9, 24.2, -1.7, 0.45), (0, 23.9, -2.2, 0.6), (0.9, 24.2, -1.7, 0.45)], 6)
    s.head((0, 28.4, -0.2), 2.7, beard=0.8, moustache=0.8)
    return s


def niche():
    """The draped figure of the niches: a robe to the feet, a mantle over an arm, a book against the breast; nobody by name."""
    s = Statua(8109, *OLD)
    plinth(s, [(0, 1.6, 4.9), (1.6, 3, 4.2)], "zoccolo")
    y = 3
    for x in (-1.3, 1.3):
        s.limb("piede", [(x, y + 0.5, -3.2, 0.6), (x, y + 0.7, -1.4, 0.8)], 7, flat=0.7)
    s.drape("tunica", [(y + 0.1, 4.0, 3.2), (y + 4, 3.6, 2.9), (y + 9, 3.2, 2.5), (y + 13, 2.8, 2.1), (y + 17, 3.3, 2.2), (y + 18.6, 2.9, 1.9)], 24, folds=10, deep=0.085)
    s.lathe("collo", [(y + 18.4, 2.9, 1.9), (y + 19.4, 1.4, 1.3), (y + 20.6, 1.2, 1.2)], 12)
    s.cloak("manto", [(y + 19, 3.0, 2.2), (y + 15, 4.2, 3.0), (y + 9, 4.6, 3.4), (y + 3.6, 4.8, 3.6)], -0.35, math.pi + 0.35, folds=7, deep=0.09, sides=22)
    s.limb("braccio", [(3.2, y + 17, 0, 1.3), (4.5, y + 13.6, -0.6, 1.3), (3.4, y + 12, -2.8, 1.1), (1.2, y + 12.6, -3.4, 0.9)], 8)
    s.limb("braccio", [(-3.2, y + 17, 0, 1.3), (-4.6, y + 13.8, -0.4, 1.3), (-3.8, y + 13.4, -2.8, 1.05), (-1.4, y + 15, -3.6, 0.85)], 8)
    s.block("libro", (-1.6, y + 12.2, -4.4), (2.0, y + 16.4, -3.3), 0.85)
    s.head((0, y + 23, -0.3), 2.35, beard=0.7, moustache=0.4, long_hair=True, tilt=0.12)
    return s


ALL = {"statua_re": king, "statua_garibaldi": garibaldi, "leone_bronzo": lion, "sirena_lucatelli": siren, "fontana_saturno": saturn, "fontana_tritone": triton, "fontana_venere": venus, "busto_pietra": bust, "statua_nicchia": niche}


def sheet(out, models, px=360):
    """All of them in one picture, drawn here: far faces first, lit from the upper left; beside each a person's height."""
    from PIL import ImageDraw
    cols = 5
    pic = Image.new("RGB", (px * cols, (px + 26) * -(-len(models) // cols)), "#20242C")
    d = ImageDraw.Draw(pic)
    for n, (name, m) in enumerate(models.items()):
        ox, oy = px * (n % cols), (px + 26) * (n // cols)
        turn, up = math.radians(-32), math.radians(14)

        def eye(p):
            x, y, z = p[0], p[1], p[2]
            x, z = x * math.cos(turn) - z * math.sin(turn), x * math.sin(turn) + z * math.cos(turn)
            y, z = y * math.cos(up) + z * math.sin(up), z * math.cos(up) - y * math.sin(up)
            return x, y, z
        seen = [[eye(p) for p in q[2]] for q in m.quads]
        xs, ys = [p[0] for f in seen for p in f], [p[1] for f in seen for p in f]
        k = min((px - 40) / (max(xs) - min(xs)), (px - 40) / (max(ys) - min(ys)))
        mx, my = (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2
        for f, (_, _, _, uvs) in sorted(zip(seen, m.quads), key=lambda q: -sum(p[2] for p in q[0])):
            a, b = [f[1][i] - f[0][i] for i in range(3)], [f[2][i] - f[0][i] for i in range(3)]
            c = [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]
            l = math.sqrt(sum(v * v for v in c)) or 1
            c = [v / l for v in c]
            if c[2] > 0.02:
                continue  # it looks away
            u, v = sum(p[0] for p in uvs) / 4, sum(p[1] for p in uvs) / 4
            t = m.img.getpixel((min(63, int(u)), min(m.size[1] - 1, int(v))))
            lit = 0.55 + 0.45 * max(0, -0.45 * c[0] + 0.62 * c[1] - 0.64 * c[2])
            d.polygon([(ox + px / 2 + (p[0] - mx) * k, oy + px / 2 - (p[1] - my) * k) for p in f], fill=tuple(min(255, int(q * lit)) for q in t[:3]))
        d.text((ox + 8, oy + px + 6), "%s  %d facce" % (name, len(m.quads)), fill="#C9CED3")
    pic.save(out)
    print(out)


def main(argv):
    models = {name: make() for name, make in ALL.items()}
    if "--foglio" in argv:
        sheet(argv[argv.index("--foglio") + 1], models)
        return
    os.makedirs(SHEET, exist_ok=True)
    mcp = Mcp()
    try:
        for name, m in models.items():
            m.write(FEATURE, name)
            m.img.save(os.path.join(SHEET, name + ".png"), optimize=True)
            m.project(mcp, "statue", name, [(name, m.img)])
    finally:
        mcp.close()


if __name__ == "__main__":
    main(sys.argv[1:])
