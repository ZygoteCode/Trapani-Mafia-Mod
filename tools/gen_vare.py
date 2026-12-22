#!/usr/bin/env python3
"""
The vare of the processions of Trapani (docs/EVENTS.md): what the men carry on their shoulders through the old town. From photographs of the
real ones: the gilded base with its mouldings, the cushion of flowers all round it, the four great candles with their bows, the drape of
velvet with the fringe of gold, the long poles with the silver caps. The sacred images are not reproduced: in their place there are figures
covered by a cloth, violet as in the days of the Passion, as many and as large as the statues under them. Painted and put together here
box by box, made into one project and exported by the Blockbench MCP; each group has a sheet of its own, with its velvet, its flowers, its cloth.

    python -P -E tools/gen_vare.py            project (art/blockbench/processioni), export, textures, VaraMesh.java, the table of the groups
    python -P -E tools/gen_vare.py out.png    and a sheet with some of them

Twenty-four pixels to the metre; the front looks north (-z), the ground is at 0. The renderer knows the scale.
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import Figure, geometry, hexc, mix, shade  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "events", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "vara")
JAVA = os.path.join(FEATURE, "java", "it", "trapanimafia", "events", "client", "VaraMesh.java")
SHEET, HIGH = 512, 512

GOLD, LIGHT, DEEP, DARK = hexc("#D9A83E"), hexc("#F6DC86"), hexc("#A87826"), hexc("#6E4B16")
SILVER, WAX, WOOD = hexc("#CBD0D6"), hexc("#F3EAD2"), hexc("#7A5230")
LEAF, LEAF_2 = hexc("#2F5B2C"), hexc("#477B3A")

# group: (velvet of the drape, cloth over the figures, colours of the flowers from the front to the back, what stands on it)
VIOLET, WINE, NIGHT = "#5C2E74", "#6A2346", "#46326E"
WHITE, YELLOW, RED, PINK, LILAC, ORANGE, BLUE = "#F4F1E6", "#F0CC3C", "#B3202E", "#E796B0", "#8D5AA6", "#E88A34", "#5F78C4"
THREE, FOUR = "centro destra sinistra", "centro destra sinistra basso"
GROUPS = {
    "separazione": ("#1E1C22", VIOLET, (WHITE, WHITE, WHITE), THREE),
    "lavanda": ("#17294A", VIOLET, (WHITE, YELLOW, WHITE), "centro basso dietro"),
    "orto": ("#1D3A24", NIGHT, (WHITE, YELLOW, ORANGE), "destra basso dietro"),
    "arresto": ("#1E1C22", VIOLET, (RED, WHITE, RED), THREE),
    "cedron": ("#15304E", NIGHT, (WHITE, BLUE, WHITE), FOUR),
    "hanna": ("#1D3A24", WINE, (YELLOW, ORANGE, RED), THREE),
    "negazione": ("#3A1626", VIOLET, (PINK, WHITE, PINK), "centro destra"),
    "erode": ("#17294A", WINE, (YELLOW, WHITE, YELLOW), THREE),
    "flagellazione": ("#1E1C22", VIOLET, (WHITE, RED, YELLOW), THREE),
    "spine": ("#4A1420", VIOLET, (RED, RED, WHITE), THREE),
    "ecce_homo": ("#2B1C14", WINE, (RED, YELLOW, RED), THREE),
    "sentenza": ("#4A1420", NIGHT, (WHITE, RED, WHITE), FOUR),
    "calvario": ("#1E1C22", VIOLET, (RED, WHITE, LILAC), "croce_china basso destra sinistra"),
    "spogliazione": ("#2A1E48", WINE, (LILAC, WHITE, LILAC), THREE),
    "croce": ("#2B1C14", NIGHT, (WHITE, ORANGE, WHITE), "croce_china destra sinistra"),
    "costato": ("#1E1C22", VIOLET, (WHITE, LILAC, RED), "croce destra sinistra"),
    "deposizione": ("#3A1626", NIGHT, (PINK, WHITE, LILAC), "croce basso destra"),
    "trasporto": ("#1E1C22", VIOLET, (WHITE, WHITE, YELLOW), "centro destra sinistra basso dietro"),
    "urna": ("#4A1420", WINE, (WHITE, RED, WHITE), "urna"),
    "addolorata": ("#16151A", "#1B1A20", (WHITE, WHITE, WHITE), "centro"),
    # the other processions of the year
    "massari": ("#2A1E48", VIOLET, (WHITE, LILAC, WHITE), "quadro"),
    "popolo": ("#1D3A24", WINE, (WHITE, PINK, WHITE), "quadro"),
    "risorto": ("#E8E2D2", "#EFEADB", (WHITE, YELLOW, WHITE), "centro"),
    "alberto": ("#4E3622", "#C9BCA0", (WHITE, YELLOW, WHITE), "centro ruote"),
    "madonna": ("#2C5C9C", "#86B4DC", (WHITE, PINK, WHITE), "centro baldacchino"),
    "paola": ("#3B2A1E", "#5B4330", (YELLOW, RED, YELLOW), "centro ruote"),
    # those of the towns of the province, by who the patron is: a saint, a woman saint, the Madonna, the Crucifix
    "santo": ("#7A1F26", "#D9CDB2", (RED, WHITE, YELLOW), "centro"),
    "santa": ("#7E3A58", "#EBD8D2", (PINK, WHITE, PINK), "centro"),
    "maria": ("#2B4F8A", "#C6D9EC", (WHITE, PINK, WHITE), "centro baldacchino"),
    "crocifisso": ("#3A1626", "#8A2A34", (RED, WHITE, RED), "croce"),
}


EMBLEMS = {  # what each guild works with, embroidered in gold: eleven stitches by nine
    "anello": ["    ggg    ", "   ggggg   ", "    ggg    ", "   g   g   ", "  g     g  ", "  g     g  ", "  g     g  ", "   g   g   ", "    ggg    "],
    "pesce": ["           ", "    gggg   ", "g  gggggg  ", "gg gggg gg ", "ggggggggggg", "gg ggggggg ", "g  gggggg  ", "    gggg   ", "           "],
    "carciofo": ["     g     ", "    ggg    ", "   g g g   ", "  ggggggg  ", "  g g g g  ", "  ggggggg  ", "   ggggg   ", "    ggg    ", "     g     "],
    "incudine": ["           ", " gggggggggg", "ggggggggggg", "  gggggggg ", "     gggg  ", "     ggg   ", "    ggggg  ", "   ggggggg ", "           "],
    "ancora": ["     g     ", "    g g    ", "  ggggggg  ", "     g     ", "g    g    g", "gg   g   gg", " gg  g  gg ", "  ggggggg  ", "    ggg    "],
    "uva": ["     gg    ", "    g gg   ", "  gg gg gg ", "  gg gg gg ", "   gg gg   ", "   gg gg   ", "     gg    ", "     gg    ", "           "],
    "pettine": ["           ", "ggggggggggg", "g g g g g g", "g g g g g g", "g g g g g g", "           ", " gg     gg ", "g  ggggg  g", " gg     gg "],
    "polpo": ["    ggg    ", "   ggggg   ", "   g g g   ", "   ggggg   ", " ggggggggg ", "g g g g g g", "g g g g g g", " g  g g  g ", "           "],
    "cazzuola": ["        gg ", "       gg  ", "  ggg gg   ", " gggggg    ", " ggggggg   ", "ggggggg    ", "gggggg     ", "gggg       ", "gg         "],
    "spiga": ["     g     ", "   g g g   ", "   ggggg   ", "  g  g  g  ", "  ggggggg  ", "  g  g  g  ", "  ggggggg  ", "     g     ", "     g     "],
    "scarpa": ["  gg       ", "  ggg      ", "  gggg     ", "  ggggg    ", "  ggggggg  ", "  gggggggg ", "  ggggggggg", "  gg  ggggg", "           "],
    "bue": ["g         g", "gg       gg", " ggggggggg ", "   ggggg   ", "   g g g   ", "   ggggg   ", "    ggg    ", "    g g    ", "    ggg    "],
    "stella": ["     g     ", "     g     ", "  g ggg g  ", "   ggggg   ", "ggggggggggg", "   ggggg   ", "  g ggg g  ", "     g     ", "     g     "],
    "forbici": ["gg       gg", " gg     gg ", "  gg   gg  ", "   gg gg   ", "    ggg    ", "   gg gg   ", " ggg   ggg ", "g  g   g  g", " gg     gg "],
    "sega": ["        ggg", "ggggggggg g", "gggggggg  g", "gggggggg  g", "g g g gg gg", "        gg ", "           ", "  ggggggg  ", "  ggggggg  "],
    "pennello": ["       ggg ", "      gggg ", "      ggg  ", "     gg    ", "    gg     ", "   gg      ", "  gg       ", " gg        ", "gg         "],
    "ago": ["g        gg", " g      g g", " g     ggg ", "  g   gg   ", "  g  gg    ", "   ggg     ", "   gg      ", "  g  g   g ", " g    ggg  "],
    "mulino": ["g    g    g", " gg  g  gg ", "   ggggg   ", "gggggggggg ", "   ggggg   ", " gg ggg gg ", "g   ggg   g", "    ggg    ", "   ggggg   "],
    "grano": ["  g  g  g  ", " gg ggg gg ", "  g  g  g  ", " gg ggg gg ", "  g  g  g  ", "   g g g   ", "    ggg    ", "   ggggg   ", "    g g    "],
    "tazza": ["   g  g    ", "    g  g   ", "   g  g    ", " ggggggggg ", " ggggggg  g", " ggggggg g ", " ggggggggg ", "  ggggg    ", "ggggggggg  "],
    "giglio": ["     g     ", "    ggg    ", " g  ggg  g ", "gg  ggg  gg", "gg  ggg  gg", " ggggggggg ", "    ggg    ", "   ggggg   ", "    g g    "],
}
OF = {"separazione": "anello", "lavanda": "pesce", "orto": "carciofo", "arresto": "incudine", "cedron": "ancora", "hanna": "uva", "negazione": "pettine", "erode": "polpo", "flagellazione": "cazzuola", "spine": "spiga", "ecce_homo": "scarpa",
      "sentenza": "bue", "calvario": "stella", "spogliazione": "ago", "croce": "sega", "costato": "pennello", "deposizione": "forbici", "trasporto": "mulino", "urna": "grano", "addolorata": "tazza", "popolo": "uva", "massari": "ancora", "paola": "ancora"}


def velvet(colour, seed, emblem="giglio"):
    """The drape: folds that fall, a fringe of gold at the bottom and its cord above it, and the emblem of the guild in a garland."""
    c, drawn = hexc(colour), EMBLEMS[emblem]

    def paint(side, i, j, w, h):
        if side in ("up", "down"):
            return None
        if j == h - 1:
            return GOLD if i % 2 else None
        if j == h - 2:
            return DEEP if i % 2 else GOLD
        if j == h - 5:
            return LIGHT if i % 3 else GOLD
        fold = math.sin(i * 0.72 + seed) * 0.16 + math.sin(i * 0.31 + seed * 2 + j * 0.05) * 0.1
        c2 = shade(c, 1.06 + fold - 0.006 * j)
        # the embroidery on the middle of each side, between two branches
        x, y = i - (w - 11) // 2, j - 6
        if 0 <= y < 9 and 0 <= x < 11 and drawn[y][x] == "g":
            return shade(GOLD, 0.96 + 0.12 * ((i + j) % 2))
        r = math.hypot((i - (w - 1) / 2) / 10.5, (j - 10.5) / 7.6)
        if 0.9 < r < 1.06 and j > 5 and (i + j) % 3:
            return shade(GOLD, 0.8)
        return c2
    return paint


def cloth(colour, seed, hem=False, base=0):
    """
    The cloth over a figure: folds that fall from the shoulders and open going down, dark in the hollows, the light on the crests; base is how
    far below the neck the box begins, so that the folds of one go on in the next. The last row is in shreds when it is the hem.
    """
    c = hexc(colour)

    def paint(side, i, j, w, h):
        if side == "down":
            return shade(c, 0.55)
        if side == "up":
            return shade(c, 1.2 - 0.035 * math.hypot(i - (w - 1) / 2, j - (h - 1) / 2))
        if hem and j == h - 1 and (i * 7 + seed) % 3 == 0:
            return None
        k = (i - (w - 1) / 2) / (1 + 0.012 * (base + j))
        fold = math.sin(k * 1.15 + seed * 1.7 + {"front": 0, "right": 1.3, "left": 2.1, "back": 3.0}[side])
        light = 1.0 + (0.2 * fold if fold > 0 else 0.34 * fold) + 0.06 * math.sin(k * 0.5 + (base + j) * 0.09 + seed)
        return shade(c, light * {"front": 1.06, "back": 0.9}.get(side, 0.98) * (1.04 - 0.0035 * (base + j)))
    return paint


def gilt(kind):
    """Gilded wood: a bead, a row of leaves, a smooth moulding."""
    def paint(side, i, j, w, h):
        if side in ("up", "down"):
            return DEEP if side == "up" else DARK
        if kind == "foglie":
            k = i % 6
            return LIGHT if (k, j) in ((2, 0), (3, 1), (1, 1), (2, 2)) else GOLD if k in (1, 2, 3) else DARK if j == h - 1 else DEEP
        if kind == "perle":
            return LIGHT if i % 2 and j == 0 else GOLD if j == 0 else DEEP
        return LIGHT if j == 0 else GOLD if j < h - 1 else DEEP
    return paint


def leaves(side, i, j, w, h):
    n = (i * 13 + j * 7 + i * j * 3) % 11
    return shade(LEAF_2 if n < 4 else LEAF, 0.75 + 0.05 * (n % 5) + (0.1 if side == "up" else 0))


def petals(colours, seed):
    """Blossoms two pixels wide, thick as on the day they were put there; the colours follow one another along the cushion."""
    tones = [hexc(c) for c in colours]

    def paint(side, i, j, w, h):
        if side == "down":
            return None
        a, b = i // 2, j // 2
        n = (a * 31 + b * 17 + a * b * 5 + seed * 7 + len(side) * 3) % 23
        if n < 5:
            return None
        c = tones[(a * 3 // max(1, w // 2)) % len(tones)] if side in ("front", "back") else tones[min(len(tones) - 1, a * len(tones) // max(1, (w + 1) // 2))]
        if n == 7:
            c = tones[(seed + a) % len(tones)]
        heart = i % 2 == 0 and j % 2 == 0 and n > 14
        return shade(mix(c, hexc("#E9C24A"), 0.55) if heart else c, 0.82 + 0.05 * (n % 6))
    return paint


def wax(side, i, j, w, h):
    return shade(WAX, 1.04 if side == "up" else 0.9 if (i * 5 + j) % 9 == 3 else 1.0)


def flame(side, i, j, w, h):
    if side in ("up", "down"):
        return hexc("#FFE48A")
    return (None if i == 0 and w > 1 else hexc("#FFB238")) if j == 0 else hexc("#FFF3B8") if j >= h - 2 else hexc("#FFCF5A")


def wood(side, i, j, w, h):
    along = j if h > w else i
    return shade(WOOD, 1.0 + 0.1 * math.sin(along * 0.9) - (0.14 if side == "down" else 0))


def disc(inner):
    """A wheel of a cart, spokes and rim, seen from the side."""
    def paint(side, i, j, w, h):
        if side not in ("right", "left"):
            return None
        x, y = i - (w - 1) / 2, j - (h - 1) / 2
        r, a = math.hypot(x, y), math.atan2(y, x)
        if r > w / 2:
            return None
        if r > w / 2 - 2:
            return hexc("#8A2F26") if int((a + math.pi) * 6) % 2 else hexc("#D9A83E")
        if r < 3:
            return LIGHT
        return hexc("#C8452E") if min(abs(math.sin(a * 4)), 1) < 0.28 else (None if not inner else DARK)
    return paint


def figure_under(f, bone, seed, colour, tall=1.0, wide=1.0, low=False, arm=0):
    """
    Somebody under the cloth: the head bent a little, the cloth that slopes from it to the shoulders and falls from them, open on the ground;
    arm is the side where an arm held out lifts it, 1 the right one and -1 the left. The bone is at the feet.
    """
    (_, (x, y, z), *_) = f.bones[bone]
    legs = 17 if low else round(38 * tall)

    def part(where, name, size, at, base, hem=False):
        w, h, d = size
        w, d = max(2, round(w * wide)), max(2, round(d * wide))
        f.box(where, bone + "_" + name, (x - w / 2 + at[0], y + at[1], z - d / 2 + at[2]), (w, h, d), cloth(colour, seed, hem, base))
    part(bone, "orlo", (20, 6, 17), (0, 0, 0), legs - 4, True)
    part(bone, "falda", (18, legs - 18 if not low else 7, 14), (0, 5, 0), 18)
    part(bone, "corpo", (16, 18 if not low else 8, 11), (0, legs - 14 if not low else 11, 0), 2)
    part(bone, "spalle", (14, 3, 9), (0, legs + (4 if not low else 2), 0), 0)
    neck = legs + (5 if not low else 3)
    head = f.bone(bone + "_testa", (x, y + neck, z), bone, (9, 0, 4 if arm >= 0 else -4))
    part(head, "testa", (9, 9, 9), (0, neck + 2, -1), 0)
    part(head, "capo", (7, 1, 7), (0, neck + 11, -1), 0)
    # from the head to the shoulders, before and behind, to the right and to the left
    for side, k in (("destra", 1), ("sinistra", -1)):
        b = f.bone(bone + "_spiovente_" + side, (x + 3.6 * k * wide, y + neck + 9.5, z), bone, (0, 0, 22 * k))
        f.box(b, bone + "_pezza_" + side, (x + 3.6 * k * wide - 1, y + neck - 2, z - 4 * wide - 1), (2, 12, max(2, round(8 * wide))), cloth(colour, seed + 2, False, 0))
    for side, k in (("davanti", -1), ("dietro", 1)):
        b = f.bone(bone + "_spiovente_" + side, (x, y + neck + 9, z + (3.4 * k - 0.8) * wide), bone, (-13 * k, 0, 0))
        f.box(b, bone + "_pezza_" + side, (x - 5 * wide, y + neck - 4, z + (3.4 * k - 0.8) * wide - 1), (max(2, round(10 * wide)), 13, 2), cloth(colour, seed + 1, False, 0))
    if arm:  # the cloth that hangs from an arm held out
        f.box(bone, bone + "_ala", (x + (8 * arm - 1.5) * wide, y + neck - 16 if not low else y + 4, z - 9 * wide), (3, 15 if not low else 10, max(2, round(10 * wide))), cloth(colour, seed + 3, True, 4))
        f.box(bone, bone + "_gomito", (x + (6.4 * arm - 2.5) * wide, y + neck - 2, z - 9 * wide), (5, 3, max(2, round(10 * wide))), cloth(colour, seed + 4, False, 0))


def halves(f, bone, name, at, size, paint, swell=0):
    """A long box as two, one behind the other with the same painting: half the room on the sheet."""
    (x, y, z), (w, h, d) = at, size
    f.box(bone, name, at, (w, h, d // 2), paint, swell)
    f.box(bone, name + "_bis", (x, y, z + d // 2), (w, h, d // 2), None, swell, like=name)


def vara(name):
    """One of the groups: every one has the same boxes in the same places of the sheet, so that one project does for all; only the paint changes."""
    drape, veil, flowers, _ = GROUPS[name]
    f = Figure(5200, SHEET, HIGH, 0.035)
    f.bone("vara", (0, 34, 0))
    # the poles, the bars that join them, the drape
    for side, x in (("right", 25.5), ("left", -28.5)):
        f.box("vara", "asta_" + side + "_1", (x, 34, -62), (3, 3, 62), wood, like=None if side == "right" else "asta_right_1")
        f.box("vara", "asta_" + side + "_2", (x, 34, 0), (3, 3, 62), wood, like="asta_right_1")
        for end, z in (("davanti", -64), ("dietro", 62)):
            f.box("vara", "puntale_%s_%s" % (end, side), (x - 0.5, 33.5, z), (4, 4, 2), lambda s, i, j, w, h: LIGHT if (i, j) == (1, 1) else SILVER, like=None if (side, end) == ("right", "davanti") else "puntale_davanti_right")
    for k, z in enumerate((-30, -1, 28)):
        f.box("vara", "traversa_%d" % k, (-29, 33.6, z), (58, 2, 3), wood, like=None if k == 0 else "traversa_0")
    halves(f, "vara", "manto", (-23, 9, -39), (46, 27, 78), velvet(drape, 3, OF.get(name, "giglio")))
    # the gilded base, its corners cut
    halves(f, "vara", "zoccolo", (-25, 36, -37), (50, 2, 74), gilt("liscia"))
    halves(f, "vara", "gola", (-22, 38, -38), (44, 4, 76), gilt("foglie"))
    halves(f, "vara", "toro", (-26, 42, -38), (52, 2, 76), gilt("liscia"))
    halves(f, "vara", "piano", (-23, 44, -39), (46, 2, 78), gilt("perle"))
    for end, z in (("davanti", -41), ("dietro", 37)):
        f.box("vara", "zoccolo_" + end, (-21, 36, z), (42, 2, 4), gilt("liscia"), like=None if end == "davanti" else "zoccolo_davanti")
        f.box("vara", "toro_" + end, (-22, 42, z - 1 if z < 0 else z + 1), (44, 2, 4), gilt("liscia"), like=None if end == "davanti" else "toro_davanti")
    for end, z in (("davanti", -43), ("dietro", 42)):
        f.box("vara", "cartiglio_" + end, (-7, 36.5, z), (14, 8, 1), lambda s, i, j, w, h: None if s in ("front", "back") and (i in (0, w - 1) and j in (0, 1, h - 1)) else LIGHT if j == 0 or (i + j) % 5 == 0 else SILVER if 1 < i < w - 2 and 1 < j < h - 2 else GOLD,
              like=None if end == "davanti" else "cartiglio_davanti")
    # the cushion of flowers: the green, and the blossoms a little over it
    for what, paint, swell in (("verde", leaves, 0), ("fiori", None, 0.7)):
        for end, z in (("davanti", -38), ("dietro", 27)):
            f.box("vara", "%s_%s" % (what, end), (-22, 46, z), (44, 7, 11), paint or petals(flowers, 2 if end == "davanti" else 5), swell)
        for side, x in (("right", 13), ("left", -22)):
            halves(f, "vara", "%s_%s" % (what, side), (x, 46, -27), (9, 7, 54), paint or petals(flowers, 3 if side == "right" else 8), swell)
    rng = random.Random(77)
    for k in range(26):  # the bunches that stand out of it
        a = k / 26 * 2 * math.pi
        x, z = math.cos(a) * 18 + rng.uniform(-2, 2), math.sin(a) * 33 + rng.uniform(-2, 2)
        size = (rng.choice((4, 5, 6)), rng.choice((3, 4, 5, 6)), rng.choice((4, 5)))
        f.box("vara", "mazzo_%d" % k, (round(x - size[0] / 2, 1), 51.5, round(z - size[2] / 2, 1)), size, lambda s, i, j, w, h, p=petals(flowers[k % 3:] + flowers[:k % 3], k): p(s, i, j, w, h) or leaves(s, i, j, w, h))
    halves(f, "vara", "suolo", (-13, 46, -27), (26, 3, 54), lambda s, i, j, w, h: shade(hexc("#6B5334"), 0.85 + 0.05 * ((i * 5 + j * 3) % 7)))
    # the great candles, with their bows; the flames are a bone of their own, lit also in the dark
    f.bone("fiamme", (0, 34, 0), "vara")
    for k, (x, z) in enumerate(((18, -32), (-18, -32), (18, 32), (-18, 32))):
        f.box("vara", "cero_%d" % k, (x - 1.5, 50, z - 1.5), (3, 24, 3), wax, like=None if k == 0 else "cero_0")
        f.box("vara", "fiocco_%d" % k, (x - 2.5, 57, z - 2.5), (5, 3, 5), lambda s, i, j, w, h: shade(hexc("#A51E2C"), 0.85 if (i + j) % 3 == 0 else 1.05), like=None if k == 0 else "fiocco_0")
        f.box("vara", "nastro_%d" % k, (x - 1, 50, z - 2.4), (2, 8, 0), lambda s, i, j, w, h: shade(hexc("#A51E2C"), 0.9 + 0.1 * i), like=None if k == 0 else "nastro_0")
        f.box("fiamme", "fiamma_%d" % k, (x - 1, 74.5, z - 1), (2, 5, 2), flame, like=None if k == 0 else "fiamma_0")
    # who is under the cloth
    for bone, pivot, turn in (("centro", (0, 49, 2), None), ("destra", (13, 49, -10), (0, 14, -3)), ("sinistra", (-13, 49, 9), (0, -10, 3)), ("basso", (-5, 49, -19), (6, 20, 0)), ("dietro", (6, 49, 19), (0, -24, 0))):
        f.bone("velo_" + bone, pivot, "vara", turn)
    figure_under(f, "velo_centro", 11, veil)
    figure_under(f, "velo_destra", 12, veil, 0.94, 0.88, arm=-1)
    figure_under(f, "velo_sinistra", 13, veil, 0.98, 0.88, arm=1)
    figure_under(f, "velo_basso", 14, veil, 0.95, 0.88, low=True, arm=1)
    figure_under(f, "velo_dietro", 15, veil, 0.9, 0.84)
    for bone, turn in (("velo_croce", None), ("velo_croce_china", (-28, 0, 0))):
        first = bone == "velo_croce"
        f.bone(bone, (0, 49, 8), "vara", turn)
        f.box(bone, bone + "_palo", (-3, 49, 5), (6, 48, 6), cloth(veil, 4), like=None if first else "velo_croce_palo")
        f.box(bone, bone + "_braccia", (-17, 82, 5.5), (34, 6, 5), cloth(veil, 5), like=None if first else "velo_croce_braccia")
        f.box(bone, bone + "_caduta", (-15, 62, 6.5), (30, 20, 3), lambda s, i, j, w, h: None if s in ("front", "back") and j > 4 + 14 * abs(math.sin(i * 0.42)) else cloth(veil, 6)(s, i, j, w, h), like=None if first else "velo_croce_caduta")
        f.box(bone, bone + "_base", (-6, 49, 1), (12, 5, 14), lambda s, i, j, w, h: shade(hexc("#6B5334"), 0.9 + 0.06 * ((i + j * 2) % 4)), like=None if first else "velo_croce_base")
    f.bone("velo_urna", (0, 49, 0), "vara")
    halves(f, "velo_urna", "urna_piede", (-12, 49, -24), (24, 3, 48), gilt("foglie"))
    halves(f, "velo_urna", "urna_cassa", (-13, 52, -25), (26, 11, 50), cloth(veil, 7, True))
    halves(f, "velo_urna", "urna_coperchio", (-10, 63, -22), (20, 5, 44), cloth(veil, 8))
    halves(f, "velo_urna", "urna_colmo", (-5, 68, -16), (10, 3, 32), cloth(veil, 9))
    # the two paintings: a frame of silver, the cloth before them
    f.bone("velo_quadro", (0, 49, 0), "vara")
    f.box("velo_quadro", "quadro_piede", (-12, 49, -6), (24, 5, 12), gilt("foglie"))
    f.box("velo_quadro", "quadro_cornice", (-16, 54, -3), (32, 40, 6), lambda s, i, j, w, h: shade(SILVER, 0.85 + 0.1 * ((i * 3 + j * 5) % 4) / 2) if s not in ("front", "back") or i < 4 or i >= w - 4 or j < 4 or j >= h - 4 else cloth(veil, 10)(s, i, j, w, h))
    for side, z in (("davanti", -4), ("dietro", 3)):
        f.box("velo_quadro", "quadro_velo_" + side, (-12.5, 57, z), (25, 33, 1), cloth(veil, 11, True), like=None if side == "davanti" else "quadro_velo_davanti")
    f.box("velo_quadro", "quadro_corona", (-7, 94, -2), (14, 5, 4), lambda s, i, j, w, h: None if s in ("front", "back") and j < 2 and i % 4 in (1, 2) else LIGHT if j == 2 else GOLD)
    for side, x in (("right", 17), ("left", -20)):
        f.box("velo_quadro", "quadro_colonna_" + side, (x, 54, -2), (3, 34, 4), gilt("foglie"), like=None if side == "right" else "quadro_colonna_right")
        f.box("velo_quadro", "quadro_vaso_" + side, (x - 0.5, 88, -2.5), (4, 5, 5), gilt("perle"), like=None if side == "right" else "quadro_vaso_right")
    # the canopy of the Madonna
    f.bone("baldacchino", (0, 46, 0), "vara")
    for k, (x, z) in enumerate(((20, -34), (-22, -34), (20, 32), (-22, 32))):
        f.box("baldacchino", "colonna_%d" % k, (x, 46, z), (2, 58, 2), gilt("perle"), like=None if k == 0 else "colonna_0")
        f.box("baldacchino", "pomolo_%d" % k, (x - 0.5, 110, z - 0.5), (3, 4, 3), gilt("liscia"), like=None if k == 0 else "pomolo_0")
    sky = hexc("#8FBDE6")
    halves(f, "baldacchino", "cielo", (-23, 104, -35), (46, 6, 70), lambda s, i, j, w, h: (GOLD if i % 2 else None) if s not in ("up", "down") and j == h - 1 else (LIGHT if i % 3 else GOLD) if s not in ("up", "down") and j in (0, h - 2) else shade(sky, 0.94 + 0.08 * math.sin(i * 0.8)))
    halves(f, "baldacchino", "cupola", (-14, 110, -22), (28, 4, 44), lambda s, i, j, w, h: LIGHT if s not in ("up", "down") and j == h - 1 else shade(sky, 1.06))
    # the wheels of a cart
    f.bone("ruote", (0, 0, 0))
    for k, (x, z) in enumerate(((22, -27), (-25, -27), (22, 21), (-25, 21))):
        f.box("ruote", "ruota_%d" % k, (x, 0, z - 8), (3, 22, 22), disc(False), like=None if k == 0 else "ruota_0")
    for k, z in enumerate((-18, 30)):
        f.box("ruote", "assale_%d" % k, (-22, 9.5, z), (44, 3, 3), wood, like=None if k == 0 else "assale_0")
    # the trestles it rests on when it stops
    f.bone("cavalletti", (0, 0, 0))
    for k, (x, z) in enumerate(((17, -30), (-19, -30), (17, 28), (-19, 28))):
        f.box("cavalletti", "gamba_%d" % k, (x, 0, z), (2, 30, 2), wood, like=None if k == 0 else "gamba_0")
    for k, z in enumerate((-30, 28)):
        f.box("cavalletti", "pedana_%d" % k, (-19, 6, z), (38, 2, 2), wood, like=None if k == 0 else "pedana_0")
    # who carries it, as one sees them from afar: near the players they are people of the town
    f.bone("portatori", (0, 0, 0))
    grey, dark, skin, hair = hexc("#3F4147"), hexc("#26262B"), hexc("#D9A988"), hexc("#2B211E")
    for k in range(8):
        x, z = (34 if k % 2 == 0 else -34), (-49, -18, 14, 47)[k // 2]
        bone = f.bone("uomo_%d" % k, (x, 0, z), "portatori")
        one = k == 0
        f.box(bone, "gamba_a_%d" % k, (x - 5.6, 0, z - 4 if k // 2 % 2 else z - 2), (5, 16, 5), lambda s, i, j, w, h: dark, like=None if one else "gamba_a_0")
        f.box(bone, "gamba_b_%d" % k, (x + 0.6, 0, z - 2 if k // 2 % 2 else z - 4), (5, 16, 5), None, like="gamba_a_0")
        f.box(bone, "busto_%d" % k, (x - 5.6, 16, z - 3), (11, 17, 6), lambda s, i, j, w, h: shade(grey, 0.96 + 0.06 * ((i + j) % 3)), like=None if one else "busto_0")
        f.box(bone, "testa_%d" % k, (x - 5, 33, z - 5), (10, 10, 10), lambda s, i, j, w, h: hair if s == "up" or s == "back" or j < 3 or s != "front" and i < 5 else skin, like=None if one else "testa_0")
        f.box(bone, "braccio_%d" % k, (x - 10.4 if k % 2 == 0 else x + 5.4, 28, z - 2.5), (5, 12, 5), lambda s, i, j, w, h: grey if j > 3 else skin, like=None if one else "braccio_0")
    return f


DOC = """The vara of the processions as the Blockbench MCP exports it from art/blockbench/processioni/vara.bbmodel, at twenty-four pixels to the metre: the poles, the
gilded base, the flowers, the candles, and everything that can stand on it, of which each group shows its part ({@link #shown}).
Written by tools/gen_vare.py: change it there."""


def table():
    rows = []
    for name, (_, _, _, stands) in GROUPS.items():
        bones = ", ".join('"%s"' % (b if b in ("ruote", "baldacchino") else "velo_" + b) for b in stands.split())
        rows.append('\t\t\tcase "%s" -> Set.of(%s);' % (name, bones))
    every = ", ".join('"%s"' % b for b in ("velo_centro", "velo_destra", "velo_sinistra", "velo_basso", "velo_dietro", "velo_croce", "velo_croce_china", "velo_urna", "velo_quadro", "baldacchino", "ruote"))
    return ('''	/** Everything that some have and some have not. */
	public static final Set<String> VARIOUS = Set.of(%s);

	/** What stands on the vara of a group. */
	public static Set<String> shown(String group) {
		return switch (group) {
%s
			default -> Set.of("velo_centro");
		};
	}
''' % (every, "\n".join(rows)))


def hidden(name):
    stands = {b if b in ("ruote", "baldacchino") else "velo_" + b for b in GROUPS[name][3].split()}
    return [b for b in ("velo_centro", "velo_destra", "velo_sinistra", "velo_basso", "velo_dietro", "velo_croce", "velo_croce_china", "velo_urna", "velo_quadro", "baldacchino", "ruote") if b not in stands] + ["cavalletti"]


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    made = {name: vara(name) for name in GROUPS}
    for name, f in made.items():
        f.skin.img.save(os.path.join(OUT, name + ".png"))
    first = made["separazione"]
    print("boxes", len(first.boxes), "sheet used to", sum(s[1] for s in first.shelves), "of", HIGH)
    mcp = Mcp()
    try:
        code = entita_bb.build(mcp, "processioni", "vara", first.dictionary(), [(n, made[n].skin.img) for n in ("separazione", "addolorata", "massari", "madonna")], "Vara")
    finally:
        mcp.close()
    body = geometry("vara", code) + "\n" + table()
    text = entita_bb.shape("it.trapanimafia.events.client", "VaraMesh", DOC, body).replace("import net.minecraft.client.model.geom.builders.PartDefinition;\n", "import net.minecraft.client.model.geom.builders.PartDefinition;\n\nimport java.util.Set;\n")
    with open(JAVA, "w", encoding="utf-8", newline="\n") as out:
        out.write(text)
    print(JAVA)
    if len(sys.argv) > 1:
        from preview_figure import picture
        names = sys.argv[2:] or ["separazione", "flagellazione", "costato", "urna", "addolorata", "massari", "madonna", "alberto"]
        shown = []
        for k, name in enumerate(names):
            shown.append({"model": "processioni/vara", "texture": made[name].skin.img, "hide": hidden(name), "at": [(k % 4 - 1.5) * -5.4, 0, 9 + k // 4 * 9], "yaw": 180 + 28, "scale": 16 / 24 / 0.9375})
        picture(shown, (0, 3.4, -2.5), 0, 4, (1920, 1080), 62).save(sys.argv[1])
        print(sys.argv[1])
