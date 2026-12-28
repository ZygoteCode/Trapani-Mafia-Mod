#!/usr/bin/env python3
"""
Figures for the previews: a Blockbench project of art/blockbench in one of its poses, put somewhere in the city as the game draws an
entity. Read by tools/preview_strada.py from a list in a .json file:

    [{"model": "fauna/fenicottero", "texture": "fenicottero", "poses": [["pascolo", 0.4], ["passi", 0.2]], "at": [x, y, z], "yaw": 90,
      "scale": 0.5}, ...]

poses are clips of the project and the seconds gone in each, their turns added together; texture is the name of one of the project's
textures, the path of a picture, or a picture; the yaw is the game's, the scale 1 is sixteen pixels to the block. "hide" names bones to leave
out, "turn" turns some by hand ({"right_leg": [30, 0, 0]}). "pitch" and "roll" lay a vehicle on a slope. "hand", "other" and "worn" are items (their names) in the right hand, in the left
one and on the head, put there with the same turns as the game and with the display of their models.
"""
import base64
import io
import json
import math
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, "art", "blockbench")
PROJECTS, PICTURES = {}, {}
# what the game draws near with the models of free faces of tools/gen_mezzi.py: here too, with the clips of those of boxes, whose bones have the same names
NUOVI = {**{"veicoli/" + n: n for n in ("utilitaria", "motorino", "bici", "monopattino", "motocarro", "fuoristrada", "trattore", "autocarro", "cisterna", "autobus", "minibus", "corriera")},
         **{"navi/" + n: n for n in ("traghetto", "crociera", "aliscafo", "peschereccio", "aereo", "caccia")}, "corrieri/furgone_corriere": "furgone_corriere", "traslochi/furgone_traslochi": "furgone_traslochi",
         "rifiuti/compattatore": "compattatore", "soccorso/carro_attrezzi": "carro_attrezzi", "luci/cestello": "cestello", "acqua/autobotte": "autobotte", "pulizia/spazzatrice": "spazzatrice", "lavori/escavatore": "escavatore",
         "lavori/rullo": "rullo", "porto/camion": "camion_porto", "treni/carrozza": "carrozza", "aib/elicottero": "elicottero", "aib/anfibio": "anfibio", "regata/gozzo_regata": "gozzo_regata", "arredi/gozzo": "gozzo"}
LIVREE = {"azzurro": 0, "rosso": 1, "verde": 2, "giallo": 3}


def nuovo(model, texture):
    """The model that has taken the place of an old one, and which of its liveries: (name, texture), or None when there is none."""
    name = NUOVI.get(model)
    if not name or not os.path.exists(os.path.join(ART, "mezzi", name + ".bbmodel")):
        return None
    last = os.path.splitext(os.path.basename(texture or ""))[0].rsplit("_", 1)[-1]
    k = int(last) if last.isdigit() else 1 if name == "cestello" and last == "verde" else LIVREE.get(last, 0)
    return "mezzi/" + name, "%s_%d" % (name, k)


def project(name):
    if name not in PROJECTS:
        with open(os.path.join(ART, name + ".bbmodel"), encoding="utf-8") as f:
            PROJECTS[name] = json.load(f)
    return PROJECTS[name]


def picture(model, name):
    if isinstance(name, Image.Image):
        return np.asarray(name.convert("RGBA"))
    key = (id(model), name)
    if key not in PICTURES:
        if name and os.path.exists(os.path.join(ROOT, name)):
            image = Image.open(os.path.join(ROOT, name))
        else:
            found = [t for t in model["textures"] if not name or os.path.splitext(t["name"])[0] == name]
            image = Image.open(io.BytesIO(base64.b64decode(found[0]["source"].split(",", 1)[1])))
        PICTURES[key] = np.asarray(image.convert("RGBA"))
    return PICTURES[key]


