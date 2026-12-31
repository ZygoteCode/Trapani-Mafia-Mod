"""Il rapporto dei test di una versione, scritto dai risultati veri e non a mano (fase 33).

    python -X utf8 tools/rapporto.py --xml build/test-results/test [altre cartelle ...] --log run/autotest-city/logs/latest.log [altri registri, dal più vecchio] --mancanti "Server dedicato: ..."

Legge i file XML di JUnit (una cartella o più, se la batteria è stata divisa) e i registri del gioco acceso con lo scenario: di ogni parte conta l'ultima volta che è stata fatta. Scrive reports/test-report.md.
"""
import argparse
import datetime
import glob
import os
import re
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
AREE = {
    "arredi": "arredi, avvio della mod, tutto quello che si monta in strada", "armi": "caccia regolata e tiro a segno", "civic": "Comune, strade, servizi", "client": "strumenti del client", "core": "calendario, regole, contenuti, salvataggi",
    "dialogue": "dialoghi in tre lingue", "economy": "soldi", "events": "eventi, storie, porto, parrocchie", "factions": "organizzazioni inventate", "food": "cucina", "forze": "forze armate e servizio civile", "importer": "importazione dei dati",
    "investigation": "indagini", "justice": "processi", "missions": "incarichi", "ombre": "dipendenze: storie e servizi", "personaggi": "personaggi", "phone": "telefono", "provincia": "provincia, pompieri, campagna, politica",
    "quotidiano": "sportelli, sport, meteo", "racket": "antiracket", "realestate": "case e lavori in casa", "residents": "abitanti", "sanita": "ospedali e 118", "silvestro": "notte di San Silvestro", "usi": "le cose che si usano",
    "vehicles": "veicoli", "viaggi": "treno, aliscafo, funivia", "world": "la città, la provincia, i monumenti",
}


def junit(folders):
    out = {}
    for folder in folders:
        for path in glob.glob(os.path.join(folder, "*.xml")):
            suite = ET.parse(path).getroot()
            name = suite.get("name")
            area = (re.match(r"it\.trapanimafia\.(\w+)", name) or [None, "altro"])[1]
            out[name] = (area, int(suite.get("tests")), int(suite.get("failures")) + int(suite.get("errors")), int(suite.get("skipped")), float(suite.get("time").replace(",", "")))
    return out


def game(logs):
    """For every part of the scenario: checks that went well, checks that failed (with their words), seconds, when."""
    parts, now = {}, None
    for path in logs:
        with open(path, encoding="utf-8", errors="replace") as f:
            for line in f:
                m = re.match(r"\[(\d\d:\d\d):\d\d\].*\[TRAPANI-AUTOTEST\] (.*)", line)
                if not m:
                    continue
                at, said = m.groups()
                begins, ends = re.match(r"PART (\w+): (\d+) steps", said), re.match(r"PART (\w+) done in (\d+) s, (\d+) failed", said)
                if begins:
                    now = {"passi": int(begins[2]), "bene": 0, "male": [], "ora": at, "secondi": None}
                    current = begins[1]
                elif ends and now is not None:
                    now["secondi"] = int(ends[2])
                    parts[current] = now
                    now = None
                elif now is not None and said.startswith("OK "):
                    now["bene"] += 1
                elif now is not None and said.startswith("FAIL "):
                    now["male"].append(said[5:].strip())
    return parts


def prop(name):
    with open(os.path.join(ROOT, "gradle.properties"), encoding="utf-8") as f:
        return re.search(r"^%s\s*=\s*(.+)$" % re.escape(name), f.read(), re.M)[1].strip()


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--xml", nargs="+", default=[os.path.join(ROOT, "build", "test-results", "test")])
    p.add_argument("--log", nargs="*", default=[])
    p.add_argument("--mancanti", nargs="*", default=[], help="Che cosa: perché")
    p.add_argument("--misure", nargs="*", default=[], help="Che cosa: quanto")
    p.add_argument("--out", default=os.path.join(ROOT, "reports", "test-report.md"))
    a = p.parse_args()
    tests, parts = junit(a.xml), game(a.log)
    n, bad, skipped = (sum(t[k] for t in tests.values()) for k in (1, 2, 3))
    good, wrong = sum(x["bene"] for x in parts.values()), sum(len(x["male"]) for x in parts.values())
    lines = ["# Report dei test — v" + prop("mod_version"), "",
             "Data: %s · Minecraft %s, Fabric Loader %s, Fabric API %s, Java 25, Windows 11. Scritto da `tools/rapporto.py` dai risultati veri. I report delle versioni precedenti sono in [archivio](archivio)."
             % (datetime.date.today().isoformat(), prop("minecraft_version"), prop("loader_version"), prop("fabric_api_version") if "fabric_api_version" in open(os.path.join(ROOT, "gradle.properties"), encoding="utf-8").read() else ""), "",
             "## Riepilogo", "", "| Livello | Esito | Dettagli |", "|---|---|---|",
             "| Test JUnit | %s %d/%d | %d classi, %d falliti, %d saltati%s |" % ("✅" if not bad else "❌", n - bad - skipped, n, len(tests), bad, skipped,
                                                                                 " (" + ", ".join("`%s`" % k.split(".")[-1] for k, t in sorted(tests.items()) if t[3]) + ": si accendono a richiesta)" if skipped else "")]
    if parts:
        lines.append("| Scenario nel gioco vero | %s %d controlli, %d falliti | %d parti, %d minuti di gioco |" % ("✅" if not wrong else "🟡", good + wrong, wrong, len(parts), sum(x["secondi"] for x in parts.values()) // 60))
    lines += ["| %s | ⏳ non eseguito | %s |" % tuple(x.strip() for x in m.split(":", 1)) for m in a.mancanti]
    if a.misure:
        lines += ["", "## Misure", "", "| Che cosa | Quanto |", "|---|---|"] + ["| %s | %s |" % tuple(x.strip() for x in m.split(":", 1)) for m in a.misure]
    if parts:
        lines += ["", "## Nel gioco, parte per parte", "", "Di ogni parte dello scenario, l'ultima volta che è stata fatta su questa versione.", "", "| Parte | Controlli riusciti | Falliti | Durata |", "|---|---|---|---|"]
        for name, x in sorted(parts.items()):
            lines.append("| %s | %d | %s | %d s |" % (name, x["bene"], "0" if not x["male"] else "%d: %s" % (len(x["male"]), "; ".join(w[:160] for w in x["male"][:4]).replace("|", "/")), x["secondi"]))
    lines += ["", "## Test JUnit, area per area", "", "Che cosa controlla ogni classe sta in [docs/TESTING.md](../docs/TESTING.md).", "", "| Area | Che cosa | Classi | Test | Falliti |", "|---|---|---|---|---|"]
    for area in sorted({t[0] for t in tests.values()}):
        own = [t for t in tests.values() if t[0] == area]
        lines.append("| %s | %s | %d | %d | %d |" % (area, AREE.get(area, ""), len(own), sum(t[1] for t in own), sum(t[2] for t in own)))
    failed = sorted(k for k, t in tests.items() if t[2])
    if failed:
        lines += ["", "Classi con test falliti: " + ", ".join("`%s`" % k.split(".")[-1] for k in failed) + "."]
    with open(a.out, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
    print("rapporto: %d test, %d falliti, %d saltati; %d parti nel gioco, %d controlli, %d falliti -> %s" % (n, bad, skipped, len(parts), good + wrong, wrong, os.path.relpath(a.out, ROOT)))


if __name__ == "__main__":
    main()
