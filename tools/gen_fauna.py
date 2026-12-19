#!/usr/bin/env python3
"""
The birds of Trapani (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 4.8, E-70): the flamingos of the salt pans and the yellow-legged
gulls of the port. Their textures are drawn here, pixel by pixel; their models are made through the Blockbench MCP, bones, boxes and
clips, and what the MCP exports is written into the mod as it is, geometry and clips, so the projects and the game never differ.

    python -P -E tools/gen_fauna.py            textures, projects (art/blockbench/fauna), export, FaunaModels.java
    python -P -E tools/gen_fauna.py out.png    and a sheet with the birds in their poses

Drawn at 32 pixels to the metre, twice the blocks: legs and necks are thin; the renderer halves them. Facing north, feet at 0; the right
side is at +x. The measures are those of the animals: a greater flamingo a metre and a half tall with a wingspan of a metre and sixty, a
yellow-legged gull sixty centimetres long with a metre and forty of wings.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import Skin, clips, geometry, hexc, mix, shade  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "personaggi", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "fauna")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "personaggi", "client", "FaunaModels.java")


# ---------------------------------------------------------------- the flamingo

def flamingo(name, plume, coral, dark, leg, bill, tip, eye="#E9CF45"):
    plume, coral, dark, leg, bill, tip, eye = (hexc(c) for c in (plume, coral, dark, leg, bill, tip, eye))
    pink, s = mix(plume, coral, 0.45), Skin(7100 + len(name), 128, 64)

    def down(side, i, j, w, h):  # the plumage of the body: rows of feathers, darker and rosier underneath
        c = shade(mix(plume, coral, 0.12 if side != "down" else 0.28), {"up": 1.02, "down": 0.9}.get(side, 1.01 - 0.014 * j))
        return shade(c, 0.955) if (i + 2 * (j // 2)) % 4 == 0 and j % 2 else c

    def folded(side, i, j, w, h):
        if side not in ("right", "left"):
            return coral if side in ("up", "front") else dark if side == "back" else pink
        if i < 4 and j >= h - 2 - (i == 0):
            return dark
        c = mix(coral, pink, min(1, j / 4)) if i > 6 else mix(pink, plume, 0.35 if j > 2 else 0.1)
        return shade(c, 0.93) if (i + j) % 3 == 0 and j % 2 else c

    def wing(outer):  # coverts of coral in front, the flight feathers black behind and all over the hand
        def paint(side, i, j, w, h):
            if side in ("up", "down"):
                front = j - (h - 1)  # 0 at the leading edge
                black = j < 4 if not outer else j < 4 or i < w - 3 - 2 * -front
                return dark if black else (coral if front > -3 else pink) if side == "up" else (pink if front > -3 else coral)
            return dark if side == "back" or outer and side != "front" else coral
        return paint

    def skin(side, i, j, w, h):
        return shade(mix(plume, coral, 0.08), 0.92 if side == "down" else 1.0)

    def head(side, i, j, w, h):
        return eye if side in ("right", "left") and j == 1 and i == w - 2 else skin(side, i, j, w, h)

    s.box((0, 0), (8, 8, 12), down)
    s.box((40, 0), (6, 6, 2), down)
    s.box((56, 0), (6, 5, 4), down)
    s.box((76, 0), (6, 1, 9), down)
    s.box((76, 10), (6, 1, 8), down)
    s.box((40, 9), (5, 2, 5), lambda side, i, j, w, h: mix(plume, coral, 0.2) if side != "down" else mix(plume, coral, 0.35))
    s.box((0, 20), (1, 7, 13), folded)
    s.box((28, 20), (1, 2, 5), lambda side, i, j, w, h: dark)
    s.box((40, 20), (10, 1, 10), wing(False))
    s.box((80, 20), (12, 1, 9), wing(True))
    s.box((0, 40), (3, 8, 3), skin)
    s.box((12, 40), (2, 8, 2), skin)
    s.box((20, 40), (3, 3, 4), head)
    s.box((34, 40), (2, 2, 3), lambda side, i, j, w, h: bill)
    s.box((44, 40), (2, 3, 2), lambda side, i, j, w, h: bill if side in ("up", "back") or j == 0 and side != "front" else tip)
    s.box((52, 40), (2, 4, 2), lambda side, i, j, w, h: mix(mix(plume, coral, 0.2), leg, j / 5))
    s.box((60, 40), (1, 9, 1), lambda side, i, j, w, h: leg)
    s.box((64, 40), (1, 11, 1), lambda side, i, j, w, h: leg if j % 4 else shade(leg, 0.93))
    s.box((68, 40), (2, 2, 2), lambda side, i, j, w, h: shade(leg, 0.82))
    s.box((76, 40), (3, 1, 4), lambda side, i, j, w, h: shade(leg, 0.9))
    return s


# ---------------------------------------------------------------- the yellow-legged gull

def gull(name, white, grey, black, bill, leg):
    white, grey, black, bill, leg = (hexc(c) for c in (white, grey, black, bill, leg))
    s = Skin(7300 + len(name), 64, 64)

    def body(side, i, j, w, h):
        return grey if side == "up" else shade(white, 0.9 if side == "down" else 0.99)

    def head(side, i, j, w, h):
        return hexc("#D8B83A") if side in ("right", "left") and j == 1 and i == w - 2 else shade(white, 0.92 if side == "down" else 1)

    def wing(outer):  # grey above with a white edge behind, the tips black with a white spot
        def paint(side, i, j, w, h):
            tip = outer and i < 4
            if side in ("up", "down"):
                return (white if i == 0 and j == 1 else black) if tip else shade(white, 0.94) if side == "down" or j == 0 else grey
            return black if outer and (side == "right" or side in ("front", "back") and tip) else white if side == "back" else grey
        return paint

    s.box((0, 0), (6, 5, 10), body)
    s.box((32, 0), (4, 4, 2), lambda side, i, j, w, h: white)
    s.box((44, 0), (4, 3, 3), body)
    s.box((0, 15), (3, 3, 4), head)
    s.box((14, 15), (3, 3, 3), lambda side, i, j, w, h: white)
    s.box((26, 15), (1, 2, 3), lambda side, i, j, w, h: hexc("#C8452E") if j == 1 and i == w - 1 and side in ("right", "left") else bill)
    s.box((34, 15), (4, 1, 5), lambda side, i, j, w, h: white)
    s.box((0, 24), (1, 4, 10), lambda side, i, j, w, h: grey if side not in ("right", "left") or j < h - 1 else white)
    s.box((22, 24), (1, 2, 5), lambda side, i, j, w, h: white if side in ("right", "left") and (i, j) in ((1, 0), (3, 1)) else black)
    s.box((0, 38), (10, 1, 6), wing(False))
    s.box((0, 45), (10, 1, 5), wing(True))
    s.box((34, 24), (1, 4, 1), lambda side, i, j, w, h: leg)
    s.box((38, 24), (3, 1, 3), lambda side, i, j, w, h: shade(leg, 0.92))
    return s


# ---------------------------------------------------------------- bones, boxes and clips

def chain(body, *lean):
    """The turns of a neck from how much each piece leans in the world: 0 upright, -90 stretched forward, 180 upside down."""
    out, before = [], body
    for a in lean:
        out.append(a - before)
        before = a
    return out


def neck(*leans, body=0, nod=0, look=0):
    """The keys of the five bones of a flamingo's neck and head in one pose; nod and look move the head about it, there and back."""
    turns = chain(body, *leans)
    return {"neck_%d" % (k + 1) if k < 4 else "head": [((0, (t, 0, 0)))] if k < 4 or not (nod or look) else [(0, (t, -look, 0)), (0.25, (t + nod, 0, 0)), (0.5, (t, look, 0)), (0.75, (t + nod, 0, 0)), (1, (t, -look, 0))]
            for k, t in enumerate(turns)}


