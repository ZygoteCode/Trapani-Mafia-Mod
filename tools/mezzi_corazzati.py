"""
The two heavy ones of the training ground (phase 28 [FA-42, FA-44]): a wheeled one that carries six people behind small thick panes, and a tracked one with a round turret. Both are drawings of the game: no make, no model, no measure
of a real one; the first has the snout of an old lorry and three axles as far from one another, the second the look of a toy, a bowl turned upside down on two tracks. Nothing on them says what they are for. See gen_mezzi.

The tracked one has bones the game moves by itself (client Cingoli): torre and canna, that turn and rise; cinghia_dx_0...3 and cinghia_sx_0...3, the same track with its links a quarter of a step on, shown one at a time; rullo_dx_n and
rullo_sx_n, the wheels inside the tracks.
"""
import math

import caratteri
from entita_bb import hexc, mix, shade
from mesh_bb import Mesh
from mezzi_comuni import (AMBER, BLACK, CHROME, LAMP, NIENTE, PANE, PLASTIC, RED, SHINE, SPARK, STEEL, WHITE, asta, cerchio, cuscino, grips, left, lettera, persona, plancia, right, road_wheel, sbarra, specchio, targa, tornio, volante)

# the paint, by livery: two olive ones, one with the orange band of who is learning, a dusty one
VERNICI = ("#5E6546", "#535A3E", "#5E6546", "#8A8363")
BANDA = (224, 122, 40)
GREY_IN = (112, 118, 112)
NUMERI = ("07", "12", "21", "34")


def polvere(c, y, low, high):
    """The dust of the track: a little lighter and warmer towards the ground."""
    t = max(0.0, min(1.0, 1 - (y - low) / (high - low)))
    return mix(c, (150, 132, 104), 0.32 * t)


def scocca(m, bone, group, sections, flanks, top, front, back, inner=False, split=4):
    """
    A body through some cross sections, half of each from below to above as (x, y): the flanks are pictures of z and y, one for each hand; what looks up (from the point split on) is a picture of z and x, what looks ahead or behind one
    of x and y. A piece between two sections is one or the other by which way it leans. inner: it is its lining, seen from within.
    """
    zs = [z for z, _ in sections]
    z0, z1 = zs[0], zs[-1]
    ys = [y for _, h in sections for _, y in h]
    y0, y1, w = min(ys), max(ys), max(x for _, h in sections for x, _ in h)
    side = lambda reg, p: reg.at((p[2] - z0) / (z1 - z0), (y1 - p[1]) / (y1 - y0))  # noqa: E731
    lid = lambda p: top.at((p[2] - z0) / (z1 - z0), (p[0] + w) / (2 * w))  # noqa: E731
    face = lambda reg, s: (lambda p: reg.at(0.5 + s * p[0] / (2 * w), (y1 - p[1]) / (y1 - y0)))  # noqa: E731
    for hand, turn in ((1, right), (-1, left)):
        for (za, a), (zb, b) in zip(sections, sections[1:]):
            mid = (0, (y0 + y1) / 2, (za + zb) / 2)
            for k in range(len(a) - 1):
                four = [turn((*a[k], za)), turn((*b[k], zb)), turn((*b[k + 1], zb)), turn((*a[k + 1], za))]
                if k < split:
                    at = lambda p, hand=hand: side(flanks[0 if hand > 0 else 1], p)  # noqa: E731
                elif abs(b[k + 1][1] - a[k + 1][1]) > 0.6 * (zb - za):
                    at = face(front, -1) if za < 0 else face(back, 1)
                else:
                    at = lid
                m.quad(bone, group, four, [at(p) for p in four], **({"towards": mid} if inner else {"inside": mid}))
        for (z, half), reg, way in ((sections[0], front, -1), (sections[-1], back, 1)):
            if reg is None:
                continue
            at = face(reg, way)
            for p, q in zip(half, half[1:]):
                four = [turn((p[0], p[1], z)), turn((q[0], q[1], z)), (0, q[1], z), (0, p[1], z)]
                m.quad(bone, group, four, [at(v) for v in four], towards=(0, (y0 + y1) / 2, z + (-400 if inner else 400) * way))


def numero(text, z, y, z0, y0, hand):
    """White figures one hand high on a flank."""
    return lettera(text, z, y, z0, y0, hand, 1.0)


# ------------------------------------------------------------------ the wheeled one

ASSI = (-36, -2, 32)
# the cross sections: the floor, the narrow part between the wheels, what stands out over them, the belt, the edge of the roof, the middle of it
FORMA = ((-55, ((10, 17), (11, 19.5), (14.6, 20), (15.2, 25.4), (12.6, 27.4), (0, 27.8))), (-49, ((11.6, 11), (12.4, 19), (19.2, 19.8), (19.8, 28), (17.4, 30), (0, 30.6))),
         (-35, ((12.4, 9), (12.4, 19), (20.4, 19.6), (20.6, 29.8), (18.4, 31.8), (0, 32.4))), (-26, ((12.4, 9), (12.4, 19), (20.4, 19.6), (20.6, 30.2), (16.2, 42.6), (0, 43.4))),
         (46, ((12.4, 9), (12.4, 19), (20.4, 19.6), (20.6, 30.2), (16.2, 42.6), (0, 43.4))), (53, ((12, 11), (12.4, 19), (19.8, 19.8), (20, 30), (15.6, 40.8), (0, 41.4))))
# the panes: on the flanks by z and y, ahead and behind by x and y
VETRI_LATO = ((-22.5, -12.5, 32.6, 39.4), (0.5, 7.5, 33.4, 38.4), (18.5, 25.5, 33.4, 38.4))
PARABREZZA = (1.8, 13.8, 34.6, 41.0)
VETRI_DIETRO = (3.2, 9.6, 32.0, 37.0)


def _in(v, a, b, over=0.0):
    return a - over < v < b + over


