#!/usr/bin/env python3
"""
The first draft of the signs of the city and of what stands along its streets (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, sections
4.2-4.4), with the measures of the study and of the Codice della strada: the same way of working and the same conventions as
tools/gen_mercato.py. Facing north: a sign is read by whoever comes from the north, what hangs on a wall has it at z = 16.

    python tools/gen_strada.py                        writes the drafts (art/blockbench/bozze/.../block/strada)
    python tools/blockbench_mcp.py porta strada       takes them through the MCP: projects, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_interni import ALL, SIDES, R
from gen_strada_textures import FLAGS, PAINTED, PLASTIC, SIGNS

draft.OUT = os.path.join(PACK, "models", "block", "strada")
draft.SIZES.update({"strada": (128, 64), "semaforo": 32, "palina": 64, "targhe": 64, "targa_restituita": (32, 24), "manifesto_funebre": (32, 24), "alloro_porta": (32, 16), "campagna": (32, 16), "cifre": (80, 12), "citofono": 32, "fontanella": 32, "cassetta_lettere": 32,
                    "colonnine": 64, "verde_vasi": 64, "soglia": 64, "livello": 64, "giochi": 64})
draft.SIZES.update({"cartello_" + s: (64, 32) for s in SIGNS})
draft.SIZES.update({"insegna_luminosa_" + c: 32 for c in PLASTIC})
draft.SIZES.update({"insegna_legno_" + c: 32 for c in PAINTED})
draft.SIZES.update({"insegna_bandiera_" + f: (32, 48) for f in FLAGS})
draft.SIZES.update({"cassonetto_" + c: (64, 32) for c in ("verde", "azzurro", "giallo", "grigio")})
draft.SIZES.update({"mastello_" + c: (32, 16) for c in ("marrone", "giallo", "azzurro", "verde", "grigio")})

S = "strada"


def tile(k, row=0):
    return R(S, 16 * k, 16 * row, 16 * k + 16, 16 * row + 16, True)


ZINC, DARK, IRON, MARBLE, BRASS, RED, CONCRETE, CLAY = (tile(k) for k in range(8))
ENAMEL, BLUE, RUBBER, TUFA, ORANGE, STRIPES, WOOD, BACK = (tile(k, 1) for k in range(8))
GREEN, YELLOW, EARTH, PLASTIC_GREY, SOLAR, GLASS, BLACK, PALE = (tile(k, 2) for k in range(8))
CAST, POLE, LAMP, SOIL = (tile(k, 3) for k in range(4))


# ------------------------------------------------------------------ the road signs
def road_sign():
    s = "cartello_divieto_accesso"
    p = Piece("cartello", s, S, ao=False)
    p.box("piede", (6.2, 0, 6.6), (9.8, 0.6, 10.2), ZINC, SIDES + " up")
    p.box("palo", (7.4, 0.6, 7.8), (8.6, 46.8, 9), ZINC, SIDES + " up")
    p.box("segnale", (2.6, 35.8, 7.2), (13.4, 46.6, 7.2), R(s, 0, 0, 32, 32), "north")
    p.box("retro", (2.6, 35.8, 7.4), (13.4, 46.6, 7.4), R(s, 32, 0, 64, 32), "south")
    for k, y in enumerate((38.6, 43.2)):
        p.box("staffa_%d" % k, (6.6, y, 7.5), (9.4, y + 0.8, 9.3), ZINC, SIDES + " up down")
    p.write()


def town_sign():
    """The board at the gates of a town: two posts, a metre and ninety of white enamel; its name is written by the game."""
    t = "targhe"
    p = Piece("cartello_citta", t, S, ao=False)
    for k, x in enumerate((4.4, 26.2)):
        p.box("palo_%d" % k, (x, 0, 7.8), (x + 1.4, 42, 9.2), ZINC, SIDES + " up")
        p.box("palo_%d_alto" % k, (x, 42, 7.8), (x + 1.4, 43, 9.2), ZINC, SIDES + " up")
    p.box("tabella", (1, 31, 7.2), (31, 42.25, 7.7), BACK, ALL, {"north": R(t, 0, 32, 64, 56)})
    p.write()


def traffic_light():
    """Three metres of pole, the lantern of the cars on its black board, the one of those who cross, which is seen from both pavements."""
    f = "semaforo"
    p = Piece("semaforo", S, f, ao=False)
    hood, body = R(f, 24, 0, 32, 16, True), R(f, 0, 24, 32, 32, True)
    p.box("piede", (5.4, 0, 5.4), (10.6, 1.2, 10.6), DARK, SIDES + " up")
    p.box("palo", (7, 1.2, 7), (9, 48, 9), POLE, SIDES + " up")
    p.box("pannello", (3.8, 31.8, 6.7), (12.2, 48.8, 7), body, ALL)
    p.box("cassa", (5.3, 32.6, 3.5), (10.7, 48, 6.7), body, "east west up down north")
    for k, (name, y) in enumerate((("rosso", 43.1), ("giallo", 38.2), ("verde", 33.3))):
        for j, state in enumerate(("on", "off")):
            p.box(name + "_" + state, (5.9, y, 3.46), (10.1, y + 4.2, 3.46), R(f, 8 * k, 8 * j, 8 * k + 8, 8 * j + 8), "north")
        p.box("visiera_%d" % k, (5.7, y + 4.2, 1.3), (10.3, y + 4.6, 3.5), hood, ALL)
        for side, x in (("o", 5.6), ("e", 10)):
            p.box("visiera_%d%s" % (k, side), (x, y + 1.6, 1.8), (x + 0.4, y + 4.2, 3.5), hood, "north east west down")
    p.box("cassa_pedoni", (5.8, 18, 6), (10.2, 27.4, 10), body, ALL)
    for k, (name, y) in enumerate((("pedone_rosso", 23), ("pedone_verde", 18.8))):
        for j, state in enumerate(("on", "off")):
            lens = R(f, 8 * k + 16 * j, 16, 8 * k + 16 * j + 8, 24)
            p.box(name + "_" + state + "_est", (10.24, y, 6.3), (10.24, y + 3.6, 9.7), lens, "east")
            p.box(name + "_" + state + "_ovest", (5.76, y, 6.3), (5.76, y + 3.6, 9.7), lens, "west")
    p.box("pulsante", (6.9, 15, 5.8), (9.1, 17.8, 7), YELLOW, "north east west up down")
    p.write()


def lantern(p, f, end, at, hood, body):
    """The three lamps of the cars in their case, the board behind them, the hoods; {at} is the middle of the bottom of the case, its back at z."""
    x, y, z = at
    p.box("pannello" + end, (x - 5.6, y - 1.6, z), (x + 5.6, y + 17.2, z + 0.4), body, ALL)
    p.box("cassa" + end, (x - 2.7, y, z - 3.2), (x + 2.7, y + 15.4, z), body, "east west up down north")
    for k, (lamp, h) in enumerate((("rosso", 10.5), ("giallo", 5.6), ("verde", 0.7))):
        for j, state in enumerate(("on", "off")):
            p.box(lamp + "_" + state + end, (x - 2.1, y + h, z - 3.24), (x + 2.1, y + h + 4.2, z - 3.24), R(f, 8 * k, 8 * j, 8 * k + 8, 8 * j + 8), "north")
        p.box("visiera_%d" % k + end, (x - 2.3, y + h + 4.2, z - 5.4), (x + 2.3, y + h + 4.6, z - 3.2), hood, ALL)


def traffic_light_arm():
    """The traffic light of the large streets, from a photograph of Via Fardella: a yellow pole that bends over the carriageway with a lantern at its end, and another at the height of the eyes."""
    f = "semaforo"
    p = Piece("semaforo_sbraccio", S, f, ao=False)
    hood, body = R(f, 24, 0, 32, 16, True), R(f, 0, 24, 32, 32, True)
    p.box("piede_p0", (4.6, 0, 4.6), (11.4, 1.4, 11.4), DARK, SIDES + " up")
    p.box("palo_0_p0", (6.8, 1.4, 6.8), (9.2, 32, 9.2), POLE, SIDES)
    p.box("palo_1_p3", (6.8, 32, 6.8), (9.2, 68, 9.2), POLE, SIDES)
    p.box("gomito_0_p4", (6.8, 67.4, 6.8), (9.2, 76, 9.2), POLE, SIDES, turn=("z", -22.5, (6.8, 67.4, 8)))
    p.box("gomito_1_p4", (9.9, 74.6, 6.8), (12.3, 82, 9.2), POLE, SIDES, turn=("z", -56, (9.9, 74.6, 8)))
    p.box("braccio_0_p5", (15.4, 77.2, 6.9), (38, 79.4, 9.1), POLE, ALL, turn=("z", 1.5, (15.4, 78, 8)))
    p.box("braccio_1_p6", (37.4, 77.8, 6.9), (58.4, 80, 9.1), POLE, ALL, turn=("z", 1.5, (37.4, 78.8, 8)))
    lantern(p, f, "_alto_p7", (56, 69.4, 7), hood, body)
    lantern(p, f, "", (8, 32.6, 6.7), hood, body)
    p.box("cassa_pedoni", (5.8, 18, 6), (10.2, 27.4, 10), body, ALL)
    for k, (name, y) in enumerate((("pedone_rosso", 23), ("pedone_verde", 18.8))):
        for j, state in enumerate(("on", "off")):
            lens = R(f, 8 * k + 16 * j, 16, 8 * k + 16 * j + 8, 24)
            p.box(name + "_" + state + "_est", (10.24, y, 6.3), (10.24, y + 3.6, 9.7), lens, "east")
            p.box(name + "_" + state + "_ovest", (5.76, y, 6.3), (5.76, y + 3.6, 9.7), lens, "west")
    p.box("pulsante", (6.9, 15, 5.8), (9.1, 17.8, 7), POLE, "north east west up down")
    p.write()


def street_lamp():
    """The lamps along the pavements of Via Fardella, from the same photographs: a black pole six metres high, its arm over the pavement, the bell of the lamp."""
    p = Piece("lampione_pastorale", S, ao=False)
    p.box("base_p0", (4.2, 0, 4.2), (11.8, 3, 11.8), BLACK, SIDES + " up")
    p.box("zoccolo_p0", (5.4, 3, 5.4), (10.6, 15, 10.6), BLACK, SIDES + " up")
    p.box("collare_p1", (6, 22, 6), (10, 23.6, 10), BLACK, ALL)
    for k, (y0, y1) in enumerate(((15, 42), (42, 68), (68, 92))):
        p.box("fusto_%d_p%d" % (k, (1, 3, 4)[k]), (7 + 0.15 * k, y0, 7 + 0.15 * k), (9 - 0.15 * k, y1, 9 - 0.15 * k), BLACK, SIDES + " up")
    p.box("braccio_p5", (7.3, 88, -13), (8.7, 89.6, 8), BLACK, ALL)
    p.box("puntone_p5", (7.4, 80.4, -1.4), (8.6, 81.4, 10.4), BLACK, ALL, turn=("x", 45, (8, 81, 7.4)))
    p.box("pomo_p5", (6.6, 92, 6.6), (9.4, 94.2, 9.4), BLACK, ALL)
    p.box("stelo_p6", (7.5, 86, -12.6), (8.5, 88, -11.6), BLACK, SIDES)
    p.box("campana_0_p6", (5.6, 83, -14.5), (10.4, 86, -9.7), BLACK, ALL)
    p.box("campana_1_p6", (4.2, 80.4, -15.9), (11.8, 83, -8.3), BLACK, ALL)
    p.box("lampada_p6", (5.6, 79, -14.5), (10.4, 80.4, -9.7), LAMP, "north south east west down")
    p.write()


def bracket_lantern():
    """The lanterns of the Corso, of Via Garibaldi and of Via Torrearsa: an arm of wrought iron a metre long with its scrolls, the six-sided lantern standing on its end."""
    p = Piece("lanterna_braccio", S, ao=False)
    p.box("piastra", (7, 1, 15.2), (9, 15, 16), BLACK, "north east west up down")
    p.box("braccio", (7.5, 4, -3), (8.5, 5, 15.2), BLACK, ALL)
    p.box("puntone", (7.6, -1.2, 3), (8.4, -0.4, 17.4), BLACK, ALL, turn=("x", -33, (8, 4, 3)))
    for k, (y, z, r) in enumerate(((7.4, 11.6, 2.4), (6.6, 7, 1.7), (1.4, 12.6, 1.6))):  # the scrolls
        for j in range(8):
            p.box("voluta_%d%d" % (k, j), (7.7, y + r - 0.35, z - 0.42 * r), (8.3, y + r + 0.35, z + 0.42 * r), BLACK, ALL, turn=("x", 45 * j, (8, y, z)))
    p.box("piede", (6.6, 5, -5.4), (9.4, 6, -2.6), BLACK, ALL)
    p.box("fondo", (5.6, 6, -6.4), (10.4, 6.8, -1.6), BLACK, ALL)
    p.box("vetri", (5.4, 6.8, -6.6), (10.6, 13.4, -1.4), LAMP, SIDES)
    for k, (x, z) in enumerate(((5.1, -6.9), (10.1, -6.9), (5.1, -1.9), (10.1, -1.9))):
        p.box("montante_%d" % k, (x, 6.8, z), (x + 0.8, 13.4, z + 0.8), BLACK, SIDES)
    p.box("tetto", (4.6, 13.4, -7.4), (11.4, 14.4, -0.6), BLACK, ALL)
    p.box("tetto_2", (5.8, 14.4, -6.2), (10.2, 16, -1.8), BLACK, SIDES + " up")
    p.box("pomo", (7.3, 16, -4.7), (8.7, 17.6, -3.3), BLACK, SIDES + " up")
    p.write()


def high_mast():
    """The masts that light the quays along Via Ammiraglio Staiti, from the photographs: fourteen metres of galvanised steel, a ring and six round floodlights on it."""
    p = Piece("torre_faro", S, ao=False)
    p.box("piastra_p0", (3, 0, 3), (13, 1.4, 13), ZINC, SIDES + " up")
    for k in range(7):
        r = 2.9 - 0.2 * k
        p.box("fusto_%d_p%d" % (k, 2 * k), (8 - r, 32 * k + (1.4 if k == 0 else 0), 8 - r), (8 + r, 32 * k + (32 if k < 6 else 26), 8 + r), ZINC, SIDES + (" up" if k == 6 else ""))
        p.box("sbieco_%d_p%d" % (k, 2 * k), (8 - r, 32 * k + (1.4 if k == 0 else 0), 8 - r), (8 + r, 32 * k + (32 if k < 6 else 26), 8 + r), ZINC, SIDES, turn=("y", 45, (8, 32 * k, 8)))
    p.box("sportello_p0", (6.6, 12, 4.7), (9.4, 20, 5.2), DARK, "north east west up down")
    for k in range(8):  # the ring
        p.box("corona_%d_p13" % k, (8 - 4.3, 215, 8 - 10.6), (8 + 4.3, 216.2, 8 - 9.4), DARK, ALL, turn=("y", 45 * k, (8, 215, 8)))
    for k in range(3):
        p.box("raggio_%d_p13" % k, (8 - 10, 214.6, 7.5), (8 + 10, 215.6, 8.5), DARK, ALL, turn=("y", 60 * k + 30, (8, 215, 8)))
    for k in range(6):
        a = math.radians(60 * k + 30)
        x, z = 8 + 13.4 * math.cos(a), 8 + 13.4 * math.sin(a)
        p.box("globo_%d_p13" % k, (x - 3.2, 213, z - 3.2), (x + 3.2, 219.4, z + 3.2), PALE, SIDES + " up")
        p.box("globo_sbieco_%d_p13" % k, (x - 3.4, 214, z - 3.4), (x + 3.4, 218.4, z + 3.4), PALE, SIDES + " up", turn=("y", 45, (x, 214, z)))
        p.box("lampada_%d_p13" % k, (x - 2.6, 212.6, z - 2.6), (x + 2.6, 213, z + 2.6), LAMP, "down north south east west")
    p.write()


def flower_bed():
    """A square metre of a flower bed: the earth, and the kerb of cast stone on the sides where it ends."""
    p = Piece("aiuola", S, ao=False)
    p.box("terra", (0, 0, 0), (16, 2.6, 16), SOIL, "up")
    p.box("bordo", (0, 0, 0), (16, 4, 2.6), CAST, "north south up east west")
    p.write()


def bus_stop():
    """The pole of the stop: the sign on both sides, the strip where the game writes the lines, the timetable at the height of the eyes."""
    t = "palina"
    p = Piece("palina_fermata", t, S, ao=False)
    face, hours = R(t, 0, 0, 32, 32), R(t, 32, 0, 64, 48)
    p.box("piede", (5, 0, 5), (11, 1, 11), CONCRETE, SIDES + " up")
    p.box("palo", (7.4, 1, 7.4), (8.6, 47.4, 8.6), BLUE, SIDES + " up")
    p.box("segnale", (2, 33.6, 7), (14, 45.6, 9), ZINC, ALL, {"north": face, "south": face})
    p.box("orari", (4.4, 17, 7), (11.6, 27.8, 9), ZINC, ALL, {"north": hours, "south": hours})
    p.write()


# ------------------------------------------------------------------ the boards and the plaques
def light_box():
    """The board of a shop of today, a metre of it: boards side by side are one, with a head at each end (the first word of the names)."""
    t = "insegna_luminosa_bianca"
    p = Piece("insegna_luminosa", t, ao=False)
    panel, metal = R(t, 0, 0, 16, 16), R(t, 16, 0, 32, 16, True)
    p.box("fronte_pannello", (0, 2.4, 12.7), (16, 13.6, 12.7), panel, "north")
    p.box("fronte_sopra", (0, 13.6, 12.4), (16, 14.6, 16), metal, "north up down")
    p.box("fronte_sotto", (0, 1.4, 12.4), (16, 2.4, 16), metal, "north up down")
    p.box("ovest_testata", (0, 1.4, 12.3), (1, 14.6, 16), metal, "north east west up down")
    p.box("est_testata", (15, 1.4, 12.3), (16, 14.6, 16), metal, "north east west up down")
    p.write()


def painted_board():
    """The board of a shop of the old town: painted wood under its moulding, a small lamp on an iron arm over each metre."""
    t = "insegna_legno_verde"
    p = Piece("insegna_legno", t, S, ao=False)
    board, edge = R(t, 0, 0, 16, 16), R(t, 16, 0, 32, 16, True)
    p.box("fronte_tavola", (0, 1.8, 14.4), (16, 13, 16), edge, "north up down", {"north": board})
    p.box("fronte_cimasa", (0, 13, 13.4), (16, 14.2, 16), edge, "north up down")
    p.box("fronte_braccio", (7.7, 14.2, 10), (8.3, 14.8, 15.4), BLACK, ALL)
    p.box("fronte_paralume", (6.6, 13.2, 8.6), (9.4, 14.8, 11.2), BLACK, "north south east west up")
    p.box("fronte_vetro", (6.9, 13.1, 8.9), (9.1, 13.1, 10.9), YELLOW, "down")
    for side, x, out in (("ovest", 0, "west"), ("est", 15.1, "east")):
        p.box(side + "_testata", (x, 1.6, 14.1), (x + 0.9, 13, 16), edge, "north east west up down")
        p.box(side + "_cimasa", (x, 13, 13.4), (x + 0.9, 14.2, 16), edge, out)
    p.write()


def flag():
    """The sign that stands out from the wall, read by whoever comes along the street."""
    t = "insegna_bandiera_bar"
    p = Piece("insegna_bandiera", t, ao=False)
    iron, edge, face = R(t, 16, 32, 32, 48, True), R(t, 0, 32, 16, 48, True), R(t, 0, 0, 32, 32)
    p.box("faccia", (7.3, 1, 3.4), (8.7, 11.4, 13.8), edge, ALL, {"east": face, "west": face})
    p.box("braccio", (7.6, 12, 2.6), (8.4, 12.8, 15.4), iron, ALL)
    for k, z in enumerate((4.6, 11.8)):
        p.box("gancio_%d" % k, (7.7, 11.4, z), (8.3, 12, z + 0.6), iron, SIDES)
    p.box("piastra", (6.8, 9.6, 15.4), (9.2, 14.6, 16), iron, "north east west up down")
    p.write()


def plaques():
    t = "targhe"
    edge = R(t, 32, 20, 48, 32, True)
    p = Piece("targa_via", t, ao=False)
    p.box("lastra", (2, 5, 15.3), (14, 11, 16), edge, "north east west up down", {"north": R(t, 0, 0, 32, 16)})
    p.write()
    p = Piece("targa_monumento", t, ao=False)
    p.box("lastra", (1, 3, 15.1), (15, 11.75, 16), edge, "north east west up down", {"north": R(t, 32, 0, 64, 20)})
    p.write()
    p = Piece("targa_restituita", "targa_restituita", ao=False)
    brass = R("targa_restituita", 1, 0, 17, 2, True)
    p.box("lastra", (0.5, 2.5, 14.9), (15.5, 13.5, 16), brass, "north east west up down", {"north": R("targa_restituita", 0, 0, 32, 24)})
    for k, (x, y) in enumerate(((1.6, 3.6), (13.6, 3.6), (1.6, 11.6), (13.6, 11.6))):
        p.box("borchia_%d" % k, (x, y, 14.6), (x + 0.8, y + 0.8, 14.9), brass, "north east west up down")
    p.write()
    # the death notice: a sheet of paper glued on the wall, the band of mourning round it
    p = Piece("manifesto_funebre", "manifesto_funebre", ao=False)
    sheet = R("manifesto_funebre", 4, 8, 6, 10, True)
    p.box("foglio", (0.5, 2, 15.8), (15.5, 13.25, 16), sheet, "north east west up down", {"north": R("manifesto_funebre", 0, 0, 32, 24)})
    p.write()
    # the laurel of San Giuseppe on the door: a bunch of branches with their leaves, tied with a red ribbon, hanging at the height of the eyes
    p = Piece("alloro_porta", "alloro_porta", ao=False)
    leaves, stems, ribbon = R("alloro_porta", 0, 0, 16, 16, True), R("alloro_porta", 16, 0, 24, 16, True), R("alloro_porta", 24, 0, 32, 16, True)
    p.box("rami", (7.4, 1, 14.6), (8.6, 10, 15.8), stems, "north east west up down")
    for k, (x0, y0, x1, y1) in enumerate(((4, 2, 8, 6), (8, 3, 12, 7), (5, 6, 9, 10), (8.4, 7, 11.6, 11), (6, 9, 10, 13), (3.4, 4.6, 6, 7.4), (10.4, 5, 12.8, 8.4))):
        p.box("foglie_%d" % k, (x0, y0, 14.2 + k % 3 * 0.3), (x1, y1, 15.6), leaves, "north east west up down")
    p.box("nastro", (6.6, 9.6, 14), (9.4, 11, 16), ribbon, "north east west up down")
    p.box("fiocco_sx", (5, 10.2, 14.1), (6.6, 11.8, 15.2), ribbon, "north east west up down")
    p.box("fiocco_dx", (9.4, 10.2, 14.1), (11, 11.8, 15.2), ribbon, "north east west up down")
    p.write()
    # the plait of a hundred heads of red garlic of Nubia, hung by the door to dry; the yellow melon of Paceco in its net, that keeps till Christmas
    p = Piece("treccia_aglio", "campagna", ao=False)
    heads, leaves = R("campagna", 0, 0, 8, 16, True), R("campagna", 8, 0, 16, 16, True)
    p.box("treccia", (7.2, 1, 15.2), (8.8, 15, 16), leaves, "north east west up down")
    for k in range(9):
        y = 2 + k * 1.45
        side = -1 if k % 2 else 1
        x = 8 + side * 1.4
        p.box("testa_%d" % k, (x - 1.3, y, 13.6), (x + 1.3, y + 1.6, 15.6), heads, "north east west up down")
    p.write()
    p = Piece("melone_appeso", "campagna", ao=False)
    yellow, net = R("campagna", 16, 0, 28, 16, True), R("campagna", 28, 0, 32, 16, True)
    p.box("melone", (5, 2.4, 10.6), (11, 8.2, 15.4), yellow, "north east west up down")
    p.box("melone_largo", (4.2, 3.4, 11), (11.8, 7.2, 15), yellow, "north east west up down")
    p.box("melone_alto", (5.8, 1.6, 11.4), (10.2, 9, 14.6), yellow, "north east west up down")
    for k, x in enumerate((5.6, 8, 10.4)):
        p.box("filo_%d" % k, (x - 0.2, 2.2, 10.4), (x + 0.2, 8.6, 10.6), net, "north east west up down")
    p.box("rete", (7.6, 8.5, 12.4), (8.4, 15, 13.2), net, "north east west up down")
    p.write()
    p = Piece("targa_ottone", t, ao=False)
    brass = R(t, 0, 16, 20, 30)
    p.box("lastra", (4, 5, 15.5), (12, 10.6, 16), R(t, 2, 18, 18, 28, True), "north east west up down", {"north": brass})
    p.write()
    # the number of the house: the tile, and on it the digits in the places they have when they are one, two or three
    p = Piece("targa_civico", t, "cifre", ao=False)
    p.box("fondo", (5.8, 8.6, 15.5), (10.2, 12.1, 16), edge, "north east west up down", {"north": R(t, 20, 20, 30, 28)})
    for count in (1, 2, 3):
        for place in range(count):
            # the first digit is the one on the left of whoever reads, towards the east of a plaque that looks north
            x = 8 + 1.2 * ((count - 1) / 2.0 - place)
            for n in range(10):
                p.box("cifra_%d%d_%d" % (count, place, n), (x - 0.6, 9.5, 15.46), (x + 0.6, 11.3, 15.46), R("cifre", 8 * n, 0, 8 * n + 8, 12), "north")
    p.write()
    p = Piece("citofono", "citofono", ao=False)
    c = "citofono"
    p.box("placca", (6, 4.4, 15.3), (10, 12.4, 16), R(c, 0, 0, 16, 2, True), "north east west up down", {"north": R(c, 0, 0, 16, 32)})
    p.write()


# ------------------------------------------------------------------ along the pavements
def drinking_fountain():
    f = "fontanella"
    p = Piece("fontanella", f, ao=False)
    side, cap, brass, grating = R(f, 0, 0, 16, 32), R(f, 16, 0, 32, 16, True), R(f, 16, 16, 32, 24, True), R(f, 16, 24, 32, 32)
    p.box("base", (4, 0, 4.6), (12, 1.2, 12.6), cap, SIDES + " up")
    p.box("colonna", (5, 1.2, 5.6), (11, 16.2, 11.6), side, SIDES)
    p.box("cappello", (4.3, 16.2, 4.9), (11.7, 17.4, 12.3), cap, ALL)
    p.box("pomo", (6.6, 17.4, 7.2), (9.4, 18.8, 10), cap, SIDES + " up")
    p.box("cannella", (7.3, 10.8, 3), (8.7, 12, 5.6), brass, ALL)
    p.box("becco", (7.3, 9.8, 3), (8.7, 10.8, 4.2), brass, SIDES + " down")
    p.box("pulsante", (7.1, 13, 5), (8.9, 14.6, 5.6), brass, "north east west up down")
    p.box("vaschetta", (4, 0, 0.2), (12, 1, 4.6), cap, "north east west up", {"up": grating})
    p.write()


def letter_box():
    c = "cassetta_lettere"
    p = Piece("cassetta_lettere", c, S, ao=False)
    front, side = R(c, 0, 0, 16, 22), R(c, 16, 0, 32, 22)
    p.box("palo", (7.1, 0, 8), (8.9, 13, 9.8), DARK, SIDES)
    p.box("piede", (5.6, 0, 6.6), (10.4, 0.6, 11.4), DARK, SIDES + " up")
    p.box("cassetta", (4.4, 12.4, 5.2), (11.6, 22.4, 11), side, ALL, {"north": front})
    p.box("tettuccio", (4, 22.4, 4.4), (12, 23.2, 11.4), RED, ALL)
    p.write()


def bicycle_rack():
    p = Piece("rastrelliera", S, ao=False)
    for k, z in enumerate((4.4, 10.8)):
        p.box("barra_%d" % k, (0.6, 0, z), (31.4, 0.9, z + 0.9), ZINC, ALL)
    for k in range(4):
        x = 3.6 + 8 * k
        p.box("arco_%d_a" % k, (x, 0.9, 4.4), (x + 0.9, 11, 5.3), ZINC, SIDES)
        p.box("arco_%d_b" % k, (x, 0.9, 10.8), (x + 0.9, 11, 11.7), ZINC, SIDES)
        p.box("arco_%d_c" % k, (x, 11, 4.4), (x + 0.9, 11.9, 11.7), ZINC, ALL)
    p.write()


def skip():
    """The container of the glass, of the paper, of the plastic: a metre and a half, its lid, its wheels."""
    c = "cassonetto_verde"
    p = Piece("cassonetto", c, S, ao=False)
    front, lid, side = R(c, 0, 0, 32, 22), R(c, 32, 0, 64, 16), R(c, 32, 16, 64, 32)
    p.box("vasca", (4, 2, 2.4), (28, 15, 14), side, "north south east west down", {"north": front, "south": front})
    p.box("coperchio", (3.6, 15, 1.8), (28.4, 17, 14.6), lid, ALL)
    for k, (x, z) in enumerate(((5, 3.4), (25, 3.4), (5, 11), (25, 11))):
        p.box("ruota_%d" % k, (x, 0, z), (x + 2, 2, z + 2), RUBBER, SIDES + " down")
    for k, x in enumerate((3, 28)):
        p.box("maniglia_%d" % k, (x, 11, 5), (x + 1, 12.2, 11), ZINC, ALL)
    p.write()


def bin_at_the_door():
    c = "mastello_marrone"
    p = Piece("mastello", c, S, ao=False)
    p.box("secchio", (5.2, 0, 5.4), (10.8, 8, 10.4), R(c, 10, 0, 20, 14), SIDES, {"north": R(c, 0, 0, 10, 14)})
    p.box("coperchio", (4.8, 8, 4.8), (11.2, 9, 10.8), R(c, 20, 0, 32, 12), ALL)
    p.box("manico", (4.9, 4.4, 4.9), (11.1, 5.2, 5.3), DARK, "north up down east west")
    p.write()


def machines():
    c = "colonnine"
    p = Piece("parchimetro", c, S, ao=False)
    p.box("corpo", (5, 0, 5.6), (11, 22.4, 10.4), BLUE, ALL, {"north": R(c, 0, 0, 16, 32)})
    p.box("asta", (7.6, 22.4, 7.6), (8.4, 24.6, 8.4), ZINC, SIDES)
    p.box("pannello_solare", (4, 24.4, 5), (12, 25, 11.6), ZINC, ALL, {"up": SOLAR}, turn=("x", 18, (8, 24.6, 8)))
    p.write()
    p = Piece("colonnina_ricarica", c, S, ao=False)
    p.box("corpo", (4.8, 0, 5.4), (11.2, 22, 10.6), PALE, SIDES, {"north": R(c, 16, 0, 32, 32), "south": R(c, 16, 0, 32, 32)})
    p.box("luce", (4.7, 22, 5.3), (11.3, 23, 10.7), GREEN, ALL)
    p.box("cavo", (11.2, 5, 7.2), (12, 15, 8), RUBBER, ALL)
    p.box("spina", (11, 14.4, 6.8), (12.6, 17, 8.4), RUBBER, ALL)
    p.write()
    p = Piece("colonnina_sos", c, S, ao=False)
    p.box("corpo", (5.2, 0, 6), (10.8, 25, 10), ORANGE, SIDES, {"north": R(c, 32, 0, 48, 32), "south": R(c, 32, 0, 48, 32)})
    p.box("tettuccio", (4.6, 25, 5), (11.4, 26, 11), ENAMEL, ALL)
    p.write()
    p = Piece("defibrillatore", c, S, ao=False)
    p.box("teca", (4, 3, 12.8), (12, 11, 16), ENAMEL, "north east west up down", {"north": R(c, 48, 0, 64, 16)})
    p.box("lampada", (7, 11, 14), (9, 12, 16), GREEN, "north east west up")
    p.write()
    p = Piece("bacheca", c, S, ao=False)
    for k, x in enumerate((0, 14.6)):
        p.box("montante_%d" % k, (x, 0, 7.3), (x + 1.4, 27, 8.7), WOOD, SIDES + " up")
    p.box("pannello", (1.4, 11, 7.5), (14.6, 25, 8.5), WOOD, "north south up down", {"north": R(c, 0, 32, 32, 64), "south": R(c, 0, 32, 32, 64)})
    p.box("falda_nord", (-1, 26.6, 2.9), (17, 27.4, 8.2), WOOD, ALL, turn=("x", -24, (8, 27.2, 8)))
    p.box("falda_sud", (-1, 26.6, 7.8), (17, 27.4, 13.1), WOOD, ALL, turn=("x", 24, (8, 27.2, 8)))
    p.write()
    p = Piece("pietra_miliare", c, ao=False)
    stone = R(c, 32, 32, 48, 64)
    p.box("cippo", (4, 0, 5.8), (12, 13, 10.2), stone, SIDES)
    p.box("cima", (4.8, 13, 6), (11.2, 14.6, 10), R(c, 32, 32, 48, 48, True), SIDES + " up")
    p.write()
    p = Piece("meridiana", c, S, ao=False)
    p.box("quadrante", (1, 1, 15.2), (15, 15, 16), TUFA, "north east west up down", {"north": R(c, 48, 32, 64, 48)})
    p.box("gnomone", (7.8, 8, 11.8), (8.2, 12.4, 15.2), BLACK, ALL, turn=("x", 24, (8, 12.2, 15.2)))
    p.write()
    p = Piece("dissuasore", S, ao=False)
    for k, (r, y0, y1) in enumerate(((5.2, 0, 2), (4.6, 2, 5), (3, 5, 6.8))):
        p.box("anello_%d" % k, (8 - r, y0, 8 - r), (8 + r, y1, 8 + r), CONCRETE, SIDES + " up")
    p.write()


def level_crossing():
    """The gate of the railway, raised; the cross of Sant'Andrea and the lamp of who must stop."""
    t = "livello"
    p = Piece("passaggio_livello", t, S, ao=False)
    p.box("piede", (4, 0, 5.4), (9.2, 1, 10.6), CONCRETE, SIDES + " up")
    p.box("palo", (5.8, 1, 7.2), (7.4, 38, 8.8), ZINC, SIDES + " up")
    for k, angle in enumerate((45, -45)):
        p.box("croce_%d" % k, (-2.4, 32.4, 6.6 - 0.2 * k), (15.6, 35.8, 6.8 - 0.2 * k), R(t, 0, 0, 32, 8), "north south", turn=("z", angle, (6.6, 34.1, 6.8)))
    p.box("lampada", (2.6, 21, 6.4), (10.6, 29, 7.2), BLACK, "north south east west up down", {"north": R(t, 8, 24, 24, 40)})
    p.box("cassa", (11, 0, 5.2), (15.6, 13, 10.8), YELLOW, SIDES + " up")
    p.box("contrappeso", (12, 9, 3.4), (14.6, 12.6, 5.2), DARK, ALL)
    for k in range(4):
        p.box("sbarra_%d" % k, (12.8, 13 + 15 * k, 4), (13.8, 28 + 15 * k, 5), R(t, 0, 8, 8, 56), SIDES + (" up" if k == 3 else ""))
    p.write()


