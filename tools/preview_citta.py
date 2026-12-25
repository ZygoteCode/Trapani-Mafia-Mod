#!/usr/bin/env python3
"""
Draws the city the generator builds, without the game: the blocks CityPreviewTest writes to build/anteprime-citta, seen from
above in axonometry with their own models and textures (the mod's, and the game's from the jar Loom has downloaded).

    $env:TRAPANI_ANTEPRIMA = "corso:-560,130,-470,190"
    .\\gradlew.bat test --tests "*CityPreviewTest" -q
    python -P -E tools/preview_citta.py corso            from the south-east, into build/anteprime-citta/corso-0.png
    python -P -E tools/preview_citta.py corso 2          from the side 0-3 (0 south-east, 1 south-west, 2 north-west, 3 north-east)
    python -P -E tools/preview_citta.py corso 0 70       only up to the height y = 70: the rooms as with the roof taken off
    python -P -E tools/preview_citta.py corso 0 - 24     bigger: pixels to a block (16)

Every look of a block state is drawn once, face by face, with the depth of each point, and then stamped where its blocks stand:
the nearest wins, what is half transparent goes over the rest in a second round. A whole quarter takes some ten seconds. What the
game draws by code (water, signs, the wheels of the mills) is left out or drawn plainly.
"""
import glob
import gzip
import io
import json
import math
import os
import struct
import sys
import zipfile

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "build", "anteprime-citta")
SKY = (168, 200, 228)
# the light on each side, as in the game
LIGHT = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "west": 0.6, "east": 0.6}
TINTS = {"grass": (138, 155, 92), "leaves": (98, 130, 66), "water": (63, 118, 228)}
# what takes a colour only when a fire has gone over it (tools/tinte_fuoco.py): painted as it is
WHITE = ("dry_grass", "poppy", "dandelion", "oxeye_daisy", "allium", "coarse_dirt", "trapani_mafia:")


class Assets:
    """The models and the textures: the mod's folders first, then the game's jar."""

    def __init__(self):
        self.folders = glob.glob(os.path.join(ROOT, "src", "features", "*", "main", "resources", "assets")) + glob.glob(
            os.path.join(ROOT, "src", "features", "*", "client", "resources", "assets"))
        jars = glob.glob(os.path.join(ROOT, ".gradle", "loom-cache", "minecraftMaven", "net", "minecraft", "minecraft-clientOnly-*", "*", "*.jar"))
        self.jar = zipfile.ZipFile(jars[0]) if jars else None
        self.models, self.textures = {}, {}

    def open(self, kind, name, ending):
        space, path = name.split(":") if ":" in name else ("minecraft", name)
        rel = space + "/" + kind + "/" + path + ending
        for f in self.folders:
            p = os.path.join(f, rel)
            if os.path.exists(p):
                with open(p, "rb") as s:
                    return s.read()
        try:
            return self.jar.read("assets/" + rel)
        except (KeyError, AttributeError):
            return None

    def json(self, kind, name):
        raw = self.open(kind, name, ".json")
        return json.loads(raw) if raw else None

    def model(self, name):
        if name not in self.models:
            m = self.json("models", name) or {}
            parent = self.model(m["parent"]) if "parent" in m and not m["parent"].startswith("builtin") else {}
            self.models[name] = {"textures": {**parent.get("textures", {}), **m.get("textures", {})}, "elements": m.get("elements", parent.get("elements", [])), "facce": m.get("facce", parent.get("facce"))}
        return self.models[name]

    def texture(self, name):
        if isinstance(name, dict):
            name = name.get("sprite", "")
        if name not in self.textures:
            raw = self.open("textures", name, ".png")
            if raw is None:
                self.textures[name] = np.full((16, 16, 4), (220, 0, 220, 255), np.uint8)
            else:
                im = Image.open(io.BytesIO(raw)).convert("RGBA")
                meta = self.open("textures", name, ".png.mcmeta")
                if meta:  # the first picture of a moving one
                    a = json.loads(meta).get("animation", {})
                    im = im.crop((0, 0, a.get("width", im.width), a.get("height", min(im.width, im.height))))
                self.textures[name] = np.array(im)
        return self.textures[name]


