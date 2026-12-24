#!/usr/bin/env python3
"""
What the fire brigade puts down on the street (phase 26 [VF-1, VF-8, VF-9]): the ladder of two lengths, the red and white tape, the hose rolled out, the hydrant, the extinguisher, the cage for the cat, the
branch the wind has brought down; and the board before the station.

    python tools/gen_pompieri.py                    draws the textures and writes the drafts (.../block/pompieri)
    python tools/blockbench_mcp.py porta pompieri   takes them through the MCP: project, checks, exports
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
from gen_paese import BOLD, HAND, SIDES, board, middle
from gen_rifatti import shade, smooth, tondo

T, S = "pompieri", "soccorso_vvf"
draft.SIZES.update({T: 64, S: 64, "bacheca_pompieri": 64, "fango_vvf": 48})


def textures():
    rng = random.Random(2610)
    s = Sheet(64, 64, 9100)
    smooth(s, 0, 0, 16, 16, "#C22A22", 1.08, 0.82)
    smooth(s, 16, 0, 32, 16, "#C4C9CE", 1.08, 0.82)
    smooth(s, 32, 0, 48, 16, "#33363C", 1.12, 0.84)
    smooth(s, 48, 0, 64, 16, "#C9A53E", 1.12, 0.8)
    for y in range(8):  # the tape, and the cloth of the hose
        for x in range(32):
            s.px(x, 16 + y, hexc("#C8322A") if (x + y) // 4 % 2 else hexc("#F2F1EC"))
            s.px(32 + x, 16 + y, shade(hexc("#D8D2BE"), 0.8 if y in (0, 7) else 0.94 if x % 3 == 0 else 1.0) if y != 4 else hexc("#B33A30"))
    for y in range(16):  # bark, leaves, the wire of the cage
        for x in range(16):
            s.px(x, 24 + y, shade(hexc("#6A5440"), 0.8 + 0.3 * ((x * 5 + y // 3) % 4 == 0) + rng.random() * 0.16))
            on = rng.random() < 0.66
            s.px(16 + x, 24 + y, shade(hexc(("#5E7A3C", "#7C9A4E", "#4A6432")[int(rng.random() * 3)]), 0.9 + rng.random() * 0.2) if on else (0, 0, 0, 0))
            s.px(32 + x, 24 + y, hexc("#AEB4BA") if x % 3 == 0 or y % 4 == 0 else (0, 0, 0, 0))
    s.save(T)
    rescue(random.Random(2611))

    def sheet(d):
        d.rectangle((0, 0, 255, 159), fill="#B8261E")
        d.rectangle((8, 8, 247, 151), outline="#F4EFE2", width=4)
        middle(d, (0, 12, 256, 58), "VIGILI DEL FUOCO", BOLD, 26, "#F4EFE2")
        for k, (x, y, w, h, c) in enumerate(((20, 64, 70, 76, "#F6F2E4"), (98, 64, 62, 40, "#F2DB6A"), (98, 110, 62, 30, "#F6F2E4"), (168, 64, 68, 76, "#DCE6EA"))):
            d.rectangle((x, y, x + w, y + h), fill=c)
            for n in range(int(h // 12) - 1):
                d.line((x + 6, y + 12 + n * 10, x + w - 8 - (n * 13 + k * 7) % 22, y + 12 + n * 10), fill="#5A5F66", width=2)
        middle(d, (98, 66, 160, 84), "TURNI", BOLD, 14, "#33363C")
    board("bacheca_pompieri", sheet, 9101, 0.02, "#7A1A16")


def rescue(rng):
    """The sheet of what the rescues need: sixteen squares of sixteen."""
    s = Sheet(64, 64, 9200)
    smooth(s, 0, 0, 16, 16, "#E8752A", 1.08, 0.86)
    smooth(s, 48, 0, 64, 16, "#B98A55", 1.08, 0.88, spread=0.05)
    smooth(s, 0, 16, 16, 32, "#4A4E55", 1.12, 0.84)
    smooth(s, 32, 16, 48, 32, "#2F5C9A", 1.08, 0.9, spread=0.03)
    smooth(s, 48, 16, 64, 32, "#C8C2B4", 1.06, 0.86, spread=0.07)
    smooth(s, 32, 32, 48, 48, "#F2F2EC", 1.04, 0.92, spread=0.03)
    smooth(s, 0, 48, 16, 64, "#D9C24A", 1.08, 0.86)
    smooth(s, 16, 48, 32, 64, "#A6583C", 1.1, 0.84, spread=0.08)
    for y in range(16):
        for x in range(16):
            s.px(16 + x, y, hexc("#E9BE28") if ((x + y) // 4) % 2 else hexc("#26272B"))  # yellow and black
            s.px(32 + x, y, hexc("#C8322A") if ((x + y) // 4) % 2 else hexc("#F2F1EC"))
            s.px(16 + x, 16 + y, shade(hexc("#2B2C30"), 0.8 if y % 4 == 3 else 1.1))  # ribbed rubber
            edge = y % 8 == 7 or (x + (8 if y // 8 else 0)) % 16 in (0, 15)
            s.px(x, 32 + y, shade(hexc("#A99E88"), 0.66 if edge else 0.92 + rng.random() * 0.16))  # the stones of the well
            s.px(16 + x, 32 + y, shade(hexc("#2A2622"), 0.7 + rng.random() * 0.5))  # soot
            s.px(48 + x, 32 + y, shade(hexc("#E8752A"), 0.72 if x % 4 == 0 else 1.0 if y % 2 else 1.12))  # the weave of the straps
            s.px(32 + x, 48 + y, shade(hexc("#8A5A34"), 0.72 + 0.4 * ((x * 7 + y * 3) % 5 == 0) + rng.random() * 0.2))  # earth and roots
            bee = rng.random()
            s.px(48 + x, 48 + y, hexc("#C98F2E") if bee < 0.42 else hexc("#3A2A1A") if bee < 0.78 else hexc("#E8C062"))  # the swarm
    s.save(S)
    mud = Sheet(48, 48, 9201)
    for y in range(48):
        for x in range(48):
            a = math.atan2(y - 23.5, x - 23.5)
            far = math.hypot(x - 23.5, y - 23.5) / (20.5 + 2.2 * math.sin(3 * a + 0.6) + 1.4 * math.sin(7 * a))
            wet = 0.5 + 0.5 * math.sin(x * 0.42 + 2 * math.sin(y * 0.23)) * math.sin(y * 0.36)
            mud.px(x, y, (0, 0, 0, 0) if far > 1 else shade(hexc("#6B4E35"), (0.72 if far > 0.9 else 0.86) + 0.26 * (wet > 0.74) + rng.random() * 0.1))
    mud.save("fango_vvf")


RED, ALU, DARK, BRASS = R(T, 0, 0, 16, 16), R(T, 16, 0, 32, 16), R(T, 32, 0, 48, 16), R(T, 48, 0, 64, 16)


def deep(p, by=16):
    """A piece more than one cell deep: its second row of cells is towards who uses it, where z is less than nothing."""
    for e in p.elements:
        e["from"][2], e["to"][2] = round(e["from"][2] - by, 3), round(e["to"][2] - by, 3)
        if "rotation" in e:
            e["rotation"]["origin"][2] = round(e["rotation"]["origin"][2] - by, 3)
    p.write()


def ladder():
    p = Piece("scala_italiana", T, ao=False)
    for part, (x0, x1, low, high, z) in enumerate(((3, 12, 0, 26, 9.4), (4, 11, 20, 47, 10.4))):  # two lengths, the upper one narrower and behind
        for k, x in enumerate((x0, x1)):
            for n in range(low, high, 13):
                p.box("montante_%d%d%d" % (part, k, n), (x, n, z + n * 0.12), (x + 1, min(high, n + 13), z + 1 + n * 0.12), ALU, SIDES + " up")
        for n, y in enumerate(range(low + 2, high, 4)):
            p.box("piolo_%d%d" % (part, n), (x0 + 1, y, z + 0.3 + y * 0.12), (x1, y + 0.7, z + 1 + y * 0.12), ALU, ALL)
    for k, x in enumerate((2.6, 11.6)):
        p.box("piede_%d" % k, (x, 0, 8.8), (x + 1.8, 0.8, 11), DARK, ALL)
    p.write()


def tape():
    p = Piece("nastro_vvf", T, ao=False)
    for k, x in enumerate((1, 30)):
        p.box("base_%d" % k, (x - 0.8, 0, 6), (x + 1.8, 1, 10), DARK, SIDES + " up")
        p.box("paletto_%d" % k, (x, 1, 7.5), (x + 1, 15, 8.5), RED, SIDES + " up")
    p.box("nastro", (2, 10.4, 8), (30, 12.8, 8.02), R(T, 0, 16, 32, 24), "north south")
    p.write()


def hose():
    p = Piece("manichetta_stesa", T, ao=False)
    cloth = R(T, 32, 16, 64, 24)
    run = [(1, 3), (9, 4), (17, 8), (25, 8.5), (31, 13), (28, 20), (19, 22), (10, 21), (4, 25), (9, 30), (18, 29.5)]
    for k, ((ax, az), (bx, bz)) in enumerate(zip(run, run[1:])):
        long_, turn = math.dist((ax, az), (bx, bz)), math.degrees(math.atan2(-(bz - az), bx - ax))
        p.box("tratto_%d" % k, (ax, 0.05 + (k % 2) * 0.05, az - 1.1), (ax + long_ + 0.6, 0.9 + (k % 2) * 0.05, az + 1.1), cloth, ALL, turn=("y", turn, (ax, 0, az)))
    p.box("raccordo", (17.4, 0.1, 28.2), (20, 2.4, 30.8), BRASS, SIDES + " up")
    p.box("lancia", (19.6, 0.5, 28.8), (25, 1.9, 30.2), DARK, ALL)
    p.box("punta", (25, 0.3, 28.6), (26.6, 2.1, 30.4), RED, ALL)
    deep(p)


def hydrant():
    p = Piece("idrante_colonna", T)
    tondo(p, "piede", 8, 8, 4.4, 0, 1.4, DARK, (T, 32, 0))
    tondo(p, "colonna", 8, 8, 2.7, 1.4, 11, RED, (T, 0, 0))
    tondo(p, "collare", 8, 8, 3.4, 6.6, 8.6, RED, (T, 0, 0))
    tondo(p, "testa", 8, 8, 3.2, 11, 13, RED, (T, 0, 0))
    tondo(p, "cappello", 8, 8, 2.0, 13, 14.4, RED, (T, 0, 0))
    for k, (a, b) in enumerate((((3.2, 6.7, 7), (5.2, 8.5, 9)), ((10.8, 6.7, 7), (12.8, 8.5, 9)), ((6.9, 6.5, 3), (9.1, 8.7, 5)))):
        p.box("bocca_%d" % k, a, b, BRASS, ALL)
    p.box("quadro", (7.2, 14.4, 7.2), (8.8, 15.4, 8.8), BRASS, SIDES + " up")
    p.write()


def small():
    p = Piece("estintore", T)
    tondo(p, "bombola", 8, 8, 2.4, 0.4, 9, RED, (T, 0, 0))
    tondo(p, "spalla", 8, 8, 1.6, 9, 10, RED, (T, 0, 0))
    p.box("etichetta", (6.4, 4, 5.52), (9.6, 7, 5.56), R(T, 0, 16, 8, 24), "north")
    p.box("valvola", (7, 10, 7), (9, 11.4, 9), BRASS, SIDES + " up")
    p.box("leva", (6.6, 11.4, 5.4), (9.4, 12.2, 9), DARK, ALL, turn=("x", 12, (8, 11, 9)))
    p.box("tubo", (9.6, 3.4, 7.4), (10.4, 10.6, 8.2), DARK, ALL)
    p.box("cono", (9.3, 1.8, 7.1), (10.7, 3.6, 8.5), DARK, ALL)
    p.write()

    p = Piece("gabbietta_gatto", T, ao=False)
    wire = R(T, 32, 24, 48, 40)
    p.box("fondo", (3, 0, 1.4), (13, 1.2, 14.6), DARK, ALL)
    for side, a, b in (("north", (3.2, 1.2, 1.6), (12.8, 9, 1.62)), ("south", (3.2, 1.2, 14.4), (12.8, 9, 14.42)), ("west", (3.2, 1.2, 1.6), (3.22, 9, 14.4)), ("east", (12.78, 1.2, 1.6), (12.8, 9, 14.4))):
        p.box("rete_" + side, a, b, wire, "north south" if side in ("north", "south") else "east west")
    p.box("tetto", (3, 9, 1.4), (13, 9.6, 14.6), RED, ALL)
    p.box("maniglia", (5.4, 10.6, 7.4), (10.6, 11.4, 8.6), DARK, ALL)
    for k, x in enumerate((5.4, 9.8)):
        p.box("attacco_%d" % k, (x, 9.6, 7.6), (x + 0.8, 10.8, 8.4), DARK, SIDES)
    p.box("coperta", (3.6, 1.2, 2), (12.4, 2.2, 14), R(T, 32, 16, 64, 24), "up")
    p.write()


def branch():
    p = Piece("ramo_caduto", T, ao=False)
    bark, leaves = R(T, 0, 24, 16, 40), R(T, 16, 24, 32, 40)
    p.box("tronco", (1, 0.4, 13), (30, 4.4, 17), bark, ALL, turn=("y", 9, (16, 2, 15)))
    p.box("ramo_a", (12, 2, 6), (15, 4.6, 15), bark, ALL, turn=("y", 24, (13, 3, 14)))
    p.box("ramo_b", (20, 2, 15), (22.6, 4.4, 27), bark, ALL, turn=("y", 26, (21, 3, 16)))
    for k, (x, z, w, h, a) in enumerate(((10, 6, 12, 10, 20), (15, 3, 11, 9, -35), (23, 25, 13, 11, 40), (28, 21, 12, 10, -20), (28, 13, 13, 11, 70), (24, 9, 11, 8, 5))):
        for m, turn in enumerate((a, a + 60, a + 120)):
            p.box("fronda_%d%d" % (k, m), (x - w / 2, 0, z), (x + w / 2, h, z + 0.02), leaves, "north south", turn=("y", turn, (x, 0, z)))
    deep(p)


def perch():
    """The branch the cat has gone up to: it comes out of the trunk behind it."""
    p = Piece("ramo_gatto", T, ao=False)
    bark, leaves = R(T, 0, 24, 16, 40), R(T, 16, 24, 32, 40)
    p.box("ramo", (6.4, 1.6, 1.5), (9.6, 4.6, 16), bark, ALL, turn=("x", 8, (8, 3, 16)))
    p.box("rametto", (9, 2.4, 6), (14.6, 4, 7.6), bark, ALL, turn=("y", 24, (9, 3, 7)))
    for k, (x, z, a) in enumerate(((14, 5, 20), (8, 1.6, -30))):
        for m, turn in enumerate((a, a + 60, a + 120)):
            p.box("fronda_%d%d" % (k, m), (x - 3.6, 0.4, z), (x + 3.6, 6.4, z + 0.02), leaves, "north south", turn=("y", turn, (x, 0, z)))
    p.write()


ORANGE, HAZARD, STRIPE, WOOD = R(S, 0, 0, 16, 16), R(S, 16, 0, 32, 16), R(S, 32, 0, 48, 16), R(S, 48, 0, 64, 16)
STEEL, RUBBER, TARP, PLASTER = R(S, 0, 16, 16, 32), R(S, 16, 16, 32, 32), R(S, 32, 16, 48, 32), R(S, 48, 16, 64, 32)
STONES, SOOT, FOAM, STRAP = R(S, 0, 32, 16, 48), R(S, 16, 32, 32, 48), R(S, 32, 32, 48, 48), R(S, 48, 32, 64, 48)
YELLOW, BRICK, EARTH, BEES = R(S, 0, 48, 16, 64), R(S, 16, 48, 32, 64), R(S, 32, 48, 48, 64), R(S, 48, 48, 64, 64)


def wedges():
    """The steps of wood that go under a car, and the wedges."""
    p = Piece("cunei_legno", S)
    for k, (x, high) in enumerate(((1, 4), (9.4, 3))):
        for n in range(high):
            p.box("gradino_%d%d" % (k, n), (x, n * 2, 2 + n * 3), (x + 5.4, n * 2 + 2, 14), WOOD, ALL, {"north": R(S, 48, 2, 64, 6)})
    p.box("cuneo_a", (8.6, 0, 1), (13.6, 1.6, 3.4), WOOD, ALL, turn=("y", 24, (11, 0, 2)))
    p.box("cuneo_b", (9.8, 6, 8), (14.4, 7.6, 10.6), WOOD, ALL, turn=("y", -14, (12, 6, 9)))
    p.write()


def shears():
    """The power unit with its hoses, the shears and the spreader, on their sheet."""
    p = Piece("cesoia_idraulica", S, T)
    p.box("telo", (0.6, 0, 1), (31.4, 0.3, 15.4), TARP, SIDES + " up")
    p.box("telaio", (1.8, 0.3, 4), (11, 1.4, 14), STEEL, ALL)
    p.box("motore", (2.6, 1.4, 5), (10.2, 7, 13), RED, ALL, {"north": R(S, 0, 16, 16, 24)})
    p.box("serbatoio", (3.4, 7, 6), (7, 9, 12), DARK, ALL)
    for k, x in enumerate((1.8, 10)):
        for m, z in enumerate((4, 13)):
            p.box("montante_%d%d" % (k, m), (x, 1.4, z), (x + 1, 10, z + 1), STEEL, SIDES)
        p.box("traversa_%d" % k, (x, 10, 4), (x + 1, 11, 14), STEEL, ALL)
    for k, (x, z, turn) in enumerate(((12, 11, 20), (15.6, 13.2, -34), (12.4, 6.4, -16))):
        p.box("tubo_%d" % k, (x, 0.3, z), (x + 6, 1.3, z + 1), ORANGE, ALL, turn=("y", turn, (x, 0, z)))
    for name, z, blade, body in (("cesoia", 4.4, STEEL, RED), ("divaricatore", 10.4, ALU, YELLOW)):
        p.box(name + "_corpo", (17, 0.4, z - 1.4), (24, 3.2, z + 1.4), body, ALL)
        p.box(name + "_impugnatura", (18, 3.2, z - 0.6), (23, 5.4, z + 0.6), DARK, ALL)
        p.box(name + "_testa", (24, 0.5, z - 1.7), (26, 3.0, z + 1.7), STEEL, ALL)
        for k, turn in enumerate((14, -14)):
            p.box("%s_lama_%d" % (name, k), (25.6, 1.0, z - 0.7), (31, 2.4, z + 0.7), blade, ALL, turn=("y", turn * (1.3 if name == "divaricatore" else 1), (25.8, 1.6, z)))
    p.write()


def stretcher():
    p = Piece("barella_vvf", S, T)
    p.box("tavola", (1.4, 1.4, 3), (30.6, 2.4, 13), ORANGE, ALL)
    for k, z in enumerate((2.4, 12.6)):
        p.box("bordo_%d" % k, (1.4, 1.6, z), (30.6, 3, z + 1), RED, ALL)
        for n, x in enumerate((3, 14.8, 27)):
            p.box("presa_%d%d" % (k, n), (x, 1.2, z - 0.4 + 0.6 * k), (x + 3, 2.6, z + 0.8 + 0.6 * k), DARK, ALL)
    for k, x in enumerate((8, 15.6, 23)):
        p.box("cinghia_%d" % k, (x, 2.4, 3), (x + 1.4, 2.7, 13), RUBBER, "up north south")
        p.box("fibbia_%d" % k, (x - 0.3, 2.6, 7.2), (x + 1.7, 3.1, 8.8), BRASS, ALL)
    p.box("fermacapo_a", (25.4, 2.4, 3.8), (29.4, 5.6, 5.6), YELLOW, ALL)
    p.box("fermacapo_b", (25.4, 2.4, 10.4), (29.4, 5.6, 12.2), YELLOW, ALL)
    p.box("coperta", (2.2, 2.4, 3.6), (7.4, 5, 12.4), TARP, ALL)
    p.write()


def meters():
    p = Piece("rilevatore_gas", S, T)
    p.box("valigia", (2, 0, 6), (14, 3, 14), DARK, ALL)
    p.box("coperchio", (2, 2.8, 13), (14, 10.4, 14), DARK, ALL, turn=("x", 14, (8, 3, 14)))
    p.box("spugna", (2.8, 3, 6.8), (13.2, 3.3, 13), SOOT, "up")
    p.box("strumento", (4, 3, 8), (9, 9.4, 10.6), YELLOW, ALL, {"north": R(S, 0, 50, 16, 62)})
    p.box("schermo", (4.7, 6.4, 7.9), (8.3, 8.8, 8), R(S, 32, 32, 40, 36), "north")
    p.box("tasti", (4.9, 4, 7.9), (8.1, 5.4, 8), R(T, 32, 0, 48, 16), "north")
    p.box("sonda", (10, 3.2, 7.2), (11, 4, 13), BRASS, ALL)
    p.box("filo", (9, 4, 9), (10.4, 4.8, 9.8), DARK, ALL)
    p.write()

    p = Piece("contatore_gas", S, T)
    p.box("tubo_a", (3, 0, 11.6), (4.4, 7, 13), YELLOW, SIDES)
    p.box("tubo_b", (11.6, 0, 11.6), (13, 7, 13), YELLOW, SIDES)
    p.box("cassa", (2, 7, 10), (14, 16, 15.6), ALU, ALL)
    p.box("cassa_bordo", (1.6, 6.6, 9.6), (14.4, 8, 15.8), STEEL, ALL)
    p.box("numeri", (4.4, 11.6, 9.9), (11.6, 13.8, 10), R(T, 32, 0, 48, 8), "north")
    p.box("etichetta", (5, 9, 9.9), (11, 10.8, 10), R(S, 0, 48, 16, 56), "north")
    p.box("valvola", (2.6, 3.4, 11.2), (4.8, 5, 13.4), BRASS, ALL)
    p.box("leva", (1.2, 5, 11.8), (6.6, 5.7, 12.8), RED, ALL, turn=("y", 18, (3.7, 5, 12.3)))
    p.write()


def toolbox():
    p = Piece("valigetta_vvf", S, T)
    p.box("cassetta", (1.6, 0, 4), (14.4, 4.4, 11), RED, SIDES + " down")
    p.box("dentro", (2.2, 1.6, 4.6), (13.8, 1.7, 10.4), SOOT, "up")
    p.box("coperchio", (1.6, 4.2, 10.6), (14.4, 10.6, 11.4), RED, ALL, {"north": R(T, 32, 0, 48, 16)}, turn=("x", 16, (8, 4.2, 11)))
    p.box("maniglia", (5, 10.4, 12.2), (11, 11.2, 13.2), DARK, ALL, turn=("x", 16, (8, 4.2, 11)))
    p.box("chiave", (3, 3.4, 6), (12, 4.2, 7.2), ALU, ALL, turn=("y", 8, (8, 3, 6)))
    p.box("martello_manico", (3.4, 4.2, 8.6), (11, 5, 9.4), WOOD, ALL, turn=("y", -10, (8, 4, 9)))
    p.box("martello_testa", (10.4, 3.9, 7.4), (12, 5.4, 10.6), STEEL, ALL, turn=("y", -10, (8, 4, 9)))
    p.box("cacciavite", (0.6, 0, 1.4), (6, 0.8, 2.2), ALU, ALL, turn=("y", -20, (3, 0, 2)))
    p.box("cacciavite_manico", (6, 0, 1.1), (9.4, 1.4, 2.5), YELLOW, ALL, turn=("y", -20, (3, 0, 2)))
    p.write()


def rubble():
    """A piece of cornice that has come down: plaster, bricks, dust."""
    p = Piece("calcinacci", S)
    rng = random.Random(77)
    p.box("cornice_a", (6, 1, 12), (21, 5, 18), PLASTER, ALL, turn=("y", 16, (13, 2, 15)))
    p.box("cornice_b", (6.6, 5, 13.2), (20.6, 7.2, 18.4), PLASTER, ALL, turn=("y", 16, (13, 2, 15)))
    p.box("cornice_c", (7.4, 7.2, 14.6), (20, 8.4, 18.8), PLASTER, ALL, turn=("y", 16, (13, 2, 15)))
    for k in range(17):
        x, z, w = 3 + rng.random() * 23, 4 + rng.random() * 23, 2.4 + rng.random() * 3.6
        brick = rng.random() < 0.5
        p.box("pezzo_%d" % k, (x, 0, z), (x + w * (1.6 if brick else 1), 1.4 + rng.random() * 2.2, z + w * 0.9), BRICK if brick else PLASTER, ALL, turn=("y", rng.randrange(-44, 45), (x + w / 2, 0, z + w / 2)))
    p.box("polvere", (2, 0.1, 3), (30, 0.12, 29), R(S, 48, 16, 64, 32), "up")
    deep(p)


def props():
    """Two timbers that hold a wall, on their plank."""
    p = Piece("puntelli_vvf", S)
    p.box("tavola_terra", (0.6, 0, 1), (15.4, 1.2, 4), WOOD, ALL)
    p.box("tavola_muro", (0.6, 20, 14.6), (15.4, 40, 15.8), WOOD, ALL)
    for k, x in enumerate((2.4, 11.4)):
        lean = math.degrees(math.atan2(12.6, 36))
        p.box("puntello_%d_a" % k, (x, 1.2, 1.4), (x + 2.2, 20, 3.6), WOOD, SIDES, turn=("x", lean, (x, 1.2, 2.5)))
        c, s_ = math.cos(math.radians(lean)), math.sin(math.radians(lean))
        y, z = 1.2 + 18.8 * c, 2.5 + 18.8 * s_
        p.box("puntello_%d_b" % k, (x, y, z - 1.1), (x + 2.2, y + 18, z + 1.1), WOOD, SIDES, turn=("x", lean, (x, y, z)))
        p.box("cuneo_%d" % k, (x - 0.4, 1.2, 3), (x + 2.6, 2.6, 6), WOOD, ALL)
    p.box("traversa", (1, 16, 7.4), (15, 18, 8.4), WOOD, ALL)
    p.write()


def burnt():
    """The waste container after the fire: soot, the lid that has melted, the foam."""
    p = Piece("cassonetto_bruciato", S)
    p.box("vasca", (2, 2, 2), (30, 15, 14), SOOT, ALL)
    p.box("bordo", (1.4, 15, 1.4), (30.6, 16.4, 14.6), STEEL, SIDES + " up")
    p.box("rifiuti", (3, 14, 3), (29, 16.9, 13), SOOT, SIDES + " up")
    p.box("coperchio_a", (2, 16.4, 12), (15.6, 24, 13.4), STEEL, ALL, turn=("x", 24, (8, 16.4, 13)))
    p.box("coperchio_b", (16.4, 15.6, 3), (30, 17, 14), STEEL, ALL, turn=("z", -7, (16.4, 16, 8)))
    for k, x in enumerate((3.4, 26)):
        for m, z in enumerate((2.6, 11.4)):
            p.box("ruota_%d%d" % (k, m), (x, 0, z), (x + 2.6, 2.6, z + 2), RUBBER, ALL)
    for k, (x, y, z, w, h, d) in enumerate(((6, 16.6, 4, 7, 1.6, 6), (12, 15.4, 0.8, 6, 2.4, 2), (20, 8, 0.9, 5, 7, 1.2), (3, 0, 0, 9, 1, 3), (16, 0, -0.6, 12, 1.2, 3.4))):
        p.box("schiuma_%d" % k, (x, y, z), (x + w, y + h, z + d), FOAM, ALL)
    p.write()


def tree():
    """A whole tree across the road: the roots with their earth, the trunk, the crown."""
    p = Piece("albero_caduto", T, S, ao=False)
    bark, leaves = R(T, 0, 24, 16, 40), R(T, 16, 24, 32, 40)
    p.box("zolla", (1, 0, 6), (5, 19, 27), EARTH, ALL)
    for k, (y, z, turn) in enumerate(((3, 4, 20), (15, 8, -24), (17, 22, 30), (8, 26, -14), (1, 14, 8))):
        p.box("radice_%d" % k, (-1.4, y, z), (5, y + 1.6, z + 1.6), bark, ALL, turn=("y", turn, (3, y, z)))
    for n in range(4):
        lift = 0.6 * n
        p.box("tronco_%d" % n, (5 + n * 12, 3.2 + lift, 12 + 0.4 * n), (17 + n * 12, 10.6 - 0.3 * n + lift, 19.6 - 0.4 * n), bark, ALL)
    for k, (x, z, long_, turn) in enumerate(((38, 14, 20, 34), (42, 17, 20, -38), (46, 15, 17, 6))):
        p.box("ramo_%d" % k, (x, 6, z), (x + long_, 8.6, z + 2.6), bark, ALL, turn=("y", turn, (x, 7, z)))
    for k, (x, z, w, h, a) in enumerate(((44, 6, 15, 14, 12), (52, 4, 14, 13, 50), (50, 15, 16, 17, -20), (58, 11, 14, 14, 34), (44, 26, 15, 13, -40), (53, 24, 15, 15, 66), (59, 20, 12, 12, 8))):
        for m, turn in enumerate((a, a + 60, a + 120)):
            p.box("fronda_%d%d" % (k, m), (x - w / 2, 0, z), (x + w / 2, h, z + 0.02), leaves, "north south", turn=("y", turn, (x, 0, z)))
    deep(p)


def slings():
    p = Piece("brache_gru", S, T)
    for k, (x, z, long_, turn) in enumerate(((2, 4, 11, 12), (3, 8, 11, -8), (2.6, 12, 10, 20))):
        p.box("braca_%d" % k, (x, 0.05 + 0.3 * k, z), (x + long_, 0.8 + 0.3 * k, z + 1.8), STRAP, ALL, turn=("y", turn, (x, 0, z)))
    p.box("anello", (12.4, 0.2, 5), (15.4, 1.4, 9), ALU, ALL)
    p.box("anello_vuoto", (13.2, 1.41, 6), (14.6, 1.42, 8), SOOT, "up")
    p.box("grillo", (0.8, 0.2, 9.4), (3.4, 1.8, 12), STEEL, ALL)
    p.write()


def ring(p, cx, cz, r, wide, y0, y1, paint, top):
    """A round wall: eight straight pieces."""
    half = r * math.tan(math.radians(22.5)) + 0.4
    for k in range(4):
        for m, side in enumerate((1, -1)):
            turn = 45 * (k % 2)
            a, b = ((cx - half, y0, cz + (r - wide if side > 0 else -r)), (cx + half, y1 - 0.02 * (k % 2), cz + (r if side > 0 else wide - r))) if k < 2 else ((cx + (r - wide if side > 0 else -r), y0, cz - half), (cx + (r if side > 0 else wide - r), y1 - 0.02 * (k % 2), cz + half))
            p.box("pozzo_%d%d" % (k, m), a, b, paint, SIDES + " up", {"up": top}, turn=("y", turn, (cx, y0, cz)) if turn else None)


def well(tripod):
    """The old well nobody had closed; with the tripod of the crew over it, and the rope that goes down."""
    p = Piece("pozzo_treppiede" if tripod else "pozzo_scoperto", S, T, ao=False)
    ring(p, 16, 16, 12, 3, 0, 9, STONES, PLASTER)
    p.box("buio", (8, 3.4, 8), (24, 3.5, 24), SOOT, "up")
    p.box("buio_b", (8.4, 3.38, 8.4), (23.6, 3.48, 23.6), SOOT, "up", turn=("y", 45, (16, 3, 16)))
    p.box("tavola_rotta", (1, 9, 20), (15, 10.2, 23.4), WOOD, ALL, turn=("y", 18, (8, 9, 22)))
    p.box("tavola_terra", (22, 0, 1.4), (31, 1.2, 4.6), WOOD, ALL, turn=("y", -20, (26, 0, 3)))
    if tripod:
        top = 44
        for k, (x, z) in enumerate(((2.6, 3.4), (29.4, 3.4), (16, 30.4))):
            for n in range(20):
                t = n / 20
                px, pz = x + (16 - x) * t, z + (16 - z) * t
                p.box("gamba_%d_%d" % (k, n), (px - 0.6, top * t, pz - 0.6), (px + 0.6, top * (n + 1.25) / 20, pz + 0.6), ALU, ALL)
            p.box("piede_%d" % k, (x - 1.4, 0, z - 1.4), (x + 1.4, 0.7, z + 1.4), DARK, ALL)
        p.box("testa", (13.6, top - 1, 13.6), (18.4, top + 1.6, 18.4), RED, ALL)
        p.box("puleggia", (15.4, top - 4.4, 13.8), (16.6, top - 1, 18.2), YELLOW, ALL)
        for n in range(3):
            p.box("fune_%d" % n, (15.8, 4 + 12 * n, 15.8), (16.2, min(top - 4, 16 + 12 * n), 16.2), ORANGE, SIDES)
        p.box("argano", (3.8, 12, 5), (8.4, 17, 9), RED, ALL)
    deep(p)


def mud():
    p = Piece("fango_vvf", "fango_vvf", ao=False)
    for k in range(9):  # a square for each cell
        x, z = 16 * (k % 3), 16 * (k // 3)
        p.box("fango_%d" % k, (x, 0.35, z), (x + 16, 0.36, z + 16), R("fango_vvf", x, z, x + 16, z + 16), "up")
    deep(p, 32)


def bees():
    p = Piece("arnia", S, T)
    p.box("piedi", (2.6, 0, 3), (13.4, 1.6, 13), STEEL, ALL)
    p.box("cassa", (1.6, 1.6, 2), (14.4, 10, 14), WOOD, ALL)
    p.box("melario", (1.8, 10, 2.2), (14.2, 14, 13.8), YELLOW, ALL)
    p.box("tetto", (1, 14, 1.4), (15, 15.6, 14.6), ALU, ALL)
    p.box("porticina", (4.4, 2.4, 1.9), (11.6, 3.6, 2), SOOT, "north")
    p.box("predellino", (4, 1.6, 0.4), (12, 2.2, 2), WOOD, ALL)
    for k, (x, y, z) in enumerate(((5, 4, 1.6), (9.6, 5.4, 1.5), (7, 2.3, 0.9), (11.4, 2.3, 1.2))):
        p.box("ape_%d" % k, (x, y, z), (x + 0.9, y + 0.7, z + 0.7), BEES, ALL)
    p.write()

    p = Piece("sciame", T, S, ao=False)
    bark, leaves = R(T, 0, 24, 16, 40), R(T, 16, 24, 32, 40)
    p.box("ramo", (6.6, 11.6, 1.5), (9.4, 14.4, 16), bark, ALL, turn=("x", 8, (8, 13, 16)))
    tondo(p, "grappolo_a", 8, 6, 3.6, 7, 12, BEES, (S, 48, 48), (S, 48, 48))
    tondo(p, "grappolo_b", 8, 6, 2.8, 3.4, 7.2, BEES, None, (S, 48, 48))
    tondo(p, "grappolo_c", 8, 6, 1.7, 0.8, 3.6, BEES, None, (S, 48, 48))
    for m, turn in enumerate((20, 80, 140)):
        p.box("fronda_%d" % m, (10, 9, 3), (16, 15, 3.02), leaves, "north south", turn=("y", turn, (13, 9, 3)))
    p.write()


def net():
    """The net of a garden, with a hole in it lower down."""
    p = Piece("rete_orto", T, S, ao=False)
    wire = R(T, 32, 24, 48, 40)
    for k, x in enumerate((0.6, 30)):
        p.box("palo_%d" % k, (x, 0, 7.4), (x + 1.4, 15, 8.8), WOOD, SIDES + " up")
    for n in range(2):
        p.box("rete_%d" % n, (2 + n * 14, 0.6, 8), (16 + n * 14, 14, 8.02), wire, "north south")
    for k, (x, z, turn) in enumerate(((12, 5.4, 14), (16, 6.6, -10), (19, 5, 24))):
        p.box("grumo_%d" % k, (x, 0, z), (x + 5, 1.4, z + 0.8), wire, ALL, turn=("y", turn, (x, 0, z)))
    p.box("filo", (1.4, 14, 7.9), (30.6, 14.5, 8.2), STEEL, ALL)
    p.write()


def basket():
    p = Piece("cesta_animali", T, S)
    p.box("cesta", (2.6, 0, 3), (13.4, 7, 13), WOOD, ALL)
    p.box("griglia", (3.4, 1.4, 2.9), (12.6, 5.8, 3), R(T, 32, 24, 48, 40), "north")
    p.box("coperchio", (2.2, 7, 2.6), (13.8, 8.4, 13.4), RED, ALL)
    p.box("maniglia", (5.6, 9.8, 7.4), (10.4, 10.6, 8.6), DARK, ALL)
    for k, x in enumerate((5.6, 9.6)):
        p.box("attacco_%d" % k, (x, 8.4, 7.6), (x + 0.8, 10, 8.4), DARK, SIDES)
    p.write()


def floodlight():
    p = Piece("faro_treppiede", T, S, ao=False)
    for k, (x, z) in enumerate(((2, 3), (14, 3), (8, 14.4))):
        for n in range(9):
            t = n / 9
            px, pz = x + (8 - x) * t, z + (8 - z) * t
            p.box("gamba_%d_%d" % (k, n), (px - 0.5, 16 * t, pz - 0.5), (px + 0.5, 16 * (n + 1.3) / 9, pz + 0.5), YELLOW, ALL)
    p.box("palo_a", (7.4, 14, 7.4), (8.6, 24, 8.6), ALU, SIDES)
    p.box("traversa", (0.6, 24, 7.3), (15.4, 25.4, 8.7), DARK, ALL)
    for k, x in enumerate((0.8, 8.8)):
        p.box("faro_%d" % k, (x, 25.4, 6.4), (x + 6.4, 30.4, 9.2), DARK, ALL)
        p.box("vetro_%d" % k, (x + 0.6, 26, 6.36), (x + 5.8, 29.8, 6.38), R(S, 32, 32, 48, 48), "north")
    p.write()


def bottles():
    """Two bottles of air on their harness, laid on a sheet with the masks beside them (phase 26 [VF-21])."""
    p = Piece("autorespiratori_vvf", S, T)
    steel, rubber, strap = R(S, 0, 48, 16, 64), R(S, 16, 16, 32, 32), R(S, 48, 32, 64, 48)
    p.box("telo", (0.5, 0, 0.8), (31.5, 0.5, 15.2), R(S, 0, 0, 16, 16), ALL)
    for k, x in enumerate((2.6, 18)):
        p.box("schienale_%d" % k, (x, 0.5, 2), (x + 7, 1.5, 13), DARK, SIDES + " up")
        for n, turn in enumerate((0, 45)):  # the round of the bottle
            p.box("bombola_%d%d" % (k, n), (x + 1.6, 2.0, 2.6 + n * 0.02), (x + 5.4, 5.8, 11.8 - n * 0.02), steel, ALL, turn=("z", turn, (x + 3.5, 3.9, 7)) if turn else None)
        p.box("collo_%d" % k, (x + 2.7, 3.1, 11.8), (x + 4.3, 4.7, 13.6), BRASS, ALL)
        for n, dx in enumerate((0, 6.1)):
            p.box("spallaccio_%d%d" % (k, n), (x + dx, 1.5, 3), (x + dx + 0.9, 2.3, 12), strap, ALL)
        p.box("cinghia_%d" % k, (x + 0.7, 6.0, 6.4), (x + 6.3, 6.7, 7.6), DARK, ALL)
        p.box("maschera_%d" % k, (x + 7.6, 0.5, 4.4), (x + 11.6, 3.8, 8.2), rubber, ALL)
        p.box("vetro_%d" % k, (x + 8.1, 1.3, 4.1), (x + 11.1, 3.4, 4.4), R(S, 32, 16, 48, 32), ALL)
        p.box("filtro_%d" % k, (x + 9, 0.6, 3.2), (x + 10.2, 1.8, 4.2), RED, ALL)
        p.box("tubo_%d" % k, (x + 5.6, 0.6, 10), (x + 11, 1.4, 10.8), DARK, ALL, turn=("y", 24, (x + 8, 1, 10.4)))
    p.write()


def fan():
    """The fan that takes the smoke out of a house: the round cage on its frame, the motor behind, the wheels."""
    p = Piece("ventilatore_vvf", S, T, ao=False)
    rubber = R(S, 16, 16, 32, 32)
    for k, x in enumerate((1.4, 13.4)):
        p.box("telaio_%d" % k, (x, 0.8, 5), (x + 1.2, 14.6, 6.2), DARK, ALL)
        p.box("ruota_%d" % k, (x - 0.4, 0, 9.2), (x + 1.6, 3.4, 12.6), rubber, ALL)
        p.box("ruota_g%d" % k, (x - 0.38, 0, 9.2), (x + 1.58, 3.4, 12.6), rubber, ALL, turn=("x", 45, (x, 1.7, 10.9)))
        p.box("piede_%d" % k, (x, 0, 3), (x + 1.2, 0.9, 10), DARK, ALL)
    p.box("traversa", (1.4, 14, 5), (14.6, 15.2, 6.2), RED, ALL)
    for n in range(8):  # the ring, eight pieces round: each lies across its own ray
        turn, up = divmod(45 * n, 90)[1], n % 4 == 0
        cx, cy = 8 + 5.6 * math.cos(math.radians(45 * n)), 7.7 + 5.6 * math.sin(math.radians(45 * n))
        w, h = (0.7, 2.4) if up or turn else (2.4, 0.7)
        p.box("anello_%d" % n, (cx - w, cy - h, 4), (cx + w, cy + h, 8), RED, ALL, turn=("z", 45 if n % 4 == 1 else -45, (cx, cy, 6)) if turn else None)
    for n in range(3):
        p.box("pala_%d" % n, (7.1, 3, 5.4), (8.9, 12.4, 5.9 + n * 0.1), ALU, ALL, turn=("z", 60 * n, (8, 7.7, 6)) if n else None)
    p.box("mozzo", (6.8, 6.5, 4.9), (9.2, 8.9, 6.8), DARK, ALL)
    for n, y in enumerate((3.4, 5.4, 7.5, 9.6, 11.6)):
        p.box("griglia_%d" % n, (3.2, y, 3.7), (12.8, y + 0.4, 4), ALU, ALL)
    p.box("motore", (5.4, 4.6, 8), (10.6, 10, 12.6), R(S, 0, 16, 16, 32), ALL)
    p.box("serbatoio", (5.8, 10, 8.4), (10.2, 12, 12.2), RED, ALL)
    p.write()


def blankets():
    """An open box with folded blankets."""
    p = Piece("cassa_coperte", S, T)
    crate = R(S, 32, 16, 48, 32)
    p.box("fondo", (1, 0, 2.4), (15, 1, 13.6), crate, ALL)
    for k, (a, b) in enumerate((((1, 1, 2.4), (15, 7, 3.4)), ((1, 1, 12.6), (15, 7, 13.6)), ((1, 1, 3.4), (2, 7, 12.6)), ((14, 1, 3.4), (15, 7, 12.6)))):
        p.box("lato_%d" % k, a, b, crate, ALL)
    for n, (y, tint) in enumerate(((1, R(S, 48, 32, 64, 48)), (3.2, R(S, 32, 32, 48, 48)), (5.4, R(S, 16, 48, 32, 64)), (7.6, R(S, 48, 32, 64, 48)))):
        p.box("coperta_%d" % n, (2.4 + n * 0.2, y, 3.8), (13.6 - n * 0.2, y + 2, 12.2), tint, ALL)
    p.box("piega", (2.8, 9.6, 3.8), (13, 10.4, 8.6), R(S, 48, 32, 64, 48), ALL, turn=("x", 8, (8, 9.6, 8.6)))
    p.write()


def notice():
    c = "bacheca_pompieri"
    p = Piece(c, c, T)
    for k, x in enumerate((1.6, 28.8)):
        p.box("palo_%d" % k, (x, 0, 7.4), (x + 1.6, 27, 9), DARK, SIDES + " up")
    p.box("tavola", (2.4, 8.4, 6.8), (29.6, 25.4, 7.6), RED, ALL, {"north": R(c, 0, 0, 64, 40)})
    p.box("tettuccio", (0.6, 27, 4.6), (31.4, 28, 10.6), RED, ALL, turn=("x", -8, (16, 27, 8)))
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", T)
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (ladder, tape, hose, hydrant, small, branch, perch, notice, wedges, shears, stretcher, meters, toolbox, rubble, props, burnt, tree, slings, mud, bees, net, basket, floodlight, bottles, fan, blankets):
        what()
    for tripod in (False, True):
        well(tripod)
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
