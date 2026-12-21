#!/usr/bin/env python3
"""
The coaches of the towns at the Terminal at half past seven, without the game (phase 20 [PV-6]): two of «Autolinee Poiana» in their bays, the one that stands in for the
trains, students and workers who get off with their backpacks, who waits. The place is the one CityPreviewTest wrote (build/anteprime-citta/terminal_corriere);
coaches and people are the Blockbench projects.

    TRAPANI_ANTEPRIMA="terminal_corriere:1172,392,1268,474" TRAPANI_ORA="4:7.4" ./gradlew test --rerun --tests "*CityPreviewTest.buildsTheStreets"
    python -P -E tools/preview_corriere.py          reports/provincia: corriere-terminal.png and its postcard
"""
import json
import math
import os
import random
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402
import preview_citta  # noqa: E402
import preview_traslochi  # noqa: E402
from preview_traslochi import citizen  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-corriere")
REPORT = os.path.join(ROOT, "reports", "provincia")
SOURCE = "terminal_corriere"
BAYS = ((1211.5, 437.6), (1217, 437), (1222.5, 436.4), (1228, 435.8))


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    names = [s.split("[")[0] for s in palette]

    def ground(x, z):
        col = arr[:, math.floor(z) - z0, math.floor(x) - x0]
        for y in range(9, 0, -1):
            n = names[col[y]]
            if not any(k in n for k in ("air", "riga_", "striscia_", "cartello", "foglie", "leaves", "palma", "lampione", "pensilina", "palina", "panchina", "tenda")):
                return y0 + y + (0.875 if "asfalto" in n else 1.0)
        return y0 + 4.0

    def at(x, z):
        return [x, ground(x, z), z]
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    rng = random.Random(2016)
    figures = []
    for (x, z), livery in zip(BAYS, ("corriera_0", "corriera_0", None, "corriera_3")):
        if livery:
            figures.append({"model": "veicoli/corriera", "texture": livery, "at": at(x, z), "yaw": 180})
    figures.append({"model": "veicoli/autobus", "texture": "autobus_1", "at": at(*BAYS[2]), "yaw": 180})
    # who gets off: by the front doors, on the right of each coach, and towards the shelters
    people = [
        (1214.0, 433.4, 90, True, "t", "chiacchiera", 0.4), (1214.7, 432.2, -60, False, "t", "alt", 0.0), (1219.4, 432.6, 120, False, "t", "telefono", 0.6),
        (1220.2, 430.4, 175, True, "a", "mani_dietro", 0.4), (1218.8, 429.2, -20, False, "a", "indica", 0.7), (1215.6, 429.6, 160, True, "y", "guarda_orologio", 0.5),
        (1230.6, 431.6, 60, False, "e", "braccia_conserte", 0.5), (1231.6, 430.2, 200, True, "a", "chiacchiera", 0.9),
    ]
    for k, (x, z, yaw, female, age, pose, t) in enumerate(people):
        who = citizen(rng, index, k, female, age, "m", None, poses=[[pose, t]], at=at(x, z), yaw=yaw)
        if age in "ty":  # the students with the backpack
            who["hide"] = [p for p in who["hide"] if p != "zaino"]
        figures.append(who)
    spec = os.path.join(OUT, "corriere-figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "corriere-terminal.png")
    cx, cz = 1210.6, 425.4
    look = (1218.6, 434.6)
    yaw = math.degrees(math.atan2(-(look[0] - cx), look[1] - cz))
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), SOURCE, "%.2f" % cx, "%.2f" % (ground(cx, cz) + 2.3), "%.2f" % cz, "%.1f" % yaw, "3", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, os.path.join(REPORT, "cartolina-corriere.png"), "Saluti da Trapani", "La corriera delle sette e venticinque"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
