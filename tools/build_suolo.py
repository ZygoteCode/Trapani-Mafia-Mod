#!/usr/bin/env python3
"""
What grows in the province where the map of the Region does not say (phase 20 [PV-2]): ploughed fields, pastures, maquis, woods, bare rock, as the satellites saw them in
2021, on cells of sixteen blocks. Suolo reads it; the vineyards, the olive groves and the orchards come from the technical map (tools/prepara_campagna.py).

    python -P -E tools/build_suolo.py

Source: ESA WorldCover 10 m 2021 v200, tiles N36E009 and N36E012 in city-data/worldcover, https://esa-worldcover.org (CC BY 4.0): "© ESA WorldCover project / Contains modified
Copernicus Sentinel data (2021) processed by ESA WorldCover consortium".

Writes src/features/world/main/resources/data/trapani_mafia/provincia/suolo.tpls and suolo_pantelleria.tpls, and reports/provincia/suolo.png to look at it.
Format, big endian: "TPLS", version 1, cell, min x, min z, columns, rows, side of a tile; then for every tile, row by row, the length of its deflated bytes and the bytes: a byte a
cell, the class (CLASSES).
"""
import os
import struct
import sys
import zlib

import numpy as np
import tifffile
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_rilievo_provincia import CELL, OUT, PARTS, SQUARE, TILE  # noqa: E402
from build_terrain import ORIGIN_E, ORIGIN_N, ROOT, utm_inverse  # noqa: E402

# the classes of the file, in the order of Suolo.Classe, and the ones of WorldCover they come from
CLASSES = ("nulla", "bosco", "macchia", "pascolo", "seminativo", "abitato", "nudo", "acqua", "palude")
FROM = {10: 1, 20: 2, 30: 3, 40: 4, 50: 5, 60: 6, 70: 6, 80: 7, 90: 8, 95: 8, 100: 3}
COLOURS = [(40, 70, 100), (74, 110, 62), (142, 146, 88), (190, 188, 120), (214, 196, 128), (196, 120, 90), (200, 192, 176), (70, 120, 170), (120, 170, 150)]
SOURCE = os.path.join(ROOT, "city-data", "worldcover", "ESA_WorldCover_10m_2021_v200_%s_Map.tif")
STEP = 1 / 12000.0


class Cover:
    def __init__(self):
        self.tiles = {}

    def at(self, lat, lon):
        out = np.zeros(lat.shape, dtype=np.uint8)
        for name, west in (("N36E009", 9.0), ("N36E012", 12.0)):
            here = (lon >= west) & (lon < west + 3) & (lat > 36) & (lat <= 39)
            if not here.any():
                continue
            if name not in self.tiles:
                self.tiles[name] = tifffile.imread(SOURCE % name)
            c = np.clip(((lon[here] - west) / STEP).astype(np.int64), 0, 35999)
            r = np.clip(((39 - lat[here]) / STEP).astype(np.int64), 0, 35999)
            out[here] = self.tiles[name][r, c]
        return out


def main():
    cover = Cover()
    table = np.zeros(256, dtype=np.uint8)
    for k, v in FROM.items():
        table[k] = v
    for name, (c0, r0, c1, r1) in PARTS.items():
        min_x, min_z, cols, rows = c0 * SQUARE, r0 * SQUARE, (c1 - c0 + 1) * SQUARE // CELL, (r1 - r0 + 1) * SQUARE // CELL
        whole = np.zeros((rows, cols), dtype=np.uint8)
        xs = min_x + CELL * np.arange(cols) + CELL / 2.0
        for y in range(0, rows, 256):
            zs = min_z + CELL * np.arange(y, min(y + 256, rows)) + CELL / 2.0
            votes = np.zeros((len(zs), cols, len(CLASSES)), dtype=np.uint8)
            for ox, oz in ((-5, -5), (0, -5), (5, -5), (-5, 0), (0, 0), (5, 0), (-5, 5), (0, 5), (5, 5)):
                e, n = np.meshgrid(ORIGIN_E + xs + ox, ORIGIN_N - zs - oz)
                lat, lon = utm_inverse(e, n, 33)
                k = table[cover.at(lat, lon)]
                np.put_along_axis(votes, k[..., None].astype(np.int64), np.take_along_axis(votes, k[..., None].astype(np.int64), 2) + 1, 2)
            whole[y:y + len(zs)] = votes.argmax(axis=2)
        out = os.path.join(OUT, name.replace("rilievo", "suolo") + ".tpls")
        with open(out, "wb") as f:
            f.write(b"TPLS" + struct.pack(">7i", 1, CELL, min_x, min_z, cols, rows, TILE))
            for y in range(0, rows, TILE):
                for x in range(0, cols, TILE):
                    raw = zlib.compress(whole[y:y + TILE, x:x + TILE].tobytes(), 9)
                    f.write(struct.pack(">i", len(raw)) + raw)
        print(out, os.path.getsize(out) // 1024, "kB", {CLASSES[k]: "%.1f%%" % (100 * np.count_nonzero(whole == k) / whole.size) for k in range(len(CLASSES))})
        if name == "rilievo":
            os.makedirs(os.path.join(ROOT, "reports", "provincia"), exist_ok=True)
            Image.fromarray(np.array(COLOURS, dtype=np.uint8)[whole[::4, ::4]]).save(os.path.join(ROOT, "reports", "provincia", "suolo.png"))


if __name__ == "__main__":
    main()
