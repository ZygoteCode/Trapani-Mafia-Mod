#!/usr/bin/env python3
"""
Draws the building materials of Trapani (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-7), 16x16 pixel by pixel and always
the same way (fixed seeds), in place of the striped sandstone, the terracotta and the creeper face of the chiseled
sandstone that the generator used before.

    python tools/gen_materiali_textures.py

Writes src/features/world/main/resources/assets/trapani_mafia/textures/block/materiali/<name>.png:
  tufo                 the calcarenite of the old town in courses of ashlar, honey-coloured and porous
  pietra_da_taglio     finely dressed stone for portals, cornices and church fronts
  intonaco_<colour>    the light plasters of the facades: ocra, paglierino, crema, rosa, bianco, grigio, siena, each in three
                       squares (<name>, _b, _c)
  intonaco_scrostato   the plaster of the medieval quarters where it has let go, the tufa under it
  graffiato_<colour>   the scratched plasters of the blocks of flats: avana, sabbia, salvia
  bugnato_liscio       the smooth ashlar of the ground floors of the palazzi
  pietra_grigia        the bush-hammered grey stone of the plinths
  klinker, piastrelle_facciata, cemento_facciata   what the flats of the fifties to the seventies wear at their foot
  mattoni_forati       the hollow bricks of the houses never finished
  terrazza_cotto, terrazza_guaina   the terraces: terracotta tiles, silver-painted bitumen
  solaio               the floors of the flats, terrazzo above and plaster below (_sotto, _lato)
  pietra_erice         the rubble masonry of grey-beige limestone of the houses of Erice
  maiolica_verde       the glazed scales of the domes and bell towers, green with a few rusty ones
  bugnato_diamante     the diamond-pointed ashlar of the tower of the Palazzo della Giudecca
  conci_erice          the squared stones of the towers and the gates of Erice, in even courses
  megaliti_erice       the great unmortared blocks at the foot of its Elymian walls
  roccia_erice         the limestone of the mountain in its beds, light grey, with the dark cracks between them
  calcarenite          the honey-coloured rock of the shore, eaten by the sea into pits
  parapetto_mura       the full parapet of the Mura di Tramontana (ST-11), rubble of honey and grey stones under its coping,
                       <name>_sopra the coping seen from above
  maiolica_scacchi     the band of white and blue tiles of the Torretta Pepoli
  sale                 the coarse salt of the heaps of the salt pans, white with a few grey and pinkish grains
  marciapiede_rosso    the dark red pavers of the pavement along the Lungomare Dante Alighieri
  autobloccanti        the interlocking pavers of the garden of Viale Regina Elena
  lastre_banchina      the big cream slabs of the quays, worn by the ropes
  battuto              the concrete of the yards
  formella_albero      the square of earth a tree of the streets stands in, in its edge of stone (_sopra, seen from above)
  tronco_grigio        the light bark of the ficus of the avenues, and its cut end (_testa)
  asfalto_tombino, asfalto_caditoia, asfalto_rattoppo   the asphalt with a manhole, with a gully, where it has been mended
  fango_salina, fango_rosa   the bottom of their basins, grey in the cold ones and pink in the warm ones, with the felt of algae
  legno_<colour>       the painted boards of the boats and of the bathing huts: bianco, azzurro, rosso, verde
  acciaio_<colour>     the welded plates of the ships, with the rust that runs from the seams: bianco, blu
  lamiera_rossa        the red painted sheets of the caps of the windmills, with their seams and a little rust
  lamiera_verde        the green sheets of the roof of the sports hall
  cemento_vista        the bare concrete of its drum, with the mark of the boards it was cast in
  coppi, coppi_vecchi  the round tiles of the roofs (AR-16), new and weathered, seen from above, their channels north to
                       south; <name>_traverso the same from west to east, <name>_testa their round ends at the eaves,
                       <name>_fianco their side at the gable
"""
import math
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "world", "main", "resources", "assets", "trapani_mafia", "textures", "block", "materiali")


def hexc(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def mix(a, b, t):
    return tuple(round(a[k] + (b[k] - a[k]) * t) for k in range(3))


def shade(c, f):
    return (max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))), 255)


def save(img, name):
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + ".png"))


def tufo():
    """Courses 8 pixels high, the joints offset by half a block every other course; pores and a darker weathering."""
    rng = random.Random(1611)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#CFB27C")
    for y in range(16):
        for x in range(16):
            f = 1 + rng.uniform(-0.05, 0.05)
            if rng.random() < 0.12:
                f *= 0.86  # a pore
            img.putpixel((x, y), shade(base, f))
    joint = hexc("#E2D2A8")
    for x in range(16):
        img.putpixel((x, 7), shade(joint, 1 + rng.uniform(-0.03, 0.03)))
        img.putpixel((x, 15), shade(joint, 1 + rng.uniform(-0.03, 0.03)))
    for y in range(0, 7):
        img.putpixel((3, y), shade(joint, 0.98))
    for y in range(8, 15):
        img.putpixel((11, y), shade(joint, 0.98))
    for x in range(16):  # the lower edge of each block is a little darker, worn by the rain
        img.putpixel((x, 6), shade(img.getpixel((x, 6)), 0.92))
        img.putpixel((x, 14), shade(img.getpixel((x, 14)), 0.92))
    save(img, "tufo")


def pietra_da_taglio():
    """A smooth, light stone with the faint parallel marks of the chisel."""
    rng = random.Random(1612)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#D8CCB0")
    for y in range(16):
        for x in range(16):
            f = 1 + rng.uniform(-0.025, 0.025)
            if (x + 2 * y) % 7 == 0:
                f *= 0.96
            img.putpixel((x, y), shade(base, f))
    for x in range(16):
        img.putpixel((x, 0), shade(base, 1.05))
        img.putpixel((x, 15), shade(base, 0.9))
    save(img, "pietra_da_taglio")


def intonaco(name, colour, seed):
    """A light plaster of very fine grain, in three squares that a wall takes by chance so that nothing repeats along it: plain;
    <name>_b with a soft stain where the rain has run; <name>_c with a hairline crack."""
    for k, ending in enumerate(("", "_b", "_c")):
        rng = random.Random(seed * 3 + k)
        img = Image.new("RGBA", (16, 16))
        base = hexc(colour)
        cx, cy, r = rng.uniform(5, 11), rng.uniform(4, 12), rng.uniform(5, 7)
        for y in range(16):
            for x in range(16):
                f = 1 + rng.uniform(-0.018, 0.018)
                if k == 1:
                    d = (((x - cx) * 1.5) ** 2 + (y - cy) ** 2) ** 0.5
                    f -= 0.05 * max(0, 1 - d / r)
                img.putpixel((x, y), shade(base, f))
        if k == 2:
            x, y = rng.randrange(4, 12), rng.randrange(2, 6)
            for _ in range(8):
                img.putpixel((x, y), shade(base, 0.9))
                x = max(1, min(14, x + rng.choice((-1, 0, 0, 1))))
                y += 1
        save(img, "intonaco_" + name + ending)


