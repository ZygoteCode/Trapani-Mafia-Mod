#!/usr/bin/env python3
"""
Reads the city data of the mod (trapani_city.tpcd, written by CityDataIO) without Java or the network, to look at an
outline, a street or a door while designing, even when an autotest is running.

    python tools/citydata.py landmark MERCATO_PESCE      one landmark: outline, height, lots, what lies round it
    python tools/citydata.py landmarks                   every landmark with its size
    python tools/citydata.py near -1420 -249 25          buildings, streets and walls within 25 blocks of a point
    python tools/citydata.py plan -1420 -249 20          the same drawn on the block grid, north at the top
    python tools/citydata.py passages                    the ways that run under buildings (FLAG_PASSAGE)
    python tools/citydata.py case out.png -1700 -350 350 560 2 [epoche]   the houses lot by lot, coloured by their height or
                                                         by their epoch, with their doors; two pixels to a block
    python tools/citydata.py coste out.png -1800 200 1000 1300 0.5   land and sea with the depths, the piers, the boundaries
                                                         of the areas, the ways and the buildings; half a pixel to a block

Coordinates are blocks of the game (x east, z south); the file stores decimetres.
"""
import gzip
import math
import os
import struct
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "src", "features", "world", "main", "resources", "data", "trapani_mafia", "city", "trapani_city.tpcd")
FLAG_PASSAGE = 1 << 6


class Reader:
    def __init__(self, raw):
        self.b, self.p = raw, 0

    def take(self, fmt):
        v = struct.unpack_from(">" + fmt, self.b, self.p)
        self.p += struct.calcsize(">" + fmt)
        return v[0]

    def utf(self):
        n = self.take("H")
        s = self.b[self.p:self.p + n].decode("utf-8", "replace")
        self.p += n
        return s

    def var(self):
        out = shift = 0
        while True:
            c = self.b[self.p]
            self.p += 1
            out |= (c & 0x7F) << shift
            if c < 0x80:
                return out
            shift += 7

    def zig(self):
        v = self.var()
        return (v >> 1) ^ -(v & 1)

    def line(self):
        x = z = 0
        pts = []
        for _ in range(self.var()):
            x += self.zig()
            z += self.zig()
            pts.append((x / 10.0, z / 10.0))
        return pts

    def polygon(self):
        return [self.line() for _ in range(self.var())]


