#!/usr/bin/env python3
"""
What stands in the training ground of phase 28 [FA-23, FA-41...FA-47], an invented place in the country: the sheet of paper one aims at, the plywood shape of a vehicle that is no vehicle and the painted drums, standing and fallen; the
bench with its cushion, the numbers of the lanes, the rules on the wall, the sign that says what a red flag means, the painted tyres along the track, the cabinet of the teaching material, the pan for the old oil; and for the days of the exercise the sheet of those of the fields and the board of the road that is shut. No emblem, no make, no
measure of anything real. The colours are those of the camp (gen_campo).

    python -X utf8 tools/gen_poligono.py        the drafts in art/blockbench/bozze, then: python -X utf8 tools/blockbench_mcp.py porta poligono
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_campo import AT, K, M, SIDES, deep, lettered, middle, slab, top
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW
from gen_rifatti import tondo
from gen_vendere import lettering

W, W2 = "poligono_scritte", "ventomuto_scritte"
draft.SIZES.update({W: (128 * K, 64 * K), W2: (128 * K, 64 * K)})
PAPER, INK, RED, PLY, PLY_DARK, SAGE = "#F3EFE2", "#1E2124", "#C2392E", "#C9A46C", "#A98552", "#7C8A66"


def words():
    s = Sheet(128 * K, 64 * K, 9720)

    def rings(d, w, h):
        """A sheet with its circles, the middle dark."""
        d.rectangle((0, 0, w, h), fill=PAPER)
        cx, cy, r = w / 2, h * 0.47, w * 0.44
        for k in range(8):
            a = r * (1 - k / 8)
            d.ellipse((cx - a, cy - a, cx + a, cy + a), fill=INK if k >= 4 else PAPER, outline=PAPER if k >= 4 else INK, width=max(2, int(w * 0.007)))
        d.ellipse((cx - r / 14, cy - r / 14, cx + r / 14, cy + r / 14), fill=PAPER)
        for n in range(1, 5):
            middle(d, (cx - r * (1 - (n - 1) / 8) + 2, cy - r * 0.07, cx - r * (1 - n / 8), cy + r * 0.07), str(n), NARROW, int(r * 0.13), INK)
        d.rectangle((0, 0, w - 1, h - 1), outline="#B8B09A", width=3)
        middle(d, (0, h * 0.925, w, h * 0.995), "FOGLIO DI PROVA", NARROW, int(h * 0.05), INK)
    lettering(s, 0, 0, 14 * K, 15 * K, rings)

    def warn(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F2F0E8"), d.rectangle((0, 0, w, h * 0.30), fill=RED)
        middle(d, (0, 0, w, h * 0.30), "POLIGONO", BOLD, int(h * 0.24), "#FFFFFF")
        d.line((w * 0.12, h * 0.40, w * 0.12, h * 0.92), fill=INK, width=int(w * 0.022)), d.polygon([(w * 0.13, h * 0.41), (w * 0.34, h * 0.48), (w * 0.13, h * 0.58)], fill=RED)
        for k, line in enumerate(("BANDIERA ROSSA:", "NON SI ENTRA.", "Si aspetta che cali.")):
            middle(d, (w * 0.34, h * (0.36 + 0.19 * k), w * 0.99, h * (0.54 + 0.19 * k)), line, BOLD if k < 2 else NARROW, int(h * 0.14), INK)
        d.rectangle((0, 0, w - 1, h - 1), outline=RED, width=max(3, int(w * 0.018)))
    lettering(s, 15 * K, 0, 15 * K, 11 * K, warn)

    def rules(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F4F2EA"), d.rectangle((0, 0, w, h * 0.13), fill="#3E5A44")
        middle(d, (0, 0, w, h * 0.13), "REGOLE DEL POLIGONO", BOLD, int(h * 0.085), "#FFFFFF")
        for k, line in enumerate(("1. Comanda chi dirige, e basta una parola.", "2. Nessuno oltre la linea, mai.", "3. Bandiera rossa su: fermi tutti fuori.", "4. Si punta solo il foglio di carta.", "5. Non si è sicuri? Si alza la mano.", "6. Finito, si riconsegna tutto.")):
            y = h * (0.17 + 0.135 * k)
            d.rectangle((w * 0.03, y + h * 0.012, w * 0.97, y + h * 0.118), fill="#E7E9DC" if k % 2 == 0 else "#F4F2EA")
            middle(d, (w * 0.04, y, w * 0.96, y + h * 0.13), line, BOLD if k == 0 else NARROW, int(h * 0.072), INK)
        d.rectangle((0, 0, w - 1, h - 1), outline="#3E5A44", width=max(3, int(w * 0.01)))
    lettering(s, 66 * K, 0, 31 * K, 27 * K, rules)
    for k in range(6):
        def number(d, w, h, k=k):
            d.rectangle((0, 0, w, h), fill="#F4F2EA"), d.rectangle((0, 0, w - 1, h - 1), outline=INK, width=int(w * 0.05)), middle(d, (0, 0, w, h * 0.96), str(k + 1), BOLD, int(h * 0.86), INK)
        lettering(s, (66 + 10 * k) * K, 28 * K, 9 * K, 9 * K, number)

    def label(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F4F2EA"), middle(d, (0, 0, w, h * 0.55), "MATERIALE", BOLD, int(h * 0.42), INK), middle(d, (0, h * 0.45, w, h), "DIDATTICO", BOLD, int(h * 0.42), INK)
    lettering(s, 32 * K, 0, 11 * K, 5 * K, label)

    def shape(d, w, h):
        """The front board: a box on wheels as a child would draw it, and a red disc in the middle of it."""
        for k in range(16):  # the grain and the joints of three boards
            d.rectangle((0, h * k / 16, w, h * (k + 1) / 16 + 1), fill=PLY if k % 3 else "#C29C63")
        for k in (1, 2, 3):
            d.line((w * k / 4, 0, w * k / 4, h), fill=PLY_DARK, width=4)
        body = [(0.05, 0.80), (0.05, 0.46), (0.14, 0.40), (0.26, 0.16), (0.76, 0.16), (0.80, 0.40), (0.95, 0.46), (0.95, 0.80)]
        d.polygon([(w * a, h * b) for a, b in body], fill=SAGE), d.line([(w * a, h * b) for a, b in [*body, body[0]]], fill=INK, width=8, joint="curve")
        for a in (0.20, 0.50, 0.80):
            d.ellipse((w * a - h * 0.14, h * 0.68, w * a + h * 0.14, h * 0.96), fill=INK), d.ellipse((w * a - h * 0.06, h * 0.76, w * a + h * 0.06, h * 0.88), fill=PLY)
        d.ellipse((w * 0.5 - h * 0.20, h * 0.22, w * 0.5 + h * 0.20, h * 0.62), fill="#F4F2EA", outline=INK, width=6), d.ellipse((w * 0.5 - h * 0.10, h * 0.32, w * 0.5 + h * 0.10, h * 0.52), fill=RED)
        middle(d, (w * 0.02, h * 0.02, w * 0.26, h * 0.13), "SAGOMA DI PROVA", NARROW, int(h * 0.09), INK)
    lettering(s, 0, 16 * K, 64 * K, 40 * K, shape)

    def plaque(d, w, h):
        d.rectangle((0, 0, w, h), fill="#EFEBE0"), d.rectangle((int(w * 0.012), int(h * 0.08), int(w * 0.988), int(h * 0.92)), outline="#6B6152", width=4)
        middle(d, (0, h * 0.10, w, h * 0.44), "AREA ADDESTRATIVA", NARROW, int(h * 0.27), "#4A4338"), middle(d, (0, h * 0.42, w, h * 0.92), "TERREQUIETE", BOLD, int(h * 0.42), "#2E2A24")
    lettering(s, 66 * K, 40 * K, 48 * K, 12 * K, plaque)
    s.save(W)


def words2():
    """What is written on the days of the exercise (phase 28 [FA-48]): the sheet of those of the fields, the yellow board that says the road is shut."""
    s = Sheet(128 * K, 64 * K, 9721)

    def sheet(d, w, h):
        for k in range(24):  # an old bed sheet, with its creases
            d.rectangle((w * k / 24, 0, w * (k + 1) / 24 + 1, h), fill=("#EFE9DA", "#F6F1E4", "#EAE3D2", "#F3EEE0")[k * 7 % 4])
        for k in range(1, 4):
            d.line((0, h * k / 4, w, h * (k / 4 + 0.01)), fill="#DDD5C2", width=3)
        middle(d, (w * 0.02, h * 0.02, w * 0.74, h * 0.66), "E LE FAVE?", BOLD, int(h * 0.38), "#2F6B3A")
        # a pod, with its beans showing
        pod = [(0.77, 0.52), (0.80, 0.30), (0.88, 0.14), (0.97, 0.08), (0.975, 0.16), (0.93, 0.36), (0.86, 0.54), (0.79, 0.60)]
        d.polygon([(w * a, h * b) for a, b in pod], fill="#5E9A4A"), d.line([(w * a, h * b) for a, b in [*pod, pod[0]]], fill="#2F6B3A", width=7, joint="curve")
        for a, b in ((0.815, 0.46), (0.86, 0.34), (0.915, 0.22)):
            d.ellipse((w * a - h * 0.05, h * b - h * 0.07, w * a + h * 0.05, h * b + h * 0.07), fill="#BFDB8F", outline="#2F6B3A", width=4)
        middle(d, (w * 0.02, h * 0.68, w * 0.98, h * 0.94), "COOPERATIVA VOMERE STORTO", NARROW, int(h * 0.19), "#B23A30")
    lettering(s, 0, 0, 62 * K, 29 * K, sheet)

    def shut(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F2C530"), d.rectangle((int(w * 0.02), int(h * 0.03), int(w * 0.98), int(h * 0.97)), outline=INK, width=max(4, int(w * 0.02)))
        middle(d, (0, h * 0.05, w, h * 0.30), "ESERCITAZIONE", BOLD, int(h * 0.17), INK), middle(d, (0, h * 0.27, w, h * 0.55), "VENTOMUTO", BOLD, int(h * 0.24), INK)
        d.rectangle((w * 0.06, h * 0.58, w * 0.94, h * 0.90), fill=INK), middle(d, (w * 0.06, h * 0.58, w * 0.94, h * 0.75), "VIA SALEMI CHIUSA", BOLD, int(h * 0.13), "#F2C530"), middle(d, (w * 0.06, h * 0.73, w * 0.94, h * 0.90), "secondo ordinanza", NARROW, int(h * 0.12), "#F2C530")
    lettering(s, 64 * K, 0, 30 * K, 24 * K, shut)

    def screen(d, w, h):
        """What the simulator shows: the horizon, the sea in squares, three rings one beyond the other, a few figures."""
        d.rectangle((0, 0, w, h), fill="#0E2233"), d.rectangle((0, h * 0.52, w, h), fill="#0A1A24")
        for k in range(1, 7):
            y = h * (0.52 + 0.48 * (k / 6) ** 2)
            d.line((0, y, w, y), fill="#1F6B5E", width=2)
        for k in range(-6, 7):
            d.line((w * (0.5 + 0.03 * k), h * 0.52, w * (0.5 + 0.26 * k), h), fill="#1F6B5E", width=2)
        d.line((0, h * 0.52, w, h * 0.52), fill="#7FE0B8", width=3)
        for cx, cy, r, c in ((0.62, 0.30, 0.05, "#5E8F86"), (0.55, 0.36, 0.09, "#9FC7B8"), (0.44, 0.44, 0.17, "#F2A03C")):
            d.ellipse((w * cx - h * r, h * cy - h * r, w * cx + h * r, h * cy + h * r), outline=c, width=max(3, int(h * r * 0.12)))
        d.line((w * 0.44, h * 0.50, w * 0.48, h * 0.50), fill="#F4F1E6", width=3), d.line((w * 0.52, h * 0.50, w * 0.56, h * 0.50), fill="#F4F1E6", width=3)
        middle(d, (w * 0.02, h * 0.03, w * 0.26, h * 0.15), "MOTORE 6", NARROW, int(h * 0.09), "#7FE0B8"), middle(d, (w * 0.74, h * 0.03, w * 0.98, h * 0.15), "QUOTA 220", NARROW, int(h * 0.09), "#7FE0B8")
    lettering(s, 0, 32 * K, 28 * K, 16 * K, screen)

    def name(d, w, h):
        d.rectangle((0, 0, w, h), fill="#E8762C"), middle(d, (0, 0, w, h * 0.96), "SIMULATORE", BOLD, int(h * 0.8), "#FFFFFF")
    lettering(s, 32 * K, 32 * K, 30 * K, 5 * K, name)
    s.save(W2)


def fields():
    """The sheet of the co-operative between two canes, four blocks wide; the board on its trestle."""
    p = Piece("striscione_fave", M, W2, ao=False)
    for k, x in enumerate((0.4, 62.2)):
        slab(p, "canna_%d" % k, (x, 0, 7.4), (x + 1.4, 46, 8.8), AT["STRAW"], ALL)
        for n, y in enumerate((9, 21, 33)):
            p.box("nodo_%d%d" % (k, n), (x - 0.2, y, 7.2), (x + 1.6, y + 0.7, 9.0), AT["WOOD"], ALL)
    lettered(p, "lenzuolo", 1.0, 63.0, 15.6, 44.6, 7.0, (W2, 0, 0, 62, 29), 0.3, AT["PAPER"])
    p.write()
    p = Piece("cartello_ventomuto", M, W2, ao=False)
    for k, x in enumerate((2.2, 28.2)):
        slab(p, "gamba_%d" % k, (x, 0, 8.4), (x + 1.6, 27, 9.6), AT["STEEL"], ALL), p.box("piede_%d" % k, (x - 0.4, 0, 3), (x + 2, 1.2, 15), AT["DARK"], ALL), p.box("zavorra_%d" % k, (x - 1.2, 1.2, 10), (x + 2.8, 3.8, 14.6), AT["STRAW"], ALL)
    slab(p, "traversa", (2.2, 5, 8.6), (29.8, 6.2, 9.4), AT["STEEL"]), lettered(p, "tabella", 1, 31, 7, 31, 7.8, (W2, 64, 0, 94, 24), 0.6, AT["STEEL"])
    p.box("lampada", (13, 31, 7.2), (16, 32, 9.4), AT["ORANGE"], ALL), p.box("lampada_b", (16, 31, 7.2), (19, 32, 9.4), AT["ORANGE"], ALL)
    p.write()


def simulator():
    """The cabin of who learns to fly without leaving the ground (phase 28 [FA-49]): a step, a shell open on one side with a seat and a stick in it, a screen as wide as one's arms, a fan that turns nothing."""
    p = Piece("simulatore_volo", M, W2, ao=False)
    slab(p, "pedana", (0.5, 0, 1), (31.5, 2.2, 31.5), AT["GREY"], ALL), slab(p, "gradino", (10, 0, 0), (22, 1.1, 1), AT["DARK"], ALL)
    # the back, that holds the screen; the two sides, lower towards who gets in; the roof
    slab(p, "fondo", (1, 2.2, 27.4), (31, 37, 30.4), AT["WHITE"], ALL)
    for n, (x, out) in enumerate(((1, "west"), (29.6, "east"))):
        slab(p, "fianco_%d" % n, (x, 2.2, 15), (x + 1.4, 37, 27.4), AT["WHITE"], ALL), slab(p, "fianco_basso_%d" % n, (x, 2.2, 5), (x + 1.4, 17, 15), AT["WHITE"], ALL)
        a = x - 0.12 if n == 0 else x + 1.4
        p.box("banda_%d" % n, (a, 12, 5), (a + 0.12, 15, 16), AT["ORANGE"], out), p.box("banda_a%d" % n, (a, 12, 16), (a + 0.12, 15, 30), AT["ORANGE"], out)
        p.box("tubo_%d" % n, (x + 0.2, 17, 13.8), (x + 1.2, 32, 14.8), AT["ALU"], SIDES), p.box("tubo_a%d" % n, (x + 0.2, 32, 13.8), (x + 1.2, 37, 14.8), AT["ALU"], SIDES)
    slab(p, "tetto", (0.4, 37, 12), (31.6, 38.6, 31), AT["ORANGE"], ALL)
    lettered(p, "nome", 1, 31, 38.8, 43.8, 20.6, (W2, 32, 32, 62, 37), 0.8, AT["ORANGE"])
    lettered(p, "schermo", 2.6, 29.4, 17.6, 33.4, 26.9, (W2, 0, 32, 28, 48), 0.5, AT["DARK"])
    # the desk under it with its switches, the seat, the stick, the lever
    slab(p, "banco", (2.4, 2.2, 21.6), (29.6, 15.4, 27.4), AT["DARK"], ALL)
    for k in range(6):
        p.box("spia_%d" % k, (5 + 4 * k, 15.4, 23 + (k % 2) * 1.6), (6.2 + 4 * k, 15.9, 24.2 + (k % 2) * 1.6), AT[("GREEN", "YELLOW", "RED", "WHITE", "GREEN", "ORANGE")[k]], ALL)
    p.box("sedile", (11, 2.2, 7), (16, 8, 15), AT["BLUE"], ALL), p.box("sedile_b", (16, 2.2, 7), (21, 8, 15), AT["BLUE"], ALL)
    slab(p, "schienale", (11, 8, 5.4), (21, 23, 7.4), AT["BLUE"], ALL), p.box("cinghia_a", (12.6, 9, 7.4), (13.8, 15.8, 7.6), AT["RED"], "south"), p.box("cinghia_b", (18.2, 9, 7.4), (19.4, 15.8, 7.6), AT["RED"], "south")
    p.box("barra", (15.4, 2.2, 17.4), (16, 12.6, 18.4), AT["DARK"], ALL), p.box("barra_b", (16, 2.2, 17.4), (16.6, 12.6, 18.4), AT["DARK"], ALL), p.box("pomello", (15, 12.6, 17), (16, 15, 18.8), AT["ORANGE"], ALL), p.box("pomello_b", (16, 12.6, 17), (17, 15, 18.8), AT["ORANGE"], ALL)
    p.box("manetta", (23.4, 2.2, 13), (24.8, 9.6, 14.2), AT["DARK"], ALL), p.box("manetta_su", (23, 9.6, 12.8), (25.2, 11, 14.4), AT["YELLOW"], ALL)
    deep(p, 2)


