#!/usr/bin/env python3
"""
The looks of the quarters, without the game (phase 19 [UL-37]): the porticoes of a block of Cappuccinelli and the verandas of Fontanelle Sud, as the generator
of the town builds them (CityPreviewTest wrote build/anteprime-citta/capp and font). The camera finds by itself the front with most of the pieces and stands
before it in the street, with a few people of the quarter.

    python -P -E tools/preview_quartieri.py          reports/quartieri: cappuccinelli-portici.png, fontanelle-verande.png and their postcards
"""
import json
import math
import os
import random
import subprocess
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402
import preview_citta  # noqa: E402
from preview_traslochi import citizen  # noqa: E402
import preview_traslochi  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-quartieri")
REPORT = os.path.join(ROOT, "reports", "quartieri")
EMPTY = ("minecraft:air", "minecraft:cave_air", "minecraft:light", "minecraft:structure_void")
WAY = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
YAW = {"north": 0, "south": 180, "west": 270, "east": 90}  # the yaw of the camera that looks at a front facing so


def aim(name, piece, distance):
    """Where to stand to see the front with most of a piece: the middle of the biggest group facing one way, and the street before it."""
    palette, blocks, (x0, y0, z0) = preview_citta.load(name)
    best = None
    for facing, (dx, dz) in WAY.items():
        ids = [i for i, s in enumerate(palette) if piece in s and "facing=" + facing in s]
        if not ids:
            continue
        ys, zs, xs = np.nonzero(np.isin(blocks, ids))
        pts = np.stack([xs + x0, zs + z0], 1)
        for k in range(0, len(pts), max(1, len(pts) // 60)):
            near = np.sum(np.hypot(*(pts - pts[k]).T) < 10)
            if best is None or near > best[0]:
                best = (near, facing, pts[k], int(ys.min()) + y0)
    _, facing, (px, pz), low = best
    dx, dz = WAY[facing]
    cx, cz = px + dx * distance, pz + dz * distance

    def ground(x, z, under=None):
        """The top of the ground at a column; under a height, the first floor below it (the pavement under a portico, not its slab)."""
        column = blocks[:, int(z) - z0, int(x) - x0]
        for y in range(column.shape[0] - 1 if under is None else min(column.shape[0] - 1, under - y0), -1, -1):
            if palette[column[y]].split("[")[0] not in EMPTY:
                return y0 + y + 1
        return y0

    return facing, (float(px), float(pz)), (cx + 0.5, cz + 0.5), ground


def shot(name, piece, distance, title, out, people):
    facing, (px, pz), (cx, cz), ground = aim(name, piece, distance)
    dx, dz = WAY[facing]
    index = gen_aspetti.everything()
    figures = []
    for k, (along, out_of, female, age, pose, hand) in enumerate(people):
        # along the front (to its right as seen from the street) and out of it
        rx, rz = -dz, dx
        x, z = px + dx * out_of + rx * along + 0.5, pz + dz * out_of + rz * along + 0.5
        street = ground(cx, cz)
        figures.append(citizen(random.Random(400 + k), index, k, female, age, "m", None, hand=hand, poses=[[pose, 0.5]] if pose else [], at=[x, ground(x, z, street + 2), z],
                               yaw=(YAW[facing] + 180 + random.Random(k).uniform(-60, 60)) % 360))
    spec = os.path.join(OUT, name + "-figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    eye = ground(cx, cz) + 1.62
    path = os.path.join(REPORT, out + ".png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), name, str(cx), str(eye), str(cz), str(YAW[facing]), "-12", "giorno",
                    path, "1280", "720", "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), path, os.path.join(REPORT, "cartolina-" + out + ".png"),
                    "Saluti da Trapani", title], check=True)
    print(path)


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    shot("capp", "pilastro_portico", 13, "I portici di Cappuccinelli", "cappuccinelli-portici",
         [(-2, 1.2, False, "e", "chiacchiera", None), (-1, 1.4, True, "e", "chiacchiera", None), (3, 2.5, False, "c", None, None)])
    shot("font", "veranda_bassa", 18, "Le verande di Fontanelle Sud", "fontanelle-verande",
         [(1, 2.0, True, "a", "chiacchiera", None), (-3, 3.0, False, "a", "telefono", None)])


if __name__ == "__main__":
    main()