def turn(degrees):
    """The matrix of the turns of a bone, about x, then y, then z."""
    x, y, z = (math.radians(d) for d in degrees)
    rx = np.array([[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]])
    ry = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    rz = np.array([[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]])
    return rz @ ry @ rx


def value(keys, time):
    """The value of a channel at a moment, from key to key."""
    keys = sorted(keys, key=lambda k: k["time"])
    points = [[float(k["data_points"][0][a] or 0) for a in "xyz"] for k in keys]
    if time <= keys[0]["time"]:
        return np.array(points[0])
    for a, b, p, q in zip(keys, keys[1:], points, points[1:]):
        if time <= b["time"]:
            f = (time - a["time"]) / max(1e-9, b["time"] - a["time"])
            f = f * f * (3 - 2 * f) if b.get("interpolation") == "catmullrom" else f
            return np.array(p) * (1 - f) + np.array(q) * f
    return np.array(points[-1])


# ---------------------------------------------------------------- what one holds, what one wears

MODELS = {}


def item(name):
    """The model of an item of the mod: its elements with their pictures, and how it is shown in a hand or on a head."""
    if name not in MODELS:
        found = None
        for feature in os.listdir(os.path.join(ROOT, "src", "features")):
            for side in ("main", "client"):
                assets = os.path.join(ROOT, "src", "features", feature, side, "resources", "assets", "trapani_mafia")
                path = os.path.join(assets, "items", name.rstrip("!") + ".json")
                if os.path.exists(path):
                    found = assets, path
        if not found:
            raise SystemExit("no item " + name)
        with open(found[1], encoding="utf-8") as f:
            model = json.load(f)["model"]
        # an item with an icon in the inventory and a model in the hand: the hand is the fallback of the select
        if model.get("type") == "minecraft:select":
            model = model.get("fallback") or model["cases"][0]["model"]
        # one that changes while it is used (a bow): "name!" is the one of who is using it
        while model.get("type") in ("minecraft:condition", "minecraft:range_dispatch"):
            if model["type"] == "minecraft:condition":
                model = model["on_true" if name.endswith("!") else "on_false"]
            else:
                model = model["entries"][-1]["model"]
        elements, pictures, display = [], {}, {}
        for part in model.get("models", [model]):
            where = os.path.join(found[0], "models", *part["model"].split(":")[1].split("/")) + ".json"
            with open(where, encoding="utf-8") as f:
                data = json.load(f)
            display = data.get("display", display)
            for e in data["elements"]:
                elements.append((e, data["textures"]))
            for t in data["textures"].values():
                t = t["sprite"] if isinstance(t, dict) else t
                if not t.startswith("#"):
                    pictures[t] = None
        for t in pictures:
            for feature in os.listdir(os.path.join(ROOT, "src", "features")):
                for side in ("main", "client"):
                    path = os.path.join(ROOT, "src", "features", feature, side, "resources", "assets", "trapani_mafia", "textures", *t.split(":")[-1].split("/")) + ".png"
                    if os.path.exists(path):
                        pictures[t] = np.asarray(Image.open(path).convert("RGBA"))
        MODELS[name] = elements, pictures, display
    return MODELS[name]


