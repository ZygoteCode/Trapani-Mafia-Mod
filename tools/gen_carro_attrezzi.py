#!/usr/bin/env python3
"""
The tow truck of the road assistance (phase 16: «il carro attrezzi che si vede arrivare»): the cab of the removal van in white with the red stripe, the
flashing amber bar on the roof, the steel flatbed with its ribs that slides back and tilts until its end touches the road, the winch at the front of it,
«SOCCORSO» on the skirts between the wheels. No brand, no telephone number. Textures drawn here, pixel by pixel; bones, boxes and clips made through the
Blockbench MCP, and what it exports is written into the mod as it is (SoccorsoModels.java).

    python -P -E tools/gen_carro_attrezzi.py            textures, the project (art/blockbench/soccorso), export, SoccorsoModels.java
    python -P -E tools/gen_carro_attrezzi.py out.png    and a sheet with the truck in its clips

Sixteen pixels to the metre, facing north (the front at -z), the ground at 0, the right side at +x. The clips: «viaggio», the bed down and the bar
flashing; «carica», the bed sliding back and tilting in a second and a half, and staying so while the car is winched up, the bar flashing.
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
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "soccorso")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "vehicles", "client", "SoccorsoModels.java")

RED, STEEL, RIB, AMBER, LAMP_OFF = hexc("#C0302A"), (118, 122, 128), (150, 154, 160), veicoli.AMBER, (120, 84, 40)
BED_Z0, BED_LEN, BED_Y = -24, 72, 11
REAR_WHEEL = 30


def cab_side_stripe(paint):
    """The van's cab with a red stripe along the sides, under the windows."""
    def p(side, i, j, w, h):
        if side in ("right", "left") and j in (h - 4, h - 3):
            return shade(RED, 1.04 if j == h - 4 else 0.92)
        return paint(side, i, j, w, h)
    return p


def bed(side, i, j, w, h):
    """The flatbed: steel with the ribs across it on top, the edge lighter."""
    if side == "up":
        return shade(RIB, 1.06) if j % 6 == 0 else shade(STEEL, 1.04 if i in (0, w - 1) else 1.0)
    if side == "down":
        return shade(STEEL, 0.5)
    return shade(STEEL, 1.1 if j == 0 else 0.86)


def skirt(mirrored):
    """The skirt between the wheels: white, the red stripe, «SOCCORSO»."""
    def under(side, i, j, w, h):
        z, y = van.flank_z(BED_Z0 + 2, 66, i), BED_Y - (j + 0.5)
        if van.well(z, y, REAR_WHEEL):
            return van.WELL
        if j == h - 1:
            return shade(RED, 0.9)
        return van.sheet_metal(side, i, j, w, h)
    return van.words("SOCCORSO", 1, RED, 17, 1, under, mirrored)


