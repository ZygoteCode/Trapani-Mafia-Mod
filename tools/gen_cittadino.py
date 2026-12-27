#!/usr/bin/env python3
"""
The body of the citizens and their gestures (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, sections 5.2 and 5.3, "animazioni utili"): everybody
in Trapani talks with their hands. The body is the player's shape, with noses, hair, bellies, skirts and bags of which each one has their own;
its project is made through the Blockbench MCP (art/blockbench/personaggi/cittadino.bbmodel) with a clip for each gesture, and both are
written for the game as they are, so what one sees in Blockbench is what the citizens do. Who wears what: tools/gen_aspetti.py, to be run
first, for it dresses the figure of the project.

    python -P -E tools/gen_cittadino.py                      the project, CittadinoMesh.java, Gesto.java and GestiClips.java
    python -P -E tools/gen_cittadino.py out.png [clip...]    and a sheet with the gestures, two moments each

A gesture is either done once (a wave, a bang of the coffee filter) or kept up as long as the server wants (fanning oneself, reading). The
values are in the signs of Blockbench: an arm goes forward and up with x > 0; the right one inwards with y > 0, the left one with y < 0;
the head looks up with x > 0, to its left with y > 0.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import wave  # noqa: E402
from PIL import Image  # noqa: E402
from sarto import PARTS, H, W  # noqa: E402

RESIDENTS = os.path.join(ROOT, "src", "features", "residents")
JAVA = os.path.join(RESIDENTS, "client", "java", "it", "trapanimafia", "residents", "client", "GestiClips.java")
ENUM = os.path.join(RESIDENTS, "main", "java", "it", "trapanimafia", "residents", "model", "Gesto.java")
MESH = os.path.join(RESIDENTS, "client", "java", "it", "trapanimafia", "residents", "client", "CittadinoMesh.java")
SKIN = os.path.join(ART, "textures", "cittadino.png")

# the player's shape, its outer layer too: sixteen pixels to the block, feet at 0, the right side at +x; then what makes one different from
# another: noses, ears, hair, a belly, a skirt, what one carries. The game shows of these only what each one has
NECK, WAIST = (0, 24, 0), (0, 12, 0)
BONES = {"head": (None, NECK), "hat": ("head", NECK), "body": (None, NECK), "jacket": ("body", NECK), "right_arm": (None, (5, 22, 0)), "right_sleeve": ("right_arm", (5, 22, 0)), "left_arm": (None, (-5, 22, 0)),
         "left_sleeve": ("left_arm", (-5, 22, 0)), "right_leg": (None, (1.9, 12, 0)), "right_pants": ("right_leg", (1.9, 12, 0)), "left_leg": (None, (-1.9, 12, 0)), "left_pants": ("left_leg", (-1.9, 12, 0)),
         "orecchie": ("head", NECK), "naso": ("head", NECK), "naso_grande": ("head", NECK), "naso_lungo": ("head", NECK), "chioma": ("head", NECK), "cotonatura": ("head", NECK), "crocchia": ("head", NECK),
         "coda": ("head", (0, 30.5, 4.5), (-12, 0, 0)), "trecce": ("head", NECK), "pancia": ("body", NECK), "pancia_giacca": ("body", NECK), "sciarpa": ("body", NECK), "cappuccio": ("body", NECK), "zaino": ("body", NECK),
         "borsa": ("body", NECK), "fondina": ("body", NECK), "gonna_davanti": (None, WAIST), "gonna_dietro": (None, WAIST)}


def part(name):
    """Where a part is painted on the sheet, and how large it is."""
    uv, size = PARTS[name]
    return size, uv


BOXES = [("head", "testa", (-4, 24, -4), *part("head")), ("hat", "capelli", (-4, 24, -4), *part("hat"), 0.5), ("body", "corpo", (-4, 12, -2), *part("body")), ("jacket", "giacca", (-4, 12, -2), *part("jacket"), 0.25),
         ("right_arm", "braccio_destro", (4, 12, -2), *part("right_arm")), ("right_sleeve", "manica_destra", (4, 12, -2), *part("right_sleeve"), 0.25),
         ("left_arm", "braccio_sinistro", (-8, 12, -2), *part("left_arm")), ("left_sleeve", "manica_sinistra", (-8, 12, -2), *part("left_sleeve"), 0.25),
         ("right_leg", "gamba_destra", (-0.1, 0, -2), *part("right_leg")), ("right_pants", "calzone_destro", (-0.1, 0, -2), *part("right_pants"), 0.25),
         ("left_leg", "gamba_sinistra", (-3.9, 0, -2), *part("left_leg")), ("left_pants", "calzone_sinistro", (-3.9, 0, -2), *part("left_pants"), 0.25),
         ("orecchie", "orecchio_right", (3.9, 27, -0.6), *part("orecchio"), -0.2), ("orecchie", "orecchio_left", (-4.9, 27, -0.6), *part("orecchio"), -0.2),
         ("naso", "naso", (-1, 26, -4.75), *part("naso"), -0.12), ("naso_grande", "naso_grande", (-1, 25.9, -5.8), *part("naso_grande"), -0.1), ("naso_lungo", "naso_lungo", (-0.5, 25.8, -5.7), *part("naso_lungo"), 0.08),
         ("chioma", "chioma", (-4, 18.6, 3.2), *part("chioma"), 0.2), ("cotonatura", "cotonatura", (-4.5, 30.6, -4.5), *part("cotonatura"), 0.1), ("crocchia", "crocchia", (-1.5, 28.6, 4.1), *part("crocchia"), 0.1),
         ("coda", "coda", (-1, 23.8, 4.1), *part("coda")), ("trecce", "treccia_right", (2.9, 18.4, 1.6), *part("treccia"), -0.15), ("trecce", "treccia_left", (-4.9, 18.4, 1.6), *part("treccia"), -0.15),
         # a belly is the cloth of the trunk once more, a little further out
         ("pancia", "pancia", (-4, 13, -3.3), (8, 6, 2), (18, 23), -0.02), ("pancia_giacca", "pancia_giacca", (-4, 13, -3.3), (8, 6, 2), (18, 39), 0.22),
         ("sciarpa", "sciarpa", (-4, 22.3, -2), *part("sciarpa"), 0.7), ("cappuccio", "cappuccio", (-3.5, 21, 2), *part("cappuccio"), 0.2), ("zaino", "zaino", (-3, 13.6, 2.3), *part("zaino")),
         ("borsa", "borsa", (-6.2, 8.6, -2.5), *part("borsa")), ("fondina", "fondina", (4.05, 7.4, -1.7), *part("fondina"), -0.12), ("gonna_davanti", "gonna_davanti", (-4, 1, -2), *part("gonna"), 0.4), ("gonna_dietro", "gonna_dietro", (-4, 1, 0), *part("gonna"), 0.4)]


def arms(x, y=0.0, z=0.0):
    """The same turn for both arms, one the mirror of the other."""
    return {"right_arm": [(0, (x, y, z))], "left_arm": [(0, (x, -y, -z))]}


def held(*moments):
    """Keys from (from, to, turn): still between from and to."""
    out = []
    for start, end, turn in moments:
        out.append((start, turn))
        if end > start:
            out.append((end, turn))
    return out


def bend(*moments):
    """The trunk leaning forward by so many degrees at each time: in the game's shape the head and the arms hang from nothing, so they go with the neck."""
    import math
    turn, way = [], []
    for time, degrees in moments:
        a = math.radians(degrees)
        turn.append((time, (-degrees, 0, 0)))
        way.append((time, (0, -12 * (1 - math.cos(a)), -12 * math.sin(a))))
    return {"body": turn, "body/position": way, "head/position": way, "right_arm/position": way, "left_arm/position": way}


def both(*parts):
    out = {}
    for p in parts:
        out.update(p)
    return out


