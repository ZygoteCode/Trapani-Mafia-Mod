#!/usr/bin/env python3
"""
What grows in the country of the province (phase 20 [PV-2]) and what stands in its fields: the vines on their wires and the little bushes of Pantelleria, the wheat, the
sulla in flower, the yellow melons, the tomatoes on their stakes, the prickly pears, the agaves, the canes of the streams, the dry-stone wall, the sheets of the
greenhouses, the solar panels; the red and the brown earth, ploughed and not. Each plant in the phases of its year (ColturaBlock).

    python -X utf8 -P -E tools/gen_colture.py                   the textures and the drafts (art/blockbench/bozze/.../block/colture)
    python -X utf8 tools/blockbench_mcp.py porta colture        takes them through the Blockbench MCP: projects, checks, exports
    python -X utf8 -P -E tools/gen_colture.py consegna          brings the exports into the mod: models, block states, items, names
"""
import facce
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
CLEAR = (0, 0, 0, 0)
PHASES = 4


# ------------------------------------------------------------------ the textures

def tint(c, f=1.0, a=255):
    return tuple(max(0, min(255, round(v * f))) for v in c[:3]) + (a,)


def save(img, name):
    for folder in (os.path.join(ART, "textures"), os.path.join(PACK, "textures", "block", "arredi"), os.path.join(ASSETS, "textures", "block", "colture")):
        os.makedirs(folder, exist_ok=True)
        img.save(os.path.join(folder, name + ".png"))


def dot(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), c)


GREENS = [(84, 118, 46), (100, 136, 54), (70, 100, 40), (118, 150, 64)]
DEEP = [(58, 92, 44), (72, 108, 50), (48, 78, 38), (90, 126, 58)]
AUTUMN = [(172, 66, 38), (198, 112, 42), (206, 156, 62), (128, 58, 36), (150, 118, 50)]
STRAW = [(196, 170, 96), (178, 150, 80), (212, 188, 116), (160, 132, 70)]
EAR = [(214, 178, 84), (198, 158, 68), (226, 196, 108)]
BARK = [(104, 80, 58), (88, 66, 48), (120, 94, 70)]
WIRE = (150, 152, 150, 255)
LEAF = ((0, -1), (-1, 0), (0, 0), (1, 0), (-1, 1), (1, 1), (0, 1))


def leaves(img, rng, tones, count, box, size=LEAF):
    """Leaves one over the other in a box of the picture, darker towards the foot."""
    x0, y0, x1, y1 = box
    for _ in range(count):
        x, y = rng.randint(x0, x1), rng.randint(y0, y1)
        tone, light = rng.choice(tones), 1.12 - 0.3 * (y - y0) / max(1, y1 - y0)
        for k, (ox, oy) in enumerate(size):
            dot(img, x + ox, y + oy, tint(tone, light * (0.82 if k == 2 else rng.uniform(0.94, 1.06))))


