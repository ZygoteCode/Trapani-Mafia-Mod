#!/usr/bin/env python3
"""
The player as a courier, without the game (phase 19 [UL-40]): the motocarro of the firm double-parked with its hazard lights, the courier with the box at
the door by the house number, the lady who comes down to take it; a passer-by. The street is the one CityPreviewTest wrote (build/anteprime-citta/scivoli).

    python -P -E tools/preview_corriere.py          reports/mestieri: corriere.png and its postcard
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


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    figures = [
        {"model": "veicoli/motocarro", "texture": "motocarro_0", "hide": ["load", "ombrellone"], "at": [668.4, 64.875, -104.5], "yaw": 180},
        citizen(random.Random(701), index, 0, False, "a", "m", None, worn="cappellino_blu", hand="scatola_trasloco", poses=[["porta", 0.5]], at=[663.3, 65, -99.6], yaw=255),
        citizen(random.Random(702), index, 1, True, "e", "m", None, poses=[["chiacchiera", 0.6]], at=[662.2, 65, -101.6], yaw=95),
        citizen(random.Random(703), index, 2, False, "a", "m", None, poses=[["telefono", 0.5]], at=[665.2, 65, -113.0], yaw=10),
    ]
    spec = os.path.join(OUT, "corriere-figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "corriere.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "scivoli", "666.4", "66.7", "-93.2", "152", "4", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, os.path.join(REPORT, "cartolina-corriere.png"),
                    "Saluti da Trapani", "Il giro del corriere"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
