#!/usr/bin/env python3
"""
What an election and a town hall put about the town (phase 24): the boards for the posters with a space for each list, the little table for the signatures, the notice board of the Comune, the booth and
the box of a polling station, the big board where the votes are counted, the lectern of a rally. The lists are nobody's: a fish, a chair, a hole in the road. No mark, no name of a party.

    python tools/gen_politica.py                    draws the textures and writes the drafts (.../block/politica)
    python tools/blockbench_mcp.py porta politica   takes them through the MCP: project, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, NARROW, SIDES, board, middle, scribble
from gen_rifatti import shade, smooth

draft.SIZES.update({"tabellone_elettorale": (128, 64), "banchetto_firme": 64, "albo_pretorio": 64, "seggio": 64, "tabellone_spoglio": (128, 64), "leggio_comizio": 64})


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


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "politica")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    boards()
    stall()
    notices()
    polling()
    count()
    lectern()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
