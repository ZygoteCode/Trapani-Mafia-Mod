#!/usr/bin/env python3
"""
Textures of the signs of the city and of what stands along its streets (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, sections 4.2-4.4):
road signs, the traffic light, the pole of the bus stop, the boards of the shops, the plaques of marble and brass, the drinking
fountain, the letter box, the bins, the planters, the playground. Drawn here, deterministic, for the models of tools/gen_strada.py.
The road signs follow the figures of the Regolamento del Codice della strada (D.P.R. 495/1992), which are official and free to use;
no brands, no emblems of firms or offices, no sacred images.

    python tools/gen_strada_textures.py

What has curves is drawn twelve times larger and brought down, its edge cut clean: the game has no half-transparent leaves of metal.
"""
import math
import os

from PIL import Image, ImageDraw, ImageFont

from gen_arredi_textures import ROOT, hexc, shade
from gen_interni_textures import Sheet

FONTS = os.path.join(ROOT, "src", "features", "arredi", "main", "resources", "assets", "trapani_mafia", "font")
RED, BLUE, WHITE, BLACK, ZINC = "#B8201F", "#1C4FA0", "#F4F3EE", "#1E1F22", "#A7ADB1"
OVER = 12


class Pen:
    """Draws in pixels of the texture, with fractions."""

    def __init__(self, image):
        self.d = ImageDraw.Draw(image)

    def c(self, colour):
        return hexc(colour) if isinstance(colour, str) else colour

    def disc(self, x, y, r, colour):
        self.d.ellipse([(x - r) * OVER, (y - r) * OVER, (x + r) * OVER, (y + r) * OVER], fill=self.c(colour))

    def oval(self, x0, y0, x1, y1, colour):
        self.d.ellipse([x0 * OVER, y0 * OVER, x1 * OVER, y1 * OVER], fill=self.c(colour))

    def ring(self, x, y, r, width, colour):
        self.d.ellipse([(x - r) * OVER, (y - r) * OVER, (x + r) * OVER, (y + r) * OVER], outline=self.c(colour), width=round(width * OVER))

    def rect(self, x0, y0, x1, y1, colour, r=0.0):
        self.d.rounded_rectangle([x0 * OVER, y0 * OVER, x1 * OVER - 1, y1 * OVER - 1], radius=r * OVER, fill=self.c(colour))

    def poly(self, points, colour):
        self.d.polygon([(x * OVER, y * OVER) for x, y in points], fill=self.c(colour))

    def line(self, points, colour, width):
        self.d.line([(x * OVER, y * OVER) for x, y in points], fill=self.c(colour), width=round(width * OVER), joint="curve")
        for x, y in points:
            self.disc(x, y, width / 2, colour)

    def arc(self, x0, y0, x1, y1, a, b, colour, width):
        self.d.arc([x0 * OVER, y0 * OVER, x1 * OVER, y1 * OVER], a, b, fill=self.c(colour), width=round(width * OVER))

    def text(self, x, y, words, font, high, colour):
        """Words centred on a point, their capitals {@code high} pixels tall."""
        f = ImageFont.truetype(os.path.join(FONTS, font + ".ttf"), round(high / 0.7 * OVER))
        box = self.d.textbbox((0, 0), words, font=f)
        self.d.text((x * OVER - (box[0] + box[2]) / 2, y * OVER - (box[1] + box[3]) / 2), words, font=f, fill=self.c(colour))


