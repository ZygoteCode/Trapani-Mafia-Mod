#!/usr/bin/env python3
"""
The driving school of the game, without the game (phase 19 [UL-22]): «Autoscuola Libeccio» off Via Fardella with its board, the car with «SCUOLA GUIDA»
on the roof and the blue stripe stopped by the kerb, a learner at the wheel and the instructor in the other seat; at the door a young woman with the
pink learner permit waits for her turn, and her friend. The street is the one CityPreviewTest wrote (build/anteprime-citta/autoscuola); the car and the
people are the Blockbench projects of the mod.

    python -P -E tools/preview_patente.py          reports/patente: autoscuola.png and its postcard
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
OUT = os.path.join(ROOT, "build", "anteprime-patente")
REPORT = os.path.join(ROOT, "reports", "patente")


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    rng = random.Random(22)
    figures = [
        # the car of the school leaving for a lesson, heading north in its lane: the learner at the wheel, the instructor beside
        {"model": "veicoli/utilitaria", "texture": "utilitaria_1", "hide": ["taxi_sign"], "at": [942.9, 64.75, -149.0], "yaw": 180},
        citizen(rng, index, 0, True, "a", "m", None, hand="foglio_rosa", at=[937.1, 65, -151.6], yaw=100),
        citizen(rng, index, 1, False, "a", "m", None, poses=[["chiacchiera", 0.6]], at=[936.8, 65, -153.0], yaw=160),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "autoscuola.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "autoscuola", "946.6", "66.9", "-158.0", "32", "8", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-autoscuola.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani", "A scuola guida in via Fardella"],
                   check=True)
    print(shot)


if __name__ == "__main__":
    main()