def read(path=DATA):
    with open(path, "rb") as f:
        r = Reader(gzip.decompress(f.read()))
    r.take("i")  # magic
    version = r.take("i")
    if version not in (4, 5, 6):
        raise SystemExit("format %d: this reader knows formats 4 to 6" % version)
    r.utf(), r.utf(), r.take("d"), r.take("d")
    for _ in range(5):
        r.take("i")
    tables = [[r.utf() for _ in range(r.var())] for _ in range(9 if version == 4 else 10)]
    buildings_k, roofs, heights, roads_k, surfaces, areas_k, pois_k, barriers_k, landmarks = tables[:9]
    strings = [r.utf() for _ in range(r.var())]

    def text(i):
        return strings[i] if i >= 0 else ""

    land = {"z": r.take("i"), "rows": []}
    for _ in range(r.var()):  # the land mask, row by row: where each run of land starts and how long it is
        row, at = [], 0
        for _ in range(r.var()):
            start = at + r.zig()
            at = start + r.var()
            row.append((start, at))
        land["rows"].append(row)
    if r.take("?"):
        r.polygon()
    city = {"buildings": [], "roads": [], "areas": [], "pois": [], "barriers": [], "land": land}
    for _ in range(r.var()):
        b = {"osm": r.take("q"), "kind": buildings_k[r.take("b")], "shape": r.polygon(), "height": r.var(), "levels": r.var(),
             "roof": roofs[r.take("b")], "source": heights[r.take("b")], "name": text(r.zig()), "street": text(r.zig()), "number": text(r.zig()),
             "landmark": landmarks[r.take("b")], "flags": r.var(), "lots": []}
        for _ in range(r.var()):
            lot = {"seed": (r.take("i") / 10.0, r.take("i") / 10.0), "door": (r.take("i"), r.take("i")), "street": text(r.zig())}
            r.zig()
            lot["delta"] = r.zig()
            lot["style"] = r.var()
            r.take("?")
            lot["height"] = r.var() / 10.0 if version > 4 else 0  # measured, in metres; 0 where nobody has
            b["lots"].append(lot)
        b["epoch"] = tables[9][r.take("b")] if version > 4 else ""
        city["buildings"].append(b)
    for _ in range(r.var()):
        city["roads"].append({"osm": r.take("q"), "kind": roads_k[r.take("b")], "line": r.line(), "width": r.var() / 10.0,
                              "surface": surfaces[r.take("b")], "name": text(r.zig()), "layer": r.zig(), "flags": r.var()})
    for _ in range(r.var()):
        city["areas"].append({"osm": r.take("q"), "kind": areas_k[r.take("b")], "shape": r.polygon(), "name": text(r.zig()), "flags": r.var()})
    for _ in range(r.var()):
        city["pois"].append({"osm": r.take("q"), "kind": pois_k[r.take("b")], "at": (r.take("i") / 10.0, r.take("i") / 10.0), "name": text(r.zig())})
        r.zig(), r.zig(), r.zig(), r.var()
    for _ in range(r.var()):
        city["barriers"].append({"osm": r.take("q"), "kind": barriers_k[r.take("b")], "line": r.line(), "height": r.var(), "flags": r.var()})
    city["buses"], city["trees"] = [], []
    for _ in range(r.var()):
        city["buses"].append({"osm": r.take("q"), "ref": text(r.zig()), "name": text(r.zig()), "stops": r.line()})
    for _ in range(r.var()):
        city["trees"].append({"osm": r.take("q"), "at": (r.zig() / 10.0, r.zig() / 10.0), "species": text(r.zig()), "height": r.var() / 10.0, "flags": r.var()})
    city["fixtures"] = []
    for _ in range(r.var() if version > 5 else 0):
        city["fixtures"].append({"osm": r.take("q"), "what": text(r.zig()), "at": (r.zig() / 10.0, r.zig() / 10.0), "note": text(r.zig()), "flags": r.var()})
    return city


def box(pts):
    xs, zs = [p[0] for p in pts], [p[1] for p in pts]
    return min(xs), min(zs), max(xs), max(zs)


def segment(px, pz, a, b):
    dx, dz = b[0] - a[0], b[1] - a[1]
    l2 = dx * dx + dz * dz
    t = 0 if l2 == 0 else max(0, min(1, ((px - a[0]) * dx + (pz - a[1]) * dz) / l2))
    return math.hypot(px - a[0] - t * dx, pz - a[1] - t * dz)


def distance(px, pz, pts):
    return min(segment(px, pz, pts[i], pts[i + 1]) for i in range(len(pts) - 1))


def inside(px, pz, rings):
    odd = False
    for ring in rings:
        for i, (x1, z1) in enumerate(ring):
            x2, z2 = ring[(i + 1) % len(ring)]
            if (z1 > pz) != (z2 > pz) and px < x1 + (pz - z1) * (x2 - x1) / (z2 - z1):
                odd = not odd
    return odd


def show(b):
    x0, z0, x1, z1 = box(b["shape"][0])
    print("%s  osm %d  %s  «%s»  %d blocks, %d levels, roof %s (%s)" % (
        b["landmark"], b["osm"], b["kind"], b["name"], b["height"], b["levels"], b["roof"], b["source"]))
    print("  box x %.1f..%.1f  z %.1f..%.1f  (%.1f x %.1f m)" % (x0, x1, z0, z1, x1 - x0, z1 - z0))
    for k, ring in enumerate(b["shape"]):
        print("  ring %d: %s" % (k, " ".join("%.1f,%.1f" % p for p in ring)))
    for lot in b["lots"]:
        print("  lot: door %s, middle %.1f,%.1f, street %s" % (lot["door"], lot["seed"][0], lot["seed"][1], lot["street"]))


