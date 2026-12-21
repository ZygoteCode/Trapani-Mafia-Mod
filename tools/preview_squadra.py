#!/usr/bin/env python3
"""
The road crew of the Comune, without the game (phase 19 [UL-43]): in Via Fardella a pothole closed by two barriers, the workman who clears the broken asphalt
with the shovel, who gives a hand with the bucket of hot asphalt, the foreman who points at it, a neighbour with her arms folded on the pavement. The barriers
and the pothole go into a copy of the exported street as the blocks the mod puts there (SquadraStrade.close: three blocks before and after, the carriageway
raised under them); the people and their tools are the Blockbench projects.

    python -P -E tools/preview_squadra.py          reports/mestieri: squadra.png and its postcard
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
OUT = os.path.join(ROOT, "build", "anteprime-mestieri")
REPORT = os.path.join(ROOT, "reports", "mestieri")
SOURCE, COPY = "fardella2", "fardella_squadra"
X, Y, Z = 600, 64, -188


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()

    def put(state, x, y, z):
        if state not in palette:
            palette.append(state)
        arr[y - y0, z - z0, x - x0] = palette.index(state)
    put("trapani_mafia:asfalto_buca[altezza=2]", X, Y, Z)
    for x, way, dz in ((X - 3, "west", -1), (X + 3, "east", 1)):
        for part in range(2):
            put("trapani_mafia:asfalto[altezza=4]", x, Y, Z + dz * part)
            put("trapani_mafia:transenna[facing=%s,part=%d]" % (way, part), x, Y + 1, Z + dz * part)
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
    road, pave = 64.875, 65
    figures = [
        citizen(random.Random(951), index, 0, False, "a", "m", None, worn="elmetto_cantiere", hand="badile", poses=[["spala", 0.45]], at=[X + 0.2, road, Z + 2.0], yaw=170),
        citizen(random.Random(952), index, 1, False, "a", "m", None, hand="secchio_bitume", poses=[["porge", 0.5]], at=[X + 1.9, road, Z + 0.2], yaw=85),
        citizen(random.Random(953), index, 2, False, "e", "m", None, worn="elmetto_cantiere", poses=[["indica", 0.5]], at=[X + 1.0, road, Z - 1.6], yaw=50),
        citizen(random.Random(954), index, 3, True, "e", "m", None, poses=[["braccia_conserte", 0.5]], at=[X + 3.4, pave, Z + 3.9], yaw=140),
    ]
    spec = os.path.join(OUT, "squadra-figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "squadra.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "595.2", "67.5", "-188.9", "278", "21", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, os.path.join(REPORT, "cartolina-squadra.png"),
                    "Saluti da Trapani", "Con la squadra, a cunzari u fossu"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
