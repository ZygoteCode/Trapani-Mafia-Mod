#!/usr/bin/env python3
"""
What an election and a town hall put about the town (phase 24): the boards for the posters with a space for each list, the little table for the signatures, the notice board of the Comune, the booth and
the box of a polling station, the big board where the votes are counted, the lectern of a rally. The lists are nobody's: a fish, a chair, a hole in the road. No mark, no name of a party.

    python tools/gen_politica.py                    draws the textures and writes the drafts (.../block/politica)
    python tools/blockbench_mcp.py porta politica   takes them through the MCP: project, checks, exports
"""
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, NARROW, SIDES, board, middle, scribble
from gen_rifatti import shade, smooth

draft.SIZES.update({"tabellone_elettorale": (128, 64), "banchetto_firme": 64, "albo_pretorio": 64, "seggio": 64, "tabellone_spoglio": (128, 64), "leggio_comizio": 64, "casetta_libri": 64, "urna_quartiere": 64, "pannello_abusivo": 64,
                    "nastro_inaugurale": 64, "aiuola_quartiere": 64})


def symbol(d, x, y, r, kind):
    """The round sign of a list."""
    ground = {"pesce": "#1F7A8C", "buca": "#7A6A53", "sedia": "#B56B2A", "sole": "#C7862B", "barca": "#2F6FA8", "limone": "#3F8A5A"}[kind]
    d.ellipse((x - r, y - r, x + r, y + r), fill="#FFFFFF", outline="#2A2A2A", width=3)
    d.ellipse((x - r + 6, y - r + 6, x + r - 6, y + r - 6), fill=ground)
    w = "#FFF8E6"
    if kind == "pesce":
        d.ellipse((x - r * 0.55, y - r * 0.25, x + r * 0.3, y + r * 0.25), fill=w)
        d.polygon(((x + r * 0.2, y), (x + r * 0.6, y - r * 0.32), (x + r * 0.6, y + r * 0.32)), fill=w)
        d.ellipse((x - r * 0.4, y - r * 0.12, x - r * 0.28, y), fill="#1F3A44")
    elif kind == "buca":
        d.ellipse((x - r * 0.55, y - r * 0.05, x + r * 0.55, y + r * 0.42), fill="#2A2622")
        d.polygon(((x - r * 0.18, y + r * 0.1), (x + r * 0.18, y + r * 0.1), (x, y - r * 0.6)), fill="#F08A2C")
    elif kind == "sedia":
        d.rectangle((x - r * 0.3, y - r * 0.55, x - r * 0.18, y + r * 0.5), fill=w)
        d.rectangle((x - r * 0.3, y, x + r * 0.35, y + r * 0.12), fill=w)
        d.rectangle((x + r * 0.23, y, x + r * 0.35, y + r * 0.5), fill=w)
    elif kind == "sole":
        d.ellipse((x - r * 0.35, y - r * 0.35, x + r * 0.35, y + r * 0.35), fill="#FFE27A")
    elif kind == "barca":
        d.polygon(((x - r * 0.55, y + r * 0.1), (x + r * 0.55, y + r * 0.1), (x + r * 0.35, y + r * 0.45), (x - r * 0.35, y + r * 0.45)), fill=w)
        d.polygon(((x, y - r * 0.6), (x, y), (x + r * 0.4, y)), fill=w)
    else:
        d.ellipse((x - r * 0.45, y - r * 0.3, x + r * 0.45, y + r * 0.3), fill="#F6E05A")