def vector(w, h, draw):
    """What {@code draw} does with a pen, at its right size; a pixel is there or it is not."""
    big = Image.new("RGBA", (w * OVER, h * OVER), (0, 0, 0, 0))
    draw(Pen(big))
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    src, dst = big.load(), out.load()
    for y in range(h):
        for x in range(w):
            n, r, g, b = 0, 0, 0, 0
            for v in range(0, OVER, 2):
                for u in range(0, OVER, 2):
                    p = src[x * OVER + u, y * OVER + v]
                    if p[3] > 127:
                        n, r, g, b = n + 1, r + p[0], g + p[1], b + p[2]
            if n * 2 >= (OVER // 2) ** 2:
                dst[x, y] = (r // n, g // n, b // n, 255)
    return out


def put(a, image, x, y):
    a.img.paste(image, (x, y), image)


# ------------------------------------------------------------------ the figures of the signs
def man(p, x, y, high, colour, step=0.0, skirt=False):
    """Somebody who walks, {@code step} long; {@code y} is under their feet."""
    u = high / 10.0
    p.disc(x, y - 9.1 * u, 1.05 * u, colour)
    p.line([(x, y - 7.2 * u), (x, y - 4.4 * u)], colour, 1.9 * u)
    if skirt:
        p.poly([(x - 0.9 * u, y - 6 * u), (x + 0.9 * u, y - 6 * u), (x + 1.8 * u, y - 2.8 * u), (x - 1.8 * u, y - 2.8 * u)], colour)
    p.line([(x - 0.35 * u, y - 4.4 * u), (x - (0.5 + step) * u, y - 0.4 * u)], colour, 0.95 * u)
    p.line([(x + 0.35 * u, y - 4.4 * u), (x + (0.5 + step) * u, y - 0.4 * u)], colour, 0.95 * u)
    p.line([(x - 0.7 * u, y - 7.2 * u), (x - (1.2 + step * 0.8) * u, y - 4.6 * u)], colour, 0.75 * u)
    p.line([(x + 0.7 * u, y - 7.2 * u), (x + (1.2 + step * 0.8) * u, y - 4.6 * u)], colour, 0.75 * u)


def square(p):
    p.rect(0.4, 0.4, 31.6, 31.6, BLUE, 2)
    p.rect(1.2, 1.2, 30.8, 30.8, WHITE, 1.6)
    p.rect(1.9, 1.9, 30.1, 30.1, BLUE, 1.2)


def triangle(p):
    p.poly([(16, 1.2), (31.6, 29), (0.4, 29)], RED)
    p.disc(16, 2.4, 1.5, RED)
    p.disc(1.7, 28.3, 1.4, RED)
    p.disc(30.3, 28.3, 1.4, RED)
    p.poly([(16, 6.6), (26.9, 26), (5.1, 26)], WHITE)


def no_entry(p):
    p.disc(16, 16, 15.6, RED)
    p.rect(5.4, 12.8, 26.6, 19.2, WHITE)


def no_parking(p):
    p.disc(16, 16, 15.6, RED)
    p.disc(16, 16, 12.2, BLUE)
    p.line([(7.6, 7.6), (24.4, 24.4)], RED, 3.4)


def limit(number):
    def draw(p):
        p.disc(16, 16, 15.6, RED)
        p.disc(16, 16, 12, WHITE)
        p.text(16, 16, number, "segnaletica", 12 if len(number) < 3 else 9.4, BLACK)
    return draw


def one_way(p):
    square(p)
    p.rect(13.4, 12, 18.6, 27, WHITE)
    p.poly([(16, 4.4), (24.4, 14.4), (7.6, 14.4)], WHITE)


def stop(p):
    def octagon(r):
        return [(16 + r * math.cos(math.radians(22.5 + 45 * k)), 16 + r * math.sin(math.radians(22.5 + 45 * k))) for k in range(8)]
    p.poly(octagon(16.6), WHITE)
    p.poly(octagon(15.4), RED)
    p.text(16, 16, "STOP", "segnaletica", 7.6, WHITE)


def give_way(p):
    p.poly([(0.4, 3), (31.6, 3), (16, 30.6)], RED)
    p.disc(1.7, 3.8, 1.4, RED)
    p.disc(30.3, 3.8, 1.4, RED)
    p.disc(16, 29.4, 1.5, RED)
    p.poly([(5.2, 6), (26.8, 6), (16, 25.2)], WHITE)


def crossing(p):
    square(p)
    p.poly([(16, 4), (28.6, 27), (3.4, 27)], WHITE)
    man(p, 16, 23.4, 13.6, BLACK, 1.5)
    for k in range(4):
        p.rect(7.6 + 4.4 * k, 24.2, 10.4 + 4.4 * k, 26, BLACK)


def parking(p):
    square(p)
    p.text(16.4, 16, "P", "segnaletica", 19, WHITE)


def pedestrians(p):
    square(p)
    man(p, 12, 27.4, 21, WHITE, 0.5, True)
    man(p, 22, 27.4, 13.4, WHITE, 0.6)
    p.line([(14.6, 17.6), (19.8, 18.6)], WHITE, 1.5)


def children(p):
    triangle(p)
    man(p, 13, 25, 12.6, BLACK, 1.5)
    man(p, 19.8, 25, 9.6, BLACK, 1.5)
    p.line([(14.6, 18.4), (18.4, 19.4)], BLACK, 1)


def gates(p):
    """A level crossing with its gates: the fence."""
    triangle(p)
    for k in range(4):
        x = 9.6 + 3.7 * k
        p.poly([(x, 24.6), (x, 17), (x + 1, 15.8), (x + 2, 17), (x + 2, 24.6)], BLACK)
    p.rect(8.8, 18, 23.8, 19.4, BLACK)
    p.rect(8.8, 21.6, 23.8, 23, BLACK)


def bends(p):
    triangle(p)
    p.line([(13.6, 24.8), (13.6, 21.2), (18.4, 18.4), (18.4, 15)], BLACK, 2.2)
    p.poly([(18.4, 11.4), (21.4, 15.8), (15.4, 15.8)], BLACK)


def lorry(p, x, y, u, colour):
    """A lorry seen from its side, going to the left, on wheels at y: the box, the cab, the wheels."""
    p.rect(x + 4.4 * u, y - 7.4 * u, x + 15 * u, y - 1.6 * u, colour)
    p.poly([(x + 3.8 * u, y - 1.6 * u), (x + 3.8 * u, y - 6 * u), (x + 1.6 * u, y - 6 * u), (x + 0.4 * u, y - 3.8 * u), (x + 0.4 * u, y - 1.6 * u)], colour)
    for w in (2.6, 10.4, 13):
        p.disc(x + w * u, y - 1.2 * u, 1.35 * u, colour)


def no_lorries(p):
    p.disc(16, 16, 15.6, RED)
    p.disc(16, 16, 12, WHITE)
    lorry(p, 7.4, 20.6, 1.1, BLACK)


def lorry_way(way):
    """The way advised to the lorries: white on blue, the lorry over the arrow."""
    def draw(p):
        square(p)
        lorry(p, 5.6, 15.6, 1.35, WHITE)
        if way == "dritto":
            p.rect(14.6, 21.6, 17.4, 28.6, WHITE)
            p.poly([(16, 17.4), (20.8, 22.6), (11.2, 22.6)], WHITE)
        else:
            s = 1 if way == "destra" else -1
            p.rect(16 - 8, 21.8, 16 + 8, 24.4, WHITE) if s > 0 else p.rect(16 - 8, 21.8, 16 + 8, 24.4, WHITE)
            p.poly([(16 + s * 11, 23.1), (16 + s * 5.6, 18.6), (16 + s * 5.6, 27.6)], WHITE)
    return draw


SIGNS = {"divieto_camion": no_lorries, "porto_sinistra": lorry_way("sinistra"), "porto_destra": lorry_way("destra"), "porto_dritto": lorry_way("dritto"), "divieto_accesso": no_entry, "senso_unico": one_way, "divieto_sosta": no_parking, "stop": stop, "precedenza": give_way, "attraversamento": crossing,
         "parcheggio": parking, "area_pedonale": pedestrians, "bambini": children, "passaggio_livello": gates, "curve": bends,
         "limite_30": limit("30"), "limite_40": limit("40"), "limite_50": limit("50"), "limite_80": limit("80"), "limite_100": limit("100")}


def cartello(name):
    """64x32: the sign, and beside it its back of bare metal with the same outline."""
    a = Sheet(64, 32, 4100 + sum(map(ord, name)))
    face = vector(32, 32, SIGNS[name])
    put(a, face, 0, 0)
    zinc = hexc("#8F9599")
    for y in range(32):
        for x in range(32):
            if face.getpixel((x, y))[3]:
                a.px(32 + x, y, shade(zinc, 1.06 - 0.006 * y + a.rng.uniform(-0.025, 0.025)))
    for y in (10, 22):
        for x in range(32):
            if face.getpixel((x, y))[3]:
                a.px(32 + x, y, shade(zinc, 1.22))
                a.px(32 + x, y + 1, shade(zinc, 0.74))
    a.save("cartello_" + name)


# ------------------------------------------------------------------ what they are made of
def strada():
    """
    128x64, squares of 16:
      row 0  galvanised steel, dark grey paint, green cast iron, white marble, brass, red enamel, concrete, terracotta
      row 1  white enamel, blue enamel, black rubber, tufa, orange enamel, a bar red and white, brown wood, the back of a sign
      row 2  green enamel, yellow enamel, dark earth, grey plastic, a panel of solar cells, glass, iron painted black, light grey paint
      row 3  the cream cast stone of the parapet of the seafront, stained by the rain and the salt; the orange yellow of the poles of the
             traffic lights; the frosted glass of a lamp; the trodden earth of a flower bed
    """
    a = Sheet(128, 64, 4000)
    rows = [["#A7ADB1", "#3A3D40", "#2F4B3A", "#ECEAE4", "#B8943E", "#B3241F", "#B9B5AA", "#B5623C"],
            ["#EDECE7", "#24539C", "#26272A", "#D9C08C", "#E07A26", None, "#7A5638", "#8F9599"],
            ["#3E7A4C", "#E2B62E", "#5A4330", "#6F757A", None, "#A9C3CC", "#222326", "#C3C7C9"]]
    for r, row in enumerate(rows):
        for k, c in enumerate(row):
            x0, y0 = 16 * k, 16 * r
            if c is None:
                continue
            rough = {"#B9B5AA": 0.06, "#D9C08C": 0.07, "#B5623C": 0.05, "#5A4330": 0.14}.get(c, 0.02)
            a.flat(x0, y0, x0 + 16, y0 + 16, c, rough)
            if c in ("#A7ADB1", "#3A3D40", "#8F9599", "#B8943E"):
                for y in range(16):
                    a.px(x0 + 3, y0 + y, shade(hexc(c), 1.2))
                    a.px(x0 + 12, y0 + y, shade(hexc(c), 0.82))
    for k in range(5):  # the veins of the marble
        x = 49 + 3 * k
        for y in range(16):
            a.px(48 + (x + y // 2 + (y % 5 == 0)) % 16, y, shade(hexc("#CFCDC8"), 1 + a.rng.uniform(-0.04, 0.04))) if (y + k) % 4 else None
    for y in range(16):
        for x in range(16):
            a.px(80 + x, 16 + y, shade(hexc(RED if (x + y) // 4 % 2 else WHITE), 1 + a.rng.uniform(-0.02, 0.02)))
    a.wood(96, 16, 112, 32, "#7A5638")
    for y in range(16):
        for x in range(16):
            line = x % 5 == 0 or y % 5 == 0
            a.px(64 + x, 32 + y, hexc("#8FA3B5") if line else shade(hexc("#1E2F55"), 1 + 0.02 * ((x + y) % 7)))
    for k in range(16):
        a.px(80 + k, 47 - k, hexc("#D5E4E8"))
        a.px(80 + k, min(47, 48 - k + 1), hexc("#C4D8DE"))
    a.flat(0, 48, 16, 64, "#DAD3C3", 0.05)
    for x, long in ((2, 9), (5, 5), (9, 12), (13, 6)):
        for y in range(long):
            a.px(x, 48 + y, shade(hexc("#BDB5A4"), 1 + 0.02 * y))
    a.flat(16, 48, 32, 64, "#E0962C", 0.02)
    for y in range(16):
        a.px(19, 48 + y, shade(hexc("#E0962C"), 1.16))
        a.px(28, 48 + y, shade(hexc("#E0962C"), 0.8))
    a.flat(32, 48, 48, 64, "#FFF1CF", 0.02)
    a.flat(48, 48, 64, 64, "#5F4A36", 0.12)
    for _ in range(26):  # dead leaves, pebbles, a blade of grass
        a.px(48 + a.rng.randrange(16), 48 + a.rng.randrange(16), hexc(a.rng.choice(["#8A6B45", "#7D7466", "#4A3827", "#6C7A3F", "#9A8050"])))
    a.save("strada")


# ------------------------------------------------------------------ the traffic light and the bus stop
def semaforo():
    """
    32x32: (0,0) (8,0) (16,0) the lamps lit, red, amber, green; under them the same dark; (0,16) (8,16) the red and the green man
    lit, (16,16) (24,16) dark; (24,0)-(32,16) the hood; (0,24)-(32,32) the black of the body
    """
    a = Sheet(32, 32, 4200)
    a.flat(0, 0, 32, 32, "#24262A", 0.03)
    for k, (lit, dark) in enumerate((("#FF3B28", "#5A1A16"), ("#FFB326", "#5E4312"), ("#3BE86A", "#124A28"))):
        for row, c in enumerate((lit, dark)):
            def lens(p, c=c, row=row):
                p.disc(4, 4, 3.7, shade(hexc(c), 0.82))
                p.disc(4, 4, 3.1, c)
                p.disc(3.4, 3.2, 1.3, shade(hexc(c), 1.35 if row == 0 else 1.7))
            put(a, vector(8, 8, lens), 8 * k, 8 * row)
    for k, (c, step) in enumerate((("#FF4530", 0.0), ("#45EE74", 1.5), ("#4A1A17", 0.0), ("#154528", 1.5))):
        a.flat(8 * k, 16, 8 * k + 8, 24, "#17181B", 0.02)
        put(a, vector(8, 8, lambda p, c=c, step=step: man(p, 4, 7.8, 7.6, c, step)), 8 * k, 16)
    a.save("semaforo")


def bus(p, x, y, w, colour, glass):
    """A bus seen from its side, {@code w} wide, on the ground at {@code y}."""
    u = w / 20.0
    p.rect(x, y - 9 * u, x + 20 * u, y - 1.4 * u, colour, 1.2 * u)
    for k in range(4):
        p.rect(x + (1.4 + 4 * k) * u, y - 7.8 * u, x + (4.6 + 4 * k) * u, y - 4.8 * u, glass, 0.3 * u)
    p.rect(x + 17.2 * u, y - 7.8 * u, x + 19.4 * u, y - 3.8 * u, glass, 0.3 * u)
    for cx in (5, 15):
        p.disc(x + cx * u, y - 1.5 * u, 1.9 * u, colour)
        p.disc(x + cx * u, y - 1.5 * u, 0.8 * u, glass)


def palina():
    """64x64: (0,0)-(32,32) the sign, with a white strip for the numbers of the lines; (0,32)-(32,64) its back; (32,0)-(64,48) the timetable"""
    a = Sheet(64, 64, 4300)

    def face(p):
        p.rect(0, 0, 32, 32, BLUE, 1.6)
        p.rect(2, 2, 30, 18, WHITE, 1)
        bus(p, 5, 16.6, 22, BLACK, WHITE)
        p.rect(2, 20, 30, 30, WHITE, 1)
    put(a, vector(32, 32, face), 0, 0)
    a.flat(0, 32, 32, 64, "#8F9599", 0.025)
    a.rim(0, 32, 32, 64, "#8F9599", 1.15, 0.8)
    a.flat(32, 0, 64, 48, "#F2F0E8", 0.012)
    a.rim(32, 0, 64, 48, "#7C8286", 1.2, 0.8)
    a.flat(34, 2, 62, 8, BLUE, 0.02)
    for x in range(36, 60):
        if x % 5:
            a.px(x, 4, hexc("#E8ECF4"))
            a.px(x, 5, hexc("#C3CFE6"))
    for row in range(12):
        y = 11 + 3 * row
        a.px(35, y, hexc("#1C4FA0"))
        a.px(36, y, hexc("#1C4FA0"))
        for x in range(39, 62):
            if a.rng.random() < 0.62 and x % 4:
                a.px(x, y, shade(hexc("#55585E"), 1 + a.rng.uniform(-0.15, 0.3)))
    a.save("palina")


# ------------------------------------------------------------------ the boards of the shops
PLASTIC = {"bianca": "#F2EFE6", "rossa": "#B3262A", "blu": "#1F4B8E", "verde": "#2C6B43", "gialla": "#EDB92E", "nera": "#26262B"}
PAINTED = {"verde": ("#2F4B3A", "#C9A44F"), "noce": ("#5B3B27", "#D2AE5E"), "bordeaux": ("#5E2328", "#D2AE5E"), "azzurra": ("#3D6380", "#E6D7A6")}


def insegna_luminosa(name):
    """32x32: (0,0)-(16,16) the panel of plastic, lit from behind; (16,0)-(32,16) the aluminium of the box"""
    a = Sheet(32, 32, 4400 + sum(map(ord, name)))
    c = hexc(PLASTIC[name])
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(c, 1.05 - 0.1 * abs(y - 7.5) / 8 + a.rng.uniform(-0.008, 0.008)))
    a.flat(16, 0, 32, 16, "#9DA3A7" if name != "nera" else "#3C3D42", 0.02)
    a.rim(16, 0, 32, 16, "#9DA3A7", 1.15, 0.8)
    a.save("insegna_luminosa_" + name)


def insegna_legno(name):
    """32x32: (0,0)-(16,16) painted boards with a gold line above and below; (16,0)-(32,16) the moulding round them"""
    a = Sheet(32, 32, 4500 + sum(map(ord, name)))
    paint, gold = PAINTED[name]
    a.wood(0, 0, 16, 16, paint, "x", 0.02)
    for x in range(16):
        a.px(x, 2, shade(hexc(gold), 1 + a.rng.uniform(-0.06, 0.06)))
        a.px(x, 13, shade(hexc(gold), 0.9 + a.rng.uniform(-0.06, 0.06)))
        a.px(x, 5 + (x % 16 == 15), shade(hexc(paint), 0.86))
    a.wood(16, 0, 32, 16, shade(hexc(paint), 0.82), "x")
    a.rim(16, 0, 32, 16, shade(hexc(paint), 0.82), 1.3, 0.7)
    a.save("insegna_legno_" + name)


def cup(p):
    p.poly([(8, 13), (23, 13), (21, 22), (18.6, 24), (12.4, 24), (10, 22)], "#F3E9D2")
    p.ring(23.4, 16.6, 3.4, 1.5, "#F3E9D2")
    p.oval(6, 24.6, 25, 27, "#F3E9D2")
    for k in range(3):
        x = 11.6 + 4 * k
        p.line([(x, 11), (x + 1, 9.4), (x - 0.6, 7.6), (x + 0.6, 5.4)], "#E0B878", 1)


def cone(p):
    p.poly([(10, 16), (22, 16), (16, 29)], "#D9A35A")
    for k in range(3):
        p.line([(11.4 + 3 * k, 17), (15.4 + 1.4 * k, 25 - 3 * k)], "#A9742F", 0.6)
    p.disc(12.2, 13.4, 4.2, "#F6EFD9")
    p.disc(19.8, 13.4, 4.2, "#8FB45A")
    p.disc(16, 8.4, 4.4, "#D9536A")


def cannolo(p):
    p.poly([(6, 21.6), (20.6, 7), (26, 12.4), (11.4, 27)], "#B5713A")
    for k in range(4):
        p.line([(9 + 3.4 * k, 19.8 - 3.4 * k), (12.6 + 3.4 * k, 24.4 - 3.4 * k)], "#8E5326", 0.9)
    p.disc(8.2, 24.6, 3.9, "#F7F1E1")
    p.disc(23.8, 9, 3.9, "#F7F1E1")
    p.disc(7.4, 25.6, 1.3, "#B8201F")
    p.disc(24.8, 8, 1.3, "#7FA23F")


def wheat(p):
    p.line([(16, 29), (16, 8)], "#E4B64A", 1.2)
    for k in range(5):
        y = 8 + 3.4 * k
        p.oval(10.6, y, 15.6, y + 4.4, "#F0CB66")
        p.oval(16.4, y, 21.4, y + 4.4, "#E4B64A")
    p.oval(13.6, 3, 18.4, 8.6, "#F0CB66")


def fish(p):
    p.oval(5, 10, 23.6, 22, "#F4F3EE")
    p.poly([(21, 16), (28.4, 10), (28.4, 22)], "#F4F3EE")
    p.disc(9.6, 14.8, 1.1, "#1F4B8E")
    p.arc(9, 11.4, 15, 20.6, -70, 70, "#1F4B8E", 0.9)
    for k in range(3):
        p.arc(13.4 + 2.6 * k, 12.6, 17.4 + 2.6 * k, 19.4, -60, 60, "#8FB1D8", 0.8)


def steak(p):
    p.oval(5, 8, 25, 25, "#F3E4D6")
    p.oval(7, 9.8, 23, 23.2, "#C9403A")
    p.oval(12.6, 13, 18, 17.4, "#F3E4D6")
    p.oval(13.8, 14, 16.8, 16.4, "#E9D3C0")
    p.line([(9.6, 19.6), (14.6, 21)], "#F3E4D6", 1)


def cutlery(p):
    p.line([(11, 28), (11, 15)], "#F4F3EE", 2)
    for k in range(3):
        p.line([(8.6 + 2.4 * k, 5), (8.6 + 2.4 * k, 12)], "#F4F3EE", 1.2)
    p.rect(8, 11, 14, 14.4, "#F4F3EE", 1.4)
    p.line([(21, 28), (21, 17)], "#F4F3EE", 2)
    p.poly([(19.8, 4.4), (23.4, 7), (23.8, 17), (19.8, 17)], "#F4F3EE")


def slice_of_pizza(p):
    p.poly([(5, 8.6), (27, 8.6), (16, 29)], "#EDBE55")
    p.rect(3.6, 5, 28.4, 9.6, "#C4853C", 2.2)
    for x, y, r in ((11.4, 13.4, 2.2), (19.4, 12.8, 2.2), (15.6, 19, 2)):
        p.disc(x, y, r, "#B8201F")
    for x, y in ((15.2, 12), (18.6, 17.6), (13, 17.4), (16.6, 23.4)):
        p.disc(x, y, 0.8, "#3E7A4C")


def bed(p):
    p.rect(4, 9, 6.4, 26, "#F4F3EE")
    p.rect(25.6, 16, 28, 26, "#F4F3EE")
    p.rect(5, 18.6, 27, 22.4, "#F4F3EE")
    p.rect(13, 13.4, 27, 19, "#F4F3EE", 1.6)
    p.disc(9.6, 15.8, 2.3, "#F4F3EE")
    for k in range(3):
        x, y = 9 + 7 * k, 5
        p.poly([(x + 2.3 * math.sin(math.pi * j / 5) * (1 if j % 2 == 0 else 0.42), y - 2.3 * math.cos(math.pi * j / 5) * (1 if j % 2 == 0 else 0.42)) for j in range(10)], "#EDC24A")


def scissors(p):
    p.line([(10.4, 22.4), (22.4, 5.6)], "#4A4E55", 1.9)
    p.line([(21.6, 22.4), (9.6, 5.6)], "#6B7078", 1.9)
    p.ring(8.8, 24.4, 3.4, 1.7, "#B8201F")
    p.ring(23.2, 24.4, 3.4, 1.7, "#1F4B8E")
    p.disc(16, 14.6, 1, "#1E1F22")


def glasses(p):
    p.ring(9.8, 17, 5.6, 1.8, "#F4F3EE")
    p.ring(22.2, 17, 5.6, 1.8, "#F4F3EE")
    p.arc(13.4, 12.8, 18.6, 18, 200, 340, "#F4F3EE", 1.7)
    p.line([(4.4, 15.4), (2.4, 11.6)], "#F4F3EE", 1.5)
    p.line([(27.6, 15.4), (29.6, 11.6)], "#F4F3EE", 1.5)


def book(p):
    p.poly([(4, 8), (16, 10.6), (16, 26.4), (4, 23.4)], "#F3EDDC")
    p.poly([(28, 8), (16, 10.6), (16, 26.4), (28, 23.4)], "#E2D8BE")
    for k in range(4):
        p.line([(6.4, 12 + 3 * k), (13.8, 13.6 + 3 * k)], "#8C7B55", 0.6)
        p.line([(25.6, 12 + 3 * k), (18.2, 13.6 + 3 * k)], "#8C7B55", 0.6)


def tools(p):
    p.line([(7, 26), (20, 12)], "#B5793D", 2.6)
    p.poly([(15.6, 8.6), (21, 4.4), (27, 10.6), (23, 15.4)], "#C4C9CD")
    p.line([(24.6, 26), (10.6, 11.6)], "#E9ECEE", 2.4)
    p.ring(8.8, 9.4, 3.6, 2, "#E9ECEE")
    p.poly([(4.4, 4.6), (9.4, 4.4), (8.4, 9), (4.6, 9.6)], "#1F4B8E")


def flower(p):
    p.line([(16, 28.6), (16, 16)], "#3E7A4C", 1.5)
    p.oval(16.4, 20, 23, 24, "#3E7A4C")
    for k in range(6):
        p.disc(16 + 4.4 * math.cos(math.pi * k / 3), 11.4 + 4.4 * math.sin(math.pi * k / 3), 2.9, "#D9536A")
    p.disc(16, 11.4, 2.6, "#EDC24A")


def tobacco(p):
    p.rect(6, 5.6, 26, 11.2, WHITE)
    p.rect(13, 5.6, 19, 27, WHITE)


# the shops of the quarter (phase 22 [CO-22...CO-42])
def spool(p):
    p.rect(8, 5, 20, 8, "#C99A5E", 1), p.rect(8, 24, 20, 27, "#C99A5E", 1)
    p.rect(9.6, 8, 18.4, 24, "#C2384A")
    for k in range(5):
        p.line([(9.6, 10 + 3.2 * k), (18.4, 9 + 3.2 * k)], "#E8788A", 0.8)
    p.line([(24.6, 4.4), (22.4, 27.6)], "#E6EAEE", 1.5)
    p.line([(18.4, 12), (22, 7), (24.4, 6.6)], "#C2384A", 0.8)


def button(p):
    p.disc(16, 16, 11.4, "#D9A441"), p.ring(16, 16, 9.4, 1, "#A8742A")
    for x in (12.8, 19.2):
        for y in (12.8, 19.2):
            p.disc(x, y, 1.8, "#5A3A18")
    p.line([(12.8, 12.8), (19.2, 19.2)], "#F6EFD9", 1.1), p.line([(19.2, 12.8), (12.8, 19.2)], "#F6EFD9", 1.1)


def shoe(p):
    p.poly([(6, 9), (13, 9), (15, 15), (26, 19), (28, 23.6), (6, 23.6)], "#8A4B26")
    p.rect(5.4, 23.4, 28.4, 26.4, "#2E1D12", 0.6), p.rect(5.4, 23.4, 11, 28.6, "#2E1D12", 0.6)
    for k in range(3):
        p.line([(13.4 + 2.6 * k, 14.2 + 1.2 * k), (15.8 + 2.6 * k, 12.6 + 1.6 * k)], "#F3EDDC", 1)
    p.line([(7, 11), (12.4, 11)], "#C98A54", 1)


def clock(p):
    p.disc(16, 16, 12, "#C9A44F"), p.disc(16, 16, 10, "#F7F3E6")
    for k in range(12):
        a = math.pi * k / 6
        p.line([(16 + 8 * math.sin(a), 16 - 8 * math.cos(a)), (16 + (6 if k % 3 == 0 else 7) * math.sin(a), 16 - (6 if k % 3 == 0 else 7) * math.cos(a))], "#26282C", 1 if k % 3 == 0 else 0.6)
    p.line([(16, 16), (16, 9.6)], "#26282C", 1.5), p.line([(16, 16), (20.6, 18.4)], "#26282C", 1.8), p.disc(16, 16, 1.3, "#B8201F")


def leaf(p):
    p.poly([(5, 26), (8, 13), (18, 6), (27, 5), (26, 14), (19, 24), (9, 26)], "#6FA04A")
    p.line([(4, 28), (25, 7)], "#3E6B2C", 1.4)
    for k in range(4):
        x, y = 10 + 3.6 * k, 22 - 3.6 * k
        p.line([(x, y), (x + 1, y - 6)], "#3E6B2C", 0.8), p.line([(x, y), (x + 6, y - 0.6)], "#3E6B2C", 0.8)


def pencil(p):
    p.poly([(5, 27), (7.4, 19.4), (12.6, 24.6)], "#F0D6A8"), p.poly([(5, 27), (6, 23.8), (8.2, 26)], "#26262B")
    p.poly([(7.4, 19.4), (21, 5.8), (26.2, 11), (12.6, 24.6)], "#EDB92E"), p.line([(10, 22), (23.6, 8.4)], "#C48F16", 1.6)
    p.poly([(21, 5.8), (23.4, 3.4), (28.6, 8.6), (26.2, 11)], "#D9707E")


def horse(p):
    p.arc(3, 8, 29, 30, 25, 155, "#8E5326", 2.2)
    p.poly([(8, 13), (21, 12.4), (22, 19), (21.6, 25), (19, 25), (18, 19.6), (11.6, 19.6), (10.6, 25.4), (8, 25.4)], "#D9A35A")
    p.poly([(19, 14), (22, 5), (28, 8.6), (26.4, 11.6), (23.4, 11.4), (22, 17)], "#D9A35A"), p.disc(23.8, 8.2, 0.8, "#26262B")
    p.line([(20.6, 14), (21.8, 5.4)], "#8E3B2A", 1.7), p.line([(8, 14), (5, 20)], "#8E3B2A", 1.7)
    p.rect(12, 10.8, 18, 14.6, "#B8201F", 0.8)


def anchor(p):
    p.ring(16, 6.6, 3, 1.6, "#F4F3EE"), p.line([(16, 9), (16, 27)], "#F4F3EE", 2.2), p.line([(10.4, 12.4), (21.6, 12.4)], "#F4F3EE", 2)
    p.arc(6, 8, 26, 27.6, 10, 170, "#F4F3EE", 2.3)
    p.poly([(4, 21), (9.6, 19), (8.4, 25)], "#F4F3EE"), p.poly([(28, 21), (22.4, 19), (23.6, 25)], "#F4F3EE")
    p.line([(18, 7), (24, 11), (19, 16), (24, 21)], "#D9A35A", 1.1)


def phone(p):
    p.rect(9.6, 3, 22.4, 29, "#26282C", 2.4), p.rect(11, 6, 21, 25, "#8FC7E8", 0.6)
    p.line([(20.4, 6.6), (15.4, 13), (18.6, 14.4), (12, 24)], "#F4F3EE", 1), p.disc(16, 27, 1, "#8C9298")
    p.line([(5, 26), (12.6, 18.4)], "#C9A44F", 2), p.line([(3.4, 27.6), (5.4, 25.6)], "#B8201F", 3.2)


def camera(p):
    p.rect(3.4, 9.4, 28.6, 25.6, "#3A3D44", 2), p.rect(11, 6, 21, 10.4, "#3A3D44", 1)
    p.disc(16, 17.4, 6.6, "#C4C9CD"), p.disc(16, 17.4, 5, "#1E2630"), p.disc(14.2, 15.4, 1.5, "#8FC7E8")
    p.rect(23, 11.4, 27, 14, "#F3EDDC", 0.4), p.disc(6.8, 12.6, 1.3, "#B8201F")


def lamp(p):
    p.poly([(11, 5), (21, 5), (25.6, 15), (6.4, 15)], "#D9A35A"), p.line([(8.4, 11.4), (23.6, 11.4)], "#A85A2E", 1)
    p.poly([(13, 15), (19, 15), (21.4, 21), (18.4, 25), (13.6, 25), (10.6, 21)], "#2B62A8"), p.oval(12.4, 18, 19.6, 22, "#F4EBD8")
    p.rect(9.4, 25, 22.6, 28, "#8E5326", 0.8)


def shirt(p):
    p.line([(16, 6.4), (16, 4.2)], "#8C9298", 1.2), p.line([(16, 6), (7, 10)], "#8C9298", 1.2), p.line([(16, 6), (25, 10)], "#8C9298", 1.2)
    p.poly([(9, 9.6), (13, 8.4), (16, 11.4), (19, 8.4), (23, 9.6), (28.4, 15), (24.6, 18.4), (22.4, 16.4), (22.4, 27.6), (9.6, 27.6), (9.6, 16.4), (7.4, 18.4), (3.6, 15)], "#F7F7F2")
    p.line([(16, 11.4), (16, 27)], "#B9C4CC", 0.8)
    for x, y, r in ((25.6, 24, 2.2), (28, 20.6, 1.4), (6, 24.6, 1.8)):
        p.ring(x, y, r, 0.8, "#8FC7E8")


def frame(p):
    p.rect(4, 5, 28, 27, "#C9A44F"), p.rect(6, 7, 26, 25, "#8E6B2A"), p.rect(7.4, 8.4, 24.6, 23.6, "#BFDDEB")
    p.poly([(7.4, 23.6), (13, 14.6), (17, 19), (20, 15.6), (24.6, 23.6)], "#5F8F6A"), p.disc(20.6, 12, 1.8, "#F2D06B")


def rings(p):
    p.poly([(8, 27.6), (13, 20), (16, 23), (19, 20), (24, 27.6), (18.4, 25.4), (16, 28), (13.6, 25.4)], "#F3EDE6")
    p.ring(12, 15, 7.4, 2.1, "#EDC24A"), p.ring(20.4, 15, 7.4, 2.1, "#D9A441")
    p.arc(4.6, 7.6, 19.4, 22.4, -40, 20, "#EDC24A", 2.1)
    p.poly([(9, 5.6), (15, 5.6), (12, 9.4)], "#DFF3FA"), p.poly([(9, 5.6), (10.6, 3.6), (13.4, 3.6), (15, 5.6)], "#FFFFFF")


FLAGS = {"sarta": ("#EFE3D2", spool), "merceria": ("#3D5A73", button), "calzolaio": ("#E9DDC4", shoe), "orologiaio": ("#2A3B2E", clock), "erboristeria": ("#F1EBD6", leaf),
         "cartoleria": ("#2B5C8A", pencil), "giocattoli": ("#F2E2B8", horse), "nautica": ("#17365E", anchor), "telefoni": ("#E4E8EA", phone), "fotografo": ("#EDE4D0", camera),
         "usato": ("#EFE6D2", lamp), "lavanderia": ("#3F86A8", shirt), "corniciaio": ("#4A2E3A", frame), "atelier": ("#7A5566", rings),
         "bar": ("#4A2E20", cup), "gelateria": ("#F3D3DA", cone), "pasticceria": ("#2F4B3A", cannolo), "panificio": ("#6B2A22", wheat), "pescheria": ("#1F4B8E", fish),
         "macelleria": ("#7E1F22", steak), "trattoria": ("#2C6B43", cutlery), "pizzeria": ("#2A2A2E", slice_of_pizza), "albergo": ("#1F4B8E", bed),
         "parrucchiere": ("#F2EFE6", scissors), "ottica": ("#22587A", glasses), "libreria": ("#5E2328", book), "ferramenta": ("#3A3D40", tools), "fiori": ("#EFE9D6", flower),
         "tabacchi": ("#16264F", tobacco)}


def insegna_bandiera(name):
    """32x48: (0,0)-(32,32) the panel; (0,32)-(16,48) its edge; (16,32)-(32,48) the iron of the arm"""
    a = Sheet(32, 48, 4600 + sum(map(ord, name)))
    ground, figure = FLAGS[name]
    light = sum(hexc(ground)[:3]) > 480

    def face(p):
        p.rect(0, 0, 32, 32, ground, 0)
        p.rect(1, 1, 31, 31, "#8E6B43" if light else "#E9DDBE", 1)
        p.rect(1.9, 1.9, 30.1, 30.1, ground, 0.8)
        figure(p)
    put(a, vector(32, 32, face), 0, 0)
    a.flat(0, 32, 16, 48, shade(hexc(ground), 0.8), 0.03)
    a.flat(16, 32, 32, 48, "#26282C", 0.05)
    a.save("insegna_bandiera_" + name)


# ------------------------------------------------------------------ the plaques, the numbers, the bell
def targhe():
    """
    64x64: (0,0)-(32,16) the marble of a street; (32,0)-(64,20) that of a monument; (0,16)-(20,30) the brass of an office;
    (20,20)-(30,28) the tile of a house number; (0,32)-(64,56) the board at the gates of a town; (32,20)-(48,32) marble, the edges
    """
    a = Sheet(64, 64, 4700)
    marble = hexc("#EEEBE4")
    for x0, y0, x1, y1 in ((0, 0, 32, 16), (32, 0, 64, 20), (32, 20, 48, 32)):
        a.flat(x0, y0, x1, y1, marble, 0.014)
        for k in range(5):
            x = x0 + a.rng.uniform(0, x1 - x0)
            for y in range(y0, y1):
                x += a.rng.uniform(-0.9, 1.1)
                if x0 <= x < x1:
                    a.px(int(x), y, shade(hexc("#D8D5CE"), 1 + a.rng.uniform(-0.03, 0.03)))
    a.rim(0, 0, 32, 16, marble, 1.05, 0.78)
    a.rim(32, 0, 64, 20, marble, 1.05, 0.78)
    for x, y in ((2, 2), (29, 2), (2, 13), (29, 13), (34, 2), (61, 2), (34, 17), (61, 17)):
        a.px(x, y, hexc("#8E8A7C"))  # the studs
    for y in range(16, 30):
        for x in range(20):
            a.px(x, y, shade(hexc("#C2A050"), 1.08 - 0.012 * (x + y - 16) + a.rng.uniform(-0.02, 0.02)))
    a.rim(0, 16, 20, 30, "#C2A050", 1.25, 0.7)
    a.flat(20, 20, 30, 28, "#F6F5F1", 0.01)
    a.rim(20, 20, 30, 28, "#2A4A8C", 1.1, 0.9)

    def town(p):
        p.rect(0, 0, 64, 24, "#F5F4EF", 2)
        p.rect(1, 1, 63, 23, BLACK, 1.6)
        p.rect(2, 2, 62, 22, "#F5F4EF", 1.2)
    put(a, vector(64, 24, town), 0, 32)
    a.save("targhe")


def campagna():
    """32x16: the red garlic of Nubia (the heads, white with red-violet streaks, and the plaited leaves, straw-coloured), the yellow winter melon of Paceco, its net"""
    a = Sheet(32, 16, 4731)
    white, red, straw = hexc("#F2E8E0"), hexc("#A8385A"), hexc("#D8C080")
    for y in range(16):
        for x in range(8):
            a.px(x, y, shade(red if (x + y * 2) % 5 == 0 else white, 1 + a.rng.uniform(-0.06, 0.06)))
        for x in range(8, 16):
            a.px(x, y, shade(straw, 1.1 if (x + y) % 3 == 0 else 0.92))
    yellow, net = hexc("#E8C23A"), hexc("#C8B890")
    for y in range(16):
        for x in range(16, 28):
            a.px(x, y, shade(yellow, 1 + a.rng.uniform(-0.08, 0.04) - (0.1 if (x + y) % 6 == 0 else 0)))
        for x in range(28, 32):
            a.px(x, y, shade(net, 1.0 if (x + y) % 2 else 0.8))
    a.save("campagna")


def alloro_porta():
    """32x16: the laurel of San Giuseppe on the door of the houses with the altar: leaves dark and light, the stems, the red ribbon"""
    a = Sheet(32, 16, 4721)
    leaf, light, stem, red = hexc("#3E6E34"), hexc("#5C8E46"), hexc("#7A5A36"), hexc("#B8282E")
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(light if (x * 3 + y * 5) % 7 < 2 else leaf, 1 + a.rng.uniform(-0.08, 0.08)))
    for y in range(16):
        for x in range(16, 24):
            a.px(x, y, shade(stem, 1 + a.rng.uniform(-0.06, 0.06)))
        for x in range(24, 32):
            a.px(x, y, shade(red, 1.12 if y % 4 == 0 else 1 + a.rng.uniform(-0.05, 0.05)))
    a.save("alloro_porta")


def manifesto_funebre():
    """32x24: the death notice glued on the walls of the quarter: white paper with the black band of mourning, a small cross on top, the paper a little
    wrinkled where the glue is; what it says is written on it by the game"""
    a = Sheet(32, 24, 4711)
    paper, black = hexc("#F4F2EC"), hexc("#16161A")
    a.flat(0, 0, 32, 24, paper, 0.02)
    for _ in range(18):
        x, y = a.rng.randint(2, 29), a.rng.randint(2, 21)
        a.px(x, y, shade(paper, a.rng.uniform(0.9, 0.97)))
    for y in range(24):
        for x in range(32):
            if x <= 1 or x >= 30 or y <= 1 or y >= 22:
                a.px(x, y, shade(black, 1 + a.rng.uniform(-0.05, 0.08)))
    for y in (3, 4, 5):
        a.px(15, y, black)
        a.px(16, y, black)
    for x in (14, 17):
        a.px(x, 4, black)
    a.save("manifesto_funebre")


def targa_restituita():
    """32x24: the plaque of a property taken from the mafia and given back: white marble in a frame of brass, a stud at each corner"""
    a = Sheet(32, 24, 4701)
    marble, brass = hexc("#F2EFE8"), hexc("#C2A050")
    a.flat(0, 0, 32, 24, marble, 0.012)
    for k in range(6):
        x = a.rng.uniform(2, 30)
        for y in range(2, 22):
            x += a.rng.uniform(-1.0, 1.2)
            if 2 <= x < 30:
                a.px(int(x), y, shade(hexc("#D9D6CF"), 1 + a.rng.uniform(-0.03, 0.03)))
    for y in range(24):
        for x in range(32):
            if x in (0, 31) or y in (0, 23):
                a.px(x, y, shade(brass, 1.18 if y == 0 or x == 0 else 0.74))
            elif x in (1, 30) or y in (1, 22):
                a.px(x, y, shade(brass, 1.0 + a.rng.uniform(-0.04, 0.04)))
    for x, y in ((3, 3), (28, 3), (3, 20), (28, 20)):
        a.px(x, y, shade(brass, 0.9))
        a.px(x, y + 1, hexc("#B9B4A8"))
    a.save("targa_restituita")


def cifre():
    """80x12: the ten digits of the house numbers, eight pixels each, nothing round them"""
    a = Sheet(80, 12, 4710)
    for k in range(10):
        put(a, vector(8, 12, lambda p, k=k: p.text(4, 6, str(k), "segnaletica", 10, "#1F3A78")), 8 * k, 0)
    a.save("cifre")


def citofono():
    """32x32: (0,0)-(16,32) the brass plate of the bells: the grille, two rows of buttons with the names beside them"""
    a = Sheet(32, 32, 4720)
    for y in range(32):
        for x in range(16):
            a.px(x, y, shade(hexc("#B8943E"), 1.1 - 0.008 * (x + y) + a.rng.uniform(-0.03, 0.03)))
    a.rim(0, 0, 16, 32, "#B8943E", 1.25, 0.66)
    for y in (3, 5, 7):
        for x in range(4, 12):
            a.px(x, y, hexc("#4A3A18") if x % 2 else shade(hexc("#B8943E"), 0.9))
    for row in range(6):
        y = 11 + 3 * row
        for x0 in (2, 9):
            a.px(x0, y, hexc("#F0E9D2"))
            for x in range(x0 + 2, x0 + 5):
                a.px(x, y, hexc("#F3EFE0") if a.rng.random() < 0.85 else hexc("#8C8570"))
            a.px(x0, y + 1, hexc("#6B5322"))
    a.save("citofono")


# ------------------------------------------------------------------ along the pavements
def fontanella():
    """32x32: (0,0)-(16,32) the column of green cast iron, its panel and its rosette; (16,0)-(32,16) the cap; (16,16)-(32,32) brass, the grating"""
    a = Sheet(32, 32, 4730)
    green = hexc("#2F5240")
    for y in range(32):
        for x in range(16):
            edge = 1.24 if x in (0, 1) else 0.72 if x in (14, 15) else 1.0
            a.px(x, y, shade(green, edge + a.rng.uniform(-0.04, 0.04)))
    for x0, y0, x1, y1 in ((3, 4, 13, 14), (3, 17, 13, 29)):
        a.rim(x0, y0, x1, y1, green, 0.66, 1.3)
    put(a, vector(16, 10, lambda p: [p.disc(8 + 2.2 * math.cos(math.pi * k / 4), 5 + 2.2 * math.sin(math.pi * k / 4), 1.1, "#4F7A62") for k in range(8)] and p.disc(8, 5, 1.2, "#B8943E")), 0, 4)
    for y in (0, 15, 16, 31):
        for x in range(16):
            a.px(x, y, shade(green, 1.35 if y in (0, 16) else 0.7))
    a.flat(16, 0, 32, 16, green, 0.05)
    a.rim(16, 0, 32, 16, green, 1.3, 0.7)
    a.flat(16, 16, 32, 24, "#B8943E", 0.05)
    for y in range(24, 32):
        for x in range(16, 32):
            a.px(x, y, hexc("#1A1C1E") if x % 3 == 1 else shade(hexc("#4A4E52"), 1 + a.rng.uniform(-0.06, 0.06)))
    a.save("fontanella")


def cassetta_lettere():
    """32x32: (0,0)-(16,22) the front, its slot and its little window; (16,0)-(32,22) the sides"""
    a = Sheet(32, 32, 4740)
    red = hexc("#B3241F")
    a.flat(0, 0, 32, 32, red, 0.025)
    a.rim(0, 0, 16, 22, red, 1.25, 0.66)
    a.rim(16, 0, 32, 22, red, 1.15, 0.7)
    for x in range(3, 13):
        a.px(x, 4, hexc("#3A0F0E"))
        a.px(x, 5, hexc("#5A1614"))
        a.px(x, 3, shade(red, 1.3))
    a.flat(3, 9, 13, 15, "#EFEDE4", 0.015)
    for y in (10, 12, 13):
        for x in range(4, 12):
            if a.rng.random() < 0.7:
                a.px(x, y, hexc("#4A4E55"))
    a.px(8, 18, hexc("#D9C27A"))
    a.save("cassetta_lettere")


BINS = {"verde": "#2F6B45", "azzurro": "#2F6FA5", "giallo": "#DDB12A", "grigio": "#6B7176", "marrone": "#6E4A30"}


def cassonetto(name):
    """64x32: (0,0)-(32,22) the front with its ribs; (32,0)-(64,16) the lid; (32,16)-(64,32) a side"""
    a = Sheet(64, 32, 4750 + sum(map(ord, name)))
    c = hexc(BINS[name])
    a.flat(0, 0, 64, 32, c, 0.03)
    for x in range(2, 32, 5):
        for y in range(3, 22):
            a.px(x, y, shade(c, 1.2))
            a.px(x + 1, y, shade(c, 0.76))
    a.rim(0, 0, 32, 22, c, 1.25, 0.62)

    def three_arrows(p):
        p.poly([(8, 0.6), (15.4, 13.4), (0.6, 13.4)], "#F4F3EE")
        p.poly([(8, 5), (11.8, 11.4), (4.2, 11.4)], c)
        for k in range(3):
            t = math.radians(90 + 120 * k)
            p.line([(8 + 2 * math.cos(t), 9 - 2 * math.sin(t)), (8 + 9 * math.cos(t), 9 - 9 * math.sin(t))], c, 1)
    put(a, vector(16, 14, three_arrows), 8, 4)
    a.rim(32, 0, 64, 16, c, 1.3, 0.7)
    for x in range(36, 60, 6):
        for y in range(3, 13):
            a.px(x, y, shade(c, 0.84))
    a.rim(32, 16, 64, 32, c, 1.15, 0.68)
    a.save("cassonetto_" + name)


def mastello(name):
    """32x16: (0,0)-(10,14) the front; (10,0)-(20,14) a side; (20,0)-(32,12) the lid"""
    a = Sheet(32, 16, 4760 + sum(map(ord, name)))
    c = hexc(BINS[name])
    a.flat(0, 0, 32, 16, c, 0.03)
    a.rim(0, 0, 10, 14, c, 1.2, 0.68)
    a.rim(10, 0, 20, 14, c, 1.12, 0.72)
    a.rim(20, 0, 32, 12, c, 1.28, 0.7)
    for y in range(6, 10):
        for x in range(3, 7):
            a.px(x, y, hexc("#F1EFE8") if (x, y) not in ((4, 7), (5, 8)) else shade(c, 0.6))
    a.save("mastello_" + name)


def colonnine():
    """
    64x64, the machines of the pavement: (0,0)-(16,32) the parking meter; (16,0)-(32,32) the charging post; (32,0)-(48,32) the SOS
    post of the motorway; (48,0)-(64,16) the box of the defibrillator; (0,32)-(32,64) the notice board with its map;
    (32,32)-(48,64) a milestone; (48,32)-(64,48) the sundial
    """
    a = Sheet(64, 64, 4770)
    blue, light = hexc("#24539C"), hexc("#D3D7D9")
    a.flat(0, 0, 16, 32, blue, 0.025)
    a.rim(0, 0, 16, 32, blue, 1.25, 0.65)
    put(a, vector(16, 10, lambda p: (p.disc(8, 5, 4.4, WHITE), p.text(8.2, 5, "P", "segnaletica", 5.6, "#24539C"))), 0, 1)
    a.flat(3, 12, 13, 17, "#9CB59A", 0.02)
    for x in range(4, 12):
        if x % 3:
            a.px(x, 14, hexc("#2E3F30"))
    for k in range(3):
        a.px(4 + 3 * k, 19, hexc(("#3E7A4C", "#E2B62E", "#B3241F")[k]))
    for x in range(3, 8):
        a.px(x, 22, hexc("#14171C"))
    a.flat(4, 25, 12, 29, "#12151A", 0.04)
    a.flat(16, 0, 32, 32, light, 0.015)
    a.rim(16, 0, 32, 32, light, 1.1, 0.7)
    a.flat(16, 0, 32, 5, "#3E9E5E", 0.02)
    put(a, vector(16, 14, lambda p: p.poly([(9.4, 1), (4.6, 7.6), (7.6, 7.6), (6.2, 13), (11.6, 5.8), (8.4, 5.8)], "#3E9E5E")), 16, 6)
    for cx in (20, 27):
        for y in range(-2, 3):
            for x in range(-2, 3):
                if math.hypot(x, y) <= 2.3:
                    a.px(cx + x, 25 + y, hexc("#23262A"))
    orange = hexc("#E07A26")
    a.flat(32, 0, 48, 32, orange, 0.02)
    a.rim(32, 0, 48, 32, orange, 1.2, 0.7)
    put(a, vector(16, 8, lambda p: p.text(8, 4, "SOS", "segnaletica", 5.4, WHITE)), 32, 2)
    for y in range(14, 20):
        for x in range(36, 44):
            a.px(x, y, hexc("#1F2124") if (x + y) % 2 else hexc("#4A4D52"))
    a.px(39, 23, hexc("#B3241F"))
    a.px(40, 23, hexc("#B3241F"))
    a.flat(48, 0, 64, 16, "#F2F3F0", 0.01)
    a.rim(48, 0, 64, 16, "#2F8A55", 1.1, 0.9)

    def heart(p):
        p.disc(5.4, 6.2, 2.9, "#2F8A55")
        p.disc(10.6, 6.2, 2.9, "#2F8A55")
        p.poly([(2.8, 7.4), (13.2, 7.4), (8, 13.6)], "#2F8A55")
        p.poly([(8.8, 4), (5.8, 8.4), (7.8, 8.4), (7, 12), (10.4, 7.4), (8.4, 7.4)], WHITE)
    put(a, vector(16, 16, heart), 48, 0)
    # the map of the town on the notice board: the sickle of land between the two seas
    a.flat(0, 32, 32, 64, "#E9E3CE", 0.02)

    def town(p):
        p.rect(2, 2, 30, 22, "#8FB9CC")
        p.poly([(4, 9), (12, 6.6), (21, 5), (30, 3), (30, 22), (22, 22), (19, 15), (12, 12.4), (4, 11)], "#E7D9AE")
        p.line([(5, 10), (13, 9.2), (22, 10.4), (30, 13)], "#C9553A", 0.8)
        p.line([(21, 5.6), (22, 22)], "#B9A36B", 0.6)
        p.disc(16, 9.8, 1.2, RED)
    put(a, vector(32, 32, town), 0, 32)
    for y in (56, 58, 60):
        for x in range(3, 29):
            if a.rng.random() < 0.75:
                a.px(x, y, hexc("#5A5648"))
    a.rim(0, 32, 32, 64, "#7A5638", 1.2, 0.8)
    stone = hexc("#E2DFD6")
    a.flat(32, 32, 48, 64, stone, 0.04)
    a.rim(32, 32, 48, 64, stone, 1.06, 0.78)
    a.flat(48, 32, 64, 48, "#E6D9B4", 0.03)

    def dial(p):
        for k in range(9):
            t = math.radians(10 + 20 * k)
            p.line([(8, 3), (8 + 10.6 * math.cos(t), 3 + 10.6 * math.sin(t))], "#8C6B3F", 0.9)
        p.disc(8, 3, 1.4, "#B8943E")
    put(a, vector(16, 16, dial), 48, 32)
    a.rim(48, 32, 64, 48, "#8C6B3F", 1.1, 0.8)
    a.save("colonnine")


def verde_vasi():
    """
    64x64: (0,0)-(32,32) an oleander in flower, leaves and nothing between them; (32,0)-(48,16) earth; (48,0)-(64,16) tufa, the
    planter; (32,16)-(48,32) basil; (48,16)-(64,32) the terracotta of the pots; (0,32)-(32,64) the fronds of a dwarf palm
    """
    a = Sheet(64, 64, 4780)
    rng = a.rng
    for _ in range(230):
        t, r = rng.uniform(0, 2 * math.pi), 14.6 * math.sqrt(rng.random())
        x, y = 16 + r * math.cos(t), 14 + r * math.sin(t) * 0.94
        lean, tint = rng.uniform(-0.9, 0.9), rng.choice(("#4E7B3E", "#5E8E4A", "#3F6B35", "#6E9C55"))
        for k in range(4):
            a.px(int(x + lean * k), int(y + k * 0.8), shade(hexc(tint), 1.1 - 0.06 * k)) if 0 <= int(x + lean * k) < 32 and int(y + k * 0.8) < 32 else None
    for x in (14, 17):
        for y in range(22, 32):
            a.px(x + (y % 5 == 0), y, hexc("#7A6A50"))
    for _ in range(26):
        t, r = rng.uniform(0, 2 * math.pi), 12.6 * math.sqrt(rng.random())
        x, y = int(16 + r * math.cos(t)), int(12 + r * math.sin(t) * 0.9)
        for dx, dy, k in ((0, 0, 1.08), (1, 0, 1.0), (0, 1, 0.92), (-1, 0, 1.0), (0, -1, 1.1)):
            if 0 <= x + dx < 32 and 0 <= y + dy < 32:
                a.px(x + dx, y + dy, shade(hexc("#E59AB5"), k))
        a.px(x, y, hexc("#F7DCE6"))
    a.noise(32, 0, 48, 16, hexc("#5A4330"), 0.13, [hexc("#7A5C42"), hexc("#3F2E20")], 0.18)
    a.noise(48, 0, 64, 16, hexc("#D9C08C"), 0.05, [hexc("#C2A56C"), hexc("#E8D5A8")], 0.12)
    a.rim(48, 0, 64, 16, "#D9C08C", 1.12, 0.74)
    for _ in range(70):
        t, r = rng.uniform(0, 2 * math.pi), 6.4 * math.sqrt(rng.random())
        x, y = int(40 + r * math.cos(t)), int(23.4 + r * math.sin(t))
        for dx, dy, k in ((0, 0, 1.15), (1, 0, 0.95), (0, 1, 0.85)):
            if 32 <= x + dx < 48 and 16 <= y + dy < 32:
                a.px(x + dx, y + dy, shade(hexc("#4F8F3A"), k + rng.uniform(-0.05, 0.05)))
    for y in range(30, 32):
        a.px(39, y, hexc("#6E9C55"))
        a.px(41, y, hexc("#6E9C55"))
    a.flat(48, 16, 64, 32, "#B5623C", 0.05)
    for x in range(48, 64):
        a.px(x, 17, shade(hexc("#B5623C"), 1.2))
        a.px(x, 20, shade(hexc("#B5623C"), 0.72))

    def fronds(p):
        for k in range(9):
            t = math.radians(-168 + 19.5 * k)
            length = 13.4 + 1.6 * math.sin(k * 2.2)
            cx, cy = 16 + 5 * math.cos(t), 24 + 6 * math.sin(t)
            p.line([(16, 31.6), (cx, cy)], "#7C9350", 0.8)
            for j in range(7):
                s = t + math.radians(-42 + 14 * j)
                p.line([(cx, cy), (cx + length * 0.62 * math.cos(s), cy + length * 0.62 * math.sin(s))], ("#5D7F3E", "#6E9350", "#4C6C33")[(j + k) % 3], 0.75)
    put(a, vector(32, 32, fronds), 0, 32)
    a.save("verde_vasi")


def soglia():
    """
    64x64, what hangs at the doors: (0,0)-(20,28) the niche of a wayside shrine, without any image: blue plaster, flowers, the red
    lamp; (20,0)-(36,16) its stone; (36,0)-(44,8) the lamp lit; (46,0)-(62,14) a bunch of flowers, nothing round it; (0,32)-(32,64) a white
    sheet with its folds; (36,16)-(64,32) a door mat
    """
    a = Sheet(64, 64, 4790)
    a.flat(0, 0, 20, 28, "#3D5F86", 0.03)
    for y in range(28):
        for x in range(20):
            if y < 9 and math.hypot(x - 9.5, y - 9) > 9.4:
                a.px(x, y, hexc("#D9C9A0"))

    def bunch(p):
        for k in range(7):
            t = math.radians(-160 + 23 * k)
            x, y = 8 + 6 * math.cos(t), 12 + 8.4 * math.sin(t)
            p.line([(8, 13.6), (x, y)], "#4C7A3A" if k % 2 else "#3F6B35", 0.9)
            p.disc(x, y, 1.9, ("#F4F1E8", "#E9B7C4", "#F4F1E8")[k % 3])
            p.disc(x, y, 0.6, "#E2B62E")
    put(a, vector(16, 14, bunch), 46, 0)
    a.noise(20, 0, 36, 16, hexc("#D9C08C"), 0.05, [hexc("#C2A56C"), hexc("#E8D5A8")], 0.1)
    a.rim(20, 0, 36, 16, "#D9C08C", 1.14, 0.74)
    a.flat(36, 0, 44, 8, "#D63B2C", 0.03)
    for y in range(2, 6):
        for x in range(38, 42):
            a.px(x, y, hexc("#FFB26B"))
    for y in range(32, 64):
        for x in range(32):
            fold = 0.05 * math.sin(x * 0.75 + 0.6 * math.sin(y * 0.12)) + 0.03 * math.sin(x * 1.9)
            a.px(x, y, shade(hexc("#F1EFE8"), 1.0 + fold - 0.002 * (y - 32)))
    for x in range(32):
        a.px(x, 63, shade(hexc("#DEDACD"), 1 + a.rng.uniform(-0.02, 0.02)))
    for y in range(16, 32):
        for x in range(36, 64):
            a.px(x, y, shade(hexc("#8C6B3F"), (1.12 if (x + y) % 2 else 0.86) + a.rng.uniform(-0.05, 0.05)))
    a.rim(36, 16, 64, 32, "#4E3A22", 1.1, 0.8)
    a.save("soglia")


def livello():
    """64x64: (0,0)-(32,8) an arm of the cross of Sant'Andrea; (0,8)-(8,64) the bar, red and white; (8,8)-(24,24) the red light, (8,24)-(24,40) dark"""
    a = Sheet(64, 64, 4800)
    a.flat(0, 0, 32, 8, "#F4F3EE", 0.012)
    for x in range(32):
        for y in (0, 1, 6, 7):
            a.px(x, y, hexc(RED))
    for x in (0, 1, 30, 31):
        for y in range(8):
            a.px(x, y, hexc(RED))
    for y in range(8, 64):
        for x in range(8):
            a.px(x, y, shade(hexc(RED if (y - 8) // 8 % 2 == 0 else WHITE), 1.06 - 0.03 * x))
    for k, (c, dark) in enumerate((("#FF3B28", False), ("#5A1A16", True))):
        def lamp(p, c=c, dark=dark):
            p.disc(8, 8, 7.9, BLACK)
            p.disc(8, 8, 5.4, c)
            p.disc(6.8, 6.6, 2, shade(hexc(c), 1.6 if dark else 1.3))
        put(a, vector(16, 16, lamp), 8, 8 + 16 * k)
    a.save("livello")


def giochi():
    """
    64x64, the playground: (0,0)-(16,48) the steel of the slide, its sides red; (16,0)-(32,16) blue tubes; (32,0)-(48,16) yellow
    boards; (48,0)-(64,16) a chain; (16,16)-(48,40) a tuna to ride on; (48,16)-(64,32) its spring; (16,48)-(64,64) the rubber floor
    """
    a = Sheet(64, 64, 4810)
    for y in range(48):
        for x in range(16):
            c = hexc("#C0332B") if x < 2 or x > 13 else hexc("#C9CED2")
            a.px(x, y, shade(c, 1.08 - 0.1 * abs(x - 7.5) / 8 + a.rng.uniform(-0.02, 0.02)))
    a.flat(16, 0, 32, 16, "#2F6FA5", 0.025)
    for y in range(16):
        a.px(19, y, shade(hexc("#2F6FA5"), 1.25))
        a.px(28, y, shade(hexc("#2F6FA5"), 0.75))
    a.wood(32, 0, 48, 16, "#E2B62E", "x", 0.02)
    for y in range(16):
        for x in range(48, 64):
            if x % 4 in (1, 2) and (y + x // 4) % 3:
                a.px(x, y, hexc("#8C9398") if x % 4 == 1 else hexc("#B5BBBF"))

    def tuna(p):
        p.oval(1, 5, 27, 20, "#2F5E8C")
        p.oval(2.4, 10.4, 25, 20.6, "#C3CFD6")
        p.poly([(24, 12), (31.6, 4.6), (29.6, 12.4), (31.6, 20.4)], "#2F5E8C")
        p.poly([(12, 5.6), (17, 0.6), (18, 6)], "#E2B62E")
        p.disc(6.2, 10.4, 1.6, WHITE)
        p.disc(6, 10.4, 0.9, BLACK)
        p.arc(2, 11, 9, 17, 20, 120, "#1E1F22", 0.7)
    put(a, vector(32, 24, tuna), 16, 16)
    for y in range(16):
        for x in range(16):
            if (y + (x if x < 8 else 15 - x) // 3) % 4 in (0, 1) and 2 <= x < 14:
                a.px(48 + x, 16 + y, shade(hexc("#B3241F"), 1.2 - 0.05 * x))
    a.noise(16, 48, 64, 64, hexc("#8C4A36"), 0.06, [hexc("#A55E48"), hexc("#6E3626")], 0.12)
    a.save("giochi")


if __name__ == "__main__":
    for name in SIGNS:
        cartello(name)
    strada()
    semaforo()
    palina()
    for name in PLASTIC:
        insegna_luminosa(name)
    for name in PAINTED:
        insegna_legno(name)
    for name in FLAGS:
        insegna_bandiera(name)
    targhe()
    targa_restituita()
    manifesto_funebre()
    alloro_porta()
    campagna()
    cifre()
    citofono()
    fontanella()
    cassetta_lettere()
    for name in ("verde", "azzurro", "giallo", "grigio"):
        cassonetto(name)
    for name in BINS:
        mastello(name)
    colonnine()
    verde_vasi()
    soglia()
    livello()
    giochi()
    print("textures of the streets:", len(SIGNS) + len(PLASTIC) + len(PAINTED) + len(FLAGS) + 4 + len(BINS) + 12)
