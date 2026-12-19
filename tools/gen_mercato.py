#!/usr/bin/env python3
"""
The first draft of what is put up in the streets for a day (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 4.5; NC-17, NC-19): the
stalls and the umbrellas of the market, the calia e simenza of the feasts, the newsstand, the kiosk, the hut of the Christmas market,
the stage of a concert, the barriers of the road works. The same way of working and the same conventions as tools/gen_botteghe.py:
facing north, whoever buys stands at z < 0 and whoever sells at z = 16 and beyond.

    python tools/gen_mercato.py                        writes the drafts (art/blockbench/bozze/.../block/mercato)
    python tools/blockbench_mcp.py porta mercato       takes them through the MCP: projects, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_interni import ALL, SIDES, R

draft.OUT = os.path.join(PACK, "models", "block", "mercato")
GOODS = ("frutta", "verdura", "formaggi", "olive", "dolciumi", "scarpe", "casalinghi", "giocattoli", "souvenir")
draft.SIZES.update({"pescheria": (32, 32), "mercato": (128, 64), "edicola": 64, "chiosco": 64, "casetta": 64, "ombrellone_bianco": (64, 32)})
draft.SIZES.update({"merce_banco_" + g: (32, 48) for g in GOODS})
draft.SIZES.update({"merce_appesa_" + g: (32, 48) for g in ("abiti", "borse", "stoffe")})
draft.SIZES.update({"valigia_" + c: (16, 32) for c in ("rosso", "azzurro", "grigio")})

M = "mercato"
PINE, CRATE, STEEL, FOAM = R(M, 0, 0, 16, 16, True), R(M, 16, 0, 32, 16, True), R(M, 32, 0, 48, 16, True), R(M, 48, 0, 64, 16, True)
BLACK = R(M, 112, 16, 128, 32, True)


def trestles(p, wide, high=12.4, back=15):
    for k, x in enumerate((1.4, wide - 2.6)):
        p.box("cavalletto_%d" % k, (x, 0, 4), (x + 1.2, high, back - 1.4), PINE, "east west")
    p.box("piano", (0.2, high, 2.6), (wide - 0.2, high + 1, back), PINE, ALL)


def stall():
    """Two blocks of market: the cloth, the board on its trestles, four crates by two that rise towards the seller, the price tags."""
    g = "merce_banco_frutta"
    p = Piece("bancarella", g, M, ao=False)
    trestles(p, 32)
    cloth = R(g, 0, 24, 32, 38)
    p.box("telo", (0.2, 0.8, 2.4), (31.8, 13, 2.4), cloth, "north south")
    p.box("telo_ovest", (0.2, 0.8, 2.4), (0.2, 13, 13), R(g, 0, 24, 11, 38), "east west")
    p.box("telo_est", (31.8, 0.8, 2.4), (31.8, 13, 13), R(g, 21, 24, 32, 38), "east west")
    for row, (z0, z1, y0, y1, v) in enumerate(((2.6, 8.4, 13.4, 16.2, 8), (8.6, 14.8, 13.4, 18.6, 0))):
        p.box("cassette_%d" % row, (0.4, y0, z0), (31.6, y1, z1), CRATE, "north south east west up", {"up": R(g, 0, v, 32, v + 8)})
        p.box("merce_%d" % row, (0.4, y1, z0 + 0.6), (31.6, y1 + 2.4, z0 + 0.6), R(g, 0, 16, 32, 22), "north south")
        p.box("merce_dietro_%d" % row, (0.4, y1, (z0 + z1) / 2 + 0.4), (31.6, y1 + 2.4, (z0 + z1) / 2 + 0.4), R(g, 0, 16, 32, 22), "north south", flip="north south")
    for k, x in enumerate((2.2, 10.2, 18.2, 26.2)):
        p.box("prezzo_%d" % k, (x, 14.2, 2.3), (x + 3.4, 17, 2.3), R(g, 8 * k, 40, 8 * k + 7, 46), "north")
    p.write()


def rail():
    """The stall of who sells clothes, bags, cloth: a table with the folded things, over it a rail where the others hang."""
    g = "merce_appesa_abiti"
    p = Piece("bancarella_appesa", g, M, ao=False)
    trestles(p, 32, 10.4)
    p.box("telo", (0.2, 0.8, 2.4), (31.8, 11, 2.4), R(g, 0, 24, 32, 36), "north south")
    p.box("telo_ovest", (0.2, 0.8, 2.4), (0.2, 11, 13), R(g, 0, 24, 11, 36), "east west")
    p.box("telo_est", (31.8, 0.8, 2.4), (31.8, 11, 13), R(g, 21, 24, 32, 36), "east west")
    p.box("pile", (0.8, 11.4, 3), (31.2, 12.8, 9.4), R(g, 0, 40, 32, 43), "north south east west up", {"up": R(g, 0, 40, 32, 48)})
    for k, x in enumerate((0.6, 30.4)):
        p.box("montante_%d" % k, (x, 11.4, 12.6), (x + 1, 31, 13.6), STEEL, SIDES)
    p.box("stanga", (0.6, 30.4, 12.7), (31.4, 31.2, 13.5), STEEL, ALL)
    p.box("appesi", (0.6, 12.6, 13.1), (31.4, 31, 13.1), R(g, 0, 0, 32, 20), "north south")
    p.box("appesi_dietro", (0.6, 13.4, 14.9), (31.4, 31, 14.9), R(g, 0, 0, 32, 20), "north south", flip="north south")
    p.write()


def umbrella():
    """The great umbrella of the market, two metres and a half wide: four gores that slope from the top, each a triangle cut out of its plane."""
    t = "ombrellone_bianco"
    p = Piece("ombrellone_mercato", t, M, ao=False)
    pole, gore, edge = R(t, 48, 0, 64, 32, True), R(t, 0, 0, 40, 21), R(t, 0, 24, 40, 28)
    p.box("base", (3.6, 0, 3.6), (12.4, 1.8, 12.4), R(M, 112, 16, 128, 32, True), SIDES + " up")
    p.box("palo", (7.3, 1.8, 7.3), (8.7, 46, 8.7), pole, SIDES)
    reach, top, low = 20.0, 46.4, 39.6
    angle = math.degrees(math.atan2(top - low, reach))
    long = math.hypot(top - low, reach)
    p.box("spicchio_nord", (-12, top, 8 - long), (28, top, 8), gore, "up down", spin="up", turn=("x", -angle, (8, top, 8)))
    p.box("spicchio_sud", (-12, top, 8), (28, top, 8 + long), gore, "up down", spin="down", turn=("x", angle, (8, top, 8)))
    for side, x0, x1, tilt, quarter in (("est", 8, 8 + long, -angle, 270), ("ovest", 8 - long, 8, angle, 90)):
        # the same triangle turned a quarter: its point stays at the pole
        p.box("spicchio_" + side, (x0, top, -12), (x1, top, 28), gore, "up down", turn=("z", tilt, (8, top, 8)))
        for face in p.elements[-1]["faces"].values():
            face["rotation"] = quarter
    for k, (a, b, faces) in enumerate((((-12, low - 2.4, -12), (28, low, -12), "north south"), ((-12, low - 2.4, 28), (28, low, 28), "north south"),
                                       ((-12, low - 2.4, -12), (-12, low, 28), "east west"), ((28, low - 2.4, -12), (28, low, 28), "east west"))):
        p.box("balza_%d" % k, a, b, edge, faces)
    p.write()


def fishmonger():
    """The fish in the open air: white crates of crushed ice on the board, the scale that hangs at the side."""
    f = "pescheria"
    p = Piece("bancarella_pesce", M, f, ao=False)
    trestles(p, 32, 11)
    for k in range(4):
        x = 0.8 + 7.7 * k
        p.box("cassa_%d" % k, (x, 12, 3), (x + 7.2, 14.6, 9), FOAM, SIDES + " up", {"up": R(f, 0, 0, 16, 16) if k % 2 == 0 else R(f, 0, 16, 16, 24)})
        p.box("cassa_alta_%d" % k, (x, 12, 9.2), (x + 7.2, 17, 15), FOAM, SIDES + " up", {"up": R(f, 0, 16, 16, 24) if k % 2 == 0 else R(f, 0, 0, 16, 16)})
    p.box("grembiule", (0.2, 0.6, 2.8), (31.8, 12, 2.8), R(M, 48, 0, 64, 16), "north south")
    p.box("gancio", (29.6, 17, 11.6), (30.4, 27, 12.4), STEEL, SIDES + " up")
    p.box("bilancia", (25.6, 20, 11), (29.6, 25, 12.6), STEEL, ALL, {"north": R(M, 32, 48, 48, 64)})
    p.box("piatto", (24.4, 17.6, 9.6), (30.8, 18.2, 14.4), STEEL, ALL)
    p.write()


def chickpeas():
    """Calia e simenza: five sacks open on a board, the paper cones, the board with its name under a string of bulbs."""
    p = Piece("banchetto_calia", M, ao=False)
    trestles(p, 32, 10)
    red = R("mercato", 0, 32, 32, 42)
    p.box("telo", (0.2, 0.8, 2.4), (31.8, 11, 2.4), red, "north south")
    p.box("telo_ovest", (0.2, 0.8, 2.4), (0.2, 11, 13), R(M, 0, 32, 11, 42), "east west")
    p.box("telo_est", (31.8, 0.8, 2.4), (31.8, 11, 13), R(M, 0, 32, 11, 42), "east west")
    sack = R(M, 0, 16, 2, 32)
    for k in range(5):
        x, z = 0.9 + 6.1 * k, 3.2
        p.box("sacco_%d" % k, (x, 11, z), (x + 5.8, 14.4 + 0.5 * (k % 2), z + 5.8), sack, SIDES + " up", {"up": R(M, 16 * k, 16, 16 * k + 16, 32)})
    p.box("coni", (3, 11, 10), (29, 15.4, 14.4), PINE, SIDES + " up", {"up": R(M, 80, 16, 96, 32), "north": R(M, 80, 16, 96, 32)})
    for k, x in enumerate((0.4, 30.6)):
        p.box("montante_%d" % k, (x, 11, 13.4), (x + 1, 32, 14.4), PINE, SIDES)
    p.box("insegna", (2, 23, 13), (30, 31.6, 13.8), PINE, ALL, {"north": R(M, 64, 0, 96, 12)})
    p.box("lucine", (0.4, 16.4, 12.8), (31.6, 23.4, 12.8), R(M, 96, 0, 128, 7), "north south")
    p.write()


def crates():
    """What the fishermen leave on the quay when the market is over: empty crates one on the other, one of wood."""
    p = Piece("cassette_vuote", M, ao=False)
    for k, (y, dx) in enumerate(((0, 0), (3.4, 0.7), (6.8, -0.4))):
        p.box("cassa_%d" % k, (2 + dx, y, 4), (13 + dx, y + 3.2, 11.4), FOAM, SIDES + " up down", {"up": R(M, 50, 2, 62, 14)})
    p.box("cassa_legno", (3, 10.2, 4.4), (12.4, 13.6, 11.2), CRATE, SIDES + " up", {"up": R(M, 0, 0, 16, 16)})
    p.write()


# ------------------------------------------------------------------ the newsstand, the kiosk, the hut
def newsstand():
    """Three blocks wide, two deep, three high: the counter in front, magazines up the sides, the roof that comes out over who reads."""
    e = "edicola"
    p = Piece("edicola_giornali", e, M, ao=False)
    green, roof, papers, column = R(e, 0, 0, 16, 48), R(e, 48, 24, 64, 40), R(e, 16, 0, 48, 24), R(e, 48, 0, 64, 24)
    p.box("fondo", (1, 0, 14.6), (47, 40, 15.6), green, SIDES, {"north": papers, "south": green})
    p.box("banco", (1, 0, -3), (47, 14, 1), green, "north south east west up", {"north": green, "up": R(e, 16, 32, 48, 48)})
    p.box("pile", (3, 14, -5), (45, 15.6, 3.4), R(e, 16, 34, 48, 36), SIDES + " up down", {"up": R(e, 16, 32, 48, 48)})
    for side, x in (("ovest", 0), ("est", 45)):
        p.box("fianco_" + side, (x, 0, -3), (x + 3, 40, 14.6), green, SIDES, {"east" if side == "ovest" else "west": column, "west" if side == "ovest" else "east": column})
        p.box("anta_" + side, (x - 0.6 if side == "ovest" else x + 2, 16, -9), (x + 1.6 if side == "ovest" else x + 4.2, 38, -3), green, ALL, {"north": column, "west" if side == "ovest" else "east": column})
    p.box("cartoline", (10, 16, 13.8), (38, 22, 14.6), R(e, 0, 48, 32, 64), "north up")
    p.box("insegna", (2, 40, -6), (46, 47, -5), green, ALL, {"north": R(e, 16, 24, 48, 32)})
    p.box("tetto", (0, 40, -8), (48, 41.6, 16), roof, ALL)
    p.box("colmo", (4, 41.6, 1), (44, 44, 14), roof, SIDES + " up")
    p.write()


def kiosk():
    """The kiosk of the granita: white boards, a counter on the front, the striped awning, lemons everywhere."""
    c = "chiosco"
    p = Piece("chiosco", c, M, ao=False)
    board, blue, stripe = R(c, 0, 0, 16, 32), R(c, 0, 48, 32, 64), R(c, 0, 32, 16, 48)
    p.box("fondo", (1, 0, 14.6), (47, 40, 15.6), board, SIDES, {"north": R(c, 16, 24, 48, 40)})
    for side, x in (("ovest", 0), ("est", 46)):
        p.box("fianco_" + side, (x, 0, 2), (x + 2, 40, 14.6), board, SIDES)
        p.box("montante_" + side, (x, 0, -4), (x + 2, 40, -2), board, SIDES)
        p.box("fianchetto_" + side, (x + 0.2, 0, -2), (x + 1.8, 15, 2), board, "east west up")
    p.box("banco", (0, 0, -5), (48, 15, -1), board, SIDES, {"north": R(c, 16, 0, 48, 16)})
    p.box("piano", (0, 15, -6), (48, 16.2, 1), R(c, 48, 0, 64, 16), ALL)
    p.box("vasi", (4, 16.2, -2), (32, 27, -2), R(c, 32, 48, 64, 64), "north south")
    p.box("limoni", (35, 16.2, -4.6), (44, 19.6, -0.6), R(M, 16, 0, 32, 16, True), SIDES + " up", {"up": R(c, 28, 4, 36, 12)})
    p.box("listino", (2.2, 18, 13.8), (14, 36, 14.6), board, "north", {"north": R(c, 48, 16, 64, 40)})
    p.box("tetto", (0, 40, -8), (48, 41.4, 16), blue, ALL)
    p.box("insegna", (6, 41.4, -4), (42, 47.8, -3), board, ALL, {"north": R(c, 16, 16, 48, 24)})
    p.box("tenda", (0, 39.4, -15), (48, 39.4, -5), stripe, "up down", turn=("x", -18, (24, 39.8, -5)))
    for k in range(3):
        p.box("balza_%d" % k, (16 * k, 34, -14.6), (16 * (k + 1), 36.8, -14.6), R(c, 0, 32, 16, 36), "north south")
    p.write()


def hut():
    """The hut of the Christmas market: boards, a counter with its red cloth, shingles, a garland with its lamps."""
    h = "casetta"
    p = Piece("casetta_natale", h, M, ao=False)
    board, under = R(h, 0, 0, 32, 16), R(h, 16, 40, 32, 56)
    p.box("fondo", (1, 0, 14.6), (31, 36, 15.6), board, SIDES, {"north": R(h, 32, 16, 64, 32)})
    for side, x in (("ovest", 0), ("est", 30)):
        p.box("fianco_" + side, (x, 0, 0), (x + 2, 36, 14.6), board, SIDES)
        p.box("montante_" + side, (x, 0, -8), (x + 2, 36, -6), board, SIDES)
        p.box("fianchetto_" + side, (x + 0.2, 0, -6), (x + 1.8, 14, 0), board, "east west up")
    p.box("banco", (0, 0, -9), (32, 14, -7), board, "north south east west", {"north": board})
    p.box("drappo", (1, 6, -9.2), (31, 14.6, -9.2), R(h, 0, 40, 16, 56), "north south")
    p.box("piano", (0, 14, -10), (32, 15.2, -1), R(h, 0, 16, 32, 32), ALL, {"north": under, "south": under, "east": under, "west": under, "down": under})
    # the roof: two slopes, the ridge along the front
    for side, x0, x1, tiles in (("ovest", -3, 16, R(h, 32, 0, 48, 16)), ("est", 16, 35, R(h, 48, 0, 64, 16))):
        p.box("falda_davanti_" + side, (x0, 46.6, -14.6), (x1, 47.6, 3.4), tiles, ALL, {"down": under}, turn=("x", -28, (16, 46.6, 3.4)))
        p.box("falda_dietro_" + side, (x0, 46.6, 3.4), (x1, 47.6, 19), tiles, ALL, {"down": under}, turn=("x", 28, (16, 46.6, 3.4)))
    for side, x in (("ovest", 0.4), ("est", 31)):
        p.box("timpano_" + side, (x, 36, -6), (x + 0.6, 41, 13), board, "east west")
        p.box("timpano_alto_" + side, (x, 41, -1.6), (x + 0.6, 45, 8.6), board, "east west")
    p.box("insegna", (4, 30, -9.4), (28, 36, -8.6), board, ALL, {"north": R(h, 32, 32, 64, 40)})
    p.box("ghirlanda", (0, 25.4, -8.8), (32, 30, -8.8), R(h, 0, 32, 32, 36), "north south")
    p.write()


# ------------------------------------------------------------------ the concert and the road works
def concert():
    stage, skirt = R(M, 80, 32, 96, 48, True), R(M, 96, 32, 112, 48)
    p = Piece("palco_pedana", M, ao=False)
    p.box("pedana", (0, 12.8, 0), (16, 16, 16), BLACK, ALL, {"up": stage})
    p.box("drappo", (0, 0, 0.3), (16, 12.8, 0.3), skirt, "north south")
    for k, (x, z) in enumerate(((1, 2), (14, 2), (1, 13.6), (14, 13.6))):
        p.box("piede_%d" % k, (x, 0, z), (x + 1, 12.8, z + 1), STEEL, SIDES)
    p.write()
    p = Piece("palco_traliccio", M, ao=False)
    net = R(M, 112, 32, 128, 48)
    for side, a, b, f in (("nord", (4, 0, 4), (12, 16, 4), "north south"), ("sud", (4, 0, 12), (12, 16, 12), "north south"), ("ovest", (4, 0, 4), (4, 16, 12), "east west"),
                          ("est", (12, 0, 4), (12, 16, 12), "east west")):
        p.box("rete_" + side, a, b, net, f)
    p.write()
    p = Piece("palco_trave", M, ao=False)
    for side, a, b, f in (("nord", (0, 4, 4), (16, 12, 4), "north south"), ("sud", (0, 4, 12), (16, 12, 12), "north south"), ("sopra", (0, 12, 4), (16, 12, 12), "up down"),
                          ("sotto", (0, 4, 4), (16, 4, 12), "up down")):
        p.box("rete_" + side, a, b, net, f)
        for face in p.elements[-1]["faces"].values():
            face["rotation"] = 90  # the lattice runs along the beam
    p.write()
    p = Piece("faro_palco", M, ao=False)
    p.box("staffa", (7, 11, 7), (9, 16, 9), STEEL, SIDES)
    p.box("corpo", (4.6, 4.6, 5), (11.4, 11.4, 13), BLACK, ALL, turn=("x", 25, (8, 8, 9)))
    p.box("vetro", (5.2, 5.2, 4.9), (10.8, 10.8, 4.9), R(M, 0, 48, 16, 64), "north", turn=("x", 25, (8, 8, 9)))
    p.write()
    p = Piece("cassa_palco", M, ao=False)
    grille = R(M, 96, 16, 112, 32)
    for k, y in enumerate((0, 16)):
        p.box("cassa_%d" % k, (1, y + 0.2, 3), (15, y + 15.8, 15), BLACK, ALL, {"north": grille})
    p.write()
    p = Piece("microfono_palco", M, ao=False)
    p.box("base", (5, 0, 5), (11, 0.8, 11), BLACK, SIDES + " up")
    p.box("asta", (7.6, 0.8, 7.6), (8.4, 21, 8.4), STEEL, SIDES)
    p.box("testa", (7.2, 20.4, 4.6), (8.8, 22, 8), BLACK, ALL, {"north": R(M, 98, 18, 104, 24)}, turn=("x", -20, (8, 21, 8)))
    p.write()


def works():
    p = Piece("transenna", M, ao=False)
    band = R(M, 0, 32, 32, 42)
    for k, y in enumerate((11.4, 4.4)):
        p.box("traversa_%d" % k, (0.4, y, 7.4), (31.6, y + 3.8, 8.6), band, "north south up down east west", {"up": STEEL, "down": STEEL, "east": STEEL, "west": STEEL})
    for k, x in enumerate((1.6, 28.8)):
        p.box("gamba_%d" % k, (x, 0, 7.2), (x + 1.6, 16, 8.8), STEEL, SIDES + " up")
        p.box("piede_%d" % k, (x, 0, 3), (x + 1.6, 1.2, 13), STEEL, SIDES + " up")
    p.box("lampada", (14.6, 15.2, 6.8), (17.4, 18.6, 9.2), R(M, 0, 48, 16, 64), SIDES + " up")
    p.write()
    p = Piece("cono_stradale", M, ao=False)
    cone = R(M, 32, 32, 48, 48)
    p.box("base", (3.4, 0, 3.4), (12.6, 1, 12.6), R(M, 34, 46, 46, 48), SIDES + " up", {"up": R(M, 36, 44, 44, 46)})
    for k in range(7):
        r, y0, y1 = 3.2 - 0.4 * k, 1 + 1.9 * k, 2.9 + 1.9 * k
        v = 46 - 2 * k
        tint = R(M, 38, v - 2, 42, v)
        p.box("cono_%d" % k, (8 - r, y0, 8 - r), (8 + r, y1, 8 + r), tint, SIDES + (" up" if k else ""))
    p.write()
    p = Piece("cartello_lavori", M, ao=False)
    p.box("cartello", (1.6, 4, 7.6), (14.4, 16.8, 7.6), R(M, 48, 33, 80, 64), "north south")
    for k, (x, z) in enumerate(((3, 8), (12, 8))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1, 10, z + 1), STEEL, SIDES)
    p.box("appoggio", (7.5, 0, 8), (8.5, 12, 9), STEEL, SIDES, turn=("x", 22, (8, 12, 8.5)))
    p.write()
    p = Piece("cumulo_terra", M, ao=False)
    earth = R(M, 16, 48, 32, 64, True)
    for k, (r, y0, y1) in enumerate(((8, 0, 3.4), (6, 3.4, 6.6), (3.8, 6.6, 9.4), (1.8, 9.4, 11))):
        p.box("strato_%d" % k, (8 - r, y0, 8 - r), (8 + r, y1, 8 + r), earth, SIDES + " up")
    p.write()


def suitcase():
    """The suitcase of who arrives: hard shell with its ribs, wheels, the handle pulled out. Stands on the ground, hangs from a hand."""
    v = "valigia_rosso"
    p = Piece("valigia", v, M, ao=False)
    shell, side = R(v, 0, 0, 16, 16), R(v, 0, 16, 8, 32)
    p.box("guscio", (4.6, 1.2, 5.8), (11.4, 11, 10.2), shell, ALL, {"east": side, "west": side, "up": R(v, 8, 16, 16, 24), "down": R(v, 8, 16, 16, 24)})
    for k, x in enumerate((5.4, 9.8)):
        for j, z in enumerate((6.2, 9)):
            p.box("ruota_%d%d" % (k, j), (x, 0, z), (x + 0.8, 1.2, z + 0.8), BLACK, SIDES + " down")
    for k, x in enumerate((6, 9.5)):
        p.box("asta_%d" % k, (x, 11, 9), (x + 0.5, 15.2, 9.5), STEEL, SIDES)
    p.box("maniglia", (5.8, 15.2, 8.8), (10.2, 16, 9.7), BLACK, ALL)
    p.write()


if __name__ == "__main__":
    shutil.rmtree(draft.OUT, ignore_errors=True)
    stall()
    rail()
    umbrella()
    fishmonger()
    chickpeas()
    crates()
    newsstand()
    kiosk()
    hut()
    concert()
    works()
    suitcase()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
