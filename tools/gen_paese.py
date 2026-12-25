#!/usr/bin/env python3
"""
What a town that empties leaves in its streets, and what one that starts again puts there (phase 20 [PV-16, PV-17, PV-29]): the boards on the walls (for sale, to let, shut until
Easter, a house for one euro), the planks nailed across a door and a window, the weeds at the foot of a wall, the letter-box nobody empties, the rubble of an old house, the skip it
goes into, the lime and the tiles of the works, the sheet the parents hang on the fence of the school. No firm, no telephone number that can be read. Textures and first drafts
as tools/gen_protezione.py does; drawn facing north, who comes at z = 0, the wall at z = 16.

    python tools/gen_paese.py                    draws the textures and writes the draft (.../block/paese)
    python tools/blockbench_mcp.py porta paese   takes it through the MCP: project, checks, exports
"""
import math
import os
import shutil

from PIL import Image, ImageDraw, ImageFilter, ImageFont

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_arredi_textures import shade as toned
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "paese")
CARTELLI = ("vendesi", "vendo", "affittasi", "riapre", "liquidazione", "prossima", "inaugura")
EURO = ("libera", "assegnata")
ERBE = ("parietaria", "gramigna", "cappero")
draft.SIZES.update({**{"cartello_casa_" + k: 64 for k in CARTELLI}, **{"cartello_euro_" + k: 64 for k in EURO}, **{"erbacce_" + k: 32 for k in ERBE},
                    "assi_grezze": 64, "posta_piena": 32, "macerie": 64, "cassone_macerie": 64, "calce_e_tegole": 64, "striscione_scuola": (128, 64)})
SIDES = "north south east west"
FONTS = "C:/Windows/Fonts/"
BOLD, NARROW, HAND, MARKER = "arialbd.ttf", "ARIALNB.TTF", "segoeprb.ttf", "Inkfree.ttf"


def shade(c, k):
    return toned(tuple(c[:3]) + (255,), k)


def font(name, size):
    return ImageFont.truetype(FONTS + name, size)


def middle(d, box, text, name, size, fill):
    d.text(((box[0] + box[2]) / 2, (box[1] + box[3]) / 2), text, fill=fill, font=font(name, size), anchor="mm")


def board(name, draw, seed, wear=0.05, edge="#8A8780", size=(64, 64), rust=()):
    """A sheet drawn four times as large, then made smaller; the sun and the rain on it; the back in the last rows."""
    w, h = size
    big = Image.new("RGBA", (w * 4, h * 4))
    draw(ImageDraw.Draw(big))
    small = big.resize(size, Image.BOX)
    s = Sheet(w, h, seed)
    e = hexc(edge)
    for y in range(h):
        for x in range(w):
            r, g, b, a = small.getpixel((x, y))
            if a > 127:
                # what hangs outside for years: paler above, a little dirt running down
                k = 1 + s.rng.uniform(-wear, wear) + (0.05 if y < 6 else 0) - (0.08 if (x * 7) % 23 < 2 and y > 8 else 0)
                s.px(x, y, shade((r, g, b), k))
            elif y >= h - 10:
                s.px(x, y, shade(e, 1 + s.rng.uniform(-0.05, 0.05)))
            else:
                s.px(x, y, (0, 0, 0, 0))
    for x, y0, y1 in rust:  # the rust of the nails
        for y in range(y0, y1):
            r, g, b = hexc("#8A4A24")[:3]
            q = small.getpixel((x, y))
            t = 0.55 * (1 - (y - y0) / (y1 - y0))
            s.px(x, y, tuple(int(q[i] * (1 - t) + (r, g, b)[i] * t) for i in range(3)))
    s.save(name)


def scribble(d, x0, y, x1, fill, high=10, seed=3):
    """A line of writing nobody can read: small strokes, some taller."""
    x, k = x0, seed
    while x < x1 - 4:
        k = (k * 73 + 41) % 101
        w = 5 + k % 6
        up = high if k % 4 == 0 else high * 0.62
        d.rectangle((x, y + high - up, min(x1, x + w), y + high), fill=fill)
        x += w + (4 if k % 5 else 11)


