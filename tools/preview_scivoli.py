#!/usr/bin/env python3
"""
The kerb ramps of the crossings, without the game (phase 19 [UL-39]): at both ends of the zebra stripes the kerb comes down to the carriageway with the
yellow tactile paving of the warning, a strip of it on the pavement; an old lady with her stick crosses, a man waits. The street is the one CityPreviewTest
wrote (build/anteprime-citta/scivoli): the ramps are those the generator lays.

    python -P -E tools/preview_scivoli.py          reports/accessibilita: scivoli.png and its postcard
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
OUT = os.path.join(ROOT, "build", "anteprime-accessibilita")
REPORT = os.path.join(ROOT, "reports", "accessibilita")


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    figures = [
        citizen(random.Random(601), index, 0, True, "e", "m", None, hand="bastone", at=[668.6, 64.875, -116.2], yaw=270),
        citizen(random.Random(602), index, 1, False, "a", "m", None, poses=[["guarda_orologio", 0.5]], at=[673.4, 65, -114.6], yaw=95),
        citizen(random.Random(603), index, 2, True, "a", "m", None, poses=[["telefono", 0.5]], at=[663.6, 65, -118.4], yaw=300),
    ]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "scivoli.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "scivoli", "662.5", "67.9", "-109.0", "200", "26", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, os.path.join(REPORT, "cartolina-scivoli.png"),
                    "Saluti da Trapani", "Gli scivoli degli attraversamenti"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
