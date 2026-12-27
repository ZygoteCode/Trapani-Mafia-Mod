#!/usr/bin/env python3
"""
The things of the health service (phase 27 [NC3-231, NC3-232]): the cabin of the 118 with its uniforms, its rucksacks and a folded stretcher; the bed of a ward with what is by it, the counter of the triage, the rooms where one is looked
at, the operating table under its cloth, the cradles. Generic: no maker, no badge, nothing one could learn a treatment from; no blood, no needle, no instrument.

    python tools/gen_sanita_pezzi.py                draws the textures and writes the drafts (.../block/sanita)
    python tools/blockbench_mcp.py porta sanita     takes them through the MCP: project, checks, exports
"""
import math
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW, SIDES, middle
from gen_rifatti import shade
from gen_vendere import lettering

N, G, U = "sanita", "sanita_insegne", "sanita_schermi"
K = 3  # the words are drawn three times as fine as the rest
draft.SIZES.update({N: 64, G: (96 * K, 128 * K), U: 64})
# the words on the plates of the doors, with the colour of their band
TARGHE = (("triage", "TRIAGE", "#C8362E"), ("attesa", "SALA D'ATTESA", "#2E6FB4"), ("visita", "AMBULATORIO", "#2E8A6A"), ("osservazione", "OSSERVAZIONE", "#C77A1E"), ("radiologia", "RADIOLOGIA", "#5A4E9A"), ("prelievi", "PRELIEVI", "#B23A6A"),
          ("degenza", "DEGENZA", "#2E6FB4"), ("blocco", "BLOCCO OPERATORIO", "#1E7A5A"), ("nido", "NIDO", "#D88AA6"), ("cup", "CUP - TICKET", "#C77A1E"), ("cappella", "CAPPELLA", "#7A6A52"), ("medici", "MEDICI", "#5A6470"))


