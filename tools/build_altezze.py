#!/usr/bin/env python3
"""
How high everything stands over the ground in the region of the city, on the block grid (docs/studi/TRAPANI_FEDELTA_VISIVA.md,
TF-15): what the importer measures the houses with (MeasuredHeights).

    python -P -E tools/build_altezze.py              writes the grid and compares it with the technical map of the Region
    python -P -E tools/build_altezze.py mappa out.png x0 z0 x1 z1 [px]    a picture of a part of it, px pixels to a block

Sources (kept out of the mod, in city-data):
  lidar-mase/dsm_first_2x2/*.tiff   Ministero dell'Ambiente e della Sicurezza Energetica, Piano Straordinario di Telerilevamento:
  lidar-mase/dtm_2x2/*.tiff         LiDAR surface (first echo) and terrain at 2 m, WGS84, CC BY 4.0, one file for 0.02 degrees;
                                    asked for, tile by tile, at https://sim.mase.gov.it/pst/
                                    it flew over the coast and the whole town of Trapani, not inland
  sitr-2000/volumi.json             Regione Siciliana, SITR, Carta Tecnica Numerica 1:2000 (CART_2000), the volumetric units with the
                                    height of the ground and of the eaves, CC BY 4.0: Casa Santa, Erice, Paceco, Valderice, Nubia;
                                    it has no sheet of the town of Trapani
The laser wins where both are.

Writes city-data/altezze/altezze.tpah: magic "TPAH", version 2, min x, min z, columns, rows, side of a tile in blocks (big-endian
int32), then two grids, the laser's and the map's: row by row of tiles the length of the deflated tile (0 where there is no data
at all) and the tile. A byte a block: 0 no data, otherwise one more than the quarters of a metre over the ground (64 m at most).
The map has nothing outside its units: it does not say that there is nothing there.
"""
import glob
import json
import math
import os
import struct
import sys
import zlib

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_terrain

ROOT = build_terrain.ROOT
LIDAR = os.path.join(ROOT, "city-data", "lidar-mase")
OUT = os.path.join(ROOT, "city-data", "altezze", "altezze.tpah")
DEGREES, PIXEL = 0.02, 2e-5
TILE = 256


class Survey:
    """The files of one product of the survey, each a square of 0.02 degrees named after its south-western corner."""

    def __init__(self, product):
        import tifffile
        self.tiles = {}
        for path in sorted(glob.glob(os.path.join(LIDAR, product, "*.tif*"))):
            if os.path.getsize(path) == 0:
                continue  # a tile of the index the laser never flew over
            page = tifffile.TiffFile(path).pages[0]
            lon, lat = page.tags["ModelTiepointTag"].value[3:5]  # the middle of the north-western pixel
            key = (round((lat - PIXEL / 2) / DEGREES + 0.49), round((lon - PIXEL / 2) / DEGREES))
            data = page.asarray().astype(np.float32)
            data[data < -100] = np.nan
            self.tiles[key] = data

    def at(self, lat, lon):
        """The nearest pixel to each point, NaN where there is none."""
        out = np.full(lat.shape, np.nan, np.float32)
        north, west = np.ceil(lat / DEGREES).astype(int), np.floor(lon / DEGREES).astype(int)
        for key in set(zip(north.ravel().tolist(), west.ravel().tolist())):
            data = self.tiles.get(key)
            if data is None:
                continue
            here = (north == key[0]) & (west == key[1])
            row = np.clip(((key[0] * DEGREES - lat[here]) / PIXEL).astype(int), 0, data.shape[0] - 1)
            col = np.clip(((lon[here] - key[1] * DEGREES) / PIXEL).astype(int), 0, data.shape[1] - 1)
            out[here] = data[row, col]
        return out


