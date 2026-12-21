#!/usr/bin/env python3
"""
The road works that take half a street (phase 19 [UL-19]): the traffic light on its yellow trolley with the battery, the danger sign «traffic light» over the
limit of thirty, the stack of black water pipes with the blue stripe, the wooden drum of orange cable. No brand, no name. Textures and first drafts as
tools/gen_industria.py does; drawn facing north, who comes at z = 0.

    python tools/gen_lavori.py                    draws the textures and writes the draft (.../block/lavori)
    python tools/blockbench_mcp.py porta lavori   takes it through the MCP: project, checks, exports
"""
import math
import os
import shutil

from PIL import Image, ImageDraw, ImageFont

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "lavori")
draft.SIZES.update({"semaforo_mobile": 32, "cartello_alternato": 64, "tubi_cantiere": 32, "bobina_cavo": 32})
SIDES = "north south east west"


def textures():
    t = Sheet(32, 32, 5410)
    lamps = {0: ("#E8241C", "#4A1512"), 1: ("#F2B01E", "#4A3510"), 2: ("#22C04A", "#0F3A1C")}
    for k, (on, off) in lamps.items():
        for j, colour in enumerate((on, off)):
            for y in range(8):
                for x in range(8):
                    d = math.hypot(x - 3.5, y - 3.5)
                    c = shade(hexc(colour), 1.25 - 0.09 * d) if d < 3.9 else hexc("#16171A")
                    t.px(8 * k + x, 8 * j + y, c)
    for y in range(32):
        for x in range(32):
            if x >= 24 and y < 16:  # the hoods and the case
                t.px(x, y, shade(hexc("#1D1F22"), 1 + t.rng.uniform(-0.08, 0.08)))
            elif y >= 16 and x < 16:  # the yellow box, with the slanted stripes of the works along its foot
                stripe = y >= 26 and (x + y) % 8 < 4
                c = hexc("#1C1C1E") if stripe else hexc("#EDB21C")
                if y in (16, 31) or x in (0, 15):
                    c = shade(c, 0.82)
                t.px(x, y, shade(c, 1 + t.rng.uniform(-0.04, 0.04)))
            elif y >= 16:  # the mast and the feet, galvanised; the last rows the black of the tyres
                c = hexc("#A7ADB1") if y < 26 else hexc("#1B1B1D")
                t.px(x, y, shade(c, (1.08 if x % 8 in (2, 3) else 0.94) * (1 + t.rng.uniform(-0.05, 0.05))))
    t.save("semaforo_mobile")
    # the signs, drawn four times as large and brought down: the yellow triangle of the temporary works with the three lamps, the limit under it
    big = Image.new("RGBA", (256, 256))
    d = ImageDraw.Draw(big)
    d.polygon([(64, 6), (124, 110), (4, 110)], fill="#C22A22")
    d.polygon([(64, 28), (106, 100), (22, 100)], fill="#F0C020")
    d.rounded_rectangle((54, 48, 74, 96), 4, fill="#1A1A1C")
    for y, c in ((56, "#E8241C"), (72, "#F6D24A"), (88, "#22B04A")):
        d.ellipse((58, y - 6, 70, y + 6), fill=c)
    d.ellipse((132, 4, 236, 108), fill="#C22A22")
    d.ellipse((148, 20, 220, 92), fill="#F0C020")
    font = ImageFont.truetype("C:/Windows/Fonts/arialbd.ttf", 50)
    d.text((184, 56), "30", fill="#1A1A1C", font=font, anchor="mm")
    for y in range(128, 256, 4):  # the back of the plates and the sandbag
        for x in range(0, 128, 4):
            g = 150 + (x * 7 + y * 13) % 17
            d.rectangle((x, y, x + 3, y + 3), fill=(g, g + 2, g + 4, 255))
        for x in range(128, 256, 4):
            g = (x * 5 + y * 11) % 19
            d.rectangle((x, y, x + 3, y + 3), fill=(196 - g, 176 - g, 128 - g, 255))
    small = big.resize((64, 64), Image.BOX)
    s = Sheet(64, 64, 5413)
    for y in range(64):
        for x in range(64):
            r, g, b, a = small.getpixel((x, y))
            s.px(x, y, (r, g, b) if a > 127 else (0, 0, 0, 0))
    s.save("cartello_alternato")
    p = Sheet(32, 32, 5411)  # the pipes: black with a blue stripe along them, their dark mouths; wood under them
    for y in range(32):
        for x in range(32):
            if y < 16:
                c = hexc("#2F6FB0") if y % 8 in (3, 4) else hexc("#232428")
                p.px(x, y, shade(c, (1.2 if y % 8 in (1, 2) else 1.0) * (1 + p.rng.uniform(-0.05, 0.05))))
            elif x < 16:
                edge = math.hypot(x - 7.5, y - 23.5) > 5
                p.px(x, y, shade(hexc("#2A2B30") if edge else hexc("#08080A"), 1 + p.rng.uniform(-0.05, 0.05)))
            else:
                p.px(x, y, shade(hexc("#A98452"), (0.86 if y % 5 == 0 else 1.0) * (1 + p.rng.uniform(-0.06, 0.06))))
    p.save("tubi_cantiere")
    b = Sheet(32, 32, 5412)  # the drum: planks with their nails, the turns of orange cable
    for y in range(32):
        for x in range(32):
            if y < 16:
                c = shade(hexc("#C09A62"), 0.78 if x % 5 == 4 else 1.0)
                if x % 5 == 2 and y % 7 == 3:
                    c = hexc("#6A5A44")
            else:
                c = shade(hexc("#E8661A"), 0.72 if x % 3 == 2 else 1.12 if x % 3 == 0 else 1.0)
            b.px(x, y, shade(c, 1 + b.rng.uniform(-0.05, 0.05)))
    b.save("bobina_cavo")


