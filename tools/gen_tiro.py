#!/usr/bin/env python3
"""
What stands in the section where one shoots at paper and in the offices that give the licences (phase 29 [AR-8...AR-16]): the board of the animals of the country, which may be hunted and which nobody touches; the sign on the road with
the hours; the name over the door; the cabinet of the cups; the ear muffs on their hooks; the panel between a bench and the next; the sign over the window of the licences. Every name is invented; the animals are the plates of
tools/gen_tavole_fauna.py.

    python -X utf8 tools/gen_tiro.py        the drafts in art/blockbench/bozze, then: python -X utf8 tools/blockbench_mcp.py porta tiro
"""
import json
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_campo import AT, M, SIDES, cut, middle, slab, top
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW
from gen_rifatti import tondo
from gen_tavole_fauna import DATA, dipingi
from gen_vendere import lettering

K, W = 8, "tiro_scritte"
draft.SIZES.update({W: (128 * K, 64 * K)})
PAPER, INK, GREEN, RED, BLUE, OCHRE = "#F6F1E3", "#23262A", "#4E7A3E", "#B23A30", "#34588A", "#C9A24A"
NOMI = {"colombaccio": "COLOMBACCIO", "quaglia": "QUAGLIA", "merlo": "MERLO", "tordo": "TORDO", "beccaccia": "BECCACCIA", "gazza": "GAZZA", "coniglio": "CONIGLIO", "volpe": "VOLPE", "cinghiale": "CINGHIALE", "lepre_italica": "LEPRE ITALICA", "coturnice": "COTURNICE",
        "gheppio": "GHEPPIO", "poiana": "POIANA", "pellegrino": "PELLEGRINO", "barbagianni": "BARBAGIANNI", "upupa": "UPUPA", "cardellino": "CARDELLINO", "pettirosso": "PETTIROSSO", "fenicottero": "FENICOTTERO", "cavaliere": "CAVALIERE", "airone": "AIRONE",
        "riccio": "RICCIO", "istrice": "ISTRICE"}


def cerchi(d, cx, cy, r, paper="#FFFFFF"):
    """The circles of the target: the mark of the section."""
    for k, c in enumerate((INK, paper, INK, paper, RED)):
        a = r * (1 - k / 5)
        d.ellipse((cx - a, cy - a, cx + a, cy + a), fill=c)


