"""
What comes for who is far from a hospital (phase 27 [OS-25, OS-26], [NC3-233]): the helicopter of the rescues, ten metres long, a sliding door on its right side, and the sea ambulance of the health service, thirteen metres. The number
and the words are true, and so is the name of the boat, that is written on its real one; the liveries are invented, no maker and no badge. See gen_mezzi. The front towards -z, sixteen units to the block, the ground (the sea) at 0.

What moves has bones of its own: rotore and rotore_coda spin, with the discs one sees when they do, portellone slides back. The bone cabina is what one sees sitting inside: the game draws it only for who is aboard, and the bone body for
everybody else (class ElisoccorsoRenderer).
"""
import math

import caratteri
from entita_bb import hexc, plain, shade
from gen_navi import GLASS
from mesh_bb import Mesh
from mezzi_118 import INK, LIME, SNOW, UNIFORM, acceso
from mezzi_acqua import scafo, specchio_poppa
from mezzi_aria import ROSSA, VERDE, elica, fusoliera, piano
from mezzi_comuni import BLACK, LAMP, PLASTIC, asta, casco, cuscino, lettera, persona, right, sbarra, tornio

DARK, STEEL, GREY = (52, 55, 60), (158, 164, 170), (196, 200, 202)
CABINA = [(-52, 21.6, 1.2, 1.2, 1.2), (-50.2, 22.0, 6.4, 6.8, 6.2), (-45, 24.0, 11.0, 12.0, 10.4), (-36, 25.8, 13.8, 16.4, 13.2), (-20, 27.2, 15.2, 18.4, 14.6), (3, 27.6, 15.2, 18.8, 15.0), (16, 28.8, 13.6, 17.2, 13.6), (27, 31.0, 9.8, 13.0, 10.4),
          (40, 34.4, 5.8, 6.8, 6.2), (70, 36.4, 4.2, 4.8, 4.6), (108, 38.2, 2.9, 3.5, 3.3)]
PORTA = (-16.5, 3.5)


# the two of them that fly: the skin, the strips beside the band, what is written on the band and on the engines. The second is that of the foresters (phase 29 [AR-44]), invented like the first
VESTI = ((SNOW, LIME, "ELISOCCORSO", 40, "118", 6.6), ((226, 222, 204), (206, 164, 66), "FORESTALE", 36, "1515", 9.2))


def cavo(band, hand, z, y, k=0):
    """The drawing of the outside: white, the orange band that climbs to the tail between two strips that shine, the glass, the doors, the words."""
    skin, strip, name, at, number, high = VESTI[k]
    if z < -34 and y > 25.5 - (z + 52) * 0.12:
        return (34, 46, 52) if abs(z + 34.4) < 0.5 or y < 26.4 - (z + 52) * 0.12 else shade(GLASS, 1.32 if (z - y) % 9 < 1.8 else 1.0)
    for a, b in ((-32.4, -20.4), (PORTA[0] + 2.2, PORTA[1] - 2.2)):
        if a < z < b and 27.5 < y < 39.4:
            return (34, 46, 52) if z - a < 0.7 or b - z < 0.7 or y > 38.7 or y < 28.2 else shade(GLASS, 1.35 if (z + y) % 9 < 1.8 else 1.0)
    for a, b in ((-33.6, -19.0), PORTA):
        if 14.6 < y < 41.4 and (abs(z - a) < 0.35 or abs(z - b) < 0.35):
            return shade(skin, 0.72)
    climb = min(64, max(0, z - 6)) * 0.2
    low = 19.4 + climb
    if low - 0.9 < y < low + 6.1:
        if y < low or y > low + 5.2:
            return strip if int(z * 1.3) % 6 else shade(strip, 0.84)
        if lettera(name, z, y - climb, at, 23.9, hand, 1.55):
            return skin
        return band
    if lettera(number, z, y, high, 41.6, hand, 0.92):
        return band
    if y < 15.4:
        return shade(skin, 0.8)
    return shade(skin, 0.97 + 0.0016 * y)


