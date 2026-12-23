#!/usr/bin/env python3
"""
The cat of the streets (phase 26 [VF-18]): four coats, sitting, washing, frightened, curled up, walking. Made through the Blockbench MCP as tools/entita_bb.py says, with its clips.

    python -P -E tools/gen_gatto.py [out.png]     project (art/blockbench/fauna), GattoModels.java, the textures of the coats

It is drawn twice as large as it is, sixteen pixels to half a block, so that a face fits in it; the game draws it at half size. The front towards -z, the feet at 0.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import Figure, clips, geometry, hexc, shade, wave  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "personaggi", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "fauna")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "personaggi", "client", "GattoModels.java")
DOC = "The cat, as the Blockbench MCP exports it from art/blockbench/fauna. Written by tools/gen_gatto.py: do not change it by hand."
# the coat, its stripes, the belly, the eyes
MANTI = [("#8C8478", "#5A5248", "#CFC6B8", "#9FC24A"), ("#D98A3E", "#B4642A", "#F4E2C6", "#D8B23C"), ("#26262A", "#1C1C20", "#F1EFEA", "#C9D25A"), ("#EFE9DD", "#C97A38", "#F6F2E8", "#6FB0C8")]
REST = (0, 0, 0)
NOSE = (206, 132, 126)


def chance(*k):
    v = math.sin(sum((n + 1.7) * f for n, f in zip(k, (127.1, 311.7, 74.7, 19.3)))) * 43758.5453
    return v - math.floor(v)


def gatto(coat=0):
    fur, mark, belly, eye = (hexc(c) for c in MANTI[coat])
    f = Figure(4400 + coat, 64, 64, 0.02)

    def coat_(side, i, j, w, h):
        if side == "down" or side in ("right", "left") and j >= h - 1 and coat != 0:
            return shade(belly, 0.9 if side == "down" else 1.0)
        if coat < 2:  # the tabbies: stripes across
            return mark if (i + (j // 2) % 2) % 4 == 0 and j < h - 1 else shade(fur, 1.05 if side == "up" else 1.0 - 0.02 * j)
        if coat == 2:
            return shade(fur, 1.1 if side == "up" else 1.0)
        spot = chance(i // 4, j // 3, 4)
        return mark if spot > 0.72 else (44, 42, 44) if spot < 0.2 else fur

    def head(side, i, j, w, h):
        if side == "front":
            if j == 2 and i in (1, w - 2):
                return eye
            if j == 1 and i in (1, w - 2):
                return shade(mark, 0.6)
            if j >= 3 and 2 <= i <= w - 3:
                return belly
            if j == 0 and coat < 2 and i in (2, 4):
                return mark
        return coat_(side, i, j, w, h)
    f.bone("body", (0, 8, 0))
    f.box("body", "dorso", (-3, 6, -6), (6, 5, 12), coat_, 0.1)
    f.box("body", "petto", (-2, 6, -7), (4, 4, 1), lambda side, i, j, w, h: belly)
    f.bone("collo", (0, 10, -6), "body")
    f.bone("testa", (0, 11, -7), "collo")
    f.box("testa", "testa", (-3.5, 9, -11), (7, 5, 5), head)
    f.box("testa", "muso", (-1.5, 9, -12), (3, 2, 1), lambda side, i, j, w, h: NOSE if side == "front" and j == 0 and i == 1 else belly)
    for name, s in (("destro", 1), ("sinistro", -1)):
        ear = f.bone("orecchio_" + name, (s * 2.2, 14, -8.5), "testa")
        f.box(ear, ear, (1.2 if s > 0 else -3.2, 14, -9), (2, 2, 1), lambda side, i, j, w, h: None if j == 0 and i == (0 if side == "back" else 1) and side in ("front", "back") else NOSE if side == "front" and j == 1 else shade(fur, 0.9), like=None if s > 0 else "orecchio_destro")
    f.bone("coda", (0, 10, 6), "body", (-38, 0, 0))
    f.box("coda", "coda", (-0.75, 4, 5.3), (1, 6, 1), lambda side, i, j, w, h: mark if j % 3 == 0 and coat < 2 else fur, 0.25)
    f.bone("coda_punta", (0, 4.4, 5.8), "coda", (-20, 0, 0))
    f.box("coda_punta", "coda_punta", (-0.75, -1.2, 5.3), (1, 6, 1), lambda side, i, j, w, h: belly if j > 3 and coat == 2 else mark if j % 3 == 0 and coat < 2 or j > 4 else fur, 0.2)
    for name, x, z in (("ds", 1, -5.4), ("dd", -3, -5.4), ("ps", 1, 3.6), ("pd", -3, 3.6)):
        leg = f.bone("zampa_" + name, (x + 1, 6.6, z + 1), "body")
        f.box(leg, leg, (x, 0, z), (2, 7, 2), lambda side, i, j, w, h: belly if j > 4 or side == "down" else mark if coat < 2 and j == 2 else fur, like=None if name == "ds" else "zampa_ds")
    sit = {"body": [(0, (34, 0, 0))], "body/position": [(0, (0, -2.8, 1))], "zampa_ds": [(0, (-34, 0, 0))], "zampa_dd": [(0, (-34, 0, 0))], "zampa_ps": [(0, (42, -12, 0))], "zampa_pd": [(0, (42, 12, 0))]}
    f.clip("riposo", 6, {**sit, "collo": [(0, (-30, 0, 0))], "testa": [(0, REST), (1.6, (0, 28, 0)), (2.8, (4, 26, 0)), (3.8, (-4, -24, 0)), (6, REST)], "coda": wave(6, 1.5, (-82, 0, -8), (-82, 0, 8)), "coda_punta": wave(6, 1.5, (6, 0, -24), (6, 0, 24)),
                         "orecchio_destro": [(0, REST), (2.2, REST), (2.3, (0, 0, -22)), (2.45, REST), (6, REST)]})
    f.clip("lecca", 3, {**sit, "zampa_ds": [(0, (58, 0, 14)), (0.4, (68, 0, 16)), (0.8, (58, 0, 14)), (1.2, (68, 0, 16)), (1.6, (58, 0, 14)), (3, (58, 0, 14))], "collo": [(0, (-46, 0, 0))], "testa": wave(3, 0.4, (-22, -10, 8), (-4, -10, 8)), "coda": [(0, (-82, 0, 10))], "coda_punta": [(0, (6, 0, 24))]})
    f.clip("spavento", 1.6, {"body": wave(1.6, 0.1, (0, 0, -0.8), (0, 0, 0.8)), "body/position": [(0, (0, -1.4, 0))], "collo": [(0, (-10, 0, 0))], "testa": [(0, (8, 0, 0)), (0.5, (4, 16, 0)), (0.9, (22, 0, 0)), (1.2, (22, 0, 0)), (1.6, (8, 0, 0))],
                             "orecchio_destro": [(0, (-10, 0, 44))], "orecchio_sinistro": [(0, (-10, 0, -44))], "coda": [(0, (-112, 0, 0))], "coda_punta": [(0, (-18, 0, 0))],
                             "zampa_ds": [(0, (22, 0, 0))], "zampa_dd": [(0, (12, 0, 0))], "zampa_ps": [(0, (-24, 0, 0))], "zampa_pd": [(0, (-14, 0, 0))]})
    f.clip("ciambella", 5, {"body/position": wave(5, 1.25, (0, -5.7, 0), (0, -5.5, 0)), "collo": [(0, (-14, 24, 0))], "testa": [(0, (-10, 20, 8))], "coda": [(0, (-52, 0, 34))], "coda_punta": [(0, (0, 0, 60))],
                            "zampa_ds": [(0, (84, 0, 0))], "zampa_dd": [(0, (84, 0, 0))], "zampa_ps": [(0, (84, 0, 0))], "zampa_pd": [(0, (84, 0, 0))]})
    f.clip("passi", 0.8, {"zampa_ds": [(0, (28, 0, 0)), (0.4, (-28, 0, 0)), (0.8, (28, 0, 0))], "zampa_pd": [(0, (26, 0, 0)), (0.4, (-26, 0, 0)), (0.8, (26, 0, 0))], "zampa_dd": [(0, (-28, 0, 0)), (0.4, (28, 0, 0)), (0.8, (-28, 0, 0))],
                          "zampa_ps": [(0, (-26, 0, 0)), (0.4, (26, 0, 0)), (0.8, (-26, 0, 0))], "coda": wave(0.8, 0.4, (-6, 0, -5), (-6, 0, 5)), "testa": wave(0.8, 0.2, (-2, 0, 0), (2, 0, 0))}, adds=True)
    return f


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    mcp = Mcp()
    try:
        cats = [gatto(k) for k in range(len(MANTI))]
        for k, f in enumerate(cats):
            f.skin.img.save(os.path.join(OUT, "gatto_%d.png" % k))
        a = entita_bb.build(mcp, "fauna", "gatto", cats[0].dictionary(), [("gatto_%d" % k, f.skin.img) for k, f in enumerate(cats)], "GattoModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.personaggi.client", "GattoModels", DOC, geometry("gatto", a) + "\n" + clips("GATTO", cats[0].dictionary())))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("fauna/gatto", "riposo", 0, "three-quarter"), ("fauna/gatto", "riposo", 0, "right"), ("fauna/gatto", "lecca", 0, "three-quarter"), ("fauna/gatto", "spavento", 0, "three-quarter"), ("fauna/gatto", "spavento", 0.9, "right"),
                                               ("fauna/gatto", "ciambella", 0, "three-quarter"), ("fauna/gatto", "passi", 0.1, "right"), ("fauna/gatto", None, 0, "front")], cols=4, size=420)
    finally:
        mcp.close()
