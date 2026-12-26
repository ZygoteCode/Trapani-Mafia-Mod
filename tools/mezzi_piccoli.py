"""
The small vehicles made of free faces (phase 15 [NC3-206, NC3-208]): the car, the scooter, the three-wheeler, the bicycle, the electric scooter, the pick-up, the tractor. See gen_mezzi.
"""
import math

import caratteri
import gen_veicoli as old
from entita_bb import hexc, mix, plain, shade
from mesh_bb import Mesh
from mezzi_comuni import (BLUE, BLUE_SPARK, AMBER, BLACK, CHROME, CREAM, D, INSIDE, LAMP, NIENTE, PANE, PLASTIC, RED, SHINE, SPARK, STEEL, TREAD, TYRE, WHITE, Abitacolo, Guscio, Outline, arco, asta, carena, casco, cerchio, cuscino, fanale, grips, left, lettera,
                          moto_wheel, ogiva, parafango, lastra, palla, persona, plancia, posteriore, right, road_wheel, ruota_raggi, sbarra, smooth, specchio, targa, tornio, volante, written)


RIDERS = [dict(skin="#E0B48E", hair="#3A2A20", shirt="#4A6C96"), dict(skin="#CFA078", hair="#6A6A6C", shirt="#A8443A", moustache=True), dict(skin="#B88660", hair="#241C18", shirt="#E4E2DA"), dict(skin="#E6BE98", hair="#7A4E28", shirt="#5C8456")]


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
    wheel_at = (-6, 13.4, -6.6)
    volante(m, wheel_at, 3.4, "cabin", -28)
    cloth = hexc(("#6A7484", "#8A6A4A", "#5C6A62", "#74685C")[k % 4])
    fabric = m.region(16, 16, lambda i, j: shade(cloth, 0.8 if i in (0, 15) else 1.06 if i % 4 == 1 else 0.97))
    plain_ = m.swatch(shade(cloth, 0.88))

    cushion = lambda name, x, w, y0, y1, z0, z1, lean_=0.0: cuscino(m, "cabin", name, x, w, y0, y1, z0, z1, fabric, plain_, lean_)  # noqa: E731
    for name, s in (("destro", 1), ("sinistro", -1)):
        cushion("sedile_" + name, s * 6, 4.2, 5.6, 8.2, -3.6, 4.2)
        cushion("schienale_" + name, s * 6, 4.1, 7.6, 19.4, 3.2, 5.4, 1.2)
        cushion("poggiatesta_" + name, s * 6, 2.1, 19.6, 22.6, 4.4, 5.8, 0.3)
    cushion("divano", 0, 11.4, 5.6, 9.6, 9.4, 16.4)
    cushion("divano_dietro", 0, 11.4, 9.0, 18.4, 15.0, 17.2, 1.6)
    for name, x, z in (("wheel_fl", -12.5, front), ("wheel_fr", 12.5, front), ("wheel_rl", -12.5, rear), ("wheel_rr", 12.5, rear)):
        road_wheel(m, name, (x, axle, z), 4.2, 3.2)
    old.aboard(m, k, 26.7, 14.75, False)
    persona(m, "driver", (-6, 8, 0.6), grips(wheel_at, 3.4, -28), elbows=0.2, **RIDERS[k % 4])
    persona(m, "istruttore", (6, 8, 0.6), ((8.4, 10.6, -4.6), (3.6, 10.6, -4.6)), elbows=0.2, skin="#D9AE88", hair="#4A4A4E", shirt="#2E4A7A")
    return m


# ---------------------------------------------------------------- the scooter

def sterzo(m, bone, pivot, tilt, parent="body"):
    """The steering of what has two wheels, or three: the bone gira turns about an axis that leans back by tilt, and what hangs from it is drawn where it stands with the wheel straight."""
    m.bone(bone, pivot, parent, (tilt, 0, 0))
    m.bone("gira", pivot, bone, (-tilt, 0, 0))
    return "gira"


def motorino(colour, k):
    """A scooter with the shield before the legs, a round lamp in the middle of it, the flat footboard, the engine beside the wheel behind. Nobody's."""
    m = Mesh(2302, 256, 256)
    c, leather = hexc(colour), hexc("#4A3226")
    m.bone("body", (0, 0, 0))
    paint, dark, black, chrome, steel = m.swatch(c), m.swatch(shade(c, 0.78)), m.swatch(BLACK), m.swatch(CHROME), m.swatch(STEEL)
    rubber = m.swatch(PLASTIC)
    r, front, rear, tilt = 4.2, -11.5, 10.0, 20
    axis = lambda y: front + 0.2 + (y - r) * math.tan(math.radians(tilt))  # noqa: E731

    # -- the shield: two skins, with the lamp in the middle and the indicators at its shoulders
    shield = ((17.2, 2.4, -6.9), (16.0, 3.9, -7.6), (13.4, 4.7, -8.5), (10.4, 4.8, -8.7), (7.6, 4.2, -7.7), (5.2, 3.5, -6.6))
    across = (1, 0.72, 0.4, 0.16, -0.16, -0.4, -0.72, -1)
    rows = [[(u * w, y, z + 2.4 * u * u - (0.5 if abs(u) < 0.2 and 7 < y < 17 else 0)) for u in across] for y, w, z in shield]

    def breast(i, j):
        x, y = abs((i + 0.5) / 2 - 5), 17.2 - (j + 0.5) / 2
        if y < 6.4:
            return shade(PLASTIC, 1.0)
        if x < 1.6 and 8.2 < y < 10.6:
            return BLACK if j % 2 else shade(c, 0.7)  # the air for the engine
        if abs(x - 3.9) < 0.3 and 7 < y < 15.6:
            return shade(c, 0.82)
        return shade(c, 1.1 - 0.012 * (17 - y) - 0.02 * x)
    front_, back_ = m.region(20, 24, breast), m.region(20, 24, lambda i, j: shade(c, 0.74) if 4 < i < 15 and 8 < j < 17 and (i in (5, 14) or j in (9, 16)) else CHROME if (i, j) in ((9, 11), (10, 11)) else shade(c, 0.88 - 0.006 * j))
    lastra(m, "body", "scudo", rows, front_, back_, 0.55, m.swatch(shade(c, 1.12)))
    m.tube("body", "faro_cornice", [((0, 13.5, -8.4), (2.5, 0, 0), (0, 2.0, 0.2)), ((0, 13.5, -9.5), (2.2, 0, 0), (0, 1.75, 0.2))], 12, chrome)
    m.disc("body", "faro", ((0, 13.5, -9.5), (2.2, 0, 0), (0, 1.75, 0.2)), 12, fanale(m, "faro", 20, 16, ring=(92, 96, 102)), (0, 13.5, 0))
    amber = m.region(4, 3, lambda i, j: AMBER, 0)
    for s in (1, -1):
        m.flat("body", "freccia", [(s * 4.0, 15.6, -7.05), (s * 2.6, 15.8, -7.95), (s * 2.7, 14.7, -8.25), (s * 4.3, 14.5, -7.2)], amber, towards=(s * 3, 15, -400))
    # -- the footboard
    m.box("body", "pedana", (-4, 4.3, -6.8), (8, 1, 10), lambda side, i, j, w, h: shade(PLASTIC, 1.3 if i % 2 else 0.9) if side == "up" and 0 < i < w - 1 else shade(c, 0.94))
    # -- the body behind: rounded cheeks that hold the engine
    cheeks = [(1.4, ogiva(1.9, 5.2, 2.5, 8.0, 2.0, 11.2)), (3.4, ogiva(2.9, 5.0, 3.6, 8.0, 2.7, 11.7)), (7.2, ogiva(3.2, 5.3, 4.3, 8.4, 3.0, 12.0)), (11.0, ogiva(2.8, 7.4, 3.8, 9.8, 2.7, 12.4)), (14.4, ogiva(1.4, 9.6, 2.2, 10.9, 1.6, 12.6))]

    def cheek(i, j):
        z, y = 1.4 + (i + 0.5) / 2, 12.8 - (j + 0.5) / 2
        if 8.4 < z < 11.8 and 8.6 < y < 10.6:
            return BLACK if i % 2 else shade(c, 0.86)
        if abs(y - 6.6 - max(0, z - 6) * 0.42) < 0.3:
            return shade(c, 0.76)
        return shade(c, 1.1 - 0.035 * (12.4 - y))
    m.where["guancia"] = m.region(26, 16, cheek)
    carena(m, "body", "scocca", cheeks, m.where["guancia"], (dark, None), (1.4, 14.4, 4.8, 12.8))
    tail = m.region(9, 7, lambda i, j: shade((120, 20, 20), 0.9) if i in (0, 8) or j in (0, 6) else (238, 220, 214, 254) if j == 1 else RED, 0)
    m.flat("body", "fanalino", [(-2.1, 12.4, 14.5), (2.1, 12.4, 14.5), (1.5, 9.7, 14.6), (-1.5, 9.7, 14.6)], tail, towards=(0, 11, 400))
    for s in (1, -1):
        m.box("body", "freccia_dietro_%d" % s, (s * 3 - 0.5, 10.2, 13.2), (1, 1, 1), lambda *_: AMBER, 0.1)
    # -- the saddle: lower for who drives, a step up for who comes along
    seat = [(0.2, 1.3, 11.5, 12.4), (2.0, 2.7, 11.6, 13.1), (5.2, 3.5, 11.9, 13.4), (7.2, 3.4, 12.0, 14.1), (10.6, 3.1, 12.2, 14.4), (13.2, 1.9, 12.4, 13.8)]
    hide = m.region(26, 7, lambda i, j: shade(leather, 1.4) if j == 2 or i in (13, 14) and j < 4 else shade(leather, 1.12 - 0.05 * j))
    carena(m, "body", "sella", [(z, [(w * 0.92, a), (w * 1.04, (a + b) / 2), (w * 0.74, b), (0, b + 0.2)]) for z, w, a, b in seat], hide, (m.swatch(leather), m.swatch(leather)), (0.2, 13.2, 11.4, 14.6))
    asta(m, "body", "maniglione", [(2.6, 12.7, 9.6), (2.5, 13.4, 13.4), (1.2, 14.0, 15.0), (-1.2, 14.0, 15.0), (-2.5, 13.4, 13.4), (-2.6, 12.7, 9.6)], 0.32, chrome, 5)
    # -- behind: the mudguard with the plate, the engine and its cover, the exhaust, the spring
    parafango(m, "body", "parafango_dietro", 0, 2.6, (rear, r), 5.1, -12, 78, rubber, black, 6)
    m.flat("body", "targa", [(-2.4, 8.4, 14.9), (2.4, 8.4, 14.9), (2.4, 5.2, 15.4), (-2.4, 5.2, 15.4)], m.region(10, 7, lambda i, j: (40, 40, 44) if j in (2, 4, 5) and i % 3 and 0 < i < 9 else WHITE, 0), towards=(0, 7, 400))
    fins = m.region(12, 8, lambda i, j: shade(STEEL, 0.62 if i % 2 else 0.95))
    sbarra(m, "body", "motore", (-2.3, 4.7, 2.6), (-2.3, 4.2, 11.2), 1.5, 3.0, [fins, steel, fins, steel])
    m.tube("body", "motore_coperchio", [((-3.0, 4.6, 4.2), (0, 0, 1.7), (0, 1.7, 0)), ((-3.5, 4.6, 4.2), (0, 0, 1.2), (0, 1.2, 0))], 8, steel, (None, m.swatch(shade(STEEL, 0.8))))
    asta(m, "body", "scarico", [(1.6, 3.6, 2.6), (2.7, 2.7, 4.0), (3.0, 2.9, 6.0)], 0.42, steel, 6)
    tornio(m, "body", "marmitta", (3.0, 2.9, 5.6), (0, 0.10, 1), [(0, 0.5), (0.8, 1.15), (7.2, 1.15), (8.0, 0.8)], 8, m.region(16, 8, lambda i, j: shade(STEEL, 0.66 if 2 < j < 6 and i < 7 else 1.0)), (None, black))
    asta(m, "body", "molla", [(2.3, 4.6, 11.0), (2.4, 9.6, 9.6)], 0.62, m.region(4, 8, lambda i, j: shade(RED[:3], 1.0) if j % 2 else (60, 60, 64), 0), 6, False)
    asta(m, "body", "cavalletto", [(-1.8, 4.2, 2.4), (-3.4, 0.3, 4.2)], 0.3, rubber, 4)
    # -- what turns with the hands: the handlebar in its cowl, the fork, the mudguard, the wheel
    g = sterzo(m, "sterzo", (0, 10, axis(10)), tilt)
    hood = [(-9.4, ogiva(1.0, 17.0, 1.7, 17.8, 1.1, 18.5)), (-8.2, ogiva(1.8, 16.6, 2.7, 17.7, 1.9, 19.0)), (-6.2, ogiva(2.0, 16.6, 3.0, 17.7, 2.1, 19.2)), (-4.7, ogiva(1.4, 17.1, 2.1, 17.9, 1.4, 18.8))]
    carena(m, g, "testa", hood, m.where.setdefault("testa", m.region(10, 6, lambda i, j: shade(c, 1.12 - 0.05 * j))), (paint, dark))
    dial = m.region(12, 12, lambda i, j: None if math.hypot(i - 5.5, j - 5.5) > 6 else CHROME if math.hypot(i - 5.5, j - 5.5) > 4.8 else (200, 60, 50) if i == j and i > 5 else (40, 42, 46) if (i + j) % 5 else (226, 228, 220), 0)
    m.flat(g, "strumento", [(1.6, 19.7, -7.4), (-1.6, 19.7, -7.4), (-1.6, 18.95, -4.9), (1.6, 18.95, -4.9)], dial, towards=(0, 400, 200))
    asta(m, g, "manubrio", [(6.8, 18.0, -4.3), (3.2, 18.0, -5.9), (-3.2, 18.0, -5.9), (-6.8, 18.0, -4.3)], 0.36, chrome, 6)
    for s in (1, -1):
        asta(m, g, "manopola", [(s * 7.2, 18.0, -4.1), (s * 4.4, 18.0, -5.35)], 0.62, black, 6)
        asta(m, g, "leva", [(s * 6.9, 17.8, -5.7), (s * 3.7, 17.9, -6.9)], 0.2, chrome, 4)
        specchio(m, g, "specchio_" + ("destro" if s > 0 else "sinistro"), (s * 6.0, 22.6, -6.4), (2.9, 2.2), (s * 3.7, 18.3, -5.9), black)
        asta(m, g, "forcella", [(s * 1.7, r, front), (s * 1.7, 9.8, axis(9.8) - 0.2)], 0.5, chrome, 6)
    asta(m, g, "cannotto", [(0, 9.4, axis(9.4)), (0, 17.0, axis(17.0))], 0.8, dark, 6)
    m.box(g, "piastra", (-2.2, 9.2, axis(9.8) - 1.0), (4, 1, 2), plain(STEEL), 0.1)
    parafango(m, g, "parafango_davanti", 0, 3.0, (front, r), 5.05, 24, 168, m.where.setdefault("parafango", m.region(12, 6, lambda i, j: shade(c, 1.12 if j in (2, 3) else 0.98))), black, 8, 1.1)
    moto_wheel(m, "front_wheel", (0, r, front), r, 2.3, g, hub=CHROME)
    moto_wheel(m, "rear_wheel", (0, r, rear), r, 2.5, "body", hub=CHROME)
    persona(m, "driver", (0, 13.3, 4.2), ((5.8, 18.2, -4.6), (-5.8, 18.2, -4.6)), ((2.4, 5.4, -1.6), (-2.4, 5.4, -1.6)), **RIDERS[k % 4])
    casco(m, "driver", (0, 22.3, 4.2), ["#E8E4DA", "#2E3A58", "#B8342C", "#3C3C40"][k % 4], stripe=[c, (232, 232, 228), (232, 232, 228), (214, 160, 40)][k % 4])
    return m


