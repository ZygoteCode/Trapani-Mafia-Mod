#!/usr/bin/env python3
"""
The collection crew at dawn, without the game (phase 19 [UL-3]): in via Fardella the green truck stopped with the lifter up, the brown bins of the wet
waste by the doors, and among them the yellow bin of an absent-minded neighbour with the sticker of the crew on it. The street is the one CityPreviewTest
wrote (build/anteprime-citta/fardella2); the bins are put into a copy of it as the blocks of the mod, the truck is its Blockbench project.

    python -P -E tools/preview_operatore.py         reports/rifiuti: operatore-fardella.png and its postcard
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

OUT = os.path.join(ROOT, "build", "anteprime-rifiuti")
REPORT = os.path.join(ROOT, "reports", "rifiuti")
SOURCE, COPY = "fardella2", "fardella_operatore"
BINS = [("trapani_mafia:mastello_marrone[facing=north]", x, 65, -185) for x in (596, 599, 607, 611)] + [
    ("trapani_mafia:mastello_adesivo_giallo[facing=north]", 604, 65, -185)]


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    for state, x, y, z in BINS:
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
    figures = [{"model": "rifiuti/compattatore", "texture": "compattatore", "poses": [["svuota", 1.15], ["viaggio", 0.1]], "at": [598.5, 65, -187.3], "yaw": 90}]
    spec = os.path.join(OUT, "figure-operatore.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "operatore-fardella.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "607.4", "66.6", "-188.2", "50", "12", "sera", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-operatore.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Via Fardella, il mastello del giorno sbagliato"], check=True)
    print(shot)
    print(card)


if __name__ == "__main__":
    main()
