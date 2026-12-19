#!/usr/bin/env python3
"""
Procedural generator of the 128 citizen skins (64x64, Minecraft player layout) used by Trapani Mafia Mod.

    python tools/gen_resident_skins.py

Writes src/features/residents/client/resources/assets/trapani_mafia/textures/entity/cittadino/<index>.png
and reports/residents-skins-preview.png. The index scheme must match
it.trapanimafia.residents.model.Appearance. Everything is drawn from scratch (no third-party art).
Uniforms are generic colour schemes without real insignia or logos.
"""
import os
import random
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "residents", "client", "resources", "assets", "trapani_mafia",
                   "textures", "entity", "cittadino")
PREVIEW = os.path.join(ROOT, "reports", "residents-skins-preview.png")

SKIN = [(234, 196, 160), (224, 178, 140), (205, 152, 112), (182, 128, 90), (155, 104, 70)]
HAIR = [(28, 24, 22), (52, 38, 30), (82, 58, 40), (104, 70, 44), (60, 34, 22)]
HAIR_GREY = [(138, 134, 130), (176, 172, 168), (214, 212, 208)]
HAIR_DYED = [(196, 160, 92), (120, 48, 34), (150, 90, 60)]
EYES = [(58, 38, 24), (80, 54, 30), (100, 84, 44), (70, 100, 60), (62, 92, 140)]
SHIRTS = [(236, 236, 230), (158, 196, 228), (40, 52, 90), (214, 200, 170), (180, 60, 56), (60, 110, 80),
          (232, 210, 120), (110, 110, 120), (30, 30, 34), (200, 120, 60), (120, 80, 140), (90, 140, 180)]
JACKETS = [(70, 70, 76), (96, 72, 54), (40, 48, 80), (120, 116, 104), (34, 34, 38)]
TROUSERS = [(50, 76, 120), (46, 62, 100), (196, 180, 140), (80, 80, 86), (34, 34, 38), (110, 90, 70)]
SKIRTS = [(30, 30, 36), (40, 50, 90), (130, 40, 50), (90, 110, 70), (180, 150, 110)]
DRESSES = [(200, 70, 80), (60, 90, 150), (230, 220, 200), (40, 120, 110), (150, 90, 160), (220, 160, 60)]
SHOES = [(30, 26, 24), (80, 54, 36), (230, 230, 228), (60, 60, 64)]


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


def noisy(c, rng, amount=10):
    return tuple(max(0, min(255, v + rng.randint(-amount, amount))) for v in c[:3]) + (255,)


class Skin:
    def __init__(self, seed):
        self.img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        self.rng = random.Random(seed)

    def rect(self, x0, y0, w, h, color, noise=6):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                self.img.putpixel((x, y), noisy(color, self.rng, noise) if noise else tuple(color[:3]) + (255,))

    def px(self, x, y, color):
        self.img.putpixel((x, y), tuple(color[:3]) + (255,))

    # --- body boxes (base layer). Each box: (top, bottom, right, front, left, back) faces.
    def box(self, ox, oy, w, h, d, front, side=None, top=None, back=None, noise=6):
        side = side or shade(front, 0.9)
        top = top or shade(front, 1.05)
        back = back or shade(front, 0.95)
        self.rect(ox + d, oy, w, d, top, noise)              # top
        self.rect(ox + d + w, oy, w, d, shade(front, 0.8), noise)  # bottom
        self.rect(ox, oy + d, d, h, side, noise)             # right
        self.rect(ox + d, oy + d, w, h, front, noise)        # front
        self.rect(ox + d + w, oy + d, d, h, side, noise)     # left
        self.rect(ox + d + w + d, oy + d, w, h, back, noise)  # back

    def clear_box(self, ox, oy, w, h, d):
        for y in range(oy, oy + d + h):
            for x in range(ox, ox + 2 * (d + w)):
                self.img.putpixel((x, y), (0, 0, 0, 0))


HEAD, HAT = (0, 0), (32, 0)
BODY, JACKET = (16, 16), (16, 32)
RARM, RSLEEVE = (40, 16), (40, 32)
LARM, LSLEEVE = (32, 48), (48, 48)
RLEG, RPANTS = (0, 16), (0, 32)
LLEG, LPANTS = (16, 48), (0, 48)


