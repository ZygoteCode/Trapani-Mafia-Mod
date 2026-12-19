#!/usr/bin/env python3
"""
The first draft of the pieces of the monuments of Trapani that a wall of blocks cannot draw (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-19),
from the photographs of Wikimedia Commons: Garibaldi in his poncho with the bronze lion at his feet, the arches, the windows and the sign of
the railway station, the siren of Piazza Lucatelli. Facing north, as tools/gen_strada.py.

    python -E tools/gen_monumenti.py                    the textures (art/blockbench/textures) and the drafts (.../bozze/.../block/monumenti)
    python -P -E tools/blockbench_mcp.py porta monumenti  takes them through the MCP: projects, checks, exports
    python -P -E tools/sync_arredi.py                   brings the exports into the mod
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFont

import gen_architettura as draft
from gen_architettura import ART, PACK, Piece
from gen_interni import ALL, SIDES, R

draft.OUT = os.path.join(PACK, "models", "block", "monumenti")
draft.SIZES.update({"quadrante_stazione": 32, "piedistallo": 64, "marmo_statua": 32, "bronzo_verde": 32, "stazione": 96, "scritta_stazione": (96, 32)})
TEXTURES = os.path.join(ART, "textures")
BLOCKS = os.path.join(draft.ROOT if hasattr(draft, "ROOT") else os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src", "features", "world", "main", "resources", "assets", "trapani_mafia",
                      "textures", "block", "materiali")


# ------------------------------------------------------------------ the textures

def hexc(h):
    return tuple(int(h[k:k + 2], 16) for k in (1, 3, 5))


def tint(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c[:3]) + (255,)


def marble():
    """Carrara marble left in the open: veins, the grey of the rain in the folds."""
    rng = random.Random(701)
    img = Image.new("RGBA", (32, 32))
    for y in range(32):
        for x in range(32):
            vein = abs(math.sin((x * 0.7 + y * 1.3 + 3 * math.sin(y / 5)) / 6)) < 0.06
            f = (0.88 if vein else 1.0) * (0.93 if (x + y // 7) % 9 == 0 else 1.0) * (1 + rng.uniform(-0.025, 0.025))
            img.putpixel((x, y), tint(hexc("#DDD6C6"), f))
    img.save(os.path.join(TEXTURES, "marmo_statua.png"))


def bronze():
    """Bronze gone green: dark where it is wet, pale streaks where the water runs."""
    rng = random.Random(702)
    img = Image.new("RGBA", (32, 32))
    streaks = {rng.randrange(32): rng.uniform(1.15, 1.35) for _ in range(9)}
    for y in range(32):
        for x in range(32):
            f = streaks.get(x, 1.0) * rng.uniform(0.86, 1.1)
            img.putpixel((x, y), tint(hexc("#4E6E62") if rng.random() > 0.12 else hexc("#3E4A3C"), f))
    img.save(os.path.join(TEXTURES, "bronzo_verde.png"))


def station():
    """
    The sheet of the station, 96 x 96: on the left two blocks by five of its wall, the same stone as the blocks round the piece; then the
    moulded stone, the green doors with their panes, the fanlight, the shutters, the balustrade, the dial.
    """
    rng = random.Random(703)
    img = Image.new("RGBA", (96, 96), (0, 0, 0, 0))
    stone = Image.open(os.path.join(BLOCKS, "tufo.png")).convert("RGBA")
    for k in range(10):
        img.paste(stone, (k % 2 * 16, k // 2 * 16))
    for y in range(16):  # moulded stone, paler and smooth
        for x in range(32):
            img.putpixel((32 + x, y), tint(hexc("#E2CDA0"), (0.9 if y % 8 == 7 else 1.04 if y % 8 == 0 else 1.0) * (1 + rng.uniform(-0.03, 0.03))))
    green, dark, pane = hexc("#2C5244"), hexc("#1E3A30"), hexc("#3B4E52")

    def rect(x0, y0, x1, y1, c, noise=0.03):
        for y in range(y0, y1):
            for x in range(x0, x1):
                img.putpixel((x, y), tint(c, 1 + rng.uniform(-noise, noise)))

    # the door, 24 x 50: two leaves, panes above, panels below
    rect(32, 16, 56, 66, green)
    for leaf in (33, 45):
        rect(leaf + 1, 19, leaf + 9, 46, pane)
        for y in (27, 36):
            rect(leaf + 1, y, leaf + 9, y + 1, green)
        rect(leaf + 4, 19, leaf + 5, 46, green)
        rect(leaf + 1, 49, leaf + 9, 63, dark)
        rect(leaf + 2, 50, leaf + 8, 62, green)
    rect(43, 16, 45, 66, dark)
    rect(46, 42, 47, 45, hexc("#C9A85C"))
    # the fanlight, 24 x 12: panes between iron rays, clear outside the half circle
    for y in range(12):
        for x in range(24):
            dx, dy = x - 11.5, 11.5 - y
            r, a = math.hypot(dx, dy), math.degrees(math.atan2(dy, dx))
            if r > 12.4:
                continue
            ray = min(abs(a - k * 36) for k in range(6)) * math.radians(1) * r < 0.6 or r > 11 or r < 3.4 or abs(r - 7) < 0.5
            img.putpixel((56 + x, 16 + y), tint(green if ray else pane, 1 + rng.uniform(-0.04, 0.04)))
    # the shutters, 20 x 42: two louvred leaves
    for y in range(42):
        for x in range(20):
            frame = x % 10 in (0, 9) or y in (0, 1, 20, 21, 40, 41)
            f = 1.0 if frame else 1.06 if y % 3 == 0 else 0.86 if y % 3 == 1 else 0.7
            img.putpixel((56 + x, 28 + y), tint(hexc("#2F5C4A"), f * (0.75 if x in (9, 10) and not y % 40 == 0 else 1) * (1 + rng.uniform(-0.03, 0.03))))
    # the panel of little columns under the windows, 24 x 12
    for y in range(12):
        for x in range(24):
            rail = y in (0, 1, 10, 11) or x in (0, 23)
            column = x % 3 != 2 and 2 <= y <= 9
            f = 1.03 if rail else (1.0 if x % 3 == 0 else 0.9) if column else 0.5
            img.putpixel((32 + x, 66 + y), tint(hexc("#E2CDA0"), f * (1 + rng.uniform(-0.03, 0.03))))
    # plaster, for the side of the room
    rect(64, 0, 80, 16, hexc("#E9E1CC"), 0.015)
    img.save(os.path.join(TEXTURES, "stazione.png"))


def dial():
    """The dial, 32 x 32: white, twelve marks, the longer ones at the quarters, a dark ring."""
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for y in range(32):
        for x in range(32):
            dx, dy = x - 15.5, y - 15.5
            r = math.hypot(dx, dy)
            if r > 16:
                continue
            a = math.degrees(math.atan2(dy, dx))
            hour, quarter = abs(a - 30 * round(a / 30)), abs(a - 90 * round(a / 90))
            mark = 10.4 < r < 13.6 and hour * math.radians(1) * r < 0.62 or 9 < r < 13.6 and quarter * math.radians(1) * r < 1.05
            img.putpixel((x, y), tint(hexc("#34342F") if r > 14.6 or mark else hexc("#EFEBDD"), 1 if mark or r > 14.6 else 0.97 + 0.03 * math.cos(x * 1.3 + y)))
    img.save(os.path.join(TEXTURES, "quadrante_stazione.png"))


def sign():
    """The word over the middle window, in blue letters."""
    fonts = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src", "features", "arredi", "main", "resources", "assets", "trapani_mafia", "font")
    name = next(n for n in ("insegna_sans.ttf", "insegna.ttf", *sorted(os.listdir(fonts))) if n.endswith(".ttf") and os.path.exists(os.path.join(fonts, n)))
    big = Image.new("L", (96 * 8, 32 * 8), 0)
    pen = ImageDraw.Draw(big)
    size = 190
    while True:
        font = ImageFont.truetype(os.path.join(fonts, name), size)
        x0, y0, x1, y1 = pen.textbbox((0, 0), "Stazione", font=font)
        if x1 - x0 <= 92 * 8 and y1 - y0 <= 28 * 8:
            break
        size -= 4
    pen.text((96 * 4 - (x0 + x1) / 2, 32 * 4 - (y0 + y1) / 2), "Stazione", font=font, fill=255)
    mask = big.resize((96, 32), Image.Resampling.BOX)
    img = Image.new("RGBA", (96, 32), (0, 0, 0, 0))
    for y in range(32):
        for x in range(96):
            if mask.getpixel((x, y)) > 110:
                img.putpixel((x, y), hexc("#1F3F8A") + (255,))
    img.save(os.path.join(TEXTURES, "scritta_stazione.png"))
    print("sign in", name)


# ------------------------------------------------------------------ the pieces

M, B, S = "marmo_statua", "bronzo_verde", "stazione"
STONE, BRONZE = R(M, 0, 0, 32, 32, True), R(B, 0, 0, 32, 32, True)
MOULD, PLASTER = R(S, 32, 0, 64, 16, True), R(S, 64, 0, 80, 16, True)
DOOR_HIGH, DOOR_LOW, FANLIGHT, SHUTTER, RAIL = R(S, 32, 16, 56, 42), R(S, 32, 42, 56, 66), R(S, 56, 16, 80, 28), R(S, 56, 28, 76, 70), R(S, 32, 66, 56, 78)


def garibaldi():
    """Garibaldi as he stands in his square: the poncho thrown open on the shoulders, the right hand on the hip, the left on the sabre."""
    p = Piece("statua_garibaldi", M, ao=False)

    def box(name, a, b, turn=None, faces=ALL):
        p.box(name, a, b, STONE, faces, turn=turn)

    box("base", (2.4, 0, 2.4), (13.6, 2, 13.6))
    box("sasso", (9.8, 2, 10), (13, 5.4, 13.2))
    box("stivale_dx", (4.4, 2, 6.2), (7.2, 7.6, 10))
    box("punta_dx", (4.5, 2, 4), (7.1, 4, 6.2))
    box("stivale_sx", (8.8, 2, 5.4), (11.6, 7.6, 9.2))
    box("punta_sx", (8.9, 2, 3.2), (11.5, 4, 5.4))
    box("gamba_dx", (4.1, 7.6, 5.8), (7.6, 18, 10.4))
    box("gamba_sx", (8.4, 7.6, 5.2), (11.9, 18, 9.8))
    box("camicia", (4, 16, 5), (12, 24, 10.6))
    box("cintura", (3.8, 21.4, 4.8), (12.2, 23, 10.8))
    box("petto", (4.2, 23, 5), (11.8, 33.4, 10.6))
    box("fazzoletto", (6.2, 31, 4.3), (9.8, 34, 5.4))
    box("nodo", (7.2, 28.6, 4.2), (8.8, 31.4, 5.1))
    # the poncho: a cloth behind him to the knee, one fold over each shoulder
    box("poncho_dietro", (2.2, 11, 10.4), (13.8, 34, 12.6))
    box("poncho_spalla_dx", (1.4, 24, 6), (4.4, 34.4, 12), turn=("z", 4, (4.4, 34, 9)))
    box("poncho_spalla_sx", (11.6, 22, 6), (14.6, 34.4, 12), turn=("z", -4, (11.6, 34, 9)))
    box("poncho_lembo_dx", (2.4, 13, 8), (4.2, 26, 12.4))
    box("poncho_lembo_sx", (12, 10, 7), (14.2, 24, 12.4))
    box("colletto", (4.8, 33, 5.2), (11.2, 35, 11.4))
    # the right hand on the hip
    box("braccio_dx", (1.2, 23.4, 6.6), (4, 32, 9.6), turn=("z", -14, (3.6, 32, 8)))
    box("avambraccio_dx", (0.8, 21.4, 4.2), (5.4, 24, 7), turn=("y", 24, (2, 22, 6)))
    # the left one on the hilt of the sabre, its point on the ground
    box("braccio_sx", (12, 23.6, 5), (14.8, 32, 8.4))
    box("avambraccio_sx", (12.4, 21.6, 1.8), (14.8, 24.2, 6.4))
    box("mano_sx", (12.5, 20.8, 0.6), (14.7, 23.4, 2.6))
    box("sabola_elsa", (12, 20, 0.8), (15.2, 21, 2.4))
    box("sabola", (13.1, 2, 1), (14.1, 20.4, 2.2))
    # the head: broad beard, long hair
    box("testa", (5.6, 35, 5.4), (10.4, 42, 10.4))
    box("barba", (5.8, 33.4, 4.2), (10.2, 38, 6.4))
    box("naso", (7.5, 38, 4.5), (8.5, 39.8, 5.4))
    box("capelli", (5.1, 35.6, 7), (10.9, 42.6, 11.2))
    p.write()


def lion():
    """The bronze lion that lies at the foot of the pedestal, head up, its paws on a shield."""
    p = Piece("leone_bronzo", B, ao=False)

    def box(name, a, b, turn=None, faces=ALL):
        # drawn with the head on the left of whoever draws it; it lies the other way, its body to the right of whoever looks at it
        p.box(name, (48 - b[0], a[1], a[2]), (48 - a[0], b[1], b[2]), BRONZE, faces, turn=turn)

    box("corpo", (14, 0.4, 3.4), (36, 11, 12.8))
    box("dorso", (15, 11, 4.6), (34, 12.4, 11.6))
    box("anca", (33, 0, 2.2), (45, 12.6, 14))
    box("coscia", (34, 0, 0.6), (43, 8, 3))
    box("zampa_dietro", (28, 0, -1), (41, 3, 2.4))
    box("coda", (44, 0, 10), (47, 2.4, 13.4))
    box("coda_giro", (38, 0, 13.4), (47, 2, 15.2))
    box("petto", (6, 0, 2.6), (16, 14, 13.4))
    # the mane, lock over lock
    box("criniera", (3.4, 7, 1.2), (14.6, 24, 14.4))
    box("criniera_alta", (4.4, 23, 2.4), (13, 26.6, 13.2))
    box("ciuffo_1", (2.4, 9, 3), (4, 21, 12.6))
    box("ciuffo_2", (13.8, 9, 3), (17.4, 20, 12.6))
    box("ciuffo_3", (5, 4, 0.4), (13, 10, 3))
    box("muso", (5.4, 13, -2.4), (12, 22, 4))
    box("naso", (6.8, 13.4, -5.2), (10.6, 17.6, -1.8))
    box("bocca", (7, 11.6, -4.2), (10.4, 13.2, -1.4))
    box("fronte", (5.8, 20.4, -1.4), (11.6, 23.4, 3))
    box("orecchio_dx", (3.8, 22.6, 2), (5.8, 25.8, 4))
    box("orecchio_sx", (11.8, 22.6, 2), (13.8, 25.8, 4))
    box("zampa_dx", (3, 0, -9), (7.4, 4.6, 5))
    box("zampa_sx", (10.2, 0, -9), (14.6, 4.6, 5))
    box("artigli_dx", (2.8, 0, -11), (7.6, 3.4, -8.6))
    box("artigli_sx", (10, 0, -11), (14.8, 3.4, -8.6))
    box("scudo", (0, -0.2, -15.6), (17.4, 1.6, -7), turn=("x", -14, (8, 0, -7)))
    p.write()


def siren():
    """The white figure on the rock in the middle of the basin of Piazza Lucatelli: she sits, her tail round the stone, and looks over her shoulder."""
    p = Piece("sirena_lucatelli", M, ao=False)

    def box(name, a, b, turn=None):
        p.box(name, a, b, STONE, ALL, turn=turn)

    box("scoglio", (1, 0, 1), (15, 7, 15))
    box("scoglio_2", (3, 7, 2.6), (13.6, 10.6, 13.4))
    box("scoglio_3", (-2, 0, 4), (3, 4.4, 12), turn=("y", 20, (2, 0, 8)))
    box("scoglio_4", (11, 0, 8), (18, 5.6, 16), turn=("y", -16, (12, 0, 12)))
    box("coda", (4, 10.6, 2.4), (12, 14, 9))
    box("coda_giro", (10.6, 7, 0.6), (15, 12.4, 6.4), turn=("z", -18, (11, 12, 3)))
    box("pinna_a", (13.4, 3, 0.4), (16.4, 8.6, 2), turn=("z", 24, (14, 8, 1)))
    box("pinna_b", (12, 2.6, 1), (14, 8, 2.6), turn=("z", -14, (13, 8, 2)))
    box("fianchi", (4.6, 12, 5.4), (11.4, 17, 10.6))
    box("vita", (5.4, 16, 6), (10.6, 21, 10.2), turn=("z", -5, (8, 16, 8)))
    box("spalle", (4.6, 20.4, 5.8), (11.8, 25, 10.2), turn=("z", -5, (8, 20, 8)))
    box("braccio_a", (2.4, 13, 6.6), (4.8, 24, 9.2), turn=("z", -10, (4, 24, 8)))
    box("braccio_b", (11.2, 15, 5.2), (13.4, 24.4, 7.8), turn=("z", 14, (12, 24, 6)))
    box("collo", (7, 24.4, 7), (9.6, 26.6, 9.4))
    box("testa", (6, 26, 5.6), (10.6, 31.2, 10.2), turn=("y", 24, (8.4, 26, 8)))
    box("capelli", (5.6, 24.6, 8), (11, 31.8, 11.4), turn=("y", 24, (8.4, 26, 8)))
    p.write()


def pedestal():
    """The pedestal of white marble, four metres, narrower towards its cap, with the words of 1890 on the side that looks to the sea."""
    p = Piece("piedistallo_garibaldi", M, "piedistallo", ao=False)

    def box(name, r, y0, y1, other=None):
        p.box(name, (8 - r, y0, 8 - r), (8 + r, y1, 8 + r), STONE, ALL, other)

    box("base", 19.4, 0, 9)
    box("toro_basso", 18.6, 9, 11)
    box("toro", 19.2, 11, 14)
    box("fusto_basso", 17.2, 14, 22)
    box("fusto", 16.4, 22, 50, {"north": R("piedistallo", 0, 0, 64, 54)})
    box("collarino", 17.4, 50, 52)
    box("ovoli", 18.6, 52, 55)
    box("cimasa", 20, 55, 59)
    box("piano", 15, 59, 64)
    p.write()


def words():
    """The words cut in the marble and blackened."""
    fonts = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src", "features", "arredi", "main", "resources", "assets", "trapani_mafia", "font", "lapide.ttf")
    stone = Image.open(os.path.join(TEXTURES, "marmo_statua.png")).convert("RGBA")
    img = Image.new("RGBA", (64, 64))
    for k in range(4):
        img.paste(stone, (k % 2 * 32, k // 2 * 32))
    big = Image.new("L", (64 * 8, 64 * 8), 0)
    pen = ImageDraw.Draw(big)
    for text, size, y in (("A", 70, 10), ("GARIBALDI", 82, 19.5), ("TRAPANI", 74, 29), ("1890", 70, 38)):
        pen.text((32 * 8, y * 8), text, font=ImageFont.truetype(fonts, size), fill=255, anchor="mm")
    mask = big.resize((64, 64), Image.Resampling.BOX)
    for y in range(64):
        for x in range(64):
            a = mask.getpixel((x, y)) / 255
            if a > 0.3:
                c = img.getpixel((x, y))
                f = 1 - 0.8 * min(1, a * 1.3)
                img.putpixel((x, y), tuple(round(v * f) for v in c[:3]) + (255,))
    img.save(os.path.join(TEXTURES, "piedistallo.png"))


def wall(p, name, a, b, faces, reveal=True):
    """A piece of the wall in which an opening is cut: outside the same stone as the blocks round it, joint on joint; inside the plaster of the room."""
    front = R(S, 32 - b[0], 80 - b[1], 32 - a[0], 80 - a[1])
    p.box(name, a, b, MOULD, faces, {"north": front, "south": PLASTER} if reveal else {"north": front})


def arch(open_):
    """An arch of the ground floor: two blocks wide and five high, a moulded ring of stone, the green door with its fanlight; or only the way through."""
    p = Piece("arco_stazione" + ("_aperto" if open_ else ""), S, ao=False)
    spring, r, half = 50, 12, 24  # what is taller than a block and a half is cut in two, each half in the cells it touches
    for k, (y0, y1) in enumerate(((0, half), (half, spring))):
        wall(p, "spalla_a_%d" % k, (0, y0, 0), (4, y1, 16), "north south east")
        wall(p, "spalla_b_%d" % k, (28, y0, 0), (32, y1, 16), "north south west")
    for k in range(6):
        y = spring + 2 * k
        w = round(math.sqrt(max(0.0, r * r - (2 * k + 1) ** 2)), 2)
        wall(p, "fianco_a_%d" % k, (0, y, 0), (16 - w, y + 2, 16), "north south east down" if k else "north south east")
        wall(p, "fianco_b_%d" % k, (16 + w, y, 0), (32, y + 2, 16), "north south west down" if k else "north south west")
    wall(p, "sopra", (0, spring + r, 0), (32, 80, 16), "north south down")
    for side, x in (("a", 1), ("b", 28)):
        p.box("cornice_bassa_" + side, (x, 0, -1), (x + 3, half, 0), MOULD, "north east west")
        p.box("cornice_alta_" + side, (x, half, -1), (x + 3, spring, 0), MOULD, "north east west")
        p.box("imposta_" + side, (x - 0.7, spring - 2, -1.6), (x + 3.7, spring + 0.6, 0), MOULD, ALL.replace("south", ""))
        p.box("zoccolo_" + side, (x - 0.7, 0, -1.5), (x + 3.7, 6, 0), MOULD, "north east west up")
    for k in range(7):  # the ring
        a = -72 + 24 * k
        p.box("ghiera_%d" % k, (16 - 3.2, spring + r, -1), (16 + 3.2, spring + r + 3, 0), MOULD, "north east west up down", turn=("z", a, (16, spring, 0)))
    p.box("chiave", (14, spring + r - 0.6, -1.8), (18, spring + r + 6, 0), MOULD, "north east west up down")
    p.box("soglia", (4, 0, 0), (28, 0.5, 16), MOULD, "north up")
    if open_:
        for side, x, a in (("a", 4.3, 4), ("b", 27.7, -4)):  # the leaves folded back on the thickness of the wall
            p.box("anta_bassa_" + side, (x, 0.5, 7), (x, half, 19), DOOR_LOW, "east west", turn=("y", a, (x, 0, 7)))
            p.box("anta_alta_" + side, (x, half, 7), (x, spring, 19), DOOR_HIGH, "east west", turn=("y", a, (x, half, 7)))
    else:
        p.box("porta_bassa", (4, 0.5, 7), (28, half, 7), DOOR_LOW, "north south")
        p.box("porta_alta", (4, half, 7), (28, spring, 7), DOOR_HIGH, "north south")
        p.box("lunetta", (4, spring, 7), (28, spring + r, 7), FANLIGHT, "north south")
    p.write()


def window():
    """A window of the first floor, two blocks by five: little columns under the sill, green shutters, a frame and its small cornice."""
    p = Piece("finestra_stazione", S, ao=False)
    low, high = 18, 60
    wall(p, "parapetto", (0, 0, 0), (32, low - 2, 16), "north south up")
    wall(p, "spalla_a", (0, low - 2, 0), (6, high, 16), "north south east")
    wall(p, "spalla_b", (26, low - 2, 0), (32, high, 16), "north south west")
    wall(p, "sopra", (0, high, 0), (32, 80, 16), "north south down")
    p.box("balaustrini", (4, 2, -0.7), (28, 14, 0), MOULD, "north east west up down", {"north": RAIL})
    p.box("davanzale", (2.6, low - 2, -2), (29.4, low, 5), MOULD, "north east west up down")
    for side, x in (("a", 3), ("b", 26)):
        p.box("stipite_" + side, (x, low, -1), (x + 3, high, 0), MOULD, "north east west")
    p.box("architrave", (3, high, -1), (29, high + 3, 0), MOULD, "north east west")
    p.box("cimasa", (1.6, high + 3, -2.6), (30.4, high + 5.4, 0), MOULD, "north east west up down")
    for side, x in (("a", 4), ("b", 25.4)):
        p.box("mensola_" + side, (x, high - 3, -2), (x + 2.6, high + 3, 0), MOULD, "north east west down")
    p.box("persiana", (6, low, 2), (26, high, 2), SHUTTER, "north south")
    p.write()


def clock():
    """The dial of the clock of the station, two blocks by two, in its ring of stone; the hands are drawn by the game, at the time of the world."""
    p = Piece("orologio_stazione", S, "quadrante_stazione", ao=False)
    for dx in (0, 16):
        for dy in (0, 16):
            p.box("muro_%d%d" % (dx // 16, dy // 16), (dx, dy, 4), (dx + 16, dy + 16, 16), MOULD, "north south east west up down")
    p.box("faccia", (3, 3, 3.6), (29, 29, 3.6), R("quadrante_stazione", 0, 0, 32, 32), "north")
    for k in range(16):
        p.box("ghiera_%02d" % k, (16 - 2.8, 16 + 12.6, 2.4), (16 + 2.8, 16 + 15, 4), MOULD, "north up down", turn=("z", 22.5 * k, (16, 16, 3)))
    p.write()


def station_sign():
    p = Piece("scritta_stazione", "scritta_stazione", ao=False)
    p.box("parola", (0, 2.6, 15.4), (32, 13.3, 15.4), R("scritta_stazione", 0, 0, 96, 32), "north")
    p.write()


if __name__ == "__main__":
    marble()
    bronze()
    station()
    dial()
    sign()
    words()
    garibaldi()
    siren()
    pedestal()
    lion()
    arch(False)
    arch(True)
    window()
    clock()
    station_sign()
