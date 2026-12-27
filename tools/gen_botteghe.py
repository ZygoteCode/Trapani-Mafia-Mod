#!/usr/bin/env python3
"""
The first draft of what stands in the shops, the bars, the offices, the schools and the churches of Trapani
(docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, sections 3.1-3.6 and 3.8-3.10): the same way of working as tools/gen_interni.py, the same
drawing conventions (facing north: the customer stands at z < 0, the wall or whoever sells at z = 16).

    python tools/gen_botteghe.py                        writes the drafts (art/blockbench/bozze/.../block/botteghe)
    python tools/blockbench_mcp.py porta botteghe       takes them through the MCP: projects, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import ART, LONG_PANE, PACK, Piece
from gen_interni import ALL, SIDES, R

draft.OUT = os.path.join(PACK, "models", "block", "botteghe")
draft.SIZES.update({"piatti_pomodoro": 16, "tavola": 64, "merce_libri": (32, 48), "merce_vera": (32, 48), "bar": 64, "alimentari": 64, "vestiti": 64, "ufficio": (128, 64), "chiesa": 32})
for fruit in ("arance", "limoni", "pomodori", "melanzane"):
    draft.SIZES["frutta_" + fruit] = 16
FRONT = "north east west"


def shelf(name, texture, region, deep=7, side=None, light=None):
    """What stands against a wall with its goods, two blocks high."""
    p = Piece(name, texture, ao=False)
    edge = side or R(texture, region[0], region[1], region[0] + 1, region[3])
    p.box("corpo", (0, 0, 16 - deep), (16, 32, 16), edge, "north east west up", {"north": R(texture, *region)})
    p.write()


def poster(name, texture, region, wide, high, y, deep=0.6, long=False):
    p = Piece(name, texture, ao=False)
    middle = 16 if long else 8
    edge = R(texture, region[0], region[1], region[0] + 1, region[3])
    p.box("quadro", (middle - wide / 2, y, 16 - deep), (middle + wide / 2, y + high, 16), edge, "north east west up down", {"north": R(texture, *region)})
    p.write()


def shop_window():
    """The window of a shop, three blocks high: marble under it, the pane in its frame, the goods of its trade in two rows on a
    shelf, what closes it behind where there is nothing to show (AR-11)."""
    v, g = "vetrina", "merce_libri"
    metal, marble, board = R(v, 0, 0, 16, 16, True), R(v, 16, 0, 32, 16, True), R(v, 32, 0, 48, 16)
    p = Piece("vetrina_strada", v, "vetri", g, ao=False)
    p.box("zoccolo", (0, 0, 3), (16, 5, 12), marble, "north south up", {"up": R(g, 0, 32, 16, 41)})
    p.box("telaio", (0, 5, 5), (16, 40, 5), R(v, 0, 16, 16, 51), "north south")
    p.box("vetro", (0, 5, 5.6), (16, 40, 5.6), LONG_PANE, "north")
    p.box("merce_avanti", (0, 5, 7), (16, 21, 7), R(g, 0, 16, 16, 32), "north south")
    p.box("merce_dietro", (0, 5, 10), (16, 21, 10), R(g, 0, 0, 16, 16), "north south")
    p.box("tenda", (0, 5, 11.6), (16, 40, 11.6), R(g, 16, 0, 32, 35), "north south")
    p.box("fascione", (0, 40, 2.4), (16, 48, 7), board, "north south down", {"down": metal, "south": metal})
    p.write()


def true_window():
    """The same window for the shops where one really buys: no picture of goods behind the pane but a shelf of glass before a cloth, where the client puts what is for sale (VetrinaRenderer)."""
    v, g = "vetrina", "merce_vera"
    metal, marble, board = R(v, 0, 0, 16, 16, True), R(v, 16, 0, 32, 16, True), R(v, 32, 0, 48, 16)
    p = Piece("vetrina_strada_vera", v, "vetri", g, ao=False)
    p.box("zoccolo", (0, 0, 3), (16, 5, 12), marble, "north south up", {"up": R(g, 0, 32, 16, 41)})
    p.box("telaio", (0, 5, 5), (16, 40, 5), R(v, 0, 16, 16, 51), "north south")
    p.box("vetro", (0, 5, 5.6), (16, 40, 5.6), LONG_PANE, "north")
    p.box("ripiano", (0, 21.4, 6.6), (16, 22, 11.4), R(g, 0, 0, 16, 6), "north up down", {"north": R(g, 0, 0, 16, 1)})
    p.box("pedana", (0, 5, 6.4), (16, 6.8, 11.5), R(g, 0, 32, 16, 41), "north up", {"north": R(g, 0, 39, 16, 41)})  # over the lower rail of the frame
    p.box("tenda", (0, 5, 11.6), (16, 40, 11.6), R(g, 16, 0, 32, 35), "north south")
    p.box("fascione", (0, 40, 2.4), (16, 48, 7), board, "north south down", {"down": metal, "south": metal})
    p.write()


# ------------------------------------------------------------------ the bar
B = "bar"
STEEL, WALNUT, MARBLE, BLACK = R(B, 32, 32, 48, 48, True), R(B, 16, 32, 32, 48), R(B, 32, 48, 48, 64, True), R(B, 0, 32, 4, 33)
SKAI, CHROME, BENT, PANE = R(B, 48, 32, 64, 40), R(B, 48, 40, 64, 48), R(B, 16, 48, 32, 64, True), R(B, 48, 48, 64, 64)


def counter(p, low=0.0, front=WALNUT, top=MARBLE):
    p.box("banco", (0, low, 3), (16, 14.6, 13), front, "north south east west")
    p.box("piano", (0, 14.6, 2.2), (16, 16, 13.6), top, "north south east west up down")


def coffee():
    shelf("scaffale_bottiglie", B, (0, 0, 16, 32), 6)
    p = Piece("macinadosatore", B)
    p.box("base", (5.4, 1.6, 4.6), (10.6, 3, 11.4), STEEL, SIDES + " up")
    p.box("corpo", (6, 3, 6), (10, 7.4, 10.4), STEEL, SIDES)
    p.box("dosatore", (6.4, 4.4, 4), (9.6, 6.6, 6), STEEL, SIDES + " up down")
    p.box("campana", (5.4, 7.4, 5.8), (10.6, 11.6, 10.8), R(B, 0, 48, 16, 64), SIDES)
    p.box("coperchio", (5.2, 11.6, 5.6), (10.8, 12.2, 11), R(B, 0, 50, 4, 54), SIDES + " up")
    p.write()
    p = Piece("cassa_bar", B)
    counter(p)
    till = R(B, 0, 32, 12, 44)
    p.box("registratore", (3.6, 16, 5), (12.4, 19, 12), BLACK, ALL, {"up": till})
    p.box("schermo", (4.4, 19, 5), (11.6, 22, 6.4), BLACK, ALL, {"north": R(B, 2, 33, 10, 35), "south": R(B, 2, 33, 10, 35)})
    p.write()
    p = Piece("banco_gelati", B, ao=False)
    p.box("banco", (0, 0, 1.4), (16, 14, 15), STEEL, SIDES, {"north": R(B, 32, 16, 48, 32)})
    p.box("vaschette", (0, 14, 1.4), (16, 15, 15), STEEL, SIDES + " up", {"up": R(B, 32, 0, 48, 16)})
    p.box("cristallo", (0, 15, 1.8), (16, 22, 1.8), PANE, "north south")
    p.box("mensola", (0, 22, 1.6), (16, 22.8, 7), STEEL, ALL)
    p.write()
    p = Piece("pozzetto_granita", B, ao=False)
    p.box("banco", (0.4, 0, 2), (15.6, 14, 15), STEEL, SIDES + " up", {"up": R(B, 48, 16, 64, 32)})
    for k, (x, z) in enumerate(((4.4, 6), (11.6, 6), (4.4, 12), (11.6, 12))):
        p.box("pomello_%d" % k, (x - 0.5, 14, z - 0.5), (x + 0.5, 15, z + 0.5), BLACK, SIDES + " up")
    p.write()
    p = Piece("frigo_bibite", B, ao=False)
    p.box("corpo", (0.4, 0.8, 3), (15.6, 31, 16), R(B, 16, 0, 17, 32), "north east west up", {"north": R(B, 16, 0, 32, 32)})
    p.box("zoccolo", (0.8, 0, 4), (15.2, 0.8, 16), BLACK, FRONT)
    p.write()
    p = Piece("sgabello_bancone", B)
    p.box("base", (4.6, 0, 4.6), (11.4, 0.8, 11.4), CHROME, SIDES + " up")
    p.box("colonna", (7.4, 0.8, 7.4), (8.6, 11, 8.6), CHROME, SIDES)
    p.box("poggiapiedi", (5.6, 4, 5.6), (10.4, 4.6, 10.4), CHROME, SIDES + " up down")
    p.box("seduta", (4.4, 11, 4.4), (11.6, 13, 11.6), SKAI, ALL)
    p.write()
    p = Piece("sedia_bistrot", B)
    for k, (x, z, high) in enumerate(((4.4, 4.4, 7), (10.8, 4.4, 7), (4.4, 10.8, 15), (10.8, 10.8, 15))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 0.8, high, z + 0.8), BENT, SIDES)
    p.box("seduta", (4, 7, 4), (12, 7.8, 12), BENT, ALL)
    p.box("arco", (4.4, 14.4, 10.8), (11.6, 15.6, 11.6), BENT, ALL)
    p.box("stecca", (6.8, 7.8, 10.9), (9.2, 14.4, 11.5), BENT, SIDES)
    p.write()
    p = Piece("vetrina_tavola_calda", B, ao=False)
    p.box("banco", (0, 0, 1.6), (16, 10, 14.4), STEEL, SIDES)
    p.box("merce", (0.6, 10, 6), (15.4, 19, 6), R(B, 48, 0, 64, 16), "north south")
    p.box("cristallo", (0, 10, 1.8), (16, 19.4, 1.8), PANE, "north south")
    p.box("cielo", (0, 19.4, 1.6), (16, 20.6, 14.4), STEEL, ALL)
    for k, x in enumerate((0, 15.2)):
        p.box("montante_%d" % k, (x, 10, 13.6), (x + 0.8, 19.4, 14.4), STEEL, SIDES)
    p.write()


# ------------------------------------------------------------------ bread, meat, groceries, fruit
A = "alimentari"
WICKER, LOAVES, BRICK = R(A, 16, 48, 18, 64), R(A, 16, 48, 32, 64), R(A, 48, 32, 64, 48, True)
OAK = R(A, 48, 61, 64, 64)


def food():
    shelf("scaffale_pane", A, (0, 0, 16, 32), 7)
    shelf("scaffale_alimentari", A, (16, 0, 32, 32), 6)
    shelf("parete_tabacchi", A, (32, 0, 48, 32), 5)
    shelf("scaffale_farmacia", A, (48, 0, 64, 32), 6)
    shelf("scaffale_albarelli", A, (0, 32, 16, 64), 6)
    p = Piece("banco_panificio", A, B)
    p.box("banco", (0, 0, 3), (16, 14.6, 13), R(B, 16, 48, 32, 64), SIDES, {"north": WALNUT})
    p.box("piano", (0, 14.6, 2.2), (16, 16, 13.6), MARBLE, SIDES + " up down")
    p.box("cesto", (1.6, 16, 4), (10.4, 18.4, 12), WICKER, SIDES + " up", {"up": LOAVES})
    p.box("carta", (11.6, 16, 5), (15, 17, 11), R(A, 50, 52, 54, 54), SIDES + " up")
    p.write()
    p = Piece("forno_pane", A, B, ao=False)
    for k in range(2):
        p.box("muro_%d" % k, (16 * k, 0, 5), (16 * k + 16, 32, 16), BRICK, "north up" + (" west" if k == 0 else " east"))
    p.box("bocca", (6, 8, 4.4), (26, 24, 5), R(A, 48, 32, 49, 48), ALL, {"north": R(A, 16, 32, 32, 48)})
    p.box("mensola", (5, 7, 2), (27, 8, 5), R("bar", 34, 33, 46, 45), ALL)
    p.write()


CUTS = "tagli_carne"
draft.SIZES.update({CUTS: 64})
CUT = {n: (k % 4 * 16, k // 4 * 16) for k, n in enumerate(("manzo", "maiale", "salsiccia", "grasso", "osso", "spago", "carta", "verde", "giallo", "pollo", "legno", "inchiostro"))}


def cut(name):
    x, y = CUT[name]
    return R(CUTS, x + 1, y + 1, x + 15, y + 15, True)


def butcher():
    """The colours of the cuts (phase 22 [NC3-220]): one knows them by their shape, and the grain of the meat helps."""
    from gen_arredi_textures import hexc
    from gen_interni_textures import Sheet
    from gen_rifatti import shade, smooth
    s = Sheet(64, 64, 8101)
    for n, c in {"manzo": "#9E2F2C", "maiale": "#D98A80", "salsiccia": "#B5564A", "grasso": "#F0DED0", "osso": "#EFE8D6", "spago": "#D8C49A", "carta": "#F6F2E6", "verde": "#5C8C3C", "giallo": "#E0AE3A", "pollo": "#E8C39A", "legno": "#B98A52",
                 "inchiostro": "#2B2622"}.items():
        x, y = CUT[n]
        smooth(s, x, y, x + 16, y + 16, c, 1.1, 0.86, spread=0.05 if n in ("manzo", "maiale", "salsiccia") else 0.015)
        if n in ("manzo", "maiale"):  # the marbling
            for k in range(16):
                a, b = s.rng.randrange(14), s.rng.randrange(15)
                s.px(x + a, y + b, shade(hexc("#E7C3B4"), 0.95)), s.px(x + a + 1, y + b + (k % 2), shade(hexc("#E7C3B4"), 0.88))
    s.save(CUTS)


def cuts(p):
    """Three trays on paper: the roast tied with string, the steaks with their edge of fat, the chops with the bone; the sausage in its coil, the skewers, the chicken; a card in each with the price nobody reads."""
    for k, x in enumerate((0.6, 5.7, 10.8)):
        p.box("vassoio_%d" % k, (x, 9, 2.6), (x + 4.6, 9.3, 13.4), cut("carta"), "north up east west")
    p.box("arrosto", (1, 9.3, 8.6), (4.8, 11.6, 12.8), cut("manzo"), SIDES + " up"), p.box("arrosto_sopra", (1.5, 11.6, 9.1), (4.3, 12.3, 12.3), cut("manzo"), SIDES + " up")
    for k in range(3):
        p.box("spago_%d" % k, (0.94, 9.3, 9.2 + k * 1.3), (4.86, 12.36, 9.5 + k * 1.3), cut("spago"), "north south east west up")
    for k in range(3):  # steaks, one leaning on the other
        y = 9.3 + k * 0.62
        p.box("bistecca_%d" % k, (1, y, 3.2 + k * 0.7), (4.5, y + 0.6, 6.6 + k * 0.5), cut("manzo"), SIDES + " up"), p.box("grasso_%d" % k, (4.5, y, 3.4 + k * 0.7), (4.9, y + 0.6, 6.4 + k * 0.5), cut("grasso"), SIDES + " up")
    for k in range(4):  # chops: the round of the meat, the rib
        z = 3 + k * 1.15
        p.box("braciola_%d" % k, (6, 9.3, z), (8.2, 11.2, z + 0.8), cut("maiale"), SIDES + " up", turn=("x", -24, (7, 9.3, z))), p.box("osso_%d" % k, (8.2, 10.2, z + 0.15), (10, 10.7, z + 0.65), cut("osso"), SIDES + " up", turn=("x", -24, (7, 9.3, z)))
    for r, n in ((2.05, 8), (1.1, 6)):  # the sausage, a ring inside the other
        for k in range(n):
            t = math.pi * 2 * k / n
            cx, cz = 8 + r * math.cos(t), 10.6 + r * math.sin(t)
            p.box("salsiccia_%d_%d" % (n, k), (cx - 0.5, 9.3, cz - r * 0.42), (cx + 0.5, 10.3, cz + r * 0.42), cut("salsiccia"), SIDES + " up", turn=("y", -math.degrees(t), (cx, 9.3, cz)))
    for k in range(4):  # skewers
        x = 11.3 + k * 1.05
        p.box("stecco_%d" % k, (x + 0.25, 9.65, 2.9), (x + 0.45, 9.85, 7.4), cut("legno"), SIDES + " up")
        for j, c in enumerate(("manzo", "giallo", "maiale", "verde")):
            p.box("spiedino_%d%d" % (k, j), (x, 9.3, 3.5 + j * 0.9), (x + 0.7, 10.1, 4.2 + j * 0.9), cut(c), SIDES + " up")
    p.box("pollo", (11.6, 9.3, 8.8), (14.8, 11.4, 12.6), cut("pollo"), SIDES + " up"), p.box("petto", (12.1, 11.4, 9.2), (14.3, 12.2, 12.2), cut("pollo"), SIDES + " up")
    for k, x in enumerate((11, 14.8)):
        p.box("coscia_%d" % k, (x, 9.4, 8.2), (x + 0.9, 10.8, 10.4), cut("pollo"), SIDES + " up", turn=("y", (14, -14)[k], (x + 0.4, 9.4, 9.4)))
    for k, x in enumerate((2, 7.1, 12.2)):
        p.box("prezzo_%d" % k, (x, 9.3, 2.62), (x + 2, 10.7, 2.75), cut("carta"), "south east west up", {"south": cut("carta")}), p.box("scritta_%d" % k, (x, 9.3, 2.6), (x + 2, 10.7, 2.61), cut("carta"), "north")
        for j in range(2):
            p.box("riga_%d%d" % (k, j), (x + 0.3, 9.7 + j * 0.45, 2.56), (x + 1.6 - j * 0.5, 9.9 + j * 0.45, 2.59), cut("inchiostro"), "north")


def bakery_and_meat():
    p = Piece("cesta_pane", A)
    p.box("cesta", (3.4, 0, 4.4), (12.6, 4.4, 11.6), WICKER, SIDES + " up", {"up": LOAVES})
    p.write()
    p = Piece("bilancia_bottega", B)
    p.box("base", (5, 0, 5), (11, 2, 11.4), STEEL, SIDES + " up")
    p.box("quadrante", (5.6, 2, 8.4), (10.4, 6.6, 10.4), R(B, 49, 17, 55, 23), ALL)
    p.box("piatto", (4.4, 6.6, 5), (11.6, 7.2, 11), CHROME, ALL)
    p.write()
    butcher()
    p = Piece("banco_macelleria", A, B, CUTS, ao=False)
    p.box("banco", (0, 0, 1.6), (16, 9, 14.6), STEEL, SIDES + " up")
    cuts(p)
    p.box("cristallo", (0, 9, 1.9), (16, 18, 1.9), PANE, "north south")
    p.box("mensola", (0, 18, 1.6), (16, 19, 14.6), STEEL, ALL)
    for k, x in enumerate((0, 15.2)):
        p.box("montante_%d" % k, (x, 9, 13.8), (x + 0.8, 18, 14.6), STEEL, SIDES)
    p.write()
    p = Piece("ceppo_macellaio", A)
    ring = R(A, 32, 48, 48, 64)
    p.box("ceppo", (3, 4, 3), (13, 14, 13), R(A, 32, 48, 48, 50), ALL, {"up": ring, "down": ring})
    for k, (x, z) in enumerate(((3.6, 3.6), (10.8, 3.6), (3.6, 10.8), (10.8, 10.8))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.6, 4, z + 1.6), R(A, 32, 48, 48, 50), SIDES)
    p.write()
    p = Piece("affettatrice", B, A)
    red = R(B, 48, 34, 64, 40)
    p.box("base", (3, 0, 4), (13, 1.6, 12), STEEL, SIDES + " up")
    p.box("corpo", (4, 1.6, 6.6), (8, 7, 12), red, SIDES + " up")
    p.box("lama", (8.4, 1.8, 4.6), (8.8, 8.6, 11.4), CHROME, ALL)
    p.box("carrello", (9.2, 1.6, 4.6), (12.6, 2.6, 11.4), STEEL, SIDES + " up")
    p.box("salume", (9.4, 2.6, 5.4), (12.4, 5.4, 8.4), R(A, 33, 34, 39, 38), ALL)
    p.write()


def fruit_stand():
    f, t = "frutta_arance", "cose"
    top, slat = R(f, 0, 0, 16, 16), R(t, 50, 8, 64, 16)
    p = Piece("cassetta_frutta", f, t)
    p.box("cassetta", (1.6, 0, 3), (14.4, 4.6, 13), slat, SIDES + " up", {"up": top})
    p.write()
    p = Piece("espositore_frutta", f, t, ao=False)
    p.box("cassetta_avanti", (0.2, 5, 0.4), (15.8, 9, 8), slat, SIDES + " up down", {"up": R(f, 0, 0, 16, 8)}, turn=("x", 12, (8, 5, 8)))
    p.box("cassetta_dietro", (0.2, 10, 8.4), (15.8, 14, 15.8), slat, SIDES + " up down", {"up": R(f, 0, 8, 16, 16)}, turn=("x", 12, (8, 10, 15.8)))
    for k, (x, z, high) in enumerate(((0.4, 1.4, 5), (14.2, 1.4, 5), (0.4, 14, 11), (14.2, 14, 11))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.4, high, z + 1.4), slat, SIDES)
    p.write()


# ------------------------------------------------------------------ tobacco, chemist, tools, barber, clothes, jewels, books
V = "vestiti"


def trades():
    p = Piece("banco_tabacchi", B, A, ao=False)
    p.box("banco", (0, 0, 3), (16, 11, 13), WALNUT, SIDES)
    p.box("vetrinetta", (0, 11, 3), (16, 15, 13), PANE, "north south")
    p.box("ripiano", (0.2, 11, 3.2), (15.8, 11.2, 12.8), R(A, 33, 26, 47, 30), "up")
    p.box("piano", (0, 15, 2.6), (16, 16, 13.4), R(B, 16, 48, 32, 64), ALL)
    p.box("biglietti", (3, 16, 6), (8, 18.6, 9), R(A, 33, 19, 47, 24), SIDES + " up")
    p.write()
    p = Piece("banco_farmacia", A, B)
    p.box("banco", (0, 0, 3), (16, 14.8, 13), OAK, SIDES, {"north": R(A, 48, 48, 64, 64)})
    p.box("piano", (0, 14.8, 2.4), (16, 16, 13.6), PANE, SIDES + " up down", {"up": R(A, 50, 51, 54, 53)})
    p.write()
    poster("pannello_attrezzi", V, (0, 16, 16, 32), 16, 16, 0)
    p = Piece("poltrona_barbiere", V, ao=False)
    ox, chrome, iron = R(V, 16, 32, 32, 48), R(V, 16, 48, 32, 56), R(V, 16, 56, 32, 64)
    p.box("base", (4, 0, 4), (12, 1.4, 12), iron, SIDES + " up")
    p.box("colonna", (6.6, 1.4, 6.6), (9.4, 5.6, 9.4), chrome, SIDES)
    p.box("seduta", (2.6, 5.6, 2.6), (13.4, 8.6, 13), ox, ALL)
    p.box("schienale", (3.2, 8.6, 12), (12.8, 18, 14), ox, ALL, turn=("x", -8, (8, 8.6, 13)))
    p.box("poggiatesta", (5.4, 18.4, 13), (10.6, 21.4, 15), ox, ALL, turn=("x", -8, (8, 8.6, 13)))
    for k, x in enumerate((1.2, 13)):
        p.box("bracciolo_%d" % k, (x, 10, 3.6), (x + 1.8, 11.4, 13), ox, ALL)
        p.box("sostegno_%d" % k, (x + 0.4, 6.4, 7), (x + 1.4, 10, 8.4), chrome, SIDES)
    p.box("pedana", (4.6, 1.8, -1), (11.4, 2.6, 2), chrome, ALL)
    p.box("asta", (7.2, 2.2, 1), (8.8, 5.8, 3.4), chrome, SIDES)
    p.write()
    p = Piece("specchiera_barbiere", V, ao=False)
    p.box("specchiera", (0, 8, 14), (16, 32, 16), R(V, 48, 0, 49, 32), "north east west up", {"north": R(V, 48, 0, 64, 24)})
    p.box("mensola", (0, 12, 8), (16, 13.4, 14), R(V, 49, 26, 63, 28), ALL)
    p.box("flaconi", (1, 13.4, 12), (15, 17.4, 12), R(V, 49, 22, 63, 26), "north south")
    p.write()
    shelf("scaffale_scarpe", V, (32, 0, 48, 32), 6)
    poster("chiavi_albergo", V, (48, 32, 64, 48), 14, 13, 1.4)
    p = Piece("stand_abiti", V, ao=False)
    chrome = R(V, 16, 48, 32, 56)
    p.box("asta", (0.4, 17, 7.6), (15.6, 17.8, 8.4), chrome, ALL)
    for k, x in enumerate((0.6, 14.6)):
        p.box("montante_%d" % k, (x, 0, 7.6), (x + 0.8, 17, 8.4), chrome, SIDES)
        p.box("piede_%d" % k, (x, 0, 4), (x + 0.8, 0.8, 12), chrome, SIDES + " up")
    p.box("abiti_avanti", (0.4, 3, 6.6), (15.6, 18, 6.6), R(V, 0, 0, 16, 16), "north south")
    p.box("abiti_dietro", (0.4, 3, 9.4), (15.6, 18, 9.4), R(V, 16, 0, 32, 16), "north south")
    p.write()
    p = Piece("manichino", V)
    skin, dress = R(V, 0, 32, 8, 64), R(V, 8, 32, 16, 48)
    p.box("base", (4, 0, 4), (12, 0.8, 12), chrome, SIDES + " up")
    p.box("asta", (7.6, 0.8, 7.6), (8.4, 11, 8.4), chrome, SIDES)
    p.box("gonna", (4.2, 8, 5.4), (11.8, 17, 10.6), dress, ALL)
    p.box("busto", (4.8, 17, 6), (11.2, 25.6, 10), dress, ALL)
    p.box("collo", (7, 25.6, 7), (9, 27.4, 9), skin, SIDES)
    p.box("testa", (6.2, 27.2, 6), (9.8, 31.6, 10), skin, ALL)
    p.write()
    p = Piece("vetrinetta_gioielli", V, B, ao=False)
    p.box("mobile", (1, 0, 3), (15, 11, 13), WALNUT, SIDES)
    p.box("velluto", (1.2, 11, 3.2), (14.8, 11.6, 12.8), R(V, 17, 29, 20, 30), SIDES + " up", {"up": R(V, 16, 16, 32, 32)})
    p.box("vetro", (1, 11, 3), (15, 16, 13), PANE, SIDES + " up")
    p.write()
    p = Piece("banco_corallaro", V, B, "elettro", ao=False)
    for k in range(2):
        p.box("piano_%d" % k, (16 * k, 11, 2.4), (16 * k + 16, 12.6, 16), BENT, "north south up down" + (" west" if k == 0 else " east"))
    for k, (x, z) in enumerate(((0.8, 3), (29.6, 3), (0.8, 14), (29.6, 14))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.6, 11, z + 1.6), BENT, SIDES)
    p.box("cuscino", (10, 12.6, 4), (20, 13.2, 12), R(V, 17, 29, 20, 30), SIDES + " up", {"up": R(V, 16, 16, 32, 32)})
    p.box("lampada_stelo", (25.6, 12.6, 12), (26.4, 20, 12.8), CHROME, SIDES)
    p.box("lampada", (21.6, 19.4, 8), (26.4, 21, 12.8), R("elettro", 16, 32, 32, 40), ALL)
    p.box("attrezzi", (3, 12.7, 5), (8, 12.7, 11), R(V, 1, 17, 14, 31), "up")
    p.write()
    p = Piece("tavolo_libri", V, B)
    p.box("piano", (0, 11, 0), (16, 12.4, 16), BENT, ALL, {"up": R(V, 32, 32, 48, 48)})
    for k, (x, z) in enumerate(((1, 1), (13.4, 1), (1, 13.4), (13.4, 13.4))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.6, 11, z + 1.6), BENT, SIDES)
    p.box("pila", (9, 12.4, 2), (14, 15.4, 8), R(V, 33, 33, 37, 39), SIDES + " up")
    p.write()


# ------------------------------------------------------------------ the offices
U, E, W = "ufficio", "elettro", "mobili_noce"
GREY, LAMINATE = R(U, 112, 16, 128, 32, True), R(U, 96, 16, 112, 32, True)
DARK, DARK_LYING = R(W, 0, 32, 16, 48, True), R(W, 16, 32, 32, 48, True)


def computer(p, x, y, z):
    """The screen looks at whoever sits behind the desk, to the south."""
    beige, black = R(E, 32, 48, 48, 64), R(E, 16, 56, 32, 64, True)
    p.box("monitor", (x, y + 1.4, z), (x + 9, y + 8, z + 1.4), black, ALL, {"south": R(E, 0, 48, 16, 64)})
    p.box("monitor_piede", (x + 3.4, y, z - 0.4), (x + 5.6, y + 1.4, z + 1.8), black, SIDES)
    p.box("tastiera", (x + 0.6, y, z + 3), (x + 8.4, y + 0.6, z + 6), beige, SIDES + " up", {"up": R(E, 16, 48, 32, 56)})


def offices():
    p = Piece("scrivania_ufficio", U, E, ao=False)
    for k in range(2):
        p.box("piano_%d" % k, (16 * k, 11, 1.6), (16 * k + 16, 12.2, 15), LAMINATE, "north south up down" + (" west" if k == 0 else " east"))
    p.box("pannello", (1, 3, 2.4), (31, 11, 3), GREY, "north south")
    for k, (x, z) in enumerate(((0.8, 2), (30, 2), (0.8, 13.4), (30, 13.4))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.2, 11, z + 1.2), GREY, SIDES)
    computer(p, 12, 12.2, 5)
    p.box("faldoni", (24, 12.2, 4), (30.4, 18, 10), R(U, 16, 0, 32, 16), SIDES + " up", {"up": R(U, 16, 16, 32, 32)})
    p.box("fogli", (3, 12.3, 5), (8.4, 12.3, 12), R(U, 32, 24, 48, 40), "up")
    p.write()
    p = Piece("schedario", U, ao=False)
    p.box("corpo", (0.8, 0, 4), (15.2, 21.6, 16), R(U, 0, 0, 1, 24), "north east west up", {"north": R(U, 0, 0, 16, 24)})
    p.write()
    p = Piece("pila_pratiche", U)
    side, top = R(U, 16, 0, 32, 16), R(U, 16, 16, 24, 24)
    p.box("pila_1", (1.4, 0, 4), (8, 7.4, 13), side, SIDES + " up", {"up": top}, turn=("y", 6, (5, 0, 8)))
    p.box("pila_2", (8.4, 0, 5), (14.8, 4.6, 14), side, SIDES + " up", {"up": R(U, 24, 16, 32, 24)}, turn=("y", -9, (11, 0, 9)))
    p.box("pila_3", (2, 7.4, 5), (7.4, 10, 12), side, SIDES + " up", {"up": top}, turn=("y", -14, (5, 7, 8)))
    p.write()
    p = Piece("sportello", U, B, ao=False)
    for k in range(2):
        p.box("banco_%d" % k, (16 * k, 0, 4), (16 * k + 16, 15, 12), LAMINATE, "north south" + (" west" if k == 0 else " east"))
        p.box("piano_%d" % k, (16 * k, 15, 2), (16 * k + 16, 16.2, 13.6), GREY, "north south up down" + (" west" if k == 0 else " east"))
        p.box("vetro_%d" % k, (16 * k, 18, 7.6), (16 * k + 16, 30, 7.6), PANE, "north south")
    p.box("telaio", (0, 30, 7), (32, 31.4, 8.2), GREY, ALL)
    for k, x in enumerate((0, 31)):
        p.box("montante_%d" % k, (x, 16.2, 7), (x + 1, 30, 8.2), GREY, SIDES)
    p.box("cartello", (10, 26, 7), (22, 29.4, 7.4), R(U, 50, 34, 58, 35), "north south east west up down", {"north": R(U, 33, 25, 47, 27)})
    p.write()
    p = Piece("eliminacode", U, ao=False)
    p.box("base", (4, 0, 4), (12, 1, 12), GREY, SIDES + " up")
    p.box("corpo", (5, 1, 6), (11, 22, 11), R(U, 32, 18, 40, 24), ALL, {"north": R(U, 32, 0, 40, 24)})
    p.write()
    p = Piece("panca_attesa", U, ao=False)
    seat = R(U, 112, 40, 128, 56)
    for k in range(2):
        p.box("seduta_%d" % k, (16 * k + 0.4, 7, 4), (16 * k + 15.6, 8.2, 12), seat, ALL)
        p.box("schienale_%d" % k, (16 * k + 0.4, 9.4, 12), (16 * k + 15.6, 17, 13), seat, ALL, turn=("x", -6, (8, 9, 12.4)))
    p.box("barra", (1, 5.8, 7.4), (31, 7, 8.8), GREY, ALL)
    for k, x in enumerate((4, 26.4)):
        p.box("gamba_%d" % k, (x, 0, 4), (x + 1.6, 5.8, 12.4), GREY, SIDES)
    p.write()
    p = Piece("bandiere_ufficio", U, W, ao=False)
    p.box("base", (3, 0, 5), (13, 1.4, 11), DARK, SIDES + " up")
    for k, (x, region) in enumerate(((5.4, (40, 0, 52, 20)), (10, (52, 0, 64, 20)))):
        p.box("asta_%d" % k, (x, 1.4, 7.6), (x + 0.6, 31.4, 8.2), R(U, 112, 18, 128, 19), SIDES + " up")
        p.box("drappo_%d" % k, (x - 3, 9, 7.2 - k * 0.8), (x + 3.6, 30, 7.2 - k * 0.8), R(U, *region), "north south")
    p.write()
    # over the door of a public building: two poles leaning out of the wall, the cloths hanging from them
    p = Piece("bandiere_facciata", U, ao=False)
    p.box("piastra", (3.4, 6, 15), (12.6, 10, 16), GREY, "north east west up down")
    for k, (x, region) in enumerate(((4.6, (40, 0, 52, 20)), (11.4, (52, 0, 64, 20)))):
        p.box("asta_%d" % k, (x - 0.4, 7.6, -2), (x + 0.4, 8.4, 15.4), R(U, 112, 18, 128, 19), ALL, turn=("x", 40, (8, 8, 15.4)))
        p.box("drappo_%d" % k, (x, -5, 3.4), (x, 16, 12.4), R(U, *region), "east west")
    p.write()
    p = Piece("fotocopiatrice", U, E, ao=False)
    p.box("corpo", (1, 0, 3), (15, 14, 15), R(U, 1, 37, 3, 39), SIDES, {"north": R(U, 0, 24, 16, 40)})
    p.box("coperchio", (0.6, 14, 2.6), (15.4, 16, 15.4), R(E, 16, 56, 32, 64, True), ALL)
    p.write()
    p = Piece("distributore_acqua", U, E, ao=False)
    white = R(E, 48, 32, 64, 48, True)
    p.box("corpo", (3.6, 0, 4), (12.4, 15, 13), white, ALL)
    p.box("rubinetti", (5.4, 10, 3), (10.6, 11.6, 4), R(E, 16, 56, 32, 64), ALL)
    p.box("boccione", (4.4, 15, 4.8), (11.6, 23.6, 12.2), R(U, 80, 48, 96, 64), ALL)
    p.write()
    p = Piece("bancomat", U, E, ao=False)
    p.box("corpo", (1.6, 0, 7), (14.4, 26, 16), R(U, 17, 62, 19, 64), "north east west up", {"north": R(U, 16, 48, 32, 64)})
    p.write()
    poster("lavagna_indagini", U, (64, 0, 96, 16), 31, 15, 0.6, 0.8, True)
    poster("menabo", U, (64, 16, 96, 32), 30, 15, 0.6, 0.8, True)
    poster("lavagna_scuola", U, (96, 0, 128, 16), 32, 16, 0, 0.9, True)
    poster("manifesto_comitato", U, (48, 20, 60, 36), 11, 15, 0.6, 0.2)
    poster("carta_geografica", U, (48, 48, 64, 64), 15, 14, 1, 0.4)
    p = Piece("scritta_legge", U, ao=False)
    for k in range(3):
        p.box("marmo_%d" % k, (16 * k, 4, 15), (16 * k + 16, 11, 16), R(U, 0, 47, 8, 48), "north up down" + (" west" if k == 2 else " east" if k == 0 else ""),
              {"north": R(U, 112 * (2 - k) / 3, 40, 112 * (3 - k) / 3, 48)})
    p.write()


def justice():
    p = Piece("banco_corte", U, W, ao=False)
    green = R(U, 0, 48, 16, 64)
    p.box("fronte", (0, 0, 2), (16, 17, 4), DARK, "north south up", {"north": R(W, 0, 48, 16, 64)})
    p.box("cimasa", (0, 17, 1.4), (16, 18.2, 6), DARK_LYING, "north south up down")
    p.box("piano", (0, 12, 4), (16, 13.2, 13), DARK_LYING, "south up down", {"up": green})
    p.box("fianchi", (0, 0, 4), (16, 12, 12), DARK, "east west")
    p.write()
    p = Piece("banco_testimone", W, E)
    p.box("fronte", (2, 0, 2), (14, 15, 3.6), DARK, ALL, {"north": R(W, 0, 48, 16, 64)})
    for k, x in enumerate((2, 12.6)):
        p.box("fianco_%d" % k, (x, 0, 3.6), (x + 1.4, 15, 11), DARK, ALL)
    p.box("leggio", (3, 15, 1.6), (13, 16, 7), DARK_LYING, ALL)
    p.box("microfono", (7.6, 16, 3), (8.2, 20, 3.6), R(E, 16, 56, 32, 64), SIDES + " up")
    p.write()
    p = Piece("banco_piantone", W, U, E, ao=False)
    for k in range(2):
        p.box("banco_%d" % k, (16 * k, 0, 3), (16 * k + 16, 16, 6), DARK, "north south" + (" west" if k == 0 else " east"), {"north": R(W, 0, 48, 16, 64)})
        p.box("piano_%d" % k, (16 * k, 16, 2), (16 * k + 16, 17.2, 9), DARK_LYING, "north south up down" + (" west" if k == 0 else " east"))
        p.box("scrittoio_%d" % k, (16 * k, 11, 6), (16 * k + 16, 12, 14), DARK_LYING, "south up down" + (" west" if k == 0 else " east"))
    p.box("registro", (6, 17.3, 3.4), (13, 17.9, 8), R(U, 33, 27, 47, 39), SIDES + " up")
    p.box("telefono", (22, 17.2, 4), (26, 19, 7.6), R(E, 16, 56, 32, 64), ALL)
    p.write()
    p = Piece("branda_cella", U, ao=False)
    concrete = R(U, 64, 48, 80, 64, True)
    p.box("muretto", (0, 0, 2), (32, 5.6, 16), concrete, SIDES)
    p.box("materasso", (0.6, 5.6, 2.4), (31.4, 8, 15.6), R(U, 32, 48, 48, 64), SIDES + " up")
    p.box("cuscino", (1.6, 8, 4), (7.4, 9.6, 14), R(U, 32, 48, 48, 52), SIDES + " up")
    p.write()
    p = Piece("pila_giornali", U)
    paper, page = R(U, 33, 27, 47, 28), R(U, 32, 24, 48, 40)
    p.box("pila_1", (2, 0, 4), (9, 6, 13), paper, SIDES + " up", {"up": page})
    p.box("pila_2", (9.4, 0, 3), (15, 3.4, 11), paper, SIDES + " up", {"up": page}, turn=("y", 10, (12, 0, 7)))
    p.write()


def school_and_health():
    p = Piece("banco_scuola", U, B, ao=False)
    p.box("piano", (1.6, 10.6, 0.6), (14.4, 11.6, 8), BENT, ALL)
    p.box("sottobanco", (2.4, 8.6, 1.4), (13.6, 9, 7.6), GREY, ALL)
    p.box("seduta", (4, 6.8, 9.6), (12, 7.6, 15), BENT, ALL)
    p.box("schienale", (4, 9.6, 14.6), (12, 13.6, 15.4), BENT, ALL)
    for k, (x, z, high) in enumerate(((2, 1, 10.6), (13, 1, 10.6), (2, 6.8, 10.6), (13, 6.8, 10.6), (4.4, 10, 6.8), (10.8, 10, 6.8), (4.4, 14.6, 13), (10.8, 14.6, 13))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 0.8, high, z + 0.8), GREY, SIDES)
    p.box("quaderno", (4, 11.7, 2), (10, 11.7, 7), R(U, 96, 48, 112, 64), "up")
    p.write()
    p = Piece("lettino_medico", U, ao=False)
    couch = R(U, 32, 48, 48, 64)
    for k in range(2):
        p.box("lettino_%d" % k, (16 * k + (0.6 if k == 0 else 0), 10, 3.4), (16 * k + (16 if k == 0 else 15.4), 12.6, 14), couch, "north south up down" + (" west" if k == 0 else " east"))
    p.box("testata", (1, 12.6, 3.8), (9, 14.4, 13.6), couch, SIDES + " up", turn=("z", 14, (9, 12.6, 8)))
    for k, (x, z) in enumerate(((2, 4), (28.8, 4), (2, 12), (28.8, 12))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.2, 10, z + 1.2), GREY, SIDES)
    p.write()
    p = Piece("cyclette", V, B)
    iron, chrome = R(V, 16, 56, 32, 64), R(V, 16, 48, 32, 56)
    p.box("base", (7.2, 0, 1), (8.8, 1.6, 15), iron, SIDES + " up")
    for k, z in enumerate((1, 13.6)):
        p.box("piede_%d" % k, (4, 0, z), (12, 1.6, z + 1.6), iron, SIDES + " up")
    p.box("volano", (7, 1.6, 2.4), (9, 8, 8.4), R(V, 33, 49, 35, 51), ALL)
    p.box("sella_asta", (7.5, 1.6, 10.8), (8.5, 12.4, 11.8), chrome, SIDES)
    p.box("sella", (5.8, 12.4, 9.4), (10.2, 14, 13.6), iron, ALL)
    p.box("manubrio_asta", (7.5, 6, 3.4), (8.5, 17, 4.4), chrome, SIDES)
    p.box("manubrio", (4, 17, 3), (12, 18, 4.4), iron, ALL)
    p.write()
    p = Piece("panca_pesi", V, ao=False)
    ox = R(V, 16, 32, 32, 48)
    p.box("panca", (5, 6.4, -12), (11, 8.4, 10), ox, ALL)
    for k, z in enumerate((-10.6, 7)):
        p.box("gamba_%d" % k, (6.6, 0, z), (9.4, 6.4, z + 1.6), iron, SIDES)
    for k, x in enumerate((1.4, 13)):
        p.box("montante_%d" % k, (x, 0, 11), (x + 1.6, 16, 12.6), iron, SIDES + " up")
        p.box("disco_%d" % k, (x - 1.2 if k == 0 else x + 1.8, 12.6, 8.4), (x - 0.2 if k == 0 else x + 2.8, 20.6, 15.2), R(V, 33, 49, 35, 51), ALL)
    p.box("bilanciere", (-0.6, 16, 11.2), (16.6, 17, 12.2), chrome, ALL)
    p.write()
    p = Piece("sacco_boxe", V, ao=False)
    p.box("catena", (7.7, 12, 7.7), (8.3, 16, 8.3), chrome, SIDES)
    p.box("sacco", (4.6, -10, 4.6), (11.4, 12, 11.4), ox, ALL)
    p.write()


def church():
    c = "chiesa"
    iron, wax, marble = R(c, 0, 8, 16, 16), R(c, 8, 0, 16, 8), R(c, 16, 16, 32, 32, True)
    p = Piece("banco_chiesa", W, ao=False)
    for k in range(2):
        end = " west" if k == 0 else " east"
        p.box("seduta_%d" % k, (16 * k, 6.4, 6), (16 * k + 16, 7.4, 13.4), DARK_LYING, "north south up down" + end)
        p.box("schienale_%d" % k, (16 * k, 7.4, 13.4), (16 * k + 16, 15.4, 14.6), DARK, "north south up" + end)
        p.box("inginocchiatoio_%d" % k, (16 * k, 2.6, 15), (16 * k + 16, 3.6, 18), DARK_LYING, "north south up down" + end)
    for k, x in enumerate((0, 30.6)):
        p.box("fianco_%d" % k, (x, 0, 5.4), (x + 1.4, 11, 15), DARK, ALL)
    p.write()
    p = Piece("banco_chiesa_corto", W, ao=False)
    p.box("seduta", (0, 6.4, 6), (16, 7.4, 13.4), DARK_LYING, "north south up down")
    p.box("schienale", (0, 7.4, 13.4), (16, 15.4, 14.6), DARK, "north south up")
    p.box("inginocchiatoio", (0, 2.6, 15), (16, 3.6, 18), DARK_LYING, "north south up down")
    for k, x in enumerate((0, 14.6)):
        p.box("fianco_%d" % k, (x, 0, 5.4), (x + 1.4, 11, 15), DARK, ALL)
    p.write()
    p = Piece("candeliere_votivo", c, ao=False)
    p.box("base", (3, 0, 3.6), (13, 1, 14.4), iron, SIDES + " up")
    for k, x in enumerate((4, 11)):  # every shelf on its own two legs
        for j, (z, high) in enumerate(((4.4, 10), (8.4, 12.6), (12.4, 15.2))):
            p.box("gamba_%d%d" % (k, j), (x, 1, z), (x + 1, high, z + 1.2), iron, SIDES)
    for k, (y, z) in enumerate(((10, 3), (12.6, 7), (15.2, 11))):
        p.box("ripiano_%d" % k, (1, y, z), (15, y + 0.6, z + 4), iron, ALL)
    for k in range(3):
        y, z = (10, 12.6, 15.2)[k] + 0.6, (3, 7, 11)[k] + 1.4
        for j, x in enumerate((2.4, 5.6, 8.8, 12)):
            if (j * 2 + k) % 4 == 3:
                continue
            p.box("lumino_%d%d" % (k, j), (x, y, z), (x + 1.4, y + 1.6, z + 1.4), wax, SIDES + " up")
            p.box("fiamma_%d%d" % (k, j), (x + 0.5, y + 1.6, z + 0.5), (x + 0.9, y + 2.8, z + 0.9), R(c, 0, 0, 8, 8), SIDES + " up")
    p.write()
    p = Piece("leggio", W, U)
    p.box("base", (4, 0, 5), (12, 1.4, 12), DARK, SIDES + " up")
    p.box("colonna", (7, 1.4, 7.6), (9, 14, 9.6), DARK, SIDES)
    p.box("piano", (3, 14.4, 4.4), (13, 15.6, 12.4), DARK_LYING, ALL, turn=("x", 25, (8, 14.4, 8.4)))
    p.box("libro", (4, 15.6, 5), (12, 16.4, 11.6), R(U, 33, 28, 47, 39), SIDES + " up", turn=("x", 25, (8, 14.4, 8.4)))
    p.write()
    p = Piece("acquasantiera", c)
    p.box("base", (5, 0, 5), (11, 1.6, 11), marble, SIDES + " up")
    p.box("colonna", (6.6, 1.6, 6.6), (9.4, 11, 9.4), marble, SIDES)
    p.box("vasca", (3.6, 11, 3.6), (12.4, 14.6, 12.4), marble, ALL)
    p.write()
    p = Piece("fiori_chiesa", c, B, ao=False)
    p.box("vaso", (5.4, 0, 5.4), (10.6, 6, 10.6), R(B, 48, 40, 64, 48), SIDES + " up")
    for k, angle in enumerate((45, -45)):
        p.box("fiori_%d" % k, (0, 4, 8), (16, 20, 8), R(c, 0, 16, 16, 32), "north south", turn=("y", angle, (8, 8, 8)))
    p.write()
    p = Piece("confessionale", W, c, ao=False)
    for k in range(2):
        end = " west" if k == 0 else " east"
        p.box("corpo_%d" % k, (16 * k, 0, 4), (16 * k + 16, 34, 16), DARK, "north" + end, {"north": R(W, 0, 0, 16, 32)} if k else None)
    p.box("tenda", (2, 1.4, 3.8), (14, 28, 3.8), R(c, 16, 0, 32, 16), "north")
    p.box("cornice", (-0.6, 34, 3), (32, 37, 16), DARK_LYING, ALL)
    p.write()


def local_things():
    """What is seen in the kitchens, at the fishmonger's and at the bars of Trapani and not elsewhere. They stand on a table or on a
    counter: the board is four pixels under the cell of a low table, at its floor for a counter."""
    t = "tavola"
    clay, glaze, steel = R(t, 0, 0, 16, 16, True), R(t, 16, 0, 32, 16), R(t, 32, 0, 48, 16, True)
    # the couscous steamer on its pot, sealed all round with dough
    p = Piece("cuscusiera", t, ao=False)
    p.box("pentola", (4.4, 0, 4.4), (11.6, 5, 11.6), steel, SIDES + " up")
    for k, x in enumerate((3.4, 11.6)):
        p.box("manico_%d" % k, (x, 3, 7), (x + 1, 3.8, 9), steel, ALL)
    p.box("cordone", (4, 4.8, 4), (12, 5.8, 12), R(t, 48, 0, 64, 16), SIDES + " up down")
    p.box("cuscusiera", (4.6, 5.8, 4.6), (11.4, 11, 11.4), clay, SIDES)
    p.box("bordo", (4.2, 10.6, 4.2), (11.8, 11.6, 11.8), clay, SIDES + " up down", {"up": R(t, 48, 0, 64, 16)})
    p.write()
    # the wide glazed bowl where the semolina is worked with the fingers
    p = Piece("mafaradda", t, ao=False)
    p.box("fondo", (3.6, 0, 3.6), (12.4, 1, 12.4), clay, SIDES + " down")
    for name, a, b in (("nord", (2, 1, 2), (14, 4, 3)), ("sud", (2, 1, 13), (14, 4, 14)), ("ovest", (2, 1, 3), (3, 4, 13)), ("est", (13, 1, 3), (14, 4, 13))):
        p.box("sponda_" + name, a, b, clay, SIDES + " up down", {"up": glaze})
    p.box("semola", (3, 1, 3), (13, 2.2, 13), R(t, 48, 0, 64, 16), "up")
    p.write()
    # the head of the swordfish on the ice, the sword up
    p = Piece("testa_pesce_spada", t, ao=False)
    p.box("ghiaccio", (2, 0, 3), (14, 2, 13), R(t, 32, 16, 48, 32), SIDES + " up")
    p.box("testa", (4, 2, 5.6), (12, 8, 10.4), R(t, 8, 16, 24, 24), "north south up", {"up": R(t, 8, 16, 24, 18), "south": R(t, 24, 16, 8, 24)})
    p.box("taglio", (3.8, 2, 5.6), (4, 8, 10.4), R(t, 0, 24, 16, 32), "east west")
    p.box("muso", (12, 3, 6.4), (14, 7, 9.6), R(t, 16, 17, 24, 23), ALL)
    p.box("spada", (12.4, 6, 7.4), (13.6, 22, 8.6), R(t, 0, 16, 2, 24), ALL, turn=("z", -14, (13, 6, 8)))
    p.box("pinna", (6, 8, 7.8), (9, 12, 8.2), R(t, 2, 16, 6, 19), ALL)
    p.write()
    # the tray of pastries wrapped for the Sunday lunch
    p = Piece("guantiera", t, ao=False)
    p.box("guantiera", (2.6, 0, 4), (13.4, 4, 12), R(t, 32, 32, 48, 40), SIDES + " up", {"up": R(t, 48, 16, 64, 32)})
    p.box("fiocco", (6.4, 4, 7), (9.6, 5.2, 9), R(t, 54, 22, 58, 26), SIDES + " up")
    p.write()
    # sugar, napkins and the newspaper of the day on the little tables of a bar, four pixels lower
    p = Piece("set_tavolo_bar", t, ao=False)
    p.box("zuccheriera", (5, -4, 6), (6.8, -1.6, 7.8), R(t, 16, 32, 32, 40), SIDES + " up")
    p.box("tovaglioli", (5, -4, 9), (7.4, -1.8, 10.2), R(t, 16, 40, 32, 48), SIDES + " up")
    p.box("giornale", (8, -4, 5.4), (11.6, -3.6, 10.6), R(t, 0, 46, 16, 47), SIDES + " up", {"up": R(t, 0, 32, 16, 48)})
    p.write()


def tables_and_stores():
    d = "piatti_pomodoro"
    p = Piece("coperto", B, d, ao=False)
    for k, (x, z) in enumerate(((8, 3.4), (8, 12.6))):
        p.box("piatto_%d" % k, (x - 2.6, -3.8, z - 2.6), (x + 2.6, -3.2, z + 2.6), R(d, 1, 2, 3, 3), SIDES + " up", {"up": R(d, 0, 0, 8, 8)})
        p.box("pietanza_%d" % k, (x - 1.5, -3.2, z - 1.5), (x + 1.5, -2.2, z + 1.5), R(d, 0, 8, 8, 12), SIDES + " up", {"up": R(d, 8, 0, 16, 8)})
        p.box("bicchiere_%d" % k, (x + 2.8, -3.8, z - 2), (x + 4, -1.4, z - 0.8), R(d, 8, 8, 12, 16), SIDES + " up")
    p.box("caraffa", (4, -3.8, 7), (6, 0, 9), PANE, SIDES + " up")
    p.box("bottiglia", (10.4, -3.8, 7.2), (11.8, -0.4, 8.6), R(d, 12, 8, 16, 16), SIDES + " up")
    p.box("collo", (10.8, -0.4, 7.6), (11.4, 1.6, 8.2), R(d, 12, 8, 13, 10), SIDES + " up")
    p.write()
    local_things()
    t = "tovaglie"
    for name in ("biliardo", "biliardo_in_gioco"):  # the second without its balls: while somebody plays they are drawn where they run (phase 32)
        p = Piece(name, t, W, B, ao=False)
        green = R(t, 49, 1, 51, 3)
        for x in range(3):
            for z in range(2):
                p.box("panno_%d%d" % (x, z), (16 * x, 11.6, -16 * z), (16 * x + 16, 12, 16 - 16 * z), green, "up")
                p.box("cassa_%d%d" % (x, z), (16 * x, 8.6, -16 * z), (16 * x + 16, 11.6, 16 - 16 * z), DARK, "down" + (" west" if x == 0 else " east" if x == 2 else "") + (" south" if z == 0 else " north"))
        for k, z in enumerate((-16, 14.4)):
            for j in range(3):
                p.box("sponda_%d%d" % (k, j), (16 * j, 12, z), (16 * j + 16, 13.4, z + 1.6), DARK_LYING, "north south up")
        for k, x in enumerate((0, 46.4)):
            for j in range(2):
                p.box("testa_%d%d" % (k, j), (x, 12, -16 * j), (x + 1.6, 13.4, 16 - 16 * j), DARK_LYING, "east west up")
        for k, (x, z) in enumerate(((2, -13.6), (43, -13.6), (2, 10.6), (43, 10.6))):
            p.box("gamba_%d" % k, (x, 0, z), (x + 3, 8.6, z + 3), DARK, SIDES)
        for k, (x, z, colour) in enumerate(() if name != "biliardo" else ((12, 2, R(B, 49, 35, 51, 37)), (30, -6, R(B, 33, 2, 35, 4)), (34, 4, R(B, 43, 9, 45, 11)))):
            p.box("bilia_%d" % k, (x, 12, z), (x + 1.2, 13.2, z + 1.2), colour, SIDES + " up")
        p.write()
    wood = R("cose", 50, 8, 64, 16)
    p = Piece("cassa_legno", "cose")
    for k, y in enumerate((0, 4.8, 9.6)):
        p.box("asse_%d" % k, (1, y, 1), (15, y + 4, 15), wood, ALL)
    for k, (x, z) in enumerate(((0.6, 0.6), (13.4, 0.6), (0.6, 13.4), (13.4, 13.4))):
        p.box("spigolo_%d" % k, (x, 0, z), (x + 2, 14, z + 2), wood, SIDES + " up")
    p.write()
    p = Piece("pallet", "cose", ao=False)
    for k in range(4):
        p.box("asse_%d" % k, (0.4, 2, 0.4 + 4 * k), (15.6, 2.8, 3 + 4 * k), wood, ALL)
    for k, x in enumerate((0.6, 7, 13.4)):
        p.box("trave_%d" % k, (x, 0, 0.4), (x + 2, 2, 15.2), wood, SIDES + " down")
    p.box("sacchi_1", (1, 2.8, 1), (15, 7, 15), R("cose", 0, 0, 7, 10), SIDES + " up")
    p.box("sacchi_2", (1.6, 7, 1.6), (14.4, 11, 14.4), R("cose", 0, 0, 7, 10), SIDES + " up")
    p.write()


if __name__ == "__main__":
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(os.path.join(ART, "botteghe"), exist_ok=True)
    shop_window()
    true_window()
    coffee()
    food()
    bakery_and_meat()
    fruit_stand()
    trades()
    offices()
    justice()
    school_and_health()
    church()
    tables_and_stores()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
