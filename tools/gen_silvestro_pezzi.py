#!/usr/bin/env python3
"""
What stands about in the last days of the year (phase 31 [CB-3, CB-4, CB-6, CB-14, CB-15, CB-17, CB-34...CB-39, CB-44, NC3-235]): the counter of the party shop with the case one does not open by oneself, the stands of what sparkles, the
notice of the mayor, the board that says at what time one shuts, the table of the supper, the screen that counts, the sign over the stage, the boxes on the barge, what is left on the ground, the stocking, the lanterns of the quiet night.
Every name is invented; the packs are those of tools/gen_silvestro.py.

    python -X utf8 -P -E tools/gen_silvestro_pezzi.py        the drafts in art/blockbench/bozze, then: python -X utf8 tools/blockbench_mcp.py porta silvestro_pezzi
"""
import math
import os
import random
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_campo import AT, M, SIDES, cut, middle, slab
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, NARROW
from gen_silvestro import GOODS, SIGNS, WRAP
from gen_vendere import lettering

K, W = 8, "silvestro_scritte"
draft.SIZES.update({W: (128 * K, 64 * K)})
PAPER, INK, RED, GREEN, BLUE, GOLD, NIGHT = "#F7F1E1", "#24262B", "#C2352B", "#3E8F52", "#2C5C94", "#E8B93A", "#141A30"
# what is seen on the shelves: which thing, and the word on its pack
PACKS = (("batteria_egadi", "EGADI"), ("batteria_mura", "MURA"), ("batteria_tonnara", "TONNARA"), ("torta_colombaia", "COLOMBAIA"), ("finale_tre_torri", "TRE TORRI"),
         ("tuonetto", "TUONETTO"), ("colpo_tufo", "TUFO"), ("tuonone", "TUONONE"), ("cannoncino", "CANNONCINO"), ("gran_cannone", "GRAN CANNONE"),
         ("stellina_corso", "STELLINE"), ("fiammella_corallo", "CORALLO"), ("fiammella_marina", "MARINA"), ("fontana_saline", "SALINE"), ("fontanella_busiata", "BUSIATA"),
         ("girandola_mulino", "MULINO"), ("strummula_luce", "STRUMMULA"), ("grilli_ballo", "GRILLI"), ("schiocco_coriandoli", "SCHIOCCO"), ("pioggia_luce", "PIOGGIA"),
         ("razzetto_rondone", "RONDONE"), ("razzetto_gabbiano", "GABBIANO"), ("cero_tramontana", "TRAMONTANA"), ("treccia_scoppiettante", "TRECCIA"), ("palline_luna", "LUNA"))


def emblem(d, name, x, y, size, ink):
    """The emblem of a thing, seven by seven."""
    q = size / 7
    for j, row in enumerate(SIGNS[name].split("|")):
        for i, c in enumerate(row):
            if c == "#":
                d.rectangle((x + i * q, y + j * q, x + (i + 1) * q, y + (j + 1) * q), fill=ink)


def star(d, x, y, r, ink, points=8):
    d.polygon([(x + (r if k % 2 == 0 else r * 0.36) * math.sin(k * math.pi / points), y - (r if k % 2 == 0 else r * 0.36) * math.cos(k * math.pi / points)) for k in range(points * 2)], fill=ink)