def stretch(clip, length):
    return {bone: [(round(time * length, 3), turn) for time, turn in keys] for bone, keys in clip.items()}


def both(**keys):
    """The same keys for the right and the left bone of a name: the left ones with their z turned round."""
    return {side + "_" + bone: [(t, (x, y * k, z * k)) for t, (x, y, z) in turns] for bone, turns in keys.items() for side, k in (("right", 1), ("left", -1))}


def steps(swing, lift):
    """A step of the two legs, half a step apart: the foot back on the ground, then the heel bent and the leg carried forward."""
    leg = [(0, (-swing, 0, 0)), (0.5, (swing, 0, 0)), (1, (-swing, 0, 0))]
    shin = [(0, (0, 0, 0)), (0.5, (0, 0, 0)), (0.75, (lift, 0, 0)), (1, (0, 0, 0))]
    other = {"leg": [(0, (swing, 0, 0)), (0.5, (-swing, 0, 0)), (1, (swing, 0, 0))], "shin": [(0, (0, 0, 0)), (0.25, (lift, 0, 0)), (0.5, (0, 0, 0)), (1, (0, 0, 0))]}
    return {"right_leg": leg, "right_shin": shin, "left_leg": other["leg"], "left_shin": other["shin"]}


# one leg drawn up against the belly, the heel behind, the foot hanging
ONE_LEG = {"left_leg": [(0, (-58, 0, 0))], "left_shin": [(0, (158, 0, 0))], "left_foot": [(0, (96, 0, 0))]}
# length in seconds, the keys of each bone (in the signs of Blockbench), the parts that are not there
FLAMINGO = {
    "size": (128, 64),
    "bones": {"body": (None, (0, 27, 0)), "tail": ("body", (0, 28, 9), (14, 0, 0)), "neck_1": ("body", (0, 28, -6.5)), "neck_2": ("neck_1", (0, 35, -6.5)), "neck_3": ("neck_2", (0, 42, -6.5)),
              "neck_4": ("neck_3", (0, 49, -6.5)), "head": ("neck_4", (0, 56, -6.5)), "folded": ("body", (0, 27, 0)), "right_wing": ("body", (4, 29.5, -5)), "right_tip": ("right_wing", (14, 29.5, -5)),
              "left_wing": ("body", (-4, 29.5, -5)), "left_tip": ("left_wing", (-14, 29.5, -5)), "right_leg": (None, (2, 22, 1)), "right_shin": ("right_leg", (2, 11, 1)), "right_foot": ("right_shin", (2, 0.5, 1)),
              "left_leg": (None, (-2, 22, 1)), "left_shin": ("left_leg", (-2, 11, 1)), "left_foot": ("left_shin", (-2, 0.5, 1))},
    "boxes": [("body", "corpo", (-4, 22, -6), (8, 8, 12), (0, 0)), ("body", "petto", (-3, 23, -8), (6, 6, 2), (40, 0)), ("body", "groppa", (-3, 24, 6), (6, 5, 4), (56, 0)), ("body", "dorso", (-3, 30, -5), (6, 1, 9), (76, 0)),
              ("body", "ventre", (-3, 21, -4), (6, 1, 8), (76, 10)), ("tail", "coda", (-2.5, 27, 8.5), (5, 2, 5), (40, 9)), ("neck_1", "collo_1", (-1.5, 27.5, -8), (3, 8, 3), (0, 40)),
              ("neck_2", "collo_2", (-1, 34.5, -7.5), (2, 8, 2), (12, 40)), ("neck_3", "collo_3", (-1, 41.5, -7.5), (2, 8, 2), (12, 40)), ("neck_4", "collo_4", (-1, 48.5, -7.5), (2, 8, 2), (12, 40)),
              ("head", "testa", (-1.5, 55, -9), (3, 3, 4), (20, 40)), ("head", "becco", (-1, 55.2, -11.7), (2, 2, 3), (34, 40)), ("head", "punta_becco", (-1, 53.4, -12.9), (2, 3, 2), (44, 40))] + [
        box for side, k in (("right", 1), ("left", -1)) for box in (
            ("folded", "ala_chiusa_" + side, (3.6 if k > 0 else -4.6, 23, -5), (1, 7, 13), (0, 20)), ("folded", "remiganti_" + side, (2.6 if k > 0 else -3.6, 24, 7.5), (1, 2, 5), (28, 20)),
            (side + "_wing", "ala_" + side, (4 if k > 0 else -14, 29, -6), (10, 1, 10), (40, 20)), (side + "_tip", "punta_" + side, (14 if k > 0 else -26, 29, -6), (12, 1, 9), (80, 20)),
            (side + "_leg", "coscia_" + side, (2 * k - 1, 19, 0), (2, 4, 2), (52, 40)), (side + "_leg", "gamba_" + side, (2 * k - 0.5, 11, 0.5), (1, 9, 1), (60, 40)),
            (side + "_shin", "nodo_" + side, (2 * k - 1, 10, 0), (2, 2, 2), (68, 40), -0.3), (side + "_shin", "tarso_" + side, (2 * k - 0.5, 0, 0.5), (1, 11, 1), (64, 40)),
            (side + "_foot", "piede_" + side, (2 * k - 1.5, 0, -2.5), (3, 1, 4), (76, 40)))],
    "clips": {
        "riposo": (6, {**stretch(neck(-78, 28, 22, -48, 0, nod=-4, look=14), 6), **ONE_LEG}, "ali"),
        "dorme": (6, {**neck(-66, 24, 98, 126, 192), **ONE_LEG}, "ali"),
        "pascolo": (3, {"body": [(0, (-10, 0, 0))], **stretch(neck(-104, -146, -176, -200, -172, body=-10, nod=7, look=9), 3)}, "ali"),
        "allerta": (4, stretch(neck(-22, 2, 4, -4, 0, nod=-3, look=26), 4), "ali"),
        "passi": (1.4, stretch(steps(20, 44), 1.4), "ali"),
        "volo": (0.6, {**neck(-82, -88, -90, -86, -8), **both(wing=[(0, (0, 0, 46)), (0.3, (0, 0, -30)), (0.6, (0, 0, 46))], tip=[(0, (0, 0, -20)), (0.15, (0, 0, 16)), (0.3, (0, 0, 10)), (0.45, (0, 0, -34)), (0.6, (0, 0, -20))]),
                       **both(leg=[(0, (-90, 0, 0))], foot=[(0, (-84, 0, 0))])}, "chiuse"),
        "plana": (2, {**neck(-74, -84, -88, -82, -6), **both(wing=[(0, (0, 0, 9)), (1, (0, 0, 13)), (2, (0, 0, 9))], tip=[(0, (0, 0, -12)), (1, (0, 0, -8)), (2, (0, 0, -12))]), **both(leg=[(0, (-78, 0, 0))], foot=[(0, (-70, 0, 0))])}, "chiuse"),
    },
}
GULL = {
    "size": (64, 64),
    "bones": {"body": (None, (0, 6.5, 0)), "neck": ("body", (0, 8, -5)), "head": ("neck", (0, 11, -6)), "tail": ("body", (0, 7.5, 7)), "folded": ("body", (0, 7, 0)), "right_wing": ("body", (3, 8.5, -3)), "right_tip": ("right_wing", (13, 8.5, -3)),
              "left_wing": ("body", (-3, 8.5, -3)), "left_tip": ("left_wing", (-13, 8.5, -3)), "right_leg": (None, (1.5, 4.5, 0.5)), "left_leg": (None, (-1.5, 4.5, 0.5))},
    "boxes": [("body", "corpo", (-3, 4, -5), (6, 5, 10), (0, 0)), ("body", "petto", (-2, 4.5, -7), (4, 4, 2), (32, 0)), ("body", "groppa", (-2, 5.5, 5), (4, 3, 3), (44, 0)), ("neck", "collo", (-1.5, 8, -7.5), (3, 3, 3), (14, 15)),
              ("head", "testa", (-1.5, 10.5, -9), (3, 3, 4), (0, 15)), ("head", "becco", (-0.5, 10.8, -12), (1, 2, 3), (26, 15)), ("tail", "coda", (-2, 7, 7), (4, 1, 5), (34, 15))] + [
        box for side, k in (("right", 1), ("left", -1)) for box in (
            ("folded", "ala_chiusa_" + side, (2.6 if k > 0 else -3.6, 5, -5), (1, 4, 10), (0, 24)), ("folded", "punta_chiusa_" + side, (1.6 if k > 0 else -2.6, 6.6, 5), (1, 2, 5), (22, 24)),
            (side + "_wing", "ala_" + side, (3 if k > 0 else -13, 8, -4), (10, 1, 6), (0, 38)), (side + "_tip", "punta_" + side, (13 if k > 0 else -23, 8, -4), (10, 1, 5), (0, 45)),
            (side + "_leg", "zampa_" + side, (1.5 * k - 0.5, 0.5, 0), (1, 4, 1), (34, 24)), (side + "_leg", "piede_" + side, (1.5 * k - 1.5, 0, -2), (3, 1, 3), (38, 24)))],
    "clips": {
        "posato": (5, {"head": [(0, (0, -24, 0)), (1.6, (0, -24, 0)), (2, (0, 18, 0)), (3.6, (4, 22, 0)), (4.2, (0, -24, 0)), (5, (0, -24, 0))]}, "ali"),
        "grido": (1.6, {"neck": [(0, (-20, 0, 0)), (0.4, (14, 0, 0)), (1.2, (14, 0, 0)), (1.6, (-20, 0, 0))], "head": [(0, (-10, 0, 0)), (0.4, (46, 0, 0)), (0.7, (38, 0, 0)), (1, (48, 0, 0)), (1.2, (40, 0, 0)), (1.6, (-10, 0, 0))]}, "ali"),
        "passi": (0.5, {"right_leg": [(0, (-26, 0, 0)), (0.25, (26, 0, 0)), (0.5, (-26, 0, 0))], "left_leg": [(0, (26, 0, 0)), (0.25, (-26, 0, 0)), (0.5, (26, 0, 0))]}, "ali"),
        "volo": (0.5, {"neck": [(0, (-34, 0, 0))], "head": [(0, (26, 0, 0))], **both(wing=[(0, (0, 0, 38)), (0.25, (0, 0, -24)), (0.5, (0, 0, 38))], tip=[(0, (0, 0, -16)), (0.125, (0, 0, 14)), (0.25, (0, 0, 8)), (0.375, (0, 0, -32)), (0.5, (0, 0, -16))]),
                       **both(leg=[(0, (-84, 0, 0))])}, "chiuse"),
        "plana": (3, {"neck": [(0, (-34, 0, 0))], "head": [(0, (22, -10, 0)), (1.5, (30, 10, 0)), (3, (22, -10, 0))], **both(wing=[(0, (0, 0, 13)), (1.5, (0, 0, 17)), (3, (0, 0, 13))], tip=[(0, (0, 0, -20)), (1.5, (0, 0, -15)), (3, (0, 0, -20))]),
                      **both(leg=[(0, (-84, 0, 0))])}, "chiuse"),
    },
}
OPEN, SHUT = ("right_wing", "left_wing"), ("folded",)


