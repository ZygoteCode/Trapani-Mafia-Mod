#!/usr/bin/env python3
"""
The invented bosses of the satirical organisations (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 5.1): Compare Saro Ventilatore (P-02),
Don Ninni' Bustarella (P-03) and Donna Concetta Cannolo (P-04), with a model of their own each, made through the Blockbench MCP as
tools/entita_bb.py says. Zu Gerlando Coppolone (P-01), the first one, has his own project and his own class.

    python -P -E tools/gen_capi.py                    textures, projects (art/blockbench/personaggi), export, CapiModels.java
    python -P -E tools/gen_capi.py out.png [name...]  and a sheet with them in their poses (only those named, and then no Java)

Caricatures of a character, never of a person: the satire is on the self-importance, on the tender that nobody has read, on the envelope
that vanishes, on the pastry nobody dares refuse. No weapon, no blood, no holy image, nothing that belonged to somebody who existed.
Sixteen pixels to the block like the citizens; the renderer gives each one their height.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import NOTHING, WHOLE, Figure, clips, drawn, geometry, hexc, mix, plain, pose, shade, tones, walk, wave  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "personaggi")
OUT = os.path.join(FEATURE, "main", "resources", "assets", "trapani_mafia", "textures", "entity", "personaggi")
JAVA = os.path.join(FEATURE, "client", "java", "it", "trapanimafia", "personaggi", "client", "CapiModels.java")


# ---------------------------------------------------------------- Compare Saro Ventilatore

def saro():
    """
    Tall, thin and always in a sweat: a crumpled linen suit too short at the ankles, the tie pulled loose, his reading glasses up on his
    forehead, a tender folded into a fan, a little battery fan round his neck and the folder of the final project, with nothing in it.
    """
    f = Figure(1992, 128, 128)
    linen, crease, seam = hexc("#D9C9A3"), hexc("#BBA87E"), hexc("#A8946A")
    skin, dark, flush = hexc("#D3A07C"), hexc("#AE7A58"), hexc("#D58B74")
    hair, shirt, tie, light = hexc("#4A3B30"), hexc("#E7EEF2"), hexc("#2E86C1"), hexc("#6DB3E0")
    paper, ink, stamp, red = hexc("#F3EFE2"), hexc("#8D8F96"), hexc("#3A63B0"), hexc("#B8443A")
    drop = hexc("#A9D8EE")

    def crumpled(side, i, j, w, h):  # linen creases wherever he sits down, that is everywhere
        c = shade(linen, {"up": 1.05, "down": 0.82, "back": 0.96}.get(side, 1.0))
        k = (3 * i + 5 * j + {"right": 2, "left": 4, "back": 1}.get(side, 0)) % 11
        return mix(c, crease, 0.75) if k == 0 else mix(c, crease, 0.35) if k in (1, 7) else shade(c, 1.05) if k == 10 else c

    f.bone("body", (0, 13, 0))
    f.bone("cravatta", (0.3, 24, -2.2), "body", (0, 0, -11))
    f.bone("ventola", (0, 24, -2.6), "body")
    f.bone("elica", (0, 16.5, -4), "ventola")
    f.bone("head", (0, 26, 0), "body")
    f.bone("occhiali", (0, 32, -3.6), "head", (24, 0, 0))
    f.bone("goccia", (3.4, 33, -3.4), "head")
    f.bone("right_arm", (5.4, 24, 0), "body")
    f.bone("left_arm", (-5.4, 24, 0), "body")
    f.bone("ventaglio", (5.5, 12, -0.6), "right_arm")
    f.bone("cartellina", (-5.5, 12, 0), "left_arm")
    f.bone("right_leg", (1.9, 13, 0))
    f.bone("left_leg", (-1.9, 13, 0))

    def trousers(side, i, j, w, h):
        if side == "front" and i == 1 and j < h - 1:
            return shade(linen, 1.07)  # what is left of the crease ironed in June
        return shade(crumpled(side, i, j, w, h), 0.97)

    def loafer(side, i, j, w, h):
        if side == "down" or j == h - 1 and side != "up":
            return hexc("#3B2417")
        return hexc("#C9A15A") if side == "up" and (i, j) == (1, 2) else hexc("#7A4A2B")
    f.pair("leg", "gamba", (0.4, 2, -1.5), (3, 11, 3), trousers, 0.12)
    f.pair("leg", "caviglia", (0.9, 1, -1), (2, 1, 2), plain(dark))
    f.pair("leg", "mocassino", (0.4, 0, -3.2), (3, 2, 5), loafer)

    def jacket(side, i, j, w, h):
        if side == "front":
            if i in (3, 4) or i in (2, 5) and j < 5:
                if j < 3 and i in (3, 4):
                    return skin if j == 0 else shade(skin, 0.95)  # the collar undone
                if i == 3 and j % 3 == 1:
                    return hexc("#B9C4CC")
                return mix(shirt, drop, 0.55) if j > 8 or (i, j) in ((2, 4), (5, 3)) else shirt  # the sweat coming through
            if i in (1, 6) and j < 6 or (i, j) in ((2, 5), (5, 5), (2, 6), (5, 6)):
                return seam if j % 2 == 0 else crease  # the lapels
            if i in (6, 7) and j == 4:
                return (hexc("#2C5FA8"), hexc("#A8322A"))[i - 6]  # two biros in the pocket
        return crumpled(side, i, j, w, h)
    f.box("body", "torso", (-4, 13, -2), (8, 12, 4), jacket)

    def tails(side, i, j, w, h):
        if side == "front" and i in (3, 4) or side == "down":
            return None
        if j == h - 1 and side != "up":
            return seam
        if j == 0 and side in ("right", "left", "front") and i in (1, 2, 5, 6):
            return crease  # the flaps of the pockets
        return crumpled(side, i, j, w, h)
    f.box("body", "falde", (-4, 10, -2), (8, 4, 4), tails, 0.4)
    f.box("body", "cintura", (-4, 12.4, -2), (8, 1, 4), lambda side, i, j, w, h: hexc("#C9A33A") if side == "front" and i in (3, 4) else hexc("#4A2E1C"), 0.15)
    f.box("body", "collo", (-1.5, 24.5, -1.5), (3, 2, 3), plain(shade(skin, 0.94)))
    f.box("body", "pomo", (-0.5, 25.1, -2.2), (1, 1, 1), plain(skin), -0.12)
    f.box("body", "colletto", (-2.5, 24, -2), (5, 1, 4), lambda side, i, j, w, h: None if side == "front" and i == 2 else shirt, 0.15)
    f.box("cravatta", "nodo", (-0.7, 21.4, -2.9), (2, 1, 1), plain(shade(tie, 0.85)), 0.05)
    f.box("cravatta", "telo", (-0.7, 13.6, -2.8), (2, 8, 1), lambda side, i, j, w, h: None if j == h - 1 and i == 1 and side in ("front", "back") else light if (i + j) % 4 == 0 else tie, -0.15)

    # the battery fan on its cord
    cord = ["n...n", "n...n", ".n.n.", ".n.n.", ".n.n.", "..n.."]
    f.box("ventola", "cordino", (-2.5, 18, -2.75), (5, 6, 0), drawn({"n": "#6E7C86"}, front=cord, back=cord))
    f.box("ventola", "gabbia", (-2.5, 14, -3.8), (5, 5, 1), drawn({"b": "#DDE6EA", "B": "#AFC0C9", "g": "#4E6674"}, front=["bBBBb", "B.b.B", "BbgbB", "B.b.B", "bBBBb"],
                                                                  back=["bBBBb", "BbbbB", "BbbbB", "BbbbB", "bBBBb"], every="#AFC0C9"), -0.25)
    blades = ["a..a", ".ca.", ".ac.", "a..a"]
    f.box("elica", "pale", (-2, 14.5, -3.6), (4, 4, 0), drawn({"a": "#2E86C1", "c": "#1B5A86"}, front=blades, back=blades))
    f.box("ventola", "manico", (-0.5, 11.9, -3.8), (1, 3, 1), lambda side, i, j, w, h: red if side == "front" and j == 0 else hexc("#AFC0C9"), -0.1)

    # a long face, a longer nose, eyebrows that hope for the best
    face = ["sshshss", "sssssss", "sdsssds", "bbssbbs", "swkskws", "sddsdds", "cssssWc", "srtttrs", "xsxxxsx"]
    look = tones(s=skin, h=hair, d=shade(skin, 0.86), b=hair, w="#F4F1EA", k="#3A2A1E", c=flush, r="#8E4438", t="#F0EAD8", x=shade(skin, 0.83), W=drop)

    def head(side, i, j, w, h):
        if side == "front":
            return look[face[j][i]]
        if side == "up":
            return skin if (i + j) % 3 else mix(skin, hair, 0.5)
        if side == "down":
            return shade(skin, 0.8)
        if side == "back":
            return hair if j < 6 and (i + j) % 5 else mix(hair, skin, 0.4) if j < 6 else shade(skin, 0.93)
        if j < 4 and i < 5 - j // 2 or j < 6 and i < 2:
            return hair if (i + j) % 4 else mix(hair, skin, 0.3)  # thin over the temples
        return drop if (i, j) in ((6, 3), (5, 6)) else shade(skin, 0.97)
    f.box("head", "testa", (-3.5, 26, -3.5), (7, 9, 7), head)
    f.box("head", "naso", (-0.5, 28.6, -6), (1, 3, 3), lambda side, i, j, w, h: flush if side == "front" and j == h - 1 or side == "down" else skin)
    f.box("head", "narici", (-1, 28.4, -4.6), (2, 1, 2), plain(shade(skin, 0.93)), -0.1)
    f.pair("head", "orecchio", (3.3, 29, -0.8), (1, 3, 2), lambda side, i, j, w, h: flush if j == h - 1 else dark if side in ("right", "left") and (i, j) == (0, 1) else skin)
    f.box("head", "ciocche", (-3.5, 34.3, -3), (7, 1, 6), lambda side, i, j, w, h: hair if side in ("up", "front", "back") and i % 3 != 1 else hair if side in ("right", "left") and i != 3 else None, 0.2)
    f.box("head", "ciuffo", (-2.6, 33.5, -4), (3, 2, 1), drawn({"h": hair}, front=["hh.", ".h."], every=hair), -0.2)
    frame = hexc("#5B3A22")
    lenses = ["fffffff", "fllfllf", ".ff.ff."]
    f.box("occhiali", "lenti", (-3.5, 31.8, -4.5), (7, 3, 1), drawn({"f": frame, "l": "#D9EEF4"}, front=lenses, back=lenses), -0.1)
    f.pair("occhiali", "stanghetta", (3, 33.6, -4.2), (1, 1, 5), plain(frame), -0.3)
    f.box("goccia", "sudore", (2.7, 32.4, -4), (1, 1, 1), plain(drop), -0.2)

    f.pair("arm", "manica", (4, 14, -1.5), (3, 11, 3), lambda side, i, j, w, h: seam if j == h - 1 and side not in ("up", "down") else crumpled(side, i, j + 3, w, h), 0.12)
    f.pair("arm", "polsino", (4, 13.1, -1.5), (3, 1, 3), plain(shirt), -0.05)
    f.pair("arm", "mano", (4, 10.6, -1.5), (3, 3, 3), lambda side, i, j, w, h: dark if side == "front" and j == h - 1 and i != 1 else skin, -0.35)
    f.box("left_arm", "orologio", (-7, 12.6, -1.5), (3, 1, 3), lambda side, i, j, w, h: hexc("#EDE7D2") if side == "left" and i == 1 else hexc("#C9A33A"), -0.15)

    def fan(side, i, j, w, h):  # forty pages of tender specifications, folded like an accordion
        x, y = i + 0.5 - w / 2, j + 0.5
        r, a = math.hypot(x, y), math.atan2(y, x)
        if side not in ("up", "down") or r > 6.6 or r < 1 or y < 0.4:
            return None
        fold = int(a / math.pi * 9) % 2
        c = shade(paper, 1.0 if fold else 0.86)
        if r > 5.7:
            return shade(c, 0.92)
        if (i, j) in ((8, 3), (9, 3), (8, 4)):
            return stamp
        if (i, j) in ((3, 4), (3, 5)):
            return red
        return ink if 2.6 < r < 5.2 and int(r * 1.4) % 2 and fold else c  # the articles nobody has read
    f.box("ventaglio", "capitolato", (-0.5, 12, -7.6), (12, 0, 7), fan)
    f.box("ventaglio", "spillo", (5, 11.5, -1.6), (1, 1, 1), plain("#8C8F94"), -0.1)

    def folder(side, i, j, w, h):
        card = hexc("#D98B3A")
        if side not in ("right", "left"):
            return shade(card, 0.8) if side != "front" else paper
        if 0 < j < 4 and 0 < i < 6:
            return ink if j == 2 and i in (2, 3, 5) else paper  # PROGETTO ESECUTIVO, and nothing inside
        return hexc("#7E2E26") if i == 7 else shade(card, 0.9) if j == h - 1 else card
    f.box("cartellina", "progetto", (-6, 6.4, -4.4), (1, 6, 8), folder)

    rest = {"right_arm": (114, -13, 0), "ventaglio": (4, 0, 58), "left_arm": (6, 0, -4), "head": (0, 0, 0)}

    def blowing(length):  # the little fan never stops
        return {"elica": [(round(k * 0.1, 2), (0, 0, 90.0 * k)) for k in range(round(length * 10) + 1)]}
    sweat = {"goccia/position": [(0, (0, 0, 0)), (2.6, (0, -5.5, 0)), (2.7, (0, -5.5, 0)), (4, (0, 0, 0))], "goccia/scale": [(0, NOTHING), (0.5, WHOLE), (2.5, WHOLE), (2.7, NOTHING), (4, NOTHING)]}
    f.clip("riposo", 4, {**pose(rest, ventaglio=wave(4, 0.2, (-14, 0, 58), (30, 0, 58)), right_arm=wave(4, 0.2, (112, -13, 0), (117, -11, 0)),
                                head=[(0, (2, 8, 0)), (1.2, (4, 14, 3)), (2.4, (0, -6, 0)), (3.2, (2, -10, -2)), (4, (2, 8, 0))], body=[(0, (0, 0, 0)), (2, (-1.5, 0, 0)), (4, (0, 0, 0))]), **sweat, **blowing(4)})

    def shaking(inward, high, low):
        return [(0, (20, 0, 0)), (0.4, (76, inward, 0))] + [(round(0.6 + 0.2 * k, 2), (high if k % 2 == 0 else low, inward, 0)) for k in range(10)] + [(2.6, (74, inward, 0)), (3, (20, 0, 0))]
    f.clip("stretta", 3, {**pose(rest, ventaglio__scale=NOTHING, cartellina__scale=NOTHING, body=[(0, (0, 0, 0)), (0.4, (-9, 0, 0)), (2.5, (-9, 0, 0)), (3, (0, 0, 0))],
                                 head=[(0, (0, 0, 0)), (0.4, (4, 0, 6)), (1.4, (6, 0, -6)), (2.5, (4, 0, 6)), (3, (0, 0, 0))], right_arm=shaking(22, 90, 68), left_arm=shaking(-26, 86, 64)), **blowing(3)})
    f.clip("cantiere", 4.5, {**pose(rest, left_arm=[(0, (6, 0, -4)), (0.5, (92, 34, 0)), (1.3, (96, 40, 0)), (2.4, (94, -12, 0)), (3, (94, -12, 0)), (3.5, (146, 4, 0)), (4, (146, 4, 0)), (4.5, (6, 0, -4))],
                                    head=[(0, (0, 0, 0)), (0.5, (3, 34, 0)), (1.3, (4, 38, 0)), (2.4, (3, -10, 0)), (3, (3, -10, 0)), (3.5, (20, 4, 0)), (4, (20, 4, 0)), (4.5, (0, 0, 0))],
                                    body=[(0, (0, 0, 0)), (0.5, (0, 14, 0)), (1.3, (0, 16, 0)), (2.4, (0, -8, 0)), (3.5, (3, 0, 0)), (4.5, (0, 0, 0))], cartellina=(62, 0, 0)), **blowing(4.5)})
    f.clip("passi", 1, walk(1, 27, roll=2.5, bob=0.5, twist=4, arm=20, arms=("left_arm",)), adds=True)
    return f


# ---------------------------------------------------------------- Don Ninni' Bustarella

def ninni():
    """
    Small, round and smiling: a camel coat also in August, with twelve pockets and an envelope in each, a violet scarf, the rubber stamp
    that says RECEIVED at his belt.
    """
    f = Figure(1955, 128, 128)
    camel, fold, velvet = hexc("#B08A5A"), hexc("#957244"), hexc("#6F4F2E")
    violet, pale = hexc("#7D3C98"), hexc("#A569BD")
    skin, dark, flush = hexc("#E0AC86"), hexc("#BD8460"), hexc("#E08A78")
    hair, gold, yellow, red = hexc("#2B2320"), hexc("#D9B23C"), hexc("#E9D27A"), hexc("#B8443A")

    def wool(side, i, j, w, h):
        c = shade(camel, {"up": 1.06, "down": 0.78, "back": 0.96}.get(side, 1.0))
        return shade(c, 0.95) if (i + j) % 2 else c

    f.bone("body", (0, 6, 0))
    f.bone("sciarpa", (0, 17, -4.6), "body")
    f.bone("timbro", (-6.8, 9, -3), "body")
    f.bone("head", (0, 18, 0), "body")
    f.bone("right_arm", (6.4, 16.4, 0), "body")
    f.bone("left_arm", (-6.4, 16.4, 0), "body")
    f.bone("busta", (6.8, 6.6, -1), "right_arm")
    f.bone("right_leg", (2.6, 6, 0))
    f.bone("left_leg", (-2.6, 6, 0))

    def pointed(side, i, j, w, h):  # two-coloured shoes, with a point
        black = side in ("front", "down") or side in ("right", "left") and (i > 3 or j == 1) or side == "up" and j > 3
        return hexc("#1D1A1A") if black else hexc("#F2EEE2")
    f.pair("leg", "gamba", (0.9, 1.5, -1.6), (4, 5, 4), lambda side, i, j, w, h: shade(hexc("#4B3557"), 1.25 if i % 2 == 0 and side not in ("up", "down") else 1.0))
    f.pair("leg", "scarpa", (0.9, 0, -3.8), (4, 2, 6), pointed)

    def pocketed(places, i, j):  # the dark mouth of a pocket, its stitches, its bottom
        for x, y in places:
            if x <= i < x + 3 and y <= j < y + 3:
                return velvet if j == y else fold if j == y + 2 or i in (x, x + 2) else shade(camel, 1.1)
        return None

    def coat(side, i, j, w, h):
        found = pocketed({"front": ((1, 1), (8, 1)), "back": ((2, 4), (7, 4))}.get(side, ()), i, j)
        if side == "front" and not found and i in (5, 6):
            return shade(camel, 0.86) if i == 6 else camel
        return found or wool(side, i, j, w, h)
    f.box("body", "cappotto", (-6, 7, -4), (12, 11, 8), coat)

    def belly(side, i, j, w, h):
        if side == "front":
            found = pocketed(((0, 0), (7, 0), (0, 4), (7, 4)), i, j)
            if found:
                return found
            if i in (4, 5):
                return gold if i == 4 and j in (1, 4) else shade(camel, 0.88) if i == 5 else camel
        return wool(side, i, j, w, h)

    def sides(side, i, j, w, h):
        return side in ("right", "left") and pocketed(((1, 0), (2, 4)), i, j) or wool(side, i, j, w, h)

    def hem(side, i, j, w, h):
        if side in ("up", "down"):
            return None
        return fold if j == h - 1 or side == "front" and i in (5, 6) and j > 0 else wool(side, i, j, w, h)
    f.box("body", "pancia", (-5, 8, -6), (10, 7, 2), belly)
    f.box("body", "fianchi", (-7, 8, -3), (14, 7, 6), sides)
    f.box("body", "falda", (-6, 3.6, -4), (12, 4, 8), hem, 0.55)
    f.box("body", "bavero", (-5, 16.4, -4.2), (10, 2, 8), lambda side, i, j, w, h: None if side == "front" and i in (4, 5) else velvet if (i + j) % 3 else shade(velvet, 1.12), 0.35)

    def scarf(side, i, j, w, h):
        return pale if (j + i // 2) % 3 == 0 else violet

    def fringed(odd):
        def paint(side, i, j, w, h):
            if j == h - 1 and side not in ("up", "down"):
                return None if i % 2 == odd and side in ("front", "back") else pale
            return scarf(side, i, j, w, h)
        return paint
    f.box("sciarpa", "giro", (-3.5, 17.4, -4.4), (7, 2, 8), scarf, 0.45)
    f.box("sciarpa", "capo_lungo", (0.4, 9.6, -6.9), (3, 8, 1), fringed(1), 0.05)
    f.box("sciarpa", "capo_corto", (-3.2, 11.6, -6.8), (3, 6, 1), fringed(0), 0.05)

    # an envelope in every pocket: white ones for the papers, yellow ones for the rest
    def envelope(colour):
        c = hexc(colour)

        def paint(side, i, j, w, h):
            if side in ("front", "back", "right", "left") and w > 1:
                return shade(c, 0.78) if (i, j) in ((0, 0), (1, 1), (2, 0)) else c  # the flap
            return shade(c, 0.9)
        return paint
    flat, edge = (3, 2, 1), (1, 2, 3)
    for k, (x, y, z, size, turn, colour) in enumerate((  # the middle of each pocket's mouth
            (3.5, 15, -5.9, flat, (0, 0, 8), "#E9D27A"), (-3.5, 15, -5.9, flat, (0, 0, -6), "#F3F0E6"), (3.5, 11, -6.1, flat, (0, 0, -9), "#F3F0E6"), (-3.5, 11, -6.1, flat, (0, 0, 10), "#E9D27A"),
            (7.1, 15, -0.5, edge, (8, 0, 0), "#E9D27A"), (-7.1, 15, -0.5, edge, (-7, 0, 0), "#F3F0E6"), (7.2, 11, 0.5, edge, (-9, 0, 0), "#F3F0E6"), (-7.2, 11, 0.5, edge, (6, 0, 0), "#E9D27A"),
            (2.5, 14, 4.1, flat, (0, 0, 7), "#F3F0E6"), (-2.5, 14, 4.1, flat, (0, 0, -9), "#E9D27A"))):
        bone = f.bone("tasca_%d" % (k + 1), (x, y, z), "body", turn)
        f.box(bone, "busta_%d" % (k + 1), (x - size[0] / 2, y - 0.1, z - size[2] / 2), size, envelope(colour), -0.15)

    # the stamp at his belt
    wood = hexc("#8A5A34")
    f.box("timbro", "cordone", (-7.3, 7, -3.5), (1, 2, 1), plain(violet), -0.3)
    f.box("timbro", "impugnatura", (-7.3, 4.6, -3.5), (1, 3, 1), plain(wood), 0.15)
    f.box("timbro", "base", (-8.3, 3.6, -4), (3, 1, 2), lambda side, i, j, w, h: red if side == "down" else shade(wood, 0.8), 0.1)

    eyes = ["ssssssss", "sBBssBBs", "BssssssB", "swkssksw", "sdsssdss", "ssssssss", "ssssssss", "ssssssss"]
    look = tones(s=skin, B=hair, w="#F6F2EA", k="#3B2A1C", d=shade(skin, 0.9))

    def head(side, i, j, w, h):
        if side == "front":
            return look[eyes[j][i]]
        return hexc("#F7DCC6") if (side, i, j) == ("up", 2, 5) else shade(skin, {"up": 1.08, "down": 0.8, "back": 0.95}.get(side, 0.98))  # the light on the bald head
    f.box("head", "testa", (-4, 18, -4), (8, 8, 8), head)
    grin = ["cskkskksc", "srtttttrs", "csrtgtrsc", "sssrrrsss"]
    jaw = tones(s=skin, c=flush, k=hair, r="#8E3E34", t="#FAF6EA", g=gold)

    def cheeks(side, i, j, w, h):
        if side == "front":
            return jaw[grin[j][i]]
        return flush if side in ("right", "left") and i > w - 3 and j < 2 else shade(skin, 0.84 if side == "down" else 0.97)
    f.box("head", "mascella", (-4.5, 18, -4.4), (9, 4, 8), cheeks, 0.05)

    def nose(side, i, j, w, h):
        if side == "down" or side == "front" and j == 1:
            return flush
        return hexc("#F0C0A0") if side == "front" and i == 1 else skin
    f.box("head", "naso", (-1.5, 21.2, -6.1), (3, 2, 2), nose, -0.2)
    f.pair("head", "orecchio", (3.9, 21, -0.9), (1, 3, 2), lambda side, i, j, w, h: dark if side in ("right", "left") and (i, j) == (0, 1) else skin)
    f.pair("head", "tempia", (3.4, 21.6, 0.2), (1, 4, 4), lambda side, i, j, w, h: shade(hair, 1.2) if (i + j) % 3 == 0 else hair, 0.12)
    f.box("head", "nuca", (-4, 20.6, 3.3), (8, 5, 1), lambda side, i, j, w, h: shade(hair, 1.2) if (i + 2 * j) % 5 == 0 else hair, 0.15)
    f.box("head", "riporto", (-4, 25.6, -3), (8, 1, 6), lambda side, i, j, w, h: None if side == "up" and j % 2 and 0 < i < 7 or side == "down" else hair, 0.12)

    f.pair("arm", "manica", (5, 8.2, -2), (4, 9, 4), lambda side, i, j, w, h: velvet if j > h - 3 and side not in ("up", "down") else wool(side, i, j, w, h), 0.1)
    f.pair("arm", "mano", (5.4, 5.6, -1.5), (3, 3, 3), lambda side, i, j, w, h: gold if side == "front" and (i, j) == (1, 1) else dark if side == "front" and j == 2 and i != 1 else skin, -0.15)

    def letter(side, i, j, w, h):  # the flap of the envelope, and the stamp of something received
        if side == "up" or side == "down":
            edge = abs(i - 2) + (3 - j if side == "up" else j)
            return shade(yellow, 0.78) if edge == 3 else red if side == "down" and (i, j) in ((3, 2), (4, 2)) else yellow
        return shade(yellow, 0.88)
    f.box("busta", "busta", (4.3, 6, -5.6), (5, 1, 4), letter, -0.3)

    f.hidden = ["busta"]
    rest = {"right_arm": (44, 34, 0), "left_arm": (44, -34, 0), "head": (0, 0, 0)}
    f.clip("riposo", 3, pose(rest, right_arm=wave(3, 0.25, (40, 34, 0), (50, 36, 0)), left_arm=wave(3, 0.25, (50, -36, 0), (40, -34, 0)), head=[(0, (2, -8, 2)), (1, (5, -12, 4)), (2, (2, 10, -3)), (3, (2, -8, 2))],
                             timbro=[(0, (0, 0, 2)), (1.5, (0, 0, -2)), (3, (0, 0, 2))], body=[(0, (0, 0, 0)), (1.5, (1.5, 0, 0)), (3, (0, 0, 0))]))
    f.clip("busta", 3.4, pose(rest, busta__scale=[(0, NOTHING), (0.5, NOTHING), (0.6, WHOLE), (2.2, WHOLE), (2.3, NOTHING), (3.4, NOTHING)],
                              busta=[(0, (0, 0, 0)), (1, (0, 0, 0)), (1.3, (0, 180, 0)), (1.6, (0, 360, 0)), (1.9, (0, 540, 0)), (2.2, (0, 720, 0)), (3.4, (0, 720, 0))],
                              right_arm=[(0, (44, 34, 0)), (0.3, (46, 52, 0)), (0.6, (60, 46, 0)), (1, (98, 4, 0)), (2.2, (98, 4, 0)), (2.6, (74, -24, 0)), (3.1, (74, -24, 0)), (3.4, (44, 34, 0))],
                              left_arm=[(0, (44, -34, 0)), (1, (36, -16, 0)), (1.8, (70, -14, 0)), (2.2, (94, -40, 0)), (2.6, (74, 24, 0)), (3.1, (74, 24, 0)), (3.4, (44, -34, 0))],
                              head=[(0, (0, 0, 0)), (1, (4, -10, 0)), (2.2, (4, -6, 0)), (2.7, (8, 0, 12)), (3.1, (8, 0, 12)), (3.4, (0, 0, 0))], body__position=[(0, (0, 0, 0)), (2.5, (0, 0, 0)), (2.7, (0, 0.7, 0)), (3.1, (0, 0.7, 0)), (3.4, (0, 0, 0))]))
    f.clip("saluto", 1.8, pose(rest, right_arm=[(0, (44, 34, 0)), (0.4, (152, 26, 0)), (0.8, (152, 26, 0)), (1.1, (128, -14, 0)), (1.4, (128, -14, 0)), (1.8, (44, 34, 0))], left_arm=(6, 0, -6), head=[(0, (0, 0, 0)), (0.4, (-4, 6, 8)), (1.2, (6, 0, -4)), (1.8, (0, 0, 0))]))
    f.clip("pacca", 2.2, pose(rest, right_arm=[(0, (44, 34, 0)), (0.4, (104, 6, 0)), (0.6, (82, 6, 0)), (0.8, (102, 6, 0)), (1, (82, 6, 0)), (1.2, (102, 6, 0)), (1.4, (82, 6, 0)), (1.7, (84, 6, 0)), (2.2, (44, 34, 0))], left_arm=(10, 0, -8),
                              body=[(0, (0, 0, 0)), (0.5, (-7, 0, 0)), (1.7, (-7, 0, 0)), (2.2, (0, 0, 0))], head=[(0, (0, 0, 0)), (0.5, (10, 0, 5)), (1.7, (10, 0, -5)), (2.2, (0, 0, 0))]))
    f.clip("passi", 0.7, walk(0.7, 30, roll=6, bob=0.6, twist=5, arm=8, more={"sciarpa": [(0, (0, 0, 4)), (0.35, (0, 0, -4)), (0.7, (0, 0, 4))], "timbro": [(0, (12, 0, 0)), (0.35, (-12, 0, 0)), (0.7, (12, 0, 0))]}), adds=True)
    return f


# ---------------------------------------------------------------- Donna Concetta Cannolo

def concetta():
    """
    A matron of the seafront: a pistachio suit with candied trimmings, butterfly glasses, hair put up into a cannolo a quarter of a metre
    high, a handbag that is a cannolo too and a tray of the real ones, which nobody has ever dared refuse.
    """
    f = Figure(1965, 128, 128)
    green, dim = hexc("#93B05A"), hexc("#7A9645")
    shell, burnt, golden = hexc("#C46A2B"), hexc("#8F4418"), hexc("#E39A4C")
    ricotta, cream, gold = hexc("#F3EEDC"), hexc("#E2DABF"), hexc("#D4AC0D")
    skin, rouge, lips = hexc("#E5B594"), hexc("#DE8876"), hexc("#B3202E")
    candied, pistachio = (hexc("#C9283A"), hexc("#E8862A"), hexc("#4F9A3C")), hexc("#6FA03C")
    stocking, shoe, pearl, frame = hexc("#C99A78"), hexc("#B9501F"), hexc("#F6F1EA"), hexc("#1F6F5C")

    def cloth(side, i, j, w, h):
        c = shade(green, {"up": 1.06, "down": 0.8, "back": 0.96}.get(side, 1.0))
        return shade(c, 0.95) if (i + 2 * j) % 4 == 0 else c

    def trim(k):  # candied cherry, orange, citron
        return candied[k % 3]

    def fried(side, i, j, w, h):  # the bubbles of the shell
        k = (5 * i + 3 * j + (7 if side in ("up", "back") else 0)) % 13
        return burnt if k == 0 else golden if k in (4, 9) else shade(shell, 0.9) if k == 6 else shell

    def filling(side, i, j, w, h):
        return candied[0] if (i, j) == (w // 2, h // 2) else pistachio if (2 * i + 3 * j) % 7 == 1 else ricotta if (i + j) % 3 else cream

    def cannolo(side, i, j, w, h):
        return (filling if side in ("front", "back") else fried)(side, i, j, w, h)

    def cherry(side, i, j, w, h):
        return hexc("#F0808A") if side not in ("down", "back") and (i, j) == (0, 0) else candied[0]

    f.bone("body", (0, 13, 0))
    f.bone("head", (0, 24, 0), "body")
    f.bone("cotonatura", (0, 32, 0), "head")
    f.bone("occhiali", (0, 28.4, -4.4), "head")
    f.bone("right_orecchino", (4.5, 26, 0), "head")
    f.bone("left_orecchino", (-4.5, 26, 0), "head")
    f.bone("right_arm", (5.2, 22.4, 0), "body")
    f.bone("left_arm", (-5.2, 22.4, 0), "body")
    f.bone("cannolo", (5.5, 10.4, 0), "right_arm")
    f.bone("guantiera", (-5.5, 10.4, 0), "left_arm")
    f.bone("borsetta", (-5.5, 15, 0), "left_arm")
    f.bone("gonna", (0, 13, 0))
    f.bone("right_leg", (1.9, 12, 0))
    f.bone("left_leg", (-1.9, 12, 0))

    def pump(side, i, j, w, h):
        if side == "up" and j == 0:
            return None
        return gold if side == "up" and (i, j) == (1, 2) else shade(shoe, 0.7) if side == "down" else shoe
    f.pair("leg", "calza", (0.4, 2, -1.4), (3, 10, 3), lambda side, i, j, w, h: shade(stocking, 0.84) if side == "back" and i == 1 else stocking, -0.2)
    f.pair("leg", "scarpa", (0.4, 0, -3.6), (3, 2, 4), pump, -0.05)
    f.pair("leg", "tacco", (1.4, 0, 0.7), (1, 3, 1), plain(shade(shoe, 0.85)), -0.1)

    def skirt(side, i, j, w, h):
        if side == "down":
            return hexc("#4C5E2C")
        if side != "up" and j == h - 1:
            return trim(i)
        return dim if side in ("front", "back") and i in (2, 5) and j > 3 else cloth(side, i, j, w, h)
    f.box("gonna", "gonna", (-4, 5, -2.5), (8, 8, 5), skirt, 0.2)

    def bodice(side, i, j, w, h):
        if side == "front":
            if i in (3, 4) and j < 2:
                return skin
            if i in (3, 4) and j < 5:
                return ricotta
            if i in (2, 5) and j < 4:
                return trim(j)
        return cloth(side, i, j, w, h)
    f.box("body", "busto", (-4, 13, -2.5), (8, 11, 5), bodice)

    def front(side, i, j, w, h):
        if side == "front":
            if i in (3, 4):
                return gold if i == 3 and j in (1, 3) else ricotta if j == 0 else dim
            if i in (2, 5):
                return trim(j + i)
        return cloth(side, i, j, w, h)
    f.box("body", "davanti", (-4, 16.4, -3.7), (8, 5, 2), front, -0.05)

    def peplum(side, i, j, w, h):
        if side in ("up", "down"):
            return None
        if j == h - 1:
            return trim(i)
        return gold if side == "front" and i == 4 and j == 0 else dim if i % 3 == 0 else cloth(side, i, j, w, h)
    f.box("body", "baschina", (-4.5, 11, -3), (9, 3, 6), peplum, 0.25)
    f.box("body", "cinta", (-4, 13.4, -2.5), (8, 1, 5), lambda side, i, j, w, h: gold if side == "front" and i in (3, 4) else burnt, 0.2)
    f.box("body", "collo", (-1.5, 23, -1.5), (3, 2, 3), plain(shade(skin, 0.94)))
    f.box("body", "perle", (-2.5, 22.7, -2.6), (5, 1, 5), lambda side, i, j, w, h: None if side in ("up", "down") else pearl if i % 2 == 0 else shade(pearl, 0.82), 0.1)

    face = ["hhhhhhhh", "hssssssh", "sBBssBBs", "vvvssvvv", "swkssksw", "rssssssr", "ssLLLLms", "sssLLsss"]
    look = tones(s=skin, h=burnt, B="#5A2E16", v="#5AA7A0", w="#F8F5EE", k="#2E5A36", r=rouge, L=lips, m="#5A3A28")

    def head(side, i, j, w, h):
        if side == "front":
            return look[face[j][i]]
        return shade(skin, 0.82) if side == "down" else shade(skin, 0.97) if side in ("right", "left") and i > 4 else burnt
    f.box("head", "testa", (-4, 24, -4), (8, 8, 8), head)
    f.box("head", "naso", (-0.5, 26.8, -5), (1, 2, 1), lambda side, i, j, w, h: shade(skin, 0.86) if side == "down" else skin, 0.1)

    def strands(side, i, j, w, h):
        k = (i + (j // 2) * 2) % 4
        return burnt if k == 0 else golden if k == 2 and (i + j) % 3 == 0 else shade(shell, 0.92)
    f.box("head", "chioma", (-4.5, 28.6, -3.4), (9, 4, 8), strands, 0.05)
    f.box("head", "frangia", (-4.5, 30.4, -4.6), (9, 2, 2), strands, 0.05)
    f.box("head", "nuca", (-4.5, 24.6, 0.6), (9, 5, 4), strands, 0.1)

    # the hair, rolled like the shell round its filling
    def rolled(side, i, j, w, h):
        return None if side in ("right", "left") else fried(side, i, j, w, h)
    f.box("cotonatura", "cialda", (-5, 32, -3), (10, 5, 6), rolled)
    f.box("cotonatura", "giro", (-5, 33, -4), (10, 3, 8), lambda side, i, j, w, h: burnt if side == "front" and j == h - 1 else rolled(side, i + 2, j, w, h))
    f.pair("cotonatura", "ricotta", (4.6, 32.7, -2.4), (1, 4, 5), filling)
    f.pair("cotonatura", "orlo", (4.7, 33.5, -3.4), (1, 2, 7), lambda side, i, j, w, h: ricotta if (i + j) % 4 else pistachio, -0.1)
    f.pair("cotonatura", "scorzetta", (5.2, 34.2, -1.4), (1, 1, 3), plain(candied[1]), 0.05)
    f.box("cotonatura", "ciliegia", (-1, 36.4, -2.4), (2, 2, 2), cherry, -0.15)

    rims = ["GG......GG", ".GGG..GGG.", ".G..GG..G.", ".........."]
    f.box("occhiali", "farfalla", (-5, 26.1, -5.2), (10, 4, 1), drawn({"G": frame}, front=rims, back=rims), -0.1)
    f.box("occhiali", "strass", (-5, 29.1, -5.35), (10, 1, 0), drawn({"o": gold}, front=["o........o"], back=["o........o"]))
    f.pair("occhiali", "stanghetta", (4, 28, -4.5), (1, 1, 5), plain(frame), -0.3)
    beads = ["o....", ".....", "o...o", ".....", ".o.o."]
    f.pair("occhiali", "catenella", (4.75, 23.6, -3.6), (0, 5, 5), drawn({"o": gold}, right=beads, left=beads))
    f.pair("orecchino", "anello", (4, 25.2, -0.5), (1, 1, 1), plain(gold), -0.05)
    f.pair("orecchino", "ciliegia_candita", (3.6, 23.2, -1), (2, 2, 2), cherry, -0.15)

    f.pair("arm", "spalla", (3.7, 20, -2), (4, 3, 4), cloth, 0.1)
    f.pair("arm", "manica", (4, 15, -1.5), (3, 6, 3), cloth, 0.12)
    f.pair("arm", "bordo", (4, 14.2, -1.5), (3, 1, 3), lambda side, i, j, w, h: trim(i + (1 if side in ("right", "left") else 0)), 0.22)
    f.pair("arm", "avambraccio", (4, 11.4, -1.5), (3, 3, 3), plain(skin), -0.3)
    f.pair("arm", "bracciale", (4, 12.6, -1.5), (3, 1, 3), lambda side, i, j, w, h: shade(gold, 1.2) if i == 1 else gold, -0.1)
    f.pair("arm", "mano", (4, 9.3, -1.5), (3, 3, 3), lambda side, i, j, w, h: lips if j == h - 1 and side != "up" and i % 2 == 0 else skin, -0.35)

    def lace(side, i, j, w, h):  # the golden cardboard and its paper doily
        if side not in ("up", "down") or i in (0, w - 1) or j in (0, h - 1):
            return gold
        return ricotta if (i + j) % 2 else shade(ricotta, 0.9)
    f.box("cannolo", "cannolo_offerto", (4.5, 8.6, -4.6), (2, 2, 6), cannolo, 0.05)
    f.box("guantiera", "vassoio", (-11, 9, -7.2), (11, 1, 8), lace, -0.15)
    f.box("guantiera", "cannolo_1", (-10.4, 9.8, -6.4), (2, 2, 6), cannolo)
    for k in (2, 3, 4):
        f.box("guantiera", "cannolo_%d" % k, (-12.9 + 2.55 * k, 9.8, -6.4), (2, 2, 6), like="cannolo_1")
    f.box("guantiera", "cannolo_5", (-8, 11.7, -5.8), (2, 2, 6), like="cannolo_1", swell=-0.05)
    f.box("guantiera", "cannolo_6", (-5.2, 11.7, -5.8), (2, 2, 6), like="cannolo_1", swell=-0.05)
    links = [".oxo.", "x...x", "o...o", "x...x", "o...o"]
    f.box("borsetta", "catena", (-5.5, 10.4, -2.5), (0, 5, 5), drawn({"o": gold, "x": shade(gold, 0.75)}, right=links, left=links))
    f.box("borsetta", "borsa", (-7, 7.2, -3.5), (3, 4, 7), cannolo)
    f.box("borsetta", "fermaglio", (-7.3, 9.4, -0.5), (1, 1, 1), plain(gold), 0.05)

    f.hidden = ["cannolo"]
    rest = {"left_arm": (58, 10, 0), "guantiera": (-58, 0, 0), "borsetta": (-58, 0, 0), "right_arm": (4, 0, 7), "head": (3, 0, 0)}
    sway = [(0, (0, 0, 1.6)), (1, (1, 0, -1.6)), (2, (0, 0, 1.6)), (3, (1, 0, -1.6)), (4, (0, 0, 1.6))]
    swing = [(0, (0, 0, 4)), (2, (0, 0, -4)), (4, (0, 0, 4))]
    f.clip("riposo", 4, pose(rest, cotonatura=sway, head=[(0, (3, -10, 0)), (1.4, (5, -16, 3)), (2.6, (3, 12, 0)), (3.2, (4, 15, -3)), (4, (3, -10, 0))], body=[(0, (0, 0, 0)), (2, (1.5, 0, 0)), (4, (0, 0, 0))],
                             right_orecchino=swing, left_orecchino=swing))
    f.clip("offre", 3.4, pose(rest, right_arm=[(0, (4, 0, 7)), (0.5, (84, 8, 0)), (1.2, (84, 8, 0)), (1.4, (92, 8, 0)), (1.6, (82, 8, 0)), (1.8, (92, 8, 0)), (2, (84, 8, 0)), (2.9, (84, 8, 0)), (3.4, (4, 0, 7))],
                              cannolo=[(0, (-4, 0, 0)), (0.5, (-84, 0, 0)), (2.9, (-84, 0, 0)), (3.4, (-4, 0, 0))], cannolo__scale=[(0, NOTHING), (0.2, NOTHING), (0.35, WHOLE), (3, WHOLE), (3.2, NOTHING), (3.4, NOTHING)],
                              body=[(0, (0, 0, 0)), (0.5, (-5, 6, 0)), (2.9, (-5, 6, 0)), (3.4, (0, 0, 0))], head=[(0, (3, 0, 0)), (0.5, (6, -6, 0)), (1.4, (10, -6, 4)), (2, (6, -6, -4)), (2.9, (6, -6, 0)), (3.4, (3, 0, 0))]))
    f.clip("occhiali", 2.8, pose(rest, head=[(0, (3, 0, 0)), (0.5, (-16, 0, 0)), (2.3, (-16, 0, 0)), (2.8, (3, 0, 0))], occhiali__position=[(0, (0, 0, 0)), (0.5, (0, -1.3, -0.5)), (2.3, (0, -1.3, -0.5)), (2.8, (0, 0, 0))],
                                 right_arm=[(0, (4, 0, 7)), (0.4, (132, 30, 0)), (0.8, (128, 30, 0)), (2, (128, 30, 0)), (2.3, (134, 30, 0)), (2.8, (4, 0, 7))]))
    f.clip("cotonatura", 3, pose(rest, right_arm=[(0, (4, 0, 7)), (0.6, (158, 14, 0)), (1.2, (182, 10, 0)), (1.8, (158, 14, 0)), (2.4, (182, 10, 0)), (3, (4, 0, 7))], head=[(0, (3, 0, 0)), (0.6, (6, 14, -6)), (2.4, (6, 14, -6)), (3, (3, 0, 0))],
                                 cotonatura=[(0, (0, 0, 0)), (0.9, (5, 0, 0)), (1.2, (-4, 0, 0)), (1.5, (0, 0, 0)), (2.1, (5, 0, 0)), (2.4, (-4, 0, 0)), (3, (0, 0, 0))]))
    f.clip("passi", 1, walk(1, 22, roll=3, bob=0.35, twist=5, arm=16, arms=("right_arm",), more={"gonna": [(0, (0, 6, 0)), (0.25, (0, 0, 3)), (0.5, (0, -6, 0)), (0.75, (0, 0, -3)), (1, (0, 6, 0))],
                                                                                                "borsetta": [(0, (9, 0, 0)), (0.5, (-9, 0, 0)), (1, (9, 0, 0))]}), adds=True)
    return f


CAPI = {"compare_saro_ventilatore": saro, "don_ninni_bustarella": ninni, "donna_concetta_cannolo": concetta}
# the moment of each gesture that tells it best, for the sheet
MOMENTS = {"stretta": 1.0, "cantiere": 1.2, "busta": 1.05, "saluto": 0.6, "pacca": 0.8, "offre": 1.2, "occhiali": 1.2, "cotonatura": 1.2}
DOC = """Compare Saro Ventilatore, Don Ninnì Bustarella and Donna Concetta Cannolo as the Blockbench MCP exports them from
art/blockbench/personaggi, geometry and clips. Written by tools/gen_capi.py: change them there."""

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    only = [a for a in sys.argv[2:] if a in CAPI]
    mcp = Mcp()
    try:
        shapes, moves, shots = [], [], []
        for name, make in CAPI.items():
            if only and name not in only:
                continue
            f = make()
            f.skin.img.save(os.path.join(OUT, name + ".png"))
            f.skin.img.save(os.path.join(ART, "textures", name + ".png"))
            figure, short, file = f.dictionary(), name.split("_")[1], "personaggi/" + name
            code = entita_bb.build(mcp, "personaggi", name, figure, [(name, f.skin.img)], "".join(p.capitalize() for p in name.split("_")) + "Model")
            shapes.append(geometry(short, code))
            moves.append(clips(short.upper(), figure))
            shots += [(file, "riposo", 0.2, view) for view in ("front", "three-quarter", "left", "back")]
            gestures = [(file, clip, time, "three-quarter") for clip, time in MOMENTS.items() if clip in f.clips]
            shots += gestures + [(file, "riposo", 1.5, "right")] * (-len(gestures) % 4)
        if not only:
            with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
                out.write(entita_bb.java("it.trapanimafia.personaggi.client", "CapiModels", DOC, "\n".join(shapes) + "\n" + "\n".join(moves)))
            print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], shots, size=480, cols=4)
    finally:
        mcp.close()
