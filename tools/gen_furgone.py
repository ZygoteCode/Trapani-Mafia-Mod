#!/usr/bin/env python3
"""
The removal van (phase 16 [NC-28]): the white box van that comes to the front door on the morning of a move, for who arrives in Trapani and for who
leaves it. A cab with its windscreen, the tall box behind with «TRASLOCHI» on both sides and «DA CASA A CASA» under the blue stripe, no brand, no
telephone number; the two back doors open wide on hinges at the corners, and behind them the load: boxes, a wrapped frame, a mattress in its plastic.
Textures drawn here, pixel by pixel; bones, boxes and clips made through the Blockbench MCP, and what it exports is written into the mod as it is
(TraslochiModels.java), so the project and the game never differ.

    python -P -E tools/gen_furgone.py            textures, the project (art/blockbench/traslochi), export, TraslochiModels.java
    python -P -E tools/gen_furgone.py out.png    and a sheet with the van in its clips

Sixteen pixels to the metre: six metres long, two wide, two metres sixty high. Facing north (the front at -z), the ground at 0, the right side at +x.
The clips: «chiuso», the doors shut; «aperto», the doors swinging open in a second and staying open against the sides.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
import gen_veicoli as veicoli  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import Figure, clips, geometry, hexc, mix, shade  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "events", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "traslochi")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "events", "client", "TraslochiModels.java")

WHITE = (238, 238, 233)
BLUE, INK = hexc("#2A5CA4"), hexc("#1F3E78")
PLASTIC, DARK, WELL = (58, 60, 64), (36, 37, 41), (24, 24, 26)
GLASS_DARK, GLASS_STREAK = (56, 72, 88), (120, 146, 166)
CARDBOARD = [hexc("#B98A55"), hexc("#A97B4A"), hexc("#C49A66")]
KRAFT, WRAP, WALL = hexc("#9C7A52"), (204, 212, 218), (38, 38, 42)
# the letters of tools/gen_veicoli.py, and those the words of a removal van need besides
FONT = dict(veicoli.FONT)
FONT.update({"S": "111100111001111", "L": "100100100100111", "O": "111101101101111", "C": "111100100100111", "H": "101101111101101", "D": "110101101101110"})

# where the box begins and ends along the van, where the wheels turn
BOX_Z0, BOX_LEN, BOX_TOP = -26, 72, 42
FRONT_WHEEL, REAR_WHEEL, WHEEL_Y = -40, 32, 5


def words(text, scale, colour, left, top, under, mirrored=False):
    """Letters of three pixels by five, each pixel scale by scale, one pixel apart, over another painter. On the left side the letters run the
    other way, so that they read from the front to the back for whoever stands there, as they do on a real van."""
    cell = 3 * scale + 1

    def paint(side, i, j, w, h):
        k = (w - 1 - i if mirrored else i) - left
        row = j - top
        if 0 <= row < 5 * scale and 0 <= k < cell * len(text):
            col = (k % cell) // scale
            if k % cell < 3 * scale and FONT[text[k // cell]][(row // scale) * 3 + col] == "1":
                return colour
        return under(side, i, j, w, h) if callable(under) else under
    return paint


def flank_z(at_z, depth, i):
    """The z of the middle of pixel i of a side: i runs from the back to the front."""
    return at_z + depth - (i + 0.5)


def well(z, y, wheel_z):
    """The dark round over a wheel, where the body is cut for it."""
    return y > 6 and math.hypot(z - wheel_z, y - WHEEL_Y) < 6.4


def sheet_metal(side, i, j, w, h):
    return shade(WHITE, 1.05 if side == "up" else 0.5 if side == "down" else 1.06 if j == 0 else 0.84 if j == h - 1 and h > 2 else 1.0)


def box_side(mirrored):
    def under(side, i, j, w, h):
        z, y = flank_z(BOX_Z0, BOX_LEN, i), BOX_TOP - (j + 0.5)
        if well(z, y, REAR_WHEEL):
            return WELL
        if 22 <= j <= 24:
            return shade(BLUE, 1.06 if j == 22 else 0.92 if j == 24 else 1.0)
        if i % 12 == 11:  # the seams of the panels
            return shade(WHITE, 0.93)
        return sheet_metal(side, i, j, w, h)
    return words("TRASLOCHI", 2, INK, 5, 7, words("DA CASA A CASA", 1, BLUE, 8, 28, under, mirrored), mirrored)


def inside(i, j, w, h):
    """The back of the box as seen through the open doors: the load against the dark walls."""
    x, y = -17 + i + 0.5, BOX_TOP - (j + 0.5)
    if y < 9:
        return shade((96, 92, 86), 1.0 - 0.04 * (9 - y))  # the floor of plywood
    def rect(x0, y0, x1, y1):
        return x0 <= x < x1 and y0 <= y < y1
    if rect(5, 9, 14, 39):  # a mattress standing in its plastic, quilted
        return shade(WRAP, 1.08 if (i + j) % 5 == 0 else 0.9 if x > 13 or y > 38 else 1.0)
    if rect(1, 9, 5, 27):  # a picture wrapped in brown paper
        return shade(KRAFT, 0.86 if x > 4 else 1.0)
    for k, (x0, y0, x1, y1) in enumerate(((-14, 9, -5, 17), (-13, 17, -6, 24), (-5, 9, 1, 15), (-12, 24, -7, 29))):
        if rect(x0, y0, x1, y1):
            c = CARDBOARD[k % 3]
            return shade(c, 1.1 if y >= y1 - 1 else 0.82 if x >= x1 - 1 else 1.0)
    return shade(WALL, 1.0 + 0.05 * math.sin(x * 1.9) - 0.006 * (y - 9))


def back_of_box(side, i, j, w, h):
    if side != "back":
        return sheet_metal(side, i, j, w, h)
    x, y = -17 + i + 0.5, BOX_TOP - (j + 0.5)
    if abs(x) > 15 or y > 40:  # the frame round the doors
        return shade(WHITE, 0.96 if abs(x) > 16 else 1.0)
    if y < 8:
        return PLASTIC
    return inside(i, j, w, h)


def door(right):
    """A back door: outside white with the handle by the middle, inside the bare grey sheet."""
    def paint(side, i, j, w, h):
        if side == "front":
            return shade((150, 152, 156), 0.95 if j % 8 == 0 else 1.0)
        if side != "back":
            return sheet_metal(side, i, j, w, h)
        middle = 0 if right else w - 1  # of the back face i = 0 is the left of who looks at it
        a = abs(i - middle)
        if a == 0:
            return shade(WHITE, 0.82)  # where the two doors meet
        if a in (1, 2) and j in (14, 15):
            return (70, 72, 76)
        if j in (4, 27) and 2 < a < w - 2:
            return shade(WHITE, 0.94)  # the ribs pressed in the sheet
        return sheet_metal(side, i, j, w, h)
    return paint


def lamp(side, i, j, w, h):
    if side != "back":
        return PLASTIC
    return veicoli.AMBER if j < 2 else (240, 238, 230, 254) if j == h - 1 else veicoli.RED


def muzzle(side, i, j, w, h):
    if side == "up":
        return shade(WHITE, 1.05 if j > 1 else 0.96)
    if side != "front":
        return sheet_metal(side, i, j, w, h)
    a = min(i, w - 1 - i)
    if a == 0 and 1 <= j <= 3:
        return veicoli.AMBER
    if 1 <= a <= 6 and 1 <= j <= 3:
        return veicoli.SPARK if (a, j) == (3, 2) else veicoli.LAMP if a != 1 else veicoli.CHROME
    if a >= 8 and 2 <= j <= 6:
        return DARK if j % 2 == 0 else (52, 54, 58)  # the slats of the grille
    if a >= 9 and j in (8, 9):
        return (30, 30, 34)  # the air intake under it
    return sheet_metal(side, i, j, w, h)


def cab_low(side, i, j, w, h):
    if side == "up":
        return DARK  # the cowl under the windscreen
    if side in ("right", "left"):
        z, y = flank_z(-47, 21, i), 17 - (j + 0.5)
        if well(z, y, FRONT_WHEEL):
            return WELL
        if abs(z + 33) < 0.5:
            return shade(WHITE, 0.8)  # the back edge of the door
        if j == 3 and -36 < z < -33:
            return (70, 72, 76)  # the handle
    return sheet_metal(side, i, j, w, h)


def cab_high(side, i, j, w, h):
    if side == "front":
        return (30, 32, 36)
    if side in ("right", "left"):
        z, y = flank_z(-43, 17, i), 31 - (j + 0.5)
        if -42 < z < -33.5 and 18.5 < y < 29:
            return GLASS_STREAK if (i + j) % 9 in (3, 4) else GLASS_DARK
        if abs(z + 33) < 0.5:
            return shade(WHITE, 0.8)
    return sheet_metal(side, i, j, w, h)


def windscreen(side, i, j, w, h):
    if side in ("front", "back"):
        if i in (0, w - 1) or j in (0, h - 1):
            return DARK
        return GLASS_STREAK if (i + 2 * j) % 13 in (5, 6) else GLASS_DARK
    return DARK


def plate(side, i, j, w, h):
    return (48, 70, 150) if i in (0, w - 1) else WHITE


def van():
    f = Figure(9300, 256, 256, grain=0.02)
    f.bone("body", (0, 0, 0))
    f.box("body", "muso", (-16, 6, -54), (32, 11, 7), muzzle)
    f.box("body", "cabina_bassa", (-16, 6, -47), (32, 11, 21), cab_low)
    f.box("body", "cabina_alta", (-16, 17, -43), (32, 14, 17), cab_high)
    f.bone("parabrezza", (0, 17, -47), "body", (16, 0, 0))
    f.box("parabrezza", "vetro_parabrezza", (-15, 17, -47.5), (30, 14, 1), windscreen)
    f.box("parabrezza", "montante_dx", (15, 17, -47.5), (1, 14, 4), sheet_metal)
    f.box("parabrezza", "montante_sx", (-16, 17, -47.5), (1, 14, 4), None, like="montante_dx")
    for name, x in (("specchio_dx", 16.5), ("specchio_sx", -18.5)):
        f.box("body", name, (x, 19, -45), (2, 4, 1), lambda side, i, j, w, h: (150, 170, 184) if side == "back" else PLASTIC)
    f.box("body", "cassone", (-17, 6, BOX_Z0), (34, 36, BOX_LEN), lambda side, i, j, w, h: box_side(False)(side, i, j, w, h) if side == "right"
          else box_side(True)(side, i, j, w, h) if side == "left" else back_of_box(side, i, j, w, h))
    f.box("body", "paraurti_davanti", (-17, 3, -55), (34, 4, 2), lambda side, i, j, w, h: shade(PLASTIC, 1.15 if side == "up" else 0.85 if j == h - 1 else 1.0))
    f.box("body", "paraurti_dietro", (-16, 3, 46), (32, 3, 3), lambda side, i, j, w, h: shade(PLASTIC, 1.15 if side == "up" else 0.85 if j == h - 1 else 1.0))
    f.box("body", "targa_davanti", (-5, 4, -55.1), (10, 2, 0), plate)
    f.box("body", "targa_dietro", (-5, 3.6, 49.1), (10, 2, 0), plate)
    f.box("body", "fanale_dx", (15, 9, 46), (2, 7, 1), lamp)
    f.box("body", "fanale_sx", (-17, 9, 46), (2, 7, 1), None, like="fanale_dx")
    for name, x, z, wide in (("wheel_fl", -13.5, FRONT_WHEEL, 4), ("wheel_fr", 13.5, FRONT_WHEEL, 4), ("wheel_rl", -13, REAR_WHEEL, 5), ("wheel_rr", 13, REAR_WHEEL, 5)):
        veicoli.wheel(f, name, (x, WHEEL_Y, z), 5, wide, cover=(176, 180, 186))
    # the back doors, hinged at the corners of the box
    f.bone("porta_dx", (15, 8, 46.5), "body")
    f.box("porta_dx", "anta_dx", (0, 8, 46), (15, 32, 1), door(True))
    f.bone("porta_sx", (-15, 8, 46.5), "body")
    f.box("porta_sx", "anta_sx", (-15, 8, 46), (15, 32, 1), door(False))
    f.clip("chiuso", 1, {"porta_dx": [(0, (0, 0, 0))], "porta_sx": [(0, (0, 0, 0))]})
    f.clip("aperto", 1.5, {"porta_dx": [(0, (0, 0, 0)), (0.9, (0, 104, 0)), (1.1, (0, 100, 0)), (1.5, (0, 101, 0))],
                           "porta_sx": [(0, (0, 0, 0)), (0.9, (0, -104, 0)), (1.1, (0, -100, 0)), (1.5, (0, -101, 0))]})
    return f


def traduzioni(img):
    """The same van seen from afar as the one of the penitentiary police (tools/mezzi_furgoni.py): what is white is dark blue."""
    out = img.convert("RGBA")
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a and max(r, g, b) - min(r, g, b) < 24 and r > 150:
                px[x, y] = (34 * r // 238, 56 * g // 238, 92 * b // 233, a)
    return out


DOC = """The removal van as the Blockbench MCP exports it from art/blockbench/traslochi/furgone_traslochi.bbmodel, geometry and clips, sixteen pixels
to the metre. Written by tools/gen_furgone.py: change it there."""


if __name__ == "__main__":
    f = van()
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    f.skin.img.save(os.path.join(OUT, "furgone_traslochi.png"))
    f.skin.img.save(os.path.join(ART, "textures", "furgone_traslochi.png"))
    traduzioni(f.skin.img).save(os.path.join(OUT, "furgone_traduzioni.png"))
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "traslochi", "furgone_traslochi", f.dictionary(), [("furgone_traslochi", f.skin.img)], "FurgoneTraslochiModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.events.client", "TraslochiModels", DOC, geometry("furgone", code) + "\n" + clips("FURGONE", f.dictionary())))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("traslochi/furgone_traslochi", clip, t, view) for clip, t, view in (
                ("chiuso", 0, "three-quarter"), ("chiuso", 0, "right"), ("chiuso", 0, "left"), ("aperto", 1.4, "back"), ("aperto", 1.4, "iso"), ("chiuso", 0, "front"))],
                cols=3)
    finally:
        mcp.close()
