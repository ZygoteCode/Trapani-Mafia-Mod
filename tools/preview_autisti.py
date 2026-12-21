#!/usr/bin/env python3
"""
The player at the wheel, without the game (phase 19 [UL-41]): at the bus terminal the bus of a run at its bay, the small electric pollicino beside it, the
white taxi of a shift with its sign at the rank, the dispatcher of the invented «Trasporti Drepano» pointing the way, the people under the shelters. The
square is the one CityPreviewTest wrote (build/anteprime-citta/terminal).

    python -P -E tools/preview_autisti.py          reports/mestieri: autisti.png and its postcard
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
ROAD, PAVE = 64.75, 65


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    figures = [
        {"model": "veicoli/autobus", "texture": "autobus_0", "hide": [], "at": [1228.0, ROAD, 435.8], "yaw": 180},
        {"model": "veicoli/minibus", "texture": "minibus_0", "hide": [], "at": [1216.6, ROAD, 437.0], "yaw": 180},
        {"model": "veicoli/utilitaria", "texture": "utilitaria_1", "hide": ["scuola", "istruttore"], "at": [1219.5, ROAD, 446.5], "yaw": 90},
        citizen(random.Random(801), index, 0, False, "e", "m", None, worn="cappellino_blu", poses=[["indica", 0.5]], at=[1236.6, PAVE, 431.0], yaw=150),
        citizen(random.Random(802), index, 1, True, "a", "m", None, poses=[["guarda_orologio", 0.5]], at=[1237.6, PAVE, 427.0], yaw=110),
        citizen(random.Random(803), index, 2, False, "a", "m", None, poses=[["telefono", 0.5]], at=[1239.0, PAVE, 433.4], yaw=200),
        citizen(random.Random(804), index, 3, True, "e", "m", None, hand="bastone", at=[1238.2, PAVE, 429.6], yaw=140),
    ]
    spec = os.path.join(OUT, "autisti-figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "autisti.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "terminal", "1222.5", "67.4", "419.5", "330", "7", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, os.path.join(REPORT, "cartolina-autisti.png"),
                    "Saluti da Trapani", "Al volante per la Trasporti Drepano"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
