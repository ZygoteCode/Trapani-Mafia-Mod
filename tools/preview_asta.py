#!/usr/bin/env python3
"""
The fish auction at dawn, without the game (phase 19 [UL-28]): on the quay of Via Carolina by the trawlers the white crates of the night's catch in a row,
the auctioneer with his gavel bringing down a lot, the fishmongers and the restaurateurs of the town around, one pointing to raise. The quay is the one
CityPreviewTest wrote (build/anteprime-citta/via_carolina); the crates go into a copy of it as the block of the mod; the people are the Blockbench projects.

    python -P -E tools/preview_asta.py          reports/asta: asta-alba.png and its postcard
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
OUT = os.path.join(ROOT, "build", "anteprime-asta")
REPORT = os.path.join(ROOT, "reports", "asta")
SOURCE, COPY = "via_carolina", "via_carolina_asta"
CRATES_X, Z0, Z1 = -1231, 252, 288


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    state = "trapani_mafia:cassetta_pesce[facing=west]"
    if state not in palette:
        palette.append(state)
    for z in range(Z0, Z1 + 1, 3):
        col = arr[:, z - z0, CRATES_X - x0]
        top = max(i for i in range(len(col)) if col[i] != 0)
        # only on the paving of the quay, not on top of a lamp post or a bollard
        if any(g in palette[col[top]] for g in ("basole", "lastre", "asfalto", "pietra")):
            arr[top + 1, z - z0, CRATES_X - x0] = palette.index(state)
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
    figures = [citizen(random.Random(91), index, 0, False, "e", "m", None, hand="martelletto", poses=[["aggiudicato", 0.5]], at=[-1228.6, 64, 270.4], yaw=90)]
    for k, (z, pose) in enumerate(((263.6, "indica"), (266.8, "braccia_conserte"), (273.4, "chiacchiera"), (276.6, "mani_dietro"))):
        figures.append(citizen(random.Random(92 + k), index, k + 1, k % 2 == 1, "a", "m", None, poses=[[pose, 0.3 + 0.3 * k]], at=[-1226.4, 64, z], yaw=95))
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "asta-alba.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "-1224.2", "66.3", "255.5", "24", "8", "sera", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-asta.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "All'alba, l'asta del pesce in via Carolina"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
