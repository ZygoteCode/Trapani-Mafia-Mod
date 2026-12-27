#!/usr/bin/env python3
"""
What stands where people come to help (phase 28 [FA-27, FA-28, FA-30, FA-31, FA-33, FA-35, NC3-234]): the tent one walks into, the field kitchen, the pump on its trailer, the mast of lamps, the wash cabin, the
board of the camp, the heap of folded beds; the eight tables of the projects of the civil service, each with its name, its colour and its picture; what is picked up along a path, the marks of a trail, the crates of the food, the rocking
chair of who has a story to tell. Everything is invented: no emblem, no real association.

    python tools/gen_campo.py                    draws the textures and writes the drafts (.../block/campo)
    python tools/blockbench_mcp.py porta campo   takes them through the MCP: project, checks, exports
"""
import math
import os
import random
import shutil

from PIL import ImageFont

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW, middle as centred
from gen_rifatti import shade, tondo
from gen_vendere import lettering

M, W, P = "campo", "campo_scritte", "progetti"


def middle(d, box, text, font, size, ink):
    """Words in the middle of a box, as big as asked or as its width allows."""
    wide = (box[2] - box[0]) * 0.93
    while size > 8 and d.textlength(text, font=ImageFont.truetype(font, size)) > wide:
        size -= 1
    centred(d, box, text, font, size, ink)


K = 4
draft.SIZES.update({M: 128, W: (96 * K, 64 * K), P: (128 * K, 64 * K)})
COLOURS = (("TENT", "#2F62A6"), ("TENT_D", "#264F88"), ("CREAM", "#E8E3D2"), ("YELLOW", "#F0C93A"), ("WHITE", "#F1F0EA"), ("ALU", "#B4BABE"), ("DARK", "#2A2E32"), ("ORANGE", "#E07B2C"), ("RED", "#C2392E"), ("GREEN", "#2E8B4F"),
           ("GREEN_D", "#256B3E"), ("WOOD", "#9A744A"), ("STEEL", "#8E969B"), ("BLUE", "#3A6FB4"), ("RUBBER", "#232527"), ("GREY", "#6E767B"), ("PANE", "#A9C2CC"), ("BLANKET", "#7A6A58"), ("CARD", "#B98C5C"), ("PAPER", "#F6F2E6"),
           ("HOSE", "#3C5A78"), ("COPPER", "#B5713C"), ("POT", "#C5CACD"), ("APPLE", "#B8382F"), ("LEMON", "#E6C93C"), ("PASTA", "#E2B85C"), ("MILK", "#EEF1F2"), ("TOMATO", "#C8412F"), ("BROWN", "#6B4A30"), ("CRATE", "#5E8F5A"),
           ("BIN", "#5A7D3A"), ("BAG", "#2E3236"), ("GLASS", "#4F8A5C"), ("CAN", "#C9CED2"), ("LAMP", "#FFF4CF"), ("STRAW", "#C9A565"), ("EARTH", "#7A5C40"), ("CUSHION", "#8A3F3A"), ("OLIVE", "#666C4B"), ("CHECK", "#D7463A"),
           ("CONCRETE", "#B9B4A8"), ("SOUP", "#C8742E"), ("OLIVE_D", "#555B3D"), ("SAND", "#DCCB9A"), ("SEA", "#4F93A8"))
SIDES = "north south east west"


