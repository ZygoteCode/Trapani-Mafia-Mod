#!/usr/bin/env python3
"""
What the shops put outside and inside (phase 22): the blackboard on its easel that says whether they are open and why they are not, the poster of the sales, the fitting room with its curtain, the long
mirror. Shops and goods without a name; no brand.

    python tools/gen_commercio.py                    draws the textures and writes the drafts (.../block/commercio)
    python tools/blockbench_mcp.py porta commercio   takes them through the MCP: project, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, MARKER, NARROW, SIDES, board, middle, scribble
from gen_rifatti import shade, smooth

LAVAGNE = ("aperto", "offerta", "ferie", "lutto", "riposo", "turno")
draft.SIZES.update({**{"lavagna_bottega_" + k: 64 for k in LAVAGNE}, "camerino": 64, "specchio_lungo": 64, "manifesto_saldi": 64, "distributore_automatico": 64})
CHALK, YELLOW, PINK = "#F2F0E8", "#F1D25A", "#F0A6B4"


def slate(d, h=183):
    """The frame of wood and the slate, wiped many times."""
    d.rectangle((0, 0, 175, h), fill="#8A5B34")
    d.rectangle((8, 8, 167, h - 8), fill="#2B3230")
    for k in range(9):
        x = 14 + (k * 47) % 120
        d.line((x, 20 + k * 17, x + 40, 14 + k * 17), fill="#323A37", width=5)


def blackboards():
    def aperto(d):
        slate(d)
        middle(d, (8, 14, 167, 62), "APERTO", MARKER, 42, CHALK)
        d.arc((36, 58, 140, 80), 10, 170, fill=YELLOW, width=5)
        for k, w in enumerate((104, 82, 116)):
            scribble(d, 30, 94 + k * 24, 30 + w, (CHALK, YELLOW, CHALK)[k], 13, 3 + k * 5)

    def offerta(d):
        slate(d)
        middle(d, (8, 12, 167, 50), "OGGI", MARKER, 36, CHALK)
        d.polygon([(88, 48), (102, 66), (126, 60), (120, 84), (142, 96), (120, 108), (126, 132), (102, 126), (88, 144), (74, 126), (50, 132), (56, 108), (34, 96), (56, 84), (50, 60), (74, 66)], fill=YELLOW)
        middle(d, (40, 70, 136, 124), "3x2", BOLD, 34, "#2B3230")
        scribble(d, 34, 152, 142, CHALK, 12, 7)

    def ferie(d):
        slate(d)
        middle(d, (8, 12, 167, 52), "CHIUSO", MARKER, 40, CHALK)
        middle(d, (8, 46, 167, 82), "per ferie", HAND, 27, PINK)
        d.ellipse((112, 88, 146, 122), fill=YELLOW)  # the sun, the sea, an umbrella
        d.polygon([(30, 128), (66, 92), (102, 128)], fill=PINK)
        d.line((66, 92, 66, 158), fill=CHALK, width=4)
        for k in range(3):
            d.arc((20 + k * 46, 150, 66 + k * 46, 172), 180, 360, fill="#8FC7E8", width=5)

    def lutto(d):
        slate(d)
        d.rectangle((8, 8, 167, 30), fill="#16191A")
        middle(d, (8, 44, 167, 88), "chiuso", HAND, 32, CHALK)
        middle(d, (8, 86, 167, 130), "per lutto", HAND, 32, CHALK)

    def riposo(d):
        slate(d)
        middle(d, (8, 22, 167, 74), "OGGI", MARKER, 42, CHALK)
        middle(d, (8, 72, 167, 124), "RIPOSO", MARKER, 40, YELLOW)
        for k, (x, s) in enumerate(((56, 26), (84, 33), (116, 40))):  # somebody is asleep
            middle(d, (x - 16, 126 - k * 2, x + 24, 170 - k * 2), "z", HAND, s, CHALK)

    def turno(d):
        slate(d)
        d.rectangle((72, 16, 104, 88), fill="#3FA65C")
        d.rectangle((52, 36, 124, 68), fill="#3FA65C")
        middle(d, (8, 88, 167, 128), "DI TURNO", NARROW, 38, CHALK)
        middle(d, (8, 126, 167, 164), "suonare", HAND, 28, YELLOW)

    for n, (k, draw) in enumerate(zip(LAVAGNE, (aperto, offerta, ferie, lutto, riposo, turno))):
        board("lavagna_bottega_" + k, draw, 8300 + n, 0.03, "#7A5030")
    c = "lavagna_bottega_aperto"
    p = Piece("lavagna_bottega", c)
    wood = R(c, 0, 54, 44, 64, False)
    p.box("tavola", (3, 1.2, 5.2), (13, 13.4, 5.9), wood, ALL, {"north": R(c, 0, 0, 44, 46)}, turn=("x", 9, (8, 13.4, 6)))
    p.box("dietro", (3, 1.2, 8.8), (13, 13.4, 9.4), wood, ALL, turn=("x", -9, (8, 13.4, 9)))
    for k, x in enumerate((3, 12)):
        p.box("piede_%d" % k, (x, 0, 3.2), (x + 1, 1.2, 4.6), wood, SIDES + " up down")
        p.box("piede_dietro_%d" % k, (x, 0, 10.6), (x + 1, 1.2, 12), wood, SIDES + " up down")
    p.box("cerniera", (3.4, 13.2, 5.4), (12.6, 14, 9.2), wood, ALL)
    p.write()


def sales():
    def poster(d):
        d.rectangle((0, 0, 207, 159), fill="#C2272D")
        middle(d, (0, 4, 207, 70), "SALDI", BOLD, 62, "#FDF6E8")
        d.ellipse((58, 66, 150, 158), fill="#F6D33C")
        middle(d, (58, 70, 150, 152), "-30%", BOLD, 34, "#C2272D")
        scribble(d, 8, 128, 52, "#F2C9C4", 9, 5)
        scribble(d, 156, 128, 202, "#F2C9C4", 9, 9)
    board("manifesto_saldi", poster, 8310, 0.02, "#EFE6D8")
    t = "manifesto_saldi"
    p = Piece(t, t, ao=False)
    edge = R(t, 0, 54, 52, 64, False)
    p.box("foglio", (1.4, 2, 15.6), (14.6, 12.2, 15.9), edge, ALL, {"north": R(t, 0, 0, 52, 40)})
    p.write()


def fitting_room():
    s = Sheet(64, 64, 8320)
    smooth(s, 0, 0, 16, 32, "#D9CDB8", 1.08, 0.9)
    for y in range(32):  # the curtain: folds of a heavy cloth
        for x in range(32):
            fold = (x * 3 // 4) % 4
            k = (1.18, 1.0, 0.82, 0.96)[fold] * (1.06 - 0.006 * y)
            s.px(16 + x, y, shade(hexc("#8E2F3C"), k * (0.8 if y > 29 else 1)))
    smooth(s, 48, 0, 64, 16, "#B89B62", 1.25, 0.8)
    smooth(s, 0, 32, 32, 48, "#A98D6B", 1.05, 0.92)
    for x in range(0, 32, 8):
        for y in range(32, 48):
            s.px(x, y, shade(hexc("#A98D6B"), 0.75))
    s.save("camerino")
    t = "camerino"
    p = Piece(t, t)
    panel, cloth, brass, floor = R(t, 0, 0, 16, 32), R(t, 16, 0, 48, 32), R(t, 48, 0, 64, 16, True), R(t, 0, 32, 32, 48)
    p.box("pedana", (0, 0, 0), (16, 0.6, 16), floor, SIDES + " up")
    p.box("fondo", (0, 0.6, 15), (16, 32, 16), panel, SIDES + " up")
    p.box("lato_a", (0, 0.6, 1), (1, 32, 15), panel, SIDES + " up")
    p.box("lato_b", (15, 0.6, 1), (16, 32, 15), panel, SIDES + " up")
    p.box("asta", (0, 29.4, 0.8), (16, 30.2, 1.6), brass, ALL)
    for k in range(6):  # the curtain drawn to one side
        x = 1.1 + k * 1.25
        z = 0.7 if k % 2 else 1.3
        p.box("piega_%d" % k, (x, 2.4, z), (x + 1.25, 29.4, z + 0.5), cloth, SIDES)
    p.box("gancio", (10, 24, 14.2), (10.6, 25.4, 15), brass, SIDES + " up down")
    p.box("sgabello", (9.4, 0.6, 9), (13.8, 8, 13.4), floor, SIDES + " up")
    p.write()

    s = Sheet(64, 64, 8321)
    for y in range(48):  # the glass: the sky of the shop, a slanting light
        for x in range(20):
            k = 1.06 - 0.004 * y + (0.14 if (x + y) % 23 < 4 else 0)
            s.px(x, y, shade(hexc("#B9CBD3"), k))
    smooth(s, 24, 0, 40, 48, "#6E4A2C", 1.15, 0.85)
    s.save("specchio_lungo")
    t = "specchio_lungo"
    p = Piece(t, t)
    glass, wood = R(t, 0, 0, 20, 48), R(t, 24, 0, 40, 48, True)
    tilt = ("x", -5, (8, 0, 12))
    p.box("vetro", (3.6, 2.6, 11.6), (12.4, 28, 12), wood, SIDES + " up down", {"north": glass}, turn=tilt)
    p.box("montante_a", (2.6, 1, 11.2), (3.6, 29, 12.4), wood, SIDES + " up down", turn=tilt)
    p.box("montante_b", (12.4, 1, 11.2), (13.4, 29, 12.4), wood, SIDES + " up down", turn=tilt)
    p.box("sopra", (3.6, 28, 11.2), (12.4, 29, 12.4), wood, SIDES + " up down", turn=tilt)
    p.box("sotto", (3.6, 1.6, 11.2), (12.4, 2.6, 12.4), wood, SIDES + " up down", turn=tilt)
    for k, x in enumerate((2, 12.6)):
        p.box("piede_%d" % k, (x, 0, 7), (x + 1.4, 1, 15.6), wood, ALL)
    p.write()


def machine():
    """The machine that sells at three in the morning: the glass with the rows of packets, the panel with the keys, the flap below. The packets are of nobody."""
    s = Sheet(64, 64, 8330)
    import random
    rng = random.Random(5)
    for y in range(40):  # the glass front, five shelves of packets, lit from inside
        for x in range(24):
            k = 1.1 - 0.005 * y
            s.px(x, y, shade(hexc("#1C2A33"), k))
    colours = ("#D8443C", "#F1B82E", "#3F8AC2", "#58A65C", "#E27FA6", "#F2EEE2", "#8A5AA8", "#E0782E")
    for row in range(5):
        for col in range(5):
            c = colours[rng.randrange(len(colours))]
            for y in range(5):
                for x in range(4):
                    s.px(2 + col * 4 + (x if x < 3 else 0), 2 + row * 8 + y, shade(hexc(c), 1.2 - 0.09 * y + (0.15 if x == 0 else 0)))
        for x in range(24):
            s.px(x, 7 + row * 8, hexc("#AEB9C0")), s.px(x, 8 + row * 8, hexc("#5F6A72"))
    smooth(s, 24, 0, 40, 40, "#B7322C", 1.14, 0.86)
    smooth(s, 40, 0, 56, 16, "#2A2F35")
    for k in range(9):
        x, y = 42 + k % 3 * 4, 3 + k // 3 * 4
        for dy in range(2):
            for dx in range(3):
                s.px(x + dx, y + dy, shade(hexc("#D9DEE2"), 1 - 0.2 * dy))
    for x in range(41, 55):
        s.px(x, 0, hexc("#7DE08A" if x % 3 else "#3FA65C"))
    smooth(s, 40, 16, 56, 32, "#15191D")
    s.save("distributore_automatico")
    t = "distributore_automatico"
    p = Piece(t, t)
    red, dark, glass, keys = R(t, 24, 0, 40, 40), R(t, 40, 16, 56, 32), R(t, 0, 0, 24, 40), R(t, 40, 0, 56, 16)
    p.box("corpo", (0.6, 0.6, 3), (15.4, 31, 15.6), red, ALL)
    p.box("base", (1.4, 0, 4), (14.6, 0.6, 15), dark, SIDES)
    p.box("vetrina", (1.6, 8.4, 2.5), (10.8, 29.6, 3), dark, SIDES + " up down", {"north": glass})
    p.box("pannello", (11.4, 15, 2.6), (14.6, 22, 3), dark, SIDES + " up down", {"north": keys})
    p.box("fessura", (12.2, 23.4, 2.7), (13.8, 24, 3), dark, SIDES + " up down")
    p.box("sportello", (3, 2.4, 2.6), (12.6, 6.6, 3), dark, SIDES + " up down")
    p.box("insegna", (1.6, 29.9, 2.7), (14.4, 30.7, 3), glass, SIDES + " up")
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "commercio")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    blackboards()
    sales()
    fitting_room()
    machine()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