def bunch(img, x, y, tones, rng):
    for oy, wide in ((0, 3), (1, 3), (2, 2), (3, 1)):
        for ox in range(wide):
            dot(img, x + ox + (3 - wide) // 2, y + oy, tint(rng.choice(tones), rng.uniform(0.9, 1.12)))


def vine(phase, black):
    """The wall of a row of vines, sixteen pixels long and eighteen high: the two wires and the shoots, then the leaves, the bunches, the colours of October."""
    rng = random.Random(41 + phase * 7)
    img = Image.new("RGBA", (16, 18), CLEAR)
    for y in (4, 13):
        for x in range(16):
            dot(img, x, y, WIRE)
    for k in range(5):  # the shoots, tied to the wires
        x = 1 + 3 * k + rng.randint(0, 1)
        for y in range(17, 2 + rng.randint(0, 4), -1):
            dot(img, x + (1 if y < 9 and k % 2 else 0), y, tint(rng.choice(BARK)))
    if phase == 1:
        leaves(img, rng, GREENS, 58, (0, 1, 15, 14))
    elif phase == 2:
        leaves(img, rng, DEEP, 60, (0, 1, 15, 13))
        for k in range(4):
            bunch(img, 1 + 4 * k + rng.randint(-1, 1), 11 + rng.randint(0, 2), [(66, 42, 88), (84, 54, 104), (48, 30, 66)] if black else [(204, 194, 104), (184, 172, 80), (220, 212, 132)], rng)
    elif phase == 3:
        leaves(img, rng, AUTUMN, 40, (0, 1, 15, 13))
    return img


def bush(phase):
    """The little bush of Pantelleria, low against the wind."""
    rng = random.Random(77 + phase)
    img = Image.new("RGBA", (16, 16), CLEAR)
    for k in range(6):
        a = math.radians(200 + 28 * k)
        for r in range(1, 7):
            dot(img, round(8 + math.cos(a) * r), round(14 + math.sin(a) * r * 0.9), tint(rng.choice(BARK)))
    if phase:
        for _ in range(46):
            a, r = rng.uniform(math.pi, 2 * math.pi), rng.uniform(0, 7)
            x, y = round(8 + math.cos(a) * r), round(13 + math.sin(a) * r)
            for ox, oy in LEAF[:5]:
                dot(img, x + ox, y + oy, tint(rng.choice([GREENS, DEEP, AUTUMN][phase - 1]), rng.uniform(0.86, 1.1)))
        if phase == 2:
            for x in (4, 8, 11):
                bunch(img, x, 11, [(206, 196, 110), (186, 172, 86)], rng)
    return img


def stalks(phase, tones, high, ears=None, gaps=1):
    """Stalks side by side, as high as {@code high}, with ears or flowers at their top."""
    rng = random.Random(high * 13 + phase)
    img = Image.new("RGBA", (16, 16), CLEAR)
    for x in range(0, 16, gaps):
        if rng.random() < 0.14:
            continue
        top = 15 - max(1, high + rng.randint(-2, 1))
        lean = rng.choice((-1, 0, 0, 1))
        for y in range(15, top - 1, -1):
            dot(img, x + (lean if y < (15 + top) // 2 else 0), y, tint(rng.choice(tones), 0.74 + 0.36 * (15 - y) / 15))
        if ears:
            for k in range(3):
                dot(img, x + lean, top + k - 1, tint(rng.choice(ears), 1.05))
            if x % 2 == 0:
                dot(img, x + lean, top - 2, tint(ears[-1], 1.12))
    return img


def sulla(phase):
    img = stalks(phase, GREENS if phase < 3 else STRAW, (4, 9, 11, 9)[phase], gaps=2)
    rng = random.Random(5 + phase)
    if phase in (1, 2):
        leaves(img, rng, GREENS, 14, (1, 8, 14, 14), LEAF[:4])
    if phase == 2:
        for _ in range(7):  # the crimson heads
            x, y = rng.randint(1, 13), rng.randint(1, 6)
            for ox, oy in ((0, 0), (1, 0), (0, 1), (1, 1), (0, 2), (1, 2)):
                dot(img, x + ox, y + oy, tint(rng.choice([(186, 34, 74), (206, 58, 96), (158, 24, 62)])))
    return img


def tomato(phase):
    rng = random.Random(19 + phase)
    img = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(16):
        dot(img, 8, y, tint(STRAW[y % 2], 0.92))  # the stake, a cane
    if phase < 3:
        leaves(img, rng, DEEP if phase else GREENS, (6, 26, 30)[phase], (4, (11, 4, 3)[phase], 11, 14))
    else:
        leaves(img, rng, STRAW, 9, (5, 6, 10, 14))
    if phase == 2:
        for _ in range(7):
            x, y = rng.randint(3, 11), rng.randint(6, 13)
            for ox, oy in ((0, 0), (1, 0), (0, 1), (1, 1)):
                dot(img, x + ox, y + oy, tint((204, 44, 30) if (ox + oy) % 2 else (224, 66, 44)))
    return img


def creeping(phase):
    """The melons seen from above: long shoots with round leaves on the ground."""
    rng = random.Random(23 + phase)
    img = Image.new("RGBA", (16, 16), CLEAR)
    for k in range(5):
        a = math.radians(72 * k + 20)
        for r in range(1, 8 if phase else 3):
            dot(img, round(8 + math.cos(a) * r), round(8 + math.sin(a) * r), tint(GREENS[2] if phase < 3 else STRAW[3]))
    leaves(img, rng, STRAW if phase == 3 else GREENS, (4, 26, 24, 9)[phase], (1, 1, 14, 14) if phase else (6, 6, 9, 9))
    return img


def noise(name, tones, seed, spots=(), size=16):
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    for y in range(size):
        for x in range(size):
            img.putpixel((x, y), tint(rng.choice(tones), rng.uniform(0.95, 1.05)))
    for tone, count, wide in spots:
        for _ in range(count):
            x, y = rng.randrange(size), rng.randrange(size)
            for k in range(wide):
                img.putpixel(((x + k) % size, y), tint(tone, rng.uniform(0.92, 1.08)))
    save(img, name)
    return img


RED = [(150, 86, 58), (160, 94, 64), (140, 78, 52), (154, 88, 60)]
BROWN = [(132, 108, 82), (142, 118, 90), (122, 100, 74), (136, 112, 84)]


def earth(name, tones, stones, seed):
    noise(name, tones, seed, ((stones, 5, 1), (tuple(round(v * 0.8) for v in tones[2]), 12, 2)))
    # the furrows go from one side to the other, four in a block: a ridge that takes the light and the bottom in the shade
    rng = random.Random(seed + 1)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        light = (1.16, 1.04, 0.8, 0.68)[y % 4]
        for x in range(16):
            img.putpixel((x, y), tint(rng.choice(tones), light * rng.uniform(0.94, 1.06)))
    for _ in range(4):
        dot(img, rng.randrange(16), rng.randrange(16), tint(stones))
    save(img, name + "_arata")


def pad_texture():
    """The flesh of a prickly pear, with its spines in rows."""
    rng = random.Random(3)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), tint(rng.choice([(104, 134, 74), (96, 126, 68), (112, 142, 82)]), 1.06 - 0.012 * y))
    for y in range(1, 16, 4):
        for x in range(1 + y // 4 % 2 * 2, 16, 4):
            img.putpixel((x, y), (206, 204, 160, 255))
    save(img, "ficodindia_pala")
    fruit = Image.new("RGBA", (8, 8))
    for y in range(8):
        for x in range(8):
            fruit.putpixel((x, y), tint((206, 92, 44) if y > 2 else (222, 128, 54), rng.uniform(0.92, 1.08)) if x < 4 else tint((234, 196, 60), rng.uniform(0.94, 1.06)))
    save(fruit, "ficodindia_frutto")


def agave_texture():
    img = Image.new("RGBA", (32, 8), CLEAR)
    rng = random.Random(8)
    for x in range(32):
        half = min(3.6, 1.8 + x * 0.12) if x < 16 else max(0.4, 3.6 * (31 - x) / 15)
        for y in range(8):
            d = abs(y - 3.5)
            if d <= half:
                edge = d > half - 0.9
                img.putpixel((x, y), tint((196, 188, 128) if edge and x % 3 == 0 else (128, 150, 128), (1.06 if d < 1 else 0.94) * rng.uniform(0.97, 1.03)))
    for x in (29, 30, 31):
        dot(img, x, 3, (74, 52, 40, 255))
    save(img, "agave_foglia")


def cane_texture():
    """The canes of the streams, two blocks high: jointed stems, long leaves, the plume at the top."""
    rng = random.Random(12)
    img = Image.new("RGBA", (16, 32), CLEAR)
    for x, top in ((2, 6), (6, 3), (9, 8), (13, 5)):
        for y in range(31, top, -1):
            dot(img, x, y, tint((150, 158, 88) if (y + x) % 6 else (118, 124, 66), 0.8 + 0.25 * (31 - y) / 31))
        for k in range(6):
            y, side, long = rng.randint(top + 3, 28), rng.choice((-1, 1)), rng.randint(2, 4)
            for s in range(1, long + 1):
                dot(img, x + side * s, y - (s if s < 3 else 4 - s), tint((112, 138, 72), rng.uniform(0.88, 1.1)))
        for k in range(6):
            for o in range(-1, 2):
                if o == 0 or rng.random() < 0.3:
                    dot(img, x + o, top - 1 + k - 2, tint((206, 192, 156), rng.uniform(0.86, 1.06)))
    save(img, "canna")


def stones_texture(name, tones, joint, seed):
    """Stones of every shape laid dry one on the other, the dark of the gaps between them."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), tint(joint))
    y = 0
    while y < 16:
        high = rng.choice((3, 4, 4, 5))
        x = -rng.randint(0, 3)
        while x < 16:
            wide = rng.randint(3, 6)
            tone, light = rng.choice(tones), rng.uniform(0.9, 1.1)
            for oy in range(high - 1):
                for ox in range(wide - 1):
                    if (ox, oy) in ((0, 0), (wide - 2, high - 2)) and rng.random() < 0.6:
                        continue
                    if y + oy < 16:
                        img.putpixel(((x + ox) % 16, y + oy), tint(tone, light * (1.08 if oy == 0 else 0.9 if oy == high - 2 else 1.0)))
            x += wide
        y += high
    save(img, name)


def sheet_texture():
    """The plastic of a greenhouse: milky, with the shade of its pipes."""
    rng = random.Random(31)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            pipe = x == 0
            img.putpixel((x, y), tint((168, 174, 174) if pipe else (226, 232, 230), rng.uniform(0.98, 1.02), 235 if pipe else 150))
    save(img, "telo_serra")


def panel_texture():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            frame, cell = x in (0, 15) or y in (0, 15), x % 5 == 0 or y % 5 == 0
            img.putpixel((x, y), (196, 200, 204, 255) if frame else (92, 110, 146, 255) if cell else tint((30, 44, 88), 1.1 - 0.02 * y))
    save(img, "pannello_solare")
    noise("gamba_zincata", [(150, 154, 156), (160, 164, 166), (142, 146, 148)], 6)


def tiles_texture():
    rng = random.Random(9)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), (214, 238, 242, 255) if x % 4 == 3 or y % 4 == 3 else tint(rng.choice([(98, 190, 214), (112, 200, 220), (86, 178, 206)])))
    # one tone a tile
    for ty in range(4):
        for tx in range(4):
            tone = tint(rng.choice([(98, 190, 214), (112, 200, 220), (86, 178, 206), (124, 208, 226)]))
            for oy in range(3):
                for ox in range(3):
                    img.putpixel((tx * 4 + ox, ty * 4 + oy), tone)
    save(img, "mosaico_piscina")


def marble_texture():
    """The Perlato di Sicilia as it comes out of the quarry: ivory, with the shells in it and the marks of the wire."""
    rng = random.Random(14)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), tint((222, 208, 180), rng.uniform(0.96, 1.03) * (0.95 if y % 8 == 7 else 1)))
    for _ in range(9):
        x, y = rng.randrange(15), rng.randrange(15)
        for ox, oy in ((0, 0), (1, 0), (0, 1)):
            img.putpixel((x + ox, y + oy), tint(rng.choice([(242, 234, 214), (198, 178, 146), (236, 224, 198)])))
    save(img, "perlato")


def shrub_textures():
    """The bushes of the maquis: the dense dark leaves of the lentisk, the cushion of thyme with its violet flowers, the spurge, yellow in spring."""
    rng = random.Random(90)
    img = Image.new("RGBA", (16, 16), CLEAR)
    leaves(img, rng, [(62, 88, 48), (76, 104, 56), (52, 76, 42), (92, 118, 66)], 74, (0, 0, 15, 15), LEAF[:5])
    for _ in range(5):
        dot(img, rng.randrange(16), rng.randrange(16), (150, 52, 40, 255))
    save(img, "lentisco")
    for phase in range(2):
        img = Image.new("RGBA", (16, 16), CLEAR)
        leaves(img, rng, [(112, 122, 92), (98, 110, 80), (128, 136, 104)], 60, (0, 0, 15, 15), LEAF[:4])
        if phase:
            for _ in range(34):
                dot(img, rng.randrange(16), rng.randrange(16), tint(rng.choice([(168, 118, 190), (190, 146, 208), (146, 98, 172)])))
        save(img, "timo_%d" % phase)
        img = Image.new("RGBA", (16, 16), CLEAR)
        leaves(img, rng, [(104, 132, 78), (120, 146, 88), (90, 116, 68)] if not phase else [(180, 186, 70), (200, 204, 84), (128, 150, 74)], 64, (0, 0, 15, 15), LEAF[:5])
        save(img, "euforbia_%d" % phase)


def textures():
    shrub_textures()
    for phase in range(PHASES):
        save(vine(phase, False), "vite_%d" % phase)
        save(bush(phase), "alberello_%d" % phase)
        save(sulla(phase), "sulla_%d" % phase)
        save(tomato(phase), "pomodoro_%d" % phase)
        save(creeping(phase), "melone_%d" % phase)
    save(vine(2, True), "vite_2_nera")
    save(stalks(0, GREENS, 4), "grano_0")
    save(stalks(1, GREENS, 11), "grano_1")
    save(stalks(2, STRAW, 11, EAR), "grano_2")
    save(stalks(3, STRAW, 3), "grano_3")
    noise("vite_ceppo", BARK, 2)
    noise("vite_palo", [(132, 120, 104), (142, 130, 112), (120, 108, 94)], 4)
    melon = noise("melone_frutto", [(226, 190, 54), (236, 204, 74), (214, 176, 44)], 5, (((190, 150, 40), 6, 3),))
    save(melon, "melone_frutto")
    earth("terra_rossa", RED, (206, 186, 156), 50)
    earth("terra_bruna", BROWN, (196, 188, 170), 60)
    pad_texture()
    agave_texture()
    cane_texture()
    stones_texture("muro_secco", [(196, 184, 156), (208, 198, 172), (180, 168, 142), (188, 180, 160)], (92, 82, 68), 70)
    stones_texture("muro_secco_lavico", [(74, 70, 70), (88, 82, 80), (62, 58, 60), (96, 88, 84)], (30, 28, 30), 71)
    sheet_texture()
    panel_texture()
    tiles_texture()
    marble_texture()


# ------------------------------------------------------------------ the models

class Model:
    """A model of one block in pixels; what is higher than it goes up to two blocks."""

    def __init__(self, name, *paints):
        self.name, self.paints, self.elements = name, list(paints), []

    def paint(self, texture):
        if texture not in self.paints:
            self.paints.append(texture)
        return "#%d" % self.paints.index(texture)

    def box(self, a, b, texture, faces="north south east west up down", uv=None, turn=None, name="pezzo"):
        e = {"name": name, "from": list(a), "to": list(b), "faces": {}}
        for f in faces.split():
            w = b[2] - a[2] if f in ("east", "west") else b[0] - a[0]
            h = b[2] - a[2] if f in ("up", "down") else b[1] - a[1]
            e["faces"][f] = {"uv": uv or [0, 0, min(16, round(w, 3)), min(16, round(h, 3))], "texture": self.paint(texture)}
        if turn:
            axis, angle, origin = turn
            e["rotation"] = {"origin": list(origin), "axis": axis, "angle": angle}
        self.elements.append(e)

    def sheet(self, x0, y0, x1, y1, z, texture, turn=None, uv=(0, 0, 16, 16), name="foglie"):
        """An upright sheet along x, drawn on both sides."""
        self.box((x0, y0, z), (x1, y1, z), texture, "north south", list(uv), turn, name)

    def write(self):
        names = {str(k): MOD + "block/arredi/" + t for k, t in enumerate(self.paints)}
        names["particle"] = names["0"]
        path = os.path.join(PACK, "models", "block", "colture", self.name + ".json")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            facce.separa({"elements": self.elements})
            json.dump({"ambientocclusion": False, "textures": names, "elements": self.elements}, f, indent=1)
            f.write("\n")
        print("%-22s %3d elements %4d faces" % (self.name, len(self.elements), sum(len(e["faces"]) for e in self.elements)))


def vines():
    for phase, black in [(p, False) for p in range(PHASES)] + [(2, True)]:
        t = "vite_%d%s" % (phase, "_nera" if black else "")
        m = Model(t, t)
        # two walls of leaves that lean one on the other, the top between them, the stock under
        m.sheet(0, 8, 16, 26, 6.4, t, ("x", 5, (8, 8, 6.4)), name="foglie_nord")
        m.sheet(0, 8, 16, 26, 9.6, t, ("x", -5, (8, 8, 9.6)), name="foglie_sud")
        if phase:
            m.box((0, 24.6, 5.4), (16, 24.6, 10.6), t, "up down", [0, 1, 16, 7], name="cima")
        m.box((7.1, 0, 7.1), (8.9, 9.5, 8.9), "vite_ceppo", "north south east west", turn=("z", 7, (8, 0, 8)), name="ceppo")
        m.write()
    m = Model("vite_palo", "vite_palo")
    m.box((0, 0, 7), (1.8, 27, 9), "vite_palo", "north south east west up", name="palo")
    m.write()
    for phase in range(PHASES):
        t = "alberello_%d" % phase
        m = Model(t, t)
        for a in (45, -45):
            m.sheet(0.5, 0, 15.5, 14, 8, t, ("y", a, (8, 0, 8)))
        if phase:
            m.box((4.6, 9.6, 4.6), (11.4, 9.6, 11.4), t, "up down", [4, 4, 12, 9], name="cima")
        m.write()


def field_plants():
    for name in ("grano", "sulla"):
        for phase in range(PHASES):
            t = "%s_%d" % (name, phase)
            m = Model(t, t)
            for k, z in enumerate((3.5, 8, 12.5)):
                m.sheet(0, 0, 16, 16, z, t, name="fila_%d" % k)
            m.sheet(0, 0, 16, 16, 8, t, ("y", 90, (8, 0, 8)), name="traverso")
            m.write()
    for phase in range(PHASES):
        t = "pomodoro_%d" % phase
        m = Model(t, t)
        for a in (0, 60, -60):
            m.sheet(0, 0, 16, 18, 8, t, ("y", a, (8, 0, 8)))
        m.write()
        t = "melone_%d" % phase
        m = Model(t, t)
        m.box((0, 1.2, 0), (16, 1.2, 16), t, "up down", [0, 0, 16, 16], name="tralci")
        m.sheet(1, 0, 15, 5, 8, t, ("y", 30, (8, 0, 8)), (1, 4, 15, 9))
        if phase == 2:
            m.box((4.2, 0, 5), (9.8, 4, 9), "melone_frutto", turn=("y", 20, (7, 0, 7)), name="melone_1")
            m.box((10, 0, 9.5), (14, 3.4, 13), "melone_frutto", turn=("y", -30, (12, 0, 11)), name="melone_2")
        m.write()


def prickly_pear():
    """The pads grow one on the edge of the other; in June their flowers, from August the fruits."""
    rng = random.Random(6)
    pads = []  # foot, lean (about z), turn (about y), size

    def pad(foot, lean, yaw, size, depth):
        pads.append((foot, lean, yaw, size))
        if depth == 0:
            return
        # the top edge of this pad, where the next ones stand
        a, w = math.radians(lean), math.radians(yaw)
        for side in (-1, 1):
            u, v = side * size * 0.3, size * 1.12
            x, y = u * math.cos(a) - v * math.sin(a), u * math.sin(a) + v * math.cos(a)
            tip = (foot[0] + x * math.cos(w), foot[1] + y, foot[2] - x * math.sin(w))
            if tip[1] + size < 31:
                pad(tip, lean * 0.35 - side * rng.uniform(16, 34), yaw + rng.uniform(-38, 38), size * rng.uniform(0.82, 0.92), depth - 1)

    pad((8, 0, 8), 4, 20, 9.4, 2)
    for phase in range(3):
        m = Model("ficodindia_%d" % phase, "ficodindia_pala")
        for k, (foot, lean, yaw, size) in enumerate(pads):
            r = (foot[0], foot[1], foot[2])
            # a rounded pad is two boxes, one wide and one high, turned on two axes: Blockbench keeps the three angles
            for wide, low, high in ((0.5, 0.2, 0.86), (0.34, 0.0, 1.16)):
                a, b = (r[0] - size * wide, r[1] + size * low, r[2] - 0.95 - (0.03 if wide < 0.4 else 0)), (r[0] + size * wide, r[1] + size * high, r[2] + 0.95 + (0.03 if wide < 0.4 else 0))
                e = {"name": "pala_%d" % k, "from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b], "faces": {}}
                for f in ("north", "south", "east", "west", "up", "down"):
                    w = 1.9 if f in ("east", "west") else 2 * size * wide
                    h = 1.9 if f in ("up", "down") else size * (high - low)
                    e["faces"][f] = {"uv": [0, 0, round(min(16, w), 2), round(min(16, h), 2)], "texture": m.paint("ficodindia_pala")}
                e["rotation"] = {"origin": [round(v, 3) for v in r], "x": 0, "y": round(yaw, 2), "z": round(lean, 2)}
                m.elements.append(e)
            if phase and k > 2:
                for j, u in enumerate((-0.24, 0.02, 0.26)):
                    s = 0.8 if phase == 2 else 0.7
                    c = (r[0] + size * u, r[1] + size * 1.1, r[2])
                    e = {"name": "frutto_%d_%d" % (k, j), "from": [round(c[0] - s, 3), round(c[1], 3), round(c[2] - s, 3)], "to": [round(c[0] + s, 3), round(c[1] + (2.6 if phase == 2 else 1.6), 3), round(c[2] + s, 3)],
                         "faces": {f: {"uv": [0, 0, 8, 16] if phase == 2 else [8, 0, 16, 16], "texture": m.paint("ficodindia_frutto")} for f in ("north", "south", "east", "west", "up")},
                         "rotation": {"origin": [round(v, 3) for v in r], "x": 0, "y": round(yaw, 2), "z": round(lean, 2)}}
                    m.elements.append(e)
        m.write()


def agave():
    m = Model("agave", "agave_foglia")
    for k in range(14):
        yaw, rise = k * 137.5, 18 + 5.0 * k
        long = 17 - 0.35 * k
        e = {"name": "foglia_%d" % k, "from": [8.5, 1.5, 5.2], "to": [round(8.5 + long, 3), 1.5, 10.8],
             "faces": {"up": {"uv": [0, 0, 16, 16], "texture": m.paint("agave_foglia")}, "down": {"uv": [0, 0, 16, 16], "texture": m.paint("agave_foglia")}},
             "rotation": {"origin": [8, 1.5, 8], "x": 0, "y": round(yaw % 360 - (360 if yaw % 360 > 180 else 0), 2), "z": round(min(82, rise), 2)}}
        m.elements.append(e)
    m.write()


def canes():
    m = Model("canna", "canna")
    for k, (a, z) in enumerate(((20, 8), (-70, 8), (65, 5), (-25, 11))):
        m.sheet(0, 0, 16, 32, z, "canna", ("y", a, (8, 0, 8)), name="canne_%d" % k)
    m.write()


def shrubs():
    """Rounded bushes: a wide low box and a narrower one over it, of leaves with their holes, turned a little one on the other."""
    for name, wide, low, high in (("lentisco", 7.6, 9, 14.5), ("timo_0", 6.2, 4, 6), ("timo_1", 6.2, 4, 6.5), ("euforbia_0", 6.8, 7, 10.5), ("euforbia_1", 6.8, 7, 10.5)):
        m = Model(name, name)
        full = [0, 0, 16, 16]
        m.box((8 - wide, 0, 8 - wide * 0.86), (8 + wide, low, 8 + wide * 0.86), name, uv=full, turn=("y", 14, (8, 0, 8)), name="chioma_bassa")
        m.box((8 - wide * 0.7, low * 0.3, 8 - wide * 0.74), (8 + wide * 0.7, high, 8 + wide * 0.74), name, "north south east west up", uv=full, turn=("y", -24, (8, 0, 8)), name="chioma_alta")
        m.write()


def panel():
    m = Model("pannello_solare", "pannello_solare")
    m.box((0, 13, 1), (16, 13.8, 17), "pannello_solare", "up down north south", [0, 0, 16, 16], ("x", 28, (8, 13, 9)), "pannello")
    m.box((7, 0, 3), (8.4, 17, 4.4), "gamba_zincata", "north south east west", name="gamba_nord")
    m.box((7, 0, 13), (8.4, 11, 14.4), "gamba_zincata", "north south east west", name="gamba_sud")
    m.write()


# ------------------------------------------------------------------ into the mod

NAMES = {
    "vite": ("Filare di vite", "Row of Vines", "Filaru di viti"),
    "alberello": ("Vite ad alberello", "Bush Vine", "Viti ad arvulicchiu"),
    "grano": ("Grano", "Wheat Field", "Furmentu"),
    "sulla": ("Sulla", "Sulla", "Sudda"),
    "melone": ("Melone giallo", "Yellow Melon", "Miluni giarnu"),
    "pomodoro": ("Pomodoro pizzutello", "Pizzutello Tomato", "Pumadoru pizzuteddu"),
    "pianta_ficodindia": ("Fico d'India", "Prickly Pear", "Ficurinnia"),
    "agave": ("Agave", "Agave", "Zabbara"),
    "lentisco": ("Lentisco", "Lentisk", "Stincu"),
    "timo": ("Timo", "Wild Thyme", "Satareḍḍa"),
    "euforbia": ("Euforbia", "Tree Spurge", "Camarruni"),
    "canna": ("Canneto", "Giant Reeds", "Cannitu"),
    "pannello_solare": ("Pannello solare a terra", "Ground Solar Panel", "Pannellu sulari"),
    "telo_serra": ("Telo di serra", "Greenhouse Sheet", "Telu di serra"),
    "mosaico_piscina": ("Mosaico da piscina", "Pool Mosaic", "Musaicu di piscina"),
    "perlato": ("Perlato di Sicilia", "Perlato di Sicilia Marble", "Pirlatu di Sicilia"),
    "terra_rossa": ("Terra rossa", "Red Earth", "Terra russa"),
    "terra_rossa_arata": ("Terra rossa arata", "Ploughed Red Earth", "Terra russa zappata"),
    "terra_bruna": ("Terra bruna", "Brown Earth", "Terra scura"),
    "terra_bruna_arata": ("Terra bruna arata", "Ploughed Brown Earth", "Terra scura zappata"),
    "muro_secco": ("Pietre a secco", "Dry Stones", "Petri a siccu"),
    "muretto_secco": ("Muretto a secco", "Dry-Stone Wall", "Muretta a siccu"),
    "muro_secco_lavico": ("Pietra lavica a secco", "Dry Lava Stones", "Petra lavica a siccu"),
    "muretto_secco_lavico": ("Muretto a secco di Pantelleria", "Pantelleria Dry-Stone Wall", "Muretta di Pantiḍḍarìa"),
}


def put(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, separators=(",", ":"))
        f.write("\n")


def ref(name):
    return MOD + "block/colture/" + name


def deliver():
    models = os.path.join(ASSETS, "models", "block", "colture")
    for name in sorted(os.path.splitext(f)[0] for f in os.listdir(os.path.join(ART, "export", "block", "colture"))):
        with open(os.path.join(ART, "export", "block", "colture", name + ".json"), encoding="utf-8") as f:
            m = json.load(f)
        put(os.path.join(models, name + ".json"), {"ambientocclusion": False, "textures": {k: v.replace("block/arredi/", "block/colture/") for k, v in m["textures"].items()},
                                                   "elements": [{k: v for k, v in e.items() if k != "name"} for e in m["elements"]]})

    def cube(name, **faces):
        put(os.path.join(models, name + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": ref(name)}} if not faces
            else {"parent": "minecraft:block/cube_bottom_top", "textures": {k: ref(v) for k, v in faces.items()}})

    def state(name, value):
        put(os.path.join(ASSETS, "blockstates", name + ".json"), value)

    def item(name, model=None):
        put(os.path.join(ASSETS, "items", name + ".json"), {"model": {"type": "minecraft:model", "model": ref(model or name)}})

    # the vines: the row goes along x, or turned along z; every fourth block has a post
    parts = []
    for axis, y in (("x", 0), ("z", 90)):
        turn = {"y": y} if y else {}
        for phase in range(PHASES):
            for black in ("false", "true"):
                parts.append({"when": {"axis": axis, "fase": str(phase), "nera": black}, "apply": {"model": ref("vite_%d%s" % (phase, "_nera" if phase == 2 and black == "true" else ""))} | turn})
        parts.append({"when": {"axis": axis, "palo": "true"}, "apply": {"model": ref("vite_palo")} | turn})
    state("vite", {"multipart": parts})
    item("vite", "vite_2")
    for name in ("alberello", "grano", "sulla", "melone", "pomodoro"):
        spin = [{}, {"y": 90}, {"y": 180}, {"y": 270}] if name in ("alberello", "melone", "pomodoro") else [{}, {"y": 90}]
        state(name, {"variants": {"fase=%d" % p: [{"model": ref("%s_%d" % (name, p))} | s for s in spin] for p in range(PHASES)}})
        item(name, name + "_2")
    state("pianta_ficodindia", {"variants": {"fase=%d" % p: [{"model": ref("ficodindia_%d" % min(p, 2))} | ({"y": y} if y else {}) for y in (0, 90, 180, 270)] for p in range(PHASES)}})
    item("pianta_ficodindia", "ficodindia_2")
    for name in ("timo", "euforbia"):
        # in flower from the end of the winter (the spurge) or in early summer (the thyme): the second phase of their year
        state(name, {"variants": {"fase=%d" % p: [{"model": ref("%s_%d" % (name, 1 if p == 1 else 0))} | ({"y": y} if y else {}) for y in (0, 90, 180, 270)] for p in range(PHASES)}})
        item(name, name + "_1")
    for name in ("agave", "canna", "lentisco"):
        state(name, {"variants": {"": [{"model": ref(name)} | ({"y": y} if y else {}) for y in (0, 90, 180, 270)]}})
        item(name)
    state("pannello_solare", {"variants": {"": {"model": ref("pannello_solare")}}})
    item("pannello_solare")
    for name in ("telo_serra", "mosaico_piscina", "perlato", "terra_rossa", "terra_bruna", "muro_secco", "muro_secco_lavico"):
        cube(name)
        state(name, {"variants": {"": {"model": ref(name)}}})
        item(name)
    for name in ("terra_rossa", "terra_bruna"):
        cube(name + "_arata", top=name + "_arata", side=name, bottom=name)
        state(name + "_arata", {"variants": {"axis=x": {"model": ref(name + "_arata")}, "axis=z": {"model": ref(name + "_arata"), "y": 90}}})
        item(name + "_arata")
    for name, stone in (("muretto_secco", "muro_secco"), ("muretto_secco_lavico", "muro_secco_lavico")):
        for part in ("post", "side", "side_tall"):
            put(os.path.join(models, "%s_%s.json" % (name, part)), {"parent": "minecraft:block/template_wall_" + part, "textures": {"wall": ref(stone)}})
        put(os.path.join(models, name + "_oggetto.json"), {"parent": "minecraft:block/wall_inventory", "textures": {"wall": ref(stone)}})
        wall = [{"when": {"up": "true"}, "apply": {"model": ref(name + "_post")}}]
        for side, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            for high, part in (("low", "side"), ("tall", "side_tall")):
                wall.append({"when": {side: high}, "apply": {"model": ref(name + "_" + part), "uvlock": True} | ({"y": y} if y else {})})
        state(name, {"multipart": wall})
        item(name, name + "_oggetto")
    data = os.path.join(WORLD, "resources", "data")
    solid = ["pannello_solare", "telo_serra", "mosaico_piscina", "perlato", "terra_rossa", "terra_rossa_arata", "terra_bruna", "terra_bruna_arata", "muro_secco", "muretto_secco", "muro_secco_lavico",
             "muretto_secco_lavico"]
    for name in solid:
        put(os.path.join(data, "trapani_mafia", "loot_table", "blocks", name + ".json"), {"type": "minecraft:block", "pools": [
            {"condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": MOD + name}], "rolls": 1}], "random_sequence": MOD + "blocks/" + name})
    # the tags of the building materials (tools/gen_materiali_files.py) are added to, never written over
    for tag, names in (("walls", ["muretto_secco", "muretto_secco_lavico"]), ("mineable/pickaxe", [n for n in solid if not n.startswith(("terra", "telo"))]), ("mineable/shovel", [n for n in solid if n.startswith("terra")]),
                       ("dirt", [n for n in solid if n.startswith("terra")])):
        path = os.path.join(data, "minecraft", "tags", "block", tag + ".json")
        old = {"replace": False, "values": []}
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                old = json.load(f)
        old["values"] = sorted(set(old["values"]) | {MOD + n for n in names})
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(old, f, indent=2, ensure_ascii=False)
            f.write("\n")
    for k, lang in enumerate(("it_it", "en_us", "scn_it")):
        path = os.path.join(WORLD, "lang", lang + ".json")
        with open(path, encoding="utf-8") as f:
            text = f.read().rstrip()
        known, body = json.loads(text), text[:-1].rstrip()
        for name, names in NAMES.items():
            if "block.trapani_mafia." + name not in known:
                body += ',\n\t"block.trapani_mafia.%s": %s' % (name, json.dumps(names[k], ensure_ascii=False))
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(body + "\n}\n")
    print("in the mod:", len(NAMES), "blocks")


if __name__ == "__main__":
    if sys.argv[1:] == ["consegna"]:
        deliver()
    elif not sys.argv[1:]:
        textures()
        vines()
        field_plants()
        prickly_pear()
        agave()
        canes()
        shrubs()
        panel()
    else:
        raise SystemExit(__doc__)