def words():
    s = Sheet(128 * K, 64 * K, 9740)
    species = json.load(open(os.path.join(DATA, "fauna.json"), encoding="utf-8"))["specie"]

    def animals(d, w, h):
        d.rectangle((0, 0, w, h), fill=PAPER), d.rectangle((0, 0, w, h * 0.095), fill="#2F4A36")
        middle(d, (0, 0, w, h * 0.095), "ANIMALI DELLA NOSTRA CAMPAGNA", BOLD, int(h * 0.062), "#FFFFFF")
        cols, rows, y0 = 6, 4, h * 0.105
        cw, ch = w / cols, (h - y0) / rows
        for n, one in enumerate([*species, None]):
            x, y = n % cols * cw, y0 + n // cols * ch
            if one is None:  # the last box says what the colours mean
                for k, (c, a, b) in enumerate(((GREEN, "SI CACCIA", "nei giorni aperti"), (OCHRE, "IN SQUADRA", "con chi la guida"), (RED, "NON SI TOCCA", "mai"))):
                    yy = y + ch * (0.06 + 0.30 * k)
                    d.rectangle((x + cw * 0.06, yy, x + cw * 0.22, yy + ch * 0.24), fill=c)
                    middle(d, (x + cw * 0.24, yy - ch * 0.02, x + cw * 0.98, yy + ch * 0.14), a, BOLD, int(ch * 0.115), INK), middle(d, (x + cw * 0.24, yy + ch * 0.11, x + cw * 0.98, yy + ch * 0.25), b, NARROW, int(ch * 0.10), INK)
                continue
            c = {"cacciabile": GREEN, "squadra": OCHRE}.get(one["stato"], RED)
            box = (x + cw * 0.03, y + ch * 0.03, x + cw * 0.97, y + ch * 0.97)
            d.rectangle(box, fill="#FCF9EF", outline=c, width=max(3, int(w * 0.0035)))
            d.rectangle((box[0], y + ch * 0.78, box[2], box[3]), fill=c)
            dipingi(d, (x + cw * 0.08, y + ch * 0.06, x + cw * 0.92, y + ch * 0.76), one["id"])
            middle(d, (box[0], y + ch * 0.775, box[2], y + ch * 0.965), NOMI[one["id"]], BOLD, int(ch * 0.135), "#FFFFFF")
        d.rectangle((0, 0, w - 1, h - 1), outline="#2F4A36", width=max(4, int(w * 0.004)))
    lettering(s, 0, 0, 46 * K, 30 * K, animals)

    def road(d, w, h):
        d.rectangle((0, 0, w, h), fill=PAPER), d.rectangle((0, 0, w, h * 0.36), fill=BLUE)
        cerchi(d, w * 0.13, h * 0.18, h * 0.135)
        middle(d, (w * 0.24, h * 0.02, w, h * 0.19), "SEZIONE DI TIRO", BOLD, int(h * 0.12), "#FFFFFF"), middle(d, (w * 0.24, h * 0.17, w, h * 0.35), "PASSO GINESTRA", BOLD, int(h * 0.12), "#F2D88A")
        for k, (a, b) in enumerate((("martedì e giovedì", "18 - 21"), ("sabato", "9 - 13"), ("esami di caccia", ""), ("mercoledì e venerdì", "9 - 12.30"))):
            y = h * (0.39 + 0.145 * k)
            if k == 2:
                d.rectangle((w * 0.04, y + h * 0.01, w * 0.96, y + h * 0.13), fill=GREEN), middle(d, (0, y, w, y + h * 0.14), "ESAMI DI CACCIA", BOLD, int(h * 0.095), "#FFFFFF")
            else:
                middle(d, (w * 0.03, y, w * 0.62, y + h * 0.14), a, NARROW, int(h * 0.10), INK), middle(d, (w * 0.62, y, w * 0.98, y + h * 0.14), b, BOLD, int(h * 0.095), INK)
        d.rectangle((0, 0, w - 1, h - 1), outline=BLUE, width=max(4, int(w * 0.012)))
    lettering(s, 48 * K, 0, 28 * K, 24 * K, road)

    def front(d, w, h):
        d.rectangle((0, 0, w, h), fill="#EFEBDF"), d.rectangle((0, h * 0.90, w, h), fill=BLUE)
        for cx in (0.06, 0.94):
            cerchi(d, w * cx, h * 0.45, h * 0.36)
        middle(d, (w * 0.12, h * 0.02, w * 0.88, h * 0.60), "SEZIONE DI TIRO", BOLD, int(h * 0.56), BLUE), middle(d, (w * 0.12, h * 0.54, w * 0.88, h * 0.90), "PASSO GINESTRA", BOLD, int(h * 0.30), INK)
    lettering(s, 0, 32 * K, 78 * K, 12 * K, front)

    def licences(d, w, h):
        d.rectangle((0, 0, w, h), fill="#1F4E7A"), d.rectangle((0, 0, w - 1, h - 1), outline="#DCE6EE", width=max(4, int(h * 0.035)))
        middle(d, (0, h * 0.04, w, h * 0.60), "UFFICIO LICENZE", BOLD, int(h * 0.42), "#FFFFFF"), middle(d, (0, h * 0.56, w, h * 0.94), "9 - 12.30   martedì e giovedì anche 15 - 17", NARROW, int(h * 0.25), "#DCE6EE")
    lettering(s, 78 * K, 0, 30 * K, 9 * K, licences)

    def esteem(d, w, h):
        d.rectangle((0, 0, w, h), fill="#D8B45A"), middle(d, (0, 0, w, h), "SOLO STIMA, NIENTE PREMI", BOLD, int(h * 0.62), "#3A2A14")
    lettering(s, 78 * K, 10 * K, 26 * K, 3 * K, esteem)

    def group(d, w, h):
        """The photograph of the members, a Sunday long ago."""
        d.rectangle((0, 0, w, h), fill="#CDBE9E"), d.rectangle((0, h * 0.62, w, h), fill="#A79672"), d.rectangle((w * 0.08, h * 0.12, w * 0.92, h * 0.40), fill="#B9A987")
        for k in range(7):
            x, up = w * (0.14 + 0.12 * k), h * (0.06 if k % 2 else 0)
            d.ellipse((x - h * 0.075, h * 0.30 - up, x + h * 0.075, h * 0.45 - up), fill="#7A6A50"), d.polygon([(x - h * 0.12, h * 0.95), (x - h * 0.10, h * 0.50 - up), (x + h * 0.10, h * 0.50 - up), (x + h * 0.12, h * 0.95)], fill=("#4A4234", "#5E5442", "#3C362C")[k % 3])
        d.rectangle((0, 0, w - 1, h - 1), outline="#3A2A14", width=max(3, int(h * 0.05)))
    lettering(s, 78 * K, 14 * K, 12 * K, 8 * K, group)
    s.save(W)


def scritto(p, name, x0, x1, y0, y1, z, area, thick, paint, both=False):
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
            p.box("%s_%d%d" % (name, i, j), (a, c, z), (b, e, z + thick), paint, ALL, other)


