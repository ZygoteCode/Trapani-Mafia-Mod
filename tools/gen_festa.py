#!/usr/bin/env python3
"""
The lights of a feast in the towns (phase 20 [PV-25]): the painted poles, the string of bulbs that goes from one to the other, the wheel of coloured lights in the middle of the arch; and the
bandstand, the «cassa armonica», with its steps, its columns and its scalloped roof. White wood and bulbs of four colours, as they are made here; no sponsor, no name.

    python tools/gen_festa.py                    draws the textures and writes the drafts (.../block/festa)
    python tools/blockbench_mcp.py porta festa   takes them through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_rifatti import SIDES, disc, shade, smooth, tondo

W, L = "luminaria", "luminaria_rosone"
C = "cassa_armonica"
draft.SIZES.update({W: 64, L: 96, C: 64})
BULBS = ("#FFE9A8", "#FF6B5A", "#7BE08A", "#7DB8FF")


def bulb(s, x, y, colour):
    """Three pixels by three, a round one: the light in the middle, the colour about it."""
    c = hexc(colour)
    for dx in range(3):
        for dy in range(3):
            if (dx, dy) in ((0, 0), (2, 0), (0, 2), (2, 2)):
                continue
            s.px(x + dx, y + dy, shade(c, 1.22) if (dx, dy) == (1, 1) else c)


def textures():
    s = Sheet(64, 64, 7600)
    for y in range(32):  # the pole: white, with a ribbon of colour that climbs it
        for x in range(8):
            k = (x + y) % 16
            s.px(x, y, shade(hexc("#F2EEE2") if k > 4 else hexc("#3E78B8") if k > 1 else hexc("#C8463C"), 1.02 - 0.03 * (x % 4)))
    for k in range(6):  # its bulbs, one above the other
        bulb(s, 10, 1 + k * 5, BULBS[k % 4])
    smooth(s, 16, 0, 32, 16, "#F2EEE2")
    smooth(s, 16, 16, 32, 32, "#6E7278")
    # the string, sixteen wide: the scalloped rail of white wood with its bulbs above and below
    for x in range(48):
        u = x % 16
        dip = int(round(3.2 * math.sin(u / 15 * math.pi)))
        for y in range(36 + dip, 39 + dip):
            s.px(x, y, shade(hexc("#F2EEE2"), 1.04 - 0.06 * (y - 36 - dip)))
        s.px(x, 34, hexc("#3E78B8")), s.px(x, 35, hexc("#C8463C"))
    for k in range(9):
        u = k * 16 // 3 + 1
        dip = int(round(3.2 * math.sin((u % 16 + 1) / 15 * math.pi)))
        bulb(s, min(45, u), 40 + dip, BULBS[k % 4])
    s.save(W)

    s = Sheet(96, 96, 7610)
    mid = 47.5
    for y in range(96):
        for x in range(96):
            dx, dy = x - mid, y - mid
            r, a = math.hypot(dx, dy), math.atan2(dy, dx)
            petal = 34 + 8 * abs(math.cos(a * 4))
            wood = hexc("#F2EEE2")
            if abs(r - petal) < 1.6 or abs(r - 25) < 1.3 or abs(r - 11) < 1.5:
                s.px(x, y, shade(wood, 1.05 - 0.0016 * y))
            elif 11 < r < petal and abs(math.sin(a * 4)) * r < 1.5:
                s.px(x, y, shade(wood, 0.96))
            elif 25 < r < petal and abs(math.sin(a * 4 + math.pi / 2)) * r < 1.2:
                s.px(x, y, hexc("#3E78B8"))
            elif r < 9.5 and abs(r - 5) < 1:
                s.px(x, y, hexc("#C8463C"))
    for ring, count, turn in ((0, 1, 0), (18, 8, 0.39), (25, 16, 0), (34, 8, 0.39), (42, 8, 0)):
        for k in range(count):
            a = turn + k / count * 2 * math.pi
            bulb(s, int(round(mid + math.cos(a) * ring)) - 1, int(round(mid + math.sin(a) * ring)) - 1, BULBS[(k + ring) % 4])
    s.save(L)

    s = Sheet(64, 64, 7620)
    smooth(s, 0, 0, 16, 32, "#F2EEE2", 1.08, 0.94)  # the white of the columns
    smooth(s, 16, 0, 48, 12, "#3E78B8", stains=((0, 5, 32, 1, 1.35),))  # the skirting, blue with a white line
    for y in range(16):  # the floor, boards
        for x in range(32):
            s.px(16 + x, 12 + y, shade(hexc("#B98A55"), 0.86 if x % 4 == 3 else 1.04 - 0.02 * (x % 4)))
    for y in range(16):  # the edge of the roof: scallops of white and red, bulbs under them
        for x in range(32):
            u = x % 8
            if y < 9 or (y < 12 and 1 < u < 6):
                s.px(x, 32 + y, shade(hexc("#C8463C" if (x // 8) % 2 else "#F2EEE2"), 1.04 - 0.02 * y))
    for k in range(4):
        bulb(s, 2 + k * 8, 44, BULBS[k % 4])
    for y in range(32):  # the roof, slices of canvas
        for x in range(32):
            s.px(32 + x, 32 + y, shade(hexc("#C8463C" if (x // 4) % 2 else "#F2EEE2"), 1.08 - 0.008 * y))
    for y in range(12):  # the rail: little columns
        for x in range(16):
            if y < 2 or y > 9 or x % 4 in (1, 2):
                s.px(48 + x, y, shade(hexc("#F2EEE2"), 1.04 - 0.02 * y))
    disc(s, 48, 12, "#CEAA3E")
    s.save(C)


# ------------------------------------------------------------------ the arch
def pole():
    """One metre of a pole: they stand one upon the other; a bulb on each side."""
    p = Piece("luminaria_palo", W, ao=False)
    wood, lamp = R(W, 0, 0, 8, 32, True), R(W, 9, 0, 14, 16)
    p.box("palo", (6.8, 0, 6.8), (9.2, 16, 9.2), wood, SIDES + " up down")
    for k, (x, z) in enumerate(((8, 6.4), (8, 9.6))):
        p.box("luci_%d" % k, (x - 1.6, 0.5, z), (x + 1.6, 15.5, z + 0.01), lamp, "north south")
    for k, (x, z) in enumerate(((6.4, 8), (9.6, 8))):
        p.box("luci_%d" % (k + 2), (x, 0.5, z - 1.6), (x + 0.01, 15.5, z + 1.6), lamp, "east west")
    p.write()


def string():
    """One metre of the string of bulbs, seen from both sides; it goes across the street."""
    p = Piece("luminaria_fila", W, ao=False)
    p.box("binario", (0, 11, 7.6), (16, 12, 8.4), R(W, 16, 0, 32, 16, True), "north south up down")
    p.box("lucine", (0, 0.4, 7.99), (16, 11, 8.01), R(W, 0, 34, 16, 46), "north south")
    p.write()


def wheel():
    """The wheel of lights, three metres across, in the middle of the arch."""
    p = Piece("luminaria_rosone", L, W, ao=False)
    for cx in range(3):
        for cy in range(3):
            u, v = 64 - cx * 32, 64 - cy * 32
            p.box("ruota_%d%d" % (cx, cy), (cx * 16, cy * 16, 7.99), (cx * 16 + 16, cy * 16 + 16, 8.01), R(L, u, v, u + 32, v + 32), "north south", {"south": R(L, 64 - u, v, 96 - u, v + 32)})
    p.box("gancio_a", (0, 1, 8.4), (16, 2, 9), R(W, 16, 16, 32, 32, True), "north south up down west")
    p.box("gancio_b", (16, 1, 8.4), (32, 2, 9), R(W, 16, 16, 32, 32, True), "north south up down")
    p.box("gancio_c", (32, 1, 8.4), (48, 2, 9), R(W, 16, 16, 32, 32, True), "north south up down east")
    p.write()


def bandstand():
    """The «cassa armonica»: three metres by three, two steps high, four slim columns, the roof like a crown."""
    p = Piece(C, C, ao=False)
    white, skirt, floor, edge, roof, rail = R(C, 0, 0, 16, 32, True), R(C, 16, 0, 48, 12, True), R(C, 16, 12, 48, 28, True), R(C, 0, 32, 32, 48), R(C, 32, 32, 64, 64, True), R(C, 48, 0, 64, 12, True)
    for cx in range(3):
        for cz in range(3):
            x, z = cx * 16, -cz * 16
            out = (" west" if cx == 0 else "") + (" east" if cx == 2 else "") + (" south" if cz == 0 else "") + (" north" if cz == 2 else "")
            p.box("base_%d%d" % (cx, cz), (x, 0, z), (x + 16, 8, z + 16), skirt, "up" + out, {"up": floor})
            a, b, c, d = x + (3 if cx == 0 else 0), x + (13 if cx == 2 else 16), z + (3 if cz == 2 else 0), z + (13 if cz == 0 else 16)
            p.box("tetto_%d%d" % (cx, cz), (x, 56, z), (x + 16, 58, z + 16), roof, "up down" + out)
            p.box("tetto_su_%d%d" % (cx, cz), (a, 58, c), (b, 61, d), roof, "up" + out)
            if out and (cx, cz) != (1, 1):
                for side in out.split():
                    q = {"west": ((x - 0.1, 46, z), (x, 58, z + 16)), "east": ((x + 16, 46, z), (x + 16.1, 58, z + 16)), "south": ((x, 46, z + 16), (x + 16, 58, z + 16.1)), "north": ((x, 46, z - 0.1), (x + 16, 58, z))}[side]
                    u = 0 if (cx + cz) % 2 else 16
                    p.box("frangia_%d%d_%s" % (cx, cz, side), *q, R(C, u, 32, u + 16, 48), "east west" if side in ("east", "west") else "north south")
    p.box("cupola", (12, 61, -20), (36, 63, 4), roof, ALL)
    p.box("pomo", (22.4, 63, -9.6), (25.6, 64, -6.4), R(C, 48, 12, 64, 28), ALL)
    for k, (x, z) in enumerate(((1, 12.6), (44.6, 12.6), (1, -29.6 - 1.4), (44.6, -29.6 - 1.4))):
        for n, (y0, y1) in enumerate(((8, 16), (16, 32), (32, 48), (48, 56))):
            p.box("colonna_%d_%d" % (k, n), (x, y0, z), (x + 2.4, y1, z + 2.4), white, SIDES)
    # the rail on three sides: the fourth is where one goes up
    for cz in range(3):
        z = -cz * 16
        for k, x in enumerate((1.8, 45.4)):
            p.box("ringhiera_%d_%d" % (k, cz), (x, 8, z + (1 if cz == 2 else 0)), (x + 0.8, 17, z + (14 if cz == 0 else 16)), rail, "east west up")
    for cx in range(3):
        p.box("ringhiera_dietro_%d" % cx, (cx * 16 + (2 if cx == 0 else 0), 8, 14), (cx * 16 + (14 if cx == 2 else 16), 17, 14.8), rail, "north south up")
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(os.path.join(PACK, "models", "block", "festa"), ignore_errors=True)
    draft.OUT = os.path.join(PACK, "models", "block", "festa")
    pole()
    string()
    wheel()
    bandstand()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
