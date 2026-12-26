#!/usr/bin/env python3
"""
What stands at the gate and inside the fence of a military zone (phase 28 [FA-2, FA-3, FA-5]): the wire fence on its posts, the sign that says one does not go in, the sentry box, the bar across the lane, the pole of the flag, the two
plaques, the notice board with the two calls side by side, the steel lockers, the crates, the bars of the training ground. Everything is generic and invented: no emblem, no code, no make, nothing drawn after a real place.

    python tools/gen_forze.py                    draws the textures and writes the drafts (.../block/forze)
    python tools/blockbench_mcp.py porta forze   takes them through the MCP: project, checks, exports
"""
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, PANE, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW, middle
from gen_rifatti import shade, tondo
from gen_vendere import lettering

M, W = "forze", "forze_scritte"
K = 4
draft.SIZES.update({M: (64, 96), W: (96 * K, 64 * K)})
COLOURS = (("CONCRETE", "#B9B4A8"), ("MESH", "#6E7A70"), ("OLIVE", "#5E6446"), ("DARK", "#2C3033"), ("WHITE", "#F0EEE6"), ("RED", "#C2352B"), ("GREEN", "#3B7A4A"), ("BRASS", "#C8A24A"), ("STEEL", "#9AA1A4"), ("WOOD", "#8A6A46"),
           ("ROPE", "#D8CDB0"), ("LOCKER", "#8E9A94"), ("CRATE", "#66704A"), ("RUBBER", "#26282A"), ("MARBLE", "#E4DFD2"), ("CORK", "#B98C58"), ("POLE", "#E6E6E2"), ("ROOF", "#4C5A4A"), ("SAND", "#C9B07C"), ("SHUTTER", "#2F6440"))