def boards():
    def sheet(d):
        d.rectangle((0, 0, 511, 191), fill="#9A7B55")
        for y in range(0, 192, 32):
            d.line((0, y, 511, y), fill="#7F6443", width=2)
        words = (("pesce", "Il Pesce", "FUOR D'ACQUA", "#E9F3F2"), ("buca", "Insieme", "PER LE BUCHE", "#F2EDE2"), ("sedia", "La Sedia", "IN STRADA", "#FBEBD8"), ("limone", "Il Baglio", "PER TUTTI", "#EAF4E6"))
        for k, (kind, a, b, ground) in enumerate(words):
            x = 8 + k * 126
            d.rectangle((x, 10, x + 116, 180), fill=ground)
            symbol(d, x + 58, 66, 44, kind)
            middle(d, (x, 112, x + 116, 136), a, HAND, 21, "#2A2A2A")
            middle(d, (x, 136, x + 116, 158), b, BOLD, 15, "#2A2A2A")
            scribble(d, x + 16, 162, x + 104, "#6A6A6A", 8, 3 + k * 5)
    board("tabellone_elettorale", sheet, 8801, 0.05, "#7A5E3E", (128, 64))
    t = "tabellone_elettorale"
    p = Piece(t, t)
    wood = R(t, 0, 54, 128, 64)
    p.box("tavolato", (0.6, 10, 7.4), (47.4, 30.6, 8.4), wood, ALL, {"north": R(t, 0, 0, 128, 48)})
    for k, x in enumerate((3, 23.2, 43.4)):
        p.box("palo_%d" % k, (x, 0, 8.4), (x + 1.6, 31, 9.8), wood, SIDES + " up")
        p.box("puntello_%d" % k, (x + 0.3, 0, 10.6), (x + 1.3, 17, 11.6), wood, SIDES, turn=("x", -18, (x, 8, 11)))
    p.write()


def stall():
    def sheet(d):
        d.rectangle((0, 0, 255, 127), fill="#F4F1E6")
        d.rectangle((0, 0, 255, 14), fill="#1F7A8C")
        middle(d, (0, 18, 256, 70), "FIRMA QUI", BOLD, 44, "#1F4E5A")
        middle(d, (0, 72, 256, 112), "bastano due minuti", HAND, 24, "#B5493F")
    board("banchetto_firme", sheet, 8802, 0.03, "#1F7A8C")
    t = "banchetto_firme"
    p = Piece(t, t)
    cloth, edge = R(t, 0, 4, 64, 32), R(t, 0, 54, 64, 64)
    front = R(t, 0, 0, 64, 32)
    p.box("piano", (0.6, 11.4, 3), (31.4, 12.2, 13), edge, ALL)
    p.box("telo", (0.8, 2.4, 2.8), (31.2, 11.4, 3), cloth, ALL, {"north": front})
    for k, (x, z) in enumerate(((1.4, 4), (29.4, 4), (1.4, 11.6), (29.4, 11.6))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.2, 11.4, z + 1.2), edge, SIDES)
    paper = R(t, 6, 24, 20, 30)
    for k, (x, z, a) in enumerate(((5, 5, 8), (12.4, 6.4, -6), (20, 4.8, 3))):
        p.box("foglio_%d" % k, (x, 12.2, z), (x + 4.2, 12.3 + k * 0.1, z + 5.6), paper, SIDES + " up", turn=("y", a, (x, 12, z)))
        p.box("penna_%d" % k, (x + 4.6, 12.2, z + 1), (x + 4.9, 12.5, z + 4), edge, SIDES + " up", turn=("y", a * 2, (x, 12, z)))
    p.box("scatola", (26, 12.2, 5), (29.4, 14.8, 9), edge, SIDES + " up")
    p.write()


def notices():
    def sheet(d):
        d.rectangle((0, 0, 255, 191), fill="#3B4A57")
        d.rectangle((8, 8, 247, 183), fill="#E7E2D2")
        d.rectangle((8, 8, 247, 38), fill="#5B2A2A")
        middle(d, (8, 8, 247, 38), "ALBO PRETORIO", BOLD, 24, "#F3E7C2")
        for k, (x, y, w, h) in enumerate(((16, 48, 66, 60), (90, 46, 70, 84), (170, 50, 68, 58), (18, 116, 62, 60), (92, 138, 66, 40), (170, 116, 68, 62))):
            d.rectangle((x, y, x + w, y + h), fill="#FFFFFF")
            d.rectangle((x, y, x + w, y + 7), fill=("#8AA0B4", "#B49A6A", "#8AB49A")[k % 3])
            for j in range(int(h / 11) - 1):
                scribble(d, x + 5, y + 12 + j * 10, x + w - 4, "#6A6A6A", 6, 3 + k * 7 + j)
            d.ellipse((x + w - 17, y + h - 16, x + w - 5, y + h - 4), outline="#3A5A9A", width=2)
    board("albo_pretorio", sheet, 8803, 0.02, "#2F3B45")
    t = "albo_pretorio"
    p = Piece(t, t)
    metal = R(t, 0, 54, 64, 64)
    for k, x in enumerate((1.2, 29.4)):
        p.box("palo_%d" % k, (x, 0, 7.2), (x + 1.4, 29, 8.8), metal, SIDES + " up")
    p.box("cassetta", (1, 9, 6.8), (31, 28, 9), metal, ALL, {"north": R(t, 0, 0, 64, 48)})
    p.box("tetto", (0, 28, 5.4), (32, 29, 10), metal, ALL)
    p.write()


