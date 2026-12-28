#!/usr/bin/env python3
"""
Draws the materials four metres wide (phase 32-bis [NC2-15]): 64x64, sixteen pixels to a block, so that along a wall or a street the drawing comes back every four blocks and not at every one. Each is
the material of always (tools/gen_materiali_textures.py) with what only shows from afar: the soft stains of the rain, a tone that changes from a slab to the next, a piece mended, one long crack.
Stains are wide and faint, never specks. They close on themselves on all four sides, and their mean colour is that of the small ones, for the pieces that go on wearing those. What an eye would
know again (a crack, a run of rain, a mended place) is only in <name>_b, that has the same edges: one square in five takes it.

    python tools/gen_materiali_larghi.py

Writes src/features/world/main/resources/assets/trapani_mafia/textures/block/larghi/<name>.png. The game picks the sixteenth by the place of the block (world/client/Larghi).
"""
import math
import os
import random

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEXTURES = os.path.join(ROOT, "src", "features", "world", "main", "resources", "assets", "trapani_mafia", "textures", "block")
SMALL, OUT = os.path.join(TEXTURES, "materiali"), os.path.join(TEXTURES, "larghi")
N = 64


def small(name):
    """A material of one block, as floats."""
    return np.asarray(Image.open(os.path.join(SMALL, name + ".png")).convert("RGB"), np.float64)


def tiled(name):
    return np.tile(small(name), (4, 4, 1))


def mean(name):
    """The colour a wall has from afar: the squares it takes by chance, each as often as it comes."""
    all_, weights = [], []
    for ending, w in (("", 8), ("_b", 3), ("_c", 1)):
        if os.path.exists(os.path.join(SMALL, name + ending + ".png")):
            all_.append(small(name + ending).mean((0, 1)))
            weights.append(w)
    return np.average(all_, 0, weights)


def soft(rng, cells, stretch=1.0):
    """Smooth noise from -1 to 1 that closes on itself: a value on every knot of a net of cells x cells, and a curve between them. stretch > 1 draws it out downwards, as water runs."""
    down = max(1, round(cells / stretch))
    net = rng.uniform(-1, 1, (down, cells))
    y, x = np.meshgrid(np.arange(N) / N * down, np.arange(N) / N * cells, indexing="ij")
    iy, ix = np.floor(y).astype(int), np.floor(x).astype(int)
    fy, fx = y - iy, x - ix
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    a, b = net[iy % down, ix % cells], net[iy % down, (ix + 1) % cells]
    c, d = net[(iy + 1) % down, ix % cells], net[(iy + 1) % down, (ix + 1) % cells]
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy


def clouds(rng, stretch=1.0):
    n = soft(rng, 3, stretch) * 0.6 + soft(rng, 5, stretch) * 0.3 + soft(rng, 9, stretch) * 0.1
    return n / np.abs(n).max()


def save(img, name, colour=None):
    """Writes it, brought to a mean colour."""
    img = np.asarray(img, np.float64)
    if colour is not None:
        img = img * (np.asarray(colour) / img.mean((0, 1)))
    os.makedirs(OUT, exist_ok=True)
    Image.fromarray(np.clip(np.round(img), 0, 255).astype(np.uint8), "RGB").convert("RGBA").save(os.path.join(OUT, name + ".png"), optimize=True)


def crack(img, rng, x, y, long_, dark, wander=0.35):
    """A hairline that goes down, a pixel at a time, round the edge if it has to."""
    fx = float(x)
    for k in range(long_):
        img[(y + k) % N, int(round(fx)) % N] *= dark
        fx += rng.choice([-1, 0, 1], p=[wander * 0.5, 1 - wander, wander * 0.5])


def intonaco(name, seed):
    """A light plaster: wide pale and dark clouds; and in the other square two faint runs of rain and a crack."""
    rng = np.random.default_rng(seed)
    base = mean(name)
    f = 1 + 0.030 * clouds(rng) + 0.016 * clouds(rng, 3.0) + rng.uniform(-0.010, 0.010, (N, N))
    save(base * f[..., None], name, base)
    x = np.arange(N)
    for at in (rng.uniform(12, 24), rng.uniform(38, 52)):  # where the water has run from a sill
        wide, long_ = rng.uniform(3, 5.5), int(rng.integers(26, 44))
        across = np.clip(1 - np.abs(x - at) / wide, 0, 1) ** 1.5
        for k in range(long_):
            f[8 + k] -= 0.036 * across * math.sin(math.pi * (k + 1) / (long_ + 1))
    img = base * f[..., None]
    crack(img, rng, rng.integers(16, 48), rng.integers(8, 30), int(rng.integers(14, 24)), 0.92)
    save(img, name + "_b", base)


