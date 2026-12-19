#!/usr/bin/env python3
"""
The palms of Trapani (docs/studi/TRAPANI_FEDELTA_VISIVA.md, VE-04 to VE-06), as in the photographs of Wikimedia Commons: the date palms
under the Bastione dell'Impossibile and in Piazza Vittorio Emanuele, the Canary palms of the Villa, the Washingtonias of the Casina delle
Palme, the dwarf palms of the flower beds. A crown is made of fronds that rise, arch and hang, not of cubes of leaves; a trunk is as thick
as a trunk.

    python -P -E tools/gen_palme.py                   the textures and the drafts (art/blockbench/bozze/.../block/palme)
    python -P -E tools/blockbench_mcp.py porta palme  takes them through the Blockbench MCP: projects, checks, exports
    python -P -E tools/gen_palme.py consegna          cuts the exports into blocks: models, block states, names, world/gen/Chiome.java

A crown is up to nine metres across and a project of Blockbench three blocks: the crowns are drawn at a third of their size, about the
foot of the block over the trunk, and grow when they are delivered.
"""
import glob
import json
import math
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, "art", "blockbench")
PACK = os.path.join(ART, "bozze", "assets", "trapani_mafia")
WORLD = os.path.join(ROOT, "src", "features", "world", "main")
ASSETS = os.path.join(WORLD, "resources", "assets", "trapani_mafia")
MOD = "trapani_mafia:"
SMALL = 3.0  # how many times smaller the project of a crown is
CLEAR = (0, 0, 0, 0)


# ------------------------------------------------------------------ the textures

def hexc(h):
    return tuple(int(h[k:k + 2], 16) for k in (1, 3, 5))


def tint(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c) + (255,)


def save(img, name):
    for folder in (os.path.join(ART, "textures"), os.path.join(PACK, "textures", "block", "arredi"), os.path.join(ASSETS, "textures", "block", "verde")):
        os.makedirs(folder, exist_ok=True)
        img.save(os.path.join(folder, name + ".png"))


def frond(name, seed, tones, rib, widest, lean, gap, bare):
    """
    A feather leaf seen from above, its foot on the left: 128 x 32 pixels. From the rib the leaflets go out on both sides, leaning towards
    the tip, in a few tones; {@code widest} is how far the longest reach, {@code bare} the part of the stalk that has only spines.
    """
    rng = random.Random(seed)
    img = Image.new("RGBA", (128, 32), CLEAR)

    def reach(t):
        if t < bare:
            return 0
        s = (t - bare) / (1 - bare)
        return widest * min(1, 0.45 + 2.2 * s) * (1 - max(0, s - 0.35) / 0.65 * 0.72)

    for side in (-1, 1):
        x = 128 * bare + (gap / 2 if side > 0 else 0)
        while x < 127:
            t = x / 128
            length = reach(t) * rng.uniform(0.86, 1.04)
            tone = rng.choice(tones)
            for s in range(int(round(length)) + 1):
                px, py = int(x + lean * s), (16 + s) if side > 0 else (15 - s)
                f = 1.08 - 0.22 * s / max(1, length) + rng.uniform(-0.04, 0.04)
                for k in range(2 if s < length * 0.62 else 1):
                    if 0 <= px + k < 128 and 0 <= py < 32:
                        img.putpixel((px + k, py), tint(tone, f))
            x += gap
    for x in range(128):
        t = x / 128
        for y in ((15, 16) if t < 0.8 else (15 if x % 2 else 16,)):
            img.putpixel((x, y), tint(rib, 1.06 - 0.2 * t + rng.uniform(-0.04, 0.04) - (0.12 if y == 16 else 0)))
        if t < bare and x % 4 == 1:
            for y in (14, 17):
                img.putpixel((x, y), tint(rib, 0.8))
    save(img, name)


