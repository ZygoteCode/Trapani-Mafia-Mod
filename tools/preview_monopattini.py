#!/usr/bin/env python3
"""
A stall of the electric scooters «Monopattini Zefiro» on Via Fardella, without the game (phase 19 [UL-25]): on the pavement the sign and the scooters in a row, a girl
who takes one with the phone; on the red lane of the traffic plan somebody goes by on theirs, the helmet on, behind a bicycle. The avenue is the one
CityPreviewTest wrote with the cycle lane (build/anteprime-citta/fardella_monopattini); the sign goes into a copy of it, scooters, cars and people are the
Blockbench projects.

    python -P -E tools/preview_monopattini.py          reports/bici: monopattini-fardella.png and its postcard
"""
import gzip
import json
import math
import os
import random
import shutil
import struct
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402
import preview_citta  # noqa: E402
from preview_traslochi import citizen  # noqa: E402
import preview_traslochi  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-bici")
REPORT = os.path.join(ROOT, "reports", "bici")
SOURCE, COPY = "fardella_monopattini", "fardella_stallo"
# the stall as MonopattinoNoleggioTest says it: where, the way of the street, the way to the carriageway
X, Z, STREET = 981.0, -159.0, (0.993, -0.116)
OUTWARD = (-0.12, -0.99)
HALF = 4.65


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    names = [s.split("[")[0] for s in palette]

    def ground(x, z):
        col = arr[:, math.floor(z) - z0, math.floor(x) - x0]
        for y in range(8, 0, -1):
            n = names[col[y]]
            if not any(k in n for k in ("air", "riga_", "striscia_", "pista_", "simbolo_", "foglie", "leaves", "tronco", "lampione", "stallo")):
                return y0 + y + (0.875 if "asfalto" in n else 1.0)
        return y0 + 4.0

    def at(along, out):
        x, z = X + STREET[0] * along + OUTWARD[0] * out, Z + STREET[1] * along + OUTWARD[1] * out
        return [x, ground(x, z), z]
    sign = at(0, 0)
    for part in (0, 1):
        state = "trapani_mafia:stallo_monopattini[facing=north,part=%d]" % part
        palette.append(state)
        arr[int(sign[1]) + part - y0, math.floor(sign[2]) - z0, math.floor(sign[0]) - x0] = len(palette) - 1
    h, d, w = arr.shape
    src = preview_citta.SRC
    with open(os.path.join(src, COPY + ".blocchi.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(palette) + "\n")
    with gzip.open(os.path.join(src, COPY + ".bin.gz"), "wb") as f:
        f.write(struct.pack(">6i", x0, y0, z0, w, h, d) + arr.astype(">i2").tobytes())
    for ending in (".scritte.json", ".vetrine.json"):
        if os.path.exists(os.path.join(src, SOURCE + ending)):
            shutil.copyfile(os.path.join(src, SOURCE + ending), os.path.join(src, COPY + ending))
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    out_yaw = math.degrees(math.atan2(-OUTWARD[0], OUTWARD[1]))
    east = math.degrees(math.atan2(-STREET[0], STREET[1]))
    # the axis of the carriageway is 1.3 and half of it away from the row; the lane a metre and more to the right of the axis
    axis = 1.3 + HALF
    lane = axis - (HALF - 3.0)
    figures = [{"model": "veicoli/monopattino", "texture": "monopattino_0", "hide": ["driver"], "at": at(1.1 + 0.9 * k, 0), "yaw": out_yaw + (k - 1) * 9} for k in range(3)] + [
        {"model": "veicoli/monopattino", "texture": "monopattino_3", "at": at(2.6, lane), "yaw": east},
        {"model": "veicoli/bici", "texture": "bici_1", "at": at(9.5, lane), "yaw": east},
        {"model": "veicoli/utilitaria", "texture": "utilitaria_2", "hide": ["taxi_sign", "scuola", "istruttore"], "at": at(4.0, axis + 1.9), "yaw": east},
        {"model": "veicoli/utilitaria", "texture": "utilitaria_0", "hide": ["taxi_sign", "scuola", "istruttore"], "at": at(15.0, axis + 1.9), "yaw": east},
        citizen(random.Random(712), index, 0, True, "a", "m", None, poses=[["telefono", 0.5]], at=at(4.6, -0.3), yaw=east + 90),
    ]
    spec = os.path.join(OUT, "monopattini-figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "monopattini-fardella.png")
    cam = at(-2.6, 3.0)
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "%.2f" % cam[0], "%.2f" % (cam[1] + 2.3), "%.2f" % cam[2], "%.1f" % (east + 14), "12", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, os.path.join(REPORT, "cartolina-monopattini.png"), "Saluti da Trapani", "In monopattino, col casco"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
