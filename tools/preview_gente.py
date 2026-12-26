#!/usr/bin/env python3
"""
The people the game puts in a place, for the pictures without the game: those GenteAnteprimaTest wrote (who they are, how they look, what they have in their hands, what they
do), each on a free spot of the streets, of the square or of the field CityPreviewTest wrote, near where they are bound for. The list goes to tools/preview_strada.py.

    $env:TRAPANI_GENTE = "salemi:-14000,300,-13800,500@8:19"
    .\\gradlew.bat test --rerun --tests "*GenteAnteprimaTest" -i
    python -P -E tools/preview_gente.py salemi salemi x z radius [most]      people, place, round where; prints the path of the list, build/anteprime-gente/salemi-figure.json
    python -P -E tools/preview_strada.py salemi x y z yaw pitch sera out.png 1280 720 figure=build/anteprime-gente/salemi-figure.json
"""
import json
import math
import os
import random
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402
import preview_citta  # noqa: E402
import quota  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-gente")
AIR = ("air", "cave_air", "light", "structure_void", "short_grass", "tall_grass", "fern", "wall_sign", "torch", "carpet", "pressure_plate", "poppy", "dandelion", "cornflower", "oxeye_daisy")
# what one walks through or over in the fields and on the pavements: the plants, the kerbs, the lines on the road
SOFT = ("grano", "sulla", "timo", "euforbia", "melone", "scivolo", "cordolo", "striscia", "linea", "segnaletica")
# what nobody stands on
NOT_ON = ("water", "leaves", "vite", "vigna", "foglie", "siepe", "ficodindia", "agave", "canne", "muro", "wall", "fence", "ringhiera", "panchina", "banco", "sedia", "tavolino", "fioriera", "vaso")
STEP = {"right_leg": [22, 0, 0], "left_leg": [-22, 0, 0], "right_arm": [-14, 0, 0], "left_arm": [14, 0, 0]}


def rgb(v):
    return v >> 16 & 255, v >> 8 & 255, v & 255


class Posto:
    """Where one can stand: a spot under the open sky, with something hard below and nothing in the way."""

    def __init__(self, name):
        self.palette, self.blocks, (self.x, self.y, self.z) = preview_citta.load(name)
        names = [s.split("[")[0].split(":")[1] for s in self.palette]
        self.free = np.array([n in AIR or n.endswith("_carpet") or any(n.startswith(s) for s in SOFT) for n in names])
        self.taken = set()

    def ground(self, x, z):
        """The height one stands at in a column, or None: indoors, on a roof, in a hedge, in the water."""
        i, k = int(math.floor(x)) - self.x, int(math.floor(z)) - self.z
        if not (0 <= i < self.blocks.shape[2] and 0 <= k < self.blocks.shape[1]):
            return None
        column = self.free[self.blocks[:, k, i]]
        hard = np.nonzero(~column)[0]
        if not len(hard):
            return None
        top = int(hard[-1])
        if any(n in self.palette[self.blocks[top, k, i]] for n in NOT_ON) or abs(self.y + top - quota.terra(x, z)) > 2:
            return None
        return self.y + top + 1

    def spot(self, rng, x, z, far):
        for n in range(160):
            a, d = rng.random() * math.tau, far * math.sqrt(rng.random()) * min(1, 0.55 + n / 160)
            px, pz = x + math.cos(a) * d, z + math.sin(a) * d
            cell = round(px / 1.3), round(pz / 1.3)
            y = self.ground(px, pz)
            if y is not None and cell not in self.taken:
                self.taken.add(cell)
                return px, y, pz
        return None


def scale(age):
    return 0.55 + 0.45 * min(1, max(0, age - 3) / 13) if age < 16 else 1.0


def dressed(p, n, name):
    """The picture of one, layer upon layer with its own colours, as the game puts it together."""
    named = dressed.layers = getattr(dressed, "layers", None) or {l.name: l.img for l in gen_aspetti.everything()[0]}
    layers = [(named[s], rgb(a), rgb(b)) for s, a, b in p["strati"] if s in named]
    path = os.path.join(OUT, "%s_%d.png" % (name, n))
    gen_aspetti.dye(layers, {k: rgb(v) for k, v in p["tinte"].items()}).save(path)
    parts = set(p["parti"])
    hide = [b for b in gen_aspetti.OPTIONAL if b not in parts] + (["right_arm_slim"] if p["donna"] else [])
    return {"model": "personaggi/cittadino", "texture": os.path.relpath(path, ROOT).replace("\\", "/"), "hide": hide, "scale": 0.9375 * scale(p["eta"]) * p["largo"]}