def fan(name, seed, tones, rib, threads):
    """
    A fan leaf, its foot on the left: 48 x 32 pixels, 14 of them of the stalk, then the blade, folded like a fan, its outer third parted
    into fingers; from the fingers of the Washingtonia hang threads.
    """
    rng = random.Random(seed)
    img = Image.new("RGBA", (32, 48), CLEAR)
    cx, cy, big, folds = 15.5, 17.5, 16.5, 22
    shades = [rng.uniform(0.9, 1.08) for _ in range(folds + 1)]
    long = [rng.uniform(0.86, 1.0) for _ in range(folds + 1)]
    for y in range(34):
        for x in range(32):
            dx, dy = x - cx, cy - y
            r, a = math.hypot(dx, dy), math.atan2(dx, dy)  # 0 at the top, a turn to the right positive
            if abs(a) > math.radians(148):
                continue
            place = (a / math.radians(296) + 0.5) * folds
            k = min(folds - 1, int(place))
            u = abs(place - k - 0.5) * 2
            t = r / (big * long[k])
            if t > 1 or t > 0.56 and u > 1 - ((t - 0.56) / 0.44) ** 1.25:
                continue
            tone = tones[k % len(tones)]
            f = shades[k] * (1.1 if place - k < 0.5 else 0.88) * (1.12 - 0.22 * t)
            if t < 0.2:
                img.putpixel((x, y), tint(rib, 1.0 + rng.uniform(-0.05, 0.05)))
            else:
                img.putpixel((x, y), tint(tone, f))
    for _ in range(threads):
        x, y = rng.randrange(3, 29), rng.randrange(2, 12)
        for k in range(rng.randrange(2, 5)):
            if 0 <= y + k < 34 and img.getpixel((x, y + k))[3] == 0:
                img.putpixel((x, y + k), tint((206, 196, 160), 1))
    for y in range(18, 48):
        for x in (15, 16):
            img.putpixel((x, y), tint(rib, (1.0 if x == 15 else 0.82) + rng.uniform(-0.04, 0.04)))
        if y > 33 and y % 4 == 0:
            for x in (14, 17):
                img.putpixel((x, y), tint(rib, 0.75))
    save(img.transpose(Image.Transpose.ROTATE_270), name)  # drawn upright, laid down


def scales(name, seed, body, wide, high, dark, light):
    """The trunk of a feather palm: the feet of the fallen fronds, in rows of lozenges one over the other."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    tones = {}
    for y in range(16):
        for x in range(16):
            row = y // high
            shift = wide / 2 if row % 2 else 0
            col = int((x + shift) % 16 // wide)
            u = ((x + shift) % wide + 0.5) / wide * 2 - 1
            v = (y % high + 0.5) / high
            f = tones.setdefault((row % (16 // high), col), rng.uniform(0.9, 1.1))
            edge = abs(u) * 0.5 + v  # the lower tip of a lozenge
            f *= dark if edge > 1.12 or abs(u) > 0.86 else light if v < 0.34 else 1.0
            img.putpixel((x, y), tint(body, f + rng.uniform(-0.05, 0.05)))
    save(img, name)


def rings(name, seed, body):
    """The trunk of the Washingtonia: grey, smooth, ringed, with the cracks that go down it."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    cracks = {3: (2, 11), 7: (8, 16), 11: (0, 7), 14: (5, 13)}
    for y in range(16):
        ring = 0.86 if y % 4 == 3 else 1.05 if y % 4 == 0 else 1.0
        for x in range(16):
            f = ring + rng.uniform(-0.05, 0.05)
            if x in cracks and cracks[x][0] <= y < cracks[x][1]:
                f *= 0.78
            img.putpixel((x, y), tint(body, f))
    save(img, name)


