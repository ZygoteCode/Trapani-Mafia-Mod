"""
What flies and what runs on rails, made of free faces (phase 15 [NC3-237], phase 26 [NC3-210]): the helicopter and the amphibian of the fires, the airliner and the fighter that go over the town, the regional train. See gen_mezzi.
The front towards -z; the scales are those of gen_aib, gen_navi and gen_treno.
"""
import math

import caratteri
import gen_navi as navi
import gen_treno as treno
from entita_bb import hexc, plain, shade
from gen_navi import GLASS, LAMP, LIT, STEEL, WHITE, noise
from mesh_bb import Mesh
from mezzi_comuni import BLACK, Guscio, asta, between, casco, cerchio, left, palla, right, road_wheel, sbarra, smooth, tornio


def fusoliera(m, bone, stations, paint, sides=12, d=2, group="fusoliera", caps=(None, None)):
    """A body through ovals: stations are (z, middle height, half width, half height above, half height below); paint(hand, z, y) is its drawing from the side."""
    z0, z1 = stations[0][0], stations[-1][0]
    y0, y1 = min(c - low for _, c, _, _, low in stations), max(c + up for _, c, _, up, _ in stations)
    half = sides // 2
    for hand in (1, -1):
        turn = right if hand > 0 else left
        region = m.region(math.ceil((z1 - z0) * d), math.ceil((y1 - y0) * d), lambda i, j, hand=hand: paint(hand, z0 + (i + 0.5) / d, y1 - (j + 0.5) / d))
        rows = []
        for z, c, w, up, low in stations:
            rows.append([turn((w * math.sin(t), c + (up if math.cos(t) > 0 else low) * math.cos(t), z)) for t in (math.pi * q / half for q in range(half + 1))])
        for q in range(len(rows) - 1):
            mid = (0, (stations[q][1] + stations[q + 1][1]) / 2, (stations[q][0] + stations[q + 1][0]) / 2)
            m.grid(bone, group, rows[q:q + 2], lambda p, r, c: region.at((p[2] - z0) / (z1 - z0), (y1 - p[1]) / (y1 - y0)), inside=mid)
        for end, cap, way in ((0, caps[0], -1), (-1, caps[1], 1)):
            if cap:
                z, c = stations[end][:2]
                for a, b in zip(rows[end], rows[end][1:]):
                    m.quad(bone, group, [a, b, (0, c, z)], [cap.middle()] * 3, towards=(0, c, z + 99 * way))


def piano(m, bone, group, root, tip, chord, thick, region, sweep=0.0, edge=None):
    """A wing, a fin: from its root to its tip (points at a third of its chord), how long it is at both, how thick; region a picture of it from above, its front at the top."""
    span = tuple(q - p for p, q in zip(root, tip))
    up = (0, 1, 0) if abs(span[1]) < abs(span[0]) + 1e-6 else (1, 0, 0)
    rows = {}
    for side in (1, -1):
        rows[side] = []
        for t, (x, y, z), c, h in ((0, root, chord[0], thick[0]), (1, tip, chord[1], thick[1])):
            line = [(-0.33, 0.0), (-0.18, 0.62), (0.05, 0.86), (0.35, 0.55), (0.67, 0.0)]
            rows[side].append([(x + up[0] * side * h / 2 * f, y + up[1] * side * h / 2 * f, z + c * a) for a, f in line])
        mid = between(root, tip, 0.5)
        m.grid(bone, group, rows[side], lambda p, r, c: region.at(r, c / 4) if region.w > 4 else region.middle(), inside=(mid[0], mid[1], mid[2] + 0.1))
    m.quad(bone, group, [rows[1][1][0], rows[1][1][2], rows[1][1][4], rows[-1][1][2]], [(edge or region).middle()] * 4, inside=between(root, tip, 0.5))


def elica(m, bone, at, r, axis, blades, colour, tips, wide=0.12, twist=0.35, disc=None):
    """A propeller or a rotor: blades with their tips painted and, when there is one, the disc one sees when it turns fast, in the bone <bone>_disco."""
    x, y, z = at
    flat, end = m.swatch(colour), m.swatch(tips)
    a = (1, 0, 0) if abs(axis[0]) < 0.5 else (0, 0, 1)
    b = (axis[1] * a[2] - axis[2] * a[1], axis[2] * a[0] - axis[0] * a[2], axis[0] * a[1] - axis[1] * a[0])
    for q in range(blades):
        t = q * 2 * math.pi / blades
        out = tuple(a[k] * math.cos(t) + b[k] * math.sin(t) for k in range(3))
        side = tuple(-a[k] * math.sin(t) + b[k] * math.cos(t) for k in range(3))
        spot = lambda f, s, up: tuple(c + r * f * o + r * wide * s * (e + twist * up * ax) for c, o, e, ax in zip((x, y, z), out, side, axis))  # noqa: E731
        for f0, f1, paint in ((0.08, 0.88, flat), (0.88, 1.0, end)):
            four = [spot(f0, -0.5, -1), spot(f1, -0.4, -0.4), spot(f1, 0.4, 0.4), spot(f0, 0.5, 1)]
            for way in (1, -1):
                m.quad(bone, bone + "_pala", [tuple(p + 0.03 * r / 40 * way * ax for p, ax in zip(c, axis)) for c in four], [paint.middle()] * 4, towards=tuple(c + 999 * way * ax for c, ax in zip((x, y, z), axis)))
    if disc:
        spin = m.region(48, 48, lambda i, j: (*(tips if 21.4 < math.hypot(i - 23.5, j - 23.5) else colour), 96 if 21.4 < math.hypot(i - 23.5, j - 23.5) else disc) if 3 < math.hypot(i - 23.5, j - 23.5) < 23.8 else None, 0)
        m.bone(bone + "_disco", at, bone)
        for way in (1, -1):
            m.disc(bone + "_disco", bone + "_disco", cerchio(tuple(c + 0.05 * way * ax for c, ax in zip(at, axis)), axis, r), 16, spin, tuple(c - 99 * way * ax for c, ax in zip(at, axis)))


# ---------------------------------------------------------------- against the fires

RED, YELLOW, ORANGE = hexc("#C2352B"), hexc("#F0B92A"), hexc("#E8722A")
ROSSA, VERDE = (240, 60, 50, 254), (70, 220, 110, 254)


