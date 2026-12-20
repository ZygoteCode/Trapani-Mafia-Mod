#!/usr/bin/env python3
"""
The sign of a warehouse for rent in the industrial zone (phase 19 [UL-30]): a white board two blocks wide on two grey posts, «AFFITTO» in red letters and the
blue line of the regional agency of the industrial areas under it; no telephone number. Textures and first drafts as tools/gen_carburante.py does.

    python tools/gen_industria.py                    draws the textures and writes the draft (.../block/industria)
    python tools/blockbench_mcp.py porta industria   takes it through the MCP: project, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "industria")
TEXTURES = ("tabella_affitto", "palo_grigio_chiaro")
draft.SIZES["tabella_affitto"] = 32
draft.SIZES["palo_grigio_chiaro"] = 16
FONT = {"A": "010101111101101", "F": "111100110100100", "I": "111010010010111", "T": "111010010010010", "O": "111101101101111"}


def textures():
    a = Sheet(32, 32, 4960)  # the board: white, red letters, the blue line
    for y in range(32):
        for x in range(32):
            a.px(x, y, hexc("#F4F2EC") if 1 <= x <= 30 and 1 <= y <= 30 else hexc("#9A9EA2"))
    word = "AFFITTO"
    left = (32 - (len(word) * 4 - 1)) // 2
    for k, ch in enumerate(word):
        for i, bit in enumerate(FONT[ch]):
            if bit == "1":
                for dy in (0, 1):
                    a.px(left + k * 4 + i % 3, 8 + (i // 3) * 2 + dy, hexc("#C0281E"))
    for x in range(4, 28):
        a.px(x, 22, hexc("#2E5FA8"))
        a.px(x, 23, hexc("#2E5FA8"))
    for x in range(8, 24, 3):
        a.px(x, 26, hexc("#7A8088"))
        a.px(x + 1, 26, hexc("#7A8088"))
    a.save("tabella_affitto")
    b = Sheet(16, 16, 4961)
    for y in range(16):
        for x in range(16):
            b.px(x, y, shade(hexc("#A4A8AC"), 1.0 + b.rng.uniform(-0.04, 0.04)))
    b.save("palo_grigio_chiaro")


BOARD, POLE = R("tabella_affitto", 0, 0, 32, 32, False), R("palo_grigio_chiaro", 0, 0, 16, 16, True)


def sign():
    p = Piece("cartello_affitto", "tabella_affitto", "palo_grigio_chiaro", ao=False)
    p.box("palo_sinistro", (2, 0, 7), (3.5, 14, 8.5), POLE, ALL)
    p.box("palo_destro", (28.5, 0, 7), (30, 14, 8.5), POLE, ALL)
    p.box("tabella", (1, 13, 6.5), (31, 29, 7.5), BOARD, "north south")
    p.box("bordo", (1, 13, 7.5), (31, 29, 7.6), POLE, "south")
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    sign()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
