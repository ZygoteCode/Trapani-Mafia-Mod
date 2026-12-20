#!/usr/bin/env python3
"""
The temporary no-parking sign of the street cleaning (phase 19 [UL-34]): the round sign — red ring, blue field, the red bar across — and under it the
white panel with the little sweeper drawn on it, on a short pole stuck in its ballast base, as the crews put them out the evening before. No words to
read. Textures and first drafts as tools/gen_cumuli.py does; two blocks high.

    python tools/gen_pulizia.py                     draws the textures and writes the draft (.../block/pulizia)
    python tools/blockbench_mcp.py porta pulizia    takes it through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "pulizia")
TEXTURES = ("divieto_tondo", "pannello_pulizia", "palo_zincato", "base_zavorra")
for texture in TEXTURES:
    draft.SIZES[texture] = 16


def textures():
    a = Sheet(16, 16, 4510)  # the no-parking sign: a red ring, the blue field, the red bar
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r > 7.9:
                a.px(x, y, hexc("#9AA2A8"))
            elif r > 6.0:
                a.px(x, y, hexc("#C8302C"))
            else:
                a.px(x, y, hexc("#1F4E9C"))
    for k in range(3, 13):
        for t in (0, 1):
            a.px(k + t, k, hexc("#C8302C"))
    a.save("divieto_tondo")
    b = Sheet(16, 16, 4511)  # the panel with the little sweeper: body, cab, the round brush
    for y in range(16):
        for x in range(16):
            b.px(x, y, hexc("#1E1E20") if x in (0, 15) or y in (0, 15) else hexc("#F4F2EC"))
    for y in range(5, 10):
        for x in range(5, 12):
            b.px(x, y, hexc("#1E1E20"))
    for y in range(3, 6):
        for x in range(3, 6):
            b.px(x, y + 2, hexc("#1E1E20"))
    for x in range(2, 6):
        b.px(x, 11, hexc("#1E1E20"))
    for x in (6, 10):
        b.px(x, 10, hexc("#1E1E20")); b.px(x, 11, hexc("#1E1E20"))
    b.save("pannello_pulizia")
    c = Sheet(16, 16, 4512)
    for y in range(16):
        for x in range(16):
            c.px(x, y, shade(hexc("#A9AFB4"), 1.0 + 0.04 * math.sin(x * 1.7) + c.rng.uniform(-0.02, 0.02)))
    c.save("palo_zincato")
    d = Sheet(16, 16, 4513)  # the ballast: an old tyre filled with concrete
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            d.px(x, y, shade(hexc("#2A2A2C"), 1.0 + d.rng.uniform(-0.06, 0.06)) if r > 4.5 else shade(hexc("#9C978C"), 1.0 + d.rng.uniform(-0.05, 0.05)))
    d.save("base_zavorra")


SIGN, PANEL, POLE, BASE = R("divieto_tondo", 0, 0, 16, 16, False), R("pannello_pulizia", 0, 0, 16, 16, False), R("palo_zincato", 0, 0, 16, 16, True), \
    R("base_zavorra", 0, 0, 16, 16, False)


def sign():
    p = Piece("divieto_pulizia", "palo_zincato", "divieto_tondo", "pannello_pulizia", "base_zavorra", ao=False)
    p.box("base", (3, 0, 3), (13, 3, 13), BASE, ALL)
    p.box("palo", (7.4, 3, 7.4), (8.6, 27, 8.6), POLE, "north south east west up")
    p.box("tondo", (3.5, 18, 7), (12.5, 27, 7.5), SIGN, "north", {"south": POLE, "east": POLE, "west": POLE, "up": POLE, "down": POLE})
    p.box("pannello", (4, 11, 7), (12, 17, 7.5), PANEL, "north", {"south": POLE, "east": POLE, "west": POLE, "up": POLE, "down": POLE})
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    sign()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
