#!/usr/bin/env python3
"""
Draws what the insides of the houses of Trapani are made of (docs/studi/TRAPANI_FEDELTA_VISIVA.md, section 6.4: IN-04 the
walls, IN-05 the ceilings, IN-06 the floors of each epoch), 16x16 pixel by pixel and always the same way (fixed seeds).

    python tools/gen_interni_materiali.py

Writes src/features/world/main/resources/assets/trapani_mafia/textures/block/materiali/<name>.png:
  pavimento_cementine_<stella fiore scacchi esagoni>   the cement tiles of the early twentieth century
  pavimento_graniglia, _graniglia_rossa   the terrazzo of the fifties to the seventies
  pavimento_ceramica, pavimento_gres      the tiles since the eighties
  pavimento_cotto, pavimento_marmo, pavimento_cemento   terracotta, slabs of Perlato di Sicilia, the concrete of the cellars
  pavimento_lato                          the edge of a floor, seen in the stairwells
  soffitto_<intonaco travi cemento>       what one sees overhead
  interno_<calce zoccolo banda piastrelle maiolica>    the inner face of the walls
  marmo, graniglia, cotto, alzata_maiolica    the steps of the stairs and their risers
  porta_interna_<avorio noce>_<sotto sopra>, porta_caposcala_<sotto sopra>   the doors of the rooms and of the flats
"""
import math
import random

from PIL import Image

from gen_materiali_textures import hexc, save, shade


def square(paint):
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), paint(x, y))
    return img


