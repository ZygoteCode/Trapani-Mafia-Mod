#!/usr/bin/env python3
"""
What appears in the streets of a quarter now and then (leftover of the fifth phase): the folding table with the things that have no receipt.

    python tools/gen_quartiere.py                        draws the textures and writes the drafts (.../block/quartiere)
    python tools/blockbench_mcp.py porta quartiere       takes them through the MCP: project, checks, exports
"""
import math
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, SIDES, board, middle
from gen_rifatti import disc, shade, smooth, tondo

P, SEGNI = "quartiere", "quartiere_segni"
draft.SIZES.update({P: 64, SEGNI: 64})


def q(col, row):
    return R(P, 16 * col, 16 * row, 16 * col + 16, 16 * row + 16)


VELVET, GOLD, STEEL, LEG = (q(k, 0) for k in range(4))
RED, BLACK, PINK, CARD = (q(k, 1) for k in range(4))
LENS, WHITE, TAN, GLASS = (q(k, 2) for k in range(4))


def textures():
    rng = random.Random(3021)
    s = Sheet(64, 64, 9960)
    smooth(s, 0, 0, 16, 16, "#4A1E5C", 1.1, 0.86, spread=0.03)
    smooth(s, 16, 0, 32, 16, "#D9A93C", 1.2, 0.8, spread=0.02)
    smooth(s, 32, 0, 48, 16, "#B9C0C6", 1.18, 0.82)
    smooth(s, 48, 0, 64, 16, "#7A8088", 1.1, 0.84)
    smooth(s, 0, 16, 16, 32, "#B5322A", 1.12, 0.84, spread=0.02)
    smooth(s, 16, 16, 32, 32, "#24262B", 1.25, 0.85)
    smooth(s, 32, 16, 48, 32, "#D96A9A", 1.12, 0.86)
    smooth(s, 0, 32, 16, 48, "#1F3B4F", 1.5, 0.8)
    smooth(s, 16, 32, 32, 48, "#F2F0E8", 1.03, 0.92)
    smooth(s, 32, 32, 48, 48, "#A9794A", 1.1, 0.84, spread=0.03)
    smooth(s, 48, 32, 64, 48, "#E8C9D8", 1.12, 0.9)
    for y in range(16):
        for x in range(16):
            s.px(48 + x, 16 + y, shade(hexc("#C9A06A"), (0.82 if y % 5 == 4 else 1.0) * (0.95 + rng.random() * 0.1)))  # cardboard
    disc(s, 0, 48, "#F6F3E6", 1.0, 0.94)  # the dial of the watches, with thirteen hours
    for k in range(13):
        a = math.tau * k / 13
        s.px(int(7.5 + 6 * math.sin(a) + 0.5), int(48 + 7.5 - 6 * math.cos(a) + 0.5), hexc("#24262B"))
    for k in range(5):
        s.px(8, 48 + 7 - k, hexc("#24262B"))
    for k in range(4):
        s.px(8 + k, 48 + 8, hexc("#24262B"))
    s.save(P)

    def signs(d):
        d.rectangle((0, 0, 255, 255), fill="#C9A06A")
        d.rectangle((0, 0, 255, 95), fill="#F2E24A")
        middle(d, (0, 2, 256, 52), "ORIGGINALI", BOLD, 38, "#B5322A")
        middle(d, (0, 48, 256, 94), "AL 100% O QUASI", BOLD, 24, "#24262B")
        d.rectangle((0, 96, 255, 159), fill="#F2F0E8")
        middle(d, (0, 96, 256, 160), "NIENTI SCONTRINU", BOLD, 26, "#24262B")
    board(SEGNI, signs, 9961, 0.03, "#A9794A")