def plants():
    g = "verde_vasi"
    tufa, clay, earth = R(g, 48, 0, 64, 16), R(g, 48, 16, 64, 32), R(g, 32, 0, 48, 16)
    p = Piece("fioriera", g, ao=False)
    p.box("vasca", (0.6, 0, 0.6), (15.4, 9.6, 15.4), tufa, SIDES)
    p.box("bordo", (0, 9.6, 0), (16, 11, 16), R(g, 48, 0, 64, 16, True), ALL, {"up": earth})
    for k, angle in enumerate((45, -45)):
        p.box("oleandro_%d" % k, (-1.6, 10.6, 8), (17.6, 29.8, 8), R(g, 0.4, 0.4, 31.6, 31.6), "north south", turn=("y", angle, (8, 10, 8)))
    p.write()
    # the round bowls of grey stone along the Corso: a foot, a belly, a lip, and what the shopkeeper has planted in it
    grey, rough = R(S, 48, 48, 64, 64, True), tile(0, 3)
    p = Piece("fioriera_tonda", S, g, ao=False)
    for k, turn in enumerate((None, ("y", 45, (8, 0, 8)))):
        p.box("piede_%d" % k, (4.6, 0, 4.6), (11.4, 1.6, 11.4), rough, SIDES, turn=turn)
        p.box("ventre_%d" % k, (3, 1.6, 3), (13, 4.4, 13), rough, SIDES + " down", turn=turn)
        p.box("corpo_%d" % k, (2, 4.4, 2), (14, 8.4, 14), rough, SIDES + " down", turn=turn)
        p.box("labbro_%d" % k, (1.4, 8.4, 1.4), (14.6, 10, 14.6), rough, SIDES + " up down", {"up": rough}, turn=turn)
        p.box("terra_%d" % k, (2.6, 10.05 + 0.05 * k, 2.6), (13.4, 10.05 + 0.05 * k, 13.4), earth, "up", turn=turn)
    for k, angle in enumerate((45, -45)):
        p.box("pianta_%d" % k, (1, 10, 8), (15, 24, 8), R(g, 0.4, 0.4, 31.6, 31.6), "north south", turn=("y", angle, (8, 10, 8)))
    p.write()
    p = Piece("palma_vaso", g, ao=False)
    p.box("vaso", (4, 0, 4), (12, 8.6, 12), clay, SIDES, {"north": clay})
    p.box("orlo", (3.4, 8.6, 3.4), (12.6, 10, 12.6), R(g, 48, 16, 64, 20, True), ALL, {"up": earth})
    p.box("tronco", (6.8, 10, 6.8), (9.2, 17, 9.2), R(g, 34, 2, 46, 14), SIDES)
    for k, angle in enumerate((45, -45, 0)):
        p.box("fronde_%d" % k, (-5, 14.6, 8), (21, 40, 8), R(g, 0, 32, 32, 64), "north south", turn=("y", angle + 12, (8, 14, 8)) if angle else None)
    p.write()
    p = Piece("vaso_basilico", g, ao=False)
    p.box("vaso", (5.6, 0, 5.6), (10.4, 4.2, 10.4), clay, SIDES)
    p.box("orlo", (5.3, 4.2, 5.3), (10.7, 5, 10.7), R(g, 48, 16, 64, 20, True), ALL, {"up": earth})
    for k, angle in enumerate((45, -45)):
        p.box("foglie_%d" % k, (3.4, 4.6, 8), (12.6, 13.8, 8), R(g, 32.4, 16.4, 47.6, 31.6), "north south", turn=("y", angle, (8, 4, 8)))
    p.write()


