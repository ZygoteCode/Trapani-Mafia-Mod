#!/usr/bin/env python3
"""
The garbage truck of the door-to-door collection (phase 19 [UL-2]): a green compactor on three axles, «NETTEZZA DREPANO» on its sides (an invented company:
Drepano is the old name of the town), the cab of the removal van painted green, the hopper at the back with the lifter that takes a bin up and tips it,
the amber bar on the roof, and the two operators standing on the steps at the back in their orange vests, a hand on the grip. No brand, no number.
Textures drawn here, pixel by pixel; bones, boxes and clips made through the Blockbench MCP, and what it exports is written into the mod as it is
(RifiutiModels.java).

    python -P -E tools/gen_compattatore.py            textures, the project (art/blockbench/rifiuti), export, RifiutiModels.java
    python -P -E tools/gen_compattatore.py out.png    and a sheet with the truck in its clips

Sixteen pixels to the metre, facing north (the front at -z), the ground at 0, the right side at +x. The clips: «viaggio», the bar flashing; «svuota», the
lifter going up over the hopper and down again in two seconds and a half.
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
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "rifiuti")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "vehicles", "client", "RifiutiModels.java")

GREEN, BAND, ORANGE, YELLOW, TROUSERS = hexc("#2E7D46"), (238, 238, 233), hexc("#E8752A"), hexc("#E9D24A"), hexc("#2C3440")
van.FONT.update({"E": "111100110100111", "Z": "111001010100111"})
BODY_Z0, BODY_LEN, BODY_TOP = -26, 66, 44
AXLES = (-40, 16, 30)


def green(paint):
    """A paint of the van, its white made the green of the collection: the same light and shade."""
    def p(side, i, j, w, h):
        c = paint(side, i, j, w, h)
        if c is None:
            return None
        r, g, b = c[:3]
        if abs(r - g) < 12 and abs(g - b) < 14 and r > 150:
            return shade(GREEN, r / van.WHITE[0]) + tuple(c[3:])
        return c
    return p


def body_side(mirrored):
    def under(side, i, j, w, h):
        z, y = van.flank_z(BODY_Z0, BODY_LEN, i), BODY_TOP - (j + 0.5)
        for axle in AXLES[1:]:
            if van.well(z, y, axle):
                return van.WELL
        if j in (20, 21, 22):
            return shade(BAND, 1.04 if j == 20 else 0.92 if j == 22 else 1.0)
        if i % 11 == 10:
            return shade(GREEN, 0.9)
        return shade(GREEN, 1.06 if j == 0 else 0.84 if j == h - 1 else 1.0)
    return van.words("NETTEZZA DREPANO", 1, BAND, 1, 8, under, mirrored)


def hopper(side, i, j, w, h):
    if side == "back":
        if 2 <= i < w - 2 and 2 <= j < h // 2:
            return (24, 26, 28)  # the mouth of the hopper
        return shade(GREEN, 0.96 if j % 6 else 0.86)
    return shade(GREEN, 1.04 if side == "up" else 0.9)


def operator(f, name, x, z):
    """One of the two on the steps: trousers with the reflective bands, the orange vest, a cap; the arm up to the grip."""
    skin = hexc("#C99A72" if x > 0 else "#B5835C")
    f.bone(name, (x, 6, z), "body")
    trousers = lambda side, i, j, w, h: YELLOW if j in (3, 4) else TROUSERS  # noqa: E731
    f.box(name, name + "_gambe", (x - 2, 6, z - 1), (4, 8, 2), trousers)
    vest = lambda side, i, j, w, h: YELLOW if j in (2, 4) else ORANGE  # noqa: E731
    f.box(name, name + "_busto", (x - 2.5, 14, z - 1.5), (5, 6, 3), vest)
    f.box(name, name + "_testa", (x - 2, 20, z - 2), (4, 4, 4), lambda side, i, j, w, h: (40, 44, 52) if j == 0 else skin)
    f.box(name, name + "_braccio", (x + (2.5 if x > 0 else -4.5), 16, z - 1), (2, 8, 2), lambda side, i, j, w, h: skin if j < 2 else ORANGE)


def truck():
    f = Figure(9500, 512, 256, grain=0.02)
    f.bone("body", (0, 0, 0))
    f.box("body", "muso", (-16, 6, -54), (32, 11, 7), green(van.muzzle))
    f.box("body", "cabina_bassa", (-16, 6, -47), (32, 11, 21), green(van.cab_low))
    f.box("body", "cabina_alta", (-16, 17, -43), (32, 14, 17), green(van.cab_high))
    f.bone("parabrezza", (0, 17, -47), "body", (16, 0, 0))
    f.box("parabrezza", "vetro_parabrezza", (-15, 17, -47.5), (30, 14, 1), van.windscreen)
    f.box("parabrezza", "montante_dx", (15, 17, -47.5), (1, 14, 4), green(van.sheet_metal))
    f.box("parabrezza", "montante_sx", (-16, 17, -47.5), (1, 14, 4), None, like="montante_dx")
    for name, x in (("specchio_dx", 16.5), ("specchio_sx", -18.5)):
        f.box("body", name, (x, 19, -45), (2, 4, 1), lambda side, i, j, w, h: (150, 170, 184) if side == "back" else van.PLASTIC)
    f.box("body", "barra_base", (-10, 31, -38), (20, 1, 4), lambda side, i, j, w, h: van.DARK)
    for name, x in (("luce_dx", 3), ("luce_sx", -9)):
        f.bone(name, (x + 3, 32, -36), "body")
        f.box(name, name, (x, 32, -38), (6, 2, 4), lambda side, i, j, w, h: veicoli.AMBER if side != "down" else (120, 84, 40))
    f.box("body", "cassone", (-17, 8, BODY_Z0), (34, BODY_TOP - 8, BODY_LEN), lambda side, i, j, w, h: body_side(False)(side, i, j, w, h) if side == "right"
          else body_side(True)(side, i, j, w, h) if side == "left" else shade(GREEN, 1.05 if side == "up" else 0.5 if side == "down" else 0.95))
    f.box("body", "telaio", (-12, 5, -26), (24, 3, 80), lambda side, i, j, w, h: shade(van.DARK, 1.1 if side == "up" else 0.9))
    f.box("body", "tramoggia", (-16, 6, BODY_Z0 + BODY_LEN), (32, 26, 12), hopper)
    f.box("body", "paraurti_davanti", (-17, 3, -55), (34, 4, 2), lambda side, i, j, w, h: shade(van.PLASTIC, 1.15 if side == "up" else 0.85 if j == h - 1 else 1.0))
    f.box("body", "targa_davanti", (-5, 4, -55.1), (10, 2, 0), van.plate)
    for name, x in (("fanale_dx", 13), ("fanale_sx", -16)):
        f.box("body", name, (x, 26, BODY_Z0 + BODY_LEN + 12), (3, 5, 1), van.lamp, like=None if name == "fanale_dx" else "fanale_dx")
    # the steps at the back, and the two who ride on them
    for name, x in (("pedana_dx", 9), ("pedana_sx", -17)):
        f.box("body", name, (x, 4, BODY_Z0 + BODY_LEN + 12), (8, 2, 4), lambda side, i, j, w, h: shade((150, 154, 160), 1.1 if side == "up" and i % 2 else 0.95), like=None if name == "pedana_dx" else "pedana_dx")
    operator(f, "operatore_dx", 13, BODY_Z0 + BODY_LEN + 14)
    operator(f, "operatore_sx", -13, BODY_Z0 + BODY_LEN + 14)
    for k, z in enumerate(AXLES):
        for side, x in (("l", -13.5), ("r", 13.5)):
            veicoli.wheel(f, "wheel_%s%d" % (side, k), (x, van.WHEEL_Y, z), 5, 4 if k == 0 else 5, cover=(176, 180, 186))
    # the lifter: two arms and the cradle of the bin, hinged at the bottom of the hopper
    f.bone("sollevatore", (0, 10, BODY_Z0 + BODY_LEN + 12), "body")
    for name, x in (("braccio_dx", 5), ("braccio_sx", -7)):
        f.box("sollevatore", name, (x, 6, BODY_Z0 + BODY_LEN + 12), (2, 14, 2), lambda side, i, j, w, h: shade((120, 124, 130), 1.05 if j % 4 else 0.85), like=None if name == "braccio_dx" else "braccio_dx")
    f.box("sollevatore", "culla", (-7, 6, BODY_Z0 + BODY_LEN + 14), (14, 2, 6), lambda side, i, j, w, h: shade((120, 124, 130), 1.1 if side == "up" else 0.9))
    flash = {"luce_dx/scale": [(0, (1, 1, 1)), (0.24, (1, 1, 1)), (0.25, (0.02, 0.02, 0.02)), (0.49, (0.02, 0.02, 0.02)), (0.5, (1, 1, 1))],
             "luce_sx/scale": [(0, (0.02, 0.02, 0.02)), (0.24, (0.02, 0.02, 0.02)), (0.25, (1, 1, 1)), (0.49, (1, 1, 1)), (0.5, (0.02, 0.02, 0.02))]}
    f.clip("viaggio", 0.5, dict(flash, sollevatore=[(0, (0, 0, 0))]))
    f.clip("svuota", 2.5, {"sollevatore": [(0, (0, 0, 0)), (0.9, (-115, 0, 0)), (1.5, (-115, 0, 0)), (2.4, (0, 0, 0)), (2.5, (0, 0, 0))],
                           "operatore_dx": [(0, (0, 0, 0)), (1.2, (0, -20, 0)), (2.5, (0, 0, 0))]})
    return f


DOC = """The garbage truck as the Blockbench MCP exports it from art/blockbench/rifiuti/compattatore.bbmodel, geometry and clips, sixteen pixels to the metre.
Written by tools/gen_compattatore.py: change it there."""


if __name__ == "__main__":
    f = truck()
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    f.skin.img.save(os.path.join(OUT, "compattatore.png"))
    f.skin.img.save(os.path.join(ART, "textures", "compattatore.png"))
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "rifiuti", "compattatore", f.dictionary(), [("compattatore", f.skin.img)], "CompattatoreModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.vehicles.client", "RifiutiModels", DOC, geometry("compattatore", code) + "\n" + clips("COMPATTATORE", f.dictionary())))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("rifiuti/compattatore", clip, t, view) for clip, t, view in (
                ("viaggio", 0, "three-quarter"), ("viaggio", 0, "right"), ("viaggio", 0.3, "left"), ("svuota", 1.2, "right"), ("svuota", 1.2, "back"), ("viaggio", 0, "back"))],
                cols=3)
    finally:
        mcp.close()