def polling():
    s = Sheet(64, 64, 8804)
    smooth(s, 0, 0, 32, 32, "#D9DDDF", 1.06, 0.92)
    smooth(s, 32, 0, 48, 32, "#C2B08A", 1.08, 0.88)
    smooth(s, 48, 0, 64, 16, "#2F6FA8")
    smooth(s, 48, 16, 64, 32, "#23262B")
    for y in range(24):
        for x in range(32):
            s.px(x, 34 + y, shade(hexc("#B98B56"), 1.1 - 0.01 * y - (0.08 if x % 8 == 7 else 0)))
    smooth(s, 32, 34, 48, 58, "#F4F1E6")
    smooth(s, 48, 34, 64, 58, "#8E9AA2", 1.2, 0.8)
    s.save("seggio")
    t = "seggio"
    white, card, blue, black, wood, paper, steel = R(t, 0, 0, 32, 32), R(t, 32, 0, 48, 32), R(t, 48, 0, 64, 16), R(t, 48, 16, 64, 32), R(t, 0, 34, 32, 58), R(t, 32, 34, 48, 58), R(t, 48, 34, 64, 58)
    p = Piece("cabina_elettorale", t)
    p.box("fianco_a", (0.6, 4, 2), (1.4, 31, 15), white, ALL)
    p.box("fianco_b", (14.6, 4, 2), (15.4, 31, 15), white, ALL)
    p.box("fondo", (1.4, 4, 14.2), (14.6, 31, 15), white, "north south up")
    p.box("mensola", (1.4, 15, 6), (14.6, 15.8, 14.2), wood, "north up down")
    p.box("tendina", (1.4, 17, 2.2), (14.6, 30.2, 2.5), blue, ALL)
    p.box("asta", (0.6, 30.2, 1.9), (15.4, 30.9, 2.7), steel, ALL)
    p.box("matita", (9, 15.8, 9), (9.4, 16.2, 12), black, SIDES + " up", turn=("y", 30, (9, 16, 10)))
    for k, (x, z) in enumerate(((0.6, 2), (14.4, 2), (0.6, 14), (14.4, 14))):
        p.box("piede_%d" % k, (x, 0, z), (x + 1, 4, z + 1), steel, SIDES)
    p.write()
    p = Piece("urna_elettorale", t)
    p.box("piano", (0.6, 11, 1.6), (31.4, 12, 14.4), wood, ALL)
    for k, (x, z) in enumerate(((1.4, 2.4), (29.4, 2.4), (1.4, 12.4), (29.4, 12.4))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.2, 11, z + 1.2), wood, SIDES)
    p.box("urna", (3, 12, 4), (12, 21, 12), card, SIDES + " up")
    p.box("fessura", (5.4, 21, 7.7), (9.6, 21.05, 8.3), black, "up")
    p.box("sigillo", (7, 14, 3.9), (8.6, 20, 4), blue, "north")
    p.box("schede", (15, 12, 5), (19.4, 14.4, 10.6), paper, SIDES + " up")
    p.box("registro", (21, 12, 4.6), (27.6, 12.8, 10), white, SIDES + " up", turn=("y", 5, (24, 12, 7)))
    p.box("timbro", (28.4, 12, 8.6), (29.8, 14.6, 10), black, SIDES + " up")
    p.write()