def build(mcp, name, bird, skins):
    """The project of a bird; in Blockbench the wings it does not have in a clip are made next to nothing, in the game they are hidden."""
    def wings(clip):
        return [{"op": "set_keyframe", "animation": clip, "bone": bone, "channel": "scale", "time": 0, "value": [0.001, 0.001, 0.001], "interpolation": "linear"}
                for bone in (OPEN if bird["clips"][clip][2] == "ali" else SHUT)]
    return entita_bb.build(mcp, "fauna", name, bird, [(n, s.img) for n, s in skins], name.capitalize() + "Model", wings)


DOC = """The flamingo and the gull as the Blockbench MCP exports them from art/blockbench/fauna, geometry and clips, at 32 pixels to the metre.
Written by tools/gen_fauna.py: change them there."""


if __name__ == "__main__":
    adult = flamingo("fenicottero", "#F7E3DE", "#E3666F", "#26211F", "#E58796", "#F0A7AC", "#2A2422")
    young = flamingo("fenicottero_giovane", "#D9D0C6", "#A08C7C", "#3B332E", "#857A72", "#A89C92", "#332C29", eye="#B9A884")
    yellow = gull("gabbiano", "#F4F4F0", "#A6AEB5", "#22262B", "#E8BC38", "#DDBB48")
    os.makedirs(OUT, exist_ok=True)
    for n, s in (("fenicottero", adult), ("fenicottero_giovane", young), ("gabbiano", yellow)):
        s.img.save(os.path.join(OUT, n + ".png"))
        s.img.save(os.path.join(ART, "textures", n + ".png"))
    os.makedirs(os.path.join(ART, "fauna"), exist_ok=True)
    mcp = Mcp()
    try:
        pink = build(mcp, "fenicottero", FLAMINGO, [("fenicottero", adult), ("fenicottero_giovane", young)])
        grey = build(mcp, "gabbiano", GULL, [("gabbiano", yellow)])
        with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
            f.write(entita_bb.java("it.trapanimafia.personaggi.client", "FaunaModels", DOC, geometry("fenicottero", pink) + "\n" + geometry("gabbiano", grey) + "\n" + clips("FENICOTTERO", FLAMINGO) + "\n" + clips("GABBIANO", GULL)))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("fauna/" + name, *shot) for name, *shot in (
                ("fenicottero", "riposo", 0, "three-quarter"), ("fenicottero", "dorme", 0, "right"), ("fenicottero", "pascolo", 0, "right"), ("fenicottero", "allerta", 0, "three-quarter"),
                ("fenicottero", "volo", 0, "three-quarter"), ("fenicottero", "volo", 0.3, "right"), ("gabbiano", "posato", 0, "three-quarter"), ("gabbiano", "grido", 0.5, "right"),
                ("gabbiano", "plana", 0, "three-quarter"), ("gabbiano", "volo", 0, "front"))])
    finally:
        mcp.close()
