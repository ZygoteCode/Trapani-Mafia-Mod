#!/usr/bin/env python3
"""
What stands on the quay and on the seafront for the sky and the sea of phase 28 [FA-38, FA-39, FA-40]: the stand of the day of the air with its little jet, the table where one folds aeroplanes out of paper, the gangway of the ship with
its name, the tub of the turtle, the ruler and the crate of who checks the fish; and the smoke of the team, that the screen draws. The colours are those of the camp (gen_campo).

    python -X utf8 tools/gen_cielo.py        the drafts in art/blockbench/bozze, then: python -X utf8 tools/blockbench_mcp.py porta cielo
"""
import math
import os
import random
import shutil

from PIL import Image

import gen_architettura as draft
from blockbench_mcp import ROOT
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_campo import AT, K, M, SIDES, lettered, middle, slab, top
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW
from gen_rifatti import shade, tondo
from gen_vendere import lettering

C = "cielo_scritte"
draft.SIZES.update({C: (128 * K, 64 * K)})
CORAL, SEA, SALT, NAVY = "#E2654F", "#3FA9AE", "#F4F1E8", "#23405E"


def words():
    s = Sheet(128 * K, 64 * K, 9640)

    def swift(d, x, y, r, ink):
        """A swift seen from below, the sign of the team that does not exist."""
        d.polygon([(x - r * 1.5, y - r * 0.55), (x - r * 0.2, y - r * 0.32), (x, y - r * 0.62), (x + r * 0.2, y - r * 0.32), (x + r * 1.5, y - r * 0.55), (x + r * 0.32, y + r * 0.14), (x + r * 0.12, y + r * 0.9), (x, y + r * 0.6), (x - r * 0.12, y + r * 0.9), (x - r * 0.32, y + r * 0.14)], fill=ink)

    def cloth(d, w, h):
        d.rectangle((0, 0, w, h), fill=SEA), d.rectangle((0, h * 0.86, w, h), fill=CORAL)
        swift(d, w * 0.10, h * 0.42, h * 0.26, SALT)
        middle(d, (w * 0.20, 0, w * 0.99, h * 0.84), "IL CIELO SOPRA IL SALE", NARROW, int(h * 0.56), SALT)
    lettering(s, 0, 0, 32 * K, 9 * K, cloth)

    def banner(d, w, h):
        for k in range(24):
            f = k / 23
            d.rectangle((0, h * k / 24, w, h * (k + 1) / 24 + 1), fill=tuple(round(a + (b - a) * f) for a, b in zip((70, 150, 196), (214, 232, 236))))
        d.rectangle((0, h * 0.72, w, h * 0.80), fill=NAVY), d.rectangle((0, h * 0.80, w, h), fill=SALT)
        for k, c in enumerate((CORAL, SALT, SEA)):  # three trails that go up together
            pts = [(w * (0.18 + 0.12 * k + 0.5 * t), h * (0.70 - 0.42 * t ** 1.5)) for t in (q / 12 for q in range(13))]
            d.line(pts, fill=c, width=int(w * 0.055), joint="curve")
            swift(d, pts[-1][0] + w * 0.04, pts[-1][1] - h * 0.02, w * 0.075, NAVY)
        middle(d, (0, h * 0.03, w, h * 0.12), "GIORNATA", BOLD, int(h * 0.075), SALT), middle(d, (0, h * 0.11, w, h * 0.20), "DELL'ARIA", BOLD, int(h * 0.075), SALT)
        middle(d, (0, h * 0.80, w, h * 0.88), "Pattuglia", NARROW, int(h * 0.058), NAVY), middle(d, (0, h * 0.86, w, h * 0.95), "RONDONI DI SALE", NARROW, int(h * 0.056), CORAL)
    lettering(s, 33 * K, 0, 14 * K, 28 * K, banner)

    def paper(d, w, h):
        d.rectangle((0, 0, w, h), fill=SALT), d.rectangle((0, h * 0.82, w, h), fill=CORAL)
        d.polygon([(w * 0.03, h * 0.44), (w * 0.19, h * 0.14), (w * 0.10, h * 0.62)], fill=SEA), d.polygon([(w * 0.03, h * 0.44), (w * 0.10, h * 0.62), (w * 0.075, h * 0.72)], fill=NAVY)
        middle(d, (w * 0.21, 0, w * 0.99, h * 0.48), "AEROPLANINI DI CARTA", NARROW, int(h * 0.36), NAVY), middle(d, (w * 0.21, h * 0.40, w * 0.99, h * 0.82), "si piega, si lancia, si raccoglie", NARROW, int(h * 0.27), NAVY)
    lettering(s, 0, 10 * K, 32 * K, 9 * K, paper)

    def photo(n):
        def paint(d, w, h):
            sky = ((112, 174, 214), (232, 170, 120), (92, 134, 176))[n]
            d.rectangle((0, 0, w, h), fill=sky), d.rectangle((0, h * 0.74, w, h), fill=((58, 120, 134), (70, 84, 110), (214, 206, 188))[n])
            for k in range((3, 1, 2)[n]):
                swift(d, w * (0.3 + 0.22 * k), h * (0.32 + 0.12 * (k % 2)), w * 0.11, SALT if n != 1 else NAVY)
            d.rectangle((0, 0, w - 1, h - 1), outline=SALT, width=max(2, int(w * 0.05)))
        return paint
    for n in range(3):
        lettering(s, 9 * n * K, 20 * K, 8 * K, 6 * K, photo(n))

    def name(d, w, h):
        """The canvas of a gangway: the ship says her name to who comes aboard."""
        d.rectangle((0, 0, w, h), fill="#F2F1EC"), d.rectangle((0, 0, w, h * 0.10), fill=NAVY), d.rectangle((0, h * 0.90, w, h), fill=NAVY)
        middle(d, (0, h * 0.12, w, h * 0.88), "NAVE ZEFIRA", BOLD, int(h * 0.56), NAVY)
    lettering(s, 0, 27 * K, 32 * K, 7 * K, name)

    def turtle(d, w, h):
        d.rectangle((0, 0, w, h), fill=SEA)
        d.ellipse((w * 0.07, h * 0.22, w * 0.25, h * 0.78), fill="#7C5A34"), d.ellipse((w * 0.24, h * 0.38, w * 0.30, h * 0.60), fill="#C9A56A")
        for a, b in ((0.08, 0.10), (0.18, 0.10), (0.08, 0.76), (0.18, 0.76)):
            d.ellipse((w * a, h * b, w * (a + 0.06), h * (b + 0.16)), fill="#C9A56A")
        middle(d, (w * 0.32, 0, w * 0.99, h * 0.55), "CENTRO RECUPERO", NARROW, int(h * 0.36), SALT), middle(d, (w * 0.32, h * 0.42, w * 0.99, h), "TARTARUGHE", NARROW, int(h * 0.42), SALT)
    lettering(s, 0, 35 * K, 32 * K, 8 * K, turtle)

    def ruler(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F1D66A")
        for k in range(41):
            x = w * (0.02 + 0.96 * k / 40)
            d.line((x, 0, x, h * (0.62 if k % 10 == 0 else 0.44 if k % 5 == 0 else 0.28)), fill="#2A2E32", width=3 if k % 10 == 0 else 2)
            if k % 10 == 0 and 0 < k < 40:
                middle(d, (x - w * 0.05, h * 0.56, x + w * 0.05, h), str(k), BOLD, int(h * 0.36), "#2A2E32")
    lettering(s, 0, 44 * K, 28 * K, 4 * K, ruler)
    s.save(C)


def smoke():
    """What a trail of smoke looks like across, repeated along it: soft at its edges, with some knots."""
    rng = random.Random(77)
    w, h = 64, 32
    knots = [(rng.uniform(0, w), rng.uniform(7, h - 7), rng.uniform(5, 10), rng.uniform(0.35, 0.8)) for _ in range(26)]
    im = Image.new("RGBA", (w, h))
    for y in range(h):
        for x in range(w):
            edge = max(0.0, 1 - abs((y + 0.5) / h * 2 - 1)) ** 0.8
            puff = sum(f * max(0.0, 1 - math.hypot(min(abs(x - a), w - abs(x - a)), y - b) / r) for a, b, r, f in knots)
            v = min(1.0, edge * (0.5 + 0.55 * puff))
            g = round(255 * (0.9 + 0.1 * min(1.0, puff)))
            im.putpixel((x, y), (g, g, g, round(255 * v)))
    out = os.path.join(ROOT, "src", "features", "forze", "client", "resources", "assets", "trapani_mafia", "textures", "entity", "scia_fumo.png")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    im.save(out)


def table(p, area, colour):
    """A long table with its cloth, that says something to who stands before it."""
    sheet, u0, v0, u1, v1 = area
    back = AT[colour]
    lettered(p, "tovaglia", 0.6, 31.4, 3.4, 12.4, 1.8, area, 0.4, back)
    slab(p, "piano", (0.6, 11.8, 2.2), (31.4, 12.4, 14.2), back, "up down south east west")
    for k, (x, z) in enumerate(((1.6, 3), (29.2, 3), (1.6, 12.4), (29.2, 12.4))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.2, 11.8, z + 1.2), AT["ALU"], SIDES)


