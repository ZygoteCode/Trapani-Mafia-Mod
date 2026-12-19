#!/usr/bin/env python3
"""
Builds the far horizon of the city (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-17): the land and the sea out to 45 km, coarse,
for what the client draws beyond the chunks of the game (FarBackdrop): Monte Erice from the Corso, Monte Cofano, Levanzo,
Favignana and Marettimo from the point of Ligny, the whole plain with its salt pans from the walls of Erice.

    python -P -E tools/build_horizon.py

Sources (kept out of the mod, in city-data/dem):
  copernicus/*.tif     Copernicus DEM GLO-30: the surface at about 30 m, WGS84 (EPSG:4326)
  trapani_city.tpcd    the areas and the buildings of OSM inside the region of the city, for what covers the ground

Writes src/features/world/main/resources/data/trapani_mafia/city/trapani_orizzonte.tphz:
      magic "TPHZ", version 1, cell size in blocks, min x, min z, columns, rows (big-endian int32), then the length of the
      deflated heights and the heights (int16 big-endian, metres over the sea, 0 the sea, stored minus the planar prediction
      left + up - up-left), the length of the deflated covers and the covers (a byte a cell, COVERS).
and reports/orizzonte-trapani.png, to look at it.
"""
import glob
import math
import os
import struct
import sys
import zlib

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_terrain
import citydata

CELL = 100
X0, Z0, X1, Z1 = -46000, -26000, 27000, 30000
# what covers a cell, in the order of HorizonModel.Cover
COVERS = ["SEA", "FIELDS", "BUILT", "WOOD", "MAQUIS", "ROCK", "SAND", "SALT_COLD", "SALT_PINK", "SALT_WHITE", "VINES"]
COLOURS = [(28, 92, 156), (168, 160, 104), (196, 180, 150), (86, 104, 62), (126, 126, 84), (164, 156, 138), (222, 206, 160), (77, 143, 181), (216, 135, 156), (236, 236, 228),
           (140, 146, 84)]


# summits that the radar of the Copernicus DEM rounds off, between their cliffs: where, how high they are, how far the rock goes
PEAKS = [(14100, -9370, 659, 1300)]


def cover_of(areas):
    """What an area of OSM says of the ground under it, later ones over earlier ones."""
    kinds = {"FARMLAND": "FIELDS", "MEADOW": "FIELDS", "VINEYARD": "VINES", "ORCHARD": "VINES", "SCRUB": "MAQUIS", "FOREST": "WOOD", "BARE_ROCK": "ROCK", "BEACH": "SAND",
             "RESIDENTIAL": "BUILT", "COMMERCIAL": "BUILT", "RETAIL": "BUILT", "INDUSTRIAL": "BUILT", "RAILWAY": "BUILT"}
    out = []
    for a in areas:
        if a["kind"] in kinds:
            out.append((COVERS.index(kinds[a["kind"]]), a["shape"]))
    for a in areas:
        if a["kind"] == "SALT_POND":
            ring = a["shape"][0]
            size = abs(sum(ring[i - 1][0] * ring[i][1] - ring[i][0] * ring[i - 1][1] for i in range(len(ring)))) / 2
            pick = (a["osm"] * 2654435761 >> 7) % 10
            # the rule of SaltPans, by size; the great outlines with a name first
            kind = "SALT_COLD" if a["name"] or size >= 30000 or size >= 8000 and pick < 4 else "SALT_PINK" if size >= 8000 or size >= 3000 and pick < 5 else "SALT_WHITE"
            out.append((COVERS.index(kind), a["shape"], -size))
    plain, salt = [o for o in out if len(o) == 2], sorted((o for o in out if len(o) == 3), key=lambda o: o[2])
    return plain + [o[:2] for o in salt]


