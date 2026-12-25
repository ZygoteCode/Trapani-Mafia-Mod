#!/usr/bin/env python3
"""
What the land asks for and gives (phase 25, what was left of it): the cupboard for the tools of a garden, the wheelbarrow, the shop of the farmers' consortium, and what the later parts of the phase
stand on. Drawn here box by box, taken through the Blockbench MCP as every piece.

    python tools/gen_terra.py                    draws the textures and writes the drafts (.../block/terra)
    python tools/blockbench_mcp.py porta terra   takes them through the MCP: project, checks, exports
"""
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, SIDES, middle
from gen_rifatti import shade, smooth
from PIL import Image, ImageDraw

T = "terra_attrezzi"
C = "consorzio_agrario"
G, L = "frutteto", "frutteto_foglie"
V, S = "cantina_podere", "dispensa_casa"
draft.SIZES.update({T: 64, C: 64, G: 64, L: 64, V: 64, S: 64})
# the leaves of each: their greens, how thick, how large; what hangs among them
CHIOME = {
    "mandorlo": (("#7FA05A", "#8DB066", "#6E9150"), 0.74, 1), "fico": (("#4E7E3A", "#5C8C45", "#447033"), 0.8, 2), "limone": (("#3F7030", "#4C8038", "#356028"), 0.82, 1),
    "arancio": (("#2F5E26", "#386C2C", "#295220"), 0.84, 1), "melograno": (("#4C8238", "#5B9245", "#3F7030"), 0.76, 1), "nespolo": (("#3E6A36", "#4B7A41", "#335C2D"), 0.82, 2),
    "gelso": (("#5E9A3E", "#6CAB48", "#528A36"), 0.82, 2), "cappero": (("#5C8A4A", "#6E9C58", "#4C763C"), 0.72, 2), "origano": (("#6A8A4E", "#7C9A5C", "#8A7A9A"), 0.6, 1), "finocchietto": (("#7CA24A", "#96B85C", "#D9C93A"), 0.44, 1),
}


def lettering(s, x0, y0, w, h, draw):
    """A sign drawn eight times as large, made small on the sheet."""
    big = Image.new("RGB", (w * 8, h * 8))
    draw(ImageDraw.Draw(big), w * 8, h * 8)
    small = big.resize((w, h), Image.LANCZOS)
    for y in range(h):
        for x in range(w):
            s.px(x0 + x, y0 + y, small.getpixel((x, y)))


