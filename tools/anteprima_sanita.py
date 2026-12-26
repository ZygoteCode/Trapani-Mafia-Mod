#!/usr/bin/env python3
"""
The health service without the game (phase 27 [OS-50]): from what AnteprimaSanitaTest has written (build/anteprime-sanita), four pictures and a page of text.

    TRAPANI_SANITA=15 ./gradlew test --tests '*AnteprimaSanitaTest'      the numbers of a day, from the rules of the game
    python -X utf8 tools/anteprima_sanita.py [out]                       mappa.png, coda.png, voli.png, pianta_<presidio>.png, giornata.txt
"""
import csv
import json
import os
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "build", "anteprime-sanita")
PROVINCE = os.path.join(ROOT, "src", "features", "core", "main", "resources", "data", "trapani_mafia", "comuni", "provincia.json")
INK, SEA, LAND, GREY = "#1E2A38", "#DCE9F0", "#F6F3EA", "#7A8794"
CODES = {1: "#C62828", 2: "#E8762C", 3: "#2F6FB4", 4: "#2E8A56", 5: "#9AA2A6"}
STATES = {"VOLA": "#5BAE7A", "DA_LONTANO": "#7FA8D8", "TENTA": "#E3B341", "FERMO": "#C6564B"}


def rows(name):
    with open(os.path.join(SRC, name + ".csv"), encoding="utf-8") as f:
        return list(csv.DictReader(f, delimiter=";"))


def font(size, bold=False):
    for name in (("arialbd.ttf", "DejaVuSans-Bold.ttf") if bold else ("arial.ttf", "DejaVuSans.ttf")):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            continue
    return ImageFont.load_default()


def mappa(out, day):
    """Where everything is: the province on the left, the islands far away in a box of their own; the calls of the day with who goes to them."""
    w, h = 1800, 1300
    im = Image.new("RGB", (w, h), SEA)
    d = ImageDraw.Draw(im)
    x0, z0, x1, z1 = -21_000, -19_000, 49_500, 49_500
    k = min((w - 60) / (x1 - x0), (h - 110) / (z1 - z0))
    bx, bz, bw, bh = 1380, 880, 400, 380  # Pantelleria and Marettimo are off the map: a box of their own
    inside = lambda x, z: x0 < x < x1 and z0 < z < z1  # noqa: E731
    at = lambda x, z: (30 + (x - x0) * k, 80 + (z - z0) * k)  # noqa: E731
    box = lambda x, z: (bx + 110 + (x + 54_400) * 0.022, bz + 190 + (z - 129_800) * 0.022) if z > 100_000 else (bx + 110 + (x + 38_500) * 0.022, bz + 95 + (z - 4_590) * 0.022)  # noqa: E731
    pos = lambda x, z: at(x, z) if inside(x, z) else box(x, z)  # noqa: E731
    far = Image.new("RGB", (bw, bh), SEA)
    f = ImageDraw.Draw(far)
    with open(PROVINCE, encoding="utf-8") as source:
        for town in json.load(source)["comuni"]:  # the land, comune by comune (OpenStreetMap)
            for r in town["anelli"]:
                ring = [(r[i], r[i + 1]) for i in range(0, len(r), 2)]
                if any(inside(*q) for q in ring):
                    d.polygon([at(*q) for q in ring], fill=LAND, outline="#CDC6B2")
                else:
                    f.polygon([(box(*q)[0] - bx, box(*q)[1] - bz) for q in ring], fill=LAND, outline="#CDC6B2")
    im.paste(far, (bx, bz))
    d.rectangle((bx, bz, bx + bw, bz + bh), outline=GREY, width=2), d.text((bx + 12, bz + 8), "fuori mappa: Marettimo, Pantelleria", font=font(17), fill=GREY)
    places, calls = rows("luoghi"), rows("chiamate")
    for c in calls:
        a = pos(float(c["x"]), float(c["z"]))
        if c["da"]:
            d.line((*pos(float(c["px"]), float(c["pz"])), *a), fill="#E8A07A", width=2), d.line((*a, *pos(float(c["hx"]), float(c["hz"]))), fill="#9FB8D0", width=2)
        d.ellipse((a[0] - 5, a[1] - 5, a[0] + 5, a[1] + 5), fill=CODES[int(c["livello"])])
    for p in places:
        x, y = pos(float(p["x"]), float(p["z"]))
        if p["tipo"] == "postazione":
            d.rectangle((x - 6, y - 6, x + 6, y + 6), fill="#E9661F" if p["altro"] == "medico" else "#F6C9A8", outline=INK)
        elif p["tipo"] == "piazzola":
            d.ellipse((x - 10, y - 10, x + 10, y + 10), outline="#1E7A5A", width=3)
        elif p["tipo"] == "molo":
            d.polygon([(x - 7, y + 6), (x + 7, y + 6), (x, y - 7)], fill="#2F7FA8")
    for p in places:
        if p["tipo"] == "presidio":
            x, y = pos(float(p["x"]), float(p["z"]))
            d.rectangle((x - 9, y - 9, x + 9, y + 9), fill="#C62828", outline="white", width=2), d.text((x + 14, y - 11), p["nome"].replace("Ospedale ", ""), font=font(20, True), fill=INK, stroke_width=3, stroke_fill=SEA)
    d.text((30, 18), "La sanità nel gioco, giorno %s: %d casi, %d uscite del 118" % (day, len(calls), sum(1 for c in calls if c["da"])), font=font(32, True), fill=INK)
    for n, (colour, text) in enumerate((("#C62828", "ospedale"), ("#E9661F", "postazione con medico"), ("#F6C9A8", "postazione senza medico"), ("#1E7A5A", "piazzola"), ("#2F7FA8", "molo"), ("#E8A07A", "va"), ("#9FB8D0", "porta"))):
        d.rectangle((1380, 90 + 34 * n, 1404, 110 + 34 * n), fill=colour), d.text((1414, 88 + 34 * n), text, font=font(20), fill=INK)
    im.save(os.path.join(out, "mappa.png"))


