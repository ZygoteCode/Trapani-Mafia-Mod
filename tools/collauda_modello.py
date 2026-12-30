#!/usr/bin/env python3
"""
The tester of the models (phase 15 [NC3-227], list 3.3 of docs/studi/NAPULICRAFT_3_MODELLI.md): what a machine can see of a model before anybody looks at it.

    python -X utf8 tools/collauda_modello.py                    every piece of the blocks (art/blockbench/export/block/arredi), only what is wrong
    python -X utf8 tools/collauda_modello.py panca_villa nassa  some of them, one line each with all the numbers
    python -X utf8 tools/collauda_modello.py mezzi              a folder of projects of free faces
    python -X utf8 tools/collauda_modello.py unisci [name...]   hangs what floats: a small pin from it to the nearest piece, in the project, through the MCP of Blockbench

1 faces within the ceiling of their class and none without area; 2 no two on the same plane, one over the other (facce.py puts them right at every export: here it is only counted); 3 nothing that floats by
itself, but for what art/blockbench/staccati.json says is meant to; 4 of free faces, how many edges are open; 5 pixels stretched more than a quarter; 6 how many pixels to the block; 7 single pixels lost in
their picture; 8 the measures, in centimetres, to be read against the real thing.
"""
import collections
import glob
import json
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ART  # noqa: E402

TOUCH = 0.36  # how far two boxes may be and still be said to touch, in sixteenths of a block
CEILING = {"blocco": 420, "mezzi": 2400, "navi": 2400, "statue": 2400, "facce": 900}
EXPORT = os.path.join(ART, "export", "block", "arredi")
DECLARED = os.path.join(ART, "staccati.json")


def turned(p, rotation):
    if not rotation:
        return p
    o = rotation["origin"]
    x, y, z = (u - v for u, v in zip(p, o))
    for axis in "xyz":
        a = math.radians(rotation.get(axis, 0) or (rotation.get("angle", 0) if rotation.get("axis") == axis else 0))
        if a:
            c, s = math.cos(a), math.sin(a)
            x, y, z = {"x": (x, y * c - z * s, y * s + z * c), "y": (x * c + z * s, y, z * c - x * s), "z": (x * c - y * s, x * s + y * c, z)}[axis]
    return x + o[0], y + o[1], z + o[2]


def box(e):
    """A box as the game has it: its middle, its three axes, its half sizes."""
    a, b, r = e["from"], e["to"], e.get("rotation")
    mid = turned([(u + v) / 2 for u, v in zip(a, b)], r)
    base = turned((0, 0, 0), r)
    axes = [tuple(u - v for u, v in zip(turned(unit, r), base)) for unit in ((1, 0, 0), (0, 1, 0), (0, 0, 1))]
    return mid, axes, [abs(v - u) / 2 for u, v in zip(a, b)]


