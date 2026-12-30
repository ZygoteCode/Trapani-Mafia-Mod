#!/usr/bin/env python3
"""
What the people of Trapani wear on their heads and hold in their hands (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 5.4, A-03 ... A-28): painted
and put together here box by box, made into projects, checked and exported by the Blockbench MCP (tools/oggetto_bb.py).

    python -P -E tools/gen_accessori.py [name...]      projects (art/blockbench/personaggi), exports, textures of the mod
    python -P -E tools/sync_personaggi.py              then brings the exports into the mod, with the displays of DISPLAY

Hats are painted in pixels of the head, eight across, with the neck at 0 and the crown at 8: the game draws what is worn on the head so that such a
pixel is 1.6 units of the model. What is held stands upright in the model with the grip at about (8, 2.5, 7): while the arm hangs down the game
turns it forward. No badge, no brand, no weapon.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import drawn, hexc, mix, plain, shade  # noqa: E402
from oggetto_bb import Thing  # noqa: E402

ITEMS = os.path.join(ROOT, "src", "features", "personaggi", "main", "resources", "assets", "trapani_mafia", "textures", "item")
MADE = {}


def thing(function):
    MADE[function.__name__] = function
    return function


def hat(name, seed, big=1.0, sheet=64):
    return Thing(name, seed, sheet, 1.6 * big, (8, 1.6, 8))


def disc(radius, colour, rim=None, middle=(0.0, 0.0)):
    """A round of a colour on the sides that are seen from above and below (or from the front, for a disc that stands)."""
    def paint(side, i, j, w, h):
        x, y = i + 0.5 - w / 2 - middle[0], j + 0.5 - h / 2 - middle[1]
        r = math.hypot(x, y)
        if r > radius:
            return None
        return rim if rim and r > radius - 1 else colour(side, i, j, w, h) if callable(colour) else shade(colour, 0.82 if side == "down" else 1.0)
    return paint


def grain(colour, dark, along="j"):
    """Wood: lines along it."""
    c, d = hexc(colour), hexc(dark)
    return lambda side, i, j, w, h: shade(d if (i if along == "j" else j) % 3 == 1 else c, {"up": 1.06, "down": 0.8, "right": 0.93, "left": 0.93}.get(side, 1.0))


GOLD, STEEL, BRASS, LEATHER, PAPER, BLACK = "#E0B548", "#B9C0C6", "#D9A93C", "#7A4E2C", "#F2EDDD", "#26272B"

# ---------------------------------------------------------------- on the head


@thing
def cappello_paglia():
    t = hat("cappello_paglia", 2103)
    straw, dark, band = hexc("#E2C88A"), hexc("#C7A862"), hexc("#7E3B2E")
    weave = lambda side, i, j, w, h: shade(straw if (i + j) % 2 else dark, {"down": 0.78, "right": 0.94, "left": 0.94}.get(side, 1.0))  # noqa: E731
    t.box("tesa", (-7, 6.1, -7), (14, 0.7, 14), lambda side, i, j, w, h: disc(7.3, weave)(side, i, j, w, h) if side in ("up", "down") else (dark if 2 < i < 11 else None))
    t.box("cupola", (-4.5, 6.8, -4.5), (9, 2.6, 9), lambda side, i, j, w, h: band if side not in ("up", "down") and j == h - 1 else weave(side, i, j, w, h), swell=0.2)
    t.box("cima", (-3.5, 9.4, -3.5), (7, 0.8, 7), weave)
    return t


def cap(name, seed, top, band, visor="#1B1C20", button=None, piping=None, big=1.0, crown=10):
    """A peaked cap: the band round the head, the flat crown wider than it, the visor; no badge on it."""
    t = hat(name, seed, big)
    top, band, visor = hexc(top), hexc(band), hexc(visor)
    t.box("fascia", (-4, 5.9, -4), (8, 2, 8), lambda side, i, j, w, h: None if side in ("up", "down") else hexc(button) if button and side in ("right", "left") and (i, j) == (6, 1) else band, swell=0.85)
    half = crown / 2
    t.box("piatto", (-half, 7.9, -half + 0.2), (crown, 1.6, crown), lambda side, i, j, w, h: hexc(piping) if piping and side not in ("up", "down") and j == h - 1 else (shade(top, 1.05 if (i + j) % 5 else 1.0) if side == "up" else shade(top, 0.72 if side == "down" else 0.93)), turn=(-4, 0, 0, (0, 8, 0)))
    t.box("punta", (-half + 1.5, 9.3, -half + 0.6), (crown - 3, 0.8, crown - 3.6), lambda side, i, j, w, h: shade(top, 1.04), turn=(-9, 0, 0, (0, 9, 0)))
    t.box("visiera", (-3.6, 5.5, -6.9), (7.2, 0.5, 2.7), lambda side, i, j, w, h: shade(visor, 1.9) if side == "up" and j == h - 1 and 1 < i < w - 2 else visor, turn=(14, 0, 0, (0, 5.8, -4.4)))
    return t


@thing
def berretto_vigile():
    return cap("berretto_vigile", 2104, "#EDEDE8", "#23324F", button="#C9CCD0")


@thing
def berretto_carabiniere():
    return cap("berretto_carabiniere", 2105, "#23253A", "#1A1B2A", button="#C9CCD0", piping="#A3262A")


@thing
def berretto_polizia():
    return cap("berretto_polizia", 2106, "#2A3658", "#8FB4DA", button="#C9CCD0")


@thing
def berretto_finanza():
    return cap("berretto_finanza", 2107, "#5C6656", "#C9A646", button="#C9CCD0")


@thing
def berretto_marina():
    return cap("berretto_marina", 2161, "#F2F1EC", "#1E2338", button=GOLD)


@thing
def berretto_vvf():
    """The dress cap of the fire brigade (phase 26 [VF-43]): dark blue, a dark red band with a gold line; no badge."""
    return cap("berretto_vvf", 2171, "#1F2740", "#7E1E24", button=GOLD, piping="#C9A646")


@thing
def berretto_guardia():
    """The cap of who stands at the door of a bank (phase 29 [AR-41]): grey, a coral band; the institute does not exist, and it has no badge."""
    return cap("berretto_guardia", 2173, "#68767F", "#D65C4A", button="#C9CCD0")


@thing
def berretto_banda():
    return cap("berretto_banda", 2108, "#26427E", "#D4AC48", button="#F0D890", piping="#D4AC48")


@thing
def cappello_capitano():
    """The captain's cap of Capitan Fofo': two sizes too large for him."""
    t = cap("cappello_capitano", 2109, "#F0F0EA", "#20304E", button=GOLD, big=1.18, crown=11)
    t.box("cordone", (-3.6, 6.1, -5.15), (7.2, 0.7, 0.5), lambda side, i, j, w, h: hexc(GOLD) if i % 2 else hexc("#B98C2E"))
    t.box("ancora", (-1, 7.1, -5.2), (2, 1.6, 0.4), drawn({"o": GOLD}, front=["oo", "oo"], every=GOLD))
    return t


@thing
def elmetto_cantiere():
    """A builder's helmet that has never been scratched."""
    t = hat("elmetto_cantiere", 2110)
    yellow, light, dark = hexc("#F2C230"), hexc("#FFE27A"), hexc("#C99A1E")
    shell = lambda side, i, j, w, h: light if side == "up" and (i, j) in ((2, h - 3), (3, h - 3), (2, h - 4)) or side == "front" and (i, j) == (2, 0) else shade(yellow, {"down": 0.6, "right": 0.92, "left": 0.92, "back": 0.9}.get(side, 1.0))  # noqa: E731
    t.box("calotta", (-4.5, 6, -4.5), (9, 2.6, 9), shell, swell=0.25)
    t.box("cupola", (-3.7, 8.5, -3.7), (7.4, 1.4, 7.4), shell)
    t.box("costa", (-0.8, 8.2, -4.6), (1.6, 2.2, 9.2), plain("#F8D24A"))
    for k, x in enumerate((-2.9, 1.9)):
        t.box("costa_%d" % k, (x, 8.2, -4), (1, 2, 8), plain("#EAB626"))
    t.box("tesa", (-4.9, 5.6, -5), (9.8, 0.6, 10), lambda side, i, j, w, h: shade(dark, 0.7) if side == "down" else dark)
    t.box("visiera", (-3.6, 5.4, -7), (7.2, 0.6, 2.4), plain("#F2C230"), turn=(8, 0, 0, (0, 5.7, -4.8)))
    return t


@thing
def elmo_pompiere():
    """The helmet of the fire brigade: red, the crest, the band that shines, the visor turned up, the cloth down the neck."""
    t = hat("elmo_pompiere", 2170)
    red, light, dark = hexc("#C22A22"), hexc("#E8564A"), hexc("#8E1C18")
    shell = lambda side, i, j, w, h: light if side == "up" and (i, j) in ((2, h - 3), (3, h - 3), (2, h - 4)) else shade(red, {"down": 0.55, "right": 0.93, "left": 0.93, "back": 0.9}.get(side, 1.0))  # noqa: E731
    t.box("calotta", (-4.6, 5.4, -4.6), (9.2, 3.4, 9.2), lambda side, i, j, w, h: None if side == "down" else (226, 230, 232) if side not in ("up", "down") and j == h - 2 else shell(side, i, j, w, h), swell=0.3)
    t.box("cupola", (-3.8, 8.9, -3.8), (7.6, 1.6, 7.6), shell)
    t.box("cresta", (-0.7, 8.6, -4.6), (1.4, 2.6, 9.4), lambda side, i, j, w, h: (214, 178, 70) if side == "up" else dark)
    t.box("tesa", (-5.1, 5.0, -5.1), (10.2, 0.6, 10.4), lambda side, i, j, w, h: shade(dark, 0.7) if side == "down" else dark)
    t.box("visiera", (-4.2, 8.0, -6.0), (8.4, 2.2, 0.5), lambda side, i, j, w, h: (70, 84, 92) if j else (108, 126, 134), turn=(-22, 0, 0, (0, 8, -5)))
    t.box("telo", (-4.4, 2.6, 4.4), (8.8, 2.8, 0.6), lambda side, i, j, w, h: (206, 208, 206) if j == h - 1 else (52, 56, 66))
    return t


@thing
def elmo_maschera():
    """The same helmet with the mask of the bottle on (phase 26 [VF-21]): the hood, the wide glass, the valve before the mouth with its hose that goes down over the shoulder."""
    t = elmo_pompiere.__wrapped__() if hasattr(elmo_pompiere, "__wrapped__") else elmo_pompiere()
    t.name = "elmo_maschera"
    hood, rubber, glass, shine = hexc("#D9CDB0"), hexc("#25272C"), hexc("#3E5663"), hexc("#A9C4D0")
    t.box("cappuccio", (-4.3, -0.4, -4.1), (8.6, 5.6, 8.5), lambda side, i, j, w, h: None if side in ("up", "down", "front") else shade(hood, 0.94 if (i + j) % 3 else 1.0))
    t.box("maschera", (-4.2, -0.2, -5.0), (8.4, 5.6, 1.1), lambda side, i, j, w, h: rubber if side != "front" or j in (0, h - 1) or i in (0, w - 1) else shine if i + j in (4, 5) else glass)
    t.box("valvola", (-1.5, -0.6, -6.2), (3, 2.4, 1.4), lambda side, i, j, w, h: (196, 160, 60) if side == "front" and i == 1 and j == 1 else rubber)
    t.box("tubo", (1.2, -4.4, -5.8), (1.1, 4.6, 1.1), lambda side, i, j, w, h: shade(rubber, 0.8 if j % 2 else 1.3), turn=(0, 0, 24, (1.7, 0, -5.2)))
    return t


@thing
def berretto_lana():
    t = hat("berretto_lana", 2111)
    wool, dark = hexc("#2E4A6E"), hexc("#22385A")
    knit = lambda side, i, j, w, h: shade(wool if i % 2 else dark, {"up": 1.06}.get(side, 1.0))  # noqa: E731
    t.box("calza", (-4, 6.6, -4), (8, 2.6, 8), knit, swell=0.9)
    t.box("risvolto", (-4, 5.6, -4), (8, 1.6, 8), lambda side, i, j, w, h: None if side in ("up", "down") else shade(wool, 1.18 if i % 2 else 0.95), swell=1.25)
    t.box("punta", (-2.5, 9.6, -2.5), (5, 1, 5), knit)
    return t


@thing
def cappello_viaggio():
    """The hat of somebody who is always about to leave."""
    t = hat("cappello_viaggio", 2112)
    felt, band = hexc("#4A5468"), hexc("#1E2634")
    soft = lambda side, i, j, w, h: shade(felt, {"down": 0.7, "right": 0.94, "left": 0.94, "back": 0.92}.get(side, 1.0) * (0.96 if (i + j) % 3 == 0 else 1))  # noqa: E731
    t.box("tesa", (-6, 6.1, -6.4), (12, 0.6, 12.8), lambda side, i, j, w, h: disc(6.6, soft)(side, i, j, w, h) if side in ("up", "down") else (shade(felt, 0.85) if 2 < i < 9 else None))
    t.box("cupola", (-4.2, 6.6, -4.2), (8.4, 2.6, 8.4), lambda side, i, j, w, h: band if side not in ("up", "down") and j == h - 1 else soft(side, i, j, w, h), swell=0.2)
    t.box("piega_destra", (0.9, 9.1, -3.8), (3, 1, 7.6), soft)
    t.box("piega_sinistra", (-3.9, 9.1, -3.8), (3, 1, 7.6), soft)
    t.box("penna", (4.5, 7, -1), (0.5, 2.6, 1), plain("#C0603A"), turn=(12, 0, 0, (4.7, 7, -0.5)))
    return t


def baseball(name, seed, colour, front="#ECEAE2"):
    t = hat(name, seed)
    c = hexc(colour)
    cloth = lambda side, i, j, w, h: hexc(front) if side == "front" and 1 < i < 6 else shade(c, {"up": 1.05, "right": 0.94, "left": 0.94, "back": 0.9}.get(side, 1.0))  # noqa: E731
    t.box("calotta", (-4, 6.2, -4), (8, 2.4, 8), lambda side, i, j, w, h: None if side == "down" else cloth(side, i, j, w, h), swell=0.9)
    t.box("cima", (-3, 8.9, -3), (6, 0.9, 6), plain(colour))
    t.box("bottone", (-0.5, 9.7, -0.5), (1, 0.4, 1), plain(front))
    t.box("visiera", (-3.4, 5.9, -7.9), (6.8, 0.5, 3.8), lambda side, i, j, w, h: None if side in ("up", "down") and j == h - 1 and i in (0, w - 1) else shade(c, 0.7 if side == "down" else 0.95), turn=(7, 0, 0, (0, 6, -4.6)))
    return t


@thing
def cappellino_rosso():
    return baseball("cappellino_rosso", 2113, "#B83A34")


@thing
def cappellino_blu():
    return baseball("cappellino_blu", 2114, "#2F4E86", "#2F4E86")


@thing
def cappellino_arancio():
    """For a drive in a team (phase 29 [AR-27]): everybody is to be seen from the other side of the valley."""
    return baseball("cappellino_arancio", 2994, "#F47A1C", "#F47A1C")


def headset(name, seed, cup, band, pad, big):
    t = hat(name, seed, sheet=32)
    for k, x in enumerate((4.1, -4.1 - big)):
        t.box("padiglione_%d" % k, (x, 2.2, -1.9), (big, 4, 3.6), lambda side, i, j, w, h: shade(hexc(cup), 1.2) if side in ("right", "left") and (i, j) == (1, 1) else shade(hexc(cup), 0.9 if side in ("up", "down") else 1.0))
        t.box("cuscinetto_%d" % k, (x - 0.5 if k == 0 else x + big - 0.1, 2.4, -1.7), (0.6, 3.6, 3.2), plain(pad))
        t.box("braccio_%d" % k, (4.5 if k == 0 else -5.1, 5.8, -0.7), (0.6, 3.1, 1.2), plain(band))
    t.box("archetto", (-5.1, 8.8, -0.8), (10.2, 0.7, 1.4), plain(band))
    return t


@thing
def cuffie_antirumore():
    return headset("cuffie_antirumore", 2115, "#8E979E", "#2B2E33", "#1F2124", 2.2)


@thing
def cuffie_tiro():
    """For the range (phase 29 [AR-12, AR-13]): orange cups and a pair of clear yellow glasses, that nobody goes to the benches without."""
    t = headset("cuffie_tiro", 2990, "#E8762C", "#2B2E33", "#1F2124", 2.3)
    frame = plain("#24262B")
    for n, x in enumerate((-3.7, 0.5)):
        t.box("lente_%d" % n, (x, 3.1, -4.6), (3.2, 2.0, 0.3), lambda side, i, j, w, h: shade(hexc("#EFC94C"), 1.25 if (i, j) in ((0, 0), (1, 0)) else 0.94 + 0.05 * ((i + j) % 2)))
        t.box("sopra_%d" % n, (x - 0.1, 5.0, -4.7), (3.4, 0.4, 0.5), frame)
    for n, x in enumerate((-4.35, 4.0)):
        t.box("stanghetta_%d" % n, (x, 4.7, -4.5), (0.35, 0.5, 2.6), frame)
    return t


@thing
def cuffie_musica():
    return headset("cuffie_musica", 2116, "#E06A5A", "#F0EEE8", "#33343A", 1.3)


# ---------------------------------------------------------------- in the hand


@thing
def paletta_vigile():
    t = Thing("paletta_vigile", 2120, 32)
    red, white = hexc("#C4302B"), hexc("#F4F3EE")
    t.box("manico", (7.2, -1, 6.2), (1.6, 9, 1.6), lambda side, i, j, w, h: hexc("#2B2E33") if j > 4 else white)
    ring = lambda side, i, j, w, h: disc(4.1, lambda s, a, b, c, d: white if math.hypot(a - 3.5, b - 3.5) < 2 else red)(side, i, j, w, h) if side in ("front", "back") else None  # noqa: E731
    t.box("disco", (4, 7.4, 6.8), (8, 8, 0.4), ring)
    return t


@thing
def macchina_fotografica():
    t = Thing("macchina_fotografica", 2121, 64)
    black, grey = hexc("#2A2B30"), hexc("#A9AEB4")
    t.box("corpo", (3.5, 0.6, 5.6), (9, 5.4, 3.2), lambda side, i, j, w, h: grey if side not in ("up", "down") and j == 0 or side == "up" else hexc("#3E4046") if (i + j) % 2 else black)
    t.box("mirino", (6.2, 6, 5.8), (3.6, 1.6, 2.8), plain("#2A2B30"))
    t.box("obiettivo", (6, 1.2, 2.8), (4, 4, 2.8), lambda side, i, j, w, h: hexc("#5F86B8") if side == "front" and 0 < i < 3 and 0 < j < 3 else hexc("#1C1D21") if side == "front" else shade(black, 1.4 if (i + j) % 2 else 1.0))
    t.box("lampo", (10, 4.2, 5.2), (1.8, 1.2, 0.5), plain("#F6F2D8"))
    t.box("scatto", (11, 6, 6.4), (1, 0.6, 1), plain("#C4302B"))
    t.box("tracolla", (3.2, -4, 7.2), (9.6, 6, 0), drawn({"k": "#3A2E28"}, front=["k........k", "k........k", ".k......k.", ".k......k.", "..k....k..", "...kkkk..."], back=["k........k", "k........k", ".k......k.", ".k......k.", "..k....k..", "...kkkk..."]))
    return t


