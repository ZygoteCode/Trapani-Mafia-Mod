#!/usr/bin/env python3
"""
What the citizens of Trapani look like (docs/studi/NAPULICRAFT_ANALISI.md, NC-32: faces and builds by the thousand): the layers of faces, hair,
beards, clothes and uniforms drawn by tools/sarto.py, and the tables from which the game puts each person together, always the same for
the same person.

    python -P -E tools/gen_aspetti.py                  the layers (textures/entity/cittadino/strati), Guardaroba.java, Abito.java, the figure of the project
    python -P -E tools/gen_aspetti.py out.png [n...]   and a sheet of people met by chance, or of the uniforms named

A uniform is a generic colour scheme, without badges nor arms of anybody. A person at work wears the clothes of the job, at the beach a
bathing suit, at home and in the street their own; in summer sleeves are short, in winter come coats and scarves.
"""
import glob
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from sarto import (A, B, FACES, HAIR, SHADE, SIDES, SKIN, WALLS, Layer, beards, bottoms, buttons, cloth, collar, corpo, dye, extras, faces, flat, hairs, hexc, jackets, marks, over,  # noqa: E402
                   shoes, sleeves, tops, where)

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RESIDENTS = os.path.join(ROOT, "src", "features", "residents")
OUT = os.path.join(RESIDENTS, "client", "resources", "assets", "trapani_mafia", "textures", "entity", "cittadino", "strati")
MODEL = os.path.join(RESIDENTS, "main", "java", "it", "trapanimafia", "residents", "model")
ART = os.path.join(ROOT, "art", "blockbench", "textures")

WHITE, BLACK, NAVY, GOLD, SILVER = (236, 235, 230), (34, 34, 38), (32, 40, 70), (212, 172, 72), (196, 198, 202)


def dyed(c, seed=0):
    """Cloth of one colour for good."""
    c = hexc(c) if isinstance(c, str) else c
    light = cloth(A, seed)
    return lambda side, i, j, w, h: tuple(v * light(side, i, j, w, h)[1] for v in c)


def down_to(row, paint, top=True):
    return lambda side, i, j, w, h: (paint(side, i, j, w, h) if top else None) if side == "up" else paint(side, i, j, w, h) if side != "down" and j < row else None


def from_row(row, paint):
    return lambda side, i, j, w, h: paint(side, i, j, w, h) if side == "down" or side != "up" and j >= row else None


def apron(l, paint, top=2, long=8, bib=True):
    """An apron: the bib, the band round the waist, what hangs before the legs."""
    l.part("body", where(lambda side, i, j, w, h: side == "front" and (j >= 7 or bib and j >= top and 0 < i < 7) or side in ("right", "left", "back") and j == 8, paint))
    l.part("gonna", where(lambda side, i, j, w, h: side == "front" and j < long, paint))
    return l


def trousers(l, paint, shoe=BLACK, stripe=None, boots=10):
    l.both("right_leg", down_to(12, paint))
    if stripe:
        l.both("right_leg", where(lambda side, i, j, w, h: side == "right" and i in ((1, 2) if len(stripe) == 4 else (2,)) and j < 11, flat(stripe[:3])))
    l.both("right_leg", from_row(boots, dyed(shoe, 3)))
    return l


def shirt(l, paint, length=12, tie=None, button=None):
    l.part("body", paint)
    sleeves(l, paint, length)
    collar(l, tuple(min(255, v * 1.1) for v in paint("front", 3, 3, 8, 12)))
    if tie:
        l.rows("body", "front", 3, 0, ["tT", "tT", "tT", "tT", "tT", "tT", " T"], {"t": tie, "T": tuple(v * 0.8 for v in tie)})
    elif button:
        buttons(l, button)
    return l


def uniform_jacket(l, paint, button=SILVER, belt=None, gloves=None, lapels=True):
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and j < 2 and i in (3, 4) else paint(side, i, j, w, h))
    sleeves(l, paint, 12, "right_sleeve")
    if lapels:
        l.rows("jacket", "front", 2, 0, ["L  L", " LL "], {"L": tuple(v * 0.75 for v in paint("front", 3, 3, 8, 12))})
    buttons(l, button, "jacket", 4, 3, 2)
    if belt:
        l.part("jacket", where(lambda side, i, j, w, h: side in WALLS and j == 9, flat(belt)))
    if gloves:
        l.both("right_arm", from_row(10, flat(gloves)))
    return l


def epaulettes(l, c, part="right_arm"):
    l.both(part, where(lambda side, i, j, w, h: side == "up" and j in (1, 2) or side == "right" and j == 0, flat(c)))


def holster(l, leather, snap, velcro=None):
    """What hangs at the right hip of who keeps order (phase 29 [AR-37]): a loop on the belt, a flap that is shut, a snap or a strip of velcro. It is a part of the clothes, and nobody ever opens it."""
    skin = dyed(leather, 9)

    def paint(side, i, j, w, h):
        if j == 0 and side not in ("up", "down"):  # the loop
            return tuple(v * 0.8 for v in skin(side, i, j, w, h)) if side in ("front", "back") or i == 1 else None
        if side == "down":
            return tuple(v * 0.7 for v in skin(side, i, j, w, h))
        if side == "right" and j == 3 and i == 1:
            return snap
        if j in (1, 2, 3) and side != "up":  # the flap, a little lighter, its edge stitched
            if velcro and j == 2 and side == "right":
                return velcro
            return tuple(min(255, v * (1.42 if j == 1 else 1.26 if j == 2 else 0.86)) for v in skin(side, i, j, w, h))
        if j == 5 and side == "right" and i == 0:
            return None  # it narrows down
        return skin(side, i, j, w, h)
    l.part("fondina", paint)
    return l


