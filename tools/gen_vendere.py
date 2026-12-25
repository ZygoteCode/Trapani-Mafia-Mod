#!/usr/bin/env python3
"""
What one needs to sell what the land gives, and to have people stay there (phase 25, what was left of it): the card of the market stall, the stand at the gate of a farm, the sign and the pergola of the
farm stay, the small mill of one's own, the booths and the banner of the fair, the diploma, the brushwood somebody has burnt. Drawn here box by box, taken through the Blockbench MCP as every piece.
No firm, no brand.

    python tools/gen_vendere.py                      draws the textures and writes the drafts (.../block/vendere)
    python tools/blockbench_mcp.py porta vendere     takes them through the MCP: project, checks, exports
"""
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, SIDES, middle
from gen_rifatti import shade, smooth
from PIL import Image, ImageDraw

W, F, O = "vendere_banchetto", "vendere_fiera", "frantoio_podere"
draft.SIZES.update({W: 64, F: 64, O: 64})


def lettering(s, x0, y0, w, h, draw):
    """A sign drawn eight times as large, made small on the sheet."""
    big = Image.new("RGB", (w * 8, h * 8))
    draw(ImageDraw.Draw(big), w * 8, h * 8)
    small = big.resize((w, h), Image.LANCZOS)
    for y in range(h):
        for x in range(w):
            s.px(x0 + x, y0 + y, small.getpixel((x, y)))


