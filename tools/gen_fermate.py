#!/usr/bin/env python3
"""
Where one gets off in the towns of the province (phase 20 [PV-6, PV-8, PV-9]): the stop of the coaches in every comune they serve, the station of the trains, the quay of
the boats, all on the real streets of the data of the world. Of the coach also the way it comes in by and the way it goes, some three hundred blocks of street each:
from Trapani or from the town before, towards the next one or back.

    python -X utf8 -P -E tools/gen_fermate.py            writes data/trapani_mafia/comuni/fermate.json

A stop is a real one of OpenStreetMap when there is one within 700 metres of the centre on a street a coach can stand in, else the best stretch of street near the centre.
"""
import glob
import heapq
import json
import math
import os
import sys
from multiprocessing import Pool

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import citydata  # noqa: E402
import quota  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WORLD = os.path.join(ROOT, "src", "features", "world", "main", "resources", "data", "trapani_mafia")
DATA = os.path.join(ROOT, "src", "features", "core", "main", "resources", "data", "trapani_mafia", "comuni")
SPEED = {"motorway": 90, "trunk": 75, "primary": 48, "secondary": 45, "tertiary": 42}
STREETS = {"PRIMARY": 1.0, "SECONDARY": 1.0, "TERTIARY": 1.05, "UNCLASSIFIED": 1.25, "RESIDENTIAL": 1.35, "LIVING_STREET": 2.0, "TRUNK": 1.0, "MOTORWAY": 1.0}
ONEWAY, BRIDGE, TUNNEL, PASSAGE = 4, 8, 16, 64
SIDE = 8192
# the trains: the station that serves the comune; the boats: the island or the harbour and its quay
TRENI = {"marsala": "Marsala", "petrosino": "Petrosino Strasatti", "mazara_del_vallo": "Mazara del Vallo", "campobello_di_mazara": "Campobello di Mazara",
         "castelvetrano": "Castelvetrano", "paceco": "Paceco", "misiliscemi": "Marausa"}
# where the coaches really stop, when the middle of the town is no place for them: before the gate of the walls
PORTE = {"erice": ("Porta Trapani", 6158, -1880)}
# the ferry terminals of OpenStreetMap
NAVI = {"favignana": ("Porto di Favignana", -16779.6, 9028.1), "levanzo": ("Cala Dogana, Levanzo", -15132.8, 3044.4), "marettimo": ("Scalo di Marettimo", -38553.5, 4586.8),
        "pantelleria": ("Porto di Pantelleria", -54484.3, 129853.6)}


class Terra:
    """The data of the squares round a place, read once."""

    def __init__(self):
        self.read = {}

    def square(self, c, r):
        if (c, r) not in self.read:
            path = os.path.join(WORLD, "provincia", "r_%d_%d.tpcd" % (c, r))
            self.read[c, r] = citydata.read(path) if os.path.exists(path) else None
        return self.read[c, r]

    def round(self, x, z, far):
        out = []
        for c in range(math.floor((x - far) / SIDE), math.floor((x + far) / SIDE) + 1):
            for r in range(math.floor((z - far) / SIDE), math.floor((z + far) / SIDE) + 1):
                s = self.square(c, r)
                if s:
                    out.append(s)
        return out


def mid(ring):
    return sum(p[0] for p in ring) / len(ring), sum(p[1] for p in ring) / len(ring)


def inside(ring, x, z):
    odd = False
    for a, b in zip(ring, ring[1:] + ring[:1]):
        if (a[1] > z) != (b[1] > z) and x < (b[0] - a[0]) * (z - a[1]) / (b[1] - a[1]) + a[0]:
            odd = not odd
    return odd


def foot(p, a, b):
    """The point of a segment nearest to another point, and how far it is."""
    dx, dz = b[0] - a[0], b[1] - a[1]
    d = dx * dx + dz * dz
    t = 0 if d == 0 else max(0, min(1, ((p[0] - a[0]) * dx + (p[1] - a[1]) * dz) / d))
    q = a[0] + dx * t, a[1] + dz * t
    return math.dist(p, q), q


