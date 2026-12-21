#!/usr/bin/env python3
"""
Where to stand to take a picture of a place CityPreviewTest wrote: of the free spots at eye level under the open sky, the ones that see most of the figures of a list,
near enough and not one behind the other, with a long view and no wall in the face. Prints the arguments of tools/preview_strada.py.

    python -P -E tools/punto_di_vista.py salemi build/anteprime-gente/salemi-figure.json [how many [how far one sees them, 34 blocks for people]]
    python -P -E tools/punto_di_vista.py salemi - [how many]               without figures: the longest and fullest views
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import preview_citta  # noqa: E402
import preview_gente  # noqa: E402

EYE, STEP, HALF = 1.62, 2, 33


def main(argv):
    if len(argv) < 2:
        print(__doc__)
        return
    name, listed, many = argv[0], argv[1], int(argv[2]) if len(argv) > 2 else 4
    far = float(argv[3]) if len(argv) > 3 else 34
    place = preview_gente.Posto(name)
    clear = place.free[place.blocks]
    height, deep, wide = clear.shape
    people = []
    if listed != "-":
        with open(listed, encoding="utf-8") as f:
            people = [p["at"] for p in json.load(f)]

    def seen(ex, ey, ez, x, y, z):
        """Whether nothing stands between two points."""
        n = max(2, int(math.dist((ex, ey, ez), (x, y, z)) * 2))
        t = np.linspace(0, 1, n)[:-1]
        i, j, k = (np.floor(a + (b - a) * t).astype(int) - o for a, b, o in ((ex, x, place.x), (ey, y, place.y), (ez, z, place.z)))
        ok = (i >= 0) & (i < wide) & (j >= 0) & (j < height) & (k >= 0) & (k < deep)
        return bool(clear[j[ok], k[ok], i[ok]].all())

    found = []
    for gx in range(place.x + 4, place.x + wide - 4, STEP):
        for gz in range(place.z + 4, place.z + deep - 4, STEP):
            x, z = gx + 0.5, gz + 0.5
            if people and min(math.hypot(p[0] - x, p[2] - z) for p in people) > far * 0.77:
                continue
            y = place.ground(x, z)
            if y is None:
                continue
            y += EYE
            if int(y) - place.y >= height:
                continue
            views = [(p, math.degrees(math.atan2(-(p[0] - x), p[2] - z)), math.hypot(p[0] - x, p[2] - z)) for p in people]
            views = [(a, d) for p, a, d in views if d < far and seen(x, y, z, p[0], p[1] + 1.4, p[2])]
            if any(d < far * 0.07 for _, d in views):
                continue
            for yaw in range(0, 360, 15):
                inside = sorted(((a - yaw + 180) % 360 - 180, d) for a, d in views if abs((a - yaw + 180) % 360 - 180) < HALF)
                if people and len(inside) < 3:
                    continue
                # nearer people count more; two on the same line count as one
                score, last = 0.0, -999
                for a, d in inside:
                    score += (1.0 if a - last > 2.2 else 0.25) * (1.6 if d < far * 0.27 else 1.0 if d < far * 0.55 else 0.5)
                    last = a
                rad = math.radians(yaw)
                reach = []
                for turn in (-24, -12, 0, 12, 24):
                    r = rad + math.radians(turn)
                    for d in range(1, 60):
                        i, k = int(math.floor(x - math.sin(r) * d)) - place.x, int(math.floor(z + math.cos(r) * d)) - place.z
                        if not (0 <= i < wide and 0 <= k < deep) or not clear[int(y) - place.y, k, i]:
                            break
                    reach.append(d)
                if min(reach) < 5:
                    continue
                score += min(4.0, sum(reach) / 40)
                found.append((score, x, y, z, yaw, len(inside), sum(reach) / 5))
    found.sort(reverse=True)
    kept = []
    for f in found:
        if all(math.hypot(f[1] - k[1], f[3] - k[3]) > 9 or abs((f[4] - k[4] + 180) % 360 - 180) > 60 for k in kept):
            kept.append(f)
            print("%s %.1f %.2f %.1f %d -3   score %.1f, %d people, %.0f blocks ahead" % (name, f[1], f[2], f[3], f[4], f[0], f[5], f[6]))
            if len(kept) >= many:
                break


if __name__ == "__main__":
    main(sys.argv[1:])
