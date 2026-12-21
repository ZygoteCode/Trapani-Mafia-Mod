#!/usr/bin/env python3
"""
The flocks of the province (phase 20 [PV-38]): the ewes of the Belice valley, white with reddish marks on the face and long hanging ears, the ram with his horns, the lambs
(the same body, smaller), and the big shaggy white dog of the sheepfolds, the cane di mannara. Made through the Blockbench MCP as tools/entita_bb.py says, with their clips.

    python -P -E tools/gen_gregge.py [out.png]     projects (art/blockbench/fauna), GreggeModels.java, the textures of the coats

Sixteen pixels to the block, the front towards -z, the feet at 0. A ewe is seventy centimetres tall at the withers, the dog as much.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import Figure, clips, geometry, hexc, mix, shade, wave  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "personaggi", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "fauna")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "personaggi", "client", "GreggeModels.java")
DOC = "The sheep and the dog of the flocks, as the Blockbench MCP exports them from art/blockbench/fauna. Written by tools/gen_gregge.py: do not change it by hand."
HOOF, EYE = (52, 44, 40), (38, 28, 22)
# the coats of the ewes: the wool, the marks of the face and of the legs
PECORE = [("#EDE6D6", "#A8623A"), ("#E4DAC4", "#8A4A2C"), ("#F2ECDF", "#C08A5C"), ("#DDD2BC", "#6E3E28")]
REST = (0, 0, 0)


def chance(*k):
    v = math.sin(sum((n + 1.7) * f for n, f in zip(k, (127.1, 311.7, 74.7, 19.3)))) * 43758.5453
    return v - math.floor(v)


def pecora(coat=0):
    wool, mark = (hexc(c) for c in PECORE[coat])
    face = mix(wool, (236, 214, 196), 0.5)
    f = Figure(4200 + coat, 128, 64, 0.02)

    def fleece(side, i, j, w, h):
        """Curls: darker hollows between lighter tufts; dirtier below."""
        c = shade(wool, {"up": 1.04, "down": 0.74}.get(side, 1.0 - 0.018 * j))
        curl = chance(i // 2, j // 2, coat)
        return shade(c, 0.86 if curl < 0.28 else 1.05 if curl > 0.8 else 0.97 if (i + j) % 2 else 1.0)

    def head(side, i, j, w, h):
        if side in ("right", "left"):
            near = w - 1 - i if side == "right" else i  # how far from the nose
            if j == 1 and near == 2:
                return EYE
            return mark if near > 1 and j < 3 and chance(i, j, coat, 2) < 0.8 or near > 3 else face
        if side == "front":
            return (92, 62, 54) if j == h - 2 and i in (1, 2) else face if j > 1 else mark if i in (0, w - 1) else face
        return mark if side == "up" and chance(i, j, coat, 5) < 0.5 else face

    f.bone("body", (0, 10, 0))
    f.box("body", "vello", (-4, 5, -7), (8, 8, 14), fleece, 0.35)
    f.box("body", "vello_sopra", (-3, 13, -6), (6, 1, 12), fleece, 0.3)
    f.box("body", "mammella", (-2, 4.4, 2), (4, 1, 4), lambda side, i, j, w, h: (226, 178, 164))
    f.bone("coda", (0, 11, 7), "body", (-14, 0, 0))
    f.box("coda", "coda", (-1, 5, 7), (2, 6, 1), fleece)
    f.bone("collo", (0, 11, -6), "body")
    f.box("collo", "collo", (-2.5, 9, -10), (5, 6, 5), fleece, 0.1)
    f.bone("testa", (0, 14, -9), "collo")
    f.box("testa", "muso", (-2, 11.5, -15), (4, 5, 7), head)
    f.box("testa", "naso", (-1.5, 11, -16), (3, 3, 1), lambda side, i, j, w, h: (206, 160, 148) if side == "front" and j == 1 else face)
    f.box("testa", "ciuffo", (-2, 16, -11), (4, 1, 4), fleece, 0.2)
    for name, s in (("destro", 1), ("sinistro", -1)):
        ear = f.bone("orecchio_" + name, (s * 2, 15.5, -10), "testa", (0, 0, -s * 28))
        f.box(ear, ear, (2 if s > 0 else -3, 11, -11), (1, 5, 2), lambda side, i, j, w, h: shade(mark, 0.95) if side != "left" else (222, 176, 160), like=None if s > 0 else "orecchio_destro")
        # the horns of the ram: they are there for all, the game shows them only on him
        horn = f.bone("corno_" + name, (s * 1.8, 16, -10), "testa")
        ring = lambda side, i, j, w, h: shade((176, 154, 118), 0.8 if (i + j) % 2 else 1.05)  # noqa: E731
        f.box(horn, horn + "_1", (1.6 if s > 0 else -3.6, 15.5, -10.5), (2, 2, 3), ring, like=None if s > 0 else "corno_destro_1")
        f.box(horn, horn + "_2", (3 if s > 0 else -5, 13, -9), (2, 4, 2), ring, like=None if s > 0 else "corno_destro_2")
        f.box(horn, horn + "_3", (3 if s > 0 else -5, 12.5, -12), (2, 2, 3), ring, like=None if s > 0 else "corno_destro_3")
    f.box("collo", "campana_collare", (-3, 9.4, -10), (6, 1, 5), lambda side, i, j, w, h: (112, 74, 46), -0.2)
    f.box("collo", "campana", (-1, 7, -10.6), (2, 3, 2), lambda side, i, j, w, h: shade((188, 146, 62), 1.1 if i == 0 else 0.92))
    for name, x, z in (("ds", 1.5, -5), ("dd", -3.5, -5), ("ps", 1.5, 4), ("pd", -3.5, 4)):
        leg = f.bone("zampa_" + name, (x + 1, 6, z + 1), "body")
        f.box(leg, leg, (x, 0, z), (2, 6, 2), lambda side, i, j, w, h: HOOF if j == h - 1 or side == "down" else mark if chance(i, j // 2, coat, 9) < 0.22 else shade(face, 0.96), like=None if name == "ds" else "zampa_ds")
    f.clip("riposo", 6, {"collo": [(0, (8, 0, 0)), (2, (4, 10, 0)), (3.4, (6, -14, 0)), (6, (8, 0, 0))], "testa": [(0, REST), (2.6, (-4, 0, 6)), (4, (2, 0, 0)), (6, REST)], "coda": wave(6, 1.5, (-2, 0, -4), (2, 0, 4)),
                         "orecchio_destro": [(0, REST), (1.8, REST), (1.95, (0, 0, -26)), (2.1, REST), (6, REST)], "orecchio_sinistro": [(0, REST), (4.4, REST), (4.55, (0, 0, 26)), (4.7, REST), (6, REST)]})
    f.clip("bruca", 5, {"collo": [(0, (-58, 0, 0)), (1.6, (-60, 9, 0)), (3.2, (-58, -10, 0)), (5, (-58, 0, 0))], "testa": wave(5, 0.25, (-6, 0, 0), (2, 0, 0)), "coda": wave(5, 0.5, (0, 0, -7), (0, 0, 7))})
    f.clip("bela", 1.6, {"collo": [(0, REST), (0.25, (16, 0, 0)), (1.2, (14, 0, 0)), (1.6, REST)], "testa": [(0, REST), (0.25, (10, 0, 0)), (0.5, (2, 0, 0)), (0.75, (10, 0, 0)), (1, (3, 0, 0)), (1.6, REST)]})
    f.clip("sdraiata", 6, {"body/position": [(0, (0, -5, 0))], "collo": [(0, (4, 0, 0)), (3, (0, 16, 0)), (6, (4, 0, 0))], "testa": wave(6, 0.3, (-2, 0, 0), (3, 0, 2)),
                           **{"zampa_" + n: [(0, ((-78 if n[0] == "d" else 82), 0, (10 if n[1] == "s" else -10)))] for n in ("ds", "dd", "ps", "pd")}})
    f.clip("passi", 1, {"zampa_ds": [(0, (26, 0, 0)), (0.5, (-26, 0, 0)), (1, (26, 0, 0))], "zampa_pd": [(0, (24, 0, 0)), (0.5, (-24, 0, 0)), (1, (24, 0, 0))], "zampa_dd": [(0, (-26, 0, 0)), (0.5, (26, 0, 0)), (1, (-26, 0, 0))],
                        "zampa_ps": [(0, (-24, 0, 0)), (0.5, (24, 0, 0)), (1, (-24, 0, 0))], "collo": wave(1, 0.25, (-3, 0, 0), (3, 0, 0)), "body": wave(1, 0.5, (0, 0, -1.5), (0, 0, 1.5))}, adds=True)
    return f


def cane():
    """The dog of the sheepfolds of Sicily: big, white, shaggy, with a grey patch over an eye."""
    white, grey = hexc("#EFEAE0"), hexc("#A79C8E")
    f = Figure(4300, 128, 64, 0.02)

    def coat(side, i, j, w, h):
        lock = chance(i, j // 3, 3)
        c = grey if chance(i // 4, j // 3, 8) > 0.86 and side != "down" else white
        return shade(c, (0.8 if side == "down" else 1.02) * (0.88 if lock < 0.3 else 1.04 if lock > 0.8 else 1.0) * (1 - 0.012 * j))

    def head(side, i, j, w, h):
        if side == "front" and j == 2 and i in (1, 4):
            return EYE
        if side in ("front", "up", "right") and i > (2 if side != "right" else -1) and j < 3 and side != "front":
            return grey
        return coat(side, i, j, w, h)
    f.bone("body", (0, 10, 0))
    f.box("body", "torace", (-3.5, 6, -7), (7, 8, 7), coat, 0.3)
    f.box("body", "fianchi", (-3, 7, 0), (6, 6, 8), coat, 0.3)
    f.box("body", "frange", (-3, 4.6, -6), (6, 2, 12), lambda side, i, j, w, h: coat(side, i, j, w, h) if side != "down" and (j == 0 or i % 2) else None)
    f.bone("coda", (0, 12, 8), "body", (-52, 0, 0))
    f.box("coda", "coda", (-1.5, 4, 7), (3, 9, 3), coat, 0.1)
    f.bone("collo", (0, 12, -6), "body")
    f.box("collo", "collare_pelo", (-3, 10, -9), (6, 6, 4), coat, 0.25)
    f.bone("testa", (0, 15, -8), "collo")
    f.box("testa", "testa", (-3, 12, -13), (6, 6, 6), head)
    f.box("testa", "muso", (-1.5, 12, -17), (3, 3, 4), lambda side, i, j, w, h: (34, 30, 30) if side == "front" and j == 0 or side == "up" and j == h - 1 else (92, 60, 58) if side == "front" and j == 2 else coat(side, i, j, w, h))
    for name, s in (("destro", 1), ("sinistro", -1)):
        ear = f.bone("orecchio_" + name, (s * 3, 17, -10), "testa", (0, 0, -s * 12))
        f.box(ear, ear, (3 if s > 0 else -4, 12.5, -12), (1, 5, 3), lambda side, i, j, w, h: shade(grey, 0.95), like=None if s > 0 else "orecchio_destro")
    f.box("collo", "collare", (-3, 10.4, -9), (6, 1, 4), lambda side, i, j, w, h: (120, 44, 34), 0.35)
    for name, x, z in (("ds", 1, -6), ("dd", -3.5, -6), ("ps", 1, 5), ("pd", -3.5, 5)):
        leg = f.bone("zampa_" + name, (x + 1.25, 7, z + 1), "body")
        f.box(leg, leg, (x, 0, z), (3, 7, 2), coat, -0.15, like=None if name == "ds" else "zampa_ds")
    f.clip("riposo", 4, {"coda": wave(4, 0.4, (0, -14, 0), (0, 14, 0)), "testa": [(0, REST), (1.2, (0, 24, 0)), (2.4, (4, -20, 0)), (4, REST)]})
    f.clip("abbaia", 1, {"testa": [(0, REST), (0.12, (22, 0, 0)), (0.26, (2, 0, 0)), (0.4, (22, 0, 0)), (0.56, (2, 0, 0)), (1, REST)], "coda": wave(1, 0.25, (10, -10, 0), (10, 10, 0)), "body": [(0, REST), (0.12, (3, 0, 0)), (0.3, REST), (0.42, (3, 0, 0)), (1, REST)]})
    f.clip("seduto", 5, {"body": [(0, (32, 0, 0))], "body/position": [(0, (0, -3, 1))], "collo": [(0, (-26, 0, 0))], "testa": [(0, REST), (2, (0, 26, 0)), (3.4, (0, -22, 6)), (5, REST)], "coda": wave(5, 0.5, (-30, -12, 0), (-30, 12, 0)),
                         "zampa_ds": [(0, (-32, 0, 0))], "zampa_dd": [(0, (-32, 0, 0))], "zampa_ps": [(0, (-104, 0, 8))], "zampa_pd": [(0, (-104, 0, -8))]})
    f.clip("passi", 0.7, {"zampa_ds": [(0, (32, 0, 0)), (0.35, (-32, 0, 0)), (0.7, (32, 0, 0))], "zampa_pd": [(0, (30, 0, 0)), (0.35, (-30, 0, 0)), (0.7, (30, 0, 0))], "zampa_dd": [(0, (-32, 0, 0)), (0.35, (32, 0, 0)), (0.7, (-32, 0, 0))],
                          "zampa_ps": [(0, (-30, 0, 0)), (0.35, (30, 0, 0)), (0.7, (-30, 0, 0))], "coda": [(0, (20, 0, 0))]}, adds=True)
    return f


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    mcp = Mcp()
    try:
        ewes, dog = [pecora(k) for k in range(len(PECORE))], cane()
        for k, f in enumerate(ewes):
            f.skin.img.save(os.path.join(OUT, "pecora_%d.png" % k))
        dog.skin.img.save(os.path.join(OUT, "cane_mannara.png"))
        a = entita_bb.build(mcp, "fauna", "pecora", ewes[0].dictionary(), [("pecora_%d" % k, f.skin.img) for k, f in enumerate(ewes)], "PecoraModel")
        b = entita_bb.build(mcp, "fauna", "cane_mannara", dog.dictionary(), [("cane_mannara", dog.skin.img)], "CaneModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.personaggi.client", "GreggeModels", DOC, geometry("pecora", a) + "\n" + geometry("cane", b) + "\n" + clips("PECORA", ewes[0].dictionary()) + "\n" + clips("CANE", dog.dictionary())))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("fauna/pecora", "riposo", 0, "three-quarter"), ("fauna/pecora", "bruca", 0.5, "right"), ("fauna/pecora", "passi", 0.1, "right"), ("fauna/pecora", "sdraiata", 0, "three-quarter"),
                                               ("fauna/cane_mannara", "riposo", 0, "three-quarter"), ("fauna/cane_mannara", "abbaia", 0.12, "right"), ("fauna/cane_mannara", "seduto", 0, "three-quarter"), ("fauna/pecora", "bela", 0.25, "front")], cols=4, size=480)
    finally:
        mcp.close()
