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
draft.SIZES.update({T: 64, C: 64})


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


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "terra")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    cupboard(), wheelbarrow(), shop()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
