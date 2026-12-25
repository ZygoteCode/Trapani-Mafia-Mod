#!/usr/bin/env python3
"""
The gates of the walls and of the fences (leftover of the fourteenth phase [NC-9, NC-10]): a leaf of wrought iron that stands open, the pillar it hangs from with its ball of stone, the bar of a car park that
is up. Where they are is on the map: city/cancelli.json, written from what probeOsm says.

    python tools/gen_cancelli.py                           draws the textures and writes the drafts (.../block/cancelli)
    python tools/blockbench_mcp.py porta cancelli          takes them through the MCP: project, checks, exports
    python tools/gen_cancelli.py --dati uscita.txt         writes city/cancelli.json from the output of
                                                           ./gradlew probeOsm -PprobeArgs="area=... keys=entrance,barrier"
"""
import json
import math
import os
import re
import shutil
import sys

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R, SIDES
from gen_interni_textures import Sheet
from gen_rifatti import shade, smooth

C = "cancelli"
draft.SIZES.update({C: 64})


def q(col, row, w=1, h=1):
    return R(C, 16 * col, 16 * row, 16 * (col + w), 16 * (row + h))


IRON, RUST, STONE, CAP = (q(k, 0) for k in range(4))
WHITE, RED, GREY, LAMP = (q(k, 1) for k in range(4))