def stone_bench():
    """Two metres of tufa on two blocks of it, its front edge worn round by a century of people who looked at the sea (E-07)."""
    p = Piece("panchina_pietra", S, ao=False)
    for k, x in enumerate((2.4, 23.6)):
        p.box("sostegno_%d" % k, (x, 0, 4.4), (x + 6, 5.6, 12), TUFA, SIDES)
        p.box("zoccolo_%d" % k, (x - 0.6, 0, 3.8), (x + 6.6, 1, 12.6), TUFA, SIDES + " up")
    for k in range(2):
        p.box("seduta_%d" % k, (16 * k + (0.4 if k == 0 else 0), 5.6, 3.4), (16 * k + (16 if k == 0 else 15.6), 8, 13), TUFA, ALL)
    p.box("bordo", (0.8, 6.2, 2.9), (31.2, 7.6, 3.4), TUFA, "north east west up down")
    p.write()


def seafront_parapet():
    """The parapet of the Lungomare Dante Alighieri, from photographs: a pillar of light stone with its cap every three metres and two pipes between them, on a low kerb."""
    p = Piece("balaustra_lungomare", S, ao=False)
    p.box("pilastro_base", (2.6, 0, 2.6), (13.4, 2, 13.4), CAST, SIDES + " up")
    p.box("pilastro_fusto", (3.4, 2, 3.4), (12.6, 14, 12.6), CAST, SIDES)
    p.box("pilastro_cappello", (2.4, 14, 2.4), (13.6, 16, 13.6), CAST, ALL)
    p.box("tubo_cordolo", (5, 0, 0), (11, 2.2, 8), CAST, "east west up north")
    for k, y in enumerate((6.4, 11.4)):
        p.box("tubo_%d" % k, (7.2, y, 0), (8.8, y + 1.6, 8.8), ZINC, "east west up down")
    p.write()


