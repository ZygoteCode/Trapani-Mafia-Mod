#!/usr/bin/env python3
"""
The walk of the Liberty and of the Novecento, without the game (phase 19 [UL-36]): on the square before Palazzo D'Alì a tourist lifts the camera to the
corbels of the main floor, another with the leaflet of the walk points at them, a guide of the town explains. The square is the one CityPreviewTest wrote
(build/anteprime-citta/dali); people are the Blockbench projects.

    python -P -E tools/preview_liberty.py [x y z yaw pitch]     reports/storia: percorso-liberty.png and its postcard
"""
import json
import os
import random
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402
import preview_citta  # noqa: E402
from preview_traslochi import citizen  # noqa: E402
import preview_traslochi  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-liberty")
REPORT = os.path.join(ROOT, "reports", "storia")


def main(args):
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    palette, blocks, (x0, y0, z0) = preview_citta.load("dali")

    def ground(x, z):
        column = blocks[:, int(z) - z0, int(x) - x0]
        for y in range(column.shape[0] - 1, -1, -1):
            if palette[column[y]].split("[")[0] not in ("minecraft:air", "minecraft:cave_air", "minecraft:light", "minecraft:structure_void"):
                return y0 + y + 1
        return y0

    camera = args[:5] if len(args) >= 5 else ["72.5", str(ground(72, -60) + 1.62), "-60.5", "128", "-14"]
    figures = [
        citizen(random.Random(301), index, 1, True, "a", "m", None, worn="cappello_paglia", hand="macchina_fotografica", poses=[["fotografa", 0.9]], at=[64.5, ground(64, -69), -69.0], yaw=135),
        citizen(random.Random(302), index, 2, False, "a", "m", None, hand="opuscolo", poses=[["indica", 0.8]], at=[66.8, ground(66, -71), -71.6], yaw=125),
        citizen(random.Random(303), index, 3, False, "e", "m", None, poses=[["chiacchiera", 0.5]], at=[61.2, ground(61, -67), -67.6], yaw=255),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "percorso-liberty.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "dali", *camera, "giorno", shot, "1280", "720", "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-liberty.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Il percorso Liberty e Novecento"], check=True)
    print(shot)


if __name__ == "__main__":
    main(sys.argv[1:])