def scrostato():
    """Ochre plaster that has let go here and there, the courses of tufa under it: four squares, with the holes in other places; those over the edges are the same in all."""
    base = mean("intonaco_ocra")
    under = large_tufo(1694) * 0.93
    plain = np.random.default_rng(1693)
    plaster = base * (1 + 0.035 * clouds(plain) + plain.uniform(-0.012, 0.012, (N, N)))[..., None]
    y, x = np.meshgrid(np.arange(N), np.arange(N), indexing="ij")

    def round_(cx, cy, r):
        return 1 - np.hypot((x - cx + N / 2) % N - N / 2, ((y - cy + N / 2) % N - N / 2) * 1.25) / r

    wave = clouds(plain) + 0.35 * soft(plain, 13)
    shared = np.maximum(round_(1, 33, 8), np.maximum(round_(44, 63, 9), round_(15, 1, 5))) + 0.42 * wave > 0
    for ending, seed, holes in (("", 1695, ((26, 40, 13), (46, 20, 9))), ("_b", 1696, ((35, 32, 18),)), ("_c", 1697, ((20, 20, 8), (46, 42, 7))), ("_d", 1698, ((24, 47, 7),))):
        rng = np.random.default_rng(seed)
        n = clouds(rng) + 0.35 * soft(rng, 13)
        gone = np.full((N, N), -9.0)
        for cx, cy, r in holes:
            gone = np.maximum(gone, round_(cx, cy, r))
        hole = shared | (gone + 0.42 * n > 0) & (np.minimum(np.minimum(x, y), np.minimum(N - 1 - x, N - 1 - y)) > 1)
        img = np.where(hole[..., None], under, plaster)
        edge = hole & ~np.roll(hole, 1, 0)  # its upper edge throws a shade, the lower one is in the light
        img[edge] *= 0.80
        light = ~hole & np.roll(hole, 1, 0)
        img[light] *= 1.06
        save(img, "intonaco_scrostato" + ending)


def graffiato(name, seed):
    """The scratched plaster of the blocks of flats, with the grey that comes down from the terraces."""
    rng = np.random.default_rng(seed)
    f = 1 + 0.028 * clouds(rng, 4.0) + 0.018 * clouds(rng)
    marks = rng.uniform(-0.016, 0.016, N)
    grain = np.zeros((N, N))
    for y in range(N):
        turn = rng.random(N) < 0.10
        marks[turn] = rng.uniform(-0.016, 0.016, int(turn.sum()))
        grain[y] = marks
    grain[-6:] = grain[-6:] * np.linspace(1, 0, 6)[:, None] + grain[:6][::-1] * np.linspace(0, 1, 6)[:, None]
    save(mean(name) * (f + grain)[..., None], name, mean(name))


def large_tufo(seed):
    """Courses eight pixels high as in the small one, but every stone of its own length and its own honey; here and there one the salt has eaten."""
    rng = np.random.default_rng(seed)
    base, joint = np.array([207, 178, 124.0]), np.array([226, 210, 168.0])
    img = np.zeros((N, N, 3))
    grain = 0.025 * soft(rng, 16) + rng.uniform(-0.018, 0.018, (N, N))
    for row in range(8):
        x, first = 0, int(rng.integers(0, 16))
        while x < N:
            wide = int(rng.choice([13, 16, 16, 19]))
            if N - x - wide < 11:
                wide = N - x
            tone, eaten = 1 + rng.uniform(-0.085, 0.075), rng.random() < 0.13
            for k in range(wide):
                px = (first + x + k) % N
                for dy in range(8):
                    y = row * 8 + dy
                    if dy == 7 or k == wide - 1:
                        img[y, px] = joint * (1 + rng.uniform(-0.03, 0.03)) * (0.97 if dy < 7 else 1)
                    else:
                        f = tone + grain[y, px]
                        if eaten and 1 <= dy <= 5 and 1 <= k <= wide - 3:
                            f -= 0.09 + 3.0 * abs(grain[y, px])
                        if dy == 6:
                            f *= 0.94
                        img[y, px] = base * f
            x += wide
    return img


def tufo():
    img = large_tufo(1611) * (1 + 0.035 * clouds(np.random.default_rng(1613)))[..., None]
    save(img, "tufo", mean("tufo"))


def asfalto():
    """Asphalt: the grain of always held back and wide worn places; in the other square a trench that has been closed, with its seam of tar."""
    rng = np.random.default_rng(701)
    base = mean("asfalto")
    f = 1 + 0.060 * clouds(rng) + 0.035 * soft(rng, 24) + rng.uniform(-0.035, 0.035, (N, N))
    save(base * f[..., None], "asfalto", base)
    img = base * f[..., None]
    x0, y0, x1, y1 = 9, 18, 55, 39
    img[y0:y1, x0:x1] *= 0.92
    img[y0, x0:x1] *= 0.80
    img[y1 - 1, x0:x1] *= 0.80
    img[y0:y1, x0] *= 0.80
    img[y0:y1, x1 - 1] *= 0.80
    save(img, "asfalto_b", base)


