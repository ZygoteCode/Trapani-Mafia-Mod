#!/usr/bin/env python3
"""
Ten thousand lives, on four small charts (phase 30 [DD-46]): what is left to whoever never says yes, whoever says it more and more, whoever asks for help; in grey whoever does it now and then and whoever falls again. SimulatoreTest writes the
means in build/pagine/simulatore.json.

    python -X utf8 tools/preview_equilibrio.py out.png
"""
import json
import os
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
S = 2  # drawn at twice the size
INK, SOFT, GRID, PAPER, GREY = "#191919", "#666666", "#E6E6E6", "#FFFFFF", "#A9A9A9"
LINES = [("ogni_tanto", GREY, "ogni tanto"), ("ricade", GREY, "si ferma, ricade"), ("mai", "#257de0", "dice sempre no"), ("sempre_di_piu", "#f47230", "sempre di più"), ("chiede_aiuto", "#00b894", "chiede aiuto dopo un mese")]
CHARTS = [(0, "Soldi", "euro nel portafoglio", 0, 600, 200), (1, "Affetto di chi sta a casa", "su 100", 0, 100, 25), (2, "Forze", "su 100", 0, 100, 25), (3, "Ore perse dall'inizio", "ore di gioco", 0, 160, 40)]


def font(size, bold=False):
    for name in (("segoeuib.ttf", "DejaVuSans-Bold.ttf") if bold else ("segoeui.ttf", "DejaVuSans.ttf")):
        try:
            return ImageFont.truetype(name, size * S)
        except OSError:
            continue
    return ImageFont.load_default()


def main():
    with open(os.path.join(ROOT, "build", "pagine", "simulatore.json"), encoding="utf-8") as f:
        data = json.load(f)
    w, h, pw, ph = 1280, 860, 470, 250
    im = Image.new("RGB", (w * S, h * S), PAPER)
    d = ImageDraw.Draw(im)
    d.text((44 * S, 26 * S), "Nessuna strada con un sì è la migliore, e chi chiede aiuto sta sempre meglio", font=font(23, True), fill=INK)
    d.text((44 * S, 60 * S), "Diecimila vite simulate con le regole del gioco, tre mesi l'una: medie giorno per giorno. Cifre di gioco, non statistiche.", font=font(15), fill=SOFT)
    x = 44
    for key, colour, name in LINES:
        if colour == GREY:
            continue  # these two are named beside their lines
        d.line((x * S, 104 * S, (x + 22) * S, 104 * S), fill=colour, width=3 * S)
        d.text(((x + 29) * S, 95 * S), name, font=font(14), fill=INK)
        x += 29 + int(d.textlength(name, font=font(14)) / S) + 26
    for k, (m, title, unit, low, high, step) in enumerate(CHARTS):
        x0, y0 = 88 + (k % 2) * (pw + 134), 168 + (k // 2) * (ph + 96)
        d.text((x0 * S, (y0 - 34) * S), title, font=font(17, True), fill=INK)
        d.text(((x0 + d.textlength(title, font=font(17, True)) / S + 9) * S, (y0 - 30) * S), unit, font=font(13), fill=SOFT)
        at = lambda day, v: ((x0 + day * pw / 83) * S, (y0 + ph - (min(high, max(low, v)) - low) / (high - low) * ph) * S)  # noqa: E731
        for v in range(low, high + 1, step):
            y = at(0, v)[1]
            d.line((x0 * S, y, (x0 + pw) * S, y), fill=GRID, width=S)
            d.text(((x0 - 9) * S - d.textlength(str(v), font=font(12)), y - 9 * S), str(v), font=font(12), fill=SOFT)
        for day in (0, 28, 56, 83):
            word = "giorno %d" % (day + 1) if day else "giorno 1"
            tx = at(day, low)[0]
            d.text((tx - (0 if day == 0 else d.textlength(word, font=font(12)) / (2 if day < 83 else 1)), (y0 + ph + 7) * S), word, font=font(12), fill=SOFT)
        ends = []
        for key, colour, name in LINES:
            pts = [at(day, row[m]) for day, row in enumerate(data[key])]
            d.line(pts, fill=colour, width=(2 if colour != GREY else 2) * S, joint="curve")
            ends.append((pts[-1][1], colour, data[key][-1][m]))
        if m == 0:  # who the grey ones are
            for key, day, down, name in (("ogni_tanto", 60, 14, "ogni tanto"), ("ricade", 61, 16, "si ferma, poi ricade")):
                tx, ty = at(day, data[key][day][m])
                d.text((tx, ty + down * S), name, font=font(13), fill=SOFT)
        used, said = [], []
        for y, colour, v in sorted(ends, key=lambda q: (q[1] == GREY, q[0])):  # the three that matter say their number at the end, where there is room
            if colour == GREY:
                continue
            r = 4.5 * S
            ex = at(83, 0)[0]
            d.ellipse((ex - r - 2 * S, y - r - 2 * S, ex + r + 2 * S, y + r + 2 * S), fill=PAPER)
            d.ellipse((ex - r, y - r, ex + r, y + r), fill=colour)
            ty = y
            for u in used:
                if abs(ty - u) < 17 * S:
                    ty = u + 17 * S
            if any(abs(y - q) < S and round(v) == n for q, n in said):
                continue  # two that end together say it once
            said.append((y, round(v)))
            used.append(ty)
            d.text((ex + 12 * S, ty - 10 * S), "%d" % round(v), font=font(14, True), fill=INK)
    im.resize((w, h), Image.LANCZOS).save(sys.argv[1])
    print(sys.argv[1])


if __name__ == "__main__":
    main()