def grid():
    surface, ground = Survey("dsm_first_2x2"), Survey("dtm_2x2")
    print(len(surface.tiles), "tiles of the surface,", len(ground.tiles), "of the terrain")
    x0, z0, x1, z1 = build_terrain.region()
    cols, rows = x1 - x0, z1 - z0
    out = np.zeros((rows, cols), np.uint8)
    for tz in range(0, rows, TILE):
        for tx in range(0, cols, TILE):
            h, w = min(TILE, rows - tz), min(TILE, cols - tx)
            # latitude and longitude are as good as straight over a tile: from its corners
            ex, ez = np.array([x0 + tx + 0.5, x0 + tx + w - 0.5]), np.array([z0 + tz + 0.5, z0 + tz + h - 0.5])
            e, n = np.meshgrid(build_terrain.ORIGIN_E + ex, build_terrain.ORIGIN_N - ez)
            la, lo = build_terrain.utm_inverse(e, n, 33)
            u, v = np.linspace(0, 1, w)[None, :], np.linspace(0, 1, h)[:, None]
            lat = (la[0, 0] * (1 - u) + la[0, 1] * u) * (1 - v) + (la[1, 0] * (1 - u) + la[1, 1] * u) * v
            lon = (lo[0, 0] * (1 - u) + lo[0, 1] * u) * (1 - v) + (lo[1, 0] * (1 - u) + lo[1, 1] * u) * v
            over = surface.at(lat, lon) - ground.at(lat, lon)
            good = np.isfinite(over)
            part = out[tz:tz + h, tx:tx + w]
            part[good] = np.clip(np.rint(over[good] * 4), 0, 254).astype(np.uint8) + 1
    return x0, z0, out


def units():
    """The volumetric units of the technical map: (code, metres from the ground to the eaves, rings in blocks of the game)."""
    path = os.path.join(ROOT, "city-data", "sitr-2000", "volumi.json")
    for f in json.load(open(path)) if os.path.exists(path) else []:
        a = f["attributes"]
        yield a["codice"], a["quotagrond"] - a["quotaterra"], [[(x - build_terrain.ORIGIN_E, build_terrain.ORIGIN_N - y) for x, y in r]
                                                                for r in f["geometry"]["rings"]]


def window(rings):
    """The corner and the size of the blocks round a polygon."""
    xs, zs = [p[0] for p in rings[0]], [p[1] for p in rings[0]]
    bx, bz = math.floor(min(xs)), math.floor(min(zs))
    return bx, bz, math.floor(max(xs)) - bx + 2, math.floor(max(zs)) - bz + 2


# what stands free of the ground (canopies, porches) and what is no building
NO_VOLUME = ("B007", "B024", "B010")


def draw_units(x0, z0, shape):
    """The units of the technical map at the height of their eaves, the lower ones first."""
    data, drawn = np.zeros(shape, np.uint8), 0
    for code, height, rings in sorted((u for u in units() if u[0] not in NO_VOLUME and 1.5 < u[1] < 60), key=lambda u: u[1]):
        bx, bz, w, h = window(rings)
        if bx < x0 or bz < z0 or bx + w > x0 + shape[1] or bz + h > z0 + shape[0]:
            continue
        data[bz - z0:bz - z0 + h, bx - x0:bx - x0 + w][mask(rings, bx, bz, w, h)] = min(254, round(height * 4)) + 1
        drawn += 1
    print(drawn, "units of the technical map")
    return data


def write(x0, z0, *layers):
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    rows, cols = layers[0].shape
    with open(OUT, "wb") as f:
        f.write(b"TPAH" + struct.pack(">6i", 2, x0, z0, cols, rows, TILE))
        for data in layers:
            for tz in range(0, rows, TILE):
                for tx in range(0, cols, TILE):
                    tile = data[tz:tz + TILE, tx:tx + TILE]
                    packed = zlib.compress(tile.tobytes(), 9) if tile.any() else b""
                    f.write(struct.pack(">i", len(packed)) + packed)


