#!/usr/bin/env python3
"""
Builds the terrain of the whole province, coarser than the one of the city (phase 20 [PV-44]): cells of sixteen blocks, heights to the half metre, for the land the
squares of the province stand on (RiquadriImporter, TerrainModel). The format is the one of tools/build_terrain.py (TPTH version 2).

    python -P -E tools/build_rilievo_provincia.py

Sources (city-data/dem, kept out of the mod):
  tinitaly/w42080, w42085, w42075, w41580, w41585, w40575   INGV, TINITALY 1.1: terrain at 10 m, WGS84 / UTM 32N, doi:10.13127/tinitaly/1.1 (CC BY 4.0)
  emodnet/emodnet_mean_provincia.tif, _pantelleria.tif      EMODnet Bathymetry DTM 2024: depths at about 115 m (CC BY 4.0), asked for by their corners (BOXES)

Writes src/features/world/main/resources/data/trapani_mafia/provincia/rilievo.tpth and rilievo_pantelleria.tpth, and reports/provincia/rilievo.png to look at it.
"""
import glob
import io
import os
import struct
import sys
import zlib

import numpy as np
import tifffile
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_terrain import DEM, ORIGIN_E, ORIGIN_N, ROOT, Raster, utm_forward, utm_inverse  # noqa: E402

OUT = os.path.join(ROOT, "src", "features", "world", "main", "resources", "data", "trapani_mafia", "provincia")
CELL, TILE, SQUARE = 16, 64, 8192
# the part of the world each file covers, in squares of the province (RiquadriImporter): first and last, columns then rows
PARTS = {"rilievo": (-6, -3, 6, 6), "rilievo_pantelleria": (-7, 15, -6, 17)}
# the corners the depths were asked for with: the picture itself does not say them
BOXES = {"rilievo": ("emodnet_mean_provincia.tif", 11.90, 13.20, 37.40, 38.28), "rilievo_pantelleria": ("emodnet_mean_pantelleria.tif", 11.84, 12.16, 36.68, 36.92)}


def depths(name):
    file, lon0, lon1, lat0, lat1 = BOXES[name]
    r = Raster.__new__(Raster)
    r.values = tifffile.imread(os.path.join(DEM, "emodnet", file)).astype(np.float32)
    h, w = r.values.shape
    r.x0, r.y0, r.dx, r.dy = lon0, lat1, (lon1 - lon0) / w, (lat1 - lat0) / h
    return r


def build(name, relief):
    c0, r0, c1, r1 = PARTS[name]
    min_x, min_z = c0 * SQUARE, r0 * SQUARE
    cols, rows = (c1 - c0 + 1) * SQUARE // CELL, (r1 - r0 + 1) * SQUARE // CELL
    sea = depths(name)
    packed, whole = [], np.zeros((rows // 4, cols // 4), dtype=np.float32)
    for ty in range(0, rows, TILE):
        band = np.full((TILE, cols), np.nan, dtype=np.float32)
        xs = min_x + CELL * np.arange(cols) + CELL / 2.0
        zs = min_z + CELL * np.arange(ty, ty + TILE) + CELL / 2.0
        total, seen = np.zeros(band.shape, dtype=np.float32), np.zeros(band.shape, dtype=np.float32)
        # four points a cell: a bank or a cutting narrower than the cell leaves its mark, and no noise
        for ox, oz in ((-4, -4), (4, -4), (-4, 4), (4, 4)):
            e, n = np.meshgrid(ORIGIN_E + xs + ox, ORIGIN_N - zs - oz)
            lat, lon = utm_inverse(e, n, 33)
            e32, n32 = utm_forward(lat, lon, 32)
            v = np.full(band.shape, np.nan, dtype=np.float32)
            for r in relief:
                part = r.sample(e32, n32)
                v = np.where(np.isnan(v), part, v)
            good = ~np.isnan(v) & (v > 0.05)
            total += np.where(good, v, 0)
            seen += good
        land = np.where(seen > 0, total / np.maximum(seen, 1), np.nan)
        e, n = np.meshgrid(ORIGIN_E + xs, ORIGIN_N - zs)
        lat, lon = utm_inverse(e, n, 33)
        deep = sea.sample(lon, lat)
        deep = np.where(np.isnan(deep), -30.0, np.minimum(deep, -1.0))
        # half metres on the land; whole metres under water, two beyond twenty: nobody measures them
        quarters = np.where(~np.isnan(land), np.maximum(2, np.round(land * 2) * 2), np.where(deep > -20, np.round(deep) * 4, np.round(deep / 2) * 8)).astype(np.int32)
        whole[ty // 4:(ty + TILE) // 4] = (quarters.reshape(TILE // 4, 4, cols // 4, 4).mean(axis=(1, 3))) / 4
        for tx in range(0, cols, TILE):
            tile = quarters[:, tx:tx + TILE]
            prediction = np.zeros_like(tile)
            prediction[1:, 1:] = tile[1:, :-1] + tile[:-1, 1:] - tile[:-1, :-1]
            prediction[0, 1:] = tile[0, :-1]
            prediction[1:, 0] = tile[:-1, 0]
            packed.append(zlib.compress(np.clip(tile - prediction, -32768, 32767).astype(">i2").tobytes(), 9))
    out = io.BytesIO()
    out.write(b"TPTH" + struct.pack(">iiiiiii", 2, CELL, min_x, min_z, cols, rows, TILE))
    for p in packed:
        out.write(struct.pack(">i", len(p)) + p)
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, name + ".tpth"), "wb") as f:
        f.write(out.getvalue())
    print(name, cols, "x", rows, "cells,", len(out.getvalue()) // 1024, "kB; highest", float(whole.max()), "m")
    return whole


def picture(h, path):
    gy, gx = np.gradient(np.maximum(h, 0), 64)
    shade = np.clip(0.62 + (-gx * 0.7 + gy * 0.7) * 1.6, 0.15, 1.1)
    t = np.clip(h / 900.0, 0, 1) ** 0.6
    rgb = np.stack([(0.66 + 0.26 * t) * shade, (0.70 + 0.10 * t) * shade, (0.46 + 0.28 * t) * shade], axis=-1)
    water = h <= 0
    d = np.clip(-h / 120.0, 0, 1)
    rgb[water] = np.stack([0.42 - 0.3 * d, 0.66 - 0.34 * d, 0.82 - 0.3 * d], axis=-1)[water]
    Image.fromarray((np.clip(rgb, 0, 1) * 255).astype(np.uint8)).save(path)
    print(path, rgb.shape)


def main():
    relief = [Raster(p) for p in sorted(glob.glob(os.path.join(DEM, "tinitaly", "**", "*.tif"), recursive=True))]
    print(len(relief), "sheets of TINITALY")
    whole = build("rilievo", relief)
    build("rilievo_pantelleria", relief)
    os.makedirs(os.path.join(ROOT, "reports", "provincia"), exist_ok=True)
    picture(whole, os.path.join(ROOT, "reports", "provincia", "rilievo.png"))


if __name__ == "__main__":
    main()
