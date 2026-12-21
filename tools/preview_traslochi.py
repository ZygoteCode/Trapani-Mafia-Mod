#!/usr/bin/env python3
"""
The morning of a move, without the game (phase 16): in via Fardella the removal van parked by the kerb with its back doors open, the boxes on the
pavement by the front door, who has just arrived carrying a box from the van to the door, the other one at the back of the van, and a neighbour of the
building with his cap who has come down to see. The street is the one CityPreviewTest wrote (build/anteprime-citta/fardella2, both sides of the street); the van, the boxes, the
people and the box in the arms are the Blockbench projects of the mod.

    python -P -E tools/preview_traslochi.py            build/anteprime-traslochi: the figures, reports/traslochi/trasloco-fardella.png and its postcard
"""
import json
import os
import random
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-traslochi")
REPORT = os.path.join(ROOT, "reports", "traslochi")
# olive and brown, as Aspetto draws who comes from the other side of the sea (Origine.skin 1)
OLIVE = ["#D7A67E", "#C8956C", "#B78458", "#A06E48", "#87593A", "#C8956C", "#B78458", "#A06E48"]


def citizen(rng, index, n, female, age, weather, tones=None, code="civile", **more):
    saved = gen_aspetti.TONES
    if tones:
        gen_aspetti.TONES = tones
    try:
        skin, parts = gen_aspetti.one(rng, index, female, age, weather, code)
    finally:
        gen_aspetti.TONES = saved
    path = os.path.join(OUT, "pelle_%d.png" % n)
    skin.save(path)
    size = (0.92 if female else 0.98)
    return dict({"model": "personaggi/cittadino", "texture": os.path.relpath(path, ROOT).replace("\\", "/"),
                 "hide": gen_aspetti.hidden(parts) + (["right_arm_slim"] if female else []), "scale": 0.9375 * size}, **more)


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    rng = random.Random(24)
    step = {"right_leg": [22, 0, 0], "left_leg": [-22, 0, 0]}
    figures = [
        # the van on the near side of the street, heading east, the door of the building on its right
        {"model": "traslochi/furgone_traslochi", "texture": "furgone_traslochi", "poses": [["aperto", 1.4]], "at": [600.7, 65, -187.25], "yaw": 270},
        # the boxes on the pavement, by the door
        {"model": "traslochi/pila_scatoloni", "at": [595, 65, -184], "yaw": 180},
        {"model": "traslochi/scatolone_aperto", "at": [596, 65, -185], "yaw": 180},
        {"model": "traslochi/scatolone", "at": [600, 65, -184], "yaw": 180},
        # who has arrived: one carries a box to the door, the other takes one from the van
        citizen(rng, index, 0, False, "a", "m", OLIVE, poses=[["porta", 0.6]], hand="scatola_trasloco", at=[598.4, 65, -184.3], yaw=330, turn=step),
        citizen(rng, index, 1, True, "a", "m", OLIVE, poses=[["porta", 0.2]], hand="scatola_trasloco", at=[596.6, 65, -185.6], yaw=300),
        # the neighbour who has come down to say welcome
        citizen(random.Random(7), index, 2, False, "e", "m", None, poses=[["chiacchiera", 0.8]], worn="coppola", at=[600.3, 65, -183.2], yaw=75),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "trasloco-fardella.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "fardella2", "606.8", "67.0", "-185.0", "84", "8", "giorno", shot,
                    "1280", "720", "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-trasloco.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Via Fardella, il giorno del trasloco"], check=True)
    print(shot)
    print(card)


if __name__ == "__main__":
    main()
