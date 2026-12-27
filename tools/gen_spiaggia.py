#!/usr/bin/env python3
"""
The first draft of what stands on the beaches (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 4.7), with the measures of the study: the
same way of working and the same conventions as tools/gen_strada.py. Facing north: the sea is at z < 0, the promenade behind.

    python tools/gen_spiaggia.py                        writes the drafts (art/blockbench/bozze/.../block/spiaggia)
    python tools/blockbench_mcp.py porta spiaggia       takes them through the MCP: projects, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_interni import ALL, SIDES, R
from gen_spiaggia_textures import CLOTH, HUTS, TOWELS

draft.OUT = os.path.join(PACK, "models", "block", "spiaggia")
draft.SIZES.update({"lido": (128, 64)})
draft.SIZES.update({"telo_lido_" + c: (64, 48) for c in CLOTH})
draft.SIZES.update({"cabina_" + c: 48 for c in HUTS})
draft.SIZES.update({"telo_mare_" + c: (32, 48) for c in TOWELS})

L = "lido"
WHITE, SILVER, RED, ROPE, BLUE, WOOD, SAND, STEEL = (R(L, 16 * k, 0, 16 * k + 16, 16, True) for k in range(8))
RESCUE, RESCUE_WHITE = R(L, 4, 16, 60, 24), R(L, 68, 16, 124, 24)


def umbrella():
    """Two metres of canvas in eight gores on a white pole; and the same at night, rolled and tied."""
    t = "telo_lido_blu"
    gore, edge, plain = R(t, 0, 0, 32, 17), R(t, 0, 17, 32, 20), R(t, 33, 33, 47, 47, True)
    for shut in (False, True):
        p = Piece("ombrellone_lido" + ("_chiuso" if shut else ""), t, L, ao=False)
        p.box("palo", (7.4, 0, 7.4), (8.6, 39.4, 8.6), WHITE, SIDES)  # a part of it is in each cell, whichever it belongs to
        p.box("punta", (7, 39.4, 7), (9, 40.6, 9), plain, SIDES + " up")
        if shut:
            roll = R(t, 32, 0, 48, 32)
            p.box("rotolo", (6.4, 18, 6.4), (9.6, 38, 9.6), roll, SIDES + " down up", {"up": plain, "down": plain})
            p.box("legaccio", (6.2, 26, 6.2), (9.8, 27, 9.8), ROPE, SIDES + " up down")
        else:
            reach, top, low = 16.0, 39.6, 34.4
            angle, long = math.degrees(math.atan2(top - low, reach)), math.hypot(top - low, reach)
            p.box("spicchio_nord", (-8, top, 8 - long), (24, top, 8), gore, "up down", spin="up", turn=("x", -angle, (8, top, 8)))
            p.box("spicchio_sud", (-8, top, 8), (24, top, 8 + long), gore, "up down", spin="down", turn=("x", angle, (8, top, 8)))
            for side, x0, x1, tilt, quarter in (("est", 8, 8 + long, -angle, 270), ("ovest", 8 - long, 8, angle, 90)):
                p.box("spicchio_" + side, (x0, top, -8), (x1, top, 24), gore, "up down", turn=("z", tilt, (8, top, 8)))
                for face in p.elements[-1]["faces"].values():
                    face["rotation"] = quarter
            for k, (a, b, faces) in enumerate((((-8, low - 1.8, -8), (24, low, -8), "north south"), ((-8, low - 1.8, 24), (24, low, 24), "north south"),
                                               ((-8, low - 1.8, -8), (-8, low, 24), "east west"), ((24, low - 1.8, -8), (24, low, 24), "east west"))):
                p.box("balza_%d" % k, a, b, edge, faces)
        p.write()


def sunbed():
    """The sunbed: aluminium, the canvas, the back raised by a third; one lies with the feet towards the sea."""
    t = "telo_lido_blu"
    p = Piece("lettino", t, L, ao=False)
    for k, x in enumerate((3, 12.2)):
        p.box("longherone_%d" % k, (x, 4.4, -14), (x + 0.8, 5.2, 14.6), STEEL, ALL)
        for j, z in enumerate((-12.4, 10.6)):
            p.box("gamba_%d%d" % (k, j), (x, 0, z), (x + 0.8, 4.4, z + 0.8), STEEL, SIDES)
    p.box("telo", (3.8, 4.8, -14), (12.2, 5.2, 5), R(t, 48, 0, 64, 22), "up down north south east west")
    p.box("schienale", (3.8, 4.8, 5), (12.2, 5.2, 15.4), R(t, 48, 10, 64, 22), "up down north south east west", turn=("x", -28, (8, 5, 5)))
    p.box("parasole", (3.8, 9.8, 13.6), (12.2, 10.2, 17.4), R(t, 33, 33, 47, 40), ALL, turn=("x", -8, (8, 10, 14)))
    p.write()


def deck_chair():
    t = "telo_lido_blu"
    p = Piece("sdraio", t, L, ao=False)
    for k, x in enumerate((3, 12)):
        p.box("asta_lunga_%d" % k, (x, 1, 7.6), (x + 1, 20.4, 8.6), WOOD, ALL, turn=("x", 38, (x, 8, 8)))
        p.box("asta_corta_%d" % k, (x + (1 if k == 0 else -1), 0.4, 7.4), (x + (2 if k == 0 else 0), 14, 8.4), WOOD, ALL, turn=("x", -42, (x, 7, 8)))
    p.box("telo", (4, 2.4, 7.9), (12, 19.4, 8.1), R(t, 0, 24, 32, 48), "north south", turn=("x", 30, (8, 8, 8)))
    p.box("poggiatesta", (4, 15.4, 12), (12, 18.4, 13.4), R(t, 33, 33, 47, 40), ALL, turn=("x", 30, (8, 16, 12.6)))
    p.write()


def bathing_hut():
    c = "cabina_azzurra"
    front, side, roof = R(c, 0, 0, 16, 42), R(c, 16, 0, 32, 42), R(c, 32, 0, 48, 16)
    p = Piece("cabina_lido", c, L, ao=False)
    p.box("zoccolo", (0, 0, 0.4), (16, 1.4, 16), SILVER, SIDES + " up")
    p.box("corpo", (0.2, 1.4, 1), (15.8, 40, 15.6), side, SIDES, {"north": front})
    p.box("falda_ovest", (-1.4, 43.2, 0), (8.4, 44.2, 16.4), roof, ALL, turn=("z", 24, (8, 44, 8)))
    p.box("falda_est", (7.6, 43.2, 0), (17.4, 44.2, 16.4), roof, ALL, turn=("z", -24, (8, 44, 8)))
    p.box("timpano", (3.4, 40, 1.1), (12.6, 42.4, 15.5), R(c, 16, 0, 32, 6), "north south")
    p.write()


def walkway():
    p = Piece("pedana_lido", L, ao=False)
    p.box("doghe", (0, 0, 0), (16, 1.2, 16), R(L, 80, 24, 96, 40), "up north south east west", {s: SILVER for s in SIDES.split()})
    p.write()


def lifeguard():
    """The high chair of the lifeguard: ladder in front, the board, the lifebelt, a cloth against the sun."""
    p = Piece("torretta_bagnino", L, ao=False)
    for k, (x, z) in enumerate(((0.6, 1), (14, 1), (0.6, 14), (14, 14))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.4, 46, z + 1.4), WHITE, SIDES)
    for k in range(4):
        p.box("piolo_%d" % k, (2, 4 + 5 * k, 1.2), (14, 5 + 5 * k, 2.2), WHITE, ALL)
    p.box("sedile", (0.6, 22, 2), (15.4, 23.2, 14), WHITE, ALL)
    p.box("schienale", (1, 23.2, 13.2), (15, 36, 14), WHITE, ALL)
    p.box("scritta", (0.8, 16, 14.8), (15.2, 20, 15.4), RED, ALL, {"south": RESCUE})
    p.box("scritta_mare", (0.8, 24.4, 0.5), (15.2, 28, 1), RED, ALL, {"north": RESCUE})
    p.box("salvagente", (15.5, 25, 4), (15.5, 33, 12), R(L, 64, 24, 80, 40), "east west")
    p.box("tettuccio", (-0.6, 46, -1), (16.6, 47, 16.6), RED, ALL)
    p.write()


def rescue_boat():
    """The pattino of the rescue, pulled up on the sand: two hulls, the bench, the oars."""
    p = Piece("pattino_salvataggio", L, ao=False)
    hull = R(L, 0, 24, 32, 48)
    for k, x in enumerate((4, 22)):
        p.box("scafo_%d_a" % k, (x, 0.6, -8), (x + 6, 6.6, 14), hull, ALL, {"east": hull, "west": hull, "up": WHITE, "down": RED})
        p.box("scafo_%d_b" % k, (x, 0.6, -28), (x + 6, 6.6, -8), hull, ALL, {"east": hull, "west": hull, "up": WHITE, "down": RED})
        p.box("prua_%d" % k, (x + 1.2, 1.6, -31), (x + 4.8, 6.6, -28), RED, ALL)
        p.box("nome_%d" % k, (x + (6.06 if k else -0.06), 1.6, -20), (x + (6.06 if k else -0.06), 4.6, 2), RESCUE, "east" if k else "west")
    for k, z in enumerate((-22, -8, 8)):
        p.box("traversa_%d" % k, (4, 6.6, z), (28, 7.8, z + 2.4), WHITE, ALL)
    p.box("sedile", (10, 7.8, -6), (22, 9.2, 0), WOOD, ALL)
    for k, x in enumerate((7, 24.4)):
        p.box("remo_%d" % k, (x, 8.6, -20), (x + 0.8, 9.4, 10), WOOD, ALL)
        p.box("pala_%d" % k, (x - 0.8, 8.8, -27), (x + 1.6, 9.2, -20), RED, ALL)
    p.write()


def shower():
    p = Piece("doccia_lido", L, ao=False)
    p.box("piatto", (1, 0, 1), (15, 1, 15), SILVER, SIDES + " up")
    p.box("palo", (7.2, 1, 11), (8.8, 38, 12.6), BLUE, SIDES + " up")
    p.box("braccio", (7.4, 36, 6), (8.6, 37.2, 11), BLUE, ALL)
    p.box("soffione", (6, 34.6, 4.4), (10, 36, 8.4), STEEL, ALL)
    p.box("rubinetto", (6.4, 17, 10), (9.6, 18.6, 11), STEEL, ALL)
    p.write()


def flag():
    """The flag that tells how the sea is."""
    for name, (u, v) in {"bianca": (48, 24), "rossa": (32, 24), "verde": (32, 40), "gialla": (48, 40)}.items():
        p = Piece("bandiera_mare_" + name, L, ao=False)
        p.box("base", (5.4, 0, 5.4), (10.6, 2, 10.6), SILVER, SIDES + " up")
        p.box("pennone", (7.5, 2, 7.5), (8.5, 32, 8.5), WHITE, SIDES)
        p.box("pennone_alto", (7.5, 32, 7.5), (8.5, 60, 8.5), WHITE, SIDES + " up")
        x, z = 8.5, 8.0
        for k in range(3):  # each begins where the one before it ends, or one sees the sea between them
            a = (9, -7, 8)[k]
            p.box("telo_%d" % k, (x, 48 - 0.5 * k, z), (x + 5.05, 59 - 0.5 * k, z), R(L, u + 5 * k, v, u + 5 + 5 * k, v + 16), "north south", turn=("y", a, (x, 50, z)))
            x, z = x + 5 * math.cos(math.radians(a)), z - 5 * math.sin(math.radians(a))
        p.write()


def towel():
    t = "telo_mare_righe"
    p = Piece("telo_mare", t, ao=False)
    p.box("telo", (3, 0, -5), (13, 0.4, 15), R(t, 0, 0, 32, 44), "up north south east west", {s: R(t, 0, 44, 32, 48, True) for s in SIDES.split()})
    p.write()


def sand_castle():
    p = Piece("castello_sabbia", L, ao=False)
    wall = R(L, 96, 24, 112, 40)
    p.box("base", (2, 0, 2), (14, 1.6, 14), SAND, SIDES + " up")
    p.box("mura", (4, 1.6, 4), (12, 6, 12), wall, SIDES, {})
    p.box("cortile", (4.4, 1.6, 4.4), (11.6, 4.4, 11.6), SAND, "up")
    for k, (x, z) in enumerate(((2.6, 2.6), (10.4, 2.6), (2.6, 10.4), (10.4, 10.4))):
        p.box("torre_%d" % k, (x, 1.6, z), (x + 3, 8 + (k == 3) * 2, z + 3), SAND, SIDES + " up")
    p.box("bandierina", (11.9, 10, 11.8), (12.1, 13, 12), WOOD, SIDES)
    p.box("bandierina_telo", (12.1, 11.6, 11.9), (14, 13, 11.9), RED, "north south")
    p.box("secchiello", (13, 0, -1.4), (16.4, 3.8, 2), R(L, 112, 24, 128, 40), SIDES + " up", {"up": SAND})
    p.box("paletta", (0.4, 0, -2), (1.2, 0.6, 3), RED, ALL)
    p.write()


if __name__ == "__main__":
    shutil.rmtree(draft.OUT, ignore_errors=True)
    umbrella()
    sunbed()
    deck_chair()
    bathing_hut()
    walkway()
    lifeguard()
    rescue_boat()
    shower()
    flag()
    towel()
    sand_castle()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
