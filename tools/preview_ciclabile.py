#!/usr/bin/env python3
"""
Via Fardella before and after the council votes the cycle lane, without the game (phase 19 [UL-46]): the same spot of the avenue, two lanes of cars today; with the
plan one lane for the cars and the red one for the bicycles beside the stalls, with the people of the town riding it. The avenue is the one CityPreviewTest wrote
(build/anteprime-citta/fardella_prima, and fardella_pista with TRAPANI_CICLABILE); cars, bicycles and people are the Blockbench projects.

    python -P -E tools/preview_ciclabile.py          reports/mobilita: ciclabile-fardella.png and its postcard
"""
import json
import math
import os
import random
import subprocess
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import citydata  # noqa: E402
import gen_aspetti  # noqa: E402
import preview_citta  # noqa: E402
from preview_traslochi import citizen  # noqa: E402
import preview_traslochi  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-mobilita")
REPORT = os.path.join(ROOT, "reports", "mobilita")
STREET = "Via Giovanbattista Fardella"
AT = 697.0  # where along the avenue (x)


def axis(east):
    """The carriageway towards the sea of the east or of the west at x = AT: a point of its axis, the way its cars go, half its width."""
    for r in citydata.read()["roads"]:
        if r.get("name") == STREET:
            for a, b in zip(r["line"], r["line"][1:]):
                if min(a[0], b[0]) <= AT <= max(a[0], b[0]) and (b[0] > a[0]) == east:
                    n = math.hypot(b[0] - a[0], b[1] - a[1])
                    ux, uz = (b[0] - a[0]) / n, (b[1] - a[1]) / n
                    return (AT, a[1] + (b[1] - a[1]) * (AT - a[0]) / (b[0] - a[0])), (ux, uz), r["width"] / 2
    raise SystemExit("no carriageway there")


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    palette, arr, (x0, y0, z0) = preview_citta.load("fardella_prima")
    names = [s.split("[")[0] for s in palette]
    skip = [n for n in range(len(names)) if any(k in names[n] for k in ("air", "riga_", "striscia_", "foglie", "leaves", "tronco", "lampione"))]

    def ground(x, z):
        col = arr[:, math.floor(z) - z0, math.floor(x) - x0]
        for y in range(min(len(col) - 1, 8), 0, -1):
            if col[y] not in skip:
                low = "asfalto" in names[col[y]] or "low" in palette[col[y]]
                return y0 + y + (0.875 if low else 1.0)
        return 64.0

    def place(side, along, right):
        (px, pz), (ux, uz), _ = side
        x, z = px + ux * along - uz * right, pz + uz * along + ux * right
        return [x, ground(x, z), z]

    east, west = axis(True), axis(False)
    yaw = lambda side: math.degrees(math.atan2(-side[1][0], side[1][1]))  # noqa: E731
    half = east[2]

    def car(kind, k, side, along, right, hide=("taxi_sign", "scuola", "istruttore")):
        return {"model": "veicoli/" + kind, "texture": "%s_%d" % (kind, k), "hide": list(hide), "at": place(side, along, right), "yaw": yaw(side)}

    parked = [car("utilitaria", k % 4, east, a, half - 1.0) for k, a in enumerate((6.5, 12.0, 23.0, 28.5, 34.0))] + [car("utilitaria", (k + 1) % 4, west, a, half - 1.0) for k, a in enumerate((-22.0, -11.0, 4.0))]
    people = lambda: [  # noqa: E731
        citizen(random.Random(311), index, 0, True, "a", "m", None, poses=[["telefono", 0.4]], at=place(east, 8.0, half + 1.1), yaw=yaw(east)),
        citizen(random.Random(312), index, 1, False, "e", "m", None, poses=[["mani_dietro", 0.5]], at=place(east, 14.0, half + 1.2), yaw=yaw(east) + 100),
    ]
    today = parked + people() + [car("utilitaria", 1, east, 2.5, 0.8), car("utilitaria", 3, east, 12.0, 0.9), car("utilitaria", 0, east, 6.5, -2.6), car("utilitaria", 2, east, 21.0, -2.7), car("motorino", 1, east, 18.0, 1.2, ()),
                                 car("utilitaria", 2, west, 2.0, 0.8), car("utilitaria", 0, west, -14.0, -2.6)]
    lane = half - 3.0
    bikes = [{"model": "veicoli/bici", "texture": "bici_%d" % k, "at": place(side, a, lane), "yaw": yaw(side)} for k, side, a in ((1, east, 4.5), (2, east, 11.5), (3, east, 21.0), (1, west, -9.0))]
    then = parked + people() + bikes + [car("utilitaria", 0, east, 7.0, -1.9), car("utilitaria", 2, east, 22.0, -1.9), car("utilitaria", 2, west, 2.0, -1.9)]
    shots = []
    for name, source, figures in (("prima", "fardella_prima", today), ("dopo", "fardella_pista", then)):
        spec = os.path.join(OUT, "ciclabile-%s.json" % name)
        with open(spec, "w", encoding="utf-8") as f:
            json.dump(figures, f, indent=1)
        shot = os.path.join(OUT, "ciclabile-%s.png" % name)
        cam = place(east, -6.5, half - 0.2)
        shots.append((name, shot, subprocess.Popen([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), source, "%.2f" % cam[0], "%.2f" % (cam[1] + 2.9), "%.2f" % cam[2], "%.1f" % (yaw(east) - 21), "15",
                                                   "giorno", shot, "1280", "720", "figure=" + spec])))
    for _, _, p in shots:
        if p.wait():
            raise SystemExit("the picture was not drawn")
    both = Image.new("RGB", (1280, 1452), "#F7F4EC")
    d = ImageDraw.Draw(both)
    font = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 26)
    for k, (name, shot, _) in enumerate(shots):
        both.paste(Image.open(shot).convert("RGB"), (0, k * 732))
        text = "Oggi: due corsie di auto" if name == "prima" else "Con il piano: una corsia per le auto, una per le bici"
        w = d.textlength(text, font=font)
        d.rounded_rectangle((20, k * 732 + 20, 48 + w, k * 732 + 66), 8, fill=(247, 244, 236))
        d.text((34, k * 732 + 24), text, fill="#20242B", font=font)
    out = os.path.join(REPORT, "ciclabile-fardella.png")
    both.save(out)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shots[1][1], os.path.join(REPORT, "cartolina-ciclabile.png"), "Saluti da Trapani", "In bici in via Fardella"], check=True)
    print(out)


if __name__ == "__main__":
    main()
