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
import random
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

K, W, W2 = 8, "tiro_scritte", "piattelli_scritte"
W3, W4, W5 = "casa_tiro_scritte", "campagna_scritte", "ricordi_scritte"
draft.SIZES.update({"canna": (16, 32), "fogliame_potato": 16, W: (128 * K, 64 * K), W2: (128 * K, 64 * K), W3: (32 * K, 32 * K), W4: (52 * K, 34 * K), W5: (48 * K, 34 * K)})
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


def words2():
    """What is written at the gunsmith's and in the field of the clays (phase 29 [AR-12, AR-14, AR-15])."""
    s = Sheet(128 * K, 64 * K, 9741)

    def club(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F4EFE2"), d.rectangle((0, h * 0.70, w, h), fill="#5E7F4A")
        d.line((w * 0.06, h * 0.62, w * 0.30, h * 0.22), fill="#C9C2AE", width=int(h * 0.02))
        for k, (a, b, r) in enumerate(((0.30, 0.22, 0.13), (0.20, 0.40, 0.07), (0.12, 0.54, 0.045))):  # the clay that goes away
            d.ellipse((w * a - h * r * 1.5, h * b - h * r * 0.62, w * a + h * r * 1.5, h * b + h * r * 0.62), fill="#E8762C" if k == 0 else "#F0B48A", outline="#8E3E12" if k == 0 else None, width=max(2, int(h * 0.012)))
        middle(d, (w * 0.40, h * 0.04, w * 0.99, h * 0.24), "CIRCOLO DEL PIATTELLO", BOLD, int(h * 0.125), INK), middle(d, (w * 0.40, h * 0.22, w * 0.99, h * 0.56), "VENTOBASSO", BOLD, int(h * 0.22), "#C4521C")
        middle(d, (w * 0.02, h * 0.70, w * 0.98, h * 0.86), "sabato 9-13 e 15-18   domenica 9-13", BOLD, int(h * 0.10), "#FFFFFF"), middle(d, (w * 0.02, h * 0.84, w * 0.98, h * 0.98), "si mangia sotto gli ulivi", NARROW, int(h * 0.10), "#EFF3DC")
        d.rectangle((0, 0, w - 1, h - 1), outline="#5E7F4A", width=max(4, int(h * 0.02)))
    lettering(s, 0, 0, 46 * K, 28 * K, club)

    def keep(d, w, h):
        d.rectangle((0, 0, w, h), fill="#FFFFFF"), d.rectangle((0, 0, w, h * 0.34), fill=RED)
        middle(d, (0, h * 0.01, w, h * 0.18), "TIRO A VOLO", BOLD, int(h * 0.14), "#FFFFFF"), middle(d, (0, h * 0.17, w, h * 0.34), "NON ENTRARE", BOLD, int(h * 0.135), "#FFFFFF")
        d.line((w * 0.16, h * 0.42, w * 0.16, h * 0.94), fill=INK, width=int(w * 0.03)), d.polygon([(w * 0.18, h * 0.43), (w * 0.44, h * 0.52), (w * 0.18, h * 0.63)], fill=RED)
        for k, line in enumerate(("CON LA", "BANDIERA", "ROSSA SU")):
            middle(d, (w * 0.42, h * (0.40 + 0.18 * k), w * 0.99, h * (0.58 + 0.18 * k)), line, BOLD, int(h * 0.12), INK)
        d.rectangle((0, 0, w - 1, h - 1), outline=RED, width=max(4, int(w * 0.02)))
    lettering(s, 48 * K, 0, 14 * K, 13 * K, keep)

    def look(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F7F2E2"), d.rectangle((int(w * 0.04), int(h * 0.04), int(w * 0.96), int(h * 0.96)), outline="#7A5A38", width=5)
        for k, (line, f, z) in enumerate((("SENZA LICENZA", BOLD, 0.125), ("SI GUARDA", BOLD, 0.15), ("E BASTA", BOLD, 0.15), ("con la licenza, anche", NARROW, 0.10))):
            middle(d, (w * 0.05, h * (0.08 + 0.215 * k), w * 0.95, h * (0.29 + 0.215 * k)), line, f, int(h * z), INK if k < 3 else "#7A5A38")
    lettering(s, 48 * K, 14 * K, 14 * K, 14 * K, look)
    for k in range(5):
        def plate(d, w, h, k=k):
            d.rectangle((0, 0, w, h), fill="#8C9094")
            for i in range(9):  # the rough steel one does not slip on
                for j in range(9):
                    x, y = w * (i + 0.5) / 9, h * (j + 0.5) / 9
                    d.line((x - w * 0.02, y - h * 0.02, x + w * 0.02, y + h * 0.02) if (i + j) % 2 else (x - w * 0.02, y + h * 0.02, x + w * 0.02, y - h * 0.02), fill="#A6AAAE", width=4)
            d.ellipse((w * 0.26, h * 0.26, w * 0.74, h * 0.74), fill="#F2C530", outline=INK, width=6), middle(d, (w * 0.26, h * 0.25, w * 0.74, h * 0.74), str(k + 1), BOLD, int(h * 0.36), INK)
            d.rectangle((0, 0, w - 1, h - 1), outline="#5E6266", width=10)
        lettering(s, (64 + 13 * (k % 4)) * K, 13 * (k // 4) * K, 12 * K, 12 * K, plate)

    def shut(d, w, h):
        d.rectangle((0, 0, w, h), fill="#D8B04E"), middle(d, (0, 0, w, h * 0.96), "CHIUSO A CHIAVE", BOLD, int(h * 0.66), "#2A2116")
    lettering(s, 78 * K, 14 * K, 12 * K, 3 * K, shut)

    def race(d, w, h):
        """The board of the races: ten lines, the first three with their cup."""
        d.rectangle((0, 0, w, h), fill="#25402F"), d.rectangle((0, 0, w, h * 0.15), fill="#EFE6CB"), middle(d, (0, 0, w, h * 0.15), "LA GARA DELLA DOMENICA", BOLD, int(h * 0.105), "#25402F")
        rng, names = 7, ("Alàimo", "Cusenza", "Culcasi", "Scuderi", "Poma", "Sugamele", "Barraco", "Todaro", "Di Girolamo", "Ferro")
        for k, name in enumerate(names):
            col, row = k // 5, k % 5
            x, y = w * (0.03 + 0.49 * col), h * (0.19 + 0.155 * row)
            if k < 3:
                d.ellipse((x, y + h * 0.02, x + h * 0.10, y + h * 0.12), fill=("#E2B93C", "#C5CACD", "#B5713C")[k])
            middle(d, (x, y, x + h * 0.10, y + h * 0.14), str(k + 1), BOLD, int(h * 0.075), "#25402F" if k < 3 else "#EFE6CB")
            middle(d, (x + h * 0.11, y, x + w * 0.34, y + h * 0.14), name, NARROW, int(h * 0.10), "#F6F1E3"), middle(d, (x + w * 0.35, y, x + w * 0.45, y + h * 0.14), str(94 - k * 2 - (k * rng) % 3), BOLD, int(h * 0.095), "#F2D88A")
        d.rectangle((0, 0, w - 1, h - 1), outline="#7A5A38", width=max(5, int(h * 0.02)))
    lettering(s, 0, 30 * K, 46 * K, 30 * K, race)

    def series(d, w, h):
        """The board of the clays: a line for each, twenty-five squares."""
        d.rectangle((0, 0, w, h), fill="#1E2124"), d.rectangle((0, 0, w, h * 0.16), fill="#E8762C"), middle(d, (0, 0, w, h * 0.16), "VENTICINQUE PIATTELLI", BOLD, int(h * 0.11), "#FFFFFF")
        for r in range(6):
            y = h * (0.20 + 0.13 * r)
            for k in range(25):
                hit = (k * 7 + r * 11 + k * k) % 9 > (1 if r < 2 else 2 if r < 4 else 3)
                x = w * (0.04 + 0.0325 * k)
                d.rectangle((x, y + h * 0.02, x + w * 0.024, y + h * 0.095), fill="#F2E7D2" if hit else None, outline="#8C9094", width=3)
            middle(d, (w * 0.865, y, w * 0.99, y + h * 0.115), str(sum((k * 7 + r * 11 + k * k) % 9 > (1 if r < 2 else 2 if r < 4 else 3) for k in range(25))), BOLD, int(h * 0.095), "#F2C530")
    lettering(s, 48 * K, 30 * K, 30 * K, 28 * K, series)

    def crate(d, w, h):
        d.rectangle((0, 0, w, h), fill="#E8762C"), middle(d, (0, 0, w, h * 0.55), "PIATTELLI", BOLD, int(h * 0.40), "#FFFFFF"), middle(d, (0, h * 0.48, w, h * 0.96), "fragili, per mestiere", NARROW, int(h * 0.34), "#3A1A08")
    lettering(s, 80 * K, 30 * K, 14 * K, 7 * K, crate)

    def book(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F6F1E3"), d.line((w / 2, 0, w / 2, h), fill="#B9AE92", width=6), middle(d, (0, 0, w / 2, h * 0.16), "CARICO", BOLD, int(h * 0.11), "#B23A30"), middle(d, (w / 2, 0, w, h * 0.16), "SCARICO", BOLD, int(h * 0.11), "#34588A")
        for k in range(8):
            y = h * (0.22 + 0.095 * k)
            for side in (0, 0.5):
                d.line((w * (side + 0.03), y + h * 0.07, w * (side + 0.47), y + h * 0.07), fill="#C9BFA6", width=3)
                if k < 6 - 2 * (side > 0):
                    d.line((w * (side + 0.04), y + h * 0.045, w * (side + 0.16 + 0.02 * (k % 3)), y + h * 0.04, w * (side + 0.30 + 0.03 * (k % 2)), y + h * 0.05), fill="#2A3A6A", width=4), d.line((w * (side + 0.38), y + h * 0.045, w * (side + 0.45), y + h * 0.045), fill="#2A3A6A", width=4)
    lettering(s, 80 * K, 38 * K, 16 * K, 10 * K, book)
    s.save(W2)


def scritto(p, name, x0, x1, y0, y1, z, area, thick, paint, both=False, W=W):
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


# ---------------------------------------------------------------- the gunsmith's

def shop():
    """The counter with what anybody may buy under its glass; the steel cabinet that is always shut; the shelf of the vests and of the boots; the register; the dummy with the orange vest; the notice."""
    p = Piece("banco_armeria", M, W2, ao=False)
    slab(p, "corpo", (0, 0, 4), (16, 8.4, 15.6), AT["WOOD"], ALL), slab(p, "zoccolo", (0, 0, 3.4), (16, 1.2, 4), AT["BROWN"], ALL), p.box("specchiatura", (1.4, 2.4, 3.7), (14.6, 7.2, 4), AT["BROWN"], "north")
    slab(p, "fondo", (0, 8.4, 4), (16, 9, 15.6), AT["GREEN_D"], ALL), slab(p, "schiena", (0, 9, 15), (16, 14.2, 15.6), AT["WOOD"], ALL), slab(p, "piano", (0, 14.2, 3.6), (16, 15.2, 16), AT["WOOD"], ALL)
    p.box("vetro", (0, 9, 3.9), (16, 14.2, 4.1), AT["PANE"], "north south")
    for k, (x, c) in enumerate(((2.6, "ORANGE"), (11.6, "YELLOW"))):  # a pair of ear muffs
        p.box("cuffia_%d" % k, (x - 1.2, 9, 7), (x - 0.2, 11.2, 9.4), AT[c], ALL), p.box("cuffia_b%d" % k, (x + 1.0, 9, 7), (x + 2.0, 11.2, 9.4), AT[c], ALL), p.box("arco_%d" % k, (x - 0.8, 11.2, 7.8), (x + 1.6, 11.8, 8.6), AT["DARK"], ALL)
    for k in range(2):  # the glasses, the cleaning set in its box
        p.box("lente_%d" % k, (6.2 + 1.9 * k, 9, 6), (7.8 + 1.9 * k, 10.1, 6.3), AT["LAMP"], ALL)
    p.box("astuccio", (5.8, 9, 9.6), (10.2, 9.9, 12.8), AT["BROWN"], ALL), p.box("spazzole", (6.4, 9.9, 10.2), (9.6, 10.2, 12.2), AT["COPPER"], ALL), p.box("panno", (12.6, 9, 10.8), (15.4, 9.5, 13.6), AT["CHECK"], ALL)
    p.write()
    p = Piece("armadio_armeria", M, W2, ao=False)
    slab(p, "corpo", (0.2, 1, 5), (15.8, 31.6, 16), AT["GREY"], ALL), slab(p, "zoccolo", (0.8, 0, 5.6), (15.2, 1, 15.6), AT["DARK"], SIDES), slab(p, "anta", (0.9, 1.8, 4.5), (15.1, 30.9, 5), AT["STEEL"], "north east west up down")
    for k, y in enumerate((3.4, 28)):
        p.box("cerniera_%d" % k, (14.7, y, 4.1), (15.5, y + 1.8, 5), AT["DARK"], ALL)
    p.box("volantino_v", (3.2, 13.2, 3.4), (3.9, 18.4, 3.9), AT["ALU"], ALL), p.box("volantino_o", (1.0, 15.5, 3.4), (6.1, 16, 3.9), AT["ALU"], ALL), p.box("volantino_o2", (1.0, 16, 3.4), (6.1, 16.2, 3.9), AT["ALU"], ALL), p.box("perno", (2.9, 15.1, 3.2), (4.2, 16, 4.5), AT["DARK"], ALL), p.box("perno_b", (2.9, 16, 3.2), (4.2, 16.5, 4.5), AT["DARK"], ALL)
    p.box("serratura", (7.4, 14.2, 4.2), (9.6, 15.9, 4.5), AT["YELLOW"], ALL), p.box("buco", (8.2, 14.7, 4.1), (8.7, 15.5, 4.2), AT["DARK"], ALL)
    scritto(p, "targhetta", 2, 14, 24, 27, 4.3, (78, 14, 90, 17), 0.2, AT["YELLOW"], W=W2)
    p.write()
    p = Piece("scaffale_armeria", M, ao=False)
    for k, x in enumerate((0.2, 14.8)):
        slab(p, "fianco_%d" % k, (x, 0, 7), (x + 1, 31.6, 16), AT["WOOD"], ALL)
    slab(p, "schiena", (1.2, 0, 15.2), (14.8, 31.6, 16), AT["BROWN"], "north")
    for k, y in enumerate((0.6, 9.4, 18.2, 26, 30.8)):
        slab(p, "piano_%d" % k, (1.2, y, 7.2), (14.8, y + 0.8, 15.2), AT["WOOD"], ALL)
    for k, x in enumerate((1.8, 8.4)):  # the boots, the folded vests, the hats, the flasks
        for s, dx in enumerate((0, 2.7)):
            p.box("stivale_%d%d" % (k, s), (x + dx, 1.4, 10.6), (x + dx + 2.2, 8.4, 13.4), AT["OLIVE_D"], ALL), p.box("punta_%d%d" % (k, s), (x + dx, 1.4, 8.2), (x + dx + 2.2, 3.6, 10.6), AT["OLIVE_D"], ALL)
    for k in range(3):
        p.box("giubbino_%d" % k, (2, 10.2 + 1.5 * k, 8.4), (8.2, 11.5 + 1.5 * k, 14.6), AT["ORANGE"], ALL), p.box("striscia_%d" % k, (4.4, 10.3 + 1.5 * k, 8.3), (5.8, 11.4 + 1.5 * k, 8.4), AT["ALU"], "north")
    p.box("cappello_tesa", (9, 10.2, 8.6), (14.2, 10.7, 14.4), AT["OLIVE"], ALL), p.box("cappello", (10, 10.7, 9.8), (13.2, 13.4, 13.2), AT["OLIVE"], ALL), p.box("nastro", (9.9, 10.7, 9.7), (13.3, 11.4, 13.3), AT["BROWN"], SIDES)
    for k, (x, c) in enumerate(((2.6, "GREEN"), (6.0, "RED"), (9.4, "BLUE"))):
        p.box("borraccia_%d" % k, (x, 19, 9.6), (x + 2.6, 23.4, 12.2), AT[c], ALL), p.box("tappo_%d" % k, (x + 0.6, 23.4, 10.2), (x + 2.0, 24.4, 11.6), AT["DARK"], ALL)
    slab(p, "custodia", (1.8, 26.8, 8.6), (14.2, 29.4, 14.2), AT["BROWN"], ALL), p.box("manico", (6.4, 27.6, 8.0), (9.6, 28.4, 8.6), AT["DARK"], ALL)
    p.write()
    p = Piece("registro_armeria", M, W2, ao=False)
    for s, (a, b, v0, v1) in enumerate(((2, 8, 88, 96), (8, 14, 80, 88))):  # two pages, seen by who stands behind the counter
        p.box("pagina_%d" % s, (a, 0, 5), (b, 0.7, 13), AT["PAPER"], ALL, {"up": R(W2, v0 * K, 38 * K, v1 * K, 48 * K)}, spin="up", flip="up")
    p.box("copertina", (1.6, 0, 4.6), (14.4, 0.2, 13.4), AT["GREEN_D"], ALL), p.box("timbro", (0.4, 0, 1.4), (2.4, 0.8, 3.4), AT["DARK"], ALL), p.box("impugnatura", (1.0, 0.8, 2.0), (1.8, 3.0, 2.8), AT["WOOD"], ALL), p.box("cuscinetto", (3.4, 0, 1.2), (6.2, 0.6, 3.4), AT["BLUE"], ALL)
    p.box("penna", (8.6, 0.7, 2.2), (13.4, 1.1, 2.6), AT["DARK"], ALL, turn=("y", 22.5, (11, 0.7, 2.4))), p.box("campanello", (11.8, 0, 0.6), (14.2, 1.2, 3.0), AT["YELLOW"], ALL), p.box("pulsante", (12.7, 1.2, 1.5), (13.3, 1.8, 2.1), AT["STEEL"], ALL)
    p.write()
    p = Piece("manichino_giubbotto", M, ao=False)
    tondo(p, "base", 8, 8, 4.4, 0, 0.8, AT["STEEL"], top("STEEL")), p.box("asta", (7.4, 0.8, 7.4), (8.6, 12, 8.6), AT["STEEL"], SIDES)
    p.box("bacino", (4.2, 12, 5.8), (11.8, 16, 10.2), AT["OLIVE_D"], ALL), p.box("busto", (3.4, 16, 5.2), (12.6, 25.4, 10.8), AT["ORANGE"], ALL)
    for k, y in enumerate((17.4, 21.2)):
        p.box("banda_%d" % k, (3.3, y, 5.1), (12.7, y + 1.4, 10.9), AT["ALU"], SIDES)
    p.box("chiusura", (7.8, 16, 5.0), (8.2, 25.4, 5.2), AT["DARK"], "north"), p.box("collo", (6.8, 25.4, 7), (9.2, 27, 9), AT["STRAW"], ALL), p.box("testa", (6.0, 27, 6), (10.0, 31, 10), AT["STRAW"], ALL)
    for k, x in enumerate((1.4, 12.6)):
        p.box("spalla_%d" % k, (x, 21.6, 6), (x + 2.0, 25, 10), AT["OLIVE"], ALL)
    p.write()
    p = Piece("avviso_armeria", M, W2, ao=False)
    slab(p, "cornice", (0.6, 0.6, 15.2), (15.4, 15.4, 16), AT["WOOD"]), scritto(p, "foglio", 1, 15, 1, 15, 15.0, (48, 14, 62, 28), 0.2, AT["PAPER"], W=W2)
    p.write()


# ---------------------------------------------------------------- the clays, the races

def clays():
    p = Piece("insegna_ventobasso", M, W2, ao=False)
    for k, x in enumerate((3, 43.4)):
        slab(p, "palo_%d" % k, (x, 0, 7), (x + 1.8, 31.8, 9), AT["WOOD"], ALL)
    scritto(p, "tabella", 1, 47, 4, 31, 6.4, (0, 0, 46, 28), 0.6, AT["WOOD"], True, W=W2)
    p.write()
    p = Piece("cartello_tiro_volo", M, W2, ao=False)
    slab(p, "palo", (7.2, 0, 7.6), (8.8, 30, 9.2), AT["STEEL"], ALL), scritto(p, "tabella", 1, 15, 17, 30, 7.0, (48, 0, 62, 13), 0.5, AT["STEEL"], W=W2)
    p.write()
    for k in range(5):
        p = Piece("pedana_tiro_%d" % (k + 1), M, W2, ao=False)
        u, v = 64 + 13 * (k % 4), 13 * (k // 4)
        p.box("piastra", (1, 0, 1), (15, 0.8, 15), AT["STEEL"], ALL, {"up": R(W2, u * K, v * K, (u + 12) * K, (v + 12) * K)}, spin="up", flip="up")
        for n, (x, z) in enumerate(((0.4, 0.4), (14.4, 0.4), (0.4, 14.4), (14.4, 14.4))):
            p.box("bullone_%d" % n, (x, 0, z), (x + 1.2, 1.1, z + 1.2), AT["DARK"], ALL)
        p.write()
    p = Piece("macchina_piattelli", M, ao=False)
    slab(p, "piastra", (2, 0, 2), (14, 1, 14), AT["DARK"], ALL), slab(p, "telaio", (4.4, 1, 4), (11.6, 6.4, 11.6), AT["ORANGE"], ALL), p.box("motore", (11.6, 1.6, 5), (14.2, 5.2, 10), AT["GREY"], ALL), p.box("testa", (6, 6.4, 5.6), (10, 8.4, 10), AT["STEEL"], ALL)
    p.box("braccio", (8, 8.4, 7.2), (15.6, 9.0, 8.2), AT["ALU"], ALL, turn=("y", 22.5, (8, 8.6, 7.8))), p.box("molla", (5.0, 6.6, 11.6), (11, 7.6, 12.6), AT["YELLOW"], ALL)
    for k in range(7):  # the clays, one on the other in their tube
        tondo(p, "piattello_%d" % k, 5.6, 7.8, 2.4 if k % 2 else 2.2, 8.4 + 0.8 * k, 9.2 + 0.8 * k, AT["ORANGE" if k % 2 == 0 else "DARK"], top("ORANGE") if k == 6 else None)
    for k, (x, z) in enumerate(((3.2, 5.4), (7.6, 5.4), (3.2, 9.8), (7.6, 9.8))):
        p.box("stecca_%d" % k, (x, 8.4, z), (x + 0.5, 15.6, z + 0.5), AT["STEEL"], SIDES)
    p.write()
    p = Piece("cassa_piattelli", M, W2, ao=False)
    slab(p, "cassa", (0.8, 0, 2), (15.2, 8, 14), AT["CARD"], ALL), p.box("vuoto", (1.6, 7.6, 2.8), (14.4, 8.02, 13.2), AT["DARK"], "up"), scritto(p, "scritta", 1, 15, 0.6, 7.6, 1.86, (80, 30, 94, 37), 0.14, AT["ORANGE"], W=W2)
    for k, (x, z) in enumerate(((4.4, 5.4), (10.8, 5.6), (4.8, 10.8), (11.2, 10.6))):
        tondo(p, "pila_%d" % k, x, z, 2.5, 4, 8.6 + 0.8 * (k % 3), AT["ORANGE"], top("ORANGE")), tondo(p, "cupola_%d" % k, x, z, 1.5, 8.6 + 0.8 * (k % 3), 9.2 + 0.8 * (k % 3), AT["DARK"], top("ORANGE"))
    p.write()
    p = Piece("rastrelliera_fucili", M, ao=False)
    for k, x in enumerate((0.8, 29.6)):
        slab(p, "piede_%d" % k, (x, 0, 3), (x + 1.6, 1, 13), AT["WOOD"], ALL), slab(p, "montante_%d" % k, (x, 1, 7.2), (x + 1.6, 15.6, 8.8), AT["WOOD"], ALL)
    slab(p, "traversa", (2.4, 13.4, 7.4), (29.6, 15, 8.6), AT["WOOD"], ALL), slab(p, "poggio", (2.4, 2, 6.6), (29.6, 3, 9.4), AT["WOOD"], ALL)
    for k in range(6):
        x = 4 + 4.2 * k + (0.4 if k > 2 else 0)
        p.box("gola_%d" % k, (x, 13.6, 6.2), (x + 0.6, 15.4, 7.4), AT["GREEN_D"], ALL), p.box("gola_b%d" % k, (x + 1.8, 13.6, 6.2), (x + 2.4, 15.4, 7.4), AT["GREEN_D"], ALL)
    p.write()
    p = Piece("tabellone_gare", M, W2, ao=False)
    slab(p, "cornice", (0.4, 0.4, 15), (47.6, 31.6, 16), AT["WOOD"]), scritto(p, "classifica", 1, 47, 1, 31, 14.8, (0, 30, 46, 60), 0.2, AT["GREEN_D"], W=W2)
    p.write()
    p = Piece("tabellone_piattelli", M, W2, ao=False)
    slab(p, "cornice", (0.4, 1.4, 15), (31.6, 30.6, 16), AT["DARK"]), scritto(p, "serie", 1, 31, 2, 30, 14.8, (48, 30, 78, 58), 0.2, AT["DARK"], W=W2)
    p.write()


def pieces():
    boards(), cabinet(), muffs(), divider(), line(), shop(), clays()


# ---------------------------------------------------------------- at home

def words3():
    """The photograph of the grandfather with his dog, as they were made in the Sixties: brown on cream, a white edge with its teeth; the postcard that hides the safe."""
    s = Sheet(32 * K, 32 * K, 9742)

    def grandfather(d, w, h):
        d.rectangle((0, 0, w, h), fill="#EDE3CB")
        for k in range(0, int(w), 8):  # the edge cut in waves
            for y in (0, h):
                d.ellipse((k - 3, y - 3, k + 3, y + 3), fill="#C9BA98")
        for k in range(0, int(h), 8):
            for x in (0, w):
                d.ellipse((x - 3, k - 3, x + 3, k + 3), fill="#C9BA98")
        a, b = w * 0.08, h * 0.07
        d.rectangle((a, b, w - a, h - b), fill="#CDB78E")
        d.polygon([(a, h * 0.52), (w * 0.3, h * 0.40), (w * 0.62, h * 0.47), (w - a, h * 0.36), (w - a, h * 0.7), (a, h * 0.7)], fill="#A98F66")
        d.rectangle((a, h * 0.62, w - a, h - b), fill="#8F774F")
        for k in range(9):  # the grass
            x = a + (w - 2 * a) * (k + 0.5) / 9
            d.line((x, h * 0.93 - b, x + (k % 3 - 1) * 5, h * 0.80), fill="#6E5836", width=2)
        d.rectangle((w * 0.80, h * 0.40, w * 0.84, h * 0.70), fill="#5C4427"), d.ellipse((w * 0.66, h * 0.16, w * 0.94, h * 0.48), fill="#6E5A38")  # an olive tree
        dark, coat, skin, light = "#3F2E1B", "#5A4429", "#D9C196", "#E9D9B2"
        d.polygon([(w * 0.34, h * 0.36), (w * 0.58, h * 0.36), (w * 0.61, h * 0.66), (w * 0.31, h * 0.66)], fill=coat)
        d.rectangle((w * 0.35, h * 0.64, w * 0.44, h * 0.90), fill=dark), d.rectangle((w * 0.48, h * 0.64, w * 0.57, h * 0.90), fill=dark), d.rectangle((w * 0.33, h * 0.86, w * 0.45, h * 0.92), fill="#2A1E11"), d.rectangle((w * 0.47, h * 0.86, w * 0.59, h * 0.92), fill="#2A1E11")
        d.polygon([(w * 0.42, h * 0.36), (w * 0.50, h * 0.36), (w * 0.46, h * 0.46)], fill=light)
        d.ellipse((w * 0.38, h * 0.19, w * 0.54, h * 0.38), fill=skin), d.pieslice((w * 0.36, h * 0.14, w * 0.56, h * 0.32), 180, 360, fill=dark), d.rectangle((w * 0.33, h * 0.225, w * 0.56, h * 0.245), fill=dark)
        d.rectangle((w * 0.42, h * 0.315, w * 0.50, h * 0.33), fill="#F2E8D0")  # the moustache, white already
        d.line((w * 0.30, h * 0.66, w * 0.63, h * 0.22), fill="#2A1E11", width=int(w * 0.055))  # it hangs from the shoulder in its case, shut
        d.line((w * 0.36, h * 0.38, w * 0.57, h * 0.60), fill="#8A6B3E", width=max(2, int(w * 0.018)))
        d.ellipse((w * 0.12, h * 0.66, w * 0.30, h * 0.80), fill="#E4D6B6"), d.ellipse((w * 0.10, h * 0.55, w * 0.24, h * 0.69), fill="#E4D6B6"), d.ellipse((w * 0.09, h * 0.565, w * 0.145, h * 0.68), fill=dark), d.ellipse((w * 0.20, h * 0.565, w * 0.25, h * 0.67), fill=dark)  # the dog, sitting
        for x in (0.15, 0.19, 0.24):
            d.rectangle((w * x, h * 0.77, w * (x + 0.025), h * 0.90), fill="#E4D6B6")
        d.ellipse((w * 0.15, h * 0.625, w * 0.185, h * 0.65), fill="#2A1E11")
    lettering(s, 1 * K, 1 * K, 14 * K, 18 * K, grandfather)

    def postcard(d, w, h):
        d.rectangle((0, 0, w, h * 0.5), fill="#F0B878"), d.rectangle((0, h * 0.30, w, h * 0.5), fill="#F6D7A0"), d.rectangle((0, h * 0.5, w, h), fill="#7FB0C2")
        for k in range(5):
            d.line((0, h * (0.58 + 0.09 * k), w, h * (0.55 + 0.1 * k)), fill="#E9F1F2", width=3)
        d.polygon([(w * 0.60, h * 0.5), (w * 0.63, h * 0.24), (w * 0.72, h * 0.24), (w * 0.75, h * 0.5)], fill="#F4EEE0"), d.polygon([(w * 0.61, h * 0.24), (w * 0.675, h * 0.12), (w * 0.74, h * 0.24)], fill="#B8553A")
        for a, b in ((-0.17, -0.14), (0.17, 0.14), (-0.14, 0.17), (0.14, -0.17)):
            d.line((w * 0.675, h * 0.24, w * (0.675 + a), h * (0.24 + b)), fill="#5B4632", width=4)
        for k in range(3):
            x = w * (0.12 + 0.15 * k)
            d.polygon([(x - w * 0.07, h * 0.62), (x, h * 0.46), (x + w * 0.07, h * 0.62)], fill="#FBFBF7")
    lettering(s, 17 * K, 1 * K, 14 * K, 11 * K, postcard)

    def shut(d, w, h):
        d.rectangle((0, 0, w, h), fill="#E9C64A")
        middle(d, (0, 0, w, h), "CHIUSO", BOLD, int(h * 0.72), INK)
    lettering(s, 17 * K, 14 * K, 12 * K, 4 * K, shut)
    s.save(W3)


def country():
    """The boards of the country (phase 29 [AR-24]), on a chestnut pole: the red one of a reserve, the green one of an oasis; and the board over the windows of the town hall."""
    for name, area, edge in (("tabella_riserva", (0, 0, 24, 18), "RED"), ("tabella_oasi", (26, 0, 50, 18), "GREEN")):
        p = Piece(name, M, W4, ao=False)
        slab(p, "palo", (7.2, 0, 7.6), (8.8, 30.4, 9.2), AT["BROWN"], ALL), p.box("punta", (7.5, 30.4, 7.9), (8.5, 31.2, 8.9), AT["WOOD"], ALL)
        slab(p, "tavola", (1.2, 18.2, 6.9), (14.8, 29.2, 7.6), AT[edge], ALL), scritto(p, "scritta", 1.6, 14.4, 18.6, 28.8, 6.72, area, 0.18, AT["WHITE"], W=W4)
        for k, y in enumerate((20, 27)):
            p.box("vite_%d" % k, (7.7, y, 6.5), (8.3, y + 0.6, 6.72), AT["ALU"], ALL)
        p.write()
    # the drive in a team [AR-27]: the stake of a post, and the two ribbons that say how far one may turn
    p = Piece("picchetto_posta", M, W4, ao=False)
    slab(p, "paletto", (7.4, 0, 7.4), (8.6, 15, 8.6), AT["WOOD"], ALL), slab(p, "fascia", (7.2, 10.4, 7.2), (8.8, 13.4, 8.8), AT["ORANGE"], ALL), p.box("nodo", (6.6, 11.4, 6.8), (7.4, 12.4, 7.2), AT["ORANGE"], ALL)
    p.box("coda_a", (6.7, 7.6, 6.9), (7.1, 11.6, 7.1), AT["ORANGE"], ALL), p.box("coda_b", (6.1, 8.4, 6.95), (6.5, 11.8, 7.1), AT["ORANGE"], ALL)
    slab(p, "tacca", (7.3, 14.2, 7.3), (8.7, 14.8, 8.7), AT["DARK"], SIDES)
    p.write()
    # poaching, seen from outside [AR-29, AR-30]: a box that says what a quail says, half under a cloth; what is left in the grass afterwards
    p = Piece("richiamo_elettronico", M, W4, ao=False)
    slab(p, "scatola", (4.4, 0, 5.4), (11.6, 4.8, 10.6), AT["OLIVE_D"], ALL), slab(p, "coperchio", (4.2, 4.8, 5.2), (11.8, 5.4, 10.8), AT["OLIVE"], ALL)
    slab(p, "tromba", (5.4, 1.2, 4.4), (8.6, 4.0, 5.4), AT["DARK"], ALL), p.box("bocca", (5.8, 1.6, 4.2), (8.2, 3.6, 4.4), AT["GREY"], ALL)
    p.box("spia", (9.6, 3.2, 5.2), (10.2, 3.8, 5.4), AT["RED"], ALL), p.box("manopola", (9.4, 1.4, 5.1), (10.4, 2.4, 5.4), AT["ALU"], ALL)
    slab(p, "batteria", (12.0, 0, 6.6), (14.2, 2.8, 9.8), AT["DARK"], ALL), p.box("filo", (11.6, 0.6, 7.8), (12.0, 1.0, 8.2), AT["RED"], ALL)
    slab(p, "telo", (3.6, 5.4, 7.6), (12.4, 5.7, 12.6), AT["OLIVE_D"], ALL), p.box("telo_giu", (3.6, 1.0, 12.4), (12.4, 5.5, 12.7), AT["OLIVE_D"], ALL)
    p.write()
    p = Piece("tracce_frodo", M, W4, ao=False)
    for k, (x, z, w, d) in enumerate(((2.0, 2.4, 1.6, 3.4), (4.6, 6.0, 1.6, 3.4), (2.6, 9.8, 1.6, 3.4))):  # boots in the mud
        p.box("orma_%d" % k, (x, 0, z), (x + w, 0.12, z + d), AT["BROWN"], ALL), p.box("tacco_%d" % k, (x, 0, z + d + 0.4), (x + w, 0.12, z + d + 1.6), AT["BROWN"], ALL)
    for k, (x, z) in enumerate(((8.6, 3.2), (10.4, 5.4), (12.2, 2.8), (9.4, 8.4))):  # shells nobody has picked up
        p.box("bossolo_%d" % k, (x, 0, z), (x + 2.2, 0.9, z + 0.9), AT["RED"], ALL), p.box("fondello_%d" % k, (x + 2.2, 0.05, z + 0.05), (x + 2.7, 0.85, z + 0.85), AT["YELLOW"], ALL)
    for k, (x, z) in enumerate(((7.0, 11.6), (10.6, 11.0), (12.4, 8.6), (6.4, 13.6))):  # feathers
        p.box("piuma_%d" % k, (x, 0, z), (x + 1.8, 0.1, z + 0.6), AT["PAPER"] if k % 2 else AT["GREY"], ALL)
    p.box("scontrino", (11.4, 0, 13.0), (14.0, 0.1, 14.6), AT["WHITE"], ALL)
    p.write()
    # what a helicopter sees [AR-44]: a net between two canes, with nobody in it; a screen of branches where there should be none, with a crate to sit on behind it
    p = Piece("rete_frodo", M, W4, ao=False)
    for k, (x, high, lean) in enumerate(((2.8, 27.0, 4), (44.4, 25.4, -5))):
        p.box("canna_%d" % k, (x, 0, 7.5), (x + 0.9, 15.5, 8.4), AT["WOOD"], ALL, turn=("z", lean, (x, 0, 8))), p.box("canna_su_%d" % k, (x, 15.5, 7.6), (x + 0.8, high, 8.3), AT["WOOD"], ALL, turn=("z", lean, (x, 0, 8)))
        p.box("zolla_%d" % k, (x - 1.2, 0, 6.4), (x + 2.2, 0.9, 9.6), AT["BROWN"], ALL)
    # the canes lean outwards: each string is as long as they are far apart at its height
    ends = lambda y: (3.2 - math.sin(math.radians(4)) * y, 44.9 + math.sin(math.radians(5)) * y)  # noqa: E731
    for r, y in enumerate((4.2, 8.4, 12.6, 16.8, 21.0, 24.2)):
        left, right = ends(y)
        edges = [left] + [3.6 + 40.8 * q / 6 for q in range(1, 6)] + [right]
        for q in range(6):
            down = 1.9 * (1 - ((q + 0.5) / 3 - 1) ** 2) * (0.5 + 0.1 * r)
            p.box("filo_%d_%d" % (r, q), (edges[q], y - down, 7.94), (edges[q + 1], y - down + (0.3 if r in (0, 5) else 0.18), 8.06), AT["OLIVE_D"], "north south up")
            if q:  # where two stretches meet at two heights, a knot
                other = 1.9 * (1 - ((q - 0.5) / 3 - 1) ** 2) * (0.5 + 0.1 * r)
                p.box("nodo_%d_%d" % (r, q), (edges[q] - 0.1, y - max(down, other), 7.92), (edges[q] + 0.1, y - min(down, other) + 0.3, 8.08), AT["OLIVE_D"], "north south")
    for q in range(1, 18):
        x = 3.6 + 40.8 * q / 18
        p.box("maglia_%d" % q, (x, 3.0, 7.95), (x + 0.16, 15.6, 8.05), AT["OLIVE_D"], "north south"), p.box("maglia_su_%d" % q, (x, 15.6, 7.95), (x + 0.16, 23.2, 8.05), AT["OLIVE_D"], "north south")
    p.write()
    p = Piece("capanno_frodo", M, W4, "canna", "fogliame_potato", ao=False)
    rng, reeds, leaves = random.Random(2944), R("canna", 0, 0, 16, 32), R("fogliame_potato", 0, 0, 16, 16)
    for k, x in enumerate((3, 17.6, 30.4, 44.2)):
        p.box("palo_%d" % k, (x, 0, 4.6), (x + 1.0, 15.8, 5.6), AT["WOOD"], ALL), p.box("palo_su_%d" % k, (x + 0.1, 15.8, 4.7), (x + 0.9, 21.6 + k % 2 * 1.4, 5.5), AT["WOOD"], ALL)
    slab(p, "traversa", (2.4, 12.0, 4.0), (45.8, 12.8, 4.7), AT["WOOD"], ALL), slab(p, "traversa_su", (2.4, 19.2, 4.0), (45.8, 19.9, 4.7), AT["WOOD"], ALL)
    for deep, z in enumerate((2.6, 3.3, 3.9, 6.2)):  # reeds, cut and leant against it, one row behind the other
        for c in range(3):
            if deep == 3 and c == 1:
                continue  # behind the middle there is somebody's seat
            x, high = 16 * c + (0, 5, -4, 2)[deep] * (1 if c < 2 else -1), 32 - (0, 5, 3, 8)[deep] - c % 2 * 3
            p.box("canne_%d_%d" % (deep, c), (max(0, x), 0, z), (max(0, x) + 16, high, z), reeds, "north south", turn=("z", (3, -4, 5, -2)[deep] * (1 if c % 2 else -1), (x + 8, 0, z)))
    for k in range(16):  # sticks between them
        x, high = 3.2 + 41 * k / 15, rng.uniform(13, 24)
        p.box("ramo_%d" % k, (x, 0, 3.4 + k % 3 * 0.3), (x + rng.uniform(0.6, 1.1), high, 4.1 + k % 3 * 0.3), AT[("BROWN", "OLIVE_D", "WOOD")[k % 3]], ALL, turn=("z", round(rng.uniform(-11, 11), 1), (x, 0, 3.8)))
    for k in range(7):  # what is thrown over the top
        x = 2.6 + 6.0 * k
        p.box("fronda_%d" % k, (x, 18.6 + k % 3 * 0.8, 2.6 - k % 2 * 0.6), (x + 7.2, 21.4 + k % 3 * 0.8, 6.8 + k % 2), leaves, ALL, turn=("x", 10 - 7 * (k % 3), (x, 20, 5)))
    for k, (x, z) in enumerate(((1.2, 1.4), (12.4, 0.9), (29.0, 1.2), (40.2, 1.0))):  # and at its foot
        p.box("cespo_%d" % k, (x, 0, z), (x + 6.2, 4.2 + k % 2 * 1.6, z + 3.4), leaves, ALL, turn=("y", 9 - 6 * k, (x + 3, 0, z + 1.6)))
    slab(p, "cassetta", (20.0, 0, 9.4), (28.6, 6.0, 14.6), AT["WOOD"], ALL), slab(p, "fondo_cassetta", (19.8, 6.0, 9.2), (28.8, 6.6, 14.8), AT["BROWN"], ALL)
    p.box("termos", (33.6, 0, 11.0), (35.6, 4.6, 13.0), AT["RED"], ALL), p.box("tappo", (33.8, 4.6, 11.2), (35.4, 5.8, 12.8), AT["ALU"], ALL)
    p.write()
    p = Piece("nastro_settore", M, W4, ao=False)
    slab(p, "canna", (7.6, 0, 7.6), (8.4, 30, 8.4), AT["WOOD"], ALL), slab(p, "cima", (7.4, 28, 7.4), (8.6, 30.6, 8.6), AT["ORANGE"], ALL)
    for k, (y, long_) in enumerate(((24.8, 6.4), (21.6, 4.8))):
        slab(p, "nastro_%d" % k, (8.4, y, 7.85), (8.4 + long_, y + 2.0, 8.05), AT["ORANGE"], ALL), slab(p, "bianco_%d" % k, (8.4 + long_ * 0.4, y, 7.8), (8.4 + long_ * 0.7, y + 2.0, 8.1), AT["WHITE"], ALL)
    p.write()
    p = Piece("cartello_comune", M, W4, ao=False)
    for k, x in enumerate((5, 26)):
        p.box("catena_%d" % k, (x, 12, 7.8), (x + 0.5, 16, 8.3), AT["DARK"], SIDES)
    scritto(p, "tabella", 1, 31, 3, 12, 7.6, (0, 20, 40, 32), 0.8, AT["STEEL"], True, W=W4)
    p.write()


def words4():
    s = Sheet(52 * K, 34 * K, 9743)

    def hare(d, x, y, r, c):
        d.ellipse((x - r, y - r * 0.55, x + r * 0.9, y + r * 0.6), fill=c), d.ellipse((x + r * 0.55, y - r * 0.95, x + r * 1.35, y - r * 0.2), fill=c)
        d.polygon([(x + r * 0.72, y - r * 0.8), (x + r * 0.30, y - r * 1.75), (x + r * 0.98, y - r * 0.9)], fill=c), d.polygon([(x + r * 0.95, y - r * 0.85), (x + r * 0.72, y - r * 1.85), (x + r * 1.2, y - r * 0.8)], fill=c)
        d.ellipse((x - r * 1.25, y - r * 0.35, x - r * 0.8, y + r * 0.1), fill=c), d.rectangle((x - r * 0.8, y + r * 0.4, x - r * 0.1, y + r * 0.75), fill=c), d.rectangle((x + r * 0.4, y + r * 0.4, x + r * 0.7, y + r * 0.85), fill=c)

    def board(top, below, colour):
        def draw(d, w, h):
            d.rectangle((0, 0, w, h), fill="#FBFAF4"), d.rectangle((0, 0, w - 1, h - 1), outline=colour, width=max(6, int(h * 0.05))), d.rectangle((0, h * 0.72, w, h), fill=colour)
            middle(d, (w * 0.04, h * 0.05, w * 0.96, h * 0.27), top[0], BOLD, int(h * 0.19), INK), middle(d, (w * 0.04, h * 0.25, w * 0.96, h * 0.45), top[1], BOLD, int(h * 0.17), INK)
            hare(d, w * 0.36, h * 0.61, h * 0.10, INK)
            d.ellipse((w * 0.56, h * 0.50, w * 0.68, h * 0.68), outline=colour, width=max(5, int(h * 0.03))), d.line((w * 0.58, h * 0.65, w * 0.66, h * 0.53), fill=colour, width=max(5, int(h * 0.03)))
            middle(d, (w * 0.03, h * 0.73, w * 0.97, h * 0.99), below, BOLD, int(h * 0.19), "#FFFFFF")
        return draw
    lettering(s, 0, 0, 24 * K, 18 * K, board(("RISERVA", "NATURALE"), "DIVIETO DI CACCIA", RED)), lettering(s, 26 * K, 0, 24 * K, 18 * K, board(("OASI DI", "PROTEZIONE"), "DIVIETO DI CACCIA", GREEN))

    def windows(d, w, h):
        d.rectangle((0, 0, w, h), fill="#2F4A63"), d.rectangle((0, 0, w - 1, h - 1), outline="#E8DFC6", width=max(4, int(h * 0.04)))
        middle(d, (0, h * 0.06, w, h * 0.56), "SPORTELLO DEL CITTADINO", BOLD, int(h * 0.34), "#FFFFFF"), middle(d, (0, h * 0.54, w, h * 0.92), "anagrafe · permessi · tesserini", NARROW, int(h * 0.27), "#E8DFC6")
    lettering(s, 0, 20 * K, 40 * K, 12 * K, windows)
    s.save(W4)


def words5():
    """New Year's Eve and the days one remembers (phase 29 [AR-34, AR-35]): the notice of the town, a card with a black ribbon and nobody's name."""
    s = Sheet(48 * K, 34 * K, 9744)

    def notice(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F6F1E2"), d.rectangle((0, 0, w, h * 0.2), fill="#2F4A63"), d.rectangle((0, 0, w - 1, h - 1), outline="#2F4A63", width=max(5, int(h * 0.02)))
        middle(d, (0, h * 0.02, w, h * 0.18), "COMUNE", BOLD, int(h * 0.1), "#FFFFFF"), middle(d, (0, h * 0.22, w, h * 0.32), "CAPODANNO", BOLD, int(h * 0.085), "#B5302A")
        middle(d, (0, h * 0.33, w, h * 0.42), "NIENTE COLPI", BOLD, int(h * 0.085), INK)
        # what goes up, what comes down
        d.line((w * 0.3, h * 0.72, w * 0.3, h * 0.48), fill="#2F4A63", width=max(6, int(w * 0.035))), d.polygon([(w * 0.2, h * 0.53), (w * 0.3, h * 0.45), (w * 0.4, h * 0.53)], fill="#2F4A63")
        d.line((w * 0.7, h * 0.45, w * 0.7, h * 0.69), fill="#B5302A", width=max(6, int(w * 0.035))), d.polygon([(w * 0.6, h * 0.64), (w * 0.7, h * 0.72), (w * 0.8, h * 0.64)], fill="#B5302A")
        middle(d, (0, h * 0.76, w, h * 0.85), "QUELLO CHE SALE", NARROW, int(h * 0.062), INK), middle(d, (0, h * 0.85, w, h * 0.94), "SCENDE", BOLD, int(h * 0.075), "#B5302A")

    def card(d, w, h):
        d.rectangle((0, 0, w, h), fill="#FBFAF4"), d.rectangle((0, 0, w - 1, h - 1), outline="#8B8778", width=max(3, int(h * 0.02)))
        middle(d, (w * 0.24, h * 0.16, w, h * 0.42), "OGGI", BOLD, int(h * 0.2), "#23262A"), middle(d, (w * 0.24, h * 0.42, w, h * 0.66), "SI RICORDA", BOLD, int(h * 0.13), "#23262A")
        d.line((w * 0.44, h * 0.76, w * 0.8, h * 0.76), fill="#23262A", width=max(3, int(h * 0.018)))
    lettering(s, 0, 0, 24 * K, 32 * K, notice), lettering(s, 26 * K, 0, 20 * K, 14 * K, card)
    s.save(W5)


def stands():
    p = Piece("avviso_capodanno", M, W5, ao=False)
    for k, x in enumerate((1.4, 13.4)):
        slab(p, "gamba_%d" % k, (x, 0, 7.4), (x + 1.2, 25, 8.6), AT["WOOD"], ALL), slab(p, "piede_%d" % k, (x, 0, 3.0), (x + 1.2, 1.2, 13.0), AT["WOOD"], ALL)
    slab(p, "traversa", (2.6, 3.4, 7.6), (13.4, 4.6, 8.4), AT["WOOD"], ALL)
    slab(p, "tavola", (1.6, 6.8, 6.8), (14.4, 24.6, 7.4), AT["BROWN"], ALL), scritto(p, "foglio", 2.2, 13.8, 7.6, 23.8, 6.66, (0, 0, 24, 32), 0.14, AT["PAPER"], W=W5)
    for k, (x, y) in enumerate(((3, 22.8), (12.6, 22.8))):
        p.box("puntina_%d" % k, (x, y, 6.5), (x + 0.6, y + 0.6, 6.66), AT["RED"], ALL)
    p.write()
    p = Piece("leggio_ricordo", M, W5, ao=False)
    slab(p, "base", (4.6, 0, 5.2), (11.4, 0.9, 11.6), AT["DARK"], ALL), slab(p, "asta", (7.4, 0.9, 8.2), (8.6, 9.6, 9.4), AT["DARK"], ALL)
    slab(p, "piano", (2.6, 9.6, 7.6), (13.4, 10.4, 9.8), AT["DARK"], ALL), slab(p, "tavola", (2.6, 10.4, 8.4), (13.4, 15.8, 9.2), AT["DARK"], ALL)
    scritto(p, "cartoncino", 3.2, 12.8, 10.7, 15.5, 8.3, (26, 0, 46, 14), 0.1, AT["PAPER"], W=W5)
    # the ribbon, across a corner and down
    p.box("nastro", (10.6, 9.0, 8.02), (11.8, 16.0, 8.2), AT["DARK"], ALL), p.box("nodo", (10.2, 12.0, 7.8), (12.2, 13.2, 8.2), AT["DARK"], ALL), p.box("coda_a", (10.0, 6.2, 7.9), (11.0, 9.4, 8.1), AT["DARK"], ALL), p.box("coda_b", (11.6, 5.4, 7.9), (12.6, 9.6, 8.1), AT["DARK"], ALL)
    p.write()


def home():
    """What one keeps things in at home (phase 29 [AR-18]): the narrow cabinet with its key, the small safe behind the picture; and the photograph of the grandfather [AR-20]."""
    p = Piece("armadietto_fucili", M, W3, ao=False)
    slab(p, "corpo", (1.6, 0.8, 7), (14.4, 30.8, 16), AT["OLIVE_D"], ALL), slab(p, "zoccolo", (2.2, 0, 7.6), (13.8, 0.8, 15.6), AT["DARK"], SIDES), slab(p, "cima", (1.2, 30.8, 6.4), (14.8, 31.8, 16), AT["WOOD"], ALL)
    slab(p, "anta", (2.3, 1.6, 6.5), (13.7, 30, 7), AT["OLIVE"], "north east west up down")
    slab(p, "riquadro", (3.7, 17.4, 6.3), (12.3, 28.4, 6.5), AT["OLIVE_D"], "north east west up down"), slab(p, "riquadro_b", (3.7, 3.2, 6.3), (12.3, 14.2, 6.5), AT["OLIVE_D"], "north east west up down")
    for k, y in enumerate((4, 26)):
        p.box("cerniera_%d" % k, (13.4, y, 6.0), (14.3, y + 2, 7), AT["DARK"], ALL)
    p.box("piastra", (3.2, 14.6, 6.1), (6.0, 16, 6.5), AT["YELLOW"], ALL), p.box("piastra_b", (3.2, 16, 6.1), (6.0, 17.2, 6.5), AT["YELLOW"], ALL), p.box("toppa", (4.4, 15.2, 6.0), (4.9, 16, 6.1), AT["DARK"], "north")
    p.box("chiave", (4.45, 15.35, 4.4), (4.85, 15.75, 6.0), AT["ALU"], ALL), p.box("anello", (4.0, 14.3, 4.2), (5.3, 15.6, 4.5), AT["ALU"], ALL), p.box("nastro", (4.4, 11.8, 4.25), (4.9, 14.3, 4.45), AT["RED"], ALL)
    scritto(p, "targhetta", 7.4, 11.8, 21.6, 23.2, 6.1, (17, 14, 29, 18), 0.2, AT["YELLOW"], W=W3)
    p.write()
    p = Piece("cassaforte_muro", M, W3, ao=False)
    slab(p, "nicchia", (2.6, 3.6, 13.6), (13.4, 13.4, 16), AT["GREY"], ALL), slab(p, "porta", (3.6, 4.6, 12.9), (12.4, 12.4, 13.6), AT["STEEL"], "north east west up down")
    p.box("disco", (8.4, 7.2, 12.4), (11.2, 10, 12.9), AT["DARK"], ALL), p.box("disco_b", (9.2, 8, 12.1), (10.4, 9.2, 12.4), AT["ALU"], ALL), p.box("tacca", (9.6, 9.3, 12.35), (10, 9.9, 12.4), AT["RED"], "north")
    p.box("maniglia", (5.2, 6.6, 12.2), (5.9, 10.6, 12.7), AT["ALU"], ALL), p.box("maniglia_perno", (5.2, 8.2, 12.7), (5.9, 9, 12.9), AT["ALU"], ALL)
    # the picture that hid it, swung open on the left as one looks at it
    slab(p, "quadro", (13.7, 3, 4.4), (14.5, 14, 15.8), AT["WOOD"], ALL), p.box("tela", (13.5, 4, 5.4), (13.7, 13, 14.8), AT["PAPER"], "west", {"west": R(W3, 17 * K, 1 * K, 31 * K, 12 * K)}), p.box("retro", (14.5, 4, 5.4), (14.6, 13, 14.8), AT["BROWN"], "east")
    p.write()
    p = Piece("foto_nonno", M, W3, ao=False)
    slab(p, "cornice", (2.4, 1.2, 14.9), (13.6, 15.2, 16), AT["BROWN"], ALL), slab(p, "passepartout", (3.4, 2.2, 14.7), (12.6, 14.2, 14.9), AT["CREAM"], "north east west up down")
    p.box("fotografia", (4.0, 2.7, 14.6), (12.0, 13.7, 14.7), AT["PAPER"], "north", {"north": R(W3, 1 * K, 1 * K, 15 * K, 19 * K)})
    p.box("chiodo", (7.7, 15.2, 15.2), (8.3, 15.8, 16), AT["ALU"], ALL), p.box("rametto", (9.6, 13.4, 14.3), (13.0, 13.9, 14.6), AT["OLIVE"], ALL), p.box("foglia_a", (10.2, 13.9, 14.2), (11.4, 14.4, 14.5), AT["OLIVE"], ALL), p.box("foglia_b", (11.8, 12.9, 14.2), (13.0, 13.4, 14.5), AT["OLIVE"], ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "tiro")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    words(), words2(), words3(), words4(), words5()
    pieces()
    home()
    country()
    stands()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
