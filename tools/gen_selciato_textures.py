#!/usr/bin/env python3
"""
Draws the pavings of Trapani (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-7 and TF-11, table of materials 11-15), 16x16
pixel by pixel and always the same way (fixed seeds), in place of the polished andesite in squares of a metre, the
uniform grey concrete of the asphalt and the smooth stone of the pavements.

    python tools/gen_selciato_textures.py

Writes src/features/world/main/resources/assets/trapani_mafia/textures/block/materiali/<name>.png:
  lastre_grigie      the big grey slabs of the Corso, Via Torrearsa and the squares, laid in staggered rows (OSM paving_stones)
  basole             the square setts of Via Garibaldi and the vicoli (OSM sett)
  basole_diagonale   the same setts laid on the diagonal, as in Via Botteghelle
  ciottoli           the cobbles of the stepped lanes
  riquadri_erice     the paving of Erice: squares of light stone framed by bands of dark cobbles
  asfalto            the asphalt of the new city, dark grey with its grain
  marciapiede        the light slabs of the pavements of the new city
  cordolo            the kerb of grey granite along the carriageways
"""
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "world", "main", "resources", "assets", "trapani_mafia", "textures", "block", "materiali")


def hexc(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def shade(c, f):
    return (max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))), 255)


def save(img, name):
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + ".png"))


def stones(seed, base, joint, cell_of, speckle=0.05, wear=0.06):
    """A paving of stones: cell_of(x, y) gives the stone a pixel belongs to, or None on a joint. Each stone has its own
    tone; pixels have a grain; the joints are darker."""
    rng = random.Random(seed)
    tones = {}
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            cell = cell_of(x, y)
            if cell is None:
                img.putpixel((x, y), shade(joint, 1 + rng.uniform(-0.04, 0.04)))
                continue
            if cell not in tones:
                tones[cell] = 1 + rng.uniform(-wear, wear)
            f = tones[cell] * (1 + rng.uniform(-speckle, speckle))
            img.putpixel((x, y), shade(base, f))
    return img


def lastre_grigie():
    """Slabs of 8 x 8 pixels (half a metre), every other row shifted by half a slab."""
    def cell(x, y):
        row = y // 8
        sx = (x + (4 if row % 2 else 0)) % 16
        if y % 8 == 7 or sx % 8 == 7:
            return None
        return (row, sx // 8)
    save(stones(1101, hexc("#A09E98"), hexc("#7F7D78"), cell, speckle=0.04, wear=0.05), "lastre_grigie")


def basole():
    """Square setts of 4 x 4 pixels (a quarter of a metre)."""
    def cell(x, y):
        if x % 4 == 3 or y % 4 == 3:
            return None
        return (x // 4, y // 4)
    save(stones(1102, hexc("#8E8B84"), hexc("#6A6863"), cell, speckle=0.06, wear=0.08), "basole")


def basole_diagonale():
    """The same setts laid on the diagonal: diamonds eight pixels across, the joints at 45 degrees, tiling across the
    edges."""
    def cell(x, y):
        a, b = (x + y) % 16, (x - y) % 16
        if a % 8 == 0 or b % 8 == 0:
            return None
        return (a // 8, b // 8)
    save(stones(1103, hexc("#8E8B84"), hexc("#6A6863"), cell, speckle=0.06, wear=0.09), "basole_diagonale")


def ciottoli():
    """Rounded cobbles four or five pixels long and three high, in staggered rows, in a lighter mortar."""
    rng = random.Random(1104)
    mortar = hexc("#A39D91")
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade(mortar, 1 + rng.uniform(-0.04, 0.04)))
    for row in range(4):
        y0 = row * 4
        x = 0 if row % 2 == 0 else 3
        start = x
        while x < start + 16:
            w = rng.choice([5, 6])
            if x + w > start + 16:
                w = start + 16 - x
            if w < 4:
                break
            tone = rng.choice([hexc("#6E6A64"), hexc("#7A756D"), hexc("#625E58"), hexc("#847E74"), hexc("#5A5650")])
            for dy in range(3):
                for dx in range(w - 1):
                    if dy != 1 and (dx == 0 or dx == w - 2):
                        continue  # the rounded corners of the stone
                    light = 1.12 if dy == 0 else 0.88 if dy == 2 else 1.0
                    img.putpixel(((x + dx) % 16, (y0 + dy) % 16), shade(tone, light * (1 + rng.uniform(-0.04, 0.04))))
            x += w
    save(img, "ciottoli")


def riquadri_erice():
    """A square of light stone, 12 pixels a side, framed by a band of dark cobbles two pixels wide."""
    rng = random.Random(1105)
    stone, cobble = hexc("#C9C3B6"), hexc("#6E6A64")
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            band = x < 2 or y < 2
            if band:
                f = 1 + rng.uniform(-0.12, 0.12)
                img.putpixel((x, y), shade(cobble, f))
            else:
                f = 1 + rng.uniform(-0.04, 0.04)
                if (x == 2 or y == 2) and rng.random() < 0.5:
                    f *= 0.9  # the edge of the slab, a little worn
                img.putpixel((x, y), shade(stone, f))
    save(img, "riquadri_erice")


def asfalto():
    """Dark grey with its grain of gravel, hardly lighter or darker: from the height of the eyes it is one colour."""
    rng = random.Random(1106)
    base = hexc("#55585B")
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            r = rng.random()
            f = 1.11 if r < 0.05 else 0.88 if r < 0.12 else 1 + rng.uniform(-0.04, 0.04)
            img.putpixel((x, y), shade(base, f))
    save(img, "asfalto")


def marciapiede():
    """Light slabs of the pavements, 8 x 8 pixels in straight rows."""
    def cell(x, y):
        if x % 8 == 7 or y % 8 == 7:
            return None
        return (x // 8, y // 8)
    save(stones(1107, hexc("#B8B3A8"), hexc("#9A978F"), cell, speckle=0.035, wear=0.04), "marciapiede")


def cordolo():
    """The kerb of the pavements: long stones of grey granite, one a block, speckled, the joint at the ends."""
    rng = random.Random(1108)
    base = hexc("#9A978F")
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            r = rng.random()
            f = 1.16 if r < 0.07 else 0.82 if r < 0.15 else 1 + rng.uniform(-0.04, 0.04)
            if x == 0:
                f *= 0.8  # the joint between two kerb stones
            img.putpixel((x, y), shade(base, f))
    save(img, "cordolo")


if __name__ == "__main__":
    cordolo()
    for draw in (lastre_grigie, basole, basole_diagonale, ciottoli, riquadri_erice, asfalto, marciapiede):
        draw()
    print("pavings written to", OUT)