def elicottero(colour, k):
    """The helicopter of the fires, ten metres: a round cabin almost all of glass, the engine behind the mast, the thin tail with its fin and its small rotor, the skids, the orange bucket on its rope. Invented livery."""
    m = Mesh(2671, 512, 512, 0.012)
    # the second livery is that of the base of Birgi (phase 28 [FA-34]): grey-green with a yellow band, invented too
    white, dark, steel = ((112, 122, 110) if k == 1 else (238, 238, 234)), (52, 55, 60), (158, 164, 170)
    RED = (236, 190, 48) if k == 1 else globals()["RED"]
    m.bone("body", (0, 0, 0))

    def paint(hand, z, y):
        """White over, a red band that goes to the tail, the doors with their glass."""
        front = z + 24
        for a, b in ((-17.4, -7.4), (-5.8, 3.4)):
            if a < z < b and -3.2 < y < 4.6 and front > 3:
                return (34, 46, 52) if z - a < 0.6 or b - z < 0.6 or y > 4 or y < -2.6 else shade(GLASS, 1.35 if (z + y) % 8 < 1.6 else 1.0)
            if a - 0.5 < z < b + 0.5 and -8.6 < y < 5.2 and (abs(z - a + 0.3) < 0.3 or abs(z - b - 0.3) < 0.3):
                return shade(white, 0.72)
        if z < -17.6 and y > -5.6 - (z + 24) * 0.1:
            return (34, 46, 52) if abs(z + 17.9) < 0.4 or y < -4.8 - (z + 24) * 0.1 else shade(GLASS, 1.3 if (z - y) % 7 < 1.5 else 1.0)
        band = -5.4 + max(0, z + 8) * 0.12
        if band - 1.7 < y < band + 1.7:
            return RED
        if y < -8.4:
            return shade(white, 0.74)
        return shade(white, 1.0 + 0.006 * y)
    fusoliera(m, "body", [(-26.2, -4.6, 0.6, 0.6, 0.6), (-25.4, -4.4, 3.2, 3.4, 3.2), (-23, -3.6, 5.6, 6.0, 5.4), (-18.6, -2.6, 7.0, 8.4, 7.4), (-10, -1.8, 7.7, 9.6, 8.8), (0, -1.6, 7.6, 9.8, 9.0), (7, -1.0, 6.8, 9.0, 8.0), (13, 0.4, 4.8, 6.6, 5.6),
                             (20, 2.0, 2.7, 3.2, 3.0), (36, 2.8, 2.0, 2.3, 2.2), (55, 3.6, 1.4, 1.7, 1.6)], paint, 12, caps=(None, m.swatch(white)))
    # the engine over the cabin, its intakes and its exhausts
    top = [(-10, 6.4, 3.2, 1.8, 1), (-7, 8.6, 4.8, 3.4, 2), (4, 9.2, 5.0, 4.0, 3), (12, 7.8, 3.8, 3.2, 3), (18, 5.2, 2.0, 1.6, 2)]
    fusoliera(m, "body", top, lambda hand, z, y: BLACK if z < -7.2 else RED if 8.0 < y < 9.6 else shade(white, 0.84 if (z + 10) % 8 < 0.5 else 1.0), 10, group="motore", caps=(m.swatch(BLACK), None))
    for s in (1, -1):
        tornio(m, "body", "scarico", (s * 3.0, 9.4, 11), (s * 0.35, 0.15, 1), [(0, 1.3), (4.4, 1.5)], 8, m.where.setdefault("scarico", m.swatch((96, 92, 90))), (None, m.where.setdefault("nero", m.swatch((26, 28, 30)))))
        # the skids: a tube turned up in front, on two bows
        tube = m.where.setdefault("tubo", m.swatch(dark))
        asta(m, "body", "pattino", [(s * 9.2, -15.6, -23.4), (s * 9.2, -17.4, -20), (s * 9.2, -17.6, 13)], 0.62, tube, 6)
        for z in (-12, 5):
            asta(m, "body", "traversa", [(s * 9.2, -17.4, z), (s * 8.0, -12.6, z), (s * 4.6, -9.8, z), (0, -9.4, z)], 0.55, tube, 5, False)
        piano(m, "body", "piano_coda", (s * 1.4, 3.6, 43), (s * 9.4, 3.8, 44.4), (6.0, 4.4), (0.9, 0.5), m.where.setdefault("piano", m.region(16, 8, lambda i, j: RED if i > 10 else white)))
    piano(m, "body", "deriva", (0, 3.4, 52), (0, 16.6, 57.6), (9.6, 5.6), (1.2, 0.7), m.region(20, 12, lambda i, j: RED if 7 < i < 14 else white))
    piano(m, "body", "deriva", (0, 2.6, 52.6), (0, -5.6, 55), (7.2, 4.0), (1.1, 0.6), m.swatch(white))
    asta(m, "body", "albero", [(0, 12.4, -0.6), (0, 18, -0.6)], 0.95, m.swatch(steel), 8)
    m.box("body", "luce", (-1, 13.0, 5), (2, 1, 2), lambda *_: ROSSA)
    m.box("body", "faro", (-1.5, -11.6, -16), (3, 1, 2), lambda *_: LAMP)
    for s, c in ((1, VERDE), (-1, ROSSA)):
        m.box("body", "luce_%d" % s, (s * 9.6 - 0.5, 3.4, 43.6), (1, 1, 1), lambda *_, c=c: c)
    # who flies it
    for x, name in ((-3.4, "pilota"), (3.6, "secondo")):
        m.bone(name, (x, -8, -11), "body")
        m.box(name, name + "_busto", (x - 2.4, -8, -12), (5, 6, 3), plain((44, 62, 92)))
        m.box(name, name + "_testa", (x - 2.4, -2, -13), (5, 5, 5), lambda side, i, j, w, h: (206, 160, 122))
        casco(m, name, (x, -2, -10.5), WHITE, True, 2.5, peak=False)
    # -- the rotors, that spin; the bucket
    m.bone("rotore", (0, 18, -0.6), "body")
    elica(m, "rotore", (0, 18.4, -0.6), 44, (0, 1, 0), 4, (62, 64, 68), YELLOW, 0.075, 0.12, 34)
    tornio(m, "rotore", "mozzo", (0, 17, -0.6), (0, 1, 0), [(0, 1.6), (0.8, 2.6), (2.0, 2.4), (2.8, 1.2)], 8, m.swatch(steel), (None, m.swatch(steel)))
    m.bone("rotore_coda", (1.8, 10, 57), "body")
    elica(m, "rotore_coda", (2.0, 10, 57), 7, (1, 0, 0), 4, (62, 64, 68), YELLOW, 0.24, 0.1, 40)
    asta(m, "rotore_coda", "mozzo_coda", [(0, 10, 57), (2.2, 10, 57)], 0.7, m.where["tubo"], 6)
    m.bone("cavo", (0, -10, 0), "body")
    asta(m, "cavo", "fune", [(0, -9.6, 0), (0, -74, 0)], 0.28, m.where["tubo"], 4, False)
    skin = m.region(40, 24, lambda i, j: shade(ORANGE, 1.12 if j < 3 else 0.82 if i % 10 == 0 or j % 8 == 7 else 1.0))
    tornio(m, "cavo", "benna", (0, -89, 0), (0, 1, 0), [(0, 3.2), (1.4, 5.0), (9.8, 6.0), (11.2, 6.3)], 12, skin, (m.swatch(shade(ORANGE, 0.7)), None))
    tornio(m, "cavo", "benna_dentro", (0, -89, 0), (0, 1, 0), [(9.0, 5.7), (11.1, 6.1)], 12, m.swatch(shade(ORANGE, 0.66)), hollow=True)
    m.disc("cavo", "acqua", ((0, -80, 0), (5.7, 0, 0), (0, 0, 5.7)), 12, m.region(16, 16, lambda i, j: shade((96, 150, 190), 1.16 if (i * 3 + j * 5) % 11 == 0 else 1.0)), (0, -99, 0))
    for q in range(4):
        t = (q + 0.5) * math.pi / 2
        asta(m, "cavo", "fune", [(0, -73.6, 0), (6.0 * math.cos(t), -78, 6.0 * math.sin(t))], 0.2, m.where["tubo"], 4, False)
    return m


