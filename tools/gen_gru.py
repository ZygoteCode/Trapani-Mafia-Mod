#!/usr/bin/env python3
"""
The tower crane of a restoration (phase 19 [UL-38]): a flat-top crane, its mast of eight yellow lattice sections on the concrete ballast, the slewing unit
with the white cab, thirty metres of lattice jib with the trolley and the hook block, the counter-jib with its concrete weights. No brand, no name. The
lattice is drawn with holes one sees the sky through (cutout). Bones for the hand-made animation of the renderer: rotore (it slews), carrello (along the
jib), fune (stretched as the hook goes down), gancio.

    python -P -E tools/gen_gru.py            textures, the project (art/blockbench/cantiere), export, GruModels.java
    python -P -E tools/gen_gru.py out.png    and a sheet with the crane from three sides

Sixteen pixels to the metre; facing north (the jib towards -z), the ground at 0.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import Figure, geometry, hexc, shade  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "civic", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "cantiere")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "civic", "client", "GruModels.java")
YELLOW, CONCRETE, DARK, WHITE = hexc("#E9B21C"), (168, 166, 158), (52, 54, 58), (236, 236, 230)
MAST_TOP, JIB_Y = 12 + 8 * 52, 12 + 8 * 52 + 6


def lattice(colour, bay=24):
    """The faces of a lattice section: the chords along the edges, a rung every bay, one diagonal in each bay; the rest is air."""
    def paint(side, i, j, w, h):
        long_ = max(w, h)
        a, b = (i, j) if h >= w else (j, i)
        across = min(w, h)
        if side in ("up", "down") and h < w:
            a, b = j, i
        if a < 2 or a >= across - 2 or b % bay < 2:
            return shade(colour, 0.92 if a < 2 else 1.0)
        diagonal = (b % bay) * across / bay
        if abs(a - diagonal) < 1.3:
            return shade(colour, 0.85)
        return None
    return paint


def solid(colour, edge=0.82):
    return lambda side, i, j, w, h: shade(colour, {"up": 1.06, "down": 0.7}.get(side, 1.0) * (edge if i in (0, w - 1) or j in (0, h - 1) else 1.0))


def cab(side, i, j, w, h):
    if side in ("front", "left", "right") and 4 <= j <= h - 6 and 2 <= i <= w - 3:
        return (96, 128, 146) if (i + j) % 9 else (180, 204, 214)
    return shade(WHITE, 0.8 if j >= h - 2 else 1.0)


def crane():
    f = Figure(9900, 1024, 1024, grain=0.02)
    f.bone("gru", (0, 0, 0))
    f.box("gru", "zavorra_base", (-20, 0, -20), (40, 12, 40), solid(CONCRETE))
    for k in range(8):
        f.box("gru", "torre_%d" % k, (-12, 12 + k * 52, -12), (24, 52, 24), lattice(YELLOW, 26) if k == 0 else None, like=None if k == 0 else "torre_0")
    f.bone("rotore", (0, MAST_TOP, 0), "gru")
    f.box("rotore", "ralla", (-14, MAST_TOP, -14), (28, 6, 28), solid(DARK))
    f.box("rotore", "corpo", (-14, JIB_Y, -24), (28, 22, 48), solid(YELLOW))
    f.box("rotore", "cabina", (14, MAST_TOP - 2, -34), (18, 22, 18), cab)
    for k in range(4):
        f.box("rotore", "braccio_%d" % k, (-8, JIB_Y, -24 - (k + 1) * 120), (16, 20, 120), lattice(YELLOW) if k == 0 else None, like=None if k == 0 else "braccio_0")
    f.box("rotore", "punta", (-9, JIB_Y - 1, -508), (18, 22, 4), solid(YELLOW))
    for k in range(2):
        f.box("rotore", "controbraccio_%d" % k, (-10, JIB_Y, 24 + k * 80), (20, 14, 80), lattice(YELLOW) if k == 0 else None, like=None if k == 0 else "controbraccio_0")
    for k in range(4):
        f.box("rotore", "contrappeso_%d" % k, (-14, JIB_Y - 24, 152 + k * 7), (28, 24, 6), solid(CONCRETE) if k == 0 else None, like=None if k == 0 else "contrappeso_0")
    f.box("rotore", "argano", (-10, JIB_Y + 14, 120), (20, 10, 24), solid(DARK))
    f.bone("carrello", (0, JIB_Y, -220), "rotore")
    f.box("carrello", "carrello", (-10, JIB_Y - 4, -228), (20, 4, 16), solid(DARK))
    f.bone("fune", (0, JIB_Y - 4, -220), "carrello")
    f.box("fune", "fune", (-1, JIB_Y - 20, -221), (2, 16, 2), solid((40, 40, 42), 1.0))
    f.bone("gancio", (0, JIB_Y - 20, -220), "carrello")
    f.box("gancio", "bozzello", (-5, JIB_Y - 30, -224), (10, 10, 8), lambda side, i, j, w, h: (232, 180, 28) if (i // 2 + j // 2) % 2 else (30, 30, 32))
    f.box("gancio", "gancio", (-1, JIB_Y - 36, -221), (2, 6, 2), solid(DARK))
    return f


DOC = """The tower crane of a restoration as the Blockbench MCP exports it from art/blockbench/cantiere/gru.bbmodel, sixteen pixels to the metre. Written by
tools/gen_gru.py: change it there."""


if __name__ == "__main__":
    f = crane()
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    f.skin.img.save(os.path.join(OUT, "gru.png"))
    f.skin.img.save(os.path.join(ART, "textures", "gru.png"))
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "cantiere", "gru", f.dictionary(), [("gru", f.skin.img)], "GruModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.civic.client", "GruModels", DOC, geometry("gru", code)))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("cantiere/gru", None, 0, view) for view in ("three-quarter", "right", "front")], cols=3)
    finally:
        mcp.close()
