#!/usr/bin/env python3
"""
The van of the couriers (phase 19 [UL-9]): a panel van shorter and lower than the removal one, white, with the band and the name of one of three invented
firms down both sides — «Spedizioni Ponente» orange, «Corriere Grecale» green, «Pacchi Levante» red — and no telephone number; the side door that slides
back along its rail, and inside the shelves of parcels. The cab is that of tools/gen_furgone.py. Textures drawn here, pixel by pixel; bones, boxes and
clips made through the Blockbench MCP, and what it exports is written into the mod as it is (CorriereModels.java).

    python -P -E tools/gen_corriere.py            textures, the project (art/blockbench/corrieri), export, CorriereModels.java
    python -P -E tools/gen_corriere.py out.png    and a sheet with the van in its clips

Sixteen pixels to the metre: five metres and a half long, two wide, two metres and a half high. Facing north (the front at -z), the ground at 0, the right
side at +x. The clips: «chiuso», the door shut; «aperto», the side door sliding back along the flank.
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
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "corrieri")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "events", "client", "CorriereModels.java")

van.FONT.update({"E": "111100110100111", "Z": "111001010100111", "V": "101101101101010", "P": "110101110100100", "N": "110101101101101", "U": "101101101101111",
                 "M": "101111111101101", "F": "111100110100100",
                 "G": "111100101101111", "R": "110101110101101", "T": "111010010010010", "A": "010101111101101", "I": "111010010010111"})
# the three firms: the name big, the word small, the colour of the band
FIRMS = [("PONENTE", "SPEDIZIONI", hexc("#E07A1F")), ("GRECALE", "CORRIERE", hexc("#2E8B57")), ("LEVANTE", "PACCHI", hexc("#C0392B")),
         # the van of the morning supplies to the shops (phase 19 [UL-12]): no firm, the goods it carries
         ("FORNITURE", "ALIMENTARI", hexc("#8A5A2B"))]
BOX_Z0, BOX_LEN, BOX_TOP = -26, 62, 38
REAR_WHEEL = 24
DOOR_Z0, DOOR_LEN = -26, 14


def box_side(firm, mirrored):
    name, word, colour = FIRMS[firm]

    def under(side, i, j, w, h):
        z, y = van.flank_z(BOX_Z0, BOX_LEN, i), BOX_TOP - (j + 0.5)
        if van.well(z, y, REAR_WHEEL):
            return van.WELL
        if 20 <= j <= 22:
            return shade(colour, 1.08 if j == 20 else 0.9 if j == 22 else 1.0)
        if i % 14 == 13:
            return shade(van.WHITE, 0.93)
        return van.sheet_metal(side, i, j, w, h)
    # on the right the side door takes the front of the flank: the words keep to the back of it; a long name is written smaller
    big = 2 if len(name) <= 7 else 1
    return van.words(name, big, colour, (6 if mirrored else 0) + (0 if big == 2 else 4), 7 if big == 2 else 10, van.words(word, 1, shade(colour, 0.7), 8 if mirrored else 2, 25, under,
                     mirrored), mirrored)


def parcels(i, j, w, h):
    """The back of the box through the open side door: shelves of parcels."""
    y = BOX_TOP - (j + 0.5)
    if y < 8:
        return shade((96, 92, 86), 0.9)
    if int(y) in (16, 25):
        return shade((150, 150, 150), 1.0)
    return van.CARDBOARD[(i // 4 + int(y) // 9) % 3] if (i % 4) and int(y) % 9 not in (0,) else shade(van.WALL, 1.0)


def back(side, i, j, w, h):
    if side != "back":
        return van.sheet_metal(side, i, j, w, h)
    x, y = -17 + i + 0.5, BOX_TOP - (j + 0.5)
    if abs(x) < 0.6 and 8 < y < 36:
        return shade(van.WHITE, 0.82)
    if y < 8:
        return van.PLASTIC
    if 2 < abs(x) < 6 and 18 < y < 20:
        return (70, 72, 76)
    return van.sheet_metal(side, i, j, w, h)


def door(firm):
    """The side door: the band of the firm across it, the handle, the bare sheet inside."""
    colour = FIRMS[firm][2]

    def paint(side, i, j, w, h):
        if side == "left":
            return shade((150, 152, 156), 0.95 if j % 8 == 0 else 1.0)
        if side != "right":
            return van.sheet_metal(side, i, j, w, h)
        if 20 - 6 <= j <= 22 - 6:
            return shade(colour, 1.0)
        if j == 10 and i in (2, 3):
            return (70, 72, 76)
        return van.sheet_metal(side, i, j, w, h)
    return paint


def courier(firm):
    f = Figure(9700 + firm, 512, 512, grain=0.02)
    f.bone("body", (0, 0, 0))
    f.box("body", "muso", (-16, 6, -54), (32, 11, 7), van.muzzle)
    f.box("body", "cabina_bassa", (-16, 6, -47), (32, 11, 21), van.cab_low)
    f.box("body", "cabina_alta", (-16, 17, -43), (32, 14, 17), van.cab_high)
    f.bone("parabrezza", (0, 17, -47), "body", (16, 0, 0))
    f.box("parabrezza", "vetro_parabrezza", (-15, 17, -47.5), (30, 14, 1), van.windscreen)
    f.box("parabrezza", "montante_dx", (15, 17, -47.5), (1, 14, 4), van.sheet_metal)
    f.box("parabrezza", "montante_sx", (-16, 17, -47.5), (1, 14, 4), None, like="montante_dx")
    for name, x in (("specchio_dx", 16.5), ("specchio_sx", -18.5)):
        f.box("body", name, (x, 19, -45), (2, 4, 1), lambda side, i, j, w, h: (150, 170, 184) if side == "back" else van.PLASTIC)
    f.box("body", "cassone", (-17, 6, BOX_Z0), (34, BOX_TOP - 6, BOX_LEN), lambda side, i, j, w, h: box_side(firm, False)(side, i, j, w, h) if side == "right"
          else box_side(firm, True)(side, i, j, w, h) if side == "left" else back(side, i, j, w, h))
    # what one sees through the side door when it is open: the parcels on their shelves
    f.box("body", "scaffale", (16.2, 7, DOOR_Z0 + 1), (0, BOX_TOP - 9, DOOR_LEN - 2), lambda side, i, j, w, h: parcels(i, j, w, h) if side == "right" else None)
    f.box("body", "paraurti_davanti", (-17, 3, -55), (34, 4, 2), lambda side, i, j, w, h: shade(van.PLASTIC, 1.15 if side == "up" else 0.85 if j == h - 1 else 1.0))
    f.box("body", "paraurti_dietro", (-16, 3, BOX_Z0 + BOX_LEN), (32, 3, 3), lambda side, i, j, w, h: shade(van.PLASTIC, 1.15 if side == "up" else 0.85 if j == h - 1 else 1.0))
    f.box("body", "targa_davanti", (-5, 4, -55.1), (10, 2, 0), van.plate)
    f.box("body", "targa_dietro", (-5, 3.6, BOX_Z0 + BOX_LEN + 3.1), (10, 2, 0), van.plate)
    f.box("body", "fanale_dx", (15, 9, BOX_Z0 + BOX_LEN), (2, 7, 1), van.lamp)
    f.box("body", "fanale_sx", (-17, 9, BOX_Z0 + BOX_LEN), (2, 7, 1), None, like="fanale_dx")
    for name, x, z, wide in (("wheel_fl", -13.5, van.FRONT_WHEEL, 4), ("wheel_fr", 13.5, van.FRONT_WHEEL, 4), ("wheel_rl", -13, REAR_WHEEL, 5), ("wheel_rr", 13, REAR_WHEEL, 5)):
        veicoli.wheel(f, name, (x, van.WHEEL_Y, z), 5, wide, cover=(176, 180, 186))
    # the side door on the right, on its rail: shut, it covers the shelves; open, it slides back along the flank
    f.bone("porta_lato", (17, 8, DOOR_Z0), "body")
    f.box("porta_lato", "anta_lato", (17, 8, DOOR_Z0), (1, BOX_TOP - 10, DOOR_LEN), door(firm))
    f.clip("chiuso", 1, {"porta_lato/position": [(0, (0, 0, 0))]})
    f.clip("aperto", 1.2, {"porta_lato/position": [(0, (0, 0, 0)), (0.3, (0.8, 0, 0)), (1.2, (0.8, 0, 15))]})
    return f


DOC = """The van of the couriers as the Blockbench MCP exports it from art/blockbench/corrieri/furgone_corriere.bbmodel, geometry and clips, sixteen pixels
to the metre. Written by tools/gen_corriere.py: change it there."""


if __name__ == "__main__":
    figures = [courier(k) for k in range(len(FIRMS))]
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    for k, f in enumerate(figures):
        f.skin.img.save(os.path.join(OUT, "furgone_corriere_%d.png" % k))
        f.skin.img.save(os.path.join(ART, "textures", "furgone_corriere_%d.png" % k))
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "corrieri", "furgone_corriere", figures[0].dictionary(), [("furgone_corriere_%d" % k, f.skin.img) for k, f in enumerate(figures)],
                               "FurgoneCorriereModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.events.client", "CorriereModels", DOC, geometry("corriere", code) + "\n" + clips("CORRIERE", figures[0].dictionary())))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("corrieri/furgone_corriere", clip, t, view) for clip, t, view in (
                ("chiuso", 0, "three-quarter"), ("aperto", 1.2, "right"), ("chiuso", 0, "left"), ("chiuso", 0, "back"))], cols=2)
    finally:
        mcp.close()
