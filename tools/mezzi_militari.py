"""
The lorry with a canvas top and the closed pick-up of who comes to help (phase 28 [FA-31, FA-33, FA-41, NC3-234]): the olive ones of the regiment, the blue and white ones of the Protezione civile. Invented as all the others: no make, no
model, no code, no emblem; of the real ones they have only what every lorry with a canvas top has. See gen_mezzi.
"""
import math

from entita_bb import hexc, shade
from mesh_bb import Mesh
from mezzi_comuni import AMBER, BLACK, PLASTIC, STEEL, asta, carena, lettera, sbarra, tornio
from mezzi_pesanti import CREWS, cassone, grande
from mezzi_piccoli import fuoristrada

OLIVE, OLIVE_DARK, HELP_BLUE, HELP_WHITE, YELLOW = "#5E6546", "#535A3E", "#2B5C9C", "#E6E8E6", (244, 206, 48)
# the paint of the body and that of the canvas, by livery: two of the regiment, that of the Protezione civile, that of the volunteers
LIVREE = ((OLIVE, "#666C4B"), (OLIVE_DARK, "#5C6243"), (HELP_WHITE, HELP_BLUE), ("#D9DBD6", "#D98A2B"))


def telone(c, k, z0, z1, y0, y1, words, hoops):
    """The canvas over its hoops: seen from the side it is lighter where a hoop lifts it and darker between two; the rope along its edge, the straps; on those who come to help their name, on the others nothing."""
    def paint(z, y, hand):
        step = (z1 - z0) / hoops
        near = abs((z - z0) % step - (0 if (z - z0) % step < step / 2 else step))
        if y < y0 + 1.2:
            return (206, 200, 178) if int(z) % 3 else shade(c, 0.6)
        if words and lettera(words, z, y, z0 + 5.0, y1 - 9.0, hand, 1.55):
            return YELLOW if k == 2 else (250, 250, 246)
        if words and y0 + 5.0 < y < y0 + 7.4:
            return YELLOW if k == 2 else shade(c, 0.8)
        if near < 0.5:
            return shade(c, 1.16)
        return shade(c, 1.02 - 0.10 * math.sin(math.pi * min(1, near / (step / 2))) + 0.004 * (y - y0))
    return paint


