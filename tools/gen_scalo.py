#!/usr/bin/env python3
"""
The yard of the gozzi and the rack of the nets (phase 16 [NC-40]): the boat on the stocks as it grows — keel and ribs, the planks, the paint —, the bench of the shipwright with the adze and the shavings, the
pot of pitch, the planks piled to season, the pole where the nets dry. Here their boxes; what one sees near is made of free faces (tools/gen_facce.py).

    python tools/gen_scalo.py                       draws the textures and writes the drafts (.../block/scalo)
    python tools/blockbench_mcp.py porta scalo      takes them through the MCP: project, checks, exports
"""
import os

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_interni import ALL, R, SIDES
from gen_interni_textures import Sheet
from gen_rifatti import shade, smooth
from gen_arredi_textures import hexc

N = "scalo"
draft.SIZES.update({N: 64})
WOOD, RAW, WHITE, BLUE = (R(N, 16 * k, 0, 16 * k + 16, 16, True) for k in range(4))
IRON, PITCH, NET, RED = (R(N, 16 * k, 16, 16 * k + 16, 32, True) for k in range(4))


def textures():
    s = Sheet(64, 64, 8411)
    smooth(s, 0, 0, 16, 16, "#6E4A28", 1.14, 0.84)
    smooth(s, 16, 0, 32, 16, "#C79A5E", 1.1, 0.88)
    smooth(s, 32, 0, 48, 16, "#EDEFEA", 1.04, 0.92)
    smooth(s, 48, 0, 64, 16, "#2F6DA8", 1.12, 0.86)
    smooth(s, 0, 16, 16, 32, "#33383C", 1.3, 0.8)
    smooth(s, 16, 16, 32, 32, "#17150F", 1.4, 0.8)
    for y in range(16):
        for x in range(16):
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                s.px(32 + x, 16 + y, shade(hexc("#4F9F80"), 1 + s.rng.uniform(-0.1, 0.1)))
    smooth(s, 48, 16, 64, 32, "#B7342C", 1.12, 0.86)
    s.save(N)


