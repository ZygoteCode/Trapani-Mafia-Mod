"""
What the navy and the coast guard have in the game (phase 28 [FA-39, FA-40]), made of free faces: the survey ship «Zefira», that maps the bottom of the sea and that one can go aboard of; the launch of the coast guard; who is in trouble at sea.
All of them invented: no real ship, no pennant number, no arms aboard. See gen_mezzi.

The ship looks north (-z), the water is at 0, a unit is an eighth of a block (Nave.ZEFIRA.scale). Her decks are at whole blocks when she lies at the quay (forze/Bordo lays there what one walks on, from pianta_zefira()).
"""
import json
import math
import os

import caratteri
from blockbench_mcp import ROOT
from entita_bb import hexc, mix, shade
from gen_navi import GREEN, LAMP, RED
from mesh_bb import Mesh
from mezzi_acqua import camino, carena_nave, ponte, prua, salvagente, scafo, specchio_poppa
from mezzi_comuni import asta, cerchio, left, lettera, palla, right, sbarra, smooth, tornio, written

# the heights, in blocks over the quay (64) and in units over the water (62.89): the main deck, the raised one before, the one on top of the rooms
ACQUA = 62.89
MD, FD, UD, TOP = ((y - ACQUA) * 8 for y in (65, 66, 68, 70.8))
BOW, STERN = -216.0, 212.0
# the rooms: from where to where along the ship, half their width
HOUSE, BRIDGE = (-92, 76, 24.0), (-92, -36, 34.0)
WALLS = (-28, 20)
GREY, LIGHT, DECKG, NAVY, OCHRE = (150, 162, 170), (226, 230, 230), (92, 108, 112), (34, 58, 92), (214, 160, 66)
WHITE, DARK, STEEL, ORANGE = (240, 241, 238), (44, 50, 56), (186, 194, 198), (232, 104, 36)
PANE = (120, 160, 178, 96)


def pianta_zefira():
    """What one walks on and what one bumps into, in blocks: right of the middle, ahead of the middle, how high over the main deck. Written for the game beside the mesh."""
    b = lambda v: round(v / 8, 3)  # noqa: E731
    deck = prua((38.0, -84, -210), 0, 2.2)
    half = [[b(-z), b(max(0, deck(z) - 2.2))] for z in range(-208, 209, 8)]  # {ahead, half the width one can stand on}
    h0, h1, hw = HOUSE
    b0, b1, bw = BRIDGE
    floors = [
        {"da": b(-h0), "a": b(-208), "h": 0, "nota": "ponte di coperta"},
        {"da": b(-h0), "a": b(208), "h": 1, "nota": "castello"},
        {"da": b(-h1), "a": b(-h0), "r": [b(-hw), b(hw)], "h": 3, "nota": "ponte lance"},
        {"da": b(-b1), "a": b(-b0), "r": [b(-bw), b(bw)], "h": 3, "nota": "plancia"}]
    walls = []

    def wall(r0, a0, r1, a1, h, up, gaps=()):
        walls.append({"r": [b(r0), b(r1)], "a": [b(-a1), b(-a0)], "h": h, "alto": up, **({"porte": [[b(p), b(q)] for p, q in gaps]} if gaps else {})})
    for s in (-1, 1):  # the sides of the rooms, with their doors
        wall(s * hw, h0, s * hw, h1, 0, 3, [(-(-74), -(-86))] if s < 0 else [])
    for z in (h0, h1, *WALLS):
        wall(-hw, z, hw, z, 0, 3, [] if z == h0 else [(-6, 6)])
    for s in (-1, 1):
        wall(s * bw, b0, s * bw, b1, 3, 3)
    wall(-bw, b0, bw, b0, 3, 3), wall(-bw, b1, bw, b1, 3, 3, [(-16, -4)])
    things = []

    def thing(r0, z0, r1, z1, h, up):
        things.append({"r": [b(r0), b(r1)], "a": [b(-z1), b(-z0)], "h": h, "alto": up})
    for box in COSE:
        thing(*box)
    steps = [{"r": [1.0, 3.0], "da": b(-124), "a": b(-76), "h0": 0, "h1": 3}, {"r": [-4.6, -3.1], "da": b(76), "a": b(92), "h0": 0, "h1": 1}, {"r": [3.1, 4.6], "da": b(76), "a": b(92), "h0": 0, "h1": 1}]
    return {"mezza": half, "ponti": floors, "muri": walls, "cose": things, "scale": steps, "passerella": {"a": b(-104), "largo": 1.7, "r": [-8.3, -4.7], "h": [-1, 0]}}


# what stands on the decks and in the rooms: right 0, along 0, right 1, along 1, on which height, how high (in blocks)
COSE = [(-10, -72, 10, -48, 0, 1), (-22, -90, 22, -84, 0, 1),  # the table with the chart, the desk under the screens
        (-20, -20, -8, 12, 0, 1), (8, -20, 20, 12, 0, 1),  # the two tables of the mess
        (-22, 28, -14, 68, 0, 1), (14, 28, 22, 68, 0, 1),  # stove and sink
        (-10, 16, 10, 46, 3, 3),  # the funnel
        (-24, 42, -8, 72, 3, 1.5),  # the boat on its cradle
        (-28, -88, 28, -78, 3, 1), (12, -52, 30, -40, 3, 1),  # the console, the chart table of the bridge
        (-8, -168, 8, -146, 1, 1), (12, -108, 22, -100, 1, 1),  # windlass, the bell
        (-34, 140, -14, 178, 0, 1.5), (14, 150, 30, 166, 0, 1.5),  # the little yellow boat, the bottles
        (-36, 190, -28, 200, 0, 3), (28, 190, 36, 200, 0, 3)]  # the feet of the frame


def scrivi_pianta():
    out = os.path.join(ROOT, "src", "features", "forze", "main", "resources", "data", "trapani_mafia", "forze", "zefira.json")
    text = json.dumps(pianta_zefira(), ensure_ascii=False, separators=(", ", ": "))
    text = text.replace('], "', '],\n  "').replace('}, {', '},\n    {')
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write('{"_": "Dove si cammina sulla nave Zefira, inventata: scritto da tools/mezzi_marina.py insieme alla maglia, in blocchi dal centro della nave (destra, avanti, altezza sul ponte)",\n ' + text[1:] + "\n")


def zefira(colour, k):
    m = Mesh(2691, 1024, 1024, 0.01)
    m.bone("scafo", (0, 0, 0))
    m.bone("tuga", (0, 0, 0), "scafo")
    deck, water = prua((40.0, -84, -215), 0, 2.2), prua((37.5, -76, -203), 0, 1.8)
    keel = lambda z: -20.0 if -176 <= z <= 150 else -20 + 20 * ((-176 - z) / 27) ** 1.6 if -203 < z < -176 else 26 * (-203 - z) / 13 if z <= -203 else -20 + 9 * ((z - 150) / 62) ** 1.4  # noqa: E731
    rail = lambda z: MD + 1.0 + (FD + 8.6 - MD - 1.0) * smooth((-90 - z) / 16) + 5.0 * smooth((-150 - z) / 62)  # noqa: E731
    half = carena_nave(deck, water, keel, rail, -20, 1.5)
    zs = [-215.6, -212, -207, -200, -190, -176, -158, -138, -118, -106, -98, -90, -60, -20, 30, 80, 130, 172, 194, STERN]

    def side(hand, z, y):
        if y < -1.4:
            return shade((112, 44, 40), 0.95 if int(y) % 4 == 0 else 1.0)
        if y < 1.6:
            return (38, 42, 48)
        c = LIGHT if y > FD + 0.6 and z < -104 else GREY
        if hand and lettera("ZEFIRA", z, y, -172 if hand < 0 else -188, 21, hand, 0.55):
            return NAVY
        if hand and -178 < z < -174.4 and 13 < y < 17:
            return (30, 34, 40)
        if y > MD - 1.2 and y < MD + 0.2 and z > -90:
            return shade(c, 0.8)
        return shade(c, 0.93 if z % 24 < 0.5 or abs(y - 9) < 0.3 else 1.0)
    scafo(m, "scafo", zs, half, keel, rail, side, (0, 0.12, 0.3, 0.42, 0.55, 0.7, 0.85, 1), d=1.6)
    back = m.region(100, 60, lambda i, j: NAVY if lettera("ZEFIRA", (i - 50) / 1.25, 17 - j * 37 / 60, -22, 12, -1, 0.9) else NAVY if lettera("TRAPANI", (i - 50) / 1.25, 17 - j * 37 / 60, -14, 4, -1, 1.5) else side(0, 60, 17 - j * 37 / 60))
    specchio_poppa(m, "scafo", "poppa", STERN, lambda y: half(STERN, y), keel(STERN), rail(STERN), back)
    green = m.region(80, 128, lambda i, j: shade(DECKG, 0.94 if (i + j) % 9 == 0 else 1.0))
    fore, aft = [z for z in zs if z <= -98] + [-92], [-92, *[z for z in zs if z >= -60]]
    ponte(m, "scafo", "castello", fore, lambda z: max(0, half(z, FD) - 0.4), lambda z: FD, green)
    ponte(m, "scafo", "coperta", aft, lambda z: max(1, half(z, MD) - 0.2), lambda z: MD, green)
    grey, light, white, dark, steel, navy = (m.swatch(c) for c in (GREY, LIGHT, WHITE, DARK, STEEL, NAVY))
    for turn in (right, left):  # the bulwark of the bow, from within
        m.grid("scafo", "murata", [[turn((max(0, deck(z) - 0.8), rail(z), z)) for z in fore], [turn((max(0, half(z, FD) - 0.5), FD, z)) for z in fore]], lambda *_: light.middle(), towards=(0, FD + 4, -110))
        m.grid("scafo", "capo_banda", [[turn((max(0, deck(z) + 0.4), rail(z), z)) for z in fore], [turn((max(0, deck(z) - 0.9), rail(z), z)) for z in fore]], lambda *_: grey.middle(), towards=(0, 999, -140))
    m.quad("scafo", "gradino", [(38, FD, -92), (-38, FD, -92), (-38, MD, -92), (38, MD, -92)], [light.middle()] * 4, towards=(0, FD, 99))
    for s in (1, -1):  # two steps up to the bow, on each side
        for q in range(2):
            m.box("scafo", "scalino_%d_%d" % (s, q), (s * 30.8 - 6, MD, -92 + 8 * q), (12, 8 - 4 * q, 8), lambda side_, i, j, w, h: shade(DECKG, 1.12) if side_ == "up" else shade(GREY, 0.9))
    rooms(m, white, light, dark, steel, navy)
    bridge(m, white, dark, steel, navy)
    outside(m, half, rail, white, grey, light, dark, steel, navy)
    gangway(m, white, dark, steel)
    flags(m)
    scrivi_pianta()
    return m