def leaf():
    """A step of the leaf that shuts the gate of a yard at night (phase 28 [FA-5]): as many of them as one needs side by side, with no seam; green bars, two rails, a wheel in its groove."""
    p = Piece("anta_caserma", M, ao=False)
    slab(p, "guida", (0, 0, 7.4), (16, 0.6, 9.4), AT["STEEL"], ALL)
    for name, y, h in (("sotto", 1.6, 2.2), ("sopra", 26.4, 1.8)):
        slab(p, "traverso_" + name, (0, y, 7.6), (16, y + h, 9.2), AT["GREEN_D"], "north south up down")
    for k in range(4):
        x = 1.2 + 4 * k
        slab(p, "sbarra_%d" % k, (x, 3.8, 7.8), (x + 1.4, 26.4, 9.0), AT["GREEN_D"], SIDES), p.box("punta_%d" % k, (x, 28.2, 7.8), (x + 1.4, 30.4, 9.0), AT["GREEN_D"], ALL)
    slab(p, "piatto", (0, 14.2, 7.5), (16, 15.8, 7.8), AT["GREEN_D"], "north up down"), slab(p, "piatto_dietro", (0, 14.2, 9.0), (16, 15.8, 9.3), AT["GREEN_D"], "south up down")
    p.box("ruota", (7, 0.3, 7.7), (9, 2.2, 9.1), AT["DARK"], ALL)
    p.write()