# name: (what it is, seconds, done once or kept up, the keys); the order is that of the enum of the game: new ones at the end
REST = (0, 0, 0)
GESTI = {
    # ---- to talk, to greet
    "saluta": ("waves, the arm up", 1.8, True, {"right_arm": [(0, REST), (0.3, (160, 0, -8)), (0.55, (160, 0, -34)), (0.8, (160, 0, -8)), (1.05, (160, 0, -34)), (1.3, (160, 0, -8)), (1.8, REST)], "head": [(0, REST), (0.4, (3, 0, 5)), (1.3, (3, 0, 5)), (1.8, REST)]}),
    "saluta_coppola": ("two fingers to the cap and a nod, as the old men greet", 1.6, True, {"right_arm": [(0, REST), (0.4, (150, 30, 0)), (0.9, (150, 30, 0)), (1.2, (128, -6, 0)), (1.6, REST)], "head": [(0, REST), (0.5, (-14, 0, 0)), (0.9, (-14, 0, 0)), (1.3, (2, 0, 0)), (1.6, REST)]}),
    "stretta_di_mano": ("shakes hands", 1.8, True, both({"right_arm": [(0, REST), (0.35, (74, 8, 0)), (0.6, (84, 8, 0)), (0.8, (68, 8, 0)), (1, (84, 8, 0)), (1.2, (68, 8, 0)), (1.4, (76, 8, 0)), (1.8, REST)], "head": [(0, REST), (0.5, (-8, 0, 0)), (1.3, (-4, 0, 0)), (1.8, REST)]})),
    "nzu": ("the silent no of Sicily: the chin up, the brows up, a click of the tongue", 1.4, True, {"head": [(0, REST), (0.25, (24, 0, 0)), (0.7, (24, 0, 0)), (0.9, (12, 0, 0)), (1.05, (22, 0, 0)), (1.4, REST)]}),
    "mano_a_carciofo": ("the fingers closed upwards, up and down: but what do you want?", 2, True, {"right_arm": [(0, REST), (0.3, (74, 12, 0)), (0.55, (94, 12, 0)), (0.8, (74, 12, 0)), (1.05, (94, 12, 0)), (1.3, (74, 12, 0)), (1.55, (94, 12, 0)), (2, REST)],
                                                                                                           "head": [(0, REST), (0.3, (5, 0, 7)), (1.5, (5, 0, 7)), (2, REST)]}),
    "chiacchiera": ("talks with both hands", 4, False, {"right_arm": [(0, (34, 10, 0)), (0.5, (64, 16, 0)), (1, (38, 4, 0)), (1.6, (70, -6, 0)), (2.1, (40, 14, 0)), (2.8, (28, 6, 0)), (3.4, (58, 18, 0)), (4, (34, 10, 0))],
                                                        "left_arm": [(0, (12, -6, 0)), (0.8, (20, -10, 0)), (1.6, (52, 8, 0)), (2.2, (24, -12, 0)), (2.9, (60, -16, 0)), (3.5, (30, -4, 0)), (4, (12, -6, 0))], "head": [(0, REST), (1, (3, 4, 2)), (2, (-3, -4, -2)), (3, (2, 3, 2)), (4, REST)]}),
    "mani_dietro": ("the hands behind the back, as one walks when one has the whole afternoon", 4, False, both(arms(-34, 34, 6), {"head": [(0, REST), (2, (-4, 0, 0)), (4, REST)]})),
    "braccia_conserte": ("the arms folded, listening", 4, False, {"right_arm": wave(4, 2, (58, 50, 0), (60, 50, 0)), "left_arm": wave(4, 2, (54, -56, 0), (56, -56, 0))}),
    "ride": ("laughs, shaking all over", 1.8, True, both({"head": [(0, REST), (0.3, (16, 0, 0)), (0.5, (10, 0, 0)), (0.7, (18, 0, 0)), (0.9, (10, 0, 0)), (1.1, (18, 0, 0)), (1.3, (10, 0, 0)), (1.8, REST)], "right_arm": [(0, REST), (0.3, (40, 40, 0)), (1.3, (40, 40, 0)), (1.8, REST)], "left_arm": [(0, REST), (0.3, (40, -40, 0)), (1.3, (40, -40, 0)), (1.8, REST)],
                                                         "body/position": wave(1.8, 0.15, (0, 0, 0), (0, 0.4, 0))})),
    "applaude": ("claps", 0.8, False, {"right_arm": wave(0.8, 0.2, (80, 12, 0), (80, 32, 0)), "left_arm": wave(0.8, 0.2, (80, -12, 0), (80, -32, 0))}),
    "indica": ("points at a place, the arm straight out", 2, True, {"right_arm": [(0, REST), (0.35, (92, -14, 0)), (1.5, (92, -14, 0)), (2, REST)], "head": [(0, REST), (0.35, (2, -14, 0)), (1.5, (2, -14, 0)), (2, REST)]}),
    "ginocchia": ("sitting, the hands on the knees", 4, False, both(arms(50, 4, 0), {"head": [(0, REST), (2, (-3, 5, 0)), (4, REST)]})),
    # ---- the market, the sea, the salt
    "abbannia": ("the hands round the mouth, the head back: the cry of the sellers", 2.6, True, {"right_arm": [(0, REST), (0.3, (126, 24, 0)), (2.1, (126, 24, 0)), (2.6, REST)], "left_arm": [(0, REST), (0.3, (126, -24, 0)), (2.1, (126, -24, 0)), (2.6, REST)],
                                                                                                 "head": [(0, REST), (0.3, (22, 0, 0)), (0.8, (17, 0, 0)), (1.2, (24, 0, 0)), (1.7, (17, 0, 0)), (2.1, (22, 0, 0)), (2.6, REST)]}),
    "mostra": ("holds up what he has in his hand", 2, True, {"right_arm": [(0, REST), (0.3, (112, -10, 0)), (0.7, (118, -10, 0)), (1.1, (108, -10, 0)), (1.5, (116, -10, 0)), (2, REST)], "head": [(0, REST), (0.3, (6, -8, 0)), (1.5, (6, -8, 0)), (2, REST)]}),
    "quanto_era_grande": ("how big the fish was: bigger at every telling", 3.6, True, {"right_arm": [(0, REST), (0.4, (78, 16, 0)), (1, (78, 10, 0)), (1.4, (80, -6, 0)), (1.9, (80, -6, 0)), (2.3, (82, -34, 0)), (3.1, (82, -38, 0)), (3.6, REST)],
                                                                                       "left_arm": [(0, REST), (0.4, (78, -16, 0)), (1, (78, -10, 0)), (1.4, (80, 6, 0)), (1.9, (80, 6, 0)), (2.3, (82, 34, 0)), (3.1, (82, 38, 0)), (3.6, REST)], "head": [(0, REST), (1, (-4, 0, 0)), (2.4, (6, 0, 0)), (3.1, (6, 0, 0)), (3.6, REST)]}),
    "rammenda": ("sitting, mends a net: the needle in, the thread pulled", 1.6, False, {"right_arm": [(0, (40, 26, 0)), (0.5, (48, 30, 0)), (1, (78, 0, 0)), (1.2, (78, 0, 0)), (1.6, (40, 26, 0))], "left_arm": [(0, (44, -24, 0)), (0.8, (48, -26, 0)), (1.6, (44, -24, 0))], "head": [(0, (-26, 6, 0)), (0.8, (-24, 0, 0)), (1.6, (-26, 6, 0))]}),
    "spala": ("shovels the salt", 2, False, both(bend((0, 26), (0.5, 32), (1, 12), (1.4, 14), (2, 26)), {"right_arm": [(0, (44, 20, 0)), (0.5, (36, 20, 0)), (1, (88, 16, 0)), (1.4, (92, -26, 0)), (2, (44, 20, 0))], "left_arm": [(0, (58, -14, 0)), (0.5, (52, -14, 0)), (1, (96, -20, 0)), (1.4, (98, -54, 0)), (2, (58, -14, 0))],
                                                                                                         "head": [(0, (-16, 0, 0)), (1, (-4, 0, 0)), (1.4, (-2, 26, 0)), (2, (-16, 0, 0))]})),
    "in_spalla": ("carries a weight on the shoulder", 2, False, {"right_arm": [(0, (176, 0, 14))], "head": [(0, (-4, 8, 8))], "left_arm": [(0, (10, 0, -6))]}),
    # ---- the bar, the shop, the desk
    "batte_filtro": ("bangs the filter of the coffee machine, three times", 1.6, True, {"right_arm": [(0, REST), (0.25, (76, 14, 0)), (0.45, (46, 14, 0)), (0.65, (74, 14, 0)), (0.85, (46, 14, 0)), (1.05, (74, 14, 0)), (1.2, (46, 14, 0)), (1.6, REST)], "left_arm": [(0, REST), (0.25, (44, -14, 0)), (1.2, (44, -14, 0)), (1.6, REST)],
                                                                                        "head": [(0, REST), (0.25, (-18, 0, 0)), (1.2, (-18, 0, 0)), (1.6, REST)]}),
    "serve": ("puts the cup on the counter", 1.8, True, {"right_arm": [(0, REST), (0.4, (66, 8, 0)), (0.8, (58, 4, 0)), (1.1, (58, 4, 0)), (1.8, REST)], "head": [(0, REST), (0.4, (-12, 0, 0)), (1, (-8, 0, 0)), (1.3, (6, 0, 0)), (1.8, REST)]}),
    "asciuga": ("dries a glass that is dry already", 1.2, False, {"right_arm": wave(1.2, 0.3, (58, 30, 0), (66, 22, 0)), "left_arm": [(0, (56, -30, 0))], "head": [(0, (-10, 8, 0)), (0.6, (-8, 2, 0)), (1.2, (-10, 8, 0))]}),
    "porge": ("offers something with both hands", 2.4, True, {"right_arm": [(0, REST), (0.4, (66, 12, 0)), (1.8, (70, 12, 0)), (2.4, REST)], "left_arm": [(0, REST), (0.4, (66, -12, 0)), (1.8, (70, -12, 0)), (2.4, REST)], "head": [(0, REST), (0.5, (-6, 0, 6)), (1.8, (-2, 0, 6)), (2.4, REST)]}),
    "timbra": ("stamps without a pause, with both hands", 0.8, False, {"right_arm": [(0, (72, 10, 0)), (0.2, (44, 10, 0)), (0.4, (72, 10, 0)), (0.8, (72, 10, 0))], "left_arm": [(0, (72, -10, 0)), (0.4, (72, -10, 0)), (0.6, (44, -10, 0)), (0.8, (72, -10, 0))], "head": [(0, (-20, -5, 0)), (0.4, (-20, 5, 0)), (0.8, (-20, -5, 0))]}),
    "scrive": ("takes notes", 1.6, False, {"left_arm": [(0, (62, -26, 0))], "right_arm": [(0, (66, 30, 0)), (0.2, (69, 27, 0)), (0.4, (65, 25, 0)), (0.6, (68, 22, 0)), (0.8, (64, 20, 0)), (1, (67, 18, 0)), (1.3, (70, 26, 0)), (1.6, (66, 30, 0))], "head": [(0, (-22, 0, 0)), (1, (-22, -3, 0)), (1.3, (4, 0, 0)), (1.6, (-22, 0, 0))]}),
    "batte_a_macchina": ("types with two fingers, sitting or at the counter", 1, False, {"right_arm": wave(1, 0.25, (60, 12, 0), (54, 10, 0)), "left_arm": wave(1, 0.25, (54, -10, 0), (60, -12, 0)), "head": [(0, (-12, 0, 0))]}),
    # ---- to read, to look, to wait
    "legge": ("reads the newspaper, held open with both hands", 5, False, {"right_arm": [(0, (56, 16, 0)), (2.5, (58, 16, 0)), (5, (56, 16, 0))], "left_arm": [(0, (56, -22, 0)), (2.5, (58, -22, 0)), (5, (56, -22, 0))], "head": [(0, (-14, 8, 0)), (1.2, (-14, -8, 0)), (1.3, (-17, 8, 0)), (2.5, (-17, -8, 0)), (2.6, (-20, 8, 0)), (3.9, (-20, -8, 0)), (4.1, (-14, 8, 0)), (5, (-14, 8, 0))]}),
    "sventola": ("fans herself", 0.8, False, {"right_arm": wave(0.8, 0.2, (80, 20, 0), (92, 30, 0)), "head": [(0, (4, 6, 0))]}),
    "telefono": ("walks looking at the telephone", 3, False, {"right_arm": [(0, (64, 22, 0)), (1.5, (66, 20, 0)), (3, (64, 22, 0))], "head": [(0, (-24, -4, 0))]}),
    "guarda_orologio": ("looks at the watch", 2, True, {"left_arm": [(0, REST), (0.4, (78, -46, 0)), (1.4, (78, -46, 0)), (2, REST)], "head": [(0, REST), (0.4, (-20, 14, 0)), (1.2, (-20, 14, 0)), (1.6, (4, 0, 0)), (2, REST)]}),
    "fotografa": ("lifts the camera to the eye", 2.2, True, {"right_arm": [(0, REST), (0.4, (96, 26, 0)), (1.7, (96, 26, 0)), (2.2, REST)], "left_arm": [(0, REST), (0.4, (94, -32, 0)), (1.7, (94, -32, 0)), (2.2, REST)], "head": [(0, REST), (0.4, (-3, 0, 4)), (1.7, (-3, 0, 4)), (2.2, REST)]}),
    "gioca_carta": ("sitting, slams the card on the table: scopa!", 1.6, True, {"right_arm": [(0, (52, 18, 0)), (0.35, (138, 4, 0)), (0.6, (138, 4, 0)), (0.75, (48, 8, 0)), (1.2, (48, 8, 0)), (1.6, (52, 18, 0))], "left_arm": [(0, (62, -24, 0))], "head": [(0, (-12, 0, 0)), (0.5, (6, 0, 0)), (0.8, (2, 0, 0)), (1.6, (-12, 0, 0))]}),
    "tiene_carte": ("sitting, looks at the cards and tells nobody", 4, False, {"left_arm": [(0, (64, -22, 0)), (2, (66, -22, 0)), (4, (64, -22, 0))], "right_arm": [(0, (48, 16, 0))], "head": [(0, (-16, 10, 0)), (1.8, (-16, 10, 0)), (2.1, (0, -14, 0)), (2.8, (0, -14, 0)), (3.1, (-16, 10, 0)), (4, (-16, 10, 0))]}),
    # ---- the uniforms
    "alt": ("stops the traffic, a hand up and an arm out", 3, True, {"right_arm": [(0, REST), (0.3, (176, 0, 0)), (2.6, (176, 0, 0)), (3, REST)], "left_arm": [(0, REST), (0.3, (0, 0, -86)), (2.6, (0, 0, -86)), (3, REST)], "head": [(0, REST), (0.4, (4, 0, 0)), (2.6, (4, 0, 0)), (3, REST)]}),
    "avanti": ("waves the traffic on", 3, True, {"left_arm": [(0, REST), (0.3, (0, 0, -84)), (2.6, (0, 0, -84)), (3, REST)], "right_arm": [(0, REST), (0.3, (92, -70, 0)), (0.7, (96, 30, 0)), (1.1, (92, -70, 0)), (1.5, (96, 30, 0)), (1.9, (92, -70, 0)), (2.3, (96, 30, 0)), (3, REST)], "head": [(0, REST), (0.3, (0, -26, 0)), (2.4, (0, -26, 0)), (3, REST)]}),
    "fischia": ("blows the whistle", 1.2, True, {"right_arm": [(0, REST), (0.2, (122, 30, 0)), (0.9, (122, 30, 0)), (1.2, REST)], "head": [(0, REST), (0.25, (8, 0, 0)), (0.9, (8, 0, 0)), (1.2, REST)]}),
    "tamburella": ("drums his fingers on the file", 2.4, False, {"right_arm": [(0, (54, 16, 0)), (0.15, (57, 16, 0)), (0.3, (54, 16, 0)), (0.45, (57, 16, 0)), (0.6, (54, 16, 0)), (2.4, (54, 16, 0))], "left_arm": [(0, (50, -20, 0))], "head": [(0, (2, 0, 0)), (1.2, (4, 6, 0)), (2.4, (2, 0, 0))]}),
    "leva_occhiali": ("takes off the glasses to say something serious", 3, True, {"right_arm": [(0, REST), (0.5, (126, 32, 0)), (0.9, (126, 32, 0)), (1.4, (70, 10, 0)), (2.4, (70, 10, 0)), (3, REST)], "head": [(0, REST), (0.5, (-8, 0, 0)), (1.2, (4, 0, 0)), (2.4, (4, 0, 0)), (3, REST)]}),
    # ---- the band, the house, the balcony
    "tromba": ("plays the trumpet", 2, False, {"right_arm": wave(2, 0.5, (88, 22, 0), (92, 22, 0)), "left_arm": wave(2, 0.25, (84, -32, 0), (86, -30, 0)), "head": [(0, (4, 0, 0)), (1, (8, 0, 0)), (2, (4, 0, 0))]}),
    "clarinetto": ("plays the clarinet", 2, False, {"right_arm": wave(2, 0.25, (50, 24, 0), (53, 24, 0)), "left_arm": wave(2, 0.25, (62, -26, 0), (60, -26, 0)), "head": [(0, (-10, 4, 0)), (1, (-10, -4, 0)), (2, (-10, 4, 0))]}),
    "grancassa": ("beats the big drum", 1, False, {"right_arm": [(0, (46, -30, 0)), (0.25, (54, 20, 0)), (0.5, (46, -30, 0)), (1, (46, -30, 0))], "left_arm": [(0, (44, 18, 0))]}),
    "tira_corda": ("lowers the basket, or pulls it up, hand over hand", 1.2, False, {"right_arm": [(0, (84, 10, 0)), (0.6, (48, 10, 0)), (1.2, (84, 10, 0))], "left_arm": [(0, (48, -10, 0)), (0.6, (84, -10, 0)), (1.2, (48, -10, 0))], "head": [(0, (-34, 0, 0))]}),
    "pizzica_guancia": ("pinches a cheek, as grandmothers do", 1.8, True, {"right_arm": [(0, REST), (0.4, (88, 6, 0)), (0.6, (88, 14, 0)), (0.8, (88, 0, 0)), (1, (88, 14, 0)), (1.2, (88, 0, 0)), (1.8, REST)], "head": [(0, REST), (0.4, (0, 0, 10)), (1.2, (0, 0, -8)), (1.8, REST)]}),
    "dipinge": ("paints a wall, up and down", 1.6, False, {"right_arm": [(0, (120, 4, 0)), (0.8, (66, 4, 0)), (1.6, (120, 4, 0))], "head": [(0, (12, 0, 0)), (0.8, (-8, 0, 0)), (1.6, (12, 0, 0))]}),
    "porta": ("carries something before them with both hands", 2, False, {"right_arm": [(0, (62, 12, 0)), (1, (64, 12, 0)), (2, (62, 12, 0))], "left_arm": [(0, (62, -12, 0)), (1, (64, -12, 0)), (2, (62, -12, 0))]}),
    "regge": ("stands in the bus holding on to the rail overhead, swaying a little at every bend", 3, False, {"right_arm": [(0, (176, 0, -3)), (1.5, (172, 0, -6)), (3, (176, 0, -3))], "left_arm": [(0, (6, 0, -2)), (1.5, (8, 0, -3)), (3, (6, 0, -2))],
                                                                                                         "body": [(0, (0, 0, 1.4)), (1.5, (0, 0, -1.4)), (3, (0, 0, 1.4))], "head": [(0, (2, 12, 0)), (1.5, (-2, 16, 0)), (3, (2, 12, 0))]}),
    # ---- the bosses of the province, and their things
    "inchino": ("lays the first stone with a bow, and goes", 3.2, True, both(bend((0, 0), (0.8, 46), (1.6, 46), (2.3, 0), (3.2, 0)), {"right_arm": [(0, REST), (0.8, (62, 8, 0)), (1.2, (40, 8, 0)), (1.6, (62, 8, 0)), (2.3, (30, 0, 0)), (3.2, REST)], "left_arm": [(0, REST), (0.8, (-30, 30, 0)), (1.8, (-30, 30, 0)), (3.2, REST)],
                                                                                                                                     "head": [(0, REST), (0.8, (10, 0, 0)), (1.6, (26, 0, 0)), (2.5, (10, 0, 0)), (3.2, REST)]})),
    "soffia": ("blows on the little turbine to make it turn", 2.6, True, {"right_arm": [(0, REST), (0.4, (92, 26, 0)), (2.1, (92, 26, 0)), (2.6, REST)], "head": [(0, REST), (0.4, (12, 0, 0)), (0.8, (14, 0, 0)), (1.1, (-8, 0, 0)), (1.9, (-8, 0, 0)), (2.6, REST)]}),
    "baule": ("opens the trunk and shuts it again in a hurry, looking about", 2.8, True, {"right_arm": [(0, (30, 10, 0)), (0.5, (98, 10, 0)), (1.2, (98, 10, 0)), (1.35, (30, 10, 0)), (2.8, (30, 10, 0))], "left_arm": [(0, (44, -16, 0))], "head": [(0, (-18, 0, 0)), (0.8, (-24, 0, 0)), (1.35, (2, 40, 0)), (1.8, (2, -40, 0)), (2.3, (2, 30, 0)), (2.8, (-18, 0, 0))]}),
    "aggiudicato": ("the hammer: going, gone, before anybody has bid", 2.2, True, {"right_arm": [(0, REST), (0.3, (134, 6, 0)), (0.5, (62, 6, 0)), (0.75, (126, 6, 0)), (0.95, (62, 6, 0)), (1.3, (62, 6, 0)), (2.2, REST)], "left_arm": [(0, REST), (1, (0, 0, -20)), (1.2, (94, 18, 0)), (1.8, (94, 18, 0)), (2.2, REST)], "head": [(0, REST), (0.9, (-6, 0, 0)), (1.2, (6, 14, 0)), (1.8, (6, 14, 0)), (2.2, REST)]}),
    "silenzio": ("a finger on the lips, and turns the other way", 2.8, True, {"right_arm": [(0, REST), (0.4, (124, 34, 0)), (1.4, (124, 34, 0)), (1.9, REST), (2.8, REST)], "head": [(0, REST), (0.4, (-2, 0, 0)), (1.3, (-2, 0, 0)), (1.7, (6, 64, 0)), (2.4, (6, 64, 0)), (2.8, REST)]}),
    # ---- the club, the kitchen
    "stecca": ("plays a shot at billiards: bent over the cloth, the arm that swings", 2.6, True, both(bend((0, 0), (0.5, 40), (1.9, 40), (2.6, 0)), {"right_arm": [(0, REST), (0.5, (62, 6, 0)), (0.85, (48, 6, 0)), (1.1, (64, 6, 0)), (1.4, (44, 6, 0)), (1.55, (84, 6, 0)), (1.9, (84, 6, 0)), (2.6, REST)],
                                                                                                                                                     "left_arm": [(0, REST), (0.5, (108, 16, 0)), (1.9, (108, 16, 0)), (2.6, REST)], "head": [(0, REST), (0.5, (22, 0, 0)), (1.9, (22, 0, 0)), (2.6, REST)]})),
    "incoccia": ("works the semolina in the bowl, round and round", 1.4, False, {"right_arm": [(0, (52, 30, 0)), (0.35, (64, 16, 0)), (0.7, (52, 2, 0)), (1.05, (40, 16, 0)), (1.4, (52, 30, 0))], "left_arm": [(0, (54, -26, 0))], "head": [(0, (-26, 4, 0)), (0.7, (-26, -4, 0)), (1.4, (-26, 4, 0))]}),
    # ---- under the vara, before it
    "asta_destra": ("walks under the pole of a vara, on the right shoulder, a hand on the back of who is before", 2, False, {"right_arm": [(0, (168, 0, 10)), (1, (172, 0, 10)), (2, (168, 0, 10))], "left_arm": [(0, (64, 8, 0)), (1, (60, 8, 0)), (2, (64, 8, 0))], "head": [(0, (-12, -4, -13)), (1, (-9, -4, -13)), (2, (-12, -4, -13))]}),
    "asta_sinistra": ("walks under the pole of a vara, on the left shoulder, a hand on the back of who is before", 2, False, {"left_arm": [(0, (168, 0, -10)), (1, (172, 0, -10)), (2, (168, 0, -10))], "right_arm": [(0, (64, -8, 0)), (1, (60, -8, 0)), (2, (64, -8, 0))], "head": [(0, (-12, 4, 13)), (1, (-9, 4, 13)), (2, (-12, 4, 13))]}),
    "ciaccula": ("strikes the clapper once: the men know what it means", 1.2, True, {"right_arm": [(0, (40, 6, 0)), (0.3, (132, 10, 0)), (0.42, (66, 14, 0)), (0.5, (74, 14, 0)), (0.9, (66, 14, 0)), (1.2, (40, 6, 0))], "left_arm": [(0, (30, -10, 0)), (0.3, (70, -26, 0)), (0.9, (70, -26, 0)), (1.2, (30, -10, 0))], "head": [(0, REST), (0.3, (6, 0, 0)), (0.5, (-6, 0, 0)), (1.2, REST)]}),
    "cero": ("carries a candle before the chest, slowly", 3, False, {"right_arm": [(0, (58, 16, 0)), (1.5, (60, 16, 0)), (3, (58, 16, 0))], "left_arm": [(0, (46, -30, 0)), (1.5, (48, -30, 0)), (3, (46, -30, 0))], "head": [(0, (-10, 0, 0)), (1.5, (-7, 0, 0)), (3, (-10, 0, 0))]}),
    "stendardo": ("carries the pole of a banner upright, with both hands", 3, False, {"right_arm": [(0, (78, 20, 0)), (1.5, (76, 20, 0)), (3, (78, 20, 0))], "left_arm": [(0, (44, -32, 0)), (1.5, (42, -32, 0)), (3, (44, -32, 0))], "head": [(0, (2, 0, 0))]}),
    "tamburo": ("beats the drum at the waist, a stroke with each hand", 1, False, {"right_arm": [(0, (44, 10, 0)), (0.2, (70, 10, 0)), (0.3, (42, 10, 0)), (1, (44, 10, 0))], "left_arm": [(0, (44, -10, 0)), (0.5, (44, -10, 0)), (0.7, (70, -10, 0)), (0.8, (42, -10, 0)), (1, (44, -10, 0))], "head": [(0, (-4, 0, 0))]}),
}


