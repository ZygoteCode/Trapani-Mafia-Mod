#!/usr/bin/env python3
"""
The remote control of the drone (phase 26 [VF-48]) without the game: what DroneScreenTest wrote down along a flight, drawn with the letters of the game, and the picture of the camera inside it.

    python -X utf8 -P -E tools/preview_drone.py lettere            writes how wide the letters are, for the test
    ./gradlew test --tests "*DroneScreenTest*" --tests "*VistaDroneTest*"
    python -X utf8 -P -E tools/preview_drone.py out.png decollo,volo,termica [caption] [title]
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image  # noqa: E402
from telefono import Grafica, Lettere, affianca  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FOLDER = os.path.join(ROOT, "build", "anteprime-drone")
W, H, UP = 416, 234, 3


def screen(name):
    g = Grafica(W, H, 0xFF0B0D0F)
    for o in json.load(open(os.path.join(FOLDER, name + ".json"), encoding="utf-8")):
        p = o["dove"]
        if o["che"] == "fill":
            g.fill(*p, int(o["colore"], 16))
        elif o["che"] == "testo":
            g.text(o["parole"], p[0], p[1], int(o["colore"], 16))
        else:
            picture = Image.open(os.path.join(FOLDER, "schermo_" + name + ".png")).convert("RGBA").resize((p[2], p[3]), Image.NEAREST)
            g.img.paste(picture, (p[0], p[1]))
    return g.img.resize((W * UP, H * UP), 0)


if __name__ == "__main__" and sys.argv[1] == "lettere":
    os.makedirs(FOLDER, exist_ok=True)
    json.dump({c: v[1] for c, v in Lettere.get().glyphs.items() if ord(c[0]) < 0x2600}, open(os.path.join(FOLDER, "larghezze.json"), "w", encoding="utf-8"), ensure_ascii=False)
elif __name__ == "__main__":
    pictures = [screen(n) for n in sys.argv[2].split(",")]
    if len(sys.argv) > 3:
        affianca(sys.argv[1], pictures, sys.argv[3], titolo=sys.argv[4] if len(sys.argv) > 4 else "")
    else:
        out = Image.new("RGB", (pictures[0].width, sum(p.height + 12 for p in pictures)), (12, 14, 16))
        for k, p in enumerate(pictures):
            out.paste(p.convert("RGB"), (0, k * (p.height + 12)))
        out.save(sys.argv[1])
