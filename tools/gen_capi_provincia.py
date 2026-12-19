#!/usr/bin/env python3
"""
The invented bosses of the seven groups of the province (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 5.2, P-05 ... P-11): the body of the citizens,
clothes of their own drawn with tools/sarto.py, and the thing that gives each of them away (tools/gen_accessori.py).

    python -P -E tools/gen_capi_provincia.py              the pictures (textures/entity/personaggi)
    python -P -E tools/gen_capi_provincia.py out.png      and a sheet with the seven of them, doing what they do

Caricatures of a trade in other people's money, never of a person; their place is never said with the name of a town. No weapons, no holy images.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_aspetti import BLACK, GOLD, NAVY, OPTIONAL, WHITE, dyed, shirt, sleeves, trousers, uniform_jacket  # noqa: E402
from sarto import A, B, HAIR, ROOT, SHADE, SIDES, SKIN, WALLS, Layer, beards, buttons, corpo, dye, faces, flat, hairs, marks, strands, where  # noqa: E402

OUT = os.path.join(ROOT, "src", "features", "personaggi", "main", "resources", "assets", "trapani_mafia", "textures", "entity", "personaggi")
ART = os.path.join(ROOT, "art", "blockbench", "textures")


def base():
    return {l.name: l.img for l in [corpo(), *faces(), *marks(), *beards(), *(h[0] for h in hairs())]}


def nene(l):
    """Mastro Nene' Cazzuola: the good suit, and over it a vest for the works so new that it still has its folds."""
    suit = dyed((72, 76, 86), 3)
    trousers(shirt(l, dyed(WHITE, 2), 12, tie=(154, 34, 44)), suit, (30, 24, 22))
    sleeves(l, suit, 12, "right_sleeve")
    vest = dyed((196, 232, 52), 4)
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and i in (3, 4) else (232, 234, 228) if side in WALLS and j in (5, 8) else (232, 140, 40) if side in ("front", "back") and i in (1, 6) and j < 5 else vest(side, i, j, w, h))
    l.rows("jacket", "front", 5, 2, ["ww"], {"w": WHITE})


def toto(l):
    """Don Toto' Pala: white linen, an orange scarf that flutters also indoors, hair that has met every wind of the coast."""
    linen = dyed((238, 236, 226), 4)
    trousers(shirt(l, dyed((154, 196, 220), 2), 12), linen, (176, 128, 82))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and i in (3, 4) else linen(side, i, j, w, h))
    sleeves(l, linen, 12, "right_sleeve")
    l.rows("jacket", "front", 1, 0, ["L    L", " L  L "], {"L": (210, 206, 192)})
    orange = lambda side, i, j, w, h: (229, 152, 102) if (i + j) % 3 else (204, 122, 72)  # noqa: E731
    l.part("sciarpa", orange)
    l.rows("jacket", "front", 5, 1, ["oo", "oo", "oO", "oo", "Oo", "oo", "o "], {"o": (229, 152, 102), "O": (204, 122, 72)})
    l.rows("jacket", "back", 1, 1, ["oo", "oo", "Oo", "oo", " o"], {"o": (229, 152, 102), "O": (204, 122, 72)})
    wild = strands(5, 1.05, 1)
    l.part("hat", lambda side, i, j, w, h: wild(side, i, j, w, h) if side == "up" and (i * 3 + j) % 5 or side in ("right", "left", "back") and j < (4, 2, 5, 3, 6, 2, 4, 3)[i] or side == "front" and j < (3, 1, 2, 0, 1, 0, 2, 1)[i] else None)
    l.part("cotonatura", lambda side, i, j, w, h: None if side == "down" or (5 * i + 3 * j) % 4 == 0 or side != "up" and (i + j) % 3 == 0 else wild(side, i, j, w, h))


def fofo(l):
    """Capitan Fofo' Stiva: a seaman's coat with too many buttons, the stripes of his sea-green jersey underneath."""
    green = lambda side, i, j, w, h: (26, 188, 156) if side in WALLS and j % 3 == 1 else tuple(v * SIDES[side] for v in (236, 238, 232))  # noqa: E731
    l.part("body", green)
    trousers(l, dyed((46, 52, 66), 3), BLACK, boots=8)
    coat = dyed((34, 46, 78), 5)
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and j < 4 and abs(i - 3.5) < 2.4 - j * 0.5 else coat(side, i, j, w, h))
    sleeves(l, coat, 12, "right_sleeve")
    l.part("gonna", where(lambda side, i, j, w, h: side != "down" and j < 5 and not (side == "front" and i == 4), coat))
    l.rows("jacket", "front", 2, 4, ["o  o", "    ", "o  o", "    ", "o  o"], {"o": GOLD})
    l.both("right_sleeve", where(lambda side, i, j, w, h: side in WALLS and j in (7, 9), flat(GOLD)))