def paint_face(s, skin, hair, eyes, female, age, rng, beard=None, glasses=False):
    s.box(*HEAD, 8, 8, 8, skin, noise=3)
    hx, hy = 8, 8  # head front origin
    # eyes, brows, nose, mouth
    brow = shade(hair, 0.9) if age < 65 else shade(hair, 0.8)
    for ex in (9, 13):
        s.px(ex, hy + 3, brow)
        s.px(ex + 1, hy + 3, brow)
    s.px(9, hy + 4, (245, 245, 245))
    s.px(10, hy + 4, eyes)
    s.px(13, hy + 4, eyes)
    s.px(14, hy + 4, (245, 245, 245))
    s.px(11, hy + 5, shade(skin, 0.86))
    s.px(12, hy + 5, shade(skin, 0.86))
    lip = (170, 70, 70) if female and age >= 16 and rng.random() < 0.6 else shade(skin, 0.72)
    for mx in range(10, 14):
        s.px(mx, hy + 6, lip)
    if age >= 60:  # wrinkles
        s.px(9, hy + 5, shade(skin, 0.9))
        s.px(14, hy + 5, shade(skin, 0.9))
    if beard == "moustache":
        for mx in range(10, 14):
            s.px(mx, hy + 5, hair)
    elif beard == "full":
        for mx in range(8, 16):
            s.px(mx, hy + 7, hair)
        for my in range(hy + 5, hy + 7):
            s.px(8, my, hair)
            s.px(15, my, hair)
        for mx in (9, 10, 13, 14):
            s.px(mx, hy + 5, hair)
    elif beard == "stubble":
        for mx in range(9, 15):
            if rng.random() < 0.5:
                s.px(mx, hy + 7, shade(skin, 0.78))
    if glasses:
        # frames on the hat layer front (x 40..47, y 8..15), eye row 12
        for x in (40, 41, 42, 43, 44, 45, 46, 47):
            if x not in (41, 46):
                s.px(x, 12, (30, 30, 30))


def paint_hair(s, hair, style, rng):
    # top of head and back/sides by style
    s.rect(8, 0, 8, 8, hair, 8)          # head top
    if style == "bald":
        s.rect(8, 0, 8, 8, shade(s.img.getpixel((10, 10)), 1.0), 3)
        s.rect(0, 8 + 3, 8, 3, hair, 6)    # right side ring
        s.rect(16, 8 + 3, 8, 3, hair, 6)   # left side ring
        s.rect(24, 8 + 2, 8, 4, hair, 6)   # back
        return
    fringe = {"short": 1, "medium": 2, "long": 2, "curly": 2, "bun": 1, "ponytail": 1}.get(style, 1)
    s.rect(8, 8, 8, fringe, hair, 8)       # front fringe
    side = {"short": 3, "medium": 5, "long": 8, "curly": 5, "bun": 4, "ponytail": 4}.get(style, 3)
    s.rect(0, 8, 8, side, hair, 8)         # right side
    s.rect(16, 8, 8, side, hair, 8)        # left side
    back = {"short": 4, "medium": 6, "long": 8, "curly": 7, "bun": 6, "ponytail": 8}.get(style, 4)
    s.rect(24, 8, 8, back, hair, 8)        # back
    # leave the face visible on the side faces: clear the ear area for short styles
    if style in ("short", "medium", "curly"):
        s.px(2, 13, shade(s.img.getpixel((11, 13)), 0.95))
        s.px(21, 13, shade(s.img.getpixel((11, 13)), 0.95))
    if style == "curly":
        for _ in range(14):
            x, y = rng.randint(8, 15), rng.randint(0, 7)
            s.px(x, y, shade(hair, 1.2))
    if style in ("long", "ponytail", "bun"):
        # volume on the hat layer
        s.rect(56, 8, 8, 8 if style == "long" else 4, hair, 8)  # hat back
        s.rect(40, 0, 8, 8, hair, 8)                            # hat top
        if style == "long":
            s.rect(32, 8, 8, 8, hair, 8)   # hat right
            s.rect(48, 8, 8, 8, hair, 8)   # hat left
        if style == "bun":
            s.rect(58, 8, 4, 3, shade(hair, 1.1), 6)


