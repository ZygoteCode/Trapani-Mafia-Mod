#!/usr/bin/env python3
"""
Pixel-art generator for Trapani Mafia items (16x16, Minecraft style: dark outline, top-left light).

    python tools/gen_item_textures.py

Writes src/features/<feature>/main/resources/assets/trapani_mafia/textures/item/<id>.png and
reports/items-preview.png. All art is drawn here from simple shapes; no external assets.
"""
import math
import os
import random
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PREVIEW = os.path.join(ROOT, "reports", "items-preview.png")


def out_dir(feature):
    d = os.path.join(ROOT, "src", "features", feature, "main", "resources", "assets", "trapani_mafia", "textures", "item")
    os.makedirs(d, exist_ok=True)
    return d


class Sprite:
    def __init__(self, seed=1):
        self.img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        self.rng = random.Random(seed)

    def px(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            self.img.putpixel((x, y), tuple(c[:3]) + (c[3] if len(c) > 3 else 255,))

    def get(self, x, y):
        return self.img.getpixel((x, y))

    def ellipse(self, cx, cy, rx, ry, color, shade=True):
        for y in range(16):
            for x in range(16):
                dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
                d = dx * dx + dy * dy
                if d <= 1.0:
                    f = 1.0
                    if shade:
                        f = 1.12 - 0.28 * ((x - cx + rx) / (2 * rx)) * 0.5 - 0.28 * ((y - cy + ry) / (2 * ry)) * 0.7
                    self.px(x, y, mul(color, f))

    def rect(self, x0, y0, x1, y1, color):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.px(x, y, color)

    def speckle(self, color, n, pred=None):
        for _ in range(n):
            x, y = self.rng.randint(0, 15), self.rng.randint(0, 15)
            if self.get(x, y)[3] > 0 and (pred is None or pred(x, y)):
                self.px(x, y, color)

    def outline(self, color=(40, 26, 18)):
        src = self.img.copy()
        for y in range(16):
            for x in range(16):
                if src.getpixel((x, y))[3] == 0:
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        nx, ny = x + dx, y + dy
                        if 0 <= nx < 16 and 0 <= ny < 16 and src.getpixel((nx, ny))[3] > 0:
                            self.px(x, y, color)
                            break


def mul(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3])


def arancina():
    s = Sprite(3)
    s.ellipse(8, 8.6, 6, 6, (214, 132, 40))
    s.speckle((240, 176, 70), 26)
    s.speckle((170, 92, 26), 18)
    s.px(5, 5, (250, 210, 120)); s.px(6, 4, (250, 210, 120))
    s.outline((70, 36, 12))
    return s


def pane_cunzato():
    s = Sprite(5)
    s.ellipse(8, 9, 7, 4.6, (196, 140, 76))
    s.rect(3, 7, 12, 8, (232, 206, 150))          # cut face
    for x in range(3, 13, 3):
        s.px(x, 7, (200, 40, 36)); s.px(x + 1, 7, (220, 60, 50))   # tomato
    s.px(5, 8, (60, 140, 50)); s.px(9, 8, (60, 140, 50)); s.px(11, 7, (60, 140, 50))  # basil
    s.px(7, 8, (240, 230, 160)); s.px(10, 8, (240, 230, 160))      # cheese
    s.speckle((160, 106, 52), 10, lambda x, y: y > 9)
    s.outline((74, 44, 20))
    return s


def cannolo():
    s = Sprite(7)
    def disk(cx, cy, r, color):
        for y in range(16):
            for x in range(16):
                if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= r * r:
                    s.px(x, y, color)
    for i in range(10):
        t = i / 9
        cx, cy = 4.2 + 7.6 * t, 11.8 - 7.6 * t
        disk(cx, cy, 2.3, mul((178, 112, 50), 1.12 - 0.25 * t))
    disk(3.4, 12.6, 2.1, (246, 244, 236))     # ricotta ends
    disk(12.6, 3.4, 2.1, (246, 244, 236))
    for (x, y) in ((2, 12), (4, 13), (12, 2), (13, 4)):
        s.px(x, y, (90, 50, 30))              # chocolate chips
    s.px(3, 11, (230, 120, 40)); s.px(13, 3, (90, 160, 70))   # candied orange, pistachio
    for i in range(3, 12, 2):
        s.px(i + 1, 13 - i, (150, 90, 38))    # shell ridges
    s.speckle((252, 252, 252), 7)             # icing sugar
    s.outline((70, 40, 18))
    return s


def cassatella():
    s = Sprite(9)
    for y in range(16):
        for x in range(16):
            dx, dy = (x + 0.5 - 8) / 7, (y + 0.5 - 11) / 6
            if dx * dx + dy * dy <= 1 and y <= 11:
                s.px(x, y, mul((222, 170, 96), 1.1 - (y - 5) * 0.04))
    for x in range(2, 15, 2):
        s.px(x, 11, (190, 130, 66))                            # crimped edge
    s.speckle((252, 250, 244), 22)
    s.outline((80, 48, 20))
    return s


def pergamena():
    """A degree certificate, half unrolled, with its seal of wax and its ribbon (phase 32 [AD-30])."""
    s = Sprite(732)
    s.rect(3, 3, 12, 12, (240, 228, 196))
    s.rect(2, 2, 13, 3, (222, 204, 160)); s.rect(2, 12, 13, 13, (222, 204, 160))
    for y, (a, b) in {5: (5, 10), 7: (5, 10), 9: (5, 8)}.items():
        for x in range(a, b + 1):
            s.px(x, y, (142, 118, 84))
    s.rect(10, 9, 11, 10, (190, 44, 40)); s.px(10, 11, (150, 30, 30)); s.px(11, 11, (190, 44, 40))
    s.outline((96, 74, 44))
    return s


def granita(color, top):
    s = Sprite(11 + color[0])
    s.rect(4, 6, 11, 13, (200, 226, 236, 170))                 # glass
    s.rect(5, 6, 10, 12, color)
    s.ellipse(7.5, 6, 3.6, 2.2, top)
    s.rect(6, 14, 9, 14, (190, 210, 220))                      # foot
    s.px(11, 3, (200, 60, 60)); s.px(11, 4, (210, 210, 210))   # spoon
    s.outline((60, 70, 80))
    return s


def bowl(fill, extra):
    s = Sprite(13 + fill[0])
    s.ellipse(8, 10.5, 7, 4.5, (236, 236, 228))
    s.ellipse(8, 8.2, 6, 2.6, fill, shade=False)
    extra(s)
    s.outline((60, 56, 52))
    return s


def busiate():
    def extra(s):
        for x in range(3, 13):
            if x % 2 == 0:
                s.px(x, 8, (236, 206, 110))
                s.px(x + 1, 7, (226, 196, 100))
        s.px(6, 7, (70, 150, 60)); s.px(10, 8, (70, 150, 60))
    return bowl((214, 96, 56), extra)


def cuscus():
    def extra(s):
        s.speckle((250, 220, 120), 30, lambda x, y: 6 <= y <= 9)
        s.rect(8, 7, 10, 8, (240, 200, 180))     # fish fillet
        s.px(5, 8, (200, 60, 40))
    return bowl((226, 186, 96), extra)


def rianata():
    s = Sprite(17)
    for y in range(3, 15):
        w = (y - 2) * 0.55
        for x in range(16):
            if abs(x + 0.5 - 8) <= w:
                s.px(x, y, (212, 64, 40))
    for x in range(16):
        for y in (13, 14):
            if s.get(x, y)[3] > 0:
                s.px(x, y, (206, 154, 86))
    s.speckle((80, 120, 50), 14, lambda x, y: y < 12)         # oregano
    s.speckle((240, 226, 180), 8, lambda x, y: y < 12)        # pecorino
    s.outline((80, 36, 20))
    return s


def caffe():
    s = Sprite(19)
    s.ellipse(8, 13, 7, 2.2, (236, 236, 232), shade=False)     # saucer
    s.rect(4, 7, 10, 11, (246, 246, 242))                      # cup
    s.rect(5, 7, 9, 7, (70, 40, 24))                           # coffee
    s.px(11, 8, (246, 246, 242)); s.px(12, 9, (246, 246, 242)); s.px(11, 10, (246, 246, 242))
    s.px(6, 4, (210, 210, 210, 150)); s.px(7, 3, (210, 210, 210, 150)); s.px(8, 5, (210, 210, 210, 150))
    s.outline((70, 70, 74))
    return s


def telefono():
    s = Sprite(23)
    s.rect(4, 1, 11, 14, (34, 38, 46))          # body
    s.rect(5, 2, 10, 12, (120, 190, 230))       # screen
    for y in range(2, 13):                       # wallpaper: sea and sunset
        c = (90, 160, 220) if y < 7 else (232, 150, 96) if y < 9 else (40, 100, 150)
        s.rect(5, y, 10, y, c)
    s.px(6, 3, (255, 255, 255)); s.px(8, 3, (255, 255, 255)); s.px(6, 5, (255, 255, 255)); s.px(8, 5, (255, 255, 255))
    s.rect(6, 13, 9, 13, (90, 96, 106))          # home bar
    s.px(7, 1, (70, 74, 84)); s.px(8, 1, (70, 74, 84))
    s.outline((16, 18, 22))
    return s


def marca_da_bollo():
    """A duty stamp: a small perforated label, pale green, a tower of rays and the bar code."""
    s = Sprite(91)
    s.rect(2, 3, 13, 12, (214, 232, 206))
    for x in range(2, 14, 2):
        s.px(x, 3, (0, 0, 0, 0)); s.px(x, 12, (0, 0, 0, 0))
    for y in range(3, 13, 2):
        s.px(2, y, (0, 0, 0, 0)); s.px(13, y, (0, 0, 0, 0))
    s.rect(4, 5, 7, 8, (92, 138, 108)); s.px(5, 6, (214, 232, 206)); s.px(6, 7, (214, 232, 206))
    for x in (9, 10, 12):
        for y in range(5, 9):
            s.px(x, y, (58, 74, 62))
    s.rect(4, 10, 11, 10, (142, 176, 150))
    s.outline((52, 70, 56))
    return s


def mazzo_fiori():
    """A bunch of flowers in its cone of paper."""
    s = Sprite(141)
    for y in range(8, 15):
        half = (15 - y) // 2 + 1
        s.rect(8 - half, y, 7 + half, y, (236, 226, 202) if y % 3 else (222, 208, 178))
    s.rect(6, 11, 9, 11, (196, 62, 74))
    for x, y in ((4, 7), (11, 6), (7, 8), (9, 8), (3, 5), (12, 8)):
        s.px(x, y, (92, 146, 78))
    for x, y, c in ((5, 5, (226, 74, 92)), (9, 4, (246, 206, 92)), (7, 2, (238, 238, 232)), (11, 3, (226, 120, 168)), (3, 3, (240, 150, 74))):
        s.rect(x - 1, y, x + 1, y, c); s.rect(x, y - 1, x, y + 1, c); s.px(x, y, (250, 232, 140) if c[2] > 100 else (120, 44, 40))
    s.outline((62, 48, 36))
    return s


def profumo():
    """A small bottle of perfume, its stopper and the light through it."""
    s = Sprite(142)
    s.rect(6, 2, 9, 4, (212, 176, 92)); s.rect(7, 5, 8, 5, (150, 118, 60))
    s.rect(3, 6, 12, 13, (226, 168, 176))
    s.rect(3, 6, 12, 7, (240, 208, 212)); s.rect(4, 8, 5, 12, (244, 214, 218)); s.rect(6, 9, 10, 11, (250, 244, 236)); s.rect(7, 10, 9, 10, (176, 120, 128))
    s.outline((86, 50, 58))
    return s


