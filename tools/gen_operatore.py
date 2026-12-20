#!/usr/bin/env python3
"""
The bin with the yellow sticker (phase 19 [UL-3]): the same bin of the door-to-door collection as tools/gen_strada.py draws it, with the sticker the crew
leaves on a bin put out on the wrong evening — yellow, a black border, an exclamation mark, no words — on its front and across its lid. In the five
colours of the bins (paints of the catalogue: the block is mastello_adesivo_<colour>). Textures and first drafts as tools/gen_cumuli.py does.

    python tools/gen_operatore.py                      draws the sticker and writes the draft (.../block/operatore)
    python tools/blockbench_mcp.py porta operatore     takes it through the MCP: project, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, SIDES, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "operatore")
S = "strada"
draft.SIZES.update({"strada": (128, 64), "mastello_marrone": (32, 16), "adesivo_giallo": 16})
DARK = R(S, 16, 0, 32, 16, True)


def textures():
    a = Sheet(16, 16, 4310)  # the sticker: yellow, a black rim, the exclamation mark
    yellow, black = hexc("#F2C518"), hexc("#1E1E20")
    for y in range(16):
        for x in range(16):
            rim = x == 0 or y == 0 or x == 15 or y == 15
            a.px(x, y, black if rim else shade(yellow, 1.0 + a.rng.uniform(-0.03, 0.03)))
    for y in range(3, 10):
        for x in (7, 8):
            a.px(x, y, black)
    for y in (11, 12):
        for x in (7, 8):
            a.px(x, y, black)
    a.save("adesivo_giallo")


STICKER = R("adesivo_giallo", 0, 0, 16, 16, False)


def bin_with_sticker():
    c = "mastello_marrone"
    p = Piece("mastello_adesivo", c, S, "adesivo_giallo", ao=False)
    p.box("secchio", (5.2, 0, 5.4), (10.8, 8, 10.4), R(c, 10, 0, 20, 14), SIDES, {"north": R(c, 0, 0, 10, 14)})
    p.box("coperchio", (4.8, 8, 4.8), (11.2, 9, 10.8), R(c, 20, 0, 32, 12), ALL)
    p.box("manico", (4.9, 4.4, 4.9), (11.1, 5.2, 5.3), DARK, "north up down east west")
    # the sticker on the front, under the handle, and the strip across the lid that one cannot miss lifting it
    p.box("adesivo", (6.1, 1.2, 5.28), (9.9, 4.2, 5.4), STICKER, "north")
    p.box("adesivo_coperchio", (6.6, 9, 4.75), (9.4, 9.06, 10.85), STICKER, "up north south")
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    bin_with_sticker()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
