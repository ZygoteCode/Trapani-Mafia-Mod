#!/usr/bin/env python3
"""
The lines of the buses drawn on the streets of the mod, to check what importBus has made of their itineraries.

    python tools/disegna_linee.py out.png [line...]        all of them, or only some
"""
import json
import os
import sys

from PIL import Image, ImageDraw, ImageFont

import citydata

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
COLOURS = ["#C62828", "#1565C0", "#2E7D32", "#EF6C00", "#6A1B9A", "#00838F", "#AD1457", "#558B2F", "#4527A0", "#D84315", "#00695C", "#283593", "#9E9D24", "#5D4037", "#E91E63", "#0097A7", "#37474F"]

if __name__ == "__main__":
    out, wanted = sys.argv[1], sys.argv[2:]
    with open(os.path.join(ROOT, "src", "features", "world", "main", "resources", "data", "trapani_mafia", "autobus", "linee.json"), encoding="utf-8") as f:
        lines = [l for l in json.load(f)["linee"] if not wanted or l["linea"] in wanted]
    pts = {l["linea"]: [(l["via"][i] / 10, l["via"][i + 1] / 10) for i in range(0, len(l["via"]), 2)] for l in lines}
    every = [p for v in pts.values() for p in v]
    x0, z0, x1, z1 = min(p[0] for p in every) - 150, min(p[1] for p in every) - 150, max(p[0] for p in every) + 150, max(p[1] for p in every) + 150
    s = min(1800 / (x1 - x0), 1500 / (z1 - z0))
    img = Image.new("RGB", (int((x1 - x0) * s), int((z1 - z0) * s)), (241, 238, 230))
    pen, font = ImageDraw.Draw(img), ImageFont.truetype("arialbd.ttf", 15)
    for r in citydata.read()["roads"]:
        line = [((x - x0) * s, (z - z0) * s) for x, z in r["line"]]
        pen.line(line, fill=(212, 207, 196), width=1)
    for k, l in enumerate(lines):
        c = COLOURS[k % len(COLOURS)]
        shift = (k % 5 - 2) * 1.6
        line = [((x - x0) * s + shift, (z - z0) * s + shift) for x, z in pts[l["linea"]]]
        pen.line(line, fill=c, width=3)
        for _, x, z, _ in l["fermate"]:
            cx, cz = (x - x0) * s + shift, (z - z0) * s + shift
            pen.ellipse((cx - 3, cz - 3, cx + 3, cz + 3), fill="white", outline=c)
    for k, l in enumerate(lines):
        pen.rectangle((10, 10 + 22 * k, 34, 26 + 22 * k), fill=COLOURS[k % len(COLOURS)])
        pen.text((40, 9 + 22 * k), "%s  %s - %s" % (l["linea"], *l["capolinea"]), fill=(40, 40, 40), font=font)
    img.save(out)
    print(out, img.size)
