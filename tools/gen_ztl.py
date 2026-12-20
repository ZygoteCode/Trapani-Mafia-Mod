#!/usr/bin/env python3
"""
The gate of the limited traffic zone of the old town (phase 19 [UL-26]): a grey pole with the round sign of the restricted access (white, the red ring),
the panel under it with the camera drawn on it, the camera itself on an arm at the top, looking at the street, and the red light of the gate at work.
No words. Textures and first drafts as tools/gen_cumuli.py does; two blocks high.

    python tools/gen_ztl.py                         draws the textures and writes the draft (.../block/ztl)
    python tools/blockbench_mcp.py porta ztl        takes it through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "ztl")
TEXTURES = ("ztl_tondo", "ztl_pannello", "palo_grigio", "telecamera_varco", "luce_varco")
for texture in TEXTURES:
    draft.SIZES[texture] = 16


def textures():
    a = Sheet(16, 16, 4810)
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            a.px(x, y, hexc("#8E959A") if r > 7.9 else hexc("#C8302C") if r > 6.0 else hexc("#F4F2EC"))
    a.save("ztl_tondo")
    b = Sheet(16, 16, 4811)  # the panel: the camera drawn, its lens
    for y in range(16):
        for x in range(16):
            b.px(x, y, hexc("#1E1E20") if x in (0, 15) or y in (0, 15) else hexc("#F4F2EC"))
    for y in range(6, 11):
        for x in range(3, 11):
            b.px(x, y, hexc("#1E1E20"))
    for y in range(7, 10):
        for x in range(11, 13):
            b.px(x, y, hexc("#1E1E20"))
    b.px(6, 8, hexc("#F4F2EC")); b.px(7, 8, hexc("#F4F2EC"))
    b.save("ztl_pannello")
    c = Sheet(16, 16, 4812)
    for y in range(16):
        for x in range(16):
            c.px(x, y, shade(hexc("#7E868C"), 1.0 + 0.04 * math.sin(x * 1.5) + c.rng.uniform(-0.02, 0.02)))
    c.save("palo_grigio")
    d = Sheet(16, 16, 4813)
    for y in range(16):
        for x in range(16):
            d.px(x, y, shade(hexc("#D9DCDE"), 1.0 + d.rng.uniform(-0.03, 0.03)))
    for y in range(5, 11):
        for x in range(5, 11):
            d.px(x, y, hexc("#202428") if math.hypot(x - 7.5, y - 7.5) < 3 else d.img.getpixel((x, y))[:3])
    d.save("telecamera_varco")
    e = Sheet(16, 16, 4814)
    for y in range(16):
        for x in range(16):
            e.px(x, y, shade(hexc("#E8382F"), 0.8 + 0.4 * max(0.0, 1 - math.hypot(x - 7.5, y - 7.5) / 8)))
    e.save("luce_varco")


SIGN, PANEL, POLE, CAMERA, LIGHT = (R(t, 0, 0, 16, 16, t == "palo_grigio") for t in TEXTURES)
POLE = R("palo_grigio", 0, 0, 16, 16, True)


def gate():
    p = Piece("varco_ztl", "palo_grigio", "ztl_tondo", "ztl_pannello", "telecamera_varco", "luce_varco", ao=False)
    p.box("base", (6, 0, 6), (10, 1, 10), POLE, ALL)
    p.box("palo", (7.3, 1, 7.3), (8.7, 30, 8.7), POLE, "north south east west up")
    p.box("tondo", (3.5, 19, 6.8), (12.5, 28, 7.3), SIGN, "north", {"south": POLE, "east": POLE, "west": POLE, "up": POLE, "down": POLE})
    p.box("pannello", (4, 12.5, 6.8), (12, 18.5, 7.3), PANEL, "north", {"south": POLE, "east": POLE, "west": POLE, "up": POLE, "down": POLE})
    p.box("braccio", (7.4, 29, 2), (8.6, 30, 8), POLE, ALL)
    p.box("telecamera", (6.2, 27, 0.5), (9.8, 29.4, 5), CAMERA, ALL)
    p.box("luce", (9, 9.5, 6.6), (11, 11.5, 7.3), LIGHT, ALL)
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    gate()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
