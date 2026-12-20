#!/usr/bin/env python3
"""
The lorry of the port (phase 19 [UL-27]): the tractor unit with its flat cab, the grille and the lamps, the mirrors on their arms, the fuel tank under the
door; the semi-trailer with the curtains drawn tight along its sides, their buckles and straps, the doors and the lamps at the back, the legs folded up,
three axles. No brand, no name: three colours of curtains, blue, grey, red. Textures drawn here, pixel by pixel; bones and boxes through the Blockbench MCP,
and what it exports goes into the mod as it is (PortoModels.java).

    python -P -E tools/gen_camion.py            textures, the project (art/blockbench/porto), export, PortoModels.java
    python -P -E tools/gen_camion.py out.png    and a sheet with the lorry from four sides

Sixteen pixels to the metre: fourteen metres long, two and a half wide, four high. Facing north (the front at -z), the ground at 0, the right side at +x.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
import gen_furgone as van  # noqa: E402
import gen_veicoli as veicoli  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import Figure, clips, geometry, hexc, shade  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "events", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "porto")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "events", "client", "PortoModels.java")
CURTAINS = [hexc("#2F5C9A"), hexc("#8C9196"), hexc("#A8342C")]
CAB = (232, 232, 228)
DARK, PLASTIC, STEEL = (34, 35, 38), (58, 60, 64), (150, 156, 160)
CAB_Z0, CAB_LEN, CAB_Y0, CAB_H = -112, 30, 16, 42
TRAILER_Z0, TRAILER_LEN, TRAILER_Y0, TRAILER_H = -80, 194, 20, 60


def metal(c):
    return lambda side, i, j, w, h: shade(c, {"up": 1.06, "down": 0.6}.get(side, 1.0) * (0.86 if j == h - 1 and side not in ("up", "down") else 1.0))


def cab(side, i, j, w, h):
    if side == "front":
        if 4 <= j <= 17 and 2 <= i <= w - 3:  # the windscreen
            return van.GLASS_STREAK if (i + 2 * j) % 13 in (5, 6) else van.GLASS_DARK
        if 24 <= j <= 34 and 6 <= i <= w - 7:  # the grille
            return DARK if j % 2 == 0 else (52, 54, 58)
        a = min(i, w - 1 - i)
        if 35 <= j <= 38 and 2 <= a <= 6:
            return veicoli.SPARK if (a, j) == (4, 36) else veicoli.LAMP
        return shade(CAB, 1.0)
    if side in ("right", "left"):
        if 5 <= j <= 16 and 2 <= i <= 14:
            return van.GLASS_STREAK if (i + j) % 9 in (3, 4) else van.GLASS_DARK
        if i == 16:
            return shade(CAB, 0.8)
        if j == 26 and 9 <= i <= 12:
            return PLASTIC
    if side == "up":
        return shade(CAB, 1.05)
    return shade(CAB, 0.97 if j > 30 else 1.0)


def curtain(colour, mirrored):
    def paint(side, i, j, w, h):
        if side in ("right", "left"):
            if j in (0, h - 1):
                return shade(STEEL, 0.9)
            k = (w - 1 - i) if mirrored else i
            if k % 24 == 0:
                return shade(colour, 0.7)  # the straps
            if k % 24 == 12 and j in (h - 5, h - 4):
                return STEEL  # the buckles
            return shade(colour, 1.0 + 0.04 * ((k // 3) % 2) - 0.03 * (j > h - 6))
        if side == "up":
            return shade(colour, 1.05)
        if side == "back":
            if abs(i - w / 2 + 0.5) < 0.6:
                return shade(STEEL, 0.75)
            if j in (h // 2, h // 2 + 1) and abs(i - w / 2 + 0.5) in (2.5, 3.5):
                return DARK
            return shade(STEEL, 1.0 - 0.04 * (j % 12 == 0))
        if side == "front":
            return shade(STEEL, 0.85)
        return shade(DARK, 1.0)
    return paint


def lorry(k):
    f = Figure(9800 + k, 1024, 1024, grain=0.02)
    colour = CURTAINS[k]
    f.bone("body", (0, 0, 0))
    f.box("body", "cabina", (-18, CAB_Y0, CAB_Z0), (36, CAB_H, CAB_LEN), cab)
    f.box("body", "spoiler", (-17, CAB_Y0 + CAB_H, CAB_Z0 + 6), (34, 10, 22), metal(shade(CAB, 0.95)))
    f.box("body", "paraurti", (-18, 9, CAB_Z0 - 2), (36, 7, 3), metal(PLASTIC))
    f.box("body", "gradini", (-19, 6, CAB_Z0 + 4), (38, 3, 10), metal(DARK))
    f.box("body", "telaio", (-11, 8, CAB_Z0), (22, 6, 70), metal(DARK))
    f.box("body", "serbatoio", (11, 8, CAB_Z0 + 32), (7, 8, 16), metal(STEEL))
    for name, x in (("specchio_dx", 19), ("specchio_sx", -22)):
        f.box("body", name, (x, CAB_Y0 + 22, CAB_Z0 + 2), (3, 10, 2), lambda side, i, j, w, h: (150, 170, 184) if side == "back" else PLASTIC)
    f.box("body", "ralla", (-8, 15, CAB_Z0 + 46), (16, 3, 16), metal(DARK))
    # the semi-trailer
    f.box("body", "rimorchio", (-20, TRAILER_Y0, TRAILER_Z0), (40, TRAILER_H, TRAILER_LEN), lambda side, i, j, w, h: curtain(colour, side == "left")(side, i, j, w, h))
    f.box("body", "telaio_rimorchio", (-18, TRAILER_Y0 - 4, TRAILER_Z0), (36, 4, TRAILER_LEN), metal(DARK))
    f.box("body", "paracicli_dx", (19, 8, TRAILER_Z0 + 60), (1, 8, 70), metal(shade(STEEL, 0.8)))
    f.box("body", "paracicli_sx", (-20, 8, TRAILER_Z0 + 60), (1, 8, 70), metal(shade(STEEL, 0.8)))
    for name, x in (("zampa_dx", 12), ("zampa_sx", -14)):
        f.box("body", name, (x, 6, TRAILER_Z0 + 40), (2, 10, 2), metal(STEEL))
    f.box("body", "paraurti_dietro", (-19, 8, TRAILER_Z0 + TRAILER_LEN - 1), (38, 4, 3), metal(PLASTIC))
    f.box("body", "fanale_dx", (14, 12, TRAILER_Z0 + TRAILER_LEN + 1.5), (4, 3, 1), van.lamp)
    f.box("body", "fanale_sx", (-18, 12, TRAILER_Z0 + TRAILER_LEN + 1.5), (4, 3, 1), None, like="fanale_dx")
    f.box("body", "targa_dietro", (-5, 8.4, TRAILER_Z0 + TRAILER_LEN + 2.1), (10, 2, 0), van.plate)
    axles = [("anteriore", CAB_Z0 + 10, 4), ("motrice", CAB_Z0 + 50, 5)] + [("rimorchio_%d" % n, TRAILER_Z0 + 150 + n * 17, 5) for n in range(3)]
    for name, z, wide in axles:
        for side, x in (("l", -16), ("r", 16)):
            veicoli.wheel(f, "wheel_%s_%s" % (side, name), (x, 8, z), 8, wide, cover=(176, 180, 186))
    return f


DOC = """The lorry of the port as the Blockbench MCP exports it from art/blockbench/porto/camion.bbmodel, sixteen pixels to the metre. Written by
tools/gen_camion.py: change it there."""


if __name__ == "__main__":
    figures = [lorry(k) for k in range(len(CURTAINS))]
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    for k, f in enumerate(figures):
        f.skin.img.save(os.path.join(OUT, "camion_%d.png" % k))
        f.skin.img.save(os.path.join(ART, "textures", "camion_%d.png" % k))
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "porto", "camion", figures[0].dictionary(), [("camion_%d" % k, f.skin.img) for k, f in enumerate(figures)], "CamionModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.events.client", "PortoModels", DOC, geometry("camion", code)))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("porto/camion", None, 0, view) for view in ("three-quarter", "right", "back", "front")], cols=2)
    finally:
        mcp.close()
