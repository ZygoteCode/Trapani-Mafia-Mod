#!/usr/bin/env python3
"""
Textures of the beaches (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 4.7): the umbrellas and the sunbeds of the lidi, the huts, the
lifeguard's chair and the red rowing boat of the rescue, towels, a sand castle. Drawn here, deterministic, for the models of
tools/gen_spiaggia.py. No brands.

    python tools/gen_spiaggia_textures.py
"""
import math

import gen_botteghe_textures as shops
from gen_arredi_textures import hexc, shade
from gen_interni_textures import Sheet
from gen_mercato_textures import WIDE
from gen_strada_textures import put, vector

CLOTH = {"blu": ("#2C5E9E", "#F1EDE2"), "giallo": ("#EDB92E", "#F1EDE2"), "verde": ("#2F7A57", "#F1EDE2"), "rosso": ("#B93A34", "#F1EDE2"), "arancio": ("#E0782E", "#F3E3B4")}
HUTS = {"azzurra": ("#5E9CC4", "#F2EFE6"), "gialla": ("#E6BC4C", "#F2EFE6"), "verde": ("#6BA587", "#F2EFE6")}
TOWELS = ("righe", "onde", "sole", "pesci")


def letters(a, text, x, y, colour):
    """A word in the small letters of the signs; its end."""
    for ch in text:
        glyph = WIDE.get(ch) or ["".join(shops.FONT[ch][3 * r:3 * r + 3]) for r in range(5)]
        for dy, row in enumerate(glyph):
            for dx, c in enumerate(row):
                if c == "x":
                    a.px(x + dx, y + dy, hexc(colour))
        x += len(glyph[0]) + 1
    return x