def count():
    def sheet(d):
        d.rectangle((0, 0, 511, 191), fill="#1F2A30")
        middle(d, (0, 4, 512, 40), "SPOGLIO", BOLD, 30, "#F2E6B8")
        for k, c in enumerate(("#4C9AA0", "#C7862B", "#3F8A5A", "#B5493F", "#8A4FA0")):
            y = 48 + k * 28
            d.rectangle((14, y, 34, y + 18), fill=c)
            scribble(d, 44, y + 2, 170, "#D8D8D0", 13, 5 + k * 9)
            d.rectangle((190, y + 2, 190 + (250, 176, 132, 96, 60)[k], y + 16), fill=c)
    board("tabellone_spoglio", sheet, 8805, 0.02, "#39464D", (128, 64))
    t = "tabellone_spoglio"
    p = Piece(t, t)
    metal = R(t, 0, 54, 128, 64)
    p.box("lavagna", (0.6, 9, 7.2), (47.4, 31, 8.4), metal, ALL, {"north": R(t, 0, 0, 128, 48)})
    for k, x in enumerate((4, 42.6)):
        p.box("palo_%d" % k, (x, 0, 8.4), (x + 1.4, 30, 9.8), metal, SIDES + " up")
        p.box("base_%d" % k, (x - 0.4, 0, 4), (x + 1.8, 1, 13), metal, SIDES + " up")
    p.write()


def lectern():
    def sheet(d):
        d.rectangle((0, 0, 255, 159), fill="#F7F3E6")
        d.rectangle((0, 118, 255, 159), fill="#1F7A8C")
        symbol(d, 128, 58, 50, "sole")
        middle(d, (0, 120, 256, 158), "PIAZZA!", BOLD, 34, "#FFF8E6")
    board("leggio_comizio", sheet, 8806, 0.02, "#2F4A52")
    t = "leggio_comizio"
    p = Piece(t, t)
    dark = R(t, 0, 54, 64, 64)
    p.box("corpo", (3, 0, 5), (13, 15, 11), dark, SIDES + " up")
    p.box("emblema", (3.6, 5.6, 4.6), (12.4, 11.1, 5), dark, ALL, {"north": R(t, 0, 0, 64, 40)})  # as wide and as high as its sheet: a round sign stays round
    p.box("piano", (2, 15, 4), (14, 16, 12), dark, ALL, turn=("x", -14, (8, 15, 8)))
    p.box("asta", (7.7, 16, 7), (8.3, 21, 7.6), dark, SIDES, turn=("x", 12, (8, 16, 7)))
    p.box("microfono", (7.3, 20.4, 4.8), (8.7, 22, 7), dark, ALL)
    p.write()


def library():
    """The little house of the books of a quarter: one takes one, one leaves one."""
    s = Sheet(64, 64, 8821)
    rng = random.Random(8821)
    smooth(s, 0, 0, 40, 40, "#3E7F78", 1.12, 0.86)
    for y in range(3, 37):  # the glass of the door and the books behind it
        for x in range(4, 36):
            edge = x in (4, 35) or y in (3, 36) or y in (19, 20)
            s.px(x, y, hexc("#F2EBDA") if edge else shade(hexc("#33271C"), 1))
    for shelf in (18, 35):
        x = 6
        while x < 33:
            w, h, c = rng.randrange(2, 4), rng.randrange(8, 14), hexc(rng.choice(("#C4483C", "#E8C060", "#3E6EAA", "#58905F", "#F0E6C8", "#8A4FA0", "#D98E4A")))
            for i in range(x, min(33, x + w)):
                for y in range(shelf - h, shelf + 1):
                    s.px(i, y, shade(c, 1.12 if i == x else 0.9 if y == shelf - h + 2 else 1))
            x += w + (rng.randrange(5) == 0)
    smooth(s, 40, 0, 64, 24, "#B5523E", 1.14, 0.84)
    smooth(s, 40, 24, 64, 48, "#8A6A44", 1.12, 0.82)
    smooth(s, 0, 40, 40, 64, "#4C918A", 1.1, 0.86)
    s.save("casetta_libri")
    t = "casetta_libri"
    p = Piece(t, t)
    front, side, roof, post = R(t, 0, 0, 40, 40), R(t, 0, 40, 40, 64), R(t, 40, 0, 64, 24), R(t, 40, 24, 64, 48)
    p.box("palo", (7, 0, 7), (9, 12, 9), post, SIDES), p.box("base", (4.6, 0, 4.6), (11.4, 0.8, 11.4), post, SIDES + " up")
    p.box("mensola", (2.4, 12, 3.4), (13.6, 13, 12.6), post, ALL)
    p.box("cassa", (3, 13, 4), (13, 23.6, 12), side, SIDES + " up", {"north": front})
    p.box("pomello", (11.4, 17.8, 3.4), (12.2, 18.6, 4), roof, ALL)
    for k, a in enumerate((28, -28)):
        x0, x1 = (1, 8.6) if k == 0 else (7.4, 15)
        p.box("falda_%d" % k, (x0, 26.6, 2.6), (x1, 27.6, 13.4), roof, ALL, turn=("z", a, (8, 27.6, 8)))
    p.box("timpano_a", (4.6, 23.6, 4.2), (11.4, 24.7, 11.8), side, SIDES), p.box("timpano_b", (6.4, 24.7, 4.2), (9.6, 25.7, 11.8), side, SIDES)
    p.write()


