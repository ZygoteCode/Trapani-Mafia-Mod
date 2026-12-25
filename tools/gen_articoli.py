#!/usr/bin/env python3
"""
What one buys in the shops of the quarter (phase 22): glasses to see and glasses for the sun, a wristwatch, the kits of the hardware shop, herbal tea, salt soap, three toys, needle and thread,
passport photos. The icon of each, the thing in the hand (through the Blockbench MCP, as tools/gen_oggetti.py does), and for the glasses the sheet that is worn.

    python -P -E tools/gen_articoli.py [name...]
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_oggetti as ogg  # noqa: E402
import gen_vestiti as vest  # noqa: E402
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import hexc, plain, shade  # noqa: E402
from gen_item_textures import Sprite, out_dir  # noqa: E402
from gen_oggetti import MADE, SIDES, Thing, banded, into_the_mod, thing  # noqa: E402

FEATURE = "economy"


# ---------------------------------------------------------------- the icons

def occhiali(lens, light, rim):
    def draw():
        s = Sprite(151)
        for x in (1, 9):
            s.rect(x, 6, x + 5, 10, rim), s.rect(x + 1, 7, x + 4, 9, lens), s.px(x + 1, 7, light), s.px(x + 2, 7, light)
        s.rect(7, 7, 8, 7, rim), s.px(0, 6, rim), s.px(15, 6, rim), s.px(0, 5, rim), s.px(15, 5, rim)
        return s
    return draw


def orologio():
    s = Sprite(152)
    s.rect(5, 0, 10, 15, (112, 66, 38)), s.rect(6, 0, 9, 15, (138, 84, 50))
    s.ellipse(8, 8, 5, 5, (206, 168, 84)), s.ellipse(8, 8, 3.8, 3.8, (248, 244, 230), False)
    for x, y in ((8, 5), (8, 6), (8, 7), (9, 8), (10, 8)):
        s.px(x - 1, y, (36, 38, 44))
    s.px(13, 8, (206, 168, 84))
    s.outline((48, 32, 20))
    return s


def kit_serratura():
    s = Sprite(153)
    s.rect(2, 5, 9, 12, (190, 150, 78)), s.rect(2, 5, 9, 5, (226, 192, 120)), s.ellipse(6, 8, 1.6, 1.6, (52, 40, 26), False), s.rect(5, 9, 6, 11, (52, 40, 26))
    for k in range(5):
        s.px(10 + k, 11 - k, (178, 186, 192)), s.px(11 + k, 11 - k, (222, 228, 232))
    s.rect(9, 11, 11, 13, (196, 60, 46)), s.rect(11, 2, 13, 3, (150, 158, 164)), s.px(12, 4, (150, 158, 164)), s.px(12, 5, (150, 158, 164))
    s.outline((50, 40, 30))
    return s


def guarnizioni():
    s = Sprite(154)
    s.rect(1, 2, 14, 13, (226, 232, 236)), s.rect(1, 2, 14, 4, (64, 118, 172)), s.rect(3, 3, 9, 3, (240, 244, 248))
    for x, y, r in ((5, 8, 2.6), (11, 9, 2.1), (7, 12, 1.4)):
        s.ellipse(x, y, r, r, (44, 46, 52), False), s.ellipse(x, y, r * 0.45, r * 0.45, (226, 232, 236), False)
    s.outline((70, 78, 88))
    return s


def tisana():
    s = Sprite(155)
    s.rect(3, 6, 11, 12, (242, 238, 226)), s.rect(4, 13, 10, 13, (210, 204, 190)), s.rect(3, 6, 11, 6, (196, 158, 70)), s.rect(4, 6, 10, 6, (212, 176, 84))
    s.rect(12, 7, 13, 7, (242, 238, 226)), s.px(14, 8, (242, 238, 226)), s.px(14, 9, (242, 238, 226)), s.rect(12, 10, 13, 10, (242, 238, 226))
    s.px(6, 7, (150, 120, 80)), s.px(6, 8, (150, 120, 80)), s.rect(5, 9, 7, 11, (110, 152, 74)), s.px(6, 10, (222, 232, 190))
    for x, y in ((5, 3), (6, 2), (5, 1), (9, 4), (8, 3), (9, 2)):
        s.px(x, y, (226, 226, 226, 150))
    s.outline((74, 62, 48))
    return s


def sapone():
    s = Sprite(156)
    s.rect(2, 6, 13, 12, (206, 224, 220)), s.rect(2, 6, 13, 7, (232, 244, 240)), s.rect(2, 11, 13, 12, (176, 200, 196))
    s.rect(5, 8, 10, 10, (188, 210, 206)), s.rect(6, 9, 9, 9, (150, 178, 174))
    for x, y in ((3, 9), (12, 8), (4, 11), (11, 11), (7, 7)):
        s.px(x, y, (255, 255, 255))
    s.rect(7, 2, 8, 5, (190, 160, 110)), s.px(6, 3, (190, 160, 110)), s.px(9, 3, (190, 160, 110))
    s.outline((84, 104, 102))
    return s


def bambola():
    s = Sprite(157)
    s.ellipse(8, 5, 3.6, 3.6, (238, 206, 172)), s.rect(4, 1, 11, 2, (150, 62, 40)), s.rect(4, 3, 4, 7, (150, 62, 40)), s.rect(11, 3, 11, 7, (150, 62, 40))
    s.px(6, 5, (40, 34, 30)), s.px(9, 5, (40, 34, 30)), s.px(7, 7, (196, 70, 70)), s.px(8, 7, (196, 70, 70))
    s.rect(5, 9, 10, 13, (92, 140, 190)), s.rect(4, 12, 11, 13, (92, 140, 190)), s.rect(3, 9, 4, 10, (238, 206, 172)), s.rect(11, 9, 12, 10, (238, 206, 172))
    for x, y in ((6, 10), (9, 11), (7, 12)):
        s.px(x, y, (246, 232, 170))
    s.rect(6, 14, 6, 15, (238, 206, 172)), s.rect(9, 14, 9, 15, (238, 206, 172))
    s.outline((60, 40, 32))
    return s


def trenino():
    s = Sprite(158)
    s.rect(1, 9, 9, 12, (196, 58, 48)), s.rect(1, 9, 9, 9, (226, 96, 84)), s.rect(9, 5, 13, 12, (70, 120, 180)), s.rect(8, 4, 14, 4, (232, 190, 84)), s.rect(10, 6, 12, 8, (208, 232, 240))
    s.rect(3, 5, 4, 8, (232, 190, 84)), s.rect(2, 4, 5, 4, (232, 190, 84)), s.px(6, 8, (232, 190, 84))
    for x in (3, 7, 11):
        s.ellipse(x + 0.5, 13.5, 1.8, 1.8, (112, 74, 44)), s.px(x, 13, (222, 184, 130))
    s.outline((52, 34, 26))
    return s


def gioco_oca():
    s = Sprite(159)
    s.rect(1, 1, 14, 14, (236, 222, 180))
    ring = [(x, 2) for x in range(2, 14)] + [(13, y) for y in range(3, 14)] + [(x, 13) for x in range(12, 1, -1)] + [(2, y) for y in range(12, 4, -1)]
    for k, (x, y) in enumerate(ring):
        s.px(x, y, ((196, 72, 60), (240, 230, 200), (88, 144, 96), (240, 230, 200), (232, 184, 72), (240, 230, 200))[k % 6])
    s.ellipse(8, 9, 2.8, 2, (252, 252, 248)), s.rect(9, 5, 10, 8, (252, 252, 248)), s.px(11, 6, (234, 150, 60)), s.px(10, 5, (40, 36, 32))
    s.outline((92, 66, 40))
    return s


def ago_filo():
    s = Sprite(160)
    s.rect(3, 3, 9, 4, (212, 172, 116)), s.rect(3, 12, 9, 13, (212, 172, 116)), s.rect(4, 5, 8, 11, (62, 110, 170))
    for y in (6, 8, 10):
        s.rect(4, y, 8, y, (108, 156, 210))
    for k in range(9):
        s.px(12, 3 + k, (206, 214, 220))
    s.px(12, 12, (150, 160, 168)), s.px(11, 3, (206, 214, 220)), s.px(10, 5, (62, 110, 170)), s.px(11, 4, (62, 110, 170))
    s.outline((48, 40, 34))
    return s


def foto_tessera():
    s = Sprite(161)
    for ox, oy in ((1, 1), (8, 1), (1, 8), (8, 8)):
        s.rect(ox, oy, ox + 6, oy + 6, (246, 246, 242)), s.rect(ox + 1, oy + 1, ox + 5, oy + 5, (164, 196, 214))
        s.rect(ox + 2, oy + 2, ox + 4, oy + 3, (222, 180, 144)), s.rect(ox + 2, oy + 1, ox + 4, oy + 1, (74, 50, 36)), s.rect(ox + 1, oy + 5, ox + 5, oy + 5, (72, 84, 110)), s.px(ox + 3, oy + 4, (222, 180, 144))
    s.outline((80, 80, 80))
    return s


def certificato():
    """A sheet with its lines, a violet stamp a little crooked and a ribbon: no coat of arms, no symbol."""
    s = Sprite(162)
    s.rect(2, 1, 12, 14, (246, 240, 222)), s.rect(3, 2, 11, 2, (112, 92, 70)), s.rect(5, 4, 9, 4, (112, 92, 70))
    for y in (6, 8, 10):
        s.rect(3, y, 11 if y != 10 else 8, y, (188, 176, 150))
    s.ellipse(10, 11.5, 2.6, 2.6, (124, 92, 158)), s.ellipse(10, 11.5, 1.4, 1.4, (246, 240, 222), False), s.px(10, 11, (124, 92, 158))
    s.rect(3, 12, 6, 12, (52, 62, 112)), s.px(4, 11, (52, 62, 112)), s.px(6, 11, (52, 62, 112))
    s.rect(12, 2, 13, 13, (222, 212, 186))
    s.outline((92, 80, 60))
    return s


ICONE = {"occhiali_vista": occhiali((206, 230, 238), (246, 252, 255), (70, 48, 34)), "occhiali_sole": occhiali((40, 44, 54), (104, 116, 134), (24, 24, 28)), "orologio_polso": orologio,
         "kit_serratura": kit_serratura, "guarnizioni": guarnizioni, "tisana": tisana, "sapone_sale": sapone, "bambola_pezza": bambola, "trenino_legno": trenino, "gioco_oca": gioco_oca,
         "ago_filo": ago_filo, "foto_tessera": foto_tessera, "certificato_parrocchiale": certificato}


# ---------------------------------------------------------------- the things

def specs(name, seed, rim, lens):
    t = Thing(name, seed, 64)
    for k, x in enumerate((2, 9)):
        t.box("sopra_%d" % k, (x, 9.4, 7), (5, 0.7, 0.8), plain(rim)), t.box("sotto_%d" % k, (x, 5.6, 7), (5, 0.7, 0.8), plain(rim))
        t.box("fuori_%d" % k, (x, 6.2, 7), (0.7, 3.4, 0.8), plain(rim)), t.box("dentro_%d" % k, (x + 4.3, 6.2, 7), (0.7, 3.4, 0.8), plain(rim))
        t.box("lente_%d" % k, (x + 0.6, 6.2, 7.3), (3.8, 3.3, 0.2), plain(lens))
        t.box("stanga_%d" % k, ((2, 13.4)[k], 9.2, 7.8), (0.6, 0.6, 6.4), plain(rim)), t.box("curva_%d" % k, ((2, 13.4)[k], 7.4, 13.6), (0.6, 2, 0.6), plain(rim))
    t.box("ponte", (6.8, 8.4, 7.1), (2.4, 0.7, 0.7), plain(rim))
    return t


@thing("dritto")
def occhiali_vista():
    return specs("occhiali_vista", 3701, "#5A3C28", "#D9ECF2")


@thing("dritto")
def occhiali_sole():
    return specs("occhiali_sole", 3702, "#1C1C20", "#343A48")


@thing("dritto")
def orologio_polso():
    t = Thing("orologio_polso", 3703, 64)
    t.box("cinturino_su", (6, 9.6, 7), (4, 4.4, 0.8), plain("#8A5432")), t.box("cinturino_giu", (6, 1.6, 7), (4, 4.4, 0.8), plain("#8A5432"))
    t.box("cassa", (4.8, 5, 6.6), (6.4, 5.6, 1.6), banded("#E3C477", "#CEA854", "#A8843C"))
    t.box("quadrante", (5.6, 5.8, 6.4), (4.8, 4, 0.3), lambda side, i, j, w, h: hexc("#26282E") if side == "front" and (i == w // 2 and j <= h // 2 or j == h // 2 and i >= w // 2) else hexc("#F8F4E6"))
    t.box("corona", (11.2, 7.2, 7), (0.8, 1.2, 0.8), plain("#CEA854")), t.box("fibbia", (5.6, 1, 6.8), (4.8, 1, 1.2), plain("#B8BEC4"))
    return t


@thing("dritto")
def kit_serratura():  # noqa: F811
    t = Thing("kit_serratura", 3704, 64)
    brass = banded("#E2C078", "#C49C50", "#A8823C")
    t.box("scatola", (3, 3, 6), (8, 8, 3.4), brass), t.box("cilindro", (5.6, 5.6, 4.6), (2.8, 2.8, 1.6), plain("#D8B868")), t.box("toppa", (6.7, 6, 4.5), (0.6, 2, 0.2), plain("#2E2418"))
    t.box("chiavistello", (11, 5, 7), (2.6, 2.4, 1.6), plain("#B8C0C6"))
    t.box("manico", (1.4, 1, 9.6), (5, 1.5, 1.5), plain("#C23E30"), turn=(0, 0, 28, (4, 2, 10))), t.box("gambo", (6, 1.3, 10), (6, 0.8, 0.8), plain("#C8D0D6"), turn=(0, 0, 28, (4, 2, 10)))
    return t


@thing("dritto")
def guarnizioni():  # noqa: F811
    t = Thing("guarnizioni", 3705, 64)
    t.box("bustina", (3, 2, 7.4), (10, 11, 1), lambda side, i, j, w, h: shade(hexc("#4076AC") if j < 3 else hexc("#E4EAEE"), SIDES.get(side, 1.0)))
    for k, (x, y, w) in enumerate(((4.2, 5.4, 4), (8.6, 4.6, 3.2), (6.4, 2.8, 2.2))):
        t.box("anello_%d" % k, (x, y, 7.1), (w, w, 0.3), lambda side, i, j, a, b: hexc("#E4EAEE") if side == "front" and 0 < i < a - 1 and 0 < j < b - 1 else hexc("#2E3036"))
    return t


@thing("piatto")
def tisana():  # noqa: F811
    t = Thing("tisana", 3706, 64)
    cup = banded("#FBF7EC", "#F2EEE2", "#F2EEE2", "#D8D2C2")
    t.box("piattino", (2.6, 3, 2.6), (10.8, 0.6, 10.8), plain("#EDE8DA")), t.box("tazza", (4.4, 3.6, 4.4), (7.2, 5, 7.2), cup)
    t.box("infuso", (5, 8.2, 5), (6, 0.5, 6), plain("#D0A648")), t.box("manico_a", (11.6, 5, 7.4), (1.8, 0.7, 1.2), cup), t.box("manico_b", (12.8, 5, 7.4), (0.7, 2.8, 1.2), cup), t.box("manico_c", (11.6, 7.2, 7.4), (1.8, 0.7, 1.2), cup)
    t.box("filo", (7.8, 5.6, 4.1), (0.4, 3.1, 0.3), plain("#A88A5C")), t.box("cartellino", (7, 4, 4), (2, 1.8, 0.3), plain("#7CA854"))
    return t


@thing("piatto")
def sapone_sale():
    t = Thing("sapone_sale", 3707, 64)
    t.box("saponetta", (3, 4, 4.6), (10, 3.6, 6.8), ogg.mottled("#CFE2DE", "#FFFFFF", "#B4CECA", often=16)), t.box("incavo", (5, 7.6, 6.2), (6, 0.2, 3.6), plain("#B4CCC8"))
    t.box("spago", (7.4, 3.9, 4.5), (1.2, 3.8, 7), plain("#C6A56E")), t.box("fiocco", (6.6, 7.7, 7.2), (2.8, 0.8, 1.6), plain("#C6A56E"))
    return t


@thing("dritto")
def bambola_pezza():
    t = Thing("bambola_pezza", 3708, 64)
    skin = plain("#EED0AC")
    t.box("testa", (5.4, 10, 5.8), (5.2, 4.6, 4.4), lambda side, i, j, w, h: hexc("#2C2622") if side == "front" and j == 2 and i in (1, w - 2) else hexc("#D06A62") if side == "front" and j == 3 and i in (2, w - 3) else shade(hexc("#EED0AC"), SIDES.get(side, 1.0)))
    t.box("capelli", (5, 13.4, 5.4), (6, 1.6, 5.2), plain("#9A4028")), t.box("treccia_a", (4.2, 9, 7.2), (1.2, 5, 1.4), plain("#9A4028")), t.box("treccia_b", (10.6, 9, 7.2), (1.2, 5, 1.4), plain("#9A4028"))
    t.box("vestito", (5.4, 5, 6.2), (5.2, 5, 3.6), ogg.mottled("#5E90C2", "#F6E8A8", often=14)), t.box("gonna", (4.6, 3.6, 5.6), (6.8, 2, 4.8), ogg.mottled("#5E90C2", "#F6E8A8", often=14))
    t.box("braccio_a", (3.2, 7.4, 7.2), (2.2, 1.4, 1.6), skin), t.box("braccio_b", (10.6, 7.4, 7.2), (2.2, 1.4, 1.6), skin), t.box("gamba_a", (6, 0.6, 7.2), (1.5, 3, 1.6), skin), t.box("gamba_b", (8.5, 0.6, 7.2), (1.5, 3, 1.6), skin)
    return t


@thing("piatto")
def trenino_legno():
    t = Thing("trenino_legno", 3709, 64)
    t.box("telaio", (1.6, 4, 5.4), (12.8, 1.2, 5.2), plain("#B47C46")), t.box("caldaia", (2, 5.2, 6), (7.4, 3.6, 4), plain("#C83E32")), t.box("cabina", (9.4, 5.2, 5.6), (4.4, 5.6, 4.8), lambda side, i, j, w, h: hexc("#D6EAF0") if side in ("right", "left", "front", "back") and 1 <= j <= 2 and 0 < i < w - 1 else shade(hexc("#4A7CB4"), SIDES.get(side, 1.0)))
    t.box("tetto", (8.8, 10.8, 5), (5.6, 0.8, 6), plain("#E8BE58")), t.box("fumaiolo", (3.2, 8.8, 7.2), (1.6, 3, 1.6), plain("#E8BE58")), t.box("campana", (6.4, 8.8, 7.4), (1.2, 1, 1.2), plain("#D8B050"))
    for k, x in enumerate((2.6, 6.4, 10.6)):
        for j, z in enumerate((4.8, 10.4)):
            t.box("ruota_%d%d" % (k, j), (x, 2.6, z), (2.6, 2.6, 0.8), lambda side, i, a, w, h: hexc("#E2BC84") if side in ("front", "back") and i == w // 2 and a == h // 2 else hexc("#7A4E2C"))
    return t


@thing("piatto")
def gioco_dell_oca():
    t = Thing("gioco_oca", 3710, 64)
    ring = ("#C4483C", "#F0E6C8", "#58905F", "#F0E6C8", "#E8B848", "#F0E6C8")

    def top(side, i, j, w, h):
        if side != "up":
            return shade(hexc("#9C7244"), SIDES.get(side, 1.0))
        edge = min(i, j, w - 1 - i, h - 1 - j)
        return hexc(ring[(i + j * 2) % 6]) if edge == 1 else hexc("#FCFCF8") if 5 <= i <= 8 and 5 <= j <= 7 else hexc("#ECDEB4")
    t.box("tavola", (1.4, 4, 1.4), (13.2, 1, 13.2), top)
    t.box("dado_a", (3.4, 5, 9.6), (1.8, 1.8, 1.8), ogg.mottled("#FAFAF4", "#26262A", often=16), turn=(0, 22, 0, (4.3, 5, 10.5))), t.box("dado_b", (10.6, 5, 10.4), (1.8, 1.8, 1.8), ogg.mottled("#FAFAF4", "#26262A", often=16), turn=(0, -14, 0, (11.5, 5, 11.3)))
    t.box("segnaposto_a", (9.8, 5, 3), (1.2, 2.2, 1.2), plain("#C4483C")), t.box("segnaposto_b", (4, 5, 4.4), (1.2, 2.2, 1.2), plain("#3E72B0"))
    return t


MADE["gioco_oca"] = MADE.pop("gioco_dell_oca")


@thing("dritto")
def ago_filo():  # noqa: F811
    t = Thing("ago_filo", 3711, 64)
    t.box("base", (4, 3, 6), (6, 1.2, 5), plain("#D2A66C")), t.box("filo", (4.8, 4.2, 6.6), (4.4, 6, 3.8), lambda side, i, j, w, h: shade(hexc("#6C9CD2") if j % 2 else hexc("#3E6EAA"), SIDES.get(side, 1.0))), t.box("cima", (4, 10.2, 6), (6, 1.2, 5), plain("#D2A66C"))
    t.box("ago", (11.6, 2.6, 7.8), (0.4, 9, 0.4), plain("#D6DEE4")), t.box("cruna", (11.4, 11.4, 7.7), (0.8, 1, 0.6), plain("#D6DEE4"))
    return t


@thing("dritto")
def foto_tessera():  # noqa: F811
    t = Thing("foto_tessera", 3712, 64)

    def four(side, i, j, w, h):
        if side != "front":
            return shade(hexc("#EDEDE8"), SIDES.get(side, 1.0))
        x, y = i % 6, j % 6
        return hexc("#F6F6F2") if x in (0, 5) or y in (0, 5) else hexc("#4A3224") if y == 1 and x in (2, 3) else hexc("#DEB490") if y in (2, 3) and x in (2, 3) else hexc("#48546E") if y == 4 else hexc("#A4C4D6")
    t.box("foglio", (2, 2, 7.8), (12, 12, 0.3), four)
    t.box("busta", (3, 1, 8.2), (12, 10, 0.4), plain("#E9DDBE"), turn=(0, 0, -6, (8, 6, 8)))
    t.box("graffetta_a", (6, 12.4, 7.5), (0.6, 2.4, 1.2), plain("#AEB6BC")), t.box("graffetta_b", (7.4, 12, 7.5), (0.6, 2.8, 0.3), plain("#AEB6BC"))
    return t


@thing("dritto")
def certificato_parrocchiale():
    t = Thing("certificato_parrocchiale", 3713, 64)

    def sheet(side, i, j, w, h):
        if side != "front":
            return shade(hexc("#EFE6CC"), SIDES.get(side, 1.0))
        if (i - w * 0.72) ** 2 + (j - h * 0.8) ** 2 < 4.4:
            return hexc("#7C5C9E")
        return hexc("#705C46") if j == 1 and 2 <= i <= w - 3 else hexc("#BCB096") if j in (4, 6, 8) and 2 <= i <= w - 3 else hexc("#343E70") if j == h - 3 and 2 <= i <= 5 else hexc("#F6F0DE")
    t.box("foglio", (3, 1.4, 7.8), (10, 13, 0.3), sheet)
    t.box("cartellina", (2.4, 0.8, 8.2), (11.2, 12.4, 0.4), plain("#7A9A8A"), turn=(0, 0, 4, (8, 7, 8)))
    t.box("graffetta", (4, 12.8, 7.5), (0.6, 2.4, 1.2), plain("#AEB6BC"))
    return t


# ---------------------------------------------------------------- the glasses on the nose

def indossati(name, rim, lens, alpha):
    f = vest.Foglio(9200)
    s = vest.S

    def paint(face, x, y, w, h):
        px, py = x / s, y / s
        if face == "davanti":
            for x0 in (0.9, 4.5):
                if x0 <= px < x0 + 2.6 and 3.2 <= py < 5.2:
                    edge = px < x0 + 0.3 or px >= x0 + 2.3 or py < 3.5 or py >= 4.9
                    return rim if edge else lens if alpha else None
            return rim if 3.5 <= px < 4.5 and 3.6 <= py < 3.9 else rim if (px < 0.9 or px >= 7.1) and 3.4 <= py < 3.8 else None
        if face in ("destra", "sinistra"):
            back = px if face == "destra" else 8 - px
            return rim if 3.4 <= py < 3.8 and back >= 2 else rim if 3.4 <= py < 4.6 and 2 <= back < 2.4 else None
        return None
    f.scatola((0, 0, 8, 8, 8), paint)
    vest.write("textures/entity/equipment/humanoid/%s.png" % name, f.img)
    vest.write("equipment/%s.json" % name, {"layers": {"humanoid": [{"texture": "trapani_mafia:" + name}]}})


if __name__ == "__main__":
    folder = out_dir(FEATURE)
    names = sys.argv[1:] or list(ICONE)
    for name in names:
        ICONE[name]().img.save(os.path.join(folder, name + ".png"))
        with open(os.path.join(os.path.dirname(os.path.dirname(folder)), "models", "item", name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "trapani_mafia:item/" + name}}, f), f.write("\n")
    indossati("occhiali_vista", vest.hexc("#4A3020"), None, False)
    indossati("occhiali_sole", vest.hexc("#1A1A1E"), vest.hexc("#2A2E3A"), True)
    mcp = Mcp()
    try:
        for name in names:
            make, held = MADE[name]
            t = make()
            t.name = name + "_in_mano"
            t.carry(mcp, "oggetti")
            t.img.save(into_the_mod(name, held))
        print(len(names), "things through the MCP")
    finally:
        mcp.close()