def paint_cap(s, color, rng):
    """Flat cap (coppola) on the hat layer."""
    s.rect(40, 0, 8, 8, color, 14)       # top
    s.rect(40, 8, 8, 2, color, 14)       # front band
    s.rect(32, 8, 8, 2, shade(color, 0.9), 12)
    s.rect(48, 8, 8, 2, shade(color, 0.9), 12)
    s.rect(56, 8, 8, 2, shade(color, 0.92), 12)
    s.rect(40, 10, 8, 1, shade(color, 0.7), 6)  # peak shadow


def paint_torso(s, shirt, sleeves="long", skin=None, jacket=None, apron=None, stripe=None, rng=None):
    s.box(*BODY, 8, 12, 4, shirt)
    s.box(*RARM, 4, 12, 4, shirt)
    s.box(*LARM, 4, 12, 4, shirt)
    if sleeves == "short" and skin:
        for ox, oy in (RARM, LARM):
            s.rect(ox, oy + 4 + 5, 16, 7, skin, 3)
    # hands
    for ox, oy in (RARM, LARM):
        s.rect(ox, oy + 4 + 10, 16, 2, skin, 3)
        s.rect(ox + 4 + 4, oy, 4, 4, skin, 3)  # palm bottom
    if jacket:
        s.box(*JACKET, 8, 12, 4, jacket)
        s.rect(JACKET[0] + 4 + 3, JACKET[1] + 4, 2, 9, shirt, 4)  # open front showing shirt
        s.box(*RSLEEVE, 4, 12, 4, jacket)
        s.box(*LSLEEVE, 4, 12, 4, jacket)
        for ox, oy in (RSLEEVE, LSLEEVE):
            for y in range(oy + 14, oy + 16):
                for x in range(ox, ox + 16):
                    s.img.putpixel((x, y), (0, 0, 0, 0))
    if apron:
        s.rect(BODY[0] + 4, BODY[1] + 4 + 3, 8, 9, apron, 5)
    if stripe:
        s.rect(BODY[0] + 4, BODY[1] + 4 + 4, 8, 1, stripe, 3)


def paint_legs(s, trousers, shoes, skirt=None, skin=None, shorts=False):
    s.box(*RLEG, 4, 12, 4, trousers)
    s.box(*LLEG, 4, 12, 4, trousers)
    if shorts and skin:
        for ox, oy in (RLEG, LLEG):
            s.rect(ox, oy + 4 + 6, 16, 4, skin, 3)
    if skirt:
        for ox, oy in (RLEG, LLEG):
            s.rect(ox, oy + 4, 16, 7, skirt, 6)
            s.rect(ox, oy + 4 + 7, 16, 3, skin, 3)
        s.rect(BODY[0] + 4, BODY[1] + 4 + 10, 8, 2, skirt, 5)
    for ox, oy in (RLEG, LLEG):
        s.rect(ox, oy + 4 + 10, 16, 2, shoes, 4)
        s.rect(ox + 4 + 4, oy, 4, 4, shoes, 4)


