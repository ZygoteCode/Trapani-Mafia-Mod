#!/usr/bin/env python3
"""
A pothole of Via Fardella, without the game (phase 19 [UL-20]): the asphalt broken open in the lane, a little lower than the street, and some blocks
farther the darker patch of one already mended; a scooter coming. The street is the one CityPreviewTest wrote (build/anteprime-citta/fardella2); the
pothole and the patch go into a copy of it as the blocks of the mod, the scooter is its Blockbench project.

    python -P -E tools/preview_buche.py             reports/buche: buca-fardella.png and its postcard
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

OUT = os.path.join(ROOT, "build", "anteprime-buche")
REPORT = os.path.join(ROOT, "reports", "buche")
SOURCE, COPY = "fardella2", "fardella_buche"
BLOCKS = [("trapani_mafia:asfalto_buca[altezza=2]", 600, 64, -188), ("trapani_mafia:asfalto_rattoppo[altezza=3]", 607, 64, -189),
          ("trapani_mafia:asfalto_rattoppo[altezza=3]", 608, 64, -189)]


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    for state, x, y, z in BLOCKS:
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
    figures = [{"model": "veicoli/motorino", "texture": "motorino_0", "at": [611.5, 64.75, -188.6], "yaw": 90}]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "buca-fardella.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "596.2", "66.2", "-186.6", "250", "22", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-buche.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Via Fardella, la buca e il rattoppo"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
