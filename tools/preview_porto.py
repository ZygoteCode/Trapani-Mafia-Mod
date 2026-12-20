#!/usr/bin/env python3
"""
The evening of the ro-ro ferry at the port, without the game (phase 19 [UL-27]): before the stern of the «Drepanum», the ferry of the islands lying at the
quay, six lorries without a brand wait in two lanes on the quay for the night crossing, the first goes up the ramp into the hold. The quay is the one
CityPreviewTest wrote (build/anteprime-citta/porto_roro); the lorries are the Blockbench project of the mod.

    python -P -E tools/preview_porto.py          reports/porto: imbarco-sera.png and its postcard
"""
import json
import os
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-porto")
REPORT = os.path.join(ROOT, "reports", "porto")
GROUND = 64.9


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    figures = []
    for k, (x, z) in enumerate(((-600.5, 372.4), (-593.5, 380.4), (-600.5, 356.4), (-593.5, 364.4), (-600.5, 340.6), (-593.5, 348.4))):
        figures.append({"model": "porto/camion", "texture": "camion_%d" % (k % 3), "at": [x, GROUND, z], "yaw": 0})
    # the first one going up the ramp into the hold
    figures.append({"model": "porto/camion", "texture": "camion_1", "at": [-597.0, GROUND + 0.4, 393.0], "yaw": 0})
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "imbarco-sera.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "porto_roro", "-579.5", "70.5", "347.0", "30", "9", "sera", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-porto.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Al porto, i camion per il traghetto della notte"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