AT = {name: R(M, 16 * (k % 4), 16 * (k // 4), 16 * (k % 4) + 16, 16 * (k // 4) + 16) for k, (name, _) in enumerate(COLOURS)}
SIDES = "north south east west"


def q(name, x0, y0, x1, y1):
    """A piece of a square of the sheet."""
    k = [n for n, _ in COLOURS].index(name)
    return R(M, 16 * (k % 4) + x0, 16 * (k // 4) + y0, 16 * (k % 4) + x1, 16 * (k // 4) + y1)


def textures():
    rng = random.Random(2801)
    s = Sheet(64, 96, 9610)
    for k, (name, colour) in enumerate(COLOURS):
        base = hexc(colour)
        for y in range(16):
            for x in range(16):
                f = 1 + rng.uniform(-0.035, 0.035)
                px = None
                if name == "MESH":
                    # the diamonds of the wire: a thread on both diagonals, the holes open
                    on = (x + y) % 4 == 0 or (x - y) % 4 == 0
                    px = shade(base, f * (1.18 if (x + y) % 4 == 0 else 0.92)) if on else (0, 0, 0, 0)
                elif name in ("WOOD", "ROPE") and y % 4 == 0 or name == "CORK" and rng.random() < 0.18:
                    f *= 0.88
                elif name == "CONCRETE" and (y in (5, 11) or rng.random() < 0.05):
                    f *= 0.92
                elif name == "CRATE" and (y in (0, 5, 10, 15) or x in (0, 15)):
                    f *= 0.74
                elif name == "LOCKER" and (x in (0, 7, 8, 15) or y in (0, 15)):
                    f *= 0.72
                elif name == "LOCKER" and 2 <= x % 8 <= 5 and y in (2, 4):
                    f *= 0.6
                elif name == "ROOF" and x % 4 == 0:
                    f *= 0.82
                s.px(16 * (k % 4) + x, 16 * (k // 4) + y, px or shade(base, f))
    # handles of the lockers
    k = [n for n, _ in COLOURS].index("LOCKER")
    for x in (6, 14):
        for y in (8, 9):
            s.px(16 * (k % 4) + x, 16 * (k // 4) + y, hexc("#3C4448"))
    s.save(M)

    s = Sheet(96 * K, 64 * K, 9611)

    def warning(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F6F3E8")
        d.rectangle((w * 0.02, h * 0.03, w * 0.98, h * 0.97), outline="#B3261E", width=int(h * 0.045))
        middle(d, (0, h * 0.09, w, h * 0.42), "ZONA", BOLD, int(h * 0.27), "#1B1B1B")
        middle(d, (0, h * 0.37, w, h * 0.68), "MILITARE", BOLD, int(h * 0.225), "#1B1B1B")
        d.rectangle((w * 0.08, h * 0.71, w * 0.92, h * 0.725), fill="#B3261E")
        middle(d, (0, h * 0.72, w, h * 0.94), "DIVIETO DI ACCESSO", NARROW, int(h * 0.135), "#B3261E")
    lettering(s, 0, 0, 24 * K, 18 * K, warning)

    def plaque(first, second):
        def paint(d, w, h):
            d.rectangle((0, 0, w, h), fill="#E6E0D2")
            for k in range(7):
                d.line((w * (0.06 + 0.15 * k), 0, w * (0.01 + 0.17 * k), h), fill="#DAD3C2", width=5)
            d.rectangle((w * 0.012, h * 0.06, w * 0.988, h * 0.94), outline="#8E7B48", width=int(h * 0.035))
            middle(d, (0, h * 0.10, w, h * 0.60), first, BOLD, int(h * (0.31 if len(first) < 20 else 0.23)), "#6B5522")
            middle(d, (0, h * 0.56, w, h * 0.90), second, NARROW, int(h * 0.23), "#4A3D1C")
        return paint
    lettering(s, 0, 20 * K, 48 * K, 12 * K, plaque("6° REGGIMENTO BERSAGLIERI", "Caserma Luigi Giannettino"))
    lettering(s, 48 * K, 20 * K, 48 * K, 12 * K, plaque("CORPO DI GUARDIA", "Fermarsi e farsi riconoscere"))
    lettering(s, 48 * K, 34 * K, 48 * K, 12 * K, plaque("PIAZZALE APERTO", "Oggi si entra dalle 9 alle 17"))

    def call(title, under, colour, lines):
        def paint(d, w, h):
            d.rectangle((0, 0, w, h), fill="#FBFAF4"), d.rectangle((0, 0, w, h * 0.26), fill=colour)
            middle(d, (0, 0, w, h * 0.16), "BANDO", BOLD, int(h * 0.12), "#FFFFFF"), middle(d, (0, h * 0.13, w, h * 0.26), title, NARROW, int(h * 0.075), "#FFFFFF")
            middle(d, (0, h * 0.27, w, h * 0.40), under, BOLD, int(h * 0.07), "#23365C")
            for k in range(lines):
                d.line((w * 0.10, h * (0.46 + 0.065 * k), w * (0.90 if k % 3 < 2 else 0.6), h * (0.46 + 0.065 * k)), fill="#9AA2AC", width=6)
        return paint
    lettering(s, 26 * K, 0, 13 * K, 18 * K, call("VOLONTARI", "Dai 18 anni", "#4F5A3C", 8))
    lettering(s, 41 * K, 0, 13 * K, 18 * K, call("SERVIZIO CIVILE", "18-28 anni", "#2F6FA8", 8))

    def heading(d, w, h):
        d.rectangle((0, 0, w, h), fill="#23365C")
        middle(d, (0, 0, w, h), "BANDI E CONCORSI", BOLD, int(h * 0.7), "#FFFFFF")
    lettering(s, 56 * K, 0, 30 * K, 4 * K, heading)
    s.save(W)


def fence():
    """The fence: a post of concrete where it stands, and towards each side that goes on the wire between its two rails, two blocks high."""
    p = Piece("recinto_militare", M, ao=False)
    p.box("pilastro_a", (6.4, 0, 6.4), (9.6, 16, 9.6), AT["CONCRETE"], SIDES + " down")
    p.box("pilastro_b", (6.4, 16, 6.4), (9.6, 30.6, 9.6), AT["CONCRETE"], SIDES + " up")
    p.box("pilastro_c", (6, 30.6, 6), (10, 31.6, 10), AT["CONCRETE"], ALL)
    for k, y in enumerate((0, 16)):
        p.box("tubo_rete_%d" % k, (8, y + (1 if k == 0 else 0), 0), (8, y + (16 if k == 0 else 12), 8), q("MESH", 0, 0, 8, 15 if k == 0 else 12), "east west")
    for k, (y, r) in enumerate(((0.5, 0.45), (15.6, 0.3), (28, 0.55))):
        p.box("tubo_corrente_%d" % k, (8 - r, y, 0), (8 + r, y + 2 * r, 8), AT["STEEL"], "east west up down")
    p.box("tubo_filo", (7.85, 30, 0), (8.15, 30.3, 8), AT["STEEL"], "east west up")
    p.write()


def sign():
    """The sign on the wire, on the side of the street; the fence is behind it, half a block away."""
    p = Piece("cartello_zona", W, M, ao=False)
    p.box("pannello", (0.6, 3.2, 21.6), (15.4, 14.4, 22.1), AT["WHITE"], ALL, {"north": R(W, 0, 0, 24 * K, 18 * K)})
    for k, x in enumerate((2.4, 12.6)):
        p.box("staffa_%d" % k, (x, 8, 22.1), (x + 1, 9, 23.6), AT["STEEL"], ALL)
    p.write()


def box():
    """The sentry box: open in front, a small window on each side, the white boards with their slanting stripes of green, the little roof."""
    p = Piece("garitta", M, ao=False)
    p.box("pedana", (0, 0, 0), (16, 1, 16), AT["WOOD"], ALL)
    for k, (y0, y1) in enumerate(((1, 16), (16, 32), (32, 38))):
        p.box("schiena_%d" % k, (1, y0, 14.4), (15, y1, 15.6), AT["WHITE"], ALL)
        for side, x in (("o", 0.6), ("e", 14.2)):
            if k == 1:
                p.box("fianco_%s_%d_a" % (side, k), (x, 16, 1.4), (x + 1.2, 20, 14.4), AT["WHITE"], ALL), p.box("fianco_%s_%d_b" % (side, k), (x, 29, 1.4), (x + 1.2, 32, 14.4), AT["WHITE"], ALL)
                p.box("fianco_%s_%d_c" % (side, k), (x, 20, 1.4), (x + 1.2, 29, 4.4), AT["WHITE"], ALL), p.box("fianco_%s_%d_d" % (side, k), (x, 20, 11.4), (x + 1.2, 29, 14.4), AT["WHITE"], ALL)
            else:
                p.box("fianco_%s_%d" % (side, k), (x, y0, 1.4), (x + 1.2, y1, 14.4), AT["WHITE"], ALL)
    # the stripes, painted on the boards
    for side, x in (("o", 0.55), ("e", 15.41)):
        for k in range(3):
            p.box("riga_%s_%d" % (side, k), (x, 3 + 4.6 * k, 1.6), (x + 0.04, 5 + 4.6 * k, 14.2), AT["GREEN"], "west" if side == "o" else "east", turn=("x", 14, (x, 4 + 4.6 * k, 8)))
    p.box("fascia", (0.4, 35, 0.6), (15.6, 38, 1.4), AT["GREEN"], ALL)
    p.box("gronda", (-1, 38, -1), (17, 39.4, 17), AT["ROOF"], ALL)
    p.box("tetto_a", (1.6, 39.4, 1.6), (14.4, 41.6, 14.4), AT["ROOF"], ALL), p.box("tetto_b", (4.4, 41.6, 4.4), (11.6, 43.6, 11.6), AT["ROOF"], ALL), p.box("punta", (7.2, 43.6, 7.2), (8.8, 46, 8.8), AT["BRASS"], ALL)
    p.box("mensola", (3, 18, 12.4), (13, 18.8, 14.4), AT["WOOD"], ALL), p.box("telefono", (4, 21, 13.2), (7.4, 26.4, 14.4), AT["DARK"], ALL), p.box("registro", (8.4, 18.8, 12.6), (12, 19.6, 14.2), AT["RED"], ALL)
    p.write()


def bar():
    """The bar across the lane, down: the post with its counterweight, the arm in red and white, the fork it rests on."""
    p = Piece("sbarra_caserma", M, ao=False)
    p.box("montante", (5, 0, 5.4), (10, 15, 10.6), AT["DARK"], ALL), p.box("testa", (4, 13, 4.8), (11, 18, 11.2), AT["RED"], ALL)
    p.box("contrappeso", (0.4, 13.4, 5.6), (4, 17.6, 10.4), AT["DARK"], ALL)
    x = 11
    k = 0
    while x < 122:
        end = min(16 * (x // 16) + 16, 122)
        for part in range(2):
            a, b = x + (end - x) * part / 2, x + (end - x) * (part + 1) / 2
            p.box("braccio_%d" % k, (a, 14.4, 7), (b, 16.8, 9), AT["RED"] if k % 2 else AT["WHITE"], ALL)
            k += 1
        x = end
    p.box("forcella", (118.6, 0, 7), (120.6, 14.4, 9), AT["STEEL"], ALL), p.box("forcella_a", (118.6, 14.4, 5.8), (120.6, 17.4, 7), AT["STEEL"], ALL), p.box("forcella_b", (118.6, 14.4, 9), (120.6, 17.4, 10.2), AT["STEEL"], ALL)
    p.write()


def pole():
    """The pole of the flag, nine blocks high on its stepped foot, with the cleat, the rope and the ball of brass. The flag is not in it: it goes up and down by the hour."""
    p = Piece("asta_bandiera", M, ao=False)
    p.box("gradino_a", (0, 0, 0), (16, 3, 16), AT["MARBLE"], ALL), p.box("gradino_b", (2.4, 3, 2.4), (13.6, 6, 13.6), AT["MARBLE"], ALL)
    tondo(p, "collare", 8, 8, 2.3, 6, 8, AT["BRASS"], (M, 48, 16))
    for k in range(9):
        r = 1.35 - 0.07 * k
        tondo(p, "asta_%d" % k, 8, 8, r, 8 if k == 0 else 16 * k, 16 * k + (16 if k < 8 else 10), AT["POLE"], (M, 0, 64) if k == 8 else None)
        p.box("sagola_%d" % k, (9.9 - 0.05 * k, 12 if k == 0 else 16 * k, 7.9), (10.1 - 0.05 * k, 16 * k + (16 if k < 8 else 8), 8.1), AT["ROPE"], SIDES)
    p.box("galloccia", (8.9, 14, 7.5), (10.6, 15.4, 8.5), AT["DARK"], ALL)
    tondo(p, "pomo", 8, 8, 1.7, 138, 141, AT["BRASS"], (M, 48, 16), (M, 48, 16))
    p.write()


def plaques():
    for name, x in (("targa_reggimento", 0), ("targa_guardia", 48)):
        p = Piece(name, W, M, ao=False)
        for k in range(3):
            x0, x1 = (1 if k == 0 else 16 * k), (47 if k == 2 else 16 * k + 16)
            a, b = (48 - x1) * K, (48 - x0) * K  # read from the north: the east is on the left
            p.box("lastra_%d" % k, (x0, 2, 15), (x1, 14, 16), AT["MARBLE"], "north south up down" + (" west" if k == 0 else " east" if k == 2 else ""), {"north": R(W, x * K + a, 20 * K, x * K + b, 32 * K)})
        for k, (px, py) in enumerate(((2.2, 3), (45, 3), (2.2, 12.2), (45, 12.2))):
            p.box("borchia_%d" % k, (px, py, 14.6), (px + 0.8, py + 0.8, 15), AT["BRASS"], ALL)
        p.write()
    p = Piece("cartello_aperto", W, M, ao=False)
    for k in range(3):
        x0, x1 = (0.4 if k == 0 else 16 * k), (47.6 if k == 2 else 16 * k + 16)
        a, b = (48 - x1) * K, (48 - x0) * K
        p.box("pannello_%d" % k, (x0, 12, 7.4), (x1, 24, 8.6), AT["WHITE"], "north south up down" + (" west" if k == 0 else " east" if k == 2 else ""), {"north": R(W, 48 * K + a, 34 * K, 48 * K + b, 46 * K)})
    for k, x in enumerate((4, 42)):
        p.box("gamba_%d" % k, (x, 0, 7), (x + 2, 16, 9), AT["WOOD"], ALL), p.box("piede_%d" % k, (x - 0.4, 0, 2), (x + 2.4, 1.4, 14), AT["WOOD"], ALL)
    p.write()


def board():
    """The notice board: the two calls side by side, the one of the volunteers and the one of the civil service."""
    p = Piece("bacheca_bandi", M, W, ao=False)
    for k in range(2):
        for j in range(2):
            x0, x1, y0, y1 = 16 * k + (0.6 if k == 0 else 0), 16 * k + (16 if k == 0 else 15.4), 16 * j + (2 if j == 0 else 0), 16 * j + (16 if j == 0 else 14)
            p.box("sughero_%d%d" % (k, j), (x0, y0, 14.8), (x1, y1, 16), AT["CORK"], "north up down east west")
    for k, (x, u) in enumerate(((17.4, 26), (2.6, 41))):
        for j in range(2):
            # a poster eleven wide and fifteen and a half high, cut where the two cells meet
            y0, y1 = (6, 16) if j == 0 else (16, 21.4)
            v0, v1 = 18 * K * (21.4 - y1) / 15.4, 18 * K * (21.4 - y0) / 15.4
            p.box("bando_%d%d" % (k, j), (x, y0, 14.6), (x + 11.2, y1, 14.8), AT["WHITE"], "north", {"north": R(W, u * K, v0, (u + 13) * K, v1)})
    for k in range(2):
        x0, x1 = 16 * k + (1 if k == 0 else 0), 16 * k + (16 if k == 0 else 15)
        p.box("titolo_%d" % k, (x0, 24, 14.4), (x1, 28, 14.8), AT["DARK"], ALL, {"north": R(W, (56 + 31 - x1) * K, 0, (56 + 31 - x0) * K, 4 * K)})
        p.box("cornice_sotto_%d" % k, (16 * k, 1, 14.2), (16 * k + 16, 2, 16), AT["WOOD"], ALL), p.box("cornice_sopra_%d" % k, (16 * k, 30, 14.2), (16 * k + 16, 31, 16), AT["WOOD"], ALL)
    for k, x in enumerate((0, 31)):
        for j in range(2):
            p.box("cornice_%d%d" % (k, j), (x, 2 if j == 0 else 16, 14.2), (x + 1, 16 if j == 0 else 30, 16), AT["WOOD"], ALL)
    p.write()


def lockers():
    """Two steel lockers, one a little open, the boots under the bench of the other."""
    p = Piece("armadietti_caserma", M, ao=False)
    for k in range(2):
        for j in range(2):
            y0, y1 = 16 * j + (1.6 if j == 0 else 0), 16 * j + (16 if j == 0 else 13)
            p.box("corpo_%d%d" % (k, j), (16 * k + 0.4, y0, 5), (16 * k + 15.6, y1, 16), AT["STEEL"], ALL, {"north": q("LOCKER", 0, 0, 16, 16) if j else q("LOCKER", 0, 5, 16, 16)})
        p.box("zoccolo_%d" % k, (16 * k + 0.8, 0, 5.6), (16 * k + 15.2, 1.6, 15.6), AT["DARK"], ALL)
        p.box("nome_%d" % k, (16 * k + 2, 24.6, 4.8), (16 * k + 6, 25.8, 5), AT["WHITE"], "north"), p.box("nome_b%d" % k, (16 * k + 10, 24.6, 4.8), (16 * k + 14, 25.8, 5), AT["WHITE"], "north")
    p.box("zaino", (4, 29, 6.6), (13, 32, 14.4), AT["OLIVE"], ALL), p.box("zaino_tasca", (5.6, 29.4, 5.8), (11.4, 31, 6.6), AT["CRATE"], ALL)
    p.box("coperta_a", (18, 29, 7), (28, 30.4, 14), AT["OLIVE"], ALL), p.box("coperta_b", (18.6, 30.4, 7.4), (27.4, 31.6, 13.8), AT["STEEL"], ALL)
    p.write()


def crates():
    """Three crates of stores, stencilled with nothing, their latches and the rope of a handle."""
    p = Piece("casse_magazzino", M, ao=False)
    for name, (x0, y0, z0, x1, y1, z1) in (("grande", (0.6, 0, 2, 15.4, 8, 14)), ("media", (1.6, 8, 3, 12.6, 14, 13)), ("piccola", (3, 14, 4.4, 9.6, 18, 11.2))):
        p.box(name, (x0, y0, z0), (x1, y1, z1), AT["CRATE"], ALL)
        p.box(name + "_coperchio", (x0 - 0.3, y1 - 1.6, z0 - 0.3), (x1 + 0.3, y1 - 0.8, z1 + 0.3), AT["OLIVE"], ALL)
        for k, x in enumerate((x0 + 2, x1 - 3)):
            p.box("%s_gancio_%d" % (name, k), (x, y1 - 3, z0 - 0.6), (x + 1, y1 - 1, z0 - 0.2), AT["STEEL"], ALL)
    p.box("corda", (15.4, 4, 6.4), (15.9, 4.8, 9.6), AT["ROPE"], ALL)
    p.write()


def window():
    """A window of the barracks, two blocks wide and three high: the frame of light stone, two casements painted white, the green louvred shutters open flat on the wall."""
    p = Piece("finestra_caserma", M, "vetri", ao=False)
    for j in range(3):
        y0, y1 = 16 * j, 16 * j + 16
        p.box("spalla_o_%d" % j, (0, y0, 0), (3, y1, 16), AT["MARBLE"], "north south east"), p.box("spalla_e_%d" % j, (29, y0, 0), (32, y1, 16), AT["MARBLE"], "north south west")
    for k in range(2):
        a, b = 16 * k, 16 * k + 16
        p.box("davanzale_%d" % k, (a - (1 if k == 0 else 0), 0, -1.6), (b + (1 if k == 1 else 0), 3, 16), AT["MARBLE"], ALL)
        p.box("architrave_%d" % k, (a, 44, 0), (b, 48, 16), AT["MARBLE"], "north south down up")
        p.box("cornice_%d" % k, (a - (1 if k == 0 else 0), 46.4, -1.4), (b + (1 if k == 1 else 0), 48, 0), AT["MARBLE"], ALL)
        # the casement of this half: its frame and three panes
        x0, x1 = (3 if k == 0 else 16), (16 if k == 0 else 29)
        for j, (y0, y1) in enumerate(((3, 16), (16, 32), (32, 44))):
            p.box("montante_%d%d_a" % (k, j), (x0, y0, 6), (x0 + 1.2, y1, 7.6), AT["WHITE"], "north south east west"), p.box("montante_%d%d_b" % (k, j), (x1 - 1.2, y0, 6), (x1, y1, 7.6), AT["WHITE"], "north south east west")
            p.box("traversa_%d%d" % (k, j), (x0 + 1.2, y0 if j == 0 else y0 - 0.6, 6), (x1 - 1.2, (y0 if j == 0 else y0 - 0.6) + 1.2, 7.6), AT["WHITE"], "north south up down")
            p.box("vetro_%d%d" % (k, j), (x0 + 1.2, y0 + 0.6, 6.8), (x1 - 1.2, y1, 6.8), PANE, "north south")
        p.box("traversa_alta_%d" % k, (x0 + 1.2, 42.8, 6), (x1 - 1.2, 44, 7.6), AT["WHITE"], "north south down")
    # the shutters, flat on the wall on each side: a frame and its slats
    for side, x in (("o", -11), ("e", 32.4)):
        for j in range(3):
            y0, y1 = 16 * j + (3.4 if j == 0 else 0), 16 * j + (16 if j < 2 else 11.6)
            p.box("anta_%s_%d" % (side, j), (x, y0, -0.9), (x + 10.6, y1, -0.2), AT["GREEN"], ALL)
            y = y0 + 1.2
            n = 0
            while y < y1 - 1:
                p.box("stecca_%s_%d%d" % (side, j, n), (x + 1.4, y, -1.3), (x + 9.2, y + 0.7, -0.9), AT["SHUTTER"], "north up down")
                y, n = y + 2, n + 1
        for j, y in enumerate((8, 24, 38)):  # the hinges
            x0 = -0.8 if side == "o" else 31.4
            p.box("cardine_%s_%d" % (side, j), (x0, y, -0.7), (x0 + 1.4, y + 1.4, 0.3), AT["DARK"], ALL)
    p.write()


def pull_up():
    """The bars of the training ground: two posts, two bars at two heights, the sand under them."""
    p = Piece("sbarra_trazioni", M, ao=False)
    for k in range(3):
        p.box("sabbia_%d" % k, (16 * k + (1 if k == 0 else 0), 0, 1), (16 * k + (15 if k == 2 else 16), 0.6, 15), AT["SAND"], SIDES + " up")
    for n, (x, top) in enumerate(((2, 44), (23, 44), (44, 34))):
        for k in range(3):
            y0, y1 = 16 * k, min(top, 16 * k + 16)
            if y1 > y0:
                p.box("palo_%d%d" % (n, k), (x, y0, 7), (x + 2, y1, 9), AT["GREEN"], ALL)
        p.box("cappello_%d" % n, (x - 0.4, top, 6.6), (x + 2.4, top + 0.8, 9.4), AT["DARK"], ALL)
    for n, (y, x0, x1) in enumerate(((41, 4, 23), (31, 25, 44))):
        x = x0
        k = 0
        while x < x1:
            end = min(16 * (int(x) // 16) + 16, x1)
            p.box("traversa_%d%d" % (n, k), (x, y, 7.4), (end, y + 1.2, 8.6), AT["STEEL"], ALL)
            x, k = end, k + 1
    p.write()


def pieces():
    fence()
    sign()
    box()
    bar()
    pole()
    plaques()
    board()
    lockers()
    crates()
    window()
    pull_up()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "forze")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    textures()
    pieces()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
