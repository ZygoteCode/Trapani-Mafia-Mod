#!/usr/bin/env python3
"""
Textures of what stands inside the houses and the shops of Trapani (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, sections 3.1-3.10),
drawn here pixel by pixel, deterministic: each is an atlas that the models of tools/gen_interni.py map their faces onto, sixteen
pixels to a block. No external assets, no brands, no real faces.

    python tools/gen_interni_textures.py

Writes art/blockbench/textures/<name>.png; tools/sync_arredi.py brings into the mod the ones the models use.
"""
import math

from gen_arredi_textures import Atlas, hexc, shade


class Sheet(Atlas):
    """An atlas with the strokes the furniture needs."""

    def flat(self, x0, y0, x1, y1, colour, spread=0.02):
        c = hexc(colour) if isinstance(colour, str) else colour
        self.noise(x0, y0, x1, y1, c, spread)

    def wood(self, x0, y0, x1, y1, colour, along="y", spread=0.03):
        """Boards: the grain runs along x or y."""
        c = hexc(colour) if isinstance(colour, str) else colour
        for y in range(y0, y1):
            for x in range(x0, x1):
                u, v = (x, y) if along == "y" else (y, x)
                grain = 0.045 * math.sin(u * 2.1 + 0.7 * math.sin(v * 0.23 + u)) + (0.05 if (u * 7 + v // 9) % 11 == 0 else 0)
                self.px(x, y, shade(c, 1 + grain + self.rng.uniform(-spread, spread)))

    def rim(self, x0, y0, x1, y1, colour, light=1.16, dark=0.72):
        """The edge of something that stands out: lit above and to the left, dark below and to the right."""
        c = hexc(colour) if isinstance(colour, str) else colour
        for x in range(x0, x1):
            self.px(x, y0, shade(c, light))
            self.px(x, y1 - 1, shade(c, dark))
        for y in range(y0, y1):
            self.px(x0, y, shade(c, light * 0.97))
            self.px(x1 - 1, y, shade(c, dark * 1.05))

    def panel(self, x0, y0, x1, y1, colour):
        """A sunken panel with its moulding."""
        c = hexc(colour) if isinstance(colour, str) else colour
        self.wood(x0, y0, x1, y1, shade(c, 0.95))
        self.rim(x0, y0, x1, y1, c, 0.68, 1.2)

    def knob(self, x, y, colour="#C9A44F"):
        self.px(x, y, shade(hexc(colour), 1.12))
        self.px(x, y + 1, shade(hexc(colour), 0.72))

    def lines(self, rows, x0, y0, palette):
        """A drawing by hand: a letter for each pixel, a dot for nothing."""
        for dy, row in enumerate(rows):
            for dx, ch in enumerate(row):
                if ch != ".":
                    self.px(x0 + dx, y0 + dy, hexc(palette[ch]) if isinstance(palette[ch], str) else palette[ch])


# ------------------------------------------------------------------ wood
BOOKS = ["#8C2F2B", "#2F4F6F", "#C9A24B", "#4B6B43", "#6B4C7A", "#B5652F", "#2E2E33", "#D8CDB2", "#7A3B2E", "#3D6D78"]
WOODS = {"noce": ("#6A4830", "#C9A44F"), "castagno": ("#A67C50", "#8A6A3A"), "bianco": ("#E4DFD2", "#B9B4A8")}


def books(a, x0, y0, x1, y1, wood):
    """A shelf of books standing side by side, a gap here and there."""
    a.flat(x0, y0, x1, y1, shade(wood, 0.42), 0.05)
    x = x0
    while x < x1:
        wide = a.rng.choice((1, 1, 2, 2))
        if a.rng.random() < 0.1:
            x += 2
            continue
        c, low = hexc(a.rng.choice(BOOKS)), a.rng.choice((0, 0, 1, 1, 2))
        for k in range(min(wide, x1 - x)):
            for y in range(y0 + low, y1):
                f = (1.08 if k == 0 else 0.86) * (1.25 if y in (y0 + low + 1, y1 - 2) and wide > 1 else 1)
                a.px(x + k, y, shade(c, f))
        x += wide


def mobili(name):
    """
    64x64, the furniture of wood in one finish:
      (0,0)-(16,32)    wardrobe, two doors          (16,0)-(32,32)   sideboard: glass doors with the good service, wooden ones below
      (32,0)-(48,32)   bookcase                     (48,0)-(64,14)   chest of drawers     (48,14)-(64,24)  bedside table
      (48,24)-(64,32)  drawers of a desk            (0,32)-(16,48)   boards upright       (16,32)-(32,48)  boards lying
      (32,32)-(48,48)  mirror in its frame          (48,32)-(64,48)  white marble         (0,48)-(16,64)   headboard
      (16,48)-(32,64)  the dark inside              (32,48)-(64,58)  low cabinet of the television, two blocks wide
    """
    colour, metal = WOODS[name]
    base = hexc(colour)
    a = Sheet(64, 64, 1871 + len(name))
    a.wood(0, 0, 16, 32, base)
    a.rim(0, 0, 16, 32, base)
    for x in range(16):
        a.px(x, 1, shade(base, 1.22))
        a.px(x, 2, shade(base, 0.66))
        a.px(x, 29, shade(base, 0.66))
    for x0 in (1, 8):
        a.panel(x0 + 1, 4, x0 + 6, 14, base)
        a.panel(x0 + 1, 16, x0 + 6, 28, base)
    for y in range(3, 29):
        a.px(7, y, shade(base, 0.55))
        a.px(8, y, shade(base, 1.12))
    a.knob(6, 15, metal)
    a.knob(9, 15, metal)
    # the sideboard: plates on edge and glasses behind the panes
    a.wood(16, 0, 32, 32, base)
    a.rim(16, 0, 32, 32, base)
    for x0 in (17, 24):
        a.flat(x0, 3, x0 + 7, 16, shade(base, 0.45), 0.04)
        for y in (9, 15):
            for x in range(x0, x0 + 7):
                a.px(x, y, shade(base, 0.9))
        for cx in (x0 + 1, x0 + 4):
            a.lines([".b.", "bwb", ".b."], cx, 5, {"b": "#3E6BA5", "w": "#F1EEE4"})
        for cx in (x0 + 1, x0 + 3, x0 + 5):
            a.lines(["g", "g", "h"], cx, 12, {"g": "#BFD6D6", "h": "#8FA7A8"})
        a.px(x0 + 5, 4, hexc("#DCE8E8"))
        a.px(x0 + 4, 5, hexc("#B9CBCB"))
        a.rim(x0, 3, x0 + 7, 16, base, 0.6, 1.1)
    for x0 in (17, 24):
        a.panel(x0, 19, x0 + 7, 30, base)
    a.knob(22, 23, metal)
    a.knob(25, 23, metal)
    for x in range(16, 32):
        a.px(x, 17, shade(base, 1.2))
        a.px(x, 18, shade(base, 0.62))
    # the bookcase
    a.wood(32, 0, 48, 32, base)
    a.rim(32, 0, 48, 32, base)
    for y in (2, 9, 16, 23):
        books(a, 33, y, 47, y + 6, base)
        for x in range(33, 47):
            a.px(x, y + 6, shade(base, 1.12))
    # three drawers, one and a door, two
    a.wood(48, 0, 64, 14, base, "x")
    a.rim(48, 0, 64, 14, base)
    for y in (1, 5, 9):
        a.rim(49, y, 63, y + 4, base, 1.12, 0.6)
        a.knob(52, y + 1, metal)
        a.knob(59, y + 1, metal)
    a.wood(48, 14, 64, 24, base, "x")
    a.rim(50, 15, 62, 18, base, 1.12, 0.6)
    a.panel(50, 18, 62, 24, base)
    a.knob(55, 16, metal)
    a.knob(60, 20, metal)
    a.wood(48, 24, 64, 32, base, "x")
    for x0 in (48, 56):
        a.rim(x0, 24, x0 + 8, 28, base, 1.12, 0.6)
        a.rim(x0, 28, x0 + 8, 32, base, 1.12, 0.6)
        a.knob(x0 + 3, 25, metal)
        a.knob(x0 + 3, 29, metal)
    a.wood(0, 32, 16, 48, base)
    a.wood(16, 32, 32, 48, base, "x")
    # the mirror: a pale room in it, a slanting gleam
    a.wood(32, 32, 48, 48, base)
    for y in range(34, 46):
        for x in range(34, 46):
            gleam = 1.14 if (x + y) % 17 in (0, 1, 2) else 1.0
            a.px(x, y, shade(hexc("#B9CDD2"), gleam * (1.05 - (y - 34) * 0.012)))
    a.rim(33, 33, 47, 47, base, 0.62, 1.2)
    for y in range(32, 48):
        for x in range(48, 64):
            v = math.sin(x * 0.6 + 1.9 * math.sin(y * 0.45))
            a.px(x, y, shade(hexc("#E7E4DC"), 1 + 0.02 * v - (0.09 if abs(v) < 0.09 else 0)))
    # the headboard: a curved top, a panel
    a.wood(0, 48, 16, 64, base)
    a.rim(0, 48, 16, 64, base)
    a.panel(2, 51, 14, 62, base)
    a.flat(16, 48, 32, 64, shade(base, 0.4), 0.05)
    a.wood(32, 48, 64, 58, base, "x")
    a.rim(32, 48, 64, 58, base)
    for x0, x1 in ((33, 43), (53, 63)):
        a.panel(x0, 50, x1, 57, base)
    a.flat(44, 50, 52, 57, shade(base, 0.4), 0.05)
    for x in range(44, 52):
        a.px(x, 53, shade(base, 1.0))
    a.knob(42, 53, metal)
    a.knob(53, 53, metal)
    a.save("mobili_" + name)


# ------------------------------------------------------------------ beds and cloth
def letto(name, cover, stripe, fold):
    """
    64x64, what lies on the beds in one colour:
      (0,0)-(32,32)   the bed seen from above, its head at the top: the mattress under the pillows, the sheet folded over, the blanket
      (32,0)-(48,32)  the same of a single bed     (0,32)-(32,40)  the blanket hanging over the side     (32,32)-(44,40)  a pillow
      (44,32)-(52,40) the sheet                    (0,40)-(32,48)  the blanket at the foot
    """
    a = Sheet(64, 64, 1905 + len(name))
    cover, stripe, fold = hexc(cover), hexc(stripe), hexc(fold)

    def quilt(x0, x1, y0, y1):
        for y in range(y0, y1):
            for x in range(x0, x1):
                soft = 0.05 * math.sin((x - x0) * 0.55) * math.sin(y * 0.5)
                c = cover
                if (x - x0) % 8 == 0 or (y - y0) % 8 == 0:
                    c = shade(cover, 0.9)
                elif (x - x0) % 8 == 4 and (y - y0) % 8 == 4:
                    c = stripe
                a.px(x, y, shade(c, 1 + soft + a.rng.uniform(-0.02, 0.02)))

    for x0, x1 in ((0, 32), (32, 48)):
        a.flat(x0, 0, x1, 9, "#EFECE4", 0.02)
        a.flat(x0, 9, x1, 13, fold, 0.02)
        for x in range(x0, x1):
            a.px(x, 12, shade(fold, 0.86))
            a.px(x, 9, shade(fold, 1.05))
        quilt(x0, x1, 13, 32)
    quilt(0, 32, 32, 40)
    quilt(0, 32, 40, 48)
    for x in range(32):
        for y in (39, 47):
            a.px(x, y, stripe if x % 2 else shade(cover, 0.8))
    a.flat(32, 32, 44, 40, "#F4F1EA", 0.015)
    a.rim(32, 32, 44, 40, "#F4F1EA", 1.02, 0.88)
    a.flat(44, 32, 52, 40, "#EFECE4", 0.015)
    a.save("letto_" + name)


def letto_ferro():
    """64x32: (0,0)-(32,22) the headboard of wrought iron with its painted medallion, cut out; (32,0)-(64,14) the foot; (0,24)-(16,32) iron."""
    a = Sheet(64, 32, 1880)
    iron, light = hexc("#2E2F33"), hexc("#5A5C62")

    def line(x, y, c=iron):
        a.px(int(round(x)), int(round(y)), c)

    for y in range(2, 22):  # the posts with their brass balls
        for x in (0, 31):
            line(x, y)
    for x in (0, 31):
        a.px(x, 0, hexc("#D8B65A"))
        a.px(x, 1, hexc("#A8843A"))
    for x in range(32):  # the arch and the rails
        y = 8 - 7 * math.sin(math.pi * (x + 0.5) / 32)
        line(x, y)
        line(x, y + 1, light if 8 < x < 24 else iron)
        line(x, 13, light)
        line(x, 20)
    for x in range(3, 31, 3):
        for y in range(14, 20):
            line(x, y)
    for k, cx in enumerate((7, 24)):  # the scrolls
        for t in range(26):
            r, w = 3.2 - t * 0.11, t * 0.42
            line(cx + r * math.cos(w) * (1 if k else -1), 10 - r * math.sin(w) * 0.8, light if t % 5 == 0 else iron)
    for y in range(3, 13):  # the medallion: the sea, a sail
        for x in range(11, 21):
            d = ((x - 15.5) / 5.0) ** 2 + ((y - 7.5) / 5.0) ** 2
            if d <= 1.0:
                a.px(x, y, hexc("#C9A24B") if d > 0.72 else hexc("#A9CBD8") if y < 8 else hexc("#4F86A0"))
    for x, y in ((15, 5), (15, 6), (16, 6), (15, 7), (16, 7), (17, 7)):
        a.px(x, y, hexc("#F3EFE2"))
    a.px(15, 8, hexc("#7A4A2E"))
    a.px(16, 8, hexc("#7A4A2E"))
    for x in (32, 63):
        for y in range(1, 14):
            line(x, y)
        a.px(x, 0, hexc("#D8B65A"))
    for x in range(32, 64):
        line(x, 3, light)
        line(x, 12)
    for x in range(35, 63, 3):
        for y in range(4, 12):
            line(x, y)
    a.flat(0, 24, 16, 32, "#34353A", 0.08)
    a.save("letto_ferro")


SOFAS = {"verde": ("#7F9472", "#5E7153"), "bordeaux": ("#8A3A3C", "#6A2A2D"), "grigio": ("#9A9A98", "#757674"), "beige": ("#CDB893", "#A8936F")}


def divano(name):
    """32x32: (0,0)-(16,16) the cloth; (16,0)-(32,16) a cushion with its seam; (0,16)-(16,26) the crocheted doily, cut out; (16,16)-(24,24)
    the feet of wood; (16,24)-(32,32) the cloth in shadow."""
    base, dark = (hexc(c) for c in SOFAS[name])
    a = Sheet(32, 32, 1965 + len(name))
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(base, (1.03 if (x + y) % 2 else 0.97) + a.rng.uniform(-0.025, 0.025)))
            soft = 1.05 - 0.10 * (((x - 7.5) / 8) ** 2 + ((y - 7.5) / 8) ** 2)
            a.px(16 + x, y, shade(base, soft * (1.02 if (x + y) % 2 else 0.98)))
    a.rim(16, 0, 32, 16, base, 1.08, 0.74)
    for y in range(10):
        for x in range(16):
            edge = y == 9 and x % 2 == 0
            lace = (x % 4, y % 4) not in ((1, 2), (3, 1), (2, 3)) or y == 0
            if not edge and lace:
                a.px(x, 16 + y, shade(hexc("#F4EFE3"), 1.0 if (x * y) % 5 else 0.93))
    a.wood(16, 16, 24, 24, "#5B3B24")
    a.flat(16, 24, 32, 32, dark, 0.04)
    a.save("divano_" + name)


# ------------------------------------------------------------------ the kitchen
KITCHENS = {  # front, knob, worktop, splashback, side
    "muratura": ("#EFE9DC", "#C9A44F", "maiolica", "maiolica", "#EFE9DC"),
    "legno": ("#8A6240", "#C9A44F", "#D9D2C2", "#E6DDC8", "#8A6240"),
    "bianca": ("#E9E9E6", "#9EA2A4", "#5C5F63", "#C9D2D4", "#DCDCD8"),
}


def cucina(name):
    """
    64x64, one kitchen:
      (0,0)-(16,14)   door and drawer      (16,0)-(32,14)  the oven         (32,0)-(48,14)  the doors under the sink
      (48,0)-(64,14)  the wall cupboard    (0,16)-(16,32)  worktop          (16,16)-(32,32) the hob         (32,16)-(48,32) the sink
      (48,16)-(64,32) the side             (0,32)-(16,48)  the splashback   (16,32)-(32,48) the hood        (32,32)-(48,48) steel
      (48,32)-(64,48) the coffee pot (0-5), a saucepan (5-12), tiles (12-16)
    """
    front, metal, top, splash, side = KITCHENS[name]
    front, side = hexc(front), hexc(side)
    a = Sheet(64, 64, 1938 + len(name))

    def maiolica(x0, y0, x1, y1):
        for y in range(y0, y1):
            for x in range(x0, x1):
                u, v = (x - x0) % 4, (y - y0) % 4
                c = hexc("#CFC9B8") if u == 3 or v == 3 else hexc("#3F67A8") if (u, v) == (1, 1) else hexc("#DDB046") if u == v else hexc("#F0ECE0")
                a.px(x, y, shade(c, 1 + a.rng.uniform(-0.02, 0.02)))

    def surface(x0, y0, x1, y1, what):
        if what == "maiolica":
            maiolica(x0, y0, x1, y1)
        else:
            a.flat(x0, y0, x1, y1, what, 0.03)

    def cupboard(x0, y0, x1, y1, doors):
        if name == "legno":
            a.wood(x0, y0, x1, y1, front)
        else:
            a.flat(x0, y0, x1, y1, front, 0.015)
        step = (x1 - x0) // doors
        for k in range(doors):
            d0, d1 = x0 + k * step, x0 + (k + 1) * step
            if name == "legno":
                a.panel(d0 + 1, y0 + 1, d1 - 1, y1 - 1, front)
            a.rim(d0, y0, d1, y1, front, 1.08, 0.74)
            a.knob(d1 - 2 if k == 0 else d0 + 1, (y0 + y1) // 2 - 2, metal)

    def curtain(x0, y0, x1, y1):
        """The little curtain of the kitchens of masonry, on its wire."""
        a.flat(x0, y0, x1, y1, shade(side, 0.98), 0.015)
        for y in range(y0 + 2, y1 - 1):
            for x in range(x0 + 2, x1 - 2):
                c = hexc("#C9574A") if (x + y) % 4 == 0 or (x - y) % 4 == 0 else hexc("#F0E6D6")
                a.px(x, y, shade(c, 1.05 if (x - x0) % 3 else 0.82))
        for x in range(x0 + 1, x1 - 1):
            a.px(x, y0 + 1, hexc("#8A7A5E"))

    if name == "muratura":
        curtain(0, 0, 16, 14)
        curtain(32, 0, 48, 14)
    else:
        cupboard(0, 4, 16, 14, 1)
        a.flat(0, 0, 16, 4, front, 0.015)
        a.rim(0, 0, 16, 4, front, 1.08, 0.74)
        a.knob(7, 1, metal)
        cupboard(32, 0, 48, 14, 2)
    cupboard(48, 0, 64, 14, 2)
    # the oven: its knobs, the glass, the handle
    steel = hexc("#B9BDBF") if name != "muratura" else hexc("#E8E4DA")
    a.flat(16, 0, 32, 14, steel, 0.02)
    for x in (18, 21, 24, 27, 29):
        a.px(x, 1, hexc("#33353A"))
    a.rim(17, 4, 31, 13, steel, 1.1, 0.66)
    for x in range(19, 29):
        a.px(x, 5, hexc("#E8ECEE"))
    for y in range(7, 12):
        for x in range(19, 29):
            a.px(x, y, shade(hexc("#24262B"), 1.7 if (x + y) % 9 == 0 else 1.0))
    for x0 in (0, 16, 32):
        surface(x0, 16, x0 + 16, 32, top)
        for x in range(x0, x0 + 16):  # the edge towards the cook
            a.px(x, 16, shade(a.img.getpixel((x, 16)), 0.86))
    a.flat(18, 18, 30, 30, "#3A3C41" if name != "muratura" else "#D9D9D4", 0.03)
    for cx, cy in ((21, 21), (26, 21), (21, 26), (26, 26)):
        for dx, dy in ((0, -1), (1, 0), (0, 1), (-1, 0), (1, 1), (-1, -1), (1, -1), (-1, 1)):
            a.px(cx + dx, cy + dy, hexc("#1E1F22"))
        a.px(cx, cy, hexc("#8C9094"))
    a.flat(34, 19, 46, 29, "#AEB3B6", 0.02)
    a.rim(34, 19, 46, 29, "#AEB3B6", 0.62, 1.15)
    for y in range(21, 28):
        for x in range(36, 44):
            a.px(x, y, shade(hexc("#8E9498"), 1 - 0.02 * (y - 21)))
    a.px(39, 24, hexc("#3A3D40"))
    a.px(40, 24, hexc("#3A3D40"))
    if name == "legno":
        a.wood(48, 16, 64, 32, side)
    else:
        a.flat(48, 16, 64, 32, side, 0.015)
    surface(0, 32, 16, 48, splash)
    if splash != "maiolica":
        for k in range(16):
            for e in (35, 39, 43, 47):
                a.px(k, e, shade(hexc(splash), 0.86))
                a.px(e - 32, 32 + k, shade(hexc(splash), 0.86))
    a.flat(16, 32, 32, 48, steel if name != "muratura" else "#EFE9DC", 0.02)
    for x in range(16, 32):
        a.px(x, 46, shade(steel, 0.7))
        a.px(x, 47, shade(steel, 0.9))
    a.flat(32, 32, 48, 48, "#C2C6C8", 0.02)
    for y in range(32, 48):
        a.px(33, y, hexc("#E4E8EA"))
    a.flat(48, 32, 53, 48, "#B7BBBE", 0.03)
    for y in range(32, 48):
        a.px(49, y, hexc("#E6E9EB"))
        a.px(52, y, hexc("#7E8488"))
    for x in range(48, 53):
        a.px(x, 37, hexc("#6E7478"))
        a.px(x, 32, hexc("#2B2C30"))
    a.flat(53, 32, 60, 48, "#B5432F", 0.03)
    for x in range(53, 60):
        a.px(x, 32, hexc("#D8D9DA"))
        a.px(x, 39, hexc("#8C2F20"))
    maiolica(60, 32, 64, 48)
    a.save("cucina_" + name)


# ------------------------------------------------------------------ the bathroom
def bagno():
    """
    64x64:
      (0,0)-(16,16)   white vitreous china      (16,0)-(32,8)   chrome               (16,8)-(32,16)   towel with its stripe
      (32,0)-(48,16)  the seat of the toilet    (48,0)-(64,16)  the bidet from above
      (0,16)-(16,32)  the washbasin from above  (16,16)-(48,32) the bathtub from above, two blocks long   (48,16)-(64,32) the washing machine
      (0,32)-(16,48)  the tray of the shower    (16,32)-(32,64) its glass, half transparent               (32,32)-(48,48) the mirror with its lamp
      (48,32)-(56,40) bottles                   (56,32)-(64,40) lit glass            (48,40)-(64,56) bath mat
    """
    a = Sheet(64, 64, 1958)
    china = hexc("#F1F2EF")
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(china, 1.0 - 0.006 * y + a.rng.uniform(-0.006, 0.006)))
    a.flat(16, 0, 32, 8, "#C9CED1", 0.02)
    for x in range(16, 32):
        a.px(x, 2, hexc("#F4F7F8"))
        a.px(x, 6, hexc("#83898D"))
    for y in range(8, 16):
        for x in range(16, 32):
            c = hexc("#5E8FA8") if y in (12, 13) else hexc("#E9E4D6")
            a.px(x, y, shade(c, 1.02 if (x + y) % 2 else 0.96))

    def basin(x0, y0, cx, cy, rx, ry, water, drain=None):
        """An oval hollow in china, its far side in shadow."""
        for y in range(y0, y0 + 16):
            for x in range(x0, x0 + 16):
                a.px(x, y, shade(china, 1 + a.rng.uniform(-0.006, 0.006)))
                d = ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2
                if d < 1:
                    f = 0.80 + 0.12 * (y + 0.5 - cy) / ry + 0.06 * d
                    a.px(x, y, shade(hexc(water), f))
                elif d < 1.35:
                    a.px(x, y, shade(china, 0.93))
        if drain:
            a.px(drain[0], drain[1], hexc("#7C8286"))

    basin(32, 0, 40, 9, 4.6, 5.4, "#DCE6E6")
    for x in range(34, 46):
        a.px(x, 2, shade(china, 0.8))
    basin(48, 0, 56, 9, 3.8, 5.2, "#E6EBE9", (56, 9))
    basin(0, 16, 8, 25, 6.0, 4.6, "#E2E8E6", (8, 25))
    a.px(7, 18, hexc("#C9CED1"))
    a.px(8, 18, hexc("#F4F7F8"))
    for y in range(16, 32):
        for x in range(16, 48):
            edge = min(x - 16, 47 - x, y - 16, 31 - y)
            a.px(x, y, shade(china, 1.0 if edge < 2 else 0.78 if edge == 2 else 0.9 - 0.004 * (y - 16)))
    a.px(43, 24, hexc("#7C8286"))
    machine = hexc("#ECEDEB")
    a.flat(48, 16, 64, 32, machine, 0.01)
    a.rim(48, 16, 64, 32, machine, 1.02, 0.78)
    for x in range(49, 63):
        a.px(x, 19, shade(machine, 0.8))
    for x in (50, 51, 52):
        a.px(x, 17, hexc("#5E8FA8"))
    a.px(60, 17, hexc("#3A3D42"))
    a.px(61, 18, hexc("#3A3D42"))
    for y in range(20, 31):
        for x in range(50, 62):
            d = math.hypot(x + 0.5 - 56, y + 0.5 - 25.5)
            if d < 5.4:
                a.px(x, y, hexc("#9EA4A8") if d > 4.2 else shade(hexc("#33454F"), 1.5 if (x - y) % 7 == 0 else 1.0) if d < 3.4 else hexc("#6E757A"))
    a.flat(0, 32, 16, 48, china, 0.008)
    a.rim(0, 32, 16, 48, china, 1.0, 0.85)
    for y in range(35, 46, 2):
        for x in range(3, 13, 2):
            a.px(x, y, shade(china, 0.86))
    a.px(8, 34, hexc("#7C8286"))
    for y in range(32, 64):
        for x in range(16, 32):
            frame = x in (16, 31) or y in (32, 63)
            gleam = (x + y) % 23 in (0, 1)
            a.px(x, y, hexc("#C3C8CB") if frame else (222, 238, 240, 150) if gleam else (186, 212, 216, 96))
    for y in range(32, 48):
        for x in range(32, 48):
            a.px(x, y, shade(hexc("#BCD0D5"), 1.14 if (x + y) % 13 in (0, 1) else 1.03 - 0.01 * (y - 34)))
    a.rim(32, 34, 48, 48, "#C3C8CB", 1.1, 0.7)
    a.flat(32, 32, 48, 34, "#D9DDDF", 0.01)
    for x, c in ((48, "#7FB08A"), (50, "#E3C25A"), (52, "#C76B8A"), (54, "#E9E9E4")):
        for y in range(33, 40):
            a.px(x, y, shade(hexc(c), 1.08))
            a.px(x + 1, y, shade(hexc(c), 0.82))
        a.px(x, 32, hexc("#F2F2EE"))
    a.flat(56, 32, 64, 40, "#FFF3CF", 0.01)
    for y in range(40, 56):
        for x in range(48, 64):
            a.px(x, y, shade(hexc("#7FA3B5") if (x // 2 + y // 2) % 2 else hexc("#93B4C3"), 1 + a.rng.uniform(-0.05, 0.05)))
    a.save("bagno")


# ------------------------------------------------------------------ the things that plug in
def elettro():
    """
    64x64:
      (0,0)-(16,32)   the refrigerator      (16,0)-(32,32)  its side         (32,0)-(48,10)  a flat screen, dark    (48,0)-(64,10) the same, on
      (32,10)-(44,20) an old television     (48,10)-(60,20) the same, on     (44,10)-(48,20) black plastic
      (32,20)-(48,32) lacquered white metal (48,20)-(64,32) radiator
      (0,32)-(16,48)  the fan of the stand, cut out    (16,32)-(32,40) a lampshade of cloth, lit    (16,40)-(32,48) brass
      (32,32)-(48,40) a ceiling lamp of glass, lit     (32,40)-(48,44) neon tubes, lit  (32,44)-(48,48) their case  (48,32)-(64,48) white
      (0,48)-(16,64)  computer screen, on   (16,48)-(32,56) keyboard         (16,56)-(32,64) black   (32,48)-(48,64) beige plastic of the case
    """
    a = Sheet(64, 64, 1979)
    white = hexc("#E9EAE7")
    a.flat(0, 0, 16, 32, white, 0.008)
    a.rim(0, 0, 16, 32, white, 1.03, 0.78)
    for x in range(1, 15):
        a.px(x, 10, shade(white, 0.7))
        a.px(x, 11, shade(white, 1.04))
    for y in list(range(4, 8)) + list(range(13, 20)):
        a.px(2, y, hexc("#9FA5A8"))
        a.px(3, y, hexc("#7A8084"))
    a.lines(["rr", "rr"], 8, 3, {"r": "#C9574A"})
    a.lines(["yy.", "yyg", ".gg"], 10, 14, {"y": "#E5C45C", "g": "#5E9C6C"})
    a.lines(["ppp", "ppp", "ppp", "ppp"], 6, 16, {"p": "#F4F0DE"})
    a.lines(["k.k"], 6, 17, {"k": "#8C8C84"})
    a.flat(16, 0, 32, 32, shade(white, 0.94), 0.008)
    dark = hexc("#1B1D21")
    for x0, on in ((32, False), (48, True)):
        a.flat(x0, 0, x0 + 16, 10, dark, 0.03)
        for y in range(1, 9):
            for x in range(x0 + 1, x0 + 15):
                if not on:
                    a.px(x, y, shade(hexc("#2A2E36"), 1.5 if (x - x0 + y) in (9, 10, 11) else 1.0))
                else:  # a match: the field, the lines, the players in the colours of nobody
                    a.px(x, y, hexc("#9EC3DA") if y < 3 else shade(hexc("#4F9A4B"), 1.06 if (x // 2) % 2 else 0.96))
        if on:
            for x, y, c in ((x0 + 4, 5, "#E8E4D4"), (x0 + 5, 6, "#B5432F"), (x0 + 9, 4, "#E8E4D4"), (x0 + 11, 6, "#B5432F"), (x0 + 7, 7, "#F8F8F4")):
                a.px(x, y, hexc(c))
            for y in range(3, 9):
                a.px(x0 + 8, y, hexc("#D8E8D4"))
    for x0, on in ((32, False), (48, True)):  # the old one in its case of false wood
        a.wood(x0, 10, x0 + 12, 20, "#7A5A3A", "x")
        for y in range(11, 18):
            for x in range(x0 + 1, x0 + 9):
                corner = (x in (x0 + 1, x0 + 8)) and y in (11, 17)
                c = hexc("#39434B") if not on else hexc(["#D8D8D0", "#A8B4BC", "#7C8890"][(x // 2 + y // 2) % 3])
                a.px(x, y, dark if corner else shade(c, 1.3 if (x - x0 + y) == 16 else 1.0))
        a.px(x0 + 10, 12, hexc("#D8CDB2"))
        a.px(x0 + 10, 14, hexc("#D8CDB2"))
        for y in (16, 18):
            a.px(x0 + 10, y, dark)
    a.flat(44, 10, 48, 20, dark, 0.04)
    a.flat(32, 20, 48, 32, "#EDEDEA", 0.008)
    for y in range(20, 32):
        for x in range(48, 64):
            a.px(x, y, shade(hexc("#EDEBE4"), 0.74 if x % 2 == 0 else 1.0) if 21 < y < 30 else shade(hexc("#EDEBE4"), 0.95))
    for y in range(32, 48):
        for x in range(16):
            u, v = x - 7.5, y - 39.5
            d, w = math.hypot(u, v), math.atan2(v, u)
            if 7.0 < d < 8.0 or d < 1.4:
                a.px(x, y, hexc("#D5D8DA") if d > 2 else hexc("#4F86A0"))
            elif d < 7.0:
                blade = math.sin(w * 3 + d * 0.35) > 0.25
                wire = int(round(d)) in (3, 5) or abs(math.sin(w * 6)) < 0.14
                if blade:
                    a.px(x, y, (138, 176, 196, 235))
                elif wire:
                    a.px(x, y, (206, 210, 212, 255))
    for y in range(32, 40):
        for x in range(16, 32):
            a.px(x, y, shade(hexc("#F6E3B4"), 1.04 - 0.02 * (y - 32) - (0.1 if (x - 16) % 4 == 3 else 0)))
    for x in range(16, 32):
        a.px(x, 39, hexc("#C99A5A"))
        a.px(x, 32, hexc("#D9B878"))
    a.flat(16, 40, 32, 48, "#C2A050", 0.06)
    for x in range(16, 32):
        a.px(x, 41, hexc("#EBD48E"))
    for y in range(32, 40):
        for x in range(32, 48):
            d = math.hypot((x - 39.5) / 8, (y - 35.5) / 4)
            a.px(x, y, shade(hexc("#FFF6DC"), 1.0 if d < 0.9 else 0.9))
    a.flat(32, 40, 48, 44, "#FBFDFF", 0.005)
    a.flat(32, 44, 48, 48, "#C9CCCC", 0.02)
    a.flat(48, 32, 64, 48, white, 0.01)
    a.flat(0, 48, 16, 64, "#23262B", 0.03)
    for y in range(50, 61):
        for x in range(1, 15):
            a.px(x, y, hexc("#DCE9F0") if (y - 50) % 2 == 0 and 2 < x < 13 - (y * 5) % 4 else hexc("#3F6F94"))
    for y in range(48, 56):
        for x in range(16, 32):
            a.px(x, y, hexc("#CFCBBE") if x % 2 or y % 2 else hexc("#8F8C82"))
    a.flat(16, 56, 32, 64, dark, 0.05)
    a.flat(32, 48, 48, 64, "#CFCABB", 0.015)
    for x in range(34, 46):
        a.px(x, 51, hexc("#8F8C82"))
    a.px(35, 54, hexc("#5E9C6C"))
    a.save("elettro")


# ------------------------------------------------------------------ what hangs on the walls
def quadri():
    """
    64x64: pictures of 16x12 in their gilt frames (the salt pans, a boat, Erice, a family of eighty years ago with no real face);
    (0,16)-(12,28) the clock, (16,16)-(26,30) the calendar with its saint's days, (32,16)-(44,32) an oval mirror, (48,16)-(64,28) the
    print of the Egadi; (0,32)-(16,36) gilt, (0,36)-(16,40) black wood; (16,32)-(32,48) the cork of a board with its notes;
    (32,32)-(48,48) letter boxes of brass; (48,32)-(64,64) the doors of a lift.
    """
    a = Sheet(64, 64, 1931)

    def framed(x0, y0, x1, y1, paint, frame="#B8934A"):
        for y in range(y0, y1):
            for x in range(x0, x1):
                a.px(x, y, paint((x - x0 - 1) / (x1 - x0 - 3), (y - y0 - 1) / (y1 - y0 - 3)))
        a.rim(x0, y0, x1, y1, frame, 1.25, 0.7)

    def c(h, f=1.0):
        return shade(hexc(h), f * a.rng.uniform(0.97, 1.03))

    def saline(u, v):
        if v < 0.45:
            return c("#E9B87A", 1.1 - v * 0.5) if v > 0.25 else c("#A9C4D4")
        if abs(u - 0.7) < 0.14 and v < 0.75:
            return c("#E8DCC0") if v > 0.5 else c("#8C3A2E")
        if v < 0.52:
            return c("#7C8A94")
        if u < 0.5 and v - 0.5 < 0.28 - abs(u - 0.25) * 1.1:
            return c("#F6F4EC")
        return c("#D99A8C") if int(v * 14) % 3 else c("#EBD9CC")

    framed(0, 0, 16, 12, saline)

    def barca(u, v):
        if v < 0.5:
            sail = 0.35 < u < 0.35 + v * 0.75 and v > 0.08
            return c("#F4EFE0") if sail else c("#8FBAD2", 1.05 - v * 0.2)
        if v < 0.66 and 0.25 < u < 0.78:
            return c("#2F6C9E") if v < 0.58 else c("#B03A2E")
        return c("#3E7F97", 1.08 if int(u * 12 + v * 9) % 3 == 0 else 0.95)

    framed(16, 0, 32, 12, barca)

    def erice(u, v):
        hill = 0.72 - 0.5 * math.exp(-((u - 0.5) / 0.28) ** 2)
        if v < hill:
            return c("#B9D0DC") if v > 0.2 else c("#9DBBCE")
        if v - hill < 0.14 and 0.4 < u < 0.62:
            return c("#CFC6B2")
        return c("#6E8A5A") if v < 0.8 else c("#C9B47A")

    framed(32, 0, 48, 12, erice)

    def famiglia(u, v):
        back = c("#B7A88C", 1.0 - v * 0.1)
        for cx, top, body in ((0.2, 0.34, "#4A4038"), (0.42, 0.2, "#3A332C"), (0.64, 0.26, "#6A5E50"), (0.85, 0.46, "#8C7E6A")):
            if abs(u - cx) < 0.055 and top < v < top + 0.17:
                return c("#D9C6A4")
            if abs(u - cx) < 0.1 and v >= top + 0.17:
                return c(body)
            if abs(u - cx) < 0.07 and top - 0.06 < v <= top:
                return c("#3A332C")
        return back

    framed(48, 0, 64, 12, famiglia, "#4A3524")
    for y in range(16, 28):
        for x in range(12):
            d = math.hypot(x - 5.5, y - 21.5)
            if d < 6:
                a.px(x, y, hexc("#6A4830") if d > 4.9 else hexc("#F3EFE2"))
    for x, y in ((5, 18), (6, 18), (5, 25), (6, 25), (2, 21), (2, 22), (9, 21), (9, 22)):
        a.px(x, y, hexc("#3A332C"))
    for x, y in ((5, 21), (5, 20), (5, 19), (6, 22), (7, 22), (8, 22)):
        a.px(x, y, hexc("#1B1D21"))
    a.flat(16, 16, 26, 30, "#F4F0E4", 0.01)
    for y in range(17, 22):
        for x in range(17, 25):
            a.px(x, y, saline((x - 17) / 8, (y - 17) / 5))
    for y in range(23, 29):
        for x in range(17, 25):
            a.px(x, y, hexc("#B5432F") if (x - 17) % 7 == 6 else hexc("#8C8C84") if (x + y) % 2 else hexc("#F4F0E4"))
    for y in range(16, 32):
        for x in range(32, 44):
            d = ((x + 0.5 - 38) / 6) ** 2 + ((y + 0.5 - 24) / 8) ** 2
            if d < 1:
                a.px(x, y, hexc("#B8934A") if d > 0.74 else shade(hexc("#BCD0D5"), 1.14 if (x + y) % 13 in (0, 1) else 1.0))

    def egadi(u, v):
        if v < 0.4:
            return c("#E6D7B4")
        for cx, wide, high in ((0.2, 0.16, 0.22), (0.5, 0.2, 0.3), (0.82, 0.12, 0.2)):
            if v < 0.62 and v > 0.62 - high * max(0, 1 - ((u - cx) / wide) ** 2):
                return c("#8A9A78")
        return c("#A9C4C4") if v > 0.62 else c("#D9DDC8")

    framed(48, 16, 64, 28, egadi, "#4A3524")
    a.flat(0, 32, 16, 36, "#B8934A", 0.08)
    a.flat(0, 36, 16, 40, "#33271E", 0.08)
    a.flat(16, 32, 32, 48, "#B98A55", 0.07)
    for x0, y0, w, h, col in ((18, 34, 5, 6, "#F4F0E4"), (24, 33, 4, 5, "#E5C45C"), (24, 40, 6, 6, "#F4F0E4"), (18, 42, 4, 4, "#9EC3DA")):
        a.flat(x0, y0, x0 + w, y0 + h, col, 0.01)
        for y in range(y0 + 1, y0 + h - 1, 2):
            for x in range(x0 + 1, x0 + w - 1):
                a.px(x, y, shade(hexc(col), 0.66))
        a.px(x0 + w // 2, y0, hexc("#C9302C"))
    a.rim(16, 32, 32, 48, "#6A4830", 1.2, 0.7)
    brass = hexc("#B99A52")
    a.flat(32, 32, 48, 48, brass, 0.03)
    for y0 in range(33, 47, 5):
        for x0 in range(33, 47, 5):
            a.rim(x0, y0, x0 + 4, y0 + 4, brass, 1.25, 0.62)
            a.px(x0 + 1, y0 + 1, hexc("#3A332C"))
            a.px(x0 + 2, y0 + 1, hexc("#3A332C"))
            a.px(x0 + 2, y0 + 2, hexc("#F4F0E4"))
    steel = hexc("#AEB2B2")
    for y in range(32, 64):
        for x in range(48, 64):
            a.px(x, y, shade(steel, (1.1 if (x - 48) % 8 == 1 else 0.96 if (x - 48) % 8 == 7 else 1.0) + a.rng.uniform(-0.02, 0.02)))
        a.px(55, y, hexc("#4A4E50"))
        a.px(56, y, hexc("#6E7476"))
    for y in range(38, 46):
        for x in (52, 53, 58, 59):
            a.px(x, y, hexc("#39434B"))
    a.save("quadri")


# ------------------------------------------------------------------ things
def cose():
    """
    64x64:
      (0,0)-(16,16)   cardboard, a tape across    (16,0)-(32,16)  wicker          (32,0)-(40,16)  a braid of garlic, cut out   (40,0)-(50,14) yellow melons in their net, cut out
      (50,0)-(58,8)   green glass                 (58,0)-(64,8)   red wine        (50,8)-(64,16)  wood of crates
      (0,16)-(16,48)  the larder: preserves of tomato, oil, jars                  (16,16)-(32,48) the shelf of the tools
      (32,16)-(64,36) a bicycle, two blocks long, cut out                         (32,36)-(48,56) coats on their hooks, cut out
      (48,36)-(64,52) leaves of a palm, cut out   (48,52)-(56,60) terracotta      (56,52)-(64,60) earth
      (0,48)-(16,64)  the workbench from above                                    (16,48)-(32,64) dark metal
    """
    a = Sheet(64, 64, 1957)
    card = hexc("#B98F5E")
    a.flat(0, 0, 16, 16, card, 0.03)
    a.rim(0, 0, 16, 16, card, 1.1, 0.75)
    for y in range(16):
        a.px(7, y, hexc("#D8B88A"))
        a.px(8, y, hexc("#CFAC7C"))
    a.lines(["kk.kkk", "k.kkkk"], 1, 11, {"k": "#7A5A3A"})
    for y in range(16):
        for x in range(16, 32):
            over = (x // 2 + y // 2) % 2 == 0
            a.px(x, y, shade(hexc("#B08A50"), (1.12 if over else 0.82) + a.rng.uniform(-0.04, 0.04)))
    for k, y in enumerate(range(1, 15, 2)):
        for x, dy, f in ((33, 0, 1.0), (34, 0, 1.08), (36, 1, 0.94), (37, 1, 1.02), (35, 0, 0.8)):
            a.px(x, y + dy, shade(hexc("#E6D3CF" if (x + k) % 3 else "#B98088"), f))
    for y in range(0, 3):
        a.px(35, y, hexc("#B09A5E"))
    a.px(35, 15, hexc("#B09A5E"))
    for cx, cy, r in ((44.5, 4, 2.6), (46, 8.5, 2.8), (43.5, 11, 2.4)):
        for y in range(14):
            for x in range(40, 50):
                d = math.hypot(x + 0.5 - cx, (y + 0.5 - cy) * 0.9)
                if d < r:
                    net = (x + y) % 3 == 0 or (x - y) % 3 == 0
                    a.px(x, y, hexc("#8C7A3A") if net else shade(hexc("#E8C83E"), 1.12 - 0.1 * d))
    a.px(44, 0, hexc("#8C7A3A"))
    a.px(44, 1, hexc("#8C7A3A"))
    for y in range(8):
        for x in range(50, 58):
            a.px(x, y, (74, 110, 78, 235) if (x - 50) % 4 else (150, 186, 146, 235))
    a.flat(58, 0, 64, 8, "#5E1A24", 0.06)
    a.wood(50, 8, 64, 16, "#C2A070", "x")
    # the larder: four shelves of preserves
    wood = hexc("#A67C50")
    a.wood(0, 16, 16, 48, wood)
    a.rim(0, 16, 16, 48, wood)
    jars = [("#B8301F", "#E8E4D4"), ("#B8301F", "#E8E4D4"), ("#C9A24B", "#8A6A3A"), ("#6E7F3A", "#E8E4D4"), ("#D97B2B", "#8A6A3A")]
    for row, y0 in enumerate((18, 25, 33, 41)):
        a.flat(1, y0, 15, y0 + 6, shade(wood, 0.4), 0.05)
        x = 1
        while x < 14:
            c, lid = jars[0] if row < 2 else a.rng.choice(jars)
            for dy in range(1, 6):
                a.px(x, y0 + dy, hexc(lid) if dy == 1 else shade(hexc(c), 1.15))
                a.px(x + 1, y0 + dy, hexc(lid) if dy == 1 else shade(hexc(c), 0.82))
            x += 3 if a.rng.random() < 0.25 else 2
        for x in range(1, 15):
            a.px(x, y0 + 6, shade(wood, 1.1))
    metal = hexc("#7F868C")
    a.flat(16, 16, 32, 48, metal, 0.04)
    a.rim(16, 16, 32, 48, metal)
    for y0 in (18, 26, 34, 41):
        a.flat(17, y0, 31, y0 + 6, "#33373B", 0.05)
        for x in range(17, 31, 3):
            c = hexc(a.rng.choice(["#B5432F", "#3F67A8", "#C9A24B", "#5E7A4B", "#8C8C84"]))
            for dy in range(a.rng.choice((1, 2, 3)), 6):
                for dx in range(2):
                    a.px(x + dx, y0 + dy, shade(c, 1.1 if dx == 0 else 0.8))
        for x in range(17, 31):
            a.px(x, y0 + 6, shade(metal, 1.15))
    # the bicycle
    black, frame = hexc("#26282C"), hexc("#3F67A8")
    for cx in (39.5, 56.5):
        for t in range(8):
            w = t / 8 * math.pi
            for r in range(-5, 6, 1):
                if (r + t) % 2:
                    a.px(int(cx + r * math.cos(w)), int(29 + r * math.sin(w)), (170, 176, 180, 255))
        for t in range(80):
            w = t / 80 * 2 * math.pi
            a.px(int(cx + 6.4 * math.cos(w)), int(29 + 6.4 * math.sin(w)), black)
        a.px(int(cx), 29, black)

    def bar(x0, y0, x1, y1, c):
        n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
        for k in range(n + 1):
            a.px(int(x0 + (x1 - x0) * k / n), int(y0 + (y1 - y0) * k / n), c)

    for x0, y0, x1, y1 in ((40, 29, 47, 29), (40, 29, 44, 21), (47, 29, 44, 20), (47, 29, 53, 21), (44, 21, 53, 20), (53, 18, 56, 29)):
        bar(x0, y0, x1, y1, frame)
    bar(42, 19, 46, 19, black)
    bar(52, 17, 56, 17, black)
    a.px(47, 30, hexc("#C9A24B"))
    a.px(48, 31, black)
    # the coats
    a.wood(32, 36, 48, 39, "#6A4830", "x")
    for x0, c in ((33, "#3A4654"), (38, "#7A5A3A"), (43, "#8A3A3C")):
        a.px(x0 + 2, 39, hexc("#C9A44F"))
        for y in range(40, 54 - (x0 % 3)):
            for x in range(x0 + (1 if y < 42 else 0), x0 + (4 if y < 42 else 5)):
                a.px(x, y, shade(hexc(c), (0.8 if x - x0 == 2 else 1.05 if x == x0 else 0.95) + a.rng.uniform(-0.03, 0.03)))
    for x in range(38, 43):
        a.px(x, 39, hexc("#4A4038"))
    # the palm
    for k in range(7):
        w = math.radians(200 + k * 23)
        for r in range(1, 10):
            x, y = 56 + r * math.cos(w) * 0.95, 51 + r * math.sin(w) * (1.45 - 0.03 * r) + r * r * 0.03
            for d in (-1, 0, 1):
                if r > 2 or d == 0:
                    a.px(int(x + d * 0.7), int(y + abs(d)), shade(hexc("#4F7F43"), 1.15 - 0.15 * abs(d) - 0.02 * k))
    a.flat(48, 52, 56, 60, "#B4633F", 0.06)
    a.flat(56, 52, 64, 60, "#4A3426", 0.1)
    a.wood(0, 48, 16, 64, "#9A7048", "x")
    for x, y, c in ((3, 51, "#B5432F"), (4, 51, "#B5432F"), (10, 58, "#3F67A8"), (11, 58, "#3F67A8"), (11, 59, "#3F67A8"), (6, 60, "#E8E4D4")):
        a.px(x, y, hexc(c))
    for x in range(8, 14):
        a.px(x, 53, hexc("#9FA5A8"))
    a.flat(16, 48, 32, 64, "#4A4E52", 0.06)
    a.save("cose")


def tovaglie():
    """64x32, the tops of the tables: (0,0)-(16,16) oilcloth with flowers, (16,0)-(32,16) red checks, (32,0)-(48,16) white linen, (48,0)-(64,16)
    green cloth with the Sicilian cards on it; (0,16)-(64,22) the same hanging over the sides; (0,24)-(16,32) laminate, (16,24)-(32,32) tube of metal,
    (32,24)-(48,32) its seat of skai."""
    a = Sheet(64, 32, 1949)

    def cloth(k, paint, edge):
        x0 = 16 * k
        for y in range(16):
            for x in range(16):
                a.px(x0 + x, y, paint(x, y))
        for y in range(6):
            for x in range(16):
                a.px(x0 + x, 16 + y, hexc(edge) if y == 5 else shade(paint(x, y), 0.86 if x % 5 == 4 else 0.97))

    def flowers(x, y):
        u, v = x % 8, y % 8
        if (u, v) in ((3, 3), (3, 4), (4, 3), (4, 4)):
            return hexc("#E5C45C")
        if (u, v) in ((3, 2), (4, 2), (2, 3), (2, 4), (5, 3), (5, 4), (3, 5), (4, 5)):
            return hexc("#C9574A") if (x // 8 + y // 8) % 2 else hexc("#4F86A0")
        if (u, v) in ((6, 6), (1, 6), (6, 1)):
            return hexc("#6E9A5E")
        return shade(hexc("#F1E9D2"), a.rng.uniform(0.98, 1.02))

    def checks(x, y):
        n = (x // 2 % 2) + (y // 2 % 2)
        return shade(hexc(["#F4EFE4", "#DE8F86", "#B5302A"][n]), a.rng.uniform(0.98, 1.02))

    pale, red, gold, blue, green = "#E9E2CC", "#B5432F", "#C9A24B", "#3F67A8", "#5E9C6C"
    cards = {(3, 4): pale, (4, 4): red, (3, 5): pale, (4, 5): pale, (3, 6): blue, (4, 6): pale, (8, 7): pale, (9, 7): gold, (8, 8): pale, (9, 8): pale, (8, 9): green, (9, 9): pale,
             (11, 3): "#7A2E2A", (12, 3): "#A8493F", (11, 4): "#A8493F", (12, 4): "#7A2E2A", (11, 5): "#7A2E2A", (12, 5): "#A8493F", (5, 11): pale, (6, 11): pale, (5, 12): pale, (6, 12): red}
    cloth(0, flowers, "#C9574A")
    cloth(1, checks, "#B5302A")
    cloth(2, lambda x, y: shade(hexc("#F3F0E6"), (0.96 if x % 8 == 0 or y % 8 == 0 else 1.0) * a.rng.uniform(0.985, 1.015)), "#E2DCCB")
    cloth(3, lambda x, y: hexc(cards[(x, y)]) if (x, y) in cards else shade(hexc("#2F6B3A"), 1.03 if (x + y) % 2 else 0.97), "#6A4830")
    a.flat(0, 24, 16, 32, "#D9CFB8", 0.03)
    a.flat(16, 24, 32, 32, "#B5BABD", 0.04)
    for x in range(16, 32):
        a.px(x, 25, hexc("#E6EAEC"))
    a.flat(32, 24, 48, 32, "#3E6B86", 0.04)
    a.save("tovaglie")


if __name__ == "__main__":
    for finish in WOODS:
        mobili(finish)
    letto("crema", "#E9DFC6", "#B98A55", "#F4F0E4")
    letto("bordeaux", "#8A3A3C", "#D9B878", "#F4F0E4")
    letto("azzurro", "#6F93AE", "#E6EEF2", "#F4F0E4")
    letto("verde", "#7E9A72", "#E9E4CF", "#F4F0E4")
    letto("rosa", "#D79AA2", "#F6E6E6", "#F8F2EC")
    letto_ferro()
    for colour in SOFAS:
        divano(colour)
    for kind in KITCHENS:
        cucina(kind)
    bagno()
    elettro()
    quadri()
    cose()
    tovaglie()
    print("done")
