#!/usr/bin/env python3
"""
The wheelchair of who goes about the town in one (phase 19 [UL-39]): two big wheels with their spokes and the rim one pushes, two small ones before, the seat and the back of cloth, the handles, the rests of the feet. Free faces, on the
measures of the bodies of the game, that are broader than ours. Three frames, three colours.

    python -X utf8 tools/gen_carrozzina.py                   the mesh and the sheets of the game, the project through the MCP of Blockbench
    python -X utf8 tools/gen_carrozzina.py --foglio out.png  only a picture
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import hexc, shade  # noqa: E402
from mesh_bb import Mesh  # noqa: E402
from mezzi_comuni import BLACK, CHROME, PLASTIC, STEEL, asta, cuscino, ruota_raggi, tornio  # noqa: E402

COLOURS = ("#2B5C9E", "#9E2B2B", "#2C2F34")
SHEETS = os.path.join(ROOT, "src", "features", "residents", "client", "resources", "assets", "trapani_mafia", "textures", "entity", "carrozzina")
R, HUB, W = 6.6, 2.6, 8.9


def carrozzina(colour, k):
    m = Mesh(2700, 128, 128, 0.015)
    c = hexc(colour)
    paint, chrome, steel, black = m.swatch(c), m.swatch(CHROME), m.swatch(STEEL), m.swatch(BLACK)
    m.bone("telaio", (0, 0, 0))
    for side, s in (("dx", 1), ("sx", -1)):
        ruota_raggi(m, "ruota_" + side, (s * W, R, HUB), R, "telaio", 0.6, 18)
        tornio(m, "ruota_" + side, "cerchione", (s * (W + 0.95), R, HUB), (s, 0, 0), [(0, 5.35), (0.32, 5.55), (0.64, 5.35), (0.32, 5.15), (0, 5.35)], 18, chrome, hollow=True)
        x = s * 7.2
        # the frame of a side: the seat rail, the lower one, the upright of the back with its handle, the armrest
        asta(m, "telaio", "telaio", [(x, 5.6, -7.2), (x, 6.0, 4.4)], 0.42, paint, 6)
        asta(m, "telaio", "telaio", [(x, 2.9, -5.2), (x, 2.9, 3.4)], 0.38, paint, 6)
        asta(m, "telaio", "montante", [(x, 2.6, 3.8), (x, 12.0, 4.6), (x, 17.4, 5.2), (x, 18.0, 6.2), (x, 18.1, 8.4)], 0.42, paint, 6)
        asta(m, "telaio", "manopola", [(x, 18.08, 6.8), (x, 18.12, 9.6)], 0.62, black, 6)
        asta(m, "telaio", "montante", [(x, 5.8, -7.0), (x, 2.0, -6.2)], 0.4, paint, 6)
        asta(m, "telaio", "bracciolo", [(x, 6.0, -4.4), (x, 10.8, -4.4), (x, 11.2, -3.4), (x, 11.2, 4.4)], 0.32, chrome, 5)
        cuscino(m, "telaio", "bracciolo_" + side, x, 0.9, 11.2, 12.0, -4.0, 2.6, m.where.setdefault("pelle", m.region(6, 10, lambda i, j: shade(PLASTIC, 1.15 if i in (2, 3) else 0.95))), black)
        # the guard of the clothes, between the armrest and the wheel
        m.flat("telaio", "paraspruzzi", [(x + s * 0.3, 10.6, -3.6), (x + s * 0.3, 10.6, 3.6), (x + s * 0.3, 6.6, 3.6), (x + s * 0.3, 6.6, -3.6)], m.where.setdefault("lamiera", m.region(14, 8, lambda i, j: shade(c, 1.12 if j == 1 else 0.96))),
               towards=(s * 400, 8, 0))
        m.flat("telaio", "paraspruzzi", [(x - s * 0.1, 10.6, -3.6), (x - s * 0.1, 10.6, 3.6), (x - s * 0.1, 6.6, 3.6), (x - s * 0.1, 6.6, -3.6)], m.where["lamiera"], towards=(-s * 400, 8, 0))
        # the small wheels in their forks
        asta(m, "telaio", "forcella", [(s * 6.6, 4.2, -6.4), (s * 6.6, 1.7, -7.4)], 0.32, steel, 5)
        m.bone("rotella_" + side, (s * 6.6, 1.6, -7.4), "telaio")
        tornio(m, "rotella_" + side, "rotella", (s * 6.6 - 0.45, 1.6, -7.4), (1, 0, 0), [(0, 1.2), (0.1, 1.6), (0.8, 1.6), (0.9, 1.2)], 10, black, (steel, steel))
        # the rest of the leg and of the foot
        asta(m, "telaio", "poggiapiedi", [(s * 4.0, 5.4, -7.0), (s * 3.6, 5.0, -10.0), (s * 3.4, 4.6, -13.6)], 0.34, chrome, 5)
        m.box("telaio", "pedana_" + side, (min(s * 0.4, s * 5.0), 4.2, -14.6), (5, 6, 1), lambda a, i, j, w, h: shade(PLASTIC, 1.25 if j == 0 else 0.7 if (i + j) % 2 else 0.95), -0.12)
    for z in (-6.4, 3.4):
        asta(m, "telaio", "traversa", [(-7.2, 2.9, z), (7.2, 5.6, z)], 0.3, steel, 5)
        asta(m, "telaio", "traversa", [(7.2, 2.9, z), (-7.2, 5.6, z)], 0.3, steel, 5)
    cloth = (42, 44, 50)
    fabric, edge = m.region(18, 16, lambda i, j: shade(cloth, 0.75 if i in (0, 17) or j in (0, 15) else 1.18 if i % 4 == 1 else 1.0)), m.swatch(shade(cloth, 0.8))
    cuscino(m, "telaio", "seduta", 0, 6.9, 5.8, 7.0, -6.8, 3.8, fabric, edge)
    cuscino(m, "telaio", "schienale", 0, 6.8, 7.4, 17.0, 4.2, 5.2, fabric, edge, 0.7)
    # the pocket behind, with a newspaper in it
    m.flat("telaio", "tasca", [(-4.4, 12.0, 6.15), (4.4, 12.0, 6.15), (4.4, 7.6, 5.7), (-4.4, 7.6, 5.7)], m.region(12, 6, lambda i, j: shade(cloth, 1.4 if j == 0 else 0.9)), towards=(0, 9, 400))
    m.box("telaio", "giornale", (-3.0, 9.4, 6.2), (6, 5, 1), lambda a, i, j, w, h: (232, 228, 216) if (j + i // 3) % 3 else (150, 148, 142), -0.3)
    return m


def main(argv):
    all_ = [carrozzina(c, k) for k, c in enumerate(COLOURS)]
    if "--foglio" in argv:
        from facce_bb import foglio
        for m in all_:
            m.lights = [0] * len(m.quads)
        foglio(argv[argv.index("--foglio") + 1], {"carrozzina_%d" % k: m for k, m in enumerate(all_)}, 420, 3, -34, 14)
        return
    os.makedirs(SHEETS, exist_ok=True)
    for k, m in enumerate(all_):
        m.trim()
        m.img.save(os.path.join(SHEETS, "carrozzina_%d.png" % k), optimize=True)
    all_[0].write("residents", "carrozzina")
    mcp = Mcp()
    try:
        text = all_[0].project(mcp, "personaggi", "carrozzina", [("carrozzina_%d" % k, m.img) for k, m in enumerate(all_)])
        if '"passed": true' not in text:
            print(text[:600])
    finally:
        mcp.close()


if __name__ == "__main__":
    main(sys.argv[1:])