def modulated(name, seed, amount, unit=None, spread=0.0, mended=0, joint=None):
    """The small drawing four by four, with clouds over it and a tone of its own for each of its pieces ({@code unit}: where the piece of a pixel is, as a pair of whole numbers)."""
    rng = np.random.default_rng(seed)
    img = tiled(name)
    f = 1 + amount * clouds(rng)
    if unit is not None:
        tones, new = {}, set()
        ids = {}
        for y in range(N):
            for x in range(N):
                ids.setdefault(unit(x, y), []).append((y, x))
        keys = sorted(ids)
        for k in keys:
            tones[k] = rng.uniform(-spread, spread)
        for k in rng.choice(len(keys), mended, replace=False) if mended else ():
            tones[keys[int(k)]] = spread * 1.9
        dark = img.sum(2) < (joint if joint is not None else -1)
        for k, where in ids.items():
            for y, x in where:
                if not dark[y, x]:
                    f[y, x] += tones[k]
    save(img * f[..., None], name, small(name).mean((0, 1)))


def diagonal(x, y):
    """The piece of a paving of squares set askew: eight pixels from a point to the next."""
    a, b = (x + y) % N, (x - y) % N
    return a // 8, b // 8


def battuto():
    """The concrete of a yard: one cast four metres wide, its joints, the wide stains of the water, one long crack."""
    rng = np.random.default_rng(909)
    base = mean("battuto")
    f = 1 + 0.055 * clouds(rng) + 0.025 * soft(rng, 7) + rng.uniform(-0.014, 0.014, (N, N))
    img = base * f[..., None]
    img[0] *= 0.80
    img[:, 0] *= 0.80
    img[1] *= 1.03
    img[:, 1] *= 1.03
    save(img, "battuto", base)
    crack(img, rng, 40, 9, 39, 0.86, 0.6)
    save(img, "battuto_b", base)


def cemento():
    """The concrete of the plinths: the marks of the boards every block, streaks from the damp."""
    rng = np.random.default_rng(515)
    f = 1 + 0.030 * clouds(rng) + 0.034 * clouds(rng, 4.0)
    save(tiled("cemento_facciata") * f[..., None], "cemento_facciata", mean("cemento_facciata"))


def slabs(name, seed, joint, rows, lengths, spread, eaten=0.0):
    """Slabs in courses, each as long as it came from the quarry: the stone and the joint are those of the small one."""
    rng = np.random.default_rng(seed)
    src = small(name)
    lum = src.sum(2)
    stone, line = src[lum >= joint].mean(0), src[lum < joint].mean(0)
    grain = 0.030 * soft(rng, 14) + 0.030 * clouds(rng)
    img = np.zeros((N, N, 3))
    high = N // rows
    for row in range(rows):
        x, first = 0, int(rng.integers(0, 16))
        while x < N:
            wide = int(rng.choice(lengths))
            if N - x - wide < min(lengths):
                wide = N - x
            tone = 1 + rng.uniform(-spread, spread)
            worn = rng.random() < eaten
            for k in range(wide):
                px = (first + x + k) % N
                for dy in range(high):
                    y = row * high + dy
                    if dy == high - 1 or k == wide - 1:
                        img[y, px] = line * (1 + rng.uniform(-0.03, 0.03))
                    else:
                        f = tone + grain[y, px] + rng.uniform(-0.012, 0.012)
                        if dy == 0:
                            f += 0.03
                        if worn and (k in (0, 1) or k == wide - 2):
                            f -= 0.06
                        img[y, px] = stone * f
            x += wide
    save(img, name, src.mean((0, 1)))


def main():
    for k, name in enumerate(("bianco", "crema", "grigio", "ocra", "paglierino", "rosa", "siena")):
        intonaco("intonaco_" + name, 3200 + 7 * k)
    for k, name in enumerate(("avana", "sabbia", "salvia")):
        graffiato("graffiato_" + name, 3300 + k)
    scrostato()
    tufo()
    asfalto()
    battuto()
    cemento()
    slabs("lastre_grigie", 3401, 400, 8, [8, 10, 12, 15], 0.075, 0.2)
    slabs("lastre_banchina", 3402, 470, 8, [13, 16, 20], 0.05, 0.25)
    modulated("marciapiede", 3403, 0.030, lambda x, y: ((x + 1) // 8 % 8, (y + 1) // 8 % 8), 0.045, 3, 470)
    modulated("marciapiede_rosso", 3404, 0.035, lambda x, y: (x // 8, y // 8), 0.05, 2)
    modulated("basole", 3405, 0.060, lambda x, y: (x // 4, y // 4), 0.075)
    modulated("basole_diagonale", 3406, 0.060, diagonal, 0.065)
    modulated("autobloccanti", 3407, 0.060)
    modulated("ciottoli", 3408, 0.070, lambda x, y: ((x + (y // 4) % 2 * 2) // 4 % 16, y // 4), 0.07)
    print("%d materiali larghi quattro metri" % len(os.listdir(OUT)))


if __name__ == "__main__":
    main()
