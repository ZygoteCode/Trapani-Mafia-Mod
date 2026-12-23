#!/usr/bin/env python3
"""
A page the server writes on a sheet of paper (phase 23: the board of a parish, a counter), without the game, drawn as FoglioScreen draws it.

    ./gradlew test --tests "*CaritasTest*"
    python -P -E tools/preview_foglio.py parrocchia out.png bacheca,ascolto
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from preview_casa import ROOT, pagina  # noqa: E402
from telefono import Grafica, affianca  # noqa: E402

W, MARGIN = 214, 14


class Foglio:
    def __init__(self, voci):
        probe = Grafica(W, 1200)
        tall = pagina(probe, voci, MARGIN, 14, W - 2 * MARGIN) + 20
        self.g = Grafica(W + 6, tall + 8, 0xFF3A4A56)
        g = self.g
        g.fill(3, 8, W + 3, tall + 8, 0xFF2C3841)
        g.fill(0, 4, W, tall + 4, 0xFFF7F2E4)
        pagina(g, voci, MARGIN, 18, W - 2 * MARGIN)
        g.fill(W // 2 - 3, 1, W // 2 + 3, 7, 0xFFB5322A)
        g.fill(W // 2 - 2, 2, W // 2, 4, 0xFFE2716A)


def main():
    book, out, names = sys.argv[1:4]
    pages = json.load(open(os.path.join(ROOT, "build", "pagine", book + ".json"), encoding="utf-8"))
    sheets = [Foglio(pages[n]).g.img for n in names.split(",")]
    affianca(out, [p.resize((p.width * 3, p.height * 3), 0) for p in sheets], sys.argv[4] if len(sys.argv) > 4 else "", titolo=sys.argv[5] if len(sys.argv) > 5 else "")


if __name__ == "__main__":
    main()
