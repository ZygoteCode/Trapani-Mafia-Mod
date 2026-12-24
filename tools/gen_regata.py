#!/usr/bin/env python3
"""
The gozzi of the regatta (phase 16 [NC-93]): the wooden boat of Trapani, pointed at both ends, six metres long, raced by a crew of four
rowers and a helmsman of a quarter of the town. The hull is painted in the colour of the crew with the white line at the water and the dark red
below it; the rowers sit facing the stern and pull, one oar each, on alternate sides; the helmsman faces them, his hand on the tiller.
Textures drawn here, pixel by pixel; bones, boxes and clips made through the Blockbench MCP, and what it exports is written into the mod as it
is (RegataModels.java), so the project and the game never differ.

    python -P -E tools/gen_regata.py            textures, the project (art/blockbench/regata), export, RegataModels.java
    python -P -E tools/gen_regata.py out.png    and a sheet with the boat in its clips

Sixteen pixels to the metre. Facing north (the bow at -z), the keel at 0, the right side (starboard) at +x. The clips: «fermo» at the start
line, «voga» the stroke (the catch at 0, the blades in the water until 0.5, the recovery after), «festa» for who wins: the oars raised.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import Figure, clips, geometry, hexc, mix, shade  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "events", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "regata")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "events", "client", "RegataModels.java")

# the colours of the four crews: the hull, its trim (the gunwale and the blades), the jersey of the rowers
CREWS = {
    "azzurro": ("#2C7DB6", "#F3F1E7", "#3A8FCC"),
    "rosso": ("#B5302A", "#F3F1E7", "#C8413A"),
    "verde": ("#2E7849", "#F0DC9A", "#3B8C58"),
    "giallo": ("#D6A62A", "#2D5C98", "#E0B53C"),
}
ANTIFOULING, LINE, WOOD, WOOD_DARK, OAR, GRIP = "#74291F", "#F5F3EA", "#A9743F", "#7A5230", "#C9A46C", "#4A3A2A"
SKINS = ["#C99A72", "#B5835C", "#D6A680", "#A87650", "#C4936B"]
HAIR = ["#2A1E17", "#3B2A1E", "#1E1A18", "#4A3424", "#2E2620"]
SHORTS = "#F1F1EE"

ROWERS = [-26, -10, 6, 22]  # the thwarts, from the bow
COX = 37
SIDE = [1, -1, 1, -1]  # the oar of each rower: starboard, port...
TAPER = math.degrees(math.atan2(11.5, 18))  # how the planks close towards the stems
PLANK = 21  # their length: from the end of the straight side to the stem


def hull(colour, trim):
    """The side of the hull, top to bottom: the gunwale, the colour of the crew, the white line at the water, the dark red under it."""
    c, t, a, l = hexc(colour), hexc(trim), hexc(ANTIFOULING), hexc(LINE)

    def paint(side, i, j, w, h):
        if side in ("up", "down"):
            return t
        if side in ("front", "back"):
            return c
        row = j if h <= 13 else int(j * 13 / h)
        if row <= 1:
            return shade(t, 1.0 if row == 0 else 0.92)
        if row <= 7:
            return shade(c, 1.0 - 0.012 * row + (0.03 if (i // 9) % 2 else 0))  # the strakes, a little apart
        if row == 8:
            return l
        return shade(a, 1.0 - 0.03 * (row - 9))
    return paint


def wood(colour=WOOD):
    c = hexc(colour)
    return lambda side, i, j, w, h: shade(c, 0.9 if (j + (i // 5)) % 4 == 0 else 1.0)


def jersey(colour, trim):
    c, t = hexc(colour), hexc(trim)

    def paint(side, i, j, w, h):
        if side == "up":
            return t  # the collar
        return t if j == 0 else shade(c, 1.0 - 0.015 * j)
    return paint


def head(skin, hair, face):
    """A head: the hair on top and at the back, the eyes and the mouth on the face (face is the side it looks to)."""
    s, hr = hexc(skin), hexc(hair)

    def paint(side, i, j, w, h):
        if side == "up" or j <= 1:
            return hr
        if side == face:
            if j == 3 and i in (1, w - 2):
                return (30, 26, 24)
            if j == 5 and 2 <= i <= w - 3:
                return shade(s, 0.78)
            return s
        if side in ("front", "back"):
            return hr if j <= 3 else s  # the back of the head
        return hr if j <= 2 else s
    return paint


def boat(name, crew, f=None):
    colour, trim, shirt = CREWS[crew]
    f = f or Figure(9100 + list(CREWS).index(crew), 256, 256, grain=0.025)
    f.bone("scafo", (0, 0, 0))
    for side, k in (("dx", 1), ("sx", -1)):
        f.bone("prua_" + side, (13.5 * k, 0, -30), "scafo", (0, TAPER * k, 0))
        f.bone("poppa_" + side, (13.5 * k, 0, 30), "scafo", (0, -TAPER * k, 0))
    for n, z in enumerate(ROWERS):
        f.bone("busto_%d" % n, (0, 9.5, z), "scafo")
        f.bone("testa_%d" % n, (0, 19.5, z), "busto_%d" % n)
        f.bone("braccia_%d" % n, (0, 18, z), "busto_%d" % n)
        f.bone("remo_%d" % n, (13.5 * SIDE[n], 13.5, z + 6), "scafo")
    f.bone("timoniere", (0, 9.5, COX), "scafo")
    f.bone("testa_t", (0, 19.5, COX), "timoniere")
    f.bone("braccio_t", (0, 18, COX), "timoniere")
    f.bone("timone", (0, 6, 47), "scafo")

    side_paint = hull(colour, trim)
    # the hull: the straight sides, the planks that close on the stems, the keel, the stems standing above the gunwale
    for half, z in (("a", -30), ("b", 0)):
        f.box("scafo", "fianco_dx_" + half, (13, 0, z), (1, 13, 30), side_paint if half == "a" else None, like=None if half == "a" else "fianco_dx_a")
        f.box("scafo", "fianco_sx_" + half, (-14, 0, z), (1, 13, 30), None, like="fianco_dx_a")
    for side, k in (("dx", 1), ("sx", -1)):
        x = 13 if k > 0 else -14
        f.box("prua_" + side, "prua_" + side, (x, 0, -30 - PLANK), (1, 13, PLANK), side_paint if side == "dx" else None, like=None if side == "dx" else "prua_dx")
        f.box("poppa_" + side, "poppa_" + side, (x, 0, 30), (1, 13, PLANK), None, like="prua_dx")
    f.box("scafo", "chiglia_a", (-1, -1, -47), (2, 1, 47), entita_bb.plain(ANTIFOULING))
    f.box("scafo", "chiglia_b", (-1, -1, 0), (2, 1, 47), None, like="chiglia_a")
    f.box("scafo", "ruota_prua", (-1, 0, -50.5), (2, 19, 3), side_paint)
    f.box("scafo", "ruota_poppa", (-1, 0, 47.5), (2, 17, 3), None, like="ruota_prua")
    f.box("scafo", "fondo_a", (-13, 0, -30), (26, 1, 30), wood(WOOD_DARK))
    f.box("scafo", "fondo_b", (-13, 0, 0), (26, 1, 30), None, like="fondo_a")
    f.box("scafo", "fondo_prua", (-9, 0, -40), (18, 1, 10), wood(WOOD_DARK))
    f.box("scafo", "fondo_poppa", (-9, 0, 30), (18, 1, 10), None, like="fondo_prua")
    f.box("scafo", "pagliolo_a", (-11, 1, -28), (22, 1, 28), wood())
    f.box("scafo", "pagliolo_b", (-11, 1, 0), (22, 1, 28), None, like="pagliolo_a")
    f.box("scafo", "coperta_prua", (-5, 11, -44), (10, 1, 9), entita_bb.plain(trim))
    f.box("scafo", "coperta_poppa", (-5, 11, 41), (10, 1, 5), None, like="coperta_prua")
    for n, z in enumerate(ROWERS):
        f.box("scafo", "banco_%d" % n, (-13, 8, z - 2), (26, 1, 4), wood() if n == 0 else None, like=None if n == 0 else "banco_0")
    f.box("scafo", "banco_timoniere", (-9, 8, COX - 2), (18, 1, 4), None, like="banco_0")
    # the rowers, facing the stern: legs towards it, the body that leans, the arms to the oar
    for n, z in enumerate(ROWERS):
        skin, hair = SKINS[n], HAIR[n]
        first = n == 0
        f.box("scafo", "cosce_%d" % n, (-3.5, 9, z + 1.5), (7, 3, 8), entita_bb.plain(SHORTS) if first else None, like=None if first else "cosce_0")
        f.box("scafo", "gambe_%d" % n, (-3, 2, z + 9), (6, 8, 2), entita_bb.plain(skin))
        f.box("busto_%d" % n, "busto_%d" % n, (-3.5, 9.5, z - 2), (7, 10, 4), jersey(shirt, trim) if first else None, like=None if first else "busto_0")
        f.box("testa_%d" % n, "testa_%d" % n, (-3, 19.5, z - 3), (6, 6, 6), head(skin, hair, "back"))
        for k, arm in ((1, "dx"), (-1, "sx")):
            f.box("braccia_%d" % n, "braccio_%s_%d" % (arm, n), (3.5 if k > 0 else -5.5, 15.5, z - 1), (2, 3, 8), entita_bb.plain(skin) if arm == "dx" else None,
                  like=None if arm == "dx" else "braccio_dx_%d" % n)
        s = SIDE[n]
        f.box("remo_%d" % n, "girone_%d" % n, (-7.5 if s > 0 else -43.5, 13, z + 5.5), (51, 1, 1), entita_bb.plain(OAR) if first else None, like=None if first else "girone_0")
        f.box("remo_%d" % n, "pala_%d" % n, (31.5 if s > 0 else -43.5, 12, z + 5.5), (12, 3, 1), entita_bb.plain(trim) if first else None, swell=-0.2, like=None if first else "pala_0")
        f.box("remo_%d" % n, "impugnatura_%d" % n, (-7.5 if s > 0 else 2.5, 13, z + 5.5), (5, 1, 1), entita_bb.plain(GRIP) if first else None, swell=0.2,
              like=None if first else "impugnatura_0")
    # the helmsman, facing the rowers, the tiller under his right hand
    f.box("scafo", "cosce_t", (-3.5, 9, COX - 9.5), (7, 3, 8), None, like="cosce_0")
    f.box("timoniere", "busto_t", (-3.5, 9.5, COX - 2), (7, 10, 4), None, like="busto_0")
    f.box("testa_t", "testa_t", (-3, 19.5, COX - 3), (6, 6, 6), head(SKINS[4], HAIR[4], "front"))
    f.box("braccio_t", "braccio_t", (3.5, 13.5, COX - 1), (2, 5, 2), entita_bb.plain(SKINS[4]))
    f.box("timone", "barra", (-0.5, 13, 40), (1, 1, 8), entita_bb.plain(WOOD_DARK))
    f.box("timone", "pala_timone", (-0.5, -2, 47.5), (1, 13, 4), side_paint, like=None)
    return f


def oar_keys(n, keys):
    """The turns of an oar (yaw, then how much the blade goes down), the same for both sides as the side turns them."""
    s = SIDE[n]
    return [(t, (0, s * yaw, -s * dip)) for t, yaw, dip in keys]


STROKE = [(0, 35, 14), (0.25, 0, 18), (0.5, -35, 14), (0.7, -25, -2), (1.0, 15, -2), (1.25, 35, 14)]


def add_clips(f):
    rest, stroke, party = {}, {}, {}
    for n in range(len(ROWERS)):
        rest["remo_%d" % n] = oar_keys(n, [(0, 0, -3)])
        rest["busto_%d" % n] = [(0, (0, 0, 0)), (2, (2, 0, 0)), (4, (0, 0, 0))]
        rest["braccia_%d" % n] = [(0, (10, 0, 0))]
        stroke["remo_%d" % n] = oar_keys(n, STROKE)
        stroke["busto_%d" % n] = [(0, (22, 0, 0)), (0.5, (-14, 0, 0)), (1.25, (22, 0, 0))]
        stroke["braccia_%d" % n] = [(0, (-16, 0, 0)), (0.5, (28, 0, 0)), (1.25, (-16, 0, 0))]
        stroke["testa_%d" % n] = [(0, (-6, 0, 0)), (0.5, (6, 0, 0)), (1.25, (-6, 0, 0))]
        party["remo_%d" % n] = oar_keys(n, [(0, 0, -80)])
        party["braccia_%d" % n] = [(0, (-80 - 6 * n, 0, 0)), (0.5, (-100, 0, 0)), (1, (-80 - 6 * n, 0, 0)), (1.5, (-96, 0, 0)), (2, (-80 - 6 * n, 0, 0))]
        party["busto_%d" % n] = [(0, (0, 0, 0)), (0.5, (-5, 0, 0)), (1, (0, 0, 0)), (1.5, (-4, 0, 0)), (2, (0, 0, 0))]
    rest["timoniere"] = [(0, (0, 0, 0))]
    stroke["timoniere"] = [(0, (4, 0, 0)), (0.5, (-4, 0, 0)), (1.25, (4, 0, 0))]
    stroke["testa_t"] = [(0, (0, -6, 0)), (0.6, (0, 6, 0)), (1.25, (0, -6, 0))]
    party["braccio_t"] = [(0, (-150, 0, 0)), (0.5, (-170, 0, 0)), (1, (-150, 0, 0)), (1.5, (-165, 0, 0)), (2, (-150, 0, 0))]
    f.clip("fermo", 4, rest)
    f.clip("voga", 1.25, stroke)
    f.clip("festa", 2, party)


DOC = """The gozzo of the regatta as the Blockbench MCP exports it from art/blockbench/regata/gozzo_regata.bbmodel, geometry and clips, sixteen pixels
to the metre. Written by tools/gen_regata.py: change it there."""


if __name__ == "__main__":
    figures = {crew: boat("gozzo_regata", crew) for crew in CREWS}
    for f in figures.values():
        add_clips(f)
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    skins = []
    for crew, f in figures.items():
        name = "gozzo_regata_" + crew
        f.skin.img.save(os.path.join(OUT, name + ".png"))
        f.skin.img.save(os.path.join(ART, "textures", name + ".png"))
        skins.append((name, f.skin.img))
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "regata", "gozzo_regata", figures["azzurro"].dictionary(), skins, "GozzoRegataModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.events.client", "RegataModels", DOC, geometry("gozzoRegata", code) + "\n" + clips("GOZZO_REGATA", figures["azzurro"].dictionary())))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("regata/gozzo_regata", clip, t, view) for clip, t, view in (
                ("fermo", 0, "three-quarter"), ("voga", 0, "three-quarter"), ("voga", 0.5, "three-quarter"), ("voga", 0.9, "right"), ("voga", 0, "top"), ("festa", 0.5, "three-quarter"))],
                cols=3)
    finally:
        mcp.close()