def anfibio(colour, k):
    """The plane that drinks from the sea, twenty metres long: a hull like a boat with its step, the straight wing on top of it with two engines, the floats at its ends, the high tail; yellow, with red ends seen from far off."""
    m = Mesh(2672, 1024, 512, 0.012)
    m.bone("body", (0, 0, 0))

    def paint(hand, z, y):
        if y < -5.4 + max(0, (z - 10)) * 0.16 and z < 40:
            return shade(RED, 0.94 if y < -12 else 1.0)
        if y < -4.6 + max(0, (z - 10)) * 0.16 and z < 40:
            return (238, 238, 232)
        if -46 < z < -33.6 and 8.4 < y < 14.6 and z > -46 + (y - 8.4) * 0.5:
            return (40, 48, 56) if (z + 46) % 4.2 < 0.6 or y < 9 or y > 14 else shade(GLASS, 1.3 if (z + y) % 7 < 1.6 else 1.0)
        if -24 < z < 26 and 2.6 < y < 5.4 and z % 10 < 3.4:
            return shade(GLASS, 0.9)
        if 4 < z < 13 and abs(y - 3) < 6 and (abs(z - 4.3) < 0.3 or abs(z - 12.7) < 0.3 or abs(abs(y - 3) - 5.7) < 0.3):
            return shade(YELLOW, 0.72)  # the door
        return shade(YELLOW, 1.0 + 0.005 * y - (0.08 if z % 17 < 0.5 else 0))
    # a hull: the stations are ovals pinched below into a keel
    stations = [(-70.4, -1, 0.8, 1.0, 1.0), (-69, -1, 3.4, 3.6, 4.4), (-64, 0, 6.6, 7.0, 9.0), (-55, 1.0, 8.8, 9.8, 13.2), (-46, 1.6, 9.8, 11.2, 16.0), (-38, 1.8, 10.2, 13.8, 17.2), (-26, 1.8, 10.3, 13.6, 17.6), (0, 1.8, 10.2, 13.2, 17.4), (12, 2.2, 9.8, 12.4, 16.4),
                (13, 3.0, 9.6, 11.6, 12.6), (32, 4.4, 7.6, 9.6, 9.0), (52, 6.4, 5.0, 7.6, 5.6), (72, 8.6, 2.6, 5.4, 3.0), (83, 10.0, 1.0, 2.2, 1.2)]
    z0, z1, y0, y1 = -70.4, 83, -16, 16
    for hand in (1, -1):
        turn, region = right if hand > 0 else left, m.region(308, 66, lambda i, j, hand=hand: paint(hand, z0 + (i + 0.5) / 2.008, y1 - (j + 0.5) / 2.06))
        rows = []
        for z, c, w, up, low in stations:
            # over the knee an oval, under it straight planes to the keel
            line = [(w * math.sin(t), c + up * math.cos(t)) for t in (math.pi / 2 * q / 4 for q in range(5))] + [(w * 0.99, c - low * 0.34), (w * 0.86, c - low * 0.62), (0, c - low)]
            rows.append([turn((x, y, z)) for x, y in line])
        for q in range(len(rows) - 1):
            mid = (0, (stations[q][1] + stations[q + 1][1]) / 2, (stations[q][0] + stations[q + 1][0]) / 2)
            m.grid("body", "scafo", rows[q:q + 2], lambda p, r, c: region.at((p[2] - z0) / (z1 - z0), (y1 - p[1]) / (y1 - y0)), inside=mid)
        for end, way in ((0, -99), (-1, 99)):
            for a, b in zip(rows[end], rows[end][1:]):
                z, c = stations[end][:2]
                m.quad("body", "scafo", [a, b, (0, c, z)], [m.where.setdefault("giallo", m.swatch(YELLOW)).middle()] * 3, towards=(0, c, z + way))
    # the wing, one straight piece on its back, the tail
    top = m.region(112, 26, lambda i, j: RED if i > 86 else shade(YELLOW, 0.86 if j in (18, 19) and 8 < i < 84 or i % 28 == 0 else 1.0))
    skin = m.region(40, 14, lambda i, j: RED if i > 28 else shade(YELLOW, 0.9 if j == 9 else 1.0))
    for s in (1, -1):
        piano(m, "body", "ala", (0, 18.4, -12), (s * 112, 20.4, -12), (26, 21), (4.4, 2.4), top)
        piano(m, "body", "piano_coda", (0, 33, 68), (s * 38, 33.6, 69), (15, 10), (2.0, 1.2), skin)
        x = s * 34

        def nacelle(hand, z, y):
            return (52, 55, 60) if z < -35.4 else (26, 28, 30) if -9 < z < -4 and y < 17 else RED if -31 < z < -28.6 else shade(YELLOW, 1.0)
        for hand in (1,):
            stat = [(-38, 20, 3.0, 3.0, 3.0), (-36.6, 20, 4.8, 4.8, 5.0), (-28, 20, 5.4, 5.4, 6.0), (-10, 20.4, 5.0, 4.8, 5.6), (0, 21, 3.4, 3.0, 4.0), (6, 21, 1.0, 1.0, 1.2)]
            ring = lambda st: ((x, st[1] + (st[3] - st[4]) / 2, st[0]), (st[2], 0, 0), (0, (st[3] + st[4]) / 2, 0))  # noqa: E731
            coat = m.where.setdefault("gondola", m.region(24, 44, lambda i, j: nacelle(1, -38 + j, 20)))
            m.tube("body", "motore", [ring(q) for q in stat], 12, coat, (m.where.setdefault("bocca", m.swatch((40, 42, 46))), None))
        for z in (-20,):
            tornio(m, "body", "scarico", (x + s * 4.6, 18.6, -14), (s * 0.3, -0.2, 1), [(0, 1.0), (5, 1.2)], 8, m.where.setdefault("scarico", m.swatch((80, 74, 70))), (None, m.where["bocca"]))
        float_ = [(-24, 8.6, 0.6), (-21, 8.6, 2.6), (-12, 8.8, 3.4), (-2, 9.4, 2.4), (4, 10.4, 0.6)]
        m.tube("body", "galleggiante", [((s * 92, y, z), (r_, 0, 0), (0, r_ * 1.1, 0)) for z, y, r_ in float_], 8, m.where.setdefault("rosso", m.swatch(RED)))
        for z in (-17, -8):
            asta(m, "body", "montante", [(s * 92, 11, z), (s * 91, 19, z + 1)], 0.8, m.where.setdefault("acciaio", m.swatch(STEEL)), 5, False)
        asta(m, "body", "montante", [(s * 9.4, 6, -12), (s * 28, 18, -12)], 0.9, m.where["acciaio"], 5, False)
        m.box("body", "luce_%d" % s, (112 if s > 0 else -113, 20, -14), (1, 1, 2), lambda *_, s=s: VERDE if s > 0 else ROSSA)
        m.bone("elica_" + ("destro" if s > 0 else "sinistro"), (x, 20, -39), "body")
        e = "elica_" + ("destro" if s > 0 else "sinistro")
        elica(m, e, (x, 20, -39.4), 13, (0, 0, 1), 4, (58, 60, 64), YELLOW, 0.17, 0.3, 40)
        tornio(m, e, "ogiva_%d" % s, (x, 20, -38.4), (0, 0, -1), [(0, 2.4), (2.4, 2.0), (4.6, 0.3)], 8, m.where["rosso"])
    piano(m, "body", "deriva", (0, 12, 64), (0, 46, 74), (26, 14), (3.6, 1.6), m.region(40, 26, lambda i, j: RED if i > 26 else shade(YELLOW, 0.9 if j == 17 else 1.0)))
    m.box("body", "faro", (-1.5, 3, -70.6), (3, 2, 1), lambda *_: LAMP)
    m.box("body", "lampeggiante", (-1, 46, 73), (2, 1, 2), lambda *_: ROSSA)
    return m


