#!/usr/bin/env python3
"""
The first draft of what stands inside the houses of Trapani (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 3), with the
measures of the study: the boxes of each piece with their texture coordinates, as Java block models that the Blockbench MCP
imports into art/blockbench/interni. From there on the .bbmodel is the source: checked, rendered, corrected and exported with the
MCP like the rest of the furniture.

    python tools/gen_interni.py                        writes the drafts (art/blockbench/bozze/.../block/interni)
    python tools/blockbench_mcp.py porta interni       takes them through the MCP: projects, checks, exports

Drawn facing north: whoever uses a piece stands at z < 0, the wall is behind it at z = 16. A piece longer than a block goes on to
the east (x + 16), a taller one upwards, a bed or a deep counter towards whoever stands before it (z - 16).
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import ART, PACK, Paint, Piece

draft.OUT = os.path.join(PACK, "models", "block", "interni")
draft.SIZES.update({"bagno": 64, "elettro": 64, "quadri": 64, "cose": 64, "letto_ferro": (64, 32), "tovaglie": (64, 32), "paglia": 32})
for finish in ("noce", "castagno", "bianco"):
    draft.SIZES["mobili_" + finish] = 64
for cloth in ("crema", "bordeaux", "azzurro", "verde", "rosa"):
    draft.SIZES["letto_" + cloth] = 64
for cloth in ("verde", "bordeaux", "grigio", "beige"):
    draft.SIZES["divano_" + cloth] = 32
for kind in ("muratura", "legno", "bianca"):
    draft.SIZES["cucina_" + kind] = 64
ALL = "north south east west up down"
SIDES = "north south east west"


def R(texture, x0, y0, x1, y1, crop=False):
    return Paint(texture, x0, y0, x1, y1, crop)


# ------------------------------------------------------------------ the furniture of wood
W = "mobili_noce"
UPRIGHT, LYING, DARK, MARBLE = R(W, 0, 32, 16, 48, True), R(W, 16, 32, 32, 48, True), R(W, 16, 48, 32, 64, True), R(W, 48, 32, 64, 48, True)


def wardrobe():
    p = Piece("armadio", W, ao=False)
    p.box("corpo", (0, 1, 5), (16, 30, 16), UPRIGHT, "north east west", {"north": R(W, 0, 2, 16, 31)})
    p.box("cimasa", (-0.3, 30, 4.2), (16.3, 32, 16), LYING, "north east west up down", {"north": R(W, 0, 0, 16, 2)})
    p.box("zoccolo", (0.4, 0, 6), (15.6, 1, 16), DARK, "north east west")
    p.write()


def sideboard():
    p = Piece("credenza", W, ao=False)
    p.box("base", (0, 0.8, 5), (16, 13.6, 16), UPRIGHT, "north east west", {"north": R(W, 16, 18, 32, 31)})
    p.box("piano", (-0.2, 13.6, 4.4), (16.2, 14.6, 16), MARBLE, "north east west up down")
    p.box("alzata", (0.6, 14.6, 8), (15.4, 30, 16), UPRIGHT, "north east west", {"north": R(W, 16, 1, 32, 17)})
    p.box("cimasa", (0, 30, 7.2), (16, 31.6, 16), LYING, "north east west up down")
    p.box("zoccolo", (0.6, 0, 6), (15.4, 0.8, 16), DARK, "north east west")
    p.write()


def bookcase():
    p = Piece("libreria", W, ao=False)
    p.box("corpo", (0, 0, 9.4), (16, 32, 16), UPRIGHT, "north east west up", {"north": R(W, 32, 0, 48, 32), "up": LYING})
    p.write()


def drawers():
    """The chest of drawers of the bedroom, its marble top, the mirror tilted over it."""
    p = Piece("como", W, "bagno", ao=False)
    p.box("corpo", (0.2, 1, 6), (15.8, 13, 16), UPRIGHT, "north east west", {"north": R(W, 48, 1, 64, 14)})
    p.box("piano", (-0.2, 13, 5.4), (16.2, 14, 16), MARBLE, "north east west up down")
    p.box("zoccolo", (0.8, 0, 6.8), (15.2, 1, 16), DARK, "north east west")
    p.box("specchio", (2, 16.4, 14.4), (14, 29.4, 15.4), UPRIGHT, "north south east west up", {"north": R(W, 32, 32, 48, 48)})
    p.box("sostegni", (2.6, 14, 14.8), (13.4, 16.4, 15.4), LYING, "north south")
    p.box("boccette", (3, 14, 9), (7, 17, 9), R("bagno", 48, 32, 52, 35), "north south")
    p.write()


def bedside():
    p = Piece("comodino", W, "elettro")
    p.box("corpo", (2.4, 2, 6.4), (13.6, 10, 16), UPRIGHT, "north east west down", {"north": R(W, 50, 15, 62, 24)})
    p.box("piano", (2, 10, 6), (14, 10.8, 16), MARBLE, "north east west up down")
    for k, x in enumerate((2.6, 12)):
        p.box("piede_%d" % k, (x, 0, 6.8), (x + 1.4, 2, 8.2), UPRIGHT, SIDES)
    brass = R("elettro", 16, 40, 32, 48, True)
    p.box("lume_base", (6.6, 10.8, 9.8), (9.4, 11.6, 12.6), brass, SIDES + " up")
    p.box("lume_stelo", (7.6, 11.6, 10.8), (8.4, 14, 11.6), brass, SIDES)
    p.box("paralume", (5.2, 14, 8.4), (10.8, 18, 14), R("elettro", 16, 32, 32, 40), ALL)
    p.write()


def desk():
    """Two blocks long: the drawers to the left of whoever sits, the lamp and the books on the other side."""
    p = Piece("scrivania", W, "elettro", ao=False)
    p.box("piano", (0, 11, 2.4), (32, 12.2, 16), LYING, "north south east west down up", {"up": R(W, 16, 32, 32, 48)})
    p.box("cassettiera", (19.6, 0.6, 3.4), (31.4, 11, 16), UPRIGHT, "north east west", {"north": R(W, 48, 24, 64, 32)})
    p.box("fianco", (0.6, 0, 3.4), (1.8, 11, 16), UPRIGHT, SIDES)
    p.box("schienale", (1.8, 4, 14.4), (19.6, 11, 15.4), UPRIGHT, "north south")
    black = R("elettro", 16, 56, 32, 64, True)
    p.box("lampada_base", (2.4, 12.2, 10.4), (5.6, 12.8, 13.6), black, SIDES + " up")
    p.box("lampada_stelo", (3.7, 12.8, 11.7), (4.3, 18.4, 12.3), black, SIDES)
    p.box("lampada", (2.6, 18.2, 8.6), (5.4, 20, 12.6), R("elettro", 16, 32, 32, 40), ALL, turn=("x", 12, (4, 19, 11)))
    p.box("libri", (25.6, 12.2, 10.6), (30.8, 15.6, 14.8), R(W, 33, 2, 45, 8), "north south up")
    p.box("foglio", (10, 12.3, 4.4), (15, 12.3, 10.4), R("elettro", 48, 32, 64, 48), "up", turn=("y", 8, (12, 12.3, 7)))
    p.write()


# ------------------------------------------------------------------ beds
B = "letto_crema"


def mattress(p, x1, low, high, foot, region):
    """What lies on a bed: the head at the wall, the blanket hanging at the sides and at the foot."""
    u0, u1 = region
    p.box("materasso", (1, low, foot), (x1 - 1, high, 15), R(B, 0, 32, 32, 40), "north east west up",
          {"up": R(B, u0, 0, u1, 32), "north": R(B, 0, 40, u1 - u0, 48)}, flip="up", spin="up")


def iron_bed():
    p = Piece("letto_ferro", B, "letto_ferro", ao=False)
    mattress(p, 32, 4.6, 9.4, -14.6, (0, 32))
    for k, x in enumerate((2.4, 17)):
        p.box("cuscino_%d" % k, (x, 9.2, 7.6), (x + 12.6, 11.4, 14.4), R(B, 44, 32, 52, 40), "north east west up", {"up": R(B, 32, 32, 44, 40)}, turn=("x", 6, (16, 9.4, 14)))
    p.box("testiera", (0, 0, 15.3), (32, 22, 15.3), R("letto_ferro", 0, 0, 32, 22), "north south", flip="south")
    p.box("pediera", (0, 0, -15.2), (32, 14, -15.2), R("letto_ferro", 32, 0, 64, 14), "north south", flip="south")
    p.box("sponda_ovest", (0.3, 4, -15), (1, 5, 15), R("letto_ferro", 0, 24, 16, 32), "east west up down")
    p.box("sponda_est", (31, 4, -15), (31.7, 5, 15), R("letto_ferro", 0, 24, 16, 32), "east west up down")
    p.write()


def wooden_bed():
    p = Piece("letto_legno", B, W, ao=False)
    p.box("giroletto", (0, 2.6, -15.6), (32, 6.4, 14.6), LYING, "north east west down")
    for k, (x, z) in enumerate(((1, -14.6), (29, -14.6))):
        p.box("piede_%d" % k, (x, 0, z), (x + 2, 2.6, z + 2), DARK, SIDES)
    mattress(p, 32, 6.4, 10, -15, (0, 32))
    for k, x in enumerate((2.4, 17)):
        p.box("cuscino_%d" % k, (x, 9.8, 7.4), (x + 12.6, 12, 14.2), R(B, 44, 32, 52, 40), "north east west up", {"up": R(B, 32, 32, 44, 40)}, turn=("x", 6, (16, 10, 14)))
    for k in range(2):
        p.box("testiera_%d" % k, (16 * k, 0, 14.6), (16 * k + 16, 17, 16), UPRIGHT, "north up" + (" west" if k == 0 else " east"), {"north": R(W, 0, 48, 16, 64)})
    p.write()


def single_bed():
    p = Piece("letto_singolo", "letto_azzurro", W, ao=False)
    blue = "letto_azzurro"
    p.box("giroletto", (0.4, 2.6, -15.4), (15.6, 6, 14.8), LYING, "north east west down")
    for k, x in enumerate((1.2, 12.8)):
        p.box("piede_%d" % k, (x, 0, -14.6), (x + 2, 2.6, -12.6), DARK, SIDES)
    p.box("materasso", (1, 6, -15), (15, 9.4, 14.8), R(blue, 0, 32, 32, 40), "north east west up", {"up": R(blue, 32, 0, 48, 32), "north": R(blue, 0, 40, 14, 48)}, flip="up", spin="up")
    p.box("cuscino", (2, 9.2, 8), (14, 11.2, 14.2), R(blue, 44, 32, 52, 40), "north east west up", {"up": R(blue, 32, 32, 44, 40)}, turn=("x", 6, (8, 9.4, 14)))
    p.box("testiera", (0, 0, 14.8), (16, 15, 16), UPRIGHT, "north east west up", {"north": R(W, 0, 48, 16, 64)})
    p.write()


# ------------------------------------------------------------------ to sit on
D = "divano_verde"
CLOTH, CUSHION, SHADOW = R(D, 0, 0, 16, 16, True), R(D, 16, 0, 32, 16), R(D, 16, 24, 32, 32, True)


def sofa(name, wide):
    p = Piece(name, D, ao=False)
    end = wide - 0.6
    p.box("base", (0.8, 1.6, 3), (wide - 0.8, 6.4, 15.4), CLOTH, "north south down", {"down": SHADOW})
    inner0, inner1 = 3.4, wide - 3.4
    seats = 1 if wide == 16 else 2
    step = (inner1 - inner0) / seats
    for k in range(seats):
        a, b = inner0 + k * step, inner0 + (k + 1) * step
        p.box("cuscino_%d" % k, (a, 6.4, 2.4), (b, 8.8, 12.4), CLOTH, "north up", {"up": CUSHION, "north": R(D, 16, 8, 32, 12)})
        p.box("schienale_%d" % k, (a, 8, 10.8), (b, 15.4, 14), CLOTH, "north up", {"north": CUSHION}, turn=("x", -8, (8, 8, 12.4)))
    p.box("spalliera", (0.8, 6.4, 13.4), (wide - 0.8, 14.8, 16), CLOTH, "north south up east west")
    for side, x0, x1 in (("ovest", 0.6, 3.4), ("est", wide - 3.4, end)):
        p.box("bracciolo_" + side, (x0, 1.6, 2.6), (x1, 11, 15.6), CLOTH, "north south east west up")
    for k, x in enumerate((1.4, wide - 2.8)):
        for j, z in enumerate((3.4, 13.4)):
            p.box("piede_%d%d" % (k, j), (x, 0, z), (x + 1.4, 1.6, z + 1.4), R(D, 16, 16, 24, 24), SIDES)
    middle = wide / 2
    p.box("centrino", (middle - 5, 9.6, 10.6), (middle + 5, 15.6, 10.6), R(D, 0, 16, 16, 26), "north", turn=("x", -8, (8, 8, 12.4)))
    p.write()


def modern_chair():
    """Tube of metal, seat and back of skai: the chairs of the kitchens of the sixties."""
    t = "tovaglie"
    tube, skai = R(t, 16, 24, 32, 32, True), R(t, 32, 24, 48, 32)
    p = Piece("sedia_moderna", t)
    for k, (x, z, high) in enumerate(((4.4, 4.6, 7), (10.8, 4.6, 7), (4.4, 11, 14.6), (10.8, 11, 14.6))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 0.8, high, z + 0.8), tube, SIDES + (" up" if high > 8 else ""))
    p.box("seduta", (4.2, 7, 4.2), (11.8, 8, 12), skai, ALL)
    p.box("schienale", (4.4, 10.4, 11), (11.6, 14.4, 11.8), skai, ALL)
    p.write()


def office_chair():
    p = Piece("sedia_ufficio", "elettro")
    black, steel = R("elettro", 16, 56, 32, 64, True), R("elettro", 32, 44, 48, 48)
    p.box("razza_1", (3, 0.6, 7.3), (13, 1.6, 8.7), black, SIDES + " up")
    p.box("razza_2", (7.3, 0.6, 3), (8.7, 1.6, 13), black, SIDES + " up")
    p.box("colonna", (7.4, 1.6, 7.4), (8.6, 6.6, 8.6), steel, SIDES)
    p.box("seduta", (4, 6.6, 3.6), (12, 8.2, 11.8), black, ALL)
    p.box("schienale", (4.6, 9.6, 11.4), (11.4, 17, 12.6), black, ALL, turn=("x", -5, (8, 9.6, 12)))
    p.box("attacco", (7.2, 7, 11.4), (8.8, 10, 12.4), black, SIDES)
    p.write()


# ------------------------------------------------------------------ tables
def table(name, cloth, wide=16):
    """A kitchen table under its cloth, or of bare walnut; two blocks long for the Sunday lunch."""
    t = "tovaglie"
    p = Piece(name, *([W] if cloth is None else [t, W]), ao=False)
    for k, x in enumerate((1.4, wide - 3)):
        for j, z in enumerate((1.4, 13)):
            p.box("gamba_%d%d" % (k, j), (x, 0, z), (x + 1.6, 11, z + 1.6), UPRIGHT, SIDES)
    if cloth is None:
        p.box("piano", (0.4, 11, 0.4), (wide - 0.4, 12, 15.6), LYING, ALL)
        p.box("fascia", (1.6, 9, 1.6), (wide - 1.6, 11, 14.4), UPRIGHT, SIDES)
        p.write()
        return
    u = 16 * cloth
    edge = R(t, u, 16, u + 16, 22)
    for part in range(wide // 16):
        a, b = (0.4 if part == 0 else 16), (16 if part == 0 and wide > 16 else wide - 0.4)
        p.box("piano_%d" % part, (a, 11.4, 0.4), (b, 12.2, 15.6), R(t, u, 0, u + 16, 16), "up down", {"down": UPRIGHT})
        p.box("balza_%d" % part, (a, 8, 0.3), (b, 12.2, 15.7), edge, "north south")
    p.box("balza_lati", (0.3, 8, 0.4), (wide - 0.3, 12.2, 15.6), edge, "east west")
    p.write()


# ------------------------------------------------------------------ the kitchen
K = "cucina_muratura"
TOP, SIDE, STEEL = R(K, 0, 16, 16, 32), R(K, 48, 16, 64, 32, True), R(K, 32, 32, 48, 48, True)


def unit(p, front, top):
    p.box("mobile", (0, 1.4, 2.6), (16, 13.2, 16), SIDE, "north east west", {"north": front})
    p.box("zoccolo", (0, 0, 4), (16, 1.4, 16), R(K, 18, 18, 30, 30), "north east west")
    p.box("piano", (0, 13.2, 1.8), (16, 14.4, 16), TOP, "north east west up", {"up": top, "north": R(K, 0, 16, 16, 18), "east": R(K, 0, 16, 16, 18), "west": R(K, 0, 16, 16, 18)})


def kitchen():
    p = Piece("cucina_piano", K, ao=False)
    unit(p, R(K, 0, 0, 16, 14), TOP)
    p.write()
    p = Piece("cucina_lavello", K, ao=False)
    unit(p, R(K, 32, 0, 48, 14), R(K, 32, 16, 48, 32))
    p.box("rubinetto", (7.4, 14.4, 13.2), (8.6, 18, 14.4), STEEL, SIDES + " up")
    p.box("cannella", (7.6, 17, 9.4), (8.4, 17.8, 13.2), STEEL, "north east west up down")
    p.write()
    p = Piece("cucina_fornelli", K, ao=False)
    unit(p, R(K, 16, 0, 32, 14), R(K, 16, 16, 32, 32))
    p.box("moka", (3.6, 14.6, 9.2), (6.4, 18.6, 12), R(K, 48, 32, 53, 48), ALL)
    p.box("moka_manico", (6.4, 16.4, 10.3), (7.6, 18, 10.9), R(K, 48, 32, 53, 33), "north south east up")
    p.box("pentola", (8.6, 14.6, 4), (13.4, 17.6, 8.8), R(K, 53, 32, 60, 40), ALL, {"up": STEEL})
    p.box("pentola_manici", (7.6, 16.4, 6), (14.4, 17, 6.8), STEEL, SIDES + " up")
    p.write()
    p = Piece("cucina_pensile", K, ao=False)
    p.box("mobile", (0, 6, 9), (16, 21, 16), SIDE, "north east west down up", {"north": R(K, 48, 0, 64, 14)})
    p.write()
    p = Piece("cucina_cappa", K, ao=False)
    p.box("cappa", (0, 8, 5.4), (16, 11, 16), R(K, 16, 32, 32, 48), "north east west down up", {"north": R(K, 16, 44, 32, 48), "down": STEEL})
    p.box("falda", (1.6, 11, 7.4), (14.4, 14, 16), R(K, 16, 32, 32, 40), "north east west up")
    p.box("canna", (4.6, 14, 10), (11.4, 24, 16), R(K, 16, 32, 32, 44), "north east west")
    p.write()


def fridge():
    e = "elettro"
    p = Piece("frigorifero", e, ao=False)
    p.box("corpo", (0.4, 0.8, 3), (15.6, 29.6, 16), R(e, 16, 0, 32, 32), "north east west up", {"north": R(e, 0, 0, 16, 32)})
    p.box("zoccolo", (0.8, 0, 4), (15.2, 0.8, 16), R(e, 16, 56, 32, 64), "north east west")
    p.write()


# ------------------------------------------------------------------ the bathroom
G = "bagno"
CHINA, CHROME = R(G, 0, 0, 16, 16, True), R(G, 16, 0, 32, 8)


def toilet():
    p = Piece("wc", G, ao=False)
    p.box("piede", (5, 0, 5.6), (11, 4, 14), CHINA, SIDES)
    p.box("tazza", (3.6, 3.6, 2), (12.4, 7, 12.6), CHINA, "north east west down up", {"up": R(G, 33, 2, 47, 16)})
    p.box("sedile", (3.4, 7, 1.8), (12.6, 7.6, 12.4), CHINA, SIDES + " up", {"up": R(G, 33, 2, 47, 16)})
    p.box("cassetta", (3.2, 7.4, 12.4), (12.8, 14.4, 16), CHINA, "north east west up")
    p.box("pulsante", (7.2, 14.4, 13.6), (8.8, 14.9, 15), CHROME, SIDES + " up")
    p.write()


def bidet():
    p = Piece("bidet", G, ao=False)
    p.box("corpo", (3.8, 0, 3.4), (12.2, 6.6, 15), CHINA, "north east west up", {"up": R(G, 49, 1, 63, 16)})
    p.box("retro", (3.8, 0, 15), (12.2, 7.6, 16), CHINA, "north east west up")
    p.box("rubinetto", (7.4, 7.4, 12.6), (8.6, 9, 15.4), CHROME, SIDES + " up down")
    p.write()


def washbasin():
    p = Piece("lavabo", G, ao=False)
    p.box("colonna", (6.2, 0, 9.6), (9.8, 10.6, 14), CHINA, SIDES)
    p.box("bacino", (1.4, 10.6, 4), (14.6, 14, 16), CHINA, "north east west down up", {"up": R(G, 0, 17, 16, 32)}, spin="up", flip="up")
    p.box("rubinetto", (7.3, 14, 13), (8.7, 16, 15), CHROME, SIDES + " up")
    p.box("cannella", (7.5, 15.2, 10.2), (8.5, 16, 13), CHROME, "north east west up down")
    p.box("bicchiere", (11.6, 14, 13.2), (13, 16, 14.6), R(G, 50, 33, 52, 40), SIDES + " up")
    p.write()
    p = Piece("specchio_bagno", G, ao=False)
    p.box("specchio", (1.6, 0, 15.2), (14.4, 12.6, 16), CHROME, "north east west up down", {"north": R(G, 32, 34, 48, 48)})
    p.box("luce", (2.6, 13, 14), (13.4, 14.6, 16), R(G, 56, 32, 64, 40), "north east west up down")
    p.write()


def bathtub():
    p = Piece("vasca", G, ao=False)
    p.box("vasca", (0, 0, 1), (32, 9.2, 16), CHINA, "north east west up", {"up": R(G, 16, 16, 48, 32), "north": R(G, 0, 0, 16, 16)})
    p.box("rubinetto", (25.4, 9.2, 14), (28.6, 11.6, 15.4), CHROME, SIDES + " up")
    p.box("doccetta", (26.4, 11.6, 14.6), (27.4, 14.6, 15.4), CHROME, SIDES + " up")
    p.box("asciugamano", (3, 3.4, 0.8), (9, 9.5, 0.8), R(G, 16, 8, 32, 16), "north south")
    p.write()


def shower():
    p = Piece("doccia", G, ao=False)
    p.box("piatto", (0, 0, 0), (16, 1.6, 16), CHINA, "north east west up", {"up": R(G, 0, 32, 16, 48)})
    p.box("cristallo", (0.2, 1.6, 0.5), (15.8, 30.4, 0.5), R(G, 16, 32, 32, 64), "north south")
    p.box("colonna", (7.6, 14, 15), (8.4, 30, 15.8), CHROME, "north east west")
    p.box("braccio", (7.6, 29.2, 10.6), (8.4, 30, 15), CHROME, "north east west up down")
    p.box("soffione", (5.8, 28.4, 8.8), (10.2, 29.2, 13.2), CHROME, ALL)
    p.box("miscelatore", (6.4, 15.4, 14.2), (9.6, 16.8, 15.8), CHROME, "north east west up down")
    p.write()


def washing_machine():
    p = Piece("lavatrice", G, ao=False)
    p.box("corpo", (0.4, 0.4, 2.6), (15.6, 13.8, 16), CHINA, "north east west up", {"north": R(G, 48, 16, 64, 32)})
    p.box("detersivo", (2, 13.8, 10), (5.4, 18, 12.4), R(G, 48, 32, 52, 40), SIDES + " up")
    p.write()


def towel():
    p = Piece("asciugamano", G, ao=False)
    p.box("barra", (2, 11, 13.6), (14, 11.8, 14.4), CHROME, SIDES + " up down")
    for k, x in enumerate((2, 13.2)):
        p.box("gancio_%d" % k, (x, 11, 14.4), (x + 0.8, 11.8, 16), CHROME, "east west up down")
    p.box("telo", (4, 2, 13.4), (12, 12, 14.6), R(G, 16, 8, 32, 16), "north south east west up")
    p.write()
    p = Piece("tappetino", G)
    p.box("tappeto", (1, 0, 3), (15, 0.7, 13), R(G, 48, 40, 64, 52), SIDES + " up")
    p.write()


# ------------------------------------------------------------------ what plugs in, and light
E = "elettro"
BRASS, BLACK = R(E, 16, 40, 32, 48, True), R(E, 16, 56, 32, 64, True)


def televisions():
    for name, x in (("televisore", 32), ("televisore_acceso", 48)):
        p = Piece(name, E, W, ao=False)
        p.box("mobile", (0, 0.6, 6), (16, 7, 16), UPRIGHT, "north east west up", {"north": R(W, 32, 48, 48, 58), "up": LYING})
        p.box("zoccolo", (0.6, 0, 7), (15.4, 0.6, 16), DARK, "north east west")
        p.box("piede", (5.4, 7, 10.4), (10.6, 7.5, 13.6), BLACK, SIDES + " up")
        p.box("collo", (7.2, 7.5, 12), (8.8, 9, 12.8), BLACK, SIDES)
        p.box("schermo", (0, 8.6, 11), (16, 18, 12), BLACK, ALL, {"north": R(E, x, 0, x + 16, 10)})
        p.write()
    for name, x in (("tv_tubo", 32), ("tv_tubo_acceso", 48)):
        p = Piece(name, E, W, ao=False)
        p.box("mobile", (0.6, 2, 5), (15.4, 7.6, 16), UPRIGHT, "north east west up down", {"north": R(W, 48, 24, 64, 32), "up": LYING})
        for k, px in enumerate((1.2, 13.2)):
            for j, z in enumerate((5.8, 13.8)):
                p.box("gamba_%d%d" % (k, j), (px, 0, z), (px + 1.4, 2, z + 1.4), DARK, SIDES)
        p.box("televisore", (2, 7.6, 6), (14, 16.8, 14.6), UPRIGHT, "north east west up south", {"north": R(E, x, 10, x + 12, 20)})
        p.box("antenna_1", (7.6, 16.8, 10), (8, 23, 10.4), BLACK, SIDES, turn=("z", 28, (7.8, 16.8, 10.2)))
        p.box("antenna_2", (8, 16.8, 10), (8.4, 23, 10.4), BLACK, SIDES, turn=("z", -28, (8.2, 16.8, 10.2)))
        p.write()


def radiator():
    p = Piece("termosifone", E, ao=False)
    p.box("elementi", (1, 1.6, 13), (15, 11.6, 15.6), R(E, 48, 20, 64, 32), "north east west up", {"east": R(E, 32, 20, 40, 32), "west": R(E, 32, 20, 40, 32), "up": R(E, 32, 20, 48, 24)})
    p.box("valvola", (15, 9.4, 13.8), (16, 10.6, 15), BRASS, SIDES + " up down")
    p.box("tubo", (0.2, 0, 14), (1, 3, 14.8), BRASS, SIDES + " up")
    p.write()


def fan():
    p = Piece("ventilatore_piantana", E, ao=False)
    white = R(E, 48, 32, 64, 48, True)
    p.box("base", (4, 0, 4), (12, 1, 12), white, SIDES + " up")
    p.box("asta", (7.5, 1, 7.5), (8.5, 15, 8.5), white, SIDES)
    p.box("motore", (6.6, 15, 6), (9.4, 18, 10.4), white, ALL)
    p.box("griglia", (0.6, 9.2, 5.4), (15.4, 24, 5.4), R(E, 0, 32, 16, 48), "north south")
    p.write()


def lamps():
    p = Piece("lampadario", E, ao=False)
    shade_ = R(E, 16, 32, 32, 40)
    p.box("rosone", (6.4, 15.2, 6.4), (9.6, 16, 9.6), BRASS, SIDES + " down")
    p.box("stelo", (7.6, 8, 7.6), (8.4, 15.2, 8.4), BRASS, SIDES)
    p.box("cuore", (6.6, 5.4, 6.6), (9.4, 8, 9.4), BRASS, SIDES + " down up")
    p.box("bracci_1", (1.6, 6, 7.7), (14.4, 6.6, 8.3), BRASS, "north south up down")
    p.box("bracci_2", (7.7, 6, 1.6), (8.3, 6.6, 14.4), BRASS, "east west up down")
    for k, (x, z) in enumerate(((2, 8), (14, 8), (8, 2), (8, 14))):
        p.box("paralume_%d" % k, (x - 1.9, 7, z - 1.9), (x + 1.9, 10.4, z + 1.9), shade_, ALL)
        p.box("candela_%d" % k, (x - 0.4, 6.2, z - 0.4), (x + 0.4, 7, z + 0.4), BRASS, SIDES)
    p.write()
    p = Piece("plafoniera", E, ao=False)
    p.box("ghiera", (4, 15, 4), (12, 16, 12), BRASS, SIDES + " down")
    p.box("vetro", (4.6, 13.2, 4.6), (11.4, 15, 11.4), R(E, 32, 32, 48, 40), SIDES + " down")
    p.write()
    p = Piece("plafoniera_neon", E, ao=False)
    p.box("scafo", (0.6, 14.8, 6), (15.4, 16, 10), R(E, 32, 44, 48, 48), SIDES + " down")
    p.box("tubi", (1.2, 13.8, 6.8), (14.8, 14.8, 9.2), R(E, 32, 40, 48, 44), SIDES + " down")
    p.write()


# ------------------------------------------------------------------ on the walls
Q = "quadri"


def hung(name, region, wide, high, frame, y=2.4, deep=0.9):
    p = Piece(name, Q, ao=False)
    x = 8 - wide / 2
    p.box("quadro", (x, y, 16 - deep), (x + wide, y + high, 16), frame, "north east west up down", {"north": R(Q, *region)})
    p.write()


def walls():
    gilt, ebony = R(Q, 0, 32, 16, 36, True), R(Q, 0, 36, 16, 40, True)
    hung("quadro_saline", (0, 0, 16, 12), 14, 10.5, gilt)
    hung("quadro_barca", (16, 0, 32, 12), 12, 9, gilt)
    hung("quadro_erice", (32, 0, 48, 12), 14, 10.5, gilt)
    hung("quadro_egadi", (48, 16, 64, 28), 16, 12, ebony, 1.6)
    hung("foto_famiglia", (48, 0, 64, 12), 9, 6.8, ebony, 4)
    hung("calendario", (16, 16, 26, 30), 6, 8.4, R(Q, 16, 16, 18, 30), 3.4, 0.4)
    hung("cassette_postali", (32, 32, 48, 48), 15, 15, R(Q, 33, 32, 34, 48), 0.5, 3)
    hung("bacheca", (16, 32, 32, 48), 15, 14, ebony, 1)
    p = Piece("orologio_parete", Q, ao=False)
    p.box("quadrante", (3.4, 3, 15), (12.6, 12.2, 15), R(Q, 0, 16, 12, 28), "north")
    p.box("cassa", (5, 4.6, 15), (11, 10.6, 16), ebony, "east west up down")
    p.write()
    p = Piece("specchio_parete", Q, ao=False)
    p.box("specchio", (3, 0.4, 15.4), (13, 14.4, 15.4), R(Q, 32, 16, 44, 32), "north")
    p.box("dorso", (5, 3, 15.4), (11, 12, 16), gilt, "east west up down")
    p.write()
    p = Piece("ascensore", Q, ao=False)
    p.box("porte", (0, 0, 14.4), (16, 32, 16), R(Q, 48, 32, 64, 64), "north east west up")
    p.box("pulsante", (14.2, 17, 14), (15.4, 19.6, 14.4), gilt, "north east west up down")
    p.write()


# ------------------------------------------------------------------ things
C = "cose"


def things():
    p = Piece("appendiabiti", C, ao=False)
    p.box("asse", (0.4, 11, 15), (15.6, 14, 16), R(C, 32, 36, 48, 39), "north east west up down")
    p.box("cappotti", (0, -6, 13.6), (16, 14, 13.6), R(C, 32, 36, 48, 56), "north south")
    p.box("cappotti_dietro", (0.6, -5, 14.6), (15.4, 13, 14.6), R(C, 32, 37, 48, 55), "north", flip="north")
    p.write()
    for name, region in (("dispensa", (0, 16, 16, 48)), ("scaffale_attrezzi", (16, 16, 32, 48))):
        p = Piece(name, C, ao=False)
        side = R(C, 50, 8, 64, 16) if name == "dispensa" else R(C, 16, 48, 32, 64)
        p.box("corpo", (0, 0, 9), (16, 32, 16), side, "north east west up", {"north": R(C, *region)})
        p.write()
    card = R(C, 0, 0, 16, 16)
    p = Piece("scatoloni", C)
    p.box("scatola_1", (0.6, 0, 4), (10.6, 8, 15), card, SIDES + " up")
    p.box("scatola_2", (8.6, 0, 1.4), (15.4, 6, 8), card, SIDES + " up", turn=("y", 12, (12, 0, 5)))
    p.box("scatola_3", (2, 8, 6), (9.4, 13.4, 13.6), card, SIDES + " up", turn=("y", -8, (6, 8, 10)))
    p.write()
    p = Piece("damigiana", C)
    wicker, glass = R(C, 16, 0, 32, 16), R(C, 50, 0, 58, 8)
    p.box("cesto", (3, 0, 3), (13, 7.4, 13), wicker, SIDES + " up")
    p.box("spalla", (4.2, 7.4, 4.2), (11.8, 10.4, 11.8), glass, SIDES + " up")
    p.box("collo", (6.6, 10.4, 6.6), (9.4, 13.4, 9.4), glass, SIDES)
    p.box("tappo", (6.8, 13.2, 6.8), (9.2, 14.2, 9.2), R(C, 50, 8, 64, 16), SIDES + " up")
    p.write()
    p = Piece("bicicletta", C, ao=False)
    p.box("bicicletta", (0, 0, 12.6), (32, 20, 12.6), R(C, 32, 16, 64, 36), "north south", flip="south", turn=("x", 8, (16, 0, 12.6)))
    p.box("manubrio", (20, 18, 10), (24, 18.8, 16), R(C, 16, 48, 32, 64), ALL)
    p.write()
    p = Piece("banco_lavoro", C, ao=False)
    plank, iron = R(C, 50, 8, 64, 16), R(C, 16, 48, 32, 64)
    for part in range(2):
        p.box("piano_%d" % part, (16 * part, 12, 2), (16 * part + 16, 14, 16), plank, "north south up down" + (" west" if part == 0 else " east"), {"up": R(C, 0, 48, 16, 64)}, flip="up" if part else "")
    for k, (x, z) in enumerate(((1, 3), (29, 3), (1, 13), (29, 13))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 2, 12, z + 2), plank, SIDES)
    p.box("ripiano", (2, 3, 4), (30, 4, 15), plank, SIDES + " up down")
    p.box("morsa", (25, 14, 1.4), (29, 17, 6), iron, SIDES + " up")
    p.box("cassetta", (4, 4, 6), (14, 8.4, 13), R(C, 16, 16, 32, 22), SIDES + " up", {"up": iron})
    p.write()
    for name, region in (("trecce_aglio", (32, 0, 40, 16)), ("meloni_appesi", (40, 0, 50, 14))):
        p = Piece(name, C, ao=False)
        half, low = ((region[2] - region[0]) / 2, 16 - (region[3] - region[1]))
        p.box("trecce_1", (8 - half, low, 8), (8 + half, 16, 8), R(C, *region), "north south", turn=("y", 45, (8, 8, 8)))
        p.box("trecce_2", (8 - half, low, 8), (8 + half, 16, 8), R(C, *region), "north south", turn=("y", -45, (8, 8, 8)))
        p.write()
    p = Piece("pianta_salotto", C, ao=False)
    clay = R(C, 48, 52, 56, 60)
    p.box("vaso", (4.4, 0, 4.4), (11.6, 7, 11.6), clay, SIDES + " up", {"up": R(C, 56, 52, 64, 60)})
    p.box("bordo", (3.8, 6, 3.8), (12.2, 7.6, 12.2), clay, SIDES)
    leaves = R(C, 48, 36, 64, 52)
    for k, angle in enumerate((45, -45)):
        p.box("foglie_%d" % k, (-3, 6.4, 8), (19, 28, 8), leaves, "north south", turn=("y", angle, (8, 8, 8)))
    p.box("foglie_2", (-1, 6.4, 8), (17, 24, 8), leaves, "north south")
    p.write()


def stair_rail():
    """The railing of a flight, over a step: the bars on the slope that goes up to the north, on the side to the east."""
    iron = R("letto_ferro", 0, 24, 16, 32, True)
    # along the open side of a flight, on the right and on the left of who climbs
    for name, x in (("ringhiera_rampa", 15), ("ringhiera_rampa_sinistra", 1)):
        p = Piece(name, "letto_ferro", W, ao=False)
        for k in range(4):
            z = 14 - 4 * k
            p.box("bacchetta_%d" % k, (x - 0.4, -8 + (16 - z) * 0.5 if z > 8 else 0, z - 0.4), (x + 0.4, 7 + (16 - z), z + 0.4), iron, SIDES)
        p.box("corrimano", (x - 0.8, 15, -3.4), (x + 0.8, 16.4, 19.4), LYING, ALL, turn=("x", 45, (x, 15.6, 8)))
        p.write()
    # round the well on the last floor: along the side it looks at, and at its corner along the one on the right too
    for name, corner in (("ringhiera_vano", False), ("ringhiera_vano_angolo", True)):
        p = Piece(name, "letto_ferro", W, ao=False)
        for k in range(4):
            p.box("bacchetta_%d" % k, (1.6 + 4 * k, 0, 0.6), (2.4 + 4 * k, 14.6, 1.4), iron, SIDES)
            if corner:
                p.box("bacchetta_fianco_%d" % k, (14.6, 0, 1.6 + 4 * k), (15.4, 14.6, 2.4 + 4 * k), iron, SIDES)
        p.box("corrimano", (0, 14.6, 0.2), (16, 16, 1.8), LYING, ALL)
        if corner:
            p.box("corrimano_fianco", (14.2, 14.6, 1.8), (15.8, 16, 16), LYING, ALL)
        p.write()


if __name__ == "__main__":
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(os.path.join(ART, "interni"), exist_ok=True)
    wardrobe()
    sideboard()
    bookcase()
    drawers()
    bedside()
    desk()
    iron_bed()
    wooden_bed()
    single_bed()
    sofa("divano", 32)
    sofa("poltrona", 16)
    modern_chair()
    office_chair()
    for k, cloth in enumerate(("fiori", "quadri", "bianco", "carte")):
        table("tavolo_" + cloth, k)
    table("tavolo_noce", None)
    table("tavolo_lungo", 2, 32)
    kitchen()
    fridge()
    toilet()
    bidet()
    washbasin()
    bathtub()
    shower()
    washing_machine()
    towel()
    televisions()
    radiator()
    fan()
    lamps()
    walls()
    things()
    stair_rail()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
