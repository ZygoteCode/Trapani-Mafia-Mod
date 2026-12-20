"""Exports every Sicilian text of the mod for the review by speakers from Trapani (phase 17 [7]): the interface (lang/scn_it.json of every feature, with
the Italian and the English beside) and the lines of the dialogues (data/trapani_mafia/dialogue/*.json, with their certainty). One CSV, UTF-8 with BOM so
that spreadsheets open it with the accents right, and one column left empty for the reviewer's correction.

    python -P -E tools/esporta_siciliano.py            -> reports/revisione-siciliano.csv
                                                        -> reports/revisione-siciliano-minecraft.csv (not committed)

The Sicilian of Minecraft's own texts (assets/minecraft/lang/scn_it.json in core, phase 17) goes in a second CSV with Minecraft's Italian and English
read from the game files of the local Loom cache: those texts belong to Mojang, so that CSV stays out of git (.gitignore). Words the translation itself
marked as attempts are flagged «dubbio» in the certainty column.
"""
import csv
import glob
import json
import os
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "reports", "revisione-siciliano.csv")
OUT_MC = os.path.join(ROOT, "reports", "revisione-siciliano-minecraft.csv")
VANILLA_SCN = os.path.join(ROOT, "src", "features", "core", "client", "resources", "assets", "minecraft", "lang", "scn_it.json")
# the attempts of the translation, to be checked first by a speaker from Trapani
DOUBTS = ("viddanu", "cirasaru", "Scaluna", "dumanna", "Erranti", "Ossiccu", "Paludusu", "Brinatu", "Spartutu", "arrivisciat", "Sant'Andria", "cugnu", "Incursura",
          "gurgugghìa", "scrùscia", "cìgula", "stizzìa", "Limuncuccu", "Cirinu", "Gattareddu", "Pudditru")
HEADER = ["tipo", "feature", "chiave", "siciliano", "italiano", "inglese", "certezza", "correzione del revisore"]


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


def vanilla(code):
    """Minecraft's own texts in a language, from the local game files (Loom cache); empty if they are not there."""
    if code == "en_us":
        for jar in glob.glob(os.path.join(ROOT, ".gradle", "loom-cache", "minecraftMaven", "net", "minecraft", "minecraft-clientOnly-*", "*", "*.jar")):
            with zipfile.ZipFile(jar) as z:
                if "assets/minecraft/lang/en_us.json" in z.namelist():
                    return json.loads(z.read("assets/minecraft/lang/en_us.json").decode("utf-8"))
        return {}
    assets = os.path.join(os.path.expanduser("~"), ".gradle", "caches", "fabric-loom", "assets")
    for index in sorted(glob.glob(os.path.join(assets, "indexes", "*.json")), reverse=True):
        entry = load(index).get("objects", {}).get("minecraft/lang/" + code + ".json")
        if entry:
            path = os.path.join(assets, "objects", entry["hash"][:2], entry["hash"])
            if os.path.exists(path):
                return load(path)
    return {}


def minecraft_rows():
    if not os.path.exists(VANILLA_SCN):
        return
    it, en = vanilla("it_it"), vanilla("en_us")
    for key, text in load(VANILLA_SCN).items():
        yield ["minecraft", "core", key, text, it.get(key, ""), en.get(key, ""), "dubbio" if any(d in text for d in DOUBTS) else "", ""]


def write(path, source):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    n = 0
    with open(path, "w", encoding="utf-8-sig", newline="") as f:
        w = csv.writer(f, delimiter=";")
        w.writerow(HEADER)
        for r in source:
            w.writerow(r)
            n += 1
    print(n, "righe in", path)


if __name__ == "__main__":
    write(OUT, rows())
    write(OUT_MC, minecraft_rows())