def parete(m, bone, group, a, b, y0, y1, thick, out, inn, holes, d=2, rim=None):
    """A wall from a to b (x, z), seen from its two sides: out(u, y) and inn(u, y) its colours, u along it from a; holes (u0, u1, y0, y1) are doors and windows. The outside is on the left of who goes from a to b."""
    long_ = math.hypot(b[0] - a[0], b[1] - a[1])
    ux, uz = (b[0] - a[0]) / long_, (b[1] - a[1]) / long_
    nx, nz = uz, -ux
    w, h = max(1, round(long_ * d)), max(1, round((y1 - y0) * d))
    hole = lambda u, y: any(p < u < q and r < y < s for p, q, r, s in holes)  # noqa: E731
    frame = lambda u, y: any(p - 1 < u < q + 1 and r - (1 if r > y0 + 1 else 0) < y < s + 1 for p, q, r, s in holes)  # noqa: E731
    for face, paint in ((0, out), (thick, inn)):
        region = m.region(w, h, lambda i, j, paint=paint: None if hole((i + 0.5) / d, y1 - (j + 0.5) / d) else (rim or shade(STEEL, 0.9)) if frame((i + 0.5) / d, y1 - (j + 0.5) / d) else paint((i + 0.5) / d, y1 - (j + 0.5) / d))
        ox, oz = -nx * face, -nz * face
        way = 1 if face == 0 else -1
        mid = ((a[0] + b[0]) / 2 + ox + nx * way * 99, (y0 + y1) / 2, (a[1] + b[1]) / 2 + oz + nz * way * 99)
        m.quad(bone, group, [(a[0] + ox, y1, a[1] + oz), (b[0] + ox, y1, b[1] + oz), (b[0] + ox, y0, b[1] + oz), (a[0] + ox, y0, a[1] + oz)], [region.at(0, 0, 0), region.at(1, 0, 0), region.at(1, 1, 0), region.at(0, 1, 0)], towards=mid)
    edge = m.where.setdefault("bordo_porta", m.swatch(shade(STEEL, 0.72)))
    for p, q, r, s in holes:  # what one sees of the thickness of the wall in a hole
        at = lambda u, y, f: (a[0] + ux * u - nx * thick * f, y, a[1] + uz * u - nz * thick * f)  # noqa: E731
        c = at((p + q) / 2, (r + s) / 2, 0.5)
        for u in (p, q):
            m.quad(bone, group + "_vano", [at(u, s, 0), at(u, s, 1), at(u, r, 1), at(u, r, 0)], [edge.middle()] * 4, towards=c)
        for y in (s, *(() if r <= y0 + 1 else (r,))):
            m.quad(bone, group + "_vano", [at(p, y, 0), at(q, y, 0), at(q, y, 1), at(p, y, 1)], [edge.middle()] * 4, towards=c)


def oblo(m, bone, x, y, z, axis, r=2.2):
    """The pane of a porthole or of a window, seen through."""
    pane = m.where.setdefault("vetro_oblo", m.region(8, 8, lambda i, j: (206, 226, 232, 120) if i + j in (5, 6) else PANE, 0))
    if axis == 0:
        m.quad(bone, "vetro", [(x, y + r, z - r), (x, y + r, z + r), (x, y - r, z + r), (x, y - r, z - r)], [pane.at(0, 0), pane.at(1, 0), pane.at(1, 1), pane.at(0, 1)], towards=(x + (99 if x > 0 else -99), y, z))
    else:
        m.quad(bone, "vetro", [(x - r, y + r, z), (x + r, y + r, z), (x + r, y - r, z), (x - r, y - r, z)], [pane.at(0, 0), pane.at(1, 0), pane.at(1, 1), pane.at(0, 1)], towards=(x, y, z - 99))


