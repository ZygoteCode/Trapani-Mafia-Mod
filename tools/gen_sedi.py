#!/usr/bin/env python3
"""
What the two associations put out before their doors and what the room of the young has in it (phase 29 [AR-42, AR-46]): the two leaflets on their trestles, the crate in which animals travel to be let go, shut and open; the straw target,
the rack of the small bows with their arrows that end in a rubber cup, the rules on the wall, the cup on its stand, the board at the door of a room that was somebody else's. Every name is invented; no weapon in any of it.

    python -X utf8 tools/gen_sedi.py        the drafts in art/blockbench/bozze, then: python -X utf8 tools/blockbench_mcp.py porta sedi
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_campo import AT, M, SIDES, middle, slab, top
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW
from gen_rifatti import tondo
from gen_tiro import scritto
from gen_vendere import lettering

K, W = 8, "sedi_scritte"
draft.SIZES.update({W: (112 * K, 64 * K)})
PAPER, INK = "#F7F2E4", "#23262A"


def words():
    s = Sheet(112 * K, 64 * K, 9750)

    def dawn(d, w, h):
        """The leaflet of the hunters: the sun that comes up behind a hill, two boots."""
        d.rectangle((0, 0, w, h), fill=PAPER), d.rectangle((0, 0, w, h * 0.50), fill="#F3C98B"), d.rectangle((0, 0, w, h * 0.16), fill="#D9863C")
        cx, cy, r = w * 0.5, h * 0.42, w * 0.20
        for k in range(9):
            a = math.pi * (1 + k / 8)
            d.line((cx + math.cos(a) * r * 1.2, cy + math.sin(a) * r * 1.2, cx + math.cos(a) * r * 1.75, cy + math.sin(a) * r * 1.75), fill="#E8A13C", width=int(w * 0.022))
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill="#F2B33D")
        d.polygon([(0, h * 0.50), (0, h * 0.42), (w * 0.28, h * 0.34), (w * 0.55, h * 0.43), (w * 0.80, h * 0.36), (w, h * 0.42), (w, h * 0.50)], fill="#6E7F45")
        for x in (0.40, 0.55):  # the boots
            d.rounded_rectangle((w * x, h * 0.35, w * (x + 0.075), h * 0.47), radius=int(w * 0.015), fill="#5A3E28"), d.rounded_rectangle((w * x, h * 0.445, w * (x + 0.13), h * 0.49), radius=int(w * 0.02), fill="#5A3E28")
            d.rectangle((w * x, h * 0.35, w * (x + 0.075), h * 0.365), fill="#8A6238")
        middle(d, (0, h * 0.01, w, h * 0.15), "ALBA E STIVALI", BOLD, int(h * 0.085), "#FFFFFF"), middle(d, (0, h * 0.52, w, h * 0.60), "ASSOCIAZIONE CACCIATORI", NARROW, int(h * 0.055), "#6E4A20")
        for k, line in enumerate(("si lasciano andare i conigli", "si insegna, prima di uscire", "si puliscono i sentieri")):
            middle(d, (w * 0.04, h * (0.61 + 0.075 * k), w * 0.96, h * (0.685 + 0.075 * k)), line, NARROW, int(h * 0.052), INK)
        d.rectangle((w * 0.08, h * 0.86, w * 0.92, h * 0.955), fill="#6E7F45"), middle(d, (w * 0.08, h * 0.86, w * 0.92, h * 0.955), "Prima si impara.", BOLD, int(h * 0.06), "#FFFFFF")
        d.rectangle((0, 0, w - 1, h - 1), outline="#D9863C", width=max(4, int(w * 0.018)))
    lettering(s, 0, 0, 22 * K, 32 * K, dawn)

    def paw(d, w, h):
        """That of the others: a paw that hardly leaves a mark, a feather."""
        d.rectangle((0, 0, w, h), fill=PAPER), d.rectangle((0, 0, w, h * 0.50), fill="#CFE3D2"), d.rectangle((0, 0, w, h * 0.16), fill="#2F7A5C")
        cx, cy = w * 0.43, h * 0.375
        d.ellipse((cx - w * 0.13, cy - h * 0.035, cx + w * 0.13, cy + h * 0.095), fill="#4E8A6E")
        for dx, dy, r in ((-0.17, -0.035, 0.050), (-0.065, -0.085, 0.056), (0.065, -0.085, 0.056), (0.17, -0.035, 0.050)):
            d.ellipse((cx + w * (dx - r), cy + h * dy - w * r * 1.25, cx + w * (dx + r), cy + h * dy + w * r * 1.25), fill="#4E8A6E")
        quill = [(0.72, 0.47), (0.80, 0.36), (0.87, 0.22)]
        d.line([(w * a, h * b) for a, b in quill], fill="#3A5E4C", width=int(w * 0.018))
        d.polygon([(w * 0.755, h * 0.425), (w * 0.72, h * 0.33), (w * 0.80, h * 0.22), (w * 0.885, h * 0.195), (w * 0.89, h * 0.27), (w * 0.85, h * 0.36)], fill="#F3F7F1", outline="#3A5E4C")
        d.line([(w * a, h * b) for a, b in quill], fill="#3A5E4C", width=int(w * 0.010))
        middle(d, (0, h * 0.01, w, h * 0.15), "ZAMPA LEGGERA", BOLD, int(h * 0.085), "#FFFFFF"), middle(d, (0, h * 0.52, w, h * 0.60), "PER CHI NON HA VOCE", NARROW, int(h * 0.055), "#22543F")
        for k, line in enumerate(("si conta quello che c'è", "si segnala quello che non va", "si cammina senza fretta")):
            middle(d, (w * 0.04, h * (0.61 + 0.075 * k), w * 0.96, h * (0.685 + 0.075 * k)), line, NARROW, int(h * 0.052), INK)
        d.rectangle((w * 0.08, h * 0.86, w * 0.92, h * 0.955), fill="#2F7A5C"), middle(d, (w * 0.08, h * 0.86, w * 0.92, h * 0.955), "Si guarda e basta.", BOLD, int(h * 0.06), "#FFFFFF")
        d.rectangle((0, 0, w - 1, h - 1), outline="#2F7A5C", width=max(4, int(w * 0.018)))
    lettering(s, 24 * K, 0, 22 * K, 32 * K, paw)

    def rules(d, w, h):
        d.rectangle((0, 0, w, h), fill=PAPER), d.rectangle((0, 0, w, h * 0.17), fill="#3F86C9"), middle(d, (0, 0, w, h * 0.17), "ARCO, E BASTA", BOLD, int(h * 0.12), "#FFFFFF")
        for k, line in enumerate(("1. Frecce con la ventosa. Sempre.", "2. Si tira quando dietro non c'è nessuno.", "3. Le frecce si raccolgono tutti insieme.", "4. Chi sbaglia riprova. Chi ride, con lui.", "5. L'ultimo spegne la luce.")):
            y = h * (0.20 + 0.155 * k)
            d.rectangle((w * 0.03, y + h * 0.012, w * 0.97, y + h * 0.14), fill="#DCEAF6" if k % 2 == 0 else PAPER), middle(d, (w * 0.04, y, w * 0.96, y + h * 0.15), line, BOLD if k == 0 else NARROW, int(h * 0.09), INK)
        d.rectangle((0, 0, w - 1, h - 1), outline="#3F86C9", width=max(4, int(h * 0.018)))
    lettering(s, 48 * K, 0, 30 * K, 22 * K, rules)

    def back(d, w, h):
        """At the door of the room: whose it was is not written, whose it is now is."""
        d.rectangle((0, 0, w, h), fill="#F4F2EA"), d.rectangle((0, 0, w, h * 0.28), fill="#2B4F86"), middle(d, (0, 0, w, h * 0.28), "BENE CONFISCATO", BOLD, int(h * 0.17), "#FFFFFF")
        middle(d, (0, h * 0.29, w, h * 0.50), "RESTITUITO AI RAGAZZI", BOLD, int(h * 0.14), "#2B4F86"), middle(d, (0, h * 0.50, w, h * 0.67), "laboratorio di tiro con l'arco", NARROW, int(h * 0.12), INK)
        middle(d, (0, h * 0.68, w, h * 0.93), "La porta è aperta.", BOLD, int(h * 0.15), "#C2592E")
        d.rectangle((0, 0, w - 1, h - 1), outline="#2B4F86", width=max(4, int(h * 0.025)))
    lettering(s, 48 * K, 24 * K, 30 * K, 15 * K, back)

    def alive(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F7E9C6"), middle(d, (0, 0, w, h * 0.55), "ANIMALI VIVI", BOLD, int(h * 0.42), "#B23A30"), middle(d, (0, h * 0.5, w, h), "si apre con calma", NARROW, int(h * 0.36), INK)
    lettering(s, 48 * K, 41 * K, 13 * K, 6 * K, alive)

    def plate(d, w, h):
        d.rectangle((0, 0, w, h), fill="#D9B04C"), middle(d, (0, 0, w, h * 0.55), "SALA DEI RAGAZZI", BOLD, int(h * 0.40), "#3A2A10"), middle(d, (0, h * 0.5, w, h), "primo anno", NARROW, int(h * 0.36), "#3A2A10")
    lettering(s, 63 * K, 41 * K, 13 * K, 5 * K, plate)

    def rings(d, w, h):
        d.rectangle((0, 0, w, h), fill="#D8B66A")
        for k in range(9):  # the straw, coiled
            r = w * (0.5 - 0.055 * k)
            d.ellipse((w / 2 - r, h / 2 - r, w / 2 + r, h / 2 + r), outline="#B98F45", width=3)
        for r, c in ((0.44, "#F4F2EA"), (0.35, "#3A3E44"), (0.265, "#4A8FCB"), (0.18, "#C8433A"), (0.09, "#F2C530")):
            d.ellipse((w * (0.5 - r), h * (0.5 - r), w * (0.5 + r), h * (0.5 + r)), fill=c, outline="#5A5448", width=2)
    lettering(s, 80 * K, 0, 15 * K, 15 * K, rings)

    def leopard(d, w, h):
        d.rectangle((0, 0, w, h), fill="#D9A24E")
        for k in range(46):
            x, y, r = (k * 47 + 11) % 97 / 97 * w, (k * 61 + 23) % 89 / 89 * h, w * (0.034 + 0.012 * (k % 3))
            d.ellipse((x - r, y - r * 0.8, x + r, y + r * 0.8), outline="#3B2412", width=max(3, int(w * 0.018))), d.ellipse((x - r * 0.45, y - r * 0.4, x + r * 0.45, y + r * 0.4), fill="#A9692A")
    lettering(s, 96 * K, 0, 15 * K, 15 * K, leopard)

    def tiger(d, w, h):
        d.rectangle((0, 0, w, h), fill="#E98A2E")
        for k in range(8):
            y = h * (0.06 + 0.125 * k)
            for side in (0, 1):
                a, b = (0, w * (0.34 + 0.08 * (k % 3))) if side == 0 else (w, w * (0.66 - 0.08 * ((k + 1) % 3)))
                d.polygon([(a, y), (b, y + h * 0.035), (a, y + h * 0.065)], fill="#26201C")
    lettering(s, 96 * K, 16 * K, 15 * K, 15 * K, tiger)

    def portrait(d, w, h):
        """Him again, in oil: the sunglasses, the chain, a sunset behind."""
        d.rectangle((0, 0, w, h), fill="#C9953A"), d.rectangle((w * 0.07, h * 0.06, w * 0.93, h * 0.94), fill="#E9A06A"), d.rectangle((w * 0.07, h * 0.06, w * 0.93, h * 0.36), fill="#7D5B8C")
        d.ellipse((w * 0.62, h * 0.24, w * 0.86, h * 0.43), fill="#F6D27A"), d.polygon([(w * 0.12, h * 0.94), (w * 0.22, h * 0.70), (w * 0.78, h * 0.70), (w * 0.88, h * 0.94)], fill="#F1ECDF")
        d.rectangle((w * 0.42, h * 0.60, w * 0.58, h * 0.74), fill="#C98F68"), d.ellipse((w * 0.30, h * 0.24, w * 0.70, h * 0.68), fill="#D9A27B"), d.pieslice((w * 0.29, h * 0.20, w * 0.71, h * 0.56), 180, 360, fill="#2A211C")
        for x in (0.33, 0.52):
            d.rounded_rectangle((w * x, h * 0.41, w * (x + 0.15), h * 0.50), radius=int(w * 0.02), fill="#17191C")
        d.line((w * 0.45, h * 0.44, w * 0.54, h * 0.44), fill="#17191C", width=max(3, int(w * 0.02))), d.arc((w * 0.42, h * 0.50, w * 0.60, h * 0.62), 20, 150, fill="#7A3B30", width=max(3, int(w * 0.02)))
        d.arc((w * 0.34, h * 0.60, w * 0.66, h * 0.84), 10, 170, fill="#E9C13C", width=max(4, int(w * 0.03)))
    lettering(s, 96 * K, 32 * K, 13 * K, 16 * K, portrait)
    s.save(W)


def leaflets():
    """A trestle that stands open before a door, with a leaflet on each of its faces."""
    for name, u, frame in (("cavalletto_alba", 0, "WOOD"), ("cavalletto_zampa", 24, "GREEN_D")):
        p = Piece(name, M, W, ao=False)
        for k, x in enumerate((1.4, 13.2)):
            slab(p, "gamba_%d" % k, (x, 0, 5.4), (x + 1.4, 25.4, 6.6), AT[frame], ALL), slab(p, "gamba_b%d" % k, (x, 0, 9.4), (x + 1.4, 25.4, 10.6), AT[frame], ALL)
            p.box("catena_%d" % k, (x + 0.4, 7.4, 6.6), (x + 0.9, 7.9, 9.4), AT["ALU"], ALL)
        slab(p, "cima", (1.4, 25.4, 5.6), (14.6, 26.4, 10.4), AT[frame], ALL)
        slab(p, "tavola", (2.0, 5.6, 5.6), (14.0, 25.0, 6.2), AT["CARD"], ALL), slab(p, "tavola_b", (2.0, 5.6, 9.8), (14.0, 25.0, 10.4), AT["CARD"], ALL)
        scritto(p, "foglio", 2.5, 13.5, 6.6, 24.2, 5.46, (u, 0, u + 22, 32), 0.14, AT["PAPER"], W=W)
        # behind, the same sheet for who comes the other way
        for i, (c, e, va, vb) in enumerate(((6.6, 16, 32 - 32 * 9.4 / 17.6, 32), (16, 24.2, 0, 32 - 32 * 9.4 / 17.6))):
            from gen_interni import R
            p.box("foglio_b%d" % i, (2.5, c, 10.4), (13.5, e, 10.54), AT["PAPER"], ALL, {"south": R(W, u * K, va * K, (u + 22) * K, vb * K)})
        p.write()


def crates():
    """The crate the rabbits travel in: slats, two handles of rope, the label; and the same with its lid open and some hay left in it."""
    for name, shut in (("cassa_lancio", True), ("cassa_lancio_aperta", False)):
        p = Piece(name, M, W, ao=False)
        slab(p, "fondo", (0.6, 0, 3), (15.4, 1.0, 13.4), AT["WOOD"], ALL)
        for k in range(3):
            y = 1.4 + 3.2 * k
            p.box("asse_a%d" % k, (0.6, y, 3.0), (15.4, y + 2.4, 3.7), AT["WOOD"], ALL), p.box("asse_d%d" % k, (0.6, y, 12.7), (15.4, y + 2.4, 13.4), AT["WOOD"], ALL)
            p.box("asse_s%d" % k, (0.6, y, 3.7), (1.3, y + 2.4, 12.7), AT["WOOD"], ALL)
            if shut:
                p.box("asse_r%d" % k, (14.7, y, 3.7), (15.4, y + 2.4, 12.7), AT["WOOD"], ALL)
        for k, (x, z) in enumerate(((0.4, 2.8), (14.4, 2.8), (0.4, 12.4), (14.4, 12.4))):
            p.box("spigolo_%d" % k, (x, 0.8, z), (x + 1.2, 11.4, z + 1.2), AT["BROWN"], ALL)
        p.box("maniglia_a", (6.6, 9.2, 2.3), (9.4, 9.8, 3.0), AT["STRAW"], ALL), p.box("maniglia_b", (6.6, 9.2, 13.4), (9.4, 9.8, 14.1), AT["STRAW"], ALL)
        scritto(p, "etichetta", 3.4, 12.6, 4.4, 8.4, 2.86, (48, 41, 61, 47), 0.14, AT["PAPER"], W=W)
        if shut:
            for k in range(3):
                p.box("coperchio_%d" % k, (0.4, 11.4, 2.8 + 3.7 * k), (15.6, 12.2, 6.0 + 3.7 * k), AT["WOOD"], ALL)
            p.box("gancio", (14.9, 9.8, 7.4), (15.8, 12.4, 8.6), AT["ALU"], ALL)
        else:
            p.box("sportello", (15.4, 0.2, 3.4), (16, 1.0, 13.0), AT["WOOD"], ALL), p.box("coperchio", (0.4, 11.4, 12.6), (15.6, 12.2, 13.6), AT["WOOD"], ALL)
            p.box("coperchio_su", (0.4, 12.2, 13.2), (15.6, 16, 14.0), AT["WOOD"], ALL)
            for k, (x, z, a, b) in enumerate(((3, 5, 6, 4), (7, 7, 6, 4), (4, 9, 5, 3), (12.6, 6, 3.2, 3))):
                p.box("fieno_%d" % k, (x, 1.0, z), (x + a, 2.0 + 0.4 * (k % 3), z + b), AT["STRAW"], ALL)
        p.write()


def archery():
    """The straw target on its easel; the rack of the small bows, a bucket with the arrows and their red cups; the rules; the cup of the first year on its stand; the board at the door."""
    p = Piece("bersaglio_paglia", M, W, ao=False)
    for k, x in enumerate((2.2, 12.4)):
        slab(p, "gamba_%d" % k, (x, 0, 9.0), (x + 1.4, 28, 10.4), AT["WOOD"], ALL), p.box("piede_%d" % k, (x, 0, 3.6), (x + 1.4, 1.2, 9.0), AT["WOOD"], ALL)
    slab(p, "traversa", (2.2, 5.4, 8.8), (13.8, 6.8, 10.6), AT["WOOD"], ALL), slab(p, "traversa_su", (3.6, 25.4, 9.2), (12.4, 26.6, 10.2), AT["WOOD"], ALL), p.box("sostegno", (7.3, 0, 13.4), (8.7, 15.4, 14.8), AT["WOOD"], ALL)
    # the round of straw: a square with its corners cut, as thick as a cushion
    slab(p, "paglia", (0.8, 9.6, 6.6), (15.2, 21.6, 8.8), AT["STRAW"], ALL), slab(p, "paglia_su", (3.4, 21.6, 6.6), (12.6, 24.0, 8.8), AT["STRAW"], ALL), slab(p, "paglia_giu", (3.4, 7.2, 6.6), (12.6, 9.6, 8.8), AT["STRAW"], ALL)
    scritto(p, "cerchi", 1.2, 14.8, 8.8, 22.4, 6.42, (80, 0, 95, 15), 0.18, AT["STRAW"], W=W)
    p.write()
    p = Piece("rastrelliera_archi", M, W, ao=False)
    slab(p, "tavola", (0.8, 5.6, 14.8), (31.2, 28.4, 16), AT["WOOD"], ALL), slab(p, "mensola", (0.8, 7.4, 11.6), (31.2, 8.4, 14.8), AT["WOOD"], ALL)
    for k, c in enumerate(("RED", "BLUE", "YELLOW", "GREEN")):
        x = 3.0 + 7.2 * k + (0.6 if k > 1 else 0)
        p.box("piolo_%d" % k, (x + 0.6, 17.4, 12.6), (x + 1.6, 18.4, 14.8), AT["ALU"], ALL)
        for n, (dx, y0, y1) in enumerate(((0.0, 9.4, 13.4), (1.3, 13.0, 15.9), (1.9, 16, 20.0), (1.3, 19.9, 23.6), (0.0, 23.4, 27.4))):  # the limb of a bow, bent
            p.box("arco_%d%d" % (k, n), (x + dx, y0, 13.0), (x + dx + 1.0, y1, 14.0), AT[c if n != 2 else "DARK"], ALL)
        p.box("corda_%d" % k, (x + 0.05, 9.8, 13.3), (x + 0.3, 16, 13.6), AT["WHITE"], ALL), p.box("corda_b%d" % k, (x + 0.05, 16, 13.3), (x + 0.3, 27, 13.6), AT["WHITE"], ALL)
    tondo(p, "secchio", 26, 8.4, 4.0, 0, 8.0, AT["BLUE"], None, top("DARK"))
    for k, (x, z, h) in enumerate(((24.6, 7.4, 15.2), (26.2, 9.4, 15.8), (27.4, 7.2, 14.4), (25.2, 10.0, 14.8))):
        p.box("freccia_%d" % k, (x, 6, z), (x + 0.5, h - 1.6, z + 0.5), AT["WOOD"], ALL), p.box("ventosa_%d" % k, (x - 0.5, h - 1.6, z - 0.5), (x + 1.0, h, z + 1.0), AT["RED"], ALL)
    p.write()
    p = Piece("regole_arco", M, W, ao=False)
    slab(p, "cornice", (0.6, 4, 15), (31.4, 28, 16), AT["WOOD"], ALL), scritto(p, "foglio", 1.4, 30.6, 5, 27, 14.8, (48, 0, 78, 22), 0.2, AT["PAPER"], W=W)
    p.write()
    p = Piece("coppa_ragazzi", M, W, ao=False)
    slab(p, "colonna", (4.4, 0, 4.4), (11.6, 11.0, 11.6), AT["WHITE"], ALL), slab(p, "colonna_base", (3.6, 0, 3.6), (12.4, 1.4, 12.4), AT["GREY"], ALL), slab(p, "colonna_cima", (3.8, 11.0, 3.8), (12.2, 12.2, 12.2), AT["WHITE"], ALL)
    scritto(p, "targa", 4.9, 11.1, 5.6, 8.4, 4.26, (63, 41, 76, 46), 0.14, AT["YELLOW"], W=W)
    slab(p, "piede", (6.2, 12.2, 6.2), (9.8, 13.2, 9.8), AT["BROWN"], ALL), slab(p, "gambo", (7.4, 13.2, 7.4), (8.6, 16.0, 8.6), AT["YELLOW"], ALL), slab(p, "nodo", (6.9, 14.2, 6.9), (9.1, 15.0, 9.1), AT["YELLOW"], ALL)
    slab(p, "coppa_giu", (6.4, 16, 6.4), (9.6, 17.6, 9.6), AT["YELLOW"], ALL), slab(p, "coppa", (5.4, 17.6, 5.4), (10.6, 22.6, 10.6), AT["YELLOW"], ALL), slab(p, "orlo", (5.0, 22.6, 5.0), (11.0, 23.4, 11.0), AT["YELLOW"], ALL)
    for k, x in enumerate((3.6, 11.6)):
        p.box("manico_%d" % k, (x, 18.6, 7.5), (x + 0.8, 22.0, 8.5), AT["YELLOW"], ALL), p.box("manico_a%d" % k, (4.4 if k == 0 else 10.6, 21.2, 7.5), (5.4 if k == 0 else 11.6, 22.0, 8.5), AT["YELLOW"], ALL), p.box("manico_b%d" % k, (4.4 if k == 0 else 10.6, 18.6, 7.5), (5.4 if k == 0 else 11.6, 19.4, 8.5), AT["YELLOW"], ALL)
    p.box("fiocco", (6.6, 15.0, 6.0), (9.4, 16.0, 6.6), AT["RED"], ALL), p.box("nastro_a", (6.8, 12.4, 5.9), (7.7, 15.0, 6.2), AT["RED"], ALL), p.box("nastro_b", (8.3, 12.8, 5.9), (9.2, 15.0, 6.2), AT["RED"], ALL)
    p.write()
    # what who was there before has left: himself in plaster, with sunglasses and a chain, on a gilded column
    p = Piece("busto_gesso", M, W, ao=False)
    slab(p, "base", (2.6, 0, 2.6), (13.4, 1.6, 13.4), AT["YELLOW"], ALL), tondo(p, "colonna", 8, 8, 3.9, 1.6, 12.6, AT["WHITE"], top("WHITE")), slab(p, "capitello", (3.0, 12.6, 3.0), (13.0, 14.2, 13.0), AT["YELLOW"], ALL)
    slab(p, "piedistallo", (5.2, 14.2, 5.8), (10.8, 15.4, 10.2), AT["WHITE"], ALL)
    slab(p, "spalle", (2.4, 16, 5.4), (13.6, 19.4, 10.6), AT["PAPER"], ALL), slab(p, "petto", (3.8, 15.4, 5.0), (12.2, 18.6, 11.0), AT["PAPER"], ALL), slab(p, "bavero", (5.2, 19.4, 5.6), (10.8, 20.4, 10.4), AT["PAPER"], ALL)
    slab(p, "collo", (6.4, 20.4, 6.6), (9.6, 21.6, 9.6), AT["PAPER"], ALL), slab(p, "testa", (5.0, 21.6, 5.2), (11.0, 28.4, 11.0), AT["PAPER"], ALL), slab(p, "ciuffo", (5.4, 28.4, 5.0), (10.6, 29.6, 10.6), AT["WHITE"], ALL)
    p.box("naso", (7.5, 23.6, 4.5), (8.5, 25.4, 5.2), AT["PAPER"], ALL), p.box("baffo", (6.4, 22.9, 4.8), (9.6, 23.5, 5.2), AT["WHITE"], ALL), p.box("mento", (6.6, 21.4, 4.9), (9.4, 22.3, 5.2), AT["PAPER"], ALL)
    for k, x in enumerate((5.1, 8.5)):  # the sunglasses are real, and so is the chain, more or less
        p.box("lente_%d" % k, (x, 25.0, 4.7), (x + 2.4, 26.5, 5.1), AT["DARK"], ALL), p.box("riflesso_%d" % k, (x + 0.3, 25.9, 4.64), (x + 0.9, 26.2, 4.7), AT["WHITE"], "north")
        p.box("stanghetta_%d" % k, (4.8 if k == 0 else 10.9, 26.0, 4.8), (5.1 if k == 0 else 11.2, 26.4, 9.4), AT["DARK"], ALL), p.box("orecchio_%d" % k, (4.3 if k == 0 else 11.0, 24.0, 7.4), (5.0 if k == 0 else 11.7, 26.0, 8.8), AT["PAPER"], ALL)
    p.box("ponte", (7.5, 26.0, 4.75), (8.5, 26.4, 5.05), AT["DARK"], ALL)
    for k, (x, y) in enumerate(((5.0, 19.0), (5.8, 18.2), (6.7, 17.6), (7.6, 17.3), (8.5, 17.6), (9.4, 18.2), (10.2, 19.0))):
        p.box("catena_%d" % k, (x, y, 4.75), (x + 0.8, y + 0.7, 5.05), AT["YELLOW"], ALL)
    p.box("medaglia", (7.3, 15.9, 4.6), (8.7, 17.3, 5.0), AT["YELLOW"], ALL), p.box("crepa", (9.6, 22.0, 5.16), (9.8, 24.6, 5.2), AT["GREY"], "north")
    p.write()
    fur, stripes, oil = R(W, 96 * K, 0, 111 * K, 15 * K), R(W, 96 * K, 16 * K, 111 * K, 31 * K), R(W, 96 * K, 32 * K, 109 * K, 48 * K)
    p = Piece("poltrona_leopardo", M, W, ao=False)
    slab(p, "fondo", (1.2, 2.0, 2.0), (14.8, 6.0, 14.6), fur, ALL), slab(p, "cuscino", (3.4, 6.0, 1.6), (12.6, 8.6, 11.6), fur, ALL), slab(p, "schienale", (1.2, 6.0, 11.6), (14.8, 15.8, 15.2), fur, ALL)
    for k, x in enumerate((0.6, 12.6)):
        slab(p, "bracciolo_%d" % k, (x, 6.0, 1.8), (x + 2.8, 10.6, 12.0), fur, ALL), p.box("frangia_%d" % k, (x + 0.2, 1.0, 1.7), (x + 2.6, 2.4, 2.0), AT["YELLOW"], "north")
    for k, (x, z) in enumerate(((1.4, 2.4), (12.6, 2.4), (1.4, 12.4), (12.6, 12.4))):
        p.box("piede_%d" % k, (x, 0, z), (x + 2, 2.0, z + 2), AT["YELLOW"], SIDES)
    p.box("bordo", (3.4, 1.0, 1.8), (12.6, 2.2, 2.0), AT["YELLOW"], "north"), p.box("corona", (6.4, 15.8, 12.6), (9.6, 16.0, 14.2), AT["YELLOW"], ALL)
    p.write()
    p = Piece("tigre_ceramica", M, W, ao=False)
    slab(p, "corpo", (4.4, 1.0, 6.0), (11.6, 10.0, 14.6), stripes, ALL), slab(p, "petto", (4.8, 2.0, 3.8), (11.2, 11.0, 8.0), stripes, ALL, {"north": AT["PAPER"]})
    for k, x in enumerate((4.2, 9.2)):
        p.box("zampa_%d" % k, (x, 0, 2.6), (x + 2.6, 5.4, 5.2), stripes, ALL, {"north": AT["PAPER"]}), p.box("coscia_%d" % k, (3.6 if k == 0 else 10.4, 0, 8.4), (5.6 if k == 0 else 12.4, 5.6, 14.0), stripes, ALL)
        p.box("orecchia_%d" % k, (4.8 if k == 0 else 9.2, 15.0, 5.0), (6.8 if k == 0 else 11.2, 16.0, 6.4), AT["ORANGE"], ALL), p.box("occhio_%d" % k, (5.6 if k == 0 else 9.0, 12.6, 2.52), (7.0 if k == 0 else 10.4, 13.8, 2.6), AT["YELLOW"], "north"), p.box("pupilla_%d" % k, (6.1 if k == 0 else 9.5, 12.7, 2.46), (6.5 if k == 0 else 9.9, 13.7, 2.52), AT["DARK"], "north")
    slab(p, "testa", (4.4, 9.8, 2.6), (11.6, 15.2, 8.2), stripes, ALL), p.box("muso", (6.0, 10.0, 1.4), (10.0, 12.4, 2.6), AT["PAPER"], ALL), p.box("naso", (7.3, 11.8, 1.2), (8.7, 12.6, 1.6), AT["DARK"], ALL)
    for k, x in enumerate((6.6, 8.8)):
        p.box("zanna_%d" % k, (x, 9.2, 1.5), (x + 0.6, 10.0, 2.0), AT["WHITE"], ALL)
    p.box("coda", (11.8, 0.4, 13.0), (13.0, 1.6, 15.4), stripes, ALL), p.box("coda_su", (13.0, 0.4, 8.0), (14.2, 1.6, 15.4), stripes, ALL), p.box("collare", (4.3, 9.4, 3.2), (11.7, 10.2, 8.3), AT["RED"], ALL)
    p.write()
    p = Piece("scatolone_ritratti", M, W, ao=False)
    for name, a, b in (("davanti", (1.6, 0, 1.6), (14.4, 9.4, 2.2)), ("dietro", (1.6, 0, 13.8), (14.4, 9.4, 14.4)), ("fianco_a", (1.6, 0, 2.2), (2.2, 9.4, 13.8)), ("fianco_b", (13.8, 0, 2.2), (14.4, 9.4, 13.8))):
        p.box(name, a, b, AT["CARTON"] if "CARTON" in AT else AT["STRAW"], ALL)
    p.box("fondo", (2.2, 0.2, 2.2), (13.8, 0.8, 13.8), AT["BROWN"], "up"), p.box("aletta", (1.8, 8.6, 0.2), (14.2, 9.2, 1.6), AT["STRAW"], ALL), p.box("nastro", (7.2, 0.4, 1.5), (8.8, 9.0, 1.6), AT["BROWN"], "north")
    for k, (z, lean, x) in enumerate(((4.4, -8, 2.6), (7.4, -11, 3.6), (10.6, -6, 2.9))):
        p.box("quadro_%d" % k, (x, 0.8, z), (x + 9.6, 13.4 + k % 2 * 1.4, z + 0.8), AT["YELLOW"], ALL, {"north": oil}, turn=("x", lean, (8, 0.8, z)))
    p.write()
    p = Piece("cartello_sala", M, W, ao=False)
    for k, x in enumerate((2.6, 27.8)):
        slab(p, "palo_%d" % k, (x, 0, 7.8), (x + 1.6, 30.4, 9.4), AT["STEEL"], ALL), p.box("piede_%d" % k, (x - 0.6, 0, 4), (x + 2.2, 1.0, 13.2), AT["DARK"], ALL)
    scritto(p, "tabella", 1, 31, 14.6, 29.8, 7.0, (48, 24, 78, 39), 0.8, AT["STEEL"], W=W)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "sedi")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    words()
    leaflets(), crates(), archery()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
