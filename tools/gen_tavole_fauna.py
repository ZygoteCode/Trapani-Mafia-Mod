#!/usr/bin/env python3
"""
The plates of the animals of the country (phase 29 [AR-8, AR-23]): each species of armi/fauna.json as coloured shapes drawn by us, as in a field guide, enough to tell one from another. The same shapes are on the pages of the phone (the
manual, the questions of the exam, the card of the season) and on the board that hangs in the classroom (tools/gen_tiro.py paints them there).

    python -X utf8 -P tools/gen_tavole_fauna.py [picture.png]      writes armi/tavole.json; with a name, also a sheet with all of them to look at

A plate is LARGA wide and ALTA high, y goes down; the animals look to the right.
"""
import json
import math
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "src", "features", "armi", "main", "resources", "data", "trapani_mafia", "armi")
LARGA, ALTA = 150, 84
TAVOLE = {}


def tavola(function):
    TAVOLE[function.__name__] = function
    return function


# ---------------------------------------------------------------- shapes

def curva(points, steps=5, closed=True):
    """A smooth line through some points."""
    n, out = len(points), []
    for k in range(n if closed else n - 1):
        p0, p1, p2, p3 = (points[(k + d) % n] if closed else points[min(n - 1, max(0, k + d))] for d in (-1, 0, 1, 2))
        for s in range(steps):
            t = s / steps
            out.append(tuple(0.5 * (2 * p1[i] + (p2[i] - p0[i]) * t + (2 * p0[i] - 5 * p1[i] + 4 * p2[i] - p3[i]) * t * t + (3 * p1[i] - p0[i] - 3 * p2[i] + p3[i]) * t ** 3) for i in (0, 1)))
    return out if closed else [*out, points[-1]]


def ovale(cx, cy, rx, ry, turn=0, n=22):
    a = math.radians(turn)
    return [(cx + rx * math.cos(t) * math.cos(a) - ry * math.sin(t) * math.sin(a), cy + rx * math.cos(t) * math.sin(a) + ry * math.sin(t) * math.cos(a)) for t in (2 * math.pi * k / n for k in range(n))]


def nastro(points, wide, steps=4):
    """A line as thick as it is told at each of its points: a neck, a leg, a tail, a bill."""
    line, n = curva(points, steps, False), len(points) - 1
    left, right = [], []
    for k, (x, y) in enumerate(line):
        a, b = line[max(0, k - 1)], line[min(len(line) - 1, k + 1)]
        dx, dy = b[0] - a[0], b[1] - a[1]
        far = math.hypot(dx, dy) or 1
        s = k / steps
        i = min(n - 1, int(s))
        w = (wide[i] + (wide[i + 1] - wide[i]) * (s - i)) / 2
        left.append((x - dy / far * w, y + dx / far * w)), right.append((x + dy / far * w, y - dx / far * w))
    return left + right[::-1]


def gira(points, cx, cy, turn):
    a = math.radians(turn)
    return [(cx + (x - cx) * math.cos(a) - (y - cy) * math.sin(a), cy + (x - cx) * math.sin(a) + (y - cy) * math.cos(a)) for x, y in points]


class Foglio:
    """What a plate is made of, the first things behind."""

    def __init__(self):
        self.forme = []

    def __call__(self, colour, points):
        self.forme.append((colour, [(max(0, min(LARGA, x)), max(0, min(ALTA, y))) for x, y in points]))
        return self

    def occhio(self, x, y, r=1.6, ring=None):
        if ring:
            self(ring, ovale(x, y, r + 1.1, r + 1.1, n=12))
        self("#15130F", ovale(x, y, r, r, n=10))
        return self("#F4F1E6", ovale(x + r * 0.35, y - r * 0.4, r * 0.35, r * 0.35, n=6))


def posato(f, corpo, testa, ala, coda, becco, zampe, colori, ground=78):
    """
    A bird that stands: corpo (x, y, half length, half height, tilt), testa (x, y, radius), ala (x, y, half length, half height, tilt) or None, coda points and widths, becco points and widths, zampe (x, length, thickness).
    """
    bx, by, bl, bh, bt = corpo
    hx, hy, hr = testa
    f(colori["coda"], nastro(*coda))
    for k, dx in enumerate((0, zampe[1])):
        x = zampe[0] + dx
        f(colori["zampe"], nastro([(x, by + bh * 0.5), (x + 0.6, (by + bh + ground) / 2), (x, ground)], [zampe[2] * 1.4, zampe[2], zampe[2]])), f(colori["zampe"], nastro([(x - 2.6, ground + 0.4), (x + 5.4, ground + 0.4)], [zampe[2], zampe[2] * 0.7]))
    f(colori["dorso"], ovale(bx, by, bl, bh, bt))
    f(colori["dorso"], nastro([(bx + bl * 0.35, by - bh * 0.15), (hx, hy)], [bh * 1.7, hr * 2]))
    f(colori["ventre"], ovale(bx + bl * 0.18, by + bh * 0.34, bl * 0.74, bh * 0.62, bt + 4))
    f(colori["testa"], ovale(hx, hy, hr, hr))
    if ala:
        f(colori["ala"], gira(curva([(ala[0] + ala[2], ala[1] - ala[3] * 0.3), (ala[0] + ala[2] * 0.4, ala[1] - ala[3]), (ala[0] - ala[2] * 0.5, ala[1] - ala[3] * 0.55), (ala[0] - ala[2] * 1.25, ala[1] + ala[3] * 0.2), (ala[0] - ala[2] * 0.4, ala[1] + ala[3] * 0.75), (ala[0] + ala[2] * 0.6, ala[1] + ala[3] * 0.8)]), ala[0], ala[1], ala[4]))
    f(colori["becco"], nastro(*becco))
    return f