def camion_telonato(colour, k):
    """Seven metres and a half on two axles that carry it over a field: the high cab, the sides of boards, the canvas on five hoops, the benches one sees from behind with the flap rolled up."""
    m = Mesh(2851, 512, 512, 0.01)
    c, canvas = (hexc(v) for v in LIVREE[k])
    m.bone("body", (0, 0, 0))
    lorry = grande(m, c, 58, None, c, sill=34, eaves=54, axles=(-48, 33), front=-62, wall=-35, half=19.2)
    z0, z1, h, deck, edge, top = -31.5, 57.4, 19.2, 19.4, 30.0, 61.5
    boards = lambda hand, z, y: shade(c, 0.66) if (z - z0) % 22 < 0.7 or y > edge - 0.6 or abs(y - 24.6) < 0.35 else (shade(PLASTIC, 1.2) if (z - z0) % 22 > 20.6 and 22 < y < 27 else shade(c, 0.98))  # noqa: E731
    cassone(m, z0, z1, deck, edge, h, boards, lambda x, y: shade(c, 0.66) if abs(abs(x) - 9) < 0.35 or y > edge - 0.6 or abs(y - 24.6) < 0.35 else shade(c, 0.94), shade(c, 0.8), shade(c, 0.62))
    # -- the canvas: at each hoop as wide as it can be, between two a little less
    hoops = 5
    outline = lambda f, d: [(h + 0.3, edge - 1.4), ((h + 0.3) * f, 46.0), ((h - 1.8) * f, 54.6 - d), ((h - 6.8) * f, 59.4 - d), ((h - 13) * f, top - 0.6 - d), (0, top - d)]  # noqa: E731
    sections = []
    for n in range(hoops):
        a, b = z0 + (z1 - z0) * n / hoops, z0 + (z1 - z0) * (n + 1) / hoops
        sections += [(a, outline(1.0, 0)), ((a + b) / 2, outline(0.965, 1.0))]
    sections.append((z1, outline(1.0, 0)))
    words = {2: "PROTEZIONE CIVILE", 3: "VOLONTARI"}.get(k)
    side = telone(canvas, k, z0, z1, edge - 1.4, top, words, hoops)
    d = 2
    both = [m.region(math.ceil((z1 - z0) * d), math.ceil((top - edge + 1.4) * d), lambda i, j, hand=hand: side(z0 + (i + 0.5) / d, top - (j + 0.5) / d, hand)) for hand in (1, -1)]
    dark = m.swatch(shade(canvas, 0.8))
    # what one sees behind: the dark inside with its two benches, the flap rolled up over it, the net of straps
    width = h * 2 + 0.6

    def behind(i, j):
        x, y = (i + 0.5) / d - width / 2, top - (j + 0.5) / d
        if y > 53.4 - 0.012 * x * x:
            return shade(canvas, 0.98)
        if y > 50.0 - 0.012 * x * x:
            return shade(canvas, 1.14 if y > 51.6 - 0.012 * x * x else 0.7)
        if abs(x) > 16.6:
            return shade(canvas, 0.9)
        if abs(abs(x) - 5.6) < 0.5 and y < 51:
            return shade(canvas, 1.05)
        if 8.6 < abs(x) < 16.4 and 33.4 < y < 35.2:
            return (150, 116, 74)
        if 14.6 < abs(x) < 16.4 and 38 < y < 44:
            return (128, 98, 62)
        return shade((44, 46, 38), 0.8 + 0.012 * (y - 30))
    rear, ahead = m.region(math.ceil(width * d), math.ceil((top - edge + 1.4) * d), behind), m.swatch(shade(canvas, 0.86))
    from mezzi_comuni import left, right
    for turn, region in ((right, both[0]), (left, both[1])):
        rows = [[turn((x, y, z)) for x, y in half] for z, half in sections]
        for r in range(len(rows) - 1):
            m.grid("body", "telone", rows[r:r + 2], lambda p, *_, region=region: region.at((p[2] - z0) / (z1 - z0), (top - p[1]) / (top - edge + 1.4)), inside=(0, 44, (sections[r][0] + sections[r + 1][0]) / 2))
        for (z, half), cap, way in ((sections[0], ahead, -1), (sections[-1], rear, 1)):
            at = lambda p: cap.middle() if cap.w <= 4 else cap.at(0.5 + p[0] / width, (top - p[1]) / (top - edge + 1.4))  # noqa: E731
            for a, b in zip(half, half[1:]):
                four = [turn((a[0], a[1], z)), turn((b[0], b[1], z)), (0, b[1], z), (0, a[1], z)]
                m.quad("body", "telone", four, [at(p) for p in four], towards=(0, 44, z + 400 * way))
    for n in range(hoops * 2 + 1):  # the straps down to the hooks of the boards
        z = z0 + 2 + (z1 - z0 - 4) * n / (hoops * 2)
        for s in (1, -1):
            sbarra(m, "body", "cinghia", (s * (h + 0.5), edge + 1.6, z), (s * (h + 0.45), edge - 4.2, z), 0.5, 0.9, dark, False, (0, 0, 1))
    # -- under it, behind it
    lorry.telaio(-37, 57, deck, -20, (-6, 22))
    lorry.parafanghi(m.swatch(shade(c, 0.86)))
    lorry.coda(57.6, 15.0, chevrons=k > 1)
    black, steel = m.swatch(BLACK), m.swatch(STEEL)
    # -- on the cab: the rack with the spare wheel behind it, the intake of the air, the lamp that turns on those who come to help
    tyre = m.region(28, 10, lambda i, j: shade((38, 39, 42), 0.8 if i % 3 == 0 else 1.1))
    disc = m.region(26, 26, lambda i, j: (34, 35, 38) if math.hypot(i - 12.5, j - 12.5) > 8 else shade(c, 0.9 if math.hypot(i - 12.5, j - 12.5) > 3 else 0.5))
    tornio(m, "body", "scorta", (-6.4, 41.6, -35.4), (0, 0, 1), [(0, 7.2), (0.7, 8.4), (3.2, 8.4), (3.9, 7.2)], 14, tyre, (disc, disc))
    asta(m, "body", "presa_aria", [(17.6, 30, -34.0), (17.6, 57.6, -34.0), (17.6, 59.6, -35.4)], [1.3, 1.3, 1.7], black, 8)
    asta(m, "body", "scarico", [(-17.4, 20, -33.8), (-17.4, 56, -33.8), (-17.4, 58.2, -32.4)], [1.0, 1.0, 1.0], steel, 8)
    light = m.region(20, 5, lambda i, j: ((255, 206, 120, 254) if i % 5 == 1 and j < 3 else AMBER) if k > 1 else shade(c, 0.9), 0)
    tornio(m, "body", "lampeggiante", (0, 57.0, -48), (0, 1, 0), [(0, 1.8), (0.4, 2.4), (2.6, 2.0), (3.2, 0.8)], 10, light, (None, m.region(4, 4, lambda *_: AMBER if k > 1 else shade(c, 0.9), 0)))
    shirt = ("#6A7150", "#5E6547", "#E2CE3A", "#D9762B")[k]
    lorry.crew(shirt, **CREWS[k % 4])
    hub = shade(c, 0.86) if k < 2 else (196, 198, 200)
    from mezzi_comuni import road_wheel
    knobs = lambda i, j: (28, 28, 31) if (i % 4 == 0) != (j in (2, 3) and i % 4 == 2) else (46, 47, 50)  # noqa: E731
    for name, a, s in (("wheel_fl", -48, -1), ("wheel_fr", -48, 1), ("wheel_rl", 33, -1), ("wheel_rr", 33, 1)):
        road_wheel(m, name, (s * (h - 3.0), lorry.r, a), lorry.r, 6.6, hub=hub, sides=16, tread=knobs)
    m.porte = ((-52, -39), (12, 53), 19.2)
    return m


def fuoristrada_telonato(colour, k):
    """The pick-up with a canvas over its bed: two olive ones, that of the Protezione civile, that of the volunteers with the lamp on the roof."""
    c, canvas = LIVREE[k]
    m = fuoristrada(c, k, telo=(hexc(canvas), k))
    return m
