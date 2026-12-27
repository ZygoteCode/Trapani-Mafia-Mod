#!/usr/bin/env python3
"""
What is written on the hospitals (phase 27 [OS-14, OS-15, OS-16]): the name of each over its door, the red board of the emergency room, the boards in the halls with what is on which floor, the plate of
each ward, the marble that says who the hospital of Marsala is named after, the road signs, the boards of the family doctor, of the out-of-hours doctor, of the clinics. The names are those of the
hospitals, the floors those of ospedali.json; no emblem, no maker.

    python tools/gen_sanita_fuori.py                    draws the textures and writes the drafts (.../block/sanita_fuori)
    python tools/blockbench_mcp.py porta sanita_fuori   takes them through the MCP: project, checks, exports
"""
import json
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, ROOT, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, NARROW, font, middle
from gen_rifatti import shade
from gen_vendere import lettering

NOMI, TAB, REP, MET = "sanita_nomi", "sanita_tabelle", "sanita_reparti", "sanita_metallo"
K, T = 3, 4
OSPEDALI = (("sant_antonio_abate", "OSPEDALE SANT'ANTONIO ABATE", "Sant'Antonio Abate"), ("paolo_borsellino", "OSPEDALE PAOLO BORSELLINO", "Paolo Borsellino"), ("abele_ajello", "OSPEDALE ABELE AJELLO", "Abele Ajello"),
            ("vittorio_emanuele", "OSPEDALE VITTORIO EMANUELE II", "Vittorio Emanuele II"), ("santo_spirito", "OSPEDALE S. VITO E SANTO SPIRITO", "San Vito e Santo Spirito"),
            ("vittorio_emanuele_iii", "OSPEDALE VITTORIO EMANUELE III", "Vittorio Emanuele III"), ("bernardo_nagar", "OSPEDALE BERNARDO NAGAR", "Bernardo Nagar"))
# the wards: the words of their plates, how the boards of the halls call them, the colour of their band
REPARTI = {"medicina": ("MEDICINA", "Medicina", "#2E6FB4"), "chirurgia": ("CHIRURGIA", "Chirurgia", "#1E7A5A"), "ortopedia": ("ORTOPEDIA", "Ortopedia", "#5A4A9A"), "cardiologia": ("CARDIOLOGIA", "Cardiologia", "#C8362E"),
           "neurologia": ("NEUROLOGIA", "Neurologia", "#7A5AA0"), "ostetricia": ("OSTETRICIA", "Ostetricia e nido", "#D88AA6"), "pediatria": ("PEDIATRIA", "Pediatria", "#E8A23A"), "rianimazione": ("RIANIMAZIONE", "Rianimazione", "#8A2E2E"),
           "dialisi": ("DIALISI", "Dialisi", "#2E8A9A"), "oncologia": ("DAY HOSPITAL", "Day hospital", "#6A8A3A"), "comunita": ("OSPEDALE DI COMUNITÀ", "Ospedale di comunità", "#3E8A5A"),
           "riabilitazione": ("RIABILITAZIONE", "Riabilitazione", "#C77A1E"), "oculistica": ("OCULISTICA", "Oculistica", "#3A6A9A"), "otorino": ("OTORINO", "Otorino", "#8A6A3A"), "infettive": ("MALATTIE INFETTIVE", "Malattie infettive", "#A08A2E"),
           "blocco": ("BLOCCO OPERATORIO", "Blocco operatorio", "#1E7A5A"), "direzione": ("DIREZIONE", "Direzione", "#4A5560"), "ambulatori": ("AMBULATORI", "Ambulatori", "#2E8A6A"),
           "geriatria": ("GERIATRIA", "Geriatria", "#8A5A7A"), "lungodegenza": ("LUNGODEGENZA", "Lungodegenza", "#5A7A9A"), "urologia": ("UROLOGIA", "Urologia", "#2A6A7A"), "ginecologia": ("GINECOLOGIA", "Ginecologia", "#B86A9A"),
           "cardiologia_riabilitativa": ("CARDIOLOGIA RIABILITATIVA", "Cardiologia riabilitativa", "#C8562E"), "chirurgia_giorno": ("CHIRURGIA DI GIORNO", "Chirurgia di giorno", "#2E8A5A"), "pneumologia": ("PNEUMOLOGIA", "Pneumologia", "#4A8AB4"),
           "radioterapia": ("RADIOTERAPIA", "Radioterapia", "#5A4E9A")}
