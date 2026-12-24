"""
The machines that work, made of free faces (phase 15 [NC3-214]): the street sweeper, the small excavator and the roller of the road works. Their bones have the names and the places of those of boxes, so that the clips are the
same. See gen_mezzi.
"""
import math

import caratteri
from entita_bb import hexc, mix, plain, shade
from mesh_bb import Mesh
from mezzi_comuni import (AMBER, BLACK, CHROME, CREAM, INSIDE, PANE, PLASTIC, SHINE, STEEL, TREAD, TYRE, WHITE, Guscio, asta, carena, casco, cuscino, fanale, grips, left, lettera, parafango, persona, plancia, posteriore, right,
                          road_wheel, sbarra, specchio, targa, tornio, volante)
from mezzi_pesanti import girofaro, sagoma


def spazzatrice(colour, k):
    """The street sweeper of the same invented company as the garbage truck, «NETTEZZA DREPANO»: the cab of glass with who drives it, two round brushes under its corners, the mouth that sucks and the hose that goes up to the
    hopper, the nozzles that spray, the lamp that turns."""
    m = Mesh(2651, 512, 512, 0.012)
    green, band = hexc("#2E7D46"), (238, 238, 233)
    m.bone("body", (0, 0, 0))
    dark, rubber, chrome, steel, card, cream = m.swatch(BLACK), m.swatch(PLASTIC), m.swatch(CHROME), m.swatch(STEEL), m.swatch(INSIDE), m.swatch(CREAM)
    r, front, rear, low, eaves = 4.2, -13.4, 17.6, 6.0, 27.0
    seam = shade(green, 0.66)
    cab = Guscio(m, [(0, -24.4), (4.4, -24.2), (7.8, -23.2), (9.8, -21.2), (10.5, -18.6)], [(10.7, -6.8), (10, -5.8), (0, -5.6)], lambda z: 10.7, low, eaves, lambda y: 0.7 * ((9.4 - y) / 3.4) ** 2 if y < 9.4 else 1.3 * max(0, (y - 14) / 13) ** 1.6,
                 lambda y: 2.6 * max(0, (y - 11) / 16), axles=(front,), wheel=r, reach=5.3, over=9, depth=3.6)
    seen = lambda z, y: -17.6 < z < -8.0 and 10.4 < y < 24.8  # noqa: E731

    def side(hand, z, y):
        if seen(z, y):
            return None
        if -18.3 < z < -7.3 and 9.7 < y < 25.5:
            return BLACK
        if abs(z + 19.0) < 0.28 and y > 7 or abs(z + 6.7) < 0.28:
            return seam
        if -10.2 < z < -8.0 and 8.0 < y < 8.9:
            return PLASTIC
        return shade(PLASTIC, 0.95) if y < 7.2 else shade(green, 1.04)

    def nose(a, y):
        x = abs(a)
        if x < 9.6 - 0.05 * (y - 11) and 11.4 < y < 25.0:
            return None
        if x < 10.4 - 0.05 * (y - 11) and 10.7 < y < 25.8:
            return BLACK
        return shade(PLASTIC, 0.95) if y < 7.2 else band if 9.4 < y < 10.4 else shade(green, 1.04)
    cab.walls(side, nose, lambda a, y: shade(green, 0.9), (0, 0.14, 0.3, 0.5, 0.75, 0.92, 1))
    cab.roof(m.swatch(band), ((0.94, 0.8, 0.7), (0.7, 1.4, 1.8), (0, 1.7, 2.2)))
    cab.arches(dark, rubber, 0.7)
    m.bone("vetri", (0, 11, -14), "body")
    pane = m.region(40, 26, lambda i, j: SHINE if 34 < i * 1.2 + j < 40 else PANE, 0)
    cab.panes("vetri", -18.2, -7.4, 10.0, 25.2, pane)
    cab.screen("vetri", 10.0, 11.0, 25.4, pane, cuts=4)
    cab.lining(lambda z, y: None if seen(z, y) else INSIDE, 7, 26, -0.7, -18.8, -6.6, levels=(0, 0.5, 1))
    cab.floor(low + 0.1, dark, False, 9.6, -22, -6)
    cab.floor(7.0, rubber, True, 9.6, -22, -6)
    m.quad("body", "cielo", [(-7, 26.6, -16), (7, 26.6, -16), (8, 26.6, -7), (-8, 26.6, -7)], [cream.middle()] * 4, towards=(0, 0, -12))
    m.quad("body", "paratia", [(-9, 26, -6.2), (9, 26, -6.2), (9, 7, -6.2), (-9, 7, -6.2)], [card.middle()] * 4, towards=(0, 16, -99))
    plancia(m, "body", 7.6, ((11.4, -21.8), (12.6, -19.6), (10.6, -18.4), (7.4, -19.4)), (rubber, rubber, card))
    wheel_at = (0, 12.6, -17.4)
    volante(m, wheel_at, 2.9, "body", -44)
    cloth = (62, 70, 84)
    fabric, edge = m.region(16, 16, lambda i, j: shade(cloth, 0.8 if i in (0, 15) else 1.12 if i % 4 == 1 else 1.0)), m.swatch(shade(cloth, 0.86))
    cuscino(m, "body", "sedile", 0, 4.4, 7.0, 9.0, -14.6, -7.6, fabric, edge)
    cuscino(m, "body", "schienale", 0, 4.3, 8.6, 20.4, -8.4, -6.8, fabric, edge, 0.3)
    persona(m, "driver", (0, 8.4, -11.4), grips(wheel_at, 2.9, -44), skin="#B88660", hair="#241C18", shirt="#E8752A", cap="#2E7D46", elbows=0.1)
    cab.patch("faro", 4.6, 9.2, 7.4, 9.3, fanale(m, "faro", 18, 8, 1, True), 0.4, 3, chrome)
    asta(m, "body", "tergi", [(-5, 11.8, cab.skin(0, 11.8, 0.4)[2]), (3.4, 14.4, cab.skin(0, 14.4, 0.4)[2])], [0.22, 0.14], dark, 4)
    for name, s in (("destro", 1), ("sinistro", -1)):
        specchio(m, "body", "specchio_" + name, (s * 13.0, 19.4, -20.6), (2.6, 5.0), (s * 9.8, 22.6, -18.6), rubber)
    targa(m, "body", 0, 6.4, 28.5, 1, 8, 1.9)
    # -- the hopper: round above, cut under behind, with the words on it; the tank of the water before it
    first, second = "NETTEZZA", "DREPANO"

    def flank(hand, z, y):
        if lettera(first, z, y, 11.4 - caratteri.larga(first) / 4, 21.8, hand) or lettera(second, z, y, 11.4 - caratteri.larga(second) / 4, 17.0, hand):
            return band
        if 10.6 < y < 12.4:
            return band
        return shade(green, 0.84) if abs(z - 26.2) < 0.3 or y > 25 and z % 8 < 0.5 else shade(green, 1.04 - 0.004 * (24 - y))
    body = [(-5.4, 8.6, 1.0), (-4.4, 8.6, 1.0), (22, 8.6, 1.0), (26.4, 9.4, 0.98), (28.2, 11.6, 0.93)]
    sections = [(z, [(9.0 * f, y0), (11.0 * f, y0 + 1.6), (11.2 * f, 21.6), (9.8 * f, 25.2), (6.4 * f, 27.0 * (0.5 + f / 2)), (0, 27.4 * (0.5 + f / 2))]) for z, y0, f in body]
    z0, z1, y0, y1 = -5.4, 28.2, 8.6, 27.4
    sheets = [m.region(68, 38, lambda i, j, hand=hand: flank(hand, z0 + (i + 0.5) / 2, y1 - (j + 0.5) / 2)) for hand in (1, -1)]
    for n, turn in enumerate((right, left)):
        rows = [[turn((x, y, z)) for x, y in half] for z, half in sections]
        for q in range(len(rows) - 1):
            m.grid("body", "cassone", rows[q:q + 2], lambda p, a, b, n=n: sheets[n].at((p[2] - z0) / (z1 - z0), (y1 - p[1]) / (y1 - y0)), inside=(0, 17, (sections[q][0] + sections[q + 1][0]) / 2))
    back = m.region(44, 32, lambda i, j: band if 26 < j < 30 else shade(green, 0.7) if i in (0, 43) or j in (0, 31) or abs(i - 21.5) < 0.6 and j < 24 else BLACK if 17 < i < 27 and 20 < j < 23 else shade(green, 0.98))
    dull = m.swatch(shade(green, 0.86))
    for (z, half), region, way in ((sections[-1], back, 999), (sections[0], dull, -999)):
        for (xa, ya), (xb, yb) in zip(half, half[1:]):
            for turn in (right, left):
                four = [turn((xa, ya, z)), turn((xb, yb, z)), (0, yb, z), (0, ya, z)]
                m.quad("body", "cassone_testa", four, [region.middle() if region is dull else region.at((p[0] + 10.6) / 21.2, (27 - p[1]) / 16) for p in four], towards=(0, 17, way))
    m.quad("body", "cassone_sotto", [(9, 8.6, -5.4), (-9, 8.6, -5.4), (-9, 8.6, 22), (9, 8.6, 22)], [dark.middle()] * 4, towards=(0, -99, 8))
    m.quad("body", "cassone_sotto", [(9, 8.6, 22), (-9, 8.6, 22), (-8.2, 11.6, 28.2), (8.2, 11.6, 28.2)], [dark.middle()] * 4, towards=(0, -99, 60))
    white = m.region(20, 12, lambda i, j: shade((232, 234, 232), 0.86 if j % 4 == 3 else 1.0))
    carena(m, "body", "serbatoio_acqua", [(z, [(7.4 * f, 27.0), (7.6 * f, 28.4), (6.4 * f, 29.6), (0, 29.8)]) for z, f in ((1, 0.9), (2.4, 1), (20, 1), (21.4, 0.9))], white, (white, white))
    tornio(m, "body", "tappo", (0, 29.6, 6), (0, 1, 0), [(0, 1.6), (0.8, 1.5)], 8, rubber, (None, rubber))
    lamps = posteriore(m, "stop", 6, 10)
    for s in (1, -1):
        m.flat("body", "fanale", [(s * 10.2, 16.6, 28.35), (s * 7.8, 16.6, 28.35), (s * 7.8, 12.4, 28.35), (s * 10.2, 12.4, 28.35)], lamps, towards=(0, 14, 999))
        parafango(m, "body", "parafango", s * 9.4, 4.0, (rear, r), 5.1, 0, 176, rubber, dark, 7, 0.3)
    # -- the frame, the mouth between the wheels, the hose that goes up to the hopper
    sbarra(m, "body", "telaio", (0, 6.4, -20), (0, 6.4, 25), 12, 2.4, m.where.setdefault("telaio", m.region(8, 40, lambda i, j: shade((40, 41, 45), 0.8 if j % 8 == 0 else 1.0))))
    sagoma(m, "body", "bocca", [(-8, 0.4), (2, 0.4), (0.6, 4.6), (-5.6, 5.4)], 5.6, m.swatch((58, 60, 64)), m.swatch((44, 46, 50)))
    ribs = m.region(6, 40, lambda i, j: shade((54, 56, 62), 0.66 if j % 3 == 0 else 1.2 if j % 3 == 1 else 1.0))
    asta(m, "body", "tubo", [(5.0, 3.0, -2.6), (10.6, 3.6, -2.4), (13.0, 7.4, -2.4), (13.2, 17, -2.2), (12.4, 24.0, -1.0), (8.6, 27.6, 1.0), (4.6, 28.0, 3.6)], 2.0, ribs, 10, False)
    girofaro(m, "lampeggiante", (0, 29.4, -13), r=1.6)
    # -- the brushes: a skirt of bristles round a plate, on their arms
    bristle = m.region(32, 6, lambda i, j: None if j == 5 and i % 3 == 0 else shade((66, 58, 50), 0.7 if i % 3 == 0 else 1.2 if i % 3 == 1 else 0.95), 0.04)
    plate = m.region(14, 14, lambda i, j: (226, 120, 40) if 4.6 < math.hypot(i - 6.5, j - 6.5) < 6 else (120, 124, 128) if math.hypot(i - 6.5, j - 6.5) < 2 else shade((86, 88, 94), 1.2 if (i == 6 or j == 6) else 1.0))
    for name, s in (("spazzola_dx", 1), ("spazzola_sx", -1)):
        m.bone(name, (s * 9, 1, -24), "body")
        tornio(m, name, name, (s * 9, 0.1, -24), (0, 1, 0), [(0, 5.8), (1.4, 4.4), (2.6, 3.4)], 14, bristle, (None, plate))
        asta(m, "body", "braccio_spazzola", [(s * 5.0, 6.2, -21.4), (s * 9, 4.8, -23.4), (s * 9, 2.6, -24)], 0.7, rubber, 5)
        tornio(m, "body", "motore_spazzola", (s * 9, 2.7, -24), (0, 1, 0), [(0, 1.3), (1.9, 1.1)], 8, steel, (None, steel))
    m.bone("getti", (0, 2, -25), "body")
    water = m.region(8, 8, lambda i, j: (170, 214, 240, 150) if (i * 3 + j * 5) % 7 < 4 else (206, 232, 246, 110), 0)
    for s in (1, -1):
        for way in (1, -1):
            m.flat("getti", "getto", [(s * 7.2, 5.4, -24.8), (s * 7.6, 5.4, -24.8), (s * 11.4, 0.2, -29.4), (s * 3.6, 0.2, -29.4)], water, towards=(s * 7, 3 + 99 * way, -26 - 99 * way))
    for n, a in enumerate((front, rear)):
        for s, hand in (("l", -1), ("r", 1)):
            road_wheel(m, "wheel_%s%d" % (s, n), (hand * 9.0, r, a), r, 3.2, hub=(200, 202, 204), sides=14)
    return m