def paper():
    """The frame of the paper target: two laths in the ground, the card, the sheet with its circles."""
    p = Piece("bersaglio_carta", M, W, ao=False)
    for k, x in enumerate((0.8, 13.8)):
        slab(p, "listello_%d" % k, (x, 0, 7.4), (x + 1.4, 30, 8.8), AT["WOOD"], ALL), p.box("piede_%d" % k, (x - 0.3, 0, 4), (x + 1.7, 1, 12.4), AT["WOOD"], ALL)
    slab(p, "traverso", (0.8, 12.2, 7.2), (15.2, 13.2, 7.4), AT["WOOD"]), slab(p, "traverso_su", (0.8, 29.4, 7.2), (15.2, 30.4, 8.8), AT["WOOD"])
    slab(p, "cartone", (0.8, 13.2, 7.0), (15.2, 29.4, 7.4), AT["CARD"])
    lettered(p, "foglio", 1.2, 14.8, 14.0, 28.8, 6.86, (W, 0, 0, 14, 15), 0.12, AT["PAPER"])
    for k, (x, y) in enumerate(((1.6, 28), (13.8, 28), (1.6, 14.4), (13.8, 14.4))):
        p.box("puntina_%d" % k, (x, y, 6.7), (x + 0.6, y + 0.6, 6.9), AT["RED"], ALL)
    p.write()


