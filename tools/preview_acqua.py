#!/usr/bin/env python3
"""
The tanks on the roofs, without the game (phase 19 [UL-5, UL-6]): on a terrace of Sant'Alberto, beside the tank the city generator put there, the ones
the hardware shop sells when the water goes by turns — the big horizontal one on its cradles, the white one as tall as a man, the small blue one — and the
autoclave with its gauge. The roofs are those CityPreviewTest wrote (build/anteprime-citta/salberto); the pieces go into a copy of them as the blocks of
the mod.

    python -P -E tools/preview_acqua.py             reports/acqua: serbatoi-tetto.png and its postcard
"""
import gzip
import os
import shutil
import struct
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tools"))
import preview_citta  # noqa: E402

REPORT = os.path.join(ROOT, "reports", "acqua")
SOURCE, COPY = "salberto", "salberto_serbatoi"
PIECES = [
    ("trapani_mafia:serbatoio_grande[facing=north,part=0]", 2110, 77, 241),
    ("trapani_mafia:serbatoio_grande[facing=north,part=1]", 2111, 77, 241),
    ("trapani_mafia:serbatoio_medio[facing=north,part=0]", 2116, 77, 236),
    ("trapani_mafia:serbatoio_medio[facing=north,part=1]", 2116, 78, 236),
    ("trapani_mafia:serbatoio_piccolo[facing=east]", 2110, 77, 236),
    ("trapani_mafia:autoclave[facing=west]", 2116, 77, 241),
]


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    for state, x, y, z in PIECES:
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
    os.makedirs(REPORT, exist_ok=True)
    build_copy()
    shot = os.path.join(REPORT, "serbatoi-tetto.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "2114.6", "79.6", "245.4", "172", "18", "giorno", shot, "1280", "720"],
                   check=True)
    card = os.path.join(REPORT, "cartolina-serbatoi.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Sant'Alberto, i serbatoi sui tetti"], check=True)
    print(shot)
    print(card)


if __name__ == "__main__":
    main()
