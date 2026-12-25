#!/usr/bin/env python3
"""
The shops that open where the town has a rolling shutter down (phase 22 [CO-22...CO-50]): in their hours the shutter goes up, and in its three columns there are two windows with the goods on
their shelves, the door with a curtain of beads, the board with what they sell, the box of the shutter above. Drawn facing north, who comes at z = 0, the wall at z = 16; three columns wide and
three blocks high, never farther out than a hand. No brand, no name of anybody.

    python tools/gen_vetrine_aperte.py                draws the textures and writes the drafts (.../block/vetrine)
    python tools/blockbench_mcp.py porta vetrine      takes them through the MCP: projects, checks, exports
    python tools/collauda_modello.py unisci NAME...   a small pin for what is left in the air (StaccatiTest says which)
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
from gen_paese import BOLD, HAND, NARROW, board, middle
from gen_rifatti import shade, smooth

draft.OUT = os.path.join(PACK, "models", "block", "vetrine")
M = "bottega_merce"
SIDES = "north south east west"
COLOURS = {"pane": "#C98A45", "crosta": "#A8652C", "panna": "#F3EBD8", "ricotta": "#FBF8EF", "cialda": "#B9753A", "marzapane": "#8FBF6A", "candito": "#D2473A", "arancia": "#E5872B", "limone": "#EBCB3A", "pomodoro": "#C93A2C",
           "melanzana": "#4B2E57", "verdura": "#5C8C3C", "foglia": "#3F7A3A", "rosa": "#E2869B", "viola": "#8A5AA0", "giallo": "#E9BE3B", "rosso": "#B9302A", "blu": "#2F5E95", "celeste": "#8DBBD6", "verde": "#3E7C5A",
           "bianco": "#F4F3EE", "nero": "#1D1E22", "grigio": "#8B9095", "acciaio": "#BFC6CB", "ferro": "#4A4E54", "ottone": "#C09A48", "oro": "#D8B048", "noce": "#6B4428", "legno": "#A97B4B", "cuoio": "#8A4B26",
           "cartone": "#B98D5C", "carta": "#F0EADA", "vetro": "#B7D3D2", "miele": "#D8942E", "erba": "#9AAA5E", "lavanda": "#A79AC8", "corda": "#CDB487", "stoffa_a": "#C2566A", "stoffa_b": "#4E7FA6", "stoffa_c": "#D9A441",
           "stoffa_d": "#6E9A6A", "pelle": "#D9A680", "orso": "#9A6A3C", "schermo": "#22384E", "luce": "#FFF2C4", "ghiaccio": "#DDEBF0", "caffe": "#3B2418", "fragola": "#DE6E7C", "pistacchio": "#A9BF6C", "cioccolato": "#5B3622"}
CELL = {n: (k % 8 * 16, k // 8 * 16) for k, n in enumerate(COLOURS)}
OBLO, QUADRANTE, FOTO = (32, 112), (48, 112), (64, 112)
draft.SIZES.update({M: 128})


def c(name):
    x, y = CELL[name]
    return R(M, x + 1, y + 1, x + 15, y + 15, True)


def common():
    s = Sheet(128, 128, 7900)
    for n, col in COLOURS.items():
        x, y = CELL[n]
        smooth(s, x, y, x + 16, y + 16, col, 1.12, 0.82, spread=0.05 if n in ("pane", "crosta", "verdura", "foglia", "erba", "corda", "legno", "noce", "orso") else 0.02)
    for (x0, y0), kind in ((OBLO, 0), (QUADRANTE, 1), (FOTO, 2)):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if kind == 0:
                    col = "#E9ECEE" if d > 7 else "#AEB6BC" if d > 5.4 else "#5E8FB0" if y > 8 + math.sin(x) else "#24323E"
                elif kind == 1:
                    col = "#8A5A2E" if d > 7.2 else "#F7F2E2"
                else:
                    col = "#8FB6CC" if y < 6 else "#C9A67A" if y < 9 else "#6E8A5A"
                    if 5 <= x <= 10 and 4 <= y <= 12:
                        col = "#D9A680" if y < 8 else "#7A3B45"
                s.px(x0 + x, y0 + y, hexc(col))
    x0, y0 = QUADRANTE
    for k in range(12):
        a = math.pi * k / 6
        s.px(x0 + int(round(7.5 + 5.6 * math.sin(a))), y0 + int(round(7.5 - 5.6 * math.cos(a))), hexc("#2A2320"))
    for k in range(5):
        s.px(x0 + 7, y0 + 7 - k, hexc("#2A2320")), s.px(x0 + 7 + min(3, k), y0 + 7 + k // 2, hexc("#2A2320"))
    s.save(M)


def trade_sheet(name, word, wall, frame, sign, ink, beads, wares, seed):
    """The sheet of a trade: what one sees inside, the board, the curtain, the paint of the frame."""
    t = "bottega_aperta_" + name
    draft.SIZES[t] = 128
    rng = random.Random(seed)

    def draw(d):
        w = hexc(wall)[:3]
        for y in range(0, 304):  # the room: lit from above, darker at the end
            k = 0.96 - 0.5 * (y / 304) ** 1.4
            d.line((0, y, 383, y), fill=tuple(int(v * k) for v in w))
        for y in (74, 140, 206):
            d.rectangle((0, y, 383, y + 6), fill="#5A3B24")
            x = 6
            while x < 372:
                wide, high = rng.randrange(10, 26), rng.randrange(18, 50)
                if not 136 < x < 236:
                    col = tuple(int(v * 0.62) for v in hexc(COLOURS[rng.choice(wares)])[:3])
                    d.rectangle((x, y - high, x + wide, y), fill=col), d.rectangle((x, y - high, x + 3, y), fill=tuple(min(255, int(v * 1.3)) for v in col))
                x += wide + rng.randrange(3, 9)
        d.rectangle((130, 0, 253, 303), fill="#2A211C")  # through the door: the counter at the end, the lamp
        d.rectangle((146, 210, 238, 303), fill="#4A3222"), d.rectangle((146, 204, 238, 214), fill="#8A6238")
        for r, col in ((40, "#4A3B28"), (28, "#7A6238"), (17, "#C9A85C"), (9, "#FFF0BE")):
            d.ellipse((192 - r, 60 - r, 192 + r, 60 + r), fill=col)
        d.rounded_rectangle((0, 320, 383, 375), 6, fill=sign)
        d.rounded_rectangle((5, 325, 378, 370), 4, outline=ink, width=3)
        size = 44
        while size > 18 and d.textlength(word, font=__import__("gen_paese").font(BOLD, size)) > 340:
            size -= 2
        middle(d, (0, 318, 383, 376), word, BOLD, size, ink)
        for k in range(8):  # the curtain: strings of beads two pixels wide, one sees between them
            for j in range(38):
                col = hexc(beads[(j // 4 + (k * 3 % 4) // 2) % len(beads)])[:3]
                f = 1.0 if j % 2 else 0.86
                d.rectangle((388 + k * 16, j * 8, 388 + k * 16 + 7, j * 8 + 7), fill=tuple(int(v * f) for v in col))
        for k in range(17):  # a little of the street in the glass, in a corner
            d.rectangle((484 - k * 4, 324 + k * 4, 487 - k * 4, 327 + k * 4), fill="#E6F0F0")
        for k in range(9):
            d.rectangle((496 - k * 4, 328 + k * 4, 499 - k * 4, 331 + k * 4), fill="#E6F0F0")
    board(t, draw, seed, 0.02, "#6A655C", (128, 128))
    # the paints of the frame are put on afterwards, smooth
    from PIL import Image
    path = os.path.join(draft.ART, "textures", t + ".png")
    im = Image.open(path).convert("RGBA")
    for k, col in enumerate((frame, "#6E6A62", "#A9B0B5")):
        base = hexc(col)[:3]
        for y in range(16):
            for x in range(16):
                f = (1.1 - 0.24 * y / 15) * (1 + rng.uniform(-0.03, 0.03)) * (0.8 if k == 2 and y % 4 == 3 else 1)
                im.putpixel((k * 16 + x, 100 + y), tuple(max(0, min(255, int(v * f))) for v in base) + (255,))
    im.save(path)
    return t


class Vetrina:
    """Two windows, each with a low shelf and a high one; a door between them."""
    LEFT, RIGHT = (32.6, 46.6), (1.4, 15.4)  # who looks at it has x = 0 on their right
    LOW, HIGH = 7.0, 21.0

    def __init__(self, name, sheet):
        self.p, self.t, self.n = Piece("bottega_aperta_" + name, sheet, M, ao=False), sheet, 0
        t, p = sheet, self.p
        frame, stone, metal = R(t, 0, 100, 16, 116, True), R(t, 16, 100, 32, 116, True), R(t, 32, 100, 48, 116, True)
        p.box("interno", (0, 0, 15.7), (48, 37.6, 15.95), R(t, 0, 0, 96, 75), "north")
        for k, x in enumerate((0, 15.4, 31.2, 46.6)):
            p.box("montante_%d" % k, (x, 0, 10.6), (x + 1.4, 37.6, 15.8), frame, "north east west")
        for k, x in enumerate((1.4, 32.6)):
            p.box("zoccolo_%d" % k, (x, 0, 10.9), (x + 14, 6.2, 15.7), stone, "north up")
            p.box("davanzale_%d" % k, (x - 0.2, 6.2, 10.3), (x + 14.2, 7, 15.7), frame, "north up down")
            p.box("ripiano_%d" % k, (x, 20.4, 12), (x + 14, 21, 15.7), c("vetro"), "north up down")
            p.box("riflesso_%d" % k, (x, 7.2, 11.1), (x + 14, 37.4, 11.1), R(t, 98, 80, 126, 118), "north")
        p.box("soglia", (16.8, 0, 11.4), (31.2, 0.8, 15.7), stone, "north up")
        p.box("tenda", (16.8, 0.8, 13.2), (31.2, 37.4, 13.2), R(t, 97, 0, 127, 75), "north south")
        p.box("architrave", (0, 37.4, 10.4), (48, 38.2, 15.8), frame, "north up down east west")
        p.box("insegna", (0.4, 38.2, 11.2), (47.6, 44.6, 15.8), frame, "north east west up down", {"north": R(t, 0, 80, 96, 94)})
        p.box("cassonetto", (0, 44.6, 9.6), (48, 48, 16), metal, "north east west up down")

    def b(self, what, x, y, w, h, d, z=None, other=None, turn=None, faces=None):
        """A thing: its middle in x, the shelf in y, how wide, high and deep; as far from the glass as one likes."""
        z0 = 13.4 - d / 2 if z is None else z
        self.n += 1
        paint = c(what) if isinstance(what, str) else what
        if isinstance(turn, (int, float)):
            turn = ("z", turn, (x, y + h / 2, z0 + d / 2))
        self.p.box("merce_%d" % self.n, (x - w / 2, y, z0), (x + w / 2, y + h, z0 + d), paint, faces or "north east west up" + (" down" if y > 21.2 or turn else ""), other or {}, turn=turn)

    def row(self, side, y, n, fn):
        """Some things in a row on a shelf: {@code fn(k, x)}."""
        x0, x1 = side
        for k in range(n):
            fn(k, x1 - (k + 0.5) * (x1 - x0) / n)

    # what there may be ------------------------------------------------------------------

    def manichino(self, x, colour, skirt=None, wide=0.0, tie=None):
        y = self.LOW
        self.b("noce", x, y, 3.6, 0.6, 3), self.b("ferro", x, y + 0.6, 0.7, 6 if not skirt else 2, 0.7)
        if skirt:
            for k in range(3):
                self.b(skirt, x, y + 1.6 + k * 3.4, 7.2 + wide * (3 - k) / 1.6, 3.5, 3.6)
        body = y + (11.6 if skirt else 6.4)
        self.b(colour, x, body, 5, 4, 2.8), self.b(colour, x, body + 4, 6.6, 4.4, 3), self.b("pelle", x, body + 8.4, 1.7, 1.6, 1.6)
        for k in (-1, 1):
            self.b(colour, x + k * 4, body + 1.8, 1.5, 6.4, 2, turn=-k * 5)
        if tie:
            self.b(tie, x, body + 3.4, 0.8, 4.8, 0.2, z=11.75)

    def bottiglia(self, x, y, col, h=6.0):
        self.b(col, x, y, 1.7, h * 0.66, 1.7), self.b(col, x, y + h * 0.66, 0.8, h * 0.34, 0.8)

    def vaso(self, x, y, col, lid="noce", w=2.6, h=4.0):
        self.b(col, x, y, w, h, w), self.b(lid, x, y + h, w * 0.8, 0.8, w * 0.8)

    def scarpa(self, x, y, col, heel=False):
        self.b(col, x, y + (1.4 if heel else 0.5), 1.8, 1.2, 4.4, turn=("x", 14, (x, y + 1.4, 13.4)) if heel else None), self.b(col, x, y + (2 if heel else 1.2), 1.8, 1.6, 1.8, z=13.8)
        if heel:
            self.b("nero", x, y, 0.5, 2, 0.5, z=14.8)
        else:
            self.b("nero", x, y, 1.9, 0.5, 4.5)

    def pianta(self, x, y, flower, pot="crosta", h=5.0):
        self.b(pot, x, y, 3, 2.6, 2.8), self.b("foglia", x, y + 2.6, 3.6, h * 0.5, 2.6)
        for k, (dx, dy) in enumerate(((-1.3, 0), (1.2, 0.5), (0, 1.5), (-0.4, -0.7), (1.7, -0.9))):
            self.b(flower, x + dx, y + 2.6 + h * 0.45 + dy, 1.4, 1.4, 1.4, z=12 + k % 3 * 0.5)

    def cassetta(self, x, y, col, leaf=True):
        self.b("legno", x, y, 6.4, 2, 3.4)
        for k in range(3):
            self.b(col, x - 2 + 2 * k, y + 1.8, 1.9, 1.8, 1.9, z=12)
            self.b(col, x - 1.4 + 1.6 * k, y + 2.4, 1.8, 1.8, 1.7, z=13.6)
        if leaf:
            self.b("foglia", x + 1.8, y + 3.8, 1.8, 0.5, 1.2)

    def cornice(self, x, y, w, h, col, inside):
        self.b(col, x, y, w, h, 0.8, z=14)
        self.b(inside, x, y + 0.7, w - 1.4, h - 1.4, 0.1, z=13.92, faces="north")

    def anello(self, x, y, r, cols):
        """A ring standing up: eight pieces."""
        for k in range(8):
            a = math.radians(k * 45)
            cx, cy, col = x + r * math.sin(a), y + r + r * math.cos(a), cols[k % len(cols)]
            if k % 4 == 2:  # the two sides
                self.b(col, cx, cy - r * 0.43, 1.6, r * 0.86, 1.4)
            else:
                self.b(col, cx, cy - 0.8, r * 0.86, 1.6, 1.4, turn=0 if k % 2 == 0 else -45 if k in (1, 5) else 45)


def goods(v, name):
    L, Rr, lo, hi, rng = v.LEFT, v.RIGHT, v.LOW, v.HIGH, random.Random(name)
    ml, mr = sum(L) / 2, sum(Rr) / 2
    both = (L, Rr)
    some = lambda *names: rng.choice(names)
    if name == "pane":
        for s in both:
            v.row(s, lo, 2, lambda k, x: (v.b("crosta", x, lo, 6, 2.6, 3.4), v.b("pane", x, lo + 2.6, 4.6, 1, 2.6)))
            v.row(s, lo + 5.4, 1, lambda k, x: (v.b("legno", x, lo + 4.6, 12, 0.6, 3.6), [v.b("pane", x - 4.2 + 2.8 * j, lo + 5.2, 2.4, 1.9, 2.6) for j in range(4)]))
            v.row(s, hi, 5, lambda k, x: v.b(some("pane", "crosta"), x, hi, 1.7, rng.uniform(7, 10), 1.7, turn=rng.uniform(-6, 6)))
    elif name == "dolci":
        for s in both:
            v.b("bianco", sum(s) / 2, lo, 12.6, 0.6, 3.8)
            v.row(s, lo, 5, lambda k, x: (v.b("cialda", x, lo + 0.6, 1.5, 1.5, 2.8), v.b("ricotta", x, lo + 0.8, 1.1, 1.1, 3.4)))
        v.b("marzapane", ml, lo + 4.4, 8, 3, 3.6), v.b("ricotta", ml, lo + 7.4, 8.4, 0.8, 3.8), v.b("candito", ml, lo + 8.2, 1.6, 1.2, 1.6)
        v.b("panna", mr, lo + 4.4, 8.6, 2.4, 3.6), v.b("fragola", mr, lo + 6.8, 6, 2.4, 3), v.b("panna", mr, lo + 9.2, 3.6, 2, 2.4), v.b("candito", mr, lo + 11.2, 1, 1, 1)
        v.row(L, hi, 4, lambda k, x: v.b(("candito", "arancia", "limone", "marzapane")[k], x, hi, 2.4, 2.4, 2.4)), v.row(Rr, hi, 4, lambda k, x: v.b(some("cioccolato", "cialda", "rosa"), x, hi, 2.8, 1.6, 2.8))
    elif name == "gelati":
        for s in both:
            v.b("acciaio", sum(s) / 2, lo, 13.4, 3.4, 4)
            v.row(s, lo, 4, lambda k, x: v.b(("fragola", "pistacchio", "panna", "cioccolato", "limone", "miele", "ricotta", "candito")[k + (4 if s is Rr else 0)], x, lo + 3, 2.8, 1.8, 3.2))
            v.row(s, hi, 3, lambda k, x: (v.b("cialda", x, hi, 1.6, 4.2, 1.6), v.b(some("fragola", "pistacchio", "panna", "limone"), x, hi + 4.2, 2.8, 2.6, 2.6)))
    elif name == "bar":
        v.b("acciaio", ml, lo, 11, 7, 3.8), v.b("ottone", ml, lo + 7, 9, 1, 3), v.b("nero", ml - 2.6, lo + 2.4, 1.4, 1, 1, z=11.2), v.b("nero", ml + 2.6, lo + 2.4, 1.4, 1, 1, z=11.2)
        v.row(L, lo + 8, 4, lambda k, x: v.b("bianco", x, lo + 8, 1.7, 1.6, 1.7))
        v.row(Rr, lo, 3, lambda k, x: (v.b("bianco", x, lo, 3.6, 0.5, 3.4), v.b(("cialda", "cioccolato", "pane")[k], x, lo + 0.5, 2.8, 2, 2.4)))
        v.row(Rr, lo + 5, 1, lambda k, x: (v.b("vetro", x, lo + 5, 12, 0.5, 3.6), [v.b("bianco", x - 4.5 + 3 * j, lo + 5.5, 1.9, 1.6, 1.9) for j in range(4)]))
        for s in both:
            v.row(s, hi, 6, lambda k, x: v.bottiglia(x, hi, some("rosso", "arancia", "verde", "miele", "bianco"), rng.uniform(6.4, 8.6)))
    elif name == "alimentari":
        v.row(L, lo, 5, lambda k, x: v.b(some("blu", "giallo", "celeste"), x, lo, 2.3, 4.4, 1.6))
        for row in range(3):
            for k in range(4 - row):
                v.b(some("pomodoro", "verde", "giallo"), mr - 3.4 + row * 1.15 + k * 2.3, lo + row * 2.5, 2, 2.4, 2)
        v.b("limone", ml - 2.6, lo + 5, 6, 3, 3.4), v.b("panna", ml + 3.8, lo + 5, 4, 2.4, 3.2)
        for s in both:
            v.row(s, hi, 5, lambda k, x: v.bottiglia(x, hi, some("verde", "miele", "pomodoro"), 6.2))
            v.row(s, 30, 4, lambda k, x: (v.b("corda", x, 34.6, 0.3, 2.8, 0.3), v.b(some("crosta", "rosso", "limone"), x, 29.4, 1.6, 5.4, 1.6)))
    elif name == "casalinghi":
        for k, x in enumerate((ml - 3.6, ml + 3.4, mr)):
            col = ("acciaio", "rosso", "blu")[k]
            v.b(col, x, lo, 5, 3.6, 3.8), v.b(col, x, lo + 3.6, 4.4, 0.7, 3.4), v.b("nero", x, lo + 4.3, 1.2, 0.8, 1)
            for j in (-1, 1):
                v.b("nero", x + j * 3, lo + 2.2, 1.1, 0.6, 1)
        v.row(L, hi, 3, lambda k, x: (v.b("bianco", x, hi, 4, 4, 0.7, z=14), v.b(("blu", "verde", "rosso")[k], x, hi + 1, 2, 2, 0.2, z=13.8)))
        v.row(Rr, hi, 4, lambda k, x: v.b(("giallo", "celeste", "rosa", "verde")[k], x, hi, 2.2, 2.4, 2.2))
        v.b("legno", mr + 5.4, lo, 0.6, 26, 0.6), v.b("corda", mr + 5.4, lo, 3, 4, 1.4)
        v.b("acciaio", ml, lo + 6.4, 8.6, 2.4, 3)
    elif name == "abiti":
        v.manichino(ml + 3.4, "stoffa_a", "stoffa_b", 0.6), v.manichino(ml - 3.8, "blu", tie="rosso"), v.manichino(mr, "stoffa_c", "nero", 0.3)
        v.row(Rr, lo, 2, lambda k, x: [v.b(some("stoffa_a", "stoffa_b", "stoffa_d", "bianco"), mr + (5 if k else -5), lo + j * 1.1, 3.4, 1, 3) for j in range(4)])
    elif name == "scarpe":
        for s in both:
            v.row(s, lo, 3, lambda k, x: v.scarpa(x, lo, some("cuoio", "nero", "rosso"), k % 2 == 0)), v.b("legno", sum(s) / 2, lo + 5.4, 12.6, 0.6, 3.6)
            v.row(s, lo, 3, lambda k, x: v.scarpa(x, lo + 6, some("bianco", "blu", "cuoio", "stoffa_a"), k == 1)), v.row(s, hi, 3, lambda k, x: v.scarpa(x, hi, some("nero", "cuoio", "verde", "bianco"), k == 0))
    elif name == "frutta":
        v.cassetta(ml - 3.4, lo, "arancia"), v.cassetta(ml + 3.5, lo, "limone"), v.cassetta(mr - 3.4, lo, "pomodoro"), v.cassetta(mr + 3.5, lo, "melanzana")
        v.cassetta(ml, lo + 6, "verdura", False), v.cassetta(mr, lo + 6, "giallo")
        for s in both:
            v.row(s, 27, 5, lambda k, x: v.b(some("panna", "rosso", "viola"), x, 26.5 + k % 2, 1.7, rng.uniform(5, 9), 1.7)), v.row(s, hi, 3, lambda k, x: v.b(some("miele", "pomodoro", "verde"), x, hi, 2.2, 3.4, 2.2))
    elif name == "fiori":
        for s in both:
            v.row(s, lo, 3, lambda k, x: v.pianta(x, lo, some("rosso", "rosa", "giallo", "viola", "bianco"), some("crosta", "blu", "bianco"), 6)), v.row(s, hi, 3, lambda k, x: v.pianta(x, hi, some("rosa", "bianco", "limone", "viola"), "crosta", 5))
    elif name == "ferramenta":
        v.b("legno", ml, hi + 0.5, 12.6, 14.4, 0.6, z=15)
        for k, (dx, dy, w, h, col) in enumerate(((-4.4, 6, 1, 6, "legno"), (-4.4, 11.4, 3.6, 1.6, "ferro"), (0, 4, 0.9, 7, "acciaio"), (0, 11, 2.4, 2.2, "acciaio"), (4.2, 5, 1.4, 5, "rosso"), (4.2, 10, 0.7, 4, "acciaio"))):
            v.b(col, ml + dx, hi + dy - 2, w, h, 0.8, z=14.2)
        for row in range(2):
            v.row(Rr, lo, 4, lambda k, x: (v.b(some("rosso", "blu", "verde", "giallo", "bianco"), x, lo + row * 3.6, 2.8, 3.2, 2.8), v.b("acciaio", x, lo + 3.2 + row * 3.6, 2.4, 0.4, 2.4)))
        v.b("rosso", ml, lo, 9, 3.4, 3.6), v.b("nero", ml, lo + 3.4, 4, 0.9, 0.8), v.row(L, lo, 3, lambda k, x: v.b("cartone", x, lo + 6, 3.6, 2.6, 3))
        v.row(Rr, hi, 5, lambda k, x: v.b(("corda", "nero", "rosso", "corda", "verde")[k], x, hi, 2.2, 2.6, 2.2)), v.row(Rr, 30, 3, lambda k, x: v.b("ottone", x, 30, 1.2, 3.4, 0.6))
    elif name == "libri":
        for s in both:
            for y in (lo, hi):
                x = s[0] + 0.6
                while x < s[1] - 1.6:
                    w = rng.uniform(0.9, 1.7)
                    v.b(some("rosso", "blu", "verde", "nero", "miele", "carta", "stoffa_a", "celeste"), x + w / 2, y, w, rng.uniform(4.6, 6.8), 3)
                    x += w + 0.06
            v.row(s, lo + 7.4, 1, lambda k, x: (v.b("noce", x, lo + 7.4, 13, 0.5, 3.4), [v.b(some("carta", "stoffa_c", "celeste", "rosso"), x - 4.4 + 4.4 * j, lo + 7.9, 3.4, 4.6, 0.7, z=13.2, turn=None) for j in range(3)]))
    elif name == "atelier":
        v.manichino(ml, "bianco", "ricotta", 5.4), v.b("bianco", ml, lo + 21.8, 3.6, 0.8, 2.4), v.manichino(mr, "nero", tie="bianco"), v.b("rosso", mr - 1.8, lo + 12.6, 0.9, 0.9, 0.3, z=11.7)
        v.pianta(mr + 5, lo, "bianco", "bianco", 4), v.pianta(mr - 5, lo, "rosa", "bianco", 4)
    elif name == "sarta":
        v.manichino(ml, "stoffa_d", "stoffa_c", 0.8)
        for row in range(3):
            for k in range(3 - row):
                v.b(some("stoffa_a", "stoffa_b", "stoffa_c", "stoffa_d", "viola"), mr, lo + row * 2.4, 12 - row * 1.4, 2.2, 2.2, z=11.6 + k * 1.3 if row else 11.6 + k)
        v.row(Rr, hi, 6, lambda k, x: (v.b("legno", x, hi, 1.5, 0.4, 1.5), v.b(some("rosso", "blu", "giallo", "verde", "viola", "bianco"), x, hi + 0.4, 1.3, 1.8, 1.3))), v.b("nero", mr + 0.6, lo + 7.6, 8, 1, 3), v.b("nero", mr + 3.4, lo + 8.6, 1.4, 3, 1.4), v.b("nero", mr, lo + 10.8, 6, 1.4, 1.4), v.b("nero", mr - 2.6, lo + 8.8, 1.4, 3, 1.4)
    elif name == "merceria":
        for s in both:
            v.row(s, lo, 5, lambda k, x: (v.b("vetro", x, lo, 2.3, 3.2, 2.3), v.b(some("rosso", "giallo", "blu", "nero", "bianco", "verde"), x, lo + 3.2, 2.4, 0.7, 2.4)))
            v.row(s, lo + 5.2, 5, lambda k, x: (v.b("legno", x, lo + 5, 2, 0.4, 2), v.b(some("stoffa_a", "stoffa_b", "stoffa_c", "viola", "verde", "candito"), x, lo + 5.4, 1.7, 2.8, 1.7)))
            v.row(s, hi, 7, lambda k, x: v.b(some("rosso", "rosa", "giallo", "celeste", "verde", "viola", "bianco"), x, hi + 1, 1.1, rng.uniform(7, 14), 0.3, z=13.8))
    elif name == "calzolaio":
        for s in both:
            v.row(s, lo, 3, lambda k, x: v.scarpa(x, lo, some("cuoio", "nero"), k == 1))
            v.row(s, hi, 3, lambda k, x: (v.b("miele", x, hi, 1.8, 1.6, 4), v.b("miele", x, hi + 1.6, 1.8, 2.6, 1.8, z=13.9)))
        v.b("cuoio", ml, 29, 9, 6, 0.4, z=14.4), v.b("nero", mr, 29.6, 3, 5.4, 0.5, z=14.4), v.b("cuoio", mr - 4, 29.6, 3, 5.4, 0.5, z=14.4), v.b("rosso", mr + 4, lo + 6, 2.4, 1.4, 2.4), v.b("nero", mr, lo + 6, 2.4, 1.4, 2.4)
    elif name == "ottica":
        def glasses(x, y, col, big=1.0):
            for j in (-1, 1):
                v.b(col, x + j * 1.35 * big, y, 2.1 * big, 1.7 * big, 0.5, z=12.6), v.b("schermo" if big > 1.5 else "vetro", x + j * 1.35 * big, y + 0.3 * big, 1.5 * big, 1.1 * big, 0.1, z=12.55, faces="north")
                v.b(col, x + j * 2.3 * big, y + 1 * big, 0.3 * big, 0.4 * big, 2.4)
            v.b(col, x, y + 0.9 * big, 0.8 * big, 0.4 * big, 0.4, z=12.6)
        glasses(ml, 29, "nero", 2.1), glasses(mr, 29, "rosso", 2.1)
        for s in both:
            v.row(s, lo, 2, lambda k, x: (v.b("bianco", x, lo, 5.4, 2.2, 3.4), glasses(x, lo + 2.2, some("nero", "ottone", "blu")))), v.row(s, lo, 2, lambda k, x: (v.b("celeste", x, lo + 6, 5.4, 1, 3), glasses(x, lo + 7, some("rosso", "verde", "cuoio"))))
            v.row(s, hi, 2, lambda k, x: glasses(x, hi, some("nero", "miele", "viola")))
    elif name == "orologiaio":
        for k, (x, y, w) in enumerate(((ml - 3.4, 26, 6), (ml + 3.6, 29, 4.6), (mr + 3.2, 27, 5.6), (mr - 3.6, 24.6, 5), (ml, 11, 5), (mr, 12, 4.4))):
            v.b("noce", x, y, w, w, 1.4), v.b(R(M, 48, 112, 64, 128), x, y + 0.4, w - 0.8, w - 0.8, 0.1, z=12.6, faces="north")
        v.b("noce", ml, 7, 4, 4, 1.8), v.b("ottone", ml, 8, 1.6, 1.6, 0.2, z=12.3)
        for s in both:
            v.row(s, lo, 2, lambda k, x: (v.b("viola", sum(s) / 2 + (5.2 if k else -5.2), lo, 2.6, 2.6, 2.6), v.b("oro", sum(s) / 2 + (5.2 if k else -5.2), lo + 2.6, 1.4, 1, 1.4)))
    elif name == "erboristeria":
        for s in both:
            v.row(s, lo, 4, lambda k, x: v.vaso(x, lo, some("erba", "lavanda", "miele", "foglia"), "noce", 2.7, 4.4)), v.row(s, lo + 6.4, 1, lambda k, x: (v.b("legno", x, lo + 6, 13, 0.5, 3.4), [v.b(some("ricotta", "erba", "rosa", "lavanda"), x - 4.8 + 3.2 * j, lo + 6.5, 2.6, 1.4, 2) for j in range(4)]))
            v.row(s, hi, 5, lambda k, x: v.vaso(x, hi, some("miele", "erba", "lavanda", "cuoio"), "noce", 2, 3)), v.row(s, 30, 4, lambda k, x: (v.b("foglia", x, 31.4, 1.6, 3, 1.4), v.b(some("lavanda", "erba", "giallo"), x, 28.6, 2.2, 3, 1.8)))
    elif name == "cartoleria":
        v.row(L, lo, 5, lambda k, x: v.b(some("rosso", "blu", "verde", "giallo", "stoffa_a"), x, lo, 2.3, 5.4, 0.8, z=13 + k % 2 * 0.6)), v.b("celeste", mr - 2.8, lo + 1.4, 4.6, 4.6, 3.6), v.b("foglia", mr - 2.6, lo + 3, 2.4, 2, 0.2, z=11.5), v.b("noce", mr - 2.8, lo, 2.6, 1.4, 2.4)
        v.b("rosso", mr + 3.6, lo, 5, 6.4, 3.2), v.b("giallo", mr + 3.6, lo + 0.8, 3.6, 2.6, 0.5, z=11.4), v.b("nero", mr + 3.6, lo + 6.4, 2, 0.8, 0.6)
        for s in both:
            v.row(s, hi, 3, lambda k, x: (v.b(some("blu", "nero", "rosso"), x, hi, 2.6, 2.6, 2.6), [v.b(some("giallo", "rosso", "verde", "blu", "legno"), x - 0.8 + 0.8 * j, hi + 2.6, 0.5, rng.uniform(2, 3.6), 0.5) for j in range(3)]))
        v.row(L, 14, 3, lambda k, x: v.b(some("carta", "celeste", "limone"), x, lo + 6.6, 3.6, 1.6, 3))
    elif name == "giocattoli":
        x = ml + 2.6
        v.b("orso", x, lo, 5, 4.6, 3.2), v.b("orso", x, lo + 4.6, 4.2, 3.8, 3), v.b("panna", x, lo + 5.2, 1.8, 1.4, 0.4, z=11.6), v.b("nero", x, lo + 6, 0.7, 0.5, 0.2, z=11.4)
        for j in (-1, 1):
            v.b("orso", x + j * 1.7, lo + 8.2, 1.3, 1.3, 1), v.b("orso", x + j * 2.9, lo + 1.6, 1.5, 2.8, 1.8), v.b("orso", x + j * 1.5, lo, 1.8, 1.8, 2.4, z=10.9), v.b("nero", x + j * 0.9, lo + 6.8, 0.5, 0.5, 0.2, z=11.7)
        for k, (dx, dy, col) in enumerate(((-3.4, 0, "rosso"), (-5.6, 0, "blu"), (-4.5, 2.2, "giallo"))):
            v.b(col, ml + dx, lo + dy, 2.1, 2.1, 2.1)
        for k, col in enumerate(("rosso", "verde", "giallo")):
            v.b(col, mr + 4 - 4.2 * k, lo + 1, 3.6, 2.4 if k else 3.4, 2.6), [v.b("nero", mr + 4 - 4.2 * k + j, lo, 1, 1, 2.8) for j in (-1.1, 1.1)]
        v.b("noce", mr + 5, lo + 4.4, 0.9, 1.4, 0.9), v.row(Rr, hi, 3, lambda k, x: (v.b(("rosso", "blu", "giallo")[k], x, hi, 3, 3, 3), v.b("bianco", x, hi + 1, 3.1, 0.8, 3.1)))
        v.row(L, hi, 4, lambda k, x: (v.b(("verde", "rosa", "celeste", "arancia")[k], x, hi, 1.9, 3, 1.6), v.b("pelle", x, hi + 3, 1.7, 1.6, 1.5), v.b("noce", x, hi + 4.6, 1.8, 0.5, 1.6)))
    elif name == "nautica":
        v.anello(ml, 25, 4.6, ("rosso", "bianco")), v.anello(mr + 2, 25.6, 3.6, ("corda",))
        for k in range(3):
            v.b("corda", ml - 3, lo + k * 1.1, 6.4 - k * 0.6, 1, 3.8)
        v.b("rosso", ml + 3.8, lo, 3, 0.8, 3), v.b("vetro", ml + 3.8, lo + 0.8, 2.2, 3, 2.2), v.b("rosso", ml + 3.8, lo + 3.8, 2.8, 0.9, 2.8), v.b("luce", ml + 3.8, lo + 1.4, 1, 1.6, 1)
        v.b("ferro", mr - 2, lo, 1, 8, 1), v.b("ferro", mr - 2, lo + 6, 4.6, 0.9, 0.9), [v.b("ferro", mr - 2 + j * 2.2, lo + 0.6, 3, 1, 1, turn=-j * 38) for j in (-1, 1)]
        v.row(Rr, lo, 2, lambda k, x: v.b(("arancia", "limone")[k], mr + 3 + k * 2.4, lo, 2.1, 4.4, 2)), v.b("arancia", mr - 3.6, 26, 4.6, 7, 1.6), v.b("nero", mr - 3.6, 29, 4.7, 0.6, 1.7)
    elif name == "telefoni":
        for s in both:
            v.row(s, lo, 4, lambda k, x: (v.b("bianco", x, lo, 2.4, 1.2, 2), v.b("nero", x, lo + 1.2, 2.2, 4, 0.5, z=13), v.b(some("celeste", "viola", "verde", "arancia"), x, lo + 1.6, 1.8, 3.2, 0.1, z=12.95, faces="north")))
            v.row(s, lo + 7.4, 3, lambda k, x: v.b(some("rosso", "bianco", "celeste", "nero"), x, lo + 7.4, 3.2, 1.6, 2.6)), v.row(s, hi, 5, lambda k, x: v.b(some("rosa", "blu", "limone", "nero", "verde"), x, hi, 2, 4, 0.7))
            v.row(s, 29, 3, lambda k, x: v.b("nero", x, 28.4, 0.5, 6, 0.5))
        v.b("schermo", ml, lo + 9.4, 8, 0.1, 0.1)
    elif name == "fotografo":
        photo = R(M, 64, 112, 80, 128)
        for k, (x, y, w, h, col) in enumerate(((ml - 3.4, 22, 6, 8, "oro"), (ml + 3.8, 24, 4.6, 6, "noce"), (mr + 3.4, 22, 6, 7, "noce"), (mr - 3.8, 23, 5, 6.4, "bianco"), (ml + 3.6, lo, 5, 6.4, "nero"), (mr - 3.6, lo, 4.6, 6, "oro"))):
            v.cornice(x, y, w, h, col, photo)
        v.b("nero", ml - 3, lo + 5, 4.4, 3, 2.2), v.b("acciaio", ml - 3, lo + 5.6, 2, 2, 1, z=11.4), [v.b("legno", ml - 3 + j * 1.6, lo, 0.6, 5.2, 0.6, turn=j * 14) for j in (-1, 1)], v.b("nero", mr + 3, lo, 4.6, 3, 2.4), v.b("acciaio", mr + 3, lo + 0.6, 2, 2, 1.2, z=11.4), v.b("rosso", mr + 4.6, lo + 3, 0.8, 0.5, 0.8)
    elif name == "usato":
        v.b("noce", ml - 2.4, lo, 7.4, 5.4, 3.4), v.b("luce", ml - 3.6, lo + 2, 4, 1.4, 0.1, z=11.65, faces="north"), v.b("ottone", ml, lo + 2, 1.2, 1.2, 0.4, z=11.4), v.b("ottone", ml + 4.4, lo, 2.4, 0.8, 2.4), v.b("ottone", ml + 4.4, lo + 0.8, 0.7, 4, 0.7), v.b("rosa", ml + 4.4, lo + 4.8, 4, 3, 3.4)
        v.b("stoffa_d", mr + 2.4, lo, 6.6, 3.4, 4), v.b("stoffa_d", mr + 2.4, lo + 3.4, 6.6, 5, 1.4, z=14), [v.b("noce", mr + 2.4 + j * 3.6, lo, 1, 5, 4) for j in (-1, 1)], v.cornice(mr - 4, lo, 4.4, 6, "oro", c("celeste"))
        v.cornice(ml - 2.8, 22, 6.4, 7.4, "oro", c("miele")), v.b("noce", ml + 3.8, 22, 4.4, 4.4, 1.6), v.b(R(M, 48, 112, 64, 128), ml + 3.8, 22.4, 3.6, 3.6, 0.1, z=12.5, faces="north"), v.row(Rr, hi, 4, lambda k, x: v.b(some("celeste", "ottone", "bianco", "cuoio"), x, hi, 2.2, rng.uniform(2.4, 5), 2.2))
    elif name == "lavanderia":
        for s in both:
            v.row(s, lo, 2, lambda k, x: (v.b("bianco", x, lo, 6.6, 9.4, 3.8), v.b(R(M, 32, 112, 48, 128), x, lo + 1.4, 5.2, 5.2, 0.1, z=11.4, faces="north"), v.b("celeste", x, lo + 7.6, 5.6, 1, 0.1, z=11.4, faces="north")))
            v.row(s, 27, 5, lambda k, x: v.b(some("bianco", "celeste", "stoffa_a", "stoffa_b", "limone"), x, 25.6, 2.2, 9, 0.7)), v.b("acciaio", sum(s) / 2, 35, 13.4, 0.5, 0.5)
            v.row(s, hi, 3, lambda k, x: v.b(some("celeste", "bianco", "verde"), x, hi, 2.6, 2.8, 2))
    elif name == "corniciaio":
        for k, (x, y, w, h, a, b) in enumerate(((ml, 21.6, 12, 14, "oro", "celeste"), (mr + 3, 22, 6.4, 9, "noce", "miele"), (mr - 3.8, 22, 5.4, 7, "nero", "carta"), (ml - 3.4, lo, 6, 8, "noce", "rosa"), (ml + 3.6, lo, 5.4, 6.4, "bianco", "erba"))):
            v.cornice(x, y, w, h, a, c(b))
        v.cornice(ml, 23.4, 8.4, 10.4, "noce", c("panna")), v.b("stoffa_a", mr, lo, 8.4, 3.6, 4), v.b("stoffa_a", mr, lo + 3.6, 8.4, 6, 1.6, z=13.8), [v.b("noce", mr + j * 4.6, lo, 1, 5.4, 4) for j in (-1, 1)]


TRADES = {
    # name: (the word on the board, the wall inside, the frame, the board, the letters, the beads, what is on the shelves at the end)
    "pane": ("PANIFICIO", "#E9C98F", "#7A4A26", "#6B3F1E", "#F6E3B4", ("#C98A45", "#F0D9A8"), ("pane", "crosta")),
    "dolci": ("PASTICCERIA", "#F0D6D2", "#B4566A", "#8E2F47", "#FBEBDD", ("#E2A0AE", "#F6E6DC"), ("rosa", "panna", "cialda")),
    "gelati": ("GELATERIA", "#CFE6EA", "#3E8AA0", "#2B7C93", "#FFF6E0", ("#8DC3D0", "#F2E6B8"), ("ghiaccio", "fragola", "pistacchio")),
    "bar": ("BAR", "#D9B98A", "#5A2E20", "#3A1D16", "#F1C65A", ("#8A4B26", "#D8B048"), ("miele", "verde", "rosso", "bianco")),
    "alimentari": ("ALIMENTARI", "#E6D3A6", "#2F6B4A", "#24573B", "#F7EFD6", ("#3E7C5A", "#E9BE3B"), ("pomodoro", "giallo", "verde", "blu")),
    "casalinghi": ("CASALINGHI", "#DAD8CF", "#3C5B86", "#2B4870", "#F5F3EA", ("#8DBBD6", "#F4F3EE"), ("acciaio", "rosso", "celeste")),
    "abiti": ("ABBIGLIAMENTO", "#E7DDD2", "#2B2B30", "#232327", "#EDE6DA", ("#C2566A", "#2B2B30"), ("stoffa_a", "stoffa_b", "stoffa_c")),
    "scarpe": ("CALZATURE", "#E2D2BC", "#6B4428", "#4E2F1B", "#F2E3C6", ("#A97B4B", "#6B4428"), ("cuoio", "nero", "cartone")),
    "frutta": ("ORTOFRUTTA", "#DCE3BE", "#3F7A3A", "#356A2F", "#F8F2D2", ("#5C8C3C", "#E5872B"), ("arancia", "limone", "verdura")),
    "fiori": ("FIORI E PIANTE", "#DDE8D6", "#4E7D5C", "#3F6B4C", "#FBE9EC", ("#E2869B", "#5C8C3C"), ("foglia", "rosa", "giallo")),
    "ferramenta": ("FERRAMENTA", "#D3D0C8", "#A33A2A", "#8E2C20", "#F6EBDD", ("#8B9095", "#B9302A"), ("ferro", "acciaio", "rosso")),
    "libri": ("LIBRI", "#E4D3B4", "#5A3A22", "#472C18", "#F0DDB2", ("#B9302A", "#E6DCC6"), ("rosso", "blu", "verde", "carta")),
    "atelier": ("ATELIER DUE SÌ", "#F2E6E2", "#B79A6A", "#F6EFE6", "#8A6A3A", ("#F3EBD8", "#E2C9B0"), ("bianco", "panna", "rosa")),
    "sarta": ("PUNTO E DACCAPO", "#EAD8C8", "#7E3F54", "#6E3246", "#F7E6D8", ("#C2566A", "#D9A441"), ("stoffa_a", "stoffa_b", "stoffa_d")),
    "merceria": ("BOTTONE SPAIATO", "#EFE2C2", "#3E6E7E", "#335E6C", "#FBF1D6", ("#D9A441", "#4E7FA6"), ("rosso", "giallo", "blu", "viola")),
    "calzolaio": ("TACCO PENSIEROSO", "#D9C2A0", "#5A3820", "#46290F", "#F0D9AC", ("#8A4B26", "#C98A45"), ("cuoio", "nero", "miele")),
    "ottica": ("VEDO DOPPIO", "#DCE8EC", "#1F6A7C", "#185868", "#F2FBFB", ("#8DBBD6", "#1F6A7C"), ("vetro", "nero", "celeste")),
    "orologiaio": ("CINQUE MINUTI AVANTI", "#DCCBA6", "#4A3222", "#38241A", "#E9C66A", ("#C09A48", "#4A3222"), ("noce", "ottone", "oro")),
    "erboristeria": ("ERBA PAZIENZA", "#E3E6C6", "#6A7F43", "#586C36", "#F7F3DC", ("#9AAA5E", "#A79AC8"), ("erba", "lavanda", "miele")),
    "cartoleria": ("RIGHE STORTE", "#F0E6CC", "#C2612F", "#A94F22", "#FFF4DC", ("#E9BE3B", "#2F5E95"), ("rosso", "blu", "giallo", "carta")),
    "giocattoli": ("IL CAVALLO ZOPPO", "#F4DFA8", "#B5302A", "#A02520", "#FFE9A6", ("#E9BE3B", "#3E7C5A", "#2F5E95"), ("rosso", "giallo", "verde", "blu")),
    "nautica": ("CIMA PERSA", "#C9DBE2", "#1F4468", "#183755", "#F4F0E2", ("#CDB487", "#2F5E95"), ("corda", "arancia", "blu")),
    "telefoni": ("TILIN TILIN", "#D8DCE8", "#3B3F8A", "#2F3276", "#EAF2FF", ("#8A5AA0", "#8DBBD6"), ("nero", "celeste", "viola")),
    "fotografo": ("OCCHI CHIUSI", "#D6CFC6", "#2A2A2E", "#1E1E22", "#E8D9B4", ("#8B9095", "#2A2A2E"), ("noce", "oro", "carta")),
    "usato": ("ROBA CHE RACCONTA", "#D9C39A", "#7A5A32", "#64481F", "#F6E7BE", ("#C09A48", "#7A5A32"), ("noce", "ottone", "stoffa_d")),
    "lavanderia": ("CALZINO SOLO", "#DDEBF0", "#5C9AB8", "#4A88A8", "#FFFFFF", ("#DDEBF0", "#8DBBD6"), ("bianco", "celeste", "stoffa_b")),
    "corniciaio": ("MOLLE E CORNICI", "#E2CFA8", "#8A6234", "#71491F", "#F8E8C2", ("#D8B048", "#8A4B26"), ("oro", "noce", "stoffa_a")),
}


def main():
    shutil.rmtree(draft.OUT, ignore_errors=True)
    common()
    for k, (name, (word, wall, frame, sign, ink, beads, wares)) in enumerate(TRADES.items()):
        v = Vetrina(name, trade_sheet(name, word, wall, frame, sign, ink, beads, wares, 7910 + k))
        goods(v, name)
        v.p.write()
    print("drafts in", draft.OUT, len(TRADES))


if __name__ == "__main__":
    main()
