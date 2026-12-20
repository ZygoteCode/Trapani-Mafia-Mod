#!/usr/bin/env python3
"""
What stands inside the sports hall of Trapani: the rows of plastic seats of the steps, green on the long sides, yellow in their middle,
white behind the baskets, and the basket with its stand. Textures and first drafts, as tools/gen_interni.py does for the houses: facing
north, who sits looks at z < 0 and the arm of the basket goes out to z < 0. No brands.

    python tools/gen_palasport.py                      draws the textures and writes the drafts (.../block/palasport)
    python tools/blockbench_mcp.py porta palasport     takes them through the MCP: projects, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, SIDES, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "palasport")
SEATS = {"verde": "#2E7A56", "giallo": "#D9B64A", "bianco": "#D5DCCB"}
draft.SIZES.update({"seggiolino_" + s: 16 for s in SEATS})
draft.SIZES["canestro"] = 64
draft.SIZES["porta_calcetto"] = 64
draft.SIZES["riga_campo"] = 16


def textures():
    """16x16 for a seat: the pan and the back, one over the other, the steel under them. 64x64 for the basket."""
    for k, (name, colour) in enumerate(SEATS.items()):
        a = Sheet(16, 16, 4100 + k)
        a.flat(0, 0, 16, 16, colour, 0.02)
        a.rim(0, 0, 7, 7, colour, 1.2, 0.7)             # the back, with the hole one carries it by
        for x in range(2, 5):
            a.px(x, 1, shade(hexc(colour), 0.42))
        a.rim(0, 8, 7, 16, colour, 1.14, 0.78)          # the pan, hollow in the middle, with the drain for who washes the steps
        for y in range(10, 14):
            for x in range(2, 5):
                a.px(x, y, shade(hexc(colour), 0.86))
        a.px(3, 12, shade(hexc(colour), 0.4))
        a.flat(8, 0, 16, 16, "#8D9499", 0.03)
        a.save("seggiolino_" + name)
    a = Sheet(64, 64, 4110)
    # (0,0)-(29,17) the board   (32,0)-(48,16) its padding   (48,0)-(64,16) steel   (0,20)-(8,28) the net, nothing between its threads   (32,16)-(48,32) the orange of the rim
    a.flat(0, 0, 29, 17, "#E9EEF0", 0.01)
    a.rim(0, 0, 29, 17, "#F4F6F6", 1.0, 0.92)
    for x in range(10, 19):
        for y in (7, 15):
            a.px(x, y, hexc("#B7372E"))
    for y in range(7, 16):
        a.px(10, y, hexc("#B7372E"))
        a.px(18, y, hexc("#B7372E"))
    a.flat(32, 0, 48, 16, "#7E2433", 0.03)
    a.rim(32, 0, 48, 16, "#7E2433", 1.2, 0.7)
    a.flat(48, 0, 64, 16, "#3A4250", 0.03)
    a.flat(32, 16, 48, 32, "#DE6A2A", 0.02)
    for y in range(8):
        for x in range(8):
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                a.px(x, 20 + y, shade(hexc("#F4F4F0"), 1.0 - 0.03 * y))
    a.save("canestro")
    a = Sheet(64, 64, 4120)
    # (0,0)-(16,16) the white paint of posts and bar, darker where the ball hits it   (16,0)-(32,16) the grey steel of the frame behind
    # (0,16)-(48,48) the net at the back   (48,16)-(58,48) the net of a side   (0,48)-(48,58) the net on top: a thread every fourth pixel, nothing between
    a.flat(0, 0, 16, 16, "#EEEDE6", 0.015)
    for y in range(16):
        a.px(0, y, shade(hexc("#EEEDE6"), 0.84))
        a.px(15, y, shade(hexc("#EEEDE6"), 0.9))
    for x, y in ((5, 3), (9, 11), (12, 6), (3, 13)):
        a.px(x, y, hexc("#B9B7AE"))
    a.flat(16, 0, 32, 16, "#5E666B", 0.03)
    a.rim(16, 0, 32, 16, "#5E666B", 1.12, 0.8)
    for x0, y0, x1, y1 in ((0, 16, 48, 48), (48, 16, 58, 48), (0, 48, 48, 58)):
        for y in range(y0, y1):
            for x in range(x0, x1):
                if (x - x0) % 4 == 0 or (y - y0) % 4 == 0:
                    a.px(x, y, shade(hexc("#F1F1EA"), 0.93 if (x * 7 + y * 3) % 11 == 0 else 1.0))
    a.save("porta_calcetto")
    a = Sheet(16, 16, 4130)
    # the white paint of the lines of a pitch on the grass, a little worn: brighter where it was painted again
    for y in range(16):
        for x in range(16):
            worn = (x * 5 + y * 11) % 13 == 0
            a.px(x, y, shade(hexc("#F3F3EC"), 0.86 if worn else 1.0 - 0.02 * ((x + y) % 3)))
    a.save("riga_campo")


def seats():
    s = "seggiolino_verde"
    p = Piece("seggiolino", s, ao=False)
    steel = R(s, 8, 0, 16, 16, True)
    p.box("barra", (0, 4.2, 7.6), (16, 5.4, 8.8), steel, "north south up down")
    for k in range(2):
        x = 0.7 + 8 * k
        p.box("seduta_%d" % k, (x, 5.4, 4), (x + 6.6, 6.6, 11.4), R(s, 0, 14, 7, 16), ALL, {"up": R(s, 0, 8, 7, 16), "down": R(s, 1, 10, 6, 14)})
        p.box("schienale_%d" % k, (x, 6.2, 10.6), (x + 6.6, 13.6, 11.8), R(s, 0, 0, 7, 7), ALL, {"up": R(s, 0, 0, 7, 1), "east": R(s, 0, 0, 1, 7), "west": R(s, 0, 0, 1, 7), "down": R(s, 0, 6, 7, 7)},
              turn=("x", -9, (x, 6.2, 11.2)))
        p.box("gamba_%d" % k, (x + 2.8, 0, 7.7), (x + 3.8, 4.2, 8.7), steel, SIDES)
    p.write()


def basket():
    c = "canestro"
    p = Piece("canestro", c, ao=False)
    pad, steel, rim, net = R(c, 32, 0, 48, 16), R(c, 48, 0, 64, 16, True), R(c, 32, 16, 48, 32, True), R(c, 0, 20, 8, 28)
    p.box("zavorra", (-1, 0, 4), (17, 8, 16), pad, ALL)
    p.box("palo_basso", (5.6, 8, 7.6), (10.4, 32, 12.4), pad, SIDES + " up")
    p.box("palo_alto", (6.8, 32, 8.8), (9.2, 56, 11.2), steel, SIDES + " up")
    p.box("braccio", (7.2, 52.4, -6), (8.8, 54.6, 9), steel, ALL)
    p.box("puntone", (7.4, 44, -5.2), (8.6, 45.4, 9.6), steel, ALL, turn=("x", 26, (8, 44, 9.6)))
    p.box("tabellone", (-6.4, 46, -7), (22.4, 62.8, -6.2), R(c, 0, 0, 29, 17), "north south east west up down",
          {"east": R(c, 0, 0, 1, 17), "west": R(c, 0, 0, 1, 17), "up": R(c, 0, 0, 29, 1), "down": R(c, 0, 0, 29, 1), "south": R(c, 0, 0, 29, 6)})
    for name, a, b in (("destra", (4.2, 48.4, -14.6), (4.9, 49.2, -7)), ("sinistra", (11.1, 48.4, -14.6), (11.8, 49.2, -7)), ("davanti", (4.9, 48.4, -14.6), (11.1, 49.2, -13.9)),
                       ("dietro", (4.9, 48.4, -8), (11.1, 49.2, -7.3))):
        p.box("ferro_" + name, a, b, rim, ALL)
    for name, a, b, f in (("rete_davanti", (4.9, 41.4, -13.9), (11.1, 48.4, -13.9), "north south"), ("rete_dietro", (4.9, 41.4, -8), (11.1, 48.4, -8), "north south"),
                          ("rete_destra", (4.9, 41.4, -13.9), (4.9, 48.4, -8), "east west"), ("rete_sinistra", (11.1, 41.4, -13.9), (11.1, 48.4, -8), "east west")):
        p.box(name, a, b, net, f)
    p.write()


def goal():
    """
    The five-a-side goal of the pitches given back (phase 16 [NC-93]): three blocks wide and two high like the real ones, white posts eight
    centimetres thick, a grey frame that holds the net sixty centimetres behind. The mouth faces north (z < 0), where who shoots stands.
    """
    c = "porta_calcetto"
    p = Piece("porta_calcetto", c, ao=False)
    white, grey = R(c, 0, 0, 16, 16, True), R(c, 16, 0, 32, 16, True)
    back, side, top = R(c, 0, 16, 48, 48, True), R(c, 48, 16, 58, 48, True), R(c, 0, 48, 48, 58, True)
    t, f, d = 1.3, 0.8, 10.0  # the posts, the frame, how deep the net goes
    p.box("palo_ovest", (0, 0, 0), (t, 32, t), white, ALL)
    p.box("palo_est", (48 - t, 0, 0), (48, 32, t), white, ALL)
    p.box("traversa", (t, 32 - t, 0), (48 - t, 32, t), white, "north south up down")
    p.box("dietro_ovest", (0, 0, d - f), (f, 32 - f, d), grey, ALL)
    p.box("dietro_est", (48 - f, 0, d - f), (48, 32 - f, d), grey, ALL)
    p.box("alto_dietro", (0, 32 - f, d - f), (48, 32, d), grey, ALL)
    p.box("terra_dietro", (f, 0, d - f), (48 - f, f, d), grey, "north south up")
    p.box("terra_ovest", (0, 0, t), (f, f, d - f), grey, "east west up")
    p.box("terra_est", (48 - f, 0, t), (48, f, d - f), grey, "east west up")
    p.box("alto_ovest", (0, 32 - f, t), (f, 32, d - f), grey, "east west up down")
    p.box("alto_est", (48 - f, 32 - f, t), (48, 32, d - f), grey, "east west up down")
    p.box("rete_dietro", (f, f, d - f / 2), (48 - f, 32 - f, d - f / 2), back, "north south")
    p.box("rete_ovest", (f / 2, f, t), (f / 2, 32 - f, d - f), side, "east west")
    p.box("rete_est", (48 - f / 2, f, t), (48 - f / 2, 32 - f, d - f), side, "east west")
    p.box("rete_alto", (t, 32 - f / 2, t), (48 - t, 32 - f / 2, d - f), top, "up down")
    p.write()


def lines():
    """
    The lines of the pitches given back: two pixels wide (twelve centimetres, as the real ones), a breath above the grass. Drawn facing north: the line runs east-west;
    the corner goes east and south from the middle of the cell; the T is a line east-west with the halfway line going south.
    """
    c = "riga_campo"
    paint = R(c, 0, 0, 16, 16, True)
    h, a, b = 0.25, 7.0, 9.0
    p = Piece("riga_campo", c, ao=False)
    p.box("riga", (0, 0, a), (16, h, b), paint, "up north south")
    p.write()
    p = Piece("riga_campo_angolo", c, ao=False)
    p.box("verso_est", (a, 0, a), (16, h, b), paint, "up north south east")
    p.box("verso_sud", (a, 0, b), (b, h, 16), paint, "up east west south")
    p.write()
    p = Piece("riga_campo_t", c, ao=False)
    p.box("riga", (0, 0, a), (16, h, b), paint, "up north south")
    p.box("meta_campo", (a, 0, b), (b, h, 16), paint, "up east west south")
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    seats()
    basket()
    goal()
    lines()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
