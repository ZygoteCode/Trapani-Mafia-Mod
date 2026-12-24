#!/usr/bin/env python3
"""
The screens of the operations room of the fire brigade (phase 26 [VF-40]) without the game: what SalaScreenTest wrote down, drawn with the letters of the game.

    ./gradlew test --tests "*SalaScreenTest*"
    python -X utf8 -P -E tools/preview_sala.py out.png turno,fine
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image  # noqa: E402
from telefono import Grafica, affianca  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FOLDER = os.path.join(ROOT, "build", "anteprime-sala")
W, H, UP = 416, 228, 3


def screen(name):
    ops = json.load(open(os.path.join(FOLDER, name + ".json"), encoding="utf-8"))
    g = Grafica(W, H, 0xFF0B1118)
    maps = []
    for o in ops:
        p = o["dove"]
        if o["che"] == "fill":
            g.fill(*p, int(o["colore"], 16))
        elif o["che"] == "mappa":
            maps.append(p)
            picture = Image.open(os.path.join(FOLDER, "mappa.png")).convert("RGBA").resize((p[2], p[3]), Image.LANCZOS)
            g.img.paste(picture, (p[0], p[1]))
        else:
            words = o["parole"]
            # what is drawn to the right was measured with letters all of a width: here it is put right
            guess, real = len(words) * 5 + 2, g.width(words)
            x = p[0] + guess - real if o.get("destra") or any(abs(p[0] + guess - edge) <= 1 for edge in (246, 403, 404, 410)) else p[0]
            g.text(words, x, p[1], int(o["colore"], 16))
    return g.img.resize((W * UP, H * UP), 0)


if __name__ == "__main__":
    affianca(sys.argv[1], [screen(n) for n in sys.argv[2].split(",")], sys.argv[3] if len(sys.argv) > 3 else "", titolo=sys.argv[4] if len(sys.argv) > 4 else "")
