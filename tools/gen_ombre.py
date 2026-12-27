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
draft.SIZES.update({W: (248 * K, 64 * K)})


def words():
    s = Sheet(248 * K, 64 * K, 30100)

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
    helpers(s), campaign(s)
    s.save(W)


def helpers(s):
    """What is written where somebody lends a hand [DD-18, DD-21, DD-23]: the board of the service, that of the house in the country, whose turn it is, whose mug."""
    import math

    def maestrale(d, w, h):
        d.rectangle((0, 0, w, h), fill="#EFE4C8")
        for k in range(5):
            y = h * k / 5
            d.line((0, y, w, y), fill="#D9C9A2", width=5)
            for j in range(3):
                a = w * ((k * 23 + j * 41) % 100) / 100
                d.line((a, y + h * 0.08, a + w * 0.12, y + h * 0.085), fill="#E3D5B2", width=3)
        cx, cy, r = w * 0.15, h * 0.46, h * 0.36
        for k in range(8):  # a rose of the winds: that from the north-west is the one of the house
            a, long_ = math.radians(45 * k - 90), r * (1 if k % 2 == 0 else 0.72)
            tip, l, m = (cx + long_ * math.cos(a), cy + long_ * math.sin(a)), a - math.pi / 2, r * 0.13
            d.polygon((tip, (cx + m * math.cos(l), cy + m * math.sin(l)), (cx - m * math.cos(l), cy - m * math.sin(l))), fill="#C2542E" if k == 7 else "#2F6F78" if k % 2 == 0 else "#7FAAB0")
        d.ellipse((cx - r * 0.12, cy - r * 0.12, cx + r * 0.12, cy + r * 0.12), fill="#F6F0DE")
        middle(d, (w * 0.28, h * 0.12, w * 0.98, h * 0.62), "Casa Maestrale", BOLD, int(h * 0.36), "#24505A"), middle(d, (w * 0.28, h * 0.62, w * 0.98, h * 0.88), "il cancello è aperto", NARROW, int(h * 0.19), "#6A5A3A")
        d.rectangle((0, 0, w - 1, h - 1), outline="#8A6A3E", width=9)
    lettering(s, 64 * K, 0, 40 * K, 20 * K, maestrale)

    def board(d, w, h):
        d.rectangle((0, 0, w, h), fill="#B98A56")
        for k in range(420):
            x, y = (k * 71 + 13) % 997 / 997 * w, (k * 137 + 29) % 991 / 991 * h
            d.ellipse((x, y, x + 7, y + 5), fill="#A67844" if k % 2 else "#CBA06C")

        def sheet(x0, y0, x1, y1, paper, lines, pin, size=0.2):
            box = (w * x0, h * y0, w * x1, h * y1)
            d.rectangle((box[0] + 7, box[1] + 7, box[2] + 7, box[3] + 7), fill="#8F6638"), d.rectangle(box, fill=paper)
            tall = (box[3] - box[1]) / len(lines)
            for k, (text, ink, font) in enumerate(lines):
                middle(d, (box[0], box[1] + tall * k, box[2], box[1] + tall * (k + 1)), text, font, int(tall * 0.62), ink)
            d.ellipse(((box[0] + box[2]) / 2 - 11, box[1] - 9, (box[0] + box[2]) / 2 + 11, box[1] + 13), fill=pin)
        sheet(0.05, 0.07, 0.48, 0.45, "#FFF9E8", (("Sedie in cerchio", "#2F6F78", BOLD), ("lunedì e giovedì", "#3A3A3A", NARROW), ("alle 19, qui", "#3A3A3A", NARROW)), "#C2392E")
        sheet(0.54, 0.05, 0.95, 0.34, "#E4F0E6", (("Un no stasera,", "#2E6B45", BOLD), ("cento sere in più", "#2E6B45", BOLD)), "#3A6FB4")
        sheet(0.56, 0.42, 0.93, 0.66, "#FFF1D6", (("Familiari", "#A8541E", BOLD), ("mercoledì 15-17", "#3A3A3A", NARROW)), "#2E8B4F")
        sheet(0.07, 0.54, 0.46, 0.76, "#F6F2FA", (("Qui il cognome", "#4A3F72", NARROW), ("non serve", "#4A3F72", BOLD)), "#F0C93A")
        for k, c in enumerate(("#F4D35E", "#9AD0C2", "#F2A7A0")):  # small notes, and a drawing by somebody small
            a = w * (0.10 + 0.13 * k)
            d.rectangle((a, h * 0.83, a + w * 0.09, h * 0.94), fill=c), d.line((a + w * 0.015, h * 0.87, a + w * 0.075, h * 0.87), fill="#5A5A5A", width=4), d.line((a + w * 0.015, h * 0.90, a + w * 0.06, h * 0.90), fill="#5A5A5A", width=4)
        d.rectangle((w * 0.58, h * 0.73, w * 0.90, h * 0.95), fill="#FFFFFF"), d.rectangle((w * 0.60, h * 0.87, w * 0.88, h * 0.93), fill="#7FB86A"), d.polygon((w * 0.66, h * 0.87, w * 0.66, h * 0.80, w * 0.72, h * 0.76, w * 0.78, h * 0.80, w * 0.78, h * 0.87), fill="#D9663F")
        d.ellipse((w * 0.81, h * 0.75, w * 0.87, h * 0.82), fill="#F6C945")
    lettering(s, 64 * K, 21 * K, 40 * K, 36 * K, board)

    def turns(d, w, h):
        d.rectangle((0, 0, w, h), fill="#25362F")
        for k in range(40):
            x, y = (k * 71 + 13) % 97 / 97 * w, (k * 37 + 29) % 91 / 91 * h
            d.line((x, y, x + w * 0.16, y + h * 0.01), fill="#2C4038", width=9)
        middle(d, (0, h * 0.03, w, h * 0.17), "Turni di casa", BOLD, int(h * 0.12), "#F2EFE2")
        x0, y0, cw, ch = w * 0.27, h * 0.29, w * 0.70 / 7, h * 0.54 / 4
        for k, day in enumerate("LMMGVSD"):
            middle(d, (x0 + cw * k, h * 0.19, x0 + cw * (k + 1), h * 0.28), day, BOLD, int(h * 0.08), "#E9C46A" if k == 6 else "#CFE0D6")
        for r, what in enumerate(("Orto", "Cucina", "Sedie", "Tavola")):
            middle(d, (w * 0.02, y0 + ch * r, x0, y0 + ch * (r + 1)), what, NARROW, int(h * 0.09), "#F2EFE2")
            for k in range(7):
                c = ("#E76F51", "#F4A261", "#6FB3C8", "#B8D8A0", "#D9A0C8", "#F2EFE2")[(r * 2 + k * (r + 1) + r * r) % 6]
                cx, cy, q = x0 + cw * (k + 0.5), y0 + ch * (r + 0.5), ch * 0.30
                d.ellipse((cx - q, cy - q, cx + q, cy + q), fill=c)
        for k in range(8):
            d.line((x0 + cw * k, h * 0.20, x0 + cw * k, y0 + ch * 4), fill="#5C7268", width=3)
        for r in range(5):
            d.line((w * 0.03, y0 + ch * r, w * 0.97, y0 + ch * r), fill="#5C7268", width=3)
        middle(d, (0, h * 0.86, w, h * 0.97), "campana: 7 - 13 - 19 e mezza", NARROW, int(h * 0.075), "#CFE0D6")
    lettering(s, 106 * K, 0, 40 * K, 36 * K, turns)

    def names(d, w, h):
        d.rectangle((0, 0, w, h), fill="#E8DCC0")
        for k, n in enumerate(("Tano", "Rita", "Saro", "Lucia", "Enzo", "Nadia", "Pino", "Mimma", "")):
            a = w * (0.02 + 0.107 * k)
            d.rectangle((a, h * 0.14, a + w * 0.098, h * 0.86), fill="#FFFDF4")
            if n:
                middle(d, (a, h * 0.14, a + w * 0.098, h * 0.86), n, NARROW, int(h * 0.6), "#3A4A5A")
    lettering(s, 106 * K, 38 * K, 40 * K, 3 * K, names)

    def seat(half):
        def paint(d, w, h):
            d.rectangle((0, 0, w, h), fill="#C9A565")
            for k in range(26):  # four triangles of straw that meet in the middle
                q = w / 2 * k / 26
                c = ("#D9B878", "#BE9852", "#CDA968")[k % 3]
                d.rectangle((q, q, w - q, h - q), outline=c, width=int(w / 52) + 1)
            d.line((0, 0, w, h), fill="#A8813E", width=5), d.line((w, 0, 0, h), fill="#A8813E", width=5)
        return paint
    lettering(s, 148 * K, 0, 8 * K, 8 * K, seat(False))

    def guitar(d, w, h):
        d.rectangle((0, 0, w, h), fill="#C9843E")
        for k in range(12):
            d.line((w * k / 12, 0, w * k / 12 + w * 0.02, h), fill="#BC7732" if k % 2 else "#D4924C", width=6)
        d.ellipse((w * 0.30, h * 0.10, w * 0.70, h * 0.50), fill="#2A1A10", outline="#F0D9A8", width=10), d.rectangle((w * 0.24, h * 0.72, w * 0.76, h * 0.80), fill="#3A2416")
        for k in range(6):
            d.line((w * (0.40 + 0.04 * k), 0, w * (0.40 + 0.04 * k), h * 0.76), fill="#EFEBDD", width=2)
    lettering(s, 158 * K, 0, 8 * K, 10 * K, guitar)


