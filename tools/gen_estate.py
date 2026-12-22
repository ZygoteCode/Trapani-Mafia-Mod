#!/usr/bin/env python3
"""
What the summer brings to the beaches and to the car parks of the towns (phase 20 [PV-18]): the pedal boats and the canoes on the sand, the net of the beach volley, the cart of the
granita, the cool bag of who comes for the day, the board of a full car park, the stop of the shuttle, the blackboard of a beach with no places left. No firm, no brand. Textures and
first drafts as tools/gen_paese.py does; drawn facing north, who comes at z = 0.

    python tools/gen_estate.py                    draws the textures and writes the draft (.../block/estate)
    python tools/blockbench_mcp.py porta estate   takes it through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, NARROW, board, middle, shade

draft.OUT = os.path.join(PACK, "models", "block", "estate")
PEDALO = {"rosso": "#C8362B", "giallo": "#E9B52A", "blu": "#2E6DB4"}
CANOE = {"arancio": "#E57A24", "verde": "#3E9A55"}
draft.SIZES.update({**{"pedalo_" + k: 64 for k in PEDALO}, **{"canoa_" + k: 64 for k in CANOE}, "rete_volley": (128, 64), "carretto_granite": 128, "frigo_blu": 32, "frigo_rosso": 32,
                    "cartello_completo": (64, 96), "cartello_navetta": (64, 96), "lavagna_spiaggia": 64})
SIDES = "north south east west"


def moulded(s, x0, y0, x1, y1, colour, seed_light=1.0):
    """Plastic out of a mould: a lit upper edge, a darker lower one, scratches where it is dragged on the sand."""
    c = hexc(colour)
    for y in range(y0, y1):
        for x in range(x0, x1):
            t = (y - y0) / max(1, y1 - y0 - 1)
            k = seed_light * (1.1 - 0.2 * t) * (1 + s.rng.uniform(-0.025, 0.025))
            if y == y0:
                k *= 1.12
            elif y == y1 - 1:
                k *= 0.8
            if s.rng.random() < 0.012:
                k *= 1.16
            s.px(x, y, shade(c, min(k, 1.35)))


def textures():
    for n, (name, colour) in enumerate(PEDALO.items()):
        s = Sheet(64, 64, 6400 + n)
        moulded(s, 0, 0, 64, 16, colour)                      # the floats
        moulded(s, 0, 16, 64, 32, "#ECEAE2")                   # the deck and the seats
        for x in range(2, 64, 4):                              # the ribs one puts the feet on
            for y in range(18, 30):
                s.px(x, y, shade(hexc("#ECEAE2"), 0.86))
        moulded(s, 0, 32, 32, 48, colour, 0.86)
        s.flat(32, 32, 48, 48, hexc("#3A3E44"))                 # what turns
        s.flat(48, 32, 64, 48, hexc("#B9BDC0"), 0.05)
        moulded(s, 0, 48, 64, 64, "#F6F3E8")                   # a white stripe along the float, the number
        for x in range(64):
            for y in (50, 51, 52):
                s.px(x, y, hexc(colour))
        s.save("pedalo_" + name)
    for n, (name, colour) in enumerate(CANOE.items()):
        s = Sheet(64, 64, 6410 + n)
        moulded(s, 0, 0, 64, 20, colour)
        moulded(s, 0, 20, 64, 36, colour, 1.12)
        for x in range(4, 60, 9):                              # the cord along the deck
            for y in range(22, 34):
                if (x + y) % 9 in (0, 1):
                    s.px(x + (y % 5), y, hexc("#2C2E33"))
        s.flat(0, 36, 32, 52, hexc("#24262A"), 0.05)            # the hole one sits in
        s.flat(32, 36, 64, 44, hexc("#D9DCDD"), 0.04)           # the shaft of the paddle
        moulded(s, 32, 44, 64, 64, "#F0D23A")                  # its blades
        s.flat(0, 52, 32, 64, hexc("#4A4E55"), 0.04)
        s.save("canoa_" + name)
    s = Sheet(128, 64, 6420)
    cord, tape = hexc("#2E3238"), hexc("#F4F1E6")
    for y in range(0, 32):
        for x in range(128):
            s.px(x, y, shade(tape, 1 - 0.1 * (y % 3)) if y < 4 or y >= 29 or x < 2 or x > 125 else cord if x % 5 == 0 or (y - 4) % 5 == 0 else (0, 0, 0, 0))
    s.wood(0, 32, 64, 48, "#C8A269", "x")
    s.flat(64, 32, 96, 48, hexc("#C8362B"), 0.03)
    for y in range(32, 48):                                    # the ball, three colours
        for x in range(96, 128):
            s.px(x, y, shade(hexc(("#F2C230", "#2E6DB4", "#F6F3E8")[((x - 96) // 4 + (y - 32) // 6) % 3]), 1.08 - 0.02 * (y - 32)))
    s.flat(0, 48, 128, 64, hexc("#D8D3C4"), 0.05)
    s.save("rete_volley")

    # the cart: the painted panel, the canopy, the wheel, the wells of steel with the four colours, the wood
    s = Sheet(128, 128, 6430)
    from PIL import Image, ImageDraw
    big = Image.new("RGBA", (112 * 4, 48 * 4))
    d = ImageDraw.Draw(big)
    d.rectangle((0, 0, 447, 191), fill="#F3E3B8")
    d.rectangle((0, 0, 447, 22), fill="#C8362B")
    d.rectangle((0, 170, 447, 191), fill="#C8362B")
    for k in range(16):                                        # points along the bands, as on the carts of the island
        d.polygon([(k * 28, 22), (k * 28 + 28, 22), (k * 28 + 14, 40)], fill="#2F7A4A" if k % 2 else "#E9B52A")
        d.polygon([(k * 28, 170), (k * 28 + 28, 170), (k * 28 + 14, 152)], fill="#2E6DB4" if k % 2 else "#E9B52A")
    middle(d, (0, 40, 447, 152), "GRANITE", BOLD, 84, "#23405A")
    small = big.resize((112, 48), Image.BOX)
    for y in range(48):
        for x in range(112):
            r, g, b, _ = small.getpixel((x, y))
            s.px(x, y, shade((r, g, b), 1 + s.rng.uniform(-0.03, 0.03)))
        for x in range(112, 128):                              # the short sides have the bands and nothing written
            r, g, b, _ = small.getpixel((x - 112, y if y < 11 or y > 37 else 12))
            s.px(x, y, shade((r, g, b), 1 + s.rng.uniform(-0.03, 0.03)))
    for y in range(48, 64):                                    # the canopy, stripes
        for x in range(128):
            s.px(x, y, shade(hexc("#F6F3E8") if (x // 8) % 2 else hexc("#2F8A6A"), 1.04 - 0.01 * (y - 48)))
    for y in range(64, 76):                                    # its edge, cut in round tongues
        for x in range(128):
            k = x % 8
            low = 7 + round(math.sqrt(max(0, 16 - (k - 3.5) ** 2)))
            s.px(x, y, shade(hexc("#F6F3E8") if (x // 8) % 2 else hexc("#2F8A6A"), 0.94) if y - 64 < low else (0, 0, 0, 0))
    for y in range(52):                                        # the wheel, spokes and rim
        for x in range(52):
            dx, dy = x - 25.5, y - 25.5
            far, turn = math.hypot(dx, dy), math.degrees(math.atan2(dy, dx)) % 30
            c = "#B5402E" if 21 < far <= 25.6 else "#E9B52A" if far <= 5.5 else "#C98B34" if far <= 21 and (turn < 9 - far * 0.18 or turn > 21 + far * 0.18 + 1) else None
            s.px(x, 76 + y, shade(hexc(c), 1 + s.rng.uniform(-0.05, 0.05) - (0.12 if far > 24.4 else 0)) if c else (0, 0, 0, 0))
    s.flat(52, 76, 72, 96, hexc("#C3C8CB"), 0.04)               # steel
    s.rim(52, 76, 72, 96, hexc("#C3C8CB"))
    for k, c in enumerate(("#F4F0D2", "#5B1F3C", "#F7F4EC", "#C98A4C")):  # lemon, mulberry, almond, coffee
        for y in range(14):
            for x in range(14):
                s.px(72 + k * 14, 76, hexc(c))
                s.px(72 + k * 14 + x, 76 + y, shade(hexc(c), 1 + s.rng.uniform(-0.09, 0.09)))
    s.wood(52, 96, 92, 112, "#A9713C", "x")
    s.flat(92, 96, 108, 112, hexc("#F6F3E8"), 0.02)             # paper cups
    for x in range(92, 108):
        s.px(x, 100, hexc("#C8362B"))
        s.px(x, 107, hexc("#C8362B"))
    s.flat(108, 96, 124, 112, hexc("#F0D23A"), 0.06)            # the lemons
    s.flat(52, 112, 92, 128, hexc("#7A4A24"), 0.05)
    s.flat(92, 112, 124, 128, hexc("#3F4A40"), 0.05)
    s.save("carretto_granite")

    for name, colour in (("frigo_blu", "#2E6DB4"), ("frigo_rosso", "#C8362B")):
        s = Sheet(32, 32, 6440)
        moulded(s, 0, 0, 32, 16, colour)
        moulded(s, 0, 16, 32, 26, "#F1EFE8")
        s.flat(0, 26, 32, 32, hexc("#D5D3CB"), 0.04)
        s.save(name)

    def full(d):  # the blue P, and the red strip hung on it when there is no room left
        d.rounded_rectangle((0, 0, 223, 175), 14, fill="#F7F5EE")
        d.rounded_rectangle((8, 8, 215, 167), 10, fill="#1F57A4")
        middle(d, (8, 4, 215, 164), "P", BOLD, 150, "#FBFAF4")
        d.rounded_rectangle((0, 190, 223, 255), 8, fill="#F7F5EE")
        d.rounded_rectangle((7, 197, 216, 248), 6, fill="#C2201F")
        middle(d, (7, 196, 216, 248), "COMPLETO", NARROW, 47, "#FBF6EC")
        d.rounded_rectangle((0, 268, 223, 330), 8, fill="#F7F5EE")
        middle(d, (0, 266, 223, 298), "usare la", NARROW, 28, "#23262B")
        middle(d, (0, 294, 223, 330), "navetta  >", BOLD, 34, "#1F57A4")
    board("cartello_completo", full, 6450, 0.03, "#9A9DA0", (64, 96))

    def shuttle(d):  # the stop of the shuttle: the red band, the little bus, where it goes
        d.rounded_rectangle((0, 0, 223, 271), 12, fill="#F7F5EE")
        d.rounded_rectangle((0, 0, 223, 66), 12, fill="#C8463A")
        d.rectangle((0, 40, 223, 66), fill="#C8463A")
        middle(d, (0, 0, 223, 66), "NAVETTA", BOLD, 44, "#FBF6EC")
        d.rounded_rectangle((46, 80, 178, 142), 10, fill="#C8463A")
        d.rectangle((56, 88, 168, 112), fill="#BFE0EC")
        for x in (84, 112, 140):
            d.rectangle((x - 2, 88, x + 2, 112), fill="#C8463A")
        for x in (74, 150):
            d.ellipse((x - 13, 128, x + 13, 154), fill="#26282C")
        middle(d, (0, 158, 223, 194), "P > centro > mare", NARROW, 29, "#23262B")
        d.line((16, 198, 207, 198), fill="#C8463A", width=5)
        middle(d, (0, 202, 223, 236), "ogni mezz'ora", NARROW, 29, "#23262B")
        middle(d, (0, 232, 223, 266), "9 - 19", BOLD, 32, "#1F57A4")
    board("cartello_navetta", shuttle, 6460, 0.03, "#9A9DA0", (64, 96))

    def chalk(d):  # the blackboard: chalk, a sun that cries a little
        d.rectangle((0, 0, 207, 207), fill="#8A5A30")
        d.rectangle((10, 10, 197, 197), fill="#22332C")
        d.ellipse((148, 20, 186, 58), outline="#F0D23A", width=5)
        for k in range(8):
            a = k * math.pi / 4
            d.line((167 + 24 * math.cos(a), 39 + 24 * math.sin(a), 167 + 31 * math.cos(a), 39 + 31 * math.sin(a)), fill="#F0D23A", width=4)
        middle(d, (12, 14, 146, 58), "Oggi", HAND, 40, "#F4F1E6")
        middle(d, (10, 58, 198, 104), "posti", HAND, 48, "#F4F1E6")
        middle(d, (10, 100, 198, 148), "finiti!", HAND, 48, "#F08A7A")
        middle(d, (10, 152, 198, 192), "domani ore 8", HAND, 27, "#9FD3E6")
    board("lavagna_spiaggia", chalk, 6470, 0.04, "#7A4E28")


def pedal_boat():
    t = "pedalo_rosso"
    p = Piece("pedalo", t, ao=False)
    hull, white, side, dark, steel, stripe = R(t, 0, 0, 64, 16, True), R(t, 0, 16, 64, 32, True), R(t, 0, 32, 32, 48, True), R(t, 32, 32, 48, 48, True), R(t, 48, 32, 64, 48, True), R(t, 0, 48, 64, 64, True)
    for k, x in enumerate((2.4, 22.6)):
        p.box("scafo_%d" % k, (x, 0.4, -24), (x + 7, 5.6, 10), hull, ALL)
        p.box("fascia_%d" % k, (x - 0.2, 5.6, -24.2), (x + 7.2, 6.6, 10.2), stripe, ALL)
        p.box("prua_%d" % k, (x + 0.8, 1.2, -28), (x + 6.2, 6, -24), hull, ALL)
        p.box("punta_%d" % k, (x + 2, 2.4, -30.4), (x + 5, 5.8, -28), stripe, ALL)
        p.box("poppa_%d" % k, (x + 0.8, 1.2, 10), (x + 6.2, 6, 13), hull, ALL)
    p.box("ponte", (9.4, 4.2, -21), (22.6, 6.2, 8), white, ALL)
    p.box("traversa_avanti", (2.4, 6.2, -21), (29.6, 7, -17.6), white, ALL)
    for k, x in enumerate((4.4, 17)):
        p.box("sedile_%d" % k, (x, 6.6, -4.6), (x + 10.6, 9, 3), side, ALL)
        p.box("schienale_%d" % k, (x, 8.6, 2.4), (x + 10.6, 17, 4.2), side, ALL, turn=("x", 12, (x + 5, 8.6, 3)))
        p.box("poggiatesta_%d" % k, (x + 2, 16.4, 2.5), (x + 8.6, 18, 4.1), white, ALL, turn=("x", 12, (x + 5, 8.6, 3)))
        p.box("pedivella_%d" % k, (x + 1, 9, -15.4), (x + 9.6, 9.9, -14.5), steel, ALL)
        p.box("pedale_%d_a" % k, (x + 1.4, 10.4, -16.2), (x + 4, 11.2, -13.8), dark, ALL, turn=("x", 20, (x + 2.6, 10.8, -15)))
        p.box("pedale_%d_b" % k, (x + 6.4, 7.6, -16.2), (x + 9, 8.4, -13.8), dark, ALL, turn=("x", 20, (x + 7.6, 8, -15)))
        p.box("montante_%d" % k, (x + 4.8, 6.2, -15.5), (x + 5.8, 10, -14.5), steel, SIDES)
    p.box("timone", (15.5, 6.2, -8.4), (16.5, 13.4, -7.4), steel, ALL, turn=("x", -14, (16, 6.2, -8)))
    p.box("pomello", (15.1, 13, -10.6), (16.9, 14.8, -8.8), dark, ALL)
    p.box("carter", (11, 6.2, 4.6), (21, 9.8, 12), side, ALL)
    p.box("carter_alto", (11, 9.8, 6), (21, 11.4, 10.6), side, ALL)
    for k, a in enumerate((0, 45)):
        p.box("pale_%d" % k, (11.8, 1.6, 7.8), (20.2, 9.4, 8.8), dark, ALL, turn=("x", a, (16, 5.6, 8.3)))
    p.write()


def canoe():
    t = "canoa_arancio"
    p = Piece("canoa", t, ao=False)
    hull, deck, hole, shaft, blade, seat = R(t, 0, 0, 64, 20, True), R(t, 0, 20, 64, 36, True), R(t, 0, 36, 32, 52, True), R(t, 32, 36, 64, 44, True), R(t, 32, 44, 64, 64, True), R(t, 0, 52, 32, 64, True)
    # the hull in slices, thin at both ends and low in the middle
    for k, (z0, z1, half, low, top) in enumerate(((-30.4, -27, 0.9, 3.2, 6.2), (-27, -22, 2, 2, 5.8), (-22, -15, 3.2, 1.2, 5.4), (-15, -1, 4.1, 0.6, 5), (-1, 6, 3.4, 1, 5.2), (6, 10.6, 2.1, 1.8, 5.6), (10.6, 13.6, 0.9, 3, 6))):
        p.box("scafo_%d" % k, (8 - half, low, z0), (8 + half, top, z1), hull, ALL, {"up": deck})
    for k, z in enumerate((-13.4, -5.6)):
        p.box("pozzetto_%d" % k, (5.2, 5, z), (10.8, 5.5, z + 5.6), deck, ALL, {"up": hole})
        p.box("schienalino_%d" % k, (5.6, 5.5, z + 5), (10.4, 9, z + 5.8), seat, ALL, turn=("x", 14, (8, 5.5, z + 5.4)))
    p.box("pagaia", (-3.6, 6.1, -11), (19.6, 6.9, -10.2), shaft, ALL, turn=("y", 34, (8, 6.5, -10.6)))
    p.box("pala_a", (-7.4, 5.9, -12.4), (-3, 7.1, -8.8), blade, ALL, turn=("y", 34, (8, 6.5, -10.6)))
    p.box("pala_b", (19, 5.9, -12.4), (23.4, 7.1, -8.8), blade, ALL, turn=("y", 34, (8, 6.5, -10.6)))
    p.box("maniglia_prua", (7.3, 6, -29.6), (8.7, 7.2, -28.8), seat, ALL)
    p.box("maniglia_poppa", (7.3, 5.8, 11.8), (8.7, 7, 12.6), seat, ALL)
    p.write()


def volley():
    t = "rete_volley"
    p = Piece(t, t, ao=False)
    pole, red, ball, rope = R(t, 0, 32, 64, 48, True), R(t, 64, 32, 96, 48, True), R(t, 96, 32, 128, 48), R(t, 0, 48, 128, 64, True)
    for k, x in enumerate((1, 77.4)):
        p.box("palo_%d" % k, (x, 0, 7.2), (x + 1.6, 40, 8.8), pole, SIDES + " up")
        p.box("fodera_%d" % k, (x - 0.5, 2, 6.7), (x + 2.1, 14, 9.3), red, ALL)
    for k in range(5):  # a piece for each block it crosses
        a, b = max(2.6, k * 16), min(77.4, k * 16 + 16)
        u = [round((v - 2.6) / 74.8 * 25) * 5 + (2 if v > 77 else 0) for v in (a, b)]
        p.box("rete_%d" % k, (a, 21, 8), (b, 38.4, 8), R(t, u[0], 0, max(u[0] + 5, min(128, u[1] + 1)), 32), "north south")
        p.box("corda_alta_%d" % k, (a, 38, 7.8), (b, 38.8, 8.2), rope, "north south up down" + (" west" if k == 0 else " east" if k == 4 else ""))
    p.box("palla", (24, 0, 1), (28.6, 4.6, 5.6), ball, ALL)
    p.write()


def cart():
    t = "carretto_granite"
    p = Piece(t, t, ao=False)
    panel, top, edge, wheel, steel, wood, cups, lemon, dark, green = (R(t, 0, 0, 112, 48), R(t, 0, 48, 128, 64), R(t, 0, 64, 128, 76), R(t, 0, 76, 52, 128), R(t, 52, 76, 72, 96), R(t, 52, 96, 92, 112, True),
                                                                      R(t, 92, 96, 108, 112), R(t, 108, 96, 124, 112, True), R(t, 52, 112, 92, 128, True), R(t, 92, 112, 124, 128, True))
    ends = R(t, 112, 0, 128, 48)
    p.box("cassa", (2, 7, 3.4), (30, 19, 13), panel, SIDES + " down", {"east": ends, "west": ends, "down": dark})
    p.box("banco", (0.8, 19, 2), (31.2, 20.4, 14.4), wood, ALL)
    for k, z in enumerate((2.6, 13.8)):
        p.box("ruota_%d" % k, (3.4, 0, z), (16.4, 13, z), wheel, "north south")
    p.box("asse", (9.2, 5.8, 2.8), (10.6, 7.2, 13.6), dark, ALL)
    for k, x in enumerate((24.4, 28)):
        p.box("zampa_%d" % k, (x, 0, 4 if k else 11), (x + 1.4, 7, 5.4 if k else 12.4), dark, SIDES + " down")
    for k in range(4):
        x = 2.2 + k * 5.1
        p.box("pozzetto_%d" % k, (x, 20.4, 5), (x + 4.6, 21.8, 12.6), steel, SIDES)
        p.box("granita_%d" % k, (x + 0.3, 20.8, 5.3), (x + 4.3, 21.5 + 0.25 * (k % 2), 12.3), R(t, 72 + 14 * k, 76, 86 + 14 * k, 90), "up north south east west")
        p.box("paletta_%d" % k, (x + 2, 21.4, 9.4), (x + 2.7, 25, 10.1), steel, ALL, turn=("x", 22.5, (x + 2.3, 21.4, 9.7)))
    for k, (x, z, h) in enumerate(((23.6, 6, 6.4), (26.2, 5.2, 4.6), (28.4, 7.4, 5.6))):
        p.box("bicchieri_%d" % k, (x, 20.4, z), (x + 1.8, 20.4 + h, z + 1.8), cups, ALL)
    for k, (x, y, z) in enumerate(((24, 20.4, 10.6), (26, 20.4, 11.2), (28.2, 20.4, 10.4), (26.8, 22, 10.8), (25, 21.8, 10.9))):
        p.box("limone_%d" % k, (x, y, z), (x + 2, y + 1.7, z + 1.7), lemon, ALL, turn=("y", 15 * (k - 2), (x + 1, y, z + 0.8)))
    for k, (x, z) in enumerate(((1.6, 2.8), (29.4, 2.8), (1.6, 12.8), (29.4, 12.8))):
        p.box("asta_%d" % k, (x, 20.4, z), (x + 1, 41.6, z + 1), green, SIDES)
    p.box("tenda", (0, 41.6, 0.6), (32, 43, 15.8), top, ALL, {"north": R(t, 0, 48, 128, 52), "south": R(t, 0, 48, 128, 52), "east": R(t, 0, 48, 64, 52), "west": R(t, 0, 48, 64, 52)})
    p.box("tenda_colmo", (3, 43, 4), (29, 44.4, 12.4), top, ALL, {"north": R(t, 8, 48, 120, 52), "south": R(t, 8, 48, 120, 52), "east": R(t, 16, 48, 48, 52), "west": R(t, 16, 48, 48, 52)})
    p.box("frangia_n", (0, 38.6, 0.6), (32, 41.6, 0.6), edge, "north south")
    p.box("frangia_s", (0, 38.6, 15.8), (32, 41.6, 15.8), edge, "north south")
    p.box("frangia_e", (32, 38.6, 0.6), (32, 41.6, 15.8), R(t, 0, 64, 64, 76), "east west")
    p.box("frangia_o", (0, 38.6, 0.6), (0, 41.6, 15.8), R(t, 0, 64, 64, 76), "east west")
    p.box("stanga_a", (30, 14, 4.2), (31.8, 15.2, 5.4), dark, ALL)
    p.box("stanga_b", (30, 14, 11), (31.8, 15.2, 12.2), dark, ALL)
    p.write()


def coolbox():
    t = "frigo_blu"
    p = Piece("frigo", t, ao=False)
    body, lid, grip = R(t, 0, 0, 32, 16), R(t, 0, 16, 32, 26), R(t, 0, 26, 32, 32, True)
    p.box("corpo", (3, 0, 4.6), (13, 6.6, 11.4), body, ALL)
    p.box("coperchio", (2.6, 6.6, 4.2), (13.4, 8.4, 11.8), lid, ALL)
    p.box("rilievo", (4, 8.4, 5.4), (12, 8.9, 10.6), lid, SIDES + " up")
    p.box("perno_a", (2, 5.2, 7.2), (2.8, 9.4, 8.8), grip, ALL)
    p.box("perno_b", (13.2, 5.2, 7.2), (14, 9.4, 8.8), grip, ALL)
    p.box("manico", (2, 9.4, 7.3), (14, 10.3, 8.7), grip, ALL)
    p.write()


def signs():
    for name, height, y in (("cartello_completo", 20.8, 14), ("cartello_navetta", 17, 17)):
        t = name
        p = Piece(name, t, ao=False)
        back = R(t, 0, 86, 56, 96, True)
        p.box("base", (3.6, 0, 3.6), (12.4, 1.8, 12.4), back, ALL)
        p.box("palo", (7.3, 1.8, 7.6), (8.7, y + height, 9), back, SIDES + " up")
        rows = 83 if name == "cartello_completo" else 68
        if name == "cartello_completo":
            for k, (a, b) in enumerate(((0, 44), (47, 64), (67, 83))):
                p.box("lastra_%d" % k, (1, y + height - b / 4, 7), (15, y + height - a / 4, 7.6), R(t, 0, a, 56, b), ALL, {s: back for s in ("south", "east", "west", "up", "down")})
        else:
            p.box("lastra", (1, y, 7), (15, y + height, 7.6), R(t, 0, 0, 56, rows), ALL, {s: back for s in ("south", "east", "west", "up", "down")})
        p.write()


def blackboard():
    t = "lavagna_spiaggia"
    p = Piece(t, t, ao=False)
    face, back = R(t, 0, 0, 52, 52), R(t, 0, 54, 52, 64, True)
    p.box("davanti", (1.5, 0.4, 5), (14.5, 13.4, 5.8), face, ALL, {s: back for s in ("south", "east", "west", "up", "down")}, turn=("x", 14, (8, 13.4, 5.4)))
    p.box("dietro", (1.5, 0.4, 7), (14.5, 13.4, 7.8), face, ALL, {s: back for s in ("north", "east", "west", "up", "down")}, turn=("x", -14, (8, 13.4, 7.4)))
    p.box("cerniera", (3, 12.8, 5.4), (13, 13.6, 7.4), back, ALL)
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    pedal_boat()
    canoe()
    volley()
    cart()
    coolbox()
    signs()
    blackboard()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