def spot(k):
    """Where the k-th colour is on the sheet: eight across."""
    return 16 * (k % 8), 16 * (k // 8)


NAMES = [n for n, _ in COLOURS]
AT = {name: R(M, spot(k)[0], spot(k)[1], spot(k)[0] + 16, spot(k)[1] + 16) for k, name in enumerate(NAMES)}


def top(name):
    return (M, *spot(NAMES.index(name)))


# the eight projects: who has them, the colour of the banner, that of the picture
PROGETTI = (("SPORTELLO", "FACILE", "#2B4F86", "#F2C84B"), ("PASSO", "LENTO", "#D9782F", "#FFF1D6"), ("IL SEGNALIBRO", "PERSO", "#7C2E3E", "#F0E2C4"), ("SENTIERI", "PULITI", "#3E7D45", "#F3E9B8"), ("COSE", "RITROVATE", "#B8862F", "#FFF4DC"),
            ("TERZO", "BANCO", "#3D8FB5", "#FFFFFF"), ("LA TERZA", "CASSETTA", "#B3372F", "#FFE3B0"), ("PALA", "E CAFFÈ", "#E9BE2E", "#24406E"))


def textures():
    rng = random.Random(2831)
    s = Sheet(128, 128, 9620)
    for k, (name, colour) in enumerate(COLOURS):
        base = hexc(colour)
        for y in range(16):
            for x in range(16):
                f, px = 1 + rng.uniform(-0.03, 0.03), None
                if name in ("TENT", "TENT_D", "CREAM", "CUSHION", "OLIVE_D") and (x % 2 + y % 2) == 1:
                    f *= 0.965  # the weave
                elif name == "PANE":
                    px = (*shade(base, f)[:3], 150) if (x + y) % 9 else (*shade(base, 1.25)[:3], 190)
                elif name in ("WOOD", "BROWN") and y % 5 == 0:
                    f *= 0.84
                elif name == "CRATE" and (y in (0, 5, 10, 15) or x in (0, 15)):
                    f *= 0.72
                elif name == "CARD" and (x == 7 or y == 0):
                    f *= 0.86
                elif name == "BLANKET" and y in (2, 3, 12, 13):
                    f *= 1.3
                elif name == "HOSE" and x % 3 == 0:
                    f *= 0.72
                elif name == "CHECK" and (x // 4 + y // 4) % 2:
                    px = shade(hexc("#F4F1E8"), f)
                elif name == "LAMP" and (x % 5 == 0 or y % 5 == 0):
                    f *= 0.9
                elif name == "EARTH" and rng.random() < 0.2:
                    f *= 0.8
                elif name == "STRAW" and (x + y) % 3 == 0:
                    f *= 0.86
                elif name == "CONCRETE" and rng.random() < 0.08:
                    f *= 0.88
                elif name == "SOUP" and rng.random() < 0.16:
                    px = shade(hexc(rng.choice(("#E8C24E", "#6E8F3C", "#E8D9A6"))), f)
                s.px(spot(k)[0] + x, spot(k)[1] + y, px or shade(base, f))
    s.save(M)
    words()
    projects()


def words():
    s = Sheet(96 * K, 64 * K, 9621)

    def camp(d, w, h):
        """The board of the camp: which tent is what, seen from above; the hours of the kitchen."""
        d.rectangle((0, 0, w, h), fill="#F4F1E6"), d.rectangle((0, 0, w, h * 0.15), fill="#2F62A6")
        middle(d, (0, 0, w, h * 0.15), "CAMPO DI ACCOGLIENZA", BOLD, int(h * 0.092), "#FFFFFF")
        d.rectangle((w * 0.05, h * 0.19, w * 0.62, h * 0.94), fill="#B9C99A")
        for row in range(2):
            for col in range(3):
                x, y = w * (0.08 + 0.185 * col), h * (0.24 + 0.27 * row)
                d.rectangle((x, y, x + w * 0.14, y + h * 0.18), fill="#2F62A6"), d.line((x + w * 0.07, y, x + w * 0.07, y + h * 0.18), fill="#1C3E6C", width=5)
                middle(d, (x, y, x + w * 0.14, y + h * 0.18), str(row * 3 + col + 1), BOLD, int(h * 0.11), "#FFFFFF")
        d.rectangle((w * 0.08, h * 0.78, w * 0.32, h * 0.90), fill="#E07B2C"), d.rectangle((w * 0.36, h * 0.78, w * 0.48, h * 0.90), fill="#F1F0EA"), d.rectangle((w * 0.51, h * 0.78, w * 0.59, h * 0.90), fill="#3A6FB4")
        for k, (c, text) in enumerate((("#2F62A6", "1-6 TENDE"), ("#E07B2C", "MENSA"), ("#FFFFFF", "SEGRETERIA"), ("#3A6FB4", "BAGNI"))):
            y = h * (0.22 + 0.11 * k)
            d.rectangle((w * 0.66, y, w * 0.70, y + h * 0.06), fill=c, outline="#2A2E32", width=3), middle(d, (w * 0.71, y - h * 0.02, w * 0.985, y + h * 0.08), text, NARROW, int(h * 0.066), "#23272A")
        for k, text in enumerate(("Colazione 7-9", "Pranzo 12-14", "Cena 19-21")):
            middle(d, (w * 0.64, h * (0.68 + 0.09 * k), w * 0.985, h * (0.77 + 0.09 * k)), text, NARROW, int(h * 0.062), "#23272A")
    lettering(s, 20 * K, 0, 32 * K, 22 * K, camp)

    def band(text, back, ink, font=BOLD, size=0.62):
        def paint(d, w, h):
            d.rectangle((0, 0, w, h), fill=back), middle(d, (0, 0, w, h), text, font, int(h * size), ink)
        return paint
    lettering(s, 54 * K, 0, 32 * K, 6 * K, band("PROTEZIONE CIVILE", "#F0C93A", "#24406E", NARROW, 0.84))
    lettering(s, 54 * K, 7 * K, 32 * K, 6 * K, band("CUCINA DA CAMPO", "#F1F0EA", "#C2392E", NARROW, 0.84))
    lettering(s, 54 * K, 14 * K, 16 * K, 6 * K, band("COPERTE", "#B98C5C", "#3A2A1C", BOLD, 0.62))

    def shut(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F6F3E8"), d.rectangle((w * 0.02, h * 0.03, w * 0.98, h * 0.97), outline="#C2392E", width=int(h * 0.04))
        middle(d, (0, h * 0.06, w, h * 0.34), "AREA", BOLD, int(h * 0.21), "#C2392E"), middle(d, (0, h * 0.30, w, h * 0.58), "SGOMBERATA", NARROW, int(h * 0.235), "#C2392E")
        d.rectangle((w * 0.1, h * 0.60, w * 0.9, h * 0.615), fill="#2A2E32")
        middle(d, (0, h * 0.62, w, h * 0.78), "Si riapre alle 15:00", NARROW, int(h * 0.12), "#23272A"), middle(d, (0, h * 0.77, w, h * 0.92), "Caffè e sedie in parrocchia", NARROW, int(h * 0.10), "#23272A")
    lettering(s, 0, 24 * K, 24 * K, 18 * K, shut)

    def men(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F1F0EA")
        for x, c in ((0.28, "#3A6FB4"), (0.72, "#C2392E")):
            d.ellipse((w * x - w * 0.09, h * 0.12, w * x + w * 0.09, h * 0.12 + w * 0.18), fill=c)
            d.polygon([(w * x - w * 0.10, h * 0.42), (w * x + w * 0.10, h * 0.42), (w * x + (w * 0.17 if x > 0.5 else w * 0.08), h * 0.9), (w * x - (w * 0.17 if x > 0.5 else w * 0.08), h * 0.9)], fill=c)
    lettering(s, 26 * K, 24 * K, 6 * K, 6 * K, men)

    def label(back, ink, text):
        return band(text, back, ink, BOLD, 0.6)
    for k, (back, ink, text) in enumerate((("#E2B85C", "#7A3B1E", "PASTA"), ("#C8412F", "#FFFFFF", "PELATI"), ("#EEF1F2", "#2B5C9C", "LATTE"), ("#5E8F5A", "#FFFFFF", "CECI"))):
        lettering(s, (34 + 13 * k) * K, 24 * K, 12 * K, 5 * K, label(back, ink, text))

    def mark(d, w, h):
        for k, c in enumerate(("#C2392E", "#F1F0EA", "#C2392E")):
            d.rectangle((0, h * k / 3, w, h * (k + 1) / 3), fill=c)
        middle(d, (0, h / 3, w, h * 2 / 3), "603", BOLD, int(h * 0.27), "#23272A")
    lettering(s, 34 * K, 31 * K, 6 * K, 6 * K, mark)
    s.save(W)


def picture(d, n, x0, y0, x1, y1, ink, back):
    """The picture of a project, simple as on a road sign."""
    w, h, cx, cy = x1 - x0, y1 - y0, (x0 + x1) / 2, (y0 + y1) / 2
    X, Y, t = (lambda v: x0 + w * v), (lambda v: y0 + h * v), max(3, int(w * 0.07))
    if n == 0:  # a form and a pen
        d.rectangle((X(0.18), Y(0.08), X(0.72), Y(0.92)), fill=ink)
        for k in range(4):
            d.line((X(0.27), Y(0.26 + 0.15 * k), X(0.62 if k < 3 else 0.46), Y(0.26 + 0.15 * k)), fill=back, width=t)
        d.line((X(0.56), Y(0.88), X(0.92), Y(0.40)), fill=back, width=t * 3), d.line((X(0.58), Y(0.86), X(0.90), Y(0.43)), fill=ink, width=t + 2)
    elif n == 1:  # one with a stick, arm in arm with another
        for x, big in ((0.30, 0.9), (0.62, 1.05)):
            r = 0.10 * big
            d.ellipse((X(x - r), Y(0.10), X(x + r), Y(0.10 + 2 * r)), fill=ink), d.rounded_rectangle((X(x - 0.12), Y(0.34), X(x + 0.12), Y(0.70)), int(w * 0.06), fill=ink)
            d.line((X(x - 0.05), Y(0.68), X(x - 0.09), Y(0.94)), fill=ink, width=t + 2), d.line((X(x + 0.05), Y(0.68), X(x + 0.09), Y(0.94)), fill=ink, width=t + 2)
        d.line((X(0.38), Y(0.46), X(0.56), Y(0.46)), fill=ink, width=t + 2), d.line((X(0.14), Y(0.52), X(0.10), Y(0.94)), fill=ink, width=t)
    elif n == 2:  # an open book with its ribbon
        d.polygon([(X(0.06), Y(0.24)), (X(0.48), Y(0.34)), (X(0.48), Y(0.86)), (X(0.06), Y(0.76))], fill=ink), d.polygon([(X(0.94), Y(0.24)), (X(0.52), Y(0.34)), (X(0.52), Y(0.86)), (X(0.94), Y(0.76))], fill=ink)
        for k in range(3):
            d.line((X(0.14), Y(0.38 + 0.12 * k), X(0.41), Y(0.44 + 0.12 * k)), fill=back, width=max(2, t // 2))
        d.polygon([(X(0.66), Y(0.12)), (X(0.78), Y(0.12)), (X(0.78), Y(0.62)), (X(0.72), Y(0.54)), (X(0.66), Y(0.62))], fill="#E8B23C")
    elif n == 3:  # a path towards a tree
        d.polygon([(X(0.10), Y(0.95)), (X(0.52), Y(0.95)), (X(0.62), Y(0.55)), (X(0.56), Y(0.55))], fill=ink)
        d.ellipse((X(0.56), Y(0.06), X(0.96), Y(0.50)), fill=ink), d.rectangle((X(0.73), Y(0.46), X(0.79), Y(0.70)), fill=ink), d.line((X(0.04), Y(0.56), X(0.96), Y(0.56)), fill=ink, width=max(2, t // 2))
    elif n == 4:  # an amphora
        d.polygon([(X(0.40), Y(0.06)), (X(0.60), Y(0.06)), (X(0.58), Y(0.26)), (X(0.74), Y(0.44)), (X(0.66), Y(0.74)), (X(0.53), Y(0.95)), (X(0.47), Y(0.95)), (X(0.34), Y(0.74)), (X(0.26), Y(0.44)), (X(0.42), Y(0.26))], fill=ink)
        d.arc((X(0.16), Y(0.10), X(0.46), Y(0.50)), 90, 290, fill=ink, width=t), d.arc((X(0.54), Y(0.10), X(0.84), Y(0.50)), 250, 90, fill=ink, width=t)
        d.line((X(0.31), Y(0.52), X(0.69), Y(0.52)), fill=back, width=t)
    elif n == 5:  # a desk with a pencil that stands on it
        d.rectangle((X(0.08), Y(0.50), X(0.92), Y(0.60)), fill=ink), d.line((X(0.18), Y(0.60), X(0.12), Y(0.95)), fill=ink, width=t + 2), d.line((X(0.82), Y(0.60), X(0.88), Y(0.95)), fill=ink, width=t + 2)
        d.polygon([(X(0.44), Y(0.50)), (X(0.56), Y(0.50)), (X(0.56), Y(0.18)), (X(0.50), Y(0.06)), (X(0.44), Y(0.18))], fill="#F2C84B"), d.polygon([(X(0.47), Y(0.12)), (X(0.53), Y(0.12)), (X(0.50), Y(0.06))], fill="#2A2E32")
    elif n == 6:  # a crate full of apples
        for k in range(4):
            d.ellipse((X(0.12 + 0.19 * k), Y(0.22 + 0.05 * (k % 2)), X(0.33 + 0.19 * k), Y(0.52 + 0.05 * (k % 2))), fill="#E8573C" if k % 2 else "#8DB04A")
        for k in range(3):
            d.rectangle((X(0.08), Y(0.46 + 0.165 * k), X(0.92), Y(0.58 + 0.165 * k)), fill=ink)
        for x in (0.08, 0.84):
            d.rectangle((X(x), Y(0.42), X(x + 0.08), Y(0.94)), fill=ink)
    else:  # a shovel and a cup
        d.line((X(0.28), Y(0.06), X(0.28), Y(0.60)), fill=ink, width=t + 1), d.line((X(0.16), Y(0.08), X(0.40), Y(0.08)), fill=ink, width=t + 1)
        d.polygon([(X(0.12), Y(0.54)), (X(0.44), Y(0.54)), (X(0.42), Y(0.80)), (X(0.28), Y(0.96)), (X(0.14), Y(0.80))], fill=ink)
        d.rounded_rectangle((X(0.54), Y(0.56), X(0.84), Y(0.90)), int(w * 0.05), fill=ink), d.arc((X(0.76), Y(0.60), X(0.98), Y(0.82)), 270, 90, fill=ink, width=t)
        for k in range(2):
            d.arc((X(0.58 + 0.12 * k), Y(0.24), X(0.68 + 0.12 * k), Y(0.50)), 270 if k else 90, 90 if k else 270, fill=ink, width=max(2, t // 2))


def projects():
    s = Sheet(128 * K, 64 * K, 9622)
    for n, (first, second, back, ink) in enumerate(PROGETTI):
        def banner(d, w, h, n=n, first=first, second=second, back=back, ink=ink):
            d.rectangle((0, 0, w, h), fill=back)
            picture(d, n, w * 0.16, h * 0.07, w * 0.84, h * 0.41, ink, back)
            middle(d, (0, h * 0.44, w, h * 0.57), first, NARROW, int(h * (0.105 if len(first) < 10 else 0.082)), ink), middle(d, (0, h * 0.55, w, h * 0.68), second, NARROW, int(h * (0.105 if len(second) < 10 else 0.10)), ink)
            d.rectangle((w * 0.12, h * 0.70, w * 0.88, h * 0.705), fill=ink)
            middle(d, (0, h * 0.71, w, h * 0.79), "SERVIZIO", NARROW, int(h * 0.056), ink), middle(d, (0, h * 0.77, w, h * 0.85), "CIVILE", NARROW, int(h * 0.056), ink)
            for k, c in enumerate(("#2C8A4B", "#F2F0E8", "#C4342D")):
                d.rectangle((w * k / 3, h * 0.93, w * (k + 1) / 3, h), fill=c)
        lettering(s, 14 * n * K, 0, 14 * K, 28 * K, banner)

        def cloth(d, w, h, n=n, first=first, second=second, back=back, ink=ink):
            d.rectangle((0, 0, w, h), fill=back)
            picture(d, n, w * 0.03, h * 0.12, w * 0.03 + h * 0.76, h * 0.88, ink, back)
            middle(d, (w * 0.20, 0, w * 0.99, h), first + " " + second, NARROW, int(h * (0.62 if len(first + second) < 14 else 0.50)), ink)
        lettering(s, 32 * (n % 4) * K, (30 + 10 * (n // 4)) * K, 32 * K, 9 * K, cloth)
    s.save(P)


# ------------------------------------------------------------------ drawing in more than one cell

def cut(a, b):
    """The multiples of sixteen between two numbers, with them."""
    out, v = [a], math.floor(a / 16) * 16 + 16
    while v < b - 1e-6:
        out.append(v)
        v += 16
    return out + [b]


def slab(p, name, a, b, paint, faces=ALL, other=None):
    """A straight box as long as one wants, cut where the cells end; the faces between two pieces are left out."""
    xs, ys, zs = (cut(a[k], b[k]) for k in range(3))
    for i in range(len(xs) - 1):
        for j in range(len(ys) - 1):
            for k in range(len(zs) - 1):
                out = {"west": i == 0, "east": i == len(xs) - 2, "down": j == 0, "up": j == len(ys) - 2, "north": k == 0, "south": k == len(zs) - 2}
                f = " ".join(s for s in faces.split() if out[s])
                if f:
                    p.box("%s_%d%d%d" % (name, i, j, k), (xs[i], ys[j], zs[k]), (xs[i + 1], ys[j + 1], zs[k + 1]), paint, f, {s: v for s, v in (other or {}).items() if s in f})


def lettered(p, name, x0, x1, y0, y1, z, area, thick, paint, faces="north"):
    """A board seen from the north with a picture as wide as it is, cut where the cells end: the east is on the left of who reads. area: the sheet, and where on it, in units."""
    sheet, u0, v0, u1, v1 = area
    for i, (a, b) in enumerate(zip(cut(x0, x1), cut(x0, x1)[1:])):
        for j, (c, d) in enumerate(zip(cut(y0, y1), cut(y0, y1)[1:])):
            ua, ub = u0 + (x1 - b) / (x1 - x0) * (u1 - u0), u0 + (x1 - a) / (x1 - x0) * (u1 - u0)
            va, vb = v0 + (y1 - d) / (y1 - y0) * (v1 - v0), v0 + (y1 - c) / (y1 - y0) * (v1 - v0)
            face = R(sheet, ua * K, va * K, ub * K, vb * K)
            other = {"north": face}
            if "south" in faces.split():
                back_a, back_b = u0 + (a - x0) / (x1 - x0) * (u1 - u0), u0 + (b - x0) / (x1 - x0) * (u1 - u0)
                other["south"] = R(sheet, back_a * K, va * K, back_b * K, vb * K)
            p.box("%s_%d%d" % (name, i, j), (a, c, z), (b, d, z + thick), paint, ALL, other)


def deep(p, cells):
    p.sposta(dz=-16 * (cells - 1)).write()


# ------------------------------------------------------------------ the camp

def tent(name="tenda_campo", cloth="TENT", dark="TENT_D", band="YELLOW", sign=True):
    """Four steps wide and five deep, high enough to stand in: walls, two slopes, the door open with its flaps rolled up, windows of clear plastic, a ridge pole with a lamp. Inside it is empty: what is there is put there by who needs it."""
    p = Piece(name, M, W, ao=False)
    eave, ridge, wide, long_ = 24, 45, 64, 80
    for n, x in enumerate((1, 61.8)):
        out = "west" if n == 0 else "east"
        for j in range(5):
            z0, z1 = 16 * j, 16 * j + 16
            for lev, (y0, y1) in enumerate(((0, 16), (16, eave))):
                p.box("telo_%d%d%d" % (n, j, lev), (x, y0, z0), (x + 1.2, y1, z1), AT[cloth], "east west" + (" down" if lev == 0 else ""), {"east" if n == 0 else "west": AT["CREAM"]})
            if j in (1, 3):
                a = x - 0.25 if n == 0 else x + 1.2
                p.box("finestra_%d%d" % (n, j), (a, 9, z0 + 3), (a + 0.25, 16, z0 + 13), AT["CREAM"], out), p.box("finestra_a%d%d" % (n, j), (a, 16, z0 + 3), (a + 0.25, 19, z0 + 13), AT["CREAM"], out)
                b = a - 0.05 if n == 0 else a + 0.05
                p.box("luce_%d%d" % (n, j), (b, 10, z0 + 4), (b + 0.25, 16, z0 + 12), AT["PANE"], "east west"), p.box("luce_a%d%d" % (n, j), (b, 16, z0 + 4), (b + 0.25, 18, z0 + 12), AT["PANE"], "east west")
            a = x - 0.15 if n == 0 else x + 1.2
            p.box("banda_%d%d" % (n, j), (a, 20.4, z0), (a + 0.15, 22.8, z1), AT[band], out)
            for q, z in enumerate((z0 + 2, z0 + 10)):  # the pegs along the ground
                p.box("picchetto_%d%d%d" % (n, j, q), (x - 0.9 if n == 0 else x + 1.3, 0, z), (x - 0.1 if n == 0 else x + 2.1, 2.2, z + 0.8), AT["ALU"], ALL)
    rise, run = ridge - eave, wide / 2 - 1
    slope = math.degrees(math.atan2(rise, run))
    half = 16 / math.cos(math.radians(slope)) / 2 + 0.35
    for j in range(5):
        z0, z1 = 16 * j, 16 * j + 16
        for k in range(4):
            cx = 16 * k + 8
            y = eave + rise * ((cx - 1) if k < 2 else (wide - 1 - cx)) / run + 0.4
            p.box("tetto_%d%d" % (j, k), (cx - half, y - 0.5, z0), (cx + half, y + 0.5, z1), AT[dark] if j % 2 else AT[cloth], ALL, {"down": AT["CREAM"]}, turn=("z", slope if k < 2 else -slope, (cx, y, z0 + 8)))
        p.box("colmo_%d" % j, (31, ridge + 0.2, z0), (33, ridge + 1.2, z1), AT[dark], ALL)
        p.box("trave_%d" % j, (31.6, ridge - 1.4, z0), (32.4, ridge - 0.6, z1), AT["ALU"], ALL)
    # the two ends: strips that follow the slopes
    for end, z in enumerate((0.2, long_ - 1.4)):
        out, inn = ("north", "south") if end == 0 else ("south", "north")
        for n, (x0, x1) in enumerate(((1, 16), (48, 63)) if end == 0 else ((1, 63),)):
            slab(p, "testa_%d%d" % (end, n), (x0, 0, z), (x1, eave, z + 1.2), AT[cloth], "north south down", {inn: AT["CREAM"]})
        steps = 7
        for s in range(steps):
            y0, y1 = eave + rise * s / steps, eave + rise * (s + 1) / steps
            inset = run * (s + 0.55) / steps
            x0, x1 = 1 + inset, 63 - inset
            for n, (a, b) in enumerate(((x0, 16), (48, x1)) if end == 0 and y0 < 33 else ((x0, x1),)):
                if b - a > 0.3:
                    slab(p, "timpano_%d%d%d" % (end, s, n), (a, y0, z), (b, y1, z + 1.2), AT[dark] if s > 3 else AT[cloth], "north south", {inn: AT["CREAM"]})
    slab(p, "architrave", (16, 33, 0.1), (48, 35, 1.5), AT["CREAM"], ALL)
    if sign:
        lettered(p, "insegna", 20, 44, 35.2, 39.7, 0.0, (W, 54, 0, 86, 6), 0.3, AT[band])
    for n, x in enumerate((13.6, 48)):  # the flaps, rolled up and tied
        p.box("lembo_%d" % n, (x, 1, 1.5), (x + 2.4, 16, 4), AT["CREAM"], ALL), p.box("lembo_a%d" % n, (x, 16, 1.5), (x + 2.4, 32, 4), AT["CREAM"], ALL)
        for q, y in enumerate((8, 22)):
            p.box("laccio_%d%d" % (n, q), (x - 0.2, y, 1.3), (x + 2.6, y + 1, 4.2), AT[band], SIDES)
    p.box("finestra_dietro", (24, 34.2, 79.3), (32, 38, 79.5), AT["PANE"], "north south"), p.box("finestra_dietro_a", (32, 34.2, 79.3), (40, 38, 79.5), AT["PANE"], "north south")
    for n, (x, z) in enumerate(((2.4, 2), (60.8, 2), (2.4, 39.5), (60.8, 39.5), (2.4, 77.4), (60.8, 77.4))):
        for q in range(2):
            p.box("palo_%d%d" % (n, q), (x, 16 * q, z), (x + 0.9, 16 if q == 0 else eave + 0.6, z + 0.9), AT["ALU"], SIDES)
    p.box("filo", (31.9, 40.6, 40), (32.1, 43.6, 40.2), AT["DARK"], SIDES), p.box("lampadina", (31.1, 38.4, 39.2), (32.9, 40.6, 41), AT["LAMP"], ALL)
    deep(p, 5)


def kitchen():
    """The kitchen on its trailer: two big pots in their wells, the hot plate, the taps of the gas, the shelf of the trays, the ladles that hang, the awning striped with the name."""
    p = Piece("cucina_campo", M, W, ao=False)
    slab(p, "telaio", (1, 6, 8), (47, 7.6, 28), AT["GREY"], ALL)
    for n, x in enumerate((13, 34)):
        for s, z in enumerate((8.2, 25.4)):
            tyre(p, "ruota_%d%d" % (n, s), x, 4.4, z, 4.4, 2.4)
    for n, x in enumerate((3, 43.4)):
        p.box("piede_%d" % n, (x, 0, 9), (x + 1.6, 6, 10.6), AT["STEEL"], SIDES), p.box("piattello_%d" % n, (x - 0.8, 0, 8.2), (x + 2.4, 0.6, 11.4), AT["DARK"], ALL)
    slab(p, "mobile", (2, 7.6, 9), (46, 17, 27.6), AT["POT"], ALL)
    slab(p, "piano", (1.4, 17, 8.2), (46.6, 18, 28), AT["ALU"], ALL)
    for n, x in enumerate((4, 14.4, 24.8, 35.2)):  # the doors of the ovens, with their handles
        slab(p, "sportello_%d" % n, (x, 9, 8.7), (x + 9, 15.4, 9), AT["STEEL"], "north up down east west"), slab(p, "maniglia_%d" % n, (x + 1.6, 13.8, 8.1), (x + 7.4, 14.4, 8.7), AT["DARK"], ALL)
    for n, x in enumerate((4.4, 11.6, 18.8, 26, 33.2, 40.4)):
        p.box("manopola_%d" % n, (x, 15.7, 8.3), (x + 1.2, 16.8, 9), AT["RED"], ALL)
    for n, (x, r) in enumerate(((8, 5.6), (24, 5.6))):
        tondo(p, "pentola_%d" % n, x, 17.6, r, 18, 24.6, AT["POT"], top("SOUP")), tondo(p, "orlo_%d" % n, x, 17.6, r + 0.4, 24, 24.8, AT["ALU"], top("SOUP"))
        for s in (-1, 1):
            p.box("ansa_%d%d" % (n, s), (x + s * (r + 1) - 0.8, 21.4, 16.2), (x + s * (r + 1) + 0.8, 22.4, 19), AT["DARK"], ALL)
    p.box("piastra", (33.4, 18, 11), (46, 19, 24), AT["DARK"], ALL)
    for n, (x, z) in enumerate(((35, 13), (40, 13.4), (36, 18), (41, 18.6))):
        p.box("panino_%d" % n, (x, 19, z), (x + 3.6, 20.2, z + 2.8), AT["STRAW"], ALL)
    for n, (x, z) in enumerate(((1.6, 9), (45.4, 9), (1.6, 26.6), (45.4, 26.6))):
        slab(p, "montante_%d" % n, (x, 18, z), (x + 1, 41 if z > 20 else 40.4, z + 1), AT["ALU"], SIDES)
    slab(p, "fondo", (2.4, 31, 27), (45.6, 38, 27.6), AT["CREAM"], "north south down")
    slab(p, "mensola", (3, 30, 22), (45, 30.8, 27), AT["ALU"], ALL)
    for n in range(5):
        p.box("vassoi_%d" % n, (33.6, 30.8 + 0.7 * n, 22.6), (44, 31.3 + 0.7 * n, 26.8), AT[("BLUE", "ORANGE")[n % 2]], ALL)
    for n in range(4):
        tondo(p, "tazza_%d" % n, 5.6 + 3 * n, 24.6, 1.1, 30.8, 33, AT["WHITE"], top("WHITE"))
    slab(p, "barra", (4, 37, 21.6), (44, 37.6, 22.2), AT["STEEL"], ALL)
    for n, (x, long_) in enumerate(((7, 9), (12.4, 8), (19, 9.6), (23.6, 7.6), (28.6, 8.6))):
        y = 37 - long_
        slab(p, "mestolo_%d" % n, (x, y, 21.8), (x + 0.5, 37, 22.2), AT["STEEL"], SIDES)
        p.box("coppa_%d" % n, (x - 1, y - 1.4, 20.8), (x + 1.5, y, 23.2), AT["POT"], ALL)
    for k in range(3):  # the awning, out towards who queues
        x0, x1 = 16 * k, 16 * k + 16
        for q in range(2):
            a, b = x0 + 8 * q, x0 + 8 * q + 8
            paint = AT["ORANGE"] if (2 * k + q) % 2 else AT["WHITE"]
            p.box("tenda_%d%d" % (k, q), (a, 39.6, 1), (b, 40.6, 16), paint, ALL, turn=("x", 9, (x0 + 8, 41, 16))), p.box("tetto_%d%d" % (k, q), (a, 40.6, 16), (b, 41.6, 29), paint, ALL)
    lettered(p, "scritta", 8, 40, 34.2, 38.8, 1.4, (W, 54, 7, 86, 13), 0.5, AT["WHITE"])
    slab(p, "traversa", (1.6, 39.4, 9), (46.4, 41, 10), AT["ALU"], ALL)
    for n, x in enumerate((8.6, 38.6)):  # the sign hangs from the bar by two straps
        p.box("reggi_%d" % n, (x, 38, 1.6), (x + 0.8, 38.8, 9.4), AT["STEEL"], ALL), p.box("reggi_su_%d" % n, (x, 38.8, 9), (x + 0.8, 39.6, 9.4), AT["STEEL"], ALL)
    slab(p, "camino", (42.4, 41.6, 24), (44.4, 47, 26), AT["STEEL"], ALL)
    slab(p, "timone", (46, 6.2, 17), (47.8, 7.2, 19), AT["GREY"], ALL)
    deep(p, 2)


def tyre(p, name, x, y, z, r, wide):
    """A wheel that stands along x: eight sides, the hub."""
    for n in range(4):
        half = r * math.tan(math.pi / 8)
        p.box("%s_%d" % (name, n), (x - half, y - r, z), (x + half, y + r, z + wide), AT["RUBBER"], ALL, turn=("z", 45 * n - 45, (x, y, z)) if n != 1 else None)
    p.box(name + "_mozzo", (x - r * 0.42, y - r * 0.42, z - 0.15), (x + r * 0.42, y + r * 0.42, z + wide + 0.15), AT["ALU"], "north south")


def pump():
    """The pump that empties a flooded street: a yellow engine on two wheels, the thick ribbed hose that goes down into the water, the blue one that takes it away, the gauge."""
    p = Piece("idrovora", M, ao=False)
    slab(p, "telaio", (3, 5, 2.6), (44, 6.4, 13.4), AT["DARK"], ALL)
    for s, z in enumerate((0.4, 13.2)):
        tyre(p, "ruota_%d" % s, 22, 4.6, z, 4.6, 2.4)
    slab(p, "timone", (44, 5.2, 7.2), (47.6, 6.2, 8.8), AT["DARK"], ALL), p.box("piede", (45, 0, 7.4), (46.4, 5.2, 8.6), AT["STEEL"], SIDES)
    slab(p, "motore", (16.6, 6.4, 3), (36, 16, 13), AT["YELLOW"], ALL), slab(p, "cofano", (17.6, 16, 3.6), (35, 20.6, 12.4), AT["YELLOW"], ALL)
    for n in range(5):
        slab(p, "feritoia_%d" % n, (19, 8 + 1.6 * n, 2.8), (29, 8.8 + 1.6 * n, 3), AT["DARK"], "north"), slab(p, "feritoia_b%d" % n, (19, 8 + 1.6 * n, 13), (29, 8.8 + 1.6 * n, 13.2), AT["DARK"], "south")
    p.box("quadro", (32.2, 10, 2.7), (35.4, 15, 3), AT["DARK"], "north"), p.box("manometro", (32.8, 12.2, 2.5), (34.8, 14.2, 2.7), AT["WHITE"], "north east west up down"), p.box("bottone", (33.2, 10.6, 2.4), (34.2, 11.6, 2.7), AT["RED"], ALL)
    p.box("scarico", (30, 20.6, 9), (31.4, 26, 10.4), AT["STEEL"], ALL), p.box("scarico_tappo", (29.4, 26, 8.6), (32, 26.6, 10.8), AT["DARK"], ALL)
    for n, x in enumerate((18, 34)):
        p.box("golfare_%d" % n, (x - 0.5, 20.6, 7.4), (x + 0.5, 22.6, 8.6), AT["DARK"], ALL)
    # the body of the pump, round, with its two mouths
    for n in range(4):
        p.box("chiocciola_%d" % n, (10.6 - 2.3, 11 - 5.6, 4.4), (10.6 + 2.3, 11 + 5.6, 11.6), AT["BLUE"], ALL, turn=("z", 45 * n - 45, (10.6, 11, 8)) if n != 1 else None)
    p.box("bocca", (9, 9.4, 1.2), (12.2, 12.6, 4.4), AT["STEEL"], ALL), p.box("bocca_su", (9.2, 16, 6.6), (12, 18.6, 9.4), AT["STEEL"], ALL)
    # the ribbed hose: out, down, along the ground to its strainer
    for n, (a, b) in enumerate((((9.2, 6.0, -0.4), (12, 9.6, 1.4)), ((9.2, 0.4, -0.8), (12, 6.2, 1.6)), ((4.6, 0, -0.6), (9.4, 2.8, 2.0)), ((0.4, 0, -0.8), (4.6, 3.0, 2.2)))):
        p.box("aspirazione_%d" % n, (a[0], a[1], max(0, a[2])), b, AT["RUBBER"] if n < 3 else AT["STEEL"], ALL)
    # the flat blue one, rolled at the end
    p.box("mandata_a", (9.4, 18.6, 6.8), (11.8, 20, 12.6), AT["HOSE"], ALL), p.box("mandata_b", (9.4, 16, 12.6), (11.8, 20, 14), AT["HOSE"], ALL), p.box("mandata_c", (9.4, 0.8, 12.9), (11.8, 16, 14), AT["HOSE"], ALL), p.box("mandata_d", (0.6, 0, 11.4), (11.8, 0.8, 14), AT["HOSE"], ALL)
    p.write()


def lamps():
    """The mast of lamps on its little trailer: four floodlights at the top, the legs out."""
    p = Piece("torre_faro_campo", M, ao=False)
    p.box("base", (2.6, 3.4, 3), (13.4, 10.6, 13), AT["YELLOW"], ALL), p.box("base_su", (3.4, 10.6, 3.8), (12.6, 12, 12.2), AT["DARK"], ALL)
    for n in range(4):
        p.box("griglia_%d" % n, (4, 5 + 1.3 * n, 2.8), (9, 5.6 + 1.3 * n, 3), AT["DARK"], "north")
    p.box("quadro", (10, 5.4, 2.7), (12.4, 9.4, 3), AT["DARK"], "north"), p.box("spia", (10.8, 7.6, 2.5), (11.6, 8.4, 2.7), AT["GREEN"], ALL)
    for n, (x, z) in enumerate(((0.2, 0.2), (14.4, 0.2), (0.2, 14.4), (14.4, 14.4))):
        p.box("gamba_%d" % n, (x, 0, z), (x + 1.4, 5, z + 1.4), AT["STEEL"], ALL), p.box("piattello_%d" % n, (max(0, x - 0.6), 0, max(0, z - 0.6)), (min(16, x + 2), 0.6, min(16, z + 2)), AT["DARK"], ALL)
    for s, x in enumerate((1.2, 13.2)):
        p.box("braccio_%d" % s, (x, 3.6, 1.6), (x + 1.6, 4.8, 14.4), AT["STEEL"], ALL)
    for n, (y0, y1, w) in enumerate(((12, 16, 1.5), (16, 32, 1.5), (32, 48, 1.1), (48, 58, 0.8))):
        p.box("palo_%d" % n, (8 - w, y0, 8 - w), (8 + w, y1, 8 + w), AT["ALU"], SIDES)
    p.box("collare_a", (6, 31, 6), (10, 32, 10), AT["DARK"], ALL), p.box("collare_b", (6.4, 47, 6.4), (9.6, 48, 9.6), AT["DARK"], ALL)
    p.box("traversa", (0.6, 57.4, 7.2), (15.4, 58.8, 8.8), AT["STEEL"], ALL)
    for n, (x, z, turn) in enumerate(((0.4, 3.4, 24), (9, 3.4, 24), (0.4, 9.6, -24), (9, 9.6, -24))):
        side = "north" if turn > 0 else "south"
        p.box("staffa_%d" % n, (x + 2.6, 58.4, 5.4 if turn > 0 else 8.6), (x + 4, 60.4, 7.4 if turn > 0 else 10.6), AT["STEEL"], ALL)
        p.box("faro_%d" % n, (x, 58.8, z), (x + 6.6, 63.4, z + 3), AT["DARK"], ALL, {side: AT["LAMP"]}, turn=("x", turn / 2, (x + 3.3, 61, z + 1.5)))
    p.write()


def cabin():
    """The wash cabin of a camp: blue, with its white roof, the door with the bolt, the little pipe."""
    p = Piece("bagno_campo", M, W, ao=False)
    p.box("base", (0.4, 0, 0.4), (15.6, 1.6, 15.6), AT["DARK"], ALL)
    for n, (y0, y1) in enumerate(((1.6, 16), (16, 32), (32, 37))):
        p.box("cabina_%d" % n, (0.9, y0, 1.2), (15.1, y1, 15.1), AT["BLUE"], SIDES)
        for s, (x, z) in enumerate(((0.5, 0.8), (14.3, 0.8), (0.5, 14.3), (14.3, 14.3))):
            p.box("spigolo_%d%d" % (n, s), (x, y0, z), (x + 1.2, y1, z + 1.2), AT["WHITE"], SIDES)
    for n, (y0, y1) in enumerate(((2.6, 16), (16, 32), (32, 35.4))):
        p.box("porta_%d" % n, (2.6, y0, 0.9), (13.4, y1, 1.2), AT["WHITE"], "north east west" + (" down" if n == 0 else " up" if n == 2 else ""))
    p.box("specchiatura", (3.8, 5, 0.75), (12.2, 14.6, 0.9), AT["CREAM"], "north up down east west"), p.box("maniglia", (3.4, 17.6, 0.3), (4.4, 20.6, 0.9), AT["DARK"], ALL), p.box("chiuso", (3.2, 21.4, 0.6), (5, 22.6, 0.9), AT["GREEN"], ALL)
    p.box("pittogramma", (5.6, 24.4, 0.7), (11, 29.8, 0.9), AT["WHITE"], ALL, {"north": R(W, 26 * K, 24 * K, 32 * K, 30 * K)})
    for n in range(4):
        p.box("sfiato_%d" % n, (0.75, 32.6 + n, 4), (0.9, 33.1 + n, 12), AT["DARK"], "west"), p.box("sfiato_b%d" % n, (15.1, 32.6 + n, 4), (15.25, 33.1 + n, 12), AT["DARK"], "east")
    p.box("tetto", (0, 37, 0.2), (16, 38.4, 16), AT["WHITE"], ALL), p.box("tetto_su", (1.4, 38.4, 1.8), (14.6, 39.6, 14.6), AT["CREAM"], ALL), p.box("camino", (11.6, 39.6, 11.6), (13.2, 44, 13.2), AT["GREY"], ALL)
    p.write()


def signs():
    p = Piece("cartello_sgomberato", M, W, ao=False)
    for n, x in enumerate((0.8, 14)):
        for s, (z, turn) in enumerate(((6.4, 13), (8.4, -13))):
            p.box("gamba_%d%d" % (n, s), (x, 0, z), (x + 1.2, 16, z + 1.2), AT["WOOD"], ALL, turn=("x", turn, (8, 19, 8))), p.box("gamba_a%d%d" % (n, s), (x, 16, z), (x + 1.2, 19, z + 1.2), AT["WOOD"], ALL, turn=("x", turn, (8, 19, 8)))
    for n, (y0, y1, v0, v1) in enumerate(((7, 16, 30.75, 42), (16, 21.4, 24, 30.75))):
        p.box("pannello_%d" % n, (0.2, y0, 5.6), (15.8, y1, 6.4), AT["WHITE"], ALL, {"north": R(W, 0, v0 * K, 24 * K, v1 * K)}, turn=("x", 13, (8, 19, 8)))
    p.box("cerniera", (0.6, 18.4, 6.4), (15.4, 19.4, 9.6), AT["WOOD"], ALL)
    p.box("lampada_base", (5.8, 19.4, 6), (10.2, 19.9, 10), AT["DARK"], ALL), p.box("lampada", (6.6, 19.8, 6.6), (9.4, 23, 9.4), AT["ORANGE"], ALL)
    p.write()

    p = Piece("totem_campo", M, W, ao=False)
    for n, x in enumerate((1, 29.4)):
        for q in range(2):
            p.box("montante_%d%d" % (n, q), (x, 16 * q, 7.4), (x + 1.6, 16 * q + (16 if q == 0 else 15.4), 9), AT["ALU"], SIDES + (" up" if q else ""))
        p.box("piede_%d" % n, (x - 0.4, 0, 2.6), (x + 2, 1.2, 13.8), AT["DARK"], ALL)
    lettered(p, "mappa", 0.6, 31.4, 9.4, 30.2, 6.6, (W, 20, 0, 52, 22), 0.8, AT["TENT"])
    p.write()


def beds():
    """Folded beds one on the other, blankets, a box that says so, a lamp."""
    p = Piece("pila_brandine", M, W, ao=False)
    for n in range(4):
        y = 2.2 * n
        p.box("telaio_%d" % n, (0.6, y, 2), (15.4, y + 0.7, 9), AT["ALU"], ALL), p.box("tela_%d" % n, (1.2, y + 0.7, 2.4), (14.8, y + 2.1, 8.6), AT["OLIVE"] if n % 2 else AT["TENT"], ALL)
    for n in range(4):
        p.box("coperta_%d" % n, (1.6 + 0.3 * (n % 2), 8.8 + 1.5 * n, 2.6), (8.6 + 0.3 * (n % 2), 10.3 + 1.5 * n, 8.2), AT["BLANKET"], ALL)
    p.box("cuscino", (9.6, 8.8, 3), (14.8, 11.4, 8), AT["WHITE"], ALL, turn=("y", 9, (12, 9, 5)))
    p.box("scatola", (1.4, 0, 9.8), (14.4, 8.4, 15.6), AT["CARD"], ALL, {"south": R(W, 54 * K, 14 * K, 70 * K, 20 * K), "north": AT["CARD"]}), p.box("nastro", (7, 8.4, 9.8), (8.6, 8.5, 15.6), AT["STRAW"], "up")
    p.box("lanterna", (4, 8.4, 11.2), (7, 9.2, 14.2), AT["DARK"], ALL), p.box("lanterna_vetro", (4.4, 9.2, 11.6), (6.6, 12, 13.8), AT["LAMP"], ALL), p.box("lanterna_su", (4, 12, 11.2), (7, 12.8, 14.2), AT["DARK"], ALL)
    p.write()


# ------------------------------------------------------------------ the projects

def desk(n):
    """The table of a project: the cloth with its name, the leaflets, what they use; beside it the banner that stands by itself."""
    p = Piece("banco_progetto_%d" % n, M, P, ao=False)
    back = R(P, (14 * n + 0.6) * K, 25.4 * K, (14 * n + 1.6) * K, 25.9 * K)
    u, v = 32 * (n % 4), 30 + 10 * (n // 4)
    lettered(p, "tovaglia", 0.6, 31.4, 3.4, 12.4, 1.8, (P, u, v, u + 32, v + 9), 0.4, back)
    slab(p, "piano", (0.6, 11.8, 2.2), (31.4, 12.4, 14.2), back, "up down south east west")
    for k, (x, z) in enumerate(((1.6, 3), (29.2, 3), (1.6, 12.4), (29.2, 12.4))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.2, 11.8, z + 1.2), AT["ALU"], SIDES)
    for k in range(3):
        p.box("volantini_%d" % k, (24 + 0.2 * k, 12.4 + 0.4 * k, 4.4), (28.6 + 0.2 * k, 12.8 + 0.4 * k, 10.8), AT["PAPER"], ALL, turn=("y", 5 * k - 6, (26, 12.4, 7.6)))
    p.box("registro", (12.4, 12.4, 4.6), (15.9, 13, 9), AT["PAPER"], ALL), p.box("registro_b", (16.1, 12.4, 4.6), (19.6, 13, 9), AT["PAPER"], ALL), p.box("penna", (13, 13, 6), (15.4, 13.3, 6.4), AT["DARK"], ALL, turn=("y", 22, (14, 13, 6)))
    things(p, n)
    p.box("base_rollup", (33, 0, 5.6), (47.4, 1.6, 10.4), AT["ALU"], ALL), p.box("asta_rollup", (39.8, 1.6, 8.6), (40.6, 16, 9.2), AT["DARK"], SIDES), p.box("asta_rollup_su", (39.8, 16, 8.6), (40.6, 29.6, 9.2), AT["DARK"], SIDES + " up")
    lettered(p, "rollup", 33.2, 47.2, 1.6, 29.6, 7.8, (P, 14 * n, 0, 14 * n + 14, 28), 0.4, AT["WHITE"]), p.box("testa_rollup", (33, 29.6, 7.6), (47.4, 30.4, 8.4), AT["ALU"], ALL)
    p.write()


def things(p, n):
    """What there is on the table of each."""
    y = 12.4
    if n == 0:  # stamps, a stack of forms, glasses for who has forgotten them
        p.box("vaschetta", (3, y, 4), (10, y + 1, 11), AT["GREY"], ALL), p.box("moduli", (3.6, y + 1, 4.6), (9.4, y + 2.2, 10.4), AT["PAPER"], ALL)
        for k, x in enumerate((20.4, 22.2)):
            p.box("timbro_%d" % k, (x, y, 5.6), (x + 1.2, y + 0.8, 6.8), AT["DARK"], ALL), p.box("timbro_m%d" % k, (x + 0.3, y + 0.8, 5.9), (x + 0.9, y + 2.8, 6.5), AT["WOOD"], ALL)
        p.box("occhiali", (11, y, 10.6), (15.8, y + 0.7, 11.2), AT["DARK"], ALL)
    elif n == 1:  # a pack of cards, a thermos, a walking stick against the edge
        p.box("carte", (4, y, 5), (6.6, y + 1.2, 8.6), AT["PAPER"], ALL, {"up": AT["CHECK"]}), p.box("carta", (7.6, y, 5.4), (9.8, y + 0.15, 8.6), AT["PAPER"], ALL, turn=("y", 22, (8.6, y, 7)))
        tondo(p, "thermos", 21.6, 7, 1.4, y, y + 6, AT["RED"], top("ALU")), tondo(p, "tazzina", 12, 11, 0.9, y, y + 1.6, AT["WHITE"], top("BROWN"))
        p.box("bastone", (30.2, 0, 0.6), (31, 14.6, 1.4), AT["WOOD"], ALL, turn=("x", -6, (30, 0, 1))), p.box("bastone_m", (28.4, 14, 0), (31, 14.8, 0.8), AT["WOOD"], ALL)
    elif n == 2:  # books in a row, one open, one with the ribbon
        for k, (w, h, c) in enumerate(((1.6, 7, "RED"), (1.2, 6.2, "GREEN_D"), (2, 7.4, "BLUE"), (1.4, 6.6, "STRAW"), (1.2, 7.2, "BROWN"), (1.6, 6, "TENT_D"))):
            x = 2.6 + sum((1.6, 1.2, 2, 1.4, 1.2, 1.6)[:k])
            p.box("libro_%d" % k, (x, y, 6), (x + w, y + h, 11), AT[c], ALL, {"up": AT["PAPER"]})
        p.box("segnalibro", (4.7, y + 7, 7), (5.2, y + 9, 7.2), AT["YELLOW"], SIDES + " up"), p.box("reggilibri", (11.8, y, 6), (12.2, y + 5, 11), AT["STEEL"], ALL)
        p.box("pila_a", (20.2, y, 5), (23.6, y + 1.2, 10), AT["CUSHION"], ALL), p.box("pila_b", (20.4, y + 1.2, 5.4), (23.4, y + 2.2, 9.8), AT["GREEN"], ALL, turn=("y", 12, (22, y, 7)))
    elif n == 3:  # gloves, pincers, a potted plant
        p.box("guanto_a", (3, y, 4.6), (5.6, y + 0.8, 9), AT["ORANGE"], ALL, turn=("y", 14, (4, y, 7))), p.box("guanto_b", (6.4, y, 5), (9, y + 0.8, 9.4), AT["ORANGE"], ALL, turn=("y", -10, (7.6, y, 7)))
        slab(p, "pinza", (10.4, y, 11), (21, y + 0.5, 11.6), AT["ALU"])
        tondo(p, "vaso", 22, 7, 1.6, y, y + 2.6, AT["EARTH"], top("EARTH"))
        for k in range(5):
            a = 1.26 * k
            p.box("foglia_%d" % k, (22 - 0.4 + math.cos(a), y + 2.6, 7 - 0.4 + math.sin(a)), (22 + 0.4 + math.cos(a), y + 5.6, 7 + 0.4 + math.sin(a)), AT["GREEN"], ALL, turn=("z", -18 * math.cos(a), (22, y + 2.6, 7)))
    elif n == 4:  # an amphora mended with care, a magnifying glass, a tray of sherds
        for k, (r, y0, y1) in enumerate(((1.0, 0, 0.8), (2.0, 0.8, 2.4), (2.5, 2.4, 4.4), (1.8, 4.4, 5.6), (0.9, 5.6, 7.4), (1.3, 7.4, 8))):
            tondo(p, "anfora_%d" % k, 5.4, 7.6, r, y + y0, y + y1, AT["COPPER"], top("COPPER"))
        for s in (-1, 1):
            p.box("ansa_%d" % s, (5.4 + s * 2.1 - 0.3, y + 4, 7.3), (5.4 + s * 2.1 + 0.3, y + 7, 7.9), AT["COPPER"], ALL)
        p.box("vassoio", (20, y, 4.4), (23.6, y + 0.6, 11), AT["CREAM"], ALL)
        for k, (x, z) in enumerate(((20.6, 5), (22, 6.4), (20.8, 8), (22.2, 9.2))):
            p.box("coccio_%d" % k, (x, y + 0.6, z), (x + 1.2, y + 1, z + 1), AT["COPPER"], ALL, turn=("y", 22 * (k % 2), (x, y, z)))
        p.box("lente", (12.6, y, 10), (14.6, y + 0.3, 12), AT["PANE"], ALL), p.box("lente_m", (14.6, y, 10.8), (15.9, y + 0.4, 11.3), AT["DARK"], ALL)
    elif n == 5:  # exercise books, pencils in a tin, an apple, an abacus
        for k, c in enumerate(("BLUE", "YELLOW", "RED")):
            p.box("quaderno_%d" % k, (3 + 0.3 * k, y + 0.5 * k, 5), (8.4 + 0.3 * k, y + 0.5 * k + 0.5, 11), AT[c], ALL, turn=("y", 6 * k, (5.6, y, 8)))
        tondo(p, "barattolo", 21.6, 7, 1.3, y, y + 3.2, AT["CAN"], top("DARK"))
        for k, c in enumerate(("YELLOW", "RED", "GREEN", "BLUE")):
            p.box("matita_%d" % k, (21 + 0.45 * k, y + 2, 6.4 + 0.4 * (k % 2)), (21.35 + 0.45 * k, y + 6 + 0.4 * k, 6.75 + 0.4 * (k % 2)), AT[c], ALL)
        p.box("mela", (10, y, 6), (12, y + 1.9, 8), AT["APPLE"], ALL), p.box("picciolo", (10.8, y + 1.9, 6.9), (11.1, y + 2.6, 7.2), AT["BROWN"], ALL)
    elif n == 6:  # a scale, tins, a packet of pasta
        p.box("bilancia", (3, y, 5), (9, y + 2, 10.4), AT["RED"], ALL), p.box("piatto", (2.4, y + 2.6, 4.4), (9.6, y + 3.2, 11), AT["POT"], ALL), p.box("perno", (5.4, y + 2, 7), (6.6, y + 2.6, 8.2), AT["DARK"], ALL)
        for k in range(3):
            p.box("mela_%d" % k, (3.6 + 1.9 * k, y + 3.2, 6.6 + 0.6 * (k % 2)), (5.2 + 1.9 * k, y + 4.8, 8.2 + 0.6 * (k % 2)), AT["APPLE"], ALL)
        for k, z in enumerate((5.4, 8.6)):
            tondo(p, "pelati_%d" % k, 21.8, z, 1.3, y, y + 3.4, AT["TOMATO"], top("CAN"))
        p.box("pasta", (10.4, y, 6), (12, y + 4.6, 9), AT["PASTA"], ALL)
    else:  # a radio, a helmet, the moka that is never missing
        p.box("radio", (3, y, 5.6), (5.4, y + 5, 7.4), AT["DARK"], ALL), p.box("antenna", (3.3, y + 5, 6.2), (3.8, y + 10, 6.7), AT["DARK"], SIDES + " up"), p.box("spia", (4.4, y + 4, 5.4), (4.9, y + 4.5, 5.6), AT["GREEN"], "north")
        p.box("casco", (7, y, 5), (12, y + 2.8, 10.4), AT["YELLOW"], ALL), p.box("casco_su", (7.8, y + 2.8, 5.8), (11.2, y + 3.8, 9.6), AT["YELLOW"], ALL), p.box("casco_fascia", (6.8, y + 0.6, 4.8), (12.2, y + 1.2, 10.6), AT["BLUE"], SIDES), p.box("visiera", (7.4, y, 3.8), (11.6, y + 0.5, 5), AT["YELLOW"], ALL)
        tondo(p, "moka_a", 21.8, 7, 1.4, y, y + 2, AT["POT"]), tondo(p, "moka_b", 21.8, 7, 1.0, y + 2, y + 2.7, AT["DARK"]), tondo(p, "moka_c", 21.8, 7, 1.4, y + 2.7, y + 5, AT["POT"], top("DARK")), p.box("moka_m", (23, y + 2.9, 6.7), (24, y + 4.6, 7.3), AT["DARK"], ALL)


def litter():
    """Three things that one finds along a path where they should not be."""
    p = Piece("rifiuti_sentiero_1", M, ao=False)
    p.box("bottiglia", (4, 0, 6), (9.4, 1.9, 7.9), AT["GLASS"], ALL, turn=("y", 24, (7, 0, 7))), p.box("collo", (9.2, 0.5, 6.5), (11.4, 1.4, 7.4), AT["GLASS"], ALL, turn=("y", 24, (7, 0, 7))), p.box("etichetta", (5.2, 0.1, 5.9), (8, 1.95, 8.0), AT["PAPER"], "up north south", turn=("y", 24, (7, 0, 7)))
    p.box("carta", (9, 0, 9.6), (12.6, 0.5, 12.4), AT["PAPER"], ALL, turn=("y", -30, (11, 0, 11))), p.box("carta_b", (9.8, 0.4, 10.2), (11.8, 1.3, 11.8), AT["WHITE"], ALL, turn=("z", 12, (11, 0.5, 11)))
    p.write()
    p = Piece("rifiuti_sentiero_2", M, ao=False)
    p.box("lattina", (5, 0, 5), (6.9, 1.9, 8.2), AT["RED"], ALL, {"north": AT["CAN"], "south": AT["CAN"]}, turn=("y", 38, (6, 0, 6.6))), p.box("lattina_b", (9.2, 0, 8.4), (11, 2.8, 10.2), AT["CAN"], ALL, turn=("z", 9, (10, 0, 9)))
    p.box("sacchetto", (4.6, 0, 9.6), (8.4, 1.4, 13), AT["MILK"], ALL, turn=("y", 16, (6.6, 0, 11))), p.box("sacchetto_b", (5.6, 1.4, 10.4), (7.4, 2.6, 12.2), AT["WHITE"], ALL, turn=("y", -14, (6.6, 1, 11)))
    p.write()
    p = Piece("rifiuti_sentiero_3", M, ao=False)
    p.box("cartone", (3.6, 0, 4.4), (10.8, 0.7, 9.6), AT["CARD"], ALL, turn=("y", -18, (7, 0, 7))), p.box("cartone_b", (4.4, 0.6, 5), (8, 2.6, 5.4), AT["CARD"], ALL, turn=("x", 32, (6, 0.6, 5)))
    p.box("bicchiere", (10.2, 0, 9), (12, 2.6, 10.8), AT["WHITE"], ALL, turn=("z", 78, (11, 0.8, 10))), p.box("cannuccia", (7, 0, 11.4), (12, 0.4, 11.8), AT["RED"], ALL, turn=("y", 20, (9, 0, 11.6))), p.box("tappo", (4.2, 0, 11.6), (5.4, 0.6, 12.8), AT["BLUE"], ALL)
    p.write()
    p = Piece("sacchi_raccolta", M, ao=False)
    for n, (x, z, r, c, turn) in enumerate(((5, 6.2, 3.8, "BIN", 10), (11.4, 9.4, 3.4, "BAG", -16))):
        for k, (f, y0, y1) in enumerate(((0.92, 0, 2), (1.0, 2, 6), (0.78, 6, 8.2), (0.42, 8.2, 9.4), (0.2, 9.4, 10))):
            p.box("sacco_%d%d" % (n, k), (x - r * f, y0, z - r * f), (x + r * f, y1, z + r * f), AT[c], ALL, turn=("y", turn + 8 * k, (x, 0, z)))
        p.box("fiocco_%d" % n, (x - 1.2, 10, z - 0.4), (x + 1.2, 11.2, z + 0.4), AT[c], ALL, turn=("y", 30, (x, 10, z)))
    p.box("pinza", (13.6, 0, 3), (14.2, 15.6, 3.6), AT["ALU"], ALL, turn=("z", 9, (14, 0, 3))), p.box("pinza_m", (11.4, 14.6, 2.8), (13.2, 16, 3.8), AT["ORANGE"], ALL)
    p.write()


def trail():
    """The mark of a trail, the red and white one with its number, upright; and as one finds it, on the ground."""
    p = Piece("paletto_sentiero", M, W, ao=False)
    p.box("palo", (6.8, 0, 6.8), (9.2, 14, 9.2), AT["WOOD"], SIDES + " up"), p.box("segno", (6.7, 9.4, 6.65), (9.3, 13, 6.8), AT["WHITE"], ALL, {"north": R(W, 34 * K, 31 * K, 40 * K, 37 * K)}), p.box("segno_b", (6.7, 9.4, 9.2), (9.3, 13, 9.35), AT["WHITE"], ALL, {"south": R(W, 34 * K, 31 * K, 40 * K, 37 * K)})
    for n, (x, z, s) in enumerate(((5, 6, 1.8), (9.4, 5.6, 1.5), (6, 9.6, 2), (9.6, 9.2, 1.6))):
        p.box("pietra_%d" % n, (x, 0, z), (x + s, s * 0.8, z + s), AT["CONCRETE"], ALL, turn=("y", 17 * n, (x, 0, z)))
    p.write()
    p = Piece("paletto_caduto", M, W, ao=False)
    p.box("palo", (1.4, 0.2, 6.8), (15, 2.6, 9.2), AT["WOOD"], ALL, turn=("y", 16, (8, 0, 8))), p.box("segno", (1.8, 2.6, 6.7), (5.4, 2.75, 9.3), AT["RED"], ALL, turn=("y", 16, (8, 0, 8))), p.box("segno_b", (3, 2.65, 6.7), (4.2, 2.8, 9.3), AT["WHITE"], ALL, turn=("y", 16, (8, 0, 8)))
    p.box("buca", (12.6, 0, 3.4), (15.6, 0.3, 6.4), AT["EARTH"], ALL)
    for n, (x, z, s) in enumerate(((12, 7.6, 1.8), (14, 1.6, 1.5), (10.6, 3, 1.6))):
        p.box("pietra_%d" % n, (x, 0, z), (x + s, s * 0.8, z + s), AT["CONCRETE"], ALL, turn=("y", 17 * n, (x, 0, z)))
    p.write()


def pantry():
    """The crates of who shares out the food: tins, pasta, milk, fruit, each in its own, and one with a name on it, ready."""
    p = Piece("cassette_dispensa", M, W, ao=False)
    for n, (x, y, z, w, d, h) in enumerate(((1, 0, 2.4, 14, 11, 7), (17, 0, 2.4, 14, 11, 7), (3, 7.2, 3.4, 12, 9, 6.6))):
        for k in range(3):
            y0 = y + h * k / 3 + 0.3
            for s, (a, b) in enumerate((((x, y0, z), (x + w, y0 + h / 3 - 0.8, z + 0.7)), ((x, y0, z + d - 0.7), (x + w, y0 + h / 3 - 0.8, z + d)), ((x, y0, z + 0.7), (x + 0.7, y0 + h / 3 - 0.8, z + d - 0.7)), ((x + w - 0.7, y0, z + 0.7), (x + w, y0 + h / 3 - 0.8, z + d - 0.7)))):
                p.box("asse_%d%d%d" % (n, k, s), a, b, AT["WOOD"], ALL)
        for s, (a, b) in enumerate(((x + 0.7, z + 0.7), (x + w - 2.1, z + 0.7), (x + 0.7, z + d - 2.1), (x + w - 2.1, z + d - 2.1))):
            p.box("angolo_%d%d" % (n, s), (a, y, b), (a + 1.4, y + h, b + 1.4), AT["BROWN"], SIDES + " up")
        p.box("fondo_%d" % n, (x + 0.7, y + 0.3, z + 0.7), (x + w - 0.7, y + 0.9, z + d - 0.7), AT["WOOD"], "up down")
        label = (R(W, 47 * K, 24 * K, 59 * K, 29 * K), R(W, 60 * K, 24 * K, 72 * K, 29 * K), R(W, 34 * K, 24 * K, 46 * K, 29 * K))[n]
        p.box("cartellino_%d" % n, (x + w / 2 - 4, y + 1.4, z - 0.2), (x + w / 2 + 4, y + 4.8, z), AT["PAPER"], ALL, {"north": label})
    for k in range(6):  # the tins under, that one sees at the edge; the milk; the packets
        p.box("latte_%d" % k, (18.4 + 3.9 * (k % 3), 0.9, 3.8 + 4.4 * (k // 3)), (21.4 + 3.9 * (k % 3), 9.4, 7 + 4.4 * (k // 3)), AT["MILK"], ALL, {"up": AT["BLUE"]})
    for k in range(8):
        p.box("pasta_%d" % k, (4.4 + 2.4 * (k % 4), 8.1, 4.6 + 3.6 * (k // 4)), (6.4 + 2.4 * (k % 4), 15.2 - 0.6 * (k % 3), 7.6 + 3.6 * (k // 4)), AT["PASTA"], ALL)
    p.box("borsa", (26.2, 9.5, 4), (30, 9.9, 11), AT["CREAM"], ALL)
    p.write()


def refreshments():
    """What one finds where a whole quarter waits: two urns of coffee, water, paper cups, a tray of biscuits, a pack of cards."""
    p = Piece("tavolo_ristoro", M, ao=False)
    slab(p, "piano", (0.6, 11.6, 2), (31.4, 12.4, 14), AT["CHECK"]), slab(p, "tovaglia", (0.6, 5, 1.6), (31.4, 12.4, 2), AT["CHECK"], "north south down east west")
    for n, (x, z) in enumerate(((1.8, 3), (29, 3), (1.8, 12), (29, 12))):
        p.box("gamba_%d" % n, (x, 0, z), (x + 1.2, 11.6, z + 1.2), AT["ALU"], SIDES)
    for n, x in enumerate((4.4, 9.6)):
        tondo(p, "bidone_%d" % n, x, 9.4, 2.2, 12.4, 19.6, AT["POT"], top("ALU")), tondo(p, "coperchio_%d" % n, x, 9.4, 1.4, 19.6, 20.6, AT["DARK"], top("DARK"))
        p.box("rubinetto_%d" % n, (x - 0.4, 13.6, 6), (x + 0.4, 14.4, 7.4), AT["DARK"], ALL)
    for n in range(8):
        x, z = 18 + 2.1 * (n % 4), 8.6 + 2.6 * (n // 4)
        p.box("bottiglia_%d" % n, (x, 12.4, z), (x + 1.5, 16.8, z + 1.5), AT["PANE"], ALL), p.box("tappo_%d" % n, (x + 0.4, 16.8, z + 0.4), (x + 1.1, 17.4, z + 1.1), AT["BLUE"], ALL)
    for n in range(3):
        tondo(p, "bicchieri_%d" % n, 17.8 + 2.2 * n, 4.6, 0.8, 12.4, 15.4 + 0.8 * (n % 2), AT["WHITE"], top("WHITE"))
    p.box("vassoio", (24.6, 12.4, 3.2), (30.6, 12.8, 7.2), AT["ALU"], ALL)
    for n in range(8):
        p.box("biscotto_%d" % n, (25 + 1.35 * (n % 4), 12.8, 3.6 + 1.7 * (n // 4)), (26 + 1.35 * (n % 4), 13.4, 4.9 + 1.7 * (n // 4)), AT["STRAW"], ALL)
    p.box("carte", (13, 12.4, 4), (15.4, 13.4, 7.4), AT["PAPER"], ALL, {"up": AT["BLUE"]}, turn=("y", 14, (14, 12.4, 5.6)))
    p.write()


def rocking():
    """The rocking chair of who has a story to tell: dark wood, the woven seat, the cushion crocheted by somebody."""
    p = Piece("sedia_dondolo", M, ao=False)
    for s, x in enumerate((2, 12.8)):
        for k, (z0, z1, y, turn) in enumerate(((0.4, 5.6, 0.9, -11), (5, 11, 0.2, 0), (10.4, 15.6, 0.9, 11))):
            p.box("pattino_%d%d" % (s, k), (x, y, z0), (x + 1.2, y + 1.1, z1), AT["BROWN"], ALL, turn=("x", turn, (x, y + 0.5, (z0 + z1) / 2)) if turn else None)
        p.box("gamba_d%d" % s, (x + 0.1, 1.2, 3), (x + 1.1, 12.6, 4.2), AT["BROWN"], ALL), p.box("gamba_r%d" % s, (x + 0.1, 1.2, 11.8), (x + 1.1, 8.2, 13), AT["BROWN"], ALL)
        p.box("bracciolo_%d" % s, (x - 0.3, 12.6, 2.4), (x + 1.5, 13.6, 12.6), AT["BROWN"], ALL)
        p.box("montante_%d" % s, (x + 0.1, 8, 11.8), (x + 1.1, 16, 13), AT["BROWN"], ALL, turn=("x", 9, (x, 8, 12.4))), p.box("montante_b%d" % s, (x + 0.1, 16, 11.8), (x + 1.1, 25, 13), AT["BROWN"], ALL, turn=("x", 9, (x, 8, 12.4)))
    p.box("seduta", (3.2, 7, 2.8), (12.8, 8.2, 12.4), AT["STRAW"], ALL), p.box("cuscino", (3.6, 8.2, 3.4), (12.4, 9.4, 11.8), AT["CUSHION"], ALL), p.box("cuscino_riga", (3.5, 8.6, 3.3), (12.5, 9, 11.9), AT["CREAM"], SIDES)
    for k in range(4):
        p.box("stecca_%d" % k, (4 + 2.2 * k, 9, 12.1), (5 + 2.2 * k, 16, 12.7), AT["BROWN"], ALL, turn=("x", 9, (8, 8, 12.4))), p.box("stecca_b%d" % k, (4 + 2.2 * k, 16, 12.1), (5 + 2.2 * k, 23, 12.7), AT["BROWN"], ALL, turn=("x", 9, (8, 8, 12.4)))
    p.box("testiera", (2.6, 22.6, 11.7), (13.4, 25.8, 13.1), AT["BROWN"], ALL, turn=("x", 9, (8, 8, 12.4)))
    p.write()


def pieces():
    tent()
    tent("tenda_verde", "OLIVE", "OLIVE_D", "OLIVE_D", False)  # that of an exercise (phase 28 [FA-48])
    kitchen()
    pump()
    lamps()
    cabin()
    signs()
    beds()
    for n in range(len(PROGETTI)):
        desk(n)
    litter()
    trail()
    pantry()
    refreshments()
    rocking()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "campo")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    textures()
    pieces()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
