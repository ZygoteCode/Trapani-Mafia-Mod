#!/usr/bin/env python3
"""
The animals of the country round Trapani, made of free faces (phase 29 [AR-23]): those one may hunt in their season and those nobody touches. Each has its skin painted by hand over a body drawn by hand, on the bones that its class has: a bird
its body, head, tail, the wings folded and the wings open, two legs; an animal with fur its body, head, tail, ears, four legs. The clips are in the game (SelvaticoModel). The birds of the salt pans are in tools/gen_trampolieri.py.

    python -X utf8 -P tools/gen_selvatici.py                      the faces the game reads, the sheets, the projects through the MCP of Blockbench
    python -X utf8 -P tools/gen_selvatici.py --foglio out.png [names]     only a picture of them; --aperte with the wings open

Drawn as large as one needs to see what one does; how large each is in the game is in fauna.json («lungo», in blocks).
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import hexc, mix, shade  # noqa: E402
from facce_bb import Cosa, quadrato  # noqa: E402
from gen_statue import lerp, smooth  # noqa: E402

SHEET = os.path.join(ROOT, "src", "features", "armi", "client", "resources", "assets", "trapani_mafia", "textures", "entity", "selvatici")
WHITE, BLACK = hexc("#F4F2EC"), hexc("#17171A")


def rumore(*k):
    v = math.sin(sum((n + 1.7) * f for n, f in zip(k, (127.1, 311.7, 74.7, 19.3)))) * 43758.5453
    return v - math.floor(v)


def passa(a, b, t):
    """0 before a, 1 after b, softly in between."""
    return smooth((t - a) / (b - a)) if b != a else float(t >= a)


def curva(rings, steps=3):
    """More rings through the ones one has drawn."""
    out, n = [], len(rings)
    for k in range(n - 1):
        p0, p1, p2, p3 = (rings[min(n - 1, max(0, k + d))] for d in (-1, 0, 1, 2))
        for s in range(steps):
            t = s / steps
            out.append(tuple(0.5 * (2 * p1[i] + (p2[i] - p0[i]) * t + (2 * p0[i] - 5 * p1[i] + 4 * p2[i] - p3[i]) * t * t + (3 * p1[i] - p0[i] - 3 * p2[i] + p3[i]) * t ** 3) for i in range(len(p1))))
    return [(*r[:3], max(0.02, r[3]), max(0.02, r[4])) for r in [*out, rings[-1]]]


class Selvatico(Cosa):
    def __init__(self, seed, size=128):
        super().__init__(seed, size, 256)
        self.shaded = False
        self.bones.clear()
        self.on = "body"
        self.mat("occhio", "#0B0B0D", "#2A2420").mat("luce", "#DDE6EC", "#FFFFFF")

    def su(self, bone):
        self.on = bone
        return self

    def quad(self, bone, group, points, uvs, inside=None, towards=None):
        super().quad(self.on, group, points, uvs, inside, towards)

    def pelle(self, group, rings, paint, sides=12, px=(44, 30), steps=3, grain=0.035):
        """A skin over rings (x, y, z, half width, half height): paint(up, along, side) is its colour, up from -1 under to 1 above, along from 0 at the first ring to 1 at the last, side -1 or 1 at the flanks."""
        w, h = px

        def dot(i, j):
            a = 2 * math.pi * ((i + 0.5) / w + 0.5 / sides)
            return paint(math.sin(a), (j + 0.5) / h, math.cos(a))
        region = self.region(w, h, dot, grain)
        rings = curva(rings, steps)
        for end, near in ((0, 1), (-1, -2)):  # nothing is open at its ends
            r, q = rings[end], rings[near]
            if max(r[3], r[4]) > 0.12:
                far = math.dist(r[:3], q[:3]) or 1
                push = 0.45 * min(r[3], r[4]) / far
                rings.insert(0 if end == 0 else len(rings), (*(r[k] + (r[k] - q[k]) * push for k in range(3)), 0.03, 0.03))
        out = []
        for k, (x, y, z, a, b) in enumerate(rings):  # each ring across the way the skin goes there
            p, q = rings[max(0, k - 1)], rings[min(len(rings) - 1, k + 1)]
            dy, dz = q[1] - p[1], q[2] - p[2]
            far = math.hypot(dy, dz) or 1
            out.append(((x, y, z), (a, 0, 0), (0, b * dz / far, -b * dy / far)))
        self.tube("body", group, out, sides, region)

    def lastra(self, group, rows, paint, px, grain=0.03, under=None):
        """A feathered thing without thickness, seen from both sides: rows of points; paint(across, along), and under for the other side."""
        up = self.region(*px, lambda i, j: paint((i + 0.5) / px[0], (j + 0.5) / px[1]), grain)
        low = self.region(*px, lambda i, j: (under or (lambda a, b: mix(paint(a, b), WHITE, 0.18)))((i + 0.5) / px[0], (j + 0.5) / px[1]), grain)
        n, m = len(rows) - 1, len(rows[0]) - 1
        for r in range(n):
            for c in range(m):
                four = [rows[r][c], rows[r][c + 1], rows[r + 1][c + 1], rows[r + 1][c]]
                uv = [(c / m, r / n), ((c + 1) / m, r / n), ((c + 1) / m, (r + 1) / n), (c / m, (r + 1) / n)]
                mid = [sum(p[k] for p in four) / 4 for k in range(3)]
                for sheet, way in ((up, 9), (low, -9)):
                    self.quad("body", group, [(x, y + (0 if way > 0 else -0.04), z) for x, y, z in four], [sheet.at(*v) for v in uv], towards=(mid[0], mid[1] + way, mid[2] + (0.1 if abs(four[0][1] - four[2][1]) > 3 else 0)))

    def occhi(self, x, y, z, r, iris=None):
        for s in (-1, 1):
            if iris:
                self.di(iris).palla("iride", (s * x, y, z), r, 7, 5, (0.5, 1, 1), 0.75)
            self.di("occhio").palla("occhio", (s * (x + (r * 0.24 if iris else 0)), y, z), r * (0.62 if iris else 1), 6, 5, (0.6, 1, 1), 0.3)
            self.di("luce").palla("luce", (s * (x + r * 0.45), y + r * 0.36, z - r * 0.3), r * 0.26, 4, 3, lit=0.9)


# ---------------------------------------------------------------- the birds

class Uccello(Selvatico):
    """Its body lies along z with the breast to the front; {@code hip} is how high it stands on its legs."""

    def __init__(self, seed, hip, neck, wing, tail):
        super().__init__(seed)
        self.hip = hip
        self.bone("body", (0, hip + 3, 0))
        self.bone("head", neck, "body"), self.bone("tail", tail, "body"), self.bone("folded", (0, hip + 3, 0), "body")
        self.wing = wing
        for side, s in (("right", 1), ("left", -1)):
            self.bone(side + "_wing", (s * wing[0], wing[1], wing[2]), "body")
            self.bone(side + "_tip", (s * (wing[0] + wing[3] * 0.45), wing[1], wing[2]), side + "_wing")
            self.bone(side + "_leg", (s * 1.5, hip + 1, 0.4), "body")

    def zampe(self, stuff, thick=0.32, foot=2.0, x=1.5, thigh=None, z=0.4):
        for side, s in (("right", 1), ("left", -1)):
            self.su(side + "_leg")
            if thigh:
                self.pelle("coscia", [(s * x, self.hip + 1.8, z, 1.5, 1.7), (s * x, self.hip + 0.6, z + 0.2, 1.1, 1.2), (s * x, self.hip - 1.0, z + 0.1, thick, thick)], lambda u, a, q: thigh(u, a), 8, (12, 8), 2)
            self.di(stuff).tubo("tarso", [(s * x, self.hip + 0.4, z, thick), (s * x, 0.4, z - 0.2, thick * 0.86)], sides=5, lit=0.6)
            for a in (-0.55, 0.0, 0.55):
                self.tubo("dito", [(s * x, 0.4, z - 0.2, thick * 0.8), (s * x + foot * math.sin(a), 0.14, z - 0.2 - foot * math.cos(a), thick * 0.35)], sides=4, lit=0.6)
            self.tubo("dito", [(s * x, 0.36, z - 0.2, thick * 0.7), (s * x, 0.14, z + foot * 0.55, thick * 0.3)], sides=4, lit=0.5)

    def becco(self, stuff, y, z, long, thick, drop=0.0, sides=6, open_=None):
        self.su("head").di(stuff).tubo("becco", [(0, y, z, thick), (0, y - drop * 0.25, z - long * 0.5, thick * 0.66), (0, y - drop, z - long, thick * 0.1)], sides=sides, lit=lambda a, b: 0.68 if b < 3 else 0.42)

    def ali(self, paint, under, chord, kind="tondo", raised=0.6, fingers=0):
        """The open wings: paint(out, back) from the shoulder 0 to the tip 1, from the leading edge 0 to the trailing one 1."""
        x0, y0, z0, span = self.wing

        def shape(t):
            if kind == "punta":  # a falcon, a dove: swept back to a point
                return z0 - 0.5 * chord * 0.35 * math.sin(math.pi * min(1, t * 1.5)) + chord * 0.72 * max(0, t - 0.42) ** 1.35, chord * (1 - 0.16 * t - 0.78 * t ** 2.4)
            if kind == "largo":  # a buzzard, an owl: as deep all along, round at its end
                return z0 - chord * 0.16 * math.sin(math.pi * min(1, t * 1.25)) + chord * 0.2 * max(0, t - 0.6) ** 1.3, chord * (1 - 0.05 * t - 0.5 * t ** 6)
            return z0 - chord * 0.14 * math.sin(math.pi * min(1, t * 1.2)) + chord * 0.34 * max(0, t - 0.5) ** 1.4, chord * (1 - 0.1 * t - 0.62 * t ** 3.6)
        up = self.region(40, 16, lambda i, j: paint((i + 0.5) / 40, (j + 0.5) / 16), 0.03)
        low = self.region(40, 16, lambda i, j: under((i + 0.5) / 40, (j + 0.5) / 16), 0.03)
        for side, s in (("right", 1), ("left", -1)):
            for bone, a0, a1, n in ((side + "_wing", 0, 0.45, 3), (side + "_tip", 0.45, 1, 5)):
                self.su(bone)
                for k in range(n):
                    ta, tb = lerp(a0, a1, k / n), lerp(a0, a1, (k + 1) / n)
                    (za, da), (zb, db) = shape(ta), shape(tb)
                    for j in range(3):
                        p, q = j / 3, (j + 1) / 3
                        cut = fingers * (0.32 if (k % 2) else 0.0) if bone.endswith("tip") and j == 2 else 0
                        high = lambda f, t: y0 + raised * math.sin(math.pi * min(1, f * 1.1)) * (1 - 0.7 * t)  # noqa: E731
                        pts = [(s * (x0 + span * ta), high(p, ta), za + da * p), (s * (x0 + span * tb), high(p, tb), zb + db * p), (s * (x0 + span * tb), high(q, tb), zb + db * (q - cut * 0.4)), (s * (x0 + span * ta), high(q, ta), za + da * q)]
                        uv = [(ta, p), (tb, p), (tb, q), (ta, q)]
                        for sheet, way in ((up, 9), (low, -9)):
                            self.quad("body", "ala", [(x, y + (0 if way > 0 else -0.05), z) for x, y, z in pts], [sheet.at(*v) for v in uv], towards=(pts[0][0], pts[0][1] + way, pts[0][2] + 1))

    def chiuse(self, rings, paint, px=(26, 24)):
        """The wings folded along the body: rings for the right one."""
        self.su("folded")
        for s in (1, -1):
            self.pelle("ala_chiusa", [(s * x, y, z, a, b) for x, y, z, a, b in rings], lambda u, a, q, s=s: paint(u, a, q * s), 9, px, 2)

    def coda(self, y, z, long, wide, paint, drop=0.8, fork=0.0, n=6, base=0.45, under=None):
        rows = []
        for r in range(4):
            t = r / 3
            rows.append([((c / n * 2 - 1) * wide * lerp(base, 1, t), y - drop * t - 0.25 * abs(c / n * 2 - 1), z + long * t * (1 - (0.16 - fork) * abs(c / n * 2 - 1) ** 2)) for c in range(n + 1)])
        self.su("tail").lastra("coda", rows, lambda a, b: paint(a * 2 - 1, b), (22, 20), under=None if under is None else lambda a, b: under(a * 2 - 1, b))

    def finito(self):
        return quadrato(self)


def piume(c, a, b, much=0.14, across=9, along=14):
    """Feathers one over the other: a paler edge to each."""
    row = along * b
    k = (across * (a * 0.5 + 0.5) + (int(row) % 2) * 0.5) % 1
    edge = (row % 1) > 0.72
    return mix(c, WHITE, much * 0.7) if edge and 0.15 < k < 0.85 else shade(c, 1 - much * 0.5 * (row % 1))


def colombaccio():
    """The wood pigeon: blue grey, a breast the colour of wine, the white on the neck and across the wing."""
    s = Uccello(2920, 4.2, (0, 11.4, -6.2), (3.4, 10.6, -4.2, 17), (0, 8.4, 7.4))
    s.mat("becco", "#B8622E", "#F6C15A").mat("zampa", "#8E2C34", "#D9606A").mat("iride", "#C9C08A", "#F4EDC4")
    grey, wine, neck, white = hexc("#8394A8"), hexc("#BC8C98"), hexc("#5F8C80"), WHITE

    def body(u, a, q):
        c = mix(grey, wine, passa(0.15, -0.35, u) * passa(0.75, 0.3, a))
        c = mix(c, hexc("#B9BEC8"), passa(-0.3, -0.9, u) * passa(0.45, 0.8, a))
        return shade(piume(c, u, a, 0.08), 0.96 + 0.08 * u)
    s.su("body").pelle("corpo", [(0, 10.8, -7.0, 1.5, 1.7), (0, 9.4, -5.6, 3.1, 3.3), (0, 8.2, -2.4, 4.1, 4.3), (0, 8.2, 1.6, 3.9, 3.9), (0, 8.7, 5.6, 2.5, 2.5), (0, 8.9, 8.6, 1.1, 1.0)], body, 14)

    def head(u, a, q):
        c = mix(grey, hexc("#93A4B8"), 0.5)
        c = mix(c, neck, passa(0.5, 0.68, a) * 0.75)
        return white if 0.70 < a < 0.93 and abs(q) > 0.62 and u < 0.55 else c
    s.su("head").pelle("testa", [(0, 14.6, -10.0, 0.7, 0.7), (0, 14.8, -8.8, 1.5, 1.5), (0, 14.7, -7.2, 1.75, 1.75), (0, 13.2, -6.2, 1.55, 1.7), (0, 11.2, -5.8, 2.2, 2.3)], head, 11)
    s.occhi(1.42, 15.1, -8.4, 0.42, "iride"), s.becco("becco", 14.4, -10.0, 1.9, 0.5, 0.35)
    dark = hexc("#3A3E48")
    s.ali(lambda t, z: white if 0.40 < t < 0.52 and z < 0.72 else dark if t > 0.52 and z > 0.15 or z > 0.86 else shade(grey, 1.02 - 0.1 * z), lambda t, z: mix(hexc("#A9B4C2"), dark, 0.6 if t > 0.55 and z > 0.4 else 0), 7.4, "punta")
    s.chiuse([(2.9, 9.9, -4.6, 0.7, 1.0), (3.7, 9.2, -2.4, 0.9, 2.5), (3.7, 8.9, 1.6, 0.9, 2.7), (2.9, 9.0, 5.6, 0.7, 1.7), (1.7, 9.0, 10.4, 0.3, 0.5)], lambda u, a, q: white if u < -0.5 and 0.1 < a < 0.55 else mix(piume(grey, u, a), dark, passa(0.6, 0.85, a)))
    s.coda(8.7, 7.6, 7.6, 2.8, lambda x, a: hexc("#23262D") if a > 0.74 else grey if a < 0.45 else hexc("#A9B2BF"), 0.5)
    s.zampe("zampa", 0.42, 2.0, thigh=lambda u, a: hexc("#B9BEC8"))
    return s.finito()


def quaglia():
    """The quail: round, short in the tail, all pale streaks on brown, a cream line over the eye."""
    s = Uccello(2921, 2.6, (0, 8.8, -4.4), (3.0, 8.2, -3.4, 10), (0, 6.0, 6.0))
    s.mat("becco", "#5E5548", "#A89C86").mat("zampa", "#B08A62", "#E6C49C")
    brown, buff, dark, cream = hexc("#8C6844"), hexc("#CDA271"), hexc("#3E2C1E"), hexc("#EFDDB4")

    def body(u, a, q):
        if u > 0.05:
            streak = abs(q) % 0.36 < 0.09 and a > 0.12
            return cream if streak else mix(brown, dark, 0.75 if rumore(int(q * 9), int(a * 16)) > 0.6 else 0.15)
        c = mix(buff, hexc("#E9D3AC"), passa(-0.1, -0.8, u))
        return dark if u > -0.5 and a > 0.35 and rumore(int(q * 11), int(a * 14), 3) > 0.76 else cream if u > -0.55 and rumore(int(q * 10), int(a * 13), 7) > 0.86 else c
    s.su("body").pelle("corpo", [(0, 7.8, -6.0, 1.4, 1.6), (0, 6.6, -4.6, 3.1, 3.2), (0, 5.8, -1.6, 4.0, 4.0), (0, 5.9, 2.0, 3.7, 3.6), (0, 6.2, 5.2, 2.2, 2.1), (0, 6.1, 7.4, 0.7, 0.7)], body, 14, (52, 34))

    def head(u, a, q):
        if u > 0.86:
            return cream if abs(q) < 0.16 else dark
        if 0.42 < u < 0.74 and a > 0.12:
            return cream
        if a > 0.62 and u < -0.1:
            return mix(dark, brown, 0.5) if a < 0.76 else buff
        return mix(brown, dark, 0.35) if u > 0.1 else cream if u < -0.4 and a < 0.6 else buff
    s.su("head").pelle("testa", [(0, 10.6, -8.0, 0.55, 0.55), (0, 10.9, -6.9, 1.4, 1.35), (0, 10.8, -5.6, 1.6, 1.6), (0, 9.4, -4.8, 1.7, 1.8), (0, 7.9, -4.2, 2.3, 2.3)], head, 11)
    s.occhi(1.3, 11.0, -6.5, 0.4), s.becco("becco", 10.5, -8.0, 1.2, 0.42, 0.4)
    s.ali(lambda t, z: mix(brown, dark, 0.5 if int(t * 14 + z * 3) % 2 else 0.05) if t > 0.3 else cream if int(z * 9) % 3 == 0 else brown, lambda t, z: hexc("#B9A184"), 5.2, "tondo")
    s.chiuse([(2.6, 7.4, -3.8, 0.6, 0.8), (3.5, 6.6, -1.8, 0.9, 2.2), (3.4, 6.3, 1.4, 0.9, 2.3), (2.5, 6.2, 4.6, 0.6, 1.3), (1.5, 6.2, 6.8, 0.25, 0.4)], lambda u, a, q: cream if int((u + 1) * 7) % 3 == 0 and a > 0.1 else mix(brown, dark, 0.5 if rumore(int(u * 8), int(a * 14)) > 0.5 else 0.1))
    s.coda(6.2, 5.8, 2.6, 1.5, lambda x, a: cream if int(a * 6) % 2 else brown, 0.9)
    s.zampe("zampa", 0.34, 1.6, thigh=lambda u, a: buff)
    return s.finito()


def canterino(seed, colours, bill, legs, tail, beak=(1.7, 0.4, 0.15), size=1.0, eye=None, plump=1.0, hip=3.4):
    """The plan of the birds that sing on a branch: colours is (body, head, wing above, wing below, wing folded, tail), functions."""
    body, head, above, below, folded, tail_paint = colours
    s = Uccello(seed, hip, (0, hip + 6.6, -4.4), (2.7, hip + 5.6, -3.0, 10.5), (0, hip + 3.6, 5.4))
    s.mat("becco", *bill).mat("zampa", *legs)
    if eye:
        s.mat("iride", *eye)
    h = hip
    s.su("body").pelle("corpo", [(0, h + 6.2, -5.4, 1.4, 1.5), (0, h + 5.0, -4.0, 2.7 * plump, 2.8 * plump), (0, h + 3.8, -1.2, 3.2 * plump, 3.3 * plump), (0, h + 3.8, 2.0, 2.7 * plump, 2.7 * plump), (0, h + 4.0, 4.8, 1.6, 1.6), (0, h + 4.0, 6.8, 0.6, 0.6)], body, 13)
    s.su("head").pelle("testa", [(0, h + 8.5, -7.7, 0.55, 0.55), (0, h + 8.9, -6.6, 1.55, 1.5), (0, h + 8.8, -5.1, 1.8, 1.8), (0, h + 7.4, -4.2, 1.75, 1.9), (0, h + 5.9, -3.8, 2.1, 2.2)], head, 12, (44, 30))
    s.occhi(1.5, h + 9.0, -6.2, 0.42 if not eye else 0.5, "iride" if eye else None)
    s.becco("becco", h + 8.4, -7.6, *beak)
    s.ali(above, below, 5.0 * size, "tondo")
    s.chiuse([(2.3, h + 5.2, -3.4, 0.5, 0.7), (2.9 * plump, h + 4.7, -1.6, 0.7, 1.7), (2.7 * plump, h + 4.4, 1.2, 0.7, 1.7), (2.0, h + 4.3, 4.2, 0.45, 1.0), (1.1, h + 4.2, 6.8, 0.2, 0.35)], folded)
    s.coda(h + 4.0, 5.4, *tail, tail_paint, 0.5, 0.06)
    s.zampe("zampa", 0.24, 1.5, 1.1)
    return s


def merlo():
    """The blackbird: black all over, a bill like a carrot, a golden ring round the eye."""
    black, soft = hexc("#1D1D22"), hexc("#34343C")
    plain = lambda u, a, q=0: piume(mix(black, soft, 0.5 * passa(-0.6, 0.8, u)), u, a, 0.05)  # noqa: E731
    return canterino(2922, (plain, lambda u, a, q: mix(black, soft, 0.4 * passa(-0.4, 0.9, u)), lambda t, z: mix(black, soft, 0.6 if int(t * 16) % 2 else 0.1), lambda t, z: soft, plain, lambda x, a: mix(black, soft, 0.5 if int((x + 1) * 5) % 2 else 0)),
                     ("#C2660E", "#FFB62E"), ("#4A3224", "#7A5640"), (6.8, 1.9), (2.0, 0.42, 0.1), eye=("#C98A12", "#FFC94A")).finito()


def tordo():
    """The song thrush: olive brown above, cream below with dark drops."""
    olive, cream, spot, buff = hexc("#7E6A4C"), hexc("#F1E6CC"), hexc("#3A2C1E"), hexc("#D9A860")

    def body(u, a, q):
        if u > -0.02 + 0.1 * (rumore(int(q * 9), int(a * 12)) - 0.5):
            return piume(olive, u, a, 0.07)
        c = mix(cream, buff, 0.4 * passa(0.5, 0.05, a) * passa(-0.9, -0.2, u))
        g, k = int((q + 1) * 6 + (int(a * 14) % 2) * 0.5), int(a * 14)
        return spot if u > -0.93 and a < 0.82 and (g + k) % 2 == 0 and rumore(g, k, 5) > 0.3 and abs(((q + 1) * 6 + (k % 2) * 0.5) % 1 - 0.5) < 0.3 else c

    def head(u, a, q):
        if u > 0.02:
            return mix(olive, hexc("#8C7654"), 0.3)
        return spot if u > -0.5 and 0.3 < a < 0.55 and rumore(int(q * 8), int(a * 12)) > 0.62 else mix(cream, buff, 0.35 if u > -0.4 else 0)
    return canterino(2923, (body, head, lambda t, z: buff if 0.3 < z < 0.38 and t < 0.6 else mix(olive, spot, 0.35 if z > 0.5 and int(t * 16) % 2 else 0), lambda t, z: mix(buff, hexc("#C9B08A"), z), lambda u, a, q: buff if 0.28 < a < 0.34 or 0.46 < a < 0.51 else piume(olive, u, a, 0.1), lambda x, a: olive),
                     ("#5A4A34", "#A08A60"), ("#B08A6A", "#E3C2A0"), (5.0, 1.6), (1.8, 0.38, 0.12)).finito()


def pettirosso():
    """The robin: a round thing with an orange face."""
    olive, orange, white, grey = hexc("#7A6E54"), hexc("#E06A26"), hexc("#EFEBE0"), hexc("#9FA6AC")

    def body(u, a, q):
        if u > 0.12:
            return piume(olive, u, a, 0.05)
        red = passa(0.46, 0.34, a) * passa(-1.2, -0.9, u)
        return mix(mix(white, hexc("#CDBFA4"), passa(-0.5, 0.1, u)), orange, red) if u < -0.02 or a > 0.4 else grey

    def head(u, a, q):
        front = passa(0.72, 0.6, a)
        if u > 0.62 or a > 0.62 and u > -0.05:
            return olive
        return grey if 0.5 < u <= 0.62 and a > 0.3 else mix(olive, orange, 1 if u < 0.5 and (a < 0.62 or u < -0.1) else front)
    return canterino(2924, (body, head, lambda t, z: mix(olive, hexc("#4E4636"), 0.5 if z > 0.45 and int(t * 16) % 2 else 0), lambda t, z: hexc("#CFC2A6"), lambda u, a, q: hexc("#D9B06C") if 0.38 < a < 0.42 else piume(olive, u, a, 0.08), lambda x, a: olive),
                     ("#2C241E", "#5E5044"), ("#5E4434", "#9A7458"), (4.4, 1.3), (1.2, 0.3, 0.05), plump=1.12, hip=3.8).finito()


def cardellino():
    """The goldfinch: a red mask, white cheeks, a black cap, and the gold across the wing."""
    tan, white, black, red, gold = hexc("#B98F63"), hexc("#F2EDE2"), hexc("#1B1A1C"), hexc("#C42A24"), hexc("#F4C61E")

    def head(u, a, q):
        if a < 0.36 and u > -0.75:
            return red
        if u > 0.6 or a > 0.58 and abs(q) > 0.45 and u > -0.35 and a < 0.76:
            return black
        return white if a < 0.62 and u < 0.6 else tan
    return canterino(2925, (lambda u, a, q: piume(tan, u, a, 0.05) if u > 0 else mix(white, tan, 0.8 * passa(0.5, 0.95, abs(q)) * passa(0.7, 0.3, a)), head,
                            lambda t, z: gold if 0.34 < z < 0.66 and t > 0.12 else white if z > 0.93 and int(t * 12) % 2 else black if z > 0.2 or t > 0.4 else tan, lambda t, z: gold if 0.35 < z < 0.65 and t > 0.2 else hexc("#C9C4B8"),
                            lambda u, a, q: gold if 0.34 < a < 0.56 and u < 0.35 else white if a > 0.62 and int(a * 22) % 4 == 0 else black if a > 0.14 else tan, lambda x, a: white if a > 0.88 or abs(x) > 0.7 and 0.5 < a < 0.7 else black),
                     ("#B79A84", "#F4DCC8"), ("#9A7460", "#D9B098"), (4.4, 1.3), (1.7, 0.46, 0.05), plump=0.96).finito()


def gazza():
    """The magpie: black and white, and a tail as long as itself with green and blue in it."""
    black, white, green, blue = hexc("#18191E"), hexc("#F3F3F0"), hexc("#1F5C52"), hexc("#24427E")
    s = Uccello(2926, 5.0, (0, 12.4, -5.6), (3.2, 11.4, -3.8, 15), (0, 9.4, 6.4))
    s.mat("becco", "#101114", "#3E4048").mat("zampa", "#101114", "#3A3C44")
    s.su("body").pelle("corpo", [(0, 11.8, -6.4, 1.6, 1.8), (0, 10.4, -5.0, 3.0, 3.2), (0, 9.2, -1.8, 3.8, 3.9), (0, 9.2, 1.8, 3.4, 3.3), (0, 9.6, 5.2, 2.0, 2.0), (0, 9.6, 7.6, 0.9, 0.9)], lambda u, a, q: white if u < 0.35 and 0.30 < a < 0.80 else piume(black, u, a, 0.05), 14)
    s.su("head").pelle("testa", [(0, 14.9, -9.8, 0.8, 0.8), (0, 15.3, -8.4, 1.75, 1.75), (0, 15.2, -6.8, 2.0, 2.0), (0, 13.6, -5.8, 1.9, 2.0), (0, 11.8, -5.2, 2.4, 2.5)], lambda u, a, q: mix(black, hexc("#2C3040"), 0.4 * passa(0, 0.9, u)), 12)
    s.occhi(1.62, 15.5, -8.2, 0.42), s.becco("becco", 14.7, -9.7, 2.7, 0.62, 0.5)
    s.ali(lambda t, z: white if t > 0.55 and 0.25 < z < 0.86 else blue if 0.2 < t <= 0.55 and z > 0.4 else white if t < 0.14 else black, lambda t, z: white if t > 0.6 and z > 0.25 else hexc("#3A3C44"), 7.0, "tondo", fingers=0.6)
    s.chiuse([(2.6, 11.0, -4.2, 0.6, 0.9), (3.5, 10.3, -2.2, 0.8, 2.2), (3.4, 10.0, 1.4, 0.8, 2.2), (2.6, 9.9, 4.8, 0.55, 1.4), (1.5, 9.8, 7.8, 0.22, 0.4)], lambda u, a, q: white if u > 0.35 and a < 0.42 else mix(black, blue, 0.75 if u < 0.2 and a > 0.35 else 0))
    s.coda(9.6, 6.8, 14.5, 2.1, lambda x, a: mix(green, blue, passa(0.55, 0.85, a)) if abs(x) < 0.75 else black, -0.6, -0.3, base=0.6)
    s.zampe("zampa", 0.36, 2.0, thigh=lambda u, a: black)
    return s.finito()


def beccaccia():
    """The woodcock: dead leaves with a long bill, the eyes set far back, bars across its crown."""
    s = Uccello(2927, 2.8, (0, 9.6, -4.8), (3.4, 9.2, -3.6, 13), (0, 6.8, 6.6))
    s.mat("becco", "#8A6A50", "#D9B694").mat("zampa", "#A07E68", "#DDB8A0")
    rust, dark, pale, grey = hexc("#A0633A"), hexc("#3A261A"), hexc("#DDB98A"), hexc("#B9A68E")

    def leaves(u, a, q):
        n = rumore(int(q * 8 + 20), int(a * 15))
        band = abs(abs(q) - 0.5) < 0.07 and u > 0.3
        return pale if band else dark if n > 0.66 else rust if n > 0.28 else grey

    def body(u, a, q):
        if u > 0.02:
            return leaves(u, a, q)
        return mix(pale, hexc("#8A6242"), 0.75) if int(a * 26) % 2 and u > -0.95 else pale
    s.su("body").pelle("corpo", [(0, 8.6, -6.4, 1.6, 1.8), (0, 7.4, -5.0, 3.3, 3.4), (0, 6.6, -1.8, 4.2, 4.1), (0, 6.6, 2.0, 3.9, 3.7), (0, 6.9, 5.4, 2.3, 2.2), (0, 6.8, 7.8, 0.8, 0.8)], body, 14, (52, 36))

    def head(u, a, q):
        if u > 0.5 and a > 0.42:
            return pale if int(a * 17) % 3 == 0 else dark
        if abs(q) > 0.5 and -0.1 < u < 0.22 and a < 0.4:
            return dark
        return mix(pale, rust, 0.35 if u > 0 else 0.1)
    s.su("head").pelle("testa", [(0, 11.4, -9.6, 0.7, 0.7), (0, 11.8, -8.0, 1.5, 1.5), (0, 11.9, -6.2, 1.95, 1.95), (0, 10.4, -4.9, 2.1, 2.1), (0, 8.8, -4.4, 2.6, 2.6)], head, 12)
    s.occhi(1.72, 12.4, -6.2, 0.56), s.becco("becco", 11.2, -9.5, 7.2, 0.42, 1.1)
    s.ali(lambda t, z: mix(rust, dark, 0.8 if int(t * 18 + z * 4) % 2 else 0) if z > 0.25 else mix(rust, grey, 0.5), lambda t, z: mix(pale, rust, 0.35 if int(t * 18 + z * 4) % 2 else 0.05), 6.8, "tondo")
    s.chiuse([(2.8, 8.6, -4.2, 0.6, 0.9), (3.8, 7.7, -2.0, 0.9, 2.4), (3.7, 7.3, 1.6, 0.9, 2.5), (2.7, 7.0, 5.0, 0.6, 1.5), (1.6, 6.9, 7.8, 0.25, 0.4)], lambda u, a, q: leaves(u * 0.5 + 0.5, a, u))
    s.coda(6.9, 6.4, 3.4, 2.0, lambda x, a: hexc("#D9D4CC") if a > 0.84 else dark if a > 0.6 else rust, 0.9)
    s.zampe("zampa", 0.36, 1.8, thigh=lambda u, a: pale)
    return s.finito()


def coturnice():
    """The rock partridge of Sicily: a white bib with a black border, coral bill and legs, bars down its sides."""
    s = Uccello(2928, 3.6, (0, 11.4, -5.6), (3.8, 10.4, -4.0, 13), (0, 7.8, 7.0))
    s.mat("becco", "#A8221E", "#F0584A").mat("zampa", "#A8221E", "#EE6A58")
    blue, buff, black, white, rust = hexc("#8C98A6"), hexc("#D9A864"), hexc("#1C1A1C"), WHITE, hexc("#9A4E2A")

    def body(u, a, q):
        if u > 0.25:
            return piume(mix(blue, hexc("#A08C78"), 0.45 * passa(0.2, 0.6, a)), u, a, 0.06)
        if a > 0.30 and u > -0.72 and abs(q) > 0.45:  # the bars
            k = (a * 11) % 1
            return black if k < 0.18 or 0.44 < k < 0.6 else white if 0.18 <= k < 0.44 else rust
        return mix(blue, buff, passa(0.34, 0.5, a) * passa(-0.3, -0.7, u))
    s.su("body").pelle("corpo", [(0, 10.6, -7.0, 1.7, 1.9), (0, 9.0, -5.4, 3.7, 3.8), (0, 7.8, -1.8, 4.8, 4.8), (0, 7.8, 2.4, 4.4, 4.2), (0, 8.1, 6.0, 2.6, 2.5), (0, 7.9, 8.6, 0.9, 0.9)], body, 15, (60, 40))

    def head(u, a, q):
        line = abs((u + 0.12) - 1.15 * (0.5 - a)) < 0.17 and 0.1 < a < 0.66 or 0.62 < a < 0.74 and u < 0.05
        if line:
            return black
        inside = u < -0.12 + 1.15 * (0.5 - a) and a < 0.66
        return white if inside or 0.36 < u < 0.5 and 0.3 < a < 0.6 else blue
    s.su("head").pelle("testa", [(0, 13.7, -9.8, 0.7, 0.7), (0, 14.2, -8.4, 1.65, 1.6), (0, 14.1, -6.8, 1.95, 1.9), (0, 12.4, -5.8, 2.0, 2.1), (0, 10.6, -5.2, 2.8, 2.8)], head, 13, (52, 36))
    s.occhi(1.55, 14.5, -8.0, 0.42), s.becco("becco", 13.7, -9.7, 1.6, 0.6, 0.6)
    s.ali(lambda t, z: buff if t > 0.5 and int(t * 20) % 3 == 0 and z > 0.35 else mix(blue, hexc("#6A5C50"), 0.6 if t > 0.45 else 0.35), lambda t, z: hexc("#B9AFA4"), 6.8, "tondo")
    s.chiuse([(3.2, 9.8, -4.4, 0.6, 1.0), (4.3, 9.0, -2.0, 0.8, 2.3), (4.2, 8.6, 1.8, 0.8, 2.4), (3.0, 8.4, 5.4, 0.55, 1.4), (1.8, 8.2, 8.0, 0.22, 0.4)], lambda u, a, q: piume(mix(blue, hexc("#97806A"), 0.6), u, a, 0.1))
    s.coda(8.0, 6.8, 4.6, 2.2, lambda x, a: rust if abs(x) > 0.35 and a > 0.35 else blue, 1.2)
    s.zampe("zampa", 0.44, 2.0, thigh=lambda u, a: buff)
    return s.finito()


def falco(seed, colours, chord, span, kind, bill=(1.7, 0.7, 1.0), tail=(8.5, 2.2), size=1.0, fingers=0.0, eye=("#1A120C", "#3A2A1C"), ring="#F0C22E", hip=4.6):
    """The plan of the birds with a hook: upright, long in the wing."""
    body, head, above, below, folded, tail_paint, thigh = colours
    s = Uccello(seed, hip, (0, hip + 9.2, -4.2), (3.4, hip + 8.2, -2.6, span), (0, hip + 4.2, 6.0))
    s.mat("becco", "#2A2E36", "#7C8794").mat("cera", "#C99A1C", "#FFE05E").mat("zampa", "#C99A1C", "#FFDC58").mat("iride", *eye)
    h = hip
    s.su("body").pelle("corpo", [(0, h + 9.0, -4.8, 1.8, 1.9), (0, h + 7.4, -3.6, 3.4 * size, 3.4 * size), (0, h + 5.4, -0.8, 3.9 * size, 3.9 * size), (0, h + 4.6, 2.6, 3.2 * size, 3.2 * size), (0, h + 4.4, 5.6, 1.9, 1.9), (0, h + 4.2, 8.0, 0.8, 0.8)], body, 14, (56, 40))
    s.su("head").pelle("testa", [(0, h + 11.7, -8.4, 0.8, 0.8), (0, h + 12.3, -7.2, 1.9, 1.8), (0, h + 12.3, -5.4, 2.25, 2.15), (0, h + 10.6, -4.2, 2.2, 2.3), (0, h + 8.8, -3.6, 2.8, 2.8)], head, 13, (52, 34))
    s.occhi(1.78, h + 12.5, -6.9, 0.56, "iride")
    s.su("head").di("cera").tubo("cera", [(0, h + 11.8, -8.0, bill[1] * 1.1), (0, h + 11.7, -8.9, bill[1] * 0.9)], sides=7, lit=0.7)
    s.di("becco").tubo("becco", [(0, h + 11.7, -8.8, bill[1] * 0.86), (0, h + 11.3, -9.7, bill[1] * 0.62), (0, h + 10.5, -10.0, bill[1] * 0.3), (0, h + 10.0, -9.8, 0.06)], sides=7, lit=0.6)
    s.ali(above, below, chord, kind, 0.8, fingers)
    s.chiuse([(2.8, h + 8.0, -3.0, 0.7, 1.0), (3.7 * size, h + 6.8, -1.2, 0.9, 2.5), (3.6 * size, h + 5.8, 2.2, 0.85, 2.4), (2.6, h + 5.0, 6.0, 0.55, 1.5), (1.3, h + 4.2, 10.4, 0.25, 0.5)], folded)
    s.coda(h + 4.2, 6.2, *tail, tail_paint, 1.6)
    s.zampe("zampa", 0.46, 2.1, 1.7, thigh, 0.0)
    return s


def gheppio():
    """The kestrel: grey head, the back like brick with black drops, a grey tail with one black band."""
    grey, brick, black, cream = hexc("#8E9AA8"), hexc("#B8622F"), hexc("#26201E"), hexc("#EBD3A6")
    spots = lambda u, a, q: black if rumore(int(q * 7 + 9), int(a * 11)) > 0.72 else brick  # noqa: E731
    return falco(2929, (lambda u, a, q: spots(u, a, q) if u > 0.05 else black if rumore(int(q * 9), int(a * 15), 2) > 0.76 and u > -0.9 else cream,
                        lambda u, a, q: black if abs(q) > 0.55 and -0.75 < u < 0.05 and 0.26 < a < 0.36 else cream if u < -0.2 and a < 0.6 else grey,
                        lambda t, z: black if t > 0.5 else spots(1, t * 2, z * 2), lambda t, z: mix(cream, black, 0.55 if int(t * 22) % 3 == 0 and z > 0.25 else 0), lambda u, a, q: black if a > 0.62 else spots(u, a, u * 1.4),
                        lambda x, a: WHITE if a > 0.94 else black if a > 0.8 else grey, lambda u, a: cream), 6.4, 19, "punta", tail=(10.5, 2.3), size=0.92).finito()


def poiana():
    """The buzzard: brown, a pale half moon on its breast, wings like doors."""
    brown, dark, pale = hexc("#6A4A32"), hexc("#3C2A1E"), hexc("#E3CDA6")

    def body(u, a, q):
        if u > 0:
            return piume(mix(brown, dark, 0.3), u, a, 0.12)
        moon = 0.26 < a < 0.44
        return mix(pale, brown, 0.1 if moon else 0.55 + 0.35 * (int(a * 24) % 2))
    return falco(2930, (body, lambda u, a, q: mix(brown, pale, 0.45) if u < -0.3 else piume(brown, u, a, 0.1), lambda t, z: dark if t > 0.82 or z > 0.88 else piume(brown, t * 2 - 1, z, 0.1),
                        lambda t, z: dark if t > 0.86 or z > 0.9 else mix(pale, brown, 0.7 if z < 0.35 else 0.4 if int(t * 20) % 2 else 0.05), lambda u, a, q: mix(piume(brown, u, a, 0.14), dark, passa(0.6, 0.9, a)),
                        lambda x, a: dark if a > 0.9 else mix(brown, pale, 0.4 if int(a * 14) % 2 else 0), lambda u, a: mix(brown, pale, 0.2)), 9.4, 22, "largo", tail=(7.6, 3.2), size=1.12, fingers=1.0, eye=("#6A4418", "#B98A3C")).finito()


def pellegrino():
    """The peregrine: slate above, fine bars below, the black moustache."""
    slate, white, black = hexc("#56667A"), hexc("#EFE9DC"), hexc("#1E222A")

    def head(u, a, q):
        if u > 0.12 or abs(q) > 0.62 and 0.22 < a < 0.44 and u > -0.75:
            return mix(black, slate, 0.25)
        return white if a < 0.72 else slate
    return falco(2931, (lambda u, a, q: piume(slate, u, a, 0.1) if u > 0.1 else black if int(a * 30) % 3 == 0 and a > 0.3 and u > -0.95 else white, head, lambda t, z: black if t > 0.6 and z > 0.3 else piume(slate, t * 2 - 1, z, 0.1),
                        lambda t, z: mix(white, black, 0.6 if int(t * 24 + z * 3) % 2 else 0.05), lambda u, a, q: mix(piume(slate, u, a, 0.12), black, passa(0.55, 0.85, a)), lambda x, a: WHITE if a > 0.95 else black if int(a * 13) % 2 else slate,
                        lambda u, a: white if int(a * 10) % 2 else mix(white, black, 0.5)), 7.0, 20, "punta", tail=(7.4, 2.3), size=1.06).finito()


def barbagianni():
    """The barn owl: a white heart for a face, gold with grey dust above, white below, on long legs."""
    s = Uccello(2932, 5.6, (0, 15.4, -2.6), (3.8, 14.4, -1.6, 20), (0, 9.4, 5.0))
    s.mat("becco", "#C9B49A", "#F6E8D4").mat("zampa", "#B79A78", "#E9D2B0")
    gold, dust, white = hexc("#D9A654"), hexc("#A9A298"), hexc("#F8F4EA")
    above = lambda u, a, q: hexc("#4A4038") if rumore(int(q * 12), int(a * 20), 4) > 0.94 else dust if rumore(int(q * 9), int(a * 15)) > 0.62 else gold  # noqa: E731
    s.su("body").pelle("corpo", [(0, 15.4, -3.4, 2.4, 2.4), (0, 13.4, -2.8, 3.9, 3.6), (0, 10.8, -0.8, 4.1, 4.0), (0, 9.4, 2.2, 3.2, 3.2), (0, 9.2, 4.6, 1.9, 1.9), (0, 9.0, 6.6, 0.8, 0.8)], lambda u, a, q: above(u, a, q) if u > 0.12 else hexc("#7A6A58") if rumore(int(q * 10), int(a * 16), 9) > 0.95 else white, 14, (52, 38))
    s.su("head").pelle("testa", [(0, 17.9, -5.6, 2.6, 2.8), (0, 17.9, -5.0, 3.3, 3.4), (0, 18.0, -3.6, 3.7, 3.6), (0, 17.6, -1.6, 3.0, 3.0), (0, 16.4, -0.4, 1.4, 1.4)], lambda u, a, q: above(u, a, q) if u > -0.3 else white, 15, (52, 26))
    # the heart: two discs that meet at the bill, and the point of it below
    for q in (-1, 1):
        def side(i, j, q=q):
            x, y = (i + 0.5) / 10 - 1, 1 - (j + 0.5) / 10
            return hexc("#A06A34") if math.hypot(x, y) > 0.84 and x * q > -0.25 else mix(white, hexc("#DDBE9C"), 0.6 * passa(0.55, 0.0, math.hypot(x + 0.35 * q, y - 0.05)))
        s.disc("body", "faccia", ((q * 1.25, 18.25, -7.15 - 0.02 * q), (2.35, 0, 0), (0, 2.75, 0)), 14, s.region(20, 20, side, 0.02), (q * 1.25, 18.2, 0))
    s.di("luce").quad("body", "faccia", [(1.9, 16.6, -7.12), (-1.9, 16.6, -7.12), (0, 14.7, -6.9)], [s.tone(0.6, k) for k in range(3)], towards=(0, 16, -20))
    for q in (-1, 1):
        s.di("occhio").palla("occhio", (q * 1.35, 18.3, -7.0), 0.62, 7, 5, (1, 1, 0.5), 0.3), s.di("luce").palla("luce", (q * 1.15, 18.6, -7.35), 0.17, 4, 3, lit=0.9)
    s.becco("becco", 17.0, -6.9, 0.9, 0.5, 1.4)
    s.ali(lambda t, z: mix(gold, dust, 0.6 if rumore(int(t * 18), int(z * 6)) > 0.5 else 0) if int(t * 16) % 4 or z < 0.4 else hexc("#9A7A48"), lambda t, z: white, 8.6, "largo", fingers=0.3)
    s.chiuse([(3.2, 14.2, -2.0, 0.7, 1.1), (4.0, 12.6, -0.4, 0.9, 2.7), (3.8, 11.0, 2.4, 0.85, 2.6), (2.7, 9.8, 5.4, 0.55, 1.6), (1.4, 8.9, 8.6, 0.25, 0.5)], lambda u, a, q: above(u, a, u))
    s.coda(9.0, 5.0, 4.4, 2.1, lambda x, a: gold if int(a * 9) % 3 else dust, 1.4)
    s.zampe("zampa", 0.44, 2.0, 1.6, lambda u, a: white, 0.2)
    return s.finito()


def upupa():
    """The hoopoe: pink sand, zebra wings, a fan on its head that ends in black."""
    sand, black, white = hexc("#D99F74"), hexc("#1C1A1C"), hexc("#F4F0E6")
    bars = lambda t, z: black if int(z * 7) % 2 == 0 else white  # noqa: E731
    s = canterino(2933, (lambda u, a, q: mix(sand, white, passa(-0.2, -0.9, u) * passa(0.4, 0.8, a)) if u < 0.2 or a < 0.3 else black if int(a * 12) % 2 else white, lambda u, a, q: shade(sand, 1.02), lambda t, z: bars(t, z) if t < 0.6 else white if 0.3 < z < 0.42 else black,
                         lambda t, z: mix(bars(t, z), sand, 0.2), lambda u, a, q: black if int(a * 11) % 2 == 0 else mix(white, sand, 0.15), lambda x, a: white if 0.45 < a < 0.62 else black),
                  ("#3A3430", "#7A6E64"), ("#6A6460", "#A9A29A"), (6.4, 1.8), (5.8, 0.36, 1.6), 1.35, hip=2.6)
    h = 2.6
    fan = s.region(10, 24, lambda i, j: black if j < 6 else white if j < 8 else shade(sand, 1.06), 0.03)
    s.su("head")
    for k in range(7):  # the feathers of the crest, one behind the other
        a = math.radians(-58 + 24 * k)
        x0, y0, z0 = 0.0, h + 10.4 - 0.12 * k, -6.6 + 0.42 * k
        up, back = math.cos(a), math.sin(a)
        long = 4.6 - 0.18 * abs(k - 2)
        side = (up * 0.62, -back * 0.62)  # across the feather, in the plane of the fan
        pts = [(x0, y0 + up * long - side[1] * 0.0 + side[1], z0 + back * long + side[0]), (x0, y0 + up * long - side[1], z0 + back * long - side[0]), (x0, y0 - side[1] * 0.5, z0 - side[0] * 0.5), (x0, y0 + side[1] * 0.5, z0 + side[0] * 0.5)]
        for way in (-1, 1):
            s.quad("body", "ciuffo", [(way * (0.04 + 0.02 * k), y, z) for _, y, z in pts], [fan.at(0, 0), fan.at(1, 0), fan.at(1, 1), fan.at(0, 1)], towards=(way * 9, h + 12, -5))
    return s.finito()


# ---------------------------------------------------------------- the ones with fur

class Peloso(Selvatico):
    """On four legs, its nose to the front: body, head, tail, two ears, legs fr fl br bl."""

    def __init__(self, seed, hip, neck, tail, legs, ears, size=128):
        super().__init__(seed, size)
        self.bone("body", (0, hip, 0))
        self.bone("head", neck, "body"), self.bone("tail", tail, "body")
        for side, s in (("right", 1), ("left", -1)):
            self.bone("ear_" + side, (s * ears[0], ears[1], ears[2]), "head")
        for name, s, k in (("fr", 1, 0), ("fl", -1, 0), ("br", 1, 1), ("bl", -1, 1)):
            x, y, z = legs[k]
            self.bone(name, (s * x, y, z), "body")

    def gambe(self, front, back, paint, foot=None):
        """The legs: rings for the right one, for the fore and the hind; paint(along)."""
        for name, s, rings in (("fr", 1, front), ("fl", -1, front), ("br", 1, back), ("bl", -1, back)):
            self.su(name).pelle("zampa", [(s * x, y, z, a, b) for x, y, z, a, b in rings], lambda u, a, q: paint(a), 8, (14, 18), 2)

    def orecchie(self, long, wide, lean, back, inside, outside, tip=None, base=None, pointed=0.0):
        """An ear like a leaf, hollow in front: long, wide, how much it leans out and back."""
        px = (12, 18)
        for side, s in (("right", 1), ("left", -1)):
            x0, y0, z0 = self.bones["ear_" + side][1]
            out = self.region(*px, lambda i, j: tip if tip and j < 4 else shade(outside, 1.05 - 0.01 * j), 0.04)
            inn = self.region(*px, lambda i, j: tip if tip and j < 2 else mix(inside, outside, 0.8 if i in (0, 1, px[0] - 1, px[0] - 2) else 0), 0.03)
            self.su("ear_" + side)
            n, rows = 5, []
            for r in range(n + 1):
                t = r / n  # from the tip down
                w = wide * (math.sin(math.pi * min(1, 0.12 + 0.6 * t)) if not pointed else t ** pointed) / 2
                h = long * (1 - t)
                rows.append([(x0 + s * lean * (1 - t) + c * w, y0 + h, z0 + back * (1 - t) + abs(c) * -wide * 0.22) for c in (-1, 0, 1)])
            for r in range(n):
                for c in range(2):
                    four = [rows[r][c], rows[r][c + 1], rows[r + 1][c + 1], rows[r + 1][c]]
                    uv = [(c / 2, r / n), ((c + 1) / 2, r / n), ((c + 1) / 2, (r + 1) / n), (c / 2, (r + 1) / n)]
                    mid = [sum(p[k] for p in four) / 4 for k in range(3)]
                    self.quad("body", "orecchio", four, [inn.at(*v) for v in uv], towards=(mid[0], mid[1], mid[2] - 9))
                    self.quad("body", "orecchio", [(x, y, z + 0.12) for x, y, z in four], [out.at(*v) for v in uv], towards=(mid[0], mid[1], mid[2] + 9))

    def finito(self):
        return quadrato(self)


def pelo(c, a, b, much=0.16, n=22):
    """Fur: short strokes, darker and lighter."""
    v = rumore(int(a * n), int(b * n * 1.4))
    return shade(c, 1 - much / 2 + much * v)


def coniglio(hare=False):
    """The wild rabbit: grey brown, rust behind its ears, a white tail it shows when it runs. {@code hare}: the Italian hare, longer in the ear and in the leg, redder, black at the tips."""
    fur, belly, rust = (hexc("#A8744A"), hexc("#F2E8D6"), hexc("#8E6E58")) if hare else (hexc("#94816A"), hexc("#E9E0D0"), hexc("#B07848"))
    k = 1.25 if hare else 1.0
    lift = 2.4 if hare else 0.0
    s = Peloso(2935 if hare else 2934, 5.5 + lift, (0, 8.6 + lift, -6.2), (0, 6.6 + lift, 7.6), ((1.9, 4.8 + lift, -4.6), (2.6, 5.4 + lift, 4.2)), (0.95, 13.2 + lift, -6.4))
    s.mat("naso", "#8A5A50", "#D9A094")

    def body(u, a, q):
        c = pelo(mix(fur, hexc("#4E4238"), 0.35 if u > 0.4 and rumore(int(q * 13), int(a * 24)) > 0.6 else 0), q, a, 0.2)
        return mix(c, belly, passa(-0.35, -0.65, u))
    s.su("body").pelle("corpo", [(0, 8.2 + lift, -7.2, 1.8, 1.9), (0, 6.8 + lift, -5.4, 2.8, 3.1), (0, 6.4 + lift, -1.8, 3.2, 3.6), (0, 6.6 + lift, 2.2, 3.9, 4.4), (0, 6.2 + lift, 5.6, 3.5, 3.9), (0, 5.6 + lift, 8.0, 1.6, 1.9)], body, 14, (52, 36))
    s.su("head").pelle("testa", [(0, 9.6 + lift, -11.4, 0.7, 0.8), (0, 10.1 + lift, -10.2, 1.45, 1.5), (0, 10.9 + lift, -8.2, 2.0, 2.2), (0, 11.0 + lift, -6.2, 1.95, 2.1), (0, 9.0 + lift, -5.2, 2.0, 2.2)], lambda u, a, q: belly if u < -0.45 and a < 0.7 or abs(q) > 0.7 and 0.34 < a < 0.44 and u > 0.1 and rumore(int(u * 9), 3) > 0.4 else rust if a > 0.78 and u > 0.3 else pelo(fur, q, a), 12, (40, 30))
    s.occhi(1.72, 11.4 + lift, -8.8, 0.6), s.su("head").di("naso").palla("naso", (0, 9.9 + lift, -11.8), 0.42, 6, 4, (1.1, 0.8, 0.8), 0.6)
    for q in (-1, 1):  # whiskers
        for dy in (-0.25, 0.15):
            s.di("luce").tubo("baffo", [(q * 0.7, 9.7 + lift + dy, -11.0, 0.045), (q * 3.0, 9.8 + lift + dy * 3, -10.4, 0.02)], sides=3, lit=0.6)
    s.orecchie(6.2 * k * (1.12 if hare else 1), 1.9, 0.7, 1.3, hexc("#D9B09A"), fur, hexc("#1E1A18") if hare else hexc("#5E5044"))
    s.su("tail").pelle("coda", [(0, 7.0 + lift, 7.4, 0.8, 0.8), (0, 7.9 + lift, 8.4, 1.5, 1.4), (0, 8.7 + lift, 8.6, 0.6, 0.6)], lambda u, a, q: hexc("#2A2420") if u > 0.3 and q * q < 0.5 and hare else belly, 9, (16, 12), 2)
    s.gambe([(1.9, 5.4 + lift, -4.8, 1.3, 1.6), (1.9, 3.0 + lift, -4.9, 0.85, 0.9), (1.9, 1.2, -5.0, 0.7, 0.7), (1.9, 0.5, -5.9, 0.75, 0.5), (1.9, 0.35, -6.9, 0.3, 0.25)],
            [(2.8, 6.6 + lift, 3.6, 1.2, 2.0), (3.0, 5.0 + lift, 4.4, 1.7, 2.6), (2.9, 2.6, 5.6, 1.1, 1.4), (2.8, 0.9, 6.2, 0.85, 0.8), (2.8, 0.6, 3.2, 0.9, 0.55), (2.8, 0.45, 0.8, 0.45, 0.35)], lambda a: mix(pelo(fur, a, a * 3), belly, 0.35 if a > 0.7 else 0))
    return s.finito()


def volpe():
    """The fox: rust, a white throat, black stockings, and a brush with its end in the milk."""
    rust, white, black = hexc("#C0662E"), hexc("#F1E9DC"), hexc("#2A201C")
    s = Peloso(2936, 9.0, (0, 12.2, -8.4), (0, 10.6, 8.2), ((1.9, 8.4, -6.0), (2.0, 8.6, 5.6)), (1.45, 16.4, -9.4))
    s.mat("naso", "#0E0D0F", "#3A3438").mat("iride", "#8A5A14", "#E0A83A")
    s.su("body").pelle("corpo", [(0, 12.4, -8.8, 1.9, 2.2), (0, 10.8, -6.8, 2.7, 3.4), (0, 10.0, -2.6, 2.7, 3.1), (0, 10.2, 2.0, 2.5, 2.8), (0, 10.3, 5.8, 2.6, 3.0), (0, 10.4, 8.6, 1.3, 1.5)], lambda u, a, q: white if u < -0.55 or a < 0.16 and u < 0.1 else pelo(mix(rust, hexc("#8E4A22"), 0.5 * passa(0.5, 1, u)), q, a, 0.18), 13, (48, 38))
    s.su("head").pelle("testa", [(0, 13.0, -15.2, 0.62, 0.6), (0, 13.3, -13.8, 1.0, 1.0), (0, 13.9, -12.0, 1.45, 1.4), (0, 14.9, -10.2, 2.35, 2.2), (0, 14.8, -8.2, 2.3, 2.3), (0, 12.8, -7.2, 2.2, 2.5)], lambda u, a, q: white if u < -0.1 and a < 0.8 or abs(q) > 0.8 and u < 0.12 and 0.3 < a < 0.62 else black if abs(q) > 0.72 and 0.2 < a < 0.36 and u > 0.1 else pelo(rust, q, a), 13, (48, 34))
    s.occhi(1.42, 15.2, -11.3, 0.44, "iride"), s.su("head").di("naso").palla("naso", (0, 13.3, -15.6), 0.55, 7, 5, (1, 0.85, 0.8), 0.5)
    s.orecchie(3.6, 2.3, 0.7, 0.2, hexc("#EADBC8"), rust, black, pointed=0.8)
    s.su("tail").pelle("coda", [(0, 10.6, 8.0, 0.9, 0.9), (0, 9.8, 10.4, 1.5, 1.5), (0, 8.4, 14.0, 2.3, 2.3), (0, 7.4, 18.0, 2.2, 2.2), (0, 7.2, 21.0, 1.2, 1.2), (0, 7.4, 22.8, 0.2, 0.2)], lambda u, a, q: white if a > 0.78 + 0.06 * rumore(int(q * 9), 1) else pelo(mix(rust, hexc("#6E3A20"), 0.4 * passa(0.3, 1, u)), q, a, 0.26), 12, (36, 36))
    s.gambe([(1.9, 9.6, -6.2, 1.2, 1.7), (1.9, 6.0, -6.0, 0.85, 0.95), (1.9, 3.0, -6.0, 0.62, 0.66), (1.9, 0.9, -6.1, 0.62, 0.6), (1.9, 0.5, -7.2, 0.7, 0.42), (1.9, 0.4, -7.9, 0.3, 0.25)],
            [(2.0, 10.0, 5.2, 1.4, 2.2), (2.1, 7.0, 5.4, 1.15, 1.5), (2.0, 4.6, 7.0, 0.66, 0.7), (2.0, 1.4, 6.6, 0.6, 0.62), (2.0, 0.5, 5.5, 0.7, 0.42), (2.0, 0.4, 4.8, 0.3, 0.25)], lambda a: black if a > 0.52 else pelo(rust, a, a * 2))
    return s.finito()


def cinghiale():
    """The boar: a wedge on short legs, bristles along its back, a snout like a plate, small white tusks."""
    dark, mid, pale = hexc("#4A3E36"), hexc("#6A5A4C"), hexc("#A08E7A")
    s = Peloso(2937, 9.0, (0, 11.4, -9.6), (0, 11.4, 11.4), ((2.9, 8.0, -7.2), (2.8, 8.2, 7.4)), (2.1, 14.9, -11.2))
    s.mat("naso", "#6A4C44", "#B08478").mat("zanna", "#C9BFA8", "#FFFBEE").mat("setola", "#1C1614", "#5A4A40").mat("unghia", "#16120F", "#40362E")

    def body(u, a, q):
        return pelo(mix(mix(dark, mid, passa(0.7, -0.5, u)), hexc("#2A211C"), 0.7 * passa(0.72, 1, u)), q, a, 0.3, 30)
    s.su("body").pelle("corpo", [(0, 11.8, -11.0, 3.0, 3.4), (0, 12.0, -8.2, 4.4, 5.6), (0, 11.4, -3.2, 4.6, 5.7), (0, 10.6, 2.8, 4.2, 4.8), (0, 10.4, 7.8, 3.9, 4.4), (0, 10.8, 11.0, 2.0, 2.4)], body, 14, (56, 44))
    s.su("head").pelle("testa", [(0, 7.8, -20.4, 1.25, 1.25), (0, 8.4, -18.6, 1.35, 1.4), (0, 9.8, -15.8, 1.9, 2.1), (0, 11.8, -12.8, 2.9, 3.2), (0, 12.4, -10.2, 3.2, 3.8), (0, 11.8, -8.6, 2.8, 3.4)], lambda u, a, q: pelo(mix(mid, pale, 0.6 * passa(0.45, 0.1, a) + (0.3 if abs(q) > 0.6 and u < 0 else 0)), q, a, 0.24), 13, (48, 38))
    s.di("naso").tubo("grugno", [(0, 7.8, -20.2, 1.45), (0, 7.7, -21.0, 1.55), (0, 7.7, -21.1, 0.05)], sides=10, lit=0.6)
    for q in (-1, 1):
        s.di("occhio").palla("narice", (q * 0.55, 7.8, -21.1), 0.3, 5, 4, (1, 1.2, 0.3), 0.2)
        s.di("zanna").tubo("zanna", [(q * 1.35, 7.9, -17.6, 0.32), (q * 2.0, 8.8, -17.9, 0.26), (q * 2.1, 10.0, -17.4, 0.05)], sides=5, lit=0.8)
    s.occhi(2.3, 13.0, -14.0, 0.42)
    s.orecchie(3.4, 2.6, 1.0, 0.4, hexc("#5A463C"), dark, hexc("#2A211C"), pointed=0.7)
    s.su("body").di("setola")
    for k in range(17):  # the crest
        t = k / 16
        z = lerp(-11.0, 9.0, t)
        y = 15.4 + 2.2 * math.sin(math.pi * min(1, t * 1.5 + 0.12)) - 2.4 * t
        for x in (-0.35, 0.35):
            s.doppio("setola", [(x, y - 0.6, z - 0.7), (x, y - 0.6, z + 0.7), (x * 1.6, y + 1.8 - t, z + 1.9), (x * 1.6, y + 1.7 - t, z + 1.2)], [0.3, 0.3, 0.75, 0.75])
    s.su("tail").di("setola").tubo("coda", [(0, 11.8, 11.0, 0.42), (0, 9.4, 12.6, 0.3), (0, 7.0, 12.9, 0.22)], sides=5, lit=0.4)
    for k in range(5):
        s.doppio("fiocco", [(-0.1, 7.2, 12.9), (0.1, 7.2, 12.9), (0.5 * math.sin(k * 1.3), 5.4, 13.1 + 0.4 * math.cos(k * 1.3)), (0.4 * math.sin(k * 1.3), 5.5, 13.0 + 0.4 * math.cos(k * 1.3))], 0.4)
    legs = lambda a: hexc("#1E1814") if a > 0.9 else pelo(mix(dark, hexc("#2A211C"), passa(0.3, 0.7, a)), a, a * 3, 0.2)  # noqa: E731
    s.gambe([(2.9, 9.6, -7.4, 1.8, 2.5), (2.9, 6.0, -7.2, 1.2, 1.4), (2.9, 3.0, -7.2, 0.85, 0.9), (2.9, 1.0, -7.3, 0.85, 0.85), (2.9, 0.1, -7.6, 0.95, 0.9)], [(2.8, 10.0, 7.2, 2.1, 3.0), (2.8, 6.6, 7.6, 1.4, 1.8), (2.8, 3.6, 8.6, 0.85, 0.9), (2.8, 1.0, 8.2, 0.85, 0.85), (2.8, 0.1, 7.9, 0.95, 0.9)], legs)
    return s.finito()


def riccio():
    """The hedgehog: a loaf of needles with a pointed nose under it."""
    s = Peloso(2938, 3.4, (0, 4.2, -5.4), (0, 3.0, 6.4), ((2.0, 2.6, -3.4), (2.2, 2.6, 3.4)), (1.35, 6.6, -6.0))
    cream, brown = hexc("#D9C4A0"), hexc("#6A5442")
    s.mat("naso", "#0C0B0D", "#3A3436").mat("aculeo", "#4A3828", "#F1E4C4")
    s.su("body").pelle("corpo", [(0, 5.0, -6.2, 2.2, 2.2), (0, 5.2, -4.2, 3.9, 3.9), (0, 5.2, 0, 4.7, 4.5), (0, 4.8, 3.8, 4.1, 3.9), (0, 4.2, 6.6, 1.8, 1.8)], lambda u, a, q: pelo(brown, q, a, 0.3) if u > -0.35 else pelo(cream, q, a), 14, (44, 28))
    r = random.Random(5)
    s.di("aculeo")
    for k in range(210):
        t, a = r.uniform(-0.95, 1), r.uniform(-0.18, math.pi + 0.18)
        z = t * 5.8
        w = math.sqrt(max(0.05, 1 - (z / 7.0) ** 2))
        x0, y0 = 4.5 * w * math.cos(a), 5.0 + 4.3 * w * math.sin(a)
        n = (math.cos(a) * 0.9 + r.uniform(-0.25, 0.25), math.sin(a) * 0.9 + r.uniform(-0.1, 0.25), 0.55 + 0.45 * t + r.uniform(-0.2, 0.2))
        long = 2.0
        s.tubo("aculeo", [(x0, y0, z, 0.13), (x0 + n[0] * long, y0 + n[1] * long, z + n[2] * long, 0.02)], sides=3, lit=lambda q, b, k=k: 0.2 + 0.6 * ((q + k) % 2))
    s.su("head").pelle("testa", [(0, 3.2, -10.4, 0.35, 0.35), (0, 3.5, -9.2, 0.85, 0.85), (0, 4.4, -7.4, 1.9, 1.8), (0, 5.0, -5.6, 2.5, 2.5)], lambda u, a, q: mix(pelo(cream, q, a), brown, 0.6 if abs(q) > 0.6 and 0.45 < a < 0.65 and u > 0 else 0.1 * a), 11, (32, 22))
    s.occhi(1.15, 4.7, -8.0, 0.38), s.su("head").di("naso").palla("naso", (0, 3.3, -10.7), 0.42, 6, 5, lit=0.4)
    s.orecchie(1.4, 1.5, 0.25, 0.2, hexc("#8A6A54"), cream)
    s.su("tail").di("naso").palla("coda", (0, 3.0, 6.8), 0.3, 5, 4, lit=0.6)
    s.gambe([(2.0, 3.0, -3.4, 0.8, 0.9), (2.0, 1.0, -3.6, 0.6, 0.6), (2.0, 0.35, -4.5, 0.55, 0.32)], [(2.2, 3.0, 3.4, 0.9, 1.0), (2.2, 1.0, 3.4, 0.62, 0.62), (2.2, 0.35, 2.5, 0.6, 0.32)], lambda a: mix(brown, cream, 0.3))
    return s.finito()


def istrice():
    """The crested porcupine: black, a white collar, a crest of bristles, and the quills in rings of black and white."""
    s = Peloso(2939, 5.6, (0, 7.6, -8.4), (0, 6.4, 9.4), ((2.6, 4.6, -5.4), (2.9, 4.8, 5.4)), (1.9, 10.4, -10.4), 128)
    dark, mid, white = hexc("#2A2422"), hexc("#4A403A"), hexc("#EDE6D8")
    s.mat("naso", "#141012", "#4A3E3E").mat("aculeo", "#17130F", "#FBF4E2", 0.0, 8, lambda i, j, c: hexc("#1E1915") if (i // 5) % 2 else hexc("#F3EBD8"))
    s.su("body").pelle("corpo", [(0, 7.6, -9.4, 2.3, 2.5), (0, 7.6, -6.6, 3.7, 4.2), (0, 7.8, -1.6, 4.4, 4.9), (0, 7.4, 3.8, 4.5, 4.8), (0, 6.6, 8.0, 3.2, 3.4), (0, 6.2, 10.4, 1.2, 1.3)], lambda u, a, q: white if 0.02 < a < 0.10 and u < 0.2 else pelo(mix(dark, mid, 0.5 * passa(0.3, -0.6, u)), q, a, 0.3), 14, (48, 36))
    s.su("head").pelle("testa", [(0, 6.6, -14.8, 1.2, 1.2), (0, 7.0, -13.4, 1.8, 1.8), (0, 8.0, -11.0, 2.4, 2.5), (0, 8.2, -8.8, 2.5, 2.7)], lambda u, a, q: pelo(mix(dark, mid, 0.8 if a < 0.4 else 0.2), q, a, 0.24), 12, (36, 26))
    s.occhi(2.05, 9.0, -11.6, 0.4), s.su("head").di("naso").palla("naso", (0, 7.0, -15.3), 0.8, 7, 5, (1.1, 0.8, 0.6), 0.5)
    s.orecchie(1.2, 1.5, 0.3, 0.3, hexc("#6A5650"), dark)
    r = random.Random(9)
    s.su("head").di("luce")
    for k in range(34):  # the crest
        x, z = r.uniform(-1.4, 1.4), r.uniform(-10.6, -7.4)
        s.tubo("cresta", [(x, 10.2, z, 0.09), (x * 1.5, 13.6 + r.uniform(-0.6, 1.2), z + 2.2, 0.06), (x * 1.9, 15.2 + r.uniform(-0.8, 1.6), z + 5.4, 0.02)], sides=3, lit=0.35 if k % 3 else 0.9)
    s.su("body")
    for k in range(74):  # the quills, longer towards the tail
        t, a = r.uniform(0, 1), r.uniform(0.18, math.pi - 0.18)
        z = lerp(-3.4, 8.4, t)
        w = 4.4 * math.sqrt(max(0.1, 1 - ((z - 1) / 11.5) ** 2))
        x0, y0 = w * math.cos(a), 7.6 + w * math.sin(a)
        long = lerp(5.0, 9.5, t) * r.uniform(0.8, 1.1)
        n = (math.cos(a) * 0.55 + r.uniform(-0.1, 0.1), 0.42 * math.sin(a) + 0.16, 0.86)
        m = math.sqrt(sum(v * v for v in n))
        end = [p + v / m * long for p, v in zip((x0, y0, z), n)]
        parts = 4
        s.di("aculeo")
        for i in range(parts):
            p, q = [lerp(o, e, i / parts) for o, e in zip((x0, y0, z), end)], [lerp(o, e, (i + 1) / parts) for o, e in zip((x0, y0, z), end)]
            s.di("luce" if i % 2 else "naso").tubo("aculeo", [(*p, 0.17 * (1 - 0.12 * i)), (*q, 0.17 * (1 - 0.12 * (i + 1)) if i < parts - 1 else 0.02)], sides=3, lit=0.8 if i % 2 else 0.25)
    s.su("tail").di("luce")
    for k in range(9):
        a = k * 0.7
        s.tubo("coda", [(0.4 * math.cos(a), 6.4 + 0.4 * math.sin(a), 9.8, 0.16), (1.2 * math.cos(a), 6.2 + 1.0 * math.sin(a), 13.6, 0.12)], sides=3, lit=0.85)
    s.gambe([(2.6, 6.0, -5.4, 1.4, 1.6), (2.6, 2.6, -5.6, 1.0, 1.0), (2.6, 0.6, -5.8, 0.95, 0.7), (2.6, 0.4, -7.0, 0.85, 0.4)], [(2.9, 6.4, 5.2, 1.6, 2.0), (2.9, 2.8, 5.8, 1.1, 1.1), (2.9, 0.6, 5.8, 1.0, 0.7), (2.9, 0.4, 4.4, 0.95, 0.4)], lambda a: dark)
    return s.finito()


def cirneco():
    """The dog of Etna, that goes for rabbits without a word: fawn, a white shirt front, ears like two sails, a tail like a sickle (phase 29 [AR-25])."""
    fawn, white, deep = hexc("#BE7A44"), hexc("#F2EADD"), hexc("#96572E")
    s = Peloso(2941, 11.6, (0, 15.4, -8.4), (0, 14.0, 9.0), ((1.9, 11.0, -6.4), (2.0, 11.4, 6.2)), (1.35, 21.6, -10.8))
    s.mat("naso", "#7A4436", "#C98A78").mat("iride", "#8A5A1C", "#D9A54A").mat("collare", "#8E2A22", "#D9564A")
    s.su("body").pelle("corpo", [(0, 15.6, -9.0, 1.9, 2.3), (0, 13.8, -7.0, 2.5, 3.6), (0, 13.0, -3.2, 2.6, 3.5), (0, 13.6, 1.4, 2.1, 2.5), (0, 13.9, 5.4, 2.4, 2.8), (0, 13.9, 8.8, 1.3, 1.6)], lambda u, a, q: white if u < -0.45 and a < 0.42 or a < 0.13 and u < 0.45 and abs(q) < 0.8 else pelo(mix(fawn, deep, 0.35 * passa(0.4, 1, u)), q, a, 0.09), 13, (48, 38))
    s.su("head").pelle("testa", [(0, 18.6, -17.2, 0.62, 0.62), (0, 18.8, -15.6, 0.95, 0.95), (0, 19.4, -13.4, 1.3, 1.3), (0, 20.2, -11.4, 1.95, 1.75), (0, 19.8, -9.6, 1.9, 1.95), (0, 17.6, -8.4, 1.6, 1.9), (0, 15.8, -7.6, 1.9, 2.4)], lambda u, a, q: white if a < 0.34 and abs(q) < 0.45 and u > 0 or a > 0.7 and u < -0.2 else pelo(fawn, q, a, 0.08), 13, (48, 36))
    s.occhi(1.18, 20.4, -12.4, 0.42, "iride"), s.su("head").di("naso").palla("naso", (0, 18.9, -17.6), 0.52, 7, 5, (1, 0.85, 0.8), 0.5)
    s.di("collare").anello("collare", (0, 16.8, -8.1), 2.0, 0.28, sides=12, tube=5, big2=2.05)
    s.orecchie(4.9, 2.3, 0.55, 0.25, hexc("#E3B598"), fawn, deep, pointed=0.62)
    s.su("tail").pelle("coda", [(0, 14.2, 8.8, 0.72, 0.72), (0, 13.4, 11.0, 0.62, 0.62), (0, 14.2, 13.8, 0.54, 0.54), (0, 17.0, 15.2, 0.42, 0.42), (0, 19.4, 14.4, 0.2, 0.2)], lambda u, a, q: white if a > 0.82 else pelo(fawn, q, a, 0.08), 9, (16, 26))
    s.gambe([(1.9, 12.4, -6.6, 1.0, 1.7), (1.9, 8.0, -6.4, 0.72, 0.85), (1.9, 4.0, -6.4, 0.55, 0.58), (1.9, 1.0, -6.4, 0.55, 0.55), (1.9, 0.5, -7.4, 0.66, 0.42), (1.9, 0.4, -8.2, 0.3, 0.25)],
            [(2.0, 13.0, 5.8, 1.35, 2.2), (2.1, 9.4, 5.6, 1.0, 1.35), (2.0, 5.8, 7.8, 0.58, 0.64), (2.0, 1.6, 7.2, 0.52, 0.55), (2.0, 0.5, 6.0, 0.66, 0.42), (2.0, 0.4, 5.2, 0.3, 0.25)], lambda a: white if a > 0.8 else pelo(fawn, a, a * 2, 0.08))
    return s.finito()


def pastore():
    """The dog of who looks for things that should not be there: a shepherd, black saddle on fawn, a dark mask, ears that miss nothing, a harness with a handle (phase 30 [DD-14]). No word and no badge on it."""
    fawn, black, deep, harness = hexc("#A9743C"), hexc("#231D1B"), hexc("#7E5128"), hexc("#2C3440")
    s = Peloso(30140, 12.6, (0, 16.6, -9.0), (0, 13.6, 9.6), ((2.2, 11.8, -6.8), (2.3, 12.0, 6.6)), (1.55, 22.6, -11.6))
    s.mat("naso", "#0E0D0F", "#3A3438").mat("iride", "#5A3412", "#B07A34").mat("maniglia", "#1B2028", "#4C5766").mat("fibbia", "#8C949C", "#D8DEE2")

    def saddle(u, a, q):
        edge = 0.02 + 0.16 * rumore(int(q * 9), int(a * 15))
        if 0.13 < a < 0.33 or 0.33 <= a < 0.47 and abs(u) > 0.93:  # the harness: a wide band behind the shoulders, a strap along the back
            return mix(harness, hexc("#E8A33A"), 0.9) if 0.215 < a < 0.245 else shade(harness, 0.92 + 0.16 * rumore(int(q * 30), int(a * 60)))
        if u > edge:
            return pelo(black, q, a, 0.3)
        return pelo(mix(fawn, hexc("#D9B27A"), 0.6 * passa(-0.4, -0.95, u)), q, a, 0.2)
    s.su("body").pelle("corpo", [(0, 16.8, -9.8, 2.5, 3.0), (0, 14.9, -7.6, 3.3, 4.4), (0, 13.9, -3.4, 3.4, 4.3), (0, 14.1, 1.6, 2.9, 3.5), (0, 14.0, 5.8, 3.0, 3.6), (0, 13.4, 9.4, 1.8, 2.2)], saddle, 14, (56, 44))

    def mask(u, a, q):
        if a < 0.30 or a < 0.44 and u > 0.35 and abs(q) < 0.55:
            return pelo(black, q, a, 0.2)
        if a > 0.72:
            return pelo(black if u > 0.1 else mix(fawn, hexc("#D9B27A"), 0.4), q, a, 0.26)
        return pelo(mix(fawn, deep, 0.4 * passa(0.2, 0.9, u)), q, a, 0.2)
    s.su("head").pelle("testa", [(0, 19.2, -18.6, 0.8, 0.8), (0, 19.4, -16.8, 1.22, 1.2), (0, 20.0, -14.6, 1.6, 1.55), (0, 21.0, -12.4, 2.4, 2.15), (0, 20.7, -10.2, 2.45, 2.5), (0, 18.6, -8.8, 2.25, 2.8), (0, 17.0, -8.0, 2.6, 3.4)], mask, 14, (52, 40))
    s.occhi(1.5, 21.4, -13.4, 0.46, "iride"), s.su("head").di("naso").palla("naso", (0, 19.6, -19.0), 0.66, 7, 5, (1, 0.85, 0.8), 0.5)
    s.orecchie(4.1, 2.7, 0.5, 0.15, hexc("#C99C78"), black, black, pointed=0.72)
    s.su("body").di("maniglia").tubo("maniglia", [(0, 18.4, -4.4, 0.34), (0, 20.2, -3.6, 0.34), (0, 20.2, -0.4, 0.34), (0, 17.8, 0.4, 0.34)], sides=5)
    for q in (-1, 1):
        s.di("fibbia").palla("fibbia", (q * 3.5, 14.2, -4.0), 0.5, 6, 4, (0.35, 1, 1), 0.6)
    s.su("tail").pelle("coda", [(0, 14.0, 9.2, 1.1, 1.1), (0, 12.4, 11.6, 1.45, 1.5), (0, 9.8, 13.4, 1.6, 1.7), (0, 7.2, 14.6, 1.3, 1.4), (0, 5.4, 15.8, 0.3, 0.3)], lambda u, a, q: pelo(black if u > -0.1 or a > 0.8 else deep, q, a, 0.3), 11, (28, 34))
    s.gambe([(2.2, 13.2, -7.0, 1.35, 2.2), (2.2, 8.6, -6.8, 1.0, 1.15), (2.2, 4.2, -6.8, 0.78, 0.8), (2.2, 1.1, -6.9, 0.8, 0.78), (2.2, 0.6, -8.0, 0.95, 0.6), (2.2, 0.45, -8.9, 0.42, 0.32)],
            [(2.3, 13.4, 6.0, 1.7, 2.9), (2.4, 9.6, 5.8, 1.35, 1.8), (2.3, 6.0, 8.4, 0.82, 0.9), (2.3, 1.7, 7.8, 0.74, 0.78), (2.3, 0.6, 6.6, 0.95, 0.6), (2.3, 0.45, 5.7, 0.42, 0.32)], lambda a: pelo(mix(fawn, hexc("#D9B27A"), 0.35 * a), a, a * 2, 0.18))
    return s.finito()


ALL = {"cirneco": cirneco, "pastore": pastore, "colombaccio": colombaccio, "quaglia": quaglia, "merlo": merlo, "tordo": tordo, "beccaccia": beccaccia, "gazza": gazza, "coniglio": coniglio, "volpe": volpe, "cinghiale": cinghiale, "lepre_italica": lambda: coniglio(True), "coturnice": coturnice,
       "gheppio": gheppio, "poiana": poiana, "pellegrino": pellegrino, "barbagianni": barbagianni, "upupa": upupa, "cardellino": cardellino, "pettirosso": pettirosso, "riccio": riccio, "istrice": istrice}


def vista(out, models, px=420, cols=5, turn=-52, up=12, back="#8FA2AE"):
    """All of them in one picture with their skins on, in the shades of the game: every face in small squares."""
    from PIL import Image, ImageDraw
    pic = Image.new("RGB", (px * cols, (px + 18) * -(-len(models) // cols)), back)
    d = ImageDraw.Draw(pic)
    a, b = math.radians(turn), math.radians(up)

    def eye(p):
        x, y, z = p
        x, z = x * math.cos(a) - z * math.sin(a), x * math.sin(a) + z * math.cos(a)
        return x, y * math.cos(b) + z * math.sin(b), z * math.cos(b) - y * math.sin(b)
    for n, (name, m) in enumerate(models.items()):
        ox, oy, seen = px * (n % cols), (px + 18) * (n // cols), []
        for _, _, pts, uvs in m.quads:
            f = [eye(p) for p in pts]
            e1, e2 = [q - r for q, r in zip(f[2], f[0])], [q - r for q, r in zip(f[3], f[1])]
            if e1[0] * e2[1] - e1[1] * e2[0] > -1e-6:
                continue
            g1, g2 = [q - r for q, r in zip(pts[2], pts[0])], [q - r for q, r in zip(pts[3], pts[1])]
            w = (g1[1] * g2[2] - g1[2] * g2[1], g1[2] * g2[0] - g1[0] * g2[2], g1[0] * g2[1] - g1[1] * g2[0])
            far = math.sqrt(sum(v * v for v in w)) or 1
            light = min(1.0, 0.62 + 0.28 * w[1] / far + 0.16 * (-w[2] / far * 0.6 + abs(w[0]) / far * 0.5))
            du, dv = max(abs(uvs[1][0] - uvs[0][0]), abs(uvs[2][0] - uvs[3][0])), max(abs(uvs[3][1] - uvs[0][1]), abs(uvs[2][1] - uvs[1][1]))
            nu, nv = max(1, min(8, round(du * 1.3))), max(1, min(8, round(dv * 1.3)))
            mix4 = lambda q, s_, t: tuple((q[0][k] * (1 - s_) + q[1][k] * s_) * (1 - t) + (q[3][k] * (1 - s_) + q[2][k] * s_) * t for k in range(len(q[0])))  # noqa: E731
            for i in range(nu):
                for j in range(nv):
                    u, v = mix4(uvs, (i + 0.5) / nu, (j + 0.5) / nv)
                    c = m.img.getpixel((min(m.size[0] - 1, int(u)), min(m.size[1] - 1, int(v))))
                    if c[3] > 100:
                        seen.append(([mix4(f, (i + q) / nu, (j + r) / nv) for q, r in ((0, 0), (1, 0), (1, 1), (0, 1))], tuple(int(q * light) for q in c[:3])))
        xs, ys = [p[0] for f, _ in seen for p in f], [p[1] for f, _ in seen for p in f]
        k = min((px - 34) / (max(xs) - min(xs)), (px - 34) / (max(ys) - min(ys)))
        mx, my = (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2
        for f, c in sorted(seen, key=lambda q: -sum(p[2] for p in q[0])):
            d.polygon([(ox + px / 2 + (p[0] - mx) * k, oy + px / 2 - (p[1] - my) * k) for p in f], fill=c, outline=c)
        d.text((ox + 8, oy + px + 1), "%s  %d" % (name, len(m.quads)), fill="#1E252A")
    pic.save(out)
    print(out, pic.size)


# how long each is in the game, from the bill to the end of the tail, in blocks: a third more than they are, as the game does with its own, or one would lose them in the grass
LUNGO = {"cirneco": 1.3, "pastore": 1.62, "colombaccio": 0.76, "quaglia": 0.5, "merlo": 0.58, "tordo": 0.54, "beccaccia": 0.7, "gazza": 0.88, "coniglio": 0.74, "volpe": 1.45, "cinghiale": 1.75, "lepre_italica": 0.94, "coturnice": 0.68, "gheppio": 0.72, "poiana": 1.02, "pellegrino": 0.86,
         "barbagianni": 0.74, "upupa": 0.62, "cardellino": 0.38, "pettirosso": 0.39, "riccio": 0.5, "istrice": 1.2}


def scala(m, name):
    """The same made as large as it is in the game: the bones and the faces."""
    seen = [p for bone, _, pts, _ in m.quads if not bone.endswith(("_wing", "_tip")) for p in pts]
    k = LUNGO[name] * 16 / (max(p[2] for p in seen) - min(p[2] for p in seen))
    m.quads = [(bone, group, [tuple(v * k for v in p) for p in pts], uvs) for bone, group, pts, uvs in m.quads]
    m.bones = {n: (parent, tuple(v * k for v in pivot), turn) for n, (parent, pivot, turn) in m.bones.items()}
    return m


def mostra(m, open_):
    """For the picture only: the wings one way or the other."""
    keep = [(q, l) for q, l in zip(m.quads, m.lights) if not (q[0].endswith(("_wing", "_tip")) if not open_ else q[0] == "folded" or q[0].endswith("_leg"))]
    m.quads, m.lights = [q for q, _ in keep], [l for _, l in keep]
    return m


def main(argv):
    if "--foglio" in argv:
        at = argv.index("--foglio")
        names = [a for a in argv[at + 2:] if not a.startswith("--")] or list(ALL)
        vista(argv[at + 1], {n: mostra(ALL[n](), "--aperte" in argv) for n in names}, 420, min(5, len(names)), -52, 12 if "--aperte" not in argv else 40)
        return
    os.makedirs(SHEET, exist_ok=True)
    mcp = Mcp()
    try:
        for name in [a for a in argv if not a.startswith("--")] or ALL:
            m = ALL[name]()
            m.project(mcp, "selvatici", name, [(name, m.img)])
            m.img.save(os.path.join(SHEET, name + ".png"), optimize=True)
            scala(m, name).write("armi", "selvatici/" + name)
    finally:
        mcp.close()


if __name__ == "__main__":
    main(sys.argv[1:])