# ---------------------------------------------------------------- the bicycle and the electric scooter

def bici(colour, k):
    """The bicycle for the town: the frame without the bar, two tubes that come down in a curve, wheels with their spokes, mudguards, a wicker basket; the first one is that of the sharing, with its box."""
    m = Mesh(2306, 256, 128, 0.018)
    c, leather, wicker = hexc(colour), hexc("#6A4428"), hexc("#B08A52")
    m.bone("body", (0, 0, 0))
    paint, chrome, steel, black, hide = m.swatch(c), m.swatch(CHROME), m.swatch(STEEL), m.swatch(BLACK), m.swatch(leather)
    r, front, rear, tilt = 5.2, -9.6, 9.2, 20
    hub = (0, 4.6, 1.0)
    # -- the frame
    asta(m, "body", "tubo_basso", [(0, 11.9, -6.8), (0, 8.4, -5.0), (0, 5.8, -2.2), hub], 0.55, paint, 6, False)
    asta(m, "body", "tubo_alto", [(0, 14.2, -6.0), (0, 10.4, -4.2), (0, 8.0, -1.2), (0, 7.2, 1.7)], 0.42, paint, 6, False)
    asta(m, "body", "tubo_sella", [hub, (0, 14.4, 3.7)], 0.52, paint, 6)
    asta(m, "body", "reggisella", [(0, 14.2, 3.65), (0, 16.4, 4.25)], 0.34, chrome, 5)
    for s in (1, -1):
        asta(m, "body", "foderi", [(s * 0.5, 4.7, 1.4), (s * 1.15, 4.9, 4.4), (s * 1.15, r, rear), (s * 0.95, 10.0, 5.6), (s * 0.4, 13.2, 3.4)], 0.3, paint, 4, False)
        asta(m, "body", "portapacchi", [(s * 1.5, 11.4, 5.0), (s * 1.6, 11.6, 12.6), (0, 11.6, 13.2)], 0.22, steel, 4, False)
        asta(m, "body", "portapacchi", [(s * 1.6, 11.5, 11.0), (s * 1.2, r, rear)], 0.18, steel, 4, False)
    rack = m.region(8, 16, lambda i, j: shade(STEEL, 0.95) if i % 3 == 0 or j in (0, 8, 15) else None, 0)
    m.flat("body", "portapacchi", [(1.6, 11.7, 5.0), (-1.6, 11.7, 5.0), (-1.6, 11.7, 12.8), (1.6, 11.7, 12.8)], rack, towards=(0, 400, 9))
    parafango(m, "body", "parafango_dietro", 0, 1.5, (rear, r), 5.75, -8, 142, m.where.setdefault("lama", m.region(12, 4, lambda i, j: shade(c, 1.1 if j in (1, 2) else 0.95))), black, 8, 0.35, 0.2)
    m.box("body", "catarifrangente", (-0.9, 7.6, 14.3), (2, 2, 1), lambda side, i, j, w, h: RED if side == "back" else BLACK, -0.15)
    # the guard of the chain, the crank and the pedals, the stand
    guard = m.region(20, 8, lambda i, j: None if (j < 2 and i > 13) or (i in (0, 19) and j in (0, 7)) else shade(c, 1.14 if j == 2 else 0.94))
    for x, way in ((1.75, 1), (1.45, -1)):
        m.flat("body", "copricatena", [(x, 7.2, -0.8), (x, 7.2, 10.0), (x, 3.0, 10.0), (x, 3.0, -0.8)], guard, towards=(400 * way, 5, 4))
    m.bone("pedali", hub, "body")
    swing = (0, 1.5, -2.2)
    asta(m, "pedali", "asse", [(-1.9, 4.6, 1.0), (2.1, 4.6, 1.0)], 0.4, steel, 6)
    for s in (1, -1):
        end = (s * 2.1, 4.6 + s * swing[1], 1.0 + s * swing[2])
        asta(m, "pedali", "pedivella", [(s * 2.1, 4.6, 1.0), end], 0.3, chrome, 4)
        m.box("pedali", "pedale_%d" % s, (end[0] - 0.2 if s > 0 else end[0] - 1.8, end[1] - 0.5, end[2] - 1), (2, 1, 2), plain(BLACK), -0.15)
    asta(m, "body", "cavalletto", [(-1.3, 4.4, 5.4), (-2.6, 0.2, 6.6)], 0.25, steel, 4)
    # -- the saddle on its springs
    seat = [(1.2, 0.45, 16.9, 17.5), (3.0, 0.8, 16.8, 17.7), (4.9, 1.9, 16.7, 17.8), (6.6, 2.1, 16.8, 18.1), (7.2, 1.5, 17.0, 18.0)]
    carena(m, "body", "sella", [(z, [(w * 0.85, a), (w, (a + b) / 2), (w * 0.7, b), (0, b + 0.1)]) for z, w, a, b in seat], m.region(12, 4, lambda i, j: shade(leather, 1.25 - 0.12 * j)), (hide, hide))
    for s in (1, -1):
        asta(m, "body", "molla", [(s * 1.1, 15.9, 4.9), (s * 1.1, 16.9, 6.0)], 0.42, m.where.setdefault("molla", m.region(4, 6, lambda i, j: shade(STEEL, 1.1 if j % 2 else 0.55), 0)), 6)
    # -- what turns: the fork, the handlebar that comes back to the hands, the basket with the lamp under it
    g = sterzo(m, "sterzo", (0, 11.6, -7.0), tilt)
    asta(m, g, "cannotto", [(0, 11.0, -7.2), (0, 15.2, -5.7)], 0.72, paint, 6)
    for s in (1, -1):
        asta(m, g, "forcella", [(s * 0.95, r, front), (s * 0.95, 9.0, -8.3), (s * 0.6, 11.0, -7.2)], 0.32, paint, 5)
        asta(m, g, "manubrio", [(0, 17.0, -6.0), (s * 2.6, 17.3, -6.1), (s * 4.7, 17.6, -4.6), (s * 5.0, 17.5, -2.4)], 0.3, chrome, 5, False)
        asta(m, g, "manopola", [(s * 4.95, 17.52, -3.5), (s * 5.05, 17.45, -0.8)], 0.48, hide, 6)
        asta(m, g, "freno", [(s * 4.7, 17.1, -4.4), (s * 4.8, 16.9, -1.8)], 0.15, chrome, 4)
    asta(m, g, "attacco", [(0, 15.0, -5.8), (0, 17.0, -5.9)], 0.4, chrome, 6)
    m.tube(g, "campanello", [((2.4, 17.6, -6.0), (0.75, 0, 0), (0, 0, 0.75)), ((2.4, 18.2, -6.0), (0.4, 0, 0), (0, 0, 0.4))], 8, chrome, (None, chrome))
    parafango(m, g, "parafango_davanti", 0, 1.5, (front, r), 5.75, 30, 152, m.where["lama"], black, 7, 0.35, 0.2)

    def weave(name):
        def paint_(i, j):
            if j == 0:
                return shade(wicker, 1.15)
            if k == 0 and name == "davanti" and 3 <= j <= 9 and 2 <= i <= 18:
                return c if old.lettering("BICI", c, 3, 4)("front", i, j, 21, 12) else WHITE
            return shade(wicker, 0.7) if (i + (j // 2)) % 2 and j % 2 else shade(wicker, 1.04 if (i + j) % 2 else 0.9)
        return m.region(21, 12, paint_)
    up, low, y1, y0 = 3.9, 3.0, 16.4, 11.4
    top, bed = [(up, y1, -7.6), (up, y1, -13.6), (-up, y1, -13.6), (-up, y1, -7.6)], [(low, y0, -8.0), (low, y0, -12.6), (-low, y0, -12.6), (-low, y0, -8.0)]
    for n, name in enumerate(("destra", "davanti", "sinistra", "dietro")):
        a, b = n, (n + 1) % 4
        weave_ = m.where.setdefault("cesto_" + ("davanti" if name == "davanti" else "lato"), weave(name))
        m.flat(g, "cestino", [top[a], top[b], bed[b], bed[a]], weave_, inside=(0, 14, -10.4))
        m.flat(g, "cestino_dentro", [between_(top[a], 0.94), between_(top[b], 0.94), between_(bed[b], 0.94), between_(bed[a], 0.94)], m.where["cesto_lato"], towards=(0, 14, -10.4))
    for y, way in ((y0, -400), (y0 + 0.2, 400)):
        m.flat(g, "cestino", [(low, y, -12.6), (-low, y, -12.6), (-low, y, -8.0), (low, y, -8.0)], m.where["cesto_lato"], towards=(0, way, -10))
    tornio(m, g, "fanale", (0, 10.6, -9.4), (0, 0, -1), [(0, 0.6), (0.6, 1.3), (1.6, 1.4)], 10, chrome, (chrome, None))
    m.disc(g, "fanale", ((0, 10.6, -11.0), (1.4, 0, 0), (0, 1.4, 0)), 10, fanale(m, "faro", 12, 12), (0, 10.6, 0))
    ruota_raggi(m, "front_wheel", (0, r, front), r, g)
    ruota_raggi(m, "rear_wheel", (0, r, rear), r, "body")
    # the box of the sharing on the rack, with its lock and the plate of the service: on the first one only
    m.box("body", "box_noleggio", (-2, 11.9, 6.4), (4, 3, 5), lambda side, i, j, w, h: NIENTE if k else WHITE if side in ("right", "left") and j == 1 else shade(c, 1.05), 0.1)
    d = dict(RIDERS[(k + 1) % 4])
    d["trousers"] = [(58, 66, 96), (70, 70, 74), (150, 130, 100), (52, 58, 84)][k % 4]
    persona(m, "driver", (0, 17.6, 5.0), ((5.0, 17.8, -2.0), (-5.0, 17.8, -2.0)), ((3.0, 6.5, -1.4), (-3.0, 3.5, 3.0)), **d)
    return m


def between_(p, f, axis=(0, None, -10.4)):
    """A point drawn towards an upright axis: f of its distance is left."""
    return tuple(v if a is None else a + (v - a) * f for v, a in zip(p, axis))


def monopattino(colour, k):
    """The electric scooter: small solid wheels, the deck with its grip, the stem that folds, the handlebar with its display; the first one is for hire, with the box of the helmet."""
    m = Mesh(2310, 128, 128, 0.018)
    c = hexc(colour)
    m.bone("body", (0, 0, 0))
    paint, black, steel, rubber = m.swatch(c), m.swatch(BLACK), m.swatch(STEEL), m.swatch(PLASTIC)
    r, front, rear, tilt = 2.1, -9.0, 8.4, 6
    axis = lambda y: front + 0.3 + (y - r) * math.tan(math.radians(tilt))  # noqa: E731
    # -- the deck: rounded ends, the grip on it, the battery under it
    plan = [(1.2, -5.8), (1.8, -4.8), (2.3, -3.0), (2.3, 4.6), (1.9, 6.0), (1.1, 6.8)]
    grip = m.region(10, 26, lambda i, j: shade((40, 40, 44), 1.3 if (i + j) % 2 else 0.95) if 0 < i < 9 and 0 < j < 25 else shade(c, 1.0))
    ring = [(x, z) for x, z in plan] + [(-x, z) for x, z in reversed(plan)]
    for y0, y1, colour_ in ((2.1, 3.2, paint),):
        m.grid("body", "pedana", [[(x, y1, z) for x, z in ring + ring[:1]], [(x * 0.9, y0, z) for x, z in ring + ring[:1]]], lambda *_: colour_.middle(), inside=lambda four: (0, 2.6, max(-4, min(5, sum(p[2] for p, _, _ in four) / 4))))
        for a, b in zip(plan, plan[1:]):
            at = lambda x, z: grip.at(0.5 - x / 4.6, (z + 5.8) / 12.6)  # noqa: E731
            m.quad("body", "pedana", [(a[0], y1, a[1]), (-a[0], y1, a[1]), (-b[0], y1, b[1]), (b[0], y1, b[1])], [at(*a), at(-a[0], a[1]), at(-b[0], b[1]), at(*b)], towards=(0, 400, 0))
            m.quad("body", "pedana", [(a[0] * 0.9, y0, a[1]), (-a[0] * 0.9, y0, a[1]), (-b[0] * 0.9, y0, b[1]), (b[0] * 0.9, y0, b[1])], [black.middle()] * 4, towards=(0, -400, 0))
    asta(m, "body", "collo", [(0, 2.8, -5.0), (0, 4.0, -7.2), (0, 5.2, axis(5.2))], [0.9, 0.85, 0.8], paint, 6)
    for s in (1, -1):
        asta(m, "body", "forcella_dietro", [(s * 1.0, 2.6, 5.8), (s * 1.0, r, rear)], 0.32, black, 4)
    parafango(m, "body", "parafango_dietro", 0, 1.7, (rear, r), 2.6, 0, 130, paint, black, 6, 0.2, 0.15)
    m.box("body", "luce_dietro", (-0.9, 3.4, 10.4), (2, 1, 1), lambda side, i, j, w, h: RED if side == "back" else BLACK, -0.1)
    asta(m, "body", "cavalletto", [(-1.6, 2.2, 2.6), (-2.8, 0.1, 3.6)], 0.22, steel, 4)
    # -- what turns
    g = sterzo(m, "piantone", (0, 5.0, axis(5.0)), tilt)
    stripe = m.region(8, 30, lambda i, j: WHITE if k == 0 and 6 <= j <= 15 and i in (3, 4) else shade(c, 1.05))
    asta(m, g, "tubo", [(0, 4.6, axis(4.6)), (0, 19.4, axis(19.4))], 0.72, stripe, 8)
    m.tube(g, "snodo", [((0, 5.4, axis(5.4)), (1.1, 0, 0), (0, 0, 1.1)), ((0, 6.6, axis(6.6)), (1.0, 0, 0), (0, 0, 1.0))], 8, black, (black, black))
    for s in (1, -1):
        asta(m, g, "forcella", [(s * 0.95, r, front), (s * 0.95, 4.4, axis(4.4))], 0.34, black, 4)
        asta(m, g, "manubrio", [(0, 19.6, axis(19.6)), (s * 3.2, 19.7, axis(19.6) + 0.1), (s * 5.4, 19.6, axis(19.6) + 0.9)], 0.32, black, 5, False)
        asta(m, g, "manopola", [(s * 3.6, 19.65, axis(19.6) + 0.25), (s * 5.9, 19.6, axis(19.6) + 1.05)], 0.52, rubber, 6)
        asta(m, g, "leva", [(s * 2.8, 19.4, axis(19.6) - 0.7), (s * 4.8, 19.3, axis(19.6) - 0.3)], 0.15, steel, 4)
    parafango(m, g, "parafango_davanti", 0, 1.7, (front, r), 2.6, 40, 165, paint, black, 6, 0.2, 0.15)
    screen = m.region(8, 8, lambda i, j: (120, 210, 230, 254) if 1 < i < 6 and 1 < j < 5 and (i + j) % 3 else (30, 32, 36), 0)
    z = axis(20.2)
    m.flat(g, "schermo", [(1.0, 20.6, z - 1.0), (-1.0, 20.6, z - 1.0), (-1.0, 20.1, z + 1.0), (1.0, 20.1, z + 1.0)], screen, towards=(0, 400, 200))
    m.flat(g, "schermo", [(1.0, 19.6, z - 1.0), (-1.0, 19.6, z - 1.0), (-1.0, 20.6, z - 1.0), (1.0, 20.6, z - 1.0)], black, towards=(0, 20, -400))
    m.disc(g, "fanale", ((0, 16.6, axis(16.6) - 0.95), (0.9, 0, 0), (0, 0.9, 0)), 8, fanale(m, "faro", 10, 10), (0, 16.6, 0))
    m.tube(g, "fanale", [((0, 16.6, axis(16.6) - 0.95), (0.9, 0, 0), (0, 0.9, 0)), ((0, 16.6, axis(16.6)), (0.8, 0, 0), (0, 0.8, 0))], 8, black)
    moto_wheel(m, "front_wheel", (0, r, front), r, 1.3, g, hub=c, sides=12)
    moto_wheel(m, "rear_wheel", (0, r, rear), r, 1.3, "body", hub=c, sides=12)
    # the box of the hire on the stem, with the helmet in it, and its plate: on the first one only
    m.box(g, "bauletto", (-2, 9, axis(11) - 3.8), (4, 5, 3), lambda side, i, j, w, h: NIENTE if k else WHITE if side == "front" and j == 2 else shade(c, 1.05 if side != "down" else 0.75), 0.15)
    m.box("body", "targa", (-1, 1.0, 10.6), (2, 2, 1), lambda side, i, j, w, h: NIENTE if k else WHITE if side == "back" else BLACK, -0.2)
    d = dict(RIDERS[k % 4])
    d["trousers"] = [(70, 70, 74), (58, 66, 96), (52, 58, 84), (150, 130, 100)][k % 4]
    hands = axis(19.6) + 0.8
    persona(m, "driver", (0, 14.6, 1.6), ((4.9, 20.0, hands), (-4.9, 20.0, hands)), ((0.9, 3.2, -2.0), (-0.9, 3.2, 3.4)), shins=(6.0, 5.8), **d)
    casco(m, "driver", (0, 23.6, 1.6), ["#E6E6E2", "#2A2C30", "#3A6EA8", "#E6E6E2"][k % 4], stripe=c)
    return m


# ---------------------------------------------------------------- the three-wheeler

def bancarella(m):
    """What the street vendor carries: two rows of crates that lean outwards with their prices, his name along the sides, the scales, the horn on the roof, the umbrella for when he stops; and himself at the wheel."""
    persona(m, "venditore", (0, 6.3, -12.0), ((5.0, 16.4, -13.2), (-5.0, 16.4, -13.2)), elbows=0, skin="#C08C62", hair="#2C221C", shirt="#F2F0E8", vest=True, cap="#B8342C", moustache=True)
    WOOD, PLANK = old.WOOD, old.PLANK
    m.bone("load", (0, 9, 0), "body")
    m.box("load", "cassette_sotto", (-9, 9, -3), (18, 6, 21), lambda side, i, j, w, h: shade(PLANK if side == "up" or j % 3 == 2 or i % 7 == 0 else WOOD, 0.9))
    goods, red = list(old.GOODS), hexc("#B42A24")
    prices = ("1.50", "2.00", "1.20", "0.90", "2.50", "1.80")
    for s, side in ((1, "destra"), (-1, "sinistra")):
        row = m.bone("fila_" + side, (s * 0.5, 15, 0), "load", (0, 0, -s * 13))
        for n in range(3):
            q = n if s > 0 else 3 + n
            name, (fruit, light, _, *look) = goods[q], old.GOODS[goods[q]]
            x, z = (0.5 if s > 0 else -9.5), -3.5 + 7 * n
            old.crate(m, row, name, (x, 15, z), fruit, light, (), *look)
            skin, top = m.swatch(fruit), m.swatch(mix(fruit, light, 0.6))
            if look:  # long things lie side by side
                for a in range(3):
                    asta(m, row, name + "_frutto", [(x + 1.9 + 2.6 * a, 17.7, z + 1.0), (x + 2.0 + 2.6 * a, 18.0, z + 3.4), (x + 1.8 + 2.6 * a, 17.7, z + 6.0)], [0.6, 1.1, 0.8], top if a == 1 else skin, 6)
            else:
                for a, (bx, bz) in enumerate(((1.8, 1.7), (4.4, 1.9), (7.0, 1.6), (3.0, 4.2), (5.8, 4.3))):
                    palla(m, row, name + "_frutto", (x + bx, 17.9 + 0.2 * (a % 2), z + bz), 1.15, skin, light=top)
            tag, words = m.region(23, 13, lambda i, j, t=prices[q]: red if written(t, i - 3, j - 3, False, 0) else shade(red, 1.0) if i in (0, 22) or j in (0, 12) else (246, 242, 226)), s * 5.0
            a, b = (z + 6.4, z + 0.6) if s > 0 else (z + 0.6, z + 6.4)
            m.flat(row, "prezzo", [(words, 22.4, a), (words, 22.4, b), (words, 18.9, b), (words, 18.9, a)], tag, towards=(s * 400, 20, z))
            m.flat(row, "prezzo", [(words - s * 0.1, 22.4, b), (words - s * 0.1, 22.4, a), (words - s * 0.1, 18.9, a), (words - s * 0.1, 18.9, b)], m.where.setdefault("prezzo_dietro", m.swatch((226, 220, 200))), towards=(-s * 400, 20, z))
    green, name = (52, 112, 66), "FRUTTA E VERDURA"
    long_ = caratteri.larga(name)
    board = m.region(long_ + 8, 15, lambda i, j: green if j in (0, 1, 13, 14) or i in (0, 1, long_ + 6, long_ + 7) else (188, 40, 34) if caratteri.punto(name, i - 4, j - 4) else (246, 240, 222))
    for s in (1, -1):
        ends = (20, -5) if s > 0 else (-5, 20)
        m.flat("load", "insegna", [(s * 11.7, 15.4, ends[0]), (s * 11.7, 15.4, ends[1]), (s * 11.7, 8.6, ends[1]), (s * 11.7, 8.6, ends[0])], board, towards=(s * 400, 12, 8))
    chrome, steel, black = m.swatch(CHROME), m.swatch(STEEL), m.swatch(BLACK)
    m.box("load", "bilancia", (-3, 15, 14.5), (6, 3, 4), lambda side, i, j, w, h: (40, 60, 48) if side == "back" and j == 1 and 0 < i < w - 1 else (206, 60, 50) if side != "up" else CHROME)
    tornio(m, "load", "piatto", (0, 18.2, 16.4), (0, 1, 0), [(0, 1.0), (0.5, 3.4), (0.9, 3.8)], 12, chrome, (None, steel))
    # the horn he cries through
    asta(m, "load", "staffa", [(0, 26.4, -12.6), (0, 29.0, -12.6)], 0.5, black, 5)
    tornio(m, "load", "altoparlante", (0, 30.0, -9.8), (0, 0.06, -1), [(0, 1.7), (2.6, 1.7), (3.0, 1.1), (5.4, 1.6), (7.4, 2.9), (8.6, 4.6)], 12, m.region(12, 16, lambda i, j: shade((206, 208, 210), 1.1 - 0.02 * j)), (m.swatch((96, 98, 102)), None))
    tornio(m, "load", "altoparlante_dentro", (0, 30.0, -9.8), (0, 0.06, -1), [(8.55, 4.5), (7.3, 2.7), (5.6, 1.0)], 12, m.where.setdefault("bocca", m.region(12, 6, lambda i, j: shade((170, 172, 174), 1.0 - 0.1 * j))), hollow=True)
    m.disc("load", "altoparlante_dentro", cerchio((0, 30.35, -15.8), (0, 0.06, -1), 1.6), 12, m.swatch((64, 66, 70)), (0, 30, -9))
    # opened when he stops: eight slices, one white and one red, over their ribs
    m.bone("ombrellone", (0, 9, 17), "body")
    asta(m, "ombrellone", "asta", [(0, 8.6, 17.5), (0, 39.4, 17.5)], 0.5, m.swatch((226, 224, 218)), 6)
    cloth = [m.region(12, 16, lambda i, j, c=c: shade(c, 0.86 if j > 13 else 1.0 if 1 < i < 10 else 0.93)) for c in (hexc("#C23A32"), hexc("#F4EFE0"))]
    n = 16
    around = lambda r, y, q: (r * math.cos((q + 0.5) * 2 * math.pi / n), y, 17.5 + r * math.sin((q + 0.5) * 2 * math.pi / n))  # noqa: E731
    for q in range(n):
        region = cloth[(q // 2) % 2]
        a0, a1 = (0, 0.5) if q % 2 == 0 else (0.5, 1)
        for (r0, y0, v0), (r1, y1, v1) in (((0.4, 39.4, 0), (6.5, 38.4, 0.45)), ((6.5, 38.4, 0.45), (12.4, 35.6, 0.86)), ((12.4, 35.6, 0.86), (12.6, 33.8, 1))):
            for way in ((0, 60, 17.5), (0, 0, 17.5)):
                f = 0.0 if way[1] else -0.12
                m.quad("ombrellone", "telo", [around(r0, y0 + f, q), around(r0, y0 + f, q + 1), around(r1, y1 + f, q + 1), around(r1, y1 + f, q)], [region.at(a0, v0), region.at(a1, v0), region.at(a1, v1), region.at(a0, v1)],
                       **({"inside": (0, 30, 17.5)} if way[1] else {"towards": (0, 24, 17.5)}))


def motocarro(colour, k):
    """The three-wheeler: a small round cab over the one wheel in front, the pressed bed behind over the other two; what the street vendor carries is that of gen_veicoli."""
    m = Mesh(2301, 256, 512, 0.014)
    c = hexc(colour)
    m.bone("body", (0, 0, 0))
    paint, black, chrome, steel, rubber, card, cream = m.swatch(c), m.swatch(BLACK), m.swatch(CHROME), m.swatch(STEEL), m.swatch(PLASTIC), m.swatch(INSIDE), m.swatch(CREAM)
    r, front, rear, low, eaves = 4.0, -17.0, 12.0, 5.0, 25.4
    seam = shade(c, 0.66)
    shell = Guscio(m, [(0, -24.4), (3.6, -24.0), (6.6, -22.8), (8.8, -20.8), (9.9, -17.8)], [(10.1, -6.9), (9.0, -5.6), (0, -5.3)], lambda z: 10.1, low, eaves, lambda y: 1.0 * ((8.4 - y) / 3.4) ** 2 if y < 8.4 else 1.9 * max(0, (y - 14) / 11.4) ** 1.3,
                   lambda y: 4.6 * max(0, (y - 14.2) / 11.2) ** 1.05, stops=(-15, -11), over=9)
    glazed = lambda z, y: -15.6 < z < -8.4 and 15.3 < y < 23.6  # noqa: E731

    def side(hand, z, y):
        if glazed(z, y):
            return None
        if -16.3 < z < -7.8 and 14.7 < y < 24.2:
            return BLACK
        if (abs(z + 17.2) < 0.28 or abs(z + 7.2) < 0.28) and 6.4 < y < 24.8 or -17.2 < z < -7.2 and (abs(y - 6.4) < 0.28 or abs(y - 24.7) < 0.28):
            return seam
        if -10.2 < z < -8.0 and 12.2 < y < 13.2:
            return CHROME if y > 12.7 else shade(CHROME, 0.7)
        if 10.2 < y < 10.9:
            return shade(c, 1.2)
        return shade(PLASTIC, 0.9) if y < 5.8 else shade(c, 1.1 - 0.012 * (25 - y))

    def nose(a, y):
        x = abs(a)
        if 15.6 < y < 23.7 and x < 9.0 - 0.06 * (y - 15):
            return None
        if 15.0 < y < 24.3 and x < 9.9 - 0.06 * (y - 15):
            return BLACK
        if x < 3.0 and 7.2 < y < 9.4:
            return BLACK if int(y * 2) % 2 else shade(c, 0.8)
        if abs(x - 3.6) < 0.25 and 6.6 < y < 14:
            return shade(c, 0.86)
        if 10.2 < y < 10.9 and x > 9:
            return shade(c, 1.2)
        return shade(PLASTIC, 0.9) if y < 5.8 else shade(c, 1.1 - 0.012 * (25 - y))

    def back(a, y):
        x = abs(a)
        if 16.6 < y < 22.8 and x < 5.6:
            return None
        return BLACK if 16 < y < 23.4 and x < 6.2 else shade(c, 0.94)
    shell.walls(side, nose, back, (0, 0.12, 0.3, 0.45, 0.62, 0.8, 0.92, 1))
    shell.roof(m.region(40, 40, lambda i, j: shade(c, 0.94) if i % 10 in (0,) and 6 < i < 34 and 6 < j < 34 else shade(c, 1.12)), ((0.94, 0.7, 0.7), (0.7, 1.3, 1.8), (0, 1.6, 2.4)))
    m.bone("vetri", (0, 14, -14), "body")
    pane = m.region(40, 24, lambda i, j: SHINE if 34 < i * 1.2 + j < 40 else PANE, 0)
    shell.panes("vetri", -16.4, -7.8, 14.8, 24.2, pane)
    shell.screen("vetri", 9.8, 15.1, 24.2, pane, cuts=4)
    shell.screen("vetri", 6.0, 16.2, 23.2, pane, behind=True, cuts=1, tall=1, group="vetro_dietro")
    shell.lining(lambda z, y: None if glazed(z, y) else INSIDE, 6, 24.8, -0.8, -17.4, -7.0, levels=(0, 0.5, 1))
    for y, region, up in ((low + 0.1, black, False), (6.4, rubber, True)):
        shell.floor(y, region, up, 8.8, -22, -5.6)
    m.quad("body", "cielo", [(-6.8, 24.9, -15.6), (6.8, 24.9, -15.6), (7.4, 24.9, -7.6), (-7.4, 24.9, -7.6)], [cream.middle()] * 4, towards=(0, 0, -12))
    # -- lamps, wipers, mirrors, the bar before the wheel, the plate
    shell.patch("faro", 4.3, 8.5, 9.0, 12.6, fanale(m, "faro", 18, 15), 0.5, 3, chrome)
    amber = m.region(6, 4, lambda i, j: AMBER if 0 < i < 5 else shade(AMBER, 0.7), 0)
    shell.patch("freccia", 9.4, 12.2, 11.4, 13.2, amber, 0.4, 2, rubber)
    shell.bumper(0, shell.plan.along(-14.5), ((7.4, 0.1), (7.1, 0.9), (5.6, 0.9), (4.9, 0.2)), rubber, 7)
    asta(m, "body", "tergi", [(-5.4, 15.6, -24.0), (2.4, 17.0, -23.9)], [0.2, 0.12], black, 4)
    for s in (1, -1):
        specchio(m, "body", "specchio_" + ("destro" if s > 0 else "sinistro"), (s * 12.4, 17.2, -17.6), (2.4, 4.2), (s * 9.6, 18.6, -16.6), black)
    targa(m, "body", 0, 6.4, -25.45, -1, 5.6, 1.5)
    parafango(m, "body", "parafango_davanti", 0, 3.8, (front, r), 5.0, 12, 168, black, black, 6)
    g = sterzo(m, "sterzo", (0, 12, -14.8), 18)
    for s in (1, -1):
        asta(m, g, "forcella", [(s * 2.1, r, front), (s * 2.1, 7.4, front + 1)], 0.45, steel, 4)
    # -- inside: a handlebar, as these have, the bench, who drives
    asta(m, g, "piantone", [(0, 6.4, -16.6), (0, 15.6, -13.8)], 0.5, black, 6)
    asta(m, g, "manubrio", [(5.8, 16.3, -13.0), (2.4, 15.9, -13.9), (-2.4, 15.9, -13.9), (-5.8, 16.3, -13.0)], 0.36, chrome, 5)
    for s in (1, -1):
        asta(m, g, "manopola", [(s * 6.2, 16.35, -12.9), (s * 3.9, 16.1, -13.5)], 0.6, black, 6)
    plancia(m, "body", 8.4, ((14.4, -20.4), (15.0, -18.2), (12.6, -17.4), (9.0, -18.8)), (rubber, rubber, card))
    leather = (92, 62, 44)
    hide = m.region(16, 16, lambda i, j: shade(leather, 0.8 if i in (0, 15) else 1.1 if i % 4 == 1 else 0.97))
    cuscino(m, "body", "sedile", 0, 7.8, 6.4, 9.0, -13.4, -6.9, hide, m.swatch(shade(leather, 0.85)))
    cuscino(m, "body", "schienale", 0, 7.8, 8.6, 17.2, -8.4, -7.0, hide, m.swatch(shade(leather, 0.85)), 0.5)
    persona(m, "driver", (0, 7.6, -11.7), ((5.0, 16.4, -13.2), (-5.0, 16.4, -13.2)), elbows=0, **RIDERS[k % 4])
    # -- the frame under the bed, the axle, the tank, the exhaust
    for s in (1, -1):
        sbarra(m, "body", "telaio", (s * 3.6, 6.4, -6.0), (s * 3.6, 6.4, 19.2), 1.6, 1.9, black)
        sbarra(m, "body", "balestra", (s * 7.0, 5.2, 6.4), (s * 7.0, 5.2, 17.6), 1.2, 0.8, m.where.setdefault("balestra", m.region(4, 12, lambda i, j: shade(STEEL, 0.5 if i % 2 else 0.7))))
    asta(m, "body", "assale", [(-7.6, r, rear), (7.6, r, rear)], 0.8, black, 6)
    tornio(m, "body", "serbatoio", (6.6, 5.4, -3.6), (0, 0, 1), [(0, 1.6), (0.5, 2.1), (6.5, 2.1), (7, 1.6)], 8, steel, (steel, steel))
    asta(m, "body", "marmitta", [(-5.4, 4.6, 0), (-5.6, 3.4, 6.0), (-5.6, 3.4, 19.6)], 0.6, m.swatch(shade(STEEL, 0.8)), 6)
    # -- the bed: a floor of planks, pressed sides with a round edge, the tailgate with its hooks
    WOOD, PLANK = old.WOOD, old.PLANK
    m.box("body", "pianale", (-11, 7.6, -5), (22, 1, 25), lambda side_, i, j, w, h: shade(PLANK if i % 4 == 3 else WOOD, 0.94 + 0.05 * ((i // 4 + j // 7) % 2)) if side_ == "up" else shade(c, 0.5 if side_ == "down" else 0.84))

    def pressed(i, j, w):
        """A side of pressed sheet at two pixels to the unit: panels let in between ribs."""
        a, b = i % 12, j
        if 1 < a < 10 and 2 < b < 9:
            return shade(c, 0.86 if b == 3 or a == 2 else 1.0 if b < 8 and a < 9 else 1.14)
        return shade(c, 1.06)
    outside, inner = m.region(50, 12, lambda i, j: pressed(i, j, 50)), m.region(25, 6, lambda i, j: shade(c, 0.8 if i % 6 == 0 else 0.9))
    for s in (1, -1):
        m.flat("body", "sponda", [(s * 11.2, 14.8, 20), (s * 11.2, 14.8, -5), (s * 11.0, 8.4, -5), (s * 11.0, 8.4, 20)], outside, towards=(s * 400, 10, 8))
        m.flat("body", "sponda", [(s * 10.6, 14.8, -5), (s * 10.6, 14.8, 20), (s * 10.6, 8.6, 20), (s * 10.6, 8.6, -5)], inner, towards=(0, 11, 8))
        asta(m, "body", "sponda_orlo", [(s * 10.9, 14.9, -5.0), (s * 10.9, 14.9, 20.0)], 0.48, m.swatch(shade(c, 1.1)), 6)
        parafango(m, "body", "parafango_dietro", s * 9.5, 4.2, (rear, r), 5.0, 2, 172, rubber, black, 7, 0.4)
        lamp = posteriore(m, "fanalino", 7, 7)
        m.flat("body", "fanalino", [(s * 9.8, 7.4, 20.3), (s * 6.4, 7.4, 20.3), (s * 6.4, 5.2, 20.3), (s * 9.8, 5.2, 20.3)], lamp, towards=(s * 8, 6, 400))
        m.box("body", "fanalino_%d" % s, (s * 8.1 - 1.8, 5.0, 19.2), (4, 3, 1), lambda side_, i, j, w, h: PLASTIC if side_ != "back" else shade(PLASTIC, 0.8), -0.1)
    gate = m.region(44, 12, lambda i, j: CHROME if i in (4, 5, 38, 39) and 2 < j < 8 else pressed(i + 5, j, 44))
    m.flat("body", "ribalta", [(-11, 14.8, 20.2), (11, 14.8, 20.2), (11, 8.4, 20.2), (-11, 8.4, 20.2)], gate, towards=(0, 11, 400))
    m.flat("body", "ribalta", [(11, 14.8, 19.7), (-11, 14.8, 19.7), (-11, 8.6, 19.7), (11, 8.6, 19.7)], inner, towards=(0, 11, 0))
    asta(m, "body", "ribalta_orlo", [(-11.0, 14.9, 20.0), (11.0, 14.9, 20.0)], 0.48, m.where.setdefault("orlo", m.swatch(shade(c, 1.1))), 6)
    # the frame behind the cab, that keeps the load off it
    bars = m.region(40, 20, lambda i, j: shade(c, 0.95) if i in (0, 1, 38, 39) or j in (0, 1, 18, 19) or i % 6 < 1 else None)
    for z, way in ((-4.9, -400), (-4.7, 400)):
        m.flat("body", "testata", [(-10.6, 18.6, z), (10.6, 18.6, z), (10.6, 8.6, z), (-10.6, 8.6, z)], bars, towards=(0, 12, way))
    targa(m, "body", 0, 6.4, 20.2, 1, 5.6, 2.6)
    disc = lambda a, b: shade(c if k % 2 else (206, 200, 186), 0.6 if 0.55 < math.hypot(a, b) < 0.62 else 1.0) if math.hypot(a, b) < 0.86 else shade(STEEL, 0.9)  # noqa: E731
    road_wheel(m, "front_wheel", (0.01, r, front), r, 3.0, g, hub=(200, 200, 196), sides=14, key="ruota_davanti", drawn=disc)
    m.disc("front_wheel", "front_wheel_altro", ((-0.62, r, front), (0, 0, r * 0.64), (0, r * 0.64, 0)), 14, m.where["ruota_davanti"][1], (5, r, front))
    road_wheel(m, "wheel_rl", (-9.6, r, rear), r, 3.0, drawn=disc, sides=14)
    road_wheel(m, "wheel_rr", (9.6, r, rear), r, 3.0, drawn=disc, sides=14)
    bancarella(m)
    return m


# ---------------------------------------------------------------- the pick-up of the country

def telone_piccolo(m, c, k):
    """The canvas over the bed of a pick-up: three hoops, a little window behind, the strap along its edge; on those who come to help their name."""
    z0, z1, y0, y1 = 3.0, 39.6, 20.2, 32.0
    words = {2: "PROT. CIVILE", 3: "VOLONTARI"}.get(k)
    outline = lambda f, d: [(13.6, y0), (13.4 * f, 26.2), (12.0 * f, 30.0 - d), (8.6 * f, y1 - 0.5 - d), (0, y1 - d)]  # noqa: E731
    sections = [(z0, outline(1, 0)), (12.2, outline(0.97, 0.6)), (21.3, outline(1, 0)), (30.4, outline(0.97, 0.6)), (z1, outline(1, 0))]

    def side(i, j, hand):
        z, y = z0 + (i + 0.5) / 2, y1 - (j + 0.5) / 2
        if y < y0 + 1:
            return (206, 200, 178) if i % 5 else shade(c, 0.6)
        if words and lettera(words, z, y, z0 + 3.4, y1 - 3.6, hand, 2.3):
            return (244, 206, 48) if k == 2 else (250, 250, 246)
        near = min(abs(z - a) for a in (z0, 21.3, z1))
        return shade(c, 1.16 if near < 0.4 else 1.02 - 0.08 * min(1, near / 9))

    def back(i, j):
        x, y = (i + 0.5) / 2 - 13.6, y1 - (j + 0.5) / 2
        if abs(x) < 7 and 23.4 < y < 28:
            return (60, 70, 74) if abs(x) < 6.4 and 24 < y < 27.4 else shade(c, 0.7)
        return shade(c, 0.72 if abs(abs(x) - 9.4) < 0.4 or y < y0 + 1 else 0.96)
    rear, ahead = m.region(55, 24, back), m.swatch(shade(c, 0.84))
    for hand in (1, -1):
        region = m.region(74, 24, lambda i, j, hand=hand: side(i, j, hand))
        rows = [[(hand * x, y, z) for x, y in half] for z, half in sections]
        for r in range(len(rows) - 1):
            m.grid("body", "telone", rows[r:r + 2], lambda p, *_, region=region: region.at((p[2] - z0) / (z1 - z0), (y1 - p[1]) / (y1 - y0)), inside=(0, 24, (sections[r][0] + sections[r + 1][0]) / 2))
        for (z, half), cap, way in ((sections[0], ahead, -1), (sections[-1], rear, 1)):
            at = lambda p: cap.middle() if cap.w <= 4 else cap.at(0.5 + p[0] / 27.2, (y1 - p[1]) / (y1 - y0))  # noqa: E731
            for a, b in zip(half, half[1:]):
                four = [(hand * a[0], a[1], z), (hand * b[0], b[1], z), (0, b[1], z), (0, a[1], z)]
                m.quad("body", "telone", four, [at(p) for p in four], towards=(0, 26, z + 400 * way))


def fuoristrada(colour, k, vvf=False, telo=None):
    """The pick-up that climbs the tracks: a square bonnet, a cab for two, the open bed. The volunteers of the fires and the foresters carry the small tank with its reel and the light on the roof; the farmers a crate, a can
    and a rope: what one livery has not is drawn with nothing. vvf is that of the fire brigade, with the blue lamps; telo (the colour of a canvas, the livery) that of phase 28, with the bed closed (tools/mezzi_militari.py)."""
    m = Mesh(2350, 512, 512, 0.012)
    c = hexc(colour)
    aib = (k < 2 or vvf) and not telo
    aiuto = telo and telo[1] > 1
    m.bone("body", (0, 0, 0))
    paint, black, chrome, steel, rubber, card, cream, under = m.swatch(c), m.swatch(BLACK), m.swatch(CHROME), m.swatch(STEEL), m.swatch(PLASTIC), m.swatch(INSIDE), m.swatch(CREAM), m.swatch((34, 34, 37))
    r, front, rear, low = 6.0, -25.0, 25.0, 7.6
    band = hexc("#F0C62A") if k == 0 and not vvf else (240, 240, 236)
    white, seam = (238, 238, 234), shade(c, 0.62)
    top = lambda z: 18.4 + 1.8 * smooth((z + 43) / 16) if z < -22 else 20.6  # noqa: E731
    body = Guscio(m, [(0, -43.6), (6.0, -43.4), (10.6, -42.6), (13.0, -41.0), (14.3, -38.4)], [(14.3, 38.6), (13.7, 39.8), (12.4, 40.4), (0, 40.6)], lambda z: 14.6, low, top,
                  lambda y: 1.0 * ((11.6 - y) / 4) ** 2 if y < 11.6 else 0.7 * max(0, (y - 14) / 6.6) ** 2, axles=(front, rear), wheel=r, reach=7.5, stops=(-30, -22, -6, 2.4, 12), over=10, depth=5.4)

    def flank(hand, z, y):
        near = min(math.hypot(z - front, y - r), math.hypot(z - rear, y - r))
        if near < 8.9:
            return shade(PLASTIC, 1.1 if near > 8.4 else 0.9)  # the plastic round the wheels
        if y < 9.4:
            return shade(PLASTIC, 0.95)
        for z_ in (-22.6, -0.6):
            if abs(z - z_) < 0.28 and y > 9.6:
                return seam
        if -22.6 < z < -0.6 and abs(y - 9.8) < 0.28 or abs(z - 2.0) < 0.28:
            return seam
        words = None if telo else "VV.F. 115" if vvf else "AIB" if k == 0 else "FORESTALE" if k == 1 else None
        if aiuto and 10.8 < y < 12.8:
            return (244, 206, 48)
        if vvf and (lettera(words, z, y, 7.0, 18.8, hand) or lettera("AIB", z, y, -15.4, 17.6, hand)):
            return white
        if words == "AIB" and lettera(words, z, y, -15.4, 17.6, hand):
            return white
        if words == "FORESTALE" and lettera(words, z, y, 4.4, 18.6, hand, 2.3):
            return white
        if aib and 10.8 < y < 12.8:
            return band
        if 3.4 < z < 38 and (abs(y - 19.4) < 0.28 or abs(y - 14.6) < 0.28 and not words):
            return shade(c, 0.84)
        return shade(c, 1.1 - 0.013 * (20 - y))

    def nose(a, y):
        x = abs(a)
        if x < 8.0 and 11.0 < y < 16.4:
            return shade(PLASTIC, 1.4) if x > 7.5 or y > 15.9 or y < 11.5 else BLACK if int(y * 2) % 3 else shade(PLASTIC, 1.15)
        return shade(PLASTIC, 0.95) if y < 9.4 else shade(c, 1.06 - 0.01 * (20 - y))

    def tail(a, y):
        x = abs(a)
        if x < 11.2 and (abs(y - 11.4) < 0.28 or abs(x - 11) < 0.28 and y > 11.4):
            return seam
        if x < 2.2 and 16.4 < y < 18:
            return BLACK
        return shade(PLASTIC, 0.95) if y < 9.4 else shade(c, 1.0 - 0.01 * (20 - y))
    body.walls(flank, nose, tail, (0, 0.12, 0.35, 0.6, 0.85, 1))
    body.cofano(m.region(58, 42, lambda i, j: seam if abs(abs(i - 28.5) - 23) < 0.6 else shade(c, 0.88) if abs(abs(i - 28.5) - 10) < 0.6 and 4 < j < 36 else BLACK if j < 2 and 14 < i < 43 else shade(c, 1.09)), -22)
    body.arches(under, rubber, 1.1)
    # -- the bed: its floor, the walls one sees from inside, a rail along the edge
    ribs = m.region(26, 36, lambda i, j: shade((78, 82, 86), 1.16 if i % 4 == 0 else 0.92))
    m.flat("body", "cassone", [(12.8, 11.4, 2.6), (-12.8, 11.4, 2.6), (-12.8, 11.4, 39.4), (12.8, 11.4, 39.4)], ribs, towards=(0, 400, 20))
    wall = m.region(37, 9, lambda i, j: shade(c, 0.78 if i % 9 else 0.68))
    for s in (1, -1):
        m.flat("body", "cassone", [(s * 12.9, 20.6, 2.6), (s * 12.9, 20.6, 39.4), (s * 12.9, 11.4, 39.4), (s * 12.9, 11.4, 2.6)], wall, towards=(0, 16, 20))
        m.quad("body", "cassone_orlo", [(s * 12.9, 20.6, 2.6), (s * 13.95, 20.6, 2.6), (s * 13.7, 20.6, 39.6), (s * 12.9, 20.6, 39.4)], [m.where.setdefault("orlo", m.swatch(PLASTIC)).middle()] * 4, towards=(0, 400, 20))
        m.quad("body", "cassone_passaruota", [(s * 12.9, 14.4, rear - 7), (s * 12.9, 14.4, rear + 7), (s * 9.0, 14.4, rear + 7), (s * 9.0, 14.4, rear - 7)], [paint.middle()] * 4, towards=(0, 400, rear))
        m.quad("body", "cassone_passaruota", [(s * 9.0, 14.4, rear - 7), (s * 9.0, 14.4, rear + 7), (s * 9.0, 11.4, rear + 7), (s * 9.0, 11.4, rear - 7)], [paint.middle()] * 4, towards=(0, 13, rear))
        for z, way in ((rear - 7, -400), (rear + 7, 400)):
            m.quad("body", "cassone_passaruota", [(s * 12.9, 14.4, z), (s * 9.0, 14.4, z), (s * 9.0, 11.4, z), (s * 12.9, 11.4, z)], [paint.middle()] * 4, towards=(0, 13, way))
    for z, way in ((39.4, -400), (2.7, 400)):
        m.flat("body", "cassone", [(12.9, 20.6, z), (-12.9, 20.6, z), (-12.9, 11.4, z), (12.9, 11.4, z)], wall, towards=(0, 16, way))
    m.quad("body", "cassone_orlo", [(12.9, 20.6, 39.4), (-12.9, 20.6, 39.4), (-12.4, 20.6, 40.4), (12.4, 20.6, 40.4)], [m.where["orlo"].middle()] * 4, towards=(0, 400, 40))
    # -- the cab
    base, eaves = 20.4, 31.0
    ahead, astern = (lambda y: -23.4 + (y - base) * 0.66), (lambda y: 2.2 - (y - base) * 0.1)

    def pillars(z, y):
        a, b = z - ahead(y), astern(y) - z
        if a < 1.5 or b < 1.3 or y > 30.1:
            return shade(c, 1.04)
        return BLACK if y < base + 0.7 or y > 29.4 or a < 2.2 or b < 2.0 or -5.0 < z < -3.2 else None
    cab = Abitacolo(m, c, base, eaves, ahead, astern, lambda y: 13.9 - 2.0 * ((y - base) / (eaves - base)) ** 1.25, pillars, (1.1, 0.3))
    cab.screen("parabrezza", False, ((-9.6, 8.4), (0.4, 8.4)), dark=black)
    cab.screen("lunotto", True, frame=(4, 3, 6, 4))
    cab.roof(m.region(48, 34, lambda i, j: shade(c, 0.92) if i % 8 == 0 and 6 < i < 42 and 5 < j < 29 else shade(c, 1.1)), 1.3, 0.35, cream)
    plancia(m, "cabin", 12.6, ((20.6, -23.0), (21.6, -20.2), (19.4, -18.8), (15.4, -20.0)), (rubber, rubber, card))
    wheel_at = (-6.2, 20.4, -17.8)
    volante(m, wheel_at, 3.5, "cabin", -30)
    body.floor(low + 0.1, under, False, 12.8, -42, 40)
    body.floor(11.0, under, True, 12.6, -22, 2.0)
    for s in (1, -1):
        m.quad("body", "pannello", [(s * 13.3, 20.4, -22), (s * 13.3, 20.4, 1.8), (s * 13.2, 11, 1.8), (s * 13.2, 11, -22)], [card.middle()] * 4, towards=(0, 15, -10))
    m.quad("body", "parete_dentro", [(-13, 20.4, 2.0), (13, 20.4, 2.0), (13, 11, 2.0), (-13, 11, 2.0)], [card.middle()] * 4, towards=(0, 15, -10))
    m.quad("body", "paratia", [(-13, 20.4, -22.4), (13, 20.4, -22.4), (13, 11, -22.4), (-13, 11, -22.4)], [black.middle()] * 4, towards=(0, 15, 0))
    cloth = hexc(("#4C5058", "#5C6A4E", "#6A6258", "#54606C")[k])
    fabric, edge = m.region(16, 16, lambda i, j: shade(cloth, 0.8 if i in (0, 15) else 1.08 if i % 4 == 1 else 0.97)), m.swatch(shade(cloth, 0.86))
    for name, s in (("destro", 1), ("sinistro", -1)):
        cuscino(m, "cabin", "sedile_" + name, s * 6.4, 4.4, 11.6, 14.4, -14.6, -6.4, fabric, edge)
        cuscino(m, "cabin", "schienale_" + name, s * 6.4, 4.3, 13.8, 24.4, -7.2, -5.0, fabric, edge, 1.4)
        cuscino(m, "cabin", "poggiatesta_" + name, s * 6.4, 2.2, 24.6, 27.4, -5.6, -4.3, fabric, edge, 0.3)
        specchio(m, "cabin", "specchio_" + name, (s * 16.6, 22.6, -20.0), (4.0, 3.6), (s * 13.6, 21.2, -20.4), rubber)
    # -- lamps, bumpers, plates, steps, the hook, the exhaust
    body.patch("faro", 9.0, 14.0, 12.2, 16.2, fanale(m, "faro", 22, 16), 0.45, 3, chrome)
    body.patch("freccia", 14.6, 17.8, 12.4, 15.8, m.region(7, 7, lambda i, j: AMBER if 0 < j < 6 and 0 < i < 6 else shade(AMBER, 0.75), 0), 0.4, 2, rubber)
    whole = body.plan.at[-1]
    body.patch("stop", whole - 15.4, whole - 12.4, 12.0, 19.0, posteriore(m, "stop", 7, 14), 0.4, 2, rubber)
    plastic = m.region(8, 12, lambda i, j: shade(PLASTIC, 1.2 if j == 0 else 0.8 if j > 9 else 1.0))
    body.bumper(0, body.plan.along(-34.6), ((11.0, 0.1), (10.6, 1.8), (7.4, 1.8), (6.2, 0.3)), rubber, 8, picture=plastic)
    body.bumper(body.plan.along(35.0), whole, ((10.4, 0.1), (10.0, 1.5), (7.8, 1.5), (6.8, 0.3)), rubber, 7, picture=plastic)
    targa(m, "body", 0, 9.0, -45.6, -1, 10, 2.1)
    targa(m, "body", 0, 9.0, 42.3, 1, 10, 2.1)
    for s in (1, -1):
        asta(m, "body", "pedana", [(s * 14.2, 7.0, -15.6), (s * 15.0, 6.6, -13), (s * 15.0, 6.6, 11), (s * 14.2, 7.0, 13.6)], 0.62, black, 6)
        asta(m, "body", "assale", [(0, r, front if s < 0 else rear), (s * 9, r, front if s < 0 else rear)], 0.8, black, 5)
    grip = m.region(6, 3, lambda i, j: shade(PLASTIC, 1.3 if j == 0 else 0.9), 0)
    at = body.plan.along(-3.6)
    body.patch("maniglia", at - 1.8, at + 1.4, 17.4, 18.5, grip, 0.55, 1, rubber)
    asta(m, "body", "scarico", [(8.6, 6.8, 30), (9.4, 6.4, 41.4)], 0.62, steel, 6)
    # -- the snorkel of who goes through water and dust, the bar behind the cab
    asta(m, "cabin", "presa_aria", [(14.8, 16.6, -26.0), (15.2, 20.6, -23.6), (14.2, 29.6, -17.6), (14.0, 32.4, -16.6)], [0.7, 0.75, 0.75, 0.95], black, 6)
    asta(m, "body", "arco", [(12.2, 20.6, 5.0), (11.8, 30.6, 4.6), (9.6, 32.0, 4.6), (-9.6, 32.0, 4.6), (-11.8, 30.6, 4.6), (-12.2, 20.6, 5.0)], 0.62, black, 6)
    # -- what they carry: the module of the fires, or the things of the fields
    with_, without = (lambda colour_: colour_ if aib else NIENTE), (lambda colour_: NIENTE if aib or telo else colour_)  # noqa: E731
    tank = (240, 206, 60) if k == 0 or vvf else (224, 226, 222)
    side_ = m.region(36, 24, lambda i, j: with_(shade(tank, 0.86 if j % 8 == 0 else 1.0 + 0.05 * (j < 4))))
    dark_tank, ends = m.region(4, 4, with_(shade(tank, 0.9))), m.region(20, 24, lambda i, j: with_(shade(tank, 0.86 if j % 8 == 0 else 0.96)))
    ring = lambda z, w: [(z, [(w, 12.0), (w + 0.5, 13.0), (w + 0.5, 22.4), (w - 1.6, 24.4), (0, 24.6)])]  # noqa: E731
    carena(m, "body", "serbatoio", ring(5.4, 9.2) + ring(6.4, 9.8) + ring(21.6, 9.8) + ring(22.6, 9.2), side_, (ends, ends), (5.4, 22.6, 12, 24.6))
    tornio(m, "body", "tappo", (0, 24.2, 13.6), (0, 1, 0), [(0, 2.6), (1.4, 2.6), (1.5, 2.2)], 10, m.region(4, 4, with_((40, 42, 46))), (None, m.region(4, 4, with_((60, 62, 68)))))
    hose = m.region(8, 12, lambda i, j: with_(shade((206, 60, 44), 0.72 if j % 2 else 1.0)))
    reel = m.region(20, 20, lambda i, j: with_((196, 44, 38) if math.hypot(i - 9.5, j - 9.5) < 3 else (58, 60, 64) if 7.6 < math.hypot(i - 9.5, j - 9.5) or abs(i - 9.5) < 1 or abs(j - 9.5) < 1 else (90, 92, 98)) if math.hypot(i - 9.5, j - 9.5) < 10 else NIENTE)
    tornio(m, "body", "naspo", (-7.6, 18.6, 30.4), (1, 0, 0), [(0, 5.6), (0.5, 5.6), (0.5, 4.2), (13.0, 4.2), (13.0, 5.6), (13.5, 5.6)], 12, hose, (reel, reel))
    m.box("body", "pompa", (6.6, 12, 26), (5, 6, 9), lambda side, i, j, w, h: with_(shade((150, 40, 34), 1.1 if side == "up" else 0.8 if j % 2 and 1 < i < w - 2 else 1.0)))
    if vvf:
        for name, x in (("lampo_destro", 1), ("lampo_sinistro", -9)):
            m.bone(name, (x + 4, 33, -9), "body")
            m.box(name, name + "_acceso", (x, 32, -11), (8, 3, 4), lambda side, i, j, w, h: (60, 62, 68) if side == "down" or j == h - 1 else BLUE_SPARK if side != "up" and i % 5 == 2 and j == 0 else BLUE)
            m.box("body", name + "_spento", (x, 32, -11), (8, 3, 4), lambda *_: (36, 58, 120), -0.15)
        m.box("body", "barra", (-1, 32, -11), (2, 3, 4), lambda *_: (226, 228, 230))
    else:
        on = (lambda colour_: colour_ if aib or aiuto else NIENTE)  # noqa: E731
        tornio(m, "body", "lampeggiante", (0, 32.2, -9.4), (0, 1, 0), [(0, 1.6), (0.4, 2.2), (2.4, 1.9), (3.0, 0.8)], 10, m.region(20, 5, lambda i, j: on((255, 206, 120, 254) if i % 5 == 1 and j < 3 else AMBER), 0), (None, m.region(4, 4, on(AMBER), 0)))
    if telo:
        telone_piccolo(m, *telo)
    crate = lambda side, i, j, w, h: without(shade((96, 132, 60), 0.8 + 0.4 * ((i * 5 + j * 3) % 7) / 7) if side == "up" else old.WOOD if j % 3 != 2 else old.PLANK)  # noqa: E731
    m.box("body", "cassetta", (-11, 11.5, 5), (12, 7, 10), crate)
    m.box("body", "tanica", (4, 11.5, 7), (5, 9, 7), lambda side, i, j, w, h: without(shade((60, 104, 150), 1.1 if side == "up" else 0.8 if side in ("right", "left") and (i == j or i == w - 1 - j) else 0.98)))
    m.box("body", "tanica_tappo", (5, 20.4, 8), (2, 1, 2), lambda *_: without((200, 60, 44)))
    rope = m.region(16, 6, lambda i, j: without(shade((198, 168, 112), 1.0 if (i + j) % 3 else 0.74)))
    for n in range(2):
        tornio(m, "body", "corda", (-4.0, 11.5 + 1.2 * n, 29.0), (0, 1, 0), [(0.6, 2.2), (0, 3.2), (0.6, 4.2), (1.2, 3.2), (0.6, 2.2)], 10, rope)
    persona(m, "driver", (-6.3, 14.2, -9.6), grips(wheel_at, 3.5, -30), **{**RIDERS[k % 4], "shirt": "#24303E" if vvf else (("#6A7150", "#5E6547", "#E2CE3A", "#D9762B") if telo else ("#E2CE3A", "#5E7A4A", "#B84A3A", "#7A8FB0"))[k]})
    rim = lambda a, b: BLACK if math.hypot(a, b) < 0.9 and abs(math.remainder(math.atan2(b, a), math.pi / 3)) > 0.27 and 0.4 < math.hypot(a, b) < 0.74 else shade((168, 172, 176), 0.6 if math.hypot(a, b) > 0.92 else 1.0 - 0.1 * b if math.hypot(a, b) > 0.2 else 0.7)  # noqa: E731
    knobs = lambda i, j: shade(TREAD, 0.55) if (i % 4 == 0) != (j in (2, 3) and i % 4 == 2) else TYRE  # noqa: E731
    for name, x, z in (("wheel_fl", -12.4, front), ("wheel_fr", 12.4, front), ("wheel_rl", -12.4, rear), ("wheel_rr", 12.4, rear)):
        road_wheel(m, name, (x, r, z), r, 4.6, drawn=rim, tread=knobs, rim=0.62)
    return m


# ---------------------------------------------------------------- the tractor

def trattore(colour, k):
    """A small tractor of the vineyards with its trailer: the narrow bonnet, the big wheels behind with their lugs, the bar over the seat, a farmer with the straw hat; the older ones have lost their shine."""
    m = Mesh(2320, 512, 512, 0.02)
    c, worn, straw = hexc(colour), k in (1, 3), hexc("#E0BE74")
    m.bone("body", (0, 0, 0))

    def coat(f, i=0, j=0):
        """The paint, with the rust that comes through it on the older ones."""
        base = shade(c, f)
        return mix(base, (126, 82, 54), 0.6) if worn and math.sin(i * 12.9 + j * 78.2) * 43758.5 % 1 > 0.9 else base
    paint, black, chrome, steel, iron = m.swatch(c), m.swatch(BLACK), m.swatch(CHROME), m.swatch(STEEL), m.swatch((60, 62, 66))
    dark = m.swatch(shade(c, 0.72))
    # -- the bonnet, that rises towards the driver, with the grille in front and the slits on the sides
    box_ = lambda w, y0, y1: [(w - 0.6, y0), (w, y0 + 1.4), (w, y1 - 2.4), (w - 0.9, y1 - 0.7), (w - 2.4, y1), (0, y1 + 0.3)]  # noqa: E731
    sections = [(-31.4, box_(3.9, 16.6, 23.4)), (-30.4, box_(4.7, 15.8, 24.4)), (-18, box_(5.2, 15.6, 25.4)), (-6, box_(5.5, 15.4, 26.2))]

    def flank(i, j):
        z, y = -31.4 + (i + 0.5) / 2, 26.6 - (j + 0.5) / 2
        if -24 < z < -12 and 18 < y < 22.4:
            return BLACK if i % 3 else coat(0.8, i, j)
        if 23.2 < y < 24.2 and z > -29:
            return mix(WHITE, c, 0.4) if worn else WHITE
        return coat(1.1 - 0.02 * (26 - y), i, j)

    def grille(i, j):
        x, y = abs((i + 0.5) / 3 - 4), 23.8 - (j + 0.5) / 3
        return coat(1.05, i, j) if x > 3.0 or y > 22.7 or y < 17.4 else BLACK if j % 2 else (84, 86, 90)
    m.where["fianco"] = m.region(51, 22, flank)
    carena(m, "body", "cofano", sections, m.where["fianco"], (m.region(24, 22, grille), dark), (-31.4, -6, 15.6, 26.6))
    # -- the engine under it, the gearbox, the axles, the ballast
    block = m.region(40, 18, lambda i, j: (52, 54, 58) if i % 9 == 0 or j in (0, 17) else (104, 106, 110) if (i // 9 + j // 6) % 2 else (84, 86, 90))
    end = m.region(16, 18, lambda i, j: (70, 72, 76) if 2 < i < 13 and 3 < j < 14 else (52, 54, 58))
    carena(m, "body", "motore", [(-27, [(3.0, 7.4), (4.0, 9.4), (4.0, 15.8), (0, 15.8)]), (-5, [(3.4, 7.4), (4.4, 9.4), (4.4, 15.8), (0, 15.8)])], block, (end, end), (-27, -5, 7.4, 15.8))
    m.quad("body", "motore", [(3.0, 7.4, -27), (-3.0, 7.4, -27), (-3.4, 7.4, -5), (3.4, 7.4, -5)], [iron.middle()] * 4, towards=(0, -400, -14))
    carena(m, "body", "cambio", [(-5, [(3.6, 8.0), (5.0, 10.0), (5.0, 15.0), (3.8, 16.4), (0, 16.6)]), (14, [(4.2, 8.0), (5.6, 10.0), (5.6, 15.8), (4.2, 17.2), (0, 17.4)])], iron, (iron, iron))
    for s in (1, -1):
        tornio(m, "body", "filtro", (s * 4.9, 9.0, -20 if s > 0 else -11), (0, 1, 0), [(0, 1.0), (0.4, 1.4), (4.6, 1.4), (5.0, 0.9)], 8, m.where.setdefault("filtro", m.swatch((198, 170, 70))), (black, black))
        asta(m, "body", "assale", [(0, 8.6, -19.5), (s * 5.4, 8.2, -19.5), (s * 7.2, 7.0, -19.5)], [1.3, 1.1, 1.3], iron, 6)
        tornio(m, "body", "assale_dietro", (s * 4, 12, 8.5), (s, 0, 0), [(0, 3.4), (2.4, 2.6), (5.4, 2.4), (5.6, 3.2), (6.4, 3.2)], 10, iron)
        asta(m, "body", "tirante", [(s * 5.0, 9.2, -8), (s * 7.4, 8.0, -18)], 0.3, steel, 4)
    ballast = m.region(20, 12, lambda i, j: shade((72, 74, 78), 0.7 if i % 4 == 0 else 1.0))
    carena(m, "body", "zavorra", [(-35, [(4.4, 8.8), (4.8, 10), (4.8, 13), (4.0, 14.2), (0, 14.2)]), (-31, [(4.8, 8.2), (5.2, 10), (5.2, 14), (4.4, 15.2), (0, 15.2)])], ballast, (ballast, None))
    # -- the exhaust with its cap, the lamps in their pods, the battery box
    tornio(m, "body", "marmitta", (3.4, 25.2, -20), (0, 1, 0), [(0, 0.7), (0.6, 1.5), (6.4, 1.5), (7.2, 0.8), (14, 0.8)], 8, m.region(12, 28, lambda i, j: mix((112, 104, 98), (126, 82, 54), 0.5 if (i * 7 + j * 5) % 11 < 3 else 0.1)), (None, black))
    m.box("body", "scarico_tappo", (2.4, 39.6, -20.4), (2, 1, 3), plain((60, 58, 56)), -0.2)
    lamp = fanale(m, "faro", 14, 14, ring=(60, 62, 66))
    for s in (1, -1):
        asta(m, "body", "faro_staffa", [(s * 4.6, 20.6, -26.6), (s * 7.2, 20.8, -27)], 0.4, black, 4)
        tornio(m, "body", "faro", (s * 7.4, 20.8, -25.6), (0, 0, -1), [(0, 0.7), (1.0, 1.7), (2.8, 1.9)], 10, dark, (black, None))
        m.disc("body", "faro", ((s * 7.4, 20.8, -28.4), (1.9, 0, 0), (0, 1.9, 0)), 10, lamp, (0, 20, -20))
    # -- where one sits: the boards for the feet, the round guards of the wheels, the seat on its spring, the wheel, the levers
    mesh_ = m.region(12, 24, lambda i, j: (98, 100, 104) if (i + j) % 2 else (76, 78, 82))
    for s in (1, -1):
        m.flat("body", "pedana", [(s * 10, 12.2, -8), (s * 4, 12.2, -8), (s * 4, 12.2, 3), (s * 10, 12.2, 3)], mesh_, towards=(s * 7, 400, 0))
        m.flat("body", "pedana", [(s * 10, 11.7, -8), (s * 4, 11.7, -8), (s * 4, 11.7, 3), (s * 10, 11.7, 3)], black, towards=(s * 7, -400, 0))
        guard = m.where.setdefault("guardia", m.region(20, 14, lambda i, j: coat(1.12 if j in (6, 7) else 1.0 if 1 < j < 12 else 0.84, i, j)))
        parafango(m, "body", "parafango", s * 12.7, 8.0, (8.5, 12.0), 13.3, 12, 158, guard, black, 10, 0, 0.25)
        inner = [(s * 8.6, y, z) for z, y in arco((8.5, 12.0), 13.3, 12, 158, 10)]
        side_ = m.where.setdefault("guancia", m.region(30, 30, lambda i, j: coat(0.92 if (i - 15) ** 2 + (j - 28) ** 2 < 420 else 1.02, i, j)))
        for a, b in zip(inner, inner[1:]):
            m.quad("body", "parafango_fianco", [a, b, (b[0], 14.6, b[2]), (a[0], 14.6, a[2])], [side_.at((p[2] + 5) / 27, (26 - p[1]) / 14) for p in (a, b, (b[0], 14.6, b[2]), (a[0], 14.6, a[2]))], towards=(0, 18, 8))
        m.flat("body", "fanalino", [(s * 15.4, 24.6, 19.6), (s * 11.4, 24.6, 19.6), (s * 11.4, 22.6, 20.0), (s * 15.4, 22.6, 20.0)], m.where.setdefault("fanalino", m.region(8, 4, lambda i, j: AMBER if i < 3 else RED if j < 3 else (238, 236, 228), 0)), towards=(s * 13, 22, 400))
        asta(m, "body", "leva", [(s * 5.0, 15.6, 0.4), (s * 6.2, 21.6, -1.0)], 0.28, steel, 4)
        m.box("body", "leva_pomo_%d" % s, (s * 6.2 - 0.5, 21.2, -1.5), (1, 1, 1), lambda *_: (196, 44, 36), 0.12)
    hide = m.region(16, 16, lambda i, j: shade((54, 54, 58), 0.7 if i in (0, 15) or (i, j) in ((5, 6), (6, 6), (6, 7)) else 1.15 if i % 4 == 1 else 0.98))
    asta(m, "body", "molla", [(0, 15.6, 7.6), (0, 17.8, 8.0)], 1.4, black, 8)
    cuscino(m, "body", "sedile", 0, 5.0, 17.6, 19.8, 2.4, 10.6, hide, black)
    cuscino(m, "body", "schienale", 0, 4.8, 19.4, 26.0, 10.0, 11.8, hide, black, 0.6)
    plancia(m, "body", 4.4, ((25.8, -6.2), (27.4, -4.8), (24.4, -3.8), (20, -4.6)), (black, black, iron))
    wheel_at = (0, 28.0, -1.6)
    asta(m, "body", "piantone", [(0, 22.4, -5.4), wheel_at], 0.45, black, 6)
    volante(m, wheel_at, 3.9, "body", -58)
    # -- the bar over the seat with the lamp that turns, the plate, the hitch
    asta(m, "body", "arco", [(7.6, 16.4, 14.6), (7.6, 43.0, 15.4), (6.0, 45.6, 15.5), (-6.0, 45.6, 15.5), (-7.6, 43.0, 15.4), (-7.6, 16.4, 14.6)], 1.0, dark, 6)
    tornio(m, "body", "girofaro", (0, 46.4, 15.5), (0, 1, 0), [(0, 1.3), (0.4, 1.7), (2.4, 1.4), (3.0, 0.5)], 8, m.region(12, 4, lambda i, j: (255, 206, 120, 254) if i % 4 == 1 else AMBER, 0), (black, None))
    m.flat("body", "targa", [(-4, 28.6, 16.2), (4, 28.6, 16.2), (4, 25.4, 16.2), (-4, 25.4, 16.2)], m.region(16, 7, lambda i, j: (60, 60, 60) if 1 < j < 5 and i % 4 in (1, 2) else (222, 184, 52), 0), towards=(0, 27, 400))
    asta(m, "body", "gancio", [(0, 8.8, 13), (0, 8.6, 20.6)], 1.0, iron, 6)
    # -- the wheels: the small ones with ribs, the big ones with lugs that stand out
    cream = (222, 214, 196)

    def dish(a, b):
        far = math.hypot(a, b)
        bolt = min(math.hypot(a - 0.32 * math.cos(n * math.pi / 3), b - 0.32 * math.sin(n * math.pi / 3)) for n in range(6))
        return shade(cream, 0.72) if far > 0.94 else shade(cream, 1.04) if far > 0.74 else shade(cream, 0.6) if bolt < 0.07 else coat(1.0, a * 9, b * 9) if far < 0.2 else shade(cream, 0.86 + 0.1 * (-b))
    for name, x in (("wheel_fl", -9.5), ("wheel_fr", 9.5)):
        road_wheel(m, name, (x, 7, -19.5), 7, 4.6, drawn=dish, key="ruota_piccola", tread=lambda i, j: shade(TYRE, 0.7) if j in (1, 4) else TYRE, rim=0.6, deep=1.2)
    for name, x in (("wheel_rl", -12.7), ("wheel_rr", 12.7)):
        road_wheel(m, name, (x, 12, 8.5), 11.4, 7.0, drawn=dish, key="ruota_grande", tread=lambda i, j: shade(TYRE, 0.82), rim=0.62, deep=1.8, sides=20)
        lug, flank_ = m.where["ruota_grande"][2], m.where["ruota_grande"][3]
        n = 16
        for q in range(n):
            for s in (1, -1):
                t0, t1 = (q + (0.0 if s > 0 else 0.5)) * 2 * math.pi / n, (q + (0.0 if s > 0 else 0.5) + 0.62) * 2 * math.pi / n
                spot = lambda off, t, r: (x + off, 12 + r * math.sin(t), 8.5 + r * math.cos(t))  # noqa: E731
                wide = 0.17
                a, b = [(s * 0.2, t0), (s * 3.3, t1)], []
                up = [spot(a[0][0], a[0][1] - wide, 12), spot(a[1][0], a[1][1] - wide, 11.9), spot(a[1][0], a[1][1] + wide, 11.9), spot(a[0][0], a[0][1] + wide, 12)]
                low = [spot(a[0][0], a[0][1] - wide, 11.2), spot(a[1][0], a[1][1] - wide, 11.0), spot(a[1][0], a[1][1] + wide, 11.0), spot(a[0][0], a[0][1] + wide, 11.2)]
                mid = spot(s * 1.7, (t0 + t1) / 2, 11.2)
                m.quad(name, name + "_tasselli", up, [lug.middle()] * 4, inside=mid)
                for e, f_ in ((0, 1), (2, 3)):
                    m.quad(name, name + "_tasselli", [up[e], up[f_], low[f_], low[e]], [flank_.middle()] * 4, inside=mid)
    d = RIDERS[(k + 1) % 4]
    persona(m, "driver", (0, 20, 7.0), grips(wheel_at, 3.9, -58), ((6.4, 12.3, -3.6), (-6.4, 12.3, -3.6)), skin=d["skin"], hair=d["hair"], shirt=["#B5483C", "#4A6C96", "#C8B48A", "#5E7A4A"][k], moustache=k % 2 == 0, trousers=(78, 66, 52), shoe=(70, 52, 38))
    m.box("driver", "driver_paglia", (-4, 34, 3), (8, 4, 8), lambda side, i, j, w, h: None if side == "down" else (150, 60, 44) if side != "up" and j == 2 else shade(straw, 0.88 if (i + j) % 3 == 0 else 1.04), 0.4)
    brim = m.region(24, 24, lambda i, j: shade(straw, 0.84 if int(math.hypot(i - 11.5, j - 11.5)) % 2 else 1.02) if math.hypot(i - 11.5, j - 11.5) < 12 else None)
    for y, way in ((34.7, 1), (34.4, -1)):
        m.disc("driver", "driver_tesa", ((0, y, 7.0), (7.6, 0, 0), (0, 0, 7.6)), 14, brim, (0, y - way, 7.0))
    hub = lambda a, b: shade(STEEL, 0.62 if math.hypot(a, b) > 0.9 else 0.5 if abs(math.remainder(math.atan2(b, a), math.pi / 2.5)) < 0.16 and 0.3 < math.hypot(a, b) < 0.5 else 0.92)  # noqa: E731
    return old.rimorchio(m, c, lambda f, name, pivot, r, wide, hub_=None, parent="rimorchio", **_: road_wheel(f, name, pivot, r, wide, parent, drawn=hub, key="ruota_rimorchio"))