L = "semaforo_mobile"
HOOD, BOX, MAST, TYRE = R(L, 24, 0, 32, 16, True), R(L, 0, 16, 16, 32, False), R(L, 16, 16, 32, 26, True), R(L, 16, 26, 32, 32, True)


def light():
    p = Piece("semaforo_mobile", L, ao=False)
    p.box("cassa_batteria", (3.4, 2, 4), (12.6, 11, 13), BOX, SIDES + " up down")
    p.box("coperchio", (3, 11, 3.6), (13, 12, 13.4), HOOD, ALL)
    for side, x in (("sx", 1.8), ("dx", 12.8)):
        p.box("ruota_" + side, (x, 0, 9), (x + 1.4, 5, 14), TYRE, ALL)
    p.box("piede", (4, 0, 3.4), (12, 0.8, 4.8), MAST, SIDES + " up")
    p.box("gamba", (7.4, 0.8, 3.6), (8.6, 2.6, 4.8), MAST, SIDES)
    p.box("asta", (7.1, 12, 7.1), (8.9, 30, 8.9), MAST, SIDES)
    p.box("manico", (5, 9, 13), (11, 10, 15.6), MAST, ALL)
    x, y, z = 8, 28.4, 6.9
    p.box("pannello", (x - 4.6, y - 1.2, z), (x + 4.6, y + 16.6, z + 0.5), HOOD, ALL)
    p.box("cassa", (x - 2.9, y - 0.2, z - 3.2), (x + 2.9, y + 15.6, z), HOOD, "east west up down north")
    for k, (lamp, h) in enumerate((("rosso", 10.6), ("giallo", 5.6), ("verde", 0.6))):
        for j, state in enumerate(("on", "off")):
            p.box(lamp + "_" + state, (x - 2.2, y + h, z - 3.24), (x + 2.2, y + h + 4.4, z - 3.24), R(L, 8 * k, 8 * j, 8 * k + 8, 8 * j + 8), "north")
        p.box("visiera_%d" % k, (x - 2.4, y + h + 4.3, z - 5.6), (x + 2.4, y + h + 4.7, z - 3.2), HOOD, ALL)
    p.write()


