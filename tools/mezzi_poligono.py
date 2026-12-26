"""
What the training ground follows in the sky with (phase 28 [FA-46]): a trailer with a seat that turns, two tubes to look through and a ring to keep a thing in; and what is kept in it, a model aeroplane flown from the ground. Nothing on the trailer
throws anything: it looks, and it counts for how long. Both invented, no make, no model, no measure of a real one. See gen_mezzi.

The trailer has bones the game moves by itself (client StazioneRenderer): torre, that turns with the seat, and tubo, that rises. The aeroplane has elica.
"""
import math

import caratteri
from entita_bb import shade
from mesh_bb import Mesh
from mezzi_comuni import asta, cerchio, cuscino, lettera, palla, road_wheel, sbarra, tornio

WHITE, GREY, DARK, ORANGE, BLUE, BLACK = (236, 238, 234), (150, 158, 164), (58, 64, 70), (232, 116, 40), (60, 126, 186), (30, 32, 36)
# the axis the tubes rise about, over the ground; the seat; the eyes of who sits on it are at the same height as the axis
ASSE, SEDILE = 34.0, (17.0, 13.5)


def stazione(colour, k):
    m = Mesh(2801, 512, 512, 0.012)
    m.bone("body", (0, 0, 0))
    white, grey, dark, orange, black, steel = (m.swatch(c) for c in (WHITE, GREY, DARK, ORANGE, BLACK, (186, 194, 198)))
    # -- the trailer: a frame, two wheels, the bar it is pulled by, four legs that keep it still
    band = lambda side, i, j, w, h: ORANGE if side in ("left", "right") and (i // 5) % 2 == 0 and j < 3 else shade(GREY, 1.06 if side == "up" else 0.82 if side == "down" else 0.96)  # noqa: E731
    m.box("body", "telaio", (-12, 7, -24), (24, 3, 47), band)
    for s in (1, -1):
        road_wheel(m, "ruota_%s" % ("dx" if s > 0 else "sx"), (s * 15.5, 6, 11), 6, 4.4, "body", hub=(214, 218, 220))
        m.box("body", "parafango", (s * 15.5 - 3, 12.6, 4.4), (6, 1, 13), lambda side, i, j, w, h: shade(ORANGE, 1.05 if side == "up" else 0.8))
        for z, out in ((-19, -5), (19, 6)):  # the legs: an arm, a screw, a foot
            sbarra(m, "body", "braccio", (s * 11, 8.6, z), (s * 25, 8.2, z + out), 2.4, 2.4, orange)
            asta(m, "body", "vite", [(s * 25, 12.6, z + out), (s * 25, 1.0, z + out)], 0.9, steel, 7)
            tornio(m, "body", "piede", (s * 25, 0, z + out), (0, 1, 0), [(0, 3.4), (0.6, 3.4), (1.6, 1.2)], 10, dark, (dark, dark))
            asta(m, "body", "manovella", [(s * 25, 12.6, z + out), (s * 27.2, 12.8, z + out), (s * 27.2, 14.6, z + out)], 0.4, dark, 5)
    asta(m, "body", "timone", [(7, 8.4, -24), (0, 7.4, -44), (-7, 8.4, -24)], 1.2, dark, 6), asta(m, "body", "gancio", [(0, 7.4, -43), (0, 7.4, -49)], 1.5, steel, 7)
    asta(m, "body", "ruotino_asta", [(0, 11, -40), (0, 3, -40)], 0.8, steel, 6), tornio(m, "body", "ruotino", (-1.2, 2.4, -40), (1, 0, 0), [(0, 2.4), (2.4, 2.4)], 10, black, (grey, grey))
    # -- what it carries: the box of the batteries with its name, a reel of cable, two lamps, the triangles
    sign = lambda side, i, j, w, h: DARK if side in ("left", "right") and caratteri.punto("RADIO", i - 5, j - 5) else shade(WHITE, 1.02 if side == "up" else 0.9 if side in ("front", "back") else 0.97)  # noqa: E731
    m.box("body", "batterie", (-11, 10.4, 12.5), (8, 8, 10), sign), m.box("body", "maniglia", (-9.5, 17.9, 17), (5, 1, 1), lambda *_: DARK)
    tornio(m, "body", "bobina", (4, 14.4, 17.5), (1, 0, 0), [(0, 4.2), (0.7, 4.2), (0.7, 2.6), (5.3, 2.6), (5.3, 4.2), (6, 4.2)], 12, orange, (grey, grey)), asta(m, "body", "bobina_piede", [(7, 10, 17.5), (7, 14.4, 17.5)], 0.7, dark, 5)
    for s in (1, -1):
        m.box("body", "fanale", (s * 9 - 2, 7.6, 23), (4, 2, 1), lambda side, i, j, w, h: (206, 48, 40) if i * 2 < w else (240, 168, 48))
        m.quad("body", "triangolo", [(s * 5 - 1.8, 7.4, 23.1), (s * 5 + 1.8, 7.4, 23.1), (s * 5, 10.2, 23.1), (s * 5, 10.2, 23.1)], [(m.swatch((206, 48, 40))).middle()] * 4, towards=(s * 5, 8, 999))
    # -- what turns: a plate, a column, a yoke; the seat with its foot rest
    m.bone("torre", (0, 10.4, 0), "body")
    ring = m.region(64, 6, lambda i, j: DARK if i % 8 == 0 and j > 2 else shade(WHITE, 0.94))
    tornio(m, "torre", "piatto", (0, 10.4, 0), (0, 1, 0), [(0, 11.4), (2.2, 11.4), (2.6, 10.8)], 20, ring, (white, white))
    tornio(m, "torre", "colonna", (0, 12.8, 0), (0, 1, 0), [(0, 6), (1.4, 5), (9, 4.2), (12, 4.6)], 14, white, (None, white))
    m.box("torre", "forcella", (-13.4, 24.4, -2.4), (27, 3, 5), lambda side, i, j, w, h: shade(WHITE, 1.02 if side == "up" else 0.9))
    for s in (1, -1):
        m.box("torre", "montante", (s * 12.2 - 1.2, 27.4, -2.2), (2, 9, 4), lambda side, i, j, w, h: ORANGE if j < 2 else shade(WHITE, 0.95))
        tornio(m, "torre", "perno", (s * 13.4, ASSE, 0), (s, 0, 0), [(0, 2.2), (0.8, 2.0), (1.1, 1.2)], 12, grey, (None, dark))
    asta(m, "torre", "braccio_sedile", [(0, 14.5, 4), (0, 14.2, 10), (0, SEDILE[0], SEDILE[1])], 1.4, grey, 8)
    cloth, side = m.region(20, 20, lambda i, j: shade((52, 74, 104), 0.86 if i in (6, 13) else 1.0)), m.swatch((38, 54, 78))
    cuscino(m, "torre", "sedile", 0, 10, SEDILE[0], SEDILE[0] + 2, SEDILE[1] - 5, SEDILE[1] + 5, cloth, side)
    m.box("torre", "schienale", (-4.6, SEDILE[0] + 3.2, SEDILE[1] + 4.6), (9, 10, 2), lambda s_, i, j, w, h: shade((52, 74, 104), 0.8 if s_ in ("left", "right") else 1.0)), asta(m, "torre", "schienale_ferro", [(0, SEDILE[0], SEDILE[1] + 4), (0, SEDILE[0] + 5, SEDILE[1] + 6.4)], 0.7, grey, 5)
    sbarra(m, "torre", "poggiapiedi", (-6, 14.4, 2.6), (6, 14.4, 2.6), 3, 0.8, dark)
    # -- what rises: the long tube on the left, the short one on the right, the ring in the middle, the grips
    m.bone("tubo", (0, ASSE, 0), "torre")
    asta(m, "tubo", "asse", [(-12.2, ASSE, 0), (12.2, ASSE, 0)], 1.1, grey, 8)
    paint = m.region(48, 52, lambda i, j: ORANGE if 9 <= j < 13 else BLUE if j >= 47 else shade(WHITE, 0.96 if i % 12 else 0.9))
    lens = m.region(16, 16, lambda i, j: (186, 220, 240) if i + j < 11 and i > 3 and j > 2 else (54, 96, 150) if math.hypot(i - 7.5, j - 7.5) < 6.6 else BLACK, 0)
    tornio(m, "tubo", "lungo", (-7.4, ASSE + 1.6, 9.5), (0, 0, -1), [(0, 2.6), (1.5, 3.4), (22, 3.4), (24, 4.4), (33, 4.4)], 14, paint, (dark, lens))
    tornio(m, "tubo", "corto", (7.4, ASSE + 1.0, 8), (0, 0, -1), [(0, 1.7), (1, 2.2), (16, 2.2), (17, 2.8), (22, 2.8)], 12, paint, (dark, lens))
    for x in (-7.4, 7.4):
        m.box("tubo", "collare", (x - 1, ASSE - 1.4, -1.4), (2, 2, 3), lambda *_: DARK)
    m.box("tubo", "antenna", (-5, ASSE + 8, -3), (10, 7, 1), lambda s_, i, j, w, h: shade(GREY, 0.8 if (i % 4 == 0 or j % 4 == 0) and s_ in ("front", "back") else 1.05)), asta(m, "tubo", "antenna_palo", [(0, ASSE, 0), (0, ASSE + 9, -1.6)], 0.7, grey, 6)
    c, a, b = cerchio((0, ASSE, -13), (0, 0, -1), 2.6)
    for n in range(20):  # the ring one looks through
        t, u = 2 * math.pi * n / 20, 2 * math.pi * (n + 1) / 20
        p = lambda w: tuple(c[q] + a[q] * math.cos(w) + b[q] * math.sin(w) for q in range(3))  # noqa: E731
        asta(m, "tubo", "mirino", [p(t), p(u)], 0.28, orange, 4, caps=False)
    asta(m, "tubo", "mirino_asta", [(0, ASSE - 2.6, -13), (0, ASSE - 2.9, -4), (0, ASSE - 0.6, 0)], 0.45, dark, 5), asta(m, "tubo", "mirino_punto", [(0, ASSE - 2.6, -13), (0, ASSE - 0.5, -13)], 0.16, orange, 4)
    for s in (1, -1):
        asta(m, "tubo", "manico", [(s * 6, ASSE, 0), (s * 6, ASSE - 3, 5), (s * 6, ASSE - 4, 6.4)], 0.6, grey, 6), asta(m, "tubo", "impugnatura", [(s * 6, ASSE - 6.4, 6.4), (s * 6, ASSE - 2, 6.4)], 0.95, black, 7)
    return m


def aeromodello(colour, k):
    """A model aeroplane as wide as a table, with a little engine: white and orange, two stripes under the wings, that one may tell which way it leans."""
    m = Mesh(2802, 256, 256, 0.012)
    m.bone("body", (0, 0, 0))
    hot, cold = ((ORANGE, WHITE), ((206, 52, 64), WHITE))[k % 2]
    skin = m.region(40, 40, lambda i, j: DARK if 9 <= j < 14 and 6 < i % 20 < 14 else hot if j < 16 or j > 33 else cold)
    dark, steel, tyre = m.swatch(DARK), m.swatch((186, 194, 198)), m.swatch(BLACK)
    tornio(m, "body", "fusoliera", (0, 0, -12), (0, 0.02, 1), [(0, 1.5), (1.2, 2.5), (6, 2.9), (13, 2.6), (20, 1.6), (27, 0.8)], 12, skin, (dark, dark))
    up = m.region(84, 16, lambda i, j: hot if i < 9 or i >= 75 else DARK if 18 <= i < 21 or 63 <= i < 66 else cold)
    under = m.region(84, 16, lambda i, j: DARK if (i // 6) % 2 == 0 and (i < 30 or i >= 54) else cold)

    def wing(name, x, y, z0, z1, rise, thick, over, below):
        for s in (1, -1):
            a, b = (0, y, z0), (s * x, y + rise, z0 + (z1 - z0) * 0.22)
            c, d = (s * x, y + rise, z1 - (z1 - z0) * 0.05), (0, y, z1)
            pts = [a, b, c, d]
            uv = lambda p: (0.5 + p[0] / (2 * x) * 0.98, (p[2] - z0) / (z1 - z0))  # noqa: E731
            m.quad("body", name, [(p[0], p[1] + thick / 2, p[2]) for p in pts], [over.at(*uv(p)) for p in pts], towards=(s * x / 2, 999, 0))
            m.quad("body", name, [(p[0], p[1] - thick / 2, p[2]) for p in pts], [below.at(*uv(p)) for p in pts], towards=(s * x / 2, -999, 0))
            for p, q in ((a, b), (b, c), (c, d)):
                m.quad("body", name + "_bordo", [(p[0], p[1] + thick / 2, p[2]), (q[0], q[1] + thick / 2, q[2]), (q[0], q[1] - thick / 2, q[2]), (p[0], p[1] - thick / 2, p[2])], [over.at(0.04 if q is b or p is b else 0.5, 0.5)] * 4, inside=(s * x / 2, y + rise / 2, (z0 + z1) / 2))
    wing("ala", 21, 2.4, -6, 1.6, 2.2, 0.7, up, under)
    tail = m.region(30, 12, lambda i, j: hot if i < 5 or i >= 25 else cold)
    wing("coda", 7.6, 0.8, 11.6, 15.4, 0.3, 0.4, tail, tail)
    fin = m.region(16, 18, lambda i, j: hot if j < 7 else cold)
    for way in (1, -1):
        m.quad("body", "deriva", [(0.2 * way, 0.8, 10.6), (0.2 * way, 6.6, 13.4), (0.2 * way, 6.8, 15.8), (0.2 * way, 0.8, 15.6)], [fin.at(0.05, 0.95), fin.at(0.5, 0.05), fin.at(0.95, 0.03), fin.at(0.95, 0.95)], towards=(999 * way, 3, 13))
    for s in (1, -1):
        asta(m, "body", "carrello", [(s * 1.4, -1.8, -6.5), (s * 5, -5.4, -7)], 0.4, steel, 5), tornio(m, "body", "ruota", (s * 5 - 0.7, -5.6, -7), (1, 0, 0), [(0, 1.5), (0.5, 1.8), (1.4, 1.5)], 10, tyre, (steel, steel))
    asta(m, "body", "antenna", [(0, 2.6, 3), (0, 5.6, 5.4), (0, 1.6, 12)], 0.12, dark, 4), palla(m, "body", "cappottina", (0, 2.5, -2), 1.9, m.swatch(BLUE), 9)
    m.bone("elica", (0, 0, -12.8), "body")
    palla(m, "elica", "ogiva", (0, 0, -12.8), 1.2, m.swatch(hot), 8)
    blade = m.swatch((74, 58, 44))
    for s in (1, -1):
        for way in (1, -1):
            m.quad("elica", "pala", [(-0.6, 0.4 * s, -12.9 + 0.08 * way), (0.6, 0.4 * s, -12.9 + 0.08 * way), (0.75, 6.4 * s, -12.9 + 0.08 * way), (-0.45, 6.4 * s, -12.9 + 0.08 * way)], [blade.middle()] * 4, towards=(0, 3 * s, 999 * way))
    return m