def textures():
    s = Sheet(64, 64, 7741)
    smooth(s, 0, 0, 16, 16, "#26332C", 1.35, 0.8)
    smooth(s, 16, 0, 32, 16, "#5B4636", 1.2, 0.8)
    for y in range(16):  # blocks of tufa, the joints, what the rain has eaten
        for x in range(16):
            joint = y % 8 == 7 or (x + (8 if y // 8 % 2 else 0)) % 16 == 15
            s.px(32 + x, y, shade(hexc("#D3B77E"), (0.8 if joint else 1.03 - 0.008 * (y % 8)) * (1 + s.rng.uniform(-0.035, 0.035))))
    smooth(s, 48, 0, 64, 16, "#D9C79C", 1.1, 0.86)
    smooth(s, 0, 16, 16, 32, "#EDEBE4", 1.04, 0.9)
    smooth(s, 16, 16, 32, 32, "#C4352B", 1.1, 0.86)
    smooth(s, 32, 16, 48, 32, "#8C9296", 1.14, 0.84)
    smooth(s, 48, 16, 64, 32, "#E8A53A", 1.2, 0.9)
    smooth(s, 0, 32, 64, 64, "#26332C", 1.2, 0.8)
    s.save(C)


def leaf():
    """One leaf, swung open along the way in: bars with their spears, two rails, a scroll between them, the latch. One block deep, two high; it hangs on the western side."""
    p = Piece("anta_cancello", C, ao=False)
    x = 0.6
    for k, (y, h) in enumerate(((1.4, 1.1), (12.5, 0.9), (25, 1.1))):
        p.box("traverso_%d" % k, (x, y, 0.4), (x + 1, y + h, 15.6), IRON, ALL)
    for k, z in enumerate((0.4, 14.6)):
        p.box("montante_%d" % k, (x - 0.1, 0.6, z), (x + 1.1, 27.4, z + 1), IRON, SIDES + " up")
    for k in range(6):
        z = 2.6 + 2.1 * k
        p.box("sbarra_%d" % k, (x + 0.25, 1.4, z), (x + 0.75, 27.8, z + 0.5), IRON, SIDES)
        p.box("lancia_%d" % k, (x + 0.05, 27.4, z - 0.2), (x + 0.95, 29.4, z + 0.7), IRON, ALL, turn=("x", 45, (x + 0.5, 28.4, z + 0.25)))
    for k, (z, y) in enumerate(((5.2, 16), (10.8, 16))):  # the scrolls
        for j in range(4):
            p.box("voluta_%d_%d" % (k, j), (x + 0.2, y, z - 1.6), (x + 0.8, y + 0.7, z + 1.6), IRON, ALL, turn=("x", 45 * j - 67.5 if abs(45 * j - 67.5) <= 45 else 45 * j - 90, (x + 0.5, y + 0.35 + 1.2 * math.sin(j), z)))
    p.box("serratura", (x - 0.3, 11.6, 13), (x + 1.3, 14.6, 15), RUST, ALL)
    p.write()


def pillar():
    """The pillar: tufa, a base, a cap, the ball."""
    p = Piece("pilastro_cancello", C)
    p.box("base", (1.4, 0, 1.4), (14.6, 3, 14.6), CAP, SIDES + " up")
    p.box("fusto_giu", (2.4, 3, 2.4), (13.6, 16, 13.6), STONE, SIDES)
    p.box("fusto_su", (2.4, 16, 2.4), (13.6, 29, 13.6), STONE, SIDES)
    p.box("cimasa", (1.2, 29, 1.2), (14.8, 31, 14.8), CAP, ALL)
    p.box("collo", (6, 31, 6), (10, 32.4, 10), CAP, SIDES)
    p.box("palla", (4.6, 33, 4.6), (11.4, 37.6, 11.4), CAP, ALL)
    p.box("palla_alta", (5.6, 32.2, 5.6), (10.4, 38.8, 10.4), CAP, ALL)
    p.box("palla_larga", (4, 34, 5.6), (12, 36.8, 10.4), CAP, ALL)
    p.box("palla_fonda", (5.6, 34, 4), (10.4, 36.8, 12), CAP, ALL)
    p.write()


def bar():
    """The bar of a car park, up: its box with the button nobody answers, the arm in white and red."""
    p = Piece("sbarra_alzata", C)
    p.box("cassa", (4, 0, 4), (12, 17, 12), GREY, ALL)
    p.box("bottoniera", (6, 9, 3.7), (10, 14.4, 4), WHITE, "north up down east west")
    p.box("bottone", (7.2, 10.4, 3.4), (8.8, 12, 3.7), RED, ALL)
    p.box("lampada", (6.6, 17, 6.6), (9.4, 19, 9.4), LAMP, ALL)
    p.box("mozzo", (6.4, 13, 12), (9.6, 16.2, 13.6), GREY, ALL)
    for k in range(6):
        p.box("braccio_%d" % k, (7.2, 14 + 5 * k, 12.4), (8.8, 19 + 5 * k, 13.2), RED if k % 2 else WHITE, SIDES + (" up" if k == 5 else ""), turn=("z", -6, (8, 14.6, 12.8)))
    p.write()


def data(path):
    gates, doors = [], []
    for line in open(path, encoding="utf-8-sig"):
        p = re.match(r"node (\d+) (-?[\d.]+),(-?[\d.]+)", line)
        if not p:
            continue
        x, z = round(float(p[2]), 1), round(float(p[3]), 1)
        what, door, number = re.search(r"barrier=([a-z_]+)", line), re.search(r"entrance=([a-z_]+)", line), re.search(r"addr:housenumber=([^,}]+)", line)
        if what and what[1] in ("gate", "entrance", "wicket_gate", "swing_gate", "sally_port", "kissing_gate"):
            gates.append([x, z, "cancello"])
        elif what and what[1] == "lift_gate":
            gates.append([x, z, "sbarra"])
        if door:
            doors.append([x, z, door[1]] + ([number[1]] if number else []))
    show = lambda rows: "[\n" + ",\n".join("\t\t" + json.dumps(v, ensure_ascii=False) for v in sorted(rows)) + "\n\t]"  # noqa: E731
    out = os.path.join(draft.ROOT if hasattr(draft, "ROOT") else os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src", "features", "world", "main", "resources", "data", "trapani_mafia", "city", "cancelli.json")
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write('{\n\t"_": "Cancelli, sbarre e ingressi segnati su OpenStreetMap (ODbL), in blocchi del gioco: scritti da tools/gen_cancelli.py dall\'uscita di probeOsm",\n\t"cancelli": %s,\n\t"ingressi": %s\n}\n' % (show(gates), show(doors)))
    print(len(gates), "gates,", len(doors), "doors")


if __name__ == "__main__":
    if "--dati" in sys.argv:
        data(sys.argv[sys.argv.index("--dati") + 1])
    else:
        draft.OUT = os.path.join(PACK, "models", "block", "cancelli")
        shutil.rmtree(draft.OUT, ignore_errors=True)
        textures()
        for what in (leaf, pillar, bar):
            what()
        print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
