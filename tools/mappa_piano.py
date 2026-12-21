#!/usr/bin/env python3
"""
The traffic plan of the town on the map (phase 19 [UL-46]): the streets coloured by how full they are in the busy hour, today and with three packages of the
game, with the minutes of a trip in each zone, the shops, the money and the votes. The numbers are those of PianoTraffico, written by PianoTrafficoTest
(TRAPANI_PIANO); a model of the game, not a real plan.

    python -P -E tools/mappa_piano.py          reports/mobilita: piano-traffico.png
"""
import json
import os
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import citydata  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SOURCE = os.path.join(ROOT, "build", "anteprime-piano")
REPORT = os.path.join(ROOT, "reports", "mobilita")
NAMES = {"ZTL_SERA": "ZTL la sera", "SOSTA_CARA": "strisce blu a 1,50 €", "NAVETTA": "pollicino gratis", "CICLABILE": "ciclabile in via Fardella", "SCUOLE": "strade scolastiche", "ZONA_30": "zona 30"}
ZONES = {"CENTRO": "Centro", "NUOVA": "Città nuova", "LUNGOMARE": "Lungomare", "PERIFERIA": "Periferie"}
WIDE = {"TRUNK": 7, "PRIMARY": 7, "SECONDARY": 5, "TERTIARY": 4, "UNCLASSIFIED": 2, "RESIDENTIAL": 2, "PEDESTRIAN": 2, "LIVING_STREET": 2}
X0, Z0, X1, Z1 = -950, -1500, 3300, 1250
INK, GREY, PAPER = "#20242B", "#6B7380", "#F7F4EC"


def font(size, bold=False):
    return ImageFont.truetype("C:/Windows/Fonts/%s.ttf" % ("segoeuib" if bold else "segoeui"), size)


def colour(full):
    """From green, half empty, through yellow to red, over what the streets take."""
    stops = [(0.55, (58, 160, 90)), (0.78, (188, 190, 70)), (0.92, (236, 160, 50)), (1.06, (198, 48, 40))]
    if full <= stops[0][0]:
        return stops[0][1]
    for (a, ca), (b, cb) in zip(stops, stops[1:]):
        if full <= b:
            t = (full - a) / (b - a)
            return tuple(round(ca[k] + (cb[k] - ca[k]) * t) for k in range(3))
    return stops[-1][1]


def signed(v, digits=0):
    """A number with its sign, in the Italian way; nothing before a zero."""
    text = "%.*f" % (digits, abs(v))
    sign = "" if float(text) == 0 else "+" if v > 0 else "−"
    return sign + text.replace(".", ",")


def main():
    with open(os.path.join(SOURCE, "piani.json"), encoding="utf-8") as f:
        plans = json.load(f)
    with open(os.path.join(SOURCE, "zone.txt"), encoding="utf-8") as f:
        grid = f.read().splitlines()
    initial = {n[0]: n for n in ZONES}

    def zone(x, z):
        i, j = int((x + 1600) // 100), int((z + 3000) // 100)
        return initial[grid[j][i]] if 0 <= j < len(grid) and 0 <= i < len(grid[j]) else "PERIFERIA"
    city = citydata.read()
    roads = []
    for r in city["roads"]:
        if r["kind"] in WIDE and len(r["line"]) > 1:
            pts = [(q[0], q[1]) for q in r["line"]]
            if any(X0 < x < X1 and Z0 < z < Z1 for x, z in pts):
                mx, mz = pts[len(pts) // 2]
                roads.append((WIDE[r["kind"]], zone(mx, mz), pts))
    roads.sort(key=lambda r: r[0])
    s = 760 / (X1 - X0)
    w, h = 760, int((Z1 - Z0) * s)
    side, gap, top = 24, 28, 104
    cell = h + 196
    img = Image.new("RGB", (side * 2 + w * 2 + gap, top + cell * 2 + 34), PAPER)
    d = ImageDraw.Draw(img)
    d.text((side, 20), "Il piano del traffico: la stessa ora di punta, quattro scelte", fill=INK, font=font(30, True))
    d.text((side, 60), "Le vie sono colorate secondo quanto sono piene. Modello e cifre del gioco, non un piano vero del Comune.", fill=GREY, font=font(17))
    today = plans[0]["zone"]
    # what the colours say
    lx = img.width - side - 330
    for k in range(330):
        d.line([(lx + k, 34), (lx + k, 48)], fill=colour(0.5 + 0.6 * k / 330))
    for at, word in ((0, "scorrevole"), (165, "pieno"), (330, "in coda")):
        d.text((lx + at, 54), word, fill=GREY, font=font(14), anchor="la" if at == 0 else "ma" if at == 165 else "ra")
    for k, p in enumerate(plans):
        ox, oy = side + (k % 2) * (w + gap), top + (k // 2) * cell
        title = "Oggi" if not p["misure"] else ", ".join(NAMES[m] for m in p["misure"])
        d.text((ox, oy), title[0].upper() + title[1:], fill=INK, font=font(19, True))
        big = Image.new("RGB", (w * 2, h * 2), "#E6EEF2")
        b = ImageDraw.Draw(big)
        for wide, z, pts in roads:
            full = p["zone"][z][5]
            # the avenues feel it first
            c = colour(full * (1.0 if wide >= 4 else 0.86))
            b.line([((x - X0) * s * 2, (zz - Z0) * s * 2) for x, zz in pts], fill=c, width=wide + 1, joint="curve")
        img.paste(big.resize((w, h), Image.LANCZOS), (ox, oy + 30))
        d.rectangle([ox, oy + 30, ox + w - 1, oy + 30 + h - 1], outline="#CFCABB")
        y = oy + 38 + h
        for i, (z, name) in enumerate(ZONES.items()):
            cars, minutes, noise, shops, esteem, full = p["zone"][z]
            x = ox + i * (w // 4)
            d.rectangle([x, y + 4, x + 12, y + 16], fill=colour(full))
            d.text((x + 18, y), name, fill=INK, font=font(16, True))
            dm = minutes - today[z][1]
            d.text((x, y + 24), "un tragitto %s min%s" % (("%.1f" % minutes).replace(".", ","), "" if not p["misure"] else " (%s)" % signed(dm, 1)),
                   fill="#2E7D4F" if dm < -0.05 else "#A33A2B" if dm > 0.05 else GREY, font=font(14))
            if p["misure"]:
                d.text((x, y + 44), "negozi %s%%" % signed(shops), fill="#2E7D4F" if shops > 0.5 else "#A33A2B" if shops < -0.5 else GREY, font=font(14))
                d.text((x, y + 64), "stima %s" % signed(esteem), fill="#2E7D4F" if esteem > 0.5 else "#A33A2B" if esteem < -0.5 else GREY, font=font(14))
        if p["misure"]:
            euro = p["cents"] / 100
            text = "Conti del Comune: %s € al mese   ·   Consiglio: %d voti su 24, %s" % (signed(euro), p["voti"], "approvato" if p["voti"] >= 13 else "respinto")
            d.text((ox, y + 92), text, fill="#2E7D4F" if p["voti"] >= 13 else "#A33A2B", font=font(16, True))
    os.makedirs(REPORT, exist_ok=True)
    out = os.path.join(REPORT, "piano-traffico.png")
    img.save(out)
    print(out)


if __name__ == "__main__":
    main()
