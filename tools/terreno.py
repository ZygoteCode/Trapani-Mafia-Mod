#!/usr/bin/env python3
"""
Reads the terrain of the mod (trapani_terrain.tpth, written by build_terrain.py, read in the game by TerrainModel)
without Java, to know the ground while designing what stands on it.

    python tools/terreno.py 6976 -1763                         the height at a point, in metres above the sea
    python tools/terreno.py mappa out.png 6820 -1870 7040 -1700 5   a map with contour lines and the outlines of OSM,
                                                                    five pixels to a block

Coordinates are blocks of the game (x east, z south).
"""
import math
import os
import struct
import sys
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FILE = os.path.join(ROOT, "src", "features", "world", "main", "resources", "data", "trapani_mafia", "city", "trapani_terrain.tpth")


class Terrain:
    def __init__(self, path=FILE):
        with open(path, "rb") as f:
            b = f.read()
        if b[:4] != b"TPTH":
            raise SystemExit("not a terrain file: " + path)
        _, self.cell, self.x0, self.z0, self.cols, self.rows, self.tile = struct.unpack(">iiiiiii", b[4:32])
        self.tiles_x, tiles_z = -(-self.cols // self.tile), -(-self.rows // self.tile)
        self.packed, self.open, p = [], {}, 32
        for _ in range(self.tiles_x * tiles_z):
            n = struct.unpack(">i", b[p:p + 4])[0]
            self.packed.append(b[p + 4:p + 4 + n])
            p += 4 + n

    def values(self, k):
        if k not in self.open:
            t = self.tile
            raw = struct.unpack(">%dh" % (t * t), zlib.decompress(self.packed[k]))
            v = [0] * (t * t)
            for y in range(t):
                for x in range(t):
                    left = v[y * t + x - 1] if x else 0
                    up = v[(y - 1) * t + x] if y else 0
                    corner = v[(y - 1) * t + x - 1] if x and y else 0
                    v[y * t + x] = raw[y * t + x] + left + up - corner
            self.open[k] = v
        return self.open[k]

    def quarters(self, col, row):
        t = self.tile
        return self.values(row // t * self.tiles_x + col // t)[row % t * t + col % t]

    def at(self, x, z):
        fx, fz = (x - self.x0 - self.cell / 2) / self.cell, (z - self.z0 - self.cell / 2) / self.cell
        ix, iz = max(0, min(self.cols - 2, math.floor(fx))), max(0, min(self.rows - 2, math.floor(fz)))
        tx, tz = max(0, min(1, fx - ix)), max(0, min(1, fz - iz))
        a, b, c, d = self.quarters(ix, iz), self.quarters(ix + 1, iz), self.quarters(ix, iz + 1), self.quarters(ix + 1, iz + 1)
        return ((a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz) / 4


def picture(path, x0, z0, x1, z1, s=5, step=5):
    from PIL import Image, ImageDraw
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import citydata
    t = Terrain()
    w, h = int((x1 - x0) * s), int((z1 - z0) * s)
    grid = {(x, z): t.at(x + 0.5, z + 0.5) for z in range(int(z0), int(z1) + 1) for x in range(int(x0), int(x1) + 1)}
    lo, hi = min(grid.values()), max(grid.values())
    im = Image.new("RGB", (w, h))
    d = ImageDraw.Draw(im)
    for (x, z), v in grid.items():
        k = (v - lo) / max(1e-6, hi - lo)
        line = any(int(v // step) != int(grid.get(q, v) // step) for q in ((x + 1, z), (x, z + 1)))
        c = (90, 60, 30) if line else (int(95 + 150 * k), int(125 + 110 * k), int(80 + 130 * k))
        d.rectangle([(x - x0) * s, (z - z0) * s, (x - x0 + 1) * s - 1, (z - z0 + 1) * s - 1], fill=c)

    def p(q):
        return (q[0] - x0) * s, (q[1] - z0) * s

    city = citydata.read()
    for b in city["buildings"]:
        q = citydata.box(b["shape"][0])
        if q[0] < x1 and q[2] > x0 and q[1] < z1 and q[3] > z0:
            for ring in b["shape"]:
                d.line([p(a) for a in ring + ring[:1]], fill=(170, 20, 20), width=2)
    for b in city["barriers"]:
        d.line([p(a) for a in b["line"]], fill=(20, 20, 20), width=2)
    for r in city["roads"]:
        d.line([p(a) for a in r["line"]], fill=(250, 250, 250), width=2)
    for gx in range(int(x0) // 20 * 20, int(x1) + 1, 20):
        d.text((p((gx, z0))[0] + 2, 2), str(gx), fill=(0, 0, 120))
    for gz in range(int(z0) // 20 * 20, int(z1) + 1, 20):
        d.text((2, p((x0, gz))[1]), str(gz), fill=(0, 0, 120))
    for gz in range(int(z0) // 20 * 20 + 10, int(z1), 20):
        for gx in range(int(x0) // 20 * 20 + 10, int(x1), 20):
            if (gx, gz) in grid:
                d.text(p((gx, gz)), str(round(grid[gx, gz])), fill=(0, 0, 0))
    im.save(path)
    print(path, im.size, "from %.1f to %.1f m" % (lo, hi))


if __name__ == "__main__":
    if len(sys.argv) > 6 and sys.argv[1] == "mappa":
        picture(sys.argv[2], *[float(v) for v in sys.argv[3:7]], s=int(sys.argv[7]) if len(sys.argv) > 7 else 5)
    elif len(sys.argv) == 3:
        print("%.2f" % Terrain().at(float(sys.argv[1]), float(sys.argv[2])))
    else:
        print(__doc__)