def uniforms():
    """name: (layers for the hot, the mild and the cold days, what stays of one's own clothes, the parts of the body it needs)"""
    out, red, blue = {}, (168, 34, 40), (166, 194, 222)

    def add(name, *layers, keeps="", parts=(), cold=()):
        out[name] = (layers, tuple(cold), keeps, tuple(parts))

    l = trousers(shirt(Layer("divisa_polizia"), dyed(blue, 1), 5, button=WHITE), dyed(NAVY, 4), stripe=(112, 146, 196))
    epaulettes(l, NAVY)
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j == 10, flat(WHITE)))
    holster(l, (44, 43, 48), (150, 152, 156), velcro=(92, 92, 98))
    add("polizia", l, parts=("fondina",), cold=[uniform_jacket(Layer("divisa_polizia_giacca"), dyed(NAVY, 2), belt=WHITE)])
    dark = (30, 30, 40)
    l = trousers(shirt(Layer("divisa_carabinieri"), dyed((178, 200, 224), 2), 5, button=WHITE), dyed(dark, 5), stripe=(*red, 0))
    epaulettes(l, dark)
    c = uniform_jacket(Layer("divisa_carabinieri_giacca"), dyed(dark, 3))
    c.rows("jacket", "front", 2, 0, ["r  r"], {"r": red})
    c.part("jacket", where(lambda side, i, j, w, h: side in ("front", "back") and i == 1 + j * 6 // 11, flat(WHITE)))
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j == 10, flat((34, 33, 38))))
    holster(l, (40, 38, 42), SILVER)
    add("carabinieri", l, parts=("fondina",), cold=[c])
    l = trousers(shirt(Layer("divisa_maresciallo"), dyed(WHITE, 2), 12, tie=BLACK), dyed(dark, 5), stripe=(*red, 0))
    c = uniform_jacket(Layer("divisa_maresciallo_giacca"), dyed(dark, 3))
    c.rows("jacket", "front", 5, 3, ["rgb", "wyr"[::-1]], {"r": red, "g": (70, 130, 80), "b": (70, 100, 170), "w": WHITE, "y": GOLD})
    epaulettes(c, SILVER, "right_sleeve")
    add("maresciallo", l, c)
    l = trousers(shirt(Layer("divisa_vigile"), dyed(WHITE, 3), 5, button=NAVY), dyed(NAVY, 2), stripe=(128, 168, 214))
    epaulettes(l, NAVY)
    l.both("right_arm", from_row(10, flat((246, 246, 244))))
    add("vigile", l, cold=[uniform_jacket(Layer("divisa_vigile_giacca"), dyed(NAVY, 6), belt=WHITE, gloves=(246, 246, 244))])
    l = trousers(shirt(Layer("divisa_finanza"), dyed((186, 188, 178), 2), 5, button=WHITE), dyed((86, 96, 82), 4), stripe=(206, 176, 70))
    epaulettes(l, (86, 96, 82))
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j == 10, flat((62, 48, 36))))
    holster(l, (84, 60, 40), GOLD)
    add("finanza", l, parts=("fondina",), cold=[uniform_jacket(Layer("divisa_finanza_giacca"), dyed((86, 96, 82), 2), GOLD)])
    l = trousers(shirt(Layer("divisa_guardia_costiera"), dyed(WHITE, 8), 5, button=WHITE), dyed((32, 38, 60), 6))
    epaulettes(l, (32, 38, 60))
    add("guardia_costiera", l, cold=[uniform_jacket(Layer("divisa_guardia_costiera_giacca"), dyed((32, 38, 60), 3), GOLD)])

    # who stands at the door of a bank (phase 29 [AR-41]): grey, with the coral of an institute that does not exist
    steel, coral = (104, 118, 130), (214, 92, 74)
    l = trousers(shirt(Layer("divisa_guardia_giurata"), dyed((208, 213, 216), 3), 5, button=WHITE), dyed(steel, 5), stripe=coral)
    epaulettes(l, coral)
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j == 10, flat((52, 47, 45))))
    l.rows("body", "front", 5, 3, ["oo"], {"o": coral})
    holster(l, (56, 50, 47), SILVER)
    add("guardia_giurata", l, parts=("fondina",), cold=[uniform_jacket(Layer("divisa_guardia_giurata_giacca"), dyed(steel, 3), belt=(52, 47, 45))])

    def coat(name, mark, cloth=WHITE, lapel=(206, 206, 202)):
        l = Layer(name)
        white = dyed(cloth, 3)
        l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and i in (3, 4) else white(side, i, j, w, h))
        sleeves(l, white, 12, "right_sleeve")
        l.part("gonna", where(lambda side, i, j, w, h: side != "down" and j < 6 and not (side == "front" and i in (3, 4)), white))
        l.rows("jacket", "front", 1, 0, ["L    L", " L  L "], {"L": lapel})
        mark(l)
        return l
    add("medico", coat("divisa_medico", lambda l: l.rows("jacket", "front", 2, 0, ["k  k", "k  k", " kk ", "  k ", "  s "], {"k": (52, 56, 64), "s": SILVER})), keeps="sopra sotto scarpe", parts=("gonna",))
    add("farmacista", coat("divisa_farmacista", lambda l: l.rows("jacket", "front", 5, 2, [" g ", "ggg", " g "], {"g": (40, 150, 84)})), keeps="sopra sotto scarpe", parts=("gonna",))
    # the shop coat of who keeps a register: a pencil and a folding rule in the pocket (phase 29 [AR-12])
    add("armiere", coat("divisa_armiere", lambda l: l.rows("jacket", "front", 5, 2, ["pr ", "ddd", "ddd"], {"p": (222, 170, 60), "r": (236, 226, 196), "d": (88, 94, 92)}), (118, 126, 122), (92, 98, 96)), keeps="sopra sotto scarpe", parts=("gonna",))
    scrubs = dyed((122, 184, 204), 4)
    l = trousers(Layer("divisa_infermiere"), scrubs, (238, 238, 234))
    l.part("body", scrubs)
    sleeves(l, scrubs, 5)
    l.rows("body", "front", 2, 0, ["dssd", " dd "], {"s": (SKIN, 0.96), "d": (92, 156, 178)})
    l.rows("body", "front", 5, 7, ["ddd"], {"d": (92, 156, 178)})
    add("infermiere", l)

    black = dyed((38, 38, 44), 5)
    l = Layer("divisa_prete")
    l.part("body", black)
    sleeves(l, black, 12)
    l.part("gonna", where(lambda side, i, j, w, h: side != "down", black))
    l.both("right_leg", from_row(0, black))
    l.rows("body", "front", 3, 0, ["ww"], {"w": WHITE})
    l.rows("body", "front", 4, 2, ["o", " ", "o", " ", "o", " ", "o", " ", "o"], {"o": (74, 74, 82)})
    l.rows("gonna", "front", 4, 1, ["o", " ", "o", " ", "o", " ", "o"], {"o": (74, 74, 82)})
    add("prete", l, parts=("gonna",))
    # the clothes of the great days (phase 23): the bride, the groom, the children of the first communion in their plain white habit
    ivory, lace = dyed((246, 242, 232), 3), (232, 224, 208)
    l = Layer("divisa_sposa")
    l.part("body", ivory)
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j < 3 and (i + j) % 2 == 0 or side in WALLS and j == 8, flat(lace)))
    sleeves(l, lambda side, i, j, w, h: (222, 212, 194) if side in WALLS and (i + j) % 2 == 0 and j % 3 else ivory(side, i, j, w, h), 9)
    l.part("gonna", where(lambda side, i, j, w, h: side != "down", lambda side, i, j, w, h: lace if (i * 3 + j) % 7 == 0 or j in (7, 8) and i % 2 else ivory(side, i, j, w, h)))
    l.both("right_leg", from_row(0, ivory))
    l.both("right_leg", from_row(11, flat((224, 216, 200))))
    add("sposa", l, parts=("gonna",))
    navy = dyed((36, 44, 74), 4)
    l = trousers(shirt(Layer("divisa_sposo"), dyed(WHITE, 2), 12, tie=(196, 202, 212)), navy, (24, 22, 26))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and (i in (3, 4) and j < 8 or j < 5 and i in (2, 5)) else navy(side, i, j, w, h))
    sleeves(l, navy, 10, "right_sleeve")
    l.rows("jacket", "front", 5, 2, ["wg"], {"w": WHITE, "g": (96, 142, 84)})  # the flower in the buttonhole
    add("sposo", l)
    l = Layer("divisa_comunicando")
    plain_white = dyed((240, 240, 236), 2)
    l.part("body", plain_white)
    sleeves(l, plain_white, 12)
    l.part("gonna", where(lambda side, i, j, w, h: side != "down", plain_white))
    l.both("right_leg", from_row(0, plain_white))
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j == 8, flat((206, 176, 104))))  # the cord round the waist
    l.rows("gonna", "front", 5, 0, ["c", "c", "c"], {"c": (206, 176, 104)})
    add("comunicando", l, parts=("gonna",))
    # who lives in a community (phase 23 [CC-27, CC-28]): a brown habit with its pale scapular, a grey dress with a white collar; no sign of any of them
    brown, cream = dyed((98, 70, 50), 5), dyed((228, 218, 196), 3)
    l = Layer("divisa_frate")
    l.part("body", brown)
    sleeves(l, brown, 12)
    l.part("gonna", where(lambda side, i, j, w, h: side != "down", brown))
    l.both("right_leg", from_row(0, brown))
    l.both("right_leg", from_row(11, flat((78, 52, 34))))
    l.part("body", where(lambda side, i, j, w, h: side in ("front", "back") and 2 <= i <= 5, cream))
    l.part("gonna", where(lambda side, i, j, w, h: side in ("front", "back") and 2 <= i <= 5 and j < 9, cream))
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j == 8, flat((60, 42, 30))))
    l.rows("gonna", "front", 6, 0, ["c", "c", "c", "c"], {"c": (60, 42, 30)})
    add("frate", l, parts=("gonna",))
    grey = dyed((124, 130, 140), 4)
    l = Layer("divisa_suora")
    l.part("body", grey)
    sleeves(l, grey, 12)
    l.part("gonna", where(lambda side, i, j, w, h: side != "down", grey))
    l.both("right_leg", from_row(0, grey))
    l.both("right_leg", from_row(10, flat((46, 46, 52))))
    l.rows("body", "front", 2, 0, ["wwww", " ww "], {"w": WHITE})
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j == 8, flat((92, 98, 108))))
    add("suora", l, parts=("gonna",))
    # a group of boys and girls who go for walks (CC-21): a green shirt, a scarf of colours that are nobody's
    leaf = dyed((86, 122, 82), 3)
    l = trousers(shirt(Layer("divisa_gruppo"), leaf, 5), dyed((70, 76, 96), 2), (110, 78, 52))
    l.part("body", where(lambda side, i, j, w, h: side in ("front", "back") and j < (4 if side == "front" else 5) and abs(i - 3.5) > (j - 0.5 if side == "front" else -1) and (side == "front" or abs(i - 3.5) < 4.5 - j), flat((226, 122, 48))))
    l.rows("body", "front", 3, 3, ["yy", "oo", "oo"], {"y": (238, 206, 92), "o": (226, 122, 48)})
    l.both("right_leg", where(lambda side, i, j, w, h: side in WALLS and j in (5, 6), lambda side, i, j, w, h: tuple(v * 0.92 for v in SKIN) if False else (214, 206, 188)))
    add("gruppo", l)
    l = Layer("divisa_toga")
    l.part("body", black)
    l.part("jacket", where(lambda side, i, j, w, h: side != "down" and not (side == "front" and i in (3, 4) and j < 4), black))
    sleeves(l, black, 10, "right_sleeve")
    l.part("gonna", where(lambda side, i, j, w, h: side != "down" and j < 10, black))
    l.rows("body", "front", 3, 0, ["ww", "wv", "ww", "vw"], {"w": WHITE, "v": (212, 212, 208)})
    epaulettes(l, GOLD, "right_sleeve")
    trousers(l, dyed(BLACK, 1))
    add("toga", l, parts=("gonna",))

    oil, navy = dyed((226, 172, 46), 4), dyed((44, 60, 98), 3)
    l = Layer("divisa_pescatore")
    l.part("body", lambda side, i, j, w, h: (WHITE if side in WALLS and j % 3 == 1 else navy(side, i, j, w, h)))
    sleeves(l, lambda side, i, j, w, h: WHITE if side in WALLS and j % 3 == 1 else navy(side, i, j, w, h), 12)
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j >= 6 or side == "front" and j >= 3 and 1 < i < 6 or side in ("front", "back") and i in (2, 5) and j < 6, oil))
    trousers(l, oil, (58, 78, 62), boots=7)
    add("pescatore", l)
    l = Layer("divisa_pescatore_2")
    wool = lambda side, i, j, w, h: tuple(v * (0.84 if side in WALLS and i % 2 else 1.0) for v in navy(side, i, j, w, h))  # noqa: E731
    l.part("body", wool)
    sleeves(l, wool, 12)
    l.rows("body", "front", 2, 0, ["dddd"], {"d": (34, 46, 78)})
    trousers(l, dyed((78, 84, 92), 2), (228, 226, 218), boots=7)
    add("pescatore_2", l)

    ink = dyed((38, 36, 40), 2)
    l = trousers(shirt(Layer("divisa_barista"), dyed(WHITE, 4), 12), ink)
    l.part("body", where(lambda side, i, j, w, h: side != "up" and not (side == "front" and 2 <= i <= 5 and j < 6 - abs(i - 3.5)), ink))
    l.rows("body", "front", 2, 0, ["    ", "kkkk"], {"k": (120, 26, 34)})
    add("barista", apron(l, ink, long=7, bib=False), parts=("gonna",))
    l = Layer("divisa_cuoco")
    white = dyed(WHITE, 6)
    l.part("body", white)
    sleeves(l, white, 12)
    l.rows("body", "front", 2, 0, ["rrrr", " rr "], {"r": red})
    l.rows("body", "front", 2, 3, ["o  o", "    ", "o  o", "    ", "o  o"], {"o": (60, 60, 66)})
    trousers(l, lambda side, i, j, w, h: (92, 96, 104) if (i + j) % 2 else (178, 180, 182), (40, 40, 44))
    add("cuoco", apron(l, white, long=8, bib=False), parts=("gonna",))
    l = trousers(shirt(Layer("divisa_cameriere"), dyed(WHITE, 4), 10, button=BLACK), ink)
    add("cameriere", apron(l, dyed((112, 34, 46), 3), long=10, bib=False), parts=("gonna",))

    l = Layer("divisa_portuale")
    grey, orange = dyed((112, 118, 128), 2), dyed((240, 122, 34), 3)
    l.part("body", grey)
    sleeves(l, grey, 12)
    trousers(l, dyed((46, 62, 92), 5), (104, 76, 48), boots=9)
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and i in (3, 4) else (224, 226, 220) if side in WALLS and j in (5, 8) else orange(side, i, j, w, h))
    add("portuale", l)
    l = Layer("divisa_pescivendolo")
    lines = lambda side, i, j, w, h: (94, 132, 176) if side in WALLS and i % 2 == 0 else dyed(WHITE, 2)(side, i, j, w, h)  # noqa: E731
    l.part("body", lines)
    sleeves(l, lines, 6)
    trousers(l, dyed((58, 60, 66), 3), (236, 236, 232), boots=7)
    add("pescivendolo", apron(l, dyed((45, 74, 99), 3), long=9), parts=("gonna",))
    l = Layer("divisa_macellaio")
    l.part("body", white)
    sleeves(l, white, 7)
    trousers(l, dyed((92, 96, 104), 3), (232, 232, 228))
    add("macellaio", apron(l, lambda side, i, j, w, h: (126, 44, 52) if i % 3 == 1 else WHITE, long=9), parts=("gonna",))
    l = Layer("divisa_panettiere")
    l.part("body", white)
    sleeves(l, white, 5)
    trousers(l, dyed((222, 220, 212), 3), (226, 224, 218))
    l.part("hat", where(lambda side, i, j, w, h: side == "up" or side in WALLS and j < 2, dyed(WHITE, 1)))
    add("panettiere", apron(l, dyed((214, 206, 190), 5), long=8), parts=("gonna",))
    l = apron(Layer("divisa_fruttivendolo"), dyed((62, 116, 74), 4), long=8)
    l.rows("body", "front", 2, 8, ["pppp"], {"p": (46, 92, 58)})
    add("fruttivendolo", l, keeps="sopra sotto scarpe giacca", parts=("gonna",))

    l = Layer("divisa_meccanico")
    overall = dyed((52, 86, 142), 4)
    oily = lambda side, i, j, w, h: (40, 46, 60) if (7 * i + 5 * j + len(side)) % 31 == 0 else overall(side, i, j, w, h)  # noqa: E731
    l.part("body", oily)
    sleeves(l, oily, 12)
    trousers(l, oily, (52, 44, 40))
    collar(l, (40, 70, 120))
    l.rows("body", "front", 4, 2, ["z"] * 9, {"z": (184, 188, 194)})
    l.rows("body", "front", 5, 3, ["pp", "qq"], {"p": (36, 62, 108), "q": (46, 78, 130)})
    add("meccanico", l)
    l = Layer("divisa_muratore")
    dusty = lambda c, n: (lambda side, i, j, w, h: (214, 210, 200) if (5 * i + 7 * j + len(side) + n) % 17 == 0 else dyed(c, n)(side, i, j, w, h))  # noqa: E731
    l.part("body", dusty((128, 136, 146), 2))
    sleeves(l, dusty((128, 136, 146), 2), 5)
    l.rows("body", "front", 2, 0, ["ssss"], {"s": (SKIN, 0.96)})
    trousers(l, dusty((132, 116, 92), 4), (112, 84, 56), boots=9)
    add("muratore", l)
    l = Layer("divisa_salinaro")
    linen = dyed((238, 234, 222), 5)
    shirt(l, linen, 12, button=(170, 160, 140))
    l.both("right_leg", down_to(8, dyed((186, 168, 132), 3)))
    l.both("right_leg", where(lambda side, i, j, w, h: side in WALLS and j == 8, flat((160, 142, 108))))
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j in (9, 10), flat((150, 48, 44))))
    add("salinaro", l)
    l = Layer("divisa_contadino")  # who works the land: a flannel shirt in squares, the sleeves rolled up, corduroy trousers in the boots
    flannel = lambda side, i, j, w, h: (156, 62, 52) if i % 4 == 1 or j % 4 == 2 else dyed((74, 92, 118), 6)(side, i, j, w, h) if (i // 2 + j // 2) % 2 else dyed((206, 198, 180), 6)(side, i, j, w, h)  # noqa: E731
    shirt(l, flannel, 7, button=(230, 224, 206))
    trousers(l, dyed((108, 86, 62), 4), (66, 48, 34), boots=8)
    add("contadino", l)
    l = trousers(shirt(Layer("divisa_autista"), dyed(blue, 3), 12, tie=NAVY), dyed(NAVY, 2))
    epaulettes(l, NAVY)
    add("autista", l)
    l = Layer("divisa_parrucchiere")
    l.part("body", ink)
    sleeves(l, ink, 5)
    trousers(l, ink, (230, 230, 226))
    l.rows("body", "front", 5, 0, ["o", " ", "o", " ", "o"], {"o": SILVER})
    l.rows("body", "front", 1, 7, ["pc", "pp"], {"p": (58, 56, 62), "c": (206, 160, 90)})
    add("parrucchiere", l)

    band = dyed((36, 60, 124), 3)
    l = trousers(uniform_jacket(Layer("divisa_bandista"), band, GOLD, belt=WHITE, gloves=(246, 246, 244), lapels=False), band, stripe=GOLD)
    l.part("body", band)
    l.rows("jacket", "front", 2, 3, ["o", " ", "o", " ", "o"], {"o": GOLD})
    epaulettes(l, GOLD, "right_sleeve")
    l.rows("jacket", "front", 2, 0, ["gggg"], {"g": GOLD})
    add("bandista", l)
    l = Layer("divisa_spalla")
    tee = dyed((54, 138, 86), 3)
    l.part("body", tee)
    sleeves(l, tee, 5)
    l.rows("body", "front", 1, 3, [" ww   ", "w  ww ", "   w w"], {"w": WHITE})  # two shoulders, one against the other
    l.rows("body", "back", 1, 3, ["wwwwww", " wwww "], {"w": WHITE})
    add("volontario_spalla", l, keeps="sotto scarpe")
    l = Layer("divisa_cooperativa")
    tee, work = dyed((236, 132, 48), 3), dyed((58, 88, 138), 4)
    l.part("body", tee)
    sleeves(l, tee, 5)
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j >= 7 or side in ("front", "back") and i in (2, 5) or side == "front" and j >= 4 and 1 < i < 6, work))
    trousers(l, work, (112, 84, 56), boots=9)
    l.both("right_arm", from_row(10, flat((224, 206, 150))))
    add("volontario_cooperativa", l)
    l = Layer("divisa_protezione")  # the volunteers of the bad days: yellow above and blue below, the grey strips that shine in the lamps, rubber boots; no badge
    high, deep, strip = dyed((226, 216, 58), 3), dyed((38, 62, 116), 4), (206, 210, 214)
    l.part("body", dyed((52, 58, 74), 2))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" else strip if side in WALLS and j in (6, 10) else deep(side, i, j, w, h) if side in WALLS and (j == 11 or j < 1) else (120, 118, 60) if side == "front" and i in (3, 4) and j > 0 and (i + j) % 2 else high(side, i, j, w, h))
    sleeves(l, lambda side, i, j, w, h: strip if side in WALLS and j == 8 else deep(side, i, j, w, h) if side in WALLS and j > 9 else high(side, i, j, w, h), 12, "right_sleeve")
    trousers(l, lambda side, i, j, w, h: strip if side in WALLS and j == 5 else deep(side, i, j, w, h), (44, 84, 58), boots=8)
    add("protezione_civile", l)
    l = Layer("divisa_pompiere")  # the fire brigade at work: dark blue, two strips that shine with yellow edges, gloves and boots; no badge
    navy, glow, edge = dyed((38, 44, 62), 3), (214, 218, 220), (222, 214, 60)
    bands = lambda rows: lambda side, i, j, w, h: glow if side in WALLS and j in rows else edge if side in WALLS and (j - 1 in rows or j + 1 in rows) else navy(side, i, j, w, h)  # noqa: E731
    l.part("body", dyed((52, 58, 74), 2))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" else (150, 154, 160) if side == "front" and i in (3, 4) and j in (1, 4, 10) else bands((7,))(side, i, j, w, h))
    sleeves(l, lambda side, i, j, w, h: (44, 44, 48) if side in WALLS and j > 9 or side == "down" else bands((6,))(side, i, j, w, h), 12, "right_sleeve")
    trousers(l, bands((6,)), (34, 32, 32), boots=9)
    add("pompiere", l)
    # the health service (phase 27): who comes with the ambulance, who looks after the beds, the green of the operating theatre, the pyjamas of who is in a ward, the waistcoat of the volunteers of the hospital,
    # the suit of who flies; no badge. A plaster with its sling and a bandage round the head go over one's own clothes
    l = Layer("divisa_soccorritore")
    hot, night, shine, lime = dyed((228, 98, 34), 3), dyed((38, 46, 68), 4), (206, 212, 214), (210, 226, 62)
    banded = lambda rows, base: lambda side, i, j, w, h: shine if side in WALLS and j in rows else lime if side in WALLS and (j - 1 in rows or j + 1 in rows) else base(side, i, j, w, h)  # noqa: E731
    l.part("body", dyed((60, 66, 82), 2))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" else night(side, i, j, w, h) if side in WALLS and j < 2 else (150, 154, 160) if side == "front" and i in (3, 4) and j in (3, 10) else banded((7,), hot)(side, i, j, w, h))
    sleeves(l, lambda side, i, j, w, h: night(side, i, j, w, h) if side in WALLS and j > 10 else banded((6,), hot)(side, i, j, w, h), 12, "right_sleeve")
    trousers(l, banded((7,), night), (34, 34, 38), boots=9)
    add("soccorritore", l)
    l = Layer("divisa_oss")
    pale = dyed((232, 238, 236), 4)
    trousers(l, pale, (238, 238, 234))
    l.part("body", pale)
    sleeves(l, pale, 5)
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j < 2 or side in ("front", "back") and i in (0, 7), flat((86, 150, 120))))
    l.rows("body", "front", 5, 3, ["bb"], {"b": (86, 150, 120)})
    add("oss", l)
    l = Layer("divisa_sala")
    green = dyed((74, 140, 120), 4)
    trousers(l, green, (120, 172, 156))
    l.part("body", green)
    sleeves(l, green, 5)
    l.rows("body", "front", 2, 0, ["dssd", " dd "], {"s": (SKIN, 0.96), "d": (56, 112, 96)})
    add("sala_operatoria", l)
    l = Layer("divisa_pigiama")
    stripes = lambda side, i, j, w, h: tuple(v * (0.86 if side in WALLS and i % 2 else 1.0) for v in dyed((176, 204, 226), 2)(side, i, j, w, h))  # noqa: E731
    trousers(l, stripes, (112, 84, 66), boots=11)
    l.part("body", stripes)
    sleeves(l, stripes, 11)
    collar(l, (222, 232, 240))
    buttons(l, WHITE)
    add("degente", l)
    l = Layer("divisa_volontario_ospedale")
    teal = dyed((36, 142, 134), 3)
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and i in (3, 4) else (236, 238, 232) if side == "back" and j == 4 and 0 < i < 7 or side == "front" and j == 3 and i in (5, 6) else teal(side, i, j, w, h))
    add("volontario_ospedale", l, keeps="sopra sotto scarpe")
    l = Layer("divisa_volo")
    red_suit = dyed((198, 52, 40), 3)
    l.part("body", dyed((60, 66, 82), 2))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" else (40, 44, 54) if side == "front" and i in (3, 4) else (40, 44, 54) if side in WALLS and j == 11 else banded((5,), red_suit)(side, i, j, w, h))
    sleeves(l, banded((8,), red_suit), 12, "right_sleeve")
    trousers(l, banded((6,), red_suit), (34, 34, 38), boots=9)
    add("equipaggio_volo", l)
    l = Layer("divisa_gesso")
    chalk = dyed((240, 240, 236), 6)
    l.part("left_sleeve", lambda side, i, j, w, h: chalk(side, i, j, w, h) if side == "down" or side != "up" and 5 <= j <= 11 else None)
    l.part("jacket", where(lambda side, i, j, w, h: side in ("front", "back") and abs(i - (6 - j * 0.7 if side == "front" else 1 + j * 0.7)) < 1.1 and j < 9 or side == "front" and j in (8, 9) and i > 3, flat((150, 176, 206))))
    add("ingessato", l, keeps="sopra sotto scarpe giacca extra")
    l = Layer("divisa_fascia")
    l.part("hat", where(lambda side, i, j, w, h: side in WALLS and j in (1, 2), dyed((238, 236, 228), 5)))
    add("fasciato", l, keeps="sopra sotto scarpe giacca extra")
    l = Layer("divisa_pompiere_festa")  # the fire brigade on Santa Barbara's day: a dark blue suit with gold buttons, white shirt, dark tie, white gloves, a thin red stripe; no badge (phase 26 [VF-43])
    suit = dyed((32, 40, 64), 2)
    trousers(shirt(l, dyed(WHITE, 2), 12, tie=(26, 28, 44)), suit, stripe=(150, 34, 40, 0))
    uniform_jacket(l, suit, button=GOLD, gloves=(246, 246, 244))
    l.both("right_sleeve", where(lambda side, i, j, w, h: side in WALLS and j in (8, 9), flat(GOLD)))
    add("pompiere_festa", l)
    # the armed forces as one meets them in town (phase 28 [FA-6]): the clothes of every day in two tones, the suit of the ceremonies with the crimson flames, the blue of who serves by the runways, the white of the sailors, the suit
    # of who flies; the jacket of the civil service. Generic cuts, no badge, no number, no name of anybody
    olive, sand = (102, 108, 78), (160, 150, 110)

    def spotted(seed):
        light = cloth(A, seed)

        def paint(side, i, j, w, h):
            n = (i // 2 * 7 + j // 2 * 13 + "front back right left up down".split().index(side) * 5 + seed) * 2654435761 % 97
            c = sand if n < 40 else olive
            return tuple(v * light(side, i, j, w, h)[1] for v in c)
        return paint
    l = trousers(Layer("divisa_mimetica"), spotted(3), (38, 34, 30), boots=8)
    l.part("body", dyed((96, 100, 76), 2))
    cloth_two = spotted(5)
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" else (70, 72, 52) if side in WALLS and j == 8 else (190, 186, 160) if side == "front" and j == 8 and i in (3, 4) else tuple(v * 0.84 for v in cloth_two(side, i, j, w, h)) if side == "front" and j in (3, 5) and i in (1, 2, 5, 6) else cloth_two(side, i, j, w, h))
    sleeves(l, cloth_two, 12, "right_sleeve")
    add("mimetica", l)
    # the exercise with paint (phase 29 [AR-36, AR-39]): the vest over the clothes of every day, with the band of the other squad on the chest and on the arm; and what is left on who has been caught
    plate, web = dyed((74, 80, 62), 6), (52, 56, 44)

    def vest(l, band):
        def paint(side, i, j, w, h):
            if side == "down" or side == "up" and 2 <= i <= 5 or j > 9 or side in ("right", "left") and (j < 3 or i in (0, w - 1) and j % 2):
                return None
            if side == "front" and j < 2 and i in (2, 3, 4, 5):
                return None
            if side in ("front", "back") and j == 3:
                return band
            if side == "front" and j in (6, 7, 8):  # three pouches with their flaps
                return tuple(v * (1.25 if j == 6 else 0.9 if i in (2, 5) else 1.0) for v in plate(side, i, j, w, h))
            return web if j in (5, 9) else plate(side, i, j, w, h)
        l.part("jacket", paint)
        return l.both("right_sleeve", where(lambda side, i, j, w, h: side in WALLS and j in (3, 4), flat(band)))
    sky, orange = (84, 170, 224), (240, 122, 30)
    add("esercitazione", out["mimetica"][0][0], vest(Layer("divisa_giubbotto_azzurro"), sky))
    add("esercitazione_arancio", out["mimetica"][0][0], vest(Layer("divisa_giubbotto_arancio"), orange))
    splash = Layer("divisa_vernice")
    drops = {"front": {(2, 4), (3, 4), (4, 4), (3, 3), (4, 3), (3, 5), (4, 5), (5, 5), (2, 5), (4, 6), (3, 7), (6, 2), (1, 7), (4, 8), (5, 7)}, "back": {(5, 6), (6, 6), (5, 7)}, "right": {(1, 5), (2, 5), (2, 6)}, "left": set()}
    splash.part("jacket", lambda side, i, j, w, h: tuple(min(255, v * (1.12 if (i + j) % 3 == 0 else 1.0)) for v in orange) if (i, j) in drops.get(side, ()) else None)
    splash.part("right_sleeve", lambda side, i, j, w, h: orange if side in ("front", "right") and (i, j) in {(1, 5), (2, 5), (2, 6), (1, 7)} else None)
    add("esercitazione_macchiata", out["mimetica"][0][0], out["esercitazione"][0][1], splash)
    l = Layer("divisa_bersagliere")  # the suit of the ceremonies: khaki, white shirt, the two crimson flames on the collar, white gloves and belt
    khaki, crimson = dyed((150, 138, 102), 2), (166, 22, 44)
    trousers(shirt(l, dyed(WHITE, 2), 12, tie=(92, 84, 58)), khaki)
    uniform_jacket(l, khaki, button=GOLD, belt=(238, 236, 228), gloves=(246, 246, 244), lapels=False)
    l.rows("jacket", "front", 1, 0, ["r    r", " r  r "], {"r": crimson})
    add("bersagliere", l)
    l = trousers(shirt(Layer("divisa_aviere"), dyed((172, 196, 222), 3), 5, button=WHITE), dyed((44, 58, 92), 4))
    epaulettes(l, (44, 58, 92))
    add("aviere", l, cold=[uniform_jacket(Layer("divisa_aviere_giacca"), dyed((44, 58, 92), 2), GOLD)])
    l = Layer("divisa_marinaio")
    linen, blue_collar = dyed(WHITE, 4), (40, 62, 120)
    trousers(l, linen, (240, 240, 236))
    l.part("body", linen)
    sleeves(l, linen, 12)
    l.part("body", where(lambda side, i, j, w, h: side == "back" and j < 4 or side == "front" and (j == 0 or i in (1, 6) and j < 3 or i in (2, 5) and j == 3 or i in (3, 4) and j == 4), flat(blue_collar)))
    l.both("right_arm", where(lambda side, i, j, w, h: side in WALLS and j == 10, flat(blue_collar)))
    add("marinaio", l)
    l = Layer("divisa_tuta_volo")
    sage = dyed((96, 108, 86), 3)
    l.part("body", dyed((70, 78, 66), 2))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" else (176, 178, 172) if side == "front" and i in (3, 4) and j % 3 == 0 else (72, 82, 66) if side == "front" and i in (3, 4) else (214, 212, 200) if side == "front" and j == 3 and i in (1, 2) else sage(side, i, j, w, h))
    sleeves(l, sage, 12, "right_sleeve")
    trousers(l, lambda side, i, j, w, h: (70, 80, 64) if side == "front" and j in (5, 6) else sage(side, i, j, w, h), (34, 34, 36), boots=9)
    add("tuta_volo", l)
    l = Layer("divisa_servizio_civile")
    azure = dyed((58, 132, 190), 3)
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and i in (3, 4) and j < 2 else (240, 240, 234) if side in WALLS and j == 5 else (244, 202, 60) if side in WALLS and j == 6 else azure(side, i, j, w, h))
    sleeves(l, azure, 9, "right_sleeve")
    add("servizio_civile", l, keeps="sotto scarpe")
    l = Layer("divisa_passo")  # whoever goes round to listen (phase 30 [DD-27…DD-31]): a waistcoat the colour of the sun on the van over one's own clothes, a band of its sea round it, half a sun on the back; no word on it
    sun = dyed((244, 185, 62), 4)

    def waistcoat(side, i, j, w, h):
        if side == "down" or side == "front" and i in (3, 4) and j < 9:
            return None
        if side in WALLS and j in (8, 9):
            return (47, 167, 155) if j == 8 else (31, 127, 124)
        if side == "back" and 2 <= j <= 5 and (i - 3.5) ** 2 + (j - 5.5) ** 2 < 9:
            return (251, 244, 226)
        if side == "back" and j == 6 and 0 < i < 7 or side == "front" and j == 3 and i in (5, 6):
            return (31, 127, 124)
        return sun(side, i, j, w, h)
    l.part("jacket", waistcoat)
    add("passo_accanto", l, keeps="sopra sotto scarpe")
    l = Layer("divisa_forestale")  # the foresters of the Region in the woods: grey-green, the darker shoulders, a belt, boots; no badge (phase 26 [VF-15])
    moss, dark = dyed((92, 104, 82), 4), dyed((62, 74, 58), 3)
    l.part("body", dyed((112, 120, 98), 2))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" else (54, 46, 36) if side in WALLS and j == h - 1 else (190, 180, 120) if side == "front" and j == h - 1 and i in (3, 4) else dark(side, i, j, w, h) if side == "up" or j < 3 or side == "front" and j in (4, 5) and i in (1, 2, 5, 6)
           else moss(side, i, j, w, h))
    sleeves(l, lambda side, i, j, w, h: dark(side, i, j, w, h) if side in WALLS and (j < 3 or j == 11) else moss(side, i, j, w, h), 12, "right_sleeve")
    trousers(l, moss, (44, 36, 30), boots=9)
    add("forestale", l)
    # who teaches at the range, who hunts, who looks after those who hunt (phase 29 [AR-16, AR-25, AR-28]): a red waistcoat with the circles on its back; an olive jacket and the orange vest that one sees from afar; the green of the
    # wardens with a yellow band round the arm. No badge, no name of anybody
    l = Layer("divisa_istruttore_tiro")
    red_vest = dyed((178, 44, 40), 3)

    def waistcoat(side, i, j, w, h):
        if side == "down" or side == "front" and (i in (3, 4) and j < 5 or j < 3 and i in (2, 5)):
            return None
        if side == "back" and 3 <= j <= 8:
            r = math.hypot(i - (w - 1) / 2, (j - 5.5) * 1.1)
            return WHITE if r < 1.0 or 2.0 <= r < 3.0 else (28, 28, 32) if r < 2.0 else red_vest(side, i, j, w, h)
        return (232, 190, 60) if side in WALLS and j == h - 1 else (120, 26, 26) if side == "front" and j in (7, 8) and i in (1, 6) else red_vest(side, i, j, w, h)
    l.part("jacket", waistcoat)
    add("istruttore_tiro", l, keeps="sopra sotto scarpe")
    l = Layer("divisa_cacciatore")
    drab, orange, silver = dyed((96, 98, 66), 5), (244, 122, 28), (226, 230, 228)
    l.part("body", dyed((120, 104, 74), 3))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" else silver if side in WALLS and j in (5, 9) else (250, 214, 60) if side in WALLS and j in (4, 6) and side != "front" and i in (0, w - 1) else (150, 70, 14) if side == "front" and i in (3, 4) and j % 2 == 0
           else tuple(v * (0.93 if (i + j) % 3 else 1) for v in orange))
    sleeves(l, drab, 12, "right_sleeve")
    trousers(l, dyed((112, 94, 64), 5), (58, 42, 28), boots=8)
    add("cacciatore", l)
    l = Layer("divisa_guardia_venatoria")
    green, deep = dyed((74, 98, 66), 3), dyed((48, 66, 46), 2)
    shirt(l, dyed((196, 192, 156), 3), 12, tie=(52, 60, 40))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and i in (3, 4) and j < 4 else (60, 48, 34) if side in WALLS and j == h - 1 else (198, 184, 110) if side == "front" and i == 3 and j in (5, 8) else deep(side, i, j, w, h) if side == "up" or side == "front" and j in (4, 5) and i in (1, 2, 5, 6)
           else green(side, i, j, w, h))
    sleeves(l, green, 12, "right_sleeve")
    l.part("left_sleeve", where(lambda side, i, j, w, h: side in WALLS and 3 <= j <= 5, flat((236, 204, 64))))
    trousers(l, deep, (40, 34, 28), boots=9)
    add("guardia_venatoria", l)
    l = Layer("divisa_giornalista")
    vest = dyed((178, 160, 122), 4)
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and i in (3, 4) else (146, 128, 92) if side == "front" and (j in (3, 7) or j in (4, 5, 8, 9) and i in (0, 2, 5, 7)) else vest(side, i, j, w, h))
    l.rows("jacket", "front", 5, 1, ["www", "wrw"], {"w": WHITE, "r": (60, 90, 160)})
    add("giornalista", l, keeps="sopra sotto scarpe")
    suit = dyed((92, 96, 106), 3)
    l = trousers(shirt(Layer("divisa_avvocato"), dyed(WHITE, 2), 12, tie=(118, 36, 48)), suit, (44, 30, 26))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and (i in (3, 4) or j < 4 and i in (2, 5)) else suit(side, i, j, w, h))
    sleeves(l, suit, 10, "right_sleeve")
    l.rows("jacket", "front", 1, 0, ["L    L", "L    L", " L  L "], {"L": (70, 74, 84)})
    l.rows("jacket", "front", 5, 3, ["ww"], {"w": WHITE})
    add("avvocato", l)

    black = dyed((44, 44, 52), 4)
    l = trousers(shirt(Layer("divisa_abito_scuro"), dyed(WHITE, 3), 12, tie=(34, 34, 40)), black, (28, 26, 28))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and (i in (3, 4) or j < 4 and i in (2, 5)) else black(side, i, j, w, h))
    sleeves(l, black, 10, "right_sleeve")
    l.rows("jacket", "front", 1, 0, ["L    L", "L    L", " L  L "], {"L": (30, 30, 36)})
    add("abito_scuro", l)
    blue = dyed((46, 58, 88), 3)
    l = trousers(shirt(Layer("divisa_sindaco"), dyed((236, 238, 240), 2), 12, tie=(118, 34, 44)), blue, (40, 28, 24))
    l.part("jacket", where(lambda side, i, j, w, h: side != "down" and not (side == "front" and i in (3, 4) and j < 5), blue))
    sleeves(l, blue, 11, "right_sleeve")

    def band(side, i, j, w, h):
        """Green, white and red, from the right shoulder to the left side, the green towards the neck."""
        if side not in ("front", "back"):
            return None
        at = j - (i if side == "front" else w - 1 - i) * 1.25  # one looks at the front from before: the right shoulder is on the left
        return (0, 128, 74) if 0 <= at < 1.2 else (244, 244, 240) if 1.2 <= at < 2.4 else (200, 38, 44) if 2.4 <= at < 3.6 else None
    l.part("jacket", band)
    add("sindaco", l)
    # who carries the vare on Good Friday: a dark grey shirt buttoned to the neck, black trousers; the white shirt and the black gloves of who walks before with a candle
    grey = dyed((62, 64, 70), 4)
    l = trousers(shirt(Layer("divisa_massaro"), grey, 12, button=(150, 152, 156)), dyed((38, 38, 44), 3), (26, 24, 26))
    l.part("jacket", where(lambda side, i, j, w, h: side in ("right", "left") and j == 0 or side == "up" and (i in (0, 1, w - 1, w - 2)), flat((84, 70, 54))))  # the pads of leather on the shoulders
    add("massaro", l)
    l = trousers(shirt(Layer("divisa_processionante"), dyed((40, 40, 48), 3), 12), dyed((36, 36, 42), 3), (24, 22, 24))
    l.rows("body", "front", 2, 0, ["wwww", " ww ", " ww ", " ww "], {"w": WHITE})
    l.part("jacket", where(lambda side, i, j, w, h: side in ("front", "back") and i in (2, 5) and j < 6 or side == "front" and j in (6, 7) and 2 < i < 5, flat((118, 46, 58))))  # the little habit on its ribbon
    l.both("right_arm", from_row(10, flat((240, 239, 234))))
    add("processionante", l)
    l = Layer("divisa_ambulante")
    vest = dyed((240, 238, 232), 2)
    l.part("body", lambda side, i, j, w, h: None if side == "up" or side in ("front", "back") and j < 3 and (i in (0, 1, 6, 7) or j == 0) or side in ("right", "left") and j < 4 else vest(side, i, j, w, h))
    add("ambulante", l, keeps="sotto scarpe")
    l = Layer("divisa_zu_al_fresco")
    l.part("body", lambda side, i, j, w, h: None if side == "up" or side in ("front", "back") and j < 3 and (i in (0, 1, 6, 7) or j == 0) or side in ("right", "left") and j < 4 else vest(side, i, j, w, h))
    l.both("right_leg", down_to(11, lambda side, i, j, w, h: (112, 138, 182) if side in WALLS and i % 2 == 0 else (206, 214, 226)))
    l.both("right_leg", from_row(10, where(lambda side, i, j, w, h: side in ("down", "front") or i > 1, dyed((112, 66, 48), 2))))
    add("zu_al_fresco", l)
    l = Layer("divisa_vestaglia")
    flower = lambda side, i, j: (i * i * 3 + j * 5 + i * j + len(side)) % 13  # noqa: E731
    robe = lambda side, i, j, w, h: (246, 226, 150) if flower(side, i, j) == 0 else (120, 158, 96) if flower(side, i, j) == 6 else dyed((210, 106, 138), 3)(side, i, j, w, h)  # noqa: E731
    l.part("body", robe)
    sleeves(l, robe, 8)
    l.part("gonna", where(lambda side, i, j, w, h: side != "down" and j < 9, robe))
    l.rows("body", "front", 2, 0, ["dssd", " dd ", " dd ", " dd ", " dd ", " dd "], {"s": (SKIN, 0.96), "d": (168, 74, 106)})
    l.part("body", where(lambda side, i, j, w, h: side in WALLS and j == 7, flat((168, 74, 106))))
    l.both("right_leg", from_row(10, where(lambda side, i, j, w, h: side in ("down", "front") or i > 1, dyed((228, 150, 172), 2))))
    rolls = lambda side, i, j, w, h: ((236, 130, 166), (120, 178, 214), (240, 200, 96))[(i // 2 + j // 2) % 3] if (side == "up" or side in WALLS and j < 4) and j % 2 == 0 and i % 8 not in (0, 7) else None  # noqa: E731
    l.part("hat", rolls)
    add("vestaglia", l, parts=("gonna",))
    l = Layer("divisa_scolaro")
    smock = dyed((74, 112, 182), 3)
    l.part("body", smock)
    sleeves(l, smock, 12)
    l.part("gonna", where(lambda side, i, j, w, h: side != "down" and j < 5, smock))
    l.rows("body", "front", 1, 0, ["wwwwww", "ww  ww", "  rr  "], {"w": WHITE, "r": red})
    buttons(l, WHITE, first=4)
    add("scolaro", l, keeps="sotto scarpe", parts=("gonna",))

    # the two teams of a match between towns: broad stripes at home, the dark shirt with a band for the visitors; the shorts, the long socks, the boots
    for side_name, kit_a, kit_b, kit_c, kit_d in (("calciatore_casa", (196, 48, 44), (242, 238, 228), (242, 240, 232), (196, 48, 44)), ("calciatore_ospiti", (38, 74, 134), (240, 200, 72), (30, 46, 84), (240, 200, 72))):
        l = Layer("divisa_" + side_name)
        if side_name.endswith("casa"):
            kit = lambda side, i, j, w, h, a=kit_a, b=kit_b: dyed(a if (i // 2) % 2 == 0 else b, 1)(side, i, j, w, h)  # noqa: E731
        else:
            kit = lambda side, i, j, w, h, a=kit_a, b=kit_b: dyed(b if side in WALLS and j in (4, 5) else a, 1)(side, i, j, w, h)  # noqa: E731
        l.part("body", kit)
        sleeves(l, kit, 5)
        l.rows("body", "front", 3, 0, ["ss"], {"s": (SKIN, 0.96)})
        l.both("right_leg", down_to(4, dyed(kit_c, 2)))
        l.both("right_leg", where(lambda side, i, j, w, h: side in WALLS and 7 <= j < 10, dyed(kit_d, 1)))
        l.both("right_leg", from_row(10, dyed((34, 32, 34), 2)))
        add(side_name, l)

    # who plays (phase 32): the two vests of the court with a number, the white of the tennis, the jacket of the mat with its belt (black for who teaches), the overall of the pump
    for name, vest_, edge, shorts_, number in (("canotta_rossa", (176, 34, 42), (244, 240, 230), (150, 26, 34), (244, 240, 230)), ("canotta_bianca", (240, 238, 230), (34, 62, 118), (34, 62, 118), (34, 62, 118))):
        l = Layer("divisa_" + name)
        l.part("body", lambda side, i, j, w, h, a=vest_, b=edge: None if side == "up" or side in ("front", "back") and j < 2 and i in (0, 7) else dyed(b if side in ("right", "left") and i in (1, 2) else a, 2)(side, i, j, w, h))
        l.rows("body", "front", 3, 0, ["ss"], {"s": (SKIN, 0.96)})
        for side in ("front", "back"):
            l.rows("body", side, 2, 4, ["n nn", "n  n", "n nn", "n n ", "n nn"], {"n": number})
        l.both("right_leg", down_to(6, dyed(shorts_, 3)))
        l.both("right_leg", where(lambda side, i, j, w, h, b=edge: side == "right" and j < 6 and i == 2, flat(edge)))
        l.both("right_leg", where(lambda side, i, j, w, h: side in WALLS and 8 <= j < 10, dyed((240, 240, 236), 1)))
        l.both("right_leg", from_row(10, dyed((222, 222, 218), 2)))
        add(name, l)
    l = Layer("divisa_tennista")
    l.part("body", lambda side, i, j, w, h: (60, 120, 86) if side in WALLS and j == 4 else dyed((246, 246, 240), 1)(side, i, j, w, h))
    sleeves(l, dyed((246, 246, 240), 1), 4)
    l.rows("body", "front", 3, 0, ["ss"], {"s": (SKIN, 0.96)})
    l.both("right_leg", down_to(5, dyed((240, 240, 236), 3)))
    l.both("right_leg", where(lambda side, i, j, w, h: side in WALLS and 8 <= j < 10, dyed((246, 246, 240), 1)))
    l.both("right_leg", from_row(10, dyed((214, 218, 214), 2)))
    add("tennista", l)
    for name, belt in (("judoka", (206, 146, 60)), ("maestro_judo", (30, 30, 34))):
        l = Layer("divisa_" + name)
        cotton = dyed((238, 236, 226), 4)
        l.part("body", cotton)
        l.part("jacket", lambda side, i, j, w, h, b=belt: b if side in WALLS and j in (8, 9) else None if side == "down" else (214, 212, 202) if side == "front" and i == 2 + j // 2 and j < 8 else cotton(side, i, j, w, h))
        l.rows("jacket", "front", 3, 0, ["ss", "ss", " s"], {"s": (SKIN, 0.96)})
        l.rows("jacket", "front", 3, 9, ["bb", "bb"], {"b": belt})
        sleeves(l, cotton, 11)
        l.both("right_leg", down_to(11, dyed((234, 232, 222), 5)))
        add(name, l)
    l = Layer("divisa_benzinaio")
    blue, orange_ = dyed((44, 72, 116), 3), (240, 132, 40)
    l.part("body", lambda side, i, j, w, h: orange_ if side in WALLS and j in (3, 4) else (218, 222, 224) if side in WALLS and j == 5 else blue(side, i, j, w, h))
    sleeves(l, blue, 8)
    trousers(l, blue, (46, 42, 40))
    l.rows("body", "front", 5, 6, ["ww"], {"w": WHITE})
    add("benzinaio", l)

    l = Layer("divisa_turista")
    l.rows("head", "front", 2, 4, ["  c ", "c cc"[::-1]], {"c": (226, 126, 106)})
    l.rows("jacket", "front", 2, 0, ["k", "k", "k", "k", "k"], {"k": (46, 42, 42)})
    l.rows("jacket", "front", 5, 0, ["k", "k", "k", "k", "k"], {"k": (46, 42, 42)})
    add("turista", l, keeps="sopra sotto scarpe extra")
    l = Layer("divisa_mare_uomo")
    l.both("right_leg", down_to(5, cloth(A, 2)))
    l.both("right_leg", where(lambda side, i, j, w, h: side == "right" and j < 5 and i == 2, flat((B, 1.0))))
    l.part("body", where(lambda side, i, j, w, h: side == "down" or side in WALLS and j >= 11, flat((A, 0.9))))
    add("mare_uomo", l)
    l = Layer("divisa_mare_donna")
    suit = cloth(A, 3)
    l.part("body", lambda side, i, j, w, h: None if side == "up" or j < 3 and not (side in ("front", "back") and i in (1, 6)) else (B, SIDES[side]) if side in WALLS and j == 8 else suit(side, i, j, w, h))
    l.part("gonna", where(lambda side, i, j, w, h: side != "down" and j < 4, cloth(B, 4)))
    l.both("right_leg", down_to(1, suit))
    add("mare_donna", l, parts=("gonna",))
    l = Layer("divisa_mare_bimbi")
    l.part("body", cloth(A, 2))
    sleeves(l, cloth(A, 2), 5)
    l.rows("body", "front", 2, 3, ["bbbb", "b  b", "bbbb"], {"b": (B, 1.0)})
    l.both("right_leg", down_to(6, cloth(B, 3)))
    add("mare_bimbi", l)
    return out


# ---------------------------------------------------------------- what the game reads

def letters(text):
    return '"%s"' % text


def wardrobe(garments, heads):
    """Guardaroba.java: every layer there is, for whom and how often."""
    rows = []

    def table(name, what, entries):
        rows.append("\t/** %s */\n\tpublic static final List<Pezzo> %s = List.of(\n%s);\n" % (what, name, ",\n".join(
            "\t\t\tpezzo(%s, %s, %s, %s, %d, %s%s)" % (letters(n), letters(sex), letters(ages), letters(weather), weight, "true" if alone else "false", "".join(", Parte." + p.upper() for p in parts))
            for n, sex, ages, weather, weight, alone, parts in entries)))
    for name, what, entries in heads:
        table(name, what, entries)
    for name, kind, what in (("SOPRA", "sopra", "What one wears above; a dress is the whole thing."), ("SOTTO", "sotto", "Trousers and skirts."), ("SCARPE", "scarpe", "Shoes."), ("GIACCHE", "giacca", "Jackets and coats."),
                             ("EXTRA", "extra", "Glasses, scarves, bags.")):
        table(name, what, [(g.name, g.sex, g.ages, g.weather, g.weight, g.alone, g.parts) for g in garments if g.kind == kind])
    return '''package it.trapanimafia.residents.model;

import java.util.List;
import java.util.Set;

/**
 * Everything the citizens can look like and can wear: the layers of textures/entity/cittadino/strati, for whom they are and how often one
 * sees them. Who has what is decided by {@link Aspetto}. Written by tools/gen_aspetti.py: change it there.
 */
public final class Guardaroba {
	/**
	 * A piece: its layer, for whom (m, f), the ages (c child, t teenager, y young, a adult, e elder), the weather (h hot, m mild, c cold), how often, whether
	 * it is a whole dress, the parts of the body that go with it.
	 */
	public record Pezzo(String nome, String chi, String eta, String tempo, int peso, boolean intero, Set<Parte> parti) {
		public boolean fits(boolean female, char age, char weather) {
			return chi.indexOf(female ? 'f' : 'm') >= 0 && eta.indexOf(age) >= 0 && tempo.indexOf(weather) >= 0;
		}
	}

	private Guardaroba() {
	}

	private static Pezzo pezzo(String name, String who, String ages, String weather, int weight, boolean whole, Parte... parts) {
		return new Pezzo(name, who, ages, weather, weight, whole, Set.of(parts));
	}

''' + "\n".join(rows) + "}\n"


def dress_codes(codes):
    rows = []
    for name, (layers, cold, keeps, parts) in codes.items():
        rows.append("\t%s(\"%s\", \"%s\", \"%s\"%s)" % (name.upper(), " ".join(l.name for l in layers), " ".join(l.name for l in cold), keeps, "".join(", Parte." + p.upper() for p in parts)))
    return '''package it.trapanimafia.residents.model;

import java.util.List;
import java.util.Set;

/**
 * The clothes for an occasion: one's own, those of a job, those for the beach. Generic colours and cuts, no badge of anybody.
 * Written by tools/gen_aspetti.py: change them there.
 */
public enum Abito {
	/** One's own clothes. */
	CIVILE("", "", "sopra sotto scarpe giacca extra"),
%s;

	private static final Abito[] ALL = values();

	/** The layers it is made of, and those that are added on the cold days. */
	private final List<String> layers, cold;
	/** What stays of one's own clothes under it: the kinds of the wardrobe. */
	private final String keeps;
	private final Set<Parte> parts;

	Abito(String layers, String cold, String keeps, Parte... parts) {
		this.layers = layers.isEmpty() ? List.of() : List.of(layers.split(" "));
		this.cold = cold.isEmpty() ? List.of() : List.of(cold.split(" "));
		this.keeps = keeps;
		this.parts = Set.of(parts);
	}

	public List<String> layers() {
		return layers;
	}

	public List<String> cold() {
		return cold;
	}

	public boolean keeps(String kind) {
		return keeps.contains(kind);
	}

	public Set<Parte> parts() {
		return parts;
	}

	public static Abito byNumber(int number) {
		return number < 0 || number >= ALL.length ? CIVILE : ALL[number];
	}
}
''' % ",\n".join(rows)


HAIR_AGES = {  # for whom a head of hair is, and how often
    "corti": ("ctya", 22), "riga": ("ctyae", 16), "indietro": ("yae", 10), "ricci_corti": ("ctya", 14), "rasati": ("tya", 12), "stempiato": ("ae", 18), "corona": ("ae", 10), "riporto": ("e", 6), "medi": ("cty", 9), "ciuffo": ("ty", 14), "afro": ("ty", 3),
    "lunghi": ("ctya", 18), "lunghi_mossi": ("tya", 16), "frangia": ("cty", 9), "caschetto": ("ctyae", 14), "crocchia": ("tyae", 12), "coda": ("ctya", 18), "ricci_lunghi": ("tya", 9), "maschietta": ("yae", 11), "trecce": ("c", 10),
    "cotonati": ("e", 24), "foulard": ("e", 6)}
BEARD_AGES = {"barba_ombra": ("ya", 22), "barba_baffi": ("ae", 14), "barba_baffoni": ("e", 8), "barba_baffetti": ("ae", 4), "barba_piena": ("yae", 14), "barba_pizzetto": ("ya", 8), "barba_basette": ("ya", 4)}


def everything():
    garments = tops() + bottoms() + shoes() + jackets() + extras()
    codes = uniforms()
    hair = hairs()
    layers = [corpo()] + faces() + marks() + beards() + [l for l, _, _ in hair] + [g.layer for g in garments] + [l for c in codes.values() for l in c[0] + c[1]]
    heads = [("VISI", "Eyes, brows and mouths.", [(n, "mf" if who == "c" else who, "c" if who == "c" else "tyae", "hmc", 10, False, ()) for n, who, _ in FACES]),
             ("BARBE", "Beards and moustaches.", [(n, "m", ages, "hmc", weight, False, ()) for n, (ages, weight) in BEARD_AGES.items()]),
             ("CAPELLI", "Hair.", [(l.name, who, HAIR_AGES[l.name[8:]][0], "hmc", HAIR_AGES[l.name[8:]][1], False, parts if parts != ("treccia",) else ("trecce",)) for l, who, parts in hair])]
    return layers, garments, codes, heads


def write(layers, garments, codes, heads):
    os.makedirs(OUT, exist_ok=True)
    names = {l.name for l in layers}
    for old in glob.glob(os.path.join(OUT, "*.png")):
        if os.path.splitext(os.path.basename(old))[0] not in names:
            os.remove(old)
    for l in layers:
        l.img.save(os.path.join(OUT, l.name + ".png"), optimize=True)
    for name, text in (("Guardaroba", wardrobe(garments, heads)), ("Abito", dress_codes(codes))):
        with open(os.path.join(MODEL, name + ".java"), "w", encoding="utf-8", newline="\n") as f:
            f.write(text)
    print(len(layers), "layers,", len(garments), "garments,", len(codes), "dress codes")


# ---------------------------------------------------------------- people met by chance, for the sheets: the game has its own way (Aspetto)

TONES = ["#F0CDB0", "#E8BC98", "#DFAE88", "#D39E76", "#C08A62", "#A8734E", "#8A5A3C", "#6A4330"]
HAIRS = ["#1E1A18", "#33261E", "#4A3526", "#5E4430", "#6E4A2E", "#8A5F3A", "#A97E4E", "#C9A468", "#7A3322", "#8C8884", "#B4B0AC", "#DEDBD6"]
CLOTH = ["#E9E7E0", "#26282E", "#2E3F66", "#4E6F9E", "#8FB2D3", "#6C7A58", "#3E6B52", "#8E3B3A", "#B9564A", "#D98E4A", "#E2C36A", "#8A6A9C", "#C98DA0", "#8C8577", "#C9B48E", "#5E4A3C", "#3F7C86", "#B7BCC2"]
DENIM = ["#3F5E8C", "#2E4468", "#6E8DB4", "#24282F", "#8A8E94"]


def one(rng, index, female, age, weather, code="civile"):
    """A figure for the sheet: (the picture, the parts it shows, its poses)."""
    layers, garments, codes, _ = index
    named = {l.name: l.img for l in layers}

    def pick(entries):
        return rng.choices(entries, [e[1] for e in entries])[0][0]

    def wear(kind):
        fit = [(g, g.weight) for g in garments if g.kind == kind and ("f" if female else "m") in g.sex and age in g.ages and weather in g.weather]
        return pick(fit) if fit else None
    who = "c" if age == "c" else "f" if female else "m"
    put = [named["corpo"], named[rng.choice([n for n, w, _ in FACES if w == who])]]
    if age in "ae":
        put.append(named["rughe_2" if age == "e" else "rughe_1"])
    parts = {"orecchie", rng.choice(["naso", "naso", "naso_grande", "naso_lungo"]) if age != "c" else "naso"}
    if not female and age in "yae" and rng.random() < 0.5:
        put.append(named[pick([(n, w) for n, (a, w) in BEARD_AGES.items() if age in a])])
    options = [(n, w) for n, (a, w) in HAIR_AGES.items() if age in a and any(l.name == "capelli_" + n and ("f" if female else "m") in s for l, s, _ in HAIR_CACHE)]
    style = pick(options)
    put.append(named["capelli_" + style])
    parts |= {"trecce" if p == "treccia" else p for l, _, ps in HAIR_CACHE for p in ps if l.name == "capelli_" + style}
    worn_layers, cold, keeps, needs = codes[code] if code != "civile" else ((), (), "sopra sotto scarpe giacca extra", ())
    parts |= set(needs)
    top = wear("sopra") if "sopra" in keeps else None
    for kind in ("sotto", "scarpe"):
        g = wear(kind)
        if kind in keeps and g and not (kind == "sotto" and top and top.alone):
            put.append((named[g.name], rng.choice(DENIM if "jeans" in g.name else CLOTH if kind == "sotto" else ["#2A2422", "#5A3A26", "#D8D6D0", "#8A8E94", "#8E3B3A"]), rng.choice(CLOTH)))
            parts |= set(g.parts)
    if top:
        put.append((named[top.name], rng.choice(CLOTH), rng.choice(CLOTH)))
        parts |= set(top.parts)
    if "giacca" in keeps and rng.random() < {"h": 0, "m": 0.4, "c": 0.85}[weather]:
        g = wear("giacca")
        if g:
            put.append((named[g.name], rng.choice(CLOTH), rng.choice(CLOTH)))
            parts |= set(g.parts)
    if "extra" in keeps and rng.random() < 0.5:
        g = wear("extra")
        if g:
            put.append((named[g.name], rng.choice(CLOTH), rng.choice(CLOTH)))
            parts |= set(g.parts)
    put += [(l.img, rng.choice(CLOTH), rng.choice(CLOTH)) for l in (*worn_layers, *(cold if weather != "h" else ()))]
    if age in "ae" and rng.random() < (0.12 if female else 0.35):
        parts |= {"pancia", "pancia_giacca"}
    hair = HAIRS[9:] if age == "e" else HAIRS[:8] if not female else HAIRS[:9]
    picture = dye(put, {"skin": rng.choices(TONES, [8, 20, 26, 22, 12, 6, 3, 3])[0], "hair": rng.choice(hair), "eyes": rng.choice(["#3A2818", "#4E3620", "#6A5A30", "#46683E", "#4A6C92"]),
                        "lips": rng.choice(["#B85A56", "#A84848", "#C0343C"]) if female and age != "c" else "#A8685A"})
    return picture, parts


OPTIONAL = ("orecchie", "naso", "naso_grande", "naso_lungo", "chioma", "cotonatura", "crocchia", "coda", "trecce", "pancia", "pancia_giacca", "sciarpa", "cappuccio", "zaino", "borsa", "fondina", "gonna_davanti", "gonna_dietro")


def hidden(parts):
    """The bones of the project that this one has not."""
    return [b for b in OPTIONAL if b not in parts and not (b.startswith("gonna") and "gonna" in parts)]


HAIR_CACHE = []

if __name__ == "__main__":
    index = everything()
    write(*index)
    HAIR_CACHE.extend(hairs())
    # the one the project wears: a man of forty, in the clothes of a day in April
    model, _ = one(random.Random(4), index, False, "a", "m")
    model.save(os.path.join(ART, "cittadino.png"))
    if len(sys.argv) > 1:
        from preview_figure import picture
        rng = random.Random(20261215)
        names = sys.argv[2:]
        crowd = []
        wanted = [(rng.random() < 0.5, "a", w, n) for n in (names if names != ["divise"] else list(index[2])) for w in ("h", "c")] if names else [(k % 2 == 1, "ctyae"[(k // 2) % 5], "hmc"[k // 10 % 3], "civile") for k in range(60)]
        columns = 12
        for k, (female, age, weather, code) in enumerate(wanted):
            if code.startswith(("mare_uomo", "ambulante", "zu_", "prete", "maresciallo")):
                female = False
            elif code in ("mare_donna", "vestaglia"):
                female = True
            skin, parts = one(rng, index, female, "c" if code in ("scolaro", "mare_bimbi") else age, weather, code)
            size = 0.62 if age == "c" or code in ("scolaro", "mare_bimbi") else 0.93 if female else 1.0
            hide = hidden(parts) + (["right_arm_slim"] if female else [])
            crowd.append({"model": "personaggi/cittadino", "texture": skin, "hide": hide, "at": [(k % columns - (columns - 1) / 2) * -1.35, 0, k // columns * 2.6], "yaw": 180 + (k % 3 - 1) * 24, "scale": size})
        rows = (len(wanted) + columns - 1) // columns
        # each row on its own strip, so that nobody stands before anybody
        from PIL import Image
        strips = []
        for r in range(rows):
            line = [dict(c, at=[c["at"][0], 0, 0]) for c in crowd[r * columns:(r + 1) * columns]]
            strips.append(picture(line, (0, 1.5, -12), 0, 2.2, (1680, 330), 13))
        page = Image.new("RGB", (1680, 330 * rows))
        for r, s in enumerate(strips):
            page.paste(s, (0, 330 * r))
        page.save(sys.argv[1])
        print(sys.argv[1])
