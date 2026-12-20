#!/usr/bin/env python3
"""
The building sites of the fronts, without the game (phase 19 [UL-38]): the restoration of the Colombaia with the printed cloth on its scaffold and the tower
crane beside it, and an ordinary block of flats with the green net, the hoist on top, its rope and bucket, the mixer, the sign and the masons in their
helmets, one of them up on the planks. The blocks of the scaffold are those the mod puts up (CantiereEdileTest writes them, TRAPANI_CANTIERE), put into a
copy of the street CityPreviewTest exported (colombaia, facciata); the crane and the people are the Blockbench projects.

    python -P -E tools/preview_cantiere.py          reports/cantiere: colombaia-restauro.png, facciata-ponteggio.png and their postcards
"""
import gzip
import json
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
OUT = os.path.join(ROOT, "build", "anteprime-cantiere")
REPORT = os.path.join(ROOT, "reports", "cantiere")
EMPTY = ("minecraft:air", "minecraft:cave_air", "minecraft:light", "minecraft:structure_void")
WAY = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
ALONG = {"north": (1, 0), "south": (1, 0), "west": (0, 1), "east": (0, 1)}


def copy_with(source, copy, site):
    """The export with the blocks of the site put in, where the air lets them."""
    palette, arr, (x0, y0, z0) = preview_citta.load(source)
    arr = arr.copy()
    h, d, w = arr.shape

    def put(x, y, z, state):
        if not (0 <= x - x0 < w and 0 <= y - y0 < h and 0 <= z - z0 < d):
            return False
        if palette[arr[y - y0, z - z0, x - x0]].split("[")[0] not in EMPTY:
            return False
        if state not in palette:
            palette.append(state)
        arr[y - y0, z - z0, x - x0] = palette.index(state)
        return True

    facing, high = site["facing"], site["height"]
    block = "ponteggio_telo" if site["restauro"] else "ponteggio"
    placed = 0
    for x, y, z in site["columns"]:
        for k in range(high):
            part = "base" if k == 0 else "capitello" if k == high - 1 else "fusto"
            placed += put(x, y + k, z, "trapani_mafia:%s[facing=%s,tratto=%s]" % (block, facing, part))
    if not site["restauro"]:
        tx, ty, tz = site["top"]
        put(tx, ty + high, tz, "trapani_mafia:argano_ponteggio[facing=%s]" % facing)
        rx, ry, rz = site["rope"]
        for y in range(ry + 2, ty + high + 2):
            part = "base" if y == ry + 2 else "capitello" if y == ty + high + 1 else "fusto"
            put(rx, y, rz, "trapani_mafia:fune_argano[facing=%s,tratto=%s]" % (facing, part))
        ax, az = ALONG[facing]
        lx, ly, lz = site["columns"][-1]
        put(lx + ax, ly, lz + az, "trapani_mafia:betoniera[facing=%s]" % facing)
        fx, fy, fz = site["columns"][0]
        put(fx - ax, fy, fz - az, "trapani_mafia:cartello_lavori[facing=%s]" % facing)
    src = preview_citta.SRC
    with open(os.path.join(src, copy + ".blocchi.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(palette) + "\n")
    with gzip.open(os.path.join(src, copy + ".bin.gz"), "wb") as f:
        f.write(struct.pack(">6i", x0, y0, z0, w, h, d) + arr.astype(">i2").tobytes())
    for ending in (".scritte.json", ".vetrine.json"):
        if os.path.exists(os.path.join(src, source + ending)):
            shutil.copyfile(os.path.join(src, source + ending), os.path.join(src, copy + ending))
    print(copy, placed, "blocks of scaffold")


def ground(name, x, z, under=None):
    palette, arr, (x0, y0, z0) = preview_citta.load(name)
    column = arr[:, int(z) - z0, int(x) - x0]
    for y in range(column.shape[0] - 1 if under is None else min(column.shape[0] - 1, under - y0), -1, -1):
        if palette[column[y]].split("[")[0] not in EMPTY:
            return y0 + y + 1
    return y0


def render(name, camera, figures, out, title):
    spec = os.path.join(OUT, name + "-figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    path = os.path.join(REPORT, out + ".png")
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), name, *[str(v) for v in camera], "giorno", path, "1280", "720",
                    "figure=" + spec], check=True)
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), path, os.path.join(REPORT, "cartolina-" + out + ".png"),
                    "Saluti da Trapani", title], check=True)
    print(path)


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    preview_traslochi.OUT = OUT
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    with open(os.path.join(OUT, "cantiere.json"), encoding="utf-8") as f:
        sites = json.load(f)
    restoration = next(s for s in sites if s["restauro"])
    ordinary = next(s for s in sites if not s["restauro"])
    # the Colombaia with its cloth and its crane
    copy_with("colombaia", "colombaia_cantiere", restoration)
    cx, cy, cz, cyaw = restoration["crane"]
    first, last = restoration["columns"][0], restoration["columns"][-1]
    mx, mz = (first[0] + last[0]) / 2, (first[2] + last[2]) / 2
    dx, dz = WAY[restoration["facing"]]
    eye = [mx + dx * 34 + 6, 0, mz + dz * 34]
    eye[1] = ground("colombaia_cantiere", eye[0], eye[2]) + 1.62
    yaw = {"north": 0, "south": 180, "west": 270, "east": 90}[restoration["facing"]]
    # the jib swung out over the walls, seen side on (in the game it slews all day)
    figures = [{"model": "cantiere/gru", "texture": "gru", "poses": [], "at": [cx + 0.5, cy, cz + 0.5], "yaw": (cyaw + 75) % 360}]
    for k, along in enumerate((-3, 2)):
        x, z = mx + along + dx * 3.5, mz + dz * 3.5
        figures.append(citizen(random.Random(500 + k), index, k, False, "a", "m", None, worn="elmetto_cantiere", poses=[["indica" if k else "braccia_conserte", 0.5]],
                               at=[x, ground("colombaia_cantiere", x, z, int(first[1]) + 2), z], yaw=(yaw + 180 + 25 * (1 - 2 * k)) % 360))
    render("colombaia_cantiere", [eye[0], eye[1], eye[2], yaw, -16], figures, "colombaia-restauro", "Il restauro della Colombaia")
    # an ordinary front: the net, the hoist, the mixer, the masons
    copy_with("facciata", "facciata_cantiere", ordinary)
    first, last = ordinary["columns"][0], ordinary["columns"][-1]
    mx, mz = (first[0] + last[0]) / 2, (first[2] + last[2]) / 2
    dx, dz = WAY[ordinary["facing"]]
    yaw = {"north": 0, "south": 180, "west": 270, "east": 90}[ordinary["facing"]]
    y0 = first[1]
    # down the street, a little out from the scaffold, looking along the front at three quarters
    import math
    ax, az = ALONG[ordinary["facing"]]
    eye = None
    wall_yaw = {"north": 0, "south": 180, "west": 270, "east": 90}[ordinary["facing"]]
    for s in (-13, 13, -16, 16, -10, 10):
        x, z = mx + dx * 3.5 + ax * s, mz + dz * 3.5 + az * s
        if ground("facciata_cantiere", x, z) <= y0 + 1:
            eye = [x + 0.5, y0 + 1.62, z + 0.5]
            break
    vx, vz = mx + dx * 1.2 - eye[0], mz + dz * 1.2 - eye[2]
    yaw = math.degrees(math.atan2(-vx, vz)) % 360
    figures = [
        # two at the foot of the scaffold, looking up at it; one up on the planks of the third level, at the wall
        citizen(random.Random(510), index, 0, False, "a", "m", None, worn="elmetto_cantiere", poses=[["indica", 0.5]],
                at=[mx - 2 * ax + 0.5 + dx * 1.3, y0, mz - 2 * az + 0.5 + dz * 1.3], yaw=(wall_yaw + 20) % 360),
        citizen(random.Random(511), index, 1, False, "e", "m", None, worn="elmetto_cantiere", poses=[["braccia_conserte", 0.5]],
                at=[mx + 2 * ax + 0.5 + dx * 1.6, y0, mz + 2 * az + 0.5 + dz * 1.6], yaw=(wall_yaw - 25) % 360),
        citizen(random.Random(512), index, 2, False, "a", "m", None, worn="elmetto_cantiere", poses=[["porta", 0.5]],
                at=[mx + 0.5 + dx * 0.1, y0 + 8.05, mz + 0.5 + dz * 0.1], yaw=wall_yaw),
    ]
    render("facciata_cantiere", [eye[0], eye[1], eye[2], round(yaw, 1), -24], figures, "facciata-ponteggio", "I ponteggi delle facciate")


if __name__ == "__main__":
    main()
