#!/usr/bin/env python3
"""
How near the city that is generated is to the real one (phase 14 [TF-1, TF-15, TF-26]): the views from where some photographs with a free licence were taken, the heights of the monuments beside those the
laser has measured, what the data know. Without the game.

    python -P -E tools/fedelta.py                 builds the views, draws them, writes reports/fedelta and reports/fedelta-report.md
    python -P -E tools/fedelta.py --disegna       only draws them again (the blocks are those of the last time)

The photographs are not copied: the report has the link to each. What has changed since the last time is told by comparing each picture with the one that is already in reports/fedelta.
"""
import concurrent.futures
import datetime
import json
import math
import os
import subprocess
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_altezze  # noqa: E402
import citydata  # noqa: E402
import preview_citta  # noqa: E402

ROOT = build_altezze.ROOT
VIEWS = os.path.join(ROOT, "build", "fedelta", "viste.json")
OUT = os.path.join(ROOT, "reports", "fedelta")
AROUND, AT_ONCE = 72, 8
GROUND = ("grass_block", "dirt", "stone", "asfalto", "basol", "lastr", "ciottol", "selciato", "sand", "water", "path", "gravel", "cobble", "cordolo", "marciapiede")


def gradle(*tests, **env):
    cmd = [os.path.join(ROOT, "gradlew.bat" if os.name == "nt" else "gradlew"), "--offline", "test", "--rerun"]
    for t in tests:
        cmd += ["--tests", t]
    done = subprocess.run(cmd, cwd=ROOT, env={**os.environ, **env}, capture_output=True, text=True, encoding="utf-8", errors="replace")
    if done.returncode:
        raise SystemExit(done.stdout[-3000:])


def draw(v):
    out = os.path.join(ROOT, "build", "fedelta", v["id"] + ".png")
    done = subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "vista_" + v["id"], "%.2f" % v["x"], "%.2f" % v["y"], "%.2f" % v["z"], "%.1f" % v["yaw"], "%.1f" % v["pitch"], "giorno", out,
                           "960", "600"], cwd=ROOT, capture_output=True, text=True, encoding="utf-8", errors="replace")
    if done.returncode:
        return v["id"], None, done.stdout[-300:] + done.stderr[-300:]
    new, path = Image.open(out).convert("RGB"), os.path.join(OUT, v["id"] + ".jpg")
    moved = None
    if os.path.exists(path):  # how many of a hundred parts of the picture are not what they were
        a, b = (np.asarray(i.convert("L").resize((96, 60)), float) for i in (Image.open(path), new))
        moved = float((np.abs(a - b) > 14).mean() * 100)
    new.save(path, quality=86)
    return v["id"], moved, ""


def outlines():
    """The buildings with a model of their own: name, reference, rings."""
    return [(b["name"] or b["landmark"].replace("_", " ").capitalize(), b["osm"], [list(r) for r in b["shape"]]) for b in citydata.read()["buildings"] if b["landmark"] != "NONE"]


def box(rings, more):
    bx, bz, w, h = build_altezze.window(rings)
    return bx - more, bz - more, bx + w + more, bz + h + more


def monuments(ground):
    """How high the laser finds each of them and how high it is built: the middle of its roofs, and its top (all but the last half of a hundredth: a bird, an aerial)."""
    x0, z0, laser = build_altezze.read()
    rows = []
    for name, ref, rings in outlines():
        if str(ref) not in ground:
            continue  # the San Domenico of Erice, that has the name of the one of Trapani and is not built by hand
        bx, bz, w, h = build_altezze.window(rings)
        cut = build_altezze.mask(rings, bx, bz, w, h).astype(bool)
        here = laser[bz - z0:bz - z0 + h, bx - x0:bx - x0 + w][cut]
        here = here[here > 0]
        palette, arr, (ax, ay, az) = preview_citta.load("monumento_%d" % ref)
        air = np.array([p.split("[")[0] in ("minecraft:air", "minecraft:cave_air") for p in palette])
        solid = ~air[arr[:, bz - az:bz - az + h, bx - ax:bx - ax + w]]
        built = (solid.shape[0] - 1 - solid[::-1].argmax(0))[cut] - (ground[str(ref)] - ay)
        if len(here) > 12:
            rows.append((name, np.median(here), np.median(built), np.percentile(here, 99.5), np.percentile(built, 99.5)))
    return sorted(rows, key=lambda r: r[0])


def main(argv):
    os.makedirs(OUT, exist_ok=True)
    if "--disegna" not in argv:
        gradle("*VisteTest*", "*FedeltaTest*")
        views = json.load(open(VIEWS, encoding="utf-8"))
        boxes = ";".join("vista_%s:%d,%d,%d,%d" % (v["id"], v["x"] - AROUND, v["z"] - AROUND, v["x"] + AROUND, v["z"] + AROUND) for v in views)
        boxes += ";" + ";".join("monumento_%d:%d,%d,%d,%d" % (ref, *box(rings, 3)) for _, ref, rings in outlines())
        gradle("*CityPreviewTest.buildsTheStreets", TRAPANI_ANTEPRIMA=boxes)
    views = json.load(open(VIEWS, encoding="utf-8"))
    with concurrent.futures.ThreadPoolExecutor(AT_ONCE) as pool:
        done = {i: (moved, bad) for i, moved, bad in pool.map(draw, views)}
    numbers = json.load(open(os.path.join(ROOT, "build", "fedelta", "numeri.json"), encoding="utf-8"))
    rows = monuments(numbers["terra"])
    lines = ["# Quanto somiglia", "",
             "> Scritto da `tools/fedelta.py`: non modificare a mano. Le immagini sono fatte fuori dal gioco, con i blocchi che il generatore mette davvero; le foto non sono copiate, c'è solo il collegamento.", "",
             "Versione della città: **%d** (`Rifinitura.VERSIONE`), %s." % (numbers["versione"], datetime.date.today().isoformat()), "", "## Che cosa sanno i dati", "", "| Che cosa | Quanto |", "|---|---:|"]
    lines += ["| %s | %s |" % (k, v) for k, v in numbers["righe"]]
    lines += ["", "## I monumenti e il laser", "",
              "In metri sopra il terreno: la metà dei tetti e la cima, come le ha misurate il volo laser del Ministero dell'Ambiente e come sono costruite. Un blocco è un metro: più vicino di così non si va.",
              "", "| Monumento | Tetti, laser | Tetti, qui | Cima, laser | Cima, qui |", "|---|---:|---:|---:|---:|"]
    lines += ["| %s | %.1f | %.0f | %.1f | %.0f |" % r for r in rows]
    lines += ["", "## Dagli stessi punti delle fotografie", "", "| Dove | La foto | Cambiato dall'ultima volta |", "|---|---|---:|"]
    for v in views:
        moved, bad = done[v["id"]]
        lines.append("| [%s](fedelta/%s.jpg) | [Wikimedia Commons](%s) | %s |" % (v["nome"], v["id"], v["link"], "non disegnato: " + bad.replace("\n", " ")[:80] if bad else "nuova" if moved is None else "%.0f%%" % moved))
    with open(os.path.join(ROOT, "reports", "fedelta-report.md"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
    print("\n".join("%-40s tetti %5.1f %3.0f   cima %5.1f %3.0f" % (r[0][:40], *r[1:]) for r in rows))
    print(len(views), "views;", sum(1 for m, b in done.values() if b), "not drawn")


if __name__ == "__main__":
    main(sys.argv[1:])