def ninu(l):
    """Zu Ninu Modulo: shirt and waistcoat of the office, garters on the sleeves, ink up to the elbows."""
    white = dyed((232, 232, 224), 2)
    trousers(shirt(l, white, 12), dyed((84, 80, 70), 4), (66, 46, 32))
    olive = dyed((125, 140, 60), 3)
    l.part("body", where(lambda side, i, j, w, h: side != "up" and not (side == "front" and 2 <= i <= 5 and j < 5 - abs(i - 3.5)), olive))
    buttons(l, (70, 78, 34), first=5, step=2)
    l.both("right_sleeve", where(lambda side, i, j, w, h: side in WALLS and j == 4, flat((58, 62, 70))))
    l.both("right_arm", where(lambda side, i, j, w, h: side in WALLS and j == 9 and i % 3 == 1 or side == "front" and (i, j) in ((1, 8), (2, 10)), flat((58, 84, 148))))
    l.rows("body", "front", 5, 6, ["tt", "pp"], {"t": (184, 68, 58), "p": WHITE})
    l.rows("hat", "front", 0, 3, ["kkkkkkkk", "kLLkkLLk", "kkkkkkkk"], {"k": (40, 34, 32), "L": (206, 226, 232)})  # glasses as thick as the files
    for side, x in (("right", 4), ("left", 0)):
        l.rows("hat", side, x, 4, ["kkkk"], {"k": (40, 34, 32)})


def peppi(l):
    """Don Peppi Martelletto: a checked waistcoat and a bow tie, dressed for the last lot."""
    trousers(shirt(l, dyed(WHITE, 5), 12), dyed((52, 44, 52), 3), (32, 24, 24))

    def checks(side, i, j, w, h):
        light = SIDES[side]
        return tuple(v * light for v in ((178, 84, 108) if i % 3 == 0 and j % 3 == 0 else (110, 30, 54) if i % 3 == 0 or j % 3 == 0 else (142, 44, 72)))
    l.part("body", where(lambda side, i, j, w, h: side != "up" and not (side == "front" and 2 <= i <= 5 and j < 5 - abs(i - 3.5)), checks))
    buttons(l, GOLD, first=5, step=2)
    l.rows("body", "front", 2, 0, ["bBBb", " bb "], {"b": (36, 34, 44), "B": (58, 54, 70)})
    l.rows("body", "front", 1, 8, ["gg"], {"g": GOLD})
    l.rows("head", "front", 0, 5, ["h  hh  h", "hh    hh"], {"h": (HAIR, 0.8)})  # moustache with the points up


def melo(l):
    """Compare Melo Sordina: a dark coat buttoned to the chin; he saw nothing, and heard less. The mute of a trumpet hangs at his neck."""
    slate = dyed((93, 109, 126), 4)
    dark = dyed((62, 74, 88), 3)
    l.part("body", dark)
    trousers(l, dyed((48, 52, 60), 2), BLACK)
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" else slate(side, i, j, w, h))
    sleeves(l, slate, 12, "right_sleeve")
    l.part("gonna", where(lambda side, i, j, w, h: side != "down" and j < 9 and not (side == "front" and i == 4 and j > 3), slate))
    l.rows("jacket", "front", 2, 0, ["CCCC", " cc "], {"C": (70, 84, 100), "c": (70, 84, 100)})
    l.rows("jacket", "front", 5, 1, ["o", " ", "o", " ", "o", " ", "o", " ", "o"], {"o": (40, 46, 54)})
    l.rows("jacket", "front", 2, 2, ["s", "s", "g", "G", "G"], {"s": (40, 46, 54), "g": (222, 196, 110), "G": (190, 158, 70)})
    l.rows("head", "front", 2, 6, ["dddd"], {"d": (SKIN, 0.6)})


def vice(l):
    """Zio Vice' Valigia: a raincoat with the pockets full of boarding passes, the tan of somewhere else."""
    navy = dyed((46, 64, 83), 4)
    trousers(shirt(l, dyed((226, 214, 186), 3), 12, tie=(176, 132, 56)), dyed((70, 74, 82), 2), (84, 56, 38))
    l.part("jacket", lambda side, i, j, w, h: None if side == "down" or side == "front" and (i in (3, 4) and j < 7 or j < 3 and i in (2, 5)) else navy(side, i, j, w, h))
    sleeves(l, navy, 12, "right_sleeve")
    l.part("gonna", where(lambda side, i, j, w, h: side != "down" and j < 8 and not (side == "front" and i == 4), navy))
    l.part("jacket", where(lambda side, i, j, w, h: side in WALLS and j == 8, flat((30, 42, 56))))
    l.rows("jacket", "front", 3, 8, ["bb"], {"b": GOLD})
    l.rows("jacket", "front", 0, 4, ["ww", "wr"], {"w": WHITE, "r": (200, 60, 50)})  # the boarding pass
    l.rows("jacket", "back", 1, 2, ["rr  bb", "ry  bw", "      ", "  gg  ", "  gw  "], {"r": (200, 66, 56), "y": (236, 200, 80), "b": (70, 130, 190), "g": (70, 150, 100), "w": WHITE})  # where he says he has been


