#!/usr/bin/env python3
"""
What there is inside the hydrofoils and the ferry of the islands (leftover of the fourteenth phase: the cabin one can visit): the armchair with its white antimacassar, the rack for the bags by the door,
the locker of the life jackets, the screen under the ceiling that says when one gets there.

    python tools/gen_nave.py                       draws the textures and writes the drafts (.../block/nave)
    python tools/blockbench_mcp.py porta nave      takes them through the MCP: project, checks, exports
"""
import os

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R, SIDES
from gen_interni_textures import Sheet
from gen_rifatti import shade, smooth

N = "nave"
draft.SIZES.update({N: 64})


def q(col, row, w=1, h=1):
    return R(N, 16 * col, 16 * row, 16 * (col + w), 16 * (row + h))


BLUE, WHITE, STEEL, DARK = (q(k, 0) for k in range(4))
ORANGE, RED, BAG, CASE = (q(k, 1) for k in range(4))
SCREEN, DOOR = q(0, 2, 2, 1), q(2, 2, 2, 1)


def riempi(s, x0, y0, x1, y1, c):
    for y in range(y0, y1):
        for x in range(x0, x1):
            s.px(x, y, c)


def textures():
    s = Sheet(64, 64, 8123)
    for y in range(16):  # blue cloth with a fine lighter thread
        for x in range(16):
            s.px(x, y, shade(hexc("#24508C" if (x + y) % 5 else "#4F7DB8"), 1 + s.rng.uniform(-0.05, 0.05)))
    smooth(s, 16, 0, 32, 16, "#EDEFEF", 1.04, 0.92)
    smooth(s, 32, 0, 48, 16, "#A9B0B4", 1.15, 0.82)
    smooth(s, 48, 0, 64, 16, "#22262B", 1.3, 0.8)
    for y in range(16):  # life jackets: orange, with the grey reflecting band
        for x in range(16):
            s.px(x, 16 + y, shade(hexc("#C9CED0" if y in (5, 6, 11, 12) else "#E8641F"), 1.05 - 0.01 * y + s.rng.uniform(-0.04, 0.04)))
    smooth(s, 16, 16, 32, 32, "#B7342C", 1.12, 0.86)
    smooth(s, 32, 16, 48, 32, "#3D6B4A", 1.15, 0.84)
    smooth(s, 48, 16, 64, 32, "#8A5A34", 1.18, 0.8)
    # the screen: the boat's way among the islands, three dots and a dashed line
    riempi(s, 0, 32, 32, 48, hexc("#123A66"))
    for x0, y0, w, h in ((3, 35, 6, 3), (12, 41, 5, 3), (20, 36, 5, 3)):
        riempi(s, x0, y0, x0 + w, y0 + h, hexc("#5DA05A"))
    for k in range(7):
        s.px(28 - 3 * k, 44 - (k % 3), hexc("#F2F2EA"))
    riempi(s, 0, 46, 32, 48, hexc("#0C2747"))
    smooth(s, 32, 32, 64, 48, "#E9EBEA", 1.03, 0.9)
    riempi(s, 36, 36, 60, 38, hexc("#E8641F"))
    smooth(s, 0, 48, 64, 64, "#A9B0B4", 1.1, 0.86)
    s.save(N)


def armchair():
    """One seat of a row: on its steel foot, the arms, the back that leans, the white cloth on the head."""
    p = Piece("poltroncina_nave", N)
    p.box("piede", (6.4, 0, 6), (9.6, 5.6, 9.2), STEEL, SIDES)
    p.box("piastra", (4, 0, 4.4), (12, 0.8, 11), STEEL, SIDES + " up")
    p.box("sedile", (1.8, 5.4, 1.6), (14.2, 8.8, 13), BLUE, ALL)
    p.box("bordo", (1.8, 5.2, 1.1), (14.2, 7.6, 1.9), BLUE, ALL)
    p.box("schienale", (1.9, 8.2, 11.6), (14.1, 23.4, 14.2), BLUE, ALL, turn=("x", 10, (8, 8.4, 13)))
    p.box("poggiatesta", (3.4, 18.8, 11.1), (12.6, 23.8, 14.7), WHITE, ALL, turn=("x", 10, (8, 8.4, 13)))
    for k, x in enumerate((0.3, 14.1)):
        p.box("bracciolo_%d" % k, (x, 11.6, 2.4), (x + 1.6, 12.8, 13), DARK, ALL)
        p.box("sostegno_%d" % k, (x + 0.4, 6, 9.4), (x + 1.2, 11.6, 10.8), STEEL, SIDES)
    p.box("tasca", (3.6, 9.4, 14.6), (12.4, 14.6, 15.2), DARK, ALL, turn=("x", 10, (8, 8.4, 13)))
    p.write()


