#!/usr/bin/env python3
"""
What was left of the fire brigade (phase 26): the bucket to wash the pumper, the rope down the training tower with its harness and its dummy, the sign of the meeting point of a school, the float of the divers and what
one finds on the sea bed, the crack of an old house with its glass tell-tale, the order on the door, the raking shore, the suitcases on the pavement. No firm, no coat of arms.

    python tools/gen_soccorsi_pezzi.py                      draws the textures and writes the drafts (.../block/soccorsi)
    python tools/blockbench_mcp.py porta soccorsi     takes them through the MCP: project, checks, exports
"""
import math
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, SIDES, middle
from gen_rifatti import shade
from gen_vendere import lettering

N, T, S, W = "soccorsi", "pompieri", "soccorso_vvf", "falegname"
draft.SIZES.update({N: 64, T: 64, S: 64, W: (64, 96)})


def crack(s, rng):
    """A crack that goes up a wall, thirty-two by forty-eight, with the plaster fallen beside it; the rest is a hole."""
    x, points = 9.0, []
    for y in range(48):
        x += rng.uniform(-1.0, 1.25) if y % 5 else rng.uniform(-3.2, 4.0)
        x = min(27, max(4, x))
        points.append(x)
    for y, x in enumerate(points):
        wide = 1.1 + 1.7 * math.sin(math.pi * y / 47) + rng.random() * 0.7
        for k in range(32):
            far = abs(k - x)
            if far < wide * 0.55:
                s.px(k, 16 + y, (30, 24, 20, 255))
            elif far < wide:
                s.px(k, 16 + y, (74, 60, 48, 255))
            elif far < wide + 1.4 and rng.random() < 0.5:
                s.px(k, 16 + y, (232, 222, 200, 190))
    for cx, cy, r in ((14, 30, 4.4), (19, 44, 5.2), (10, 12, 3.0)):  # where the plaster has come off one sees the stone
        for y in range(48):
            for x in range(32):
                a = math.atan2(y - cy, x - cx)
                far = math.hypot(x - cx, y - cy) / (r * (1 + 0.28 * math.sin(3 * a + cx) + 0.16 * math.sin(7 * a)))
                if far < 1 and abs(x - points[y]) > 1.2:
                    s.px(x, 16 + y, shade(hexc("#C3A26C"), 0.7 if far > 0.84 else 0.9 + rng.random() * 0.2))
    side = [(12, 7), (13, 6), (15, 6), (16, 5), (18, 4), (20, 4), (21, 3)]  # a smaller one that leaves it
    for x, y in side:
        s.px(x, 16 + y + 14, (52, 42, 34, 255)), s.px(x + 1, 16 + y + 14, (52, 42, 34, 200))


