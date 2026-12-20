#!/usr/bin/env python3
"""
The boxes of a move (phase 16 [NC-28]): who arrives in town or leaves it has the cardboard boxes by the front door for the morning of the move, while
the van is loaded or unloaded. Brown corrugated cardboard, the strip of packing tape over the top, the arrows «this side up» and a line of marker
on the side; the pile of two boxes, and the open one with the books in it. Textures and first drafts as tools/gen_fiocchi.py does; the boxes stand
on the ground of their block.

    python tools/gen_traslochi.py                      draws the textures and writes the drafts (.../block/traslochi)
    python tools/blockbench_mcp.py porta traslochi     takes them through the MCP: projects, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "traslochi")
PIECES = ("scatolone", "pila_scatoloni", "scatolone_aperto")  # "scatoloni" is the cellar's, of tools/gen_interni.py
for texture in ("cartone_lato", "cartone_sopra", "cartone_dentro", "libri_dorsi"):
    draft.SIZES[texture] = 16

CARDBOARD, DARKER, TAPE, MARKER, INSIDE = "#B98A55", "#9A6E42", "#D9C590", "#5A3E2A", "#8C6640"
BOOKS = ["#7A2E34", "#2E3F66", "#3E6B52", "#C9A04E", "#5E4A3C", "#8A6A9C", "#B9564A", "#E9E7E0"]


def corrugated(a, x0, y0, x1, y1, colour, along="x"):
    """Cardboard: the flutes under the paper show as faint lines, and the paper is never quite even."""
    c = hexc(colour)
    for y in range(y0, y1):
        for x in range(x0, x1):
            u = x if along == "x" else y
            flute = 1.05 if u % 3 == 0 else 0.97 if u % 3 == 2 else 1.0
            a.px(x, y, shade(c, flute * (1 + a.rng.uniform(-0.025, 0.025))))


def textures():
    """cartone_lato: the side, with the arrows and a line of marker; cartone_sopra: the top, with the tape across it; cartone_dentro: the inside
    and the flaps; libri_dorsi: the spines of the books in the open box."""
    a = Sheet(16, 16, 4170)
    corrugated(a, 0, 0, 16, 16, CARDBOARD, "y")
    # the faces show the texture from its upper left corner, and the smallest side of a box is nine pixels by seven: all that matters is there.
    # A white paper label, with a line of print on it
    for y in range(1, 4):
        for x in range(1, 5):
            a.px(x, y, shade((236, 232, 222, 255), 1.04 if y == 1 else 0.96 if x == 4 else 1.0))
    for x in range(2, 4):
        a.px(x, 2, (150, 146, 138, 255))
    # what is inside, written fast in marker: short strokes that climb and fall, touching at the corners as a pen line does
    for x, y in ((1, 6), (2, 6), (3, 5), (4, 5), (5, 6), (6, 6), (7, 5)):
        a.px(x, y, hexc(MARKER))
    a.save("cartone_lato")

    b = Sheet(16, 16, 4171)
    corrugated(b, 0, 0, 16, 16, CARDBOARD, "x")
    for y in range(16):  # the seam of the two flaps under the tape
        for x in range(6, 10):
            b.px(x, y, shade(hexc(TAPE), 1.1 if x == 6 else 0.94 if x == 9 else 1.0 + b.rng.uniform(-0.02, 0.02)))
    for y in range(16):
        b.px(0, y, shade(hexc(DARKER), 1.0))
        b.px(15, y, shade(hexc(DARKER), 0.9))
    b.save("cartone_sopra")

    c = Sheet(16, 16, 4172)
    corrugated(c, 0, 0, 16, 16, INSIDE, "y")
    for x in range(16):
        c.px(x, 0, shade(hexc(CARDBOARD), 1.08))
    c.save("cartone_dentro")

    d = Sheet(16, 16, 4173)
    for x in range(16):
        colour = hexc(BOOKS[(x // 2) % len(BOOKS)])
        for y in range(16):
            band = 1.18 if y in (2, 12) else 0.82 if x % 2 == 1 else 1.0
            d.px(x, y, shade(colour, band * (1 + d.rng.uniform(-0.02, 0.02))))
    d.save("libri_dorsi")


SIDE, TOP, IN, SPINES = (R("cartone_lato", 0, 0, 16, 16, True), R("cartone_sopra", 0, 0, 16, 16, True), R("cartone_dentro", 0, 0, 16, 16, True),
                         R("libri_dorsi", 0, 0, 16, 16, True))


def box(p, name, a, b, turn=None):
    """A closed box: the sides with the arrows, the top with the tape."""
    p.box(name, a, b, SIDE, ALL, {"up": TOP, "down": IN}, turn=turn)


def single():
    p = Piece("scatolone", "cartone_lato", "cartone_sopra", "cartone_dentro", ao=False)
    box(p, "scatola", (2, 0, 2), (14, 10, 14), turn=("y", 8, (8, 5, 8)))
    p.write()


def pile():
    p = Piece("pila_scatoloni", "cartone_lato", "cartone_sopra", "cartone_dentro", ao=False)
    box(p, "sotto", (1, 0, 1.5), (15, 8, 14.5))
    box(p, "sopra", (3, 8, 3), (12, 15, 12), turn=("y", -12, (7.5, 11.5, 7.5)))
    p.write()


def open_box():
    p = Piece("scatolone_aperto", "cartone_lato", "cartone_dentro", "libri_dorsi", ao=False)
    p.box("fianchi", (2, 0, 2), (14, 9, 14), SIDE, "north south east west down", {"down": IN})
    # the inside walls, seen over the edge
    p.box("dentro_nord", (2.2, 0.5, 2.2), (13.8, 9, 2.2), IN, "south")
    p.box("dentro_sud", (2.2, 0.5, 13.8), (13.8, 9, 13.8), IN, "north")
    p.box("dentro_ovest", (2.2, 0.5, 2.2), (2.2, 9, 13.8), IN, "east")
    p.box("dentro_est", (13.8, 0.5, 2.2), (13.8, 9, 13.8), IN, "west")
    # the books, standing in a row, one leaning
    p.box("libri", (3, 0.5, 4), (12, 8.2, 9), SPINES, "north south east west up")
    p.box("libro_storto", (3.2, 0.5, 9.6), (11.5, 7.6, 11.4), SPINES, "north south east west up", turn=("x", -18, (7, 0.5, 10.5)))
    # the four flaps open outwards
    p.box("falda_nord_su", (2, 9, -2.6), (14, 9.01, 2), IN, "up down", turn=("x", -30, (8, 9, 2)))
    p.box("falda_sud_su", (2, 9, 14), (14, 9.01, 18.6), IN, "up down", turn=("x", 30, (8, 9, 14)))
    p.box("falda_ovest_su", (-2.6, 9, 2), (2, 9.01, 14), IN, "up down", turn=("z", 30, (2, 9, 8)))
    p.box("falda_est_su", (14, 9, 2), (18.6, 9.01, 14), IN, "up down", turn=("z", -30, (14, 9, 8)))
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    single()
    pile()
    open_box()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