def coda(out):
    """The waits of a day in each hospital, by code."""
    data = rows("coda")
    names = list(dict.fromkeys(r["presidio"] for r in data))
    im = Image.new("RGB", (1500, 60 + 190 * len(names)), LAND)
    d = ImageDraw.Draw(im)
    d.text((24, 14), "Attese al pronto soccorso, in minuti, ora per ora", font=font(28, True), fill=INK)
    for n, name in enumerate(names):
        mine = [r for r in data if r["presidio"] == name]
        top, most = 70 + 190 * n, max(30, max(int(r["codice%d" % c]) for r in mine for c in range(1, 6)))
        d.text((24, top), name.replace("_", " "), font=font(20, True), fill=INK), d.text((24, top + 26), "fino a %d min" % most, font=font(16), fill=GREY)
        d.line((270, top + 150, 1470, top + 150), fill=GREY)
        for r in mine:
            x = 270 + 50 * int(r["ora"])
            d.text((x + 8, top + 153), r["ora"], font=font(14), fill=GREY)
            for c in range(1, 6):
                v = int(r["codice%d" % c])
                d.rectangle((x + 4 + 8 * (c - 1), top + 150 - 140 * v / most, x + 10 + 8 * (c - 1), top + 150), fill=CODES[c])
    im.save(os.path.join(out, "coda.png"))


