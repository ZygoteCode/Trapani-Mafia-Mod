#!/usr/bin/env python3
"""
What hangs and stands about a home (phase 21): the cabinet of the meters, the brass plate of who manages the building, the board of the works, the little safe of the keys and the plate with the
code of the homes for tourists, the trolley case of who sleeps there. The offices and the numbers are invented; no brand.

    python tools/gen_casa.py                    draws the textures and writes the drafts (.../block/casa)
    python tools/blockbench_mcp.py porta casa   takes them through the MCP: project, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW, SIDES, board, middle, scribble
from gen_rifatti import disc, shade, smooth

COLORI = {"rosso": "#B93A34", "blu": "#2E5E9A", "nero": "#33363C"}
draft.SIZES.update({"contatori": 64, "targa_amministratore": 64, "cartello_cantiere_casa": 64, "affitto_breve": 64, **{"trolley_viaggio_" + k: 64 for k in COLORI}})


def meters():
    s = Sheet(64, 64, 8101)
    smooth(s, 0, 0, 32, 32, "#9AA39B", 1.1, 0.88, stains=((0, 28, 32, 4, 0.82),))
    for x in range(32):  # the frame of the doors, the slits for the air
        for y in range(32):
            if x in (0, 15, 16, 31) or y in (0, 31):
                s.px(x, y, shade(hexc("#7C857E"), 1.05 - 0.004 * y))
            if y in (24, 26, 28) and (3 <= x <= 12 or 19 <= x <= 28):
                s.px(x, y, hexc("#4B524D"))
    smooth(s, 32, 0, 48, 16, "#8E978F")
    smooth(s, 48, 0, 64, 16, "#C2A468", 1.2, 0.85)  # the brass of the pipes
    for n, (x0, face) in enumerate(((0, "#ECEDE8"), (12, "#E9E4D2"), (24, "#DDE6EA"))):  # three faces: light, gas, water
        for y in range(12):
            for x in range(10):
                edge = x in (0, 9) or y in (0, 11)
                s.px(x0 + x, 36 + y, shade(hexc("#565C60" if edge else face), 1.06 - 0.01 * y))
        for k in range(6):  # the figures behind their glass
            s.px(x0 + 2 + k, 39, hexc("#22262A"))
            s.px(x0 + 2 + k, 40, hexc("#F2F2EC" if k % 2 else "#C23A2C" if k == 4 else "#DADAD2"))
            s.px(x0 + 2 + k, 41, hexc("#22262A"))
        if n == 1:
            for k in range(4):
                s.px(x0 + 3 + k, 44, hexc("#D9A02C"))
        else:
            s.px(x0 + 4, 44, hexc("#C23A2C")), s.px(x0 + 5, 45, hexc("#C23A2C")), s.px(x0 + 3, 45, hexc("#6F767A"))
    smooth(s, 40, 36, 64, 48, "#3C4246")
    s.save("contatori")

    t = "contatori"
    p = Piece("contatori", t)
    iron, inside, brass = R(t, 32, 0, 48, 16), R(t, 40, 36, 64, 48), R(t, 48, 0, 64, 16, True)
    p.box("zoccolo", (1.4, 0, 11.4), (14.6, 1, 16), iron, SIDES)
    p.box("fondo", (1, 1, 15), (15, 14, 16), iron, ALL, {"north": inside})
    p.box("fianco_a", (1, 1, 11), (2, 14, 15), iron, SIDES + " up down")
    p.box("fianco_b", (14, 1, 11), (15, 14, 15), iron, SIDES + " up down")
    p.box("tetto", (0.6, 14, 10.6), (15.4, 14.8, 16), iron, ALL)
    p.box("base", (2, 1, 11.4), (14, 1.8, 15), iron, "north up")
    p.box("anta_sotto", (2, 1.8, 11.2), (14, 5.8, 11.8), iron, "north south up", {"north": R(t, 0, 20, 32, 31)})
    for k, x in enumerate((2.6, 6.4, 10.2)):
        p.box("contatore_%d" % k, (x, 7.2, 12.6), (x + 3.2, 12.2, 14.6), iron, SIDES + " up down", {"north": R(t, 12 * k, 36, 12 * k + 10, 48)})
        p.box("tubo_%d" % k, (x + 1.2, 1.8, 13.2), (x + 2, 7.2, 14), brass, SIDES)
        p.box("tubo_su_%d" % k, (x + 1.2, 12.2, 13.2), (x + 2, 14, 14), brass, SIDES)
    p.write()


def plate():
    def brass(d):
        for y in range(120):
            k = 1.12 - 0.003 * y + (0.1 if y % 37 < 5 else 0)
            c = hexc("#C79A48")
            d.line((0, y, 207, y), fill=tuple(min(255, int(v * k)) for v in c[:3]))
        d.rectangle((0, 0, 207, 119), outline="#8A662A", width=5)
        middle(d, (6, 8, 201, 46), "CONDOMINIO", NARROW, 32, "#3A2A12")
        middle(d, (6, 44, 201, 74), "amministratore", NARROW, 27, "#3A2A12")
        scribble(d, 34, 80, 176, "#4A3718", 10, 5)
        scribble(d, 54, 98, 156, "#4A3718", 10, 11)
    board("targa_amministratore", brass, 8102, 0.03, "#8A662A")
    t = "targa_amministratore"
    p = Piece(t, t, ao=False)
    edge = R(t, 0, 54, 40, 64, False)
    p.box("piastra", (2.4, 5, 15.4), (13.6, 11.4, 15.9), edge, ALL, {"north": R(t, 0, 0, 52, 30)})
    for k, (x, y) in enumerate(((2.9, 5.5), (12.5, 5.5), (2.9, 10.3), (12.5, 10.3))):
        p.box("vite_%d" % k, (x, y, 15.1), (x + 0.6, y + 0.6, 15.4), edge, SIDES + " up")
    p.write()


def works():
    def sheet(d):  # the board the law wants on a site: the title, who, until when; behind it, the tape
        d.rectangle((0, 0, 207, 159), fill="#F4F2EA")
        d.rectangle((0, 0, 207, 40), fill="#E8A41E")
        middle(d, (0, 0, 207, 40), "LAVORI IN CASA", NARROW, 32, "#23262B")
        for k, word in enumerate(("Titolo:", "Impresa:", "Fine:")):
            d.text((10, 50 + k * 30), word, fill="#23262B", font=__import__("gen_paese").font(BOLD, 20))
            scribble(d, 100, 56 + k * 30, 196, "#3D5A86", 12, 3 + k)
        for x in range(-20, 208, 28):
            d.polygon([(x, 159), (x + 14, 159), (x + 28, 142), (x + 14, 142)], fill="#C6362C")
    board("cartello_cantiere_casa", sheet, 8103, 0.03, "#8A8780")
    t = "cartello_cantiere_casa"
    p = Piece(t, t, ao=False)
    edge = R(t, 0, 54, 52, 64, False)
    p.box("tavola", (1.4, 3, 15.2), (14.6, 13.2, 15.8), edge, ALL, {"north": R(t, 0, 0, 52, 40)})
    for k, x in enumerate((2, 13.2)):
        p.box("fascetta_%d" % k, (x, 12.2, 15), (x + 0.7, 13.6, 15.2), edge, SIDES + " up")
    p.write()


def short_let():
    s = Sheet(64, 64, 8104)
    smooth(s, 0, 0, 16, 24, "#3B4046", 1.2, 0.85)
    for k in range(12):  # the keys with their figures
        x, y = 3 + k % 3 * 4, 4 + k // 3 * 4
        for dy in range(3):
            for dx in range(3):
                s.px(x + dx, y + dy, shade(hexc("#D6DADC"), 1.05 - 0.12 * dy))
        s.px(x + 1, y + 1, hexc("#2A2E33"))
    smooth(s, 16, 0, 32, 16, "#2C3035")
    smooth(s, 32, 0, 48, 16, "#A9B0B5", 1.2, 0.8)
    s.save("affitto_breve")
    t = "affitto_breve"
    p = Piece("cassetta_chiavi", t, ao=False)
    dark, steel = R(t, 16, 0, 32, 16), R(t, 32, 0, 48, 16, True)
    p.box("corpo", (5.4, 4, 13.4), (10.6, 11.6, 15.6), dark, ALL, {"north": R(t, 0, 0, 16, 24)})
    p.box("staffa", (6.4, 3.4, 15.4), (9.6, 13.2, 16), steel, ALL)
    p.box("chiusura", (7.2, 11.6, 14), (8.8, 12.2, 15.2), steel, SIDES + " up")
    p.write()

    def code(d):  # the national code of the homes for tourists, shown outside as the law wants
        d.rounded_rectangle((0, 0, 207, 111), 6, fill="#F3F5F6")
        d.rectangle((0, 0, 46, 111), fill="#2F7F78")
        middle(d, (0, 0, 46, 111), "CIN", NARROW, 24, "#F7F5EE")
        middle(d, (48, 4, 207, 46), "Casa vacanze", NARROW, 26, "#23262B")
        middle(d, (48, 42, 207, 78), "IT081-0000", BOLD, 23, "#23262B")
        scribble(d, 62, 86, 192, "#7A848C", 9, 5)
    board("targa_cin", code, 8105, 0.02, "#9AA2A8")
    t = "targa_cin"
    p = Piece(t, t, ao=False)
    edge = R(t, 0, 54, 40, 64, False)
    p.box("piastra", (3.4, 5.6, 15.5), (12.6, 10.6, 15.9), edge, ALL, {"north": R(t, 0, 0, 52, 28)})
    p.write()


def case(colour):
    t = "trolley_viaggio_" + colour
    c = COLORI[colour]
    s = Sheet(64, 64, 8110 + len(colour))
    smooth(s, 0, 0, 24, 32, c, 1.16, 0.84)
    for x in (4, 8, 12, 16, 20):  # the ribs of the shell
        for y in range(2, 30):
            s.px(x, y, shade(hexc(c), 0.72)), s.px(x + 1, y, shade(hexc(c), 1.3 - 0.01 * y))
    smooth(s, 24, 0, 36, 32, c, 1.05, 0.8)
    for y in range(32):  # the zip in the middle of the side
        s.px(29, y, hexc("#26282C")), s.px(30, y, hexc("#8D9296" if y % 2 else "#3A3D42"))
    smooth(s, 36, 0, 52, 16, "#2A2D31")
    smooth(s, 36, 16, 52, 32, "#B4BABE", 1.2, 0.8)
    disc(s, 48, 32, "#26282C", 1.5, 0.8)
    s.save(t)
    p = Piece(t, t)
    shell, side, black, steel, wheel = R(t, 0, 0, 24, 32), R(t, 24, 0, 36, 32), R(t, 36, 0, 52, 16, True), R(t, 36, 16, 52, 32, True), R(t, 48, 32, 64, 48)
    p.box("guscio", (3.4, 1.8, 5.8), (12.6, 14, 10.2), shell, ALL, {"east": side, "west": side, "up": R(t, 24, 0, 36, 12), "down": R(t, 24, 20, 36, 32)})
    for k, (x, z) in enumerate(((4, 6), (11.2, 6), (4, 9.2), (11.2, 9.2))):
        p.box("ruota_%d" % k, (x, 0, z - 0.4), (x + 0.8, 1.6, z + 1.2), black, SIDES + " down", {"east": wheel, "west": wheel})
    for k, x in enumerate((5.4, 10)):
        p.box("asta_%d" % k, (x, 14, 9.2), (x + 0.6, 19.6, 9.8), steel, SIDES)
    p.box("impugnatura", (5, 19.6, 8.9), (11, 20.6, 10.1), black, ALL)
    p.box("maniglia", (6.4, 14, 7), (9.6, 14.7, 8), black, SIDES + " up")
    p.box("etichetta", (10.4, 10.6, 5.6), (12, 13.2, 5.8), steel, "north east west up down")
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "casa")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    draft.SIZES["targa_cin"] = 64
    meters()
    plate()
    works()
    short_let()
    for k in COLORI:
        case(k)
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
