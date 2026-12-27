"""
The tailor of the citizens: what a face, a head of hair and a wardrobe are made of, drawn as layers that are put one over the other on the
body of the citizen (tools/gen_cittadino.py has its shape). Used by tools/gen_aspetti.py, which draws all the layers, and by whoever
needs a dressed figure (tools/gen_capi_provincia.py).

A layer is a picture of 128 x 64 pixels on the layout of the body: on the left the player's, on the right what the citizens have more than
the player (nose, ears, bun, skirt, backpack...). A pixel with full alpha has its own colour; the others take the colour of a material, and
the alpha says which one, while the grey says how light it is (128 is the colour as it is). The game dyes them in the same way
(it.trapanimafia.residents.model.Tinta), so a few dozen layers make thousands of people.
"""
import os
import random
import zlib

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
W, H = 128, 64
# the materials, by the alpha that stands for them
SKIN, HAIR, A, B, EYES, LIPS, SHOE, JACKET = 254, 253, 252, 251, 250, 249, 248, 247
# not a colour but something done to what is underneath: made lighter or darker, or mixed with the colour of the hair
SHADE, STUBBLE = 246, 245
MATERIALS = {"skin": SKIN, "hair": HAIR, "a": A, "b": B, "eyes": EYES, "lips": LIPS, "shoe": SHOE, "jacket": JACKET}

# the parts of the body on the sheet: (u, v), (w, h, d); the outer layer of the player, then what is ours
PARTS = {
    "head": ((0, 0), (8, 8, 8)), "hat": ((32, 0), (8, 8, 8)), "body": ((16, 16), (8, 12, 4)), "jacket": ((16, 32), (8, 12, 4)),
    "right_arm": ((40, 16), (4, 12, 4)), "right_sleeve": ((40, 32), (4, 12, 4)), "left_arm": ((32, 48), (4, 12, 4)), "left_sleeve": ((48, 48), (4, 12, 4)),
    "right_leg": ((0, 16), (4, 12, 4)), "right_pants": ((0, 32), (4, 12, 4)), "left_leg": ((16, 48), (4, 12, 4)), "left_pants": ((0, 48), (4, 12, 4)),
    "gonna": ((64, 0), (8, 11, 2)), "zaino": ((84, 0), (6, 8, 3)), "chioma": ((102, 0), (8, 6, 1)), "cotonatura": ((64, 13), (9, 3, 9)), "sciarpa": ((64, 25), (8, 2, 4)),
    "cappuccio": ((88, 25), (7, 3, 2)), "borsa": ((64, 31), (2, 4, 5)), "fondina": ((64, 40), (2, 6, 3)), "coda": ((78, 31), (2, 7, 2)), "crocchia": ((86, 31), (3, 3, 2)), "naso_grande": ((96, 31), (2, 3, 2)),
    "naso_lungo": ((104, 31), (1, 3, 2)), "naso": ((110, 31), (2, 2, 1)), "orecchio": ((116, 31), (1, 3, 2)), "treccia": ((100, 13), (2, 7, 2)),
}
LIMBS = {"right_arm": "left_arm", "right_sleeve": "left_sleeve", "right_leg": "left_leg", "right_pants": "left_pants"}


def hexc(h):
    h = h.lstrip("#")
    return tuple(int(h[k:k + 2], 16) for k in (0, 2, 4))


class Layer:
    """One layer, painted part by part; the same name always comes out the same."""

    def __init__(self, name):
        self.name, self.img = name, Image.new("RGBA", (W, H), (0, 0, 0, 0))
        self.rng = random.Random(zlib.crc32(name.encode()))

    def put(self, x, y, c, grain):
        if c is None:
            return
        f = 1 + self.rng.uniform(-grain, grain)
        if len(c) == 2:  # (material, how light)
            v = max(0, min(255, round(128 * c[1] * f)))
            self.img.putpixel((x, y), (v, v, v, c[0]))
        else:
            self.img.putpixel((x, y), tuple(max(0, min(255, round(v * f))) for v in c[:3]) + (255,))

    def part(self, name, paint, grain=0.025):
        """
        paint(side, i, j, w, h) gives (material, light), a colour (r, g, b) or None. Of "front" and "back" i = 0 is the body's right, of
        "right" and "left" it is behind, of "up" and "down" it is the right and the last j the front.
        """
        (u, v), (w, h, d) = PARTS[name]
        for side, x, y, sw, sh in (("up", u + d, v, w, d), ("down", u + d + w, v, w, d), ("right", u, v + d, d, h), ("front", u + d, v + d, w, h), ("left", u + d + w, v + d, d, h),
                                   ("back", u + 2 * d + w, v + d, w, h)):
            for j in range(sh):
                for i in range(sw):
                    self.put(x + i, y + j, paint(side, sw - 1 - i if side in ("left", "back") else i, j, sw, sh), grain)
        return self

    def both(self, name, paint, grain=0.025):
        """A limb and the other one, its mirror: "right" is the side that looks outwards, i = 0 of "front" and "back" the outer edge."""
        self.part(name, paint, grain)
        swap = {"right": "left", "left": "right"}
        return self.part(LIMBS[name], lambda side, i, j, w, h: paint(swap.get(side, side), i if side in swap else w - 1 - i, j, w, h), grain)

    def rows(self, name, side, x, y, rows, colours):
        """A picture made of letters on a side of a part, its upper left corner at (x, y) as whoever looks at it sees it."""
        (u, v), (w, h, d) = PARTS[name]
        ox, oy = {"right": (u, v + d), "front": (u + d, v + d), "left": (u + d + w, v + d), "back": (u + 2 * d + w, v + d), "up": (u + d, v), "down": (u + d + w, v)}[side]
        for j, row in enumerate(rows):
            for i, letter in enumerate(row):
                if letter in colours:
                    self.put(ox + x + i, oy + y + j, colours[letter], 0.012)
        return self


