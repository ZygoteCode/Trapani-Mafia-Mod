#!/usr/bin/env python3
"""
The gate of the ZTL at the entry of Corso Italia, without the game (phase 19 [UL-26]): from Via XXX Gennaio, the border of the old town, a car turns into
the zone past the gate, its round sign and its camera. The street is the one CityPreviewTest wrote (build/anteprime-citta/giustizia); the gate goes into a
copy of it as the block of the mod, the car is its Blockbench project.

    python -P -E tools/preview_ztl.py               reports/ztl: varco-corso-italia.png and its postcard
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

OUT = os.path.join(ROOT, "build", "anteprime-ztl")
REPORT = os.path.join(ROOT, "reports", "ztl")
SOURCE, COPY = "giustizia", "giustizia_ztl"
GATE = (145, 66, 277)


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    x, y, z = GATE
    for part in (0, 1):
        state = "trapani_mafia:varco_ztl[facing=east,part=%d]" % part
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
    figures = [{"model": "veicoli/utilitaria", "texture": "utilitaria_2", "hide": ["taxi_sign"], "at": [147.6, 65.75, 274.4], "yaw": 90}]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "varco-corso-italia.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "153.6", "67.2", "280.2", "118", "4", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-ztl.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Corso Italia, il varco della ZTL"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