def vehicle():
    """The plywood shape of something on wheels, four blocks wide, held up by three props; and the same face up on the ground."""
    p = Piece("sagoma_veicolo", M, W, ao=False)
    lettered(p, "faccia", 0, 64, 2, 42, 7.6, (W, 0, 16, 64, 56), 0.5, AT["CARD"])
    for k, x in enumerate((6, 31, 56)):
        slab(p, "montante_%d" % k, (x, 0, 8.1), (x + 2, 40, 9.7), AT["WOOD"], ALL)
        p.box("piede_%d" % k, (x, 0, 2.4), (x + 2, 1.2, 8.1), AT["WOOD"], ALL), p.box("puntone_%d" % k, (x + 0.3, 1.0, 12.4), (x + 1.7, 14.6, 13.8), AT["WOOD"], ALL, turn=("x", -22.5, (x + 1, 1, 13.4)))
        p.box("sacco_%d" % k, (x - 2.6, 0, 11.2), (x + 4.6, 2.8, 15.4), AT["STRAW"], ALL)
    p.write()
    p = Piece("sagoma_veicolo_giu", M, W, ao=False)
    # on its back: the picture looks up, the feet towards who looks; the edges of its boards where the cells end
    for i in range(4):
        for j, (z0, z1) in enumerate(((0.6, 16), (16, 32), (32, 40.6))):
            u0, v0, v1 = 48 - 16 * i, 56 - (z1 - 0.6), 56 - (z0 - 0.6)
            p.box("faccia_%d%d" % (i, j), (16 * i, 1.6, z0), (16 * i + 16, 2.1, z1), AT["CARD"], ALL if j in (0, 2) or i in (0, 3) else "up down", {"up": R(W, u0 * K, v0 * K, (u0 + 16) * K, v1 * K)}, flip="up", spin="up")
    for k, x in enumerate((6, 31, 56)):
        slab(p, "montante_%d" % k, (x, 0, 0.6), (x + 2, 1.6, 41), AT["WOOD"], ALL), p.box("piede_%d" % k, (x, 0.4, 0), (x + 2, 6.4, 0.6), AT["WOOD"], ALL)
    deep(p, 3)


