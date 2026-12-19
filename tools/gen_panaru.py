#!/usr/bin/env python3
"""
The panaru (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, A-28): the wicker basket on its rope that comes down from the balconies of Trapani with a note in it, and goes up
again with the bread. Made through the Blockbench MCP as tools/entita_bb.py says; the rope is one block long and the game stretches it up to the hands.

    python -P -E tools/gen_panaru.py [out.png]      the texture, the project (art/blockbench/personaggi/panaru_corda.bbmodel), PanaruMesh.java
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import Figure, drawn, hexc, plain, shade  # noqa: E402

CLIENT = os.path.join(ROOT, "src", "features", "personaggi", "client", "java", "it", "trapanimafia", "personaggi", "client", "PanaruMesh.java")
OUT = os.path.join(ROOT, "src", "features", "personaggi", "main", "resources", "assets", "trapani_mafia", "textures", "entity", "personaggi")
DOC = """The basket and its rope as the Blockbench MCP exports them from art/blockbench/personaggi/panaru_corda.bbmodel. Written by
tools/gen_panaru.py: change them there."""


def panaru():
    f = Figure(2160, 128, 64)
    wicker, dark = hexc("#C29A5C"), hexc("#946C34")
    woven = lambda side, i, j, w, h: None if side == "up" else shade(dark if (i + j) % 2 else wicker, {"down": 0.75, "right": 0.93, "left": 0.93}.get(side, 1.0))  # noqa: E731
    f.bone("cesto", (0, 14, 0))
    f.bone("biglietto", (0, 6, 0), "cesto")
    f.bone("roba", (0, 5, 0), "cesto")
    f.bone("corda", (0, 14, 0))
    f.box("cesto", "pareti", (-6, 0, -6), (12, 6, 12), woven)
    f.box("cesto", "fondo", (-5, 1, -5), (10, 1, 10), lambda side, i, j, w, h: shade(dark, 0.8) if side == "up" else None)
    f.box("cesto", "orlo", (-6, 5, -6), (12, 1, 12), lambda side, i, j, w, h: None if side in ("up", "down") else shade(wicker, 1.14 if i % 2 else 0.9), 0.35)
    f.box("cesto", "panno", (-5, 4, -5), (10, 1, 10), lambda side, i, j, w, h: hexc("#C0504A") if (i // 2 + j // 2) % 2 else hexc("#F0ECE0"), -0.05)
    for k, x in enumerate((-6, 5)):
        f.box("cesto", "manico_%d" % k, (x, 6, -1), (1, 8, 2), plain("#946C34"), -0.1)
    f.box("cesto", "manico_sopra", (-6, 13, -1), (12, 1, 2), plain("#C29A5C"))
    note = ["pppppp", "pkkkkp", "pppppp", "pkkkpp", "pppppp"]
    f.box("biglietto", "foglio", (-3, 5, -4), (6, 5, 0), drawn({"p": "#F6F1E2", "k": "#5A6070"}, front=note, back=note))
    f.box("roba", "pane", (-4, 5, -2), (8, 3, 5), lambda side, i, j, w, h: hexc("#EBCF94") if side == "up" and i % 3 == 1 else shade(hexc("#C9924A"), 1.0 if side != "down" else 0.8))
    f.box("roba", "sacchetto", (-2, 5, -5), (4, 4, 3), lambda side, i, j, w, h: shade(hexc("#D8C49A"), 0.9 if (i + j) % 3 == 0 else 1.0))
    f.box("corda", "fune", (-0.5, 14, -0.5), (1, 16, 1), lambda side, i, j, w, h: hexc("#D6C08E") if (i + j) % 3 else hexc("#A98E58"), -0.2)
    f.clip("dondola", 4, {"cesto": [(0, (0, 0, 3)), (1, (2, 0, 0)), (2, (0, 0, -3)), (3, (-2, 0, 0)), (4, (0, 0, 3))]})
    return f


if __name__ == "__main__":
    f = panaru()
    for folder in (OUT, os.path.join(ART, "textures")):
        f.skin.img.save(os.path.join(folder, "panaru_corda.png"))
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "personaggi", "panaru_corda", f.dictionary(), [("panaru_corda", f.skin.img)], "PanaruCordaModel")
        with open(CLIENT, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.shape("it.trapanimafia.personaggi.client", "PanaruMesh", DOC, entita_bb.geometry("create", code)))
        print(CLIENT)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("personaggi/panaru_corda", "dondola", t, v) for t, v in ((0, "front"), (1, "three-quarter"), (2, "left"))], cols=3)
    finally:
        mcp.close()