def apart(p, q):
    """How far two boxes are along the axis that separates them the most (the theorem of the separating axes): less than nothing when they are one in the other."""
    (c, u, h), (d, v, k) = p, q
    way = [y - x for x, y in zip(c, d)]
    most = -1e9
    axes = list(u) + list(v)
    for a in u:
        for b in v:
            n = (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
            long_ = math.sqrt(sum(t * t for t in n))
            if long_ > 1e-3:
                axes.append(tuple(t / long_ for t in n))
    for n in axes:
        dot = lambda t: sum(i * j for i, j in zip(t, n))  # noqa: E731
        gap = abs(dot(way)) - sum(abs(dot(a)) * s for a, s in zip(u, h)) - sum(abs(dot(b)) * s for b, s in zip(v, k))
        most = max(most, gap)
        if most > TOUCH:
            return most
    return most


def isole(elements, floor=True):
    """The groups of boxes that touch each other; the ground holds whatever stands on it, the wall behind (z = 16) and the ceiling what hangs from them."""
    boxes = [box(e) for e in elements]
    n = len(boxes)
    of = list(range(n + 1))

    def find(k):
        while of[k] != k:
            of[k] = of[of[k]]
            k = of[k]
        return k
    for i in range(n):
        for j in range(i + 1, n):
            if find(i) != find(j) and apart(boxes[i], boxes[j]) <= TOUCH:
                of[find(i)] = find(j)
        mid, axes, half = boxes[i]
        low = mid[1] - sum(abs(a[1]) * h for a, h in zip(axes, half))
        back = mid[2] + sum(abs(a[2]) * h for a, h in zip(axes, half))
        if floor and (low <= TOUCH or abs(back - 16) <= TOUCH):
            of[find(i)] = find(n)
    groups = collections.defaultdict(list)
    for k in range(n):
        groups[find(k)].append(elements[k].get("name", str(k)))
    return sorted(groups.values(), key=len, reverse=True)


def blocco(name):
    """A piece of boxes, from its export: a line, and whether something is wrong."""
    with open(os.path.join(EXPORT, name + ".json"), encoding="utf-8") as f:
        m = json.load(f)
    elements, wrong = m.get("elements", []), []
    faces = sum(len(e["faces"]) for e in elements)
    if faces > CEILING["blocco"]:
        wrong.append("%d facce" % faces)
    thin = [e.get("name") for e in elements if sum(1 for a, b in zip(e["from"], e["to"]) if abs(a - b) < 1e-6) > 1]
    if thin:
        wrong.append("senza area: " + ", ".join(map(str, thin)))
    groups = isole(elements) if elements else []
    size = m.get("texture_size", [16, 16])
    stretched, dense = 0, []
    for e in elements:
        a, b = e["from"], e["to"]
        spans = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
        for side, f in e["faces"].items():
            u, v = spans[side]
            w, h = abs(b[u] - a[u]), abs(b[v] - a[v])
            if w < 0.9 or h < 0.9 or "uv" not in f:
                continue
            x, y = abs(f["uv"][2] - f["uv"][0]) * size[0] / 16 / w, abs(f["uv"][3] - f["uv"][1]) * size[1] / 16 / h
            if f.get("rotation", 0) in (90, 270):
                x, y = abs(f["uv"][3] - f["uv"][1]) * size[1] / 16 / w, abs(f["uv"][2] - f["uv"][0]) * size[0] / 16 / h
            if x > 0 and y > 0:
                dense.append(16 * math.sqrt(x * y))
                stretched += not 0.75 <= x / y <= 1.34
    lo, hi = [min(e["from"][k] for e in elements) for k in range(3)], [max(e["to"][k] for e in elements) for k in range(3)]
    return dict(faces=faces, groups=groups, stretched=stretched, density=sorted(dense)[len(dense) // 2] if dense else 0, size=[round((b - a) * 6.25) for a, b in zip(lo, hi)], wrong=wrong)


def libero(path):
    """A project of free faces: its faces, the edges that only one of them has, the measures."""
    with open(path, encoding="utf-8") as f:
        m = json.load(f)
    faces, edges, wrong, points = 0, collections.Counter(), [], []
    for e in m.get("elements", []):
        v, o = e.get("vertices"), e.get("origin", [0, 0, 0])
        if not v:
            continue
        at = {k: tuple(round(a + b, 2) for a, b in zip(p, o)) for k, p in v.items()}
        points += at.values()
        for f_ in e["faces"].values():
            ids = [at[k] for k in f_["vertices"]]
            faces += 1
            for k in range(len(ids)):
                if ids[k] != ids[k - 1]:
                    edges[frozenset((ids[k], ids[k - 1]))] += 1
    if not points:
        return None
    kind = os.path.basename(os.path.dirname(path))
    if faces > CEILING.get(kind, 2400):
        wrong.append("%d facce" % faces)
    return dict(faces=faces, open=sum(1 for c in edges.values() if c == 1), size=[round((max(p[k] for p in points) - min(p[k] for p in points)) * 6.25) for k in range(3)], wrong=wrong)


def soli(img):
    """The pixels that are like none of their four neighbours, in hundredths."""
    img = img.convert("RGBA")
    px, (w, h) = img.load(), img.size
    lost = seen = 0
    lum = lambda c: 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]  # noqa: E731
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            if px[x, y][3] == 0:
                continue
            seen += 1
            lost += all(px[x + i, y + j][3] and abs(lum(px[x, y]) - lum(px[x + i, y + j])) > 58 for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
    return 100 * lost / max(1, seen)


def vicino(p, b):
    """The point of a box that is nearest to another point."""
    mid, axes, half = b
    d = [u - v for u, v in zip(p, mid)]
    out = list(mid)
    for a, h in zip(axes, half):
        t = max(-h, min(h, sum(u * v for u, v in zip(d, a))))
        out = [o + t * v for o, v in zip(out, a)]
    return out


def unisci(names):
    """A pin for each group that floats, from the two points where it is nearest to the rest."""
    from blockbench_mcp import Mcp, carry
    from sync_arredi import project
    declared = json.load(open(DECLARED, encoding="utf-8")) if os.path.exists(DECLARED) else {}
    mcp, done = Mcp(), 0
    try:
        for name in names:
            if name in declared:
                continue
            path = os.path.join(EXPORT, name + ".json")
            m = json.load(open(path, encoding="utf-8"))
            size, pins = m.get("texture_size", [16, 16]), []
            for turn in range(40):
                elements = m["elements"]
                groups = isole(elements)
                if len(groups) < 2:
                    break
                index = {id(e): box(e) for e in elements}
                loose = set(groups[1])
                mine, rest = [e for e in elements if e.get("name") in loose], [e for e in elements if e.get("name") not in loose]
                best = None
                for a in mine:
                    for b in rest:
                        p, q = index[id(a)], index[id(b)]
                        x = list(q[0])
                        for _ in range(24):
                            y = vicino(x, p)
                            x = vicino(y, q)
                        far = math.dist(x, y)
                        if best is None or far < best[0]:
                            best = (far, x, y, a)
                far, x, y, a = best
                lo, hi = [round(min(u, v) - 0.2, 2) for u, v in zip(x, y)], [round(max(u, v) + 0.2, 2) for u, v in zip(x, y)]
                side, face = next(iter(a["faces"].items()))
                u, v = (min(max((face["uv"][k] + face["uv"][k + 2]) / 2, 0.2), 15.8) for k in (0, 1))  # never out of the drawing: the game would not make the model
                e = {"name": "perno_%d" % len(pins), "from": lo, "to": hi, "faces": {k: {"uv": [min(max(u, 0.2), 15.8) - 0.2, min(max(v, 0.2), 15.8) - 0.2, min(max(u, 0.2), 15.8) + 0.2, min(max(v, 0.2), 15.8) + 0.2], "texture": face["texture"]} for k in ("north", "south", "east", "west", "up", "down")}}
                elements.append(e)
                pins.append((e, far))
            if not pins:
                continue
            file = project(name)
            keys = {("#" + str(k)): k for k in m["textures"]}
            order = [k for k in m["textures"] if k != "particle"]
            sheets = json.load(open(os.path.join(ART, file), encoding="utf-8"))["textures"]
            by_id = {str(t.get("id", i)): t["name"] for i, t in enumerate(sheets)}
            ops = []
            for e, _ in pins:
                tex = keys.get(e["faces"]["up"]["texture"], order[0])
                ops.append({"op": "add_cube", "name": e["name"], "from": e["from"], "to": e["to"], "texture": by_id.get(tex, sheets[0]["name"]),
                            "faces": {k: {"uv": [f["uv"][0] * size[0] / 16, f["uv"][1] * size[1] / 16, f["uv"][2] * size[0] / 16, f["uv"][3] * size[1] / 16]} for k, f in e["faces"].items()}})
            try:
                mcp.tool("bbmodel_edit", file=file, operations=ops)
            except RuntimeError:  # a piece of more than three blocks: one cannot add to it, but one can take it in again from its draft
                folder = os.path.dirname(file)
                draft = os.path.join(ART, "bozze", "assets", "trapani_mafia", "models", "block", folder, name + ".json")
                if not os.path.exists(draft):
                    print("%-26s senza bozza" % name)
                    continue
                d = json.load(open(draft, encoding="utf-8"))
                d["elements"] += [e for e, _ in pins]
                json.dump(d, open(draft, "w", encoding="utf-8", newline="\n"), ensure_ascii=False, indent=1)
                carry(mcp, folder, [name])
                left = len(isole(json.load(open(path, encoding="utf-8"))["elements"])) - 1
                print("%-26s %d perni nella bozza, restano staccati %d" % (name, len(pins), left))
                done += 1
                continue
            mcp.tool("bbmodel_export_java_block", file=file, output="export/block/arredi/" + name + ".json", export_groups=False, export_pivots=False, overwrite=True)
            left = len(isole(json.load(open(path, encoding="utf-8"))["elements"])) - 1
            print("%-26s %d perni (fino a %.1f), restano staccati %d" % (name, len(pins), max(f for _, f in pins), left))
            done += 1
    finally:
        mcp.close()
    print(done, "modelli")


def main(argv):
    if argv and argv[0] == "unisci":
        names = argv[1:] or [n for n in sorted(os.path.splitext(f)[0] for f in os.listdir(EXPORT) if f.endswith(".json")) if len(isole(json.load(open(os.path.join(EXPORT, n + ".json"), encoding="utf-8")).get("elements", []))) > 1]
        unisci(names)
        return
    names = argv or sorted(os.path.splitext(n)[0] for n in os.listdir(EXPORT) if n.endswith(".json"))
    declared = json.load(open(DECLARED, encoding="utf-8")) if os.path.exists(DECLARED) else {}
    bad = 0
    for name in names:
        if os.path.isdir(os.path.join(ART, name)):
            for path in sorted(glob.glob(os.path.join(ART, name, "*.bbmodel"))):
                r = libero(path)
                if r:
                    print("%-28s %5d facce, bordi aperti %4d, %s cm %s" % (os.path.basename(path)[:-8], r["faces"], r["open"], "x".join(map(str, r["size"])), "; ".join(r["wrong"])))
            continue
        if not os.path.exists(os.path.join(EXPORT, name + ".json")):
            print(name, "non c'è")
            continue
        r = blocco(name)
        if len(r["groups"]) > 1 and name not in declared:
            r["wrong"].append("staccati: " + " | ".join(",".join(g[:4]) for g in r["groups"][1:5]))
        bad += bool(r["wrong"])
        if argv or r["wrong"]:
            print("%-28s %4d facce, %5.1f px/blocco, tirate %d, %s cm  %s" % (name, r["faces"], r["density"], r["stretched"], "x".join(map(str, r["size"])), "; ".join(r["wrong"]) or "ok"))
    print("%d da guardare su %d" % (bad, len(names)))


if __name__ == "__main__":
    main(sys.argv[1:])