# ---------------------------------------------------------------- the road works

YELLOW, IRON, VEST, HELMET = hexc("#ECAE1C"), (44, 45, 48), "#E8641C", "#F0E040"


def _operaio(m, name, at, holds, feet, parent, skin, hair, moustache=False):
    """One of the crew at the levers: the orange vest with its bands, the helmet; round, as real ones are."""
    x, y, z = at
    persona(m, name, at, holds, feet, parent, skin=skin, hair=hair, shirt=VEST, trousers=(52, 60, 84), shoe=(52, 40, 30), moustache=moustache)
    m.box(name, name + "_bande", (x - 4, y, z - 2), (8, 9, 4), lambda side, i, j, w, h: (232, 236, 200) if j in (3, 6) else None, 0.12)
    casco(m, name, (x, y + 9, z), HELMET, False)


def cingolo(m, bone, x, wide, half, r, colour=(30, 30, 32)):
    """A track of rubber: the belt with its pads round two wheels, the rollers one sees from the side."""
    n = 6
    ends = [(half, r, math.pi / 2 - math.pi * q / n) for q in range(n + 1)] + [(-half, r, -math.pi / 2 - math.pi * q / n) for q in range(n + 1)]
    path = [(z + r * math.cos(t), r + r * math.sin(t)) for z, _, t in ends]
    path = path + path[:1]
    pads = m.where.setdefault("cingolo", m.region(12, 48, lambda i, j: shade(colour, 0.6 if j % 4 == 0 else 1.5 if j % 4 == 2 and 1 < i < 10 else 1.1)))
    long_ = [0.0]
    for a, b in zip(path, path[1:]):
        long_.append(long_[-1] + math.dist(a, b))
    m.grid(bone, "cingolo", [[(x + wide / 2, y, z) for z, y in path], [(x - wide / 2, y, z) for z, y in path]], lambda p, q, c: pads.at(q, long_[c] / long_[-1]), inside=lambda four: (x, r, max(-half, min(half, sum(p[2] for p, _, _ in four) / 4))))
    face = m.where.setdefault("cingolo_lato", m.region(int((half + r) * 4), int(r * 4), lambda i, j: _rulli((i + 0.5) / 2 - half - r, r - (j + 0.5) / 2, half, r, colour), 0.02))
    for s in (1, -1):
        for z, a in ((half, 1), (-half, -1)):
            ring = [(x + s * wide / 2, r + r * math.sin(t), z + a * r * math.cos(t)) for t in (-math.pi / 2 + math.pi * q / n for q in range(n + 1))]
            for q in range(0, n, 2):
                four = [(x + s * wide / 2, r, z), ring[q], ring[q + 1], ring[q + 2]]
                m.quad(bone, "cingolo", four, [face.at((p[2] + half + r) / (2 * (half + r)), 1 - p[1] / (2 * r)) for p in four], towards=(x + s * 99, r, z))
        four = [(x + s * wide / 2, 2 * r, -half), (x + s * wide / 2, 2 * r, half), (x + s * wide / 2, 0, half), (x + s * wide / 2, 0, -half)]
        m.quad(bone, "cingolo", four, [face.at((p[2] + half + r) / (2 * (half + r)), 1 - p[1] / (2 * r)) for p in four], towards=(x + s * 99, r, 0))


