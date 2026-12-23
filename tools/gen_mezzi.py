#!/usr/bin/env python3
"""
The vehicles made of free faces (phase 15 [NC3-206]): bodies that curve, wheels with a shoulder and a sunken rim, glass by itself with something behind it. Generic, without brands: no front that recalls a maker.

    python -X utf8 -P -E tools/gen_mezzi.py [name...]     what the game reads (meshes/<name>.json, textures <name>_mesh_<k>.png, its lights and its indicators) and the project in art/blockbench/mezzi

Units of a sixteenth of a block; the drawings of the sides, of the front and of the roof are made at two pixels to the unit, thirty-two to the metre.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import caratteri  # noqa: E402
import gen_veicoli as old  # noqa: E402
from blockbench_mcp import Mcp  # noqa: E402
from entita_bb import hexc, mix, plain, shade  # noqa: E402
from gen_veicoli import AMBER, CHROME, COLOURS, LAMP, OUT, RED, SPARK, STEEL, TREAD, TYRE, WHITE, lit  # noqa: E402
from mesh_bb import Mesh  # noqa: E402

D = 2  # pixels to the unit, in the drawings
PANE, SHINE = (34, 46, 52, 104), (150, 172, 180, 112)
BLACK, PLASTIC, INSIDE = (24, 25, 27), (46, 47, 50), (66, 67, 72)


def smooth(t):
    t = min(1.0, max(0.0, t))
    return t * t * (3 - 2 * t)


def between(a, b, t):
    return tuple(p + (q - p) * t for p, q in zip(a, b))


# ---------------------------------------------------------------- what every vehicle has

def road_wheel(m, bone, pivot, r, wide, parent="body", hub=(178, 182, 188), sides=16):
    """A wheel that turns about its middle: the tread, a shoulder narrower than it, the rim sunk in, the disc drawn at three pixels to the unit."""
    m.bone(bone, pivot, parent)
    x, y, z = pivot
    out = 1 if x > 0 else -1
    if "wheel" not in m.where:
        px = 26

        def disc(i, j):
            a, b = (i + 0.5) / px * 2 - 1, (j + 0.5) / px * 2 - 1
            far, turn = math.hypot(a, b), math.atan2(b, a)
            if far > 0.93:
                return shade(hub, 0.62)
            if far > 0.8:
                return shade(hub, 1.12)
            if far < 0.2:
                return shade(hub, 1.16 if far < 0.13 else 0.7)
            bolt = min(abs(math.remainder(turn - n * math.pi / 2, 2 * math.pi)) for n in range(4))
            if 0.27 < far < 0.4 and bolt < 0.3:
                return shade(hub, 0.5)
            hole = abs(math.remainder(turn - math.pi / 8, math.pi / 4))
            return BLACK if 0.5 < far < 0.72 and hole < 0.22 else shade(hub, 0.94 + 0.1 * (-b))
        m.where["wheel"] = (m.region(48, 6, lambda i, j: shade(TREAD, 0.7) if (i + (j // 2) * 2) % 4 == 0 or j in (0, 5) else TYRE), m.region(px, px, disc, 0), m.swatch(shade(TYRE, 1.12)), m.swatch(shade(TYRE, 0.8)), m.swatch(shade(hub, 0.55)), m.swatch(BLACK))
    tread, face, wall, dark, step, back = m.where["wheel"]

    def ring(off, radius):
        return (x + out * off, y, z), (0, 0, radius), (0, radius, 0)
    half = wide / 2
    m.tube(bone, bone + "_battistrada", [ring(-half + 0.5, r), ring(half - 0.5, r)], sides, tread)
    m.tube(bone, bone + "_spalla", [ring(half - 0.5, r), ring(half, r - 0.7), ring(half - 0.1, r * 0.68)], sides, wall)
    m.tube(bone, bone + "_spalla_dentro", [ring(-half, r - 0.8), ring(-half + 0.5, r)], sides, dark)
    # the step down to the rim is seen from outside: its faces look at the axis
    rows = [[(x + out * off, y + radius * math.sin(t), z + radius * math.cos(t)) for t in ((n + 0.5) * 2 * math.pi / sides for n in range(sides + 1))] for off, radius in ((half - 0.1, r * 0.68), (half - 0.9, r * 0.64))]
    m.grid(bone, bone + "_gradino", rows, lambda p, q, c: step.middle(), towards=(x + out * (half - 0.5), y, z))
    m.disc(bone, bone + "_disco", ring(half - 0.9, r * 0.645), sides, face, (x - out * half, y, z))
    m.disc(bone, bone + "_dietro", ring(-half, r - 0.8), 8, back, (x + out * half, y, z))


class Outline:
    """The plan of half a body, from the middle of the front, round the corner, along the side, to the middle of the back: points by their distance along it, and which way is out."""

    def __init__(self, points):
        self.points = points
        self.at = [0.0]
        for p, q in zip(points, points[1:]):
            self.at.append(self.at[-1] + math.dist(p, q))

    def place(self, s):
        for k in range(len(self.at) - 1):
            if s <= self.at[k + 1] or k == len(self.at) - 2:
                t = (s - self.at[k]) / (self.at[k + 1] - self.at[k])
                return between(self.points[k], self.points[k + 1], t)

    def out(self, s):
        (ax, az), (bx, bz) = self.place(max(0, s - 0.6)), self.place(min(self.at[-1], s + 0.6))
        dx, dz = bx - ax, bz - az
        n = math.hypot(dx, dz)
        return dz / n, -dx / n

    def where(self, z, side=True):
        """The distance at which the side passes a z."""
        k = min((k for k in range(len(self.points)) if self.points[k][0] > 11), key=lambda k: abs(self.points[k][1] - z))
        return self.at[k]


# ---------------------------------------------------------------- the small car

def utilitaria(colour, k):
    m = Mesh(2206, 256, 256)
    c = hexc(colour)
    front, rear, axle, reach, low = -16.5, 16.5, 4.2, 5.3, 4.0
    glassy = lambda i, j: SHINE if 34 < i * 1.2 + j < 40 else PANE  # noqa: E731
    seam, trim = shade(c, 0.62), PLASTIC

    # -- the shape: the plan, how high the side is, how it leans in above and below
    nose = [(0, -27.0), (4.5, -26.8), (8.6, -26.2), (11.2, -25.1), (12.9, -23.3)]
    tail = [(13.0, 23.4), (11.4, 25.2), (8.8, 26.2), (4.5, 26.7), (0, 26.8)]
    width = lambda z: 14.3 - 0.75 * max(0.0, (abs(z) - 7) / 15) ** 2  # noqa: E731
    arch = lambda centre: [centre - reach * math.cos(n * math.pi / 8) for n in range(9)]  # noqa: E731
    along = [z for z in arch(front) + [-5, 3] + arch(rear)]
    plan = Outline(nose + [(width(z), z) for z in along] + tail)

    def bottom(z):
        for centre in (front, rear):
            if abs(z - centre) < reach - 1e-6:
                return max(low, axle + math.sqrt(reach ** 2 - (z - centre) ** 2))
        return low
    top = lambda z: 10.9 + 2.5 * smooth((z + 27) / 15) if z < -12 else 13.4 - 0.5 * smooth((z - 18) / 9)  # noqa: E731
    lean = lambda y: 1.1 * ((8.8 - y) / 4.8) ** 2 if y < 8.8 else 0.8 * ((y - 8.8) / 4.6) ** 2  # noqa: E731

    def skin(s, y, off=0.0):
        x, z = plan.place(s)
        nx, nz = plan.out(s)
        go = off - lean(y)
        return (max(0.0, x + nx * go), y, z + nz * go) if x > 0.01 else (0.0, y, z + (off - lean(y)) * (1 if z > 0 else -1))
    mirror = lambda p: (-p[0], p[1], p[2])  # noqa: E731

    # -- the drawings: the side (z, y), the front and the back (x, y), the bonnet and the roof (x, z)
    ztop, ybot = 28, 28

    def flank(i, j):
        z, y = i / D - ztop + 0.25, ybot - j / D - 0.25
        if y > 13.3:  # the pillars, with the windows open between them
            y -= 13.3
            ahead, behind = z - (-11.6 + y * 0.59), (24.0 - y * 0.6) - z
            if ahead < 1.3 or behind < 2.6 or y > 11.2:
                return shade(c, 1.0 if y < 11.2 else 1.05)
            if y < 0.8 or y > 10.4 or ahead < 2.0 or behind < 3.3 or 4.2 < z < 6.2:
                return BLACK
            return None
        if y < 5.1:
            return shade(trim, 1.05 if y > 4.6 else 0.86)
        for edge in (-10.6, 5.2):
            if abs(z - edge) < 0.3 and y > 5.2:
                return seam
        if -10.6 < z < 5.2 and abs(y - 5.5) < 0.3:
            return seam
        if 7.4 < y < 8.6 and abs(z) < 26:
            return shade(trim, 1.25 if y > 8.2 else 1.0)  # the rubber strip along the side
        if 17.6 < z < 20.6 and 10.0 < y < 12.4 and (abs(z - 19.1) > 1.1 or abs(y - 11.2) > 0.8):
            return seam  # the petrol cap
        return shade(c, 1.08 - 0.018 * (13.3 - y) * (1 + 0.4 * (y < 7.4)))
    sides = m.region(2 * ztop * D, ybot * D, flank)
    on_side = lambda p, *_: sides.at((p[2] + ztop) / (2 * ztop), (ybot - p[1]) / ybot)  # noqa: E731

    def face(back):
        def paint(i, j):
            x, y = abs((i + 0.5) / D - 15), 14 - (j + 0.5) / D
            if y < 5.1:
                return shade(trim, 0.86)
            if not back and 6.9 < y < 10.0 and x < 6.2:  # the mouth: thin bars, nobody's
                return shade(trim, 0.6) if int(y * D) % 2 else shade(trim, 1.3)
            if back and x < 12.2 and abs(y - 12.6) < 0.3:
                return seam
            if back and 7.4 < y < 8.6 and x > 6:
                return shade(trim, 1.1)
            return shade(c, 1.05 - 0.016 * (13.4 - y))
        return paint
    before, behind = m.region(60, 28, face(False)), m.region(60, 28, face(True))
    on_face = lambda region: lambda p, *_: region.at((15 - p[0]) / 30, (14 - p[1]) / 14)  # noqa: E731
    roofing = m.region(60, 28, lambda i, j: shade(c, 1.1 if j < 2 else 1.06) if abs(abs(i - 29.5) - 20) > 0.6 else shade(c, 0.86))
    bonnet = m.region(60, 34, lambda i, j: (BLACK if i % 4 else shade(c, 0.7)) if 1 < j < 4 and 12 < i < 47 else seam if abs(abs(i - 29.5) - 21.5) < 0.6 else shade(c, 1.07 - 0.002 * j))
    dark, under, card, cream = m.swatch(BLACK), m.swatch((34, 34, 37)), m.swatch(INSIDE), m.swatch((198, 194, 184))
    paint, rubber, chrome = m.swatch(c), m.swatch(trim), m.swatch(CHROME)

    m.bone("body", (0, 0, 0))
    # -- the shell: both halves are the same points
    steps = plan.at
    corner = len(nose) - 1
    heights = (0, 0.1, 0.3, 0.55, 0.8, 1)
    for hand in (lambda p: p, mirror):
        rows = []
        for t in heights:
            row = []
            for s in steps:
                z = plan.place(s)[1]
                low_, high = bottom(z), top(z)
                row.append(hand(skin(s, low_ + (high - low_) * t)))
            rows.append(row)
        inside = lambda four: (0, sum(p[1] for p, _, _ in four) / 4, max(-20, min(20, sum(p[2] for p, _, _ in four) / 4)))  # noqa: E731
        last = len(steps) - len(tail)
        for a, b, uv in ((0, corner + 1, on_face(before)), (corner, last + 1, on_side), (last, len(steps), on_face(behind))):
            m.grid("body", "scocca", [r[a:b] for r in rows], uv, inside)
        # the bonnet and the lid behind, from the edge of the side to the middle
        for (a, b), region, (z0, z1) in (((0, steps.index(plan.where(-11.2)) + 1), bonnet, (-28, -11)), ((steps.index(plan.where(21.8)), len(steps)), None, (20, 28))):
            lid = []
            for s in steps[a:b]:
                x, y, z = skin(s, top(plan.place(s)[1]))
                lid.append([hand((x * (1 - u), y + 0.75 * (1 - (1 - u) ** 2) * min(1, x / 9), z)) for u in (0, 0.45, 1)])
            m.grid("body", "cofano" if region else "coda", lid, (lambda p, *_, z0=z0, z1=z1: region.at((15 - p[0]) / 30, (z1 - p[2]) / (z1 - z0))) if region else (lambda p, *_: paint.middle()), towards=(0, 200, 0))
        # inside each wheel arch: the tunnel, the wall, the lip that stands out a little
        for centre in (front, rear):
            curve = [(centre - reach * math.cos(n * math.pi / 8), axle + reach * math.sin(n * math.pi / 8)) for n in range(9)]
            edge = [skin(plan.where(z), max(low, y)) for z, y in curve]
            m.grid("body", "passaruota", [[hand(p) for p in edge], [hand((9.4, p[1], p[2])) for p in edge]], lambda *_: dark.middle(), towards=(0, axle, centre))
            m.quad("body", "passaruota", [hand((9.4, low, centre - reach)), hand((9.4, axle + reach, centre - reach)), hand((9.4, axle + reach, centre + reach)), hand((9.4, low, centre + reach))], [dark.middle()] * 4, inside=(0, axle, centre))
            lip = [(centre - (reach + 0.75) * math.cos(n * math.pi / 8), axle + (reach + 0.75) * math.sin(n * math.pi / 8)) for n in range(9)]
            inner = [hand((p[0] + 0.45, p[1], p[2])) for p in edge]
            outer = [hand((skin(plan.where(min(21.7, max(-21.7, z))), max(low, y))[0] + 0.12, max(low, y), z)) for z, y in lip]
            m.grid("body", "labbro", [inner, outer], lambda *_: rubber.middle(), inside=(0, axle, centre))

    def patch(name, bone, s0, s1, y0, y1, region, off=0.35, cuts=2, depth=True, sides_=(1, -1), border=None):
        """Something that lies on the body and follows it round the corner: a lamp, a strip, a plate. The picture is the one of the right side."""
        for hand in sides_:
            turn = (lambda p: p) if hand > 0 else mirror
            cols = [s0 + (s1 - s0) * n / cuts for n in range(cuts + 1)]
            top_, bottom_ = [turn(skin(s, y1, off)) for s in cols], [turn(skin(s, y0, off)) for s in cols]
            middle = turn(skin((s0 + s1) / 2, (y0 + y1) / 2, -3))
            m.grid(bone, name, [top_, bottom_], lambda p, r, n: region.at(n / cuts, r), middle)
            if depth:
                b = (border or rubber).middle()
                core = turn(skin((s0 + s1) / 2, (y0 + y1) / 2, off / 2))
                rim = [top_, bottom_, [top_[0], bottom_[0]], [top_[-1], bottom_[-1]]]
                rim_in = [[turn(skin(s, y1, -0.3)) for s in cols], [turn(skin(s, y0, -0.3)) for s in cols], [turn(skin(s0, y1, -0.3)), turn(skin(s0, y0, -0.3))], [turn(skin(s1, y1, -0.3)), turn(skin(s1, y0, -0.3))]]
                for one, two in zip(rim, rim_in):
                    m.grid(bone, name, [one, two], lambda *_: b, core)

    # -- lamps: a round eye in a square with soft corners; the indicators go round the corner
    def eye(i, j):
        a, b = (i + 0.5) / 20 * 2 - 1, (j + 0.5) / 15 * 2 - 1
        if abs(a) ** 6 + abs(b) ** 6 > 0.8:
            return shade(CHROME, 1.05 if b < 0 else 0.8)
        far = math.hypot(a * 20 / 15, b)
        if far > 0.86:
            return (150, 156, 160) if b < 0.2 else (120, 126, 132)
        if far > 0.74:
            return (92, 96, 102)
        return SPARK if -0.45 < a < -0.12 and -0.5 < b < -0.22 else (236, 228, 196, 254) if i % 4 == 1 and b > -0.1 else LAMP
    lamp = m.region(20, 15, eye, 0)
    patch("faro", "body", 5.7, 10.6, 6.9, 10.6, lamp, 0.5, 3, border=chrome)
    amber = m.region(8, 7, lambda i, j: AMBER if 0 < j < 6 and 0 < i < 7 else shade((200, 110, 30), 0.8), 0)
    patch("freccia", "body", 11.2, 15.4, 7.2, 10.2, amber, 0.4, 3)
    whole = plan.at[-1]
    rears = m.region(8, 14, lambda i, j: shade((150, 26, 24), 0.8) if i in (0, 7) or j in (0, 13) else AMBER if j < 4 else (238, 236, 228) if j > 10 else RED, 0)
    patch("stop", "body", whole - 15.2, whole - 9.6, 6.9, 12.0, rears, 0.4, 3)
    plate = m.region(22, 6, lambda i, j: (40, 62, 140) if i < 2 or i > 19 else (40, 40, 44) if 1 < j < 5 and i % 3 != 0 and 3 < i < 18 and i not in (9, 10, 11) else WHITE, 0)
    for z, y in ((-1, 5.75), (1, 9.6)):
        zz = (skin(0, y)[2] - 1.75) if z < 0 else (skin(whole, y)[2] + 0.35)
        m.flat("body", "targa", [(-5.5 * z, y + 1.15, zz), (5.5 * z, y + 1.15, zz), (5.5 * z, y - 1.15, zz), (-5.5 * z, y - 1.15, zz)], plate, towards=(0, y, 200 * z))
    # -- bumpers, that go round the corners; handles; the exhaust
    for a, b in ((0, plan.where(-21.5) - 0.2), (plan.where(21.5) + 0.2, whole)):
        n = 8
        cols = [a + (b - a) * q / n for q in range(n + 1)]
        for hand in (lambda p: p, mirror):
            m.grid("body", "paraurti", [[hand(skin(s, y, off * (0.12 if a and s == a or not a and s == b else 1))) for s in cols] for y, off in ((7.0, 0.05), (6.7, 1.25), (4.9, 1.25), (3.9, 0.3))], lambda p, r, q: rubber.middle(), inside=lambda four: (0, 5.4, sum(p[2] for p, _, _ in four) / 4 * 0.8))
    grip = m.region(6, 3, lambda i, j: shade(CHROME, 1.0 if j == 0 else 0.72 if j == 2 else 0.9), 0)
    m_ = plan.where(3) - 1.2
    patch("maniglia", "body", m_ - 1.8, m_ + 1.2, 11.0, 12.0, grip, 0.55, 1, border=chrome)
    pipe = m.swatch(STEEL)
    m.tube("body", "marmitta", [((8.6, 3.7, 22), (0.8, 0, 0), (0, 0.8, 0)), ((8.6, 3.7, 27.6), (0.8, 0, 0), (0, 0.8, 0))], 8, pipe, (None, dark))
    # -- the floor, and the doors seen from within
    for y, region, way in ((low, under, -200), (5.4, under, 200)):
        m.quad("body", "pianale", [(-12.6, y, -26), (12.6, y, -26), (12.6, y, 26), (-12.6, y, 26)], [region.middle()] * 4, towards=(0, way, 0))
    for hand in (1, -1):
        m.quad("body", "pannello", [(hand * 13.0, 13.3, -11), (hand * 13.0, 13.3, 21), (hand * 12.8, 5.4, 21), (hand * 12.8, 5.4, -11)], [card.middle()] * 4, towards=(0, 9, 5))

    # -- the cabin: sides, windscreen, back window, roof
    m.bone("cabin", (0, 13, 0), "body")
    m.bone("vetri", (0, 13, 0), "body")
    base, eaves = 13.25, 25.3
    ahead = lambda y: -11.6 + (y - 13.3) * 0.59  # noqa: E731
    astern = lambda y: 24.0 - (y - 13.3) * 0.6  # noqa: E731
    wide = lambda y: 13.55 - 2.3 * ((y - base) / (eaves - base)) ** 1.25  # noqa: E731
    def edge_x(z):
        """How wide the body is under the windows at a z."""
        s = min((q / 4 for q in range(int(plan.at[-1] * 4))), key=lambda q: abs(plan.place(q)[1] - z))
        return skin(s, 13.3)[0]
    foot = lambda y, z: wide(y) - max(0.0, 13.55 - edge_x(z)) * (1 - (y - base) / (eaves - base))  # noqa: E731
    levels = (base, 17, 21, eaves)
    pillar = lambda off: [[(foot(y, ahead(y) + (astern(y) - ahead(y)) * t) + off, y, ahead(y) + (astern(y) - ahead(y)) * t) for t in (0, 0.3, 0.55, 0.8, 1)] for y in levels]  # noqa: E731
    lining = m.region(2 * ztop * D // 2, 15, lambda i, j: None if flank(i * 2, min(55, j * 2)) is None else INSIDE, 0)
    pane = m.region(40, 26, glassy, 0)
    for hand in (lambda p: p, mirror):
        m.grid("cabin", "montanti", [[hand(p) for p in row] for row in pillar(0)], on_side, inside=(0, 18, 6))
        m.grid("cabin", "montanti_dentro", [[hand(p) for p in row] for row in pillar(-0.5)], lambda p, *_: lining.at((p[2] + ztop) / (2 * ztop), (ybot - p[1]) / 15), towards=(0, 18, 6))
        m.grid("vetri", "vetro_fianco", [[hand(p) for p in row] for row in pillar(-0.25)], lambda p, r, q: pane.at(q / 4, r / 3), inside=(0, 18, 6))

    def screen(name, z, bulge, away, wiper):
        """The windscreen, or the back window: a frame of black rubber with the glass a finger behind, bowed outwards."""
        cols = (-1, -0.55, 0, 0.55, 1)
        surface = lambda off: [[(u * foot(y, z(y)), y, z(y) + (bulge * (1 - u * u) + off) * away) for u in cols] for y in (eaves, 19, base)]  # noqa: E731
        w, h = 54, 27

        def frame(i, j):
            a, b = min(i, w - 1 - i), min(j, h - 1 - j)
            return shade(c, 0.98) if a < 2 or j < 2 else BLACK if a < 4 or b < 3 else None
        border = m.region(w, h, frame)
        m.grid("cabin", name, surface(0), lambda p, r, q: border.at((cols[q] + 1) / 2, r / 2), towards=(0, 19, 200 * away))
        m.grid("vetri", name + "_vetro", surface(-0.25), lambda p, r, q: pane.at((cols[q] + 1) / 2, r / 2), towards=(0, 19, 200 * away))
        for x in wiper:
            m.tube("cabin", "tergi", [((x, base + 0.4, z(base) + away * (bulge + 0.35)), (0.22, 0, 0), (0, 0, 0.22)), ((x + 7.6, base + 1.9, z(base + 1.9) + away * (bulge + 0.35)), (0.16, 0, 0), (0, 0, 0.16))], 4, dark)
    screen("parabrezza", ahead, 1.3, -1, (-9.4, -0.6))
    screen("lunotto", astern, 0.8, 1, ())
    crown = ((1, 0), (0.93, 0.75), (0.6, 1.35), (0, 1.6), (-0.6, 1.35), (-0.93, 0.75), (-1, 0))
    rows = []
    for t, drop in ((0, 9), (0.1, 0.45), (0.5, 0), (0.9, 0.45), (1, 9)):
        z = ahead(eaves) + (astern(eaves) - ahead(eaves)) * t
        bow = (1.3 if t == 0 else -0.8 if t == 1 else 0)
        rows.append([(u * wide(eaves), eaves + max(0, up - drop * (up > 0)), z - bow * (1 - u * u)) for u, up in crown])
    m.grid("cabin", "tetto", rows, lambda p, r, q: roofing.at((15 - p[0]) / 30, r / 4), towards=(0, 300, 6))
    m.quad("cabin", "cielo", [(-10.6, 25.35, -3.6), (10.6, 25.35, -3.6), (10.6, 25.35, 15.6), (-10.6, 25.35, 15.6)], [cream.middle()] * 4, towards=(0, 0, 6))
    m.tube("cabin", "antenna", [((8.6, 26.3, -3.4), (0.22, 0, 0), (0, 0, 0.22)), ((8.6, 33.6, 1.4), (0.1, 0, 0), (0, 0, 0.1))], 4, dark)
    # -- mirrors, dashboard, wheel, seats
    for name, s in (("destro", 1), ("sinistro", -1)):
        m.tube("cabin", "specchio_" + name, [((s * 15.6, 14.9, -10.6), (1.3, 0, 0), (0, 1.0, 0)), ((s * 15.6, 14.9, -9.0), (1.9, 0, 0), (0, 1.5, 0))], 8, rubber, (dark, m.where.setdefault("specchio", m.region(6, 5, lambda i, j: (150, 172, 184) if i + j < 6 else (112, 136, 150), 0))))
        m.quad("cabin", "specchio_" + name, [(s * 13.2, 14.6, -9.6), (s * 15.6, 15.1, -9.6), (s * 15.6, 14.4, -9.6), (s * 13.2, 13.7, -9.6)], [rubber.middle()] * 4)
    dials = m.region(50, 8, lambda i, j: (214, 220, 206) if (i - 34.5) ** 2 + (j - 3.5) ** 2 < 6 or (i - 41.5) ** 2 + (j - 3.5) ** 2 < 6 else (96, 160, 104) if 22 <= i <= 27 and 2 <= j <= 4 else shade(trim, 1.1 if j == 0 else 0.86), 0)
    dash = [[(x, y, z) for x in (-12.4, 0, 12.4)] for y, z in ((13.6, -11.2), (14.6, -8.6), (12.6, -7.4), (9.4, -8.6))]
    for r, region in enumerate((rubber, dials, card)):
        m.grid("cabin", "cruscotto", dash[r:r + 2], lambda p, q, n, region=region: region.at(1 - n / 2, q), towards=(0, 30, 40))
    m.bone("volante", (-6, 13.4, -6.6), "cabin", (-28, 0, 0))
    rim = m.region(26, 26, lambda i, j: (28, 28, 31) if 10.4 < math.hypot(i - 12.5, j - 12.5) < 13 or abs(j - 13.5) < 1.6 and math.hypot(i - 12.5, j - 12.5) < 11 else shade(trim, 1.2) if math.hypot(i - 12.5, j - 13) < 3.6 else None, 0)
    for way in (1, -1):
        m.flat("volante", "volante_corona", [(-6 - 3.4 * way, 16.8, -6.6 + way * 0.02), (-6 + 3.4 * way, 16.8, -6.6 + way * 0.02), (-6 + 3.4 * way, 10.0, -6.6 + way * 0.02), (-6 - 3.4 * way, 10.0, -6.6 + way * 0.02)], rim, towards=(-6, 13.4, 200 * way))
    cloth = hexc(("#6A7484", "#8A6A4A", "#5C6A62", "#74685C")[k % 4])
    fabric = m.region(16, 16, lambda i, j: shade(cloth, 0.8 if i in (0, 15) else 1.06 if i % 4 == 1 else 0.97))
    plain_ = m.swatch(shade(cloth, 0.88))

    def cushion(name, x, w, y0, y1, z0, z1, lean_=0.0):
        """A cushion: rounded above and in front, leaning back."""
        prof = [(y0, z0), (y1 - 1, z0 + lean_ * 0.9), (y1, z0 + 0.8 + lean_), (y1, z1 - 0.6 + lean_), (y0, z1)]
        for r in range(4):
            (ya, za), (yb, zb) = prof[r], prof[r + 1]
            m.quad("cabin", name, [(x - w, ya, za), (x + w, ya, za), (x + w, yb, zb), (x - w, yb, zb)], [fabric.at(0, 1), fabric.at(1, 1), fabric.at(1, 0), fabric.at(0, 0)] if r == 0 else [plain_.middle()] * 4, inside=(x, (y0 + y1) / 2, (z0 + z1) / 2 + lean_ / 2))
        for s in (-1, 1):
            m.quad("cabin", name, [(x + s * w, y, z) for y, z in (prof[0], prof[1], prof[3], prof[4])], [plain_.middle()] * 4, inside=(x, (y0 + y1) / 2, (z0 + z1) / 2))
    for name, s in (("destro", 1), ("sinistro", -1)):
        cushion("sedile_" + name, s * 6, 4.2, 5.6, 8.2, -3.6, 4.2)
        cushion("schienale_" + name, s * 6, 4.1, 7.6, 19.4, 3.2, 5.4, 1.2)
        cushion("poggiatesta_" + name, s * 6, 2.1, 19.6, 22.6, 4.4, 5.8, 0.3)
    cushion("divano", 0, 11.4, 5.6, 9.6, 9.4, 16.4)
    cushion("divano_dietro", 0, 11.4, 9.0, 18.4, 15.0, 17.2, 1.6)
    for name, x, z in (("wheel_fl", -12.5, front), ("wheel_fr", 12.5, front), ("wheel_rl", -12.5, rear), ("wheel_rr", 12.5, rear)):
        road_wheel(m, name, (x, axle, z), 4.2, 3.2)
    old.aboard(m, k, 26.7, 14.75)
    return m


# ---------------------------------------------------------------- the lorries

BLUE, BLUE_SPARK = (44, 96, 226, 254), (150, 196, 255, 254)


class Lorry:
    """
    A lorry with its cab over the engine: the shell of the cab, the windscreen that leans back, doors, steps, mirrors, seats; a straight body behind, with whatever is drawn on it. Everything is in units;
    paint(side, z, y) and nose(x, y) and tail(x, y) give the colours, None for a window. The cab is the same for every lorry.
    """

    def __init__(self, m, colour, front, back, wall, half=20, floor=8, eaves=45, axles=(), radius=7.6, sheet=2):
        """front, back: where it begins and ends; wall: the back of the cab; half: half its width; axles: the z of the front and of the others."""
        self.m, self.c, self.front, self.back, self.wall, self.half, self.floor, self.eaves, self.axles, self.r, self.d = m, colour, front, back, wall, half, floor, eaves, axles, radius, sheet
        self.reach = radius + 1.4
        self.dark, self.rubber, self.chrome, self.paint = m.swatch(BLACK), m.swatch(PLASTIC), m.swatch(CHROME), m.swatch(colour)

    def bottom(self, z):
        for a in self.axles:
            if abs(z - a) < self.reach - 1e-6:
                return max(self.floor, self.r + math.sqrt(self.reach ** 2 - (z - a) ** 2))
        return self.floor

    def lean(self, y):
        """How far back the front goes at a height: upright up to the windscreen, then leaning; a little under the bumper too."""
        return 5.2 * ((y - 24) / 21) ** 1.15 if y > 24 else 0.7 * ((12 - y) / 4) ** 2 if y < 12 else 0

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
                tuck = 1.5 * max(0, (y - 24) / 21) ** 1.6  # narrower towards the roof
                return hand * max(0, x - (tuck if x > h * 0.4 else 0)), y, z + back
            rows = [[point(x, z, t) for x, z in ring] for t in heights]
            within = lambda four: (0, sum(p[1] for p, _, _ in four) / 4, w + 18)  # noqa: E731
            k = len(corner)
            m.grid("body", "cabina_fronte", [r[:k] for r in rows], lambda p, *_: face.at((h - p[0]) / (2 * h), (self.eaves + 3 - p[1]) / high), within)
            m.grid("body", "cabina_fianco", [r[k - 1:] for r in rows], lambda p, r, q, n=n: side[n].at((ring[k - 1 + q][1] - w) / (self.wall - w), (self.eaves + 3 - p[1]) / high), within)
            # the roof: from the eaves up over a round edge
            top = rows[-1]
            m.grid("body", "cabina_tetto", [top, [(p[0] * 0.9, p[1] + 1.5, p[2] + (1.2 if q < k else 0)) for q, p in enumerate(top)], [(0, p[1] + 2.0, p[2] + (1.6 if q < k else 0)) for q, p in enumerate(top)]], lambda *_: self.paint.middle(), towards=(0, 400, 0))
        self.ring, self.face = ring, face
        m.quad("body", "cabina_dietro", [(-h, self.floor, self.wall), (h, self.floor, self.wall), (h - 1.5, self.eaves, self.wall), (1.5 - h, self.eaves, self.wall)], [self.paint.middle()] * 4, towards=(0, 20, 400))
        for y, away in ((self.floor + 0.2, -200), (self.floor + 5, 200)):
            m.quad("body", "pianale", [(-h + 1, y, w + 2), (h - 1, y, w + 2), (h - 1, y, self.wall - 0.5), (-h + 1, y, self.wall - 0.5)], [self.dark.middle()] * 4, towards=(0, away, 0))
        inside = m.swatch(INSIDE)
        for hand in (1, -1):
            m.quad("body", "pannello", [(hand * (h - 1.3), 25, w + 8), (hand * (h - 1.3), 25, self.wall - 1), (hand * (h - 1.3), self.floor + 5, self.wall - 1), (hand * (h - 1.3), self.floor + 5, w + 8)], [inside.middle()] * 4, towards=(0, 20, w + 18))
        m.quad("body", "parete_dentro", [(-h + 1, self.floor + 5, self.wall - 0.6), (h - 1, self.floor + 5, self.wall - 0.6), (h - 2.4, self.eaves, self.wall - 0.6), (2.4 - h, self.eaves, self.wall - 0.6)], [inside.middle()] * 4, towards=(0, 20, w))
        m.quad("body", "cielo", [(-h + 3, self.eaves + 0.3, w + 8), (h - 3, self.eaves + 0.3, w + 8), (h - 3, self.eaves + 0.3, self.wall - 1), (3 - h, self.eaves + 0.3, self.wall - 1)], [m.swatch((198, 194, 184)).middle()] * 4, towards=(0, 0, w + 18))

    def glass(self, windows):
        """The panes: the windscreen and those of the doors (each the z from and to, the y from and to), a finger behind the sheet."""
        m, h, w = self.m, self.half, self.front
        m.bone("vetri", (0, 24, w), "body")
        pane = m.region(48, 24, lambda i, j: SHINE if 40 < i * 1.2 + j < 47 else PANE, 0)
        cols = (-1, -0.75, 0, 0.75, 1)
        rows = [[(u * (h - 2.4 - 1.2 * (y > 30)), y, w + self.lean(y) + 0.5 + (0.6 if abs(u) == 0.75 else 2.2 if abs(u) == 1 else 0)) for u in cols] for y in (43.6, 34, 24.4)]
        m.grid("vetri", "parabrezza", rows, lambda p, r, q: pane.at((cols[q] + 1) / 2, r / 2), towards=(0, 34, -400))
        for z0, z1, y0, y1 in windows:
            for hand in (1, -1):
                tuck = lambda y: h - 0.35 - 1.5 * max(0, (y - 24) / 21) ** 1.6  # noqa: E731
                ys = (y1, (y0 + y1) / 2, y0)
                m.grid("vetri", "finestrino", [[(hand * tuck(y), y, z) for z in (z0, z1)] for y in ys], lambda p, r, q: pane.at(q, r / 2), inside=(0, 30, w + 18))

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

    def furniture(self, lamps=True):
        """Bumper, lamps, steps, mirrors, wipers, seats, the wheel."""
        m, h, w = self.m, self.half, self.front
        bar = [(-h - 0.3, w + 4.6), (-h + 1.6, w + 0.6), (-h + 5, w - 0.9), (h - 5, w - 0.9), (h - 1.6, w + 0.6), (h + 0.3, w + 4.6)]
        m.grid("body", "paraurti", [[(x, y, z + off) for x, z in bar] for y, off in ((14.4, 0.8), (13.8, -0.5), (8.4, -0.5), (6.6, 0.9))], lambda *_: self.rubber.middle(), inside=(0, 11, w + 10))
        lamp = m.region(22, 11, lambda i, j: AMBER if i > 16 and 1 < j < 9 else shade(CHROME, 0.8) if i in (0, 16, 21) or j in (0, 10) else (SPARK if (i - 5) ** 2 + (j - 4) ** 2 < 3 else LAMP) if (i - 7.5) ** 2 + (j - 5) ** 2 < 22 else (120, 126, 132), 0)
        for hand in (1, -1):
            x0, x1 = hand * (h - 14.4), hand * (h - 5.2)
            m.flat("body", "faro", [(x0, 13.4, w - 1.55), (x1, 13.4, w - 1.55), (x1, 9.0, w - 1.55), (x0, 9.0, w - 1.55)], lamp, towards=(0, 11, -400))
            for n, (y, at, long_) in enumerate(((5.4, w + 5.4, 5), (5.4, self.wall - 13, 9))):  # before the wheel, and under the door behind
                if n and self.wall - self.axles[0] < self.reach + 13:
                    continue
                m.box("body", "gradino_%d_%d" % (n, hand), (hand * (h - 1.6) - 2, y, at), (4, 1, long_), lambda side, i, j, a, b: (150, 154, 158) if side == "up" and i % 2 else PLASTIC)
            arm = [((hand * (h - 1), 36.5, w + 6.5), (hand * (h + 3.4), 37.5, w + 3.8)), ((hand * (h - 1), 29.5, w + 6.0), (hand * (h + 3.4), 28.5, w + 3.8))]
            for a, b in arm:
                m.tube("body", "braccio_specchio", [(a, (0, 0.35, 0), (0, 0, 0.35)), (b, (0, 0.35, 0), (0, 0, 0.35))], 4, self.dark)
            m.box("body", "specchio_%d" % hand, (hand * (h + 3.6) - 1.5, 27, w + 3), (3, 12, 2), lambda side, i, j, a, b: ((150, 172, 184) if j < b * 0.66 else (120, 142, 154)) if side == "back" and 0 < j < b - 1 else PLASTIC)
        for x in (-12, 1.5):
            z = w + self.lean(25.5) - 0.7
            m.tube("body", "tergi", [((x, 24.6, z), (0.25, 0, 0), (0, 0, 0.25)), ((x + 10, 27.8, w + self.lean(27.8) - 0.6), (0.18, 0, 0), (0, 0, 0.18))], 4, self.dark)
        dials = m.region(64, 10, lambda i, j: (214, 220, 206) if (i - 43) ** 2 + (j - 4.5) ** 2 < 9 or (i - 52) ** 2 + (j - 4.5) ** 2 < 9 else (200, 60, 50) if 20 < i < 30 and i % 3 == 0 and j == 3 else shade(PLASTIC, 1.1 if j == 0 else 0.86), 0)
        dash = [[(x, y, z) for x in (-h + 2, 0, h - 2)] for y, z in ((23.4, w + 2), (24.6, w + 5.6), (20.4, w + 8), (14, w + 6))]
        for r, region in enumerate((self.rubber, dials, self.rubber)):
            m.grid("body", "cruscotto", dash[r:r + 2], lambda p, q, n, region=region: region.at(1 - n / 2, q), towards=(0, 40, w + 60))
        m.bone("volante", (-10, 23, w + 10.5), "body", (-52, 0, 0))
        rim = m.region(26, 26, lambda i, j: (28, 28, 31) if 10.4 < math.hypot(i - 12.5, j - 12.5) < 13 or abs(j - 13.5) < 1.6 and math.hypot(i - 12.5, j - 12.5) < 11 else shade(PLASTIC, 1.2) if math.hypot(i - 12.5, j - 13) < 3.6 else None, 0)
        z = w + 10.5
        for way in (1, -1):
            m.flat("volante", "volante_corona", [(-10 - 4.6 * way, 27.6, z + way * 0.02), (-10 + 4.6 * way, 27.6, z + way * 0.02), (-10 + 4.6 * way, 18.4, z + way * 0.02), (-10 - 4.6 * way, 18.4, z + way * 0.02)], rim, towards=(-10, 23, 400 * way))
        cloth = (58, 62, 74)
        for n, (x, zz, wide) in enumerate(((-10, w + 15, 9), (10, w + 15, 9))):
            m.box("body", "sedile_%d" % n, (x - wide // 2, 13, zz), (wide, 5, 8), plain(cloth))
            m.box("body", "schienale_%d" % n, (x - wide // 2, 17, zz + 7), (wide, 14, 2), lambda side, i, j, a, b: shade(cloth, 0.84 if i in (0, a - 1) else 1.08 if i % 3 == 1 else 1.0))

    def wheels(self, names, twin=()):
        for name, a, hand in names:
            road_wheel(self.m, name, (hand * (self.half - 2.6), self.r, a), self.r, 5.0, hub=(188, 190, 194), sides=16)


def written(text, i, j, mirrored, width):
    """Whether a pixel is ink of a line that begins at the left of a drawing width pixels wide; mirrored for the side one reads from its end."""
    return caratteri.punto(text, width - 1 - i if mirrored else i, j)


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
    old.person(m, "driver", (-10, 17.4, front + 18), "#CFA078", "#4A3A2E", "#24303E", reach=52)
    lorry.wheels((("wheel_fl", axle, -1), ("wheel_fr", axle, 1), ("wheel_rl", rear, -1), ("wheel_rr", rear, 1)))
    return m


COLOURS = {**COLOURS, "autopompa": ["#C2201C", "#BA2420", "#C8281C", "#B41F1E"]}
MADE = {"utilitaria": utilitaria, "autopompa": autopompa}


def amber_only(image):
    """The pixels of the indicators, for when it has broken down (tools/gen_frecce.py)."""
    out = image.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            px[x, y] = (255, 168, 40, 255) if a > 0 and r > 200 and 110 <= g <= 175 and b < 90 else (0, 0, 0, 0)
    return out


if __name__ == "__main__":
    mcp = Mcp()
    try:
        for name, make in MADE.items():
            if len(sys.argv) > 1 and name not in sys.argv[1:]:
                continue
            all_ = [make(colour, k) for k, colour in enumerate(COLOURS[name])]
            for k, one in enumerate(all_):
                one.img.save(os.path.join(OUT, "%s_mesh_%d.png" % (name, k)))
            lights = lit(all_[0].img)
            lights.save(os.path.join(OUT, name + "_mesh_luci.png"))
            amber_only(lights).save(os.path.join(OUT, name + "_mesh_frecce.png"))
            all_[0].write("vehicles", name)
            print(all_[0].project(mcp, "mezzi", name, [("%s_%d" % (name, k), one.img) for k, one in enumerate(all_)])[:300])
    finally:
        mcp.close()
