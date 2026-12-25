#!/usr/bin/env python3
"""
Before the doors and along the quays (leftovers of the fifteenth phase): the curtain of beads that hangs before the open doors in summer, hanging and tied to a side, and the fishing rod that fishes by itself
while its owner talks. Here there are their boxes; what one sees near is made of free faces (tools/gen_facce.py).

    python tools/gen_usci.py                       draws the textures and writes the drafts (.../block/usci)
    python tools/blockbench_mcp.py porta usci      takes them through the MCP: project, checks, exports
"""
import os

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R, SIDES
from gen_interni_textures import Sheet
from gen_rifatti import shade, smooth

N = "usci"
draft.SIZES.update({N: 64})

BEADS, WOOD, STEEL, RED = R(N, 0, 0, 32, 62), R(N, 32, 0, 48, 16), R(N, 48, 0, 64, 16), R(N, 32, 16, 48, 32)
CORK, FISH, PLASTIC = R(N, 48, 16, 64, 32), R(N, 32, 32, 48, 48), R(N, 48, 32, 64, 48)


def grano(i, j):
    """The bead of a string, by its string and its row: amber and green lozenges on white."""
    k, r = i // 2, j // 2
    a = abs((k * 2 + 1) % 16 - 8) + abs(r % 16 - 8)
    return "#B5651D" if a < 4 else "#F2E2B8" if a < 7 else "#3E7D4C" if a < 9 else "#EFE9DA"


def textures():
    s = Sheet(64, 64, 8207)
    for j in range(62):  # sixteen strings: a column of beads and one of air
        for i in range(0, 32, 2):
            s.px(i, j, shade(hexc(grano(i, j)), 1.08 if j % 2 == 0 else 0.84))
    smooth(s, 32, 0, 48, 16, "#8A5E34", 1.12, 0.84)
    smooth(s, 48, 0, 64, 16, "#A9B0B4", 1.15, 0.82)
    smooth(s, 32, 16, 48, 32, "#B7342C", 1.12, 0.86)
    smooth(s, 48, 16, 64, 32, "#C98A4E", 1.12, 0.86)
    smooth(s, 32, 32, 48, 48, "#8FA6B4", 1.2, 0.8)
    smooth(s, 48, 32, 64, 48, "#2F6DB5", 1.12, 0.84)
    s.save(N)


def curtain():
    p = Piece("tenda_perline", N)
    p.box("stecca", (0.4, 30.6, 14.6), (15.6, 31.6, 15.8), WOOD, ALL)
    p.box("fili", (0.5, 0.6, 15), (15.5, 30.6, 15), BEADS, "north south")
    p.write()
    p = Piece("tenda_perline_aperta", N)
    p.box("stecca", (0.4, 30.6, 14.6), (15.6, 31.6, 15.8), WOOD, ALL)
    p.box("fili", (0.6, 16, 15), (8.4, 30.6, 15), BEADS, "north south")
    p.box("fascio", (0.6, 0.8, 14.8), (3.2, 16, 15.6), BEADS, SIDES)
    p.box("laccio", (0.4, 15.4, 14.6), (3.4, 16.4, 15.8), RED, ALL)
    p.write()


def rod():
    p = Piece("canna_riposo", N)
    p.box("forcella", (7.5, 0, 6), (8.5, 9, 7), WOOD, SIDES + " up", turn=("x", -12, (8, 0, 6.5)))
    p.box("canna", (7.6, 1, -15.4), (8.4, 1.8, 13), CORK, ALL, turn=("x", 40, (8, 1.4, 13)))
    p.box("mulinello", (7, 2, 9.6), (9, 4, 11.4), STEEL, ALL)
    p.box("secchio", (11, 0, 9), (15.4, 5, 13.4), PLASTIC, SIDES)
    p.box("acqua", (11.2, 3.6, 9.2), (15.2, 3.6, 13.2), FISH, "up")
    p.write()


def main():
    textures()
    draft.OUT = os.path.join(PACK, "models", "block", N)
    os.makedirs(draft.OUT, exist_ok=True)
    curtain()
    rod()


if __name__ == "__main__":
    main()