def textures():
    rng = random.Random(2700)
    s = Sheet(64, 64, 9300)
    s.flat(0, 0, 16, 16, "#EEF1F0", 0.012), s.rim(0, 0, 16, 16, "#EEF1F0", 1.03, 0.88)
    for y in range(16):
        for x in range(16):
            s.px(16 + x, y, shade(hexc("#B9C0C5"), 0.94 + 0.1 * ((x * 5 + y // 5) % 3) / 2 + rng.uniform(-0.02, 0.02)))  # brushed steel
            s.px(32 + x, y, shade(hexc("#C2D3DC"), 1 + rng.uniform(-0.015, 0.015) - (0.1 if x in (0, 15) or y in (0, 15) else 0)))
            s.px(48 + x, y, shade(hexc("#3B4148"), 1 + rng.uniform(-0.04, 0.04) + (0.2 if y == 0 else 0)))
            fold = 0.05 * math.sin((x + y * 0.4) * 1.3)
            s.px(x, 16 + y, shade(hexc("#F4F6F6"), 0.97 + fold + rng.uniform(-0.01, 0.01)))
            weave = 0.93 if (x + y) % 2 else 1.03
            s.px(16 + x, 16 + y, shade(hexc("#5E8FB4"), weave - (0.14 if y % 8 == 7 else 0)))
            s.px(32 + x, 16 + y, shade(hexc("#3E8F7C"), weave + 0.05 * math.sin(x * 0.8 + y * 0.5)))
            s.px(48 + x, 16 + y, shade(hexc("#E2662A"), 1 + rng.uniform(-0.03, 0.03) - (0.16 if y % 8 == 7 or x in (0, 15) else 0)))
            # clear plastic, and glass one sees through
            s.px(48 + x, 32 + y, (206, 228, 236, 96) if (x + y) % 9 > 1 else (240, 250, 252, 150))
            s.px(x, 48 + y, shade(hexc("#D9C3A0"), 0.95 + 0.06 * math.sin(y * 1.7 + 0.5 * math.sin(x * 0.4)) + rng.uniform(-0.02, 0.02)))
            s.px(32 + x, 48 + y, shade(hexc("#27324A"), weave))
    # cloth of the uniforms: orange with its bands that shine
    for y in range(16):
        for x in range(16):
            band = y in (5, 6) or y in (12, 13)
            s.px(x, 32 + y, shade(hexc("#D8E23E" if band and x % 5 else "#C6CDC8" if band else "#E4621F"), 0.95 + rng.random() * 0.1))
            pocket = 3 <= x <= 12 and 4 <= y <= 11
            s.px(16 + x, 32 + y, shade(hexc("#C8362E"), (0.78 if pocket and (x in (3, 12) or y in (4, 11)) else 1.02) * (0.95 + rng.random() * 0.1)) if not (x in (7, 8) and 6 <= y <= 9 or y in (7, 8) and 5 <= x <= 10) else hexc("#F2F4F2"))
            s.px(32 + x, 32 + y, shade(hexc("#2E6FB4"), (0.78 if pocket and (x in (3, 12) or y in (4, 11)) else 1.02) * (0.95 + rng.random() * 0.1)) if not (x in (7, 8) and 6 <= y <= 9 or y in (7, 8) and 5 <= x <= 10) else hexc("#F2F4F2"))
    for k, c in enumerate(("#C8362E", "#E8C23A", "#3E9A56", "#8EC3DE")):  # what is small: a button, a cap, a lamp
        s.flat(16 + 8 * (k % 2), 48 + 8 * (k // 2), 24 + 8 * (k % 2), 56 + 8 * (k // 2), c, 0.03)
    s.flat(48, 48, 56, 56, "#F0C9A8", 0.02)  # a face the size of a fist, asleep in its cradle
    for x, y in ((50, 51), (53, 51)):
        s.px(x, y, hexc("#8A5A44")), s.px(x + 1 if x < 52 else x - 1, y, hexc("#B98468"))
    s.px(51, 53, hexc("#C97A6A")), s.px(52, 53, hexc("#C97A6A"))
    s.flat(56, 48, 64, 56, "#F2D6E0", 0.02), s.flat(48, 56, 56, 64, "#D6E6F2", 0.02), s.flat(56, 56, 64, 64, "#FBF6D8", 0.01)
    s.save(N)

    s = Sheet(96 * K, 128 * K, 9310)

    def sign(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F6F7F4")
        d.rectangle((0, h * 0.8, w, h), fill="#E4621F")
        d.rectangle((0, h * 0.74, w, h * 0.8), fill="#D0E43E")
        middle(d, (0, 0, w * 0.34, h * 0.76), "118", BOLD, 210, "#E4621F")
        middle(d, (w * 0.34, h * 0.02, w, h * 0.42), "POSTAZIONE", BOLD, 96, "#23365C")
        middle(d, (w * 0.34, h * 0.36, w, h * 0.74), "EMERGENZA SANITARIA", NARROW, 74, "#23365C")
    lettering(s, K * (0), K * (0), K * 48, K * 14, sign)

    def call(d, w, h):  # the board of the calls: five rows, a colour and a number each
        d.rectangle((0, 0, w, h), fill="#141A22")
        middle(d, (0, 0, w, h * 0.22), "CHIAMATE", BOLD, 78, "#E8EEF2")
        for k, c in enumerate(("#E0453A", "#F08A2C", "#4FA8E0", "#57B86A", "#F2F2F0")):
            y = h * (0.26 + 0.145 * k)
            d.rectangle((w * 0.06, y, w * 0.16, y + h * 0.1), fill=c)
            d.rectangle((w * 0.22, y + h * 0.02, w * (0.5 + 0.06 * (k % 3)), y + h * 0.08), fill="#C9D6DE")
            d.rectangle((w * 0.72, y + h * 0.02, w * 0.92, y + h * 0.08), fill="#7FE0A0")
    lettering(s, K * (48), K * (0), K * 32, K * 20, call)
    s.flat(80 * K, 0, 96 * K, 24 * K, "#F6F7F4", 0.01)
    for k, (_, words, colour) in enumerate(TARGHE):
        def plate(d, w, h, words=words, colour=colour):
            d.rectangle((0, 0, w, h), fill="#F4F6F4")
            d.rectangle((0, 0, w * 0.06, h), fill=colour)
            d.rectangle((0, h * 0.86, w, h), fill=colour)
            middle(d, (w * 0.06, 0, w, h * 0.86), words, BOLD if len(words) < 14 else NARROW, 105 if len(words) < 9 else 84 if len(words) < 14 else 72, "#22303E")
        lettering(s, K * (32 * (k % 3)), K * (24 + 10 * (k // 3)), K * 32, K * 9, plate)

    def ways(d, w, h):  # the board of the hall: what is on which floor
        d.rectangle((0, 0, w, h), fill="#24507E")
        middle(d, (0, 0, w, h * 0.16), "REPARTI", BOLD, 102, "#FFFFFF")
        for k, (floor, what) in enumerate((("3", "Ostetricia - Pediatria"), ("2", "Cardiologia - Ortopedia"), ("1", "Medicina - Chirurgia"), ("T", "Radiologia - CUP - Bar"))):
            y = h * (0.2 + 0.19 * k)
            d.rectangle((w * 0.05, y, w * 0.17, y + h * 0.15), fill="#F2C53A")
            middle(d, (w * 0.05, y, w * 0.17, y + h * 0.15), floor, BOLD, 90, "#22303E")
            d.text((w * 0.22, y + h * 0.075), what, fill="#FFFFFF", font=__import__("gen_paese").font(NARROW, 72), anchor="lm")
    lettering(s, K * (0), K * (66), K * 48, K * 30, ways)

    def rights(d, w, h):  # sheets on a wall: nobody reads them, everybody has seen them
        d.rectangle((0, 0, w, h), fill="#FBFAF4")
        d.rectangle((0, 0, w, h * 0.2), fill="#2E8A6A")
        middle(d, (0, 0, w, h * 0.2), "LAVA LE MANI", BOLD, 51, "#FFFFFF")
        for k in range(4):
            x, y = w * (0.28 + 0.44 * (k % 2)), h * (0.38 + 0.32 * (k // 2))
            d.ellipse((x - 50, y - 50, x + 50, y + 50), fill="#CFE3EE", outline="#2E6FB4", width=9)
            d.line((x - 24, y + 18, x, y - 24, x + 24, y + 18), fill="#2E6FB4", width=12)
    lettering(s, K * (48), K * (66), K * 16, K * 22, rights)
    s.save(G)

    s = Sheet(64, 64, 9320)
    for y in range(24):  # the line of the monitors, on a dark screen
        for x in range(32):
            s.px(x, y, shade(hexc("#0E1A18"), 1.3 if y in (0, 23) or x in (0, 31) else 1.0 + (0.5 if y % 6 == 5 and x % 2 else 0)))
    beat = [12] * 32
    for at in (6, 20):
        for dx, dy in ((0, -1), (1, -2), (2, 0), (3, 3), (4, -8), (5, 5), (6, 0), (8, -2), (9, -1)):
            if at + dx < 32:
                beat[at + dx] = 12 + dy
    for x in range(1, 31):
        a, b = sorted((beat[x - 1], beat[x]))
        for y in range(a, b + 1):
            s.px(x, y, hexc("#6CF08C"))
    for x in range(2, 14):
        s.px(x, 20, hexc("#6CC8F0") if x % 4 else hexc("#0E1A18"))
    for y in range(24):  # the fan of an echo: a grey smudge in the dark, no more
        for x in range(24):
            dx, dy = x - 11.5, y + 2
            far, turn = math.hypot(dx, dy), math.degrees(math.atan2(dx, dy))
            inside = abs(turn) < 36 and 6 < far < 24
            smudge = 0.5 + 0.5 * math.sin(far * 0.9 + turn * 0.06) * math.cos(turn * 0.13)
            s.px(32 + x, y, shade(hexc("#7C878C"), 0.35 + smudge * 0.8 + rng.uniform(-0.12, 0.12)) if inside else hexc("#0B0D10"))

    def plate(d, w, h):  # a plate against the light: a wrist, seen by anybody who has fallen from a scooter
        d.rectangle((0, 0, w, h), fill="#12181E")
        for k in range(5):
            x = w * (0.2 + 0.15 * k)
            for j in range(3):
                y = h * (0.06 + 0.12 * j + 0.03 * abs(k - 2))
                d.rounded_rectangle((x - 6, y, x + 6, y + h * 0.1), 5, fill="#C6D2D8")
        for k in range(8):
            x, y = w * (0.28 + 0.15 * (k % 4)), h * (0.5 + 0.07 * (k // 4))
            d.ellipse((x - 9, y - 8, x + 9, y + 8), fill="#AEBCC4")
        d.rounded_rectangle((w * 0.3, h * 0.64, w * 0.46, h * 0.98), 8, fill="#C6D2D8"), d.rounded_rectangle((w * 0.54, h * 0.64, w * 0.68, h * 0.98), 8, fill="#B9C6CD")
    lettering(s, 0, 24, 16, 24, plate)
    s.flat(16, 24, 32, 48, "#EAF4F6", 0.01)  # the light behind it
    for y in range(24):  # a cupboard with white boxes behind the glass, no name on any
        for x in range(32):
            shelf, box = y % 8 == 7, (x // 4 * 7 + y // 8 * 3) % 5
            tone = ("#F2F4F2", "#DDE8EE", "#F4EFE2", "#E6EEE6", "#EFE4EA")[box]
            s.px(32 + x, 24 + y, hexc("#9AA4AA") if shelf else shade(hexc(tone), 0.72 if x % 4 == 3 or y % 8 == 0 else 0.84 if y % 8 == 3 else 1.0))
    s.flat(0, 48, 64, 64, "#D8DEE2", 0.02)
    for x in range(64):  # drawers with their handles
        for y in range(48, 64):
            if x % 16 == 0 or y in (48, 56):
                s.px(x, y, hexc("#9CA6AC"))
            elif x % 16 in (6, 7, 8, 9) and (y - 48) % 8 == 3:
                s.px(x, y, hexc("#5A646C"))
    s.save(U)


WHITE, STEEL, PALE, DARK = R(N, 0, 0, 16, 16), R(N, 16, 0, 32, 16), R(N, 32, 0, 48, 16), R(N, 48, 0, 64, 16)
SHEET, BLUE, GREEN, ORANGE = R(N, 0, 16, 16, 32), R(N, 16, 16, 32, 32), R(N, 32, 16, 48, 32), R(N, 48, 16, 64, 32)
JACKET, REDBAG, BLUEBAG, CLEAR = R(N, 0, 32, 16, 48), R(N, 16, 32, 32, 48), R(N, 32, 32, 48, 48), R(N, 48, 32, 64, 48)
WOOD, NAVY = R(N, 0, 48, 16, 64), R(N, 32, 48, 48, 64)
RED, YELLOW, LEAF, SKY = R(N, 16, 48, 24, 56), R(N, 24, 48, 32, 56), R(N, 16, 56, 24, 64), R(N, 24, 56, 32, 64)
FACE, PINK, BABY, GLOW = R(N, 48, 48, 56, 56), R(N, 56, 48, 64, 56), R(N, 48, 56, 56, 64), R(N, 56, 56, 64, 64)
plate = lambda x0, y0, x1, y1: R(G, x0 * K, y0 * K, x1 * K, y1 * K)  # noqa: E731
SIGN, CALLS, WAYS, WASH = plate(0, 0, 48, 14), plate(48, 0, 80, 20), plate(0, 66, 48, 96), plate(48, 66, 64, 88)
BEAT, ECHO, PLATE, BOXES, DRAWERS = R(U, 0, 0, 32, 24), R(U, 32, 0, 56, 24), R(U, 0, 24, 16, 48), R(U, 32, 24, 64, 48), R(U, 0, 48, 64, 64)


def wheels(p, xs, zs, r=0.9):
    for a, x in enumerate(xs):
        for b, z in enumerate(zs):
            p.box("ruota_%d%d" % (a, b), (x - 0.5, 0, z - r), (x + 0.5, 2 * r, z + r), DARK, ALL)


def cabin():
    """The cabin of the 118."""
    p = Piece("insegna_118", G, N, ao=False)
    p.box("cassonetto", (0.4, 1.4, 14.4), (47.6, 15, 15.9), PALE, "south east west up down north", {"north": SIGN})
    p.write()
    p = Piece("divise_118", N)
    p.box("tavola", (0.4, 24, 14.6), (31.6, 27, 15.6), WOOD, ALL), p.box("mensola", (0.4, 27, 9.6), (31.6, 28, 15.6), WOOD, ALL), p.box("panca", (0.4, 0.2, 11.4), (31.6, 1.0, 15.6), WOOD, ALL)
    for k in range(4):
        x = 0.9 + 7.8 * k
        p.box("piolo_%d" % k, (x + 2.9, 24.6, 12.4), (x + 3.7, 25.4, 14.6), STEEL, ALL)
        p.box("giacca_%d" % k, (x, 12.6, 11.6), (x + 6.6, 24.6, 14.5), JACKET, ALL)
        for m, dx in enumerate((-0.5, 5.6)):
            p.box("manica_%d%d" % (k, m), (x + dx, 13.4, 12), (x + dx + 1.6, 23.8, 14.2), JACKET, SIDES + " down")
        p.box("cerniera_%d" % k, (x + 3, 13, 11.5), (x + 3.6, 24, 11.6), DARK, "north")
        p.box("calzoni_%d" % k, (x + 0.8, 3.0, 12), (x + 5.8, 12.9, 14.4), NAVY, ALL)
        for m, dx in enumerate((0.6, 3.6)):
            p.box("scarpa_%d%d" % (k, m), (x + dx, 1.0, 10.6), (x + dx + 2.4, 3.2, 15), DARK, ALL)
        if k % 2 == 0:
            p.box("casco_%d" % k, (x + 0.6, 28, 10.4), (x + 6, 32, 15), WHITE, SIDES + " up"), p.box("fascia_%d" % k, (x + 0.5, 28.6, 10.3), (x + 6.1, 29.6, 15.1), ORANGE, SIDES)
    p.write()
    p = Piece("zaini_soccorso", N, U)
    for k, x in enumerate((0.2, 30.6)):
        p.box("montante_%d" % k, (x, 0, 5.4), (x + 1.2, 31, 15.8), STEEL, ALL)
    for k, y in enumerate((1.6, 15.6, 30)):
        p.box("ripiano_%d" % k, (1, y, 5.4), (31, y + 0.9, 15.8), STEEL, ALL)
    for k, (x, y, tone) in enumerate(((2, 2.5, REDBAG), (17, 2.5, BLUEBAG), (2, 16.5, BLUEBAG), (17, 16.5, REDBAG))):
        p.box("zaino_%d" % k, (x, y, 6.6), (x + 12, y + 10.4, 14.6), tone, ALL), p.box("tasca_%d" % k, (x + 1.6, y + 0.6, 5.6), (x + 10.4, y + 6, 6.6), tone, "east west up down north", {"north": tone})
        p.box("maniglia_%d" % k, (x + 4.4, y + 10.4, 9.8), (x + 7.6, y + 11.6, 10.8), DARK, ALL)
    p.box("scatola", (3, 30.9, 7), (14, 31.9, 14), DRAWERS, ALL)
    p.write()
    p = Piece("barella_chiusa", N)
    lean = {"turn": ("x", 7, (8, 0, 13))}
    p.box("telo", (2.6, 2.4, 11.6), (13.4, 30.6, 13.4), ORANGE, ALL, **lean)
    for k, x in enumerate((1.4, 13.4)):
        p.box("sponda_%d" % k, (x, 1.4, 11.8), (x + 1.2, 31.4, 13.2), STEEL, ALL, **lean)
    for k, y in enumerate((8, 21)):
        p.box("cinghia_%d" % k, (2.4, y, 11.3), (13.6, y + 1.4, 11.7), DARK, "north up down", **lean), p.box("fibbia_%d" % k, (7, y - 0.2, 11.1), (9, y + 1.6, 11.4), RED, "north up down east west", **lean)
    for k, x in enumerate((2.4, 12.2)):
        p.box("rotella_%d" % k, (x, 0, 10.4), (x + 1.4, 2.4, 12.8), DARK, ALL)
    p.write()


def ward():
    """What stands by a bed."""
    p = Piece("letto_ospedale", N, ao=False)  # the head by the wall, the feet towards who comes in
    wheels(p, (2.4, 13.6), (-13, 13), 1.1)
    for a, x in enumerate((2, 13)):
        for b, z in enumerate((-13.6, 12.4)):
            p.box("gamba_%d%d" % (a, b), (x, 1.8, z), (x + 1, 7, z + 1.2), STEEL, ALL)
    p.box("telaio", (1.2, 6.6, -14.4), (14.8, 8.2, 14.4), STEEL, ALL)
    p.box("materasso", (1.4, 8.2, -14), (14.6, 11.6, 4), SHEET, ALL), p.box("coperta", (1.1, 8.6, -14.3), (14.9, 12.0, 0.4), BLUE, ALL), p.box("risvolto", (1.05, 11.4, -1.6), (14.95, 12.2, 1.4), SHEET, SIDES + " up")
    up = {"turn": ("x", -22.5, (8, 9, 4))}
    p.box("schienale", (1.4, 8.2, 3.6), (14.6, 11.6, 14.2), SHEET, ALL, **up), p.box("cuscino", (3, 11.6, 6.6), (13, 13.4, 13.4), WHITE, ALL, **up)
    p.box("testiera", (1, 5, 14.6), (15, 19, 15.8), PALE, ALL), p.box("testiera_bordo", (0.6, 18.6, 14.4), (15.4, 20, 16), WHITE, ALL)
    p.box("pediera", (1, 5, -15.8), (15, 14.4, -14.6), PALE, ALL), p.box("pediera_bordo", (0.6, 14, -16), (15.4, 15.2, -14.4), WHITE, ALL), p.box("cartella", (5.6, 8, -16), (10.4, 13.6, -15.8), WHITE, "north up down east west")
    for k, x in enumerate((0.3, 14.9)):
        p.box("spondina_%d" % k, (x, 14, -6), (x + 0.8, 15, 7), STEEL, ALL)
        for m, z in enumerate((-6, 0, 6)):
            p.box("piolo_%d%d" % (k, m), (x, 7.4, z), (x + 0.8, 14, z + 0.9), STEEL, ALL)
    p.write()
    p = Piece("comodino_ospedale", N, U)
    wheels(p, (3, 13), (4, 14), 0.7)
    p.box("corpo", (2, 1.2, 3), (14, 13, 15.4), WHITE, "south east west up down north", {"north": R(U, 0, 48, 16, 64)}), p.box("piano", (1.4, 13, 2.4), (14.6, 14, 15.8), PALE, ALL)
    p.box("bottiglia", (10, 14, 10), (12.2, 19, 12.2), CLEAR, ALL), p.box("tappo", (10.5, 19, 10.5), (11.7, 19.9, 11.7), SKY, ALL), p.box("bicchiere", (6.8, 14, 11), (8.6, 16.4, 12.8), CLEAR, ALL)
    p.box("libro", (2.6, 14, 4), (6.8, 15, 9.6), BLUEBAG, ALL, turn=("y", 12, (5, 14, 7)))
    p.write()
    p = Piece("asta_flebo", N)
    for k, a in enumerate((0, 60, 120)):
        p.box("piede_%d" % k, (2.6, 0.6 + k * 0.02, 7.4), (13.4, 1.6 + k * 0.02, 8.6), STEEL, ALL, turn=("y", a, (8, 1, 8)))
    p.box("palo", (7.5, 1.4, 7.5), (8.5, 30, 8.5), STEEL, ALL), p.box("gancio", (4.6, 29.4, 7.6), (11.4, 30.2, 8.4), STEEL, ALL)
    p.box("sacca", (4, 21, 7.2), (7, 29.4, 8.8), CLEAR, ALL), p.box("etichetta", (4.3, 24, 7.1), (6.7, 27, 7.2), WHITE, "north"), p.box("tubicino", (5.3, 12, 7.8), (5.7, 21, 8.2), CLEAR, SIDES)
    p.box("morsetto", (6.8, 15, 6.8), (9.2, 18, 9.2), PALE, ALL), p.box("raccordo", (5.3, 12, 7.8), (7.6, 12.5, 8.2), CLEAR, ALL)
    p.write()
    p = Piece("paravento", N, ao=False)
    for k, (x, a) in enumerate(((0.4, 14), (11, -14), (21.4, 14))):
        turn = {"turn": ("y", a, (x + 5, 0, 8))}
        for m, dx in enumerate((0, 9.4)):
            p.box("montante_%d%d" % (k, m), (x + dx, 0, 7.4), (x + dx + 0.9, 29, 8.6), STEEL, ALL, **turn)
        p.box("telo_%d" % k, (x + 0.9, 4, 7.7), (x + 9.4, 27.6, 8.3), SHEET, SIDES + " up down", **turn), p.box("traversa_%d" % k, (x, 28.4, 7.5), (x + 10.3, 29.4, 8.5), STEEL, ALL, **turn)
    p.write()
    p = Piece("tenda_corsia", N, ao=False)  # the curtain between two beds, on its rail
    p.box("binario", (7.3, 30.8, 0), (8.7, 32, 16), STEEL, ALL)
    for k in range(6):
        p.box("piega_%d" % k, (7.1 + 0.8 * (k % 2), 3, 0.3 + 2.6 * k), (8.1 + 0.8 * (k % 2), 30.9, 3.0 + 2.6 * k), GREEN, ALL)
    p.write()
    p = Piece("sedia_rotelle", N)
    for k, x in enumerate((1.6, 13.2)):
        for n in range(4):
            p.box("ruota_%d%d" % (k, n), (x + n * 0.01, 5.4 - 5.2, 9.4 - 2.15), (x + 1.2 + n * 0.01, 5.4 + 5.2, 9.4 + 2.15), DARK, ALL, turn=("x", 45 * n, (x, 5.4, 9.4)))
        p.box("mozzo_%d" % k, (x - 0.2, 4.4, 8.4), (x + 1.4, 6.4, 10.4), STEEL, ALL), p.box("ruotino_%d" % k, (x + 0.2, 0, 1.4), (x + 1.2, 2.2, 3.6), DARK, ALL), p.box("forcella_%d" % k, (x + 0.2, 2, 2), (x + 1.2, 8, 3), STEEL, ALL)
        p.box("bracciolo_%d" % k, (x, 12.6, 4), (x + 1.2, 13.8, 12.6), DARK, ALL), p.box("tubo_%d" % k, (x + 0.2, 7.4, 4), (x + 1.0, 12.6, 5), STEEL, ALL), p.box("manico_%d" % k, (x + 0.2, 7.4, 12), (x + 1.0, 21, 13), STEEL, ALL), p.box("impugnatura_%d" % k, (x + 0.1, 19.6, 12.6), (x + 1.1, 20.8, 15.6), DARK, ALL)
        p.box("pedana_%d" % k, (3.4 + 5 * k, 1.4, 0.4), (7.6 + 5 * k, 2.2, 3.4), DARK, ALL)
    p.box("seduta", (2.4, 7.4, 2.6), (13.6, 8.8, 13), BLUE, ALL), p.box("schienale", (2.4, 8.8, 12), (13.6, 19, 13), BLUE, ALL), p.box("traversa", (2.4, 2.2, 2.2), (13.6, 3.0, 3.0), STEEL, ALL)
    p.write()
    p = Piece("carrello_corsia", N, U)
    wheels(p, (3, 13), (3, 13), 1.0)
    for a, x in enumerate((1.6, 13.4)):
        for b, z in enumerate((2, 13)):
            p.box("tubo_%d%d" % (a, b), (x, 1.6, z), (x + 1, 15, z + 1), STEEL, ALL)
    p.box("piano_basso", (1.6, 3.6, 2), (14.4, 4.6, 14), STEEL, ALL), p.box("piano_alto", (1.2, 13, 1.6), (14.8, 14.2, 14.4), STEEL, ALL)
    p.box("biancheria", (3, 4.6, 3.4), (13, 9.4, 12.6), SHEET, ALL), p.box("coperte", (3.4, 9.4, 3.8), (12.6, 11.4, 12.2), BLUE, ALL), p.box("cassetta", (2.4, 14.2, 3), (9, 18, 9), WHITE, "south east west up down north", {"north": R(U, 0, 48, 16, 64)})
    p.box("flacone", (10.8, 14.2, 4), (12.8, 18.6, 6), SKY, ALL), p.box("rotolo", (10.2, 14.2, 8.6), (13.4, 17.4, 11.8), WHITE, ALL)
    p.write()
    p = Piece("carrello_pranzo", N)
    wheels(p, (3, 13), (3, 13), 1.0)
    p.box("base", (1, 1.8, 1.4), (15, 3, 14.6), STEEL, ALL)
    for k, x in enumerate((1, 14)):
        p.box("fianco_%d" % k, (x, 3, 1.4), (x + 1, 28, 14.6), STEEL, ALL)
    p.box("fondo", (2, 3, 13.8), (14, 28, 14.6), STEEL, ALL), p.box("cielo", (1, 28, 1.4), (15, 29, 14.6), STEEL, ALL)
    for k in range(5):
        y = 4.6 + 4.7 * k
        p.box("vassoio_%d" % k, (2, y, 2), (14, y + 0.6, 13.8), SKY if k % 2 else YELLOW, ALL), p.box("piatto_%d" % k, (3, y + 0.6, 3), (7.6, y + 1.8, 7.6), WHITE, ALL), p.box("ciotola_%d" % k, (9, y + 0.6, 3.4), (12.4, y + 2.2, 6.8), WHITE, ALL), p.box("frutta_%d" % k, (9.6, y + 0.6, 9), (12, y + 2.8, 11.4), RED if k % 2 else LEAF, ALL)
    p.write()


def reception():
    """The emergency department: who is heard first."""
    p = Piece("banco_triage", N, G, U)
    p.box("corpo", (0.4, 0, 6), (31.6, 14.4, 15.4), WHITE, ALL), p.box("fascia", (0.4, 9.4, 5.8), (31.6, 11.6, 6), RED, "north up down"), p.box("zoccolo", (1, 0, 5.6), (31, 1.6, 6), DARK, "north up east west")
    p.box("piano", (0, 14.4, 4.6), (32, 15.6, 16), PALE, ALL)
    for k, x in enumerate((0.4, 30.8)):
        p.box("montante_%d" % k, (x, 15.6, 6.4), (x + 0.8, 29.6, 7.6), STEEL, ALL)
    p.box("vetro", (1.2, 18.4, 6.8), (30.8, 29.4, 7.2), CLEAR, "north south"), p.box("vetro_bordo", (0.4, 29.4, 6.4), (31.6, 30.2, 7.6), STEEL, ALL)
    p.box("schermo", (19, 16.6, 10.6), (28, 23.4, 11.4), DARK, "north east west up down south", {"south": R(U, 0, 0, 32, 24)}), p.box("piede_schermo", (22.6, 15.6, 10.8), (24.4, 17, 12.4), DARK, ALL), p.box("tastiera", (19.4, 15.6, 12.6), (27.4, 16.2, 15.2), DARK, ALL)
    p.box("cartelle", (4, 15.6, 9.6), (11, 17.6, 14.6), REDBAG, ALL), p.box("cartelle_b", (4.6, 17.6, 9.4), (11.4, 18.8, 14.2), BLUEBAG, ALL), p.box("numero", (13, 15.6, 5), (17, 18.6, 7), RED, ALL)
    p.write()
    p = Piece("tabellone_attesa", G, N, ao=False)
    p.box("schermo", (0.6, 0.6, 14.2), (31.4, 15.4, 15.2), DARK, "south east west up down north", {"north": CALLS}), p.box("staffa", (12, 5, 15.2), (20, 11, 16), DARK, ALL)
    p.write()
    for k, (name, _, _) in enumerate(TARGHE):
        p = Piece("targa_" + name, G, N, ao=False)
        x, y = 32 * (k % 3), 24 + 10 * (k // 3)
        p.box("targa", (1, 3.2, 15.2), (31, 11.8, 15.9), PALE, "south east west up down north", {"north": plate(x, y, x + 32, y + 9)})
        p.write()
    p = Piece("tabella_reparti", G, N, ao=False)
    p.box("tabella", (0.4, 0.6, 14.9), (47.6, 30, 15.9), PALE, "south east west up down north", {"north": WAYS})
    p.write()
    p = Piece("dispenser_gel", N, G, ao=False)
    p.box("corpo", (5, 4, 12.6), (11, 13, 15.9), WHITE, ALL), p.box("vetro", (6, 5.4, 12.3), (10, 9, 12.6), SKY, "north up down east west"), p.box("leva", (5.4, 2.4, 11.6), (10.6, 4, 14), PALE, ALL)
    p.box("foglio", (1.6, 13.6, 15.7), (14.4, 30.6, 15.9), WASH, "north", {"north": WASH}), p.box("nastro", (6.6, 13.0, 15.7), (9.4, 13.8, 15.9), SKY, "north up down east west")
    p.write()
    p = Piece("cartelle_cliniche", N, ao=False)
    for k in range(4):
        y = 1 + 3.6 * k
        p.box("tasca_%d" % k, (1.4, y, 12.4), (14.6, y + 2.6, 15.9), PALE, ALL), p.box("cartella_%d" % k, (2.4, y + 2.2, 13.2), (12.6 - k * 0.8, y + 4.6, 14.4), (REDBAG, BLUEBAG, YELLOW, LEAF)[k], ALL)
    p.write()


def looking():
    """The rooms where one is looked at: each as who has been there remembers it."""
    p = Piece("tavolo_radiologico", N, U)
    p.box("base", (9, 0, 5), (23, 7, 12), WHITE, ALL), p.box("colonna_tavolo", (12, 7, 6.4), (20, 10.4, 10.6), STEEL, ALL), p.box("piano", (0.4, 10.4, 2.6), (31.6, 12.2, 13.4), PALE, ALL), p.box("materassino", (1.4, 12.2, 3.2), (30.6, 13.2, 12.8), BLUE, ALL), p.box("cuscino", (26, 13.2, 4.6), (30.4, 14.6, 11.4), SHEET, ALL)
    p.box("binario", (0.4, 29.4, 13.8), (31.6, 31.4, 15.9), STEEL, ALL), p.box("colonna", (14, 13.4, 13.4), (18, 31.4, 15.9), WHITE, ALL), p.box("braccio", (14.6, 25, 7), (17.4, 27.6, 14), WHITE, ALL)
    p.box("testa", (12.6, 21.6, 4.6), (19.4, 27.6, 10.4), WHITE, ALL), p.box("finestra", (13.6, 20.6, 5.4), (18.4, 21.6, 9.6), DARK, ALL), p.box("maniglia", (12, 23.6, 4), (20, 24.8, 4.6), DARK, ALL), p.box("luce", (15.2, 20.4, 6.8), (16.8, 20.7, 8.2), GLOW, ALL)
    p.write()
    p = Piece("negatoscopio", N, U, ao=False)
    p.box("cassa", (0.6, 1, 13.8), (31.4, 15.4, 15.9), WHITE, "south east west up down north"), p.box("luce_a", (1.6, 2, 13.6), (15.4, 14.4, 13.8), R(U, 16, 24, 32, 48), "north"), p.box("luce_b", (16.6, 2, 13.6), (30.4, 14.4, 13.8), R(U, 16, 24, 32, 48), "north")
    p.box("lastra", (3.4, 2.4, 13.4), (13, 14.2, 13.6), PLATE, "north", {"north": PLATE})
    p.write()
    p = Piece("tac_anello", N, U, ao=False)  # the ring one goes through, three blocks across
    for k in range(8):
        a = 45 * k
        p.box("settore_%d" % k, (24 - 9.0, 23.5 + 11.6, 3.4 + 0.01 * (k % 2)), (24 + 9.0, 23.5 + 21.6, 14.6 - 0.01 * (k % 2)), WHITE, ALL, turn=("z", a, (24, 23.5, 9)))
        p.box("bordo_%d" % k, (24 - 5.4, 23.5 + 11.2, 3 + 0.01 * (k % 2)), (24 + 5.4, 23.5 + 12.6, 15 - 0.01 * (k % 2)), SKY, ALL, turn=("z", a, (24, 23.5, 9)))
    p.box("piede", (6, 0, 3), (42, 4, 15), PALE, ALL), p.box("pannello", (34.6, 24, 2.7), (39.4, 32, 3.4), DARK, "east west up down north", {"north": R(U, 0, 0, 32, 24)}), p.box("luce", (22, 42, 2.8), (26, 43.4, 3.4), GLOW, ALL)
    p.write()
    p = Piece("tac_lettino", N, ao=False)  # the bed that slides in: it goes towards the ring, behind it
    p.box("base", (3, 0, -13), (13, 8, 13), PALE, ALL), p.box("slitta", (2, 8, -15.6), (14, 9.6, 16), STEEL, ALL), p.box("materassino", (2.6, 9.6, -15), (13.4, 10.8, 16), BLUE, ALL), p.box("cuscino", (4.6, 10.8, 9.4), (11.4, 12.4, 15), SHEET, ALL), p.box("telo", (2.4, 10.8, -14.4), (13.6, 11.3, -2), SHEET, ALL)
    p.write()
    p = Piece("acceleratore", N, U, ao=False)  # the great machine of the radiotherapy: a drum on the wall, an arm that comes forward, the head over the couch (the couch is that of the scanner)
    p.box("zoccolo", (4, 0, 7.4), (44, 3, 15.9), PALE, ALL), p.box("parete", (2.4, 3, 10.4), (45.6, 47, 15.9), WHITE, ALL), p.box("fascia", (2.38, 25, 10.2), (45.62, 27, 15.92), SKY, "north east west up down")
    for k in range(4):
        p.box("tamburo_%d" % k, (24 - 17.4, 26 - 7.2, 5.4 + 0.02 * k), (24 + 17.4, 26 + 7.2, 10.6), WHITE, ALL, turn=("z", 45 * k, (24, 26, 8)))
        p.box("anello_%d" % k, (24 - 18.2, 26 - 7.5, 8 + 0.02 * k), (24 + 18.2, 26 + 7.5, 9.4), SKY, ALL, turn=("z", 45 * k, (24, 26, 8)))
    p.box("braccio", (18.6, 26, -3), (29.4, 47.4, 5.6), WHITE, ALL), p.box("testa", (15.6, 38, -15.6), (32.4, 47.6, -2.8), WHITE, ALL), p.box("bordo_testa", (15.4, 40.4, -15.8), (32.6, 41.6, -2.6), SKY, ALL)
    p.box("collo", (18.6, 34.8, -13.4), (29.4, 38, -5), PALE, ALL), p.box("finestra", (21, 34.5, -11.4), (27, 34.8, -7), GLOW, "down north south east west")
    p.box("contrappeso", (17, 3, -1), (31, 14, 5.6), PALE, ALL), p.box("bordo_basso", (16.8, 7.6, -1.2), (31.2, 8.8, 5.4), SKY, ALL)
    p.box("schermo", (36.4, 34, 9.9), (43.6, 39.4, 10.4), DARK, "east west up down north", {"north": R(U, 0, 0, 32, 24)}), p.box("spia", (5, 42, 10), (6.6, 43.6, 10.4), LEAF, "east west up down north")
    p.write()
    p = Piece("ecografo", N, U)
    wheels(p, (3, 13), (4, 13), 1.0)
    p.box("base", (2, 1.8, 3), (14, 4, 14), PALE, ALL), p.box("colonna", (5, 4, 7), (11, 13, 13), WHITE, ALL), p.box("consolle", (2, 13, 3), (14, 15.4, 13), WHITE, ALL, turn=("x", -8, (8, 14, 8))), p.box("tasti", (3.4, 15.2, 4), (12.6, 15.9, 9), DARK, ALL, turn=("x", -8, (8, 14, 8)))
    p.box("braccio", (7, 14.6, 10), (9, 19, 12), DARK, ALL), p.box("schermo", (2.4, 18, 9.6), (13.6, 28.6, 11), DARK, "south east west up down north", {"north": ECHO})
    for k, x in enumerate((1.0, 13.6)):
        p.box("sonda_%d" % k, (x, 11.6, 5), (x + 1.4, 16.4, 6.6), WHITE, ALL), p.box("porta_sonda_%d" % k, (x, 12.6, 5), (x + 1.4, 13.6, 8), DARK, ALL)
    p.write()
    p = Piece("monitor_parametri", N, U)
    wheels(p, (4, 12), (5, 12), 0.9)
    p.box("base", (3, 1.6, 4), (13, 2.8, 13), PALE, ALL), p.box("palo", (7.3, 2.8, 8), (8.7, 20, 9.4), STEEL, ALL), p.box("cestello", (4.6, 9, 5.6), (11.4, 12, 11.6), STEEL, ALL)
    p.box("schermo", (2, 18, 7.4), (14, 27, 9.6), WHITE, "south east west up down north", {"north": BEAT}), p.box("spia", (12.4, 27, 8), (13.4, 27.8, 9), LEAF, ALL)
    p.write()
    p = Piece("poltrona_prelievi", N)
    p.box("base", (3, 0, 5), (13, 5, 13), PALE, ALL), p.box("seduta", (2.4, 5, 2), (13.6, 8.4, 12.6), BLUE, ALL), p.box("schienale", (2.4, 8, 11), (13.6, 22, 14), BLUE, ALL, turn=("x", 10, (8, 8, 12))), p.box("poggiagambe", (3, 2.4, -1.4), (13, 5.4, 2.6), BLUE, ALL, turn=("x", 22.5, (8, 5, 2)))
    for k, x in enumerate((0, 13.4)):
        p.box("bracciolo_%d" % k, (x, 11, 1.4), (x + 2.6, 12.6, 11.6), SHEET, ALL), p.box("sostegno_%d" % k, (x + 0.8, 5.6, 8), (x + 1.8, 11, 9.4), STEEL, ALL), p.box("attacco_%d" % k, (min(x + 0.8, 11.6), 5.6, 8), (max(x + 1.8, 4.4), 6.6, 9.4), STEEL, ALL)
    p.write()
    p = Piece("lavamani", N, U, ao=False)
    p.box("vasca", (1, 9.6, 6), (15, 14, 15.9), STEEL, ALL), p.box("fondo", (2.4, 13.9, 7.4), (13.6, 14.1, 14), DARK, "up north south east west"), p.box("sifone", (7, 0, 11), (9, 9.6, 13), STEEL, ALL), p.box("rubinetto", (7.3, 14, 13.4), (8.7, 20, 14.8), STEEL, ALL), p.box("canna", (7.3, 19, 9.4), (8.7, 20.2, 14.8), STEEL, ALL)
    p.box("specchio", (2, 20.6, 15.4), (14, 31, 15.9), PALE, "north up down east west"), p.box("sapone", (11.6, 17, 13.8), (13.8, 21, 15.9), WHITE, ALL)
    p.write()
    p = Piece("armadio_farmaci", N, U)
    p.box("corpo", (0.6, 0, 7), (15.4, 12, 15.8), WHITE, "south east west up down north", {"north": R(U, 0, 48, 16, 64)}), p.box("vetrina", (0.6, 12, 7.6), (15.4, 31, 15.8), WHITE, "south east west up down north", {"north": BOXES}), p.box("cornice", (0.4, 30.4, 7), (15.6, 31.6, 16), PALE, ALL)
    p.box("anta", (7.5, 12.4, 7.2), (8.5, 30.4, 7.6), PALE, ALL), p.box("maniglia", (8.9, 19, 6.8), (9.6, 23, 7.6), DARK, ALL)
    p.write()


def theatre():
    """The operating theatre, before and after: tidy, still. Nothing of what is done there is shown."""
    p = Piece("tavolo_operatorio", N, ao=False)
    p.box("base", (4, 0, -5), (12, 2, 9), DARK, ALL), p.box("colonna", (5.6, 2, -2), (10.4, 9, 6), STEEL, ALL), p.box("piano", (2.4, 9, -14.6), (13.6, 10.6, 14.6), DARK, ALL), p.box("telo", (2, 10.4, -14.8), (14, 11.8, 9), GREEN, ALL)
    for k, x in enumerate((1.6, 13.8)):
        p.box("caduta_%d" % k, (x, 3.6, -12), (x + 0.6, 11.8, 7), GREEN, ALL)
    p.box("cuscino", (4.4, 10.6, 9.6), (11.6, 12.6, 14.2), SHEET, ALL)
    p.write()
    p = Piece("lampada_scialitica", N, ao=False)  # it hangs from the ceiling: two round lamps on their arms
    p.box("piastra", (6, 14.8, 6), (10, 16, 10), STEEL, ALL), p.box("asta", (7.3, 6, 7.3), (8.7, 15, 8.7), STEEL, ALL)
    for k, (cx, cz, y) in enumerate(((-1.5, 8, 2.4), (17.5, 8, 4.6))):
        p.box("braccio_%d" % k, (min(cx, 8), y + 3, 7.4), (max(cx, 8), y + 4.2, 8.6), STEEL, ALL), p.box("snodo_%d" % k, (cx - 0.7, y + 1.4, 7.3), (cx + 0.7, y + 4.2, 8.7), STEEL, ALL)
        for n in range(4):
            p.box("disco_%d%d" % (k, n), (cx - 6, y - 0.4 + n * 0.012, cz - 2.5), (cx + 6, y + 1.6 + n * 0.012, cz + 2.5), WHITE, ALL, turn=("y", 45 * n, (cx, y, cz)))
        for n, (dx, dz) in enumerate(((0, 0), (3, 0), (-3, 0), (0, 3), (0, -3))):
            p.box("luce_%d%d" % (k, n), (cx + dx - 1.1, y - 0.8, cz + dz - 1.1), (cx + dx + 1.1, y - 0.3, cz + dz + 1.1), GLOW, "down north south east west")
    p.write()
    p = Piece("carrello_sala", N)
    wheels(p, (3, 13), (3, 13), 0.9)
    for a, x in enumerate((2, 13)):
        for b, z in enumerate((2.4, 12.6)):
            p.box("tubo_%d%d" % (a, b), (x, 1.6, z), (x + 1, 14, z + 1), STEEL, ALL)
    p.box("piano", (1.4, 13.6, 1.8), (14.6, 14.6, 14.2), STEEL, ALL), p.box("telo", (1.2, 14.4, 1.6), (14.8, 15.4, 14.4), GREEN, ALL), p.box("telo_giu", (1.4, 9, 1.3), (14.6, 15.4, 1.7), GREEN, ALL), p.box("ripiano", (2, 5, 2.4), (14, 6, 13.6), STEEL, ALL), p.box("scatola", (4, 6, 4), (12, 10, 12), PALE, ALL)
    p.write()


def newborn():
    """The nursery: a cradle with somebody in it, one that waits, one kept warm."""
    for name, someone in (("culla_nido", True), ("culla_vuota", False)):
        p = Piece(name, N, ao=False)
        wheels(p, (4, 12), (3, 13), 0.9)
        p.box("mobile", (3, 1.8, 2), (13, 10, 14), WHITE, ALL), p.box("cassetto", (3.6, 3, 1.8), (12.4, 6, 2), PALE, "north up down east west"), p.box("materassino", (3.2, 10, 1.6), (12.8, 11.4, 14.4), SHEET, ALL)
        for side, a, b in (("nord", (2.6, 10, 1), (13.4, 16, 1.4)), ("sud", (2.6, 10, 14.6), (13.4, 16, 15)), ("est", (13.2, 10, 1), (13.6, 16, 15)), ("ovest", (2.4, 10, 1), (2.8, 16, 15))):
            p.box("vetro_" + side, a, b, CLEAR, ALL)
        p.box("cartellino", (6, 12, 0.8), (10, 14.6, 1), PINK if someone else BABY, "north")
        if someone:
            p.box("fagotto", (5, 11.4, 3), (11, 14, 9.6), PINK, ALL), p.box("testa", (6, 11.6, 9.6), (10, 14.8, 13), WHITE, "north south east west down up", {"up": FACE}), p.box("cuffietta", (5.8, 11.5, 12), (10.2, 15, 13.4), PINK, ALL)
        else:
            p.box("copertina", (4, 11.4, 3), (12, 12.2, 8), BABY, ALL)
        p.write()
    p = Piece("incubatrice", N, U, ao=False)
    wheels(p, (3, 13), (3, 13), 1.0)
    p.box("mobile", (1.6, 2, 2), (14.4, 11, 14), PALE, "south east west up down north", {"north": R(U, 0, 48, 16, 64)}), p.box("vasca", (1.2, 11, 1.6), (14.8, 12.6, 14.4), WHITE, ALL), p.box("materassino", (3, 12.6, 3.4), (13, 13.6, 12.6), SHEET, ALL)
    p.box("cupola", (1.8, 12.6, 2.2), (14.2, 21, 13.8), CLEAR, ALL), p.box("colmo", (3, 21, 3.4), (13, 21.8, 12.6), CLEAR, ALL)
    for k, x in enumerate((4, 9.6)):
        p.box("oblo_%d" % k, (x, 14.6, 1.8), (x + 2.6, 17.6, 2.2), SKY, "north up down east west")
    p.box("quadro", (10.4, 8, 1.7), (13.8, 10.4, 2), DARK, "north up down east west"), p.box("copertina", (5, 13.6, 4.4), (11, 14.8, 10), PINK, ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", N)
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    textures()
    for what in (cabin, ward, reception, looking, theatre, newborn):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
