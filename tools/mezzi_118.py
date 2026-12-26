"""
The vehicles of the rescues (phase 27 [OS-4, OS-5], [NC3-231]): the ambulance in its four liveries, with the room behind the cab as who lies in it sees it, the door that slides on the right and the two behind that open wide; the car
of the doctor; the stretcher on its wheels. The number and the words are true; the makers have none, the badges of the services are not drawn, the liveries are invented. See gen_mezzi.

What moves has bones of its own, turned by the class Attrezzi of the game: porta_dx and porta_sx (the doors behind), porta_lato (slides back), lampo_destro and lampo_sinistro (the blue lamps), compagno (who sits beside the driver),
soccorritore (who sits by the patient). Of the stretcher: lettino goes up and down, gamba_a and gamba_b turn under it, coperta is there when somebody lies on it.
"""
import math

import caratteri
from entita_bb import hexc, mix, shade
from mesh_bb import Mesh
from mezzi_comuni import (AMBER, BLACK, BLUE, BLUE_SPARK, CHROME, CREAM, INSIDE, LAMP, PLASTIC, RED, SHINE, STEEL, WHITE, Abitacolo, Guscio, asta, carena, cuscino, fanale, grips, lettera, persona, plancia, posteriore, road_wheel, sbarra,
                          smooth, specchio, targa, tornio, volante)
from mezzi_furgoni import Furgone

SNOW, LIME, INK = (241, 241, 238), (208, 228, 62), hexc("#23365C")
DARK_LAMP = (36, 58, 120)
UNIFORM = "#E4621F"
NAVY = (38, 46, 66)
FROST = (222, 232, 236, 196)
# what each livery says: the number (or nothing), the great word, the small one over the windows
SCRITTE = (("118", "AMBULANZA", "EMERGENZA SANITARIA"), ("118", "AMBULANZA", "SOCCORSO AVANZATO"), ("", "VOLONTARI", "TRASPORTO SOCIALE"), ("", "TRASFERIMENTI", "ASP TRAPANI"))
BATTITO = ((0, 0), (6, 0), (7.4, 0.9), (8.8, 0), (10.2, 0), (11, -0.9), (12.1, 2.3), (13.3, -1.9), (14.2, 0), (16, 0), (17.6, 1.0), (19.2, 0), (26, 0))


def battito(z):
    """The line of the monitors, that runs along the band: how high it is at a point."""
    u = z % 26
    for (a, p), (b, q) in zip(BATTITO, BATTITO[1:]):
        if a <= u <= b:
            return p + (q - p) * (u - a) / (b - a)
    return 0


def acceso(side, i, j, a, b):
    """A blue lamp that is on."""
    return (60, 62, 68) if side == "down" or j == b - 1 else BLUE_SPARK if side != "up" and i % 5 == 2 and j == 0 else BLUE


def fascia(band, z, y, low, high):
    """The band along the side, edged with a strip that shines, and the line of the monitors on it; None out of it."""
    if not low - 1.2 < y < high + 1.2:
        return None
    if y < low or y > high:
        return LIME if int(z * 1.3) % 6 else shade(LIME, 0.84)
    for dz in (-0.3, 0, 0.3):
        if abs(y - (low + high) / 2 - battito(z + dz)) < 0.42:
            return SNOW
    return band


def ambulanza(colour, k):
    """The ambulance: a tall van, white. Behind the cab the room: the stretcher's place on the left of the middle, the cupboards along the left side, on the right the seat of who watches over the patient."""
    m = Mesh(2711, 1024, 512, 0.01)
    band = hexc(colour)
    number, name, small = SCRITTE[k]
    m.bone("body", (0, 0, 0))
    rear, door = 38.0, (-25.6, -11.6)
    window, on_door = (3.0, 30.0, 25.8, 33.0), (door[0] + 2.4, door[1] - 2.4, 24.4, 33.0)  # z from and to, y from and to
    inside = lambda box, z, y, more=0.0: box[0] - more < z < box[1] + more and box[2] - more < y < box[3] + more  # noqa: E731
    big = max(1.25, caratteri.larga(name) / 43)

    def hole(hand, z, y):
        return hand > 0 and door[0] + 0.5 < z < door[1] - 0.5 and 8.6 < y < 35.2

    def below(hand, z, y):
        return fascia(band, z, y, 11.2, 15.6)

    def above(hand, z, y, glass=True):
        for box in (window, on_door) if hand > 0 else (window,):
            if glass and inside(box, z, y):
                return (0, 0, 0, 0)
            if glass and inside(box, z, y, 0.8):
                return BLACK
        if number and lettera(number, z, y, door[0] + 1.4, 24.0, hand, 1.35):
            return band
        if lettera(name, z, y, -8.6, 19.0 + 0.6 + 7 / big, hand, big):
            return INK
        if lettera(small, z, y, 16.5 - caratteri.larga(small) / 5.6, 36.6, hand, 2.8):
            return shade(band, 0.92)
        return None

    def behind(a, y, up):
        x = abs(a)
        if x < 14.3 and 9.0 < y < 35.4:
            return (0, 0, 0, 0)
        if x < 15.0 and 8.4 < y < 36.0:
            return BLACK
        return shade(PLASTIC, 0.95) if y < 8.6 else shade(SNOW, 0.97)

    def face(a, y):
        # read in the mirror of who is ahead: the letters are written the other way
        wide = caratteri.larga("AMBULANZA") / 2.7
        i, j = math.floor((a + wide / 2) * 2.7), math.floor((17.2 - y) * 2.7)
        if 0 <= i < caratteri.larga("AMBULANZA") and caratteri.punto("AMBULANZA", i, j):
            return band
        return band if 8.7 < y < 9.6 and abs(a) > 10 else None
    van = Furgone(m, SNOW, rear=rear, below=below, above=above, behind=behind, hole=hole, face=face, axles=(-40, 25), grille=8.6)
    soffitto(m, band, rear)
    vano(m, van, k, band, door, window, on_door, rear)
    porte(m, van, k, band, above, below, door, on_door, rear)
    lampi(m, rear)
    # -- the two in the cab: who drives, who gets off first
    persona(m, "driver", (-7.6, 12.0, -34.0), grips(van.wheel_at, 3.6, -40), elbows=0.15, shirt=UNIFORM, skin="#CFA078", hair="#3A2A20")
    persona(m, "compagno", (8.6, 12.0, -34.0), ((10.6, 14.0, -40.4), (6.6, 14.0, -40.4)), elbows=0.15, skin="#B88660", hair="#241C18", shirt=UNIFORM)
    m.bone("soccorritore", (9.6, 19.0, 6.0), "body", (0, 72, 0))
    persona(m, "soccorritore_seduto", (9.6, 19.0, 6.0), ((12.0, 21.4, -0.6), (7.2, 21.4, -0.6)), ((11.8, 12.5, -1.6), (7.4, 12.5, -1.6)), parent="soccorritore", shins=(6.0, 6.2), skin="#D8AC84", hair="#5A3E28", shirt=UNIFORM,
            trousers=NAVY, shoe=(40, 42, 46))
    van.wheels()
    return m