def dye(layers, colours):
    """
    The layers one over the other, dyed: colours is {"skin": (r, g, b), ...}; a layer is a picture, or (a picture, its own cloths a and b).
    The same sums as the game's.
    """
    common = {MATERIALS[k]: (hexc(v) if isinstance(v, str) else v) for k, v in colours.items()}
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    to = out.load()
    for layer in layers:
        palette = common
        if isinstance(layer, tuple):
            layer, a, b = layer
            a, b = (hexc(c) if isinstance(c, str) else c for c in (a, b))
            palette = {**common, A: a, SHOE: a, JACKET: a, B: b}
        of = layer.load()
        for y in range(H):
            for x in range(W):
                r, g, b, a = of[x, y]
                if a == 0:
                    continue
                if a == 255:
                    to[x, y] = (r, g, b, 255)
                elif a == SHADE or a == STUBBLE:
                    below = to[x, y]
                    if below[3]:
                        if a == SHADE:
                            to[x, y] = tuple(min(255, v * r // 128) for v in below[:3]) + (255,)
                        else:
                            to[x, y] = tuple((v * (255 - r) + m * r) // 255 for v, m in zip(below[:3], palette[HAIR])) + (255,)
                elif a in palette:
                    to[x, y] = tuple(min(255, m * r // 128) for m in palette[a]) + (255,)
    return out


# ---------------------------------------------------------------- the light on skin, cloth and hair

SIDES = {"front": 1.0, "back": 0.95, "right": 0.92, "left": 0.92, "up": 1.05, "down": 0.78}


def skin(side, i, j, w, h):
    f = SIDES[side]
    if side in ("front", "back") and i in (0, w - 1):
        f *= 0.97
    return SKIN, f


def cloth(material, seed=0, deep=1.0):
    """Cloth as it falls: lighter on top, a fold here and there."""
    def paint(side, i, j, w, h):
        f = SIDES[side]
        if side in ("front", "back"):
            f *= 0.955 if i in (0, w - 1) else 1.0
            k = (5 * i + 3 * j + seed) % 19
            f *= 0.93 if k == 0 else 0.965 if k in (3, 8) else 1.03 if k == 11 else 1.0
        elif side in ("right", "left") and (3 * i + 2 * j + seed) % 13 == 0:
            f *= 0.94
        if side not in ("up", "down"):
            f *= 1.02 - 0.05 * j / h
        return material, f * deep
    return paint


def over(*paints):
    """The last of some painters that paints something."""
    def paint(side, i, j, w, h):
        for p in reversed(paints):
            c = p(side, i, j, w, h)
            if c is not None:
                return c
        return None
    return paint


def where(test, paint):
    """A painter only where the test says."""
    return lambda side, i, j, w, h: paint(side, i, j, w, h) if test(side, i, j, w, h) else None


def flat(c):
    """One colour, or one material, with the light of each side."""
    if len(c) == 2:
        return lambda side, i, j, w, h: (c[0], c[1] * SIDES[side])
    return lambda side, i, j, w, h: tuple(v * SIDES[side] for v in c)


def strands(seed=0, light=1.0, wave=0):
    """Hair: locks side by side, a band of light across them."""
    def paint(side, i, j, w, h):
        k = (i * 7 + seed + (j // 2 * 3 if wave else 0)) % 5
        f = (0.88, 1.04, 0.96, 1.1, 0.92)[k]
        if side == "up":
            f *= 1.06 if (i + j) % 3 else 0.97
        elif j in (1, 2):
            f *= 1.1
        elif wave and (j + i // 2) % 3 == 0:
            f *= 0.86
        return HAIR, f * light * {"down": 0.75}.get(side, 1.0)
    return paint


WALLS = ("right", "front", "left", "back")


# ---------------------------------------------------------------- the body and the faces

def corpo():
    l = Layer("corpo")
    l.part("head", lambda side, i, j, w, h: (SKIN, SIDES[side] * (0.95 if side == "front" and (i in (0, 7) or j == 7) else 1.0)), 0.015)
    l.part("body", skin, 0.015)

    def arm(side, i, j, w, h):
        if side == "down":
            return SKIN, 0.86
        if j >= 10 and side in ("front", "back") and i in (1, 3) and j == 11:
            return SKIN, 0.84  # the fingers
        return SKIN, SIDES[side] * (0.97 if j == 9 else 1.0)
    l.both("right_arm", arm, 0.015)
    l.both("right_leg", lambda side, i, j, w, h: (SKIN, SIDES[side] * (0.93 if side == "front" and j == 5 and i in (1, 2) else 1.0)), 0.015)
    for part in ("naso", "naso_grande", "naso_lungo"):
        l.part(part, lambda side, i, j, w, h: (SKIN, {"front": 1.03, "down": 0.8, "up": 1.05}.get(side, 0.93) * (0.93 if side == "front" and j == h - 1 else 1)), 0.01)
    l.part("orecchio", lambda side, i, j, w, h: (SKIN, 0.82 if side in ("right", "left") and (i, j) == (0, 1) else 0.95), 0.01)
    return l


# eyes, brows, mouth: what each letter is
EYE = {"w": (246, 244, 238), "p": (EYES, 1.0), "P": (EYES, 0.6), "b": (HAIR, 0.82), "B": (HAIR, 0.6), "l": (44, 32, 28), "d": (SKIN, 0.87), "D": (SKIN, 0.78), "h": (SKIN, 1.07), "m": (LIPS, 0.95), "M": (LIPS, 0.72),
       "r": (SKIN, 0.93), "t": (250, 248, 240), "n": (SKIN, 0.83), "v": (96, 130, 140), "c": (214, 132, 112), "f": (SKIN, 0.8)}
# rows 2 to 7 of the face, eight pixels wide, a point where the skin stays as it is: (name, for whom, picture)
FACES = (
    ("viso_1", "m", ("........", ".bb..bb.", ".wp..pw.", "...dd...", "..MMMM..", "........")),
    ("viso_2", "m", (".b....b.", ".bb..bb.", ".wp..pw.", "..d..d..", "..dMMd..", "...dd...")),
    ("viso_3", "m", ("........", "bbb..bbb", ".wp..pw.", ".d.dd.d.", "...MM...", "...dd...")),
    ("viso_4", "m", ("........", ".bbb.bb.", ".pw..wp.", "...nn...", "..MMM...", "........")),
    ("viso_5", "m", (".bb..bb.", "........", ".wp..pw.", "...dd...", "..MttM..", "...MM...")),
    ("viso_6", "m", ("........", ".BB..BB.", ".Dp..pD.", "...nn...", ".dMMMMd.", "........")),
    ("viso_7", "m", (".bb.....", ".....bb.", ".wp..pw.", "..d.dd..", "..MMMM..", "..d..d..")),
    ("viso_8", "m", ("........", "bb....bb", ".wp..pw.", "dd.dd.dd", "..MMMM..", "...dd...")),
    ("viso_9", "f", ("........", ".bb..bb.", ".ll..ll.", ".wp..pw.", "..mmmm..", "...MM...")),
    ("viso_10", "f", (".bb..bb.", "........", ".ll..ll.", ".pw..wp.", "c..dd..c", "...mm...")),
    ("viso_11", "f", ("........", ".bbb.bbb", ".wp..pw.", "...dd...", "..mmmm..", "...mm...")),
    ("viso_12", "f", (".b....b.", "..b..b..", ".lp..pl.", "...dd...", "..mttm..", "...mm...")),
    ("viso_13", "f", ("........", ".bb..bb.", ".vv..vv.", ".wp..pw.", "...mm...", "..MMMM..")),
    ("viso_14", "f", (".bb..bb.", ".ll..ll.", ".wp..pw.", "c.....c.", "...mmm..", "........")),
    ("viso_15", "f", ("........", "bb....bb", "lwp..pwl", "...dd...", "..mmmm..", "........")),
    ("viso_16", "f", ("........", ".bb..bb.", ".wp..pw.", "c.f..f.c", "...mm...", "...dd...")),
    # the children: no brows to speak of, big eyes
    ("viso_17", "c", ("........", "........", ".wP..Pw.", ".wp..pw.", "c......c", "...MM...")),
    ("viso_18", "c", ("........", "..b..b..", ".pP..Pp.", "c......c", "..MttM..", "........")),
    ("viso_19", "c", ("........", ".b....b.", ".wP..Pw.", "cf.dd.fc", "...MM...", "........")),
    ("viso_20", "c", ("........", "........", ".lP..Pl.", "c......c", "...MM...", "..d..d..")),
)


def faces():
    out = []
    for name, _, rows in FACES:
        out.append(Layer(name).rows("head", "front", 0, 2, rows, EYE))
    return out


def marks():
    """What the years leave: the lines by the mouth, the crow's feet, the brow."""
    grown, old = Layer("rughe_1"), Layer("rughe_2")
    grown.rows("head", "front", 0, 1, ["........", "........", "........", "........", "s......s", ".s....s."], {"s": (SHADE, 0.93)})
    old.rows("head", "front", 0, 1, ["..ssss..", "........", "........", "ss....ss", "S......S", ".S....S.", "..s..s.."], {"s": (SHADE, 0.93), "S": (SHADE, 0.86)})
    for side in ("right", "left"):
        old.rows("head", side, 6 if side == "right" else 0, 4, ["ss", ".s" if side == "right" else "s."], {"s": (SHADE, 0.92)})
    freckles = Layer("lentiggini").rows("head", "front", 0, 5, [".s.ss.s.", "s.s..s.s"], {"s": (SHADE, 0.88)})
    return [grown, old, freckles]


def beards():
    hair, dark = (HAIR, 0.95), (HAIR, 0.75)
    out = []
    shadow = Layer("barba_ombra")
    shadow.part("head", lambda side, i, j, w, h: (STUBBLE, 0.62) if side == "front" and (j == 7 or j >= 5 and i in (0, 7) or j == 6 and i in (1, 6)) or side in ("right", "left") and j >= 5 and i >= 5 else None, 0.1)
    out.append(shadow.rows("head", "front", 2, 5, ["s..s"], {"s": (STUBBLE, 0.5)}))
    out.append(Layer("barba_baffi").rows("head", "front", 1, 5, [".hhhh.", "......"], {"h": hair}))
    out.append(Layer("barba_baffoni").rows("head", "front", 1, 5, ["hhhhhh", "h....h"], {"h": hair}))
    out.append(Layer("barba_baffetti").rows("head", "front", 2, 5, ["h..h"], {"h": dark}))

    def full(side, i, j, w, h):
        if side == "front":
            return hair if j == 7 or j >= 5 and i in (0, 7) or j == 6 and i in (0, 1, 6, 7) or j == 5 and i in (2, 5) else None
        return hair if side in ("right", "left") and i >= 5 and j >= 4 or side == "down" and j > 3 else None
    whole = Layer("barba_piena").part("head", full)
    out.append(whole.part("hat", lambda side, i, j, w, h: (HAIR, 0.9) if side == "front" and j == 7 and 0 < i < 7 or side in ("right", "left") and i >= 6 and j >= 6 else None))
    out.append(Layer("barba_pizzetto").rows("head", "front", 2, 5, ["h..h", "h..h", "hhhh"], {"h": hair}))

    def whiskers(side, i, j, w, h):
        return hair if side in ("right", "left") and i in (4, 5) and 2 <= j <= 6 else None
    out.append(Layer("barba_basette").part("head", whiskers))
    return out


# ---------------------------------------------------------------- the hair: (name, for whom, the parts of its own it needs)

def scalp(front, sides, back, fringe=None, seed=0, light=1.0, wave=0, ear=True):
    """The hair on the head itself: how many rows it comes down in front, at the sides and behind; fringe gives the rows of each column."""
    hair = strands(seed, light, wave)

    def paint(side, i, j, w, h):
        if side == "up":
            return hair(side, i, j, w, h)
        if side == "front":
            return hair(side, i, j, w, h) if j < (fringe[i] if fringe else front) else None
        if side in ("right", "left"):
            if ear and 3 <= i <= 4 and 3 <= j <= 5 and sides < 7:
                return None
            return hair(side, i, j, w, h) if j < sides - (1 if i == 7 and sides > 2 else 0) else None
        return hair(side, i, j, w, h) if side == "back" and j < back else None
    return paint


def volume(up=True, front=0, sides=0, back=0, fringe=None, seed=0, light=1.03, wave=0, gaps=0):
    """The hair of the outer layer, that stands out from the head."""
    hair = strands(seed + 2, light, wave)

    def paint(side, i, j, w, h):
        if gaps and (i * 5 + j * 3 + seed) % gaps == 0:
            return None
        if side == "up":
            return hair(side, i, j, w, h) if up else None
        depth = {"front": fringe[i] if fringe else front, "right": sides, "left": sides, "back": back}.get(side, 0)
        if side in ("right", "left") and sides < 7 and i >= 5 and j > 2:
            return None
        return hair(side, i, j, w, h) if j < depth else None
    return paint


def hairs():
    out = []

    def add(name, whom, base, outer=None, parts=(), extra=None):
        l = Layer("capelli_" + name).part("head", base)
        if outer:
            l.part("hat", outer)
        for part in parts:
            l.part(part, strands(len(name), 0.98, 1 if "mossi" in name or "ricci" in name else 0))
        if extra:
            extra(l)
        out.append((l, whom, parts))
    add("corti", "m", scalp(1, 3, 4, (1, 1, 1, 1, 1, 1, 1, 1), 1), volume(True, 0, 0, 1, seed=1, gaps=7))
    add("riga", "m", scalp(1, 3, 5, (2, 2, 1, 1, 1, 1, 0, 1), 3), volume(True, 1, 1, 2, (1, 1, 1, 1, 1, 0, 0, 1), 3))
    add("indietro", "m", scalp(0, 4, 6, (1, 0, 0, 0, 0, 0, 0, 1), 5, 0.95), volume(True, 0, 1, 4, seed=5))
    add("ricci_corti", "m", scalp(1, 4, 5, (2, 1, 2, 1, 2, 1, 2, 2), 2, 1.0, 1), volume(True, 1, 3, 4, (1, 2, 1, 1, 2, 1, 1, 1), 2, 1.05, 1, 5))
    add("rasati", "m", lambda side, i, j, w, h: (STUBBLE, 1.35) if side == "up" or side != "down" and j < {"front": 1, "right": 3, "left": 3, "back": 4}[side] else None)

    def receding(side, i, j, w, h):
        if side == "up" and j >= 5 and (i <= 2 or i >= 5):
            return None
        return scalp(0, 3, 5, (1, 0, 0, 1, 1, 0, 0, 1), 4, 0.97)(side, i, j, w, h)
    add("stempiato", "m", receding)
    add("corona", "m", lambda side, i, j, w, h: None if side in ("up", "front") else scalp(0, 5, 6, None, 6)(side, i, j, w, h) if 1 < j else None, lambda side, i, j, w, h: (HAIR, 0.95) if side in ("right", "left") and i < 5 and 2 < j < 5 or side == "back" and 2 < j < 6 else None)
    add("riporto", "m", lambda side, i, j, w, h: ((HAIR, 0.95) if j % 2 == 0 else None) if side == "up" else None if side == "front" else scalp(0, 5, 6, None, 6)(side, i, j, w, h) if 1 < j or side != "back" else None)
    add("medi", "m", scalp(2, 6, 7, (3, 2, 2, 1, 2, 2, 3, 3), 7, 1.0, 1, False), volume(True, 1, 5, 6, (2, 1, 2, 1, 1, 2, 1, 2), 7, 1.04, 1))
    add("ciuffo", "m", scalp(1, 2, 3, (1, 2, 2, 2, 1, 1, 1, 1), 8), lambda side, i, j, w, h: strands(8, 1.08)(side, i, j, w, h) if side == "up" and j >= 2 or side == "front" and j < (2, 2, 1, 1, 1, 1, 0, 0)[i] else None)
    add("afro", "mf", scalp(1, 6, 7, None, 9, 0.95, 1, False), volume(True, 2, 6, 7, (3, 1, 1, 1, 1, 1, 1, 3), 9, 1.0, 1))
    add("lunghi", "f", scalp(1, 8, 8, (3, 1, 1, 0, 0, 1, 1, 3), 1, 1.0, 0, False), volume(True, 0, 8, 8, (7, 1, 0, 0, 0, 0, 1, 7), 1), ("chioma",))
    add("lunghi_mossi", "f", scalp(1, 8, 8, (3, 2, 1, 0, 1, 1, 2, 3), 4, 1.0, 1, False), volume(True, 0, 8, 8, (8, 2, 1, 0, 0, 1, 1, 8), 4, 1.04, 1), ("chioma",))
    add("frangia", "f", scalp(2, 8, 8, (3, 2, 2, 2, 2, 2, 2, 3), 6, 0.97, 0, False), volume(True, 2, 8, 8, (6, 2, 2, 1, 2, 2, 2, 6), 6), ("chioma",))
    add("caschetto", "f", scalp(2, 7, 7, (3, 2, 1, 1, 1, 2, 2, 3), 2, 1.0, 0, False), volume(True, 1, 7, 7, (6, 2, 1, 1, 1, 1, 2, 6), 2))
    add("crocchia", "f", scalp(1, 4, 7, (2, 1, 1, 0, 0, 1, 1, 2), 3), volume(False, 0, 0, 0, seed=3), ("crocchia",))
    add("coda", "f", scalp(1, 4, 7, (2, 1, 0, 0, 1, 1, 1, 2), 5), volume(False, 0, 1, 2, seed=5), ("coda",))
    add("ricci_lunghi", "f", scalp(2, 8, 8, (4, 2, 1, 2, 1, 2, 2, 4), 8, 0.96, 1, False), volume(True, 2, 8, 8, (8, 2, 1, 1, 2, 1, 2, 8), 8, 1.06, 1, 11), ("chioma", "cotonatura"))
    add("maschietta", "f", scalp(1, 4, 5, (3, 3, 2, 2, 1, 1, 1, 2), 9), volume(True, 1, 2, 3, (2, 2, 1, 1, 0, 0, 0, 1), 9))
    add("trecce", "f", scalp(1, 6, 7, (2, 1, 1, 0, 0, 1, 1, 2), 7, 1.0, 0, False), volume(False, 0, 2, 3, seed=7), ("treccia",))
    add("cotonati", "f", scalp(2, 6, 7, (3, 2, 1, 1, 1, 1, 2, 3), 3, 1.0, 1, False), volume(True, 1, 6, 7, (3, 1, 1, 1, 1, 1, 1, 3), 3, 1.05, 1), ("cotonatura",))

    def scarf(l):  # the headscarf of the old ladies, with its knot under the chin
        l.part("hat", over(where(lambda side, i, j, w, h: side in ("up", "back") or side == "front" and (j < 1 or i in (0, 7)) or side in ("right", "left"), cloth(B, 3)),
                           where(lambda side, i, j, w, h: side in ("up", "back", "right", "left") and (2 * i + 3 * j) % 7 == 0, flat((B, 1.3)))))
        l.rows("hat", "front", 2, 7, ["bbbb"], {"b": (B, 0.8)})
    add("foulard", "f", scalp(1, 2, 2, (2, 1, 1, 1, 1, 1, 1, 2), 2), None, (), scarf)
    return out


# ---------------------------------------------------------------- the wardrobe

def sleeves(layer, paint, length, part="right_arm", hand=True):
    """The arms down to the row length (12 is the whole arm); the hand stays out."""
    end = min(length, 10) if hand else length
    layer.both(part, lambda side, i, j, w, h: paint(side, i, j, w, h) if side == "up" or side != "down" and j < end else None)


def collar(layer, c, part="body"):
    layer.rows(part, "front", 2, 0, ["cssc", " cc "], {"c": c, "s": (SKIN, 0.95)})
    layer.part(part, lambda side, i, j, w, h: c if side == "back" and j == 0 and 1 < i < 6 else None)


def buttons(layer, c, part="body", column=4, first=2, step=3):
    for j in range(first, 11, step):
        layer.rows(part, "front", column, j, ["o"], {"o": c})


class Dress:
    """A garment: its layer, who wears it, in which weather, how often, what parts of the body of its own it needs."""

    def __init__(self, kind, name, sex="mf", ages="tyae", weather="hmc", weight=10, parts=(), alone=False):
        self.layer = Layer(kind + "_" + name)
        self.kind, self.name, self.sex, self.ages, self.weather, self.weight, self.parts, self.alone = kind, kind + "_" + name, sex, ages, weather, weight, parts, alone


WHITE_BUTTON, DARK_BUTTON = (236, 234, 226), (58, 52, 50)


def tops():
    out = []

    def top(name, sleeve, base=None, **about):
        g = Dress("sopra", name, **about)
        paint = base or cloth(A, len(name))
        g.layer.part("body", paint)
        if sleeve:
            sleeves(g.layer, paint, sleeve)
        out.append(g)
        return g.layer
    l = top("maglietta", 5, ages="ctya", weather="hm", weight=16)
    l.rows("body", "front", 2, 0, ["sccs"], {"c": (SKIN, 0.95), "s": (A, 0.85)})
    striped = lambda side, i, j, w, h: (B, SIDES[side]) if side not in ("up", "down") and j % 3 == 1 else cloth(A, 2)(side, i, j, w, h)  # noqa: E731
    top("righe", 5, striped, ages="cty", weather="hm", weight=9)
    l = top("stampa", 5, ages="cty", weather="hm", weight=10)
    l.rows("body", "front", 2, 2, [".bb.", "bbbb", "bBBb", ".bb."], {"b": (B, 1.0), "B": (B, 0.75)})
    l = top("polo", 5, sex="m", ages="tyae", weather="hm", weight=12)
    collar(l, (B, 1.0))
    l.rows("body", "front", 4, 1, ["o", " ", "o"], {"o": WHITE_BUTTON})
    l = top("camicia", 12, ages="yae", weather="mc", weight=16)
    collar(l, (A, 1.14))
    l.part("body", where(lambda side, i, j, w, h: side == "front" and i == 4, flat((A, 0.88))))
    buttons(l, WHITE_BUTTON)
    l.both("right_arm", where(lambda side, i, j, w, h: side not in ("up", "down") and j == 9, flat((A, 0.86))))
    l = top("camicia_corta", 5, sex="m", ages="yae", weather="h", weight=14)
    collar(l, (A, 1.14))
    buttons(l, WHITE_BUTTON)
    l.rows("body", "front", 5, 3, ["pp", "qq"], {"p": (A, 0.84), "q": (A, 0.93)})

    def checks(side, i, j, w, h):
        c = cloth(A, 4)(side, i, j, w, h)
        a, b = i % 3 == 0, j % 3 == 0
        return (B, 0.8 * SIDES[side]) if a and b else (B, SIDES[side]) if a or b else c
    l = top("quadri", 12, checks, sex="m", ages="yae", weather="mc", weight=10)
    collar(l, (A, 1.1))
    buttons(l, WHITE_BUTTON)
    thin = lambda side, i, j, w, h: (B, SIDES[side]) if side in WALLS and i % 2 == 0 else cloth(A, 6)(side, i, j, w, h)  # noqa: E731
    l = top("camicia_righe", 12, thin, sex="m", ages="yae", weather="m", weight=8)
    collar(l, (A, 1.12))
    buttons(l, WHITE_BUTTON)
    ribbed = over(cloth(A, 8), where(lambda side, i, j, w, h: side in WALLS and j >= h - 2, lambda side, i, j, w, h: (A, SIDES[side] * (0.8 if i % 2 else 0.95))))
    l = top("maglione", 12, ribbed, ages="ctyae", weather="mc", weight=12)
    l.rows("body", "front", 2, 0, ["rrrr"], {"r": (A, 0.8)})
    l = top("maglione_v", 12, ribbed, sex="m", ages="ae", weather="mc", weight=10)
    l.rows("body", "front", 2, 0, ["bccb", " bb ", " bb "], {"b": (B, 1.05), "c": (SKIN, 0.95)})
    l = top("dolcevita", 12, ribbed, ages="yae", weather="c", weight=6)
    l.rows("body", "front", 2, 0, ["rrrr"], {"r": (A, 0.9)})
    l.part("head", where(lambda side, i, j, w, h: side in WALLS and j == 7, flat((A, 0.95))))
    l = top("felpa", 12, ribbed, ages="cty", weather="mc", weight=16, parts=("cappuccio",))
    l.rows("body", "front", 1, 0, [" kssk ", " k  k ", "      ", "      ", "      ", "      ", "qqqqqq", "q    q", "q    q"], {"k": (238, 236, 228), "s": (A, 0.7), "q": (A, 0.84)})
    l.part("cappuccio", cloth(A, 5, 0.95))
    l = top("felpa_zip", 12, ribbed, ages="tya", weather="m", weight=10, parts=("cappuccio",))
    l.part("body", where(lambda side, i, j, w, h: side == "front" and i == 4, flat((208, 206, 200))))
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and 3 <= j <= 4, flat((B, 1.0))))
    l.part("cappuccio", cloth(B, 5, 0.95))
    tank = lambda side, i, j, w, h: None if side in ("front", "back") and j < 3 and (i in (0, 1, 6, 7) or side == "front" and j == 0) or side in ("right", "left") and j < 4 or side == "up" else cloth(A, 3)(side, i, j, w, h)  # noqa: E731
    top("canottiera", 0, tank, ages="tyae", weather="h", weight=4)
    l = top("granata", 5, lambda side, i, j, w, h: tuple(v * cloth(A, 7)(side, i, j, w, h)[1] for v in (128, 24, 44)), sex="m", ages="cty", weather="hm", weight=4)
    l.rows("body", "front", 2, 0, ["wssw"], {"w": (240, 238, 232), "s": (SKIN, 0.95)})
    l.rows("body", "back", 3, 4, ["ww", " w", "w ", "ww"], {"w": (240, 238, 232)})
    l = top("gilet", 12, None, sex="m", ages="ae", weather="m", weight=7)
    collar(l, (A, 1.15))
    l.part("body", where(lambda side, i, j, w, h: side != "up" and (side != "front" or j > 2 or i in (0, 1, 6, 7)), cloth(B, 2)))
    buttons(l, DARK_BUTTON, first=4, step=2)
    # ---- for her
    l = top("camicetta", 12, sex="f", ages="yae", weather="mc", weight=12)
    l.rows("body", "front", 2, 0, ["cssc", " cc ", " ff ", " ff "], {"c": (A, 1.15), "s": (SKIN, 0.96), "f": (A, 0.86)})

    def flowers(side, i, j, w, h):
        k = (5 * i + 7 * j + {"right": 3, "left": 5, "back": 2}.get(side, 0)) % 11
        return (B, 1.1 * SIDES[side]) if k == 0 else (96, 138, 72) if k == 3 else cloth(A, 5)(side, i, j, w, h)
    l = top("fiori", 5, flowers, sex="f", ages="yae", weather="hm", weight=10)
    l.rows("body", "front", 2, 0, ["ssss", " ss "], {"s": (SKIN, 0.96)})
    l = top("dolce_scollo", 8, sex="f", ages="tya", weather="m", weight=10)
    l.rows("body", "front", 1, 0, ["ssssss", " ssss "], {"s": (SKIN, 0.97)})
    l = top("top", 0, lambda side, i, j, w, h: None if side == "up" or j < 2 and not (side in ("front", "back") and i in (1, 6)) else cloth(A, 4)(side, i, j, w, h), sex="f", ages="ty", weather="h", weight=9)
    # dresses: one piece, with a skirt of their own
    for name, paint, sleeve, weather, weight in (("abito", None, 5, "hm", 9), ("abito_fiori", flowers, 5, "hm", 9), ("abito_pois", lambda side, i, j, w, h: (B, SIDES[side]) if side in WALLS and i % 3 == 1 and (j + i // 3) % 3 == 1 else cloth(A, 1)(side, i, j, w, h), 0, "h", 7),
                                                 ("abito_lana", None, 12, "c", 8)):
        g = Dress("sopra", name, "f", "cyae" if name != "abito_lana" else "ae", weather, weight, ("gonna",), True)
        c = paint or cloth(A, len(name))
        g.layer.part("body", c)
        if sleeve:
            sleeves(g.layer, c, sleeve)
        g.layer.rows("body", "front", 2, 0, ["ssss", " ss "] if weather != "c" else [" ss "], {"s": (SKIN, 0.97)})
        g.layer.part("body", where(lambda side, i, j, w, h: side in WALLS and j == 8, flat((B, 0.9))))
        g.layer.part("gonna", where(lambda side, i, j, w, h: side != "down" and j < 8, c))
        g.layer.both("right_leg", where(lambda side, i, j, w, h: side == "up" or side != "down" and j < 5, cloth(A, 2)))
        out.append(g)
    return out


def bottoms():
    out = []

    def bottom(name, length, base=None, **about):
        g = Dress("sotto", name, **about)
        paint = base or cloth(A, len(name))
        g.layer.both("right_leg", lambda side, i, j, w, h: paint(side, i, j, w, h) if side == "up" or side != "down" and j < length else None)
        # the waist of the trousers shows under a short top
        g.layer.part("body", where(lambda side, i, j, w, h: side == "down" or side in WALLS and j == 11, lambda side, i, j, w, h: paint(side if side != "down" else "front", i, 0, w, h)))
        out.append(g)
        return g.layer

    def denim(side, i, j, w, h):
        c = cloth(A, 9)(side, i, j, w, h)
        f = 1.14 if side == "front" and i in (1, 2) and 2 < j < 8 else 0.84 if side in ("right", "left") and i == 2 else 1.0
        return c[0], c[1] * f
    l = bottom("jeans", 12, denim, ages="ctya", weather="hmc", weight=26)
    l.rows("right_leg", "front", 0, 0, ["p"], {"p": (A, 0.72)})
    l = bottom("jeans_strappati", 12, denim, ages="ty", weather="hm", weight=6)
    l.both("right_leg", where(lambda side, i, j, w, h: side == "front" and (i, j) in ((1, 4), (2, 4), (1, 5)), flat((SKIN, 0.95))))
    bottom("chino", 12, ages="tyae", weather="hmc", weight=12)
    crease = over(cloth(A, 2), where(lambda side, i, j, w, h: side == "front" and i == 2, flat((A, 1.14))))
    bottom("eleganti", 12, crease, ages="ae", weather="mc", weight=14)
    bottom("velluto", 12, lambda side, i, j, w, h: (A, SIDES[side] * (0.88 if i % 2 else 1.04)), sex="m", ages="ae", weather="c", weight=9)
    l = bottom("tuta", 12, ages="cty", weather="mc", weight=10)
    l.both("right_leg", where(lambda side, i, j, w, h: side == "right" and i in (1, 2), flat((B, 1.0))))
    bottom("leggings", 11, lambda side, i, j, w, h: (A, SIDES[side] * 0.95), sex="f", ages="ty", weather="mc", weight=8)
    bottom("pantaloncini", 5, ages="cty", weather="h", weight=14)
    l = bottom("bermuda", 7, sex="m", ages="yae", weather="h", weight=14)
    l.both("right_leg", where(lambda side, i, j, w, h: side == "right" and 3 <= j <= 5 and 0 < i < 3, flat((A, 0.84))))
    for name, length, ages, weather, weight, pleats in (("gonna_corta", 5, "ty", "hm", 8, False), ("gonna", 8, "yae", "hmc", 14, False), ("gonna_lunga", 11, "yae", "hm", 8, False), ("gonna_pieghe", 7, "cty", "mc", 6, True), ("gonna_scura", 9, "e", "mc", 12, False)):
        g = Dress("sotto", name, "f", ages, weather, weight, ("gonna",))
        c = (lambda side, i, j, w, h: (A, SIDES[side] * (0.84 if i % 2 else 1.06))) if pleats else cloth(A, len(name))
        g.layer.part("gonna", (lambda c, length: where(lambda side, i, j, w, h: side != "down" and j < length, c))(c, length))
        g.layer.both("right_leg", (lambda length: where(lambda side, i, j, w, h: side == "up" or side != "down" and j < length - 3, cloth(A, 2)))(length))
        g.layer.part("body", where(lambda side, i, j, w, h: side in WALLS and j == 11, flat((A, 0.8))))
        out.append(g)
    return out


def shoes():
    out = []

    def shoe(name, top, paint, **about):
        g = Dress("scarpe", name, **about)
        g.layer.both("right_leg", lambda side, i, j, w, h: paint(side, i, j, w, h) if side == "down" or side != "up" and j >= top else None)
        out.append(g)
        return g.layer
    sole = (232, 230, 222)
    shoe("ginnastica", 10, lambda side, i, j, w, h: sole if side == "down" or j == 11 else (236, 234, 228) if side in ("right", "left") and i == 2 else (SHOE, SIDES[side]), ages="ctya", weather="hmc", weight=26)
    shoe("cuoio", 10, lambda side, i, j, w, h: (38, 28, 24) if side == "down" or j == 11 else (SHOE, SIDES[side] * (1.25 if side == "front" and i == 1 else 1.0)), ages="yae", weather="mc", weight=18)
    shoe("stivaletti", 8, lambda side, i, j, w, h: (34, 28, 26) if side == "down" or j == 11 else (SHOE, SIDES[side] * (0.8 if j == 8 else 1.0)), ages="tya", weather="c", weight=12)
    shoe("sandali", 10, lambda side, i, j, w, h: (96, 70, 48) if side == "down" or j == 11 else (SHOE, 1.0) if side == "front" and i in (0, 3) or side in ("right", "left") and i % 2 == 0 else None, ages="cyae", weather="h", weight=16)
    shoe("infradito", 11, lambda side, i, j, w, h: (SHOE, 0.9) if side == "down" or side == "front" and i in (1, 2) else None, ages="tya", weather="h", weight=8)
    shoe("ballerine", 11, lambda side, i, j, w, h: (SHOE, SIDES[side]), sex="f", ages="cya", weather="hm", weight=14)
    shoe("tacchi", 10, lambda side, i, j, w, h: None if side in ("front", "right", "left") and j == 10 and not (side in ("right", "left") and i < 1) else (SHOE, SIDES[side]), sex="f", ages="ya", weather="hm", weight=8)
    shoe("ciabatte", 10, lambda side, i, j, w, h: (SHOE, SIDES[side] * (0.8 if j == 11 else 1.0)) if side in ("down", "front") or i > 1 else None, ages="e", weather="hmc", weight=6)
    return out


def jackets():
    out = []

    def jacket(name, base=None, length=12, open_=True, **about):
        g = Dress("giacca", name, **about)
        paint = base or cloth(JACKET, len(name))
        g.layer.part("jacket", lambda side, i, j, w, h: None if open_ and side == "front" and i in (3, 4) or side == "down" else paint(side, i, j, w, h))
        sleeves(g.layer, paint, length, "right_sleeve")
        out.append(g)
        return g.layer
    l = jacket("cardigan", lambda side, i, j, w, h: (JACKET, SIDES[side] * (0.84 if i % 2 and j >= h - 2 else 1.0)), ages="yae", weather="m", weight=12)
    l.rows("jacket", "front", 5, 4, ["o", " ", " ", "o"], {"o": DARK_BUTTON})
    l = jacket("blazer", ages="yae", weather="mc", weight=14)
    l.rows("jacket", "front", 1, 0, ["L    L", " L  L ", " L  L "], {"L": (JACKET, 0.8)})
    l.rows("jacket", "front", 0, 8, ["pp    pp"], {"p": (JACKET, 0.8)})
    l.rows("jacket", "front", 5, 3, ["ff"], {"f": (236, 234, 228)})
    l = jacket("giubbotto", open_=False, ages="ctya", weather="c", weight=14)
    l.part("jacket", where(lambda side, i, j, w, h: side == "front" and i == 4, flat((206, 204, 198))))
    l.part("jacket", where(lambda side, i, j, w, h: side in WALLS and j == 11 or side == "front" and j == 0 and 1 < i < 6, flat((JACKET, 0.74))))
    l = jacket("pelle", lambda side, i, j, w, h: (JACKET, SIDES[side] * (1.28 if (3 * i + 2 * j) % 9 == 0 else 0.94)), ages="tya", weather="mc", weight=7)
    l.rows("jacket", "front", 1, 0, ["L    L", "LL  LL", " L  L "], {"L": (JACKET, 1.3)})
    l = jacket("jeans", lambda side, i, j, w, h: (84 * SIDES[side] * (1.12 if (i + j) % 5 == 0 else 1), 116 * SIDES[side], 158 * SIDES[side]), ages="ty", weather="m", weight=8)
    l.rows("jacket", "front", 1, 2, ["ss  ss", "pp  pp", "pp  pp"], {"s": (198, 160, 92), "p": (70, 98, 138)})
    quilted = lambda side, i, j, w, h: (JACKET, SIDES[side] * (0.76 if side in WALLS and j % 3 == 2 else 1.12 if side in WALLS and j % 3 == 0 else 1.0))  # noqa: E731
    l = jacket("piumino", quilted, open_=False, ages="ctyae", weather="c", weight=12)
    l.part("jacket", where(lambda side, i, j, w, h: side == "front" and i == 4, flat((60, 60, 62))))
    g = Dress("giacca", "cappotto", "mf", "yae", "c", 12, ("gonna",))
    wool = cloth(JACKET, 6)
    g.layer.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and j < 3 and i in (3, 4) else wool(side, i, j, w, h))
    sleeves(g.layer, wool, 12, "right_sleeve")
    g.layer.part("gonna", where(lambda side, i, j, w, h: side != "down" and j < 8 and not (side == "front" and i == 4 and j > 1), wool))
    g.layer.rows("jacket", "front", 1, 0, ["LL  LL", " L  L ", " LLLL "], {"L": (JACKET, 0.78)})
    g.layer.rows("jacket", "front", 3, 4, ["o  ", "   ", "o  ", "   ", "o  "], {"o": DARK_BUTTON})
    out.append(g)
    l = jacket("gilet_lana", lambda side, i, j, w, h: (JACKET, SIDES[side] * (0.86 if (i + j) % 2 else 1.04)), 0, sex="m", ages="e", weather="m", weight=12)
    l.both("right_sleeve", lambda side, i, j, w, h: None)
    g = Dress("giacca", "scialle", "f", "e", "mc", 12)
    shawl = lambda side, i, j, w, h: (JACKET, SIDES[side] * (0.82 if (i + j) % 3 == 0 else 1.0)) if side == "up" or side == "back" and j < 7 - abs(i - 3.5) // 2 or side in ("right", "left") and j < 4 or side == "front" and j < 6 and (i < 3 or i > 4) and j < 7 - min(i, 7 - i) else None  # noqa: E731
    g.layer.part("jacket", shawl)
    g.layer.both("right_sleeve", where(lambda side, i, j, w, h: side == "up" or side in WALLS and j < 4, lambda side, i, j, w, h: (JACKET, SIDES[side] * (0.82 if (i + j) % 3 == 0 else 1.0))))
    out.append(g)
    return out


def extras():
    """Glasses, scarves, bags: one thing more."""
    out = []

    def extra(name, parts=(), **about):
        g = Dress("extra", name, parts=parts, **about)
        out.append(g)
        return g.layer
    frames = {"k": (34, 30, 30), "g": (176, 140, 70), "l": (198, 216, 222), "s": (40, 40, 46)}
    l = extra("occhiali", ages="cyae", weather="hmc", weight=12).rows("hat", "front", 0, 4, ["k  kk  k", " nn  nn "], {**frames, "n": (74, 66, 62)})
    for side, x in (("right", 4), ("left", 0)):
        l.rows("hat", side, x, 4, ["kkkk"], frames)
    extra("occhiali_sottili", ages="ae", weather="hmc", weight=10).rows("hat", "front", 0, 4, ["g  gg  g", " gg  gg "], frames)
    l = extra("occhiali_sole", ages="ya", weather="h", weight=6).rows("hat", "front", 0, 3, ["kkkkkkkk", " ss  ss "], frames)
    for side, x in (("right", 4), ("left", 0)):
        l.rows("hat", side, x, 3, ["kkkk"], frames)
    l = extra("sciarpa", ("sciarpa",), ages="tyae", weather="c", weight=14)
    l.part("sciarpa", lambda side, i, j, w, h: (B, SIDES[side] * (0.8 if (i + j) % 3 == 0 else 1.0)))
    l.rows("jacket", "front", 5, 1, ["bb", "bb", "bb", "bb", "b "], {"b": (B, 0.95)})
    strap = where(lambda side, i, j, w, h: side == "front" and i == j * 7 // 11 or side == "back" and i == j * 7 // 11, flat((JACKET, 0.6)))
    l = extra("borsa", ("borsa",), sex="f", ages="tyae", weather="hmc", weight=24)
    l.part("jacket", strap)
    l.part("borsa", lambda side, i, j, w, h: (214, 178, 86) if side == "left" and (i, j) == (2, 1) else (JACKET, SIDES[side] * (0.74 if j == 0 else 1.0)))
    l = extra("zaino", ("zaino",), ages="ct", weather="hmc", weight=10)
    l.part("zaino", lambda side, i, j, w, h: (B, SIDES[side] * (0.74 if side == "back" and (j in (0, 4) or j > 4 and i in (0, 5)) else 1.0)))
    l.part("jacket", where(lambda side, i, j, w, h: side == "front" and i in (1, 6) and j < 8 or side == "up" and i in (1, 6), flat((B, 0.72))))
    l = extra("collana", sex="f", ages="yae", weather="hmc", weight=10)
    l.rows("body", "front", 2, 0, ["o  o", " oo "], {"o": (222, 186, 92)})
    l = extra("orecchini", sex="f", ages="yae", weather="hmc", weight=12)
    for side, x in (("right", 4), ("left", 3)):
        l.rows("head", side, x, 5, ["o"], {"o": (226, 190, 96)})
    return out
