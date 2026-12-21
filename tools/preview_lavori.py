#!/usr/bin/env python3
"""
The road works that take half a street, without the game (phase 19 [UL-19]). On Via Ammiraglio Staiti, along the harbour, the water pipe being changed: the
excavator in the hole, the heaps of earth, the pipes, the cones, the men; a car goes by on the half that is open while the others wait at the light on wheels.
In Via Conte Agostino Sieri Pepoli the last day of the asphalt: the roller on the fresh black, a flagman with the paddle. The streets are those CityPreviewTest
wrote with their works (build/anteprime-citta/staiti_lavori with TRAPANI_ORA=30:10, pepoli_asfalto with 8:10); machines, cars and people are the Blockbench
projects.

    python -P -E tools/preview_lavori.py [staiti|pepoli]          reports/lavori: tubo-staiti.png, asfalto-pepoli.png and their postcards
"""
import json
import math
import os
import random
import re
import shutil
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402
import preview_citta  # noqa: E402
from preview_traslochi import citizen  # noqa: E402
import preview_traslochi  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-lavori")
REPORT = os.path.join(ROOT, "reports", "lavori")
CLOSED, LINE = 18, 17


class Site:
    """A site as SensiAlternati says it: where the closed part begins, the way it goes, half the street, the closed side."""

    def __init__(self, source, x, z, ux, uz, half, side):
        self.source, self.x, self.z, self.half, self.side = source, x, z, half, side
        n = math.hypot(ux, uz)
        self.ux, self.uz = ux / n, uz / n
        self.palette, self.arr, (self.x0, self.y0, self.z0) = preview_citta.load(source)
        self.names = [s.split("[")[0].split(":")[-1] for s in self.palette]

    def ground(self, x, z):
        """Where the feet are: the first block from below with nothing of the works over it."""
        col = self.arr[:, math.floor(z) - self.z0, math.floor(x) - self.x0]
        soft = ("air", "riga_", "striscia_", "cono_", "transenna", "cumulo", "tubi_", "bobina", "semaforo", "cartello", "foglie", "leaves")
        for y in range(9, 0, -1):
            name = self.names[col[y]]
            if not any(k in name for k in soft):
                height = 1.0
                if "altezza=" in self.palette[col[y]]:
                    height = (4, 8, 12, 14, 16)[int(self.palette[col[y]].split("altezza=")[1][0])] / 16
                return self.y0 + y + height
        return self.y0 + 4.0

    def at(self, s, t):
        x, z = self.x + self.ux * s - self.uz * t, self.z + self.uz * s + self.ux * t
        return [x, self.ground(x, z), z]

    def yaw(self, way=1):
        return math.degrees(math.atan2(-self.ux * way, self.uz * way))

    def mirrored(self, a):
        return a if self.side > 0 else CLOSED - a


def car(site, kind, k, s, t, way, hide=("taxi_sign", "scuola", "istruttore")):
    return {"model": "veicoli/" + kind, "texture": "%s_%d" % (kind, k), "hide": list(hide), "at": site.at(s, t), "yaw": site.yaw(way)}


