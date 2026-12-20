#!/usr/bin/env python3
"""
The water tanker of the Protezione civile (phase 19 [UL-7]): the cab of the removal van painted blue, a white tank lying on the chassis with the blue and
yellow bands and «PROTEZIONE CIVILE» along both sides (the institution has its own name; no emblem), the amber beacon of a service vehicle on the roof,
the valve at the back with the hose that hangs from it. Textures drawn here, pixel by pixel; bones, boxes and clips made through the Blockbench MCP, and
what it exports is written into the mod as it is (AutobotteModels.java).

    python -P -E tools/gen_autobotte.py              textures, the project (art/blockbench/acqua), export, AutobotteModels.java
    python -P -E tools/gen_autobotte.py out.png      and a sheet with the tanker in its clips

Sixteen pixels to the metre, facing north (the front at -z), the ground at 0, the right side at +x. The clips: «fermo», the beacon turning; «eroga», the
valve open, the hose swinging a little and the water running out of it.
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
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "acqua")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "vehicles", "client", "AutobotteModels.java")

BLUE, WHITE, YELLOW, STEEL, WATER = hexc("#1F4E9C"), (240, 241, 238), hexc("#F2C518"), hexc("#9AA2A8"), (120, 180, 230, 200)
van.FONT.update({"E": "111100110100111", "Z": "111001010100111", "V": "101101101101010", "B": "110101110101110", "Q": "111101101111001"})
TANK_Z0, TANK_LEN, TANK_Y, TANK_D = -26, 70, 23, 26
AXLES = (-40, 26)


def blue(paint):
    """A paint of the van, its white made the blue of the Protezione civile: the same light and shade."""
    def p(side, i, j, w, h):
        c = paint(side, i, j, w, h)
        if c is None:
            return None
        r, g, b = c[:3]
        if abs(r - g) < 12 and abs(g - b) < 14 and r > 150:
            return shade(BLUE, r / van.WHITE[0]) + tuple(c[3:])
        return c
    return p


def tank_side(mirrored, height):
    """The flank of the tank: white, a blue band under the words and a thin yellow one under it, the words in blue."""
    def under(side, i, j, w, h):
        if j in (height - 8, height - 7):
            return shade(BLUE, 1.0)
        if j == height - 6:
            return YELLOW
        return shade(WHITE, 1.05 if j == 0 else 0.86 if j == h - 1 else 1.0 - 0.02 * (i % 9 == 8))
    return van.words("PROTEZIONE CIVILE", 1, BLUE, 1, height // 2 - 5, under, mirrored)


def tank_end(side, i, j, w, h):
    return shade(WHITE, 0.92 if (i + j) % 7 else 0.86)


def tanker():
    f = Figure(9600, 1024, 512, grain=0.02)
    f.bone("body", (0, 0, 0))
    f.box("body", "muso", (-16, 6, -54), (32, 11, 7), blue(van.muzzle))
    f.box("body", "cabina_bassa", (-16, 6, -47), (32, 11, 21), blue(van.cab_low))
    f.box("body", "cabina_alta", (-16, 17, -43), (32, 14, 17), blue(van.cab_high))
    f.bone("parabrezza", (0, 17, -47), "body", (16, 0, 0))
    f.box("parabrezza", "vetro_parabrezza", (-15, 17, -47.5), (30, 14, 1), van.windscreen)
    f.box("parabrezza", "montante_dx", (15, 17, -47.5), (1, 14, 4), blue(van.sheet_metal))
    f.box("parabrezza", "montante_sx", (-16, 17, -47.5), (1, 14, 4), None, like="montante_dx")
    for name, x in (("specchio_dx", 16.5), ("specchio_sx", -18.5)):
        f.box("body", name, (x, 19, -45), (2, 4, 1), lambda side, i, j, w, h: (150, 170, 184) if side == "back" else van.PLASTIC)
    f.box("body", "telaio", (-12, 5, -26), (24, 4, 74), lambda side, i, j, w, h: shade(van.DARK, 1.1 if side == "up" else 0.9))
    # the tank lying on the chassis: three boxes, the middle one the widest, the words on the middle one
    d = TANK_D
    for k, (wide, high) in enumerate(((d, d - 10), (d - 4, d - 4), (d - 10, d))):
        y0 = TANK_Y - high / 2
        paint = (lambda hh: (lambda side, i, j, w, h: tank_side(False, hh)(side, i, j, w, h) if side == "right" else tank_side(True, hh)(side, i, j, w, h)
                             if side == "left" else tank_end(side, i, j, w, h) if side in ("front", "back") else shade(WHITE, 1.06 if side == "up" else 0.5)))(int(high))
        f.box("body", "cisterna_%d" % k, (-wide / 2, y0, TANK_Z0), (wide, high, TANK_LEN), paint)
    f.box("body", "passerella", (-3, TANK_Y + d / 2, TANK_Z0 + 8), (6, 1, TANK_LEN - 16), lambda side, i, j, w, h: shade(STEEL, 1.1 if (i + j) % 2 else 0.9))
    f.box("body", "boccaporto", (-3, TANK_Y + d / 2 + 1, TANK_Z0 + 30), (6, 2, 6), lambda side, i, j, w, h: shade(STEEL, 1.05))
    f.box("body", "paraurti_davanti", (-17, 3, -55), (34, 4, 2), lambda side, i, j, w, h: shade(van.PLASTIC, 1.15 if side == "up" else 0.85 if j == h - 1 else 1.0))
    f.box("body", "targa_davanti", (-5, 4, -55.1), (10, 2, 0), van.plate)
    f.box("body", "paraurti_dietro", (-15, 3, TANK_Z0 + TANK_LEN), (30, 3, 2), lambda side, i, j, w, h: shade(van.PLASTIC, 1.0))
    for name, x in (("fanale_dx", 11), ("fanale_sx", -14)):
        f.box("body", name, (x, 6, TANK_Z0 + TANK_LEN + 0.5), (3, 3, 1), van.lamp, like=None if name == "fanale_dx" else "fanale_dx")
    # the beacon on the cab, amber, turning
    f.box("body", "lampeggiante_base", (-3, 31, -38), (6, 1, 4), lambda side, i, j, w, h: van.DARK)
    f.bone("lampeggiante", (0, 33, -36), "body")
    f.box("lampeggiante", "lampeggiante", (-2, 32, -38), (4, 3, 4), lambda side, i, j, w, h: veicoli.AMBER if (i + (side == "front")) % 2 else shade(veicoli.AMBER, 0.7))
    for k, z in enumerate(AXLES):
        for side, x in (("l", -13.5), ("r", 13.5)):
            veicoli.wheel(f, "wheel_%s%d" % (side, k), (x, van.WHEEL_Y, z), 5, 4 if k == 0 else 5, cover=(176, 180, 186))
    # the valve at the back and the hose hanging from it; the water, hidden till it runs
    f.box("body", "valvola", (-2, 9, TANK_Z0 + TANK_LEN), (4, 4, 3), lambda side, i, j, w, h: shade(STEEL, 1.1 if side == "up" else 0.9))
    f.box("body", "volantino", (-3, 10, TANK_Z0 + TANK_LEN + 3), (6, 1, 1), lambda side, i, j, w, h: (190, 40, 36))
    f.bone("tubo", (0, 10, TANK_Z0 + TANK_LEN + 3), "body")
    f.box("tubo", "tubo", (-1, 2, TANK_Z0 + TANK_LEN + 3), (2, 8, 2), lambda side, i, j, w, h: shade((40, 42, 46), 1.05 if j % 3 else 0.85))
    f.bone("getto", (0, 2, TANK_Z0 + TANK_LEN + 4), "tubo")
    f.box("getto", "getto", (-0.5, -1, TANK_Z0 + TANK_LEN + 3.5), (1, 3, 1), lambda side, i, j, w, h: WATER)
    hidden, shown = (0.02, 0.02, 0.02), (1, 1, 1)
    turning = {"lampeggiante": [(0, (0, 0, 0)), (0.5, (0, 180, 0)), (1, (0, 360, 0))]}
    f.clip("fermo", 1, dict(turning, **{"getto/scale": [(0, hidden)]}))
    f.clip("eroga", 2, dict(turning, tubo=[(0, (6, 0, 0)), (1, (-6, 0, 0)), (2, (6, 0, 0))],
                            **{"getto/scale": [(0, shown), (0.5, (1, 1.15, 1)), (1, shown), (1.5, (1, 1.15, 1)), (2, shown)]}))
    return f


DOC = """The water tanker of the Protezione civile as the Blockbench MCP exports it from art/blockbench/acqua/autobotte.bbmodel, geometry and clips, sixteen
pixels to the metre. Written by tools/gen_autobotte.py: change it there."""


if __name__ == "__main__":
    f = tanker()
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    f.skin.img.save(os.path.join(OUT, "autobotte.png"))
    f.skin.img.save(os.path.join(ART, "textures", "autobotte.png"))
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "acqua", "autobotte", f.dictionary(), [("autobotte", f.skin.img)], "AutobotteModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.vehicles.client", "AutobotteModels", DOC, geometry("autobotte", code) + "\n" + clips("AUTOBOTTE", f.dictionary())))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("acqua/autobotte", clip, t, view) for clip, t, view in (
                ("fermo", 0, "three-quarter"), ("fermo", 0, "right"), ("fermo", 0, "left"), ("eroga", 0.5, "back"), ("eroga", 1.2, "right"), ("fermo", 0, "front"))],
                cols=3)
    finally:
        mcp.close()