def soffitto(m, band, rear):
    """The high roof over that of the van, with the sloping front the lamps are on."""
    def side(i, j):
        z, y = -37 + (i + 0.5) / 2, 43.4 - (j + 0.5) / 2
        return band if 38.6 < y < 39.6 and z > -31 else shade(SNOW, 1.02 if y > 41.6 else 0.97)
    picture = m.region(150, 14, side)
    half = lambda top, w: [(15.6, 36.4), (15.3, min(39.0, top - 0.4)), (w, top - 0.6 if top > 38 else top), (w - 2.2, top), (0, top + 0.3)]  # noqa: E731
    front = [(12.6, 36.4), (12.4, 36.5), (11.4, 36.7), (9.8, 36.8), (0, 37.0)]
    sections = [(-37.0, front), (-34.6, half(38.6, 13.4)), (-32.4, half(40.4, 13.8)), (-29.6, half(42.2, 14.2)), (-20, half(42.8, 14.3)), (0, half(43.0, 14.4)), (rear - 3.2, half(42.8, 14.3)), (rear - 0.9, half(42.0, 13.8))]
    back = m.region(60, 14, lambda i, j: shade(SNOW, 0.93))
    carena(m, "body", "tetto_alto", sections, picture, (None, back), (-37, rear, 36.4, 43.4))
    # the ventilation, the aerial of the radio
    m.box("body", "aeratore", (-4, 43, 14), (8, 2, 8), lambda s, i, j, w, h: shade((206, 208, 210), 1.06 if s == "up" else 0.8 if i % 2 else 0.95))
    asta(m, "body", "antenna", [(9, 43.0, -18), (9.4, 53, -16.4)], [0.34, 0.14], m.where.setdefault("antenna", m.swatch(BLACK)), 4)


def lampi(m, rear):
    """The blue lamps: a bar over the cab, two on the corners behind."""
    y, z = 43.0, -27.6
    for name, x in (("lampo_destro", 2), ("lampo_sinistro", -13)):
        m.bone(name, (x + 5, y + 1, z), "body")
        m.box(name, name + "_acceso", (x, int(y), z - 2), (11, 3, 4), acceso)
        m.box("body", name + "_spento", (x, int(y), z - 2), (11, 3, 4), lambda *_: DARK_LAMP, -0.15)
    m.box("body", "barra", (-2, int(y), z - 2), (4, 3, 4), lambda *_: (226, 228, 230))
    for name, x in (("lampo_sinistro", 11.4), ("lampo_destro", -14.4)):
        m.box(name, name + "_coda_acceso", (x, 38.4, rear - 1.6), (3, 2, 2), acceso)
        m.box("body", name + "_coda_spento", (x, 38.4, rear - 1.6), (3, 2, 2), lambda *_: DARK_LAMP, -0.15)


