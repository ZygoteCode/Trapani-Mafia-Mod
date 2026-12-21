#!/usr/bin/env python3
"""
The houses of every town of the province with the height of their eaves (phase 20 [PV-2]): the volumetric units of the technical map 1:2000 of the Regione Siciliana
(SITR, CART_2000, CC BY 4.0), the same source tools/scarica_altezze.py asks for the outskirts of Trapani, a square of eight kilometres at a time.

    python -P -E tools/scarica_volumi_provincia.py          city-data/sitr-2000/riquadri/r_<column>_<row>.json.gz, those that are not there yet

The squares are the ones of RiquadriImporter: those with land of the province. A pause between the questions, and no more than three at once: the server is of everybody.
"""
import concurrent.futures
import gzip
import json
import os
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from scarica_altezze import DATA, ORIGIN_E, ORIGIN_N, ROOT, SITR, VOLUMES, ask  # noqa: E402

SIDE, AROUND = 8192, 70
OUT = os.path.join(DATA, "sitr-2000", "riquadri")


def inside(ring, x, z):
    hit, n = False, len(ring) // 2
    j = n - 1
    for i in range(n):
        xi, zi, xj, zj = ring[2 * i], ring[2 * i + 1], ring[2 * j], ring[2 * j + 1]
        if (zi > z) != (zj > z) and x < (xj - xi) * (z - zi) / (zj - zi) + xi:
            hit = not hit
        j = i
    return hit


def squares():
    with open(os.path.join(ROOT, "src", "features", "core", "main", "resources", "data", "trapani_mafia", "comuni", "provincia.json"), encoding="utf-8") as f:
        rings = [r for c in json.load(f)["comuni"] for r in c["anelli"]]
    out = set()
    for r in rings:
        out |= {(r[i] // SIDE, r[i + 1] // SIDE) for i in range(0, len(r), 2)}
        for x in range(min(r[0::2]), max(r[0::2]), 512):
            for z in range(min(r[1::2]), max(r[1::2]), 512):
                if (x // SIDE, z // SIDE) not in out and inside(r, x, z):
                    out.add((x // SIDE, z // SIDE))
    return sorted(out)


def fetch(square):
    cx, cz = square
    path = os.path.join(OUT, "r_%d_%d.json.gz" % square)
    if os.path.exists(path):
        return square, "c'è già"
    x0, z0, x1, z1 = cx * SIDE - AROUND, cz * SIDE - AROUND, (cx + 1) * SIDE + AROUND, (cz + 1) * SIDE + AROUND
    zone = dict(geometry="%d,%d,%d,%d" % (ORIGIN_E + x0, ORIGIN_N - z1, ORIGIN_E + x1, ORIGIN_N - z0), geometryType="esriGeometryEnvelope", spatialRel="esriSpatialRelIntersects", inSR="25833", outSR="25833")
    units, tries = [], 0
    while True:
        try:
            page = ask(SITR % VOLUMES, **zone, outFields="OBJECTID,codice,quotaterra,quotagrond,superficie,volume,foglio,tipo", returnGeometry="true", resultOffset=len(units), resultRecordCount=1000,
                       orderByFields="OBJECTID", geometryPrecision="2")
        except Exception as e:  # noqa: BLE001 - the server is tired now and then
            page = {"error": repr(e)[:120]}
        if "features" not in page:
            tries += 1
            if tries > 6:
                return square, "ERRORE " + json.dumps(page)[:160]
            time.sleep(3 * tries)
            continue
        tries = 0
        units += page["features"]
        if not page["features"] or len(page["features"]) < 1000 and not page.get("exceededTransferLimit"):
            break
        time.sleep(0.15)
    with gzip.open(path + ".part", "wt", encoding="utf-8") as f:
        json.dump(units, f)
    os.replace(path + ".part", path)
    return square, len(units)


def main():
    os.makedirs(OUT, exist_ok=True)
    todo = squares()
    print(len(todo), "riquadri", flush=True)
    total = 0
    with concurrent.futures.ThreadPoolExecutor(3) as pool:
        for square, n in pool.map(fetch, todo):
            print(square, n, flush=True)
            total += n if isinstance(n, int) else 0
    print("in tutto", total, "volumi")


if __name__ == "__main__":
    main()
