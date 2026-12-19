#!/usr/bin/env python3
"""
The cableway from Casa Santa up to Erice (phase 9 [1, 16]): what the line is made of, and what stands in its two stations.

    python -E tools/gen_funivia.py [sheet.png]              cabins, heads of the pylons, wheels and rails through the Blockbench MCP (art/blockbench/funivia),
                                                            their textures and FuniviaMesh.java; the shaft of the pylons; the drafts of the furniture
    python -P -E tools/blockbench_mcp.py porta palazzi      takes the drafts through the MCP: projects, checks, exports
    python -P -E tools/sync_arredi.py                       brings the exports into the mod

The cabins are of the kind of the real ones, eight seats round a door on each side, white with a blue band: how the real ones are painted is not known
to us, and nothing on them is a mark. Everything looks north (-z), as the ships do; the floor of a cabin and the rope over a pylon are at y = 0. A pixel is
a sixteenth of a block. What shines in the evening is painted with 254 in the fourth number, the glass with less than 200.
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import Figure, hexc, mix, plain, shade  # noqa: E402

WORLD = os.path.join(ROOT, "src", "features", "world")
OUT = os.path.join(WORLD, "client", "resources", "assets", "trapani_mafia", "textures", "entity", "funivia")
BLOCKS = os.path.join(WORLD, "main", "resources", "assets", "trapani_mafia", "textures", "block", "materiali")
MESH = os.path.join(WORLD, "client", "java", "it", "trapanimafia", "world", "client", "funivia", "FuniviaMesh.java")
DOC = "The geometry of the cableway, as the Blockbench MCP exports it from art/blockbench/funivia. Written by tools/gen_funivia.py: do not change it by hand."
FONTS = os.path.join(ROOT, "src", "features", "arredi", "main", "resources", "assets", "trapani_mafia", "font")

WHITE, BLUE, FRAME, DARK = (241, 241, 236), (30, 90, 160), (60, 66, 72), (40, 43, 47)
GLASS = (111, 143, 163, 96)
STEEL, ZINC, RUBBER, YELLOW = (167, 174, 181), (185, 192, 196), (30, 31, 33), (226, 178, 44)
LAMP = (255, 246, 216, 254)
# the gauge of the line and the radius of the wheels: Linea.HALF, in pixels
HALF = 2.6 * 16
HANG = 75  # from the floor of a cabin to the rope (Linea.HANG, 75.2)


def noise(a, b, c=0):
    v = math.sin(a * 127.1 + b * 311.7 + c * 74.7) * 43758.5453
    return v - math.floor(v)


# ---------------------------------------------------------------- the cabin

def cabina():
    """Eight seats on two benches, the doors in the middle of both long sides, glass all round over a white panel with a blue band; the arm up to the grip."""
    f = Figure(4101, 256, 256, 0.02)
    f.bone("body", (0, 0, 0))
    f.bone("cassa", (0, 0, 0), "body")
    W, L, H = 30, 28, 36  # wide (x), long (z), high

    def panel(side, i, j, sw, sh):
        """The skin of a wall: glass from 14 up, white below, the blue band, the dark frame round the glass."""
        y = sh - 1 - j
        if side in ("up", "down"):
            return plain(WHITE)(side, i, j, sw, sh)
        if y >= sh - 2:
            return FRAME
        if 15 <= y < sh - 2:
            return GLASS if not (i in (0, sw - 1)) else FRAME
        if y == 14:
            return FRAME
        if 4 <= y < 8:
            return BLUE
        return shade(WHITE, 0.97 if y < 2 else 1.0)

    # the walls at the ends, over the benches, and the corners of the long sides; the doors are bones of their own
    f.box("cassa", "fronte", (-W / 2, 0, -L / 2), (W, H, 1), panel)
    f.box("cassa", "retro", (-W / 2, 0, L / 2 - 1), (W, H, 1), None, like="fronte")
    for side, x in (("destra", W / 2 - 1), ("sinistra", -W / 2)):
        f.box("cassa", "spalla_a_" + side, (x, 0, -L / 2 + 1), (1, H, 5), panel if side == "destra" else None, like=None if side == "destra" else "spalla_a_destra")
        f.box("cassa", "spalla_b_" + side, (x, 0, L / 2 - 6), (1, H, 5), None, like="spalla_a_destra")
    # the floor, the roof in two steps, the frame under it
    f.box("cassa", "pavimento", (-W / 2, -1, -L / 2), (W, 1, L), plain((74, 79, 85)))
    f.box("cassa", "tetto", (-W / 2, H, -L / 2), (W, 2, L), plain(WHITE))
    f.box("cassa", "tetto_alto", (-W / 2 + 4, H + 2, -L / 2 + 4), (W - 8, 2, L - 8), plain(shade(WHITE, 0.96)))
    f.box("cassa", "telaio", (-W / 2 + 2, -4, -L / 2 + 2), (W - 4, 3, L - 4), plain(DARK))
    # the doors: two leaves on each side, glass over a white panel; they slide apart at the platforms
    for side, x in (("destra", W / 2 - 1), ("sinistra", -W / 2)):
        for leaf, z in (("a", -8), ("b", 0)):
            bone = f.bone("porta_%s_%s" % (side, leaf), (x, 0, z), "body")
            f.box(bone, "anta_%s_%s" % (side, leaf), (x, 0, z), (1, H - 2, 8), panel if (side, leaf) == ("destra", "a") else None, like=None if (side, leaf) == ("destra", "a") else "anta_destra_a")
    # the benches against the ends, the light in the roof
    for name, z, back in (("panca_fronte", -L / 2 + 1, -L / 2 + 1), ("panca_retro", L / 2 - 7, L / 2 - 2)):
        f.box("cassa", name, (-W / 2 + 1, 6, z), (W - 2, 2, 6), plain((88, 98, 110)), like=None if name == "panca_fronte" else "panca_fronte")
        f.box("cassa", name + "_schienale", (-W / 2 + 1, 8, back), (W - 2, 9, 1), plain((88, 98, 110)), like=None if name == "panca_fronte" else "panca_fronte_schienale")
        f.box("cassa", name + "_piede", (-W / 2 + 2, 0, z + 2), (W - 4, 6, 1), plain(DARK), like=None if name == "panca_fronte" else "panca_fronte_piede")
    f.box("cassa", "luce", (-6, H - 1, -2), (12, 1, 4), LAMP)
    # the arm, from the middle of the roof up to the grip on the rope, and the wheels that roll on the rails of the stations
    f.bone("braccio", (0, H + 4, 0), "body")
    f.box("braccio", "attacco", (-3, H + 4, -3), (6, 3, 6), plain(FRAME))
    f.box("braccio", "asta", (-1.5, H + 7, -1.5), (3, HANG - H - 14, 3), plain(STEEL))
    f.box("braccio", "carrello", (-3.5, HANG - 7, -7), (7, 5, 14), plain(DARK))
    f.box("braccio", "morsa", (-2, HANG - 2, -4), (4, 4, 8), plain((96, 102, 108)))
    for n, z in enumerate((-6, 4)):
        f.box("braccio", "rullo_%d" % n, (-4.5, HANG + 1, z - 1), (9, 2, 2), plain(RUBBER), like=None if n == 0 else "rullo_0")
    # who rides without a name: six people on the benches, two heights, coats of some colours
    coats = [(156, 62, 52), (52, 84, 128), (96, 112, 76), (180, 150, 92), (70, 70, 78), (130, 88, 120)]
    hair = [(48, 36, 28), (92, 72, 50), (176, 170, 160), (30, 28, 26), (120, 84, 46), (60, 46, 36)]
    for k in range(6):
        row = k % 2  # facing each other
        x = -10 + (k // 2) * 10
        z = -L / 2 + 3 if row == 0 else L / 2 - 8
        bone = f.bone("p%d" % k, (x, 8, z + 2.5), "body")
        f.box(bone, "busto_%d" % k, (x - 2.5, 8, z + 1), (5, 8, 3), plain(coats[k]))
        f.box(bone, "testa_%d" % k, (x - 2, 16, z + 0.5), (4, 4, 4), lambda side, i, j, w, h, k=k: hair[k] if side in ("up", "back") or j == 0 else (226, 186, 152))
        f.box(bone, "gambe_%d" % k, (x - 2.5, 6, z + (4 if row == 0 else -3)), (5, 2, 4), plain((54, 56, 64)))
    return f


# ---------------------------------------------------------------- the head of a pylon

def testata():
    """The arm across the line with the two trains of rollers the rope runs on, the walkway under it with its yellow rail, the head of the shaft."""
    f = Figure(4102, 256, 256, 0.02)
    f.bone("body", (0, 0, 0))
    f.box("body", "collo", (-7, -46, -7), (14, 18, 14), plain(ZINC))
    f.box("body", "traversa", (-HALF - 8, -30, -5), (round(2 * HALF + 16), 6, 10), plain(ZINC))
    f.box("body", "passerella", (-HALF - 8, -32, -12), (round(2 * HALF + 16), 1, 24), plain((120, 126, 130)))
    for side, z in (("a", -12), ("b", 11)):
        f.box("body", "parapetto_" + side, (-HALF - 8, -26, z), (round(2 * HALF + 16), 1, 1), plain(YELLOW), like=None if side == "a" else "parapetto_a")
        for k in range(5):
            f.box("body", "montante_%s_%d" % (side, k), (-HALF - 8 + k * (2 * HALF + 15) / 4, -31, z), (1, 5, 1), plain(YELLOW), like=None if (side, k) == ("a", 0) else "montante_a_0")
    for side, x in (("destra", HALF), ("sinistra", -HALF)):
        f.box("body", "sostegno_" + side, (x - 2, -24, -2), (4, 14, 4), plain(ZINC), like=None if side == "destra" else "sostegno_destra")
        f.box("body", "bilanciere_" + side, (x - 2.5, -10, -40), (5, 4, 80), plain(STEEL), like=None if side == "destra" else "bilanciere_destra")
        for k in range(8):
            z = -35 + k * 10
            f.box("body", "rulli_%s_%d" % (side, k), (x - 1.5, -6, z - 3), (3, 6, 6), plain(RUBBER), like=None if (side, k) == ("destra", 0) else "rulli_destra_0")
    return f


def fusto():
    """The shaft of a pylon far away, where the blocks are not there: a block wide and as high as one wants it."""
    f = Figure(4103, 64, 32, 0.02)
    f.bone("body", (0, 0, 0))
    f.box("body", "fusto", (-7, 0, -7), (14, 16, 14), plain(ZINC))
    return f


# ---------------------------------------------------------------- the wheel and the rails of a station

def ruota():
    """The wheel the rope goes round, flat under the roof: a rim of twenty-four pieces, eight spokes, the hub; it turns as the rope runs."""
    f = Figure(4104, 256, 256, 0.02)
    f.bone("body", (0, 0, 0))
    f.bone("ruota", (0, 0, 0), "body")
    f.box("ruota", "mozzo", (-6, -2, -6), (12, 8, 12), plain(DARK))
    for k in range(24):
        bone = f.bone("cerchio_%d" % k, (0, 0, 0), "ruota", (0, k * 15, 0))
        f.box(bone, "segmento_%d" % k, (-6, -2, HALF - 2), (12, 4, 3), plain((170, 60, 44)), like=None if k == 0 else "segmento_0")
    for k in range(8):
        bone = f.bone("raggio_%d" % k, (0, 0, 0), "ruota", (0, k * 45 + 7.5, 0))
        f.box(bone, "asta_%d" % k, (-1, -1, 6), (2, 2, round(HALF - 8)), plain((150, 54, 40)), like=None if k == 0 else "asta_0")
    f.box("body", "albero", (-3, 6, -3), (6, 30, 6), plain(DARK))
    return f


def binari():
    """The rail the cabins roll on in a station, off the rope: straight along both platforms, half round behind the wheel; the tyres that push them."""
    f = Figure(4105, 256, 256, 0.02)
    f.bone("body", (0, 0, 0))
    out = 13 * 16  # Linea.OUT
    for side, x in (("destra", HALF), ("sinistra", -HALF)):
        for k in range(4):  # in four lengths, that share their picture
            first = side == "destra" and k == 0
            f.box("body", "rotaia_%s_%d" % (side, k), (x - 1, 10, -out + k * out / 4), (2, 3, out // 4), plain(STEEL), like=None if first else "rotaia_destra_0")
            f.box("body", "trave_%s_%d" % (side, k), (x - 4, 13, -out + k * out / 4), (8, 4, out // 4), plain((84, 90, 96)), like=None if first else "trave_destra_0")
        for k in range(12):
            f.box("body", "gomma_%s_%d" % (side, k), (x - 6, 6, -out + 8 + k * 16), (3, 5, 5), plain(RUBBER), like=None if (side, k) == ("destra", 0) else "gomma_destra_0")
    for k in range(12):
        bone = f.bone("curva_%d" % k, (0, 0, 0), "body", (0, -90 + k * 15 + 7.5, 0))
        f.box(bone, "arco_%d" % k, (-5.5, 10, HALF - 1), (11, 3, 2), plain(STEEL), like=None if k == 0 else "arco_0")
        f.box(bone, "arco_trave_%d" % k, (-5.5, 13, HALF - 4), (11, 4, 8), plain((84, 90, 96)), like=None if k == 0 else "arco_trave_0")
    return f


MADE = {"cabina": cabina, "testata": testata, "fusto": fusto, "ruota": ruota, "binari": binari}


def lit(image):
    out = image.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            px[x, y] = px[x, y][:3] + (255,) if px[x, y][3] == 254 else (0, 0, 0, 0)
    return out


def day(image):
    out = image.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            if px[x, y][3] == 254:
                px[x, y] = (236, 232, 220, 255)
    return out


# ---------------------------------------------------------------- the shaft of the pylons, a block of the mod

def shaft():
    """Galvanised steel: a bright grey with the long streaks of the bath, the bolted ring of every joint; the top, the rungs."""
    os.makedirs(BLOCKS, exist_ok=True)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            streak = 0.96 + 0.06 * noise(x, 3) + 0.02 * math.sin(x * 1.7)
            ring = 0.86 if y in (0, 15) else 1.0
            img.putpixel((x, y), shade(ZINC, streak * ring * (0.98 + 0.04 * noise(x, y, 7))) + (255,))
    img.save(os.path.join(BLOCKS, "pilone_zincato.png"))
    top = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            top.putpixel((x, y), shade(ZINC, 0.8 if d < 4 else 0.95 if d < 6.5 else 1.02) + (255,))
    top.save(os.path.join(BLOCKS, "pilone_zincato_testa.png"))
    rung = Image.new("RGBA", (16, 16), shade(DARK, 1.1) + (255,))
    rung.save(os.path.join(BLOCKS, "pilone_zincato_piolo.png"))


def rope():
    """The rope: steel strands twisted, dark with grease, a lighter line where the light catches the twist."""
    os.makedirs(OUT, exist_ok=True)
    img = Image.new("RGBA", (16, 4))
    for y in range(4):
        for x in range(16):
            twist = (x + 2 * y) % 4 == 0
            img.putpixel((x, y), shade((58, 60, 62), 1.35 if twist else 0.95 + 0.08 * noise(x, y, 5)) + (255,))
    img.save(os.path.join(OUT, "fune.png"))


# ---------------------------------------------------------------- what stands in the stations

def furniture():
    """The turnstile, the ticket machine, the table that says what one sees, the name over the door."""
    import gen_architettura as draft
    from gen_architettura import PACK, Piece
    from gen_interni import ALL, R
    from gen_monumenti import TEXTURES, tint
    draft.OUT = os.path.join(PACK, "models", "block", "palazzi")
    F = "funivia_arredi"
    draft.SIZES.update({F: (128, 64), "scritta_funivia": (96, 32)})
    img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    px = img.load()

    def rect(x0, y0, x1, y1, colour, grain=0.03, seed=0):
        for y in range(y0, y1):
            for x in range(x0, x1):
                px[x, y] = tint(colour, 1 + grain * (noise(x, y, seed) - 0.5) * 2)

    rect(0, 0, 16, 32, (200, 205, 208), seed=1)  # brushed steel
    for y in range(32):
        for x in range(16):
            if y % 4 == 0:
                px[x, y] = tint((186, 191, 194), 1)
    rect(16, 0, 32, 32, (32, 72, 128), seed=2)  # the blue of the machine
    rect(18, 3, 30, 12, (26, 30, 34), 0.01, 3)  # its screen, lit
    for y in range(4, 11):
        for x in range(19, 29):
            px[x, y] = (196, 226, 236, 255) if (y in (5, 7, 9) and 20 <= x <= 27 - (y % 3)) else (34, 60, 74, 255)
    rect(19, 15, 23, 17, (20, 20, 22), 0.01, 4)  # where the card goes
    rect(25, 15, 29, 16, (200, 180, 90), 0.01, 5)  # where the coins go
    rect(19, 22, 29, 25, (18, 18, 20), 0.01, 6)  # where the ticket comes out
    rect(32, 0, 48, 16, (150, 120, 70), seed=7)  # the bronze of the table
    draw = ImageDraw.Draw(img)
    for k in range(8):  # its rays and the dots of the places
        a = k * math.pi / 4
        draw.line((40, 8, 40 + 7 * math.cos(a), 8 + 7 * math.sin(a)), fill=(104, 80, 44, 255))
    for x, y in ((35, 4), (44, 5), (37, 12), (45, 11), (41, 2)):
        px[x, y] = (230, 206, 140, 255)
    rect(32, 16, 48, 32, (205, 199, 186), seed=8)  # the stone of its stand
    rect(48, 0, 64, 16, (60, 66, 72), seed=9)  # dark steel
    rect(48, 16, 64, 32, (226, 178, 44), seed=10)  # the yellow of the arms
    rect(64, 0, 80, 16, (240, 240, 236), 0.01, 11)  # the white label of the machine
    words = ImageFont.truetype(os.path.join(FONTS, "segnaletica.ttf"), 7)
    draw.text((72, 4), "BIGLIETTI", font=words, fill=(32, 72, 128, 255), anchor="mm")
    draw.text((72, 11), "TICKETS", font=words, fill=(32, 72, 128, 255), anchor="mm")
    img.save(os.path.join(TEXTURES, F + ".png"))

    steel, blue, screen, bronze, stone, dark, arm, label = R(F, 0, 0, 16, 32), R(F, 16, 0, 32, 32), R(F, 18, 3, 30, 25), R(F, 32, 0, 48, 16), R(F, 32, 16, 48, 32), R(F, 48, 0, 64, 16), R(F, 48, 16, 64, 32), R(F, 64, 0, 80, 16)
    # the turnstile: a cabinet of steel with three arms, the free way at its side
    p = Piece("tornello", F, ao=False)
    p.box("cassa", (1, 0, 2), (6, 15, 14), steel, ALL)
    p.box("testa", (0.5, 15, 1.5), (6.5, 16, 14.5), dark, ALL)
    p.box("perno", (6, 10, 7), (8, 12, 9), dark, ALL)
    p.box("braccio_1", (8, 10.5, 7.5), (15.5, 11.5, 8.5), arm, ALL)
    p.box("braccio_2", (7, 6.2, 7.5), (8, 10, 8.5), arm, ALL, turn=("x", -22.5, (7.5, 10, 8)))
    p.box("braccio_3", (7, 12, 7.5), (8, 16, 8.5), arm, ALL, turn=("x", 22.5, (7.5, 12, 8)))
    p.write()
    # the ticket machine: two blocks high, the screen, the slots, the label
    p = Piece("biglietteria_automatica", F, ao=False)
    p.box("corpo", (1.5, 0, 5), (14.5, 28, 14), blue, "east west up south", {"south": blue})
    p.box("fronte", (1.5, 0, 4.98), (14.5, 22, 4.98), screen, "north")
    p.box("cappello", (1, 28, 4), (15, 31, 14.5), dark, ALL)
    p.box("etichetta", (2.5, 24, 4.2), (13.5, 27, 4.2), label, "north")
    p.box("mensola", (3, 11, 2.5), (13, 12, 5), dark, ALL)
    p.write()
    # the table that says what one sees: a stone stand, a bronze disc tilted towards whoever reads it
    p = Piece("tavola_panoramica", F, ao=False)
    p.box("piede", (5, 0, 5), (11, 11, 11), stone, ALL)
    p.box("base", (3, 0, 3), (13, 2, 13), stone, ALL)
    p.box("disco", (1, 11, 1), (15, 12.5, 15), bronze, ALL, turn=("x", -22.5, (8, 11.5, 8)))
    p.write()
    # the name over the door, letters of blue steel
    big = Image.new("L", (96 * 8, 32 * 8), 0)
    pen = ImageDraw.Draw(big)
    size = 200
    while True:
        font = ImageFont.truetype(os.path.join(FONTS, "segnaletica.ttf"), size)
        x0, y0, x1, y1 = pen.textbbox((0, 0), "FUNIVIA", font=font)
        if x1 - x0 <= 92 * 8 and y1 - y0 <= 26 * 8:
            break
        size -= 4
    pen.text((96 * 4 - (x0 + x1) / 2, 32 * 4 - (y0 + y1) / 2), "FUNIVIA", font=font, fill=255)
    mask = big.resize((96, 32), Image.Resampling.BOX)
    letters = Image.new("RGBA", (96, 32), (0, 0, 0, 0))
    for y in range(32):
        for x in range(96):
            if mask.getpixel((x, y)) > 110:
                letters.putpixel((x, y), hexc("#1E5AA0") + (255,))
    letters.save(os.path.join(TEXTURES, "scritta_funivia.png"))
    p = Piece("scritta_funivia", "scritta_funivia", ao=False)
    p.box("parola", (0, 2.6, 15.4), (48, 13.3, 15.4), R("scritta_funivia", 0, 0, 96, 32), "north")
    p.write()


if __name__ == "__main__":
    shaft()
    rope()
    furniture()
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.dirname(MESH), exist_ok=True)
    sheet = sys.argv[1] if len(sys.argv) > 1 else None
    mcp = Mcp()
    try:
        bodies = []
        for name, make in MADE.items():
            f = make()
            day(f.skin.img).save(os.path.join(OUT, name + ".png"))
            skins = [(name, day(f.skin.img))]
            if name == "cabina":
                lit(f.skin.img).save(os.path.join(OUT, name + "_luci.png"))
                skins.append((name + "_luci", lit(f.skin.img)))
            code = entita_bb.build(mcp, "funivia", name, f.dictionary(), skins, name.capitalize() + "Model")
            bodies.append(entita_bb.geometry(name, code))
            print(name, len(f.boxes), "boxes, sheet full up to", sum(s[1] for s in f.shelves), "of", f.size[1])
        with open(MESH, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.shape("it.trapanimafia.world.client.funivia", "FuniviaMesh", DOC, "\n".join(bodies)))
        print(MESH)
        if sheet:
            entita_bb.sheet(mcp, sheet, [("funivia/" + n, None, 0, v) for n in MADE for v in ("three-quarter", "left", "front")], cols=3, size=600)
    finally:
        mcp.close()