def heart(name, seed, tones):
    """Where the fronds come out: the feet of the stalks, upright, one against the other."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        tone = tones[(x // 2) % len(tones)]
        for y in range(16):
            f = (1.08 if x % 2 == 0 else 0.84) * (1.1 - 0.25 * y / 15) + rng.uniform(-0.05, 0.05)
            img.putpixel((x, y), tint(tone, f))
    save(img, name)


def textures():
    frond("fronda_canarie", 501, [hexc("#4c7a31"), hexc("#5a8a39"), hexc("#3f6a2a"), hexc("#6a9a45")], hexc("#b7bd74"), 14.5, 0.9, 3, 0.1)
    frond("fronda_dattero", 502, [hexc("#6f8f5c"), hexc("#7f9f6b"), hexc("#5f7f50"), hexc("#8dab78")], hexc("#bdbf86"), 12.5, 1.15, 3, 0.14)
    frond("fronda_secca", 503, [hexc("#a88a55"), hexc("#93743f"), hexc("#bb9d66"), hexc("#7d6236")], hexc("#8d7040"), 10.5, 1.3, 4, 0.14)
    fan("ventaglio", 504, [hexc("#6d9440"), hexc("#7fa64e"), hexc("#5d8436")], hexc("#b9bf66"), 26)
    fan("ventaglio_secco", 505, [hexc("#b29363"), hexc("#9c7c4b"), hexc("#c6a878")], hexc("#8d7040"), 10)
    scales("tronco_dattero", 506, hexc("#8f7a5c"), 4, 4, 0.66, 1.16)
    scales("tronco_canarie", 507, hexc("#8a6f50"), 8, 4, 0.62, 1.18)
    rings("tronco_washingtonia", 508, hexc("#9d9284"))
    heart("cuore_palma", 509, [hexc("#8d6f45"), hexc("#7f8850"), hexc("#9b7f52"), hexc("#6f7c45")])


# ------------------------------------------------------------------ the crowns

def add(a, b, k=1.0):
    return tuple(a[i] + b[i] * k for i in range(3))


def cross(a, b):
    return a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]


def angles(ax, ay, az):
    """The turns about x, then y, then z (the order of the game) that take the three axes there."""
    b = -math.asin(max(-1, min(1, ax[2])))
    if abs(math.cos(b)) < 1e-5:
        return math.degrees(math.atan2(-az[1], ay[1])), math.degrees(b), 0.0
    return math.degrees(math.atan2(ay[2], az[2])), math.degrees(b), math.degrees(math.atan2(ax[1], ax[0]))


class Crown:
    """A crown about the axis (8, 8) of the block over the trunk, in pixels of its true size."""

    def __init__(self, name, *textures, small=SMALL):
        self.name, self.textures, self.elements, self.small = name, list(textures), [], small

    def point(self, p):
        return [round((p[0] - 8) / self.small + 8, 4), round(p[1] / self.small, 4), round((p[2] - 8) / self.small + 8, 4)]

    def plane(self, name, middle, along, across, length, z0, z1, uv, texture):
        """
        A sheet: {@code length} long about {@code middle}, its width from z0 to z1 on the way {@code across}; uv is
        (u at its foot, v at z0, u at its end, v at z1) in sixteenths of the texture; the same drawing on both faces.
        """
        turn = angles(along, cross(across, along), across)
        u0, v0, u1, v1 = (round(v, 4) for v in uv)
        paint = "#%d" % self.textures.index(texture)
        a, b = add(middle, (-length / 2, 0, z0)), add(middle, (length / 2, 0, z1))
        self.elements.append({"name": name, "from": self.point(a), "to": self.point(b), "rotation": dict(zip("xyz", (round(t, 2) for t in turn))) | {"origin": self.point(middle)},
                              "faces": {"up": {"uv": [u0, v0, u1, v1], "texture": paint}, "down": {"uv": [u0, v1, u1, v0], "texture": paint}}})

    def box(self, name, a, b, texture, uv=None, faces="north south east west", turned=0.0):
        paint = "#%d" % self.textures.index(texture)
        e = {"name": name, "from": self.point(a), "to": self.point(b), "faces": {}}
        for f in faces.split():
            w = b[2] - a[2] if f in ("east", "west") else b[0] - a[0]
            h = b[2] - a[2] if f in ("up", "down") else b[1] - a[1]
            e["faces"][f] = {"uv": uv or [0, 0, min(16, round(w, 3)), min(16, round(h, 3))], "texture": paint}
        if turned:
            e["rotation"] = {"origin": self.point((8, a[1], 8)), "axis": "y", "angle": turned}
        self.elements.append(e)

    def feather(self, name, texture, yaw, rise, droop, length, high, pieces, half, fold, start=2.0, twist=0.0):
        """
        A feather leaf: from the heart at height {@code high}, going up at {@code rise} degrees and bending by {@code droop} to its tip,
        in {@code pieces}; {@code half} is half its width, {@code fold} how much its two halves stand up from the rib at the foot and
        at the tip (None: flat from there on).
        """
        c, s = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
        p = (8 + start * c, high, 8 + start * s)
        step = length / pieces
        for k in range(pieces):
            t = (k + 0.5) / pieces
            e = math.radians(rise - droop * t ** 1.35)
            turn = math.radians(yaw + twist * t)
            along = (math.cos(e) * math.cos(turn), math.sin(e), math.cos(e) * math.sin(turn))
            flat = (-math.sin(turn), 0.0, math.cos(turn))
            normal = cross(flat, along)
            middle = add(p, along, step / 2)
            u0, u1 = 16 * k / pieces, 16 * (k + 1) / pieces
            long = step * 1.05
            open_ = None if fold is None else fold[0] + (fold[1] - fold[0]) * t
            if open_ is None or abs(open_) < 4:
                self.plane("%s_%d" % (name, k), middle, along, flat, long, -half, half, (u0, 0, u1, 16), texture)
            else:
                a = math.radians(open_)
                self.plane("%s_%d_a" % (name, k), middle, along, add(tuple(v * math.cos(a) for v in flat), normal, math.sin(a)), long, 0, half, (u0, 8, u1, 16), texture)
                self.plane("%s_%d_b" % (name, k), middle, along, add(tuple(v * math.cos(a) for v in flat), normal, -math.sin(a)), long, -half, 0, (u0, 0, u1, 8), texture)
            p = add(p, along, step)

    def fan(self, name, texture, yaw, rise, stalk, blade, high, nod, fold, start=1.5):
        """A fan leaf: a stalk that goes out, the blade that nods at its end, its two halves hanging from the fold in the middle."""
        c, s = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
        flat = (-s, 0.0, c)
        e = math.radians(rise)
        along = (math.cos(e) * c, math.sin(e), math.cos(e) * s)
        p = (8 + start * c, high, 8 + start * s)
        self.plane(name + "_gambo", add(p, along, stalk / 2), along, flat, stalk, -0.9, 0.9, (0, 7, 16 * 14 / 48, 9), texture)
        p = add(p, along, stalk * 0.94)
        e = math.radians(max(-88, rise - nod))
        along = (math.cos(e) * c, math.sin(e), math.cos(e) * s)
        normal = cross(flat, along)
        a = -math.radians(fold)
        middle = add(p, along, blade / 2)
        wide = blade * 32 / 34 / 2
        self.plane(name + "_a", middle, along, add(tuple(v * math.cos(a) for v in flat), normal, math.sin(a)), blade, 0, wide, (16 * 14 / 48, 8, 16, 16), texture)
        self.plane(name + "_b", middle, along, add(tuple(v * math.cos(a) for v in flat), normal, -math.sin(a)), blade, -wide, 0, (16 * 14 / 48, 0, 16, 8), texture)

    def write(self):
        names = {str(k): MOD + "block/arredi/" + t for k, t in enumerate(self.textures)}
        names["particle"] = names["0"]
        path = os.path.join(PACK, "models", "block", "palme", self.name + ".json")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump({"ambientocclusion": False, "textures": names, "elements": self.elements}, f, indent=1)
            f.write("\n")
        print("%-24s %3d elements %4d faces" % (self.name, len(self.elements), sum(len(e["faces"]) for e in self.elements)))


GOLDEN = 137.507764


def date_palm():
    """Phoenix dactylifera: a slim crown, stiff grey-green fronds that arch at the end, some of last year's hanging dry."""
    c = Crown("chioma_dattero", "fronda_dattero", "fronda_secca", "cuore_palma")
    rng = random.Random(41)
    c.box("cuore", (4, 0, 4), (12, 9, 12), "cuore_palma")
    c.box("cuore_di_sbieco", (4, 0, 4), (12, 9, 12), "cuore_palma", turned=45)
    c.box("germoglio", (6, 9, 6), (10, 17, 10), "cuore_palma")
    many = 24
    for k in range(many):
        t = k / (many - 1)
        rise = 80 - 78 * t ** 0.85 + rng.uniform(-4, 4)
        c.feather("fronda_%02d" % k, "fronda_dattero", k * GOLDEN + rng.uniform(-8, 8), rise, 46 + 30 * t + rng.uniform(-6, 6), rng.uniform(44, 52) * (0.82 + 0.18 * min(1, t * 2.5)),
                  10 - 6 * t, 4, 6.6, (24, 4), twist=rng.uniform(-10, 10))
    for k in range(5):
        c.feather("secca_%d" % k, "fronda_secca", k * 72 + rng.uniform(-16, 16), -38 + rng.uniform(-8, 8), 46, rng.uniform(34, 40), 2, 3, 5.4, None, start=3)
    c.write()