def draw(site, figures, cam, look, pitch, shot, words, light="giorno"):
    spec = os.path.join(OUT, os.path.basename(shot)[:-4] + ".json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), site.source, "%.2f" % cam[0], "%.2f" % cam[1], "%.2f" % cam[2], "%.1f" % look, str(pitch), light, shot, "1280", "720",
                    "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), shot, os.path.join(REPORT, "cartolina-" + os.path.basename(shot)), "Saluti da Trapani", words], check=True)
    print(shot)


def staiti(index):
    s = Site("staiti_lavori", 304.0, 404.0, -0.98, 0.22, 3.7, 1)
    lane = s.half / 2
    man = lambda n, seed, at, yaw, hand, pose, age="a": citizen(random.Random(seed), index, n, False, age, "m", None, worn="elmetto_cantiere", hand=hand, poses=pose, at=at, yaw=yaw)  # noqa: E731
    figures = [
        {"model": "lavori/escavatore", "texture": "escavatore", "at": s.at(3, 1.75), "yaw": s.yaw(), "poses": [["scava", 3.6]]},
        man(0, 611, s.at(9, s.half + 1.2), s.yaw() - 90, None, [["indica", 0.6]], "e"),
        man(1, 612, s.at(10.5, 0.9), s.yaw() + 150, "badile", [["spala", 0.5]]),
        # one goes by on the open half, the others wait at the light
        car(s, "utilitaria", 1, 8.0, -lane, -1), car(s, "motocarro", 0, 14.8, -lane, -1, ()),
        car(s, "utilitaria", 3, -LINE - 2.0, lane, 1), car(s, "utilitaria", 0, -LINE - 8.0, lane, 1),
    ]
    os.makedirs(REPORT, exist_ok=True)
    cam = s.at(-4.2, -s.half - 0.6)
    draw(s, figures, [cam[0], cam[1] + 3.0, cam[2]], s.yaw() + 27, 14, os.path.join(REPORT, "tubo-staiti.png"), "Lavori in corso in via Ammiraglio Staiti")


def lights_off(source, copy):
    """A copy of a street with the lights on wheels dark, as when a flagman does their work."""
    src = preview_citta.SRC
    for ending in (".bin.gz", ".scritte.json", ".vetrine.json"):
        if os.path.exists(os.path.join(src, source + ending)):
            shutil.copyfile(os.path.join(src, source + ending), os.path.join(src, copy + ending))
    with open(os.path.join(src, source + ".blocchi.txt"), encoding="utf-8") as f:
        lines = f.read().splitlines()
    with open(os.path.join(src, copy + ".blocchi.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(re.sub("luce=[a-z]+", "luce=spento", n) if "semaforo_mobile" in n else n for n in lines) + "\n")


def pepoli(index):
    lights_off("pepoli_asfalto", "pepoli_moviere")
    s = Site("pepoli_moviere", 1890.0, -229.0, 0.98, 0.17, 3.7, -1)
    lane = s.half / 2
    man = lambda n, seed, at, yaw, hand, pose, age="a", worn="elmetto_cantiere": citizen(random.Random(seed), index, n, False, age, "m", None, worn=worn, hand=hand, poses=pose, at=at, yaw=yaw)  # noqa: E731
    base = s.at(s.mirrored(6), s.side * (s.half / 2 + 0.3))
    figures = [
        {"model": "lavori/rullo", "texture": "rullo", "at": base, "yaw": s.yaw(s.side), "poses": [["rulla", 4.4]]},
        man(0, 621, s.at(s.mirrored(15), s.side * 1.4), s.yaw(-s.side), "badile", [["spala", 0.4]]),
        man(1, 622, s.at(9, s.side * (s.half + 1.1)), s.yaw() + 90 * s.side, None, [["braccia_conserte", 0.5]], "e"),
        # the flagman at the line, the green to who comes
        man(2, 623, s.at(CLOSED + LINE - 1.0, 2.7), s.yaw() - 12, "paletta_moviere", [["stendardo", 0.55]], "a", None),
        car(s, "utilitaria", 2, CLOSED + 10.0, -lane + 0.6, -1), car(s, "motorino", 1, CLOSED + 2.0, 0.8, -1, ()), car(s, "utilitaria", 3, 6.0, lane, -1),
    ]
    os.makedirs(REPORT, exist_ok=True)
    cam = s.at(CLOSED + LINE + 4.2, 0.6)
    draw(s, figures, [cam[0], cam[1] + 2.7, cam[2]], s.yaw(-1) - 4, 11, os.path.join(REPORT, "asfalto-pepoli.png"), "L'asfalto nuovo di via Pepoli")


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    which = sys.argv[1:] or ["staiti", "pepoli"]
    if "staiti" in which:
        staiti(index)
    if "pepoli" in which:
        pepoli(index)