def textures():
    rng = random.Random(2560)
    s = Sheet(64, 64, 9100)
    for y in range(16):
        for x in range(16):
            s.px(x, y, shade(hexc("#8F6E4A"), (0.74 if x % 4 == 3 else 1.04) * (0.92 + rng.random() * 0.14)))  # old boards
            rust = (x * 5 + y * 3) % 17 < 3 and y > 6
            s.px(16 + x, y, shade(hexc("#A8663E" if rust else "#A9B0B4"), (1.14, 1.0, 0.82, 0.96)[x % 4] * (0.95 + rng.random() * 0.08)))  # corrugated iron
    smooth(s, 32, 0, 40, 8, "#B4BCC2", 1.14, 0.8)   # steel
    smooth(s, 40, 0, 48, 8, "#4A4F55", 1.12, 0.8)   # dark iron
    smooth(s, 48, 0, 56, 8, "#3E7A4C", 1.12, 0.82)  # green paint
    smooth(s, 56, 0, 64, 8, "#B8402E", 1.12, 0.82)  # red paint
    smooth(s, 32, 8, 40, 16, "#26282C", 1.2, 0.8)   # rubber
    smooth(s, 40, 8, 48, 16, "#D9A93A", 1.12, 0.82)  # brass
    for y in range(8):
        for x in range(16):
            s.px(48 + x, 8 + y, shade(hexc("#C2A06A" if (x + y) % 2 else "#A98550"), 0.94 + rng.random() * 0.12))  # jute
    for y in range(16):
        for x in range(16):
            s.px(x, 16 + y, shade(hexc(rng.choice(("#6A4630", "#7A5238", "#5A3A28"))), 0.92 + rng.random() * 0.16))  # good earth
            s.px(16 + x, 16 + y, shade(hexc("#C79C66"), (0.9 if x % 5 == 4 else 1.02) * (0.95 + rng.random() * 0.1)))  # the wood of a handle
    seeds = ("#D8362B", "#5A2A6E", "#3F7A34", "#E9B93A", "#8CC152", "#E07A2E", "#F0EBDC", "#6FA05A")
    for y in range(16):  # the packets of seeds on their shelf
        for x in range(32):
            k, i, j = x // 4 + (y // 8) * 3, x % 4, y % 8
            paper = "#F4EFE0" if j < 2 else seeds[k % len(seeds)] if j < 5 else "#E6DCC2"
            s.px(32 + x, 16 + y, shade(hexc("#6B4C33" if j == 7 or i == 3 else paper), 1.0 + (0.08 if i == 0 else 0)))
    for y in range(16):  # a shelf of seedlings in their pots
        for x in range(32):
            i, j = x % 8, y
            pot, tuft = 9 <= j <= 13 and 1 <= i <= 6 - (j > 11), j < 10 and abs(i - 3.5) < 1 + j * 0.34 and rng.random() < 0.86
            s.px(x, 32 + y, shade(hexc("#4E8A3C"), 0.8 + rng.random() * 0.42) if tuft else shade(hexc("#B5653C"), 1.1 - 0.05 * j / 2) if pot else hexc("#6B4C33") if j >= 14 else hexc("#4A5A50"))
    for y in range(16):  # tools on their nails, seen from the counter
        for x in range(32):
            k, i = x // 8, x % 8
            handle, iron = i == 3 and y > 3, 1 <= i <= 5 and y in ((1, 2), (1, 2, 3), (2, 3), (1, 2))[k] and (k != 2 or i % 2 or y == 2)
            s.px(32 + x, 32 + y, hexc("#C9D0D4") if iron else hexc("#D2A66C") if handle else shade(hexc("#7C5A3C"), 0.86 if y % 4 == 3 else 1.0))
    for y in range(16):  # an awning, white and green
        for x in range(64):
            s.px(x, 48 + y, shade(hexc("#F2EEE2" if x // 4 % 2 else "#4C8A54"), 1.06 - 0.012 * y))
    s.save(T)

    s = Sheet(64, 64, 9101)
    smooth(s, 0, 0, 32, 32, "#E9D9B4", 1.03, 0.9, stains=((0, 26, 32, 6, 0.93), (4, 3, 5, 14, 0.97)))  # plaster in the sun
    for y in range(16):
        for x in range(16):
            joint = y % 8 == 7 or (x + (y // 8) * 5) % 11 == 10
            s.px(32 + x, y, shade(hexc("#B3966A" if joint else "#D6BA88"), 0.92 + rng.random() * 0.14))  # calcarenite
            s.px(48 + x, y, shade(hexc("#C0633E"), (0.74 if y % 5 == 4 else 1.1 - 0.05 * (y % 5)) * (1.0 if (x + y // 5 * 3) % 6 else 0.8)))  # tiles
    for y in range(16):
        for x in range(32):
            s.px(32 + x, 16 + y, shade(hexc("#4F7F58"), (0.8 if x % 4 == 3 else 1.0) * (0.96 + rng.random() * 0.06)))  # green shutters
    for y in range(16):
        for x in range(64):
            s.px(x, 32 + y, shade(hexc("#8A6242"), (0.78 if y % 5 == 4 else 1.02) * (0.94 + rng.random() * 0.1)))  # the counter

    def sign(d, w, h):
        d.rectangle((0, 0, w, h), fill="#2F5E3C")
        d.rectangle((6, 6, w - 7, h - 7), outline="#E9D9A8", width=5)
        middle(d, (0, 4, w, h * 0.62), "CONSORZIO AGRARIO", BOLD, 44, "#F4EBCB")
        middle(d, (0, h * 0.56, w, h - 8), "Zappa e Cielu", HAND, 30, "#E3C766")
    lettering(s, 0, 48, 64, 16, sign)
    s.save(C)


WOOD, TIN, STEEL, IRON, GREEN, RED = R(T, 0, 0, 16, 16), R(T, 16, 0, 32, 16), R(T, 32, 0, 40, 8), R(T, 40, 0, 48, 8), R(T, 48, 0, 56, 8), R(T, 56, 0, 64, 8)
RUBBER, BRASS, JUTE, SOIL, HANDLE = R(T, 32, 8, 40, 16), R(T, 40, 8, 48, 16), R(T, 48, 8, 64, 16), R(T, 0, 16, 16, 32), R(T, 16, 16, 32, 32)


def tool(p, kind, x, y, z, lean=0.0):
    """A hoe, a spade, a rake hung by its iron or leant with its handle down: {@code x} the middle of the handle."""
    t = dict(turn=("z", lean, (x, y, z))) if lean else {}
    p.box(kind + "_manico", (x - 0.5, y, z - 0.5), (x + 0.5, y + 19, z + 0.5), HANDLE, SIDES + " up", **t)
    if kind.startswith("zappa"):
        p.box(kind + "_ferro", (x - 2.4, y + 18.2, z - 0.9), (x + 2.4, y + 19.6, z + 0.9), STEEL, ALL, **t)
        p.box(kind + "_lama", (x - 2.2, y + 15, z - 1.6), (x + 2.2, y + 18.6, z - 0.9), STEEL, ALL, **t)
    elif kind.startswith("vanga"):
        p.box(kind + "_pala", (x - 2.2, y + 15.4, z - 0.8), (x + 2.2, y + 21.8, z - 0.2), STEEL, ALL, **t)
        p.box(kind + "_impugnatura", (x - 1.6, y - 0.4, z - 0.6), (x + 1.6, y + 0.8, z + 0.6), HANDLE, ALL, **t)
    else:
        p.box(kind + "_traversa", (x - 3, y + 18.4, z - 0.6), (x + 3, y + 19.4, z + 0.4), IRON, ALL, **t)
        for k in range(5):
            p.box(kind + "_dente_%d" % k, (x - 2.9 + k * 1.3, y + 16.4, z - 1.2), (x - 2.3 + k * 1.3, y + 18.8, z - 0.6), IRON, SIDES + " down", **t)


def wheel(p, name, cx, cy, cz, r, wide, paint):
    """A wheel that rolls along z: four boxes make eight sides."""
    half = r * 0.414
    for k, (dy, dz, a) in enumerate(((r, half, 0), (half, r, 0), (r, half, 45), (half, r, 45))):
        w = wide / 2 - (0.02 if a else 0)
        p.box("%s_%d" % (name, k), (cx - w, cy - dy, cz - dz), (cx + w, cy + dy, cz + dz), paint, ALL, **(dict(turn=("x", a, (cx, cy, cz))) if a else {}))


def cupboard():
    """The cupboard of the tools of a garden: two blocks wide, one deep, its right half open."""
    p = Piece("capanno_orto", T, ao=False)
    p.box("fondo", (1, 0.6, 2), (31, 1.6, 15), WOOD, ALL)
    for k, x in enumerate((1.6, 15, 28.4)):
        p.box("piede_%d" % k, (x, 0, 3), (x + 2, 0.6, 14), IRON, SIDES)
    p.box("schiena", (1, 1.6, 14), (31, 27, 15), WOOD, "north south up")
    p.box("fianco_a", (1, 1.6, 2), (2, 27, 14), WOOD, SIDES), p.box("fianco_b", (30, 1.6, 2), (31, 27, 14), WOOD, SIDES), p.box("tramezzo", (14.6, 1.6, 2.4), (15.6, 26, 14), WOOD, SIDES)
    p.box("anta", (2, 1.8, 1.4), (14.8, 26, 2.2), WOOD, ALL)
    for k, y in enumerate((5, 20.4)):
        p.box("traversa_%d" % k, (2.4, y, 0.8), (14.4, y + 2, 1.4), WOOD, ALL)
        p.box("cerniera_%d" % k, (1.4, y + 0.3, 0.6), (4.6, y + 1.7, 1.5), IRON, ALL)
    p.box("diagonale", (0.4, 12.6, 0.7), (16.4, 14.2, 1.3), WOOD, ALL, turn=("z", 48, (8.4, 13.4, 1)))
    p.box("lucchetto", (12.8, 12.6, 0.4), (14.2, 14.4, 1.5), BRASS, ALL)
    p.box("mensola", (15.6, 20.6, 6), (30, 21.4, 14), WOOD, ALL)
    p.box("vaso_a", (17, 21.4, 8), (19.8, 24.4, 10.8), RED, SIDES + " up"), p.box("vaso_b", (20.6, 21.4, 9), (23, 23.8, 11.4), RED, SIDES + " up"), p.box("sacchetto", (24.4, 21.4, 8.4), (28.4, 25, 11.6), JUTE, SIDES + " up")
    for kind, x in (("zappa", 18.6), ("vanga", 23), ("rastrello", 27.2)):
        tool(p, kind, x, 1.8, 12.4 if kind != "vanga" else 12.8)
    p.box("annaffiatoio", (17, 1.6, 4), (22, 6.4, 8.6), GREEN, SIDES + " up"), p.box("beccuccio", (22, 4, 5.7), (26, 5, 6.7), GREEN, ALL, turn=("z", 28, (22, 4, 6.2)))
    p.box("manico_annaffiatoio", (18.6, 6.4, 5.8), (20.6, 8.2, 6.8), GREEN, ALL)
    p.box("tetto", (0, 27.2, 0.2), (32, 28.2, 16), TIN, ALL, turn=("x", -7, (16, 27.2, 15)))
    p.write()


def wheelbarrow():
    """A wheelbarrow at rest, good earth in it: two cells deep."""
    p = Piece("carriola_ferma", T, ao=False)
    p.box("vasca", (3, 5.4, -8), (13, 6.4, 8), GREEN, ALL)
    p.box("sponda_a", (2, 6, -8.6), (3, 11, 8.4), GREEN, ALL, turn=("z", 14, (3, 6, 0))), p.box("sponda_b", (13, 6, -8.6), (14, 11, 8.4), GREEN, ALL, turn=("z", -14, (13, 6, 0)))
    p.box("sponda_c", (2.6, 6, 8), (13.4, 11, 9), GREEN, ALL, turn=("x", 12, (8, 6, 8))), p.box("sponda_d", (2.6, 6, -9), (13.4, 10.6, -8), GREEN, ALL, turn=("x", -24, (8, 6, -8)))
    p.box("terra", (3, 6.4, -8), (13, 9.6, 8), SOIL, "up"), p.box("mucchio", (4.6, 9.6, -5), (11.4, 11.4, 5), SOIL, SIDES + " up", turn=("y", 12, (8, 9.6, 0)))
    for k, x in enumerate((3.4, 11.6)):
        p.box("stanga_%d" % k, (x, 4.4, -12), (x + 1, 5.4, 15.8), HANDLE, ALL, turn=("x", -5, (8, 4.4, -12)))
        p.box("impugnatura_%d" % k, (x - 0.2, 4.2, 12.6), (x + 1.2, 5.6, 16.6), RUBBER, ALL, turn=("x", -5, (8, 4.4, -12)))
        p.box("gamba_%d" % k, (x, 0, 5.6), (x + 1, 6, 6.8), IRON, SIDES)
        p.box("forcella_%d" % k, (x + (2 if k == 0 else -2), 2.6, -13.4), (x + (3 if k == 0 else -1), 5, -10), IRON, ALL)
    p.box("traversa_gambe", (4.4, 1.6, 5.9), (11.6, 2.4, 6.5), IRON, "north south up down")
    wheel(p, "ruota", 8, 3.2, -11.8, 3.2, 1.8, RUBBER)
    p.box("mozzo", (6, 2.5, -12.5), (10, 3.9, -11.1), IRON, ALL)
    p.write()


def shop():
    """The shop of the farmers' consortium: three blocks by two, its counter open on the street under the awning, seeds and tools on the wall, sacks of earth beside it."""
    p = Piece(C, C, T, ao=False)
    wall, stone, tiles, shutter, counter, sign = R(C, 0, 0, 32, 32), R(C, 32, 0, 48, 16), R(C, 48, 0, 64, 16), R(C, 32, 16, 64, 32), R(C, 0, 32, 64, 48), R(C, 0, 48, 64, 64)
    p.box("schiena", (1, 0, 29), (47, 38, 31), wall, "north south")
    p.box("fianco_a", (1, 0, 4), (3, 38, 29), wall, "east west north"), p.box("fianco_b", (45, 0, 4), (47, 38, 29), wall, "east west north")
    p.box("zoccolo_a", (0.6, 0, 3.6), (3.2, 7, 31.4), stone, SIDES + " up"), p.box("zoccolo_b", (44.8, 0, 3.6), (47.4, 7, 31.4), stone, SIDES + " up"), p.box("zoccolo_c", (3.2, 0, 30.6), (44.8, 7, 31.4), stone, "south up")
    p.box("pavimento", (3, 0, 6), (45, 0.6, 29), stone, "up")
    p.box("banco", (3, 0, 4.6), (45, 14.6, 8), counter, SIDES), p.box("piano", (1.8, 14.6, 3.2), (46.2, 16, 9), counter, ALL)
    p.box("architrave", (3, 31, 4), (45, 38, 5.4), wall, "north south down")
    p.box("sementi", (4, 17, 26.4), (24, 29, 29), R(T, 32, 16, 64, 32), "north up"), p.box("attrezzi", (25, 14, 27.6), (44, 30, 29), R(T, 32, 32, 64, 48), "north up")
    p.box("mensola", (3.4, 8, 24), (24, 9, 29), counter, "north up down"), p.box("piantine", (4, 9, 26), (24, 16, 28), R(T, 0, 32, 32, 48), "north up")
    p.box("bilancia_base", (34, 16, 5), (40, 17.4, 8.4), IRON, SIDES + " up"), p.box("bilancia_colonna", (36.4, 17.4, 6.2), (37.6, 23, 7.2), BRASS, SIDES + " up"), p.box("bilancia_quadrante", (34.6, 21.6, 5.6), (39.4, 26, 7.4), R(C, 0, 0, 8, 8), ALL)
    p.box("bilancia_piatto", (33.4, 18.6, 4.6), (40.6, 19.2, 8.8), STEEL, ALL)
    p.box("cassetta", (6, 16, 4.4), (14, 18, 8.4), WOOD, ALL), p.box("cassetta_piantine", (6.4, 18, 6), (13.6, 22.4, 7), R(T, 0, 32, 16, 42), "north south")
    p.box("tenda", (0.6, 30.4, -2.6), (47.4, 31.2, 5), R(T, 0, 48, 64, 64), ALL, turn=("x", -20, (24, 31, 5)))
    p.box("insegna", (3, 38, 2.6), (45, 45.6, 4), sign, SIDES + " up", {"north": sign, "south": wall, "east": counter, "west": counter})
    p.box("tetto_a", (0, 37.6, 2.4), (48, 39, 18), tiles, ALL, turn=("x", -10, (24, 38, 17))), p.box("tetto_b", (0, 37.6, 16), (48, 39, 32), tiles, ALL, turn=("x", 10, (24, 38, 17)))
    for k, (x, y, z, a) in enumerate(((1.2, 0, -1.6, 6), (1.6, 3.6, -1.2, -5), (1.2, 7.2, -1.8, 4))):
        p.box("sacco_%d" % k, (x, y, z), (x + 9, y + 3.6, z + 5), JUTE, ALL, turn=("y", a, (x + 4.5, y, z + 2.5)))
    for kind, x, a in (("zappa_fuori", 42, 5), ("rastrello_fuori", 45.4, 8)):
        tool(p, kind, x, 0, 2.2, a)
    p.sposta(dz=-16).write()


# ---------------------------------------------------------------- the orchard

def orchard_textures():
    rng = random.Random(2570)
    s = Sheet(64, 64, 9110)
    for y in range(16):
        for x in range(16):
            s.px(x, y, shade(hexc("#8A7458"), (0.76 if (x * 3 + y // 5) % 5 == 0 else 1.02) * (0.9 + rng.random() * 0.18)))  # bark
            s.px(16 + x, y, shade(hexc(rng.choice(("#7A5238", "#8A5E40", "#694430"))), 0.92 + rng.random() * 0.16))  # turned earth
            spine = (x * 5 + y * 3) % 11 == 0
            s.px(32 + x, y, shade(hexc("#E9E2B8" if spine else "#6E9A54"), 1.0 if spine else 1.1 - 0.016 * y + rng.random() * 0.06))  # the pad of a prickly pear
            s.px(48 + x, y, shade(hexc("#4A3A2C"), 0.8 + rng.random() * 0.3))  # the bottom of a hole
    smooth(s, 0, 16, 8, 24, "#C9A15E", 1.1, 0.82)    # a cane
    smooth(s, 8, 16, 16, 24, "#F2EEE2", 1.06, 0.88)  # white paint
    for k, c in enumerate(("#C8402E", "#E8862A", "#F0B93A", "#F6F3EA", "#8A4A7A", "#5C7A3A")):  # prickly pears red, orange and yellow; caper petals, their stamens, the buds
        smooth(s, 16 + k * 8, 16, 24 + k * 8, 24, c, 1.18, 0.8)
    s.save(G)
    s = Sheet(64, 64, 9111)
    for k, (name, (greens, cover, size)) in enumerate(CHIOME.items()):
        x0, y0 = k % 4 * 16, k // 4 * 16
        for y in range(0, 16, size):
            for x in range(0, 16, size):
                if name == "finocchietto":  # threads, not leaves
                    on, c = (x * 3 + y // 4) % 5 < 2 and rng.random() < 0.8, greens[2] if y < 4 else greens[(x + y) % 2]
                else:
                    on, c = rng.random() < cover, greens[2] if name == "origano" and y < 5 and rng.random() < 0.6 else rng.choice(greens[:2 if name == "origano" else 3])
                for dy in range(size):
                    for dx in range(size):
                        light = 1.16 if y < 5 else 1.0
                        s.px(x0 + x + dx, y0 + y + dy, shade(hexc(c), light * (0.86 + rng.random() * 0.26)) if on and not (size == 2 and dx == dy == 1 and rng.random() < 0.3) else (0, 0, 0, 0))
    s.save(L)


BARK, EARTH, PAD, HOLE = R(G, 0, 0, 16, 16), R(G, 16, 0, 32, 16), R(G, 32, 0, 48, 16), R(G, 48, 0, 64, 16)
CANE, PAINT = R(G, 0, 16, 8, 24), R(G, 8, 16, 16, 24)
FRUITS = [R(G, 16 + k * 8, 16, 24 + k * 8, 24) for k in range(6)]


def leaves(name):
    k = list(CHIOME).index(name)
    return R(L, k % 4 * 16, k // 4 * 16, k % 4 * 16 + 16, k // 4 * 16 + 16)


def tuft(p, name, cx, cy, cz, wide, high, paint, core=0.6):
    """A clump of leaves: two sheets that cross, and a box in the middle."""
    a, c = wide / 2, wide / 2 * core
    p.box(name + "_a", (cx - a, cy, cz), (cx + a, cy + high, cz + 0.02), paint, "north south", turn=("y", 45, (cx, cy, cz)))
    p.box(name + "_b", (cx - a, cy, cz), (cx + a, cy + high, cz + 0.02), paint, "north south", turn=("y", -45, (cx, cy, cz)))
    p.box(name + "_c", (cx - c, cy + high * 0.14, cz - c), (cx + c, cy + high * 0.9, cz + c), paint, SIDES + " up down")


def mound(p, r=5.4):
    p.box("terra", (8 - r, 0, 8 - r), (8 + r, 1, 8 + r), EARTH, SIDES + " up")
    p.box("conca", (8 - r + 1.4, 1, 8 - r + 1.4), (8 + r - 1.4, 1.6, 8 + r - 1.4), EARTH, SIDES + " up", turn=("y", 45, (8, 1, 8)))


def young(name):
    """Just planted, tied to its cane."""
    p, green = Piece("piantina_" + name, G, L, ao=False), leaves(name)
    mound(p)
    p.box("canna", (10.2, 0, 8.6), (10.9, 15.4, 9.3), CANE, SIDES + " up"), p.box("legaccio", (7.4, 8.6, 7.7), (11, 9.2, 9.4), PAINT, SIDES)
    p.box("fusto", (7.5, 1, 7.5), (8.5, 11, 8.5), BARK, SIDES + " up")
    tuft(p, "ciuffo", 8, 8.4, 8, 8, 6.6, green, 0.52), tuft(p, "basso", 7, 5, 9, 4.4, 3.4, green, 0.4)
    p.write()


def sapling(name):
    """A few years old, taller than who planted it, without a fruit yet."""
    p, green = Piece("alberello_" + name, G, L, ao=False), leaves(name)
    mound(p, 4.6)
    p.box("fusto", (7, 0, 7), (9, 17, 9), BARK, SIDES)
    p.box("ramo_a", (8.6, 12, 7.4), (9.8, 18, 8.6), BARK, SIDES, turn=("z", -34, (9, 12, 8))), p.box("ramo_b", (6.2, 13, 7.4), (7.4, 18, 8.6), BARK, SIDES, turn=("z", 32, (7, 13, 8)))
    p.box("chioma", (2.6, 15.6, 2.6), (13.4, 26, 13.4), green, SIDES + " up down"), p.box("chioma_alta", (4.6, 25.6, 4.6), (11.4, 29.4, 11.4), green, SIDES + " up")
    p.box("fronda_a", (-0.6, 13.6, 8), (16.6, 28, 8.02), green, "north south", turn=("y", 45, (8, 14, 8))), p.box("fronda_b", (-0.6, 13.6, 8), (16.6, 28, 8.02), green, "north south", turn=("y", -45, (8, 14, 8)))
    p.write()


def trunk():
    p = Piece("tronco_frutto", G, ao=False)
    p.box("fusto", (5.4, 0, 5.4), (10.6, 16, 10.6), BARK, SIDES + " up down")
    p.box("nodo", (4.8, 5, 6.4), (5.4, 9, 9.4), BARK, ALL), p.box("costola", (10.6, 0, 6.6), (11.2, 11, 9), BARK, ALL)
    p.write()


PADS = [  # the pads of a prickly pear: middle of the lower edge, wide, high, lean about z or x, how many fruits on it
    (8, 0.6, 8, 7, 8, "z", 0, 0), (6.4, 7.4, 8, 6, 7, "z", 24, 2), (10, 7.8, 8, 6, 7, "z", -22, 2), (8, 6.4, 6.6, 6, 7, "x", -26, 2),
    (3.2, 13, 8, 5.4, 6.4, "z", 34, 3), (7.2, 14, 8.2, 5.4, 6.6, "z", 4, 3), (12.6, 13.4, 8, 5.4, 6.4, "z", -34, 3), (8, 12, 3.4, 5.4, 6.4, "x", -30, 3), (8.4, 11.6, 10.6, 5.4, 6.6, "x", 24, 3), (9, 20, 8.6, 5, 6, "z", -10, 3), (4.8, 19, 8, 5, 6, "z", 18, 3),
]


def cactus(name, pads, fruits, shift=(0, 0, 0), more=()):
    p = Piece(name, G, ao=False)
    mound(p, 4.4)
    rng = random.Random(len(pads) * 7)
    for k, (x, y, z, w, h, axis, lean, n) in enumerate([q for q in pads] + [(x + shift[0], y + shift[1], z + shift[2], *q) for (x, y, z, *q) in more]):
        thick, turn = 1.5, dict(turn=(axis, lean, (x, y, z))) if lean else {}
        flat = axis == "z"
        for j, (a, b, c, d) in enumerate(((0.5, 0.12, 0.88, 0), (0.36, 0, 1, 0.06))):  # two boxes make it round
            dx, dz = (w * a, thick / 2 - d) if flat else (thick / 2 - d, w * a)
            p.box("pala_%d_%d" % (k, j), (x - dx, y + h * b, z - dz), (x + dx, y + h * c, z + dz), PAD, ALL, **turn)
        for f in range(n if fruits else 0):
            off = (f - (n - 1) / 2) * w * 0.3
            fx, fz = (x + off, z) if flat else (x, z + off)
            top = y + h * (1 if abs(off) < 0.2 else 0.92)
            p.box("frutto_%d_%d" % (k, f), (fx - 0.65, top - 0.1, fz - 0.65), (fx + 0.65, top + 1.7, fz + 0.65), FRUITS[rng.choice((0, 0, 1, 2))], SIDES + " up", **turn)
    p.write()


def caper(name, tufts, buds=0, flowers=0, stubs=False):
    p, green = Piece(name, G, L, ao=False), leaves("cappero")
    p.box("terra", (3, 0, 3), (13, 0.8, 13), EARTH, SIDES + " up")
    rng = random.Random(77)
    if stubs:  # in the winter it is cut back to the wood
        for k, (x, z, a) in enumerate(((6, 7, 20), (9, 8, -24), (8, 10, 8))):
            p.box("ceppo_%d" % k, (x, 0.6, z), (x + 1.3, 3.6, z + 1.3), BARK, SIDES + " up", turn=("z", a, (x, 0.6, z)))
        p.write()
        return
    for k, (x, y, z, w, h) in enumerate(tufts):
        tuft(p, "ciuffo_%d" % k, x, y, z, w, h, green, 0.66)
    def on(k):  # somewhere on the outside of a clump, never in the air
        x, y, z, w, h = tufts[k % len(tufts)]
        c, side = w / 2 * 0.66, rng.randrange(5)
        a, b = (rng.random() * 1.5 - 0.75) * c, (rng.random() * 1.5 - 0.75) * c
        up = y + h * (0.3 + rng.random() * 0.5)
        return (x + a, y + h * 0.9, z + b) if side == 0 or k >= 60 else ((x + a, up, z - c), (x + a, up, z + c), (x - c, up, z + b), (x + c, up, z + b))[side - 1]
    for k in range(buds):
        x, y, z = on(k)
        p.box("bocciolo_%d" % k, (x - 0.5, y - 0.2, z - 0.5), (x + 0.5, y + 0.8, z + 0.5), FRUITS[5], ALL)
    for k in range(flowers):
        x, y, z = on(60 + k)
        p.box("fiore_%d" % k, (x - 1.3, y, z - 1.3), (x + 1.3, y + 0.5, z + 1.3), FRUITS[3], ALL, turn=("y", 45 * (k % 2), (x, y, z))), p.box("stami_%d" % k, (x - 0.5, y + 0.5, z - 0.5), (x + 0.5, y + 1.7, z + 0.5), FRUITS[4], SIDES + " up")
    p.write()


def herbs():
    for name, spots in (("origano_selvatico", ((5, 6, 7, 6.6), (11, 5, 6, 5.6), (8, 11, 7.4, 7.4))), ("finocchietto_selvatico", ((5, 6, 6, 13), (11, 6, 5.6, 11.4), (8, 11, 6.4, 14.6)))):
        p, green = Piece(name, L, ao=False), leaves(name.split("_")[0])
        for k, (x, z, w, h) in enumerate(spots):
            tuft(p, "ciuffo_%d" % k, x, 0, z, w, h, green, 0.3)
        p.write()


def holes():
    p = Piece("buca_albero", G, ao=False)  # a hole that waits, its earth beside it, the cane ready
    p.box("fondo", (3.6, 0.05, 3.6), (12.4, 0.2, 12.4), HOLE, "up")
    for k, (a, b) in enumerate((((2, 0, 2), (14, 1.4, 3.6)), ((2, 0, 12.4), (14, 1.4, 14)), ((2, 0, 3.6), (3.6, 1.4, 12.4)), ((12.4, 0, 3.6), (14, 1.4, 12.4)))):
        p.box("orlo_%d" % k, a, b, EARTH, SIDES + " up")
    p.box("mucchio", (11, 0, 10.4), (15.6, 3, 15), EARTH, SIDES + " up", turn=("y", 24, (13, 0, 13))), p.box("canna", (4.4, 0, 4.4), (5.1, 14, 5.1), CANE, SIDES + " up", turn=("z", -5, (4.8, 0, 4.8)))
    p.write()
    p = Piece("paletto_confine", G, ao=False)
    p.box("palo", (7, 0, 7), (9, 12, 9), PAINT, SIDES), p.box("testa", (6.8, 12, 6.8), (9.2, 15, 9.2), FRUITS[0], SIDES + " up"), p.box("piede", (6.2, 0, 6.2), (9.8, 0.8, 9.8), EARTH, SIDES + " up")
    p.write()


def orchard():
    orchard_textures()
    for name in ("mandorlo", "fico", "limone", "arancio", "melograno", "nespolo", "gelso"):
        young(name), sapling(name)
    trunk(), holes(), herbs()
    cactus("piantina_ficodindia", PADS[:1], False), cactus("alberello_ficodindia", PADS[:4], False)
    side = [(x, y, z, w, h, a, t, n) for (x, y, z, w, h, a, t, n) in PADS[:9]]
    for fruits in (False, True):
        end = "_frutti" if fruits else ""
        cactus("ficodindia_3" + end, PADS, fruits), cactus("ficodindia_4" + end, PADS, fruits, (13.4, 0, 0.6), side)
    caper("piantina_cappero", ((8, 0.6, 8, 5, 4.4),)), caper("alberello_cappero", ((6.4, 0.6, 7, 7, 5.4), (10, 0.4, 9.6, 6.4, 5)))
    full = ((5, 0.4, 5.4, 8.4, 7), (11, 0.4, 6, 8, 6.4), (8, 0.4, 11, 9, 7.4), (8, 2, 8, 8, 7.4))
    caper("cappero_verde", full), caper("cappero_frutti", full, 26, 3), caper("cappero_fiori", full, 4, 7), caper("cappero_spoglio", (), stubs=True)


# ---------------------------------------------------------------- the cellar and the pantry

def cellar_textures():
    rng = random.Random(2580)
    s = Sheet(64, 64, 9120)
    for y in range(32):
        for x in range(32):
            row = y // 8
            joint = y % 8 == 7 or (x + row * 7) % 13 == 12
            s.px(x, y, shade(hexc("#A98C5E" if joint else "#D2B682"), (0.9 + rng.random() * 0.16) * (0.94 if y > 24 else 1)))  # blocks of tufa
    for y in range(16):
        for x in range(16):
            s.px(32 + x, y, shade(hexc("#8E5E36"), (0.76 if x % 4 == 3 else 1.04) * (0.94 + rng.random() * 0.1)))  # staves
            s.px(48 + x, y, shade(hexc("#C0633E"), (0.74 if y % 5 == 4 else 1.1 - 0.05 * (y % 5)) * (1.0 if (x + y // 5 * 3) % 6 else 0.8)))  # tiles
            r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            s.px(32 + x, 16 + y, hexc("#4A3422") if r > 7.4 else shade(hexc("#A8743F"), (0.8 if x % 4 == 3 else 1.04)) if r > 1.2 or y < 8 else hexc("#3A2818"))  # the end of a barrel
            s.px(48 + x, 16 + y, shade(hexc("#241C18"), 1 + rng.random() * 0.2))  # the dark inside
    smooth(s, 0, 32, 8, 40, "#4A4F55", 1.14, 0.8), smooth(s, 8, 32, 16, 40, "#5E8E6A", 1.3, 0.7), smooth(s, 16, 32, 32, 40, "#C6A15C", 1.1, 0.84), smooth(s, 32, 32, 40, 40, "#8A2C3E", 1.2, 0.8)
    s.save(V)
    s = Sheet(64, 64, 9121)
    for y in range(16):
        for x in range(16):
            s.px(x, y, shade(hexc("#9A7046"), (0.82 if y % 5 == 4 else 1.02) * (0.94 + rng.random() * 0.1)))  # shelves
            s.px(16 + x, y, shade(hexc("#6E4C30"), (0.8 if x % 5 == 4 else 1.0) * (0.94 + rng.random() * 0.1)))  # the boards behind
    jars = ("#C8321F", "#E8862A", "#F0CE3A", "#5E7A34", "#6A2A3E", "#8A6A3A", "#3E5A36", "#D8C89A")  # sauce, orange jam, lemon jam, oil, wine, dried figs, capers, white wine
    for k, c in enumerate(jars):
        for y in range(8):
            for x in range(8):
                s.px(k * 8 + x, 16 + y, shade(hexc("#F4EFE0"), 1) if 3 <= y <= 5 and 2 <= x <= 5 else shade(hexc(c), 1.24 if x == 1 else 0.86 if x > 5 else 1.0))
    for k, (a, b) in enumerate((("#D8362B", "#F4EFE0"), ("#3D6B8C", "#F4EFE0"), ("#4C8A54", "#F4EFE0"), ("#D9B23A", "#D9B23A"))):  # cloths over the lids, squares; a brass lid
        for y in range(8):
            for x in range(8):
                s.px(k * 8 + x, 24 + y, hexc(a if (x // 2 + y // 2) % 2 == 0 else b))
    s.save(S)


def disc(p, name, cx, cy, z0, z1, r, paint, faces=ALL, other=None):
    """Something round lying along z: four boxes."""
    half = r * 0.414
    for k, (dx, dy, a) in enumerate(((r, half, 0), (half, r, 0), (r, half, 45), (half, r, 45))):
        d = 0.02 if a else 0
        p.box("%s_%d" % (name, k), (cx - dx, cy - dy, z0 + d), (cx + dx, cy + dy, z1 - d), paint, faces, other, **(dict(turn=("z", a, (cx, cy, z0))) if a else {}))


def barrel(p, name, cx, cy, z0, z1, r):
    staves, end, hoop = R(V, 32, 0, 48, 16), R(V, 32, 16, 48, 32), R(V, 0, 32, 8, 40)
    long = z1 - z0
    disc(p, name, cx, cy, z0, z1, r, staves, SIDES + " up down", {"north": end, "south": end})
    disc(p, name + "_pancia", cx, cy, z0 + long * 0.26, z1 - long * 0.26, r * 1.09, staves)
    for k, z in enumerate((z0 + 0.8, z0 + long * 0.26 - 0.6, z1 - long * 0.26 - 0.4, z1 - 1.8)):
        disc(p, "%s_cerchio_%d" % (name, k), cx, cy, z, z + 1, r * (1.05 if k in (0, 3) else 1.13), hoop, SIDES + " up down")


def cellar():
    """A small cellar: walls of tufa, a wide door on the dark with a barrel in it, another outside on its blocks, a demijohn in its straw."""
    p = Piece(V, V, ao=False)
    wall, stave, tile, dark, iron, glass, straw, wine = R(V, 0, 0, 32, 32), R(V, 32, 0, 48, 16), R(V, 48, 0, 64, 16), R(V, 48, 16, 64, 32), R(V, 0, 32, 8, 40), R(V, 8, 32, 16, 40), R(V, 16, 32, 32, 40), R(V, 32, 32, 40, 40)
    p.box("retro", (1, 0, 29), (31, 21, 31), wall, SIDES), p.box("fianco_a", (1, 0, 4), (3, 21, 29), wall, "east west north"), p.box("fianco_b", (29, 0, 4), (31, 21, 29), wall, "east west north")
    for k, (z0, z1, y) in enumerate(((8, 26, 22.6), (13, 21, 24))):  # the gables, a step at a time under the tiles
        p.box("timpano_a_%d" % k, (1, 21 if k == 0 else 22.6, z0), (3, y, z1), wall, SIDES + " up"), p.box("timpano_b_%d" % k, (29, 21 if k == 0 else 22.6, z0), (31, y, z1), wall, SIDES + " up")
    p.box("fronte_a", (3, 0, 4), (6, 21, 6), wall, "north south east"), p.box("fronte_b", (21, 0, 4), (29, 21, 6), wall, "north south west"), p.box("architrave", (6, 16.6, 4), (21, 21, 6), wall, "north south down")
    p.box("chiave", (12, 15.8, 3.4), (15, 20.4, 4), wall, ALL), p.box("stipite_a", (4.6, 0, 3.4), (6.2, 16.6, 4.4), wall, ALL), p.box("stipite_b", (20.8, 0, 3.4), (22.4, 16.6, 4.4), wall, ALL)
    p.box("pavimento", (3, 0, 6), (29, 0.4, 29), dark, "up"), p.box("buio", (3, 0.4, 25), (29, 21, 29), dark, "north")
    barrel(p, "botte_dentro", 13.5, 8, 7.4, 21, 5.6), p.box("sella_dentro_a", (8.6, 0.4, 9), (18.4, 3, 10.6), stave, ALL), p.box("sella_dentro_b", (8.6, 0.4, 17), (18.4, 3, 18.6), stave, ALL)
    p.box("anta", (22.6, 0.4, 2.2), (30.4, 16.2, 3), stave, ALL, turn=("y", 7, (22.6, 0, 3)))
    for k, y in enumerate((3, 12)):
        p.box("cerniera_%d" % k, (22.8, y, 1.7), (29, y + 1.4, 2.7), iron, ALL, turn=("y", 7, (22.6, 0, 3)))
    p.box("tetto_a", (0, 24.6, 2), (32, 26, 18), tile, ALL, turn=("x", -13, (16, 25, 17))), p.box("tetto_b", (0, 24.6, 16), (32, 26, 32), tile, ALL, turn=("x", 13, (16, 25, 17)))
    p.box("damigiana_paglia", (0.4, 0, -1), (4.8, 4.4, 3.4), straw, SIDES + " up"), p.box("damigiana_vetro", (0.9, 4.4, -0.5), (4.3, 6.4, 2.9), glass, SIDES + " up"), p.box("damigiana_collo", (2, 6.4, 0.6), (3.2, 8.6, 1.8), glass, SIDES + " up"), p.box("tappo", (2.1, 8.6, 0.7), (3.1, 9.4, 1.7), stave, ALL)
    p.box("macchia", (11, 0.05, 1), (15, 0.15, 3.4), wine, "up")
    p.sposta(dz=-16).write()


def pantry():
    wood, back = R(S, 0, 0, 16, 16), R(S, 16, 0, 32, 16)
    jar = [R(S, k * 8, 16, k * 8 + 8, 24) for k in range(8)]
    cloth = [R(S, k * 8, 24, k * 8 + 8, 32) for k in range(4)]
    # one jar after the other: shelf, place along it, what
    row = [(0, 2, 0), (0, 6, 0), (0, 10, 1), (1, 3, 2), (1, 8, 5), (0, 15, 3), (0, 20, 0), (1, 13, 1), (1, 18, 6), (2, 4, 4), (2, 8, 4), (0, 25, 7), (1, 24, 2), (2, 13, 0), (2, 17, 0), (3, 4, 1), (2, 22, 3), (3, 9, 5), (3, 14, 6), (2, 26, 7), (3, 19, 2), (3, 25, 0)]
    for level, many in enumerate((0, 6, 13, 22)):
        p = Piece("dispensa_casa_%d" % level, S, ao=False)
        p.box("schiena", (1, 0.6, 14.4), (31, 31, 15.2), back, "north south")
        for k, x in enumerate((0.2, 30.4)):
            p.box("fianco_%d" % k, (x, 0, 6), (x + 1.4, 31.4, 15.4), wood, ALL)
        for k, y in enumerate((1.2, 8.8, 16.4, 24)):
            p.box("mensola_%d" % k, (1.6, y, 6.4), (30.4, y + 1, 14.4), wood, "north up down")
        p.box("cimasa", (0, 31.4, 5.6), (32, 32, 15.6), wood, ALL)
        for n, (shelf, x, what) in enumerate(row[:many]):
            y, z = 2.2 + shelf * 7.6, 8.6 + (n % 3) * 0.8
            if what in (0, 3, 4, 7):  # bottles
                p.box("bottiglia_%d" % n, (x, y, z), (x + 2.4, y + 3.8, z + 2.4), jar[what], SIDES + " up"), p.box("collo_%d" % n, (x + 0.8, y + 3.8, z + 0.8), (x + 1.6, y + 5.6, z + 1.6), jar[what], SIDES), p.box("tappo_%d" % n, (x + 0.7, y + 5.6, z + 0.7), (x + 1.7, y + 6.1, z + 1.7), cloth[3], ALL)
            else:
                p.box("vaso_%d" % n, (x, y, z), (x + 3.2, y + 3.6, z + 3.2), jar[what], SIDES), p.box("telo_%d" % n, (x - 0.3, y + 3.6, z - 0.3), (x + 3.5, y + 4.5, z + 3.5), cloth[n % 3], ALL)
        if many == 0:  # a mouse has been here
            p.box("briciola", (6, 2.2, 9), (6.8, 2.6, 9.8), cloth[3], ALL)
        p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "terra")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    cupboard(), wheelbarrow(), shop()
    orchard()
    cellar_textures(), cellar(), pantry()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
