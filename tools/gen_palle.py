#!/usr/bin/env python3
"""
What rolls (phase 15 [NC3-218]) and who plays with it [NC3-225]: the ball of the basket and that of the football as spheres of free faces, their seams drawn by the direction one looks in; the players and
the referees of tools/gen_cestisti.py on the same bones, with a face, their ball round in their hands. The clips are the ones they had.

    python -X utf8 tools/gen_palle.py                  the meshes and the sheets of the game, the projects through the MCP of Blockbench, the ball held in the hand
    python -X utf8 tools/gen_palle.py --foglio out.png only a picture
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_cestisti as cestisti  # noqa: E402
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import hexc, mix, shade  # noqa: E402
from mesh_bb import Mesh  # noqa: E402
from volti import Volto  # noqa: E402

SHEETS = cestisti.OUT
ITEM = os.path.join(ROOT, "src", "features", "economy", "main", "resources", "assets", "trapani_mafia")
G = (1 + math.sqrt(5)) / 2
# the twelve corners of an icosahedron: the middles of the black patches of a football
DODICI = [tuple(v / math.sqrt(1 + G * G) for v in p) for p in ((0, 1, G), (0, -1, G), (0, 1, -G), (0, -1, -G), (1, G, 0), (-1, G, 0), (1, -G, 0), (-1, -G, 0), (G, 0, 1), (G, 0, -1), (-G, 0, 1), (-G, 0, -1))]


def basket(d):
    """The orange one: two great circles, and two curves that keep away from them."""
    x, y, z = d
    seam = min(abs(x), abs(y), abs(abs(z) - 0.56 - 0.34 * y * y))
    if seam < 0.055:
        return (38, 26, 20)
    return shade(hexc("#D9752A"), 1.0 + 0.16 * y + (0.05 if int(37 * (x + 2 * y + 3 * z)) % 2 else -0.03))


def calcio(d):
    """The one of leather, black and white, twelve patches of five sides."""
    near = sorted((-sum(a * b for a, b in zip(d, c)) for c in DODICI))
    first, second = math.acos(min(1, -near[0])), math.acos(min(1, -near[1]))
    if first < 0.34:
        return (30, 31, 34)
    if first < 0.39 or second - first < 0.07:
        return (150, 152, 150)
    return shade((240, 240, 236), 1.0 + 0.06 * d[1])


def sfera(m, bone, c, r, paint, sides=12, rows=8, region=None):
    """A ball round a point; its picture is wrapped round it, a pixel for each direction."""
    w, h = 48, 24
    region = region or m.region(w, h, lambda i, j: paint((math.sin(math.pi * (j + 0.5) / h) * math.cos(2 * math.pi * (i + 0.5) / w), math.cos(math.pi * (j + 0.5) / h), math.sin(math.pi * (j + 0.5) / h) * math.sin(2 * math.pi * (i + 0.5) / w))), 0.015)
    point = lambda p, q: (c[0] + r * math.sin(math.pi * q / rows) * math.cos(2 * math.pi * p / sides), c[1] + r * math.cos(math.pi * q / rows), c[2] + r * math.sin(math.pi * q / rows) * math.sin(2 * math.pi * p / sides))  # noqa: E731
    for q in range(rows):
        for p in range(sides):
            four = [(p, q), (p + 1, q), (p + 1, q + 1), (p, q + 1)]
            if q == 0:
                four = [(p + 0.5, 0), (p + 1, 1), (p, 1)]
            elif q == rows - 1:
                four = [(p, q), (p + 1, q), (p + 0.5, rows)]
            m.quad(bone, "palla", [point(*v) for v in four], [region.at(v[0] / sides, v[1] / rows) for v in four], inside=c)
    return region


def palla(name, paint):
    m = Mesh(9500 + len(name), 64, 32)
    m.bone("palla", (0, 2.5, 0))
    sfera(m, "palla", (0, 2.5, 0), 2.55, paint, 14, 8)
    return m.trim(16)


def giocatore(k, team, number, referee=False):
    """A player on the bones of gen_cestisti: jersey, arms and legs of boxes, the head of the citizens, the ball round."""
    colour, trim, shorts, socks = team[:4]
    m = Mesh(9300 + k, 128, 128, 0.02)
    for bone, pivot, above in (("tutto", (0, 0, 0), None), ("corpo", (0, 15, 0), "tutto"), ("testa", (0, 27, 0), "corpo"), ("right_arm", (5.5, 26, 0), "corpo"), ("left_arm", (-5.5, 26, 0), "corpo"),
                               ("right_leg", (2, 15, 0), "tutto"), ("left_leg", (-2, 15, 0), "tutto"), ("palla", (0, 0, 0), "tutto")):
        m.bone(bone, pivot, above)
    skin, hair = cestisti.SKINS[k % len(cestisti.SKINS)], cestisti.HAIR[k % len(cestisti.HAIR)]
    m.box("corpo", "busto", (-4, 15, -2), (8, 12, 4), cestisti.jersey(colour, trim, None if referee else number))
    m.box("corpo", "collo", (-1, 26.4, -1), (2, 1, 2), shade(hexc(skin), 0.86))
    Volto(4100 + 7 * k, False, "a" if referee else "y", skin, hair, 0.5, "rasati" if k in (3, 9) else None).su(m, "testa", (0, 27, 0), 6.6)
    m.box("right_arm", "braccio_right", (4, 15, -1.5), (3, 11, 3), cestisti.arm(colour if referee else skin, skin, 3 if referee else 0))
    m.box("left_arm", "braccio_left", (-7, 15, -1.5), (3, 11, 3), None, like="braccio_right")
    m.box("right_leg", "gamba_right", (0, 0, -2), (4, 15, 4), cestisti.leg(shorts, socks, skin))
    m.box("left_leg", "gamba_left", (-4, 0, -2), (4, 15, 4), None, like="gamba_right")
    sfera(m, "palla", (7, 3.5, -5), 2.55, basket, 12, 8)
    return m


def in_mano(m):
    """The ball one holds: the item of the game keeps its boxes for who cannot, and has the faces beside them."""
    path = os.path.join(ITEM, "models", "item", "pallone_in_mano.json")
    model = json.load(open(path, encoding="utf-8"))
    w, h = m.size
    rows = []
    k = 11.2 / 5.1  # as large as the boxes were
    for _, _, pts, uvs in m.quads:
        rows.append([round(v, 3) for p in pts for v in (8 + p[0] * k, 7.4 + (p[1] - 2.5) * k, 8 + p[2] * k)] + [round(v * 16 / s, 3) for p in uvs for v, s in zip(p, (w, h))] + [0])
    model = {"fabric:type": "trapani_mafia:facce", **{key: v for key, v in model.items() if key not in ("fabric:type", "facce")}}
    model["textures"]["facce"] = "trapani_mafia:item/pallone_facce"
    model["facce"] = rows
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(model, f, ensure_ascii=False, indent=1)
        f.write("\n")
    m.img.save(os.path.join(ITEM, "textures", "item", "pallone_facce.png"), optimize=True)


def main(argv):
    balls = {"pallone": palla("pallone", basket), "pallone_calcio": palla("pallone_calcio", calcio)}
    people = [("cestista_casa_%d" % n, giocatore(k, cestisti.HOME, n)) for k, n in enumerate(cestisti.HOME[4])]
    people += [("cestista_ospiti_%d" % n, giocatore(5 + k, cestisti.AWAY, n)) for k, n in enumerate(cestisti.AWAY[4])]
    referee = giocatore(10, cestisti.REFEREE, None, True)
    if "--foglio" in argv:
        from facce_bb import foglio
        for m in [*balls.values(), *[p for _, p in people], referee]:
            m.lights = [0] * len(m.quads)
        foglio(argv[argv.index("--foglio") + 1], {**balls, **dict(people[:3]), people[6][0]: people[6][1], "arbitro": referee}, 300, 7, -28, 10)
        return
    for m in [*[p for _, p in people], referee]:
        m.trim()
    mcp = Mcp()
    try:
        for name, m in balls.items():
            m.write("events", name)
            m.img.save(os.path.join(SHEETS, name + "_mesh.png"), optimize=True)
            m.project(mcp, "basket", name + "_tondo", [(name, m.img)])
        first = people[0][1]
        for name, m in people:
            if m.shelves != first.shelves or len(m.quads) != len(first.quads):
                raise SystemExit("%s is not laid out as the first: %d faces, %d" % (name, len(m.quads), len(first.quads)))
            m.img.save(os.path.join(SHEETS, name + "_mesh.png"), optimize=True)
        first.write("events", "cestista")
        first.project(mcp, "basket", "cestista_volto", [(n, m.img) for n, m in people])
        referee.write("events", "arbitro")
        referee.img.save(os.path.join(SHEETS, "arbitro_mesh.png"), optimize=True)
        referee.project(mcp, "basket", "arbitro_volto", [("arbitro", referee.img)])
    finally:
        mcp.close()
    in_mano(balls["pallone"])


if __name__ == "__main__":
    main(sys.argv[1:])