def elisoccorso(colour, k):
    """The helicopter of the rescues: a round cabin with great windows, the engines on its back, the thin tail with its fin; white and orange. The second livery is the green one of the foresters."""
    m = Mesh(2721, 1024, 1024, 0.012)
    band, snow, lime = hexc(colour), VESTI[k][0], VESTI[k][1]
    white = m.swatch(snow)
    m.bone("body", (0, 0, 0))
    fusoliera(m, "body", CABINA, lambda hand, z, y: cavo(band, hand, z, y, k), 14, caps=(None, white))
    top = [(-19, 42.6, 6.2, 3.6, 2), (-13, 46.8, 9.2, 6.8, 4), (8, 48.2, 9.6, 7.8, 6), (24, 45.4, 7.4, 6.2, 6), (36, 40.2, 3.9, 3.2, 4)]
    fusoliera(m, "body", top, lambda hand, z, y: BLACK if z < -14.4 else band if 46.6 < y < 49.6 else shade(snow, 0.84 if (z + 19) % 15 < 0.6 else 1.0), 12, group="motore", caps=(m.swatch(BLACK), None))
    pipe, tube, steel = m.swatch((96, 92, 90)), m.swatch(DARK), m.swatch(STEEL)
    for s in (1, -1):
        tornio(m, "body", "scarico", (s * 6.0, 48.4, 21), (s * 0.4, 0.2, 1), [(0, 2.4), (8.2, 2.8)], 9, pipe, (None, m.where.setdefault("nero", m.swatch((26, 28, 30)))))
        asta(m, "body", "pattino", [(s * 18.4, 5.0, -46), (s * 18.4, 1.6, -39), (s * 18.4, 1.0, 26)], 1.1, tube, 7)
        for z in (-24, 10):
            asta(m, "body", "traversa", [(s * 18.4, 1.4, z), (s * 16.4, 9.6, z), (s * 9.4, 14.6, z), (0, 15.0, z)], 1.0, tube, 6, False)
        piano(m, "body", "piano_coda", (s * 2.8, 38.4, 84), (s * 19.4, 38.8, 87), (12, 9), (1.7, 1.0), m.where.setdefault("piano", m.region(16, 8, lambda i, j: band if i > 10 else snow)))
        # the step on the skid, where one gets on
        m.box("body", "pedana_%d" % s, (17.2 if s > 0 else -21.2, 2.0, PORTA[0]), (4, 1, 20), plain((74, 78, 84)))
    piano(m, "body", "deriva", (0, 38.4, 102), (0, 65.6, 113), (19, 11.4), (2.4, 1.4), m.region(20, 12, lambda i, j: band if 6 < i < 13 else lime if i in (5, 6, 13, 14) else snow))
    piano(m, "body", "deriva", (0, 36.4, 103), (0, 20.4, 108), (14, 8), (2.2, 1.2), white)
    asta(m, "body", "albero", [(0, 54, -1), (0, 63, -1)], 1.8, steel, 8)
    m.box("body", "luce_rossa", (-1.5, 55.0, 10), (3, 2, 3), lambda *_: ROSSA), m.box("body", "faro", (-3, 11.4, -32), (6, 3, 4), lambda *_: LAMP)
    for s, c in ((1, VERDE), (-1, ROSSA)):
        m.box("body", "luce_%d" % s, (s * 19.6 - 1, 38.0, 86), (2, 2, 2), lambda *_, c=c: c)
    # the winch over the door, the hook
    sbarra(m, "body", "verricello", (9.4, 45.4, -6), (20.0, 46.2, -6), 3.0, 3.0, steel), tornio(m, "body", "verricello_tamburo", (20.0, 46.0, -8.4), (0, 0, 1), [(0, 2.4), (4.8, 2.4)], 10, m.swatch(shade(band, 0.95)), (steel, steel))
    asta(m, "body", "gancio", [(20.0, 44.0, -6), (20.0, 38.4, -6)], 0.35, tube, 5, False), m.box("body", "gancio_fine", (19.2, 36.6, -6.8), (2, 2, 2), plain(DARK))
    # who flies it, seen through the glass of the nose
    # -- the door on the right: a piece of the same skin, a hair outside it
    m.bone("portellone", (0, 0, 0), "body")
    skin = m.region(42, 56, lambda i, j: cavo(band, 1, PORTA[0] + (i + 0.5) / 2.1, 42.0 - (j + 0.5) / 2.0, k) if not (2 < i < 7 and 30 < j < 34) else DARK)
    rows = []
    for z in PORTA:
        rows.append([right((15.75 * math.sin(t), 27.5 + (19.0 if math.cos(t) > 0 else 15.2) * math.cos(t), z)) for t in (math.pi * q / 16 for q in range(4, 14))])
    m.grid("portellone", "portellone", rows, lambda p, r, c: skin.at((p[2] - PORTA[0]) / (PORTA[1] - PORTA[0]), (42.0 - p[1]) / 28.0), inside=(0, 27, -6))
    # -- the inside, for who is aboard
    m.bone("cabina", (0, 0, 0), "body")
    floor, quilt = plain((74, 78, 86)), lambda side, i, j, w, h: shade((206, 210, 212), 0.86 if (i + j) % 6 == 0 or (i - j) % 6 == 0 else 1.0)
    m.box("cabina", "pavimento", (-13, 12.4, -44), (26, 1, 65), floor), m.box("cabina", "cielo", (-12, 44, -30), (24, 1, 51), quilt), m.box("cabina", "plafoniera", (-2, 43.4, -14), (4, 1, 20), lambda *_: LAMP)
    m.box("cabina", "fondo", (-13, 13, 20), (26, 31, 1), quilt)
    m.box("cabina", "fianco", (-14, 13, -20), (1, 10, 40), quilt), m.box("cabina", "fianco_dietro", (13, 13, 4), (1, 10, 16), quilt)
    for n, (x, z) in enumerate(((-14, -20), (-14, -1), (-14, 19), (13, -18), (13, 4), (13, 19))):
        m.box("cabina", "montante_%d" % n, (x, 23, z), (1, 21, 1), plain(DARK))
    for n, (x, z) in enumerate(((-14, -20), (13, 4))):
        m.box("cabina", "corrimano_%d" % n, (x, 40, z), (1, 1, 39 if x < 0 else 16), plain((232, 180, 40)))
    # what hangs on the wall behind: two rucksacks, a net
    m.box("cabina", "zaino_rosso", (-10, 24, 16), (8, 11, 4), plain("#C8362E")), m.box("cabina", "zaino_blu", (0, 24, 16), (8, 11, 4), plain("#2E6FB4")), m.box("cabina", "monitor", (-12, 32, 13), (6, 6, 3), lambda side, i, j, w, h: (60, 220, 130, 254) if side == "front" and (i + j * 2) % 5 == 0 and 0 < j < 5 else (24, 28, 32))
    # the panel in front, the two who fly
    m.box("cabina", "cruscotto", (-12, 17, -46), (24, 8, 5), lambda side, i, j, w, h: ((90, 200, 230, 254) if (i // 5) % 2 == 0 else (240, 180, 70, 254)) if side == "back" and 1 < j < 6 and i % 5 not in (0, 4) else (38, 40, 45))
    m.box("cabina", "console", (-3, 13, -42), (6, 6, 14), plain((48, 51, 56)))
    for s in (1, -1):
        asta(m, "cabina", "muso", [(s * 6.0, 27, -50), (s * 9.6, 37, -42), (s * 9.0, 44, -30)], 0.7, tube, 5, False)
    asta(m, "cabina", "muso", [(0, 27, -51), (0, 38, -44), (0, 44.4, -30)], 0.7, tube, 5, False)
    fabric, side = m.region(12, 12, lambda i, j: shade((54, 60, 74), 0.8 if i in (0, 11) else 1.0)), m.swatch((40, 41, 45))
    for n, (x, z, back) in enumerate(((-7.6, -26, False), (7.6, -26, False), (7.6, 13.5, False))):
        cuscino(m, "cabina", "sedile_%d" % n, x, 5.6, 13.4, 19.6, z - 6, z + 3, fabric, side), cuscino(m, "cabina", "schienale_%d" % n, x, 5.4, 19.4, 33.0, z + 2, z + 4, fabric, side, 0.8)
    for name, x, z, skin_, hair, sh in (("pilota", -7.6, -27.6, "#CFA078", "#3A2A20", "#2C3E5C"), ("tecnico", 7.6, -27.6, "#B88660", "#241C18", "#2C3E5C"), ("infermiera", 7.6, 11.6, "#E0B48E", "#6A4A30", UNIFORM)):
        persona(m, name, (x, 19.8, z), ((x + 2.2, 24.0, z - 8.6), (x - 2.2, 24.0, z - 8.6)), ((x + 2.2, 13.4, z - 9.6), (x - 2.2, 13.4, z - 9.6)), parent="cabina", shins=(6.6, 6.2), elbows=0.2, skin=skin_, hair=hair, shirt=sh, trousers=(228, 98, 32) if name == "infermiera" else (44, 62, 92))
        casco(m, name, (x, 31.8, z), "#F2F2EE", True, 4.0, peak=False)
    # -- the rotors
    m.bone("rotore", (0, 64, -1), "body")
    elica(m, "rotore", (0, 64.6, -1), 88, (0, 1, 0), 4, (58, 60, 64), (236, 190, 50), 0.07, 0.1, 30)
    tornio(m, "rotore", "mozzo", (0, 61.6, -1), (0, 1, 0), [(0, 3.0), (1.4, 5.2), (4.0, 4.8), (5.6, 2.2)], 10, steel, (None, steel))
    m.bone("rotore_coda", (3.6, 51.6, 110), "body")
    elica(m, "rotore_coda", (4.0, 51.6, 110), 13, (1, 0, 0), 4, (58, 60, 64), (236, 190, 50), 0.22, 0.1, 40)
    asta(m, "rotore_coda", "mozzo_coda", [(0, 51.6, 110), (4.4, 51.6, 110)], 1.2, tube, 6)
    return m


def idroambulanza(colour, k):
    """The sea ambulance: a white hull with an orange band and a deep bow, the wheelhouse in front and behind it the room of the patient, the mast with its radar and the blue lamps, the open deck behind where the stretcher comes aboard."""
    m = Mesh(2722, 1024, 1024, 0.012)
    band, name = hexc(colour), "SANTA LUCIA"
    m.bone("body", (0, 0, 0))
    zs = (-104, -96, -84, -66, -40, 0, 60, 102)
    keel = lambda z: -9.0 + 19.0 * max(0, (-z - 62) / 42) ** 2.0  # noqa: E731
    rail = lambda z: 17.0 + 9.0 * max(0, (-z - 20) / 84) ** 1.5  # noqa: E731
    half = lambda z, y: 27.0 * (1 - max(0, (-z - 26) / 80) ** 2.5) * min(1, max(0, (y - keel(z)) / (6 - keel(z) if keel(z) < 5 else 1))) ** 0.55 if z > -103 else 0.3  # noqa: E731

    def hull(hand, z, y):
        if y < 0:
            return shade((44, 58, 84), 0.96)
        if y < 1.4:
            return SNOW
        if lettera(name, z, y, -88, 17.2, hand, 1.3):
            return INK
        if 5.0 < y < 11.6 and z > -52:
            if y < 5.9 or y > 10.7:
                return LIME if int(z * 1.3) % 6 else shade(LIME, 0.84)
            return SNOW if lettera("EMERGENZA SANITARIA", z, y, 6, 10.2, hand, 1.7) else band
        return shade(SNOW, 0.94 + 0.003 * y)
    scafo(m, "body", zs, half, keel, rail, hull, (0, 0.2, 0.45, 0.7, 0.86, 1), d=1.5)
    specchio_poppa(m, "body", "poppa", 102, lambda y: half(102, y), -9.0, 17.0, m.region(54, 26, lambda i, j: SNOW if j > 3 else band), 6)
    planks = m.region(54, 208, lambda i, j: shade((188, 184, 172), 0.86 if i % 6 == 0 else 1.0))
    deck = [(z, half(z, rail(z)) - 0.6) for z in zs]
    for (a, wa), (b, wb) in zip(deck, deck[1:]):
        y0, y1 = rail(a) - 3, rail(b) - 3
        m.quad("body", "ponte", [(wa, y0, a), (-wa, y0, a), (-wb, y1, b), (wb, y1, b)], [planks.at(0.5 - wa / 54, (a + 104) / 206), planks.at(0.5 + wa / 54, (a + 104) / 206), planks.at(0.5 + wb / 54, (b + 104) / 206), planks.at(0.5 - wb / 54, (b + 104) / 206)], towards=(0, 999, (a + b) / 2))
    rubber = m.swatch(PLASTIC)
    for s in (1, -1):
        asta(m, "body", "parabordo", [(s * (half(z, rail(z)) + 0.4), rail(z) - 0.6, z) for z in (-102, -96, -84, -66, -40, 0, 60, 102)], 1.5, rubber, 7)

    def wall(side, i, j, w, h):
        """The walls of the house on the deck: glass above, the words, the door."""
        if side in ("up", "down"):
            return shade(SNOW, 0.98)
        long_ = side in ("left", "right")
        if 4 <= j <= 11 and 3 < i % 20 and i < w - 4:
            return shade(GLASS, 1.35 if (i + j) % 9 < 2 else 1.0)
        if long_ and j in (16, 17):
            return band
        if long_ and caratteri.punto("AMBULANZA", (w - 1 - i if side == "left" else i) - 18, j - 19):
            return band
        return shade(SNOW, 0.95 if j > h - 3 else 1.0)
    m.box("body", "cabina", (-19, 14, -44), (38, 30, 92), wall)
    m.box("body", "tetto", (-21, 44, -50), (42, 2, 102), plain(GREY))
    glass = m.region(38, 14, lambda i, j: DARK if i in (0, 12, 13, 25, 26, 37) or j in (0, 13) else shade(GLASS, 1.35 if (i + j) % 9 < 2 else 1.0))
    m.quad("body", "parabrezza", [(-18.6, 43.6, -44.4), (18.6, 43.6, -44.4), (17.6, 28, -58), (-17.6, 28, -58)], [glass.at(0, 0), glass.at(1, 0), glass.at(1, 1), glass.at(0, 1)], towards=(0, 40, -999))
    m.box("body", "muso", (-18, 18, -58), (36, 10, 14), plain(SNOW))
    cheek = m.swatch(SNOW)
    for s in (1, -1):
        m.quad("body", "guancia", [(s * 18.4, 43.6, -44.2), (s * 18.0, 28, -58), (s * 18.0, 28, -44.2), (s * 18.2, 36, -44.2)], [cheek.middle()] * 4, towards=(s * 999, 30, -50))
    # the mast, the radar, the lamps, the floodlight
    steel, dark = m.swatch(STEEL), m.swatch(DARK)
    asta(m, "body", "albero", [(0, 46, 10), (0, 72, 14)], [1.6, 0.9], steel, 7), sbarra(m, "body", "crocetta", (-9, 62, 12.6), (9, 62, 12.6), 1.2, 1.2, steel), m.box("body", "radar", (-8, 52, 4), (16, 2, 4), plain(SNOW)), m.box("body", "radar_piede", (-2, 46, 4), (4, 6, 4), plain(GREY))
    for name_, x in (("lampo_destro", 8), ("lampo_sinistro", -16)):
        m.bone(name_, (x + 4, 47, -40), "body")
        m.box(name_, name_ + "_acceso", (x, 46, -43), (8, 4, 5), acceso)
    m.box("body", "luce_verde", (20, 46, -30), (2, 2, 3), lambda *_: VERDE), m.box("body", "luce_rossa", (-22, 46, -30), (2, 2, 3), lambda *_: ROSSA), m.box("body", "luce_testa", (-1, 72, 13), (2, 2, 2), lambda *_: LAMP), m.box("body", "faro", (-3, 46, -50), (6, 4, 4), lambda *_: LAMP)
    # the rail of the bow and of the deck behind, open on the right where the stretcher comes aboard; the life ring
    for s in (1, -1):
        asta(m, "body", "ringhiera", [(s * (half(z, rail(z)) - 1.6), rail(z) + 10, z) for z in (-94, -84, -70, -56)], 0.6, steel, 5, False)
        for z in (-94, -84, -70, -56):
            asta(m, "body", "ringhiera", [(s * (half(z, rail(z)) - 1.6), rail(z) - 2, z), (s * (half(z, rail(z)) - 1.6), rail(z) + 10, z)], 0.5, steel, 4, False)
        last = 100 if s < 0 else 62
        asta(m, "body", "ringhiera", [(s * 25, 27, 50), (s * 25, 27, last)], 0.6, steel, 5, False)
        for z in range(52, last + 1, 12):
            asta(m, "body", "ringhiera", [(s * 25, 14, z), (s * 25, 27, z)], 0.5, steel, 4, False)
    m.disc("body", "salvagente", ((-19.4, 24, 30), (0, 6, 0), (0, 0, 6)), 14, m.region(20, 20, lambda i, j: (hexc("#E4621F") if (math.atan2(j - 9.5, i - 9.5) * 4 / math.pi) % 2 < 1.4 else SNOW) if 5 < math.hypot(i - 9.5, j - 9.5) < 9.8 else None, 0), (-999, 24, 30))
    m.box("body", "porta_dietro", (-8, 14, 48), (16, 26, 1), lambda side, i, j, w, h: shade(GLASS, 1.2) if 3 < j < 12 and 2 < i < 13 else shade(SNOW, 0.86 if i in (0, 7, 8, 15) else 1.0))
    for s in (1, -1):  # the two engines at the stern, under their covers
        m.box("body", "cofano_%d" % s, (4 if s > 0 else -20, 14, 78), (16, 8, 20), plain(GREY))
    # who steers
    persona(m, "timoniere", (7, 24, -36), ((9.4, 31, -45), (5.0, 31, -45)), parent="body", elbows=0.2, skin="#B88660", hair="#8A8A8C", shirt="#23365C")
    return m
