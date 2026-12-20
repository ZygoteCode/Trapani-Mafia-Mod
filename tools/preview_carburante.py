#!/usr/bin/env python3
"""
A filling station of the town, without the game (phase 19 [UL-21]): two pumps without a brand on their islands in the forecourt, and a car stopped by one
for the full tank. The station is one of the map; the street is the one CityPreviewTest wrote (build/anteprime-citta/distributore); the pumps go into a
copy of it as the blocks of the mod, the car is its Blockbench project.

    python -P -E tools/preview_carburante.py        reports/carburante: distributore.png and its postcard
"""
import gzip
import json
import os
import shutil
import struct
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tools"))
import preview_citta  # noqa: E402

OUT = os.path.join(ROOT, "build", "anteprime-carburante")
REPORT = os.path.join(ROOT, "reports", "carburante")
SOURCE, COPY = "distributore", "distributore_colonnine"
PUMPS = [(244, 66, -248), (248, 66, -248)]


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    for x, y, z in PUMPS:
        for part in (0, 1):
            state = "trapani_mafia:colonnina_carburante[facing=north,part=%d]" % part
            if state not in palette:
                palette.append(state)
            arr[y + part - y0, z - z0, x - x0] = palette.index(state)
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
    figures = [{"model": "veicoli/utilitaria", "texture": "utilitaria_3", "hide": ["taxi_sign", "driver"], "at": [246.2, 66, -246.0], "yaw": 270}]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "distributore.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "254.5", "67.6", "-240.5", "128", "10", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-distributore.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Il pieno al distributore"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