def textures():
    def sale(d):  # the board of an agency: red, white letters, the strip with the number bleached by the sun
        d.rounded_rectangle((0, 0, 207, 143), 6, fill="#C2201F")
        d.rounded_rectangle((6, 6, 201, 137), 4, outline="#F1E9DD", width=4)
        middle(d, (8, 14, 199, 84), "VENDESI", BOLD, 38, "#FBF6EC")
        d.rectangle((18, 88, 189, 126), fill="#F1E9DD")
        scribble(d, 28, 100, 182, "#9A6A62", 14, 7)
    board("cartello_casa_vendesi", sale, 6201, rust=((4, 3, 20), (47, 3, 16)))

    def by_hand(d):  # a piece of a cardboard box, a marker
        d.rectangle((0, 0, 207, 143), fill="#B98D5C")
        for x in range(4, 208, 12):
            d.line((x, 0, x, 143), fill="#AE8252", width=3)
        d.polygon([(0, 0), (12, 0), (0, 14)], fill=(0, 0, 0, 0))
        d.polygon([(207, 143), (190, 143), (207, 122)], fill=(0, 0, 0, 0))
        middle(d, (0, 2, 207, 84), "VENDO", HAND, 54, "#26221F")
        middle(d, (0, 78, 207, 112), "ore pasti", HAND, 26, "#26221F")
        scribble(d, 34, 116, 176, "#4A423A", 12, 5)
    board("cartello_casa_vendo", by_hand, 6202, 0.06, "#A37A4C")

    def to_let(d):  # the yellow board of a shop to let
        d.rectangle((0, 0, 207, 143), fill="#1E1E20")
        d.rectangle((6, 6, 201, 137), fill="#EFC21E")
        middle(d, (6, 10, 201, 66), "AFFITTASI", NARROW, 43, "#1E1E20")
        middle(d, (6, 62, 201, 96), "locale", BOLD, 28, "#1E1E20")
        scribble(d, 30, 106, 180, "#4A3E12", 14, 9)
    board("cartello_casa_affittasi", to_let, 6203, rust=((3, 3, 18), (48, 3, 22)))

    def season(d):  # a shop of the sea in winter: a sheet in a plastic folder, a sun drawn by a child
        d.rectangle((0, 0, 207, 143), fill="#F4F1E6")
        d.rectangle((0, 0, 207, 46), fill="#2F7FB0")
        middle(d, (0, 2, 160, 46), "CHIUSO", BOLD, 34, "#FBFAF4")
        d.ellipse((166, 8, 196, 38), fill="#F2C230")
        middle(d, (0, 50, 207, 90), "si riapre", HAND, 30, "#23405A")
        middle(d, (0, 88, 207, 130), "a Pasqua!", HAND, 32, "#C23A2C")
    board("cartello_casa_riapre", season, 6204, 0.03, "#D8D5CA")

    def clearance(d):  # a shop that shuts for good (phase 22 [CO-49]): red on yellow, as they all are
        d.rectangle((0, 0, 207, 143), fill="#F6D32B")
        d.rectangle((0, 0, 207, 40), fill="#C8231E")
        middle(d, (0, 2, 207, 40), "SI CHIUDE", BOLD, 30, "#FBF4D8")
        middle(d, (0, 44, 207, 84), "liquidazione", NARROW, 34, "#C8231E")
        middle(d, (0, 80, 207, 134), "TOTALE", BOLD, 46, "#1E1E20")
    board("cartello_casa_liquidazione", clearance, 6205, 0.03, "#D9B923")

    def soon(d):  # the paper on the shutter of who is about to open
        d.rectangle((0, 0, 207, 143), fill="#E9E4D6")
        for x in range(0, 208, 26):
            d.line((x, 0, x - 40, 143), fill="#E0DACA", width=6)
        middle(d, (0, 8, 207, 62), "prossima", HAND, 40, "#2F6B4A")
        middle(d, (0, 54, 207, 112), "apertura", HAND, 44, "#2F6B4A")
        d.line((40, 122, 168, 116), fill="#C8231E", width=5)
    board("cartello_casa_prossima", soon, 6206, 0.03, "#CFC9BA")

    def opened(d):  # the first days: a wreath of flags round the word
        d.rectangle((0, 0, 207, 143), fill="#FBF8EE")
        for k in range(9):
            c = ("#C8231E", "#2F7FB0", "#F2C230", "#3F8552")[k % 4]
            d.polygon([(4 + k * 23, 0), (24 + k * 23, 0), (14 + k * 23, 26)], fill=c)
        middle(d, (0, 30, 207, 82), "NUOVA", BOLD, 46, "#C8231E")
        middle(d, (0, 78, 207, 134), "APERTURA", BOLD, 34, "#23405A")
    board("cartello_casa_inaugura", opened, 6207, 0.02, "#D9D5C8")

    def euro(kind):
        def draw(d):  # the board of the comune: the blue band, the little house, the price
            d.rounded_rectangle((0, 0, 243, 207), 8, fill="#F3F0E6")
            d.rectangle((0, 0, 243, 38), fill="#24508C")
            middle(d, (0, 0, 243, 38), "COMUNE", BOLD, 27, "#F7F5EE")
            d.polygon([(18, 108), (52, 76), (86, 108)], fill="#B5482E")  # the roof
            d.rectangle((26, 108, 78, 152), fill="#E2C48E")
            d.rectangle((44, 122, 60, 152), fill="#5A3B22")
            if kind == "libera":
                d.rectangle((32, 114, 40, 126), fill="#3A3A3E")
                d.rectangle((64, 114, 72, 126), fill="#3A3A3E")
                middle(d, (92, 44, 240, 84), "CASA A", NARROW, 38, "#23262B")
                middle(d, (92, 82, 240, 156), "1 €", BOLD, 72, "#B8241E")
                d.rectangle((14, 166, 229, 196), fill="#24508C")
                middle(d, (14, 165, 229, 196), "bando in Comune", NARROW, 25, "#F7F5EE")
            else:
                d.rectangle((32, 114, 40, 126), fill="#8FC7DE")
                d.rectangle((64, 114, 72, 126), fill="#8FC7DE")
                middle(d, (92, 48, 240, 96), "CASA", NARROW, 44, "#23262B")
                middle(d, (92, 94, 240, 140), "ASSEGNATA", NARROW, 32, "#2E7D4F")
                d.rectangle((14, 160, 229, 196), fill="#2E7D4F")
                middle(d, (14, 159, 229, 196), "si torna a vivere", NARROW, 26, "#F7F5EE")
        return draw
    for k, kind in enumerate(EURO):
        board("cartello_euro_" + kind, euro(kind), 6210 + k, 0.03, "#9AA0A8", rust=((2, 2, 14), (58, 2, 12)))

    a = Sheet(64, 64, 6220)  # old planks: four of them, grey, split, with the heads of the nails
    for k in range(4):
        base = hexc(("#8C7A64", "#9A8870", "#7E6D58", "#A08E74")[k])
        for y in range(16):
            for x in range(64):
                v = math.sin(x * 0.16 + 1.9 * math.sin(y * 0.9 + k)) + 0.6 * math.sin(y * 2.3 + k * 1.7)
                c = shade(base, 1 + 0.075 * v + a.rng.uniform(-0.03, 0.03))
                if y in (0, 15):
                    c = shade(base, 1.16 if y == 0 else 0.66)
                if (y == 5 + k and 8 < x < 30) or (y == 11 - k and 36 < x < 58):  # a split
                    c = shade(base, 0.55)
                a.px(x, k * 16 + y, c)
        for x in (3, 60):
            for y in (4, 11):
                a.px(x, k * 16 + y, hexc("#4A3A30"))
                a.px(x + 1, k * 16 + y, hexc("#8E8A86"))
                for q in range(1, 4):
                    a.px(x, k * 16 + min(15, y + q), hexc("#7A4C30"))
    a.save("assi_grezze")

    weeds()

    p = Sheet(32, 32, 6240)  # the letter-box: green enamel with rust, a slot, leaflets of every colour
    p.flat(0, 0, 18, 20, "#4C6A52", 0.03)
    p.rim(0, 0, 18, 20, "#4C6A52")
    for x in range(3, 15):
        p.px(x, 4, hexc("#1C241E"))
        p.px(x, 5, hexc("#26322A"))
    for x, y in ((1, 17), (2, 18), (3, 18), (15, 17), (16, 18), (16, 16), (1, 1), (14, 18), (8, 18)):
        p.px(x, y, hexc("#8A5030"))
    for x in range(5, 13):
        p.px(x, 10, hexc("#D8D2BE"))
        p.px(x, 11, hexc("#B7B09C"))
    for k, colour in enumerate(("#E8C22E", "#C8372C", "#2F6FA8", "#F0ECE0")):  # the leaflets
        p.flat(18, k * 6, 32, k * 6 + 6, colour, 0.03)
        for x in range(20, 30, 2):
            p.px(x, k * 6 + 2, shade(hexc(colour), 0.6))
            p.px(x + 1, k * 6 + 4, shade(hexc(colour), 0.72))
    p.flat(0, 24, 32, 32, "#3E5844", 0.03)
    p.save("posta_piena")

    m = Sheet(64, 64, 6250)  # rubble: tufa with its holes, broken plaster in two colours, the red of the tiles, dust
    m.flat(0, 0, 32, 32, "#D9BE86", 0.05)
    for _ in range(90):
        x, y = m.rng.randrange(32), m.rng.randrange(32)
        m.px(x, y, hexc("#B2945E"))
        m.px((x + 1) % 32, y, hexc("#E6D09E"))
    m.flat(32, 0, 64, 16, "#C9B49A", 0.05)  # plaster, a paint of long ago
    for x in range(32, 64):
        for y in range(0, 16):
            if math.sin(x * 0.7) + math.sin(y * 0.9 + x * 0.2) > 0.6:
                m.px(x, y, shade(hexc("#C98B6A"), 1 + m.rng.uniform(-0.05, 0.05)))
    for y in range(16, 32):  # tiles
        for x in range(32, 64):
            u = (x - 32) % 8
            m.px(x, y, shade(hexc("#B4633E"), 0.72 + 0.36 * math.sin(math.pi * (u + 0.5) / 8) + m.rng.uniform(-0.04, 0.04)))
    m.flat(0, 32, 64, 64, "#BCA98A", 0.07)  # dust, crumbs
    for _ in range(300):
        x, y = m.rng.randrange(64), 32 + m.rng.randrange(32)
        m.px(x, y, hexc(m.rng.choice(("#A6906C", "#D2C09E", "#B4633E", "#E2D8C4", "#8E8272"))))
    m.save("macerie")

    c = Sheet(64, 64, 6260)  # the skip: yellow paint, ribs, rust along the edges, dents
    c.flat(0, 0, 64, 40, "#D9A21E", 0.03)
    for x in range(64):
        for y in range(40):
            if x % 13 in (0, 1):
                c.px(x, y, shade(hexc("#D9A21E"), 1.14 if x % 13 == 0 else 0.7))
            edge = min(y, 39 - y)
            if edge < 3 and c.rng.random() < 0.55 - edge * 0.16:
                c.px(x, y, shade(hexc("#8A4E26"), 1 + c.rng.uniform(-0.1, 0.1)))
            if y > 22 and math.sin(x * 0.4) * 3 + 31 < y and c.rng.random() < 0.3:
                c.px(x, y, shade(hexc("#9C6A2A"), 1 + c.rng.uniform(-0.1, 0.1)))
    for x in range(4, 60):  # a white and red strip that shines, worn
        for y in (8, 9, 10, 11):
            if c.rng.random() < 0.9:
                c.px(x, y, hexc("#EDE8DE") if (x + y) // 5 % 2 else hexc("#B8281F"))
    c.flat(0, 40, 64, 52, "#6E5A36", 0.05)
    c.flat(0, 52, 64, 64, "#3C3630", 0.05)
    c.save("cassone_macerie")

    q = Sheet(64, 64, 6270)  # the works: paper bags of lime, the lid of a bucket, the tiles seen from the end, the wood of a pallet
    q.flat(0, 0, 32, 32, "#D9CDB6", 0.03)
    big = Image.new("RGBA", (128, 128))
    d = ImageDraw.Draw(big)
    d.rectangle((14, 30, 113, 98), fill="#3F7A4E")
    middle(d, (14, 30, 113, 70), "CALCE", BOLD, 28, "#F4EFE2")
    middle(d, (14, 66, 113, 98), "kg 25", BOLD, 20, "#F4EFE2")
    small = big.resize((32, 32), Image.BOX)
    for y in range(32):
        for x in range(32):
            r, g, b, al = small.getpixel((x, y))
            if al > 127:
                q.px(x, y, shade((r, g, b), 1 + q.rng.uniform(-0.03, 0.03)))
    for y in range(16):  # the tiles from their end: rows of arches
        for x in range(32, 64):
            u, v = (x - 32 + (4 if y // 4 % 2 else 0)) % 8 - 3.5, y % 4
            r = math.hypot(u, (3.2 - v) * 1.15)
            q.px(x, y, shade(hexc("#BE6B44"), 1.12 if 2.6 < r < 3.9 else 0.34 if r <= 2.6 else 0.62))
    for y in range(16, 32):
        for x in range(32, 64):
            u = (x - 32) % 8
            q.px(x, y, shade(hexc("#BE6B44"), 0.7 + 0.4 * math.sin(math.pi * (u + 0.5) / 8) + q.rng.uniform(-0.04, 0.04) - (0.18 if y % 8 == 0 else 0)))
    q.wood(0, 32, 64, 48, "#B08A5A", "x")
    q.flat(0, 48, 32, 64, "#E6E1D6", 0.03)
    q.flat(32, 48, 64, 64, "#3A3C40", 0.04)
    q.save("calce_e_tegole")

    def sheet(d):  # a bed sheet, the paint of the classroom, many hands
        d.rectangle((0, 0, 511, 199), fill="#F1EDE2")
        for x in range(0, 512, 64):
            d.line((x, 0, x + 18, 199), fill="#E4DFD2", width=9)
        middle(d, (0, 6, 511, 96), "LA SCUOLA", HAND, 66, "#1F5FA8")
        middle(d, (0, 92, 511, 184), "NON SI TOCCA!", HAND, 60, "#C2302A")
        for k, (x, y) in enumerate(((30, 40), (478, 46), (24, 150), (486, 154))):  # the prints of the hands
            colour = ("#E3A41E", "#3A8A4C", "#8A3A8C", "#E0702A")[k]
            d.ellipse((x - 13, y - 8, x + 13, y + 16), fill=colour)
            for f in range(5):
                a0 = math.radians(200 + f * 35)
                d.line((x, y, x + 24 * math.cos(a0), y + 24 * math.sin(a0)), fill=colour, width=7)
    board("striscione_scuola", sheet, 6280, 0.025, "#B9B4A6", (128, 64))


def weeds():
    """The plants that grow by themselves at the foot of a wall: pellitory, couch grass, the caper that comes out of the stones."""
    s = Sheet(32, 32, 6230)
    for k in range(8):  # pellitory: thin red stems, small pointed leaves on both sides, thick below
        x, top = 3.5 + k * 3.6 + s.rng.uniform(-1, 1), 5 + s.rng.randrange(14)
        lean = s.rng.uniform(-0.3, 0.3)
        for y in range(31, top, -1):
            px = int(round(x + lean * (31 - y) + 0.8 * math.sin(y * 0.4 + k)))
            if 0 <= px < 32:
                s.px(px, y, hexc("#7E5240"))
        for y in range(31, top - 1, -1):
            px = int(round(x + lean * (31 - y) + 0.8 * math.sin(y * 0.4 + k)))
            if s.rng.random() < 0.86:
                side = 1 if (y + k) % 2 else -1
                tone = s.rng.uniform(0.74, 1.2)
                for n, (dx, dy) in enumerate(((1, 0), (2, 0), (1, -1), (2, -1), (3, -1))):
                    if n < 3 + s.rng.randrange(3) and 0 <= px + side * dx < 32 and 0 <= y + dy < 32:
                        s.px(px + side * dx, y + dy, shade(hexc("#5F8B40"), tone * (1.08 if dy else 0.94)))
        for dx in (-1, 0, 1):  # the small flowers at the top
            if 0 <= px + dx < 32:
                s.px(px + dx, max(0, top - 1 + abs(dx)), hexc("#A9B86A"))
    s.save("erbacce_parietaria")
    s = Sheet(32, 32, 6231)
    for k in range(26):  # couch grass, dry at the tips
        x, top = 1 + k * 1.2, 9 + s.rng.randrange(15)
        lean = s.rng.uniform(-0.45, 0.45)
        for y in range(31, top, -1):
            t = (31 - y) / (31 - top + 0.01)
            px = int(round(x + lean * (31 - y) * (0.4 + t)))
            if 0 <= px < 32:
                green, dry = hexc("#7C9446"), hexc("#D0BE7A")
                s.px(px, y, shade(tuple(int(green[i] * (1 - t) + dry[i] * t) for i in range(3)), s.rng.uniform(0.85, 1.12)))
    s.save("erbacce_gramigna")
    s = Sheet(32, 32, 6232)
    for k in range(9):  # the caper: long arched branches with round leaves, white flowers with violet threads
        x0, sign = 16 + s.rng.randrange(-4, 5), 1 if k % 2 else -1
        reach, high = 5 + s.rng.randrange(10), 8 + s.rng.randrange(15)
        for t in range(0, 41):
            u = t / 40
            x, y = int(round(x0 + sign * reach * u)), int(round(31 - high * math.sin(u * 2.3)))
            if 0 <= x < 32 and 0 <= y < 32:
                s.px(x, y, hexc("#7A6A3E"))
                if t % 5 == 2:
                    for dx, dy in ((0, -1), (1, -1), (0, -2), (1, -2)):
                        if 0 <= x + dx < 32 and 0 <= y + dy < 32:
                            s.px(x + dx, y + dy, shade(hexc("#5F8F52"), s.rng.uniform(0.8, 1.2)))
        if k % 3 == 0:
            x, y = int(round(x0 + sign * reach * 0.62)), int(round(31 - high * math.sin(0.62 * 2.3))) - 2
            for dx, dy in ((0, 0), (1, 0), (0, -1), (1, -1), (-1, 0), (2, -1)):
                if 0 <= x + dx < 32 and 0 <= y + dy < 32:
                    s.px(x + dx, y + dy, hexc("#F4F0EE"))
            if 0 <= x < 31 and 2 <= y:
                s.px(x, y - 2, hexc("#9A5AA8"))
                s.px(x + 1, y - 2, hexc("#9A5AA8"))
    s.save("erbacce_cappero")


def boards():
    c = "cartello_casa_vendesi"
    p = Piece("cartello_casa", c, ao=False)
    back = R(c, 0, 54, 52, 64, False)
    p.box("tavola", (1.5, 3.2, 15), (14.5, 12.2, 15.6), back, ALL, {"north": R(c, 0, 0, 52, 36)})
    p.box("chiodo", (7.7, 14.7, 15), (8.3, 15.3, 16), back, SIDES + " up down")
    for k, turn in enumerate((22, -22)):
        a, b = ((2, 14.9, 15.4), (8, 15.05, 15.5)) if k == 0 else ((8, 14.9, 15.4), (14, 15.05, 15.5))
        p.box("filo_%d" % k, a, b, back, "north up", turn=("z", turn, (8, 15, 15.45)))
    p.write()
    c = "cartello_euro_libera"
    p = Piece("cartello_euro", c, ao=False)
    back = R(c, 0, 54, 60, 64, False)
    p.box("tavola", (0.4, 1.4, 15), (15.6, 14.4, 15.7), back, ALL, {"north": R(c, 0, 0, 61, 52)})
    for k, (x, y) in enumerate(((1.2, 2.2), (14.2, 2.2), (1.2, 13), (14.2, 13))):
        p.box("vite_%d" % k, (x, y, 14.8), (x + 0.6, y + 0.6, 15), back, SIDES + " up")
    p.write()


def planks():
    t = "assi_grezze"
    rows = [R(t, 0, k * 16, 64, k * 16 + 13) for k in range(4)]
    edge = R(t, 0, 14, 64, 16)

    def nailed(p, where):
        for k, (y, high, turn, off) in enumerate(where):
            p.box("asse_%d" % k, (0.1, y, 14.4 + off), (15.9, y + high, 15.3 + off), edge, ALL, {"north": rows[k % 4], "south": rows[(k + 1) % 4]}, turn=("z", turn, (8, y + high / 2, 15)))
    p = Piece("assi_porta", t)
    nailed(p, ((2.6, 3.4, 5, 0), (9.2, 3.2, -4, 0.1), (15.4, 3.4, 9, 0), (22, 3.2, -6, 0.1), (27.4, 3.2, 3, 0)))
    p.box("traversa", (6.4, 0.6, 13.7), (9.4, 31, 14.4), edge, ALL, {"north": R(t, 0, 48, 16, 64), "south": R(t, 0, 32, 16, 48)}, turn=("z", 8, (8, 16, 14)))
    p.write()
    p = Piece("assi_finestra", t)
    nailed(p, ((1.6, 3.4, 7, 0), (7, 3.2, -9, 0.1), (11.8, 3.2, 4, 0)))
    p.write()


def tufts():
    t = "erbacce_parietaria"
    p = Piece("erbacce", t, ao=False)
    face = R(t, 0, 0, 32, 32)
    # one flat along the wall, two that cross before it
    p.box("muro", (0, 0, 15.4), (16, 16, 15.4), face, "north")
    p.box("croce_0", (0.6, 0, 11.4), (15.4, 13, 11.4), face, "north south", turn=("y", 24, (8, 0, 11.4)))
    p.box("croce_1", (0.6, 0, 11.4), (15.4, 11, 11.4), face, "north south", flip="north", turn=("y", -31, (8, 0, 11.4)))
    p.write()


def letters():
    t = "posta_piena"
    p = Piece(t, t)
    side = R(t, 0, 24, 32, 32)
    p.box("cassetta", (4, 2, 13.2), (12, 11, 16), side, SIDES + " up down", {"north": R(t, 0, 0, 18, 20)})
    p.box("tetto", (3.6, 11, 12.8), (12.4, 11.8, 16), side, SIDES + " up down")
    for k, (x, y, z, turn) in enumerate(((4.8, 8.6, 11.2, 14), (6.4, 9, 10.8, -10), (8, 8.8, 11.4, 20), (5.6, 9.6, 11.6, 4))):
        p.box("foglio_%d" % k, (x, y, z), (x + 3.4, y + 0.3, z + 3.4), R(t, 18, k * 6, 32, k * 6 + 6), ALL, turn=("x", turn, (x + 1.7, y, 13.4)))
    p.box("a_terra", (9.4, 0, 9.6), (13.6, 0.15, 12.4), R(t, 18, 0, 32, 6), "up north east west", turn=("y", 24, (11, 0, 11)))
    p.write()


def rubble():
    t = "macerie"
    tufa, plaster, tile, dust = R(t, 0, 0, 32, 32, True), R(t, 32, 0, 64, 16), R(t, 32, 16, 64, 32), R(t, 0, 32, 64, 64)
    for name, seed, things in (
            ("macerie_muro", 0, ((1.6, 0, 2.4, 8, 5.2, 6.4, "y", 18), (8.4, 0, 6.6, 6.4, 4.6, 5.4, "y", -24), (3.2, 3.6, 7, 6.2, 4.2, 5, "z", 21), (9.4, 2.6, 1.8, 4.6, 3.4, 4.2, "x", 16), (0.8, 0, 10.6, 5.2, 3.4, 4.4, "y", 34), (6.6, 5.8, 4.6, 4.8, 3.4, 4, "x", -19))),
            ("macerie_tetto", 1, ((2, 0, 1.6, 6.4, 3.8, 5.4, "y", -21), (8.6, 0, 8.6, 5.6, 4, 5, "y", 27), (1.4, 0, 9.4, 5.6, 4.4, 4.8, "x", 14), (7, 2.6, 4, 5, 3.2, 4.4, "z", -17)))):
        p = Piece(name, t)
        for k, (r, high, turn) in enumerate(((5.9, 0.5, 9), (5.6, 0.8, 38), (4.8, 1.5, -21), (3.6, 2.6, 27))):  # the dust, a low heap with no corners
            p.box("polvere_%d" % k, (8 - r, 0, 8 - r), (8 + r, high, 8 + r), dust, SIDES + " up", turn=("y", turn, (8, 0, 8)))
        for k, (x, y, z, w, h, d, axis, turn) in enumerate(things):
            p.box("pietra_%d" % k, (x, y, z), (x + w, y + h, z + d), plaster if k % 3 == 1 else tufa, ALL, {"up": plaster} if k % 3 == 2 else None, turn=(axis, turn, (x + w / 2, y + h / 2, z + d / 2)))
        shards = ((11.6, 1.4, 11, 3.4, 5, 32, "y"), (4.4, 4.8 - 2 * seed, 3, 3.2, 5.2, -28, "y"), (12, 2, 3, 3, 4.6, 24, "z")) if not seed else (
            (3.4, 4, 5.8, 3.4, 6, 22, "y"), (7.6, 4.6, 3, 3.4, 6, -38, "y"), (6, 5.4, 8, 3.4, 6, 71, "y"), (10.6, 3.8, 8.4, 3.2, 5.6, -14, "z"), (1.6, 2.4, 2.2, 3.2, 5.4, 12, "x"), (11.8, 1.4, 1.6, 3, 5, 40, "y"))
        for k, (x, y, z, w, d, turn, axis) in enumerate(shards):  # broken roof tiles
            p.box("coppo_%d" % k, (x, y, z), (x + w, y + 0.9, z + d), tile, ALL, turn=(axis, turn, (x + w / 2, y, z + d / 2)))
        if seed:
            p.textures.append("assi_grezze")
            p.box("trave", (0.6, 3.2, 6.6), (15.4, 5.4, 8.8), R("assi_grezze", 0, 0, 64, 13), ALL, turn=("z", 17, (8, 3.4, 7.6)))
        p.write()


def skip():
    t = "cassone_macerie"
    wall, inside, iron = R(t, 0, 0, 64, 39), R(t, 0, 40, 64, 52), R(t, 0, 52, 64, 64)
    p = Piece(t, t, "macerie")
    # three blocks long, two deep: the long walls upright, the short ones leaning out as those of a skip
    p.box("fondo", (5, 1.4, 2), (43, 2.6, 30), iron, SIDES + " down")
    p.box("fianco_nord", (3, 1.4, 1), (45, 15, 2.2), wall, ALL, {"south": inside, "up": iron, "down": iron})
    p.box("fianco_sud", (3, 1.4, 29.8), (45, 15, 31), wall, ALL, {"north": inside, "up": iron, "down": iron})
    p.box("testa_ovest", (2.4, 1.6, 2.2), (3.6, 15.4, 29.8), wall, "east west up down", {"east": inside, "up": iron, "down": iron}, turn=("z", 12, (3, 1.6, 16)))
    p.box("testa_est", (44.4, 1.6, 2.2), (45.6, 15.4, 29.8), wall, "east west up down", {"west": inside, "up": iron, "down": iron}, turn=("z", -12, (45, 1.6, 16)))
    for k, z in enumerate((0.4, 30.2)):
        p.box("bordo_%d" % k, (1.4, 14.4, z), (46.6, 15.8, z + 1.4), iron, ALL)
        for j, x in enumerate((10, 23, 36)):
            p.box("costola_%d_%d" % (k, j), (x, 1.4, 0.3 if k == 0 else 31), (x + 1.8, 14.4, 1 if k == 0 else 31.7), wall, SIDES)
    for k, (x, z) in enumerate(((8, 1.4), (38, 1.4), (8, 29.2), (38, 29.2))):  # the hooks of the lorry
        p.box("gancio_%d" % k, (x, 0, z), (x + 2, 1.4, z + 1.6), iron, SIDES + " down")
    dust, tufa, plaster, tile = R("macerie", 0, 32, 64, 64), R("macerie", 0, 0, 32, 32), R("macerie", 32, 0, 64, 16), R("macerie", 32, 16, 64, 32)
    p.box("calcinacci", (3.2, 8, 2.2), (44.8, 10.6, 29.8), dust, "up")
    for k, (x, y, z, w, h, d, axis, turn) in enumerate(((7, 9, 5, 10, 4, 8, "y", 17), (16, 9.4, 15, 11, 4.4, 9, "y", -14), (28, 9, 6, 9, 5, 9, "y", 29), (34, 9.2, 17, 7, 4, 8, "z", 11), (6, 9, 18, 8, 3.6, 7, "x", 12), (20, 11.4, 9, 7, 3.4, 6, "z", -16))):
        p.box("pietra_%d" % k, (x, y, z), (x + w, y + h, z + d), (tufa, plaster)[k % 2], ALL, turn=(axis, turn, (x + w / 2, y + h / 2, z + d / 2)))
    for k, (x, z, turn) in enumerate(((14, 7, 33), (25, 19, -21), (39, 9, 48), (10, 14, 12))):
        p.box("coppo_%d" % k, (x, 12.4, z), (x + 3.4, 13.3, z + 6.4), tile, ALL, turn=("y", turn, (x + 1.7, 12.6, z + 3.2)))
    p.sposta(dz=-16).write()


def works():
    t = "calce_e_tegole"
    paper, front, end, back, wood, white, dark = R(t, 2, 26, 30, 31), R(t, 0, 0, 32, 32), R(t, 32, 0, 64, 16), R(t, 32, 16, 64, 32), R(t, 0, 32, 64, 48), R(t, 0, 48, 32, 64), R(t, 32, 48, 64, 64)
    p = Piece("sacchi_calce", t)
    for k, x in enumerate((0.8, 6.8, 12.8)):
        p.box("pancale_%d" % k, (x, 0, 1), (x + 2.4, 1.4, 15), wood, SIDES + " up")
    p.box("pancale_sopra", (0.6, 1.4, 1), (15.4, 2.2, 15), wood, SIDES + " up")
    for k, (x, y, z, turn) in enumerate(((1, 2.2, 2, 3), (1.2, 5.2, 2.4, -4), (0.9, 8.2, 1.8, 5))):
        p.box("sacco_%d" % k, (x, y, z), (x + 9.6, y + 3, z + 12), paper, ALL, {"up": front}, turn=("y", turn, (6, y, 8)))
    p.box("secchio", (11.2, 2.2, 4), (15, 7, 7.8), dark, SIDES + " up")
    p.box("malta", (11.6, 7, 4.4), (14.6, 7.1, 7.4), white, "up")
    p.box("manico_cazzuola", (12.6, 7, 5.4), (13.2, 10.4, 6), wood, SIDES + " up", turn=("z", -14, (13, 7, 5.7)))
    p.write()
    p = Piece("pila_tegole", t)
    for k, x in enumerate((0.8, 6.8, 12.8)):
        p.box("pancale_%d" % k, (x, 0, 0.6), (x + 2.4, 1.6, 15.4), wood, SIDES + " up")
    p.box("coppi", (0.8, 1.6, 1), (15.2, 9.6, 15), back, SIDES + " up", {"north": end, "south": end})
    p.box("coppi_sopra", (2.6, 9.6, 1.6), (12.8, 13.2, 14.4), back, SIDES + " up", {"north": R(t, 32, 0, 60, 8), "south": R(t, 32, 0, 60, 8)})
    p.write()


def banner():
    t = "striscione_scuola"
    p = Piece(t, t, ao=False)
    cloth = R(t, 0, 0, 128, 50)
    p.box("lenzuolo", (0.4, 1.6, 15), (47.6, 15.4, 15.2), R(t, 0, 54, 128, 64), "south", None)
    p.box("scritta", (0.4, 1.6, 15), (47.6, 15.4, 15), cloth, "north")
    for k, x in enumerate((0.4, 23.4, 46.6)):
        p.box("nodo_%d" % k, (x, 14.8, 14.6), (x + 1, 15.8, 15.6), R(t, 0, 54, 128, 64), ALL)
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    boards()
    planks()
    tufts()
    letters()
    rubble()
    skip()
    works()
    banner()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
