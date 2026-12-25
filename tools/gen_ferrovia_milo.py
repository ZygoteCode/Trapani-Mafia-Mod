#!/usr/bin/env python3
"""
The railway from Trapani to Alcamo by Milo and Segesta (phase 20 [PV-8]), shut since 2013 and in the map as a building site (railway=construction): its ways in one line, from where it leaves the
line of Marsala to Alcamo Diramazione, with its bridges and its tunnels as OpenStreetMap has them, and the stations. Written in data/trapani_mafia/provincia/ferrovia_milo.json.

    $env:ORG_GRADLE_PROJECT_probeArgs = "area=300,-6000,50000,27000 keys=railway points=yes"; .\\gradlew.bat --offline -q probeOsm > probe.txt
    python -X utf8 tools/gen_ferrovia_milo.py probe.txt
"""
import heapq
import json
import math
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "world", "main", "resources", "data", "trapani_mafia", "provincia", "ferrovia_milo.json")
START, END, ALCAMO = (553.5, 63.1), (35035.9, 128.0), (35258.1, 5173.2)  # a little beyond: the trains go on towards Palermo, by Castellammare


def ways(path):
    with open(path, encoding="utf-8", errors="replace") as f:
        lines = f.read().split("\n")
    for a, b in zip(lines, lines[1:]):
        m = re.match(r"way (\d+) .*?\{(.*)\}$", a)
        if m and b.startswith("    ") and "missing" not in b:
            tags = m[2]
            kind = re.search(r"(?:^|, )railway=(\w+)", tags)
            if kind and kind[1] in ("rail", "construction"):
                points = [(float(x), float(z)) for x, z in re.findall(r"\((-?[\d.]+),(-?[\d.]+)\)", b)]
                flag = 2 if "tunnel=" in tags else 1 if "bridge=" in tags else 0
                yield points, flag, kind[1] == "construction", "service=" in tags


def main(path):
    graph = {}
    for points, flag, works, side in ways(path):
        for a, b in zip(points, points[1:]):
            # the ways of the works first, the sidings last: the line runs on its own track
            cost = math.dist(a, b) * (0.6 if works else 1) * (3 if side else 1)
            graph.setdefault(a, []).append((b, cost, flag, works))
            graph.setdefault(b, []).append((a, cost, flag, works))
    near = lambda p: min(graph, key=lambda q: math.dist(p, q))  # noqa: E731
    first, last = near(START), near(END)
    best, came, todo = {first: 0}, {}, [(0, first)]
    while todo:
        c, p = heapq.heappop(todo)
        if p == last:
            break
        if c > best[p]:
            continue
        for q, w, flag, works in graph[p]:
            if c + w < best.get(q, 1e18):
                best[q] = c + w
                came[q] = (p, flag, works)
                heapq.heappush(todo, (c + w, q))
    line, p = [], last
    while p != first:
        q, flag, works = came[p]
        line.append((p, flag, works))
        p = q
    line.append((first, line[-1][1], False))
    line.reverse()
    out, flags, ours = [line[0][0]], [], []
    for (p, flag, works) in line[1:]:
        if math.dist(p, out[-1]) < 0.5:
            continue
        out.append(p)
        flags.append(flag)
        ours.append(works)
    long_ = [0]
    for a, b in zip(out, out[1:]):
        long_.append(long_[-1] + math.dist(a, b))
    stops = []
    for id_, name, at in (("milo", "Milo", None), ("fulgatore", "Fulgatore", (15024.8, 7432.6)), ("bruca", "Bruca", (24394.0, 8488.4)), ("segesta", "Segesta Tempio", (27481.1, 8252.7)), ("calatafimi", "Calatafimi", (29906.6, 9497.8)), ("alcamo", "Alcamo Diramazione", ALCAMO)):
        k = min(range(len(out)), key=lambda i: math.dist(out[i], at or (5950, 2500)))
        stops.append([id_, name, round(long_[k], 1)])
    runs = lambda f: sum(b - a for a, b, g in zip(long_, long_[1:], flags) if g == f)  # noqa: E731
    print("%d points, %.0f m, bridges %.0f m, tunnels %.0f m" % (len(out), long_[-1], runs(1), runs(2)), stops)
    a, b = long_[ours.index(True)], long_[len(ours) - ours[::-1].index(True)]  # before and after it runs on the tracks that are there
    print("its own track from %.0f to %.0f" % (a, b))
    print("longest leg %.0f" % max(b - a for a, b in zip(long_, long_[1:])))
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write('{"_": "La ferrovia Trapani - Alcamo via Milo, chiusa dal 2013: tracciato, ponti (1) e gallerie (2) da OpenStreetMap (ODbL), railway=construction. Punti [x, z, tipo del tratto che comincia li]; stazioni [id, nome, metri dalla partenza].",\n')
        f.write('"da": %.1f, "a": %.1f,\n"stazioni": %s,\n"punti": [\n' % (a, b, json.dumps(stops, ensure_ascii=False)))
        rows = ["[%.1f, %.1f, %d]" % (p[0], p[1], flags[min(k, len(flags) - 1)]) for k, p in enumerate(out)]
        f.write(",\n".join(", ".join(rows[k:k + 10]) for k in range(0, len(rows), 10)) + "\n]}\n")


if __name__ == "__main__":
    main(sys.argv[1])