def graffiato(name, colour, seed):
    """The scratched plaster of the blocks of flats: short vertical marks of the comb, hardly a shade apart."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    base = hexc(colour)
    marks = [rng.uniform(-0.018, 0.018) for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if rng.random() < 0.18:
                marks[x] = rng.uniform(-0.018, 0.018)
            img.putpixel((x, y), shade(base, 1 + marks[x] + rng.uniform(-0.012, 0.012)))
    save(img, name)


def intonaco_scrostato():
    """Ochre plaster that has let go: the courses of tufa under it, with the broken edge of the plaster in the light."""
    rng = random.Random(1693)
    stone = Image.open(os.path.join(OUT, "tufo.png")).convert("RGBA")
    img = Image.new("RGBA", (16, 16))
    plaster = hexc("#D9BE8C")
    holes = [(4, 5, 4.4), (12, 11, 4.0), (11, 2, 2.4), (2, 13, 2.6)]
    edge = [[min(((x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2) ** 0.5 - r + rng.uniform(-0.7, 0.7) for cx, cy, r in holes) for x in range(16)] for y in range(16)]
    for y in range(16):
        for x in range(16):
            if edge[y][x] < 0:
                img.putpixel((x, y), shade(stone.getpixel((x, y)), 0.86 if edge[y][x] > -0.9 else 0.94))
            else:
                img.putpixel((x, y), shade(plaster, (1.06 if edge[y][x] < 0.9 else 1.0) + rng.uniform(-0.03, 0.03)))
    save(img, "intonaco_scrostato")


def bugnato_liscio():
    """Smooth ashlar of the ground floors: courses of half a metre, the joints sunk and dark below, lit above."""
    rng = random.Random(1869)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#DCCBA4")
    for y in range(16):
        for x in range(16):
            row = y // 8
            joint = (x - (0 if row == 0 else 8)) % 16
            f = 1 + rng.uniform(-0.025, 0.025)
            if y % 8 == 7 or joint == 15:
                f = 0.66
            elif y % 8 == 0 or joint == 0:
                f = 1.07
            elif y % 8 == 6 or joint == 14:
                f = 0.91
            img.putpixel((x, y), shade(base, f))
    save(img, "bugnato_liscio")


def pietra_grigia():
    """The grey stone of the plinths, worked with the bush hammer: one slab to a block, a lighter edge drawn with the chisel."""
    rng = random.Random(1501)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#8F8C86")
    for y in range(16):
        for x in range(16):
            f = 1 + rng.uniform(-0.07, 0.07)
            if x in (0, 15) or y in (0, 15):
                f = 1.1 + rng.uniform(-0.02, 0.02)
            if x == 15 or y == 15:
                f = 0.78
            img.putpixel((x, y), shade(base, f))
    save(img, "pietra_grigia")


def klinker():
    """The small brown tiles of the sixties, four courses to the half metre, each its own shade of brown."""
    rng = random.Random(1962)
    img = Image.new("RGBA", (16, 16))
    tones = [hexc(c) for c in ("#9A5A3E", "#8B4F36", "#A4644A", "#7F4A34", "#945540")]
    for row in range(8):
        shift = 0 if row % 2 == 0 else 2
        for x in range(16):
            tile = (x + shift) // 4
            tone = tones[(tile * 7 + row * 3 + (tile * row) % 4) % len(tones)]
            joint = (x + shift) % 4 == 3
            for y in (row * 2, row * 2 + 1):
                c = hexc("#B9A994") if joint and y % 2 == 1 else shade(tone, (1.05 if y % 2 == 0 else 0.93) + rng.uniform(-0.02, 0.02))
                img.putpixel((x, y), shade(c, 0.9) if joint and y % 2 == 0 else c)
    save(img, "klinker")


def mattoni_rossi():
    """Fair-faced bricks of the end of the nineteenth century, five courses to the half metre, thin pale joints: the custom house."""
    rng = random.Random(1890)
    img = Image.new("RGBA", (16, 16))
    tones = [hexc(c) for c in ("#B4614A", "#A95642", "#BD6E55", "#AE5C48", "#B8674F")]
    for y in range(16):
        row, deep = y // 2, y % 2
        shift = 0 if row % 2 == 0 else 2
        for x in range(16):
            brick = (x + shift) // 4
            tone = tones[(brick * 5 + row * 3 + (brick * row) % 3) % len(tones)]
            joint = (x + shift) % 4 == 3
            c = mix(tone, hexc("#D8C4AE"), 0.5) if joint and deep == 0 else tone
            img.putpixel((x, y), shade(c, (1.05 if deep == 0 else 0.88) + rng.uniform(-0.03, 0.03)))
    save(img, "mattoni_rossi")


def fasce_ocra():
    """Ochre plaster worked in bands, a groove to each block that catches the shade: the ground floors of the palaces of Via Garibaldi."""
    rng = random.Random(1688)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#D9B06A")
    for y in range(16):
        for x in range(16):
            f = 1 + rng.uniform(-0.025, 0.025) + 0.02 * math.sin(x * 0.8 + y * 0.5)
            f *= 0.62 if y == 15 else 0.8 if y == 14 else 1.08 if y == 0 else 1
            img.putpixel((x, y), shade(base, f))
    for _ in range(3):  # where the plaster has faded
        x, y = rng.randint(1, 11), rng.randint(2, 10)
        for k in range(rng.randint(2, 4)):
            img.putpixel((x + k, y), shade(base, 1.07))
    save(img, "fasce_ocra")


def travertino():
    """Slabs of pinkish travertine, a metre high, with the veins and the little holes of the stone lying flat: the public buildings of the sixties."""
    rng = random.Random(1966)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#CDB9A4")
    veins = [1 + 0.05 * math.sin(y * 1.9) + rng.uniform(-0.02, 0.02) for y in range(16)]
    for y in range(16):
        for x in range(16):
            f = veins[y] + 0.015 * math.sin(x * 0.7 + y * 2.1) + rng.uniform(-0.012, 0.012)
            if y == 15 or x == 15:
                f *= 0.82
            elif y == 0:
                f *= 1.05
            img.putpixel((x, y), shade(base, f))
    for _ in range(9):
        x, y = rng.randint(1, 12), rng.randint(2, 13)
        for k in range(rng.randint(1, 3)):
            img.putpixel((min(14, x + k), y), shade(base, 0.78))
    save(img, "travertino")


def piastrelle_facciata():
    """The glazed tiles of the fronts of the seventies: two centimetres and a half, sage green with a few paler ones."""
    rng = random.Random(1971)
    img = Image.new("RGBA", (16, 16))
    tones = [hexc(c) for c in ("#9DB3A2", "#A9BDAE", "#93AA99", "#B4C5B6")]
    for y in range(16):
        for x in range(16):
            tone = tones[rng.choice([0, 0, 1, 1, 2, 3]) if (x % 4, y % 4) == (0, 0) else 0]
            img.putpixel((x, y), tone)
    cells = [[rng.choice([0, 0, 1, 1, 2, 3]) for _ in range(4)] for _ in range(4)]
    for y in range(16):
        for x in range(16):
            tone = tones[cells[y // 4][x // 4]]
            f = 0.82 if x % 4 == 3 or y % 4 == 3 else 1.07 if x % 4 == 0 and y % 4 == 0 else 1.0
            img.putpixel((x, y), shade(tone, f + rng.uniform(-0.012, 0.012)))
    save(img, "piastrelle_facciata")


def cemento_facciata():
    """Painted concrete of the ground floors and of the garages: the mark of the formwork, the damp at the foot."""
    rng = random.Random(1958)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#B9B6AE")
    for y in range(16):
        for x in range(16):
            f = 1 + rng.uniform(-0.03, 0.03) - (0.05 if y % 8 == 7 else 0) - (0.04 if (x * 7 + y * 3) % 29 == 0 else 0)
            img.putpixel((x, y), shade(base, f))
    save(img, "cemento_facciata")


def mattoni_forati():
    """The hollow bricks of a house never finished, with the mortar that has oozed between them."""
    rng = random.Random(1983)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#B5734E")
    for y in range(16):
        for x in range(16):
            row = y // 5
            joint = (x + (0 if row % 2 == 0 else 6)) % 12
            if y % 5 == 4 or joint == 11:
                img.putpixel((x, y), shade(hexc("#B7B2A6"), 1 + rng.uniform(-0.05, 0.05)))
            else:
                f = (0.88 if y % 5 in (1, 3) else 1.04) + rng.uniform(-0.03, 0.03)  # the grooves for the plaster
                img.putpixel((x, y), shade(base, f))
    save(img, "mattoni_forati")


def terrazza_cotto():
    """The terraces of the old houses: terracotta tiles of a foot, faded by the sun, a few darker."""
    rng = random.Random(1890)
    img = Image.new("RGBA", (16, 16))
    tones = [hexc(c) for c in ("#C28A66", "#B87E5B", "#CB9774", "#AD7453")]
    cells = [[rng.choice([0, 0, 1, 2, 3]) for _ in range(4)] for _ in range(4)]
    for y in range(16):
        for x in range(16):
            f = 0.74 if x % 4 == 3 or y % 4 == 3 else 1.0
            img.putpixel((x, y), shade(tones[cells[y // 4][x // 4]], f + rng.uniform(-0.04, 0.04)))
    save(img, "terrazza_cotto")


def terrazza_guaina():
    """The terraces of the flats under their bitumen sheets painted silver: the seams, the puddles that have dried."""
    rng = random.Random(1987)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#B4B5B2")
    for y in range(16):
        for x in range(16):
            d = ((x - 10) ** 2 + (y - 6) ** 2) ** 0.5
            f = 1 + rng.uniform(-0.025, 0.025) - (0.06 if 4.0 < d < 5.2 else 0) - (0.14 if y == 15 else 0) + (0.05 if y == 14 else 0)
            img.putpixel((x, y), shade(base, f))
    save(img, "terrazza_guaina")


def solaio():
    """The floors of the flats, seen from above: terrazzo tiles of a foot and a half, speckled; <name>_sotto the plaster
    below; <name>_lato the edge of the slab."""
    rng = random.Random(1955)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#CFC6B4")
    specks = [hexc(c) for c in ("#8E8171", "#EFE9DC", "#A8573F", "#6E6A63")]
    for y in range(16):
        for x in range(16):
            c = shade(base, 1 + rng.uniform(-0.03, 0.03))
            if rng.random() < 0.2:
                c = shade(rng.choice(specks), rng.uniform(0.95, 1.1))
            if x % 8 == 7 or y % 8 == 7:
                c = shade(base, 0.82)
            img.putpixel((x, y), c)
    save(img, "solaio")
    for name, tone in (("solaio_sotto", "#EFECE4"), ("solaio_lato", "#D9D4C8")):
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), shade(hexc(tone), 1 + rng.uniform(-0.012, 0.012)))
        save(img, name)


def porte():
    """The doors of the houses, two squares each (<name>_sotto, <name>_sopra): walnut with carved panels and a brass knocker;
    green boards with a fanlight of iron; the aluminium and wired glass of the blocks of flats."""
    rng = random.Random(1742)

    def square():
        return Image.new("RGBA", (16, 16), (0, 0, 0, 0))

    def wood(img, base, x0, y0, x1, y1, f=1.0):
        for y in range(y0, y1):
            for x in range(x0, x1):
                grain = 0.04 * ((x * 5 + y // 3) % 3 - 1)
                img.putpixel((x, y), shade(base, f + grain + rng.uniform(-0.03, 0.03)))

    def panel(img, base, x0, y0, x1, y1):
        """A raised panel in its moulding."""
        wood(img, base, x0, y0, x1, y1, 0.94)
        for x in range(x0, x1):
            img.putpixel((x, y0), shade(base, 0.62))
            img.putpixel((x, y1 - 1), shade(base, 1.22))
        for y in range(y0, y1):
            img.putpixel((x0, y), shade(base, 0.62))
            img.putpixel((x1 - 1, y), shade(base, 1.16))

    walnut = hexc("#5B3B24")
    low, high = square(), square()
    for img in (low, high):
        wood(img, walnut, 0, 0, 16, 16)
        for y in range(16):
            img.putpixel((0, y), shade(walnut, 0.72))
            img.putpixel((15, y), shade(walnut, 0.72))
    panel(low, walnut, 2, 1, 7, 6)
    panel(low, walnut, 9, 1, 14, 6)
    panel(low, walnut, 2, 8, 14, 14)
    panel(high, walnut, 2, 2, 7, 9)
    panel(high, walnut, 9, 2, 14, 9)
    panel(high, walnut, 2, 11, 7, 15)
    panel(high, walnut, 9, 11, 14, 15)
    for x, y in ((7, 12), (8, 12), (7, 13), (8, 13)):
        high.putpixel((x, y), shade(hexc("#C9A24B"), 1.1 if y == 12 else 0.85))
    low.putpixel((13, 2), hexc("#C9A24B"))
    save(low, "porta_noce_sotto")
    save(high, "porta_noce_sopra")

    green = hexc("#3F6B54")
    low, high = square(), square()
    for img in (low, high):
        wood(img, green, 0, 0, 16, 16)
        for x in (0, 4, 8, 12):  # the boards
            for y in range(16):
                img.putpixel((x, y), shade(green, 0.7))
    for x in range(16):
        low.putpixel((x, 15), shade(green, 0.6))
        for y in (3, 4, 11, 12):  # the ledges
            low.putpixel((x, y), shade(green, 1.12 if y in (3, 11) else 0.86))
        high.putpixel((x, 8), shade(green, 0.6))
        high.putpixel((x, 9), shade(green, 1.14))
    for y in range(1, 7):  # the fanlight
        for x in range(1, 15):
            iron = (x + y) % 4 == 0 or (x - y) % 4 == 0 or y in (1, 6) or x in (1, 14)
            high.putpixel((x, y), hexc("#26282A") if iron else (158, 190, 196, 150))
    low.putpixel((14, 1), hexc("#D8D4C8"))
    low.putpixel((14, 2), hexc("#A8A49A"))
    save(low, "porta_verde_sotto")
    save(high, "porta_verde_sopra")

    metal = hexc("#8A6A44")
    low, high = square(), square()
    for img, kick in ((low, 11), (high, 16)):
        for y in range(16):
            for x in range(16):
                frame = x < 2 or x > 13 or y >= kick or (img is high and y < 2) or (img is low and y == 2)
                if frame:
                    img.putpixel((x, y), shade(metal, (1.2 if x in (0, 14) else 0.8 if x in (1, 15) else 1.0) + rng.uniform(-0.02, 0.02)))
                else:
                    wire = (x - 2) % 3 == 0 or (y + (0 if img is high else 1)) % 3 == 0
                    img.putpixel((x, y), (126, 146, 146, 190) if wire else (172, 196, 198, 130))
    for y in range(1, 6):
        low.putpixel((12, y), hexc("#D9D5CA"))
    save(low, "porta_alluminio_sotto")
    save(high, "porta_alluminio_sopra")


def pietra_erice():
    """The rubble masonry of Erice: grey-beige limestone roughly squared, in courses of uneven height, close together with a
    mortar hardly darker. Three squares whose courses meet at their sides, so that no stone comes back at once along a wall."""
    tones = [hexc(c) for c in ("#B7AFA0", "#ADA596", "#C0B8A9", "#B2AA9B", "#BAB2A3", "#A69E90", "#B5AC97")]
    for k, ending in enumerate(("", "_b", "_c")):
        rng = random.Random(1661 + 7 * k)
        mortar = hexc("#958D7F")
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), shade(mortar, 1 + rng.uniform(-0.05, 0.05)))
        y = 0
        for h in (5, 3, 4, 4):
            widths = []
            while sum(widths) < 16:
                widths.append(rng.choice([4, 5, 5, 6, 7]))
            over = sum(widths) - 16
            widths[-1] -= over
            if widths[-1] < 3:
                widths[-2] += widths.pop()
            x = rng.randrange(4)
            for w in widths:
                tone = rng.choice(tones)
                for dy in range(h - 1):
                    for dx in range(w - 1):
                        if dy in (0, h - 2) and dx in (0, w - 2) and rng.random() < 0.35:
                            continue  # a corner knocked off the stone
                        light = 1.07 if dy == 0 else 0.93 if dy == h - 2 else 1.0
                        img.putpixel(((x + dx) % 16, y + dy), shade(tone, light * (1 + rng.uniform(-0.035, 0.035))))
                x += w
            y += h
        save(img, "pietra_erice" + ending)


def maiolica_verde():
    """The scales of glazed majolica of the domes of Trapani, half a scale apart from row to row: greens of different
    firings, a shine on the round edge, one whose glaze is worn down to the clay."""
    rng = random.Random(1740)
    img = Image.new("RGBA", (16, 16))
    greens = [hexc(c) for c in ("#3B7F58", "#336F4C", "#468C64", "#2E6547", "#3F8268")]
    clay = hexc("#7C6A40")
    tones = {}
    for row in range(-1, 5):
        for col in range(-1, 5):
            key = (row % 4, col % 4)
            if key not in tones:
                tones[key] = clay if key == (1, 2) else rng.choice(greens)
    for y in range(16):
        for x in range(16):
            row = y // 4
            off = 2 if row % 2 else 0
            col, dx, dy = (x + off) // 4, (x + off) % 4, y % 4
            edge = dy == 3 and dx in (0, 3)  # the round lower edge shows the scale of the row below
            tone = tones[((row + 1) % 4, ((x + (0 if row % 2 else 2)) // 4) % 4)] if edge else tones[(row % 4, col % 4)]
            f = 0.72 if dx == 0 and not edge else 1.22 if dy == 2 and dx in (1, 2) else 0.9 if dy == 0 else 1.0
            img.putpixel((x, y), shade(tone, f * (1 + rng.uniform(-0.04, 0.04))))
    save(img, "maiolica_verde")


def bugnato_diamante():
    """Four points of diamond to a block, eight pixels each: the light comes from the upper left."""
    rng = random.Random(1500)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#CDBB92")
    for y in range(16):
        for x in range(16):
            u, v = x % 8 - 3.5, y % 8 - 3.5
            if max(abs(u), abs(v)) > 3.4:
                f = 0.74  # the joint round each stone
            elif abs(u) < 1 and abs(v) < 1:
                f = 1.16  # the point
            elif abs(v) >= abs(u):
                f = 1.1 if v < 0 else 0.8
            else:
                f = 1.0 if u < 0 else 0.9
            img.putpixel((x, y), shade(base, f * (1 + rng.uniform(-0.03, 0.03))))
    save(img, "bugnato_diamante")


def conci_erice():
    """Two courses of squared stones to a block, of three lengths, their edges a little worn; thin joints of light mortar."""
    rng = random.Random(1312)
    img = Image.new("RGBA", (16, 16))
    mortar = hexc("#C6BEAC")
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade(mortar, 1 + rng.uniform(-0.04, 0.04)))
    for row, joints in enumerate(((0, 9), (4, 12))):
        for k, x0 in enumerate(joints):
            x1 = joints[(k + 1) % 2] + (16 if k else 0)
            tone = hexc(rng.choice(["#A9A190", "#9D9585", "#B3AB9A"]))
            for x in range(x0, x1 - 1):
                for y in range(row * 8, row * 8 + 7):
                    light = 1.09 if y == row * 8 or x == x0 else 0.88 if y == row * 8 + 6 or x == x1 - 2 else 1.0
                    if rng.random() < 0.07:
                        light *= 0.86  # a pit of the limestone
                    img.putpixel((x % 16, y), shade(tone, light * (1 + rng.uniform(-0.045, 0.045))))
    save(img, "conci_erice")


def megaliti_erice():
    """One great stone and the heads of two others to a block, without mortar: dark, deep joints, rough faces, some lichen."""
    rng = random.Random(800)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade(hexc("#4E493F"), 1 + rng.uniform(-0.1, 0.1)))
    stones = [(0, 0, 11, 9, "#A0988A"), (11, 0, 16, 7, "#8F8778"), (11, 7, 16, 16, "#AAA292"), (0, 9, 6, 16, "#958D7E"), (6, 9, 11, 16, "#A59D8D")]
    for x0, y0, x1, y1, c in stones:
        tone = hexc(c)
        for y in range(y0, y1 - 1):
            for x in range(x0, x1 - 1):
                if (x in (x0, x1 - 2)) and (y in (y0, y1 - 2)):
                    continue  # the corners are worn round
                light = 1.12 if y == y0 else 0.82 if y == y1 - 2 else 1.04 if x == x0 else 0.9 if x == x1 - 2 else 1.0
                tint = hexc("#A8A37A") if rng.random() < 0.06 else tone
                img.putpixel((x, y), shade(tint, light * (1 + rng.uniform(-0.09, 0.09))))
    save(img, "megaliti_erice")


def roccia_erice():
    """Beds of limestone of uneven height that go on from block to block: a light edge on top, a dark crack under, few upright ones."""
    rng = random.Random(751)
    img = Image.new("RGBA", (16, 16))
    beds = [(0, 4, "#A7A192"), (4, 7, "#968F80"), (7, 12, "#AEA89A"), (12, 16, "#9C9586")]
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade(hexc("#A19B8C"), 1 + rng.uniform(-0.05, 0.05)))
    for y0, y1, c in beds:
        tone = hexc(c)
        for x in range(16):
            wave = 1 if 3 <= x <= 8 and y0 in (4, 12) else 0  # the beds are not quite level
            for y in range(y0, y1):
                light = 1.1 if y == y0 else 0.9 if y == y1 - 2 else 1.0
                if y == y1 - 1:
                    light = 0.62 if rng.random() < 0.85 else 0.85
                if rng.random() < 0.08:
                    light *= 0.87
                img.putpixel((x, (y + wave) % 16), shade(tone, light * (1 + rng.uniform(-0.06, 0.06))))
    for x, y0, y1 in ((5, 0, 3), (12, 7, 11), (2, 12, 15), (9, 4, 6)):
        for y in range(y0, y1):
            img.putpixel((x, y), shade(img.getpixel((x, y)), 0.72))
    for _ in range(7):  # lichen, orange and grey-green
        x, y = rng.randrange(16), rng.randrange(16)
        img.putpixel((x, y), hexc(rng.choice(["#A99A63", "#8F9473", "#A99A63"])))
    save(img, "roccia_erice")


def calcarenite():
    """The soft rock of the coast of Trapani: honey-coloured, rough, full of the pits and the little basins the waves dig."""
    rng = random.Random(1860)
    img = Image.new("RGBA", (16, 16))
    base = hexc("#BFA06C")
    blot = [[rng.uniform(-1, 1) for _ in range(5)] for _ in range(5)]
    for y in range(16):
        for x in range(16):
            gx, gy, fx, fy = x // 4, y // 4, x % 4 / 4, y % 4 / 4
            n = lambda a, b: blot[b % 4][a % 4]
            v = (n(gx, gy) * (1 - fx) + n(gx + 1, gy) * fx) * (1 - fy) + (n(gx, gy + 1) * (1 - fx) + n(gx + 1, gy + 1) * fx) * fy
            img.putpixel((x, y), shade(base, 1 + 0.11 * v + rng.uniform(-0.06, 0.06)))
    for cx, cy, r in ((3, 4, 1.7), (11, 2, 1.2), (8, 9, 2.1), (14, 11, 1.4), (3, 13, 1.3)):
        for y in range(16):
            for x in range(16):
                dx, dy = min(abs(x - cx), 16 - abs(x - cx)), min(abs(y - cy), 16 - abs(y - cy))
                d = (dx * dx + dy * dy) ** 0.5
                if d <= r - 0.6:
                    img.putpixel((x, y), shade(hexc("#86683F"), 1 + rng.uniform(-0.08, 0.08)))
                elif d <= r + 0.3:
                    img.putpixel((x, y), shade(img.getpixel((x, y)), 1.12 if y > cy else 0.86))  # the rim in the light of the sky
    save(img, "calcarenite")


def parapetto_mura():
    """Uneven stones in a lot of mortar, honey-coloured and grey, and on top the worn slabs of pale stone people lean on."""
    rng = random.Random(1535)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade(hexc("#B7A988"), 1 + rng.uniform(-0.06, 0.06)))
    stones = [(0, 5, 5, 4), (6, 5, 4, 3), (11, 5, 4, 4), (4, 9, 6, 3), (11, 10, 5, 3), (0, 10, 3, 4), (4, 13, 4, 3), (9, 13, 5, 3)]
    for x0, y0, w, h in stones:
        tone = hexc(rng.choice(["#C9AE78", "#BFA06C", "#A89F8C", "#D3BE90", "#9C927E"]))
        for y in range(y0, min(16, y0 + h)):
            for x in range(x0, x0 + w):
                if (x in (x0, x0 + w - 1)) and (y in (y0, y0 + h - 1)) and rng.random() < 0.6:
                    continue
                light = 1.1 if y == y0 else 0.86 if y == y0 + h - 1 else 1.0
                img.putpixel((x % 16, y), shade(tone, light * (1 + rng.uniform(-0.06, 0.06))))
    for x in range(16):
        for y, f in ((0, 1.08), (1, 1.0), (2, 0.96), (3, 0.82), (4, 0.6)):  # the coping and the shadow under it
            img.putpixel((x, y), shade(hexc("#D9CFB6" if y < 4 else "#8F8468"), (f if y < 4 else 0.9) * (1 + rng.uniform(-0.03, 0.03))))
    save(img, "parapetto_mura")
    top = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            f = 0.97 if rng.random() < 0.2 else 1.0
            top.putpixel((x, y), shade(hexc("#D9CFB6"), f * (1 + rng.uniform(-0.035, 0.035))))
    for k in range(16):
        top.putpixel((k, 15), shade(hexc("#D9CFB6"), 0.8))  # the joint from a slab to the next
    save(top, "parapetto_mura_sopra")


def maiolica_scacchi():
    """The band of the round tower of the Torretta Pepoli: three rows of white and blue tiles between two thin ledges of stone."""
    rng = random.Random(1873)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if y < 2 or y > 13:
                c = shade(hexc("#D3C29A"), (1.06 if y in (0, 14) else 0.86) * (1 + rng.uniform(-0.04, 0.04)))
            else:
                white = (x // 4 + (y - 2) // 4) % 2 == 0
                f = 0.86 if x % 4 == 3 or (y - 2) % 4 == 3 else 1.08 if x % 4 == 0 and (y - 2) % 4 == 0 else 1
                c = shade(hexc("#E6E3D8" if white else "#27366F"), f * (1 + rng.uniform(-0.04, 0.04)))
            img.putpixel((x, y), c)
    save(img, "maiolica_scacchi")


def sale():
    """Coarse grains: white, with the shadow under the larger ones and the faint pink of the brine here and there."""
    rng = random.Random(1966)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade(hexc("#F1F0EA"), 1 + rng.uniform(-0.025, 0.02)))
    for _ in range(26):
        x, y = rng.randrange(16), rng.randrange(16)
        img.putpixel((x, y), shade(hexc("#FFFFFF"), 1))
        img.putpixel((x, (y + 1) % 16), shade(hexc("#D9DAD8"), 1 + rng.uniform(-0.03, 0.03)))
    for _ in range(9):
        img.putpixel((rng.randrange(16), rng.randrange(16)), shade(hexc("#EBDCD8"), 1 + rng.uniform(-0.02, 0.02)))
    save(img, "sale")


def fondo_vasca(name, silt, felt, part, seed):
    """The bottom of a basin of the salt pans: silt combed by the wind into ripples, with the felt of algae that grows on it, here thicker, there thinner."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    waves = [(rng.choice((-2, -1, 1, 2)), rng.choice((-2, -1, 0, 1, 2)), rng.uniform(0, 6.3)) for _ in range(5)]
    for y in range(16):
        for x in range(16):
            thick = sum(math.sin((a * x + b * y) * math.pi / 8 + c) for a, b, c in waves) / 5
            f = max(0, min(1, 0.5 + part + thick + rng.uniform(-0.12, 0.12)))
            tone = tuple(p + (q - p) * f for p, q in zip(hexc(silt), hexc(felt)))
            wave = math.sin((y + 1.4 * math.sin(x * math.pi / 8)) * math.pi / 4)
            img.putpixel((x, y), shade(tone, 1 + 0.035 * wave + rng.uniform(-0.03, 0.03)))
    save(img, name)