def doorsteps():
    t = "soglia"
    stone, lamp = R(t, 20, 0, 36, 16, True), R(t, 36, 0, 44, 8)
    p = Piece("edicola_votiva", t, ao=False)
    p.box("davanzale", (1.4, 0.6, 11.4), (14.6, 2, 16), stone, "north east west up down")
    p.box("nicchia", (3, 2, 15.7), (13, 16, 15.7), R(t, 0, 0, 20, 28), "north")
    for side, x in (("ovest", 1.8), ("est", 13)):
        p.box("pilastro_" + side, (x, 2, 13), (x + 1.2, 16, 16), stone, "north east west")
    p.box("architrave", (1.2, 16, 12.4), (14.8, 17.4, 16), stone, "north east west up down")
    p.box("frontone", (4, 17.4, 13), (12, 19.4, 16), stone, "north east west up")
    p.box("lumino", (7.1, 2, 12.6), (8.9, 4.4, 14.4), lamp, SIDES + " up")
    p.box("fiori_sinistra", (3.2, 2, 13.6), (6.6, 6, 13.6), R(t, 46, 0, 62, 14), "north south")
    p.box("fiori_destra", (9.4, 2, 13.6), (12.8, 6, 13.6), R(t, 46, 0, 62, 14), "north south", flip="north south")
    p.write()
    p = Piece("zerbino", t, ao=False)
    p.box("stuoia", (1.6, 0, 5), (14.4, 0.6, 14), R(t, 36, 16, 64, 32), SIDES + " up", {s: R(t, 36, 30, 64, 32) for s in SIDES.split()})
    p.write()
    p = Piece("lenzuolo", t, ao=False)
    sheet = R(t, 0, 32, 32, 64)
    p.box("telo", (0.4, -9, 15.2), (15.6, 15.6, 15.2), sheet, "north south")
    p.box("piega", (0.4, 15.6, 15.2), (15.6, 15.6, 16), R(t, 0, 32, 32, 34), "up down")
    p.write()


