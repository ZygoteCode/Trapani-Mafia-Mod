"""
Models made of free faces (phase 15 [NC3-201]), for what is curved two ways: bodies of cars, hulls, fuselages. A Mesh is used like a Figure of entita_bb (the same bones, the same boxes painted side by side),
and has besides surfaces, rings, tubes and patches; pictures are drawn once in units of the model and fall on the surfaces along an axis, so that a door goes over ten faces without a break. It writes what the
game reads (assets/trapani_mafia/meshes/<name>.json, loaded by core/client MeshParts) and the project of Blockbench, made through its MCP in the free format.

Sixteen units to the block, the front towards -z, the right side at +x, the ground at 0.
"""
import json
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ART, ROOT  # noqa: E402
from entita_bb import png, shade  # noqa: E402


def sub(a, b):
    return tuple(p - q for p, q in zip(a, b))


def cross(a, b):
    return a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]


def dot(a, b):
    return sum(p * q for p, q in zip(a, b))


def length(a):
    return math.sqrt(dot(a, a))


class Region:
    """A picture in the sheet: where it is, and how many pixels a unit takes in it."""

    def __init__(self, u, v, w, h):
        self.u, self.v, self.w, self.h = u, v, w, h

    def at(self, a, b, edge=0.02):
        """The place in the sheet of a point from 0 to 1 across and down; never quite on its border, where a pixel of what is beside it could be taken."""
        return self.u + edge + min(1, max(0, a)) * (self.w - 2 * edge), self.v + edge + min(1, max(0, b)) * (self.h - 2 * edge)

    def middle(self):
        return self.at(0.5, 0.5)


