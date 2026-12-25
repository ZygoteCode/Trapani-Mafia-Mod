"""
The machines of the marble (phase 20 [PV-23]), made of free faces: the lorry with its flat bed and two blocks chained on it, the loader on four big wheels with a block on its forks, the machine
that pulls the diamond wire round the rock. Generic, no brand, no name. See gen_mezzi.
"""
import math

from entita_bb import hexc, plain, shade
from mesh_bb import Mesh
from mezzi_comuni import AMBER, BLACK, INSIDE, NIENTE, PANE, PLASTIC, SHINE, STEEL, asta, carena, cuscino, grips, persona, road_wheel, sbarra, tornio, volante
from mezzi_lavoro import HELMET, VEST, _operaio
from mezzi_pesanti import CREWS, girofaro, grande, sagoma

IVORY, YELLOW = hexc("#E9DDC4"), hexc("#D9A62C")


def marmo(i, j, seed=0, cut=False):
    """The Perlato: ivory, a slow cloud in it, its shells; the sides that were broken have the grooves of the drill."""
    v = 1 + 0.035 * math.sin(i * 0.31 + j * 0.17 + seed) + 0.03 * math.sin(i * 0.11 - j * 0.27 + 2 * seed)
    if (i * 7 + j * 13 + seed * 5) % 41 == 0:
        return shade(IVORY, 1.09)
    if (i * 11 + j * 5 + seed * 3) % 37 == 0:
        return shade(IVORY, 0.86)
    if cut and i % 6 == 2:
        return shade(IVORY, 0.8 * v)
    return shade(IVORY, v)


def blocco(m, bone, name, at, size, seed, there=True, turn=0.0):
    """A block: two sides cut by the wire, two broken along the holes, a red stroke that says which one it is."""
    def paint(side, i, j, w, h):
        if not there:
            return NIENTE
        if side == "up":
            return shade(marmo(i, j, seed), 1.06)
        if side in ("right", "left") and 6 < j < 9 and 4 + seed % 5 < i < 12 + seed % 5:
            return (184, 69, 58)
        k = 0.8 if j > h - 2 else 1.0
        return shade(marmo(i, j, seed, side in ("front", "back")), k)
    m.box(bone, name, at, size, paint)


