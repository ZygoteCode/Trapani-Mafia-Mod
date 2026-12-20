#!/usr/bin/env python3
"""
The couriers on Via Fardella, without the game (phase 19 [UL-9, UL-10]): the green van of «Corriere Grecale» (an invented firm) stopped in double file with
its side door open, the courier crossing to the door with the box in his arms, and a little further along the pavement the locker of the parcels against
the wall, a woman typing her code on the keypad. The street is the one CityPreviewTest wrote (build/anteprime-citta/autoscuola); the locker goes into a
copy of it as the block of the mod; the van and the people are the Blockbench projects.

    python -P -E tools/preview_corrieri.py          reports/corrieri: corriere-fardella.png and its postcard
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
OUT = os.path.join(ROOT, "build", "anteprime-corrieri")
REPORT = os.path.join(ROOT, "reports", "corrieri")
SOURCE, COPY = "autoscuola", "fardella_corriere"
ROAD = 64.75
LOCKER = (889, 65, -174)


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    x, y, z = LOCKER
    # facing south: the parts go west (the clockwise of south) and up
    for part, (dx, dy) in enumerate(((0, 0), (-1, 0), (0, 1), (-1, 1))):
        state = "trapani_mafia:armadietto_ritiri[facing=south,part=%d]" % part
        if state not in palette:
            palette.append(state)
        arr[y + dy - y0, z - z0, x + dx - x0] = palette.index(state)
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
        # heading west on the northern carriageway, in double file: the side door, on its right, towards the houses
        {"model": "corrieri/furgone_corriere", "texture": "furgone_corriere_1", "poses": [["aperto", 1.2]], "at": [895.5, ROAD, -169.4], "yaw": 90},
        citizen(random.Random(51), index, 0, False, "a", "m", None, hand="scatola_trasloco", worn="cappellino_blu", at=[894.2, 65, -173.0], yaw=180),
        citizen(random.Random(52), index, 1, True, "a", "m", None, poses=[["scrive", 0.5]], at=[888.6, 65, -173.1], yaw=180),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "corriere-fardella.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "898.4", "66.6", "-172.2", "100", "5", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-corrieri.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Via Fardella, il corriere e l'armadietto dei pacchi"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
