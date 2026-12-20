#!/usr/bin/env python3
"""
The central post office on a Monday of the pensions, without the game (phase 19 [UL-11]): before the Palazzo delle Poste in Piazza Vittorio Veneto the
queue of the pensioners from the door, the red letterbox of the street by the entrance, the postman coming out with the yellow bag for his round. The
square is the one CityPreviewTest wrote (build/anteprime-citta/poste); the letterbox goes into a copy of it as the block of the mod; the people are the
Blockbench projects.

    python -P -E tools/preview_posta.py          reports/posta: poste-lunedi.png and its postcard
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
OUT = os.path.join(ROOT, "build", "anteprime-posta")
REPORT = os.path.join(ROOT, "reports", "posta")
SOURCE, COPY = "poste", "poste_cassetta"
GROUND = 67
LETTERBOX = (61, 67, -57)


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    x, y, z = LETTERBOX
    for part in (0, 1):
        state = "trapani_mafia:cassetta_postale[facing=north,part=%d]" % part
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
    preview_traslochi.OUT = OUT
    build_copy()
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    figures = []
    # the queue of the pensions, from the door into the square
    for k, (x, z, female, pose) in enumerate(((66.4, -55.4, True, "chiacchiera"), (66.2, -56.7, False, "mani_dietro"), (66.6, -58.0, True, "guarda_orologio"),
                                              (66.3, -59.3, False, "braccia_conserte"), (66.7, -60.6, True, "chiacchiera"))):
        figures.append(citizen(random.Random(60 + k), index, k, female, "e", "m", None, poses=[[pose, 0.3 + 0.2 * k]], at=[x, GROUND, z], yaw=0 if k else 20))
    # the postman with the yellow bag, off on his round
    figures.append(citizen(random.Random(70), index, 9, False, "a", "m", None, hand="borsa_postino", worn="cappellino_blu", at=[62.6, GROUND, -58.6], yaw=40))
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "poste-lunedi.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "56.0", "68.6", "-66.5", "318", "8", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-posta.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Il lunedì delle pensioni alle Poste"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
