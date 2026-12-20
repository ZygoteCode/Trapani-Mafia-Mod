#!/usr/bin/env python3
"""
The street sweeper of the cleaning at dawn (phase 19 [UL-34]): a small machine of the same invented company as the garbage truck, «NETTEZZA DREPANO»,
green with a white band; the glazed cab in front, the two round brushes under its corners that turn, the suction mouth between them, the hopper behind
with the water tank, the nozzles that spray the street, the amber beacon. No brand. Textures drawn here, pixel by pixel; bones, boxes and clips made
through the Blockbench MCP, and what it exports is written into the mod as it is (SpazzatriceModels.java).

    python -P -E tools/gen_spazzatrice.py           textures, the project (art/blockbench/pulizia), export, SpazzatriceModels.java
    python -P -E tools/gen_spazzatrice.py out.png   and a sheet with the sweeper in its clip

Sixteen pixels to the metre, facing north (the front at -z), the ground at 0, the right side at +x. The clip: «spazza», the brushes turning, the beacon
turning, the water running from the nozzles.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
import gen_furgone as van  # noqa: E402
import gen_veicoli as veicoli  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import Figure, clips, geometry, hexc, shade  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "vehicles", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "pulizia")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "vehicles", "client", "SpazzatriceModels.java")

GREEN, BAND, GLASS, BRISTLE, WATER = hexc("#2E7D46"), (238, 238, 233), (120, 150, 170), hexc("#3A3530"), (150, 200, 235, 190)
van.FONT.update({"E": "111100110100111", "Z": "111001010100111"})


def body_side(mirrored):
    def under(side, i, j, w, h):
        if j in (h - 5, h - 4):
            return shade(BAND, 1.0)
        return shade(GREEN, 1.06 if j == 0 else 0.84 if j == h - 1 else 1.0)
    return van.words("NETTEZZA", 1, BAND, 1, 2, under, mirrored)


def sweeper():
    f = Figure(9800, 512, 256, grain=0.02)
    f.bone("body", (0, 0, 0))
    # the cab: glazed all round, green under the glass
    glass = lambda side, i, j, w, h: shade(GREEN, 0.95) if j >= h - 5 else (GLASS if side in ("front", "right", "left", "back") else shade(GREEN, 1.05))  # noqa: E731
    f.box("body", "cabina", (-10, 6, -22), (20, 18, 14), glass)
    f.box("body", "tetto_cabina", (-10.5, 24, -22.5), (21, 1, 15), lambda side, i, j, w, h: shade(BAND, 1.02))
    f.box("body", "telaio", (-10, 3, -24), (20, 4, 52), lambda side, i, j, w, h: shade(van.DARK, 1.1 if side == "up" else 0.9))
    f.box("body", "cassone", (-11, 7, -8), (22, 17, 34), lambda side, i, j, w, h: body_side(False)(side, i, j, w, h) if side == "right"
          else body_side(True)(side, i, j, w, h) if side == "left" else shade(GREEN, 1.05 if side == "up" else 0.9))
    f.box("body", "serbatoio_acqua", (-9, 24, -6), (18, 4, 30), lambda side, i, j, w, h: shade(BAND, 0.95 if (i + j) % 5 else 0.88))
    f.box("body", "bocca", (-6, 1, -20), (12, 3, 5), lambda side, i, j, w, h: (30, 32, 34))
    f.box("body", "lampeggiante_base", (-2, 25, -18), (4, 1, 3), lambda side, i, j, w, h: van.DARK)
    f.bone("lampeggiante", (0, 27, -16.5), "body")
    f.box("lampeggiante", "lampeggiante", (-1.5, 26, -18), (3, 2, 3), lambda side, i, j, w, h: veicoli.AMBER if (i + (side == "front")) % 2 else shade(veicoli.AMBER, 0.7))
    for k, z in enumerate((-14, 18)):
        for side, x in (("l", -10.5), ("r", 10.5)):
            veicoli.wheel(f, "wheel_%s%d" % (side, k), (x, 4, z), 4, 3, cover=(176, 180, 186))
    # the two round brushes under the front corners, turning
    bristles = lambda side, i, j, w, h: shade(BRISTLE, 1.15 if (i + j) % 3 == 0 else 0.9) if side not in ("up",) else shade((90, 90, 92), 1.0)  # noqa: E731
    for name, x in (("spazzola_dx", 9), ("spazzola_sx", -9)):
        f.bone(name, (x, 1, -24), "body")
        f.box(name, name, (x - 4, 0, -28), (8, 2, 8), bristles)
        f.box(name, name + "_croce", (x - 5, 0.5, -24.5), (10, 1, 1), lambda side, i, j, w, h: shade(BRISTLE, 1.2))
    # the water from the nozzles, a thin fan in front
    f.bone("getti", (0, 2, -25), "body")
    f.box("getti", "getto_dx", (5, 0, -27), (2, 2, 2), lambda side, i, j, w, h: WATER)
    f.box("getti", "getto_sx", (-7, 0, -27), (2, 2, 2), lambda side, i, j, w, h: WATER)
    spin = [(0, (0, 0, 0)), (0.25, (0, 180, 0)), (0.5, (0, 360, 0))]
    back = [(0, (0, 0, 0)), (0.25, (0, -180, 0)), (0.5, (0, -360, 0))]
    f.clip("spazza", 0.5, {"spazzola_dx": back, "spazzola_sx": spin, "lampeggiante": spin,
                           "getti/scale": [(0, (1, 1, 1)), (0.25, (1.2, 1, 1.2)), (0.5, (1, 1, 1))]})
    return f


DOC = """The street sweeper as the Blockbench MCP exports it from art/blockbench/pulizia/spazzatrice.bbmodel, geometry and clip, sixteen pixels to the metre.
Written by tools/gen_spazzatrice.py: change it there."""


if __name__ == "__main__":
    f = sweeper()
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    f.skin.img.save(os.path.join(OUT, "spazzatrice.png"))
    f.skin.img.save(os.path.join(ART, "textures", "spazzatrice.png"))
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "pulizia", "spazzatrice", f.dictionary(), [("spazzatrice", f.skin.img)], "SpazzatriceModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.vehicles.client", "SpazzatriceModels", DOC, geometry("spazzatrice", code) + "\n" + clips("SPAZZATRICE", f.dictionary())))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("pulizia/spazzatrice", "spazza", t, view) for t, view in (
                (0, "three-quarter"), (0, "right"), (0.1, "front"), (0.2, "left"), (0.3, "back"), (0.4, "top"))], cols=3)
    finally:
        mcp.close()
