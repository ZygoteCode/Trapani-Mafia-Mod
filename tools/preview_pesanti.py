#!/usr/bin/env python3
"""
The way of the heavy vehicles along the port, without the game (phase 19 [UL-27]): on Via Ammiraglio Staiti a lorry goes to the evening ferry under the blue sign
with the arrow, another comes the other way; at the mouth of a street of the old town the red sign says no lorries. The street is the one CityPreviewTest wrote
(build/anteprime-citta/staiti_camion with TRAPANI_ORA=8:16.5); the signs go into a copy of it where Pesanti has them; lorries and people are the Blockbench
projects.

    python -P -E tools/preview_pesanti.py          reports/porto: pesanti-staiti.png and its postcard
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
OUT = os.path.join(ROOT, "build", "anteprime-pesanti")
REPORT = os.path.join(ROOT, "reports", "porto")
SOURCE, COPY = "staiti_camion", "staiti_camion_cartelli"


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    with open(os.path.join(OUT, "via.json"), encoding="utf-8") as f:
        signs = json.load(f)["cartelli"]
    palette, arr, (x0, y0, z0) = preview_citta.load(SOURCE)
    arr = arr.copy()
    names = [s.split("[")[0] for s in palette]

    def ground(x, z):
        col = arr[:, math.floor(z) - z0, math.floor(x) - x0]
        for y in range(9, 0, -1):
            n = names[col[y]] if col[y] < len(names) else "cartello"
            if not any(k in n for k in ("air", "riga_", "striscia_", "cartello", "foglie", "leaves", "palma", "lampione")):
                return y0 + y + (0.875 if "asfalto" in n else 1.0)
        return y0 + 4.0
    h, d, w = arr.shape
    placed = []
    for x, z, dx, dz, verso in signs:
        if not (x0 + 8 < x < x0 + w - 8 and z0 + 8 < z < z0 + d - 8):
            continue
        half = 3.2 if verso == "DIVIETO" else 3.7
        facing = ("west" if dx < 0 else "east") if abs(dx) > abs(dz) else ("north" if dz < 0 else "south")
        facing = {"west": "east", "east": "west", "north": "south", "south": "north"}[facing]  # it looks at who comes
        name = "cartello_divieto_camion" if verso == "DIVIETO" else "cartello_porto_" + verso.lower()
        for off, step in ((0.6, 0), (0.6, -1.5), (0.6, 1.5), (1.4, 0), (1.4, 3), (1.4, -3)):
            px, pz = x + dx * step - dz * (half + off), z + dz * step + dx * (half + off)
            y = int(ground(px, pz))
            col = arr[y - y0:y - y0 + 3, math.floor(pz) - z0, math.floor(px) - x0]
            if all("air" in names[c] for c in col):
                for part in range(3):
                    palette.append("trapani_mafia:%s[facing=%s,part=%d]" % (name, facing, part))
                    names.append("trapani_mafia:" + name)
                    arr[y + part - y0, math.floor(pz) - z0, math.floor(px) - x0] = len(palette) - 1
                placed.append((name, round(px), round(pz)))
                break
    print(placed)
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
    ux, uz = -0.995, -0.104  # towards the ferry
    point = lambda along, right: (-36.3 + ux * along - uz * right, 448.0 + uz * along + ux * right)  # noqa: E731

    def at(along, right):
        x, z = point(along, right)
        return [x, ground(x, z), z]
    west = math.degrees(math.atan2(-ux, uz))
    figures = [
        {"model": "veicoli/autocarro", "texture": "autocarro_2", "at": at(17, 1.7), "yaw": west},
        {"model": "veicoli/autocarro", "texture": "autocarro_0", "at": at(43, 1.7), "yaw": west},
        {"model": "veicoli/utilitaria", "texture": "utilitaria_3", "hide": ["taxi_sign", "scuola", "istruttore"], "at": at(13, -7.6), "yaw": west + 180},
        citizen(random.Random(811), index, 0, False, "e", "m", None, poses=[["mani_dietro", 0.5]], at=at(6.5, 5.2), yaw=west - 70),
    ]
    spec = os.path.join(OUT, "pesanti-figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    shot = os.path.join(REPORT, "pesanti-staiti.png")
    cam = at(-6.5, 1.2)
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), COPY, "%.2f" % cam[0], "%.2f" % (cam[1] + 2.7), "%.2f" % cam[2], "%.1f" % (west + 9), "6", "giorno", shot, "1280", "720",
                    "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, os.path.join(REPORT, "cartolina-pesanti.png"), "Saluti da Trapani", "Verso il traghetto della sera"], check=True)
    print(shot)


if __name__ == "__main__":
    main()
