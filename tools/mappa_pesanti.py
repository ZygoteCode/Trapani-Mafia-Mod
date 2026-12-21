#!/usr/bin/env python3
"""
The way of the heavy vehicles on the map of the town (phase 19 [UL-27]): from the end of the motorway and from the industrial zone to the port, the streets the
lorries may not take (the old town, the seafront), the signs along the way. The ways and the signs are those of Pesanti, written by MezziPesantiTest
(TRAPANI_PESANTI). A choice of the game over the real map, not an ordinance.

    python -P -E tools/mappa_pesanti.py          reports/porto: percorso-pesanti.png
"""
import json
import os
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import citydata  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SOURCE = os.path.join(ROOT, "build", "anteprime-pesanti", "via.json")
REPORT = os.path.join(ROOT, "reports", "porto")
CARS = {"MOTORWAY", "TRUNK", "PRIMARY", "SECONDARY", "TERTIARY", "UNCLASSIFIED", "RESIDENTIAL", "LIVING_STREET", "PEDESTRIAN"}
X0, Z0, X1, Z1 = -1250, -1250, 5050, 1980
INK, GREY = "#20242B", "#6B7380"


def font(size, bold=False):
    return ImageFont.truetype("C:/Windows/Fonts/%s.ttf" % ("segoeuib" if bold else "segoeui"), size)


def main():
    with open(SOURCE, encoding="utf-8") as f:
        d = json.load(f)
    city = citydata.read()
    W, side, top = 1500, 26, 96
    s = (W - 2 * side) / (X1 - X0) * 2
    w, h = int((X1 - X0) * s), int((Z1 - Z0) * s)
    big = Image.new("RGB", (w, h), "#E4EDF2")
    b = ImageDraw.Draw(big)
    at = lambda x, z: ((x - X0) * s, (z - Z0) * s)  # noqa: E731
    for r in city["roads"]:
        if r["kind"] not in CARS or len(r["line"]) < 2:
            continue
        pts = [at(q[0], q[1]) for q in r["line"]]
        name = r.get("name") or ""
        sea, old = name == "Lungomare Dante Alighieri", r["flags"] & 2 and name not in ("Via Ammiraglio Staiti", "Viale Regina Elena")
        wide = {"MOTORWAY": 7, "TRUNK": 6, "PRIMARY": 5, "SECONDARY": 4, "TERTIARY": 3}.get(r["kind"], 2)
        b.line(pts, fill="#C9574B" if sea or old else "#B9BEC4", width=wide + (2 if sea else 0), joint="curve")
    for way, colour, width in ((d["vie"][1], "#E8A23A", 13), (d["vie"][0], "#2F6FB5", 9)):
        b.line([at(x, z) for x, z in way], fill=colour, width=width, joint="curve")
    signs = {n: Image.open(os.path.join(ROOT, "art", "blockbench", "textures", "cartello_%s.png" % n)).convert("RGBA").crop((0, 0, 32, 32)).resize((58, 58), Image.LANCZOS)
             for n in ("porto_sinistra", "porto_destra", "porto_dritto", "divieto_camion")}
    for x, z, dx, dz, verso in d["cartelli"]:
        px, py = at(x, z)
        # to the right of who drives, clear of the line
        px, py = px - dz * 52, py + dx * 52
        im = signs["divieto_camion" if verso == "DIVIETO" else "porto_" + verso.lower()]
        big.paste(im, (int(px - 29), int(py - 29)), im)
    img = Image.new("RGB", (W, top + h // 2 + 84), "#F7F4EC")
    img.paste(big.resize((w // 2, h // 2), Image.LANCZOS), (side, top))
    p = ImageDraw.Draw(img)
    p.rectangle([side, top, side + w // 2 - 1, top + h // 2 - 1], outline="#CFCABB")
    p.text((side, 16), "Il percorso dei mezzi pesanti: dall'autostrada e dalla zona industriale al porto", fill=INK, font=font(30, True))
    p.text((side, 58), "Vie vere, percorso scelto dal gioco: non è un'ordinanza del Comune.", fill=GREY, font=font(17))
    for word, (x, z), dx, dz in (("Porto", (-640, 420), 0, 14), ("Zona industriale", (2240, 1590), 16, 6), ("Fine dell'autostrada", (4700, 1190), -190, 10), ("Centro storico", (-420, 160), -40, -46), ("Lungomare", (1000, -900), -150, -10)):
        px, py = at(x, z)
        p.text((side + px / 2 + dx, top + py / 2 + dz), word, fill=INK, font=font(17, True), stroke_width=3, stroke_fill="#F7F4EC")
    y = top + h // 2 + 14
    for k, (colour, word) in enumerate((("#2F6FB5", "dall'autostrada al porto, 6,2 km"), ("#E8A23A", "dalla zona industriale al porto, 4,2 km"), ("#C9574B", "vietato ai mezzi pesanti: centro storico e lungomare"))):
        x = side + k * 430
        p.rectangle((x, y + 8, x + 30, y + 16), fill=colour)
        p.text((x + 40, y), word, fill=INK, font=font(17))
    p.text((side, y + 34), "I cartelli stanno a destra di chi guida, prima di ogni svolta e ogni tanto sul dritto; i divieti all'imbocco delle vie del centro.", fill=GREY, font=font(15))
    os.makedirs(REPORT, exist_ok=True)
    out = os.path.join(REPORT, "percorso-pesanti.png")
    img.save(out)
    print(out)


if __name__ == "__main__":
    main()