def canary_palm():
    """Phoenix canariensis: the great round crown, deep green, fronds to the ground of it; the knob of cut stalks under it."""
    c = Crown("chioma_canarie", "fronda_canarie", "fronda_secca", "cuore_palma", "tronco_canarie")
    rng = random.Random(42)
    c.box("pigna", (0, -2, 0), (16, 10, 16), "cuore_palma", faces="north south east west up down")
    c.box("pigna_di_sbieco", (0.4, -2, 0.4), (15.6, 10, 15.6), "cuore_palma", faces="north south east west up down", turned=45)
    c.box("cuore", (3, 10, 3), (13, 18, 13), "cuore_palma")
    many = 34
    for k in range(many):
        t = k / (many - 1)
        rise = 84 - 104 * t ** 0.9 + rng.uniform(-3, 3)
        c.feather("fronda_%02d" % k, "fronda_canarie", k * GOLDEN + rng.uniform(-6, 6), rise, 62 + 18 * t + rng.uniform(-6, 6), rng.uniform(58, 66) * (0.78 + 0.22 * min(1, t * 2.5)),
                  15 - 11 * t, 4, 7.6, (20, 3), start=3 + 3 * t, twist=rng.uniform(-12, 12))
    for k in range(4):
        c.feather("secca_%d" % k, "fronda_secca", k * 90 + rng.uniform(-20, 20), -52 + rng.uniform(-6, 6), 34, rng.uniform(34, 40), 0, 3, 5.4, None, start=7)
    c.write()