def stagione(month, palette):
    """The palette as the client draws it in a month (world/Stagioni), and the colour of the grass: for the previews."""
    green = (0.92, 1, 1, 0.95, 0.62, 0.25, 0.06, 0, 0.12, 0.42, 0.7, 0.85)[month - 1]
    base, end, t = TINTS["grass"], (0x7D, 0xA4, 0x45) if green >= 0.45 else (0xBC, 0xAB, 0x6B), (green - 0.45) / 0.55 * 0.85 if green >= 0.45 else (0.45 - green) / 0.45 * 0.8
    TINTS["grass"] = tuple(round(a + (b - a) * t) for a, b in zip(base, end))
    shown = {}
    if month == 12 or month <= 2:
        shown["foglie_eritrina"] = "foglie_eritrina_potata"
    elif month >= 8:
        shown["foglie_eritrina"] = "foglie_eritrina_verde"
    if month >= 10 or month <= 4:
        shown["foglie_oleandro"] = "foglie_oleandro_verde"
    if month in (4, 5):
        shown["foglie_agrumi"] = "foglie_agrumi_zagara"
    elif 6 <= month <= 10:
        shown["foglie_agrumi"] = "foglie_agrumi_verdi"
    return [s.replace(parse(s)[0], "trapani_mafia:" + shown[parse(s)[0].split(":")[-1]], 1) if parse(s)[0].split(":")[-1] in shown else s for s in palette]


def parse(state):
    name, _, rest = state.partition("[")
    return name, dict(p.split("=") for p in rest.rstrip("]").split(",") if p)


def matches(when, props):
    if "OR" in when:
        return any(matches(w, props) for w in when["OR"])
    if "AND" in when:
        return all(matches(w, props) for w in when["AND"])
    return all(props.get(k, "") in str(v).lower().split("|") for k, v in when.items())


def choice(v, look):
    """One of the models among which the game chooses by the place of the block: {@code look} (0..1) falls in its share of the weights."""
    if not isinstance(v, list):
        return v
    left = look * sum(one.get("weight", 1) for one in v)
    for one in v:
        left -= one.get("weight", 1)
        if left < 0:
            return one
    return v[-1]


def variants(assets, state, look=0.0):
    """The models of a state: [{model, x, y}]; "@" and the name of a model is that model as it is."""
    if state.startswith("@"):
        return [{"model": state[1:]}]
    name, props = parse(state)
    definition = assets.json("blockstates", name)
    if not definition:
        return []
    if "variants" in definition:
        for key, value in definition["variants"].items():
            want = dict(p.split("=") for p in key.split(",") if p)
            if all(props.get(k) == v for k, v in want.items()):
                return [choice(value, look)]
        return []
    return [choice(p["apply"], look) for p in definition.get("multipart", []) if "when" not in p or matches(p["when"], props)]


LOOKS = 10  # how many different throws of the dice are drawn


FACES = {  # corners in the order of the texture: top left, top right, bottom right, bottom left
    "down": lambda a, b: [(a[0], a[1], b[2]), (b[0], a[1], b[2]), (b[0], a[1], a[2]), (a[0], a[1], a[2])],
    "up": lambda a, b: [(a[0], b[1], a[2]), (b[0], b[1], a[2]), (b[0], b[1], b[2]), (a[0], b[1], b[2])],
    "north": lambda a, b: [(b[0], b[1], a[2]), (a[0], b[1], a[2]), (a[0], a[1], a[2]), (b[0], a[1], a[2])],
    "south": lambda a, b: [(a[0], b[1], b[2]), (b[0], b[1], b[2]), (b[0], a[1], b[2]), (a[0], a[1], b[2])],
    "west": lambda a, b: [(a[0], b[1], a[2]), (a[0], b[1], b[2]), (a[0], a[1], b[2]), (a[0], a[1], a[2])],
    "east": lambda a, b: [(b[0], b[1], b[2]), (b[0], b[1], a[2]), (b[0], a[1], a[2]), (b[0], a[1], b[2])],
}


def default_uv(face, a, b):
    return {"down": (a[0], 16 - b[2], b[0], 16 - a[2]), "up": (a[0], a[2], b[0], b[2]), "north": (16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]),
            "south": (a[0], 16 - b[1], b[0], 16 - a[1]), "west": (a[2], 16 - b[1], b[2], 16 - a[1]), "east": (16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1])}[face]


def turn(p, axis, degrees, origin=(8, 8, 8)):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    x, y, z = p[0] - origin[0], p[1] - origin[1], p[2] - origin[2]
    if axis == "x":
        y, z = y * c - z * s, y * s + z * c
    elif axis == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return x + origin[0], y + origin[1], z + origin[2]


