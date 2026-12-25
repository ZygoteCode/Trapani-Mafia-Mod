#!/usr/bin/env python3
"""
What a Sicilian cemetery is made of (phase 19 [UL-32]): the walls of niches, a marble plate each with its little vase, its lamp and the pale oval of a photograph one does not make out; the tombs on the ground, of marble, of granite,
or a bed of ivy with a stone; the door of bronze and glass of the family chapels, and the jar for the flowers. No name, nothing written, no image. Boxes here; the flowers near are free faces (tools/gen_facce.py).

    python tools/gen_camposanto.py                    draws the textures and writes the drafts (.../block/camposanto)
    python tools/blockbench_mcp.py porta camposanto   takes them through the MCP: projects, checks, exports
"""
import math
import os

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_interni import ALL, R, SIDES
from gen_interni_textures import Sheet
from gen_rifatti import shade, smooth
from gen_arredi_textures import hexc

N = "camposanto"
draft.SIZES.update({N: 128})
MARBLE, GRANITE, STONE, BRONZE, IVY, EARTH, RED, GLASS = (R(N, 16 * k, 0, 16 * k + 16, 16, True) for k in range(8))
PLATES = [R(N, 32 * k, 32, 32 * k + 32, 64) for k in range(4)]
# far from the stones: what is beside a tile shows in a line where its face ends
GREEN, PINK, WHITE_F, YELLOW_F = (R(N, 48 + 16 * k, 96, 64 + 16 * k, 112, True) for k in range(4))
DOOR = R(N, 0, 64, 32, 128)


def textures():
    s = Sheet(128, 128, 5190)
    veins = lambda x, y, k: 1 - 0.07 * (abs(math.sin(x * 0.23 + 1.7 * math.sin(y * 0.19 + k) + k)) < 0.09)  # noqa: E731
    for y in range(16):
        for x in range(16):
            s.px(x, y, shade(hexc("#E9E7E1"), veins(x, y, 1) + s.rng.uniform(-0.015, 0.015)))
            s.px(16 + x, y, shade(hexc("#5B5D62"), 1 + s.rng.uniform(-0.16, 0.16)))
            s.px(112 + x, y, shade(hexc("#32424A"), 1.35 if (x + y) % 11 < 2 else 1.0))
    smooth(s, 32, 0, 48, 16, "#C9BFA6", 1.08, 0.9)
    smooth(s, 48, 0, 64, 16, "#8A6A35", 1.3, 0.8)
    for y in range(16):
        for x in range(16):
            s.px(64 + x, y, shade(hexc("#2F5A2C" if s.rng.random() < 0.6 else "#457A3A"), 1 + s.rng.uniform(-0.15, 0.15)))
            s.px(80 + x, y, shade(hexc("#6B4E33"), 1 + s.rng.uniform(-0.16, 0.16)))
            s.px(48 + x, 96 + y, shade(hexc("#3D7A35"), 1 + s.rng.uniform(-0.14, 0.14)))
    smooth(s, 96, 0, 112, 16, "#B3221C", 1.4, 0.8)
    for k, c in enumerate(("#D9577A", "#F2EFE6", "#E9B93C")):
        smooth(s, 64 + 16 * k, 96, 80 + 16 * k, 112, c, 1.12, 0.82)
    # the plates: two of white marble, one veined with grey, one of dark stone; a bronze stud in each corner, the oval, a line of engraving nobody can read
    for k, base in enumerate(("#ECEAE4", "#E4DED0", "#D2D3D1", "#55575C")):
        for y in range(32):
            for x in range(32):
                f = veins(x, y, k * 3) + s.rng.uniform(-0.012, 0.012)
                edge = min(x, y, 31 - x, 31 - y)
                if edge == 0:
                    c = shade(hexc(base), 0.62)
                elif edge == 1:
                    c = shade(hexc(base), 0.88)
                else:
                    c = shade(hexc(base), f)
                s.px(32 * k + x, 32 + y, c)
        for x, y in ((3, 3), (28, 3), (3, 28), (28, 28)):
            s.px(32 * k + x, 32 + y, hexc("#A07C3A"))
        ox, oy = (9, 11) if k % 2 == 0 else (22, 10)
        for y in range(-5, 6):
            for x in range(-4, 5):
                d = (x / 4.2) ** 2 + (y / 5.2) ** 2
                if d <= 1:
                    s.px(32 * k + ox + x, 32 + oy + y, hexc("#A98A50") if d > 0.72 else shade(hexc("#C9BCA4"), 1.02 - 0.03 * y))
        ink = shade(hexc(base), 0.72 if k < 3 else 1.7)
        for row, (a, b) in enumerate(((14, 27), (16, 25)) if k % 2 == 0 else ((4, 17), (6, 15))):
            for x in range(a, b):
                if (x * 7 + row * 3) % 5:
                    s.px(32 * k + x, 32 + 9 + 4 * row, ink)
    # the door of a chapel: a frame of bronze, two tall panes behind a plain grating
    for y in range(64):
        for x in range(32):
            leaf = x % 16
            bar = leaf in (0, 1, 14, 15) or y in (0, 1, 62, 63) or 40 <= y <= 42
            grate = leaf in (5, 10) or y % 9 == 5
            c = shade(hexc("#6F5429"), 1.2 if leaf in (0, 14) else 0.95) if bar else shade(hexc("#6F5429"), 0.8) if grate else shade(hexc("#6F5429"), 1.05) if y > 42 else shade(hexc("#26343B"), 1.4 if (x + y) % 13 < 3 else 1.0)
            s.px(x, 64 + y, c)
    s.save(N)


