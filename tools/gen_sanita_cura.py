#!/usr/bin/env python3
"""
What stands where one gives and is given a hand (phase 27 [OS-36, OS-38]): the table of who has just given blood, with juice, biscuits and leaflets; the A-board that says that today one can; the sign of the volunteers who take people
to the hospital and back; the box for the offerings, with its slot. The two associations are invented.

    python tools/gen_sanita_cura.py                    draws the textures and writes the drafts (.../block/sanita_cura)
    python tools/blockbench_mcp.py porta sanita_cura   takes them through the MCP: project, checks, exports
"""
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW, middle
from gen_rifatti import shade
from gen_vendere import lettering

M, W = "sanita_cura", "sanita_cura_scritte"
K = 4
draft.SIZES.update({M: 64, W: (64 * K, 48 * K)})
COLOURS = (("CLOTH", "#B8343A"), ("SNOW", "#F2F1EC"), ("STEEL", "#AEB6BC"), ("ORANGE", "#E8942C"), ("GLASS", "#D8E6EA"), ("JUICE", "#E9A53C"), ("BISCUIT", "#D8A860"), ("PLATE", "#F6F5F0"), ("WOOD", "#A87E50"), ("LEAF", "#F0D9D8"), ("AZURE", "#2F7FA8"),
           ("DARK", "#2A2E34"), ("APPLE", "#A8322A"), ("GREEN", "#4E9A58"), ("CLEAR", "#C4DCE2"), ("PAPER", "#FBFAF4"))
