#!/usr/bin/env python3
"""
Faces that lie on the same plane with different drawings flicker when the game shows them: which of the two is before changes from one picture to the next [NC2-10]. This moves the
smaller one out by two hundredths of a pixel, more where they are three deep. tools/sync_arredi.py and tools/sync_personaggi.py do it to every model on its way into the mod, so no
generator has to think of it; the project of Blockbench stays as it was drawn. FacceTest looks at what has come out.

    python tools/facce.py              how many models of the mod still have some
    python tools/facce.py correggi     and moves them apart where they are, for the models no exporter writes any more
"""
import json
import os
import sys

SIDES = {"west": (0, "from", -1), "east": (0, "to", 1), "down": (1, "from", -1), "up": (1, "to", 1), "north": (2, "from", -1), "south": (2, "to", 1)}
STEP, SMALL, NEAR = 0.02, 0.02, 0.0105


def turned(e):
    r = e.get("rotation")
    return json.dumps(r, sort_keys=True) if r and (r.get("angle") or any(r.get(k) for k in "xyz")) else ""


def planes(elements):
    """The faces by the way they look and the plane they are on: [(element, its rectangle, its drawing)]."""
    out = {}
    for i, e in enumerate(elements):
        for side, face in (e.get("faces") or {}).items():
            axis, end, _ = SIDES[side]
            a, b = (k for k in range(3) if k != axis)
            box = (e["from"][a], e["to"][a], e["from"][b], e["to"][b])
            out.setdefault((turned(e), side), []).append((e[end][axis], (i, box, (face.get("texture"), tuple(face.get("uv", ()))))))
    # one plane is what lies within a hundredth
    found = {}
    for (turn, side), faces in out.items():
        faces.sort(key=lambda f: f[0])
        n, last = 0, None
        for at, face in faces:
            n += last is not None and at - last > NEAR
            last = at
            found.setdefault((turn, side, n), []).append(face)
    return found


def over(p, q):
    return min(p[1], q[1]) - max(p[0], q[0]) > SMALL and min(p[3], q[3]) - max(p[2], q[2]) > SMALL


def pairs(elements):
    """The pairs of faces that would flicker: [(side, element, element)]."""
    return [(key[1], x[0], y[0]) for key, faces in planes(elements).items() if len(faces) > 1 for n, x in enumerate(faces) for y in faces[n + 1:] if x[2] != y[2] and over(x[1], y[1])]


def separa(model):
    """Moves the faces of a model apart, the smaller ones outwards. @return how many were moved"""
    elements, moved = model.get("elements") or [], 0
    for _ in range(16):  # one that moves may come onto the plane of another
        n = una_volta(elements)
        moved += n
        if not n:
            break
    return moved


def rientra(elements):
    """Where there is no more room outwards, at the edge of what a model may be: the larger face goes in instead."""
    for _ in range(10):
        found = pairs(elements)
        for side, i, j in found:
            axis, end, way = SIDES[side]
            a, b = (k for k in range(3) if k != axis)
            size = lambda e: (e["to"][a] - e["from"][a]) * (e["to"][b] - e["from"][b])
            e = max((elements[i], elements[j]), key=size)
            e[end][axis] = round(e[end][axis] - way * STEP, 4)
        if not found:
            break


def una_volta(elements):
    """Once through all the planes: a face that is over another goes two hundredths beyond it. @return how many have moved"""
    moved = 0
    for (_, side, _), faces in planes(elements).items():
        if len(faces) < 2:
            continue
        axis, end, way = SIDES[side]
        faces.sort(key=lambda f: (-(f[1][1] - f[1][0]) * (f[1][3] - f[1][2]), f[0]))  # the larger first, always in the same order
        for n, (i, box, drawing) in enumerate(faces):
            under = [elements[k][end][axis] * way for k, other, paint in faces[:n] if paint != drawing and over(other, box)]
            if under and elements[i][end][axis] * way < max(under) + STEP - 0.0001:
                elements[i][end][axis] = round((max(under) + STEP) * way, 4)
                moved += 1
    return moved


if __name__ == "__main__":
    root = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src", "features")
    found = []
    for folder, _, files in os.walk(root):
        if "models" in folder.replace("\\", "/").split("/"):
            for name in files:
                if name.endswith(".json"):
                    path = os.path.join(folder, name)
                    with open(path, encoding="utf-8") as f:
                        text = f.read()
                    model = json.loads(text)
                    n = len(pairs(model.get("elements") or []))
                    if n and "correggi" in sys.argv:
                        separa(model)
                        for e in model["elements"]:
                            for end in ("from", "to"):
                                e[end] = [min(32, max(-16, v)) for v in e[end]]
                        with open(path, "w", encoding="utf-8", newline="\n") as f:
                            json.dump(model, f, ensure_ascii=False, indent=2 if "\n  " in text else 1 if "\n " in text else "\t" if "\n\t" in text else None)
                            f.write("\n")
                        n = len(pairs(model["elements"]))
                    if n:
                        found.append((n, name))
    print(len(found), "models with faces on the same plane", sorted(found, reverse=True)[:20])
    sys.exit(1 if found else 0)
