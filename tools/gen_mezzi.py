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


MADE = {"utilitaria": utilitaria}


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
