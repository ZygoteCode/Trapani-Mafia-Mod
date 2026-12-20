#!/usr/bin/env python3
"""
The truck of the electricians of the public lighting (phase 19 [UL-33]): the cab of the removal van painted white with an orange band, «ILLUMINAZIONE
PUBBLICA» on the doors of the bed (no company, no brand), the folding boom on the bed with the basket at its end and the electrician in it, helmet and
orange vest, the amber beacon on the roof. Textures drawn here, pixel by pixel; bones, boxes and clips made through the Blockbench MCP, and what it
exports is written into the mod as it is (CestelloModels.java).

    python -P -E tools/gen_cestello.py              textures, the project (art/blockbench/luci), export, CestelloModels.java
    python -P -E tools/gen_cestello.py out.png      and a sheet with the truck in its clips

Sixteen pixels to the metre, facing north (the front at -z), the ground at 0, the right side at +x. The clips: «fermo», the boom folded on the bed and the
beacon turning; «sale», the boom unfolding up to the lamp in three seconds and staying there, the electrician working.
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
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "luci")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "vehicles", "client", "CestelloModels.java")

WHITE, ORANGE, YELLOW, STEEL, TROUSERS = (240, 241, 238), hexc("#E8752A"), hexc("#E9D24A"), hexc("#9AA2A8"), hexc("#2C3440")
van.FONT.update({"E": "111100110100111", "B": "110101110101110", "Z": "111001010100111", "M": "101111111101101", "V": "101101101101010"})
BED_Z0, BED_LEN = -26, 58
AXLES = (-40, 16)


LIVERIES = {"luci": (ORANGE, "ILLUMINAZIONE", "PUBBLICA", 12), "verde": (hexc("#3C8A3E"), "VERDE", "PUBBLICO", 12)}
LIVERY = ["luci"]


def white(paint):
    """A paint of the van with the band of its crew low on its flanks."""
    def p(side, i, j, w, h):
        c = paint(side, i, j, w, h)
        if c is None:
            return None
        if side in ("right", "left") and j in (h - 4, h - 3):
            return LIVERIES[LIVERY[0]][0]
        return c
    return p


def bed_side(mirrored):
    """The boards of the bed: white, the band of the crew at the bottom, its words on two lines."""
    band, first, second, offset = LIVERIES[LIVERY[0]]

    def under(side, i, j, w, h):
        if j in (h - 3, h - 2):
            return band
        return shade(WHITE, 1.04 if j == 0 else 0.86 if j == h - 1 else 1.0 - 0.03 * (i % 13 == 12))
    ink = shade(band, 0.8)
    return van.words(first, 1, ink, 2 if len(first) > 8 else 18, 1, van.words(second, 1, ink, offset, 7, under, mirrored), mirrored)


def truck():
    f = Figure(9700, 1024, 512, grain=0.02)
    f.bone("body", (0, 0, 0))
    f.box("body", "muso", (-16, 6, -54), (32, 11, 7), white(van.muzzle))
    f.box("body", "cabina_bassa", (-16, 6, -47), (32, 11, 21), white(van.cab_low))
    f.box("body", "cabina_alta", (-16, 17, -43), (32, 14, 17), white(van.cab_high))
    f.bone("parabrezza", (0, 17, -47), "body", (16, 0, 0))
    f.box("parabrezza", "vetro_parabrezza", (-15, 17, -47.5), (30, 14, 1), van.windscreen)
    f.box("parabrezza", "montante_dx", (15, 17, -47.5), (1, 14, 4), van.sheet_metal)
    f.box("parabrezza", "montante_sx", (-16, 17, -47.5), (1, 14, 4), None, like="montante_dx")
    for name, x in (("specchio_dx", 16.5), ("specchio_sx", -18.5)):
        f.box("body", name, (x, 19, -45), (2, 4, 1), lambda side, i, j, w, h: (150, 170, 184) if side == "back" else van.PLASTIC)
    f.box("body", "telaio", (-12, 5, -26), (24, 3, 60), lambda side, i, j, w, h: shade(van.DARK, 1.1 if side == "up" else 0.9))
    # the bed with its side boards, the words on them
    f.box("body", "pianale", (-17, 8, BED_Z0), (34, 2, BED_LEN), lambda side, i, j, w, h: shade(STEEL, 1.1 if side == "up" and (i + j) % 2 else 0.95))
    f.box("body", "sponda_dx", (16, 10, BED_Z0), (1, 15, BED_LEN), lambda side, i, j, w, h: bed_side(False)(side, i, j, w, h) if side == "right" else shade(WHITE, 0.9))
    f.box("body", "sponda_sx", (-17, 10, BED_Z0), (1, 15, BED_LEN), lambda side, i, j, w, h: bed_side(True)(side, i, j, w, h) if side == "left" else shade(WHITE, 0.9))
    f.box("body", "sponda_dietro", (-16, 10, BED_Z0 + BED_LEN - 1), (32, 8, 1), lambda side, i, j, w, h: LIVERIES[LIVERY[0]][0] if (i // 4) % 2 else WHITE)
    f.box("body", "paraurti_davanti", (-17, 3, -55), (34, 4, 2), lambda side, i, j, w, h: shade(van.PLASTIC, 1.15 if side == "up" else 0.85 if j == h - 1 else 1.0))
    f.box("body", "targa_davanti", (-5, 4, -55.1), (10, 2, 0), van.plate)
    f.box("body", "lampeggiante_base", (-3, 31, -38), (6, 1, 4), lambda side, i, j, w, h: van.DARK)
    f.bone("lampeggiante", (0, 33, -36), "body")
    f.box("lampeggiante", "lampeggiante", (-2, 32, -38), (4, 3, 4), lambda side, i, j, w, h: veicoli.AMBER if (i + (side == "front")) % 2 else shade(veicoli.AMBER, 0.7))
    for k, z in enumerate(AXLES):
        for side, x in (("l", -13.5), ("r", 13.5)):
            veicoli.wheel(f, "wheel_%s%d" % (side, k), (x, van.WHEEL_Y, z), 5, 4 if k == 0 else 5, cover=(176, 180, 186))
    # the turret and the boom: two arms, hinged, and the basket at the end, kept level
    f.box("body", "torretta", (-5, 10, BED_Z0 + 36), (10, 6, 10), lambda side, i, j, w, h: shade(STEEL, 1.05 if side == "up" else 0.9))
    f.bone("braccio_1", (0, 15, BED_Z0 + 41), "body")
    f.box("braccio_1", "braccio_1", (-2, 14, BED_Z0 + 6), (4, 3, 36), lambda side, i, j, w, h: ORANGE if side != "down" else shade(ORANGE, 0.7))
    f.bone("braccio_2", (0, 15.5, BED_Z0 + 7), "braccio_1")
    f.box("braccio_2", "braccio_2", (-1.5, 17, BED_Z0 + 7), (3, 3, 32), lambda side, i, j, w, h: shade(WHITE, 0.95))
    f.bone("cestello", (0, 18, BED_Z0 + 38), "braccio_2")
    basket = lambda side, i, j, w, h: shade(YELLOW, 1.0) if side != "up" else None  # noqa: E731
    f.box("cestello", "cestello", (-4, 12, BED_Z0 + 36), (8, 7, 7), basket)
    skin = hexc("#C99A72")
    f.box("cestello", "elettricista_busto", (-2, 19, BED_Z0 + 38), (4, 5, 3), lambda side, i, j, w, h: YELLOW if j in (1, 3) else ORANGE)
    f.box("cestello", "elettricista_testa", (-1.5, 24, BED_Z0 + 38), (3, 3, 3), lambda side, i, j, w, h: (240, 240, 236) if j == 0 else skin)
    f.bone("braccio_operaio", (3, 26, BED_Z0 + 39), "cestello")
    f.box("braccio_operaio", "elettricista_braccio", (2, 21, BED_Z0 + 38), (2, 6, 2), lambda side, i, j, w, h: skin if j < 2 else ORANGE)
    turning = {"lampeggiante": [(0, (0, 0, 0)), (0.5, (0, 180, 0)), (1, (0, 360, 0))]}
    f.clip("fermo", 1, dict(turning, braccio_1=[(0, (0, 0, 0))], braccio_2=[(0, (0, 0, 0))], cestello=[(0, (0, 0, 0))]))
    up = [(0, (0, 0, 0)), (3, (52, 0, 0)), (6, (52, 0, 0))]
    unfold = [(0, (0, 0, 0)), (3, (-118, 0, 0)), (6, (-118, 0, 0))]
    level = [(0, (0, 0, 0)), (3, (66, 0, 0)), (6, (66, 0, 0))]
    f.clip("sale", 6, dict(turning, braccio_1=up, braccio_2=unfold, cestello=level,
                           braccio_operaio=[(0, (0, 0, 0)), (3, (0, 0, 0)), (4, (-40, 0, 0)), (5, (-10, 0, 0)), (6, (-40, 0, 0))]))
    return f


DOC = """The truck of the electricians of the public lighting as the Blockbench MCP exports it from art/blockbench/luci/cestello.bbmodel, geometry and clips,
sixteen pixels to the metre. Written by tools/gen_cestello.py: change it there."""


if __name__ == "__main__":
    f = truck()
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    f.skin.img.save(os.path.join(OUT, "cestello.png"))
    f.skin.img.save(os.path.join(ART, "textures", "cestello.png"))
    # the green crew of the public gardens (phase 19 [UL-35]): the same truck, its own colours and words
    LIVERY[0] = "verde"
    truck().skin.img.save(os.path.join(OUT, "cestello_verde.png"))
    LIVERY[0] = "luci"
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "luci", "cestello", f.dictionary(), [("cestello", f.skin.img)], "CestelloModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.vehicles.client", "CestelloModels", DOC, geometry("cestello", code) + "\n" + clips("CESTELLO", f.dictionary())))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("luci/cestello", clip, t, view) for clip, t, view in (
                ("fermo", 0, "three-quarter"), ("fermo", 0, "right"), ("sale", 6, "right"), ("sale", 6, "three-quarter"), ("sale", 1.5, "left"), ("fermo", 0, "back"))],
                cols=3)
    finally:
        mcp.close()
