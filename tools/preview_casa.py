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
    for kind, text, value, _ in voci:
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
            end = g.wrap(text, x, y, w - wide - 6, GREY)
            g.text(value, x + w - wide, y, INK)
            y = end + 1
        elif kind == "TASTO":
            lines = g.split(text, w - 8)
            tall = len(lines) * 10 + 3
            g.fill(x, y, x + w, y + tall, BLUE)
            for k, one in enumerate(lines):
                g.text(one, x + (w - g.width(one)) // 2, y + 2 + k * 10, 0xFFFFFFFF)
            y += tall + 3
        else:
            g.fill(x, y + 2, x + w, y + 3, LINE)
            y += 7
    return y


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
