#!/usr/bin/env python3
"""
Parking on the avenue, without the game (phase 19 [UL-17, UL-18]): on Via Giovanbattista Fardella a car in the blue stalls, another one in the second row
beside it "for two minutes", the vigile on the pavement writing the ticket in his notebook, the parking meter by the kerb. The street is the one
CityPreviewTest wrote (build/anteprime-citta/viale); the meter goes into a copy of it as the block of the mod, the cars and the vigile are the Blockbench
projects of the mod.

    python -P -E tools/preview_sosta.py             reports/sosta: sosta-viale.png and its postcard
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
import preview_traslochi  # noqa: E402
from preview_traslochi import citizen  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-sosta")
REPORT = os.path.join(ROOT, "reports", "sosta")
SOURCE, COPY = "viale", "viale_sosta"
ROAD = 64.75


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    for part, y in ((0, 65), (1, 66)):
        state = "trapani_mafia:parchimetro[facing=north,part=%d]" % part
        palette.append(state)
        arr[y - y0, -168 - z0, 842 - x0] = palette.index(state)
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
        {"model": "veicoli/utilitaria", "texture": "utilitaria_1", "hide": ["taxi_sign", "driver"], "at": [836.4, ROAD, -164.5], "yaw": 90},
        {"model": "veicoli/utilitaria", "texture": "utilitaria_0", "hide": ["taxi_sign", "driver"], "at": [838.6, ROAD, -162.1], "yaw": 90},
        citizen(random.Random(12), index, 0, False, "a", "m", None, worn="berretto_vigile", hand="taccuino", poses=[["chiacchiera", 0.3]], at=[837.6, 65, -168.3],
                yaw=165),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "sosta-viale.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "847.2", "66.8", "-158.6", "124", "9", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-sosta.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Via Fardella, le strisce blu e la doppia fila"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
