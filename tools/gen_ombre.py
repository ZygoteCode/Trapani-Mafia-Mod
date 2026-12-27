#!/usr/bin/env python3
"""
What the module of the addictions puts in the town (phase 30). A tin with nothing written on it, a paper bag, a knotted handkerchief, forgotten by a bench [DD-2, DD-5]: no brand, no colour nor shape of anything real. Then the things of who
helps. Every name on them is invented, but those of the public services.

    python -X utf8 tools/gen_ombre.py        the drafts in art/blockbench/bozze, then: python -X utf8 tools/blockbench_mcp.py porta ombre
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_campo import AT, M, SIDES, middle, slab
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW
from gen_tiro import scritto
from gen_vendere import lettering

K, W = 8, "ombre_scritte"
draft.SIZES.update({W: (112 * K, 64 * K)})


def words():
    s = Sheet(112 * K, 64 * K, 30100)

    def tin(d, w, h):
        """Old tin: scratched, a dent, no word on it."""
        d.rectangle((0, 0, w, h), fill="#8F9A9C")
        for k in range(34):
            x, y, n = (k * 37 + 5) % 97 / 97 * w, (k * 59 + 13) % 89 / 89 * h, w * (0.04 + 0.05 * (k % 4))
            d.line((x, y, x + n, y + h * 0.02 * (k % 3 - 1)), fill="#A9B4B5" if k % 2 else "#76827F", width=3)
        d.ellipse((w * 0.58, h * 0.30, w * 0.82, h * 0.62), fill="#7E8A8A"), d.arc((w * 0.58, h * 0.30, w * 0.82, h * 0.62), 180, 320, fill="#C2CBCB", width=5)
        d.rectangle((0, 0, w - 1, h - 1), outline="#6A7574", width=max(4, int(w * 0.03)))
    lettering(s, 0, 0, 10 * K, 8 * K, tin)

    def paper(d, w, h):
        d.rectangle((0, 0, w, h), fill="#C9A877")
        for k in range(16):
            x, y = (k * 41 + 9) % 97 / 97 * w, (k * 67 + 3) % 89 / 89 * h
            d.line((x, y, x + w * 0.22, y + h * (0.05 + 0.03 * (k % 3)), x + w * 0.30, y - h * 0.06), fill="#B8925E" if k % 2 else "#D9BC90", width=4)
    lettering(s, 12 * K, 0, 10 * K, 10 * K, paper)

    def cloth(d, w, h):
        d.rectangle((0, 0, w, h), fill="#E9E5DA")
        for k in range(5):
            a = w * (0.06 + 0.2 * k)
            d.rectangle((a, 0, a + w * 0.055, h), fill="#7F97A8"), d.rectangle((0, a, w, a + h * 0.055), fill="#7F97A8")
        for k in range(5):
            for j in range(5):
                a, b = w * (0.06 + 0.2 * k), h * (0.06 + 0.2 * j)
                d.rectangle((a, b, a + w * 0.055, b + h * 0.055), fill="#5A7488")
    lettering(s, 24 * K, 0, 10 * K, 10 * K, cloth)

    def ribs(base, rust):
        """The side of a container: ribs from top to bottom, rust where the water stands."""
        def paint(d, w, h):
            n = 10
            for k in range(n):
                x = w * k / n
                d.rectangle((x, 0, x + w / n * 0.42, h), fill=base[0]), d.rectangle((x + w / n * 0.42, 0, x + w / n * 0.54, h), fill=base[2]), d.rectangle((x + w / n * 0.54, 0, x + w / n * 0.9, h), fill=base[1]), d.rectangle((x + w / n * 0.9, 0, x + w / n, h), fill=base[2])
            for k in range(26):
                x, y, r = (k * 53 + 7) % 97 / 97 * w, h * (0.70 + 0.30 * ((k * 31 + 5) % 23) / 23) if k % 3 else h * 0.02 * (k % 5), w * (0.012 + 0.01 * (k % 4))
                d.ellipse((x, y, x + r * 2.6, y + r * 1.6), fill=rust)
        return paint
    lettering(s, 0, 12 * K, 16 * K, 24 * K, ribs(("#A8452F", "#983C29", "#7C2F20"), "#5E3220"))
    lettering(s, 0, 38 * K, 16 * K, 10 * K, ribs(("#B24B34", "#A1412D", "#833323"), "#6A3A26"))

    def number(d, w, h):
        d.rectangle((0, 0, w, h), fill="#A8452F"), middle(d, (0, 0, w, h * 0.56), "30 271", BOLD, int(h * 0.46), "#F1ECE2"), middle(d, (0, h * 0.54, w, h), "sigillo rotto dalla dogana", NARROW, int(h * 0.26), "#F1ECE2")
    lettering(s, 18 * K, 12 * K, 18 * K, 7 * K, number)

    def crate(word, ink):
        def paint(d, w, h):
            d.rectangle((0, 0, w, h), fill="#C29A62")
            for k in range(5):
                y = h * k / 5
                d.rectangle((0, y, w, y + h * 0.19), fill=("#C79F66", "#BB9159", "#C49A60", "#B88D55", "#C09860")[k]), d.rectangle((0, y + h * 0.185, w, y + h * 0.2), fill="#7E5C34")
                for j in range(4):
                    a = w * ((k * 29 + j * 37) % 100) / 100
                    d.line((a, y + h * (0.05 + 0.03 * j), a + w * 0.2, y + h * (0.055 + 0.03 * j)), fill="#A87F4A", width=2)
            for x in (0.03, 0.89):
                d.rectangle((w * x, 0, w * (x + 0.08), h), fill="#A67C48")
                for k in range(5):
                    d.ellipse((w * (x + 0.025), h * (0.08 + 0.2 * k), w * (x + 0.05), h * (0.105 + 0.2 * k)), fill="#5A4630")
            middle(d, (w * 0.12, h * 0.20, w * 0.88, h * 0.58), word, BOLD, int(h * 0.24), ink), middle(d, (w * 0.12, h * 0.60, w * 0.88, h * 0.78), "maneggiare con calma", NARROW, int(h * 0.10), ink)
        return paint
    for k, (word, ink) in enumerate((("AGRUMI", "#8A3A1E"), ("SALE", "#2B4F78"), ("PIASTRELLE", "#3E5A3A"))):
        lettering(s, (18 + 15 * k) * K, 21 * K, 14 * K, 14 * K, crate(word, ink))

    def register(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F5F0E2"), d.line((w / 2, 0, w / 2, h), fill="#B8AE98", width=6)
        for q in (0, 1):
            for k in range(7):
                y = h * (0.14 + 0.115 * k)
                d.line((w * (0.05 + 0.5 * q), y, w * (0.45 + 0.5 * q), y), fill="#8FA0B4", width=3)
                if (k + q) % 3 != 2:
                    d.line((w * (0.07 + 0.5 * q), y - h * 0.03, w * (0.22 + 0.5 * q + 0.03 * (k % 4)), y - h * 0.035), fill="#2A3E66", width=5)
        d.ellipse((w * 0.76, h * 0.74, w * 0.90, h * 0.94), outline="#A83A34", width=6)
    lettering(s, 38 * K, 12 * K, 12 * K, 8 * K, register)
    s.save(W)


def wrappers():
    tin, paper, cloth = R(W, 0, 0, 10 * K, 8 * K), R(W, 12 * K, 0, 22 * K, 10 * K), R(W, 24 * K, 0, 34 * K, 10 * K)
    p = Piece("involucro_latta", M, W, ao=False)
    slab(p, "fondo", (5.0, 0, 5.8), (11.0, 1.7, 10.2), tin, ALL), slab(p, "coperchio", (4.8, 1.7, 5.6), (11.2, 2.5, 10.4), tin, ALL)
    p.box("elastico_su", (7.6, 2.5, 5.5), (8.3, 2.62, 10.5), AT["RED"], ALL), p.box("elastico_a", (7.6, 0, 5.46), (8.3, 2.6, 5.6), AT["RED"], ALL), p.box("elastico_b", (7.6, 0, 10.4), (8.3, 2.6, 10.54), AT["RED"], ALL)
    p.box("cerniera_a", (5.8, 1.2, 10.2), (6.8, 2.2, 10.5), AT["STEEL"], ALL), p.box("cerniera_b", (9.2, 1.2, 10.2), (10.2, 2.2, 10.5), AT["STEEL"], ALL)
    p.write()
    p = Piece("involucro_busta", M, W, ao=False)
    slab(p, "sacchetto", (5.4, 0, 6.3), (10.6, 4.6, 9.7), paper, ALL), slab(p, "pancia", (5.1, 0.3, 6.0), (10.9, 2.4, 10.0), paper, ALL), p.box("collo", (5.5, 4.6, 7.0), (10.5, 6.4, 9.0), paper, ALL)
    p.box("piega", (5.4, 5.3, 6.5), (10.6, 6.9, 7.1), paper, ALL, turn=("x", -22.5, (8, 6.9, 7.0))), p.box("piega_su", (5.45, 6.3, 6.9), (10.55, 6.9, 9.0), paper, ALL), p.box("angolo", (10.0, 5.6, 7.6), (11.3, 6.3, 8.8), paper, ALL, turn=("z", -22.5, (10.0, 5.6, 8)))
    p.write()
    p = Piece("involucro_fazzoletto", M, W, ao=False)
    slab(p, "fagotto", (5.2, 0, 5.4), (10.8, 3.0, 10.6), cloth, ALL), slab(p, "fianchi", (4.7, 0.5, 4.9), (11.3, 2.2, 11.1), cloth, ALL), slab(p, "gola", (6.6, 3.0, 6.7), (9.4, 3.6, 9.3), cloth, ALL), slab(p, "nodo", (7.2, 3.4, 7.2), (8.8, 4.6, 8.8), cloth, ALL)
    for k, (a, b, ax, deg, o) in enumerate((((4.6, 3.6, 7.5), (7.4, 4.3, 8.5), "z", -22.5, (7.4, 3.9, 8)), ((8.6, 3.6, 7.5), (11.4, 4.3, 8.5), "z", 22.5, (8.6, 3.9, 8)), ((7.5, 3.6, 4.8), (8.5, 4.3, 7.4), "x", 22.5, (8, 3.9, 7.4)), ((7.5, 3.6, 8.6), (8.5, 4.3, 11.2), "x", -22.5, (8, 3.9, 8.6)))):
        p.box("orecchia_%d" % k, a, b, cloth, ALL, turn=(ax, deg, o))
    p.write()


def customs():
    """On the quay [DD-40]: a container with its doors open, crates with what is written on them, the table where it is all put down, the box of the dog."""
    side, floor_ = R(W, 0, 12 * K, 16 * K, 36 * K), R(W, 0, 38 * K, 16 * K, 48 * K)
    p = Piece("container_aperto", M, W, ao=False)
    slab(p, "base", (2, 0, 6), (46, 2.4, 32), AT["DARK"], ALL), slab(p, "fianco_a", (2, 2.4, 6), (3.6, 40.6, 32), side, ALL), slab(p, "fianco_b", (44.4, 2.4, 6), (46, 40.6, 32), side, ALL)
    slab(p, "tetto", (2, 40.6, 6), (46, 42.6, 32), floor_, ALL), slab(p, "fondo", (3.6, 2.4, 31), (44.4, 40.6, 32), side, "north south"), slab(p, "assito", (3.6, 2.4, 6.4), (44.4, 3.0, 31), AT["WOOD"], "up north")
    for k, x in enumerate((2, 44.4)):  # the posts of the opening
        slab(p, "montante_%d" % k, (x, 2.4, 5.2), (x + 1.6, 40.6, 6.4), AT["RUBBER"], ALL)
    slab(p, "architrave", (2, 39.6, 5.2), (46, 42.0, 6.4), AT["RUBBER"], ALL)
    for k in (0, 1):  # the two leaves, swung right back along the sides
        slab(p, "anta_%d" % k, (0.3, 2.8, 4.0) if k == 0 else (46.0, 2.8, 4.0), (1.9, 39.8, 26) if k == 0 else (47.7, 39.8, 26), side, ALL)
        for q in (8.0, 15.0, 22.0):
            slab(p, "asta_%d_%d" % (k, q), (0.0 if k == 0 else 47.7, 4, q), (0.3 if k == 0 else 48.0, 38.6, q + 0.7), AT["STEEL"], ALL)
    for k, (x, y, z, w, h, d_) in enumerate(((5, 3, 20, 12, 11, 10), (18, 3, 19, 13, 12, 11), (32, 3, 21, 11, 10, 9), (6, 14, 21, 10, 9, 9), (19.4, 15, 20, 11, 9.4, 10))):  # what is in it
        slab(p, "cassa_%d" % k, (x, y, z), (x + w, y + h, z + d_), AT["CRATE"], ALL), slab(p, "reggia_%d" % k, (x + w * 0.45, y, z - 0.1), (x + w * 0.55, y + h + 0.1, z), AT["DARK"], "north")
    slab(p, "telo", (31, 13, 20.6), (44, 14, 31), AT["GREEN_D"], ALL)
    scritto(p, "numero", 13, 35, 34.4, 39.4, 5.1, (18, 12, 36, 19), 0.1, AT["RUBBER"], W=W)
    p.write()
    for k in range(3):
        face = R(W, (18 + 15 * k) * K, 21 * K, (32 + 15 * k) * K, 35 * K)
        p = Piece("cassa_banchina_%d" % k, M, W, ao=False)
        slab(p, "cassa", (1.6, 0.8, 2.2), (14.4, 12.4, 13.8), face, ALL, {"down": AT["WOOD"], "up": AT["CRATE"]})
        for q, z in enumerate((2.8, 11.6)):
            slab(p, "piede_%d" % q, (1.6, 0, z), (14.4, 0.8, z + 1.6), AT["BROWN"], ALL)
        for q, x in enumerate((1.3, 13.5)):
            for j, z in enumerate((1.9, 12.9)):
                slab(p, "spigolo_%d%d" % (q, j), (x, 0.8, z), (x + 1.2, 12.7, z + 1.2), AT["WOOD"], ALL)
        for q, x in enumerate((0.7, 14.4)):  # the ropes one lifts it by
            slab(p, "corda_%d" % q, (x, 6.4, 5.6), (x + 0.9, 7.3, 10.4), AT["STRAW"], ALL)
        p.write()
    p = Piece("tavolo_dogana", M, W, ao=False)
    slab(p, "piano", (0.6, 12.0, 1.4), (31.4, 13.0, 14.6), AT["ALU"], ALL)
    for k, x in enumerate((2.0, 28.8)):
        for j, z in enumerate((2.2, 12.6)):
            slab(p, "gamba_%d%d" % (k, j), (x, 0, z), (x + 1.2, 12.0, z + 1.2), AT["STEEL"], ALL)
        slab(p, "traversa_%d" % k, (x + 0.2, 5.0, 3.4), (x + 1.0, 5.8, 12.6), AT["STEEL"], ALL)
    slab(p, "registro", (3.4, 13.0, 4.0), (13.8, 13.7, 11.8), AT["PAPER"], ALL, {"up": R(W, 38 * K, 12 * K, 50 * K, 20 * K)}), slab(p, "copertina", (3.1, 13.0, 3.7), (14.1, 13.3, 12.1), AT["RED"], ALL)
    p.box("penna", (10.6, 13.7, 4.6), (11.0, 14.1, 9.0), AT["DARK"], ALL, turn=("y", 22.5, (10.8, 13.9, 6.8)))
    slab(p, "timbro", (16.4, 13.0, 8.2), (18.8, 13.8, 10.6), AT["DARK"], ALL), slab(p, "timbro_manico", (17.0, 13.8, 8.8), (18.2, 16.4, 10.0), AT["WOOD"], ALL), slab(p, "tampone", (19.8, 13.0, 7.4), (24.0, 13.7, 10.8), AT["BLUE"], ALL)
    for k, (x, z) in enumerate(((17.0, 3.0), (19.2, 4.0), (21.6, 2.8), (23.4, 4.4))):  # seals
        slab(p, "sigillo_%d" % k, (x, 13.0, z), (x + 1.5, 13.6, z + 1.5), AT["RED"] if k % 2 else AT["YELLOW"], ALL)
    slab(p, "torcia", (25.6, 13.0, 3.2), (27.4, 14.8, 9.4), AT["DARK"], ALL), slab(p, "torcia_vetro", (25.4, 12.98, 2.4), (27.6, 15.0, 3.2), AT["LAMP"], ALL), slab(p, "bicchiere", (27.6, 13.0, 11.2), (29.4, 15.4, 13.0), AT["WHITE"], ALL)
    p.write()
    p = Piece("trasportino", M, W, ao=False)
    slab(p, "fondo", (1.4, 0, 1.6), (14.6, 1.6, 15.0), AT["GREY"], ALL), slab(p, "tetto", (1.4, 12.6, 1.6), (14.6, 14.2, 15.0), AT["ALU"], ALL), slab(p, "dietro", (1.4, 1.6, 14.0), (14.6, 12.6, 15.0), AT["ALU"], ALL)
    for k, x in enumerate((1.4, 13.6)):
        slab(p, "fianco_%d" % k, (x, 1.6, 2.4), (x + 1.0, 12.6, 14.0), AT["ALU"], ALL)
        for j in range(3):
            slab(p, "feritoia_%d_%d" % (k, j), (x - 0.06 if k == 0 else x + 1.0, 8.4 + 1.3 * j, 5.0), (x if k == 0 else x + 1.06, 9.1 + 1.3 * j, 11.4), AT["DARK"], ALL)
    for k in range(6):  # the door of wire, half open
        p.box("ferro_%d" % k, (1.6 + 2.2 * k, 1.6, 1.6), (2.0 + 2.2 * k, 12.6, 2.0), AT["STEEL"], ALL, turn=("y", 22.5, (1.6, 7, 1.8)))
    for k, y in enumerate((2.2, 7.0, 11.8)):
        p.box("ferro_o_%d" % k, (1.6, y, 1.5), (13.4, y + 0.4, 2.1), AT["STEEL"], ALL, turn=("y", 22.5, (1.6, 7, 1.8)))
    slab(p, "coperta", (2.8, 1.6, 4.0), (13.2, 2.6, 13.6), AT["BLANKET"], ALL), slab(p, "maniglia", (5.4, 14.2, 7.6), (10.6, 15.2, 8.8), AT["DARK"], ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "ombre")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    words()
    wrappers(), customs()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
