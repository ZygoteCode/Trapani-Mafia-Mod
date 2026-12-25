#!/usr/bin/env python3
"""
The notice on the quay of Favignana (phase 20 [NC3-120]): the sea of the Egadi with its zones, drawn from the limits that the decree of 1991 gives with their coordinates
(data/trapani_mafia/provincia/egadi.json) and from the shores of the islands that the mod already has. No emblem of the protected area on it.

    python tools/gen_egadi.py                     draws the texture and writes the draft (.../block/egadi)
    python tools/blockbench_mcp.py porta egadi    takes it through the MCP: project, checks, export
"""
import json
import math
import os
import shutil

from PIL import Image, ImageDraw, ImageFont

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_interni import R
from gen_paese import BOLD, NARROW, board, middle

N = "cartello_egadi"
draft.SIZES.update({N: (256, 192)})
SIDES = "north south east west"
DATA = os.path.join("src", "features", "{}", "main", "resources", "data", "trapani_mafia")


def block(p):
    """Degrees, minutes, seconds -> block, as TrapaniGrid does (UTM 33 north)."""
    lat, lon = math.radians(p[0] + p[1] / 60 + p[2] / 3600), math.radians(p[3] + p[4] / 60 + p[5] / 3600)
    a, f, k = 6378137.0, 1 / 298.257223563, 0.9996
    e = f * (2 - f)
    q = e / (1 - e)
    n, t, c, d = a / math.sqrt(1 - e * math.sin(lat) ** 2), math.tan(lat) ** 2, q * math.cos(lat) ** 2, (lon - math.radians(15)) * math.cos(lat)
    m = a * ((1 - e / 4 - 3 * e ** 2 / 64 - 5 * e ** 3 / 256) * lat - (3 * e / 8 + 3 * e ** 2 / 32 + 45 * e ** 3 / 1024) * math.sin(2 * lat)
             + (15 * e ** 2 / 256 + 45 * e ** 3 / 1024) * math.sin(4 * lat) - 35 * e ** 3 / 3072 * math.sin(6 * lat))
    east = k * n * (d + (1 - t + c) * d ** 3 / 6 + (5 - 18 * t + t * t + 72 * c - 58 * q) * d ** 5 / 120) + 500000
    north = k * (m + n * math.tan(lat) * (d * d / 2 + (5 - t + 9 * c + 4 * c * c) * d ** 4 / 24 + (61 - 58 * t + t * t + 600 * c - 330 * q) * d ** 6 / 720))
    return east - 281700, 4210700 - north


def sheet(d):
    """Drawn twice as large as it is, then laid on the big sheet."""
    small = Image.new("RGBA", (512, 384))
    notice(ImageDraw.Draw(small))
    d._image.paste(small.resize(d._image.size, Image.NEAREST))


def notice(d):
    zones = json.load(open(os.path.join(DATA.format("provincia"), "provincia", "egadi.json"), encoding="utf-8"))
    towns = json.load(open(os.path.join(DATA.format("core"), "comuni", "provincia.json"), encoding="utf-8"))
    islands = next(c for c in towns["comuni"] if c["nome"] == "Favignana")["anelli"]
    d.rectangle((0, 0, 511, 383), fill="#F4F2EA")
    d.rectangle((0, 0, 511, 49), fill="#174A7C")
    middle(d, (0, 0, 511, 50), "MARE DELLE EGADI", BOLD, 38, "#FFFFFF")
    x0, z0, k = -46400, -4400, 496 / 41200
    d.rectangle((8, 58, 503, 306), fill="#DCE9EE")

    def at(p):
        return 8 + (p[0] - x0) * k, 60 + (p[1] - z0) * k

    def ring(points, fill, line):
        q = [at(block(p)) for p in points]
        d.polygon(q, fill=fill)
        d.line(q + [q[0]], fill=line, width=3)

    ring(zones["perimetro"], "#9CC7DD", "#2F6E98")
    for r in zones["b"].values():
        ring(r, "#F0C64A", "#A97F14")
    for r in zones["a"].values():
        ring(r, "#D8402F", "#8C1C12")
    for r in islands:
        q = [at((r[i], r[i + 1])) for i in range(0, len(r), 2)]
        d.polygon(q, fill="#B9AE8C", outline="#5C5238")
    for p in ((-8860, 3004), (-7779, 3022)):  # Maraone and Formica are smaller than a dot
        x, y = at(p)
        d.ellipse((x - 4, y - 4, x + 4, y + 4), fill="#5C5238")
    for name, x, z in (("Marettimo", -36200, 8600), ("Levanzo", -20400, -2300), ("Favignana", -17200, 14600), ("Maraone", -9800, 6600)):
        a, b = at((x, z))
        d.text((a, b), name, fill="#1E2A33", font=ImageFont.truetype("C:/Windows/Fonts/" + BOLD, 19), anchor="mm")
    for i, (c, what) in enumerate((("#D8402F", "A  non si pesca, non si entra"), ("#F0C64A", "B  chi abita qui, con permesso"), ("#9CC7DD", "il resto, con permesso: 3 kg"))):
        y = 316 + 20 * i
        d.rectangle((12, y, 34, y + 15), fill=c, outline="#33404A")
        d.text((44, y + 8), what, fill="#1E2A33", font=ImageFont.truetype("C:/Windows/Fonts/" + NARROW, 21), anchor="lm")
    d.text((500, 336), "Municipio", fill="#174A7C", font=ImageFont.truetype("C:/Windows/Fonts/" + BOLD, 20), anchor="rm")
    d.text((500, 360), "di Favignana", fill="#174A7C", font=ImageFont.truetype("C:/Windows/Fonts/" + BOLD, 20), anchor="rm")


if __name__ == "__main__":
    board(N, sheet, 8450, 0.015, "#7A8088", (256, 192))
    shutil.rmtree(os.path.join(PACK, "models", "block", "egadi"), ignore_errors=True)
    draft.OUT = os.path.join(PACK, "models", "block", "egadi")
    p = Piece(N, N, ao=False)
    for k, x in enumerate((3.2, 27.2)):
        p.box("palo_%d" % k, (x, 0, 8), (x + 1.6, 30, 9.6), R(N, 0, 0, 16, 24), SIDES + " up")
    p.box("tavola", (1, 8.4, 7), (31, 30.9, 8), R(N, 0, 0, 16, 24), "north south east west up down", {"north": R(N, 0, 0, 256, 192)})
    p.write()
