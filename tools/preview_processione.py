#!/usr/bin/env python3
"""
A procession photographed in the streets without starting the game: the vare with the people who carry them, the rows before and behind, who watches. The way is
the one ProcessioniTest writes (build/processioni/<itinerary>.csv, a point every two blocks), the streets a piece of city of CityPreviewTest.

    python -P -E tools/preview_processione.py <piece> <itinerary> <blocks from the start> <out.png> [notte] [groups, in order...] [eye=x,z,yaw,pitch] [fov=50]
"""
import math
import os
import random
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402
import gen_vare  # noqa: E402
from gen_foto_gazzetta import OPTIONAL, Place  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


class Way:
    def __init__(self, name):
        with open(os.path.join(ROOT, "build", "processioni", name + ".csv")) as f:
            self.points = [tuple(float(v) + 0.5 for v in line.split(",")) for line in f]

    def at(self, w, right=0.0):
        """The point so many blocks from the start, shifted to the right, and the way one looks there."""
        n = len(self.points)
        mid = lambda k: tuple(sum(self.points[min(n - 1, max(0, k + d))][a] for d in (-1, 0, 1)) / 3 for a in (0, 1))  # noqa: E731
        i = min(n - 2, max(0, int(w // 2)))
        a, b, t = mid(i), mid(i + 1), w / 2 - int(w // 2)
        back, front = mid(max(0, i - 1)), mid(min(n - 1, i + 2))
        yaw = math.degrees(math.atan2(-(front[0] - back[0]), front[1] - back[1]))
        r = math.radians(yaw)
        return a[0] + (b[0] - a[0]) * t - math.cos(r) * right, a[1] + (b[1] - a[1]) * t - math.sin(r) * right, yaw


class Crowd:
    def __init__(self, seed=5):
        self.rng, self.index = random.Random(seed), gen_aspetti.everything()
        gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())

    def one(self, code, age="a", female=None, weather="m", **more):
        female = self.rng.random() < 0.3 if female is None else female
        skin, parts = gen_aspetti.one(self.rng, self.index, female, age, weather, code)
        size = 0.64 if age == "c" else (0.92 if female else 0.98) + self.rng.uniform(-0.03, 0.03)
        return dict({"model": "personaggi/cittadino", "texture": skin, "hide": gen_aspetti.hidden(parts) + (["right_arm_slim"] if female else []), "scale": 0.9375 * size,
                     "turn": {"right_arm": [6, 0, 4], "left_arm": [-4, 0, -4]}}, **more)


def step(phase, wide=14):
    return {"right_leg": [wide * math.cos(phase), 0, 0], "left_leg": [-wide * math.cos(phase), 0, 0]}


def procession(place, way, start, groups, crowd, watchers=26, phase=0.9, night=False):
    """Puts the groups one after the other, the first one so many blocks from the start."""
    s, out = place.scene, []
    ground = lambda x, z: place.ground(x, z, 75)  # noqa: E731

    def stand(spec, w, right, turned=0.0):
        x, z, yaw = way.at(w, right)
        mx, mz, _ = way.at(w)
        street = place.ground(mx, mz, 75)
        y = place.ground(x, z, street + 1.3)
        if abs(y - street) < 1.2:  # not on a balcony, nor inside a wall
            out.append(dict(spec, at=[x, y, z], yaw=yaw + turned))
    for k, name in enumerate(groups):
        w = start - 19 * k
        x, z, yaw = way.at(w)
        a = math.sin(phase + k)
        out.append({"model": "processioni/vara", "texture": gen_vare.vara(name).skin.img, "hide": gen_vare.hidden(name) + ["portatori"], "at": [x, ground(x, z), z], "yaw": yaw, "scale": 16 / 24, "turn": {"vara": [0, 0, 3.1 * a]}})
        for i in range(8):
            right = 1.42 if i % 2 == 0 else -1.42
            stand(crowd.one("massaro", female=False, worn="coppola", poses=[["asta_sinistra" if i % 2 == 0 else "asta_destra", 0.6]], turn=step(phase + k + i // 2 * 0.2)), w + 2.05 - i // 2 * 1.36, right + a * 0.13)
        stand(crowd.one("abito_scuro", female=False, hand="ciaccula", poses=[["ciaccula", 0.3]]), w + 3.35, -1.15)
        for i in range(4):
            stand(crowd.one("processionante", hand="cero", poses=[["cero", 0.5]], turn=step(phase + i)), w + 7.2 - i // 2 * 1.45, 1.1 if i % 2 else -1.1)
        if k == 0:
            for i in range(3):
                stand(crowd.one("processionante", hand="bacchetta", other="tamburo", poses=[["tamburo", 0.25 * i]], turn=step(phase)), w + 10.6, (i - 1) * 1.15)
            stand(crowd.one("processionante", hand="stendardo", poses=[["stendardo", 0.5]], turn=step(phase)), w + 13, 0)
    rng = random.Random(3)
    for i in range(watchers):
        w, side = start + 12 - rng.uniform(0, 19 * len(groups) + 14), rng.choice((1, -1))
        age = rng.choice("aaaaeeyct")
        stand(crowd.one("civile", age, None if age != "c" else rng.random() < 0.5, poses=[["braccia_conserte", 0.5]] if rng.random() < 0.3 else []), w, side * (3.3 + rng.choice((0, 0.95)) + rng.uniform(-0.1, 0.1)), 90 * side + rng.uniform(-18, 18))
    s.figures = out
    # at night the candles light what is round them, as the renderer of the game does for the vara alone
    x0, y0, z0 = s.origin
    h, d, wide = s.blocks.shape
    y, z, x = np.ogrid[:h, :d, :wide]
    for f in out:
        if f["model"] == "processioni/vara" and night:
            far = np.sqrt((x + x0 + 0.5 - f["at"][0]) ** 2 + (y + y0 - 1 - f["at"][1]) ** 2 + (z + z0 + 0.5 - f["at"][2]) ** 2)
            s.glow = np.maximum(s.glow, np.where(s.opaque, 0, np.clip(14 - far * 1.5, 0, 13))).astype(np.int8)
    return out


if __name__ == "__main__":
    piece, itinerary, start, out, *rest = sys.argv[1:]
    night, more = "notte" in rest, dict(r.split("=", 1) for r in rest if "=" in r)
    groups = [r for r in rest if r in gen_vare.GROUPS] or ["separazione", "lavanda", "orto"]
    way = Way(itinerary)
    if "eye" in more:
        x, z, yaw, pitch = (float(v) for v in more["eye"].split(","))
    else:
        x, z, yaw = way.at(float(start) + float(more.get("ahead", 17)), float(more.get("side", 2.2)))
        yaw, pitch = yaw + 180 + float(more.get("turn", -8)), float(more.get("pitch", -2))
    place = Place(piece, x, z, yaw, pitch, night, float(more.get("fov", 50)))
    procession(place, way, float(start), groups, Crowd(), night=night)
    place.shoot((1600, 900)).save(out)
    print(out)
