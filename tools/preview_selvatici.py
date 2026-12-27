#!/usr/bin/env python3
"""
The animals of the country (phase 29 [AR-23]) put in a picture made without the game: a list for tools/preview_strada.py, each in one of the ways SelvaticoModel holds it.

    python -X utf8 -P tools/preview_selvatici.py out.json "species:pose:x:y:z:yaw" ...      then: preview_strada.py ... figure=out.json

poses: fermo, mangia, allerta, corre, vola (vola2 with the wings down), plana, giace; the dog also seduto.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_selvatici import LUNGO  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OPEN, FOLDED = ["right_wing", "right_tip", "left_wing", "left_tip"], ["folded"]


def girata(**bones):
    """The turns as the game has them, in radians, as a project of Blockbench wants them."""
    return {b: [-math.degrees(x), -math.degrees(y), math.degrees(z)] for b, (x, y, z) in bones.items()}


def figura(species, pose, x, y, z, yaw):
    with open(os.path.join(ROOT, "art", "blockbench", "selvatici", species + ".bbmodel"), encoding="utf-8") as f:
        m = json.load(f)
    zs = [v[2] + e["origin"][2] for e in m["elements"] if e["type"] == "mesh" and e["name"] != "ala" for v in (e["vertices"].values() if isinstance(e["vertices"], dict) else e["vertices"])]
    bird = any(g["name"] == "folded" for g in m.get("groups", []))
    alto = next(g["origin"][1] for g in m["groups"] if g["name"] == "body")
    hare = species in ("coniglio", "lepre_italica")
    out = {"model": "selvatici/" + species, "at": [x, y, z], "yaw": yaw, "scale": LUNGO[species] * 16 / (max(zs) - min(zs)), "hide": []}
    if bird:
        air = pose.startswith(("vola", "plana"))
        out["hide"] = FOLDED if air else OPEN
        if pose == "mangia":
            out["turn"] = girata(body=(0.55, 0, 0), head=(0.75, 0, 0), right_leg=(-0.55, 0, 0), left_leg=(-0.55, 0, 0))
        elif pose == "allerta":
            out["turn"] = girata(body=(-0.3, 0, 0), head=(0.26, 0.5, 0), right_leg=(0.3, 0, 0), left_leg=(0.3, 0, 0))
        elif air:
            a, b = {"vola": (0.85, 0.35), "vola2": (-0.55, -0.45), "plana": (0.14, 0.1)}[pose]
            out["turn"] = girata(right_wing=(0, 0, a), right_tip=(0, 0, b), left_wing=(0, 0, -a), left_tip=(0, 0, -b), right_leg=(1.35, 0, 0), left_leg=(1.35, 0, 0))
        elif pose == "giace":
            out["turn"], out["move"] = girata(body=(0, 0, 1.45), head=(0.35, 0.3, 0)), {"body": [0, -0.62 * alto, 0]}
        else:
            out["turn"] = girata(head=(0.05, 0.5, 0))
    elif species in ("cirneco", "pastore") and pose in ("allerta", "seduto", "mangia"):  # the dog: on the point, sitting, nose to the ground
        if pose == "allerta":
            out["turn"], out["move"] = girata(body=(0.05, 0, 0), head=(0.16, 0, 0), fr=(-0.92, 0, 0), tail=(0.42, 0, 0), ear_right=(0.16, 0, 0), ear_left=(0.16, 0, 0)), {"head": [0, 0, -0.05 * alto], "fr": [0, 0.03 * alto, 0]}
        elif pose == "seduto":
            out["turn"], out["move"] = girata(body=(-0.62, 0, 0), br=(-0.63, 0, 0), bl=(-0.63, 0, 0), fr=(0.6, 0, 0), fl=(0.6, 0, 0), head=(0.55, 0.3, 0), tail=(0.5, 0.3, 0)), {"body": [0, -0.2 * alto, 0]}
        else:
            out["turn"] = girata(body=(0.1, 0, 0), head=(0.88, 0.2, 0), tail=(0, 0.4, 0))
    elif pose == "mangia":
        out["turn"] = girata(head=(0.6, 0, 0))
    elif pose == "allerta" and hare:
        out["turn"], out["move"] = girata(body=(-0.82, 0, 0), head=(0.72, 0.3, 0), fr=(0.9, 0, 0), fl=(0.9, 0, 0), br=(0.82, 0, 0), bl=(0.82, 0, 0)), {"body": [0, 0.16 * alto, 0]}
    elif pose == "corre":
        out["turn"] = girata(body=(-0.2, 0, 0), fr=(-0.8, 0, 0), fl=(-0.6, 0, 0), br=(0.8, 0, 0), bl=(0.6, 0, 0), ear_right=(-1.0 if hare else -0.4, 0, 0), ear_left=(-1.0 if hare else -0.4, 0, 0))
        out["move"] = {"body": [0, 0.3 * alto if hare else 0.05 * alto, 0]}
    elif pose == "giace":
        out["turn"], out["move"] = girata(body=(0, 0, 1.5)), {"body": [0, -0.6 * alto, 0]}
    else:
        out["turn"] = girata(head=(0, 0.4, 0))
    return out


if __name__ == "__main__":
    all_ = []
    for one in sys.argv[2:]:
        s, p, x, y, z, yaw = one.split(":")
        all_.append(figura(s, p, float(x), float(y), float(z), float(yaw)))
    with open(sys.argv[1], "w", encoding="utf-8") as f:
        json.dump(all_, f)
    print(len(all_), "->", sys.argv[1])