# ------------------------------------------------------------------ the floors
def cementine():
    """Tiles of twenty centimetres, half a block wide here so that their drawing can be read: the glaze of cement is worn and a
    little uneven from tile to tile."""
    rng = random.Random(1908)
    cream, black = hexc("#E3D8C0"), hexc("#3D3B3C")

    def worn(c, x, y, f=0.035):
        return shade(c, (0.96 + 0.05 * ((x // 8 * 3 + y // 8 * 5) % 3)) * (1 + rng.uniform(-f, f)))

    red, blue = hexc("#8F4234"), hexc("#5E7686")

    def stella(x, y):
        u, v = x % 8 - 3.5, y % 8 - 3.5
        a, b = abs(u), abs(v)
        if max(a, b) > 3.4:
            return worn(cream, x, y) if (a + b) < 6.6 else worn(black, x, y)
        if a + b < 1.6:
            return worn(cream, x, y)
        if min(a, b) < 1 and a + b < 4.2:
            return worn(red, x, y)
        if abs(a - b) < 0.8:
            return worn(blue, x, y)
        return worn(cream, x, y)

    save(square(stella), "pavimento_cementine_stella")
    ochre, green = hexc("#C79A48"), hexc("#647B5A")

    def fiore(x, y):
        # a rosette on every corner, its leaves towards the next one
        u, v = (x + 4) % 8 - 3.5, (y + 4) % 8 - 3.5
        d, angle = math.hypot(u, v), math.atan2(v, u)
        if d < 1.1:
            return worn(ochre, x, y)
        if d < 2.5 + 0.7 * math.cos(angle * 4):
            return worn(hexc("#A4503C"), x, y)
        p, q = x % 8 - 3.5, y % 8 - 3.5
        if abs(p) + abs(q) < 1.6:
            return worn(green, x, y)
        if abs(abs(p) - abs(q)) < 0.6 and abs(p) < 2:
            return worn(green, x, y)
        return worn(hexc("#E9DFC9"), x, y)

    save(square(fiore), "pavimento_cementine_fiore")

    def scacchi(x, y):
        dark = (x // 4 + y // 4) % 2 == 0
        edge = 0.93 if x % 4 == 3 or y % 4 == 3 else 1.0
        return shade(worn(hexc("#4A4D52") if dark else hexc("#E6E0D2"), x * 2, y * 2), edge)

    save(square(scacchi), "pavimento_cementine_scacchi")
    tones = {"c": hexc("#E4D9C1"), "r": hexc("#93493A"), "g": hexc("#8F9290")}
    # one hexagon eight pixels wide and seven high, its sides drawn by hand; the rows half a tile out of line with one another
    shape = ["..####..", ".######.", "########", "########", "########", "########", ".######.", "..####.."]
    colours = [["c", "r"], ["g", "c"]]

    def esagoni(x, y):
        row = y // 8
        u = (x - (4 if row else 0)) % 16
        inside = shape[y % 8][u % 8] == "#"
        where = colours[row][u // 8]
        if not inside:
            # the corner is of the hexagon of the row above or below
            other = (row + 1) % 2
            where = colours[other][((x - (4 if other else 0)) % 16) // 8]
        edge = y % 8 == 7 and inside or u % 8 == 7 and 1 < y % 8 < 6
        return shade(worn(tones[where], x, y), 0.86 if edge else 1.0)

    save(square(esagoni), "pavimento_cementine_esagoni")


def terrazzo(name, base, specks, seed, joint=8):
    """Chips of marble in cement, ground smooth, in squares of forty centimetres."""
    rng = random.Random(seed)
    base, specks = hexc(base), [hexc(c) for c in specks]
    img = square(lambda x, y: shade(base, 1 + rng.uniform(-0.025, 0.025)))
    for _ in range(62):
        x, y, c = rng.randrange(16), rng.randrange(16), rng.choice(specks)
        for dx, dy in ((0, 0), (1, 0), (0, 1))[:rng.choice((1, 1, 2, 3))]:
            img.putpixel(((x + dx) % 16, (y + dy) % 16), shade(c, rng.uniform(0.94, 1.06)))
    if joint:
        for k in range(16):
            for e in range(joint - 1, 16, joint):
                img.putpixel((k, e), shade(img.getpixel((k, e)), 0.88))
                img.putpixel((e, k), shade(img.getpixel((e, k)), 0.88))
    save(img, name)


def tiles():
    rng = random.Random(1986)
    tone = [[rng.uniform(0.97, 1.03) for _ in range(2)] for _ in range(2)]

    def ceramica(x, y):
        if x % 8 == 7 or y % 8 == 7:
            return shade(hexc("#B9AD98"), 1 + rng.uniform(-0.02, 0.02))
        cloud = 0.02 * math.sin(x * 1.3 + y * 0.7) + 0.015 * math.sin(y * 1.9 - x * 0.4)
        shine = 0.035 if x % 8 == 0 or y % 8 == 0 else 0
        return shade(hexc("#D9CBB0"), tone[y // 8][x // 8] + cloud + shine + rng.uniform(-0.012, 0.012))

    save(square(ceramica), "pavimento_ceramica")

    def gres(x, y):
        if x == 15 or y == 15:
            return hexc("#96938C")
        return shade(hexc("#B7B4AC"), 1 + 0.025 * math.sin(x * 0.9 + y * 1.7) + rng.uniform(-0.02, 0.02))

    save(square(gres), "pavimento_gres")
    tones = [hexc(c) for c in ("#B8714D", "#AE6642", "#C07C58", "#A85F3D")]
    which = [[rng.randrange(4) for _ in range(4)] for _ in range(4)]

    def cotto(x, y):
        # flat bricks in a running bond
        row = y // 4
        u = (x + (4 if row % 2 else 0)) % 16
        edge = y % 4 == 3 or u % 8 == 7
        return shade(tones[which[row][u // 8]], (0.72 if edge else 1.0) + rng.uniform(-0.04, 0.04))

    save(square(cotto), "pavimento_cotto")

    def cemento(x, y):
        return shade(hexc("#A5A39C"), 1 + 0.03 * math.sin(x * 0.5 + 1.2) * math.sin(y * 0.45) + rng.uniform(-0.03, 0.03))

    save(square(cemento), "pavimento_cemento")
    save(square(lambda x, y: shade(hexc("#A79E8E" if y < 2 else "#E9E4D8"), 1 + rng.uniform(-0.02, 0.02))), "pavimento_lato")


def marble(x, y, rng, base="#DDD0B6"):
    """Perlato di Sicilia: cream with paler pearls and a few hair-thin brown veins."""
    v = math.sin(x * 0.55 + 2.2 * math.sin(y * 0.4)) + math.sin(y * 0.7 + 1.7 * math.sin(x * 0.35 + 1))
    f = 1 + 0.03 * v + rng.uniform(-0.015, 0.015)
    if 1.55 < v:
        f += 0.06
    if abs(v) < 0.07:
        f -= 0.1
    return shade(hexc(base), f)


def marmi():
    rng = random.Random(1735)
    img = square(lambda x, y: shade(marble(x, y, rng), 0.86) if x == 15 or y == 15 else marble(x, y, rng))
    save(img, "pavimento_marmo")
    # the treads: the same stone honed, worn in the middle
    save(square(lambda x, y: shade(marble(x + 5, y + 9, rng, "#E4D9C4"), 1.0)), "marmo")
    rng = random.Random(1956)
    specks = [hexc(c) for c in ("#8B8478", "#EFEADF", "#6B665E", "#C9BEA9")]
    save(square(lambda x, y: shade(rng.choice(specks), 1) if rng.random() < 0.28 else shade(hexc("#B9B1A2"), 1 + rng.uniform(-0.03, 0.03))), "graniglia")
    save(square(lambda x, y: shade(hexc("#B8714D"), (0.8 if y in (0, 15) else 1) + 0.03 * math.sin(x * 0.8) + rng.uniform(-0.04, 0.04))), "cotto")


# ------------------------------------------------------------------ overhead and on the walls
def ceilings():
    rng = random.Random(1612)
    save(square(lambda x, y: shade(hexc("#F3EFE6"), 1 + rng.uniform(-0.012, 0.012))), "soffitto_intonaco")

    def travi(x, y):
        # two beams of chestnut a block, reeds and plaster between them
        u = x % 8
        if u in (2, 3, 4):
            grain = 0.06 * math.sin(y * 0.9 + x) + rng.uniform(-0.05, 0.05)
            return shade(hexc("#6A4A30"), (1.14 if u == 2 else 0.84 if u == 4 else 1.0) + grain)
        return shade(hexc("#DCD0B4"), (0.86 if u == 5 else 1.0) * (0.95 if y % 2 else 1.02) + rng.uniform(-0.02, 0.02))

    save(square(travi), "soffitto_travi")
    save(square(lambda x, y: shade(hexc("#B3B1AA"), (0.9 if y % 5 == 4 else 1.0) + rng.uniform(-0.03, 0.03))), "soffitto_cemento")


def walls():
    rng = random.Random(1920)

    def lime(x, y):
        return shade(hexc("#EFEADF"), 1 + 0.008 * math.sin(x * 0.8 + y * 0.5) + rng.uniform(-0.012, 0.012))

    save(square(lime), "interno_calce")

    def skirting(x, y):
        if y < 14:
            return shade(lime(x, y), 0.95 if y == 13 else 1.0)
        return shade(hexc("#9C9284"), (1.14 if y == 14 else 0.94) + rng.uniform(-0.03, 0.03))

    save(square(skirting), "interno_zoccolo")

    def band(x, y):
        if y < 2:
            return lime(x, y)
        if y == 2:
            return hexc("#6E7C70")
        if y > 13:
            return shade(hexc("#7D7468"), (1.1 if y == 14 else 0.92) + rng.uniform(-0.03, 0.03))
        return shade(hexc("#A9B5A3"), 1 + 0.015 * math.sin(x + y * 0.6) + rng.uniform(-0.012, 0.012))

    save(square(band), "interno_banda")

    def white(x, y):
        if x % 4 == 3 or y % 4 == 3:
            return hexc("#C6CBC8")
        return shade(hexc("#EDF1EF"), (1.03 if x % 4 == 0 and y % 4 == 0 else 1.0) + rng.uniform(-0.012, 0.012))

    save(square(white), "interno_piastrelle")
    blue, yellow, green = hexc("#3B62A8"), hexc("#DDB046"), hexc("#4C8A63")

    def majolica(x, y):
        # a tile of eight pixels: a yellow heart, blue palmettes, a green leaf across the corners
        u, v = x % 8 - 3.5, y % 8 - 3.5
        a, b = abs(u), abs(v)
        glaze = shade(hexc("#F0ECE0"), 1 + rng.uniform(-0.015, 0.015))
        if max(a, b) > 3.4 and (x % 8 == 7 or y % 8 == 7):
            return hexc("#CFCABB")
        if a < 1 and b < 1:
            return yellow
        if (a < 1 and b < 3) or (b < 1 and a < 3):
            return blue
        if abs(a - b) < 0.5 and a > 2:
            return green
        if abs(a - b) < 0.5:
            return shade(blue, 1.3)
        return glaze

    save(square(majolica), "interno_maiolica")

    def riser(x, y):
        c = majolica(x, y)
        return hexc("#B8714D") if y == 0 else c

    save(square(riser), "alzata_maiolica")


# ------------------------------------------------------------------ the doors
def doors():
    rng = random.Random(1930)

    def panels(base, rows, glass=None):
        img = square(lambda x, y: shade(base, (0.84 if x in (0, 15) else 1.0) + 0.02 * ((x * 5 + y // 3) % 3 - 1) + rng.uniform(-0.015, 0.015)))
        for x0, y0, x1, y1 in rows:
            for y in range(y0, y1):
                for x in range(x0, x1):
                    f = 0.8 if y == y0 or x == x0 else 1.1 if y == y1 - 1 or x == x1 - 1 else 0.97
                    img.putpixel((x, y), glass if glass and f == 0.97 else shade(base, f + rng.uniform(-0.01, 0.01)))
        return img

    brass = hexc("#C9A44F")
    for name, colour in (("avorio", "#E9E2D0"), ("noce", "#7A5436")):
        low = panels(hexc(colour), [(3, 2, 13, 13)])
        high = panels(hexc(colour), [(3, 3, 13, 15)])
        for x, y, f in ((13, 0, 1.1), (14, 0, 0.8), (13, 1, 0.9)):
            low.putpixel((x, y), shade(brass, f))
        save(low, "porta_interna_" + name + "_sotto")
        save(high, "porta_interna_" + name + "_sopra")
    wood = hexc("#5F3A24")
    low = panels(wood, [(2, 1, 14, 6), (2, 8, 14, 14)])
    high = panels(wood, [(2, 2, 14, 8), (2, 10, 14, 15)])
    for x in (7, 8):
        high.putpixel((x, 9), brass)
    high.putpixel((7, 5), hexc("#20201E"))  # the peephole
    high.putpixel((8, 5), shade(brass, 0.9))
    for x, y in ((12, 0), (13, 0), (12, 1), (13, 1)):
        low.putpixel((x, y), shade(brass, 1.05 if y == 0 else 0.8))
    save(low, "porta_caposcala_sotto")
    save(high, "porta_caposcala_sopra")


if __name__ == "__main__":
    cementine()
    terrazzo("pavimento_graniglia", "#CDC6B8", ("#8E8171", "#EFE9DC", "#6E6A63", "#A89C88"), 1955)
    terrazzo("pavimento_graniglia_rossa", "#B4796A", ("#E6DACB", "#6B4038", "#C99684", "#8B8177"), 1962)
    tiles()
    marmi()
    ceilings()
    walls()
    doors()
    print("done")
