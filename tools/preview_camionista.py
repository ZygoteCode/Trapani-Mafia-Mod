#!/usr/bin/env python3
"""
The player as a lorry driver of the islands, without the game (phase 19 [UL-42]): in the evening light the player's lorry with its blue curtains comes to
the end of the queue before the stern of the ferry, behind the lorries of the port; the drivers chat on the quay. The quay is the one CityPreviewTest wrote
(build/anteprime-citta/porto_roro); the lorries are the Blockbench projects.

    python -P -E tools/preview_camionista.py          reports/mestieri: camionista.png and its postcard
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
GROUND = 64.9


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    figures = []
    for k, (x, z) in enumerate(((-600.5, 372.4), (-593.5, 380.4), (-600.5, 356.4), (-593.5, 364.4), (-600.5, 340.6))):
        figures.append({"model": "porto/camion", "texture": "camion_%d" % (k % 3), "at": [x, GROUND, z], "yaw": 0})
    # the player's lorry, at the end of the left lane
    figures.append({"model": "veicoli/autocarro", "texture": "autocarro_0", "hide": [], "at": [-593.5, GROUND, 356.4], "yaw": 0})
    figures.append(citizen(random.Random(901), index, 0, False, "a", "m", None, worn="cappellino_blu", poses=[["chiacchiera", 0.4]], at=[-587.6, GROUND + 0.1, 364.0], yaw=80))
    figures.append(citizen(random.Random(902), index, 1, False, "e", "m", None, poses=[["braccia_conserte", 0.5]], at=[-586.4, GROUND + 0.1, 365.6], yaw=250))
    spec = os.path.join(OUT, "camionista-figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "camionista.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "porto_roro", "-579.5", "70.5", "347.0", "30", "9", "sera", shot, "1280", "720",
                    "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, os.path.join(REPORT, "cartolina-camionista.png"),
                    "Saluti da Trapani", "In coda per il traghetto delle isole"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