AT = {name: R(M, 16 * (k % 4), 16 * (k // 4), 16 * (k % 4) + 16, 16 * (k // 4) + 16) for k, (name, _) in enumerate(COLOURS)}


def drop(d, x, y, r, fill):
    """A drop: round below, pointed above."""
    d.ellipse((x - r, y - r, x + r, y + r), fill=fill)
    d.polygon([(x - r * 0.93, y - r * 0.36), (x + r * 0.93, y - r * 0.36), (x, y - r * 2.3)], fill=fill)


def textures():
    rng = random.Random(2761)
    s = Sheet(64, 64, 9520)
    for k, (name, colour) in enumerate(COLOURS):
        for y in range(16):
            for x in range(16):
                f = 1 + rng.uniform(-0.03, 0.03)
                if name == "CLOTH" and y > 13 or name == "WOOD" and y % 5 == 0:
                    f *= 0.86
                if name == "LEAF" and y in (3, 6, 8, 10, 12) and 2 < x < 13:
                    f *= 0.72
                s.px(16 * (k % 4) + x, 16 * (k // 4) + y, shade(hexc(colour), f))
    s.save(M)
    s = Sheet(64 * K, 48 * K, 9521)

    def board(d, w, h):
        d.rectangle((0, 0, w, h), fill="#FBFAF6"), d.rectangle((0, 0, w, h * 0.17), fill="#B8343A"), d.rectangle((0, h * 0.95, w, h), fill="#B8343A")
        middle(d, (0, 0, w, h * 0.17), "OGGI", BOLD, 104, "#FFFFFF")
        drop(d, w * 0.5, h * 0.44, w * 0.17, "#B8343A")
        middle(d, (0, h * 0.58, w, h * 0.74), "SI DONA", BOLD, 116, "#4A2024"), middle(d, (0, h * 0.74, w, h * 0.84), "ore 8 - 12", NARROW, 84, "#4A2024")
        middle(d, (0, h * 0.84, w, h * 0.95), "Goccia di Trapani", NARROW, 52, "#7A4A4E")
    lettering(s, 0, 0, 24 * K, 32 * K, board)

    def front(d, w, h):
        d.rectangle((0, 0, w, h), fill="#B8343A")
        drop(d, w * 0.09, h * 0.62, h * 0.19, "#FFFFFF")
        middle(d, (w * 0.16, h * 0.08, w, h * 0.6), "GRAZIE", BOLD, 132, "#FFFFFF"), middle(d, (w * 0.16, h * 0.56, w, h * 0.92), "qui ci si riposa dieci minuti", NARROW, 52, "#F6E4E2")
    lettering(s, 24 * K, 0, 32 * K, 13 * K, front)

    def sign(d, w, h):
        d.rectangle((0, 0, w, h), fill="#2F7FA8"), d.rectangle((w * 0.01, h * 0.06, w * 0.99, h * 0.94), outline="#FFFFFF", width=9)
        for k, (y, a, b) in enumerate(((0.34, 0.05, 0.17), (0.5, 0.035, 0.19), (0.66, 0.06, 0.15))):  # three lines of wind
            d.line((w * a, h * y, w * b, h * y), fill="#FFFFFF", width=11)
            d.arc((w * b - h * 0.09, h * y - h * 0.17, w * b + h * 0.09, h * y + 4), 270, 90, fill="#FFFFFF", width=11)
        middle(d, (w * 0.22, h * 0.06, w * 0.99, h * 0.62), "VENTO AMICO", BOLD, 126, "#FFFFFF"), middle(d, (w * 0.22, h * 0.56, w * 0.99, h * 0.94), "volontari per chi deve andare e tornare", NARROW, 50, "#DDEEF4")
    lettering(s, 0, 32 * K, 48 * K, 14 * K, sign)

    def box(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F2F1EC"), d.rectangle((0, 0, w, h * 0.12), fill="#2F7FA8")
        middle(d, (0, h * 0.18, w, h * 0.46), "OFFERTE", BOLD, 92, "#235C7A"), middle(d, (0, h * 0.46, w, h * 0.68), "per il pulmino", NARROW, 74, "#3A4A52"), middle(d, (0, h * 0.68, w, h * 0.9), "e la benzina", NARROW, 74, "#3A4A52")
    lettering(s, 24 * K, 14 * K, 16 * K, 16 * K, box)
    s.save(W)


def pieces():
    p = Piece("banco_donatori", M, W)
    p.box("piano", (0, 14, 1), (32, 15, 15), AT["CLOTH"], ALL)
    p.box("telo", (0, 2, 1), (32, 14, 1.5), AT["CLOTH"], "south east west up down north", {"north": R(W, 24 * K, 0, 56 * K, 13 * K)})
    for k, x in enumerate((0, 31.5)):
        p.box("telo_lato_%d" % k, (x, 2, 1.5), (x + 0.5, 14, 14.6), AT["CLOTH"], ALL)
    for k, (x, z) in enumerate(((1.4, 3), (29.6, 3), (1.4, 13), (29.6, 13))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1, 14, z + 1), AT["STEEL"], ALL)
    # the jug of juice, four glasses, the plate of biscuits, the apples, the leaflets
    p.box("brocca", (4, 15, 5), (8, 21, 9), AT["GLASS"], ALL), p.box("succo", (4.4, 15.2, 4.9), (7.6, 19.4, 9.1), AT["JUICE"], "north south"), p.box("manico", (8, 16.4, 6.4), (9.4, 20, 7.6), AT["GLASS"], ALL)
    for k, (x, z) in enumerate(((11, 4.2), (13.6, 4.4), (11.2, 7), (13.8, 7.2))):
        p.box("bicchiere_%d" % k, (x, 15, z), (x + 1.8, 17.6, z + 1.8), AT["JUICE" if k in (0, 3) else "SNOW"], ALL)
    p.box("piatto", (17.4, 15, 3.6), (23.4, 15.6, 9.6), AT["PLATE"], ALL)
    for k, (x, y, z, a) in enumerate(((18, 15.6, 4.4, 0), (20.6, 15.6, 4.2, 22.5), (18.4, 15.6, 6.8, -22.5), (20.8, 15.6, 7, 0), (19.4, 16.4, 5.6, 22.5))):
        p.box("biscotto_%d" % k, (x, y, z), (x + 2.2, y + 0.8, z + 1.8), AT["BISCUIT"], ALL, turn=("y", a, (x + 1.1, y, z + 0.9)) if a else None)
    for k, (x, z) in enumerate(((25.4, 9.4), (27.6, 10.2), (26.2, 11.8))):
        p.box("mela_%d" % k, (x, 15, z), (x + 1.8, 16.8, z + 1.8), AT["APPLE"], ALL), p.box("picciolo_%d" % k, (x + 0.8, 16.8, z + 0.8), (x + 1.1, 17.5, z + 1.1), AT["GREEN"], ALL)
    for k in range(3):
        p.box("opuscoli_%d" % k, (25, 15 + k * 0.5, 3.4 + k * 0.2), (28.6, 15.5 + k * 0.5, 7.6 + k * 0.2), AT["LEAF"], ALL)
    p.write()

    p = Piece("cartello_donatori", M, W)
    for k, (z, turn, side) in enumerate(((5.2, 10, "north"), (10, -10, "south"))):
        p.box("tavola_%d" % k, (2, 0.6, z), (14, 16.4, z + 0.8), AT["WOOD"], "south north east west up down", {side: R(W, 0, 0, 24 * K, 32 * K)}, turn=("x", turn, (8, 16, 8)))
    p.box("cerniera", (3, 15.4, 5.5), (13, 16.2, 10.5), AT["STEEL"], ALL)
    p.write()

    p = Piece("insegna_vento_amico", M, W)
    p.box("lastra", (0, 1, 14.4), (48, 15, 15.2), AT["AZURE"], "south east west up down north", {"north": R(W, 0, 32 * K, 48 * K, 46 * K)})
    for k, x in enumerate((4, 23, 42)):
        p.box("staffa_%d" % k, (x, 6, 15.2), (x + 2, 10, 16), AT["STEEL"], ALL)
    p.write()

    p = Piece("cassetta_pulmino", M, W)
    p.box("piede", (6, 0, 6), (10, 1, 10), AT["DARK"], ALL), p.box("colonna", (7.2, 1, 7.2), (8.8, 11, 8.8), AT["STEEL"], ALL)
    p.box("cassa", (3, 11, 4.4), (13, 20, 11.6), AT["SNOW"], "south east west down up north", {"north": R(W, 24 * K, 14 * K, 40 * K, 30 * K)})
    p.box("coperchio", (2.6, 20, 4), (13.4, 21, 12), AT["AZURE"], ALL), p.box("fessura", (5.6, 21, 7.4), (10.4, 21.12, 8.6), AT["DARK"], "up north south east west"), p.box("lucchetto", (7.2, 18.4, 3.8), (8.8, 20, 4.4), AT["STEEL"], ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "sanita_cura")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    textures()
    pieces()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
