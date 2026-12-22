#!/usr/bin/env python3
"""
The things of the winery and of the oil mill (phase 20 [PV-20, PV-21]): the weighbridge with its column, the steel tank, the bins of grapes, the crates of the harvest and of the olives,
the millstones, the press with its mats, the drums of new oil, the net under the trees, the boards. No firm, no brand. Round things are octagons (tondo of gen_rifatti).

    python tools/gen_filiere.py                    draws the textures and writes the drafts (.../block/filiere)
    python tools/blockbench_mcp.py porta filiere   takes them through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, NARROW, board, middle
from gen_rifatti import SIDES, disc, shade, smooth, tondo

draft.SIZES.update({"pesa": 64, "inox": 64, "cassone_plastica": 64, "uva_bianca": 32, "uva_nera": 32, "olive_raccolte": 32, "pietra_macina": 64, "pressa": 64, "rete_olive": 32, "insegna_cantina": (128, 64), "insegna_frantoio": (128, 64),
                    "legno_cassetta": 32, "faro_cortile": 32})


def berries(s, x0, y0, x1, y1, colours, leaf="#6B8C3A"):
    """A heap of small round things: each a lit pixel, a full one and a dark one, never the same twice in a row."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            k = (x * 7 + y * 13 + (x // 2) * 5 + (y // 2) * 3) % len(colours)
            c = hexc(colours[k])
            s.px(x, y, shade(c, 1.2 if (x + y) % 3 == 0 and y % 2 == 0 else 0.82 if (x * 3 + y) % 5 == 0 else 1.0))
    for x, y in ((x0 + 3, y0 + 4), (x0 + 11, y0 + 9), (x0 + 6, y0 + 13)):  # a leaf of two by three
        for dx in range(3):
            for dy in range(2):
                if x + dx < x1 and y + dy < y1:
                    s.px(x + dx, y + dy, shade(hexc(leaf), 1.1 - 0.15 * dy))


def lamp_texture():
    s = Sheet(32, 32, 7311)
    smooth(s, 0, 0, 4, 24, "#A9AEB4")
    smooth(s, 8, 0, 16, 8, "#E0B02E")
    smooth(s, 8, 8, 16, 12, "#3A3D42")
    for y in range(12):  # brightest in the middle, with the long bulb across
        for x in range(16):
            d = math.hypot((x - 7.5) / 8, (y - 5.5) / 6)
            s.px(16 + x, y, shade(hexc("#FFF6D2" if 4 <= y <= 7 and 3 <= x <= 12 else "#FBE7A6"), 1.05 - 0.22 * d))
    s.save("faro_cortile")