def voli(out):
    """When one flies from each island: a square for every three hours of every day of the year of the game."""
    data = rows("voli")
    pads = list(dict.fromkeys(r["piazzola"] for r in data))
    im = Image.new("RGB", (1200, 90 + 150 * len(pads)), LAND)
    d = ImageDraw.Draw(im)
    d.text((24, 14), "Quando si vola: 28 giorni, ogni tre ore", font=font(28, True), fill=INK)
    for n, (state, colour) in enumerate(STATES.items()):
        d.rectangle((560 + 160 * n, 22, 580 + 160 * n, 42), fill=colour), d.text((588 + 160 * n, 20), state.lower().replace("_", " "), font=font(18), fill=INK)
    for n, pad in enumerate(pads):
        d.text((24, 84 + 150 * n), pad, font=font(20, True), fill=INK)
        for r in (q for q in data if q["piazzola"] == pad):
            x, y = 170 + 36 * int(r["giorno"]), 78 + 150 * n + 16 * (int(r["ora"]) // 3)
            d.rectangle((x, y, x + 33, y + 13), fill=STATES[r["stato"]])
    im.save(os.path.join(out, "voli.png"))


def piante(out):
    """What is where in each hospital, floor by floor: a point for each room."""
    data = rows("piante")
    tone = lambda s: "#%02X%02X%02X" % tuple(70 + (hash_(s) >> k & 127) for k in (0, 8, 16))  # noqa: E731
    for name in dict.fromkeys(r["presidio"] for r in data):
        mine = [r for r in data if r["presidio"] == name]
        floors = sorted({int(r["piano"]) for r in mine})
        xs, zs = [int(r["x"]) for r in mine], [int(r["z"]) for r in mine]
        x0, z0, wide, deep = min(xs), min(zs), max(xs) - min(xs) + 8, max(zs) - min(zs) + 8
        k = min(5.0, 700 / max(wide, deep))
        cw, ch, across = int(wide * k) + 40, int(deep * k) + 60, min(3, len(floors))
        im = Image.new("RGB", (across * cw + 20, 60 + ch * ((len(floors) + across - 1) // across)), LAND)
        d = ImageDraw.Draw(im)
        d.text((16, 12), name.replace("_", " "), font=font(26, True), fill=INK)
        for n, floor in enumerate(floors):
            ox, oy = 20 + cw * (n % across), 60 + ch * (n // across)
            d.text((ox, oy), "piano %d" % floor, font=font(16, True), fill=INK)
            for r in mine:
                if int(r["piano"]) == floor:
                    x, y = ox + (int(r["x"]) - x0) * k, oy + 26 + (int(r["z"]) - z0) * k
                    d.rectangle((x, y, x + 9, y + 9), fill=tone(r["stanza"])), d.text((x + 11, y - 3), r["stanza"][:6].lower(), font=font(10), fill=INK)
        im.save(os.path.join(out, "pianta_%s.png" % name))


def hash_(s):
    h = 2166136261
    for c in s.encode():
        h = (h ^ c) * 16777619 & 0xFFFFFFFF
    return h ^ h >> 13


def giornata(out, day):
    """A day of the 118 in words."""
    with open(os.path.join(out, "giornata.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("Giorno %s, regole del gioco: nessun dato reale.\n\n" % day)
        for c in rows("chiamate"):
            hour = float(c["ora"])
            f.write("%02d:%02d  %-24s %-20s codice %s  %s\n" % (int(hour), int(hour % 1 * 60), c["comune"], c["condizione"], c["livello"], "ambulanza da %s in %s minuti, %s%s" % (c["da"], c["minuti"], c["verso"], "" if c["mezzo"] == "NESSUNO" else " con " + c["mezzo"].lower()) if c["da"] else "va da solo: " + c["verso"]))


def attese(out):
    """The same day in the emergency room, in words: for each hospital who is there and how long one waits, by code."""
    data = rows("coda")
    with open(os.path.join(out, "giornata.txt"), "a", encoding="utf-8", newline="\n") as f:
        for name in dict.fromkeys(r["presidio"] for r in data):
            f.write("\n%s\nora  presenti  minuti per codice 1, 2, 3, 4, 5\n" % name.replace("_", " "))
            for r in data:
                if r["presidio"] == name:
                    f.write("%3s  %8s  %s\n" % (r["ora"], r["presenti"], "  ".join("%4s" % r["codice%d" % c] for c in range(1, 6))))


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else SRC
    os.makedirs(out, exist_ok=True)
    day = open(os.path.join(SRC, "giorno.txt"), encoding="utf-8").read()
    mappa(out, day), coda(out), voli(out), piante(out), giornata(out, day), attese(out)
    print("anteprime in", out, len(os.listdir(out)))


if __name__ == "__main__":
    main()