def niche(k):
    """A metre of a wall of niches, one of them: the frame of stone, the plate a little within, on its sill a vase and a lamp."""
    p = Piece("loculo_" + "abcd"[k], N)
    p.box("muro", (0, 0, 2), (16, 16, 16), STONE, ALL)
    p.box("cornice_giu", (0, 0, 0.6), (16, 1.4, 2), STONE, "north up down")
    p.box("cornice_su", (0, 14.6, 0.6), (16, 16, 2), STONE, "north up down")
    p.box("cornice_o", (0, 1.4, 0.6), (1.2, 14.6, 2), STONE, "north east")
    p.box("cornice_e", (14.8, 1.4, 0.6), (16, 14.6, 2), STONE, "north west")
    p.box("lastra", (1.2, 1.4, 1.6), (14.8, 14.6, 2), PLATES[k], "north")
    vx, lx = (11.6, 4.4) if k % 2 else (4.4, 11.6)
    p.box("vaso", (vx - 0.8, 1.4, 0.2), (vx + 0.8, 4.4, 1.8), BRONZE, "north east west up")
    if k != 3:
        flower = (PINK, WHITE_F, YELLOW_F)[k]
        p.box("gambi", (vx - 0.5, 4.4, 0.6), (vx + 0.5, 6, 1.4), GREEN, "north east west")
        p.box("fiori", (vx - 1.5, 5.8, -0.2), (vx + 1.5, 8, 1.7), flower, "north east west up down")
    p.box("lumino", (lx - 0.6, 1.4, 0.4), (lx + 0.6, 3.4, 1.6), RED, "north east west up")
    p.box("lumino_cappello", (lx - 0.8, 3.4, 0.2), (lx + 0.8, 3.9, 1.8), BRONZE, "north east west up down")
    p.write()


def tomb(name, slab, head, k):
    """Two metres on the ground: the kerb, the slab, the stone at the head."""
    p = Piece(name, N)
    p.box("bordo", (1, 0, 1), (15, 2.6, 31), head, SIDES + " up")
    p.box("copertura", (2, 2.6, 3.4), (14, 4, 30), slab, SIDES + " up")
    p.box("stele", (2, 2.6, 0.8), (14, 15 if k != 2 else 12, 3.2), head, ALL)
    if k == 0:
        p.box("stele_cima", (4.4, 15, 1), (11.6, 16.6, 3), head, "north south east west up")
    p.box("lastra", (3, 4.6, 3.24), (13, 13.4 if k != 2 else 11, 3.24), PLATES[(k * 2) % 4], "south")
    p.box("vaso", (3.4, 4, 5), (5.8, 7, 7.4), BRONZE, SIDES + " up")
    p.box("fiori", (2.8, 6.8, 4.4), (6.4, 9.6, 8), (PINK, YELLOW_F, WHITE_F)[k], ALL)
    p.box("lumino", (10.6, 4, 5.4), (12.4, 6.8, 7.2), RED, SIDES + " up")
    p.box("lumino_cappello", (10.3, 6.8, 5.1), (12.7, 7.4, 7.5), BRONZE, ALL)
    p.write()


def door():
    p = Piece("porta_cappella", N)
    p.box("telaio_o", (0, 0, 7), (0.8, 32, 9), BRONZE, "north south east")
    p.box("telaio_e", (15.2, 0, 7), (16, 32, 9), BRONZE, "north south west")
    p.box("ante", (0.8, 0, 7.6), (15.2, 32, 8.4), DOOR, "north south")
    p.box("maniglia", (8.4, 14, 7), (9, 17, 7.6), BRONZE, "north east west up down")
    p.write()


def main():
    textures()
    draft.OUT = os.path.join(PACK, "models", "block", N)
    os.makedirs(draft.OUT, exist_ok=True)
    for k in range(4):
        niche(k)
    tomb("tomba_marmo", MARBLE, MARBLE, 0)
    tomb("tomba_granito", GRANITE, GRANITE, 1)
    tomb("tomba_edera", IVY, STONE, 2)
    door()


if __name__ == "__main__":
    main()
