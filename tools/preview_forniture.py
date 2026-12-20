#!/usr/bin/env python3
"""
The morning supply of a greengrocer of the old town, without the game (phase 19 [UL-12]): at seven the van of the supplies stands on the street by the
little square of slabs, the side door open; the driver carries the box of the morning to the shop «Frutta e verdura», the greengrocer signs the delivery
note at the door. The square is the one CityPreviewTest wrote (build/anteprime-citta/fruttivendolo); the van and the people are the Blockbench projects.

    python -P -E tools/preview_forniture.py          reports/forniture: rifornimento.png and its postcard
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
OUT = os.path.join(ROOT, "build", "anteprime-forniture")
REPORT = os.path.join(ROOT, "reports", "forniture")


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    figures = [
        {"model": "corrieri/furgone_corriere", "texture": "furgone_corriere_3", "poses": [["aperto", 1.2]], "at": [-47.6, 70.75, 126.4], "yaw": 51},
        citizen(random.Random(81), index, 0, False, "a", "m", None, hand="scatola_trasloco", at=[-51.0, 71, 131.2], yaw=100),
        citizen(random.Random(82), index, 1, True, "a", "m", None, poses=[["scrive", 0.4]], at=[-52.4, 71, 133.4], yaw=280),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "rifornimento.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "fruttivendolo", "-41.6", "72.5", "129.8", "88", "8", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-forniture.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Le sette del mattino, arriva la frutta"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
