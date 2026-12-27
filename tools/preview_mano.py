#!/usr/bin/env python3
"""
What one holds as whoever holds it sees it (phase 29): the model of an item drawn with the place and the turn it has in the right hand of the game, over a picture or over a plain ground.

    python -X utf8 tools/preview_mano.py out.png models/item/<name>.json [context=firstperson_righthand] [su=picture.png] [size=1280x720] [scale=2] [posa=arco]

posa=arco turns it as the game turns the hand of who draws a bow (FirstPersonHandsAndItemsRenderer, BOW).

A model that has only a parent and its own displays (as those of who takes aim) is read with what it takes from it. The hand of the game has its own eye, seventy degrees from top to bottom, whatever the view does.
"""
import glob
import json
import math
import os
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LIGHT = {"up": 1.0, "down": 0.52, "north": 0.82, "south": 0.82, "east": 0.66, "west": 0.66}


def found(kind, name):
    hits = glob.glob(os.path.join(ROOT, "src", "features", "*", "*", "resources", "assets", "trapani_mafia", kind, *name.split("/")) + (".json" if kind == "models" else ".png"))
    if not hits:
        raise SystemExit("%s %s is not in the mod" % (kind, name))
    return hits[0]


def read(path):
    with open(path, encoding="utf-8") as f:
        m = json.load(f)
    parent = m.get("parent", "")
    if parent.startswith("trapani_mafia:"):
        base = read(found("models", parent.split(":")[1]))
        base["display"] = {**base.get("display", {}), **m.get("display", {})}
        for k, v in m.items():
            if k not in ("parent", "display"):
                base[k] = v
        return base
    return m


def turn(p, x, y, z):
    """Rotated as a display is: first about z, then y, then x (rotationXYZ)."""
    a, b, c = (math.radians(v) for v in (x, y, z))
    px, py, pz = p
    px, py = px * math.cos(c) - py * math.sin(c), px * math.sin(c) + py * math.cos(c)
    px, pz = px * math.cos(b) + pz * math.sin(b), -px * math.sin(b) + pz * math.cos(b)
    py, pz = py * math.cos(a) - pz * math.sin(a), py * math.sin(a) + pz * math.cos(a)
    return px, py, pz


def texels(model):
    """Every dot of every face: its four corners in sixteenths, its colour, its side."""
    sheets = {k: Image.open(found("textures", v.split(":")[1])).convert("RGBA") for k, v in model["textures"].items() if not v.startswith("#") and k != "particle"}
    for e in model["elements"]:
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        r = e.get("rotation")
        for side, f in e["faces"].items():
            sheet = sheets.get(f["texture"].lstrip("#")) or next(iter(sheets.values()))
            u0, v0, u1, v1 = (c * s / 16 for c, s in zip(f.get("uv", (0, 0, 16, 16)), (sheet.width, sheet.height) * 2))
            n, m = max(1, round(abs(u1 - u0))), max(1, round(abs(v1 - v0)))
            at = {"north": lambda s, t: (x1 + (x0 - x1) * s, y1 + (y0 - y1) * t, z0), "south": lambda s, t: (x0 + (x1 - x0) * s, y1 + (y0 - y1) * t, z1), "west": lambda s, t: (x0, y1 + (y0 - y1) * t, z0 + (z1 - z0) * s),
                  "east": lambda s, t: (x1, y1 + (y0 - y1) * t, z1 + (z0 - z1) * s), "up": lambda s, t: (x0 + (x1 - x0) * s, y1, z0 + (z1 - z0) * t), "down": lambda s, t: (x0 + (x1 - x0) * s, y0, z1 + (z0 - z1) * t)}[side]
            for i in range(n):
                for j in range(m):
                    c = sheet.getpixel((min(sheet.width - 1, int(u0 + (u1 - u0) * (i + 0.5) / n)), min(sheet.height - 1, int(v0 + (v1 - v0) * (j + 0.5) / m))))
                    if c[3] < 26:
                        continue
                    corners = [at((i + a) / n, (j + b) / m) for a, b in ((0, 0), (1, 0), (1, 1), (0, 1))]
                    if r:
                        o = r["origin"]
                        if "axis" in r:
                            angle = {"x": 0, "y": 0, "z": 0, r["axis"]: r["angle"]}
                        else:
                            angle = {k: r.get(k, 0) for k in "xyz"}
                        corners = [tuple(q + w for q, w in zip(turn(tuple(p - w for p, w in zip(k, o)), angle["x"], angle["y"], angle["z"]), o)) for k in corners]
                    yield corners, c, side