def civilian(index, female, age_group, rng):
    s = Skin(index * 7919 + 13)
    skin = rng.choice(SKIN)
    if age_group == "elder":
        hair = rng.choice(HAIR_GREY)
    elif female and rng.random() < 0.25:
        hair = rng.choice(HAIR_DYED)
    else:
        hair = rng.choice(HAIR)
    eyes = rng.choices(EYES, weights=[5, 5, 3, 1, 1])[0]
    age = {"young": 22, "adult": 45, "elder": 74, "child": 8}[age_group]
    beard = None
    if not female and age_group != "child":
        beard = rng.choices([None, "moustache", "full", "stubble"], weights=[5, 3 if age_group == "elder" else 2, 2, 3])[0]
    glasses = age_group == "elder" and rng.random() < 0.45 or age_group == "adult" and rng.random() < 0.2
    paint_face(s, skin, hair, eyes, female, age, rng, beard, glasses)
    if female:
        style = rng.choice(["long", "medium", "bun", "ponytail", "curly"] if age_group != "elder" else ["bun", "short", "medium", "curly"])
    else:
        style = rng.choice(["short", "short", "medium", "curly"] if age_group != "elder" else ["bald", "short", "short"])
    paint_hair(s, hair, style, rng)
    if age_group == "child":
        shirt = rng.choice(SHIRTS[4:] + [(240, 200, 60), (90, 180, 220)])
        paint_torso(s, shirt, "short", skin, rng=rng)
        paint_legs(s, rng.choice(TROUSERS), rng.choice(SHOES), skirt=rng.choice(SKIRTS) if female and rng.random() < 0.5 else None,
                   skin=skin, shorts=not female and rng.random() < 0.6)
        return s
    if female:
        if rng.random() < 0.4:
            dress = rng.choice(DRESSES)
            paint_torso(s, dress, rng.choice(["short", "long"]), skin, rng=rng)
            paint_legs(s, dress, rng.choice(SHOES), skirt=dress, skin=skin)
            # floral dots
            for _ in range(10):
                s.px(rng.randint(20, 27), rng.randint(20, 31), shade(dress, 1.35))
        else:
            cardigan = rng.choice(JACKETS + [(120, 40, 50), (220, 210, 190)]) if age_group != "young" and rng.random() < 0.6 else None
            paint_torso(s, rng.choice(SHIRTS), rng.choice(["short", "long"]), skin, jacket=cardigan, rng=rng)
            paint_legs(s, rng.choice(TROUSERS), rng.choice(SHOES), skirt=rng.choice(SKIRTS) if rng.random() < 0.45 else None, skin=skin)
    else:
        jacket = rng.choice(JACKETS) if age_group != "young" and rng.random() < 0.5 else None
        paint_torso(s, rng.choice(SHIRTS), rng.choice(["short", "long"]), skin, jacket=jacket, rng=rng)
        paint_legs(s, rng.choice(TROUSERS), rng.choice(SHOES), skin=skin, shorts=age_group == "young" and rng.random() < 0.2)
        if age_group == "elder" and rng.random() < 0.5:
            paint_cap(s, rng.choice([(96, 84, 70), (70, 70, 72), (110, 96, 76), (60, 50, 44)]), rng)
    return s


def uniform(index, rng):
    s = Skin(index * 104729 + 7)
    skin = rng.choice(SKIN)
    female = index in (101, 103, 105, 107, 109, 114, 117) or index >= 124
    hair = rng.choice(HAIR)
    paint_face(s, skin, hair, rng.choice(EYES[:3]), female, 40, rng, None if female else rng.choice([None, "moustache", "stubble"]),
               False)
    paint_hair(s, hair, "bun" if female else "short", rng)
    navy, black, white = (28, 36, 64), (22, 22, 26), (236, 236, 232)
    if index in (100, 101):     # Polizia di Stato: light blue shirt, dark blue trousers, white cap band
        paint_torso(s, (150, 186, 220), "short", skin, rng=rng)
        paint_legs(s, navy, black)
        paint_cap(s, navy, rng)
        s.rect(40, 8, 8, 1, white, 2)
    elif index in (102, 103):   # Carabinieri: black uniform, red trouser stripe, white belt
        paint_torso(s, black, "long", skin, stripe=white, rng=rng)
        paint_legs(s, black, black)
        for ox, oy in (RLEG, LLEG):
            s.rect(ox + 4, oy + 4, 1, 10, (170, 30, 36), 0)
        paint_cap(s, black, rng)
        s.rect(40, 8, 8, 1, (170, 30, 36), 0)
    elif index in (104, 105):   # Polizia Locale: navy with white cap
        paint_torso(s, navy, "long", skin, stripe=white, rng=rng)
        paint_legs(s, navy, black)
        paint_cap(s, white, rng)
    elif index in (106, 107):   # doctor: white coat
        paint_torso(s, (170, 200, 230), "long", skin, jacket=white, rng=rng)
        paint_legs(s, (80, 80, 86), black)
    elif index in (108, 109):   # nurse: light blue scrubs
        paint_torso(s, (120, 180, 210), "short", skin, rng=rng)
        paint_legs(s, (120, 180, 210), white)
    elif index == 110:          # priest: black cassock with white collar
        paint_torso(s, black, "long", skin, rng=rng)
        paint_legs(s, black, black)
        s.rect(BODY[0] + 4 + 3, BODY[1] + 4, 2, 1, white, 0)
    elif index in (111, 112):   # fishermen: oilskin or navy jumper and beanie
        coat = (230, 170, 40) if index == 111 else (40, 50, 86)
        paint_torso(s, coat, "long", skin, rng=rng)
        paint_legs(s, (40, 40, 44) if index == 112 else (230, 170, 40), black)
        paint_cap(s, (150, 40, 40) if index == 111 else (40, 50, 86), rng)
    elif index in (113, 114):   # barista: white shirt, black apron
        paint_torso(s, white, "short", skin, apron=black, rng=rng)
        paint_legs(s, black, black)
    elif index == 115:          # cook: white jacket and toque
        paint_torso(s, white, "long", skin, rng=rng)
        paint_legs(s, (60, 60, 64), black)
        s.rect(40, 0, 8, 8, white, 3)
        s.rect(32, 8, 32, 3, white, 3)
    elif index in (116, 117):   # magistrate/lawyer gown
        paint_torso(s, black, "long", skin, rng=rng)
        paint_legs(s, black, black)
        s.rect(BODY[0] + 4 + 3, BODY[1] + 4, 2, 3, white, 0)
    elif index == 118:          # finance guard: grey-green uniform
        paint_torso(s, (96, 104, 92), "long", skin, rng=rng)
        paint_legs(s, (96, 104, 92), black)
        paint_cap(s, (96, 104, 92), rng)
    elif index == 119:          # dock worker: orange hi-vis vest
        paint_torso(s, (60, 70, 90), "long", skin, jacket=(240, 120, 30), rng=rng)
        paint_legs(s, (50, 76, 120), (80, 54, 36))
    else:                       # tourists: bright t-shirts, shorts, sun hat or cap
        paint_torso(s, rng.choice([(250, 250, 250), (90, 180, 220), (240, 120, 120), (250, 210, 80)]), "short", skin, rng=rng)
        paint_legs(s, rng.choice([(196, 180, 140), (60, 90, 140), (90, 120, 80)]), rng.choice([(230, 230, 228), (80, 54, 36)]),
                   skin=skin, shorts=True)
        if rng.random() < 0.6:
            paint_cap(s, rng.choice([(240, 230, 200), (220, 60, 60), (40, 80, 160)]), rng)
        s.rect(BODY[0] + 4 + 1, BODY[1] + 4, 1, 6, (40, 40, 40), 0)  # camera strap
    return s