def shown(name, how, left):
    """The faces of an item in sixteenths of a block from the point where it is held, as its display turns it: (corners, uv, picture)."""
    elements, pictures, display = item(name)
    way = display.get(how, {})
    move, spin, size = (np.array(way.get(k, d), np.float64) for k, d in (("translation", (0, 0, 0)), ("rotation", (0, 0, 0)), ("scale", (1, 1, 1))))
    if left:
        move, spin = move * (-1, 1, 1), spin * (1, -1, -1)
    rx, ry, rz = turn((spin[0], 0, 0)), turn((0, spin[1], 0)), turn((0, 0, spin[2]))
    matrix = rx @ ry @ rz * size
    for e, names in elements:
        lo, hi = np.array(e["from"], np.float64), np.array(e["to"], np.float64)
        own, pivot = np.eye(3), np.zeros(3)
        r = e.get("rotation")
        if r:
            pivot = np.array(r.get("origin", (0, 0, 0)), np.float64)
            if "axis" in r:
                own = turn([r["angle"] if a == r["axis"] else 0 for a in "xyz"])
            else:
                own = turn((0, 0, r.get("z", 0))) @ turn((0, r.get("y", 0), 0)) @ turn((r.get("x", 0), 0, 0))
        for side, face in e["faces"].items():
            c = np.array([[(lo, hi)[k][a] for a, k in enumerate(corner)] for corner in SIDES[side]])
            c = (c - pivot) @ own.T + pivot
            t = face["texture"]
            while t.startswith("#"):
                t = names[t[1:]]
                t = t["sprite"] if isinstance(t, dict) else t
            u = face.get("uv") or natural(side, lo, hi)
            for _ in range(int(face.get("rotation", 0)) // 90):
                c = np.roll(c, -1, axis=0)
            yield (c - 8) @ matrix.T + move, tuple(u), pictures[t]


def natural(side, lo, hi):
    """The part of the picture a face shows when its model does not say."""
    return {"north": (16 - hi[0], 16 - hi[1], 16 - lo[0], 16 - lo[1]), "south": (lo[0], 16 - hi[1], hi[0], 16 - lo[1]), "west": (lo[2], 16 - hi[1], hi[2], 16 - lo[1]),
            "east": (16 - hi[2], 16 - hi[1], 16 - lo[2], 16 - lo[1]), "up": (lo[0], lo[2], hi[0], hi[2]), "down": (lo[0], 16 - hi[2], hi[0], 16 - lo[2])}[side]


def held(name, left):
    """An item in a hand, from the shoulder: the game turns it so that its top looks forward while the arm hangs down."""
    for c, uv, texture in shown(name, "thirdperson_lefthand" if left else "thirdperson_righthand", left):
        c = c + (-1 if left else 1, 2, -10)
        yield np.stack([c[:, 0], c[:, 2], -c[:, 1]], 1), uv, texture


def worn(name):
    """An item on the head, from the neck."""
    for c, uv, texture in shown(name, "head", False):
        yield c * 0.625 + (0, 4, 0), uv, texture


SIDES = {  # the corners of a face as whoever looks at it sees them, from the upper left, each a choice of 0 (from) or 1 (to)
    "north": ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)), "up": ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)), "down": ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0))}