def near(city, x, z, r):
    for b in city["buildings"]:
        ring = b["shape"][0]
        if distance(x, z, ring + ring[:1]) <= r or inside(x, z, b["shape"]):
            show(b)
    for w in city["roads"]:
        if len(w["line"]) > 1 and distance(x, z, w["line"]) <= r:
            print("way %d %s «%s» %.1f m wide, %s, flags %d: %s" % (w["osm"], w["kind"], w["name"], w["width"], w["surface"], w["flags"],
                                                                 " ".join("%.1f,%.1f" % p for p in w["line"][:12])))
    for w in city["barriers"]:
        if len(w["line"]) > 1 and distance(x, z, w["line"]) <= r:
            print("%s %d, %d high: %s" % (w["kind"], w["osm"], w["height"], " ".join("%.1f,%.1f" % p for p in w["line"][:12])))


def plan(city, x, z, r):
    """Letters: the buildings; '.' a street or path, ':' where one runs under a building, '+' a wall, 'D' a door."""
    x, z, r = int(x), int(z), int(r)
    bs = [b for b in city["buildings"] if not (lambda q: q[0] > x + r or q[2] < x - r or q[1] > z + r or q[3] < z - r)(box(b["shape"][0]))]
    ws = [w for w in city["roads"] if len(w["line"]) > 1 and distance(x, z, w["line"]) <= r * 1.5]
    walls = [w for w in city["barriers"] if len(w["line"]) > 1 and distance(x, z, w["line"]) <= r * 1.5]
    doors = {lot["door"] for b in bs for lot in b["lots"]}
    for k, b in enumerate(bs):
        print("%s = %s %d «%s» %s" % (chr(65 + k % 26), b["kind"], b["osm"], b["name"], b["landmark"]))
    for cz in range(z - r, z + r + 1):
        row = ""
        for cx in range(x - r, x + r + 1):
            px, pz = cx + 0.5, cz + 0.5
            b = next((chr(65 + k % 26) for k, q in enumerate(bs) if inside(px, pz, q["shape"])), None)
            way = next((w for w in ws if distance(px, pz, w["line"]) <= max(1.0, w["width"] / 2)), None)
            row += "D" if (cx, cz) in doors else ":" if b and way else b or ("+" if any(distance(px, pz, w["line"]) <= 0.5 for w in walls) else "." if way else " ")
        print("%6d %s" % (cz, row))
    print("       x from %d to %d" % (x - r, x + r))


def is_land(city, x, z):
    row = math.floor(z) - city["land"]["z"]
    return 0 <= row < len(city["land"]["rows"]) and any(a <= x < b for a, b in city["land"]["rows"][row])


