#!/usr/bin/env python3
"""
Builds the terrain of the city region from the elevation data downloaded into city-data/dem
(docs/studi/TRAPANI_FEDELTA_VISIVA.md, section 7; roadmap phase 14, TF-16 and TF-18).

    python -P -E tools/build_terrain.py

Sources (each in its own folder of city-data/dem, kept out of the mod):
  sitr/mdt2013_*.tif        Regione Siciliana, SITR, MDT 2013: LiDAR terrain at 2 m, ETRS89 / UTM 33N (EPSG:25833)
  tinitaly/w42080_s10/*.tif INGV, TINITALY 1.1: terrain at 10 m, WGS84 / UTM 32N (EPSG:32632), doi:10.13127/tinitaly/1.1
  emodnet/*.tif             EMODnet Bathymetry DTM 2024: depths at about 115 m, WGS84 (EPSG:4326)
and, for the terraces behind the sea walls of Tramontana only (RAMPARTS), city-data/lidar-mase/dtm_2x2: MASE, LiDAR terrain at
2 m (CC BY 4.0), because the model of the Region has smoothed them into a slope.

The region is the one of the bundled city data (its header), in the block grid of TrapaniGrid: block (x, z) is
UTM 33N easting 281700 + x, northing 4210700 - z, one block a metre. ETRS89 and WGS84 differ by well under a metre here.

Writes:
  src/features/world/main/resources/data/trapani_mafia/city/trapani_terrain.tpth
      magic "TPTH", version 2, cell size (4 blocks), the region's min x / min z, columns, rows, tile size (64 cells),
      then for every tile, row by row: the compressed length and the tile deflated. A tile holds int16 big-endian
      residuals: the value of a cell is the land height in quarters of a metre (the SITR terrain, TINITALY where it
      has no data), or the sea depth below zero where both say sea (EMODnet); each is stored minus the planar
      prediction left + up - up-left (left only on the first row, up only in the first column, 0 at the corner),
      which halves the file. The game interpolates between cells (TerrainModel).
  reports/rilievo-trapani-erice.png   a shaded relief of the region with the sea in blue, to look at the data
"""
import math
import os
import struct
import sys
import zlib
import gzip
import io
import glob

import numpy as np
import tifffile
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DEM = os.path.join(ROOT, "city-data", "dem")
CITY = os.path.join(ROOT, "src", "features", "world", "main", "resources", "data", "trapani_mafia", "city")
ORIGIN_E, ORIGIN_N = 281700.0, 4210700.0
CELL = 4
TILE = 64
NODATA = -9999.0

# ------------------------------------------------------------------ WGS84 transverse Mercator (UTM)
A = 6378137.0
F = 1 / 298.257223563
E2 = F * (2 - F)
EP2 = E2 / (1 - E2)
K0 = 0.9996


def utm_inverse(e, n, zone):
    """Easting/northing (northern hemisphere) to latitude/longitude in degrees, arrays allowed."""
    x = e - 500000.0
    m = n / K0
    mu = m / (A * (1 - E2 / 4 - 3 * E2 ** 2 / 64 - 5 * E2 ** 3 / 256))
    e1 = (1 - math.sqrt(1 - E2)) / (1 + math.sqrt(1 - E2))
    phi1 = (mu + (3 * e1 / 2 - 27 * e1 ** 3 / 32) * np.sin(2 * mu) + (21 * e1 ** 2 / 16 - 55 * e1 ** 4 / 32) * np.sin(4 * mu)
            + (151 * e1 ** 3 / 96) * np.sin(6 * mu) + (1097 * e1 ** 4 / 512) * np.sin(8 * mu))
    n1 = A / np.sqrt(1 - E2 * np.sin(phi1) ** 2)
    t1 = np.tan(phi1) ** 2
    c1 = EP2 * np.cos(phi1) ** 2
    r1 = A * (1 - E2) / (1 - E2 * np.sin(phi1) ** 2) ** 1.5
    d = x / (n1 * K0)
    lat = phi1 - (n1 * np.tan(phi1) / r1) * (d ** 2 / 2 - (5 + 3 * t1 + 10 * c1 - 4 * c1 ** 2 - 9 * EP2) * d ** 4 / 24
                                           + (61 + 90 * t1 + 298 * c1 + 45 * t1 ** 2 - 252 * EP2 - 3 * c1 ** 2) * d ** 6 / 720)
    lon = (d - (1 + 2 * t1 + c1) * d ** 3 / 6 + (5 - 2 * c1 + 28 * t1 - 3 * c1 ** 2 + 8 * EP2 + 24 * t1 ** 2) * d ** 5 / 120) / np.cos(phi1)
    lon0 = math.radians((zone - 1) * 6 - 180 + 3)
    return np.degrees(lat), np.degrees(lon0 + lon)