def sign():
    c = "cartello_alternato"
    back, sack = R(c, 0, 32, 32, 64, True), R(c, 32, 32, 64, 64, True)
    p = Piece(c, c, ao=False)
    p.box("palo", (7.4, 0.6, 8), (8.6, 30, 9.2), back, SIDES + " up")
    for k, turn in enumerate((0, 90)):
        a, b = ((1.6, 0, 7.8), (14.4, 0.8, 9.4)) if not turn else ((7.2, 0, 2), (8.8, 0.8, 15.2))
        p.box("piede_%d" % k, a, b, back, SIDES + " up")
    p.box("sacco_0", (1.4, 0.8, 6.8), (6.4, 3.4, 10.4), sack, SIDES + " up")
    p.box("sacco_1", (9.6, 0.8, 6.8), (14.6, 3.4, 10.4), sack, SIDES + " up")
    p.box("triangolo", (0.4, 17, 7.7), (15.6, 31.2, 7.7), R(c, 0, 0, 32, 29), "north south")
    p.box("limite", (3.2, 6.2, 7.7), (12.8, 15.8, 7.7), R(c, 32, 0, 60, 28), "north south")
    p.write()


def pipes():
    t = "tubi_cantiere"
    skin, mouth, wood = R(t, 0, 0, 32, 8, False), R(t, 0, 16, 16, 32, False), R(t, 16, 16, 32, 32, True)
    p = Piece(t, t)
    for k, x in enumerate((4, 24)):
        p.box("traversa_%d" % k, (x, 0, 0.8), (x + 2.6, 1.6, 15.2), wood, SIDES + " up")
    spots = [(1.4, 1.6), (6, 1.6), (10.6, 1.6), (3.7, 5.8), (8.3, 5.8)]
    for k, (z, y) in enumerate(spots):
        # a pipe is round: a tall box, a wide one and one between make an octagon
        for j, (dy0, dy1, dz0, dz1) in enumerate(((0, 4.2, 1.2, 3), (1.2, 3, 0, 4.2), (0.6, 3.6, 0.6, 3.6))):
            p.box("tubo_%d_%d" % (k, j), (0.4 + 0.02 * j, y + dy0, z + dz0), (31.6 - 0.02 * j, y + dy1, z + dz1), skin, "north south up down east west", {"east": mouth, "west": mouth})
    for k, x in enumerate((7, 23.6)):
        p.box("cinghia_%d" % k, (x, 1.4, 0.9), (x + 0.8, 10.2, 15.3), R(t, 16, 16, 32, 20, True), "north south up")
    p.write()


def drum():
    t = "bobina_cavo"
    wood, cable = R(t, 0, 0, 32, 16, False), R(t, 0, 16, 32, 32, False)
    p = Piece(t, t)
    r, cy, cz = 10.4, 10.4, 8
    s = r * math.tan(math.pi / 8)
    for side, x in (("sx", 1.4), ("dx", 13)):
        for k, turn in enumerate((0, 45)):
            for j, (a, b) in enumerate(((r, s), (s, r))):
                p.box("disco_%s_%d%d" % (side, k, j), (x + 0.02 * (k + j), cy - a, cz - b), (x + 1.6 - 0.02 * (k + j), cy + a, cz + b), wood, ALL, turn=("x", turn, (x, cy, cz)) if turn else None)
    q = 6.6
    s = q * math.tan(math.pi / 8)
    for k, turn in enumerate((0, 45)):
        for j, (a, b) in enumerate(((q, s), (s, q))):
            p.box("cavo_%d%d" % (k, j), (3, cy - a, cz - b), (13, cy + a, cz + b), cable, "north south up down", turn=("x", turn, (8, cy, cz)) if turn else None)
    p.box("cuneo_0", (3, 0, 12.4), (13, 1.8, 15.4), wood, SIDES + " up")
    p.box("cuneo_1", (3, 0, 0.6), (13, 1.8, 3.6), wood, SIDES + " up")
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    light()
    sign()
    pipes()
    drum()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