def coast(city, path, x0, z0, x1, z1, s):
    from PIL import Image, ImageDraw
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import terreno
    t = terreno.Terrain()
    im = Image.new("RGB", (int((x1 - x0) * s), int((z1 - z0) * s)))
    for py in range(im.height):
        z = z0 + py / s
        for px in range(im.width):
            x = x0 + px / s
            h = t.at(x, z)
            if is_land(city, x, z):
                im.putpixel((px, py), (214, 206, 180) if h > 0 else (190, 200, 190))
            else:
                k = min(1, max(0, -h / 16))
                im.putpixel((px, py), (int(120 - 100 * k), int(200 - 130 * k), int(225 - 80 * k)))
    d = ImageDraw.Draw(im)

    def p(q):
        return (q[0] - x0) * s, (q[1] - z0) * s

    for a in city["areas"]:
        q = box(a["shape"][0])
        if q[0] < x1 and q[2] > x0 and q[1] < z1 and q[3] > z0 and a["kind"] in ("PIER", "BREAKWATER", "HARBOUR", "INDUSTRIAL", "WATER", "SALT_POND"):
            d.line([p(v) for v in a["shape"][0] + a["shape"][0][:1]], fill=(150, 60, 160) if a["kind"] in ("PIER", "BREAKWATER", "HARBOUR") else (120, 120, 60), width=2)
    for b in city["buildings"]:
        q = box(b["shape"][0])
        if q[0] < x1 and q[2] > x0 and q[1] < z1 and q[3] > z0:
            d.polygon([p(v) for v in b["shape"][0]], fill=(150, 110, 90))
    for w in city["roads"]:
        if len(w["line"]) > 1:
            d.line([p(v) for v in w["line"]], fill=(220, 30, 30) if w["kind"] == "PIER" else (245, 245, 245), width=3 if w["kind"] == "PIER" else 1)
    for w in city["barriers"]:
        if len(w["line"]) > 1:
            d.line([p(v) for v in w["line"]], fill=(30, 30, 30), width=1)
    every = 100 if s >= 0.4 else 500
    for gx in range(math.ceil(x0 / every) * every, int(x1) + 1, every):
        d.line([p((gx, z0)), p((gx, z1))], fill=(90, 90, 160))
        d.text((p((gx, z0))[0] + 2, 2), str(gx), fill=(0, 0, 120))
    for gz in range(math.ceil(z0 / every) * every, int(z1) + 1, every):
        d.line([p((x0, gz)), p((x1, gz))], fill=(90, 90, 160))
        d.text((2, p((x0, gz))[1]), str(gz), fill=(0, 0, 120))
    im.save(path)
    print(path, im.size)


HEIGHTS = [(0, (236, 232, 222)), (2, (206, 214, 190)), (4, (250, 224, 160)), (8, (240, 170, 90)), (12, (212, 92, 70)), (18, (150, 40, 90)), (26, (70, 20, 110)), (40, (20, 10, 60))]
EPOCHS = {"MEDIEVAL": (150, 110, 70), "BAROQUE": (214, 160, 70), "NINETEENTH": (200, 110, 90), "TWENTIETH": (170, 120, 160), "POSTWAR": (110, 130, 190), "COUNCIL": (70, 90, 150),
          "VILLAGE": (150, 190, 130), "ERICE": (150, 150, 140), "COUNTRY": (200, 210, 130), "WORKS": (130, 130, 130)}


def lot_epoch(b, high):
    """CityFeatures.Building.lotEpoch."""
    e = b["epoch"]
    if e in ("MEDIEVAL", "BAROQUE") and high >= 21 or e in ("NINETEENTH", "TWENTIETH") and high >= 16 or e in ("VILLAGE", "COUNTRY") and high >= 12:
        return "POSTWAR"
    return "VILLAGE" if e == "POSTWAR" and high <= 8 else e