def drum(p, name, cx, cz, y, paint, high=14.4):
    r = 6.6
    band = AT["WHITE"]
    tondo(p, name + "_a", cx, cz, r, y, y + high * 0.33, AT[paint], None, top("DARK")), tondo(p, name + "_b", cx, cz, r + 0.02, y + high * 0.33, y + high * 0.67, band), tondo(p, name + "_c", cx, cz, r, y + high * 0.67, y + high, AT[paint], top("STEEL"))
    tondo(p, name + "_orlo", cx, cz, r + 0.35, y + high - 0.7, y + high + 0.1, AT["DARK"])
    p.box(name + "_tappo", (cx + 2, y + high + 0.02, cz - 3.6), (cx + 4, y + high + 0.7, cz - 1.6), AT["DARK"], ALL)


def lying(p, name, x0, y, cz, paint, long=14.4, r=6.4):
    """A drum on its side, along x."""
    for n in range(4):
        half = r * math.tan(math.pi / 8)
        for k, (a, b, c) in enumerate(((0, 0.33, paint), (0.33, 0.67, "WHITE"), (0.67, 1, paint))):
            p.box("%s_%d%d" % (name, n, k), (x0 + long * a, y - r, cz - half), (x0 + long * b, y + r, cz + half), AT[c], "north south up down" + (" west" if k == 0 else " east" if k == 2 else ""), turn=("x", 45 * n - 45, (x0, y, cz)) if n != 1 else None)
    p.box(name + "_fondo", (x0 + long, y - r * 0.5, cz - r * 0.5), (x0 + long + 0.2, y + r * 0.5, cz + r * 0.5), AT["DARK"], "east"), p.box(name + "_tappo", (x0 - 0.3, y + 1.4, cz - 1), (x0, y + 3.4, cz + 1), AT["DARK"], ALL)