def campaign(s):
    """The words of the campaign [DD-28, DD-29, DD-33], invented like its slogan: four posters, a wheel of questions, three ways of saying no."""
    import math

    def lines(d, box, words, size):
        tall = (box[3] - box[1]) / len(words)
        for k, (text, font, ink) in enumerate(words):
            middle(d, (box[0], box[1] + tall * k, box[2], box[1] + tall * (k + 1)), text, font, int(size), ink)

    def foot(d, w, h, ink):
        middle(d, (0, h * 0.925, w, h * 0.985), "campagna inventata dal gioco", NARROW, int(h * 0.024), ink)

    def evenings(d, w, h):  # a hundred evenings: all lit but one
        d.rectangle((0, 0, w, h), fill="#1E3350")
        for r in range(10):
            for c in range(10):
                x, y, q = w * (0.095 + 0.09 * c), h * (0.085 + 0.047 * r), w * 0.028
                d.ellipse((x - q, y - q, x + q, y + q), fill="#F4B93E" if (r, c) != (6, 3) else "#3A5578")
        lines(d, (0, h * 0.60, w, h * 0.90), (("Un no stasera,", BOLD, "#FFFFFF"), ("cento sere", BOLD, "#F4B93E"), ("in più.", BOLD, "#F4B93E")), h * 0.075), foot(d, w, h, "#7F98B8")

    def friend(d, w, h):
        d.rectangle((0, 0, w, h), fill="#D8573C"), d.rounded_rectangle((w * 0.24, h * 0.07, w * 0.76, h * 0.50), int(w * 0.06), fill="#1C2026"), d.rectangle((w * 0.29, h * 0.11, w * 0.71, h * 0.46), fill="#F6F2E6")
        middle(d, (w * 0.29, h * 0.17, w * 0.71, h * 0.33), "118", BOLD, int(h * 0.11), "#D8573C"), d.ellipse((w * 0.42, h * 0.35, w * 0.58, h * 0.43), fill="#3F9A5A")
        lines(d, (0, h * 0.55, w, h * 0.90), (("Un amico", BOLD, "#FFFFFF"), ("sta male?", BOLD, "#FFFFFF"), ("Chiama.", BOLD, "#FFE3B0"), ("E resta lì.", BOLD, "#FFE3B0")), h * 0.068), foot(d, w, h, "#F2B8A6")

    def door(d, w, h):
        d.rectangle((0, 0, w, h), fill="#2F6F78"), d.rectangle((w * 0.26, h * 0.08, w * 0.74, h * 0.54), fill="#173E46"), d.rectangle((w * 0.30, h * 0.10, w * 0.70, h * 0.54), fill="#FBE7B2")
        d.polygon((w * 0.30, h * 0.10, w * 0.50, h * 0.145, w * 0.50, h * 0.585, w * 0.30, h * 0.54), fill="#C9843E"), d.ellipse((w * 0.445, h * 0.35, w * 0.475, h * 0.366), fill="#F4E3B8")
        d.polygon((w * 0.50, h * 0.54, w * 0.70, h * 0.54, w * 0.92, h * 0.62, w * 0.56, h * 0.62), fill="#E9D9A0")
        lines(d, (0, h * 0.64, w, h * 0.91), (("La porta", BOLD, "#FFFFFF"), ("è aperta.", BOLD, "#FFFFFF"), ("Il cognome non serve.", NARROW, "#FBE7B2")), h * 0.066), foot(d, w, h, "#8FBAC0")

    def ring(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F4ECD8")
        for k in range(8):
            a = math.radians(45 * k + 22.5)
            x, y, q = w * 0.5 + w * 0.32 * math.cos(a), h * 0.31 + w * 0.32 * math.sin(a), w * 0.075
            d.rounded_rectangle((x - q, y - q, x + q, y + q), int(q * 0.35), fill="#C9A24C" if k != 5 else "#D8573C", outline="#7A5A30", width=6)
        lines(d, (0, h * 0.58, w, h * 0.91), (("Una è la tua.", BOLD, "#D8573C"), ("Sedie in cerchio", BOLD, "#3A3A3A"), ("lunedì e giovedì, 19", NARROW, "#3A3A3A")), h * 0.06), foot(d, w, h, "#A89C80")
    for k, one in enumerate((evenings, friend, door, ring)):
        lettering(s, (176 + 18 * k) * K, 0, 17 * K, 32 * K, one)

    def wheel(d, w, h):
        d.rectangle((0, 0, w, h), fill="#9A744A")
        hues = ("#D8573C", "#F4B93E", "#2FA79B", "#F4ECD8", "#7A5A8A", "#5E8F5A", "#3A6FB4", "#E27A4A")
        d.ellipse((w * 0.02, h * 0.02, w * 0.98, h * 0.98), fill="#5A3E28")
        for k, c in enumerate(hues):
            d.pieslice((w * 0.05, h * 0.05, w * 0.95, h * 0.95), 45 * k, 45 * (k + 1), fill=c)
            a = math.radians(45 * k + 22.5)
            x, y = w * 0.5 + w * 0.31 * math.cos(a), h * 0.5 + h * 0.31 * math.sin(a)
            middle(d, (x - w * 0.09, y - h * 0.09, x + w * 0.09, y + h * 0.09), "?", BOLD, int(h * 0.15), "#2A2A2A" if c in ("#F4B93E", "#F4ECD8") else "#FFFFFF")
        d.ellipse((w * 0.42, h * 0.42, w * 0.58, h * 0.58), fill="#5A3E28"), d.ellipse((w * 0.46, h * 0.46, w * 0.54, h * 0.54), fill="#C9CED2")
    lettering(s, 176 * K, 34 * K, 26 * K, 26 * K, wheel)

    def three(d, w, h):
        d.rectangle((0, 0, w, h), fill="#25362F")
        for k in range(30):
            x, y = (k * 71 + 13) % 97 / 97 * w, (k * 37 + 29) % 91 / 91 * h
            d.line((x, y, x + w * 0.16, y + h * 0.01), fill="#2C4038", width=9)
        middle(d, (0, h * 0.04, w, h * 0.20), "Tre modi per dire di no", BOLD, int(h * 0.11), "#F2EFE2")
        for k, (text, ink) in enumerate((("No.", "#E9C46A"), ("No, che poi chi ti sente.", "#9AD0C2"), ("No. Mi fa paura.", "#F2A7A0"))):
            y = h * (0.26 + 0.20 * k)
            d.rounded_rectangle((w * 0.08, y, w * 0.92, y + h * 0.16), int(h * 0.05), outline=ink, width=6), middle(d, (w * 0.08, y, w * 0.92, y + h * 0.16), text, NARROW, int(h * 0.10), ink)
        middle(d, (0, h * 0.86, w, h * 0.97), "nessuno dei tre fa perdere un amico", NARROW, int(h * 0.075), "#CFE0D6")
    lettering(s, 203 * K, 34 * K, 44 * K, 28 * K, three)

    def board(d, w, h):
        d.rectangle((0, 0, w, h), fill="#FBF4E2"), d.rectangle((0, 0, w, h * 0.16), fill="#2FA79B")
        lines(d, (0, h * 0.20, w, h * 0.78), (("Parliamone.", BOLD, "#2F6F78"), ("Senza", NARROW, "#3A3A3A"), ("predica.", NARROW, "#3A3A3A")), h * 0.15), middle(d, (0, h * 0.80, w, h * 0.95), "gira la ruota", NARROW, int(h * 0.09), "#D8573C")
    lettering(s, 148 * K, 42 * K, 13 * K, 20 * K, board)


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


def cardine(p, x0, x1, z0, z1, seat, high=14.4):
    """The frame of a chair of the town: two short posts and two tall ones, the four rails the straw goes round, two laths behind one's back. The seat is what is asked."""
    wood = AT["BROWN"]
    for n, x in (("ovest", x0), ("est", x1 - 0.9)):
        p.box("gamba_" + n, (x, 0, z0), (x + 0.9, seat, z0 + 0.9), wood, ALL), p.box("montante_" + n, (x, 0, z1 - 0.9), (x + 0.9, high, z1), wood, ALL)
        p.box("telaio_" + n, (x + 0.1, seat - 0.9, z0 + 0.9), (x + 0.8, seat - 0.2, z1 - 0.9), wood, ALL), p.box("traversa_" + n, (x + 0.2, seat * 0.42, z0 + 0.9), (x + 0.7, seat * 0.42 + 0.5, z1 - 0.9), wood, ALL)
    p.box("telaio_a", (x0 + 0.9, seat - 0.9, z0 + 0.1), (x1 - 0.9, seat - 0.2, z0 + 0.8), wood, ALL), p.box("telaio_b", (x0 + 0.9, seat - 0.9, z1 - 0.8), (x1 - 0.9, seat - 0.2, z1 - 0.1), wood, ALL)
    for k, y in enumerate((high - 1.9, high - 4.6)):
        p.box("spalliera_%d" % k, (x0 + 0.9, y, z1 - 0.7), (x1 - 0.9, y + 1.3, z1 - 0.2), wood, ALL)


def service():
    """Where one is listened to [DD-18, DD-25]: a low table with a box of paper handkerchiefs, two glasses, something green; the board by the door."""
    p = Piece("tavolino_colloquio", M, W, ao=False)
    for k, (a, b) in enumerate((((2.2, 6.6, 3.6), (13.8, 7.4, 12.4)), ((3.6, 6.6, 2.2), (12.4, 7.4, 13.8)), ((2.8, 6.59, 2.8), (13.2, 7.39, 13.2)))):
        slab(p, "piano_%d" % k, a, b, AT["WOOD"], ALL)
    slab(p, "gambo", (7.2, 0.8, 7.2), (8.8, 6.6, 8.8), AT["BROWN"], ALL), slab(p, "piede", (4.6, 0, 7.0), (11.4, 0.8, 9.0), AT["BROWN"], ALL), slab(p, "piede_b", (7.0, 0, 4.6), (9.0, 0.79, 11.4), AT["BROWN"], ALL)
    slab(p, "fazzoletti", (4.0, 7.4, 6.4), (8.0, 9.0, 9.0), AT["HOSE"], ALL), slab(p, "fazzoletti_orlo", (4.9, 9.0, 7.2), (7.1, 9.06, 8.2), AT["PAPER"], ALL)
    p.box("fazzoletto", (5.3, 9.0, 7.4), (6.8, 10.8, 7.9), AT["WHITE"], ALL, turn=("z", 22.5, (6, 9, 7.7)))
    for k, (x, z) in enumerate(((10.2, 4.2), (4.2, 11.0))):
        slab(p, "bicchiere_%d" % k, (x, 7.4, z), (x + 1.5, 9.4, z + 1.5), AT["PANE"], ALL)
    slab(p, "vasetto", (10.2, 7.4, 9.2), (12.2, 9.2, 11.2), AT["COPPER"], ALL)
    for k, (deg, ax) in enumerate(((0, "x"), (22.5, "x"), (-22.5, "x"), (22.5, "z"), (-22.5, "z"))):
        p.box("foglia_%d" % k, (10.9, 9.2, 9.9), (11.5, 11.6 - 0.3 * (k > 0), 10.5), AT["GREEN"], ALL, turn=(ax, deg, (11.2, 9.2, 10.2)))
    p.write()
    p = Piece("bacheca_serd", M, W, ao=False)
    slab(p, "cornice", (0.4, 1.6, 14.8), (31.6, 30.4, 16), AT["BROWN"], ALL), scritto(p, "fogli", 1.4, 30.6, 2.6, 29.4, 14.6, (64, 21, 104, 57), 0.2, AT["WOOD"], W=W)
    p.write()


def farmhouse():
    """Casa Maestrale [DD-21]: the board at the gate, the bell of the meals, whose mug it is, whose turn; the craft of the house, that is to give their seats back to old chairs; a guitar; the bag of whoever has just come."""
    p = Piece("insegna_maestrale", M, W, ao=False)
    for k, x in enumerate((1.6, 28.4)):
        slab(p, "palo_%d" % k, (x, 0, 7.0), (x + 2.0, 30.6, 9.0), AT["BROWN"], ALL)
    slab(p, "tavola", (3.0, 14.0, 7.4), (29.0, 27.4, 8.6), AT["WOOD"], ALL), slab(p, "tettuccio", (0.6, 29.6, 5.8), (31.4, 30.8, 10.2), AT["COPPER"], ALL)
    scritto(p, "nome", 3.4, 28.6, 14.4, 27.0, 7.3, (64, 0, 104, 20), 0.1, AT["WOOD"], both=True, W=W)
    p.write()
    p = Piece("campana_casa", M, W, ao=False)
    slab(p, "zoccolo", (4.6, 0, 8.4), (11.4, 1.6, 15.2), AT["CONCRETE"], ALL), slab(p, "palo", (6.8, 1.6, 10.6), (9.2, 31, 13.0), AT["BROWN"], ALL), slab(p, "braccio", (7.2, 28.0, 1.0), (8.8, 29.6, 10.6), AT["BROWN"], ALL)
    p.box("saetta", (7.4, 22.4, 8.2), (8.6, 29.0, 9.4), AT["BROWN"], ALL, turn=("x", 45, (8, 25.6, 8.8)))
    slab(p, "anello", (7.5, 26.6, 3.8), (8.5, 28.0, 4.8), AT["STEEL"], ALL), slab(p, "corona", (6.4, 25.4, 2.7), (9.6, 26.8, 5.9), AT["COPPER"], ALL), slab(p, "corpo", (5.7, 21.6, 2.0), (10.3, 25.4, 6.6), AT["COPPER"], ALL)
    slab(p, "labbro", (5.0, 20.4, 1.3), (11.0, 21.6, 7.3), AT["COPPER"], ALL), slab(p, "battaglio", (7.4, 18.8, 3.7), (8.6, 20.6, 4.9), AT["DARK"], ALL), slab(p, "corda", (7.75, 8.4, 4.05), (8.25, 18.8, 4.55), AT["STRAW"], ALL)
    slab(p, "nodo", (7.4, 7.0, 3.7), (8.6, 8.4, 4.9), AT["STRAW"], ALL)
    p.write()
    hues = ("RED", "HOSE", "YELLOW", "GREEN", "WHITE", "ORANGE", "BLUE", "CUSHION", "LEMON")
    for full in (False, True):  # the last hook is empty until somebody has stayed as long as they had said
        p = Piece("scaffale_tazze" + ("_pieno" if full else ""), M, W, ao=False)
        slab(p, "dorso", (0.6, 2.6, 15.0), (31.4, 13.0, 16), AT["WOOD"], ALL), slab(p, "mensola", (0.4, 12.0, 9.6), (31.6, 13.0, 16), AT["WOOD"], ALL)
        scritto(p, "nomi", 1.0, 31.0, 9.7, 11.9, 9.5, (106, 38, 146, 41), 0.1, AT["WOOD"], W=W)
        for k in range(9):
            x = 29.4 - 3.21 * k - 1.0
            p.box("gancio_%d" % k, (x + 0.9, 8.6, 12.4), (x + 1.2, 12.0, 12.7), AT["STEEL"], ALL)
            if k < 8 or full:
                c = AT[hues[k]]
                slab(p, "tazza_%d" % k, (x, 5.0, 11.4), (x + 2.1, 7.8, 13.6), c, ALL), p.box("manico_%d" % k, (x + 0.8, 7.8, 12.2), (x + 1.3, 8.8, 12.7), c, ALL)
        slab(p, "zuccheriera", (3.0, 13.0, 11.0), (6.2, 15.8, 14.2), AT["CAN"], ALL), slab(p, "barattolo", (8.0, 13.0, 11.6), (10.6, 15.2, 14.2), AT["COPPER"], ALL), slab(p, "libro", (22.0, 13.0, 10.8), (28.0, 14.2, 14.8), AT["GREEN_D"], ALL), slab(p, "libro_b", (22.6, 14.2, 11.2), (27.6, 15.2, 14.6), AT["CUSHION"], ALL)
        p.write()
    p = Piece("lavagna_turni", M, W, ao=False)
    slab(p, "cornice", (0.4, 1.6, 14.8), (31.6, 30.4, 16), AT["WOOD"], ALL), scritto(p, "turni", 1.4, 30.6, 2.8, 29.2, 14.6, (106, 0, 146, 36), 0.2, AT["DARK"], W=W), slab(p, "gessi", (3.0, 0.8, 13.6), (29.0, 1.6, 16), AT["WOOD"], ALL), slab(p, "gesso", (6.0, 1.6, 14.2), (8.6, 2.2, 14.8), AT["WHITE"], ALL)
    p.write()
    straw = R(W, 148 * K, 0, 156 * K, 8 * K)
    for name, share in (("sedia_sfondata", 0), ("sedia_a_meta", 0.5)):
        p = Piece(name, M, W, ao=False)
        cardine(p, 4.0, 12.0, 4.0, 12.0, 7.4)
        if share:
            p.box("paglia", (4.4, 6.8, 4.4), (11.6, 7.6, 8.4), straw, ALL)
            for k in range(5):  # the strands that still hang
                p.box("filo_%d" % k, (5.0 + 1.35 * k, 3.4 + 0.7 * (k % 3), 8.3), (5.35 + 1.35 * k, 7.2, 8.65), AT["STRAW"], ALL)
        else:
            for k, (x, z, long_) in enumerate(((5.4, 4.4, 2.6), (11.4, 6.4, 3.4), (7.4, 11.4, 2.2))):
                p.box("filo_%d" % k, (x, 6.8 - long_, z), (x + 0.35, 6.8, z + 0.35), AT["STRAW"], ALL)
        p.write()
    p = Piece("banco_impagliatore", M, W, ao=False)
    slab(p, "piano", (0.6, 9.0, 2.6), (31.4, 10.4, 13.4), AT["WOOD"], ALL)
    for k, (x, z) in enumerate(((1.8, 3.4), (28.2, 3.4), (1.8, 10.8), (28.2, 10.8))):
        slab(p, "gamba_%d" % k, (x, 0, z), (x + 2, 9.0, z + 1.8), AT["BROWN"], ALL)
    slab(p, "mensola", (2.6, 2.6, 4.0), (29.4, 3.4, 12.0), AT["WOOD"], ALL)
    for k, (x, y, z) in enumerate(((3.4, 3.4, 4.6), (3.4, 3.4, 8.0), (3.5, 5.8, 6.2))):  # bundles of straw, tied
        slab(p, "fascio_%d" % k, (x, y, z), (x + 13, y + 2.4, z + 3.0), AT["STRAW"], ALL), slab(p, "legaccio_%d" % k, (x + 5.8, y - 0.02, z - 0.1), (x + 6.8, y + 2.5, z + 3.1), AT["CUSHION"], ALL)
    for k in range(3):  # a coil of twisted straw
        slab(p, "matassa_%d" % k, (3.0 + 0.5 * k, 10.4 + 0.8 * k, 4.4 + 0.5 * k), (8.6 - 0.5 * k, 11.2 + 0.8 * k, 10.0 - 0.5 * k), AT["STRAW"], ALL)
    slab(p, "mazzuolo", (10.4, 10.4, 6.6), (13.0, 12.4, 9.0), AT["BROWN"], ALL), slab(p, "mazzuolo_manico", (11.3, 10.9, 9.0), (12.1, 11.7, 12.6), AT["WOOD"], ALL)
    for k, (x, z) in enumerate(((17.0, 3.8), (26.0, 3.8), (17.0, 11.4), (26.0, 11.4))):  # a chair upside down
        slab(p, "gambasu_%d" % k, (x, 11.4, z), (x + 0.9, 18.6 if z < 8 else 18.6, z + 0.9), AT["BROWN"], ALL)
    slab(p, "seduta", (17.0, 10.4, 3.8), (26.9, 11.4, 12.3), straw, ALL), slab(p, "traversa_a", (17.9, 14.6, 4.0), (26.0, 15.2, 4.6), AT["BROWN"], ALL), slab(p, "traversa_b", (17.9, 15.6, 11.5), (26.0, 16.2, 12.1), AT["BROWN"], ALL)
    p.write()
    p = Piece("chitarra_sedia", M, W, ao=False)
    cardine(p, 3.6, 12.4, 4.6, 13.0, 7.4, 15.4), p.box("paglia", (4.0, 6.8, 5.0), (12.0, 7.6, 12.6), straw, ALL)
    face, o = R(W, 158 * K, 0, 166 * K, 10 * K), (8, 7.6, 7.0)
    for n, a, b in (("cassa_bassa", (4.8, 7.7, 5.4), (11.2, 12.7, 7.2)), ("vita", (5.7, 12.7, 5.4), (10.3, 14.3, 7.2)), ("cassa_alta", (5.2, 14.3, 5.4), (10.8, 18.1, 7.2))):
        p.box(n, a, b, AT["COPPER"], ALL, {"north": face if n == "cassa_bassa" else AT["COPPER"]}, turn=("x", 22.5, o))
    p.box("manico", (7.4, 16.6, 5.1), (8.6, 27.6, 5.9), AT["BROWN"], ALL, turn=("x", 22.5, o)), p.box("paletta", (6.9, 27.6, 5.2), (9.1, 30.6, 6.0), AT["DARK"], ALL, turn=("x", 22.5, o))
    p.write()
    p = Piece("borsa_ingresso", M, W, ao=False)
    slab(p, "borsa", (1.8, 0, 5.0), (14.2, 6.2, 11.4), AT["HOSE"], ALL), slab(p, "fascia_a", (4.0, -0.0, 4.9), (5.4, 6.3, 11.5), AT["DARK"], ALL), slab(p, "fascia_b", (10.6, 0, 4.9), (12.0, 6.3, 11.5), AT["DARK"], ALL)
    slab(p, "cerniera", (2.4, 6.2, 8.0), (13.6, 6.36, 8.5), AT["STEEL"], ALL), slab(p, "manico", (4.4, 8.4, 7.9), (11.6, 9.0, 8.6), AT["DARK"], ALL), slab(p, "manico_a", (4.4, 6.3, 7.9), (5.0, 8.4, 8.6), AT["DARK"], ALL), slab(p, "manico_b", (11.0, 6.3, 7.9), (11.6, 8.4, 8.6), AT["DARK"], ALL)
    slab(p, "giacca", (2.6, 6.2, 9.0), (13.2, 7.8, 12.4), AT["OLIVE"], ALL), slab(p, "giacca_manica", (12.2, 2.0, 11.4), (13.8, 7.6, 12.8), AT["OLIVE"], ALL)
    for k, x in enumerate((3.4, 6.8)):
        slab(p, "scarpa_%d" % k, (x, 0, 1.4), (x + 2.6, 1.8, 4.6), AT["WHITE"], ALL), slab(p, "suola_%d" % k, (x - 0.1, 0, 0.6), (x + 2.7, 0.6, 4.7), AT["RED"], ALL)
    p.write()


def outreach():
    """Out in the streets [DD-27, DD-28, DD-29, DD-33]: four posters on their stands, the wheel, a table of leaflets, the board of the schools, the dummy one learns on."""
    for k in range(4):
        p = Piece("totem_campagna_%d" % k, M, W, ao=False)
        slab(p, "piede", (1.6, 0, 5.0), (14.4, 1.0, 11.0), AT["CONCRETE"], ALL), slab(p, "cornice", (1.0, 1.0, 7.0), (15.0, 31.0, 9.0), AT["DARK"], ALL)
        scritto(p, "manifesto", 1.6, 14.4, 5.4, 30.2, 6.9, (176 + 18 * k, 0, 193 + 18 * k, 32), 0.1, AT["DARK"], both=True, W=W)
        scritto(p, "manifesto_dietro", 1.6, 14.4, 5.4, 30.2, 9.0, (176 + 18 * k, 0, 193 + 18 * k, 32), 0.1, AT["DARK"], both=True, W=W)
        p.write()
    p = Piece("ruota_domande", M, W, ao=False)
    for k, x in enumerate((9.0, 21.6)):
        slab(p, "gamba_%d" % k, (x, 0, 8.4), (x + 1.4, 16.0, 9.8), AT["BROWN"], ALL)
    slab(p, "traversa", (9.0, 4.0, 8.6), (23.0, 5.0, 9.6), AT["BROWN"], ALL), slab(p, "perno", (15.2, 17.4, 6.6), (16.8, 19.0, 9.6), AT["STEEL"], ALL), slab(p, "schiena", (14.8, 4.6, 8.0), (17.2, 18.6, 9.6), AT["BROWN"], ALL)
    for n, (a, b, c, e) in enumerate(((7.4, 9.6, 24.6, 26.8), (5.0, 12.0, 27.0, 24.4))):  # a round thing made of two
        slab(p, "disco_%d" % n, (a, b, 7.0 + 0.02 * n), (c, e, 8.0 + 0.02 * n), AT["BROWN"], ALL)
    scritto(p, "ruota", 5.6, 26.4, 7.8, 28.6, 6.6, (176, 34, 202, 60), 0.1, AT["BROWN"], W=W)
    slab(p, "stecca", (14.6, 18.6, 8.2), (17.4, 31.0, 9.4), AT["BROWN"], ALL), slab(p, "lancetta", (15.2, 28.8, 5.8), (16.8, 31.4, 8.8), AT["RED"], ALL)
    p.write()
    p = Piece("tavolo_opuscoli", M, W, ao=False)
    slab(p, "piano", (0.6, 11.4, 1.6), (31.4, 12.4, 14.4), AT["WHITE"], ALL), slab(p, "tovaglia", (0.4, 4.0, 1.4), (31.6, 12.0, 1.8), AT["HOSE"], ALL), slab(p, "bordo", (0.4, 10.6, 1.3), (31.6, 11.4, 1.4), AT["YELLOW"], "north")
    for k, (x, z) in enumerate(((1.4, 2.6), (29.4, 2.6), (1.4, 12.4), (29.4, 12.4))):
        slab(p, "gamba_%d" % k, (x, 0, z), (x + 1.2, 11.4, z + 1.2), AT["STEEL"], ALL)
    for k, (x, z, h, c) in enumerate(((3.0, 4.0, 1.6, "PAPER"), (7.4, 4.4, 1.0, "YELLOW"), (3.4, 8.6, 1.2, "TENT"), (7.6, 9.0, 1.8, "PAPER"), (12.0, 4.2, 0.8, "GREEN"))):
        slab(p, "opuscoli_%d" % k, (x, 12.4, z), (x + 3.6, 12.4 + h, z + 3.2), AT[c], ALL)
    slab(p, "cesto", (18.0, 12.4, 4.4), (25.0, 14.4, 10.4), AT["STRAW"], ALL)
    for k, (x, z) in enumerate(((18.8, 5.2), (21.0, 5.0), (22.8, 5.8), (19.4, 7.8), (21.8, 7.6))):
        slab(p, "arancia_%d" % k, (x, 14.2, z), (x + 1.9, 16.0, z + 1.9), AT["ORANGE"], ALL)
    for k, x in enumerate((26.6, 28.6)):
        slab(p, "acqua_%d" % k, (x, 12.4, 8.0), (x + 1.4, 16.0, 9.4), AT["PANE"], ALL), slab(p, "tappo_%d" % k, (x + 0.4, 16.0, 8.4), (x + 1.0, 16.5, 9.0), AT["BLUE"], ALL)
    p.write()
    p = Piece("cartello_prevenzione", M, W, ao=False)
    for n, (z, deg) in enumerate(((5.6, 0), (9.6, 0))):
        slab(p, "anta_%d" % n, (2.4, 0, z), (13.6, 19.0, z + 0.8), AT["WOOD"], ALL)
    scritto(p, "davanti", 3.0, 13.0, 2.6, 18.2, 5.5, (148, 42, 161, 62), 0.1, AT["WOOD"], W=W), scritto(p, "dietro", 3.0, 13.0, 2.6, 18.2, 10.4, (148, 42, 161, 62), 0.1, AT["WOOD"], both=True, W=W), slab(p, "cerniera", (2.4, 18.4, 6.4), (13.6, 19.0, 9.6), AT["STEEL"], ALL)
    p.write()
    p = Piece("lavagna_no", M, W, ao=False)
    slab(p, "tavola", (1.0, 9.6, 7.0), (31.0, 29.4, 8.2), AT["WOOD"], ALL), scritto(p, "gesso", 1.8, 30.2, 10.4, 28.6, 6.9, (203, 34, 247, 62), 0.1, AT["DARK"], W=W), slab(p, "mensola", (3.0, 8.8, 5.6), (29.0, 9.6, 8.4), AT["WOOD"], ALL)
    for k, x in enumerate((5.0, 25.4)):
        slab(p, "zampa_%d" % k, (x, 0, 7.2), (x + 1.4, 9.6, 8.4), AT["BROWN"], ALL), p.box("puntello_%d" % k, (x + 0.2, 0, 8.2), (x + 1.2, 17.0, 9.2), AT["BROWN"], ALL, turn=("x", -22.5, (x + 0.7, 17.0, 8.7)))
    for k, (x, c) in enumerate(((8.0, "WHITE"), (10.6, "YELLOW"), (13.0, "RED"))):
        slab(p, "gessetto_%d" % k, (x, 9.6, 5.9), (x + 1.9, 10.2, 6.5), AT[c], ALL)
    p.write()
    p = Piece("manichino_corso", M, W, ao=False)  # lying on its back on a blanket: no face, a zip, two hands
    slab(p, "coperta", (0.6, 0, 1.0), (31.4, 0.6, 15.0), AT["BLANKET"], ALL), slab(p, "cuscino", (0.9, 0.6, 5.0), (5.4, 1.5, 11.0), AT["WHITE"], ALL)
    slab(p, "testa", (2.0, 1.5, 6.0), (6.0, 5.2, 10.0), AT["CARD"], ALL), slab(p, "collo", (6.0, 1.7, 7.0), (7.2, 3.9, 9.0), AT["CARD"], ALL), slab(p, "busto", (7.2, 0.6, 4.8), (16.6, 4.6, 11.2), AT["HOSE"], ALL), slab(p, "cerniera", (7.4, 4.6, 7.8), (16.2, 4.7, 8.2), AT["STEEL"], ALL)
    for k, z in enumerate((2.8, 11.3)):
        slab(p, "braccio_%d" % k, (8.0, 0.6, z), (17.2, 2.8, z + 1.9), AT["HOSE"], ALL), slab(p, "mano_%d" % k, (17.2, 0.7, z + 0.1), (19.2, 2.4, z + 1.8), AT["CARD"], ALL)
    for k, z in enumerate((5.0, 8.2)):
        slab(p, "gamba_%d" % k, (16.6, 0.6, z), (27.4, 3.6, z + 2.8), AT["DARK"], ALL), slab(p, "scarpa_%d" % k, (27.4, 0.6, z + 0.1), (29.8, 4.8, z + 2.7), AT["RUBBER"], ALL)
    slab(p, "telefono", (21.0, 0.6, 1.8), (23.6, 1.0, 3.2), AT["RUBBER"], ALL), slab(p, "schermo", (21.3, 1.0, 2.0), (23.3, 1.06, 3.0), AT["PANE"], ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "ombre")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    words()
    wrappers(), customs(), service(), farmhouse(), outreach()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
