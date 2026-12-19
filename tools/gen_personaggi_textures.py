#!/usr/bin/env python3
"""
Draws the textures of the mod's characters, pixel by pixel and always the same way (fixed seeds), on the box-UV
layout of their Blockbench models (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 5).

    python tools/gen_personaggi_textures.py

Writes art/blockbench/textures/<name>.png and, when the feature exists, the copy the game reads in
src/features/personaggi/main/resources/assets/trapani_mafia/textures/entity/personaggi/<name>.png.

A box of size (w, h, d) whose UV starts at (u, v) is laid out as Minecraft does: the top at (u+d, v), the bottom at
(u+d+w, v), then on the row below the entity's right side (u, v+d), the front (u+d, v+d), the left side
(u+d+w, v+d) and the back (u+2d+w, v+d). The front is the side the character looks towards.
"""
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, "art", "blockbench", "textures")
GAME = os.path.join(ROOT, "src", "features", "personaggi", "main", "resources", "assets", "trapani_mafia", "textures",
                    "entity", "personaggi")


def hexc(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def shade(c, f):
    return (max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))), c[3])


class Sheet:
    def __init__(self, w, h, seed):
        self.img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.rng = random.Random(seed)

    def px(self, x, y, c):
        if 0 <= x < self.img.width and 0 <= y < self.img.height:
            self.img.putpixel((x, y), c)

    def fill(self, x0, y0, w, h, base, spread=0.05, specks=None, rate=0.0):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                c = shade(base, 1 + self.rng.uniform(-spread, spread))
                if specks and self.rng.random() < rate:
                    c = self.rng.choice(specks)
                self.px(x, y, c)

    def box(self, u, v, w, h, d, paint):
        """paint(face, x0, y0, fw, fh) is called for the six faces of a box-UV cube."""
        faces = {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                 "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
        for face, (x0, y0, fw, fh) in faces.items():
            paint(face, x0, y0, fw, fh)

    def save(self, name):
        os.makedirs(ART, exist_ok=True)
        self.img.save(os.path.join(ART, name + ".png"))
        if os.path.isdir(os.path.dirname(GAME)):
            os.makedirs(GAME, exist_ok=True)
            self.img.save(os.path.join(GAME, name + ".png"))


def zu_gerlando():
    """
    Zu Gerlando Coppolone (P-01), the invented boss of the satirical Fratellanza della Coppola Storta: short and
    broad, a big head, a round belly in an old-fashioned corduroy suit with the waistcoat buttoned up, the shirt
    closed to the neck, shoes far too shiny, the giant crooked flat cap with its red band and golden pin, a grey
    moustache, a toothpick, the chain of a pocket watch. 128 x 64, on the layout of
    art/blockbench/personaggi/zu_gerlando_coppolone.bbmodel.
    """
    s = Sheet(128, 64, 1958)
    skin, skin_dark, cheek = hexc("#D9A47E"), hexc("#B9845F"), hexc("#D88A72")
    hair, hair_dark = hexc("#8E8A86"), hexc("#6F6B67")
    cord, cord_dark = hexc("#6E4B2F"), hexc("#5A3C25")
    vest, brass = hexc("#3F2A1C"), hexc("#C9A33A")
    shirt = hexc("#EEE3C8")
    shoe, shine = hexc("#1C1A19"), hexc("#7A7672")
    tweed, red, gold = hexc("#6B5A48"), hexc("#B03A2E"), hexc("#E2C25A")
    moustache, white, iris = hexc("#3A3532"), hexc("#F2EEE6"), hexc("#2B2420")

    def corduroy(x0, y0, w, h, base=None):
        base = base or cord
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                f = 0.86 if (x - x0) % 2 == 1 else 1.04
                s.px(x, y, shade(base, f * (1 + s.rng.uniform(-0.03, 0.03))))

    # head 10x10x10 at (0, 0)
    def head(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, skin, 0.04)
        if face == "top":
            s.fill(x0, y0, w, h, hair, 0.08, [hair_dark], 0.2)
        elif face in ("right", "left", "back"):
            s.fill(x0, y0, w, 4, hair, 0.08, [hair_dark], 0.2)  # grey hair under the cap, short on the sides
            if face != "back":
                for y in range(y0 + 4, y0 + 7):
                    s.px(x0 + (w - 3 if face == "right" else 2), y, skin_dark)  # the ear
        elif face == "front":
            for x in range(x0, x0 + w):
                s.px(x, y0, hair_dark)
            for x in (1, 2, 3, 6, 7, 8):  # bushy eyebrows, frowning towards the nose
                s.px(x0 + x, y0 + 3, moustache)
            s.px(x0 + 4, y0 + 3, skin_dark)
            s.px(x0 + 5, y0 + 3, skin_dark)
            for x, c in ((2, white), (3, iris), (6, iris), (7, white)):  # eyes looking sideways, suspicious
                s.px(x0 + x, y0 + 4, c)
            for x in (2, 3, 6, 7):
                s.px(x0 + x, y0 + 5, skin_dark)
            for x in (1, 2, 7, 8):
                s.px(x0 + x, y0 + 6, cheek)
            for x in range(3, 7):  # the mouth under the moustache, pressed shut
                s.px(x0 + x, y0 + 8, shade(skin_dark, 0.8))
            for x in range(1, 9):
                s.px(x0 + x, y0 + 9, shade(skin, 0.92))  # the shadow of the double chin
    s.box(0, 0, 10, 10, 10, head)

    # chest 10x10x6 at (40, 0): corduroy jacket open on the waistcoat, the shirt closed to the neck
    def chest(face, x0, y0, w, h):
        corduroy(x0, y0, w, h)
        if face == "front":
            s.fill(x0 + 2, y0, 6, h, vest, 0.04)
            for x in range(x0 + 3, x0 + 7):
                s.px(x, y0, shirt)
            s.px(x0 + 4, y0 + 1, shirt)
            s.px(x0 + 5, y0 + 1, shirt)
            for y in (3, 5, 7, 9):
                s.px(x0 + 4, y0 + y, brass)
        if face == "top":
            s.fill(x0, y0, w, h, cord_dark, 0.04)
    s.box(40, 0, 10, 10, 6, chest)

    # the giant crooked cap: crown 12x3x13 at (72, 0), puff 10x1x11 at (54, 20), visor 12x1x4 at (96, 20),
    # red band 13x1x14 at (0, 20), golden pin 1x1x1 at (90, 50)
    def cap(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, tweed, 0.1, [shade(tweed, 1.25), shade(tweed, 0.7)], 0.18)
    s.box(72, 0, 12, 3, 13, cap)
    s.box(54, 20, 10, 1, 11, cap)

    def visor(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, shade(tweed, 0.85), 0.08)
        if face == "bottom":
            s.fill(x0, y0, w, h, shade(tweed, 0.6), 0.05)
    s.box(96, 20, 12, 1, 4, visor)

    def band(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, red, 0.06)
    s.box(0, 20, 13, 1, 14, band)

    def pin(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, gold, 0.05)
    s.box(90, 50, 1, 1, 1, pin)

    # legs 4x7x4 at (0, 36) and (16, 36): corduroy trousers with the crease in front
    def leg(face, x0, y0, w, h):
        corduroy(x0, y0, w, h)
        if face == "front":
            for y in range(y0, y0 + h):
                s.px(x0 + w // 2, y, shade(cord, 1.15))
    s.box(0, 36, 4, 7, 4, leg)
    s.box(16, 36, 4, 7, 4, leg)

    # arms 3x9x4 at (32, 36) and (46, 36): corduroy sleeves; hands 3x2x3 at (36, 50) and (48, 50)
    def arm(face, x0, y0, w, h):
        corduroy(x0, y0, w, h)
        if face == "bottom":
            s.fill(x0, y0, w, h, shirt, 0.03)  # the shirt cuff
    s.box(32, 36, 3, 9, 4, arm)
    s.box(46, 36, 3, 9, 4, arm)

    def hand(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, skin, 0.05)
        if face == "front":
            s.px(x0 + 1, y0, gold)  # the signet ring
    s.box(36, 50, 3, 2, 3, hand)
    s.box(48, 50, 3, 2, 3, hand)

    # the belly: 8x7x2 at (60, 36) and 6x5x1 at (80, 36), the waistcoat stretched over it with its buttons
    # (the buttons stay off the bulge in front, and the chain runs from the middle to the side pocket: a chain across
    # a line of buttons would draw a golden cross, which is not a costume detail)
    def belly(face, x0, y0, w, h, buttons):
        s.fill(x0, y0, w, h, vest, 0.05)
        if face == "front" and buttons:
            for y in (y0, y0 + h - 1):
                s.px(x0 + w // 2, y, brass)
        if face in ("right", "left"):
            corduroy(x0, y0, w, h)
    s.box(60, 36, 8, 7, 2, lambda f, x, y, w, h: belly(f, x, y, w, h, True))
    s.box(80, 36, 6, 5, 1, lambda f, x, y, w, h: belly(f, x, y, w, h, False))

    # the shirt collar 4x1x4 at (94, 36); the watch chain 3x1x1 at (110, 36), gold, the watch at its end
    def collar(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, shirt, 0.03)
    s.box(94, 36, 4, 1, 4, collar)

    def chain(face, x0, y0, w, h):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                s.px(x, y, gold if (x + y) % 2 == 0 else shade(gold, 0.7))
        if face == "front":
            s.px(x0 + w - 1, y0, white)  # the dial of the pocket watch
    s.box(110, 36, 3, 1, 1, chain)

    # shoes 4x2x5 at (0, 50) and (18, 50): black and far too shiny
    def shoes(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, shoe, 0.05)
        if face in ("top", "front"):
            s.px(x0 + 1, y0, shine)
            s.px(x0 + 2, y0, shade(shine, 1.3))
    s.box(0, 50, 4, 2, 5, shoes)
    s.box(18, 50, 4, 2, 5, shoes)

    # the nose 2x3x2 at (60, 50), big and red at the tip; the moustache 6x1x1 at (68, 50); the toothpick 1x1x3 at (82, 50)
    def nose(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, skin, 0.04)
        if face in ("front", "bottom"):
            s.fill(x0, y0 + max(0, h - 1), w, 1, cheek, 0.03)
    s.box(60, 50, 2, 3, 2, nose)

    def tash(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, moustache, 0.08, [hair], 0.2)
    s.box(68, 50, 6, 1, 1, tash)

    def pick(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, hexc("#E8D4A8"), 0.04)
    s.box(82, 50, 1, 1, 3, pick)

    s.save("zu_gerlando_coppolone")


def pescivendolo():
    """
    The fishmonger who calls out his fish (P-12), drawn with affection, not to be laughed at: a face tanned by sun and
    sea, a grey moustache, the mouth open on the abbanniata, a knitted wool cap with its turned-up band, a light blue
    work shirt with the sleeves rolled up, the rubber apron of dark blue (#2D4A63) wet and shining, dark trousers, white
    rubber boots, a mackerel in his right hand. 128 x 64, on the layout of art/blockbench/personaggi/pescivendolo.bbmodel.
    """
    s = Sheet(128, 64, 1962)
    skin, skin_dark, cheek = hexc("#C4906A"), hexc("#A2714F"), hexc("#C9775F")
    hair, moustache = hexc("#8F8B86"), hexc("#7A7570")
    wool, wool_dark = hexc("#3D4C5E"), hexc("#2E3A48")
    shirt, shirt_dark = hexc("#8FB3D3"), hexc("#7397B8")
    apron, apron_light = hexc("#2D4A63"), hexc("#4E7394")
    trousers = hexc("#3C3C3E")
    boot, sole = hexc("#E8E8E6"), hexc("#9A9A98")
    white, iris, mouth = hexc("#F2EEE6"), hexc("#3A2A20"), hexc("#5A2A24")

    # head 8x8x8 at (0, 0)
    def head(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, skin, 0.04)
        if face == "top":
            s.fill(x0, y0, w, h, hair, 0.08)
        elif face in ("right", "left", "back"):
            s.fill(x0, y0, w, 3, hair, 0.08)
            if face != "back":
                for y in range(y0 + 3, y0 + 6):
                    s.px(x0 + (w - 3 if face == "right" else 2), y, skin_dark)  # the ear
        elif face == "front":
            for x in (1, 2, 5, 6):  # grey eyebrows, raised: he is calling out
                s.px(x0 + x, y0 + 2, moustache)
            for x, c in ((1, white), (2, iris), (5, iris), (6, white)):
                s.px(x0 + x, y0 + 3, c)
            for x in (0, 1, 6, 7):
                s.px(x0 + x, y0 + 4, cheek)  # cheeks red with sun and shouting
            for x in (3, 4):  # the mouth wide open on the abbanniata, under the moustache
                s.px(x0 + x, y0 + 6, mouth)
                s.px(x0 + x, y0 + 7, shade(mouth, 1.2))
            s.px(x0 + 2, y0 + 6, shade(skin_dark, 0.9))
            s.px(x0 + 5, y0 + 6, shade(skin_dark, 0.9))
            for x in range(w):  # the stubble of the chin
                if s.rng.random() < 0.4:
                    s.px(x0 + x, y0 + 7, shade(skin_dark, 0.95))
    s.box(0, 0, 8, 8, 8, head)

    # the knitted wool cap 8x3x8 at (32, 0) and its turned-up band 8x1x8 at (64, 0)
    def knit(face, x0, y0, w, h):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                f = 0.88 if (x - x0) % 2 == 1 else 1.05  # the ribs of the knit
                s.px(x, y, shade(wool, f * (1 + s.rng.uniform(-0.04, 0.04))))
    s.box(32, 0, 8, 3, 8, knit)

    def band(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, wool_dark, 0.06)
    s.box(64, 0, 8, 1, 8, band)

    # nose 2x2x1 at (96, 0), moustache 5x1x1 at (104, 0)
    s.box(96, 0, 2, 2, 1, lambda face, x0, y0, w, h: s.fill(x0, y0, w, h, skin_dark if face == "bottom" else skin, 0.04))
    s.box(104, 0, 5, 1, 1, lambda face, x0, y0, w, h: s.fill(x0, y0, w, h, moustache, 0.08))

    # the shirt on the chest 8x12x4 at (0, 16)
    def chest(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, shirt, 0.05)
        if face == "front":
            for y in range(y0, y0 + h):
                s.px(x0 + 3, y, shirt_dark)  # the placket with its buttons
                if (y - y0) % 3 == 1:
                    s.px(x0 + 4, y, white)
            s.px(x0 + 2, y0, shirt_dark)
            s.px(x0 + 5, y0, shirt_dark)  # the open collar
    s.box(0, 16, 8, 12, 4, chest)

    # the rubber apron 8x16x1 at (24, 16): dark blue, shining where it is wet
    def rubber(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, apron, 0.04)
        if face == "front":
            for _ in range(10):
                x, y = x0 + s.rng.randrange(w), y0 + s.rng.randrange(h)
                s.px(x, y, apron_light)  # drops of water and scales
            for y in range(y0, y0 + h):
                s.px(x0 + 1, y, shade(apron, 1.18))  # the sheen of the rubber
    s.box(24, 16, 8, 16, 1, rubber)
    s.box(44, 16, 8, 1, 4, lambda face, x0, y0, w, h: s.fill(x0, y0, w, h, shade(apron, 0.8), 0.04))  # the waist band
    s.box(70, 16, 2, 3, 1, lambda face, x0, y0, w, h: s.fill(x0, y0, w, h, apron, 0.04))  # the strap round the neck

    # the mackerel 1x3x8 at (80, 16) and its tail 1x3x2 at (100, 16): green-blue back with dark stripes, silver belly
    def mackerel(face, x0, y0, w, h):
        back, belly, stripe = hexc("#3E6E7E"), hexc("#C8D2D6"), hexc("#1F3A44")
        s.fill(x0, y0, w, h, belly, 0.04)
        if face in ("top", "right", "left"):
            band_h = h if face == "top" else max(1, h // 2)
            for y in range(y0, y0 + band_h):
                for x in range(x0, x0 + w):
                    s.px(x, y, stripe if (x - x0) % 3 == 0 else back)
        if face in ("right", "left"):
            s.px(x0 + (1 if face == "left" else w - 2), y0 + 1, hexc("#101010"))  # the eye, at the head end
    s.box(80, 16, 1, 3, 8, mackerel)
    s.box(100, 16, 1, 3, 2, lambda face, x0, y0, w, h: s.fill(x0, y0, w, h, hexc("#3E6E7E"), 0.08))

    # arms 4x12x4 at (0, 32) and (32, 32): the shirt above the rolled sleeves, the tanned forearms below, the hands
    def arm(face, x0, y0, w, h):
        s.fill(x0, y0, w, 6, shirt, 0.05)
        s.fill(x0, y0 + 6, w, h - 6, skin, 0.04)
        if face == "bottom":
            s.fill(x0, y0, w, h, skin_dark, 0.04)
        for y in range(y0 + 7, y0 + h):
            if s.rng.random() < 0.3:
                s.px(x0 + s.rng.randrange(w), y, shade(skin, 0.9))  # the hair of the forearms
    s.box(0, 32, 4, 12, 4, arm)
    s.box(32, 32, 4, 12, 4, arm)
    for u, v in ((16, 34), (48, 32)):  # the rolled-up cuffs 4x1x4
        s.box(u, v, 4, 1, 4, lambda face, x0, y0, w, h: s.fill(x0, y0, w, h, shirt_dark, 0.05))

    # legs 4x12x4 at (0, 48) and (32, 48); boots 4x5x4 at (16, 48) and (48, 48)
    def leg(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, trousers, 0.05)
    s.box(0, 48, 4, 12, 4, leg)
    s.box(32, 48, 4, 12, 4, leg)

    def rubber_boot(face, x0, y0, w, h):
        s.fill(x0, y0, w, h, boot, 0.03)
        if face == "bottom":
            s.fill(x0, y0, w, h, sole, 0.04)
        elif face not in ("top",):
            for x in range(x0, x0 + w):
                s.px(x, y0 + h - 1, sole)  # the grey sole
    s.box(16, 48, 4, 5, 4, rubber_boot)
    s.box(48, 48, 4, 5, 4, rubber_boot)
    s.save("pescivendolo")


def save_item(s, name):
    """An accessory's texture: in art/blockbench/textures and in the mod's item textures."""
    s.img.save(os.path.join(ART, name + ".png"))
    item = os.path.join(ROOT, "src", "features", "personaggi", "main", "resources", "assets", "trapani_mafia", "textures", "item")
    if os.path.isdir(os.path.dirname(item)):
        os.makedirs(item, exist_ok=True)
        s.img.save(os.path.join(item, name + ".png"))


def sgombro():
    """
    32x32 texture of the mackerel (A-10), the fish in the fishmongers' hands, on the layout of
    art/blockbench/personaggi/sgombro.bbmodel (the fish drawn with its head up, its back on the left):
      (0,0)-(6,20)    the side of the body: green-blue back with the black wavy bars, the flank, the silver belly
      (6,0)-(10,4)    the side of the head, with the eye and the gill
      (6,4)-(9,7)     the narrow root of the tail
      (10,4)-(18,7)   the forked tail fin
      (18,4)-(19,12)  the first dorsal fin
      (20,0)-(23,20)  the back seen from above; (24,0)-(27,20) the belly seen from below
      (20,20)-(26,23) the ends; (28,0)-(32,2) the snout
    """
    s = Sheet(32, 32, 1963)
    back, back_dark, bar = hexc("#2F6B6A"), hexc("#24524F"), hexc("#101C1E")
    flank, sheen, belly = hexc("#7FA8A6"), hexc("#B9D3CC"), hexc("#E4E8E6")
    # the body: back (u 0-1), flank (2-3), belly (4-5); the bars run across the back in waves
    for v in range(20):
        for u in range(6):
            if u <= 1:
                c = back
                wave = (v + (1 if u == 1 else 0)) % 4
                if wave == 0 and 1 <= v <= 18:
                    c = bar
            elif u <= 3:
                c = flank if (u == 2) else sheen
            else:
                c = belly
            s.px(u, v, shade(c, 1 + s.rng.uniform(-0.04, 0.04)))
    # the head: darker on top, the round eye, the line of the gill
    s.fill(6, 0, 4, 4, flank, 0.04)
    for u in range(6, 8):
        for v in range(0, 4):
            s.px(u, v, back_dark)
    s.px(8, 1, hexc("#F2EEE6"))
    s.px(9, 1, bar)
    for v in range(1, 4):
        s.px(7, v, shade(back_dark, 0.8))  # the gill, behind the eye
    # the root of the tail and the forked fin, grey-green
    s.fill(6, 4, 3, 3, back_dark, 0.05)
    s.fill(10, 4, 8, 3, hexc("#3E5B5A"), 0.06)
    for u in (13, 14):
        s.px(u, 6, shade(hexc("#3E5B5A"), 0.7))  # the fork
    s.fill(18, 4, 1, 8, hexc("#3E5B5A"), 0.06)
    # the back and the belly seen edge-on, the ends, the snout
    s.fill(20, 0, 3, 20, back, 0.05, [bar], 0.25)
    s.fill(24, 0, 3, 20, belly, 0.03)
    s.fill(20, 20, 6, 3, back_dark, 0.04)
    s.fill(28, 0, 4, 2, back_dark, 0.04)
    save_item(s, "sgombro")


def giornale():
    """
    64x64 texture of the newspaper (A-18) the retired men read at the bar: the Gazzetta della Falce, the invented
    paper of the mod, folded in two, on the layout of art/blockbench/personaggi/giornale.bbmodel:
      (0,0)-(18,28)   the front page: the masthead, the red rule, the headline, the photograph, the columns
      (18,0)-(36,28)  the back page: small advertisements and the columns
      (36,0)-(41,28)  the edges and the fold; (0,28)-(18,30) the top and bottom edges
    No real paper's name, no real logo.
    """
    s = Sheet(64, 64, 1964)
    paper, ink, grey, red = hexc("#E9E4D6"), hexc("#26231F"), hexc("#8A867E"), hexc("#A8322D")
    s.fill(0, 0, 41, 30, paper, 0.03)
    # the masthead: a band of heavy letters, then the red rule
    for u in range(1, 17):
        for v in range(1, 4):
            if (u * 7 + v * 3) % 5 != 0:
                s.px(u, v, ink)
    for u in range(0, 18):
        s.px(u, 4, red)
    # the headline over the whole width, two heavy lines
    for v in (6, 8):
        for u in range(1, 17):
            if u % 6 != 0:
                s.px(u, v, ink)
    # the photograph, a grey block with a lighter sky, and its caption
    s.fill(1, 10, 9, 7, grey, 0.12, [shade(grey, 1.3)], 0.2)
    for u in range(1, 10):
        s.px(u, 10, shade(grey, 1.35))
    for u in range(1, 8):
        s.px(u, 18, grey)
    # the columns of text: lines of small grey dots
    for v in range(10, 27, 2):
        for u in range(11, 17):
            if s.rng.random() < 0.8:
                s.px(u, v, grey)
    for v in range(20, 27, 2):
        for u in range(1, 10):
            if s.rng.random() < 0.8:
                s.px(u, v, grey)
    # the back page: boxes of small advertisements and columns
    for box in ((19, 1, 8, 6), (28, 1, 7, 6), (19, 8, 16, 3)):
        x0, y0, w, h = box
        for u in range(x0, x0 + w):
            s.px(u, y0, ink)
            s.px(u, y0 + h - 1, ink)
        for v in range(y0, y0 + h):
            s.px(x0, v, ink)
            s.px(x0 + w - 1, v, ink)
    for v in range(12, 27, 2):
        for u in range(19, 35):
            if u != 27 and s.rng.random() < 0.8:
                s.px(u, v, grey)
    # the edges of the sheets, a little darker where they fold
    s.fill(36, 0, 5, 28, shade(paper, 0.9), 0.05)
    save_item(s, "giornale")


def ventaglio():
    """
    32x32 texture of the fan (A-22) of the old ladies in the summer: red cloth with white and gold flowers and a black
    lace edge on wooden ribs, on the layout of art/blockbench/personaggi/ventaglio.bbmodel:
      (0,0)-(6,22)   one rib with its cloth, the outer edge at the top, the pivot at the bottom
      (6,0)-(8,8)    the handle, where the ribs are held together
      (12,0)-(13,22) the edges of the ribs
    """
    s = Sheet(32, 32, 1965)
    red, red_dark, white, gold = hexc("#A8322D"), hexc("#7E231F"), hexc("#F2EEE6"), hexc("#D9B44A")
    wood, wood_dark, lace = hexc("#8A5A35"), hexc("#5E3B22"), hexc("#1C1A19")
    for v in range(22):
        for u in range(6):
            if v < 2:
                c = lace if (u + v) % 2 == 0 else red_dark  # the scalloped lace of the edge
            elif v < 14:
                c = red
            else:
                c = wood if u in (2, 3) else red_dark  # the ribs come out of the cloth towards the pivot
            s.px(u, v, shade(c, 1 + s.rng.uniform(-0.04, 0.04)))
    for u, v in ((1, 4), (4, 5), (2, 7), (3, 9), (1, 11), (4, 11)):
        s.px(u, v, white)  # the flowers
        s.px(u + 1 if u < 5 else u - 1, v, gold)
        s.px(u, v + 1, gold)
    for v in range(2, 14):
        s.px(0, v, red_dark)  # the folds of the cloth between the ribs
    s.fill(6, 0, 2, 8, wood, 0.06, [wood_dark], 0.25)
    s.fill(12, 0, 1, 22, wood_dark, 0.05)
    save_item(s, "ventaglio")


def coppola():
    """
    32x32 texture of the coppola (A-01), the flat cap of the honest old men of Trapani: grey-brown tweed with flecks,
    a darker visor, the lining under it.
      (0,0)-(20,20)   tweed of the crown
      (20,0)-(32,12)  the visor, darker
      (0,20)-(20,32)  the lining (inside of the crown and under the visor)
    """
    s = Sheet(32, 32, 1961)
    tweed = hexc("#6B5A48")
    s.fill(0, 0, 20, 20, tweed, 0.1, [shade(tweed, 1.28), shade(tweed, 0.72), hexc("#7E6E5A")], 0.2)
    for y in range(0, 20, 3):
        for x in range(0, 20):
            if (x + y) % 5 == 0:
                s.px(x, y, shade(tweed, 0.82))  # the herringbone
    s.fill(20, 0, 12, 12, shade(tweed, 0.8), 0.08, [shade(tweed, 0.95)], 0.15)
    s.fill(0, 20, 20, 12, hexc("#8C7B62"), 0.05)
    s.img.save(os.path.join(ART, "coppola.png"))
    item = os.path.join(ROOT, "src", "features", "personaggi", "main", "resources", "assets", "trapani_mafia", "textures", "item")
    if os.path.isdir(os.path.dirname(item)):
        os.makedirs(item, exist_ok=True)
        s.img.save(os.path.join(item, "coppola.png"))


if __name__ == "__main__":
    pescivendolo()
    coppola()
    sgombro()
    giornale()
    ventaglio()
    zu_gerlando()
    print("textures written to " + ART)