def rack():
    """The rack by the door: two shelves of steel pipe, the suitcases, a backpack, a beach umbrella somebody will forget there."""
    p = Piece("portabagagli_nave", N)
    for k, (x, z) in enumerate(((0.4, 1), (14.6, 1), (0.4, 14), (14.6, 14))):
        p.box("montante_%d" % k, (x, 0, z), (x + 1, 27, z + 1), STEEL, SIDES + " up")
    for k, y in enumerate((1.6, 14)):
        p.box("ripiano_%d" % k, (0.8, y, 1.2), (15.2, y + 0.8, 14.8), STEEL, ALL)
        p.box("sponda_%d" % k, (0.8, y + 4.6, 0.9), (15.2, y + 5.4, 1.7), STEEL, ALL)
    p.box("valigia", (1.8, 2.4, 3), (6.4, 11.6, 13.6), RED, ALL)
    p.box("valigia_manico", (3.4, 11.6, 7), (4.8, 12.6, 9.6), DARK, SIDES + " up")
    p.box("trolley", (7.4, 2.4, 3.6), (13.6, 10.2, 12.8), CASE, ALL, turn=("y", 7, (10.5, 6, 8)))
    p.box("zaino", (2.2, 14.8, 4), (8, 21.8, 10.4), BAG, ALL, turn=("y", -9, (5, 18, 7)))
    p.box("zaino_tasca", (3.2, 15.4, 2.9), (7, 19, 4.4), BAG, ALL, turn=("y", -9, (5, 18, 7)))
    p.box("borsa", (9.2, 14.8, 5), (14, 19.4, 13), BLUE, ALL)
    p.box("ombrellone", (9.6, 19.8, 1.8), (11, 21.2, 15.4), ORANGE, ALL)
    p.write()


def locker():
    """The locker of the life jackets: its lid a little open, the jackets piled up in it."""
    p = Piece("cassa_giubbotti", N)
    p.box("cassa", (0.4, 0, 3), (15.6, 9.4, 14), DOOR, ALL)
    p.box("giubbotto_a", (1.6, 9.4, 4.2), (7.6, 11.2, 12.4), ORANGE, ALL, turn=("y", 6, (4.6, 10, 8)))
    p.box("giubbotto_b", (8, 9.4, 4.6), (14.4, 11.6, 12.8), ORANGE, ALL, turn=("y", -8, (11, 10, 8)))
    p.box("coperchio", (0.4, 10.2, 12.6), (15.6, 21, 13.8), DOOR, ALL, turn=("x", 22.5, (8, 10.4, 13.4)))
    for k, x in enumerate((3, 11.6)):
        p.box("gancio_%d" % k, (x, 7.2, 2.5), (x + 1.4, 9, 3.1), DARK, ALL)
    p.write()


def monitor():
    """The screen under the ceiling: it looks down at whoever sits before it."""
    p = Piece("monitor_nave", N)
    p.box("asta", (7.4, 11, 7.4), (8.6, 16, 8.6), STEEL, SIDES)
    p.box("piastra", (5.6, 15.4, 5.6), (10.4, 16, 10.4), STEEL, ALL)
    p.box("cassa", (1.4, 3, 7), (14.6, 11.4, 8.6), DARK, ALL, turn=("x", -12, (8, 10, 8)))
    p.box("schermo", (2.2, 3.8, 6.9), (13.8, 10.6, 6.9), SCREEN, "north", turn=("x", -12, (8, 10, 8)))
    p.write()


def main():
    textures()
    draft.OUT = os.path.join(PACK, "models", "block", N)
    os.makedirs(draft.OUT, exist_ok=True)
    armchair()
    rack()
    locker()
    monitor()


if __name__ == "__main__":
    main()