def houses(city, path, x0, z0, x1, z1, s=2, what="altezze"):
    """The houses lot by lot as the game has them, by height (the colours of tools/build_altezze.py) or by epoch."""
    import numpy as np
    from PIL import Image, ImageDraw
    w, h = int((x1 - x0) * s), int((z1 - z0) * s)
    im = Image.new("RGB", (w, h), (228, 226, 220))
    draw = ImageDraw.Draw(im)
    at = lambda p: ((p[0] - x0) * s, (p[1] - z0) * s)
    for z in range(int(z0), int(z1), 1):
        for x in range(int(x0), int(x1), 4):
            if not is_land(city, x, z):
                draw.rectangle([(x - x0) * s, (z - z0) * s, (x - x0 + 4) * s, (z - z0 + 1) * s], fill=(120, 160, 190))
    for r in city["roads"]:
        bx = box(r["line"])
        if bx[0] < x1 and bx[2] > x0 and bx[1] < z1 and bx[3] > z0 and r["kind"] not in ("RAIL", "PIER", "BREAKWATER"):
            draw.line([at(p) for p in r["line"]], fill=(250, 249, 245), width=max(1, int(r["width"] * s)))
    for b in city["buildings"]:
        bx = box(b["shape"][0])
        if bx[0] > x1 or bx[2] < x0 or bx[1] > z1 or bx[3] < z0:
            continue
        ox, oz, bw, bh = int(bx[0]) - 1, int(bx[1]) - 1, int((bx[2] - bx[0] + 3) * s), int((bx[3] - bx[1] + 3) * s)
        mask = Image.new("1", (bw, bh))
        md = ImageDraw.Draw(mask)
        for k, ring in enumerate(b["shape"]):
            md.polygon([((x - ox) * s, (z - oz) * s) for x, z in ring], fill=1 if k == 0 else 0)
        mask = np.array(mask)
        zz, xx = np.mgrid[0:bh, 0:bw]
        seeds = [l["seed"] for l in b["lots"]] or [(ox, oz)]
        which = np.argmin([((xx + 0.5) / s + ox - sx) ** 2 + ((zz + 0.5) / s + oz - sz) ** 2 for sx, sz in seeds], 0)
        colours = []
        for l in b["lots"] or [{"height": 0, "delta": 0}]:
            high = round(l["height"]) if l["height"] else max(3, b["height"] + l["delta"] * 4)
            colours.append(EPOCHS.get(lot_epoch(b, high), (90, 90, 90)) if what == "epoche"
                           else tuple(int(np.interp(high, [c[0] for c in HEIGHTS], [c[1][i] for c in HEIGHTS])) for i in range(3)))
        tile = np.array(colours, np.uint8)[which]
        inner = mask.copy()
        for dz, dx in ((0, 1), (1, 0)):
            inner &= np.roll(which, (dz, dx), (0, 1)) == which
            inner &= np.roll(mask, (dz, dx), (0, 1))
        tile[mask & ~inner] = tile[mask & ~inner] // 2
        im.paste(Image.fromarray(tile), (int((ox - x0) * s), int((oz - z0) * s)), Image.fromarray(mask))
        for l in b["lots"]:
            px, pz = at((l["door"][0] + 0.5, l["door"][1] + 0.5))
            draw.rectangle([px - s / 2, pz - s / 2, px + s / 2, pz + s / 2], fill=(30, 90, 220))
    im.save(path)
    print(path, im.size)


def main(argv):
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    city = read()
    if argv[:1] == ["landmark"] and len(argv) == 2:
        for b in city["buildings"]:
            if b["landmark"] == argv[1]:
                show(b)
    elif argv[:1] == ["coste"] and len(argv) >= 6:
        coast(city, argv[1], *[float(v) for v in argv[2:6]], float(argv[6]) if len(argv) > 6 else 1)
    elif argv[:1] == ["case"] and len(argv) >= 6:
        houses(city, argv[1], *[float(v) for v in argv[2:6]], float(argv[6]) if len(argv) > 6 else 2, *argv[7:8])
    elif argv[:1] == ["landmarks"]:
        for b in city["buildings"]:
            if b["landmark"] != "NONE":
                x0, z0, x1, z1 = box(b["shape"][0])
                print("%-28s osm %-11d %5.1f x %5.1f m, %2d high, middle %.0f,%.0f «%s»" % (
                    b["landmark"], b["osm"], x1 - x0, z1 - z0, b["height"], (x0 + x1) / 2, (z0 + z1) / 2, b["name"]))
    elif argv[:1] == ["near"] and len(argv) == 4:
        near(city, *map(float, argv[1:]))
    elif argv[:1] == ["plan"] and len(argv) == 4:
        plan(city, *map(float, argv[1:]))
    elif argv[:1] == ["passages"]:
        for w in city["roads"]:
            if w["flags"] & FLAG_PASSAGE:
                print("way %d %s «%s» %.1f m wide: %s" % (w["osm"], w["kind"], w["name"], w["width"], " ".join("%.1f,%.1f" % p for p in w["line"])))
    else:
        print(__doc__)


if __name__ == "__main__":
    main(sys.argv[1:])
