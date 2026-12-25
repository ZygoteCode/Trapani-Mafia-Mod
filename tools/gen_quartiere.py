#!/usr/bin/env python3
"""
What stands before the shops of the quarter (phase 22 [CO-22...CO-42]): the sewing machine, the chart of the optician, the rocking horse, the cobbler's bench, the jars of herbs, the backdrop of
the photographer with his camera on three legs, the table of the watchmaker. All of it drawn here, no brand on anything.

    python tools/gen_quartiere.py                     draws the textures and writes the drafts (.../block/quartiere)
    python tools/blockbench_mcp.py porta quartiere    takes them through the MCP: projects, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, board, middle
from gen_rifatti import shade, smooth

Q, T = "quartiere", "quartiere_teli"  # the sheet of the colours; the chart on the left of the other, the backdrop on its right
draft.SIZES.update({Q: 128, T: 128})
SIDES = "north south east west"
CELL = {n: (k % 8 * 16, k // 8 * 16) for k, n in enumerate(("ghisa", "noce", "nero", "oro", "acciaio", "cuoio", "tela", "rosso", "miele", "crine", "vetro", "erba", "fiori", "carta", "quadrante", "ottone",
                                                         "stoffa", "suola", "gesso", "lente"))}


def r(name, w=16, h=16):
    x, y = CELL[name]
    return R(Q, x, y, x + w, y + h, w == 16 and h == 16)


def textures():
    s = Sheet(128, 128, 7800)
    flat = {"ghisa": "#2B2E33", "noce": "#6B4428", "nero": "#17181B", "oro": "#C9A44F", "acciaio": "#AEB6BC", "cuoio": "#8A4B26", "tela": "#E6DCC6", "rosso": "#B5302A", "miele": "#D9A35A", "crine": "#5A3420",
            "vetro": "#B9D6D2", "erba": "#6E8F4A", "fiori": "#C9A3C2", "carta": "#F1EBDA", "ottone": "#B98A3C", "stoffa": "#C2384A", "suola": "#2E2018", "gesso": "#F4F4F0", "lente": "#9FC3D6"}
    for n, c in flat.items():
        x, y = CELL[n]
        smooth(s, x, y, x + 16, y + 16, c, 1.1, 0.84, spread=0.05 if n in ("noce", "crine", "erba", "fiori") else 0.02)
    x0, y0 = CELL["noce"]
    for y in range(16):
        for x in range(16):
            if (y * 3 + x // 5) % 7 == 0:
                s.px(x0 + x, y0 + y, shade(hexc("#54331D"), 1.0))
    x0, y0 = CELL["nero"]  # the gilt flourish on the arm of the machine
    for x in range(2, 14):
        s.px(x0 + x, y0 + 7 + int(round(2 * math.sin(x * 0.9))), hexc("#D8B65C"))
    x0, y0 = CELL["erba"]
    for k in range(50):
        s.px(x0 + s.rng.randrange(16), y0 + s.rng.randrange(16), shade(hexc(s.rng.choice(("#8FB05C", "#4E6E34", "#A9B878"))), 1))
    x0, y0 = CELL["fiori"]
    for k in range(46):
        s.px(x0 + s.rng.randrange(16), y0 + s.rng.randrange(16), shade(hexc(s.rng.choice(("#E3C9DE", "#A878A0", "#E8D9A0"))), 1))
    x0, y0 = CELL["quadrante"]
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            s.px(x0 + x, y0 + y, hexc("#C9A44F") if d > 6.6 else hexc("#F7F3E6"))
    for k in range(12):
        a = math.pi * k / 6
        s.px(x0 + int(round(7.5 + 5.4 * math.sin(a))), y0 + int(round(7.5 - 5.4 * math.cos(a))), hexc("#26282C"))
    for k in range(5):
        s.px(x0 + 7, y0 + 7 - k, hexc("#26282C"))
        s.px(x0 + 7 + min(k, 3), y0 + 7 + k // 2, hexc("#26282C"))
    s.save(Q)

    def cloths(d):
        chart(d), drop(d)

    def chart(d):  # letters smaller and smaller: none of the charts one really uses
        d.rectangle((0, 0, 255, 511), fill="#F7F7F2"), d.rectangle((0, 0, 255, 511), outline="#8C9298", width=6)
        for row, (text, size) in enumerate((("T", 104), ("R A", 82), ("P A N", 62), ("I F E L", 48), ("C O Z A S", 36), ("M U L I N U", 27), ("S A L I E V E N T U", 19))):
            middle(d, (0, (12, 118, 208, 284, 344, 394, 432)[row], 255, (120, 208, 280, 338, 386, 426, 456)[row]), text, BOLD, size, "#1B1C20")
        d.rectangle((24, 470, 231, 478), fill="#B5302A"), d.rectangle((24, 486, 231, 494), fill="#3F8552")

    def drop(d):  # a painted sky, a balustrade, a column: as in the portraits of grandparents
        for y in range(512):
            t = y / 511
            d.line((256, y, 511, y), fill=tuple(int(a * (1 - t) + b * t) for a, b in zip((112, 140, 168), (216, 204, 180))))
        for cx, cy, w in ((336, 90, 60), (446, 60, 46), (426, 150, 70), (316, 200, 50)):
            for k in range(5):
                d.ellipse((cx - w + k * w * 0.4, cy - 14 - (k % 3) * 8, cx - w * 0.4 + k * w * 0.4, cy + 18), fill=(206, 208, 204))
        d.rectangle((256, 330, 511, 346), fill="#B9AE98"), d.rectangle((256, 424, 511, 440), fill="#A79C86")
        for k in range(8):
            x = 264 + 32 * k
            d.ellipse((x, 350, x + 18, 384), fill="#C9BFA9"), d.rectangle((x + 5, 380, x + 13, 424), fill="#B9AE98")
        d.rectangle((452, 120, 492, 440), fill="#D2C8B2"), d.rectangle((442, 104, 502, 124), fill="#C2B79F")
        d.rectangle((256, 440, 511, 511), fill="#8C7F6A")
    board(T, cloths, 7801, 0.015, "#8C9298", (128, 128))


def machine():
    p = Piece("macchina_cucire", Q, ao=False)
    for k, x in enumerate((1.4, 13.4)):
        for j, z in enumerate((3, 11.6)):
            p.box("gamba_%d%d" % (k, j), (x, 0, z), (x + 1.2, 9, z + 1.2), r("ghisa"), SIDES)
        p.box("traversa_%d" % k, (x + 0.2, 2.4, 4), (x + 1, 3.2, 12), r("ghisa"), "east west up down")
        p.box("fregio_%d" % k, (x + 0.3, 4.4, 5.4), (x + 0.9, 7.4, 10.4), r("ghisa"), "north south east west up down", turn=("x", 45, (x + 0.6, 5.9, 7.9)))
    p.box("pedale", (4.4, 1.2, 5), (11.6, 1.8, 11), r("ghisa"), ALL, turn=("x", 12, (8, 1.5, 8)))
    p.box("perno", (1.6, 2.4, 7.6), (14.4, 3, 8.4), r("ghisa"), "north south up down")
    p.box("tirante", (7.6, 1.6, 7.7), (8.4, 2.6, 8.3), r("ghisa", 4, 4), SIDES)
    p.box("volano", (13, 3.2, 6.6), (13.4, 8, 11.2), r("ghisa"), SIDES + " up down")
    p.box("piano", (0.4, 9, 2), (15.6, 10, 13.6), r("noce"), ALL)
    p.box("cassetto", (1.2, 7.2, 1.6), (4.8, 9, 6), r("noce"), "north south east west down")
    p.box("base", (3.4, 10, 6), (13, 10.8, 10), r("nero"), SIDES + " up")
    p.box("colonna", (10.6, 10.8, 6.9), (12.8, 14.6, 9.1), r("nero"), SIDES + " up")
    p.box("braccio", (4.4, 13, 7.1), (10.6, 14.8, 8.9), r("nero"), ALL)
    p.box("testa", (4, 11.8, 7), (5.8, 15, 9), r("nero"), ALL)
    p.box("ago", (4.7, 10.8, 7.8), (5.1, 11.8, 8.2), r("acciaio", 2, 2), SIDES)
    p.box("ruota", (12.8, 12, 6.2), (13.6, 15.6, 9.8), r("acciaio"), ALL)
    p.box("rocchetto", (8, 14.8, 7.5), (9, 16, 8.5), r("stoffa"), SIDES + " up")
    p.box("tela", (1.2, 10, 4.4), (8.4, 10.4, 11.6), r("stoffa"), "north south west up")
    p.write()


def chart_stand():
    p = Piece("tabella_ottica", T, Q, ao=False)
    p.box("piede", (3, 0, 5), (13, 1, 11), r("acciaio"), SIDES + " up")
    p.box("asta", (7.4, 1, 8.2), (8.6, 8, 9.2), r("acciaio"), SIDES)
    p.box("tabella", (1.6, 8, 7.4), (14.4, 31, 8.2), R(T, 1, 1, 3, 10), ALL, {"north": R(T, 0, 0, 64, 126)})
    p.box("lampada", (5, 31, 5.4), (11, 32, 8.4), r("acciaio"), ALL)
    p.write()


def rocking():
    p = Piece("cavallo_dondolo", Q, ao=False)
    for k, x in enumerate((3.6, 11)):
        for j, (a, z0, z1, y) in enumerate(((16, 0.4, 5.4, 0.9), (0, 5.2, 10.8, 0.2), (-16, 10.6, 15.6, 0.9))):
            p.box("pattino_%d%d" % (k, j), (x, y, z0), (x + 1.4, y + 1, z1), r("rosso"), ALL, turn=("x", a, (x, y + 0.5, (z0 + z1) / 2)))
        for j, z in enumerate((4, 10.6)):
            p.box("zampa_%d%d" % (k, j), (x + 0.1, 1.2, z), (x + 1.4, 7, z + 1.5), r("miele"), SIDES, turn=("x", (-8, 8)[j], (x, 7, z)))
    p.box("corpo", (4.4, 6.4, 3.4), (11.6, 10.4, 12.6), r("miele"), ALL)
    p.box("sella", (4.1, 9.6, 6.2), (11.9, 11, 10), r("rosso"), ALL)
    p.box("collo", (6, 9.4, 1.8), (10, 14.6, 5), r("miele"), ALL, turn=("x", -18, (8, 10, 4)))
    p.box("muso", (6.3, 12.8, -1.4), (9.7, 15.6, 3.2), r("miele"), ALL, turn=("x", 14, (8, 14, 2)))
    p.box("criniera", (7.3, 10.6, 4.4), (8.7, 16, 6), r("crine"), ALL, turn=("x", -18, (8, 10, 4)))
    p.box("coda", (7.2, 4.6, 12.4), (8.8, 9.8, 13.8), r("crine"), SIDES + " down", turn=("x", 14, (8, 9.8, 12.6)))
    p.box("manico", (3.4, 13, 3.2), (12.6, 13.8, 4), r("noce"), ALL)
    for k, x in enumerate((6, 9.4)):
        p.box("orecchio_%d" % k, (x, 15.2, 1.6), (x + 0.7, 16, 2.6), r("miele"), SIDES + " up")
    p.write()


def cobbler():
    p = Piece("banco_scarpe", Q, ao=False)
    p.box("piano", (0.6, 6.4, 2), (15.4, 7.4, 14), r("noce"), ALL)
    for k, (x, z) in enumerate(((1, 2.4), (13.6, 2.4), (1, 12.2), (13.6, 12.2))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.4, 6.4, z + 1.4), r("noce"), SIDES)
    p.box("grembiule", (4, 1.4, 1.7), (12, 6.4, 2), r("cuoio"), "north east west down")
    for k, (x, a) in enumerate(((1.6, 8), (5.2, -4))):  # the lasts, one with its shoe
        what = "miele" if k == 0 else "cuoio"
        p.box("forma_%d" % k, (x, 7.4, 4), (x + 2.6, 9.4, 11), r(what), ALL, turn=("y", a, (x + 1.3, 7.4, 7.5)))
        p.box("caviglia_%d" % k, (x, 9.4, 7.8), (x + 2.6, 12.4, 11), r(what), SIDES + " up", turn=("y", a, (x + 1.3, 7.4, 7.5)))
    p.box("suola", (4.9, 7.4, 3.6), (8.1, 7.8, 11.4), r("suola"), ALL, turn=("y", -4, (6.5, 7.4, 7.5)))
    p.box("manico", (9.6, 7.4, 8.6), (14.4, 8.2, 9.4), r("miele"), ALL, turn=("y", 24, (12, 7.8, 9)))
    p.box("martello", (9, 7.4, 7.2), (10, 8.6, 10.6), r("acciaio"), ALL, turn=("y", 24, (12, 7.8, 9)))
    p.box("lattina", (11.4, 7.4, 3.6), (14, 9, 6.2), r("rosso"), SIDES + " up")
    p.box("spazzola", (9.8, 7.4, 4), (11, 8.4, 6.6), r("crine"), ALL)
    p.write()


def jars():
    p = Piece("barattoli_erbe", Q, ao=False)
    for k, y in enumerate((0, 7.4, 14.8)):
        p.box("ripiano_%d" % k, (0.4, y, 6), (15.6, y + 0.9, 15.6), r("noce"), ALL if k else SIDES + " up")
    for k, x in enumerate((0.4, 14.8)):
        p.box("spalla_%d" % k, (x, 0.9, 6), (x + 0.8, 14.8, 15.6), r("noce"), SIDES)
    p.box("fondo", (1.2, 0.9, 15), (14.8, 14.8, 15.6), r("noce"), "north")
    for row, y in enumerate((0.9, 8.3)):
        for k in range(4):
            x = 1.6 + 3.3 * k
            what = ("erba", "fiori", "miele", "carta")[(k + 2 * row) % 4]
            p.box("dentro_%d%d" % (row, k), (x, y, 8), (x + 2.8, y + 3.6, 10.8), r(what), SIDES + " up")
            p.box("vetro_%d%d" % (row, k), (x, y + 3.6, 8), (x + 2.8, y + 4.6, 10.8), r("vetro"), SIDES)
            p.box("lume_%d%d" % (row, k), (x + 2.2, y + 0.4, 7.9), (x + 2.5, y + 4.2, 8), r("vetro", 2, 6), "north")
            p.box("tappo_%d%d" % (row, k), (x + 0.2, y + 4.6, 8.2), (x + 2.6, y + 5.5, 10.6), r("ottone"), SIDES + " up")
            p.box("etichetta_%d%d" % (row, k), (x + 0.4, y + 1.2, 7.8), (x + 1.9, y + 2.5, 8), r("carta", 4, 4), "north")
    p.write()


def studio():
    p = Piece("fondale_foto", T, Q, ao=False)
    p.box("telo", (0.4, 0.4, 14.6), (15.6, 31, 15), R(T, 66, 1, 70, 10), ALL, {"north": R(T, 64, 0, 128, 126)})
    for k, x in enumerate((0, 15.4)):  # what holds it up
        p.box("montante_%d" % k, (x, 0, 14.9), (x + 0.6, 30.8, 15.5), r("noce", 4, 16), SIDES)
    p.box("rullo", (0, 30.6, 14.2), (16, 31.8, 15.4), r("noce"), ALL)
    for k, (x, z, a) in enumerate(((5, 3, 14), (10.4, 3, -14))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 0.6, 12, z + 0.6), r("noce", 4, 12), SIDES, turn=("z", a, (x + 0.3, 12, z + 0.3)))
    p.box("gamba_2", (7.7, 0, 6), (8.3, 12, 6.6), r("noce", 4, 12), SIDES, turn=("x", -14, (8, 12, 6.3)))
    p.box("macchina", (5.8, 12, 2.6), (10.2, 16, 6), r("noce"), ALL)
    p.box("soffietto", (6.4, 12.6, 6), (9.6, 15.4, 8), r("suola"), ALL)
    p.box("lente", (7, 13, 8), (9, 15, 9), r("ottone"), ALL)
    p.box("panno", (5.5, 12.6, 1.4), (10.5, 16.4, 2.6), r("suola"), ALL)
    p.write()


def watches():
    p = Piece("banco_orologi", Q, ao=False)
    p.box("piano", (0.6, 9, 3), (15.4, 10, 14), r("noce"), ALL)
    for k, (x, z) in enumerate(((1, 3.4), (13.8, 3.4), (1, 12.4), (13.8, 12.4))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.2, 9, z + 1.2), r("noce"), SIDES)
    p.box("cassettini", (1.4, 6, 3.6), (14.6, 9, 13), r("noce"), "north south east west down")
    dial = R(Q, *CELL["quadrante"], CELL["quadrante"][0] + 16, CELL["quadrante"][1] + 16)
    for k, (x, z, w, a) in enumerate(((1.6, 9.4, 4, 8), (6.4, 10.4, 3.2, -6), (10.6, 9, 4.4, -12))):
        p.box("cassa_%d" % k, (x, 10, z), (x + w, 10 + w, z + 1.6), r("ottone"), "south east west up", {}, turn=("y", a, (x + w / 2, 10, z)))
        p.box("quadrante_%d" % k, (x + 0.1, 10.1, z - 0.1), (x + w - 0.1, 9.9 + w, z), dial, "north", turn=("y", a, (x + w / 2, 10, z)))
    p.box("lente", (3, 10, 5), (5.4, 11.2, 7.4), r("lente"), SIDES + " up")
    p.box("cacciavite", (8, 10, 5.6), (12.4, 10.5, 6.1), r("acciaio", 8, 2), ALL, turn=("y", 20, (10, 10, 5.8)))
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(os.path.join(PACK, "models", "block", "quartiere"), ignore_errors=True)
    draft.OUT = os.path.join(PACK, "models", "block", "quartiere")
    for make in (machine, chart_stand, rocking, cobbler, jars, studio, watches):
        make()
