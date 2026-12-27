#!/usr/bin/env python3
"""
The pieces that no box can say, made of free faces (phase 15 [NC2-24, NC3-217, 219, 221, 222, 223], and the round things of the house and of the shops [NC3-220, 238]): heaps, boulders, nets, tanks, the
coffee machine, the umbrellas, the billiard table with its five pins, the punch bag, the leaves. Their boxes stay in Blockbench as they were: they are what one holds in the hand, and what one sees from
far away in the previews.

    python tools/gen_facce.py [name ...]                 the faces, the sheets, the projects through the MCP of Blockbench; then python -P -E tools/sync_arredi.py
    python tools/gen_facce.py --foglio out.png [name ...]  only a picture of them
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arredi_interni as interni  # noqa: E402
from blockbench_mcp import Mcp  # noqa: E402
from entita_bb import hexc, mix  # noqa: E402
from facce_bb import Cosa, foglio, quadrato  # noqa: E402
from gen_statue import lerp, smooth  # noqa: E402

TAU = 2 * math.pi
STEEL, DARK, BRASS, WOOD, WHITE = ("#6F787D", "#E6EBEC"), ("#15181B", "#4A5157"), ("#7A5A1E", "#F2D37E"), ("#4E3019", "#A8743F"), ("#A7ABA8", "#FBFBF8")
CERAMIC, RUBBER, TERRACOTTA = ("#B9BEBE", "#FFFFFF"), ("#1B1C1F", "#3E4247"), ("#8A4528", "#D9875C")


# ------------------------------------------------------------------ heaps

def cumulo(s, group, at, big, high, seed, rings=6, sides=14, rough=0.12, steep=1.35, lit=0.72):
    """A heap: a cone that has slid, no two sides alike."""
    r = random.Random(seed)
    waves = [(r.uniform(0, TAU), r.choice((2, 3, 4)), r.uniform(0.4, 1)) for _ in range(3)]
    rows = []
    for i in range(rings + 1):
        q = 1 - i / rings
        ring = []
        for k in range(sides):
            t = TAU * (k + 0.5 * (i % 2)) / sides
            wave = sum(a * math.sin(n * t + p + 2 * q) for p, n, a in waves) / 3
            far = big * q * (1 + rough * wave + r.uniform(-0.05, 0.05)) if q > 0 else 0.05
            y = 0 if i == 0 else high * (1 - q ** steep) * (1 + 0.05 * wave) + r.uniform(-0.2, 0.2)
            ring.append((at[0] + far * math.cos(t), max(0, y), at[1] + far * math.sin(t)))
        rows.append(ring)
    tones = [[lit + r.uniform(-0.16, 0.2) - 0.1 * (1 - i / rings) for _ in range(sides)] for i in range(rings + 1)]
    s.skin(group, rows, lambda i, c: tones[i][c % sides])
    return rows


def sale(seed):
    def make():
        s = Cosa(8300 + seed).mat("sale", "#A9B8C2", "#FFFFFF", 0.02)
        r = random.Random(seed)
        cumulo(s, "mucchio", (8 + r.uniform(-0.4, 0.4), 8), 6.9, 8.6 + r.uniform(-0.8, 0.5), seed)
        for _ in range(5):
            t, d = r.uniform(0, TAU), r.uniform(5.2, 6.9)
            s.palla("grumo", (8 + d * math.cos(t), 0.4, 8 + d * math.sin(t)), r.uniform(0.6, 1.0), 6, 3, (1, 0.8, 1), 0.8)
        return s
    return make


def masso(seed, dark="#6E604A", light="#D8C9A8"):
    def make():
        s = Cosa(8320 + seed).mat("pietra", dark, light, 0.06)
        r = random.Random(40 + seed)
        cuts = []
        for _ in range(7):
            t, v = r.uniform(0, TAU), r.uniform(-0.2, 1.2)
            cuts.append(((math.cos(v) * math.cos(t), math.sin(v), math.cos(v) * math.sin(t)), r.uniform(4.6, 6.2)))
        sides, rings = 11, 7
        rows = []
        for i in range(rings + 1):
            v = -0.62 + (math.pi / 2 + 0.62) * i / rings
            ring = []
            for k in range(sides):
                t = TAU * (k + 0.5 * (i % 2)) / sides
                n = (math.cos(v) * math.cos(t), math.sin(v), math.cos(v) * math.sin(t))
                far = 7.0 * (1 + 0.07 * math.sin(3 * t + 2 * v + seed) + 0.05 * math.sin(5 * t - 3 * v + 2 * seed))
                for c, d in cuts:  # broken off flat
                    q = sum(a * b for a, b in zip(n, c))
                    if q > 0.2:
                        far = min(far, d / q)
                ring.append((8 + n[0] * far, max(0, 4.0 + n[1] * far * 1.05), 8 + n[2] * far))
            rows.append(ring)
        tones = [[0.35 + 0.42 * i / rings + r.uniform(-0.14, 0.16) for _ in range(sides)] for i in range(rings + 1)]
        s.skin("masso", rows, lambda i, c: tones[i][c % sides], (8, 3.4, 8))
        for k in range(3):
            t = r.uniform(0, TAU)
            s.palla("scheggia", (8 + 6.8 * math.cos(t), 0.6, 8 + 6.8 * math.sin(t)), r.uniform(0.7, 1.2), 5, 3, (1.1, 0.8, 0.9), lambda a, b: 0.55 + 0.1 * (b % 3))
        return s
    return make


def rete(seed):
    def make():
        s = Cosa(8340 + seed)
        s.mat("rete", "#12352B", "#4C9A7A", 0.10)
        s.mat("corda", "#7E6A44", "#D8C390").mat("sughero", "#B5521C", "#FF9A55").mat("piombo", "#3E4448", "#8C9498")
        # the net: one draws its meshes once and lays them over the heap from above
        g, d = hexc("#4F9F80"), hexc("#17402F")
        net = s.region(40, 40, lambda i, j: g if (i + j) % 5 == 0 or (i - j) % 5 == 0 else d, 0.08)
        r = random.Random(70 + seed)
        s.di("rete")
        rows = cumulo(s, "rete", (8, 8), 7.0, 5.6, 90 + seed, 5, 13, 0.2, 1.1)
        for n, (b, grp, pts, _) in enumerate(s.quads):
            s.quads[n] = (b, grp, pts, [net.at((p[0] - 0.5) / 15, (p[2] - 0.5) / 15) for p in pts])
        # folds that stand out, the line with its corks, the end of the rope
        for k in range(3):
            t0, far = r.uniform(0, TAU), r.uniform(2.4, 4.6)
            s.di("rete").tubo("piega", [(8 + far * math.cos(t0 + q * 0.55), 6.4 - far * 0.72 + 0.3 * math.sin(3 * q), 8 + far * math.sin(t0 + q * 0.55), 0.55 - 0.05 * abs(q - 2)) for q in range(5)], sides=5, lit=0.8)
        path = [(8 + lerp(6.4, 1.2, q / 13) * math.cos(0.9 * q + seed), 0.7 + 5.2 * (1 - (lerp(6.4, 1.2, q / 13) / 6.7) ** 1.1), 8 + lerp(6.4, 1.2, q / 13) * math.sin(0.9 * q + seed)) for q in range(14)]
        s.di("corda").tubo("corda", path, 0.18, 4, 0.7)
        for q in range(1, 13, 2):
            s.di("sughero").palla("sughero", (path[q][0], path[q][1] + 0.35, path[q][2]), 0.85, 7, 4, (1.15, 0.8, 1), 0.7)
        s.di("corda").anello("matassa", (11.6, 1.1, 12.0), 1.7, 0.42, sides=12, tube=5)
        s.di("corda").anello("matassa", (11.7, 1.8, 11.9), 1.5, 0.4, sides=12, tube=5)
        return s
    return make


# ------------------------------------------------------------------ on the roofs, at the bar, on the boats

def serbatoio():
    """A tank on a roof: there is one on nearly every house, so it is made with few faces; its hoops are drawn."""
    s = Cosa(8360, 32, 64).mat("telaio", *DARK, high=4).mat("bianco", "#8F989A", "#F4F5F2", high=4).mat("blu", "#1D4C86", "#6FA6DE", high=4)
    hoops = s.region(8, 24, lambda i, j: mix(hexc("#F4F5F2"), hexc("#9AA2A4"), 0.75 if j % 5 == 4 else 0.35 if j % 5 == 0 else 0.1 + 0.02 * j), 0.02)
    n = 10
    for k in range(n):
        a, b = TAU * (k + 0.5) / n, TAU * (k + 1.5) / n
        p = [(8 + 6.8 * math.cos(v), y, 8 + 6.8 * math.sin(v)) for v, y in ((a, 2.6), (b, 2.6), (b, 13.2), (a, 13.2))]
        s.quad("statua", "corpo", p, [hoops.at(0, 1), hoops.at(1, 1), hoops.at(1, 0), hoops.at(0, 0)], (8, 8, 8))
    s.di("bianco").giro("corpo", (8, 8), [(13.2, 6.8), (14.2, 5.0), (14.5, 3.0)], n)
    s.giro("corpo", (8, 8), [(2.2, 5.8), (2.6, 6.8)], n, lit=0.3)
    s.di("blu").giro("coperchio", (8, 8), [(14.3, 3.3), (15.3, 3.2), (15.9, 1.2)], 8, caps=(False, True))
    s.di("telaio")
    for x, z in ((3.4, 3.4), (12.6, 3.4), (3.4, 12.6), (12.6, 12.6)):
        s.tubo("piede", [(x, 0, z), (x, 2.8, z)], 0.75, 4)
    s.di("bianco").tubo("tubo", [(2.4, 13.0, 12.0), (0.9, 11.6, 13.2), (0.9, 0, 13.2)], 0.5, 4)
    return s


def caffettiera():
    """The lever machine of the bars: the boiler lying down, the brass dome, two groups with their levers, the cups that keep warm on top."""
    s = Cosa(8370).mat("cromo", "#59636A", "#F6F9FA", 0.015).mat("ottone", *BRASS).mat("rosso", "#6E1414", "#D9453B").mat("nero", *DARK).mat("tazza", *CERAMIC)
    face = s.region(12, 12, lambda i, j: None if math.hypot(i - 5.5, j - 5.5) > 6 else hexc("#20242A") if math.hypot(i - 5.5, j - 5.5) > 5 else hexc("#C23A2C") if abs((i - 5.5) + (j - 5.5)) < 0.9 and i <= 6 else hexc("#33383D") if math.hypot(i - 5.5, j - 5.5) > 4.2 and (i + j) % 3 == 0 else hexc("#F4F1E4"), 0)
    for x in (3.4, 12.6):
        for z in (5, 12):
            s.di("nero").giro("piedino", (x, z), [(0, 0.7), (1.0, 0.6)], 6)
    s.di("cromo").scatola("base", (2.3, 0.9, 3.8), (13.7, 2.3, 13.4), 0.6, 0.35)
    s.di("nero")
    for k in range(6):  # the grate where the drops go
        s.scatola("griglia", (3.0 + 1.75 * k, 2.3, 4.2), (4.2 + 1.75 * k, 2.55, 8.0), 0.5)
    # the boiler: a barrel lying from side to side, its red heads
    s.di("cromo").tubo("caldaia", [(2.5, 6.6, 9.8, 2.9), (3.4, 6.6, 9.8, 3.2), (12.6, 6.6, 9.8, 3.2), (13.5, 6.6, 9.8, 2.9)], sides=14, lit=lambda r, c: 0.5 + 0.4 * (c % 3 == 0))
    s.di("rosso")
    for x in (2.2, 13.8):
        s.tubo("testata", [(x - 0.25, 6.6, 9.8, 2.7), (x + 0.25, 6.6, 9.8, 2.7)], sides=14)
    s.di("ottone")
    for x in (3.3, 12.7):
        s.anello("cerchio", (x, 6.6, 9.8), 3.25, 0.18, "x", 14, 4)
    s.di("cromo").scatola("montante", (4.2, 2.3, 9.4), (11.8, 4.4, 12.4), 0.45, 0.2)
    s.di("rosso").scatola("fascia", (2.8, 6.0, 6.2), (13.2, 7.4, 6.8), 0.7, 0.2)
    # the tray for the cups, its rail
    s.di("cromo").scatola("ripiano", (2.6, 9.6, 6.8), (13.4, 10.1, 13.2), 0.75, 0.15)
    for z in (6.9, 13.1):
        s.di("ottone").tubo("ringhiera", [(2.7, 10.9, z), (13.3, 10.9, z)], 0.14, 4)
    r = random.Random(3)
    for x, z in ((3.7, 8.0), (3.8, 10.2), (3.7, 12.2), (12.3, 8.1), (12.2, 10.1), (12.4, 12.1)):
        s.di("tazza").giro("tazzina", (x, z), [(10.1, 0.95), (11.3, 0.6), (11.35, 0.62)], 8, caps=(False, True), turn=r.uniform(0, 1))
    # the dome, and the ball on it
    s.di("ottone").giro("cupola", (8, 10), [(10.1, 2.9), (10.6, 3.0), (11.0, 2.7), (12.4, 2.4), (13.6, 1.6), (14.3, 0.7), (14.7, 0.4), (15.0, 0.7), (15.5, 0.7), (15.9, 0.2)], 12, lambda y, t: 0.03 * math.cos(6 * t))
    for x in (5.3, 10.7):
        s.di("ottone").giro("gruppo", (x, 5.2), [(4.4, 1.0), (5.0, 1.25), (6.8, 1.25), (7.6, 0.9), (9.4, 0.8), (9.8, 0.5)], 10, caps=(True, True))
        s.di("cromo").giro("filtro", (x, 5.2), [(3.7, 0.8), (4.4, 1.15)], 10, caps=(True, False))
        s.di("nero").tubo("manico", [(x, 4.1, 4.2, 0.3), (x, 4.0, 2.6, 0.42), (x, 3.7, 1.0, 0.5)], sides=6)
        lean = -0.5 if x < 8 else 0.6
        s.di("cromo").tubo("leva", [(x, 9.2, 5.0, 0.25), (x + lean * 0.4, 11.6, 4.2, 0.25), (x + lean, 14.4, 3.0, 0.25)], sides=5)
        s.di("nero").palla("pomello", (x + lean * 1.05, 14.9, 2.8), 0.75, 8, 5, (1, 1.25, 1))
        s.di("tazza").giro("tazzina", (x, 5.2), [(2.55, 0.5), (3.4, 0.8), (3.45, 0.7), (2.9, 0.5)], 8)
    s.pannello("manometro", [(9.1, 8.9, 6.4), (6.9, 8.9, 6.4), (6.9, 6.9, 6.1), (9.1, 6.9, 6.1)], face)
    return s


def lampara():
    s = Cosa(8380).mat("ottone", *BRASS).mat("vetro", "#F2D98C", "#FFFBE6", 0.01).mat("latta", "#5C666B", "#DDE4E5")
    s.di("ottone").giro("vetroX", (8, 8), [(0, 3.2), (0.5, 3.5), (2.9, 3.5), (3.6, 2.6), (4.0, 1.4), (4.6, 1.5), (4.9, 2.2)], 12, caps=(True, True))
    s.tubo("pompa", [(8, 2.4, 11.2), (8, 2.4, 12.4)], 0.5, 6)
    s.di("vetro", 15).giro("vetro", (8, 8), [(4.9, 1.9), (6.0, 2.5), (7.6, 2.5), (9.0, 1.8)], 10)
    s.di("ottone")
    for k in range(4):
        t = math.pi / 4 + k * math.pi / 2
        s.tubo("gabbia", [(8 + 2.3 * math.cos(t), 4.8, 8 + 2.3 * math.sin(t)), (8 + 2.9 * math.cos(t), 6.8, 8 + 2.9 * math.sin(t)), (8 + 2.2 * math.cos(t), 9.1, 8 + 2.2 * math.sin(t))], 0.13, 4)
    s.giro("cappello", (8, 8), [(8.9, 5.0), (9.2, 5.0), (10.2, 3.2), (11.0, 1.8), (11.8, 1.5), (12.4, 0.8)], 14, caps=(True, True))
    s.anello("manico", (8, 12.6, 8), 1.7, 0.18, "z", 12, 4, first=0, last=math.pi)
    s.di("latta")
    n = 8
    for k in range(n):  # the bent tin behind it, that throws the light on the water
        a, b = [math.pi * (0.16 + 0.68 * (k + q) / n) for q in (0, 1)]
        p = [(8 + 5.4 * math.cos(v), y, 8 + 5.0 * math.sin(v)) for v, y in ((a, 3.6), (b, 3.6), (b, 9.0), (a, 9.0))]
        s.doppio("riflettore", p, 0.85, 0.5)
    return s


# ------------------------------------------------------------------ the doors and the balconies

def meloni():
    s = Cosa(8390).mat("melone", "#A97A14", "#FFE78A").mat("corda", "#6E5B3A", "#D6C08C").mat("gambo", "#4B5A22", "#93A64E").mat("chiodo", *DARK)
    s.di("chiodo").tubo("chiodo", [(8, 14.9, 16), (8, 15.1, 13.4)], 0.22, 5)
    s.di("corda").tubo("corda", [(8, 15.0, 13.6), (7.9, 12, 13.2), (8, 10.4, 13)], 0.2, 5)
    for k, (x, y, z, big) in enumerate(((6.1, 6.0, 12.4, 2.5), (10.2, 6.6, 12.8, 2.3), (8.2, 3.2, 12.0, 2.2))):
        s.di("melone").giro("melone", (x, z), [(y - big * 1.25, 0.2), (y - big * 1.12, big * 0.5), (y - big * 0.7, big * 0.86), (y, big), (y + big * 0.7, big * 0.84), (y + big * 1.1, big * 0.46), (y + big * 1.22, 0.2)], 12,
                              lambda q, t: 0.03 * math.cos(9 * t), lambda r, c: 0.6 + 0.12 * math.sin(c * 2.4 + r))
        s.di("gambo").tubo("gambo", [(x, y + big * 1.2, z, 0.34), (x + 0.2, y + big * 1.45, z, 0.2)], sides=5)
        s.di("corda").tubo("corda", [(8, 10.6, 13), (x + (8 - x) * 0.3, y + big * 1.9, z), (x, y + big * 1.3, z)], 0.16, 4)
        for side in (-1, 1):  # the net it hangs in
            for j in range(3):
                path = []
                for q in range(6):
                    v = -math.pi / 2 + math.pi * q / 5
                    t = TAU * j / 3 + side * 0.9 * (v + 1.5) + (k * 0.7)
                    path.append((x + 1.05 * big * math.cos(v) * math.cos(t), y + 1.26 * big * math.sin(v), z + 1.05 * big * math.cos(v) * math.sin(t)))
                s.tubo("rete", path, 0.1, 3, 0.75)
    return s


def alloro():
    s = Cosa(8400).mat("alloro", "#1E3F1C", "#74A24F").mat("rosso", "#7E1417", "#E2463F").mat("legno", "#4A3420", "#8E6B45").mat("bacca", "#17181D", "#4A4E5C")
    r = random.Random(12)
    twigs = [[(8, 1.2, 15.4), (7.7, 5, 14.9), (7.9, 9.4, 14.7), (8.4, 13.0, 14.9)], [(8, 2.4, 15.2), (5.8, 5.6, 14.7), (4.6, 9.0, 14.6)], [(8, 2.2, 15.2), (10.4, 5.2, 14.7), (11.6, 8.6, 14.6)]]
    for path in twigs:
        s.di("legno").tubo("ramo", path, 0.22, 4)
        for q in range(1, 13):
            t = q / 12 * (len(path) - 1)
            i = min(len(path) - 2, int(t))
            p = [lerp(a, b, t - i) for a, b in zip(path[i], path[i + 1])]
            d = [b - a for a, b in zip(path[i], path[i + 1])]
            side = 1 if q % 2 else -1
            way = (side * 1.15 + r.uniform(-0.3, 0.3), d[1] * 0.28 + r.uniform(-0.3, 0.4), -0.35 + r.uniform(-0.25, 0.2))
            s.di("alloro").foglia("foglia", p, way, (0, 0.3, -1), r.uniform(2.7, 3.6), r.uniform(1.0, 1.35), 0.3, 0.62 + r.uniform(-0.1, 0.16))
        s.di("alloro").foglia("foglia", path[-1], (path[-1][0] - path[-2][0], 3, -0.4), (0, 0, -1), 3.0, 1.2, 0.2, 0.72)
    for x, y in ((6.9, 6.2), (9.2, 7.4), (7.4, 10.6), (5.4, 8.0), (10.9, 7.0)):
        s.di("bacca").palla("bacca", (x, y, 13.9), 0.42, 6, 4)
    s.di("rosso")  # the bow
    s.palla("nodo", (8, 3.4, 13.7), 0.8, 7, 4, (1.1, 0.9, 0.7))
    for k in (-1, 1):
        s.tubo("fiocco", [(8, 3.4, 13.7, 0.35), (8 + 2.1 * k, 4.7, 13.5, 0.9), (8 + 3.4 * k, 4.2, 13.7, 0.85), (8 + 2.2 * k, 3.1, 13.8, 0.8), (8, 3.3, 13.8, 0.3)], sides=6, flat=0.4)
        s.doppio("nastro", [(8, 3.2, 13.8), (8 + 0.9 * k, 3.1, 13.7), (8 + 2.6 * k, 0.3, 14.0), (8 + 1.5 * k, 0.0, 14.2)], 0.7, 0.4)
    return s


def fascine():
    s = Cosa(8410).mat("ramo", "#4A3A22", "#A58B5C", 0.06).mat("verde", "#3E4F2C", "#93A66A").mat("corda", "#8A7038", "#EACB78")
    r = random.Random(21)
    for n, (cx, cy) in enumerate(((4.2, 2.9), (11.4, 2.8), (7.8, 7.3))):
        for k in range(13):
            t, d = r.uniform(0, TAU), 2.6 * math.sqrt(r.random())
            x, y = cx + d * math.cos(t), max(0.3, cy + d * math.sin(t))
            a, b = r.uniform(0.0, 1.8), r.uniform(14, 15.8)
            fat = r.uniform(0.24, 0.46)
            s.di("ramo").tubo("ramo", [(x, y, a, fat), (x + r.uniform(-0.4, 0.4), y + r.uniform(-0.3, 0.3), 8, fat * 0.9), (x + r.uniform(-1.3, 1.3), max(0.2, y + r.uniform(-0.9, 1.1)), b, fat * 0.5)], sides=4, lit=r.uniform(0.45, 0.8))
            if k % 2:
                s.di("verde").foglia("foglia", (x, y, b - 1.5), (r.uniform(-1, 1), r.uniform(0.2, 1), 0.8), (0, 1, 0), 2.0, 0.5, 0.2, 0.7)
        for z in (4.6, 10.8):
            s.di("corda").anello("legaccio", (cx, cy, z), 2.85, 0.26, "z", 10, 4)
    return s


def rovi():
    s = Cosa(8420).mat("tralcio", "#4A2A26", "#8E5A4C").mat("foglia", "#22401F", "#7FA653").mat("mora", "#160F1C", "#4B3A5E").mat("fiore", "#D9A9B8", "#FFF2F4")
    r = random.Random(33)
    for k in range(8):
        t = TAU * k / 8 + r.uniform(-0.3, 0.3)
        far, high = r.uniform(5.4, 7.6), r.uniform(4.0, 7.0)
        path = [(8 + far * q * math.cos(t + 0.25 * q), high * math.sin(math.pi * min(1, q * 0.92 + 0.04)), 8 + far * q * math.sin(t + 0.25 * q), 0.26 - 0.13 * q) for q in (0.04, 0.3, 0.55, 0.8, 1.0)]
        s.di("tralcio").tubo("tralcio", path, sides=4)
        for q in range(1, 5):
            p = path[q][:3]
            for j in range(3):
                a = t + (j - 1) * 1.1
                s.di("foglia").foglia("foglia", p, (math.cos(a), 0.35, math.sin(a)), (0, 1, 0), r.uniform(1.8, 2.6), r.uniform(1.2, 1.7), 0.35, r.uniform(0.55, 0.8))
        s.di("fiore" if k % 4 == 1 else "mora").palla("mora", (path[3][0], path[3][1] + 0.4, path[3][2]), 0.55, 6, 4, (1, 1.1, 1), lambda a, b: 0.5 + 0.3 * ((a + b) % 2))
    return s


# ------------------------------------------------------------------ under the sun

def telo(s, colours, top, rim, big, ribs, drop, valance, square=False, sag=0.35, slope=1.2):
    """The cloth of an umbrella: gores that hang a little between their ribs, the edge that waves; seen from below as well."""
    n, m = 4 if not square else 5, 4

    def at(t, q):
        a = TAU * q / ribs + (math.pi / 4 if square else 0)
        if square:  # straight sides: between two corners along the chord
            k = math.floor(q)
            f = q - k
            p0, p1 = [(math.cos(TAU * (k + e) / ribs + math.pi / 4), math.sin(TAU * (k + e) / ribs + math.pi / 4)) for e in (0, 1)]
            x, z = lerp(p0[0], p1[0], f), lerp(p0[1], p1[1], f)
        else:
            x, z = math.cos(a), math.sin(a)
        f = q - math.floor(q)
        y = top - drop * t ** slope - sag * math.sin(math.pi * f) * t * 1.6
        return 8 + big * t * x, y, 8 + big * t * z
    for g in range(ribs):
        s.di(colours[g % len(colours)])
        for i in range(m):
            for j in range(n):
                pts = [at(i / m, g + j / n * 0.9999), at(i / m, g + (j + 1) / n * 0.9999), at((i + 1) / m, g + (j + 1) / n * 0.9999), at((i + 1) / m, g + j / n * 0.9999)]
                if i == 0:
                    pts = [pts[0], pts[2], pts[3]]
                s.doppio("telo", pts, [0.62 + 0.2 * abs(j / n - 0.5) + 0.08 * (i / m)] * 4, 0.3)
        for j in range(n):
            a, b = at(1, g + j / n * 0.9999), at(1, g + (j + 1) / n * 0.9999)
            low = [valance * (1.0 if (q % 2) else 0.62) for q in (j, j + 1)]
            s.doppio("balza", [a, b, (b[0], b[1] - low[1], b[2]), (a[0], a[1] - low[0], a[2])], 0.6, 0.34)
    return at


def lido(colour):
    s = Cosa(8430).mat("colore", *colour).mat("bianco", "#C9CCC6", "#FFFFFF").mat("palo", "#8D9599", "#F4F6F6")
    s.di("palo").tubo("palo", [(8, 0, 8), (8, 39.8, 8)], 0.55, 8)
    at = telo(s, ("colore", "bianco"), 40, 0, 17.5, 8, 6.2, 2.2)
    for g in range(8):
        a, b = at(0.05, g), at(0.99, g)
        s.di("palo").tubo("stecca", [(a[0], a[1] - 0.5, a[2]), (b[0], b[1] - 0.25, b[2])], 0.13, 3, 0.45)
    s.giro("collare", (8, 8), [(33.2, 0.6), (33.4, 1.2), (34.4, 1.2), (34.6, 0.6)], 8)
    s.di("colore").giro("punta", (8, 8), [(39.7, 0.9), (40.3, 0.8), (40.9, 0.35), (41.2, 0.1)], 8)
    return s


def lido_chiuso(colour):
    s = Cosa(8430).mat("colore", *colour).mat("bianco", "#C9CCC6", "#FFFFFF").mat("palo", "#8D9599", "#F4F6F6")
    s.di("palo").tubo("palo", [(8, 0, 8), (8, 39.8, 8)], 0.55, 8)
    rows = []
    for y, r in ((17.6, 1.5), (19.4, 1.9), (25.4, 1.75), (26.6, 1.15), (27.8, 1.7), (34, 1.45), (38.6, 0.8), (39.8, 0.6)):
        rows.append([(8 + r * (1 + 0.2 * (1 if k % 2 else -1)) * math.cos(TAU * k / 16), y, 8 + r * (1 + 0.2 * (1 if k % 2 else -1)) * math.sin(TAU * k / 16)) for k in range(16)])
    for i in range(len(rows) - 1):
        for k in range(16):
            s.di("colore" if (k // 2) % 2 else "bianco")
            q = (k + 1) % 16
            s.quad("statua", "rotolo", [rows[i][k], rows[i][q], rows[i + 1][q], rows[i + 1][k]], [s.tone(0.62 + 0.16 * (k % 2), e) for e in range(4)], (8, (rows[i][0][1] + rows[i + 1][0][1]) / 2, 8))
    s.di("bianco").anello("legaccio", (8, 26.6, 8), 1.35, 0.3, sides=10, tube=4)
    s.di("colore").giro("punta", (8, 8), [(39.7, 0.9), (40.3, 0.8), (40.9, 0.35), (41.2, 0.1)], 8)
    return s


def mercato(colour):
    s = Cosa(8440).mat("colore", *colour).mat("palo", "#5E666A", "#C9D0D2").mat("base", "#4E5356", "#9BA1A3")
    s.di("base").scatola("base", (3.6, 0, 3.6), (12.4, 1.7, 12.4), 0.6, 0.4)
    s.di("palo").tubo("palo", [(8, 1.6, 8), (8, 46.2, 8)], 0.62, 8)
    s.giro("collare", (8, 8), [(1.7, 1.3), (3.2, 1.1), (3.3, 0.7)], 8)
    at = telo(s, ("colore",), 46.6, 0, 28, 4, 6.8, 2.6, True, 0.3, 1.05)
    for g in range(4):
        a, b, c = at(0.05, g), at(0.98, g), at(0.5, g)
        s.di("palo").tubo("stecca", [(a[0], a[1] - 0.5, a[2]), (b[0], b[1] - 0.3, b[2])], 0.2, 4, 0.5)
        s.tubo("puntone", [(8, 38.4, 8), (c[0], c[1] - 0.5, c[2])], 0.18, 4, 0.5)
    s.giro("collare", (8, 8), [(37.8, 1.0), (39.0, 1.0)], 8, caps=(True, True))
    s.di("colore").giro("punta", (8, 8), [(46.3, 1.1), (47.2, 0.9), (47.8, 0.2)], 8)
    return s


# ------------------------------------------------------------------ the gym, the club, the oratory

def sacco():
    s = Cosa(8450).mat("cuoio", "#5A1015", "#C93A3A").mat("nero", *DARK).mat("nastro", "#B9BBB5", "#F2F2EC").mat("catena", *STEEL)
    s.di("cuoio").giro("sacco", (8, 8), [(0.6, 1.2), (0.7, 2.9), (1.2, 3.3), (3.2, 3.4), (3.3, 3.32), (3.5, 3.4), (7.0, 3.38), (7.1, 3.3), (7.3, 3.38), (9.6, 3.35)], 14, lambda y, t: 0.012 * math.sin(5 * t + y), lambda r, c: 0.35 if r in (4, 7) else 0.64)
    s.di("nero").giro("fascia", (8, 8), [(9.6, 3.35), (9.7, 3.5), (11.0, 3.5), (11.2, 3.1), (11.3, 0.6)], 14, caps=(False, True))
    s.di("nastro").giro("nastro", (8, 8), [(4.6, 3.42), (4.7, 3.52), (5.7, 3.52), (5.8, 3.42)], 14)
    s.di("catena")
    for k in range(4):
        t = math.pi / 4 + k * math.pi / 2
        a, b = (8 + 2.9 * math.cos(t), 10.8, 8 + 2.9 * math.sin(t)), (8, 14.6, 8)
        for q in range(5):  # the links, one across the other
            c = [lerp(u, v, (q + 0.5) / 5) for u, v in zip(a, b)]
            s.anello("maglia", c, 0.42, 0.13, "x" if q % 2 else "z", 6, 3, big2=0.42)
    s.anello("anello", (8, 14.8, 8), 0.7, 0.2, "x", 10, 4)
    s.tubo("gancio", [(8, 15.3, 8), (8, 16, 8)], 0.28, 5)
    return s


def cyclette():
    s = Cosa(8460).mat("telaio", *STEEL).mat("nero", *RUBBER).mat("blu", "#16325E", "#5C8FD6").mat("rosso", "#7E1417", "#E2463F")
    face = s.region(16, 10, lambda i, j: hexc("#0F1A14") if 1 <= i <= 14 and 1 <= j <= 8 else hexc("#2B3036"), 0)
    for i in range(3):
        for j in range(5):
            s.img.putpixel((int(face.u) + 3 + 4 * i, int(face.v) + 2 + j), (120, 230, 130, 255))
    s.di("telaio")
    for z in (2.4, 13.4):
        s.di("telaio").tubo("traversa", [(4.6, 0.8, z), (11.4, 0.8, z)], 0.6, 8)
        for x in (4.4, 11.6):
            s.di("nero").tubo("tappo", [(x - 0.4, 0.8, z, 0.85), (x + 0.4, 0.8, z, 0.85)], sides=8)
    s.di("telaio").tubo("trave", [(8, 0.9, 13.2, 0.7), (8, 2.6, 9, 0.7), (8, 2.4, 6.8, 0.7), (8, 0.9, 2.6, 0.7)], sides=8)
    # the flywheel, its guard, the cranks
    s.di("nero").tubo("volano", [(7.1, 4.9, 4.9, 3.7), (8.9, 4.9, 4.9, 3.7)], sides=18)
    s.di("telaio").tubo("volano", [(6.95, 4.9, 4.9, 2.9), (9.05, 4.9, 4.9, 2.9)], sides=16, lit=0.5)
    s.di("rosso").tubo("mozzo", [(6.7, 4.9, 4.9, 0.8), (9.3, 4.9, 4.9, 0.8)], sides=8)
    s.di("blu").tubo("carter", [(6.4, 4.6, 8.8, 2.1), (7.0, 4.6, 8.8, 2.3), (9.0, 4.6, 8.8, 2.3), (9.6, 4.6, 8.8, 2.1)], sides=14)
    for k, x in ((-1, 5.8), (1, 10.2)):
        s.di("telaio").tubo("pedivella", [(x, 4.6, 8.8), (x + 0.2 * k, 4.6 + 1.9 * k, 8.8 - 1.2 * k)], 0.3, 5)
        s.di("nero").scatola("pedale", (min(x, x + 2.0 * k), 4.3 + 1.9 * k, 7.9 - 1.2 * k), (max(x, x + 2.0 * k), 4.9 + 1.9 * k, 9.7 - 1.2 * k), 0.6, 0.15)
    s.di("telaio").tubo("canotto", [(8, 3, 9.6, 0.75), (8, 9.4, 11, 0.7), (8, 9.5, 11.02, 0.5), (8, 12.8, 11.7, 0.5)], sides=8)
    s.di("nero").tubo("sella", [(8, 13.4, 14.4, 0.7), (8, 13.6, 13.4, 1.9), (8, 13.4, 11.6, 1.4), (8, 13.2, 9.2, 0.55), (8, 13.0, 8.6, 0.3)], sides=10, flat=0.42)
    s.di("telaio").tubo("piantone", [(8, 3, 6.4, 0.7), (8, 9, 4.6, 0.65), (8, 14.8, 3.2, 0.5)], sides=8)
    s.tubo("manubrio", [(4.4, 14.6, 6.0), (4.2, 15.6, 4.2), (5.4, 15.2, 2.9), (8, 14.8, 2.7), (10.6, 15.2, 2.9), (11.8, 15.6, 4.2), (11.6, 14.6, 6.0)], 0.32, 6)
    s.di("nero")
    for x in (4.4, 11.6):
        s.tubo("manopola", [(x, 14.7, 5.8), (x, 14.1, 7.6)], 0.5, 7)
    s.scatola("schermo", (5.8, 15.0, 1.9), (10.2, 17.8, 3.1), 0.5, 0.35, ("x", 25, (8, 15.4, 2.5)))
    # its face looks back and up, at who pedals
    c, q = math.cos(math.radians(25)), math.sin(math.radians(25))
    pts = [(x, 15.4 + (y - 15.4) * c - 0.62 * q, 2.5 + (y - 15.4) * q + 0.62 * c) for x, y in ((6.2, 17.5), (9.8, 17.5), (9.8, 15.4), (6.2, 15.4))]
    s.pannello("schermo", pts, face)
    return s


def biliardo(balls=True):
    """The Italian table: no pockets, five pins in a cross in the middle, three balls; without them while somebody plays (phase 32): then they are drawn where they run."""
    s = Cosa(8470).mat("legno", "#3E2412", "#9A6233", 0.05).mat("panno", "#1C5A3C", "#4BA673", 0.03).mat("avorio", "#C9BFA4", "#FFFDF2").mat("rosso", "#8E1A18", "#EE5548").mat("giallo", "#B98A16", "#FFDF6B").mat("ottone", *BRASS)
    X, Z = 48, 16
    s.di("panno")
    for x in range(3):
        for z in (-16, 0):
            s.quad("statua", "panno", [(16 * x, 12, z), (16 * x + 16, 12, z), (16 * x + 16, 12, z + 16), (16 * x, 12, z + 16)], [s.tone(0.55 + 0.1 * ((q + x) % 2), q) for q in range(4)], towards=(24, 30, 0))
    s.di("legno")
    for x in range(3):  # the apron and the rail, cell by cell, so that each part has its own
        a, b = 16 * x, 16 * x + 16
        for side in (-1, 1):
            z0, z1 = sorted((side * 16, side * 14.4))
            s.scatola("fascia", (a, 8.2, z0), (b, 12.1, z1), 0.5, 0)
            s.scatola("sponda", (a, 12.1, min(side * 16.1, side * 14.2)), (b, 13.6, max(side * 16.1, side * 14.2)), 0.74, 0.25)
            s.di("panno")
            pts = [(a, 13.3, side * 14.2), (b, 13.3, side * 14.2), (b, 12.7, side * 13.0), (a, 12.7, side * 13.0)]
            s.quad("statua", "mattonella", pts, [s.tone(0.8, q) for q in range(4)], towards=(24, 40, 0))
            s.quad("statua", "mattonella", [(a, 12.7, side * 13.0), (b, 12.7, side * 13.0), (b, 12.0, side * 13.5), (a, 12.0, side * 13.5)], [s.tone(0.3, q) for q in range(4)], towards=(24, 12.3, 0))
            s.di("avorio")
            for q in (4, 12):
                s.palla("rombo", (a + q, 13.62, side * 15.2), 0.24, 5, 2, (1.3, 0.3, 1))
            s.di("legno")
    for side, x in ((-1, 0.0), (1, 48.0)):
        for z in (-16, 0):
            x0, x1 = sorted((x, x - side * 1.6))
            s.di("legno").scatola("testa", (x0, 8.2, z), (x1, 12.1, z + 16), 0.5, 0)
            s.scatola("sponda", (min(x + side * 0.1, x - side * 1.8), 12.1, z), (max(x + side * 0.1, x - side * 1.8), 13.6, z + 16), 0.74, 0.25)
            s.di("panno")
            e = x - side * 1.8
            s.quad("statua", "mattonella", [(e, 13.3, z), (e, 13.3, z + 16), (e - side * 1.2, 12.7, z + 16), (e - side * 1.2, 12.7, z)], [s.tone(0.8, q) for q in range(4)], towards=(24, 40, 0))
            s.quad("statua", "mattonella", [(e - side * 1.2, 12.7, z), (e - side * 1.2, 12.7, z + 16), (e - side * 0.7, 12.0, z + 16), (e - side * 0.7, 12.0, z)], [s.tone(0.3, q) for q in range(4)], towards=(24, 12.3, z + 8))
    s.di("legno")
    for x in (3.6, 24, 44.4):  # six turned legs
        for z in (-12.6, 12.6):
            s.giro("gamba", (x, z), [(0.6, 1.0), (1.0, 1.5), (1.8, 1.5), (2.4, 0.9), (4.6, 1.5), (6.2, 1.9), (6.8, 1.2), (7.2, 2.0), (8.3, 2.1)], 10)
            s.di("ottone").giro("piedino", (x, z), [(0, 1.0), (0.7, 0.9)], 8)
            s.di("legno")
    for k, (x, z) in enumerate(((24, 0), (22.4, 0), (25.6, 0), (24, -1.6), (24, 1.6)) if balls else ()):
        s.di("rosso" if k == 0 else "avorio").giro("birillo", (x, z), [(12, 0.22), (12.3, 0.34), (12.8, 0.3), (13.2, 0.14), (13.45, 0.22), (13.65, 0.05)], 7)
    for x, z, c in ((13, 4.2, "avorio"), (32.6, -5.6, "giallo"), (37, 6.4, "rosso")) if balls else ():
        s.di(c).palla("bilia", (x, 12.62, z), 0.62, 9, 6)
    return s


def balilla():
    s = Cosa(8480).mat("legno", "#4A2A16", "#A96B3A", 0.05).mat("ferro", *STEEL).mat("nero", *RUBBER).mat("rosso", "#8E1A18", "#EE5548").mat("blu", "#173B78", "#5E94E0").mat("pelle", "#B98560", "#F2CDA6").mat("bianco", *WHITE)
    line, grass = hexc("#DDE8DC"), (hexc("#2F7D4A"), hexc("#378A53"))

    def pitch(i, j):
        if j in (0, 19) or i in (0, 47) or i in (23, 24) or 3.6 < math.hypot(i - 23.5, j - 9.5) < 4.7 or (i in (7, 40) and 4 <= j <= 15) or ((i < 7 or i > 40) and j in (4, 15)):
            return line
        return grass[(i // 6) % 2]
    field = s.region(48, 20, pitch, 0.03)
    for x0, x1 in ((3, 16), (16, 29)):
        a, b = (x0 - 3) / 26, (x1 - 3) / 26
        keep, s.shaded = s.shaded, False
        s.quad("statua", "campo", [(x0, 12, 2.4), (x1, 12, 2.4), (x1, 12, 13.6), (x0, 12, 13.6)], [field.at(a, 0), field.at(b, 0), field.at(b, 1), field.at(a, 1)], towards=(16, 40, 8))
        s.shaded = keep
        s.di("legno")
        for z0, z1 in ((1.2, 2.4), (13.6, 14.8)):
            s.scatola("sponda", (x0 - (1.2 if x0 == 3 else 0), 8.6, z0), (x1 + (1.2 if x1 == 29 else 0), 15.2, z1), 0.6, 0.3 if False else 0)
            s.di("nero").scatola("corrimano", (x0 - (1.3 if x0 == 3 else 0), 15.2, z0 - 0.1), (x1 + (1.3 if x1 == 29 else 0), 15.6, z1 + 0.1), 0.6)
            s.di("legno")
    for x0, x1, far in ((1.8, 3.0, 3.02), (29.0, 30.2, 28.98)):
        s.di("legno").scatola("testata", (x0, 8.6, 2.4), (x1, 15.2, 13.6), 0.62)
        s.di("nero").scatola("corrimano", (x0 - 0.1, 15.2, 2.4), (x1 + 0.1, 15.6, 13.6), 0.6)
        s.scatola("porta", (min(far, far + (0.05 if far < 16 else -0.05)), 12, 5.8), (max(far, far + (0.05 if far < 16 else -0.05)), 14.2, 10.2), 0.1)
        s.di("bianco").tubo("segnapunti", [((x0 + x1) / 2, 16.2, 4.4), ((x0 + x1) / 2, 16.2, 11.6)], 0.12, 4)
        for k in range(8):
            s.di("rosso" if x0 < 16 else "blu").palla("segnapunti", ((x0 + x1) / 2, 16.2, 4.9 + 0.62 * k + (1.6 if k > 2 else 0)), 0.34, 5, 3, (1, 1, 0.8))
    s.di("nero")
    for x in (3.4, 28.6):
        for z in (2.8, 13.2):
            s.tubo("gamba", [(x, 0.4, z, 0.7), (x + (0.5 if x < 16 else -0.5), 8.8, z, 1.0)], sides=8)
            s.palla("piedino", (x, 0.4, z), 0.9, 7, 4, (1, 0.5, 1))
    rods = ((6.25, -1, "rosso", (6.5, 9.7)), (10.85, 1, "blu", (4.9, 8.1, 11.3)), (15.45, -1, "rosso", (4.9, 8.1, 11.3)), (20.05, 1, "blu", (4.9, 8.1, 11.3)), (24.65, -1, "blu", (6.5, 9.7)))
    for x, side, team, men in rods:
        z0, z1 = (-1.6, 15.4) if side < 0 else (0.6, 17.6)
        s.di("ferro").tubo("stecca", [(x, 13.9, z0), (x, 13.9, z1)], 0.27, 6)
        a = z0 if side < 0 else z1
        s.di("nero").tubo("manopola", [(x, 13.9, a + 0.4 * -side * -1, 0.6), (x, 13.9, a + side * 1.0, 0.75), (x, 13.9, a + side * 2.2, 0.62)], sides=8)
        for z in men:
            s.di(team).giro("omino", (x, z), [(13.0, 0.42, 0.55), (13.9, 0.5, 0.75), (14.7, 0.42, 0.7), (14.85, 0.2, 0.25)], 6, caps=(True, True))
            s.di("bianco").giro("omino", (x, z), [(12.5, 0.28, 0.42), (13.05, 0.4, 0.5)], 6)
            s.di("nero").scatola("omino", (x - 0.5, 12.15, z - 0.42), (x + 0.42, 12.55, z + 0.42), 0.5)
            s.di("pelle").palla("omino", (x, 15.15, z), 0.42, 6, 3)
    s.di("bianco").palla("palla", (17.6, 12.5, 9.2), 0.48, 8, 5)
    return s


# ------------------------------------------------------------------ the kitchen and the house

def quadara():
    """The copper cauldron on its two little walls, the sauce of the summer that boils, the fire of olive wood."""
    s = Cosa(8490).mat("rame", "#6E3214", "#F2A36B").mat("sugo", "#8E1F14", "#F0604A", 0.06).mat("legna", "#3C2817", "#94683E").mat("fuoco_a", "#F26A12", "#FFE27A", 0.02).mat("ferro", *DARK)
    m = hexc("#B9AE9C")

    def brick(i, j):
        row = j // 4
        return m if j % 4 == 3 or (i + 4 * (row % 2)) % 8 == 7 else mix(hexc("#8E4A30"), hexc("#C2714C"), ((i // 8 * 7 + row * 5) % 9) / 9)
    wall = s.region(24, 12, brick, 0.05)
    for x0, x1 in ((0.6, 4.2), (11.8, 15.4)):
        for a, b, towards in (((x0, 1.0), (x1, 1.0), (0, 0, -1)), ((x1, 16), (x0, 16), (0, 0, 1)), ((x0, 16), (x0, 1.0), (-1, 0, 0)), ((x1, 1.0), (x1, 16), (1, 0, 0))):
            wide = math.dist(a, b) / 16
            keep, s.shaded = s.shaded, False
            s.quad("statua", "muretto", [(a[0], 6.4, a[1]), (b[0], 6.4, b[1]), (b[0], 0, b[1]), (a[0], 0, a[1])], [wall.at(0, 0), wall.at(min(1, wide), 0), wall.at(min(1, wide), 1), wall.at(0, 1)],
                   towards=((x0 + x1) / 2 + 30 * towards[0], 3, 8 + 40 * towards[2]))
            s.shaded = keep
        s.quad("statua", "muretto", [(x0, 6.4, 1), (x1, 6.4, 1), (x1, 6.4, 16), (x0, 6.4, 16)], [wall.at(0, 0), wall.at(0.3, 0), wall.at(0.3, 0.9), wall.at(0, 0.9)], towards=(8, 30, 8))
    pot = [(6.2, 3.4), (6.6, 5.4), (8.4, 6.6), (11.0, 6.9), (12.8, 6.8), (13.2, 7.3), (13.6, 7.3)]
    s.di("rame").giro("pentola", (8, 8.5), pot, 16, lit=lambda r, c: 0.38 + 0.09 * r, caps=(True, False))
    s.conca("pentola", (8, 8.5), [(13.6, 7.3), (13.5, 6.5), (12.4, 6.4)], 16, 0.55)
    s.di("sugo").disco("sugo", (8, 8.5), 12.5, 6.45, sides=16, folds=0.12)
    for k in range(6):
        t = k * 2.4
        s.palla("bolla", (8 + (1.4 + 0.7 * k) * math.cos(t), 12.55, 8.5 + (1.4 + 0.7 * k) * math.sin(t)), 0.55, 6, 4, (1, 0.5, 1), 0.85)
    for side in (-1, 1):
        s.di("ferro").anello("manico", (8 + side * 7.3, 11.6, 8.5), 1.3, 0.24, "x", 10, 4)
    s.di("legna")
    for x0, z0, x1, z1, y in ((4.6, 4.2, 11.2, 9.4, 0.8), (11.4, 4.6, 5.2, 10.4, 1.5), (6.4, 2.2, 8.8, 11.4, 0.9), (9.6, 2.6, 7.0, 10.6, 2.0)):
        s.tubo("ciocco", [(x0, y, z0, 0.75), (x1, y, z1, 0.65)], sides=6)
    s.di("fuoco_a", 14)
    for k, (x, z, high) in enumerate(((7.0, 6.0, 4.2), (9.0, 7.6, 4.8), (8.0, 9.6, 3.8), (6.2, 8.4, 3.0), (10.0, 5.2, 3.2))):
        s.giro("fuoco_a", (x, z), [(1.2, 0.9), (1.2 + high * 0.35, 1.05, 1.05, 0.15, 0.1), (1.2 + high * 0.7, 0.5, 0.5, -0.2, 0.1), (1.2 + high, 0.06, 0.06, 0.1, -0.1)], 6, lit=lambda r, c: 0.85 - 0.25 * r)
    return s


def lampadario():
    s = Cosa(8500).mat("ottone", *BRASS).mat("paralume", "#C9A76A", "#FFF3D2", 0.02).mat("vetro", "#9FB6BE", "#F7FDFF")
    s.di("ottone").giro("rosone", (8, 8), [(16, 2.0), (15.6, 2.0), (15.1, 1.3), (14.8, 0.4)][::-1], 10)
    s.tubo("stelo", [(8, 15, 8), (8, 9, 8)], 0.28, 6)
    s.giro("cuore", (8, 8), [(5.2, 0.15), (5.7, 0.7), (6.2, 0.5), (7.2, 1.6), (8.8, 0.7), (10.0, 0.9), (10.4, 0.4)], 8)
    for k in range(4):
        t = k * math.pi / 2
        c, q = math.cos(t), math.sin(t)

        def p(far, y):
            return 8 + far * c, y, 8 + far * q
        s.di("ottone").tubo("braccio", [p(1.2, 7.6), p(2.6, 6.2), p(4.2, 5.8), p(6.0, 7.2)], 0.28, 4)
        x, _, z = p(6.0, 0)
        s.giro("piattino", (x, z), [(7.2, 0.3), (7.6, 0.95)], 6, caps=(False, True))
        s.di("paralume").giro("paralume_%d" % k, (x, z), [(7.6, 1.95), (10.5, 1.05)], 10, lit=lambda r, c2: 0.72 + 0.1 * (c2 % 2))
        s.conca("paralume_%d" % k, (x, z), [(7.6, 1.9), (10.4, 1.0)], 10, 0.6)
        a = t + 0.25
        s.di("vetro").palla("goccia", (8 + 3.2 * math.cos(a), 5.1, 8 + 3.2 * math.sin(a)), 0.34, 4, 3, (1, 1.8, 1))
    return s


def tazza():
    s = Cosa(8510).mat("ceramica", *CERAMIC, 0.01).mat("acqua", "#7FA3AE", "#CFE4EA").mat("cromo", "#69737A", "#F6F9FA").mat("legno", "#C9CCC8", "#FFFFFF")
    s.di("ceramica")
    s.giro("piede", (8, 9.6), [(0, 2.9, 4.4), (0.5, 2.9, 4.4), (1.2, 2.4, 3.8), (3.4, 2.5, 3.7), (5.0, 3.6, 4.8, 0, -0.9), (6.6, 4.3, 5.4, 0, -1.7), (7.0, 4.4, 5.5, 0, -1.8)], 14)
    s.conca("tazza", (8, 7.8), [(7.0, 3.1, 4.2), (5.4, 2.6, 3.5), (3.6, 1.2, 1.6)], 14, 0.6)
    s.di("acqua").disco("acqua", (8, 7.8), 4.0, 1.6, 2.1, 12, True, 0.6)
    # the seat: a ring, the lid up against the cistern
    s.di("legno")
    n = 16
    for k in range(n):
        a, b = TAU * k / n, TAU * (k + 1) / n
        out = [(8 + 4.5 * math.cos(v), 7.6, 7.8 + 5.6 * math.sin(v)) for v in (a, b)]
        inn = [(8 + 2.9 * math.cos(v), 7.6, 7.8 + 3.9 * math.sin(v)) for v in (a, b)]
        s.quad("statua", "sedile", [out[0], out[1], inn[1], inn[0]], [s.tone(0.8, q) for q in range(4)], towards=(8, 40, 8))
        s.quad("statua", "sedile", [out[0], out[1], (out[1][0], 7.0, out[1][2]), (out[0][0], 7.0, out[0][2])], [s.tone(0.6, q) for q in range(4)], (8, 7.3, 7.8))
        s.quad("statua", "sedile", [inn[0], inn[1], (inn[1][0], 7.0, inn[1][2]), (inn[0][0], 7.0, inn[0][2])], [s.tone(0.45, q) for q in range(4)], towards=(8, 7.3, 7.8))
    s.di("ceramica").scatola("cassetta", (3.0, 7.6, 12.2), (13.0, 14.2, 16), 0.72, 0.7)
    s.scatola("coperchio", (2.7, 14.1, 11.9), (13.3, 14.9, 16), 0.8, 0.3)
    s.di("cromo").giro("pulsante", (8, 14.0), [(14.9, 0.9), (15.1, 0.8)], 10, caps=(False, True))
    return s


def anello(s, group, at, y, out, inn, n, lit=0.8, turn=0.5):
    """A flat rim between two ovals: {rx, rz} each, {x, z} their middles."""
    for k in range(n):
        a, b = TAU * (k + turn) / n, TAU * (k + 1 + turn) / n
        o = [(at[0] + out[0] * math.cos(v), y, at[1] + out[1] * math.sin(v)) for v in (a, b)]
        i = [(at[2] + inn[0] * math.cos(v), y, at[3] + inn[1] * math.sin(v)) for v in (a, b)]
        s.quad("statua", group, [o[0], o[1], i[1], i[0]], [s.tone(lit, q) for q in range(4)], towards=(at[0], 40, at[1]))


def bide():
    """Lower than its brother, with the tap at the back and the little hollow for the soap."""
    s = Cosa(8515).mat("ceramica", *CERAMIC, 0.01).mat("cromo", "#59636A", "#F6F9FA").mat("scarico", *STEEL).mat("sapone", "#6FA58C", "#D9F2E2")
    s.di("ceramica").giro("piede", (8, 10.4), [(0, 2.8, 4.4), (0.5, 2.8, 4.4), (1.2, 2.3, 3.8), (3.2, 2.5, 3.9), (4.8, 3.6, 5.0, 0, -0.7), (6.4, 4.2, 5.7, 0, -1.2), (6.9, 4.3, 5.8, 0, -1.3)], 14)
    s.conca("vaschetta", (8, 8.3), [(6.9, 3.0, 3.9), (5.2, 2.5, 3.2), (4.2, 0.6, 0.7)], 14, 0.6)
    anello(s, "bordo", (8, 9.1, 8, 8.3), 6.9, (4.3, 5.8), (3.0, 3.9), 14)
    s.di("scarico").disco("scarico", (8, 8.3), 4.25, 0.6, sides=8)
    s.di("cromo").giro("rubinetto", (8, 13.6), [(6.9, 0.8), (7.2, 0.7), (7.4, 0.45), (8.2, 0.45)], 8)
    s.tubo("cannella", [(8, 8.0, 13.6), (8, 8.9, 12.9), (8, 8.7, 11.6), (8, 8.2, 11.2)], 0.32, 5)
    for x in (6.6, 9.4):
        s.giro("manopola", (x, 13.4), [(6.9, 0.35), (7.4, 0.62), (7.9, 0.58)], 5, caps=(False, True))
    s.di("sapone").palla("sapone", (10.8, 7.15, 11.9), 0.62, 6, 3, (1.2, 0.5, 0.8))
    return s


def tinozza():
    """An oval bath on its four feet, the rim rolled outwards, the tap that stands on the floor behind it and the hand shower on its hook."""
    s = Cosa(8517, 128, 128).mat("ceramica", *CERAMIC, 0.01).mat("cromo", "#59636A", "#F6F9FA").mat("piedi", "#8A6A2C", "#F0D48A").mat("scarico", *STEEL).mat("spugna", "#C98B2E", "#FFE08A")
    c = (16, 8.2)
    s.di("ceramica").giro("vasca", c, [(1.4, 9.4, 3.8), (2.4, 12.2, 5.2), (5.0, 14.0, 6.3), (8.6, 14.9, 6.9), (9.4, 15.5, 7.4), (10.0, 15.5, 7.4), (10.3, 15.1, 7.1)], 20, caps=(True, False))
    s.conca("vasca", c, [(10.3, 14.2, 6.3), (6.4, 13.2, 5.6), (3.2, 11.0, 4.3), (2.6, 1.2, 0.8)], 20, 0.62)
    anello(s, "bordo", (*c, *c), 10.3, (15.1, 7.1), (14.2, 6.3), 20)
    s.di("scarico").disco("scarico", (17.4, 8.2), 2.7, 0.55, sides=8)
    s.di("piedi")
    for x in (6.4, 25.6):
        for z in (4.6, 11.8):
            s.giro("piede", (x, z), [(0, 1.0, 1.0), (0.7, 1.1, 1.1), (1.5, 0.7, 0.7), (3.0, 1.0, 1.0)], 7)
    s.di("cromo")
    for x in (22.2, 24.6):
        s.tubo("colonna", [(x, 0, 15.5), (x, 12.6, 15.5)], 0.3, 6)
        s.giro("manopola", (x, 15.4), [(12.6, 0.45), (13.1, 0.8), (13.6, 0.7)], 6, caps=(False, True))
    s.tubo("traversa", [(22.2, 11.8, 15.5), (24.6, 11.8, 15.5)], 0.34, 6)
    s.tubo("cannella", [(23.4, 11.8, 15.5), (23.4, 12.6, 14.4), (23.4, 12.3, 13.0), (23.4, 11.5, 12.6)], 0.38, 6)
    s.tubo("doccetta", [(23.4, 11.8, 15.6), (23.4, 15.2, 15.6), (23.4, 15.8, 14.8)], 0.26, 5)
    s.giro("soffione", (23.4, 14.2), [(15.2, 0.9), (15.6, 0.8), (15.9, 0.35)], 8)
    s.di("spugna").palla("spugna", (7.4, 10.9, 2.7), 1.0, 7, 4, (1.25, 0.6, 0.8))
    return s


def lavabo():
    s = Cosa(8520).mat("ceramica", *CERAMIC, 0.01).mat("cromo", "#59636A", "#F6F9FA").mat("sapone", "#B98A5A", "#F6DDB0").mat("scarico", *STEEL)
    s.di("ceramica").giro("colonna", (8, 12.2), [(0, 2.6, 2.3), (1.2, 2.0, 1.8), (6, 1.7, 1.6), (10.2, 2.4, 2.2)], 8)
    s.giro("bacino", (8, 10.2), [(9.8, 2.6, 2.4), (11.4, 5.4, 4.8), (13.2, 6.7, 6.0), (14.0, 6.7, 6.0)], 12)
    s.conca("bacino", (8, 9.4), [(14.0, 5.2, 3.7), (12.0, 4.0, 2.8), (11.2, 0.5, 0.5)], 12, 0.62)
    n = 12
    for k in range(n):  # the flat rim, wider at the back, where the tap is
        a, b = TAU * (k + 0.5) / n, TAU * (k + 1.5) / n
        out = [(8 + 6.7 * math.cos(v), 14.0, 10.2 + 6.0 * math.sin(v)) for v in (a, b)]
        inn = [(8 + 5.2 * math.cos(v), 14.0, 9.4 + 3.7 * math.sin(v)) for v in (a, b)]
        s.quad("statua", "bacino", [out[0], out[1], inn[1], inn[0]], [s.tone(0.8, q) for q in range(4)], towards=(8, 40, 8))
    s.di("scarico").disco("scarico", (8, 9.4), 11.25, 0.6, sides=8)
    s.di("cromo").giro("rubinetto", (8, 14.4), [(14.0, 0.9), (14.3, 0.8), (14.5, 0.5), (15.6, 0.5)], 8)
    s.tubo("cannella", [(8, 15.2, 14.4), (8, 16.5, 13.4), (8, 16.4, 11.8), (8, 15.6, 11.2)], 0.38, 5)
    for x in (6.2, 9.8):
        s.giro("manopola", (x, 14.4), [(14.0, 0.4), (14.6, 0.75), (15.2, 0.7)], 5, caps=(False, True))
    s.di("sapone").palla("sapone", (12.4, 14.35, 12.4), 0.85, 6, 3, (1.2, 0.5, 0.8))
    return s


def damigiana():
    s = Cosa(8530).mat("vetro", "#0F3320", "#6FB388", 0.01).mat("tappo", "#7E5A34", "#D8B684").mat("manico", "#6E5128", "#C9A468")
    straw = [hexc(c) for c in ("#6E5128", "#A98345", "#D3B171")]
    weave = s.region(48, 16, lambda i, j: straw[(1 if (i // 2 + j // 2) % 2 else 2) if j % 4 != 3 else 0], 0.06)
    body = [(0, 4.2), (0.6, 4.9), (3.4, 5.3), (6.2, 5.35), (8.0, 5.1)]
    n = 14
    for r in range(len(body) - 1):
        for k in range(n):
            pts = [(8 + q[1] * math.cos(TAU * (k + e) / n), q[0], 8 + q[1] * math.sin(TAU * (k + e) / n)) for q, e in ((body[r], 0), (body[r], 1), (body[r + 1], 1), (body[r + 1], 0))]
            keep, s.shaded = s.shaded, False
            s.quad("statua", "paglia", pts, [weave.at((k + e) / n, 1 - q[0] / 8) for q, e in ((body[r], 0), (body[r], 1), (body[r + 1], 1), (body[r + 1], 0))], (8, 4, 8))
            s.shaded = keep
    s.di("manico").anello("bordo", (8, 8.1, 8), 5.1, 0.35, sides=14, tube=4)
    for side in (-1, 1):
        s.anello("manico", (8 + side * 5.0, 8.2, 8), 1.4, 0.3, "x", 8, 4, first=0, last=math.pi)
    s.di("vetro").giro("vetro", (8, 8), [(8.0, 4.9), (9.4, 4.3), (10.6, 3.0), (11.2, 1.7), (11.8, 1.2), (13.0, 1.1), (13.1, 1.4), (13.5, 1.4)], 14, lit=lambda r, c: 0.35 + (0.5 if c in (4, 5) else 0.1 * (c % 3)))
    s.di("tappo").giro("tappo", (8, 8), [(13.5, 1.0), (14.4, 1.1)], 8, caps=(False, True))
    return s


def basilico():
    s = Cosa(8540).mat("coccio", *TERRACOTTA).mat("terra", "#2C1E14", "#6E5038").mat("foglia", "#2A5A1E", "#93CE58").mat("gambo", "#4B6A2A", "#8FB05A")
    s.di("coccio").giro("vaso", (8, 8), [(0, 1.75), (0.2, 1.85), (4.0, 2.4), (4.1, 2.75), (5.1, 2.8)], 12, caps=(True, False))
    s.conca("vaso", (8, 8), [(5.1, 2.8), (5.0, 2.4), (4.5, 2.35)], 12, 0.4)
    s.di("terra").disco("terra", (8, 8), 4.6, 2.35, sides=12)
    r = random.Random(9)
    for k in range(7):
        t = TAU * k / 7
        s.di("gambo").tubo("gambo", [(8 + 0.8 * math.cos(t), 4.6, 8 + 0.8 * math.sin(t)), (8 + 2.0 * math.cos(t), 7.6, 8 + 2.0 * math.sin(t))], 0.12, 3)
    s.di("foglia")
    for k in range(46):  # a ball of little leaves
        v, t = math.asin(-0.35 + 1.33 * (k + 0.5) / 46), k * 2.39996
        n = (math.cos(v) * math.cos(t), math.sin(v), math.cos(v) * math.sin(t))
        far = 2.5 + r.uniform(-0.3, 0.4)
        p = [8 + n[0] * far, 8.2 + n[1] * far * 1.1, 8 + n[2] * far]
        way = (n[0] + r.uniform(-0.8, 0.8), n[1] * 0.5 + 0.35, n[2] + r.uniform(-0.8, 0.8))
        s.foglia("foglia", p, way, n, r.uniform(1.4, 1.9), r.uniform(1.0, 1.3), 0.4, 0.5 + 0.28 * (n[1] + 0.4) + r.uniform(-0.08, 0.08))
    return s


def pianta():
    s = Cosa(8550).mat("coccio", "#8E9294", "#F0F1EE").mat("terra", "#2C1E14", "#6E5038").mat("foglia", "#17401F", "#6FAE58").mat("gambo", "#3E5A28", "#86A858")
    s.di("coccio").giro("vaso", (8, 8), [(0, 2.6), (0.3, 2.8), (4.6, 3.5), (5.0, 3.6), (5.4, 3.6)], 14, caps=(True, False))
    s.conca("vaso", (8, 8), [(5.4, 3.6), (5.3, 3.2), (4.8, 3.1)], 14, 0.4)
    s.di("terra").disco("terra", (8, 8), 4.9, 3.1, sides=14)
    r = random.Random(14)
    for k in range(15):
        t, tall = k * 2.39996, r.uniform(8.5, 16.5)
        out = lerp(5.6, 1.8, (tall - 8.5) / 8) + r.uniform(-0.4, 0.4)
        a, b = (8 + 0.8 * math.cos(t), 4.8, 8 + 0.8 * math.sin(t)), (8 + out * math.cos(t), tall, 8 + out * math.sin(t))
        s.di("gambo").tubo("gambo", [a, (lerp(a[0], b[0], 0.4), lerp(a[1], b[1], 0.65), lerp(a[2], b[2], 0.4)), b], 0.16, 3)
        s.di("foglia").foglia("foglia", b, (math.cos(t), -0.35 + r.uniform(-0.2, 0.3), math.sin(t)), (0.2 * math.cos(t), 1, 0.2 * math.sin(t)), r.uniform(3.4, 4.6), r.uniform(2.4, 3.2), 0.4, r.uniform(0.5, 0.75))
    return s


# ------------------------------------------------------------------ the shops

def affettatrice():
    """Red enamel, the round blade, the flywheel one turns by hand, the ham on its carriage."""
    s = Cosa(8560).mat("smalto", "#6E1010", "#E0483C").mat("acciaio", "#5E6A70", "#F8FBFC", 0.01).mat("oro", *BRASS).mat("prosciutto", "#A33B3B", "#F0A49A", 0.05).mat("grasso", "#D8C3A6", "#FFF4DE").mat("nero", *DARK)
    s.di("smalto").scatola("base", (3.0, 0.6, 4.0), (13.0, 1.9, 12.0), 0.62, 0.4)
    s.di("nero")
    for x in (4, 12):
        for z in (4.9, 11.1):
            s.giro("piedino", (x, z), [(0, 0.6), (0.7, 0.5)], 6)
    s.di("smalto").giro("colonna", (6.6, 9.8), [(1.8, 1.9), (3.0, 1.2), (5.2, 1.1), (6.0, 1.6)], 10, caps=(False, True))
    s.di("acciaio").tubo("lama", [(8.2, 5.3, 7.6, 3.3), (8.5, 5.3, 7.6, 3.45), (8.62, 5.3, 7.6, 3.3)], sides=20, lit=0.75)
    s.di("smalto").tubo("mozzo", [(7.2, 5.3, 7.6, 1.5), (8.15, 5.3, 7.6, 1.5)], sides=12)
    s.di("oro").tubo("mozzo", [(8.6, 5.3, 7.6, 0.7), (8.9, 5.3, 7.6, 0.5)], sides=8)
    s.di("smalto").anello("paralama", (8.3, 5.3, 7.6), 3.75, 0.35, "x", 14, 4, first=0.2, last=math.pi * 1.1)
    s.di("acciaio").scatola("carrello", (9.2, 2.1, 4.6), (12.8, 2.6, 11.0), 0.7, 0.1)
    s.tubo("guida", [(11, 1.95, 4.2), (11, 1.95, 11.6)], 0.25, 5)
    s.di("prosciutto").tubo("prosciutto", [(9.3, 4.4, 7.4, 1.75), (10.8, 4.4, 7.3, 1.85), (12.4, 4.2, 7.1, 1.4), (13.0, 4.0, 7.0, 0.7)], sides=12, lit=lambda r, c: 0.55 + 0.12 * (c % 2))
    s.di("grasso").tubo("prosciutto", [(9.22, 4.4, 7.4, 1.72), (9.32, 4.4, 7.4, 1.76)], sides=12)
    s.di("prosciutto").tubo("fetta", [(9.15, 4.4, 7.4, 1.35), (9.24, 4.4, 7.4, 1.35)], sides=10, lit=0.7)
    s.di("oro").anello("volano", (5.2, 5.0, 11.9), 2.3, 0.28, "z", 14, 5)
    for k in range(4):
        t = k * math.pi / 2 + 0.4
        s.tubo("razza", [(5.2, 5.0, 11.9), (5.2 + 2.2 * math.cos(t), 5.0 + 2.2 * math.sin(t), 11.9)], 0.18, 4)
    s.di("nero").tubo("manovella", [(6.7, 6.6, 12.0), (6.7, 6.6, 13.4)], 0.32, 6)
    return s


def bilancia():
    s = Cosa(8570).mat("smalto", "#9DA5A6", "#FBFBF6").mat("acciaio", "#5E6A70", "#F8FBFC", 0.01).mat("rosso", "#7E1417", "#E2463F")
    white, ink, red = hexc("#FAF8EE"), hexc("#23282D"), hexc("#C2281E")

    def dial(i, j):
        x, y = i - 13.5, j - 13.5
        d, t = math.hypot(x, y), math.degrees(math.atan2(x, -y))
        if d > 13.4:
            return None
        if d > 12.4:
            return ink
        if d > 9.6 and abs(((t + 15) % 30) - 15) < (4.2 if round(t / 30) % 3 == 0 else 2.2) and abs(t) < 152:
            return ink
        if abs(x - y * -0.55) < 0.75 and y < 1.5 and d < 9.4:
            return red
        return ink if d < 1.6 else white
    face = s.region(28, 28, dial, 0)
    s.di("smalto").scatola("base", (4.4, 0.3, 5.0), (11.6, 1.5, 11.4), 0.66, 0.4)
    s.giro("corpo", (8, 8.2), [(1.4, 2.9, 2.6), (2.0, 2.4, 2.2), (2.6, 2.2, 1.9)], 12)
    s.tubo("cassa", [(8, 4.1, 6.0, 2.45), (8, 4.1, 6.5, 2.6), (8, 4.1, 9.9, 2.6), (8, 4.1, 10.4, 2.45)], sides=18)
    for z, side in ((5.97, -1), (10.43, 1)):
        a = 2.36
        pts = [(8 - side * -a, 4.1 + a, z), (8 + side * -a, 4.1 + a, z), (8 + side * -a, 4.1 - a, z), (8 - side * -a, 4.1 - a, z)]
        pts = [(8 + a, 4.1 + a, z), (8 - a, 4.1 + a, z), (8 - a, 4.1 - a, z), (8 + a, 4.1 - a, z)] if side < 0 else [(8 - a, 4.1 + a, z), (8 + a, 4.1 + a, z), (8 + a, 4.1 - a, z), (8 - a, 4.1 - a, z)]
        s.pannello("quadrante", pts, face)
        s.di("rosso").anello("cornice", (8, 4.1, z), 2.5, 0.2, "z", 18, 4)
    s.di("acciaio").tubo("gambo", [(8, 6.6, 8.2), (8, 7.3, 8.2)], 0.7, 8)
    s.giro("piatto", (8, 8.2), [(7.1, 0.6), (7.2, 3.6), (7.9, 4.3), (8.0, 4.3)], 16)
    s.conca("piatto", (8, 8.2), [(8.0, 4.3), (7.4, 3.6), (7.35, 0.1)], 16, 0.75)
    return s


def coperto(food, sauce):
    """The table laid for two, a hand under the block: round plates, what one eats, glasses, the carafe, a bottle."""
    s = Cosa(8580).mat("piatto", *CERAMIC, 0.01).mat("cibo", *food, 0.06).mat("sugo", *sauce, 0.05).mat("vetro", "#9FC1CC", "#F1FAFC", 0.01).mat("vino", "#3A0A14", "#8E2436").mat("bottiglia", "#0F3320", "#4E8E62", 0.01).mat("acciaio", *STEEL).mat("bianco", *WHITE)
    G = -3.8
    r = random.Random(5)
    for z, far in ((3.4, 1), (12.6, -1)):
        s.di("piatto").giro("piatto", (8, z), [(G, 1.3), (G + 0.15, 1.6), (G + 0.45, 2.7), (G + 0.5, 2.7)], 16)
        s.conca("piatto", (8, z), [(G + 0.5, 2.7), (G + 0.25, 1.7), (G + 0.22, 0.1)], 16, 0.8)
        s.di("cibo").giro("pietanza", (8, z), [(G + 0.25, 1.75), (G + 0.7, 1.5), (G + 1.15, 0.8), (G + 1.3, 0.1)], 10, lambda y, t: 0.12 * math.sin(4 * t + z), lambda a, b: 0.5 + 0.3 * ((a + b) % 2))
        for k in range(7):
            t = r.uniform(0, TAU)
            s.tubo("pietanza", [(8 + 1.3 * math.cos(t), G + 0.6, z + 1.3 * math.sin(t)), (8 + 0.7 * math.cos(t + 0.8), G + 1.2, z + 0.7 * math.sin(t + 0.8)), (8 + 0.9 * math.cos(t + 1.7), G + 0.95, z + 0.9 * math.sin(t + 1.7))], 0.16, 4, 0.75)
        s.di("sugo").palla("sugo", (8 + 0.2, G + 1.2, z), 0.75, 8, 4, (1.1, 0.5, 1))
        for x, long in ((4.7, 3.2), (11.3, 3.0)):  # fork and knife
            s.di("acciaio").tubo("posata", [(x, G + 0.1, z - long / 2, 0.14), (x, G + 0.12, z + long / 4, 0.12), (x, G + 0.1, z + long / 2, 0.24)], sides=4, flat=0.5)
        s.di("vetro").giro("bicchiere", (11.6, z - far * 2.2), [(G, 0.55), (G + 1.7, 0.75), (G + 1.75, 0.7)], 10)
        s.di("vino").disco("vino", (11.6, z - far * 2.2), G + 1.2, 0.68, sides=10)
    s.di("vetro").giro("caraffa", (5.0, 8), [(G, 1.0), (G + 0.3, 1.15), (G + 1.6, 1.1), (G + 2.6, 0.6), (G + 3.3, 0.75)], 10, caps=(True, False))
    s.anello("caraffa", (3.9, G + 2.0, 8), 0.7, 0.12, "z", 8, 3)
    s.di("bottiglia").giro("bottiglia", (11.1, 8), [(G, 0.75), (G + 0.1, 0.85), (G + 3.0, 0.85), (G + 3.8, 0.35), (G + 5.3, 0.32), (G + 5.35, 0.4), (G + 5.7, 0.4)], 10, lit=lambda a, b: 0.4 + 0.35 * (b == 3), caps=(True, True))
    s.di("bianco").giro("etichetta", (11.1, 8), [(G + 0.9, 0.88), (G + 2.3, 0.88)], 10)
    return s


def lettino():
    s = Cosa(8590).mat("tubo", *STEEL).mat("cuscino", "#2F6E72", "#8FC7C6").mat("carta", "#CFD2CE", "#FFFFFF").mat("gomma", *RUBBER)
    for x in (2.6, 29.4):
        for z in (4.4, 12.8):
            s.di("tubo").tubo("gamba", [(x, 0.6, z), (x, 9.6, z)], 0.42, 7)
            s.di("gomma").giro("puntale", (x, z), [(0, 0.65), (1.0, 0.6)], 7)
        s.di("tubo").tubo("traversa", [(x, 3.4, 4.4), (x, 3.4, 12.8)], 0.32, 6)
    for z in (4.4, 12.8):
        for a, b in ((2.6, 16), (16, 29.4)):
            s.di("tubo").tubo("longherone", [(a, 9.6, z), (b, 9.6, z)], 0.42, 7)
    s.di("cuscino").scatola("materasso", (10.4, 9.9, 3.4), (15.99, 12.5, 14.0), 0.64, 0.6)
    s.scatola("materasso", (16.01, 9.9, 3.4), (31.4, 12.5, 14.0), 0.64, 0.6)
    s.scatola("schienale", (0.6, 9.9, 3.4), (10.8, 12.4, 14.0), 0.7, 0.6, ("z", -17, (10.6, 10.4, 8.7)))
    s.di("carta").quad("statua", "lenzuolino", [(16, 12.56, 5.2), (31.0, 12.56, 5.2), (31.0, 12.56, 12.2), (16, 12.56, 12.2)], [s.tone(0.8, q) for q in range(4)], towards=(16, 40, 8))
    s.quad("statua", "lenzuolino", [(10.6, 12.56, 5.2), (16, 12.56, 5.2), (16, 12.56, 12.2), (10.6, 12.56, 12.2)], [s.tone(0.8, q) for q in range(4)], towards=(12, 40, 8))
    s.tubo("rotolo", [(31.0, 11.0, 4.6), (31.0, 11.0, 12.8)], 0.75, 9)
    return s


# ------------------------------------------------------------------ the sea bed, the fairs, the feasts

def anfora_su(s, a, b, big, group="anfora"):
    """An amphora from its foot to its mouth, whichever way it lies."""
    def p(t):
        return [lerp(u, v, t) for u, v in zip(a, b)]
    s.tubo(group, [(*p(0.0), big * 0.12), (*p(0.06), big * 0.22), (*p(0.22), big * 0.62), (*p(0.45), big * 0.98), (*p(0.62), big), (*p(0.72), big * 0.78), (*p(0.78), big * 0.36), (*p(0.92), big * 0.32), (*p(0.94), big * 0.46), (*p(1.0), big * 0.44)], sides=12,
           lit=lambda r, c: 0.5 + 0.12 * math.sin(c * 1.7 + r) + 0.05 * r % 0.2)
    d = [v - u for u, v in zip(a, b)]
    m = math.sqrt(sum(q * q for q in d))
    d = [q / m for q in d]
    side = [d[2], 0, -d[0]] if abs(d[1]) < 0.9 else [1, 0, 0]
    q = math.sqrt(sum(v * v for v in side)) or 1
    side = [v / q for v in side]
    for k in (-1, 1):
        s.tubo("manico", [[u + k * big * f * w for u, w in zip(p(t), side)] for t, f in ((0.90, 0.32), (0.92, 0.85), (0.82, 1.0), (0.70, 0.8))], big * 0.11, 5)


def anfora():
    s = Cosa(8600).mat("coccio", "#6E3E26", "#C98A60", 0.08).mat("sabbia", "#9C8B66", "#E6D8B2", 0.05).mat("alga", "#23421F", "#7E9E4C").mat("incrostazione", "#8F9486", "#DDE0CF", 0.08)
    s.di("sabbia")
    cumulo(s, "sabbia", (8, 8), 7.4, 2.2, 5, 4, 13, 0.16, 1.2, 0.68)
    s.di("coccio")
    anfora_su(s, (4.2, 1.0, 11.6), (12.6, 4.2, 4.0), 2.9)
    r = random.Random(4)
    for k in range(6):
        t = r.uniform(0.25, 0.7)
        s.di("incrostazione").palla("incrostazione", (lerp(4.2, 12.6, t) + r.uniform(-1.6, 1.6), lerp(1.0, 4.2, t) + 2.4, lerp(11.6, 4.0, t) + r.uniform(-1.2, 1.2)), r.uniform(0.4, 0.7), 5, 3, (1.2, 0.5, 1))
    s.di("alga")
    for x, z in ((3.0, 5.2), (13.0, 11.0), (11.6, 12.6), (4.2, 3.6)):
        for k in range(3):
            t = TAU * k / 3 + x
            a, b = (x, 0.6, z), (x + 0.9 * math.cos(t), r.uniform(4.6, 7.4), z + 0.9 * math.sin(t))
            s.doppio("alga", [(a[0] - 0.4, a[1], a[2]), (a[0] + 0.4, a[1], a[2]), (b[0] + 0.25, b[1], b[2]), (b[0] - 0.25, b[1], b[2])], [0.3, 0.3, 0.8, 0.8], 0.4)
    return s


def teca():
    s = Cosa(8610).mat("legno", "#4A2E1A", "#A6723F", 0.05).mat("ferro", *DARK).mat("velluto", "#4A1220", "#A83A50").mat("coccio", *TERRACOTTA, 0.05).mat("carta", "#CFC9B4", "#FFFDF0").mat("luce", "#FFE9B0", "#FFFDF0")
    s.di("ferro").scatola("zoccolo", (1, 0, 1), (15, 1.4, 15), 0.5, 0.2)
    s.di("legno").scatola("mobile", (1.6, 1.4, 1.6), (14.4, 13, 14.4), 0.62, 0.3)
    s.scatola("specchio", (3.0, 3.0, 1.35), (13.0, 8.8, 1.65), 0.74, 0.12)
    s.di("carta").scatola("cartellino", (4, 9.8, 1.2), (12, 11.8, 1.6), 0.8)
    s.di("velluto").scatola("bordo", (1, 13, 1), (15, 14.2, 15), 0.6, 0.25)
    s.di("ferro")
    for x in (1.3, 14.7):
        for z in (1.3, 14.7):
            s.tubo("angolo", [(x, 14.2, z), (x, 28, z)], 0.3, 4)
    s.scatola("coperchio", (1, 28, 1), (15, 29.2, 15), 0.5, 0.3)
    s.di("luce", 12).giro("luce", (8, 8), [(27.6, 2.6), (28.0, 2.6)], 10, caps=(True, False))
    s.di("ferro")
    s.anello("trespolo", (8, 16.2, 8), 1.5, 0.2, sides=10, tube=4)
    for k in range(3):
        t = TAU * k / 3
        s.tubo("trespolo", [(8 + 1.5 * math.cos(t), 16.2, 8 + 1.5 * math.sin(t)), (8 + 2.4 * math.cos(t), 14.2, 8 + 2.4 * math.sin(t))], 0.2, 4)
    s.di("coccio")
    anfora_su(s, (8, 14.8, 8), (8, 26.8, 8), 2.7)
    return s


def pentolone_panelle():
    s = Cosa(8620).mat("alluminio", "#6C757A", "#F1F4F4", 0.02).mat("olio", "#A9761A", "#FFD97A", 0.04).mat("panella", "#C98A22", "#FFE08A", 0.05).mat("nero", *DARK).mat("legno", *WOOD)
    s.di("nero").giro("fornello", (8, 8), [(0, 4.6), (0.4, 4.8), (2.0, 4.4)], 12)
    s.di("alluminio").giro("pentola", (8, 8), [(2.0, 5.2), (2.4, 5.7), (11.4, 5.9), (11.6, 6.3), (12.2, 6.3)], 16, caps=(True, False))
    s.conca("pentola", (8, 8), [(12.2, 6.3), (12.0, 5.7), (10.6, 5.6)], 16, 0.55)
    s.di("olio").disco("olio", (8, 8), 10.8, 5.65, sides=16, folds=0.08)
    r = random.Random(2)
    s.di("panella")
    for k in range(7):
        t, d = k * 2.4, 1.0 + 0.55 * k
        s.scatola("panella", (8 + d * math.cos(t) - 1.0, 10.75, 8 + d * math.sin(t) - 0.7), (8 + d * math.cos(t) + 1.0, 11.15, 8 + d * math.sin(t) + 0.7), 0.7, 0.12, ("y", r.uniform(0, 90), (8 + d * math.cos(t), 11, 8 + d * math.sin(t))))
    for side in (-1, 1):
        s.di("alluminio").anello("manico", (8 + side * 6.0, 9.4, 8), 1.2, 0.28, "x", 10, 4)
    s.tubo("schiumarola", [(5.4, 10.6, 6.0, 0.3), (3.6, 13.6, 4.6, 0.26), (2.2, 16.6, 3.4, 0.3)], sides=5)
    s.giro("schiumarola", (6.0, 6.6), [(10.9, 0.3), (11.0, 1.4), (11.3, 1.5)], 10)
    return s


def pentolone_sagra():
    s = Cosa(8630).mat("alluminio", "#6C757A", "#F1F4F4", 0.02).mat("sugo", "#8E2A14", "#F28A55", 0.06).mat("verde", "#2A5A1E", "#93CE58").mat("nero", *DARK).mat("legno", *WOOD).mat("fiamma", "#1E5ACB", "#8FD0FF", 0.01)
    s.di("nero")
    for x in (2.6, 13.4):
        for z in (2.6, 13.4):
            s.tubo("gamba", [(x, 0, z), (lerp(x, 8, 0.12), 7.4, lerp(z, 8, 0.12))], 0.55, 6)
    s.anello("cerchio", (8, 7.4, 8), 6.3, 0.45, sides=16, tube=5)
    s.anello("cerchio", (8, 7.2, 8), 3.2, 0.35, sides=12, tube=4)
    s.di("fiamma", 13)
    for n in range(2):
        for k in range(5):
            t = TAU * (k + 0.5 * n) / 5
            s.giro("fiamma_" + "ab"[n], (8 + 3.2 * math.cos(t), 8 + 3.2 * math.sin(t)), [(7.4, 0.45), (8.0, 0.4), (8.9, 0.05)], 5, lit=lambda r, c: 0.8 - 0.2 * r)
    s.di("alluminio").giro("pentola", (8, 8), [(8.6, 6.0), (9.0, 6.5), (18.6, 6.8), (18.8, 7.3), (19.5, 7.3)], 18, caps=(True, False))
    s.conca("pentola", (8, 8), [(19.5, 7.3), (19.3, 6.6), (17.6, 6.5)], 18, 0.55)
    for side in (-1, 1):
        s.anello("manico", (8 + side * 6.9, 16.2, 8), 1.4, 0.32, "x", 10, 4)
    s.di("sugo").disco("sugo", (8, 8), 17.9, 6.6, sides=18, folds=0.12)
    r = random.Random(8)
    for k in range(9):
        t, d = k * 2.4, 0.8 + 0.6 * k
        s.di("verde" if k % 3 == 0 else "sugo").palla("pezzo", (8 + d * math.cos(t), 18.0, 8 + d * math.sin(t)), r.uniform(0.5, 0.9), 6, 4, (1, 0.6, 1), 0.8)
    s.di("legno").tubo("mestolo", [(10.2, 17.6, 9.4, 0.5), (6.6, 21.4, 7.2, 0.42), (3.8, 24.4, 5.4, 0.5)], sides=7)
    return s


def palloncini():
    s = Cosa(8640).mat("filo", "#B9BBB5", "#F2F2EC").mat("peso", *DARK)
    paint = (("rosso", "#A31C1C", "#FF8074"), ("blu", "#1A4E9C", "#7FB8F5"), ("giallo", "#B98A16", "#FFE98A"), ("verde", "#1F6E3A", "#7FD68F"), ("rosa", "#A8487E", "#FFB3D9"))
    for name, a, b in paint:
        s.mat(name, a, b, 0.01)
    s.di("peso").giro("peso", (8, 8), [(0, 1.6), (0.3, 1.8), (1.2, 1.7), (1.8, 0.9), (2.2, 0.3)], 10)
    for k, (name, x, y, z) in enumerate((("rosso", 8.0, 26.2, 7.8), ("blu", 4.2, 21.8, 6.2), ("giallo", 11.6, 23.6, 9.6), ("verde", 6.4, 20.4, 11.6), ("rosa", 10.6, 18.8, 4.8))):
        s.di(name).giro("palloncino", (x, z), [(y - 3.1, 0.15), (y - 2.9, 0.4), (y - 2.6, 0.9), (y - 1.4, 2.0), (y, 2.5), (y + 1.3, 2.2), (y + 2.2, 1.2), (y + 2.55, 0.1)], 10, lit=lambda r, c: 0.95 if (r, c) in ((4, 5), (4, 6), (5, 5)) else 0.55 + 0.03 * r)
        s.giro("nodo", (x, z), [(y - 3.5, 0.45), (y - 3.1, 0.12)], 6)
        s.di("filo").tubo("filo", [(8, 1.8, 8), (lerp(8, x, 0.35), lerp(1.8, y, 0.4), lerp(8, z, 0.35)), (x, y - 3.4, z)], 0.07, 3)
    return s


def sacco_nero():
    s = Cosa(8650).mat("plastica", "#0F1114", "#585F68", 0.03)
    r = random.Random(17)
    waves = [(r.uniform(0, TAU), n) for n in (3, 5, 7)]
    s.di("plastica").giro("sacco", (8, 8), [(0, 3.0), (0.3, 4.1), (1.8, 4.6), (4.0, 4.5), (6.0, 3.9), (7.4, 2.7), (8.2, 1.3), (8.6, 0.65), (8.9, 0.6), (9.4, 1.3), (10.2, 1.7)], 14,
                              lambda y, t: 0.07 * sum(math.sin(n * t + p + 0.5 * y) for p, n in waves) * (0.6 if y < 7 else 1.5), lambda q, c: 0.45 + 0.28 * math.sin(5 * c + 1.7 * q))
    s.conca("bocca", (8, 8), [(10.2, 1.7), (9.2, 0.7)], 14, 0.2)
    s.anello("nodo", (8, 8.7, 8), 0.8, 0.28, sides=8, tube=4)
    return s


def perline(aperta):
    """The curtain of beads: sixteen strings, amber and green lozenges on white; hanging, or tied to a side with its red cord. The strings are drawn, their folds are faces."""
    def make():
        s = Cosa(8660, 64, 128).mat("legno", "#5E3C1E", "#C08A4E", 0.06).mat("laccio", "#8E1A18", "#F06052").mat("grano", "#7A3E10", "#F0B060")

        def bead(i, j):
            k, r = i // 3, j // 3
            if i % 3 == 2:
                return None
            a = abs((k * 2 + 1) % 16 - 8) + abs(r % 16 - 8)
            c = hexc("#B5651D" if a < 4 else "#F6E8C4" if a < 7 else "#3E7D4C" if a < 9 else "#F2EDDF")
            return mix(c, hexc("#2A1A0E"), 0.45) if j % 3 == 2 else mix(c, hexc("#FFFFFF"), 0.35) if i % 3 == 0 and j % 3 == 0 else c
        strings = s.region(48, 90, bead, 0.04)
        s.di("legno").scatola("stecca", (0.3, 30.7, 14.3), (15.7, 31.7, 15.7), 0.7, 0.2)
        for x in (1.6, 14.4):
            s.di("laccio").palla("gancio", (x, 31.2, 14.2), 0.35, 6, 4)
        cols, rows = 8, 7
        edge = lambda k, r: 0.5 + 15 * k / cols  # noqa: E731
        if aperta:
            def edge(k, r):  # gathered at the height of the hand, a little wider below
                t = r / (rows - 1)
                wide = lerp(15, 2.4, min(1, t / 0.46) ** 0.75) if t < 0.46 else lerp(2.4, 4.2, (t - 0.46) / 0.54)
                return 0.7 + wide * k / cols
        for k in range(cols):
            for r in range(rows - 1):
                y0, y1 = 30.7 - 30.0 * r / (rows - 1), 30.7 - 30.0 * (r + 1) / (rows - 1)
                wave = lambda q, v: 15.0 + (0.55 if aperta else 0.32) * math.sin(2.2 * q + 0.7 * v) * (0.3 + 0.7 * v / rows)  # noqa: E731
                pts = [(edge(k, r), y0, wave(k, r)), (edge(k + 1, r), y0, wave(k + 1, r)), (edge(k + 1, r + 1), y1, wave(k + 1, r + 1)), (edge(k, r + 1), y1, wave(k, r + 1))]
                uv = [strings.at(k / cols, r / (rows - 1)), strings.at((k + 1) / cols, r / (rows - 1)), strings.at((k + 1) / cols, (r + 1) / (rows - 1)), strings.at(k / cols, (r + 1) / (rows - 1))]
                keep, s.shaded = s.shaded, False
                for away in (-9, 9):
                    s.quad("statua", "fili", pts, uv, towards=(pts[0][0], y0, 15 + away))
                s.shaded = keep
        if aperta:
            s.di("laccio").anello("laccio", (1.9, 16.9, 15.0), 1.55, 0.32, sides=10, tube=5, big2=0.9)
            s.tubo("nappa", [(3.4, 16.8, 14.4, 0.25), (3.6, 13.6, 14.2, 0.5), (3.6, 12.6, 14.2, 0.2)], sides=6)
        return s
    return make


def canna():
    """The rod of who is in no hurry: on its forked stick, the line in the water with its float, the bucket with two breams, the box of the hooks."""
    s = Cosa(8670, 64, 64).mat("legno", "#5E3C1E", "#B98650", 0.06).mat("carbonio", "#15181C", "#5C6670").mat("sughero", "#9A6430", "#E8B87C", 0.08).mat("acciaio", *STEEL)
    s.mat("rosso", "#A31C1C", "#FF7A6A").mat("bianco", "#C9CCC6", "#FFFFFF").mat("secchio", "#164A86", "#6FB0EE").mat("acqua", "#2B5B70", "#7FB4C6").mat("pesce", "#6B7F8C", "#E4EDF2").mat("verde", "#1C5A3A", "#6CC98A").mat("filo", "#B9C6CC", "#F4FAFC")
    s.di("legno").tubo("forcella", [(8, 0, 5.6, 0.55), (8, 7.6, 5.2, 0.5)], sides=6)
    for x in (-1, 1):
        s.tubo("forca", [(8, 7.4, 5.2, 0.45), (8 + 1.1 * x, 9.6, 5.0, 0.32)], sides=5)
    # the rod, from its butt on the ground, bending a little at the tip
    path = [(8, 0.7, 15.0, 0.62), (8, 4.6, 10.6, 0.6), (8, 9.0, 5.0, 0.46), (8, 16.6, -4.6, 0.34), (8, 22.6, -13.2, 0.22), (8, 25.4, -19.0, 0.12)]
    s.di("sughero").tubo("impugnatura", path[:2], sides=8)
    s.di("carbonio").tubo("canna", path[1:], sides=6)
    s.di("rosso").palla("cimino", (8, 25.5, -19.2), 0.32, 6, 4)
    for x, y, z, _ in path[2:5]:
        s.di("acciaio").anello("passante", (x, y - 0.75, z), 0.42, 0.09, axis="z", sides=8, tube=3)
    s.di("acciaio").palla("mulinello", (8, 4.0, 9.4), 1.15, 9, 6, (0.8, 1, 1), 0.7)
    s.tubo("manovella", [(8.9, 4.0, 9.4, 0.2), (10.2, 4.0, 9.4, 0.2), (10.3, 5.0, 8.8, 0.2)], sides=5)
    s.di("carbonio").palla("pomello", (10.3, 5.2, 8.7), 0.42, 6, 4)
    s.di("filo").tubo("lenza", [(8, 25.3, -19.1), (8, 2.0, -20.6), (8, -10.0, -21.4)], 0.05, 3)
    s.di("rosso").giro("galleggiante", (8, -21.4), [(-9.8, 0.15), (-9.2, 0.6), (-8.7, 0.62)], 8)
    s.di("bianco").giro("galleggiante", (8, -21.4), [(-8.7, 0.62), (-8.1, 0.45), (-7.0, 0.08)], 8)
    # the bucket
    at = (13.0, 11.4)
    s.di("secchio").giro("secchio", at, [(0, 1.9), (0.3, 2.1), (5.0, 2.75), (5.3, 2.95), (5.5, 2.8)], 12)
    s.conca("secchio", at, [(5.5, 2.75), (3.6, 2.5)], 12, 0.35)
    s.di("acqua").disco("acqua", at, 3.7, 2.5, sides=12, lit=0.7)
    for a, dx, dz in ((0.5, -0.5, 0.6), (2.6, 0.7, -0.7)):
        c, d = math.cos(a), math.sin(a)
        s.di("pesce").tubo("pesce", [(at[0] + dx - 1.5 * c, 3.85, at[1] + dz - 1.5 * d, 0.1), (at[0] + dx - 0.6 * c, 3.9, at[1] + dz - 0.6 * d, 0.62), (at[0] + dx + 0.8 * c, 3.9, at[1] + dz + 0.8 * d, 0.4), (at[0] + dx + 1.4 * c, 3.9, at[1] + dz + 1.4 * d, 0.1)], sides=7, flat=0.6)
    s.di("acciaio").anello("manico", (at[0], 5.2, at[1]), 2.75, 0.13, axis="z", sides=12, tube=3, first=0.1, last=math.pi - 0.1)
    # the box of the hooks, open
    s.di("verde").scatola("cassetta", (1.2, 0, 9.6), (6.2, 2.2, 12.8), 0.6, 0.2)
    s.scatola("coperchio", (1.2, 2.2, 12.6), (6.2, 5.0, 13.1), 0.7, 0.1)
    for k in range(3):
        s.di("rosso" if k == 1 else "bianco").palla("piombo", (2.4 + 1.3 * k, 2.35, 11.2), 0.42, 6, 4)
    return s


def maglia(s, w, h, step, colour, square=False, gone=0.0, seed=3):
    """A net: threads of one pixel and nothing between them; gone is how much of it has worn out."""
    c, r = hexc(colour), random.Random(seed)
    holes = [(r.uniform(0, w), r.uniform(0, h), r.uniform(3, 7)) for _ in range(int(gone * 10))]

    def at(i, j):
        if any(math.hypot(i - x, j - y) < d for x, y, d in holes):
            return None
        on = i % step == 0 or j % step == 0 if square else (i + j) % step == 0 or (i - j) % step == 0
        return shade_(c, 0.86 + 0.14 * ((i * 7 + j * 3) % 5) / 4) if on else None
    return s.region(w, h, at, 0.02)


def shade_(c, k):
    return tuple(max(0, min(255, round(v * k))) for v in c)


def rete_tonda(s, group, at, rows, region, sides, turns=1.0):
    """A net round something: rings (y, radius) with the drawing wrapped round them, seen from inside and from outside."""
    ring = lambda y, r: [(at[0] + r * math.cos(TAU * k / sides), y, at[1] + r * math.sin(TAU * k / sides)) for k in range(sides + 1)]  # noqa: E731
    keep, s.shaded = s.shaded, False
    for n in range(len(rows) - 1):
        a, b = ring(*rows[n]), ring(*rows[n + 1])
        for k in range(sides):
            uv = [region.at((k * turns / sides) % 1.0001, n / (len(rows) - 1)), region.at(((k + 1) * turns / sides) % 1.0001 or 1, n / (len(rows) - 1)),
                  region.at(((k + 1) * turns / sides) % 1.0001 or 1, (n + 1) / (len(rows) - 1)), region.at((k * turns / sides) % 1.0001, (n + 1) / (len(rows) - 1))]
            for away in (0, 1):
                mid = (at[0], (rows[n][0] + rows[n + 1][0]) / 2, at[1])
                s.quad("statua", group, [a[k], a[k + 1], b[k + 1], b[k]], uv, **({"inside": mid} if away else {"towards": mid}))
    s.shaded = keep


def canestro():
    """The basket of the courts: the padded base and post, the clear board with its square, the iron round, the net of white cord that closes a little at the bottom."""
    s = Cosa(8680, 128, 64).mat("imbottito", "#4A0F1C", "#A53A4E").mat("acciaio", "#20262E", "#5C6878").mat("ferro", "#A8420E", "#FF9A4E").mat("bianco", "#B9C2C6", "#F6FAFA")
    board = s.region(58, 34, lambda i, j: hexc("#C9473C") if (19 <= i <= 38 and 13 <= j <= 31) and (i in (19, 20, 37, 38) or j in (13, 14, 30, 31)) else hexc("#FFFFFF") if i < 2 or i > 55 or j < 2 or j > 31
                     else (214, 228, 234, 255) if (i + j) % 23 > 2 else (238, 246, 248, 255), 0.004)
    s.di("imbottito").scatola("zavorra", (-1, 0, 4), (17, 8, 16), 0.6, 1.2)
    s.tubo("palo", [(8, 8, 10, 2.9), (8, 31, 10, 2.9), (8, 32, 10, 2.2)], sides=10)
    s.di("acciaio").tubo("palo", [(8, 31.6, 10, 1.25), (8, 55.6, 10, 1.15)], sides=8)
    for x in (6.6, 9.4):
        s.tubo("braccio", [(x, 53.4, 9.6), (x, 53.4, -5.8)], 0.55, 6)
        s.tubo("puntone", [(x, 42.8, 9.6), (x, 50.0, -5.8)], 0.42, 6)
    a, b = (-6.4, 46), (22.4, 62.8)
    s.pannello("tabellone", [(b[0], b[1], -7), (a[0], b[1], -7), (a[0], a[1], -7), (b[0], a[1], -7)], board, back=True)
    for p, q in (((a[0], a[1]), (b[0], a[1])), ((a[0], b[1]), (b[0], b[1])), ((a[0], a[1]), (a[0], b[1])), ((b[0], a[1]), (b[0], b[1]))):
        s.di("bianco").tubo("cornice", [(p[0], p[1], -6.6), (q[0], q[1], -6.6)], 0.42, 5)
    s.di("imbottito").tubo("bordo", [(a[0], a[1] - 0.2, -6.6), (b[0], a[1] - 0.2, -6.6)], 0.7, 6)
    hoop = (8, 48.8, -10.9)
    s.di("ferro").anello("ferro", hoop, 3.5, 0.32, sides=18, tube=6)
    s.scatola("attacco", (6.4, 47.6, -7.6), (9.6, 49.4, -7.0), 0.6, 0.2)
    s.tubo("mensola", [(8, 48.6, -7.2), (8, 48.7, -7.8)], 0.6, 6)
    for k in range(12):  # the hooks
        t = TAU * (k + 0.5) / 12
        s.di("bianco").palla("gancio", (8 + 3.5 * math.cos(t), 48.4, -10.9 + 3.5 * math.sin(t)), 0.22, 4, 3)
    net = maglia(s, 72, 24, 6, "#F4F4EE")
    rete_tonda(s, "rete", (hoop[0], hoop[2]), [(48.4, 3.45), (46.6, 3.0), (44.4, 2.35), (42.0, 2.2), (41.0, 2.4)], net, 12)
    return s


def porta():
    """The five-a-side goal: three metres by two, white tubes, the grey frame behind, a net one sees through."""
    s = Cosa(8690, 128, 128).mat("bianco", "#A9ABA4", "#FFFFFF", 0.02).mat("grigio", "#444C52", "#9AA4AA")
    t, d = 0.66, 9.6
    s.di("bianco").tubo("palo", [(t, 0, t), (t, 31.4, t)], t, 10)
    s.tubo("palo", [(48 - t, 0, t), (48 - t, 31.4, t)], t, 10)
    s.tubo("traversa", [(0, 31.4, t), (48, 31.4, t)], t, 10)
    for x in (t, 48 - t):
        s.di("bianco").palla("giunto", (x, 31.4, t), t * 1.08, 8, 6)
        s.di("grigio").tubo("telaio", [(x, 31.2, t * 2), (x, 31.0, 4.4), (x, 29.6, 5.4), (x, 1.0, d)], 0.38, 6)
        s.tubo("terra", [(x, 0.5, t * 2), (x, 0.5, d)], 0.38, 6)
    s.tubo("dietro", [(t, 0.5, d), (48 - t, 0.5, d)], 0.38, 6)
    s.tubo("dietro", [(t, 30.9, 4.5), (48 - t, 30.9, 4.5)], 0.32, 6)
    back, side = maglia(s, 96, 64, 5, "#F3F3EC", True, 0.12, 5), maglia(s, 20, 62, 5, "#F3F3EC", True)
    # the net hangs: it bellies out a little between its hooks
    n, rows = 6, [(30.8, 4.6), (24, 6.4), (16, 8.3), (8, 9.6), (0.6, d)]
    for r in range(len(rows) - 1):
        for k in range(n):
            u0, u1 = k / n, (k + 1) / n
            put = lambda u, q: (0.7 + 46.6 * u, rows[q][0], rows[q][1] + (0.9 * math.sin(math.pi * u) if 0 < q < len(rows) - 1 else 0))  # noqa: E731
            v0, v1 = r / (len(rows) - 1), (r + 1) / (len(rows) - 1)
            keep, s.shaded = s.shaded, False
            for away in (-99, 99):
                s.quad("statua", "rete", [put(u0, r), put(u1, r), put(u1, r + 1), put(u0, r + 1)], [back.at(u0, v0), back.at(u1, v0), back.at(u1, v1), back.at(u0, v1)], towards=(24, 16, away))
            s.shaded = keep
    for x in (0.7, 47.3):
        for r in range(len(rows) - 1):
            (y0, z0), (y1, z1) = rows[r], rows[r + 1]
            keep, s.shaded = s.shaded, False
            for away in (-99, 99):
                s.quad("statua", "rete", [(x, y0, t), (x, y0, z0), (x, y1, z1), (x, y1, t)], [side.at(0, r / 4), side.at(z0 / 10, r / 4), side.at(z1 / 10, (r + 1) / 4), side.at(0, (r + 1) / 4)], towards=(x + away, 16, 5))
            s.shaded = keep
    top = maglia(s, 96, 10, 5, "#F3F3EC", True)
    s.pannello("rete", [(47.3, 31.0, t), (0.7, 31.0, t), (0.7, 30.9, 4.5), (47.3, 30.9, 4.5)], top, back=True)
    return s


def nassa():
    """The creel: three hoops of cane, the ribs, the net between them with its mouth, the float beside it."""
    s = Cosa(8700, 64, 64).mat("canna", "#6E4C22", "#D9AE6A", 0.06).mat("sughero", "#B5521C", "#FF9A55").mat("bianco", "#C9CCC6", "#FFFFFF").mat("cima", "#7E6A44", "#D8C390")
    for y, r in ((0.45, 3.9), (4.9, 4.1), (9.2, 3.5)):
        s.di("canna").anello("cerchio", (8, y, 8), r, 0.34, sides=14, tube=5)
    for k in range(8):
        t = TAU * (k + 0.5) / 8
        s.tubo("costa", [(8 + r * math.cos(t), y, 8 + r * math.sin(t)) for y, r in ((0.4, 3.9), (2.6, 4.15), (4.9, 4.1), (7.4, 3.9), (9.2, 3.5))], 0.2, 4)
    net = maglia(s, 60, 24, 4, "#5FA98C")
    rete_tonda(s, "rete", (8, 8), [(0.4, 3.85), (2.6, 4.1), (4.9, 4.05), (7.4, 3.85), (9.2, 3.45)], net, 14)
    lid = maglia(s, 24, 24, 4, "#5FA98C", seed=4)
    for y in (0.3, 9.3):
        s.pannello("rete", [(10.9, y, 5.1), (5.1, y, 5.1), (5.1, y, 10.9), (10.9, y, 10.9)], lid, back=True)
    s.di("canna").anello("bocca", (8, 9.5, 8), 1.5, 0.28, sides=10, tube=4)
    rete_tonda(s, "imbuto", (8, 8), [(9.4, 1.45), (7.2, 0.95), (5.6, 0.75)], lid, 8)
    s.di("sughero").palla("galleggiante", (13.4, 1.25, 12.6), 1.25, 9, 6)
    s.di("bianco").anello("banda", (13.4, 1.25, 12.6), 1.2, 0.18, sides=10, tube=3)
    s.di("cima").tubo("cima", [(11.6, 0.5, 9.4), (12.8, 0.25, 10.4), (11.4, 0.25, 12.2), (12.4, 0.4, 12.6)], 0.2, 4)
    return s


def scafo(stage, tones=None):
    """A gozzo of five metres and a half on its stocks, double-ended as they are here, bow to the water: 0 the keel and the ribs, 1 the planks, 2 painted and ready; tones: the sides, the stripe, the bottom of one of the other
    paints (gen_arredi_textures.GOZZI, phase 25 [IT-46])."""
    def make():
        s = Cosa(8720 + stage, 64, 128).mat("quercia", "#4E3019", "#9C6B3C", 0.07).mat("pino", "#8E6230", "#E6BE84", 0.06).mat("bianco", "#B4B8B2", "#FFFFFF", 0.015).mat("azzurro", "#1B4E86", "#6FAEE6").mat("rosso", "#7E1A16", "#E0604E")
        for name, tone in zip(("bianco", "azzurro", "rosso"), tones or ()):
            r, g, b = (int(tone[k:k + 2], 16) for k in (1, 3, 5))
            s.mat(name, "#%02X%02X%02X" % (r * 5 // 9, g * 5 // 9, b * 5 // 9), "#%02X%02X%02X" % tuple(min(255, c + (255 - c) // 3) for c in (r, g, b)), 0.015)
        s.mat("vecchio", "#4A4038", "#8E8070", 0.08)
        z_at = lambda t: 12.5 - 89.0 * t  # noqa: E731  from the stern to the bow
        end = lambda t: abs(2 * t - 1)  # noqa: E731
        half = lambda t: 14.6 * max(0.0, 1 - end(t) ** 2.7) ** 0.72  # noqa: E731
        low = lambda t: 9.6 + 5.5 * end(t) ** 5  # noqa: E731
        high = lambda t: 25.0 + (6.4 if t > 0.5 else 4.2) * end(t) ** 2.2  # noqa: E731

        def at(t, q, hand, off=0.0):
            """A point of the skin: t along the boat, q from the keel (0) to the gunwale (1)."""
            a = q * math.pi / 2
            x = (half(t) + off) * math.sin(a) ** 0.62 if q > 0 else 0
            return 16 + hand * x, low(t) + (high(t) - low(t)) * (1 - math.cos(a)) ** 0.78, z_at(t)
        # the stocks and the props
        for z in (1.5, -31, -64):
            s.di("vecchio").scatola("cavalletto", (3, 5.6, z), (29, 8.0, z + 3.2), 0.6, 0.4)
            for x in (6.4, 25.6):
                s.tubo("gamba", [(x, 6.2, z + 1.6), (x + (-2.6 if x < 16 else 2.6), 0, z + 1.6)], 1.0, 4)
        for t, hand in ((0.3, 1), (0.3, -1), (0.7, 1), (0.7, -1)):
            p = at(t, 0.72, hand, 0.6)
            s.di("pino").tubo("puntello", [p, (16 + hand * 23, 0.2, p[2])], 0.55, 4)
        # keel, stem and sternpost
        s.di("quercia")
        s.scatola("chiglia", (14.7, 7.6, -70), (17.3, 10.6, 7), 0.55, 0.3)
        for sign, t0, t1 in ((1, 0.94, 1.0), (-1, 0.06, 0.0)):
            s.tubo("dritto", [(16, 8.6, z_at(0.9 if sign > 0 else 0.1), 1.3), (16, low(t0) + 0.2, z_at(t0), 1.35), (16, (low(t1) + high(t1)) / 2, z_at(t1) - sign * 0.6, 1.25), (16, high(t1) + (3.4 if sign > 0 else 2.0), z_at(t1) - sign * 1.6, 1.0)], sides=6)
        ribs = [0.12 + 0.095 * k for k in range(9)]
        for t in ribs:
            for hand in (1, -1):
                s.di("quercia" if stage < 2 else "bianco").tubo("ordinata", [at(t, q, hand, -0.9 if stage < 2 else -1.7) for q in ((0, 0.22, 0.45, 0.7, 0.92, 1.06 if stage == 0 else 0.99))], 0.72, 4, 0.62)
        if stage == 0:
            for q in (0.55, 0.96):  # the battens that hold the shape
                for hand in (1, -1):
                    s.di("pino").tubo("forma", [at(t, q, hand, 0.5) for t in (0.03, 0.12, 0.25, 0.4, 0.55, 0.7, 0.85, 0.97)], 0.42, 4, 0.75)
            return s
        rows = [q / 7 for q in range(8 if stage == 2 else 7)]
        cols = [0, 0.04, 0.1, 0.2, 0.33, 0.47, 0.6, 0.73, 0.84, 0.93, 0.98, 1.0]
        for hand in (1, -1):
            for r in range(len(rows) - 1):
                for c in range(len(cols) - 1):
                    a, b, u, v = cols[c], cols[c + 1], rows[r], rows[r + 1]
                    face = [at(a, u, hand), at(b, u, hand), at(b, v, hand), at(a, v, hand)]
                    mid = (16, 18, (face[0][2] + face[1][2]) / 2)
                    name = "pino" if stage == 1 else "rosso" if r < 3 else "azzurro" if r == len(rows) - 2 else "bianco"
                    lit = (0.62 + 0.1 * ((r + c // 3) % 2)) if stage == 1 else 0.74 - 0.03 * (r % 2)
                    s.di(name)
                    s.quad("statua", "fasciame", face, [s.tone(lit - (0.14 if k > 1 and stage == 1 else 0), k) for k in range(4)], mid)
                    s.di("pino" if stage == 1 else "bianco")
                    s.quad("statua", "fodera", [at(a, u, hand, -0.35), at(b, u, hand, -0.35), at(b, v, hand, -0.35), at(a, v, hand, -0.35)], [s.tone(0.36, k) for k in range(4)], towards=(16, 60, mid[2]))
        if stage == 2:
            for hand in (1, -1):
                s.di("quercia").tubo("trincarino", [at(t, 1.0, hand, 0.25) for t in (0.0, 0.06, 0.14, 0.26, 0.4, 0.55, 0.7, 0.83, 0.93, 1.0)], 0.62, 5, 0.7)
            for t in (0.28, 0.5, 0.71):  # the thwarts
                w = half(t) - 0.6
                y = high(t) - 4.6
                s.di("pino").scatola("banco", (16 - w, y, z_at(t) - 2), (16 + w, y + 1, z_at(t) + 2), 0.7, 0.25)
        else:
            s.di("pino")
            for k in range(3):  # what is left of a plank, across the boat
                s.scatola("tavola", (4 + 3 * k, 26.2 + 0.9 * k, -30 - 9 * k), (28 - 2 * k, 27.0 + 0.9 * k, -27.4 - 9 * k), 0.7, 0.15)
        return s
    return make


def banco_ascia():
    """The bench of the shipwright: the adze, the plane with its curl of wood, the mallet, the vice, the shavings on the ground."""
    s = Cosa(8730, 64, 64).mat("pino", "#8E6230", "#E6BE84", 0.07).mat("quercia", "#4E3019", "#9C6B3C", 0.07).mat("ferro", "#30363B", "#9FA9AF").mat("truciolo", "#B98A4E", "#FBE3B4", 0.05)
    s.di("pino")
    for k in range(3):
        s.scatola("piano", (0, 12.4, 3 + 3.4 * k), (32, 14.2, 6.3 + 3.4 * k), 0.66 + 0.05 * (k % 2), 0.2)
    s.di("quercia")
    for x in (3, 29):
        for z in (4.4, 11.8):
            s.tubo("gamba", [(x, 12.4, z, 1.2), (x, 0, z, 1.05)], sides=4)
        s.tubo("traversa", [(x, 4.6, 4.4), (x, 4.6, 11.8)], 0.8, 4)
    s.tubo("traversa", [(3, 4.6, 8), (29, 4.6, 8)], 0.8, 4)
    s.di("quercia").tubo("ascia", [(6, 14.8, 5.0, 0.42), (10, 15.6, 5.6, 0.45), (15.6, 15.3, 6.4, 0.5)], sides=6)
    s.di("ferro").scatola("ascia_ferro", (15.0, 14.3, 4.4), (16.4, 17.4, 8.2), 0.75, 0.25)
    s.doppio("lama", [(15.0, 14.4, 4.4), (15.0, 14.4, 8.2), (12.6, 14.25, 7.9), (12.6, 14.25, 4.7)], 0.9, 0.6)
    s.di("pino").scatola("pialla", (20.6, 14.2, 5.4), (27.4, 16.2, 8.4), 0.6, 0.3)
    s.di("quercia").tubo("pialla_presa", [(25.8, 16.1, 6.9, 0.7), (26.4, 18.0, 6.9, 0.55), (25.4, 18.6, 6.9, 0.4)], sides=6)
    s.di("ferro").scatola("pialla_ferro", (23.2, 15.6, 6.0), (23.8, 17.9, 7.8), 0.8, 0.1)
    s.di("truciolo")
    for k, (x, y, z, r) in enumerate(((23.0, 18.0, 6.9, 0.9), (22, 14.9, 10.4, 0.7), (8, 0.8, 3, 0.8), (13, 0.7, 1.4, 0.9), (19, 0.6, 4.4, 0.7), (26, 0.7, 2.4, 0.8), (17, 14.9, 10.8, 0.6))):
        s.anello("truciolo", (x, y, z), r, 0.16, axis="xyz"[k % 3], sides=9, tube=3, last=5.4)
    s.di("quercia").scatola("mazzuolo", (6.2, 14.2, 9.6), (10.4, 16.8, 12.0), 0.6, 0.4)
    s.tubo("mazzuolo_manico", [(8.3, 15.5, 11.8), (9.4, 15.0, 15.2)], 0.4, 5)
    s.di("ferro").scatola("morsa", (1.4, 9.4, 1.6), (6.0, 14.2, 2.8), 0.6, 0.2)
    s.tubo("morsa_vite", [(3.7, 11.4, 3.0), (3.7, 11.4, 0.2)], 0.45, 6)
    s.tubo("morsa_leva", [(2.4, 11.4, 0.3), (5.0, 11.4, 0.3)], 0.22, 5)
    return s


def pentola_pece():
    s = Cosa(8740, 64, 64).mat("ghisa", "#0F1113", "#5A636A").mat("pece", "#050504", "#4A443A").mat("legno", "#4E3019", "#A8743F", 0.07).mat("cenere", "#4A4643", "#B9B2A8", 0.1)
    s.mat("brace", "#8E1F08", "#FF9A3E", 0.1)
    s.di("ghisa").giro("pentola", (8, 8), [(3.4, 1.4), (3.8, 3.2), (5.6, 4.4), (8.4, 4.6), (10.4, 4.1), (11.2, 4.5), (11.5, 4.4)], 14)
    s.conca("pentola", (8, 8), [(11.5, 4.35), (10.2, 3.95)], 14, 0.3)
    s.di("pece").disco("pece", (8, 8), 10.3, 4.0, sides=14, lit=0.5, folds=0.05)
    s.di("ghisa").anello("manico", (8, 11.2, 8), 4.6, 0.28, axis="z", sides=12, tube=4, first=0.1, last=math.pi - 0.1)
    for k in range(3):
        t = TAU * (k + 0.3) / 3
        s.tubo("piede", [(8 + 3.4 * math.cos(t), 4.6, 8 + 3.4 * math.sin(t)), (8 + 5.2 * math.cos(t), 0, 8 + 5.2 * math.sin(t))], 0.45, 5)
    r = random.Random(41)
    for k in range(9):
        t, d = r.uniform(0, TAU), r.uniform(0, 3.2)
        s.di("brace" if k % 3 else "cenere", 11 if k % 3 else 0).palla("brace", (8 + d * math.cos(t), 0.6, 8 + d * math.sin(t)), r.uniform(0.6, 1.1), 6, 4, (1, 0.7, 1), 0.7)
    for k in range(5):
        t = TAU * k / 5 + 0.4
        s.di("legno").tubo("ceppo", [(8 + 1.0 * math.cos(t), 0.9, 8 + 1.0 * math.sin(t)), (8 + 6.6 * math.cos(t), 0.6, 8 + 6.6 * math.sin(t))], 0.6, 5)
    s.di("legno").tubo("pennello", [(9.2, 9.4, 8.6, 0.42), (11.6, 17.6, 9.6, 0.36)], sides=6)
    s.di("pece").tubo("setole", [(8.7, 8.8, 8.4, 0.5), (9.4, 10.6, 8.7, 0.8)], sides=6)
    return s


def catasta():
    s = Cosa(8750, 64, 64).mat("pino", "#8E6230", "#E6BE84", 0.07).mat("listello", "#4E3019", "#8E6A44", 0.07)
    r = random.Random(9)
    for k in range(5):
        y = 1.2 + 2.5 * k
        for q in range(3 if k < 4 else 2):
            a, b = r.uniform(-0.8, 0.6), r.uniform(-0.8, 0.8)
            s.di("pino").scatola("tavola", (0.8 + a, y, 2.0 + 4.2 * q), (31.0 + b, y + 1.3, 5.8 + 4.2 * q), 0.58 + 0.12 * r.random(), 0.12)
        for x in (4, 15.2, 26.4):
            s.di("listello").scatola("listello", (x, y - 1.2, 1.9), (x + 1.5, y, 14.2), 0.6, 0.1)
    return s


def stendireti():
    """The nets hung to dry between two forks: green, with their corks, some already mended with another thread."""
    s = Cosa(8760, 128, 64).mat("palo", "#5E4A34", "#B49870", 0.07).mat("sughero", "#B5521C", "#FF9A55").mat("corda", "#7E6A44", "#D8C390")
    s.di("palo").tubo("palo", [(0.6, 27.2, 8), (16, 26.6, 8), (32, 26.7, 8), (47.4, 27.4, 8)], 0.62, 6)
    for x, lean in ((3, -1.4), (45, 1.4)):
        s.tubo("forca", [(x + lean * 0.6, 0, 6.2, 0.8), (x, 26.4, 7.6, 0.6)], sides=5)
        s.tubo("forca", [(x + lean * 0.6, 0, 9.8, 0.8), (x, 26.4, 8.4, 0.6)], sides=5)
    a, b = maglia(s, 90, 26, 5, "#4F9F80", False, 0.06, 7), maglia(s, 40, 26, 5, "#C98A4E", False, 0.0, 8)
    keep = s.shaded
    for x0, x1, deep, region, bulge in ((4.5, 34, 20, a, 1.2), (30, 43.5, 15, b, -1.0)):
        n = 8
        for side in (1, -1):  # it goes over the pole and hangs on both sides
            for k in range(n):
                u0, u1 = k / n, (k + 1) / n
                put = lambda u, v: (x0 + (x1 - x0) * u + 1.2 * v * math.sin(5 * u + side), 27.2 - (deep if side > 0 else deep * 0.7) * v * (0.86 + 0.14 * math.sin(7 * u + side)), 8 + side * (0.7 + (1.5 + bulge * math.sin(4 * u)) * v))  # noqa: E731,B023
                for r in range(3):
                    v0, v1 = r / 3, (r + 1) / 3
                    s.shaded = False
                    for away in (-99, 99):
                        s.quad("statua", "rete", [put(u0, v0), put(u1, v0), put(u1, v1), put(u0, v1)], [region.at(u0, v0), region.at(u1, v0), region.at(u1, v1), region.at(u0, v1)], towards=(20, 14, away))
                    s.shaded = keep
            s.di("corda").tubo("corda", [put(k / 6, 1.0) for k in range(7)], 0.16, 4)
            for k in range(0, 7, 2):
                s.di("sughero").palla("sughero", put(k / 6, 1.0), 0.7, 6, 4, (1.2, 0.8, 1), 0.7)
    return s


LIDO = {"blu": ("#17457E", "#5E9BE0"), "giallo": ("#B07F10", "#FFDB5C"), "verde": ("#1C6B3C", "#6CC98A"), "rosso": ("#8E1A18", "#F06052"), "arancio": ("#A8480E", "#FFA04E")}
MERCATO = {"bianco": ("#A8A89C", "#FFFFFF"), "verde": ("#17512E", "#5DAA75"), "rosso": ("#7E1A1A", "#D9544A"), "azzurro": ("#25628E", "#8CC6EC")}
PASTI = {"pomodoro": (("#B98A3E", "#FFE0A0"), ("#8E1F14", "#F0604A")), "busiate": (("#A8702E", "#F2C27C"), ("#5C7A2A", "#C9D67E")), "cuscus": (("#C9962E", "#FFE9A8"), ("#A34A1E", "#F2A060"))}

# what is drawn: the export of the boxes it goes beside -> how to make it; a list for the pieces that come in several shapes, a dictionary for those that come in several paints
TUTTI = {
    "mucchio_sale": [sale(k) for k in range(3)], "masso_frana": [masso(k) for k in range(3)], "masso_marmo": [masso(k, "#9C8F76", "#FFF8E8") for k in (3, 5, 6)], "rete_pesca": [rete(k) for k in range(3)],
    "serbatoio_tetto": serbatoio, "macchina_caffe_leva": caffettiera, "lampara": lampara, "melone_appeso": meloni, "alloro_porta": alloro, "fascine_potatura": fascine, "rovi": rovi,
    "ombrellone_lido": {k: (lambda c=c: lido(c)) for k, c in LIDO.items()}, "ombrellone_lido_chiuso": {k: (lambda c=c: lido_chiuso(c)) for k, c in LIDO.items()},
    "ombrellone_mercato": {k: (lambda c=c: mercato(c)) for k, c in MERCATO.items()},
    "sacco_boxe": sacco, "cyclette": cyclette, "biliardo": biliardo, "biliardo_in_gioco": lambda: biliardo(False), "calcio_balilla": balilla,
    "quadara": quadara, "lampadario": lampadario, "wc": tazza, "bidet": bide, "vasca": tinozza, "lavabo": lavabo, "damigiana": damigiana, "vaso_basilico": basilico, "pianta_salotto": pianta,
    "affettatrice": affettatrice, "bilancia_bottega": bilancia, "coperto": {k: (lambda c=c: coperto(*c)) for k, c in PASTI.items()}, "lettino_medico": lettino,
    "anfora_fondale": anfora, "vetrina_anfora": teca, "pentolone_panelle": pentolone_panelle, "pentolone_sagra": pentolone_sagra, "palloncini_festa": palloncini, "sacco_nero": sacco_nero,
    "tenda_perline": perline(False), "tenda_perline_aperta": perline(True), "canna_riposo": canna,
    "canestro": canestro, "porta_calcetto": porta, "nassa": nassa,
    "scafo_ordinate": scafo(0), "scafo_fasciame": scafo(1), "scafo_dipinto": scafo(2), "scafo_rosso": scafo(2, ("#B23A2E", "#F2F0E8", "#2C3F55")), "scafo_verde": scafo(2, ("#F2F0E8", "#2F7A55", "#7A3426")),
    "scafo_giallo": scafo(2, ("#E3B83A", "#25598A", "#A63A2C")), "banco_ascia": banco_ascia, "pentola_pece": pentola_pece, "catasta_tavole": catasta, "stenditoio_reti": stendireti,
}
# the sheet of the pieces in several paints is named after the one the boxes have
STEMS = {"ombrellone_lido": "telo_lido", "ombrellone_lido_chiuso": "telo_lido_chiuso", "ombrellone_mercato": "ombrellone", "coperto": "piatti"}


def fatti(names):
    """Every shape and paint of the pieces asked for: (export, sheet, model, whether its faces are to be written)."""
    for name in names:
        how = TUTTI[name]
        if isinstance(how, list):
            for k, make in enumerate(how):
                yield name if k == 0 else "%s_%d" % (name, k), name if k == 0 else "%s_%d" % (name, k), quadrato(make()), True
        elif isinstance(how, dict):
            for k, (paint, make) in enumerate(how.items()):
                yield name, STEMS[name] + "_" + paint, quadrato(make()), k == 0
        else:
            yield name, name, quadrato(how()), True


def main(argv):
    out = argv[argv.index("--foglio") + 1] if "--foglio" in argv else None
    names = [a for a in argv if not a.startswith("--") and a != out] or list(TUTTI)
    if out:
        foglio(out, {sheet: m for _, sheet, m, first in fatti(names) if first})
        return
    mcp, made = Mcp(), {}
    try:
        for name, sheet, m, first in fatti(names):
            if first:
                faces = m.scrivi(name, sheet)
                made[name] = [(q[2], q[3]) for q in m.quads]
                m.bones = {"statua": (None, (0, 0, 0), (0, 0, 0))}
                m.project(mcp, "facce", name, [(sheet + "_facce", m.img)])
                print("%-26s %4d faces, sheet %dx%d" % (name, faces, *m.size))
            else:
                if len(made[name]) != len(m.quads):
                    raise SystemExit("%s: the paint %s has other faces" % (name, sheet))
                m.scrivi("scarto", sheet)
    finally:
        mcp.close()
        waste = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "art", "blockbench", "facce", "scarto.facce.json")
        if os.path.exists(waste):
            os.remove(waste)


if __name__ == "__main__":
    main(sys.argv[1:])