# ---- to eat, to drink (leftover of the second phase [NC-28])
GESTI.update({
    "mangia": ("eats what is in the hand: a bite, and one looks about while chewing", 4.4, False, {"right_arm": [(0, (52, 14, 0)), (0.5, (112, 30, 0)), (0.95, (114, 30, 0)), (1.45, (54, 14, 0)), (2.6, (50, 12, 0)), (3.7, (52, 14, 0)), (4.4, (52, 14, 0))],
                                                                                                        "head": [(0, REST), (0.5, (-12, 0, 0)), (0.95, (-4, 0, 0)), (1.3, (2, 0, 0)), (1.6, (-3, 6, 0)), (1.9, (2, 8, 0)), (2.2, (-3, 6, 0)), (2.5, (2, -4, 0)), (3.2, (-2, -8, 0)), (4.4, REST)]}),
    "beve": ("a sip, the head back, and the glass comes down again", 4.8, False, {"right_arm": [(0, (48, 12, 0)), (0.6, (116, 26, 0)), (1.0, (124, 26, 0)), (1.6, (126, 26, 0)), (2.1, (50, 12, 0)), (3.6, (46, 10, 0)), (4.8, (48, 12, 0))],
                                                                                  "head": [(0, REST), (0.6, (4, 0, 0)), (1.0, (16, 0, 0)), (1.6, (18, 0, 0)), (2.1, (0, 0, 0)), (3.2, (-3, 10, 0)), (4.8, REST)]}),
    "brinda": ("raises the glass to somebody, and drinks", 3, True, {"right_arm": [(0, REST), (0.45, (108, -14, 0)), (1.0, (112, -14, 0)), (1.5, (118, 26, 0)), (2.1, (124, 26, 0)), (2.6, (50, 12, 0)), (3, REST)],
                                                                    "head": [(0, REST), (0.45, (6, -8, 0)), (1.0, (6, -8, 0)), (1.6, (14, 0, 0)), (2.1, (16, 0, 0)), (3, REST)]}),
})

