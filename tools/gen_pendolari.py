#!/usr/bin/env python3
"""
Who goes from one comune of the province to another to study and to work, and how (phase 20 [PV-6]), from the matrix of commuting of the ISTAT census of 2011
(city-data/istat, downloaded from istat.it: see docs/CITY_DATA_SOURCES.md). Of the whole of Italy only the twenty-five comuni of the province are kept:

    data/trapani_mafia/comuni/pendolari.json   [from, to, students, workers, coach %, train %, car %, boat %]

Misiliscemi became a comune in 2021, from the southern villages of Trapani: in 2011 it was not there. Its flows are an estimate, the ones of Paceco, its neighbour,
by its inhabitants; they say so in the file. The numbers are of 2011: old, but the only whole ones.

    python -I tools/gen_pendolari.py
"""
import collections
import json
import os
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ZIP = os.path.join(ROOT, "city-data", "istat", "matrici_pendolarismo_2011.zip")
FOLDER = os.path.join(ROOT, "src", "features", "core", "main", "resources", "data", "trapani_mafia", "comuni")
LEAST = 5
PACECO, MISILISCEMI, TRAPANI = "081013", "081025", "081021"
# means of transport of the matrix: train, coach out of town and company or school bus, car as driver or passenger; the ferries are among "other means"
MEANS = {"01": "train", "05": "coach", "06": "coach", "04": "coach", "07": "car", "08": "car", "09": "car", "11": "boat"}


def main():
    people = {}
    for name in os.listdir(FOLDER):
        with open(os.path.join(FOLDER, name), encoding="utf-8") as f:
            p = json.load(f)
        if "istat" in p:
            people[p["istat"]] = p["abitanti"]
    flows, means = collections.defaultdict(lambda: [0, 0]), collections.defaultdict(collections.Counter)
    with zipfile.ZipFile(ZIP) as z:
        text = next(n for n in z.namelist() if n.endswith(".txt"))
        with z.open(text) as f:
            for raw in f:
                if b" 081 " not in raw:
                    continue
                p = raw.decode("latin-1").split()
                a, b = p[2] + p[3], p[7] + p[8]
                if a not in people or b not in people or a == b:
                    continue
                if p[0] == "S":
                    flows[a, b][int(p[5]) - 1] += int(p[-1])
                elif p[-2] != "ND":
                    means[a, b][MEANS.get(p[10], "other")] += float(p[-2])
    rows = []
    for (a, b), (study, work) in flows.items():
        m, total = means[a, b], sum(means[a, b].values()) or 1
        rows.append([a, b, study, work] + [round(100 * m[k] / total) for k in ("coach", "train", "car", "boat")])
    # the comune that was not there yet: as its neighbour, by its inhabitants
    k = people[MISILISCEMI] / people[PACECO]
    for a, b, study, work, *how in [r for r in rows if PACECO in r[:2]]:
        x, y = MISILISCEMI if a == PACECO else a, MISILISCEMI if b == PACECO else b
        rows.append([x, y, round(study * k), round(work * k)] + how)
    rows = sorted(r for r in rows if r[2] + r[3] >= LEAST)
    out = {"_": "Spostamenti tra i comuni della provincia per studio e lavoro: ISTAT, matrice del pendolarismo del censimento 2011 (CC BY 4.0), estratta da tools/gen_pendolari.py. Misiliscemi, comune dal 2021, e' una stima. "
                "Righe: da, a, studenti, lavoratori, % corriera, % treno, % auto, % barca.", "anno": 2011, "stimati": [MISILISCEMI], "flussi": rows}
    with open(os.path.join(FOLDER, "pendolari.json"), "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps({k: v for k, v in out.items() if k != "flussi"}, ensure_ascii=False)[:-1] + ', "flussi": [\n' + ",\n".join(json.dumps(r) for r in rows) + "\n]}\n")
    print(len(rows), "flussi,", sum(r[2] + r[3] for r in rows), "persone;", sum(r[2] + r[3] for r in rows if r[1] == TRAPANI), "verso Trapani")


if __name__ == "__main__":
    main()