def main():
    cols, rows = (X1 - X0) // CELL, (Z1 - Z0) // CELL
    # nine samples a cell: the mean, drawn towards the highest, so that a ridge is not planed away
    total, high, count = np.zeros((rows, cols)), np.full((rows, cols), -1e9), np.zeros((rows, cols))
    rasters = [build_terrain.Raster(p) for p in sorted(glob.glob(os.path.join(build_terrain.DEM, "copernicus", "*.tif")))]
    for oz in (1, 3, 5):
        for ox in (1, 3, 5):
            e, n = np.meshgrid(build_terrain.ORIGIN_E + X0 + CELL * (np.arange(cols) + ox / 6.0), build_terrain.ORIGIN_N - Z0 - CELL * (np.arange(rows) + oz / 6.0))
            lat, lon = build_terrain.utm_inverse(e, n, 33)
            v = np.full(e.shape, np.nan)
            for r in rasters:
                s = r.sample(lon, lat)
                v = np.where(np.isnan(v), s, v)
            ok = ~np.isnan(v)
            total[ok] += v[ok]
            count += ok
            high = np.where(ok, np.maximum(high, v), high)
    mean = np.where(count > 0, total / np.maximum(count, 1), 0)
    height = np.where(count > 0, 0.3 * mean + 0.7 * high, 0)
    for x, z, top, reach in PEAKS:
        dx, dz = np.meshgrid(X0 + CELL * (np.arange(cols) + 0.5) - x, Z0 + CELL * (np.arange(rows) + 0.5) - z)
        near = np.clip(1 - np.hypot(dx, dz) / reach, 0, 1)
        height *= 1 + (top / height[near > 0.5].max() - 1) * np.minimum(1, 2 * near)
    sea = (mean < 0.35) | (count == 0)
    height = np.where(sea, 0, np.maximum(1, np.rint(height))).astype(np.int16)
    print("cells", cols, "x", rows, "land %.0f km2" % (np.count_nonzero(~sea) * CELL * CELL / 1e6), "highest", height.max())

    # what covers the ground: by the slope and the height, and by OSM where the city data are
    gz, gx = np.gradient(height.astype(float), CELL)
    slope = np.degrees(np.arctan(np.hypot(gx, gz)))
    cover = np.where(sea, 0, np.where(slope > 20, COVERS.index("ROCK"), np.where((slope > 9) | (height > 320), COVERS.index("MAQUIS"), COVERS.index("FIELDS")))).astype(np.uint8)
    city = citydata.read()
    im = Image.new("L", (cols * 2, rows * 2), 255)
    d = ImageDraw.Draw(im)

    def p(q):
        return (q[0] - X0) / CELL * 2, (q[1] - Z0) / CELL * 2

    for kind, shape in cover_of(city["areas"]):
        if len(shape[0]) > 2:
            d.polygon([p(q) for q in shape[0]], fill=kind)
    osm = np.asarray(im)[::2, ::2]
    steep = cover == COVERS.index("ROCK")
    cover = np.where((osm != 255) & ~sea & ~(steep & (osm == COVERS.index("FIELDS"))), osm, cover)
    # the basins are at the level of the sea: the heights do not tell them from it, the map does
    salt = (osm >= COVERS.index("SALT_COLD")) & (osm <= COVERS.index("SALT_WHITE"))
    cover = np.where(salt, osm, cover)
    # a cell with a tenth of it under roofs is built up, whatever the land use says
    roofs = np.zeros((rows, cols))
    for b in city["buildings"]:
        ring = b["shape"][0]
        size = abs(sum(ring[i - 1][0] * ring[i][1] - ring[i][0] * ring[i - 1][1] for i in range(len(ring)))) / 2
        x0, z0, x1, z1 = citydata.box(ring)
        c, r = int(((x0 + x1) / 2 - X0) // CELL), int(((z0 + z1) / 2 - Z0) // CELL)
        if 0 <= c < cols and 0 <= r < rows:
            roofs[r, c] += size
    cover = np.where((roofs > 0.08 * CELL * CELL) & ~sea & ~salt, COVERS.index("BUILT"), cover).astype(np.uint8)

    h = height.astype(np.int32)
    res = h.copy()
    res[1:, 1:] = h[1:, 1:] - h[1:, :-1] - h[:-1, 1:] + h[:-1, :-1]
    res[0, 1:] = h[0, 1:] - h[0, :-1]
    res[1:, 0] = h[1:, 0] - h[:-1, 0]
    heights = zlib.compress(res.astype(">i2").tobytes(), 9)
    covers = zlib.compress(cover.tobytes(), 9)
    out = os.path.join(build_terrain.CITY, "trapani_orizzonte.tphz")
    with open(out, "wb") as f:
        f.write(b"TPHZ" + struct.pack(">iiiiii", 1, CELL, X0, Z0, cols, rows))
        f.write(struct.pack(">i", len(heights)) + heights + struct.pack(">i", len(covers)) + covers)
    print(out, os.path.getsize(out), "bytes;", ", ".join("%s %d" % (COVERS[k], np.count_nonzero(cover == k)) for k in range(len(COVERS))))

    light = np.clip(0.75 + (-gx * 0.6 - gz * -0.6) * 1.4, 0.35, 1.3)
    rgb = np.array(COLOURS)[cover] * np.where(sea | salt, 1, light)[..., None]
    Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).save(os.path.join(build_terrain.ROOT, "reports", "orizzonte-trapani.png"))


if __name__ == "__main__":
    main()