def read():
    """(min x, min z, metres over the ground by row and column, NaN where there is no data): the laser, and the map where it was not."""
    with open(OUT, "rb") as f:
        raw = f.read()
    _, x0, z0, cols, rows, side = struct.unpack_from(">6i", raw, 4)
    p, layers = 28, []
    for _ in range(2):
        out = np.zeros((rows, cols), np.uint8)
        for tz in range(0, rows, side):
            for tx in range(0, cols, side):
                n = struct.unpack_from(">i", raw, p)[0]
                p += 4
                if n:
                    h, w = min(side, rows - tz), min(side, cols - tx)
                    out[tz:tz + h, tx:tx + w] = np.frombuffer(zlib.decompress(raw[p:p + n]), np.uint8).reshape(h, w)
                    p += n
        layers.append(out)
    out = np.where(layers[0] == 0, layers[1], layers[0])
    metres = (out.astype(np.float32) - 1) / 4
    metres[out == 0] = np.nan
    return x0, z0, metres


def mask(rings, x0, z0, w, h):
    """The blocks whose middle is inside a polygon, in a window of the grid."""
    from PIL import Image, ImageDraw
    image = Image.new("1", (w, h))
    draw = ImageDraw.Draw(image)
    for k, ring in enumerate(rings):
        draw.polygon([(x - x0 - 0.5, z - z0 - 0.5) for x, z in ring], fill=1 if k == 0 else 0)
    return np.array(image)


def check(x0, z0, metres):
    """The laser against the eaves of the technical map, unit by unit: two surveys that know nothing of each other."""
    pairs = []
    for code, height, rings in units():
        bx, bz, w, h = window(rings)
        if code != "B001" or not 2 < height < 50 or bx < x0 or bz < z0 or bx + w > x0 + metres.shape[1] or bz + h > z0 + metres.shape[0]:
            continue
        v = metres[bz - z0:bz - z0 + h, bx - x0:bx - x0 + w][mask(rings, bx, bz, w, h)]
        v = v[np.isfinite(v) & (v > 1.5)]
        if len(v) > 50:
            pairs.append((height, float(np.median(v))))
    if not pairs:
        return
    p = np.array(pairs)
    d = p[:, 1] - p[:, 0]
    print("against the technical map: %d units, correlation %.3f, the laser higher by %.2f m (median), within a metre %d%%, within two %d%%"
          % (len(p), np.corrcoef(p.T)[0, 1], np.median(d), 100 * np.mean(np.abs(d - np.median(d)) < 1), 100 * np.mean(np.abs(d - np.median(d)) < 2)))


def picture(path, bx0, bz0, bx1, bz1, px=2):
    from PIL import Image
    x0, z0, metres = read()
    part = metres[bz0 - z0:bz1 - z0, bx0 - x0:bx1 - x0]
    stops = [(0, (236, 232, 222)), (2, (206, 214, 190)), (4, (250, 224, 160)), (8, (240, 170, 90)), (12, (212, 92, 70)), (18, (150, 40, 90)), (26, (70, 20, 110)), (40, (20, 10, 60))]
    out = np.zeros(part.shape + (3,), np.uint8)
    for c in range(3):
        out[..., c] = np.interp(np.nan_to_num(part, nan=0), [s[0] for s in stops], [s[1][c] for s in stops])
    out[np.isnan(part)] = (120, 160, 190)
    Image.fromarray(out).resize((part.shape[1] * px, part.shape[0] * px), Image.NEAREST).save(path)
    print(path, part.shape, "from 2 m up:", np.nanpercentile(part[part > 2], (10, 50, 90)))


def main(argv):
    if argv and argv[0] == "mappa":
        picture(argv[1], *(int(v) for v in argv[2:6]), *(int(v) for v in argv[6:7]))
        return
    x0, z0, data = grid()
    check(x0, z0, np.where(data == 0, np.nan, (data.astype(np.float32) - 1) / 4))
    write(x0, z0, data, draw_units(x0, z0, data.shape))
    print(OUT, os.path.getsize(OUT) // 1024, "KB, the laser has been over", round(float((data > 0).mean()) * 100, 1), "% of", data.shape)


if __name__ == "__main__":
    main(sys.argv[1:])
