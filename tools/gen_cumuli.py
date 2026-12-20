#!/usr/bin/env python3
"""
What is left where it should not be (phase 19 [UL-4]): the black bag tied at the top, put out on the wrong day; three of them in a heap; the bulky
things abandoned at a corner of the outskirts — a mattress folded against an old small fridge and a broken chair; and the sign of the Polizia Municipale on
its pole, white with the red border and the bag crossed out, no words to read. Textures and first drafts as tools/gen_traslochi.py does; the pieces stand
on the ground of their block.

    python tools/gen_cumuli.py                      draws the textures and writes the drafts (.../block/cumuli)
    python tools/blockbench_mcp.py porta cumuli     takes them through the MCP: projects, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "cumuli")
TEXTURES = ("sacco_plastica", "materasso_vecchio", "frigo_vecchio", "legno_sedia", "cartello_divieto", "palo_zincato")
for texture in TEXTURES:
    draft.SIZES[texture] = 16


def textures():
    a = Sheet(16, 16, 4210)  # black plastic, the creases catching the light
    for y in range(16):
        for x in range(16):
            crease = 1.5 if (x * 3 + y * 2) % 11 == 0 else 1.25 if (x + y * 3) % 13 == 0 else 1.0
            a.px(x, y, shade(hexc("#24262A"), crease * (1 + a.rng.uniform(-0.05, 0.05))))
    a.save("sacco_plastica")

    b = Sheet(16, 16, 4211)  # an old mattress: the ticking with its stripes, a stain or two
    for y in range(16):
        for x in range(16):
            stripe = hexc("#8FA6B8") if x % 4 == 0 else hexc("#D9D4C6")
            b.px(x, y, shade(stripe, 0.92 if (x - 5) ** 2 + (y - 9) ** 2 < 7 else 1.0 + b.rng.uniform(-0.03, 0.03)))
    for x in range(16):
        b.px(x, 0, shade(hexc("#B9B2A2"), 1.0))
        b.px(x, 15, shade(hexc("#B9B2A2"), 0.9))
    b.save("materasso_vecchio")

    c = Sheet(16, 16, 4212)  # the old fridge: yellowed white, the line of the door, a little rust
    for y in range(16):
        for x in range(16):
            c.px(x, y, shade(hexc("#E3DCC6"), 1.0 + c.rng.uniform(-0.03, 0.03)))
    for x in range(16):
        c.px(x, 6, shade(hexc("#9E9684"), 1.0))
    for y in range(8, 13):
        c.px(13, y, shade(hexc("#8E8A80"), 1.0))
    for _ in range(9):
        x, y = c.rng.randrange(16), c.rng.randrange(12, 16)
        c.px(x, y, shade(hexc("#9A5A32"), 1.0))
    c.save("frigo_vecchio")

    d = Sheet(16, 16, 4213)
    d.wood(0, 0, 16, 16, "#7A5230", along="y")
    d.save("legno_sedia")

    e = Sheet(16, 16, 4214)  # the sign: white, the red border, a bag crossed out
    for y in range(16):
        for x in range(16):
            border = x < 1 or y < 1 or x > 14 or y > 14
            e.px(x, y, hexc("#C8302C") if border else hexc("#F4F2EC"))
    for y in range(6, 12):  # the bag
        for x in range(5, 11):
            if abs(x - 7.5) <= 2.6 - abs(y - 9) * 0.3:
                e.px(x, y, hexc("#2A2C30"))
    e.px(7, 5, hexc("#2A2C30")); e.px(8, 5, hexc("#2A2C30"))
    for k in range(3, 13):  # the stroke across
        e.px(k, k, hexc("#C8302C"))
        e.px(k + 1, k, hexc("#C8302C"))
    e.save("cartello_divieto")

    f = Sheet(16, 16, 4215)  # the pole, galvanised
    for y in range(16):
        for x in range(16):
            f.px(x, y, shade(hexc("#A9AFB4"), 1.0 + 0.04 * math.sin(x * 1.7) + f.rng.uniform(-0.02, 0.02)))
    f.save("palo_zincato")


BAG, MATTRESS, FRIDGE, WOOD, SIGN, POLE = (R(t, 0, 0, 16, 16, True) for t in TEXTURES)
SIGN = R("cartello_divieto", 0, 0, 16, 16, False)  # the whole picture on the plate, not a corner of it


def bag(p, name, x, z, w, h, turn=0):
    """A bag: the body, round at the shoulders, and the knot."""
    p.box(name, (x, 0, z), (x + w, h, z + w), BAG, ALL, turn=("y", turn, (x + w / 2, 0, z + w / 2)))
    p.box(name + "_spalle", (x + 0.8, h, z + 0.8), (x + w - 0.8, h + 1.2, z + w - 0.8), BAG, ALL, turn=("y", turn, (x + w / 2, 0, z + w / 2)))
    p.box(name + "_nodo", (x + w / 2 - 0.8, h + 1.2, z + w / 2 - 0.8), (x + w / 2 + 0.8, h + 2.6, z + w / 2 + 0.8), BAG, ALL, turn=("y", turn + 20, (x + w / 2, 0, z + w / 2)))


def one_bag():
    p = Piece("sacco_nero", "sacco_plastica", ao=False)
    bag(p, "sacco", 4.5, 4.5, 7, 7, 12)
    p.write()


def three_bags():
    p = Piece("sacchi_neri", "sacco_plastica", ao=False)
    bag(p, "sacco_a", 1, 1.5, 7, 7, -10)
    bag(p, "sacco_b", 8, 2, 6.5, 6, 18)
    bag(p, "sacco_c", 4, 8, 7, 6.5, 4)
    p.write()


def bulky():
    p = Piece("ingombranti", "materasso_vecchio", "frigo_vecchio", "legno_sedia", ao=False)
    p.box("frigo", (8, 0, 6), (15, 13, 13), FRIDGE, ALL, turn=("y", -8, (11.5, 0, 9.5)))
    p.box("materasso", (1, 0, 9), (14, 15, 12), MATTRESS, ALL, turn=("x", -16, (7.5, 0, 10.5)))
    p.box("sedia_seduta", (1.5, 4, 2), (6.5, 5, 7), WOOD, ALL, turn=("z", 18, (4, 4.5, 4.5)))
    for k, (x, z) in enumerate(((1.6, 2.1), (5.6, 2.1), (1.6, 6.1))):
        p.box("sedia_gamba_%d" % k, (x, 0, z), (x + 0.8, 4.5, z + 0.8), WOOD, ALL, turn=("z", 18, (4, 4.5, 4.5)))
    p.box("sedia_schienale", (1.5, 5, 6.2), (6.5, 10, 7), WOOD, ALL, turn=("z", 18, (4, 4.5, 4.5)))
    p.write()


def sign():
    p = Piece("cartello_rifiuti", "palo_zincato", "cartello_divieto", ao=False)
    p.box("palo", (7.4, 0, 7.4), (8.6, 30, 8.6), POLE, "north south east west up")
    p.box("tabella", (3, 19, 7), (13, 29, 7.6), SIGN, ALL, {"east": POLE, "west": POLE, "up": POLE, "down": POLE})
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    one_bag()
    three_bags()
    bulky()
    sign()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