def lungo(p, name, a, b, paint, faces=ALL, other=None):
    """Something longer than a block, cut where the blocks end: the game does not let a part of a piece go beyond the ones beside it."""
    z, k = a[2], 0
    while z < b[2] - 1e-6:
        end = min(b[2], (z // 16 + 1) * 16)
        p.box("%s_%d" % (name, k), (a[0], a[1], z), (b[0], b[1], end), paint, faces, other)
        z, k = end, k + 1


def stocks(p):
    for k, z in enumerate((4, -30, -64)):
        p.box("cavalletto_%d" % k, (3, 5.4, z), (29, 7.4, z + 3), WOOD, ALL)
        for q, x in enumerate((5, 24)):
            p.box("gamba_%d%d" % (k, q), (x, 0, z + 0.4), (x + 3, 5.4, z + 2.6), WOOD, SIDES)
    lungo(p, "chiglia", (14.8, 7.4, -72), (17.2, 10.6, 8), WOOD)


def hull(name, planks, paint):
    p = Piece(name, N)
    stocks(p)
    for k in range(7):
        z = 1 - 11 * k
        wide = (7, 11, 13.4, 14, 13.4, 11, 7)[k]
        for s in (-1, 1):
            x = 16 + s * wide
            p.box("ordinata_%d_%d" % (k, s), (min(x, x - s * 1.4), 12, z), (max(x, x - s * 1.4), 26 if not paint else 23, z + 1.6), WOOD, ALL)
        p.box("madiere_%d" % k, (16 - wide, 10.6, z), (16 + wide, 12.2, z + 1.6), WOOD, ALL)
    if planks:
        skin = WHITE if paint else RAW
        for s in (-1, 1):
            x = 16 + s * 14.2
            lungo(p, "fasciame_%d" % s, (min(x, x + s * 0.8), 12, -50), (max(x, x + s * 0.8), 24, -10), skin, ALL, {"up": WOOD})
            for q, (z0, z1, turn) in enumerate(((-10.4, 6, -s * 30), (-66, -49.6, s * 30))):  # they close towards the stem and the sternpost
                p.box("fianco_%d_%d" % (q, s), (min(x, x + s * 0.8), 12, z0), (max(x, x + s * 0.8), 24, z1), skin, ALL, turn=("y", turn, (x + s * 0.4, 18, z0 + 0.4 if q == 0 else z1 - 0.4)))
            if paint:
                lungo(p, "cinta_%d" % s, (min(x + s * 0.8, x + s * 1.4), 21, -50), (max(x + s * 0.8, x + s * 1.4), 23.4, -10), BLUE)
    p.write()


def bench():
    p = Piece("banco_ascia", N)
    p.box("piano", (0, 12, 3), (32, 14, 13), RAW, ALL)
    for k, x in enumerate((1.6, 28)):
        for q, z in enumerate((4, 10)):
            p.box("gamba_%d%d" % (k, q), (x, 0, z), (x + 2.4, 12, z + 2.2), WOOD, SIDES)
    p.box("traversa", (3, 4, 5.4), (29, 5.6, 7.0), WOOD, "north south up down")
    p.box("ascia_manico", (6, 14, 6), (17, 14.9, 6.9), WOOD, ALL)
    p.box("ascia", (16.4, 14, 4.6), (18.6, 17, 8.2), IRON, ALL)
    p.box("pialla", (21, 14, 6), (27.6, 16.4, 9), RAW, ALL)
    p.box("morsa", (2, 9.4, 1.4), (6.4, 14, 3), IRON, ALL)
    p.write()


def pot():
    p = Piece("pentola_pece", N)
    p.box("pentola", (4, 4, 4), (12, 11, 12), IRON, SIDES + " down")
    p.box("pece", (4.4, 10, 4.4), (11.6, 10, 11.6), PITCH, "up")
    p.box("brace", (4.6, 0.2, 4.6), (11.4, 1.4, 11.4), RED, SIDES + " up")
    for k, (x, z) in enumerate(((4, 4), (11, 4), (7.5, 11))):
        p.box("piede_%d" % k, (x, 0, z), (x + 1, 4, z + 1), IRON, SIDES)
    p.box("pennello", (9, 9, 9), (9.9, 17, 9.9), WOOD, SIDES + " up", turn=("z", -18, (9.4, 10, 9.4)))
    p.write()


def pile():
    p = Piece("catasta_tavole", N)
    for k in range(4):
        for q in range(3):
            p.box("tavola_%d%d" % (k, q), (0.4, 1.4 + 2.9 * k, 2 + 4.2 * q), (31.6, 2.9 + 2.9 * k, 5.6 + 4.2 * q), RAW, ALL)
        for j, x in enumerate((4, 26)):
            p.box("listello_%d%d" % (k, j), (x, 2.9 * k, 1.8), (x + 1.8, 1.4 + 2.9 * k, 14.2), WOOD, SIDES)
    p.write()


def rack():
    p = Piece("stenditoio_reti", N)
    p.box("palo", (1, 27, 7.4), (47, 28.2, 8.6), WOOD, ALL)
    for k, x in enumerate((2, 44.6)):
        p.box("forca_%d" % k, (x, 0, 7.4), (x + 1.4, 30, 8.8), WOOD, SIDES + " up")
    p.box("rete", (4, 6, 8), (44, 27, 8), NET, "north south")
    p.write()


def main():
    textures()
    draft.OUT = os.path.join(PACK, "models", "block", N)
    os.makedirs(draft.OUT, exist_ok=True)
    hull("scafo_ordinate", False, False)
    hull("scafo_fasciame", True, False)
    hull("scafo_dipinto", True, True)
    for paint in ("rosso", "verde", "giallo"):  # who has ordered one chooses its paint (phase 25 [IT-46]): the colours are in the free faces
        hull("scafo_" + paint, True, True)
    bench()
    pot()
    pile()
    rack()


if __name__ == "__main__":
    main()