# ---------------------------------------------------------------- birds that may be hunted

@tavola
def colombaccio(f):
    grey, wine = "#7D8B9C", "#B08A94"
    posato(f, (72, 47, 28, 15, 16), (98, 27, 8.4), (64, 44, 24, 9, 16), ([(50, 52), (30, 62), (14, 70)], [15, 13, 12]), ([(105, 27), (110, 28.4), (114, 30)], [4, 3.2, 1]), (78, 7, 2.2),
           dict(coda="#5E6A78", zampe="#B0483E", dorso=grey, ventre=wine, testa="#8796A6", ala="#6F7C8C", becco="#D9A24A"))
    f("#2C3138", nastro([(24, 65.5), (13, 71)], [13, 12.4])), f("#F1EFE6", gira(ovale(60, 50, 15, 2.6), 60, 50, 14))  # the white mark of its wing, the dark tip of its tail
    f("#F1EFE6", ovale(92.5, 34.5, 5.2, 3.4, 55)), f("#6E9A86", ovale(89, 31, 3.2, 1.8, 60))
    f.occhio(100, 25.6, 1.5, "#E9DFA0")


@tavola
def quaglia(f):
    posato(f, (74, 54, 24, 15.5, 8), (96, 40, 7.6), (68, 52, 20, 9, 8), ([(56, 56), (46, 60), (40, 64)], [14, 9, 4]), ([(102, 40), (107, 42)], [3.6, 1]), (76, 7, 1.9),
           dict(coda="#7A5A38", zampe="#C9A06A", dorso="#96713F", ventre="#D8B57E", testa="#A6804E", ala="#7F5E36", becco="#6E6250"))
    for k in range(5):  # the pale streaks of its back
        f("#EAD9AE", nastro([(58 + 7 * k, 43 + 0.6 * k), (50 + 7 * k, 50 + 0.8 * k), (45 + 7 * k, 58 + 0.6 * k)], [1.6, 1.5, 0.5]))
    f("#EFE3C0", nastro([(91, 35.4), (97, 34.6), (102, 36.6)], [1.4, 1.8, 1])), f("#4A3520", nastro([(92, 45.6), (97, 48), (101, 45.6)], [1.6, 2.2, 1.2]))
    f.occhio(98.5, 39, 1.4)


@tavola
def merlo(f):
    black = "#1E1D1F"
    posato(f, (72, 47, 23, 12.6, 14), (95, 30, 8.2), (66, 45, 20, 7.6, 14), ([(54, 51), (36, 58), (18, 62)], [11, 10, 11]), ([(101, 30), (107, 30.4), (112, 31.6)], [4.6, 3.6, 1]), (76, 7, 2),
           dict(coda="#19181A", zampe="#4A3A28", dorso=black, ventre="#2A292C", testa=black, ala="#131214", becco="#F09A28"))
    f.occhio(97.4, 28.6, 1.5, "#F0A83A")


@tavola
def tordo(f):
    posato(f, (72, 47, 23, 13, 18), (94, 29, 8), (64, 44, 19, 7.4, 18), ([(54, 53), (38, 62), (24, 69)], [10, 9, 9]), ([(100, 29.4), (106, 30.6)], [3.8, 1]), (76, 7, 1.9),
           dict(coda="#7A6242", zampe="#D8A884", dorso="#8B7150", ventre="#F1E3C0", testa="#8F7654", ala="#79603F", becco="#7A6648"))
    for k, (x, y) in enumerate(((89, 42), (84, 46), (91, 48), (79, 51), (87, 53), (82, 58), (74, 56), (92, 37), (69, 58), (76, 61))):  # the spots of its breast
        f("#5A4326", ovale(x, y, 1.5, 2.1, 20, 8))
    f.occhio(96.6, 27.6, 1.5)


@tavola
def beccaccia(f):
    posato(f, (66, 50, 26, 16.5, 10), (92, 30, 9.4), (58, 48, 22, 10, 10), ([(46, 53), (34, 58), (28, 61)], [15, 11, 7]), ([(99, 31.4), (116, 38), (133, 46)], [3.6, 2.6, 1.8]), (70, 7, 2.2),
           dict(coda="#5B3B22", zampe="#A88A72", dorso="#8A5C34", ventre="#CDA878", testa="#A2764A", ala="#73482A", becco="#8A7560"))
    for k in range(4):  # the bars of its breast and of its crown
        f("#8E6A42", nastro([(70 + 5 * k, 62.6 - 0.8 * k), (80 + 4 * k, 58 - 3.6 * k)], [0.9, 1.3]))
    for k, x in enumerate((84.6, 88.4, 92.2)):
        f("#3C2716", nastro([(x, 26.4 - 1.1 * k), (x + 1.8, 21.8 + 0.1 * k)], [2.6, 2.2]))
    for k in range(5):
        f("#3F2A18" if k % 2 else "#D9B98A", nastro([(44 + 7.4 * k, 41 - 0.4 * k), (40 + 7.4 * k, 54 + 0.4 * k)], [1.7, 1]))
    f.occhio(93, 27.4, 2.1)