def blindato(colour, k):
    m = Mesh(2871, 512, 512, 0.012)
    c = hexc(VERNICI[k])
    m.bone("body", (0, 0, 0))
    D = 2
    z0, z1, y0, y1, w = FORMA[0][0], FORMA[-1][0], 9, 43.4, 20.6

    def flank(hand):
        def paint(z, y):
            for a, b, lo, hi in VETRI_LATO:
                if _in(z, a, b) and _in(y, lo, hi):
                    return None
                if _in(z, a, b, 1.3) and _in(y, lo, hi, 1.3):
                    bolt = (abs(z - a + 0.7) < 0.35 or abs(z - b - 0.7) < 0.35) and int(y * 2) % 4 == 0
                    return shade(c, 0.55 if _in(z, a, b, 0.4) and _in(y, lo, hi, 0.4) else 0.72 if bolt else 1.16)
            if y < 19.4:
                return shade(polvere(c, y, 9, 20), 0.62)  # under what stands out
            if hand > 0 and _in(z, -47, -39.4) and _in(y, 22, 27):  # the grille of the engine
                return shade(PLASTIC, 0.6) if int(y * 1.6) % 2 else shade(c, 1.1)
            door = _in(z, -24.6, -10.4) and y < 41
            if door and (abs(z + 24.6) < 0.35 or abs(z + 10.4) < 0.35) or _in(z, -24.6, -10.4) and (abs(y - 20.4) < 0.3 or abs(y - 40.8) < 0.3):
                return shade(c, 0.58)
            if _in(z, -13.6, -11.4) and _in(y, 27.6, 29):
                return shade(PLASTIC, 0.8)
            if k == 2 and _in(y, 24.6, 28.2) and z > -9:
                return WHITE if lettera("ADDESTRAMENTO", z, y, 16 - caratteri.larga("ADDESTRAMENTO") / 4, 28.0, hand, 2.0) else BANDA
            if numero(NUMERI[k], z, y, -37 if k == 2 else 34, 29.4 if k != 2 else 29.0, hand) and y > 22:
                return (232, 230, 218)
            if _in(y, 21.0, 22.0) and int(z + 60) % 26 < 3:
                return AMBER
            if min(abs(z - s) for s in (-9.0, 11.0, 31.0)) < 0.25 and y > 20:
                return shade(c, 0.74)
            if abs(y - 30.2) < 0.3:
                return shade(c, 1.2)
            if int(z * 2) % 6 == 0 and (abs(y - 31.4) < 0.3 or abs(y - 20.8) < 0.3):
                return shade(c, 0.8)
            return shade(polvere(c, y, 19, 30), 1.0 + 0.006 * (y - 30))
        return m.region(round((z1 - z0) * D), round((y1 - y0) * D), lambda i, j: paint(z0 + (i + 0.5) / D, y1 - (j + 0.5) / D))

    def ahead(x, y):
        a = abs(x)
        lo, hi, down, up = PARABREZZA
        if _in(a, lo, hi) and _in(y, down, up):
            return None
        if y > 32.8 and _in(a, lo, hi, 1.2) and _in(y, down, up, 1.1):
            return shade(c, 0.55 if _in(a, lo, hi, 0.4) and _in(y, down, up, 0.35) else 1.16)
        if y < 28 and a < 9.4 and _in(y, 19.6, 26.4):  # the grille of the snout, upright bars
            return shade(PLASTIC, 0.55) if int(a * 1.25) % 2 else shade(c, 1.12)
        if k == 2 and _in(y, 27.0, 29.4):
            return BANDA
        return shade(polvere(c, y, 12, 26), 1.02)

    def behind(x, y):
        a = abs(x)
        lo, hi, down, up = VETRI_DIETRO
        if _in(a, lo, hi) and _in(y, down, up):
            return None
        if _in(a, lo, hi, 1.1) and _in(y, down, up, 1.1):
            return shade(c, 0.55 if _in(a, lo, hi, 0.4) and _in(y, down, up, 0.4) else 1.16)
        if a < 0.3 or _in(a, 11.4, 12.0) and 14 < y < 39.6 or a < 12 and (abs(y - 39.6) < 0.3 or abs(y - 14) < 0.3):
            return shade(c, 0.55)
        if _in(a, 0.9, 2.3) and _in(y, 24, 29):
            return shade(PLASTIC, 0.8)
        if _in(y, 21, 23.4) and a < 11.4:
            return ((206, 60, 44) if int((x + 40 + y) / 2.4) % 2 else WHITE) if k == 2 else shade(c, 1.1)
        return shade(polvere(c, y, 10, 26), 0.98)

    def above(x, z):
        a = abs(x)
        for cx, cz, r in ((-7.4, -14, 5.2), (0, 14, 6.4)):
            far = math.hypot(x - cx, z - cz)
            if far < r:
                return shade(c, 0.6 if far > r - 0.7 else 1.12)
        if z < -36:  # the bonnet, with its louvres
            return shade(PLASTIC, 0.7) if _in(a, 3, 11) and int(z * 1.2) % 3 == 0 and z < -39 else shade(c, 1.06)
        if int((z + 60) * 2) % 24 == 0 and a > 2:
            return shade(c, 0.82)
        return shade(polvere(c, 30, 20, 40), 1.08 - 0.004 * a)
    flanks = (flank(1), flank(-1))
    front = m.region(round(2 * w * D), round((y1 - y0) * D), lambda i, j: ahead((i + 0.5) / D - w, y1 - (j + 0.5) / D))
    back = m.region(round(2 * w * D), round((y1 - y0) * D), lambda i, j: behind((i + 0.5) / D - w, y1 - (j + 0.5) / D))
    top = m.region(round((z1 - z0) * D), round(2 * w * D), lambda i, j: above((j + 0.5) / D - w, z0 + (i + 0.5) / D))
    scocca(m, "body", "scocca", FORMA, flanks, top, front, back)
    # -- the lining, a thumb within: grey cushions, a belt of straps, the same holes for the panes
    thin = [(z + (1.2 if n == 0 else -1.2 if n == len(FORMA) - 1 else 1.1 if n == 3 else 0), [(max(0, x - 1.1), y + (0.9 if q < 3 else 0 if q == 3 else -1.0)) for q, (x, y) in enumerate(half)]) for n, (z, half) in enumerate(FORMA) if n > 1]

    def within(z, y):
        for a, b, lo, hi in VETRI_LATO:
            if _in(z, a, b) and _in(y, lo, hi):
                return None
            if _in(z, a, b, 1.0) and _in(y, lo, hi, 1.0):
                return shade(GREY_IN, 0.5)
        if y < 19.6:
            return shade(GREY_IN, 0.62)
        if _in(y, 28.4, 30.2):
            return shade(PLASTIC, 1.3 if int(z) % 9 < 7 else 0.8)
        return shade(GREY_IN, 0.84 if int(z * 2) % 18 == 0 or int(y * 2) % 14 == 0 else 1.0)
    iz0, iz1 = thin[0][0], thin[-1][0]
    iys = [y for _, h in thin for _, y in h]
    iy0, iy1, iw = min(iys), max(iys), max(x for _, h in thin for x, _ in h)
    pad = m.region(round((iz1 - iz0) * D), round((iy1 - iy0) * D), lambda i, j: within(iz0 + (i + 0.5) / D, iy1 - (j + 0.5) / D))

    def inside_face(panes, x, y):
        lo, hi, down, up = panes
        a = abs(x)
        return None if _in(a, lo, hi) and _in(y, down, up) else shade(GREY_IN, 0.5) if _in(a, lo, hi, 0.9) and _in(y, down, up, 0.9) else shade(GREY_IN, 0.9 if int(y * 2) % 12 == 0 else 1.0)
    ahead_in, behind_in = (m.region(round(2 * iw * D), round((iy1 - iy0) * D), lambda i, j, panes=panes: inside_face(panes, (i + 0.5) / D - iw, iy1 - (j + 0.5) / D)) for panes in (PARABREZZA, VETRI_DIETRO))
    ceiling = m.region(50, 20, lambda i, j: shade(GREY_IN, 1.12 if 8 < j < 11 and i % 14 < 8 else 0.86 if i % 10 == 0 else 1.0))
    scocca(m, "body", "fodera", thin, (pad, pad), ceiling, ahead_in, behind_in, True)
    floor = m.region(24, 44, lambda i, j: shade((92, 94, 90), 0.8 if (i + j) % 5 == 0 else 1.0))
    m.flat("body", "pavimento", [(-12.2, 13.4, -35), (12.2, 13.4, -35), (12.2, 13.4, 52), (-12.2, 13.4, 52)], floor, towards=(0, 99, 0))
    m.quad("body", "sotto", [(-12.4, 9, -35), (12.4, 9, -35), (12.4, 9, 46), (-12.4, 9, 46)], [m.swatch(shade(c, 0.4)).middle()] * 4, towards=(0, -99, 0))
    # -- the glass, thick and a little green
    m.bone("vetri", (0, 0, 0), "body")
    pane = m.region(16, 12, lambda i, j: (150, 176, 168, 118) if 6 < i + j < 10 else (44, 66, 60, 112), 0)
    lean = lambda y: 20.6 - 4.4 * (y - 30.2) / 12.4  # noqa: E731
    for s in (1, -1):
        for a, b, lo, hi in VETRI_LATO:
            four = [(s * (lean(hi) - 0.5), hi, a if s > 0 else b), (s * (lean(hi) - 0.5), hi, b if s > 0 else a), (s * (lean(lo) - 0.5), lo, b if s > 0 else a), (s * (lean(lo) - 0.5), lo, a if s > 0 else b)]
            m.flat("vetri", "vetro_fianco", four, pane, towards=(s * 400, 36, 0))
        lo, hi, down, up = PARABREZZA
        at = lambda y: -35 + 9 * (y - 32.4) / 11 + 0.5  # noqa: E731
        m.flat("vetri", "parabrezza", [(s * hi, up, at(up)), (s * lo, up, at(up)), (s * lo, down, at(down)), (s * hi, down, at(down))], pane, towards=(0, 40, -400))
        lo, hi, down, up = VETRI_DIETRO
        m.flat("vetri", "lunotto", [(s * lo, up, 52.4), (s * hi, up, 52.4), (s * hi, down, 52.4), (s * lo, down, 52.4)], pane, towards=(0, 36, 400))
    black, steel, dark, paint, rubber = m.swatch(BLACK), m.swatch(STEEL), m.swatch(shade(c, 0.6)), m.swatch(shade(c, 1.08)), m.swatch(PLASTIC)
    # -- ahead: the bar with its two hooks, the lamps behind their guards, the wipers
    sbarra(m, "body", "paraurti", (-18.4, 15.4, -53.4), (18.4, 15.4, -53.4), 3.2, 4.4, dark)
    lamp = m.region(14, 14, lambda i, j: None if math.hypot(i - 6.5, j - 6.5) > 7 else shade(CHROME, 0.8) if math.hypot(i - 6.5, j - 6.5) > 5.6 else SPARK if math.hypot(i - 4.5, j - 4.5) < 1.5 else LAMP, 0)
    for s in (1, -1):
        tornio(m, "body", "faro_corpo", (s * 12.6, 22.6, -53.2), (0, 0, -1), [(0, 3.4), (2.2, 3.4)], 10, dark)
        m.flat("body", "faro", [(s * 12.6 + 3, 25.6, -55.5), (s * 12.6 - 3, 25.6, -55.5), (s * 12.6 - 3, 19.6, -55.5), (s * 12.6 + 3, 19.6, -55.5)], lamp, towards=(0, 22, -400))
        for q in (-1.2, 1.2):
            asta(m, "body", "griglia_faro", [(s * 12.6 + q, 26.4, -55.0), (s * 12.6 + q, 25.8, -56.2), (s * 12.6 + q, 19.4, -56.2), (s * 12.6 + q, 18.8, -55.0)], 0.28, dark, 4, False)
        m.box("body", "freccia_%d" % s, (s * 17.4 - 1.5, 21.0, -51.6), (3, 2, 1), lambda *_: AMBER, 0)
        tornio(m, "body", "gancio", (s * 7.4, 15.4, -55.0), (0, 0, -1), [(0, 1.3), (1.2, 1.3), (1.6, 0.8)], 8, steel, (None, steel))
        asta(m, "body", "tergi", [(s * 3.0, 33.4, -34.9), (s * 8.4, 37.0, -32.0)], [0.3, 0.2], black, 4, False)
        specchio(m, "body", "specchio_%s" % ("destro" if s > 0 else "sinistro"), (s * 24.4, 36.4, -27.4), (3.4, 6.0), (s * 19.6, 31.8, -29.5), rubber)
        # the step under the door, the rail over it, the boxes between the wheels
        m.box("body", "gradino_%d" % s, (s * 17.4 - 3, 11, -20), (6, 1, 5), lambda side, i, j, a, b: shade(STEEL, 0.8 if side == "up" and (i + j) % 2 else 0.6))
        asta(m, "body", "maniglione", [(s * 20.4, 31.4, -26.4), (s * 21.8, 31.8, -26.4), (s * 18.2, 40.4, -26.0), (s * 16.8, 40.0, -26.0)], 0.4, dark, 5)
        m.box("body", "cassetta_%d" % s, (s * 16.4 - 4, 11, 11), (8, 7, 8), lambda side, i, j, a, b: shade(c, 0.66 if i in (0, a - 1) or j in (0, b - 1) else 0.9))
    # -- on the roof: two hatches, the vent, the rack with its rolled canvas, the spare wheel, the aerial, the lamp that turns on who learns
    for x, z, r in ((-7.4, -14, 5.0), (0, 14, 6.2)):
        tornio(m, "body", "botola", (x, 42.6 if x else 43.2, z), (0, 1, 0), [(0, r), (1.2, r), (1.9, r - 1.2)], 14, paint, (None, paint))
        sbarra(m, "body", "botola_maniglia", (x - 1.6, 45.4 if x else 46.0, z), (x + 1.6, 45.4 if x else 46.0, z), 0.6, 0.8, black)
    tornio(m, "body", "fungo", (8.4, 42.6, -13), (0, 1, 0), [(0, 1.7), (1.6, 1.7), (1.8, 2.8), (2.6, 2.4)], 10, paint, (None, paint))
    canvas = m.region(20, 10, lambda i, j: shade((112, 104, 76), 0.7 if i in (4, 15) else 0.92 + 0.02 * (j % 5)))
    for s in (1, -1):
        asta(m, "body", "portapacchi", [(s * 13.6, 42.8, 25), (s * 13.6, 46.4, 25), (s * 13.6, 46.4, 44), (s * 13.6, 42.6, 44)], 0.5, dark, 5)
    for z in (25, 44):
        asta(m, "body", "portapacchi", [(-13.6, 46.4, z), (13.6, 46.4, z)], 0.5, dark, 5, False)
    tornio(m, "body", "telo_arrotolato", (-11.6, 45.6, 28.6), (1, 0, 0), [(0, 2.0), (0.3, 2.5), (22.9, 2.5), (23.2, 2.0)], 10, canvas, (canvas, canvas))
    tyre = m.region(28, 6, lambda i, j: shade((38, 39, 42), 0.8 if i % 3 == 0 else 1.1))
    disc = m.region(26, 26, lambda i, j: (34, 35, 38) if math.hypot(i - 12.5, j - 12.5) > 8 else shade(c, 0.9 if math.hypot(i - 12.5, j - 12.5) > 3 else 0.5))
    tornio(m, "body", "scorta", (0, 43.2, 37.6), (0, 1, 0), [(0, 5.6), (0.6, 6.6), (3.4, 6.6), (4.0, 5.6)], 14, tyre, (None, disc))
    asta(m, "body", "antenna", [(14.6, 42.6, 20), (15.4, 58, 22.4), (15.8, 74, 27)], [0.45, 0.3, 0.16], black, 5)
    light = m.region(20, 5, lambda i, j: ((255, 206, 120, 254) if i % 5 == 1 and j < 3 else AMBER) if k == 2 else NIENTE, 0)
    tornio(m, "body", "lampeggiante", (8.6, 43.0, 6), (0, 1, 0), [(0, 1.8), (0.4, 2.2), (2.6, 1.9), (3.2, 0.8)], 10, light, (None, m.region(4, 4, lambda *_: AMBER if k == 2 else NIENTE, 0)))
    # -- behind: the lamps, the step, the hook, two cans in their frame; the exhaust along the right side
    lamps = m.region(8, 16, lambda i, j: shade((70, 20, 20), 1.0) if i in (0, 7) or j in (0, 15) else AMBER if j < 5 else RED if j < 11 else (238, 236, 228), 0)
    for s in (1, -1):
        m.box("body", "fanale_%d" % s, (s * 15.6 - 2, 23, 52.2), (4, 8, 1), lambda *_: PLASTIC, 0.1)
        m.flat("body", "fanale", [(s * 15.6 - 1.8, 30.8, 53.5), (s * 15.6 + 1.8, 30.8, 53.5), (s * 15.6 + 1.8, 23.2, 53.5), (s * 15.6 - 1.8, 23.2, 53.5)], lamps, towards=(0, 26, 999))
        asta(m, "body", "cerniera", [(s * 11.7, 16, 52.6), (s * 11.7, 38.6, 52.6)], 0.5, dark, 5)
        m.box("body", "tanica_%d" % s, (s * 16.0 - 2, 31, 50.6), (4, 7, 3), lambda side, i, j, a, b: shade((86, 92, 62), 0.76 if i == j or i + j == b - 1 else 1.0))
    sbarra(m, "body", "pedana", (-11, 11.6, 54.4), (11, 11.6, 54.4), 3.4, 1.0, steel)
    tornio(m, "body", "gancio_traino", (0, 13.4, 52.4), (0, 0, 1), [(0, 1.6), (2.0, 1.6), (2.4, 2.4), (3.8, 2.4)], 8, steel, (None, black))
    targa(m, "body", -14.8, 20.8, 53.2, 1, 8, 2.2), targa(m, "body", 0, 15.4, -55.2, -1, 9, 2.4)
    asta(m, "body", "scarico", [(19.6, 20.6, -44), (21.6, 20.8, -42), (21.6, 21.0, -33), (21.6, 31, -31.4), (21.2, 45.4, -30.6), (21.4, 47.2, -29.4)], [1.1, 1.3, 1.3, 1.3, 1.0, 1.0], m.region(12, 24, lambda i, j: shade((120, 104, 88), 0.86 + 0.04 * (i % 4))), 8)
    # -- within: the board of the instruments, the wheel, two seats ahead, two benches behind
    plancia(m, "body", 16.4, ((31.8, -34), (30.6, -30.4), (26.8, -28.6), (18, -31)), (rubber, rubber, rubber))
    at = (-7.5, 28.4, -24.6)
    volante(m, at, 4.4, "body", -50)
    cloth = (74, 78, 66)
    fabric, edge = m.region(18, 18, lambda i, j: shade(cloth, 0.8 if i in (0, 17) else 1.12 if i % 4 == 1 else 1.0)), m.swatch(shade(cloth, 0.86))
    for n, x in enumerate((-7.5, 7.5)):
        cuscino(m, "body", "sedile_%d" % n, x, 4.6, 17.4, 21.0, -20.6, -12.2, fabric, edge)
        cuscino(m, "body", "schienale_%d" % n, x, 4.5, 20.6, 33.0, -13.2, -11.0, fabric, edge, 1.0)
        m.box("body", "base_sedile_%d" % n, (x - 3, 13, -19), (6, 4, 6), lambda *_: shade(PLASTIC, 0.8))
    for s in (1, -1):
        for n in range(3):
            a = -6 + 17.4 * n
            m.quad("body", "panca", [(s * 10.4, 22.0, a), (s * 19.2, 22.0, a), (s * 19.2, 22.0, a + 16.4), (s * 10.4, 22.0, a + 16.4)], [fabric.at(p, q) for p, q in ((0, 0), (1, 0), (1, 1), (0, 1))], towards=(0, 99, a))
            m.quad("body", "panca", [(s * 10.4, 22.0, a), (s * 10.4, 22.0, a + 16.4), (s * 10.4, 18.6, a + 16.4), (s * 10.4, 18.6, a)], [edge.middle()] * 4, towards=(-s * 99, 20, a))
    persona(m, "driver", (-7.5, 21.2, -16.4), grips(at, 4.4, -50), elbows=0.2, skin=("#E0B48E", "#CFA078", "#B88660", "#E6BE98")[k], hair=("#3A2A20", "#6A6A6C", "#241C18", "#7A4E28")[k], shirt="#6A7150")
    knobs = lambda i, j: (28, 28, 31) if (i % 4 == 0) != (j in (2, 3) and i % 4 == 2) else (46, 47, 50)  # noqa: E731
    for n, (name, a) in enumerate((("f", ASSI[0]), ("m", ASSI[1]), ("r", ASSI[2]))):
        for s, hand in (("l", -1), ("r", 1)):
            road_wheel(m, "wheel_%s%s" % (name, s), (hand * 16.6, 8.6, a), 8.6, 6.8, hub=shade(c, 0.92), sides=16, tread=knobs)
        for hand in (1, -1):  # the flaps behind each wheel
            m.box("body", "paraspruzzi_%d%d" % (n, hand), (hand * 16.6 - 3, 5, a + 9.6), (6, 14, 1), lambda *_: shade(PLASTIC, 0.7), -0.3)
    return m


