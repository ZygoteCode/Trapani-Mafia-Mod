#!/usr/bin/env python3
"""
What stands about in the life of every day (phase 32 [NC3-236]): the number over a window, the card of who has gone for a coffee, the booth of the photographs. Each part of the phase adds its own; every word on them is ours.

    python -X utf8 -P -E tools/gen_quotidiano.py        the drafts in art/blockbench/bozze, then: python -X utf8 tools/blockbench_mcp.py porta quotidiano
"""
import os
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_campo import AT, M, SIDES, cut, middle, slab
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, NARROW
from gen_vendere import lettering

K, W = 8, "quotidiano_scritte"
draft.SIZES.update({W: (128 * K, 80 * K)})
PAPER, INK, RED, GREEN, BLUE, GOLD, SEA = "#F7F1E1", "#24262B", "#C2352B", "#3E8F52", "#2C5C94", "#E8B93A", "#2C7C97"


def words():
    s = Sheet(128 * K, 80 * K, 9832)

    def back_soon(d, w, h):
        d.rectangle((0, 0, w, h), fill=PAPER), d.rectangle((0, 0, w - 1, h - 1), outline=RED, width=9)
        middle(d, (0, h * 0.06, w, h * 0.52), "TORNO SUBITO", BOLD, int(h * 0.34), RED), middle(d, (0, h * 0.5, w, h * 0.9), "(sono al bar di fronte)", HAND, int(h * 0.26), INK)
        d.ellipse((w * 0.80, h * 0.60, w * 0.95, h * 0.94), outline="#C9A87A", width=8)  # the cup has been put down here
    lettering(s, 0, 0, 14 * K, 9 * K, back_soon)

    def booth(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F2C84B"), middle(d, (0, 0, w * 0.74, h), "FOTOTESSERE", BOLD, int(h * 0.62), INK)
        d.ellipse((w * 0.78, h * 0.08, w * 0.78 + h * 0.84, h * 0.92), fill=RED), middle(d, (w * 0.78, h * 0.08, w * 0.78 + h * 0.84, h * 0.92), "5 €", BOLD, int(h * 0.36), "#FFFFFF")
    lettering(s, 15 * K, 0, 30 * K, 6 * K, booth)

    def samples(d, w, h):
        """Four times the same person, who has moved each time."""
        d.rectangle((0, 0, w, h), fill="#FFFFFF")
        for k in range(4):
            x, y = w * (0.06 + 0.47 * (k % 2)), h * (0.05 + 0.47 * (k // 2))
            a, b = w * 0.41, h * 0.42
            d.rectangle((x, y, x + a, y + b), fill="#BFD6E2")
            dx = (0, 0.05, -0.05, 0.02)[k] * w
            d.ellipse((x + a * 0.3 + dx, y + b * 0.18, x + a * 0.7 + dx, y + b * 0.62), fill="#D8A47E"), d.pieslice((x + a * 0.27 + dx, y + b * 0.1, x + a * 0.73 + dx, y + b * 0.56), 180, 360, fill="#3A2418")
            d.rectangle((x + a * 0.16 + dx, y + b * 0.66, x + a * 0.84 + dx, y + b), fill=("#3F78B8", "#3F78B8", "#3F78B8", "#3F78B8")[k])
            if k == 2:  # with the eyes shut: the one that will be used
                d.line((x + a * 0.38 + dx, y + b * 0.4, x + a * 0.46 + dx, y + b * 0.4), fill=INK, width=4), d.line((x + a * 0.54 + dx, y + b * 0.4, x + a * 0.62 + dx, y + b * 0.4), fill=INK, width=4)
            else:
                for u in (0.41, 0.56):
                    d.ellipse((x + a * u + dx, y + b * 0.37, x + a * (u + 0.04) + dx, y + b * 0.42), fill=INK)
    lettering(s, 46 * K, 0, 10 * K, 13 * K, samples)

    def rules(d, w, h):
        d.rectangle((0, 0, w, h), fill=BLUE), middle(d, (0, h * 0.02, w, h * 0.24), "NON SORRIDERE", BOLD, int(h * 0.15), "#FFFFFF")
        for k, line in enumerate(("sgabello: gira", "tendina: chiusa", "occhi: aperti")):
            middle(d, (0, h * (0.27 + 0.23 * k), w, h * (0.5 + 0.23 * k)), line, NARROW, int(h * 0.15), "#F2D88A")
    lettering(s, 57 * K, 0, 12 * K, 9 * K, rules)

    def sheet(d, w, h):
        """Typed, stuck with tape, and somebody has answered with another pen."""
        d.rectangle((0, 0, w, h), fill="#FBF9F1"), middle(d, (0, h * 0.05, w, h * 0.2), "AVVISO", BOLD, int(h * 0.13), INK)
        for k in range(6):
            d.rectangle((w * 0.12, h * (0.25 + 0.075 * k), w * (0.88 - 0.17 * (k in (2, 5))), h * (0.275 + 0.075 * k)), fill="#6E7278")
        middle(d, (w * 0.08, h * 0.72, w * 0.92, h * 0.86), "e lei chi è?", HAND, int(h * 0.1), BLUE), middle(d, (w * 0.3, h * 0.85, w * 0.98, h * 0.97), "Interno 6", HAND, int(h * 0.075), RED)
    lettering(s, 70 * K, 0, 9 * K, 12 * K, sheet)

    def closed(d, w, h):
        d.rectangle((0, 0, w, h), fill=GOLD), d.rectangle((0, 0, w - 1, h - 1), outline=INK, width=10)
        middle(d, (0, h * 0.05, w, h * 0.36), "VILLA CHIUSA", BOLD, int(h * 0.24), INK), middle(d, (0, h * 0.36, w, h * 0.62), "PER ALLERTA METEO", BOLD, int(h * 0.15), RED)
        middle(d, (0, h * 0.62, w, h * 0.92), "gli alberi si agitano, voi no", HAND, int(h * 0.15), INK)
    lettering(s, 80 * K, 0, 24 * K, 12 * K, closed)

    def fuel(d, w, h):
        d.rectangle((0, 0, w, h), fill="#1F5E9C"), d.rectangle((0, h * 0.9, w, h), fill=GOLD)
        middle(d, (0, h * 0.04, w, h * 0.5), "BENZINA", BOLD, int(h * 0.36), "#FFFFFF"), middle(d, (0, h * 0.46, w, h * 0.88), "oggi", HAND, int(h * 0.32), GOLD)
    lettering(s, 105 * K, 0, 14 * K, 7 * K, fuel)

    def chalk(d, w, h):
        """The court as children draw it: a square, a square, a square, two, one, two, the sky; nothing quite straight."""
        d.rectangle((0, 0, w, h), fill="#000000")
        u = w / 3
        cells = [(1, 0), (1, 1), (1, 2), (2, 3), (0, 3), (1, 4), (2, 5), (0, 5), (1, 6)]
        import random as chance
        r = chance.Random(71)
        for k, (cx, cy) in enumerate(cells):
            x0, y1 = cx * u, h - cy * u
            corners = [(x0 + r.uniform(1, 7), y1 - r.uniform(1, 7)), (x0 + u - r.uniform(1, 7), y1 - r.uniform(1, 7)), (x0 + u - r.uniform(1, 7), y1 - u + r.uniform(1, 7)), (x0 + r.uniform(1, 7), y1 - u + r.uniform(1, 7))]
            for a, b in zip(corners, corners[1:] + corners[:1]):
                d.line((*a, *b), fill="#F4F2EA", width=13)
            words = "CELU" if k == 8 else str(k + 1)
            middle(d, (x0 + u * 0.1, y1 - u * 0.86, x0 + u * 0.9, y1 - u * 0.14), words, HAND, int(u * (0.42 if k == 8 else 0.62)), "#F2C9D4" if k % 3 == 1 else "#BFE0EE" if k % 3 == 2 else "#F4F2EA")
    lettering(s, 0, 14 * K, 21 * K, 49 * K, chalk)
    for y in range(14 * K, 63 * K):  # only the chalk: the pavement is that of the street
        for x in range(21 * K):
            r, g, b = s.img.getpixel((x, y))[:3]
            light = max(r, g, b)
            s.img.putpixel((x, y), (min(255, int(r * 255 / max(1, light))), min(255, int(g * 255 / max(1, light))), min(255, int(b * 255 / max(1, light))), 235) if light > 88 else (0, 0, 0, 0))

    def nest(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F7F1E1"), d.rectangle((0, 0, w - 1, h - 1), outline=GREEN, width=10)
        middle(d, (0, h * 0.04, w, h * 0.3), "NIDO", BOLD, int(h * 0.22), GREEN), middle(d, (0, h * 0.28, w, h * 0.46), "di Caretta caretta", NARROW, int(h * 0.13), INK)
        x, y, r = w * 0.5, h * 0.66, h * 0.13  # seen from above, on its way
        d.ellipse((x - r * 1.3, y - r, x + r * 1.3, y + r), fill="#8A6A3C", outline="#5A4326", width=5), d.ellipse((x + r * 1.2, y - r * 0.4, x + r * 2, y + r * 0.4), fill="#B08E56")
        for sx, sy in ((0.8, -1.2), (0.8, 1.2), (-1.1, -1), (-1.1, 1)):
            d.ellipse((x + r * sx - r * 0.55, y + r * sy - r * 0.3, x + r * sx + r * 0.55, y + r * sy + r * 0.3), fill="#B08E56")
        middle(d, (0, h * 0.82, w, h * 0.98), "piano, dorme", HAND, int(h * 0.13), BLUE)
    lettering(s, 22 * K, 14 * K, 12 * K, 14 * K, nest)

    def works(d, w, h):
        d.rectangle((0, 0, w, h), fill=GOLD), d.rectangle((0, 0, w - 1, h - 1), outline=INK, width=12)
        middle(d, (0, h * 0.03, w, h * 0.2), "LAVORI IN CORSO", BOLD, int(h * 0.15), INK)
        rows = (("Opera", "rotonda, forse piazza"), ("Inizio lavori", "1998"), ("Fine lavori", "2001"), ("Importo", "chiedere in giro"), ("Responsabile", "in pausa"))
        for k, (a, b) in enumerate(rows):
            y = h * (0.22 + 0.125 * k)
            d.rectangle((w * 0.05, y, w * 0.95, y + h * 0.115), fill="#F7F1E1")
            middle(d, (w * 0.06, y, w * 0.42, y + h * 0.115), a, BOLD, int(h * 0.075), INK), middle(d, (w * 0.42, y, w * 0.94, y + h * 0.115), b, NARROW, int(h * 0.08), BLUE)
            if k == 2:  # and somebody has kept it up to date
                d.line((w * 0.55, y + h * 0.06, w * 0.8, y + h * 0.05), fill=RED, width=9)
        d.rectangle((w * 0.5, h * 0.47, w * 0.95, h * 0.585), fill="#F7F1E1"), middle(d, (w * 0.42, h * 0.47, w * 0.94, h * 0.585), "2001 2009 2017 presto", HAND, int(h * 0.085), RED)
        middle(d, (0, h * 0.85, w, h * 0.98), "ci scusiamo per il disagio e per il precedente cartello", NARROW, int(h * 0.075), INK)
    lettering(s, 35 * K, 14 * K, 28 * K, 20 * K, works)

    def film(d, w, h):
        """The first picture of a film of ours: a boat, a moon, and a title that nobody at the back can read."""
        for y in range(int(h)):
            f = y / h
            d.line((0, y, w, y), fill=(int(18 + 40 * f), int(26 + 52 * f), int(56 + 60 * f)))
        d.ellipse((w * 0.7, h * 0.12, w * 0.8, h * 0.29), fill="#F4EBC8"), d.rectangle((0, h * 0.66, w, h), fill="#16263C")
        for k in range(14):
            d.line((w * (0.62 + 0.012 * k), h * (0.68 + 0.021 * k), w * (0.86 - 0.012 * k), h * (0.68 + 0.021 * k)), fill="#C9BE96", width=3)
        d.polygon((w * 0.2, h * 0.62, w * 0.46, h * 0.62, w * 0.42, h * 0.72, w * 0.25, h * 0.72), fill="#0D131C"), d.line((w * 0.33, h * 0.62, w * 0.33, h * 0.3), fill="#0D131C", width=9), d.polygon((w * 0.335, h * 0.31, w * 0.335, h * 0.58, w * 0.45, h * 0.58), fill="#E8E2CC")
        middle(d, (0, h * 0.8, w, h * 0.94), "L'ULTIMO SCHIFAZZO", BOLD, int(h * 0.1), "#F4EBC8")
    lettering(s, 64 * K, 14 * K, 44 * K, 25 * K, film)

    def draughts(d, w, h):
        d.rectangle((0, 0, w, h), fill="#6B4A30")
        u = w * 0.9 / 8
        for y in range(8):
            for x in range(8):
                d.rectangle((w * 0.05 + x * u, h * 0.05 + y * u, w * 0.05 + (x + 1) * u - 1, h * 0.05 + (y + 1) * u - 1), fill="#E8D3A4" if (x + y) % 2 else "#4A2F1E")
    lettering(s, 109 * K, 14 * K, 12 * K, 12 * K, draughts)

    def shelter(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F7F1E1"), d.rectangle((0, 0, w - 1, h - 1), outline="#7A4B2A", width=12)
        middle(d, (0, h * 0.06, w, h * 0.42), "QUATTRO CUCCE", BOLD, int(h * 0.27), "#7A4B2A"), middle(d, (0, h * 0.4, w, h * 0.62), "rifugio del cane", NARROW, int(h * 0.18), INK)
        middle(d, (0, h * 0.62, w, h * 0.92), "suonare. abbaiano loro.", HAND, int(h * 0.2), BLUE)
    lettering(s, 0, 64 * K, 28 * K, 14 * K, shelter)

    def names(d, w, h):
        """On the box of the cats: who lives there."""
        d.rectangle((0, 0, w, h), fill="#C9A87A"), middle(d, (0, h * 0.02, w, h * 0.42), "NON SPOSTARE", BOLD, int(h * 0.26), INK), middle(d, (0, h * 0.4, w, h * 0.95), "(ci abitano)", HAND, int(h * 0.34), RED)
    lettering(s, 109 * K, 27 * K, 12 * K, 6 * K, names)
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


# ---------------------------------------------------------------- the windows

def windows():
    p = Piece("display_sportello", M, ao=False)
    for k, x in enumerate((3.4, 11.4)):  # two feet on the frame of the window
        slab(p, "piede_%d" % k, (x, 0, 7), (x + 1.2, 1.6, 9), AT["ALU"], ALL)
    slab(p, "cassa", (1.6, 1.6, 6), (14.4, 9.4, 10), AT["DARK"], ALL), p.box("vetro", (2.2, 2.2, 5.8), (13.8, 8.8, 6), AT["RUBBER"], "north east west up down")
    p.box("spia", (12.8, 9.4, 7.4), (13.4, 9.7, 8), AT["GREEN"], "north south east west up")
    p.write()

    p = Piece("cartello_torno_subito", M, W, ao=False)
    p.box("spago_a", (4.6, 9.4, 15.6), (4.9, 13.4, 15.7), AT["STRAW"], "north", turn=("z", 22.5, (4.7, 9.4, 15.6))), p.box("spago_b", (11.1, 9.4, 15.6), (11.4, 13.4, 15.7), AT["STRAW"], "north", turn=("z", -22.5, (11.3, 9.4, 15.6)))
    p.box("ventosa", (7.3, 13, 15.3), (8.7, 14.2, 16), AT["PANE"], ALL), written(p, "foglio", 1.4, 14.6, 1.2, 9.6, 15.5, (0, 0, 14, 9), 0.3, AT["CARD"])
    p.write()


def booth():
    """The booth of the photographs: two blocks wide, two high; the curtain on the right, never quite shut."""
    p = Piece("cabina_fototessere", M, W, ao=False)
    slab(p, "pedana", (0.6, 0, 1), (31.4, 1, 15.6), AT["DARK"], ALL), slab(p, "schiena", (0.6, 1, 14.8), (31.4, 29.4, 15.6), AT["STEEL"], ALL)
    slab(p, "macchina", (0.6, 1, 1), (13.4, 29.4, 14.8), AT["STEEL"], ALL), slab(p, "fianco", (30.4, 1, 1), (31.4, 29.4, 14.8), AT["STEEL"], ALL), slab(p, "tetto", (0.2, 29.4, 0.6), (31.8, 30.4, 16), AT["DARK"], ALL)
    slab(p, "fascia", (0.6, 25.2, 0.7), (31.4, 29.4, 1), AT["YELLOW"], "north"), written(p, "insegna", 1.2, 30.8, 25.6, 29, 0.5, (15, 0, 45, 6), 0.2, AT["YELLOW"], other_faces="north up down east west")
    # on the machine: four faces, what one must not do, the slot
    p.box("cornice", (1.6, 12.2, 0.7), (7.4, 22.6, 1), AT["ALU"], "north east west up down"), written(p, "facce", 1.9, 7.1, 12.6, 16, 0.55, (46, 6.5, 56, 13), 0.15, AT["PAPER"], other_faces="north"), written(p, "facce_su", 1.9, 7.1, 16, 22.2, 0.55, (46, 0, 56, 6.5), 0.15, AT["PAPER"], other_faces="north")
    written(p, "regole", 7.9, 13, 16.4, 21.4, 0.8, (57, 0, 69, 9), 0.2, AT["BLUE"], other_faces="north east west up down")
    p.box("bocca", (8.4, 7.4, 0.6), (12.4, 9.6, 1), AT["RUBBER"], "north east west up down"), p.box("striscia", (9.4, 6.6, 0.5), (11, 8.8, 0.6), AT["WHITE"], "north"), p.box("monete", (9.8, 11.4, 0.7), (11, 13.4, 1), AT["ALU"], "north east west up down"), p.box("fessura", (10.2, 11.8, 0.65), (10.6, 13, 0.7), AT["DARK"], "north")
    # inside: the stool, the glass of the lens, the white wall
    slab(p, "fondo", (13.4, 1, 14.5), (30.4, 25.2, 14.8), AT["WHITE"], "north")
    p.box("obiettivo", (13.4, 15, 6), (13.7, 19.6, 10.6), AT["RUBBER"], "east"), p.box("lampo", (13.4, 20.4, 5), (13.7, 22.4, 11.6), AT["LAMP"], "east")
    p.box("gambo", (22.8, 1, 7.4), (24, 7.6, 8.6), AT["ALU"], SIDES), p.box("sgabello", (20.4, 7.6, 5), (26.4, 8.8, 11), AT["DARK"], ALL), p.box("vite", (22.4, 6.4, 7), (24.4, 7.6, 9), AT["STEEL"], SIDES)
    # the rail and the curtain, in folds
    slab(p, "asta", (13.4, 24.6, 1.6), (30.4, 25.1, 2.1), AT["ALU"], "north south up down")
    for k in range(8):
        x = 21.4 + 1.12 * k
        z = 1.5 + 0.5 * (k % 2)
        for a, b in zip(cut(x, x + 1.16), cut(x, x + 1.16)[1:]):
            for c, e in ((6.4, 16), (16, 24.6)):
                p.box("tenda_%d_%d_%d" % (k, int(a * 10), int(c)), (a, c, z), (b, e, z + 0.4), AT["ORANGE" if k % 2 else "TOMATO"], "north south east west down")
    p.write()


def mats():
    """The mat of the judo: three metres by three of yellow squares in a red border, each a block."""
    p = Piece("tatami", M, ao=False)
    for i in range(3):
        for j in range(3):  # the rows behind go towards the north
            edge = i != 1 or j != 1
            p.box("quadro_%d%d" % (i, j), (i * 16, 0, -16 * j), (i * 16 + 16, 1.6 if edge else 1.7, 16 - 16 * j), AT["RED" if edge else "YELLOW"], ALL)
            if i < 2:  # the seams, darker
                p.box("giunta_x%d%d" % (i, j), (i * 16 + 15.8, 1.6, -16 * j), (i * 16 + 16, 1.78, 16 - 16 * j), AT["DARK"], "up")
            if j < 2:
                p.box("giunta_z%d%d" % (i, j), (i * 16, 1.6, -16 * j), (i * 16 + 16, 1.78, 0.2 - 16 * j), AT["DARK"], "up")
    p.write()


# ---------------------------------------------------------------- the pump, the street, the beach

def ring(p, name, cx, cy, z, r, thick, wide, paint):
    """A wheel seen from the front, upright from east to west: eight sides."""
    t = r * 0.4142
    for k, turn in enumerate((None, ("z", 45, (cx, cy, z)))):
        low = 0.02 * k
        for a, b in (((cx - t, cy + r - thick), (cx + t, cy + r)), ((cx - t, cy - r), (cx + t, cy - r + thick)), ((cx - r, cy - t), (cx - r + thick, cy + t)), ((cx + r - thick, cy - t), (cx + r, cy + t))):
            p.box("%s_%d_%d_%d" % (name, k, int(a[0] * 10), int(a[1] * 10)), (a[0], a[1], z + low), (b[0], b[1], z + wide - low), paint, ALL, turn=turn)


def street():
    p = Piece("totem_prezzi", M, W, ao=False)  # what it costs today: the game writes the two figures
    p.box("zoccolo", (2, 0, 4.6), (14, 2.4, 11.4), AT["CONCRETE"], ALL), slab(p, "palo", (6.6, 2.4, 7), (9.4, 21, 9), AT["STEEL"], SIDES)
    slab(p, "cassa", (1, 21, 6.2), (15, 46.4, 9.8), AT["BLUE"], ALL)
    for side, z in (("north", 6.05), ("south", 9.8)):
        p.box("nero_" + side, (2, 22, z), (14, 32, z + 0.15), AT["RUBBER"], side), p.box("nero_su_" + side, (2, 32, z), (14, 37, z + 0.15), AT["RUBBER"], side)
    written(p, "testa", 1, 15, 38.6, 45.6, 6.0, (105, 0, 119, 7), 0.2, AT["BLUE"], other_faces="north"), p.box("testa_dietro", (1, 38.6, 9.8), (15, 45.6, 10), AT["BLUE"], "south", {"south": R(W, 105 * K, 0, 119 * K, 7 * K)})
    p.write()

    # the dinghy of the sailing school on its trolley, the sail up to dry (phase 32 [AD-40])
    p = Piece("deriva_scuola", M, ao=False)
    for k, z in enumerate((1.6, 14.4)):
        ring(p, "ruota_%d" % k, 20, 3, z, 2.8, 1.0, 0.9, AT["RUBBER"])
    p.box("asse", (19.4, 2.6, 2), (20.6, 3.4, 14), AT["ALU"], ALL), p.box("timone_carrello", (20, 2.6, 7.4), (46, 3.4, 8.6), AT["ALU"], ALL), p.box("culla_a", (12, 3.4, 4), (13.4, 4.6, 12), AT["CUSHION"], ALL), p.box("culla_b", (30, 3.4, 4), (31.4, 4.6, 12), AT["CUSHION"], ALL)
    for k, (x0, x1, y, zz) in enumerate(((7, 38, 4.4, 4.4), (5, 41, 6, 2.8), (4, 43.4, 7.8, 1.8))):  # the hull, wider as it goes up
        p.box("scafo_%d" % k, (x0, y, zz), (x1, y + 1.9, 16 - zz), AT["WHITE"] if k else AT["TENT"], ALL, {"up": AT["CREAM"]} if k == 2 else None)
    p.box("prua", (43.4, 7.2, 5), (46.4, 9.7, 11), AT["WHITE"], ALL)
    for k, z in enumerate((1.2, 13.8)):
        p.box("bordo_%d" % k, (4, 9.7, z), (43.4, 11.4, z + 1), AT["TENT"], ALL)
    p.box("specchio", (3.2, 7.8, 1.6), (4.4, 11.4, 14.4), AT["TENT"], ALL), p.box("bordo_prua", (43, 9.7, 4.4), (46.8, 11.4, 11.6), AT["TENT"], ALL), p.box("panca", (17, 10, 2.2), (20, 10.8, 13.8), AT["WOOD"], ALL)
    slab(p, "albero", (29.5, 9.7, 7.5), (30.5, 47.6, 8.5), AT["ALU"], ALL), p.box("boma", (9, 15.4, 7.6), (29.6, 16.3, 8.4), AT["ALU"], ALL)
    for k in range(7):  # the sail, narrower as it goes up; it goes over two cells
        y0, y1, x0 = 16.3 + 4.3 * k, 20.6 + 4.3 * k, 10 + 2.6 * k
        slab(p, "vela_%d" % k, (x0, y0, 7.9), (29.5, y1, 8.1), AT["RED"] if k == 5 else AT["CREAM"], ALL)
    p.box("pennello", (29.2, 47.4, 7.8), (32.4, 47.9, 8.2), AT["ORANGE"], ALL)
    p.box("timone", (1.4, 4.6, 7.6), (3.2, 13, 8.4), AT["WOOD"], ALL), p.box("barra", (3.2, 12, 7.7), (12, 12.7, 8.3), AT["WOOD"], ALL)
    p.write()

    # the grinder: his bicycle on its stand, the stone over the back wheel, the tin of water, the loudspeaker
    p = Piece("mola_arrotino", M, ao=False)
    for k, cx in enumerate((6, 26)):
        ring(p, "ruota_%d" % k, cx, 6, 7.6, 5.8, 0.8, 0.8, AT["RUBBER"])
        for a in (0, 45):
            p.box("raggi_%d_%d" % (k, a), (cx - 5, 5.9, 7.95), (cx + 5, 6.1, 8.05), AT["STEEL"], "north south up down", turn=("z", a, (cx, 6, 8)) if a else None)
            p.box("raggi_su_%d_%d" % (k, a), (cx - 0.1, 1, 7.94), (cx + 0.1, 11, 8.06), AT["STEEL"], "north south east west", turn=("z", a, (cx, 6, 8)) if a else None)
        p.box("mozzo_%d" % k, (cx - 0.7, 5.3, 7.2), (cx + 0.7, 6.7, 8.8), AT["ALU"], ALL)
    p.box("telaio_a", (6, 5.6, 7.7), (16, 6.4, 8.3), AT["GREEN_D"], ALL), p.box("telaio_b", (15, 5.6, 7.68), (16, 15.4, 8.32), AT["GREEN_D"], ALL, turn=("z", 22.5, (15.5, 6, 8)))
    p.box("telaio_c", (15.4, 9.6, 7.66), (25, 10.4, 8.34), AT["GREEN_D"], ALL, turn=("z", 22.5, (16, 10, 8))), p.box("forca", (25.6, 6, 7.4), (26.4, 17, 8.6), AT["ALU"], ALL, turn=("z", 22.5, (26, 6, 8)))
    p.box("sella", (10.4, 15.2, 6.6), (14.6, 16.2, 9.4), AT["BROWN"], ALL), p.box("manubrio", (21.4, 16.4, 3.6), (22.2, 17.2, 12.4), AT["ALU"], ALL), p.box("manopola_a", (21.3, 16.3, 2.4), (22.3, 17.3, 3.8), AT["RUBBER"], ALL), p.box("manopola_b", (21.3, 16.3, 12.2), (22.3, 17.3, 13.6), AT["RUBBER"], ALL)
    p.box("cavalletto_a", (3.2, 0, 4.4), (4, 7.2, 5.2), AT["STEEL"], ALL), p.box("cavalletto_b", (3.2, 0, 10.8), (4, 7.2, 11.6), AT["STEEL"], ALL), p.box("cavalletto_c", (3.2, 6.6, 5.2), (4, 7.2, 10.8), AT["STEEL"], ALL)
    p.box("piano", (1, 12.4, 4.4), (12, 13.2, 11.6), AT["WOOD"], ALL), p.box("gamba_a", (2, 7, 5), (2.8, 12.4, 5.8), AT["WOOD"], SIDES), p.box("gamba_b", (2, 7, 10.2), (2.8, 12.4, 11), AT["WOOD"], SIDES)
    ring(p, "mola", 5.4, 15.8, 6.9, 2.6, 1.5, 2.2, AT["CONCRETE"]), p.box("asse", (5, 15.4, 5.6), (5.8, 16.2, 10.4), AT["STEEL"], ALL), p.box("cinghia", (5.2, 6, 10.5), (5.6, 16, 10.7), AT["BROWN"], ALL)
    p.box("latta", (9, 13.2, 5.2), (11.4, 16, 7.6), AT["ALU"], "north south east west"), p.box("acqua", (9.2, 15, 5.4), (11.2, 15.1, 7.4), AT["SEA"] if "SEA" in AT else AT["PANE"], "up"), p.box("goccia", (9.8, 16, 6), (10.6, 17.6, 6.8), AT["COPPER"], ALL)
    p.box("coltello", (7.2, 13.2, 8.6), (11.6, 13.5, 9.4), AT["ALU"], ALL), p.box("manico", (9.6, 13.2, 8.5), (11.7, 13.7, 9.5), AT["DARK"], ALL)
    p.box("staffa", (21.6, 16.9, 7.3), (24.4, 18.1, 8.7), AT["STEEL"], ALL)  # what holds the loudspeaker on the handlebar
    p.box("altoparlante", (23.4, 18, 5.6), (27.4, 22, 10.4), AT["GREY"], ALL), p.box("imbuto", (27.4, 17.4, 5), (28.2, 22.6, 11), AT["ALU"], ALL), p.box("bocca", (28.0, 18.4, 6), (28.3, 21.6, 10), AT["RUBBER"], "east")
    p.write()

    # the court of chalk: three wide, seven long; the first square is the one nearest to who comes
    p = Piece("campana_gesso", W, ao=False)
    lines = {(1, 0), (1, 1), (1, 2), (0, 3), (2, 3), (1, 4), (0, 5), (2, 5), (1, 6)}
    for cx in range(3):
        for cy in range(7):
            if (cx, cy) in lines:
                u, v = (0 + 7 * (2 - cx)) * K, (14 + 7 * (6 - cy)) * K  # who comes looks south: the east is on their left
                x, z = 16 * (cx - 1), 16 * cy
                p.box("casella_%d%d" % (cx, cy), (x, 0.06, z), (x + 16, 0.07, z + 16), R(W, u, v, u + 7 * K, v + 7 * K), "up", spin="up", flip="up")
    p.write()

    p = Piece("buca_sabbia", M, ao=False)  # the hole in the sand with its light: small ones walk towards the brightest thing there is
    for k, (a, b) in enumerate((((2, 0, 2), (14, 1.6, 4)), ((2, 0, 12), (14, 1.6, 14)), ((2, 0, 4), (4, 1.4, 12)), ((12, 0, 4), (14, 1.4, 12)))):
        p.box("bordo_%d" % k, a, b, AT["SAND"], ALL)
    p.box("fondo", (4, 0.05, 4), (12, 0.1, 12), AT["EARTH"], "up"), p.box("mucchio", (10, 0, 0.6), (15, 2.4, 3.6), AT["SAND"], ALL), p.box("paletta", (5, 1.6, 13), (5.8, 7, 13.6), AT["RED"], ALL, turn=("x", 22.5, (5.4, 1.6, 13.3))), p.box("lama", (4.2, 0.4, 13.2), (6.6, 2.4, 13.6), AT["RED"], ALL)
    p.write()

    p = Piece("recinto_nido", M, W, ao=False)  # four canes, two turns of tape, a small sign: under it a hundred eggs
    for k, (x, z) in enumerate(((1, 1), (30, 1), (1, 14), (30, 14))):
        p.box("canna_%d" % k, (x, 0, z), (x + 1, 11, z + 1), AT["WOOD"], ALL), p.box("cima_%d" % k, (x - 0.1, 10, z - 0.1), (x + 1.1, 11.2, z + 1.1), AT["ORANGE"], ALL)
    for k, y in enumerate((5, 8.6)):
        for z in (1.4, 14.4):
            slab(p, "nastro_%d_%d" % (k, int(z)), (2, y, z), (30, y + 0.9, z + 0.1), AT["RED" if k else "WHITE"], "north south")
        for x in (1.4, 30.4):
            p.box("nastro_lato_%d_%d" % (k, int(x)), (x, y, 2), (x + 0.1, y + 0.9, 14), AT["RED" if k else "WHITE"], "east west")
    p.box("sabbia", (8, 0, 4), (16, 0.7, 12), AT["SAND"], ALL), p.box("sabbia_b", (16, 0, 4.6), (23, 0.6, 11.4), AT["SAND"], ALL), p.box("sabbia_su", (11, 0.7, 6), (16, 1.1, 10), AT["SAND"], ALL), p.box("sabbia_su_b", (16, 0.6, 6.4), (20, 1, 9.8), AT["SAND"], ALL)
    p.box("palo", (15.4, 0, 2.2), (16.6, 13, 2.8), AT["WOOD"], ALL), written(p, "cartello", 10, 22, 7.4, 21.4, 1.9, (22, 14, 34, 28), 0.3, AT["WOOD"])
    p.write()

    p = Piece("tartarughine", M, ao=False)  # nine of them, each as long as a finger, all towards the water
    for k, (x, z, y) in enumerate(((3, 12, 0), (7.4, 13.4, 0), (11.6, 11.4, 0), (5, 8, 0), (9.6, 8.8, 0), (13, 7, 0), (2.4, 4.4, 0), (8, 3.6, 0), (12, 2.4, 0))):
        turn = ("y", (-22.5, 0, 22.5)[k % 3], (x + 0.7, 0, z + 0.9))
        p.box("guscio_%d" % k, (x, 0.15, z), (x + 1.4, 0.85, z + 1.8), AT["BROWN"], ALL, turn=turn), p.box("testa_%d" % k, (x + 0.4, 0.2, z - 0.6), (x + 1, 0.65, z), AT["DARK"], ALL, turn=turn)
        p.box("pinne_%d" % k, (x - 0.7, 0.05, z + 0.2), (x + 2.1, 0.2, z + 0.7), AT["DARK"], ALL, turn=turn), p.box("orme_%d" % k, (x + 0.2, 0.02, z + 1.8), (x + 1.2, 0.03, z + 5), AT["EARTH"], "up", turn=turn)
    p.write()

    p = Piece("rete_tonnara", M, ao=False)  # the net on the quay as it comes out of the store: folds over folds, its corks, its ropes
    folds = ((2.5, 0, 3, 13, 3.4, 10, "OLIVE_D", 0), (15.5, 0, 3.6, 13.5, 3, 9.6, "HOSE", 0), (7, 0.4, 1.6, 11, 2.6, 6, "HOSE", 22.5), (17, 0.4, 8.6, 11, 2.4, 6, "OLIVE", -22.5), (4.5, 3, 4.4, 10, 2.8, 8, "OLIVE", 22.5), (13, 2.8, 4.6, 11.4, 2.8, 7.4, "OLIVE_D", -22.5),
             (7.6, 5.4, 5.2, 8.6, 2.4, 6.4, "HOSE", -22.5), (14.4, 5.2, 5.4, 7.6, 2.2, 6, "OLIVE", 22.5), (10.4, 7.4, 5.8, 7.4, 1.8, 5, "OLIVE_D", 0), (0.8, 0, 6.6, 6, 1.6, 6.4, "OLIVE", 45), (25.4, 0, 5.4, 5.4, 1.4, 6, "OLIVE_D", 45))
    for k, (x, y, z, dx, dy, dz, paint, turn) in enumerate(folds):
        p.box("piega_%d" % k, (x, y, z), (x + dx, y + dy, z + dz), AT[paint], ALL, turn=("y", turn, (x + dx / 2, y, z + dz / 2)) if turn else None)
    for k, (x, y, z, turn) in enumerate(((1.4, 1.5, 7.4, 22.5), (4.4, 5.6, 5.4, 0), (7.4, 7.7, 6.6, -22.5), (10.8, 9.1, 7.2, 0), (14.2, 9.1, 8.2, 22.5), (17.6, 7.3, 6.6, 0), (20.6, 5.5, 7.4, -22.5), (23.8, 2.9, 5.6, 0), (27, 1.3, 7.6, 22.5), (12.4, 3.3, 1.8, 0), (18.6, 2.7, 13.2, 22.5))):
        p.box("sughero_%d" % k, (x, y, z), (x + 2.2, y + 1.3, z + 1.8), AT["CARD"], ALL, turn=("y", turn, (x + 1.1, y, z + 0.9)) if turn else None)
    slab(p, "cavo", (1, 0, 0.8), (31, 0.7, 1.5), AT["STRAW"], ALL), p.box("cavo_giro", (0.6, 0, 1.4), (1.3, 0.7, 13), AT["STRAW"], ALL), p.box("cavo_su", (9, 9.2, 5), (9.6, 9.7, 11.4), AT["STRAW"], ALL, turn=("y", 22.5, (9.3, 9.2, 8)))
    for k, (r1, y) in enumerate(((3.4, 0), (2.6, 0.7), (1.8, 1.4))):  # the head of the rope, coiled
        p.box("matassa_%d" % k, (27.6 - r1, y, 13.4 - r1 * 0.7), (27.6 + r1, y + 0.7, 13.4 + r1 * 0.7), AT["STRAW"], ALL)
    p.write()

    p = Piece("schermo_aperto", M, W, ao=False)  # five metres of sheet between two poles, and the first picture of the evening
    for k, x in enumerate((0, 46.6)):
        slab(p, "palo_%d" % k, (x, 0, 9), (x + 1.4, 47, 10.4), AT["WOOD"], ALL), p.box("piede_%d" % k, (x - 0.0, 0, 4), (x + 1.4, 1.2, 15), AT["WOOD"], ALL)
    slab(p, "traversa", (1.4, 45, 9.2), (46.6, 46.2, 10.2), AT["WOOD"], ALL)
    written(p, "telo", 2, 46, 14, 39, 9, (64, 14, 108, 39), 0.1, AT["WHITE"], other_faces="north south"), slab(p, "orlo_su", (2, 39, 9), (46, 45, 9.1), AT["WHITE"], "north south"), slab(p, "orlo_giu", (2, 11, 9), (46, 14, 9.1), AT["WHITE"], "north south")
    for k, x in enumerate((3, 12, 21, 30, 39, 44.4)):
        p.box("laccio_%d" % k, (x, 44, 8.9), (x + 0.6, 46.6, 9.2), AT["STRAW"], "north")
    p.write()

    p = Piece("cartello_eterno", M, W, ao=False)
    for k, x in enumerate((3, 28)):
        slab(p, "gamba_%d" % k, (x, 0, 8), (x + 1.4, 27, 9.4), AT["WOOD"], ALL)
    written(p, "tavola", 1.6, 30.4, 6.6, 27.2, 7.4, (35, 14, 63, 34), 0.6, AT["WOOD"])
    p.box("erba_a", (0.6, 0, 6), (3, 5, 6.1), AT["GREEN_D"], "north south"), p.box("erba_b", (27, 0, 10.4), (30.6, 7, 10.5), AT["GREEN_D"], "north south"), p.box("nido", (13, 27.2, 7), (17.6, 29, 8.6), AT["STRAW"], ALL)  # and a swallow has thought it was for ever
    p.write()

    p = Piece("tavolo_dama", M, W, ao=False)
    slab(p, "piano", (1.4, 10.6, 1.4), (14.6, 11.6, 14.6), AT["WOOD"], ALL), p.box("scacchiera", (2.2, 11.6, 2.2), (13.8, 11.9, 13.8), AT["BROWN"], ALL, {"up": R(W, 109 * K, 14 * K, 121 * K, 26 * K)})
    p.box("colonna", (7, 1.2, 7), (9, 10.6, 9), AT["DARK"], SIDES), p.box("base", (4, 0, 4), (12, 1.2, 12), AT["DARK"], ALL)
    u = 11.6 * 0.9 / 8
    for k in range(9):  # a game left half way
        cx, cy = ((0, 0), (4, 0), (1, 1), (5, 1), (4, 2), (3, 5), (0, 6), (4, 6), (7, 7))[k]  # on the dark squares, as it should be
        x, z = 2.2 + 0.58 + (cx + 0.5) * u, 2.2 + 0.58 + (cy + 0.5) * u
        p.box("pedina_%d" % k, (x - 0.48, 11.9, z - 0.48), (x + 0.48, 12.25, z + 0.48), AT["CREAM" if k > 4 else "DARK"], ALL)
    p.write()


# ---------------------------------------------------------------- the animals of nobody

def cats():
    p = Piece("ciotole_gatti", M, ao=False)
    for k, (x, z, colour, what) in enumerate(((2, 5, "BLUE", "PANE"), (7, 3.6, "RED", "BROWN"), (11.4, 7, "GREEN", "BROWN"))):
        p.box("ciotola_%d" % k, (x, 0, z), (x + 3.6, 1.3, z + 3.6), AT[colour], "north south east west"), p.box("dentro_%d" % k, (x + 0.3, 0.9, z + 0.3), (x + 3.3, 0.95, z + 3.3), AT[what], "up")
        for a, b in (((x, 1.3, z), (x + 3.6, 1.3, z + 0.3)), ((x, 1.3, z + 3.3), (x + 3.6, 1.3, z + 3.6)), ((x, 1.3, z + 0.3), (x + 0.3, 1.3, z + 3.3)), ((x + 3.3, 1.3, z + 0.3), (x + 3.6, 1.3, z + 3.3))):
            p.box("orlo_%d_%d_%d" % (k, int(a[0] * 10), int(a[2] * 10)), a, b, AT[colour], "up")
    p.box("giornale", (1, 0.02, 2), (15, 0.05, 12), AT["PAPER"], "up")
    p.write()

    # a box of the shelter: a fence with its gate, a kennel at the back, a bowl; two of them side by side share a post
    p = Piece("box_canile", M, W, ao=False)
    slab(p, "piano", (0, 0, 0), (32, 1, 32), AT["CONCRETE"], "up north south east west")
    for k, (x, z) in enumerate(((0, 0), (31, 0), (0, 31), (31, 31))):
        slab(p, "palo_%d" % k, (x, 1, z), (x + 1, 28, z + 1), AT["STEEL"], SIDES + " up")
    for z in (0.4, 31.4):
        for y in (2, 14, 27):
            slab(p, "corrente_%d_%d" % (int(z), y), (1, y, z), (31, y + 0.6, z + 0.3), AT["STEEL"], "north south up down")
        for k in range(10):
            slab(p, "filo_%d_%d" % (int(z), k), (3.4 + 2.8 * k, 2, z + 0.05), (3.7 + 2.8 * k, 27, z + 0.25), AT["ALU"], "north south east west")
    for x in (0.4, 31.4):
        for y in (2, 14, 27):
            slab(p, "corrente_l_%d_%d" % (int(x), y), (x, y, 1), (x + 0.3, y + 0.6, 31), AT["STEEL"], "east west up down")
        for k in range(10):
            slab(p, "filo_l_%d_%d" % (int(x), k), (x + 0.05, 2, 3.4 + 2.8 * k), (x + 0.25, 27, 3.7 + 2.8 * k), AT["ALU"], "north south east west")
    slab(p, "cuccia", (17, 1, 18), (30, 11, 30), AT["WOOD"], "south east west"), p.box("cuccia_a", (17, 1, 18), (20, 11, 18.4), AT["WOOD"], "north"), p.box("cuccia_b", (27, 1, 18), (30, 11, 18.4), AT["WOOD"], "north"), p.box("cuccia_su", (20, 9, 18), (27, 11, 18.4), AT["WOOD"], "north")
    p.box("cuccia_buio", (17.4, 1, 29.4), (29.6, 10.8, 29.5), AT["DARK"], "north"), p.box("tetto_a", (16, 11, 17), (24, 12, 31), AT["RED"], ALL, turn=("z", 22.5, (24, 11, 24))), p.box("tetto_b", (23, 11, 17), (31, 12, 31), AT["RED"], ALL, turn=("z", -22.5, (23, 11, 24)))
    p.box("ciotola", (4, 1, 4), (8, 2.4, 8), AT["BLUE"], "north south east west"), p.box("acqua", (4.3, 2, 4.3), (7.7, 2.05, 7.7), AT["PANE"], "up"), p.box("copertina", (4, 1.02, 20), (13, 1.4, 29), AT["BLANKET"], "up north south east west"), p.box("palla", (11, 1, 7), (12.6, 2.6, 8.6), AT["GREEN"], ALL)
    p.write()

    p = Piece("cartello_rifugio", M, W, ao=False)
    for k, x in enumerate((3, 28)):
        slab(p, "gamba_%d" % k, (x, 0, 8), (x + 1.2, 28, 9.2), AT["WOOD"], ALL)
    written(p, "tavola", 1.6, 30.4, 13, 27, 7.4, (0, 64, 28, 78), 0.6, AT["WOOD"])
    p.write()

    p = Piece("cuccia_gatti", M, W, ao=False)  # a box turned over, a round door, a blanket; and a word for who sweeps
    p.box("scatola", (1.6, 0.6, 3), (14.4, 10, 14), AT["CARD"], "south east west up"), p.box("fronte_a", (1.6, 0.6, 3), (4.8, 10, 3.2), AT["CARD"], "north"), p.box("fronte_b", (10.6, 0.6, 3), (14.4, 10, 3.2), AT["CARD"], "north"), p.box("fronte_su", (4.8, 7.2, 3), (10.6, 10, 3.2), AT["CARD"], "north")
    p.box("buio", (1.8, 0.6, 13.6), (14.2, 9.8, 13.7), AT["DARK"], "north"), p.box("buio_a", (1.7, 0.6, 3.2), (1.8, 9.8, 13.8), AT["DARK"], "east"), p.box("buio_b", (14.2, 0.6, 3.2), (14.3, 9.8, 13.8), AT["DARK"], "west"), p.box("coperta", (2, 0.6, 3.6), (14, 1.8, 13.4), AT["BLANKET"], "up north")
    p.box("telo", (1.2, 10, 2.4), (14.8, 10.4, 14.4), AT["BAG"], ALL), p.box("telo_giu", (1.2, 8.6, 2.4), (14.8, 10, 2.5), AT["BAG"], "north south"), p.box("sasso_a", (3, 10.4, 5), (5.4, 11.8, 7.2), AT["CONCRETE"], ALL), p.box("sasso_b", (10.4, 10.4, 9), (12.4, 11.6, 11), AT["CONCRETE"], ALL)
    written(p, "scritta", 5, 11, 4.2, 7.2, 2.9, (109, 27, 121, 33), 0.1, AT["CARD"], other_faces="north") if False else p.box("scritta", (5, 7.3, 2.9), (10.4, 8.5, 3), AT["CARD"], "north", {"north": R(W, 109 * K, 27 * K, 121 * K, 33 * K)}), p.box("pancale", (0.6, 0, 2.6), (15.4, 0.6, 14.4), AT["WOOD"], ALL)
    p.write()


# ---------------------------------------------------------------- the weather, the light

def outdoors():
    p = Piece("avviso_portone", M, W, ao=False)
    written(p, "foglio", 4, 12, 3, 13.8, 15.8, (70, 0, 79, 12), 0.15, AT["PAPER"])
    for k, (x, y) in enumerate(((3.4, 12.9), (11, 12.9), (3.4, 2.7), (11, 2.7))):  # the tape at the corners
        p.box("nastro_%d" % k, (x, y, 15.7), (x + 1.7, y + 1, 15.8), AT["STRAW"], "north")
    p.write()

    p = Piece("cartello_villa_chiusa", M, W, ao=False)
    for k, (x, turn) in enumerate(((2, 0), (29, 0))):
        slab(p, "gamba_%d" % k, (x, 0, 7.4), (x + 1, 22, 8.6), AT["WOOD"], ALL), p.box("piede_%d" % k, (x - 0.2, 0, 3), (x + 1.2, 1, 13), AT["WOOD"], ALL)
    written(p, "tavola", 1.4, 30.6, 9.4, 23.4, 7, (80, 0, 104, 12), 0.6, AT["WOOD"], True)
    slab(p, "nastro_a", (3, 4.6, 7.6), (29, 5.6, 7.8), AT["RED"], "north south up down")
    for k in range(5):
        a = 3 + 5.2 * k
        slab(p, "nastro_b%d" % k, (a, 4.6, 7.5), (a + 2.6, 5.6, 7.6), AT["WHITE"], "north")
    p.write()

    p = Piece("candele_soglia", M, ao=False)
    p.box("sgabello", (3.4, 5.6, 3.4), (12.6, 6.4, 12.6), AT["WOOD"], ALL)
    for k, (x, z) in enumerate(((4, 4), (11, 4), (4, 11), (11, 11))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1, 5.6, z + 1), AT["WOOD"], SIDES)
    p.box("piattino", (4.6, 6.4, 5.2), (11.4, 6.8, 11), AT["WHITE"], ALL)
    for k, (x, z, h) in enumerate(((5.6, 6.4, 3.6), (8.6, 8, 2.4))):  # two glasses, two flames
        p.box("bicchiere_%d" % k, (x, 6.8, z), (x + 2.2, 6.8 + h + 1, z + 2.2), AT["PANE"], "north south east west"), p.box("cera_%d" % k, (x + 0.4, 6.8, z + 0.4), (x + 1.8, 6.8 + h - 0.6, z + 1.8), AT["CREAM"], ALL)
        p.box("fiamma_%d" % k, (x + 0.8, 6.8 + h - 0.6, z + 0.8), (x + 1.4, 6.8 + h + 0.8, z + 1.4), AT["LAMP"], ALL), p.box("punta_%d" % k, (x + 0.95, 6.8 + h + 0.8, z + 0.95), (x + 1.25, 6.8 + h + 1.5, z + 1.25), AT["ORANGE"], ALL)
    p.box("fiammiferi", (9.6, 6.8, 5.6), (11, 7.3, 6.6), AT["RED"], ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "quotidiano")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    words()
    windows()
    booth()
    mats()
    outdoors()
    street()
    cats()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