# ---------------------------------------------------------------- over the town

def aereo(colour, k):
    """A small airliner with two engines under its wings, thirty-seven metres: white, the tail blue with a yellow sun. Nobody's."""
    m = Mesh(2673, 512, 512, 0.01)
    blue, sun = hexc("#1F5E9C"), hexc("#F2C14A")
    m.bone("body", (0, 0, 0))

    def paint(hand, z, y):
        if 1.0 < y < 2.4 and -58 < z < 46 and z % 3 > 1.1:
            return LIT if noise(z // 3, 2) < 0.85 else GLASS
        if z < -66 and 1.4 < y < 4.2 and z > -73 + (y - 1.4):
            return shade(GLASS, 0.7)
        if -61.4 < z < -58.8 and -3 < y < 5 and (z < -61 or z > -59.2):
            return shade(WHITE, 0.8)
        if z > 40 and y > 9 - (z - 40) * 0.3:
            return blue
        return shade(WHITE, 0.86 if y < -5 else 1.0 + 0.005 * y)
    fusoliera(m, "body", [(-75, -2, 0.5, 0.5, 0.5), (-74, -1.6, 2.6, 2.8, 2.6), (-71, -0.8, 5.0, 5.4, 4.8), (-66, -0.2, 7.2, 7.8, 7.0), (-58, 0, 8, 8.2, 8), (0, 0, 8, 8.2, 8), (44, 0, 8, 8.2, 8), (58, 1.4, 6.4, 6.8, 6.4), (70, 3.2, 3.6, 4.4, 3.6), (79, 4.6, 1.0, 1.6, 1.0)], paint, 12, caps=(m.swatch(WHITE), m.swatch(blue)))
    wing = m.region(66, 20, lambda i, j: shade(STEEL, 0.86 if j in (14, 15) or i % 22 == 0 else 1.0))
    tail = m.region(26, 12, lambda i, j: shade(STEEL, 0.88 if j == 8 else 1.0))
    for s in (1, -1):
        piano(m, "body", "ala", (s * 6, -5, -6), (s * 66, 0.6, 26), (26, 8), (2.8, 0.9), wing)
        piano(m, "body", "aletta", (s * 65.8, 0.4, 26.4), (s * 67.4, 8.6, 31), (7, 3.6), (0.8, 0.5), m.where.setdefault("blu", m.swatch(blue)))
        piano(m, "body", "piano", (s * 2, 5, 66), (s * 25, 7, 77), (13, 6), (1.4, 0.6), tail)
        engine = m.where.setdefault("motore", m.region(16, 24, lambda i, j: blue if j > 15 else shade(WHITE, 0.9 if j < 2 else 1.0)))
        tornio(m, "body", "motore", (s * 23, -8.6, -18), (0, 0, 1), [(0, 3.5), (1.4, 4.2), (10, 4.2), (17, 2.8), (20, 1.8)], 12, engine, (None, m.where.setdefault("nero", m.swatch((40, 44, 50)))))
        m.disc("body", "motore_ventola", cerchio((s * 23, -8.6, -17.2), (0, 0, -1), 3.4), 12, m.where.setdefault("ventola", m.region(16, 16, lambda i, j: (190, 194, 198) if math.hypot(i - 7.5, j - 7.5) < 2 else (40, 44, 50) if int(math.atan2(j - 7.5, i - 7.5) * 4) % 2 else (70, 76, 82))), (s * 23, -8.6, 0))
        sbarra(m, "body", "pilone", (s * 23, -4.4, -11), (s * 23, -3.0, 2), 1.0, 3.0, m.where.setdefault("bianco", m.swatch(WHITE)))
        m.box("body", "luce_%d" % s, (s * 66.6 - 0.5, 0.4, 23), (1, 1, 2), lambda *_, s=s: navi.GREEN if s > 0 else navi.RED)
    piano(m, "body", "deriva", (0, 6, 60), (0, 33, 77), (22, 9), (1.8, 0.8), m.region(30, 24, lambda i, j: sun if math.hypot(i - 17, (j - 11)) < 5.4 else blue))
    m.box("body", "faro", (-1, -8.6, -40), (2, 1, 2), lambda *_: LAMP)
    m.box("body", "lampeggiante", (-1, 8, -8), (2, 1, 2), lambda *_: navi.RED)
    return m


def caccia(colour, k):
    """
    The jet of the game, thirteen metres, two seats one behind the other (phase 28 [FA-37, FA-38, FA-45]): a swept wing, a tail like a V, an air intake on each side. It is nobody's: no aircraft looks like this, and there is nothing
    under its wings. The liveries: 0 the grey of who keeps watch, 1 white, turquoise and coral of the invented team, 2 white and orange of who is learning. A unit is a sixteenth of a block. The wheels are a bone of their own.
    """
    m = Mesh(2674, 512, 512, 0.012)
    grey, belly, top = [((132, 142, 152), (160, 168, 174), (112, 122, 134)), ((240, 241, 238), (46, 166, 170), (240, 241, 238)), ((238, 239, 236), (238, 239, 236), (232, 112, 40))][k]
    accent, dark = [(92, 102, 114), (226, 92, 74), (232, 112, 40)][k], (44, 48, 54)
    m.bone("body", (0, 0, 0))
    inside = lambda z, y: -73 < z < -15 and y > 7.4  # noqa: E731

    def paint(hand, z, y):
        if inside(z, y):
            return None  # the cockpit is open under the glass
        if z < -92:
            return dark
        line = -1.4 + 3.4 * math.sin((z + 90) / 34)
        c = belly if y < line else accent if y < line + 1.7 and k else grey if y < 6 else top if k != 1 else grey
        if k == 1 and z > 52 and y > line + 1.7:
            c = accent if (z + y * 1.4) % 16 < 8 else c
        if abs(z + 80) < 0.4 or abs(z - 8) < 0.4 or abs(z - 48) < 0.4 or abs(z - 88) < 0.4:
            c = shade(c, 0.82)
        if -66 < z < -58 and -5 < y < -4:
            return shade(c, 0.7)
        return c
    fusoliera(m, "body", [(-104, -1.0, 0.5, 0.5, 0.5), (-99, -0.8, 2.6, 2.4, 2.4), (-88, 0, 5.4, 5.0, 4.8), (-74, 0.8, 7.6, 7.4, 6.4), (-52, 1.2, 9.2, 8.4, 7.6), (-16, 1.4, 10.0, 9.6, 8.4), (18, 1.4, 10.0, 10.0, 8.4), (52, 1.2, 8.8, 9.0, 7.8), (84, 1.0, 6.8, 6.8, 6.6), (98, 1.0, 5.8, 5.8, 5.8)],
              paint, 16, caps=(m.swatch(dark), None))
    # the cockpit: a tub, two seats, what there is to read, the two who fly
    tub, seat, belt = m.swatch((58, 62, 66)), m.swatch((46, 50, 44)), m.swatch((150, 40, 36))
    ring = [(-73, 4.2), (-60, 6.6), (-36, 7.2), (-15, 6.4)]
    for turn in (right, left):
        m.grid("body", "abitacolo", [[turn((w, 9.4, z)) for z, w in ring], [turn((w * 0.9, -3.0, z)) for z, w in ring]], lambda *_: tub.middle(), towards=(0, 4, -44))
    for (za, wa), (zb, wb) in zip(ring, ring[1:]):
        m.quad("body", "abitacolo", [(wa * 0.9, -3, za), (-wa * 0.9, -3, za), (-wb * 0.9, -3, zb), (wb * 0.9, -3, zb)], [tub.middle()] * 4, towards=(0, 99, -40))
    for z, w in ((-73, 4.2), (-15, 6.4)):
        m.quad("body", "abitacolo", [(w, 9.4, z), (-w, 9.4, z), (-w * 0.9, -3, z), (w * 0.9, -3, z)], [tub.middle()] * 4, towards=(0, 4, -44))
    clock = m.region(20, 12, lambda i, j: (26, 28, 32) if (i - 4.5) ** 2 + (j - 5.5) ** 2 > 9 and (i - 14.5) ** 2 + (j - 5.5) ** 2 > 9 else (96, 214, 178, 254) if (i + j) % 5 == 0 else (40, 46, 50))
    for q, z in enumerate((-46, -21)):  # the seats
        m.box("body", "seggiolino_%d" % q, (-4, -2, z - 8), (8, 3, 9), lambda *_: (52, 58, 50))
        m.box("body", "schienale_%d" % q, (-4, 0, z), (8, 13, 3), lambda side, i, j, w, h: (170, 48, 40) if side == "front" and i in (1, 6) and j > 3 else (52, 58, 50))
        m.box("body", "poggiatesta_%d" % q, (-3, 12, z - 0.6), (6, 5, 3), lambda *_: (36, 38, 40))
        m.flat("body", "cruscotto", [(5.2, 9.6, z - 15.4), (-5.2, 9.6, z - 15.4), (-5.2, 3.4, z - 14.2), (5.2, 3.4, z - 14.2)], clock, towards=(0, 8, z))
        m.quad("body", "cruscotto_sopra", [(5.6, 9.8, z - 19), (-5.6, 9.8, z - 19), (-5.4, 9.6, z - 15.2), (5.4, 9.6, z - 15.2)], [m.where.setdefault("nero", m.swatch((28, 30, 32))).middle()] * 4, towards=(0, 99, z))
        asta(m, "body", "barra", [(0, -2, z - 11), (0, 4.4, z - 10)], 0.5, m.where["nero"], 5)
        who = m.bone("pilota" if q == 0 else "secondo", (0, 0, z), "body")
        suit = [(84, 98, 74), (40, 120, 124), (212, 100, 40)][k]
        m.box(who, "busto_%d" % q, (-3.5, 1, z - 4), (7, 9, 4), lambda side, i, j, w, h: shade(suit, 0.8) if j > 6 or side == "front" and i == 3 else suit)
        for s in (1, -1):
            asta(m, who, "braccio", [(s * 4.4, 8.6, z - 2), (s * 4.8, 3.6, z - 5), (s * 1.0, 3.8, z - 10)], 1.4, m.where.setdefault("tuta", m.swatch(suit)), 6)
            asta(m, who, "gamba", [(s * 2.2, 1.8, z - 4), (s * 2.6, 2.0, z - 12)], 1.7, m.where["tuta"], 6)
        palla(m, who, "casco", (0, 13.2, z - 2.4), 3.6, m.where.setdefault("casco", m.swatch([(196, 200, 202), (236, 238, 236), (236, 238, 236)][k])), 10)
        m.box(who, "visiera_%d" % q, (-2.6, 12.2, z - 6.4), (5, 2, 1), lambda *_: (24, 40, 48))
        m.box(who, "maschera_%d" % q, (-1.4, 10.2, z - 6.2), (3, 2, 2), lambda *_: (50, 54, 52))
    # the glass, with the bow that divides it
    m.bone("vetri", (0, 0, 0), "body")
    dome = [(-78, 0.3, 0.2), (-72, 4.4, 3.4), (-62, 6.4, 7.4), (-48, 7.4, 9.8), (-34, 7.4, 9.8), (-22, 6.6, 7.2), (-10, 3.4, 2.4), (-4, 0.4, 0.3)]
    base = lambda z: 7.6 + 1.6 * smooth((z + 78) / 50)  # noqa: E731
    rows = [[(w * math.cos(t), base(z) + up * math.sin(t), z) for t in (math.pi * q / 10 for q in range(11))] for z, w, up in dome]
    pane = m.region(30, 20, lambda i, j: (188, 214, 222, 128) if (i + j) % 13 < 2 else (120, 160, 176, 84), 0)
    for r in range(len(rows) - 1):
        m.grid("vetri", "tettuccio", rows[r:r + 2], lambda p, q, c, r=r: pane.at((r + q) / (len(rows) - 1), c / 10), inside=(0, base(-40), sum(p[2] for p in (rows[r][0], rows[r + 1][0])) / 2))
    for z, w, up in ((-62, 6.5, 7.5), (-35, 7.5, 9.9), (-13, 4.5, 3.6)):
        asta(m, "body", "arco", [(w * math.cos(t), base(z) + up * math.sin(t), z) for t in (math.pi * q / 8 for q in range(9))], 0.45, m.where.setdefault("bordo", m.swatch(shade(grey, 0.72))), 5)
    # the intakes
    skin = m.region(48, 16, lambda i, j: shade(belly if j > 9 else grey, 0.86 if i % 16 == 15 else 1.0))
    for s in (1, -1):
        rings = [((s * 12.4, 0.6, -20), (3.6, 0, 0), (0, 6.2, 0)), ((s * 12.6, 0.8, -6), (3.8, 0, 0), (0, 6.4, 0)), ((s * 11, 1.0, 16), (3.4, 0, 0), (0, 6, 0)), ((s * 8.4, 1.2, 44), (1.6, 0, 0), (0, 4.4, 0))]
        m.tube("body", "presa_aria", rings, 10, skin, (m.where["nero"], None))
        m.tube("body", "presa_labbro", [((s * 12.4, 0.6, -20.4), (3.9, 0, 0), (0, 6.6, 0)), ((s * 12.4, 0.6, -18.4), (3.9, 0, 0), (0, 6.6, 0))], 10, m.where["bordo"], (m.where["nero"], None))
    # the wings, the tail; what moves at their edge is drawn

    def wing(i, j):
        if j < 1:
            return shade(grey, 0.72)
        if j == 22 or (j > 22 and i in (6, 20)):
            return shade(grey, 0.7)
        if k and i > 21:
            return accent
        if k == 1 and 8 < i + j * 0.6 < 14:
            return belly
        return shade(grey, 0.93 if i % 9 == 0 else 1.0)
    plane, fin = m.region(28, 32, wing), m.region(20, 24, lambda i, j: accent if (k and j < 24 and i > 11) or (not k and i > 17) else shade(grey, 0.8 if j == 17 else 1.0))
    tip = m.swatch(accent)
    for s in (1, -1):
        piano(m, "body", "ala", (s * 8, -1.0, 4), (s * 84, -3.4, 46), (64, 22), (5.4, 1.6), plane, edge=tip)
        piano(m, "body", "coda", (s * 4.6, 6.4, 80), (s * 32, 40, 99), (33, 16), (3.0, 1.0), fin, edge=tip)
        m.box("body", "luce_ala_%d" % s, (s * 84 - 1, -4, 40), (2, 2, 3), lambda *_, s=s: (46, 196, 92, 254) if s > 0 else (214, 44, 36, 254))
    # the exhaust, with what glows in it
    tornio(m, "body", "scarico", (0, 1, 97), (0, 0, 1), [(0, 5.9), (6, 5.0)], 14, m.where["bordo"])
    tornio(m, "body", "scarico_dentro", (0, 1, 102.8), (0, 0, -1), [(0, 4.8), (7, 3.4)], 14, m.where["nero"], (None, m.where.setdefault("fuoco", m.swatch((255, 150, 60, 254)))), hollow=True)
    m.box("body", "luce_coda", (-1, 7.6, 96), (2, 1, 3), lambda *_: LAMP)
    m.box("body", "luce_atterraggio", (-1.5, -5.6, -90), (3, 2, 1), lambda *_: LAMP)
    # three legs
    m.bone("carrello", (0, 0, 0), "body")
    strut = m.swatch((206, 210, 212))
    asta(m, "carrello", "gamba_carrello", [(0, -5, -70), (0, -20, -72)], 1.0, strut, 6)
    road_wheel(m, "ruota_muso", (0, -21, -72), 4.6, 2.6, parent="carrello", key="ruota_muso", sides=14)
    for s in (1, -1):
        asta(m, "carrello", "gamba_carrello", [(s * 20, -3, 16), (s * 26, -19, 18)], 1.2, strut, 6)
        road_wheel(m, "ruota_%s" % ("destra" if s > 0 else "sinistra"), (s * 27, -20, 18), 5.6, 3.4, parent="carrello", key="ruota_ala", sides=14)
        m.quad("carrello", "portello", [(s * 14, -4, 6), (s * 14, -4, 28), (s * 16, -13, 26), (s * 16, -13, 8)], [m.where["bordo"].middle()] * 4, towards=(s * 99, -8, 16))
        m.quad("carrello", "portello", [(s * 14, -4, 6), (s * 14, -4, 28), (s * 16, -13, 26), (s * 16, -13, 8)], [m.where["bordo"].middle()] * 4, towards=(-s * 99, -8, 16))
    return m


# ---------------------------------------------------------------- the regional train

def carrozza(colour, k):
    """A car of the regional train between Trapani and Marsala, twenty-six metres: the sides, the doors and the seats are those of gen_treno; the cab is one curve that leans back, with a single glass, two lamps a side and the board
    with where it goes."""
    from mezzi_acqua import Senza
    m = Mesh(2675, 1024, 512, 0.012)
    treno.carrozza(Senza(m, "fianco_", "tetto_", "muso_", "cartello", "carrello_", "ruota_", "clima_", "testata"))
    HW, FLOOR, WAIST, TOP, ROOF, LONG = treno.HALF_W, treno.FLOOR_Y, treno.WAIST, treno.TOP, treno.ROOF, treno.LONG
    blue, yellow, white, grey, dark = treno.BLUE, treno.YELLOW, treno.WHITE, treno.GREY, treno.DARK
    end, low = LONG / 2, FLOOR - 3
    # the sides: glass where the windows and the doors are, a rounded edge to the roof

    def side(hand, z, y):
        c = treno.side(z, y)
        if len(c) == 4 and c[3] < 200:
            return None
        return shade(c, 0.9) if any(abs(abs(z - d) - 6.9) < 0.25 for d in treno.DOORS) and y > FLOOR else c
    nose = [(0, -end - 13), (4, -end - 12.6), (8, -end - 11), (10.6, -end - 7.6), (HW, -end - 1)]
    tail = [(HW, end - 0.6), (HW - 0.4, end), (0, end)]
    stops = (-90, -70, -30, 0, 30, 70, 90)

    def front(a, y):
        x = abs(a)
        if 16.4 < y < 27 and x < 11.4:
            return None
        if 15.6 < y < 27.8 and x < 12.4:
            return dark
        if 11.4 < y < 14 and 6.6 < x < 13.4:
            return treno.LAMP if (x - 6.6) % 3.4 < 2.6 and 11.8 < y < 13.6 else (60, 64, 70)
        if 10 < y < 11 and 6.6 < x < 13.4:
            return treno.RED if y > 10.3 and (x - 6.6) % 3.4 < 2.6 else (60, 64, 70)
        if y < FLOOR - 1.4:
            return grey
        return yellow if y < FLOOR + 0.6 else blue if 14.4 < y < 28.4 or x > 13.8 and y > 14 else white
    shell = Guscio(m, nose, tail, lambda z: HW, low, ROOF, lambda y: 1.4 * max(0, (y - 24) / 6) ** 2 + 0.8 * max(0, (8 - y) / 2) ** 2, lambda y: 7.6 * max(0, (y - 14.4) / 15.6) ** 1.1, stops=stops, over=20, bone="cassa", d=2)
    shell.walls(side, front, lambda a, y: dark if abs(a) < 5 and y < 26 else white, (0, 0.12, 0.35, 0.55, 0.8, 0.93, 1), "fianco")
    shell.roof(m.region(24, 100, lambda i, j: shade(white, 0.88 if j % 12 == 0 else 0.97)), ((0.88, 0.9, 0.8), (0.6, 1.5, 2.0), (0, 1.8, 3.0)))
    m.bone("vetri", (0, WAIST, 0), "cassa")
    pane = m.region(64, 16, lambda i, j: (206, 222, 232, 150) if (i + j) % 21 in (3, 4) else (70, 92, 112, 130), 0)
    shell.panes("vetri", -end + 1, end - 2, WAIST - 0.4, TOP + 0.4, pane, 6, tall=1)
    for d in treno.DOORS:
        shell.panes("vetri", d - 6.6, d + 6.6, WAIST - 0.4, TOP, pane, 1, tall=1, off=-0.2, group="vetro_porta")
    shell.screen("vetri", 11.8, 16.0, 27.4, m.region(48, 20, lambda i, j: (206, 222, 232, 130) if 30 < i * 1.2 + j < 36 else (34, 46, 56, 170), 0), cuts=4)
    shell.lining(lambda z, y: None if WAIST <= y < TOP and side(1, z, y) is None else shade((214, 216, 212), 0.86 if y < WAIST else 1.0), FLOOR, ROOF, -0.7, -end + 1, end - 1, bone="cassa", levels=(0, 0.4, 0.8, 1))
    # the board over the glass, the desk, the wiper, the coupling, the pipes
    text = (255, 184, 64, 254)
    board = m.region(56, 9, lambda i, j: text if caratteri.punto("REGIONALE", i - 3, j - 1) else (30, 30, 34), 0)
    z = lambda y: shell.skin(0, y, 0.25)[2]  # noqa: E731
    m.flat("cassa", "cartello", [(6, 29.0, z(29.0)), (-6, 29.0, z(29.0)), (-6, 26.8, z(26.8)), (6, 26.8, z(26.8))], board, towards=(0, 28, -999))
    black, iron, steel = m.swatch((34, 36, 40)), m.swatch((58, 60, 64)), m.swatch((150, 156, 162))
    m.grid("cassa", "banco", [[(-10, 15.6, -end - 5), (10, 15.6, -end - 5)], [(-10, 16.4, -end - 1), (10, 16.4, -end - 1)], [(-10, 10, -end + 1), (10, 10, -end + 1)]], lambda *_: black.middle(), towards=(0, 40, 0))
    asta(m, "cassa", "tergi", [(1, 16.4, z(16.4) - 0.1), (6, 22.4, shell.skin(6, 22.4, 0.3)[2])], [0.25, 0.15], black, 4)
    for s in (1, -1):
        tornio(m, "cassa", "respingente", (s * 7, 7.6, -end - 10.4), (0, 0, -1), [(0, 0.8), (2.4, 0.8), (2.6, 1.7), (3.2, 1.7)], 8, iron, (None, steel))
        tornio(m, "cassa", "respingente", (s * 7, 7.6, end - 0.6), (0, 0, 1), [(0, 0.8), (1.6, 0.8), (1.8, 1.7), (2.4, 1.7)], 8, iron, (None, steel))
    asta(m, "cassa", "gancio", [(0, 7.4, -end - 11), (0, 7.0, -end - 14)], 0.9, iron, 6)
    prof = lambda a: [(a, 31.2), (a + 2, 34), (a + 20, 34), (a + 22, 31.2)]  # noqa: E731
    vent, lid = m.region(14, 20, lambda i, j: shade((196, 200, 204), 0.74 if j % 4 == 0 and 1 < i < 12 else 1.0)), m.swatch((186, 190, 194))
    for a in (-50, 30):
        p = prof(a)
        for (za, ya), (zb, yb) in zip(p, p[1:]):
            m.flat("cassa", "clima", [(7, ya, za), (-7, ya, za), (-7, yb, zb), (7, yb, zb)], vent if ya == yb else lid, towards=(0, 999, (za + zb) / 2 + (za + zb - 2 * a - 22) * 30))
        for s in (1, -1):
            m.quad("cassa", "clima", [(s * 7, y, z_) for z_, y in p], [lid.middle()] * 4, towards=(s * 99, 30, a + 11))
    # the bogies: a frame, the springs, four wheels with their flange
    rim = m.region(14, 14, lambda i, j: shade((120, 124, 130), 1.2 if math.hypot(i - 6.5, j - 6.5) > 6 else 0.7 if math.hypot(i - 6.5, j - 6.5) > 5 else 0.5 if math.hypot(i - 6.5, j - 6.5) < 1.6 else 0.9))
    for c in (-72, 72):
        for s in (1, -1):
            sbarra(m, "body", "carrello", (s * 9.4, 4.4, c - 13), (s * 9.4, 4.4, c + 13), 1.4, 2.2, black)
            for dz in (-9, 9):
                tornio(m, "body", "ruota", (s * 6.6, 3.5, c + dz), (s, 0, 0), [(0, 3.8), (0.5, 3.8), (0.5, 3.5), (1.9, 3.4)], 14, iron, (None, rim))
                tornio(m, "body", "boccola", (s * 9.6, 3.5, c + dz), (s, 0, 0), [(0, 1.5), (1.4, 1.2)], 8, iron, (None, steel))
            tornio(m, "body", "molla", (s * 9.4, 4.8, c), (0, 1, 0), [(0, 1.8), (2.6, 1.8)], 8, m.where.setdefault("molla", m.region(4, 6, lambda i, j: shade(STEEL, 0.6 if j % 2 else 1.0))))
        sbarra(m, "body", "carrello", (-9.4, 4.0, c), (9.4, 4.0, c), 6, 2.4, black)
    return m


def binario(colour, k):
    """Three metres of track: five sleepers of oak gone grey, two rails with their foot, their web and their bright head, the plates and the screws. It lies along z, its top 4.8 pixels up."""
    m = Mesh(2691, 128, 64, 0.03)
    m.bone("body", (0, 0, 0))
    wood = m.region(41, 5, lambda i, j: shade((104, 88, 70), 0.8 if (i * 7 + j * 3) % 13 == 0 else 1.1 if (i * 3 + j * 11) % 17 == 0 else 0.95))
    end = m.swatch((92, 77, 60))
    foot, web, head, side = m.swatch((108, 74, 52)), m.swatch((86, 60, 44)), m.region(4, 48, lambda i, j: shade((196, 198, 200), 0.9 if i in (0, 3) else 1.1)), m.swatch((122, 86, 62))
    plate = m.swatch((74, 62, 54))
    for n in range(5):
        z = -24 + 4.8 + 9.6 * n
        four = lambda y: [(20.5, y, z - 2), (-20.5, y, z - 2), (-20.5, y, z + 2), (20.5, y, z + 2)]  # noqa: E731
        m.flat("body", "traversa", four(2.0), wood, towards=(0, 999, z))
        for zz, way in ((z - 2, -1), (z + 2, 1)):
            m.quad("body", "traversa", [(20.5, 2, zz), (-20.5, 2, zz), (-20.5, -1, zz), (20.5, -1, zz)], [end.middle()] * 4, towards=(0, 0, way * 999))
        for s in (1, -1):
            m.quad("body", "traversa", [(s * 20.5, 2, z - 2), (s * 20.5, 2, z + 2), (s * 20.5, -1, z + 2), (s * 20.5, -1, z - 2)], [end.middle()] * 4, towards=(s * 999, 0, z))
            m.quad("body", "piastra", [(s * 11.9 + 2.2, 2.12, z - 1.4), (s * 11.9 - 2.2, 2.12, z - 1.4), (s * 11.9 - 2.2, 2.12, z + 1.4), (s * 11.9 + 2.2, 2.12, z + 1.4)], [plate.middle()] * 4, towards=(s * 11.9, 999, z))
    for s in (1, -1):
        x = s * 11.9
        profile = [(1.1, 2.2, foot), (0.35, 2.7, foot), (0.35, 3.9, web), (0.62, 4.1, side), (0.62, 4.7, side)]
        for hand in (1, -1):
            for (xa, ya, _), (xb, yb, c) in zip(profile, profile[1:]):
                m.quad("body", "rotaia", [(x + hand * xa, ya, -24), (x + hand * xa, ya, 24), (x + hand * xb, yb, 24), (x + hand * xb, yb, -24)], [c.middle()] * 4, towards=(x + hand * 99, ya + 30 * (yb - ya < 0.6), 0))
        m.flat("body", "rotaia", [(x + 0.62, 4.8, -24), (x - 0.62, 4.8, -24), (x - 0.62, 4.8, 24), (x + 0.62, 4.8, 24)], head, towards=(x, 999, 0))
    return m


def sbarra_ferrovia(colour, k):
    """The bar of a level crossing: five metres of a pole striped red and white that gets thinner, its counterweight, two small lamps; it lies along x, to the right of its pivot, and hangs from it."""
    m = Mesh(2692, 128, 32, 0.012)
    m.bone("body", (0, 0, 0))
    paint = m.region(80, 4, lambda i, j: shade((206, 40, 34) if i // 8 % 2 == 0 else (240, 240, 236), 1.05 if j < 2 else 0.86))
    long_ = 76
    for y, z, way in ((0.9, 0, (0, 99, 0)), (-0.9, 0, (0, -99, 0)), (0, 0.9, (0, 0, 99)), (0, -0.9, (0, 0, -99))):
        if y:
            four = [(0, y, -0.9), (0, y, 0.9), (long_, y * 0.6, 0.55), (long_, y * 0.6, -0.55)]
        else:
            four = [(0, 0.9, z), (long_, 0.55, z * 0.6), (long_, -0.55, z * 0.6), (0, -0.9, z)]
        m.quad("body", "sbarra", four, [paint.at(p[0] / long_, 0.25 if y > 0 or not y and p[1] > 0 else 0.9) for p in four], towards=tuple(v + (long_ / 2 if n == 0 else 0) for n, v in enumerate(way)))
    m.quad("body", "sbarra", [(long_, 0.55, 0.55), (long_, 0.55, -0.55), (long_, -0.55, -0.55), (long_, -0.55, 0.55)], [paint.at(0.99, 0.5)] * 4, towards=(long_ + 99, 0, 0))
    m.box("body", "contrappeso", (-12, -3, -2), (10, 5, 4), plain((52, 54, 58)))
    lamp = m.region(3, 3, lambda i, j: (255, 70, 50, 254), 0)
    for x in (38, 74):
        for way in (1, -1):
            m.flat("body", "lumino", [(x + 1.4, 2.6, way * 0.95), (x - 1.4, 2.6, way * 0.95), (x - 1.4, 0.4, way * 0.95), (x + 1.4, 0.4, way * 0.95)], lamp, towards=(x, 1.5, way * 99))
    return m