class View:
    """The eye above a corner of the block, as far to one side as to the other."""

    def __init__(self, assets, side, scale):
        self.assets, self.side, self.s = assets, side, scale
        self.up = scale * 1.12
        self.stamps, self.solid, self.many = {}, {}, {}

    def look(self, state, x, y, z):
        """Which throw of the dice a block gets from its place: always the first one for the states with a single look."""
        if state not in self.many:
            d = self.assets.json("blockstates", parse(state)[0]) or {}
            self.many[state] = any(isinstance(v, list) for v in d.get("variants", {}).values()) or any(isinstance(p["apply"], list) for p in d.get("multipart", []))
        if not self.many[state]:
            return 0
        n = (x * 3129871) ^ (z * 116129781) ^ y
        return (((n * n * 42317861 + n * 11) & 0xFFFFFFFF) >> 16) % LOOKS

    def flat(self, p):
        """A point of a block (0..16) on the paper, and how near it is."""
        x, y, z = turn(p, "y", 90 * self.side)
        x, y, z = x / 16, y / 16, z / 16
        return (x - z) * self.s, (x + z) * self.s / 2 - y * self.up, x + z + y * self.s / self.up

    def quads(self, state, look):
        name, _ = parse(state)
        out = []
        for v in variants(self.assets, state, (look + 0.5) / LOOKS):
            m = self.assets.model(v["model"])
            for e in m["elements"]:
                a, b = e["from"], e["to"]
                for face, f in e.get("faces", {}).items():
                    texture = f.get("texture", "")
                    for _ in range(8):
                        if isinstance(texture, str) and texture.startswith("#"):
                            texture = m["textures"].get(texture[1:], "")
                        elif isinstance(texture, str) and texture in m["textures"]:
                            texture = m["textures"][texture]
                    corners = FACES[face](a, b)
                    r = e.get("rotation")
                    if r:
                        turns = [(r["axis"], r.get("angle", 0))] if "axis" in r else [(k, r.get(k, 0)) for k in ("x", "y", "z")]
                        for axis, angle in turns:
                            if angle:
                                corners = [turn(c, axis, angle, r.get("origin", (8, 8, 8))) for c in corners]
                    for axis in ("x", "y"):
                        if v.get(axis):
                            corners = [turn(c, axis, -v[axis]) for c in corners]
                    uv = f.get("uv") or default_uv(face, a, b)
                    tint = None
                    if "tintindex" in f and not any(w in name for w in WHITE):
                        tint = TINTS["grass" if "grass" in name else "leaves"]
                    out.append((corners, uv, f.get("rotation", 0), texture, tint, e.get("light_emission", 0), e.get("shade_direction_override")))
        return out

    def free(self, state, look):
        """The free faces of a state (tools/gen_facce.py): (corners in sixteenths, their places in the picture from 0 to 1, the picture, the light), or an empty list."""
        out = []
        for v in variants(self.assets, state, (look + 0.5) / LOOKS):
            m = self.assets.model(v["model"])
            for f in m.get("facce") or ():
                corners = [tuple(f[3 * k:3 * k + 3]) for k in range(4)]
                for axis in ("x", "y"):
                    if v.get(axis):
                        corners = [turn(c, axis, -v[axis]) for c in corners]
                out.append((corners, [(f[12 + 2 * k] / 16, f[13 + 2 * k] / 16) for k in range(4)], m["textures"]["facce"], f[20]))
        return out

    def stamp(self, state, look=0):
        """
        The pictures of one look of a state and where its corner goes, or None when there is nothing to draw: what is solid
        with its depth, and what is half transparent with its own (None when there is none).
        """
        key = (state, look)
        if key in self.stamps:
            return self.stamps[key]
        quads = self.quads(state, look)
        if parse(state)[0] == "minecraft:water":
            quads = [([(0, 14, 0), (16, 14, 0), (16, 14, 16), (0, 14, 16)], (0, 0, 16, 16), 0, "minecraft:block/water_still", TINTS["water"], 0, None)]
        elif "waterlogged=true" in state:
            quads = list(quads) + [([(0, 14, 0), (16, 14, 0), (16, 14, 16), (0, 14, 16)], (0, 0, 16, 16), 0, "minecraft:block/water_still", TINTS["water"], 0, None)]
        drawn = []
        for corners, uv, spin, texture, tint, glow, as_if in quads:
            flat = [self.flat(c) for c in corners]
            # the corners of a side turned to the eye run clockwise on the paper
            if (flat[1][0] - flat[0][0]) * (flat[2][1] - flat[0][1]) - (flat[1][1] - flat[0][1]) * (flat[2][0] - flat[0][0]) <= 0.01:
                continue
            n = np.abs(np.cross(np.subtract(corners[3], corners[0]), np.subtract(corners[1], corners[0])))
            n = n / (np.linalg.norm(n) or 1)
            light = 1.1 if glow else LIGHT.get(as_if) or max(0.5, n[1] * LIGHT["up"] + n[2] * LIGHT["north"] + n[0] * LIGHT["west"])
            drawn.append((sum(c[2] for c in flat), flat, uv, spin, texture, tint, light))
        if not drawn:
            self.stamps[key] = None
            return None
        drawn.sort(key=lambda f: f[0])
        xs = [p[0] for f in drawn for p in f[1]]
        ys = [p[1] for f in drawn for p in f[1]]
        ox, oy = math.floor(min(xs)), math.floor(min(ys))
        size = (math.ceil(max(ys)) - oy + 1, math.ceil(max(xs)) - ox + 1)
        solid, depth = np.zeros(size + (4,), np.float32), np.full(size, -np.inf, np.float32)
        clear, veil = np.zeros(size + (4,), np.float32), np.full(size, -np.inf, np.float32)
        for _, flat, uv, spin, texture, tint, light in drawn:
            self.face(solid, depth, clear, veil, [(p[0] - ox, p[1] - oy, p[2]) for p in flat], uv, spin, self.assets.texture(texture), tint, light)
        self.stamps[key] = (solid, depth, clear if np.isfinite(veil).any() else None, veil, ox, oy)
        return self.stamps[key]

    @staticmethod
    def face(solid, depth, clear, veil, p, uv, spin, texture, tint, light):
        (x0, y0, z0), (x1, y1, z1), _, (x3, y3, z3) = p
        ax, ay, bx, by = x1 - x0, y1 - y0, x3 - x0, y3 - y0
        det = ax * by - ay * bx
        if abs(det) < 1e-6:
            return
        lo, hi = max(0, math.floor(min(q[0] for q in p))), min(solid.shape[1], math.ceil(max(q[0] for q in p)) + 1)
        top, low = max(0, math.floor(min(q[1] for q in p))), min(solid.shape[0], math.ceil(max(q[1] for q in p)) + 1)
        yy, xx = np.mgrid[top:low, lo:hi]
        px, py = xx + 0.5 - x0, yy + 0.5 - y0
        s, t = (px * by - py * bx) / det, (py * ax - px * ay) / det
        inside = (s >= -0.02) & (s <= 1.02) & (t >= -0.02) & (t <= 1.02)
        near = z0 + (z1 - z0) * s + (z3 - z0) * t
        s, t = np.clip(s, 0, 0.9999), np.clip(t, 0, 0.9999)
        for _ in range(int(spin) // 90 % 4):
            s, t = t, 1 - s
        h, w = texture.shape[:2]
        u = (uv[0] + (uv[2] - uv[0]) * s) / 16 * w
        v = (uv[1] + (uv[3] - uv[1]) * t) / 16 * h
        texel = texture[np.clip(v.astype(int), 0, h - 1), np.clip(u.astype(int), 0, w - 1)].astype(np.float32)
        colour = texel[..., :3] * light
        if tint:
            colour = colour * np.array(tint, np.float32) / 255
        alpha = texel[..., 3] / 255
        here = (slice(top, low), slice(lo, hi))
        hard = inside & (alpha > 0.95) & (near > depth[here])
        solid[here][hard] = np.concatenate([colour, np.ones(alpha.shape + (1,), np.float32)], -1)[hard]
        depth[here][hard] = near[hard]
        soft = inside & (alpha > 0.04) & (alpha <= 0.95)
        if soft.any():
            a = np.where(soft, alpha, 0)[..., None]
            part = clear[here]
            part[..., :3] = colour * a + part[..., :3] * (1 - a)
            part[..., 3:4] = a + part[..., 3:4] * (1 - a)
            veil[here][soft] = np.maximum(veil[here], near)[soft]

    def whole(self, state):
        """Whether a state is a full opaque cube."""
        if state not in self.solid:
            ok = False
            if "leaves" not in state and "glass" not in state:
                for v in variants(self.assets, state):
                    m = self.assets.model(v["model"])
                    for e in m["elements"]:
                        if e["from"] == [0, 0, 0] and e["to"] == [16, 16, 16] and len(e.get("faces", {})) == 6:
                            ok = True
            self.solid[state] = ok
        return self.solid[state]


def load(name):
    with open(os.path.join(SRC, name + ".blocchi.txt"), encoding="utf-8") as f:
        palette = f.read().splitlines()
    with gzip.open(os.path.join(SRC, name + ".bin.gz"), "rb") as f:
        raw = f.read()
    x0, y0, z0, w, h, d = struct.unpack_from(">6i", raw)
    return palette, np.frombuffer(raw, ">i2", offset=24).reshape(h, d, w).astype(np.int32), (x0, y0, z0)


def draw(name, side=0, ceiling=None, scale=16, out=None, view=None):
    palette, blocks, (x0, y0, z0) = load(name)
    if ceiling is not None:
        blocks = blocks[:max(1, ceiling - y0 + 1)]
    view = view or View(Assets(), side, scale)
    # the grid turned so that the eye is always over the corner with the greatest x and z
    blocks = np.rot90(blocks, k=side, axes=(1, 2))
    h, d, w = blocks.shape
    solid = np.array([view.whole(s) for s in palette])
    full = np.zeros((h + 1, d + 1, w + 1), bool)
    full[:h, :d, :w] = solid[blocks]
    hidden = full[1:, :d, :w] & full[:h, 1:, :w] & full[:h, :d, 1:]
    empty = np.array([s.split("[")[0] in ("minecraft:air", "minecraft:cave_air", "minecraft:light", "minecraft:structure_void") for s in palette])
    show = ~hidden & ~empty[blocks]
    s, up = view.s, view.up
    left, top = int(d * s) + 2 * s, int(h * up) + 2 * s
    canvas = np.empty((int((w + d) * s / 2 + h * up) + 4 * s, int((w + d) * s) + 4 * s, 3), np.float32)
    canvas[:] = SKY
    nearest = np.full(canvas.shape[:2], -np.inf, np.float32)
    veils = []
    ys, zs, xs = np.nonzero(show)
    for k in np.lexsort((xs, zs, ys)):
        y, z, x = int(ys[k]), int(zs[k]), int(xs[k])
        state = palette[blocks[y, z, x]]
        stamp = view.stamp(state, view.look(state, x, y, z))
        if stamp is None:
            continue
        solid_part, depth, clear, veil, ox, oy = stamp
        px, py = int(round((x - z) * s)) + left + ox, int(round((x + z) * s / 2 - y * up)) + top + oy
        a, b = max(0, py), max(0, px)
        c, e = min(canvas.shape[0], py + depth.shape[0]), min(canvas.shape[1], px + depth.shape[1])
        if c <= a or e <= b:
            continue
        cut = (slice(a - py, c - py), slice(b - px, e - px))
        far = x + z + y * s / up
        here = nearest[a:c, b:e]
        wins = depth[cut] + far > here
        here[wins] = depth[cut][wins] + far
        canvas[a:c, b:e][wins] = solid_part[cut][wins][:, :3]
        if clear is not None:
            veils.append((far, a, b, c, e, clear[cut], veil[cut] + far))
    veils.sort(key=lambda v: v[0])
    for _, a, b, c, e, clear, veil in veils:
        part, seen = canvas[a:c, b:e], veil > nearest[a:c, b:e] - 0.02
        part[seen] += clear[seen][:, :3] - part[seen] * clear[seen][:, 3:4]
    image = Image.fromarray(np.clip(canvas, 0, 255).astype(np.uint8))
    box = Image.fromarray((np.abs(canvas - np.array(SKY)).max(2) > 2).astype(np.uint8) * 255).getbbox()
    image = image.crop(box) if box else image
    path = out or os.path.join(SRC, "%s-%d.png" % (name, side))
    image.save(path)
    print(path, image.size, int(show.sum()), "blocks seen,", len(view.stamps), "kinds")


def main(argv):
    if not argv:
        print(__doc__)
        return
    side = int(argv[1]) if len(argv) > 1 else 0
    ceiling = int(argv[2]) if len(argv) > 2 and argv[2] != "-" else None
    draw(argv[0], side, ceiling, int(argv[3]) if len(argv) > 3 else 16)


if __name__ == "__main__":
    main(sys.argv[1:])