def playground():
    g = "giochi"
    steel, blue, boards, chain = R(g, 0, 0, 16, 48), R(g, 16, 0, 32, 16, True), R(g, 32, 0, 48, 16, True), R(g, 48, 0, 64, 16)
    p = Piece("scivolo", g, ao=False)
    for k, x in enumerate((3, 12)):
        p.box("montante_%d" % k, (x, 0, 13), (x + 1, 28, 14), blue, SIDES + " up")
        p.box("montante_avanti_%d" % k, (x, 0, 4), (x + 1, 28, 5), blue, SIDES + " up")
        p.box("corrimano_%d" % k, (x, 27, 5), (x + 1, 28, 13), blue, "east west up down")
    for k in range(5):
        p.box("gradino_%d" % k, (4, 3 + 3.6 * k, 13.2), (12, 3.8 + 3.6 * k, 13.8), boards, ALL)
    p.box("pedana", (3, 19.4, 4), (13, 20.4, 14), boards, ALL)
    # the chute goes down towards whoever looks at it, in two lengths
    for k in range(2):
        z1 = 4.4 - 20.4 * k
        p.box("piano_%d_p%d" % (k, k + 1), (3.6, 19, z1 - 20.4), (12.4, 19.6, z1), steel, ALL, {"up": R(g, 0, 24 * k, 16, 24 * k + 24)}, turn=("x", -25, (8, 19.6, 4.4)))
        for j, x in enumerate((3, 12.4)):
            p.box("sponda_%d%d_p%d" % (k, j, k + 1), (x, 19, z1 - 20.4), (x + 0.6, 21.4, z1), R(g, 0, 0, 2, 16, True), ALL, turn=("x", -25, (8, 19.6, 4.4)))
    p.write()
    p = Piece("altalena", g, ao=False)
    for k, x in enumerate((1.4, 45.4)):
        for j, tilt in enumerate((-14, 14)):
            p.box("gamba_%d%d_bassa" % (k, j), (x, -1.4, 7.4), (x + 1.2, 18, 8.6), blue, SIDES, turn=("x", tilt, (x, 37, 8)))
            p.box("gamba_%d%d_alta" % (k, j), (x, 18, 7.4), (x + 1.2, 37, 8.6), blue, SIDES + " up", turn=("x", tilt, (x, 37, 8)))
    for k in range(3):
        p.box("trave_%d" % k, (1.4 + 15.1 * k, 36, 7.3), (16.5 + 15.1 * k, 37.4, 8.7), blue, ALL)
    for k, x in enumerate((10, 28)):
        p.box("sedile_%d" % k, (x, 7, 6), (x + 8, 7.8, 10), boards, ALL)
        for j, dx in enumerate((0.6, 7)):
            for h, (y0, y1) in enumerate(((7.8, 22), (22, 36))):
                p.box("catena_%d%d%d" % (k, j, h), (x + dx - 0.4, y0, 8), (x + dx + 0.8, y1, 8), R(g, 48, 0, 52, 16), "north south")
                p.box("catena_%d%d%d_lato" % (k, j, h), (x + dx + 0.2, y0, 7.4), (x + dx + 0.2, y1, 8.6), R(g, 48, 0, 52, 16), "east west")
    p.write()
    p = Piece("dondolo", g, ao=False)
    tuna, spring = R(g, 16.4, 16.4, 47.6, 39.6), R(g, 48.4, 16.4, 63.6, 31.6)
    p.box("piastra", (5, 0, 5), (11, 0.6, 11), R(g, 2, 2, 14, 14, True), SIDES + " up")
    for k, angle in enumerate((0, 90)):
        p.box("molla_%d" % k, (5.6, 0.6, 8), (10.4, 6, 8), spring, "north south", turn=("y", angle, (8, 0, 8)) if angle else None)
    for k, x in enumerate((6.9, 9.1)):
        p.box("tonno_%d" % k, (x, 5, -1), (x, 17.4, 15.6), tuna, "east west", flip="west")
    p.box("corpo", (6.9, 8, 2.4), (9.1, 14.6, 12), R(g, 18, 2, 30, 14, True), ALL)
    p.box("sella", (6, 14.6, 6), (10, 15.4, 10.4), boards, ALL)
    p.box("maniglia", (4.6, 14, 3.4), (11.4, 14.9, 4.3), boards, ALL)
    p.box("pedali", (4.4, 7, 5.6), (11.6, 7.9, 6.9), boards, ALL)
    p.write()


if __name__ == "__main__":
    shutil.rmtree(draft.OUT, ignore_errors=True)
    road_sign()
    town_sign()
    traffic_light()
    traffic_light_arm()
    street_lamp()
    high_mast()
    bracket_lantern()
    flower_bed()
    bus_stop()
    light_box()
    painted_board()
    flag()
    plaques()
    drinking_fountain()
    letter_box()
    bicycle_rack()
    skip()
    bin_at_the_door()
    machines()
    level_crossing()
    plants()
    stone_bench()
    seafront_parapet()
    doorsteps()
    playground()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
