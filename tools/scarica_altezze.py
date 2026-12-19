#!/usr/bin/env python3
"""
Downloads what the importer needs to know how high the houses of Trapani are and where those stand that OpenStreetMap does not
have (docs/CITY_DATA_SOURCES.md). Everything goes into city-data, out of the mod; what is there already is not asked for again.

    python -P -E tools/scarica_altezze.py conta       asks the services what they have for the region, downloads nothing
    python -P -E tools/scarica_altezze.py carta       the technical map 1:2000 of the Region (13 MB)
    python -P -E tools/scarica_altezze.py laser       the laser survey of the Ministry, surface and terrain (a square of 0.02 degrees each; those inland are empty)
    python -P -E tools/scarica_altezze.py impronte    the outlines recognised by Microsoft, the square of Trapani (8 MB)

Then: tools/build_altezze.py, and .\\gradlew.bat importCity.

Sources and licences:
  Regione Siciliana, SITR, Carta Tecnica Numerica 1:2000 (volumetric units with the height of ground and eaves), CC BY 4.0
  MASE, Piano Straordinario di Telerilevamento, LiDAR at 2 m (first echo and terrain), CC BY 4.0: the service of
      https://sim.mase.gov.it/pst/ prepares at most twenty tiles a request and is thanked when they have arrived
  Microsoft, Global ML Building Footprints, CDLA-Permissive-2.0
"""
import io
import json
import os
import sys
import time
import urllib.parse
import urllib.request
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "city-data")
AGENT = {"User-Agent": "Mozilla/5.0"}
# the region of the game with a margin, in blocks, and the origin of its grid in UTM 33N (TrapaniGrid)
REGION = (-9000, -7000, 11700, 7000)
ORIGIN_E, ORIGIN_N = 281700, 4210700

SITR = "https://map.sitr.regione.sicilia.it/gis/rest/services/ctn_2000/cart2000_dbtrs/MapServer/%d/query"
VOLUMES = 30
PST = "https://sim.mase.gov.it/core/api/esri/api/v1/downloads"
TILES = "https://gis.platform.sim.mase.gov.it/portalgis/rest/services/Hosted/Grigliato_lidar/FeatureServer/1/query"
PRODUCTS = {"dsm_first_2x2": "m_amte:299FN3:cf85f19d-bd9f-4084-d723-b7fd96963efd", "dtm_2x2": "m_amte:299FN3:2de38ad7-5903-4e7e-894d-ad91fd7ef0b2"}
LINKS = "https://minedbuildings.z5.web.core.windows.net/global-buildings/dataset-links.csv"
QUADKEY = "122010203"


def get(url, data=None, headers=None, timeout=120):
    request = urllib.request.Request(url, data=data, headers={**AGENT, **(headers or {})})
    with urllib.request.urlopen(request, timeout=timeout) as answer:
        return answer.read()


def ask(url, **fields):
    return json.loads(get(url, urllib.parse.urlencode({"f": "json", "where": "1=1", **fields}).encode()))


# ------------------------------------------------------------------ the technical map

def zone():
    x0, z0, x1, z1 = REGION
    return dict(geometry="%d,%d,%d,%d" % (ORIGIN_E + x0, ORIGIN_N - z1, ORIGIN_E + x1, ORIGIN_N - z0), geometryType="esriGeometryEnvelope",
                spatialRel="esriSpatialRelIntersects", inSR="25833", outSR="25833")


def technical_map():
    out = os.path.join(DATA, "sitr-2000", "volumi.json")
    if os.path.exists(out):
        print("there already:", out)
        return
    os.makedirs(os.path.dirname(out), exist_ok=True)
    units = []
    while True:
        page = ask(SITR % VOLUMES, **zone(), outFields="OBJECTID,codice,quotaterra,quotagrond,superficie,volume,foglio,tipo", returnGeometry="true",
                   resultOffset=len(units), resultRecordCount=1000, orderByFields="OBJECTID", geometryPrecision="2")
        if "features" not in page:
            raise SystemExit("the SITR says: " + json.dumps(page)[:400])
        units += page["features"]
        if len(page["features"]) < 1000 and not page.get("exceededTransferLimit"):
            break
        time.sleep(0.2)
    with open(out, "w") as f:
        json.dump(units, f)
    print(len(units), "units in", out)