def pack(k):
    """Where a pack is on the sheet, in its units: x0, y0, x1, y1."""
    x, y = 82 + 9 * (k % 5), 7 * (k // 5)
    return x, y, x + 9, y + 7


def words():
    s = Sheet(128 * K, 64 * K, 9831)

    def law(d, w, h):
        d.rectangle((0, 0, w, h), fill=PAPER), d.rectangle((0, 0, w, h * 0.2), fill=BLUE), middle(d, (0, 0, w, h * 0.2), "PER LEGGE", BOLD, int(h * 0.14), "#FFFFFF")
        for k, (age, text, c) in enumerate((("14", "luci e coriandoli", GREEN), ("18", "tutto quello che scoppia", RED))):
            y = h * (0.25 + 0.27 * k)
            d.ellipse((w * 0.05, y, w * 0.05 + h * 0.24, y + h * 0.24), fill=c), middle(d, (w * 0.05, y, w * 0.05 + h * 0.24, y + h * 0.24), age, BOLD, int(h * 0.14), "#FFFFFF")
            middle(d, (w * 0.34, y, w * 0.99, y + h * 0.12), "DAI %s ANNI" % age, BOLD, int(h * 0.1), INK), middle(d, (w * 0.34, y + h * 0.11, w * 0.99, y + h * 0.24), text, NARROW, int(h * 0.1), INK)
        d.rectangle((0, h * 0.82, w, h), fill=GOLD), middle(d, (0, h * 0.82, w, h), "DOCUMENTO, GRAZIE", BOLD, int(h * 0.1), INK), d.rectangle((0, 0, w - 1, h - 1), outline=BLUE, width=6)
    lettering(s, 0, 0, 14 * K, 14 * K, law)

    def age(d, w, h):
        d.rectangle((0, 0, w, h), fill=RED), middle(d, (0, 0, w, h * 0.96), "DAI 18 ANNI", BOLD, int(h * 0.7), "#FFFFFF")
    lettering(s, 15 * K, 0, 13 * K, 3 * K, age)

    def lights(d, w, h):
        d.rectangle((0, 0, w, h), fill=NIGHT)
        r = random.Random(5)
        for _ in range(26):
            star(d, r.uniform(0, w), r.uniform(0, h), h * r.uniform(0.03, 0.1), GOLD if r.random() < 0.6 else "#FFFFFF", 4)
        middle(d, (0, h * 0.02, w, h * 0.52), "LUCI DI", BOLD, int(h * 0.4), GOLD), middle(d, (0, h * 0.46, w, h * 0.98), "FINE ANNO", BOLD, int(h * 0.42), "#FFFFFF")
    lettering(s, 15 * K, 4 * K, 14 * K, 5 * K, lights)

    def sparklers(d, w, h):
        d.rectangle((0, 0, w, h), fill="#2A3560"), star(d, w * 0.5, h * 0.36, h * 0.34, GOLD), star(d, w * 0.5, h * 0.36, h * 0.18, "#FFFFFF")
        for x, y, z in ((0.14, 0.24, 0.13), (0.86, 0.22, 0.13), (0.2, 0.52, 0.08), (0.8, 0.52, 0.08)):
            star(d, w * x, h * y, h * z, "#FFF0B0")
        d.rectangle((0, h * 0.72, w, h), fill=RED), middle(d, (0, h * 0.72, w, h), "STELLINE", BOLD, int(h * 0.22), "#FFFFFF")
    lettering(s, 30 * K, 0, 12 * K, 9 * K, sparklers)

    def ordinance(d, w, h):
        d.rectangle((0, 0, w, h), fill="#FBF8EE"), d.rectangle((0, 0, w, h * 0.13), fill=BLUE), middle(d, (0, 0, w, h * 0.13), "IL SINDACO ORDINA", BOLD, int(h * 0.075), "#FFFFFF")
        middle(d, (0, h * 0.14, w, h * 0.23), "dal 22 dicembre al 6 gennaio", NARROW, int(h * 0.058), INK)
        for k, (c, title, lines) in enumerate(((RED, "NO", ("petardi", "razzetti", "batterie")), (GREEN, "SÌ", ("stelline", "fontane", "coriandoli")))):
            x = w * (0.04 + 0.48 * k)
            d.rectangle((x, h * 0.25, x + w * 0.44, h * 0.68), fill=PAPER, outline=c, width=8), d.rectangle((x, h * 0.25, x + w * 0.44, h * 0.36), fill=c), middle(d, (x, h * 0.25, x + w * 0.44, h * 0.36), title, BOLD, int(h * 0.085), "#FFFFFF")
            for n, line in enumerate(lines):
                middle(d, (x, h * (0.37 + 0.1 * n), x + w * 0.44, h * (0.47 + 0.1 * n)), line, BOLD, int(h * 0.056), INK)
        middle(d, (0, h * 0.69, w, h * 0.77), "chi non rispetta: da 500 a 5.000 €", BOLD, int(h * 0.05), RED)
        for n in range(3):
            d.rectangle((w * 0.08, h * (0.79 + 0.035 * n), w * (0.92 - 0.2 * (n == 2)), h * (0.80 + 0.035 * n)), fill="#B9B3A2")
        d.ellipse((w * 0.70, h * 0.86, w * 0.88, h * 0.985), outline=RED, width=7), middle(d, (w * 0.08, h * 0.88, w * 0.66, h * 0.99), "gli animali ringraziano", HAND, int(h * 0.05), BLUE)
        d.rectangle((0, 0, w - 1, h - 1), outline=BLUE, width=8)
    lettering(s, 44 * K, 0, 20 * K, 26 * K, ordinance)

    def shut(d, w, h):
        d.rectangle((0, 0, w, h), fill="#1F2B26"), d.rectangle((3, 3, w - 4, h - 4), outline="#C9A565", width=10)
        for k, (line, f, z, c) in enumerate((("OGGI", BOLD, 0.13, "#FFFFFF"), ("chiudiamo", HAND, 0.1, "#F2D88A"), ("ALLE 14", BOLD, 0.15, "#FFFFFF"), ("si va a cucinare", HAND, 0.07, "#F2D88A"), ("AUGURI!", BOLD, 0.12, "#E86A5A"))):
            middle(d, (w * 0.08, h * (0.05 + 0.18 * k), w * 0.92, h * (0.23 + 0.18 * k)), line, f, int(h * z), c)
    lettering(s, 66 * K, 0, 13 * K, 18 * K, shut)

    def sign(d, w, h):
        """Letters made of bulbs."""
        d.rectangle((0, 0, w, h), fill=NIGHT)
        r = random.Random(9)
        for _ in range(60):
            star(d, r.uniform(0, w), r.uniform(0, h), h * r.uniform(0.01, 0.035), "#5E6FA8", 4)
        middle(d, (0, h * 0.02, w, h * 0.98), "BON ANNU", BOLD, int(h * 0.74), "#7A2A1E")
        from PIL import Image, ImageDraw, ImageFont
        mask = Image.new("L", (int(w), int(h)))
        size = int(h * 0.74)
        while ImageDraw.Draw(mask).textlength("BON ANNU", font=ImageFont.truetype("C:/Windows/Fonts/" + BOLD, size)) > w * 0.93:
            size -= 1
        ImageDraw.Draw(mask).text((w / 2, h / 2), "BON ANNU", fill=255, font=ImageFont.truetype("C:/Windows/Fonts/" + BOLD, size), anchor="mm")
        step = h / 19
        for j in range(int(h / step)):
            for i in range(int(w / step)):
                x, y = (i + 0.5) * step, (j + 0.5) * step
                if mask.getpixel((min(int(x), int(w) - 1), min(int(y), int(h) - 1))):
                    d.ellipse((x - step * 0.42, y - step * 0.42, x + step * 0.42, y + step * 0.42), fill=("#FFE9A8", "#FFD257", "#FFF6DC")[(i + j) % 3])
        for i in range(int(w / step)):
            for y in (step * 0.6, h - step * 0.6):
                d.ellipse(((i + 0.2) * step, y - step * 0.32, (i + 0.8) * step, y + step * 0.32), fill=("#E8503A", "#5AD08A", "#6FB8FF", "#FFD257")[i % 4])
    lettering(s, 0, 30 * K, 78 * K, 28 * K, sign)
    for k, (name, text) in enumerate(PACKS):
        a, b, c = WRAP[name]

        def front(d, w, h, name=name, text=text, a=a, b=b, c=c):
            d.rectangle((0, 0, w, h), fill=a), d.rectangle((0, h * 0.7, w, h), fill=b), d.rectangle((0, h * 0.66, w, h * 0.71), fill=c)
            emblem(d, name, w * 0.5 - h * 0.28, h * 0.06, h * 0.56, b)
            middle(d, (0, h * 0.7, w, h), text, BOLD, int(h * 0.24), a)
            d.rectangle((0, 0, w - 1, h - 1), outline=c, width=5)
        x, y, _, _ = pack(k)
        lettering(s, x * K, y * K, 9 * K, 7 * K, front)

    def quiet(d, w, h):
        d.rectangle((0, 0, w, h), fill="#24406E"), d.ellipse((w * 0.05, h * 0.16, w * 0.05 + h * 0.66, h * 0.82), fill="#F6E7B0"), d.ellipse((w * 0.05 + h * 0.2, h * 0.08, w * 0.05 + h * 0.8, h * 0.68), fill="#24406E")
        for k, (line, f, z) in enumerate((("RIONE DELLA", NARROW, 0.17), ("NOTTE TRANQUILLA", BOLD, 0.19), ("meno botti, più stelle", HAND, 0.13))):
            middle(d, (w * 0.40, h * (0.10 + 0.28 * k), w * 0.98, h * (0.38 + 0.28 * k)), line, f, int(h * z), "#F6E7B0" if k == 1 else "#FFFFFF")
        d.rectangle((0, 0, w - 1, h - 1), outline="#C9A565", width=8)
    lettering(s, 82 * K, 36 * K, 22 * K, 12 * K, quiet)

    def morning(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F2C84B"), d.pieslice((w * 0.02, h * 0.3, w * 0.26, h * 1.5), 180, 360, fill="#E8743A")
        middle(d, (w * 0.26, h * 0.04, w, h * 0.55), "BUONGIORNO MARINA", BOLD, int(h * 0.34), "#24406E"), middle(d, (w * 0.26, h * 0.52, w, h * 0.96), "guanti, sacchi e caffè", HAND, int(h * 0.24), INK)
    lettering(s, 82 * K, 49 * K, 26 * K, 8 * K, morning)

    def licence(d, w, h):
        d.rectangle((0, 0, w, h), fill="#FBF8EE"), d.rectangle((6, 6, w - 7, h - 7), outline="#8A6A3A", width=6)
        middle(d, (0, h * 0.06, w, h * 0.34), "LICENZA", BOLD, int(h * 0.2), "#8A6A3A"), middle(d, (0, h * 0.34, w, h * 0.6), "magazzino: quanto basta", NARROW, int(h * 0.13), INK)
        d.ellipse((w * 0.62, h * 0.6, w * 0.88, h * 0.94), outline=RED, width=6)
    lettering(s, 0, 15 * K, 11 * K, 9 * K, licence)
    s.save(W)


def written(p, name, x0, x1, y0, y1, z, area, thick, paint, both=False, other_faces=ALL):
    """A board seen from the north with a picture of the sheet on it, cut where the cells end; area in units of the sheet."""
    u0, v0, u1, v1 = area
    for i, (a, b) in enumerate(zip(cut(x0, x1), cut(x0, x1)[1:])):
        for j, (c, e) in enumerate(zip(cut(y0, y1), cut(y0, y1)[1:])):
            ua, ub = u0 + (x1 - b) / (x1 - x0) * (u1 - u0), u0 + (x1 - a) / (x1 - x0) * (u1 - u0)
            va, vb = v0 + (y1 - e) / (y1 - y0) * (v1 - v0), v0 + (y1 - c) / (y1 - y0) * (v1 - v0)
            other = {"north": R(W, ua * K, va * K, ub * K, vb * K)}
            if both:
                la, lb = u0 + (a - x0) / (x1 - x0) * (u1 - u0), u0 + (b - x0) / (x1 - x0) * (u1 - u0)
                other["south"] = R(W, la * K, va * K, lb * K, vb * K)
            p.box("%s_%d%d" % (name, i, j), (a, c, z), (b, e, z + thick), paint, other_faces, other)


def box_of(p, name, k, x, y, z, w, h, d):
    """A pack on a shelf: its label before it, its colour round it."""
    u0, v0, u1, v1 = pack(k)
    own = R(W, (u0 + 0.8) * K, (v0 + 0.8) * K, (u0 + 1.6) * K, (v0 + 1.6) * K)
    p.box(name, (x, y, z), (x + w, y + h, z + d), own, "north east west up", {"north": R(W, u0 * K, v0 * K, u1 * K, v1 * K)})


# ---------------------------------------------------------------- the shop

def shop():
    p = Piece("banco_festa", M, W, ao=False)
    slab(p, "corpo", (0, 1.2, 4), (16, 8.6, 15.6), AT["CREAM"]), slab(p, "zoccolo", (0, 0, 3.6), (16, 1.2, 15.6), AT["RED"], ALL)
    for k in range(4):  # stripes of a fair
        p.box("riga_%d" % k, (1 + 4 * k, 1.2, 3.7), (3 + 4 * k, 8.6, 4), AT["RED" if k % 2 == 0 else "BLUE"], "north east west")
    slab(p, "mensola", (0, 8.6, 4), (16, 9.1, 15.6), AT["WOOD"]), slab(p, "schiena", (0, 9.1, 15), (16, 14.2, 15.6), AT["WOOD"]), slab(p, "piano", (0, 14.2, 3.4), (16, 15.2, 16), AT["WOOD"])
    p.box("vetro", (0, 9.1, 3.8), (16, 14.2, 4), AT["PANE"], "north south")
    for k, n in enumerate((10, 13, 15)):  # what sparkles, in a row
        box_of(p, "scatola_%d" % k, n, 0.7 + 5.1 * k, 9.1, 7, 4.4, 3.4, 5)
    for k in range(3):
        p.box("mazzetto_%d" % k, (1.4 + 5.1 * k, 12.5, 9), (4.2 + 5.1 * k, 13, 9.6), AT[("ALU", "YELLOW", "ORANGE")[k]], ALL)
    p.write()

    p = Piece("vetrina_botti", M, W, ao=False)
    slab(p, "schiena", (0.4, 0, 15), (15.6, 31.6, 16), AT["DARK"], ALL), slab(p, "zoccolo", (0.4, 0, 6.4), (15.6, 2.4, 15), AT["DARK"], ALL)
    for k, x in enumerate((0.4, 14.8)):
        slab(p, "fianco_%d" % k, (x, 2.4, 6.4), (x + 0.8, 29.2, 15), AT["STEEL"], ALL)
    slab(p, "cimasa", (0.4, 29.2, 6), (15.6, 31.6, 15), AT["DARK"], ALL), written(p, "eta", 1.6, 14.4, 29.7, 31.2, 5.8, (15, 0, 28, 3), 0.2, AT["RED"])
    for k, y in enumerate((9.2, 16, 22.8)):
        p.box("ripiano_%d" % k, (1.2, y, 7), (14.8, y + 0.5, 15), AT["ALU"], "north up down")
    rows = ((2.4, ((3, 1.6, 6.2, 5), (2, 8.2, 6.2, 5))), (9.7, ((0, 1.6, 4, 4.4), (1, 5.9, 4, 4.4), (4, 10.2, 4.2, 4.8))), (16.5, ((5, 1.6, 3, 4), (6, 4.8, 3, 4), (7, 8, 3, 4), (8, 11.2, 3, 4))), (23.3, ((9, 1.6, 4, 4.6), (20, 6, 3.8, 5), (22, 10.2, 4, 5))))
    for r, (y, goods) in enumerate(rows):
        for k, (n, x, w, h) in enumerate(goods):
            box_of(p, "pacco_%d%d" % (r, k), n, x, y, 9, w, h, 5)
    for k, x in enumerate((1.2, 8.1)):  # two panes, a lock between them
        slab(p, "anta_%d" % k, (x, 2.8, 6.5), (x + 6.7, 28.8, 6.7), AT["PANE"], "north south")
    slab(p, "montante", (7.7, 2.4, 6.2), (8.3, 29.2, 6.9), AT["ALU"], ALL)
    p.box("lucchetto", (7.2, 14.4, 5.4), (8.8, 16, 6.2), AT["YELLOW"], ALL), p.box("lucchetto_arco", (7.5, 16, 5.6), (8.5, 17, 6), AT["ALU"], "north south east west up")
    p.write()

    p = Piece("scaffale_festa", M, W, ao=False)
    for k, x in enumerate((0.2, 15)):
        slab(p, "fianco_%d" % k, (x, 0, 7), (x + 0.8, 31.6, 16), AT["CREAM"], ALL)
    slab(p, "schiena", (1, 0, 15.2), (15, 31.6, 16), AT["YELLOW"], "north"), slab(p, "cappello", (0.2, 31, 6.6), (15.8, 32, 16), AT["RED"], ALL)
    for k, y in enumerate((0.6, 8.6, 16.6, 24.2)):
        p.box("ripiano_%d" % k, (1, y, 7), (15, y + 0.6, 15.2), AT["CREAM"], "north up down")
    for k in range(3):  # paper hats, one over the other
        for n in range(3):
            c = ("RED", "BLUE", "GREEN")[(k + n) % 3]
            p.box("cappello_%d%d" % (k, n), (2 + 4.4 * k + 0.35 * n, 1.2 + 1.7 * n, 9 + 0.35 * n), (5.4 + 4.4 * k - 0.35 * n, 2.9 + 1.7 * n, 12.4 - 0.35 * n), AT[c], ALL)
        p.box("pon_%d" % k, (3.3 + 4.4 * k, 6.3, 10.3), (4.1 + 4.4 * k, 7, 11.1), AT["YELLOW"], ALL)
    for k in range(4):  # cups in a pile, rolls of streamers
        c = ("RED", "YELLOW", "BLUE", "GREEN")[k]
        p.box("bicchieri_%d" % k, (1.8 + 3.3 * k, 9.2, 9.6), (3.8 + 3.3 * k, 13.6, 11.6), AT[c], ALL), p.box("orlo_%d" % k, (1.6 + 3.3 * k, 13.6, 9.4), (4 + 3.3 * k, 14.2, 11.8), AT["WHITE"], ALL)
        for n in range(2):
            p.box("stella_%d%d" % (k, n), (1.6 + 3.3 * k, 17.2 + 2.2 * n, 9), (4.4 + 3.3 * k, 19.2 + 2.2 * n, 11.6), AT[("ORANGE", "TENT", "TOMATO", "CRATE")[(k + n) % 4]], ALL), p.box("foro_%d%d" % (k, n), (2.6 + 3.3 * k, 17.8 + 2.2 * n, 8.9), (3.4 + 3.3 * k, 18.6 + 2.2 * n, 9), AT["DARK"], "north")
    for k, n in enumerate((18, 17, 24)):
        box_of(p, "scatola_%d" % k, n, 1.6 + 4.5 * k, 24.8, 9.4, 4, 4.4, 4.6)
    p.write()

    p = Piece("espositore_stelline", M, W, ao=False)
    p.box("piede", (3, 0, 5), (13, 0.8, 11), AT["CARD"], ALL), p.box("vasca", (3.2, 0.8, 5.4), (12.8, 3, 10.4), AT["RED"], ALL), written(p, "cartello", 3.2, 12.8, 3, 10.8, 10.4, (30, 0, 42, 9), 0.4, AT["CARD"])
    for k in range(7):  # the ends of the sticks, all at their own height
        x, z = 3.8 + 1.2 * k, 6.2 + 1.3 * (k % 3)
        p.box("filo_%d" % k, (x, 3, z), (x + 0.4, 6.2 + 0.7 * ((k * 3) % 4), z + 0.4), AT["ALU" if k % 2 else "GREY"], ALL)
    p.write()

    p = Piece("espositore_luci", M, W, ao=False)
    for k, (x, z) in enumerate(((1, 6), (14.2, 6), (1, 13.4), (14.2, 13.4))):
        slab(p, "gamba_%d" % k, (x, 0, z), (x + 0.8, 24.4, z + 0.8), AT["ALU"], ALL)
    for r, (y, goods) in enumerate(((3, (13, 14, 15)), (10, (11, 12, 19)), (17, (10, 16, 18)))):
        p.box("cestello_%d" % r, (1.4, y, 6.2), (14.6, y + 0.5, 14), AT["ALU"], ALL), p.box("sponda_%d" % r, (1.4, y + 0.5, 6.2), (14.6, y + 1.6, 6.5), AT["RED"], "north south up")
        for k, n in enumerate(goods):
            box_of(p, "pacco_%d%d" % (r, k), n, 1.9 + 4.2 * k, y + 0.5, 8.4, 3.8, 4.6, 3.6)
    for k in range(9):
        p.box("stecco_%d" % k, (2.2 + 1.35 * k, 22.1, 9.4), (2.5 + 1.35 * k, 23.6 + 0.6 * (k * 5 % 3), 9.7), AT["ALU"], SIDES)
    written(p, "insegna", 0.4, 15.6, 25, 30.4, 8.6, (15, 4, 29, 9), 0.6, AT["DARK"], True)
    p.write()

    p = Piece("palloncini_grappolo", M, ao=False)
    p.box("peso", (6.6, 0, 6.6), (9.4, 1.8, 9.4), AT["RED"], ALL), p.box("fiocco", (6.2, 1.8, 7.6), (9.8, 2.6, 8.4), AT["YELLOW"], ALL)
    for k, (x, y, z, c) in enumerate(((8, 27, 8, "RED"), (3.4, 23.4, 6.6, "YELLOW"), (12.6, 23, 7.6, "BLUE"), (7.2, 21.6, 3.8, "GREEN"), (8.8, 20.6, 12.2, "ORANGE"), (4.6, 28.2, 11, "TENT"), (12, 28.4, 11.4, "TOMATO"))):
        for n, (a, b, q) in enumerate(((2.4, 1.7, 1.7), (1.7, 2.9, 1.7), (1.7, 1.7, 2.4))):
            p.box("palla_%d%d" % (k, n), (x - a, y - b, z - q), (x + a, y + b, z + q), AT[c], ALL)
        p.box("nodo_%d" % k, (x - 0.4, y - 3.5, z - 0.4), (x + 0.4, y - 2.9, z + 0.4), AT[c], ALL)
        long_ = y - 3.5 - 2.4
        dx, dz = x - 8, z - 8
        lean, turn = math.degrees(math.atan2(math.hypot(dx, dz), long_)), math.atan2(dx, dz)
        if abs(dx) >= abs(dz):
            p.box("filo_%d" % k, (7.9, 2.4, 7.9), (8.1, 2.4 + math.hypot(dx, long_), 8.1), AT["WHITE"], SIDES, turn=("z", -math.degrees(math.atan2(dx, long_)), (8, 2.4, 8)))
        else:
            p.box("filo_%d" % k, (7.9, 2.4, 7.9), (8.1, 2.4 + math.hypot(dz, long_), 8.1), AT["WHITE"], SIDES, turn=("x", math.degrees(math.atan2(dz, long_)), (8, 2.4, 8)))
        del lean, turn
    p.write()

    p = Piece("cesta_coriandoli", M, W, ao=False)
    slab(p, "cesta", (2.4, 0, 2.4), (13.6, 6.4, 13.6), AT["STRAW"], ALL), slab(p, "orlo", (1.9, 6.4, 1.9), (14.1, 7.4, 14.1), AT["WOOD"], ALL), p.box("dentro", (2.9, 7.4, 2.9), (13.1, 7.8, 13.1), AT["PAPER"], "up north south east west")
    for k, (x, z, c) in enumerate(((4, 4, "RED"), (7.4, 3.6, "BLUE"), (10.4, 5, "YELLOW"), (4.4, 8.2, "GREEN"), (8, 7.6, "ORANGE"), (10.8, 9.8, "TENT"), (6, 11, "TOMATO"))):
        p.box("sacchetto_%d" % k, (x - 1.3, 7.8, z - 1.1), (x + 1.3, 10.4 + 0.5 * (k % 3), z + 1.1), AT[c], ALL), p.box("legaccio_%d" % k, (x - 0.5, 10.4 + 0.5 * (k % 3), z - 0.4), (x + 0.5, 11.4 + 0.5 * (k % 3), z + 0.4), AT["WHITE"], ALL)
    p.write()

    p = Piece("cartello_botti", M, W, ao=False)
    slab(p, "cornice", (0.8, 0.8, 15.2), (15.2, 15.2, 16), AT["WOOD"]), written(p, "foglio", 1.3, 14.7, 1.3, 14.7, 15, (0, 0, 14, 14), 0.2, AT["PAPER"])
    p.write()

    p = Piece("festone_carta", M, ao=False)
    p.box("filo", (0, 12.6, 15.4), (16, 12.9, 15.7), AT["WHITE"], "north up down")
    for k in range(6):
        drop, c = 2.6 * math.sin((k + 0.5) * math.pi / 6), ("RED", "YELLOW", "GREEN", "BLUE", "ORANGE", "TENT")[k]
        for n in range(3):  # little flags, narrower and narrower
            p.box("bandierina_%d%d" % (k, n), (0.4 + 2.62 * k + 0.4 * n, 10.6 - drop - 1.6 * n, 15.3), (2.6 + 2.62 * k - 0.4 * n, 12.4 - drop - 1.6 * n + (0.2 if n == 0 else -0.2), 15.5), AT[c], "north south east west down")
        p.box("laccio_%d" % k, (1.4 + 2.62 * k, 12.4 - drop, 15.4), (1.6 + 2.62 * k, 12.7, 15.6), AT["WHITE"], "north east west")
    p.write()

    p = Piece("avviso_botti", M, W, ao=False)
    for k, x in enumerate((1.4, 13.4)):
        slab(p, "gamba_%d" % k, (x, 0, 7.4), (x + 1.2, 31.4, 8.6), AT["WOOD"], ALL), p.box("piede_%d" % k, (x - 0.2, 0, 4), (x + 1.4, 1, 12), AT["WOOD"], ALL)
    slab(p, "tettoia", (0.4, 30.4, 5.6), (15.6, 31.4, 10.4), AT["BROWN"], ALL), written(p, "foglio", 2.6, 13.4, 8.6, 30, 7.2, (44, 0, 64, 26), 0.8, AT["WOOD"], True)
    p.write()

    p = Piece("cartello_orario", M, W, ao=False)
    for k, (turn, z) in enumerate(((-12, 6.6), (12, 9))):
        area = (66, 0, 79, 18)
        u0, v0, u1, v1 = area
        face = "north" if k == 0 else "south"
        p.box("anta_%d" % k, (3, 0.2, z - 0.3), (13, 14.4, z + 0.3), AT["WOOD"], ALL, {face: R(W, u0 * K, v0 * K, u1 * K, v1 * K)}, turn=("x", turn, (8, 14.4, z)))
    p.box("cerniera", (3.4, 14, 7.2), (12.6, 14.9, 8.4), AT["ALU"], ALL)
    p.write()


# ---------------------------------------------------------------- at home and in the square

def table():
    """The table of the supper, three blocks long: what everybody has brought."""
    p = Piece("tavola_cenone", M, ao=False)
    slab(p, "piano", (0.4, 12.4, 1), (47.6, 13.4, 15), AT["WOOD"], ALL)
    for k, (x, z) in enumerate(((1.4, 2), (45, 2), (1.4, 12.4), (45, 12.4))):
        slab(p, "gamba_%d" % k, (x, 0, z), (x + 1.6, 12.4, z + 1.6), AT["WOOD"], SIDES)
    slab(p, "tovaglia", (0.2, 13.4, 0.8), (47.8, 13.8, 15.2), AT["RED"], ALL), slab(p, "cade_n", (0.2, 9.6, 0.6), (47.8, 13.8, 0.8), AT["RED"], "north south down"), slab(p, "cade_s", (0.2, 9.6, 15.2), (47.8, 13.8, 15.4), AT["RED"], "north south down")
    slab(p, "striscia", (0.2, 13.8, 6.6), (47.8, 13.95, 9.4), AT["YELLOW"], "north south east west up")
    top = 13.8
    for k in range(8):  # places laid
        x, z = 4 + 13.2 * (k // 2), 3.2 if k % 2 == 0 else 12.8
        p.box("piatto_%d" % k, (x - 2, top, z - 1.9), (x + 2, top + 0.35, z + 1.9), AT["WHITE"], ALL), p.box("fondo_%d" % k, (x - 1.2, top + 0.35, z - 1.1), (x + 1.2, top + 0.55, z + 1.1), AT["BROWN" if k % 3 else "OLIVE"], "north south east west up")
        p.box("calice_%d" % k, (x + 2.6, top, z - 0.5), (x + 3.4, top + 2.6, z + 0.3), AT["PANE"], ALL), p.box("vino_%d" % k, (x + 2.75, top + 1.2, z - 0.35), (x + 3.25, top + 2.2, z + 0.15), AT["LEMON"], ALL)
        p.box("tovagliolo_%d" % k, (x - 3.6, top, z - 1.2), (x - 2.4, top + 0.2, z + 1.2), AT["CREAM"], "north south east west up")
    # lentils, sfincione, arancine, involtini, the cassata, oranges
    p.box("lenticchie", (6.6, 13.95, 6), (11.4, 15.6, 10), AT["COPPER"], ALL), p.box("lenticchie_su", (7.1, 15.6, 6.5), (10.9, 15.9, 9.5), AT["OLIVE"], "north south east west up"), p.box("mestolo", (9.6, 15.7, 5), (10.1, 16.1, 8.6), AT["ALU"], ALL)
    p.box("teglia", (13.6, 13.95, 5.6), (20.4, 14.6, 10.4), AT["DARK"], ALL), p.box("sfincione", (14, 14.6, 6), (20, 15.3, 10), AT["TOMATO"], ALL)
    for k in range(6):
        p.box("mollica_%d" % k, (14.4 + 1.9 * (k % 3), 15.3, 6.5 + 1.8 * (k // 3)), (15.5 + 1.9 * (k % 3), 15.45, 7.6 + 1.8 * (k // 3)), AT["PASTA"], "north south east west up")
    p.box("vassoio", (22, 13.95, 5.4), (28, 14.3, 10.6), AT["WHITE"], ALL)
    for k in range(5):
        x, z = 23.3 + 1.75 * (k % 3) + (0.9 if k > 2 else 0), 6.8 + 2.1 * (k // 3)
        p.box("arancina_%d" % k, (x - 0.8, 14.3, z - 0.8), (x + 0.8, 15.9, z + 0.8), AT["ORANGE"], ALL), p.box("punta_%d" % k, (x - 0.45, 15.9, z - 0.45), (x + 0.45, 16.5, z + 0.45), AT["ORANGE"], ALL)
    p.box("piatto_cassata", (30.2, 13.95, 5), (37.2, 14.3, 11), AT["ALU"], ALL), p.box("cassata", (30.9, 14.3, 5.6), (36.5, 16.4, 10.4), AT["WHITE"], ALL)
    for k in range(6):
        p.box("pasta_reale_%d" % k, (31 + 0.95 * k, 14.4, 5.5), (31.5 + 0.95 * k, 16.3, 5.65), AT["GREEN"], "north"), p.box("frutta_%d" % k, (31.3 + 1.7 * (k % 3), 16.4, 6.3 + 2.2 * (k // 3)), (32.3 + 1.7 * (k % 3), 17, 7.3 + 2.2 * (k // 3)), AT[("RED", "ORANGE", "GREEN")[k % 3]], ALL)
    p.box("cesto", (39.2, 13.95, 6), (43.6, 15.4, 10), AT["STRAW"], ALL)
    for k in range(5):
        p.box("arancia_%d" % k, (39.6 + 1.4 * (k % 3), 15.2 + (0.8 if k > 2 else 0), 6.5 + 1.5 * (k % 2)), (41 + 1.4 * (k % 3), 16.6 + (0.8 if k > 2 else 0), 7.9 + 1.5 * (k % 2)), AT["ORANGE"], ALL)
    for k, x in enumerate((12.4, 29.2, 45)):  # two bottles still shut, and a candle
        if k == 1:
            p.box("candela", (x - 0.5, 13.95, 7.5), (x + 0.5, 17.6, 8.5), AT["CREAM"], ALL), p.box("fiamma", (x - 0.25, 17.6, 7.75), (x + 0.25, 18.7, 8.25), AT["LAMP"], ALL)
            continue
        p.box("bottiglia_%d" % k, (x - 0.8, 13.95, 7.2), (x + 0.8, 17.6, 8.8), AT["GLASS"], ALL), p.box("collo_%d" % k, (x - 0.4, 17.6, 7.6), (x + 0.4, 19.6, 8.4), AT["YELLOW"], ALL), p.box("etichetta_%d" % k, (x - 0.85, 14.8, 7.1), (x + 0.85, 16.4, 7.2), AT["PAPER"], "north")
    p.write()

    p = Piece("brindisi_pronto", M, ao=False)
    p.box("vassoio", (2, 0, 4), (14, 0.5, 12), AT["ALU"], ALL)
    for k in range(6):
        x, z = 3.4 + 2.2 * (k % 3), 5.4 + 4 * (k // 3)
        p.box("stelo_%d" % k, (x + 0.35, 0.5, z + 0.35), (x + 0.65, 1.7, z + 0.65), AT["PANE"], SIDES), p.box("calice_%d" % k, (x, 1.7, z), (x + 1, 4.3, z + 1), AT["PANE"], ALL), p.box("bollicine_%d" % k, (x + 0.15, 1.8, z + 0.15), (x + 0.85, 3.6, z + 0.85), AT["LEMON"], ALL)
    p.box("bottiglia", (10.6, 0.5, 6.8), (12.6, 5.4, 8.8), AT["GLASS"], ALL), p.box("collo", (11.1, 5.4, 7.3), (12.1, 7.8, 8.3), AT["YELLOW"], ALL), p.box("etichetta", (10.7, 1.8, 6.7), (12.5, 3.8, 6.8), AT["PAPER"], "north")
    p.write()


def square():
    p = Piece("schermo_conto", M, ao=False)
    for k, x in enumerate((2, 44.8)):
        slab(p, "palo_%d" % k, (x, 0, 7), (x + 1.2, 14, 9), AT["ALU"], ALL), slab(p, "piede_%d" % k, (x - 1.6, 0, 3), (x + 2.8, 1, 13), AT["DARK"], ALL)
    slab(p, "cassa", (0.4, 14, 6.6), (47.6, 47.4, 10), AT["DARK"], ALL), slab(p, "vetro", (1.6, 15.2, 6.3), (46.4, 46.2, 6.6), AT["RUBBER"], "north east west up down")
    for k in range(12):  # little lamps along the edge
        p.box("lampada_%d" % k, (2.4 + 3.75 * k, 46.4, 6.1), (3.2 + 3.75 * k, 47.2, 6.6), AT[("LAMP", "YELLOW", "ORANGE")[k % 3]], "north east west up down"), p.box("lampada_b%d" % k, (2.4 + 3.75 * k, 14.2, 6.1), (3.2 + 3.75 * k, 15, 6.6), AT[("ORANGE", "LAMP", "YELLOW")[k % 3]], "north east west up down")
    p.write()

    p = Piece("insegna_buon_anno", M, W, ao=False)
    written(p, "pannello", 0.4, 79.6, 2, 30, 7.4, (0, 30, 78, 58), 0.8, AT["DARK"])
    for k, x in enumerate((8, 39, 70)):
        slab(p, "staffa_%d" % k, (x, 0, 8.2), (x + 1.6, 31.6, 9.4), AT["ALU"], ALL)
    slab(p, "cavo", (0.4, 30.4, 7.6), (79.6, 30.8, 8), AT["RUBBER"], "north south up down east west")
    p.write()

    p = Piece("casse_spettacolo", M, ao=False)
    # on the barge: shut boxes under a sheet, and nothing one could learn anything from
    slab(p, "pianale", (0, 0, 0), (32, 1.4, 16), AT["WOOD"], ALL)
    for k in range(4):
        slab(p, "cassa_%d" % k, (1 + 7.8 * k, 1.4, 2), (7.4 + 7.8 * k, 9.4, 14), AT["BROWN" if k % 2 else "WOOD"], ALL), p.box("telo_%d" % k, (0.8 + 7.8 * k, 9.4, 1.8), (7.6 + 7.8 * k, 10, 14.2), AT["TENT" if k % 2 else "OLIVE_D"], ALL) if (1 + 7.8 * k) // 16 == (7.6 + 7.8 * k) // 16 else slab(p, "telo_%d" % k, (0.8 + 7.8 * k, 9.4, 1.8), (7.6 + 7.8 * k, 10, 14.2), AT["TENT"], ALL)
        p.box("cinghia_%d" % k, (3.9 + 7.8 * k, 1.4, 1.85), (4.6 + 7.8 * k, 9.4, 2), AT["ORANGE"], "north east west")
    slab(p, "corda", (0.2, 11.4, 0.4), (31.8, 11.8, 0.8), AT["ORANGE"], ALL)
    for k, x in enumerate((0.3, 15.2, 30.9)):
        p.box("paletto_%d" % k, (x, 1.4, 0.3), (x + 0.7, 12.4, 0.9), AT["ALU"], ALL)
    p.write()


# ---------------------------------------------------------------- the morning after

def after():
    rng = random.Random(3134)
    for n in range(4):
        p = Piece("resti_botti_%d" % (n + 1), M, W, ao=False)
        for k in range(5 + n):  # little papers
            x, z, c = rng.uniform(0.6, 14), rng.uniform(0.6, 14), rng.choice(("RED", "YELLOW", "BLUE", "GREEN", "WHITE", "ORANGE"))
            p.box("carta_%d" % k, (x, 0.02 + 0.012 * k, z), (x + rng.uniform(0.5, 1.3), 0.1 + 0.012 * k, z + rng.uniform(0.5, 1.3)), AT[c], "up north south east west", turn=("y", rng.choice((0, 22.5, 45, -22.5)), (x, 0, z)))
        for k in range(2 + n % 2):  # tubes, burnt at one end
            x, z, a, c = rng.uniform(2, 10), rng.uniform(3, 13), rng.choice((0, 22.5, 45, -22.5, -45)), rng.choice(("RED", "CARD", "BROWN"))
            p.box("tubo_%d" % k, (x, 0.05 + 0.02 * k, z), (x + 3.6, 1.15 + 0.02 * k, z + 1.1), AT[c], ALL, turn=("y", a, (x + 2, 0, z + 0.5))), p.box("nero_%d" % k, (x + 3.6, 0.1 + 0.02 * k, z + 0.05), (x + 4.4, 1.1 + 0.02 * k, z + 1.05), AT["RUBBER"], ALL, turn=("y", a, (x + 2, 0, z + 0.5)))
        if n in (1, 3):  # a box that has had its evening
            k = (0, 1)[n == 3]
            u0, v0, u1, v1 = pack(k)
            p.box("cassetta", (5, 0.04, 5.4), (11.4, 3.4, 11), AT["CARD"], ALL, {"north": R(W, u0 * K, v0 * K, u1 * K, v1 * K), "up": AT["RUBBER"]}, turn=("y", 22.5 if n == 1 else -22.5, (8, 0, 8)))
        if n == 2:  # a bottle on its side
            p.box("bottiglia", (4, 0.06, 9.6), (8.6, 1.9, 11.4), AT["GLASS"], ALL), p.box("collo", (8.6, 0.6, 10.1), (10.6, 1.4, 10.9), AT["GLASS"], ALL)
        p.write()

    p = Piece("sacco_resti", M, ao=False)
    slab(p, "sacco", (3, 0, 3.6), (13, 8, 12.4), AT["PANE"], ALL), p.box("collo", (5, 8, 5.4), (11, 9.8, 10.6), AT["PANE"], ALL), p.box("legaccio", (6.2, 9.8, 6.4), (9.8, 10.6, 9.6), AT["ORANGE"], ALL), p.box("ciuffo", (5.6, 10.6, 5.8), (10.4, 12.2, 10.2), AT["PANE"], ALL)
    for k, (x, y, z, c) in enumerate(((3.6, 0.4, 4.2, "RED"), (7, 0.4, 5, "CARD"), (9.4, 0.4, 8, "BROWN"), (4, 3, 7.4, "YELLOW"), (8, 3.4, 4.4, "BLUE"), (5.4, 5.4, 6, "CARD"), (9, 5.2, 8.6, "RED"))):
        p.box("cartone_%d" % k, (x, y, z), (x + 3, y + 2.2, z + 2.6), AT[c], ALL)
    p.write()

    p = Piece("banchetto_marina", M, W, ao=False)
    slab(p, "piano", (0.6, 11.6, 2), (31.4, 12.4, 14), AT["WOOD"], ALL)
    for k, (x, z) in enumerate(((1.6, 3), (29.2, 3), (1.6, 12), (29.2, 12))):
        slab(p, "gamba_%d" % k, (x, 0, z), (x + 1.2, 11.6, z + 1.2), AT["ALU"], SIDES)
    written(p, "striscione", 1.4, 30.6, 3.4, 11.4, 1.6, (82, 49, 108, 57), 0.3, AT["CREAM"])
    for k in range(5):  # gloves, sacks folded, the flask and its cups
        p.box("guanto_%d" % k, (2 + 1.9 * k, 12.4, 4 + 0.6 * (k % 2)), (3.5 + 1.9 * k, 12.9, 7 + 0.6 * (k % 2)), AT["YELLOW" if k % 2 else "ORANGE"], "north south east west up")
    for k in range(4):
        slab(p, "piega_%d" % k, (12.6, 12.4 + 0.5 * k, 5), (18, 12.8 + 0.5 * k, 10), AT["BAG" if k % 2 else "GREY"], "north south east west up")
    slab(p, "termos", (22, 12.4, 6), (24.6, 18.6, 8.6), AT["RED"], ALL), p.box("tappo", (22.4, 18.6, 6.4), (24.2, 19.8, 8.2), AT["ALU"], ALL)
    for k in range(4):
        p.box("tazza_%d" % k, (25.6 + 1.5 * (k % 2), 12.4, 5 + 2 * (k // 2)), (26.7 + 1.5 * (k % 2), 13.8, 6.1 + 2 * (k // 2)), AT["WHITE"], ALL)
    p.write()

    p = Piece("calza_befana", M, ao=False)
    p.box("chiodo", (7.6, 14.6, 14.6), (8.4, 15.4, 16), AT["ALU"], ALL), p.box("asola", (7.4, 13.4, 14.4), (8.6, 14.8, 15), AT["RED"], ALL)
    p.box("bordo", (4.6, 11, 13), (11.4, 13.6, 16), AT["WHITE"], ALL), p.box("gamba", (5, 5, 13.3), (11, 11, 15.8), AT["RED"], ALL), p.box("piede", (1.8, 1.4, 13.2), (11, 5, 15.9), AT["RED"], ALL), p.box("punta", (1, 1.8, 13.4), (1.8, 4.4, 15.7), AT["GREEN"], ALL), p.box("tallone", (9.4, 1.3, 13.1), (11.1, 3, 16), AT["GREEN"], ALL)
    p.box("toppa", (6.4, 6.6, 13.2), (8.8, 8.8, 13.3), AT["YELLOW"], "north"), p.box("bastoncino", (6, 13.6, 14), (6.7, 16, 14.7), AT["CHECK"], ALL), p.box("arancia", (8.6, 13.4, 13.6), (10.6, 15.2, 15.4), AT["ORANGE"], ALL), p.box("carbone", (7, 13.4, 13.8), (8.4, 14.5, 15), AT["RUBBER"], ALL)
    p.write()

    p = Piece("lanterna_quiete", M, ao=False)
    slab(p, "piede", (6, 0, 6), (10, 1, 10), AT["DARK"], ALL), slab(p, "palo", (7.6, 1, 7.6), (8.4, 20, 8.4), AT["WOOD"], ALL), p.box("braccio", (7.7, 19.2, 3.6), (8.3, 19.8, 8), AT["WOOD"], ALL)
    slab(p, "carta", (5.4, 9.4, 2), (10.6, 17.6, 7.2), AT["LAMP"], ALL)
    for k, y in enumerate((9, 13.2, 17.4)):
        slab(p, "cerchio_%d" % k, (5.1, y, 1.7), (10.9, y + 0.5, 7.5), AT["WOOD"], ALL)
    p.box("gancio", (7.8, 17.9, 4.4), (8.2, 19.2, 4.8), AT["ALU"], SIDES)
    for k, (x, y) in enumerate(((6.4, 14.4), (8.8, 15.6), (7.6, 11))):  # stars cut in the paper
        p.box("stella_%d" % k, (x, y, 1.9), (x + 0.9, y + 0.9, 2), AT["YELLOW"], "north")
    p.write()

    p = Piece("targa_quiete", M, W, ao=False)
    slab(p, "piastra", (0.6, 3, 15.4), (15.4, 11.4, 16), AT["COPPER"]), written(p, "scritta", 1, 15, 3.4, 11, 15.2, (82, 36, 104, 48), 0.2, AT["BLUE"])
    for k, x in enumerate((1.2, 14.2)):
        p.box("vite_%d" % k, (x, 3.2, 15), (x + 0.5, 3.7, 15.2), AT["ALU"], ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "silvestro_pezzi")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    assert all(n in GOODS for n, _ in PACKS)
    words()
    shop()
    table()
    square()
    after()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
