#!/usr/bin/env python3
"""
A player in the place of an officer, without the game (phase 19 [UL-44]): in the middle of the crossing of Via Giuseppe Mazzini and Via Marinella, one of the
four the officers of the town keep, with the cap and the paddle, turned along Via Marinella: its cars see the front or the back and wait, those of Via Mazzini
see the side and go. On the corner the officer who gave the place has his coffee. The crossing is the one CityPreviewTest wrote (build/anteprime-citta/incrocio);
cars and people are the Blockbench projects.

    python -P -E tools/preview_vigile.py          reports/mestieri: vigile.png and its postcard
"""
import json
import os
import random
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402
from preview_traslochi import citizen  # noqa: E402
import preview_traslochi  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-mestieri")
REPORT = os.path.join(ROOT, "reports", "mestieri")
ROAD, PAVE = 63.875, 64


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    car = lambda k, x, z, yaw: {"model": "veicoli/utilitaria", "texture": "utilitaria_%d" % k, "hide": ["taxi_sign", "scuola", "istruttore"], "at": [x, ROAD, z], "yaw": yaw}  # noqa: E731
    figures = [
        # Via Marinella waits, both ways; Via Mazzini goes
        car(2, 423.6, 240.4, 270), car(3, 418.2, 240.5, 270), car(0, 441.0, 237.0, 90),
        car(1, 429.6, 231.0, 0), {"model": "veicoli/motorino", "texture": "motorino_1", "hide": [], "at": [433.8, ROAD, 246.0], "yaw": 180},
        citizen(random.Random(971), index, 0, False, "a", "m", None, worn="berretto_vigile", hand="paletta_vigile", poses=[["alt", 0.55]], at=[431.5, ROAD, 238.9], yaw=90),
        citizen(random.Random(972), index, 1, False, "e", "m", None, code="vigile", worn="berretto_vigile", hand="tazzina", poses=[["chiacchiera", 0.3]], at=[427.0, PAVE, 245.2], yaw=170),
        citizen(random.Random(973), index, 2, True, "a", "m", None, poses=[["mani_dietro", 0.5]], at=[425.8, PAVE, 234.2], yaw=300),
    ]
    spec = os.path.join(OUT, "vigile-figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "vigile.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "incrocio", "424.6", "67.2", "247.6", "221", "16", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, os.path.join(REPORT, "cartolina-vigile.png"),
                    "Saluti da Trapani", "Alt! All'incrocio di via Mazzini"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