# ------------------------------------------------------------------ the laser

def tiles():
    """The tiles of 0.02 degrees over the land of the region, as the service lists them."""
    page = ask(TILES, geometry="12.40,37.94,12.64,38.07", geometryType="esriGeometryEnvelope", spatialRel="esriSpatialRelIntersects", inSR="4326", outFields="*",
               returnGeometry="false")
    return {f["attributes"]["tavola"]: f["attributes"] for f in page["features"]}


def laser():
    known = tiles()
    for product, urn in PRODUCTS.items():
        folder = os.path.join(DATA, "lidar-mase", product)
        os.makedirs(folder, exist_ok=True)
        have = " ".join(os.listdir(folder))
        missing = [name for name in sorted(known) if name not in have]
        print(product, len(known) - len(missing), "there already,", len(missing), "to ask for")
        for k in range(0, len(missing), 20):
            batch(product, urn, [known[name] for name in missing[k:k + 20]], folder)
            time.sleep(5)


def batch(product, urn, wanted, folder):
    order = {"canale": "PST2", "prodotto": "LIDAR_2014", "layer": product, "metadataList": [{"urn": urn}],
             "tileList": [{"fid": str(t["fid"]), "tavola": t["tavola"], "regione": t["regione"], "contratto": t["contratto"]} for t in wanted]}
    json_headers = {"Content-Type": "application/json", "Referer": "https://sim.mase.gov.it/pst/"}
    session = json.loads(get(PST, json.dumps(order).encode(), json_headers)).get("idSessione")
    if not session:
        raise SystemExit("the service has refused the order")
    here = PST + "/" + urllib.parse.quote(session)
    links = []
    for _ in range(60):
        time.sleep(8)
        state = json.loads(get(here, headers=json_headers))
        links = state.get("urls") or []
        if state.get("status") == "ready" and len(links) >= int(state.get("expected") or 1):
            break
    for link in links:
        path = urllib.parse.urlsplit(link)  # the links name a host of the inside: the public one serves the same path
        raw = get("https://sim.mase.gov.it/core/api/esri" + path.path + ("?" + path.query if path.query else ""), headers=json_headers, timeout=600)
        with zipfile.ZipFile(io.BytesIO(raw)) as archive:
            for name in archive.namelist():
                base = os.path.basename(name)
                if base.lower().endswith((".tif", ".tiff")):
                    with open(os.path.join(folder, base), "wb") as f:
                        f.write(archive.read(name))
                    print("  ", product, base)
    get(here + "/ack", b"", json_headers)


# ------------------------------------------------------------------ the outlines of Microsoft

def outlines_link():
    for line in get(LINKS).decode("utf-8").splitlines():
        place, quadkey, url = line.split(",")[:3]
        if place == "Italy" and quadkey == QUADKEY:
            return url
    raise SystemExit("no square " + QUADKEY + " in the list of Microsoft")


def outlines():
    out = os.path.join(DATA, "microsoft-edifici", QUADKEY + ".csv.gz")
    if os.path.exists(out):
        print("there already:", out)
        return
    os.makedirs(os.path.dirname(out), exist_ok=True)
    raw = get(outlines_link(), timeout=600)
    with open(out, "wb") as f:
        f.write(raw)
    print(len(raw), "bytes in", out)


def count():
    print("carta 1:2000:", ask(SITR % VOLUMES, **zone(), returnCountOnly="true").get("count"), "unità volumetriche")
    print("laser:", len(tiles()), "riquadri di 0,02 gradi per ciascuno dei due prodotti")
    print("impronte:", outlines_link())


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    jobs = {"conta": count, "carta": technical_map, "laser": laser, "impronte": outlines}
    if len(sys.argv) != 2 or sys.argv[1] not in jobs:
        raise SystemExit(__doc__)
    jobs[sys.argv[1]]()