def washingtonia():
    """Washingtonia: a small round crown of fans on long stalks, the dry ones of the year folded against the trunk."""
    c = Crown("chioma_washingtonia", "ventaglio", "ventaglio_secco", "cuore_palma")
    rng = random.Random(43)
    c.box("cuore", (4.4, -4, 4.4), (11.6, 8, 11.6), "cuore_palma")
    c.box("cuore_di_sbieco", (4.4, -4, 4.4), (11.6, 8, 11.6), "cuore_palma", turned=45)
    c.box("germoglio", (6.4, 8, 6.4), (9.6, 15, 9.6), "cuore_palma")
    many = 30
    for k in range(many):
        t = k / (many - 1)
        rise = 82 - 116 * t ** 0.92 + rng.uniform(-5, 5)
        c.fan("foglia_%02d" % k, "ventaglio", k * GOLDEN + rng.uniform(-7, 7), rise, rng.uniform(15, 19), rng.uniform(20, 23), 8 - 6 * t, 14 + 22 * t, 16 + 14 * t)
    for k in range(9):
        c.fan("secca_%d" % k, "ventaglio_secco", k * 40 + rng.uniform(-14, 14), -64 + rng.uniform(-8, 8), rng.uniform(11, 14), rng.uniform(17, 20), 0, 18, 34, start=3)
    c.write()


def dwarf_palm():
    """Chamaerops humilis, the dwarf palm of the coast and of the beds: a tuft of small stiff fans, knee high to waist high."""
    c = Crown("palma_nana", "ventaglio", "cuore_palma", small=1.0)
    rng = random.Random(44)
    for k, (x, z, h) in enumerate(((6.4, 7.2, 5), (9.6, 8.8, 3.4), (7.6, 10.2, 2.4))):
        c.box("fusto_%d" % k, (x - 1.3, 0, z - 1.3), (x + 1.3, h, z + 1.3), "cuore_palma", faces="north south east west up")
    many = 22
    for k in range(many):
        t = k / (many - 1)
        rise = 80 - 66 * t + rng.uniform(-5, 5)
        c.fan("foglia_%02d" % k, "ventaglio", k * GOLDEN + rng.uniform(-9, 9), rise, rng.uniform(7.5, 10), rng.uniform(8.5, 10), 3.4 - 2 * t, 8 + 16 * t, 10, start=1.0)
    c.write()


# ------------------------------------------------------------------ the blocks

# name: (how many times smaller its project is, (Italian, English, Sicilian))
CROWNS = {"chioma_dattero": (SMALL, ("Chioma di palma da datteri", "Date Palm Crown", "Cima di parma di dattuli")),
          "chioma_canarie": (SMALL, ("Chioma di palma delle Canarie", "Canary Palm Crown", "Cima di parma dî Canarii")),
          "chioma_washingtonia": (SMALL, ("Chioma di Washingtonia", "Washingtonia Crown", "Cima di Washingtonia")),
          "palma_nana": (1.0, ("Palma nana", "Dwarf Palm", "Giummarra"))}