def main():
    os.makedirs(OUT, exist_ok=True)
    skins = []
    groups = [(0, 16, False, "young"), (16, 32, False, "adult"), (32, 44, False, "elder"), (44, 60, True, "young"),
              (60, 76, True, "adult"), (76, 88, True, "elder"), (88, 94, False, "child"), (94, 100, True, "child")]
    for start, end, female, group in groups:
        for i in range(start, end):
            skins.append((i, civilian(i, female, group, random.Random(i * 31 + 1))))
    for i in range(100, 128):
        skins.append((i, uniform(i, random.Random(i * 17 + 3))))
    for i, s in skins:
        s.img.save(os.path.join(OUT, f"{i}.png"))
    # preview: front view of each skin (head + body + arms + legs) scaled x4
    cols = 16
    sheet = Image.new("RGBA", (cols * 40, ((len(skins) + cols - 1) // cols) * 72), (40, 44, 52, 255))
    for n, (i, s) in enumerate(skins):
        im = s.img
        fig = Image.new("RGBA", (16, 32), (0, 0, 0, 0))
        fig.paste(im.crop((8, 8, 16, 16)), (4, 0))
        hat = im.crop((40, 8, 48, 16))
        fig.alpha_composite(hat, (4, 0))
        fig.paste(im.crop((20, 20, 28, 32)), (4, 8))
        jacket = im.crop((20, 36, 28, 48))
        fig.alpha_composite(jacket, (4, 8))
        fig.paste(im.crop((44, 20, 48, 32)), (0, 8))
        fig.paste(im.crop((36, 52, 40, 64)), (12, 8))
        fig.paste(im.crop((4, 20, 8, 32)), (4, 20))
        fig.paste(im.crop((20, 52, 24, 64)), (8, 20))
        fig = fig.resize((32, 64), Image.NEAREST)
        sheet.alpha_composite(fig, ((n % cols) * 40 + 4, (n // cols) * 72 + 4))
    os.makedirs(os.path.dirname(PREVIEW), exist_ok=True)
    sheet.save(PREVIEW)
    print(f"{len(skins)} skin scritte in {OUT}")


if __name__ == "__main__":
    main()