def faces(spec):
    """Every face of a figure: (its corners in the world, its uv in sixteenths of the picture, the picture). Three corners for a piece of a mesh, whose uv are three points."""
    if "drappo" in spec:  # faces of one colour each, seen from both sides (a flag, a sail): [[four corners, "#rrggbb"], ...]
        for corners, colour in spec["drappo"]:
            paint = np.full((1, 1, 4), 255, np.uint8)
            paint[0, 0, :3] = [int(colour[k:k + 2], 16) for k in (1, 3, 5)]
            c = np.array(corners, np.float64)
            yield c, (0, 0, 16, 16), paint
            yield c[[1, 0, 3, 2]], (0, 0, 16, 16), paint
        return
    model, bones = project(spec["model"]), {}
    clips = {a["name"]: a for a in model.get("animations", [])}
    new = nuovo(spec["model"], spec.get("texture"))
    if new:
        bones = {g["name"]: g["uuid"] for g in model.get("groups", [])}
        model = project(new[0])
    texture = picture(model, new[1] if new else spec.get("texture"))
    wide, high = model["resolution"]["width"], model["resolution"]["height"]
    groups = {g["uuid"]: g for g in model.get("groups", [])}
    elements = {e["uuid"]: e for e in model["elements"]}
    hidden, scale, byhand = set(spec.get("hide", ())), spec.get("scale", 1) / 16, spec.get("turn", {})
    moved, sized = spec.get("move", {}), spec.get("size", {})  # by how much a bone is moved, and made longer, by hand
    things = {"right_arm": ("hand", lambda n: held(n, False)), "left_arm": ("other", lambda n: held(n, True)), "head": ("worn", worn)}
    yaw = math.radians(180 - spec.get("yaw", 0))
    # a vehicle lies as the street does: "pitch" is how much its nose is up, "roll" its right side, in degrees
    facing = turn((0, math.degrees(yaw), 0)) @ turn((spec.get("pitch", 0), 0, 0)) @ turn((0, 0, spec.get("roll", 0)))
    at = np.array(spec["at"], np.float64)

    def walk(node, matrix, move):
        if isinstance(node, str):
            e = elements[node]
            if e.get("type") == "mesh" and e.get("visibility") is not False:
                own, pivot = turn(e.get("rotation", (0, 0, 0))), np.array(e.get("origin", (0, 0, 0)), np.float64)
                for face in e["faces"].values():
                    ring = face["vertices"]
                    for three in ((0, 1, 2), (0, 2, 3))[:len(ring) - 2]:  # a triangle at a time, each corner with its own place in the picture
                        c = np.array([e["vertices"][ring[k]] for k in three], np.float64) @ own.T + pivot
                        uv = tuple((face["uv"][ring[k]][0] * 16 / wide, face["uv"][ring[k]][1] * 16 / high) for k in three)
                        yield ((c @ matrix.T + move) * scale) @ facing.T + at, uv, texture
                return
            if e.get("type", "cube") != "cube" or e.get("visibility") is False:
                return
            swell = e.get("inflate", 0)
            lo, hi = np.array(e["from"], np.float64) - swell, np.array(e["to"], np.float64) + swell
            own, pivot = turn(e.get("rotation", (0, 0, 0))), np.array(e.get("origin", (0, 0, 0)), np.float64)
            for side, corners in SIDES.items():
                face = e["faces"].get(side)
                if not face or face.get("texture") is None:
                    continue
                c = np.array([[(lo, hi)[k][a] for a, k in enumerate(corner)] for corner in corners])
                c = ((c - pivot) @ own.T + pivot) @ matrix.T + move
                u = face["uv"]
                yield (c * scale) @ facing.T + at, (u[0] * 16 / wide, u[1] * 16 / high, u[2] * 16 / wide, u[3] * 16 / high), texture
            return
        g = groups.get(node["uuid"], node)
        if g["name"] in hidden:
            return
        turns, size, way = np.array(g.get("rotation", (0, 0, 0)), np.float64) + byhand.get(g["name"], (0, 0, 0)), np.array(sized.get(g["name"], (1, 1, 1)), np.float64), np.array(moved.get(g["name"], (0, 0, 0)), np.float64)
        for name, time in spec.get("poses", ()):
            bone = clips[name]["animators"].get(bones.get(g["name"], g["uuid"]))
            for channel in ("rotation", "scale", "position"):
                keys = [k for k in (bone or {}).get("keyframes", ()) if k["channel"] == channel]
                if keys:
                    v = value(keys, time % clips[name]["length"])
                    if channel == "rotation":
                        turns = turns + v
                    elif channel == "position":
                        way = way + v
                    else:
                        size = size * v
        if size.max() < 0.01:
            return
        pivot = np.array(g["origin"], np.float64)
        own = turn(turns) * size
        inner, outer = matrix @ own, matrix @ (pivot + way - own @ pivot) + move
        for child in node["children"]:
            yield from walk(child, inner, outer)
        what, place = things.get(g["name"], (None, None))
        if spec.get(what):
            for c, uv, picture_of in place(spec[what]):
                yield ((c + pivot) @ inner.T + outer) * scale @ facing.T + at, uv, picture_of

    for node in model["outliner"]:
        yield from walk(node, np.eye(3), np.zeros(3))
