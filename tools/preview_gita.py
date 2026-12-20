#!/usr/bin/env python3
"""
The school trip, without the game (phase 16 [NC-55]): a class of the primary school in the courtyard of the Mercato del Pesce, in rows of four with
the red caps on, the two teachers before them, one with the booklet, the other pointing at the stalls under the arcade. The place is the one
CityPreviewTest wrote (build/anteprime-citta/gita); children, teachers, caps and booklet are the Blockbench projects of the mod.

    python -P -E tools/preview_gita.py            reports/scuola: gita-mercato.png and its postcard
"""
import json
import os
import random
import subprocess
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402
import preview_citta  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-scuola")
REPORT = os.path.join(ROOT, "reports", "scuola")
PAL, ARR, ORIGIN = preview_citta.load("gita")


def ground(x, z):
    """The height one stands at over a column of the place."""
    col = ARR[:, int(z) - ORIGIN[2], int(x) - ORIGIN[0]]
    solid = np.nonzero(col)[0]
    return ORIGIN[1] + int(solid[-1]) + 1 if len(solid) else 67


def person(rng, index, n, female, age, **more):
    skin, parts = gen_aspetti.one(rng, index, female, age, "m")
    path = os.path.join(OUT, "pelle_%d.png" % n)
    skin.save(path)
    size = 0.7 if age == "c" else (0.92 if female else 0.98)
    return dict({"model": "personaggi/cittadino", "texture": os.path.relpath(path, ROOT).replace("\\", "/"),
                 "hide": gen_aspetti.hidden(parts) + (["right_arm_slim"] if female else []), "scale": 0.9375 * size}, **more)


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    rng = random.Random(8)
    figures = []
    n = 0
    # three rows of four, facing the arcade to the west
    for row in range(3):
        for col in range(4):
            x, z = -313.5 - row * 1.35 + rng.uniform(-0.15, 0.15), 56.6 + col * 1.15 + rng.uniform(-0.1, 0.1)
            gesture = rng.choice([None, None, ["ride", 0.5], ["saluta", 0.6], ["indica", 0.5]])
            figures.append(person(rng, index, n, rng.random() < 0.5, "c", worn="cappellino_rosso", at=[x, ground(x, z), z], yaw=90 + rng.uniform(-14, 14),
                                  **({"poses": [gesture]} if gesture else {})))
            n += 1
    # the two teachers before the class, turned to it: one with the booklet, the other pointing at the stalls
    for k, (z, pose) in enumerate(((57.1, ["porge", 0.9]), (59.6, ["indica", 0.6]))):
        x = -318.6
        figures.append(person(rng, index, n, True, "a", at=[x, ground(x, z), z], yaw=270 + (k * 2 - 1) * 18, poses=[pose], **({"hand": "opuscolo"} if k == 0 else {})))
        n += 1
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "gita-mercato.png")
    eye = (-308.2, ground(-308.2, 61.4) + 1.62, 61.4)
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "gita", *("%.2f" % v for v in eye), "112", "7", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-gita.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani", "In gita al Mercato del Pesce"],
                   check=True)
    print(shot)
    print(card)


if __name__ == "__main__":
    main()