@tavola
def gazza(f):
    black = "#17191E"
    posato(f, (84, 45, 21, 13, 18), (105, 27, 8.6), None, ([(68, 51), (42, 60), (8, 69)], [10, 11, 6]), ([(112, 27), (120, 29.4)], [5.4, 1]), (86, 7, 2.3),
           dict(coda="#1C3A3C", zampe="#22201F", dorso=black, ventre="#F4F2EA", testa=black, ala=black, becco="#201E1E"))
    f("#20476A", curva([(92, 41), (82, 38), (66, 45), (56, 53), (70, 54), (86, 50)])), f("#F4F2EA", ovale(88, 40.6, 8.6, 4.2, 20)), f(black, nastro([(104, 33), (102, 41), (95, 46)], [10, 9, 2]))
    f("#2C5E5A", nastro([(62, 53.4), (40, 60.8), (12, 68.4)], [1.2, 2.2, 1.2]))
    f.occhio(107.4, 25.4, 1.6)


# ---------------------------------------------------------------- birds nobody touches

@tavola
def coturnice(f):
    posato(f, (70, 48, 27, 17, 10), (96, 28, 8), (62, 45, 22, 9.4, 10), ([(48, 54), (36, 59), (28, 62)], [14, 10, 7]), ([(102, 28.6), (108, 31)], [5, 1.4]), (74, 8, 2.5),
           dict(coda="#A8653E", zampe="#C8402E", dorso="#8D8F8E", ventre="#C9B083", testa="#94979A", ala="#7E8080", becco="#CC3E2C"))
    for k in range(6):  # the bars of its flank
        f("#F0E6CE" if k % 2 else "#2A2523", nastro([(60 + 5.6 * k, 48 + 0.2 * k), (56.4 + 5.6 * k, 55), (57.4 + 5.6 * k, 61.4 - 0.5 * k)], [2.1, 2.6, 1.6]))
    f("#F6F3E9", ovale(98.4, 34.2, 6, 4.2, 28)), f("#1D1B1C", nastro([(91, 24.6), (99, 25.4), (105, 26.4)], [1.6, 2.6, 1.6])), f("#1D1B1C", nastro([(90.6, 25), (90, 35), (97, 40.6), (104.4, 35.4)], [1.6, 2.4, 2.6, 1.6]))
    f.occhio(98.8, 27, 1.5, "#C8402E")


def in_volo(f, ali, coda, corpo, testa, colori, punte=None, barre=()):
    """A bird of prey seen from below, with its wings open: ali the outline of the right one from the shoulder, tail and body along the middle."""
    cx = LARGA / 2
    for s in (1, -1):
        f(colori["ali"], curva([(cx + s * x, y) for x, y in ali], 4))
        if punte:
            for (x0, y0), (x1, y1) in punte:
                f(colori["punte"], nastro([(cx + s * x0, y0), (cx + s * x1, y1)], [3, 1.6]))
        for x0, y0, x1, y1, w in barre:
            f(colori["barre"], nastro([(cx + s * x0, y0), (cx + s * x1, y1)], [w, w * 0.8]))
    f(colori["coda"], coda)
    f(colori["corpo"], corpo), f(colori["testa"], ovale(cx, testa[0], testa[1], testa[1] * 1.05)), f("#3A342C", nastro([(cx, testa[0] - testa[1] * 0.7), (cx, testa[0] - testa[1] * 1.7)], [3, 0.8]))
    return f


@tavola
def gheppio(f):
    cx = LARGA / 2
    in_volo(f, [(3, 26), (18, 18), (36, 15), (56, 24), (60, 30), (44, 29), (26, 35), (6, 42)], curva([(cx - 4, 48), (cx + 4, 48), (cx + 8.6, 72), (cx + 7, 78), (cx - 7, 78), (cx - 8.6, 72)], 3), ovale(cx, 36, 7.6, 17), (17, 6.6),
            dict(ali="#C98A54", punte="#4C3A2C", barre="#8C5A34", coda="#AEB4B8", corpo="#E2C08E", testa="#A9B0B5"), [((44, 20), (57, 26)), ((40, 24), (52, 28))], [(12, 26, 34, 20, 1.6), (12, 32, 30, 26, 1.4)])
    f("#26221E", nastro([(cx - 8, 71), (cx + 8, 71)], [4.6, 4.6]))  # the dark band of its tail
    for x, y in ((-3, 28), (3, 30), (-2.4, 36), (2.8, 38), (0, 33), (-3, 44), (2, 46)):
        f("#6E4A2C", ovale(cx + x, y, 0.9, 1.6, 0, 7))


