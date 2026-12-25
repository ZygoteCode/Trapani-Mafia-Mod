#!/usr/bin/env python3
"""
What the evening and the night put in the streets (phase 22 [CO-5, CO-12, CO-13, CO-15, CO-17, CO-26], [NC3-116]): the hatch of the baker who works while the others sleep, the dartboard of the
pub, the bulbs on a wire of the Marina, the sheet of who would like to sleep, the console and the lights of the beach disco, the totem, the trolleys and the gate of the shopping centre outside the
town, the cup one leaves on a table. Nothing of any maker.

    python tools/gen_sera.py                    draws the textures and writes the drafts (.../block/sera)
    python tools/blockbench_mcp.py porta sera   takes them through the MCP: projects, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, NARROW, board, middle
from gen_rifatti import shade, smooth, tondo

draft.OUT = os.path.join(PACK, "models", "block", "sera")
S, T, F, P = "sera", "sera_scritte", "sera_freccette", "pista_colori"  # the last one has its frames from tools/gen_vento.py
draft.SIZES.update({S: 128, T: 128, F: 64, P: 32})
SIDES = "north south east west"
NAMES = ("muro", "ferro", "acciaio", "noce", "legno", "pane", "crosta", "luce", "ottone", "rosso", "blu", "verde", "nero", "bianco", "plastica", "gomma", "corda", "grigio", "arancio", "viola", "caffe", "vetro", "spento", "led_a", "led_b", "led_c")
COLOURS = dict(zip(NAMES, ("#D9C9A6", "#3A3E44", "#BFC6CB", "#6B4428", "#A97B4B", "#CC9148", "#A8652C", "#FFEFBE", "#C09A48", "#B9302A", "#2F5E95", "#3E7C5A", "#1D1E22", "#F2F0EA", "#D8E4E6", "#2A2B2F", "#CDB487", "#8B9095", "#E5872B",
                           "#8A5AA0", "#3B2418", "#B7D3D2", "#2E3138", "#FF4FA0", "#40D8FF", "#FFE04A")))
CELL = {n: (k % 8 * 16, k // 8 * 16) for k, n in enumerate(NAMES)}


def c(name):
    x, y = CELL[name]
    return R(S, x + 1, y + 1, x + 15, y + 15, True)


def textures():
    s = Sheet(128, 128, 8000)
    for n, col in COLOURS.items():
        x, y = CELL[n]
        glow = n in ("luce", "led_a", "led_b", "led_c")
        smooth(s, x, y, x + 16, y + 16, col, 1.0 if glow else 1.1, 1.0 if glow else 0.84, spread=0.05 if n in ("noce", "legno", "pane", "crosta", "corda", "muro") else 0.015)
    # the curtain of the hatch: strips of plastic, one sees between them
    for y in range(32):
        for x in range(32):
            strip = x % 5
            s.px(x, 80 + y, shade(hexc("#DCE9EA"), 0.86 + 0.1 * (strip == 1) + 0.06 * math.sin(y * 0.4 + x // 5)) if strip < 4 else (0, 0, 0, 0))
    # the wire of the trolleys
    for y in range(32):
        for x in range(32):
            s.px(32 + x, 80 + y, hexc("#B4BBC0") if x % 4 == 0 or y % 6 == 0 else (0, 0, 0, 0))
    s.save(S)
    # the tile of the floor one dances on: four colours that are lit
    f = Sheet(32, 32, 8003)
    for y in range(32):
        for x in range(32):
            col = ("#E8489A", "#3CC4F0", "#F4D23C", "#7A5AE0")[(x // 16) + 2 * (y // 16)]
            edge = x % 16 in (0, 15) or y % 16 in (0, 15)
            r = math.hypot(x % 16 - 7.5, y % 16 - 7.5) / 10
            f.px(x, y, shade(hexc("#1B1C22"), 1) if edge else shade(hexc(col), 1.2 - 0.42 * r))
    f.save(P)

    def words(d):
        # the sheet of who lives over the bars
        d.rectangle((0, 0, 255, 127), fill="#EFEBDF")
        for x in range(0, 256, 32):
            d.line((x + 6, 0, x, 127), fill="#E2DDCE", width=5)
        middle(d, (0, 8, 255, 64), "VOGLIAMO", BOLD, 42, "#9A2A2A"), middle(d, (0, 60, 255, 116), "DORMIRE", BOLD, 48, "#9A2A2A")
        # the totem of the shopping centre
        d.rectangle((256, 0, 511, 511), fill="#1F4F5C"), d.rectangle((268, 12, 499, 499), outline="#F0E3BC", width=5)
        cx, cy = 384, 108
        for k in range(8):
            a = math.pi * k / 4
            far = 76 if k % 2 == 0 else 44
            d.polygon([(cx + far * math.sin(a), cy - far * math.cos(a)), (cx + 15 * math.sin(a + 0.8), cy - 15 * math.cos(a + 0.8)), (cx + 15 * math.sin(a - 0.8), cy - 15 * math.cos(a - 0.8))], fill="#E9B94A" if k % 2 == 0 else "#F0E3BC")
        d.ellipse((cx - 11, cy - 11, cx + 11, cy + 11), fill="#B9302A")
        middle(d, (256, 190, 511, 240), "QUATTRO", BOLD, 44, "#F7F0DA"), middle(d, (256, 236, 511, 286), "VENTI", BOLD, 50, "#F7F0DA"), middle(d, (256, 284, 511, 330), "e mezzo", HAND, 40, "#E9B94A")
        d.rectangle((280, 344, 487, 349), fill="#E9B94A")
        for k, w in enumerate(("aperto 9-21", "domenica sì", "parcheggio")):
            middle(d, (256, 356 + k * 42, 511, 396 + k * 42), w, NARROW, 32, "#F0E3BC")
        # the board of the hatch
        d.rectangle((0, 136, 127, 199), fill="#26332C"), d.rectangle((0, 136, 127, 199), outline="#8A6238", width=6)
        middle(d, (0, 138, 127, 170), "PANE", BOLD, 28, "#F3EBD0"), middle(d, (0, 166, 127, 196), "di notte", HAND, 22, "#E9B94A")
        # the rules of the evening
        d.rectangle((136, 136, 247, 247), fill="#F4F1E6"), d.ellipse((160, 146, 224, 210), outline="#B9302A", width=9)
        middle(d, (160, 146, 224, 210), "18", BOLD, 38, "#23262B"), middle(d, (136, 212, 247, 244), "sotto, chinotto", NARROW, 19, "#23262B")
        # the poster of the day of the free shops
        d.rectangle((0, 256, 247, 495), fill="#F6EFDD"), d.rectangle((0, 256, 247, 300), fill="#3E7C5A"), middle(d, (0, 256, 247, 300), "BOTTEGHE", BOLD, 34, "#F6EFDD")
        middle(d, (0, 300, 247, 340), "a testa alta", HAND, 32, "#B9302A")
        for k in range(4):  # shops, one beside the other, holding a string of flags
            x = 16 + k * 56
            d.rectangle((x, 386, x + 46, 456), fill=("#C98A45", "#5C9AB8", "#C2566A", "#9AAA5E")[k]), d.rectangle((x + 8, 414, x + 38, 456), fill="#F7F2E2"), d.polygon([(x - 4, 386), (x + 50, 386), (x + 42, 366), (x + 4, 366)], fill="#7A4A26")
        d.line((10, 352, 238, 352), fill="#23262B", width=3)
        for k in range(9):
            d.polygon([(14 + k * 25, 353), (32 + k * 25, 353), (23 + k * 25, 372)], fill=("#B9302A", "#E9BE3B", "#2F5E95")[k % 3])
        middle(d, (0, 460, 247, 492), "chi compra qui è con noi", NARROW, 23, "#23262B")
    board(T, words, 8001, 0.015, "#C9C2B0", (128, 128))

    # the dartboard: twenty segments, the two rings, the bull
    d = Sheet(64, 64, 8002)
    for y in range(64):
        for x in range(64):
            dx, dy = x - 31.5, y - 31.5
            r, a = math.hypot(dx, dy) / 31.5, (math.degrees(math.atan2(dx, -dy)) + 369) % 360 // 18
            dark = int(a) % 2 == 0
            if r > 1:
                col = (0, 0, 0, 0)
            elif r > 0.78:
                near = abs(((math.degrees(math.atan2(dx, -dy)) + 369) % 18) - 9) < 3.4 and 0.83 < r < 0.94
                col = hexc("#D8D6CC") if near else hexc("#1B1C1F")
            elif r > 0.71 or 0.45 < r < 0.52:
                col = hexc("#B3322B" if dark else "#2E7A4C")
            elif r < 0.05:
                col = hexc("#C23A2C")
            elif r < 0.11:
                col = hexc("#2E7A4C")
            else:
                col = hexc("#24252A" if dark else "#E9DDB9")
            d.px(x, y, col if col[3] == 0 else shade(col, 1 + d.rng.uniform(-0.03, 0.03)))
    d.save(F)


def hatch():
    p = Piece("sportello_forno", S, T, ao=False)
    for k, x in enumerate((0.6, 13.8)):
        p.box("stipite_%d" % k, (x, 12, 13), (x + 1.6, 30, 16), c("noce"), "north east west")
    p.box("architrave", (0.6, 30, 12.6), (15.4, 32, 16), c("noce"), ALL)
    p.box("sotto", (0.6, 0, 14.6), (15.4, 11, 16), c("muro"), "north east west up")
    p.box("mensola", (0, 11, 8.6), (16, 12.2, 16), c("legno"), ALL)
    for k, x in enumerate((2, 13)):
        p.box("braccio_%d" % k, (x, 7.4, 10), (x + 1, 11, 14.8), c("ferro"), "north east west down", turn=("x", -24, (x, 11, 14.6)))
    p.box("buio", (2.2, 12.2, 15.7), (13.8, 30, 15.9), c("caffe"), "north")
    p.box("lampada_dentro", (6.6, 26, 15.2), (9.4, 28.4, 15.7), c("luce"), "north down east west")
    p.box("strisce", (2.2, 17.6, 14), (13.8, 30, 14), R(S, 0, 80, 24, 106), "north south")
    for k, (x, z, w) in enumerate(((2, 9.6, 4.6), (7, 10.2, 5))):
        p.box("pane_%d" % k, (x, 12.2, z), (x + w, 14.4, z + 3.6), c("pane"), "north south east west up"), p.box("taglio_%d" % k, (x + 0.8, 14.4, z + 0.8), (x + w - 0.8, 14.9, z + 2.8), c("crosta"), "north east west up south")
    p.box("base_campanello", (13, 12.2, 9.8), (15, 12.8, 11.8), c("noce"), SIDES + " up")
    p.box("campanello", (13.3, 12.8, 10.1), (14.7, 13.8, 11.5), c("ottone"), SIDES + " up"), p.box("pomello", (13.8, 13.8, 10.6), (14.2, 14.3, 11), c("ottone"), SIDES + " up")
    p.box("cartello", (4, 24.6, 12.4), (12, 28.6, 12.8), c("noce"), "south east west up down", {"south": c("noce")})
    p.elements[-1]["faces"]["north"] = {"uv": [0, 34 / 8, 32 / 8, 50 / 8], "texture": "#1"}
    p.box("lanterna", (7, 30.4, 9.6), (9, 33, 11.6), c("luce"), SIDES + " down"), p.box("cappello", (6.4, 33, 9), (9.6, 33.8, 12.2), c("ferro"), ALL), p.box("mensolina", (7.7, 33.2, 12.2), (8.3, 33.7, 16), c("ferro"), "east west up down")
    p.write()


def darts():
    p = Piece("bersaglio_freccette", F, S, ao=False)
    p.box("tavola", (0.4, 0.4, 15), (15.6, 15.6, 16), c("noce"), ALL)
    for k, a in enumerate((0, 45)):
        p.box("sisal_%d" % k, (2.55, 5.3 if a == 0 else 5.3, 13.6 + 0.02 * k), (13.45, 10.7, 14.98), c("nero"), "east west up down", turn=("z", a, (8, 8, 14)))
        p.box("sisal_b%d" % k, (5.3, 2.55, 13.61 + 0.02 * k), (10.7, 13.45, 14.98), c("nero"), "east west up down", turn=("z", a, (8, 8, 14)))
    p.box("faccia", (1.6, 1.6, 13.55), (14.4, 14.4, 13.55), R(F, 0, 0, 64, 64), "north")
    for k, (x, y) in enumerate(((7.2, 9.4), (9.6, 6.6))):  # two darts nobody has taken back
        p.box("dardo_%d" % k, (x, y, 10.4), (x + 0.4, y + 0.4, 13.6), c("ottone"), SIDES + " up down"), p.box("aletta_%d" % k, (x - 0.5, y + 0.1, 9), (x + 0.9, y + 0.3, 10.6), c("rosso" if k else "blu"), ALL), p.box(
            "aletta_b%d" % k, (x + 0.1, y - 0.5, 9), (x + 0.3, y + 0.9, 10.6), c("rosso" if k else "blu"), ALL)
    for k, x in enumerate((0.8, 14.4)):
        p.box("gessetto_%d" % k, (x, 1, 14.6), (x + 0.8, 1.6, 15), c("bianco"), "north up east west")
    p.write()


def bulbs():
    p = Piece("lampadine_palo", S, ao=False)
    p.box("piede", (4.6, 0, 4.6), (11.4, 1.4, 11.4), c("grigio"), SIDES + " up"), p.box("asta", (7.4, 1.4, 7.4), (8.6, 46, 8.6), c("legno"), SIDES + " up")
    p.box("gancio", (6.8, 44, 7.6), (9.2, 44.8, 8.4), c("ferro"), ALL)
    p.write()
    p = Piece("lampadine_filo", S, ao=False)  # hangs between two poles: lower in the middle, two blocks long
    drop = [12.4, 10.8, 9.6, 8.9, 8.6, 8.9, 9.6, 10.8, 12.4]
    for k in range(8):
        x0, x1 = k * 4, k * 4 + 4
        a = math.degrees(math.atan2(drop[k + 1] - drop[k], 4))
        p.box("filo_%d" % k, (x0 - 0.1, (drop[k] + drop[k + 1]) / 2 - 0.15, 7.85), (x1 + 0.1, (drop[k] + drop[k + 1]) / 2 + 0.15, 8.15), c("gomma"), SIDES + " up down", turn=("z", a, ((x0 + x1) / 2, (drop[k] + drop[k + 1]) / 2, 8)))
        y = (drop[k] + drop[k + 1]) / 2
        p.box("attacco_%d" % k, (x0 + 1.6, y - 1, 7.6), (x0 + 2.4, y, 8.4), c("gomma"), SIDES), p.box("bulbo_%d" % k, (x0 + 1.2, y - 2.8, 7.2), (x0 + 2.8, y - 1, 8.8), c("luce"), SIDES + " down")
    p.write()


def sheet():
    p = Piece("lenzuolo_silenzio", T, S, ao=False)
    p.box("telo", (0.6, 1.4, 14.6), (31.4, 15, 14.9), R(T, 1, 1, 3, 30), "south east west up down", {"south": R(T, 0, 0, 64, 32)})
    p.elements[-1]["faces"]["north"] = {"uv": [0, 0, 8, 4], "texture": "#0"}
    p.box("corda", (0, 14.8, 14.6), (32, 15.2, 15), c("corda"), "north up down east west")
    for k, x in enumerate((2, 10, 21, 29)):
        p.box("molletta_%d" % k, (x, 13.8, 14.2), (x + 0.8, 15.8, 15.2), c("legno"), ALL)
    p.write()


def disco():
    p = Piece("console_dj", S, ao=False)
    p.box("banco", (0.6, 0, 3), (31.4, 13, 13), c("nero"), SIDES + " up"), p.box("piano", (0, 13, 2.4), (32, 14, 13.6), c("spento"), ALL)
    for k in range(6):
        p.box("led_%d" % k, (2 + k * 4.8, 3 + (k % 2) * 3.4, 2.7), (5.6 + k * 4.8, 3.8 + (k % 2) * 3.4, 3), c(("led_a", "led_b", "led_c")[k % 3]), "north up down east west")
        p.box("led_b%d" % k, (2 + k * 4.8, 9.4 - (k % 2) * 2.4, 2.7), (5.6 + k * 4.8, 10.2 - (k % 2) * 2.4, 3), c(("led_b", "led_c", "led_a")[k % 3]), "north up down east west")
    for k, x in enumerate((6, 26)):
        tondo(p, "piatto_%d" % k, x, 8, 4, 14, 14.7, c("nero"), None, None)
        p.box("disco_%d" % k, (x - 3.4, 14.7, 4.6), (x + 3.4, 14.8, 11.4), c("gomma"), "up"), p.box("etichetta_%d" % k, (x - 1, 14.8, 7), (x + 1, 14.9, 9), c("rosso" if k else "blu"), "up")
        p.box("braccio_%d" % k, (x + 3.6, 14, 5), (x + 4, 15.4, 10), c("acciaio"), SIDES + " up", turn=("y", 18, (x + 3.8, 14, 5)))
    p.box("mixer", (12, 14, 3.4), (20, 15.6, 12.6), c("spento"), SIDES + " up")
    for k in range(4):
        p.box("cursore_%d" % k, (13 + k * 1.8, 15.6, 5 + (k * 3) % 4), (13.8 + k * 1.8, 16.2, 6 + (k * 3) % 4), c("bianco"), SIDES + " up"), p.box("manopola_%d" % k, (13 + k * 1.8, 15.6, 10.4), (13.8 + k * 1.8, 16.4, 11.2), c(("led_a", "led_b", "led_c", "led_a")[k]), SIDES + " up")
    p.write()
    p = Piece("pista_luci", S, P, ao=False)
    p.box("piastra", (0, 0, 0), (16, 0.9, 16), c("spento"), SIDES, )
    p.box("colori", (0, 0.9, 0), (16, 1, 16), R(P, 0, 0, 32, 32), "up")
    p.write()
    p = Piece("sfera_specchi", S, ao=False)
    p.box("piede", (4, 0, 4), (12, 1.2, 12), c("ferro"), SIDES + " up"), p.box("asta", (7.4, 1.2, 7.4), (8.6, 40, 8.6), c("ferro"), SIDES), p.box("bandiera", (7.4, 39, 0.6), (8.6, 40, 8.6), c("ferro"), ALL)
    for k, (r, y0, y1) in enumerate(((2, 30.2, 31.4), (3.4, 31.4, 33), (4, 33, 35.4), (3.4, 35.4, 37), (2, 37, 38.2))):
        tondo(p, "sfera_%d" % k, 8, 3.4, r, y0, y1, (c("acciaio"), c("vetro")), None, None)
        p.box("tappo_%d" % k, (8 - r * 0.7, y1 - 0.02, 3.4 - r * 0.7), (8 + r * 0.7, y1, 3.4 + r * 0.7), c("bianco"), "up"), p.box("sotto_%d" % k, (8 - r * 0.7, y0, 3.4 - r * 0.7), (8 + r * 0.7, y0 + 0.02, 3.4 + r * 0.7), c("bianco"), "down")
    p.box("gancio", (7.7, 38.2, 3.1), (8.3, 39.2, 3.7), c("ferro"), SIDES)
    for k, (x, a) in enumerate(((6.2, "led_a"), (8.6, "led_b"))):
        p.box("faretto_%d" % k, (x, 36.4, 8.6), (x + 1.8, 38.6, 11), c("nero"), ALL), p.box("vetro_%d" % k, (x + 0.2, 36.6, 8.4), (x + 1.6, 38.4, 8.6), c(a), "north")
    p.write()


def mall():
    p = Piece("totem_quattroventi", T, S, ao=False)
    p.box("base", (2, 0, 4), (30, 3, 12), c("grigio"), SIDES + " up")
    for k, (y0, y1, v0, v1) in enumerate(((3, 32, 8.14, 16), (32, 62, 0, 8.14))):
        p.box("corpo_%d" % k, (3, y0, 5.4), (29, y1, 10.6), c("ferro"), "east west" + (" up" if k else ""))
        for side in ("north", "south"):
            p.elements[-1]["faces"][side] = {"uv": [8, v0, 16, v1], "texture": "#0"}
    p.box("cornice", (2.4, 62, 5), (29.6, 63.4, 11), c("ottone"), ALL)
    p.write()
    p = Piece("carrelli_spesa", S, ao=False)
    wire = R(S, 32, 80, 64, 112)
    for k, z in enumerate((0.6, 6.4, 12.2)):
        p.box("cesto_%d_davanti" % k, (3, 6.4, z), (13, 14, z), wire, "north south"), p.box("cesto_%d_dietro" % k, (2.6, 6.4, z + 5.4), (13.4, 15, z + 5.4), wire, "north south")
        for j, x in enumerate((2.8, 13.2)):
            p.box("cesto_%d_lato%d" % (k, j), (x, 6.4, z), (x, 14.4, z + 5.4), wire, "east west")
            p.box("gamba_%d%d" % (k, j), (x - 0.3, 1.8, z + 1), (x + 0.3, 6.4, z + 1.6), c("acciaio"), SIDES), p.box("ruota_%d%d" % (k, j), (x - 0.5, 0, z + 0.5), (x + 0.5, 1.8, z + 2.3), c("gomma"), SIDES + " up")
        p.box("fondo_%d" % k, (2.8, 6.2, z), (13.2, 6.4, z + 5.4), c("acciaio"), "up down north south")
        p.box("maniglia_%d" % k, (2, 15.2, z + 5), (14, 16, z + 5.8), c("rosso"), ALL)
    p.write()
    p = Piece("varco_negozio", S, ao=False)
    for k, x in enumerate((0.4, 14)):
        p.box("pannello_%d" % k, (x, 1, 3), (x + 1.6, 24, 13), c("plastica"), SIDES + " up"), p.box("piede_%d" % k, (x - 0.4, 0, 2.4), (x + 2, 1, 13.6), c("grigio"), SIDES + " up"), p.box("spia_%d" % k, (x + 0.4, 24, 6), (x + 1.2, 24.8, 10), c("verde"), SIDES + " up")
    p.write()


def small():
    p = Piece("tazzina_vuota", S, ao=False)
    tondo(p, "piattino", 8, 8, 2.6, 0, 0.5, c("bianco")), p.box("piattino_sopra", (6.2, 0.5, 6.2), (9.8, 0.52, 9.8), c("bianco"), "up")
    tondo(p, "tazzina", 8, 8, 1.4, 0.5, 2.2, c("bianco")), p.box("fondo", (7, 2.0, 7), (9, 2.02, 9), c("caffe"), "up"), p.box("manico", (9.3, 0.9, 7.7), (10.2, 1.8, 8.3), c("bianco"), ALL)
    p.box("cucchiaino", (5.4, 0.55, 9.4), (8.2, 0.75, 9.8), c("acciaio"), SIDES + " up", turn=("y", 24, (6.8, 0.6, 9.6)))
    p.box("bustina", (5.2, 0.02, 4.6), (7, 0.16, 5.6), c("rosso"), SIDES + " up", turn=("y", -18, (6, 0, 5)))
    p.write()
    p = Piece("cartello_diciotto", T, S, ao=False)
    p.box("foglio", (3, 2, 15.4), (13, 12, 15.7), c("noce"), "south east west up down", {"south": c("noce")})
    p.elements[-1]["faces"]["north"] = {"uv": [34 / 8, 34 / 8, 62 / 8, 62 / 8], "texture": "#0"}
    for k, (x, y) in enumerate(((3.6, 11), (11.8, 11))):
        p.box("puntina_%d" % k, (x, y, 15.1), (x + 0.6, y + 0.6, 15.4), c("rosso"), SIDES + " up")
    p.write()
    p = Piece("locandina_botteghe", T, S, ao=False)
    p.box("foglio", (1.4, 0.6, 15.5), (14.6, 15.4, 15.8), c("bianco"), "south east west up down", {"south": c("bianco")})
    p.elements[-1]["faces"]["north"] = {"uv": [0, 8, 62 / 8, 124 / 8], "texture": "#0"}
    for k, (x, y) in enumerate(((1.8, 14.2), (13.2, 14.2), (1.8, 1), (13.2, 1))):
        p.box("nastro_%d" % k, (x, y, 15.4), (x + 1, y + 0.8, 15.5), c("vetro"), "north")
    p.write()


if __name__ == "__main__":
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for make in (hatch, darts, bulbs, sheet, disco, mall, small):
        make()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
