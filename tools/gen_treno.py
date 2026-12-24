#!/usr/bin/env python3
"""
The regional train between Trapani and Marsala (phase 9 [18]): a diesel unit of two cars of twenty-six metres, invented as its colours are, white with a blue band
under the windows and a yellow line, the cab sloping at the end of each car, two double doors a side, the seats inside, the bogies. Made in Blockbench through its
MCP, as the ships are.

    python -E tools/gen_treno.py [sheet.png]

Writes art/blockbench/treni/carrozza.bbmodel, the textures (by day and the lamps) and TrenoMesh.java. It looks north (-z), the cab first; the top of the rails is at
y = 0; a pixel is an eighth of a block (Treni, TreniRenderer: scale 2). What shines in the evening is painted with 254 in the fourth number.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import Figure, hexc, plain, shade  # noqa: E402

WORLD = os.path.join(ROOT, "src", "features", "world", "client")
OUT = os.path.join(WORLD, "resources", "assets", "trapani_mafia", "textures", "entity", "treno")
MESH = os.path.join(WORLD, "java", "it", "trapanimafia", "world", "client", "treno", "TrenoMesh.java")
DOC = "The geometry of the regional train, as the Blockbench MCP exports it from art/blockbench/treni. Written by tools/gen_treno.py: do not change it by hand."

WHITE, BLUE, YELLOW, GREY, DARK = (240, 241, 238), hexc("#1F4F8C"), hexc("#E8B232"), (140, 146, 152), (44, 48, 54)
GLASS = (70, 92, 112, 140)
SEAT, FLOOR = hexc("#2F5E9E"), (96, 100, 106)
LAMP, RED = (255, 246, 214, 254), (220, 48, 40, 254)
LONG, HALF_W = 208, 12  # the car, in pixels: 26 blocks by 3
FLOOR_Y, WAIST, TOP, ROOF = 9, 15, 26, 30  # over the rails: the floor, the bottom of the windows, their top, the roof
DOORS = (-58, 58)  # the middle of the two doors of a side, along the car


def side(z, y):
    """The skin of a side: the skirt, the yellow line, the white, the blue band with the windows, the white over it; the doors in the blue."""
    door = any(abs(z - d) < 7 for d in DOORS)
    if y < FLOOR_Y - 2:
        return GREY
    if y < FLOOR_Y:
        return YELLOW
    if door:
        if abs(z - min(DOORS, key=lambda d: abs(z - d))) < 0.6:
            return DARK  # where the two leaves meet
        return GLASS if WAIST + 1 < y < TOP - 1 else (204, 112, 40)
    if WAIST <= y < TOP:
        pane = math.floor(z + 1000) % 18
        return DARK if pane in (0, 1) else GLASS
    if TOP <= y < TOP + 1:
        return BLUE
    return WHITE if y > FLOOR_Y + 1 else shade(WHITE, 0.92)


def carrozza(f=None):
    f = f or Figure(5101, 1024, 512, 0.012)
    f.bone("body", (0, 0, 0))
    f.bone("cassa", (0, 0, 0), "body")
    # the two sides, in four lengths each that share nothing (the doors are where they are)
    part = LONG // 4
    for n in range(4):
        z0 = -LONG // 2 + part * n
        f.pair("cassa", "fianco_%d" % n, (HALF_W - 1, FLOOR_Y - 3, z0), (1, ROOF - FLOOR_Y + 3, part),
               lambda s, i, j, w, h, z0=z0: side(z0 + part - i - 0.5, ROOF - j - 0.5) if s in ("right", "left") else WHITE)
    # the floor, the roof, the boxes of the air on it, the end towards the other car
    for n in range(4):
        z0 = -LONG // 2 + part * n
        f.box("cassa", "pavimento_%d" % n, (-HALF_W + 1, FLOOR_Y - 1, z0), (2 * HALF_W - 2, 1, part), plain(FLOOR), like=None if n == 0 else "pavimento_0")
        f.box("cassa", "tetto_%d" % n, (-HALF_W, ROOF, z0), (2 * HALF_W, 1, part), plain(shade(WHITE, 0.95)), like=None if n == 0 else "tetto_0")
        f.box("cassa", "luci_%d" % n, (-2, ROOF - 1, z0 + 4), (4, 1, part - 8), LAMP, like=None if n == 0 else "luci_0")
    for n, z in enumerate((-50, 30)):
        f.box("cassa", "clima_%d" % n, (-7, ROOF + 1, z), (14, 3, 22), plain((196, 200, 204)), like=None if n == 0 else "clima_0")
    f.box("cassa", "testata", (-HALF_W, FLOOR_Y - 3, LONG // 2), (2 * HALF_W, ROOF - FLOOR_Y + 3, 1), lambda s, i, j, w, h: DARK if abs(i - w / 2) < 5 and j > 4 else WHITE)
    # the cab: a nose that slopes back, the windscreen, the lamps, the board with where it goes
    for k in range(6):
        z = -LONG // 2 - 2 - k * 2
        y_top = ROOF - k * 2.5
        wide = 2 * HALF_W - (2 if k > 3 else 0)

        def nose(s, i, j, w, h, k=k, y_top=y_top):
            y = y_top - j - 0.5
            if s in ("front",):
                if y > WAIST + 1 and k < 4:
                    return GLASS
                if FLOOR_Y + 1 < y < FLOOR_Y + 4 and (i < 4 or i > w - 5):
                    return LAMP
                if FLOOR_Y < y < FLOOR_Y + 2 and 6 < i < w - 7:
                    return YELLOW
            if s == "up":
                return shade(WHITE, 0.96)
            return BLUE if WAIST <= y < TOP else side(0, y) if s in ("right", "left") else WHITE
        f.box("cassa", "muso_%d" % k, (-wide / 2, FLOOR_Y - 3, z), (wide, max(4, round(y_top - FLOOR_Y + 3)), 2), nose)
    f.box("cassa", "cartello", (-6, TOP - 3, -LONG // 2 - 3), (12, 2, 1), lambda s, i, j, w, h: (255, 184, 64, 254) if s == "front" and (i + j) % 3 else (30, 30, 34))
    # the seats inside, in bays of four facing each other, the aisle in the middle
    for k in range(10):
        z = -LONG // 2 + 26 + k * 16
        if any(abs(z - d) < 12 for d in DOORS):
            continue
        for sgn, name in ((1, "d"), (-1, "s")):
            x0 = 2 if sgn > 0 else -HALF_W + 1
            f.box("cassa", "sedili_%s_%d" % (name, k), (x0, FLOOR_Y, z), (HALF_W - 3, 3, 5), plain(SEAT), like=None if (k, name) == (0, "d") else "sedili_d_0")
            f.box("cassa", "schienali_%s_%d" % (name, k), (x0, FLOOR_Y + 3, z + 4), (HALF_W - 3, 5, 1), plain(SEAT), like=None if (k, name) == (0, "d") else "schienali_d_0")
    # the bogies, the wheels, the tanks under the floor
    for n, z in enumerate((-72, 72)):
        f.box("body", "carrello_%d" % n, (-9, 1, z - 14), (18, 4, 28), plain(DARK), like=None if n == 0 else "carrello_0")
        for m, dz in enumerate((-9, 9)):
            f.pair("body", "ruota_%d_%d" % (n, m), (7, 0, z + dz - 3.5), (2, 7, 7), plain((58, 60, 64)))
    f.box("body", "serbatoi", (-8, 3, -40), (16, 3, 80), plain((70, 74, 80)))
    return f


def lit(image):
    out = image.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            px[x, y] = px[x, y][:3] + (255,) if px[x, y][3] == 254 else (0, 0, 0, 0)
    return out


def day(image):
    out = image.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            if px[x, y][3] == 254:
                px[x, y] = (232, 228, 214, 255) if px[x, y][:3] != (255, 184, 64) else (40, 40, 44, 255)
    return out


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.dirname(MESH), exist_ok=True)
    sheet = sys.argv[1] if len(sys.argv) > 1 else None
    mcp = Mcp()
    try:
        f = carrozza()
        day(f.skin.img).save(os.path.join(OUT, "carrozza.png"))
        lit(f.skin.img).save(os.path.join(OUT, "carrozza_luci.png"))
        code = entita_bb.build(mcp, "treni", "carrozza", f.dictionary(), [("carrozza", day(f.skin.img)), ("carrozza_luci", lit(f.skin.img))], "CarrozzaModel")
        print("carrozza", len(f.boxes), "boxes, sheet full up to", sum(s[1] for s in f.shelves), "of", f.size[1])
        with open(MESH, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.shape("it.trapanimafia.world.client.treno", "TrenoMesh", DOC, entita_bb.geometry("carrozza", code)))
        print(MESH)
        if sheet:
            entita_bb.sheet(mcp, sheet, [("treni/carrozza", None, 0, v) for v in ("three-quarter", "left", "front", "back")], cols=2, size=900)
    finally:
        mcp.close()
