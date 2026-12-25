#!/usr/bin/env python3
"""
The quarries of the province (phase 20 [PV-23]): the shapeless block that broke along a crack (its three shapes of free faces are in tools/gen_facce.py), the board at the entrance, the tank of
the water that cools the wire, on its pallet, the generator with its cable. Facing north. No firm, no brand.

    python tools/gen_cava.py                    draws the textures and writes the drafts (.../block/cava)
    python tools/blockbench_mcp.py porta cava   takes them through the MCP: projects, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R, SIDES
from gen_interni_textures import Sheet
from gen_marmo import perlato
from gen_paese import BOLD, NARROW, board, middle
from gen_rifatti import shade, smooth

N, C = "cava", "cartello_cava"
draft.SIZES.update({N: 128, C: 64})
ROUGH, ROUGH_TOP = R(N, 0, 0, 32, 32), R(N, 32, 0, 64, 32)
MILK, CAGE, WATER, GREEN = R(N, 64, 0, 96, 32), R(N, 96, 0, 128, 32), R(N, 0, 32, 32, 64), R(N, 32, 32, 64, 64)
VENTS, PANEL = R(N, 64, 32, 96, 64), R(N, 96, 32, 128, 64)
PLANK, STEEL, BLACK, YELLOW = (R(N, 16 * k, 64, 16 * k + 16, 80, True) for k in range(4))


def textures():
    s = Sheet(128, 128, 7600)
    perlato(s, 0, 0, 32, 32, 0.92, 2.4)
    perlato(s, 32, 0, 64, 32, 1.02, 1.6)
    for y in range(32):
        for x in range(32):
            # white plastic, thicker at the ribs; the water shows through up to two thirds
            wet = y > 11
            rib = y % 8 in (0, 1)
            s.px(64 + x, y, shade(hexc("#C9DCE4" if wet else "#EEF1EF"), 1.05 if rib else 0.97 + s.rng.uniform(-0.01, 0.01)))
            bar = x % 8 == 0 or y % 8 == 3
            s.px(96 + x, y, shade(hexc("#A9B0B4"), 1.1 if x % 8 == 0 else 0.95) if bar else (0, 0, 0, 0))
            s.px(x, 32 + y, shade(hexc("#6FA4BE"), 1 + 0.05 * ((x * 3 + y * 5) % 7 - 3) / 3))
            s.px(64 + x, 32 + y, shade(hexc("#2C5C46"), 0.55 if y % 4 == 1 and 3 < x < 28 and 5 < y < 27 else 1.1 if y % 4 == 2 and 3 < x < 28 and 5 < y < 27 else 1.0))
    smooth(s, 32, 32, 64, 64, "#2C5C46", stains=((4, 20, 6, 8, 0.9), (20, 4, 5, 12, 1.06)))
    smooth(s, 96, 32, 128, 64, "#2C5C46")
    for y in range(4, 20):  # the panel: a dial, the switches, the red knob
        for x in range(6, 26):
            s.px(96 + x, 32 + y, hexc("#23262A"))
    for x, y, c in ((9, 8, "#E9EDEE"), (10, 8, "#E9EDEE"), (9, 9, "#E9EDEE"), (10, 9, "#C0392B"), (15, 8, "#7FC96B"), (18, 8, "#E3B23C"), (21, 8, "#E9EDEE"), (15, 14, "#C0392B"), (16, 14, "#C0392B"), (15, 15, "#C0392B"),
                    (16, 15, "#8E2A20")):
        s.px(96 + x, 32 + y, hexc(c))
    smooth(s, 0, 64, 16, 80, "#A5804F"), smooth(s, 16, 64, 32, 80, "#8E979C", 1.15, 0.8), smooth(s, 32, 64, 48, 80, "#24272A", 1.3, 0.9), smooth(s, 48, 64, 64, 80, "#D9A62C", 1.1, 0.85)
    s.save(N)

    def stop(d):
        d.rectangle((0, 0, 255, 255), fill="#F4F1E8")
        d.rectangle((0, 0, 255, 58), fill="#D9A62C")
        middle(d, (0, 0, 255, 58), "CAVA", BOLD, 48, "#1E2124")
        d.ellipse((86, 70, 170, 154), fill="#C0332A"), d.rectangle((100, 103, 156, 121), fill="#FFFFFF")
        middle(d, (0, 156, 255, 186), "vietato l'ingresso", BOLD, 26, "#1E2124")
        middle(d, (0, 182, 255, 208), "ai non addetti", BOLD, 26, "#1E2124")
        middle(d, (0, 210, 255, 236), "obbligo del casco", NARROW, 24, "#1F5FA8")
    board(C, stop, 7610, 0.03, "#8A8780", (64, 64))


def boulder():
    p = Piece("masso_marmo", N, ao=False)
    p.box("sotto", (1.5, 0, 2), (14.5, 6, 14), ROUGH, SIDES + " up", {"up": ROUGH_TOP})
    p.box("sopra", (3, 6, 3.4), (12.6, 11.4, 12.4), ROUGH, SIDES + " up", {"up": ROUGH_TOP}, turn=("y", 22.5, (8, 8, 8)))
    p.box("scheggia", (11.6, 0, 11), (15.4, 3, 15.2), ROUGH, SIDES + " up")
    p.write()


def sign():
    p = Piece(C, C, N, ao=False)
    p.box("palo_a", (7.3, 0, 8), (8.7, 16, 9.4), STEEL, SIDES)
    p.box("palo_b", (7.3, 16, 8), (8.7, 30, 9.4), STEEL, SIDES + " up")
    p.box("tavola", (1, 16.4, 7.3), (15, 30, 8), R(C, 0, 0, 64, 62), ALL, {s: STEEL for s in ("south", "up", "down", "west", "east")})
    p.write()


def tank():
    """A thousand litres in a cage, on a pallet; the tap with its hose that goes to the wire."""
    p = Piece("serbatoio_cava", N, ao=False)
    for k, x in enumerate((0.6, 6.8, 13)):
        p.box("tacco_%d" % k, (x, 0, 0.6), (x + 2.4, 1.6, 15.4), PLANK, "north south west east down")
    p.box("pianale", (0.4, 1.6, 0.4), (15.6, 2.4, 15.6), PLANK, ALL)
    p.box("otre", (1.2, 2.4, 1.2), (14.8, 14.6, 14.8), MILK, SIDES + " up")
    p.box("gabbia", (0.9, 2.4, 0.9), (15.1, 15, 15.1), CAGE, SIDES)
    p.box("tappo", (6, 14.6, 6), (10, 15.8, 10), BLACK, SIDES + " up")
    p.box("rubinetto", (7, 2.8, -0.4), (9, 4.8, 1.2), BLACK, "north west east up down")
    p.box("tubo", (7.5, 0, -0.9), (8.5, 3.6, 0.1), GREEN, SIDES + " up")
    p.write()


def generator():
    """What gives the current where there is no line: under a hood with its vents, on its skid; two metres long."""
    p = Piece("gruppo_elettrogeno", N, ao=False)
    for n in range(2):
        z0, z1 = (1, 16) if n == 0 else (-15, 0)
        a, b = (0, 15) if n == 0 else (-15, 0)
        p.box("slitta_a_%d" % n, (1.4, 0, a), (3, 1.4, b), STEEL, "north south west east up down" if n == 0 else "north west east up down")
        p.box("slitta_b_%d" % n, (13, 0, a), (14.6, 1.4, b), STEEL, "north south west east up down" if n == 0 else "north west east up down")
        p.box("cofano_%d" % n, (1, 1.4, a), (15, 13.4, b), GREEN, ("south " if n == 0 else "north ") + "west east up down", {"west": VENTS, "east": VENTS, "north": PANEL} if n else {"west": VENTS, "east": VENTS})
        p.box("fascia_%d" % n, (0.9, 11.2, a), (15.1, 12.2, b), YELLOW, "west east")
    p.box("marmitta", (10.4, 13.4, 9), (12.2, 15.8, 10.8), BLACK, SIDES + " up")
    p.box("gancio", (7, 13.4, -1), (9, 14.8, 1), STEEL, SIDES + " up")
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(os.path.join(PACK, "models", "block", "cava"), ignore_errors=True)
    draft.OUT = os.path.join(PACK, "models", "block", "cava")
    boulder()
    sign()
    tank()
    generator()