# ------------------------------------------------------------------ the tracked one

# the circles the track goes round, by z, y and radius: the first and the last wheel on the ground, the one that drives it behind, the one ahead
GIRI = ((-29, 7.4, 7.4), (29, 7.4, 7.4), (41.6, 13.6, 6.0), (-42.4, 13.8, 6.0))
RULLI = (-28.6, -9.6, 9.6, 28.6)
PASSO, FASI = 4.8, 4
CINGOLO_X, CINGOLO_LARGO = 21.2, 8.6
TORRE = (0, 26, 4)
CORPO = ((-50, ((11, 10.4), (12, 13), (14, 15), (14.4, 17), (12, 18.4), (0, 18.8))), (-44, ((13.6, 7.4), (15.6, 11), (20.4, 18.4), (24.6, 19.4), (20.4, 22.6), (0, 23.2))), (-34, ((14, 6.4), (15.8, 10), (25.6, 18.8), (25.8, 21), (22, 25.4), (0, 26))),
         (42, ((14, 6.4), (15.8, 10), (25.6, 18.8), (25.8, 21), (22, 25.4), (0, 26))), (49, ((13, 9), (15, 12), (25, 18.8), (25, 20.6), (21, 24), (0, 24.6))))


def percorso(step=3.4):
    """The way of the track round its wheels, as points z and y with how far along it each is: the outline of the four circles, points close to one another where it bends."""
    pts = [(z + r * math.cos(t), y + r * math.sin(t)) for z, y, r in GIRI for t in (2 * math.pi * n / 48 for n in range(48))]
    pts = sorted(set((round(z, 4), round(y, 4)) for z, y in pts))

    def half(seq):
        out = []
        for p in seq:
            while len(out) > 1 and (out[-1][0] - out[-2][0]) * (p[1] - out[-2][1]) - (out[-1][1] - out[-2][1]) * (p[0] - out[-2][0]) <= 0:
                out.pop()
            out.append(p)
        return out[:-1]
    ring = half(pts) + half(pts[::-1])
    out, run = [(*ring[0], 0.0)], 0.0
    for a, b in zip(ring, ring[1:] + ring[:1]):
        long_ = math.dist(a, b)
        n = max(1, math.ceil(long_ / 12))
        for q in range(1, n + 1):
            out.append((a[0] + (b[0] - a[0]) * q / n, a[1] + (b[1] - a[1]) * q / n, run + long_ * q / n))
        run += long_
    # fewer points: one is enough where it hardly turns
    kept = [out[0]]
    for p in out[1:-1]:
        if p[2] - kept[-1][2] >= step:
            kept.append(p)
    return [*kept, out[-1]], run