def truck():
    f = Figure(9400, 512, 256, grain=0.02)
    f.bone("body", (0, 0, 0))
    f.box("body", "muso", (-16, 6, -54), (32, 11, 7), van.muzzle)
    f.box("body", "cabina_bassa", (-16, 6, -47), (32, 11, 21), cab_side_stripe(van.cab_low))
    f.box("body", "cabina_alta", (-16, 17, -43), (32, 14, 17), van.cab_high)
    f.bone("parabrezza", (0, 17, -47), "body", (16, 0, 0))
    f.box("parabrezza", "vetro_parabrezza", (-15, 17, -47.5), (30, 14, 1), van.windscreen)
    f.box("parabrezza", "montante_dx", (15, 17, -47.5), (1, 14, 4), van.sheet_metal)
    f.box("parabrezza", "montante_sx", (-16, 17, -47.5), (1, 14, 4), None, like="montante_dx")
    for name, x in (("specchio_dx", 16.5), ("specchio_sx", -18.5)):
        f.box("body", name, (x, 19, -45), (2, 4, 1), lambda side, i, j, w, h: (150, 170, 184) if side == "back" else van.PLASTIC)
    # the flashing bar on the roof of the cab: the base, and two lamps that go on and off in turn
    f.box("body", "barra_base", (-10, 31, -38), (20, 1, 4), lambda side, i, j, w, h: van.DARK)
    for name, x in (("luce_dx", 3), ("luce_sx", -9)):
        f.bone(name, (x + 3, 32, -36), "body")
        f.box(name, name, (x, 32, -38), (6, 2, 4), lambda side, i, j, w, h: AMBER if side != "down" else LAMP_OFF)
    # the chassis behind the cab and the skirts with the lettering
    f.box("body", "telaio", (-12, 6, -26), (24, 4, 74), lambda side, i, j, w, h: shade(van.DARK, 1.1 if side == "up" else 0.9))
    f.box("body", "fiancata_dx", (16, 4, BED_Z0 + 2), (1, 7, 66), lambda side, i, j, w, h: skirt(False)(side, i, j, w, h) if side == "right" else van.sheet_metal(side, i, j, w, h))
    f.box("body", "fiancata_sx", (-17, 4, BED_Z0 + 2), (1, 7, 66), lambda side, i, j, w, h: skirt(True)(side, i, j, w, h) if side == "left" else van.sheet_metal(side, i, j, w, h))
    f.box("body", "paraurti_davanti", (-17, 3, -55), (34, 4, 2), lambda side, i, j, w, h: shade(van.PLASTIC, 1.15 if side == "up" else 0.85 if j == h - 1 else 1.0))
    f.box("body", "targa_davanti", (-5, 4, -55.1), (10, 2, 0), van.plate)
    for name, x, z, wide in (("wheel_fl", -13.5, van.FRONT_WHEEL, 4), ("wheel_fr", 13.5, van.FRONT_WHEEL, 4), ("wheel_rl", -13, REAR_WHEEL, 5), ("wheel_rr", 13, REAR_WHEEL, 5)):
        veicoli.wheel(f, name, (x, van.WHEEL_Y, z), 5, wide, cover=(176, 180, 186))
    # the bed, hinged at its front: it slides back and its end goes down to the road
    f.bone("pianale", (0, BED_Y, BED_Z0), "body")
    f.box("pianale", "piano", (-17, BED_Y, BED_Z0), (34, 2, BED_LEN), bed)
    for name, x in (("sponda_dx", 15), ("sponda_sx", -17)):
        f.box("pianale", name, (x, BED_Y + 2, BED_Z0), (2, 1, BED_LEN), lambda side, i, j, w, h: shade(RED, 1.08 if side == "up" else 0.9), like=None if name == "sponda_dx" else "sponda_dx")
    f.box("pianale", "testata", (-17, BED_Y + 2, BED_Z0), (34, 6, 2), lambda side, i, j, w, h: shade(STEEL, 0.92 if j % 2 else 1.04))
    f.box("pianale", "verricello", (-5, BED_Y + 2, BED_Z0 + 2), (10, 4, 4), lambda side, i, j, w, h: shade(van.DARK, 1.2 if (i + j) % 3 == 0 else 1.0))
    f.box("pianale", "fanale_dx", (14, BED_Y - 4, BED_Z0 + BED_LEN - 1), (3, 4, 1), van.lamp)
    f.box("pianale", "fanale_sx", (-17, BED_Y - 4, BED_Z0 + BED_LEN - 1), (3, 4, 1), None, like="fanale_dx")
    f.box("pianale", "targa_dietro", (-5, BED_Y - 3.5, BED_Z0 + BED_LEN + 0.1), (10, 2, 0), van.plate)
    flash = {"luce_dx/scale": [(0, (1, 1, 1)), (0.24, (1, 1, 1)), (0.25, (0.02, 0.02, 0.02)), (0.49, (0.02, 0.02, 0.02)), (0.5, (1, 1, 1))],
             "luce_sx/scale": [(0, (0.02, 0.02, 0.02)), (0.24, (0.02, 0.02, 0.02)), (0.25, (1, 1, 1)), (0.49, (1, 1, 1)), (0.5, (0.02, 0.02, 0.02))]}
    f.clip("viaggio", 0.5, dict(flash, pianale=[(0, (0, 0, 0))]))
    f.clip("carica", 0.5, dict(flash))
    f.clip("inclina", 1.5, {"pianale": [(0, (0, 0, 0)), (1.0, (0, 0, 0)), (1.5, (10, 0, 0))], "pianale/position": [(0, (0, 0, 0)), (1.0, (0, 0, 20)), (1.5, (0, 0, 20))]})
    return f


DOC = """The tow truck as the Blockbench MCP exports it from art/blockbench/soccorso/carro_attrezzi.bbmodel, geometry and clips, sixteen pixels to the metre.
Written by tools/gen_carro_attrezzi.py: change it there."""


if __name__ == "__main__":
    f = truck()
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    f.skin.img.save(os.path.join(OUT, "carro_attrezzi.png"))
    f.skin.img.save(os.path.join(ART, "textures", "carro_attrezzi.png"))
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "soccorso", "carro_attrezzi", f.dictionary(), [("carro_attrezzi", f.skin.img)], "CarroAttrezziModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.vehicles.client", "SoccorsoModels", DOC, geometry("carroAttrezzi", code) + "\n" + clips("CARRO", f.dictionary())))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("soccorso/carro_attrezzi", clip, t, view) for clip, t, view in (
                ("viaggio", 0, "three-quarter"), ("viaggio", 0, "right"), ("viaggio", 0.3, "left"), ("inclina", 1.45, "right"), ("inclina", 1.45, "three-quarter"), ("viaggio", 0, "back"))],
                cols=3)
    finally:
        mcp.close()