@tavola
def poiana(f):
    cx = LARGA / 2
    in_volo(f, [(4, 22), (20, 12), (44, 8), (64, 14), (69, 24), (62, 34), (40, 37), (16, 42), (4, 44)], curva([(cx - 5, 50), (cx + 5, 50), (cx + 17, 66), (cx + 10, 72), (cx, 73.6), (cx - 10, 72), (cx - 17, 66)], 3), ovale(cx, 35, 10.6, 18.6), (15, 7.6),
            dict(ali="#D8C39C", punte="#2E261E", barre="#6B4A2E", coda="#CDB78E", corpo="#6E4A2E", testa="#5E3F28"), [((58, 12), (68, 13)), ((60, 17), (72, 19.6)), ((60, 22), (72, 26)), ((59, 27), (69, 32)), ((56, 31), (64, 37))], [(14, 17, 50, 12.4, 5), (18, 37, 58, 31, 3)])
    for k in range(4):
        f("#8C6C46", nastro([(cx - 9 - 2.2 * k, 55 + 4.6 * k), (cx + 9 + 2.2 * k, 55 + 4.6 * k)], [1.2, 1.2]))
    f("#D8C39C", curva([(cx - 8, 38), (cx, 43), (cx + 8, 38), (cx, 47.6)]))


@tavola
def pellegrino(f):
    cx = LARGA / 2
    in_volo(f, [(4, 25), (16, 14), (30, 13), (48, 26), (64, 46), (46, 38), (28, 36), (6, 42)], curva([(cx - 5, 50), (cx + 5, 50), (cx + 7, 70), (cx, 73), (cx - 7, 70)], 3), ovale(cx, 36, 9.4, 18), (16, 7.6),
            dict(ali="#8D98A4", punte="#39424C", barre="#5C6874", coda="#93A0AC", corpo="#EDE8DC", testa="#2D343C"), [((44, 25), (60, 42)), ((40, 28), (54, 40))], [(10, 24, 34, 20, 1.8), (10, 30, 34, 27, 1.8), (10, 36, 28, 33, 1.6)])
    for k in range(6):
        f("#5C6874", nastro([(cx - 6.6 + 0.4 * k, 33 + 3.4 * k), (cx + 6.6 - 0.4 * k, 33 + 3.4 * k)], [1.1, 1.1]))
    for k in range(4):
        f("#4C5864", nastro([(cx - 5.6, 55 + 4.4 * k), (cx + 5.6, 55 + 4.4 * k)], [1.5, 1.5]))
    f("#EDE8DC", ovale(cx - 4, 21.4, 2.2, 3)), f("#EDE8DC", ovale(cx + 4, 21.4, 2.2, 3))  # the white behind its dark moustache


@tavola
def barbagianni(f):
    cx = LARGA / 2
    f("#6B4B32", nastro([(20, 77), (130, 74)], [6, 5]))
    f("#D4A459", curva([(cx - 17, 30), (cx - 21, 48), (cx - 14, 68), (cx - 5, 80), (cx + 5, 80), (cx + 14, 68), (cx + 21, 48), (cx + 17, 30), (cx, 20)])), f("#F7F2E4", curva([(cx - 11, 38), (cx - 12, 54), (cx - 6, 70), (cx, 73), (cx + 6, 70), (cx + 12, 54), (cx + 11, 38), (cx, 34)]))
    for s in (1, -1):  # the wings that hang at its sides, their grey and their dots
        f("#B98B4A", curva([(cx + s * 13, 38), (cx + s * 20, 46), (cx + s * 16, 66), (cx + s * 8, 78), (cx + s * 11, 60)]))
        for k in range(4):
            f("#8D8F92", ovale(cx + s * (16.6 - 0.9 * k), 48 + 6 * k, 1.5, 1.9, 0, 8))
        f("#EFE7D2", nastro([(cx + s * 4, 71), (cx + s * 5, 77)], [3.4, 3])), f("#3A3029", nastro([(cx + s * 3, 77.6), (cx + s * 8, 77.6)], [2, 1.6]))
    for x, y in ((-6, 46), (4, 44), (-2, 52), (7, 52), (-7, 58), (2, 60), (-1, 66)):
        f("#A8834C", ovale(cx + x, y, 0.8, 1.1, 0, 6))
    f("#D9B06C", curva([(cx, 5), (cx - 15, 9), (cx - 18, 22), (cx - 9, 33), (cx, 38), (cx + 9, 33), (cx + 18, 22), (cx + 15, 9)])), f("#FBF8EF", curva([(cx, 11), (cx - 9, 8), (cx - 14.4, 18), (cx - 9, 29), (cx, 35), (cx + 9, 29), (cx + 14.4, 18), (cx + 9, 8)]))  # the heart of its face
    f("#C99A8A", nastro([(cx, 20), (cx, 27.6)], [2.4, 1.2])), f("#EADFC8", nastro([(cx, 11), (cx, 21)], [0.8, 2]))
    f.occhio(cx - 6.4, 18.6, 2.5), f.occhio(cx + 6.4, 18.6, 2.5)