# ---- to help (phase 27): over who lies on the ground, behind a stretcher
GESTI.update({
    "soccorre": ("bends over who is lying down, both hands busy, and looks them in the face", 3.2, False, both(bend((0, 50), (1.0, 56), (1.9, 52), (3.2, 50)), {
        "right_arm": [(0, (62, 14, 0)), (0.6, (74, 22, 0)), (1.2, (70, 6, 0)), (1.9, (58, 12, 0)), (3.2, (62, 14, 0))], "left_arm": [(0, (66, -16, 0)), (0.8, (60, -24, 0)), (1.6, (76, -10, 0)), (2.4, (66, -18, 0)), (3.2, (66, -16, 0))],
        "head": [(0, (-26, 0, 0)), (0.9, (-20, 12, 0)), (1.9, (-30, -10, 0)), (3.2, (-26, 0, 0))]})),
    "spinge": ("pushes a stretcher, or a chair with somebody in it, both hands on the bar", 2, False, both(bend((0, 8), (1, 10), (2, 8)), {"right_arm": [(0, (52, 4, 0)), (1, (54, 4, 0)), (2, (52, 4, 0))], "left_arm": [(0, (52, -4, 0)), (1, (54, -4, 0)), (2, (52, -4, 0))]})),
})

# ---- the yard of a barracks, the ceremonies (phase 28)
GESTI.update({
    "saluto_militare": ("the hand to the brow, and it stays there", 4, False, {"right_arm": [(0, (140, 42, 0)), (2, (142, 42, 0)), (4, (140, 42, 0))], "left_arm": [(0, (0, 0, 2))], "head": [(0, (4, 0, 0))]}),
    "sull_attenti": ("stands still, the arms along the body, the chin up", 4, False, {"right_arm": [(0, (0, 0, -1))], "left_arm": [(0, (0, 0, 1))], "head": [(0, (5, 0, 0)), (2, (6, 0, 0)), (4, (5, 0, 0))]}),
    "ginnastica": ("jumps opening arms and legs, and the hands meet over the head", 1, False, {"right_arm": wave(1, 0.25, (0, 0, 10), (0, 0, 158)), "left_arm": wave(1, 0.25, (0, 0, -10), (0, 0, -158)), "right_leg": wave(1, 0.25, (0, 0, 0), (0, 0, 14)), "left_leg": wave(1, 0.25, (0, 0, 0), (0, 0, -14)),
                                                                                                "body/position": wave(1, 0.25, (0, 0, 0), (0, 1.2, 0)), "head/position": wave(1, 0.25, (0, 0, 0), (0, 1.2, 0)), "right_arm/position": wave(1, 0.25, (0, 0, 0), (0, 1.2, 0)), "left_arm/position": wave(1, 0.25, (0, 0, 0), (0, 1.2, 0))}),
    "trombone": ("plays the trombone, the slide out and in", 1.6, False, {"right_arm": [(0, (84, 10, 0)), (0.4, (76, -2, 0)), (0.8, (86, 14, 0)), (1.2, (72, -4, 0)), (1.6, (84, 10, 0))], "left_arm": [(0, (96, -30, 0))], "head": [(0, (4, 0, 0)), (0.8, (7, 0, 0)), (1.6, (4, 0, 0))]}),
    "flicorno": ("plays the bass flugelhorn, held upright before the chest", 1.6, False, {"right_arm": [(0, (60, 24, 0)), (0.4, (62, 25, 0)), (0.8, (60, 24, 0)), (1.6, (60, 24, 0))], "left_arm": [(0, (56, -38, 0))], "head": [(0, (3, 0, 0)), (0.8, (6, 0, 0)), (1.6, (3, 0, 0))]}),
    "mira": ("stands behind a bench and aims with both arms, breathing slowly", 4, False, both(bend((0, 6), (2, 7), (4, 6)), {"right_arm": [(0, (102, 18, 0)), (2, (104, 18, 0)), (4, (102, 18, 0))], "left_arm": [(0, (99, -36, 0)), (2, (101, -36, 0)), (4, (99, -36, 0))], "head": [(0, (-8, 16, 14)), (2, (-7, 16, 14)), (4, (-8, 16, 14))]})),
    "agita": ("waves a little flag over the head", 1.2, False, {"right_arm": wave(1.2, 0.3, (156, 0, -4), (152, 0, -34)), "head": [(0, (4, 0, 0))]}),
    "lavora_al_banco": ("works at a bench with both hands, a tool in one", 1.6, False, both(bend((0, 14), (0.8, 18), (1.6, 14)), {"right_arm": [(0, (62, 18, 0)), (0.3, (48, 14, 0)), (0.6, (64, 20, 0)), (0.9, (48, 14, 0)), (1.2, (62, 8, 0)), (1.6, (62, 18, 0))], "left_arm": [(0, (52, -18, 0)), (0.8, (56, -12, 0)), (1.6, (52, -18, 0))],
                                                                                                                                         "head": [(0, (-20, 0, 0)), (0.8, (-24, 5, 0)), (1.6, (-20, 0, 0))]})),
})

