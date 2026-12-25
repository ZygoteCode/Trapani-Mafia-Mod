#!/usr/bin/env python3
"""
The doors that open on a yard nobody can come into (phase 14 [NC-9, NC-10]): AccessibilitaTest with TRAPANI_PORTE=tutte has walked to each of them; here its answers become the data of the mod.

    python tools/gen_porte.py        reads build/fedelta/porte_spostate.json, build/fedelta/varchi.txt and reports/accessibilita/porte-non-raggiunte.csv, adds to
                                     city/porte.json   the doors that move to a side of the same house that gives on a street, and those that are walled up: the rooms of a yard, not a home
                                     city/cancelli.json   the gates of the walls that had none

It adds to what is there: after it, the next walk finds what is left. For the province: python tools/gen_porte.py porte-provincia [folder of build/fedelta]
"""
import csv
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CITY = os.path.join(ROOT, "src", "features", "world", "main", "resources", "data", "trapani_mafia", "city")


# the great doors of the palaces whose portal is known (CityChunkBuilder.portali): in the middle of the front, where two columns of the wall are in line; building, lot, where the data had them, where they are
PALAZZI = [[-19971657, 0, 6, -56, 1, -53], [-20289569, 2, -98, -4, -97, -4], [-20289569, 3, -106, 0, -105, 0]]


def main(argv):
    report = argv[0] if argv else "porte"
    found = argv[1] if len(argv) > 1 else os.path.join(ROOT, "build", "fedelta")
    path = os.path.join(CITY, "porte.json")
    old = json.load(open(path, encoding="utf-8")) if os.path.exists(path) else {"spostate": [], "tolte": []}
    moved = {(v[0], v[1]): v for v in old["spostate"]}
    walled = {tuple(map(int, k.split("/"))) for v in old["tolte"] for k in ([v] if isinstance(v, str) else ["%d/%d" % tuple(v)]) for k in k.split()}
    for v in json.load(open(os.path.join(found, "porte_spostate.json"), encoding="utf-8")):
        key = (v[0], v[1])
        moved[key] = v if key not in moved else moved[key][:4] + v[4:]  # moved twice: from where the data had it
    moved.update({(v[0], v[1]): v for v in PALAZZI})
    gates = [tuple(map(int, l.split(","))) for l in open(os.path.join(found, "varchi.txt"), encoding="utf-8").read().split()]
    yards = json.load(open(os.path.join(found, "nei_cortili.json"), encoding="utf-8")) if os.path.exists(os.path.join(found, "nei_cortili.json")) else []
    open_soon = {tuple(v) for v in yards}
    with open(os.path.join(ROOT, "reports", "accessibilita", report + "-non-raggiunte.csv"), encoding="utf-8") as f:
        for kind, what, *_ in list(csv.reader(f))[1:]:
            if kind == "casa":
                ref, lot = map(int, what.split("/"))
                if (ref, lot) not in moved and (ref, lot) not in open_soon:
                    walled.add((ref, lot))
    rows = lambda l: "[\n" + ",\n".join("\t\t" + json.dumps(list(v)) for v in sorted(l)) + "\n\t]"  # noqa: E731
    names = ["%d/%d" % v for v in sorted(walled)]
    few = "[\n" + ",\n".join('\t\t"%s"' % " ".join(names[k:k + 10]) for k in range(0, len(names), 10)) + "\n\t]"
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write('{\n\t"_": "Scritto da tools/gen_porte.py con quello che trova AccessibilitaTest: le porte che davano su un cortile chiuso, spostate sul lato della strada (edificio, lotto, porta di prima, porta di adesso), e quelle murate (edificio, lotto). Edifici di OpenStreetMap (ODbL) e della carta tecnica della Regione Siciliana (CC BY 4.0)",\n'
                '\t"spostate": %s,\n\t"tolte": %s\n}\n' % (rows(moved.values()), few))
    path = os.path.join(CITY, "cancelli.json")
    d = json.load(open(path, encoding="utf-8"))
    known = {(v[0], v[1]) for v in d["cancelli"]}
    more = [[x + 0.5, z + 0.5, "cancello"] for x, z in gates if (x + 0.5, z + 0.5) not in known]
    d["cancelli"] = sorted(d["cancelli"] + more)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write('{\n\t"_": %s,\n\t"cancelli": %s,\n\t"ingressi": %s\n}\n' % (json.dumps(d["_"].split("; quelli")[0] + "; quelli con le coordinate a mezzo blocco li ha trovati AccessibilitaTest nei muri che chiudevano un cortile", ensure_ascii=False), rows_text(d["cancelli"]), rows_text(d["ingressi"])))
    print(len(moved), "doors moved,", len(walled), "walled up,", len(more), "new gates")


def rows_text(l):
    return "[\n" + ",\n".join("\t\t" + json.dumps(v, ensure_ascii=False) for v in l) + "\n\t]"


if __name__ == "__main__":
    main(sys.argv[1:])