def copia_chiavi():
    """A key just cut, on a ring with a paper tag."""
    s = Sprite(143)
    steel, light = (178, 186, 192), (222, 228, 232)
    for x, y in ((3, 2), (4, 1), (5, 1), (6, 2), (6, 3), (5, 4), (4, 4), (3, 3)):
        s.px(x, y, (196, 158, 84))
    s.rect(6, 4, 9, 7, steel); s.px(7, 5, (0, 0, 0, 0)); s.rect(6, 4, 7, 4, light)
    for k in range(6):
        s.px(9 + k // 1 if False else 8 + k, 8 + k, steel); s.px(9 + k, 8 + k, light)
    s.px(11, 13, steel); s.px(9, 11, steel); s.px(13, 14, steel)
    s.rect(1, 6, 4, 10, (238, 226, 190)); s.rect(2, 8, 3, 8, (120, 100, 80))
    s.outline((54, 48, 44))
    return s


def pizzino():
    s = Sprite(29)
    s.rect(3, 4, 12, 12, (236, 226, 196))
    for y in (6, 8, 10):
        s.rect(4, y, 11 - (y % 3), y, (70, 60, 50))
    s.px(12, 4, (210, 196, 160)); s.px(3, 12, (210, 196, 160))
    s.px(11, 11, (150, 30, 30))
    s.outline((90, 80, 60))
    return s


def pacco():
    s = Sprite(31)
    s.rect(3, 5, 12, 13, (176, 130, 80))
    s.rect(3, 5, 12, 6, (200, 156, 100))
    s.rect(7, 5, 8, 13, (226, 214, 186))
    s.rect(3, 8, 12, 8, (226, 214, 186))
    s.outline((86, 60, 34))
    return s


def chiavi(tag):
    def make():
        s = Sprite(41)
        s.ellipse(5.5, 5.5, 3.2, 3.2, (214, 196, 120))   # key bow
        s.rect(5, 5, 6, 6, (0, 0, 0, 0))                  # hole
        s.rect(7, 7, 13, 8, (200, 184, 110))              # blade
        s.rect(11, 9, 11, 10, (200, 184, 110))            # teeth
        s.rect(13, 9, 13, 10, (200, 184, 110))
        s.rect(1, 10, 5, 14, tag)                         # coloured tag
        s.px(3, 12, (250, 250, 250))
        s.outline((60, 50, 30))
        return s
    return make


def line(s, x0, y0, x1, y1, color, width=1):
    """A straight stroke of a given width."""
    n = max(abs(x1 - x0), abs(y1 - y0)) * 2 + 1
    for i in range(int(n)):
        f = i / max(1, n - 1)
        x, y = x0 + (x1 - x0) * f, y0 + (y1 - y0) * f
        for a in range(width):
            s.px(int(round(x)) + a, int(round(y)), color)


def calia():
    """Roast chickpeas and pumpkin seeds in a paper cone, as at the feasts."""
    s = Sprite(51)
    for y in range(6, 16):                                     # the cone
        w = (15.6 - y) * 0.5
        for x in range(16):
            if abs(x + 0.5 - 8) <= w:
                s.px(x, y, mul((232, 220, 190), 1.06 - 0.05 * (x - 4)))
    for (x, y) in ((6, 8), (7, 10), (9, 9), (8, 12), (5, 7), (10, 7)):
        s.px(x, y, (186, 60, 52))                              # the stripe of the paper
    s.ellipse(8, 5.2, 4.6, 2.6, (196, 148, 84))
    for (x, y) in ((4, 5), (6, 3), (8, 4), (10, 3), (11, 5), (7, 6), (9, 6)):
        s.px(x, y, (224, 180, 112))                            # chickpeas
    for (x, y) in ((5, 4), (9, 3), (8, 6), (10, 5), (6, 5)):
        s.px(x, y, (240, 236, 220))                            # seeds
    s.px(7, 3, (150, 104, 56)); s.px(11, 4, (150, 104, 56))
    s.outline((84, 60, 38))
    return s


def olive():
    """Crushed green olives, seasoned, in a tub."""
    s = Sprite(53)
    for y in range(8, 15):
        for x in range(2 + (y - 8) // 3, 14 - (y - 8) // 3):
            s.px(x, y, mul((226, 228, 226), 1.06 - 0.03 * (x - 2) - 0.02 * (y - 8)))
    s.ellipse(8, 7.6, 6, 2.8, (104, 120, 48))
    for (x, y) in ((3, 7), (5, 6), (7, 8), (9, 6), (11, 7), (6, 9), (10, 9), (12, 8), (8, 5)):
        s.px(x, y, (150, 164, 70)); s.px(x + 1, y, (122, 138, 54))
    for (x, y) in ((4, 8), (9, 8), (7, 6), (12, 6)):
        s.px(x, y, (200, 44, 34))                              # chilli
    s.px(6, 7, (244, 238, 214)); s.px(11, 9, (244, 238, 214))  # garlic
    s.px(8, 7, (66, 104, 40)); s.px(5, 9, (66, 104, 40))       # mint
    s.outline((62, 64, 52))
    return s


def pecorino():
    """A wedge of sheep cheese: the rind keeps the pattern of the basket."""
    s = Sprite(55)
    for y in range(4, 10):                                     # the top
        for x in range(1, 15):
            if y >= 4 + abs(x - 1) * 0.36 and y <= 9 or (y >= 9 - (x - 1) * 0.0 and False):
                s.px(x, y, (246, 234, 186))
    for y in range(9, 14):                                     # the cut face
        for x in range(1, 15):
            s.px(x, y, mul((238, 220, 160), 1.04 - 0.02 * (x - 1)))
    for y in range(4, 14):                                     # the rind
        s.px(1, y, (196, 150, 76)); s.px(2, y, (214, 170, 92))
        if y % 2:
            s.px(1, y, (160, 116, 54))
    for (x, y) in ((5, 11), (8, 10), (11, 12), (7, 13), (13, 11), (10, 10)):
        s.px(x, y, (206, 184, 122))                            # eyes
    for (x, y) in ((6, 12), (9, 12), (4, 10), (12, 10)):
        s.px(x, y, (48, 40, 34))                               # pepper corns
    s.outline((92, 64, 30))
    return s


def torrone():
    """Almond nougat, the bar broken at one end."""
    s = Sprite(57)
    for y in range(16):
        for x in range(16):
            u, v = x + y - 15, x - y
            if abs(u) <= 4 and -9 <= v <= 10:
                s.px(x, y, mul((214, 158, 84), 1.08 - 0.03 * (u + 4)))
    for (x, y) in ((4, 11), (6, 10), (7, 7), (9, 8), (10, 5), (12, 4), (8, 10), (5, 13), (11, 6), (9, 5), (6, 8)):
        if s.get(x, y)[3]:
            s.px(x, y, (246, 226, 184)); s.px(x + 1, y, (166, 106, 54))   # almonds, with their skin
    s.px(12, 2, (0, 0, 0, 0)); s.px(13, 3, (0, 0, 0, 0))
    s.outline((86, 50, 24))
    return s


def ficodindia():
    """Three prickly pears: red, orange and green."""
    s = Sprite(59)
    for (cx, cy, c) in ((5, 10.5, (206, 62, 62)), (11, 10.8, (228, 146, 54)), (8, 5.4, (150, 166, 66))):
        s.ellipse(cx, cy, 3.1, 4.2, c)
        for (dx, dy) in ((-1, -2), (1, -1), (-1, 1), (1, 2), (0, 0)):
            s.px(int(cx + dx), int(cy + dy), mul(c, 0.66))     # the areoles
        s.px(int(cx), int(cy - 4), mul(c, 0.55))
    s.outline((66, 34, 28))
    return s


def aglio():
    """A plait of the red garlic of Nubia."""
    s = Sprite(61)
    for y in range(0, 5):                                      # the plait
        s.px(7 + (y % 2), y, (196, 180, 124)); s.px(8 - (y % 2), y, (164, 146, 92))
    for (cx, cy) in ((6, 5.6), (10, 6.4), (5.2, 9.4), (9.6, 10.2), (7, 13.2)):
        s.ellipse(cx, cy, 2.5, 2.2, (236, 222, 214))
        s.px(int(cx) - 1, int(cy), (176, 84, 104)); s.px(int(cx), int(cy) + 1, (196, 112, 128)); s.px(int(cx) + 1, int(cy), (170, 76, 98))
        s.px(int(cx), int(cy) - 2, (206, 190, 150))
    s.outline((88, 56, 56))
    return s


def sale():
    """A small sack of sea salt, open."""
    s = Sprite(63)
    for y in range(6, 15):
        w = 5.4 + (0.9 if 9 <= y <= 13 else 0)
        for x in range(16):
            if abs(x + 0.5 - 8) <= w:
                s.px(x, y, mul((206, 182, 138), 1.1 - 0.035 * (x - 2) + (0.04 if (x + y) % 2 else 0)))
    s.ellipse(8, 5.6, 5.2, 2.7, (250, 250, 250))
    for (x, y) in ((5, 5), (9, 4), (11, 6), (7, 6)):
        s.px(x, y, (216, 226, 236))
    s.rect(3, 7, 12, 7, (172, 146, 102))                       # the rolled edge
    s.rect(6, 10, 9, 12, (58, 112, 164)); s.px(7, 11, (240, 244, 248)); s.px(8, 11, (240, 244, 248))   # the mill on the label
    s.outline((86, 68, 44))
    return s


def pupo():
    """A paladin of the puppet theatre: plume, armour, shield, sword."""
    s = Sprite(65)
    s.rect(7, 0, 7, 1, (120, 116, 112))                        # the rod
    s.rect(8, 1, 10, 2, (204, 44, 40)); s.px(11, 2, (204, 44, 40)); s.px(11, 3, (170, 30, 30))   # the plume
    s.rect(6, 2, 8, 4, (226, 188, 84)); s.px(7, 4, (236, 190, 150)); s.px(8, 4, (236, 190, 150))  # helmet, face
    s.rect(5, 5, 9, 8, (232, 200, 98))                         # cuirass
    s.px(7, 6, (190, 60, 50)); s.px(6, 5, (250, 232, 160)); s.px(9, 7, (184, 146, 60))
    s.rect(5, 9, 9, 11, (184, 40, 46)); s.px(5, 10, (218, 80, 70)); s.px(7, 11, (150, 28, 34)); s.px(9, 9, (150, 28, 34))   # the skirt
    s.rect(5, 12, 6, 14, (214, 180, 86)); s.rect(8, 12, 9, 14, (190, 154, 66))   # greaves
    s.ellipse(3.4, 7.6, 2.2, 2.6, (206, 168, 74)); s.px(3, 7, (184, 40, 46))     # the shield
    line(s, 10, 7, 13, 3, (214, 222, 230)); s.px(10, 8, (120, 80, 40))           # the sword
    s.outline((58, 34, 26))
    return s


def strummula():
    """The wooden spinning top with its nail and its string."""
    s = Sprite(67)
    for y in range(4, 13):
        w = (1.6, 4.4, 5.2, 5.4, 5.0, 4.2, 3.2, 2.2, 1.3)[y - 4]
        for x in range(16):
            if abs(x + 0.5 - 8) <= w:
                c = (204, 62, 48) if y in (6, 7) else (62, 116, 168) if y == 9 else (206, 160, 98)
                s.px(x, y, mul(c, 1.14 - 0.045 * (x - 2)))
    s.rect(7, 2, 8, 3, (170, 122, 66))
    s.px(7, 13, (150, 156, 162)); s.px(8, 13, (120, 126, 132)); s.px(7, 14, (150, 156, 162))   # the nail
    for (x, y) in ((12, 4), (13, 5), (13, 7), (14, 8), (13, 10), (12, 12), (13, 13)):
        s.px(x, y, (236, 226, 200))                            # the string
    s.outline((74, 44, 24))
    return s


def coffa():
    """The bag woven from the leaves of the dwarf palm."""
    s = Sprite(69)
    for y in range(6, 15):
        w = 5.2 + (y - 6) * 0.16
        for x in range(16):
            if abs(x + 0.5 - 8) <= w:
                weave = 1.08 if (x + y) % 2 else 0.9
                s.px(x, y, mul((216, 186, 116), weave - 0.015 * (x - 2)))
    for x in range(2, 14):
        if s.get(x, 9)[3] and x % 2:
            s.px(x, 9, (190, 52, 46)); s.px(x - 1, 10, (58, 120, 90))   # the coloured band
    for (x, y) in ((5, 5), (5, 4), (5, 3), (6, 2), (7, 1), (8, 1), (9, 2), (10, 3), (10, 4), (10, 5)):
        s.px(x, y, (168, 120, 62))                             # the handle
    s.outline((92, 66, 34))
    return s


def pallone():
    """The light ball of the beach and of the courtyards."""
    s = Sprite(71)
    s.ellipse(8, 8, 6, 6, (240, 240, 236))
    for y in range(16):
        for x in range(16):
            if s.get(x, y)[3]:
                a = math.atan2(y + 0.5 - 8, x + 0.5 - 8) + 0.5
                k = int((a + math.pi) / (2 * math.pi) * 6) % 6
                if math.hypot(x + 0.5 - 8, y + 0.5 - 8) > 1.4 and k % 2 == 0:
                    s.px(x, y, mul(((206, 52, 46), (40, 104, 176), (236, 190, 60))[k // 2], 1.1 - 0.02 * (x + y - 8)))
    s.px(5, 4, (255, 255, 255)); s.px(6, 3, (255, 255, 255)); s.px(5, 5, (255, 255, 255))
    s.outline((54, 48, 52))
    return s


def semola():
    """A paper bag of semolina, open, with an ear of wheat on it."""
    s = Sprite(61)
    s.rect(4, 5, 11, 14, (222, 200, 158))
    s.rect(4, 5, 5, 14, (240, 222, 186))
    s.rect(11, 6, 11, 14, (192, 168, 126))
    for x in range(5, 11):
        s.px(x, 4, (246, 216, 112) if x % 2 else (236, 198, 84))
        s.px(x, 3 if 6 <= x <= 9 else 4, (250, 226, 134))
    for k, (x, y) in enumerate(((8, 12), (8, 11), (8, 10), (7, 10), (9, 9), (7, 8), (9, 7), (8, 7))):
        s.px(x, y, (188, 132, 44) if k % 2 else (214, 164, 62))
    s.outline()
    return s


def incartato(tag, seed, cloth=False):
    """Game as one brings it home (phase 29 [AR-25, AR-26]): cleaned, in brown paper with a string, and a tag that says what it is; {@code cloth}: a grey bundle with no tag at all, that nobody will cook."""
    s = Sprite(seed)
    paper, light, dark, string = ((112, 112, 108), (138, 138, 132), (84, 84, 82), (60, 60, 58)) if cloth else ((186, 146, 98), (212, 174, 124), (152, 114, 72), (246, 236, 208))
    for y in range(5, 14):
        for x in range(2, 14):
            if (x, y) not in ((2, 5), (13, 5), (2, 13), (13, 13)):
                s.px(x, y, light if y < 7 else dark if y > 11 else paper)
    if cloth:
        for x, y in ((6, 4), (7, 3), (8, 3), (9, 4), (7, 4), (8, 4), (5, 3), (10, 3)):
            s.px(x, y, paper)
        s.px(7, 5, dark); s.px(8, 5, dark); s.px(4, 9, dark); s.px(11, 8, dark); s.px(6, 11, dark)
    else:
        for x in range(2, 14):
            s.px(x, 9, string)
        for y in range(5, 14):
            s.px(7, y, string)
        s.px(6, 8, string); s.px(8, 8, string); s.px(5, 7, string); s.px(9, 7, string); s.px(6, 6, string); s.px(8, 6, string)
        for y in range(1, 6):  # the tag
            for x in range(10, 15):
                s.px(x, y, (250, 246, 232))
        for x, y in {"coniglio": ((11, 1), (13, 1), (11, 2), (13, 2), (11, 3), (12, 3), (13, 3), (12, 4)), "penna": ((13, 1), (12, 2), (13, 2), (11, 3), (12, 3), (11, 4)), "cinghiale": ((11, 2), (12, 2), (13, 2), (10, 3), (11, 3), (12, 3), (13, 3), (11, 4), (13, 4))}[tag]:
            s.px(x, y, {"coniglio": (132, 96, 66), "penna": (84, 112, 148), "cinghiale": (70, 54, 46)}[tag])
    s.outline((62, 44, 28) if not cloth else (40, 40, 40))
    return s


def coniglio_agrodolce():
    """Rabbit sweet and sour: olives, capers, raisins, a shine of vinegar and sugar."""
    def extra(s):
        s.rect(4, 7, 7, 8, (170, 96, 54)); s.rect(9, 6, 11, 8, (184, 108, 62)); s.px(5, 7, (214, 144, 92)); s.px(10, 6, (214, 144, 92))
        for x, y, c in ((8, 7, (92, 118, 52)), (12, 8, (92, 118, 52)), (3, 8, (74, 98, 44)), (8, 9, (60, 44, 60)), (6, 9, (60, 44, 60)), (11, 9, (112, 134, 66))):
            s.px(x, y, c)
    return bowl((152, 78, 42), extra)


def tordi_umido():
    """Small birds stewed with onion and bay."""
    def extra(s):
        for x in (4, 7, 10):
            s.px(x, 7, (150, 92, 54)); s.px(x + 1, 7, (174, 112, 68)); s.px(x, 8, (126, 74, 44)); s.px(x + 1, 8, (150, 92, 54))
        s.px(6, 8, (88, 122, 66)); s.px(12, 7, (88, 122, 66)); s.px(12, 9, (238, 222, 180)); s.px(3, 9, (238, 222, 180))
    return bowl((128, 70, 40), extra)


def busiate_cinghiale():
    """Busiate with a dark sauce that has been on the fire since the morning."""
    def extra(s):
        for x in range(3, 13):
            if x % 2 == 0:
                s.px(x, 8, (236, 206, 110)); s.px(x + 1, 7, (226, 196, 100))
        for x, y in ((4, 7), (7, 8), (9, 7), (11, 8), (6, 6), (10, 6)):
            s.px(x, y, (98, 46, 32))
        s.px(8, 6, (250, 244, 226)); s.px(7, 6, (250, 244, 226))
    return bowl((132, 52, 36), extra)


def fischietto_corno():
    """The whistle for the dog, of horn, on its cord."""
    s = Sprite(2963)
    for k in range(6):
        s.px(5 + k, 10 - k, (214, 190, 142)); s.px(6 + k, 10 - k, (178, 150, 104)); s.px(5 + k, 9 - k, (240, 222, 184))
    s.px(4, 11, (120, 92, 58)); s.px(5, 11, (120, 92, 58)); s.px(4, 10, (120, 92, 58)); s.px(8, 7, (52, 36, 26))
    for x, y in ((11, 4), (12, 3), (13, 4), (13, 5), (12, 6), (13, 7), (13, 8), (12, 9), (11, 10), (10, 11), (9, 12), (8, 12)):
        s.px(x, y, (142, 44, 36))
    s.outline((54, 40, 28))
    return s


def termos():
    """The flask of the coffee: green enamel, a steel cup for a lid, a strap."""
    s = Sprite(2964)
    s.rect(5, 5, 10, 14, (62, 104, 76)); s.rect(5, 5, 6, 14, (92, 142, 104)); s.rect(10, 5, 10, 14, (44, 78, 56))
    s.rect(5, 1, 10, 4, (186, 192, 196)); s.rect(5, 1, 6, 4, (226, 230, 232)); s.rect(10, 1, 10, 4, (142, 148, 152))
    s.rect(5, 9, 10, 9, (214, 204, 176)); s.rect(11, 5, 12, 5, (120, 82, 50)); s.rect(12, 6, 12, 11, (120, 82, 50)); s.px(11, 12, (120, 82, 50))
    s.outline((30, 40, 36))
    return s


def richiamo_vietato():
    """The box that says what a quail says: a loudspeaker, a red light, a wire."""
    s = Sprite(2965)
    s.rect(2, 5, 12, 13, (84, 92, 66)); s.rect(2, 5, 12, 6, (112, 122, 88)); s.rect(2, 12, 12, 13, (60, 66, 48))
    s.ellipse(6, 9.4, 2.9, 2.9, (40, 44, 36)); s.ellipse(6, 9.4, 1.7, 1.7, (108, 114, 98)); s.px(6, 9, (30, 32, 28))
    s.px(10, 8, (226, 74, 58)); s.px(11, 8, (226, 74, 58)); s.px(10, 11, (176, 182, 170)); s.px(11, 11, (176, 182, 170))
    s.px(13, 10, (150, 44, 36)); s.px(14, 9, (150, 44, 36)); s.px(14, 8, (150, 44, 36)); s.px(13, 7, (150, 44, 36))
    s.outline((34, 36, 28))
    return s


def busiate_secche():
    """Dry busiate, a handful of twisted pasta."""
    s = Sprite(62)
    for k, (x0, y0, dx, dy) in enumerate(((3, 12, 1, -0.75), (5, 13, 0.8, -1), (2, 9, 1, -0.45), (7, 13, 0.6, -1))):
        for t in range(11):
            x, y = round(x0 + dx * t), round(y0 + dy * t)
            s.px(x, y, (244, 214, 138) if (t + k) % 3 else (206, 164, 84))
            s.px(x, y + 1, (226, 188, 108) if (t + k) % 3 != 1 else (190, 146, 70))
    s.rect(6, 8, 9, 9, (176, 52, 44))
    s.outline()
    return s


def pomodori():
    """Two tomatoes, long and with a tip, as they grow on the dry land about Trapani."""
    s = Sprite(63)
    s.ellipse(5.5, 9.5, 3.8, 4.6, (206, 44, 32))
    s.ellipse(10.8, 8.2, 3.6, 4.4, (222, 60, 40))
    for x, y in ((5, 4), (4, 5), (6, 5), (5, 5), (11, 3), (10, 4), (12, 4), (11, 4)):
        s.px(x, y, (70, 128, 54))
    s.px(5, 14, (168, 30, 24)); s.px(11, 13, (176, 36, 28))
    s.px(4, 8, (246, 148, 120)); s.px(9, 6, (250, 160, 130)); s.px(4, 7, (240, 120, 96))
    s.outline((62, 16, 14))
    return s


def olio_nuovo():
    """A tin of new oil, green as it comes from the mill, with a branch of olive on it."""
    s = Sprite(81)
    s.rect(4, 4, 11, 14, (74, 112, 58))
    for y in range(4, 15):
        s.px(4, y, (104, 146, 82)); s.px(11, y, (52, 82, 42))
    s.rect(5, 6, 10, 12, (240, 228, 184))
    for x, y in ((6, 11), (7, 10), (8, 9), (9, 8)):
        s.px(x, y, (112, 92, 52))
    for x, y in ((6, 9), (7, 8), (9, 10), (8, 11), (10, 7)):
        s.px(x, y, (92, 124, 52))
    s.px(9, 9, (62, 58, 84)); s.px(7, 11, (62, 58, 84))
    s.rect(6, 2, 8, 3, (206, 170, 62)); s.px(6, 2, (240, 212, 116))
    s.outline((30, 44, 26))
    return s


def melone_giallo():
    """The yellow melon of the dry fields, that keeps until Christmas: long, wrinkled, with its stalk."""
    s = Sprite(82)
    s.ellipse(8, 9, 6.6, 5.2, (240, 196, 46))
    for k in range(4):
        for x in range(3, 14):
            y = 5 + k * 2 + (1 if (x + k) % 5 == 0 else 0)
            if s.get(x, y)[3] and (x + k * 2) % 3:
                s.px(x, y, (208, 154, 30))
    for x, y in ((4, 7), (5, 6), (6, 6)):
        s.px(x, y, (255, 236, 150))
    s.px(13, 5, (112, 128, 54)); s.px(14, 4, (92, 106, 44)); s.px(14, 3, (92, 106, 44))
    s.outline((94, 66, 14))
    return s


def capperi():
    """A jar of capers under salt, a cloth over the lid."""
    s = Sprite(83)
    s.rect(3, 6, 12, 14, (214, 226, 222))
    for y in range(7, 14):
        for x in range(4, 12):
            s.px(x, y, (84, 104, 50) if (x * 3 + y * 5) % 7 < 3 else (118, 138, 70) if (x + y) % 3 else (246, 248, 246))
    for y in range(7, 13):
        s.px(3, y, (240, 248, 246))
    s.rect(3, 3, 12, 5, (196, 62, 52))
    for x in range(3, 13, 2):
        s.px(x, 3, (244, 236, 222)); s.px(x + 1, 4, (244, 236, 222)); s.px(x, 5, (244, 236, 222))
    s.outline((48, 50, 44))
    return s


def arance():
    """Two oranges and a leaf."""
    s = Sprite(84)
    s.ellipse(10.2, 7, 4.2, 4.2, (232, 126, 28))
    s.ellipse(5.8, 10, 4.6, 4.6, (244, 142, 36))
    s.px(4, 8, (255, 206, 134)); s.px(5, 7, (255, 194, 112)); s.px(9, 5, (252, 186, 104))
    for x, y in ((5, 11), (8, 12), (12, 8), (3, 11)):
        s.px(x, y, (214, 108, 20))
    for x, y in ((11, 2), (12, 2), (13, 1), (12, 1), (13, 2)):
        s.px(x, y, (74, 126, 50))
    s.outline((96, 44, 10))
    return s


def mostarda():
    """The sweet of the grape harvest: must boiled with flour and cinnamon, dried in its mould of a fish, almonds on it."""
    s = Sprite(85)
    s.ellipse(7, 8.6, 5.6, 4.2, (124, 58, 44))
    for x, y in ((12, 5), (13, 4), (13, 5), (12, 6), (12, 10), (13, 11), (13, 12), (12, 11), (13, 6), (13, 10), (12, 7), (12, 9), (12, 8)):
        s.px(x, y, (108, 48, 36))
    for x, y in ((6, 7), (8, 6), (8, 9), (6, 10), (10, 8)):
        s.px(x, y, (224, 178, 116)); s.px(x + 1, y, (190, 138, 82))
    s.px(3, 8, (250, 236, 206)); s.px(4, 6, (164, 88, 66)); s.px(5, 5, (170, 96, 72))
    s.outline((52, 22, 18))
    return s


def mortaio_marmo():
    """A mortar of the marble of Custonaci with its pestle of wood: for the garlic of the pesto."""
    s = Sprite(86)
    for y in range(6, 14):
        w = 5.8 - (0.5 if y > 10 else 0) - (1.2 if y > 12 else 0)
        for x in range(16):
            if abs(x + 0.5 - 7.5) <= w:
                s.px(x, y, mul((236, 226, 206), 1.08 - 0.04 * (x - 2) - 0.02 * (y - 6)))
    for x, y in ((3, 8), (4, 9), (5, 9), (8, 8), (9, 9), (10, 11), (6, 12), (11, 7)):
        s.px(x, y, (196, 172, 138))
    s.ellipse(7.5, 6, 5.2, 1.7, (150, 134, 112))
    for x, y in ((8, 5), (9, 4), (10, 3), (11, 2), (12, 1), (9, 5), (10, 4), (11, 3), (12, 2), (13, 1)):
        s.px(x, y, (176, 116, 62))
    s.outline((78, 66, 52))
    return s


def mandorle():
    s = Sprite(64)
    for cx, cy in ((5, 6), (10.6, 7), (7.4, 11.2)):
        s.ellipse(cx, cy, 2.9, 3.6, (178, 114, 60))
        for k in range(3):
            s.px(round(cx - 1.4 + k * 1.2), round(cy + (k % 2)), (138, 82, 40))
        s.px(round(cx - 1), round(cy - 2), (214, 158, 100))
    s.outline()
    return s


def ricotta():
    """Ricotta in its little basket of rushes."""
    s = Sprite(65)
    s.ellipse(8, 7, 5.2, 3.6, (250, 248, 240))
    for y in range(8, 14):
        w = 5 - (y - 8) // 2
        for x in range(8 - w, 8 + w):
            s.px(x, y, (196, 156, 92) if (x + y) % 2 else (162, 120, 62))
    for x in range(3, 13):
        s.px(x, 8, (214, 176, 112))
    s.px(6, 5, (255, 255, 255)); s.px(7, 5, (255, 255, 255))
    s.outline()
    return s


def caffe_macinato():
    """Ground coffee in a tin."""
    s = Sprite(66)
    s.rect(4, 5, 11, 14, (166, 44, 38))
    s.rect(4, 5, 5, 14, (204, 78, 64))
    s.rect(11, 5, 11, 14, (126, 30, 28))
    s.rect(4, 8, 11, 10, (240, 224, 186))
    s.ellipse(8, 5, 4, 1.8, (74, 44, 28))
    for x, y in ((6, 4), (9, 5), (8, 4)):
        s.px(x, y, (112, 70, 44))
    s.px(7, 9, (92, 54, 32)); s.px(8, 9, (92, 54, 32)); s.px(8, 8, (92, 54, 32))
    s.outline()
    return s


def basilico():
    """A sprig of basil, the large leaves of the pots on the balconies."""
    s = Sprite(68)
    for x, y in ((8, 14), (8, 13), (8, 12), (7, 11), (8, 10), (8, 9), (7, 8)):
        s.px(x, y, (96, 138, 64))
    for cx, cy, rx, ry, c in ((4.6, 9.6, 3.0, 2.0, (62, 128, 50)), (11.6, 9.0, 3.0, 2.0, (52, 112, 44)), (5.4, 5.4, 2.8, 2.2, (84, 152, 62)), (10.4, 4.8, 2.8, 2.2, (74, 142, 56)), (8, 2.9, 2.0, 1.7, (112, 178, 78))):
        s.ellipse(cx, cy, rx, ry, c)
        s.px(round(cx - 0.6), round(cy - 0.6), mul(c, 1.28))
    s.outline((24, 48, 24))
    return s


def cuscusu_crudo():
    """Semolina worked into grains, in its bowl of clay."""
    s = Sprite(67)
    s.ellipse(8, 7.4, 6, 3.4, (240, 208, 112))
    for k in range(26):
        x, y = s.rng.randint(3, 12), s.rng.randint(5, 9)
        if s.get(x, y)[3]:
            s.px(x, y, (252, 230, 152) if k % 2 else (206, 166, 72))
    for y in range(9, 14):
        w = 6 - (y - 9)
        for x in range(8 - w, 8 + w):
            s.px(x, y, (190, 98, 58) if x > 5 else (216, 130, 84))
    for x in range(2, 14, 2):
        s.px(x, 9, (236, 226, 200))
    s.outline()
    return s


def brioche():
    """The brioche col tuppo: the round of soft dough and the little head on top, brown and shining."""
    s = Sprite(41)
    s.ellipse(8, 10.5, 6.5, 4.2, (206, 132, 56))
    s.ellipse(8, 5.6, 3.2, 2.8, (190, 116, 44))
    s.speckle((236, 186, 110), 10, lambda x, y: y < 9)
    s.outline((86, 46, 16))
    return s


def cornetto():
    """The winter cornetto, curved, with its layers and the sugar."""
    s = Sprite(42)
    for k, (cx, cy, r) in enumerate(((3.5, 10, 2.2), (6, 8.6, 2.8), (8.5, 8, 3.1), (11, 8.6, 2.8), (13, 10, 2.2))):
        s.ellipse(cx, cy, r, r * 0.9, (214, 150, 70) if k % 2 else (196, 128, 52))
    s.speckle((250, 246, 236), 14)
    s.outline((92, 52, 20))
    return s


def scursunera():
    """The scursunera of Trapani: granita of jasmine and cinnamon, white with the brown of the spice, in its glass."""
    s = Sprite(43)
    s.rect(4, 6, 11, 14, (214, 230, 238))
    s.rect(5, 7, 10, 13, (244, 240, 226))
    s.ellipse(8, 5.5, 4.4, 2.4, (246, 242, 230))
    s.speckle((150, 96, 52), 12, lambda x, y: y < 12)
    s.px(10, 3, (246, 246, 240))
    s.px(11, 2, (246, 246, 240))
    s.px(9, 3, (120, 170, 90))
    s.outline((70, 80, 90))
    return s


def pupo_zucchero():
    """The sugar doll of the Dead: a knight in his colours, white sugar under the paint, gold on the helmet."""
    s = Sprite(44)
    s.rect(6, 2, 9, 4, (226, 178, 60))
    s.rect(6, 5, 9, 7, (246, 230, 210))
    s.rect(5, 8, 10, 11, (210, 58, 58))
    s.rect(5, 12, 10, 14, (58, 110, 192))
    s.rect(3, 8, 4, 12, (246, 240, 228))
    s.rect(11, 6, 11, 13, (200, 200, 210))
    s.outline((70, 40, 40))
    return s


def frutta_martorana():
    """Fruit of almond paste, painted by hand: an orange, a pear, a fig with its leaf."""
    s = Sprite(45)
    s.ellipse(5.5, 10, 3.6, 3.6, (240, 140, 36))
    s.ellipse(11, 9, 2.8, 3.8, (214, 196, 70))
    s.ellipse(9, 13.2, 2.4, 2.2, (110, 60, 96))
    s.rect(11, 4, 11, 5, (90, 120, 50))
    s.px(12, 4, (120, 160, 70))
    s.outline((80, 50, 30))
    return s


def buccellato():
    """The buccellato of Christmas: a ring of shortcrust full of figs, cut and decorated, with the sugar and the colours on top."""
    s = Sprite(46)
    s.ellipse(8, 9, 7, 5, (214, 150, 72))
    s.ellipse(8, 9, 3.2, 2.2, (0, 0, 0, 0), shade=False)
    for y in range(16):
        for x in range(16):
            dx, dy = (x + 0.5 - 8) / 3.2, (y + 0.5 - 9) / 2.2
            if dx * dx + dy * dy <= 1:
                s.img.putpixel((x, y), (0, 0, 0, 0))
    s.speckle((110, 64, 40), 12)
    s.speckle((250, 246, 236), 8)
    for x, y, c in ((4, 6, (210, 50, 60)), (11, 6, (90, 160, 70)), (13, 10, (210, 50, 60)), (3, 11, (90, 160, 70))):
        s.px(x, y, c)
    s.outline((90, 50, 20))
    return s


def corallo_grezzo():
    """A branch of red coral as it comes from the sea, rough and still unpolished."""
    s = Sprite(51)
    red = (196, 46, 52)
    for (x0, y0, x1, y1) in ((7, 15, 7, 7), (7, 9, 4, 4), (7, 8, 10, 3), (9, 5, 12, 2), (5, 6, 3, 2), (7, 11, 11, 9)):
        steps = max(abs(x1 - x0), abs(y1 - y0)) + 1
        for k in range(steps):
            x = round(x0 + (x1 - x0) * k / max(1, steps - 1))
            y = round(y0 + (y1 - y0) * k / max(1, steps - 1))
            s.px(x, y, red)
            s.px(x + 1, y, mul(red, 0.82))
    s.speckle((240, 110, 100), 8)
    s.outline((80, 20, 24))
    return s


def lamina_rame():
    """The plate of gilded copper with the seven holes where the coral will go, set from behind."""
    s = Sprite(52)
    s.ellipse(8, 8, 7, 7, (214, 170, 66))
    for (cx, cy) in ((8, 8), (8, 4), (11, 6), (11, 10), (8, 12), (5, 10), (5, 6)):
        s.px(cx, cy, (60, 36, 16))
    s.outline((110, 76, 22))
    return s


def ciondolo_corallo():
    """The pendant of the retroincastro: a flower of red coral in gold, its little ring on top."""
    s = Sprite(53)
    s.ellipse(8, 9.5, 6, 6, (218, 172, 70))
    for (cx, cy) in ((8, 9), (8, 6), (10, 8), (10, 11), (8, 12), (6, 11), (6, 8)):
        s.px(cx, cy, (206, 44, 50))
    s.px(8, 9, (240, 110, 100))
    for (x, y) in ((7, 2), (8, 2), (9, 2), (7, 3), (9, 3)):
        s.px(x, y, (200, 160, 60))
    s.outline((100, 60, 20))
    return s


def fotocamera():
    """The camera of the journalists and the investigators (phase 16): a compact body, the lens, the flash, the strap."""
    s = Sprite(61)
    s.rect(2, 5, 13, 12, (52, 54, 60))          # body
    s.rect(2, 5, 13, 6, (72, 74, 82))           # top plate
    s.rect(3, 4, 5, 4, (40, 42, 48))            # shutter
    s.rect(10, 4, 12, 4, (210, 214, 220))       # flash
    s.ellipse(8, 9, 3.2, 3.2, (30, 32, 38), shade=False)   # lens ring
    s.ellipse(8, 9, 2.2, 2.2, (70, 110, 150))   # glass
    s.px(7, 8, (200, 230, 250))                 # glint
    s.rect(1, 7, 1, 10, (120, 80, 50))          # strap
    s.rect(14, 7, 14, 10, (120, 80, 50))
    s.outline((16, 18, 22))
    return s


def foto():
    """A printed photo: white border, a view of the sea and a house."""
    s = Sprite(62)
    s.rect(2, 3, 13, 13, (246, 244, 236))
    for y in range(4, 13):
        c = (110, 170, 220) if y < 8 else (220, 200, 160) if y < 10 else (60, 110, 160)
        s.rect(3, y, 12, y, c)
    s.rect(5, 7, 8, 9, (236, 220, 190)); s.px(6, 6, (180, 100, 70)); s.px(7, 6, (180, 100, 70))
    s.outline((60, 56, 50))
    return s


def muddica():
    """A paper cartoccio of muddica atturrata, its mouth open: the back of the paper stands up behind a heap of golden crumbs, the bottom twisted shut."""
    s = Sprite(91)
    paper, fold, shadow = (232, 214, 176), (214, 192, 150), (190, 166, 124)
    for y in range(3, 7):                                   # the back of the paper, above the crumbs
        for x in range(3 + (6 - y) // 2, 13 - (6 - y) // 2):
            s.px(x, y, paper if (x + y) % 4 else fold)
    for y in range(6, 15):                                  # the cone, wide at the mouth, twisted at the bottom
        half = 6 - (y - 6) * 5 // 8
        for x in range(8 - half, 8 + half):
            s.px(x, y, shadow if x >= 8 + half - 2 else fold if (x - y) % 5 == 0 else paper)
    s.px(7, 15, shadow); s.px(8, 15, fold)
    crumbs = [(222, 166, 80), (240, 198, 112), (196, 132, 56), (166, 102, 42), (230, 182, 96)]
    for y in range(4, 9):                                   # the heap, round on top
        w = (0, 3, 5, 6, 6)[y - 4]
        for x in range(8 - w, 8 + w):
            s.px(x, y, crumbs[(x * 7 + y * 13 + x * y) % 5])
    for x, y in ((4, 9), (11, 9), (12, 8), (3, 8)):
        s.px(x, y, crumbs[(x + y) % 5])
    s.outline()
    return s


def pasta_muddica():
    """Busiate with the muddica on top, the cheese of the poor, and a leaf of parsley."""
    def extra(s):
        for x in range(3, 13):
            if x % 2 == 0:
                s.px(x, 8, (240, 214, 120))
                s.px(x + 1, 7, (230, 200, 104))
        s.speckle((206, 146, 64), 34, lambda x, y: 6 <= y <= 9)
        s.speckle((170, 108, 44), 14, lambda x, y: 6 <= y <= 9)
        s.px(7, 7, (70, 150, 60)); s.px(8, 7, (88, 168, 70))
    return bowl((232, 196, 112), extra)


def cuoppu_panelle():
    """The cuoppo of panelle: a cone of brown paper and the square golden fritters sticking out of it."""
    s = Sprite(93)
    for y in range(7, 16):
        w = (16.2 - y) * 0.55
        for x in range(16):
            if abs(x + 0.5 - 8) <= w:
                s.px(x, y, mul((184, 138, 88), 1.05 - 0.05 * (x - 4) / 2) if (x + y) % 6 else (156, 112, 68))
    fried = [(226, 176, 74), (242, 207, 122), (184, 130, 46)]
    for (x0, y0) in ((4, 4), (7, 3), (9, 5), (5, 6), (8, 6)):
        for dy in range(3):
            for dx in range(3):
                s.px(x0 + dx, y0 + dy, fried[(dx + dy * 2 + x0) % 3])
    s.px(11, 4, (242, 220, 74)); s.px(12, 4, (242, 220, 74)); s.px(11, 5, (220, 196, 60))
    s.outline((80, 52, 28))
    return s


def caldo_freddo():
    """The caldo freddo in its glass: pink sponge at the bottom, white ice cream, the dark chocolate on top, a wafer."""
    s = Sprite(94)
    for y in range(4, 12):
        for x in range(4, 12):
            s.px(x, y, (232, 164, 160) if y >= 10 else (246, 240, 226) if y >= 6 else (90, 52, 36))
    for y in range(4, 12):
        s.px(3, y, (214, 230, 238)); s.px(12, y, (200, 218, 228))
    s.rect(7, 12, 8, 13, (200, 218, 228))
    s.rect(5, 14, 10, 14, (190, 210, 222))
    for x in range(5, 11):
        s.px(x, 3, (74, 42, 28))
    s.px(10, 1, (217, 168, 90)); s.px(10, 2, (217, 168, 90)); s.px(11, 2, (200, 150, 74))
    s.outline((60, 50, 50))
    return s


def guanti_lavoro():
    """The work glove of the collection crew (phase 19 [UL-3]), the palm towards whoever looks: grey knit fingers, the palm dipped in black rubber,
    the thumb out to the side, an orange band at the cuff."""
    s = Sprite(95)
    knit, rubber, band = (190, 194, 202), (48, 52, 58), (232, 106, 26)
    for k, top in enumerate((4, 2, 3, 5)):  # four fingers two pixels wide, the left column of each a shade darker
        for y in range(top, 8):
            s.px(3 + 2 * k, y, mul(knit, 0.82))
            s.px(4 + 2 * k, y, knit)
    for y in range(8, 13):  # the palm, rubber from the second row
        for x in range(3, 11):
            s.px(x, y, mul(knit, 0.95) if y == 8 else mul(rubber, 1.0 + 0.08 * ((x + y) % 2)))
    for x, y in ((11, 10), (11, 11), (12, 9), (12, 10), (13, 8), (13, 9)):  # the thumb
        s.px(x, y, rubber if y >= 10 else knit)
    for x in range(3, 11):  # the cuff
        s.px(x, 13, band)
        s.px(x, 14, mul(band, 0.82))
    s.outline((30, 32, 36))
    return s


def tanica_acqua():
    """The jerrycan full of water from the tanker (phase 19 [UL-7]): white plastic, the handle on top, the blue cap, the water seen through the side."""
    s = Sprite(96)
    plastic, water, cap = (233, 230, 218), (150, 196, 232), (47, 109, 181)
    for y in range(5, 15):
        for x in range(3, 13):
            s.px(x, y, mul(water, 0.96 + 0.04 * ((x + y) % 2)) if y >= 8 and 4 <= x <= 11 else mul(plastic, 1.0 - 0.06 * (x == 12)))
    for x in range(5, 11):
        s.px(x, 2, mul(plastic, 0.92))
    for y in (3, 4):
        s.px(5, y, mul(plastic, 0.92)); s.px(10, y, mul(plastic, 0.92))
    s.rect(11, 3, 12, 4, cap)
    for y in (9, 12):
        for x in range(4, 12):
            s.px(x, y, mul(water, 0.82))
    s.outline((70, 70, 66))
    return s


def secchio_bitume():
    """The bucket of hot asphalt of the road crew (phase 19 [UL-43]): battered steel, the arc of the handle, the black mass over the rim, a wisp of steam."""
    s = Sprite(103)
    steel, tar = (146, 152, 156), (28, 28, 30)
    for y in range(7, 15):
        for x in range(3 + (y - 7) // 3, 13 - (y - 7) // 3):
            s.px(x, y, mul(steel, 1.0 - 0.12 * (x > 10) + 0.06 * (x == 5)))
    for x in range(3, 13):
        s.px(x, 7, mul(steel, 1.14))
        s.px(x, 6, tar if x not in (3, 12) else mul(steel, 1.14))
    for x in range(5, 11):
        s.px(x, 5, mul(tar, 1.5 if x % 2 else 1.0))
    for x, y in ((3, 5), (3, 4), (4, 3), (5, 2), (6, 1), (7, 1), (8, 1), (9, 1), (10, 2), (11, 3), (12, 4), (12, 5)):
        s.px(x, y, (74, 78, 82))
    s.outline((40, 42, 46))
    return s


def rullo_asfalto():
    """The hand roller of the road crew (phase 19 [UL-43]): the steel drum black with tar, its fork, the long handle with the orange grip."""
    s = Sprite(104)
    drum, fork, grip = (120, 126, 130), (70, 74, 78), (232, 106, 26)
    for k in range(9):  # the handle, from the drum up to the right
        s.px(6 + k, 9 - k, grip if k > 5 else fork)
        s.px(7 + k if k < 8 else 14, 9 - k, mul(grip, 0.85) if k > 5 else mul(fork, 0.85))
    for y in range(9, 15):
        for x in range(1, 9):
            s.px(x, y, mul(drum, 1.12 if y == 10 else 0.82 if y > 12 else 1.0))
    for x in (2, 5, 7):
        s.px(x, 13, (34, 34, 36))
        s.px(x + 1, 12, (34, 34, 36))
    s.outline((36, 38, 42))
    return s


def fischietto():
    """The pea whistle of the officers (phase 19 [UL-44]): chromed metal, the slot, the ball inside, the ring and its blue cord."""
    s = Sprite(106)
    chrome, dark = (196, 202, 208), (60, 64, 70)
    for y in range(6, 14):
        for x in range(1, 10):
            if math.hypot(x - 5, y - 9.6) < 4.2:
                s.px(x, y, mul(chrome, 1.14 if x + y < 13 else 0.86 if x + y > 17 else 1.0))
    for y in range(6, 9):
        for x in range(6, 15):
            s.px(x, y, mul(chrome, 1.16 if y == 6 else 0.92))
    for x in (8, 9):
        s.px(x, 6, dark)
        s.px(x, 7, dark)
    for x, y in ((5, 9), (4, 10), (5, 10)):
        s.px(x, y, (176, 60, 44))
    for x, y in ((2, 5), (1, 4), (1, 3), (2, 2), (3, 1), (4, 1), (5, 2)):
        s.px(x, y, (46, 92, 160))
    s.outline((44, 48, 54))
    return s


def blocchetto_verbali():
    """The ticket book of the officers (phase 19 [UL-44]): the pad with its blue band, the printed lines, the carbon pink of the second sheet, the pen."""
    s = Sprite(107)
    for y in range(2, 15):
        for x in range(3, 12):
            s.px(x, y, (246, 246, 240))
    for y in range(3, 15):
        s.px(12, y, (236, 176, 182))
    for x in range(3, 12):
        s.px(x, 2, (46, 92, 160))
        s.px(x, 3, (46, 92, 160))
    for y in (6, 8, 10):
        for x in range(4, 11 if y != 10 else 8):
            s.px(x, y, (130, 136, 146))
    for x in range(8, 11):
        s.px(x, 12, (176, 60, 44))
    for k in range(6):
        s.px(13 - k // 3, 5 + k, (34, 40, 60))
    s.outline((70, 74, 82))
    return s


def paletta_moviere():
    """The paddle of the flagman (phase 19 [UL-19]): the green disc with its white rim, the red of the other side peeping out, the wooden handle."""
    s = Sprite(108)
    for y in range(0, 12):
        for x in range(0, 14):
            d, e = math.hypot(x - 5.4, y - 5.4), math.hypot(x - 7.0, y - 5.4)
            if d < 5.5:
                s.px(x, y, (236, 236, 230) if d > 4.3 else mul((34, 150, 78), 1.1 if x + y < 10 else 0.94))
            elif e < 5.5:
                s.px(x, y, (190, 44, 36))
    for k in range(6):
        for w in range(2):
            s.px(8 + k + w, 10 + k, (178, 132, 78) if w == 0 else (140, 98, 54))
    s.outline((40, 44, 40))
    return s


def lampadina():
    """The bulb of a street lamp (phase 19 [UL-43]): the frosted globe with its shine, the brass screw below."""
    s = Sprite(105)
    glass, shine, brass = (244, 236, 206), (255, 255, 246), (190, 150, 70)
    for y in range(1, 10):
        for x in range(3, 13):
            if math.hypot(x - 7.5, y - 5.2) < 4.7:
                s.px(x, y, mul(glass, 1.0 - 0.05 * max(0, x + y - 13)))
    for x, y in ((5, 3), (6, 2), (5, 4)):
        s.px(x, y, shine)
    for y in range(10, 14):
        for x in range(6, 10):
            s.px(x, y, mul(brass, 1.12 if y % 2 else 0.84))
    s.px(7, 14, (60, 60, 64)); s.px(8, 14, (60, 60, 64))
    s.outline((92, 86, 70))
    return s


def tanica_benzina():
    """The can of petrol (phase 19 [UL-21]): red steel, the three stamped ribs, the handle on top, the yellow spout cap."""
    s = Sprite(97)
    red, dark, cap = (190, 44, 38), (150, 32, 28), (232, 196, 60)
    for y in range(5, 15):
        for x in range(3, 13):
            s.px(x, y, mul(red, 1.0 - 0.07 * (x == 12) + 0.05 * (x == 3)))
    for y in range(6, 14):
        for x in (5, 8, 11):
            s.px(x, y, dark)
    for x in range(5, 11):
        s.px(x, 2, mul(red, 0.9))
    for y in (3, 4):
        s.px(5, y, mul(red, 0.9)); s.px(10, y, mul(red, 0.9))
    s.rect(11, 3, 12, 4, cap)
    s.outline((60, 20, 18))
    return s


def foglio_rosa():
    """The learner permit (phase 19 [UL-22]): a pink sheet folded once, the photograph in the corner, the lines of writing and the round stamp."""
    s = Sprite(98)
    pink, line, fold = (240, 186, 198), (176, 118, 132), (214, 156, 170)
    for y in range(2, 15):
        for x in range(2, 14):
            s.px(x, y, mul(pink, 1.0 - 0.05 * (x == 13) + 0.03 * ((x + y) % 2 == 0)))
    for y in range(2, 15):
        s.px(8, y, fold)
    s.rect(3, 4, 5, 7, (120, 128, 140))
    s.px(4, 5, (226, 190, 160)); s.px(4, 6, (90, 70, 60))
    for y in (9, 11, 13):
        for x in range(3, 8):
            s.px(x, y, line)
    for y in (4, 6, 8, 10):
        for x in range(9, 13):
            s.px(x, y, line)
    for x, y in ((10, 11), (11, 11), (12, 12), (9, 12), (10, 13), (11, 13), (9, 12), (12, 12)):
        s.px(x, y, (60, 96, 170))
    s.outline((120, 70, 84))
    return s


def patente_guida():
    """The driving licence card (phase 19 [UL-22]): pink plastic with rounded corners, the blue corner with the country letter, the photograph and the lines."""
    s = Sprite(99)
    pink, edge, line = (236, 176, 196), (204, 140, 166), (150, 96, 120)
    for y in range(4, 13):
        for x in range(1, 15):
            if (x, y) in ((1, 4), (14, 4), (1, 12), (14, 12)):
                continue
            s.px(x, y, mul(pink, 1.0 + 0.04 * ((x * 3 + y) % 5 == 0)))
    s.rect(2, 5, 4, 7, (40, 72, 160))
    s.px(3, 6, (240, 210, 70))
    s.rect(2, 8, 4, 11, (120, 128, 140))
    s.px(3, 9, (226, 190, 160)); s.px(3, 10, (90, 70, 60))
    for y in (6, 8, 10):
        for x in range(6, 13 if y != 10 else 11):
            s.px(x, y, line)
    for x in range(1, 15):
        s.px(x, 12, edge) if 1 < x < 14 else None
    s.outline((110, 60, 84))
    return s


def constatazione_amichevole():
    """The friendly accident report (phase 19 [UL-24]): the white sheet, the blue column of vehicle A and the yellow one of vehicle B, the boxes of the
    circumstances in the middle with one ticked, the little drawing of the two cars at the bottom."""
    s = Sprite(100)
    paper, blue, yellow, line = (240, 240, 234), (92, 130, 200), (236, 200, 70), (150, 150, 150)
    for y in range(1, 15):
        for x in range(3, 13):
            s.px(x, y, paper)
    for y in range(1, 11):
        s.px(3, y, blue); s.px(4, y, mul(blue, 1.1))
        s.px(11, y, mul(yellow, 1.05)); s.px(12, y, yellow)
    for y in range(2, 10, 2):
        s.px(6, y, line); s.px(9, y, line)
        s.px(7, y, mul(line, 1.3)); s.px(8, y, mul(line, 1.3))
    s.px(6, 6, (200, 40, 40))
    s.rect(4, 12, 6, 13, blue)
    s.rect(8, 12, 10, 13, yellow)
    s.px(7, 12, (60, 60, 60))
    s.outline((96, 96, 92))
    return s


def tessera_sanitaria():
    """The health card (phase 27 [OS-10]): like no real one, a teal band, a chip, two lines of writing."""
    s = Sprite(271)
    s.rect(1, 4, 14, 12, (226, 238, 240))
    s.rect(1, 4, 14, 6, (42, 142, 150))
    s.rect(2, 5, 6, 5, (214, 240, 240))
    s.rect(3, 8, 5, 10, (220, 186, 96)); s.px(4, 9, (170, 134, 58))
    s.rect(7, 8, 12, 8, (96, 116, 124)); s.rect(7, 10, 11, 10, (140, 158, 164))
    s.px(12, 5, (255, 255, 255)); s.px(11, 5, (255, 255, 255)); s.px(13, 5, (255, 255, 255))
    s.outline((52, 82, 90))
    return s


def scatola_farmacia():
    """The box of the chemist's (phase 27 [OS-11]): white, a green band, the label where the hours are written by hand. No name on it."""
    s = Sprite(272)
    for y in range(3, 6):
        for x in range(3 + (5 - y), 13 - (y - 3) // 2):
            s.px(x, y, (246, 246, 240))
    s.rect(2, 6, 9, 13, (238, 238, 232)); s.rect(10, 6, 13, 13, (206, 210, 206))
    s.rect(2, 7, 9, 8, (56, 158, 96)); s.rect(10, 7, 13, 8, (40, 124, 74))
    s.rect(3, 10, 8, 12, (250, 244, 214)); s.rect(4, 11, 7, 11, (90, 96, 130)); s.px(4, 10, (90, 96, 130)); s.px(6, 12, (90, 96, 130))
    s.outline((82, 98, 90))
    return s


def pacco_consegna():
    """The parcel of a courier round (phase 19 [UL-40]): a box of brown cardboard seen at three quarters, the tape across it, the white label of the address."""
    s = Sprite(102)
    top, left, right = (196, 156, 104), (170, 128, 82), (148, 108, 66)
    for y in range(3, 7):
        for x in range(3 + (6 - y), 13 - (y - 3) // 2):
            s.px(x, y, top)
    for y in range(7, 14):
        for x in range(2, 8):
            s.px(x, y, left)
        for x in range(8, 14):
            s.px(x, y, right)
    for x in range(2, 14):
        s.px(x, 7, (214, 190, 140))
    for y in range(7, 14):
        s.px(7, y, (214, 190, 140))
    for y in range(9, 12):
        for x in range(9, 13):
            s.px(x, y, (240, 240, 236))
    s.px(10, 10, (90, 90, 96)); s.px(11, 10, (90, 90, 96))
    s.outline((92, 64, 36))
    return s


def cartolina_liberty():
    """The postcard of the Liberty walk (phase 19 [UL-36]): a pale palace with its arches and balconies under the blue sky, the white border of a postcard."""
    s = Sprite(101)
    for y in range(3, 13):
        for x in range(1, 15):
            s.px(x, y, (246, 244, 236))
    for y in range(4, 12):
        for x in range(2, 14):
            s.px(x, y, (120, 176, 224) if y < 7 else (232, 214, 172))
    for x in (3, 6, 9, 12):
        s.px(x, 8, (160, 120, 80)); s.px(x, 9, (160, 120, 80))
        s.px(x, 10, (90, 70, 60)); s.px(x, 11, (90, 70, 60))
    for x in range(3, 13):
        s.px(x, 7, (196, 178, 140))
    s.outline((140, 130, 110))
    return s


def cartolina(seed, sky, draw):
    """A postcard with its white border: the sky, and what {@code draw} puts on it."""
    s = Sprite(seed)
    for y in range(3, 13):
        for x in range(1, 15):
            s.px(x, y, (246, 244, 236))
    for y in range(4, 12):
        for x in range(2, 14):
            s.px(x, y, sky)
    draw(s)
    s.outline((140, 130, 110))
    return s


def cartolina_repubblica():
    """The card of the second of June (phase 28 [FA-12]): the flag that waves over a branch of laurel."""
    def draw(s):
        for y in range(5, 9):
            for x in range(4, 13):
                s.px(x, y + (1 if x in (7, 8, 9) else 0), (44, 138, 75) if x < 7 else (242, 240, 232) if x < 10 else (196, 52, 45))
        for x, y in ((3, 11), (4, 10), (5, 11), (6, 10), (7, 11), (8, 10), (9, 11), (10, 10), (11, 11), (12, 10)):
            s.px(x, y, (74, 122, 62))
        s.px(3, 5, (110, 96, 70)); s.px(3, 6, (110, 96, 70)); s.px(3, 7, (110, 96, 70)); s.px(3, 8, (110, 96, 70)); s.px(3, 9, (110, 96, 70)); s.px(3, 10, (110, 96, 70))
    return cartolina(2811, (168, 204, 230), draw)


def cartolina_giuramento():
    """The card of the day of the oath (phase 28 [FA-15]): a row of people in the square, the pole behind them."""
    def draw(s):
        for y in range(9, 12):
            for x in range(2, 14):
                s.px(x, y, (196, 184, 156))
        for x in (3, 5, 7, 9, 11):
            s.px(x, 7, (206, 160, 124)); s.px(x, 8, (92, 104, 66)); s.px(x, 9, (92, 104, 66)); s.px(x, 10, (52, 58, 44))
        for y in range(4, 11):
            s.px(13, y, (230, 230, 226))
        s.px(12, 4, (44, 138, 75)); s.px(11, 4, (242, 240, 232)); s.px(10, 4, (196, 52, 45)); s.px(12, 5, (44, 138, 75)); s.px(11, 5, (242, 240, 232)); s.px(10, 5, (196, 52, 45))
    return cartolina(2812, (176, 206, 226), draw)


def aeroplanino_carta():
    """A sheet folded into an aeroplane (phase 28 [FA-38]): the nose up on the right, the wing in the light and the one in the shade, the keel under them."""
    s = Sprite(2816)
    for y in range(16):
        for x in range(16):
            a, b = x + y - 15, x - y  # across the sheet, and along it towards the nose
            if -12 <= b <= 11 and x + y >= 0:
                wide = (11 - b) * 0.42
                if 0 <= a <= wide and a + abs(b) < 15:
                    s.px(x, y, (252, 250, 242) if a < wide - 1 else (226, 222, 208))
                elif -wide * 0.8 <= a < 0:
                    s.px(x, y, (206, 212, 216) if a > -wide * 0.8 + 1 else (178, 186, 192))
    for k in range(9):
        s.px(3 + k, 12 - k, (150, 158, 166))
    s.px(14, 2, (120, 128, 136))
    return s


def fucile_addestramento():
    """The orange thing one learns to aim with (phase 28 [FA-23]): the stock below on the left, the wooden part, a blue plug at its end above on the right; the short tube one looks through."""
    s = Sprite(2818)
    orange, light, deep, wood = (216, 112, 52), (238, 148, 84), (164, 76, 34), (206, 164, 112)
    for k in range(13):
        x, y = 1 + k, 13 - k
        if k < 4:
            s.px(x, y, orange); s.px(x + 1, y, deep); s.px(x, y + 1, orange); s.px(x + 1, y + 1, deep); s.px(x, y - 1, light)
        elif k < 8:
            s.px(x, y, orange); s.px(x + 1, y, deep); s.px(x, y - 1, light)
        elif k < 11:
            s.px(x, y, wood); s.px(x + 1, y, (176, 134, 86))
        else:
            s.px(x, y, orange)
    s.px(6, 10, deep); s.px(7, 11, deep); s.px(6, 11, deep)
    for k in range(4):
        s.px(4 + k, 7 - k, (52, 60, 68))
    s.px(8, 3, (92, 158, 206))
    s.px(14, 1, (54, 112, 178)); s.px(14, 0, (92, 150, 210)); s.px(15, 0, (54, 112, 178)); s.px(15, 1, (36, 84, 140))
    s.outline((58, 34, 20))
    return s


def marcatore_addestramento():
    """The toy one paints with (phase 29 [AR-39]): the blue body, the bowl full of orange balls on its back, the orange mouth above on the right."""
    s = Sprite(2821)
    blue, light, deep, orange, dark = (63, 134, 201), (122, 178, 226), (40, 92, 146), (240, 122, 30), (44, 48, 54)
    for k in range(9):
        x, y = 2 + k, 12 - k
        for a, b, c in ((0, 0, blue), (1, 0, blue), (0, 1, blue), (1, 1, deep), (0, -1, light)):
            s.px(x + a, y + b, orange if k in (2, 6) and c != light else c)
    for k in range(3):
        s.px(11 + k, 3 - k, orange); s.px(12 + k, 3 - k, orange); s.px(12 + k, 4 - k, (190, 88, 14))
    for a, b in ((4, 13), (5, 13), (5, 14), (6, 14), (9, 9), (10, 10), (10, 9)):
        s.px(a, b, dark)
    for a in range(4):
        for b in range(3):
            s.px(3 + a, 4 + b, orange if (a + b) % 2 else (252, 170, 96))
    s.px(3, 4, (210, 230, 238)); s.px(6, 4, (210, 230, 238)); s.px(6, 7, dark); s.px(5, 7, dark)
    s.outline((24, 34, 52))
    return s


def simulacro_addestramento():
    """The piece of green wood of the pit (phase 29 [AR-38]): its belly with a white band, the throat, the round top."""
    s = Sprite(2822)
    green, light, deep, wood = (94, 124, 70), (132, 162, 100), (62, 84, 46), (195, 154, 98)
    rows = {5: (6, 9), 6: (5, 10), 7: (4, 11), 8: (4, 11), 9: (4, 11), 10: (4, 11), 11: (4, 11), 12: (5, 10), 13: (6, 9)}
    for y, (a, b) in rows.items():
        for x in range(a, b + 1):
            s.px(x, y, (240, 239, 233) if y == 9 else light if x == a + 1 else deep if x == b else green)
    for x in (7, 8):
        s.px(x, 4, (168, 130, 80)); s.px(x, 3, (168, 130, 80))
    for x in range(6, 10):
        s.px(x, 2, wood); s.px(x, 1, (222, 186, 132))
    s.outline((36, 44, 28))
    return s


def arco_laboratorio():
    """The toy bow of the workshop of the young (phase 29 [AR-46]): the bent limb with its red ends and the blue grip, the string, an arrow with a rubber cup laid across it."""
    s = Sprite(2949)
    wood, light, deep, blue, cream, red, yellow, white = (185, 138, 82), (222, 178, 118), (134, 94, 52), (63, 120, 184), (239, 230, 208), (210, 64, 47), (240, 185, 58), (244, 241, 230)
    limb = [(4, 1), (6, 1), (8, 2), (10, 3), (12, 5), (13, 7), (14, 9), (14, 11)]
    for k, (x, y) in enumerate(limb):
        c = red if k in (0, 7) else blue if k in (3, 4) else wood
        for a, b, d in ((0, 0, c), (1, 0, c), (0, 1, deep if c == wood else c), (1, 1, deep if c == wood else c)):
            s.px(x + a, y + b, light if c == wood and (a, b) == (1, 0) else cream if c == blue and (a + b) % 2 else d)
    for k in range(10):
        s.px(4 + k, 2 + k, white)
    for k in range(9):  # the arrow, from the bottom left to the top right
        s.px(3 + k, 12 - k, wood if k % 4 else light)
    for x, y, c in ((2, 13, red), (1, 14, red), (2, 11, yellow), (3, 11, yellow), (4, 13, yellow), (4, 12, red), (12, 3, red), (12, 2, red), (13, 3, red), (13, 2, red), (14, 2, red), (13, 1, red)):
        s.px(x, y, c)
    s.outline((62, 44, 28))
    return s


def freccia_ventosa():
    """Its arrow by itself: three feathers, the shaft, the red rubber cup."""
    s = Sprite(2952)
    wood, light, red, dark, yellow = (185, 138, 82), (222, 178, 118), (210, 64, 47), (150, 38, 28), (240, 185, 58)
    for k in range(9):
        s.px(3 + k, 12 - k, wood if k % 3 else light)
    for x, y, c in ((2, 13, red), (3, 10, yellow), (4, 10, yellow), (3, 11, yellow), (5, 9, yellow), (5, 12, red), (5, 11, red), (4, 12, red), (6, 10, red)):
        s.px(x, y, c)
    for x, y, c in ((11, 3, red), (12, 4, red), (12, 3, red), (12, 2, red), (13, 3, red), (13, 5, dark), (10, 2, dark), (13, 4, red), (11, 2, red), (13, 2, red), (14, 4, dark), (11, 1, dark), (14, 3, red), (12, 1, red)):
        s.px(x, y, c)
    s.outline((62, 44, 28))
    return s


def nastro_zefira():
    """The ribbon of a sailor's cap with the name of the ship (phase 28 [FA-39]): blue, gold where one reads, its two ends hanging."""
    s = Sprite(2817)
    navy, light, gold = (34, 52, 92), (52, 76, 126), (226, 186, 88)
    for x in range(1, 15):
        lift = round(1.4 * ((x - 7.5) / 7) ** 2)
        for y in range(5):
            s.px(x, 4 - lift + y + 1, light if y == 0 else navy)
        if 3 <= x <= 12 and x % 2:
            s.px(x, 7 - lift, gold); s.px(x, 8 - lift - (x % 4 == 1), gold)
    for k, (x0, lean) in enumerate(((3, -0.25), (9, 0.25))):
        for y in range(9, 15):
            for w in range(3):
                x = x0 + w + round(lean * (y - 9))
                if y < 14 or w != 1:
                    s.px(x, y, light if w == 0 else navy)
        s.px(x0 + 1 + round(lean * 3), 12, gold)
    return s


def tessera_operatore():
    """The card of who serves in the civil service (phase 28 [FA-27]): a photograph, a few lines, the band of three colours."""
    s = Sprite(2813)
    for y in range(4, 13):
        for x in range(1, 15):
            s.px(x, y, (240, 242, 240))
    for x in range(1, 15):
        s.px(x, 4, (47, 111, 168)); s.px(x, 5, (47, 111, 168))
        s.px(x, 12, (44, 138, 75) if x < 6 else (242, 240, 232) if x < 10 else (196, 52, 45))
    for y in range(7, 11):
        for x in range(2, 6):
            s.px(x, y, (190, 210, 222))
    s.px(3, 7, (74, 52, 38)); s.px(4, 7, (74, 52, 38)); s.px(3, 8, (206, 160, 124)); s.px(4, 8, (206, 160, 124))
    for x in range(2, 6):
        s.px(x, 10, (47, 111, 168))
    for y, w in ((7, 6), (9, 5), (10, 3)):
        for x in range(7, 7 + w):
            s.px(x, y, (130, 138, 146))
    s.outline((96, 104, 112))
    return s


def attestato(seed, ribbon):
    """A sheet with its frame, some lines and a rosette."""
    s = Sprite(seed)
    for y in range(2, 14):
        for x in range(2, 14):
            s.px(x, y, (248, 244, 230))
    for k in range(2, 14):
        for x, y in ((k, 2), (k, 13), (2, k), (13, k)):
            s.px(x, y, (201, 162, 74))
    for y, a, b in ((4, 5, 11), (6, 4, 12), (7, 4, 12), (9, 4, 8)):
        for x in range(a, b):
            s.px(x, y, (92, 84, 66) if y == 4 else (160, 152, 134))
    for x, y in ((10, 9), (11, 9), (9, 10), (10, 10), (11, 10), (12, 10), (10, 11), (11, 11)):
        s.px(x, y, ribbon)
    s.px(10, 12, ribbon); s.px(12, 12, ribbon)
    s.px(10, 10, (240, 214, 120)); s.px(11, 10, (240, 214, 120))
    s.outline((120, 98, 54))
    return s


def fucile_caccia(old=False):
    """The gun with two barrels (phase 29 [AR-2]): walnut below on the left, the bright action, the two blued barrels above on the right with their bead. {@code old}: that of the grandfather [AR-20], pale and brown."""
    s = Sprite(2951 if old else 2901)
    wood, dark, light, steel, blued, shine = ((136, 92, 56), (92, 58, 34), (176, 130, 84), (156, 152, 134), (78, 62, 52), (122, 102, 84)) if old else ((104, 64, 38), (70, 42, 26), (140, 90, 54), (190, 194, 198), (52, 58, 68), (96, 106, 120))
    for x, y in ((0, 13), (1, 12), (0, 14), (1, 13), (2, 12), (1, 14), (2, 13), (3, 12), (2, 11), (3, 11), (4, 11), (4, 10), (5, 10)):
        s.px(x, y, wood)
    for x, y in ((1, 12), (2, 11), (3, 10), (4, 9)):
        s.px(x, y, light)
    for x, y in ((1, 15), (2, 14), (3, 13), (4, 12), (0, 15)):
        s.px(x, y, dark)
    for x, y in ((5, 9), (6, 9), (6, 8), (5, 10), (7, 8), (6, 10)):
        s.px(x, y, steel)
    s.px(6, 9, (150, 154, 160)); s.px(7, 9, (150, 154, 160)); s.px(6, 11, (120, 124, 130)); s.px(5, 11, (120, 124, 130))
    for k in range(7):
        s.px(7 + k, 7 - k, shine); s.px(8 + k, 7 - k, blued)
        if k < 6:
            s.px(8 + k, 8 - k, (36, 40, 48))
    s.px(8, 8, wood); s.px(9, 7, wood); s.px(9, 8, dark); s.px(10, 7, dark)
    s.px(14, 0, (222, 184, 88)); s.px(15, 0, blued)
    s.outline((30, 24, 22))
    return s


def carabina_tiro():
    """The carbine for paper (phase 29 [AR-2]): sheets of blue and pale wood, a glass over the barrel, a coral red weight at its end."""
    s = Sprite(2902)
    blue, pale, steel, black, coral = (62, 108, 148), (201, 168, 118), (96, 104, 114), (38, 42, 48), (208, 82, 66)
    for x, y in ((0, 13), (1, 12), (2, 11), (0, 14), (1, 13), (3, 10), (4, 9)):
        s.px(x, y, blue)
    for x, y in ((1, 14), (2, 13), (2, 12), (3, 11), (4, 10), (5, 9), (6, 8), (7, 7)):
        s.px(x, y, pale)
    for x, y in ((3, 12), (4, 11), (5, 10), (6, 9), (7, 8), (8, 7), (9, 6)):
        s.px(x, y, blue)
    s.px(5, 12, (110, 74, 46)); s.px(5, 11, (110, 74, 46)); s.px(6, 12, (84, 56, 34)); s.px(7, 10, black); s.px(8, 9, black)
    for k in range(6):
        s.px(8 + k, 6 - k, steel)
    s.px(13, 1, coral); s.px(14, 1, coral); s.px(14, 0, coral); s.px(13, 0, coral)
    for k in range(5):
        s.px(4 + k, 7 - k, black)
    s.px(3, 8, black); s.px(9, 2, black); s.px(8, 2, black); s.px(9, 3, (111, 168, 216)); s.px(3, 7, (72, 108, 140)); s.px(6, 7, steel); s.px(8, 5, steel)
    s.outline((24, 28, 34))
    return s


def pistola_tiro():
    """The pistol for paper (phase 29 [AR-2]): a long line of sight, a coral red weight under it, the walnut grip with its shelf."""
    s = Sprite(2903)
    blued, shine, coral, wood, light, dark, steel = (54, 60, 70), (96, 106, 120), (208, 82, 66), (108, 68, 40), (142, 94, 58), (74, 46, 28), (130, 136, 144)
    for x in range(1, 13):
        s.px(x, 4, shine); s.px(x, 5, blued)
    s.px(1, 3, (30, 32, 36)); s.px(12, 3, (30, 32, 36)); s.px(11, 3, (30, 32, 36))
    for x in range(1, 7):
        s.px(x, 6, coral)
    for x in range(7, 13):
        s.px(x, 6, blued); s.px(x, 7, steel if x < 11 else wood)
    s.px(7, 8, steel); s.px(7, 9, steel); s.px(8, 9, steel); s.px(9, 8, (190, 194, 198))
    for y in range(7, 13):
        for x in range(10, 14):
            s.px(x + (y - 7) // 3, y, dark if (x * 3 + y * 5) % 7 == 0 else light if x == 10 else wood)
    for x in range(9, 16):
        s.px(x, 13, wood if x % 3 else light)
    s.px(12, 14, coral); s.px(13, 14, coral)
    s.outline((28, 24, 24))
    return s


def custodia(long):
    """A hard case (phase 29 [AR-19]): ribs, two latches, a label, the handle; the long one lies across the icon."""
    s = Sprite(2904 if long else 2905)
    shell, rib, edge, brass, label = (58, 64, 72), (42, 46, 52), (92, 100, 110), (222, 184, 88), (233, 226, 207)
    if long:
        for k in range(12):
            for d, c in ((0, edge), (1, shell), (2, rib if k % 3 == 0 else shell), (3, shell), (4, rib)):
                s.px(1 + k + d // 2, 12 - k + (d + 1) // 2, c)
        s.px(5, 9, label); s.px(6, 8, label); s.px(7, 7, label); s.px(3, 10, brass); s.px(11, 2, brass)
        s.px(5, 6, (30, 32, 36)); s.px(6, 5, (30, 32, 36)); s.px(7, 4, (30, 32, 36))
    else:
        for y in range(6, 14):
            for x in range(1, 15):
                s.px(x, y, edge if y == 6 else rib if y == 10 or x % 5 == 0 else shell)
        for x in range(6, 10):
            s.px(x, 3, (30, 32, 36)); s.px(x, 8, label)
        s.px(5, 4, (30, 32, 36)); s.px(10, 4, (30, 32, 36)); s.px(5, 5, (30, 32, 36)); s.px(10, 5, (30, 32, 36))
        s.px(3, 6, brass); s.px(3, 7, brass); s.px(12, 6, brass); s.px(12, 7, brass)
    s.outline((22, 24, 28))
    return s


def caricatore_tiro():
    """The magazine (phase 29 [AR-7]): one counts what is in it through the slots."""
    s = Sprite(2906)
    black, light, brass, coral = (46, 50, 56), (78, 86, 96), (222, 184, 88), (208, 82, 66)
    for y in range(3, 13):
        x0 = 5 + (12 - y) // 4
        for x in range(x0, x0 + 5):
            s.px(x, y, light if x == x0 else black)
        if y in (5, 7, 9, 11):
            s.px(x0 + 2, y, brass)
    for x in range(4, 12):
        s.px(x, 13, coral)
    s.px(8, 2, brass); s.px(9, 2, brass); s.px(10, 2, brass)
    s.outline((22, 24, 28))
    return s


def scatola_colpi(seed, card, band, big):
    """A small box of card with its band (phase 29 [AR-7])."""
    s = Sprite(seed)
    top = 4 if big else 6
    for y in range(top, 14):
        for x in range(2, 14):
            s.px(x, y, mul(card, 1.1 if y == top else 0.9 if x > 10 else 1.0))
    for y in range(top + 3, 12):
        for x in range(2, 14):
            s.px(x, y, mul(band, 0.86 if x > 10 else 1.0))
    for x in (4, 6, 8) if big else (4, 6, 8, 9):
        s.px(x, top + 5, (246, 240, 222)); s.px(x, top + 4, (246, 240, 222))
    for x in range(6, 10):
        s.px(x, top - 1, mul(card, 1.16))
    if big:
        for x in (3, 6, 9, 12):
            s.px(x, 3, (184, 57, 46)); s.px(x, 2, (222, 184, 88))
    s.outline((64, 50, 34))
    return s


def bossolo():
    """An empty shell (phase 29 [AR-7]): one picks them up."""
    s = Sprite(2909)
    red, dark, brass = (190, 60, 48), (140, 40, 34), (222, 184, 88)
    for k in range(7):
        s.px(5 + k, 10 - k, red); s.px(6 + k, 10 - k, red); s.px(6 + k, 11 - k, dark)
    s.px(12, 3, (60, 30, 28)); s.px(13, 4, (60, 30, 28)); s.px(12, 4, (60, 30, 28))
    for x, y in ((4, 11), (5, 11), (5, 12), (4, 12), (3, 12), (4, 13)):
        s.px(x, y, brass)
    s.outline((60, 34, 24))
    return s


def kit_pulizia():
    """The cleaning set (phase 29 [AR-12]): a tin with its lid off, a brush, a red cloth, a small bottle of oil."""
    s = Sprite(2992)
    for y in range(7, 14):
        for x in range(2, 14):
            s.px(x, y, mul((92, 104, 78), 1.15 if y == 7 else 0.82 if x in (2, 13) or y == 13 else 1.0))
    for x in range(3, 13):
        s.px(x, 8, (54, 60, 46))
    for y in range(2, 8):
        s.px(5, y, (178, 134, 82)); s.px(6, y, (150, 108, 62))
    for x, y in ((4, 1), (5, 1), (6, 1), (7, 1), (4, 2), (7, 2)):
        s.px(x, y, (216, 176, 78))
    for y in range(3, 8):
        for x in (9, 10):
            s.px(x, y, mul((226, 178, 62), 1.1 if x == 9 else 0.85))
    s.px(9, 2, (40, 42, 46)); s.px(10, 2, (40, 42, 46))
    for x, y in ((11, 6), (12, 6), (12, 7), (13, 7), (11, 7), (13, 8), (14, 8), (14, 9)):
        s.px(x, y, (196, 56, 48) if (x + y) % 2 else (232, 224, 208))
    s.outline((40, 44, 34))
    return s


def coccarda_gara():
    """The rosette of a Sunday race (phase 29 [AR-14]): the circles of the target in the middle, two ribbons."""
    s = Sprite(2993)
    for x, y in ((5, 10), (5, 11), (4, 12), (4, 13), (5, 12), (5, 13), (6, 11), (6, 12)):
        s.px(x, y, (52, 88, 138))
    for x, y in ((10, 10), (10, 11), (11, 12), (11, 13), (10, 12), (10, 13), (9, 11), (9, 12)):
        s.px(x, y, (194, 57, 46))
    for y in range(1, 11):
        for x in range(3, 13):
            r = math.hypot(x - 7.5, y - 5.5)
            if r <= 5:
                s.px(x, y, (194, 57, 46) if r < 1 else (246, 243, 232) if r < 2.2 else (36, 38, 42) if r < 3.2 else mul((226, 186, 72), 1.12 if (x + y) % 2 else 0.88))
    s.outline((70, 48, 24))
    return s


def libretto(seed, cover):
    """A licence (phase 29 [AR-4]): the small booklet with its photograph, the band of three colours."""
    s = Sprite(seed)
    for y in range(2, 14):
        for x in range(3, 13):
            s.px(x, y, mul(cover, 0.8 if x == 3 else 1.0))
    for x in range(5, 11):
        s.px(x, 4, (238, 214, 140))
    for y in range(6, 10):
        for x in range(6, 10):
            s.px(x, y, (206, 218, 224))
    s.px(7, 6, (74, 52, 38)); s.px(8, 6, (74, 52, 38)); s.px(7, 7, (214, 170, 134)); s.px(8, 7, (214, 170, 134)); s.px(7, 9, cover); s.px(8, 9, cover)
    for x in range(5, 11):
        s.px(x, 11, (44, 138, 75) if x < 7 else (242, 240, 232) if x < 9 else (196, 52, 45))
    s.outline(mul(cover, 0.45))
    return s


def foglio_timbrato(seed, stamp, band=None):
    """A sheet from an office (phase 29 [AR-4]): lines, a band above when it has one, a round stamp."""
    s = Sprite(seed)
    for y in range(1, 15):
        for x in range(3, 13):
            s.px(x, y, (246, 244, 236))
    if band:
        for x in range(3, 13):
            s.px(x, 1, band); s.px(x, 2, band)
    for y, w in ((4, 6), (6, 8), (7, 7), (9, 4)):
        for x in range(4, 4 + w):
            s.px(x, y, (150, 152, 156))
    for x, y in ((9, 9), (10, 9), (8, 10), (11, 10), (8, 11), (11, 11), (9, 12), (10, 12), (9, 11), (10, 10)):
        s.px(x, y, stamp)
    s.outline((116, 116, 112))
    return s


def tesserino_venatorio():
    """The card of the season (phase 29 [AR-22]): folded, a box for each day, some already crossed."""
    s = Sprite(2915)
    for y in range(3, 14):
        for x in range(1, 15):
            s.px(x, y, (236, 220, 158) if x != 7 else (204, 184, 118))
    for x in range(2, 7):
        s.px(x, 4, (78, 122, 62))
    for y in (6, 8, 10, 12):
        for x in (2, 4, 9, 11, 13):
            s.px(x, y, (150, 130, 78))
    for x, y in ((2, 6), (4, 6), (2, 8), (9, 6)):
        s.px(x, y, (184, 57, 46))
    s.outline((112, 94, 48))
    return s


def tessera_tiro():
    """The card of the shooting section (phase 29 [AR-11]): blue plastic, the rings of a target, a line for the name."""
    s = Sprite(2916)
    for y in range(4, 13):
        for x in range(1, 15):
            s.px(x, y, (52, 92, 134) if y > 5 else (74, 120, 166))
    for x, y in ((3, 7), (4, 7), (5, 7), (2, 8), (6, 8), (2, 9), (6, 9), (2, 10), (6, 10), (3, 11), (4, 11), (5, 11)):
        s.px(x, y, (240, 240, 232))
    s.px(4, 9, (208, 82, 66))
    for y, w in ((7, 6), (9, 5), (11, 4)):
        for x in range(8, 8 + w):
            s.px(x, y, (196, 212, 226))
    s.outline((26, 48, 76))
    return s


def melanzane():
    """Two aubergines with their green caps."""
    s = Sprite(2501)
    s.ellipse(5.4, 9.6, 3.2, 5, (92, 44, 112)); s.ellipse(10.6, 8.6, 3.1, 4.8, (108, 54, 128))
    for x, y in ((5, 4), (4, 5), (5, 5), (6, 5), (10, 3), (9, 4), (10, 4), (11, 4), (5, 3), (10, 2)):
        s.px(x, y, (86, 138, 66))
    s.px(4, 8, (164, 118, 180)); s.px(4, 9, (150, 104, 168)); s.px(9, 7, (176, 130, 190)); s.px(9, 8, (160, 114, 178))
    s.outline((34, 16, 44))
    return s


def zucchine():
    """Two courgettes, one still with its flower."""
    s = Sprite(2502)
    for k in range(10):
        x, y = 3 + k, 12 - k * 0.9
        for d in range(3):
            s.px(int(x), int(y) + d, (74, 134, 58) if (k + d) % 3 else (120, 170, 84))
        s.px(int(x) + 1, int(y) + 3, (58, 108, 46))
    for x, y in ((12, 2), (13, 2), (13, 3), (14, 3), (12, 3), (14, 2)):
        s.px(x, y, (240, 186, 58))
    s.px(3, 13, (150, 180, 110))
    s.outline((28, 52, 24))
    return s


def fave():
    """Pods of broad beans, one of them open."""
    s = Sprite(2503)
    for k in range(11):
        for d in range(2):
            s.px(2 + k, 5 + d + (k in (0, 10)), (124, 172, 82) if d else (152, 196, 106))
            s.px(3 + k, 10 + d - (k in (0, 10)), (112, 160, 74) if d else (140, 186, 96))
    for k in (4, 7, 10):
        s.px(k, 6, (206, 224, 160)); s.px(k + 1, 6, (188, 210, 140))
    s.outline((40, 66, 26))
    return s


def lattuga():
    """A head of lettuce, open like a rose."""
    s = Sprite(2504)
    s.ellipse(8, 8.6, 6.2, 5.6, (124, 180, 72)); s.ellipse(8, 8.2, 4.4, 4, (158, 206, 96)); s.ellipse(8, 7.8, 2.4, 2.2, (206, 230, 150))
    for x, y in ((3, 6), (13, 7), (5, 12), (11, 12), (8, 3), (4, 10), (12, 10)):
        s.px(x, y, (96, 152, 56))
    s.outline((36, 66, 24))
    return s


def carciofi():
    """An artichoke of the thorny kind, violet between the leaves."""
    s = Sprite(2505)
    s.rect(7, 11, 8, 14, (104, 140, 78))
    s.ellipse(8, 7.4, 4.8, 5, (112, 146, 92))
    for y in range(3, 12):
        for x in range(4, 13):
            if (x + y * 2) % 4 == 0 and s.get(x, y)[3] > 0:
                s.px(x, y, (138, 100, 150))
            elif (x + y) % 3 == 0 and s.get(x, y)[3] > 0:
                s.px(x, y, (140, 172, 114))
    s.px(8, 2, (150, 110, 160)); s.px(7, 3, (138, 100, 150)); s.px(9, 3, (138, 100, 150))
    s.outline((36, 52, 30))
    return s


def barattolo(body, seed, tall=False, bits=None):
    """A bottle or a jar with a cloth over the lid."""
    s = Sprite(seed)
    if tall:
        s.rect(5, 6, 10, 14, body)
        s.rect(6, 3, 9, 5, mul(body, 1.1)); s.rect(6, 1, 9, 2, (196, 160, 72))
        for y in range(6, 15):
            s.px(5, y, mul(body, 1.35)); s.px(10, y, mul(body, 0.72))
    else:
        s.rect(4, 5, 11, 14, body)
        s.rect(4, 2, 11, 4, (232, 226, 208))
        for x in range(4, 12, 2):
            s.px(x, 3, (200, 70, 60)); s.px(x + 1, 2, (200, 70, 60)); s.px(x, 5, (200, 70, 60))
        for y in range(6, 15):
            s.px(4, y, mul(body, 1.35)); s.px(11, y, mul(body, 0.72))
    for x, y, c in bits or ():
        s.px(x, y, c)
    s.rect(6, 9, 9, 11, (242, 236, 214))
    s.px(7, 10, (120, 90, 70)); s.px(8, 10, (120, 90, 70))
    s.outline((44, 24, 18))
    return s


def pomodori_secchi():
    """Halves of tomato, dark and wrinkled, white with salt."""
    s = Sprite(2511)
    for k, (x, y) in enumerate(((4.6, 5), (10.6, 4.6), (7.4, 9), (3.8, 11.6), (11.4, 11))):
        s.ellipse(x, y, 2.8, 2.1, (150, 38, 28) if k % 2 else (168, 48, 32))
        s.px(int(x), int(y), (226, 150, 96)); s.px(int(x) - 1, int(y) - 1, (240, 232, 220)); s.px(int(x) + 1, int(y), (214, 128, 84))
    s.outline((56, 16, 12))
    return s


def annaffiatoio():
    """A tin watering can with its rose."""
    s = Sprite(2506)
    s.rect(5, 6, 11, 13, (92, 146, 120))
    for y in range(6, 14):
        s.px(5, y, (128, 180, 152)); s.px(11, y, (64, 108, 88))
    for x in range(5, 12):
        s.px(x, 6, (150, 196, 170)); s.px(x, 13, (60, 100, 82))
    for k, (x, y) in enumerate(((4, 10), (3, 9), (2, 8), (1, 7), (1, 6), (0, 6), (2, 6))):
        s.px(x, y, (110, 162, 134) if k < 4 else (190, 198, 200))
    for x, y in ((12, 7), (13, 8), (13, 9), (13, 10), (12, 11), (6, 5), (7, 4), (8, 4), (9, 4), (10, 5)):
        s.px(x, y, (74, 122, 100))
    s.outline((24, 44, 36))
    return s


# ---------------------------------------------------------------- the table of the last night of the year, and what is left of it (phase 31)

def lenticchie():
    """Lentils in a bowl, with two slices on them: they bring money, they say."""
    s = Sprite(3161)
    s.ellipse(8, 9.5, 6.6, 4.6, (214, 206, 190)), s.ellipse(8, 8, 5.8, 2.9, (112, 78, 44))
    s.speckle((146, 106, 60), 26, lambda x, y: y < 11 and 2 < x < 13), s.speckle((82, 54, 30), 16, lambda x, y: y < 11 and 2 < x < 13)
    for x, y in ((5, 7), (9, 8)):
        s.ellipse(x + 1, y, 1.9, 1.2, (188, 84, 74)), s.px(x, y - 1, (226, 150, 138))
    s.outline((52, 36, 26))
    return s


def sfincione():
    """A thick square of dough, tomato, onions and crumbs."""
    s = Sprite(3162)
    s.rect(2, 9, 13, 13, (206, 150, 82)), s.rect(2, 5, 13, 9, (184, 62, 36))
    s.speckle((232, 186, 104), 22, lambda x, y: y < 10), s.speckle((240, 226, 190), 9, lambda x, y: y < 9), s.speckle((112, 40, 24), 8, lambda x, y: y < 10)
    for x in range(2, 14):
        s.px(x, 13, (150, 98, 48)), s.px(x, 5, (208, 96, 58))
    s.outline((74, 38, 18))
    return s


def cassata():
    """The cassata: white icing, green almond paste round it, candied fruit on it."""
    s = Sprite(3163)
    for y in range(7, 14):
        for x in range(1, 15):
            s.px(x, y, (122, 178, 96) if (x // 2) % 2 else (246, 242, 230))
    s.ellipse(8, 6.5, 7, 3.2, (250, 247, 238), False)
    for x, y, c in ((4, 6, (214, 60, 52)), (7, 5, (236, 146, 44)), (10, 6, (88, 160, 74)), (8, 7, (214, 60, 52)), (6, 8, (236, 146, 44)), (11, 7, (240, 200, 80))):
        s.px(x, y, c), s.px(x + 1, y, mul(c, 0.86))
    s.outline((74, 84, 52))
    return s


def involtini():
    """Three little rolls on a stick, with their crumbs and a bay leaf between them."""
    s = Sprite(3164)
    for k in range(13):
        s.px(1 + k, 14 - k, (196, 158, 104))
    for cx, cy in ((4, 11), (8, 7), (12, 3)):
        s.ellipse(cx + 0.5, cy + 0.5, 2.6, 2.6, (158, 92, 48)), s.px(cx, cy - 1, (212, 152, 88)), s.px(cx + 1, cy + 1, (110, 58, 30))
    for x, y in ((6, 9), (10, 5)):
        s.px(x, y, (88, 122, 58)), s.px(x + 1, y + 1, (70, 100, 46))
    s.outline((62, 34, 18))
    return s


def bollicine():
    """A bottle for the toast: dark glass, gold at its neck, a label with a star."""
    s = Sprite(3165)
    s.rect(5, 7, 10, 14, (44, 92, 62)), s.rect(6, 5, 9, 6, (52, 106, 72)), s.rect(7, 2, 8, 4, (222, 182, 78)), s.rect(6, 1, 9, 1, (206, 164, 62)), s.rect(5, 9, 10, 12, (244, 238, 222))
    for y in range(7, 15):
        s.px(5, y, mul(s.get(5, y), 1.22)), s.px(10, y, mul(s.get(10, y), 0.76))
    s.px(7, 10, (200, 52, 44)), s.px(8, 10, (200, 52, 44)), s.px(7, 11, (222, 182, 78)), s.px(8, 11, (222, 182, 78))
    s.outline((18, 38, 26))
    return s


def filo_caldo():
    s = Sprite(3166)
    for k in range(12):
        s.px(2 + k, 13 - k, (138, 143, 150) if k < 5 else (92, 84, 78) if k % 2 else (120, 70, 48))
    s.px(14, 1, (232, 96, 48)), s.px(13, 2, (250, 160, 70))
    s.outline((40, 34, 32))
    return s


def resti_botti():
    """A burnt tube, a piece of a box, some little papers."""
    s = Sprite(3167)
    for k in range(6):
        for d in (0, 1, 2):
            s.px(3 + k + d, 10 - k + d, mul((196, 58, 48), 1.1 - 0.16 * d) if k < 4 else (44, 38, 36))
    s.rect(8, 9, 13, 13, (178, 138, 92)), s.rect(8, 9, 13, 9, (208, 168, 116)), s.rect(10, 11, 11, 12, (60, 50, 44))
    for x, y, c in ((2, 3, (240, 200, 70)), (12, 3, (80, 150, 210)), (4, 14, (90, 176, 96)), (13, 6, (232, 110, 60)), (1, 7, (220, 220, 214))):
        s.px(x, y, c)
    s.outline((54, 40, 32))
    return s


def pacco_anonimo():
    """Brown paper, string, and nothing written on it."""
    s = Sprite(3168)
    s.rect(2, 4, 13, 13, (164, 124, 80))
    for y in range(4, 14):
        s.px(2, y, (190, 148, 100)), s.px(13, y, (126, 92, 56)), s.px(7, y, (224, 212, 186)), s.px(8, y, (196, 184, 158))
    for x in range(2, 14):
        s.px(x, 4, (194, 152, 104)), s.px(x, 13, (118, 86, 52)), s.px(x, 8, (224, 212, 186))
    s.px(6, 7, (224, 212, 186)), s.px(9, 7, (224, 212, 186)), s.px(6, 9, (196, 184, 158)), s.px(9, 9, (196, 184, 158))
    s.speckle((146, 108, 68), 10)
    s.outline((62, 44, 26))
    return s


def carbone_dolce():
    """Coal made of sugar: black, full of holes, with some grains that shine."""
    s = Sprite(3169)
    for cx, cy, r in ((6, 9, 4.6), (10.5, 8, 3.8), (8, 12, 3.4)):
        s.ellipse(cx, cy, r, r * 0.86, (38, 35, 42))
    s.speckle((74, 70, 82), 22), s.speckle((18, 16, 20), 12, lambda x, y: 4 < x < 12 and 6 < y < 13)
    for x, y in ((5, 7), (9, 6), (12, 9), (7, 11)):
        s.px(x, y, (196, 192, 208))
    s.outline((14, 12, 16))
    return s


def carta_identita():
    """The electronic identity card (phase 32 [AD-9]): light blue, a dark band, a face, the chip; no arms and no letters of any State."""
    s = Sprite(3201)
    for y in range(3, 13):
        for x in range(1, 15):
            if (x, y) not in ((1, 3), (14, 3), (1, 12), (14, 12)):
                s.px(x, y, mul((214, 232, 240), 1.0 + 0.03 * ((x * 5 + y * 3) % 7 == 0)))
    for x in range(2, 14):
        s.px(x, 3, (44, 110, 140))
    for x in range(1, 15):
        s.px(x, 4, (44, 110, 140))
    s.rect(2, 6, 5, 11, (246, 242, 232)), s.rect(3, 7, 4, 8, (222, 176, 142)), s.px(3, 6, (74, 46, 30)), s.px(4, 6, (74, 46, 30)), s.rect(2, 9, 5, 11, (63, 120, 184)), s.px(3, 9, (222, 176, 142))
    for y, long in ((6, 6), (8, 5), (10, 3)):
        s.rect(7, y, 6 + long, y, (110, 142, 158))
    s.rect(11, 9, 13, 11, (218, 184, 92)), s.px(12, 10, (156, 126, 50))
    s.outline((34, 74, 94))
    return s


def pesce(seed, back, side, belly, long=6.4, high=2.7, bands=(), spot=None, yellow=None, thin=False):
    """A fish lying slantwise, its head up on the left: the back dark, the belly light; what tells one from the other (phase 32 [NC3-118])."""
    s = Sprite(seed)
    c = 0.8 if not thin else 0.86
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - 7.4, y + 0.5 - 7.6
            u, v = dx * c + dy * (1 - c * c) ** 0.5, -dx * (1 - c * c) ** 0.5 + dy * c
            wide = high * max(0.0, 1 - (abs(u) / long) ** 2.3) if u < long * 0.72 else high * 0.24
            if abs(u) <= long and abs(v) <= wide:
                tone = back if v < -wide * 0.3 else belly if v > wide * 0.42 else side
                if any(abs(u - b) < 0.55 for b in bands):
                    tone = mul(back, 0.72)
                s.px(x, y, mul(tone, 1.06 - 0.02 * ((x * 7 + y * 3) % 5)))
            elif long * 0.86 < u < long + 2.0 and abs(v) < (u - long * 0.86) * (0.95 if not thin else 0.8) and not (u > long + 1.1 and abs(v) < 0.7):  # the tail
                s.px(x, y, mul(back, 0.94))
            elif -long * 0.35 < u < long * 0.45 and -wide - 1.1 < v < -wide and not thin:  # the fin on the back
                s.px(x, y, mul(back, 0.86))

    def at(u, v, colour):
        x, y = 7.4 + u * c - v * (1 - c * c) ** 0.5, 7.6 + u * (1 - c * c) ** 0.5 + v * c
        s.px(int(x), int(y), colour)
    at(-long * 0.72, -high * 0.16, (24, 24, 28))
    if spot:
        at(long * 0.62, 0, spot), at(long * 0.62, -0.7, spot)
    if yellow:
        at(-long * 0.52, -high * 0.5, yellow), at(-long * 0.6, -high * 0.35, yellow)
    if thin:  # the long beak
        for k in range(4):
            at(-long - 0.4 - k * 0.8, 0.1, mul(back, 0.9))
    s.outline((34, 40, 46))
    return s


def pesce_arrosto():
    """One that has been on the fire, on a plate, with half a lemon."""
    s = Sprite(3270)
    s.ellipse(8, 9.6, 7.2, 4.6, (238, 236, 228)), s.ellipse(8, 9.3, 5.6, 3.3, (222, 220, 212))
    for x in range(3, 13):
        for y in range(6, 12):
            if ((x - 7.4) / 4.6) ** 2 + ((y - 8.8) / 1.9) ** 2 < 1:
                s.px(x, y, (96, 58, 30) if x in (5, 8, 10) else (188, 128, 66))
    s.px(12, 8, (170, 112, 58)), s.px(12, 9, (170, 112, 58)), s.px(13, 7, (160, 104, 52)), s.px(13, 10, (160, 104, 52)), s.px(4, 8, (30, 24, 20))
    s.ellipse(11.6, 11.8, 1.7, 1.2, (240, 212, 70)), s.px(11, 11, (252, 240, 160))
    s.outline((70, 60, 52))
    return s


SEA = {
    "spigola": lambda: pesce(3251, (104, 118, 128), (188, 198, 204), (236, 238, 236), 6.8, 2.4), "orata": lambda: pesce(3252, (112, 118, 122), (196, 200, 198), (236, 234, 224), 6, 3.3, yellow=(232, 186, 60)),
    "sarago_maggiore": lambda: pesce(3253, (110, 116, 120), (204, 206, 200), (238, 236, 226), 5.6, 3.6, bands=(-2.6, -1.0, 0.6, 2.2), spot=(24, 24, 28)), "sarago_fasciato": lambda: pesce(3254, (120, 122, 116), (212, 208, 190), (240, 234, 214), 5.4, 3.5, bands=(-2.6, 3.0)),
    "triglia": lambda: pesce(3255, (190, 70, 62), (228, 120, 104), (248, 206, 192), 5.8, 2.3, yellow=(240, 196, 90)), "mormora": lambda: pesce(3256, (138, 132, 112), (214, 208, 184), (242, 238, 222), 6, 2.9, bands=(-3, -1.8, -0.6, 0.6, 1.8, 3)),
    "sgombro": lambda: pesce(3257, (38, 92, 112), (150, 186, 190), (236, 238, 232), 6.8, 2.2, bands=(-3.2, -1.4, 0.4, 2.2)), "acciuga": lambda: pesce(3258, (48, 84, 122), (170, 192, 206), (238, 240, 240), 5.6, 1.4),
    "cefalo": lambda: pesce(3259, (98, 108, 112), (168, 176, 176), (230, 230, 222), 6.8, 2.5), "sugarello": lambda: pesce(3260, (70, 104, 104), (178, 194, 188), (238, 236, 224), 6.4, 2.1, spot=(40, 44, 46)),
    "boga": lambda: pesce(3261, (102, 116, 96), (206, 208, 172), (240, 238, 222), 6, 2.0), "occhiata": lambda: pesce(3262, (88, 100, 110), (182, 192, 198), (232, 234, 232), 5.8, 2.9, spot=(24, 24, 28)),
    "aguglia": lambda: pesce(3263, (42, 112, 104), (172, 206, 194), (240, 242, 236), 5.8, 1.0, thin=True), "ghiozzo": lambda: pesce(3264, (92, 74, 54), (140, 116, 84), (204, 186, 150), 5.2, 2.4, bands=(-1.5, 1.6)),
}


ITEMS = {
    "quotidiano": {"pergamena": pergamena, "carta_identita": carta_identita, "pesce_arrosto": pesce_arrosto, **{"pesce_" + k: f for k, f in SEA.items()}},
    "silvestro": {"bollicine": bollicine, "filo_caldo": filo_caldo, "resti_botti": resti_botti, "pacco_anonimo": pacco_anonimo},
    "civic": {"guanti_lavoro": guanti_lavoro, "tanica_acqua": tanica_acqua, "secchio_bitume": secchio_bitume, "rullo_asfalto": rullo_asfalto, "lampadina": lampadina, "fischietto": fischietto,
              "blocchetto_verbali": blocchetto_verbali, "paletta_moviere": paletta_moviere},
    "investigation": {"fotocamera": fotocamera, "foto": foto},
    "phone": {"telefono": telefono},
    "missions": {"pizzino": pizzino, "pacco": pacco},
    "events": {"cartolina_liberty": cartolina_liberty, "pacco_consegna": pacco_consegna},
    "forze": {"cartolina_repubblica": cartolina_repubblica, "cartolina_giuramento": cartolina_giuramento, "aeroplanino_carta": aeroplanino_carta, "nastro_zefira": nastro_zefira, "fucile_addestramento": fucile_addestramento, "marcatore_addestramento": marcatore_addestramento, "simulacro_addestramento": simulacro_addestramento, "brevetto_volo": lambda: attestato(2819, (232, 116, 40)), "brevetto_mare": lambda: attestato(2820, (34, 58, 92)), "tessera_operatore": tessera_operatore, "attestato_servizio_civile": lambda: attestato(2814, (47, 111, 168)),
              "attestato_protezione_civile": lambda: attestato(2815, (224, 123, 44))},
    "armi": {"arco_laboratorio": arco_laboratorio, "freccia_ventosa": freccia_ventosa, "fucile_caccia": fucile_caccia, "fucile_nonno": lambda: fucile_caccia(True), "carabina_tiro": carabina_tiro, "pistola_tiro": pistola_tiro, "custodia_lunga_icona": lambda: custodia(True), "custodia_corta_icona": lambda: custodia(False), "caricatore_tiro": caricatore_tiro, "bossolo": bossolo, "kit_pulizia": kit_pulizia, "coccarda_gara": coccarda_gara, "coniglio_incartato": lambda: incartato("coniglio", 2952), "penna_incartata": lambda: incartato("penna", 2953), "cinghiale_incartato": lambda: incartato("cinghiale", 2954), "fagotto_senza_nome": lambda: incartato("", 2955, True), "coniglio_agrodolce": coniglio_agrodolce, "tordi_umido": tordi_umido, "busiate_cinghiale": busiate_cinghiale, "fischietto_cane": fischietto_corno, "termos_caffe": termos, "richiamo_vietato": richiamo_vietato,
             "scatola_tiro": lambda: scatola_colpi(2907, (217, 205, 176), (62, 108, 148), False), "scatola_caccia": lambda: scatola_colpi(2908, (201, 168, 118), (78, 122, 62), True),
             "carta_porto_caccia": lambda: libretto(2910, (64, 104, 62)), "carta_porto_sportivo": lambda: libretto(2911, (52, 78, 122)), "carta_abilitazione": lambda: attestato(2912, (78, 122, 62)), "carta_maneggio": lambda: attestato(2913, (62, 108, 148)),
             "carta_certificato_medico": lambda: foglio_timbrato(2914, (62, 120, 170)), "carta_nulla_osta": lambda: foglio_timbrato(2917, (176, 52, 44), (52, 78, 122)), "carta_trasporto": lambda: foglio_timbrato(2918, (176, 52, 44), (226, 150, 170)),
             "carta_assicurazione": lambda: foglio_timbrato(2919, (44, 138, 75), (44, 138, 75)), "carta_denuncia": lambda: foglio_timbrato(2920, (52, 78, 122), (176, 52, 44)), "carta_tesserino": tesserino_venatorio, "carta_tessera": tessera_tiro},
    "vehicles": {"chiavi_motorino": chiavi((200, 54, 46)), "chiavi_utilitaria": chiavi((46, 95, 168)),
                 "chiavi_motocarro": chiavi((78, 138, 74)), "tanica_benzina": tanica_benzina, "foglio_rosa": foglio_rosa, "patente_guida": patente_guida,
                 "constatazione_amichevole": constatazione_amichevole},
    "food": {
        "arancina": arancina, "pane_cunzato": pane_cunzato, "cannolo": cannolo, "cassatella": cassatella,
        "granita_mandorla": lambda: granita((236, 230, 214), (248, 244, 232)),
        "granita_gelsi": lambda: granita((104, 30, 66), (150, 56, 100)),
        "granita_limone": lambda: granita((244, 236, 150), (252, 248, 190)),
        "busiate_pesto": busiate, "cuscus_pesce": cuscus, "rianata": rianata, "caffe": caffe,
        "calia_simenza": calia, "olive_condite": olive, "pecorino": pecorino, "torrone": torrone, "ficodindia": ficodindia,
        "aglio_nubia": aglio, "sale_trapani": sale, "semola": semola, "busiate": busiate_secche, "pomodori": pomodori, "mandorle": mandorle, "ricotta": ricotta, "caffe_macinato": caffe_macinato,
        "cuscusu_crudo": cuscusu_crudo, "basilico": basilico, "melanzane": melanzane, "zucchine": zucchine, "fave": fave, "lattuga": lattuga, "carciofi": carciofi,
        "salsa_pomodoro": lambda: barattolo((196, 44, 30), 2512, True), "strattu": lambda: barattolo((118, 26, 20), 2513), "pomodori_secchi": pomodori_secchi,
        "melanzane_sottolio": lambda: barattolo((206, 176, 74), 2514, False, ((6, 7, (106, 60, 118)), (9, 8, (90, 50, 104)), (5, 12, (106, 60, 118)), (10, 12, (120, 74, 130)), (7, 13, (90, 50, 104)))),
        "brioche": brioche, "cornetto": cornetto, "scursunera": scursunera, "pupo_zucchero": pupo_zucchero, "frutta_martorana": frutta_martorana, "buccellato": buccellato,
        "muddica": muddica, "pasta_muddica": pasta_muddica, "cuoppu_panelle": cuoppu_panelle, "caldo_freddo": caldo_freddo,
        "marca_da_bollo": marca_da_bollo, "olio_nuovo": olio_nuovo, "melone_giallo": melone_giallo, "capperi": capperi, "arance": arance, "mostarda": mostarda, "mortaio_marmo": mortaio_marmo,
        "lenticchie": lenticchie, "sfincione": sfincione, "cassata": cassata, "involtini": involtini,
        "carbone_dolce": carbone_dolce,
    },
    "economy": {"mazzo_fiori": mazzo_fiori, "profumo": profumo, "copia_chiavi": copia_chiavi, "pupo": pupo, "strummula": strummula, "coffa": coffa, "pallone": pallone},
    "provincia": {"annaffiatoio": annaffiatoio},
    "sanita": {"tessera_sanitaria": tessera_sanitaria, "scatola_farmacia": scatola_farmacia},
    "usi": {"corallo_grezzo": corallo_grezzo, "lamina_rame": lamina_rame, "ciondolo_corallo": ciondolo_corallo},
}


def main():
    sprites = []
    for feature, items in ITEMS.items():
        d = out_dir(feature)
        for name, fn in items.items():
            sp = fn()
            sp.img.save(os.path.join(d, name + ".png"))
            sprites.append(sp.img)
    sheet = Image.new("RGBA", (len(sprites) * 72 + 8, 80), (44, 48, 56, 255))
    for i, im in enumerate(sprites):
        sheet.alpha_composite(im.resize((64, 64), Image.NEAREST), (8 + i * 72, 8))
    os.makedirs(os.path.dirname(PREVIEW), exist_ok=True)
    sheet.save(PREVIEW)
    print(len(sprites), "texture oggetto scritte")


if __name__ == "__main__":
    main()