def utm_forward(lat, lon, zone):
    """Latitude/longitude in degrees to easting/northing, arrays allowed."""
    phi = np.radians(lat)
    lam = np.radians(lon)
    lon0 = math.radians((zone - 1) * 6 - 180 + 3)
    n = A / np.sqrt(1 - E2 * np.sin(phi) ** 2)
    t = np.tan(phi) ** 2
    c = EP2 * np.cos(phi) ** 2
    a = np.cos(phi) * (lam - lon0)
    m = A * ((1 - E2 / 4 - 3 * E2 ** 2 / 64 - 5 * E2 ** 3 / 256) * phi - (3 * E2 / 8 + 3 * E2 ** 2 / 32 + 45 * E2 ** 3 / 1024) * np.sin(2 * phi)
             + (15 * E2 ** 2 / 256 + 45 * E2 ** 3 / 1024) * np.sin(4 * phi) - (35 * E2 ** 3 / 3072) * np.sin(6 * phi))
    e = K0 * n * (a + (1 - t + c) * a ** 3 / 6 + (5 - 18 * t + t ** 2 + 72 * c - 58 * EP2) * a ** 5 / 120) + 500000.0
    nn = K0 * (m + n * np.tan(phi) * (a ** 2 / 2 + (5 - t + 9 * c + 4 * c ** 2) * a ** 4 / 24
                                       + (61 - 58 * t + t ** 2 + 600 * c - 330 * EP2) * a ** 6 / 720))
    return e, nn


# ------------------------------------------------------------------ rasters


class Raster:
    """A north-up GeoTIFF: values, the coordinate of the top-left corner and the pixel size."""

    def __init__(self, path):
        with tifffile.TiffFile(path) as t:
            page = t.pages[0]
            self.values = page.asarray().astype(np.float32)
            tags = {tag.name: tag.value for tag in page.tags.values()}
        if "ModelTransformationTag" in tags:
            m = tags["ModelTransformationTag"]
            self.x0, self.dx, self.y0, self.dy = m[3], m[0], m[7], -m[5]
        else:
            scale, tie = tags["ModelPixelScaleTag"], tags["ModelTiepointTag"]
            self.x0, self.y0, self.dx, self.dy = tie[3], tie[4], scale[0], scale[1]
        nodata = tags.get("GDAL_NODATA")
        if nodata is not None:
            self.values[self.values == float(str(nodata).strip("\x00"))] = np.nan
        self.values[self.values <= -9998] = np.nan

    def sample(self, x, y):
        """Bilinear sample at map coordinates (arrays); NaN outside or next to missing data."""
        fx = (x - self.x0) / self.dx - 0.5
        fy = (self.y0 - y) / self.dy - 0.5
        h, w = self.values.shape
        ix = np.floor(fx).astype(np.int64)
        iy = np.floor(fy).astype(np.int64)
        ok = (ix >= 0) & (iy >= 0) & (ix < w - 1) & (iy < h - 1)
        ixc, iyc = np.clip(ix, 0, w - 2), np.clip(iy, 0, h - 2)
        tx, ty = fx - ixc, fy - iyc
        v = self.values
        out = (v[iyc, ixc] * (1 - tx) * (1 - ty) + v[iyc, ixc + 1] * tx * (1 - ty)
               + v[iyc + 1, ixc] * (1 - tx) * ty + v[iyc + 1, ixc + 1] * tx * ty)
        out[~ok] = np.nan
        return out


def region():
    """The region of the bundled city data, from the header of trapani_city.tpcd."""
    raw = gzip.decompress(open(os.path.join(CITY, "trapani_city.tpcd"), "rb").read())
    b = io.BytesIO(raw)
    b.read(8)
    for _ in range(2):
        n = struct.unpack(">H", b.read(2))[0]
        b.read(n)
    b.read(16 + 4)
    return struct.unpack(">iiii", b.read(16))


# between the Bastione Conca and the Bastione Imperiale the ground behind the wall is a terrace eight to ten metres over the sea
RAMPARTS = (-970, -45, -772, 40)


def ramparts(land, xs, zs):
    """Lifts the cells of the terraces to the laser's ground, the middle one of nine points a cell, where it is higher by a step or more."""
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import build_altezze  # it needs the projection of this file
    if not os.path.isdir(os.path.join(ROOT, "city-data", "lidar-mase", "dtm_2x2")):
        return 0
    ground = build_altezze.Survey("dtm_2x2")
    cx = np.flatnonzero((xs >= RAMPARTS[0]) & (xs <= RAMPARTS[2]))
    cz = np.flatnonzero((zs >= RAMPARTS[1]) & (zs <= RAMPARTS[3]))
    gx, gz = np.meshgrid(xs[cx], zs[cz])
    points = []
    for dz in (-1.3, 0, 1.3):
        for dx in (-1.3, 0, 1.3):
            lat, lon = utm_inverse(ORIGIN_E + (gx + dx).ravel(), ORIGIN_N - (gz + dz).ravel(), 33)
            points.append(ground.at(lat, lon))
    laser = np.nanmedian(np.array(points), axis=0).reshape(gx.shape)
    part = land[np.ix_(cz, cx)]
    lift = laser > np.where(np.isnan(part), 0, part) + 0.8
    land[np.ix_(cz, cx)] = np.where(lift, laser, part)
    return int(lift.sum())