def box_of_the_quarter():
    """A small table, a cardboard box with a slot, the sheet with the three things to choose from."""
    def sheet(d):
        d.rectangle((0, 0, 159, 107), fill="#F6F1E2")
        d.rectangle((0, 0, 159, 24), fill="#3F8A5A")
        middle(d, (0, 0, 159, 24), "SCEGLIAMO NOI", BOLD, 15, "#FFFFFF")
        for k, (mark, c) in enumerate((("1", "#2F6FA8"), ("2", "#C7862B"), ("3", "#B5493F"))):
            y = 32 + k * 25
            d.ellipse((8, y, 28, y + 20), fill=c), middle(d, (8, y, 28, y + 20), mark, BOLD, 14, "#FFFFFF")
            scribble(d, 36, y + 4, 148, "#5A5A5A", 9, 5 + k * 7)
        d.rectangle((0, 112, 159, 215), fill="#C49A66")
        for y in range(112, 216, 6):
            d.line((0, y, 159, y), fill="#B98E5A", width=1)
        d.rectangle((40, 150, 120, 156), fill="#2A2018")
        middle(d, (0, 164, 159, 196), "QUI", HAND, 26, "#3A2A1C")
        d.rectangle((164, 0, 255, 215), fill="#E9E4D6")
        for y in range(0, 216, 12):
            d.line((164, y, 255, y), fill="#DBD4C2", width=2)
    board("urna_quartiere", sheet, 8822, 0.03, "#7A5A3C")
    t = "urna_quartiere"
    p = Piece(t, t)
    cloth, wood, card = R(t, 41, 0, 64, 40), R(t, 41, 54, 64, 64), R(t, 0, 28, 40, 34)
    for k, (x, z) in enumerate(((1, 3), (14, 3), (1, 12), (14, 12))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1, 11, z + 1), wood, SIDES)
    p.box("piano", (0.4, 11, 2.4), (15.6, 12, 13.6), cloth, ALL), p.box("telo", (0.5, 7, 2.3), (15.5, 11, 2.7), cloth, "north south east west")
    p.box("scatola", (1.6, 12, 5), (8, 18.4, 11), card, ALL, {"north": R(t, 0, 28, 40, 54), "up": R(t, 0, 28, 40, 40)})
    p.box("foglio", (9, 12, 7.6), (15, 19, 8), wood, ALL, {"north": R(t, 0, 0, 40, 27)}, turn=("x", -12, (12, 12, 8)))
    p.box("matita", (9.6, 12, 4.6), (13, 12.5, 5.1), R(t, 0, 0, 40, 5), ALL, turn=("y", 24, (11, 12, 5)))
    p.write()


