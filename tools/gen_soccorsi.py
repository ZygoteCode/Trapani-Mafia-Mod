#!/usr/bin/env python3
"""
The animals the fire brigade is called for (phase 26 [VF-18, VF-28]): the horse, the dog (two of the street, and the one of the searches with its harness), the hedgehog, the grass snake, the gull with a line round its leg; the drone of the searches, that moves as they do; and what the sea takes away with somebody on it: the pink flamingo one blows up, the air bed, the canoe. Made through the
Blockbench MCP as tools/entita_bb.py says, with their clips: calm, busy with something, frightened, lying down, walking.

    python -P -E tools/gen_soccorsi.py [out.png]     projects (art/blockbench/fauna), SoccorsiModels.java, the textures of the coats

The front towards -z, the feet at 0. The horse is drawn as large as it is, sixteen pixels to the block; the others larger, so that a face fits in them: the game draws the dog at 0.7, the snake at 0.5, the hedgehog and the gull at 0.4.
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
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "personaggi", "client", "SoccorsiModels.java")
DOC = "The animals the fire brigade is called for, as the Blockbench MCP exports them from art/blockbench/fauna. Written by tools/gen_soccorsi.py: do not change it by hand."
REST, EYE = (0, 0, 0), (28, 24, 22)
LEGS = ("ds", "dd", "ps", "pd")


def chance(*k):
    v = math.sin(sum((n + 1.7) * f for n, f in zip(k, (127.1, 311.7, 74.7, 19.3)))) * 43758.5453
    return v - math.floor(v)


def trot(length, wide, more=None):
    """Four legs, across from each other two by two."""
    half = length / 2
    out = {}
    for n, s in (("ds", 1), ("pd", 0.92), ("dd", -1), ("ps", -0.92)):
        out["zampa_" + n] = [(0, (wide * s, 0, 0)), (half, (-wide * s, 0, 0)), (length, (wide * s, 0, 0))]
    out.update(more or {})
    return out


def chini(f):
    """In these figures more than nothing about x is down, for the neck and for the whole of the animal: to Blockbench it is the other way round."""
    for bone in ("collo", "testa"):
        if bone in f.bones and len(f.bones[bone]) == 3:
            parent, pivot, (x, y, z) = f.bones[bone]
            f.bones[bone] = (parent, pivot, (-x, y, z))
    for length, keys in f.clips.values():
        for name in keys:
            if "/" not in name:
                keys[name] = [(t, (-x, y, z)) for t, (x, y, z) in keys[name]]
    return f


def cavallo(coat=0):
    fur, mane, sock = ((hexc("#8A5230"), hexc("#2A201A"), hexc("#EDE6DA")), (hexc("#B9B2A6"), hexc("#6E675E"), hexc("#D9D3C8")))[coat]
    f = Figure(4500 + coat, 128, 128, 0.02)

    def hair(side, i, j, w, h):
        c = shade(fur, {"up": 1.06, "down": 0.74}.get(side, 1.0 - 0.014 * j))
        return shade(c, 0.93 if coat and chance(i // 2, j // 2, 3) < 0.35 else 1.04 if chance(i, j, 9) > 0.86 else 1.0)

    def head(side, i, j, w, h):
        if side in ("right", "left") and j == 2 and (i == w - 3):
            return EYE
        if side == "front" and i in (w // 2 - 1, w // 2) and coat == 0:
            return sock  # the blaze
        return hair(side, i, j, w, h)
    f.bone("body", (0, 18, 0))
    f.box("body", "tronco", (-5, 13, -11), (10, 10, 22), hair, 0.2)
    f.box("body", "petto", (-4, 13.5, -13), (8, 9, 2), hair)
    f.bone("collo", (0, 21, -10), "body", (32, 0, 0))
    f.box("collo", "collo", (-2.5, 19, -14), (5, 14, 7), hair, 0.1)
    f.box("collo", "criniera", (-1, 20, -7.4), (2, 14, 2), lambda side, i, j, w, h: shade(mane, 0.9 if (i + j) % 3 == 0 else 1.0))
    f.bone("testa", (0, 32, -11), "collo", (-24, 0, 0))
    f.box("testa", "testa", (-3, 29, -17), (6, 6, 8), head)
    f.box("testa", "muso", (-2.5, 28.6, -22), (5, 5, 5), lambda side, i, j, w, h: shade(fur, 0.62) if side == "front" and j >= 2 or j == h - 1 else (30, 24, 22) if side == "front" and j == 1 and i in (0, 4) else hair(side, i, j, w, h))
    f.box("testa", "ciuffo", (-1.5, 35, -14), (3, 1, 4), lambda side, i, j, w, h: mane)
    for name, s in (("destro", 1), ("sinistro", -1)):
        ear = f.bone("orecchio_" + name, (s * 2, 35, -10.5), "testa")
        f.box(ear, ear, (1 if s > 0 else -3, 35, -11), (2, 3, 1), lambda side, i, j, w, h: None if j == 0 and i == 0 and side in ("front", "back") else shade(fur, 0.9), like=None if s > 0 else "orecchio_destro")
    f.bone("coda", (0, 22, 11), "body", (-16, 0, 0))
    f.box("coda", "coda", (-1.5, 8, 10.5), (3, 14, 2), lambda side, i, j, w, h: shade(mane, 0.88 if (i * 2 + j) % 5 == 0 else 1.0))
    for name, x, z in (("ds", 1.4, -10), ("dd", -4.4, -10), ("ps", 1.4, 7), ("pd", -4.4, 7)):
        leg = f.bone("zampa_" + name, (x + 1.5, 13.6, z + 1.5), "body")
        f.box(leg, leg, (x, 0, z), (3, 14, 3), lambda side, i, j, w, h: (44, 38, 34) if j > 11 or side == "down" else sock if j > 8 and coat == 0 else shade(fur, 0.94 - 0.012 * j), like=None if name == "ds" else "zampa_ds")
    f.clip("riposo", 6, {"testa": [(0, REST), (1.6, (6, 14, 0)), (3.4, (-3, -12, 0)), (6, REST)], "coda": wave(6, 0.75, (0, 0, -8), (0, 0, 10)), "orecchio_destro": [(0, REST), (2, REST), (2.15, (0, -30, -14)), (2.4, REST), (6, REST)], "body/position": wave(6, 1.5, REST, (0, 0.18, 0))})
    f.clip("bruca", 5, {"collo": wave(5, 1.25, (66, -4, 0), (70, 4, 0)), "testa": wave(5, 0.31, (4, 0, 0), (12, 0, 0)), "coda": wave(5, 0.62, (0, 0, -10), (0, 0, 10))})
    f.clip("paura", 1.6, {"collo": wave(1.6, 0.4, (-18, -10, 0), (4, 10, 0)), "testa": wave(1.6, 0.2, (-10, 0, 0), (8, 0, 0)), "orecchio_destro": [(0, (-34, 0, 0))], "orecchio_sinistro": [(0, (-34, 0, 0))], "body": wave(1.6, 0.4, (-3, 0, -2.4), (3, 0, 2.4)),
                          "zampa_ds": wave(1.6, 0.4, (-26, 0, 0), (24, 0, 0)), "zampa_dd": wave(1.6, 0.4, (20, 0, 0), (-28, 0, 0)), "coda": wave(1.6, 0.4, (14, 0, -14), (14, 0, 14))})
    f.clip("sdraiato", 6, {"body/position": wave(6, 1.5, (0, -12.4, 0), (0, -12.2, 0)), "collo": wave(6, 3, (6, 0, 0), (10, 8, 0)), "testa": [(0, (6, 0, 0))], "zampa_ds": [(0, (-84, 0, 0))], "zampa_dd": [(0, (-84, 0, 0))], "zampa_ps": [(0, (84, 0, 0))], "zampa_pd": [(0, (84, 0, 0))], "coda": [(0, (24, 0, 30))]})
    f.clip("passi", 1.2, trot(1.2, 24, {"collo": wave(1.2, 0.3, (-3, 0, 0), (4, 0, 0)), "body/position": wave(1.2, 0.3, REST, (0, 0.5, 0)), "coda": wave(1.2, 0.6, (8, 0, -8), (8, 0, 8))}), adds=True)
    return chini(f)


def cane(coat=0):
    fur, dark, belly = ((hexc("#A8794A"), hexc("#3A2C22"), hexc("#D9BC92")), (hexc("#D8C7A8"), hexc("#B49A72"), hexc("#F0E7D6")), (hexc("#8C6A44"), hexc("#241C18"), hexc("#C8A878")))[coat]
    f = Figure(4510 + coat, 64, 64, 0.02)
    harness = coat == 2

    def hair(side, i, j, w, h):
        if side == "up" or side in ("right", "left") and j < 3:
            return shade(dark, 1.05 if chance(i, j, coat) > 0.7 else 0.95) if coat != 1 or chance(i // 3, j, 2) < 0.4 else fur
        return belly if side == "down" or j >= h - 1 else shade(fur, 1.0 - 0.015 * j)

    def head(side, i, j, w, h):
        if side == "front" and j == 2 and i in (1, w - 2):
            return EYE
        if side == "front" and j > 2:
            return belly
        return dark if side == "up" or coat != 1 and side == "front" and j < 2 and 1 < i < w - 2 else fur
    f.bone("body", (0, 11, 0))
    f.box("body", "tronco", (-3.5, 9, -8), (7, 7, 16), hair, 0.1)
    orange = hexc("#E8752A")
    f.box("body", "pettorina", (-4, 8.6, -5), (8, 8, 5), lambda side, i, j, w, h: None if not harness or side in ("front", "back") else (238, 240, 236) if j == 3 or side == "up" and i in (1, w - 2) else shade(orange, 0.86 if side == "down" else 1.0), 0.2)
    f.bone("collo", (0, 14, -7), "body", (-10, 0, 0))
    f.box("collo", "collo", (-2.5, 12, -11), (5, 6, 5), hair)
    f.bone("testa", (0, 18, -9), "collo", (10, 0, 0))
    f.box("testa", "testa", (-3, 15.5, -14), (6, 6, 6), head)
    f.box("testa", "muso", (-1.5, 15.5, -18), (3, 3, 4), lambda side, i, j, w, h: (24, 20, 20) if side == "front" and j == 0 or side == "up" and j == h - 1 and i == 1 else shade(dark, 1.3) if side == "up" and coat != 1 else belly)
    for name, s in (("destro", 1), ("sinistro", -1)):
        ear = f.bone("orecchio_" + name, (s * 2, 21, -10), "testa", (0, 0, -s * (6 if coat != 1 else 70)))
        f.box(ear, ear, (1 if s > 0 else -3, 21, -10.5), (2, 3, 1), lambda side, i, j, w, h: None if j == 0 and i == 0 and side in ("front", "back") else (196, 146, 130) if side == "front" and j == 2 else dark, like=None if s > 0 else "orecchio_destro")
    f.bone("coda", (0, 15, 8), "body", (-40, 0, 0))
    f.box("coda", "coda", (-1, 6, 7.2), (2, 9, 2), lambda side, i, j, w, h: dark if j < 6 else belly)
    for name, x, z in (("ds", 1, -7), ("dd", -3, -7), ("ps", 1, 5), ("pd", -3, 5)):
        leg = f.bone("zampa_" + name, (x + 1, 9.4, z + 1), "body")
        f.box(leg, leg, (x, 0, z), (2, 10, 2), lambda side, i, j, w, h: belly if j > 6 or side == "down" else shade(fur, 0.95), like=None if name == "ds" else "zampa_ds")
    f.clip("riposo", 4, {"coda": wave(4, 0.4, (0, 0, -16), (0, 0, 16)), "testa": [(0, REST), (1.2, (0, 22, 4)), (2.4, (4, -18, 0)), (4, REST)]})
    f.clip("annusa", 2, {"collo": wave(2, 0.5, (52, -12, 0), (56, 12, 0)), "testa": wave(2, 0.25, (4, 0, 0), (12, 0, 0)), "coda": wave(2, 0.25, (26, 0, -18), (26, 0, 18)), "body": [(0, (4, 0, 0))]})
    f.clip("abbaia", 1.2, {"testa": [(0, REST), (0.12, (-22, 0, 0)), (0.26, REST), (0.4, (-22, 0, 0)), (0.56, REST), (1.2, REST)], "body": [(0, REST), (0.12, (-3, 0, 0)), (0.3, REST), (0.42, (-3, 0, 0)), (1.2, REST)], "coda": wave(1.2, 0.2, (20, 0, -20), (20, 0, 20))})
    f.clip("seduto", 5, {"body": [(0, (-32, 0, 0))], "body/position": [(0, (0, -3.4, 1))], "collo": [(0, (26, 0, 0))], "testa": [(0, REST), (2, (0, 24, 0)), (3.4, (0, -22, 6)), (5, REST)], "coda": wave(5, 0.5, (52, 0, -14), (52, 0, 14)),
                         "zampa_ds": [(0, (32, 0, 0))], "zampa_dd": [(0, (32, 0, 0))], "zampa_ps": [(0, (-52, 8, 0))], "zampa_pd": [(0, (-52, -8, 0))]})
    f.clip("passi", 0.6, trot(0.6, 32, {"coda": [(0, (18, 0, 0))], "body/position": wave(0.6, 0.15, REST, (0, 0.4, 0))}), adds=True)
    return chini(f)


def riccio():
    f = Figure(4520, 64, 64, 0.03)
    brown, pale, face = hexc("#5E4A38"), hexc("#C9B596"), hexc("#D8C2A0")
    spines = lambda side, i, j, w, h: shade(face, 0.9) if side == "down" else pale if (i * 3 + j * 5) % 7 < 2 else shade(brown, 0.8 + 0.3 * chance(i, j))  # noqa: E731
    f.bone("body", (0, 4, 0))
    f.box("body", "dorso", (-6, 3, -7), (12, 8, 14), spines)
    f.box("body", "gobba", (-5, 11, -5), (10, 2, 10), spines)
    f.box("body", "aculei_d", (-6.6, 5, -5.5), (1, 6, 11), lambda side, i, j, w, h: pale if (i + j) % 3 == 0 else None if (i + j) % 3 == 1 else brown, 0)
    f.box("body", "aculei_s", (5.6, 5, -5.5), (1, 6, 11), None, 0, like="aculei_d")
    f.bone("testa", (0, 5, -7), "body")
    f.box("testa", "testa", (-3, 2.6, -11), (6, 5, 4), lambda side, i, j, w, h: EYE if side == "front" and j == 1 and i in (1, 4) else face)
    f.box("testa", "naso", (-1, 3.4, -13), (2, 2, 2), lambda side, i, j, w, h: (30, 24, 22) if side == "front" and j == 0 else shade(face, 0.9))
    for name, s in (("destro", 1), ("sinistro", -1)):
        ear = f.bone("orecchio_" + name, (s * 2.4, 7.4, -8.4), "testa")
        f.box(ear, ear, (1.4 if s > 0 else -3.4, 7.2, -9), (2, 2, 1), lambda side, i, j, w, h: shade(face, 0.8), like=None if s > 0 else "orecchio_destro")
    for name, x, z in (("ds", 2, -5), ("dd", -4, -5), ("ps", 2, 3), ("pd", -4, 3)):
        leg = f.bone("zampa_" + name, (x + 1, 3, z + 1), "body")
        f.box(leg, leg, (x, 0, z), (2, 3, 2), lambda side, i, j, w, h: shade(face, 0.75), like=None if name == "ds" else "zampa_ds")
    f.clip("riposo", 4, {"testa": wave(4, 0.5, (-4, -10, 0), (6, 10, 0)), "body": wave(4, 1, REST, (0, 0, 1))})
    f.clip("annusa", 1.6, {"testa": wave(1.6, 0.2, (8, -14, 0), (16, 14, 0))})
    f.clip("palla", 2, {"body/position": wave(2, 0.5, (0, -2.6, 0), (0, -2.4, 0)), "testa/scale": [(0, (0.001,) * 3)], **{"zampa_%s/scale" % n: [(0, (0.001,) * 3)] for n in LEGS}, "body": wave(2, 0.25, (0, 0, -2), (0, 0, 2))})
    f.clip("dorme", 5, {"body/position": [(0, (0, -2.4, 0))], "testa": [(0, (18, 30, 0))], "body": wave(5, 1.25, REST, (1.5, 0, 0))})
    f.clip("passi", 0.5, trot(0.5, 34, {"body": wave(0.5, 0.25, (0, 0, -3), (0, 0, 3))}), adds=True)
    return chini(f)


def biscia():
    """Nine lengths one behind the other, each turned a little on the one before."""
    f = Figure(4530, 64, 64, 0.02)
    olive, dark, collar, belly = hexc("#6E7A4A"), hexc("#3E472C"), hexc("#E6D58A"), hexc("#D9D8B8")
    skin = lambda side, i, j, w, h: belly if side == "down" else dark if side == "up" and (i + j) % 4 == 0 or side in ("right", "left") and i % 3 == 0 and j == 0 else olive  # noqa: E731
    f.bone("body", (0, 1.5, -14))
    before = "body"
    for k in range(8):
        name = "anello_%d" % k if k else "body"
        if k:
            f.bone(name, (0, 1.5, -14 + 6 * k), before)
        thick = 3 if k < 6 else 2
        f.box(name, "tratto_%d" % k, (-thick / 2, 0, -14 + 6 * k), (thick, thick, 6), skin, like=None if k in (0, 6) else "tratto_0" if k < 6 else "tratto_6")
        before = name
    f.bone("testa", (0, 1.5, -14), "body")
    f.box("testa", "testa", (-2, 0.4, -19), (4, 3, 5), lambda side, i, j, w, h: collar if side in ("right", "left", "up") and (i == 0 if side != "up" else j == 0) else EYE if side in ("right", "left") and j == 0 and i == w - 2 else belly if side == "down" or j == h - 1 else olive)
    f.bone("lingua", (0, 1.2, -19), "testa")
    f.box("lingua", "lingua", (-0.5, 1, -22), (1, 0, 3), lambda side, i, j, w, h: (190, 40, 50))

    def bends(low, high, lift=0.0):
        out = {}
        for k in range(1, 8):
            s = 1 if k % 4 in (1, 2) else -1
            out["anello_%d" % k] = [(0, (0, low * s, 0)), (1, (0, high * s, 0)), (2, (0, low * s, 0))]
        return out
    tongue = {"lingua/scale": [(0, (1, 1, 0.001)), (0.5, (1, 1, 0.001)), (0.6, WHOLE), (0.8, WHOLE), (0.9, (1, 1, 0.001)), (2, (1, 1, 0.001))]}
    f.clip("riposo", 2, {**bends(34, 38), "testa": wave(2, 1, (-8, -10, 0), (-12, 12, 0)), **tongue})
    f.clip("annusa", 2, {**bends(26, 40), "testa": wave(2, 0.5, (-14, -16, 0), (-6, 16, 0)), **tongue})
    f.clip("fugge", 0.8, {**{"anello_%d" % k: wave(0.8, 0.2, (0, 30 if k % 2 else -30, 0), (0, -30 if k % 2 else 30, 0)) for k in range(1, 8)}, "testa": [(0, (-4, 0, 0))]})
    f.clip("arrotolata", 4, {**{"anello_%d" % k: [(0, (0, 52, 0))] for k in range(1, 8)}, "testa": wave(4, 1, (-20, 20, 0), (-26, 34, 0))})
    f.clip("passi", 0.8, {"anello_%d" % k: wave(0.8, 0.4, (0, 16 if k % 2 else -16, 0), (0, -16 if k % 2 else 16, 0)) for k in range(1, 8)}, adds=True)
    return chini(f)


WHOLE = (1, 1, 1)


def gabbiano():
    f = Figure(4540, 128, 64, 0.02)
    white, grey, black, yellow = hexc("#F2F2EE"), hexc("#A8B2BA"), hexc("#2A2C30"), hexc("#E8B53A")
    f.bone("body", (0, 8, 0))
    f.box("body", "corpo", (-3.5, 6, -6), (7, 7, 13), lambda side, i, j, w, h: shade(white, 0.92 if side == "down" else 1.0))
    f.box("body", "coda", (-2.5, 9, 7), (5, 2, 5), lambda side, i, j, w, h: black if side == "up" and j < 2 else white)
    f.bone("collo", (0, 12, -5), "body")
    f.box("collo", "collo", (-2, 11, -7), (4, 6, 4), white)
    f.bone("testa", (0, 16.5, -5), "collo")
    f.box("testa", "testa", (-2.5, 15.5, -9), (5, 5, 6), lambda side, i, j, w, h: EYE if side in ("right", "left") and j == 1 and i == w - 2 else white)
    f.box("testa", "becco", (-1, 16.4, -13), (2, 2, 4), lambda side, i, j, w, h: (200, 60, 44) if side in ("right", "left", "front") and j == 1 and i > w - 3 else yellow)
    for name, s in (("right", 1), ("left", -1)):
        f.bone(name + "_ala", (s * 3.5, 12.4, -4), "body")
        f.box(name + "_ala", "ala_" + name, (3.5 if s > 0 else -4.5, 6.6, -5), (1, 6, 14), (lambda side, i, j, w, h: black if i < 4 and side in ("right", "left") else grey), like=None if s > 0 else "ala_right")
        f.bone(name + "_zampa", (s * 1.8, 6, 0.5), "body")
        f.box(name + "_zampa", "zampa_" + name, (1.3 if s > 0 else -2.3, 0, 0), (1, 6, 1), yellow, like=None if s > 0 else "zampa_right")
        f.box(name + "_zampa", "piede_" + name, (0.3 if s > 0 else -3.3, 0, -2.4), (3, 1, 3), lambda side, i, j, w, h: shade(yellow, 0.9), like=None if s > 0 else "piede_right")
    f.bone("filo", (1.8, 3, 0.5), "right_zampa")
    f.box("filo", "filo_giro", (0.8, 2, -0.5), (2, 2, 2), lambda side, i, j, w, h: (214, 60, 70) if (i + j) % 2 == 0 else None, 0.1)
    f.box("filo", "filo_coda", (2.6, 0.2, 0), (6, 1, 0), lambda side, i, j, w, h: (214, 60, 70) if (i % 3 != 2) else None)
    f.clip("riposo", 5, {"testa": [(0, REST), (1.4, (0, 40, 0)), (2.6, (6, 34, 0)), (3.6, (0, -36, 0)), (5, REST)], "body": wave(5, 1.25, REST, (1, 0, 0))})
    f.clip("becca", 1.6, {"collo": wave(1.6, 0.4, (30, 0, 0), (52, 10, 0)), "testa": wave(1.6, 0.4, (20, 0, 0), (34, 0, 0)), "body": [(0, (12, 0, 0))]})
    f.clip("agitato", 0.6, {"right_ala": wave(0.6, 0.15, (0, 0, -20), (0, 0, -96)), "left_ala": wave(0.6, 0.15, (0, 0, 20), (0, 0, 96)), "body": wave(0.6, 0.15, (-6, 0, -3), (-2, 0, 3)), "testa": wave(0.6, 0.3, (-20, -10, 0), (-30, 10, 0))})
    f.clip("accovacciato", 5, {"body/position": [(0, (0, -5.4, 0))], "right_zampa/scale": [(0, (1, 0.05, 1))], "left_zampa/scale": [(0, (1, 0.05, 1))], "testa": wave(5, 2.5, (0, -20, 0), (0, 20, 0))})
    f.clip("passi", 0.6, {"right_zampa": [(0, (30, 0, 0)), (0.3, (-30, 0, 0)), (0.6, (30, 0, 0))], "left_zampa": [(0, (-30, 0, 0)), (0.3, (30, 0, 0)), (0.6, (-30, 0, 0))], "body": wave(0.6, 0.3, (0, 0, -4), (0, 0, 4))}, adds=True)
    return chini(f)


def drone():
    """The drone of the searches (phase 26 [VF-47]): it hovers, it looks down, it blinks, it stands on its pad with the rotors still."""
    f = Figure(4550, 64, 64, 0.015)
    shell, dark, orange, steel = hexc("#D9DCDD"), hexc("#2E3137"), hexc("#E8752A"), hexc("#8E979E")
    f.bone("body", (0, 7, 0))
    f.box("body", "scocca", (-4, 5, -6), (8, 4, 12), lambda side, i, j, w, h: orange if side in ("right", "left") and 3 <= i <= 4 or side == "up" and 3 <= j <= 4 else shade(shell, 0.8 if side == "down" else 1.0))
    f.box("body", "dorso", (-3, 9, -4), (6, 1, 8), lambda side, i, j, w, h: (90, 220, 120) if side == "up" and (i, j) == (2, 1) else dark)
    for k, turn in enumerate((45, -45)):
        f.bone("braccio_%d" % k, (0, 7, 0), "body", (0, turn, 0))
        f.box("braccio_%d" % k, "braccio_%d" % k, (-12, 6.4, -1), (24, 1, 2), dark, like=None if k == 0 else "braccio_0")
    for k, (x, z) in enumerate(((8, -8), (-8, -8), (8, 8), (-8, 8))):
        f.box("body", "motore_%d" % k, (x - 1, 6.6, z - 1), (2, 3, 2), lambda side, i, j, w, h: steel, like=None if k == 0 else "motore_0")
        f.box("body", "luce_%d" % k, (x - 0.5, 5.8, z - 0.5), (1, 1, 1), lambda side, i, j, w, h: (240, 60, 50) if k < 2 else (80, 220, 110))
        f.bone("rotore_%d" % k, (x, 9.8, z), "body")
        f.box("rotore_%d" % k, "pala_%d" % k, (x - 6, 9.6, z - 0.5), (12, 1, 1), lambda side, i, j, w, h: shade(dark, 1.4 if i in (0, w - 1) else 1.0), like=None if k == 0 else "pala_0")
    f.bone("camera", (0, 5, -4), "body")
    f.box("camera", "camera", (-1.5, 2.6, -5.5), (3, 3, 3), lambda side, i, j, w, h: (70, 130, 160) if side == "front" and (i, j) == (1, 1) else dark)
    for name, s in (("destro", 1), ("sinistro", -1)):
        f.box("body", "pattino_" + name, (3 if s > 0 else -4, 0, -5), (1, 1, 10), dark, like=None if s > 0 else "pattino_destro")
        for n, z in enumerate((-3, 3)):
            f.box("body", "gambo_%s_%d" % (name, n), (3 if s > 0 else -4, 1, z), (1, 4, 1), dark, like=None if s > 0 and n == 0 else "gambo_destro_0")

    def spin(length, every):
        out = {}
        for k in range(4):
            s, n = 1 if k in (0, 3) else -1, int(round(length / every))
            out["rotore_%d" % k] = [(every * m, (0, s * 360 * m, 0)) for m in range(n + 1)]
        return out
    f.clip("riposo", 2, {**spin(2, 0.25), "body/position": wave(2, 1, (0, -0.6, 0), (0, 0.6, 0)), "body": wave(2, 0.5, (1, 0, -1.5), (-1, 0, 1.5))})
    f.clip("guarda", 3, {**spin(3, 0.25), "camera": wave(3, 1.5, (50, -34, 0), (50, 34, 0)), "body/position": wave(3, 1.5, (0, -0.5, 0), (0, 0.5, 0))})
    f.clip("segnala", 1, {**spin(1, 0.25), "body": wave(1, 0.25, (0, -14, 0), (0, 14, 0)), "camera": [(0, (60, 0, 0))]})
    f.clip("fermo", 1, {"camera": [(0, REST)]})
    f.clip("passi", 0.6, {"body": [(0, (-14, 0, 0))]}, adds=True)
    return f


def rocking(f, wide=3.0, high=0.6):
    """What floats: it rocks, a little or a lot; the same for all it may be told to do."""
    f.clip("riposo", 4, {"body": wave(4, 1, (wide * 0.5, 0, -wide), (-wide * 0.5, 0, wide)), "body/position": wave(4, 0.5, (0, -high, 0), (0, high, 0))})
    f.clip("agita", 1.6, {"body": wave(1.6, 0.4, (wide, 0, -wide * 2), (-wide, 0, wide * 2)), "body/position": wave(1.6, 0.4, (0, -high * 1.6, 0), (0, high * 1.6, 0))})
    f.clip("scia", 0.6, {"body": [(0, (-3, 0, 0))]}, adds=True)
    return f


def fenicottero_gonfiabile():
    """The pink flamingo one blows up at the beach and that the wind takes out to sea (phase 26 [VF-29])."""
    f = Figure(4560, 128, 128, 0.012)
    pink, pale, black = hexc("#F083A8"), hexc("#FBC3D3"), hexc("#26262A")

    def tube(side, i, j, w, h):
        c = shade(pink, {"up": 1.08, "down": 0.78}.get(side, 1.04 - 0.05 * j))
        return shade(pale, 1.0) if side == "up" and j == h // 2 and i % 5 != 0 else shade(c, 0.86) if i in (0, w - 1) and side != "down" else c
    f.bone("body", (0, 2, 0))
    for k in range(8):
        name = "ciambella_%d" % k
        f.bone(name, (0, 3, 0), "body", (0, 45 * k, 0))
        f.box(name, name, (-5, 0, 7), (10, 6, 6), tube, 0.05 if k % 2 else 0, like=None if k == 0 else "ciambella_0")
    f.box("body", "fondo", (-6, 0.6, -6), (12, 1, 12), lambda side, i, j, w, h: shade(pale, 0.9))
    f.bone("collo_0", (0, 5, -10), "body", (18, 0, 0))
    f.box("collo_0", "collo_0", (-2.5, 4, -12.5), (5, 9, 5), tube)
    f.bone("collo_1", (0, 12.4, -10), "collo_0", (-30, 0, 0))
    f.box("collo_1", "collo_1", (-2, 11.4, -12), (4, 8, 4), tube)
    f.bone("collo_2", (0, 19, -10), "collo_1", (-52, 0, 0))
    f.box("collo_2", "collo_2", (-2, 18, -11.6), (4, 6, 4), tube)
    f.bone("testa", (0, 23.6, -9.6), "collo_2", (66, 0, 0))
    f.box("testa", "testa", (-2.5, 21, -14), (5, 5, 6), lambda side, i, j, w, h: black if side in ("right", "left") and j == 1 and i == w - 3 else shade(pink, 1.04 if side == "up" else 0.98))
    f.box("testa", "becco", (-1.5, 21, -17), (3, 3, 3), lambda side, i, j, w, h: hexc("#F7E3C6"))
    f.box("testa", "punta", (-1.5, 18.6, -18.4), (3, 4, 2), lambda side, i, j, w, h: black)
    f.bone("coda", (0, 6, 12), "body", (-28, 0, 0))
    f.box("coda", "coda", (-3, 5, 11), (6, 6, 3), tube)
    for name, s in (("destra", 1), ("sinistra", -1)):
        f.bone("ala_" + name, (s * 10, 6, 2), "body", (0, 0, s * -14))
        f.box("ala_" + name, "ala_" + name, (8 if s > 0 else -12, 6, -3), (4, 2, 10), lambda side, i, j, w, h: shade(pale, 0.94 if (i + j) % 3 == 0 else 1.0), like=None if s > 0 else "ala_destra")
    return rocking(f)


def materassino(coat=0):
    """An air bed with its stripes and its pillow."""
    a, b = ((hexc("#2F7FC0"), hexc("#F2F2EC")), (hexc("#E8752A"), hexc("#F5CF4A")))[coat]
    f = Figure(4570 + coat, 128, 64, 0.012)
    f.bone("body", (0, 1.5, 0))
    for k in range(5):
        c = a if k % 2 == 0 else b
        f.box("body", "tubo_%d" % k, (-7.5 + 3 * k, 0.1 * (k % 2), -14), (3, 3, 28), lambda side, i, j, w, h, c=c: shade(c, {"up": 1.06 if i == 1 else 0.98, "down": 0.74}.get(side, 0.9)), like="tubo_%d" % (k % 2) if k > 1 else None)
    f.box("body", "cuscino", (-7.5, 1, 14), (15, 4, 5), lambda side, i, j, w, h: shade(a, 1.0 if i // 3 % 2 == 0 else 1.14))
    f.box("body", "valvola", (6, 3, 12), (1, 1, 1), lambda side, i, j, w, h: (240, 240, 236))
    return rocking(f, 4.0, 0.5)


def canoa(coat=0):
    """A canoe that has lost its paddle."""
    hull = (hexc("#E9B62E"), hexc("#D8432E"))[coat]
    f = Figure(4580 + coat, 128, 128, 0.012)

    def skin(side, i, j, w, h):
        return shade(hull, {"up": 1.1, "down": 0.7}.get(side, 1.02 - 0.04 * j)) if not (side in ("right", "left") and j == 1) else (244, 244, 240)
    f.bone("body", (0, 2, 0))
    for name, a, b in (("centro", (-5, 0, -10), (10, 6, 20)), ("prua_0", (-4, 0.6, -17), (8, 5, 7)), ("prua_1", (-3, 1.2, -23), (6, 4, 6)), ("prua_2", (-1.5, 2, -28), (3, 3, 5)),
                       ("poppa_0", (-4, 0.6, 10), (8, 5, 7)), ("poppa_1", (-3, 1.2, 17), (6, 4, 6)), ("poppa_2", (-1.5, 2, 23), (3, 3, 5))):
        f.box("body", name, a, b, skin)
    f.box("body", "pozzetto", (-3, 5.7, -5), (6, 1, 11), lambda side, i, j, w, h: (34, 34, 38) if side != "up" or 0 < i < w - 1 and 0 < j < h - 1 else (70, 72, 78))
    f.box("body", "schienale", (-2.5, 6, 4), (5, 4, 1), lambda side, i, j, w, h: (52, 54, 60))
    f.box("body", "maniglia_prua", (-1, 5.2, -25), (2, 1, 1), lambda side, i, j, w, h: (40, 42, 48))
    return rocking(f, 5.0, 0.5)


FIGURES = (("cavallo", cavallo, 2, "CavalloModel"), ("cane", cane, 3, "CaneSoccorsoModel"), ("riccio", riccio, 1, "RiccioModel"), ("biscia", biscia, 1, "BisciaModel"), ("gabbiano_ferito", gabbiano, 1, "GabbianoFeritoModel"), ("drone_vvf", drone, 1, "DroneModel"),
           ("fenicottero_gonfiabile", fenicottero_gonfiabile, 1, "FenicotteroGonfiabileModel"), ("materassino", materassino, 2, "MaterassinoModel"), ("canoa", canoa, 2, "CanoaModel"))

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    mcp = Mcp()
    try:
        shapes, moves = [], []
        for name, make, coats, model in FIGURES:
            made = [make(k) for k in range(coats)] if coats > 1 else [make()]
            files = ["%s_%d" % (name, k) for k in range(coats)] if coats > 1 else [name]
            for f, file in zip(made, files):
                f.skin.img.save(os.path.join(OUT, file + ".png"))
            whole = made[-1]  # the one with every box: the dog of the searches has its harness, the others have it drawn with nothing
            code = entita_bb.build(mcp, "fauna", name, whole.dictionary(), [(file, f.skin.img) for f, file in zip(made, files)], model)
            shapes.append(geometry(name.split("_")[0], code))
            moves.append(clips(name.split("_")[0].upper(), whole.dictionary()))
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.personaggi.client", "SoccorsiModels", DOC, "\n".join(shapes) + "\n" + "\n".join(moves)))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("fauna/cavallo", "riposo", 0, "three-quarter"), ("fauna/cavallo", "bruca", 0, "right"), ("fauna/cavallo", "paura", 0.4, "three-quarter"), ("fauna/cavallo", "sdraiato", 0, "three-quarter"),
                                               ("fauna/cane", "riposo", 0, "three-quarter"), ("fauna/cane", "annusa", 0.5, "right"), ("fauna/cane", "seduto", 0, "three-quarter"), ("fauna/riccio", "riposo", 0, "three-quarter"),
                                               ("fauna/riccio", "palla", 0, "three-quarter"), ("fauna/biscia", "riposo", 0, "three-quarter"), ("fauna/biscia", "arrotolata", 0, "top"), ("fauna/gabbiano_ferito", "riposo", 0, "three-quarter"), ("fauna/drone_vvf", "riposo", 0, "three-quarter"), ("fauna/fenicottero_gonfiabile", "riposo", 0, "three-quarter"), ("fauna/materassino", "riposo", 0, "three-quarter"), ("fauna/canoa", "riposo", 0, "three-quarter")], cols=4, size=420)
    finally:
        mcp.close()
