#!/usr/bin/env python3
"""
The street light that fails, without the game (phase 19 [UL-33]): via Fardella at night with one lamp post gone dark among the others, a well of shadow
on the pavement; and in the morning the truck of the electricians under it, the boom up and the electrician in the basket. The street is the one
CityPreviewTest wrote (build/anteprime-citta/fardella2); the dark post is the same block put out (lit=false) in a copy of it, the truck its Blockbench
project.

    python -P -E tools/preview_luci.py              reports/luci: lampione-spento.png, cestello-fardella.png and the postcard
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

OUT = os.path.join(ROOT, "build", "anteprime-luci")
REPORT = os.path.join(ROOT, "reports", "luci")
SOURCE, COPY = "fardella2", "fardella_luce_spenta"
DARK = (601, 65, -185)


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    x, y, z = DARK
    for k in range(10):
        state = palette[arr[y + k - y0, z - z0, x - x0]]
        if "lampione" not in state:
            continue
        name, props = preview_citta.parse(state)
        props = dict(props, lit="false")
        out = name + "[" + ",".join("%s=%s" % (key, props[key]) for key in sorted(props)) + "]"
        if out not in palette:
            palette.append(out)
        arr[y + k - y0, z - z0, x - x0] = palette.index(out)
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
    night = os.path.join(REPORT, "lampione-spento.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "606.2", "66.9", "-188.9", "72", "14", "notte", night, "1280", "720"],
                   check=True)
    figures = [{"model": "luci/cestello", "texture": "cestello", "poses": [["sale", 5.9]], "at": [598.5, 64.8, -187.6], "yaw": 270}]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    day = os.path.join(REPORT, "cestello-fardella.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "609.5", "67.0", "-189.4", "70", "-4", "giorno", day, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-luci.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), night, card, "Saluti da Trapani",
                    "Via Fardella, il lampione spento"], check=True)
    print(night)
    print(day)


if __name__ == "__main__":
    main()
