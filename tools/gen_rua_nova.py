#!/usr/bin/env python3
"""
The first draft of the fronts of Via Garibaldi, the Rua Nova of the old city, as their photographs show them (docs/studi/TRAPANI_FEDELTA_VISIVA.md,
TF-19): the palace with the three-light windows near Via Torrearsa, tufa below and pale stone above, its great portal under a toothed arch;
Palazzo Milo, the portal of grey stone with a mask in its key under a round-bellied balcony, broken gables over the windows; Palazzo Riccio di
Morana, all cream, its queens carved between pilasters and the pediment with the arms. And the arch with a gallery over it that joins the bishop's
palace to the cathedral. The street runs two blocks along for every one across, so almost every piece is two blocks wide: one step of the front.
Each piece is a piece of wall too, in the same stone as the blocks round it.

    python -E tools/gen_rua_nova.py                    the textures (art/blockbench/textures) and the drafts (.../bozze/.../block/palazzi)
    python -P -E tools/blockbench_mcp.py porta palazzi   takes them through the MCP: projects, checks, exports
    python -P -E tools/sync_arredi.py                   brings the exports into the mod
"""
import math
import os

from PIL import Image

from gen_palazzi import ALL, NOT_BACK, Pen, Piece, R, TEXTURES, draft, hexc, scrolls, sheet, tall, tint

draft.SIZES.update({"rua_nova": (160, 128), "milo": (192, 128), "morana": (192, 128), "vescovado": 128})
CELL = 32  # a stone on a sheet is a square of two blocks by two


# ------------------------------------------------------------------ the textures

def spots(img, x0, y0, rows, colours):
    """A little picture in letters: {letter: colour}; a blank is left as it is."""
    for y, line in enumerate(rows):
        for x, ch in enumerate(line):
            if ch in colours:
                img.putpixel((x0 + x, y0 + y), tint(hexc(colours[ch]), 1))


def relief(pen, x0, y0, w, h, colour, height):
    """Something carved: {@code height}(x, y) says how much it stands out, the light comes from the left and from above."""
    for y in range(h):
        for x in range(w):
            here = height(x, y)
            f = 1 + 0.16 * (here - height(x - 1, y)) + 0.16 * (here - height(x, y - 1)) - (0.2 if here <= 0 else 0)
            pen.img.putpixel((x0 + x, y0 + y), tint(hexc(colour), max(0.55, min(1.25, f)) * (1 + pen.rng.uniform(-0.03, 0.03))))


def blob(*parts):
    """The height of a figure made of ovals: (centre x, centre y, half width, half height, how much it stands out)."""
    def height(x, y):
        best = 0
        for cx, cy, rx, ry, out in parts:
            d = ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2
            if d < 1:
                best = max(best, out * math.sqrt(1 - d))
        return best
    return height


