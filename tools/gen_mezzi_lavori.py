#!/usr/bin/env python3
"""
The two machines of the road works that take half a street (phase 19 [UL-19]): a mini excavator of three tonnes on its rubber tracks, with the blade, the open
cab and the arm in three pieces, and a tandem roller with its two steel drums under the canopy; both yellow, no brand, a man of the crew at the levers with the
helmet and the orange vest. Their work is a clip of Blockbench: «scava» (down into the hole, the bucket pulled in and curled, up, round to the heap, emptied,
back) and «rulla» (four metres forward and back, the drums turning as they go).

    python -P -E tools/gen_mezzi_lavori.py            textures, the projects (art/blockbench/lavori), export, MezziLavoriModels.java
    python -P -E tools/gen_mezzi_lavori.py out.png    and a sheet with both, still and at work

Sixteen pixels to the metre; facing north, the ground at 0. The heap of earth is on the right of the excavator.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import Figure, clips, geometry, hexc, plain, shade  # noqa: E402
from gen_veicoli import leg, person  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "civic", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "lavori")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "civic", "client", "MezziLavoriModels.java")
YELLOW, DARK, STEEL, RUBBER = hexc("#ECAE1C"), (44, 45, 48), (150, 154, 158), (30, 30, 32)
VEST, HELMET = "#E8641C", "#F0E040"


def painted(side, i, j, w, h):
    """Yellow paint, its edges a little darker, dusty towards the ground."""
    edge = 0.84 if i in (0, w - 1) or j in (0, h - 1) else 1.0
    return shade(YELLOW, {"up": 1.08, "down": 0.66}.get(side, 1.0) * edge * (0.92 if j > h * 0.75 and side not in ("up", "down") else 1.0))


def grille(side, i, j, w, h):
    if side in ("right", "left", "back") and 2 <= j <= h - 4 and 2 <= i <= w - 3:
        return shade(DARK, 1.25 if j % 2 else 0.8)
    return painted(side, i, j, w, h)


def track(side, i, j, w, h):
    """A rubber track: its pads above, below and at the ends; on the sides the wheels it runs on."""
    if side in ("right", "left"):
        if 2 <= j <= h - 3:
            for c in (4, 12, 20, w - 5):
                if math.hypot(i - c, (j - (h - 1) / 2) * 1.1) < 2.6:
                    return shade(STEEL, 0.75)
            return shade(DARK, 0.9)
        return shade(RUBBER, 1.25 if i % 3 == 0 else 0.9)
    along = j if side in ("up", "down") else j
    return shade(RUBBER, 1.45 if along % 3 == 0 else 0.95)


def cab(side, i, j, w, h):
    """Four posts and a roof: between them one sees who works; a low panel all round but for the door."""
    if side in ("up", "down"):
        return shade(DARK, 1.1) if side == "up" else None
    if i < 1 or i >= w - 1 or j < 2:
        return shade(DARK, 1.15)
    if j >= h - 7 and side != "left":
        return painted(side, i, j, w, h)
    if j == h - 8 and side != "left":
        return shade(DARK, 1.0)
    return None


def steel(side, i, j, w, h):
    return shade(STEEL, {"up": 1.1, "down": 0.7}.get(side, 1.0) * (1.1 if (i * 5 + j * 3) % 11 == 0 else 0.96))


def bucket(side, i, j, w, h):
    return shade((92, 88, 82), 1.12 if (i + j) % 5 == 0 else 0.92)


def excavator():
    f = Figure(9910, 256, 256, grain=0.02)
    f.bone("escavatore", (0, 0, 0))
    for name, x in (("sx", -12), ("dx", 7)):
        f.box("escavatore", "cingolo_" + name, (x, 0, -17), (5, 8, 34), track if name == "sx" else None, like=None if name == "sx" else "cingolo_sx")
    f.box("escavatore", "telaio", (-7, 3, -9), (14, 5, 18), plain(DARK))
    f.box("escavatore", "lama", (-12, 1, -23), (24, 7, 2), painted)
    for name, x in (("sx", -7), ("dx", 5)):
        f.box("escavatore", "braccio_lama_" + name, (x, 3, -21), (2, 2, 13), plain(DARK))
    f.bone("torretta", (0, 9, 0), "escavatore")
    f.box("torretta", "ralla", (-5, 8, -5), (10, 1, 10), plain(DARK))
    f.box("torretta", "piattaforma", (-11, 9, -12), (22, 3, 26), painted)
    f.box("torretta", "cofano", (-11, 12, 4), (22, 10, 9), grille)
    f.box("torretta", "contrappeso", (-10, 10, 14), (20, 9, 2), plain((58, 60, 64)))
    f.box("torretta", "scarico", (7, 22, 7), (2, 5, 2), plain(DARK))
    f.box("torretta", "sedile", (-9, 12, 0), (8, 3, 4), plain((40, 40, 44)))
    person(f, "operatore", (-5, 15, 0), "#CFA078", "#3A2A20", VEST, parent="torretta", reach=42, cap=HELMET, moustache=True)
    for name, x in (("destra", -3), ("sinistra", -7)):
        leg(f, "operatore", name, (x, 16, 0), (12.5, -7), (52, 60, 84), shoe=(52, 40, 30))
    f.box("torretta", "cabina", (-11, 12, -11), (12, 25, 15), cab)
    f.box("torretta", "leve", (-9, 12, -9), (1, 9, 1), plain(DARK))
    f.bone("braccio", (5, 14, -10), "torretta", (30, 0, 0))
    f.box("braccio", "braccio_box", (3, 11, -42), (4, 6, 34), painted)
    f.box("braccio", "cilindro_braccio", (4, 17, -34), (2, 2, 18), steel)
    f.bone("avambraccio", (5, 14, -41), "braccio", (-14, 0, 0))
    f.box("avambraccio", "avambraccio_box", (3, -11, -43), (4, 28, 4), painted)
    f.box("avambraccio", "cilindro_avambraccio", (4, -4, -45), (2, 16, 2), steel)
    f.bone("benna", (5, -10, -41), "avambraccio", (-20, 0, 0))
    f.box("benna", "benna_dorso", (0, -20, -45), (10, 11, 2), bucket)
    f.box("benna", "benna_fondo", (0, -20, -43), (10, 2, 8), bucket)
    for name, x in (("sx", 0), ("dx", 9)):
        f.box("benna", "benna_fianco_" + name, (x, -18, -43), (1, 9, 7), bucket)
    for k in range(4):
        f.box("benna", "dente_%d" % k, (1 + k * 2 + (k > 1), -20, -35), (1, 1, 2), steel)
    # the arm at rest is drawn as it stands with the bucket over the hole; the clip adds to it
    f.clip("scava", 10, {
        "torretta": [(0, (0, 0, 0)), (4.6, (0, 0, 0)), (6.0, (0, -46, 0)), (7.6, (0, -46, 0)), (9.0, (0, 0, 0)), (10, (0, 0, 0))],
        "braccio": [(0, (0, 0, 0)), (1.4, (-21, 0, 0)), (3.2, (-17, 0, 0)), (4.6, (14, 0, 0)), (7.6, (14, 0, 0)), (9.0, (2, 0, 0)), (10, (0, 0, 0))],
        "avambraccio": [(0, (24, 0, 0)), (1.4, (24, 0, 0)), (3.2, (-14, 0, 0)), (4.6, (-6, 0, 0)), (6.2, (12, 0, 0)), (7.6, (16, 0, 0)), (9.0, (24, 0, 0)), (10, (24, 0, 0))],
        "benna": [(0, (10, 0, 0)), (1.4, (4, 0, 0)), (3.2, (-58, 0, 0)), (4.6, (-78, 0, 0)), (6.2, (-78, 0, 0)), (6.9, (24, 0, 0)), (7.6, (24, 0, 0)), (9.0, (10, 0, 0)), (10, (10, 0, 0))],
    })
    return f


def roller():
    f = Figure(9911, 256, 256, grain=0.02)
    f.bone("rullo", (0, 0, 0))
    r = 8
    s = round(2 * r * math.tan(math.pi / 8))

    def drum(side, i, j, w, h):
        return shade(STEEL, (1.12 if side in ("up", "down", "front", "back") else 0.72) * (0.9 if (i * 3 + j) % 13 == 0 else 1.0))
    for name, z in (("anteriore", -14), ("posteriore", 14)):
        bone = "tamburo_" + name
        f.bone(bone, (0, r, z), "rullo")
        for k in range(4):
            slab = f.bone("%s_%d" % (bone, k), (0, r, z), bone, (45 * k, 0, 0))
            f.box(slab, slab + "_box", (-10, 0, z - s // 2 - (1 if s % 2 else 0)), (20, 2 * r, s), drum if name == "anteriore" and k == 0 else None, like=None if name == "anteriore" and k == 0 else "tamburo_anteriore_0_box")
        for side, x in (("sx", -12), ("dx", 11)):
            f.box("rullo", "forcella_%s_%s" % (name, side), (x, r - 1, z - 2), (1, 10, 4), plain(DARK))
    f.box("rullo", "telaio", (-12, 13, -15), (24, 4, 30), plain(DARK))
    f.box("rullo", "cofano", (-10, 17, -20), (20, 9, 12), grille)
    f.box("rullo", "serbatoio", (-10, 17, 10), (20, 8, 9), painted)
    f.box("rullo", "pedana", (-11, 17, -8), (22, 1, 18), plain((70, 70, 74)))
    f.box("rullo", "sedile", (-4, 18, 4), (8, 4, 6), plain((40, 40, 44)))
    f.box("rullo", "schienale", (-4, 22, 9), (8, 8, 1), plain((40, 40, 44)))
    f.box("rullo", "piantone", (-1, 18, -6), (2, 10, 2), plain(DARK))
    f.box("rullo", "volante", (-3, 28, -7), (6, 1, 5), plain((26, 26, 28)))
    person(f, "operatore", (0, 22, 5), "#B88660", "#241C18", VEST, parent="rullo", reach=50, cap=HELMET)
    for name, x in (("destra", 2), ("sinistra", -2)):
        leg(f, "operatore", name, (x, 23, 5), (19.5, -3), (52, 60, 84), shoe=(52, 40, 30))
    for k, (x, z) in enumerate(((-11, -8), (9, -8), (-11, 9), (9, 9))):
        f.box("rullo", "montante_%d" % k, (x, 18, z), (2, 26, 2), plain(DARK))
    f.box("rullo", "tettuccio", (-12, 44, -10), (24, 2, 22), painted)
    f.box("rullo", "lampeggiante", (-2, 46, 6), (4, 3, 4), lambda side, i, j, w, h: shade((240, 150, 30), 1.15 if side == "up" else 1.0))
    go, turn = 64, math.degrees(64 / r)
    keys = [(0, 0), (8, 1), (9.5, 1), (17.5, 0), (19, 0)]
    f.clip("rulla", 19, {"rullo/position": [(t, (0, 0, -go * k)) for t, k in keys], "tamburo_anteriore": [(t, (-turn * k, 0, 0)) for t, k in keys], "tamburo_posteriore": [(t, (-turn * k, 0, 0)) for t, k in keys]})
    return f


DOC = """The mini excavator and the roller of the road works as the Blockbench MCP exports them from art/blockbench/lavori, sixteen pixels to the metre, with the clips of
their work. Written by tools/gen_mezzi_lavori.py: change them there."""


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    mcp = Mcp()
    try:
        body = ""
        for name, f in (("escavatore", excavator()), ("rullo", roller())):
            f.skin.img.save(os.path.join(OUT, name + ".png"))
            f.skin.img.save(os.path.join(ART, "textures", name + "_lavori.png"))
            code = entita_bb.build(mcp, "lavori", name, f.dictionary(), [(name, f.skin.img)], name.capitalize() + "Model")
            body += geometry(name, code) + clips(name.upper(), f.dictionary())
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.civic.client", "MezziLavoriModels", DOC, body))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("lavori/escavatore", None, 0, "three-quarter"), ("lavori/escavatore", "scava", 1.4, "right"), ("lavori/escavatore", "scava", 3.2, "right"), ("lavori/escavatore", "scava", 4.6, "right"),
                                               ("lavori/escavatore", "scava", 6.9, "top"), ("lavori/rullo", None, 0, "three-quarter"), ("lavori/rullo", None, 0, "right"), ("lavori/rullo", "rulla", 8, "front")], cols=4)
    finally:
        mcp.close()