def drums():
    """Two empty drums with a white band and a third on them; and the three of them tumbled."""
    p = Piece("fusti_prova", M, ao=False)
    drum(p, "sinistro", 8, 8, 0, "RED"), drum(p, "destro", 23.4, 8, 0, "RED"), drum(p, "sopra", 15.6, 8, 15.2, "ORANGE")
    p.write()
    p = Piece("fusti_prova_giu", M, ao=False)
    lying(p, "primo", 1, 6.4, 8, "RED"), lying(p, "secondo", 17, 6.4, 8.6, "ORANGE")
    p.write()


def bench():
    """The bench one aims from: a low table with a mat, a cushion of sand to rest on, a board with the sheet of the scores."""
    p = Piece("banco_tiro", M, W, ao=False)
    slab(p, "piano", (0.4, 11.4, 1.6), (31.6, 12.8, 14.4), AT["WOOD"])
    for k, (x, z) in enumerate(((1.4, 2.6), (28.8, 2.6), (1.4, 11.8), (28.8, 11.8))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.8, 11.4, z + 1.8), AT["WOOD"], SIDES)
    for k, x in enumerate((1.6, 29)):
        p.box("fianco_%d" % k, (x, 4, 4.4), (x + 1.4, 5.4, 11.8), AT["WOOD"], ALL)
    slab(p, "traverso", (3, 4.1, 7.4), (29, 5.3, 8.6), AT["WOOD"])
    slab(p, "tappeto", (2, 12.8, 2.4), (30, 13.1, 13.6), AT["GREEN_D"])
    p.box("cuscino", (12.4, 13.1, 3.0), (16, 15.8, 6.4), AT["STRAW"], ALL), p.box("cuscino_b", (16, 13.1, 3.0), (19.6, 15.8, 6.4), AT["STRAW"], ALL), p.box("cuscino_su", (13.4, 15.8, 3.6), (16, 16, 5.8), AT["STRAW"], ALL), p.box("cuscino_su_b", (16, 15.8, 3.6), (18.6, 16, 5.8), AT["STRAW"], ALL)
    p.box("tavoletta", (3, 13.1, 7), (8.4, 13.5, 13), AT["CARD"], ALL), p.box("segnapunti", (3.5, 13.5, 7.5), (7.9, 13.6, 12.5), AT["PAPER"], ALL), p.box("matita", (4, 13.6, 9.6), (7.6, 13.9, 9.9), AT["YELLOW"], ALL, turn=("y", 22.5, (5.8, 13.6, 9.7)))
    for s, x in enumerate((24, 27.2)):  # the ear muffs
        p.box("cuffia_%d" % s, (x, 13.1, 8.4), (x + 1.6, 15.6, 11.4), AT["ORANGE"], ALL)
    p.box("cuffia_arco", (24.8, 15.4, 9.6), (28, 16, 10.2), AT["DARK"], ALL)
    p.write()