def round_things(s, x0, y0, colours, rng, size=4):
    """A heap of round things, lit from the upper left."""
    for y in range(16):
        for x in range(16):
            k, u, v = (x // size * 5 + y // size * 3) % len(colours), x % size, y % size
            dark = (u in (0, size - 1)) and (v in (0, size - 1))
            s.px(x0 + x, y0 + y, shade(hexc(colours[k]), 0.6 if dark else 1.22 if (u, v) == (1, 1) else 0.94 + rng.random() * 0.12))


# ---------------------------------------------------------------- the stand and the farm stay

def stand_textures():
    rng = random.Random(2590)
    s = Sheet(64, 64, 9130)
    for y in range(16):
        for x in range(16):
            s.px(x, y, shade(hexc("#A47C4E"), (0.78 if y % 5 == 4 else 1.03) * (0.93 + rng.random() * 0.12)))  # boards
            cane = (0.72, 1.1, 1.0, 0.86)[x % 4]
            s.px(16 + x, y, shade(hexc("#C9AE74"), cane * (0.94 if y % 8 else 0.62) * (0.94 + rng.random() * 0.1)))  # a mat of reeds, tied every eight
            s.px(32 + x, y, shade(hexc("#C79A58"), (0.62 if y % 4 == 3 else 1.06 - 0.04 * (y % 4)) * (0.95 + rng.random() * 0.08)))  # slats of a crate
    round_things(s, 48, 0, ("#D23A22", "#E0502C", "#C42E1C", "#5E8E3C"), rng)
    round_things(s, 0, 16, ("#F08E24", "#F4C93A", "#E07A1E", "#F0D45A"), rng)
    round_things(s, 16, 16, ("#4A2A5E", "#5A3470", "#5E8E3C", "#7AA54C"), rng)

    def goods(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F2E8CF")
        d.rectangle((3, 3, w - 4, h - 4), outline="#4C7A3A", width=5)
        middle(d, (0, 4, w, h * 0.56), "ORTAGGI", BOLD, 50, "#3C6A2E")
        middle(d, (0, h * 0.5, w, h - 6), "del giorno", HAND, 46, "#B3402A")
    lettering(s, 32, 16, 32, 16, goods)
    smooth(s, 0, 32, 8, 40, "#B8402E", 1.14, 0.8), smooth(s, 8, 32, 16, 40, "#4A4F55", 1.14, 0.8), smooth(s, 16, 32, 24, 40, "#2E3A36", 1.1, 0.9), smooth(s, 24, 32, 32, 40, "#8E9E3C", 1.3, 0.74)
    for y in range(3):  # what is written with chalk on the slate
        for x in range(5):
            if (x * 3 + y * 5) % 4:
                s.px(17 + x, 33 + y * 2, hexc("#E8E4D8"))

    def card(ground, line, word, under):
        def draw(d, w, h):
            d.rectangle((0, 0, w, h), fill="#F7F3E6")
            d.rectangle((0, 0, w, h * 0.26), fill=ground)
            middle(d, (0, 0, w, h * 0.26), "COMUNE", BOLD, 20, "#FFFFFF")
            for k in range(5):  # an ear of wheat for who grows, a crate for who trades
                if word == "PRODUTTORE":
                    cy = h * 0.34 + k * h * 0.062
                    d.ellipse((w * 0.36, cy, w * 0.49, cy + h * 0.075), fill="#C99A2E")
                    d.ellipse((w * 0.51, cy, w * 0.64, cy + h * 0.075), fill="#D9AE3E")
                elif k < 3:
                    d.rectangle((w * 0.26, h * 0.37 + k * h * 0.1, w * 0.74, h * 0.44 + k * h * 0.1), fill="#A9793F")
            middle(d, (0, h * 0.68, w, h * 0.86), word, BOLD, 17, line)
            middle(d, (0, h * 0.84, w, h * 0.98), under, HAND, 15, "#5A5348")
        return draw
    lettering(s, 32, 32, 16, 22, card("#3C6A2E", "#2C5220", "PRODUTTORE", "dal campo"))
    lettering(s, 48, 32, 16, 22, card("#2F5E8C", "#234A70", "COMMERCIO", "ambulante"))

    def stay(d, w, h):
        d.rectangle((0, 0, w, h), fill="#8A5A34")
        d.rectangle((5, 5, w - 6, h - 6), fill="#F0E4C6")
        middle(d, (0, 6, w, h * 0.5), "AGRITURISMO", BOLD, 31, "#7A3A22")
        middle(d, (0, h * 0.46, w, h * 0.94), "cammari e tavula", HAND, 30, "#4C6A2E")
    lettering(s, 0, 40, 32, 16, stay)
    for y in range(8):
        for x in range(16):
            s.px(x, 56 + y, shade(hexc("#7A5636"), (0.8 if x % 4 == 3 else 1.04) * (0.92 + rng.random() * 0.14)))  # a chestnut pole
            s.px(16 + x, 56 + y, shade(hexc(("#5A2A5E", "#6E3670", "#4A2250")[(x // 2 + y // 2) % 3]), 0.7 if x % 2 and y % 2 else 1.1))  # black grapes
    for y in range(10):  # the leaves of a vine, with the sky among them
        for x in range(32):
            on = rng.random() < 0.74
            s.px(32 + x, 54 + y, shade(hexc(rng.choice(("#5C8C3A", "#6E9E46", "#4C7A30"))), 0.84 + rng.random() * 0.3) if on else (0, 0, 0, 0))
    s.save(W)


WOOD, REED, SLATS = R(W, 0, 0, 16, 16), R(W, 16, 0, 32, 16), R(W, 32, 0, 48, 16)
TOMATO, CITRUS, DARK, SIGN = R(W, 48, 0, 64, 16), R(W, 0, 16, 16, 32), R(W, 16, 16, 32, 32), R(W, 32, 16, 64, 32)
TIN, IRON, SLATE, OIL = R(W, 0, 32, 8, 40), R(W, 8, 32, 16, 40), R(W, 16, 32, 24, 40), R(W, 24, 32, 32, 40)
GROWER, TRADER, STAY = R(W, 32, 32, 48, 54), R(W, 48, 32, 64, 54), R(W, 0, 40, 32, 56)
POLE, GRAPE, VINE = R(W, 0, 56, 16, 64), R(W, 16, 56, 32, 64), R(W, 32, 54, 64, 64)


def cards():
    """The card one has to show at the market, on its clip: it stands on the table, so it hangs under its own cell."""
    for name, paint in (("tesserino_produttore", GROWER), ("tesserino_commercio", TRADER)):
        p = Piece(name, W, ao=False)
        p.box("piede", (0.6, -2.8, 9.2), (5.4, -2.1, 11.6), WOOD, ALL)
        p.box("schiena", (1, -2.1, 10.4), (5, 3.6, 10.8), WOOD, "south east west up")
        p.box("tessera", (1, -2.1, 10.1), (5, 3.5, 10.4), paint, "north", {"north": paint}), p.box("bordo", (0.8, -2.1, 10.2), (5.2, 3.7, 10.5), WOOD, "east west up")
        p.box("molletta", (2.4, 3.1, 9.7), (3.6, 4.1, 11), IRON, ALL)
        p.write()


def crate(p, name, x, z, goods, wide=8.6, deep=6, y=11.2, high=3, lean=0):
    t = dict(turn=("x", lean, (x, y, z + deep / 2))) if lean else {}
    p.box(name + "_a", (x, y, z), (x + wide, y + high, z + 0.5), SLATS, ALL, **t), p.box(name + "_b", (x, y, z + deep - 0.5), (x + wide, y + high, z + deep), SLATS, ALL, **t)
    p.box(name + "_c", (x, y, z + 0.5), (x + 0.5, y + high, z + deep - 0.5), SLATS, "east west up", **t), p.box(name + "_d", (x + wide - 0.5, y, z + 0.5), (x + wide, y + high, z + deep - 0.5), SLATS, "east west up", **t)
    if goods is None:
        p.box(name + "_fondo", (x + 0.5, y, z + 0.5), (x + wide - 0.5, y + 0.5, z + deep - 0.5), WOOD, "up", **t)
        return
    p.box(name + "_merce", (x + 0.5, y + 0.1, z + 0.5), (x + wide - 0.5, y + high + 0.1, z + deep - 0.5), goods, "up", **t)
    p.box(name + "_colmo", (x + 1.6, y + high + 0.1, z + 1.4), (x + wide - 1.6, y + high + 1.1, z + deep - 1.4), goods, SIDES + " up", **t)


def stand(level):
    """The stand at the gate of a farm: four poles, a roof of reeds, two shelves, the tin with the slit and nobody to watch over it."""
    p = Piece("banchetto_podere_%d" % level, W, ao=False)
    for k, (x, z, y) in enumerate(((1, 2, 27.4), (29.4, 2, 27.4), (1, 13, 30), (29.4, 13, 30))):
        p.box("palo_%d" % k, (x, 0, z), (x + 1.6, y, z + 1.6), POLE, SIDES + " up")
    p.box("tetto", (0, 28.3, 0), (32, 29.2, 16), REED, ALL, turn=("x", -12, (16, 28.8, 8)))
    p.box("tetto_canna", (0, 27.5, 0.3), (32, 28.4, 1.2), POLE, ALL)
    p.box("piano", (1.2, 10, 3), (30.8, 11.2, 14.4), WOOD, ALL), p.box("ripiano", (1.6, 3, 4.4), (30.4, 4, 13.6), WOOD, ALL)
    p.box("sponda", (1.4, 7.6, 3.2), (30.6, 10, 3.8), WOOD, "north south down")
    p.box("cartello", (4.6, 19.6, 1.3), (27.4, 27.4, 2), SIGN, "north", {"north": SIGN}), p.box("cartello_retro", (4.4, 19.4, 1.8), (27.6, 27.6, 2.2), WOOD, "south east west up down")
    p.box("cassetta", (25.4, 11.2, 5), (29.6, 15, 8.4), TIN, ALL), p.box("cassetta_fessura", (26.4, 15, 6.4), (28.6, 15.15, 7), IRON, "up"), p.box("lucchetto", (27, 12.4, 4.5), (28, 13.8, 5), IRON, ALL)
    p.box("lavagna", (20.6, 11.2, 11), (24.6, 16.6, 11.6), SLATE, "north south up", {"south": WOOD}, turn=("x", -10, (22, 11.2, 11)))
    if level == 0:  # two empty crates, one in the other
        crate(p, "vuota_a", 3, 5.2, None), crate(p, "vuota_b", 12, 6.4, None, 7.6, 5.2)
    if level >= 1:
        crate(p, "pomodori", 2.4, 3.8, TOMATO, lean=-6)
    if level >= 2:
        crate(p, "melanzane", 11.6, 3.8, DARK, lean=-6), crate(p, "sotto_a", 3, 5.6, CITRUS, 9, 6.4, 4)
    if level >= 3:
        crate(p, "arance", 3.4, 9.4, CITRUS, 8, 4.8, 11.2, 5.4), crate(p, "verdure", 12.2, 9.6, DARK, 7.4, 4.6, 11.2, 5.4), crate(p, "sotto_b", 13, 5.6, TOMATO, 9, 6.4, 4)
        for k, x in enumerate((23.2, 25.8, 28.2)):
            p.box("bottiglia_%d" % k, (x, 4, 6.4 + k % 2 * 2), (x + 1.8, 7.6, 8.2 + k % 2 * 2), OIL, SIDES + " up"), p.box("collo_%d" % k, (x + 0.6, 7.6, 7 + k % 2 * 2), (x + 1.2, 9, 7.6 + k % 2 * 2), OIL, SIDES + " up")
    p.write()


def stay_sign():
    p = Piece("cartello_agriturismo", W, ao=False)
    for k, x in enumerate((-2.4, 16.6)):
        p.box("palo_%d" % k, (x, 0, 7), (x + 1.8, 28, 8.8), POLE, SIDES + " up")
    p.box("tavola", (-3.6, 14.6, 6.4), (19.6, 26.2, 7), STAY, "north", {"north": STAY}), p.box("tavola_retro", (-3.8, 14.4, 6.8), (19.8, 26.4, 7.3), WOOD, "south east west up down")
    p.box("tettoia", (-4.6, 26.4, 4.6), (20.6, 27.4, 10.4), WOOD, ALL, turn=("x", -8, (8, 27, 7.5)))
    p.box("vaso", (5.6, 0, 5.2), (10.4, 4, 10), TIN, SIDES), p.box("terra", (6, 3.4, 5.6), (10, 3.6, 9.6), POLE, "up")
    for k, a in enumerate((45, -45)):
        p.box("pianta_%d" % k, (3.6, 3.6, 7.6), (12.4, 10, 7.62), VINE, "north south", turn=("y", a, (8, 3.6, 7.6)))
    p.write()


def pergola():
    """The roof of a pergola, a cell at a time: two beams, the reeds across, the vine over it all and some bunches that hang; the same with the head of a post in it."""
    for post in (False, True):
        pergola_cell(post)
    p = Piece("palo_pergola", W, ao=False)
    p.box("palo", (6.6, 0, 6.6), (9.4, 32, 9.4), POLE, SIDES), p.box("sasso", (5, 0, 5), (11, 2, 11), IRON, SIDES + " up")
    for k, y in enumerate((3, 14)):
        p.box("tralcio_%d" % k, (3.4, y, 6.2), (12.6, y + 11, 6.22), VINE, "north south", turn=("y", 30 + 50 * k, (8, y, 8)))
    p.write()


def pergola_cell(post):
    p = Piece("pergolato_palo" if post else "pergolato", W, ao=False)
    if post:
        p.box("palo", (6.6, 0, 6.6), (9.4, 14, 9.4), POLE, SIDES + " up down"), p.box("saetta", (7.2, 0, 7.2), (8.8, 11, 8.8), POLE, ALL, turn=("z", 45, (8, 2, 8)))
    for k, z in enumerate((3, 11.4)):
        p.box("trave_%d" % k, (0, 11, z), (16, 12.8, z + 1.8), POLE, ALL)
    for k, x in enumerate((1.6, 7.2, 12.8)):
        p.box("canna_%d" % k, (x, 12.8, 0), (x + 1.2, 13.8, 16), REED, ALL)
    p.box("tralcio", (7.5, 12.8, 7.5), (8.5, 15.32, 8.5), POLE, SIDES), p.box("foglie", (0, 14, 0), (16, 14.02, 16), VINE, "up down"), p.box("foglie_alte", (1, 15.3, 1), (15, 15.32, 15), VINE, "up down", turn=("y", 45, (8, 15.3, 8)))
    for k, (x, z, high) in enumerate(((3.6, 6.4, 5), (11, 2.2, 4), (8.4, 12.6, 4.4))):
        p.box("grappolo_%d" % k, (x, 13 - high, z), (x + 2.2, 13, z + 2.2), GRAPE, SIDES + " down"), p.box("grappolo_punta_%d" % k, (x + 0.6, 11.6 - high, z + 0.6), (x + 1.6, 13 - high, z + 1.6), GRAPE, SIDES + " down")
    for k, (x, a) in enumerate(((5, 20), (12, -25))):
        p.box("pampino_%d" % k, (x - 4, 8.6, 8), (x + 4, 14, 8.02), VINE, "north south", turn=("y", a, (x, 11, 8)))
    p.write()


# ---------------------------------------------------------------- the fair, the mill, the fire

def fair_textures():
    rng = random.Random(2600)
    s = Sheet(64, 64, 9140)
    for y in range(16):
        for x in range(16):
            for k, (a, b) in enumerate((("#7A2438", "#F2E8D2"), ("#5C6E24", "#F2E8D2"), ("#C07A2A", "#F2E8D2"))):
                s.px(k * 16 + x, y, shade(hexc(a if (x // 4) % 2 else b), 1.05 - 0.02 * (x % 4) - 0.012 * y))  # the striped cloth of each booth

    def banner(ground, word, under):
        def draw(d, w, h):
            d.rectangle((0, 0, w, h), fill=ground)
            d.rectangle((4, 4, w - 5, h - 5), outline="#F2E3B0", width=4)
            middle(d, (0, 2, w, h * 0.62), word, BOLD, 40, "#FFF6DC")
            middle(d, (0, h * 0.54, w, h - 4), under, HAND, 24, "#F2E3B0")
        return draw
    lettering(s, 0, 16, 32, 12, banner("#7A2438", "VINO", "novu e vecchiu"))
    lettering(s, 32, 16, 32, 12, banner("#5C6E24", "OLIO", "di prima cugghiuta"))
    lettering(s, 0, 28, 32, 12, banner("#C07A2A", "TERRA", "frutta, meli, capperi"))

    def wide(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F4EAD0")
        d.rectangle((0, 0, w, 10), fill="#5C6E24"), d.rectangle((0, h - 11, w, h), fill="#7A2438")
        middle(d, (0, 8, w, h * 0.64), "FIERA DELL'OLIO E DEL VINO", BOLD, 33, "#4A2A20")
        middle(d, (0, h * 0.56, w, h - 10), "assaggi, attrezzi, sementi", HAND, 28, "#5C6E24")
    lettering(s, 0, 40, 64, 14, wide)

    def paper(d, w, h):
        d.rectangle((0, 0, w, h), fill="#FBF6E4")
        d.rectangle((6, 6, w - 7, h - 7), outline="#B9983E", width=4)
        middle(d, (0, 8, w, h * 0.42), "DIPLOMA", BOLD, 22, "#6A4A1E")
        for k in range(3):
            d.line((w * 0.2, h * (0.5 + k * 0.1), w * 0.8, h * (0.5 + k * 0.1)), fill="#A89C84", width=4)
        d.ellipse((w * 0.68, h * 0.68, w * 0.86, h * 0.92), fill="#B3402A")
    lettering(s, 32, 28, 16, 12, paper)
    smooth(s, 48, 0, 56, 8, "#5E7E34", 1.34, 0.7), smooth(s, 56, 0, 64, 8, "#5A1E30", 1.3, 0.74), smooth(s, 48, 8, 56, 16, "#D8B24A", 1.24, 0.8), smooth(s, 56, 8, 64, 16, "#F4EFE2", 1.06, 0.9)
    smooth(s, 48, 28, 56, 36, "#8A5E38", 1.1, 0.82), smooth(s, 56, 28, 64, 36, "#C8A66A", 1.12, 0.84)
    for y in range(10):  # wood that has burnt, ashes
        for x in range(32):
            ember = (x * 7 + y * 5) % 29 == 0
            s.px(x, 54 + y, hexc("#D8622A") if ember and x < 16 else shade(hexc("#2A2624" if x < 16 else "#8E8A86"), 0.7 + rng.random() * 0.6))
    for y in range(4):
        for x in range(16):
            s.px(48 + x, 36 + y, shade(hexc("#E8DCC0"), 0.95 + rng.random() * 0.1))
    s.save(F)


CLOTH = [R(F, k * 16, 0, k * 16 + 16, 16) for k in range(3)]
BANNER = [R(F, 0, 16, 32, 28), R(F, 32, 16, 64, 28), R(F, 0, 28, 32, 40)]
ACROSS, DIPLOMA = R(F, 0, 40, 64, 54), R(F, 32, 28, 48, 40)
GREEN_GLASS, WINE, GOLD, WHITE = R(F, 48, 0, 56, 8), R(F, 56, 0, 64, 8), R(F, 48, 8, 56, 16), R(F, 56, 8, 64, 16)
BROWN, PALE, CHAR, ASH = R(F, 48, 28, 56, 36), R(F, 56, 28, 64, 36), R(F, 0, 54, 16, 64), R(F, 16, 54, 32, 64)


def booth(k, name):
    """A booth of the fair: the counter with its cloth, the front with the word, what one tastes on it."""
    p = Piece("stand_fiera_" + name, F, ao=False)
    for n, (x, z) in enumerate(((0.6, 1.6), (30, 1.6), (0.6, 13), (30, 13))):
        p.box("montante_%d" % n, (x, 0, z), (x + 1.4, 30, z + 1.4), PALE, SIDES)
    p.box("tetto_a", (0, 29.6, 0), (32, 30.6, 8.4), CLOTH[k], ALL, turn=("x", 14, (16, 30.4, 8))), p.box("tetto_b", (0, 29.6, 7.6), (32, 30.6, 16), CLOTH[k], ALL, turn=("x", -14, (16, 30.4, 8)))
    p.box("insegna", (2, 21.4, 1), (30, 28.6, 1.7), BANNER[k], "north", {"north": BANNER[k]}), p.box("insegna_retro", (2, 21.4, 1.5), (30, 28.6, 1.9), PALE, "south east west up down")
    p.box("banco", (1.4, 12.4, 2), (30.6, 13.4, 13.6), PALE, ALL), p.box("telo", (1.2, 1.4, 1.8), (30.8, 13.2, 2.2), CLOTH[k], "north south"), p.box("telo_a", (1.2, 1.4, 2.2), (1.5, 13.2, 13.4), CLOTH[k], "east west"), p.box("telo_b", (30.5, 1.4, 2.2), (30.8, 13.2, 13.4), CLOTH[k], "east west")
    if name in ("vino", "olio"):
        paint = WINE if name == "vino" else GREEN_GLASS
        for n in range(5):
            x, z = 4 + n * 3.1, 9.6 - n % 2 * 1.6
            p.box("bottiglia_%d" % n, (x, 13.4, z), (x + 2, 17.6, z + 2), paint, SIDES + " up"), p.box("collo_%d" % n, (x + 0.6, 17.6, z + 0.6), (x + 1.4, 20, z + 1.4), paint, SIDES), p.box("tappo_%d" % n, (x + 0.5, 20, z + 0.5), (x + 1.5, 20.7, z + 1.5), GOLD, SIDES + " up")
            p.box("etichetta_%d" % n, (x - 0.05, 14.4, z - 0.05), (x + 2.05, 16.4, z + 2.05), WHITE, SIDES)
        p.box("vassoio", (20.4, 13.4, 4), (28.6, 13.9, 9.6), BROWN, ALL)
        for n in range(4):
            x, z = 21.2 + n % 2 * 3.8, 4.7 + n // 2 * 2.4
            p.box("assaggio_%d" % n, (x, 13.9, z), (x + 1.6, 15.7, z + 1.6), WHITE if name == "olio" else paint, SIDES + " up")
        if name == "olio":
            p.box("pane", (22, 13.4, 10), (28, 15.4, 13), PALE, ALL)
        else:
            for n in range(2):
                p.box("cassetta_%d" % n, (22.4, 13.4 + n * 2.4, 10), (28.4, 15.6 + n * 2.4, 13), BROWN, ALL)
    else:
        for n, (x, paint) in enumerate(((3.4, GOLD), (10.4, WINE), (17.4, GREEN_GLASS))):
            p.box("cesto_%d" % n, (x, 13.4, 4), (x + 5.8, 16, 9.4), BROWN, SIDES), p.box("frutti_%d" % n, (x + 0.4, 15.6, 4.4), (x + 5.4, 16.8, 9), paint, SIDES + " up"), p.box("frutti_alti_%d" % n, (x + 1.6, 16.8, 5.4), (x + 4.2, 17.8, 8), paint, SIDES + " up")
        for n in range(4):
            x = 24.4 + n % 2 * 2.8
            p.box("vaso_%d" % n, (x, 13.4, 4.4 + n // 2 * 3), (x + 2.2, 16.2, 6.6 + n // 2 * 3), GOLD if n % 3 else WINE, SIDES), p.box("coperchio_%d" % n, (x - 0.1, 16.2, 4.3 + n // 2 * 3), (x + 2.3, 16.9, 6.7 + n // 2 * 3), WHITE, SIDES + " up")
    p.write()


def fair_things():
    p = Piece("striscione_fiera", F, ao=False)
    for k, x in enumerate((-1, 47)):
        p.box("palo_%d" % k, (x if k == 0 else x - 1, 0, 7), (x + 2 if k == 0 else x + 1, 44, 9), BROWN, SIDES + " up"), p.box("pomo_%d" % k, (x - 0.4 if k == 0 else x - 1.4, 44, 6.6), (x + 2.4 if k == 0 else x + 1.4, 46, 9.4), GOLD, SIDES + " up")
    p.box("telo", (1, 31, 7.9), (46, 42.4, 8.1), ACROSS, "north south", {"north": ACROSS, "south": ACROSS})
    p.write()
    p = Piece("diploma_cornice", F, ao=False)
    p.box("cornice", (1, 3, 15), (15, 13.6, 16), BROWN, "north south east west up down"), p.box("foglio", (1.8, 3.8, 14.9), (14.2, 12.8, 15), DIPLOMA, "north")
    p.write()
    p = Piece("fascine_bruciate", F, ao=False)
    p.box("cenere", (1, 0, 1), (15, 0.6, 15), ASH, SIDES + " up"), p.box("cenere_alta", (3.4, 0.6, 4), (12.4, 1.6, 12), ASH, SIDES + " up", turn=("y", 22.5, (8, 0, 8)))
    for k, (x, z, a, y) in enumerate(((2, 4, 12, 1), (3, 7, -18, 1.4), (1.6, 10.4, 30, 0.8), (4, 6, 68, 2.4), (3, 9, -50, 2.2))):
        p.box("ramo_%d" % k, (x, y, z), (x + 11, y + 1.3, z + 1.3), CHAR, ALL, turn=("y", a, (8, y, 8)))
    p.write()


def mill_textures():
    rng = random.Random(2610)
    s = Sheet(64, 64, 9150)
    for y in range(32):
        for x in range(32):
            row = y // 8
            joint = y % 8 == 7 or (x + row * 7) % 13 == 12
            s.px(x, y, shade(hexc("#A98C5E" if joint else "#D2B682"), (0.9 + rng.random() * 0.16) * (0.94 if y > 24 else 1)))
    for y in range(16):
        for x in range(16):
            s.px(32 + x, y, shade(hexc("#C0633E"), (0.74 if y % 5 == 4 else 1.1 - 0.05 * (y % 5)) * (1.0 if (x + y // 5 * 3) % 6 else 0.8)))
            s.px(48 + x, y, shade(hexc("#9A958A"), 0.84 + rng.random() * 0.3))  # the stone of the wheel
            s.px(32 + x, 16 + y, shade(hexc("#241C18"), 1 + rng.random() * 0.2))
            s.px(48 + x, 16 + y, shade(hexc("#7A5A3A"), (0.8 if x % 4 == 3 else 1.04) * (0.94 + rng.random() * 0.1)))
    smooth(s, 0, 32, 8, 40, "#4A4F55", 1.14, 0.8), smooth(s, 8, 32, 16, 40, "#A8A23A", 1.3, 0.76), smooth(s, 16, 32, 24, 40, "#8E7A4A", 1.1, 0.8), smooth(s, 24, 32, 32, 40, "#B9BEC2", 1.16, 0.8)
    round_things(s, 32, 32, ("#4A5A2A", "#5E6E34", "#38301E", "#6E7E3C"), rng, 2)
    s.save(O)


def mill():
    """A small mill of one's own: the room of tufa, the stone wheel in its basin, the mats one on the other under the screw, the steel jar of the oil outside."""
    wall, tile, stone, dark, wood = R(O, 0, 0, 32, 32), R(O, 32, 0, 48, 16), R(O, 48, 0, 64, 16), R(O, 32, 16, 48, 32), R(O, 48, 16, 64, 32)
    iron, oil, mat, steel, olives = R(O, 0, 32, 8, 40), R(O, 8, 32, 16, 40), R(O, 16, 32, 24, 40), R(O, 24, 32, 32, 40), R(O, 32, 32, 48, 48)
    p = Piece(O, O, ao=False)
    p.box("retro", (1, 0, 29), (31, 21, 31), wall, SIDES), p.box("fianco_a", (1, 0, 4), (3, 21, 29), wall, "east west north"), p.box("fianco_b", (29, 0, 4), (31, 21, 29), wall, "east west north")
    for k, (z0, z1, y) in enumerate(((8, 26, 22.6), (13, 21, 24))):
        p.box("timpano_a_%d" % k, (1, 21 if k == 0 else 22.6, z0), (3, y, z1), wall, SIDES + " up"), p.box("timpano_b_%d" % k, (29, 21 if k == 0 else 22.6, z0), (31, y, z1), wall, SIDES + " up")
    p.box("fronte_a", (3, 0, 4), (5, 21, 6), wall, "north south east"), p.box("fronte_b", (25, 0, 4), (29, 21, 6), wall, "north south west"), p.box("architrave", (5, 17, 4), (25, 21, 6), wall, "north south down")
    p.box("trave", (4, 15.6, 3.4), (26, 17.4, 4.6), wood, ALL)
    p.box("pavimento", (3, 0, 6), (29, 0.4, 29), dark, "up"), p.box("buio", (3, 0.4, 26), (29, 21, 29), dark, "north")
    p.box("vasca", (5.4, 0.4, 7.6), (17.4, 4.4, 19.6), stone, SIDES + " up"), p.box("olive", (6.4, 4.4, 8.6), (16.4, 5, 18.6), olives, SIDES + " up")
    half = 4.6 * 0.414
    for k, (dy, dx, a) in enumerate(((4.6, half, 0), (half, 4.6, 0), (4.6, half, 45), (half, 4.6, 45))):  # the wheel, standing
        d = 0.02 if a else 0
        p.box("macina_%d" % k, (11.4 - dx, 9.6 - dy, 11.6 + d), (11.4 + dx, 9.6 + dy, 14.6 - d), stone, ALL, **(dict(turn=("z", a, (11.4, 9.6, 13))) if a else {}))
    p.box("asse", (10.7, 5, 12.4), (12.1, 16, 13.8), iron, SIDES)
    p.box("pressa_base", (18.6, 0.4, 8), (25, 3, 15), iron, ALL)
    for k in range(6):
        p.box("fiscolo_%d" % k, (19.2, 3 + k * 1.4, 8.6), (24.4, 4.2 + k * 1.4, 14.4), mat, ALL)
    p.box("pressa_piatto", (18.8, 11.6, 8.2), (24.8, 12.8, 14.8), iron, ALL), p.box("pressa_vite", (21, 12.8, 10.8), (22.6, 17, 12.4), steel, SIDES)
    p.box("canale", (20.8, 1.6, 5), (22.8, 2.4, 8), oil, ALL), p.box("filo_olio", (21.5, 0.6, 5), (22.1, 1.6, 5.4), oil, SIDES), p.box("catino", (19.8, 0, 3), (23.8, 1.6, 6), steel, SIDES), p.box("catino_olio", (20.2, 1.2, 3.4), (23.4, 1.3, 5.6), oil, "up")
    p.box("tetto_a", (0, 24.6, 2), (32, 26, 18), tile, ALL, turn=("x", -13, (16, 25, 17))), p.box("tetto_b", (0, 24.6, 16), (32, 26, 32), tile, ALL, turn=("x", 13, (16, 25, 17)))
    p.box("fusto", (26.4, 0, -0.6), (31.4, 8, 4), steel, SIDES + " up"), p.box("fusto_coperchio", (27, 8, 0), (30.8, 8.8, 3.4), steel, SIDES + " up"), p.box("rubinetto", (28.4, 1.4, -1.6), (29.4, 2.4, -0.6), iron, ALL)
    p.box("cassetta_a", (0.6, 0, 0), (6.6, 3.2, 3.6), wood, SIDES), p.box("cassetta_olive", (1, 2.8, 0.4), (6.2, 3.3, 3.2), olives, "up")
    p.sposta(dz=-16).write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "vendere")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    stand_textures(), fair_textures(), mill_textures()
    cards()
    for k in range(4):
        stand(k)
    stay_sign(), pergola()
    for k, name in enumerate(("vino", "olio", "terra")):
        booth(k, name)
    fair_things(), mill()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