def main():
    min_x, min_z, max_x, max_z = region()
    cols = (max_x - min_x) // CELL + 1
    rows = (max_z - min_z) // CELL + 1
    print("region", min_x, min_z, max_x, max_z, "->", cols, "x", rows, "cells of", CELL, "blocks")
    # the centre of every cell, in UTM 33N
    xs = min_x + CELL * np.arange(cols) + CELL / 2.0
    zs = min_z + CELL * np.arange(rows) + CELL / 2.0
    e, n = np.meshgrid(ORIGIN_E + xs, ORIGIN_N - zs)

    land = np.full(e.shape, np.nan, dtype=np.float32)
    for path in sorted(glob.glob(os.path.join(DEM, "sitr", "mdt2013_*.tif"))):
        r = Raster(path)
        v = r.sample(e, n)
        land = np.where(np.isnan(land), v, land)
    sitr = int(np.count_nonzero(~np.isnan(land)))
    lat, lon = utm_inverse(e, n, 33)
    tin = glob.glob(os.path.join(DEM, "tinitaly", "*", "*.tif"))
    filled = 0
    if tin:
        r = Raster(tin[0])
        e32, n32 = utm_forward(lat, lon, 32)
        v = r.sample(e32, n32)
        missing = np.isnan(land)
        land = np.where(missing, v, land)
        filled = int(np.count_nonzero(missing & ~np.isnan(v)))
    print("ramparts: cells lifted to the laser's ground", ramparts(land, xs, zs))
    sea = np.full(e.shape, np.nan, dtype=np.float32)
    emod = glob.glob(os.path.join(DEM, "emodnet", "*.tif"))
    if emod:
        r = Raster(emod[0])
        sea = r.sample(lon, lat)
    print("cells:", land.size, "SITR", sitr, "TINITALY filled", filled, "still missing", int(np.count_nonzero(np.isnan(land))))

    # the value of a cell: the land height where the terrain has one above the sea, else the depth of the sea
    height = np.where(~np.isnan(land) & (land > 0.05), land, np.nan)
    depth = np.where(np.isnan(sea), -1.0, np.minimum(sea, -0.5))
    value = np.where(np.isnan(height), depth, height)
    quarters = np.clip(np.round(value * 4), -32768, 32767).astype(np.int32)

    out = io.BytesIO()
    out.write(b"TPTH")
    out.write(struct.pack(">iiiiiii", 2, CELL, min_x, min_z, cols, rows, TILE))
    for ty in range(0, rows, TILE):
        for tx in range(0, cols, TILE):
            tile = np.zeros((TILE, TILE), dtype=np.int32)
            part = quarters[ty:ty + TILE, tx:tx + TILE]
            tile[:part.shape[0], :part.shape[1]] = part
            prediction = np.zeros_like(tile)
            prediction[1:, 1:] = tile[1:, :-1] + tile[:-1, 1:] - tile[:-1, :-1]
            prediction[0, 1:] = tile[0, :-1]
            prediction[1:, 0] = tile[:-1, 0]
            residual = np.clip(tile - prediction, -32768, 32767).astype(">i2")
            packed = zlib.compress(residual.tobytes(), 9)
            out.write(struct.pack(">i", len(packed)))
            out.write(packed)
    target = os.path.join(CITY, "trapani_terrain.tpth")
    with open(target, "wb") as f:
        f.write(out.getvalue())
    print("wrote", target, len(out.getvalue()), "bytes")

    # a shaded relief to look at: light from the north-west, the sea in blues by depth
    hm = np.where(np.isnan(height), 0, height)
    gy, gx = np.gradient(hm, CELL)
    shade = np.clip(0.55 + (-gx * 0.7 + gy * 0.7) * 1.2, 0, 1)
    tint = np.clip(hm / 760.0, 0, 1)
    rgb = np.zeros(hm.shape + (3,), dtype=np.float32)
    rgb[..., 0] = (0.55 + 0.35 * tint) * shade
    rgb[..., 1] = (0.62 + 0.15 * tint) * shade
    rgb[..., 2] = (0.45 + 0.30 * tint) * shade
    water = np.isnan(height)
    deep = np.clip(-depth / 60.0, 0, 1)
    rgb[water, 0] = 0.30 - 0.2 * deep[water]
    rgb[water, 1] = 0.55 - 0.3 * deep[water]
    rgb[water, 2] = 0.80 - 0.3 * deep[water]
    img = Image.fromarray((rgb * 255).astype(np.uint8))
    img = img.resize((img.width // 2, img.height // 2), Image.LANCZOS)
    preview = os.path.join(ROOT, "reports", "rilievo-trapani-erice.png")
    img.save(preview)
    print("preview", preview, img.size)
    print("heights: centre", float(quarters[(0 - min_z) // CELL, (0 - min_x) // CELL]) / 4, "m; max", float(np.nanmax(height)), "m")


if __name__ == "__main__":
    main()