def sign():
    p = Piece("cartello_poligono", M, W, ao=False)
    slab(p, "palo", (7.2, 0, 7.6), (8.8, 30.6, 9.2), AT["STEEL"], ALL)
    lettered(p, "tabella", 0.2, 15.8, 18.6, 30.0, 7.0, (W, 15, 0, 30, 11), 0.5, AT["STEEL"])
    p.write()
    p = Piece("regole_poligono", M, W, ao=False)
    slab(p, "cornice", (0.4, 2.4, 14.8), (31.6, 30, 16), AT["WOOD"]), lettered(p, "foglio", 1.0, 31.0, 3.0, 29.4, 14.6, (W, 66, 0, 97, 27), 0.2, AT["PAPER"])
    p.write()
    for k in range(6):
        p = Piece("numero_corsia_%d" % (k + 1), M, W, ao=False)
        for x in (4.4, 11):
            p.box("filo_%d" % x, (x, 11.4, 7.8), (x + 0.5, 16, 8.3), AT["DARK"], SIDES)
        p.box("tabella", (3.4, 2.4, 7.6), (12.6, 11.6, 8.4), AT["WHITE"], ALL, {s: _r(k) for s in ("north", "south")})
        p.write()


def plaque():
    """The marble on the wall of the gate, with the name of the place, that is on no map."""
    p = Piece("targa_terrequiete", M, W, ao=False)
    slab(p, "lastra", (1, 2, 15), (47, 14, 16), AT["WHITE"]), lettered(p, "scritta", 1, 47, 2, 14, 14.86, (W, 66, 40, 114, 52), 0.14, AT["WHITE"])
    for k, (x, y) in enumerate(((2.2, 3), (45, 3), (2.2, 12.2), (45, 12.2))):
        p.box("borchia_%d" % k, (x, y, 14.6), (x + 0.8, y + 0.8, 14.86), AT["YELLOW"], ALL)
    p.write()