def cinghie(m, way, whole):
    """The two tracks, four times each: the same belt with its links a quarter of a step further on every time."""
    links = round(whole / PASSO)
    step = whole / links
    px = 2
    long_ = math.ceil((whole + step) * px)
    iron = (62, 60, 58)

    def plate(i, j):
        a = (j / px) % step / step
        edge = i in (0, 1, 16, 17)
        if a < 0.14:
            return (30, 29, 29)
        if 0.40 < a < 0.62 and not edge:
            return shade(iron, 1.45)
        return shade(iron, 0.86 if edge else 1.06)
    # the strip is long: it is laid on the sheet in some columns side by side
    cols = 3
    each = math.ceil(long_ / cols)
    strips = [m.region(18, each + 2, lambda i, j, n=n: plate(i, j + n * each)) for n in range(cols)]
    rims = m.region(6, 40, lambda i, j: (30, 29, 29) if (j / px) % step / step < 0.14 else shade(iron, 0.9))

    def at(s, a):
        j = s * px
        n = min(cols - 1, int(j // each))
        return strips[n].at(a, (j - n * each) / (each + 2), 0)
    for side, hand in (("dx", 1), ("sx", -1)):
        x0, x1 = hand * (CINGOLO_X - CINGOLO_LARGO / 2), hand * (CINGOLO_X + CINGOLO_LARGO / 2)
        for f in range(FASI):
            bone = m.bone("cinghia_%s_%d" % (side, f), (0, 0, 0), "body")
            off = step * f / FASI
            for (za, ya, sa), (zb, yb, sb) in zip(way, way[1:]):
                n = (yb - ya, -(zb - za))  # outwards, for a way that goes against the clock seen from the right
                size = math.hypot(*n) or 1
                ny, nz = -(zb - za) / size, (yb - ya) / size
                mid = (0, 11, max(-30, min(30, (za + zb) / 2)))
                # the drawing begins somewhere else in each of the four; where a strip of the sheet ends the face takes the whole of the next
                sa2, sb2 = sa + off, sb + off
                if int(sa2 * px // each) != int(min(sb2, whole + step) * px // each):
                    k = int(sb2 * px // each)
                    sa2, sb2 = k * each / px, k * each / px + (sb - sa)
                m.quad(bone, "cinghia", [(x0, ya, za), (x1, ya, za), (x1, yb, zb), (x0, yb, zb)], [at(sa2, 0), at(sa2, 1), at(sb2, 1), at(sb2, 0)], inside=(hand * CINGOLO_X, mid[1], mid[2]))
                for x, out in ((x1, hand), (x0, -hand)):  # the edge of the belt, as thick as it is
                    v0 = (sa + off) % step * px / 40
                    m.quad(bone, "cinghia_bordo", [(x, ya, za), (x, yb, zb), (x, yb - ny * 1.6, zb - nz * 1.6), (x, ya - ny * 1.6, za - nz * 1.6)], [rims.at(0, v0), rims.at(0, min(1, v0 + (sb - sa) * px / 40)), rims.at(1, min(1, v0 + (sb - sa) * px / 40)), rims.at(1, v0)], towards=(x + out * 99, ya, za))
    # the inside of the belt, that does not move: dark
    dark = m.swatch((26, 26, 26))
    for hand in (1, -1):
        for (za, ya, _), (zb, yb, _) in zip(way, way[1:]):
            size = math.dist((za, ya), (zb, yb)) or 1
            ny, nz = -(zb - za) / size, (yb - ya) / size
            a, b = (ya - ny * 1.4, za - nz * 1.4), (yb - ny * 1.4, zb - nz * 1.4)
            m.quad("body", "cinghia_dentro", [(hand * (CINGOLO_X - 4.2), *a), (hand * (CINGOLO_X + 4.2), *a), (hand * (CINGOLO_X + 4.2), *b), (hand * (CINGOLO_X - 4.2), *b)], [dark.middle()] * 4, towards=(hand * CINGOLO_X, 11, max(-30, min(30, (za + zb) / 2))))


def rullo(m, bone, x, y, z, r, wide, disc, band, sides=12):
    """A wheel inside a track: its tread and the disc one sees."""
    m.bone(bone, (x, y, z), "body")
    out = 1 if x > 0 else -1
    ring = lambda off, rad: ((x + out * off, y, z), (0, 0, rad), (0, rad, 0))  # noqa: E731
    m.tube(bone, "rullo", [ring(-wide / 2, r), ring(wide / 2, r)], sides, band)
    m.disc(bone, "rullo_disco", ring(wide / 2, r), sides, disc, (x - out * 9, y, z))


def cingolato(colour, k):
    m = Mesh(2872, 512, 512, 0.014)
    c = hexc(VERNICI[k])
    m.bone("body", (0, 0, 0))
    D = 2
    z0, z1, y0, y1, w = CORPO[0][0], CORPO[-1][0], 6.4, 26, 25.8

    def flank(z, y):
        if y < 18.6:
            return shade(polvere(c, y, 6, 20), 0.6)
        if min(abs(z - s) for s in (-20, -2, 18)) < 0.3:
            return shade(c, 0.72)
        return shade(polvere(c, y, 17, 27), 1.0)

    def nose(x, y):
        a = abs(x)
        if _in(y, 10.6, 16) and a < 10.6 and (abs(y - 13.4) < 0.25 or a < 0.25):
            return shade(c, 0.66)
        return shade(polvere(c, y, 7, 22), 1.02)

    def rear(x, y):
        a = abs(x)
        if _in(y, 12, 19.6) and a < 11:
            return shade(PLASTIC, 0.55) if int(y * 1.25) % 2 else shade(c, 1.12)
        return shade(polvere(c, y, 7, 22), 0.96)

    def deck(x, z):
        a = abs(x)
        if math.hypot(x + 8.4, z + 30) < 5.6:
            return shade(c, 0.5)
        if _in(z, 22, 40) and a < 15:  # the grilles of the engine
            return shade(PLASTIC, 0.55) if int(z * 1.1) % 2 and _in(a, 1.4, 14) else shade(c, 1.12)
        if int((z + 60) * 2) % 30 == 0:
            return shade(c, 0.8)
        return shade(c, 1.07 - 0.004 * a)
    side = m.region(round((z1 - z0) * D), round((y1 - y0) * D), lambda i, j: flank(z0 + (i + 0.5) / D, y1 - (j + 0.5) / D))
    front, back = (m.region(round(2 * w * D), round((y1 - y0) * D), lambda i, j, f=f: f((i + 0.5) / D - w, y1 - (j + 0.5) / D)) for f in (nose, rear))
    top = m.region(round((z1 - z0) * D), round(2 * w * D), lambda i, j: deck((j + 0.5) / D - w, z0 + (i + 0.5) / D))
    scocca(m, "body", "scocca", CORPO, (side, side), top, front, back)
    m.quad("body", "sotto", [(-14, 6.4, -34), (14, 6.4, -34), (14, 6.4, 42), (-14, 6.4, 42)], [m.swatch(shade(c, 0.4)).middle()] * 4, towards=(0, -99, 0))
    way, whole = percorso()
    cinghie(m, way, whole)
    # -- the wheels in the tracks
    hub = shade(c, 0.9)
    disc = m.region(26, 26, lambda i, j: (34, 34, 36) if math.hypot(i - 12.5, j - 12.5) > 10.6 else shade(hub, 0.6) if math.hypot(i - 12.5, j - 12.5) > 9.6 else shade(hub, 1.2) if math.hypot(i - 12.5, j - 12.5) < 3 else shade(BLACK, 1.3) if 5 < math.hypot(i - 12.5, j - 12.5) < 8
                    and abs(math.remainder(math.atan2(j - 12.5, i - 12.5), math.pi / 3)) < 0.2 else hub, 0)
    cog = m.region(22, 22, lambda i, j: shade(STEEL, 0.5) if math.hypot(i - 10.5, j - 10.5) > 10.2 - 1.8 * (abs(math.remainder(math.atan2(j - 10.5, i - 10.5), math.pi / 5)) < 0.16) else hub if math.hypot(i - 10.5, j - 10.5) < 6 else shade(hub, 0.74), 0)
    band = m.region(24, 6, lambda i, j: shade((36, 37, 40), 0.86 if i % 4 == 0 else 1.0))
    for s, hand in (("dx", 1), ("sx", -1)):
        for n, z in enumerate(RULLI):
            rullo(m, "rullo_%s_%d" % (s, n), hand * (CINGOLO_X + 0.4), 8.4, z, 6.8, 6.4, disc, band)
        for n, (z, y, r) in enumerate((GIRI[3], GIRI[2])):
            rullo(m, "rullo_%s_%d" % (s, len(RULLI) + n), hand * (CINGOLO_X + 0.4), y, z, r - 1.5, 6.4, cog, band)
        # the plates that hang over them, with the number, the band of who is learning
        words = "SCUOLA GUIDA"

        def skirt(i, j, hand=hand):
            z, y = -38 + (i + 0.5) / D, 20.6 - (j + 0.5) / D
            low = 11.4 + (4.5 if z < -33 or z > 33 else 0) * min(1, (abs(z) - 33) / 5)
            if y < low:
                return None
            if k == 2 and _in(y, 13.4, 17.6) and abs(z) < 32:
                return WHITE if lettera(words, z, y, -caratteri.larga(words) / 4, 17.2, hand, 2.0) else BANDA
            if min(abs(z - s) for s in (-19, 0, 19)) < 0.3 or y < low + 0.6:
                return shade(c, 0.66)
            if (abs(y - 19.4) < 0.3 or abs(y - 12.6) < 0.3) and int(z * 2) % 7 == 0:
                return shade(c, 0.7)
            return shade(polvere(c, y, 11, 21), 1.0)
        plates = m.region(76 * D, 20, skirt)
        m.flat("body", "grembiule", [(hand * 26.4, 20.6, -38 if hand > 0 else 38), (hand * 26.4, 20.6, 38 if hand > 0 else -38), (hand * 26.4, 10.6, 38 if hand > 0 else -38), (hand * 26.4, 10.6, -38 if hand > 0 else 38)] if hand > 0 else
               [(hand * 26.4, 20.6, -38), (hand * 26.4, 20.6, 38), (hand * 26.4, 10.6, 38), (hand * 26.4, 10.6, -38)], plates, towards=(hand * 400, 16, 0))
    # -- what turns: a bowl upside down with a flat lid, the short wide tube in its round shield
    m.bone("torre", TORRE, "body")
    x, y, z = TORRE

    def shell(i, j):
        a = i / 96 * 360
        if j > 15:
            return shade(c, 0.7)
        if min(abs(a - s) for s in (60, 150, 210, 300)) < 2 and j > 4:
            return shade(c, 0.78)
        if _in(j, 5, 13) and (_in(i, 11, 20) or _in(i, 60, 69)):  # its number, on both sides
            n = i - 11 if i < 40 else i - 60
            return (232, 230, 218) if 0 <= n < caratteri.larga(NUMERI[k]) and caratteri.punto(NUMERI[k], n, j - 5) else shade(c, 1.02)
        return shade(c, 1.1 - 0.012 * j)
    bowl = m.region(96, 18, shell)
    prof = [(0, 14.8), (2.6, 15.6), (7.4, 14.6), (11.0, 11.4), (12.8, 7.6)]
    tornio(m, "torre", "torre", (x, y, z), (0, 1, 0), prof[::-1] and [(h, r) for h, r in prof], 20, bowl)
    lid = m.region(32, 32, lambda i, j: shade(c, 0.6 if 9.6 < math.hypot(i - 15.5, j - 15.5) < 10.6 else 1.14))
    m.disc("torre", "torre_sopra", ((x, y + 12.8, z), (7.6, 0, 0), (0, 0, 7.6)), 20, lid, (x, y, z))
    paint, dark, steel, black, rubber = m.swatch(shade(c, 1.1)), m.swatch(shade(c, 0.62)), m.swatch(STEEL), m.swatch(BLACK), m.swatch(PLASTIC)
    tornio(m, "torre", "botola_torre", (0, y + 12.6, z + 0.6), (0, 1, 0), [(0, 5.2), (1.6, 5.2)], 12, dark, (None, black))
    tornio(m, "torre", "coperchio", (0, y + 14.0, z + 6.0), (0, 0.35, 1), [(0, 5.0), (1.0, 5.0)], 12, paint, (dark, paint))
    m.bone("canna", (0, y + 6.4, z - 11.4), "torre")
    tornio(m, "torre", "scudo", (0, y + 6.4, z - 10.4), (0, 0, -1), [(0, 6.4), (2.6, 6.2), (4.6, 4.6), (5.0, 3.0)], 14, paint, (None, dark))
    tornio(m, "canna", "canna", (0, y + 6.4, z - 14.4), (0, 0, -1), [(0, 3.4), (4.0, 3.4), (4.6, 2.5), (12.6, 2.4), (13.2, 4.0), (17.6, 4.0), (18.2, 3.3)], 12, m.region(24, 26, lambda i, j: shade(c, 0.94 if j % 9 else 0.74)), (None, black))
    # its lamp, the rack behind with the canvas and two boxes, the aerial with a pennant
    lamp = m.region(14, 14, lambda i, j: None if math.hypot(i - 6.5, j - 6.5) > 7 else shade(CHROME, 0.8) if math.hypot(i - 6.5, j - 6.5) > 5.6 else SPARK if math.hypot(i - 4.5, j - 4.5) < 1.5 else LAMP, 0)
    tornio(m, "torre", "proiettore", (8.4, y + 11.0, z - 9.0), (0, 0, -1), [(0, 2.2), (3, 2.8)], 10, dark)
    m.flat("torre", "proiettore", [(10.8, y + 13.4, z - 12.06), (6.0, y + 13.4, z - 12.06), (6.0, y + 8.6, z - 12.06), (10.8, y + 8.6, z - 12.06)], lamp, towards=(8, y + 11, -400))
    canvas = m.region(20, 10, lambda i, j: shade((112, 104, 76), 0.7 if i in (4, 15) else 0.92 + 0.02 * (j % 5)))
    for s in (1, -1):
        asta(m, "torre", "cesto", [(s * 9.6, y + 8.4, z + 11), (s * 9.6, y + 8.4, z + 19.4), (s * 9.6, y + 2.4, z + 19.4), (s * 9.6, y + 2.4, z + 13)], 0.4, dark, 4)
    for h in (2.4, 8.4):
        asta(m, "torre", "cesto", [(-9.6, y + h, z + 19.4), (9.6, y + h, z + 19.4)], 0.4, dark, 4, False)
    tornio(m, "torre", "telo_arrotolato", (-8.8, y + 5.2, z + 16.6), (1, 0, 0), [(0, 1.9), (0.3, 2.4), (17.3, 2.4), (17.6, 1.9)], 10, canvas, (canvas, canvas))
    asta(m, "torre", "antenna", [(9.4, y + 10.4, z + 7.6), (9.8, y + 24, z + 9.4), (10.0, y + 36, z + 12.4)], [0.4, 0.28, 0.16], black, 5)
    m.flat("torre", "guidone", [(9.95, y + 34.6, z + 12.1), (9.95, y + 34.6, z + 18.4), (9.9, y + 32.6, z + 18.2), (9.9, y + 30.6, z + 11.2)], m.region(12, 8, lambda i, j: BANDA if k == 2 else (214, 206, 172)), towards=(99, y + 33, z + 14))
    # -- on the body: the way in of who drives, his little panes, lamps, tools, exhaust, what one needs to be towed
    tornio(m, "body", "botola", (-8.4, 25.4, -30), (0, 1, 0), [(0, 5.4), (1.5, 5.4)], 12, dark, (None, black))
    tornio(m, "body", "coperchio", (-16.0, 26.2, -30), (-0.35, 1, 0), [(0, 4.8), (0.9, 4.8)], 12, paint, (dark, paint))
    m.bone("vetri", (0, 0, 0), "body")
    pane = m.region(10, 6, lambda i, j: (150, 176, 168, 150) if 3 < i + j < 6 else (44, 66, 60, 160), 0)
    for a in (-13.4, -8.4, -3.4):
        m.box("body", "periscopio_%d" % int(-a), (a - 1.5, 25, -38), (3, 2, 2), lambda *_: shade(c, 0.7), 0)
        m.flat("vetri", "periscopio", [(a + 1.3, 26.9, -38.05), (a - 1.3, 26.9, -38.05), (a - 1.3, 25.4, -38.05), (a + 1.3, 25.4, -38.05)], pane, towards=(a, 26, -400))
    # a little windscreen before who drives, that has the head out, and a mirror on each side
    m.flat("vetri", "parabrezza", [(-2.6, 33.4, -37.6), (-14.2, 33.4, -37.6), (-14.2, 27.6, -38.8), (-2.6, 27.6, -38.8)], m.region(20, 10, lambda i, j: (150, 176, 168, 118) if 9 < i + j < 14 else (44, 66, 60, 88), 0), towards=(-8, 30, -400))
    asta(m, "body", "telaio_vetro", [(-2.4, 26.0, -39.0), (-2.4, 33.6, -37.5), (-14.4, 33.6, -37.5), (-14.4, 26.0, -39.0)], 0.4, dark, 5)
    for s in (1, -1):
        specchio(m, "body", "specchio_%s" % ("destro" if s > 0 else "sinistro"), (s * 24.6, 31.6, -38.0), (4.2, 5.0), (s * 23.0, 24.6, -36.0), rubber)
        tornio(m, "body", "faro_corpo", (s * 17.6, 23.4, -43.4), (0, 0, -1), [(0, 2.4), (2.2, 2.8)], 10, dark)
        m.flat("body", "faro", [(s * 17.6 + 2.5, 25.9, -45.7), (s * 17.6 - 2.5, 25.9, -45.7), (s * 17.6 - 2.5, 20.9, -45.7), (s * 17.6 + 2.5, 20.9, -45.7)], lamp, towards=(0, 23, -400))
        for q in (-1.1, 1.1):
            asta(m, "body", "griglia_faro", [(s * 17.6 + q, 26.4, -44.6), (s * 17.6 + q, 26.0, -46.4), (s * 17.6 + q, 20.8, -46.4)], 0.28, dark, 4, False)
        m.box("body", "freccia_%d" % s, (s * 22.8 - 1.5, 20, -44.4), (3, 2, 1), lambda *_: AMBER, 0)
        m.box("body", "paraspruzzi_%d" % s, (s * 21.2 - 4, 12, -50.4), (8, 8, 1), lambda *_: shade(PLASTIC, 0.7), -0.3), m.box("body", "paraspruzzi_dietro_%d" % s, (s * 21.2 - 4, 11, 48.6), (8, 9, 1), lambda *_: shade(PLASTIC, 0.7), -0.3)
        tornio(m, "body", "gancio", (s * 8, 14.6, -49.6), (0, 0, -1), [(0, 1.5), (1.4, 1.5), (1.9, 0.9)], 8, steel, (None, steel))
        m.box("body", "cassetta_%d" % s, (s * 22 - 3, 21, 2 if s > 0 else -12), (6, 5, 14), lambda side, i, j, a, b: shade(c, 0.68 if i in (0, a - 1) or j in (0, b - 1) else 0.92))
        lamps = m.where.setdefault("coda", m.region(8, 10, lambda i, j: shade((70, 20, 20), 1.0) if i in (0, 7) or j in (0, 9) else AMBER if j < 4 else RED, 0))
        m.box("body", "fanale_%d" % s, (s * 21.4 - 2, 19.4, 48.6), (4, 5, 1), lambda *_: PLASTIC, 0.1), m.flat("body", "fanale", [(s * 21.4 - 1.8, 24.2, 49.9), (s * 21.4 + 1.8, 24.2, 49.9), (s * 21.4 + 1.8, 19.6, 49.9), (s * 21.4 - 1.8, 19.6, 49.9)], lamps, towards=(0, 22, 999))
    wood = m.swatch((150, 116, 74))
    asta(m, "body", "badile", [(24.0, 26.2, 20), (24.0, 26.2, 38)], 0.5, wood, 5), sbarra(m, "body", "badile_lama", (24.0, 26.2, 20), (24.0, 26.0, 14.6), 3.6, 0.5, steel)
    asta(m, "body", "fune", [(-24.0, 26.0, 8), (-24.4, 26.2, 20), (-23.6, 26.2, 32), (-24.0, 26.0, 40)], 0.6, steel, 5)
    asta(m, "body", "scarico", [(17.4, 21.8, 44), (17.4, 24.8, 48.2), (17.4, 25.6, 52)], [1.4, 1.5, 1.6], m.region(12, 12, lambda i, j: shade((120, 104, 88), 0.86 + 0.04 * (i % 4))), 8)
    for n in range(3):  # three spare links on the slope ahead
        sbarra(m, "body", "maglia", (3.4 + 4.6 * n, 24.2, -39.6), (6.9 + 4.6 * n, 24.2, -39.6), 3.6, 1.3, m.swatch((74, 72, 68)))
    tornio(m, "body", "gancio_traino", (0, 12, 48.4), (0, 0, 1), [(0, 1.8), (2.4, 1.8), (2.8, 2.8), (4.6, 2.8)], 8, steel, (None, black))
    targa(m, "body", -13, 22.4, 49.6, 1, 9, 2.4)
    persona(m, "driver", (-8.4, 21.4, -29.4), ((-5.0, 27.4, -34.4), (-11.8, 27.4, -34.4)), elbows=0.5, skin=("#E0B48E", "#CFA078", "#B88660", "#E6BE98")[k], hair=("#3A2A20", "#6A6A6C", "#241C18", "#7A4E28")[k], shirt="#6A7150")
    return m
