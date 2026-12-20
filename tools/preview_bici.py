#!/usr/bin/env python3
"""
A station of the bike sharing «Bici di Mare» on the Lungomare Dante Alighieri, without the game (phase 19 [UL-25]): on the pavement of red tiles inside the
parapet, the teal totem and three bikes in a row by the kerb, a man of the town riding the path towards the old town, a woman walking, the sea of the
Tramontana beyond the parapet. The station is where Ciclabile puts it on the real seafront (BiciStazioniTest prints it); the street is the one
CityPreviewTest wrote (build/anteprime-citta/lungomare_bici); the totem goes into a copy of it as the block of the mod, bikes and people are the Blockbench
projects.

    python -P -E tools/preview_bici.py          reports/bici: stazione-lungomare.png and its postcard
"""
import gzip
import json
import math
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
OUT = os.path.join(ROOT, "build", "anteprime-bici")
REPORT = os.path.join(ROOT, "reports", "bici")
SOURCE, COPY = "lungomare_bici", "lungomare_stazione_bici"
STATION, HEADING, STREET = (424.5, -338.4), (-0.81, 0.58), (0.58, 0.81)
GROUND = 66.0


def along(t, out):
    return [STATION[0] + HEADING[0] * t + STREET[0] * out, STATION[1] + HEADING[1] * t + STREET[1] * out]


def build_copy(totem):
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    for part in (0, 1):
        state = "trapani_mafia:stazione_bici[facing=north,part=%d]" % part
        if state not in palette:
            palette.append(state)
        arr[int(GROUND) + part - y0, totem[1] - z0, totem[0] - x0] = palette.index(state)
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
    totem = along(0.4, 0.45)
    build_copy((math.floor(totem[0]), math.floor(totem[1])))
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    yaw = math.degrees(math.atan2(-HEADING[0], HEADING[1]))
    bikes = [{"model": "veicoli/bici", "texture": "bici_0", "hide": ["driver"], "at": [*along(1.6 + 1.5 * k, 0.45)[:1], GROUND, along(1.6 + 1.5 * k, 0.45)[1]], "yaw": yaw}
             for k in range(3)]
    figures = bikes + [
        # a man of the town on his own bike, towards the old town along the path
        {"model": "veicoli/bici", "texture": "bici_1", "at": [along(-2.0, -0.25)[0], GROUND, along(-2.0, -0.25)[1]], "yaw": yaw},
        citizen(random.Random(41), index, 0, True, "a", "m", None, poses=[["guarda_orologio", 0.6]], at=[along(7.0, -0.2)[0], GROUND, along(7.0, -0.2)[1]], yaw=yaw + 180),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "stazione-lungomare.png")
    # from the road, the bikes broadside before the parapet and the sea
    cam = along(4.2, 5.2)
    look = math.degrees(math.atan2(STREET[0], -STREET[1]))
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "%.2f" % cam[0], "67.6", "%.2f" % cam[1], "%.1f" % (look + 14), "7",
                    "giorno", shot, "1280", "720", "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-bici.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "In bici sul Lungomare Dante Alighieri"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