@tavola
def upupa(f):
    sand = "#DE9C66"
    f("#1F1C1B", nastro([(56, 52), (38, 62), (20, 70)], [9, 9, 9])), f("#F4F1E6", nastro([(38.6, 57.4), (41, 66.8)], [4.4, 4.4]))
    posato(f, (72, 47, 21, 12, 18), (95, 31, 7.6), None, ([(54, 52), (50, 54)], [8, 8]), ([(101, 32), (114, 36), (127, 43)], [3.2, 2.2, 0.9]), (74, 6, 1.9), dict(coda="#1F1C1B", zampe="#7C7268", dorso=sand, ventre="#EDBE94", testa=sand, ala=sand, becco="#3D3630"))
    wing = curva([(84, 43), (70, 37), (52, 45), (42, 56), (58, 58), (76, 54)])
    f("#1F1C1B", wing)
    for k in range(4):
        f("#F4F1E6", nastro([(76 - 8 * k, 39.6 + 2 * k), (72.4 - 7 * k, 55.4 + 0.6 * k)], [3, 2.6]))
    for k in range(7):  # the crest, open: a fan with black tips
        a = math.radians(-168 + 18 * k)
        x, y = 92.6 + 17.6 * math.cos(a), 28 + 17.6 * math.sin(a)
        f("#E8AC78", nastro([(92.6, 28), ((92.6 + x) / 2, (28 + y) / 2), (x, y)], [2.6, 5, 3.6])), f("#1F1C1B", ovale(x, y, 2.5, 2.5, 0, 9))
    f.occhio(97, 29.8, 1.4)


@tavola
def cardellino(f):
    posato(f, (72, 47, 20, 12.4, 22), (91, 31, 8.4), None, ([(56, 53), (42, 63), (30, 71)], [9, 8, 9]), ([(97, 32), (105, 34)], [5, 0.9]), (74, 6, 1.6),
           dict(coda="#17171A", zampe="#C79A86", dorso="#B48A5C", ventre="#F2E7D2", testa="#F6F1E4", ala="#17171A", becco="#EAD9C4"))
    f("#17171A", curva([(84, 43), (70, 38), (52, 50), (42, 60), (58, 59), (76, 54)])), f("#F2C52E", curva([(79, 44.6), (66, 45.4), (54, 53.4), (60, 55), (72, 51.6)]))  # the yellow of its wing
    f("#17171A", curva([(84.4, 24.4), (91, 22.6), (90, 29), (87, 36), (82.6, 33)])), f("#C8322A", curva([(95.4, 24.4), (100, 29), (98.4, 37), (92.6, 38.4), (91.6, 30), (92, 25)]))  # the red of its face
    for k, x in enumerate((33, 37)):
        f("#F4F1E6", ovale(x, 70 - 3 * k, 1.8, 1.2, 40, 8))
    f.occhio(94.6, 30.4, 1.4)


@tavola
def pettirosso(f):
    posato(f, (74, 48, 19.6, 14.6, 16), (92, 33, 9.6), (66, 47, 15.6, 7.6, 16), ([(58, 54), (46, 61), (37, 66)], [9, 7, 7]), ([(100, 33.6), (105, 34.6)], [3, 0.8]), (76, 6, 1.6),
           dict(coda="#7A6648", zampe="#7A5A48", dorso="#8D7855", ventre="#EFE8D8", testa="#8D7855", ala="#7A6644", becco="#40382E"))
    f("#D8662C", curva([(97, 27.6), (90, 30), (86, 38), (82, 48), (90, 53), (97, 47), (101.4, 38), (101.4, 31.6)])), f("#AEB2AE", nastro([(89, 27), (84.6, 36), (80, 47)], [2, 2.6, 2.2]))
    f.occhio(96, 31, 1.7)


@tavola
def fenicottero(f):
    pink, deep = "#F2B9BA", "#D8566A"
    for x, d in ((66, 0), (74, 1)):  # the long legs, one bent
        f(deep, nastro([(x, 38), (x + 1 - 3 * d, 58), (x - 1 + 4 * d, 80)], [2, 1.7, 1.6])), f(deep, ovale(x + 1 - 3 * d, 58, 1.7, 1.7, 0, 8)), f(deep, nastro([(x - 3 + 4 * d, 80.6), (x + 4 + 4 * d, 80.6)], [1.8, 1.2]))
    f(pink, curva([(86, 26), (76, 18), (56, 20), (38, 30), (48, 38), (66, 42), (82, 38)])), f(deep, curva([(72, 26), (56, 26), (40, 31), (52, 36), (68, 34)])), f("#2A2224", nastro([(46, 34), (34, 32)], [4, 1]))
    f(pink, nastro([(80, 30), (94, 36), (102, 28), (94, 16), (100, 7), (108, 8)], [9, 5.4, 4.2, 4, 4, 5.4]))
    f(pink, ovale(108, 9, 5.4, 4.4, 14)), f("#EED6CE", nastro([(111, 10), (117, 14)], [5, 4.4])), f("#201C1E", nastro([(116, 13), (117.6, 20.4)], [4.8, 1.6]))
    f.occhio(108.4, 7.8, 1.1, "#F3E28A")