def illegal():
    """Posters where there is no board for them: a sheet of old plywood tied to nothing with wire, one poster over the other, half torn."""
    def sheet(d):
        d.rectangle((0, 0, 255, 215), fill="#8F7350")
        for k, (x, y, w, h, c, word, by) in enumerate(((6, 4, 116, 98, "#EFE3C4", "VOTA!", "#B5493F"), (120, 10, 128, 90, "#DCE8EC", "ANCHE TU", "#2F6FA8"), (14, 92, 122, 104, "#F1D9A2", "FORSE", "#6A5A3A"), (126, 88, 118, 112, "#E6E2D4", "INSIEME?", "#3F8A5A"))):
            d.polygon(((x, y + 4), (x + w * 0.7, y), (x + w, y + 10), (x + w - 6, y + h), (x + w * 0.4, y + h - 8), (x + 4, y + h - 2)), fill=c)
            middle(d, (x, y + 12, x + w, y + 44), word, BOLD, 25, by)
            scribble(d, x + 12, y + 54, x + w - 16, "#5A5A5A", 9, 3 + k * 5), scribble(d, x + 12, y + 72, x + w - 30, "#5A5A5A", 9, 8 + k * 3)
        for x, y, r in ((60, 100, 16), (190, 96, 20), (120, 40, 12)):
            d.polygon(((x - r, y), (x, y - r * 0.7), (x + r, y + 2), (x + 3, y + r)), fill="#8F7350")
    board("pannello_abusivo", sheet, 8823, 0.09, "#6A5238", rust=((4, 4, 14), (58, 6, 18)))
    t = "pannello_abusivo"
    p = Piece(t, t)
    wood = R(t, 0, 54, 64, 64)
    p.box("tavola", (0.4, 4, 7.4), (15.6, 27, 8.2), wood, ALL, {"north": R(t, 0, 0, 64, 54)}, turn=("z", 4, (8, 14, 8)))
    for k, x in enumerate((2, 12.6)):
        p.box("gamba_%d" % k, (x, 0, 8.2), (x + 1.4, 24, 9.4), wood, SIDES + " up", turn=("z", (-3, 5)[k], (x, 8, 9)))
    p.box("puntello", (7.2, 0, 10), (8.4, 17, 11), wood, SIDES, turn=("x", -20, (8, 8, 10)))
    p.box("strappo", (9, 9, 7), (14, 15, 7.3), wood, ALL, {"north": R(t, 4, 26, 24, 46)}, turn=("x", 14, (11, 15, 7.2)))
    p.write()


def ribbon():
    """Two posts and a ribbon to be cut, three metres long, with a bow in the middle."""
    s = Sheet(64, 64, 8824)
    smooth(s, 0, 0, 64, 12, "#C4362E", 1.16, 0.84), smooth(s, 0, 12, 32, 24, "#D9473C", 1.14, 0.86)
    smooth(s, 0, 24, 16, 64, "#C9A44E", 1.18, 0.78), smooth(s, 16, 24, 40, 48, "#3A3A40", 1.12, 0.86)
    s.save("nastro_inaugurale")
    t = "nastro_inaugurale"
    p = Piece(t, t, ao=False)
    red, bow, brass, foot = R(t, 0, 0, 64, 12), R(t, 0, 12, 32, 24), R(t, 0, 24, 16, 64), R(t, 16, 24, 40, 48)
    for k, x in enumerate((1.4, 45.2)):
        p.box("piede_%d" % k, (x - 1, 0, 6.6), (x + 2.4, 0.8, 10), foot, SIDES + " up"), p.box("asta_%d" % k, (x, 0.8, 7.6), (x + 1.4, 15, 9), brass, SIDES), p.box("pomo_%d" % k, (x - 0.5, 15, 7.1), (x + 1.9, 17, 9.5), brass, ALL)
    p.box("nastro_a", (2.4, 11.2, 8), (23, 13.2, 8.4), red, ALL, turn=("z", -3, (2.4, 13, 8.2))), p.box("nastro_b", (25, 11.2, 8), (45.6, 13.2, 8.4), red, ALL, turn=("z", 3, (45.6, 13, 8.2)))
    p.box("nodo", (22.8, 9.4, 7.4), (25.2, 12.4, 9), bow, ALL)
    for k, (x0, x1, a) in enumerate(((18.8, 23, 18), (25, 29.2, -18))):
        p.box("fiocco_%d" % k, (x0, 10.6, 7.5), (x1, 14, 8.9), bow, ALL, turn=("z", a, (24, 11, 8.2)))
    for k, (x, a) in enumerate(((22, 10), (24.6, -10))):
        p.box("coda_%d" % k, (x, 3.6, 7.9), (x + 1.5, 10, 8.3), bow, ALL, turn=("z", a, (24, 10, 8)))
    p.write()


