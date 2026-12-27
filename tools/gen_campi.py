#!/usr/bin/env python3
"""
What stands on the pitches one plays on (phase 32 [NC3-101]) and what flies over them: the hoop of the street, the nets, the posts, the goal, the glass of the padel, the boards of the bowls; the balls, round. They are drawn by the client where
the real pitch is and the way it lies, so they are models of items and not blocks: a block only knows four ways.

    python -X utf8 -P -E tools/gen_campi.py [name ...]      all of them, or some: through the MCP of Blockbench (art/blockbench/campi), then into the mod
    python -X utf8 -P -E tools/gen_campi.py --foglio out.png     a picture of the balls

What is drawn twice as large (SCALE) is told so in Disegno.java: there a pixel is an eighth of a metre. A piece stands on y = 0 and its middle is at x = z = 8; the play is towards the north.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ROOT, Mcp  # noqa: E402
import facce  # noqa: E402
from entita_bb import hexc, shade  # noqa: E402
from gen_armi import one, write  # noqa: E402
from gen_palle import calcio, sfera  # noqa: E402
from mesh_bb import Mesh  # noqa: E402
from oggetto_bb import Thing  # noqa: E402

ASSETS = os.path.join(ROOT, "src", "features", "quotidiano", "main", "resources", "assets", "trapani_mafia")
MADE = {}
SIDES = {"up": 1.1, "down": 0.72, "front": 1.0, "back": 0.9, "right": 0.95, "left": 0.86}


def thing(f):
    MADE[f.__name__] = f
    return f


def paint(colour, wear=None, every=9):
    """One colour, darker on the sides away from the light; here and there what is under it."""
    c = hexc(colour)

    def at(side, i, j, w, h):
        if wear and (i * 7 + j * 5 + len(side) * 3) % (every * 3) == 0:
            return hexc(wear)
        return shade(c, SIDES[side])
    return at


def mesh(cord, step=3, only=("front", "back")):
    """Cords crossing, and air."""
    c = hexc(cord)
    return lambda side, i, j, w, h: (shade(c, 1.0 if side == "front" else 0.9) if i % step == 0 or j % step == 0 else None) if side in only else None


@thing
def gioco_canestro():
    """The hoop of the street: a pole bent forward, a board with its square, the ring under it, a net that somebody has mended with string. Twice as large as drawn here."""
    t = Thing("gioco_canestro", 3221, 128)
    green, rust = "#3F6E5A", "#8A5A3A"
    t.box("piede", (6, 0, 17.4), (4, 0.8, 4), paint("#8B8F92"))
    t.box("palo", (7.2, 0.8, 18.6), (1.6, 26, 1.6), paint(green, rust, 7))
    t.box("braccio", (7.3, 25.4, 11.6), (1.4, 1.4, 7.6), paint(green, rust, 8))
    t.box("puntone", (7.5, 21.6, 11.4), (1, 1, 8.8), paint(green), turn=(-34, 0, 0, (8, 21.6, 18.6)))

    def board(side, i, j, w, h):
        if side not in ("front", "back"):
            return hexc("#C9CED0")
        if side == "back":
            return shade(hexc("#D7DBD8"), 0.85)
        edge = i in (0, 1, w - 2, w - 1) or j in (0, 1, h - 2, h - 1)
        square = 9 <= i <= w - 10 and 6 <= j <= h - 3 and (i in (9, 10, w - 11, w - 10) or j in (6, 7))
        return hexc("#B5302A") if edge or square else shade(hexc("#EEF0EA"), 0.97 if (i + 2 * j) % 11 == 0 else 1.0)
    t.box("tabellone", (0.8, 23.2, 11.04), (14.4, 8.4, 0.4), board, dense=2)
    t.box("attacco", (7, 24, 9.7), (2, 0.6, 1.4), paint("#C8582A"))
    # the ring: eight pieces round its middle, that is where the ball goes
    r, side_ = 1.98, 1.72
    for k in range(8):
        a = math.degrees(math.pi / 4 * k)
        t.box("ferro_%d" % k, (8 - side_ / 2, 24.2, 8 - r - 0.16), (side_, 0.32, 0.32), paint("#D2602C"), turn=(0, a, 0, (8, 24.4, 8)))
    cord = mesh("#F2EEE2", 3, ("front", "back", "right", "left"))
    t.box("rete", (6.3, 22.2, 6.3), (3.4, 2, 3.4), cord, dense=3)
    t.box("rete_giu", (6.75, 20.6, 6.75), (2.5, 1.7, 2.5), cord, dense=3)
    return t


@thing
def gioco_rete_tennis():
    """A metre of the net of the tennis and of the padel: the white band on top, the dark cords."""
    t = Thing("gioco_rete_tennis", 3222, 64)
    t.box("maglia", (0, 0.4, 7.9), (16, 12.6, 0.2), mesh("#2B2E32", 4), dense=2)
    t.box("nastro", (0, 12.8, 7.7), (16, 1.9, 0.6), paint("#F2F1EA"))
    return t


@thing
def gioco_palo_rete():
    """The post at the end of the net, with the wheel that pulls the cable."""
    t = Thing("gioco_palo_rete", 3223, 32)
    t.box("palo", (7.2, 0, 7.2), (1.6, 16.4, 1.6), paint("#2F5E4A"))
    t.box("tappo", (7, 16.4, 7), (2, 0.6, 2), paint("#26282B"))
    t.box("manovella", (8.8, 9, 7.6), (1.6, 0.6, 0.6), paint("#C9CED0"))
    return t


@thing
def gioco_rete_volley():
    """A metre of the high net: a band above, one below. Twice as large as drawn here: it hangs from a metre and a half to nearly two and a half."""
    t = Thing("gioco_rete_volley", 3224, 64)
    t.box("maglia", (4, 11.6, 7.95), (8, 7.4, 0.1), mesh("#30343A", 3), dense=3)
    t.box("nastro", (4, 18.8, 7.85), (8, 0.7, 0.3), paint("#F2C23A"), dense=2)
    t.box("nastro_giu", (4, 11.2, 7.88), (8, 0.4, 0.24), paint("#F2F1EA"), dense=2)
    return t


@thing
def gioco_palo_volley():
    """The post of the high net, wrapped where one may run into it. Twice as large."""
    t = Thing("gioco_palo_volley", 3225, 64)
    t.box("palo", (7.6, 0, 7.6), (0.8, 19.8, 0.8), paint("#D8DCDC"))
    t.box("imbottitura", (7.2, 0.2, 7.2), (1.6, 14, 1.6), lambda side, i, j, w, h: shade(hexc("#2F68A8" if (j // 4) % 2 else "#F2C23A"), SIDES[side]))
    return t


@thing
def gioco_porta():
    """The goal of the five-a-side: three metres by two, red and white, the net behind. Twice as large."""
    t = Thing("gioco_porta", 3226, 128)
    bars = lambda side, i, j, w, h: shade(hexc("#C8352E" if (max(i, j) // 3) % 2 else "#F4F2EC"), SIDES[side])  # noqa: E731
    for k, x in enumerate((-4.4, 19.6)):
        t.box("palo_%d" % k, (x, 0, 7.7), (0.8, 16, 0.7), bars)
        t.box("dietro_%d" % k, (x + 0.2, 0, 14.6), (0.4, 0.4, 0.4), paint("#8F9599"))
        t.box("tirante_%d" % k, (x + 0.2, 7.6, 7.4), (0.4, 0.4, 17), paint("#A9AEB2"), turn=(-62, 0, 0, (x, 7.8, 11.4)))
    t.box("traversa", (-3.6, 15.2, 7.7), (23.2, 0.8, 0.7), bars)
    net = mesh("#EDEBE2", 4)
    t.box("rete", (-4.2, 0, 14.8), (24.4, 11.4, 0.1), net, dense=2)
    t.box("rete_su", (-4.2, 11.2, 11.6), (24.4, 7.4, 0.1), net, dense=2, turn=(-58, 0, 0, (8, 11.2, 14.8)))
    side = mesh("#EDEBE2", 4, ("right", "left"))
    for k, x in enumerate((-4.1, 20)):
        t.box("fianco_%d" % k, (x, 0, 8.4), (0.1, 11, 6.4), side, dense=2)
    return t


@thing
def gioco_vetro_padel():
    """Two metres of the wall of the padel: steel posts, glass one sees by its edges and by the light on it, wire above. Twice as large."""
    t = Thing("gioco_vetro_padel", 3227, 128)
    steel = paint("#22303C")
    for k, x in enumerate((0, 15.6)):
        t.box("montante_%d" % k, (x, 0, 7.6), (0.4, 32, 0.8), steel)
    for k, y in enumerate((0, 23.6, 31.6)):
        t.box("traverso_%d" % k, (0.4, y, 7.7), (15.2, 0.4, 0.6), steel)

    def glass(side, i, j, w, h):
        if side not in ("front", "back"):
            return None
        if i in (0, w - 1) or j in (0, h - 1):
            return hexc("#A8D4D8")
        light = (i + j) % 34
        return hexc("#D6EEF0") if light == 5 or light == 8 and j % 3 else None
    t.box("vetro", (0.5, 0.5, 7.95), (15, 23, 0.1), glass, dense=2)
    t.box("rete", (0.5, 24, 7.95), (15, 7.6, 0.1), mesh("#7F8B93", 3), dense=2)
    return t


@thing
def gioco_sponda_bocce():
    """A metre of the board round the court of the bowls: a sleeper, polished by the feet of who watches."""
    t = Thing("gioco_sponda_bocce", 3228, 64)
    wood = lambda side, i, j, w, h: shade(hexc("#9A6B42" if (i * 3 + j) % 7 else "#7E5432"), SIDES[side])  # noqa: E731
    t.box("tavola", (0, 0, 7.2), (16, 3.2, 1.2), wood)
    for k, x in enumerate((1, 14)):
        t.box("piolo_%d" % k, (x, 0, 8.4), (1, 4, 1), paint("#6B4A30"))
    return t


# ---------------------------------------------------------------- what is round

def volley(d):
    """Panels of yellow and blue that run into each other three by three."""
    x, y, z = d
    big = max(range(3), key=lambda k: abs(d[k]))
    along = d[(big + 1) % 3] / abs(d[big])
    seam = abs(abs(along) - 0.36) < 0.05 or sorted(abs(v) for v in d)[1] / abs(d[big]) > 0.95
    return shade((70, 74, 84), 1.0) if seam else shade(hexc("#F2C93A" if abs(along) < 0.36 or big == 1 else "#2F6DB5"), 1.0 + 0.08 * y)


def tennis(d):
    """Yellow felt, the white curve that goes round it."""
    x, y, z = d
    return (244, 244, 236) if abs(z - 0.62 * math.sin(2 * math.atan2(y, x))) < 0.09 else shade(hexc("#D3E04A"), 1.0 + 0.1 * y + (0.06 if int(31 * (x + 2 * y + 3 * z)) % 3 == 0 else 0))


def boccia(colour, cut):
    """Synthetic, heavy, a number of rings cut in it to tell whose it is."""
    def at(d):
        rings = min(abs(d[1] - k) for k in cut)
        return shade(hexc(colour), 0.6) if rings < 0.05 else shade(hexc(colour), 1.0 + 0.2 * max(0, d[1]) + (0.1 if int(29 * (d[0] - d[2])) % 5 == 0 else 0))
    return at


BALLS = {  # name: the painter, how large through in sixteenths, the sides
    "palla_calcio": (calcio, 3.6, 14), "palla_volley": (volley, 3.4, 14), "palla_tennis": (tennis, 1.15, 10), "boccia_rossa": (boccia("#B5302A", (0.0, 0.42)), 1.75, 12), "boccia_verde": (boccia("#2F7A4C", (0.0,)), 1.75, 12),
    "pallino": (boccia("#F4F1E6", (0.0,)), 0.72, 8),
}


def palla(name):
    draw, wide, sides = BALLS[name]
    m = Mesh(9600 + sum(map(ord, name)), 64, 32)
    m.bone("palla", (0, 0, 0))
    sfera(m, "palla", (0, 0, 0), wide / 2, draw, sides, 8)
    return m.trim(16)


def tonda(name, m):
    """The model of a ball: its round faces, and three boxes for who cannot draw them."""
    w, h = m.size
    r = BALLS[name][1] / 2
    rows = [[round(v, 3) for p in pts for v in (8 + p[0], 8 + p[1], 8 + p[2])] + [round(v * 16 / s, 3) for p in uvs for v, s in zip(p, (w, h))] + [0] for _, _, pts, uvs in m.quads]
    boxes = []
    for k, (a, b, c) in enumerate(((1, 0.62, 0.62), (0.62, 1, 0.62), (0.62, 0.62, 1))):
        boxes.append({"name": "palla_%d" % k, "from": [round(8 - r * v, 3) for v in (a, b, c)], "to": [round(8 + r * v, 3) for v in (a, b, c)],
                      "faces": {f: {"uv": [2, 2, 8, 8], "texture": "#0"} for f in ("north", "south", "east", "west", "up", "down")}})
    look = "trapani_mafia:item/" + name
    write(os.path.join(ASSETS, "models", "item", name + ".json"), {"fabric:type": "trapani_mafia:facce", "format_version": "26.3", "parent": "minecraft:block/block", "credit": "Trapani Mafia Mod, made with Blockbench (art/blockbench/campi/" + name + ".bbmodel)",
                                                                   "texture_size": [w, h], "textures": {"0": look, "particle": look, "facce": look}, "elements": boxes, "facce": rows})
    os.makedirs(os.path.join(ASSETS, "textures", "item"), exist_ok=True)
    m.img.save(os.path.join(ASSETS, "textures", "item", name + ".png"), optimize=True)
    write(os.path.join(ASSETS, "items", name + ".json"), {"model": one(name)})


def into_the_mod(name, img):
    with open(os.path.join(ROOT, "art", "blockbench", "export", "item", name + ".json"), encoding="utf-8") as f:
        m = json.load(f)
    look = "trapani_mafia:item/" + name
    out = {"format_version": m.get("format_version", "26.3"), "parent": "minecraft:block/block", "credit": "Trapani Mafia Mod, made with Blockbench (art/blockbench/campi/" + name + ".bbmodel)"}
    if "texture_size" in m:
        out["texture_size"] = m["texture_size"]
    out["textures"] = {**{key: look for key in m.get("textures", {})}, "particle": look}
    facce.separa(m)
    out["elements"] = m["elements"]
    write(os.path.join(ASSETS, "models", "item", name + ".json"), out)
    os.makedirs(os.path.join(ASSETS, "textures", "item"), exist_ok=True)
    img.save(os.path.join(ASSETS, "textures", "item", name + ".png"), optimize=True)
    write(os.path.join(ASSETS, "items", name + ".json"), {"model": one(name)})


def main(argv):
    if "--foglio" in argv:
        from facce_bb import foglio
        balls = {n: palla(n) for n in BALLS}
        for m in balls.values():
            m.lights = [0] * len(m.quads)
        foglio(argv[argv.index("--foglio") + 1], balls, 220, 3, -28, 10)
        return
    wanted = argv or [*MADE, *BALLS]
    mcp = Mcp()
    try:
        for name in wanted:
            if name in BALLS:
                m = palla(name)
                m.project(mcp, "campi", name, [(name, m.img)])
                tonda(name, m)
            else:
                t = MADE[name]()
                t.carry(mcp, "campi")
                into_the_mod(name, t.img)
        print(len(wanted), "things of the pitches through the MCP")
    finally:
        mcp.close()


if __name__ == "__main__":
    main(sys.argv[1:])