def _r(k):
    return R(W, (66 + 10 * k) * K, 28 * K, (75 + 10 * k) * K, 37 * K)


def track():
    """Two old tyres buried by half along the track, one white and one red."""
    p = Piece("gomme_dipinte", M, ao=False)
    for n, (x, c) in enumerate(((0.2, "WHITE"), (8.0, "RED"))):
        cx, cz, r = x + 3.8, 8, 7.4
        for k, a in enumerate((0, 45, 90, 135)):  # the half ring that shows, by four boxes turned about its middle
            t = math.radians(a + 22.5)
            y, z = r * 0.82 * math.sin(t), cz + r * 0.82 * math.cos(t)
            p.box("gomma_%d%d" % (n, k), (cx - 3.0, y - 1.6, z - 2.9), (cx + 3.0, y + 1.6, z + 2.9), AT[c], ALL, turn=("x", (67.5, 22.5, -22.5, -67.5)[k], (cx, y, z)))
    p.write()


def store():
    """The grey cabinet where what one learns with is shut away, with its padlock; the pan and the can for the old oil."""
    p = Piece("armadio_didattico", M, W, ao=False)
    slab(p, "corpo", (0.4, 0.8, 4), (31.6, 31.4, 15.8), AT["GREY"]), slab(p, "zoccolo", (1, 0, 4.6), (31, 0.8, 15.4), AT["DARK"], SIDES)
    for s, (a, b) in enumerate(((0.9, 15.8), (16.2, 31.1))):
        slab(p, "anta_%d" % s, (a, 1.4, 3.5), (b, 30.8, 4), AT["STEEL"])
        for n in range(4):
            slab(p, "feritoia_%d%d" % (s, n), (a + 3.6, 25.4 + 1.1 * n, 3.36), (b - 3.6, 25.9 + 1.1 * n, 3.5), AT["DARK"], "north")
    p.box("maniglia", (14.4, 14, 2.6), (15.2, 19, 3.5), AT["DARK"], ALL), p.box("maniglia_b", (16.8, 14, 2.6), (17.6, 19, 3.5), AT["DARK"], ALL), p.box("lucchetto", (15.2, 15, 2.2), (16, 17, 3), AT["YELLOW"], ALL), p.box("lucchetto_b", (16, 15, 2.2), (16.8, 17, 3), AT["YELLOW"], ALL)
    lettered(p, "etichetta", 2.6, 13.6, 19.6, 24.6, 3.3, (W, 32, 0, 43, 5), 0.2, AT["WHITE"])
    p.write()
    p = Piece("vaschetta_olio", M, ao=False)
    slab(p, "fondo", (1.6, 0, 3), (12.4, 0.6, 13), AT["DARK"])
    for name, a, b in (("a", (1.6, 0.6, 3), (12.4, 3, 3.6)), ("b", (1.6, 0.6, 12.4), (12.4, 3, 13)), ("c", (1.6, 0.6, 3.6), (2.2, 3, 12.4)), ("d", (11.8, 0.6, 3.6), (12.4, 3, 12.4))):
        p.box("bordo_" + name, a, b, AT["DARK"], ALL)
    p.box("olio", (2.2, 1.4, 3.6), (11.8, 1.6, 12.4), AT["BROWN"], "up")
    tondo(p, "tanica", 14.2, 12.4, 1.7, 0, 5.6, AT["GREEN"], top("DARK")), p.box("beccuccio", (13.8, 5.6, 12), (14.6, 7, 12.8), AT["DARK"], ALL), p.box("straccio", (12.8, 0, 3.4), (15.8, 0.5, 8), AT["PAPER"], ALL, turn=("y", 22.5, (14, 0, 6)))
    p.write()


def pieces():
    paper(), vehicle(), drums(), bench(), sign(), plaque(), track(), store(), fields(), simulator(), leaf()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "poligono")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    words(), words2()
    pieces()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
