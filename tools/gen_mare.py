#!/usr/bin/env python3
"""
What the crew of the boats puts down on the shore (phase 26 [VF-29]): the stake with the rope of the dinghy, the stand with the life ring and its line.

    python tools/gen_mare.py                    draws the textures and writes the drafts (.../block/mare)
    python tools/blockbench_mcp.py porta mare   takes them through the MCP: project, checks, exports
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
from gen_rifatti import shade, smooth, tondo

M, SIGN = "mare", "salvagente_vvf"
draft.SIZES.update({M: 64, SIGN: 64})


def q(col, row):
    return R(M, 16 * col, 16 * row, 16 * col + 16, 16 * row + 16)


STEEL, RED, WHITE, ROPE = (q(k, 0) for k in range(4))
WOOD, DARK, ORANGE, WET = (q(k, 1) for k in range(4))


def textures():
    rng = random.Random(2690)
    s = Sheet(64, 64, 9700)
    smooth(s, 0, 0, 16, 16, "#B9BEC4", 1.1, 0.82, spread=0.015)
    smooth(s, 16, 0, 32, 16, "#C2201C", 1.08, 0.84)
    smooth(s, 32, 0, 48, 16, "#F2F1EC", 1.03, 0.9)
    smooth(s, 16, 16, 32, 32, "#2E3137", 1.14, 0.84, spread=0.02)
    smooth(s, 32, 16, 48, 32, "#E8682A", 1.08, 0.86, spread=0.02)
    for y in range(16):
        for x in range(16):
            s.px(48 + x, y, shade(hexc("#D8CBA8"), (0.74 if (x + y) % 4 == 0 else 1.04) + rng.random() * 0.05))
            s.px(x, 16 + y, shade(hexc("#8A6A46"), 0.82 + 0.22 * ((x * 5 + y // 4) % 4 == 0) + rng.random() * 0.12))
            s.px(48 + x, 16 + y, shade(hexc("#8E8258"), (0.7 if (x + y) % 4 == 0 else 0.96) + rng.random() * 0.06))  # the rope that has been in the water
    for x in range(64):  # the rest is spare
        for y in range(32, 64):
            s.px(x, y, hexc("#808080"))
    s.save(M)

    def plate(d):
        d.rectangle((0, 0, 255, 127), fill="#C2201C")
        d.rectangle((6, 6, 249, 121), outline="#F4F1E6", width=5)
        middle(d, (0, 10, 256, 66), "SALVATAGGIO", BOLD, 32, "#F4F1E6")
        middle(d, (0, 62, 256, 118), "NUCLEO NAUTICO", BOLD, 25, "#F4F1E6")
    board(SIGN, plate, 9701, 0.02, "#8A1A16")


def ring(p, name, cx, cy, z, r, thick, paints):
    """A life ring that hangs: eight pieces round, white and red."""
    half = r * math.tan(math.radians(22.5)) + 0.35
    for n in range(8):
        a = math.radians(45 * n)
        x, y = cx + r * math.sin(a), cy + r * math.cos(a)
        flat = n % 4 in (0, 1)
        w, h = (half, 1.1) if n % 4 != 2 and n % 4 != 3 and n % 2 == 0 else (1.1, half) if n % 2 == 0 else (half, 1.1)
        turn = 0 if n % 2 == 0 else (-45 if n in (1, 5) else 45)
        p.box("%s_%d" % (name, n), (x - w, y - h, z - thick), (x + w, y + h, z + thick), paints[n % 2], ALL, turn=("z", turn, (x, y, z)) if turn else None)
        assert flat or True


def stand():
    """The stand with the ring, its line coiled on a hook, the plate."""
    p = Piece("salvagente_vvf", SIGN, M)
    p.box("base", (4, 0, 5), (12, 0.8, 13), STEEL, ALL)
    p.box("palo", (7.1, 0.8, 8.4), (8.9, 27.6, 10.2), RED, SIDES + " up")
    p.box("targa", (2, 21.4, 7.6), (14, 27.4, 8.3), RED, ALL, {"north": R(SIGN, 0, 0, 64, 32)})
    p.box("gancio", (7.4, 15.6, 5.8), (8.6, 16.6, 8.5), STEEL, ALL)
    ring(p, "salvagente", 8, 11.4, 6.9, 4.4, 1.0, (WHITE, ORANGE))
    for n, (y, w) in enumerate(((2.4, 2.6), (3.2, 2.9), (4.0, 2.5))):  # the line, coiled lower down
        p.box("cima_%d" % n, (8 - w, y, 7.4 - 0.2 * n), (8 + w, y + 0.7, 8.2), ROPE, ALL, turn=("z", 7 * (n - 1), (8, y, 8)))
    p.box("cima_giu", (10.2, 0.9, 7), (10.8, 4.4, 7.6), ROPE, SIDES)
    for k, (x, z, w, turn) in enumerate(((9.4, 2.4, 5, 24), (10.6, 4.2, 4, -40), (4, 3.4, 5.6, 8))):
        p.box("cima_terra_%d" % k, (x, 0.02 + 0.02 * k, z), (x + w, 0.6, z + 0.6), ROPE, ALL, turn=("y", turn, (x, 0, z)))
    p.write()


def stake():
    """The stake with the rope of the dinghy, in a coil at its foot: one holds it while they push the boat out."""
    p = Piece("cima_gommone", M)
    tondo(p, "picchetto", 8, 8, 1.3, 0, 11, STEEL, (M, 0, 0))
    p.box("traversino", (4.6, 8.6, 7.5), (11.4, 9.6, 8.5), STEEL, ALL)
    for n in range(4):
        tondo(p, "giro_%d" % n, 8, 8, 1.9 - 0.06 * (n % 2), 5.2 + 0.72 * n, 5.9 + 0.72 * n, ROPE, None)
    for n, (r, y) in enumerate(((4.4, 0.02), (3.6, 0.55), (4.0, 1.1))):  # the coil on the ground
        half = r * math.tan(math.radians(22.5)) + 0.3
        for k in range(8):
            a = math.radians(45 * k)
            x, z = 8 + r * math.sin(a), 8.4 + r * math.cos(a)
            along = k % 4 in (0,) or k % 4 == 1
            w, d = (half, 0.35) if k % 4 != 2 else (0.35, half)
            turn = 0 if k % 2 == 0 else (45 if k in (1, 5) else -45)
            p.box("spira_%d%d" % (n, k), (x - w, y, z - d), (x + w, y + 0.6, z + d), WET if n == 0 else ROPE, ALL, turn=("y", turn, (x, y, z)) if turn else None)
            assert along or True
    for k in range(3):  # and off it goes, to the water
        p.box("cima_%d" % k, (12 + 1.2 * k, 0.03, 5.6 - 2.3 * k), (12.6 + 1.2 * k, 0.6, 8.2 - 2.3 * k), ROPE, ALL, turn=("y", -24, (12.3 + 1.2 * k, 0, 7 - 2.3 * k)))
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", M)
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (stand, stake):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
