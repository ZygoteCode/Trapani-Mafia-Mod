#!/usr/bin/env python3
"""
A warehouse for rent in the industrial zone of Via Culcasi, without the game (phase 19 [UL-30]): the big shed of the zone with its concrete yard, the white
board «AFFITTO» of the regional agency before it, a man reading it, the van of the supplies parked by the gate. The zone is the one CityPreviewTest wrote
(build/anteprime-citta/culcasi); the board goes into a copy of it as the block of the mod; the van and the man are the Blockbench projects.

    python -P -E tools/preview_industria.py          reports/industria: capannone.png and its postcard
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
OUT = os.path.join(ROOT, "build", "anteprime-industria")
REPORT = os.path.join(ROOT, "reports", "industria")
SOURCE, COPY = "culcasi", "culcasi_affitto"
SIGN = (2219, 67, 1606)


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    x, y, z = SIGN
    # facing west: the second part goes north (the clockwise of west)
    for part, dz in ((0, 0), (1, -1)):
        state = "trapani_mafia:cartello_affitto[facing=west,part=%d]" % part
        if state not in palette:
            palette.append(state)
        arr[y - y0, z + dz - z0, x - x0] = palette.index(state)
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
        citizen(random.Random(101), index, 0, False, "a", "m", None, poses=[["guarda_orologio", 0.2]], at=[2216.6, 67, 1604.6], yaw=270),
        {"model": "corrieri/furgone_corriere", "texture": "furgone_corriere_3", "at": [2222.0, 67, 1624.0], "yaw": 180},
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "capannone.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "2211.0", "68.2", "1610.2", "236", "4", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-industria.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Zona industriale, capannone in affitto"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