def along(line, step=6.0):
    """Points along a line every so often, each with the way it goes: (x, z, ux, uz)."""
    for a, b in zip(line, line[1:]):
        d = math.dist(a, b)
        if d < 0.5:
            continue
        ux, uz = (b[0] - a[0]) / d, (b[1] - a[1]) / d
        for k in range(max(1, int(d // step))):
            s = (k + 0.5) * d / max(1, int(d // step))
            yield a[0] + ux * s, a[1] + uz * s, ux, uz


class Paese:
    """The streets round the centre of a comune as a graph, and its buildings."""

    def __init__(self, terra, x, z, far=1100):
        self.x, self.z = x, z
        self.roads, self.houses, self.stops, seen, stood = [], [], [], set(), set()
        for s in terra.round(x, z, far):
            for r in s["roads"]:
                key = r["osm"], tuple(r["line"][0]), len(r["line"])
                if r["kind"] in STREETS and key not in seen and not r["flags"] & (TUNNEL | PASSAGE) and any(abs(p[0] - x) < far and abs(p[1] - z) < far for p in r["line"]):
                    seen.add(key)
                    self.roads.append(r)
            for b in s["buildings"]:
                ring = b["shape"][0]
                if b["osm"] not in stood and abs(ring[0][0] - x) < 760 and abs(ring[0][1] - z) < 760:
                    stood.add(b["osm"])
                    self.houses.append(([tuple(p) for p in ring], min(p[0] for p in ring), max(p[0] for p in ring), min(p[1] for p in ring), max(p[1] for p in ring)))
            for p in s["pois"]:
                if p["kind"] in ("BUS_STOP", "BUS_STATION") and math.dist(p["at"], (x, z)) < 620:
                    self.stops.append(p)
        self.near = {}
        for r in self.roads:
            for a, b in zip(r["line"], r["line"][1:]):
                self.join(tuple(a), tuple(b), r)

    def join(self, a, b, r):
        w = math.dist(a, b) * STREETS[r["kind"]] * (3 if r["width"] < 4.5 else 1.7 if r["width"] < 5.8 else 1)
        self.near.setdefault(a, []).append((b, w, True))
        self.near.setdefault(b, []).append((a, w, not r["flags"] & ONEWAY))

    def built(self, x, z):
        return any(x0 <= x <= x1 and z0 <= z <= z1 and inside(ring, x, z) for ring, x0, x1, z0, z1 in self.houses)

    def ways(self, start, back):
        """The shortest ways from a point of the streets, or to it: {point: (length, before)}."""
        best, queue = {start: (0, 0, None)}, [(0, 0, start)]
        while queue:
            w, d, u = heapq.heappop(queue)
            if w > best[u][0] or d > 900:
                continue
            for v, dw, free in self.near.get(u, ()):
                if back:  # one comes from v to u: free in that sense
                    free = any(t == u and f for t, _, f in self.near[v])
                if free and (v not in best or w + dw < best[v][0]):
                    best[v] = w + dw, d + math.dist(u, v), u
                    heapq.heappush(queue, (w + dw, d + math.dist(u, v), v))
        return best

    def stop(self, only=None):
        """The best place for a coach to stand, or the best one near a place: (score, x, z, ux, uz, px, pz, road, the real stop)."""
        best = None
        for r in self.roads:
            wide = r["width"]
            if wide < 5 or r["layer"] or r["flags"] & BRIDGE or r["kind"] in ("MOTORWAY", "TRUNK"):
                continue
            for x, z, ux, uz in along(r["line"]):
                d = math.dist((x, z), (self.x, self.z))
                real = min(self.stops, key=lambda p: math.dist(p["at"], (x, z)), default=None)
                near = real is not None and math.dist(real["at"], (x, z)) < (34 if real["kind"] == "BUS_STATION" else 14)
                if d > 420 and not near and not only or only and math.dist(only[1:], (x, z)) > 26:
                    continue
                for way in ((1,) if r["flags"] & ONEWAY else (1, -1)):
                    wx, wz = ux * way, uz * way
                    side = wide / 2 + 1.5  # on the right of who drives, on the pavement
                    px, pz = x - wz * side, z + wx * side
                    room = [self.built(px + wx * k - wz * o, pz + wz * k + wx * o) for k in (-5, 0, 5) for o in (-0.8, 0.8)]
                    ahead = [self.built(x + wx * k + wz * (wide / 2 - 0.3), z + wz * k - wx * (wide / 2 - 0.3)) for k in (-6, 0, 6)]
                    if any(room) or any(ahead):
                        continue
                    straight = min(math.dist((x + wx * k, z + wz * k), q) for k in (-7, 7) for q in [min((foot((x + wx * k, z + wz * k), a, b)[1] for a, b in zip(r["line"], r["line"][1:])), key=lambda q: math.dist(q, (x + wx * k, z + wz * k)))])
                    # a coach wants a wide street, and people know where the real stop is
                    score = d * (0.5 if near else 1) + (9 - min(9, wide)) * 30 + straight * 30 + (0 if r["name"] else 40) - (90 if near else 0)
                    # and flat: the doors open on a step, not on a slope
                    score += abs(quota.metri(x + wx * 7, z + wz * 7) - quota.metri(x - wx * 7, z - wz * 7)) * 45
                    if near and real["kind"] == "BUS_STATION":
                        score -= 130
                    if best is None or score < best[0]:
                        best = score, x, z, wx, wz, px, pz, r, real if near else None
        return best


def network():
    with open(os.path.join(DATA, "provincia.json"), encoding="utf-8") as f:
        o = json.load(f)
    nodes, near = o["nodi"], [[] for _ in range(len(o["nodi"]) // 2)]
    for a, b, kind, _, metres, points in o["strade"]:
        line = [(points[i], points[i + 1]) for i in range(0, len(points), 2)]
        near[a].append((b, metres / 1000 / SPEED[kind] * 60, line))
        near[b].append((a, metres / 1000 / SPEED[kind] * 60, line[::-1]))

    def go(p, q):
        """The points of the way between two places on the roads of the province."""
        def node(x):
            return min((i for i in range(len(near)) if near[i]), key=lambda i: math.hypot(nodes[2 * i] - x[0], nodes[2 * i + 1] - x[1]))
        a, b = node(p), node(q)
        best, queue = {a: (0, None, ())}, [(0, a)]
        while queue:
            t, u = heapq.heappop(queue)
            if u == b:
                break
            if t > best[u][0]:
                continue
            for v, dt, line in near[u]:
                if v not in best or t + dt < best[v][0]:
                    best[v] = t + dt, u, line
                    heapq.heappush(queue, (t + dt, v))
        out, u = [], b
        while u is not None:
            _, before, line = best[u]
            out = list(line) + out
            u = before
        return out
    return o, go


def way(town, best, towards, start):
    """From the stop to the point some three hundred blocks off that is nearest to where the road goes, and the points between."""
    far = [p for p in towards if 150 < math.dist(p, start) < 1500] or towards
    ends = [(min(math.dist(p, q) for q in far[::3] or far) + abs(d - 320) * 0.4, p) for p, (_, d, _) in best.items() if 230 <= d <= 460]
    if not ends:
        ends = [(-d, p) for p, (_, d, _) in best.items()]
    p = min(ends)[1]
    out = []
    while p is not None:
        out.append(p)
        p = best[p][2]
    return out  # from the far end to the stop


def coach(name, towns, centre, lines):
    cx, cz = centre[towns[name]["istat"]]
    _, go = network()
    town = Paese(Terra(), cx, cz)
    found = town.stop(PORTE.get(name))
    if not found:
        raise SystemExit("no place for a coach at " + name)
    _, x, z, ux, uz, px, pz, road, real = found
    start = (round(x, 1), round(z, 1))
    # the stop becomes a point of the graph, in the middle of its stretch of street
    a, b = min(zip(road["line"], road["line"][1:]), key=lambda s: foot(start, *s)[0])
    town.join(tuple(a), start, road)
    town.join(start, tuple(b), road)
    out, into = town.ways(start, False), town.ways(start, True)
    runs = {}
    for l in lines:
        names = ["trapani"] + [t["comune"] for t in l["tappe"]]
        if name not in names:
            continue
        k = names.index(name)
        before = go(centre[towns[names[k - 1]]["istat"]], (cx, cz))
        after = go((cx, cz), centre[towns[names[k + 1]]["istat"]]) if k + 1 < len(names) else before[::-1]
        come, leave = way(town, into, before[::-1], start), way(town, out, after, start)[::-1]
        back, home = way(town, into, after, start), way(town, out, before[::-1], start)[::-1]
        pack = lambda pts: [round(v) for p in pts for v in p]  # noqa: E731
        runs[l["codice"]] = {"arriva": pack(come), "prosegue": pack(leave), "torna": pack(back), "rientra": pack(home)}
    label = PORTE[name][0] if name in PORTE else real["name"] if real and real["name"] and not real["name"].startswith("/") else road["name"]
    if label.lower().replace("-", " ") in (towns[name]["nome"].lower().replace("-", " "),):
        label = road["name"]
    yaw = round(math.degrees(math.atan2(-(x - px), z - pz)))  # towards the street
    stop = {"comune": name, "mezzo": "corriera", "nome": label or "Centro", "x": math.floor(px), "z": math.floor(pz), "yaw": yaw, "ferma": [round(x, 1), round(z, 1), round(ux, 3), round(uz, 3), road["width"]], "corse": runs}
    print("%-24s %-34s %6d %6d  %3.0f m from the centre, %.1f wide%s" % (name, label, px, pz, math.dist((x, z), (cx, cz)), road["width"], ", real stop" if real else ""),
          {k: [len(v) // 2 for v in r.values()] for k, r in runs.items()})
    return stop


MILO = {"calatafimi_segesta": ("Calatafimi", 29910, 9500), "alcamo": ("Alcamo Diramazione", 35256, 5157)}


def main():
    province, go = network()
    centre = {c["istat"]: tuple(c["centro"]) for c in province["comuni"]}
    towns = {}
    for path in sorted(glob.glob(os.path.join(DATA, "*.json"))):
        with open(path, encoding="utf-8") as f:
            p = json.load(f)
        if "istat" in p:
            towns[p["id"]] = p
    with open(os.path.join(DATA, "corriere.json"), encoding="utf-8") as f:
        lines = json.load(f)["linee"]
    served = sorted({t["comune"] for l in lines for t in l["tappe"]})
    with Pool(min(6, os.cpu_count() or 2)) as pool:
        stops = pool.starmap(coach, [(name, towns, centre, lines) for name in served], 1)
    for name, station in TRENI.items():
        s = next(s for s in province["stazioni"] if s[0] == station)
        stops.append({"comune": name, "mezzo": "treno", "nome": "Stazione di " + station, "x": s[1], "z": s[2], "yaw": 0})
    # by Milo, when the line is open again: the platforms of LineaMilo, on the right of who goes to Alcamo
    for name, (station, x, z) in MILO.items():
        stops.append({"comune": name, "mezzo": "treno", "nome": "Stazione di " + station, "x": x, "z": z, "yaw": 0})
    for name, (quay, x, z) in NAVI.items():
        stops.append({"comune": name, "mezzo": "nave", "nome": quay, "x": math.floor(x), "z": math.floor(z), "yaw": 0})
    with open(os.path.join(DATA, "fermate.json"), "w", encoding="utf-8", newline="\n") as f:
        f.write('{"_": "Dove si scende nei comuni della provincia: fermate delle corriere, stazioni, moli, sulle strade vere (tools/gen_fermate.py). In blocchi.",\n"fermate": [\n')
        f.write(",\n".join(json.dumps(s, ensure_ascii=False) for s in stops) + "\n]}\n")


if __name__ == "__main__":
    main()