# ---- the last night of the year and the morning after (phase 31)
def _round(length, middle, wide, steps=8):
    """An arm that draws circles: up and sideways by turns."""
    import math
    return [(round(length * k / steps, 3), (round(middle[0] + wide * math.cos(2 * math.pi * k / steps), 1), round(middle[1] + wide * math.sin(2 * math.pi * k / steps), 1), 0)) for k in range(steps + 1)]


GESTI.update({
    "cerchio_luce": ("draws circles in the air with a light, the arm stretched out", 1.2, False, {"right_arm": _round(1.2, (92, -4), 20), "head": [(0, (8, -4, 0)), (0.6, (4, 4, 0)), (1.2, (8, -4, 0))]}),
    "spazza": ("sweeps: the broom goes out to one side and comes back", 1.6, False, both(bend((0, 14), (0.8, 20), (1.6, 14)), {"right_arm": [(0, (48, 24, 0)), (0.5, (56, -6, 0)), (0.9, (52, -18, 0)), (1.6, (48, 24, 0))],
                                                                                                                                "left_arm": [(0, (60, -4, 0)), (0.5, (66, -34, 0)), (0.9, (62, -44, 0)), (1.6, (60, -4, 0))], "head": [(0, (-16, 4, 0)), (0.8, (-20, -6, 0)), (1.6, (-16, 4, 0))]})),
    "abbraccia": ("opens the arms to somebody and holds them for a moment", 2.6, True, {"right_arm": [(0, REST), (0.5, (74, -34, 0)), (1.0, (82, 34, 0)), (2.0, (80, 34, 0)), (2.6, REST)], "left_arm": [(0, REST), (0.5, (74, 34, 0)), (1.0, (78, -34, 0)), (2.0, (76, -34, 0)), (2.6, REST)],
                                                                                       "head": [(0, REST), (0.6, (4, 0, 0)), (1.1, (-6, 0, 9)), (2.0, (-6, 0, 9)), (2.6, REST)]}),
})