def boards():
    p = Piece("tabellone_sagome", M, W, ao=False)
    slab(p, "cornice", (0.4, 0.4, 15), (47.6, 31.6, 16), AT["WOOD"]), scritto(p, "tavole", 1, 47, 1, 31, 14.8, (0, 0, 46, 30), 0.2, AT["PAPER"])
    p.write()
    p = Piece("cartello_sezione", M, W, ao=False)
    for k, x in enumerate((2.4, 28)):
        slab(p, "palo_%d" % k, (x, 0, 7.4), (x + 1.6, 31.6, 9), AT["STEEL"], ALL), p.box("piede_%d" % k, (x - 0.7, 0, 6.6), (x + 2.3, 0.6, 9.8), AT["DARK"], ALL)
    scritto(p, "tabella", 1, 31, 7, 31, 6.8, (48, 0, 76, 24), 0.6, AT["STEEL"], True)
    p.write()
    p = Piece("insegna_sezione", M, W, ao=False)
    slab(p, "cassa", (0.6, 1.4, 14.6), (79.4, 14.6, 16), AT["WHITE"]), scritto(p, "nome", 1, 79, 2, 14, 14.4, (0, 32, 78, 44), 0.2, AT["WHITE"])
    for k, x in enumerate((12, 40, 66)):  # the lamps that light it
        p.box("braccio_%d" % k, (x, 14.6, 10.6), (x + 0.8, 15.4, 15.4), AT["DARK"], ALL), p.box("lampada_%d" % k, (x - 1.4, 14, 9.4), (x + 2.2, 15.6, 11), AT["DARK"], ALL, {"down": AT["LAMP"]})
    p.write()
    p = Piece("cartello_licenze", M, W, ao=False)
    for k, x in enumerate((5, 26)):
        p.box("catena_%d" % k, (x, 12, 7.8), (x + 0.5, 16, 8.3), AT["DARK"], SIDES)
    scritto(p, "tabella", 1, 31, 3, 12, 7.6, (78, 0, 108, 9), 0.8, AT["STEEL"], True)
    p.write()


FRONTE = "north east west up"  # what one sees of a thing on a shelf


def coppa(p, name, cx, y, cz, paint, size=1.0):
    """A cup on its foot of dark wood, with two handles."""
    p.box(name + "_base", (cx - 1.5 * size, y, cz - 1.5 * size), (cx + 1.5 * size, y + 0.9 * size, cz + 1.5 * size), AT["BROWN"], FRONTE)
    p.box(name + "_stelo", (cx - 0.4 * size, y + 0.9 * size, cz - 0.4 * size), (cx + 0.4 * size, y + 2.1 * size, cz + 0.4 * size), AT[paint], "north east west")
    p.box(name + "_fondo", (cx - 1.0 * size, y + 2.1 * size, cz - 1.0 * size), (cx + 1.0 * size, y + 2.9 * size, cz + 1.0 * size), AT[paint], FRONTE)
    p.box(name + "_vaso", (cx - 1.5 * size, y + 2.9 * size, cz - 1.5 * size), (cx + 1.5 * size, y + 5.2 * size, cz + 1.5 * size), AT[paint], FRONTE, {"up": AT["DARK"]})
    for k, d in enumerate((-1, 1)):
        a, b = cx + d * 1.5 * size, cx + d * 2.3 * size
        p.box("%s_manico_%d" % (name, k), (min(a, b), y + 3.2 * size, cz - 0.3 * size), (max(a, b), y + 4.8 * size, cz + 0.3 * size), AT[paint], FRONTE)


def cabinet():
    """The cabinet of the cups, two blocks wide and two high: a base with two doors, three glass shelves, the photograph of the members, a band that says that nothing is won."""
    p = Piece("bacheca_coppe", M, W, ao=False)
    slab(p, "base", (0.4, 0, 4.4), (31.6, 9, 15.8), AT["WOOD"]), slab(p, "piano", (0, 9, 4), (32, 9.8, 16), AT["BROWN"])
    for s, (a, b) in enumerate(((1.2, 15.6), (16.4, 30.8))):
        slab(p, "anta_%d" % s, (a, 1, 4), (b, 8.2, 4.4), AT["BROWN"], "north east west up down"), p.box("pomo_%d" % s, ((14, 17)[s], 4.4, 3.5), ((15, 18)[s], 5.4, 4), AT["YELLOW"], ALL)
    slab(p, "schiena", (0.4, 9.8, 15), (31.6, 30.8, 15.8), AT["CREAM"], ALL), slab(p, "cielo", (0, 30.8, 4), (32, 32, 16), AT["WOOD"])
    for k, x in enumerate((0.2, 30.8)):
        slab(p, "spalla_%d" % k, (x, 9.8, 4.2), (x + 1, 30.8, 15), AT["WOOD"], ALL)
    for k, y in enumerate((16.6, 23.8)):
        slab(p, "ripiano_%d" % k, (1.2, y, 6.4), (30.8, y + 0.5, 15), AT["PANE"], ALL)
    scritto(p, "fascia", 3, 29, 30.9, 31.9, 3.86, (78, 10, 104, 13), 0.14, AT["YELLOW"])
    gold, silver, bronze = "YELLOW", "ALU", "COPPER"
    for n, (x, y, c, size) in enumerate(((5, 9.8, gold, 1.15), (11.4, 9.8, silver, 0.95), (20.6, 9.8, bronze, 1.0), (27, 9.8, gold, 1.1), (4.6, 17.1, silver, 1.1), (27.4, 17.1, bronze, 1.0), (6, 24.3, gold, 0.95), (13, 24.3, bronze, 0.9), (19, 24.3, silver, 0.95), (26, 24.3, gold, 1.05))):
        coppa(p, "coppa_%d" % n, x, y, 10.4, c, size)
    slab(p, "cornicetta", (10, 17.1, 12.4), (22, 23.4, 13), AT["BROWN"], ALL), scritto(p, "fotografia", 10.4, 21.6, 17.4, 23.1, 12.26, (78, 14, 90, 22), 0.14, AT["PAPER"])
    p.write()