@tavola
def cavaliere(f):
    for x, d in ((66, 0), (73, 1)):
        f("#E0607A", nastro([(x, 38), (x + 1.6 - 2.4 * d, 59), (x + 3 * d, 81)], [1.8, 1.5, 1.5])), f("#E0607A", nastro([(x - 2 + 3 * d, 81.4), (x + 5 + 3 * d, 81.4)], [1.5, 1]))
    f("#F6F4EC", curva([(88, 24), (76, 20), (58, 26), (46, 33), (58, 38), (76, 39), (88, 33)])), f("#191A1D", curva([(80, 23), (64, 22.6), (46, 30), (32, 36), (50, 35.6), (72, 32)]))
    f("#F6F4EC", nastro([(82, 29), (92, 21), (96, 13)], [12, 6.6, 6])), f("#F6F4EC", ovale(98, 11, 5.6, 5)), f("#33353A", curva([(92.6, 9.4), (97, 5.4), (102, 7.6), (98, 9.6)]))
    f("#1D1C1C", nastro([(103, 11.6), (115, 13.4), (127, 15.4)], [2, 1.4, 0.8]))
    f.occhio(99.6, 10.4, 1.2, "#C8402E")


@tavola
def airone(f):
    grey = "#8FA0AE"
    for x, d in ((62, 0), (69, 1)):
        f("#8C7C5E", nastro([(x, 44), (x + 1.4 - 2.6 * d, 62), (x + 3 * d, 81)], [2.2, 1.8, 1.7])), f("#8C7C5E", nastro([(x - 3 + 3 * d, 81.4), (x + 6 + 3 * d, 81.4)], [1.7, 1.1]))
    f(grey, curva([(84, 32), (72, 27), (52, 34), (34, 46), (28, 54), (46, 52), (66, 50), (80, 44)])), f("#5C6B78", curva([(70, 34), (52, 38), (32, 50), (28, 54), (50, 50), (66, 44)])), f("#EDEDE6", curva([(84, 34), (76, 38), (70, 49), (80, 46)]))
    f("#EDEDE6", nastro([(80, 36), (92, 38), (98, 28), (90, 18), (95, 10)], [9, 6.4, 5, 4.6, 5])), f("#EDEDE6", ovale(98, 9, 6.2, 4.2, 6)), f("#1E2126", nastro([(103, 6.6), (94, 6), (82, 10.6)], [1.4, 3, 0.8]))
    f("#33383E", nastro([(92, 40), (98, 31), (91, 20)], [1.2, 1.2, 0.8])), f("#DDA83E", nastro([(103, 9.6), (114, 11.6), (126, 14.4)], [4, 3, 0.8]))
    f.occhio(100, 8.4, 1.1, "#F0D75A")


# ---------------------------------------------------------------- the ones with fur

def zampa(f, colour, points, wide, foot=5):
    f(colour, nastro(points, wide)), f(colour, nastro([(points[-1][0] - 1.4, 79.4), (points[-1][0] + foot, 79.4)], [3.6, 2.6]))


@tavola
def coniglio(f):
    fur, light = "#9A8468", "#D9CBB0"
    f("#F6F3EA", ovale(33, 58, 6.6, 5.6)), f(fur, ovale(62, 57, 29, 20, -8)), f("#87725A", ovale(47, 63, 17, 14.6)), f(light, ovale(70, 71, 21, 6.4)), f(fur, ovale(81, 55, 16, 17))
    f("#87725A", nastro([(38, 77.4), (62, 77.4)], [6.4, 5.4])), f(light, nastro([(86, 66), (90, 78)], [7, 5.6])), f(light, nastro([(86, 78), (97, 78)], [5, 4]))
    for x, t in ((93, -16), (99, -2)):  # ears no longer than its head
        f(fur, gira(ovale(x, 19, 4, 13), x, 32, t)), f("#C7A08C", gira(ovale(x + 0.5, 20, 1.9, 10), x, 32, t))
    f(fur, ovale(98, 41, 13.6, 11.6, 12)), f(light, ovale(103, 48, 8.4, 4.6, 14)), f("#5B4636", ovale(110.6, 41.6, 2.2, 1.8, 0, 9))
    f.occhio(100.4, 38, 2.5, "#CDB898")


@tavola
def lepre_italica(f):
    fur, light = "#A6793F", "#F3EBDA"
    f("#F6F3EA", nastro([(38, 50), (28, 46)], [8, 5])), f("#1E1A17", nastro([(37, 46.4), (27, 43.2)], [4, 3]))
    f(fur, curva([(98, 38), (80, 34), (58, 36), (40, 44), (36, 58), (48, 66), (70, 64), (94, 60), (104, 48)])), f("#8E6632", ovale(50, 56, 15, 14)), f(light, curva([(96, 60), (76, 62), (58, 67), (76, 69), (94, 65)]))
    zampa(f, "#B4884E", [(44, 64), (36, 71), (46, 78)], [11, 6, 4.6], 13), zampa(f, "#B4884E", [(94, 56), (97, 67), (96, 78)], [9, 5, 4], 7), zampa(f, "#A6793F", [(86, 58), (88, 68), (86, 78)], [8, 4.8, 4], 7)
    for x, t in ((99, -34), (104, -22)):  # much longer ones, black at the tip
        f(fur, gira(ovale(x, 17, 4, 15.4), x, 30, t)), f("#D9B48E", gira(ovale(x + 0.6, 18.6, 1.8, 11.4), x, 30, t)), f("#1E1A17", gira(ovale(x, 4.4, 3, 3.4), x, 30, t))
    f(fur, ovale(107, 36, 12.6, 9.6, 14)), f(light, ovale(111, 42, 7.6, 3.6, 16)), f("#4B382A", ovale(118.4, 37.4, 1.9, 1.5, 0, 8))
    f.occhio(108.6, 33, 2.3, "#E8CFA0")


