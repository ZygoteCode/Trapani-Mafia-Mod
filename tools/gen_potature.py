#!/usr/bin/env python3
"""
What the pruning leaves at the foot of a tree (phase 19 [UL-35]): the heap of cut branches, the thick ones sawn short, the thin ones with their leaves
still green, which the crew of the public gardens collects before evening. Textures and first drafts as tools/gen_cumuli.py does.

    python tools/gen_potature.py                    draws the textures and writes the draft (.../block/potature)
    python tools/blockbench_mcp.py porta potature   takes it through the MCP: project, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "potature")
TEXTURES = ("ramo_corteccia", "ramo_taglio", "fogliame_potato")
for texture in TEXTURES:
    draft.SIZES[texture] = 16


def textures():
    a = Sheet(16, 16, 4610)  # bark, along the branch
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(hexc("#6B5038"), (0.86 if (y + x // 5) % 4 == 0 else 1.0) * (1 + a.rng.uniform(-0.05, 0.05))))
    a.save("ramo_corteccia")
    b = Sheet(16, 16, 4611)  # the fresh cut, its rings
    for y in range(16):
        for x in range(16):
            r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            b.px(x, y, hexc("#5E4630") if r > 6.5 else shade(hexc("#D9C49A"), 0.92 if int(r) % 2 else 1.0))
    b.save("ramo_taglio")
    c = Sheet(16, 16, 4612)  # leaves still green, the gaps between them
    for y in range(16):
        for x in range(16):
            k = c.rng.random()
            c.px(x, y, shade(hexc("#3F6E35"), 0.75 + 0.5 * k) if k > 0.18 else hexc("#2D3A22"))
    c.save("fogliame_potato")


BARK, CUT, LEAVES = R("ramo_corteccia", 0, 0, 16, 16, True), R("ramo_taglio", 0, 0, 16, 16, False), R("fogliame_potato", 0, 0, 16, 16, True)


def heap():
    p = Piece("rami_potati", "ramo_corteccia", "ramo_taglio", "fogliame_potato", ao=False)
    for k, (x, z, length, turn, y) in enumerate(((1, 4, 14, 12, 3.4), (2, 9, 13, -18, 3.0), (3, 2, 11, 40, 4.4), (1, 12, 12, -6, 0))):
        p.box("ramo_%d" % k, (x, y, z), (x + length, y + 1.8, z + 1.8), BARK, "north south up down", {"east": CUT, "west": CUT}, turn=("y", turn, (x + length / 2, y, z + 0.9)))
    p.box("frasche_a", (0.5, 0, 0.5), (7.5, 3.4, 7.5), LEAVES, ALL, turn=("y", 20, (4, 0, 4)))
    p.box("frasche_b", (8, 0, 7.5), (15, 3, 14.5), LEAVES, ALL, turn=("y", -15, (11.5, 0, 11)))
    p.box("frasche_c", (4.5, 2, 6), (10.5, 4.2, 11), LEAVES, ALL)
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    heap()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
