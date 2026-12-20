#!/usr/bin/env python3
"""
A fender-bender on Via Fardella, without the game (phase 19 [UL-24]): on the northern carriageway two cars stand one behind the other, the second has run
into the first; the red triangle behind them on the asphalt, the two drivers out beside the cars arguing with the forms of the friendly report, the vigile of the
Polizia Municipale coming with his notebook. The street is the one CityPreviewTest wrote
(build/anteprime-citta/autoscuola); the triangle goes into a copy of it as the block of the mod, the cars and the people are the Blockbench projects.

    python -P -E tools/preview_incidenti.py          reports/incidenti: tamponamento.png and its postcard
"""
import gzip
import json
import os
import random
import shutil
import struct
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402
import preview_citta  # noqa: E402
from preview_traslochi import citizen  # noqa: E402
import preview_traslochi  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-incidenti")
REPORT = os.path.join(ROOT, "reports", "incidenti")
SOURCE, COPY = "autoscuola", "fardella_tamponamento"
ROAD = 64.75
TRIANGLE = (893, 65, -168)


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    state = "trapani_mafia:triangolo_emergenza[facing=east]"
    if state not in palette:
        palette.append(state)
    x, y, z = TRIANGLE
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
    preview_traslochi.OUT = OUT
    build_copy()
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    figures = [
        # heading west on the northern carriageway: the blue one ahead was hit by the red one behind, a little askew
        {"model": "veicoli/utilitaria", "texture": "utilitaria_2", "hide": ["taxi_sign", "driver", "scuola", "istruttore"], "at": [884.0, ROAD, -168.6], "yaw": 90},
        {"model": "veicoli/utilitaria", "texture": "utilitaria_0", "hide": ["taxi_sign", "driver", "scuola", "istruttore"], "at": [888.4, ROAD, -168.2], "yaw": 98},
        citizen(random.Random(31), index, 0, False, "a", "m", None, hand="constatazione_amichevole", poses=[["chiacchiera", 0.4]], at=[885.6, ROAD, -166.3], yaw=250),
        citizen(random.Random(32), index, 1, True, "a", "m", None, poses=[["chiacchiera", 1.2]], at=[887.0, ROAD, -166.5], yaw=100),
        citizen(random.Random(12), index, 2, False, "a", "m", None, worn="berretto_vigile", hand="taccuino", poses=[["chiacchiera", 0.2]], at=[881.4, ROAD, -166.9], yaw=262),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "tamponamento.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "880.6", "66.7", "-162.6", "220", "8", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-tamponamento.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Via Fardella, un tamponamento e la constatazione amichevole"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