def marciapiede_rosso():
    """The pavement of the seafront: dark red concrete pavers, twenty centimetres by ten, laid like bricks, worn pale by the steps and the salt."""
    rng = random.Random(1979)
    tones = {}
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            row = y // 2
            at = (x + 2 * (row % 2)) % 16
            key = (at // 4, row)
            if key not in tones:
                tones[key] = 1 + rng.uniform(-0.13, 0.13)
            f = tones[key] * (0.86 if y % 2 else 1.03) * (0.9 if at % 4 == 3 else 1)
            img.putpixel((x, y), shade(hexc("#85504A"), f * (1 + rng.uniform(-0.03, 0.03))))
    save(img, "marciapiede_rosso")


def pietrisco():
    """The ballast of a railway: broken grey stones as large as a fist, some of them brown with the rust of the rails, black between one and the other."""
    rng = random.Random(1987)
    img = Image.new("RGBA", (16, 16))
    seeds = [(rng.uniform(0, 16), rng.uniform(0, 16), rng.uniform(0.82, 1.16), rng.random() < 0.3) for _ in range(34)]
    for y in range(16):
        for x in range(16):
            near = sorted((min((x + 0.5 - sx + 16 * a) ** 2 + (y + 0.5 - sy + 16 * b) ** 2 for a in (-1, 0, 1) for b in (-1, 0, 1)), k) for k, (sx, sy, _, _) in enumerate(seeds))
            (d1, k), (d2, _) = near[0], near[1]
            _, sy, f, rusty = seeds[k]
            edge = d2 ** 0.5 - d1 ** 0.5
            light = f * (0.62 if edge < 0.42 else 1.1 if y + 0.5 < sy else 0.94) * (1 + rng.uniform(-0.03, 0.03))
            img.putpixel((x, y), shade(hexc("#8A7762" if rusty else "#8C8983"), light))
    save(img, "pietrisco")


def autobloccanti():
    """Interlocking pavers, twenty centimetres by ten, laid in a herringbone, grey turned to sand by the sun."""
    rng = random.Random(1984)
    img = Image.new("RGBA", (16, 16))
    tones = {}
    for y in range(16):
        for x in range(16):
            # herringbone of bricks 4 x 2: along each diagonal of squares two by two a brick lies and the next one stands
            cx, cy = x // 2, y // 2
            k = (cx - cy) % 4
            if k in (0, 1):
                key, edge = ("h", cx - k, cy), y % 2 == 1 or x % 2 == 1 and k == 1
            else:
                key, edge = ("v", cx, cy - (3 - k)), x % 2 == 1 or y % 2 == 1 and k == 2
            key = (key[0], key[1] % 8, key[2] % 8)
            f = tones.setdefault(key, rng.uniform(0.88, 1.1)) * (0.84 if edge else 1.02)
            img.putpixel((x, y), shade(hexc("#A79C8A"), f * (1 + rng.uniform(-0.03, 0.03))))
    save(img, "autobloccanti")


def lastre_banchina():
    """The quays: slabs of cream stone a metre by half, their joints dark, pitted and greyed here and there."""
    rng = random.Random(1985)
    img = Image.new("RGBA", (16, 16))
    tones = [rng.uniform(0.94, 1.04) for _ in range(4)]
    for y in range(16):
        for x in range(16):
            row = y // 8
            at = (x + (7 if row else 0)) % 16
            joint = y % 8 == 7 or at == 15
            f = tones[row] * (0.74 if joint else 1) * (1 + rng.uniform(-0.035, 0.035))
            if not joint and rng.random() < 0.05:
                f *= 0.87
            img.putpixel((x, y), shade(hexc("#D3C8B2"), f))
    save(img, "lastre_banchina")


def battuto():
    """The concrete of a yard, poured and left to itself: patches of damp and of oil, a crack."""
    rng = random.Random(1986)
    img = Image.new("RGBA", (16, 16))
    spots = [(rng.uniform(0, 16), rng.uniform(0, 16), rng.uniform(2, 5), rng.uniform(0.9, 1.06)) for _ in range(7)]
    crack = {(11, y) if y < 6 else (11 - (y - 5) // 2, y) for y in range(2, 13)}
    for y in range(16):
        for x in range(16):
            f = 1.0
            for sx, sy, r, t in spots:
                dx, dy = min(abs(x - sx), 16 - abs(x - sx)), min(abs(y - sy), 16 - abs(y - sy))
                if dx * dx + dy * dy < r * r:
                    f *= t
            if (x, y) in crack:
                f *= 0.8
            img.putpixel((x, y), shade(hexc("#A3A097"), f * (1 + rng.uniform(-0.035, 0.035))))
    save(img, "battuto")


def formella_albero():
    """The square cut in a pavement for a tree: an edge of stone as thick as a hand, trodden earth, a dry leaf and a blade of grass."""
    rng = random.Random(1987)
    top, side = Image.new("RGBA", (16, 16)), Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            f = 1 + rng.uniform(-0.05, 0.05)
            if edge == 0:
                top.putpixel((x, y), shade(hexc("#C9C2B2"), f))
            elif edge == 1:
                top.putpixel((x, y), shade(hexc("#B3AC9C"), f * (0.8 if x == 1 or y == 1 else 1)))
            else:
                leaf = rng.random()
                tone = "#9A7A45" if leaf < 0.04 else "#6E7D3C" if leaf < 0.08 else "#6A5238"
                top.putpixel((x, y), shade(hexc(tone), f * rng.uniform(0.88, 1.1)))
            side.putpixel((x, y), shade(hexc("#C2BAA9") if y < 3 else hexc("#6A5238"), f))
    save(side, "formella_albero")
    save(top, "formella_albero_sopra")


def tronco_grigio():
    """The bark of the ficus and of the coral trees of the avenues: smooth light grey, folded lengthwise like a cloth; and its cut end."""
    rng = random.Random(1980)
    side, end = Image.new("RGBA", (16, 16)), Image.new("RGBA", (16, 16))
    folds = [rng.uniform(0.82, 1.1) for _ in range(16)]
    for x in (2, 3, 8, 13):
        folds[x] *= 0.8
    for y in range(16):
        for x in range(16):
            at = (x + round(1.2 * math.sin((y + x) * math.pi / 8))) % 16
            side.putpixel((x, y), shade(hexc("#A49D90"), folds[at] * (1 + rng.uniform(-0.05, 0.05))))
            d = max(abs(x - 7.5), abs(y - 7.5))
            end.putpixel((x, y), shade(hexc("#A49D90") if d > 6.6 else hexc("#C9B48F"), (0.93 if int(d) % 2 else 1.03) * (1 + rng.uniform(-0.04, 0.04))))
    save(side, "tronco_grigio")
    save(end, "tronco_grigio_testa")


def asphalt_with(name, draw, seed):
    """The asphalt of the streets with something set in it, seen from above."""
    rng = random.Random(seed)
    img = Image.open(os.path.join(os.path.dirname(OUT), "materiali", "asfalto.png")).convert("RGBA")
    draw(img, rng)
    save(img, name)


def manhole(img, rng):
    """A cast-iron cover sixty centimetres wide in its square frame, with the pattern of its ribs."""
    for y in range(2, 14):
        for x in range(2, 14):
            d = math.hypot(x - 7.5, y - 7.5)
            f = 0.62 if max(abs(x - 7.5), abs(y - 7.5)) > 5 else 0.5 if 4.6 < d <= 5.3 else (0.95 if (x // 2 + y // 2) % 2 else 0.72) if d <= 4.6 else 0.8
            img.putpixel((x, y), shade(hexc("#5B5A58"), f * (1 + rng.uniform(-0.05, 0.05))))


def gully(img, rng):
    """The grate of a gully: bars of iron over the dark."""
    for y in range(3, 13):
        for x in range(3, 13):
            edge = x in (3, 12) or y in (3, 12)
            img.putpixel((x, y), shade(hexc("#6A6865") if edge or x % 2 else hexc("#1E1E1F"), 1 + rng.uniform(-0.06, 0.06)))


def patch(img, rng):
    """A trench dug and filled again: newer asphalt, darker, its edge sealed with bitumen."""
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade(hexc("#3A3A3D"), 1 + rng.uniform(-0.09, 0.09)))


def dug(img, rng):
    """The bottom of a trench: damp brown earth, the stones in it, the marks of the bucket's teeth."""
    for y in range(16):
        for x in range(16):
            f = (0.82 if x % 5 == 1 else 1.0) * (1 + rng.uniform(-0.11, 0.11))
            img.putpixel((x, y), shade(hexc("#6B4F36"), f))
    for _ in range(9):
        x, y = rng.randrange(15), rng.randrange(15)
        for dx, dy, f in ((0, 0, 1.1), (1, 0, 0.95), (0, 1, 0.8)):
            img.putpixel((x + dx, y + dy), shade(hexc("#A39A88"), f))


def milled(img, rng):
    """The asphalt after the milling machine: grey, in fine furrows, the stones cut open."""
    for y in range(16):
        for x in range(16):
            stone = rng.random() < 0.1
            img.putpixel((x, y), shade(hexc("#A7A39A") if stone else hexc("#6E6C69"), (0.78 if y % 3 == 0 else 1.05) * (1 + rng.uniform(-0.07, 0.07))))


def fresh(img, rng):
    """The asphalt just laid: almost black, shining a little, rolled flat."""
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade(hexc("#232327"), (1.35 if rng.random() < 0.06 else 1.0) * (1 + rng.uniform(-0.08, 0.08))))


def pavimento_tattile():
    """The tactile paving at the kerb ramps of the crossings (phase 19 [UL-39]): yellow tiles of forty centimetres with the raised domes of the warning
    pattern, four by four on a block, each lit on its top and shadowed below, the joints of the tiles darker."""
    rng = random.Random(1986)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = shade(hexc("#E2B312"), 1 + rng.uniform(-0.05, 0.05))
            if x % 8 == 0 or y % 8 == 0:
                c = shade(c, 0.8)  # the joint between two tiles
            dx, dy = x % 4 - 1.5, y % 4 - 1.5
            if math.hypot(dx, dy) < 1.3:
                c = shade(hexc("#F2CC3C"), 1.12 if dx + dy < 0 else 0.9)  # a dome, lit from above on the left
            img.putpixel((x, y), c)
    save(img, "pavimento_tattile")


def pothole(img, rng):
    """A pothole (phase 19 [UL-20]): the asphalt broken open in an uneven patch, the crumbled edge lighter, the bottom dark with gravel and a little
    water in the deepest part."""
    cx, cz = 7.5 + rng.uniform(-1, 1), 7.5 + rng.uniform(-1, 1)
    for y in range(16):
        for x in range(16):
            d = math.hypot((x - cx) * 1.0, (y - cz) * 1.25) + 0.9 * math.sin(math.atan2(y - cz, x - cx) * 3 + 0.7)
            if d < 3.2:
                f = 0.42 if d < 1.4 and rng.random() < 0.5 else 0.55
                img.putpixel((x, y), shade(hexc("#4E5258") if d < 1.6 and rng.random() < 0.3 else hexc("#2A2A2C"), f * 1.6 * (1 + rng.uniform(-0.1, 0.1))))
            elif d < 4.6:
                img.putpixel((x, y), shade(hexc("#6E6D6A"), 1 + rng.uniform(-0.12, 0.12)))
            elif d < 5.2 and rng.random() < 0.45:
                img.putpixel((x, y), shade(hexc("#7C7B77"), 1 + rng.uniform(-0.1, 0.1)))


def lamiera_rossa():
    """Painted sheets half a block wide, a raised seam between them, the paint faded by the sun and worn at the laps."""
    rng = random.Random(1967)
    img = Image.new("RGBA", (16, 16))
    tones = [hexc("#A93A30"), hexc("#B24238")]
    for y in range(16):
        for x in range(16):
            f = 1.16 if x % 8 == 0 else 0.72 if x % 8 == 1 else 1 + 0.02 * (x % 8 - 4)
            if y in (7, 15) and x % 8 > 1:
                f *= 0.86  # the lap of one sheet over the other
            img.putpixel((x, y), shade(tones[(x // 8 + y // 8) % 2], f * (1 + rng.uniform(-0.035, 0.035))))
    for x, y in ((3, 8), (4, 8), (12, 0), (13, 0), (13, 1), (6, 14), (10, 9)):
        img.putpixel((x, y), shade(hexc("#7B4A32"), 1 + rng.uniform(-0.06, 0.06)))
    save(img, "lamiera_rossa")


def lamiera_verde():
    """The long sheets of the roof of the sports hall: green, a seam every half block, washed out by thirty years of sun."""
    rng = random.Random(1991)
    img = Image.new("RGBA", (16, 16))
    tones = [hexc("#2F6A52"), hexc("#34715A")]
    for y in range(16):
        for x in range(16):
            f = 1.2 if x % 8 == 0 else 0.74 if x % 8 == 1 else 1 + 0.015 * (x % 8 - 4)
            f *= 1 + 0.05 * math.sin(y * 0.8 + (x // 8) * 2)
            img.putpixel((x, y), shade(tones[(x // 8 + y // 11) % 2], f * (1 + rng.uniform(-0.03, 0.03))))
    for x, y in ((4, 3), (4, 4), (11, 9), (12, 10), (6, 13)):
        img.putpixel((x, y), shade(hexc("#5C8F7B"), 1 + rng.uniform(-0.05, 0.05)))
    save(img, "lamiera_verde")


def cemento_vista():
    """Concrete as it came out of its boards, a board a quarter of a block high: the grain of the wood, the drips, the holes of the ties."""
    rng = random.Random(1986)
    img = Image.new("RGBA", (16, 16))
    tones = [shade(hexc("#BBB09B"), f) for f in (1.0, 0.96, 1.04, 0.98)]
    for y in range(16):
        for x in range(16):
            f = 1 + rng.uniform(-0.03, 0.03) - (0.12 if y % 4 == 3 else 0) + (0.04 if y % 4 == 0 else 0) - (0.05 if (x * 5 + y // 4 * 7) % 13 == 0 else 0)
            img.putpixel((x, y), shade(tones[y // 4], f))
    for x, top, length in ((3, 0, 9), (10, 4, 7), (13, 0, 5)):
        for y in range(top, top + length):
            img.putpixel((x, y), shade(hexc("#A09580"), 1 + rng.uniform(-0.03, 0.03)))
    for x, y in ((6, 6), (14, 13)):
        img.putpixel((x, y), hexc("#5E564A"))
    save(img, "cemento_vista")


def legno(name, paint, seed):
    """Boards a quarter of a block wide, the paint a little worn at their edges, the wood showing in a few places."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    tones = [shade(hexc(paint), 1 + rng.uniform(-0.04, 0.04)) for _ in range(4)]
    for y in range(16):
        for x in range(16):
            f = 0.7 if y % 4 == 3 else 1.05 if y % 4 == 0 else 1
            end = (x + 5 * (y // 4)) % 16 == 0
            img.putpixel((x, y), shade(tones[y // 4], f * (0.78 if end and y % 4 != 3 else 1) * (1 + rng.uniform(-0.03, 0.03))))
    for _ in range(5):
        x, y = rng.randrange(15), rng.randrange(4) * 4 + rng.randrange(3)
        for k in range(rng.randrange(1, 3)):
            img.putpixel((x + k, y), shade(hexc("#9C7B56"), 1 + rng.uniform(-0.08, 0.08)))
    save(img, "legno_" + name)


def acciaio(name, paint, rust, seed):
    """Plates a block long with their weld, flat paint, and under the weld a thread or two of rust."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            f = 0.86 if y == 0 or x == 0 else 1.05 if y == 1 else 1
            img.putpixel((x, y), shade(hexc(paint), f * (1 + rng.uniform(-0.018, 0.018))))
    for x, length in ((4, 5), (11, 3)):
        for y in range(1, 1 + length):
            c, p = hexc(rust), img.getpixel((x, y))
            k = 0.4 * (1 - (y - 1) / length)
            img.putpixel((x, y), tuple(int(p[i] * (1 - k) + c[i] * k) for i in range(3)) + (255,))
    save(img, "acciaio_" + name)


def coppi(name, tones, dirt, seed):
    """Four channels to a block: the round covers over the hollows, each tile eight pixels long, its lower end over the next."""
    rng = random.Random(seed)
    top = Image.new("RGBA", (16, 16))
    colours = {(c, r): hexc(rng.choice(tones)) for c in range(4) for r in range(2)}
    round_light = (0.62, 0.96, 1.14, 0.9)  # the hollow, the side in the light, the crown, the side in the shade
    for y in range(16):
        for x in range(16):
            c, k = x // 4, x % 4
            v = (y + (4 if c % 2 else 0)) % 16
            tone = colours[c, v // 8]
            f = round_light[k] * (0.74 if v % 8 == 7 and k else 1.06 if v % 8 == 0 and k else 1.0)
            if rng.random() < dirt and k:
                tone, f = hexc("#8E8A6C"), f * 0.98  # lichen
            top.putpixel((x, y), shade(tone, f * (1 + rng.uniform(-0.05, 0.05))))
    save(top, name)
    save(top.transpose(Image.Transpose.ROTATE_90), name + "_traverso")
    # the ends at the eaves: two rows of arches, dark under them
    head = Image.new("RGBA", (16, 16))
    side = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c, k, v = x // 4, x % 4, y % 8
            tone = colours[c, y // 8]
            arch = v <= 2 and not (v == 0 and k in (0, 3)) or v in (3, 4) and k in (0, 3)
            f = (1.1 if v == 0 else 0.95) if arch else 0.36 if v < 5 else 0.7 if v == 5 else 0.82
            head.putpixel((x, y), shade(tone, f * (1 + rng.uniform(-0.05, 0.05))))
            over = (x + (8 if y >= 8 else 0)) % 8
            f = 1.08 if v == 0 else 0.96 if v < 4 else 0.6 if v == 4 else 0.8
            side.putpixel((x, y), shade(colours[(x // 8 + y // 8) % 4, 0], f * (0.8 if over == 7 else 1) * (1 + rng.uniform(-0.05, 0.05))))
    save(head, name + "_testa")
    save(side, name + "_fianco")


if __name__ == "__main__":
    parapetto_mura()
    maiolica_scacchi()
    sale()
    fondo_vasca("fango_salina", "#939B90", "#7C8878", 0.0, 1977)
    fondo_vasca("fango_rosa", "#D09C90", "#B97C79", 0.1, 1978)
    marciapiede_rosso()
    pietrisco()
    autobloccanti()
    lastre_banchina()
    battuto()
    formella_albero()
    tronco_grigio()
    asphalt_with("asfalto_tombino", manhole, 1981)
    asphalt_with("asfalto_caditoia", gully, 1982)
    asphalt_with("asfalto_rattoppo", patch, 1983)
    asphalt_with("asfalto_buca", pothole, 1984)
    asphalt_with("scavo", dug, 1985)
    asphalt_with("asfalto_fresato", milled, 1986)
    asphalt_with("asfalto_fresco", fresh, 1987)
    pavimento_tattile()
    lamiera_rossa()
    lamiera_verde()
    cemento_vista()
    for i, (n, c) in enumerate([("bianco", "#EDE9DF"), ("azzurro", "#3F7FB5"), ("rosso", "#B03A2E"), ("verde", "#2F7A58")]):
        legno(n, c, 1970 + i)
    acciaio("bianco", "#E6E8E6", "#9A5A36", 1975)
    acciaio("blu", "#22406E", "#7A4A34", 1976)
    roccia_erice()
    calcarenite()
    conci_erice()
    megaliti_erice()
    coppi("coppi", ["#B4643E", "#BC6E46", "#A85A38", "#C27A52"], 0.0, 1701)
    coppi("coppi_vecchi", ["#A87E62", "#B58C70", "#9C6A4E", "#BC9C82", "#A58068"], 0.09, 1702)
    maiolica_verde()
    bugnato_diamante()
    pietra_erice()
    tufo()
    pietra_da_taglio()
    for i, (n, c) in enumerate([("ocra", "#D6AE6B"), ("crema", "#EADFC6"), ("rosa", "#DEB19A"), ("bianco", "#EFEBE2"), ("grigio", "#C2BDB2"),
                                ("paglierino", "#E2CC95"), ("siena", "#C4895C")]):
        intonaco(n, c, 1620 + i)
    for i, (n, c) in enumerate([("avana", "#E3D4B6"), ("sabbia", "#D6BFA4"), ("salvia", "#C9D2C9")]):
        graffiato("graffiato_" + n, c, 1960 + i)
    intonaco_scrostato()
    bugnato_liscio()
    pietra_grigia()
    klinker()
    mattoni_rossi()
    travertino()
    fasce_ocra()
    piastrelle_facciata()
    cemento_facciata()
    mattoni_forati()
    terrazza_cotto()
    terrazza_guaina()
    solaio()
    porte()
    print("textures written to " + OUT)