def pianale(colour, k):
    """The lorry of the marble: the high cab, a flat bed of steel with its planks, the wall behind the cab, two blocks on their beams with a chain over each. The liveries 2 and 3 are the first two when
    they go back empty."""
    m = Mesh(2614, 512, 512, 0.01)
    c, full = hexc(colour), k < 2
    m.bone("body", (0, 0, 0))
    lorry = grande(m, c, 64, None, c)
    lorry.telaio(-40, 63, 17.4, -30, (-12, 23))
    iron, steel = m.swatch((58, 61, 66)), m.swatch((150, 156, 160))
    y0, z0, z1 = 21.0, -34.5, 63.4
    planks = m.region(80, 196, lambda i, j: shade((150, 118, 78), 0.62 if j % 20 < 1 else 0.86 + 0.22 * (((j // 20) * 37 + i // 9 * 11) % 10) / 10 - (0.12 if 20 < i < 60 else 0)))
    m.flat("body", "piano", [(19.8, y0, z0), (-19.8, y0, z0), (-19.8, y0, z1), (19.8, y0, z1)], planks, towards=(0, 999, 14))
    m.flat("body", "piano_sotto", [(19.8, 17.6, z0), (-19.8, 17.6, z0), (-19.8, 17.6, z1), (19.8, 17.6, z1)], iron, towards=(0, -999, 14))
    edge = m.region(196, 7, lambda i, j: shade(c, 0.7) if j in (0, 6) else (214, 60, 44) if j == 3 and i % 24 < 9 else (236, 236, 230) if j == 3 and i % 24 < 14 else shade(c, 0.95))
    for s in (1, -1):
        m.flat("body", "sponda", [(s * 19.8, y0, z0), (s * 19.8, y0, z1), (s * 19.8, 17.6, z1), (s * 19.8, 17.6, z0)], edge, towards=(s * 999, 19, 14))
        for z in (-24, -4, 16, 36, 56):  # the rings the chains are made fast to
            tornio(m, "body", "anello", (s * 19.9, 19.2, z), (s, 0, 0), [(0, 1.0), (0.7, 0.7)], 6, steel, (None, iron))
    m.quad("body", "coda_piano", [(19.8, y0, z1), (-19.8, y0, z1), (-19.8, 17.6, z1), (19.8, 17.6, z1)], [iron.middle()] * 4, towards=(0, 19, 999))
    wall = m.region(80, 56, lambda i, j: shade((92, 96, 102), 0.6 if i % 16 < 2 or j < 2 or j > 53 else 1.05))
    for z, way in ((z0 + 0.1, -1), (z0 + 2.0, 1)):
        m.flat("body", "testata", [(19.4, y0 + 27, z), (-19.4, y0 + 27, z), (-19.4, y0, z), (19.4, y0, z)], wall, towards=(0, 30, way * 999))
    for a, b in (((19.4, y0), (19.4, y0 + 27)), ((-19.4, y0), (-19.4, y0 + 27)), ((19.4, y0 + 27), (-19.4, y0 + 27))):
        m.quad("body", "testata", [(a[0], a[1], z0 + 0.1), (b[0], b[1], z0 + 0.1), (b[0], b[1], z0 + 2), (a[0], a[1], z0 + 2)], [iron.middle()] * 4, towards=(a[0] * 9 + b[0] * 9, a[1] * 9 + b[1] * 9 - 9 * y0, z0))
    wood = m.region(40, 3, lambda i, j: shade((160, 120, 74), 0.8 if j == 2 else 1.0) if full else NIENTE, 0)
    chain = m.region(64, 2, lambda i, j: (shade((120, 124, 130), 1.25 if i % 4 < 2 else 0.6) if (i + j) % 4 != 3 else None) if full else NIENTE, 0)
    for n, (z, size, seed) in enumerate(((-26, (32, 24, 32), 3), (16, (30, 21, 36), 8))):
        for zz in (z + 4, z + size[2] - 7):
            for way in (1, -1):
                m.flat("body", "traversa", [(18, y0 + 1.6, zz + (0 if way < 0 else 3)), (-18, y0 + 1.6, zz + (0 if way < 0 else 3)), (-18, y0, zz + (0 if way < 0 else 3)), (18, y0, zz + (0 if way < 0 else 3))], wood,
                       towards=(0, y0 + 1, zz + way * 999))
        blocco(m, "body", "blocco_%d" % n, (-size[0] // 2, int(y0) + 2, z), size, seed, full)
        for zz in (z + 9, z + size[2] - 10):  # a chain goes up one side, across, and down the other
            top, x = y0 + 2 + size[1] + 0.12, size[0] / 2 + 0.12
            line = [(19.8, y0 - 1, zz), (x, top, zz), (-x, top, zz), (-19.8, y0 - 1, zz)]
            for a, b in zip(line, line[1:]):
                m.flat("body", "catena", [(a[0], a[1], zz - 0.5), (b[0], b[1], zz - 0.5), (b[0], b[1], zz + 0.5), (a[0], a[1], zz + 0.5)], chain, towards=((a[0] + b[0]) * 20, 400, zz))
    lorry.parafanghi()
    lorry.coda(63.4, 14.4)
    lorry.crew("#4F5B4A" if k % 2 else "#8A5A3A", **CREWS[(k + 2) % 4])
    lorry.wheels([("wheel_%s%s" % (a, s), z, h) for a, z in (("f", -50), ("r", 34)) for s, h in (("l", -1), ("r", 1))] + [("wheel_rl2", 51, -1), ("wheel_rr2", 51, 1)], 6.0, 3.2)
    return m


def pala_gommata(colour, k):
    """The loader of the quarry: the engine behind, the cab in the middle, four wheels as high as a child, two arms with the forks that go under a block; the block is a bone by itself, and comes off."""
    m = Mesh(2671, 512, 512, 0.014)
    m.bone("body", (0, 0, 0))
    yellow, dusty, iron, steel, dark = m.swatch(YELLOW), m.swatch(shade(YELLOW, 0.84)), m.swatch((52, 54, 58)), m.swatch(STEEL), m.swatch(BLACK)
    paint = lambda i, j, w, h: shade(YELLOW, (0.84 if i in (0, w - 1) or j in (0, h - 1) else 1.0) * (0.92 if j > h * 0.72 else 1.03))  # noqa: E731
    vents = m.region(72, 40, lambda i, j: shade((50, 52, 56), 1.3 if j % 3 == 0 else 0.8) if 14 < i < 56 and 10 < j < 30 else paint(i, j, 72, 40))
    # -- the engine under its hood, that slopes to the back
    hood = [(8, 18), (8, 45), (36, 43), (48, 39), (51, 32), (51, 18)]
    sagoma(m, "body", "cofano", hood, 13.5, vents, [dusty, yellow, yellow, yellow, m.region(54, 28, lambda i, j: shade((44, 46, 50), 1.4 if i % 3 == 0 else 0.8) if 6 < i < 48 and 4 < j < 24 else paint(i, j, 54, 28)), iron])
    m.box("body", "zavorra", (-15, 12, 47), (30, 14, 7), lambda side, i, j, w, h: shade((60, 62, 66), 1.2 if (i + j) % 9 == 0 else 1.0))
    for s in (1, -1):
        m.box("body", "fanale_%d" % s, (s * 11 - 3, 27, 53), (6, 4, 2), lambda side, i, j, w, h: (214, 48, 40) if side == "back" and i > 1 else (52, 54, 58))
    tornio(m, "body", "scarico", (9, 43, 24), (0, 1, 0), [(0, 1.8), (9, 1.8), (9.2, 1.2), (12, 1.2)], 8, iron, (None, dark))
    sagoma(m, "body", "telaio", [(-34, 14), (-34, 22), (50, 22), (50, 14)], 9, iron, iron)
    # -- the cab: a floor, four posts, the roof, the glass
    up, z0, z1 = 66, -14, 8
    m.box("body", "base_cabina", (-12, 22, z0), (24, 12, z1 - z0), lambda side, i, j, w, h: paint(i, j, w, h))
    for x in (-11.2, 11.2):
        for z in (z0 + 0.8, z1 - 0.8):
            sbarra(m, "body", "montante", (x, 34, z), (x * 0.94, up - 2, z + (1.2 if z < 0 else -0.6)), 1.5, 1.5, iron, False)
    sagoma(m, "body", "tettuccio", [(z0 - 1.5, up - 2), (z0, up), (z1 - 0.5, up), (z1 + 1, up - 2)], 12.2, yellow, [yellow, m.swatch(shade(YELLOW, 1.12)), yellow, iron])
    m.bone("vetri", (0, 34, 0), "body")
    pane = m.region(22, 32, lambda i, j: SHINE if 24 < i * 1.4 + j < 30 else PANE, 0)
    for four, way in (([(10.6, up - 2.4, z0 + 1.6), (-10.6, up - 2.4, z0 + 1.6), (-10.6, 34.4, z0 + 0.6), (10.6, 34.4, z0 + 0.6)], (0, 50, -99)), ([(10.4, up - 2.4, z1 - 1.4), (-10.4, up - 2.4, z1 - 1.4), (-10.4, 36, z1 - 0.8), (10.4, 36, z1 - 0.8)], (0, 50, 99)),
                      ([(10.8, up - 2.4, z0 + 2), (10.8, up - 2.4, z1 - 2), (11.3, 34.4, z1 - 1.4), (11.3, 34.4, z0 + 1.4)], (99, 50, 0)), ([(-10.8, up - 2.4, z0 + 2), (-10.8, up - 2.4, z1 - 2), (-11.3, 34.4, z1 - 1.4), (-11.3, 34.4, z0 + 1.4)], (-99, 50, 0))):
        m.flat("vetri", "vetro", four, pane, towards=way)
    hide, edge = m.region(12, 12, lambda i, j: shade((44, 44, 48), 0.8 if i in (0, 11) else 1.15 if i % 3 == 1 else 1.0)), m.swatch((40, 40, 44))
    cuscino(m, "body", "sedile", 0, 4.4, 34.2, 37, -1.6, 5.2, hide, edge)
    cuscino(m, "body", "schienale", 0, 4.2, 36.8, 48, 4.0, 5.8, hide, edge)
    wheel_at = (0, 42.5, -7.6)
    volante(m, wheel_at, 3.0, "body", -38, BLACK)
    asta(m, "body", "piantone", [(0, 34, -9.6), (0, 42.2, -7.8)], 0.7, dark, 6)
    persona(m, "autista", (0, 37, 2.0), grips(wheel_at, 3.0, -38), ((2.6, 34.6, -6), (-2.6, 34.6, -6)), "body", skin="#B88660", hair="#2C221C", shirt=VEST, trousers=(52, 60, 84), shoe=(52, 40, 30), moustache=True)
    girofaro(m, "lampeggiante", (7, up, 3), AMBER, 1.6)
    for x in (-8.6, 8.6):
        m.box("body", "faro_%d" % (x > 0), (int(x) - 2, up - 1, z0 - 3), (4, 3, 2), lambda side, i, j, w, h: (255, 244, 206) if side == "front" and 0 < j < 2 else (44, 46, 50))
    # -- the wheels, their guards
    for name, z, s in (("ruota_fl", -30, -1), ("ruota_fr", -30, 1), ("ruota_rl", 27, -1), ("ruota_rr", 27, 1)):
        road_wheel(m, name, (s * 15.5, 12.5, z), 12.5, 8.5, "body", hub=YELLOW, sides=16, key="ruotona", tread=lambda i, j: shade((38, 38, 41), 0.5) if (i + (j // 2) * 3) % 6 < 2 else (52, 52, 56), deep=2.4, rim=0.56)
        ring = [(z + 14 * math.cos(t), 12.5 + 14 * math.sin(t)) for t in (math.pi * (0.12 + 0.76 * n / 7) for n in range(8))]
        for (za, ya), (zb, yb) in zip(ring, ring[1:]):
            for y, way in ((0.7, 1), (0, -1)):
                m.quad("body", "parafango", [(s * 20, ya + y, za), (s * 11, ya + y, za), (s * 11, yb + y, zb), (s * 20, yb + y, zb)], [(yellow if way > 0 else dark).middle()] * 4, towards=(s * 15, 12.5 + way * 400, z))
    # -- what lifts: the arms hinged high before the cab, the pistons, the plate with the forks
    m.bone("bracci", (0, 36, -17), "body")
    for s in (1, -1):
        sagoma(m, "bracci", "braccio", [(-17, 33), (-17, 39), (-34, 37), (-56, 18), (-56, 12), (-50, 12), (-32, 30)], 1.6, yellow, dusty, s * 8.2)
        asta(m, "bracci", "pistone", [(s * 8.2, 25, -20), (s * 8.2, 27.6, -36)], [1.6, 1.0], steel, 8)
        sagoma(m, "body", "torre", [(-20, 20), (-20, 38), (-14, 40), (-14, 20)], 1.4, dusty, iron, s * 5.4)
    sbarra(m, "bracci", "traversa_bracci", (-8.2, 24, -43), (8.2, 24, -43), 3.2, 3.2, dusty)
    asta(m, "bracci", "pistone_forche", [(0, 34, -20), (0, 26, -46)], [1.7, 1.0], steel, 8)
    m.bone("forche", (0, 13, -55), "bracci")
    sagoma(m, "forche", "piastra", [(-58, 4), (-58, 26), (-55.4, 26), (-55.4, 4)], 15, iron, iron)
    for x in (-8, 8):
        sagoma(m, "forche", "forca", [(-58, 3.4), (-58, 5.6), (-88, 4.4), (-88, 3.4)], 2.2, steel, steel, x)
    m.bone("blocco", (0, 6, -72), "forche")
    blocco(m, "blocco", "blocco_marmo", (-15, 6, -87), (30, 24, 28), 5)
    return m


def tagliatrice_filo(colour, k):
    """The machine that saws the rock with a wire set with diamonds: on its two rails, the motor, the great wheel that pulls, the arm with the pulleys; the wire goes up over the edge of the step, six
    metres before it and six above, down the hole drilled behind the block, and back along the floor. The beads run along it, and that is what the game moves; the cut is there already."""
    m = Mesh(2672, 256, 256, 0.016)
    m.bone("body", (0, 0, 0))
    green = hexc("#2C6E5A")
    iron, steel, dark, water = m.swatch((58, 61, 66)), m.swatch(STEEL), m.swatch(BLACK), m.swatch((206, 226, 232))
    skin = m.region(48, 40, lambda i, j: shade(green, (0.8 if i in (0, 47) or j in (0, 39) else 1.0) * (0.9 if j > 30 else 1.04)))
    # -- the rails on their sleepers, that it goes back along as the cut opens
    for x in (-9, 9):
        sbarra(m, "body", "rotaia", (x, 1.4, -46), (x, 1.4, 44), 2.0, 2.4, steel)
    for z in range(-42, 44, 14):
        m.box("body", "traversina_%d" % z, (-13, 0, z), (26, 1, 5), plain((122, 92, 62)))
    m.bone("carro", (0, 3, 0), "body")
    sagoma(m, "carro", "telaio", [(-18, 4), (-18, 9), (20, 9), (20, 4)], 11, iron, iron)
    for x in (-9, 9):
        for z in (-13, 15):
            tornio(m, "carro", "rotella", (x - 1.4, 4.4, z), (1, 0, 0), [(0, 2.6), (2.8, 2.6)], 10, steel, (dark, dark))
    sagoma(m, "carro", "cassa", [(-6, 9), (-6, 27), (-2, 30), (17, 30), (20, 26), (20, 9)], 8, skin, [m.swatch(green), m.swatch(shade(green, 1.1)), m.swatch(shade(green, 1.16)), m.swatch(shade(green, 1.1)), m.swatch(green), iron], -3)
    face = m.region(16, 12, lambda i, j: (214, 48, 40) if (i - 4) ** 2 + (j - 4) ** 2 < 5 else (120, 200, 110) if (i - 10) ** 2 + (j - 4) ** 2 < 3 else (236, 238, 236) if 3 < i < 13 and 7 < j < 10 else (40, 42, 46))
    m.flat("carro", "quadro", [(4, 26, 20.2), (-8, 26, 20.2), (-8, 17, 20.2), (4, 17, 20.2)], face, towards=(0, 20, 999))
    tornio(m, "carro", "motore", (5, 18, 6), (1, 0, 0), [(0, 6.0), (6, 6.0), (6.4, 4.4)], 12, m.region(12, 10, lambda i, j: shade((92, 98, 104), 0.7 if i % 2 else 1.15)), (None, iron))
    # -- the great wheel, in the plane of the cut
    m.bone("volano", (13.5, 20, -8), "carro")
    rim = m.region(48, 4, lambda i, j: shade((66, 68, 72), 0.6 if j in (0, 3) else 1.3 if i % 4 else 1.0))

    def spokes(i, j):
        a, b = (i + 0.5) / 20 - 1, (j + 0.5) / 20 - 1
        far, turn = math.hypot(a, b), math.atan2(b, a)
        if far > 1.02:
            return None
        if far > 0.84:
            return shade((196, 60, 44), 0.8 if far > 0.94 else 1.0)
        if far < 0.24:
            return (150, 156, 160)
        return shade((196, 60, 44), 0.9) if min(abs(math.remainder(turn - n * math.pi / 3, 2 * math.pi)) for n in range(6)) < 0.12 / far else None
    disc = m.region(40, 40, spokes, 0)
    tornio(m, "volano", "cerchio", (12.4, 20, -8), (1, 0, 0), [(0, 15), (0.7, 14.2), (1.5, 14.2), (2.2, 15)], 24, rim)
    for x, way in ((12.5, -1), (14.5, 1)):
        m.disc("volano", "raggi", ((x, 20, -8), (0, 0, 15), (0, 15, 0)), 24, disc, (x - way * 9, 20, -8))
    tornio(m, "carro", "albero", (5, 20, -8), (1, 0, 0), [(0, 2.0), (10, 2.0)], 8, steel, (None, steel))
    m.box("carro", "riparo", (11, 34, -24), (5, 3, 30), lambda side, i, j, w, h: YELLOW if (i + j) // 3 % 2 else (40, 41, 45))
    # -- the wire: over the edge of the step and back along the floor; the pulleys it turns round
    x, top, wall = 13.5, 97.4, -97.0
    wire = m.swatch((96, 100, 106))
    up_a, up_b, low_a, low_b = (x, 35, -10), (x, top, wall), (x, 5, -8), (x, 2.4, wall - 1)
    asta(m, "body", "filo", [up_a, up_b, (x, top, wall - 44)], 0.28, wire, 5, False)
    asta(m, "body", "filo", [low_a, low_b], 0.28, wire, 5, False)
    for y, z in ((top - 2.8, wall + 1.6), (5.0, wall + 5)):
        tornio(m, "body", "carrucola", (x - 1, y, z), (1, 0, 0), [(0, 2.9), (0.6, 2.2), (1.4, 2.2), (2, 2.9)], 12, iron, (iron, iron))
        sbarra(m, "body", "staffa", (x, y - 0.6, z), (x, y - 0.6 - (3 if y > 50 else 4.4), z - (0 if y > 50 else -1)), 1.4, 1.4, iron)
    bead = m.swatch((214, 184, 96))
    for bone, a, b in (("perle_su", up_a, up_b), ("perle_giu", low_b, low_a)):
        d = [q - p for p, q in zip(a, b)]
        far = math.sqrt(sum(v * v for v in d))
        way = [v / far for v in d]
        m.bone(bone, a, "body")
        for n in range(int(far / 6) - 1):
            c = [p + v * (6 * n + 1) for p, v in zip(a, way)]
            asta(m, bone, "perla", [tuple(c), tuple(p + v * 1.5 for p, v in zip(c, way))], 0.62, bead, 5)
    # -- the cut it has opened, wet, and the milk of the marble at its foot
    slot = m.region(2, 96, lambda i, j: (52, 47, 40) if i == 0 else (150, 142, 124), 0)
    m.flat("body", "taglio", [(x + 0.7, 96, wall + 0.94), (x - 0.7, 96, wall + 0.94), (x - 0.7, 0, wall + 0.94), (x + 0.7, 0, wall + 0.94)], slot, towards=(x, 50, 999))
    milk = m.region(28, 40, lambda i, j: (238, 234, 222, 255) if ((i - 14) / 13) ** 2 + ((j - 20) / 19) ** 2 < 0.55 + 0.35 * math.sin(i * 0.9 + j * 0.6) ** 2 else None, 0.01)
    m.flat("body", "latte", [(x + 14, 0.3, wall + 1), (x - 14, 0.3, wall + 1), (x - 14, 0.3, wall + 41), (x + 14, 0.3, wall + 41)], milk, towards=(x, 999, wall + 20))
    # -- the hose of the water, from its stand to the cut
    asta(m, "body", "tubo_acqua", [(x + 8, 0.8, 30), (x + 9, 0.8, -40), (x + 6, 0.8, -80), (x + 5, 6, wall + 6), (x + 1.4, 14, wall + 2)], 0.8, m.swatch((44, 120, 90)), 6)
    m.quad("body", "getto", [(x + 1.6, 14.4, wall + 2.4), (x + 0.4, 14.4, wall + 2.4), (x - 0.4, 10, wall + 1.1), (x + 2.2, 10, wall + 1.1)], [water.middle()] * 4, towards=(x, 60, 99))
    # -- who minds it, with the panel in the hand
    _operaio(m, "operatore", (-26, 12, 26), ((-23.6, 18, 20.4), (-28.4, 18, 20.4)), ((-24, 0, 25.6), (-28, 0, 25.6)), "body", "#CFA078", "#3A2A20")
    m.box("operatore", "pulsantiera", (-29, 17, 17), (6, 3, 4), lambda side, i, j, w, h: YELLOW if side != "up" else (214, 48, 40) if i in (1, 2) and j in (1, 2) else (40, 42, 46))
    return m