# where the emergencies are looked after by a territorial post and not by an emergency department
PTE = ("vittorio_emanuele_iii",)
SERVIZI = (("insegna_guardia_medica", "GUARDIA MEDICA", "#1E5A8A"), ("insegna_consultorio", "CONSULTORIO", "#B0567A"), ("insegna_serd", "SERVIZIO DIPENDENZE", "#3E7A5A"))


def sheets():
    s = Sheet(32, 16, 9400)
    for y in range(16):
        for x in range(16):
            s.px(x, y, shade(hexc("#C4CBCF"), 0.95 + 0.08 * ((x * 5 + y // 5) % 3) / 2))
            s.px(16 + x, y, shade(hexc("#EDEFEA"), 0.98 + 0.04 * ((x * 3 + y * 7) % 5) / 4))
    s.save(MET)

    rows = len(OSPEDALI)
    s = Sheet(96 * K, (16 * rows + 64) * K, 9401)
    for n, (_, words, _) in enumerate(OSPEDALI):
        def name(d, w, h, words=words):
            d.rectangle((0, 0, w, h), fill="#F4F5F1")
            d.rectangle((0, h * 0.86, w, h), fill="#2E6FB4")
            middle(d, (w * 0.02, 0, w * 0.98, h * 0.86), words, BOLD if len(words) < 29 else NARROW, 158 if len(words) < 24 else 120 if len(words) < 29 else 136, "#1C3F6E")
        lettering(s, 0, 16 * n * K, 96 * K, 14 * K, name)
    y = 16 * rows * K

    def pronto(d, w, h):
        d.rectangle((0, 0, w, h), fill="#C8281E")
        d.rectangle((0, 0, w, h * 0.06), fill="#FFFFFF"), d.rectangle((0, h * 0.94, w, h), fill="#FFFFFF")
        middle(d, (0, 0, w, h), "PRONTO SOCCORSO", BOLD, 172, "#FFFFFF")
    lettering(s, 0, y, 80 * K, 14 * K, pronto)

    def post(d, w, h):  # the same red, but it says what it is
        d.rectangle((0, 0, w, h), fill="#C8281E")
        d.rectangle((0, 0, w, h * 0.06), fill="#FFFFFF"), d.rectangle((0, h * 0.94, w, h), fill="#FFFFFF")
        middle(d, (0, 0, w * 0.27, h), "PTE", BOLD, 172, "#FFFFFF"), d.rectangle((w * 0.28, h * 0.2, w * 0.285, h * 0.8), fill="#FFFFFF")
        middle(d, (w * 0.29, h * 0.08, w * 0.99, h * 0.52), "PRESIDIO TERRITORIALE", BOLD, 80, "#FFFFFF"), middle(d, (w * 0.29, h * 0.47, w * 0.99, h * 0.92), "DI EMERGENZA", BOLD, 80, "#FFFFFF")
    lettering(s, 0, y + 48 * K, 80 * K, 14 * K, post)

    def doctor(d, w, h):
        d.rectangle((0, 0, w, h), fill="#F6F6F0")
        d.rectangle((0, 0, w, h * 0.08), fill="#2E8A6A"), d.rectangle((0, h * 0.92, w, h), fill="#2E8A6A")
        middle(d, (0, h * 0.08, w, h * 0.52), "STUDIO MEDICO", BOLD, 80, "#22423A")
        middle(d, (0, h * 0.5, w, h * 0.9), "medico di famiglia", NARROW, 66, "#4A5A54")
    lettering(s, 0, y + 16 * K, 32 * K, 14 * K, doctor)
    for n, (_, words, colour) in enumerate(SERVIZI):
        def service(d, w, h, words=words, colour=colour):
            d.rectangle((0, 0, w, h), fill=colour)
            d.rectangle((w * 0.01, h * 0.05, w * 0.99, h * 0.95), outline="#FFFFFF", width=10)
            middle(d, (0, 0, w, h), words, BOLD if len(words) < 16 else NARROW, 120 if len(words) < 16 else 112, "#FFFFFF")
        lettering(s, (32 if n < 1 else 48 * (n - 1)) * K, y + (16 if n < 1 else 32) * K, 48 * K, 14 * K, service)
    s.save(NOMI)

    bodies = {c["presidio"]: c for c in json.load(open(os.path.join(ROOT, "src/features/world/main/resources/data/trapani_mafia/city/ospedali.json"), encoding="utf-8"))["corpi"]}
    s = Sheet(144 * T, 128 * T, 9402)
    for n, (key, _, title) in enumerate(OSPEDALI):
        # a ward where nobody sleeps says so: one goes there with an appointment
        floors = [["Pronto soccorso" if f == "pronto" and key not in PTE else "Emergenza (PTE)" if f == "pronto" else REPARTI[f][1] + (" (amb.)" if f in bodies[key].get("diurni", ()) else "") for f in floor if f != "servizi"] for floor in bodies[key]["piani"]]

        def board(d, w, h, floors=floors, title=title):
            d.rectangle((0, 0, w, h), fill="#24507E"), d.rectangle((0, 0, w, h * 0.13), fill="#1A3C60")
            middle(d, (0, 0, w, h * 0.13), title.upper(), BOLD, 92, "#FFFFFF")
            many = len(floors)
            step = min(0.16, 0.84 / many)
            for k in range(many):
                y = h * (0.15 + step * (many - 1 - k))
                words = floors[k] + (["CUP", "Radiologia", "Prelievi", "Bar"] if k == 0 else [])
                d.rectangle((w * 0.03, y, w * 0.12, y + h * step * 0.84), fill="#F2C53A")
                middle(d, (w * 0.03, y, w * 0.12, y + h * step * 0.84), "T" if k == 0 else str(k), BOLD, min(86, int(h * step * 0.72)), "#22303E")
                line = "  ·  ".join(words)
                size = min(80, int(h * step * 0.66), int(80 * 42 / max(42, len(line))))
                d.text((w * 0.15, y + h * step * 0.42), line, fill="#FFFFFF", font=font(NARROW, size), anchor="lm")
        lettering(s, 48 * (n % 3) * T, 32 * (n // 3) * T, 48 * T, 32 * T, board)

    def marble(d, w, h):
        d.rectangle((0, 0, w, h), fill="#ECE9E2")
        for k in range(9):  # veins
            x = w * (0.05 + 0.12 * k)
            d.line((x, 0, x + w * 0.05, h * 0.4, x - w * 0.02, h * 0.7, x + w * 0.04, h), fill="#DDD8CE", width=6)
        d.rectangle((w * 0.02, h * 0.03, w * 0.98, h * 0.97), outline="#B9A77C", width=9)
        for k, line in enumerate(("Il nome di questo ospedale", "ricorda il magistrato", "PAOLO BORSELLINO", "che lavorò a Marsala", "e fu ucciso nel 1992")):
            middle(d, (0, h * (0.09 + 0.165 * k), w, h * (0.25 + 0.165 * k)), line, BOLD if k == 2 else NARROW, 122 if k == 2 else 100, "#3A342A")
    lettering(s, 48 * T, 64 * T, 48 * T, 32 * T, marble)

    def arrow(d, w, h):  # the red board on the road
        d.rectangle((0, 0, w, h), fill="#C8281E"), d.rectangle((w * 0.02, h * 0.03, w * 0.98, h * 0.97), outline="#FFFFFF", width=14)
        middle(d, (0, h * 0.06, w * 0.78, h * 0.5), "PRONTO", BOLD, 130, "#FFFFFF"), middle(d, (0, h * 0.48, w * 0.78, h * 0.92), "SOCCORSO", BOLD, 116, "#FFFFFF")
        x, y = w * 0.87, h * 0.5
        d.polygon(((x - 50, y - 26), (x, y - 26), (x, y - 80), (x + 70, y), (x, y + 80), (x, y + 26), (x - 50, y + 26)), fill="#FFFFFF")
    lettering(s, 96 * T, 64 * T, 32 * T, 16 * T, arrow)

    def letter(d, w, h):  # the blue sign with its H
        d.rectangle((0, 0, w, h), fill="#1E56A8"), d.rectangle((w * 0.04, h * 0.04, w * 0.96, h * 0.96), outline="#FFFFFF", width=16)
        middle(d, (0, 0, w, h * 0.98), "H", BOLD, 400, "#FFFFFF")
    lettering(s, 128 * T, 64 * T, 16 * T, 16 * T, letter)

    def ways(d, w, h):  # the tall one by the drive
        d.rectangle((0, 0, w, h), fill="#1C3F6E"), d.rectangle((0, 0, w, h * 0.2), fill="#2E6FB4")
        middle(d, (0, 0, w, h * 0.2), "OSPEDALE", BOLD, 88, "#FFFFFF")
        for k, (words, mark) in enumerate((("Pronto", "red"), ("soccorso", "red"), ("Ingresso", ""), ("CUP", ""), ("Reparti", ""), ("Parcheggio", ""))):
            y = h * (0.24 + 0.12 * k)
            if mark:
                d.rectangle((w * 0.04, y, w * 0.96, y + h * 0.115), fill="#C8281E")
            middle(d, (0, y, w, y + h * 0.11), words, NARROW, 86, "#FFFFFF")
    lettering(s, 0, 96 * T, 16 * T, 32 * T, ways)

    def works(d, w, h):  # the board of a building site: what is being built, the lines nobody has filled in yet
        d.rectangle((0, 0, w, h), fill="#F2F1EA"), d.rectangle((0, 0, w, h * 0.2), fill="#F0B428")
        for k in range(-2, 12):  # the stripes over it
            d.polygon(((w * k / 10, h * 0.2), (w * (k + 0.5) / 10, h * 0.2), (w * (k + 1.1) / 10, h * 0.14), (w * (k + 0.6) / 10, h * 0.14)), fill="#2A2A2A")
        middle(d, (0, 0, w, h * 0.14), "LAVORI IN CORSO", BOLD, 92, "#2A2A2A")
        middle(d, (0, h * 0.23, w, h * 0.37), "PADIGLIONE", BOLD, 112, "#1C3F6E"), middle(d, (0, h * 0.36, w, h * 0.5), "EMERGENZE", BOLD, 112, "#1C3F6E")
        for k, words in enumerate(("Inizio lavori", "Fine lavori", "Variante n.")):
            y = h * (0.57 + 0.13 * k)
            d.text((w * 0.06, y), words, fill="#3A4048", font=font(NARROW, 58), anchor="lm")
            d.line((w * 0.44, y + 22, w * 0.94, y + 22), fill="#8A9098", width=5)
        d.line((w * 0.5, h * 0.68, w * 0.62, h * 0.72, w * 0.72, h * 0.67, w * 0.86, h * 0.73), fill="#4A5A9A", width=7)  # something was written, and crossed out
        d.line((w * 0.46, h * 0.7, w * 0.92, h * 0.7), fill="#B03A2A", width=7)
    lettering(s, 16 * T, 96 * T, 32 * T, 32 * T, works)

    def books(d, w, h):  # two rows of spines
        import random
        rng = random.Random(27)
        d.rectangle((0, 0, w, h), fill="#4A3424")
        for row in range(2):
            x = w * 0.02
            while x < w * 0.95:
                wide, tall = w * rng.uniform(0.045, 0.085), h * rng.uniform(0.34, 0.43)
                colour = rng.choice(("#A33A2B", "#2E6FB4", "#E0C060", "#3E7A5A", "#7A4A8A", "#D8D2C0", "#C77A1E", "#38506A"))
                base = h * (0.48 + 0.5 * row)
                d.rectangle((x, base - tall, x + wide - 3, base), fill=colour), d.rectangle((x, base - tall * 0.8, x + wide - 3, base - tall * 0.7), fill="#F2E8C8")
                x += wide
            d.rectangle((0, h * (0.48 + 0.5 * row), w, h * (0.5 + 0.5 * row)), fill="#8A6A48")
    lettering(s, 48 * T, 96 * T, 16 * T, 16 * T, books)
    s.save(TAB)

    s = Sheet(96 * K, 96 * K, 9403)
    for n, (_, (words, _, colour)) in enumerate(REPARTI.items()):
        def ward(d, w, h, words=words, colour=colour):
            d.rectangle((0, 0, w, h), fill=colour), d.rectangle((0, 0, w, h * 0.08), fill="#FFFFFF"), d.rectangle((0, h * 0.92, w, h), fill="#FFFFFF")
            middle(d, (0, 0, w, h), words, BOLD if len(words) < 13 else NARROW, 96 if len(words) < 11 else 84 if len(words) < 13 else 82 if len(words) < 18 else 70 if len(words) < 22 else 56, "#FFFFFF")
        lettering(s, 32 * (n % 3) * K, 10 * (n // 3) * K, 32 * K, 9 * K, ward)
    s.save(REP)


draft.SIZES.update({NOMI: (96 * K, (16 * len(OSPEDALI) + 64) * K), TAB: (144 * T, 128 * T), REP: (96 * K, 96 * K), MET: (32, 16)})
STEEL, PALE = R(MET, 0, 0, 16, 16), R(MET, 16, 0, 32, 16)
nome = lambda x0, y0, x1, y1: R(NOMI, x0 * K, y0 * K, x1 * K, y1 * K)  # noqa: E731
tab = lambda x0, y0, x1, y1: R(TAB, x0 * T, y0 * T, x1 * T, y1 * T)  # noqa: E731


def panel(name, wide, high, face, sheet, y0=1.0, depth=1.5):
    """A board on a wall, so many blocks wide: the words look to the street. A long one is of pieces two blocks long: a block of the game reaches no farther."""
    p = Piece(name, sheet, MET, ao=False)
    if wide <= 3:
        p.box("cassonetto", (0.3, y0, 16 - depth), (16 * wide - 0.3, y0 + high, 15.9), STEEL, "south east west up down north", {"north": face})
    else:
        u0, v0, u1, v1 = face.box
        for k in range(0, wide, 2):
            a, b = 16 * k, 16 * min(wide, k + 2)
            # the words run from the left of who reads them: from the last block to the first
            left, right = u0 + (u1 - u0) * (16 * wide - b) / (16 * wide), u0 + (u1 - u0) * (16 * wide - a) / (16 * wide)
            sides = "south up down north" + (" west" if k == 0 else "") + (" east" if b == 16 * wide else "")
            p.box("cassonetto_%d" % (k // 2), (a + (0.3 if k == 0 else 0), y0, 16 - depth), (b - (0.3 if b == 16 * wide else 0), y0 + high, 15.9), STEEL, sides, {"north": R(face.texture, round(left), v0, round(right), v1)})
    p.write()


def pieces():
    for n, (key, _, _) in enumerate(OSPEDALI):
        panel("insegna_osp_" + key, 6, 14, nome(0, 16 * n, 96, 16 * n + 14), NOMI)
        panel("tabella_" + key, 3, 31.4, tab(48 * (n % 3), 32 * (n // 3), 48 * (n % 3) + 48, 32 * (n // 3) + 32), TAB, 0.3, 0.9)
    y = 16 * len(OSPEDALI)
    panel("insegna_pronto", 5, 14, nome(0, y, 80, y + 14), NOMI, 1, 2.4)
    panel("insegna_pte", 5, 14, nome(0, y + 48, 80, y + 62), NOMI, 1, 2.4)
    panel("insegna_medico", 2, 14, nome(0, y + 16, 32, y + 30), NOMI)
    for n, (key, _, _) in enumerate(SERVIZI):
        x, row = (32, y + 16) if n < 1 else (48 * (n - 1), y + 32)
        panel(key, 3, 14, nome(x, row, x + 48, row + 14), NOMI)
    for n, key in enumerate(REPARTI):
        x, row = 32 * (n % 3), 10 * (n // 3)
        panel("targa_rep_" + key, 2, 9, R(REP, x * K, row * K, (x + 32) * K, (row + 9) * K), REP, 3.5, 0.8)
    panel("targa_borsellino", 3, 31.4, tab(48, 64, 96, 96), TAB, 0.3, 0.9)
    p = Piece("cartello_pronto", TAB, MET, ao=False)
    for k, x in enumerate((3, 28)):
        p.box("palo_%d" % k, (x, 0, 7.4), (x + 1.2, 31, 8.6), STEEL, ALL)
    p.box("pannello", (0.4, 16, 6.6), (31.6, 31.6, 7.4), STEEL, "south east west up down north", {"north": tab(96, 64, 128, 80)})
    p.write()
    p = Piece("cartello_h", TAB, MET, ao=False)
    p.box("palo", (7.3, 0, 7.6), (8.7, 31, 9), STEEL, ALL), p.box("pannello", (0.6, 16.4, 6.8), (15.4, 31.2, 7.6), STEEL, "south east west up down north", {"north": tab(128, 64, 144, 80)})
    p.write()
    p = Piece("tabella_cantiere_osp", TAB, MET, ao=False)
    for k, x in enumerate((3, 28)):
        p.box("palo_%d" % k, (x, 0, 7.4), (x + 1.2, 31, 8.6), STEEL, ALL)
    p.box("pannello", (0.4, 7, 6.6), (31.6, 31.6, 7.4), STEEL, "south east west up down north", {"north": tab(16, 96, 48, 128)})
    p.write()
    # the trolley of books of who keeps people company (phase 27 [OS-13])
    p = Piece("carrello_libri", TAB, MET, ao=False)
    for k, (x, z) in enumerate(((1.2, 3.2), (13.8, 3.2), (1.2, 11.8), (13.8, 11.8))):
        p.box("ruota_%d" % k, (x, 0, z), (x + 1, 1.6, z + 1), R(MET, 0, 0, 4, 4), ALL)
        p.box("montante_%d" % k, (x, 1.6, z), (x + 1, 15.4, z + 1), STEEL, ALL)
    p.box("piano_basso", (1, 2, 3), (15, 2.8, 13), PALE, ALL), p.box("piano_alto", (1, 8.6, 3), (15, 9.4, 13), PALE, ALL)
    p.box("libri_bassi", (2.4, 2.8, 4.4), (13.6, 7.8, 11.6), R(TAB, 48 * T, 104 * T, 64 * T, 112 * T), "north south east west"), p.box("libri_alti", (2.4, 9.4, 4.4), (13.6, 14.4, 11.6), R(TAB, 48 * T, 96 * T, 64 * T, 104 * T), "north south east west")
    p.box("dorsi_bassi", (2.42, 2.82, 4.42), (13.58, 7.6, 11.58), PALE, "up"), p.box("dorsi_alti", (2.42, 9.42, 4.42), (13.58, 14.2, 11.58), PALE, "up")
    p.box("maniglia", (0.2, 14.4, 3), (1.2, 15.4, 13), STEEL, ALL)
    p.write()
    p = Piece("totem_ospedale", TAB, MET, ao=False)
    p.box("piede", (1, 0, 5.4), (15, 1.4, 10.6), STEEL, ALL), p.box("colonna", (0.8, 1.4, 6.4), (15.2, 31.2, 9.6), PALE, "east west up down north south", {"north": tab(0, 96, 16, 128), "south": tab(0, 96, 16, 128)})
    p.box("cappello", (0.4, 31.2, 6), (15.6, 32, 10), STEEL, ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "sanita_fuori")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    sheets()
    pieces()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
