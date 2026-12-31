"""Il rapporto di costruzione di una versione, scritto da quello che c'è davvero in build/libs (fase 33).

    ./gradlew.bat build
    python -X utf8 tools/rapporto_build.py

Dice le versioni, quanto pesano i file, che cosa c'è dentro. Scrive reports/build-report.md.
"""
import datetime
import glob
import json
import os
import re
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def prop(name):
    with open(os.path.join(ROOT, "gradle.properties"), encoding="utf-8") as f:
        m = re.search(r"^%s\s*=\s*(.+)$" % re.escape(name), f.read(), re.M)
    return m[1].strip() if m else "?"


def thousands(n):
    return f"{n:,}".replace(",", ".")


def inside(jar):
    """How many files and classes there are in a jar, the names of words per language, the entrypoints."""
    with zipfile.ZipFile(jar) as z:
        names = [n for n in z.namelist() if not n.endswith("/")]
        words = {}
        for n in names:
            m = re.match(r"assets/trapani_mafia\w*/lang/(\w+)\.json$", n)
            if m:
                words[m[1]] = words.get(m[1], 0) + len(json.loads(z.read(n)))
        mod = json.loads(z.read("fabric.mod.json")) if "fabric.mod.json" in names else {}
    points = {k: len(v) for k, v in mod.get("entrypoints", {}).items()}
    return len(names), sum(n.endswith(".class") for n in names), words, points, mod.get("version", "?")


def main():
    version = prop("mod_version")
    with open(os.path.join(ROOT, "gradle", "wrapper", "gradle-wrapper.properties"), encoding="utf-8") as f:
        gradle = re.search(r"gradle-([\d.]+)-", f.read())[1]
    jars = sorted(j for j in glob.glob(os.path.join(ROOT, "build", "libs", "*.jar")) if version in os.path.basename(j))
    if not jars:
        raise SystemExit("in build/libs non c'è niente della versione " + version)
    lines = ["# Report di build — v" + version, "",
             "Data: %s · Windows 11 · Gradle %s, compilazione con la toolchain **Java 25**. Scritto da `tools/rapporto_build.py` guardando i file. I report precedenti sono in [archivio](archivio/)."
             % (datetime.date.today().isoformat(), gradle), "", "## Versioni", "",
             "Minecraft %s · Fabric Loader %s · Fabric API %s · Gradle %s." % (prop("minecraft_version"), prop("loader_version"), prop("fabric_api_version") if prop("fabric_api_version") != "?" else prop("fabric_version"), gradle),
             "", "## I file", "", "| File | Dimensione | Dentro |", "|---|---|---|"]
    for j in jars:
        n, classes, words, points, _ = inside(j)
        said = "%s file, %s classi" % (thousands(n), thousands(classes)) if classes else "%s file" % thousands(n)
        lines.append("| `%s` | %s byte | %s |" % (os.path.basename(j), thousands(os.path.getsize(j)), said))
        if classes and words and "ombre" not in os.path.basename(j):
            main_words, main_points = words, points
    lines += ["", "Parole della mod per lingua: " + ", ".join("%s %s" % (k, thousands(v)) for k, v in sorted(main_words.items())) + ". Punti d'ingresso: " + ", ".join("%d %s" % (v, k) for k, v in main_points.items()) + ".",
              "", "## Non verificato", "", "- Avvio su **server dedicato** (serve l'EULA di Minecraft accettata dal proprietario) e più persone insieme.", ""]
    with open(os.path.join(ROOT, "reports", "build-report.md"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines))
    print("\n".join(lines))


if __name__ == "__main__":
    main()
