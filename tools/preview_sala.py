#!/usr/bin/env python3
"""
The screens of the operations room of the fire brigade (phase 26 [VF-40]) without the game: what SalaScreenTest wrote down, drawn with the letters of the game.

    ./gradlew test --tests "*SalaScreenTest*" --tests "*TermocameraTest*"
    python -X utf8 -P -E tools/preview_sala.py out.png turno,fine
    python -X utf8 -P -E tools/preview_sala.py out.png maschera su=picture.png     the glass of the mask over a picture of 1280 x 720 (tools/preview_strada.py)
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


def screen(name, w=W, h=H, back=0xFF0B1118):
    ops = json.load(open(os.path.join(FOLDER, name + ".json"), encoding="utf-8"))
    g = Grafica(w, h, back)
    for o in ops:
        p = o["dove"]
        if o["che"] == "fill":
            g.fill(*p, int(o["colore"], 16))
        elif o["che"] != "testo":
            picture = Image.open(os.path.join(FOLDER, o["che"] + ".png")).convert("RGBA").resize((p[2], p[3]), Image.LANCZOS if o["che"] == "mappa" else Image.BILINEAR)
            g.img.paste(picture, (p[0], p[1]))
        else:
            words = o["parole"]
            # what is drawn to the right was measured with letters all of a width: here it is put right
            guess, real = len(words) * 5 + 2, g.width(words)
            x = p[0] + guess - real if o.get("destra") or any(abs(p[0] + guess - edge) <= 1 for edge in (246, 403, 404, 410)) else p[0]
            g.text(words, x, p[1], int(o["colore"], 16))
    return g.img.resize((w * UP, h * UP), 0)


def over(name, picture):
    """What the game lays over the world, laid over a picture of the world."""
    img = Image.open(picture).convert("RGBA")
    glass = screen(name, 427, 240, 0x00000000).crop((0, 0, img.width, img.height))
    return Image.alpha_composite(img, glass)


if __name__ == "__main__" and len(sys.argv) > 3 and sys.argv[3].startswith("su="):
    over(sys.argv[2], sys.argv[3][3:]).convert("RGB").save(sys.argv[1])
    print(sys.argv[1])
elif __name__ == "__main__":
    affianca(sys.argv[1], [screen(n) for n in sys.argv[2].split(",")], sys.argv[3] if len(sys.argv) > 3 else "", titolo=sys.argv[4] if len(sys.argv) > 4 else "")