# ---- the matches one plays, and what else the hands do every day (phase 32). Where a hand meets a ball, it does so at the tick the game says (quotidiano/sport)
GESTI.update({
    "palleggia": ("bounces a ball beside them as they go", 0.45, False, both(bend((0, 14)), {"right_arm": [(0, (30, -4, 6)), (0.22, (58, -4, 6)), (0.45, (30, -4, 6))], "left_arm": [(0, (26, -14, -16))], "head": [(0, (8, 0, 0))]})),
    "tira_a_canestro": ("shoots at the basket: up with both hands, and the wrist goes on after the ball", 1.2, True, {"right_arm": [(0, (60, 18, 0)), (0.2, (112, 22, 0)), (0.36, (146, 12, 0)), (0.5, (176, 0, 0)), (0.9, (166, 0, 0)), (1.2, REST)],
                                                                                                                       "left_arm": [(0, (56, -26, 0)), (0.2, (108, -28, 0)), (0.36, (138, -20, 0)), (0.5, (150, -4, -8)), (0.8, (120, 0, -8)), (1.2, REST)], "head": [(0, REST), (0.3, (16, 0, 0)), (0.9, (16, 0, 0)), (1.2, REST)]}),
    "difende": ("keeps between somebody and where they want to go, low, the arms wide", 0.8, False, both(bend((0, 16)), {"right_arm": wave(0.8, 0.2, (26, 0, 58), (34, 0, 74)), "left_arm": wave(0.8, 0.2, (34, 0, -74), (26, 0, -58)), "head": [(0, (12, 0, 0))]})),
    "salta_a_muro": ("jumps with both arms up", 0.8, True, {"right_arm": [(0, REST), (0.18, (172, 0, 5)), (0.5, (174, 0, 5)), (0.8, REST)], "left_arm": [(0, REST), (0.18, (172, 0, -5)), (0.5, (174, 0, -5)), (0.8, REST)], "head": [(0, REST), (0.2, (20, 0, 0)), (0.8, REST)]}),
    "bagher": ("takes a low ball on the forearms, the hands one in the other", 0.7, True, both(bend((0, 10), (0.15, 26), (0.3, 16), (0.7, 0)), {"right_arm": [(0, (30, 14, 0)), (0.12, (36, 24, 0)), (0.25, (66, 25, 0)), (0.4, (86, 25, 0)), (0.7, REST)],
                                                                                                                                                  "left_arm": [(0, (30, -14, 0)), (0.12, (36, -24, 0)), (0.25, (66, -25, 0)), (0.4, (86, -25, 0)), (0.7, REST)], "head": [(0, (14, 0, 0)), (0.7, REST)]})),
    "palleggio_alto": ("sends a ball up with the fingers of both hands, over the brow", 0.6, True, {"right_arm": [(0, (120, 30, 0)), (0.1, (132, 30, 0)), (0.2, (152, 24, 0)), (0.32, (172, 8, 0)), (0.6, REST)], "left_arm": [(0, (120, -30, 0)), (0.1, (132, -30, 0)), (0.2, (152, -24, 0)), (0.32, (172, -8, 0)), (0.6, REST)],
                                                                                                   "head": [(0, (26, 0, 0)), (0.3, (30, 0, 0)), (0.6, REST)]}),
    "schiacciata": ("hits a high ball down over the net", 1.2, True, {"right_arm": [(0, (20, 0, 8)), (0.16, (150, 0, 24)), (0.28, (206, 0, 18)), (0.4, (168, 0, 0)), (0.54, (64, 14, 0)), (0.8, (30, 10, 0)), (1.2, REST)],
                                                                    "left_arm": [(0, (20, 0, -8)), (0.2, (158, 0, -10)), (0.4, (90, 0, -14)), (0.6, (10, 0, -10)), (1.2, REST)], "body": [(0, REST), (0.28, (8, 0, 0)), (0.5, (-12, 0, 0)), (1.2, REST)], "head": [(0, (24, 0, 0)), (0.4, (18, 0, 0)), (0.7, (-6, 0, 0)), (1.2, REST)]}),
    "battuta": ("throws a ball up and hits it from above", 0.9, True, {"right_arm": [(0, (70, -20, 0)), (0.17, (204, 0, 16)), (0.3, (170, 0, 0)), (0.44, (60, 16, 0)), (0.65, (24, 10, 0)), (0.9, REST)], "left_arm": [(0, (140, 0, -4)), (0.2, (120, 0, -8)), (0.4, (30, 0, -10)), (0.9, REST)],
                                                                      "head": [(0, (26, 0, 0)), (0.3, (18, 0, 0)), (0.9, REST)]}),
    "dritto": ("hits a ball with the arm coming from outside", 0.6, True, {"right_arm": [(0, (54, -62, 0)), (0.09, (70, -86, 0)), (0.2, (84, -14, 0)), (0.33, (104, 46, 0)), (0.6, REST)], "left_arm": [(0, (60, 10, 0)), (0.2, (40, 0, -20)), (0.6, REST)], "body": [(0, (0, 22, 0)), (0.09, (0, 26, 0)), (0.33, (0, -22, 0)), (0.6, REST)]}),
    "rovescio": ("hits a ball with the arm coming from across the chest", 0.6, True, {"right_arm": [(0, (56, 48, 0)), (0.09, (66, 60, 0)), (0.2, (82, 8, 0)), (0.33, (96, -62, 0)), (0.6, REST)], "left_arm": [(0, (56, -30, 0)), (0.2, (24, 0, -26)), (0.6, REST)], "body": [(0, (0, -22, 0)), (0.09, (0, -26, 0)), (0.33, (0, 20, 0)), (0.6, REST)]}),
    "volee": ("puts the hand before a ball that comes straight", 0.45, True, {"right_arm": [(0, (96, -36, 0)), (0.15, (98, 4, 0)), (0.25, (92, 16, 0)), (0.45, REST)], "left_arm": [(0, (60, -20, 0)), (0.45, REST)]}),
    "smash": ("hits a high ball down, the feet on the ground", 0.8, True, {"right_arm": [(0, (120, -20, 0)), (0.16, (206, 0, 16)), (0.3, (170, 0, 0)), (0.42, (58, 16, 0)), (0.8, REST)], "left_arm": [(0, (150, 0, -10)), (0.25, (130, 0, -10)), (0.45, (20, 0, -8)), (0.8, REST)], "head": [(0, (28, 0, 0)), (0.3, (16, 0, 0)), (0.8, REST)]}),
    "calcia": ("kicks", 0.5, True, {"right_leg": [(0, REST), (0.08, (-46, 0, 0)), (0.15, (6, 0, 0)), (0.25, (64, 0, 0)), (0.5, REST)], "left_arm": [(0, REST), (0.08, (44, 0, -16)), (0.25, (-30, 0, -20)), (0.5, REST)], "right_arm": [(0, REST), (0.08, (-30, 0, 20)), (0.25, (36, 0, 16)), (0.5, REST)]}),
    "para": ("throws both hands to where the ball is going", 0.9, True, {"right_arm": [(0, (50, 0, 30)), (0.15, (150, 0, 44)), (0.5, (150, 0, 44)), (0.9, REST)], "left_arm": [(0, (50, 0, -30)), (0.15, (150, 0, 10)), (0.5, (150, 0, 10)), (0.9, REST)], "body": [(0, REST), (0.18, (0, 0, 16)), (0.5, (0, 0, 14)), (0.9, REST)]}),
    "presa": ("holds the other by the jacket, and gives a tug to feel how they stand", 1.6, False, both(bend((0, 10), (0.8, 13), (1.6, 10)), {"right_arm": [(0, (80, 10, 0)), (0.5, (72, 14, 0)), (0.9, (84, 8, 0)), (1.6, (80, 10, 0))], "left_arm": [(0, (70, -12, 0)), (0.6, (78, -8, 0)), (1.1, (66, -14, 0)), (1.6, (70, -12, 0))]})),
    "proietta": ("turns under the other and pulls down", 1.3, True, both(bend((0, 8), (0.3, 30), (0.6, 62), (0.85, 50), (1.3, 0)), {"right_arm": [(0, (84, 10, 0)), (0.3, (110, 40, 0)), (0.6, (56, 50, 0)), (0.9, (40, 30, 0)), (1.3, REST)], "left_arm": [(0, (76, -10, 0)), (0.3, (96, -46, 0)), (0.6, (48, -50, 0)), (0.9, (36, -20, 0)), (1.3, REST)]})),
    "cade": ("falls on the back as one who has learnt to, an arm that beats the mat; and gets up", 2, True, {"right_arm": [(0, (70, 0, 0)), (0.2, (60, 0, 60)), (0.3, (4, 0, 66)), (1.2, (4, 0, 60)), (1.6, (50, 0, 20)), (2, REST)], "left_arm": [(0, (70, 0, 0)), (0.2, (60, 0, -60)), (0.3, (4, 0, -66)), (1.2, (4, 0, -60)), (1.6, (50, 0, -20)), (2, REST)],
                                                                                                          "head": [(0, REST), (0.2, (-34, 0, 0)), (1.2, (-30, 0, 0)), (2, REST)], "right_leg": [(0, REST), (0.25, (46, 0, 0)), (1.1, (40, 0, 0)), (2, REST)], "left_leg": [(0, REST), (0.25, (34, 0, 0)), (1.1, (30, 0, 0)), (2, REST)]}),
    "voga": ("pulls an oar, sitting: the arms go far, the back brings them home", 2.1, True, both(bend((0, 24), (0.25, 26), (0.95, -12), (1.4, 4), (2.1, 0)), {"right_arm": [(0, (92, 8, 0)), (0.25, (94, 8, 0)), (0.95, (46, 16, 0)), (1.5, (66, 8, 0)), (2.1, REST)], "left_arm": [(0, (92, -8, 0)), (0.25, (94, -8, 0)), (0.95, (46, -16, 0)), (1.5, (66, -8, 0)), (2.1, REST)],
                                                                                                                                                                   "head": [(0, (-8, 0, 0)), (0.95, (10, 0, 0)), (2.1, REST)]})),
    "saluto_tatami": ("bows with the hands along the thighs, before and after", 1.8, True, both(bend((0, 0), (0.5, 32), (1.1, 32), (1.8, 0)), {"right_arm": [(0, REST), (0.5, (26, 4, 0)), (1.1, (26, 4, 0)), (1.8, REST)], "left_arm": [(0, REST), (0.5, (26, -4, 0)), (1.1, (26, -4, 0)), (1.8, REST)]})),
    "lancia_boccia": ("sends a bowl along the ground, the arm swinging from behind", 1.1, True, both(bend((0, 8), (0.3, 26), (0.45, 22), (0.7, 12), (1.1, 0)), {"right_arm": [(0, (30, 0, 0)), (0.26, (-48, 0, 4)), (0.45, (50, 0, 0)), (0.62, (98, 4, 0)), (1.1, REST)], "left_arm": [(0, REST), (0.3, (24, 0, -24)), (1.1, REST)], "head": [(0, (8, 0, 0)), (0.6, (14, 0, 0)), (1.1, REST)]})),
    "misura": ("bent over two bowls, holds a string between them", 3, False, both(bend((0, 54), (1.5, 57), (3, 54)), {"right_arm": [(0, (62, -16, 0)), (1.5, (60, -20, 0)), (3, (62, -16, 0))], "left_arm": [(0, (62, 16, 0)), (1.5, (60, 20, 0)), (3, (62, 16, 0))], "head": [(0, (-20, 8, 0)), (1.5, (-20, -8, 0)), (3, (-20, 8, 0))]})),
    "pesca": ("holds a fishing rod and looks at the float", 5, False, {"right_arm": [(0, (60, 14, 0)), (2.5, (63, 14, 0)), (5, (60, 14, 0))], "left_arm": [(0, (48, -30, 0)), (2.5, (50, -30, 0)), (5, (48, -30, 0))], "head": [(0, (-8, 0, 0)), (2, (-10, 5, 0)), (3.5, (-6, -6, 0)), (5, (-8, 0, 0))]}),
    "tira_rete": ("hauls at a net with the whole back, hand after hand", 1.8, False, both(bend((0, 30), (0.5, 12), (0.9, -4), (1.3, 14), (1.8, 30)), {"right_arm": [(0, (92, 8, 0)), (0.6, (60, 8, 0)), (0.9, (48, 8, 0)), (1.8, (92, 8, 0))], "left_arm": [(0, (86, -8, 0)), (0.6, (56, -8, 0)), (0.9, (44, -8, 0)), (1.8, (86, -8, 0))], "head": [(0, (-10, 0, 0)), (0.9, (14, 0, 0)), (1.8, (-10, 0, 0))]})),
    "eroga": ("holds the nozzle in the tank and watches the figures", 3, False, {"right_arm": [(0, (44, -10, 0)), (1.5, (46, -10, 0)), (3, (44, -10, 0))], "left_arm": [(0, (6, 0, -4))], "head": [(0, (4, -34, 0)), (1.6, (4, -34, 0)), (2.1, (-14, -8, 0)), (3, (4, -34, 0))]}),
    "pulisce_vetro": ("cleans a windscreen, to one side and back", 1.2, False, both(bend((0, 12)), {"right_arm": [(0, (104, -34, 0)), (0.6, (100, 34, 0)), (1.2, (104, -34, 0))], "left_arm": [(0, (52, -10, 0))], "head": [(0, (0, 10, 0)), (0.6, (0, -10, 0)), (1.2, (0, 10, 0))]})),
    "conta": ("counts with the face in the arms, and does not look", 2, False, both(bend((0, 12)), {"right_arm": [(0, (126, 46, 0))], "left_arm": [(0, (126, -46, 0))], "head": [(0, (-20, 0, 0)), (0.5, (-16, 0, 0)), (1, (-20, 0, 0)), (1.5, (-16, 0, 0)), (2, (-20, 0, 0))]})),
    "balla": ("dances on the spot, the shoulders first", 1.6, False, {"right_arm": [(0, (54, 0, 20)), (0.4, (80, 10, 12)), (0.8, (54, 0, 26)), (1.2, (30, 6, 12)), (1.6, (54, 0, 20))], "left_arm": [(0, (54, 0, -20)), (0.4, (30, -6, -12)), (0.8, (54, 0, -26)), (1.2, (80, -10, -12)), (1.6, (54, 0, -20))],
                                                                  "body": [(0, (0, 0, 4)), (0.4, (0, 8, 0)), (0.8, (0, 0, -4)), (1.2, (0, -8, 0)), (1.6, (0, 0, 4))], "head": [(0, (0, 0, -5)), (0.4, (4, 0, 0)), (0.8, (0, 0, 5)), (1.2, (4, 0, 0)), (1.6, (0, 0, -5))],
                                                                  "right_leg": [(0, (12, 0, 0)), (0.4, REST), (0.8, (-8, 0, 0)), (1.6, (12, 0, 0))], "left_leg": [(0, (-8, 0, 0)), (0.4, REST), (0.8, (12, 0, 0)), (1.6, (-8, 0, 0))]}),
    "canta": ("sings with a microphone in the hand", 3, False, {"right_arm": [(0, (112, 34, 0)), (1.5, (116, 34, 0)), (3, (112, 34, 0))], "left_arm": [(0, (20, 0, -20)), (0.8, (62, 0, -40)), (1.6, (40, 0, -22)), (2.4, (80, 0, -30)), (3, (20, 0, -20))], "head": [(0, (8, 0, 0)), (1, (14, 6, 0)), (2, (10, -6, 0)), (3, (8, 0, 0))]}),
    "chitarra": ("plays the guitar", 1.2, False, {"right_arm": wave(1.2, 0.2, (44, 38, 0), (52, 30, 0)), "left_arm": [(0, (62, 14, -10)), (0.6, (66, 20, -10)), (1.2, (62, 14, -10))], "head": [(0, (-12, 14, 0)), (0.6, (-8, 8, 0)), (1.2, (-12, 14, 0))]}),
    "accarezza": ("bends down to stroke an animal", 1.8, False, both(bend((0, 46), (0.9, 50), (1.8, 46)), {"right_arm": [(0, (66, 0, 0)), (0.6, (46, 10, 0)), (1.2, (60, 18, 0)), (1.8, (66, 0, 0))], "left_arm": [(0, (24, -10, 0))], "head": [(0, (-6, 0, 0)), (0.9, (-10, 6, 0)), (1.8, (-6, 0, 0))]})),
    "alza_la_mano": ("puts a hand up to say something", 2.2, True, {"right_arm": [(0, REST), (0.35, (172, 0, 6)), (0.9, (168, 0, 10)), (1.4, (174, 0, 4)), (2.2, REST)], "head": [(0, REST), (0.4, (6, 0, 0)), (1.6, (6, 0, 0)), (2.2, REST)]}),
})