def railing(pen, x0, y0, w, h, colour="#1E2125", belly=True):
    """Iron bars that swell towards the foot, between two rails."""
    for y in range(h):
        for x in range(w):
            bend = (1 if belly and h * 0.35 < y < h * 0.8 else 0)
            if y in (0, 1, h - 1) or (x + bend) % 4 == 0 or (y == h // 3 and x % 8 == 2):
                pen.img.putpixel((x0 + x, y0 + y), tint(hexc(colour), (1.25 if y == 0 else 1) * (1 + pen.rng.uniform(-0.05, 0.05))))


def textures():
    # the palace with the three-light windows
    img = sheet((160, 128), {"tufo": (0, 0, 2, 2), "pietra_da_taglio": (32, 0, 2, 2)})
    pen = Pen(img, 731)
    pen.moulding(64, 0, 96, 16, "#BC9F70")
    pen.moulding(64, 16, 96, 32, "#DACDAB")
    for y in range(26):  # the heads of the three lights and the eye over them, cut in one slab of stone
        for x in range(22):
            hole = False
            for c in (2.5, 10.5, 18.5):
                low, d = y >= 19, math.hypot(x - c, y - 18.5)
                hole |= abs(x - c) <= 2.6 and low or d < 2.4 or math.hypot(x - c, y - 15.5) < 1.6
            eye = math.hypot(x - 10.5, y - 8)
            hole |= eye < 2.8 or math.hypot(x - 10.5, y - 4.6) < 1.5 or math.hypot(x - 7.1, y - 9.4) < 1.5 or math.hypot(x - 13.9, y - 9.4) < 1.5
            if not hole:
                f = 0.8 if 3.9 < eye < 5 else 1.1 if 5 <= eye < 6 else 0.98
                img.putpixel((96 + x, y), tint(hexc("#CDBD98"), f * (1 + pen.rng.uniform(-0.04, 0.04))))
    for y in range(52):  # leaded glass, old and dark
        for x in range(22):
            lead = (x + y) % 6 == 0 or (x - y) % 6 == 0
            img.putpixel((120 + x, y), tint(hexc("#23292C" if lead else "#4C5C5C" if (x * 3 + y) % 11 < 3 else "#3A474A"), 1 + pen.rng.uniform(-0.03, 0.03)))
    for y in range(44):  # the door under the great arch: two leaves of dark boards with nails, a fan of iron over them
        for x in range(32):
            dx, dy = x - 15.5, 15.5 - y
            if y < 15:
                ray = int(math.degrees(math.atan2(dy, dx)) / 11.5) % 2 == 0 or math.hypot(dx, dy) < 5
                colour, f = ("#1C1B1A", 1) if ray else ("#3E4B4D", 1)
            else:
                colour, f = "#4B3524", 0.55 if x in (15, 16) or x % 5 == 0 else 1.25 if x % 5 == 2 and y % 6 == 3 else 0.95
            img.putpixel((x, 32 + y), tint(hexc(colour), f * (1 + pen.rng.uniform(-0.05, 0.05))))
    for y in range(56):  # the glass doors of the smaller arches
        for x in range(20):
            frame = x in (0, 9, 10, 19) or y in (0, 11, 12, 34, 55)
            img.putpixel((36 + x, 32 + y), tint(hexc("#3A2A1E" if frame else "#59696B" if (x * 2 + y) % 17 < 4 else "#42504F"), 1 + pen.rng.uniform(-0.03, 0.03)))
    img.save(os.path.join(TEXTURES, "rua_nova.png"))

    # Palazzo Milo: ochre in bands below, cream above, tufa worked in scrolls, grey stone, iron, green doors
    img = sheet((192, 128), {"fasce_ocra": (0, 0, 2, 2), "intonaco_crema": (32, 0, 2, 2)})
    pen = Pen(img, 732)
    pen.moulding(64, 0, 96, 16, "#C8A068")
    pen.moulding(64, 16, 96, 32, "#ACABA3")
    pen.sash(96, 0, 114, 40, "#3A3F3C", "#2B3336", 3, "#D8D2C2")
    for y in range(56):  # the green doors under the arches: a fan, then louvres
        for x in range(20):
            dx, dy = x - 9.5, 10 - y
            if y < 11:
                colour, f = ("#33483A", 0.9) if int(math.degrees(math.atan2(dy, dx)) / 16) % 2 == 0 or math.hypot(dx, dy) < 3 else ("#2A3235", 1)
            else:
                edge = x in (0, 1, 9, 10, 18, 19) or y in (11, 12, 33, 34, 55)
                colour, f = "#3E5A48", 1.0 if edge else (1.08, 0.86, 0.68)[y % 3]
            img.putpixel((116 + x, y), tint(hexc(colour), f * (1 + pen.rng.uniform(-0.03, 0.03))))
    for y in range(44):  # what closes the carriage way over its two leaves: carved panels, a fan of wood
        for x in range(32):
            dx, dy = x - 15.5, 15.5 - y
            if y < 15:
                f = 0.6 if int(math.degrees(math.atan2(dy, dx)) / 15) % 2 == 0 or 8.4 < math.hypot(dx, dy) < 9.6 else 1.0
            else:
                k, j = x % 16, (y - 15) % 15
                f = 0.55 if k in (0, 15) or j in (0, 14) else 1.15 if k in (2, 13) or j in (2, 12) else 0.92
            img.putpixel((138 + x, y), tint(hexc("#5F4330"), f * (1 + pen.rng.uniform(-0.05, 0.05))))
    railing(pen, 0, 32, 32, 14)
    # the pilasters that curl beside the middle window: a face between leaves, scroll under scroll
    relief(pen, 34, 32, 10, 38, "#C9A169", lambda x, y: 1.6 * max(0, math.cos(abs(x - 4.5) * 0.55)) * (0.55 + 0.45 * math.sin(y * 0.9)) if not 10 <= y < 18 else blob((5, 4, 3.2, 4.4, 3))(x, y - 10))
    relief(pen, 46, 32, 8, 12, "#B3B2AA", blob((4, 5, 3.4, 4.6, 3), (4, 6, 1, 1.6, 4), (1.6, 2, 1.8, 2.2, 2), (6.4, 2, 1.8, 2.2, 2), (4, 10, 2.6, 2, 2.4)))  # the mask
    for x, y in ((48, 36), (51, 36), (49, 40), (50, 40)):
        img.putpixel((x, y), tint(hexc("#55544E"), 1))
    relief(pen, 56, 32, 14, 16, "#CDA770", blob((7, 8, 5, 6.6, 2.4), (7, 8, 2.8, 4, 4), (1.6, 4, 2, 3, 2.6), (12.4, 4, 2, 3, 2.6), (2, 13, 2, 2, 2), (12, 13, 2, 2, 2)))  # the shield
    relief(pen, 72, 32, 10, 14, "#AFAEA6", lambda x, y: 1 + math.sin(x * 1.1 + y * 0.7) + math.sin(y * 1.1 - x * 0.5))  # leaves in the corners over the arch
    img.save(os.path.join(TEXTURES, "milo.png"))

    # Palazzo Riccio di Morana: cream on cream, brown leaves, white curtains, the reliefs, black iron
    img = sheet((192, 128), {"intonaco_crema": (0, 0, 2, 2)})
    pen = Pen(img, 733)
    pen.moulding(64, 0, 96, 16, "#F1E9D6")
    railing(pen, 64, 16, 32, 15, "#17191C")
    pen.louvres(96, 0, 106, 50, "#6B4331")
    for y in range(50):  # the white curtains behind the panes
        for x in range(20):
            frame = x in (0, 9, 10, 19) or y in (0, 24, 49)
            fold = (1.0, 0.9, 0.97, 0.84)[(x + (y // 5) % 2) % 4]
            img.putpixel((108 + x, y), tint(hexc("#5A3A2B" if frame else "#EDEBE2"), 1 if frame else fold))
    pen.sash(130, 0, 158, 38, "#5A3A2B", "#41505A", 3)
    for y in range(68):  # the great door, wood below and glass above
        for x in range(32):
            frame = x % 16 in (0, 15) or y in (0, 20, 21, 67)
            panel = y > 21 and (x % 16 in (3, 12) or (y - 22) % 15 in (2, 13))
            colour = "#5A3A2B" if frame or y > 21 else "#4A575A"
            img.putpixel((160 + x, y), tint(hexc(colour), (0.7 if frame else 1.18 if panel else 0.95) * (1 + pen.rng.uniform(-0.04, 0.04))))
    queens = [  # sitting between her drapes, a crown of towers on her head: one looks left, the other right
        blob((8, 6, 2.5, 3.2, 4), (8, 2.4, 3, 1.5, 4.4), (8, 14, 4, 5.5, 3.4), (3.6, 11, 1.6, 5, 2.6), (12.4, 14, 1.6, 4.6, 2.6), (8, 25, 6.4, 6, 4), (5, 33, 2.6, 5, 2.6), (11, 33, 2.6, 5, 2.6)),
        blob((8, 6, 2.5, 3.2, 4), (8, 2.4, 3, 1.5, 4.4), (8, 14, 4, 5.5, 3.4), (12.6, 8.6, 1.6, 5, 2.6), (3.4, 15, 1.6, 4.6, 2.6), (8, 26, 7, 5.4, 4), (4, 33, 2.8, 5, 2.6), (10, 34, 2.8, 4, 2.6))]
    for k, figure in enumerate(queens):
        relief(pen, 32 + 16 * k, 0, 16, 38, "#E6DAC0", figure)
    for k in range(2):  # a bust of a man in his cloak
        relief(pen, 16 * k, 40, 16, 18, "#E6DAC0", blob((8, 5, 2.6, 3.4, 4), (8, 4, 3.2, 3.6, 2.4), (8, 13.6, 6.4, 5, 3.2), (4 + 8 * k, 13, 2, 4, 4)))
    relief(pen, 34, 40, 30, 12, "#E6DAC0", blob((6, 4, 2.4, 2.8, 4), (6, 9, 4, 3.6, 3), (15, 3.4, 2.4, 2.8, 4), (15, 8.6, 4.4, 4, 3), (24, 4, 2.4, 2.8, 4), (24, 9, 4, 3.6, 3), (10.5, 10, 2, 2, 2), (19.5, 10, 2, 2, 2)))  # three putti
    relief(pen, 66, 40, 8, 10, "#EFE6D2", lambda x, y: 1.4 + math.sin(x * 1.7) * math.cos(y * 1.3) + (1 if y in (0, 9) else 0))  # the leaves of a capital
    relief(pen, 76, 40, 16, 16, "#E9DFC9", blob((8, 9, 5, 6, 3), (8, 9, 2.6, 3.4, 4.4), (2.4, 6, 2.4, 3.4, 2.8), (13.6, 6, 2.4, 3.4, 2.8), (8, 2, 4, 2, 3.4)))  # the arms, a crown over them
    for k in range(2):  # one lies along the slope of the gable, the other the other way
        figure = [(5, 4, 2.4, 2.8, 4), (9, 7.6, 4, 3.4, 3.4), (16, 9, 5, 2.8, 3.4), (23, 10, 4.6, 2, 3)]
        relief(pen, 96 + 28 * k, 52, 28, 12, "#E6DAC0", blob(*[((c if k else 28 - c), d, e, f, g) for c, d, e, f, g in figure]))
    img.save(os.path.join(TEXTURES, "morana.png"))

    # the arch of the bishop's palace
    img = sheet((128, 128), {"tufo": (0, 0, 2, 2)})
    pen = Pen(img, 734)
    pen.moulding(32, 0, 64, 16, "#C2A069")
    pen.columns(32, 16, 64, 28, "#C2A069")
    for y in range(30):  # the windows of the gallery: yellowish panes in an iron frame
        for x in range(16):
            frame = x in (0, 7, 8, 15) or y in (0, 9, 19, 29)
            img.putpixel((64 + x, y), tint(hexc("#35302A" if frame else "#B8A468" if (x + y) % 7 < 3 else "#8E8660"), 1 + pen.rng.uniform(-0.04, 0.04)))
    img.save(os.path.join(TEXTURES, "vescovado.png"))


# ------------------------------------------------------------------ the tools

class Muro:
    """A piece of wall so many blocks wide and high, with openings cut in it. Its two ends are walls as well ({@code ends}): at every step of the front one of them shows."""

    def __init__(self, name, texture, columns, rows, mould, ends=True):
        self.p, self.t, self.wide, self.high, self.mould, self.n, self.ends = Piece(name, texture, ao=False), texture, 16 * columns, 16 * rows, mould, 0, ends

    def stone(self, at, x0, x1, y0, y1, faces="north south", z0=0, z1=16):
        """Stone over a rectangle, from the square of the sheet at {@code at}: joint on joint with the blocks round the piece, so it is cut every two blocks."""
        for j in range(int(y0 // CELL), math.ceil(y1 / CELL)):
            for i in range(int(x0 // CELL), math.ceil(x1 / CELL)):
                a, b, c, d = max(x0, CELL * i), min(x1, CELL * i + CELL), max(y0, CELL * j), min(y1, CELL * j + CELL)
                if b - a < 0.2 or d - c < 0.2:
                    continue
                low, high = at[1] + CELL * (j + 1) - d, at[1] + CELL * (j + 1) - c
                paints = {"north": R(self.t, at[0] + CELL * (i + 1) - b, low, at[0] + CELL * (i + 1) - a, high)}
                skip = [f for f, inner in (("up", d < y1), ("down", c > y0), ("east", b < x1), ("west", a > x0)) if inner]
                which = [f for f in faces.split() if f not in skip]
                for side, at_end in (("west", a < 0.01), ("east", b > self.wide - 0.01)):
                    if self.ends and at_end:
                        which += [side] if side not in which else []
                        paints[side] = R(self.t, at[0] + z0, low, at[0] + z1, high)
                self.p.box("muro_%d" % self.n, (round(a, 2), round(c, 2), z0), (round(b, 2), round(d, 2), z1), self.mould, " ".join(which), paints)
                self.n += 1

    def bands(self, at, rows, z0=0, z1=16, span=None):
        """The wall round its openings, band over band: [(from, to, [(side, side), ...]), ...]."""
        lo, hi = span or (0, self.wide)

        def open_over(k, a, b):
            return 0 <= k < len(rows) and any(min(b, d) - max(a, c) > 0.2 for c, d in rows[k][2])
        for k, (y0, y1, holes) in enumerate(rows):
            edges = [lo] + [v for h in holes for v in h] + [hi]
            for n in range(0, len(edges), 2):
                a, b = edges[n], edges[n + 1]
                faces = "north south" + (" west" if n else "") + (" east" if n + 2 < len(edges) else "") + (" up" if open_over(k + 1, a, b) else "") + (" down" if open_over(k - 1, a, b) else "")
                self.stone(at, a, b, y0, y1, faces, z0, z1)

    def bar(self, name, x0, x1, y0, y1, out, mould=None, back=0, faces="north up down"):
        """A moulding along the wall, as long as one wants: in pieces, each within reach of its block."""
        cuts = within(x0, x1)
        for k, (a, b) in enumerate(zip(cuts, cuts[1:])):
            which = faces + (" west" if k == 0 else "") + (" east" if k == len(cuts) - 2 else "")
            self.p.box(name + ("_%d" % k if len(cuts) > 2 else ""), (a, y0, -out), (b, y1, back), mould or self.mould, which)

    def both(self, name, a, b, mould=None, faces=NOT_BACK, paints=None, cut=False):
        """A box and the same one on the other side."""
        mould = mould or self.mould
        other = {"a": (a, b), "b": ((self.wide - b[0], a[1], a[2]), (self.wide - a[0], b[1], b[2]))}
        for side, (p0, p1) in other.items():
            if cut:
                tall(self.p, "%s_%s" % (name, side), p0, p1, mould, faces)
            else:
                self.p.box("%s_%s" % (name, side), p0, p1, mould, faces, paints)


def within(x0, x1):
    """Where to cut something long, so that each piece stays within a block of the one its middle is in, as a model must."""
    k = math.floor((x0 + x1) / 32)
    if x0 >= 16 * k - 16 and x1 <= 16 * k + 32 and x1 - x0 <= 34:
        return [x0, x1]
    middle = 16 * round((x0 + x1) / 32)
    return within(x0, middle)[:-1] + within(middle, x1)


def arc(cx, half, spring, rise=None, step=2.0, point=0.0):
    """The bands of an opening over its spring: round, or {@code point}ed, its two arcs that much off the middle."""
    reach = half + point
    rise = rise or math.sqrt(reach * reach - point * point)
    out, y = [], 0.0
    while y < rise - 0.01:
        h = min(step, rise - y)
        m = y + h / 2
        d = math.sqrt(max(0.0, reach * reach - m * m)) - point if abs(rise - math.sqrt(reach * reach - point * point)) < 0.01 else half * math.sqrt(max(0.0, 1 - (m / rise) ** 2))
        out.append((round(spring + y, 2), round(spring + y + h, 2), [(round(cx - d, 2), round(cx + d, 2))]))
        y += h
    return out


def ring(p, name, cx, cy, r0, r1, z0, z1, n, a0=-90.0, a1=90.0, mould=None, odd=None, faces=NOT_BACK):
    """The long stones of an arch, between two circles round (cx, cy), from an angle to the other: 0 straight up, 90 to the side where x is less. {@code odd} = how much more every second one stands out."""
    step, middle = (a1 - a0) / n, (r0 + r1) / 2
    w = 2 * r1 * math.tan(math.radians(abs(step) / 2)) * 1.02
    for k in range(n):
        a = a0 + step * (k + 0.5)
        x, y = cx - math.sin(math.radians(a)) * middle, cy + math.cos(math.radians(a)) * middle
        out = z0 - (odd if odd and k % 2 else 0)
        p.box("%s_%d" % (name, k), (x - w / 2, y - (r1 - r0) / 2, out), (x + w / 2, y + (r1 - r0) / 2, z1), mould, faces, turn=("z", a, (x, y, 0)))


def cage(m, x0, x1, y0, y1, out, iron, chamfer=0.0, reach=9.0):
    """An iron railing round a balcony that stands {@code out} from the wall, its corners cut where {@code chamfer} is given; {@code iron} = (sheet, x, y, width, height)."""
    t, u, v, w, h = iron
    cuts = within(x0, x1)
    for k, (a, b) in enumerate(zip(cuts, cuts[1:])):
        m.p.box("ringhiera_%d" % k, (a, y0, -out), (b, y1, -out), R(t, u, v, u + min(w, b - a), v + h), "north south")
    side = out
    if chamfer:
        long, side = math.hypot(reach, chamfer), out - chamfer
        angle = math.degrees(math.atan2(chamfer, reach))
        m.p.box("ringhiera_smusso_a", (x0 - long, y0, -out), (x0, y1, -out), R(t, u, v, u + long, v + h), "north south", turn=("y", angle, (x0, y0, -out)))
        m.p.box("ringhiera_smusso_b", (x1, y0, -out), (x1 + long, y1, -out), R(t, u, v, u + long, v + h), "north south", turn=("y", -angle, (x1, y0, -out)))
        x0, x1 = x0 - reach, x1 + reach
    for name, x in (("a", x0), ("b", x1)):
        m.p.box("ringhiera_" + name, (x, y0, -side), (x, y1, 0), R(t, u, v, u + side, v + h), "east west")


# ------------------------------------------------------------------ the palace with the three-light windows

N = "rua_nova"
TUFA, PALE = (0, 0), (32, 0)
NT, NP, NTRACE, NLEAD, NDOOR, NGLASS = R(N, 64, 0, 96, 16, True), R(N, 64, 16, 96, 32, True), R(N, 96, 0, 118, 26), R(N, 120, 0, 142, 52), R(N, 0, 32, 32, 76), R(N, 36, 32, 56, 88)


def three_lights():
    # three lights under one pointed arch, between thin columns, an eye cut in the stone over them
    m = Muro("trifora_rua", N, 2, 5, NP)
    p, spring = m.p, 46
    m.bands(PALE, [(0, 10, []), (10, spring, [(5, 27)])] + arc(16, 11, spring, point=4) + [(round(spring + math.sqrt(209), 2), 80, [])])
    tall(p, "vetri", (5, 10, 6), (27, 62, 6), NLEAD, "north south")
    p.box("traforo", (5, 36, 2.4), (27, 62, 2.4), NTRACE, "north south")
    for k, x in enumerate((12, 20)):
        p.box("colonnina_%d" % k, (x - 0.9, 13, 1.2), (x + 0.9, 34, 3), NP, "north south east west")
        p.box("base_%d" % k, (x - 1.5, 10, 0.6), (x + 1.5, 13, 3.6), NP, "north east west up")
        p.box("capitello_%d" % k, (x - 1.8, 34, 0.2), (x + 1.8, 37, 4), NP, "north east west up down")
    m.both("stipite", (5, 10, 0.4), (6.4, 34, 2.8), faces="north east west")
    m.both("capitello_lato", (5, 34, -0.4), (7.2, 37, 3.6))
    m.both("peduccio", (1.4, 41, -2.8), (6, 46.4, 0))
    m.both("peduccio_basso", (2.4, 38, -1.5), (5.6, 41, 0))
    apex = math.degrees(math.asin(4 / 15))
    for side, cx, s in (("a", 20, 1), ("b", 12, -1)):
        ring(p, "ghiera_" + side, cx, spring, 15, 18.4, -2, 0, 6, apex * s, 90 * s, NP)
        ring(p, "listello_" + side, cx, spring, 18.4, 20, -1, 0, 6, (apex - 3) * s, 90 * s, NP)
    p.box("fiore", (14.4, 63, -2.6), (17.6, 68, 0), NP, NOT_BACK)
    m.bar("davanzale", 2.4, 29.6, 7, 10, 2.8)
    p.write()


def three_lights_below():
    # the great portal: an arch with teeth round a smaller one, seats of stone at its foot, the course over it
    m = Muro("portale_rua", N, 4, 6, NT)
    p = m.p
    m.bands(TUFA, [(0, 44, [(8, 56)])] + arc(32, 24, 44) + [(68, 96, [])], 0, 8)
    m.bands(TUFA, [(0, 32, [(16, 48)])] + arc(32, 16, 32) + [(48, 70, [])], 8, 16, (7, 57))
    tall(p, "anta", (16, 0, 12), (48, 48, 12), R(N, 0, 32, 32, 76), "north south")
    ring(p, "conci", 32, 32, 16, 21, 6.8, 8, 13, mould=NT, odd=0.7)
    ring(p, "denti", 32, 44, 21.2, 24.4, 1.6, 8, 21, mould=NT, odd=1.8)
    ring(p, "ghiera", 32, 44, 24.4, 29.6, -2.4, 0, 17, mould=NT)
    ring(p, "listello", 32, 44, 29.6, 31.8, -1.2, 0, 17, mould=NT)
    m.both("imposta", (2.2, 39, -4), (9.2, 44.4, 8))
    m.both("capitello", (3.6, 33.6, -2.4), (8.8, 39, 8))
    m.both("imposta_interna", (11.4, 28.4, 5.4), (17, 32.4, 8))
    m.both("sedile", (0, 0, -6), (8.4, 8, 0))
    m.both("sedile_alto", (0, 8, -4), (8.4, 12.6, 0))
    for k, (y0, y1, out) in enumerate(((84, 87.4, 2), (87.4, 90.6, 3.4), (90.6, 93, 2.4))):
        m.bar("marcapiano_%d" % k, 0, 64, y0, y1, out)
    p.write()

    # the smaller arches, with their doors of glass
    m = Muro("arco_rua", N, 2, 5, NT)
    p = m.p
    m.bands(TUFA, [(0, 44, [(6, 26)])] + arc(16, 10, 44) + [(54, 80, [])])
    tall(p, "porta", (6, 0, 6), (26, 54, 6), NGLASS, "north south")
    ring(p, "ghiera", 16, 44, 10, 14, -2, 0, 11, mould=NT)
    ring(p, "listello", 16, 44, 14, 15.8, -1, 0, 11, mould=NT)
    m.both("imposta", (1.2, 40.4, -3), (6.8, 44.6, 2))
    m.both("capitello", (2.4, 36, -1.8), (6.4, 40.4, 0))
    m.both("sedile", (0, 0, -5), (5.6, 7, 0))
    m.both("sedile_alto", (0, 7, -3.2), (5.6, 11, 0))
    p.write()

    # a narrow light with its sill
    m = Muro("monofora_rua", N, 1, 3, NT)
    p = m.p
    m.bands(TUFA, [(0, 11, []), (11, 32, [(5.4, 10.6)])] + arc(8, 2.6, 32, step=1.3) + [(34.6, 48, [])])
    p.box("vetro", (5, 11, 5), (11, 36, 5), R(N, 120, 0, 126, 25), "north south")
    ring(p, "ghiera", 8, 32, 2.6, 4.8, -1.2, 0, 7, mould=NT)
    m.both("imposta", (2.8, 30, -1.4), (5.6, 32.4, 1))
    m.bar("davanzale", 2.2, 13.8, 8, 11, 2)
    m.both("peduccio", (3.2, 5, -1.2), (5.6, 8, 0))
    p.write()

    # the foot of the wall, a long seat of stone; the course between two storeys
    m = Muro("zoccolo_rua", N, 1, 1, NT)
    m.stone(TUFA, 0, 16, 0, 8, "north south")  # in two courses: a whole cube would pass for a block that lets no light through
    m.stone(TUFA, 0, 16, 8, 16, "north south up")
    m.p.box("sedile", (0, 0, -5), (16, 7, 0), NT, "north east west up")
    m.p.box("sedile_alto", (0, 7, -3.2), (16, 11, 0), NT, "north east west up")
    m.p.box("sedile_raccordo", (0, 11, -1.6), (16, 13, 0), NT, "north east west up")
    m.p.write()
    m = Muro("marcapiano_rua", N, 1, 1, NP)
    m.stone(PALE, 0, 16, 0, 8, "north south down")
    m.stone(PALE, 0, 16, 8, 16, "north south up")
    for k, (y0, y1, out) in enumerate(((4, 7.4, 2), (7.4, 10.6, 3.4), (10.6, 13, 2.4))):
        m.p.box("fascia_%d" % k, (0, y0, -out), (16, y1, 0), NP, NOT_BACK)
    m.p.write()


# ------------------------------------------------------------------ Palazzo Milo

O = "milo"
OCHRE, CREAM = (0, 0), (32, 0)
OT, OG, OSASH, OGREEN, OPANEL = R(O, 64, 0, 96, 16, True), R(O, 64, 16, 96, 32, True), R(O, 96, 0, 114, 40), R(O, 116, 0, 136, 56), R(O, 138, 0, 170, 44)
OIRON, OCURL, OMASK, OSHIELD, OLEAVES = (O, 0, 32, 32, 14), R(O, 34, 32, 44, 70), R(O, 46, 32, 54, 44), R(O, 56, 32, 70, 48), R(O, 72, 32, 82, 46)


def milo():
    # the portal: grey stone, a pilaster askew on each side with its console, a mask in the key, the slab of the balcony
    m = Muro("portale_milo", O, 4, 6, OG)
    p = m.p
    m.bands(OCHRE, [(0, 56, [(16, 48)])] + arc(32, 16, 56) + [(72, 96, [])])
    tall(p, "sopraporta", (16, 32, 9), (48, 72, 9), OPANEL, "north south")
    ring(p, "ghiera", 32, 56, 16, 20.4, -2, 0, 13, mould=OG)
    ring(p, "listello", 32, 56, 16, 17.6, -3, 0, 13, mould=OG)
    m.both("pilastrino", (10.6, 0, -2), (16, 53, 0), faces="north east west", cut=True)
    m.both("scanalatura", (12.2, 4, -2.8), (14.4, 51, -2), faces="north east west", cut=True)
    m.both("imposta", (9.8, 53, -3.4), (16.6, 57, 0))
    for side, x0, x1, hinge, s in (("a", 1.2, 10.4, 10.4, 1), ("b", 53.6, 62.8, 53.6, -1)):
        for k in range(3):  # askew: the outer edge further out
            p.box("parasta_%s_%d" % (side, k), (x0, 5 + 22 * k, -3), (x1, 27 + 22 * k, 3), OG, "north east west", turn=("y", 16 * s, (hinge, 8, 0)))
    m.both("plinto", (0.4, 0, -6), (11, 6, 0), faces="north east west up")
    m.both("campo", (10.6, 60, -0.9), (17.4, 78, 0), paints={"north": OLEAVES})
    m.bar("campo_alto", 17.4, 46.6, 75.6, 78, 0.9)
    m.both("mensola_piede", (2.6, 70, -5), (9.4, 76, 0))
    m.both("mensola", (2.2, 76, -8), (9.8, 84, 0))
    m.both("mensola_voluta", (1.6, 84, -10.6), (10.4, 88, 0))
    p.box("maschera", (28, 70, -4.6), (36, 82, 0), OG, NOT_BACK, {"north": OMASK})
    m.bar("architrave", 9.8, 54.2, 78, 84, 2.4)
    m.bar("sottobalcone", -1, 65, 88, 91, 11.4)
    m.bar("lastra", -3, 67, 91, 96, 14)
    p.write()

    # over it the round-bellied balcony and the middle window: two pilasters that curl, a gable broken round the arms
    m = Muro("balcone_milo", O, 4, 6, OT)
    p = m.p
    m.bands(CREAM, [(0, 44, [(23, 41)]), (44, 96, [])])
    tall(p, "infisso", (23, 0, 4), (41, 44, 4), OSASH, "north south")
    m.both("stipite", (20.2, 0, -1.4), (23, 44, 0), faces="north east west", cut=True)
    m.bar("architrave", 20.2, 43.8, 44, 47, 1.6)
    m.both("parasta", (11, 4, -2.6), (20, 42, 0), faces="north east west", paints={"north": OCURL})
    m.both("parasta_base", (10, 0, -3.4), (20.6, 4, 0))
    for side, x, s in (("a", 9.6, 1), ("b", 54.4, -1)):
        scrolls(p, "ricciolo_basso_" + side, x, 8, s, 2.6, 2, OT)
        scrolls(p, "ricciolo_alto_" + side, x, 31, s, 2, 2, OT)
    m.both("capitello", (10, 42, -4), (20.8, 47, 0))
    m.bar("trabeazione", 9.4, 54.6, 47, 51, 4)
    m.bar("cornice", 7.6, 56.4, 51, 53.6, 6)
    for side, cx, s in (("a", 18, 1), ("b", 46, -1)):
        ring(p, "timpano_" + side, cx, 52, 8, 11, -5, 0, 4, 62 * s, -24 * s, OT)
        scrolls(p, "voluta_" + side, cx + 4.6 * s, 58.4, s, 3.4, 5, OT)
    p.box("stemma", (25, 53.6, -2.6), (39, 69.6, 0), OT, NOT_BACK, {"north": OSHIELD})
    p.box("corona", (26, 69.6, -3.4), (38, 72, 0), OT, NOT_BACK)
    for k, x in enumerate((26.4, 31, 35.6)):
        p.box("punta_%d" % k, (x, 72, -3), (x + 2, 74.4, 0), OT, NOT_BACK)
    cage(m, 6, 58, 0, 14, 13.4, OIRON, 4)
    p.write()

    # the other windows of the noble floor: the course and the two consoles below, the balcony, a gable broken in the middle
    m = Muro("finestra_milo", O, 2, 6, OT)
    p = m.p
    m.bands(OCHRE, [(0, 12, [])])
    m.bands(CREAM, [(12, 18, []), (18, 58, [(8, 24)]), (58, 96, [])])
    tall(p, "infisso", (8, 18, 4), (24, 58, 4), OSASH, "north south")
    m.bar("marcapiano", 0, 32, 11, 14, 1.8)
    m.both("mensola_piede", (3.6, -2, -3.6), (8.8, 4, 0))
    m.both("mensola", (3.2, 4, -7.4), (9.2, 9, 0))
    m.bar("lastra_sotto", -1.4, 33.4, 9, 12, 10.4)
    m.bar("lastra", -4, 36, 12, 15, 12.6)
    m.both("stipite", (5, 18, -1.5), (8, 58, 0), faces="north east west", cut=True)
    m.bar("architrave", 5, 27, 58, 61.4, 1.8)
    m.bar("fregio", 5.6, 26.4, 61.4, 65, 1.2)
    m.bar("cornice", 1.6, 30.4, 65, 68, 4.4)
    for side, cx, s in (("a", 9.6, 1), ("b", 22.4, -1)):
        ring(p, "timpano_" + side, cx, 66, 5, 7.4, -4, 0, 4, 78 * s, -30 * s, OT)
    cage(m, -3, 35, 15, 29, 11.6, OIRON)
    p.write()

    # the arches of the ground floor with their green doors; the course over them
    m = Muro("arco_milo", O, 2, 5, OT)
    p = m.p
    m.bands(OCHRE, [(0, 46, [(6, 26)])] + arc(16, 10, 46) + [(56, 80, [])])
    tall(p, "porta", (6, 0, 5), (26, 56, 5), OGREEN, "north south")
    m.both("stipite", (3, 0, -1.4), (6, 46, 0), faces="north east west", cut=True)
    ring(p, "ghiera", 16, 46, 10, 13, -1.4, 0, 11, mould=OT)
    p.box("chiave", (14, 55, -2.4), (18, 61, 0), OT, NOT_BACK)
    p.write()
    m = Muro("marcapiano_milo", O, 1, 1, OT)
    m.stone(OCHRE, 0, 16, 0, 12, "north south down")
    m.stone(CREAM, 0, 16, 12, 16, "north south up")
    m.p.box("fascia", (0, 11, -1.8), (16, 14, 0), OT, NOT_BACK)
    m.p.write()


# ------------------------------------------------------------------ Palazzo Riccio di Morana

V = "morana"
VM, VBLIND, VCURTAIN, VTWIN, VDOOR = R(V, 64, 0, 96, 16, True), R(V, 96, 0, 106, 50), R(V, 108, 0, 128, 50), R(V, 130, 0, 158, 38), R(V, 160, 0, 192, 68)
VIRON, VQUEENS, VBUSTS, VPUTTI, VLEAVES, VARMS = (V, 64, 16, 32, 15), [R(V, 32 + 16 * k, 0, 48 + 16 * k, 38) for k in range(2)], [R(V, 16 * k, 40, 16 + 16 * k, 58) for k in range(2)], R(V, 34, 40, 64, 52), R(V, 66, 40, 74, 50), R(V, 76, 40, 92, 56)
VLYING = [R(V, 96 + 28 * k, 52, 124 + 28 * k, 64) for k in range(2)]


def entablature(m, y, x0=0.0, x1=None):
    """The band under a floor and the cornice over it, as high as a block: {@code y} its foot."""
    x1 = m.wide if x1 is None else x1
    m.bar("architrave_alto", x0, x1, y, y + 4, 1.6)
    m.bar("gocciolatoio", x0, x1, y + 9.6, y + 12.4, 4.6)
    m.bar("cornice_alta", x0, x1, y + 12.4, y + 16, 6.4)


def morana():
    # the way in: two square pillars, the beam on them, the teeth and the slab of the long balcony
    m = Muro("portale_morana", V, 4, 6, VM)
    p = m.p
    m.bands((0, 0), [(0, 64, [(16, 48)]), (64, 96, [])])
    tall(p, "porta", (16, 0, 10), (48, 64, 10), VDOOR, "north south")
    m.both("pilastro", (6, 6, -8), (15, 60, 0), faces="north east west", cut=True)
    m.both("pilastro_base", (5, 0, -9), (16, 6, 0))
    m.both("collarino", (5.4, 58, -8.8), (15.6, 60.4, 0))
    m.both("capitello", (4.4, 60.4, -10), (16.6, 64, 0))
    m.bar("trave", 3, 61, 64, 76, 8)
    m.bar("guscia", 1.4, 62.6, 76, 80, 9.6)
    for k in range(9):
        p.box("dentello_%d" % k, (1.6 + 7.1 * k, 80, -12), (5.6 + 7.1 * k, 84.4, 0), VM, "north east west down")
    m.bar("sottobalcone", -2, 66, 84.4, 88, 13.4)
    m.bar("lastra", -4, 68, 88, 92, 14.8)
    m.bar("bordo", -5, 69, 92, 96, 15.8)
    p.write()

    # the window of the balcony: white curtains, leaves open on the wall, three putti on its cornice
    m = Muro("balcone_morana", V, 4, 6, VM)
    p = m.p
    m.bands((0, 0), [(0, 52, [(22, 42)]), (52, 96, [])])
    tall(p, "infisso", (22, 0, 4), (42, 52, 4), VCURTAIN, "north south")
    m.both("persiana", (10.6, 0, -1.8), (20.6, 52, -0.8), VBLIND, "north south east west", cut=True)
    m.both("stipite", (20.4, 0, -1), (22, 52, 0), faces="north east west", cut=True)
    m.bar("architrave", 18.6, 45.4, 52, 55.4, 1.6)
    m.bar("mensola", 15.6, 48.4, 55.4, 58, 3.6)
    m.bar("cornice", 13.6, 50.4, 58, 61, 6)
    p.box("putti", (17, 61, -3), (47, 73, 0), VM, NOT_BACK, {"north": VPUTTI})
    for k, x in enumerate((20.6, 29.8, 38.8)):
        p.box("testa_%d" % k, (x, 67.4, -4.4), (x + 4, 71.8, -2), VM, NOT_BACK)
    entablature(m, 80)
    cage(m, -4, 68, 0, 15, 14.6, VIRON)
    p.write()

    # between two pilasters, one over the other, a queen on her throne and the bust of a king
    for k, name in enumerate(("rilievo_morana", "rilievo_morana_b")):
        m = Muro(name, V, 2, 6, VM)
        p = m.p
        m.bands((0, 0), [(0, 8, []), (8, 46, [(8, 24)]), (46, 52, []), (52, 70, [(8, 24)]), (70, 96, [])], 0, 3)
        m.stone((0, 0), 0, 32, 0, 96, "north south", 3, 16)
        p.box("regina", (8, 8, 1.4), (24, 46, 3), VM, "north", {"north": VQUEENS[k]})
        p.box("regina_grembo", (10.4, 18, -1.6), (21.6, 25, 1.4), VM, NOT_BACK, {"north": R(V, 34.4 + 16 * k, 21, 45.6 + 16 * k, 28)})
        p.box("regina_busto", (12, 27, -0.4), (20, 37, 1.4), VM, NOT_BACK, {"north": R(V, 36 + 16 * k, 9, 44 + 16 * k, 19)})
        p.box("regina_testa", (13.6, 38, -1.4), (18.4, 45.4, 1.4), VM, NOT_BACK, {"north": R(V, 37.6 + 16 * k, 0.6, 42.4 + 16 * k, 8)})
        p.box("re", (8, 52, 1.4), (24, 70, 3), VM, "north", {"north": VBUSTS[k]})
        p.box("re_busto", (11, 53, -0.4), (21, 61, 1.4), VM, NOT_BACK, {"north": R(V, 3 + 16 * k, 49, 13 + 16 * k, 57)})
        p.box("re_testa", (13.6, 62, -1.2), (18.4, 68.6, 1.4), VM, NOT_BACK, {"north": R(V, 5.6 + 16 * k, 41.4, 10.4 + 16 * k, 48)})
        m.bar("mensolina", 7, 25, 48, 51, 1.8)
        m.both("parasta", (0.6, 4, -2.4), (6.8, 70, 0), faces="north east west", cut=True)
        m.both("parasta_base", (0, 0, -3.4), (7.6, 4, 0))
        m.both("capitello", (-0.2, 70, -4), (7.8, 80, 0), paints={"north": VLEAVES})
        entablature(m, 80)
        p.write()

    # the twin window of the last floor between its flat pilasters
    m = Muro("bifora_morana", V, 4, 4, VM)
    p = m.p
    m.bands((0, 0), [(0, 5, []), (5, 43, [(18, 30.4), (33.6, 46)]), (43, 64, [])])
    tall(p, "infisso", (18, 5, 4), (46, 43, 4), VTWIN, "north south")
    m.both("stipite", (14.8, 5, -1.6), (18, 43, 0), faces="north east west", cut=True)
    m.bar("architrave", 14, 50, 43, 47, 1.8)
    for side, x in (("a", 18), ("b", 33.6)):
        p.box("ringhierina_" + side, (x, 5, -1.2), (x + 12.4, 15, -1.2), R(V, 64, 16, 76, 31), "north south")
    m.both("parasta", (2, 0, -2), (9, 48, 0), faces="north east west", cut=True)
    m.both("capitello", (1.2, 42, -3.6), (9.8, 48, 0))
    m.both("goccia", (2.4, 39, -2.8), (8.6, 42, 0))
    entablature(m, 48)
    p.write()

    # the pediment on the line of the roof: the arms, two figures lying along the slopes
    m = Muro("timpano_morana", V, 6, 3, VM, ends=False)
    p = m.p
    m.bar("base", 1, 95, 0, 3.4, 3, back=12, faces="north south up down")
    for k in range(7):
        y, half = 3.4 + 3 * k, 44 * (1 - (3 * k + 1.5) / 24)
        m.stone((0, 0), round(48 - half, 2), round(48 + half, 2), y, y + 3, "north south east west up", 3, 11)
    slope = math.degrees(math.atan2(24, 45))
    for side, s in (("a", 1), ("b", -1)):
        for k in range(3):
            t = (k + 0.5) / 3
            x, y = 48 - s * 46 * (1 - t), 3.6 + 24 * t
            p.box("spiovente_%s_%d" % (side, k), (x - 9, y - 1.8, -2.4), (x + 9, y + 1.8, 12), VM, "north south up down east west", turn=("z", slope * s, (x, y, 4)))
    p.box("stemma", (40, 4, -1.6), (56, 20, 3), VM, NOT_BACK, {"north": VARMS})
    p.box("figura_a", (13, 3.4, -0.4), (41, 15.4, 3), VM, "north up", {"north": VLYING[1]})
    p.box("figura_b", (55, 3.4, -0.4), (83, 15.4, 3), VM, "north up", {"north": VLYING[0]})
    p.box("figura_a_testa", (33, 9.6, -2.4), (38, 15, 0), VM, NOT_BACK)
    p.box("figura_b_testa", (58, 9.6, -2.4), (63, 15, 0), VM, NOT_BACK)
    p.box("acroterio", (42, 27, -2), (54, 32, 12), VM, ALL)
    # the figure that sits on the top, a book on her knees
    p.box("seduta_veste", (43.4, 32, 0), (52.6, 37.4, 9.6), VM, "north south east west up")
    p.box("seduta_ginocchia", (43.8, 36.4, -0.6), (52.2, 39, 5), VM, NOT_BACK)
    p.box("seduta_busto", (45, 37.4, 4), (51, 44.4, 8.4), VM, "north south east west up")
    p.box("seduta_braccio_a", (43.2, 38.4, 2), (45.2, 43.6, 6.6), VM, "north south east west up", turn=("x", 14, (44, 43, 5)))
    p.box("seduta_braccio_b", (50.8, 38.4, 2), (52.8, 43.6, 6.6), VM, "north south east west up", turn=("x", 14, (52, 43, 5)))
    p.box("seduta_testa", (46, 44.4, 4.2), (50, 49.2, 8.2), VM, "north south east west up")
    p.box("seduta_libro", (45.4, 39, 0.2), (50.6, 39.8, 3.6), VM, "north east west up")
    p.write()

    # the windows of the two wings, with their brown leaves, and those of the last floor
    m = Muro("finestra_morana", V, 2, 6, VM)
    p = m.p
    m.bands((0, 0), [(0, 8, []), (8, 52, [(9, 23)]), (52, 96, [])])
    tall(p, "infisso", (9, 8, 4), (23, 52, 4), R(V, 111, 0, 125, 44), "north south")
    m.both("persiana", (1.4, 8, -1.8), (8.6, 52, -0.8), R(V, 96, 0, 103, 44), "north south east west", cut=True)
    m.bar("davanzale", 1, 31, 5, 8, 3)
    m.bar("architrave", 7, 25, 52, 55, 1.4)
    m.bar("cornice", 3, 29, 57, 60, 4.4)
    m.both("mensola", (4.4, 51, -3), (7, 57, 0))
    entablature(m, 80)
    p.write()
    m = Muro("finestra_morana_alta", V, 2, 4, VM)
    p = m.p
    m.bands((0, 0), [(0, 10, []), (10, 42, [(9, 23)]), (42, 64, [])])
    tall(p, "infisso", (9, 10, 4), (23, 42, 4), R(V, 131, 0, 145, 32), "north south")
    m.both("stipite", (6.4, 10, -1.2), (9, 42, 0), faces="north east west", cut=True)
    m.bar("davanzale", 4, 28, 7.4, 10, 2.4)
    m.bar("architrave", 5.6, 26.4, 42, 45, 1.6)
    entablature(m, 48)
    p.write()
    m = Muro("porta_morana", V, 2, 5, VM)
    p = m.p
    m.bands((0, 0), [(0, 54, [(8, 24)]), (54, 80, [])])
    tall(p, "porta", (8, 0, 6), (24, 54, 6), R(V, 160, 0, 176, 68), "north south")
    m.both("stipite", (5, 0, -1.4), (8, 54, 0), faces="north east west", cut=True)
    m.bar("architrave", 5, 27, 54, 57.4, 1.6)
    m.bar("cornice", 3, 29, 60, 62.6, 3)
    p.write()
    m = Muro("marcapiano_morana", V, 1, 1, VM)
    m.stone((0, 0), 0, 16, 0, 8, "north south down")
    m.stone((0, 0), 0, 16, 8, 16, "north south up")
    entablature(m, 0)
    m.p.write()


# ------------------------------------------------------------------ the arch of the bishop's palace

B = "vescovado"
BM, BRAIL, BPANE = R(B, 32, 0, 64, 16, True), R(B, 32, 16, 64, 28), R(B, 64, 0, 80, 30)


def bridge():
    # the arch over the street: almost a half circle from one wall to the other
    m = Muro("arco_vescovado", B, 5, 3, BM, ends=False)
    p, radius, low = m.p, 40.53, 6.53
    rows, y = [], 0.0
    while y < 34:
        half = math.sqrt(radius * radius - (y + 1 + low) ** 2)
        rows.append((y, y + 2, [(round(40 - half, 2), round(40 + half, 2))]))
        y += 2
    m.bands((0, 0), rows + [(34, 48, [])])
    ring(p, "ghiera", 40, -low, radius, radius + 4.4, -1.6, 0, 17, -76, 76, BM)
    p.box("chiave", (36.4, 32.6, -3.2), (43.6, 42, 0), BM, NOT_BACK)
    m.bar("cornice_bassa", 0, 80, 42.6, 45, 2.4)
    m.bar("cornice", 0, 80, 45, 48, 4.2)
    p.write()

    # over it the gallery: three arched windows between pilasters, little columns under the sills, a cornice
    m = Muro("loggia_vescovado", B, 5, 4, BM, ends=False)
    p = m.p
    middles = (15, 40, 65)
    arcs = [arc(c, 7.6, 34) for c in middles]
    m.bands((0, 0), [(0, 16, []), (16, 34, [(c - 7.6, c + 7.6) for c in middles])] + [(a[0], a[1], [h[2][0] for h in hs]) for hs in zip(*arcs) for a in hs[:1]] + [(41.6, 64, [])])
    for k, c in enumerate(middles):
        p.box("vetrata_%d" % k, (c - 8, 16, 6), (c + 8, 42, 6), BPANE, "north south")
        ring(p, "ghiera_%d" % k, c, 34, 7.6, 10, -1.4, 0, 9, mould=BM)
        p.box("balaustra_%d" % k, (c - 9.4, 2.4, -1.4), (c + 9.4, 13, 0), BM, NOT_BACK, {"north": BRAIL})
        p.box("davanzale_%d" % k, (c - 10.2, 13, -2.6), (c + 10.2, 16, 0), BM, NOT_BACK)
        m.p.box("imposta_%d" % k, (c - 10.4, 32, -1.8), (c - 7.4, 34.6, 0), BM, NOT_BACK)
        m.p.box("imposta_%d_b" % k, (c + 7.4, 32, -1.8), (c + 10.4, 34.6, 0), BM, NOT_BACK)
    for k, x in enumerate((2.4, 27.5, 52.5, 77.6)):
        tall(p, "lesena_%d" % k, (x - 2, 2, -1.2), (x + 2, 48, 0), BM, "north east west")
        p.box("capitello_%d" % k, (x - 2.4, 45, -2.2), (x + 2.4, 48, 0), BM, NOT_BACK)
    m.bar("architrave", 0, 80, 48, 52, 1.8)
    m.bar("cornice_sotto", 0, 80, 56, 59.6, 3.4)
    m.bar("cornice", 0, 80, 59.6, 64, 5.6)
    p.write()


if __name__ == "__main__":
    textures()
    three_lights()
    three_lights_below()
    milo()
    morana()
    bridge()