class Mesh:
    def __init__(self, seed, w, h, grain=0.012):
        self.img, self.size, self.grain = Image.new("RGBA", (w, h), (0, 0, 0, 0)), (w, h), grain
        self.rng = random.Random(seed)
        self.bones, self.quads, self.shelves, self.where = {}, [], [], {}
        self.prese = None  # what the hands of who drives hold: the right one and the left one

    def bone(self, name, pivot, parent=None, turn=None):
        self.bones[name] = (parent, pivot, turn or (0, 0, 0))
        return name

    # -------------------------------------------------------------- the sheet

    def room(self, w, h):
        for k, (top, high, full) in enumerate(self.shelves):
            if h <= high and full + w <= self.size[0] and high - h <= max(3, high // 3):
                self.shelves[k] = (top, high, full + w)
                return full, top
        top = sum(s[1] for s in self.shelves)
        if top + h > self.size[1] or w > self.size[0]:
            raise ValueError("the sheet is full: %d x %d more" % (w, h))
        self.shelves.append((top, h, w))
        return 0, top

    def region(self, w, h, paint, grain=None):
        """A picture of w by h pixels: paint(i, j) is a colour, with a fourth number for how much it covers, or None for a hole."""
        grain = self.grain if grain is None else grain
        u, v = self.room(w, h)
        for j in range(h):
            for i in range(w):
                c = paint(i, j) if callable(paint) else paint
                if c is not None:
                    self.img.putpixel((u + i, v + j), tuple(shade(c, 1 + self.rng.uniform(-grain, grain))) + (c[3] if len(c) > 3 else 255,))
        return Region(u, v, w, h)

    def trim(self, step=32):
        """The sheet no taller than it needs."""
        w, h = self.size[0], min(self.size[1], -(-sum(s[1] for s in self.shelves) // step) * step)
        self.img, self.size = self.img.crop((0, 0, w, h)), (w, h)
        return self

    def swatch(self, colour, size=4):
        """A little of one colour, for what has no drawing: one takes its middle."""
        return self.region(size, size, colour, 0)

    # -------------------------------------------------------------- faces

    def quad(self, bone, group, points, uvs, inside=None, towards=None):
        """A face; it looks away from the point inside, or towards the other. Three points make a triangle."""
        points, uvs = [tuple(map(float, p)) for p in points], [tuple(map(float, p)) for p in uvs]
        if len(points) == 3:
            points.append(points[2])
            uvs.append(uvs[2])
        n = cross(sub(points[1], points[0]), sub(points[2], points[0]))
        if length(n) < 1e-6:
            n = cross(sub(points[2], points[0]), sub(points[3], points[0]))
        if length(n) < 1e-6:
            return  # nothing to see
        middle = tuple(sum(p[k] for p in points) / 4 for k in range(3))
        way = sub(middle, inside) if inside else sub(towards, middle) if towards else n
        if dot(n, way) < 0:
            points, uvs = points[::-1], uvs[::-1]
            if points[0] == points[1]:  # a triangle keeps its double corner last: the first three say which way it looks
                points, uvs = points[1:] + points[:1], uvs[1:] + uvs[:1]
        self.quads.append((bone, group, points, uvs))

    def grid(self, bone, group, rows, uv, inside=None, towards=None):
        """A surface through rows of points; uv(point, row, column) is where each is in the sheet."""
        for r in range(len(rows) - 1):
            for c in range(len(rows[r]) - 1):
                four = [(rows[r][c], r, c), (rows[r][c + 1], r, c + 1), (rows[r + 1][c + 1], r + 1, c + 1), (rows[r + 1][c], r + 1, c)]
                within = inside(four) if callable(inside) else inside
                self.quad(bone, group, [p for p, _, _ in four], [uv(*q) for q in four], within, towards)

    def flat(self, bone, group, points, region, inside=None, towards=None):
        """One face with a whole picture on it: the corners from the upper left one, as one looks at it, going round."""
        self.quad(bone, group, points, [region.at(0, 0), region.at(1, 0), region.at(1, 1), region.at(0, 1)], inside, towards)

    def tube(self, bone, group, rings, sides, colour, caps=(None, None), phase=0.5):
        """A skin over rings (centre, axis a, axis b): each ring a point and two half axes. colour a region, wrapped round once."""
        rows = []
        for (centre, a, b) in rings:
            rows.append([tuple(centre[k] + a[k] * math.cos(t) + b[k] * math.sin(t) for k in range(3)) for t in ((n + phase) * 2 * math.pi / sides for n in range(sides + 1))])
        for r in range(len(rows) - 1):
            middle = tuple((rings[r][0][k] + rings[r + 1][0][k]) / 2 for k in range(3))
            self.grid(bone, group, rows[r:r + 2], lambda p, q, c, r=r: colour.at(c / sides, (r + q) / (len(rows) - 1)), middle)
        for end, cap in ((0, caps[0]), (-1, caps[1])):
            if cap:
                self.disc(bone, group, rings[end], sides, cap, rings[1 if end == 0 else -2][0], phase)

    def disc(self, bone, group, ring, sides, region, inside, phase=0.5):
        """A round face with a picture: two corners at a time, so that it takes half as many faces as it has sides."""
        centre, a, b = ring

        def corner(n):
            t = (n + phase) * 2 * math.pi / sides
            return tuple(centre[k] + a[k] * math.cos(t) + b[k] * math.sin(t) for k in range(3)), region.at(0.5 + math.cos(t) / 2, 0.5 - math.sin(t) / 2)
        mid = (tuple(map(float, centre)), region.middle())
        for n in range(0, sides, 2):
            four = [mid, corner(n), corner(n + 1), corner(n + 2)]
            self.quad(bone, group, [p for p, _ in four], [q for _, q in four], inside)

    # -------------------------------------------------------------- boxes, as a Figure takes them

    def box(self, bone, name, at, size, paint=None, swell=0, like=None):
        """A box painted side by side, a pixel to the unit: paint(side, i, j, w, h) as in entita_bb.Skin; the sides with nothing on them are left out."""
        (x, y, z), (w, h, d) = at, size
        x0, y0, z0, x1, y1, z1 = x - swell, y - swell, z - swell, x + w + swell, y + h + swell, z + d + swell
        corners = {"right": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)), "left": ((x0, y1, z1), (x0, y1, z0), (x0, y0, z0), (x0, y0, z1)), "front": ((x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)),
                   "back": ((x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)), "up": ((x1, y1, z1), (x0, y1, z1), (x0, y1, z0), (x1, y1, z0)), "down": ((x1, y0, z1), (x0, y0, z1), (x0, y0, z0), (x1, y0, z0))}
        away = {"right": (1, 0, 0), "left": (-1, 0, 0), "front": (0, 0, -1), "back": (0, 0, 1), "up": (0, 1, 0), "down": (0, -1, 0)}
        faces = {} if like is None else self.where[like]
        if like is None:
            for side, (sw, sh) in {"right": (d, h), "left": (d, h), "front": (w, h), "back": (w, h), "up": (w, d), "down": (w, d)}.items():
                if sw < 1 or sh < 1:
                    continue
                seen = [[paint(side, i, j, sw, sh) if callable(paint) else paint for i in range(sw)] for j in range(sh)]
                if any(c is not None for row in seen for c in row):
                    faces[side] = self.region(sw, sh, lambda i, j, seen=seen: seen[j][i])
        self.where[name] = faces
        for side, region in faces.items():
            four = corners[side]
            middle = tuple(sum(p[k] for p in four) / 4 for k in range(3))
            self.flat(bone, name, four, region, towards=tuple(m + v for m, v in zip(middle, away[side])))

    def pair(self, bone, name, at, size, paint, swell=0):
        (x, y, z), w = at, size[0]
        self.box("right_" + bone if "right_" + bone in self.bones else bone, name + "_right", at, size, paint, swell)
        self.box("left_" + bone if "left_" + bone in self.bones else bone, name + "_left", (-x - w, y, z), size, None, swell, like=name + "_right")

    # -------------------------------------------------------------- what comes out

    def data(self):
        """What the game reads: the bones as a ModelPart wants them (y down from a block and a half, x the other way), the faces of each with their corners relative to it."""
        w, h = self.size
        out = []
        for name, (parent, pivot, turn) in self.bones.items():
            base = self.bones[parent][1] if parent else (0, 24, 0)
            at = [-(pivot[0] - base[0]), -(pivot[1] - base[1]), pivot[2] - base[2]]
            faces = []
            for bone, _, points, uvs in self.quads:
                if bone == name:
                    for (x, y, z), (u, v) in zip(points, uvs):
                        faces += [round(-(x - pivot[0]), 3), round(-(y - pivot[1]), 3), round(z - pivot[2], 3), round(u / w, 5), round(v / h, 5)]
            out.append({"nome": name, **({"sopra": parent} if parent else {}), "posto": [round(v + 0.0, 4) for v in at], "giro": [-turn[0], -turn[1], turn[2]], "facce": faces})
        return {**({"prese": [round(v, 2) for p in self.prese for v in p]} if self.prese else {}), "ossa": out}

    def write(self, feature, name):
        folder = os.path.join(ROOT, "src", "features", feature, "client", "resources", "assets", "trapani_mafia", "meshes")
        os.makedirs(os.path.dirname(os.path.join(folder, name)), exist_ok=True)
        with open(os.path.join(folder, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(self.data(), f, separators=(",", ":"))
            f.write("\n")

    def project(self, mcp, folder, name, skins):
        """The project of Blockbench, through the MCP: a mesh for each group of faces, under its bone."""
        file = folder + "/" + name + ".bbmodel"
        os.makedirs(os.path.join(ART, folder), exist_ok=True)
        mcp.tool("bbmodel_create", file=file, format="free", name=name, resolution={"width": self.size[0], "height": self.size[1]}, overwrite=True)
        ops = [{"op": "add_texture", "name": n + ".png", "source": png(s), "width": self.size[0], "height": self.size[1]} for n, s in skins]
        for bone, (parent, pivot, turn) in self.bones.items():
            ops.append({"op": "add_group", "name": bone, "origin": list(pivot), "rotation": list(turn), **({"parent": parent} if parent else {})})
        groups = {}
        for bone, group, points, uvs in self.quads:
            groups.setdefault((bone, group), []).append((points, uvs))
        for (bone, group), faces in groups.items():
            pivot, index, list_, out = self.bones[bone][1], {}, [], []
            for points, uvs in faces:
                corners, places = [], []
                for p, uv in zip(points, uvs):
                    key = tuple(round(v, 4) for v in p)
                    if key not in index:
                        index[key] = len(list_)
                        list_.append([round(a - b, 4) for a, b in zip(p, pivot)])
                    if index[key] not in corners:
                        corners.append(index[key])
                        places.append([round(uv[0], 3), round(uv[1], 3)])
                if len(corners) >= 3:
                    out.append({"vertices": corners, "uv": places})
            if out:
                ops.append({"op": "add_mesh", "name": group, "parent": bone, "origin": list(pivot), "vertices": list_, "faces": out, "texture": skins[0][0] + ".png"})
        for k in range(0, len(ops), 200):
            mcp.tool("bbmodel_edit", file=file, operations=ops[k:k + 200])
        text, _ = mcp.tool("bbmodel_validate", file=file, gates=["outliner", "unlisted_nodes", "degenerate"])
        print(name, len(self.quads), "faces,", len(groups), "meshes, sheet full up to", sum(s[1] for s in self.shelves), "of", self.size[1])
        return text
