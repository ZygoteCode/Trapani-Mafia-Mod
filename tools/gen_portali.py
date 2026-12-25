#!/usr/bin/env python3
"""
The portals of three palaces of Trapani, made of free faces (phase 14 [TF-8]): the generator lays them on the wall over the great door, at the angle the wall really has. What is known of them is written on the
pages of the Comune and of the guides, not drawn from a photograph: of Palazzo Fardella Fontana that portal and balcony keep their baroque ornaments, of Palazzo Riccio di San Gioacchino that the portal is in
the Catalan taste of the fourteen and fifteen hundreds, of Palazzo Staiti that two round arches stand in the middle of a front in the classical style. How they are made in detail is ours: what every
portal of that kind has.

    python tools/gen_portali.py                      the faces the game reads, the sheets, the projects through the MCP of Blockbench, the drafts of the little ones for the hand
    python tools/gen_portali.py --foglio out.png     only a picture of the three
    python -X utf8 tools/blockbench_mcp.py porta palazzi portale_fontana portale_catalano portale_staiti     the little ones, then tools/sync_arredi.py
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import Mcp  # noqa: E402
from gen_statue import FEATURE, SHEET, Statua, sheet, smooth  # noqa: E402

GREY, HONEY, PALE = ("#6E6A62", "#CFC9BC"), ("#8A744E", "#DCC596"), ("#9A9384", "#E8E1D0")
DOOR, SPRING = 16.5, 40.0  # half the opening, and where its arch begins
BACK = 11.0                # how far into the wall it goes: the notches of an askew wall stay behind it


def around(cx, cy, r, a):
    return cx + r * math.cos(a), cy + r * math.sin(a)


class Portale(Statua):
    def pezzo(self, group, poly, front, back=BACK, bevel=0.0, tone=0.72):
        """A dressed stone: a convex outline (x, y) seen from the street, its face at the depth `front`, the edge taken off all round."""
        n = len(poly)
        cx, cy = sum(p[0] for p in poly) / n, sum(p[1] for p in poly) / n
        inner = []
        for x, y in poly:
            d = math.hypot(x - cx, y - cy) or 1
            t = max(0.0, 1 - bevel * 1.4 / d)
            inner.append((cx + (x - cx) * t, cy + (y - cy) * t))
        mid = (cx, cy, (front + back) / 2)
        for k in range(1, n - 1, 2):
            four = [inner[0], inner[k], inner[k + 1], inner[min(k + 2, n - 1)]]
            if k + 2 > n - 1:
                four = four[:3]
            self.quad("statua", group, [(x, y, front) for x, y in four], [self.tone(tone, q + k) for q in range(len(four))], mid)
        for k in range(n):
            a, b, c, d = poly[k], poly[(k + 1) % n], inner[(k + 1) % n], inner[k]
            up = -(b[0] - a[0]) if (sum(poly[i][0] * poly[(i + 1) % n][1] - poly[(i + 1) % n][0] * poly[i][1] for i in range(n)) > 0) else b[0] - a[0]
            lit = 0.16 if up > 0.1 else -0.3 if up < -0.1 else -0.06
            if bevel:
                self.quad("statua", group, [(*a, front + bevel), (*b, front + bevel), (*c, front), (*d, front)], [self.tone(tone + lit, q) for q in range(4)], mid)
            self.quad("statua", group, [(*a, front + bevel), (*b, front + bevel), (*b, back), (*a, back)], [self.tone(tone + lit * 0.8 - 0.1, q) for q in range(4)], mid)

    def arco(self, group, r0, r1, front, n, bevel=0.0, cy=SPRING, tone=0.72, every=0.05, back=BACK, first=0.0, last=math.pi, vary=None):
        """The stones of an arch, one beside the other, with their joints."""
        for k in range(n):
            a, b = first + (last - first) * (k + every) / n, first + (last - first) * (k + 1 - every) / n
            m = (a + b) / 2
            top = r1 if vary is None else vary(m, r1)
            poly = [around(0, cy, r0, a), around(0, cy, top, a), around(0, cy, top, m), around(0, cy, top, b), around(0, cy, r0, b), around(0, cy, r0, m)]
            # convex only if the arc is short: the middle of the inner side goes in, so it is left out of the outline and drawn as two
            self.pezzo(group, [poly[0], poly[1], poly[2], poly[3], poly[4]], front, back, bevel, tone + 0.07 * math.sin(k * 2.7))

    def fascia(self, group, r, wide, front, cy=SPRING, n=22, back=BACK, first=0.0, last=math.pi):
        """A moulding that follows the arch."""
        for k in range(n):
            a, b = first + (last - first) * k / n, first + (last - first) * (k + 1) / n
            self.pezzo(group, [around(0, cy, r, a), around(0, cy, r + wide, a), around(0, cy, r + wide, b), around(0, cy, r, b)], front, back, min(wide, 1.2) * 0.35, 0.86)

    def lastra(self, group, x0, x1, y0, y1, front, back=BACK, bevel=0.0, tone=0.72):
        self.pezzo(group, [(x0, y0), (x1, y0), (x1, y1), (x0, y1)], front, back, bevel, tone)

    def modanatura(self, group, x0, x1, profile, tone=0.8):
        """A cornice: one course over the other, (y0, y1, how far it stands out), the ends as well."""
        for k, (y0, y1, out) in enumerate(profile):
            self.lastra(group, x0 - out * 0.8, x1 + out * 0.8, y0, y1, -out, BACK, 0.25, tone + 0.05 * (k % 2))

    def dentelli(self, group, x0, x1, y0, y1, out, step=2.6):
        n = max(1, round((x1 - x0) / step))
        for k in range(n):
            a = x0 + (x1 - x0) * (k + 0.2) / n
            self.lastra(group, a, a + (x1 - x0) * 0.6 / n, y0, y1, -out, 0, 0, 0.7)

    def pennacchi(self, group, r, half, top, front, tone=0.62, cy=SPRING):
        """The wall between the arch and what lies over it."""
        n = 9
        for s in (-1, 1):
            for k in range(n):
                a, b = math.pi / 2 * k / n, math.pi / 2 * (k + 1) / n
                p, q = around(0, cy, r, a), around(0, cy, r, b)
                self.pezzo(group, [(s * p[0], p[1]), (s * half, p[1]), (s * half, q[1]), (s * q[0], q[1])], front, BACK, 0, tone)
            self.lastra(group, min(0, s * half), max(0, s * half), cy + r, top, front, BACK, 0, tone)

    def colonna(self, x, y0, y1, r, z, fluted=0):
        """A column: its base, the shaft that swells, the capital with its leaves."""
        self.lathe("colonna", [(y0, r * 1.5, r * 1.5), (y0 + 1.4, r * 1.5, r * 1.5), (y0 + 1.5, r * 1.32, r * 1.32), (y0 + 2.6, r * 1.38, r * 1.38), (y0 + 3.2, r * 1.06, r * 1.06), (y0 + (y1 - y0) * 0.4, r * 1.04, r * 1.04),
                               (y1 - 6.4, r * 0.86, r * 0.86), (y1 - 6.0, r * 0.98, r * 0.98), (y1 - 5.4, r * 0.9, r * 0.9)], 14, (x, z),
                   (lambda y, t: -0.05 * (0.5 + 0.5 * math.cos(fluted * t)) if y0 + 3 < y < y1 - 6 else 0) if fluted else None)
        self.lathe("capitello", [(y1 - 5.4, r * 0.9, r * 0.9), (y1 - 3.4, r * 1.18, r * 1.18), (y1 - 1.6, r * 1.5, r * 1.5), (y1 - 1.2, r * 1.55, r * 1.55)], 12, (x, z), lambda y, t: 0.13 * math.cos(6 * t) * smooth((y - y1 + 5.4) / 2))
        for k in range(4):
            a = math.pi / 4 + k * math.pi / 2
            self.limb("voluta", [(x + r * 1.1 * math.cos(a), y1 - 2.4, z + r * 1.1 * math.sin(a), 0.5), (x + r * 1.75 * math.cos(a), y1 - 1.7, z + r * 1.75 * math.sin(a), 0.75)], 6)
        self.lastra("abaco", x - r * 1.6, x + r * 1.6, y1 - 1.2, y1, z - r * 1.6, BACK, 0.2, 0.86)

    def ricciolo(self, group, x, y, z, size, side=1, turns=1.35, thick=0.55):
        """A scroll that lies on the wall: a spiral in the plane of the front."""
        path = []
        n = 15
        for k in range(n):
            t = k / (n - 1)
            r = size * (1 - 0.82 * t)
            a = math.pi * 2 * turns * t - math.pi / 2
            path.append((x + side * r * math.cos(a), y + r * math.sin(a), z - 0.5 * t, size * 0.3 * thick * (1 - 0.35 * t) + 0.25))
        self.limb(group, path, 7)


def fontana():
    """Baroque: rusticated piers with a column before each, a moulded arch, a bearded mask in the key, and on the cornice the two halves of a broken gable that curl round a shield with nothing on it."""
    s = Portale(9201, *GREY)
    for side in (-1, 1):
        s.lastra("zoccolo", *sorted((side * 16.5, side * 33.5)), 0, 7.4, -7.4, BACK, 0.5, 0.6)
        s.lastra("zoccolo", *sorted((side * 16.6, side * 33.0)), 7.4, 8.8, -6.6, BACK, 0.4, 0.8)
        y, k = 8.8, 0
        while y < SPRING - 0.5:  # the piers, a stone out and a stone in
            high = min(5.2, SPRING - y)
            s.lastra("bugna", *sorted((side * 16.5, side * 32.5)), y + 0.12, y + high - 0.12, -2.6 if k % 2 else -1.4, BACK, 0.7, 0.68 + 0.05 * (k % 3))
            y, k = y + high, k + 1
        s.colonna(side * 27.4, 8.8, 62.5, 2.75, -4.4)
        s.lastra("lesena", *sorted((side * 23.2, side * 32.4)), SPRING, 62.5, -1.2, BACK, 0.3, 0.7)
        s.lastra("imposta", *sorted((side * 16.0, side * 23.6)), SPRING - 1.6, SPRING, -3.0, BACK, 0.3, 0.88)
    s.pennacchi("pennacchio", 21.5, 23.4, 62.5, -0.7)
    s.arco("ghiera", DOOR, 20.2, -2.2, 13, 0.55)
    s.fascia("archivolto", 20.2, 1.6, -3.2)
    for side in (-1, 1):  # garlands of fruit in the corners over the arch
        for k in range(7):
            t = k / 6
            s.lathe("festone", [(55.0 + 5.4 * t - 3.0 * math.sin(math.pi * t) + d, 0.2 + 1.35 * math.sin(math.pi * (0.15 + 0.7 * t)) * f, 0.2 + 1.3 * f) for d, f in ((-1.2, 0.35), (-0.5, 0.95), (0.4, 1.0), (1.1, 0.4))], 8,
                    (side * (8.5 + 13.0 * t), -1.9))
    # the key: a mask with leaves for a beard
    s.pezzo("chiave", [(-2.6, 55.6), (2.6, 55.6), (4.0, 63.5), (-4.0, 63.5)], -3.6, BACK, 0.4, 0.8)
    s.head((0, 59.6, -5.4), 3.1, beard=1.1, moustache=1.3, hair=True, cap="foglie")
    s.modanatura("trabeazione", -31.5, 31.5, [(62.5, 64.3, 3.2), (64.3, 65.0, 3.9), (65.0, 68.6, 3.0), (68.6, 69.6, 4.4), (69.6, 70.8, 6.4), (70.8, 72.2, 7.4)])
    s.dentelli("dentello", -31, 31, 68.7, 69.6, 5.6)
    for side in (-1, 1):
        s.lastra("risalto", *sorted((side * 23.4, side * 31.4)), 62.5, 69.6, -6.6, BACK, 0.4, 0.78)
        s.lastra("risalto", *sorted((side * 22.6, side * 32.4)), 69.6, 72.2, -8.8, BACK, 0.4, 0.86)
        # half a gable: it rises in a curve and ends in a scroll
        n = 9
        for k in range(n):
            a, b = [math.radians(8 + 58 * (k + q) / n) for q in (0, 1)]
            p, q = [(side * (33 - 25 * math.sin(v)), 72.2 + 19 * (1 - math.cos(v)) + 3.4 * math.sin(v)) for v in (a, b)]
            s.pezzo("timpano", [(p[0], p[1]), (q[0], q[1]), (q[0], q[1] + 2.6), (p[0], p[1] + 2.6)], -6.6, BACK, 0.4, 0.84)
            s.pezzo("timpano", [(p[0], 72.2), (q[0], 72.2), (q[0], q[1]), (p[0], p[1])], -3.0, BACK, 0, 0.62)
        s.ricciolo("ricciolo", side * 9.6, 85.6, -5.2, 3.4, side)
        s.lathe("palla", [(72.2, 1.7, 1.7), (73.6, 1.3, 1.3), (74.0, 0.8, 0.8), (74.8, 1.9, 1.9), (76.2, 2.4, 2.4), (77.8, 1.9, 1.9), (78.8, 0.6, 0.6), (80.4, 0.15, 0.15)], 12, (side * 29.8, -4.6))
    # the shield: an oval that bulges, in its frame of curls; nobody's arms on it
    s.lathe("scudo", [(72.4, 1.2, 1.2), (74.2, 3.8, 2.2), (77.4, 5.3, 2.9), (81.0, 5.5, 3.0), (84.4, 4.2, 2.4), (86.4, 1.6, 1.4)], 16, (0, -2.6))
    for side in (-1, 1):
        s.ricciolo("cartiglio", side * 5.4, 75.2, -4.4, 2.0, side)
        s.ricciolo("cartiglio", side * 4.9, 84.4, -4.4, 1.9, side)
    for k in range(-2, 3):
        s.limb("corona", [(k * 1.5, 86.6, -3.4, 0.75), (k * 1.9, 89.0 - abs(k) * 0.35, -3.6, 0.35)], 6)
    s.lastra("corona", -4.4, 4.4, 86.0, 87.2, -4.8, 2, 0.3, 0.9)
    return s


def catalano():
    """In the Catalan taste: a wide round arch of very long stones, set like a fan, on square jambs; round it a thin moulding that comes down to two little corbels. Flat on the wall: the lane is narrow."""
    s = Portale(9202, *HONEY)
    for side in (-1, 1):
        s.lastra("base", *sorted((side * 16.5, side * 27.2)), 0, 4.2, -2.2, BACK, 0.4, 0.58)
        y, k = 4.2, 0
        while y < SPRING - 0.5:
            high = min(7.2, SPRING - y)
            s.lastra("piedritto", *sorted((side * 16.5, side * (26.4 if k % 2 else 22.6))), y + 0.08, y + high - 0.08, -1.3, BACK, 0.22, 0.7 + 0.06 * math.sin(k * 2.1 + side))
            y, k = y + high, k + 1
    s.arco("ventaglio", DOOR, 31.5, -1.4, 15, 0.22, tone=0.74, every=0.025)
    s.fascia("ghiera", 31.5, 2.0, -3.0, n=26)
    s.fascia("ghiera", 33.5, 0.9, -1.8, n=26)
    for side in (-1, 1):  # the moulding comes down a little below the springing, on a corbel of leaves
        s.lastra("ghiera", *sorted((side * 31.5, side * 33.5)), 34.5, SPRING, -3.0, BACK, 0.25, 0.86)
        s.lathe("peduccio", [(28.6, 0.5, 0.5), (30.2, 1.5, 1.4), (32.0, 2.0, 1.9), (33.6, 2.7, 2.5), (34.5, 2.9, 2.7)], 10, (side * 32.5, -1.0), lambda y, t: 0.12 * math.cos(5 * t))
    # a small shield over the arch, nothing on it, and the row of little points the masons cut in the moulding
    s.pezzo("scudetto", [(-3.6, 82.4), (-3.6, 77.6), (0, 74.8), (3.6, 77.6), (3.6, 82.4)][::-1], -2.6, BACK, 0.45, 0.8)
    for k in range(25):
        a = math.pi * (k + 0.5) / 25
        x, y = around(0, SPRING, 32.5, a)
        s.limb("punta", [(x, y, -2.8, 0.62), (x, y, -3.9, 0.1)], 4)
    return s


def staiti():
    """In the classical style of the eighteen hundreds: smooth ashlar, two flat pilasters, a round arch with its plain key, a straight cornice with its dentils on two brackets."""
    s = Portale(9203, *PALE)
    for side in (-1, 1):
        s.lastra("zoccolo", *sorted((side * 16.5, side * 29.6)), 0, 6.0, -4.2, BACK, 0.4, 0.6)
        y, k = 6.0, 0
        while y < SPRING - 0.5:
            high = min(8.6, SPRING - y)
            s.lastra("concio", *sorted((side * 16.5, side * 21.4)), y + 0.1, y + high - 0.1, -1.0, BACK, 0.3, 0.72 + 0.04 * (k % 2))
            y, k = y + high, k + 1
        s.lastra("lesena", *sorted((side * 21.4, side * 28.6)), 6.0, 60.4, -2.4, BACK, 0.35, 0.78)
        s.lastra("specchio", *sorted((side * 23.0, side * 27.0)), 9.5, 57.0, -1.9, -1.2, 0, 0.5)
        s.modanatura("capitello", *sorted((side * 21.6, side * 28.4)), [(60.4, 61.2, 3.2), (61.2, 63.2, 2.6), (63.2, 64.6, 3.8)])
        s.lastra("imposta", *sorted((side * 16.2, side * 21.6)), SPRING - 1.8, SPRING, -2.0, BACK, 0.3, 0.86)
        for k in range(4):  # the bracket under the cornice, in steps
            s.lastra("mensola", *sorted((side * 22.4, side * 27.6)), 64.6 + 1.5 * k, 66.1 + 1.5 * k, -(3.0 + 1.3 * k), BACK, 0.25, 0.74 + 0.03 * k)
    s.pennacchi("pennacchio", 21.0, 21.6, 64.6, -0.5)
    s.arco("arco", DOOR, 21.4, -1.2, 13, 0.3)
    s.pezzo("chiave", [(-2.2, 55.4), (2.2, 55.4), (3.4, 63.8), (-3.4, 63.8)], -3.2, BACK, 0.5, 0.84)
    s.lastra("fregio", -22.4, 22.4, 64.6, 70.6, -1.0, BACK, 0, 0.7)
    s.dentelli("dentello", -28, 28, 69.6, 70.6, 4.2, 2.2)
    s.modanatura("cornice", -28.4, 28.4, [(70.6, 71.6, 5.2), (71.6, 73.0, 7.4), (73.0, 74.4, 8.6)])
    return s


ALL = {"portale_fontana": fontana, "portale_catalano": catalano, "portale_staiti": staiti}


def little():
    """The same in the hand, in a few boxes, on the stone of the city's blocks."""
    import gen_architettura as draft
    from gen_architettura import PACK, Paint, Piece
    draft.OUT = os.path.join(PACK, "models", "block", "palazzi")
    os.makedirs(draft.OUT, exist_ok=True)
    F = "finestra_verde"
    stone, under = Paint(F, 32, 48, 64, 56, True), Paint(F, 32, 56, 64, 64, True)
    for name in ALL:
        p = Piece(name, F)
        for x in (1, 11.6):
            p.box("piedritto", (x, 0, 6), (x + 3.4, 9, 9), stone)
            p.box("base", (x - 0.4, 0, 5.4), (x + 3.8, 1.4, 9.4), under)
        p.box("arco", (3.4, 9, 6.4), (12.6, 11.6, 9), stone)
        p.box("cornice", (0.4, 11.6, 5), (15.6, 13, 9.4), under)
        if name == "portale_fontana":
            p.box("scudo", (6, 13, 6), (10, 16, 8.6), stone)
            for x, turn in ((1.4, 22.5), (10.6, -22.5)):
                p.box("timpano", (x, 13, 6.2), (x + 4, 14.4, 8.8), stone, turn=("z", turn, (x + 2, 13, 7.5)))
        elif name == "portale_catalano":
            p.box("scudetto", (6.8, 13, 7), (9.2, 15.4, 8.4), stone)
        p.write()


def main(argv):
    models = {name: make() for name, make in ALL.items()}
    if "--foglio" in argv:
        sheet(argv[argv.index("--foglio") + 1], models, 620)
        return
    little()
    os.makedirs(SHEET, exist_ok=True)
    mcp = Mcp()
    try:
        for name, m in models.items():
            m.write(FEATURE, name)
            m.img.save(os.path.join(SHEET, name + ".png"), optimize=True)
            m.project(mcp, "statue", name, [(name, m.img)])
    finally:
        mcp.close()


if __name__ == "__main__":
    main(sys.argv[1:])