def muffs():
    """Four pairs of ear muffs and a pair of glasses on their hooks: nobody goes to the benches without."""
    p = Piece("rastrelliera_cuffie", M, W, ao=False)
    slab(p, "asse", (0.6, 11.4, 15), (15.4, 13.8, 16), AT["WOOD"])
    for k, (x, c) in enumerate(((2.2, "ORANGE"), (6.0, "YELLOW"), (9.8, "ORANGE"), (13.4, "RED"))):
        p.box("gancio_%d" % k, (x - 0.3, 12.2, 12.8), (x + 0.3, 12.8, 15), AT["STEEL"], ALL), p.box("arco_%d" % k, (x - 1.5, 12.6, 13), (x + 1.5, 13.2, 13.8), AT["DARK"], ALL)
        for s, dx in enumerate((-1.6, 1.0)):
            p.box("stanga_%d%d" % (k, s), (x + dx + (0.1 if s == 0 else 0), 9.4, 13.1), (x + dx + (0.6 if s == 0 else 0.5), 12.6, 13.7), AT["DARK"], SIDES), p.box("guscio_%d%d" % (k, s), (x + dx - 0.2 * (s == 0), 6.2, 12.2), (x + dx + 0.8 + 0.2 * (s == 1), 9.4, 14.6), AT[c], ALL)
    slab(p, "mensola", (0.6, 1.6, 11.6), (15.4, 2.2, 16), AT["WOOD"], ALL)
    for k, x in enumerate((1.6, 9)):
        p.box("lente_%d" % k, (x, 2.2, 12.4), (x + 2.2, 3.7, 12.7), AT["PANE"], ALL), p.box("lente_b%d" % k, (x + 2.7, 2.2, 12.4), (x + 4.9, 3.7, 12.7), AT["PANE"], ALL), p.box("ponte_%d" % k, (x - 0.2, 3.7, 12.3), (x + 5.1, 4.1, 12.8), AT["DARK"], ALL)
        for s, dx in enumerate((-0.2, 4.7)):
            p.box("asta_%d%d" % (k, s), (x + dx, 3.6, 12.8), (x + dx + 0.4, 4.1, 15.6), AT["DARK"], ALL)
    p.write()


def divider():
    """The panel between a bench and the next: wood below, a pane at the height of the eyes, a rail."""
    p = Piece("divisorio_linea", M, W, ao=False)
    for k, x in enumerate((0, 14.8)):
        slab(p, "montante_%d" % k, (x, 0, 7.2), (x + 1.2, 31, 8.8), AT["STEEL"], ALL), p.box("piede_%d" % k, (x - 0.0, 0, 4.4), (x + 1.2, 0.8, 11.6), AT["DARK"], ALL)
    slab(p, "pannello", (1.2, 1.6, 7.5), (14.8, 16, 8.5), AT["GREEN_D"], ALL), slab(p, "traversa", (1.2, 16, 7.2), (14.8, 17, 8.8), AT["STEEL"], ALL), slab(p, "vetro", (1.2, 17, 7.8), (14.8, 29.8, 8.2), AT["PANE"], ALL), slab(p, "cima", (0, 29.8, 7.2), (16, 31, 8.8), AT["STEEL"], ALL)
    p.write()


def line():
    """A step of the yellow line on the floor: whoever is not told to never goes beyond it."""
    p = Piece("linea_gialla", M, ao=False)
    p.box("riga", (0, 0.1, 6), (16, 0.1, 10), AT["YELLOW"], "up")
    p.write()


def pieces():
    boards(), cabinet(), muffs(), divider(), line()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "tiro")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    words()
    pieces()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