# name: (its clothes, the colours of the person, the layers of the face and hair, the parts, how broad)
CAPI = {
    "mastro_nene_cazzuola": (nene, dict(skin="#C98F66", hair="#4A3A30", eyes="#3A2818", lips="#9A5C50"), ("viso_2", "rughe_1", "barba_baffoni", "capelli_stempiato"), ("orecchie", "naso_grande", "pancia", "pancia_giacca"), 1.12),
    "don_toto_pala": (toto, dict(skin="#D8A47C", hair="#B08A58", eyes="#4A6C92", lips="#A8685A"), ("viso_5", "rughe_1", "capelli_medi"), ("orecchie", "naso_lungo", "sciarpa", "cotonatura"), 0.94),
    "capitan_fofo_stiva": (fofo, dict(skin="#BC8258", hair="#E2DED6", eyes="#4A6C92", lips="#9A5C50"), ("viso_8", "rughe_2", "barba_piena", "capelli_corti"), ("orecchie", "naso_grande", "gonna", "pancia", "pancia_giacca"), 1.08),
    "zu_ninu_modulo": (ninu, dict(skin="#E0B492", hair="#9A948E", eyes="#4E3620", lips="#A8685A"), ("viso_1", "rughe_2", "capelli_corona"), ("orecchie", "naso_lungo"), 0.95),
    "don_peppi_martelletto": (peppi, dict(skin="#DDA883", hair="#2B2320", eyes="#3A2818", lips="#A05A50"), ("viso_7", "rughe_1", "capelli_indietro"), ("orecchie", "naso", "pancia"), 1.02),
    "compare_melo_sordina": (melo, dict(skin="#D3A07C", hair="#5A5450", eyes="#6C7A80", lips="#8E5C50"), ("viso_6", "rughe_1", "barba_ombra", "capelli_rasati"), ("orecchie", "naso", "gonna"), 1.0),
    "zio_vice_valigia": (vice, dict(skin="#B4784E", hair="#3A2E28", eyes="#46683E", lips="#9A5C50"), ("viso_4", "rughe_1", "barba_baffetti", "capelli_riga"), ("orecchie", "naso_grande", "gonna"), 0.98),
}
# what they hold and how they are seen on the sheet: hand, other hand, head, gesture, seconds
SHEET = {"mastro_nene_cazzuola": ("cazzuola_oro", "forbici_giganti", "elmetto_cantiere", "inchino", 1.2), "don_toto_pala": ("modellino_pala", None, None, "soffia", 1.2), "capitan_fofo_stiva": (None, "baule_aperto", "cappello_capitano", "baule", 0.8),
         "zu_ninu_modulo": ("timbro", "timbro", None, "timbra", 0.2), "don_peppi_martelletto": ("martelletto", None, None, "aggiudicato", 0.35), "compare_melo_sordina": (None, None, "cuffie_antirumore", "silenzio", 1.0),
         "zio_vice_valigia": ("trolley", None, "cappello_viaggio", "guarda_orologio", 0.8)}

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    known, crowd = base(), []
    for name, (clothes, colours, head, parts, breadth) in CAPI.items():
        l = Layer("capo_" + name)
        clothes(l)
        picture = dye([known["corpo"], *(known[h] for h in head), l.img], colours)
        for folder in (OUT, ART):
            picture.save(os.path.join(folder, name + ".png"))
        for pose in (None, SHEET[name][3:]):
            hand, other, worn = SHEET[name][:3]
            f = {"model": "personaggi/cittadino", "texture": picture, "hide": [b for b in OPTIONAL if b not in parts and not (b.startswith("gonna") and "gonna" in parts)], "scale": 0.9375, "hand": hand, "worn": worn,
                 "other": "baule" if other == "baule_aperto" and not pose else other}
            f.update({"poses": [list(pose)]} if pose else {"turn": {"right_arm": [8, 0, 4], "left_arm": [30 if other else 4, 0, -4]}})
            crowd.append(f)
    print(len(CAPI), "bosses of the province")
    if len(sys.argv) > 1:
        from PIL import Image
        from preview_figure import picture as photograph
        strips = []
        for which in (0, 1):
            line = [dict(f, at=[(3 - k) * 1.7, 0, 0], yaw=180 - (0 if which == 0 else 30)) for k, f in enumerate(crowd[which::2])]
            strips.append(photograph(line, (0, 1.25, -14.5), 0, 1.2, (1960, 440), 10))
        page = Image.new("RGB", (1960, 880))
        for k, s in enumerate(strips):
            page.paste(s, (0, 440 * k))
        page.save(sys.argv[1])
        print(sys.argv[1])
