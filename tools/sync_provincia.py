"""The comuni of the province one can travel to (phase 12): reads the pages of the studies (memoria/provincia_*.json), writes the table of the trips in
Provincia.java between TRIPS-BEGIN and TRIPS-END, and paints the postcard of each comune with gen_cartoline.paese (picture, inventory icon, item model).

Left out of the table: the comuni inside the map (one walks there), the Egadi (the hydrofoils of Gite) and the places that already have a trip of their own
and a postcard (Marsala by train, Custonaci at Christmas).

    python -P -E tools/sync_provincia.py
"""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_cartoline as gc  # noqa: E402

ROOT = gc.ROOT
PAGES = os.path.join(ROOT, "src", "features", "memoria", "client", "resources", "assets", "trapani_mafia", "memoria")
JAVA = os.path.join(ROOT, "src", "features", "viaggi", "main", "java", "it", "trapanimafia", "viaggi", "Provincia.java")
INSIDE = {"trapani", "erice", "valderice", "paceco", "misiliscemi"}
OWN_TRIP = {"marsala", "custonaci", "favignana"}
COASTAL = {"san_vito_lo_capo", "petrosino", "mazara_del_vallo", "campobello_di_mazara", "castelvetrano", "pantelleria", "castellammare_del_golfo"}
SIGNS = {"calatafimi_segesta": "segesta", "gibellina": "cretto", "castelvetrano": "selinunte", "pantelleria": "dammusi",
         "salemi": "castello", "partanna": "castello", "alcamo": "castello", "poggioreale": "ruderi", "salaparuta": "ruderi"}


def trips():
    out = []
    for name in sorted(os.listdir(PAGES)):
        if name.startswith("provincia_") and name.endswith(".json"):
            with open(os.path.join(PAGES, name), encoding="utf-8") as f:
                for c in json.load(f)["comuni"]:
                    if c["id"] in INSIDE or c["id"] in OWN_TRIP or c["travel"] not in ("bus", "train", "ferry"):
                        continue
                    out.append((c["id"], c["name"], c["travel"], int(c["minutes"])))
    ids = [t[0] for t in out]
    assert len(ids) == len(set(ids)), "ids repeated across the pages"
    return out


def java(table):
    with open(JAVA, encoding="utf-8") as f:
        src = f.read()
    lines = ",\n".join('\t\t\tMap.entry("%s", new Meta("%s", "%s", %d))' % (i, n.replace('"', '\\"'), t, m) for i, n, t, m in table)
    new = re.sub(r"(// TRIPS-BEGIN\n).*?(\t\t\t// TRIPS-END)", lambda mo: mo.group(1) + lines + "\n" + mo.group(2), src, flags=re.S)
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write(new)


def cards(table):
    for n, (i, name, travel, minutes) in enumerate(table):
        card = gc.paese(name, i in COASTAL, SIGNS.get(i), 7001 + n * 37)
        card.save(os.path.join(gc.GUI, i + ".png"))
        gc.icon(card, n).save(os.path.join(gc.ITEMS, "cartolina_" + i + ".png"))
        with open(os.path.join(gc.MODELS, "cartolina_" + i + ".json"), "w", encoding="utf-8", newline="\n") as f:
            f.write('{"parent": "minecraft:item/generated", "textures": {"layer0": "trapani_mafia:item/cartolina_%s"}}\n' % i)
        with open(os.path.join(gc.ASSETS, "items", "cartolina_" + i + ".json"), "w", encoding="utf-8", newline="\n") as f:
            f.write('{\n  "model": {\n    "type": "minecraft:model",\n    "model": "trapani_mafia:item/cartolina_%s"\n  }\n}\n' % i)


if __name__ == "__main__":
    table = trips()
    java(table)
    cards(table)
    for t in table:
        print(*t)