# the habits one keeps also when walking; the others wait until one stands still
WALKING = ("palleggia", "difende", "presa", "canta", "chitarra", "cerchio_luce", "spazza", "mangia", "chiacchiera", "mani_dietro", "applaude", "in_spalla", "sventola", "telefono", "tromba", "clarinetto", "grancassa", "porta", "asta_destra", "asta_sinistra", "cero", "stendardo", "tamburo", "spinge", "trombone", "agita", "flicorno")
# the habits that leave the hands free to talk
FREE = ("mani_dietro", "braccia_conserte", "ginocchia")


def figure():
    return {"size": (W, H), "bones": BONES, "boxes": BOXES, "clips": {name: (length, keys) for name, (_, length, _, keys) in GESTI.items()}, "once": {name for name, g in GESTI.items() if g[2]}}


MESH_DOC = """The body of the citizens as the Blockbench MCP exports it from art/blockbench/personaggi/cittadino.bbmodel: the player's parts with
their names, and what one citizen has and another has not. Written by tools/gen_cittadino.py: change it there."""
CLIPS_DOC = """The gestures of the citizens as they are in art/blockbench/personaggi/cittadino.bbmodel: a clip each, on the player's shape.
Written by tools/gen_cittadino.py: change them there."""


def enum():
    """The gestures for the server: their names, how long they last, how they are done."""
    def how(name, once):
        return "Come.ONCE" if once else "Come.WALKING" if name in WALKING and name not in FREE else "Come.FREE_WALKING" if name in WALKING else "Come.FREE" if name in FREE else "Come.STILL"
    rows = ["\t/** %s */\n\t%s(%d, %s)" % (what[0].upper() + what[1:] + ("" if what.endswith("?") else "."), name.upper(), round(length * 20), how(name, once)) for name, (what, length, once, _) in GESTI.items()]
    return '''package it.trapanimafia.residents.model;

/**
 * What a citizen does with the hands and the head: done once, or kept up until told otherwise. The clips are in the client
 * (GestiClips), from the Blockbench project of the citizen; written by tools/gen_cittadino.py: change them there.
 */
public enum Gesto {
%s;

	/** How a gesture is done. */
	private enum Come {
		/** Once, and it is over. */
		ONCE,
		/** Kept up, standing still or sitting. */
		STILL,
		/** Kept up, walking too. */
		WALKING,
		/** Kept up standing still, and the hands leave it to talk. */
		FREE,
		/** Kept up walking too, and the hands leave it to talk. */
		FREE_WALKING
	}

	private static final Gesto[] ALL = values();

	private final int ticks;
	private final Come how;

	Gesto(int ticks, Come how) {
		this.ticks = ticks;
		this.how = how;
	}

	/** How long it lasts, or how long one round of it does, in ticks. */
	public int ticks() {
		return ticks;
	}

	/** Whether it is done once and is over, and not kept up. */
	public boolean once() {
		return how == Come.ONCE;
	}

	/** Whether one keeps it up walking too. */
	public boolean walking() {
		return how == Come.WALKING || how == Come.FREE_WALKING;
	}

	/** Whether the hands leave it when one has something to say. */
	public boolean free() {
		return how == Come.FREE || how == Come.FREE_WALKING;
	}

	/** The gesture with that number, or null. */
	public static Gesto byNumber(int number) {
		return number < 0 || number >= ALL.length ? null : ALL[number];
	}
}
''' % ",\n".join(rows)


