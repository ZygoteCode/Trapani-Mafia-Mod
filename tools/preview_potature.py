#!/usr/bin/env python3
"""
The pruning of the erythrinas of Piazza Vittorio Veneto, without the game (phase 19 [UL-35]): on a winter morning the green bucket truck of the public
gardens by a tree of the square, the boom up over its crown, a third of the leaves already down and the cut branches in heaps at the foot of the trunk.
The square is the one CityPreviewTest wrote (build/anteprime-citta/governo2); the thinned crown and the heaps go into a copy of it as the blocks of the
mod, the truck is its Blockbench project in the green of the gardens.

    python -P -E tools/preview_potature.py          reports/potature: potatura-vittorio-veneto.png and its postcard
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

OUT = os.path.join(ROOT, "build", "anteprime-potature")
REPORT = os.path.join(ROOT, "reports", "potature")
SOURCE, COPY = "governo2", "governo_potatura"
TREE = (130, -81)
HEAPS = [(131, 67, -79), (128, 67, -82)]


def build_copy():
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    leaves = {i for i, n in enumerate(palette) if "foglie_" in n}
    air = palette.index("minecraft:air")
    taken = 0
    for x in range(TREE[0] - 6, TREE[0] + 7):
        for z in range(TREE[1] - 6, TREE[1] + 7):
            for y in range(68, 82):
                if arr[y - y0, z - z0, x - x0] in leaves and (x * 31 + y * 17 + z * 7) % 3 == 0:
                    arr[y - y0, z - z0, x - x0] = air
                    taken += 1
    state = "trapani_mafia:rami_potati[facing=north]"
    palette.append(state)
    for x, y, z in HEAPS:
        if arr[y - y0, z - z0, x - x0] == air:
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
    return taken


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    print("leaves down:", build_copy())
    green = os.path.relpath(os.path.join(ROOT, "src", "features", "vehicles", "client", "resources", "assets", "trapani_mafia", "textures", "entity", "luci",
                                         "cestello_verde.png"), ROOT).replace("\\", "/")
    figures = [{"model": "luci/cestello", "texture": green, "poses": [["sale", 5.9]], "at": [136.5, 67, -81.5], "yaw": 270}]
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "potatura-vittorio-veneto.png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "123.8", "68.9", "-71.6", "221", "-6", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    card = os.path.join(REPORT, "cartolina-potature.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, card, "Saluti da Trapani",
                    "Piazza Vittorio Veneto, si potano le eritrine"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