def bed():
    """A flower bed a quarter looks after: a kerb of planks, earth, a rosemary, three geraniums, a card nobody can read."""
    s = Sheet(64, 64, 8825)
    rng = random.Random(8825)
    smooth(s, 0, 0, 64, 12, "#9A7448", 1.14, 0.8)
    for y in range(12, 36):
        for x in range(64):
            s.px(x, y, shade(hexc("#5A412C"), 1 + rng.uniform(-0.12, 0.12)))
    for y in range(36, 64):
        for x in range(32):
            s.px(x, y, shade(hexc(("#5E7F5A", "#6E8F66", "#4E6E4C")[rng.randrange(3)]), 1))
        for x in range(32, 64):
            s.px(x, y, shade(hexc(("#C8443C", "#D85A4C", "#4F7F48", "#E07A6A")[rng.randrange(4)]), 1))
    s.save("aiuola_quartiere")
    t = "aiuola_quartiere"
    p = Piece(t, t)
    plank, earth, green, red = R(t, 0, 0, 64, 12), R(t, 0, 12, 64, 36), R(t, 0, 36, 32, 64), R(t, 32, 36, 64, 64)
    p.box("terra", (1, 0, 1), (31, 3.6, 15), earth, "up")
    for k, (a, b) in enumerate((((0, 0, 0), (32, 4.4, 1.2)), ((0, 0, 14.8), (32, 4.4, 16)), ((0, 0, 1.2), (1.2, 4.4, 14.8)), ((30.8, 0, 1.2), (32, 4.4, 14.8)))):
        p.box("bordo_%d" % k, a, b, plank, SIDES + " up")
    p.box("cespo", (3, 3.4, 4.4), (10, 5.2, 11), green, SIDES + " up")
    for k, (x, z, h, axis, a) in enumerate(((3.4, 5, 7, "z", 16), (5.4, 5.6, 9.6, "z", 5), (7.6, 5, 8, "z", -12), (4.6, 8.4, 6.4, "x", 14), (6.8, 8.6, 8.4, "x", 8), (8.6, 7.8, 6, "z", -20))):
        p.box("ramo_%d" % k, (x, 4, z), (x + 1.3, 4 + h, z + 1.3), green, SIDES + " up", turn=(axis, a, (x + 0.6, 4, z + 0.6)))
    for k, (x, z) in enumerate(((13.4, 4), (19, 8.4), (24.6, 4.2))):
        p.box("foglie_%d" % k, (x, 3.4, z), (x + 4.2, 5.4, z + 4.2), green, SIDES + " up", turn=("y", 20 * k, (x + 2, 4, z + 2)))
        for j, (dx, dz, h) in enumerate(((0.4, 0.6, 2.6), (2.2, 1.6, 3.6), (0.8, 2.6, 1.8))):
            p.box("stelo_%d%d" % (k, j), (x + dx + 0.6, 5.2, z + dz + 0.6), (x + dx + 0.9, 5.2 + h, z + dz + 0.9), green, SIDES)
            p.box("fiore_%d%d" % (k, j), (x + dx, 5 + h, z + dz), (x + dx + 1.6, 6.4 + h, z + dz + 1.6), red, SIDES + " up", turn=("y", 15 * j + 10, (x + dx + 0.8, 6, z + dz + 0.8)))
    p.box("cartellino", (28, 3.4, 10), (28.6, 9, 10.6), plank, SIDES), p.box("scritta", (26.4, 7.4, 9.6), (30.4, 10.4, 10), plank, ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "politica")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    boards()
    stall()
    notices()
    polling()
    count()
    lectern()
    library()
    box_of_the_quarter()
    illegal()
    ribbon()
    bed()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