def textures():
    rng = random.Random(2670)
    s = Sheet(64, 64, 9260)
    for y in range(16):
        for x in range(16):
            twist = (x + y) % 4
            s.px(x, y, shade(hexc("#E6D9B4" if (x + y) // 8 % 2 == 0 else "#D9B04A"), (0.72, 0.94, 1.08, 0.96)[twist]))
            d = math.hypot(x % 5 - 2, y % 5 - 2)
            s.px(16 + x, y, shade(hexc("#DDF1F6"), 0.82 if 1.6 < d < 2.4 else 1.12 if d < 1 else 1.0))  # foam

    def meeting(d, w, h):
        d.rectangle((0, 0, w, h), fill="#0E7A46")
        d.rectangle((5, 5, w - 6, h - 6), outline="#FFFFFF", width=4)
        cx, cy = w / 2, h * 0.4
        for k in (-1, 0, 1):  # three people, the arrows that come to them from the corners
            x = cx + k * w * 0.1
            d.ellipse((x - 9, cy - 34, x + 9, cy - 16), fill="#FFFFFF"), d.rounded_rectangle((x - 10, cy - 13, x + 10, cy + 26), 6, fill="#FFFFFF")
        for sx, sy in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            x, y = cx + sx * w * 0.36, cy + sy * h * 0.24
            d.line((x, y, x - sx * 26, y - sy * 16), fill="#FFFFFF", width=9)
            d.polygon([(x - sx * 40, y - sy * 24), (x - sx * 18, y - sy * 24), (x - sx * 30, y - sy * 2)], fill="#FFFFFF")
        middle(d, (0, h * 0.7, w, h * 0.95), "PUNTO DI RACCOLTA", BOLD, 23, "#FFFFFF")
    lettering(s, 32, 0, 32, 24, meeting)
    crack(s, random.Random(2671))

    def order(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F8F4E8")
        d.rectangle((0, 0, w, h * 0.17), fill="#D9D2BE")
        middle(d, (0, 0, w, h * 0.17), "COMUNE", BOLD, 19, "#3A3A3A")
        middle(d, (0, h * 0.2, w, h * 0.34), "ORDINANZA", BOLD, 19, "#B3261E")
        middle(d, (0, h * 0.34, w, h * 0.46), "di sgombero", HAND, 18, "#3A3A3A")
        for k in range(6):
            y = h * (0.52 + k * 0.06)
            d.line((w * 0.12, y, w * (0.88 if k % 3 else 0.7), y), fill="#7A766C", width=3)
        d.ellipse((w * 0.58, h * 0.84, w * 0.86, h * 0.98), outline="#3A5AA0", width=4)
    lettering(s, 32, 24, 16, 22, order)
    for y in range(16):
        for x in range(16):
            strap = x in (4, 11)
            s.px(48 + x, 24 + y, shade(hexc("#5A3A22" if strap else "#9A6236"), (1.25 if y == 8 and strap else 0.78 if y in (0, 15) or x in (0, 15) else 1.0) * (0.94 + rng.random() * 0.12)))
            zipped = y in (7, 8)
            s.px(48 + x, 40 + y, shade(hexc("#B9BEC4" if zipped and x % 2 else "#2F5C86"), (0.8 if x % 4 == 3 else 1.04) * (0.95 + rng.random() * 0.1)))
            wet = rng.random()
            s.px(32 + x, 46 + y, shade(hexc("#6E8A4A" if wet < 0.2 else "#9A5A34" if wet < 0.62 else "#7A4A30" if wet < 0.9 else "#C9C2A8"), 0.84 + rng.random() * 0.3))
    for x in range(16):  # the dark of a corridor
        s.px(32 + x, 62, (24, 25, 29, 255)), s.px(32 + x, 63, (28, 29, 33, 255))
    for y in range(8):
        for x in range(8):
            s.px(48 + x, 56 + y, (178, 214, 222, 150) if (x + y) % 5 else (236, 248, 250, 220))
            s.px(56 + x, 56 + y, shade(hexc("#F1EEE6"), 0.9 + rng.random() * 0.14))
    s.save(N)


def workshop():
    """The carpenter's: the board over the door, bricks, two finished doors, the soot over an opening, charred wood, a burnt sheet of iron, new wood."""
    rng = random.Random(2680)
    s = Sheet(64, 96, 9270)

    def board(d, w, h):
        d.rectangle((0, 0, w, h), fill="#6B4426")
        d.rectangle((6, 6, w - 7, h - 7), fill="#E9D3A2")
        for k in range(5):  # the grain
            y = 16 + k * h * 0.17
            d.line((8, y, w * 0.4, y + 5, w - 9, y - 3), fill="#DBC08A", width=3)
        middle(d, (0, 0, w, h), "FALEGNAME", BOLD, 58, "#4A2814")
    lettering(s, 0, 0, 48, 14, board)

    def again(d, w, h):  # painted by hand on a piece of plywood, with the door they begin again from
        d.rectangle((0, 0, w, h), fill="#D8B983")
        for k in range(6):
            y = 6 + k * h * 0.17
            d.line((0, y, w * 0.5, y + 7, w, y - 2), fill="#C9A66C", width=4)
        middle(d, (0, h * 0.04, w * 0.8, h * 0.98), "RIAPRO", HAND, 62, "#A33A22")
        x, y = w * 0.83, h * 0.2
        d.rectangle((x, y, x + w * 0.12, y + h * 0.62), fill="#4E7A5A", outline="#2E4A36", width=4)
        d.ellipse((x + w * 0.085, y + h * 0.3, x + w * 0.105, y + h * 0.38), fill="#E8D27A")
    lettering(s, 0, 80, 40, 16, again)
    for y in range(16):
        for x in range(16):
            row = y // 4
            joint = y % 4 == 3 or (x + (4 if row % 2 else 0)) % 8 == 7
            brick = ((x + (4 if row % 2 else 0)) // 8 * 7 + row * 3) % 5
            s.px(48 + x, y, shade(hexc("#C9BFAE" if joint else "#A9502F"), (0.8 if joint else 0.84 + 0.07 * brick) * (0.95 + rng.random() * 0.1)))
            crackle = (x + (y // 5) * 3) % 7 == 0 or y % 5 == 0 and (x * 7 + y) % 11 < 5
            s.px(32 + x, 16 + y, shade(hexc("#0E0C0B" if crackle else "#2B2623"), 0.85 + rng.random() * 0.5) if rng.random() > 0.03 else hexc("#8E8A84"))
            ridge = (0.72, 0.95, 1.12, 0.95)[x % 4]
            burnt = 0.5 + 0.5 * math.sin(x * 0.5 + y * 0.32 + 1.1 * math.sin(y * 0.6))
            s.px(48 + x, 16 + y, shade(hexc("#2A2422" if burnt > 0.62 else "#7A3E22" if burnt > 0.34 else "#A6352C"), ridge * (0.9 + rng.random() * 0.2)))
            s.px(32 + x, 32 + y, shade(hexc("#D8B27C"), (0.72 if x % 5 == 4 else 0.94 + 0.08 * math.sin(y * 0.7 + x // 5 * 2)) * (0.96 + rng.random() * 0.08)))
    for y in range(32):  # the smoke that has come out of an opening: thick over the lintel, thinner and wider going up
        up = (31 - y) / 31
        half = 13 + 11 * up ** 0.7
        for x in range(48):
            side = abs(x - 23.5 + 2.2 * math.sin(y * 0.34)) / half
            thick = (1 - up) ** 0.75 * max(0, 1 - side ** 2.8)
            if rng.random() < thick * 1.3:
                s.px(x, 48 + y, shade(hexc("#1B1816"), 0.8 + rng.random() * 0.5))
    for k, colour in enumerate(("#B9824C", "#4E7A5A")):  # two doors with their panels: one in the wood as it is, one painted
        for y in range(32):
            for x in range(16):
                panel = any(x0 <= x < x1 and y0 <= y < y1 for x0, y0, x1, y1 in ((3, 3, 13, 13), (3, 17, 13, 29)))
                edge = any((x in (x0, x1 - 1) and y0 <= y < y1) or (y in (y0, y1 - 1) and x0 <= x < x1) for x0, y0, x1, y1 in ((3, 3, 13, 13), (3, 17, 13, 29)))
                s.px(16 * k + x, 16 + y, shade(hexc(colour), (0.68 if edge else 1.08 if panel else 0.96) * (0.97 + 0.05 * math.sin(x * 1.9 + math.sin(y * 0.3) * 1.4)) * (0.97 + rng.random() * 0.06)))
        for x, y in ((14, 15), (14, 16)):
            s.px(16 * k + x, 16 + y, hexc("#D9C27A"))
    s.save(W)


AGAIN = R(W, 0, 80, 40, 96)
SIGN, BRICKS, SOOT, CHAR, SHEET, NEW = R(W, 0, 0, 48, 14), R(W, 48, 0, 64, 16), R(W, 0, 48, 48, 80), R(W, 32, 16, 48, 32), R(W, 48, 16, 64, 32), R(W, 32, 32, 48, 48)
ROPE, FOAM, MEETING, CRACK = R(N, 0, 0, 16, 16), R(N, 16, 0, 32, 16), R(N, 32, 0, 64, 24), R(N, 0, 16, 32, 64)
ORDER, LEATHER, CLOTH, RUST = R(N, 32, 24, 48, 46), R(N, 48, 24, 64, 40), R(N, 48, 40, 64, 56), R(N, 32, 46, 48, 62)
GLASS, PLASTER = R(N, 48, 56, 56, 64), R(N, 56, 56, 64, 64)
RED, ALU, DARK, BRASS = R(T, 0, 0, 16, 16), R(T, 16, 0, 32, 16), R(T, 32, 0, 48, 16), R(T, 48, 0, 64, 16)
LEAF = R(T, 16, 24, 32, 40)
ORANGE, WOOD, STRAP, YELLOW, WHITE = R(S, 0, 0, 16, 16), R(S, 48, 0, 64, 16), R(S, 48, 32, 64, 48), R(S, 0, 48, 16, 64), R(S, 32, 32, 48, 48)


def bucket():
    """A bucket of water and foam, the sponge on the ground, the long brush beside it."""
    p = Piece("secchio_lavaggio", N, T, ao=False)
    for k, (a, b) in enumerate((((4, 0, 4), (12, 8, 4.8)), ((4, 0, 11.2), (12, 8, 12)), ((4, 0, 4.8), (4.8, 8, 11.2)), ((11.2, 0, 4.8), (12, 8, 11.2)))):
        p.box("lato_%d" % k, a, b, RED, ALL)
    p.box("orlo_a", (3.7, 7.6, 3.7), (12.3, 8.4, 4.6), ALU, ALL), p.box("orlo_b", (3.7, 7.6, 11.4), (12.3, 8.4, 12.3), ALU, ALL)
    p.box("schiuma", (4.8, 6.4, 4.8), (11.2, 8.8, 11.2), FOAM, SIDES + " up"), p.box("schiuma_alta", (6, 8.8, 5.8), (9.6, 10, 9.2), FOAM, SIDES + " up"), p.box("schiuma_fuori", (11.4, 5.6, 6), (12.6, 8.2, 8.4), FOAM, ALL)
    p.box("spugna", (12.2, 0, 2.2), (15.4, 1.8, 4.8), BRASS, ALL, turn=("y", 24, (13.8, 0, 3.4)))
    p.box("manico", (1.6, 1, 13), (2.6, 23, 14), DARK, ALL, turn=("z", -8, (2, 1, 13.5))), p.box("spazzola", (0.2, 0, 11.8), (5, 1.6, 15), ALU, ALL), p.box("setole", (0.6, -0.02, 12.2), (4.6, 0.8, 14.6), FOAM, SIDES)
    p.write()


def tower():
    p = Piece("corda_torre", N, T, ao=False)
    p.box("corda", (7.3, 0, 13.6), (8.7, 16, 15), ROPE, SIDES), p.box("nodo", (6.9, 6.6, 13.2), (9.1, 8.8, 15.4), ROPE, ALL)
    p.write()
    p = Piece("manichino_appeso", N, S, ao=False)
    p.box("corda", (7.4, 24, 8.4), (8.6, 32, 9.6), ROPE, SIDES)
    for x in (4.6, 8.4):
        p.box("gamba_%d" % x, (x, 0.6, 7), (x + 3, 11, 10.4), ORANGE, ALL, turn=("x", -14, (8, 11, 9))), p.box("stivale_%d" % x, (x, 0, 9), (x + 3, 2.4, 13.6), R(S, 0, 16, 16, 32), ALL)
    p.box("busto", (4.2, 11, 6.8), (11.8, 21.6, 10.8), ORANGE, ALL), p.box("cintura", (4, 11.4, 6.6), (12, 13, 11), STRAP, ALL), p.box("bretella_a", (5, 13, 6.5), (6.4, 21.8, 11.1), STRAP, ALL), p.box("bretella_b", (9.6, 13, 6.5), (11, 21.8, 11.1), STRAP, ALL)
    for k, (x, a) in enumerate(((1.6, 16), (11.8, -16))):
        p.box("braccio_%d" % k, (x, 11.4, 7.4), (x + 2.6, 21, 10.2), ORANGE, ALL, turn=("z", a, (x + 1.3, 21, 8.8)))
    p.box("testa", (5.6, 21.8, 6.6), (10.4, 26.4, 11), WHITE, ALL), p.box("casco", (5.2, 24.6, 6), (10.8, 27.4, 11.6), YELLOW, ALL)
    p.write()
    p = Piece("imbraco_corda", N, S, ao=False)
    p.box("piede", (3, 0, 5), (13, 1, 11), WOOD, ALL), p.box("palo", (7.2, 1, 7.2), (8.8, 23, 8.8), WOOD, SIDES), p.box("braccio", (2, 20.4, 7.3), (14, 21.6, 8.7), WOOD, ALL)
    for k, x in enumerate((3.2, 11.2)):
        p.box("cinghia_%d" % k, (x, 7, 6.6), (x + 1.4, 20.6, 7.4), STRAP, ALL), p.box("cosciale_%d" % k, (x - 0.8, 6, 6.2), (x + 2.6, 7.4, 9.8), STRAP, ALL)
    p.box("fascia", (3, 9, 6.4), (13, 10.8, 9.6), STRAP, ALL), p.box("moschettone", (7, 8, 5.4), (9, 11, 6.4), R(S, 0, 16, 16, 32), ALL)
    p.box("casco", (5, 23, 5.2), (11, 26.4, 10.8), YELLOW, ALL), p.box("visiera", (5.4, 23, 4), (10.6, 23.8, 5.2), YELLOW, ALL)
    for k in range(3):
        p.box("matassa_%d" % k, (2 + k * 0.5, 1 + k * 1.3, 2.4 + k * 0.4), (8.4 - k * 0.5, 2.3 + k * 1.3, 8 - k * 0.4), ROPE, ALL)
    p.write()


def school():
    p = Piece("punto_raccolta", N, T, ao=False)
    p.box("piede", (5, 0, 5), (11, 0.8, 11), DARK, ALL), p.box("palo", (7.3, 0.8, 7.8), (8.7, 29, 9.2), ALU, SIDES + " up")
    p.box("cartello", (0.4, 17, 7), (15.6, 28.4, 7.8), ALU, "south east west up down north", {"north": MEETING, "south": MEETING})
    p.write()
    p = Piece("porta_antipanico", N, S, T, ao=False)  # two leaves on the yard: one shut, the other wide open, with its bar on the side of who comes out
    night = R(N, 36, 62.6, 44, 63.4)
    for name, a, b in (("stipite_a", (0, 0, 14), (2, 31, 16)), ("stipite_b", (30, 0, 14), (32, 31, 16)), ("architrave", (0, 29, 14), (32, 32, 16)), ("soglia", (2, 0, 13.6), (30, 0.4, 16))):
        p.box(name, a, b, DARK, ALL)
    p.box("buio", (16, 0.4, 15.8), (30, 29, 15.9), night, "north")
    p.box("anta_a", (2, 0.4, 14.9), (15.9, 29, 15.8), WHITE, ALL), p.box("vetro_a", (5.4, 17, 14.8), (12.5, 26, 14.9), GLASS, "north"), p.box("maniglia_a", (13.2, 11, 13.6), (14.4, 16, 14.9), ALU, ALL), p.box("zoccolo_a", (2.4, 0.4, 14.8), (15.5, 4, 14.9), ALU, "north")
    open_ = {"turn": ("y", -98, (30, 0, 15.4))}
    p.box("anta_b", (16.1, 0.4, 14.9), (30, 29, 15.8), WHITE, ALL, **open_), p.box("vetro_b", (19.5, 17, 14.8), (26.6, 26, 15.9), GLASS, "north south", **open_), p.box("zoccolo_b", (16.5, 0.4, 14.8), (29.6, 4, 15.9), ALU, "north south", **open_)
    p.box("maniglione_b", (17.4, 11.4, 16.4), (28.6, 13.4, 17.4), RED, ALL, **open_)
    for k, x in enumerate((17.2, 27.2)):
        p.box("attacco_%d" % k, (x, 11, 15.8), (x + 1.6, 13.8, 16.6), DARK, ALL, **open_)
    p.write()


def divers():
    p = Piece("boa_sub", N, S, ao=False)
    for name, (a, b, c) in {"x": (5, 2.4, 2.4), "y": (2.4, 5, 2.4), "z": (2.4, 2.4, 5), "c": (3.9, 3.9, 3.9)}.items():
        p.box("palla_" + name, (8 - a, 2 - b, 8 - c), (8 + a, 2 + b, 8 + c), ORANGE, ALL)
    p.box("asta", (7.6, 6, 7.6), (8.4, 17, 8.4), WHITE, SIDES), p.box("bandiera", (8.4, 11.4, 7.9), (15.4, 16.6, 8.1), R(S, 32, 0, 48, 16), "north south"), p.box("cima", (7.6, -14, 7.6), (8.4, -3, 8.4), ROPE, SIDES)
    p.write()
    p = Piece("pallone_sollevamento", N, S, ao=False)
    for k, (r, y0, y1) in enumerate(((3, 12, 15), (5.4, 15, 19), (6.6, 19, 26), (5.2, 26, 29), (2.8, 28.6, 30.6))):
        p.box("tela_%d" % k, (8 - r, y0, 8 - r), (8 + r, y1, 8 + r), YELLOW, ALL)
    for k, (x, z, a) in enumerate(((5.4, 8, 12), (10.2, 8, -12))):
        p.box("cinghia_%d" % k, (x, 0, z - 0.4), (x + 0.8, 16.8, z + 0.4), STRAP, SIDES, turn=("z", a, (x, 0, z)))
    p.write()
    p = Piece("cassa_fondale", N, S, ao=False)  # a tool box, half in the sand
    p.box("corpo", (2, -1.6, 4), (14, 5.4, 11), RUST, ALL, turn=("z", 9, (8, 0, 8))), p.box("coperchio", (2, 5.4, 4), (14, 7, 11), RUST, ALL, turn=("z", 9, (8, 0, 8))), p.box("maniglia", (6, 7, 7), (10, 8.6, 8), R(S, 0, 16, 16, 32), ALL, turn=("z", 9, (8, 0, 8)))
    p.box("chiave", (11, 0.4, 12), (15.6, 1.2, 13.2), R(S, 0, 16, 16, 32), ALL, turn=("y", 30, (12, 0, 12)))
    p.write()
    p = Piece("campana_fondale", N, S, ao=False)  # the bell of a boat
    for k, (r, y0, y1) in enumerate(((5.4, -1, 1.6), (4.4, 1.6, 4.6), (3.6, 4.6, 7.6), (2, 7.6, 9))):
        p.box("bronzo_%d" % k, (8 - r, y0, 8 - r), (8 + r, y1, 8 + r), YELLOW if k % 2 else RUST, ALL, turn=("x", 16, (8, 0, 8)))
    p.box("anello", (7, 9, 7.4), (9, 11, 8.6), RUST, ALL, turn=("x", 16, (8, 0, 8)))
    p.write()
    p = Piece("motorino_fondale", N, S, T, ao=False)  # somebody's moped: nobody has ever asked for it back
    dark = R(S, 0, 16, 16, 32)
    for k, x in enumerate((3.4, 12.6)):  # it lies on its side, as it was thrown in
        for n in range(4):
            p.box("ruota_%d%d" % (k, n), (x - 3.3, 0.1 + n * 0.01, 9.6 - 1.36), (x + 3.3, 1.7 + n * 0.01, 9.6 + 1.36), dark, ALL, turn=("y", 45 * n, (x, 1, 9.6)))
        p.box("mozzo_%d" % k, (x - 0.9, 1.7, 8.7), (x + 0.9, 2.3, 10.5), RUST, ALL)
    p.box("telaio", (4.4, 0.5, 7), (12, 1.9, 8.8), RUST, ALL), p.box("motore", (4.6, 0.3, 8.8), (8.4, 2.8, 11), RUST, ALL)
    p.box("sella", (3.4, 0.4, 4), (8.6, 2.8, 5.8), dark, ALL, turn=("y", -5, (6, 0, 5))), p.box("sottosella", (4.4, 0.6, 5.8), (7.6, 2.2, 7), RUST, ALL)
    p.box("scudo", (10.4, 0.2, 3.4), (11.4, 4.6, 8), RUST, ALL, turn=("y", -12, (11, 0, 6))), p.box("piantone", (11, 1.2, 1.8), (12.2, 2.4, 8), dark, ALL, turn=("y", -12, (11.6, 0, 6)))
    p.box("manubrio", (11.4, 0.3, 1.6), (12.4, 7.2, 2.6), dark, ALL), p.box("faro", (12.2, 1, 1.4), (13.8, 3, 3.4), GLASS, ALL)
    p.box("alga", (7, 1, 10.6), (8.2, 9, 11), LEAF, "north south", turn=("z", 12, (7.6, 1, 10.8))), p.box("alga_b", (8.6, 1, 9.4), (9.8, 7, 9.8), LEAF, "north south", turn=("z", -16, (9, 1, 9.6)))
    p.write()


def house():
    p = Piece("crepa_facciata", N, ao=False)
    p.box("crepa", (0, 0, 15.86), (32, 48, 15.9), CRACK, "north", {"north": CRACK})
    p.write()
    p = Piece("vetrino_spia", N, ao=False)
    p.box("gesso_a", (2.4, 6, 15.2), (5.4, 10, 15.9), PLASTER, ALL), p.box("gesso_b", (10.6, 6, 15.2), (13.6, 10, 15.9), PLASTER, ALL), p.box("vetro", (3.6, 7, 14.9), (12.4, 9, 15.2), GLASS, ALL)
    p.write()
    p = Piece("ordinanza_sgombero", N, T, ao=False)
    p.box("foglio", (3.4, 3, 15.8), (12.6, 15.6, 15.9), ORDER, "north", {"north": ORDER})
    for k, (x, y) in enumerate(((3, 14.6), (11.4, 14.6), (3, 2.6), (11.4, 2.6))):
        p.box("nastro_%d" % k, (x, y, 15.74), (x + 1.8, y + 1.2, 15.8), RED, "north")
    p.write()
    p = Piece("puntone_legno", N, S, ao=False)  # a raking shore: the beam from the ground to the wall, its plate, its wedges
    a = math.degrees(math.atan2(26, 42))
    for k in range(3):
        c = (k + 0.5) / 3
        y, z = 1.4 + 42 * c, -11.6 + 26 * c
        p.box("trave_%d" % k, (6.4, y - 8.4, z - 1.6), (9.6, y + 8.4, z + 1.6), WOOD, ALL, turn=("x", a, (8, y, z)))
    p.box("piastra", (5.6, 26, 14), (10.4, 46.4, 15.9), WOOD, ALL), p.box("dormiente", (4, 0, -15), (12, 1.6, -7), WOOD, ALL)
    for k, x in enumerate((5.6, 8.6)):
        p.box("cuneo_%d" % k, (x, 1.6, -14.4), (x + 1.8, 4, -11.4), YELLOW, ALL)
    p.box("sbadacchio", (7, 13, -4.6), (9, 15, 15.9), WOOD, ALL)
    p.write()
    p = Piece("valigie_sgombero", N, S, T, ao=False)
    p.box("valigia", (1, 0, 8.6), (11.6, 9, 12.4), LEATHER, ALL, turn=("y", 8, (6, 0, 10))), p.box("manico", (4.6, 9, 10), (8, 10.2, 11), R(S, 0, 16, 16, 32), ALL, turn=("y", 8, (6, 0, 10)))
    p.box("borsone", (3, 0, 2), (13.6, 5.6, 7.4), CLOTH, ALL, turn=("y", -12, (8, 0, 5))), p.box("tracolla", (6, 5.6, 4.2), (10.6, 6.8, 5), STRAP, ALL, turn=("y", -12, (8, 0, 5)))
    p.box("vaso", (12, 0, 9.6), (15.2, 3.6, 12.8), R(S, 16, 48, 32, 64), ALL)
    for k, (x, z, t) in enumerate(((13.2, 11, 14), (13.8, 10.6, -18), (13, 11.6, 34))):
        p.box("foglia_%d" % k, (x, 3.6, z), (x + 0.8, 11, z + 0.8), LEAF, ALL, turn=("z", t, (x, 3.6, z)))
    p.write()


def carpenter():
    p = Piece("insegna_falegname", W, ao=False)
    p.box("tavola", (0.4, 1, 14.4), (47.6, 14.6, 15.4), NEW, "up down east west north", {"north": SIGN})
    for k, x in enumerate((6, 40)):
        p.box("staffa_%d" % k, (x, 3, 15.4), (x + 2, 12, 16), CHAR, ALL)
    p.write()
    p = Piece("cartello_riapro", W, ao=False)
    for k, x in enumerate((5, 25.4)):
        p.box("paletto_%d" % k, (x, 0, 11), (x + 1.8, 17, 12.4), NEW, ALL)
    p.box("compensato", (0.6, 8, 10.2), (31.4, 20.6, 11), NEW, "up down east west south north", {"north": AGAIN}, turn=("z", -2, (16, 14, 10.6)))
    p.write()
    p = Piece("bancale_mattoni", W, ao=False)
    for k, z in enumerate((1, 6.8, 12.6)):
        p.box("travetto_%d" % k, (0.6, 0, z), (15.4, 1.8, z + 2.4), NEW, ALL)
    for k, x in enumerate((0.6, 4.6, 8.6, 12.6)):
        p.box("asse_%d" % k, (x, 1.8, 0.8), (x + 2.8, 2.6, 15.2), NEW, ALL)
    p.box("mattoni", (1.2, 2.6, 1.4), (14.8, 11, 14.6), BRICKS, ALL), p.box("mattoni_sopra", (1.2, 11, 5.6), (10.8, 13.8, 14.6), BRICKS, ALL), p.box("mattone_solo", (11.4, 11, 2), (14.2, 12.6, 7.6), BRICKS, ALL, turn=("y", 24, (12.8, 11, 4.8)))
    p.write()
    p = Piece("trave_caduta", W, ao=False)  # a rafter come down from the top of the wall to the floor
    a = math.degrees(math.atan2(-40, 42))
    for k in range(3):
        c = (k + 0.5) / 3
        x, y = 3 + 42 * c, 42 - 40 * c
        p.box("trave_%d" % k, (x - 9.9, y - 2.4, 6), (x + 9.9, y + 2.4, 11), CHAR, ALL, turn=("z", a, (x, y, 8.5)))
    p.box("moncone", (4, 0, 2), (17, 3.4, 5.6), CHAR, ALL, turn=("y", -22, (10, 0, 4))), p.box("tizzone", (20, 0, 11), (30, 2.6, 13.8), CHAR, ALL, turn=("y", 16, (25, 0, 12)))
    p.write()
    p = Piece("lamiere_cadute", W, ao=False)
    p.box("foglio_a", (1, 0.6, 2), (21, 1.4, 13), SHEET, ALL, turn=("z", 4, (11, 1, 8))), p.box("foglio_b", (9, 2.4, 1), (30, 3.2, 12), SHEET, ALL, turn=("z", -8, (20, 3, 8)))
    p.box("foglio_c", (13, 1, 6), (26, 1.8, 15.6), SHEET, ALL, turn=("y", 26, (20, 1, 10))), p.box("moncone", (3, 0, 11), (15, 2.6, 13.6), CHAR, ALL, turn=("y", 9, (9, 0, 12)))
    p.write()
    p = Piece("fuliggine", W, ao=False)
    p.box("fumo", (0, 0, 15.84), (48, 32, 15.88), SOOT, "north", {"north": SOOT})
    p.write()
    p = Piece("porte_finite", W, ao=False)  # three doors that wait for their houses
    for k, (x, z, kind, lean) in enumerate(((1, 12.6, 0, 7), (9.4, 10.8, 1, 8), (17.4, 9, 0, 9))):
        face = R(W, 16 * kind, 16, 16 * kind + 16, 48)
        p.box("porta_%d" % k, (x, 0.2, z), (x + 13, 30, z + 1.4), NEW, "up down east west north south", {"north": face, "south": face}, turn=("x", lean, (x, 0, z)))
    p.write()
    p = Piece("sega_banco", W, T, ao=False)  # the circular saw in its bench, with a board half cut
    for k, (x, z) in enumerate(((2, 3), (28, 3), (2, 12), (28, 12))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 2, 12, z + 2), DARK, SIDES)
    p.box("cassa", (8, 5, 4), (24, 12, 13), RED, ALL), p.box("piano", (1, 12, 2), (31, 13.2, 15), ALU, ALL), p.box("guida", (3, 13.2, 11.6), (29, 15, 12.6), DARK, ALL)
    for k in range(4):
        p.box("lama_%d" % k, (13.2, 11.2, 8.2 + k * 0.004), (18.8, 16.8 - 0, 8.5 + k * 0.004), ALU, "north south", turn=("z", 22.5 * k, (16, 14, 8.3)))
    p.box("tavola", (6, 13.2, 5.6), (30, 14.4, 11.4), NEW, ALL), p.box("cuffia", (13, 17.4, 7.4), (19, 18.6, 9.4), RED, ALL), p.box("braccio", (18.6, 13.2, 12.6), (19.8, 18.6, 13.6), DARK, ALL), p.box("braccio_b", (18.6, 17.4, 9.4), (19.8, 18.6, 12.6), DARK, ALL)
    p.box("segatura", (10, 0, 5), (22, 1.4, 13), NEW, SIDES + " up"), p.box("segatura_b", (12.4, 1.4, 6.6), (19, 2.6, 11), NEW, SIDES + " up"), p.box("interruttore", (4, 9, 2.6), (6.4, 11.6, 3.4), RED, ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", N)
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    textures()
    workshop()
    for what in (bucket, tower, school, divers, house, carpenter):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