def cloth(name):
    """
    64x48: (0,0)-(32,17) a gore of the umbrella, a triangle of two colours, nothing beside it; (0,17)-(32,20) its valance; (32,0)-(48,32) the
    canvas rolled round the pole; (48,0)-(64,32) the canvas of a sunbed, striped; (0,24)-(32,48) the canvas of a deck chair, wide stripes;
    (32,32)-(64,48) plain
    """
    a = Sheet(64, 48, 5100 + sum(map(ord, name)))
    one, two = (hexc(c) for c in CLOTH[name])
    for y in range(17):
        half = 16 * (y + 1) / 17.0
        for x in range(32):
            if abs(x - 15.5) < half + 0.7:  # a hair wider than its side: no light between one gore and the next
                a.px(x, y, shade(one if x < 16 else two, 1.06 - 0.012 * y + a.rng.uniform(-0.02, 0.02)))
    for x in range(32):
        for y in range(3):
            if y < 2 or x % 4 in (1, 2):
                a.px(x, 17 + y, shade(one if x < 16 else two, 0.92 + a.rng.uniform(-0.02, 0.02)))
    for y in range(32):
        for x in range(16):
            stripe = (x + y // 3) // 3 % 2
            a.px(32 + x, y, shade(one if stripe else two, 1.08 - 0.02 * abs(x - 7.5) + a.rng.uniform(-0.02, 0.02)))
    for y in range(32):
        for x in range(16):
            edge = x in (0, 15)
            a.px(48 + x, y, shade(two if edge or 6 <= x <= 9 else one, (0.97 if y % 2 else 1.03) + a.rng.uniform(-0.015, 0.015)))
    for y in range(24):
        for x in range(32):
            a.px(x, 24 + y, shade(one if x // 4 % 2 == 0 else two, 1.04 - 0.004 * y + a.rng.uniform(-0.02, 0.02)))
    a.flat(32, 32, 64, 48, one, 0.02)
    a.save("telo_lido_" + name)


def lido():
    """
    128x64, squares of 16 in the first row: white paint, silvered boards, red paint, white rope, blue paint, varnished wood, sand, steel
      (0,16)-(64,24) SALVATAGGIO in white on red   (64,16)-(128,24) the same in red on white   (0,24)-(32,48) the side of the rowing boat
      (32,24)-(48,40) the red flag   (48,24)-(64,40) the white flag   (64,24)-(80,40) a lifebelt   (80,24)-(96,40) grey boards of the walkway
      (96,24)-(112,40) a castle wall of sand with its battlements   (112,24)-(128,40) a red bucket   (32,40)-(48,56) the green flag   (48,40)-(64,56) the yellow one
    """
    a = Sheet(128, 64, 5200)
    for k, c in enumerate(("#F1EEE6", "#A3998A", "#B4281F", "#E9E2CC", "#3F7FB0", "#B5834E", "#E3D3A0", "#B4BABE")):
        if k in (1, 5):
            a.wood(16 * k, 0, 16 * k + 16, 16, c, "x")
        else:
            a.flat(16 * k, 0, 16 * k + 16, 16, c, 0.05 if k == 6 else 0.02)
    a.flat(0, 16, 64, 24, "#B4281F", 0.02)
    letters(a, "SALVATAGGIO", 8, 17, "#F4F1E8")
    a.flat(64, 16, 128, 24, "#F1EEE6", 0.015)
    letters(a, "SALVATAGGIO", 72, 17, "#B4281F")
    for y in range(24):
        for x in range(32):
            c = hexc("#F1EEE6") if y in (4, 5) else hexc("#B4281F")
            a.px(x, 24 + y, shade(c, 1.1 - 0.012 * y + a.rng.uniform(-0.02, 0.02)))
    for k, c in enumerate(("#C4281F", "#F3F1EA")):
        for y in range(16):
            for x in range(16):
                a.px(32 + 16 * k + x, 24 + y, shade(hexc(c), 1 + 0.09 * math.sin(x * 0.9 + y * 0.25) + a.rng.uniform(-0.015, 0.015)))

    def belt(p):
        p.disc(8, 8, 7.8, "#D8432F")
        for k in range(4):
            t = math.radians(45 + 90 * k)
            p.line([(8 + 4.2 * math.cos(t), 8 + 4.2 * math.sin(t)), (8 + 7 * math.cos(t), 8 + 7 * math.sin(t))], "#F4F1E8", 2.8)
    ring = vector(16, 16, belt)
    for y in range(16):
        for x in range(16):
            if math.hypot(x - 7.5, y - 7.5) < 3.6:
                ring.putpixel((x, y), (0, 0, 0, 0))
    put(a, ring, 64, 24)
    for y in range(16):
        for x in range(16):
            gap = y % 4 == 3
            a.px(80 + x, 24 + y, hexc("#6E675B") if gap else shade(hexc("#B0A794"), 1 + 0.05 * math.sin(x * 0.7 + y) + a.rng.uniform(-0.05, 0.05)))
    for y in range(16):
        for x in range(16):
            if y >= 4 or x // 2 % 2 == 0:
                hole = 8 <= y <= 11 and x % 6 in (2, 3)
                a.px(96 + x, 24 + y, hexc("#A08A55") if hole else shade(hexc("#D9C48C"), 1.05 - 0.015 * y + a.rng.uniform(-0.05, 0.05)))
    for y in range(16):
        for x in range(16):
            a.px(112 + x, 24 + y, shade(hexc("#F1EEE6") if 5 <= y <= 7 else hexc("#C9362B"), 1.12 - 0.02 * abs(x - 5) + a.rng.uniform(-0.02, 0.02)))
    for k, c in enumerate(("#2F8F4E", "#F0C52E")):  # the green flag and the yellow one (phase 32 [AD-21]), below the others
        for y in range(16):
            for x in range(16):
                a.px(32 + 16 * k + x, 40 + y, shade(hexc(c), 1 + 0.09 * math.sin(x * 0.9 + y * 0.25) + a.rng.uniform(-0.015, 0.015)))
    a.save("lido")


def cabina(name):
    """48x48: (0,0)-(16,42) the front with its louvred door and its number; (16,0)-(32,42) a side, striped; (32,0)-(48,16) the roof"""
    a = Sheet(48, 48, 5300 + sum(map(ord, name)))
    one, two = (hexc(c) for c in HUTS[name])
    for y in range(48):
        for x in range(32):
            stripe = x // 2 % 2
            a.px(x, y, shade(one if stripe else two, 1 + a.rng.uniform(-0.02, 0.02) - (0.12 if x % 2 == 0 and stripe else 0)))
    for y in range(8, 41):
        for x in range(3, 13):
            edge = x in (3, 12) or y in (8, 40)
            c = shade(one, 0.72) if edge else shade(two, 0.86 if y % 3 == 0 and 11 < y < 28 else 1.0)
            a.px(x, y, c)
    a.px(11, 25, hexc("#B8943E"))
    a.px(11, 26, hexc("#8C6B2A"))
    for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1), (0, 2), (1, 2), (0, 3), (1, 3)):  # the plate of the number
        a.px(7 + dx, 4 + dy, shade(one, 0.6))
    a.flat(32, 0, 48, 16, shade(one, 0.8), 0.03)
    for y in range(0, 16, 4):
        for x in range(32, 48):
            a.px(x, y, shade(one, 0.62))
    a.save("cabina_" + name)


def telo(name):
    """32x48, the towel seen from above, its fringe at the two ends; and under it a strip for its edge"""
    a = Sheet(32, 48, 5400 + sum(map(ord, name)))
    colours = {"righe": ("#D9453A", "#F2EDDD"), "onde": ("#2E86A8", "#D9EEF0"), "sole": ("#F0B63A", "#E46A2E"), "pesci": ("#3A6FB0", "#F2EDDD")}[name]
    one, two = hexc(colours[0]), hexc(colours[1])
    for y in range(44):
        for x in range(32):
            if y in (0, 43):
                if x % 2:
                    a.px(x, y, two)
                continue
            if name == "righe":
                c = one if y // 5 % 2 == 0 else two
            elif name == "onde":
                c = one if (y + round(1.6 * math.sin(x * 0.6))) // 4 % 2 == 0 else two
            elif name == "sole":
                d, t = math.hypot(x - 15.5, y - 21.5), math.atan2(y - 21.5, x - 15.5)
                c = two if d < 6.5 or d < 13 and math.cos(t * 10) > 0.35 else one
            else:
                u, v = x % 11 - 5, y % 9 - 4
                c = two if (u / 3.4) ** 2 + (v / 1.9) ** 2 < 1 or u in (3, 4) and abs(v) <= u - 2 else one
            a.px(x, y, shade(c, 1 + a.rng.uniform(-0.035, 0.035)))
    a.flat(0, 44, 32, 48, one, 0.03)
    a.save("telo_mare_" + name)


if __name__ == "__main__":
    for name in CLOTH:
        cloth(name)
    lido()
    for name in HUTS:
        cabina(name)
    for name in TOWELS:
        telo(name)
    print("textures of the beaches:", len(CLOTH) + 1 + len(HUTS) + len(TOWELS))