# name: (half its thickness, the same of the square set across it, (Italian, English, Sicilian))
TRUNKS = {"tronco_dattero": (3.6, 3.6, ("Tronco di palma da datteri", "Date Palm Trunk", "Truncu di parma di dattuli")),
          "tronco_canarie": (6.4, 6.4, ("Tronco di palma delle Canarie", "Canary Palm Trunk", "Truncu di parma dî Canarii")),
          "tronco_washingtonia": (3.0, 3.0, ("Tronco di Washingtonia", "Washingtonia Trunk", "Truncu di Washingtonia"))}
FACINGS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def put(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, separators=(",", ":"))
        f.write("\n")


def true_size(element, small):
    e = json.loads(json.dumps(element))
    for at in ("from", "to"):
        e[at] = [(e[at][0] - 8) * small + 8, e[at][1] * small, (e[at][2] - 8) * small + 8]
    if "rotation" in e:
        o = e["rotation"]["origin"]
        e["rotation"]["origin"] = [(o[0] - 8) * small + 8, o[1] * small, (o[2] - 8) * small + 8]
    return e


def cells_of(e):
    """The blocks, from the one over the trunk, whose model may hold an element: none of it farther than a block from them."""
    spans = []
    for i in range(3):
        lo, hi = min(e["from"][i], e["to"][i]), max(e["from"][i], e["to"][i])
        spans.append(range(math.ceil((hi - 32) / 16 - 1e-6), math.floor((lo + 16) / 16 + 1e-6) + 1))
    return {(x, y, z) for x in spans[0] for y in spans[1] for z in spans[2] if y >= 0 or x or z}  # the trunk stands in those under it


def cut(elements):
    """As few blocks as needed for all the elements, those near the trunk first: {cell: elements}."""
    left = {k: cells_of(e) for k, e in enumerate(elements)}
    out = {}
    while left:
        count = {}
        for cells in left.values():
            for c in cells:
                count[c] = count.get(c, 0) + 1
        best = max(count, key=lambda c: (count[c] - 1.5 * (abs(c[0]) + abs(c[2]) + abs(c[1])), -abs(c[1]), c))
        out[best] = [k for k, cells in left.items() if best in cells]
        for k in out[best]:
            del left[k]
    return dict(sorted(out.items(), key=lambda i: (abs(i[0][0]) + abs(i[0][1]) + abs(i[0][2]), i[0])))


def shade(e):
    """The light a sheet has from where it is: the fronds at the top full, those below them less, whichever way the sheet turns."""
    if "rotation" not in e or e["from"][1] != e["to"][1]:
        return
    tilt = abs(e["rotation"].get("z", 0)) if abs(e["rotation"].get("z", 0)) < 90 else 180 - abs(e["rotation"].get("z", 0))
    up = e["rotation"]["origin"][1]
    e["shade_direction_override"] = "up" if up > 14 or tilt > 50 and up > 6 else "north" if up > -10 else "east"