def textures():
    lamp_texture()
    s = Sheet(64, 64, 7300)
    smooth(s, 0, 0, 32, 32, "#6E757B", 1.04, 0.96)
    for y in range(0, 32):  # the chequer of the plate, in lozenges of two pixels
        for x in range(32):
            if (x // 2 + y // 2) % 4 == 0:
                s.px(x, y, shade(hexc("#8A9299"), 1.05))
    for y in range(32, 40):
        for x in range(64):
            s.px(x, y, hexc("#E8B62A") if (x + y) // 5 % 2 else hexc("#26282C"))
    smooth(s, 32, 0, 64, 32, "#D9DCDB", 1.08, 0.88)
    smooth(s, 0, 40, 32, 64, "#3A4046", 1.05, 0.9)
    for y in range(44, 56):  # the display: red figures on black
        for x in range(34, 62):
            s.px(x, y, hexc("#141416"))
    digits = {"1": ("010", "110", "010", "010", "111"), "2": ("111", "001", "111", "100", "111"), "4": ("101", "101", "111", "001", "001"), "0": ("111", "101", "101", "101", "111"), "k": ("100", "101", "110", "101", "101"), "g": ("111", "101", "111", "001", "111")}
    for n, ch in enumerate("1240kg"):
        for r, row in enumerate(digits[ch]):
            for c, on in enumerate(row):
                if on == "1":
                    s.px(35 + n * 4 + (2 if n > 3 else 0) + c, 47 + r, hexc("#FF5340"))
    s.save("pesa")

    s = Sheet(64, 64, 7310)
    steel = hexc("#C6CCD0")
    for y in range(48):  # brushed steel: the light in one broad band, a weld every sixteen
        for x in range(32):
            k = 1.0 + 0.10 * math.sin((x - 4) / 32 * math.pi * 2) + (-0.12 if y % 16 == 15 else 0.05 if y % 16 == 0 else 0)
            s.px(x, y, shade(steel, k * (1 + s.rng.uniform(-0.008, 0.008))))
    disc(s, 32, 0, "#C6CCD0", 1.12, 0.92)
    disc(s, 48, 0, "#8D959A", 1.0, 0.85)
    smooth(s, 32, 16, 64, 32, "#7F878C", 1.05, 0.88)
    smooth(s, 32, 32, 64, 48, "#A93B32", 1.1, 0.88)
    smooth(s, 0, 48, 64, 64, "#5A6166", 1.05, 0.9)
    s.save("inox")

    s = Sheet(64, 64, 7320)
    red = hexc("#B23A34")
    for y in range(32):  # moulded plastic with its ribs
        for x in range(64):
            rib = x % 8
            s.px(x, y, shade(red, (1.16 if rib == 0 else 0.8 if rib == 7 else 1.0) * (1.08 - 0.006 * y) * (1.1 if y < 2 else 0.82 if y > 29 else 1)))
    smooth(s, 0, 32, 64, 48, "#8E2C28", 1.0, 0.82)
    smooth(s, 0, 48, 64, 64, "#C24A42", 1.1, 0.95)
    s.save("cassone_plastica")

    for name, colours, seed in (("uva_bianca", ("#C9C862", "#B4B24A", "#DADA82", "#9DA041"), 7330), ("uva_nera", ("#4A2A4C", "#3A2140", "#6A3E62", "#2C1A34"), 7331), ("olive_raccolte", ("#7E8C3A", "#5E6E2E", "#4A3A3E", "#98A04C", "#39302F"), 7332)):
        s = Sheet(32, 32, seed)
        berries(s, 0, 0, 32, 32, colours, "#6B8C3A" if name != "olive_raccolte" else "#8E9A78")
        s.save(name)

    s = Sheet(32, 32, 7340)
    s.wood(0, 0, 32, 16, "#C9A871", "x")
    for x in range(32):
        for y in (4, 5, 10, 11):
            s.px(x, y, shade(hexc("#6A4F2C"), 0.9))
    s.wood(0, 16, 32, 32, "#B8945C", "x")
    s.save("legno_cassetta")

    s = Sheet(64, 64, 7350)
    grey = hexc("#A9A59B")
    for y in range(32):  # granite: broad cloudy patches, the furrows of the stone cut along it
        for x in range(32):
            cloud = 0.06 * math.sin(x * 0.55 + 1.3 * math.sin(y * 0.4)) + 0.05 * math.sin(y * 0.7 + x * 0.2)
            s.px(x, y, shade(grey, 1.0 + cloud - (0.16 if y % 8 == 7 else 0)))
    disc(s, 32, 0, "#ABA79D", 1.08, 0.94)
    for a in range(8):  # its rays
        for r in range(3, 8):
            x, y = 40 + r * math.cos(a * math.pi / 4 + 0.2), 8 + r * math.sin(a * math.pi / 4 + 0.2)
            s.px(int(x), int(y), shade(grey, 0.78))
    smooth(s, 48, 0, 64, 16, "#5E5A52", 1.0, 0.9)
    berries(s, 32, 16, 64, 32, ("#6A6232", "#544C2A", "#7C7440", "#463E26"), "#7E7A48")  # the paste
    smooth(s, 0, 32, 32, 48, "#4A4F54", 1.08, 0.88)
    s.wood(32, 32, 64, 48, "#7A5632", "x")
    s.save("pietra_macina")

    s = Sheet(64, 64, 7360)
    smooth(s, 0, 0, 16, 48, "#2F6B45", 1.12, 0.86)            # the frame, painted green
    smooth(s, 16, 0, 32, 32, "#BFC5C8", 1.1, 0.9)             # the piston
    for y in range(32, 48):                                    # the mats one on the other
        for x in range(16, 48):
            s.px(x, y, shade(hexc("#8C7A44" if y % 3 else "#5A4E2A"), 1.06 - 0.02 * (x % 5)))
    disc(s, 32, 0, "#8C7A44", 1.05, 0.85)
    smooth(s, 48, 0, 64, 16, "#C9A93A", 1.12, 0.9)             # the oil
    smooth(s, 32, 16, 64, 32, "#3A4046", 1.05, 0.9)
    s.save("pressa")

    s = Sheet(32, 32, 7370)
    for y in range(32):
        for x in range(32):
            on = x % 3 == 0 or y % 3 == 0
            s.px(x, y, shade(hexc("#4E8A4A"), 1.05 if (x + y) % 2 else 0.9) if on else (0, 0, 0, 0))
    for x, y in ((4, 6), (11, 3), (18, 9), (25, 5), (7, 15), (14, 19), (22, 17), (28, 24), (10, 27), (19, 26), (3, 23), (26, 13)):
        s.px(x, y, hexc("#4A3A3E"))
        s.px(x + 1, y, hexc("#7E8C3A"))
    s.save("rete_olive")

    def winery(d):
        d.rounded_rectangle((0, 0, 479, 207), 10, fill="#5E1F2E")
        d.rounded_rectangle((8, 8, 471, 199), 8, outline="#E9D8A6", width=5)
        middle(d, (8, 12, 471, 96), "CANTINA SOCIALE", BOLD, 50, "#F6EBCB")
        d.line((60, 104, 419, 104), fill="#E9D8A6", width=3)
        middle(d, (8, 104, 471, 152), "conferimento uve", HAND, 36, "#F6EBCB")
        middle(d, (8, 150, 471, 194), "pesa  >  campione  >  scarico", NARROW, 28, "#E9D8A6")
    board("insegna_cantina", winery, 7380, 0.03, "#7E3A46", (128, 64))

    def mill(d):
        d.rounded_rectangle((0, 0, 479, 207), 10, fill="#3E5A34")
        d.rounded_rectangle((8, 8, 471, 199), 8, outline="#E6DFA0", width=5)
        middle(d, (8, 12, 471, 96), "FRANTOIO", BOLD, 64, "#F4F0CF")
        d.line((60, 104, 419, 104), fill="#E6DFA0", width=3)
        middle(d, (8, 104, 471, 152), "molitura olive", HAND, 38, "#F4F0CF")
        middle(d, (8, 150, 471, 194), "aperto fino a notte", NARROW, 30, "#E6DFA0")
    board("insegna_frantoio", mill, 7390, 0.03, "#5A7450", (128, 64))


# ------------------------------------------------------------------ the pieces; a pixel is six centimetres
def weighbridge():
    """The plate of the weighbridge: three metres by four, a hand's breadth above the ground, with its black and yellow edges."""
    t = "pesa"
    p = Piece("pesa_ponte", t, ao=False)
    plate, edge, side = R(t, 0, 0, 32, 32, True), R(t, 0, 32, 64, 40), R(t, 0, 40, 32, 64, True)
    for cx in range(3):
        for cz in range(4):
            x, z = cx * 16, -cz * 16
            faces = "up" + (" west" if cx == 0 else "") + (" east" if cx == 2 else "") + (" south" if cz == 0 else "") + (" north" if cz == 3 else "")
            p.box("piano_%d%d" % (cx, cz), (x + (1 if cx == 0 else 0), 0, z + (0 if cz < 3 else 1)), (x + (15 if cx == 2 else 16), 1.6, z + (15 if cz == 0 else 16)), plate, faces, {s: side for s in ("west", "east", "north", "south")})
        for cz, z in ((0, 13), (3, -47)):
            p.box("bordo_%d%d" % (cx, cz), (cx * 16 + (1 if cx == 0 else 0), 1.62, z), (cx * 16 + (15 if cx == 2 else 16), 1.64, z + 2), edge, "up")
    p.write()


def column():
    """The column beside it: the figures in red, the slot of the ticket, a hood against the sun."""
    t = "pesa"
    p = Piece("colonnina_pesa", t, ao=False)
    case, dark, figures = R(t, 32, 0, 64, 32, True), R(t, 0, 40, 32, 64, True), R(t, 34, 44, 62, 56)
    p.box("piede", (4.5, 0, 4.5), (11.5, 1, 11.5), dark, ALL)
    p.box("fusto", (6, 1, 6.4), (10, 17, 9.6), case, SIDES)
    p.box("testa", (2.4, 17, 5), (13.6, 25, 10.4), case, ALL)
    p.box("cifre", (3.4, 19.4, 4.98), (12.6, 23.6, 4.98), figures, "north")
    p.box("visiera", (2, 25, 2.6), (14, 25.8, 10.8), dark, ALL)
    p.box("fessura", (6.4, 13, 6.3), (9.6, 13.8, 6.4), dark, "north up down")
    p.box("biglietto", (6.8, 11.6, 6.1), (9.2, 13.4, 6.2), R(t, 34, 2, 44, 10), "north south", turn=("x", 8, (8, 13.4, 6.2)))
    p.write()


def tank():
    """A tank of steel for the must: a metre and three quarters across, near four high, on its feet, with the hatch, the ladder and the tap."""
    t = "inox"
    p = Piece("tino_inox", t, ao=False)
    wall, grey, tap, foot = R(t, 0, 0, 32, 16), R(t, 32, 16, 64, 32, True), R(t, 32, 32, 64, 48, True), R(t, 0, 48, 64, 64, True)
    lid, dark = (t, 32, 0), (t, 48, 0)
    for k, a in enumerate((45, 135, 225, 315)):
        x, z = 16 + 10.5 * math.cos(math.radians(a)), 10.5 * math.sin(math.radians(a))
        p.box("piede_%d" % k, (x - 1, 0, z - 1), (x + 1, 6, z + 1), foot, SIDES)
    wide = 13.6
    half = wide * math.tan(math.radians(22.5))
    for n, (y0, y1) in enumerate(((6, 20), (20, 36), (36, 52))):  # the wall in three rings, each of eight sides
        for k, (dx, dz, turn) in enumerate(((wide, half, 0), (half, wide, 0), (wide, half, 45), (half, wide, 45))):
            p.box("anello_%d_%d" % (n, k), (16 - dx, y0, -dz), (16 + dx, y1 - (0.01 if turn else 0), dz), wall, ("east west" if dx > dz else "north south") + (" down" if n == 0 else ""), {"down": grey},
                  turn=("y", turn, (16, y0, 0)) if turn else None)
        p.box("cerchio_%d" % n, (16 - half, y1 - 1, -wide - 0.3), (16 + half, y1 - 0.2, wide + 0.3), grey, "north south")
    for k, (r, y0, y1) in enumerate(((12.6, 52, 54), (8.6, 54, 56), (4, 56, 57.6))):
        half2 = r * math.tan(math.radians(22.5))
        for q, (dx, dz, turn) in enumerate(((r, half2, 0), (half2, r, 0), (r, half2, 45), (half2, r, 45))):
            p.box("cono_%d_%d" % (k, q), (16 - dx, y0, -dz), (16 + dx, y1 - (0.01 if turn else 0), dz), grey, ("east west" if dx > dz else "north south") + " up", {"up": R(t, 32, 0, 48, 16)}, turn=("y", turn, (16, y0, 0)) if turn else None)
    tondo(p, "portello", 16, 0, 2.4, 57.4, 59, grey, lid)
    p.box("bocca", (12.6, 8, -14.4), (19.4, 14.8, -13.7), grey, ALL)
    p.box("volantino", (15, 10.4, -15.2), (17, 12.4, -14.4), tap, ALL)
    p.box("rubinetto", (22.4, 7, -13), (23.8, 8.4, -10.4), tap, ALL)
    for k, x in enumerate((4.6, 9)):
        p.box("scala_%d" % k, (x, 2, -14.9), (x + 0.8, 18, -14.1), foot, SIDES)
        p.box("scala_su_%d" % k, (x, 18, -14.9), (x + 0.8, 36, -14.1), foot, SIDES)
        p.box("scala_cima_%d" % k, (x, 36, -14.9), (x + 0.8, 54, -14.1), foot, SIDES + " up")
    for k in range(12):
        p.box("piolo_%d" % k, (5.4, 4 + k * 4.2, -14.8), (9, 4.8 + k * 4.2, -14.2), foot, "north south up down")
    assert dark
    p.write()


def bin_():
    """The big bin the grapes travel in, of red plastic, with the forks' room under it."""
    t = "cassone_plastica"
    p = Piece("cassone_uva", t, "uva_bianca", ao=False)
    wall, foot, rim, grapes = R(t, 0, 0, 64, 32), R(t, 0, 32, 64, 48, True), R(t, 0, 48, 64, 64, True), R("uva_bianca", 0, 0, 32, 32, True)
    for k, x in enumerate((1.4, 13.6, 25.6)):
        p.box("slitta_%d" % k, (x, 0, 1), (x + 5, 2.6, 15), foot, ALL)
    for n, (x0, x1) in enumerate(((1, 16), (16, 31))):
        p.box("fianco_%d" % n, (x0, 2.6, 0.6), (x1, 13, 15.4), wall, "north south down" + (" west" if n == 0 else " east"), {"west": R(t, 0, 0, 32, 32), "east": R(t, 0, 0, 32, 32), "down": foot})
        p.box("orlo_n_%d" % n, (x0 - (0.4 if n == 0 else 0), 13, 0.2), (x1 + (0.4 if n else 0), 14.2, 1.6), rim, "north south up")
        p.box("orlo_s_%d" % n, (x0 - (0.4 if n == 0 else 0), 13, 14.4), (x1 + (0.4 if n else 0), 14.2, 15.8), rim, "north south up")
        p.box("uva_%d" % n, (x0 + (1 if n == 0 else 0), 12.4, 1.6), (x1 - (1 if n else 0), 13.9, 14.4), grapes, "up")
    p.box("orlo_o", (0.6, 13, 1.6), (2, 14.2, 14.4), rim, "east west up")
    p.box("orlo_e", (30, 13, 1.6), (31.4, 14.2, 14.4), rim, "east west up")
    for k, (x, z, a) in enumerate(((7, 6, 20), (13, 9.6, -30), (20, 5.6, 40), (25.4, 9.4, 10))):  # some bunches over the rest
        p.box("grappolo_%d" % k, (x - 2, 13.8, z - 1.4), (x + 2, 15.4, z + 1.4), grapes, SIDES + " up", turn=("y", a, (x, 14, z)))
    p.write()


def crate(name, what, heap):
    """The small crate one fills walking along the row."""
    t = "legno_cassetta"
    p = Piece(name, t, what, ao=False)
    slats, plain, inside = R(t, 0, 0, 32, 16), R(t, 0, 16, 32, 32, True), R(what, 0, 0, 32, 32, True)
    p.box("fondo", (2, 0, 3), (14, 0.8, 13), plain, ALL)
    p.box("davanti", (1.6, 0.4, 2.6), (14.4, 6.4, 3.4), slats, ALL)
    p.box("dietro", (1.6, 0.4, 12.6), (14.4, 6.4, 13.4), slats, ALL)
    p.box("destra", (1.6, 0.4, 3.4), (2.4, 6.4, 12.6), slats, "east west up")
    p.box("sinistra", (13.6, 0.4, 3.4), (14.4, 6.4, 12.6), slats, "east west up")
    for k, (x, z) in enumerate(((2.4, 3.4), (12.6, 3.4), (2.4, 11.6), (12.6, 11.6))):
        p.box("cantone_%d" % k, (x, 0.8, z), (x + 1, 7.4, z + 1), plain, SIDES + " up")
    p.box("dentro", (2.4, 5.2, 3.4), (13.6, 5.9, 12.6), inside, "up")
    for k, (x, z, r, h) in enumerate(heap):
        p.box("mucchio_%d" % k, (x - r, 5.6, z - r * 0.8), (x + r, 5.9 + h, z + r * 0.8), inside, SIDES + " up", turn=("y", 17 * (k * 2 - 1), (x, 6, z)))
    p.write()


def millstones():
    """The mill of the olives: a basin of granite two metres across, two stones on edge that go round a post, the green paste under them."""
    t = "pietra_macina"
    p = Piece("macina_frantoio", t, ao=False)
    stone, iron, wood, paste = R(t, 0, 0, 32, 32, True), R(t, 0, 32, 32, 48, True), R(t, 32, 32, 64, 48, True), R(t, 32, 16, 64, 32, True)
    lid = (t, 32, 0)
    for k, (r, y0, y1) in enumerate(((14.6, 0, 3), (13.6, 3, 7))):
        half = r * math.tan(math.radians(22.5))
        for q, (dx, dz, turn) in enumerate(((r, half, 0), (half, r, 0), (r, half, 45), (half, r, 45))):
            p.box("vasca_%d_%d" % (k, q), (16 - dx, y0, -dz), (16 + dx, y1 - (0.01 if turn else 0), dz), stone, ("east west" if dx > dz else "north south") + " up", turn=("y", turn, (16, y0, 0)) if turn else None)
    p.box("pasta", (7, 7, -9), (25, 7.5, 9), paste, "up")
    p.box("pasta_b", (7, 7, -9), (25, 7.4, 9), paste, "up", turn=("y", 45, (16, 7, 0)))
    r = 7.4
    half = r * math.tan(math.radians(22.5))
    for s, x in ((-1, 8.4), (1, 23.6)):  # the two stones, standing, round an axle that runs east and west
        for q, (dy, dz, turn) in enumerate(((r, half, 0), (half, r, 0), (r, half, 45), (half, r, 45))):
            thin = 0.01 if turn else 0
            p.box("mola_%d_%d" % (s + 1, q), (x - 2.4 + thin, 14.8 - dy, -dz), (x + 2.4 - thin, 14.8 + dy, dz), stone, ("up down" if dy > dz else "north south") + " east west", {"east": R(t, 32 + 8 - dz, 8 - dy, 32 + 8 + dz, 8 + dy), "west": R(t, 32 + 8 - dz, 8 - dy, 32 + 8 + dz, 8 + dy)},
                  turn=("x", turn, (x, 14.8, 0)) if turn else None)
    p.box("asse", (4.6, 14, -0.8), (27.4, 15.6, 0.8), iron, ALL)
    p.box("palo", (14.8, 7, -1.2), (17.2, 28, 1.2), wood, SIDES + " up")
    p.box("raschietto", (11, 8, 5), (21, 9, 6), iron, ALL, turn=("y", 28, (16, 8, 0)))
    assert lid
    p.write()


def press():
    """The press: a green frame, the piston, the stack of mats with the paste between them, the oil that runs into the tray."""
    t = "pressa"
    p = Piece("pressa_frantoio", t, ao=False)
    frame, piston, mats, oil, dark = R(t, 0, 0, 16, 48, True), R(t, 16, 0, 32, 32, True), R(t, 16, 32, 48, 48, True), R(t, 48, 0, 64, 16, True), R(t, 32, 16, 64, 32, True)
    p.box("base", (1, 0, 2), (15, 3, 14), frame, ALL)
    for k, x in enumerate((1, 12.6)):
        p.box("montante_%d_a" % k, (x, 3, 6.4), (x + 2.4, 24, 9.6), frame, SIDES)
        p.box("montante_%d_b" % k, (x, 24, 6.4), (x + 2.4, 41, 9.6), frame, SIDES)
    p.box("traversa", (0.6, 41, 5), (15.4, 46, 11), frame, ALL)
    p.box("vassoio", (2.6, 3, 2.6), (13.4, 4.4, 13.4), dark, ALL)
    p.box("olio", (3.2, 4.4, 3.2), (12.8, 4.5, 12.8), oil, "up")
    p.box("beccuccio", (7, 2.6, 0.6), (9, 3.8, 2.6), oil, ALL)
    for n, (y0, y1) in enumerate(((4.4, 14), (14, 24))):
        tondo(p, "fiscoli_%d" % n, 8, 8, 4.2, y0, y1, mats, (t, 32, 0))
    tondo(p, "piatto", 8, 8, 4.3, 24, 25.6, dark, (t, 32, 0))
    tondo(p, "pistone", 8, 8, 2, 25.6, 41, piston)
    p.box("manometro", (6.6, 42.4, 4.6), (9.4, 45, 5), R(t, 18, 2, 26, 10), "north")
    p.write()


def drum():
    """The steel drum of the new oil on its stool, with the tap and the bowl under it."""
    t = "inox"
    p = Piece("fusto_olio", t, "legno_cassetta", "pressa", ao=False)
    wall, grey, tap, wood = R(t, 0, 0, 32, 16), R(t, 32, 16, 64, 32, True), R(t, 32, 32, 64, 48, True), R("legno_cassetta", 0, 16, 32, 32, True)
    for k, (x, z) in enumerate(((3, 3), (11.6, 3), (3, 11.6), (11.6, 11.6))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.4, 6, z + 1.4), wood, SIDES)
    p.box("sgabello", (2.4, 6, 2.4), (13.6, 7.2, 13.6), wood, ALL)
    tondo(p, "fusto", 8, 8, 4.6, 7.2, 19, wall, (t, 32, 0))
    tondo(p, "cerchio", 8, 8, 4.75, 12.4, 13.2, grey)
    tondo(p, "tappo", 8, 8, 2, 19, 20.2, grey, (t, 48, 0))
    p.box("rubinetto", (7.4, 8.6, 1.8), (8.6, 9.8, 3.6), tap, ALL)
    p.box("leva", (7.7, 9.8, 1.8), (8.3, 11, 2.4), tap, ALL)
    tondo(p, "ciotola", 8, 1.6, 1.8, 0, 1.6, grey, None, (t, 48, 0))
    p.box("olio", (6.9, 1.5, 0.5), (9.1, 1.62, 2.7), R("pressa", 48, 0, 64, 16, True), "up")
    p.write()


def net():
    """The net spread under an olive tree, with what the poles have brought down."""
    t = "rete_olive"
    p = Piece(t, t, ao=False)
    for cx in range(3):
        for cz in range(3):
            up = 0.3 + 0.25 * ((cx * 2 + cz) % 3)
            p.box("telo_%d%d" % (cx, cz), (cx * 16, up, -cz * 16), (cx * 16 + 16, up + 0.02, 16 - cz * 16), R(t, 0, 0, 32, 32), "up down")
    p.write()


def lamp():
    """The light one works by at night: two square lamps on a stand with four feet, the cable down the pole."""
    p = Piece("faro_cortile", "faro_cortile", ao=False)
    steel, yellow, dark, glass = R("faro_cortile", 0, 0, 4, 24, True), R("faro_cortile", 8, 0, 16, 8, True), R("faro_cortile", 8, 8, 16, 12, True), R("faro_cortile", 16, 0, 32, 12)
    p.box("piede_a", (1, 0, 7.4), (15, 1.2, 8.6), yellow, ALL)
    p.box("piede_b", (7.4, 0, 1), (8.6, 1.21, 15), yellow, ALL)
    p.box("mozzo", (6.6, 1.2, 6.6), (9.4, 3.4, 9.4), dark, ALL)
    p.box("asta_a", (7.4, 3.4, 7.4), (8.6, 16, 8.6), steel, SIDES)
    p.box("asta_b", (7.4, 16, 7.4), (8.6, 27, 8.6), steel, SIDES)
    p.box("traversa", (0.6, 27, 7.5), (15.4, 28, 8.5), yellow, ALL)
    for k, x in enumerate((0.8, 8.6)):
        p.box("faro_%d" % k, (x, 23, 5.2), (x + 6.6, 27.8, 7.3), dark, ALL, {"north": glass})
        p.box("griglia_%d" % k, (x + 3, 22.9, 4.95), (x + 3.6, 27.9, 5.15), yellow, ALL)
    p.write()


def signs():
    for name in ("insegna_cantina", "insegna_frantoio"):
        p = Piece(name, name, ao=False)
        back = R(name, 0, 54, 120, 64, True)
        for k, x in enumerate((3, 27.6)):
            p.box("palo_%d_a" % k, (x, 0, 7.4), (x + 1.4, 16, 8.8), back, SIDES)
            p.box("palo_%d_b" % k, (x, 16, 7.4), (x + 1.4, 30, 8.8), back, SIDES + " up")
        for k in range(2):
            p.box("tavola_%d" % k, (1 + k * 15, 16.4, 6.7), (16 + k * 15, 29.4, 7.4), R(name, 60 - k * 60, 0, 120 - k * 60, 52), "north south up down" + (" west" if k == 0 else " east"), {s: back for s in ("south", "up", "down", "west", "east")})
        p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT if draft.OUT.endswith("filiere") else os.path.join(PACK, "models", "block", "filiere"), ignore_errors=True)
    draft.OUT = os.path.join(PACK, "models", "block", "filiere")
    weighbridge()
    column()
    tank()
    bin_()
    crate("cassetta_vendemmia", "uva_bianca", ((5.6, 6.4, 2.4, 1.6), (10.2, 9.4, 2.6, 1.8)))
    crate("cassetta_olive", "olive_raccolte", ((6, 9, 2.8, 1.2), (10.4, 6.6, 2.4, 0.9)))
    millstones()
    press()
    drum()
    net()
    signs()
    lamp()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
