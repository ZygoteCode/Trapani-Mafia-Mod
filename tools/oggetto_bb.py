"""
Small things made through the Blockbench MCP: each box is painted where it is made, the sheet finds the room for it by itself, and the thing
becomes a project of art/blockbench, checked and exported as an item model. Used by tools/gen_accessori.py.

A painter is paint(side, i, j, w, h), as for the figures (tools/entita_bb.py): front is north (-z); of "right" (east) and "left" (west)
i = 0 is behind; of "up" and "down" i = 0 is the right end and the last j the front; of "front" and "back" i = 0 is the right.
"""
import json
import math
import os
import random

from PIL import Image

from blockbench_mcp import ART
from entita_bb import shade

PACK = os.path.join(ART, "bozze", "assets", "trapani_mafia")
FACES = {"front": "north", "back": "south", "right": "east", "left": "west", "up": "up", "down": "down"}


class Thing:
    """unit: how large a pixel of the painting is in the sixteenths of the model; origin: where (0, 0, 0) is in it."""

    def __init__(self, name, seed, sheet=64, unit=1.0, origin=(0, 0, 0), grain=0.03):
        self.name, self.sheet, self.unit, self.origin, self.grain = name, sheet, unit, origin, grain
        self.img, self.rng = Image.new("RGBA", (sheet, sheet), (0, 0, 0, 0)), random.Random(seed)
        self.shelves, self.elements, self.painted = [], [], {}

    def room(self, w, h):
        for k, (top, high, full) in enumerate(self.shelves):
            if h <= high and full + w <= self.sheet and high - h <= max(2, high // 3):
                self.shelves[k] = (top, high, full + w)
                return full, top
        top = sum(s[1] for s in self.shelves)
        if top + h > self.sheet or w > self.sheet:
            raise ValueError("%s: the sheet is full, %d x %d more" % (self.name, w, h))
        self.shelves.append((top, h, w))
        return 0, top

    def box(self, name, at, size, paint, turn=None, swell=0.0, like=None, sides=None, dense=1):
        """
        A box: its least corner and its size in pixels of the painting; turn = (degrees about x, y, z, the point it turns about), swell makes it a
        little larger all round, like takes the painting of another box, dense paints it finer: so many dots to a pixel. A side with nothing on it is left out.
        """
        u, o = self.unit, self.origin
        w, h, d = size
        area = {"front": (w, h), "back": (w, h), "right": (d, h), "left": (d, h), "up": (w, d), "down": (w, d)}
        faces = {}
        for side, (pw, ph) in area.items():
            if pw <= 0 or ph <= 0 or sides and side not in sides.split():
                continue
            if like:
                found = self.painted[like].get(side)
            else:
                pw, ph = pw * dense, ph * dense
                cols, rows = max(1, math.ceil(pw - 1e-6)), max(1, math.ceil(ph - 1e-6))
                dots = [[paint(side, i, j, cols, rows) for i in range(cols)] for j in range(rows)]
                found = None
                if any(c is not None for row in dots for c in row):
                    x, y = self.room(cols, rows)
                    for j, row in enumerate(dots):
                        for i, c in enumerate(row):
                            if c is not None:
                                # front, up and down are seen from the right end to the left one, right from behind to the front, left and back the other way
                                px = cols - 1 - i if side in ("left", "back", "up", "down") else i
                                py = rows - 1 - j if side == "up" else j
                                self.img.putpixel((x + px, y + py), shade(c, 1 + self.rng.uniform(-self.grain, self.grain)) + (255,))
                    found = (x, y, x + pw, y + ph)
            if found:
                faces[side] = found
        self.painted[name] = faces
        k = 16 / self.sheet
        e = {"name": name, "from": [round(a * u + b - swell, 4) for a, b in zip(at, o)], "to": [round((a + s) * u + b + swell, 4) for a, s, b in zip(at, size, o)],
             "faces": {FACES[side]: {"uv": [round(v * k, 4) for v in uv], "texture": "#0"} for side, uv in faces.items()}}
        if turn:
            x, y, z, about = turn
            e["rotation"] = {"x": x, "y": y, "z": z, "origin": [round(a * u + b, 4) for a, b in zip(about, o)]}
        self.elements.append(e)
        return name

    def carry(self, mcp, folder="personaggi"):
        """Draft, project, checks, export: the path of the exported model."""
        out = [e["name"] for e in self.elements if min(e["from"]) < -16 or max(e["to"]) > 32]
        if out:
            raise ValueError("%s: %s out of -16..32, the game would not load it: move it with origin" % (self.name, out))
        for kind, data in (("textures", None), ("models", None)):
            os.makedirs(os.path.join(PACK, kind, "item"), exist_ok=True)
        self.img.save(os.path.join(PACK, "textures", "item", self.name + ".png"))
        self.img.save(os.path.join(ART, "textures", self.name + ".png"))
        draft = {"textures": {"0": "trapani_mafia:item/" + self.name, "particle": "trapani_mafia:item/" + self.name}, "texture_size": [self.sheet, self.sheet], "elements": self.elements}
        with open(os.path.join(PACK, "models", "item", self.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(draft, f, indent=1)
        project = folder + "/" + self.name + ".bbmodel"
        mcp.tool("bbmodel_import_java_block", model="bozze/assets/trapani_mafia/models/item/" + self.name + ".json", output=project, resource_packs=["bozze"], resolve_parents=False, overwrite=True)
        text, _ = mcp.tool("bbmodel_validate", file=project, gates=["outliner", "unlisted_nodes", "degenerate", "block_limits"])
        try:
            found = json.loads(text)
        except ValueError:
            found = {}
        bad = [v for v in found.get("violations", found.get("issues", []))] if isinstance(found, dict) else []
        if bad or found.get("ok") is False or found.get("passed") is False:
            print(self.name + ":", json.dumps(bad or found)[:400])
        out = "export/item/" + self.name + ".json"
        mcp.tool("bbmodel_export_java_block", file=project, output=out, export_groups=False, export_pivots=False, overwrite=True)
        return os.path.join(ART, *out.split("/"))
