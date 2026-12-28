#!/usr/bin/env python3
"""
A walk in the generated city without the game: the blocks CityPreviewTest wrote to build/anteprime-citta, seen in perspective
from a point of the street, with their models, their textures and the light of the game (sky light and lamps spread from cell to
cell, the shade of every side).

    python -P -E tools/preview_strada.py corso -520 66 160 90 5             from x y z, looking to yaw 90 (west), 5 degrees down
    python -P -E tools/preview_strada.py corso -520 66 160 90 5 notte out.png 1280 720

The yaw is the game's: 0 south, 90 west, 180 north, 270 east. y is the height of the eyes. "giorno", "sera" (the warm light of dusk), "notte" or "pioggia" (a grey sky, and
the rain that falls from it) may follow, then
the picture's name and its size; and at the end "figure=<file.json>", the people and the animals to put in it (tools/figure_bb.py), and
"vero", the walls on their true line, the slopes of the streets and the wide materials, as the game draws them (phase 32-bis; the town has to be built with TRAPANI_PIEGHE=1); "acqua=#rrggbb", the colour the water has in the biome; "mese=2", the month (the leaves and the grass of world/Stagioni); "fuoco=<file.json>", a fire of the country (CityPreviewTest writes it): its flames, its smoke, the black behind it.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import figure_bb  # noqa: E402
import preview_citta as city  # noqa: E402

NEAR = 0.06
STEPS = {"up": (1, 0, 0), "down": (-1, 0, 0), "south": (0, 1, 0), "north": (0, -1, 0), "east": (0, 0, 1), "west": (0, 0, -1)}  # y, z, x
SHADES = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}  # what shade_direction_override asks for
NORMALS = {"up": (0, 1, 0), "down": (0, -1, 0), "south": (0, 0, 1), "north": (0, 0, -1), "east": (1, 0, 0), "west": (-1, 0, 0)}


def spread(source, opaque):
    """Light from its sources to the cells around, one less for every step, never through what is opaque."""
    light = np.where(opaque, 0, source).astype(np.int8)
    for _ in range(15):
        best = light.copy()
        for dy, dz, dx in STEPS.values():
            moved = np.zeros_like(light)
            a = [slice(max(0, d), light.shape[i] + min(0, d)) for i, d in enumerate((dy, dz, dx))]
            b = [slice(max(0, -d), light.shape[i] + min(0, -d)) for i, d in enumerate((dy, dz, dx))]
            moved[tuple(a)] = light[tuple(b)] - 1
            best = np.maximum(best, moved)
        best[opaque] = 0
        if (best == light).all():
            break
        light = best
    return light


def indoors():
    """The light of what stands inside the houses, from its catalogue."""
    path = os.path.join(city.ROOT, "src", "features", "arredi", "main", "resources", "data", "trapani_mafia", "arredi", "interni.json")
    with open(path, encoding="utf-8") as f:
        return {"trapani_mafia:" + p["id"]: p["light"] for p in json.load(f)["pieces"] if "light" in p}


INDOORS = indoors()


def lamp(state):
    """The light a state gives, as near as needed."""
    name, props = city.parse(state)
    if props.get("lit") == "false":
        return 0
    if props.get("luce") == "true":
        return 14
    if name in INDOORS:
        return INDOORS[name]
    for key, level in (("solaio_lampada", 14), ("lanterna", 15), ("lampione", 15), ("croce_farmacia", 12), ("lantern", 15), ("sea_lantern", 15), ("glowstone", 15),
                       ("torch", 14), ("shroomlight", 15), ("froglight", 15), ("redstone_lamp", 15), ("candle", 6)):
        if key in name:
            return level
    if name == "minecraft:light":
        return int(props.get("level", 15))
    return 0


LARGHI = os.path.join(city.ROOT, "src", "features", "world", "main", "resources", "assets", "trapani_mafia", "textures", "block", "larghi")


class Largo:
    """A material four metres wide (world/client/Larghi): each face of a block takes its own sixteenth, by where the block stands."""
    KNOWN = {}

    def __init__(self, name, files):
        self.even = name == "intonaco_scrostato"
        self.squares = [np.asarray(Image.open(f).convert("RGBA")) for f in files]
        self.small = self.squares[0]

    @classmethod
    def of(cls, texture):
        texture = texture.get("sprite", "") if isinstance(texture, dict) else texture
        name = texture.rsplit("/", 1)[-1]
        if "block/materiali/" not in texture:
            return None
        base = name[:-2] if name.endswith(("_b", "_c")) else name
        if base not in cls.KNOWN:
            files = [f for f in (os.path.join(LARGHI, base + e + ".png") for e in ("", "_b", "_c", "_d")) if os.path.exists(f)]
            cls.KNOWN[base] = cls(base, files) if files else None
        return cls.KNOWN[base]

    @staticmethod
    def hash_(x, z, salt):
        """CityHash.at, for the same square to be in the same place as in the game."""
        full = (1 << 64) - 1
        v = ((x & full) << 32 ^ (z & 0xFFFFFFFF) ^ (salt * 0x632BE59BD9B4E019 & full)) & full
        h = v * 0x9E3779B97F4A7C15 & full
        h ^= h >> 31
        h = h * 0xBF58476D1CE4E5B9 & full
        h ^= h >> 29
        return (h ^ h >> 32) & 0x7FFFFFFF

    def piece(self, n, x, y, z):
        k = int(np.argmax(np.abs(n)))
        face = (("west", "east"), ("down", "up"), ("north", "south"))[k][int(n[k] > 0)]
        across = {"north": -1 - x, "south": x, "up": x, "down": x, "west": z, "east": -1 - z}[face]
        down = {"up": z, "down": -1 - z}.get(face, -1 - y)
        which = 0
        if len(self.squares) > 1:
            flat, along = k == 1, k == 2
            a, d, far = (x >> 2 if flat or along else z >> 2), (z >> 2 if flat else y >> 2), (y >> 5 if flat else (z if along else x) >> 5)
            h = self.hash_(a * 31 + far * 7, d * 17 + ("down", "up", "north", "south", "west", "east").index(face), 3215)
            which = h % len(self.squares) if self.even else 0 if h % 5 else 1 + (h >> 4) % (len(self.squares) - 1)
        i, j = across & 3, down & 3
        return self.squares[which][j * 16:j * 16 + 16, i * 16:i * 16 + 16]


class Scene:
    def __init__(self, name, night=False, dusk=False, month=0):
        self.name = name
        self.dusk = dusk and not night
        self.rain = False
        self.fire, self.smoke, self.puffs = None, None, []
        self.palette, self.blocks, self.origin = city.load(name)
        if month:
            self.palette = city.stagione(month, self.palette)
        statues = self.statues()
        self.assets = city.Assets()
        self.view = city.View(self.assets, 0, 16)
        self.night = night
        h, d, w = self.blocks.shape
        self.empty = np.array([s.split("[")[0] in ("minecraft:air", "minecraft:cave_air", "minecraft:light", "minecraft:structure_void") for s in self.palette])
        self.whole = np.array([self.view.whole(s) for s in self.palette])
        self.opaque = self.whole[self.blocks]
        sky = np.zeros((h, d, w), np.int8)
        open_air = np.ones((d, w), bool)
        for y in range(h - 1, -1, -1):
            open_air &= ~self.opaque[y]
            sky[y][open_air] = 15
        self.sky = spread(sky, self.opaque)
        self.glow = spread(np.array([lamp(s) for s in self.palette], np.int8)[self.blocks], self.opaque)
        self.quads = {}
        self.figures = statues
        self.folds = {}
        self.slopes = {}
        self.wide = False

    def statues(self):
        """The statues and the fountains of free faces (tools/gen_statue.py): their blocks show nothing, a figure stands in the place of the first."""
        out, there = [], os.path.join(city.ROOT, "art", "blockbench", "statue")
        names = {f[:-8] for f in os.listdir(there) if f.endswith(".bbmodel")} if os.path.isdir(there) else set()
        for k, state in enumerate(self.palette):
            name, props = city.parse(state)
            name = name.split(":")[-1]
            if name not in names:
                continue
            if props.get("part", "0") == "0" and not name.startswith("portale_"):
                for y, z, x in zip(*np.nonzero(self.blocks == k)):
                    out.append({"model": "statue/" + name, "texture": name, "at": [int(x) + self.origin[0] + 0.5, int(y) + self.origin[1], int(z) + self.origin[2] + 0.5],
                                "yaw": {"north": 180, "east": 270, "south": 0, "west": 90}[props.get("facing", "north")]})
            self.palette[k] = "minecraft:air"
        # the portals of the palaces, at the angle of their walls
        path = os.path.join(city.SRC, self.name + ".portali.json")
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                for p in json.load(f):
                    if p["what"] in names:
                        out.append({"model": "statue/" + p["what"], "texture": p["what"], "at": [p["x"], p["y"], p["z"]], "yaw": 180 - p["degrees"]})
        return out

    def true_lines(self):
        """The walls that run askew on their true line (world/gen/Pieghe), as CityPreviewTest writes them with TRAPANI_PIEGHE: None for what is not drawn, else the corners of the cell and the bare sides."""
        with open(os.path.join(city.SRC, self.name + ".pieghe.json"), encoding="utf-8") as f:
            for x, y, z, to, bare, other in json.load(f):
                self.folds[(x, y, z)] = None if to is None else (np.array(to, np.float64).reshape(4, 2), {s for k, s in enumerate(("down", "up", "north", "south", "west", "east")) if bare >> k & 1}, other)

    def slopes_of_streets(self):
        """The pavings that lean on their corners (world/Pendio), as CityPreviewTest writes them: how high the block is, or 0 for what lies on it, and the height of its corners."""
        with open(os.path.join(city.SRC, self.name + ".pendii.json"), encoding="utf-8") as f:
            for x, y, z, high, to in json.load(f):
                self.slopes[(x, y, z)] = (high, np.array(to, np.float64))

    @staticmethod
    def leaned(c, lean):
        """Points of a paving that leans."""
        high, to = lean
        x, z = c[:, 0], c[:, 2]
        h = (to[0] * (1 - x) + to[1] * x) * (1 - z) + (to[2] * (1 - x) + to[3] * x) * z
        return np.stack([c[:, 0], c[:, 1] / high * h if high else c[:, 1] + h, c[:, 2]], 1)

    @staticmethod
    def bent(c, to):
        """Points of a cell where the fold takes them."""
        x, z = c[:, 0:1], c[:, 2:3]
        plan = (to[0] * (1 - x) + to[1] * x) * (1 - z) + (to[2] * (1 - x) + to[3] * x) * z
        return np.stack([plan[:, 0], c[:, 1], plan[:, 1]], 1)

    @staticmethod
    def corners_of(uv, spin):
        """The places in the picture of the four corners of a face."""
        out = []
        for s, t in ((0, 0), (1, 0), (1, 1), (0, 1)):
            for _ in range(int(spin) // 90 % 4):
                s, t = t, 1 - s
            out.append((uv[0] + (uv[2] - uv[0]) * s, uv[1] + (uv[3] - uv[1]) * t))
        return out

    def light(self, y, z, x):
        """The brightness (0..1) of a cell, the open sky beyond the edges."""
        h, d, w = self.blocks.shape
        if not (0 <= y < h and 0 <= z < d and 0 <= x < w):
            sky, glow = 15, 0
        else:
            sky, glow = int(self.sky[y, z, x]), int(self.glow[y, z, x])

        def curve(level):
            f = level / 15
            return f / (4 - 3 * f)

        day = 0.16 if self.night else 0.62 if self.dusk else 0.66 if self.rain else 1.0
        s, g = curve(sky) * day, curve(glow) * 1.15
        # the night is blue, the dusk is warm: the sun low over the sea, the shadows already cool
        red, green, blue = (0.62, 0.72, 1.0) if self.night else (1.08, 0.86, 0.72) if self.dusk else (0.95, 0.99, 1.06) if self.rain else (1.0, 1.0, 1.0)
        colour = np.array([max(s * red, g), max(s * green, g * 0.88), max(s * blue, g * 0.68)])
        return np.clip(0.04 + 0.96 * colour, 0, 1)

    def faces(self, state, look):
        """The quads of a state in block units: (corners 4x3, normal, uv, spin, texture, tint, glow, side it lies on or None, its shade or None)."""
        key = (state, look)
        if key not in self.quads:
            out = []
            quads = self.view.quads(state, look)
            if city.parse(state)[0] == "minecraft:water":
                quads = [([(0, 14, 0), (16, 14, 0), (16, 14, 16), (0, 14, 16)], (0, 0, 16, 16), 0, "minecraft:block/water_still", city.TINTS["water"], 0, None)]
            elif "waterlogged=true" in state:
                quads = list(quads) + [([(0, 14, 0), (16, 14, 0), (16, 14, 16), (0, 14, 16)], (0, 0, 16, 16), 0, "minecraft:block/water_still", city.TINTS["water"], 0, None)]
            for corners, uv, spin, texture, tint, glow, as_if in quads:
                c = np.array(corners, np.float64) / 16
                n = np.cross(c[3] - c[0], c[1] - c[0])
                size = np.linalg.norm(n)
                if size < 1e-9:
                    continue
                n /= size
                on = None
                for side, normal in NORMALS.items():
                    if np.dot(n, normal) > 0.999 and abs(np.dot(c[0], normal) - (1 if sum(normal) > 0 else 0)) < 1e-3:
                        on = side
                wide = Largo.of(texture) if self.wide else None
                out.append((c, n, uv, spin, wide or self.assets.texture(texture), tint, glow, on, SHADES.get(as_if)))
            self.quads[key] = out
        return self.quads[key]

    def loose(self, state, look):
        """The free faces of a state, a triangle at a time: (corners in blocks, normal, places in the picture, picture, light, the shade of the side it looks to)."""
        key = (state, look, "facce")
        if key not in self.quads:
            out = []
            for corners, uv, texture, glow in self.view.free(state, look):
                image = self.assets.texture(texture)
                whole = np.array(corners, np.float64) / 16
                m = np.cross(whole[2] - whole[0], whole[3] - whole[1])
                k = int(np.argmax(np.abs(m)))
                side = 0.6 if k == 0 else 0.8 if k == 2 else 1.0 if m[1] > 0 else 0.5
                for three in ((0, 1, 2), (0, 2, 3)):
                    c = whole[list(three)]
                    n = np.cross(c[1] - c[0], c[2] - c[0])
                    size = np.linalg.norm(n)
                    if size > 1e-9:
                        out.append((c, n / size, tuple((uv[q][0] * 16, uv[q][1] * 16) for q in three), image, glow, side))
            self.quads[key] = out
        return self.quads[key]

    def written(self):
        """The words on the boards and on the plaques, as ScrittaRenderer writes them: (corners, normal, picture of the words, light)."""
        path = os.path.join(city.SRC, self.name + ".scritte.json")
        if not os.path.exists(path):
            return
        with open(path, encoding="utf-8") as f:
            pieces = json.load(f)
        fonts = os.path.join(city.ROOT, "src", "features", "arredi", "main", "resources", "assets", "trapani_mafia", "font")
        dots = 14  # for a pixel of the model
        for w in pieces:
            x, y, z, wide, high, back = w["strip"]
            longer = 16 * (w["length"] - 1)
            wide += longer
            image = Image.new("RGBA", (max(1, round(wide * dots)), max(1, round(high * dots))), (0, 0, 0, 0))
            pen = ImageDraw.Draw(image)
            size = 100
            font = ImageFont.truetype(os.path.join(fonts, w["font"] + ".ttf"), size)
            n, gap = len(w["lines"]), 0.42
            widest = max([font.getlength(line) for line in w["lines"]] + [1])
            scale = min(wide * dots / widest, high * dots / (0.7 * size * (n + gap * (n - 1))))
            font = ImageFont.truetype(os.path.join(fonts, w["font"] + ".ttf"), max(1, int(size * scale)))
            capital = 0.7 * size * scale
            top = (high * dots - capital * (n + gap * (n - 1))) / 2
            ink = w["ink"] & 0xFFFFFF
            for k, line in enumerate(w["lines"]):
                pen.text((wide * dots / 2 - font.getlength(line) / 2, top + capital * (1 + k * (1 + gap))), line, font=font, fill=(ink >> 16, ink >> 8 & 255, ink & 255, 255), anchor="ls")
            texture = np.asarray(image)
            turn = {"north": lambda a, b: (a, b), "east": lambda a, b: (16 - b, a), "south": lambda a, b: (16 - a, 16 - b), "west": lambda a, b: (b, 16 - a)}[w["facing"]]
            cell, row = (0 if w["length"] > 1 else math.floor((x - 0.01) / 16)), math.floor(y / 16)
            middle = x + longer / 2 - 16 * cell
            for plane, way in ((z, -1), (back, 1)):
                if plane < 0:
                    continue
                corners = []
                for sx, sy in ((-1, 1), (1, 1), (1, -1), (-1, -1)):  # as whoever reads sees them, from the upper left
                    a, b = turn(middle + way * sx * wide / 2, plane + way * 0.02)
                    corners.append((a / 16, w["y"] + (y - 16 * row + sy * high / 2) / 16, b / 16))
                c = np.array(corners)
                fold = self.folds.get((w["x"], w["y"], w["z"]), 0)
                c = (self.bent(c, fold[0]) if fold else c) + np.array((w["x"], 0, w["z"]))
                normal = np.cross(c[3] - c[0], c[1] - c[0])
                normal /= np.linalg.norm(normal)
                here = (w["y"] - self.origin[1], w["z"] - self.origin[2], w["x"] - self.origin[0])
                light = np.array([1.1, 1.05, 0.95]) if w["lit"] else self.light(*here) * (normal[0] ** 2 * 0.6 + normal[2] ** 2 * 0.8)
                yield c, normal, texture, light

    def goods(self, eye):
        """What is for sale behind the panes of the shops, as VetrinaRenderer lays it out: the same as {@code written}."""
        path = os.path.join(city.SRC, self.name + ".vetrine.json")
        if not os.path.exists(path):
            return
        with open(path, encoding="utf-8") as f:
            windows = json.load(f)
        shelves, deep, size = (6.9, 22.1), 9, 6.2
        cards = {}
        for w in windows:
            if math.dist((w["x"], w["y"], w["z"]), eye) > 40:
                continue
            turn = {"north": 0, "east": 90, "south": 180, "west": 270}[w["facing"]]
            cos, sin = math.cos(math.radians(turn)), math.sin(math.radians(turn))

            def place(points):  # from the pixels of the piece that looks north to the world
                a, b = points[:, 0] - 8, points[:, 2] - 8
                return np.stack([w["x"] + (a * cos - b * sin + 8) / 16, w["y"] + points[:, 1] / 16, w["z"] + (a * sin + b * cos + 8) / 16], 1)
            ahead = {"north": (0, -1), "east": (1, 0), "south": (0, 1), "west": (-1, 0)}[w["facing"]]
            here = (w["y"] - self.origin[1], w["z"] + ahead[1] - self.origin[2], w["x"] + ahead[0] - self.origin[0])
            light = self.light(*here) * (0.8 if ahead[0] == 0 else 0.6)
            for k, shelf in enumerate(w["shelves"]):
                space, item = shelf["item"].split(":")
                raw = self.assets.open("textures", space + ":item/" + item, ".png")
                whole = self.assets.json("models", space + ":item/" + item + "_in_mano")
                solid = self.view.quads("@" + space + ":item/" + item + "_in_mano" if whole else shelf["item"] + "[facing=north]", 0) if whole or raw is None else None
                if solid:  # the thing itself, as large as the others and standing on its lowest point
                    points = np.concatenate([np.array(q[0], np.float64) for q in solid])
                    low, high = points.min(0), points.max(0)
                    scale = min(0.62 * 0.9, size / max(3.2, high[0] - low[0], high[1] - low[1]))
                for c in range(shelf["copies"]):
                    n = shelf["copies"]
                    x = 8 if n == 1 else 5 + 6 * c if n == 2 else 3.4 + 4.6 * c
                    z = deep + (-0.9 if c == 1 and n == 3 else 0.3 * c)
                    if solid:
                        for corners, uv, spin, texture, tint, glow, as_if in solid:
                            p = np.array(corners, np.float64)
                            p = np.stack([x + (p[:, 0] - 8) * scale, shelves[k] + (p[:, 1] - low[1]) * scale, z + (p[:, 2] - 8) * scale], 1)
                            q = place(p)
                            normal = np.cross(q[3] - q[0], q[1] - q[0])
                            if np.linalg.norm(normal) > 1e-12:
                                yield q, normal / np.linalg.norm(normal), self.assets.texture(texture), light, uv, spin
                        continue
                    corners = np.array([(x + size / 2, shelves[k] + size, z), (x - size / 2, shelves[k] + size, z), (x - size / 2, shelves[k], z), (x + size / 2, shelves[k], z)])
                    q = place(corners)
                    normal = np.cross(q[3] - q[0], q[1] - q[0])
                    yield q, normal / np.linalg.norm(normal), self.assets.texture(space + ":item/" + item), light, (0, 0, 16, 16), 0
                if math.dist((w["x"], w["y"], w["z"]), eye) < 9:
                    words = shelf["price"]
                    if words not in cards:
                        font = ImageFont.truetype("C:/Windows/Fonts/consolab.ttf", 40) if os.path.exists("C:/Windows/Fonts/consolab.ttf") else ImageFont.load_default()
                        wide = int(font.getlength(words)) + 24
                        image = Image.new("RGBA", (wide, 56), (246, 241, 226, 240))
                        ImageDraw.Draw(image).text((wide / 2, 28), words, font=font, fill=(43, 42, 40, 255), anchor="mm")
                        cards[words] = np.asarray(image)
                    card = cards[words]
                    high = 1.9
                    wide = min(9.6, high * card.shape[1] / card.shape[0])
                    y = shelves[k] + 1.5
                    q = place(np.array([(8 + wide / 2, y + high / 2, 6.3), (8 - wide / 2, y + high / 2, 6.3), (8 - wide / 2, y - high / 2, 6.3), (8 + wide / 2, y - high / 2, 6.3)]))
                    normal = np.cross(q[3] - q[0], q[1] - q[0])
                    yield q, normal / np.linalg.norm(normal), card, light, (0, 0, 16, 16), 0

    def picture(self, eye, yaw, pitch, size=(1280, 720), fov=70, far=160):
        width, height = size
        f = height / 2 / math.tan(math.radians(fov) / 2)
        yaw, pitch = math.radians(yaw), math.radians(pitch)
        ahead = np.array([-math.sin(yaw) * math.cos(pitch), -math.sin(pitch), math.cos(yaw) * math.cos(pitch)])
        right = np.array([-math.cos(yaw), 0.0, -math.sin(yaw)])
        up = np.cross(right, ahead)
        eye = np.array(eye, np.float64)
        sky_top, sky_low = (np.array(c, np.float32) for c in (((10, 14, 30), (24, 30, 52)) if self.night else ((58, 76, 132), (238, 158, 104)) if self.dusk else ((88, 97, 108), (150, 158, 164)) if self.rain else ((112, 160, 228), (190, 212, 235))))
        rows = np.linspace(0, 1, height, dtype=np.float32)[:, None, None]
        canvas = np.broadcast_to(sky_top * (1 - rows) + sky_low * rows, (height, width, 3)).copy()
        fog = np.array((20, 24, 42) if self.night else (196, 146, 120) if self.dusk else (146, 154, 160) if self.rain else (190, 212, 235), np.float32)
        depth = np.full((height, width), np.inf, np.float32)
        x0, y0, z0 = self.origin
        h, d, w = self.blocks.shape
        shown = ~self.empty[self.blocks]
        buried = self.opaque.copy()
        for dy, dz, dx in STEPS.values():
            near = np.zeros_like(buried)
            a = [slice(max(0, -s), self.blocks.shape[i] + min(0, -s)) for i, s in enumerate((dy, dz, dx))]
            b = [slice(max(0, s), self.blocks.shape[i] + min(0, s)) for i, s in enumerate((dy, dz, dx))]
            near[tuple(a)] = self.opaque[tuple(b)]
            buried &= near
        ys, zs, xs = np.nonzero(shown & ~buried)
        centre = np.stack([xs + x0 + 0.5, ys + y0 + 0.5, zs + z0 + 0.5], 1) - eye
        along = centre @ ahead
        reach = np.linalg.norm(centre, axis=1)
        half = math.hypot(width, height) / 2 / f
        keep = (reach < far) & (along > -2) & (np.linalg.norm(centre - np.outer(along, ahead), axis=1) < np.maximum(along, 0) * half + 3)
        order = np.flatnonzero(keep)
        order = order[np.argsort(reach[order])]
        veils, drawn = [], 0
        for k in order:
            y, z, x = int(ys[k]), int(zs[k]), int(xs[k])
            state = self.palette[self.blocks[y, z, x]]
            corner = np.array([x + x0, y + y0, z + z0], np.float64) - eye
            fold = self.folds.get((x + x0, y + y0, z + z0), 0)
            if fold is None:
                continue
            if fold and fold[2]:
                state = fold[2]
            lean = self.slopes.get((x + x0, y + y0, z + z0)) if self.slopes else None
            black = self.fire is not None and self.burnt(x + x0, z + z0, state)
            if reach[k] < 30:  # what is made of free faces, near enough to tell; farther away its boxes
                round_ones = self.loose(state, self.view.look(state, x + x0, y + y0, z + z0))
                if round_ones:
                    here_light = self.light(y, z, x)
                    for c, n, uv, texture, glow, side in round_ones:
                        if fold:
                            c = self.bent(c, fold[0])
                            n = np.cross(c[1] - c[0], c[2] - c[0])
                            n = n / max(1e-12, np.linalg.norm(n))
                        p = c + corner
                        if np.dot(n, p[0]) >= 0:
                            continue
                        cam = np.stack([p @ right, p @ up, p @ ahead], 1)
                        box = self.bounds(cam, f, width, height)
                        if box is not None:
                            light = np.array([1.1, 1.05, 0.95]) * glow / 15 if glow else here_light * side
                            drawn += self.fill(canvas, depth, veils, box, p, n, uv, 0, texture, None, light, right, up, ahead, f, width, height, fog, far)
                    continue
            for c, n, uv, spin, texture, tint, glow, on, as_if in self.faces(state, self.view.look(state, x + x0, y + y0, z + z0)):
                if isinstance(texture, Largo):
                    texture = texture.piece(n, x + x0, y + y0, z + z0)
                if fold or lean:
                    cell = (y, z, x)
                    if on:
                        cell = tuple(int(v) for v in np.add(cell, STEPS[on]))
                        inside = 0 <= cell[0] < h and 0 <= cell[1] < d and 0 <= cell[2] < w
                        if inside and self.opaque[cell]:
                            if not (on in fold[1] if fold else on not in ("up", "down")):
                                continue
                            cell = (y, z, x)
                    side = as_if or n[0] ** 2 * 0.6 + n[2] ** 2 * 0.8 + n[1] ** 2 * (1.0 if n[1] > 0 else 0.5)
                    there, places = (self.bent(c, fold[0]) if fold else self.leaned(c, lean)) + corner, self.corners_of(uv, spin)
                    for three in ((0, 1, 2), (0, 2, 3)):
                        p = there[list(three)]
                        m = np.cross(p[1] - p[0], p[2] - p[0])
                        size_of = np.linalg.norm(m)
                        if size_of < 1e-9 or np.dot(m, p[0]) <= 0:  # the corners go round the other way than in the free faces
                            continue
                        m = -m / size_of
                        box = self.bounds(np.stack([p @ right, p @ up, p @ ahead], 1), f, width, height)
                        if box is not None:
                            shade = side if on is None or on in ("up", "down") else m[0] ** 2 * 0.6 + m[2] ** 2 * 0.8 + m[1] ** 2 * (1.0 if m[1] > 0 else 0.5)
                            light = np.array([1.1, 1.05, 0.95]) * glow / 15 if glow else self.light(*cell) * shade
                            drawn += self.fill(canvas, depth, veils, box, p, m, tuple(places[q] for q in three), 0, texture, black or tint, light, right, up, ahead, f, width, height, fog, far)
                    continue
                p = c + corner
                if np.dot(n, p[0]) >= -1e-6:
                    continue
                cell = (y, z, x)
                if on:
                    cell = tuple(int(v) for v in np.add(cell, STEPS[on]))
                    if 0 <= cell[0] < h and 0 <= cell[1] < d and 0 <= cell[2] < w and self.opaque[cell]:
                        beside = self.slopes.get((cell[2] + x0, cell[0] + y0, cell[1] + z0)) if self.slopes else None
                        if beside is None or beside[1].min() > 0.999:
                            continue
                        cell = (y, z, x)
                cam = np.stack([p @ right, p @ up, p @ ahead], 1)
                box = self.bounds(cam, f, width, height)
                if box is None:
                    continue
                a, b, c0, e0 = box
                here = depth[a:b, c0:e0]
                if here.size == 0 or float(cam[:, 2].min()) > float(here.max()):
                    continue
                if glow:
                    light = np.array([1.1, 1.05, 0.95]) * glow / 15
                else:
                    side = as_if or n[0] ** 2 * 0.6 + n[2] ** 2 * 0.8 + n[1] ** 2 * (1.0 if n[1] > 0 else 0.5)
                    light = self.light(*cell) * side
                drawn += self.fill(canvas, depth, veils, (a, b, c0, e0), p, n, uv, spin, texture, black or tint, light, right, up, ahead, f, width, height, fog, far)
        if self.fire is not None:
            for p, n, uv, texture, light in self.blaze(eye):
                cam = np.stack([p @ right, p @ up, p @ ahead], 1)
                box = self.bounds(cam, f, width, height)
                if box is not None:
                    drawn += self.fill(canvas, depth, veils, box, p, n, uv, 0, texture, None, light, right, up, ahead, f, width, height, fog, 4000)
        for spec in self.puffs:
            for p, n, uv, texture, light in self.puff(eye, *spec):
                cam = np.stack([p @ right, p @ up, p @ ahead], 1)
                box = self.bounds(cam, f, width, height)
                if box is not None:
                    drawn += self.fill(canvas, depth, veils, box, p, n, uv, 0, texture, None, light, right, up, ahead, f, width, height, fog, 4000)
        for c, n, texture, light, uv, spin in self.goods(eye):
            p = c - eye
            if np.dot(n, p[0]) < -1e-6:
                cam = np.stack([p @ right, p @ up, p @ ahead], 1)
                box = self.bounds(cam, f, width, height)
                if box is not None:
                    drawn += self.fill(canvas, depth, veils, box, p, n, uv, spin, texture, None, light, right, up, ahead, f, width, height, fog, far)
        for c, n, texture, light in self.written():
            p = c - eye
            if np.dot(n, p[0]) < -1e-6:
                cam = np.stack([p @ right, p @ up, p @ ahead], 1)
                box = self.bounds(cam, f, width, height)
                if box is not None:
                    drawn += self.fill(canvas, depth, veils, box, p, n, (0, 0, 16, 16), 0, texture, None, light, right, up, ahead, f, width, height, fog, far)
        for spec in self.figures:
            x, y, z = spec["at"]
            if math.dist((x, y, z), eye) > far:
                continue
            x, y, z = spec.get("lit", (x, y, z))  # a ship has the light of the deck, not of the water it lies in
            here = self.light(math.floor(y + 0.4) - self.origin[1], math.floor(z) - self.origin[2], math.floor(x) - self.origin[0])
            for c, uv, texture in figure_bb.faces(spec):
                n = np.cross(c[1] - c[0], c[2] - c[0]) if len(c) == 3 else np.cross(c[3] - c[0], c[1] - c[0])
                size_of = np.linalg.norm(n)
                p = c - eye
                if len(c) == 3 and np.dot(n, p[0]) > 0:
                    n = -n  # the game draws both sides of what is made of free faces
                if size_of < 1e-12 or np.dot(n, p[0]) >= 0:
                    continue
                n = n / size_of
                cam = np.stack([p @ right, p @ up, p @ ahead], 1)
                box = self.bounds(cam, f, width, height)
                if box is not None:
                    light = here * (0.62 + 0.38 * max(0.0, float(n @ np.array((0.2, 0.9, -0.39)))) + 0.1 * n[0] ** 2)
                    drawn += self.fill(canvas, depth, veils, box, p, n, uv, 0, texture, None, light, right, up, ahead, f, width, height, fog, far)
        for near, (a, b, c0, e0), colour, alpha, where in sorted(veils, key=lambda v: -v[0]):
            part = canvas[a:b, c0:e0]
            seen = alpha * (where < depth[a:b, c0:e0] + 1e-3)
            part += (colour - part) * seen[..., None]
        if self.smoke:  # a room full of it (phase 26 [VF-20]): the fog of the game, which begins at once and is full at that distance
            away, *grey = self.smoke
            thick = np.clip((depth - 0.08 * away) / (0.92 * away), 0, 1)[..., None]
            canvas += (np.array(grey, np.float32) - canvas) * thick
        if self.rain:
            self.drops(canvas, depth, f, width, height)
        print("%d blocks, %d faces" % (len(order), drawn))
        return Image.fromarray(np.clip(canvas, 0, 255).astype(np.uint8))

    # what takes the colour of the ashes: as Bruciato has it in the game
    BURNS = ("grass_block", "short_grass", "short_dry_grass", "tall_dry_grass", "poppy", "dandelion", "oxeye_daisy", "allium", "coarse_dirt", "fern", "bush", "tall_grass", "large_fern", "_leaves", "leaf_litter", "lentisco", "timo", "euforbia", "agave", "ficodindia", "grano", "sulla", "canna", "terra_rossa", "terra_bruna", "palma_nana",
             "podzol", "spruce_log", "tronco_sottile", "foglie_ficus", "foglie_olivo", "foglie_pino", "foglie_agrumi", "foglie_oleandro")

    def burnt(self, x, z, state):
        """The colour of the ashes for a block a fire has gone over, or None."""
        q = self.fire
        h = (x * 73856093 ^ z * 19349663) & 0xFFFF
        c, r = (x - q["x0"] + h % 5 - 2) // 4, (z - q["z0"] + (h >> 4) % 5 - 2) // 4
        if not (0 <= c < 96 and 0 <= r < 96) or q["cells"][r * 96 + c] not in (1, 2):
            return None
        name = state.split("[")[0].split(":")[1]
        return tuple(int(v * (0.85 + (h >> 8) % 30 / 100)) for v in (29, 26, 23)) if any(b in name for b in self.BURNS) and "arata" not in name else None

    def blaze(self, eye):
        """The flames on the cells that burn and the column of smoke, as FuocoClient draws them: (corners from the eye, normal, uv, picture, light)."""
        q = self.fire
        base = os.path.join(city.ROOT, "src", "features", "provincia", "client", "resources", "assets", "trapani_mafia", "textures", "entity", "fuoco")
        flames, smoke = (np.asarray(Image.open(os.path.join(base, n + ".png")).convert("RGBA")) for n in ("fiamme", "fumo"))
        live = [i for i, c in enumerate(q["cells"]) if c == 1]
        r = np.random.default_rng(3)
        x0, y0, z0 = self.origin
        h, d, w = self.blocks.shape

        def top(x, z):
            i, k = int(x) - x0, int(z) - z0
            if not (0 <= i < w and 0 <= k < d):
                return None
            column = np.flatnonzero(self.whole[self.blocks[:, k, i]])
            return y0 + (int(column[-1]) + 1 if len(column) else 0)
        for i in live:
            for k in range(3):
                x, z = q["x0"] + (i % 96) * 4 + r.uniform(0, 4), q["z0"] + (i // 96) * 4 + r.uniform(0, 4)
                y = top(x, z)
                if y is None or math.hypot(x - eye[0], z - eye[2]) > 170:
                    continue
                high = r.uniform(1.1, 3.2)
                dx, dz = x - eye[0], z - eye[2]
                n = max(0.01, math.hypot(dx, dz))
                rx, rz = -dz / n * high * 0.36, dx / n * high * 0.36
                lx, lz = q["wx"] * high * 0.45, q["wz"] * high * 0.45
                p = np.array([(x - rx + lx, y + high, z - rz + lz), (x + rx + lx, y + high, z + rz + lz), (x + rx, y, z + rz), (x - rx, y, z - rz)]) - eye
                m = np.cross(p[3] - p[0], p[1] - p[0])
                m /= np.linalg.norm(m)
                if np.dot(m, p[0]) > 0:
                    m = -m
                frame = int(r.integers(8))
                yield p, m, (frame * 2, 0, frame * 2 + 2, 16), flames, np.array([1.15, 1.08, 1.0])
        if not live:
            return
        strong = min(1, max(0.12, len(live) / 170))
        sky = np.array([0.42, 0.36, 0.3]) if self.dusk else np.array([0.2, 0.2, 0.22]) if self.night else np.array([1.0, 1.0, 1.0])
        some = [live[k * len(live) // min(14, len(live))] for k in range(min(14, len(live)))]
        for k in range(420):
            age = (k + 0.5) / 420
            i = some[int(r.integers(len(some)))]
            bx, bz = q["x0"] + (i % 96 + 0.5) * 4, q["z0"] + (i // 96 + 0.5) * 4
            up, ground = age ** 0.8 * (50 + 190 * strong), top(bx, bz)
            ground = ground if ground is not None else top(x0 + w // 2, z0 + d // 2)
            lean = up * 0.95 * age + 6 * age
            c = np.array([bx + q["wx"] * lean + math.sin(age * 9 + k) * (2 + 9 * age), ground + 2 + up, bz + q["wz"] * lean + math.cos(age * 8 + k) * (2 + 9 * age)]) - eye
            size = (9 + age * (34 + 66 * strong)) * r.uniform(0.8, 1.3)
            to = c / np.linalg.norm(c)
            across = np.cross(to, (0, 1, 0))
            across = across / np.linalg.norm(across) * size / 2
            high = np.cross(across, to)
            high = high / np.linalg.norm(high) * size / 2
            p = np.array([c - across + high, c + across + high, c + across - high, c - across - high])
            grey = (70 + 105 * age + r.uniform(0, 15)) / 255
            much = min(1, age * 10) * (1 - age) ** 1.1 * (0.36 + 0.3 * strong) * 0.72
            tile = smoke[:, 32 * (k % 4):32 * (k % 4) + 32].copy()
            tile[..., :3] = np.clip(tile[..., :3] * grey * np.array([1.0, 0.96, 0.9]) * 1.25, 0, 255)
            tile[..., 3] = np.minimum(240, tile[..., 3] * much).astype(np.uint8)
            yield p, -to, (0, 0, 16, 16), tile, sky

    def puff(self, eye, kind, x, y, z, dx, dz, strong):
        """What comes out of a window that burns: the smoke that rolls out and up along (dx, dz), the flames in the middle of it; or, with kind "fiamma", a fire on the floor of a room; "getto", the water of a hose from (x, y, z) on."""
        base = os.path.join(city.ROOT, "src", "features", "provincia", "client", "resources", "assets", "trapani_mafia", "textures", "entity", "fuoco")
        flames, smoke = (np.asarray(Image.open(os.path.join(base, n + ".png")).convert("RGBA")) for n in ("fiamme", "fumo"))
        r = np.random.default_rng(int(abs(x) * 7 + abs(z) * 13) % 9973)

        def card(c, size, high):
            to = c / np.linalg.norm(c)
            across = np.cross(to, (0, 1, 0))
            across = across / np.linalg.norm(across) * size / 2
            up = np.cross(across, to)
            up = up / np.linalg.norm(up) * high / 2
            return np.array([c - across + up, c + across + up, c + across - up, c - across - up]), -to
        if kind == "getto":
            for k in range(160):
                t = (k + 0.5) / 160
                c = np.array([x + dx * t, y + strong * t - 0.6 * t * t, z + dz * t]) + r.normal(0, 0.03 + 0.12 * t, 3) - eye
                tile = smoke[:, 32 * (k % 4):32 * (k % 4) + 32].copy()
                tile[..., :3] = (214, 232, 244)
                tile[..., 3] = np.minimum(235, tile[..., 3] * 0.8).astype(np.uint8)
                p, n = card(c, 0.16 + 0.4 * t, 0.16 + 0.4 * t)
                yield p, n, (0, 0, 16, 16), tile, np.array([1.0, 1.0, 1.0])
            return
        for k in range(int(26 * strong) if kind == "fiamma" or strong > 0.5 else 0):
            wide = 0.5 if kind == "fiamma" else 0.35
            high = r.uniform(0.5, 1.3) * strong * (1.0 if kind == "fiamma" else 0.8)
            c = np.array([x + r.uniform(-wide, wide), y + high / 2 + (r.uniform(0, 0.4) if kind == "fiamma" else r.uniform(-0.5, 0.3)), z + r.uniform(-wide, wide)]) - eye
            p, n = card(c, high * 0.7, high)
            frame = int(r.integers(8))
            yield p, n, (frame * 2, 0, frame * 2 + 2, 16), flames, np.array([1.2, 1.1, 1.0])
        if kind == "fiamma":
            return
        for k in range(230):
            age = (k + 0.5) / 230
            out, up = 0.25 + 2.2 * age ** 0.7, age ** 1.15 * (8 + 16 * strong)
            c = np.array([x + dx * out + r.normal(0, 0.18 + 1.5 * age), y + 0.4 + up + r.normal(0, 0.2), z + dz * out + r.normal(0, 0.18 + 1.5 * age)]) - eye
            size = (0.8 + 5.4 * age) * r.uniform(0.8, 1.25)
            p, n = card(c, size, size)
            tile = smoke[:, 32 * (k % 4):32 * (k % 4) + 32].copy()
            tile[..., :3] = np.clip(tile[..., :3] * (0.2 + 0.42 * age + r.uniform(0, 0.05)) * np.array([1.0, 0.97, 0.93]), 0, 255)
            tile[..., 3] = np.minimum(240, tile[..., 3] * (1 - age) ** 0.8 * (0.5 + 0.4 * strong)).astype(np.uint8)
            yield p, n, (0, 0, 16, 16), tile, np.array([0.42, 0.36, 0.3]) if self.dusk else np.array([0.3, 0.3, 0.33]) if self.night else np.array([1.0, 1.0, 1.0])

    @staticmethod
    def drops(canvas, depth, f, width, height):
        """The rain: streaks a little slanted by the wind, the nearer the longer, behind what stands before them."""
        r = np.random.default_rng(7)
        for away in np.sort(r.uniform(1.6, 26, int(width * height / 330)))[::-1]:
            x, y = r.uniform(-0.05, 1.05) * width, r.uniform(-0.2, 1) * height
            long, wide = 0.62 * f / away, max(1.0, 0.011 * f / away)
            alpha = 0.34 * (1 - away / 30)
            for k in range(int(long)):
                a, b = int(y + k), x + 0.12 * k
                c0, c1 = int(b), int(math.ceil(b + wide))
                if 0 <= a < height and c1 > 0 and c0 < width:
                    c0, c1 = max(0, c0), min(width, c1)
                    seen = alpha * (depth[a, c0:c1] > away)
                    canvas[a, c0:c1] += (np.array((205, 214, 222), np.float32) - canvas[a, c0:c1]) * seen[:, None]

    @staticmethod
    def bounds(cam, f, width, height):
        """The rectangle of the picture a face may touch, its corners behind the eye cut away."""
        points = []
        for i in range(len(cam)):
            a, b = cam[i], cam[(i + 1) % len(cam)]
            if a[2] > NEAR:
                points.append(a)
            if (a[2] > NEAR) != (b[2] > NEAR):
                t = (NEAR - a[2]) / (b[2] - a[2])
                points.append(a + (b - a) * t)
        if not points:
            return None
        u = [width / 2 + q[0] / q[2] * f for q in points]
        v = [height / 2 - q[1] / q[2] * f for q in points]
        c0, e0 = max(0, math.floor(min(u))), min(width, math.ceil(max(u)) + 1)
        a, b = max(0, math.floor(min(v))), min(height, math.ceil(max(v)) + 1)
        return None if c0 >= e0 or a >= b else (a, b, c0, e0)

    @staticmethod
    def fill(canvas, depth, veils, box, p, n, uv, spin, texture, tint, light, right, up, ahead, f, width, height, fog, far):
        a, b, c0, e0 = box
        u = (np.arange(c0, e0) + 0.5 - width / 2) / f
        v = (height / 2 - np.arange(a, b) - 0.5) / f
        ray = ahead + u[None, :, None] * right + v[:, None, None] * up
        facing = ray @ n
        with np.errstate(divide="ignore", invalid="ignore"):
            away = np.dot(p[0], n) / facing  # the depth along the axis of the eye, for the rays have length one on it
        ok = (facing < -1e-9) & (away > NEAR)
        hit = ray * np.where(ok, away, 1)[..., None] - p[0]
        three = len(p) == 3
        e1, e2 = p[1] - p[0], p[2 if three else 3] - p[0]
        if three:  # how much of each corner there is in a point
            aa, bb, ab = e1 @ e1, e2 @ e2, e1 @ e2
            whole = aa * bb - ab * ab
            if whole < 1e-14:
                return 0
            ha, hb = hit @ e1, hit @ e2
            s, t = (bb * ha - ab * hb) / whole, (aa * hb - ab * ha) / whole
            ok &= (s >= -4e-6) & (t >= -4e-6) & (s + t <= 1.000004) & (away < depth[a:b, c0:e0])
        else:
            s, t = hit @ e1 / (e1 @ e1), hit @ e2 / (e2 @ e2)
            ok &= (s >= -1e-4) & (s <= 1.0001) & (t >= -1e-4) & (t <= 1.0001) & (away < depth[a:b, c0:e0])
        if not ok.any():
            return 0
        s, t = np.clip(s, 0, 0.9999), np.clip(t, 0, 0.9999)
        for _ in range(int(spin) // 90 % 4):
            s, t = t, 1 - s
        th, tw = texture.shape[:2]
        if three:
            across, down = (uv[0][k] + (uv[1][k] - uv[0][k]) * s + (uv[2][k] - uv[0][k]) * t for k in (0, 1))
        else:
            across, down = uv[0] + (uv[2] - uv[0]) * s, uv[1] + (uv[3] - uv[1]) * t
        texel = texture[np.clip((down / 16 * th).astype(int), 0, th - 1), np.clip((across / 16 * tw).astype(int), 0, tw - 1)].astype(np.float32)
        colour = texel[..., :3] * light.astype(np.float32)
        if tint:
            colour = colour * np.array(tint, np.float32) / 255
        mist = np.clip((away / far) ** 2, 0, 1)[..., None].astype(np.float32)
        colour = colour * (1 - mist) + fog * mist
        alpha = texel[..., 3] / 255
        hard = ok & (alpha > 0.95)
        canvas[a:b, c0:e0][hard] = colour[hard]
        depth[a:b, c0:e0][hard] = away[hard]
        soft = ok & (alpha > 0.04) & (alpha <= 0.95)
        if soft.any():
            veils.append((float(away[soft].mean()), box, colour, np.where(soft, alpha, 0), np.where(soft, away, np.inf)))
        return 1


def main(argv):
    if len(argv) < 6:
        print(__doc__)
        return
    name, numbers, rest = argv[0], [float(v) for v in argv[1:6]], [a for a in argv[6:] if not a.startswith(("figure=", "acqua=", "fuoco=", "sbuffo=", "fiamma=", "getto=", "dentro=", "mese=", "fov="))]
    figures = [a[7:] for a in argv[6:] if a.startswith("figure=")]
    for a in argv[6:]:
        if a.startswith("acqua="):  # the colour of the water in the biome, #rrggbb
            city.TINTS["water"] = tuple(int(a[-6:][k:k + 2], 16) for k in (0, 2, 4))
    rest = [a for a in rest if a != "vero"]
    night = bool(rest) and rest[0] == "notte"
    dusk = bool(rest) and rest[0] == "sera"
    rain = bool(rest) and rest[0] == "pioggia"
    if rest and rest[0] in ("giorno", "sera", "notte", "pioggia"):
        rest = rest[1:]
    out = rest[0] if rest else os.path.join(city.SRC, name + "-strada.png")
    size = (int(rest[1]), int(rest[2])) if len(rest) > 2 else (1280, 720)
    scene = Scene(name, night, dusk, next((int(a[5:]) for a in argv[6:] if a.startswith("mese=")), 0))
    scene.rain = rain
    if "vero" in argv[6:]:
        scene.true_lines()
        scene.slopes_of_streets()
        scene.wide = True
    for a in argv[6:]:
        if a.startswith("fuoco="):
            with open(a[6:], encoding="utf-8") as f:
                scene.fire = json.load(f)
        elif a.startswith(("sbuffo=", "fiamma=", "getto=")):  # x,y,z,dx,dz,strong
            scene.puffs.append((a[:a.index("=")], *(float(v) for v in a[a.index("=") + 1:].split(","))))
        elif a.startswith("dentro="):  # how far one sees, and the colour of the smoke
            scene.smoke = [float(v) for v in a[7:].split(",")]
    for path in figures:
        with open(path, encoding="utf-8") as f:
            scene.figures += json.load(f)
    scene.picture(numbers[:3], numbers[3], numbers[4], size, next((float(a[4:]) for a in argv[6:] if a.startswith("fov=")), 70)).save(out)
    print(out)


if __name__ == "__main__":
    main(sys.argv[1:])
