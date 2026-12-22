#!/usr/bin/env python3
"""
The street furniture drawn again [NC2-24, NC2-25] (docs/studi/NAPULICRAFT.md, section 4.3): what is round in the world is round here, an octagon of four boxes (tondo); wear is where the
water and the hands get, in patches of two pixels at least, never specks; lights and signs on a denser cut-out of their own. They take the place of the first ones, with the same names and
the same room: litter bin, cross of the chemist, post, bollard of the quay, anchor, concrete dome, pot of geraniums, creel, plait of garlic.

    python tools/gen_rifatti.py [name...]                  draws the textures and writes the drafts (.../block/arredi, .../block/strada)
    python tools/blockbench_mcp.py porta arredi name...    takes them through the MCP: project, checks, exports
"""
import math
import os
import sys

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_arredi_textures import shade as toned
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.SIZES.update({"ghisa": 64, "croce_led": 64, "gerani": 64, "nassa_rete": 64, "cemento_strada": 32, "aglio": 32})
SIDES = "north south east west"
TAN = math.tan(math.radians(22.5))


def shade(c, k):
    return toned(tuple(c[:3]) + (255,), k)


def tondo(p, name, cx, cz, r, y0, y1, side, top=None, bottom=None):
    """Something round standing up: two boxes crossed, and the same two turned by forty-five degrees, a hundredth lower so that their tops are not on one plane.

    @param side  the paint of the wall, from its left edge, or two of them, one side yes and one no; {@code top} the region of the disc seen from above, sixteen pixels with the middle in the middle
    """
    half = r * TAN
    for k, (dx, dz, turn) in enumerate(((r, half, 0), (half, r, 0), (r, half, 45), (half, r, 45))):
        lower = 0.01 if turn else 0
        across = dx if dx < dz else dz
        faces = ("east west" if dx > dz else "north south") + (" up" if top else "") + (" down" if bottom else "")
        other = {}
        wall = side[k // 2] if isinstance(side, tuple) else side
        for lid, face in ((top, "up"), (bottom, "down")):
            if lid:
                t, x, y = lid
                other[face] = R(t, x + 8 - dx, y + 8 - dz, x + 8 + dx, y + 8 + dz)
        p.box(name + "_%d" % k, (cx - dx, y0 + lower, cz - dz), (cx + dx, y1 - lower, cz + dz), wall, faces, other, turn=("y", turn, (cx, y0, cz)) if turn else None)
        assert across > 0


def smooth(s, x0, y0, x1, y1, colour, top=1.1, low=0.9, stains=(), spread=0.012):
    """A painted or cast surface: the light falls off slowly from above, some wide stains; {@code stains}: (x, y, w, h, how dark)."""
    c = hexc(colour)
    for y in range(y0, y1):
        k = top + (low - top) * (y - y0) / max(1, y1 - y0 - 1)
        for x in range(x0, x1):
            d = 1.0
            for sx, sy, w, h, dark in stains:
                if sx <= x - x0 < sx + w and sy <= y - y0 < sy + h:
                    d *= dark
            s.px(x, y, shade(c, k * d * (1 + s.rng.uniform(-spread, spread))))


def disc(s, x0, y0, colour, middle=1.16, edge=0.92, size=16):
    c = hexc(colour)
    for y in range(size):
        for x in range(size):
            far = math.hypot(x - size / 2 + 0.5, y - size / 2 + 0.5) / (size / 2)
            s.px(x0 + x, y0 + y, shade(c, middle + (edge - middle) * min(1, far)))


def textures():
    s = Sheet(64, 64, 7100)
    iron, rust = "#3D4248", hexc("#8A4B2A")
    smooth(s, 0, 0, 16, 32, iron, stains=((3, 6, 2, 9, 0.93), (10, 14, 3, 8, 1.07)))
    smooth(s, 16, 0, 32, 32, iron, stains=((4, 4, 2, 8, 0.93), (11, 10, 2, 9, 1.06)))
    disc(s, 32, 0, "#4A5058")
    smooth(s, 48, 0, 64, 16, "#33373C", 1.0, 0.86)
    green = "#2F5A45"
    c = hexc(green)
    for y in range(32, 48):  # the staves of the bin: lit edge, face, face, the dark between two
        for x in range(32):
            s.px(x, y, shade(c, (1.2, 1.0, 0.94, 0.52)[x % 4] * (1.05 - 0.012 * (y - 32))))
    smooth(s, 32, 32, 48, 48, green, 1.12, 0.9)
    smooth(s, 48, 32, 64, 48, "#16211C", 0.9, 1.1)
    smooth(s, 0, 48, 16, 64, "#C09A45", 1.18, 0.85)
    disc(s, 16, 48, green, 1.2, 0.95)
    disc(s, 32, 48, "#16211C", 0.8, 1.15)
    # iron eaten by the salt: only where the water stays, at the foot and under a collar, with an uneven edge
    for x in range(48, 64):
        up = 5 + round(1.6 * math.sin((x - 48) * 0.8) + 1.1 * math.sin((x - 48) * 0.37 + 1))
        for y in range(48, 64):
            t = 1 if y >= 64 - up else 0.5 if y >= 64 - up - 2 else 0
            i = hexc(iron)
            q = tuple(int(i[k] * (1 - t) + rust[k] * t) for k in range(3))
            s.px(x, y, shade(q, 1.05 - 0.012 * (y - 48)))
    s.save("ghisa")

    s = Sheet(64, 64, 7110)
    lit, mid, dark = hexc("#7CFFB0"), hexc("#25B35F"), hexc("#0E3B22")
    for y in range(44):  # the cross, rows of lights that follow its edge
        for x in range(44):
            arm = 15
            inside = 14 <= x < 30 or 14 <= y < 30
            if not inside:
                s.px(x, y, (0, 0, 0, 0))
                continue
            d = min(max(min(x - 14, 29 - x), -1 if not 14 <= x < 30 else 0) if 14 <= x < 30 and not 14 <= y < 30 else 99, max(min(y - 14, 29 - y), 0) if 14 <= y < 30 and not 14 <= x < 30 else 99,
                    x, 43 - x, y, 43 - y)
            if 14 <= x < 30 and 14 <= y < 30:  # the middle: the distance from the four inner corners
                d = min(d, min(max(abs(x - a), abs(y - b)) for a in (13.5, 30.5) for b in (13.5, 30.5)))
            d = int(d)
            s.px(x, y, hexc("#D9DEDC") if d == 0 else dark if d == 1 else (lit if (x + y) % 2 else mid) if d in (2, 3) else dark if d == 4 else lit if d in (5, 6) else mid)
            assert arm
    smooth(s, 44, 0, 64, 16, "#1E4A30", 1.1, 0.85)
    smooth(s, 44, 16, 64, 32, "#C9CDCF", 1.06, 0.88)
    smooth(s, 0, 44, 64, 64, "#23262A", 1.05, 0.9)
    s.save("croce_led")

    s = Sheet(64, 64, 7120)
    leaf, red = hexc("#4F8A3C"), hexc("#D23A35")
    def clump(cx, cy, r, colour, lift=1.0):
        for y in range(int(cy - r - 1), int(cy + r + 2)):
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                if 0 <= x < 40 and 0 <= y < 32 and math.hypot(x + 0.5 - cx, y + 0.5 - cy) <= r:
                    s.px(x, y, shade(colour, lift * (1.16 - 0.3 * (y - cy + r) / (2 * r))))
    for y in range(32):
        for x in range(40):
            s.px(x, y, (0, 0, 0, 0))
    for cx, cy, r, k in ((8, 24, 6, 0.8), (31, 24, 6, 0.82), (20, 25, 7, 0.78), (13, 20, 5.6, 0.95), (27, 20, 5.6, 0.97), (20, 17, 5.5, 1.05), (4.5, 27, 4, 0.92), (35.5, 27, 4, 0.92), (9, 15.5, 3.6, 1.06), (31, 15.5, 3.6, 1.08)):
        clump(cx, cy, r, leaf, k)
    for x, y0, y1 in ((10, 8, 14), (20, 5, 12), (30, 8, 14), (15, 9, 15), (26, 10, 16)):  # the stalks the umbels stand on
        for y in range(y0, y1):
            s.px(x, y, shade(hexc("#5E9A48"), 1))
    for cx, cy, r in ((10, 7, 3.6), (20, 4.4, 4), (30, 7, 3.6), (15, 10, 2.8), (26, 11, 2.8), (5, 17, 2.6), (35, 18, 2.6)):
        clump(cx, cy, r, red)
        for dx, dy in ((-1, -1), (1, 0)):  # two petals in the light
            s.px(int(cx + dx), int(cy + dy), shade(hexc("#F2766C"), 1))
    smooth(s, 40, 0, 56, 16, "#B9653F", 1.12, 0.86)
    smooth(s, 40, 16, 56, 24, "#C4704A", 1.14, 0.92)
    disc(s, 40, 24, "#C4704A", 1.0, 1.08)
    disc(s, 0, 32, "#4A3524", 0.95, 0.8)
    for x in range(40, 56):  # the damp at the foot of the clay
        for y in range(13, 16):
            s.px(x, y, shade(hexc("#9A5535"), 0.95))
    s.save("gerani")

    s = Sheet(64, 64, 7130)
    cord = hexc("#C8B07A")
    for y in range(32):  # the net: diamonds
        for x in range(32):
            on = (x + y) % 4 == 0 or (x - y) % 4 == 0
            s.px(x, y, shade(cord, 1.06 - 0.008 * y) if on else (0, 0, 0, 0))
    s.wood(32, 0, 64, 8, "#A98650", "x")
    disc(s, 32, 8, "#A98650", 1.0, 0.8)
    smooth(s, 48, 8, 64, 24, "#D96A2E", 1.16, 0.82)
    for y in range(8, 24):
        for x in range(48, 64):
            if 14 <= y < 17:
                s.px(x, y, hexc("#F1EADA"))
    disc(s, 48, 24, "#D96A2E", 1.12, 0.92)
    for y in range(32, 40):  # a rope: the lay of its strands
        for x in range(64):
            s.px(x, y, shade(hexc("#BFA468"), 1.12 if (x + y) % 4 == 0 else 0.8 if (x + y) % 4 == 3 else 0.98))
    for y in range(40, 56):
        for x in range(16):
            far = math.hypot(x - 7.5, y - 47.5)
            s.px(x, y, hexc("#1B1712") if far < 4.6 else shade(hexc("#A98650"), 1.0) if far < 8 else (0, 0, 0, 0))
    s.save("nassa_rete")

    s = Sheet(32, 32, 7140)
    smooth(s, 0, 0, 16, 16, "#B7B2A6", 1.08, 0.9, ((2, 9, 3, 7, 0.9), (9, 11, 4, 5, 0.92)))
    disc(s, 16, 0, "#BDB8AC", 1.08, 0.98)
    smooth(s, 0, 16, 32, 32, "#8E897E", 1.0, 0.85)
    s.save("cemento_strada")

    s = Sheet(32, 32, 7150)
    smooth(s, 0, 0, 16, 16, "#EFE8DA", 1.05, 0.9)
    for x in range(8, 16):  # the violet of its skin
        for y in range(16):
            s.px(x, y, shade(hexc("#B98AA6" if x % 2 == 0 else "#DCC3CF"), 1.08 - 0.015 * y))
    disc(s, 16, 0, "#EFE8DA", 0.9, 1.05)
    for y in range(16, 32):
        for x in range(16):  # the dry leaves plaited
            s.px(x, y, shade(hexc("#C9B27A"), (1.14, 1.02, 0.82, 0.96)[(x + (y if (y // 4) % 2 else -y)) % 4]))
    smooth(s, 16, 16, 32, 32, "#B7A06A", 1.05, 0.85)
    s.save("aglio")


# ------------------------------------------------------------------ the pieces, with their real measures: a pixel is six centimetres
def cestino():
    """The litter bin of the squares, of cast iron: forty-two centimetres across, eighty-six high, a lid on four little columns."""
    t = "ghisa"
    p = Piece("cestino_rifiuti", t, ao=False)
    staves, plain, gold, inside = R(t, 0, 32, 4, 40), R(t, 32, 32, 48, 48, True), R(t, 0, 48, 16, 64, True), R(t, 48, 32, 64, 48, True)
    lid, hole = (t, 16, 48), (t, 32, 48)
    tondo(p, "piede", 8, 8, 2.5, 0, 1, plain, lid)
    tondo(p, "corpo", 8, 8, 3.2, 1, 9.2, staves, hole, lid)
    tondo(p, "fascia", 8, 8, 3.34, 5.2, 5.9, gold)
    tondo(p, "bocca", 8, 8, 3.5, 9.2, 10.1, plain, None, lid)
    p.box("dentro", (5.8, 9.5, 5.8), (10.2, 9.6, 10.2), inside, "up")
    for k, (x, z) in enumerate(((5.7, 5.7), (10.3, 5.7), (5.7, 10.3), (10.3, 10.3))):
        p.box("colonnina_%d" % k, (x - 0.35, 10, z - 0.35), (x + 0.35, 12, z + 0.35), plain, SIDES)
    tondo(p, "coperchio", 8, 8, 3.6, 12, 12.7, plain, lid, lid)
    tondo(p, "cupola", 8, 8, 2.3, 12.7, 13.3, plain, lid)
    p.box("pomello", (7.5, 13.3, 7.5), (8.5, 13.9, 8.5), gold, SIDES + " up")
    p.write()


def croce():
    """The cross of the chemist on its bracket: seventy centimetres, rows of lights on the two sides."""
    t = "croce_led"
    p = Piece("croce_farmacia", t, ao=False)
    edge, steel, face = R(t, 44, 0, 64, 16, True), R(t, 44, 16, 64, 32, True), R(t, 0.15, 0.15, 43.85, 43.85)
    p.box("cassa_verticale", (7, 2.5, 6), (9, 13.5, 10), edge, "north south up down")
    p.box("cassa_sinistra", (7, 6, 2.5), (9, 10, 6), edge, "north up down")
    p.box("cassa_destra", (7, 6, 10), (9, 10, 13.5), edge, "south up down")
    p.box("luci_ovest", (6.98, 2.5, 2.5), (6.98, 13.5, 13.5), face, "west")
    p.box("luci_est", (9.02, 2.5, 2.5), (9.02, 13.5, 13.5), face, "east")
    p.box("braccetto", (7.5, 7.5, 13.5), (8.5, 8.5, 15.2), steel, "east west up down")
    p.box("piastra", (6.5, 5.8, 15.2), (9.5, 10.2, 16), steel, SIDES + " up down")
    p.write()


def paletto():
    """The post that keeps the cars off: ninety centimetres of cast iron, eleven across, a ring and a ball."""
    t = "ghisa"
    p = Piece("paletto", t, ao=False)
    iron, foot, lid = R(t, 0, 0, 16, 32, True), R(t, 48, 58, 64, 64, True), (t, 32, 0)
    tondo(p, "base", 8, 8, 1.4, 0, 1.2, foot, lid)
    tondo(p, "fusto", 8, 8, 0.95, 1.2, 11.4, iron)
    tondo(p, "anello", 8, 8, 1.25, 10.2, 10.9, iron, lid, lid)
    tondo(p, "collo", 8, 8, 0.7, 11.4, 12.2, iron)
    tondo(p, "sfera_bassa", 8, 8, 1.05, 12.2, 12.8, iron, None, lid)
    tondo(p, "sfera", 8, 8, 1.3, 12.8, 13.9, iron, lid, lid)
    tondo(p, "sfera_alta", 8, 8, 0.85, 13.9, 14.5, iron, lid)
    p.write()


def bitta():
    """The bollard of the quay: a mushroom of iron the ropes are thrown round, with the salt at its foot."""
    t = "ghisa"
    p = Piece("bitta", t, ao=False)
    iron, foot, dark, lid = R(t, 16, 0, 32, 32, True), R(t, 48, 48, 64, 64, True), R(t, 48, 0, 64, 16, True), (t, 32, 0)
    tondo(p, "piastra", 8, 8, 3.6, 0, 0.8, dark, lid)
    for k, a in enumerate((45, 135, 225, 315)):
        x, z = 8 + 2.95 * math.cos(math.radians(a)), 8 + 2.95 * math.sin(math.radians(a))
        p.box("bullone_%d" % k, (x - 0.4, 0.8, z - 0.4), (x + 0.4, 1.3, z + 0.4), iron, SIDES + " up")
    tondo(p, "fusto_basso", 8, 8, 2.35, 0.8, 3.2, R(t, 48, 60, 64, 64), None)
    tondo(p, "fusto", 8, 8, 2.1, 3.2, 5.2, iron)
    tondo(p, "gola", 8, 8, 2.6, 5.2, 5.8, iron, None, lid)
    tondo(p, "testa", 8, 8, 3.5, 5.8, 6.9, iron, lid, lid)
    tondo(p, "cupola", 8, 8, 2.7, 6.9, 7.5, iron, lid)
    tondo(p, "colmo", 8, 8, 1.5, 7.5, 7.9, iron, lid)
    assert foot
    p.write()


def ancora():
    """An old anchor laid on the quay: the shank, the stock across it, two arms with their flukes, a turn of rope in the ring."""
    t = "ghisa"
    p = Piece("ancora", t, "nassa_rete", ao=False)
    iron, worn, rope = R(t, 0, 0, 16, 32, True), R(t, 48, 48, 64, 64, True), R("nassa_rete", 0, 32, 64, 40, True)
    p.box("fuso", (7.1, 0.7, 1), (8.9, 2.3, 15.2), iron, ALL)
    p.box("ceppo", (1.8, 0.9, 13), (14.2, 2.1, 14.2), iron, ALL)
    for k, x in enumerate((1.2, 13.4)):
        p.box("pomo_%d" % k, (x, 0.6, 12.8), (x + 1.4, 2.4, 14.4), iron, ALL)
    for k, (x, a) in enumerate(((3.9, 38), (12.1, -38))):
        p.box("marra_%d" % k, (x - 4.1, 0.6, 1.6), (x + 4.1, 2.2, 3.4), worn, ALL, turn=("y", a, (x, 1, 2.5)))
        side = -1 if k == 0 else 1
        px, pz = x + side * 3.7 * math.cos(math.radians(38)), 2.5 + 3.7 * math.sin(math.radians(38))
        p.box("patta_%d" % k, (px - 1.5, 0.2, pz - 0.6), (px + 1.5, 2.8, pz + 2), worn, ALL, turn=("y", 45 * -side, (px, 1, pz)))
    p.box("corona", (6.6, 0.5, 0.2), (9.4, 2.3, 1.8), worn, ALL)
    for k, (a, b) in enumerate((((6.6, 0.6, 15.2), (7.2, 2.2, 17)), ((8.8, 0.6, 15.2), (9.4, 2.2, 17)), ((6.6, 0.6, 17), (9.4, 2.2, 17.6)))):
        p.box("cicala_%d" % k, a, b, iron, ALL)
    p.box("cima_0", (5.4, 0, 16.2), (10.6, 0.9, 17.3), rope, ALL, turn=("y", 12, (8, 0, 16.7)))
    p.box("cima_1", (9.6, 0, 14.8), (10.5, 0.8, 17.2), rope, ALL)
    p.write()


def panettone():
    """The concrete dome at the corner of a square: sixty-five centimetres across, forty high."""
    t = "cemento_strada"
    p = Piece("dissuasore", t, ao=False)
    side, foot, lid = R(t, 0, 0, 16, 16, True), R(t, 0, 16, 32, 32, True), (t, 16, 0)
    for k, (r, y0, y1) in enumerate(((5.2, 0, 1.3), (5, 1.3, 2.9), (4.4, 2.9, 4.3), (3.4, 4.3, 5.4), (2.1, 5.4, 6.2), (0.9, 6.2, 6.7))):
        tondo(p, "anello_%d" % k, 8, 8, r, y0, y1, foot if k == 0 else side, lid)
    p.write()


def vaso():
    """The pot of geraniums of every doorstep: a clay pot thirty-five across, the leaves in three crossed cut-outs with the umbels above."""
    t = "gerani"
    p = Piece("vaso_gerani", t, ao=False)
    clay, rim, plant = R(t, 40, 0, 56, 16, True), R(t, 40, 16, 56, 24, True), R(t, 0.3, 0.3, 39.7, 31.7)
    ring, soil = (t, 40, 24), (t, 0, 32)
    tondo(p, "fondo", 8, 8, 1.9, 0, 1.3, R(t, 40, 12, 56, 16), None, ring)
    tondo(p, "corpo", 8, 8, 2.35, 1.3, 3.8, clay, None, ring)
    tondo(p, "bordo", 8, 8, 2.9, 3.8, 5, rim, ring, ring)
    p.box("terra", (6, 4.7, 6), (10, 5.02, 10), R(t, 4, 36, 12, 44), "up")
    for k, a in enumerate((15, 75, 135)):
        p.box("pianta_%d" % k, (3.4, 3.9, 8), (12.6, 11.3, 8), plant, "north south", turn=("y", a, (8, 5, 8)))
    assert soil
    p.write()


def nassa():
    """The creel of the fishermen: hoops of cane, the net between them, the funnel it is entered by, a float with its white band."""
    t = "nassa_rete"
    p = Piece("nassa", t, ao=False)
    net, cane, hoop = R(t, 0, 0, 32, 32, True), R(t, 32, 0, 64, 8, True), (t, 32, 8)
    for k, (r, y) in enumerate(((3.9, 0), (4, 4.6), (3.6, 9))):
        tondo(p, "cerchio_%d" % k, 8, 8, r, y, y + 0.7, cane)
    for k, (r, y0, y1) in enumerate(((3.8, 0.7, 4.6), (3.6, 5.3, 9))):
        tondo(p, "rete_%d" % k, 8, 8, r, y0, y1, net)
    for k in range(8):  # the ribs
        a = math.radians(22.5 + 45 * k)
        x, z = 8 + 3.95 * math.cos(a), 8 + 3.95 * math.sin(a)
        p.box("costa_%d" % k, (x - 0.25, 0, z - 0.25), (x + 0.25, 9.6, z + 0.25), cane, SIDES + " up")
    p.box("fondo", (5.3, 0.2, 5.3), (10.7, 0.3, 10.7), net, "up down")
    p.box("cielo", (5.5, 9.5, 5.5), (10.5, 9.6, 10.5), net, "up down")
    tondo(p, "bocca", 8, 8, 1.5, 9, 10.2, cane, (t, 0, 40))
    tondo(p, "galleggiante", 13.4, 12.6, 1.2, 0, 2.4, R(t, 48, 8, 64, 24), (t, 48, 24))
    p.box("cima", (10.6, 0, 11.2), (13, 0.5, 11.7), R(t, 0, 32, 64, 40, True), SIDES + " up", turn=("y", -24, (12, 0, 11.4)))
    assert hoop
    p.write()


def aglio():
    """The plait of red garlic of Nubia that hangs by the door: the dry leaves plaited, nine heads."""
    t = "aglio"
    p = Piece("treccia_aglio", t, ao=False)
    head, violet, plait, lid = R(t, 0, 0, 8, 16, True), R(t, 8, 0, 10, 8), R(t, 0, 16, 16, 32, True), (t, 16, 0)
    p.box("treccia", (7, 3, 14.6), (9, 15, 15.8), plait, ALL)
    p.box("nodo", (6.7, 14.2, 14.4), (9.3, 15.2, 16), plait, ALL)
    places = [(6.2, 12, 14.4), (9.8, 11.4, 14.4), (7.9, 10.2, 13.9), (6, 9, 14.3), (10, 8.4, 14.3), (8.1, 7.2, 13.8), (6.2, 6, 14.3), (9.9, 5.4, 14.3), (7.9, 4.2, 13.9)]
    for k, (x, y, z) in enumerate(places):
        tondo(p, "testa_%d" % k, x, z, 1.2, y - 0.8, y + 0.3, (head, violet), lid, lid)
        p.box("spalla_%d" % k, (x - 0.7, y + 0.3, z - 0.7), (x + 0.7, y + 0.95, z + 0.7), violet, SIDES + " up", {"up": R(t, 23, 7, 25, 9)}, turn=("y", 22.5, (x, y, z)))
        p.box("gambo_%d" % k, (x - 0.3, y + 0.95, z - 0.3), (x + 0.3, y + 1.8, z + 0.3), plait, SIDES + " up")
    p.write()


MADE = {"arredi": {"cestino_rifiuti": cestino, "croce_farmacia": croce, "paletto": paletto, "bitta": bitta, "ancora": ancora, "vaso_gerani": vaso, "nassa": nassa}, "strada": {"dissuasore": panettone, "treccia_aglio": aglio}}

if __name__ == "__main__":
    textures()
    for folder, pieces in MADE.items():
        draft.OUT = os.path.join(PACK, "models", "block", folder)
        for name, make in pieces.items():
            if len(sys.argv) < 2 or name in sys.argv[1:]:
                make()
