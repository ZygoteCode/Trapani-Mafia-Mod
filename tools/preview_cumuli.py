#!/usr/bin/env python3
"""
The pile at a corner of the outskirts, without the game (phase 19 [UL-4]): in Sant'Alberto, at the corner of two streets, the black bags left on the
wrong day, the bulky things beside them — the folded mattress, the old fridge, the broken chair — the sign of the Polizia Municipale on its pole, and a gull
that has found it first. The street is the one CityPreviewTest wrote (build/anteprime-citta/salberto); the pieces are put into a copy of it as the blocks
of the mod, so the renderer draws them with their own block models; the gull is the Blockbench project of the fauna.

    python -P -E tools/preview_cumuli.py            reports/rifiuti: cumulo-santalberto.png and its postcard
"""
import gzip
import json
import os
import shutil
import struct
import subprocess
import sys

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tools"))
import preview_citta  # noqa: E402

OUT = os.path.join(ROOT, "build", "anteprime-rifiuti")
REPORT = os.path.join(ROOT, "reports", "rifiuti")
SOURCE, COPY = "salberto", "salberto_cumulo"
PIECES = [  # (state, x, y, z)
    ("trapani_mafia:sacchi_neri[facing=north]", 2103, 66, 246),
    ("trapani_mafia:sacco_nero[facing=east]", 2104, 66, 246),
    ("trapani_mafia:sacchi_neri[facing=west]", 2103, 66, 245),
    ("trapani_mafia:sacco_nero[facing=south]", 2102, 66, 247),
    ("trapani_mafia:ingombranti[facing=west]", 2105, 66, 245),
    ("trapani_mafia:cartello_rifiuti[facing=west,part=0]", 2101, 66, 244),
    ("trapani_mafia:cartello_rifiuti[facing=west,part=1]", 2101, 67, 244),
]


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    for state, x, y, z in PIECES:
        if state not in palette:
            palette.append(state)
        arr[y - y0, z - z0, x - x0] = palette.index(state)
    h, d, w = arr.shape
    src = preview_citta.SRC
    with open(os.path.join(src, COPY + ".blocchi.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(palette) + "\n")
    with gzip.open(os.path.join(src, COPY + ".bin.gz"), "wb") as f:
        f.write(struct.pack(">6i", x0, y0, z0, w, h, d) + arr.astype(">i2").tobytes())
    for ending in (".scritte.json", ".vetrine.json"):
        if os.path.exists(os.path.join(src, SOURCE + ending)):
            shutil.copyfile(os.path.join(src, SOURCE + ending), os.path.join(src, COPY + ending))


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    build_copy()
    figures = [  # the gull on the bags
        {"model": "fauna/gabbiano", "texture": "gabbiano", "poses": [["posato", 1.2]], "at": [2103.7, 66.0, 248.1], "yaw": 215, "scale": 0.5},
    ]
    spec = os.path.join(OUT, "figure-cumulo.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "cumulo-santalberto.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "2104.6", "67.0", "250.9", "166", "15", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-cumulo.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Sant'Alberto, l'angolo che nessuno pulisce"], check=True)
    print(shot)
    print(card)


if __name__ == "__main__":
    main()