@tavola
def volpe(f):
    red, dark, white = "#C5682F", "#2B211D", "#F4EFE4"
    f(red, nastro([(46, 46), (28, 50), (14, 62), (10, 72)], [8, 15, 14, 7])), f(white, nastro([(14.6, 64), (8, 75)], [11, 2.4]))
    for pts in ([(50, 52), (46, 64), (50, 78)], [(94, 52), (95, 65), (93, 78)]):
        zampa(f, "#A9552A", pts, [11, 5.4, 4.2], 6)
    f(red, curva([(104, 40), (88, 36), (64, 36), (44, 42), (42, 54), (58, 58), (84, 58), (100, 54)])), f(white, curva([(104, 44), (96, 50), (88, 58), (98, 58), (106, 50)]))
    zampa(f, dark, [(58, 60), (55, 69), (60, 78)], [6, 4.6, 4.2], 6), zampa(f, dark, [(101, 60), (103, 69), (102, 78)], [5.4, 4.4, 4.2], 6), f(red, nastro([(52, 48), (58, 61)], [17, 8])), f(red, nastro([(98, 48), (101, 61)], [13, 7]))
    for x, t in ((106, -12), (117, 10)):
        f(dark, gira([(x - 5.4, 26), (x, 9), (x + 5.4, 26)], x, 26, t)), f(red, gira([(x - 3, 27), (x + 0.4, 15), (x + 4.4, 27)], x, 26, t))
    f(red, curva([(102, 27), (111, 22), (121, 26), (126, 33), (138, 40), (136, 43), (124, 44), (110, 45), (102, 38)])), f(white, curva([(138, 41.4), (126, 39), (116, 42), (108, 44), (122, 48), (134, 44.4)])), f(dark, ovale(138, 40.6, 2.2, 1.8, 0, 9))
    f.occhio(121, 33, 1.7, "#E8B04A")


@tavola
def cinghiale(f):
    fur, dark = "#4E4238", "#2F2722"
    f(dark, nastro([(26, 40), (18, 48), (20, 57)], [2.6, 1.6, 2.4]))
    for pts in ([(42, 56), (38, 67), (42, 78)], [(88, 56), (88, 68), (87, 78)]):
        zampa(f, dark, pts, [12, 6, 4.6], 4)
    f(fur, curva([(98, 28), (86, 16), (70, 15), (48, 22), (28, 32), (24, 46), (32, 58), (56, 62), (82, 62), (100, 54), (106, 40)]))
    for k in range(13):  # the bristles along its back
        x = 34 + 5 * k
        y = 31 - 14.4 * math.sin(math.pi * min(1, k / 9.4) / 2) + (0.9 * (k - 9) ** 1.5 if k > 9 else 0)
        f(dark, nastro([(x + 1, y + 2.6), (x - 4, y - 3.6)], [3, 0.8]))
    zampa(f, fur, [(52, 56), (50, 68), (54, 78)], [13, 6.4, 5], 4), zampa(f, fur, [(94, 54), (97, 67), (96, 78)], [13, 6.4, 5], 4)
    f(fur, curva([(92, 26), (106, 28), (118, 38), (132, 47), (134, 53), (124, 56), (106, 56), (94, 48)])), f("#6B5A4C", curva([(112, 46), (124, 48), (131, 52), (122, 55), (108, 54)])), f("#7E685A", ovale(133, 50.4, 2.8, 4, -12)), f(dark, gira(ovale(98, 25, 4, 8), 98, 31, -24)), f(dark, gira(ovale(104, 27, 3.4, 7), 104, 32, 6))
    f("#F1EAD8", nastro([(122, 54), (124.6, 50), (124, 45.6)], [2.6, 2.2, 0.6]))
    f.occhio(111, 38, 1.5)


@tavola
def riccio(f):
    f("#D9BE96", curva([(94, 50), (108, 58), (122, 68), (118, 74), (96, 77), (60, 78), (40, 74)])), f("#6A513C", curva([(100, 50), (88, 34), (66, 28), (44, 36), (30, 54), (30, 70), (42, 76), (74, 76), (94, 72), (102, 60)]))
    for ring in range(4):  # row over row of spines
        for k in range(13 - 2 * ring):
            a = math.radians(-188 + (190 / (12 - 2 * ring)) * k)
            r0, r1 = 1 - 0.23 * ring, 1.13 - 0.23 * ring
            x0, y0, x1, y1 = 66 + 34 * r0 * math.cos(a), 68 + 38 * r0 * math.sin(a), 63 + 34 * r1 * math.cos(a - 0.06), 68 + 38 * r1 * math.sin(a - 0.06)
            f("#EADFC4" if (k + ring) % 2 else "#3B2C20", nastro([(x0, y0), (x1, y1)], [3, 0.7]))
    for x in (50, 88):
        f("#A98A66", nastro([(x, 74), (x + 1, 79)], [6, 5])), f("#A98A66", nastro([(x - 1, 79.4), (x + 7, 79.4)], [3.4, 2.4]))
    f("#C4A47C", ovale(101, 56, 4, 4.6)), f("#221A15", ovale(122, 69, 2.8, 2.4, 0, 9))
    f.occhio(109, 63, 1.9)