def clip_map():
    """The clips by gesture, for the model."""
    return ("\t/** The clip of a gesture. */\n\tpublic static AnimationDefinition of(Gesto gesture) {\n\t\treturn switch (gesture) {\n"
            + "\n".join("\t\t\tcase %s -> GESTO_%s;" % (name.upper(), name.upper()) for name in GESTI) + "\n\t\t};\n\t}\n")


if __name__ == "__main__":
    mcp = Mcp()
    try:
        skin = Image.open(SKIN).convert("RGBA")
        body = figure()
        code = entita_bb.build(mcp, "personaggi", "cittadino", body, [("cittadino", skin)], "CittadinoModel")
        with open(MESH, "w", encoding="utf-8", newline="\n") as f:
            f.write(entita_bb.shape("it.trapanimafia.residents.client", "CittadinoMesh", MESH_DOC, entita_bb.geometry("create", code)))
        java = entita_bb.java("it.trapanimafia.residents.client", "GestiClips", CLIPS_DOC, entita_bb.clips("GESTO", body) + "\n" + clip_map(), layers=False)
        with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
            f.write(java.replace("\nimport net.minecraft", "\nimport it.trapanimafia.residents.model.Gesto;\nimport net.minecraft", 1))
        with open(ENUM, "w", encoding="utf-8", newline="\n") as f:
            f.write(enum())
        print(len(GESTI), "gestures:", JAVA)
        if len(sys.argv) > 1:
            names = [n for n in sys.argv[2:] if n in GESTI] or list(GESTI)
            entita_bb.sheet(mcp, sys.argv[1], [("personaggi/cittadino", n, round(GESTI[n][1] * t, 2), v) for n in names for t, v in ((0.35, "three-quarter"), (0.6, "left"))], size=260, cols=12)
    finally:
        mcp.close()