def stall():
    """A folding table with a velvet cloth: watches on their cushions, sunglasses on a rack, bags hanging, headphones, perfumes in their boxes, the sign that says too much. Two blocks wide."""
    p = Piece("banco_robba", P, SEGNI)
    for k, (x, z) in enumerate(((1, 2), (29.6, 2), (1, 12.6), (29.6, 12.6))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.4, 12, z + 1.4), LEG, SIDES)
    p.box("piano_1", (0, 12, 1), (16, 12.8, 15), VELVET, "up down north south west")
    p.box("piano_2", (16, 12, 1), (32, 12.8, 15), VELVET, "up down north south east")
    p.box("telo_1", (0, 7.2, 0.8), (16, 12.7, 1), VELVET, "north south")
    p.box("telo_2", (16, 7.2, 0.8), (32, 12.7, 1), VELVET, "north south")
    p.box("cartello", (8.5, 7.8, 0.4), (23.5, 13.4, 0.8), CARD, ALL, {"north": R(SEGNI, 0, 0, 64, 24)})
    for k in range(4):  # four watches, all at a different hour
        x = 3 + 3.3 * k
        p.box("cuscino_%d" % k, (x - 1.3, 12.8, 3), (x + 1.3, 14.2, 5.6), RED, SIDES + " up")
        tondo(p, "quadrante_%d" % k, x, 4.3, 0.95, 14.2, 14.7, GOLD if k % 2 else STEEL, (P, 0, 48))
        p.box("cinturino_%d" % k, (x - 0.4, 14.15, 2.9), (x + 0.4, 14.4, 5.7), BLACK if k % 2 else TAN, "up east west north south")
    for k, x in enumerate((17.4, 21.4)):  # the sunglasses on their rack
        p.box("asta_%d" % k, (x, 12.8, 9.6), (x + 0.6, 22, 10.2), STEEL, SIDES + " up")
    for k in range(3):
        y = 14.6 + 2.6 * k
        p.box("traversa_%d" % k, (17.4, y, 9.4), (22, y + 0.4, 9.8), STEEL, ALL)
        for j in range(2):
            x = 18 + 2.0 * j
            colour = (BLACK, TAN, RED, PINK, GOLD, BLACK)[2 * k + j]
            p.box("lente_%d_%d" % (k, j), (x, y - 0.5, 9.0), (x + 0.75, y + 0.5, 9.3), LENS, ALL)
            p.box("lente_%d_%d_b" % (k, j), (x + 0.95, y - 0.5, 9.0), (x + 1.7, y + 0.5, 9.3), LENS, ALL)
            p.box("montatura_%d_%d" % (k, j), (x - 0.1, y + 0.3, 8.9), (x + 1.8, y + 0.65, 9.25), colour, ALL)
    p.box("palo_borse", (25, 12.8, 11.4), (25.8, 27, 12.2), STEEL, SIDES + " up")
    p.box("braccio_borse", (23, 26, 11.5), (31.4, 26.7, 12.1), STEEL, ALL)
    for k, (x, colour) in enumerate(((23.4, RED), (26.2, TAN), (29, PINK))):  # the bags, each with a clasp that is nearly right
        p.box("borsa_%d" % k, (x, 18.4, 10.4), (x + 2.4, 21.8, 13), colour, ALL)
        p.box("manico_%d_a" % k, (x + 0.2, 21.8, 11.5), (x + 0.5, 26, 11.8), colour, SIDES)
        p.box("manico_%d_b" % k, (x + 1.9, 21.8, 11.5), (x + 2.2, 26, 11.8), colour, SIDES)
        p.box("fibbia_%d" % k, (x + 0.8, 19.8, 10.2), (x + 1.6, 20.6, 10.4), GOLD, ALL)
    for k in range(5):  # perfumes in their boxes, and one out
        x, z = 24 + 1.7 * k, 3 + 1.2 * (k % 2)
        p.box("profumo_%d" % k, (x, 12.8, z), (x + 1.3, 15.2 - 0.5 * (k % 2), z + 1.3), (WHITE, PINK, BLACK, GLASS, GOLD)[k], ALL)
    for k, x in enumerate((3.2, 8.4)):  # headphones on a block
        p.box("ceppo_%d" % k, (x, 12.8, 10), (x + 2.6, 16, 12), CARD, SIDES + " up")
        p.box("arco_%d" % k, (x - 0.5, 16, 10.6), (x + 3.1, 16.6, 11.4), RED if k else BLACK, ALL)
        for j, dx in enumerate((-0.9, 2.7)):
            p.box("cuffia_%d_%d" % (k, j), (x + dx, 13.8, 10.1), (x + dx + 0.8, 16, 11.9), RED if k else BLACK, ALL)
    p.box("scatola", (12.4, 12.8, 9), (16.2, 16.4, 13.4), CARD, SIDES + " up", turn=("y", 11, (14.3, 12.8, 11.2)))
    p.box("scatola_scritta", (12.5, 13.4, 8.6), (16.1, 15.6, 8.8), R(SEGNI, 0, 24, 64, 40), "north", turn=("y", 11, (14.3, 12.8, 11.2)))
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", P)
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (stall,):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
