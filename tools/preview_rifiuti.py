#!/usr/bin/env python3
"""
The collection at dawn, without the game (phase 19 [UL-1, UL-2]): in via Fardella the green truck of the collection stopped by the kerb, the lifter up
over the hopper, the two operators on the steps at the back; the brown bins of the wet waste by the front doors. The street is the one CityPreviewTest wrote
(build/anteprime-citta/fardella2); truck, operators and bins are the Blockbench projects of the mod.

    python -P -E tools/preview_rifiuti.py            reports/rifiuti: raccolta-fardella.png and its postcard
"""
import json
import os
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-rifiuti")
REPORT = os.path.join(ROOT, "reports", "rifiuti")


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    figures = [
        # heading west this time, the doors of the south side on its left: the lifter up with a bin
        {"model": "rifiuti/compattatore", "texture": "compattatore", "poses": [["svuota", 1.15], ["viaggio", 0.1]], "at": [601.5, 65, -187.3], "yaw": 90},
    ]
    # the bins out by the doors: brown, it is the day of the wet waste
    for x in (593, 596, 599, 604, 607, 611):
        figures.append({"model": "strada/mastello", "texture": "mastello_marrone", "at": [x, 65, -185], "yaw": 180})
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "raccolta-fardella.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "fardella2", "609.2", "67.1", "-189.9", "66", "8", "sera", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-raccolta.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani", "Via Fardella, la raccolta all'alba"],
                   check=True)
    print(shot)
    print(card)


if __name__ == "__main__":
    main()
