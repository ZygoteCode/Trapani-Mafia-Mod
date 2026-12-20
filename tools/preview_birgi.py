#!/usr/bin/env python3
"""
The bus terminal when the shuttle of the airport comes in, without the game (phase 19 [UL-31]): the coach «BIRGI» at its bay under the shelters, the
travellers with their suitcases on the square, the white taxis at the rank, the clerk of the car hire at the desk by the shelters. The square is the one
CityPreviewTest wrote (build/anteprime-citta/terminal); vehicles and people are the Blockbench projects.

    python -P -E tools/preview_birgi.py          reports/birgi: terminal-navetta.png and its postcard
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
OUT = os.path.join(ROOT, "build", "anteprime-birgi")
REPORT = os.path.join(ROOT, "reports", "birgi")
ROAD, PAVE = 64.75, 65


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    figures = [{"model": "veicoli/utilitaria", "texture": "utilitaria_1", "hide": ["driver", "scuola", "istruttore"], "at": [x, ROAD, 446.5], "yaw": 90}
               for x in (1215.5, 1219.5, 1223.5)]
    figures.append({"model": "veicoli/autobus", "texture": "autobus_0", "hide": [], "at": [1231.0, ROAD, 438.0], "yaw": 180})
    for k, (x, z, yaw, female) in enumerate(((1226.6, 450.2, 100, True), (1228.0, 451.0, 80, False), (1222.4, 450.6, 120, False), (1233.5, 446.0, 160, True))):
        figures.append(citizen(random.Random(110 + k), index, k, female, "a", "m", None, hand="trolley", at=[x, PAVE, z], yaw=yaw))
    figures.append(citizen(random.Random(120), index, 6, True, "a", "m", None, poses=[["mostra", 0.4]], at=[1243.0, PAVE, 425.0], yaw=180))
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "terminal-navetta.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "terminal", "1216.5", "67.6", "421.0", "340", "8", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-birgi.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Al terminal arriva la navetta da Birgi"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