def _rulli(z, y, half, r, colour):
    """The side of a track: the belt round the edge, the two wheels at the ends, the small ones between."""
    far = math.hypot(max(0, abs(z) - half), y)
    if far > r - 0.9:
        return shade(colour, 1.35 if int((z + 99) * 1.5) % 2 else 0.85)
    for c, size in ((half, r - 1.3), (-half, r - 1.3)):
        d = math.hypot(z - c, y)
        if d < size:
            return shade(STEEL, 0.5 if d > size - 0.5 else 0.92 if d < 1.0 else 0.74)
    d = math.hypot((z + 99) % 5 - 2.5, y + r - 2.2)
    return shade(STEEL, 0.7) if abs(z) < half - 2 and d < 1.2 else shade(YELLOW, 0.7) if abs(y) < 0.9 and abs(z) < half - 2 else shade(IRON, 0.8)


def vernice(i, j, w, h):
    """Yellow paint, its edges a little darker, dusty towards the ground."""
    return shade(YELLOW, (0.84 if i in (0, w - 1) or j in (0, h - 1) else 1.0) * (0.94 if j > h * 0.7 else 1.03))


def escavatore(colour, k):
    """A mini excavator of three tonnes on its rubber tracks: the blade, the round body that turns, the cab open on the side of the door, the arm in three pieces with its pistons, the bucket with its teeth; a man of the crew at the
    levers. No brand."""
    m = Mesh(2652, 256, 256, 0.02)
    m.bone("escavatore", (0, 0, 0))
    iron, steel, yellow, black, rubber = m.swatch(IRON), m.swatch(STEEL), m.swatch(YELLOW), m.swatch(BLACK), m.swatch(PLASTIC)
    dusty = m.swatch(shade(YELLOW, 0.86))
    for x in (-9.5, 9.5):
        cingolo(m, "escavatore", x, 5, 12.6, 4.2)
    carena(m, "escavatore", "telaio", [(z, [(7, 3), (7, 6), (5, 8), (0, 8)]) for z in (-9, 9)], iron, (iron, iron))
    blade = [(-24.4, 0.6), (-23.4, 0.4), (-22.0, 3.6), (-22.4, 8.4), (-23.2, 8.4), (-23.4, 4.0)]
    sagoma(m, "escavatore", "lama", blade, 12, yellow, m.region(48, 10, lambda i, j: vernice(i, j, 48, 10)))
    for s in (1, -1):
        sbarra(m, "escavatore", "braccio_lama", (s * 5.4, 4.4, -8), (s * 5.4, 3.8, -22.4), 1.6, 1.8, dusty)
    asta(m, "escavatore", "pistone_lama", [(0, 6.2, -8.6), (0, 5.6, -22)], [0.9, 0.55], steel, 6)
    # -- what turns: a round body, longer behind, the engine under its lid, the ballast
    m.bone("torretta", (0, 9, 0), "escavatore")
    tornio(m, "torretta", "ralla", (0, 8, 0), (0, 1, 0), [(0, 5.4), (1.2, 5.4)], 14, iron)
    side = m.region(56, 6, lambda i, j: vernice(i, j, 56, 6))
    plan = [(11.4, 4), (10.6, 9.6), (7.4, 14.0), (3, 16.0), (0, 16.4)]
    ring = [(11.4, -11), (11.4, -2)] + plan
    top, low = 12.4, 9.0
    for turn in (right, left):
        m.grid("torretta", "piattaforma", [[turn((x, top, z)) for x, z in ring], [turn((x, low, z)) for x, z in ring]], lambda p, q, c: side.at(c / (len(ring) - 1), q), inside=(0, 10.6, 2))
        for (xa, za), (xb, zb) in zip(ring, ring[1:]):
            for y, way in ((top, 99), (low, -99)):
                m.quad("torretta", "piattaforma", [turn((xa, y, za)), turn((xb, y, zb)), (0, y, zb), (0, y, za)], [(rubber if way > 0 else iron).middle()] * 4, towards=(0, way, 0))
    m.quad("torretta", "piattaforma", [(11.4, top, -11), (-11.4, top, -11), (-11.4, low, -11), (11.4, low, -11)], [yellow.middle()] * 4, towards=(0, 10, -99))
    grille = m.region(64, 20, lambda i, j: shade(IRON, 1.3 if j % 2 else 0.8) if 4 < j < 14 and (4 < i < 24 or 38 < i < 58) else shade(BLACK, 1.0) if j == 17 else vernice(i, j, 64, 20))
    hood = [(x, z) for x, z in ((11.2, 3.0), (11.2, 5.2), (10.4, 9.6), (7.2, 13.8), (0, 15.8))]
    lid = m.swatch(shade(YELLOW, 1.1))
    for hand, turn in ((1, right), (-1, left)):
        m.grid("torretta", "cofano", [[turn((x * 0.94, 23.4, z * 0.97)) for x, z in hood], [turn((x, 21.8, z)) for x, z in hood], [turn((x, top, z)) for x, z in hood]], lambda p, q, c: grille.at(0.5 + hand * (1 - c / 4) * 0.5, (0, 0.14, 1)[q]), inside=(0, 17, 6))
        for (xa, za), (xb, zb) in zip(hood, hood[1:]):
            m.quad("torretta", "cofano", [turn((xa * 0.94, 23.4, za * 0.97)), turn((xb * 0.94, 23.4, zb * 0.97)), (0, 23.8, zb * 0.97), (0, 23.8, za * 0.97)], [lid.middle()] * 4, towards=(0, 99, 6))
    m.quad("torretta", "cofano", [(11.2, 21.8, 3.0), (-11.2, 21.8, 3.0), (-11.2, top, 3.0), (11.2, top, 3.0)], [dusty.middle()] * 4, towards=(0, 17, -99))
    m.quad("torretta", "cofano", [(10.5, 23.4, 2.9), (-10.5, 23.4, 2.9), (-11.2, 21.8, 3.0), (11.2, 21.8, 3.0)], [dusty.middle()] * 4, towards=(0, 40, -99))
    tornio(m, "torretta", "scarico", (8, 23.4, 8), (0, 1, 0), [(0, 1.1), (4.6, 1.1), (4.8, 0.7), (6.6, 0.7)], 8, iron, (None, black))
    # -- the cab: four posts, the roof with its rounded edge, the glass on two sides, the seat, the levers
    x0, x1, z0, z1, up = -11, 1, -11, 3.6, 38
    for x, z in ((x0 + 0.6, z0 + 0.6), (x1 - 0.6, z0 + 0.6), (x0 + 0.6, z1 - 0.4), (x1 - 0.6, z1 - 0.4)):
        sbarra(m, "torretta", "montante", (x, top, z), (x, up - 1.4, z + (0.8 if z < 0 else -0.4)), 1.2, 1.2, iron, False)
    roof = [(z0 - 0.4, up - 1.6), (z0 + 0.6, up), (z1 - 0.6, up), (z1 + 0.4, up - 1.6)]
    sagoma(m, "torretta", "tettuccio", roof, 6.6, yellow, [yellow, lid, yellow, iron], x=-5)
    m.bone("vetri", (0, 12, 0), "torretta")
    pane = m.region(20, 40, lambda i, j: SHINE if 24 < i * 1.4 + j < 29 else PANE, 0)
    for four, way in (([(x1 - 0.6, up - 2, z0 + 1.2), (x0 + 0.6, up - 2, z0 + 1.2), (x0 + 0.6, top + 7, z0 + 0.6), (x1 - 0.6, top + 7, z0 + 0.6)], (0, 20, -99)), ([(x1 - 0.4, up - 2, z1 - 1), (x1 - 0.4, up - 2, z0 + 1.6), (x1 - 0.4, top + 7, z0 + 1.2), (x1 - 0.4, top + 7, z1 - 1)], (99, 20, 0))):
        m.flat("vetri", "vetro_cabina", four, pane, towards=way)
    panel = m.region(24, 14, lambda i, j: vernice(i, j, 24, 14))
    m.flat("torretta", "pannello", [(x1, top + 7, z0), (x0, top + 7, z0), (x0, top, z0), (x1, top, z0)], panel, towards=(0, 14, -99))
    m.flat("torretta", "pannello", [(x1, top + 7, z1), (x1, top + 7, z0), (x1, top, z0), (x1, top, z1)], panel, towards=(99, 14, 0))
    for a, b, way in (((x1 - 0.5, z0 + 0.5), (x0, z0 + 0.5), (0, 14, 99)), ((x1 - 0.5, z1), (x1 - 0.5, z0), (-99, 14, 0))):
        m.quad("torretta", "pannello", [(a[0], top + 7, a[1]), (b[0], top + 7, b[1]), (b[0], top, b[1]), (a[0], top, a[1])], [rubber.middle()] * 4, towards=way)
    hide, edge = m.region(12, 12, lambda i, j: shade((44, 44, 48), 0.8 if i in (0, 11) else 1.15 if i % 3 == 1 else 1.0)), m.swatch((40, 40, 44))
    cuscino(m, "torretta", "sedile", -5, 4.2, 12.4, 15.2, -3.4, 2.4, hide, edge)
    cuscino(m, "torretta", "schienale", -5, 4.1, 14.8, 26, 1.4, 3.2, hide, edge)
    for x in (-9.4, -0.8):
        asta(m, "torretta", "leve", [(x, 14.6, -4.6), (x * 0.96, 21.0, -6.2)], 0.3, black, 5)
        tornio(m, "torretta", "leve_pomo", (x * 0.96, 20.8, -6.2), (0, 1, 0), [(0, 0.5), (0.7, 0.8), (1.4, 0.4)], 6, rubber, (None, rubber))
    _operaio(m, "operatore", (-5, 15, 0), ((-0.9, 21.6, -6.2), (-9.1, 21.6, -6.2)), ((-3, 12.5, -7), (-7, 12.5, -7)), "torretta", "#CFA078", "#3A2A20", True)
    # -- the arm: a boom that bends, the stick, the bucket, a piston for each
    m.bone("braccio", (5, 14, -10), "torretta", (30, 0, 0))
    boom = [(-7.4, 11.4), (-7.4, 16.4), (-22, 19.6), (-41, 16.4), (-43, 13.6), (-41, 11.6), (-23, 13.6)]
    plate = m.region(72, 18, lambda i, j: shade(YELLOW, 1.0 if 4 < j < 14 else 0.94))
    edges = m.region(6, 12, lambda i, j: shade(YELLOW, 0.82 if i in (0, 5) else 1.04))
    for s in (1, -1):  # it is not convex: two halves
        for part in ([boom[0], boom[1], boom[2], boom[6]], [boom[6], boom[2], boom[3], boom[4]], [boom[6], boom[4], boom[5]]):
            m.quad("braccio", "braccio_box", [(5 + s * 1.9, y, z) for z, y in part], [plate.at((z + 43) / 36, (20 - y) / 9) for z, y in part], towards=(5 + s * 99, 14, -24))
    for n, (a, b) in enumerate(zip(boom, boom[1:] + boom[:1])):
        out = (5, 60, -24) if n in (1, 2) else (5, -60, -24) if n in (5, 6, 4) else (5, 14, 60) if n == 0 else (5, 14, -90)
        m.flat("braccio", "braccio_box", [(6.9, a[1], a[0]), (3.1, a[1], a[0]), (3.1, b[1], b[0]), (6.9, b[1], b[0])], edges, towards=out)
    asta(m, "braccio", "cilindro_braccio", [(5, 20.6, -17), (5, 22.6, -30)], 1.05, dusty, 7)
    asta(m, "braccio", "cilindro_braccio", [(5, 22.4, -29), (5, 21.6, -40)], 0.55, steel, 6)
    for z, y in ((-10, 14), (-41, 14)):
        tornio(m, "braccio", "perno", (2.5, y, z), (1, 0, 0), [(0, 1.1), (5, 1.1)], 8, iron, (iron, iron))
    m.bone("avambraccio", (5, 14, -41), "braccio", (-14, 0, 0))
    stick = [(-43.4, 19.6), (-39.6, 20.4), (-38.6, 14), (-39.6, -10.6), (-42.2, -10.6), (-43.6, 13)]
    sagoma(m, "avambraccio", "avambraccio_box", stick, 1.6, m.region(12, 62, lambda i, j: shade(YELLOW, 1.0 if 2 < i < 9 else 0.92)), edges, x=5)
    asta(m, "avambraccio", "cilindro_avambraccio", [(5, 13.6, -45.0), (5, 3.6, -45.2)], 0.95, dusty, 7)
    asta(m, "avambraccio", "cilindro_avambraccio", [(5, 4.2, -45.2), (5, -7.6, -44.6)], 0.5, steel, 6)
    m.bone("benna", (5, -10, -41), "avambraccio", (-20, 0, 0))
    worn, inner = m.region(20, 24, lambda i, j: shade((96, 92, 86), 1.25 if (i * 3 + j * 5) % 11 == 0 else 0.92 if i in (0, 19) else 1.0)), m.swatch((62, 58, 54))
    shell = [(-42.6, -9.4), (-45.0, -13.6), (-44.6, -18.0), (-41.4, -20.6), (-36.4, -20.4)]
    for a, b in zip(shell, shell[1:]):
        m.flat("benna", "benna_dorso", [(10, a[1], a[0]), (0, a[1], a[0]), (0, b[1], b[0]), (10, b[1], b[0])], worn, towards=(5, -40, -80))
        m.quad("benna", "benna_dorso", [(9.6, a[1] + 0.3, a[0] + 0.3), (0.4, a[1] + 0.3, a[0] + 0.3), (0.4, b[1] + 0.3, b[0] + 0.3), (9.6, b[1] + 0.3, b[0] + 0.3)], [inner.middle()] * 4, towards=(5, -12, -38))
    for x, s in ((0, -1), (10, 1)):
        fan = [(-38.6, -11.0)] + shell
        for q in range(1, len(fan) - 1, 2):
            four = [fan[0], fan[q], fan[q + 1]] + ([fan[q + 2]] if q + 2 < len(fan) else [])
            for off, way in ((0, s * 99), (-s * 0.4, -s * 99)):
                m.quad("benna", "benna_fianco", [(x + off, y, z) for z, y in four], [(worn if off == 0 else inner).middle()] * len(four), towards=(5 + way, -15, -41))
    for n in range(4):
        sbarra(m, "benna", "dente", (1.4 + 2.4 * n, -20.4, -37.0), (1.4 + 2.4 * n, -20.0, -33.8), 1.1, 0.7, steel)
    return m


