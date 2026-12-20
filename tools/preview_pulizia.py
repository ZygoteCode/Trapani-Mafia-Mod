#!/usr/bin/env python3
"""
The cleaning of the street at dawn, without the game (phase 19 [UL-34]): via Fardella with the temporary no-parking signs at the kerb since the evening
before, and the green sweeper coming along with its brushes turning. The street is the one CityPreviewTest wrote (build/anteprime-citta/fardella2); the
signs go into a copy of it as the blocks of the mod, the sweeper is its Blockbench project.

    python -P -E tools/preview_pulizia.py           reports/pulizia: pulizia-fardella.png and its postcard
"""
import gzip
import json
import os
import shutil
import struct
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tools"))
import preview_citta  # noqa: E402

OUT = os.path.join(ROOT, "build", "anteprime-pulizia")
REPORT = os.path.join(ROOT, "reports", "pulizia")
SOURCE, COPY = "fardella2", "fardella_pulizia"
SIGNS = [(599, -185), (607, -185)]


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    for x, z in SIGNS:
        for part, y in ((0, 65), (1, 66)):
            state = "trapani_mafia:divieto_pulizia[facing=north,part=%d]" % part
            if state not in palette:
                palette.append(state)
            arr[y - y0, z - z0, x - x0] = palette.index(state)
    h, d, w = arr.shape
    src = preview_citta.SRC
    with open(os.path.join(src, COPY + ".blocchi.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(palette) + "\n")
    with gzip.open(os.path.join(src, COPY + ".bin.gz"), "wb") as f:
        f.write(struct.pack(">6i", x0, y0, z0, w, h, d) + arr.astype(">i2").tobytes())
    for ending in (".scritte.json", ".vetrine.json"):
        if os.path.exists(os.path.join(src, SOURCE + ending)):
            shutil.copyfile(os.path.join(src, SOURCE + ending), os.path.join(src, COPY + ending))


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    build_copy()
    figures = [{"model": "pulizia/spazzatrice", "texture": "spazzatrice", "poses": [["spazza", 0.2]], "at": [606.5, 65, -189.8], "yaw": 90}]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "pulizia-fardella.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "594.6", "66.8", "-187.2", "262", "8", "sera", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-pulizia.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Via Fardella, la pulizia all'alba"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