def main(argv):
    if len(argv) < 5:
        print(__doc__)
        return
    who, where, x, z, radius = argv[0], argv[1], float(argv[2]), float(argv[3]), float(argv[4])
    most = int(argv[5]) if len(argv) > 5 else 40
    with open(os.path.join(OUT, who + ".json"), encoding="utf-8") as f:
        people = [p for p in json.load(f) if math.hypot(p["x"] - x, p["z"] - z) < radius]
    rng, place, figures = random.Random(20), Posto(where), []
    rng.shuffle(people)
    couple = None
    for n, p in enumerate(people):
        if len(figures) >= most:
            break
        strolls = p["fa"] in ("PASSEGGIATA", "MARKET", "VISIT", "BAR")
        if "fisso" in p:  # who stands exactly there, looking that way: the queue behind the tanker
            near = [h for dx in (-0.3, 0, 0.3) for dz in (-0.3, 0, 0.3) for h in [place.ground(p["x"] + dx, p["z"] + dz)] if h is not None]
            y = max(near) if near else None  # on the kerb one stands as high as on the pavement; no farther than the body is wide, not to climb on the table one stands behind
            if "y" in p:
                y = p["y"]
                i, j, k = int(math.floor(p["x"])) - place.x, int(p["y"]) - place.y, int(math.floor(p["z"])) - place.z
                if 0 <= j < place.blocks.shape[0] and 0 <= k < place.blocks.shape[1] and 0 <= i < place.blocks.shape[2] and "sedia" in place.palette[place.blocks[j, k, i]]:
                    p["siede"] = True  # where there is a chair one sits
            at, yaw, talks = (p["x"], y, p["z"]) if y is not None else None, p["fisso"], False
        elif couple:  # two who walk together, or stop to talk: the second beside the first
            ax, ay, az, yaw, talks = couple
            side = math.radians(yaw)
            dx, dz = (-math.sin(side) * 1.25, math.cos(side) * 1.25) if talks else (math.cos(side) * 0.85, math.sin(side) * 0.85)
            y = place.ground(ax + dx, az + dz)
            at, yaw, couple = (ax + dx, y, az + dz) if y == ay else None, (yaw + 180) % 360 if talks else yaw, None
        else:
            at, yaw, talks = place.spot(rng, p["x"], p["z"], 16 if strolls else 13), rng.random() * 360, rng.random() < 0.5
            if at and strolls and rng.random() < 0.65:
                couple = (*at, yaw, talks)
        if not at:
            continue
        figure = dressed(p, n, who)
        figure.update(at=[round(at[0], 2), at[1], round(at[2], 2)], yaw=round(yaw, 1))
        for ours, theirs in (("worn", "testa"), ("hand", "mano"), ("other", "altra")):
            if p.get(theirs):
                figure[ours] = p[theirs]
        if p.get("gesto"):
            figure["poses"] = [[p["gesto"].lower(), round(rng.random() * 1.5 + 0.2, 2)]]
        elif strolls and talks:
            figure["poses"] = [["chiacchiera", round(rng.random() * 4, 2)]]
        if strolls and not talks:
            figure["turn"] = STEP if n % 2 else {k: [-v for v in w] for k, w in STEP.items()}
        if p.get("siede"):  # on a sunbed or on a towel: the hips down, the legs before
            figure["at"][1] = round(figure["at"][1] + 0.3 - 0.62 * figure["scale"] / 0.94, 2)
            figure.pop("poses", None)
            figure["turn"] = {"right_leg": [84, 7, 0], "left_leg": [84, -7, 0], "right_arm": [30 if n % 2 else 18, 0, 8], "left_arm": [40 if n % 3 else 18, 0, -8]}
        figures.append(figure)
    out = os.path.join(OUT, who + "-figure.json")
    with open(out, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    print(len(figures), "of", len(people), out)


if __name__ == "__main__":
    main(sys.argv[1:])