def rooms(m, white, light, dark, steel, navy):
    """The three rooms on the main deck, the roof that is a deck too: from the stern the galley, the mess, the room where the sea is drawn."""
    z0, z1, w = HOUSE
    roof = UD - 2.4
    out = lambda u, y: shade(LIGHT, 0.86 if y < MD + 1.4 else 0.95 if u % 24 < 0.6 else 1.0)  # noqa: E731

    def inner(tone):
        return lambda u, y: shade(tone, 0.8) if y < MD + 1.2 else tone if y < MD + 9 else shade(STEEL, 0.92) if y < MD + 9.8 else (232, 234, 228)
    tones = ((176, 196, 190), (198, 182, 156), (206, 210, 208))  # the room of the charts, the mess, the galley
    b1, b2 = WALLS
    door = lambda u: (u - 6, u + 6, MD, MD + 17.4)  # noqa: E731
    # the sides, one piece for each room; along them u goes from the bow to the stern on the port side and back on the other
    for q, (a, b) in enumerate(((z0, b1), (b1, b2), (b2, z1))):
        holes = {0: [door(b - (-80))], 1: [], 2: []}[q]
        ports = {0: (-58, -44), 1: (-16, 0, 10), 2: (36, 58)}[q]
        parete(m, "tuga", "tuga", (-w, b), (-w, a), MD, roof, 1.6, out, inner(tones[q]), holes + [(b - z - 2, b - z + 2, MD + 11, MD + 15) for z in ports])
        parete(m, "tuga", "tuga", (w, a), (w, b), MD, roof, 1.6, out, inner(tones[q]), [(z - a - 2, z - a + 2, MD + 11, MD + 15) for z in ((-80, *ports) if q == 0 else ports)])
        for z in ports:
            oblo(m, "tuga", -w + 0.8, MD + 13, z, 0), oblo(m, "tuga", w - 0.8, MD + 13, z, 0)
    oblo(m, "tuga", w - 0.8, MD + 13, -80, 0)
    parete(m, "tuga", "tuga", (-w, z0), (w, z0), MD, roof, 1.6, out, inner(tones[0]), [(2 * w * f - 2, 2 * w * f + 2, FD + 8, FD + 12) for f in (0.25, 0.75)])
    parete(m, "tuga", "tuga", (w, z1), (-w, z1), MD, roof, 1.6, out, inner(tones[2]), [door(w)])
    for z, before, behind in ((b1, 0, 1), (b2, 1, 2)):
        parete(m, "tuga", "paratia", (w, z), (-w, z), MD, roof, 1.2, inner(tones[behind]), inner(tones[before]), [door(w)])
    # the floors of the rooms, the ceilings, the roof with its edge
    for (a, b), c in zip(((z0, b1), (b1, b2), (b2, z1)), ((104, 118, 116), (142, 104, 70), (186, 178, 164))):
        tile = m.region(48, 32, lambda i, j, c=c: shade(c, 0.92 if (i // 4 + j // 4) % 2 else 1.0))
        m.quad("tuga", "pavimento", [(w, MD + 0.12, a), (-w, MD + 0.12, a), (-w, MD + 0.12, b), (w, MD + 0.12, b)], [tile.at(0, 0), tile.at(1, 0), tile.at(1, 1), tile.at(0, 1)], towards=(0, 999, a))
    pipes = m.region(48, 84, lambda i, j: (214, 160, 66) if i in (8, 9) else (62, 124, 168) if i in (13, 14) else (176, 62, 52) if i == 37 else shade((236, 238, 234), 0.95 if j % 14 == 0 else 1.0))
    m.quad("tuga", "soffitto", [(w, roof, z0), (-w, roof, z0), (-w, roof, z1), (w, roof, z1)], [pipes.at(0, 0), pipes.at(1, 0), pipes.at(1, 1), pipes.at(0, 1)], towards=(0, -999, 0))
    lamp = m.where.setdefault("lampada", m.swatch(LAMP))
    for z in (-76, -48, -14, 8, 36, 62):
        m.quad("tuga", "plafoniera", [(4, roof - 0.3, z - 1.4), (-4, roof - 0.3, z - 1.4), (-4, roof - 0.3, z + 1.4), (4, roof - 0.3, z + 1.4)], [lamp.middle()] * 4, towards=(0, -999, 0))
    teak = m.region(54, 172, lambda i, j: shade((168, 132, 92), 0.88 if i % 4 == 0 else 1.0))
    e = w + 1.6
    m.quad("tuga", "ponte_lance", [(e, UD, z0), (-e, UD, z0), (-e, UD, z1 + 1), (e, UD, z1 + 1)], [teak.at(0, 0), teak.at(1, 0), teak.at(1, 1), teak.at(0, 1)], towards=(0, 999, 0))
    for a, b in (((e, z0), (e, z1 + 1)), ((-e, z0), (-e, z1 + 1)), ((e, z1 + 1), (-e, z1 + 1)), ((e, z0), (-e, z0))):
        m.quad("tuga", "bordo", [(a[0], UD, a[1]), (b[0], UD, b[1]), (b[0], roof, b[1]), (a[0], roof, a[1])], [white.middle()] * 4, inside=(0, UD - 1, (z0 + z1) / 2))
    for s in (1, -1):
        m.quad("tuga", "sotto_bordo", [(s * w, roof, z0), (s * e, roof, z0), (s * e, roof, z1), (s * w, roof, z1)], [light.middle()] * 4, towards=(0, -999, 0))
    # -- the room where the sea is drawn: the chart of the bottom on its table, the screens with the echoes
    chart = m.region(80, 96, carta)
    m.box("tuga", "tavolo_carte", (-10, MD, -72), (20, 6, 24), lambda s, i, j, wd, h: shade((108, 82, 58), 0.8) if s != "up" and (i % 7 == 0 or j == 0) else (128, 98, 70))
    m.quad("tuga", "carta", [(9.6, MD + 7.08, -71.6), (-9.6, MD + 7.08, -71.6), (-9.6, MD + 7.08, -48.4), (9.6, MD + 7.08, -48.4)], [chart.at(1, 1), chart.at(1, 0), chart.at(0, 0), chart.at(0, 1)], towards=(0, 999, -60))
    m.box("tuga", "bordo_carta", (-10.4, MD + 6, -72.4), (21, 1, 25), lambda s, *_: (92, 68, 48))
    asta(m, "tuga", "compasso", [(4, MD + 7, -58), (5, MD + 9.6, -57.6), (6.4, MD + 7, -56.4)], 0.2, steel, 5)
    m.box("tuga", "banco_schermi", (-22, MD, -90.2), (44, 7, 6), lambda s, i, j, wd, h: (72, 82, 88) if s != "up" else (96, 106, 110))
    for q, x in enumerate((-16, -2, 12)):
        echo = m.region(24, 16, lambda i, j, q=q: DARK if i in (0, 23) or j in (0, 15) else ((255, 196, 88, 254) if j > 8 + 2.4 * math.sin(i * 0.5 + q * 2) else (30, 92, 140, 254)) if q != 1 else (72, 214, 160, 254) if abs(math.hypot(i - 11.5, (j - 7.5) * 1.3) - 5) < 0.7 or (i + j) % 11 == 0 else (12, 40, 36, 254))
        m.quad("tuga", "schermo", [(x - 5, MD + 14.6, -89.4), (x + 5, MD + 14.6, -89.4), (x + 5, MD + 8, -88.8), (x - 5, MD + 8, -88.8)], [echo.at(0, 0), echo.at(1, 0), echo.at(1, 1), echo.at(0, 1)], towards=(x, MD + 10, 0))
        m.box("tuga", "tastiera_%d" % q, (x - 3, MD + 7, -87.6), (6, 1, 2), lambda s, i, j, wd, h: (210, 212, 208) if (i + j) % 2 else (180, 184, 182))
        tornio(m, "tuga", "sgabello", (x, MD + 0.2, -80), (0, 1, 0), [(0, 1.9), (0.5, 1.7), (0.6, 0.4), (4.4, 0.4), (4.5, 2.0), (5.3, 2.0)], 10, dark, (None, m.where.setdefault("pelle", m.swatch((128, 52, 44)))))
    # -- the mess: two tables with their benches, the picture, the wall of the postcards, the coffee
    for s in (1, -1):
        x = s * 14
        m.box("tuga", "tavolo_mensa_%d" % s, (x - 6, MD + 5.6, -20), (12, 1, 32), lambda sd, i, j, wd, h: (232, 226, 210) if sd == "up" and (i // 2 + j // 2) % 2 else (196, 72, 60) if sd == "up" else (150, 110, 74))
        for z in (-18, 9):
            m.box("tuga", "gamba_mensa_%d_%d" % (s, z), (x - 1, MD, z), (2, 6, 1), lambda *_: STEEL)
        m.box("tuga", "panca_%d" % s, (s * 21.2 - 1.4, MD, -21), (3, 4, 34), lambda sd, i, j, wd, h: (52, 88, 122) if sd == "up" else (150, 110, 74))
        for q, z in enumerate((-16, -6, 4)):
            tornio(m, "tuga", "piatto", (x + (1.6 if q % 2 else -1.6), MD + 6.6, z), (0, 1, 0), [(0, 1.0), (0.3, 1.7)], 10, white, (None, white))
    picture = m.region(28, 18, quadro)
    m.quad("tuga", "quadro", [(20, MD + 16, 18.6), (8, MD + 16, 18.6), (8, MD + 8.4, 18.6), (20, MD + 8.4, 18.6)], [picture.at(0, 0), picture.at(1, 0), picture.at(1, 1), picture.at(0, 1)], towards=(14, MD + 12, 0))
    cards = m.region(24, 18, lambda i, j: (150, 112, 74) if i in (0, 23) or j in (0, 17) else [(226, 92, 74), (76, 160, 190), (240, 236, 220), (118, 168, 96), (232, 190, 84)][(i // 5 + j // 5 * 2) % 5] if i % 5 and j % 5 else (196, 166, 122))
    m.quad("tuga", "cartoline", [(-8, MD + 16, 18.6), (-20, MD + 16, 18.6), (-20, MD + 8.4, 18.6), (-8, MD + 8.4, 18.6)], [cards.at(0, 0), cards.at(1, 0), cards.at(1, 1), cards.at(0, 1)], towards=(-14, MD + 12, 0))
    # -- the galley: the stove with its pots, the hood, the sink, the bread, the board with what there is today
    m.box("tuga", "cucina", (-22.2, MD, 28), (8, 7, 40), lambda s, i, j, wd, h: (44, 48, 52) if s == "up" and i % 9 not in (0, 1) else (206, 210, 212) if s == "up" else (88, 94, 98) if j < 2 else (178, 184, 188))
    m.box("tuga", "cappa", (-22.2, MD + 15, 32), (8, 3, 30), lambda s, i, j, wd, h: shade(STEEL, 1.05))
    pot, pasta = m.where.setdefault("pentola", m.swatch((176, 184, 188))), m.where.setdefault("minestra", m.swatch((214, 132, 58)))
    for q, (z, r) in enumerate(((34, 2.8), (43, 2.2), (52, 3.0), (61, 2.0))):
        tornio(m, "tuga", "pentola", (-18, MD + 7, z), (0, 1, 0), [(0, r), (3.6 - 0.3 * (q % 2), r)], 12, pot, (None, pasta if q % 2 == 0 else pot))
    m.box("tuga", "lavello", (14.2, MD, 28), (8, 7, 40), lambda s, i, j, wd, h: (96, 104, 110) if s == "up" and 2 < i < 6 and 4 < j < 16 else (206, 210, 212) if s == "up" else (228, 230, 226))
    for q in range(5):
        palla(m, "tuga", "pane", (18, MD + 8, 50 + 3.4 * q), 1.5, m.where.setdefault("pane", m.swatch((206, 150, 84))), 8, 0.7)
    board = m.region(40, 30, lavagna)
    m.quad("tuga", "lavagna", [(-9, MD + 16.4, 74.2), (-20, MD + 16.4, 74.2), (-20, MD + 8, 74.2), (-9, MD + 8, 74.2)], [board.at(0, 0), board.at(1, 0), board.at(1, 1), board.at(0, 1)], towards=(-14, MD + 12, 0))


def carta(i, j):
    """The bottom of the sea before a coast that is nobody's, eighty by ninety-six: deeper and deeper blue, a line at every depth, two islands, the rows of the soundings."""
    x, y = i / 80, j / 96
    if i in (0, 79) or j in (0, 95):
        return (40, 44, 48)
    if x < 0.03 or x > 0.97 or y < 0.03 or y > 0.97:
        return (244, 240, 226)
    land = min(math.hypot((x - 0.24) * 1.2, y - 0.3) - 0.10, math.hypot(x - 0.44, (y - 0.62) * 1.3) - 0.075, x * 0 + (0.94 - x + 0.06 * math.sin(y * 9)) - 0.02)
    if land < 0:
        return (232, 206, 142)
    deep = min(1.0, land * 2.6 + 0.05 * math.sin(x * 21 + y * 13))
    if abs((deep * 7) % 1 - 0.5) < 0.09:
        return (52, 96, 140)
    if (i + 2 * j) % 17 == 0 and deep > 0.1:
        return (214, 92, 66)
    return tuple(round(a + (b - a) * max(0.0, deep)) for a, b in zip((196, 228, 226), (86, 140, 184)))


def quadro(i, j):
    """A sea with a sail and a sun, in a gilded frame."""
    if i in (0, 27) or j in (0, 17):
        return (196, 156, 78)
    if math.hypot(i - 20, j - 5) < 2.4:
        return (248, 208, 110)
    if j < 9:
        return mix((242, 176, 128), (120, 168, 196), j / 9)
    if 7 < i < 13 and 3 + abs(i - 10) < j < 11:
        return (246, 242, 230)
    return (44, 96, 124) if (i + j * 2) % 5 else (120, 172, 186)


def lavagna(i, j):
    """What there is to eat today, in chalk that cannot be read but for its price: nothing."""
    if i in (0, 39) or j in (0, 29):
        return (142, 104, 66)
    chalk = {4: range(8, 30), 10: range(4, 26), 15: range(4, 33), 20: range(4, 21), 25: range(4, 29)}
    return (232, 232, 224) if any(j in (r, r + 1) and i in cols and (i * 7 + r) % 5 for r, cols in chalk.items()) else (40, 60, 52)


def bridge(m, white, dark, steel, navy):
    """Where she is steered from: windows all round, the console with its screens, the wheel, the chart, the chair of who commands."""
    z0, z1, w = BRIDGE
    out = lambda u, y: shade(LIGHT, 0.9 if y < UD + 1 or u % 26 < 0.6 else 1.0)  # noqa: E731
    inn = lambda u, y: (168, 184, 184) if y < UD + 7 else (228, 230, 226)  # noqa: E731
    panes = lambda long_, step: [(u + 0.9, u + step - 0.9, UD + 8, UD + 17.4) for u in (q * step + (long_ - step * int(long_ // step)) / 2 for q in range(int(long_ // step)))]  # noqa: E731
    front, sides = panes(2 * w, 8.5), panes(z1 - z0, 11)
    parete(m, "tuga", "plancia", (-w, z0), (w, z0), UD, TOP, 1.4, out, inn, front)
    parete(m, "tuga", "plancia", (-w, z1), (-w, z0), UD, TOP, 1.4, out, inn, sides), parete(m, "tuga", "plancia", (w, z0), (w, z1), UD, TOP, 1.4, out, inn, sides)
    parete(m, "tuga", "plancia", (w, z1), (-w, z1), UD, TOP, 1.4, out, inn, [(w + 4, w + 16, UD, UD + 17.4), (6, 16, UD + 8, UD + 17.4), (20, 30, UD + 8, UD + 17.4)])
    glass = m.where.setdefault("vetro_plancia", m.region(16, 16, lambda i, j: (214, 232, 238, 104) if 9 < i + j < 13 else (128, 166, 184, 72), 0))

    def pane(four, towards):
        m.quad("tuga", "vetro", four, [glass.at(0, 0), glass.at(1, 0), glass.at(1, 1), glass.at(0, 1)], towards=towards)
    for u0, u1, y0, y1 in front:
        pane([(-w + u0, y1, z0 + 0.7), (-w + u1, y1, z0 + 0.7), (-w + u1, y0, z0 + 0.7), (-w + u0, y0, z0 + 0.7)], (0, UD + 9, -999))
    for u0, u1, y0, y1 in sides:
        for s in (1, -1):
            pane([(s * (w - 0.7), y1, z0 + u0), (s * (w - 0.7), y1, z0 + u1), (s * (w - 0.7), y0, z0 + u1), (s * (w - 0.7), y0, z0 + u0)], (s * 999, UD + 9, 0))
    e = 1.8
    lid, under = m.region(38, 32, lambda i, j: shade((198, 206, 208), 0.95 if (i + j) % 11 == 0 else 1.0)), m.swatch((232, 234, 230))
    m.quad("tuga", "tetto_plancia", [(w + e, TOP + 1.4, z0 - e), (-w - e, TOP + 1.4, z0 - e), (-w - e, TOP + 1.4, z1 + e), (w + e, TOP + 1.4, z1 + e)], [lid.at(0, 0), lid.at(1, 0), lid.at(1, 1), lid.at(0, 1)], towards=(0, 999, 0))
    m.quad("tuga", "tetto_plancia", [(w + e, TOP, z0 - e), (-w - e, TOP, z0 - e), (-w - e, TOP, z1 + e), (w + e, TOP, z1 + e)], [under.middle()] * 4, towards=(0, -999, 0))
    for a, b in (((w + e, z0 - e), (w + e, z1 + e)), ((-w - e, z0 - e), (-w - e, z1 + e)), ((w + e, z0 - e), (-w - e, z0 - e)), ((w + e, z1 + e), (-w - e, z1 + e))):
        m.quad("tuga", "tetto_plancia", [(a[0], TOP + 1.4, a[1]), (b[0], TOP + 1.4, b[1]), (b[0], TOP, b[1]), (a[0], TOP, a[1])], [navy.middle()] * 4, inside=(0, TOP + 0.7, (z0 + z1) / 2))
    carpet = m.region(34, 28, lambda i, j: shade((58, 84, 92), 0.95 if (i * 3 + j) % 7 == 0 else 1.0))
    m.quad("tuga", "pavimento", [(w, UD + 0.14, z0), (-w, UD + 0.14, z0), (-w, UD + 0.14, z1), (w, UD + 0.14, z1)], [carpet.at(0, 0), carpet.at(1, 0), carpet.at(1, 1), carpet.at(0, 1)], towards=(0, 999, 0))
    for s in (1, -1):  # what holds up the wings of the bridge, that go beyond the rooms below
        m.quad("tuga", "sotto_plancia", [(s * HOUSE[2], UD - 0.1, z0), (s * w, UD - 0.1, z0), (s * w, UD - 0.1, z1), (s * HOUSE[2], UD - 0.1, z1)], [m.where.setdefault("bianco", m.swatch(LIGHT)).middle()] * 4, towards=(0, -999, 0))
        for z in (z0 + 4, (z0 + z1) / 2, z1 - 4):
            asta(m, "tuga", "mensola", [(s * HOUSE[2], UD - 9, z), (s * (w - 1), UD - 0.4, z)], 0.6, steel, 5)
    # the console, with what shines on it
    m.box("tuga", "consolle", (-28, UD, -88), (56, 7, 8), lambda s, i, j, wd, h: (70, 80, 86) if s != "up" else (52, 60, 66))
    dials = [m.region(24, 16, lambda i, j, q=q: DARK if i in (0, 23) or j in (0, 15) else (86, 226, 150, 254) if q == 0 and (abs(math.hypot(i - 11.5, (j - 7.5) * 1.35) - 6) < 0.6 or i == 11 and j < 8) else (12, 44, 34, 254) if q == 0 else ((238, 190, 92, 254) if j > 6 + 3 * math.sin(i * 0.32) else (38, 104, 156, 254)) if q == 1 else (232, 232, 224, 254) if j % 4 == 2 and i % 7 > 1 else (30, 44, 60, 254)) for q in range(3)]
    for q, x in enumerate((-20, 10, 22)):
        m.quad("tuga", "strumento", [(x - 5, UD + 12, -86.4), (x + 5, UD + 12, -86.4), (x + 5, UD + 7, -83.4), (x - 5, UD + 7, -83.4)], [dials[q].at(0, 0), dials[q].at(1, 0), dials[q].at(1, 1), dials[q].at(0, 1)], towards=(x, UD + 40, 40))
        m.box("tuga", "dietro_strumento_%d" % q, (x - 5, UD + 7, -87.2), (10, 5, 1), lambda *_: (44, 50, 54))
    # the wheel on its column, the telegraph, a compass under its dome
    wood = m.where.setdefault("legno_timone", m.swatch((132, 82, 46)))
    m.box("tuga", "colonna_timone", (-3, UD, -77), (6, 6, 4), lambda s, i, j, wd, h: (120, 86, 56) if s != "up" else (152, 112, 74))
    ring = cerchio((0, UD + 9.4, -72.2), (0, 0, 1), 4.2)
    m.tube("tuga", "timone", [ring_at(0, UD + 9.4, -72.2, 4.2, t) for t in (q * math.pi / 8 for q in range(17))], 5, wood)
    del ring
    for q in range(8):
        t = q * math.pi / 4
        asta(m, "tuga", "raggio", [(0, UD + 9.4, -72.2), (5.6 * math.cos(t), UD + 9.4 + 5.6 * math.sin(t), -72.2)], 0.3, wood, 5)
    asta(m, "tuga", "mozzo", [(0, UD + 9.4, -74.6), (0, UD + 9.4, -71.4)], 1.0, m.where.setdefault("ottone", m.swatch((206, 164, 78))), 8)
    for x in (-10, 32):
        tornio(m, "tuga", "telegrafo", (x if x < 0 else 5.6, UD + 7, -83.4), (0, 1, 0), [(0, 0.8), (3.2, 0.7), (3.4, 1.7), (5.4, 1.7)], 10, m.where["ottone"], (None, white))
    # the chart table behind, with the lamp; the chair of who commands
    m.box("tuga", "tavolo_carteggio", (12, UD, -52), (18, 7, 12), lambda s, i, j, wd, h: (238, 232, 214) if s == "up" and 0 < i < wd - 1 and 0 < j < h - 1 else (126, 92, 62))
    asta(m, "tuga", "lampada_carte", [(28, UD + 7, -42), (28, UD + 13, -42), (22, UD + 13.6, -45)], 0.3, steel, 5)
    m.box("tuga", "paralume", (20.4, UD + 12.4, -46.4), (3, 1, 3), lambda s, *_: LAMP if s == "down" else (60, 66, 70))
    tornio(m, "tuga", "poltrona_piede", (-22, UD, -66), (0, 1, 0), [(0, 2.4), (0.6, 2.2), (0.7, 0.6), (6, 0.6)], 10, steel)
    m.box("tuga", "poltrona", (-25, UD + 6, -69), (6, 2, 6), lambda *_: (108, 44, 38)), m.box("tuga", "poltrona_schienale", (-25, UD + 8, -64), (6, 8, 1), lambda s, i, j, wd, h: (108, 44, 38) if j > 1 else (134, 60, 50))


def ring_at(cx, cy, cz, r, t, thick=0.42):
    """One ring of a wheel that stands upright: a point of its rim, and the two axes of the section there."""
    out = (math.cos(t), math.sin(t), 0)
    return (cx + r * out[0], cy + r * out[1], cz), (thick * out[0], thick * out[1], 0), (0, 0, thick)


def outside(m, half, rail, white, grey, light, dark, steel, navy):
    """Everything that is in the open: rails, windlass, bell, funnel, boats, mast, the frame at the stern, the instruments, the ropes."""
    belt = m.where.setdefault("scuro", m.swatch((52, 58, 64)))
    # the rails: along the main deck but for where the gangway is, round the deck of the boats
    for turn, gap in ((right, None), (left, (94, 114))):
        posts = [z for z in range(-84, 209, 12)]
        for z0, z1 in zip(posts, posts[1:]):
            if gap and z1 > gap[0] and z0 < gap[1]:
                continue
            for h in (4.4, 8.6):
                asta(m, "scafo", "ringhiera", [turn((half(z0, MD) - 1.4, MD + h, z0)), turn((half(z1, MD) - 1.4, MD + h, z1))], 0.28, steel, 4, False)
        for z in posts:
            if not (gap and gap[0] < z < gap[1]):
                asta(m, "scafo", "ringhiera", [turn((half(z, MD) - 1.4, MD, z)), turn((half(z, MD) - 1.4, MD + 8.6, z))], 0.36, steel, 4, False)
    e = HOUSE[2] + 1.0
    line = [(e, UD, -36), (e, UD, 77), (22.6, UD, 77)], [(-e, UD, -36), (-e, UD, 77), (7.0, UD, 77)]
    for way in line:
        for a, b in zip(way, way[1:]):
            n = max(1, round(math.dist(a, b) / 12))
            for q in range(n):
                p, r = (tuple(a[c] + (b[c] - a[c]) * t for c in range(3)) for t in (q / n, (q + 1) / n))
                for h in (4.4, 8.6):
                    asta(m, "tuga", "ringhiera", [(p[0], UD + h, p[2]), (r[0], UD + h, r[2])], 0.28, white, 4, False)
                asta(m, "tuga", "ringhiera", [(p[0], UD, p[2]), (p[0], UD + 8.6, p[2])], 0.34, white, 4, False)
    # the stairs up to the boats: six treads, two rails
    for q in range(6):
        m.box("tuga", "gradino_%d" % q, (8, MD + 4 * q + 2.6, 116 - 8 * q), (16, 1, 8), lambda s, i, j, wd, h: shade(STEEL, 0.9 if (i + j) % 3 == 0 else 1.0))
    for x in (8.2, 23.8):
        sbarra(m, "tuga", "fianco_scala", (x, MD + 1.4, 124), (x, UD - 1, 77), 0.6, 2.4, white)
        asta(m, "tuga", "corrimano", [(x, MD + 9, 124), (x, UD + 8.6, 77)], 0.4, steel, 5), asta(m, "tuga", "corrimano", [(x, MD, 124), (x, MD + 9, 124)], 0.4, steel, 5)
    # the bow: windlass with its two chains, bollards, the bell on its little gallows, the pole of the jack
    for s in (1, -1):
        tornio(m, "scafo", "argano", (s * 1.5, FD + 4.4, -157), (s, 0, 0), [(0, 2.6), (1, 2.6), (1, 1.8), (4.4, 1.8), (4.4, 3.2), (6, 3.2)], 12, light, (dark, dark))
        asta(m, "scafo", "catena", [(s * 5, FD + 2, -160), (s * 6.6, FD + 0.6, -168), (s * 7.4, FD + 0.3, -176)], 0.7, belt, 5)
        for z in (-186, -126):
            for q in (0, 3.4):
                tornio(m, "scafo", "bitta", (s * (half(z, FD) - 5), FD, z + q), (0, 1, 0), [(0, 1.0), (2.6, 1.0), (2.8, 1.5), (3.4, 1.5)], 8, belt, (None, belt))
        for z in (128, 196):
            for q in (0, 3.4):
                tornio(m, "scafo", "bitta", (s * (half(z, MD) - 4.6), MD, z + q), (0, 1, 0), [(0, 1.0), (2.6, 1.0), (2.8, 1.5), (3.4, 1.5)], 8, belt, (None, belt))
        x = half(-176, 13)
        asta(m, "scafo", "ancora", [(s * (x + 0.8), 17, -176), (s * (x + 0.6), 9.6, -176)], 0.7, belt, 5)
        asta(m, "scafo", "ancora", [(s * (x + 0.9), 11.6, -179.4), (s * (x + 0.9), 9.2, -176), (s * (x + 0.9), 11.6, -172.6)], 0.8, belt, 5)
    m.box("scafo", "base_argano", (-7, FD, -160), (14, 3, 8), lambda *_: (120, 132, 138))
    brass = m.where["ottone"]
    for x in (13, 21):
        asta(m, "scafo", "castelletto", [(x, FD, -104), (x, FD + 12, -104)], 0.5, white, 6)
    asta(m, "scafo", "castelletto", [(12.4, FD + 12, -104), (21.6, FD + 12, -104)], 0.6, white, 6)
    tornio(m, "scafo", "campana", (17, FD + 11.4, -104), (0, -1, 0), [(0, 0.3), (0.3, 1.2), (1.6, 1.5), (3.2, 1.9), (4.2, 2.7)], 14, brass, (brass, None)), palla(m, "scafo", "battaglio", (17, FD + 7.0, -104), 0.6, belt, 6)
    asta(m, "scafo", "asta_prua", [(0, FD + 6, -210), (0, FD + 26, -212)], [0.5, 0.3], white, 6)
    # the funnel, the boat, what blows itself up
    F = OCHRE
    camino(m, "tuga", (0, UD, 31), 30, 18, 26, lambda a, t: (36, 40, 44) if t > 0.88 else NAVY if 0.55 < t < 0.72 else F, m.where.setdefault("nero", m.swatch((26, 28, 30))), 0.08)
    gommone(m, "tuga", (-16, UD + 5.4, 57), 29, 11.5)
    for z in (46, 67):
        m.box("tuga", "sella_%d" % z, (-21, UD, z), (10, 4, 2), lambda *_: (120, 132, 138))
    asta(m, "tuga", "gruetta", [(-6.4, UD, 58), (-6.4, UD + 17, 58), (-15, UD + 19, 58)], [1.0, 0.8, 0.5], white, 6), asta(m, "tuga", "cavo", [(-15, UD + 19, 58), (-16, UD + 9, 58)], 0.12, belt, 4, False)
    for z in (48, 60):
        tornio(m, "tuga", "zattera", (17, UD + 3.2, z), (0, 0, 1), [(0, 2.2), (0.8, 2.8), (8, 2.8), (8.8, 2.2)], 12, white, (white, white)), m.box("tuga", "zattera_sella_%d" % z, (14.6, UD, z + 1), (5, 1, 7), lambda *_: (120, 132, 138))
    for s, z in ((1, 40), (-1, 26), (1, -20), (-1, -36)):
        salvagente(m, "tuga", (s * (HOUSE[2] + 0.4), MD + 12, z), 3.0, (s, 0, 0))
    # the mast over the bridge, with what turns on it
    for a, b in (((-4, TOP + 1.4, -56), (0, TOP + 34, -60)), ((4, TOP + 1.4, -56), (0, TOP + 34, -60)), ((0, TOP + 1.4, -68), (0, TOP + 38, -60))):
        asta(m, "tuga", "albero", [a, b], [0.9, 0.5], white, 6)
    asta(m, "tuga", "pennone", [(-14, TOP + 24, -60), (14, TOP + 24, -60)], 0.45, white, 5)
    m.bone("radar", (0, TOP + 16.4, -64), "tuga")
    m.box("radar", "antenna_radar", (-8, TOP + 16.4, -65), (16, 2, 2), lambda s, i, j, w, h: (232, 234, 232) if j == 0 else (70, 76, 82))
    m.box("tuga", "piede_radar", (-2, TOP + 13.6, -66), (4, 3, 4), lambda *_: (206, 212, 212))
    palla(m, "tuga", "cupola", (-17, TOP + 6, -52), 4.4, white, 12), asta(m, "tuga", "cupola_piede", [(-17, TOP + 1.4, -52), (-17, TOP + 3, -52)], 1.8, white, 6)
    m.box("tuga", "luce_albero", (-1, TOP + 38, -61), (2, 2, 2), lambda *_: LAMP), m.box("tuga", "luce_dritta", (HOUSE[2] + 11, UD + 13, -90), (1, 2, 3), lambda *_: GREEN), m.box("tuga", "luce_sinistra", (-HOUSE[2] - 12, UD + 13, -90), (1, 2, 3), lambda *_: RED)
    # the stern: the yellow frame that lowers things into the water, its winch, the little boat that goes by itself, the ring of bottles
    yellow = m.where.setdefault("giallo", m.swatch((238, 190, 48)))
    for s in (1, -1):
        sbarra(m, "scafo", "portale", (s * 32, MD, 194), (s * 27, MD + 34, 204), 3.2, 3.2, yellow), asta(m, "scafo", "pistone", [(s * 32, MD + 2, 180), (s * 29.4, MD + 20, 200)], 0.8, steel, 6)
    sbarra(m, "scafo", "portale", (-28.4, MD + 34, 204), (28.4, MD + 34, 204), 3.2, 3.2, yellow)
    tornio(m, "scafo", "bozzello", (-1, MD + 31, 204), (1, 0, 0), [(0, 1.4), (0.6, 2.2), (1.4, 2.2), (2, 1.4)], 12, dark, (dark, dark))
    tornio(m, "scafo", "verricello", (-6, MD + 4.4, 136), (1, 0, 0), [(0, 4.2), (1, 4.2), (1, 3.0), (11, 3.0), (11, 4.2), (12, 4.2)], 14, m.where.setdefault("cavo_giallo", m.region(24, 8, lambda i, j: (222, 170, 40) if j % 2 else (188, 142, 34))), (light, light)), m.box("scafo", "base_verricello", (-7, MD, 132), (14, 2, 8), lambda *_: (120, 132, 138))
    drone(m, (-24, MD, 159), yellow, dark, steel)
    bottles(m, (22, MD, 158), steel, dark)
    asta(m, "scafo", "asta_poppa", [(0, MD, 209), (0, MD + 24, 213)], [0.6, 0.4], white, 6)
    cloth = [m.swatch(c) for c in ((44, 138, 75), (242, 240, 232), (196, 52, 45))]
    for q in range(6):  # the flag, that hangs a little: seen from both sides
        x0, x1 = 0.2 + 3 * q, 3.2 + 3 * q
        dip = lambda x: 0.05 * x * x * 0.3 + 0.6 * math.sin(x * 0.55)  # noqa: E731
        four = [(dip(x0), MD + 23.4 - 0.22 * x0, 213 + x0), (dip(x1), MD + 23.4 - 0.22 * x1, 213 + x1), (dip(x1), MD + 12.4 - 0.3 * x1, 213 + x1), (dip(x0), MD + 12.4 - 0.3 * x0, 213 + x0)]
        for way in (99, -99):
            m.quad("scafo", "bandiera", four, [cloth[q // 2].middle()] * 4, towards=(way, MD + 18, 220))
    for z in (-120, -40, 60, 150):  # the fenders between her and the quay
        for turn in (left,):
            tornio(m, "scafo", "parabordo", turn((half(z, 8) + 2.6, 1.4, z)), (0, 1, 0), [(0, 1.4), (1, 2.4), (9, 2.4), (10, 1.4)], 10, white, (navy, navy)), asta(m, "scafo", "cima_parabordo", [turn((half(z, 8) + 2.4, 11.4, z)), turn((half(z, MD) - 0.6, MD + 1.4, z))], 0.25, white, 4, False)


def gommone(m, bone, at, long_, wide):
    """The boat of the ship: two orange tubes that meet at the bow, the console, the engine."""
    x, y, z = at
    tube = m.where.setdefault("tubolare", m.region(32, 6, lambda i, j: ORANGE if j != 3 else (60, 64, 68)))
    hull, black = m.where.setdefault("chiglia_gommone", m.swatch((206, 210, 210))), m.where.setdefault("nero", m.swatch((26, 28, 30)))
    r = wide * 0.15
    for s in (1, -1):
        way = [(x + s * wide * f, y + up, z + long_ * t) for f, up, t in ((0.36, 0, 0.5), (0.36, 0, -0.12), (0.3, 0.3, -0.32), (0.14, 1.0, -0.46), (0.0, 1.4, -0.5))]
        asta(m, bone, "tubolare", way, r, tube, 8)
    rows = [[(x + s * wide * 0.3, y - 0.4, z + long_ * t) for t in (0.46, -0.2, -0.42)] for s in (1, -1)] + [[(x, y - 2.8, z + long_ * t) for t in (0.46, -0.16, -0.4)]]
    for s in (0, 1):
        m.grid(bone, "carena_gommone", [rows[s], rows[2]], lambda *_: hull.middle(), inside=(x, y + 3, z))
    m.quad(bone, "pagliolo", [(x + wide * 0.3, y - 0.3, z + long_ * 0.46), (x - wide * 0.3, y - 0.3, z + long_ * 0.46), (x - wide * 0.24, y - 0.3, z - long_ * 0.36), (x + wide * 0.24, y - 0.3, z - long_ * 0.36)], [m.where.setdefault("pagliolo", m.swatch((96, 106, 110))).middle()] * 4, towards=(x, 999, z))
    m.box(bone, "consolle_gommone", (x - 1.6, y, z - 2), (3, 4, 3), lambda s, *_: (214, 218, 218) if s != "front" else (70, 90, 104)), m.box(bone, "motore_gommone", (x - 1.4, y - 1.6, z + long_ * 0.47), (3, 5, 3), lambda s, i, j, w, h: (40, 44, 48) if j > 0 else (196, 60, 48))
    del black


def drone(m, at, yellow, dark, steel):
    """A yellow boat as long as a bed that goes out by itself and measures how deep it is; on its trolley."""
    x, y, z = at
    rows = [[(x + s * w * q, y + 3.4 + h, z + t) for t, w, h in ((-18, 0.1, 5), (-13, 2.6, 4.4), (-4, 4.4, 4), (12, 4.4, 4), (17, 3.6, 4.2))] for s, q in ((1, 1), (-1, 1))] + [[(x, y + 3.4 + h, z + t) for t, h in ((-17, 3.4), (-13, 0.6), (-4, 0), (12, 0), (17, 0.8))]]
    for s in (0, 1):
        m.grid("scafo", "drone", [rows[s], rows[2]], lambda *_: yellow.middle(), inside=(x, y + 20, z))
    m.grid("scafo", "drone_sopra", [rows[0], rows[1]], lambda *_: m.where.setdefault("bianco", m.swatch(LIGHT)).middle(), towards=(x, 999, z))
    m.quad("scafo", "drone_poppa", [rows[0][4], rows[1][4], rows[2][4]], [yellow.middle()] * 3, towards=(x, y, z + 99))
    m.box("scafo", "drone_scatola", (x - 2, y + 7.4, z), (4, 2, 7), lambda s, i, j, w, h: (58, 122, 168) if s == "up" and (i + j) % 2 else (226, 230, 230))
    asta(m, "scafo", "drone_antenna", [(x, y + 9, z + 6), (x, y + 17, z + 6)], 0.3, steel, 5), palla(m, "scafo", "drone_luce", (x, y + 17.4, z + 6), 0.8, m.where.setdefault("luce_gialla", m.swatch((255, 206, 90, 254))), 6)
    for t in (-8, 9):
        m.box("scafo", "sella_drone_%d" % t, (x - 5, y, z + t), (10, 4, 2), lambda *_: (120, 132, 138))


def bottles(m, at, steel, dark):
    """The ring of bottles that brings up the water of every depth, in its cage."""
    x, y, z = at
    bottle, cap = m.where.setdefault("bottiglia", m.swatch((206, 214, 216))), m.where.setdefault("tappo", m.swatch((60, 122, 172)))
    for h in (1, 14):
        pts = [(x + 6.4 * math.cos(t), y + h, z + 6.4 * math.sin(t)) for t in (q * math.pi / 6 for q in range(13))]
        asta(m, "scafo", "cestello", pts, 0.45, steel, 5, False)
    for q in range(8):
        t = q * math.pi / 4
        cx, cz = x + 4.6 * math.cos(t), z + 4.6 * math.sin(t)
        tornio(m, "scafo", "bottiglia", (cx, y + 2, cz), (0, 1, 0), [(0, 1.0), (0.6, 1.5), (9.6, 1.5), (10.2, 1.0)], 8, bottle, (cap, cap))
    for q in range(4):
        t = q * math.pi / 2 + 0.4
        asta(m, "scafo", "cestello", [(x + 6.4 * math.cos(t), y, z + 6.4 * math.sin(t)), (x + 6.4 * math.cos(t), y + 14, z + 6.4 * math.sin(t)), (x, y + 18, z)], 0.35, steel, 5)
    tornio(m, "scafo", "sonda", (x, y + 2, z), (0, 1, 0), [(0, 1.6), (8, 1.6)], 8, dark, (dark, dark))


def gangway(m, white, dark, steel):
    """The gangway down to the quay on the port side, with the canvas that says her name: there only while she lies there."""
    m.bone("passerella", (0, 0, 0), "scafo")
    word = "NAVE ZEFIRA"
    wide = caratteri.larga(word) + 10
    name = m.region(wide, 14, lambda i, j: NAVY if j < 1 or j > 12 or written(word, i - 5, j - 3, False, caratteri.larga(word)) else (244, 243, 238))
    quay = (64 - ACQUA) * 8
    a, b, z0, z1 = (-37.4, MD + 0.2), (-66.4, quay + 0.4), 97.4, 110.6
    boards = m.region(32, 14, lambda i, j: shade((156, 120, 82), 0.82 if i % 4 == 0 else 1.0))
    m.quad("passerella", "tavole", [(a[0], a[1], z0), (b[0], b[1], z0), (b[0], b[1], z1), (a[0], a[1], z1)], [boards.at(0, 0), boards.at(1, 0), boards.at(1, 1), boards.at(0, 1)], towards=(-50, 999, 104))
    m.quad("passerella", "sotto", [(a[0], a[1] - 1, z0), (b[0], b[1] - 1, z0), (b[0], b[1] - 1, z1), (a[0], a[1] - 1, z1)], [dark.middle()] * 4, towards=(-50, -999, 104))
    for z, way in ((z0, -1), (z1, 1)):
        up = lambda p, h: (p[0], p[1] + h, z)  # noqa: E731
        for face in (way, -way):  # a hair apart: a face is seen from behind too
            four = [up(b, 8), up(a, 8), up(a, 1), up(b, 1)] if way > 0 else [up(a, 8), up(b, 8), up(b, 1), up(a, 1)]
            m.quad("passerella", "tela", [(p[0], p[1], p[2] + 0.12 * face) for p in four], [name.at(0, 0), name.at(1, 0), name.at(1, 1), name.at(0, 1)] if face == way else [name.at(1, 0), name.at(0, 0), name.at(0, 1), name.at(1, 1)], towards=(-50, 12, z + 99 * face))
        asta(m, "passerella", "corrimano", [up(a, 9), up(b, 9)], 0.4, steel, 5)
        for t in (0, 0.33, 0.66, 1):
            p = (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
            asta(m, "passerella", "corrimano", [up(p, 0), up(p, 9)], 0.35, steel, 5)


def flags(m):
    """The flags of a ship in harbour on a feast, from the bow over the mast to the stern: colours of ours, they spell nothing."""
    m.bone("pavese", (0, 0, 0), "scafo")
    cloth = [m.swatch(c) for c in ((226, 92, 74), (246, 243, 234), (62, 160, 172), (240, 190, 70), (46, 92, 146))]
    rope = m.where.setdefault("cima", m.swatch((214, 208, 190)))
    top = (0, TOP + 37, -60)
    n = 0
    for a, b in (((0, FD + 25, -212), top), (top, (0, MD + 23.6, 212))):
        long_, sag = math.dist(a, b), 5.0
        at = lambda t: tuple(p + (q - p) * t for p, q in zip(a, b))  # noqa: E731
        low = lambda t: (at(t)[0], at(t)[1] - sag * 4 * t * (1 - t), at(t)[2])  # noqa: E731
        asta(m, "pavese", "sagola", [low(q / 12) for q in range(13)], 0.14, rope, 4, False)
        count = int(long_ // 9)
        for q in range(count):
            t0, t1 = (q + 0.18) / count, (q + 0.82) / count
            p, r = low(t0), low(t1)
            tall = 5.4
            four = [p, r, (r[0], r[1] - (tall if n % 3 else tall * 0.62), r[2]), (p[0], p[1] - tall, p[2])] if n % 4 else [p, r, ((p[0] + r[0]) / 2, (p[1] + r[1]) / 2 - tall, (p[2] + r[2]) / 2)]
            for way in (99, -99):
                m.quad("pavese", "bandierina", four, [cloth[n % 5].middle()] * len(four), towards=(way, p[1], p[2]))
            n += 1


# ---------------------------------------------------------------- the coast guard, and who is in trouble at sea: sixteen units to the block

def uomo(m, bone, name, at, shirt, trousers, hair, skin, pose, turn=0.0, hat=None):
    """Somebody of boxes, twenty-nine units high: "in_piedi", "saluta" (an arm up), "chiama" (both arms), "siede" (the hips at the point, the legs ahead). turn is which way they look: 0 ahead (-z), in degrees to the right."""
    x, y, z = at
    b = m.bone(name, (x, y, z), bone, (0, -turn, 0))
    sits = pose.startswith("siede")
    legs = 0 if sits else 11
    cloth = lambda c: (lambda side, i, j, w, h: shade(c, 0.86 if j == h - 1 or side in ("right", "left") else 1.0))  # noqa: E731
    if sits:
        for s in (-3.6, 0.2):
            m.box(b, name + "_coscia%s" % s, (x + s, y, z - 10), (3, 4, 11), cloth(trousers)), m.box(b, name + "_stinco%s" % s, (x + s, y - 8, z - 11), (3, 9, 3), cloth(trousers))
    else:
        for s in (-3.6, 0.2):
            m.box(b, name + "_gamba%s" % s, (x + s, y, z - 1.6), (3, 11, 3), cloth(trousers))
    m.box(b, name + "_busto", (x - 3.8, y + legs, z - 2), (8, 11, 4), cloth(shirt))
    m.box(b, name + "_testa", (x - 3.4, y + legs + 11, z - 3.4), (7, 7, 7), lambda side, i, j, w, h: hair if side == "up" or side == "back" or j < 2 or (side in ("right", "left") and i < 3 and j < 5) else (30, 30, 34) if side == "front" and j == 3 and i in (1, 5) else skin)
    if hat:
        m.box(b, name + "_berretto", (x - 3.8, y + legs + 16.4, z - 4.6), (8, 2, 9), lambda *_: hat)
    sleeve, hand = m.where.setdefault("manica_%s_%s_%s" % shirt, m.swatch(shade(shirt, 0.92))), m.where.setdefault("mano_%s" % skin[0], m.swatch(skin))
    top = y + legs + 10
    for s in (1, -1):
        up = pose == "chiama" or pose in ("saluta", "siede_saluta") and s > 0
        way = [(x + s * 4.4, top, z), (x + s * 8.2, top + 5, z - 1), (x + s * 7.0, top + 11.6, z - 1.6)] if up else [(x + s * 4.8, top, z), (x + s * 5.8, top - 5, z), (x + s * 5.0, top - 9.4, z - 2.4)]
        asta(m, b, name + "_braccio", way, 1.5, sleeve, 6), palla(m, b, name + "_mano", way[-1], 1.7, hand, 6)
    return b


PELLI, CAPELLI = ((206, 160, 120), (184, 134, 96), (224, 180, 146)), ((58, 42, 32), (28, 24, 24), (150, 112, 70))


def motovedetta(colour, k):
    """The launch of the coast guard, fifteen metres: white, with a wave of blue and one of orange along the side that no real one has, no number; two of the crew aboard, one at the wheel."""
    m = Mesh(2692, 512, 512, 0.01)
    m.bone("body", (0, 0, 0))
    m.bone("scafo", (0, 0, 0), "body")
    deck, water = prua((34.0, -30, -119), 0, 2.4), prua((30.0, -20, -100), 0, 1.7)
    keel = lambda z: -13.0 if z >= -50 else -13 + 13 * ((-50 - z) / 50) ** 1.7 if z > -100 else 20 * (-100 - z) / 19  # noqa: E731
    rail = lambda z: 22.0 + 12.0 * smooth((-10 - z) / 105)  # noqa: E731
    half = carena_nave(deck, water, keel, rail, -13, 1.3, 2.2)
    zs = [-118.6, -114, -106, -94, -78, -58, -34, -6, 30, 74, 118]
    blue, orange = (38, 92, 150), (238, 122, 48)

    def side(hand, z, y):
        if y < 0.6:
            return (40, 52, 70)
        wave = 11 + 5.4 * math.sin((z + 20) / 17.0) * smooth((60 - abs(z + 10)) / 40)
        if abs(y - wave) < 2.6 and z < 104:
            return blue
        if abs(y - wave - 4.2) < 1.0 and z < 104:
            return orange
        return shade((244, 245, 244), 0.93 if abs(z % 30) < 0.4 else 1.0)
    scafo(m, "scafo", zs, half, keel, rail, side, (0, 0.14, 0.34, 0.5, 0.68, 0.86, 1), d=1.4)
    specchio_poppa(m, "scafo", "poppa", 118, lambda y: half(118, y), -13, 22, m.region(64, 40, lambda i, j: (34, 40, 48) if j > 30 or 20 < i < 44 and 12 < j < 28 else (238, 240, 240)))
    grey = m.region(40, 90, lambda i, j: shade((116, 130, 138), 0.94 if (i + j) % 7 == 0 else 1.0))
    ponte(m, "scafo", "ponte", zs, lambda z: max(0, half(z, rail(z) - 4) - 2.2), lambda z: rail(z) - 4.0, grey)
    white, dark, steel, rubber = m.swatch((246, 247, 246)), m.swatch((40, 46, 52)), m.swatch((190, 198, 202)), m.swatch((56, 62, 70))
    for turn in (right, left):
        for a, b in zip(zs, zs[1:]):  # a rubber belt all round the gunwale
            sbarra(m, "scafo", "parabordo", turn((max(0.4, deck(a) + 0.8), rail(a) - 0.6, a)), turn((max(0.4, deck(b) + 0.8), rail(b) - 0.6, b)), 2.6, 3.2, rubber, False)
        way = [turn((max(0.4, deck(z) - 2.4), rail(z) + 12, z)) for z in (-112, -100, -84, -64, -44)]
        asta(m, "scafo", "pulpito", way, 0.7, steel, 5, False)
        for z in (-112, -84, -64, -44):
            asta(m, "scafo", "pulpito", [turn((max(0.4, deck(z) - 2.4), rail(z) - 2, z)), turn((max(0.4, deck(z) - 2.4), rail(z) + 12, z))], 0.6, steel, 5, False)
    # the cabin: leaning windows before, a door behind, a roof one can stand on
    y0, y1, w = 18.0, 54.0, 23.0
    name = m.region(108, 36, lambda i, j: None if 9 < j < 22 and (8 < i % 27 < 25 or i % 27 < 6) and 4 < i < 104 else blue if j in (24, 25) else orange if j == 27 else (244, 246, 246) if not lettera("GUARDIA COSTIERA", i / 1.2 - 45, 18 - j, -42, -12, -1, 1.2) else blue)
    mirror = m.region(108, 36, lambda i, j: None if 9 < j < 22 and (8 < (107 - i) % 27 < 25 or (107 - i) % 27 < 6) and 4 < i < 104 else blue if j in (24, 25) else orange if j == 27 else (244, 246, 246))
    for s, picture in ((1, mirror), (-1, name)):
        for face in (0, 1):
            x = s * (w - 1.2 * face)
            four = [(x, y1, 50), (x, y1, -26), (x, y0, -40), (x, y0, 50)] if s > 0 else [(x, y1, -26), (x, y1, 50), (x, y0, 50), (x, y0, -40)]
            m.quad("scafo", "cabina", four, [picture.at(0, 0), picture.at(1, 0), picture.at(1, 1), picture.at(0, 1)], towards=(s * (999 if face == 0 else 0), 36, 5))
    front = m.region(46, 38, lambda i, j: None if 6 < j < 22 and i % 15 > 2 else (244, 246, 246))
    back = m.region(46, 36, lambda i, j: None if 16 < i < 30 and j > 4 else (120, 160, 178) if 8 < j < 20 and (3 < i < 13 or 33 < i < 43) else (240, 242, 242))
    for d in (0, 1.2):
        m.quad("scafo", "cabina", [(w, y1, -26 + d), (-w, y1, -26 + d), (-w, y0, -40 + d), (w, y0, -40 + d)], [front.at(0, 0), front.at(1, 0), front.at(1, 1), front.at(0, 1)], towards=(0, 36, -999 if d == 0 else 999))
        m.quad("scafo", "cabina", [(-w, y1, 50 - d), (w, y1, 50 - d), (w, y0, 50 - d), (-w, y0, 50 - d)], [back.at(0, 0), back.at(1, 0), back.at(1, 1), back.at(0, 1)], towards=(0, 36, 999 if d == 0 else -999))
    m.bone("vetri", (0, 0, 0), "scafo")
    pane = m.region(16, 16, lambda i, j: (206, 226, 232, 118) if i + j in (12, 13) else (112, 152, 172, 92), 0)
    for s in (1, -1):
        m.quad("vetri", "vetro", [(s * (w - 0.6), 45, 48), (s * (w - 0.6), 45, -30), (s * (w - 0.6), 31, -34), (s * (w - 0.6), 31, 48)], [pane.at(0, 0), pane.at(1, 0), pane.at(1, 1), pane.at(0, 1)], towards=(s * 999, 36, 0))
    m.quad("vetri", "vetro", [(w - 1, 48, -27.8), (1 - w, 48, -27.8), (1 - w, 31, -34.6), (w - 1, 31, -34.6)], [pane.at(0, 0), pane.at(1, 0), pane.at(1, 1), pane.at(0, 1)], towards=(0, 36, -999))
    roof = m.region(40, 50, lambda i, j: orange if 14 <= i < 26 and 8 < j < 42 else shade((238, 240, 240), 0.96 if (i + j) % 9 == 0 else 1.0))
    m.quad("scafo", "tetto", [(w + 2, y1 + 2, -31), (-w - 2, y1 + 2, -31), (-w - 2, y1 + 2, 53), (w + 2, y1 + 2, 53)], [roof.at(0, 0), roof.at(1, 0), roof.at(1, 1), roof.at(0, 1)], towards=(0, 999, 0))
    m.quad("scafo", "tetto", [(w + 2, y1, -31), (-w - 2, y1, -31), (-w - 2, y1, 53), (w + 2, y1, 53)], [steel.middle()] * 4, towards=(0, -999, 0))
    for a, b in (((w + 2, -31), (w + 2, 53)), ((-w - 2, -31), (-w - 2, 53)), ((w + 2, -31), (-w - 2, -31)), ((w + 2, 53), (-w - 2, 53))):
        m.quad("scafo", "tetto", [(a[0], y1 + 2, a[1]), (b[0], y1 + 2, b[1]), (b[0], y1, b[1]), (a[0], y1, a[1])], [white.middle()] * 4, inside=(0, y1 + 1, 10))
    m.box("scafo", "consolle", (-18, 18, -32), (36, 14, 9), lambda s, i, j, wd, h: (54, 62, 70) if s != "up" else (72, 214, 160, 254) if 8 < i < 14 and 2 < j < 7 else (40, 46, 52))
    # the arch with what turns and what flashes, the lamp that looks for people
    for s in (1, -1):
        asta(m, "scafo", "arco", [(s * 18, y1 + 2, 34), (s * 15, y1 + 20, 40), (0, y1 + 22, 40)], 1.5, white, 6)
    m.bone("radar", (0, y1 + 26, 40), "scafo"), m.box("radar", "antenna_radar", (-13, y1 + 24.6, 38.4), (26, 3, 3), lambda side_, i, j, wd, h: (236, 238, 238) if j < 2 else (60, 66, 74)), m.box("scafo", "piede_radar", (-3, y1 + 21, 37), (6, 4, 6), lambda *_: (214, 218, 218))
    for q, x in enumerate((-16, 10)):
        m.bone("lampo_%d" % q, (x + 3, y1 + 4, -10), "scafo"), m.box("lampo_%d" % q, "lampeggiante_%d" % q, (x, y1 + 2, -13), (6, 5, 6), lambda *_: (60, 130, 240, 254))
    tornio(m, "scafo", "faro", (0, y1 + 8, -20), (0, 0, -1), [(0, 1.6), (2, 3.6), (7, 4.2)], 10, dark, (dark, m.where.setdefault("lampada", m.swatch(LAMP)))), asta(m, "scafo", "faro_piede", [(0, y1 + 2, -20), (0, y1 + 6, -20)], 1.0, steel, 5)
    # behind: the ring, the two life rings, a rolled stretcher, the bitt one tows from, the flag
    for s in (1, -1):
        salvagente(m, "scafo", (s * (w + 1.6), 40, 58 - 40), 6.4, (s, 0, 0))
    tornio(m, "scafo", "gancio", (0, 18, 74), (0, 1, 0), [(0, 3.4), (12, 3.0), (12.4, 5), (15, 5)], 10, dark, (None, dark))
    m.box("scafo", "cassa", (-26, 18, 58), (14, 10, 20), lambda s, i, j, wd, h: orange if s == "up" else (232, 234, 234)), m.box("scafo", "motore", (-16, 18, 92), (32, 9, 20), lambda s, i, j, wd, h: (206, 212, 212) if s != "up" else (150, 160, 164) if (i + j) % 5 else (90, 100, 106))
    asta(m, "scafo", "asta_poppa", [(20, 20, 112), (20, 56, 116)], 0.8, white, 6)
    for q, c in enumerate(((44, 138, 75), (242, 240, 232), (196, 52, 45))):
        cloth = m.swatch(c)
        four = [(20 + math.sin(q) * 0.8, 55 - q * 1.2, 116.4 + 7 * q), (20 + math.sin(q + 1) * 0.8, 55 - (q + 1) * 1.2, 123.4 + 7 * q), (20 + math.sin(q + 1) * 0.8, 41 - (q + 1) * 1.4, 123.4 + 7 * q), (20 + math.sin(q) * 0.8, 41 - q * 1.4, 116.4 + 7 * q)]
        for way in (99, -99):
            m.quad("scafo", "bandiera", four, [cloth.middle()] * 4, towards=(way, 48, 120))
    navy = (36, 48, 78)
    uomo(m, "scafo", "timoniere", (8, 18, -12), navy, navy, CAPELLI[1], PELLI[0], "in_piedi", 0, (240, 242, 242))
    uomo(m, "scafo", "marinaio", (12, 18, 72), navy, navy, CAPELLI[0], PELLI[2], "in_piedi", 40, (240, 242, 242))
    return m


def gommone_fermo(colour, k):
    """A hired rubber boat, five metres and a half, whose engine has gone quiet: a father who tries it again, two who call with their arms up."""
    m = Mesh(2693, 256, 256, 0.012)
    m.bone("body", (0, 0, 0))
    tube = m.region(40, 8, lambda i, j: (214, 218, 216) if j != 5 else (64, 120, 168))
    way = [(16.5, 5.4, 44), (16.5, 5.4, 10), (16.2, 5.6, -14), (13, 6.8, -32), (6.4, 8.6, -42), (0, 9.4, -44)]
    for s in (1, -1):
        asta(m, "body", "tubolare", [(x * s, y, z) for x, y, z in way], [5.0, 5.2, 5.2, 5.0, 4.6, 4.4], tube, 10)
    floor = m.region(20, 40, lambda i, j: shade((92, 104, 112), 0.95 if (i + j) % 5 == 0 else 1.0))
    m.quad("body", "pagliolo", [(13, 2.4, 40), (-13, 2.4, 40), (-9, 3.4, -30), (9, 3.4, -30)], [floor.at(0, 1), floor.at(1, 1), floor.at(1, 0), floor.at(0, 0)], towards=(0, 999, 0))
    m.quad("body", "specchio", [(13, 12, 40), (-13, 12, 40), (-11, -3, 40), (11, -3, 40)], [m.swatch((196, 200, 198)).middle()] * 4, towards=(0, 4, 999)), m.quad("body", "specchio", [(13, 12, 39), (-13, 12, 39), (-11, -3, 39), (11, -3, 39)], [m.where.setdefault("grigio", m.swatch((160, 166, 166))).middle()] * 4, towards=(0, 4, -999))
    m.box("body", "motore", (-3.4, 6, 40), (7, 15, 9), lambda s, i, j, w, h: (40, 44, 50) if j > 2 else (224, 228, 228)), m.box("body", "gambo", (-1.4, -9, 42), (3, 15, 4), lambda *_: (54, 58, 64))
    m.box("body", "panca", (-11, 7, 4), (22, 2, 7), lambda *_: (226, 228, 222)), m.box("body", "borsa_frigo", (-9, 3, -22), (9, 7, 8), lambda s, i, j, w, h: (236, 238, 236) if j < 2 else (62, 140, 196)), m.box("body", "asciugamano", (2, 9.2, 5), (8, 1, 6), lambda s, i, j, w, h: (240, 120, 96) if (i // 2) % 2 else (248, 240, 220))
    uomo(m, "body", "padre", (0, 3, 27), (228, 226, 214), (62, 92, 140), CAPELLI[0], PELLI[1], "in_piedi", 180)
    uomo(m, "body", "madre", (-6, 9, 9), (230, 120, 104), (70, 128, 136), CAPELLI[1], PELLI[0], "siede", 0)
    uomo(m, "body", "figlia", (4, 3.4, -13), (246, 206, 96), (98, 160, 120), CAPELLI[2], PELLI[2], "chiama", 0, (250, 248, 240))
    return m


def surf(colour, k):
    """A windsurfer too tired to pull the sail up again, sitting on the board with an arm in the air; the sail lies on the water."""
    m = Mesh(2694, 256, 256, 0.012)
    m.bone("body", (0, 0, 0))
    board = m.region(24, 90, lambda i, j: (240, 120, 70) if j < 16 or j > 78 else (62, 170, 176) if 9 < i < 14 else (246, 246, 240))
    outline = [(0, -44), (5, -40), (9, -26), (10, 0), (9, 26), (6, 40), (0, 43)]
    for a, b in zip(outline, outline[1:]):
        for s in (1, -1):
            pts = [(s * a[0], 2.2, a[1]), (0, 2.6, a[1]), (0, 2.6, b[1]), (s * b[0], 2.2, b[1])]
            m.quad("body", "tavola", pts, [board.at(0.5 + p[0] / 22, (p[2] + 45) / 90) for p in pts], towards=(0, 999, 0))
            m.quad("body", "bordo", [(s * a[0], 2.2, a[1]), (s * b[0], 2.2, b[1]), (s * b[0] * 0.8, -1, b[1]), (s * a[0] * 0.8, -1, a[1])], [board.at(0.9, 0.5)] * 4, inside=(0, 0, (a[1] + b[1]) / 2))
    sail = m.region(48, 60, lambda i, j: (232, 90, 76) if (i + j) % 21 < 6 else (250, 214, 96) if j > 40 else (244, 246, 244))
    mast = [(0, 2.6, -4), (34, 0.9, -12), (70, 0.5, -8)]
    for a, b, c, d in (((2, 2.0, -4), (36, 1.0, -13), (40, 0.8, 24), (4, 1.2, 28)), ((36, 1.0, -13), (71, 0.6, -8), (66, 0.5, 10), (40, 0.8, 24))):
        four = [a, b, c, d]
        for way in (1, -1):
            m.quad("body", "vela", [(p[0], p[1] + 0.05 * way, p[2]) for p in four], [sail.at(p[0] / 72, (p[2] + 14) / 44) for p in four], towards=(30, 999 * way, 0))
    asta(m, "body", "albero", mast, [0.9, 0.7, 0.4], m.swatch((44, 48, 54)), 6), asta(m, "body", "boma", [(8, 2.4, -6), (24, 2.2, 6), (42, 1.6, 14)], 0.6, m.swatch((70, 76, 84)), 5)
    uomo(m, "body", "surfista", (0, 3, 10), (30, 34, 42), (30, 34, 42), CAPELLI[2], PELLI[1], "siede_saluta", 0)
    return m


def tartaruga(colour, k):
    """A big loggerhead that cannot go down any more: a piece of old net round a flipper and a plastic crate that floats behind her."""
    m = Mesh(2695, 256, 256, 0.014)
    m.bone("body", (0, 0, 0))
    shell = m.region(48, 48, lambda i, j: shade((134, 92, 54), 0.7 if (i % 12 in (0, 1)) or (j % 10 in (0, 1)) else 1.0 + 0.12 * math.sin(i * 0.7 + j)))
    rings = [[(8.6 * f * math.cos(t), 1.6 + up, 11.2 * f * math.sin(t)) for t in (q * math.pi / 8 for q in range(17))] for f, up in ((1.0, 0), (0.93, 2.0), (0.7, 3.8), (0.36, 4.9), (0.02, 5.2))]
    for a, b in zip(rings, rings[1:]):
        m.grid("body", "guscio", [a, b], lambda p, r, c: shell.at(0.5 + p[0] / 18, 0.5 + p[2] / 24), inside=(0, 0, 0))
    skin = m.region(16, 16, lambda i, j: (206, 176, 118) if (i * 3 + j * 5) % 7 else (150, 110, 66))
    palla(m, "body", "testa", (0, 2.4, -14.6), 3.0, skin, 8, 0.85)
    asta(m, "body", "collo", [(0, 1.8, -10), (0, 2.2, -13)], 2.0, skin, 7)
    for s in (1, -1):
        m.bone("pinna_%s" % ("destra" if s > 0 else "sinistra"), (s * 7, 1.4, -7), "body")
        for way in (1, -1):
            m.quad("pinna_%s" % ("destra" if s > 0 else "sinistra"), "pinna", [(s * 6, 1.4 + 0.1 * way, -9.6), (s * 17, 0.9 + 0.1 * way, -6), (s * 19.4, 0.8 + 0.1 * way, 1), (s * 7, 1.4 + 0.1 * way, -4)], [skin.at(0, 0), skin.at(1, 0), skin.at(1, 1), skin.at(0, 1)], towards=(s * 10, 999 * way, 0))
            m.quad("body", "zampa", [(s * 5, 1.2 + 0.1 * way, 8), (s * 9.6, 0.9 + 0.1 * way, 12), (s * 7.4, 0.9 + 0.1 * way, 15), (s * 3, 1.2 + 0.1 * way, 10.6)], [skin.at(0, 0), skin.at(1, 0), skin.at(1, 1), skin.at(0, 1)], towards=(s * 6, 999 * way, 12))
    net = m.region(32, 32, lambda i, j: (70, 150, 120) if i % 4 == 0 or j % 4 == 0 else None)
    for way in (1, -1):
        m.quad("body", "rete", [(9, 2.6 + 0.06 * way, -11), (22, 1.0 + 0.06 * way, -5), (26, 0.9 + 0.06 * way, 14), (8, 2.8 + 0.06 * way, 6)], [net.at(0, 0), net.at(1, 0), net.at(1, 1), net.at(0, 1)], towards=(16, 999 * way, 0))
    m.box("body", "cassetta", (17, -2, 11), (12, 6, 9), lambda s, i, j, w, h: None if s != "down" and s != "up" and (i % 3 == 1 and 0 < j < h - 1) else (66, 124, 176) if s != "up" else None)
    asta(m, "body", "cima", [(12, 1.2, -4), (18, 0.8, 6), (20, 1.6, 12)], 0.35, m.swatch((226, 190, 72)), 4)
    return m


def battello(colour, k):
    """The grey boat of who learns to have a tiller in the hand (phase 28 [FA-49]): the same hull as the dinghy of the fire brigade, with another name on its sides and other colours."""
    import mezzi_vvf as vvf
    name, vvf.NAME = vvf.NAME, "BATTELLO SCUOLA"
    try:
        return vvf.gommone("#66747E", k)
    finally:
        vvf.NAME = name


def boa_persa(colour, k):
    """A yellow buoy of a bathing beach that has broken its chain and goes where the wind goes, with a cormorant on it."""
    m = Mesh(2696, 128, 128, 0.012)
    m.bone("body", (0, 0, 0))
    yellow, dark = m.region(32, 24, lambda i, j: (240, 192, 44) if j not in (8, 9) else (60, 64, 70)), m.swatch((44, 48, 54))
    tornio(m, "body", "boa", (0, -8, 0), (0, 1, 0), [(0, 6), (4, 12), (12, 13), (16, 11), (22, 4.4), (41, 3.2)], 14, yellow, (dark, dark))
    m.box("body", "croce_a", (-7, 32, -1), (14, 3, 2), lambda *_: (240, 192, 44))
    asta(m, "body", "catena", [(0, -8, 0), (3, -12, 2), (9, -12.6, 4)], 0.8, dark, 5)
    bird = m.swatch((34, 38, 44))
    tornio(m, "body", "cormorano", (0, 35, 1), (0, 1, -0.25), [(0, 0.6), (2, 2.4), (7, 2.8), (11, 1.4), (15, 1.1)], 8, bird, (bird, bird)), palla(m, "body", "cormorano_testa", (0, 50.4, -3), 1.6, bird, 7), asta(m, "body", "cormorano_becco", [(0, 50.4, -4), (0, 49.8, -8)], 0.5, m.swatch((214, 170, 84)), 5)
    for s in (1, -1):  # it dries its wings
        for way in (1, -1):
            m.quad("body", "cormorano_ala", [(s * 2, 45, 1 + 0.06 * way), (s * 11, 47, 2 + 0.06 * way), (s * 9, 39, 2.4 + 0.06 * way), (s * 2.2, 38, 1.4 + 0.06 * way)], [bird.middle()] * 4, towards=(s * 6, 42, 999 * way))
    return m


if __name__ == "__main__":
    scrivi_pianta()
