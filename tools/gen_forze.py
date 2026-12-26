#!/usr/bin/env python3
"""
What stands at the gate and inside the fence of a military zone (phase 28 [FA-2, FA-3, FA-5]): the wire fence on its posts, the sign that says one does not go in, the sentry box, the bar across the lane, the pole of the flag, the two
plaques, the notice board with the two calls side by side, the steel lockers, the crates, the bars of the training ground. Everything is generic and invented: no emblem, no code, no make, nothing drawn after a real place.

    python tools/gen_forze.py                    draws the textures and writes the drafts (.../block/forze)
    python tools/blockbench_mcp.py porta forze   takes them through the MCP: project, checks, exports
"""
import math
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, PANE, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW, middle
from gen_rifatti import shade, tondo
from gen_vendere import lettering

M, W, F = "forze", "forze_scritte", "forze_feste"
K = 4
draft.SIZES.update({M: 128, W: (96 * K, 64 * K), F: (96 * K, 64 * K)})
COLOURS = (("CONCRETE", "#B9B4A8"), ("MESH", "#6E7A70"), ("OLIVE", "#5E6446"), ("DARK", "#2C3033"), ("WHITE", "#F0EEE6"), ("RED", "#C2352B"), ("GREEN", "#3B7A4A"), ("BRASS", "#C8A24A"), ("STEEL", "#9AA1A4"), ("WOOD", "#8A6A46"),
           ("ROPE", "#D8CDB0"), ("LOCKER", "#8E9A94"), ("CRATE", "#66704A"), ("RUBBER", "#26282A"), ("MARBLE", "#E4DFD2"), ("CORK", "#B98C58"), ("POLE", "#E6E6E2"), ("ROOF", "#4C5A4A"), ("SAND", "#C9B07C"), ("SHUTTER", "#2F6440"),
           ("LAUREL", "#4A7A3E"), ("LAUREL_D", "#335A30"), ("BERRY", "#A8322A"), ("GOLD", "#D9B44C"), ("PAPER", "#F4F1E6"), ("CLOTH", "#ECE5D4"), ("YELLOW", "#EFC23C"), ("PINK", "#DB7296"), ("BLUE", "#3E6FA8"), ("BLANKET", "#6C7356"),
           ("SHEET", "#EDEBE3"), ("COFFEE", "#3B261B"), ("CHROME", "#C9CED1"), ("STEM", "#5E8A48"), ("TIN", "#8C9468"), ("STRIPES", "#D9D6CB"))