def vano(m, van, k, band, door, window, on_door, rear):
    """The room of the patient, all pale and easy to wash: what one looks at while lying down is its ceiling, with two long lamps, the cupboards, the window behind."""
    z0, z1, w, low, high = van.WALL + 0.5, rear - 1.4, 15.0, 12.4, 41.2
    pale, blue = (226, 232, 234), (150, 186, 206)
    d = 2
    for hand in (1, -1):
        def lining(i, j, hand=hand):
            z, y = z0 + (i + 0.5) / d, 37.4 - (j + 0.5) / d
            for box in (window, on_door) if hand > 0 else (window,):
                if box[0] < z < box[1] and box[2] < y < box[3]:
                    return None
                if box[0] - 0.9 < z < box[1] + 0.9 and box[2] - 0.9 < y < box[3] + 0.9:
                    return (120, 126, 132)
            if y < 13.4:
                return (110, 118, 126)
            if 20.6 < y < 21.6:
                return shade(blue, 0.96)
            return shade(pale, 0.9 if (z - z0) % 16 < 0.5 else 1.0 if y > 21.6 else 0.94)
        region = m.region(math.ceil((z1 - z0) * d), 50, lining)
        a, b = (door[1], z1) if hand > 0 else (z0, z1)
        cut = lambda z: (z - z0) / (z1 - z0)  # noqa: E731
        m.quad("body", "vano", [(hand * w, 37.4, a), (hand * w, 37.4, b), (hand * w, low, b), (hand * w, low, a)], [region.at(cut(a), 0), region.at(cut(b), 0), region.at(cut(b), 1), region.at(cut(a), 1)], towards=(0, 24, (a + b) / 2))
        m.quad("body", "vano", [(hand * w, 37.4, z0), (hand * w, 37.4, z1), (hand * 12.4, high, z1), (hand * 12.4, high, z0)], [m.where.setdefault("bianco_vano", m.swatch(shade(pale, 1.03))).middle()] * 4, towards=(0, 24, 6))
        if hand > 0:  # over the sliding door
            m.quad("body", "vano", [(w, 37.4, z0), (w, 37.4, door[1]), (w, 35.0, door[1]), (w, 35.0, z0)], [m.where["bianco_vano"].middle()] * 4, towards=(0, 24, -18))
    top = m.region(50, 128, lambda i, j: (248, 250, 246, 254) if (8 < i < 13 or 36 < i < 41) and j % 42 not in (0, 1, 2) and 4 < j < 124 else (186, 192, 196) if (7 < i < 14 or 35 < i < 42) and 3 < j < 125 else shade(pale, 1.05))
    m.flat("body", "vano_cielo", [(-12.4, high, z0), (12.4, high, z0), (12.4, high, z1), (-12.4, high, z1)], top, towards=(0, 0, 6))
    floor = m.region(60, 128, lambda i, j: shade((116, 128, 138), 0.9 if (i * 7 + j * 3) % 11 == 0 else 1.0) if 1 < i < 58 else (84, 92, 100))
    m.flat("body", "vano_pavimento", [(-w, low, z0), (w, low, z0), (w, low, z1), (-w, low, z1)], floor, towards=(0, 99, 6))
    # the wall of the cab with its little window; the frame round the doors behind
    front = m.region(60, 58, lambda i, j: (52, 66, 76) if 20 < i < 40 and 14 < j < 26 else (120, 126, 132) if 18 < i < 42 and 12 < j < 28 else shade(pale, 0.97))
    m.flat("body", "vano_davanti", [(-w, high, z0), (w, high, z0), (w, low, z0), (-w, low, z0)], front, towards=(0, 24, 99))
    grey = m.where.setdefault("cornice", m.swatch((160, 168, 174)))
    for four in ([(-w, high, z1), (w, high, z1), (w, 35.4, z1), (-w, 35.4, z1)], [(-w, 35.4, z1), (-14.3, 35.4, z1), (-14.3, low, z1), (-w, low, z1)], [(w, 35.4, z1), (14.3, 35.4, z1), (14.3, low, z1), (w, low, z1)]):
        m.quad("body", "vano_dietro", four, [grey.middle()] * 4, towards=(0, 24, -99))
    m.quad("body", "vano_soglia", [(-14.3, low, z1), (14.3, low, z1), (14.3, 9.0, rear), (-14.3, 9.0, rear)], [van.rubber.middle()] * 4, towards=(0, 99, 99))
    step = m.region(14, 6, lambda i, j: shade(PLASTIC, 1.3 if j % 3 == 0 else 1.0))
    for y, za, zb, out in ((low, door[0], door[1], 14.9), (8.6, door[0], door[1], 16.4)):
        m.quad("body", "vano_gradino", [(out, y, za), (out, y, zb), (11.6, y, zb), (11.6, y, za)], [step.at(0, 0), step.at(1, 0), step.at(1, 1), step.at(0, 1)], towards=(12, 99, -18))
    m.quad("body", "vano_gradino", [(14.95, low, door[0]), (14.95, low, door[1]), (14.95, 8.6, door[1]), (14.95, 8.6, door[0])], [step.middle()] * 4, towards=(99, 10, -18))
    # -- the panes: frosted along the sides
    ice = m.region(28, 8, lambda i, j: FROST if j > 1 else SHINE, 0)
    m.bone("vetri_vano", (0, 24, 0), "body")
    for hand in (1, -1):
        for x, way in ((16.35, 99), (15.05, -99)):
            m.flat("vetri_vano", "vetro_vano", [(hand * x, window[3] + 0.4, window[0] - 0.4), (hand * x, window[3] + 0.4, window[1] + 0.4), (hand * x, window[2] - 0.4, window[1] + 0.4), (hand * x, window[2] - 0.4, window[0] - 0.4)], ice,
                   towards=(hand * (x + way), 28, 15))
    # -- along the left side: the worktop with its drawers, the cupboards over it, the screen with its line
    def drawers(side, i, j, a, b):
        if side == "up":
            return shade((206, 212, 214), 0.92 if j in (0, b - 1) else 1.0)
        if side == "right":
            return (120, 126, 132) if i % 10 == 0 or j == 0 else (88, 96, 104) if i % 10 in (4, 5, 6) and j % 4 == 1 else shade(pale, 0.95 if j % 4 == 0 else 1.0)
        return shade(pale, 0.9)

    def cupboard(side, i, j, a, b):
        if side == "right":
            return (110, 118, 126) if i % 13 == 0 or j in (0, b - 1) else mix(blue, SNOW, 0.35 if (i + j) % 7 else 0.6)
        return shade(pale, 0.92)
    m.box("body", "mobile_basso", (-15, 12.4, -25), (5, 9, 40), drawers)
    m.box("body", "pensile", (-15, 33.4, -25), (5, 6, 60), cupboard)
    m.box("body", "monitor", (-14.4, 22.2, -14), (3, 7, 9), lambda s, i, j, a, b: (40, 44, 50) if s != "right" or i in (0, a - 1) or j in (0, b - 1) else (90, 240, 130, 254) if j == 3 + (-2 if i == 4 else 1 if i == 5 else 0) else (14, 26, 24))
    for z in (-6, 0, 6):
        m.box("body", "borsa_%d" % z, (-14.2, 21.4, z + 3), (3, 4, 5), lambda s, i, j, a, b, z=z: SNOW if s == "right" and (j == 1 or i == 2) and 0 < i < 4 and j < 3 else shade(hexc(("#C8442E", "#2E6FB4", "#3C9A5A")[(z + 6) // 6]), 0.92 if j == b - 1 else 1.0))
    # -- on the right the seat, a belt, the fire extinguisher, a folded wheelchair behind it
    cloth = m.region(12, 12, lambda i, j: shade((62, 96, 132), 0.84 if i in (0, 11) else 1.0))
    edge = m.swatch((52, 82, 114))
    m.bone("sedile_giro", (9.6, 19.0, 6.0), "body", (0, 72, 0))
    cuscino(m, "sedile_giro", "sedile_vano", 9.6, 4.4, 15.4, 18.8, 1.8, 9.6, cloth, edge)
    cuscino(m, "sedile_giro", "schienale_vano", 9.6, 4.3, 18.4, 31.0, 8.4, 10.0, cloth, edge, 0.3)
    m.box("sedile_giro", "piede_sedile", (8, 12, 4), (4, 4, 4), lambda *_: (86, 92, 98))
    tornio(m, "body", "estintore_vano", (12.8, 12.6, 18.6), (0, 1, 0), [(0, 1.5), (6.4, 1.5), (7.4, 0.8), (8.4, 0.5)], 8, m.swatch((198, 42, 34)))
    wheel = m.region(14, 14, lambda i, j: (44, 46, 50) if 5.6 < math.hypot(i - 6.5, j - 6.5) < 7 else (150, 156, 162) if abs(i - 6.5) < 0.6 or abs(j - 6.5) < 0.6 or math.hypot(i - 6.5, j - 6.5) < 1.4 else None if math.hypot(i - 6.5, j - 6.5) < 7 else None)
    for x in (12.2, 14.4):
        m.flat("body", "carrozzina", [(x, 23.4, 21.4), (x, 23.4, 32.4), (x, 12.5, 32.4), (x, 12.5, 21.4)], wheel, towards=(-99, 18, 27))
    m.box("body", "carrozzina_telo", (12.4, 14.6, 22.6), (2, 12, 8), lambda s, i, j, a, b: shade((46, 74, 116), 0.86 if (i + j) % 5 == 0 else 1.0))
    # -- a rail along the ceiling, and on it a sack of water on its hook: nothing more is said of it
    steel = m.where.setdefault("acciaio_vano", m.swatch((196, 202, 206)))
    asta(m, "body", "corrimano", [(-1.0, 40.9, -22), (-1.0, 39.4, -20.4), (-1.0, 39.4, 30.4), (-1.0, 40.9, 32)], 0.42, steel, 6)
    asta(m, "body", "gancio", [(-1.0, 39.4, -6), (-3.4, 37.6, -6)], 0.24, steel, 4)
    m.box("body", "sacchetto", (-5, 32.4, -7), (3, 5, 2), lambda s, i, j, a, b: shade((206, 224, 232), 0.86 if j == b - 1 else 1.05 if i == 1 else 0.97))
    asta(m, "body", "tubicino", [(-3.6, 32.4, -6), (-3.8, 27, -7.5), (-5.2, 22.8, -9)], 0.14, steel, 4, False)


def porte(m, van, k, band, above, below, door, on_door, rear):
    """The door on the right, that slides back along its rail; the two behind, hinged at the corners, each with its window."""
    m.bone("porta_lato", (17, 8, -26), "body")
    ys = (35.4, 31, 25, 18.6, 12, 8.4)
    at = lambda z, y, off: (van.upper if y >= 18.6 else van.lower).skin((van.upper if y >= 18.6 else van.lower).plan.along(z), y, off)  # noqa: E731

    def leaf(i, j):
        z, y = door[0] + (i + 0.5) / 3, 35.4 - (j + 0.5) / 3
        if on_door[0] < z < on_door[1] and on_door[2] < y < on_door[3]:
            return None
        if on_door[0] - 0.8 < z < on_door[1] + 0.8 and on_door[2] - 0.8 < y < on_door[3] + 0.8:
            return BLACK
        if i in (0, 41) or j in (0, 80):
            return shade(SNOW, 0.7)
        if 0.8 < z - door[0] < 1.8 and 16.6 < y < 18.4:
            return PLASTIC
        return (above(1, z, y, False) if y > 18.6 else below(1, z, y)) or shade(SNOW, 1.03)
    inner = lambda i, j: None if leaf(i, j) is None else (110, 118, 126) if i in (0, 41) or j in (0, 80) else (120, 126, 132) if leaf(i, j) == BLACK else shade((226, 232, 234), 0.94 if j > 42 else 1.0)  # noqa: E731
    skin, bare = m.region(42, 81, leaf), m.region(42, 81, inner)
    for off, region, way in ((0.3, skin, 999), (-0.4, bare, -999)):
        m.grid("porta_lato", "anta_lato", [[at(z, y, off) for z in door] for y in ys], lambda p, r, c, region=region: region.at(c, (35.4 - p[1]) / 27), towards=(way, 20, -18))
    for a in door:
        m.grid("porta_lato", "anta_bordo", [[at(a, y, 0.3) for y in ys], [at(a, y, -0.4) for y in ys]], lambda *_: van.rubber.middle(), towards=(16, 20, 99 if a > -20 else -99))
    ice = m.region(12, 10, lambda i, j: FROST if j > 1 else SHINE, 0)
    m.bone("vetri_porta_lato", (17, 8, -26), "porta_lato")
    for off, way in ((0.1, 999), (-0.2, -999)):
        a, b, y0, y1 = on_door[0] - 0.3, on_door[1] + 0.3, on_door[2] - 0.3, on_door[3] + 0.3
        m.flat("vetri_porta_lato", "vetro_lato", [at(a, y1, off), at(b, y1, off), at(b, y0, off), at(a, y0, off)], ice, towards=(way, 28, -18))
    sbarra(m, "body", "rotaia", (16.7, 19.0, door[1]), (16.7, 19.0, 4.0), 0.5, 0.8, van.rubber)
    # -- behind
    d, z = 3, rear + 0.35
    pane, words = (2.2, 12.0, 23.4, 33.4), SCRITTE[k][0]

    def outside(hand):
        def paint(i, j):
            x, y = (i + 0.5) / d, 35.2 - (j + 0.5) / d  # x from the middle outwards
            if pane[0] < x < pane[1] and pane[2] < y < pane[3]:
                return None
            if pane[0] - 0.7 < x < pane[1] + 0.7 and pane[2] - 0.7 < y < pane[3] + 0.7:
                return BLACK
            if i in (0, 42) or j in (0, 77):
                return shade(SNOW, 0.66)
            if y < 13.4 and y > 9.4:
                return LIME if int((x * hand - y + 60) / 2.6) % 2 else hexc("#D8432A")
            seen = fascia(band, x * hand, y, 14.6, 17.4) if 13.4 <= y < 18.8 else None
            if seen:
                return seen
            if words and hand > 0:
                # who looks from behind has the right door on the right: from the middle outwards the letters go on
                i2, j2 = math.floor((x - 2.4) * 1.5), math.floor((22.6 - y) * 2.2)
                if 0 <= i2 < caratteri.larga(words) and 0 <= j2 < 7 and caratteri.punto(words, i2, j2):
                    return band
            if hand < 0 and 1.0 < x < 3.2 and 19.6 < y < 21.2:
                return PLASTIC
            return shade(SNOW, 0.99)
        return paint
    linings = lambda i, j: None if outside(1)(i, j) is None else (110, 118, 126) if i in (0, 42) or j in (0, 77) else (120, 126, 132) if outside(1)(i, j) == BLACK else shade((226, 232, 234), 0.93)  # noqa: E731
    bare = m.region(43, 78, linings)
    clear = m.region(10, 10, lambda i, j: (150, 178, 190, 84) if 3 < i + j < 6 else (120, 150, 164, 60), 0)
    for name, s in (("porta_dx", 1), ("porta_sx", -1)):
        m.bone(name, (s * 14.5, 8, rear + 0.1), "body")
        region = m.region(43, 78, outside(s))
        a, b = s * 0.05, s * 14.35
        m.flat(name, "anta", [(a, 35.2, z), (b, 35.2, z), (b, 9.2, z), (a, 9.2, z)], region, towards=(0, 20, 999))
        m.flat(name, "anta", [(a, 35.2, z - 0.8), (b, 35.2, z - 0.8), (b, 9.2, z - 0.8), (a, 9.2, z - 0.8)], bare, towards=(0, 20, -999))
        for x in (a, b):
            m.quad(name, "anta", [(x, 35.2, z), (x, 35.2, z - 0.8), (x, 9.2, z - 0.8), (x, 9.2, z)], [van.rubber.middle()] * 4, inside=((a + b) / 2, 20, z - 0.4))
        for y, up in ((35.2, 999), (9.2, -999)):
            m.quad(name, "anta", [(a, y, z), (b, y, z), (b, y, z - 0.8), (a, y, z - 0.8)], [van.rubber.middle()] * 4, towards=(0, up, z - 0.4))
        m.bone("vetri_" + name, (s * 14.5, 8, rear + 0.1), name)
        for zz, way in ((z - 0.3, 999), (z - 0.5, -999)):
            m.flat("vetri_" + name, "vetro_dietro", [(s * (pane[0] - 0.2), pane[3] + 0.2, zz), (s * (pane[1] + 0.2), pane[3] + 0.2, zz), (s * (pane[1] + 0.2), pane[2] - 0.2, zz), (s * (pane[0] - 0.2), pane[2] - 0.2, zz)], clear, towards=(0, 28, way))


# ---------------------------------------------------------------- the stretcher

def barella(colour, k):
    """The stretcher: the bed of aluminium with its orange mattress and the head that is raised, two pairs of legs that fold under it, four small wheels; the belts and the blanket are there when somebody lies on it."""
    m = Mesh(2712, 128, 128, 0.012)
    metal, dark, tyre = m.region(4, 16, lambda i, j: shade((190, 196, 202), 1.08 if i == 1 else 0.94)), m.swatch((70, 74, 80)), m.swatch((40, 42, 46))
    m.bone("body", (0, 0, 0))
    m.bone("lettino", (0, 13, 0), "body")
    for s in (1, -1):
        asta(m, "lettino", "sponda", [(s * 4.4, 12.6, -15.6), (s * 4.4, 12.6, 15.2)], 0.45, metal, 6)
        asta(m, "lettino", "maniglione", [(s * 3.4, 12.6, 15.2), (s * 3.4, 14.4, 17.4)], 0.4, metal, 5)
        asta(m, "lettino", "maniglione", [(s * 3.4, 12.6, -15.6), (s * 3.4, 13.4, -17.6)], 0.4, metal, 5)
        asta(m, "lettino", "spondina", [(s * 4.8, 13.0, -4), (s * 4.8, 16.2, -3), (s * 4.8, 16.2, 5), (s * 4.8, 13.0, 6)], 0.32, metal, 5)
    for z, y in ((17.4, 14.4), (-17.6, 13.4)):
        asta(m, "lettino", "maniglione", [(-3.4, y, z), (3.4, y, z)], 0.45, tyre, 5)
    for z in (-14, -4, 6, 14):
        asta(m, "lettino", "traversa", [(-4.4, 12.4, z), (4.4, 12.4, z)], 0.35, metal, 5)
    orange = (232, 112, 34)
    m.box("lettino", "materasso", (-4, 13, -5), (8, 2, 20), lambda side, i, j, w, h: shade(orange, 0.8 if side == "up" and j % 7 == 6 else 1.06 if side == "up" else 0.84))
    m.bone("schienale", (0, 13, -5), "lettino", (16, 0, 0))
    m.box("schienale", "materasso_testa", (-4, 13, -15), (8, 2, 10), lambda side, i, j, w, h: shade(orange, 1.06 if side == "up" else 0.84))
    m.box("schienale", "cuscino", (-3, 15, -14), (6, 1, 5), lambda side, i, j, w, h: shade((236, 240, 242), 0.94 if i in (0, w - 1) else 1.0))
    m.bone("coperta", (0, 15, 0), "lettino")
    m.box("coperta", "telo", (-4, 15, -3), (8, 3, 17), lambda side, i, j, w, h: None if side == "down" else shade((214, 226, 232), 0.9 if (i + 2 * j) % 9 == 0 else 1.0), 0.35)
    for z in (0, 8):
        m.box("coperta", "cinghia_%d" % z, (-4, 15, z), (8, 3, 1), lambda side, i, j, w, h: None if side == "down" else (206, 40, 40) if side == "up" and i in (3, 4) else (46, 50, 58), 0.6)
    # -- the legs, hinged under the bed, and their wheels
    for name, z, lean in (("gamba_a", -10, -1), ("gamba_b", 10, 1)):
        m.bone(name, (0, 12.2, z), "body")
        for s in (1, -1):
            asta(m, name, name, [(s * 4.0, 12.2, z), (s * 4.0, 2.4, z + lean * 3.4)], 0.42, metal, 5)
            tornio(m, name, "ruota_" + name, (s * 4.0 - 0.7, 1.6, z + lean * 3.4), (1, 0, 0), [(0, 1.5), (1.4, 1.5)], 10, tyre, (dark, dark))
        asta(m, name, name, [(-4.0, 6.4, z + lean * 2.0), (4.0, 6.4, z + lean * 2.0)], 0.35, metal, 5)
    return m


# ---------------------------------------------------------------- the car of the doctor

def automedica(colour, k):
    """The car of the doctor: a tall estate car, white with the band of the ambulances, the blue lamps on its roof, in the back what the doctor brings."""
    m = Mesh(2713, 512, 512, 0.012)
    band, c = hexc(colour), SNOW
    m.bone("body", (0, 0, 0))
    black, chrome, rubber, card, cream, under = m.swatch(BLACK), m.swatch(CHROME), m.swatch(PLASTIC), m.swatch(INSIDE), m.swatch(CREAM), m.swatch((34, 34, 37))
    r, front, rear, low, seam = 5.6, -22.5, 21.5, 6.6, shade(SNOW, 0.62)
    top = lambda z: 15.6 + 2.6 * smooth((z + 38) / 15) if z < -20 else 18.2  # noqa: E731
    body = Guscio(m, [(0, -39.4), (6.0, -39.2), (10.4, -38.3), (12.9, -36.6), (14.2, -34.2)], [(14.3, 32.6), (13.4, 34.6), (11.4, 35.4), (0, 35.8)], lambda z: 14.6, low, top,
                  lambda y: 1.0 * ((10.4 - y) / 3.8) ** 2 if y < 10.4 else 0.7 * max(0, (y - 12.6) / 5.6) ** 2, axles=(front, rear), wheel=r, reach=6.9, stops=(-28, -19, -3.4, 13.2), over=10, depth=5.2)

    def flank(hand, z, y):
        near = min(math.hypot(z - front, y - r), math.hypot(z - rear, y - r))
        if near < 7.9:
            return shade(PLASTIC, 1.1 if near > 7.4 else 0.9)
        if y < 8.2:
            return shade(PLASTIC, 0.95)
        for z_ in (-19.6, -3.0, 12.6):
            if abs(z - z_) < 0.28 and y > 8.6:
                return seam
        for z_ in (-6.2, 9.6):
            if abs(z - z_) < 1.4 and 15.6 < y < 16.5:
                return shade(PLASTIC, 1.3)
        seen = fascia(band, z, y, 10.4, 13.6) if z > -34 else None
        return seen or shade(c, 1.06 - 0.012 * (18 - y))

    def nose(a, y):
        x = abs(a)
        if x < 7.6 and 9.6 < y < 13.4:
            return shade(PLASTIC, 1.4) if x > 7.1 or y > 12.9 or y < 10.1 else BLACK if int(y * 2) % 3 else shade(PLASTIC, 1.15)
        return shade(PLASTIC, 0.95) if y < 8.2 else shade(c, 1.04)

    def tail(a, y):
        x = abs(a)
        if x < 11.4 and (abs(y - 9.4) < 0.28 or abs(x - 11.2) < 0.28 and y > 9.4):
            return seam
        if 9.8 < y < 12.6 and x < 11:
            return LIME if int((x - y + 40) / 2.4) % 2 else hexc("#D8432A")
        return shade(PLASTIC, 0.95) if y < 8.2 else shade(c, 1.0)
    body.walls(flank, nose, tail, (0, 0.12, 0.35, 0.6, 0.85, 1))

    body.cofano(m.region(56, 40, lambda i, j: seam if abs(abs(i - 27.5) - 23) < 0.6 else shade(c, 1.08)), -19)
    body.arches(under, rubber, 1.0)
    base, eaves = 18.0, 29.0
    ahead, astern = (lambda y: -20.4 + (y - base) * 0.72), (lambda y: 33.4 - (y - base) * 0.42)

    def pillars(z, y):
        a, b = z - ahead(y), astern(y) - z
        if a < 1.4 or b < 1.8 or y > 28.2:
            return shade(c, 1.04)
        if y < base + 0.6 or y > 27.6 or a < 2.1 or b < 2.5 or -4.0 < z < -2.4 or 12.0 < z < 14.0:
            return BLACK
        return None
    cab = Abitacolo(m, c, base, eaves, ahead, astern, lambda y: 13.8 - 2.2 * ((y - base) / (eaves - base)) ** 1.25, pillars, (1.1, 0.5))
    cab.screen("parabrezza", False, ((-9.6, 8.4), (0.4, 8.4)), dark=black)
    cab.screen("lunotto", True, frame=(4, 3, 5, 4))
    cab.roof(m.region(48, 80, lambda i, j: shade(c, 0.92) if i % 8 == 0 and 6 < i < 42 and 5 < j < 74 else shade(c, 1.08)), 1.3, 0.35, cream)
    plancia(m, "cabin", 12.6, ((18.4, -20.0), (19.4, -17.4), (17.2, -16.0), (13.4, -17.0)), (rubber, rubber, card))
    wheel_at = (-6.2, 18.2, -15.0)
    volante(m, wheel_at, 3.4, "cabin", -30)
    body.floor(low + 0.1, under, False, 12.8, -38, 35)
    body.floor(9.6, under, True, 12.6, -19, 34)
    for s in (1, -1):
        m.quad("body", "pannello", [(s * 13.3, 18.0, -19), (s * 13.3, 18.0, 33), (s * 13.2, 10, 33), (s * 13.2, 10, -19)], [card.middle()] * 4, towards=(0, 14, 6))
    m.quad("body", "paratia", [(-13, 18.0, -19.4), (13, 18.0, -19.4), (13, 10, -19.4), (-13, 10, -19.4)], [black.middle()] * 4, towards=(0, 14, 0))
    m.quad("body", "paratia", [(-13, 18.0, 34), (13, 18.0, 34), (13, 10, 34), (-13, 10, 34)], [black.middle()] * 4, towards=(0, 14, 0))
    cloth = hexc("#4C5058")
    fabric, edge = m.region(16, 16, lambda i, j: shade(cloth, 0.8 if i in (0, 15) else 1.08 if i % 4 == 1 else 0.97)), m.swatch(shade(cloth, 0.86))
    for name, s in (("destro", 1), ("sinistro", -1)):
        cuscino(m, "cabin", "sedile_" + name, s * 6.4, 4.3, 8.6, 11.4, -12.0, -4.2, fabric, edge)
        cuscino(m, "cabin", "schienale_" + name, s * 6.4, 4.2, 10.8, 21.4, -5.0, -2.8, fabric, edge, 1.2)
        cuscino(m, "cabin", "poggiatesta_" + name, s * 6.4, 2.1, 21.6, 24.4, -3.4, -2.2, fabric, edge, 0.3)
        specchio(m, "cabin", "specchio_" + name, (s * 16.4, 20.2, -17.0), (3.8, 3.2), (s * 13.6, 18.9, -17.4), rubber)
    cuscino(m, "cabin", "panca", 0, 11.4, 8.8, 11.6, 3.6, 11.2, fabric, edge)
    cuscino(m, "cabin", "schienale_panca", 0, 11.4, 11.0, 20.0, 10.8, 12.8, fabric, edge, 1.0)
    # what the doctor brings: two rucksacks and a case in the back
    for n, (x, tone) in enumerate(((-10, "#C8442E"), (-3, "#2E6FB4"), (4, "#E0A92E"))):
        m.box("body", "zaino_%d" % n, (x, 9.7, 17), (6, 9, 9), lambda s, i, j, a, b, tone=tone: SNOW if s in ("back", "up") and (abs(i - a / 2 + 0.5) < 1 and 2 < j < 7 or 1 <= i <= a - 2 and j in (4, 5)) else shade(hexc(tone), 0.86 if j == b - 1 else 1.0))
    body.patch("faro", 8.6, 13.6, 10.8, 14.4, fanale(m, "faro", 22, 15), 0.45, 3, chrome)
    body.patch("freccia", 14.2, 17.2, 11.0, 14.0, m.region(7, 7, lambda i, j: AMBER if 0 < j < 6 and 0 < i < 6 else shade(AMBER, 0.75), 0), 0.4, 2, rubber)
    whole = body.plan.at[-1]
    body.patch("stop", whole - 15.4, whole - 12.2, 10.4, 17.0, posteriore(m, "stop", 7, 14), 0.4, 2, rubber)
    plastic = m.region(8, 12, lambda i, j: shade(PLASTIC, 1.2 if j == 0 else 0.8 if j > 9 else 1.0))
    body.bumper(0, body.plan.along(-30.6), ((9.8, 0.1), (9.4, 1.6), (6.4, 1.6), (5.4, 0.3)), rubber, 8, picture=plastic)
    body.bumper(body.plan.along(30.0), whole, ((9.2, 0.1), (8.8, 1.4), (6.6, 1.4), (5.8, 0.3)), rubber, 7, picture=plastic)
    targa(m, "body", 0, 7.8, -41.2, -1, 10, 2.1)
    targa(m, "body", 0, 13.4, 36.1, 1, 10, 2.1)
    grip = m.region(6, 3, lambda i, j: shade(PLASTIC, 1.3 if j == 0 else 0.9), 0)
    for z in (-5.4, 10.2):
        at = body.plan.along(z)
        body.patch("maniglia", at - 1.6, at + 1.2, 15.6, 16.6, grip, 0.5, 1, rubber)
    for name, x in (("lampo_destro", 1), ("lampo_sinistro", -10)):
        m.bone(name, (x + 4, 31, -6), "body")
        m.box(name, name + "_acceso", (x, 30, -8), (9, 3, 4), acceso)
        m.box("body", name + "_spento", (x, 30, -8), (9, 3, 4), lambda *_: DARK_LAMP, -0.15)
    sign = m.region(60, 10, lambda i, j: band if caratteri.punto("118", i - 2, j - 1) else INK if caratteri.punto("MEDICO", i - 18, j - 1) else SNOW)
    # a plate on the roof behind the lamps, read from both sides
    for hand in (1, -1):
        ends = ((-4, 16) if hand > 0 else (16, -4))[::-1]
        m.flat("body", "insegna_tetto", [(hand * 0.7, 35.0, ends[0]), (hand * 0.7, 35.0, ends[1]), (hand * 0.7, 31.0, ends[1]), (hand * 0.7, 31.0, ends[0])], sign, towards=(hand * 99, 33, 6))
    m.box("body", "insegna_piede", (-0.5, 30, -4), (1, 5, 20), lambda *_: (200, 204, 206), 0.0)
    persona(m, "driver", (-6.3, 10.9, -7.2), grips(wheel_at, 3.4, -30), shirt=UNIFORM, skin="#CFA078", hair="#4A3A2E")
    persona(m, "compagno", (6.4, 10.9, -7.2), ((8.4, 13.4, -13.4), (4.4, 13.4, -13.4)), elbows=0.15, skin="#E0B48E", hair="#6A6A6C", shirt="#2E8A6A")
    rim = lambda a, b: BLACK if math.hypot(a, b) < 0.9 and abs(math.remainder(math.atan2(b, a), math.pi / 3)) > 0.27 and 0.4 < math.hypot(a, b) < 0.74 else shade((168, 172, 176), 0.6 if math.hypot(a, b) > 0.92 else 1.0)  # noqa: E731
    for name, x, z in (("wheel_fl", -12.2, front), ("wheel_fr", 12.2, front), ("wheel_rl", -12.2, rear), ("wheel_rr", 12.2, rear)):
        road_wheel(m, name, (x, r, z), r, 4.4, drawn=rim, rim=0.66)
    return m