@tavola
def istrice(f):
    dark = "#2A2321"
    for pts in ([(56, 62), (54, 71), (57, 78)], [(94, 62), (96, 71), (95, 78)]):
        zampa(f, dark, pts, [10, 6.6, 5.4], 5)
    f(dark, curva([(108, 40), (94, 34), (70, 36), (46, 46), (40, 58), (52, 68), (78, 70), (100, 66), (112, 54)]))
    for k in range(22):  # the long quills, black and white, all the way back
        a = math.radians(-196 + 5.6 * k)
        x0, y0, long = 84 - 1.5 * (21 - k) + 0.6 * k, 50 - 0.42 * k, 34 + 13 * math.sin(math.pi * (k + 2) / 24)
        for s, colour in enumerate(("#F2ECDD", "#1E1917", "#F2ECDD", "#1E1917")):
            a0, a1 = 0.16 + 0.22 * s, 0.16 + 0.22 * (s + 1)
            f(colour, nastro([(x0 + long * a0 * math.cos(a), y0 + long * a0 * math.sin(a)), (x0 + long * a1 * math.cos(a), y0 + long * a1 * math.sin(a))], [1.8 - 0.3 * s, 1.5 - 0.35 * s]))
    f(dark, curva([(98, 40), (110, 36), (122, 44), (128, 53), (122, 60), (106, 60), (98, 54)])), f("#5A4B45", curva([(118, 48), (127, 53), (122, 59), (112, 58)])), f("#8E7E76", ovale(107, 48, 3, 4, 10))
    for k in range(6):  # the crest of its nape
        f("#D9D2C4", nastro([(108 - 2.4 * k, 38 + 0.6 * k), (98 - 5 * k, 24 + 2.6 * k)], [1.7, 0.6]))
    f.occhio(116, 47, 1.6)


# ---------------------------------------------------------------- what comes out

def fai(name):
    f = Foglio()
    TAVOLE[name](f)
    return f.forme


def dipingi(d, box, name, shadow=None):
    """Paints a plate in a box of a picture; shadow makes one colour of it all: a silhouette."""
    x0, y0, x1, y1 = box
    k = min((x1 - x0) / LARGA, (y1 - y0) / ALTA)
    ox, oy = x0 + (x1 - x0 - LARGA * k) / 2, y0 + (y1 - y0 - ALTA * k) / 2
    for colour, points in fai(name):
        d.polygon([(ox + x * k, oy + y * k) for x, y in points], fill=shadow or colour)


def scrivi():
    out = {name: [[c.lstrip("#").lower(), [round(v) for p in _meno(points) for v in p]] for c, points in fai(name)] for name in TAVOLE}
    known = [s["id"] for s in json.load(open(os.path.join(DATA, "fauna.json"), encoding="utf-8"))["specie"]]
    assert sorted(known) == sorted(out), set(known) ^ set(out)
    text = ",\n".join(' "%s": %s' % (n, json.dumps(out[n], separators=(",", ":"))) for n in known)
    with open(os.path.join(DATA, "tavole.json"), "w", encoding="utf-8", newline="\n") as h:
        h.write('{\n "_": "Le tavole degli animali (fase 29 [AR-8, AR-23]), forme e colori disegnati da noi: scritte da tools/gen_tavole_fauna.py, si cambiano li\'.",\n "larga": %d, "alta": %d,\n "specie": {\n%s\n }\n}\n' % (LARGA, ALTA, text))
    print("tavole.json", len(out), "specie", max(len(json.dumps(v, separators=(",", ":"))) for v in out.values()), "caratteri al massimo")


def _meno(points):
    """Without the points that would fall on the same one once rounded."""
    out = []
    for p in points:
        q = (round(p[0]), round(p[1]))
        if not out or q != out[-1]:
            out.append(q)
    return out if len(out) >= 3 else [*out, *[(out[-1][0] + 1, out[-1][1]), (out[-1][0], out[-1][1] + 1)]]


if __name__ == "__main__":
    scrivi()
    if len(sys.argv) > 1:
        from PIL import Image, ImageDraw, ImageFont
        cols, k, names = 5, 3, list(TAVOLE)
        rows = -(-len(names) // cols)
        im = Image.new("RGB", (cols * (LARGA * k + 14), rows * (ALTA * k + 34)), "#EFE9DA")
        d = ImageDraw.Draw(im)
        font = ImageFont.truetype("arial.ttf", 20)
        for n, name in enumerate(names):
            x, y = n % cols * (LARGA * k + 14) + 7, n // cols * (ALTA * k + 34) + 4
            d.rectangle((x, y, x + LARGA * k, y + ALTA * k), fill="#F8F4E8", outline="#C9BFA6")
            dipingi(d, (x, y, x + LARGA * k, y + ALTA * k), name)
            d.text((x + 6, y + ALTA * k + 4), name, fill="#2E2A24", font=font)
        im.save(sys.argv[1])
