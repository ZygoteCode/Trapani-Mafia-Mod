#!/usr/bin/env python3
"""
The tow truck one sees coming, without the game (phase 16): in via Fardella the truck of the road assistance stopped before a broken-down car, its bed
slid back and down to the road, the amber bar on; the car waits behind it for the winch, the warning triangle further back; the man of the tow truck by
the bed, the owner looking on with folded arms. The street is the one CityPreviewTest wrote (build/anteprime-citta/fardella2); truck, car, triangle and
people are the Blockbench projects of the mod, placed where Soccorso puts them.

    python -P -E tools/preview_soccorso.py            reports/soccorso: soccorso-fardella.png and its postcard
"""
import json
import os
import random
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-soccorso")
REPORT = os.path.join(ROOT, "reports", "soccorso")
TRUCK = (604.0, -187.3)


def person(rng, index, n, female, age, **more):
    skin, parts = gen_aspetti.one(rng, index, female, age, "m")
    path = os.path.join(OUT, "pelle_%d.png" % n)
    skin.save(path)
    return dict({"model": "personaggi/cittadino", "texture": os.path.relpath(path, ROOT).replace("\\", "/"),
                 "hide": gen_aspetti.hidden(parts) + (["right_arm_slim"] if female else []), "scale": 0.9375 * (0.92 if female else 0.98)}, **more)


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    rng = random.Random(16)
    x, z = TRUCK
    figures = [
        # heading east: the bed down behind it, the car behind the bed, facing the same way, the triangle further back
        {"model": "soccorso/carro_attrezzi", "texture": "carro_attrezzi", "poses": [["inclina", 1.45], ["viaggio", 0.1]], "at": [x, 65, z], "yaw": 270},
        {"model": "veicoli/utilitaria", "texture": "utilitaria_0", "hide": ["taxi_sign", "driver"], "at": [x - 6.05, 65, z], "yaw": 270},
        {"model": "soccorso/triangolo_emergenza", "at": [x - 10.8, 65, z - 0.5], "yaw": 180},
        person(rng, index, 0, False, "a", poses=[["tira_corda", 0.4]], worn="cappellino_rosso", at=[x - 3.2, 65, z - 1.6], yaw=300),
        person(rng, index, 1, True, "a", poses=[["braccia_conserte", 1.0]], at=[x - 6.4, 65, z + 2.2], yaw=150),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "soccorso-fardella.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "fardella2", "613.2", "67.4", "-190.9", "76", "9", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-soccorso.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani", "Via Fardella, arriva il carro attrezzi"],
                   check=True)
    print(shot)
    print(card)


if __name__ == "__main__":
    main()