def rullo(colour, k):
    """A tandem roller: two steel drums, the frame between them, the engine under its lid, the canopy on its posts, a man of the crew at the wheel. No brand."""
    m = Mesh(2653, 256, 256, 0.02)
    m.bone("rullo", (0, 0, 0))
    iron, steel, yellow, black, rubber = m.swatch(IRON), m.swatch(STEEL), m.swatch(YELLOW), m.swatch(BLACK), m.swatch(PLASTIC)
    lid = m.swatch(shade(YELLOW, 1.1))
    r = 8
    skin = m.region(64, 24, lambda i, j: shade((176, 180, 184), 1.12 if (i * 5 + j) % 17 == 0 else 0.9 if (i + j * 3) % 13 == 0 else 1.0))
    face = m.region(26, 26, lambda i, j: shade(STEEL, 0.6 if math.hypot(i - 12.5, j - 12.5) > 11.6 or 4 < math.hypot(i - 12.5, j - 12.5) < 5 else 0.72 if min(abs(math.remainder(math.atan2(j - 12.5, i - 12.5), math.pi / 3)), 1) < 0.16 else 0.92))
    for name, z in (("anteriore", -14), ("posteriore", 14)):
        bone = "tamburo_" + name
        m.bone(bone, (0, r, z), "rullo")
        tornio(m, bone, bone, (-10.4, r, z), (1, 0, 0), [(0, r - 0.4), (0.4, r), (20.4, r), (20.8, r - 0.4)], 18, skin, (face, face))
        for s in (1, -1):
            sagoma(m, "rullo", "forcella", [(z - 2.4, 14.6), (z + 2.4, 14.6), (z + 1.4, 6.4), (z - 1.4, 6.4)], 0.7, yellow, iron, x=s * 11.9)
            tornio(m, "rullo", "mozzo", (s * 12.4, r, z), (s, 0, 0), [(0, 1.8), (0.7, 1.4)], 8, iron, (None, steel))
        sbarra(m, "rullo", "raschiatore", (-10, 15.0, z + (7 if z < 0 else -7)), (10, 15.0, z + (7 if z < 0 else -7)), 1.0, 0.6, iron)
    # -- the frame, the lids at the two ends, rounded; the boards one walks on
    flank = m.region(64, 12, lambda i, j: vernice(i, j, 64, 12))
    carena(m, "rullo", "telaio", [(-19.4, [(10.6, 14.6), (12, 15.6), (12, 17.6), (11, 18.4), (0, 18.4)]), (19.4, [(10.6, 14.6), (12, 15.6), (12, 17.6), (11, 18.4), (0, 18.4)])], flank, (yellow, yellow))
    grille = m.region(26, 20, lambda i, j: shade(IRON, 1.3 if j % 2 else 0.8) if 4 < j < 15 and 3 < i < 22 else vernice(i, j, 26, 20))
    half = lambda w, y: [(w, 18.2), (w, y - 2.4), (w - 1.4, y - 0.6), (w - 3.4, y), (0, y + 0.2)]  # noqa: E731
    carena(m, "rullo", "cofano", [(-22.6, half(9.6, 24.8)), (-21, half(10.4, 27.4)), (-8.6, half(10.4, 28.2))], grille, (m.region(20, 14, lambda i, j: BLACK if 3 < i < 16 and 3 < j < 11 and j % 2 else vernice(i, j, 20, 14)), yellow))
    carena(m, "rullo", "serbatoio", [(9.6, half(10.4, 26.4)), (18.6, half(10.4, 26)), (20.4, half(9.6, 23.8))], flank, (yellow, yellow))
    m.flat("rullo", "pedana", [(11, 18.6, -8.6), (-11, 18.6, -8.6), (-11, 18.6, 9.6), (11, 18.6, 9.6)], m.region(22, 18, lambda i, j: shade((78, 80, 84), 1.2 if (i + j) % 2 else 0.9)), towards=(0, 99, 0))
    lamp = fanale(m, "faro", 12, 10)
    red = posteriore(m, "stop", 6, 6)
    for s in (1, -1):
        m.flat("rullo", "faro", [(s * 9.0, 23.4, -22.8), (s * 6.0, 23.4, -22.8), (s * 6.0, 21.0, -22.8), (s * 9.0, 21.0, -22.8)], lamp, towards=(0, 22, -99))
        m.flat("rullo", "fanale", [(s * 9.0, 22.6, 20.6), (s * 6.4, 22.6, 20.6), (s * 6.4, 20.2, 20.6), (s * 9.0, 20.2, 20.6)], red, towards=(0, 21, 99))
    hide, edge = m.region(12, 12, lambda i, j: shade((44, 44, 48), 0.8 if i in (0, 11) else 1.15 if i % 3 == 1 else 1.0)), m.swatch((40, 40, 44))
    cuscino(m, "rullo", "sedile", 0, 4.4, 19.4, 22.4, 2.4, 9.0, hide, edge)
    cuscino(m, "rullo", "schienale", 0, 4.3, 22.0, 31.6, 8.0, 9.6, hide, edge, 0.4)
    wheel_at = (0, 29.4, -4.2)
    asta(m, "rullo", "piantone", [(0, 18.6, -7.4), wheel_at], 0.7, black, 6)
    volante(m, wheel_at, 3.4, "rullo", -58)
    _operaio(m, "operatore", (0, 22, 5), grips(wheel_at, 3.4, -58), ((2.4, 18.7, -4), (-2.4, 18.7, -4)), "rullo", "#B88660", "#241C18")
    for x, z, lean in ((-10.4, -7.6, 0.8), (10.4, -7.6, 0.8), (-10.4, 9.4, -0.4), (10.4, 9.4, -0.4)):
        asta(m, "rullo", "montante", [(x, 18.4, z), (x * 0.98, 44.4, z + lean)], 0.75, iron, 6, False)
    sagoma(m, "rullo", "tettuccio", [(-11.4, 44.0), (-10.2, 45.8), (11.0, 45.8), (12.2, 44.0)], 12, yellow, [yellow, lid, yellow, iron])
    tornio(m, "rullo", "lampeggiante", (0, 45.8, 7.6), (0, 1, 0), [(0, 1.9), (2.4, 1.7), (3.2, 0.8)], 10, m.region(20, 5, lambda i, j: (255, 214, 140, 254) if i % 5 == 1 else AMBER, 0), (None, m.swatch(AMBER)))
    return m