def deliver():
    for old in glob.glob(os.path.join(ASSETS, "models", "block", "verde", "chioma_*.json")):
        os.remove(old)
    table = {}
    for name, (small, _) in CROWNS.items():
        with open(os.path.join(ART, "export", "block", "palme", name + ".json"), encoding="utf-8") as f:
            model = json.load(f)
        paints = {k: v.replace("block/arredi/", "block/verde/") for k, v in model["textures"].items()}
        elements = [true_size(e, small) for e in model["elements"]]
        for e in elements:
            shade(e)
        parts = cut(elements)
        if name == "palma_nana" and list(parts) != [(0, 0, 0)]:
            raise SystemExit("the dwarf palm does not fit in a block: " + str(list(parts)))
        variants = {}
        for p, (cell, inside) in enumerate(parts.items()):
            pieces = []
            for k in inside:
                e = elements[k]
                at = [16 * c for c in cell]
                piece = {"from": [round(e["from"][i] - at[i], 3) for i in range(3)], "to": [round(e["to"][i] - at[i], 3) for i in range(3)]}
                if "rotation" in e:
                    piece["rotation"] = e["rotation"] | {"origin": [round(e["rotation"]["origin"][i] - at[i], 3) for i in range(3)]}
                if "shade_direction_override" in e:
                    piece["shade_direction_override"] = e["shade_direction_override"]
                pieces.append(piece | {"faces": e["faces"]})
            ref = name if len(parts) == 1 else "%s_%d" % (name, p)
            used = {f["texture"][1:] for e in pieces for f in e["faces"].values()}
            put(os.path.join(ASSETS, "models", "block", "verde", ref + ".json"),
                {"ambientocclusion": False, "textures": {k: v for k, v in paints.items() if k in used or k == "particle"}, "elements": pieces})
            for facing, y in FACINGS:
                variants["facing=" + facing + ("" if len(parts) == 1 else ",parte=%d" % p)] = {"model": MOD + "block/verde/" + ref} | ({"y": y} if y else {})
        put(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": variants})
        table[name] = list(parts)
        print("%-22s %3d elements in %2d blocks" % (name, len(elements), len(parts)))
    for name, (half, across, _) in TRUNKS.items():
        paint = MOD + "block/verde/" + name

        def prism(r, turned):
            a, b = round(8 - r, 3), round(8 + r, 3)
            e = {"from": [a, 0, a], "to": [b, 16, b], "faces": {f: {"uv": [a, 0, b, 16], "texture": "#tronco"} for f in ("north", "south", "east", "west")}
                 | {f: {"uv": [a, a, b, b], "texture": "#tronco", "cullface": f} for f in ("up", "down")}}
            return e | ({"rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45}} if turned else {})
        put(os.path.join(ASSETS, "models", "block", "verde", name + ".json"), {"parent": "minecraft:block/block", "textures": {"particle": paint, "tronco": paint}, "elements": [prism(half, False), prism(across, True)]})
        ref = MOD + "block/verde/" + name
        put(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {"axis=x": {"model": ref, "x": 90, "y": 90}, "axis=y": {"model": ref}, "axis=z": {"model": ref, "x": 90}}})
    for name in list(TRUNKS) + ["palma_nana"]:
        put(os.path.join(ASSETS, "items", name + ".json"), {"model": {"type": "minecraft:model", "model": MOD + "block/verde/" + name}})
    for k, lang in enumerate(("it_it", "en_us", "scn_it")):
        path = os.path.join(WORLD, "lang", lang + ".json")
        with open(path, encoding="utf-8") as f:
            text = f.read().rstrip()
        known, body = json.loads(text), text[:-1].rstrip()
        for name, names in [(n, v[-1]) for n, v in list(CROWNS.items()) + list(TRUNKS.items())]:
            if "block.trapani_mafia." + name not in known:
                body += ',\n\t"block.trapani_mafia.%s": "%s"' % (name, names[k])
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(body + "\n}\n")
    lines = []
    for name, cells in table.items():
        if len(cells) > 1:
            rows = [", ".join("{%d, %d, %d}" % c for c in cells[k:k + 10]) for k in range(0, len(cells), 10)]
            lines.append("\tpublic static final int[][] %s = {\n\t\t\t%s};" % (name.replace("chioma_", "").upper(), ",\n\t\t\t".join(rows)))
    with open(os.path.join(WORLD, "java", "it", "trapanimafia", "world", "gen", "Chiome.java"), "w", encoding="utf-8", newline="\n") as f:
        f.write("package it.trapanimafia.world.gen;\n\n/**\n * Where the blocks of the crown of a palm go: (east, up, south) from the one over its trunk, in the order of their\n"
                " * {@code parte}, for a crown that faces north. Written by tools/gen_palme.py with the models: do not touch.\n */\n"
                "public final class Chiome {\n" + "\n".join(lines) + "\n\n\tprivate Chiome() {\n\t}\n\n"
                "\t/** Where (east, up, south) from the trunk goes when the crown that faces north faces that way instead. */\n"
                "\tpublic static int[] turned(int[] o, net.minecraft.core.Direction facing) {\n\t\treturn switch (facing) {\n"
                "\t\t\tcase EAST -> new int[] {-o[2], o[1], o[0]};\n\t\t\tcase SOUTH -> new int[] {-o[0], o[1], -o[2]};\n"
                "\t\t\tcase WEST -> new int[] {o[2], o[1], -o[0]};\n\t\t\tdefault -> o;\n\t\t};\n\t}\n}\n")


if __name__ == "__main__":
    if sys.argv[1:] == ["consegna"]:
        deliver()
    elif sys.argv[1:] == []:
        textures()
        date_palm()
        canary_palm()
        washingtonia()
        dwarf_palm()
    else:
        raise SystemExit(__doc__)