def draw(im, model, context, pose=None):
    d = model.get("display", {}).get(context, {})
    rx, ry, rz = d.get("rotation", (0, 0, 0))
    tx, ty, tz = d.get("translation", (0, 0, 0))
    sx, sy, sz = d.get("scale", (1, 1, 1))
    hand = (0.56, -0.52, -0.72) if context.startswith("firstperson") else (0, 0, -2.2)
    f = im.height / 2 / math.tan(math.radians(35))
    quads = []
    for corners, c, side in texels(model):
        pts = []
        for x, y, z in corners:
            p = turn(((x / 16 - 0.5) * sx, (y / 16 - 0.5) * sy, (z / 16 - 0.5) * sz), rx, ry, rz)
            p = (p[0] + tx / 16, p[1] + ty / 16, p[2] + tz / 16)
            if pose == "arco":
                p = turn(p, 0, -45, 0)
                p = turn((p[0], p[1], p[2] * 1.2 + 0.04), -13.935, 35.3, -9.785)
                p = (p[0] - 0.2785682, p[1] + 0.18344387, p[2] + 0.15731531)
            pts.append((p[0] + hand[0], p[1] + hand[1], p[2] + hand[2]))
        if any(p[2] > -0.05 for p in pts):
            continue
        a, b, q = pts[0], pts[1], pts[3]
        u, v = [b[k] - a[k] for k in range(3)], [q[k] - a[k] for k in range(3)]
        n = (v[1] * u[2] - v[2] * u[1], v[2] * u[0] - v[0] * u[2], v[0] * u[1] - v[1] * u[0])
        mid = [sum(p[k] for p in pts) / 4 for k in range(3)]
        if sum(n[k] * mid[k] for k in range(3)) >= 0:
            continue  # it looks away
        size = math.sqrt(sum(k * k for k in n)) or 1
        up = max(0, n[1] / size) * 0.35 + max(0, n[2] / size) * 0.12
        lit = min(1.08, LIGHT[side] * 0.55 + 0.35 + up)
        quads.append((sum(k * k for k in mid), [(im.width / 2 + p[0] / -p[2] * f, im.height / 2 - p[1] / -p[2] * f) for p in pts], tuple(min(255, round(v * lit)) for v in c[:3]) + (c[3],)))
    quads.sort(key=lambda t: -t[0])
    pen = ImageDraw.Draw(im, "RGBA")
    for _, pts, c in quads:
        pen.polygon(pts, fill=c, outline=c if c[3] == 255 else None)
    return len(quads)


def main():
    out, *rest = sys.argv[1:]
    options = dict(a.split("=", 1) for a in rest if "=" in a)
    names = [a for a in rest if "=" not in a]
    w, h = (int(k) for k in options.get("size", "1280x720").split("x"))
    k = int(options.get("scale", 2))
    if "su" in options:
        im = Image.open(options["su"]).convert("RGB").resize((w * k, h * k), Image.LANCZOS)
    else:
        im = Image.new("RGB", (w * k, h * k))
        pen = ImageDraw.Draw(im)
        for y in range(h * k):
            t = y / (h * k)
            pen.line((0, y, w * k, y), fill=tuple(round(a + (b - a) * t * 1.7) for a, b in zip((150, 188, 224), (214, 226, 232))) if t < 0.56 else tuple(round(a + (b - a) * (t - 0.56) * 2) for a, b in zip((150, 154, 104), (112, 118, 74))))
    for name in names:
        draw(im, read(name if os.path.exists(name) else found("models", "item/" + name)), options.get("context", "firstperson_righthand"), options.get("posa"))
    im.resize((w, h), Image.LANCZOS).save(out)
    print(out)


if __name__ == "__main__":
    main()
