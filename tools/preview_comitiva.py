#!/usr/bin/env python3
"""
An evening out in comitiva, without the game (phase 16 [NC-31]): three friends walking with the player along the seafront by night, talking with their
hands, one with the paper cone of calia e simenza. The street is the one CityPreviewTest wrote (build/anteprime-citta/lungomare); people, gestures
and the cone are the Blockbench projects of the mod.

    python -P -E tools/preview_comitiva.py            reports/comitiva: comitiva-lungomare.png and its postcard
"""
import json
import os
import random
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-comitiva")
REPORT = os.path.join(ROOT, "reports", "comitiva")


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
    rng = random.Random(31)
    step = lambda k: {"right_leg": [18 * k, 0, 0], "left_leg": [-18 * k, 0, 0]}  # noqa: E731
    yaw = 241
    figures = [
        person(rng, index, 0, False, "y", poses=[["chiacchiera", 1.2]], at=[-160.0, 68, -20.9], yaw=yaw + 12, turn=step(1)),
        person(rng, index, 1, True, "y", poses=[["chiacchiera", 2.6]], at=[-161.2, 68, -19.6], yaw=yaw - 8, turn=step(-1)),
        person(rng, index, 2, False, "y", hand="cono_calia", at=[-158.7, 68, -22.2], yaw=yaw + 30, turn=step(1)),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "comitiva-lungomare.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "lungomare", "-154.6", "69.55", "-23.5", "61", "7", "sera", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-comitiva.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani", "In comitiva sul lungomare, la sera"],
                   check=True)
    print(shot)
    print(card)


if __name__ == "__main__":
    main()
