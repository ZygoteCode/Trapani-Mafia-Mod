#!/usr/bin/env python3
"""
What the feasts of the churches need besides the lights (phase 23): the three cribs that the parishes make in December, with cork, moss and small figures of nobody (a village, the sea, the bread; the
manger is empty until the day), and the string of small flags for the boats and the tables in the street.

    python tools/gen_presepe.py                    draws the textures and writes the drafts (.../block/presepi)
    python tools/blockbench_mcp.py porta presepi   takes them through the MCP: project, checks, exports
"""
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import SIDES
from gen_rifatti import shade, smooth

T = "presepe"
draft.SIZES.update({T: 64, "bandierine": 64})


def textures():
    s = Sheet(64, 64, 8701)
    rng = random.Random(8701)
    for y in range(24):  # cork: brown bark with its cracks; moss
        for x in range(24):
            s.px(x, y, shade(hexc("#8A6242"), 0.8 + rng.random() * 0.35 - (0.25 if (x * 3 + y // 2) % 9 == 0 else 0)))
            s.px(24 + x, y, shade(hexc(rng.choice(("#5E7F3A", "#6F9144", "#4E6E32"))), 0.9 + rng.random() * 0.2))
    smooth(s, 48, 0, 64, 12, "#D9C39A", 1.08, 0.9)
    smooth(s, 48, 12, 64, 24, "#A5553A", 1.1, 0.85)
    for y in range(24):  # the night behind, with its stars
        for x in range(64):
            s.px(x, 24 + y, hexc("#F6E7A8") if rng.random() < 0.02 and y < 16 else shade(hexc("#26365E"), 1.25 - 0.02 * y))
    for k, c in enumerate(("#8C3B33", "#3E5F86", "#C49A3E", "#5F7A4A", "#D8CDB6", "#6B4A7A", "#E2B48C", "#3A3430")):  # the cloth of the figures, a face, dark
        smooth(s, k * 8, 48, k * 8 + 8, 56, c, 1.12, 0.86)
    smooth(s, 0, 56, 16, 64, "#4F8FB0", 1.2, 0.9)
    smooth(s, 16, 56, 32, 64, "#FFD98A")
    smooth(s, 32, 56, 48, 64, "#D8A24E", 1.1, 0.9)
    smooth(s, 48, 56, 64, 64, "#F1EDE2")
    s.save(T)
    s = Sheet(64, 64, 8702)
    for k, c in enumerate(("#D8433B", "#F2B632", "#3F8AC2", "#58A65C", "#F4F1E8", "#E07F2F", "#7A5B9A", "#D8433B")):
        for y in range(16):
            for x in range(8):
                edge = abs(x - 3.5) <= 4 - y * 0.27
                s.px(k * 8 + x, y, shade(hexc(c), 1.06 - 0.01 * y) if edge else (0, 0, 0, 0))
    smooth(s, 0, 16, 16, 24, "#E8E2D2")
    s.save("bandierine")


def region(name):
    at = {"cork": (0, 0, 24, 24, True), "moss": (24, 0, 48, 24, True), "wall": (48, 0, 64, 12), "roof": (48, 12, 64, 24), "sky": (0, 24, 64, 48), "water": (0, 56, 16, 64), "lamp": (16, 56, 32, 64), "straw": (32, 56, 48, 64),
          "white": (48, 56, 64, 64)}
    if name.startswith("c"):
        k = int(name[1]) if name[1].isdigit() else None
        if k is not None:
            return R(T, k * 8, 48, k * 8 + 8, 56)
    a = at[name]
    return R(T, *a)


def figure(p, k, x, z, cloth, y, tall=2.6, hold=None):
    """A small figure without a face: the cloth, the head, what it carries."""
    p.box("figura_%s" % k, (x, y, z), (x + 1.1, y + tall, z + 0.9), region("c%d" % cloth), SIDES + " up")
    p.box("testa_%s" % k, (x + 0.15, y + tall, z + 0.05), (x + 0.95, y + tall + 0.8, z + 0.85), region("c6"), SIDES + " up")
    if hold:
        p.box("porta_%s" % k, (x - 0.5, y + tall * 0.55, z - 0.3), (x + 1.6, y + tall * 0.55 + 0.7, z + 0.2), region(hold), ALL)


def crib(kind):
    p = Piece("presepe_" + kind, T)
    p.box("tavola", (0.3, 0, 1.5), (31.7, 6, 15.5), region("roof"), SIDES, )
    p.box("muschio", (0.3, 6, 1.5), (31.7, 6.8, 15.5), region("moss"), SIDES + " up")
    p.box("notte", (0.6, 6.8, 15.1), (31.4, 22, 15.4), region("sky"), ALL)
    # the hut of cork in the middle, open to the front, a lamp inside
    p.box("grotta_a", (11, 6.8, 8), (12.6, 14, 14), region("cork"), SIDES)
    p.box("grotta_b", (19.4, 6.8, 8), (21, 14, 14), region("cork"), SIDES)
    p.box("grotta_dietro", (12.6, 6.8, 13), (19.4, 14, 14), region("cork"), "north up")
    p.box("tetto", (10, 13.6, 7), (22, 15.4, 14.6), region("cork"), ALL, turn=("x", 6, (16, 14, 11)))
    p.box("lume", (15.6, 12.4, 10), (16.4, 13.4, 10.8), region("lamp"), ALL)
    p.box("mangiatoia", (14.8, 6.8, 9), (17.2, 8, 10.6), region("straw"), SIDES + " up")
    figure(p, "a", 12.9, 10, 1, 6.8)
    figure(p, "b", 18, 10, 0, 6.8, 3.0)
    p.box("collina_a", (1, 6.8, 9.6), (9, 9.4, 15), region("moss"), SIDES + " up")
    p.box("collina_b", (23, 6.8, 10.4), (31, 10.6, 15), region("moss"), SIDES + " up")
    if kind == "paese":
        for k, (x, y, z, w, h) in enumerate(((2, 9.4, 11, 3, 3.4), (5.6, 9.4, 12, 2.6, 4.6), (24, 10.6, 12, 3.2, 3.2), (27.6, 10.6, 11.6, 2.8, 4.2))):
            p.box("casa_%d" % k, (x, y, z), (x + w, y + h, z + 2.4), region("wall"), SIDES)
            p.box("tegole_%d" % k, (x - 0.3, y + h, z - 0.3), (x + w + 0.3, y + h + 0.6, z + 2.7), region("roof"), SIDES + " up")
            p.box("finestra_%d" % k, (x + w * 0.35, y + h * 0.35, z - 0.02), (x + w * 0.65, y + h * 0.7, z), region("lamp"), "north")
        figure(p, "c", 5, 4, 3, 6.8, hold="straw")
        figure(p, "d", 24, 5, 2, 6.8)
        figure(p, "e", 27, 7, 5, 6.8, hold="c4")
    elif kind == "mare":
        p.box("acqua", (1, 6.8, 2), (12, 7, 8.6), region("water"), "up north")
        p.box("barca", (4, 7, 4), (9, 8, 6), region("c1"), SIDES + " up")
        p.box("albero", (6.3, 8, 4.8), (6.7, 12.4, 5.2), region("c7"), SIDES)
        p.box("vela", (6.7, 8.8, 5), (9.2, 12, 5.02), region("white"), "north south")
        figure(p, "c", 4.8, 4.5, 3, 8, 1.8)
        figure(p, "d", 24, 5, 1, 6.8, hold="water")
        figure(p, "e", 27.4, 6.4, 0, 6.8, hold="c4")
        p.box("rete", (22, 6.8, 3), (26, 7.2, 4.2), region("c7"), SIDES + " up")
        for k, x in enumerate((24.6, 28)):
            p.box("saline_%d" % k, (x, 10.6, 12), (x + 2, 12.4, 14), region("white"), SIDES + " up")
    else:
        p.box("forno", (3, 9.4, 10.6), (7.4, 13, 14.4), region("wall"), SIDES + " up")
        p.box("bocca", (4.3, 9.9, 10.55), (6.1, 11.4, 10.6), region("lamp"), "north")
        p.box("comignolo", (6, 13, 12.6), (7, 14.8, 13.6), region("roof"), SIDES + " up")
        for k in range(4):
            p.box("pane_%d" % k, (23.6 + k * 1.7, 7.6, 4 + k % 2 * 0.7), (24.8 + k * 1.7, 8.3, 5 + k % 2 * 0.7), region("straw"), SIDES + " up")
        p.box("banco", (23, 6.8, 3.6), (30.6, 7.6, 6.2), region("c7"), SIDES + " up")
        figure(p, "c", 26, 7, 4, 6.8, 2.8, "straw")
        figure(p, "d", 5, 4.6, 2, 6.8, hold="straw")
        figure(p, "e", 8.4, 5.6, 5, 6.8)
        p.box("grano", (24, 10.6, 11.4), (29.6, 12.4, 14), region("straw"), SIDES + " up")
    p.write()


def flags():
    p = Piece("bandierine", "bandierine", ao=False)
    p.box("filo", (0, 13.4, 7.95), (16, 13.6, 8.05), R("bandierine", 0, 16, 16, 24), "north south up")
    for k in range(5):
        p.box("bandiera_%d" % k, (0.4 + k * 3.15, 8.6, 8), (3 + k * 3.15, 13.4, 8.01), R("bandierine", k * 8, 0, k * 8 + 8, 16), "north south", turn=("x", (-6, 5, -3, 7, -5)[k], (8, 13.4, 8)))
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "presepi")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for one in ("paese", "mare", "pane"):
        crib(one)
    flags()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
