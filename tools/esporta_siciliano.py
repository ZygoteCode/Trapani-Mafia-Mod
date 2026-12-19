"""Exports every Sicilian text of the mod for the review by speakers from Trapani (phase 17 [7]): the interface (lang/scn_it.json of every feature, with
the Italian and the English beside) and the lines of the dialogues (data/trapani_mafia/dialogue/*.json, with their certainty). One CSV, UTF-8 with BOM so
that spreadsheets open it with the accents right, and one column left empty for the reviewer's correction.

    python -P -E tools/esporta_siciliano.py            -> reports/revisione-siciliano.csv
"""
import csv
import glob
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "reports", "revisione-siciliano.csv")


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def rows():
    for scn in sorted(glob.glob(os.path.join(ROOT, "src", "features", "*", "*", "lang", "scn_it.json"))):
        folder = os.path.dirname(scn)
        feature = os.path.relpath(scn, os.path.join(ROOT, "src", "features")).split(os.sep)[0]
        it = load(os.path.join(folder, "it_it.json")) if os.path.exists(os.path.join(folder, "it_it.json")) else {}
        en = load(os.path.join(folder, "en_us.json")) if os.path.exists(os.path.join(folder, "en_us.json")) else {}
        for key, text in load(scn).items():
            yield ["interfaccia", feature, key, text, it.get(key, ""), en.get(key, ""), "", ""]
    for path in sorted(glob.glob(os.path.join(ROOT, "src", "features", "*", "main", "resources", "data", "trapani_mafia", "dialogue", "*.json"))):
        feature = os.path.relpath(path, os.path.join(ROOT, "src", "features")).split(os.sep)[0]
        data = load(path)
        for line in data.get("lines", []):
            yield ["dialogo", feature, line.get("id", ""), line.get("scn", ""), line.get("it", ""), line.get("en", ""), line.get("certainty", ""), ""]


if __name__ == "__main__":
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    n = 0
    with open(OUT, "w", encoding="utf-8-sig", newline="") as f:
        w = csv.writer(f, delimiter=";")
        w.writerow(["tipo", "feature", "chiave", "siciliano", "italiano", "inglese", "certezza", "correzione del revisore"])
        for r in rows():
            w.writerow(r)
            n += 1
    print(n, "righe in", OUT)
