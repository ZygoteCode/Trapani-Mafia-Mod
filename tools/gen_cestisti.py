#!/usr/bin/env python3
"""
The basketball of the town (phase 16 [NC-93]): the players of the «Drepanum Basket», an invented team in garnet and gold, those of the visiting team in
white and blue, the two referees in grey, and the ball. Textures drawn here, pixel by pixel, with the numbers on the jerseys; bones, boxes and clips made
through the Blockbench MCP, and what it exports is written into the mod as it is (BasketModels.java), so the projects and the game never differ.

    python -P -E tools/gen_cestisti.py            textures, projects (art/blockbench/basket), export, BasketModels.java
    python -P -E tools/gen_cestisti.py out.png    and a sheet with the players in their clips

Sixteen pixels to the metre: a player is two metres tall. Facing north (-z), feet at 0, the right side at +x. The clips: «attesa», «corsa», «palleggio» (running
with the ball bouncing under the right hand), «tiro» (the jump shot: the ball leaves the hands at 0.55), «passaggio» (the ball leaves at 0.3), «difesa» (low,
arms wide), «festa» (arms up), «fischio» (for the referee: the arm up).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import Figure, clips, geometry, hexc, shade  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "events", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "basket")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "events", "client", "BasketModels.java")

# the teams: jersey, trim, shorts, socks; the numbers of the five on the court
HOME = ("#7B1E2E", "#D9B04B", "#7B1E2E", "#F1EEE6", [4, 7, 9, 11, 15])
AWAY = ("#F2F1EC", "#2B4E8C", "#F2F1EC", "#2B4E8C", [5, 6, 8, 10, 13])
REFEREE = ("#9AA0A6", "#1E2024", "#1E2024", "#1E2024")
SKINS = ["#C99A72", "#8C5A3C", "#D6A680", "#B5835C", "#E0B896", "#A87650", "#C4936B", "#6E4630", "#D2A27A", "#BC8A62", "#C89B74", "#B98B66"]
HAIR = ["#2A1E17", "#141210", "#3B2A1E", "#4A3424", "#1E1A18", "#2E2620", "#6B4A2E", "#141210", "#3A2A20", "#241C16", "#5A5A5A", "#2A2420"]
SHOE = "#2C2E33"
# the figures in a vanilla-like proportion, a little taller: legs 15, body 12, head 6
DIGITS = {"0": ["111", "101", "101", "101", "111"], "1": ["010", "110", "010", "010", "111"], "2": ["111", "001", "111", "100", "111"],
          "3": ["111", "001", "111", "001", "111"], "4": ["101", "101", "111", "001", "001"], "5": ["111", "100", "111", "001", "111"],
          "6": ["111", "100", "111", "101", "111"], "7": ["111", "001", "010", "010", "010"], "8": ["111", "101", "111", "101", "111"],
          "9": ["111", "101", "111", "001", "111"]}
FWD = 1  # the sign of a turn about x that brings a limb forward


def number_at(number, i, j, w, top):
    """Whether pixel i, j of a face of width w is ink of the number written centred, its top row at top."""
    text = str(number)
    width = 4 * len(text) - 1
    x0 = (w - width) // 2
    k, col = divmod(i - x0, 4)
    if i < x0 or k >= len(text) or col == 3 or not 0 <= j - top < 5:
        return False
    return DIGITS[text[k]][j - top][col] == "1"


def jersey(colour, trim, number, mirror=False):
    c, t = hexc(colour), hexc(trim)

    def paint(side, i, j, w, h):
        if side == "up":
            return t
        if side == "down":
            return shade(c, 0.8)
        if j == 0 or (side in ("right", "left") and j <= 1):
            return t  # the neckline and the shoulders
        if side == "back" and number is not None and number_at(number, i, j, w, 3):
            return t
        if side == "front" and number is not None and number_at(number, w - 1 - i if mirror else i, j, w, 4):
            return t
        return shade(c, 1.0 - 0.01 * j)
    return paint


def leg(shorts, socks, skin):
    s, k, sk, shoe = hexc(shorts), hexc(socks), hexc(skin), hexc(SHOE)

    def paint(side, i, j, w, h):
        if side == "up":
            return s
        if side == "down":
            return shoe
        if j < 6:
            return shade(s, 1.0 - 0.02 * j)  # the shorts, to the knee
        if j < 10:
            return sk
        if j < 13:
            return k
        return shoe
    return paint


def arm(colour, skin, sleeve=1):
    c, sk = hexc(colour), hexc(skin)

    def paint(side, i, j, w, h):
        if side == "up":
            return c
        if side == "down":
            return sk
        return c if j < sleeve else sk
    return paint


def head(skin, hair, bald=False):
    s, hr = hexc(skin), hexc(hair)

    def paint(side, i, j, w, h):
        if side == "up":
            return s if bald else hr
        if side == "down":
            return shade(s, 0.85)
        if not bald and j <= (1 if side == "front" else 2):
            return hr
        if side == "front":
            if j == 3 and i in (1, w - 2):
                return (28, 24, 22)
            if j == 5 and 2 <= i <= w - 3:
                return shade(s, 0.78)
        if side == "back" and not bald and j <= 3:
            return hr
        return s
    return paint


def player(k, team, number, referee=False):
    colour, trim, shorts, socks = team[:4]
    f = Figure(9300 + k, 128, 64, grain=0.02)
    f.bone("tutto", (0, 0, 0))
    f.bone("corpo", (0, 15, 0), "tutto")
    f.bone("testa", (0, 27, 0), "corpo")
    f.bone("right_arm", (5.5, 26, 0), "corpo")
    f.bone("left_arm", (-5.5, 26, 0), "corpo")
    f.bone("right_leg", (2, 15, 0), "tutto")
    f.bone("left_leg", (-2, 15, 0), "tutto")
    f.bone("palla", (0, 0, 0), "tutto")
    skin, hair = SKINS[k % len(SKINS)], HAIR[k % len(HAIR)]
    f.box("corpo", "busto", (-4, 15, -2), (8, 12, 4), jersey(colour, trim, None if referee else number))
    f.box("testa", "testa", (-3, 27, -3), (6, 6, 6), head(skin, hair, bald=k in (3, 9)))
    f.box("right_arm", "braccio_right", (4, 15, -1.5), (3, 11, 3), arm(colour if referee else skin, skin, 3 if referee else 0))
    f.box("left_arm", "braccio_left", (-7, 15, -1.5), (3, 11, 3), None, like="braccio_right")
    f.box("right_leg", "gamba_right", (0, 0, -2), (4, 15, 4), leg(shorts, socks, skin))
    f.box("left_leg", "gamba_left", (-4, 0, -2), (4, 15, 4), None, like="gamba_right")
    f.box("palla", "pallone", (4.5, 1, -7.5), (5, 5, 5), ball_paint())
    return f


def ball_paint():
    orange, seam = hexc("#D9752A"), hexc("#2A1C14")

    def paint(side, i, j, w, h):
        if i == w // 2 or j == h // 2:
            return seam
        return shade(orange, 1.06 if (i + j) % 3 == 0 else 1.0)
    return paint


def run_keys(length, swing=40, arms=34):
    half = length / 2
    return {"right_leg": [(0, (swing, 0, 0)), (half, (-swing, 0, 0)), (length, (swing, 0, 0))],
            "left_leg": [(0, (-swing, 0, 0)), (half, (swing, 0, 0)), (length, (-swing, 0, 0))],
            "right_arm": [(0, (-arms, 0, 0)), (half, (arms, 0, 0)), (length, (-arms, 0, 0))],
            "left_arm": [(0, (arms, 0, 0)), (half, (-arms, 0, 0)), (length, (arms, 0, 0))],
            "tutto/position": [(0, (0, 0, 0)), (half / 2, (0, 0.8, 0)), (half, (0, 0, 0)), (half * 1.5, (0, 0.8, 0)), (length, (0, 0, 0))]}


NO_BALL = {"palla/scale": [(0, (0.001, 0.001, 0.001))]}


def add_clips(f, referee=False):
    f.clip("attesa", 2, {"corpo": [(0, (0, 0, 0)), (1, (2, 0, 1.5)), (2, (0, 0, 0))], "right_arm": [(0, (0, 0, 8))], "left_arm": [(0, (0, 0, -8))], **NO_BALL})
    f.clip("corsa", 0.6, {**run_keys(0.6), **NO_BALL})
    if referee:
        f.clip("fischio", 1, {"right_arm": [(0, (FWD * 168, 0, -6))], "left_arm": [(0, (0, 0, -10))], "testa": [(0, (-8, 0, 0))], **NO_BALL})
        return
    run = run_keys(0.6, swing=34)
    run["right_arm"] = [(0, (FWD * 38, 0, 6)), (0.15, (FWD * 18, 0, 6)), (0.3, (FWD * 38, 0, 6)), (0.45, (FWD * 18, 0, 6)), (0.6, (FWD * 38, 0, 6))]
    run["palla/position"] = [(0, (1.5, 9, 0)), (0.15, (1.5, 0, 0)), (0.3, (1.5, 9, 0)), (0.45, (1.5, 0, 0)), (0.6, (1.5, 9, 0))]
    f.clip("palleggio", 0.6, run)
    f.clip("tiro", 1.2, {"tutto/position": [(0, (0, 0, 0)), (0.25, (0, -1.5, 0)), (0.5, (0, 6, 0)), (0.75, (0, 0.5, 0)), (1.2, (0, 0, 0))],
                         "right_leg": [(0, (0, 0, 0)), (0.25, (-22, 0, 0)), (0.5, (6, 0, 0)), (1.2, (0, 0, 0))],
                         "left_leg": [(0, (0, 0, 0)), (0.25, (-22, 0, 0)), (0.5, (6, 0, 0)), (1.2, (0, 0, 0))],
                         "right_arm": [(0, (FWD * 70, 0, 0)), (0.3, (FWD * 110, 0, 0)), (0.55, (FWD * 172, 0, 0)), (0.8, (FWD * 150, 0, 0)), (1.2, (FWD * 20, 0, 0))],
                         "left_arm": [(0, (FWD * 70, 0, 0)), (0.3, (FWD * 110, 0, 0)), (0.55, (FWD * 165, 0, 0)), (0.8, (FWD * 120, 0, 0)), (1.2, (FWD * 20, 0, 0))],
                         "palla/position": [(0, (-4.5, 13, 3)), (0.3, (-4.5, 17, 3.5)), (0.55, (-4.5, 26, 4.5)), (0.56, (-4.5, 26, 4.5))],
                         "palla/scale": [(0, (1, 1, 1)), (0.55, (1, 1, 1)), (0.56, (0.001, 0.001, 0.001)), (1.2, (0.001, 0.001, 0.001))]})
    f.clip("passaggio", 0.5, {"right_arm": [(0, (FWD * 60, 0, 10)), (0.3, (FWD * 92, 0, 4)), (0.5, (FWD * 70, 0, 8))],
                              "left_arm": [(0, (FWD * 60, 0, -10)), (0.3, (FWD * 92, 0, -4)), (0.5, (FWD * 70, 0, -8))],
                              "corpo": [(0, (0, 0, 0)), (0.3, (-8, 0, 0)), (0.5, (0, 0, 0))],
                              "palla/position": [(0, (-4.5, 12, 3)), (0.3, (-4.5, 13, -2)), (0.31, (-4.5, 13, -2))],
                              "palla/scale": [(0, (1, 1, 1)), (0.3, (1, 1, 1)), (0.31, (0.001, 0.001, 0.001)), (0.5, (0.001, 0.001, 0.001))]})
    f.clip("difesa", 0.8, {"tutto/position": [(0, (0, -1.5, 0)), (0.4, (1, -1.5, 0)), (0.8, (0, -1.5, 0))],
                           "right_leg": [(0, (-14, 0, 10))], "left_leg": [(0, (-14, 0, -10))], "corpo": [(0, (14, 0, 0))],
                           "right_arm": [(0, (FWD * 30, 0, 58)), (0.4, (FWD * 40, 0, 50)), (0.8, (FWD * 30, 0, 58))],
                           "left_arm": [(0, (FWD * 30, 0, -58)), (0.4, (FWD * 40, 0, -50)), (0.8, (FWD * 30, 0, -58))], **NO_BALL})
    f.clip("festa", 1, {"right_arm": [(0, (FWD * 170, 0, 12)), (0.5, (FWD * 160, 0, 22)), (1, (FWD * 170, 0, 12))],
                        "left_arm": [(0, (FWD * 170, 0, -12)), (0.5, (FWD * 160, 0, -22)), (1, (FWD * 170, 0, -12))],
                        "tutto/position": [(0, (0, 0, 0)), (0.25, (0, 2.5, 0)), (0.5, (0, 0, 0)), (0.75, (0, 2.5, 0)), (1, (0, 0, 0))], **NO_BALL})


def ball():
    f = Figure(9399, 32, 16, grain=0.02)
    f.bone("palla", (0, 2.5, 0))
    f.box("palla", "pallone", (-2.5, 0, -2.5), (5, 5, 5), ball_paint())
    f.clip("gira", 1, {"palla": [(0, (0, 0, 0)), (0.5, (180, 0, 0)), (1, (360, 0, 0))]})
    return f


DOC = """The players, the referees and the ball of the basketball, as the Blockbench MCP exports them from art/blockbench/basket, geometry and clips, sixteen pixels
to the metre. Written by tools/gen_cestisti.py: change them there."""


if __name__ == "__main__":
    figures = []
    for k, n in enumerate(HOME[4]):
        figures.append(("cestista_casa_%d" % n, player(k, HOME, n)))
    for k, n in enumerate(AWAY[4]):
        figures.append(("cestista_ospiti_%d" % n, player(5 + k, AWAY, n)))
    referee = player(10, REFEREE, None, referee=True)
    for name, f in figures:
        add_clips(f)
    add_clips(referee, referee=True)
    os.makedirs(OUT, exist_ok=True)
    for name, f in figures + [("arbitro", referee)]:
        f.skin.img.save(os.path.join(OUT, name + ".png"))
        f.skin.img.save(os.path.join(ART, "textures", name + ".png"))
    b = ball()
    b.skin.img.save(os.path.join(OUT, "pallone.png"))
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "basket", "cestista", figures[0][1].dictionary(), [(n, f.skin.img) for n, f in figures], "CestistaModel")
        ref = entita_bb.build(mcp, "basket", "arbitro", referee.dictionary(), [("arbitro", referee.skin.img)], "ArbitroModel")
        palla = entita_bb.build(mcp, "basket", "pallone", b.dictionary(), [("pallone", b.skin.img)], "PalloneModel")
        with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.java("it.trapanimafia.events.client", "BasketModels", DOC, geometry("cestista", code) + "\n" + geometry("arbitro", ref) + "\n"
                                     + geometry("pallone", palla) + "\n" + clips("CESTISTA", figures[0][1].dictionary()) + "\n" + clips("ARBITRO", referee.dictionary())))
        print(JAVA)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("basket/" + name, clip, t, view) for name, clip, t, view in (
                ("cestista", "palleggio", 0.1, "three-quarter"), ("cestista", "tiro", 0.5, "three-quarter"), ("cestista", "passaggio", 0.25, "right"),
                ("cestista", "difesa", 0, "front"), ("cestista", "festa", 0.25, "three-quarter"), ("cestista", "corsa", 0.15, "right"),
                ("arbitro", "fischio", 0, "three-quarter"), ("cestista", "attesa", 0, "back"))], cols=4)
    finally:
        mcp.close()
