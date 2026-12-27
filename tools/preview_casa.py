#!/usr/bin/env python3
"""
The pages of the home on the phone without the game (phase 21): those the unit tests have written with the texts of the game in build/pagine, drawn as PaginaVista draws them.

    ./gradlew test --tests "*AcquistoTest*"
    python -P -E tools/preview_casa.py compra out.png annuncio,carte,rilancio "a line below" [title] [app name]
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from telefono import Telefono, affianca  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
INK, SOFT, GREY, GOOD, BAD, GOLD, BLUE, LINE = 0xFF20242B, 0xFF4A5260, 0xFF6B7380, 0xFF2E7D4F, 0xFFA33A2B, 0xFF8C5A2B, 0xFF3D6B8C, 0xFFDDD6C8


def pagina(g, voci, x, y, w):
    for kind, text, value, act in voci:
        if kind == "TITOLO":
            y = g.wrap(text, x, y + 1, w, INK, bold=True) + 1
        elif kind in ("TESTO", "PICCOLO"):
            y = g.wrap(text, x, y, w, SOFT if kind == "TESTO" else GREY) + 1
        elif kind in ("BUONO", "MALE", "AVVISO"):
            c = {"BUONO": GOOD, "MALE": BAD, "AVVISO": GOLD}[kind]
            end = g.wrap(text, x + 7, y, w - 7, c)
            g.fill(x + 1, y, x + 3, end - 2, c)
            y = end + 2
        elif kind == "DATO":
            wide = g.width(value)
            mark = 11 if act.startswith("#") else 0
            if mark:
                g.fill(x, y, x + 8, y + 8, SOFT), g.fill(x + 1, y + 1, x + 7, y + 7, 0xFF000000 | int(act[1:], 16))
            room = w - wide - 6 - mark
            if room < w // 3 and g.width(text) > room:  # no room beside the name: the figure has a line of its own
                y = g.wrap(text, x + mark, y, w - mark, GREY)
                if wide > w:
                    y = g.wrap(value, x + 8, y, w - 8, INK) + 1
                else:
                    g.text(value, x + w - wide, y, INK)
                    y += 11
            else:
                end = g.wrap(text, x + mark, y, room, GREY)
                g.text(value, x + w - wide, y, INK)
                y = end + 1
        elif kind == "TASTO":
            lines = g.split(text, w - 8)
            tall = len(lines) * 10 + 3
            g.fill(x, y, x + w, y + tall, BLUE)
            for k, one in enumerate(lines):
                g.text(one, x + (w - g.width(one)) // 2, y + 2 + k * 10, 0xFFFFFFFF)
            y += tall + 3
        elif kind == "DISEGNO":
            y = disegno(g, text, x, y, w)
        else:
            g.fill(x, y + 2, x + w, y + 3, LINE)
            y += 7
    return y


def disegno(g, text, x, y, w):
    """A map or a chart (realestate/compra/Disegno), as PaginaVista draws it."""
    head, *shapes = text.split(";")
    k = w / 180
    high = round(int(head) * k)

    def fill(a, b, c, d, colour):
        a, b, c, d = max(0, a), max(0, b), min(w, c), min(high, d)
        if c > a and d > b:
            g.fill(x + a, y + b, x + c, y + d, colour)
    for one in shapes:
        one, _, word = one.partition(",!")
        kind, *points = one.split(",")
        colour, p = 0xFF000000 | int(kind[1:], 16), [int(v) for v in points]
        if kind[0] == "F":
            fill(round(p[0] * k), round(p[1] * k), round(p[2] * k), round(p[3] * k), colour)
        elif kind[0] == "P":
            xs, ys = [v * k for v in p[::2]], [v * k for v in p[1::2]]
            for row in range(int(min(ys)), int(max(ys)) + 2):
                cuts = sorted((xs[j - 1] - xs[j]) * (row + 0.5 - ys[j]) / (ys[j - 1] - ys[j]) + xs[j] for j in range(len(xs)) if (ys[j] > row + 0.5) != (ys[j - 1] > row + 0.5))
                for a, b in zip(cuts[::2], cuts[1::2]):
                    fill(round(a), row, round(b), row + 1, colour)
        elif kind[0] == "L":
            for j in range(0, len(p) - 3, 2):
                x0, y0, x1, y1 = [round(v * k) for v in p[j:j + 4]]
                steps = max(abs(x1 - x0), abs(y1 - y0), 1)
                for s in range(steps + 1):
                    a, b = round(x0 + (x1 - x0) * s / steps), round(y0 + (y1 - y0) * s / steps)
                    fill(a, b, a + 1, b + 1, colour)
        elif kind[0] in "TS":
            wide = g.width(word)
            g.text(word, x + min(max(0, round(p[0] * k) - (wide // 2 if kind[0] == "T" else 0)), max(0, w - wide)), y + round(p[1] * k) - 4, colour)
    return y + high + 4


def main():
    book, out, names, note = sys.argv[1:5]
    title = sys.argv[5] if len(sys.argv) > 5 else ""
    app = sys.argv[6] if len(sys.argv) > 6 else "Immobiliare"
    pages = json.load(open(os.path.join(ROOT, "build", "pagine", book + ".json"), encoding="utf-8"))
    phones = []
    for name in names.split(","):
        phone = Telefono(app, 0xFF8B5E3C, lungo=True)
        phone.pagina(lambda g, x, y, w, v=pages[name]: pagina(g, v, x, y, w))
        phones.append(phone)
    affianca(out, phones, note, titolo=title)


if __name__ == "__main__":
    main()
