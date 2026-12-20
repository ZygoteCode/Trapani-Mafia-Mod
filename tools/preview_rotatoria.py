#!/usr/bin/env python3
"""
A roundabout of the new town at the evening peak, without the game (phase 19 [UL-15, UL-16]): one car going round, another stopped at the edge of the
ring waiting for it to pass, a third behind. The roundabout is one of the map, found by its shape (Rotatorie); the street is the one CityPreviewTest
wrote (build/anteprime-citta/rotatoria); the cars are the Blockbench project of the mod.

    python -P -E tools/preview_rotatoria.py         reports/traffico: rotatoria.png and its postcard
"""
import json
import os
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-traffico")
REPORT = os.path.join(ROOT, "reports", "traffico")
Y = 86.75


def car(texture, x, z, yaw):
    return {"model": "veicoli/utilitaria", "texture": texture, "hide": ["taxi_sign"], "at": [x, Y, z], "yaw": yaw}


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    figures = [
        car("utilitaria_0", 4545.0, 2267.0, 0),      # on the ring, going round towards the south
        car("utilitaria_2", 4567.6, 2255.8, 45),     # stopped at the edge, waiting
        car("utilitaria_1", 4571.4, 2251.6, 45),     # the one behind
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "rotatoria.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "rotatoria", "4563.0", "91.0", "2281.0", "150", "26", "sera", shot, "1280",
                    "720", "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-rotatoria.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "La rotatoria all'ora di punta"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