def air():
    """The stand of the day of the air: a little jet on its foot, three photographs, the leaflets, the banner that stands by itself."""
    p = Piece("banco_aria", M, C, ao=False)
    table(p, (C, 0, 0, 32, 9), "WHITE")
    y = 12.4
    p.box("base_modello", (12.6, y, 7), (19.4, y + 0.8, 11), AT["WOOD"], ALL), p.box("stelo", (15.7, y + 0.8, 8.6), (16.3, y + 6, 9.2), AT["ALU"], SIDES)
    white, coral, teal, dark = AT["WHITE"], AT["CHECK"], AT["PANE"], AT["DARK"]
    slab(p, "fusoliera", (8, y + 6, 8.1), (24, y + 7.6, 9.7), white), p.box("muso", (24, y + 6.3, 8.4), (26, y + 7.3, 9.4), dark, ALL), p.box("cabina", (19.4, y + 7.6, 8.4), (22.8, y + 8.6, 9.4), teal, ALL)
    for s, (a, b) in enumerate(((2.2, 8.1), (9.7, 15.6))):
        p.box("ala_%d" % s, (12.8, y + 6.5, a), (15.9, y + 6.9, b), white, ALL, turn=("y", 18 if s else -18, (15, y + 6.7, 8.1 if not s else 9.7))), p.box("punta_%d" % s, (12.2, y + 6.4, 2.2 if not s else 14.2), (14.2, y + 7, 3.6 if not s else 15.6), AT["RED"], ALL, turn=("y", 18 if s else -18, (15, y + 6.7, 8.1 if not s else 9.7)))
        p.box("coda_%d" % s, (8, y + 7.4, 8 if not s else 9.2), (10.2, y + 10.8, 8.4 if not s else 9.6), AT["RED"], ALL, turn=("x", -24 if not s else 24, (9, y + 7.4, 8.9)))
    for n in range(3):
        u, x = 9 * n, 2.2 + 4.4 * (n % 2)
        p.box("foto_%d" % n, (2.2 + 4.4 * (n % 2), y + 0.02 * (n + 1), 3.4 + 4.2 * (n // 2)), (6.2 + 4.4 * (n % 2), y + 0.14 + 0.02 * n, 6.6 + 4.2 * (n // 2)), AT["PAPER"], ALL, {"up": R(C, u * K, 20 * K, (u + 8) * K, 26 * K)}, turn=("y", (-8, 6, 12)[n], (x + 2, y, 5)))
    for k in range(3):
        p.box("volantini_%d" % k, (25 + 0.2 * k, y + 0.4 * k, 4.4), (29.6 + 0.2 * k, y + 0.4 + 0.4 * k, 10.8), AT["PAPER"], ALL, turn=("y", 5 * k - 6, (27, y, 7.6)))
    p.box("base_rollup", (33, 0, 5.6), (47.4, 1.6, 10.4), AT["ALU"], ALL), p.box("asta_rollup", (39.8, 1.6, 8.6), (40.6, 16, 9.2), dark, SIDES), p.box("asta_rollup_su", (39.8, 16, 8.6), (40.6, 29.6, 9.2), dark, SIDES + " up")
    lettered(p, "rollup", 33.2, 47.2, 1.6, 29.6, 7.8, (C, 33, 0, 47, 28), 0.4, white), p.box("testa_rollup", (33, 29.6, 7.6), (47.4, 30.4, 8.4), AT["ALU"], ALL)
    p.write()


def folded(p, name, x, y, z, colour, turn):
    """A paper aeroplane on a table: two wings and the keel between them."""
    at = ("y", turn, (x + 1.4, y, z + 2.2))
    p.box(name + "_a", (x, y + 0.9, z + 0.4), (x + 1.3, y + 1.05, z + 4.4), AT[colour], ALL, turn=at), p.box(name + "_b", (x + 1.5, y + 0.9, z + 0.4), (x + 2.8, y + 1.05, z + 4.4), AT[colour], ALL, turn=at)
    p.box(name + "_c", (x + 1.3, y, z), (x + 1.5, y + 1, z + 4.4), AT["PAPER"], ALL, turn=at)


def paper():
    """Coloured sheets, some aeroplanes already folded, a tin of pencils, the one that will never fly."""
    p = Piece("tavolo_aeroplanini", M, C, ao=False)
    table(p, (C, 0, 10, 32, 19), "PAPER")
    y = 12.4
    for n, c in enumerate(("PAPER", "TENT", "CHECK", "YELLOW")):
        p.box("fogli_%d" % n, (2.4 + 0.3 * n, y + 0.5 * n, 5 + 0.2 * n), (8 + 0.3 * n, y + 0.5 * n + 0.5, 12.6 + 0.2 * n), AT[c], ALL, turn=("y", 4 * n - 5, (5.4, y, 8.8)))
    for n, (x, z, c, a) in enumerate(((10.6, 4, "WHITE", 14), (14.6, 8, "YELLOW", -28), (19, 4.4, "TENT", 40), (23.4, 8.6, "CHECK", -8), (26.8, 3.8, "WHITE", -34))):
        folded(p, "aereo_%d" % n, x, y, z, c, a)
    tondo(p, "barattolo", 12.6, 11.6, 1.2, y, y + 3, AT["CAN"], top("DARK"))
    for k, c in enumerate(("YELLOW", "RED", "GREEN")):
        p.box("matita_%d" % k, (12 + 0.5 * k, y + 2, 11.2 + 0.4 * (k % 2)), (12.35 + 0.5 * k, y + 5.4 + 0.5 * k, 11.55 + 0.4 * (k % 2)), AT[c], ALL)
    p.box("appallottolato", (20.6, y, 11), (22.4, y + 1.6, 12.8), AT["PAPER"], ALL, turn=("y", 22, (21.4, y, 12)))
    p.write()


def tub():
    """The blue tub in which the turtle is taken to the centre: a hand of water, her shell out of it, a wet cloth, the board of who comes to fetch her."""
    p = Piece("vasca_tartaruga", M, C, ao=False)
    blue, water, shell, skin = AT["BLUE"], AT["PANE"], AT["BROWN"], AT["STRAW"]
    slab(p, "fondo", (2, 0, 2), (30, 1, 14), blue)
    for name, a, b in (("davanti", (2, 1, 2), (30, 9, 3)), ("dietro", (2, 1, 13), (30, 9, 14)), ("sinistra", (2, 1, 3), (3, 9, 13)), ("destra", (29, 1, 3), (30, 9, 13))):
        slab(p, name, a, b, blue)
    slab(p, "orlo_a", (1.4, 9, 1.4), (30.6, 9.8, 3), AT["TENT_D"]), slab(p, "orlo_b", (1.4, 9, 13), (30.6, 9.8, 14.6), AT["TENT_D"]), slab(p, "orlo_c", (1.4, 9, 3), (3, 9.8, 13), AT["TENT_D"]), slab(p, "orlo_d", (29, 9, 3), (30.6, 9.8, 13), AT["TENT_D"])
    slab(p, "acqua", (3, 3.6, 3), (29, 4, 13), water, "up")
    slab(p, "guscio_a", (9.4, 3, 4), (20.6, 6, 12), shell), slab(p, "guscio_b", (10.6, 6, 5), (19.6, 7.4, 11), shell), p.box("guscio_c", (12.4, 7.4, 6.2), (16, 8.2, 9.8), shell, ALL), p.box("guscio_d", (16, 7.4, 6.2), (18, 8.2, 9.8), shell, ALL)
    p.box("testa", (21.2, 4, 6.8), (24.2, 6.4, 9.2), skin, ALL), p.box("occhio", (23, 5.4, 6.7), (23.6, 6, 6.8), AT["DARK"], "north")
    for n, (x, z, a) in enumerate(((17.6, 3.2, 24), (17.6, 10.8, -24), (9, 3.4, -30), (9, 10.6, 30))):
        p.box("pinna_%d" % n, (x, 3.8, z), (x + 3.6, 4.5, z + 2), skin, ALL, turn=("y", a, (x + 1.6, 4, z + 1)))
    p.box("panno", (12.2, 8.2, 5.6), (15.9, 8.6, 10.4), AT["WHITE"], ALL), p.box("panno_b", (11.6, 6.2, 5), (12.2, 8.6, 11), AT["WHITE"], ALL)
    lettered(p, "cartello", 6, 26, 2, 7, 1.7, (C, 0, 35, 32, 43), 0.3, AT["WHITE"])
    p.write()


def pieces():
    air()
    paper()
    tub()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "cielo")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    words()
    smoke()
    pieces()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
