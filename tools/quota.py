#!/usr/bin/env python3
"""
How high the ground is anywhere in the province, for whoever chooses a point of view: the terrain of the city (cells of four blocks) and beyond it the one of the
province (cells of sixteen), as TerrainModel reads them, without the seam between the two.

    python -P -E tools/quota.py -7600 24060            the height in metres and the ground block
"""
import math
import os
import struct
import sys
import zlib

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "src", "features", "world", "main", "resources", "data", "trapani_mafia")
FILES = ("city/trapani_terrain.tpth", "provincia/rilievo.tpth", "provincia/rilievo_pantelleria.tpth")


class Terreno:
    def __init__(self, path):
        with open(path, "rb") as f:
            raw = f.read()
        _, _, self.cell, self.x, self.z, self.cols, self.rows, self.tile = struct.unpack(">8i", raw[:32])
        self.across = (self.cols + self.tile - 1) // self.tile
        at, self.packed, self.known = 32, [], {}
        for _ in range(self.across * ((self.rows + self.tile - 1) // self.tile)):
            n = struct.unpack(">i", raw[at:at + 4])[0]
            self.packed.append(raw[at + 4:at + 4 + n])
            at += 4 + n

    def covers(self, x, z):
        return self.x <= x < self.x + self.cols * self.cell and self.z <= z < self.z + self.rows * self.cell

    def value(self, c, r):
        k = r // self.tile * self.across + c // self.tile
        if k not in self.known:
            v = np.frombuffer(zlib.decompress(self.packed[k]), dtype=">i2").reshape(self.tile, self.tile).astype(np.int64)
            self.known[k] = np.cumsum(np.cumsum(v, axis=0), axis=1)
        return self.known[k][r % self.tile, c % self.tile] / 4.0

    def at(self, x, z):
        fx, fz = (x - self.x) / self.cell - 0.5, (z - self.z) / self.cell - 0.5
        c, r = min(max(math.floor(fx), 0), self.cols - 2), min(max(math.floor(fz), 0), self.rows - 2)
        tx, tz = min(max(fx - c, 0), 1), min(max(fz - r, 0), 1)
        return (self.value(c, r) * (1 - tx) + self.value(c + 1, r) * tx) * (1 - tz) + (self.value(c, r + 1) * (1 - tx) + self.value(c + 1, r + 1) * tx) * tz


_all = []


def soft(h):
    over = h - 650
    return h if over <= 0 else 650 + 0.25 * over + 37.5 * (1 - math.exp(-over / 50))


def metri(x, z):
    if not _all:
        _all.extend(Terreno(os.path.join(DATA, f)) for f in FILES if os.path.exists(os.path.join(DATA, f)))
    for k, t in enumerate(_all):
        if t.covers(x, z):
            return t.at(x, z) if k == 0 else soft(t.at(x, z))
    return float("nan")


def terra(x, z):
    """The ground block."""
    h = metri(x, z)
    return 64 if h != h else 62 + max(1, round(h))


if __name__ == "__main__":
    for i in range(1, len(sys.argv) - 1, 2):
        px, pz = float(sys.argv[i]), float(sys.argv[i + 1])
        print("%.0f %.0f: %.1f m, blocco %d" % (px, pz, metri(px, pz), terra(px, pz)))