@thing
def taccuino():
    t = Thing("taccuino", 2122, 32)
    page = lambda side, i, j, w, h: hexc("#33415C") if side in ("front",) else (hexc("#9AA4B4") if j % 2 == 0 and 0 < i < w - 2 + (j // 2) % 2 and 1 < j else hexc(PAPER)) if side == "back" else hexc("#DAD4C2")  # noqa: E731
    t.box("blocco", (4.6, 0.4, 6.6), (7, 9, 0.8), page)
    t.box("spirale", (4.6, 9.2, 6.3), (7, 0.7, 1.4), lambda side, i, j, w, h: hexc("#8C9096") if i % 2 == 0 else None)
    return t


@thing
def penna():
    t = Thing("penna", 2123, 32)
    t.box("fusto", (7.6, 0, 6.6), (0.9, 7, 0.9), lambda side, i, j, w, h: hexc("#2E5FA8") if j < 5 else hexc("#1E2024"))
    t.box("punta", (7.8, -0.9, 6.8), (0.5, 0.9, 0.5), plain("#C9CCD0"))
    return t


@thing
def carte_siciliane():
    """Four cards held like a fan: coins, cups, swords, clubs, drawn anew and not copied from any maker."""
    t = Thing("carte_siciliane", 2124, 64)
    suits = (({"o": "#D9A92E", "r": "#B8342C"}, [".....", ".ooo.", ".oro.", ".ooo.", ".....", ".ooo.", ".oro.", ".ooo."]), ({"o": "#D9A92E", "r": "#B8342C"}, [".....", "ooooo", ".ooo.", "..o..", "..o..", ".ooo.", ".....", "..r.."]),
             ({"o": "#4A78B8", "r": "#D9A92E"}, ["..o..", "..o..", "..o..", "..o..", ".rrr.", "..r..", "..r..", "....."]), ({"o": "#4E8A46", "r": "#8A5A34"}, ["..oo.", ".ooo.", ".oor.", "..r..", "..r..", "..rr.", "..r..", "....."]))
    for k, (colours, rows) in enumerate(suits):
        face = drawn(colours, back=rows)

        def card(side, i, j, w, h, face=face):
            if side == "back":
                return face(side, w - 1 - i, j, w, h) if 0 <= j < 8 and i < 5 and face(side, w - 1 - i, j, w, h) else hexc("#F6F1E2")
            return hexc("#F6F1E2") if side != "front" or i in (0, w - 1) or j in (0, h - 1) else hexc("#A8342E") if (i + j) % 2 else hexc("#D8C9A0")
        t.box("carta_%d" % (k + 1), (5.5 + 0.2 * k, 1.5, 6.4 + 0.35 * k), (5, 8, 0.3), card, turn=(0, 0, 27 - 18 * k, (8, 0.5, 7)))
    return t


@thing
def tromba():
    t = Thing("tromba", 2125, 64)
    brass, dark, light = hexc(BRASS), hexc("#A87A22"), hexc("#FFE9A0")
    tube = lambda side, i, j, w, h: light if side == "up" else shade(brass, 0.8) if side == "down" else dark if (i + j) % 6 == 5 else brass  # noqa: E731
    t.box("bocchino", (7.2, 3.8, 13.4), (1.6, 1.6, 1.4), plain("#E9D9A0"))
    t.box("canna", (7.5, 4.1, -4), (1, 1, 17.4), tube)
    t.box("ansa_alta", (7.5, 1.4, 1), (1, 1, 10), tube)
    t.box("ansa_davanti", (7.5, 1.4, 0.4), (1, 3.4, 1), tube)
    t.box("ansa_dietro", (7.5, 1.4, 10.4), (1, 3.4, 1), tube)
    for k in range(3):
        t.box("pistone_%d" % k, (7.3, 1, 3.6 + 1.8 * k), (1.4, 5.4, 1.4), lambda side, i, j, w, h: hexc("#E8E4D4") if j == 0 or side == "up" else brass)
    t.box("campana_1", (6.6, 3.2, -6), (2.8, 2.8, 2.4), tube)
    t.box("campana_2", (5.4, 2, -8), (5.2, 5.2, 2), lambda side, i, j, w, h: dark if side == "front" and 1 <= i < w - 1 and 1 <= j < h - 1 else tube(side, i, j, w, h))
    return t


@thing
def clarinetto():
    t = Thing("clarinetto", 2126, 64)
    wood, key = hexc("#22201F"), hexc("#C9CCD0")
    t.box("bocchino", (7.3, 3.3, 13), (1.2, 1.2, 2.4), plain("#141313"), turn=(10, 0, 0, (8, 4, 13)))
    t.box("canna", (7.3, 3.3, -4.4), (1.4, 1.4, 17.4), lambda side, i, j, w, h: key if (side == "up" and (i if w > h else j) % 3 == 1) or (side in ("right", "left") and i % 4 == 2) else wood)
    t.box("anello", (7.1, 3.1, 4), (1.8, 1.8, 0.7), plain("#C9CCD0"))
    t.box("campana", (6.7, 2.7, -6.8), (2.6, 2.6, 2.6), plain("#22201F"))
    t.box("bordo", (6.4, 2.4, -7.4), (3.2, 3.2, 0.8), lambda side, i, j, w, h: hexc("#0E0D0D") if side == "front" and 0 < i < w - 1 and 0 < j < h - 1 else key)
    return t


@thing
def grancassa():
    """The big drum of the band: round as a box can be, its two skins at the sides."""
    t = Thing("grancassa", 2127, 64)
    red, gold, skin = hexc("#9E2B2E"), hexc("#D4AC48"), hexc("#EFE6CF")

    def shell(side, i, j, w, h):
        if side in ("right", "left"):
            return None
        return gold if i in (0, w - 1) else shade(red, 0.9 if (i + j) % 4 == 0 else 1.0) if side != "down" else shade(red, 0.7)
    for k, (y, z, h, d) in enumerate(((1, 4, 14, 8), (4, 1, 8, 14), (2.2, 2.2, 11.6, 11.6))):
        t.box("cassa_%d" % k, (4, y, z), (8, h, d), shell)
    for side, x in (("right", 12), ("left", 3.6)):
        t.box("pelle_" + side, (x, 1, 1), (0.4, 14, 14), lambda s, i, j, w, h: (gold if math.hypot(i - 6.5, j - 6.5) > 5.9 else skin) if s in ("right", "left") and math.hypot(i - 6.5, j - 6.5) < 7.2 else None)
    return t


@thing
def mazza():
    t = Thing("mazza", 2128, 32)
    t.box("manico", (7.5, -1, 6.5), (1, 11, 1), grain("#C99A5E", "#A97B42"))
    t.box("testa", (6.2, 9.4, 5.2), (3.6, 3.4, 3.6), lambda side, i, j, w, h: shade(hexc("#EDE6D6"), 0.92 if (i + j) % 2 else 1.0))
    return t


@thing
def borsa_avvocato():
    """The bag of a lawyer who has won some and lost more: worn at the corners, full to the brim."""
    t = Thing("borsa_avvocato", 2129, 64)
    hide, dark, worn = hexc(LEATHER), hexc("#573518"), hexc("#A87B4E")

    def leather(side, i, j, w, h):
        if side in ("up", "down"):
            return dark
        if (i in (0, w - 1) and j in (0, h - 1)) or (3 * i + 5 * j) % 23 == 0:
            return worn
        return dark if j == 3 or i in (3, w - 4) and j > 3 and side in ("right", "left") else shade(hide, 1.04 if (i + j) % 3 else 0.96)
    t.box("corpo", (5.5, 1, 1), (5, 9, 14), leather)
    t.box("ribalta", (5.2, 6, 0.8), (5.6, 4.4, 14.4), lambda side, i, j, w, h: hexc(BRASS) if side in ("right", "left") and i in (3, w - 4) and j == h - 1 else shade(hide, 1.08) if side not in ("up", "down") else hide)
    t.box("carte", (6.4, 10, 2.6), (3, 2, 10.4), lambda side, i, j, w, h: hexc(PAPER) if side in ("right", "left") and (i * 7 + j) % 5 else hexc("#C9BFA4") if side in ("right", "left") else hexc("#E4DCC6"))
    t.box("fascicolo", (7.2, 10, 4), (1, 3, 8), plain("#D98B3A"), turn=(6, 0, 0, (8, 10, 8)))
    t.box("manico_sopra", (7.3, 14, 5.4), (1.4, 1, 5.2), plain("#573518"))
    for k, z in enumerate((5.4, 9.8)):
        t.box("manico_%d" % k, (7.3, 10, z), (1.4, 4, 0.9), plain("#573518"))
    return t


@thing
def trolley():
    t = Thing("trolley", 2130, 64)
    blue, dark = hexc("#2E4053"), hexc("#1E2B3A")
    labels = {(2, 3): "#D8483C", (3, 3): "#D8483C", (2, 4): "#F0EEE4", (3, 4): "#D8483C", (6, 6): "#E9C23A", (7, 6): "#3A8A5A", (6, 7): "#3A8A5A", (7, 7): "#E9C23A", (4, 8): "#5FA4D8", (5, 8): "#F0EEE4"}

    def case(side, i, j, w, h):
        if side in ("front", "back") and (i, j) in labels and side == "front":
            return hexc(labels[(i, j)])  # where it has been, or says it has
        if side in ("up", "down"):
            return dark
        return dark if i in (0, w - 1) or (i % 3 == 0 and side in ("front", "back")) else blue
    t.box("guscio", (3, 1.4, 5), (10, 11, 5), case)
    for k, x in enumerate((3.4, 11)):
        t.box("ruota_%d" % k, (x, 0, 8), (1.6, 1.6, 1.8), plain("#17181B"))
        t.box("asta_%d" % k, (5.2 if k == 0 else 10.2, 12.4, 8.6), (0.6, 8.4, 0.6), plain("#B9C0C6"))
    t.box("maniglia", (5, 20.6, 8.3), (6, 1.2, 1.2), plain("#26272B"))
    t.box("lucchetto", (7.2, 6.4, 4.5), (1.6, 1.8, 0.6), lambda side, i, j, w, h: hexc(GOLD))
    return t


@thing
def modellino_pala():
    """The model of a wind turbine: white, like the real ones, and as still as they are when nobody pays."""
    t = Thing("modellino_pala", 2131, 32)
    white = plain("#F2F4F4")
    t.box("base", (5.6, 1, 4.8), (4.8, 0.8, 4.8), plain("#4E8A46"))
    t.box("torre", (7.5, 1.8, 6.7), (1, 9.4, 1), white)
    t.box("navicella", (7.2, 10.8, 5.6), (1.6, 1.4, 3), white)
    t.box("mozzo", (7.4, 10.9, 4.9), (1.2, 1.2, 0.8), plain("#D0544A"))
    for k in range(3):
        t.box("pala_%d" % (k + 1), (7.5, 11.5, 5), (1, 6, 0.3), lambda side, i, j, w, h: hexc("#E59866") if j == 0 else hexc("#F2F4F4"), turn=(0, 0, 120 * k + 15, (8, 11.5, 5.1)))
    return t


@thing
def martelletto():
    t = Thing("martelletto", 2132, 32)
    wood = grain("#8A5A34", "#6B4222")
    t.box("manico", (7.4, -1, 6.4), (1.2, 10, 1.2), wood)
    t.box("testa", (6.4, 8.6, 2.6), (3.2, 3.2, 8.8), lambda side, i, j, w, h: hexc(GOLD) if side not in ("front", "back") and (i if w > h else j) in (1, (w if w > h else h) - 2) else wood(side, i, j, w, h))
    return t


@thing
def cazzuola_oro():
    """The golden trowel of the first stone; nobody has ever seen it laying a second one."""
    t = Thing("cazzuola_oro", 2133, 32)
    gold, light = hexc(GOLD), hexc("#FFF0B4")
    t.box("manico", (7.2, -2, 6.4), (1.6, 5.4, 1.6), grain("#7A4E2C", "#5E3A1E"))
    t.box("collo", (7.6, 3.2, 6.9), (0.8, 2.4, 0.8), plain(GOLD))
    rows = ["...oo...", "...oo...", "..oooo..", "..oLoo..", ".ooLooo.", ".oLoooo.", "ooLooooo", "oooooooo"]
    t.box("lama", (4, 5.2, 7.1), (8, 8, 0.4), drawn({"o": gold, "L": light}, front=rows, back=rows))
    return t


@thing
def forbici_giganti():
    """Scissors for ribbons, as long as an arm."""
    t = Thing("forbici_giganti", 2134, 64)
    steel = plain("#C9D0D6")
    for k, a in enumerate((11, -11)):
        about = (8, 5.6, 7)
        t.box("lama_%d" % k, (7.2, 5, 6.7 + 0.4 * k), (1.6, 12, 0.4), lambda side, i, j, w, h: hexc("#EEF2F4") if (i == 0) == (k == 0) else hexc("#AEB6BC"), turn=(0, 0, a, about))
        t.box("gambo_%d" % k, (7.3, 1.6, 6.6 + 0.4 * k), (1.4, 4, 0.6), steel, turn=(0, 0, a, about))
        ring = [".rrr.", "r...r", "r...r", ".rrr."]
        t.box("anello_%d" % k, (5.5, -2, 6.6 + 0.4 * k), (5, 4, 0.6), drawn({"r": "#B8342C"}, front=ring, back=ring), turn=(0, 0, a * 1.9, about))
    t.box("perno", (7.5, 5.1, 6.3), (1, 1, 1.4), plain(GOLD))
    return t


@thing
def timbro():
    t = Thing("timbro", 2135, 32)
    wood = grain("#8A5A34", "#6B4222")
    t.box("pomo", (6.8, 2.6, 5.8), (2.4, 2.4, 2.4), wood)
    t.box("fusto", (7.3, 0, 6.3), (1.4, 2.8, 1.4), wood)
    t.box("base", (5.4, -2, 4.9), (5.2, 2.1, 4.2), lambda side, i, j, w, h: hexc("#B8443A") if side == "down" or j == h - 1 and side != "up" else wood(side, i, j, w, h))
    return t


def trunk(name, seed, open_):
    """A seaman's trunk; open, one sees the second bottom, and under that the third."""
    t = Thing(name, seed, 64)
    wood, band = grain("#7A5230", "#5E3C20", "i"), hexc(BRASS)
    side_of = lambda side, i, j, w, h: band if side not in ("up", "down") and (i in (1, w - 2) or j == h - 1) else wood(side, i, j, w, h)  # noqa: E731
    if not open_:
        t.box("cassa", (1, 0, 4), (14, 6, 9), side_of)
        t.box("coperchio", (0.8, 6, 3.8), (14.4, 3, 9.4), side_of)
        t.box("serratura", (7, 4.6, 3.3), (2, 2.4, 0.8), lambda side, i, j, w, h: hexc("#2B2E33") if side == "front" and (i, j) == (0, 1) else band)
    else:
        t.box("fondo", (1, 0, 4), (14, 1, 9), side_of)
        t.box("fronte", (1, 1, 4), (14, 5, 1), side_of)
        t.box("retro", (1, 1, 12), (14, 5, 1), side_of)
        for k, x in enumerate((1, 14)):
            t.box("fianco_%d" % k, (x, 1, 5), (1, 5, 7), side_of)
        t.box("doppio_fondo", (2, 3.4, 5), (12, 0.6, 7), wood, turn=(0, 0, 16, (2, 3.6, 8)))
        t.box("triplo_fondo", (2, 1.6, 5), (12, 0.5, 7), plain("#3A2A1C"), turn=(0, 0, 7, (2, 1.8, 8)))
        t.box("coperchio", (0.8, 6, 12), (14.4, 9.4, 3), side_of, turn=(-14, 0, 0, (8, 6, 13)))
    for k, x in enumerate((0.2, 15)):
        t.box("maniglia_%d" % k, (x, 3, 6.6), (0.8, 1, 3.8), plain("#2B2E33"))
    return t


@thing
def baule():
    return trunk("baule", 2136, False)


@thing
def baule_aperto():
    return trunk("baule_aperto", 2137, True)


@thing
def cesto_sale():
    t = Thing("cesto_sale", 2138, 64)
    wicker, dark, salt = hexc("#B98B4E"), hexc("#8E6632"), hexc("#F4F6F8")
    woven = lambda side, i, j, w, h: dark if (i + j) % 2 else wicker  # noqa: E731
    t.box("cesto", (3, 0, 3), (10, 8, 10), woven)
    t.box("orlo", (2.6, 7.4, 2.6), (10.8, 1.2, 10.8), lambda side, i, j, w, h: None if side in ("up", "down") else shade(wicker, 1.12 if i % 2 else 0.9))
    heap = lambda side, i, j, w, h: shade(salt, 0.93 if (2 * i + 3 * j) % 5 == 0 else 1.0)  # noqa: E731
    t.box("sale_1", (3.2, 8, 3.2), (9.6, 1.6, 9.6), heap)
    t.box("sale_2", (4.8, 9.6, 4.8), (6.4, 1.6, 6.4), heap)
    t.box("sale_3", (6.4, 11.2, 6.4), (3.2, 1, 3.2), heap)
    return t


@thing
def ventaglio_carta():
    """A cardboard fan on a stick, as they give out in summer: the sea of Trapani painted on it."""
    t = Thing("ventaglio_carta", 2139, 32)
    t.box("stecco", (7.5, -2, 6.8), (1, 8, 0.6), grain("#D8B27A", "#BF9558"))
    sea = ["..ssssss..", ".ssssYsss.", "sssssYYsss", "ssmsssssss", "smmmsssmms", "bbbbbbbbbb", "BbBbBbBbBb", "bBbBbBbBbB", ".bbbbbbbb.", "..bbbbbb.."]
    t.box("cartone", (3, 5, 6.9), (10, 10, 0.4), drawn({"s": "#BFE0F0", "Y": "#F4C84A", "m": "#8A9A7A", "b": "#2F7FA8", "B": "#5FA9C8"}, front=sea, back=sea))
    return t


@thing
def tazzina():
    t = Thing("tazzina", 2140, 32)
    china = lambda side, i, j, w, h: shade(hexc("#F4F2EC"), {"down": 0.8, "right": 0.94, "left": 0.94}.get(side, 1.0))  # noqa: E731
    t.box("piattino", (4.4, 1.8, 3.4), (7.2, 0.8, 7.2), disc(4, china, hexc("#D8A93C")))
    t.box("tazza", (6, 2.6, 5), (4, 3.4, 4), lambda side, i, j, w, h: hexc("#3A2114") if side == "up" and 0 < i < 3 and 0 < j < 3 else hexc("#D8A93C") if side not in ("up", "down") and j == 0 else china(side, i, j, w, h))
    t.box("manico", (10, 3.2, 6.6), (1.4, 2, 0.7), china)
    t.box("cucchiaino", (4.8, 2.6, 8.6), (4, 0.3, 0.8), plain("#C9CCD0"))
    return t


@thing
def fascicolo():
    t = Thing("fascicolo", 2141, 32)
    card = lambda side, i, j, w, h: hexc("#E9E2CE") if side == "front" and 1 < i < 7 and 1 < j < 5 and not (j == 3 and i in (2, 3, 5)) else hexc("#6E6A5E") if side == "front" and j == 3 and 1 < i < 6 else hexc("#4E6E9E") if side in ("front", "back") else hexc(PAPER)  # noqa: E731
    t.box("cartella", (3.6, 0, 6.2), (8.8, 11.6, 1.6), card)
    t.box("laccio", (7.6, -0.1, 6), (0.8, 11.8, 2), lambda side, i, j, w, h: hexc("#D8CBA4"))
    return t


@thing
def guantiera_dolci():
    """A tray of pastries in the paper of the pastry shop, tied with a ribbon: no name on it, everybody knows whose they are."""
    t = Thing("guantiera_dolci", 2142, 64)
    paper, ribbon = hexc("#F2E8E4"), hexc("#C0506A")

    def wrapped(side, i, j, w, h):
        middle = i in (w // 2, w // 2 - 1) if side in ("front", "back", "up", "down") else False
        across = j in (h // 2, h // 2 - 1) if side in ("up", "down") else i in (w // 2, w // 2 - 1) if side in ("right", "left") else False
        return ribbon if middle or across else shade(paper, 0.93 if (i * 3 + j * 5) % 7 == 0 else 1.0)
    t.box("vassoio", (0, 0, 2), (16, 0.8, 11), plain(GOLD))
    t.box("pacco", (1, 0.8, 3), (14, 4.6, 9), wrapped)
    t.box("ciuffo", (5.4, 5.4, 5.6), (5.2, 1.8, 3.8), lambda side, i, j, w, h: paper if (i + j) % 2 else shade(paper, 0.9))
    for k, a in enumerate((32, -32)):
        t.box("fiocco_%d" % k, (6.2, 6.6, 6.8), (3.6, 1.6, 1.4), plain("#D86A84"), turn=(0, 0, a, (8, 7, 7.5)))
    return t


@thing
def pennello():
    t = Thing("pennello", 2143, 32)
    t.box("manico", (7.3, -2, 6.4), (1.4, 7.4, 1.2), grain("#C99A5E", "#A97B42"))
    t.box("ghiera", (6.4, 5.4, 6.2), (3.2, 1.6, 1.6), plain("#B9C0C6"))
    t.box("setole", (6.2, 7, 6), (3.6, 4.4, 2), lambda side, i, j, w, h: hexc("#E88A3A") if j < 2 else hexc("#D8C9A4") if i % 2 else hexc("#BFAE84"))
    return t


@thing
def opuscolo():
    t = Thing("opuscolo", 2144, 32)
    cover = ["gggggg", "gwwwwg", "gwggwg", "ggwwgg", "gggggg", "wwwwww", "wkkkkw", "wwwwww", "wkkkww", "wwwwww"]
    t.box("foglio", (5, 1, 6.8), (6, 10, 0.4), drawn({"g": "#36895A", "w": PAPER, "k": "#8D8F96"}, front=cover, back=["wwwwww", "wkkkkw", "wwwwww", "wkkkkw", "wwwwww", "wkkkww", "wwwwww", "wkkkkw", "wwwwww", "gggggg"], every=PAPER))
    t.box("risvolto", (11, 1, 6.8), (5, 10, 0.4), lambda side, i, j, w, h: hexc("#8D8F96") if side in ("front", "back") and j % 2 and 0 < i < w - 1 else hexc(PAPER), turn=(0, 28, 0, (11, 6, 7)))
    return t


@thing
def bastone():
    t = Thing("bastone", 2145, 32)
    wood = grain("#6E4526", "#523118")
    t.box("asta", (7.4, 0, 7.4), (1.2, 19, 1.2), wood)
    t.box("pomo", (7.1, 18.6, 4.6), (1.8, 1.6, 5), lambda side, i, j, w, h: shade(hexc("#8A5A34"), 1.1 if side == "up" else 1.0))
    t.box("puntale", (7.2, -0.4, 7.2), (1.6, 1.2, 1.6), plain("#26272B"))
    return t


@thing
def rete_in_spalla():
    """A net folded over the shoulder, with its corks."""
    t = Thing("rete_in_spalla", 2146, 64)
    net = lambda side, i, j, w, h: hexc("#3E7A6E") if (i + j) % 3 == 0 else hexc("#2E5E56") if (i - j) % 3 == 0 else None  # noqa: E731
    cork = plain("#C98A4E")
    t.box("davanti", (3, -2, 2), (10, 13, 3), net)
    t.box("dietro", (3, -4, 12), (10, 15, 3), net)
    t.box("sopra", (3, 10, 3), (10, 2.4, 12), net)
    for k, (x, y, z) in enumerate(((4, -3, 2.4), (10, -2.6, 2), (7, -5, 12.6), (3.6, 5, 1.4), (11, 2, 14.4))):
        t.box("sughero_%d" % k, (x, y, z), (1.8, 1.8, 1.8), cork)
    return t


@thing
def portafiltro():
    t = Thing("portafiltro", 2147, 32)
    t.box("manico", (7.3, -2, 6.3), (1.4, 6, 1.4), plain("#1F1C1A"))
    t.box("ghiera", (7.1, 3.6, 6.1), (1.8, 0.8, 1.8), plain(STEEL))
    t.box("coppa", (5.8, 4.4, 5.2), (4.4, 4.4, 3.6), lambda side, i, j, w, h: hexc("#3A2114") if side == "back" and 0 < i < w - 1 and 0 < j < h - 1 else hexc("#D8DEE2") if side == "front" and j == 1 else hexc(STEEL))
    t.box("becco", (6.8, 5.8, 4.2), (2.4, 1.6, 1), plain("#A9B0B6"))
    return t


@thing
def bicchiere():
    t = Thing("bicchiere", 2148, 32)
    glass = lambda side, i, j, w, h: hexc("#DCEBF0") if side not in ("up", "down") and (i in (0, w - 1) or j == h - 1) else hexc("#F4FAFC") if (i, j) == (1, 1) else hexc("#BCD4DC") if side == "down" else None  # noqa: E731
    t.box("bicchiere", (6, 1, 5.2), (4, 6, 4), glass)
    cloth = lambda side, i, j, w, h: hexc("#C0504A") if side in ("front", "back") and i in (1, 5) else hexc("#EDEBE2")  # noqa: E731
    t.box("panno", (4.8, 2, 3.6), (6.4, 4.4, 1.4), cloth, turn=(0, 0, 12, (8, 4, 4)))
    t.box("lembo", (9.6, -1.4, 3.8), (2.4, 5, 1), cloth)
    return t


@thing
def pala_salinaro():
    """The wooden shovel of the salt pans."""
    t = Thing("pala_salinaro", 2149, 64)
    wood = grain("#D2AC72", "#B68C52")
    t.box("asta", (7.4, -8, 6.4), (1.2, 20, 1.2), wood)
    t.box("crociera", (5.6, -9, 6.4), (4.8, 1.2, 1.2), wood)
    t.box("lama", (4.4, 11, 6), (7.2, 9, 0.8), lambda side, i, j, w, h: hexc("#F4F6F8") if side == "back" and j < 6 and (i + j) % 5 else wood(side, i, j, w, h))
    for k, x in enumerate((4, 11.2)):
        t.box("sponda_%d" % k, (x, 11.6, 6), (0.8, 8, 2.2), wood)
    return t


@thing
def zappa():
    """The hoe of who works the land: an ash handle, the broad blade across it, bright where the earth rubs it."""
    t = Thing("zappa", 2190, 64)
    ash = grain("#C9A66C", "#A98650")
    t.box("manico", (7.4, -9, 6.4), (1.2, 25, 1.2), ash)
    steel = lambda side, i, j, w, h: shade(hexc("#C9CED2") if side in ("front", "back") and j >= h - 2 else hexc("#70757A"), 0.94 if (i + j) % 4 == 0 else 1.0)  # noqa: E731
    t.box("occhio", (6.9, 14.4, 5.4), (2.2, 2.2, 3.2), steel)
    t.box("lama", (5, 8.6, 9.4), (6, 8, 0.8), steel, turn=(24, 0, 0, (8, 16, 8.4)))
    return t


@thing
def cesta_uva():
    """The basket of the grape harvest on the shoulder: chestnut strips, the bunches over its rim, a leaf here and there."""
    t = Thing("cesta_uva", 2191, 64)
    wicker, dark = hexc("#A97C44"), hexc("#7E5828")
    woven = lambda side, i, j, w, h: dark if (i + j) % 2 else wicker  # noqa: E731
    t.box("cesta", (3, 0, 3), (10, 8, 10), woven)
    t.box("orlo", (2.6, 7.4, 2.6), (10.8, 1.2, 10.8), lambda side, i, j, w, h: None if side in ("up", "down") else shade(wicker, 1.12 if i % 2 else 0.9))
    grapes = [hexc("#C9BE62"), hexc("#B5A94E"), hexc("#DAD07E"), hexc("#A79A44")]
    bunch = lambda side, i, j, w, h: grapes[(i * 7 + j * 11 + len(side)) % 4]  # noqa: E731
    t.box("grappoli_1", (3.4, 7.8, 3.4), (9.2, 1.8, 9.2), bunch)
    t.box("grappoli_2", (4.8, 9.4, 4.4), (6, 1.5, 6.6), bunch)
    t.box("grappolo_fuori", (11.6, 5.2, 6), (1.8, 4, 2.4), bunch)
    t.box("foglia_1", (4, 10.6, 8.4), (3.2, 0.3, 3), plain("#6B8C3A"), turn=(0, 24, 8, (5.5, 10.7, 9.8)))
    t.box("foglia_2", (9, 10.2, 4.2), (2.8, 0.3, 2.8), plain("#7E9C48"), turn=(0, -18, -10, (10.4, 10.3, 5.6)))
    return t


@thing
def flabello():
    """The beater of who fights the fires of the grass: a long ash handle and at its end the strips of old hose, black, spread like a fan."""
    t = Thing("flabello", 2199, 64)
    t.box("manico", (7.4, -9, 6.4), (1.2, 22, 1.2), grain("#C9A66C", "#A98650"))
    t.box("fascetta", (7, 12, 6), (2, 2, 2), plain("#B9BEC4"))
    rubber = lambda side, i, j, w, h: shade(hexc("#26272B"), 1.25 if i == 0 else 0.9 if (i + j) % 3 == 0 else 1.0)  # noqa: E731
    for k, (x, turn) in enumerate(((3.4, 14), (5.8, 5), (8.2, -5), (10.6, -14))):
        t.box("striscia_%d" % k, (x, 12.6, 6.6 + 0.1 * k), (2, 10, 0.7), rubber, turn=(0, 0, turn, (8, 13, 7)))
    return t


@thing
def secchio_calcinacci():
    """The black rubber bucket of the masons, full of rubble (phase 20 [PV-17]): a worn rim with lime on it, pieces of tufa, plaster and tile that stick out, the wire handle."""
    t = Thing("secchio_calcinacci", 2201, 64)
    rubber, lime = hexc("#2B2C30"), hexc("#8E8A82")

    def wall(side, i, j, w, h):
        if j == 0:
            return shade(lime, 0.9 + 0.12 * (i % 2))
        return shade(lime, 0.75) if (i * 7 + j * 5) % 23 == 0 else shade(rubber, 1.16 - 0.05 * j)
    t.box("fondo", (4.6, 0, 3.6), (6.8, 2.4, 6.8), wall)
    t.box("pancia", (4, 2.4, 3), (8, 4.6, 8), wall)
    t.box("orlo", (3.6, 7, 2.6), (8.8, 0.9, 8.8), plain("#3A3B40"))
    dust = lambda side, i, j, w, h: shade(hexc(("#C9B48C", "#B8A27C", "#D9CBAA")[(i * 5 + j * 3) % 3]), 1.0)  # noqa: E731
    t.box("polvere", (4.4, 7.2, 3.4), (7.2, 1, 7.2), dust)
    tufa, tile = plain("#D9BE86"), plain("#B4633E")
    for k, (at, size, paint, turn) in enumerate((((4.8, 7.6, 3.8), (3.4, 2.6, 3), tufa, (8, 24, 12)), ((8, 7.8, 6.4), (3.2, 2.2, 3.4), plain("#CBB79C"), (0, -30, 14)), ((5.2, 7.8, 7.2), (3.6, 0.9, 2.6), tile, (20, 18, 0)),
                                                 ((8.2, 8, 3.8), (3, 0.9, 2.4), tile, (-16, 40, 10)))):
        t.box("pezzo_%d" % k, at, size, paint, turn=(*turn, (at[0] + size[0] / 2, at[1], at[2] + size[2] / 2)))
    wire = plain("#9DA2A8")
    t.box("manico_sx", (3.4, 7, 6.7), (0.6, 5.4, 0.6), wire)
    t.box("manico_dx", (12, 7, 6.7), (0.6, 5.4, 0.6), wire)
    t.box("manico", (3.4, 12.4, 6.7), (9.2, 0.6, 0.6), wire)
    t.box("impugnatura", (6.2, 12.1, 6.4), (3.6, 1.2, 1.2), grain("#7A4E2C", "#5E3A1E"))
    return t


@thing
def sacchetto_farmacia():
    """The small paper bag of the chemist (phase 20 [PV-30]): white, a green cross on both faces, the top folded twice and stapled."""
    t = Thing("sacchetto_farmacia", 2202, 64)
    paper, green = hexc("#F4F2EA"), hexc("#2E9A5B")

    def face(side, i, j, w, h):
        if side in ("front", "back"):
            x, y = i - (w - 1) / 2, j - 3.6
            if abs(x) < 0.9 and abs(y) < 2.3 or abs(y) < 0.9 and abs(x) < 2.3:
                return green
        return shade(paper, 1.0 - 0.05 * ((i * 3 + j * 7) % 5 == 0) - (0.1 if side in ("left", "right") else 0) - (0.08 if j == h - 1 else 0))
    t.box("sacchetto", (4.6, 0, 5.2), (6.8, 8, 3.6), face)
    t.box("piega", (4.6, 8, 5.9), (6.8, 1.6, 1.4), lambda side, i, j, w, h: shade(paper, 0.9 if j == 1 else 1.04))
    t.box("punto", (7.3, 8.5, 5.8), (1.4, 0.4, 0.2), plain("#A9AFB5"))
    t.box("ricetta", (6, 5.2, 8.7), (4, 5, 0.3), lambda side, i, j, w, h: shade(hexc("#E8D9DC"), 0.72 if side in ("front", "back") and j % 2 and 0 < i < w - 1 else 1.0), turn=(6, 0, -8, (8, 6, 8.8)))
    return t


@thing
def velo_sposa():
    """The veil of a bride (phase 23): the circlet of small flowers, the tulle that falls behind."""
    t = hat("velo_sposa", 2211)
    tulle = lambda side, i, j, w, h: None if (i + j) % 2 and side in ("front", "back", "left", "right") else hexc("#FBF9F2")  # noqa: E731
    t.box("corona", (-4.4, 6.4, -4.4), (8.8, 0.9, 8.8), lambda side, i, j, w, h: hexc(("#FFFFFF", "#F3D9DE", "#E8F0DC", "#FFFFFF")[(i * 3 + j) % 4]) if side != "down" else None)
    t.box("sopra", (-4.2, 7.6, -2.6), (8.4, 0.7, 7.2), tulle)
    t.box("dietro", (-4.2, -6, 4.3), (8.4, 14, 0.5), tulle)
    for k, x in enumerate((-4.7, 4.3)):
        t.box("lato_%d" % k, (x, -2, 0.6), (0.4, 9.8, 4), tulle)
    return t


@thing
def corona_alloro():
    """The laurel of who has just taken a degree (phase 32 [AD-30]): two sprigs that go round from the back and do not meet over the brow, berries, the red ribbon."""
    t = hat("corona_alloro", 2450)
    leaves, twig = [hexc(x) for x in ("#4E8A3C", "#3E7432", "#5E9C48", "#356A2C")], plain("#6E5430")
    leaf = lambda c: lambda side, i, j, w, h: shade(c, 1.12 if j == h // 2 else {"up": 1.06, "down": 0.8}.get(side, 0.96))  # noqa: E731
    for n, (at, size) in enumerate((((-4.5, 6.3, 4.2), (9, 0.5, 0.5)), ((-4.7, 6.3, -3.6), (0.5, 0.5, 8)), ((4.2, 6.3, -3.6), (0.5, 0.5, 8)))):
        t.box("rametto_%d" % n, at, size, twig)
    k = 0
    for z in (3.0, 1.3, -0.4, -2.1, -3.8):  # along the temples, from the back to the brow
        for side in (-1, 1):
            for up in (0, 1):
                x = side * (4.9 + 0.15 * up) - 0.25
                y = 6.2 + 1.0 * up
                t.box("foglia_%d" % k, (x, y, z), (0.5, 1.3, 2.3), leaf(leaves[k % 4]), turn=(-24 if up else 18, 7 * side, 0, (x, y + 0.6, z + 1.1)))
                k += 1
    for x in (-3.9, -1.9, 1.0, 2.6):  # behind
        t.box("foglia_%d" % k, (x, 6.4 + 0.6 * (k % 2), 4.5), (2.2, 1.3, 0.5), leaf(leaves[k % 4]), turn=(0, 0, 14 if k % 2 else -14, (x + 1.1, 7, 4.7)))
        k += 1
    for side in (-1, 1):  # the two tips, over the brow, apart
        t.box("cima_%d" % (side + 1), (side * 3.3 - 1.1, 6.9, -4.9), (2.2, 1.2, 0.5), leaf(leaves[0]), turn=(0, 0, 26 * side, (side * 3.3, 7.4, -4.7)))
    for n, (x, y, z) in enumerate(((-5.2, 6.1, 0.6), (4.7, 6.1, 0.6), (-5.2, 6.1, -2.8), (4.7, 6.1, -2.8))):
        t.box("bacca_%d" % n, (x, y, z), (0.6, 0.6, 0.6), plain("#26201E"))
    t.box("fiocco", (-1.0, 6.0, 4.6), (2, 1.6, 0.7), plain("#C2302C"))
    for n, x in enumerate((-1.1, 0.3)):
        t.box("nastro_%d" % n, (x, 1.8 - n * 0.7, 4.7), (0.9, 4.6 + n * 0.7, 0.3), lambda side, i, j, w, h: shade(hexc("#C2302C"), 0.94 + 0.08 * (j % 2)), turn=(0, 0, -7 + 14 * n, (x + 0.4, 6.2, 4.8)))
    return t


@thing
def velo_suora():
    """A short grey veil with its white band (phase 23 [CC-28]): of no community in particular."""
    t = hat("velo_suora", 2449)
    grey, white = hexc("#7C828C"), hexc("#F0EEE8")
    cloth = lambda side, i, j, w, h: shade(grey, {"up": 1.06, "down": 0.8, "back": 0.92}.get(side, 0.97) - 0.03 * (i % 3 == 1))  # noqa: E731
    t.box("fascia", (-4.35, 5.6, -4.45), (8.7, 1.3, 1.2), lambda side, i, j, w, h: white if side != "down" else None)
    t.box("sopra", (-4.4, 7.9, -3.6), (8.8, 0.8, 8.2), cloth)
    t.box("dietro", (-4.4, -2.4, 4.2), (8.8, 11, 0.6), cloth)
    for k, x in enumerate((-4.8, 4.2)):
        t.box("lato_%d" % k, (x, -1.4, -2.2), (0.6, 10, 6.8), cloth)
    return t


@thing
def bouquet():
    """The bride's flowers: white, pale pink, some green, the ribbon that hangs."""
    t = Thing("bouquet", 2212, 64)
    t.box("gambi", (7, 1.4, 6), (2, 4, 2), plain("#6E9A5C"))
    t.box("nastro", (6.7, 3, 5.7), (2.6, 1, 2.6), plain("#F4E6E4"))
    t.box("coda", (7.4, -1.4, 5.5), (1.2, 4.4, 0.3), plain("#F4E6E4"))
    t.box("foglie", (4.8, 5, 3.8), (6.4, 1.2, 6.4), plain("#7FA86A"))
    for k, (x, y, z, c) in enumerate(((5, 6, 4, "#FFFFFF"), (8.2, 6.2, 4.2, "#F5D4DA"), (5.2, 6.1, 7.2, "#F5D4DA"), (8.4, 6, 7.4, "#FFFFFF"), (6.6, 7, 5.8, "#FFF8E6"))):
        t.box("rosa_%d" % k, (x, y, z), (2.6, 2.2, 2.6), lambda side, i, j, w, h, c=c: shade(hexc(c), 0.9 if (i + j) % 3 == 0 else 1.0))
    return t


@thing
def cestino_petali():
    """A little basket of rose petals, for the children before the church."""
    t = Thing("cestino_petali", 2213, 64)
    wicker = lambda side, i, j, w, h: None if side == "up" else hexc("#C79A5E" if (i + j) % 2 else "#AD8048")  # noqa: E731
    t.box("cesto", (4.6, 1, 4.6), (6.8, 4, 5), wicker)
    t.box("petali", (5, 4.4, 5), (6, 0.9, 4.2), lambda side, i, j, w, h: hexc(("#E8798E", "#F6C6CF", "#FFFFFF", "#D9546E")[(i * 5 + j * 3) % 4]))
    for k, x in enumerate((4.8, 10.6)):
        t.box("manico_%d" % k, (x, 5, 6.8), (0.6, 4, 0.6), plain("#AD8048"))
    t.box("manico_sopra", (4.8, 9, 6.8), (6.4, 0.6, 0.6), plain("#AD8048"))
    return t


@thing
def borsa_spesa():
    """The shopping of an old lady (phase 20 [PV-30]): a string bag of green net with bread, tomatoes and a head of celery that sticks out."""
    t = Thing("borsa_spesa", 2203, 64)
    net, dark = hexc("#4E8A4A"), hexc("#3A6A38")

    def mesh(side, i, j, w, h):
        if side == "up":
            return None
        return dark if (i + j) % 3 == 0 else net if (i - j) % 3 == 0 else None
    t.box("rete", (3.6, 0.4, 4.4), (8.8, 7.6, 6), mesh)
    t.box("pane", (4.4, 1, 5), (7, 2.8, 4.4), lambda side, i, j, w, h: shade(hexc("#C98B4A"), 1.1 if side == "up" and i % 3 == 0 else 0.95))
    for k, (x, z) in enumerate(((4.4, 5), (7, 6.4), (9.4, 5.2))):
        t.box("pomodoro_%d" % k, (x, 3.8, z), (2.3, 2.2, 2.3), plain("#C8352B"))
    t.box("sedano", (6.2, 4.6, 7), (1.8, 8.6, 1.8), lambda side, i, j, w, h: shade(hexc("#9CC46A" if j > 3 else "#4E8F3E"), 1.0 - 0.06 * (i % 2)), turn=(-6, 0, 10, (7, 5, 8)))
    t.box("sedano_2", (8, 4.8, 6.6), (1.4, 7, 1.4), lambda side, i, j, w, h: shade(hexc("#A8CC78" if j > 2 else "#5A9A48"), 1.0), turn=(7, 0, -12, (8.6, 5, 7.2)))
    for n, z in (("davanti", 4.4), ("dietro", 9.8)):
        t.box("manico_%s_a" % n, (5, 8, z), (0.6, 4.4, 0.6), plain("#3A6A38"))
        t.box("manico_%s_b" % n, (10.4, 8, z), (0.6, 4.4, 0.6), plain("#3A6A38"))
        t.box("manico_%s" % n, (5, 12.2, z), (6, 0.7, 0.6), plain("#3A6A38"))
        t.box("orlo_%s" % n, (3.5, 7.5, 4.3 if n == "davanti" else 9.9), (9, 0.6, 0.6), plain("#3A6A38"))
    for n, x in (("destro", 3.5), ("sinistro", 11.9)):
        t.box("orlo_%s" % n, (x, 7.5, 4.9), (0.6, 0.6, 5), plain("#3A6A38"))
    return t


@thing
def cassetta_pane():
    """The crate of bread that goes to the island with the boat (phase 20 [PV-36]): slats of poplar and eight loaves with sesame, carried with both hands."""
    t = Thing("cassetta_pane", 2204, 64)
    slat = grain("#C9A871", "#A98650", "i")
    t.box("fondo", (1.6, 0, 2.6), (12.8, 0.8, 9.8), slat)
    for k, y in enumerate((1.2, 3.6)):
        t.box("davanti_%d" % k, (1.6, y, 2.4), (12.8, 1.8, 0.6), slat)
        t.box("dietro_%d" % k, (1.6, y, 12), (12.8, 1.8, 0.6), slat)
        t.box("destra_%d" % k, (1.2, y, 2.6), (0.6, 1.8, 9.8), slat)
        t.box("sinistra_%d" % k, (14.2, y, 2.6), (0.6, 1.8, 9.8), slat)
    crust, seed = hexc("#C07F3C"), hexc("#F0DDAE")

    def loaf(side, i, j, w, h):
        return seed if side == "up" and (i * 5 + j * 3) % 7 == 0 else shade(crust, 1.12 if side == "up" else 0.86 if side == "down" else 0.98)
    for k in range(4):
        for r in range(2):
            t.box("pane_%d%d" % (k, r), (2.2 + k * 3, 3.4 + 0.25 * ((k + r) % 2), 3.2 + r * 4.5), (2.7, 3, 4.1), loaf, turn=(0, (-1) ** (k + r) * 4, 0, (3.5 + k * 3, 4, 5 + r * 4.5)))
    return t


def umbrella(name, seed, cloth, trim):
    """An umbrella open over the head: the crook of the handle in the hand, the shaft, the canopy in three steps with its ribs, darker underneath."""
    t = Thing(name, seed, 128)
    c, d = hexc(cloth), hexc(trim)

    def canopy(side, i, j, w, h):
        if side in ("up", "down"):
            x, y = i + 0.5 - w / 2, j + 0.5 - h / 2
            rib = abs(x) < 0.6 or abs(y) < 0.6 or abs(abs(x) - abs(y)) < 0.7
            return shade(d if rib else c, 0.62 if side == "down" else 1.05 if (x * y > 0) == (abs(x) > abs(y)) else 0.95)
        return shade(d, 0.95) if j == h - 1 else c
    t.box("asta", (7.6, 2, 6.6), (0.8, 25, 0.8), plain("#B9BEC4"))
    t.box("manico", (7.3, -2.4, 6.3), (1.4, 5, 1.4), grain("#7A4E2C", "#5E3A1E"))
    t.box("curva", (7.3, -3.4, 6.3), (1.4, 1.2, 3.6), grain("#7A4E2C", "#5E3A1E"))
    # the canopy: a cross of two for each step, so that its corners are cut
    for k, (half, cut, y, high) in enumerate(((13, 7.5, 19.4, 1.4), (10, 6, 20.8, 1.6), (6, 3.6, 22.4, 1.6))):
        t.box("tela_%da" % k, (8 - half, y, 7 - cut), (2 * half, high, 2 * cut), canopy)
        t.box("tela_%db" % k, (8 - cut, y + 0.02, 7 - half), (2 * cut, high - 0.04, 2 * half), canopy)
    t.box("puntale", (7.7, 24, 6.7), (0.6, 2.6, 0.6), plain("#B9BEC4"))
    return t


@thing
def ombrello_nero():
    return umbrella("ombrello_nero", 2196, "#2B2D33", "#17181C")


@thing
def ombrello_rosso():
    return umbrella("ombrello_rosso", 2197, "#B23A34", "#7E2420")


@thing
def ombrello_blu():
    return umbrella("ombrello_blu", 2198, "#35558C", "#22395F")


@thing
def stecca():
    """A billiard cue: maple, a dark butt, the chalk on the tip."""
    t = Thing("stecca", 2162, 64)
    t.box("calcio", (7.2, -14, 7.2), (1.6, 13, 1.6), lambda side, i, j, w, h: hexc("#E9DFC6") if j in (2, h - 2) else shade(hexc("#4A241C"), 1.15 if i == 0 else 1.0))
    t.box("fusto", (7.5, -1, 7.5), (1, 24, 1), grain("#E2C48C", "#CDAA6C"))
    t.box("punta", (7.6, 22.6, 7.6), (0.8, 1.4, 0.8), plain("#4C86C4"))
    return t


@thing
def badile():
    """The shovel of the road works."""
    t = Thing("badile", 2154, 64)
    wood = grain("#C99A5E", "#A97B42")
    t.box("asta", (7.4, -8, 6.4), (1.2, 20, 1.2), wood)
    t.box("crociera", (5.8, -9, 6.4), (4.4, 1.2, 1.2), wood)
    t.box("collo", (7.2, 11, 6.2), (1.6, 2.4, 1.6), plain("#7C848B"))
    t.box("lama", (4.6, 12.6, 6.6), (6.8, 7, 0.7), lambda side, i, j, w, h: None if side in ("front", "back") and j == 0 and i in (0, w - 1) else hexc("#C9D0D6") if j == 0 else hexc("#9AA2A9") if (i + j) % 4 else hexc("#7E868D"))
    return t


@thing
def ago_rete():
    """The wooden needle that mends the nets, with its twine."""
    t = Thing("ago_rete", 2150, 32)
    t.box("ago", (7.2, -1, 6.8), (1.6, 8, 0.4), lambda side, i, j, w, h: hexc("#3E7A6E") if 1 < j < 6 and side in ("front", "back") else hexc("#D8B27A"))
    t.box("punta", (7.6, 7, 6.8), (0.8, 1, 0.4), plain("#D8B27A"))
    t.box("filo", (8.6, -6, 6.9), (3, 6, 0), drawn({"g": "#3E7A6E"}, front=["g..", "g..", ".g.", ".g.", "..g", "..g"], back=["g..", "g..", ".g.", ".g.", "..g", "..g"]))
    return t


@thing
def cono_calia():
    t = Thing("cono_calia", 2151, 32)
    paper = lambda side, i, j, w, h: hexc("#E8DFC8") if (i + j) % 4 else hexc("#D2C6A6")  # noqa: E731
    for k, (x, y, w) in enumerate(((7.3, -1, 1.4), (6.6, 1, 2.8), (5.8, 3, 4.4))):
        t.box("cono_%d" % k, (x, y, 7 - w / 2), (w, 2.2, w), paper)
    t.box("calia", (6.2, 5, 5.2), (3.6, 1, 3.6), lambda side, i, j, w, h: hexc("#E2B863") if (i + j) % 2 else hexc("#C9944A"))
    return t


@thing
def libro():
    """A small black book, its edge of gold."""
    t = Thing("libro", 2152, 32)
    t.box("pagine", (4.8, 0.4, 6.2), (6, 8, 1.6), lambda side, i, j, w, h: hexc("#E6D08A") if side in ("up", "down", "left") else hexc(PAPER))
    for k, z in enumerate((5.8, 7.8)):
        t.box("copertina_%d" % k, (4.4, 0, z), (6.8, 8.8, 0.4), plain("#2B211E"))
    t.box("dorso", (10.8, 0, 6), (0.5, 8.8, 2), plain("#2B211E"))
    t.box("segnalibro", (7, -1.4, 7), (0.8, 2, 0.1), plain("#A8342E"))
    return t


@thing
def panaru():
    """The wicker basket that comes down from the balconies; something is always in it, if only a list."""
    t = Thing("panaru", 2153, 64)
    wicker, dark = hexc("#C29A5C"), hexc("#9A7238")
    woven = lambda side, i, j, w, h: (dark if (i + j) % 2 else wicker) if side != "up" else None  # noqa: E731
    t.box("cesto", (2, 0, 2), (12, 6, 12), woven)
    t.box("fondo", (2.4, 1, 2.4), (11.2, 0.4, 11.2), plain("#9A7238"))
    t.box("orlo", (1.6, 5.4, 1.6), (12.8, 1, 12.8), lambda side, i, j, w, h: None if side in ("up", "down") else shade(wicker, 1.12 if i % 2 else 0.9))
    t.box("panno", (3, 4.2, 3), (10, 1.4, 10), lambda side, i, j, w, h: hexc("#C0504A") if (i // 2 + j // 2) % 2 else hexc("#F0ECE0"), turn=(0, 8, 0, (8, 5, 8)))
    t.box("pane", (4.6, 5, 5), (6.4, 2.6, 4), lambda side, i, j, w, h: hexc("#E9C98A") if side == "up" and i % 3 == 1 else hexc("#C9924A"), turn=(0, 24, 0, (8, 5, 7)))
    for k, x in enumerate((1.6, 13.6)):
        t.box("manico_%d" % k, (x, 6, 7.2), (0.8, 8, 1.6), plain("#9A7238"))
    t.box("manico_sopra", (1.6, 13.6, 7.2), (12.8, 1, 1.6), plain("#C29A5C"))
    return t


@thing
def cufina_pane():
    """The long basket of the bread round: wicker, a cloth of white and red over the loaves of the morning, the crusts that show, two handles."""
    t = Thing("cufina_pane", 2163, 64)
    wicker, dark = hexc("#C9A062"), hexc("#9C7438")
    woven = lambda side, i, j, w, h: (dark if (i + j) % 2 else wicker) if side != "up" else None  # noqa: E731
    t.box("cesta", (1, 0, 4), (14, 5, 8), woven)
    t.box("fondo", (1.4, 0.8, 4.4), (13.2, 0.4, 7.2), plain("#9C7438"))
    t.box("orlo", (0.6, 4.4, 3.6), (14.8, 1, 8.8), lambda side, i, j, w, h: None if side in ("up", "down") else shade(wicker, 1.12 if i % 2 else 0.9))
    crust = lambda side, i, j, w, h: hexc("#EBCB8C") if side == "up" and i % 3 == 1 else shade(hexc("#C98A45"), 1.08 if j % 2 else 0.94)  # noqa: E731
    for k, (x, z, a) in enumerate(((2.4, 5, 12), (6.2, 6.2, -8), (9.8, 5.2, 16))):
        t.box("pagnotta_%d" % k, (x, 4.2, z), (4.4, 2.4, 3.2), crust, turn=(0, a, 0, (x + 2.2, 5, z + 1.6)))
    t.box("panno", (1.6, 5.4, 7.4), (8.6, 0.8, 4.2), lambda side, i, j, w, h: hexc("#C0504A") if (i // 2 + j // 2) % 2 else hexc("#F0ECE0"), turn=(0, -6, 0, (6, 5.8, 9.5)))
    for k, x in enumerate((3.2, 12)):
        t.box("manico_%d" % k, (x, 5, 7.4), (0.8, 7, 1.2), plain("#9C7438"))
    t.box("manico_sopra", (3.2, 11.6, 7.4), (9.6, 1, 1.2), plain("#C9A062"))
    return t


@thing
def scatola_trasloco():
    """The box of a move, carried before the body with both hands (phase 16): brown cardboard with its flutes, the tape over the top, a white label
    and a line of marker on the side."""
    t = Thing("scatola_trasloco", 2401, 64)
    card, dark, tape, ink = hexc("#B98A55"), hexc("#9A6E42"), hexc("#D9C590"), hexc("#5A3E2A")

    def paint(side, i, j, w, h):
        if side == "up":
            return shade(card, 1.04 if j % 3 else 0.97)
        if side == "down":
            return shade(dark, 0.9)
        if 1 <= i <= 4 and 1 <= j <= 3:
            return shade((236, 232, 222), 0.95 if i == 4 or j == 3 else 1.0)  # the label
        if (i, j) in ((1, 6), (2, 6), (3, 5), (4, 5), (5, 6), (6, 6), (7, 5)):
            return ink  # what is inside, in marker
        if j == h - 1:
            return shade(dark, 0.95)
        return shade(card, 1.05 if i % 3 == 0 else 0.97 if i % 3 == 2 else 1.0)
    t.box("scatola", (2, -2, 1), (12, 9, 12), paint)
    # the packing tape over the top and down the two ends, standing a hair off the cardboard
    sticky = lambda side, i, j, w, h: shade(tape, 1.1 if side == "up" and i == 0 else 0.92 if i == w - 1 else 1.0)  # noqa: E731
    t.box("nastro_sopra", (6.5, 7, 0.9), (3, 0.2, 12.2), sticky)
    t.box("nastro_davanti", (6.5, 4.4, 0.8), (3, 2.6, 0.2), sticky)
    t.box("nastro_dietro", (6.5, 4.4, 13), (3, 2.6, 0.2), sticky)
    return t


@thing
def lancia_vvf():
    """The nozzle of the hose (phase 26 [VF-9]): the ring that opens the jet, the pistol grip, the lever, and behind the end of the hose with its coupling."""
    t = Thing("lancia_vvf", 2420, 64)
    black, red, brass, cloth = hexc("#2A2C31"), hexc("#C22A22"), hexc("#C9A53E"), hexc("#D8D2BE")
    t.box("impugnatura", (7.1, 0, 6.3), (1.8, 4.4, 2), lambda side, i, j, w, h: shade(black, 0.8 if j % 2 else 1.1))
    t.box("corpo", (6.4, 4.2, 4.2), (3.2, 3.2, 6), lambda side, i, j, w, h: shade(red, 1.12 if side == "up" else 0.9 if side == "down" else 1.0))
    t.box("collo", (6.9, 4.7, 2.4), (2.2, 2.2, 1.9), plain("#B9C0C6"))
    t.box("ghiera", (5.7, 3.5, -0.2), (4.6, 4.6, 2.7), lambda side, i, j, w, h: shade(black, 1.3 if i % 2 else 0.9) if side != "front" else shade(black, 0.5) if 1 <= i <= w - 2 and 1 <= j <= h - 2 else black)
    t.box("leva", (6.0, 7.4, 5.4), (4, 0.8, 1), plain("#E9BE28"))
    t.box("raccordo", (6.2, 4.0, 10.2), (3.6, 3.6, 1.8), lambda side, i, j, w, h: shade(brass, 0.85 if i % 2 else 1.05))
    t.box("manichetta", (6.5, 4.3, 12), (3, 3, 4), lambda side, i, j, w, h: hexc("#B33A30") if side in ("up", "down") and i == 1 else shade(cloth, 0.9 if j % 2 else 1.0), turn=(-14, 0, 0, (8, 5.8, 12)))
    return t


@thing
def estintore_mano():
    """The red extinguisher with its powder: the gauge, the lever, the short hose with its horn."""
    t = Thing("estintore_mano", 2421, 64)
    red, black = hexc("#C22A22"), hexc("#26272B")

    def bottle(side, i, j, w, h):
        if side == "front" and 1 <= i <= w - 2 and 3 <= j <= 6:
            return hexc("#F4F1E6") if j != 5 or i % 2 else hexc("#8A8F96")
        return shade(red, 1.15 if side == "up" else 0.7 if side == "down" else 0.92 if i in (0, w - 1) else 1.0)
    t.box("bombola", (5.4, 0, 5.4), (5.2, 11, 5.2), bottle)
    t.box("fascia", (5.2, 0.6, 5.2), (5.6, 1, 5.6), plain("#26272B"))
    t.box("spalla", (6.4, 11, 6.4), (3.2, 1.2, 3.2), lambda side, i, j, w, h: shade(red, 0.9))
    t.box("valvola", (7, 12.2, 6.6), (2, 1.6, 2.6), plain("#C9A53E"))
    t.box("manometro", (6.9, 12.4, 5.8), (2.2, 1.6, 0.8), lambda side, i, j, w, h: hexc("#58C47C") if side == "front" and i == 1 else hexc("#F2F1EC") if side == "front" else black)
    t.box("maniglia", (7.2, 13.9, 6), (1.6, 0.7, 5), lambda side, i, j, w, h: shade(black, 1.2))
    t.box("leva", (7.2, 15, 5.6), (1.6, 0.6, 5.4), lambda side, i, j, w, h: shade(red, 1.0), turn=(7, 0, 0, (8, 15, 10)))
    t.box("tubo", (10.7, 3.6, 7.4), (0.9, 9, 0.9), lambda side, i, j, w, h: shade(black, 0.8 if j % 2 else 1.3))
    t.box("cono", (10.4, 0.8, 7.1), (1.5, 3, 1.5), plain("#33363C"))
    return t


@thing
def coperta_ignifuga():
    """The fire blanket, open, held by its two tapes: grey glass cloth with the seams."""
    t = Thing("coperta_ignifuga", 2422, 64)
    cloth = hexc("#C9CCC6")
    t.box("telo", (0.5, 0.4, 7), (15, 13, 0.7), lambda side, i, j, w, h: shade(cloth, 0.72) if i in (0, w - 1) or j in (0, h - 1) else shade(cloth, (0.94, 1.0, 1.05, 1.0)[(i + (j // 4)) % 4]))
    for n, x in enumerate((2, 12)):
        t.box("nastro_%d" % n, (x, 12.6, 6.7), (2, 3, 1.2), plain("#C22A22"))
    return t


@thing
def termocamera():
    """The thermal camera of the brigade: a yellow box with its screen towards who holds it, the lens before, the handle over it. No name on it."""
    t = Thing("termocamera", 2423, 64)
    yellow, black = hexc("#E9BE28"), hexc("#26272B")
    heat = ["#1B1440", "#5A1A78", "#B8304A", "#F07A24", "#FFD75A", "#FFF6C8"]

    def body(side, i, j, w, h):
        if side == "back":  # the screen
            if 1 <= i <= w - 2 and 1 <= j <= h - 3:
                far = abs(i - w / 2 + 0.5) * 0.8 + abs(j - h / 2) * 0.55
                return hexc(heat[max(0, min(5, int(5.4 - far)))])
            return shade(black, 0.8)
        return shade(yellow, 1.1 if side == "up" else 0.75 if side == "down" else 0.95) if (i + j) % 7 else shade(yellow, 0.86)
    t.box("corpo", (3, 3, 5), (10, 8, 5), body)
    t.box("bordo", (2.6, 2.6, 6.4), (10.8, 8.8, 2.2), lambda side, i, j, w, h: None if side in ("front", "back") else black)
    t.box("obiettivo", (5.6, 5, 3.2), (4.8, 4.4, 1.9), lambda side, i, j, w, h: hexc("#5B7F8C") if side == "front" and 1 <= i <= w - 2 and 1 <= j <= h - 2 else black)
    t.box("manico", (3.6, 13, 6.6), (8.8, 1.2, 1.8), lambda side, i, j, w, h: shade(black, 1.1 if i % 2 else 0.85))
    for n, x in enumerate((3.6, 11.2)):
        t.box("montante_%d" % n, (x, 11, 6.8), (1.2, 2.1, 1.4), lambda side, i, j, w, h: black)
    for n, x in enumerate((4.4, 7.2, 10)):
        t.box("tasto_%d" % n, (x, 3.4, 10), (1.6, 0.9, 0.4), plain(("#58C47C", "#D8D2BE", "#C22A22")[n]))
    return t


@thing
def radiocomando():
    """The remote control of the drone (phase 26 [VF-48]): held in both hands, two sticks, the screen that stands up behind them with the picture of the thermal camera, two short aerials. No name on it."""
    t = Thing("radiocomando", 2425, 64)
    dark, edge = hexc("#2E3238"), hexc("#1A1C20")
    heat = ["#1B1440", "#5A1A78", "#B8304A", "#F07A24", "#FFD75A", "#FFF6C8"]

    def screen(side, i, j, w, h):
        if side == "back" and 1 <= i <= w - 2 and 1 <= j <= h - 2:  # a fire seen from above, by its warmth
            far = math.hypot((i - w * 0.42) * 0.9, (j - h * 0.5) * 1.5)
            return hexc(heat[max(0, min(5, int(5.6 - far * 1.25)))])
        return edge
    t.box("corpo", (2.4, 3, 4.2), (11.2, 2.4, 6.4), lambda side, i, j, w, h: shade(dark, {"up": 1.16, "down": 0.7}.get(side, 0.95)) if (i + j) % 6 else shade(dark, 0.9))
    for n, x in enumerate((1.9, 11.5)):
        t.box("impugnatura_%d" % n, (x, 2.3, 8.4), (2.6, 2.8, 3.4), lambda side, i, j, w, h: shade(edge, 1.25 if (i + j) % 2 else 1.0))
    t.box("schermo", (3.4, 5.3, 3.4), (9.2, 6, 0.9), screen, turn=(-20, 0, 0, (8, 5.3, 3.8)))
    for n, x in enumerate((4.9, 10.3)):
        t.box("ghiera_%d" % n, (x - 0.7, 5.4, 6.4), (2.2, 0.3, 2.2), plain("#4A5058"))
        t.box("levetta_%d" % n, (x, 5.6, 7.1), (0.8, 1.3, 0.8), plain("#8C939B"))
        t.box("pomello_%d" % n, (x - 0.3, 6.9, 6.8), (1.4, 0.6, 1.4), plain("#C9CED3"))
    for n, x in enumerate((2.7, 12.5)):
        t.box("antenna_%d" % n, (x, 5.2, 4.4), (0.8, 5.6, 0.8), plain("#15171A"), turn=(-8, 0, (8, -8)[n], (x + 0.4, 5.2, 4.8)))
    t.box("spia", (7.6, 5.4, 9), (0.8, 0.3, 0.8), plain("#58C47C"))
    return t


@thing
def coperta_spalle():
    """The blanket on the shoulders of who has come out: wool with a stripe, round the neck, closed before with a hand, down the back."""
    t = hat("coperta_spalle", 2424)
    wool, stripe = hexc("#8C4A3E"), hexc("#E7DCC4")
    weave = lambda side, i, j, w, h: shade(stripe if j in (h - 3, h - 5) else wool, 0.93 if (i + j) % 2 else 1.03)  # noqa: E731
    t.box("spalle", (-6.6, -1.6, -3.4), (13.2, 1.5, 7), lambda side, i, j, w, h: shade(wool, 1.06 if (i + j) % 2 else 0.98))
    t.box("dietro", (-6.4, -11, 2.4), (12.8, 9.6, 1), weave)
    t.box("fianco_1", (-7.0, -9.6, -3), (0.9, 8.6, 6), weave)
    t.box("fianco_2", (6.1, -9.6, -3), (0.9, 8.6, 6), weave)
    t.box("davanti_1", (-6.4, -8.6, -4.0), (5.6, 7.4, 0.9), weave, turn=(0, 0, 7, (-1, -1.5, -3.6)))
    t.box("davanti_2", (0.8, -8.2, -4.0), (5.6, 7.0, 0.9), weave, turn=(0, 0, -7, (1, -1.5, -3.6)))
    return t


@thing
def tanica():
    """The jerrycan of the water by turns (phase 19 [UL-7]): twenty litres of white plastic gone a little yellow, the moulded handle on top, the blue
    cap at a corner, carried at the side by the handle."""
    t = Thing("tanica", 2402, 64)
    plastic, dark, cap = hexc("#E9E6DA"), hexc("#C9C3B0"), hexc("#2F6DB5")

    def body(side, i, j, w, h):
        if side == "up":
            return shade(plastic, 1.05)
        if side == "down":
            return shade(dark, 0.9)
        if side in ("right", "left") and 1 <= i < w - 1 and j in (3, 6):
            return shade(dark, 1.0)  # the moulded ribs of the flanks
        return shade(plastic, 1.0 - 0.06 * (j == h - 1) + 0.03 * (i % 2))
    t.box("corpo", (3, 0, 5), (9, 9, 4), body)
    grip = plain("#DCD7C6")
    t.box("maniglia", (5, 10.2, 6.5), (4, 0.9, 1), grip)
    t.box("maniglia_dietro", (4.4, 9, 6.5), (0.8, 2.1, 1), grip)
    t.box("maniglia_davanti", (8.8, 9, 6.5), (0.8, 2.1, 1), grip)
    t.box("tappo", (10.2, 9, 5.6), (1.6, 1.4, 1.6), plain("#2F6DB5"))
    return t


@thing
def borsa_postino():
    """The bag of the postman (phase 19 [UL-11]): yellow canvas gone a little pale, the flap with its buckle, the letters sticking out at the top, carried at
    the side by the strap."""
    t = Thing("borsa_postino", 2403, 64)
    canvas, flap, strap = hexc("#E6C13A"), hexc("#C9A42A"), hexc("#7A5A2A")

    def body(side, i, j, w, h):
        if side == "up":
            return shade(canvas, 1.05)
        if side == "down":
            return shade(flap, 0.85)
        return shade(canvas, 1.0 - 0.06 * (j == h - 1) + 0.03 * ((i + j) % 3 == 0))
    t.box("sacca", (3, 0, 5), (9, 7, 3), body)
    t.box("patta", (3, 4.5, 4.6), (9, 3, 0.6), lambda side, i, j, w, h: shade(flap, 1.0) if not (side == "front" and j == h - 1 and 3 <= i <= 5) else shade(strap, 1.2))
    t.box("lettere", (4, 7, 5.6), (5, 1.4, 1.6), lambda side, i, j, w, h: (236, 234, 226) if (i + j) % 3 else (214, 206, 186))
    t.box("cinghia_dietro", (3.2, 7, 6.2), (0.8, 6, 0.6), plain("#7A5A2A"))
    t.box("cinghia_davanti", (11, 7, 6.2), (0.8, 6, 0.6), plain("#7A5A2A"))
    t.box("cinghia_sopra", (3.2, 12.6, 6.2), (8.6, 0.8, 0.6), plain("#7A5A2A"))
    return t


@thing
def ciaccula():
    """The wooden clapper that gives the orders to who carries: a board with its handle and the loose one that strikes it."""
    t = Thing("ciaccula", 2201, 32)
    wood, dark = hexc("#8A5A30"), hexc("#5E3A1C")
    board = lambda side, i, j, w, h: dark if i in (0, w - 1) or j in (0, h - 1) else shade(wood, 1.06 if j % 3 else 0.94)  # noqa: E731
    t.box("manico", (7.2, -1.4, 6.4), (1.6, 5, 1.4), grain("#8A5A30", "#5E3A1C"))
    t.box("tavola", (4.6, 3.6, 6.6), (6.8, 8.4, 1), board)
    t.box("battente", (5.2, 4.4, 8), (5.6, 7, 0.8), board, turn=(-13, 0, 0, (8, 4.6, 8)))
    for k, x in enumerate((5.6, 9.4)):
        t.box("cerniera_%d" % k, (x, 4, 7.4), (1, 0.8, 1), plain(BRASS))
    return t


@thing
def cero():
    """A long candle in its paper saucer, lit."""
    t = Thing("cero", 2202, 32)
    t.box("cera", (7.2, -4, 6.2), (1.6, 13, 1.6), lambda side, i, j, w, h: shade(hexc("#F4EBD2"), 0.9 if (i + j) % 5 == 4 else 1.0))
    t.box("piattino", (5.4, 3.4, 4.4), (5.2, 0.5, 5.2), lambda side, i, j, w, h: hexc("#FFFFFF") if (i + j) % 2 else hexc("#E2DED2"))
    t.box("stoppino", (7.8, 9, 6.8), (0.4, 0.6, 0.4), plain("#2B211E"))
    t.box("fiamma", (7.4, 9.5, 6.4), (1.2, 2.2, 1.2), lambda side, i, j, w, h: hexc("#FFF6C8") if j == h - 1 else hexc("#FFC14A"))
    return t


@thing
def stendardo():
    """The banner of the guilds that opens the procession: dark red cloth with a border of gold, no writing and no figure on it."""
    t = Thing("stendardo", 2203, 64, 1.0)
    red, deep, gold = hexc("#7C1F2B"), hexc("#5E141F"), hexc("#D8B04C")

    def cloth(side, i, j, w, h):
        if side in ("up", "down"):
            return red
        if j == h - 1:
            return gold if i % 2 else None  # the fringe
        if i in (0, w - 1) or j in (0, h - 2):
            return gold
        if abs(i - (w - 1) / 2) + abs(j - 6) < 2.6 and (i + j) % 2:
            return shade(gold, 0.92)
        return deep if (i + j // 3) % 4 == 0 else red
    t.box("asta", (7.6, -12, 6.6), (0.8, 40, 0.8), grain("#8F6A3A", "#6B4C26"))
    t.box("pomo", (7.2, 28, 6.2), (1.6, 1.8, 1.6), plain(GOLD))
    t.box("traversa", (1.5, 26.4, 6.6), (13, 0.7, 0.7), plain(GOLD))
    t.box("drappo", (2, 13.4, 6.3), (12, 13, 0.3), cloth)
    return t


@thing
def tamburo():
    """The side drum, muffled with a strip of black cloth."""
    t = Thing("tamburo", 2204, 64)
    wood, gold, skin, black = hexc("#8E6238"), hexc("#CDA24A"), hexc("#EFE6CF"), hexc("#232227")

    def shell(side, i, j, w, h):
        if side in ("up", "down"):
            return None
        return gold if j in (0, h - 1) else black if 3 <= j <= 4 else hexc("#EDE6D6") if (i + j) % 5 == 0 else wood
    for k, (x, z, w, d) in enumerate(((2, 4.4, 12, 7.2), (4.4, 2, 7.2, 12), (3, 3, 10, 10))):
        t.box("cassa_%d" % k, (x, 1, z), (w, 7, d), shell)
    for name, y in (("pelle", 8), ("fondo", 0.6)):
        t.box(name, (2, y, 2), (12, 0.4, 12), lambda side, i, j, w, h: None if math.hypot(i - 5.5, j - 5.5) > 6.1 else gold if math.hypot(i - 5.5, j - 5.5) > 5 else skin)
    return t


@thing
def bacchetta():
    t = Thing("bacchetta", 2205, 32)
    t.box("asta", (7.6, -2, 6.6), (0.8, 11, 0.8), grain("#C99A5E", "#A97B42"))
    t.box("oliva", (7.3, 8.8, 6.3), (1.4, 1.6, 1.4), plain("#D9B27C"))
    return t


@thing
def cartina():
    """The map of the tourists, folded in eight and opened again, held the wrong way round (phase 15): the sickle of the old town points down, the north too. No name of who printed it."""
    t = Thing("cartina", 2445, 64)
    sea, land, road, park, fold = hexc("#9CCBE0"), hexc("#F3E8CC"), hexc("#E08A4A"), hexc("#A9C98A"), hexc("#D9D2BE")
    # as one would see it the right way up; one sees it turned: the sickle to the west, the grid to the east, the salt pans to the south
    right = ["ssssssssssssss", "sssssssslllsss", "ssssssllllgllr", "sllllllrlllrll", "llrrrrrrrrrrrr", "sllllllrlgllrl", "ssssslllllrlll", "ssssssslllrllw", "ssssssssllwwww", "sssssssssswwws"]
    paint = {"s": sea, "l": land, "r": road, "g": park, "w": hexc("#D8E6E6")}

    def inside(half):
        def paint_half(side, i, j, w, h):
            if side == "back":  # what is printed behind: the hours of the museums, a list of streets
                return hexc("#B9B4A6") if j % 2 and 0 < i < w - 1 and (i + j) % 5 else hexc("#F6F3EA")
            if side != "front":
                return fold
            row = right[len(right) - 1 - min(len(right) - 1, int(j * len(right) / h))]
            c = paint[row[len(row) - 1 - min(len(row) - 1, half * 7 + int(i * 7 / w))]]
            return shade(c, 0.92 if i == w // 2 else 1.0)
        return paint_half

    def cover(side, i, j, w, h):
        if side not in ("front", "back"):
            return fold
        if j >= h - 2:
            return hexc("#C2303A")  # the title, where the foot of the page should be
        if 0 < i < w - 1 and 0 < j:  # the photograph of the tower on the sea, head down
            return hexc("#C98A4E") if abs(i - w / 2 + 0.5) < 1.6 and 1 < j < 6 else hexc("#2F6A94") if j < 3 else hexc("#6FB0DC")
        return hexc("#F6F3EA")
    t.box("foglio_a", (0.6, 1, 6.8), (7.4, 10, 0.3), inside(1), turn=(0, 9, 0, (8, 6, 7)))
    t.box("foglio_b", (8, 1, 6.8), (7.4, 10, 0.3), inside(0), turn=(0, -9, 0, (8, 6, 7)))
    t.box("copertina", (8.6, 1.2, 7.35), (6.4, 9.6, 0.2), cover, turn=(0, -9, 0, (8, 6, 7)))
    return t


# ---------------------------------------------------------------- how the game shows them

SLOT = {"rotation": [20, -35, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]}


def display(hand=None, other=None, gui=None, head=None):
    """hand and other: (turn, way, size) in the right hand and in the left; the rest as for the things of the mod."""
    out = {"gui": gui or SLOT, "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.45, 0.45, 0.45]}, "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]}}
    for key, value in (("thirdperson_righthand", hand), ("thirdperson_lefthand", other or hand)):
        if value:
            out[key] = {"rotation": list(value[0]), "translation": list(value[1]), "scale": [value[2]] * 3}
    if hand:
        for key in ("firstperson_righthand", "firstperson_lefthand"):
            out[key] = {"rotation": [0, -80, 20], "translation": [1.1, 3.2, 1.1], "scale": [0.62, 0.62, 0.62]}
    if head:
        out["head"] = head
    return out


# ---------------------------------------------------------------- the days of the calendar (phase 11)


@thing
def maschera():
    """The Carnival mask of a child: half a face of lozenges in red, gold and blue, the eyes open, a feather on one side."""
    t = hat("maschera", 2301, sheet=32)
    red, gold, blue, dark = hexc("#C2303A"), hexc("#E2B23C"), hexc("#2F5FA8"), hexc("#2A1C24")

    def face(side, i, j, w, h):
        if side not in ("front", "back"):
            return dark
        if side in ("front", "back") and j == 1 and (1 <= i <= 2 or w - 3 <= i <= w - 2):
            return None  # the eyes
        lozenge = (i + j) // 2 % 3
        return (red, gold, blue)[lozenge] if (i + j) % 2 == 0 or j in (0, h - 1) else shade((red, gold, blue)[lozenge], 0.85)
    t.box("mezzo_viso", (-4.3, 3.4, -4.6), (8.6, 3.2, 0.6), face)
    t.box("nastro", (-4.4, 4.6, -4.2), (8.8, 0.6, 8.6), lambda side, i, j, w, h: None if side in ("up", "down", "front") else dark)
    t.box("piuma", (3.6, 5.8, -4.8), (0.6, 4.4, 1.2), lambda side, i, j, w, h: hexc("#F2F0E8") if j > 1 else gold, turn=(0, 0, -22, (3.9, 5.8, -4.2)))
    return t


@thing
def cannistru():
    """The basket the dead bring to the children on the second of November: sugar dolls, fruit of almond paste, the bones of the dead, a toy."""
    t = Thing("cannistru", 2302, 64)
    wicker, dark = hexc("#C9A060"), hexc("#9A7238")
    woven = lambda side, i, j, w, h: (dark if (i + j) % 2 else wicker) if side != "up" else None  # noqa: E731
    t.box("cesto", (3, 0, 3), (10, 4.4, 10), woven)
    t.box("fondo", (3.4, 0.8, 3.4), (9.2, 0.4, 9.2), plain("#9A7238"))
    t.box("carta", (3.4, 3.6, 3.4), (9.2, 0.6, 9.2), lambda side, i, j, w, h: hexc("#F4C6D2") if (i + j) % 3 else hexc("#FFFFFF"))
    # the sugar doll: a knight, white with his coloured clothes and his gold
    t.box("pupo", (5, 4, 6.4), (2.4, 6.4, 1.6), lambda side, i, j, w, h: hexc("#F6F2E8") if j >= h - 2 else hexc("#D23A3A") if j >= 2 else hexc("#3A6FC0"))
    t.box("pupo_elmo", (5.2, 10.2, 6.6), (2, 1, 1.2), plain("#E2B23C"))
    for k, (x, z, col) in enumerate(((8.6, 5, "#F08A24"), (10, 8.2, "#E8C24A"), (8, 9.4, "#7FB04A"))):
        t.box("frutta_%d" % k, (x, 4, z), (2, 2, 2), lambda side, i, j, w, h, col=col: shade(hexc(col), 1.15 if (i, j) == (0, 1) else 1.0))
    t.box("ossa", (4.2, 4.1, 10.2), (3.6, 0.8, 1.2), plain("#EFE7D6"), turn=(0, 30, 0, (6, 4.4, 10.8)))
    for k, x in enumerate((2.6, 12.6)):
        t.box("manico_%d" % k, (x, 4.4, 7.4), (0.8, 6.4, 1.2), plain("#9A7238"))
    t.box("manico_sopra", (2.6, 10.8, 7.4), (10.8, 0.8, 1.2), plain("#C9A060"))
    return t


@thing
def crisantemi():
    """The chrysanthemums for the cemetery, in their paper, yellow and white."""
    t = Thing("crisantemi", 2303, 32)
    paper = hexc("#E8E2D2")
    t.box("carta", (5.6, -1, 6), (4.8, 7.4, 3.2), lambda side, i, j, w, h: shade(paper, 0.9 if (i + j) % 4 == 0 else 1.0), turn=(0, 0, 0, (8, 2, 7.6)))
    t.box("gambi", (6.6, 6.2, 6.8), (2.8, 2.2, 1.6), plain("#4E7A3A"))
    for k, (x, y, z, col) in enumerate(((5.2, 8, 6.2, "#E8C23A"), (8.4, 8.6, 6.4, "#F2EFE6"), (6.8, 9.8, 7.4, "#E8C23A"), (9.2, 7.8, 7.8, "#F2EFE6"))):
        t.box("fiore_%d" % k, (x, y, z), (2.6, 2.4, 2.4), lambda side, i, j, w, h, col=col: shade(hexc(col), 0.82 if (i + j) % 2 else 1.06))
    return t


@thing
def ramo_alloro():
    """A branch of laurel, as it hangs on the doors of the houses with the altar of San Giuseppe and in the hands of who goes round for the offerings."""
    t = Thing("ramo_alloro", 2304, 32)
    wood, leaf, dark = hexc("#7A5A36"), hexc("#3E6E34"), hexc("#2E5428")
    t.box("ramo", (7.4, -2, 7.2), (1.2, 13, 1.2), plain(wood))
    for k in range(7):
        y = 1.4 + k * 1.5
        side = -1 if k % 2 else 1
        t.box("foglia_%d" % k, (8 + (0.4 if side > 0 else -3.8), y, 6.9), (3.4, 1, 1.8), lambda s, i, j, w, h: dark if j == 0 else leaf,
              turn=(0, 0, 28 * side, (8, y + 0.5, 7.8)))
    t.box("cima", (7.2, 10.6, 6.9), (1.6, 2.6, 1.8), plain(leaf))
    return t


@thing
def ciaramedda():
    """The bagpipe of the Christmas novena: the bag of goatskin under the arm, the chanters and the drones of dark wood, the brass rings."""
    t = Thing("ciaramedda", 2305, 64)
    skin, fur, wood, brass = hexc("#8A6A48"), hexc("#6E5236"), hexc("#3A2618"), hexc("#C9A646")
    hair = lambda side, i, j, w, h: shade(skin if (i + 2 * j) % 5 else fur, 0.9 if (i + j) % 3 == 0 else 1.06 if (i * 7 + j) % 11 == 0 else 1.0)  # noqa: E731
    t.box("otre", (3.4, 3.4, 4), (9.2, 5.6, 7.2), hair)
    t.box("otre_sopra", (4.4, 9, 4.8), (7.2, 1.2, 5.6), hair)
    t.box("otre_sotto", (4.4, 2.4, 4.8), (7.2, 1, 5.6), hair)
    t.box("otre_lati", (2.6, 4.4, 5), (10.8, 3.6, 5.2), hair)
    t.box("soffietto", (7.2, 10, 6.8), (1.2, 4, 1.2), plain(wood), turn=(-24, 0, 0, (7.8, 10, 7.4)))
    for k, (x, length) in enumerate(((5.6, 7.4), (9.2, 6))):
        t.box("chanter_%d" % k, (x, 2.6 - length, 7), (1.2, length, 1.2), lambda side, i, j, w, h: brass if j in (0, h - 1) else wood)
    for k, (x, length, a) in enumerate(((3.6, 9, 28), (5.2, 7, 18))):
        t.box("bordone_%d" % k, (x, 8.6, 6.4), (1.2, length, 1.2), lambda side, i, j, w, h: brass if j in (0, h - 1) or j == h // 2 else wood,
              turn=(0, 0, a, (x + 0.6, 8.6, 7)))
    return t


@thing
def sciarpa_granata():
    """The scarf of who goes to the stadium on Sunday: maroon with white bands, round the neck, the two ends with their fringe down the chest. No badge, no name."""
    t = hat("sciarpa_granata", 2306, sheet=32)
    maroon, white = hexc("#7A1E2C"), hexc("#F2EEE6")

    def knit(side, i, j, w, h):
        band = white if (i // 2 + j) % 5 == 0 and side not in ("up", "down") else maroon
        return shade(band, 0.92 if (i + j) % 2 else 1.0)
    t.box("davanti", (-4.8, -0.6, -4.9), (9.6, 1.8, 0.7), knit)
    t.box("dietro", (-4.8, -0.6, 4.2), (9.6, 1.8, 0.7), knit)
    t.box("sinistra", (-4.9, -0.6, -4.2), (0.7, 1.8, 8.4), knit)
    t.box("destra", (4.2, -0.6, -4.2), (0.7, 1.8, 8.4), knit)

    def end(side, i, j, w, h):
        if j == h - 1:
            return white if i % 2 == 0 else None  # the fringe
        return white if (j // 2) % 3 == 1 else maroon
    t.box("capo_1", (-2.9, -7.2, -5.3), (1.8, 6.8, 0.5), end, turn=(0, 0, 6, (-2, -0.4, -5)))
    t.box("capo_2", (0.9, -6.4, -5.2), (1.8, 6, 0.5), end, turn=(0, 0, -4, (1.8, -0.4, -5)))
    return t


# ---------------------------------------------------------------- what one eats walking, and what one takes to a party (leftover of the second phase [NC-28])


def ring(t, name, x, y, z, r, h, paint):
    """Something round: two boxes crossed."""
    small = r * 0.62
    t.box(name + "_a", (x - r, y, z - small), (2 * r, h, 2 * small), paint)
    t.box(name + "_b", (x - small, y + 0.02, z - r), (2 * small, h - 0.04, 2 * r), paint)


@thing
def cono_gelato():
    """A cone with two flavours, pistachio and lemon, and the little plastic spoon."""
    t = Thing("cono_gelato", 2431, 64)
    wafer = lambda side, i, j, w, h: shade(hexc("#D9A55A"), 0.78 if (i + j) % 3 == 0 else 1.04)  # noqa: E731
    for k, (y, r) in enumerate(((-0.6, 0.5), (0.8, 0.9), (2.2, 1.4), (3.6, 1.9))):
        t.box("cialda_%d" % k, (8 - r, y, 7 - r), (2 * r, 1.5, 2 * r), wafer)
    cream = lambda c: lambda side, i, j, w, h: shade(hexc(c), {"up": 1.08, "down": 0.86}.get(side, 0.94 + 0.1 * ((i * 5 + j * 3) % 4 == 0)))  # noqa: E731
    ring(t, "pistacchio_1", 8, 5, 7, 2.4, 1.5, cream("#A9C46A"))
    ring(t, "pistacchio_2", 7.6, 6.5, 6.8, 1.9, 1.1, cream("#A9C46A"))
    ring(t, "limone_1", 8.7, 6.7, 7.4, 1.8, 1.6, cream("#F6EDA6"))
    ring(t, "limone_2", 8.8, 8.3, 7.4, 1.1, 0.8, cream("#F6EDA6"))
    t.box("cucchiaino", (6.2, 7.2, 8), (0.5, 3.4, 0.9), plain("#E077A8"), turn=(0, 0, 14, (6.4, 7.2, 8.4)))
    return t


@thing
def fetta_torta():
    """A slice of cake on a paper plate."""
    t = Thing("fetta_torta", 2433, 64)
    plate = lambda side, i, j, w, h: shade(hexc("#F6F4EE"), {"down": 0.84}.get(side, 1.0))  # noqa: E731
    ring(t, "piatto", 8, 2, 6, 4.6, 0.5, plate)
    sponge = lambda side, i, j, w, h: hexc("#5A3320") if side == "up" else hexc("#FBF1E4") if j in (0, 2) else shade(hexc("#D9A860"), 0.92 + 0.12 * ((i + j) % 2))  # noqa: E731
    t.box("fetta", (6.2, 2.5, 2.8), (3.6, 3.6, 6.4), sponge)
    t.box("punta", (7, 2.5, 9.2), (2, 3.58, 1.6), sponge)
    t.box("ciuffo", (7.2, 6.1, 3.4), (1.6, 1.2, 1.6), plain("#FBF1E4"))
    t.box("ciliegia", (7.5, 7.3, 3.7), (1, 1, 1), plain("#C2201C"))
    return t


def balloon(name, seed, colour):
    """A balloon on its string: it stands over the hand."""
    t = Thing(name, seed, 64)
    c = hexc(colour)

    def rubber(side, i, j, w, h):
        light = side in ("front", "left", "back", "right") and 1 <= i <= 2 and 1 <= j <= 2 and h > 4
        return shade(c, 1.5 if light else {"up": 1.18, "down": 0.72}.get(side, 1.08 - 0.05 * j))
    t.box("filo", (7.9, 2, 6.9), (0.2, 15.4, 0.2), plain("#E9E4D6"))
    t.box("nodo", (7.5, 17.2, 6.5), (1, 0.8, 1), rubber)
    ring(t, "sotto", 8, 18, 7, 2.2, 1.4, rubber)
    ring(t, "mezzo", 8, 19.4, 7, 3.6, 5.4, rubber)
    ring(t, "sopra", 8, 24.8, 7, 2.5, 1.4, rubber)
    ring(t, "cima", 8, 26.2, 7, 1.2, 0.6, rubber)
    return t


@thing
def palloncino_rosso():
    return balloon("palloncino_rosso", 2434, "#D8342C")


@thing
def palloncino_giallo():
    return balloon("palloncino_giallo", 2435, "#F2B92E")


@thing
def palloncino_azzurro():
    return balloon("palloncino_azzurro", 2436, "#2F86C8")


@thing
def cappellino_festa():
    """The paper cone of the birthdays, striped, with its pompon."""
    t = hat("cappellino_festa", 2437)
    colours = [hexc(x) for x in ("#D8342C", "#F2B92E", "#2F86C8", "#F7F1E2")]
    paper = lambda side, i, j, w, h: shade(colours[(i + j + (2 if side in ("left", "right") else 0)) % 8 // 2], {"up": 1.0, "down": 0.8}.get(side, 1.0))  # noqa: E731
    for k, (y, r) in enumerate(((7.7, 2.7), (9.3, 2.1), (10.9, 1.5), (12.5, 0.9))):
        t.box("cono_%d" % k, (-r, y, -r), (2 * r, 1.7, 2 * r), paper, swell=0.01)
    t.box("pompon", (-0.9, 14, -0.9), (1.8, 1.6, 1.8), lambda side, i, j, w, h: hexc("#F7F1E2") if (i + j) % 2 else hexc("#E077A8"))
    for n, x in enumerate((-4.3, 4.1)):
        t.box("elastico_%d" % n, (x, 0.2, -0.3), (0.2, 7.6, 0.4), plain("#F7F1E2"))
    return t


# ---------------------------------------------------------------- without a receipt, and a cake tin (leftover of the fifth phase)


@thing
def orologio_tarocco():
    """A gold watch with thirteen hours on the dial."""
    t = Thing("orologio_tarocco", 2440, 64)
    gold = lambda side, i, j, w, h: shade(hexc("#D9A93C"), {"up": 1.12, "down": 0.8}.get(side, 0.96 + 0.1 * ((i + j) % 2)))  # noqa: E731

    def dial(side, i, j, w, h):
        if side not in ("front", "back"):
            return gold(side, i, j, w, h)
        x, y = i + 0.5 - w / 2, j + 0.5 - h / 2
        far = math.hypot(x, y)
        if far > 2.9:
            return gold(side, i, j, w, h)
        return hexc("#24262B") if abs(x) < 0.6 and y <= 0.5 or abs(y) < 0.6 and 0 <= x < 2 else hexc("#F6F3E6")
    t.box("cassa", (5, 3, 6.2), (6, 6, 1.4), dial)
    t.box("corona", (11, 5.4, 6.5), (0.7, 1.2, 0.8), gold)
    for n, y in enumerate((8.8, -2.2)):
        t.box("cinturino_%d" % n, (6.2, y, 6.5), (3.6, 5.4, 0.8), lambda side, i, j, w, h: shade(hexc("#B98A2C"), 0.8 if j % 2 else 1.06))
    return t


@thing
def occhiali_tarocchi():
    """Sunglasses that come from afar: the left lens is darker than the right one."""
    t = hat("occhiali_tarocchi", 2441)
    frame = plain("#24262B")
    for n, x in enumerate((-3.6, 0.7)):
        t.box("lente_%d" % n, (x, 3.2, -4.5), (2.9, 1.9, 0.3), plain(("#152633", "#3A6A86")[n]))
        t.box("sopra_%d" % n, (x - 0.2, 5.0, -4.6), (3.3, 0.5, 0.5), frame)
    t.box("ponte", (-0.7, 4.6, -4.6), (1.4, 0.4, 0.4), plain("#D9A93C"))
    for n, x in enumerate((-4.35, 4.0)):
        t.box("stanghetta_%d" % n, (x, 4.7, -4.4), (0.35, 0.5, 5.4), frame)
    return t


@thing
def borsa_tarocca():
    """A handbag with somebody's initials, though nobody knows whose."""
    t = Thing("borsa_tarocca", 2442, 64)
    skin = lambda side, i, j, w, h: hexc("#D9A93C") if side in ("front", "back") and (i * 3 + j * 2) % 7 == 0 and 0 < j < h - 1 else shade(hexc("#8A5A34"), {"up": 1.12, "down": 0.75}.get(side, 1.0 if (i + j) % 2 else 0.95))  # noqa: E731
    t.box("corpo", (3, 0, 5), (10, 7, 4), skin)
    t.box("patta", (2.8, 4, 4.7), (10.4, 3.2, 0.5), lambda side, i, j, w, h: shade(hexc("#6E4526"), 1.05 if (i + j) % 2 else 0.95))
    t.box("fibbia", (7, 3.6, 4.4), (2, 1.6, 0.5), plain("#D9A93C"))
    for n, x in enumerate((4.2, 11)):
        t.box("manico_%d" % n, (x, 7, 6.6), (0.8, 4.4, 0.8), plain("#6E4526"))
    t.box("manico", (4.2, 11.4, 6.6), (7.6, 0.8, 0.8), plain("#6E4526"))
    return t


@thing
def cuffie_tarocche():
    """Headphones of which only the right one works."""
    t = hat("cuffie_tarocche", 2443)
    red = lambda side, i, j, w, h: shade(hexc("#B5322A"), 1.0 if (i + j) % 3 else 1.12)  # noqa: E731
    t.box("arco", (-4.9, 8.1, -0.8), (9.8, 0.9, 1.6), red)
    for n, x in enumerate((-5.4, 4.4)):
        t.box("lato_%d" % n, (x, 4.6, -0.7), (1, 4.2, 1.4), red)
        t.box("cuscino_%d" % n, (x + (0.2, -0.2)[n], 2.2, -1.7), (1, 3.2, 3.4), plain("#24262B"))
    t.box("filo", (4.7, -2.4, -0.1), (0.3, 4.6, 0.3), plain("#24262B"))
    return t


@thing
def profumo_tarocco():
    """A bottle of perfume: the name is that of a famous house, with one letter too many."""
    t = Thing("profumo_tarocco", 2444, 32)
    t.box("vetro", (5, 0, 5.4), (6, 6, 3.2), lambda side, i, j, w, h: hexc("#F6F3E6") if side == "front" and 1 <= i <= 4 and 2 <= j <= 3 else shade(hexc("#E7A8C4"), 1.3 if i == 1 and side == "front" else {"up": 1.15, "down": 0.8}.get(side, 1.0)))
    t.box("collo", (7, 6, 6.2), (2, 0.8, 1.6), plain("#D9A93C"))
    t.box("tappo", (6.2, 6.8, 5.6), (3.6, 2.4, 2.8), lambda side, i, j, w, h: shade(hexc("#D9A93C"), 1.15 if (i + j) % 2 else 0.95))
    return t


@thing
def tortiera():
    """A round cake tin with its lid: it is heavier than a cake."""
    t = Thing("tortiera", 2445, 64)
    tin = lambda side, i, j, w, h: shade(hexc("#B9C0C6"), {"up": 1.12, "down": 0.78}.get(side, 0.94 + 0.1 * (i % 3 == 1)))  # noqa: E731
    lid = lambda side, i, j, w, h: hexc("#B5322A") if side not in ("up", "down") and j == 0 else shade(hexc("#F2F0E8"), 0.96 if (i + j) % 4 == 0 else 1.03)  # noqa: E731
    ring(t, "fondo", 8, 1, 6, 5.8, 3.6, tin)
    ring(t, "coperchio", 8, 4.6, 6, 6.0, 1.4, lid)
    t.box("pomello", (7.2, 6, 5.2), (1.6, 1, 1.6), plain("#B5322A"))
    t.box("spago_1", (1.9, 1.6, 5.8), (12.2, 4.6, 0.4), lambda side, i, j, w, h: hexc("#D8B27A") if side in ("up", "down") or i in (0, w - 1) else None)
    return t


@thing
def scopa():
    """The broom of a shopkeeper who sweeps before opening (phase 22 [CO-47]): a stick, the sorghum tied with a red thread."""
    t = Thing("scopa", 2446, 64)
    straw = lambda side, i, j, w, h: None if side in ("front", "back", "left", "right") and j >= h - 1 and i % 3 == 1 else shade(hexc("#D8B45E" if i % 2 else "#BE9844"), 1.0 - 0.02 * j)  # noqa: E731
    t.box("manico", (7.5, -7, 6.5), (1, 20, 1), grain("#B98A52", "#99703E"))
    t.box("legatura", (6.2, 12.6, 5.9), (3.6, 1.8, 2.2), plain("#B5302A"))
    t.box("saggina", (5.4, 14.4, 5.5), (5.2, 3, 3), straw)
    t.box("punta", (4.4, 17.4, 5.2), (7.2, 4.6, 3.6), straw)
    return t


@thing
def chitarra():
    """The guitar of who plays at the pub (phase 22 [CO-15]): no make on it."""
    t = Thing("chitarra", 2447, 128)
    top, side_ = hexc("#D9A45A"), hexc("#8A4B26")
    wood = lambda s, i, j, w, h: shade(top, 1.04 - 0.05 * (i % 3 == 1)) if s == "front" else shade(side_, 1.05 if s == "up" else 0.92)  # noqa: E731
    t.box("fianchi", (3.2, 1, 6), (9.6, 5.6, 2.6), wood)
    t.box("fondo", (4, 0, 6.02), (8, 1, 2.56), wood)
    t.box("vita", (4.4, 6.6, 6.02), (7.2, 1.6, 2.56), wood)
    t.box("spalle", (3.9, 8.2, 6), (8.2, 4, 2.6), wood)
    t.box("cima", (4.7, 12.2, 6.02), (6.6, 0.8, 2.56), wood)
    t.box("buca", (6.6, 6.6, 5.94), (2.8, 2.8, 0.1), lambda s, i, j, w, h: hexc("#1E1712") if s == "front" else None)
    t.box("ponte", (5.8, 3, 5.6), (4.4, 0.7, 0.5), plain("#3A2618"))
    t.box("manico", (7.3, 9.6, 5.4), (1.4, 14.4, 1), lambda s, i, j, w, h: hexc("#C9CED2") if s == "front" and j % 3 == 2 else hexc("#3A2618"))
    t.box("corde", (7.55, 3.4, 5.3), (0.9, 20, 0.06), lambda s, i, j, w, h: hexc("#E9E4D2") if s == "front" else None)
    t.box("paletta", (7, 24, 5.6), (2, 3.6, 0.8), plain("#4E3220"))
    for k in range(3):
        for x in (6.2, 9):
            t.box("chiave_%d_%d" % (k, int(x)), (x, 24.5 + k * 1.1, 5.7), (0.8, 0.5, 0.5), plain("#C9CED2"))
    return t


@thing
def busta_negozio():
    """The paper bags of who has been round the shops (phase 22 [CO-11]): two, one inside the arm of the other, with a ribbon and nothing written."""
    t = Thing("busta_negozio", 2448, 64)
    for n, x, z, w, h, d, col, rib in (("a", 3.4, 4.6, 7.4, 8.6, 3.4, "#E9E0CC", "#B5302A"), ("b", 5.4, 8.2, 6.4, 7.2, 3.0, "#3E7C8A", "#F2E6C8")):
        c, r = hexc(col), hexc(rib)
        t.box("busta_" + n, (x, 0.4, z), (w, h, d), lambda side, i, j, ww, hh, c=c, r=r: None if side == "up" else r if side in ("front", "back") and j in (3, 4) else shade(c, {"front": 1.0, "back": 0.95, "down": 0.8}.get(side, 0.88)))
        t.box("velina_" + n, (x + 0.6, h - 0.2, z + 0.5), (w - 1.2, 1.4, d - 1), plain("#F7F4EC"))
        for k, zz in enumerate((z, z + d - 0.4)):
            t.box("manico_%s_%da" % (n, k), (x + 1.4, h + 0.4, zz), (0.4, 3, 0.4), plain(rib))
            t.box("manico_%s_%db" % (n, k), (x + w - 1.8, h + 0.4, zz), (0.4, 3, 0.4), plain(rib))
            t.box("manico_%s_%dc" % (n, k), (x + 1.4, h + 3.4, zz), (w - 2.8, 0.4, 0.4), plain(rib))
    return t


@thing
def zaino_soccorso():
    """The rucksack of who comes with the ambulance (phase 27): red, a white cross on its pocket, a strip that shines, carried by its handle."""
    t = Thing("zaino_soccorso", 2701, 64)
    red, dark, shine = hexc("#C8362E"), hexc("#7E1F1A"), hexc("#D8E23E")
    body = lambda side, i, j, w, h: shine if side in ("front", "back", "left", "right") and j == h - 3 else dark if j in (0, h - 1) and side not in ("up", "down") else shade(red, {"up": 1.05, "down": 0.7, "left": 0.9, "right": 0.9}.get(side, 1.0))  # noqa: E731
    t.box("corpo", (3, 0, 5), (10, 11, 5), body)
    t.box("tasca", (4, 1.6, 3.6), (8, 6, 1.4), lambda side, i, j, w, h: hexc("#F2F2EE") if side == "front" and (3 <= i <= 4 and 1 <= j <= 4 or 2 <= j <= 3 and 2 <= i <= 5) else dark if j == 0 else shade(red, 0.94))
    t.box("coperchio", (3.4, 11, 5.4), (9.2, 1.2, 4.2), lambda side, i, j, w, h: shade(red, 1.08 if side == "up" else 0.86))
    for k, x in enumerate((6, 9.2)):
        t.box("maniglia_%d" % k, (x, 12, 7), (0.8, 1.8, 0.9), plain("#26272B"))
    t.box("maniglia", (6, 13.6, 7), (4, 0.8, 0.9), plain("#26272B"))
    return t


@thing
def stampella():
    """A crutch: the grey tube with its holes, the cuff for the arm, the grip."""
    t = Thing("stampella", 2702, 64)
    t.box("asta", (7.5, 0, 7.5), (1, 20, 1), lambda side, i, j, w, h: shade(hexc("#8E979E"), 0.6 if side in ("front", "back") and j % 3 == 1 and j > 10 else 1.0))
    t.box("puntale", (7.1, -0.8, 7.1), (1.8, 1.6, 1.8), plain("#26272B"))
    t.box("impugnatura", (7.2, 14, 3.6), (1.6, 1.6, 4.6), plain("#2E6FB4"))
    t.box("braccio", (7.5, 19.6, 7.7), (1, 5.6, 1), plain("#8E979E"), turn=(-14, 0, 0, (8, 19.6, 8)))
    for k, x in enumerate((5.6, 9.6)):
        t.box("bracciale_%d" % k, (x, 23, 5.4), (0.8, 2.6, 4), plain("#2E6FB4"))
    t.box("bracciale", (5.6, 23, 9), (4.8, 2.6, 0.8), plain("#2E6FB4"))
    return t


@thing
def cuffia_sala():
    """The cap and the mask of who works in an operating theatre: only the eyes are seen."""
    t = hat("cuffia_sala", 2703)
    green, pale = hexc("#4A8C78"), hexc("#A9CFE0")
    t.box("cuffia", (-4.3, 5.6, -4.3), (8.6, 3.2, 8.8), lambda side, i, j, w, h: None if side == "down" else shade(green, 0.84 if j == h - 1 and side != "up" else 1.05 if side == "up" else 1.0 - 0.06 * (i % 2)))
    t.box("mascherina", (-3.2, 0.2, -4.7), (6.4, 3, 0.7), lambda side, i, j, w, h: shade(pale, 0.9 if j == 1 else 1.0))
    for k, x in enumerate((-4.35, 4.05)):
        t.box("elastico_%d" % k, (x, 1.6, -4.4), (0.3, 0.6, 5.6), plain("#E8EEF0"))
    return t


@thing
def casco_volo():
    """The helmet of who flies: white, round, the dark visor down to the nose, the small microphone."""
    t = hat("casco_volo", 2704)
    white, dark = hexc("#ECEEEE"), hexc("#27323C")
    t.box("calotta", (-4.7, 3.4, -4.6), (9.4, 5, 9.4), lambda side, i, j, w, h: None if side in ("down", "up") else shade(white, 0.94 if j == h - 1 else 1.0))
    t.box("cupola", (-4.1, 8.3, -4.0), (8.2, 1.4, 8.2), lambda side, i, j, w, h: None if side == "down" else (206, 60, 44) if side == "up" and i in (3, 4) else white)
    t.box("visiera", (-4.4, 3.2, -5.2), (8.8, 3.4, 0.8), lambda side, i, j, w, h: shade(dark, 1.9 if side == "front" and i + j in (3, 4) else 1.0))
    for k, x in enumerate((-5.3, 4.5)):
        t.box("cuffia_%d" % k, (x, 2, -1.6), (0.9, 4, 3.6), plain("#3A4148"))
    t.box("microfono", (-5.0, 1.2, -5.4), (0.5, 0.5, 4.4), plain("#26272B")), t.box("spugna", (-4.8, 0.9, -5.7), (2.2, 1.1, 0.9), plain("#26272B"))
    return t


@thing
def fez_bersagliere():
    """The crimson fez with its blue tassel (phase 28 [FA-13]): what they wear when they do not wear the hat."""
    t = hat("fez_bersagliere", 2801)
    red, blue = hexc("#A3182E"), hexc("#2C4F9E")
    t.box("corpo", (-3.9, 5.6, -3.9), (7.8, 3.4, 7.8), lambda side, i, j, w, h: None if side == "down" else shade(red, 1.06 if side == "up" else 0.95 if j == h - 1 else 1.0), swell=0.5)
    t.box("cima", (-3.2, 9.4, -3.2), (6.4, 0.9, 6.4), lambda side, i, j, w, h: shade(red, 1.1))
    t.box("cordone", (-0.4, 10.1, 0), (0.8, 0.6, 4.6), plain("#2C4F9E"))
    t.box("cordone_giu", (-0.4, 5.4, 4.4), (0.8, 5, 0.7), plain("#2C4F9E"))
    t.box("nappa", (-1, 2.6, 4.0), (2, 3, 1.6), lambda side, i, j, w, h: shade(blue, 1.15 if i % 2 else 0.85))
    return t


@thing
def cappello_piumato():
    """The black hat worn aslant, with its cascade of dark green feathers on the right (phase 28 [FA-13])."""
    t = hat("cappello_piumato", 2802, sheet=128)
    felt, band = hexc("#1D1E22"), hexc("#2B2C31")
    lean = (0, 0, -9, (0, 6, 0))
    t.box("tesa", (-7, 6.0, -7), (14, 0.7, 14), lambda side, i, j, w, h: disc(7.2, felt, rim=hexc("#34363C"))(side, i, j, w, h) if side in ("up", "down") else (felt if 2 < i < 11 else None), turn=lean)
    t.box("cupola", (-4.3, 6.7, -4.3), (8.6, 3, 8.6), lambda side, i, j, w, h: band if side not in ("up", "down") and j == h - 1 else shade(felt, 1.1 if side == "up" else 1.0), swell=0.2, turn=lean)
    t.box("cima", (-3.4, 9.8, -3.4), (6.8, 0.8, 6.8), lambda side, i, j, w, h: shade(felt, 1.12), turn=lean)
    greens = [hexc(c) for c in ("#1E3B2E", "#28513B", "#16302A", "#35664A", "#1B2B33")]

    def feather(k):
        def paint(side, i, j, w, h):
            # a plume seen from the side: thin at its ends, ragged along its edge
            along = j if h > w else i
            if (i * 3 + j * 5 + k) % 7 == 0 and along > 1:
                return None
            return shade(greens[(k + i // 2 + j // 2) % 5], 1.0 + 0.12 * ((i + j + k) % 2))
        return paint
    # on the right side of the head, sweeping back and down over the ear
    for k, (x, y, z, w, h, d, tilt) in enumerate(((-7.6, 4.2, -3.4, 1.2, 6.2, 5.2, 12), (-8.4, 2.4, -0.6, 1.4, 7.0, 6.0, 22), (-8.8, 0.4, 2.0, 1.2, 7.0, 5.4, 30), (-7.0, 6.8, -5.0, 1.6, 4.4, 6.0, 4), (-6.8, 1.0, 4.4, 1.6, 6.4, 4.4, 34), (-7.8, 5.6, 0.6, 2.2, 4.0, 6.6, 18))):
        t.box("piuma_%d" % k, (x, y, z), (w, h, d), feather(k), turn=(-tilt, 0, 8, (x, y + h / 2, z)))
    t.box("coccarda", (-6.0, 6.2, -4.4), (0.8, 2.4, 2.4), lambda side, i, j, w, h: hexc("#C2352B") if (i + j) % 3 == 0 else hexc("#F0EEE6") if (i + j) % 3 == 1 else hexc("#3B7A4A"))
    return t


@thing
def berretto_mimetico():
    """The soft cap of every day, in the two tones of the jacket."""
    t = hat("berretto_mimetico", 2803)
    olive, sand = hexc("#666C4E"), hexc("#A0966E")
    two = lambda side, i, j, w, h: shade(sand if (i // 2 * 5 + j // 2 * 3 + len(side)) % 5 < 2 else olive, 1.05 if side == "up" else 0.96)  # noqa: E731
    t.box("corpo", (-4, 5.6, -4), (8, 3, 8), lambda side, i, j, w, h: None if side == "down" else shade(olive, 0.85) if side != "up" and j == h - 1 else two(side, i, j, w, h), swell=0.6)
    t.box("visiera", (-3.4, 5.5, -6.8), (6.8, 0.6, 2.8), two, turn=(10, 0, 0, (0, 5.8, -4.2)))
    return t


@thing
def elmetto_esercitazione():
    """A plain round helmet, for the days of an exercise."""
    t = hat("elmetto_esercitazione", 2804)
    green = hexc("#5C6348")
    t.box("calotta", (-4.7, 4.6, -4.8), (9.4, 4, 9.6), lambda side, i, j, w, h: None if side == "down" else shade(green, 0.9 if j == h - 1 else 1.0), swell=0.1)
    t.box("cupola", (-4, 8.6, -4.1), (8, 1.3, 8.2), lambda side, i, j, w, h: None if side == "down" else shade(green, 1.08))
    t.box("bordo", (-5.1, 4.2, -5.4), (10.2, 0.7, 10.8), lambda side, i, j, w, h: shade(green, 0.82))
    for k, x in enumerate((-4.9, 4.3)):
        t.box("sottogola_%d" % k, (x, 0.2, -0.9), (0.6, 4.2, 1.4), plain("#3A3E2E"))
    # the goggles over the eyes, their band round the shell (phase 29 [AR-36, AR-39]): nobody goes where there is paint without them
    frame, pane = hexc("#26282A"), hexc("#A9CDD6")
    t.box("occhiali", (-4.3, 2.4, -5.5), (8.6, 2.6, 1.2), lambda side, i, j, w, h: shade(pane, 1.22 if (i + j) in (2, 3) else 1.0) if side == "front" and 0 < i < w - 1 and 0 < j < h - 1 else frame)
    for k, x in enumerate((-4.95, 4.55)):
        t.box("fascia_%d" % k, (x, 3.0, -4.8), (0.4, 1.4, 9.4), plain("#2E3128"))
    t.box("fascia_dietro", (-4.9, 3.0, 4.6), (9.8, 1.4, 0.4), plain("#2E3128"))
    return t


@thing
def bustina_aviere():
    """The folded cap of the airmen, dark blue."""
    t = hat("bustina_aviere", 2805)
    navy = hexc("#2C3A5E")
    t.box("corpo", (-3.6, 6.2, -4.6), (7.2, 2.2, 9.2), lambda side, i, j, w, h: None if side == "down" else shade(navy, 0.9 if j == h - 1 else 1.0), swell=0.3, turn=(0, 0, -6, (0, 6, 0)))
    t.box("piega", (-1.6, 8.4, -4.2), (3.2, 1.6, 8.4), lambda side, i, j, w, h: shade(navy, 1.12 if side == "up" else 1.0), turn=(0, 0, -6, (0, 6, 0)))
    t.box("filo", (-3.7, 7.6, -4.9), (7.4, 0.5, 0.4), plain(GOLD), turn=(0, 0, -6, (0, 6, 0)))
    return t


@thing
def berretto_marinaio():
    """The round white cap of the sailors, the dark ribbon with its two tails behind."""
    t = hat("berretto_marinaio", 2806)
    white, ribbon = hexc("#F3F2EC"), hexc("#232A40")
    t.box("nastro", (-4, 6, -4), (8, 1.6, 8), lambda side, i, j, w, h: None if side in ("up", "down") else ribbon, swell=0.7)
    t.box("piatto", (-5.2, 7.9, -5.2), (10.4, 1.5, 10.4), lambda side, i, j, w, h: shade(white, 0.86 if side == "down" else 1.0 if side == "up" else 0.95))
    for k, x in enumerate((-1.6, 0.6)):
        t.box("coda_%d" % k, (x, 2.2, 4.8), (1, 4.4, 0.3), plain("#232A40"), turn=(-8, 0, 0, (x, 6.4, 4.8)))
    return t


@thing
def sacco_marinaro():
    """The long bag of who leaves and of who comes home (phase 28 [FA-24, FA-25]): canvas, the rope at its mouth, the strap one holds it by."""
    t = Thing("sacco_marinaro", 2807, 64)
    canvas, rope = hexc("#7A7C5C"), hexc("#D8CDB0")
    t.box("corpo", (4.6, -4, 4.4), (6.8, 14, 6.8), lambda side, i, j, w, h: shade(canvas, 0.86 if j in (0, h - 1) else 1.04 if (i + j) % 5 == 0 else 1.0))
    t.box("bocca", (5.8, 10, 5.6), (4.4, 2.4, 4.4), lambda side, i, j, w, h: rope if side not in ("up", "down") and j == h - 1 else shade(canvas, 0.9))
    t.box("cinghia", (7.4, 11.6, 5.2), (1.2, 1, 5.2), plain("#4E4F3A"))
    t.box("tasca", (5.6, 0, 4.0), (4.8, 5, 0.6), lambda side, i, j, w, h: shade(canvas, 0.78 if j == 0 else 0.92))
    return t


@thing
def bandierina_carta():
    """The little paper flag the children wave: a stick, green, white and red."""
    t = Thing("bandierina_carta", 2808, 64)
    t.box("asta", (7.6, 0, 6.7), (0.7, 17, 0.7), plain("#D8B98A"))
    t.box("carta", (7.85, 9.6, 7.4), (0.25, 7, 9.6), lambda side, i, j, w, h: None if side not in ("right", "left") else (hexc("#2F8A4C") if (i if side == "left" else w - 1 - i) < w / 3 else hexc("#F4F2EA") if (i if side == "left" else w - 1 - i) < 2 * w / 3 else hexc("#C23B2E")))
    return t


@thing
def trombone():
    """The trombone of the band that runs: the long slide, the bell beside the head."""
    t = Thing("trombone", 2809, 128)
    brass, dark, light = hexc(BRASS), hexc("#A87A22"), hexc("#FFE9A0")
    tube = lambda side, i, j, w, h: light if side == "up" else shade(brass, 0.8) if side == "down" else dark if (i + j) % 7 == 6 else brass  # noqa: E731
    t.box("bocchino", (7.2, 3.8, 14.4), (1.6, 1.6, 1.4), plain("#E9D9A0"))
    t.box("coulisse_a", (7.5, 4.1, -12), (1, 1, 26.4), tube), t.box("coulisse_b", (7.5, 1.6, -12), (1, 1, 20), tube), t.box("coulisse_c", (7.5, 1.6, -13), (1, 3.5, 1), tube)
    t.box("traversa_a", (7.6, 2.4, 4), (0.8, 1.8, 0.8), tube), t.box("traversa_b", (7.6, 2.4, -6), (0.8, 1.8, 0.8), tube)
    t.box("ritorno", (10.4, 4.1, 0), (1, 1, 17), tube), t.box("curva", (7.5, 4.1, 16.4), (3.9, 1, 1), tube)
    t.box("campana_1", (9.4, 3.1, -4), (3, 3, 4), tube)
    t.box("campana_2", (8.3, 2, -6.4), (5.2, 5.2, 2.4), lambda side, i, j, w, h: dark if side == "front" and 1 <= i < w - 1 and 1 <= j < h - 1 else tube(side, i, j, w, h))
    return t


@thing
def flicorno_basso():
    """The bass flugelhorn of the band that runs (phase 28 [FA-13]): held upright before the chest, the bell to the sky, the three valves under the fingers."""
    t = Thing("flicorno_basso", 2810, 128)
    brass, dark, light = hexc(BRASS), hexc("#A87A22"), hexc("#FFE9A0")
    tube = lambda side, i, j, w, h: light if side in ("up", "left") and (i + j) % 5 == 0 else shade(brass, 0.8) if side == "down" else dark if i == w - 1 else brass  # noqa: E731
    t.box("canna_grande", (3.8, 1.4, 6.8), (2.4, 11, 2.4), tube), t.box("curva_sotto", (3.8, -0.6, 6.8), (7.4, 2, 2.4), tube), t.box("canna_destra", (9, 1.4, 6.9), (2.2, 8.4, 2.2), tube)
    t.box("campana_1", (3.2, 12.4, 6.2), (3.6, 1.8, 3.6), tube), t.box("campana_2", (2.4, 14.2, 5.4), (5.2, 1.3, 5.2), tube)
    t.box("campana_3", (1.5, 15.5, 4.5), (7, 0.9, 7), lambda side, i, j, w, h: dark if side == "up" and 1 <= i < w - 1 and 1 <= j < h - 1 else tube(side, i, j, w, h))
    t.box("ansa_a", (6.6, 2.2, 7.3), (1, 7.6, 1.4), tube), t.box("ansa_b", (6.6, 9.8, 7.3), (4.6, 1, 1.4), tube)
    for k in range(3):
        t.box("pistone_%d" % k, (6.3 + 1.2 * k, 3.4, 5.2), (0.9, 5.2, 1.4), tube), t.box("tasto_%d" % k, (6.4 + 1.2 * k, 8.6 + (0.5 if k == 1 else 0), 5.5), (0.7, 1.2, 0.8), plain("#EFE6CC"))
    t.box("traversa", (6, 5, 6), (4, 0.8, 1.2), tube), t.box("imboccatura", (9.6, 9.8, 8.4), (1, 1, 5), tube), t.box("bocchino", (9.3, 9.5, 13.4), (1.6, 1.6, 1.2), plain("#E9D9A0"))
    return t


@thing
def fucile_scuola():
    """What one learns to aim with at the training ground (phase 28 [FA-23]): a shape of wood and plastic, orange all over as the ones for teaching are, a blue plug in its mouth, a tube to look through; nothing of a real one."""
    t = Thing("fucile_scuola", 2814, 128, origin=(0, 0, 3.4))
    orange, dark, blue, wood = hexc("#E8762C"), hexc("#B4541A"), hexc("#2F6FB4"), hexc("#F0A054")
    body = lambda side, i, j, w, h: shade(orange, 1.08) if side == "up" else dark if side == "down" or i == 0 or i == w - 1 else orange  # noqa: E731
    t.box("calcio", (7.1, -1.4, 9.5), (1.8, 4.6, 6.5), body), t.box("impugnatura", (7.2, -2.0, 6.4), (1.6, 3.6, 2.2), body), t.box("corpo", (7.0, 1.6, -2), (2.0, 2.6, 12), body)
    t.box("paramano", (7.0, 1.4, -11), (2.0, 2.2, 9), lambda side, i, j, w, h: shade(wood, 0.8 if (i + j) % 4 == 0 else 1.0)), t.box("canna", (7.5, 2.0, -18), (1, 1, 7), body), t.box("tappo", (7.2, 1.7, -19.4), (1.6, 1.6, 1.6), plain("#2F6FB4"))
    t.box("cannocchiale", (7.3, 4.8, -1.4), (1.4, 1.4, 8), lambda side, i, j, w, h: blue if side in ("front", "back") else shade(hexc("#3A3F44"), 1.2 if side == "up" else 1.0)), t.box("anello_a", (7.5, 4.0, 0), (1, 1, 1), plain("#3A3F44")), t.box("anello_b", (7.5, 4.0, 4.6), (1, 1, 1), plain("#3A3F44"))
    t.box("etichetta", (6.9, 2.2, 1.6), (2.2, 1.2, 5), lambda side, i, j, w, h: hexc("#F6F2E6") if side in ("left", "right") else None)
    return t


@thing
def marcatore_vernice():
    """What one paints with at the exercise (phase 29 [AR-39]): a fat blue and orange toy, the glass bowl full of little balls on its back, a stubby mouth; nobody could take it for anything else."""
    t = Thing("marcatore_vernice", 2996, 128)
    blue, orange, dark = hexc("#3F86C9"), hexc("#F07A1E"), hexc("#2C3036")
    body = lambda side, i, j, w, h: shade(blue, 1.14) if side == "up" else shade(blue, 0.74) if side == "down" or i == 0 or i == w - 1 else blue  # noqa: E731
    trim = lambda side, i, j, w, h: shade(orange, 1.1 if side == "up" else 0.8 if side == "down" else 1.0)  # noqa: E731
    t.box("corpo", (6.4, 1.2, -4), (3.2, 3.6, 11), body), t.box("fascia_a", (6.2, 1.0, -1.4), (3.6, 4.0, 1.4), trim), t.box("fascia_b", (6.2, 1.0, 4.2), (3.6, 4.0, 1.4), trim)
    t.box("bocca", (6.8, 1.8, -10), (2.4, 2.4, 6), trim), t.box("bocca_anello", (6.4, 1.4, -11.2), (3.2, 3.2, 1.6), body), t.box("bocca_buco", (7.3, 2.3, -11.4), (1.4, 1.4, 0.4), plain("#1E2226"))
    t.box("impugnatura", (7.0, -3.0, 3.6), (2.0, 4.4, 2.6), lambda side, i, j, w, h: shade(dark, 1.3 if j % 2 else 1.0)), t.box("impugnatura_a", (7.0, -2.4, -5.6), (2.0, 3.8, 2.2), lambda side, i, j, w, h: shade(dark, 1.3 if j % 2 else 1.0))
    t.box("bombola", (6.9, -1.6, 7.0), (2.2, 2.4, 6.4), lambda side, i, j, w, h: shade(hexc("#D8DCDF"), 1.05 if side == "up" else 0.8 if side == "down" else 0.95))
    glass = hexc("#CFE3EA")
    balls = lambda side, i, j, w, h: shade(orange, 1.12) if (i * 5 + j * 3) % 7 < 3 else shade(orange, 0.86) if (i * 5 + j * 3) % 7 < 5 else glass  # noqa: E731
    t.box("collo_vaschetta", (7.2, 4.8, 0.6), (1.6, 1.0, 1.8), plain("#2C3036")), t.box("vaschetta", (5.4, 5.8, -1.8), (5.2, 3.4, 6.6), balls), t.box("vaschetta_su", (6.0, 9.2, -1.2), (4.0, 0.9, 5.4), lambda side, i, j, w, h: shade(glass, 1.0 if side != "up" else 1.05))
    t.box("coperchio", (6.6, 10.1, 0.0), (2.8, 0.5, 3.0), plain("#2C3036"))
    return t


@thing
def simulacro_lancio():
    """What the trainees throw into a marked hole (phase 29 [AR-38]): a turned piece of green wood, thinner at its throat, a white band and a number of the rack. It is made of wood all through."""
    t = Thing("simulacro_lancio", 2997, 64)
    green, wood = hexc("#5E7C46"), hexc("#C39A62")
    paint = lambda side, i, j, w, h: shade(green, 1.14 if side == "up" else 0.76 if side == "down" else 1.0 - 0.05 * (i % 2))  # noqa: E731
    t.box("pancia", (5.6, 1.6, 6.0), (4.8, 5.0, 4.0), paint), t.box("pancia_b", (6.0, 1.6, 5.6), (4.0, 5.0, 4.8), paint), t.box("fondo", (6.4, 0.8, 6.4), (3.2, 0.8, 3.2), paint), t.box("spalla", (6.4, 6.6, 6.4), (3.2, 0.9, 3.2), paint)
    t.box("fascia", (5.5, 3.4, 5.5), (5.0, 1.2, 5.0), lambda side, i, j, w, h: hexc("#F1F0EA") if side not in ("up", "down") else None)
    t.box("gola", (7.1, 7.5, 7.1), (1.8, 1.8, 1.8), lambda side, i, j, w, h: shade(wood, 0.92)), t.box("tappo", (6.5, 9.3, 6.5), (3.0, 1.2, 3.0), lambda side, i, j, w, h: shade(wood, 1.12 if side == "up" and (i + j) % 2 == 0 else 1.0))
    return t


@thing
def doppietta_aperta():
    """The gun of who waits in the country, carried as it should be (phase 29 [AR-25]): open, its barrels hanging down, so that anybody who comes by sees that there is nothing in it. The one of tools/gen_armi.py."""
    from gen_armi import two_barrels
    t = two_barrels("doppietta_aperta", True)
    t.name = "doppietta_aperta"
    return t


@thing
def cartello_torna():
    """The sign a child has made (phase 28 [FA-25]): a piece of a box on a broomstick, «TORNA PRESTO» with a heart, in felt pen."""
    t = Thing("cartello_torna", 2813, 128, origin=(0, -4, 0))
    card, stick = hexc("#CFA873"), hexc("#9A7A4E")
    font = {"T": ("111", "010", "010", "010", "010"), "O": ("111", "101", "101", "101", "111"), "R": ("110", "101", "110", "101", "101"), "N": ("101", "111", "111", "111", "101"), "A": ("010", "101", "111", "101", "101"), "P": ("110", "101", "110", "100", "100"), "E": ("111", "100", "110", "100", "111"),
            "S": ("011", "100", "010", "001", "110")}

    def face(side, i, j, w, h):
        base = shade(card, 0.94 if (i + 2 * j) % 9 == 0 else 1.0)
        if side != "front":
            return base
        for word, x0, y0, c in (("TORNA", w // 2 - 10, 3, "#23365C"), ("PRESTO", w // 2 - 12, 10, "#B23A30")):
            k, u = divmod(i - x0, 4)
            if 0 <= k < len(word) and u < 3 and 0 <= j - y0 < 5 and font[word[k]][j - y0][u] == "1":
                return hexc(c)
        a, b = i - (w // 2 - 3), j - 17
        if 0 <= a < 7 and 0 <= b < 5 and ("0110110", "1111111", "0111110", "0011100", "0001000")[b][a] == "1":
            return hexc("#D8432F")
        return base
    t.box("bastone", (7.5, -3, 7.8), (1, 16, 1), lambda side, i, j, w, h: shade(stick, 0.9 if j % 5 == 0 else 1.0))
    t.box("cartone", (-6, 12, 6.9), (28, 24, 0.9), face)
    return t


@thing
def cartello_fave():
    """The sign of one of the co-operative (phase 28 [FA-48]): the lid of a crate on a cane, «CHI PAGA?» in red paint, a bean drawn under it."""
    t = Thing("cartello_fave", 2815, 128, origin=(0, -4, 0))
    wood, cane = hexc("#C9A46C"), hexc("#B8B07A")
    font = {"C": ("111", "100", "100", "100", "111"), "H": ("101", "101", "111", "101", "101"), "I": ("111", "010", "010", "010", "111"), "P": ("110", "101", "110", "100", "100"), "A": ("010", "101", "111", "101", "101"), "G": ("111", "100", "101", "101", "111"), "?": ("110", "001", "010", "000", "010")}

    def face(side, i, j, w, h):
        base = shade(wood, 0.72 if j % 8 == 7 else 0.96 if (i * 3 + j) % 11 == 0 else 1.0)
        if side != "front":
            return base
        for word, x0, y0 in (("CHI", w // 2 - 6, 2), ("PAGA?", w // 2 - 10, 9)):
            k, u = divmod(i - x0, 4)
            if 0 <= k < len(word) and u < 3 and 0 <= j - y0 < 5 and font[word[k]][j - y0][u] == "1":
                return hexc("#B23A30")
        a, b = (i - w / 2) / 6.0, (j - 19.5) / 2.8
        return hexc("#4E8A40") if a * a + b * b < 1 else base
    t.box("canna", (7.4, -4, 7.7), (1, 17, 1), lambda side, i, j, w, h: shade(cane, 0.8 if j % 6 == 0 else 1.0))
    t.box("coperchio", (-6, 12, 6.9), (28, 24, 0.9), face)
    return t


# ---------------------------------------------------------------- the last night of the year (phase 31)

@thing
def stellina():
    """A sparkler that burns, for who has one in the street (phase 31 [CB-20]): the wire, the end of it white hot, and a star of light that one sees also where the sparks are not drawn."""
    t = Thing("stellina", 3150, 64)
    hot = lambda side, i, j, w, h: shade(hexc("#FFF4D0" if (i + j) % 2 else "#FFE2A0"), 1.0)  # noqa: E731
    t.box("filo", (7.75, 0, 6.75), (0.5, 9, 0.5), plain("#8D9299"))
    t.box("spenta", (7.6, 8.4, 6.6), (0.8, 3.6, 0.8), plain("#B9BDC2"))
    t.box("accesa", (7.5, 12, 6.5), (1, 1.6, 1), hot)
    for k, (a, b) in enumerate(((3.6, 0.35), (2.6, 0.3))):
        for n, turn in enumerate((0, 45)):
            t.box("raggio_%d%do" % (k, n), (8 - a, 12.8 - b / 2, 7 - b / 2), (2 * a, b, b), hot, turn=(0, 90 * k, turn + 22 * k, (8, 12.8, 7)))
            t.box("raggio_%d%dv" % (k, n), (8 - b / 2, 12.8 - a, 7 - b / 2), (b, 2 * a, b), hot, turn=(0, 90 * k, turn + 22 * k, (8, 12.8, 7)))
    return t


@thing
def calice():
    """A tall glass for the toast (phase 31 [CB-24]): pale, with something that shines in it."""
    t = Thing("calice", 3151, 64)
    glass = lambda side, i, j, w, h: shade(hexc("#DCEBF0"), 1.06 if side in ("front", "up") else 0.94)  # noqa: E731
    t.box("piede", (6.4, 0, 5.4), (3.2, 0.4, 3.2), glass)
    t.box("stelo", (7.7, 0.4, 6.7), (0.6, 3.6, 0.6), glass)
    t.box("dentro", (6.9, 4.4, 5.9), (2.2, 4.2, 2.2), lambda side, i, j, w, h: shade(hexc("#F2DC8A"), 1.12 if (i * 3 + j) % 4 == 0 else 1.0))
    t.box("orlo", (6.7, 8.6, 5.7), (2.6, 1.6, 2.6), lambda side, i, j, w, h: None if side == "up" else glass(side, i, j, w, h))
    t.box("coppa", (6.8, 4, 5.8), (2.4, 0.5, 2.4), glass)
    return t


@thing
def soffiatore():
    """The leaf blower of who cleans the streets (phase 31 [CB-35]): no make on it."""
    t = Thing("soffiatore", 3152, 64)
    t.box("motore", (5.4, -4.4, 4.6), (5.2, 6, 4.8), plain("#E07B2C"))
    t.box("griglia", (5.9, -3.6, 4.4), (4.2, 4, 0.3), lambda side, i, j, w, h: shade(hexc("#2A2E32"), 1.3 if j % 2 else 0.9))
    t.box("serbatoio", (6, -6, 5.2), (4, 1.7, 3.6), plain("#E8E3D2"))
    t.box("impugnatura", (7.3, 1.6, 8.8), (1.4, 3.4, 1.2), plain("#232527"))
    t.box("tubo", (6.9, 1.6, 5.8), (2.2, 11, 2.2), plain("#2A2E32"))
    t.box("bocca", (6.6, 12.6, 5.9), (2.8, 5, 1.9), plain("#3A3F44"))
    return t


@thing
def sacco_cartoni():
    """A sack one sees through, with the cardboard of the night in it (phase 31 [CB-35, CB-36])."""
    t = Thing("sacco_cartoni", 3153, 64)
    colours = ("#C2392E", "#B98C5C", "#3A6FB4", "#F0C93A", "#A9C2CC", "#A9C2CC", "#6B4A30")
    t.box("sacco", (3.6, -4, 3.4), (8.8, 10, 7.2), lambda side, i, j, w, h: shade(hexc(colours[(i // 2 * 3 + j // 2 * 5) % 7]), 0.96 if (i + j) % 3 else 1.08))
    t.box("spalla", (4.8, 6, 4.4), (6.4, 2, 5.2), plain("#C4D6DC"))
    t.box("collo", (6.8, 8, 5.8), (2.4, 2, 2.4), plain("#DCE8EC"))
    t.box("laccio", (6.6, 8.6, 5.6), (2.8, 0.7, 2.8), plain("#E07B2C"))
    return t


@thing
def fazzoletto_befana():
    """The kerchief of the Befana (phase 31 [CB-39]): red with white dots, tied under the chin; a patch on it."""
    t = hat("fazzoletto_befana", 3154, 1.08)
    cloth = lambda side, i, j, w, h: hexc("#F4F1E6") if (i * 2 + j * 3) % 7 == 0 else shade(hexc("#B5302A"), {"up": 1.1, "front": 1.0, "back": 0.86}.get(side, 0.94))  # noqa: E731
    t.box("sopra", (-4.3, 4.6, -4.3), (8.6, 3.8, 8.6), lambda side, i, j, w, h: None if side == "down" else cloth(side, i, j, w, h))
    t.box("dietro", (-4.3, -0.6, 0.4), (8.6, 5.2, 3.9), lambda side, i, j, w, h: None if side in ("up", "down", "front") else cloth(side, i, j, w, h))
    for k, x in enumerate((-4.4, 3.5)):
        t.box("lato_%d" % k, (x, -0.4, -2.6), (0.9, 5, 3), cloth)
    t.box("nodo", (-1.1, -1.4, -4.5), (2.2, 1.3, 1), cloth)
    t.box("punta_a", (-2.4, -2.8, -4.4), (1.8, 1.8, 0.6), cloth), t.box("punta_b", (0.6, -3, -4.4), (1.8, 2, 0.6), cloth)
    t.box("toppa", (1.4, 5.6, -4.5), (1.8, 1.6, 0.3), plain("#4E7A3E"))
    return t


def strings(frame, cord, rim=1):
    """The face of a racket: a frame, the strings crossed inside it, air between them."""
    def paint(side, i, j, w, h):
        if side not in ("front", "back"):
            return frame
        out = i < rim or j < rim or i >= w - rim or j >= h - rim or (i + j <= rim) or (w - 1 - i + j <= rim) or (i + h - 1 - j <= rim) or (w - 1 - i + h - 1 - j <= rim)
        return frame if out else cord if i % 2 == 0 or j % 2 == 0 else None
    return paint


@thing
def racchetta_tennis():
    """The racket of the tennis (phase 32 [NC3-109]): the grip wound round, an oval of strings; no make on it."""
    t = Thing("racchetta_tennis", 3201, 64)
    red, cord = hexc("#B23A32"), hexc("#F0EDE0")
    t.box("manico", (7.4, -4, 7.4), (1.2, 7, 1.2), lambda side, i, j, w, h: shade(hexc("#2C2A2C"), 1.25 if j % 2 else 1.0))
    t.box("tappo", (7.2, -4.6, 7.2), (1.6, 0.7, 1.6), plain("#E8E4D8"))
    t.box("cuore_a", (6.6, 2.8, 7.6), (0.8, 3.8, 0.8), plain("#B23A32"), turn=(0, 0, 16, (7, 2.8, 8)))
    t.box("cuore_b", (8.6, 2.8, 7.6), (0.8, 3.8, 0.8), plain("#B23A32"), turn=(0, 0, -16, (9, 2.8, 8)))
    t.box("ovale", (3.6, 6, 7.65), (8.8, 11, 0.7), strings(red, cord))
    return t


@thing
def racchetta_padel():
    """The short racket of the padel (phase 32 [NC3-109]): a solid face with holes, the loop round the wrist."""
    t = Thing("racchetta_padel", 3202, 64)
    blue, deep = hexc("#2D7F9E"), hexc("#1C3E54")

    def face(side, i, j, w, h):
        if side not in ("front", "back"):
            return deep
        if (i in (0, w - 1)) and (j in (0, 1, h - 1, h - 2)) or (j in (0, h - 1)) and (i in (0, 1, w - 1, w - 2)):
            return deep
        return hexc("#0E1C26") if 2 <= i < w - 2 and 2 <= j < h - 3 and i % 2 == 0 and j % 2 == 0 else hexc("#F1C644") if j == h - 2 else shade(blue, 1.0 + 0.02 * (h - j))
    t.box("manico", (7.3, -3, 7.3), (1.4, 5.4, 1.4), lambda side, i, j, w, h: shade(hexc("#26282C"), 1.3 if j % 2 else 1.0))
    t.box("laccio", (7.7, -5.4, 7.7), (0.6, 2.4, 0.6), plain("#F1C644"))
    t.box("collo", (6.4, 2.4, 7.4), (3.2, 2.2, 1.2), plain("#1C3E54"))
    t.box("piatto", (3.4, 4.4, 7.3), (9.2, 9.6, 1.4), face)
    return t


@thing
def microfono():
    """The microphone of who sings at the bar and of who asks in the street (phase 32): black, a round grille, no flag of any station."""
    t = Thing("microfono", 3203, 64)
    t.box("corpo", (7.2, -2, 7.2), (1.6, 8, 1.6), lambda side, i, j, w, h: hexc("#4A4D54") if j in (2, 3) else shade(hexc("#26272B"), 1.1 if side == "front" else 0.95))
    t.box("anello", (6.9, 6, 6.9), (2.2, 0.8, 2.2), plain("#C9CED2"))
    t.box("griglia", (6.6, 6.8, 6.6), (2.8, 3, 2.8), lambda side, i, j, w, h: hexc("#8F969C") if (i + j) % 2 else hexc("#5D6268"))
    return t


@thing
def erogatore_carburante():
    """The nozzle of the pump (phase 32 [NC3-123]): the grip and its lever, the spout that goes into the tank, the end of the hose."""
    t = Thing("erogatore_carburante", 3204, 64)
    green, dark, steel = "#2E8B4A", "#26282C", "#C9CED2"
    t.box("impugnatura", (7, 0, 8), (2, 5.4, 2.4), plain(dark), turn=(-18, 0, 0, (8, 2.6, 9)))
    t.box("leva", (7.5, 0.6, 5.6), (1, 4.6, 0.7), plain(steel), turn=(-10, 0, 0, (8, 2.6, 6)))
    t.box("corpo", (6.7, 4.8, 4.6), (2.6, 3, 6.4), lambda side, i, j, w, h: shade(hexc(green), 1.1 if side == "up" else 0.95))
    t.box("ghiera", (6.9, 5, 3.4), (2.2, 2.4, 1.4), plain(dark))
    t.box("beccuccio", (7.4, 5.4, -2), (1.2, 1.2, 5.6), plain(steel))
    t.box("punta", (7.4, 4.4, -3), (1.2, 2, 1.4), plain(steel), turn=(28, 0, 0, (8, 5.6, -2)))
    t.box("tubo", (7.3, 5.6, 11), (1.4, 1.4, 3.6), plain(dark))
    t.box("tubo_giu", (7.3, -2.6, 13.6), (1.4, 8.6, 1.4), plain(dark))
    return t


@thing
def tergivetro():
    """What one cleans a windscreen with at the pump (phase 32 [NC3-123]): a sponge on one side, a strip of rubber on the other."""
    t = Thing("tergivetro", 3205, 64)
    t.box("manico", (7.5, -4, 7.5), (1, 13, 1), lambda side, i, j, w, h: hexc("#E0B23A") if j < 9 else hexc("#3A3C40"))
    t.box("testa", (3, 9, 7.4), (10, 1.2, 1.4), plain("#3A3C40"))
    t.box("spugna", (3, 9.4, 8.6), (10, 2, 1.8), lambda side, i, j, w, h: shade(hexc("#4C8FC0"), 1.1 if (i * 3 + j) % 4 == 0 else 0.95))
    t.box("gomma", (3, 10, 6.4), (10, 1.4, 0.6), plain("#1E1F22"))
    return t


@thing
def trasportino_gatto():
    """The carrier of a cat (phase 32 [AD-56]): a box with slits, a grille, a handle; behind the grille two eyes that have understood everything."""
    t = Thing("trasportino_gatto", 3206, 64)
    shell = lambda side, i, j, w, h: shade(hexc("#C9CDD2") if j < h * 0.5 else hexc("#4F7FA8"), 0.72 if side in ("east", "west") and j in (2, 4) and 2 < i < w - 3 else 1)
    t.box("scatola", (3, 0, 1), (10, 8, 14), shell)
    t.box("grata", (4, 1, 0.6), (8, 6, 0.5), lambda side, i, j, w, h: hexc("#2A2C31") if i % 2 == 0 or j in (0, h - 1) else hexc("#14151A"))
    t.box("occhio_a", (6, 4, 0.4), (1, 1, 0.3), plain("#E7D24A"))
    t.box("occhio_b", (9, 4, 0.4), (1, 1, 0.3), plain("#E7D24A"))
    t.box("manico_a", (7.4, 8, 5), (1.2, 1.6, 1), plain("#33363B"))
    t.box("manico_b", (7.4, 8, 10), (1.2, 1.6, 1), plain("#33363B"))
    t.box("manico", (7.4, 9.4, 5), (1.2, 1, 6), plain("#33363B"))
    return t


UPRIGHT = ((0, 0, 0), (0, 3, 1), 0.55)  # stands on from the hand, as a flat thing does


def hanging(high, size, forward=0.0):
    """Hangs from the hand by a handle at that height of the model."""
    return (90, 0, 0), (0, -2 + forward, round(1 - (high - 8) * size, 2)), size


ON_HEAD = display(gui={"rotation": [24, 214, 0], "translation": [0, -2.5, 0], "scale": [0.85, 0.85, 0.85]}, head={"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]})
WORN = ("corona_alloro", "fazzoletto_befana", "berretto_guardia", "fez_bersagliere", "cappello_piumato", "berretto_mimetico", "elmetto_esercitazione", "bustina_aviere", "berretto_marinaio", "cuffia_sala", "casco_volo", "cappello_paglia", "velo_sposa", "velo_suora", "berretto_vigile", "berretto_carabiniere", "berretto_polizia", "berretto_finanza", "berretto_marina", "berretto_banda", "cappello_capitano", "elmetto_cantiere", "elmo_pompiere", "elmo_maschera", "berretto_vvf", "coperta_spalle", "berretto_lana", "cappello_viaggio", "cappellino_rosso",
        "cappellino_blu", "cappellino_arancio", "cuffie_antirumore", "cuffie_tiro", "cuffie_musica", "maschera", "sciarpa_granata", "cappellino_festa", "occhiali_tarocchi", "cuffie_tarocche")
LYING = (90, 0, 0)  # what one carries flat: its top looks up while the arm hangs
DISPLAY = {
    **{name: ON_HEAD for name in WORN},
    "paletta_vigile": display(UPRIGHT), "taccuino": display(UPRIGHT), "penna": display(((24, 0, 0), (0, 2.4, 1), 0.55)), "carte_siciliane": display(UPRIGHT), "mazza": display(((0, 0, 0), (0, 3, 1), 0.7)),
    "macchina_fotografica": display(((0, 0, 0), (-4.4, 3, 1), 0.5)), "tromba": display(((0, 0, 0), (0, 1, -3), 0.6)), "clarinetto": display(((0, 0, 0), (-3.4, 1, -2), 0.62)),
    "grancassa": display(other=((90, 0, 0), (-5, 6, 4), 0.95), hand=((90, 0, 0), (5, 6, 4), 0.95)), "borsa_avvocato": display(hanging(14.4, 0.55)), "trolley": display(hanging(21.2, 0.56)), "modellino_pala": display(((0, 0, 0), (0, 3, 1), 0.7)),
    "martelletto": display(((0, 0, 0), (0, 3.4, 1), 0.62)), "cazzuola_oro": display(((0, 0, 0), (0, 4, 1), 0.6)), "forbici_giganti": display(((0, 0, 0), (0, 5, 1), 0.8)), "timbro": display(((0, 0, 0), (0, 2.4, 1), 0.75)),
    "baule": display(((90, 0, 0), (-4.6, 5, 3), 0.72)), "baule_aperto": display(((90, 0, 0), (-4.6, 5, 3), 0.72)), "cesto_sale": display(((-90, 0, 0), (1, -1.6, 2), 0.72)), "ventaglio_carta": display(((0, 0, 0), (0, 4, 1), 0.6)),
    "tazzina": display(((35, 0, 0), (0, 3, 2), 0.5)), "fascicolo": display(((0, 0, 0), (0, 3, 1), 0.6)), "guantiera_dolci": display(((24, 0, 0), (-4.8, 4.4, 1), 0.62)), "pennello": display(((0, 0, 0), (0, 4, 1), 0.6)), "opuscolo": display(UPRIGHT), "cartina": display(((0, 0, 0), (0, 3, 1), 0.72)),
    "bastone": display(hanging(19.4, 0.62)), "stecca": display(hanging(5, 0.64)), "rete_in_spalla": display(((-90, 0, 0), (1, 0, 6), 0.62)), "portafiltro": display(((0, 0, 0), (0, 4, 1), 0.6)), "bicchiere": display(((20, 0, 0), (0, 3, 1), 0.6)),
    "pala_salinaro": display(((-64, 0, 0), (0, 1, 2), 0.95)), "zappa": display(((-64, 0, 0), (0, 1, 2), 0.95)), "cesta_uva": display(((-90, 0, 0), (1, -1.6, 2), 0.72)), "badile": display(((-64, 0, 0), (0, 1, 2), 0.95)), "flabello": display(((-64, 0, 0), (0, 1, 2), 0.95)), "ago_rete": display(UPRIGHT), "cono_calia": display(((30, 0, 0), (0, 3, 1), 0.6)), "libro": display(UPRIGHT), "panaru": display(hanging(14.2, 0.6)), "cufina_pane": display(hanging(12.2, 0.6)),
    # with the arm before the body the model's up is forward and up: these are turned until they stand
    "ciaccula": display(((20, 0, 0), (0, 3, 1), 0.66)), "cero": display(((32, 0, 0), (0, 3, 1), 0.8)), **{"ombrello_" + c: display(((32, 0, 0), (0, 2, 1), 1.05)) for c in ("nero", "rosso", "blu")}, "stendardo": display(((13, 0, 0), (0, 2, 1), 1.75)), "tamburo": display(other=((46, 0, 0), (-5, 2.4, 2.6), 0.72), hand=((46, 0, 0), (5, 2.4, 2.6), 0.72)),
    "doppietta_aperta": display(((40, -12, 0), (0.9, 1.6, -1.6), 0.8)), "marcatore_vernice": display(((-9, -17, 0), (0.6, 1.8, -1.2), 0.86)), "simulacro_lancio": display(((0, 0, 0), (0, 2.6, 0.6), 0.62)), "bacchetta": display(((0, 0, 0), (0, 3, 1), 0.6)),
    # held between both hands before the chest, as the tray of sweets is (Gesto.PORTA)
    "scatola_trasloco": display(((24, 0, 0), (-4.8, 3.0, 2.0), 0.66)), "radiocomando": display(((24, 0, 0), (-4.8, 3.4, 1.6), 0.62)),
    "tanica": display(hanging(10.6, 0.62)), "estintore_mano": display(hanging(14.6, 0.62)), "termocamera": display(hanging(13.6, 0.6)), "lancia_vvf": display(((0, 0, 0), (0, 2.6, 0.5), 0.8)), "coperta_ignifuga": display(((0, 0, 0), (-4.4, 1.5, 0.5), 0.85)), "sacchetto_farmacia": display(hanging(8.6, 0.6)), "borsa_spesa": display(hanging(12.4, 0.66)), "cassetta_pane": display(((24, 0, 0), (-4.8, 3.0, 2.0), 0.66)), "secchio_calcinacci": display(hanging(12.7, 0.62)),
    "borsa_postino": display(hanging(13.0, 0.62)), "sacco_marinaro": display(hanging(12.0, 0.72)), "bandierina_carta": display(((14, 0, 0), (0, 3, 1), 0.7)), "fucile_scuola": display(((-9, -17, 0), (1.49, 1.14, -5.29), 0.9)), "trombone": display(((0, 0, 0), (0, 1, -3), 0.62)), "flicorno_basso": display(((30, 0, 0), (-3.2, 1.6, 0.6), 0.86)), "cartello_torna": display(((13, 0, 0), (0, 5.12, 1.72), 0.8)), "cartello_fave": display(((13, 0, 0), (0, 5.12, 1.72), 0.8)), "zaino_soccorso": display(hanging(14.0, 0.6)), "stampella": display(hanging(14.8, 0.72)),
    "bouquet": display(((24, 0, 0), (-3.4, 3.2, 1.6), 0.72)), "cestino_petali": display(hanging(9.4, 0.66)),
    "cannistru": display(hanging(11.2, 0.62)), "crisantemi": display(((24, 0, 0), (0, 3, 1), 0.7)), "ramo_alloro": display(((14, 0, 0), (0, 3, 1), 0.72)),
    "ciaramedda": display(((60, 0, 0), (-3.6, 4.4, 2.4), 0.78)),
    "scopa": display(((-64, 0, 0), (0, 1, 2), 0.95)), "chitarra": display(((8, 0, 52), (-2.6, 5.4, 2.6), 0.62)), "busta_negozio": display(hanging(11.4, 0.6)),
    "orologio_tarocco": display(UPRIGHT), "borsa_tarocca": display(hanging(11.8, 0.62)), "profumo_tarocco": display(((20, 0, 0), (0, 3, 1), 0.6)), "tortiera": display(((24, 0, 0), (-4.8, 3.6, 1.6), 0.66)),
    # at the mouth when the arm goes up (Gesto.MANGIA)
    "cono_gelato": display(((-18, 0, 0), (0, 3, 1), 0.62)), "fetta_torta": display(((24, 0, 0), (0, 3, 2), 0.6)),
    **{"palloncino_" + c: display(hanging(2, 0.72)) for c in ("rosso", "giallo", "azzurro")},
    # who plays, who sings, who fills a tank (phase 32)
    "racchetta_tennis": display(((-8, 0, 0), (0, 4.6, 0.8), 0.72)), "racchetta_padel": display(((-8, 0, 0), (0, 4.2, 0.8), 0.66)), "microfono": display(((-18, 0, 0), (0, 2.6, 1), 0.6)),
    "erogatore_carburante": display(((-52, 0, 0), (0, 2.4, 0.6), 0.62)), "tergivetro": display(((-20, 0, 0), (0, 3.4, 1), 0.72)), "trasportino_gatto": display(hanging(10, 0.62)),
    # the last night of the year: before the body with the arm up, along the leg, low over the ground
    "stellina": display(((32, 0, 0), (0, 3, 1), 0.8)), "calice": display(((20, 0, 0), (0, 3, 1), 0.6)), "soffiatore": display(((-64, 0, 0), (0, 1, 2), 0.9)), "sacco_cartoni": display(hanging(9.4, 0.72)),
}

if __name__ == "__main__":
    names = sys.argv[1:] or list(MADE)
    os.makedirs(ITEMS, exist_ok=True)
    mcp = Mcp()
    try:
        for name in names:
            t = MADE[name]()
            t.carry(mcp)
            t.img.save(os.path.join(ITEMS, name + ".png"))
        print(len(names), "things through the MCP")
    finally:
        mcp.close()
