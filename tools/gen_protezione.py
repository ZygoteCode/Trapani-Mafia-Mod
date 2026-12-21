#!/usr/bin/env python3
"""
What the bad weather puts in the streets of the province (phase 20 [PV-5, PV-7, PV-40]): the sandbags before the doors, the signs of a closed road and of the danger ahead,
the boulders of a landslide, the muddy water that stands on the carriageway. No name of an agency, no badge. Textures and first drafts as tools/gen_lavori.py does; drawn
facing north, who comes at z = 0.

    python tools/gen_protezione.py                    draws the textures and writes the draft (.../block/protezione)
    python tools/blockbench_mcp.py porta protezione   takes it through the MCP: project, checks, exports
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

draft.OUT = os.path.join(PACK, "models", "block", "protezione")
PERICOLI = ("frana", "allagata", "cedimento")
draft.SIZES.update({"sacchi_sabbia": 32, "cartello_strada_chiusa": 64, "masso_frana": 32, "acqua_alta": 32, **{"cartello_pericolo_" + k: 64 for k in PERICOLI}})
SIDES = "north south east west"
FONT = "C:/Windows/Fonts/arialbd.ttf"


def plate(name, draw, seed):
    """A sheet of 64 x 64 drawn four times as large: the plates above, the back of them and the sandbag of the foot below."""
    big = Image.new("RGBA", (256, 256))
    d = ImageDraw.Draw(big)
    draw(d)
    for y in range(192, 256, 4):
        for x in range(0, 128, 4):
            g = 150 + (x * 7 + y * 13) % 17
            d.rectangle((x, y, x + 3, y + 3), fill=(g, g + 2, g + 4, 255))
        for x in range(128, 256, 4):
            g = (x * 5 + y * 11) % 19
            d.rectangle((x, y, x + 3, y + 3), fill=(196 - g, 176 - g, 128 - g, 255))
    small = big.resize((64, 64), Image.BOX)
    s = Sheet(64, 64, seed)
    for y in range(64):
        for x in range(64):
            r, g, b, a = small.getpixel((x, y))
            s.px(x, y, (r, g, b) if a > 127 else (0, 0, 0, 0))
    s.save(name)


def words(d, box, lines, size, fill="#1A1A1C", back="#F0C020"):
    d.rounded_rectangle(box, 8, fill=back, outline="#1A1A1C", width=5)
    font = ImageFont.truetype(FONT, size)
    x, y0, y1 = (box[0] + box[2]) / 2, box[1], box[3]
    for k, line in enumerate(lines):
        d.text((x, y0 + (y1 - y0) * (k + 0.5) / len(lines) + 1), line, fill=fill, font=font, anchor="mm")


def textures():
    def closed(d):
        d.ellipse((6, 4, 118, 116), fill="#C22A22")
        d.ellipse((26, 24, 98, 96), fill="#F2F0EA")
        words(d, (128, 4, 252, 84), ["STRADA", "CHIUSA"], 31, "#F2F0EA", "#B8241E")
        d.rounded_rectangle((128, 92, 252, 148), 8, fill="#F0C020", outline="#1A1A1C", width=5)
        d.polygon([(238, 120), (206, 100), (206, 112), (142, 112), (142, 128), (206, 128), (206, 140)], fill="#1A1A1C")
    plate("cartello_strada_chiusa", closed, 5601)

    def danger(sign):
        def draw(d):
            d.polygon([(64, 4), (126, 112), (2, 112)], fill="#C22A22")
            d.polygon([(64, 28), (106, 100), (22, 100)], fill="#F0C020")
            if sign == "frana":  # stones that fall from a slope
                d.polygon([(28, 98), (28, 96), (54, 60), (64, 98)], fill="#1A1A1C")
                for x, y, r in ((66, 66, 6), (76, 78, 7), (70, 90, 6), (88, 91, 6)):
                    d.rectangle((x - r, y - r, x + r, y + r), fill="#1A1A1C")
            elif sign == "allagata":  # a car in the water
                d.polygon([(46, 72), (54, 60), (74, 60), (82, 72)], fill="#1A1A1C")
                d.rectangle((38, 72, 90, 82), fill="#1A1A1C")
                for x in range(28, 100, 12):
                    d.arc((x, 84, x + 12, 98), 180, 360, fill="#1A1A1C", width=5)
            else:  # the road that gives way
                d.rectangle((28, 88, 52, 98), fill="#1A1A1C")
                d.rectangle((78, 88, 100, 98), fill="#1A1A1C")
                d.polygon([(52, 88), (60, 98), (66, 90), (72, 98), (78, 88), (78, 98), (52, 98)], fill="#1A1A1C")
                d.line((64, 52, 64, 78), fill="#1A1A1C", width=9)
                d.polygon([(64, 86), (54, 72), (74, 72)], fill="#1A1A1C")
            words(d, (130, 8, 252, 88), {"frana": ["FRANA"], "allagata": ["STRADA", "ALLAGATA"], "cedimento": ["FONDO", "CEDUTO"]}[sign], {"frana": 34, "allagata": 24, "cedimento": 30}[sign])
        return draw
    for k, sign in enumerate(PERICOLI):
        plate("cartello_pericolo_" + sign, danger(sign), 5602 + k)
    s = Sheet(32, 32, 5610)  # the jute of the bags, the string at the neck, the damp below
    for y in range(32):
        for x in range(32):
            c = hexc("#C2AC7C")
            c = shade(c, 0.9 if (x + y) % 2 else 1.04)
            if y % 16 in (0, 15):
                c = shade(c, 0.74)
            if x in (3, 28) and y % 16 not in (0, 15):
                c = hexc("#8A7448")
            if y % 16 > 11:
                c = shade(c, 0.86)
            s.px(x, y, shade(c, 1 + s.rng.uniform(-0.05, 0.05)))
    s.save("sacchi_sabbia")
    m = Sheet(32, 32, 5611)  # the stone of the hills, with its veins and the earth stuck to it
    for y in range(32):
        for x in range(32):
            v = math.sin(x * 0.55 + 1.7 * math.sin(y * 0.4)) + math.sin(y * 0.7 + x * 0.23)
            c = shade(hexc("#B9AE98"), 1 + 0.09 * v)
            if v < -1.25:
                c = hexc("#7E6E58")
            if m.rng.random() < 0.06:
                c = hexc("#8A6A46")
            m.px(x, y, shade(c, 1 + m.rng.uniform(-0.05, 0.05)))
    m.save("masso_frana")
    a = Sheet(32, 32, 5612)  # the water that came down the hill: brown, with long low ripples that mirror the sky, and a straw here and there
    for y in range(32):
        for x in range(32):
            bend = 1.6 * math.sin(x * math.pi / 16) + 0.9 * math.sin(x * math.pi / 8 + 1.1)
            v = math.sin((y + bend) * math.pi / 4)
            c = shade(hexc("#7A6749"), 1 + 0.045 * v + a.rng.uniform(-0.015, 0.015))
            if v > 0.95 and (x * 5 + y * 3) % 32 < 22:
                c = hexc("#8C7D62")  # the sky on the back of a ripple
            elif v < -0.93:
                c = hexc("#6D5B41")
            a.px(x, y, tuple(c[:3]) + (214,))
    for x, y in ((5, 9), (6, 9)):
        a.px(x, y, hexc("#B5A066"))
    a.save("acqua_alta")


def bags():
    t = "sacchi_sabbia"
    p = Piece(t, t)
    side, top = R(t, 0, 0, 32, 16, False), R(t, 0, 16, 32, 32, False)
    for k, (x, y, z, w) in enumerate(((0.2, 0, 2.2, 7.6), (8.2, 0, 2.6, 7.6), (0.2, 0, 8.6, 7.6), (8.2, 0, 9, 7.6), (4.2, 3.8, 5.6, 7.8), (-0.1, 3.9, 3.4, 4.2), (12.1, 3.8, 6.4, 3.8), (2.6, 7.6, 5.2, 7.4), (9.2, 7.4, 4.6, 6.2))):
        p.box("sacco_%d" % k, (max(0, x), y, z), (min(16, x + w), y + 3.9, z + 5.6), side, ALL, {"up": top, "down": top})
        p.box("gonfio_%d" % k, (max(0, x + 0.7), y + 3.9, z + 0.8), (min(16, x + w - 0.7), y + 4.5, z + 4.8), top, SIDES + " up")
    p.write()


def signs():
    c = "cartello_strada_chiusa"
    foot(Piece(c, c, ao=False), c, [("divieto", (1, 17, 7.7), (15, 31, 7.7), (1, 1, 30, 29)), ("scritta", (0.5, 9.4, 7.6), (15.5, 16.6, 7.6), (32, 1, 63, 21)), ("deviazione", (0.5, 3.4, 7.6), (15.5, 8.8, 7.6), (32, 23, 63, 37))])
    for k in PERICOLI[:1]:
        c = "cartello_pericolo_" + k
        foot(Piece("cartello_pericolo", c, ao=False), c, [("triangolo", (0.4, 16.6, 7.7), (15.6, 31, 7.7), (0, 0, 32, 29)), ("scritta", (0.5, 6.6, 7.6), (15.5, 15.6, 7.6), (32, 2, 63, 22))])


def foot(p, c, plates):
    back, sack = R(c, 0, 48, 32, 64, True), R(c, 32, 48, 64, 64, True)
    p.box("palo", (7.4, 0.6, 8), (8.6, 30, 9.2), back, SIDES + " up")
    for k in (0, 1):
        a, b = ((1.6, 0, 7.8), (14.4, 0.8, 9.4)) if not k else ((7.2, 0, 2), (8.8, 0.8, 15.2))
        p.box("piede_%d" % k, a, b, back, SIDES + " up")
    p.box("sacco_0", (1.4, 0.8, 9.6), (6.4, 3.2, 12.8), sack, SIDES + " up")
    p.box("sacco_1", (9.6, 0.8, 9.6), (14.6, 3.2, 12.8), sack, SIDES + " up")
    for name, a, b, uv in plates:
        p.box(name, a, b, R(c, *uv), "north")
        p.box(name + "_dietro", (a[0], a[1], a[2] + 0.02), (b[0], b[1], b[2] + 0.02), back, "south")
    p.write()


def boulders():
    t = "masso_frana"
    stone = R(t, 0, 0, 32, 32, True)
    p = Piece(t, t)
    # a big stone and those that came with it: every box turned its own way
    for k, (x, y, z, w, h, d, axis, turn) in enumerate(((2, 0, 2.5, 11, 9, 10.5, "y", 22.5), (3.6, 6, 4, 7.6, 6.4, 7.4, "z", 22.5), (0.4, 0, 9.5, 6, 5, 5.6, "y", -22.5), (10.4, 0, 0.6, 5, 4.2, 5, "x", 22.5), (11.2, 0, 10.6, 4, 3, 4.4, "y", 45), (0.6, 0, 0.8, 3.4, 2.4, 3.2, "y", 22.5))):
        p.box("masso_%d" % k, (x, y, z), (x + w, y + h, z + d), stone, ALL, turn=(axis, turn, (x + w / 2, y + h / 2, z + d / 2)))
    p.write()


def water():
    t = "acqua_alta"
    p = Piece(t, t, ao=False)
    p.box("velo", (0, -2, 0), (16, 0.6, 16), R(t, 0, 0, 32, 32, False), "up")  # over the carriageway, two pixels lower than a block
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    bags()
    signs()
    boulders()
    water()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