def spot(k):
    """Where the k-th colour is on the sheet: the first twenty in the left half, the others in the right one."""
    return (16 * (k % 4), 16 * (k // 4)) if k < 20 else (64 + 16 * ((k - 20) % 4), 16 * ((k - 20) // 4))


def top(name):
    """The disc of a round thing seen from above, for tondo."""
    return (M, *spot([n for n, _ in COLOURS].index(name)))


AT = {name: R(M, spot(k)[0], spot(k)[1], spot(k)[0] + 16, spot(k)[1] + 16) for k, (name, _) in enumerate(COLOURS)}
SIDES = "north south east west"


def q(name, x0, y0, x1, y1):
    """A piece of a square of the sheet."""
    x, y = spot([n for n, _ in COLOURS].index(name))
    return R(M, x + x0, y + y0, x + x1, y + y1)


def textures():
    rng = random.Random(2801)
    s = Sheet(128, 128, 9610)
    for k, (name, colour) in enumerate(COLOURS):
        base = hexc(colour)
        for y in range(16):
            for x in range(16):
                f = 1 + rng.uniform(-0.035, 0.035)
                px = None
                if name == "MESH":
                    # the diamonds of the wire: a thread on both diagonals, the holes open
                    on = (x + y) % 4 == 0 or (x - y) % 4 == 0
                    px = shade(base, f * (1.18 if (x + y) % 4 == 0 else 0.92)) if on else (0, 0, 0, 0)
                elif name in ("WOOD", "ROPE") and y % 4 == 0 or name == "CORK" and rng.random() < 0.18:
                    f *= 0.88
                elif name == "CONCRETE" and (y in (5, 11) or rng.random() < 0.05):
                    f *= 0.92
                elif name == "CRATE" and (y in (0, 5, 10, 15) or x in (0, 15)):
                    f *= 0.74
                elif name == "LOCKER" and (x in (0, 7, 8, 15) or y in (0, 15)):
                    f *= 0.72
                elif name == "LOCKER" and 2 <= x % 8 <= 5 and y in (2, 4):
                    f *= 0.6
                elif name == "ROOF" and x % 4 == 0:
                    f *= 0.82
                elif name in ("LAUREL", "LAUREL_D"):
                    # leaves one over the other, each with its vein
                    f *= (0.78 if (x + 2 * y) % 5 == 0 else 1.16 if (x + 2 * y) % 5 == 2 else 1.0) * (0.92 if (x - y) % 7 == 0 else 1)
                elif name == "BLANKET" and y in (2, 3, 12, 13):
                    f *= 1.34
                elif name == "STRIPES" and x % 4 == 0:
                    px = shade(hexc("#7F97B5"), f)
                elif name in ("CLOTH", "SHEET") and (x + 3 * y) % 11 == 0:
                    f *= 0.95
                s.px(spot(k)[0] + x, spot(k)[1] + y, px or shade(base, f))
    # handles of the lockers
    k = [n for n, _ in COLOURS].index("LOCKER")
    for x in (6, 14):
        for y in (8, 9):
            s.px(spot(k)[0] + x, spot(k)[1] + y, hexc("#3C4448"))
    s.save(M)

    s = Sheet(96 * K, 64 * K, 9611)

    def warning(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F6F3E8")
        d.rectangle((w * 0.02, h * 0.03, w * 0.98, h * 0.97), outline="#B3261E", width=int(h * 0.045))
        middle(d, (0, h * 0.09, w, h * 0.42), "ZONA", BOLD, int(h * 0.27), "#1B1B1B")
        middle(d, (0, h * 0.37, w, h * 0.68), "MILITARE", BOLD, int(h * 0.225), "#1B1B1B")
        d.rectangle((w * 0.08, h * 0.71, w * 0.92, h * 0.725), fill="#B3261E")
        middle(d, (0, h * 0.72, w, h * 0.94), "DIVIETO DI ACCESSO", NARROW, int(h * 0.135), "#B3261E")
    lettering(s, 0, 0, 24 * K, 18 * K, warning)

    def plaque(first, second):
        def paint(d, w, h):
            d.rectangle((0, 0, w, h), fill="#E6E0D2")
            for k in range(7):
                d.line((w * (0.06 + 0.15 * k), 0, w * (0.01 + 0.17 * k), h), fill="#DAD3C2", width=5)
            d.rectangle((w * 0.012, h * 0.06, w * 0.988, h * 0.94), outline="#8E7B48", width=int(h * 0.035))
            middle(d, (0, h * 0.10, w, h * 0.60), first, BOLD, int(h * (0.31 if len(first) < 20 else 0.23)), "#6B5522")
            middle(d, (0, h * 0.56, w, h * 0.90), second, NARROW, int(h * 0.23), "#4A3D1C")
        return paint
    lettering(s, 0, 20 * K, 48 * K, 12 * K, plaque("6° REGGIMENTO BERSAGLIERI", "Caserma Luigi Giannettino"))
    lettering(s, 48 * K, 20 * K, 48 * K, 12 * K, plaque("CORPO DI GUARDIA", "Fermarsi e farsi riconoscere"))
    lettering(s, 48 * K, 34 * K, 48 * K, 12 * K, plaque("PIAZZALE APERTO", "Oggi si entra dalle 9 alle 17"))

    def call(title, under, colour, lines):
        def paint(d, w, h):
            d.rectangle((0, 0, w, h), fill="#FBFAF4"), d.rectangle((0, 0, w, h * 0.26), fill=colour)
            middle(d, (0, 0, w, h * 0.16), "BANDO", BOLD, int(h * 0.12), "#FFFFFF"), middle(d, (0, h * 0.13, w, h * 0.26), title, NARROW, int(h * 0.075), "#FFFFFF")
            middle(d, (0, h * 0.27, w, h * 0.40), under, BOLD, int(h * 0.07), "#23365C")
            for k in range(lines):
                d.line((w * 0.10, h * (0.46 + 0.065 * k), w * (0.90 if k % 3 < 2 else 0.6), h * (0.46 + 0.065 * k)), fill="#9AA2AC", width=6)
        return paint
    lettering(s, 26 * K, 0, 13 * K, 18 * K, call("VOLONTARI", "Dai 18 anni", "#4F5A3C", 8))
    lettering(s, 41 * K, 0, 13 * K, 18 * K, call("SERVIZIO CIVILE", "18-28 anni", "#2F6FA8", 8))

    def heading(d, w, h):
        d.rectangle((0, 0, w, h), fill="#23365C")
        middle(d, (0, 0, w, h), "BANDI E CONCORSI", BOLD, int(h * 0.7), "#FFFFFF")
    lettering(s, 56 * K, 0, 30 * K, 4 * K, heading)
    s.save(W)
    feasts()


def feasts():
    """What is written and drawn on the things of the ceremonies and of the open day."""
    s = Sheet(96 * K, 64 * K, 9612)
    three = ("#2C8A4B", "#F2F0E8", "#C4342D")

    def cloth(d, w, h):
        d.rectangle((0, 0, w, h), fill="#ECE5D4")
        for k in range(3):
            d.rectangle((0, h * (0.90 + 0.033 * k), w, h * (0.933 + 0.033 * k)), fill=three[k])
        middle(d, (0, h * 0.10, w, h * 0.42), "CIRCOLO DEI CONGEDATI", NARROW, int(h * 0.25), "#4E5638")
        middle(d, (0, h * 0.38, w, h * 0.84), "«LA BRANDA»", BOLD, int(h * 0.42), "#4E5638")
    lettering(s, 0, 0, 48 * K, 11 * K, cloth)

    def desk(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F6F3EA")
        for k, (colour, first, second) in enumerate((("#2F6FA8", "SERVIZIO", "CIVILE"), ("#4F5A3C", "VOLONTARI", "FORZE ARMATE"))):
            a = w * (0.02 + 0.5 * k)
            d.rectangle((a, h * 0.08, a + w * 0.46, h * 0.92), fill=colour)
            middle(d, (a, h * 0.12, a + w * 0.46, h * 0.54), first, BOLD, int(h * 0.30), "#FFFFFF"), middle(d, (a, h * 0.48, a + w * 0.46, h * 0.88), second, BOLD if k == 0 else NARROW, int(h * (0.30 if k == 0 else 0.25)), "#FFFFFF")
    lettering(s, 0, 11 * K, 48 * K, 11 * K, desk)

    def show(d, w, h):
        d.rectangle((0, 0, w, h), fill="#D9CFB8")
        middle(d, (0, h * 0.02, w, h * 0.17), "UN ANNO DI LEVA", BOLD, int(h * 0.12), "#4E5638")
        for k, words in enumerate(("La mensa, 1962", "Libera uscita, 1978", "Il congedo, 2004")):
            a, b, t, u = w * (0.03 + 0.325 * k), w * (0.32 + 0.325 * k), h * 0.20, h * 0.80
            d.rectangle((a - 8, t - 8, b + 8, u + 8), fill="#FBF8EE")
            sky, ground, man, dark = (("#C9B58C", "#8E7A55", "#5C4A30", "#3A2E1E"), ("#D8C79E", "#A08C62", "#6A5738", "#40331F"), ("#A9C4D6", "#9AA06A", "#5A6A3E", "#2E3A24"))[k]
            d.rectangle((a, t, b, u), fill=sky), d.rectangle((a, t + (u - t) * 0.62, b, u), fill=ground)
            if k == 0:  # a long table, four who eat
                for n in range(3):
                    d.rectangle((a + (b - a) * (0.12 + 0.3 * n), t + (u - t) * 0.08, a + (b - a) * (0.28 + 0.3 * n), t + (u - t) * 0.34), fill="#E9DDBC")
                for n in range(4):
                    x = a + (b - a) * (0.16 + 0.23 * n)
                    d.ellipse((x - 26, t + (u - t) * 0.40, x + 26, t + (u - t) * 0.40 + 52), fill=dark), d.rectangle((x - 34, t + (u - t) * 0.52, x + 34, t + (u - t) * 0.72), fill=man)
                d.rectangle((a + 20, t + (u - t) * 0.68, b - 20, t + (u - t) * 0.78), fill="#E4D7B4"), d.rectangle((a + 40, t + (u - t) * 0.78, a + 60, u), fill=dark), d.rectangle((b - 60, t + (u - t) * 0.78, b - 40, u), fill=dark)
            elif k == 1:  # three arm in arm along the sea
                d.rectangle((a, t + (u - t) * 0.46, b, t + (u - t) * 0.62), fill="#B9A97E")
                for n in range(3):
                    x, y = a + (b - a) * (0.32 + 0.18 * n), t + (u - t) * (0.26 + 0.03 * (n % 2))
                    d.ellipse((x - 24, y, x + 24, y + 50), fill=dark), d.rectangle((x - 32, y + 50, x + 32, y + 150), fill=man), d.rectangle((x - 26, y + 150, x - 4, y + 250), fill=dark), d.rectangle((x + 4, y + 150, x + 26, y + 250), fill=dark)
            else:  # one who goes out of a gate with the bag on the shoulder, the hand up
                d.rectangle((a + (b - a) * 0.06, t + (u - t) * 0.14, a + (b - a) * 0.16, u), fill="#D9D4C4"), d.rectangle((a + (b - a) * 0.74, t + (u - t) * 0.14, a + (b - a) * 0.84, u), fill="#D9D4C4")
                x, y = a + (b - a) * 0.45, t + (u - t) * 0.28
                d.ellipse((x - 26, y, x + 26, y + 54), fill="#C89A74"), d.rectangle((x - 36, y + 54, x + 36, y + 170), fill="#B04A3C"), d.rectangle((x - 28, y + 170, x - 4, y + 280), fill="#36465C"), d.rectangle((x + 4, y + 170, x + 28, y + 280), fill="#36465C")
                d.rectangle((x + 34, y - 30, x + 54, y + 90), fill="#C89A74"), d.rectangle((x - 92, y + 40, x - 30, y + 150), fill=man)
            middle(d, (a - 60, h * 0.83, b + 60, h * 0.97), words, NARROW, int(h * (0.075 if k < 2 else 0.066)), "#3A3020")
    lettering(s, 0, 23 * K, 48 * K, 27 * K, show)

    def ribbon(d, w, h):
        for k in range(3):
            d.rectangle((0, h * k / 3, w, h * (k + 1) / 3), fill=three[k])
        d.rectangle((w * 0.24, h * 0.10, w * 0.76, h * 0.90), fill="#F2F0E8")
        middle(d, (0, 0, w, h), "AI CADUTI", BOLD, int(h * 0.62), "#6B5522")
    lettering(s, 48 * K, 0, 24 * K, 4 * K, ribbon)

    def tail(d, w, h):
        for k in range(3):
            d.rectangle((w * k / 3, 0, w * (k + 1) / 3, h), fill=three[k])
        for k in range(9):
            d.line((w * k / 9, h * 0.94, w * k / 9, h), fill="#C8A24A", width=6)
    lettering(s, 74 * K, 0, 3 * K, 12 * K, tail)

    def child(d, w, h):
        d.rectangle((0, 0, w, h), fill="#FBF9F0"), d.ellipse((w * 0.74, h * 0.06, w * 0.94, h * 0.32), fill="#F2C230")
        d.rectangle((w * 0.08, h * 0.44, w * 0.40, h * 0.84), outline="#B4452E", width=16), d.polygon((w * 0.04, h * 0.44, w * 0.24, h * 0.18, w * 0.44, h * 0.44), outline="#B4452E", width=14)
        d.line((0, h * 0.85, w, h * 0.85), fill="#4B9A46", width=20)
        for x, c in ((0.56, "#3E6FA8"), (0.70, "#C2587C"), (0.84, "#4F7A3C")):  # three who hold hands
            d.ellipse((w * (x - 0.035), h * 0.46, w * (x + 0.035), h * 0.55), outline=c, width=12), d.line((w * x, h * 0.55, w * x, h * 0.73), fill=c, width=12), d.line((w * (x - 0.07), h * 0.62, w * (x + 0.07), h * 0.62), fill=c, width=12)
            d.line((w * x, h * 0.73, w * (x - 0.04), h * 0.84), fill=c, width=12), d.line((w * x, h * 0.73, w * (x + 0.04), h * 0.84), fill=c, width=12)
        middle(d, (0, h * 0.86, w, h), "PACE", BOLD, int(h * 0.11), "#3E6FA8")
    lettering(s, 48 * K, 6 * K, 12 * K, 9 * K, child)

    def cover(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F4F1E6")
        for k in range(3):
            d.rectangle((w * (0.08 + 0.05 * k), 0, w * (0.13 + 0.05 * k), h), fill=three[k])
        middle(d, (w * 0.26, h * 0.16, w * 0.98, h * 0.40), "COSTI-", BOLD, int(h * 0.13), "#23365C"), middle(d, (w * 0.26, h * 0.32, w * 0.98, h * 0.56), "TUZIONE", BOLD, int(h * 0.13), "#23365C")
        middle(d, (w * 0.26, h * 0.68, w * 0.98, h * 0.84), "1948", NARROW, int(h * 0.12), "#6B5522")
    lettering(s, 62 * K, 6 * K, 8 * K, 10 * K, cover)

    def album(d, w, h):
        d.rectangle((0, 0, w, h), fill="#3E4A36"), d.line((w / 2, 0, w / 2, h), fill="#2A3324", width=14)
        for k, (x, y) in enumerate(((0.06, 0.10), (0.28, 0.44), (0.56, 0.12), (0.76, 0.46))):
            d.rectangle((w * x, h * y, w * (x + 0.18), h * (y + 0.42)), fill="#F4EFDF"), d.rectangle((w * (x + 0.015), h * (y + 0.05), w * (x + 0.165), h * (y + 0.32)), fill=("#A89368", "#8E7B55", "#B9A67C", "#94846A")[k])
            d.ellipse((w * (x + 0.065), h * (y + 0.10), w * (x + 0.115), h * (y + 0.20)), fill="#4A3C28"), d.rectangle((w * (x + 0.055), h * (y + 0.20), w * (x + 0.125), h * (y + 0.32)), fill="#5C4C34")
    lettering(s, 78 * K, 0, 16 * K, 10 * K, album)
    s.save(F)


def fence():
    """The fence: a post of concrete where it stands, and towards each side that goes on the wire between its two rails, two blocks high."""
    p = Piece("recinto_militare", M, ao=False)
    p.box("pilastro_a", (6.4, 0, 6.4), (9.6, 16, 9.6), AT["CONCRETE"], SIDES + " down")
    p.box("pilastro_b", (6.4, 16, 6.4), (9.6, 30.6, 9.6), AT["CONCRETE"], SIDES + " up")
    p.box("pilastro_c", (6, 30.6, 6), (10, 31.6, 10), AT["CONCRETE"], ALL)
    for k, y in enumerate((0, 16)):
        p.box("tubo_rete_%d" % k, (8, y + (1 if k == 0 else 0), 0), (8, y + (16 if k == 0 else 12), 8), q("MESH", 0, 0, 8, 15 if k == 0 else 12), "east west")
    for k, (y, r) in enumerate(((0.5, 0.45), (15.6, 0.3), (28, 0.55))):
        p.box("tubo_corrente_%d" % k, (8 - r, y, 0), (8 + r, y + 2 * r, 8), AT["STEEL"], "east west up down")
    p.box("tubo_filo", (7.85, 30, 0), (8.15, 30.3, 8), AT["STEEL"], "east west up")
    p.write()


def sign():
    """The sign on the wire, on the side of the street; the fence is behind it, half a block away."""
    p = Piece("cartello_zona", W, M, ao=False)
    p.box("pannello", (0.6, 3.2, 21.6), (15.4, 14.4, 22.1), AT["WHITE"], ALL, {"north": R(W, 0, 0, 24 * K, 18 * K)})
    for k, x in enumerate((2.4, 12.6)):
        p.box("staffa_%d" % k, (x, 8, 22.1), (x + 1, 9, 23.6), AT["STEEL"], ALL)
    p.write()


def box():
    """The sentry box: open in front, a small window on each side, the white boards with their slanting stripes of green, the little roof."""
    p = Piece("garitta", M, ao=False)
    p.box("pedana", (0, 0, 0), (16, 1, 16), AT["WOOD"], ALL)
    for k, (y0, y1) in enumerate(((1, 16), (16, 32), (32, 38))):
        p.box("schiena_%d" % k, (1, y0, 14.4), (15, y1, 15.6), AT["WHITE"], ALL)
        for side, x in (("o", 0.6), ("e", 14.2)):
            if k == 1:
                p.box("fianco_%s_%d_a" % (side, k), (x, 16, 1.4), (x + 1.2, 20, 14.4), AT["WHITE"], ALL), p.box("fianco_%s_%d_b" % (side, k), (x, 29, 1.4), (x + 1.2, 32, 14.4), AT["WHITE"], ALL)
                p.box("fianco_%s_%d_c" % (side, k), (x, 20, 1.4), (x + 1.2, 29, 4.4), AT["WHITE"], ALL), p.box("fianco_%s_%d_d" % (side, k), (x, 20, 11.4), (x + 1.2, 29, 14.4), AT["WHITE"], ALL)
            else:
                p.box("fianco_%s_%d" % (side, k), (x, y0, 1.4), (x + 1.2, y1, 14.4), AT["WHITE"], ALL)
    # the stripes, painted on the boards
    for side, x in (("o", 0.55), ("e", 15.41)):
        for k in range(3):
            p.box("riga_%s_%d" % (side, k), (x, 3 + 4.6 * k, 1.6), (x + 0.04, 5 + 4.6 * k, 14.2), AT["GREEN"], "west" if side == "o" else "east", turn=("x", 14, (x, 4 + 4.6 * k, 8)))
    p.box("fascia", (0.4, 35, 0.6), (15.6, 38, 1.4), AT["GREEN"], ALL)
    p.box("gronda", (-1, 38, -1), (17, 39.4, 17), AT["ROOF"], ALL)
    p.box("tetto_a", (1.6, 39.4, 1.6), (14.4, 41.6, 14.4), AT["ROOF"], ALL), p.box("tetto_b", (4.4, 41.6, 4.4), (11.6, 43.6, 11.6), AT["ROOF"], ALL), p.box("punta", (7.2, 43.6, 7.2), (8.8, 46, 8.8), AT["BRASS"], ALL)
    p.box("mensola", (3, 18, 12.4), (13, 18.8, 14.4), AT["WOOD"], ALL), p.box("telefono", (4, 21, 13.2), (7.4, 26.4, 14.4), AT["DARK"], ALL), p.box("registro", (8.4, 18.8, 12.6), (12, 19.6, 14.2), AT["RED"], ALL)
    p.write()


def bar():
    """The bar across the lane, down: the post with its counterweight, the arm in red and white, the fork it rests on."""
    p = Piece("sbarra_caserma", M, ao=False)
    p.box("montante", (5, 0, 5.4), (10, 15, 10.6), AT["DARK"], ALL), p.box("testa", (4, 13, 4.8), (11, 18, 11.2), AT["RED"], ALL)
    p.box("contrappeso", (0.4, 13.4, 5.6), (4, 17.6, 10.4), AT["DARK"], ALL)
    x = 11
    k = 0
    while x < 122:
        end = min(16 * (x // 16) + 16, 122)
        for part in range(2):
            a, b = x + (end - x) * part / 2, x + (end - x) * (part + 1) / 2
            p.box("braccio_%d" % k, (a, 14.4, 7), (b, 16.8, 9), AT["RED"] if k % 2 else AT["WHITE"], ALL)
            k += 1
        x = end
    p.box("forcella", (118.6, 0, 7), (120.6, 14.4, 9), AT["STEEL"], ALL), p.box("forcella_a", (118.6, 14.4, 5.8), (120.6, 17.4, 7), AT["STEEL"], ALL), p.box("forcella_b", (118.6, 14.4, 9), (120.6, 17.4, 10.2), AT["STEEL"], ALL)
    p.write()


def pole():
    """The pole of the flag, nine blocks high on its stepped foot, with the cleat, the rope and the ball of brass. The flag is not in it: it goes up and down by the hour."""
    p = Piece("asta_bandiera", M, ao=False)
    p.box("gradino_a", (0, 0, 0), (16, 3, 16), AT["MARBLE"], ALL), p.box("gradino_b", (2.4, 3, 2.4), (13.6, 6, 13.6), AT["MARBLE"], ALL)
    tondo(p, "collare", 8, 8, 2.3, 6, 8, AT["BRASS"], (M, 48, 16))
    for k in range(9):
        r = 1.35 - 0.07 * k
        tondo(p, "asta_%d" % k, 8, 8, r, 8 if k == 0 else 16 * k, 16 * k + (16 if k < 8 else 10), AT["POLE"], (M, 0, 64) if k == 8 else None)
        p.box("sagola_%d" % k, (9.9 - 0.05 * k, 12 if k == 0 else 16 * k, 7.9), (10.1 - 0.05 * k, 16 * k + (16 if k < 8 else 8), 8.1), AT["ROPE"], SIDES)
    p.box("galloccia", (8.9, 14, 7.5), (10.6, 15.4, 8.5), AT["DARK"], ALL)
    tondo(p, "pomo", 8, 8, 1.7, 138, 141, AT["BRASS"], (M, 48, 16), (M, 48, 16))
    p.write()


def plaques():
    for name, x in (("targa_reggimento", 0), ("targa_guardia", 48)):
        p = Piece(name, W, M, ao=False)
        for k in range(3):
            x0, x1 = (1 if k == 0 else 16 * k), (47 if k == 2 else 16 * k + 16)
            a, b = (48 - x1) * K, (48 - x0) * K  # read from the north: the east is on the left
            p.box("lastra_%d" % k, (x0, 2, 15), (x1, 14, 16), AT["MARBLE"], "north south up down" + (" west" if k == 0 else " east" if k == 2 else ""), {"north": R(W, x * K + a, 20 * K, x * K + b, 32 * K)})
        for k, (px, py) in enumerate(((2.2, 3), (45, 3), (2.2, 12.2), (45, 12.2))):
            p.box("borchia_%d" % k, (px, py, 14.6), (px + 0.8, py + 0.8, 15), AT["BRASS"], ALL)
        p.write()
    p = Piece("cartello_aperto", W, M, ao=False)
    for k in range(3):
        x0, x1 = (0.4 if k == 0 else 16 * k), (47.6 if k == 2 else 16 * k + 16)
        a, b = (48 - x1) * K, (48 - x0) * K
        p.box("pannello_%d" % k, (x0, 12, 7.4), (x1, 24, 8.6), AT["WHITE"], "north south up down" + (" west" if k == 0 else " east" if k == 2 else ""), {"north": R(W, 48 * K + a, 34 * K, 48 * K + b, 46 * K)})
    for k, x in enumerate((4, 42)):
        p.box("gamba_%d" % k, (x, 0, 7), (x + 2, 16, 9), AT["WOOD"], ALL), p.box("piede_%d" % k, (x - 0.4, 0, 2), (x + 2.4, 1.4, 14), AT["WOOD"], ALL)
    p.write()


def board():
    """The notice board: the two calls side by side, the one of the volunteers and the one of the civil service."""
    p = Piece("bacheca_bandi", M, W, ao=False)
    for k in range(2):
        for j in range(2):
            x0, x1, y0, y1 = 16 * k + (0.6 if k == 0 else 0), 16 * k + (16 if k == 0 else 15.4), 16 * j + (2 if j == 0 else 0), 16 * j + (16 if j == 0 else 14)
            p.box("sughero_%d%d" % (k, j), (x0, y0, 14.8), (x1, y1, 16), AT["CORK"], "north up down east west")
    for k, (x, u) in enumerate(((17.4, 26), (2.6, 41))):
        for j in range(2):
            # a poster eleven wide and fifteen and a half high, cut where the two cells meet
            y0, y1 = (6, 16) if j == 0 else (16, 21.4)
            v0, v1 = 18 * K * (21.4 - y1) / 15.4, 18 * K * (21.4 - y0) / 15.4
            p.box("bando_%d%d" % (k, j), (x, y0, 14.6), (x + 11.2, y1, 14.8), AT["WHITE"], "north", {"north": R(W, u * K, v0, (u + 13) * K, v1)})
    for k in range(2):
        x0, x1 = 16 * k + (1 if k == 0 else 0), 16 * k + (16 if k == 0 else 15)
        p.box("titolo_%d" % k, (x0, 24, 14.4), (x1, 28, 14.8), AT["DARK"], ALL, {"north": R(W, (56 + 31 - x1) * K, 0, (56 + 31 - x0) * K, 4 * K)})
        p.box("cornice_sotto_%d" % k, (16 * k, 1, 14.2), (16 * k + 16, 2, 16), AT["WOOD"], ALL), p.box("cornice_sopra_%d" % k, (16 * k, 30, 14.2), (16 * k + 16, 31, 16), AT["WOOD"], ALL)
    for k, x in enumerate((0, 31)):
        for j in range(2):
            p.box("cornice_%d%d" % (k, j), (x, 2 if j == 0 else 16, 14.2), (x + 1, 16 if j == 0 else 30, 16), AT["WOOD"], ALL)
    p.write()


def lockers():
    """Two steel lockers, one a little open, the boots under the bench of the other."""
    p = Piece("armadietti_caserma", M, ao=False)
    for k in range(2):
        for j in range(2):
            y0, y1 = 16 * j + (1.6 if j == 0 else 0), 16 * j + (16 if j == 0 else 13)
            p.box("corpo_%d%d" % (k, j), (16 * k + 0.4, y0, 5), (16 * k + 15.6, y1, 16), AT["STEEL"], ALL, {"north": q("LOCKER", 0, 0, 16, 16) if j else q("LOCKER", 0, 5, 16, 16)})
        p.box("zoccolo_%d" % k, (16 * k + 0.8, 0, 5.6), (16 * k + 15.2, 1.6, 15.6), AT["DARK"], ALL)
        p.box("nome_%d" % k, (16 * k + 2, 24.6, 4.8), (16 * k + 6, 25.8, 5), AT["WHITE"], "north"), p.box("nome_b%d" % k, (16 * k + 10, 24.6, 4.8), (16 * k + 14, 25.8, 5), AT["WHITE"], "north")
    p.box("zaino", (4, 29, 6.6), (13, 32, 14.4), AT["OLIVE"], ALL), p.box("zaino_tasca", (5.6, 29.4, 5.8), (11.4, 31, 6.6), AT["CRATE"], ALL)
    p.box("coperta_a", (18, 29, 7), (28, 30.4, 14), AT["OLIVE"], ALL), p.box("coperta_b", (18.6, 30.4, 7.4), (27.4, 31.6, 13.8), AT["STEEL"], ALL)
    p.write()


def crates():
    """Three crates of stores, stencilled with nothing, their latches and the rope of a handle."""
    p = Piece("casse_magazzino", M, ao=False)
    for name, (x0, y0, z0, x1, y1, z1) in (("grande", (0.6, 0, 2, 15.4, 8, 14)), ("media", (1.6, 8, 3, 12.6, 14, 13)), ("piccola", (3, 14, 4.4, 9.6, 18, 11.2))):
        p.box(name, (x0, y0, z0), (x1, y1, z1), AT["CRATE"], ALL)
        p.box(name + "_coperchio", (x0 - 0.3, y1 - 1.6, z0 - 0.3), (x1 + 0.3, y1 - 0.8, z1 + 0.3), AT["OLIVE"], ALL)
        for k, x in enumerate((x0 + 2, x1 - 3)):
            p.box("%s_gancio_%d" % (name, k), (x, y1 - 3, z0 - 0.6), (x + 1, y1 - 1, z0 - 0.2), AT["STEEL"], ALL)
    p.box("corda", (15.4, 4, 6.4), (15.9, 4.8, 9.6), AT["ROPE"], ALL)
    p.write()


def window():
    """A window of the barracks, two blocks wide and three high: the frame of light stone, two casements painted white, the green louvred shutters open flat on the wall."""
    p = Piece("finestra_caserma", M, "vetri", ao=False)
    for j in range(3):
        y0, y1 = 16 * j, 16 * j + 16
        p.box("spalla_o_%d" % j, (0, y0, 0), (3, y1, 16), AT["MARBLE"], "north south east"), p.box("spalla_e_%d" % j, (29, y0, 0), (32, y1, 16), AT["MARBLE"], "north south west")
    for k in range(2):
        a, b = 16 * k, 16 * k + 16
        p.box("davanzale_%d" % k, (a - (1 if k == 0 else 0), 0, -1.6), (b + (1 if k == 1 else 0), 3, 16), AT["MARBLE"], ALL)
        p.box("architrave_%d" % k, (a, 44, 0), (b, 48, 16), AT["MARBLE"], "north south down up")
        p.box("cornice_%d" % k, (a - (1 if k == 0 else 0), 46.4, -1.4), (b + (1 if k == 1 else 0), 48, 0), AT["MARBLE"], ALL)
        # the casement of this half: its frame and three panes
        x0, x1 = (3 if k == 0 else 16), (16 if k == 0 else 29)
        for j, (y0, y1) in enumerate(((3, 16), (16, 32), (32, 44))):
            p.box("montante_%d%d_a" % (k, j), (x0, y0, 6), (x0 + 1.2, y1, 7.6), AT["WHITE"], "north south east west"), p.box("montante_%d%d_b" % (k, j), (x1 - 1.2, y0, 6), (x1, y1, 7.6), AT["WHITE"], "north south east west")
            p.box("traversa_%d%d" % (k, j), (x0 + 1.2, y0 if j == 0 else y0 - 0.6, 6), (x1 - 1.2, (y0 if j == 0 else y0 - 0.6) + 1.2, 7.6), AT["WHITE"], "north south up down")
            p.box("vetro_%d%d" % (k, j), (x0 + 1.2, y0 + 0.6, 6.8), (x1 - 1.2, y1, 6.8), PANE, "north south")
        p.box("traversa_alta_%d" % k, (x0 + 1.2, 42.8, 6), (x1 - 1.2, 44, 7.6), AT["WHITE"], "north south down")
    # the shutters, flat on the wall on each side: a frame and its slats
    for side, x in (("o", -11), ("e", 32.4)):
        for j in range(3):
            y0, y1 = 16 * j + (3.4 if j == 0 else 0), 16 * j + (16 if j < 2 else 11.6)
            p.box("anta_%s_%d" % (side, j), (x, y0, -0.9), (x + 10.6, y1, -0.2), AT["GREEN"], ALL)
            y = y0 + 1.2
            n = 0
            while y < y1 - 1:
                p.box("stecca_%s_%d%d" % (side, j, n), (x + 1.4, y, -1.3), (x + 9.2, y + 0.7, -0.9), AT["SHUTTER"], "north up down")
                y, n = y + 2, n + 1
        for j, y in enumerate((8, 24, 38)):  # the hinges
            x0 = -0.8 if side == "o" else 31.4
            p.box("cardine_%s_%d" % (side, j), (x0, y, -0.7), (x0 + 1.4, y + 1.4, 0.3), AT["DARK"], ALL)
    p.write()


def pull_up():
    """The bars of the training ground: two posts, two bars at two heights, the sand under them."""
    p = Piece("sbarra_trazioni", M, ao=False)
    for k in range(3):
        p.box("sabbia_%d" % k, (16 * k + (1 if k == 0 else 0), 0, 1), (16 * k + (15 if k == 2 else 16), 0.6, 15), AT["SAND"], SIDES + " up")
    for n, (x, top) in enumerate(((2, 44), (23, 44), (44, 34))):
        for k in range(3):
            y0, y1 = 16 * k, min(top, 16 * k + 16)
            if y1 > y0:
                p.box("palo_%d%d" % (n, k), (x, y0, 7), (x + 2, y1, 9), AT["GREEN"], ALL)
        p.box("cappello_%d" % n, (x - 0.4, top, 6.6), (x + 2.4, top + 0.8, 9.4), AT["DARK"], ALL)
    for n, (y, x0, x1) in enumerate(((41, 4, 23), (31, 25, 44))):
        x = x0
        k = 0
        while x < x1:
            end = min(16 * (int(x) // 16) + 16, x1)
            p.box("traversa_%d%d" % (n, k), (x, y, 7.4), (end, y + 1.2, 8.6), AT["STEEL"], ALL)
            x, k = end, k + 1
    p.write()


def wreath():
    """The laurel wreath of the fallen, larger than a man's chest, on its easel of wood: two rows of leaves, the berries, the ribbon of three colours across it with its two tails."""
    p = Piece("corona_caduti", M, F, ao=False)
    for k, (x, turn) in enumerate(((0.8, 7), (13.6, -7))):
        for j, (y0, y1) in enumerate(((0, 16), (16, 29))):
            lean = math.tan(math.radians(turn)) * ((y0 + y1) / 2 - 14)
            p.box("gamba_%d%d" % (k, j), (x - lean, y0, 9.8), (x - lean + 1.6, y1, 11.2), AT["WOOD"], SIDES, turn=("z", -turn, (x - lean + 0.8, (y0 + y1) / 2, 10.5)))
    p.box("gamba_dietro", (7.2, 0, 13), (8.8, 15, 14.4), AT["WOOD"], SIDES, turn=("x", 10, (8, 15, 13))), p.box("traversa", (1.4, 7, 9.6), (14.6, 8.2, 10.8), AT["WOOD"], ALL)
    r, cy = 8.4, 18
    half = r * math.tan(math.radians(11.25)) + 0.55
    for n in range(16):
        a = math.radians(22.5 * n)
        x, y = 8 + r * math.sin(a), cy + r * math.cos(a)
        turn = -22.5 * n
        turn = (turn + 90) % 180 - 90  # a box is the same upside down
        d = 0.06 * (n % 2)
        p.box("alloro_%02d" % n, (x - half, y - 2, 7 - d), (x + half, y + 2, 9.8 + d), AT["LAUREL"] if n % 2 else AT["LAUREL_D"], ALL, turn=("z", turn, (x, y, 8.4)) if turn else None)
        for m, (off, out) in enumerate(((-0.9, 1.6), (0.9, -1.6), (0.2, 0.3))):  # the leaves that stick out, all the same way round
            u, v = x + off * math.cos(a) + out * math.sin(a), y - off * math.sin(a) + out * math.cos(a)
            p.box("foglia_%02d%d" % (n, m), (u - 1.5, v - 0.6, 6.0 + 0.3 * m), (u + 1.5, v + 0.6, 7.2), AT["LAUREL"] if (n + m) % 3 else AT["LAUREL_D"], ALL, turn=("z", turn + (26 if m == 0 else -26 if m == 1 else 8), (u, v, 6.6)))
        if n % 4 == 1:
            p.box("bacca_%02d" % n, (x - 0.5, y - 0.5, 5.6), (x + 0.5, y + 0.5, 6.4), AT["BERRY"], ALL), p.box("bacca_b%02d" % n, (x + 0.7, y + 0.4, 5.7), (x + 1.5, y + 1.2, 6.4), AT["GOLD"], ALL)
    p.box("nastro", (-3.4, 15.4, 5.2), (19.4, 19.6, 5.6), R(F, 48 * K, 0, 72 * K, 4 * K), ALL, {"up": AT["GREEN"], "down": AT["RED"], "east": AT["RED"], "west": AT["GREEN"], "south": AT["CLOTH"]}, turn=("z", 12, (8, 17.5, 5.4)))
    for k, (x, turn) in enumerate(((3.4, -7), (9.6, 9))):
        p.box("coda_%d" % k, (x, 4.6, 5.0 - 0.15 * k), (x + 3, 16.4, 5.3 - 0.15 * k), R(F, 74 * K, 0, 77 * K, 12 * K), "north south", turn=("z", turn, (x + 1.5, 16.4, 5)))
    p.write()


def flowers():
    """What the classes leave at the foot of a monument: five small bunches in their paper, the paper flags, a drawing that leans."""
    p = Piece("fiori_monumento", M, F, ao=False)
    rng = random.Random(2861)
    heads = ("YELLOW", "PINK", "WHITE", "RED", "BLUE")
    for n, (x, z, turn) in enumerate(((4.6, 8.6, -14), (13.4, 10.4, 9), (22.8, 8.2, -6), (31.6, 10.2, 16), (42.4, 8.8, -9))):
        p.box("carta_%d" % n, (x - 1.5, 0, z - 1.5), (x + 1.5, 4.6, z + 1.5), AT["PAPER"] if n % 2 else AT["CLOTH"], ALL, turn=("z", turn, (x, 0, z)))
        for m in range(6):
            u, v, w = x + rng.uniform(-1.2, 1.2) - turn * 0.06, 5.0 + rng.uniform(0, 2.4), z + rng.uniform(-1.2, 1.2)
            p.box("stelo_%d%d" % (n, m), (u - 0.2, 2.6, w - 0.2), (u + 0.2, v, w + 0.2), AT["STEM"], SIDES), p.box("fiore_%d%d" % (n, m), (u - 0.85, v, w - 0.85), (u + 0.85, v + 1.3, w + 0.85), AT[heads[(n + m) % 5]], ALL)
            p.box("cuore_%d%d" % (n, m), (u - 0.35, v + 1.3, w - 0.35), (u + 0.35, v + 1.6, w + 0.35), AT["GOLD"], SIDES + " up")
        p.box("fiocco_%d" % n, (x - 1.7, 1.6, z - 1.8), (x + 1.7, 2.4, z - 1.5), AT[("RED", "GREEN", "BLUE", "GOLD", "RED")[n]], ALL, turn=("z", turn, (x, 0, z)))
    for n, (x, z, turn) in enumerate(((9.2, 6.6, 11), (27.4, 6.2, -9), (37.2, 6.8, 7))):
        p.box("stecco_%d" % n, (x - 0.2, 0, z - 0.2), (x + 0.2, 9.4, z + 0.2), AT["WOOD"], SIDES + " up", turn=("z", turn, (x, 0, z)))
        for k, c in enumerate(("GREEN", "WHITE", "RED")):
            p.box("banderina_%d%d" % (n, k), (x + 0.2 + 1.3 * k, 6.4, z - 0.1), (x + 1.5 + 1.3 * k, 9.2, z + 0.1), AT[c], ALL, turn=("z", turn, (x, 0, z)))
    p.box("disegno", (15.9, 0, 12.4), (22.9, 5.4, 12.6), R(F, 48 * K, 6 * K, 60 * K, 15 * K), "north south up", {"south": AT["PAPER"], "up": AT["PAPER"]}, turn=("x", -13, (19, 0, 12.4)))
    p.write()


def lectern():
    """The lectern of the ceremonies: dark wood, a band of three colours down the front, the sheet, the microphone."""
    p = Piece("leggio_cerimonia", M, ao=False)
    p.box("base", (1.4, 0, 3), (14.6, 1.6, 13.4), AT["WOOD"], ALL), p.box("corpo", (3, 1.6, 5), (13, 16, 11.6), AT["WOOD"], SIDES), p.box("corpo_alto", (3, 16, 5), (13, 17.2, 11.6), AT["WOOD"], SIDES + " up")
    for k, c in enumerate(("GREEN", "WHITE", "RED")):
        p.box("banda_%d" % k, (9.5 - 1.5 * k - 0.75 + 0.75, 1.6, 4.7), (11 - 1.5 * k, 16, 5), AT[c], "north east west")
    p.box("piano", (1.6, 16.6, 3.4), (14.4, 17.8, 13), AT["WOOD"], ALL, turn=("x", 14, (8, 17.2, 8))), p.box("bordo", (1.6, 17.4, 12.2), (14.4, 18.6, 13), AT["WOOD"], ALL, turn=("x", 14, (8, 17.2, 8)))
    p.box("foglio", (4.6, 17.8, 5), (11.4, 18, 11.6), AT["PAPER"], ALL, turn=("x", 14, (8, 17.2, 8)))
    p.box("asta_microfono", (12.4, 17.6, 4.4), (12.8, 23, 4.8), AT["DARK"], SIDES + " up"), p.box("microfono", (12.1, 22.6, 4.8), (13.1, 23.8, 7), AT["DARK"], ALL), p.box("filo", (12.5, 2, 11.6), (12.8, 16, 11.9), AT["DARK"], SIDES)
    p.write()


def table(p, words, colour):
    """A table three wide with its cloth, that has something written on the side of who comes."""
    for k in range(3):
        x0, x1 = 16 * k + (0.6 if k == 0 else 0), 16 * k + (15.4 if k == 2 else 16)
        a, b = (48 - x1) * K, (48 - x0) * K
        p.box("tovaglia_%d" % k, (x0, 1.4, 1.8), (x1, 12.4, 2.2), AT[colour], "north south down" + (" west" if k == 0 else " east" if k == 2 else ""), {"north": R(F, a, words * K, b, (words + 11) * K)})
        p.box("piano_%d" % k, (x0, 11.6, 2.2), (x1, 12.4, 14.2), AT[colour], "up down south" + (" west" if k == 0 else " east" if k == 2 else ""))
        if k != 1:
            for j, z in enumerate((3, 12.4)):
                p.box("gamba_%d%d" % (k, j), (3 if k == 0 else 43.6, 0, z), (4.4 if k == 0 else 45, 11.6, z + 1.4), AT["STEEL"], SIDES)


def calls_desk():
    """The desk of who wants to know: two halves of the same size, the call of the civil service and that of the volunteers, the same leaflets on both."""
    p = Piece("banco_bandi", M, F, ao=False)
    table(p, 11, "CLOTH")
    for k, (x, c) in enumerate(((36, "BLUE"), (12, "OLIVE"))):
        for n in range(4):
            p.box("volantini_%d%d" % (k, n), (x - 2.4 + 0.2 * n, 12.4 + 0.5 * n, 5), (x + 2.4 + 0.2 * n, 12.9 + 0.5 * n, 11.4), AT["PAPER"], ALL, turn=("y", 5 * n - 7, (x, 12.4, 8)))
        p.box("titolo_%d" % k, (x - 1.6, 14.4, 6), (x + 2.8, 14.5, 7.6), AT[c], "up")
        tondo(p, "portapenne_%d" % k, x + (6.4 if k == 0 else -6.4), 7, 1.1, 12.4, 15, AT[c], top(c))
        p.box("penna_%d" % k, (x + (6.2 if k == 0 else -6.6), 15, 6.8), (x + (6.6 if k == 0 else -6.2), 17, 7.2), AT["DARK"], SIDES + " up")
    p.box("asta", (23.8, 12.4, 9.8), (24.2, 24, 10.2), AT["CHROME"], SIDES + " up"), p.box("asta_piede", (22.8, 12.4, 8.8), (25.2, 13, 11.2), AT["DARK"], ALL)
    for k, c in enumerate(("GREEN", "WHITE", "RED")):
        p.box("bandierina_%d" % k, (24.2 + 1.8 * k, 19.6, 9.95), (26 + 1.8 * k, 23.6, 10.05), AT[c], ALL)
    p.write()


def veterans():
    """The table of the club of who has done his year: two coffee pots, the little cups, the tin of biscuits, the album open, a mess tin; the kitbag beside it."""
    p = Piece("tavolo_congedati", M, F, ao=False)
    table(p, 0, "CLOTH")
    for n, (x, z, big) in enumerate(((40.6, 7.4, 1.25), (35.6, 9.4, 1.0))):
        tondo(p, "moka_%d_a" % n, x, z, 1.9 * big, 12.4, 12.4 + 2.6 * big, AT["CHROME"]), tondo(p, "moka_%d_b" % n, x, z, 1.4 * big, 12.4 + 2.6 * big, 12.4 + 3.4 * big, AT["DARK"])
        tondo(p, "moka_%d_c" % n, x, z, 1.8 * big, 12.4 + 3.4 * big, 12.4 + 6.4 * big, AT["CHROME"], top("CHROME")), p.box("pomello_%d" % n, (x - 0.4, 12.4 + 6.4 * big, z - 0.4), (x + 0.4, 13.4 + 6.4 * big, z + 0.4), AT["DARK"], ALL)
        p.box("manico_%d" % n, (x + 1.8 * big, 12.4 + 3.8 * big, z - 0.4), (x + 3.2 * big, 12.4 + 6 * big, z + 0.4), AT["DARK"], ALL)
    for n, (x, z) in enumerate(((30.6, 5.2), (31.4, 8.8), (28, 7), (28.4, 10.8))):
        tondo(p, "piattino_%d" % n, x, z, 1.25, 12.4, 12.65, AT["WHITE"], top("WHITE")), tondo(p, "tazzina_%d" % n, x, z, 0.75, 12.65, 13.9, AT["WHITE"], top("COFFEE"))
    p.box("album", (15.6, 12.4, 4.6), (24.8, 13, 10.8), AT["OLIVE"], ALL, {"up": R(F, 78 * K, 0, 94 * K, 10 * K)}, turn=("y", 6, (20, 12.4, 8)))
    tondo(p, "scatola_biscotti", 10.4, 8, 2.7, 12.4, 15.4, AT["RED"], top("GOLD")), tondo(p, "coperchio", 10.4, 8, 2.85, 15.4, 16, AT["GOLD"], top("GOLD"))
    p.box("gavetta", (3, 12.4, 5.6), (6.6, 15.6, 9.6), AT["TIN"], ALL), p.box("gavetta_coperchio", (2.8, 15.6, 5.4), (6.8, 16.2, 9.8), AT["TIN"], ALL), p.box("gavetta_manico", (4.4, 13.2, 4.6), (5.2, 15.4, 5.4), AT["STEEL"], ALL)
    p.write()


def exhibition():
    """Three photographs of a year of the draft, invented as who is in them, on a board with its two feet."""
    p = Piece("mostra_caserma", M, F, ao=False)
    for k in range(3):
        for j, (y0, y1) in enumerate(((3, 16), (16, 30))):
            x0, x1 = 16 * k + (0.4 if k == 0 else 0), 16 * k + (15.6 if k == 2 else 16)
            v0, v1 = 23 * K + (30 - y1) * K, 23 * K + (30 - y0) * K
            p.box("pannello_%d%d" % (k, j), (x0, y0, 7.4), (x1, y1, 8.6), AT["WOOD"], "north south" + (" up" if j else " down") + (" west" if k == 0 else " east" if k == 2 else ""), {"north": R(F, (48 - x1) * K, v0, (48 - x0) * K, v1)})
        p.box("bordo_%d" % k, (16 * k, 30, 7), (16 * k + 16, 31, 9), AT["WOOD"], ALL)
    for n, x in enumerate((4, 42)):
        p.box("piede_%d" % n, (x, 0, 2), (x + 2, 1.4, 14), AT["WOOD"], ALL), p.box("gamba_%d" % n, (x, 1.4, 8.6), (x + 2, 16, 10), AT["WOOD"], ALL)
    p.write()


def bunk(done):
    """The bunk of the barracks: unmade, with the blanket that hangs; or with the «cube», the mattress folded and the blankets squared on it, that who has done his year still dreams of."""
    p = Piece("branda_cubo" if done else "branda_sfatta", M, ao=False)
    for n, (x, z) in enumerate(((1, 0.6), (14, 0.6), (1, 30.4), (14, 30.4))):
        p.box("gamba_%d" % n, (x, 0, z), (x + 1, 13 if z > 16 else 9, z + 1), AT["STEEL"], ALL)
    for k in range(2):
        z0, z1 = 16 * k + (0.8 if k == 0 else 0), 16 * k + (15.2 if k else 16)
        p.box("sponda_o_%d" % k, (1, 6, z0), (1.8, 7, z1), AT["STEEL"], ALL), p.box("sponda_e_%d" % k, (14.2, 6, z0), (15, 7, z1), AT["STEEL"], ALL)
        for m in range(4):
            p.box("maglia_%d%d" % (k, m), (1.8, 6.3, z0 + 1 + 3.6 * m), (14.2, 6.6, z0 + 1.6 + 3.6 * m), AT["CHROME"], ALL)
    for n, y in enumerate((9.4, 12)):
        p.box("testiera_%d" % n, (2, y, 30.6), (14, y + 0.8, 31.2), AT["STEEL"], ALL)
    p.box("pediera", (2, 8, 0.8), (14, 8.8, 1.4), AT["STEEL"], ALL)
    if done:
        p.box("materasso_a", (1.8, 7, 17.4), (14.2, 10, 30.2), AT["STRIPES"], ALL), p.box("materasso_b", (1.8, 10, 17.8), (14.2, 13, 30.2), AT["STRIPES"], ALL)
        p.box("cubo_sotto", (3, 13, 19.4), (13, 14.6, 28.6), AT["BLANKET"], ALL), p.box("cubo_lenzuola", (3.1, 14.6, 19.5), (12.9, 16.4, 28.5), AT["SHEET"], ALL), p.box("cubo_sopra", (3, 16.4, 19.4), (13, 18.4, 28.6), AT["BLANKET"], ALL)
        p.box("cuscino", (3.6, 18.4, 21), (12.4, 20.4, 28), AT["SHEET"], ALL), p.box("berretto", (6, 20.4, 22.4), (10, 21.6, 26.4), AT["OLIVE"], ALL)
    else:
        for k in range(2):
            z0, z1 = (1.6 if k == 0 else 16), (16 if k == 0 else 30.2)
            p.box("materasso_%d" % k, (1.8, 7, z0), (14.2, 9.6, z1), AT["STRIPES"], ALL)
        p.box("lenzuolo", (1.6, 9.6, 14), (14.4, 10.2, 27), AT["SHEET"], ALL, turn=("y", 4, (8, 9.6, 20))), p.box("cuscino", (2.6, 9.9, 24.6), (11.8, 12, 29.6), AT["SHEET"], ALL, turn=("y", -17, (8, 10, 27)))
        p.box("coperta_a", (1.4, 9.7, 3), (13, 11.4, 14.4), AT["BLANKET"], ALL, turn=("y", 9, (8, 10, 9))), p.box("coperta_b", (4, 11.2, 6), (15.2, 12.8, 13), AT["BLANKET"], ALL, turn=("y", -14, (9, 11, 9))), p.box("coperta_c", (14.6, 2.6, 5), (15.4, 11.4, 12.4), AT["BLANKET"], ALL, turn=("x", 6, (15, 11, 9)))
        p.box("calza", (4, 0, 9), (6, 0.8, 13), AT["PAPER"], ALL, turn=("y", 24, (5, 0, 11)))
    p.write()


def honours():
    """The table of the second of June: a pile of copies of the Constitution, one that stands, the six little boxes with their ribbons."""
    p = Piece("tavolo_onorificenze", M, F, ao=False)
    for k in range(2):
        x0, x1 = 16 * k + (0.6 if k == 0 else 0), 16 * k + (15.4 if k == 1 else 16)
        p.box("tovaglia_%d" % k, (x0, 1.4, 1.8), (x1, 12.4, 2.2), AT["CLOTH"], "north south down" + (" west" if k == 0 else " east")), p.box("piano_%d" % k, (x0, 11.6, 2.2), (x1, 12.4, 14.2), AT["CLOTH"], "up down south" + (" west" if k == 0 else " east"))
        for j, z in enumerate((3, 12.4)):
            p.box("gamba_%d%d" % (k, j), (2 if k == 0 else 28.6, 0, z), (3.4 if k == 0 else 30, 11.6, z + 1.4), AT["STEEL"], SIDES)
        for j, c in enumerate(("GREEN", "WHITE", "RED")):
            p.box("fascia_%d%d" % (k, j), (x0, 5.4 - 1.1 * j, 1.6), (x1, 6.5 - 1.1 * j, 1.8), AT[c], "north up down" + (" west" if k == 0 else " east"))
    for n in range(7):
        p.box("costituzione_%d" % n, (22 + 0.15 * (n % 3), 12.4 + 0.5 * n, 5), (27.4 + 0.15 * (n % 3), 12.9 + 0.5 * n, 11.8), AT["PAPER"], ALL, {"up": R(F, 62 * K, 6 * K, 70 * K, 16 * K)} if n == 6 else {}, turn=("y", 4 * (n % 3) - 4, (24.7, 12.4, 8.4)))
    p.box("costituzione_in_piedi", (16.6, 12.4, 9.6), (21, 18.4, 10.1), AT["PAPER"], ALL, {"north": R(F, 62 * K, 6 * K, 70 * K, 16 * K)}, turn=("x", -10, (18.8, 12.4, 9.8)))
    for n in range(6):
        x, z = 2.2 + 4.4 * (n % 3), 4.4 + 4.6 * (n // 3)
        p.box("astuccio_%d" % n, (x, 12.4, z), (x + 3.2, 13.6, z + 3), AT["BLUE"], ALL)
        for j, c in enumerate(("GREEN", "WHITE", "RED")):
            p.box("nastrino_%d%d" % (n, j), (x + 0.7 + 0.6 * j, 13.6, z + 0.5), (x + 1.3 + 0.6 * j, 13.75, z + 1.7), AT[c], "up north south east west")
        p.box("medaglia_%d" % n, (x + 1, 13.6, z + 1.7), (x + 2.2, 13.8, z + 2.7), AT["GOLD"], ALL)
    p.write()


def leaves():
    """A heap of pine needles, leaves and a ticket, for who has to rake the yard."""
    p = Piece("foglie_caserma", M, ao=False)
    rng = random.Random(2871)
    tondo(p, "mucchio_a", 8, 8, 5.2, 0, 0.7, AT["LAUREL_D"], top("LAUREL_D")), tondo(p, "mucchio_b", 7.6, 8.4, 3.2, 0.7, 1.4, AT["LAUREL_D"], top("CRATE"))
    kinds = ("WOOD", "LAUREL", "CRATE", "GOLD", "LAUREL_D", "WOOD", "SAND")
    for n in range(46):
        a, r = rng.uniform(0, 6.28), 6.9 * rng.random() ** 0.6
        x, z = 8 + r * math.cos(a), 8 + r * math.sin(a)
        y = (1.35 if r < 3 else 0.65 if r < 5 else 0) + rng.uniform(0, 0.25)
        half, wide = rng.uniform(0.8, 1.5), rng.uniform(0.35, 0.7)
        p.box("foglia_%d" % n, (x - half, y, z - wide), (x + half, y + 0.3, z + wide), AT[kinds[n % 7]], ALL, turn=("y", rng.choice((-45, -22.5, 0, 22.5, 45)), (x, y, z)) if n % 3 else ("z", rng.choice((-22.5, 22.5)), (x, y, z)))
    p.box("scontrino", (9.6, 1.5, 5.4), (11.4, 1.7, 8.4), AT["PAPER"], ALL, turn=("y", 22.5, (10.5, 1.5, 6.9)))
    p.write()


def pieces():
    leaves()
    wreath()
    flowers()
    lectern()
    calls_desk()
    veterans()
    exhibition()
    bunk(False)
    bunk(True)
    honours()
    fence()
    sign()
    box()
    bar()
    pole()
    plaques()
    board()
    lockers()
    crates()
    window()
    pull_up()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "forze")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    textures()
    pieces()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
