#!/usr/bin/env python3
"""
The stall one rents at the market of a town (phase 20 [PV-24]): a trestle table with a striped cloth, the tin of the change and the scale; empty in the morning, then with the crates and
the jars on it. No firm, no brand.

    python tools/gen_banchi.py                    draws the texture and writes the drafts (.../block/banchi)
    python tools/blockbench_mcp.py porta banchi   takes them through the MCP: project, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_rifatti import SIDES, shade, smooth

T = "banco_mio"
draft.SIZES.update({T: 64})
WOOD, STRIPES, HEM, STEEL, TIN, BRASS = R(T, 0, 0, 16, 8, True), R(T, 0, 16, 32, 32), R(T, 0, 32, 32, 42), R(T, 16, 0, 24, 8, True), R(T, 24, 0, 32, 8, True), R(T, 32, 0, 40, 8, True)
SLATS, FRUIT, GREEN, GLASS, CHEESE, SLATE = R(T, 40, 0, 56, 8, True), R(T, 32, 16, 48, 32), R(T, 48, 16, 64, 32), R(T, 40, 8, 48, 16, True), R(T, 48, 8, 64, 16, True), R(T, 32, 32, 48, 42)


def texture():
    s = Sheet(64, 64, 7420)
    for y in range(8):
        for x in range(16):
            s.px(x, y, shade(hexc("#A9793F"), 1.08 - 0.05 * (y % 4) - (0.12 if x % 8 == 7 else 0)))
            s.px(40 + x, y, shade(hexc("#C79A58"), 1.05 - (0.25 if y % 4 == 3 else 0.04 * (y % 4))))
    for y in range(16):  # the cloth: wide stripes, a fold every eight
        for x in range(32):
            s.px(x, 16 + y, shade(hexc("#3F7A55" if (x // 4) % 2 else "#F1EBDC"), 1.04 - 0.02 * (x % 8) - 0.01 * (y % 5)))
    for y in range(10):  # and where it hangs, scalloped at the bottom
        for x in range(32):
            if y < 9 or (x % 4) in (1, 2):
                s.px(x, 32 + y, shade(hexc("#3F7A55" if (x // 4) % 2 else "#F1EBDC"), 0.98 - 0.035 * y - (0.08 if x % 8 == 0 else 0)))
    smooth(s, 16, 0, 24, 8, "#B4BAC0")
    smooth(s, 24, 0, 32, 8, "#B8453A")
    smooth(s, 32, 0, 40, 8, "#D2A93E")
    smooth(s, 40, 8, 48, 16, "#CFE0DC")
    smooth(s, 48, 8, 64, 16, "#EBD79A")
    for x0, colours in ((32, ("#F08E24", "#F0C42E", "#D6741A")), (48, ("#54683A", "#768A46", "#3E4E2A"))):
        for y in range(16):  # round things side by side, four pixels each, lit from the upper left
            for x in range(16):
                k, u, v = (x // 4 + (y // 4) * 3) % 3, x % 4, y % 4
                s.px(x0 + x, 16 + y, shade(hexc(colours[k]), 0.62 if (u, v) in ((0, 0), (3, 0), (0, 3), (3, 3)) else 1.2 if (u, v) == (1, 1) else 1.0))
    for y in range(10):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 9)
            s.px(32 + x, 32 + y, hexc("#8A6236") if edge else hexc("#F2EFE6") if (y in (3, 6) and 3 <= x <= 12 and (x * 7 + y) % 5) else hexc("#2E3A36"))
    s.save(T)


def table(p):
    for k, x in enumerate((2.4, 28)):
        for n, z in enumerate((3, 11.6)):
            p.box("gamba_%d%d" % (k, n), (x, 0, z), (x + 1.4, 11.6, z + 1.4), WOOD, SIDES)
        p.box("traversa_%d" % k, (x + 0.2, 4, 4.4), (x + 1.2, 5.2, 11.6), WOOD, ALL)
    for k in range(2):
        p.box("tavola_%d" % k, (k * 16, 11.6, 1.6), (16 + k * 16, 12.8, 14.4), WOOD, ALL)
        p.box("telo_%d" % k, (k * 16, 12.8, 1.3), (16 + k * 16, 13.2, 14.7), STRIPES, "up")
        p.box("lembo_%d" % k, (k * 16, 6.6, 1.1), (16 + k * 16, 13.2, 1.3), HEM, "north south")
    p.box("cassetta_soldi", (26.6, 13.2, 9.6), (30.4, 15, 12.6), TIN, ALL)
    p.box("cassetta_manico", (27.8, 15, 10.9), (29.2, 15.5, 11.3), STEEL, ALL)
    p.box("bilancia", (21.4, 13.2, 9.2), (25.2, 14.4, 12.8), STEEL, ALL)
    p.box("bilancia_piatto", (21, 15, 9), (25.6, 15.4, 13), BRASS, ALL)
    p.box("bilancia_perno", (22.9, 14.4, 10.6), (23.7, 15, 11.4), STEEL, SIDES)


def stall():
    p = Piece("banco_mio", T, ao=False)
    table(p)
    p.box("lavagna", (2, 13.2, 9.6), (8.4, 18, 10.2), SLATE, "north south", {"south": WOOD})
    p.write()


def crate(p, name, x, z, goods, wide=7.2, deep=5.4, y=13.2, high=2.6):
    p.box(name + "_a", (x, y, z), (x + wide, y + high, z + 0.5), SLATS, ALL)
    p.box(name + "_b", (x, y, z + deep - 0.5), (x + wide, y + high, z + deep), SLATS, ALL)
    p.box(name + "_c", (x, y, z + 0.5), (x + 0.5, y + high, z + deep - 0.5), SLATS, "east west up")
    p.box(name + "_d", (x + wide - 0.5, y, z + 0.5), (x + wide, y + high, z + deep - 0.5), SLATS, "east west up")
    p.box(name + "_merce", (x + 0.5, y, z + 0.5), (x + wide - 0.5, y + high + 0.2, z + deep - 0.5), goods, "up")
    p.box(name + "_colmo", (x + 1.7, y + high + 0.2, z + 1.3), (x + wide - 1.7, y + high + 1.2, z + deep - 1.3), goods, SIDES + " up")


def full():
    p = Piece("banco_mio_pieno", T, ao=False)
    table(p)
    crate(p, "cassa_a", 1, 2, FRUIT)
    crate(p, "cassa_b", 9, 2.2, GREEN)
    for k, x in enumerate((17.6, 20.6, 23.6, 26.6)):  # jars in a row
        p.box("vaso_%d" % k, (x, 13.2, 2.6), (x + 2.2, 16.2, 4.8), GLASS if k % 2 else GREEN, SIDES)
        p.box("vaso_tappo_%d" % k, (x - 0.1, 16.2, 2.5), (x + 2.3, 17, 4.9), TIN if k % 2 else BRASS, ALL)
    p.box("forma_a", (2, 13.2, 8.8), (7, 15.4, 13.4), CHEESE, ALL)
    p.box("forma_b", (2.6, 15.4, 9.4), (6.4, 17.2, 12.8), CHEESE, SIDES + " up")
    p.box("lavagna", (10, 13.2, 9.6), (16.4, 18, 10.2), SLATE, "north south", {"south": WOOD})
    p.write()


if __name__ == "__main__":
    texture()
    shutil.rmtree(os.path.join(PACK, "models", "block", "banchi"), ignore_errors=True)
    draft.OUT = os.path.join(PACK, "models", "block", "banchi")
    stall()
    full()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
