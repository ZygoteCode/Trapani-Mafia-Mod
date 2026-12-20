#!/usr/bin/env python3
"""
The water tanker on a day of the turns, without the game (phase 19 [UL-7]): in Sant'Alberto, a quarter without water that day, the tanker of the
Protezione civile stands by the corner with its valve open; at the hose a neighbour fills her jerrycan, behind her the queue on the pavement with the
empty jerrycans, two who argue about who came first, an old lady at the end. The street is the one CityPreviewTest wrote (build/anteprime-citta/salberto);
the tanker, the people and the jerrycans are the Blockbench projects of the mod.

    python -P -E tools/preview_autobotte.py          reports/acqua: autobotte-santalberto.png and its postcard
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
OUT = os.path.join(ROOT, "build", "anteprime-autobotte")
REPORT = os.path.join(ROOT, "reports", "acqua")


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    rng = random.Random(41)
    figures = [
        # the tanker on the street, heading north, its valve towards the queue
        {"model": "acqua/autobotte", "texture": "autobotte", "poses": [["eroga", 0.6]], "at": [2095.5, 65.75, 235.0], "yaw": 180},
        # at the hose
        citizen(rng, index, 0, True, "a", "m", None, hand="tanica", at=[2096.2, 65.75, 239.3], yaw=185),
        # the queue on the pavement, each with the empty jerrycan; the two who argue
        citizen(rng, index, 1, False, "a", "m", None, hand="tanica", at=[2100.4, 66, 240.2], yaw=170),
        citizen(rng, index, 2, True, "a", "m", None, hand="tanica", poses=[["chiacchiera", 0.5]], at=[2100.6, 66, 241.7], yaw=120),
        citizen(rng, index, 3, False, "a", "m", None, hand="tanica", poses=[["chiacchiera", 1.1]], at=[2101.8, 66, 242.2], yaw=280),
        citizen(rng, index, 4, False, "e", "m", None, hand="tanica", worn="coppola", at=[2100.5, 66, 244.0], yaw=185),
        citizen(rng, index, 5, True, "e", "m", None, hand="tanica", at=[2100.8, 66, 245.6], yaw=175),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "autobotte-santalberto.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "salberto", "2088.4", "67.6", "244.0", "232", "6", "giorno", shot, "1280",
                    "720", "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-autobotte.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Sant'Alberto, la fila all'autobotte"], check=True)
    print(shot)
    print(card)


if __name__ == "__main__":
    main()
