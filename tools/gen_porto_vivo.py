#!/usr/bin/env python3
"""
What comes and goes on the quays (docs/EVENTS.md): the banner of the fishermen who stay ashore because the fuel costs more than the fish, the gangway of the ships,
the welcome to who comes ashore for a day.

    python -E tools/gen_porto_vivo.py                    the texture (art/blockbench/textures) and the drafts (.../bozze/.../block/palazzi)
    python -P -E tools/blockbench_mcp.py porta palazzi   takes them through the MCP: projects, checks, exports
    python -P -E tools/sync_arredi.py                   brings the exports into the mod
"""
import math
import os

from PIL import Image

from gen_botteghe_textures import FONT
from gen_palazzi import ALL, Pen, Piece, R, TEXTURES, draft, hexc, tint

P = "porto_vivo"
LETTERS = {**FONT, "F": "xxxx..xx.x..x..", "H": "x.xx.xxxxx.xx.x", "M": "x.xxxxxxxx.xx.x"}
draft.SIZES.update({P: (128, 64), "benvenuti": (128, 64)})


def words(img, x, y, text, size, colour):
    """Capitals of three dots by five, as large as one likes: painted with a brush on a sheet, so not too straight."""
    for k, ch in enumerate(text):
        glyph = LETTERS.get(ch)
        if not glyph:
            continue
        for i, dot in enumerate(glyph):
            if dot == "x":
                for a in range(size):
                    for b in range(size):
                        px, py = x + (k * 4 + i % 3) * size + a, y + i // 3 * size + b + (1 if size > 1 and k % 5 == 3 else 0)
                        if 0 <= px < img.width and 0 <= py < img.height:
                            img.putpixel((px, py), tint(hexc(colour), 1))


def textures():
    img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    pen = Pen(img, 921)
    for y in range(32):  # a bed sheet, with the creases of where it was folded
        for x in range(96):
            fold = 0.94 if x % 24 == 0 or y == 16 else 1.0
            img.putpixel((x, y), tint(hexc("#EDE9DE"), fold * (0.97 + 0.04 * math.sin(x * 0.21 + y * 0.1)) * (1 + pen.rng.uniform(-0.015, 0.015))))
    words(img, 1, 5, "GASOLIO CARO", 2, "#A3232B")
    words(img, 2, 22, "BARCHE FERME RETI VUOTE", 1, "#24324A")
    pen.rect(96, 0, 104, 32, "#B98B55", 0.06)  # the poles
    for y in range(32):
        for x in range(96):
            img.putpixel((x, 32 + y), tint(hexc("#DDD8CB"), (0.97 + 0.04 * math.sin(x * 0.21 + y * 0.1)) * (1 + pen.rng.uniform(-0.015, 0.015))))
    # the gangway: ribbed aluminium, the rails, the canvas with the name of the town
    for y in range(32):
        for x in range(96, 128):
            if x >= 104:
                img.putpixel((x, y), tint(hexc("#A9B0B6"), (0.86 if y % 4 == 0 else 1.04) * (1 + pen.rng.uniform(-0.03, 0.03))))
    pen.rect(96, 32, 112, 48, "#D7DBDE", 0.03)
    pen.rect(112, 32, 128, 48, "#2F5D8C", 0.03)
    pen.rect(96, 48, 112, 64, "#3A4046", 0.05)
    pen.rect(112, 48, 128, 64, "#C9A14A", 0.04)
    img.save(os.path.join(TEXTURES, P + ".png"))
    # the welcome: the blue of the sea below, a white sail, the words in the languages of who comes
    img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    pen = Pen(img, 922)
    for y in range(32):
        for x in range(96):
            wave = 25 + 2.2 * math.sin(x * 0.17) + 1.1 * math.sin(x * 0.41 + 1)
            base = "#2F6FA8" if y > wave else "#F6F3EA"
            img.putpixel((x, y), tint(hexc(base), (1.12 if abs(y - wave) < 0.8 else 1) * (1 + pen.rng.uniform(-0.012, 0.012))))
            img.putpixel((x, 32 + y), tint(hexc("#E9E5DA"), 1 + pen.rng.uniform(-0.012, 0.012)))
    words(img, 5, 4, "BENVENUTI A", 2, "#1F4E79")
    words(img, 20, 15, "TRAPANI", 2, "#C8483C")
    pen.rect(96, 0, 104, 32, "#C9CED2", 0.05)
    img.save(os.path.join(TEXTURES, "benvenuti.png"))


def pieces():
    front, back, pole = R(P, 0, 0, 96, 32), R(P, 0, 32, 96, 64), R(P, 96, 0, 98, 32)
    p = Piece("striscione_gasolio", P, ao=False)
    p.box("asta_1", (0.6, 0, 7.4), (1.8, 30, 8.6), pole, ALL)
    p.box("asta_2", (46.2, 0, 7.4), (47.4, 30, 8.6), pole, ALL)
    p.box("telo", (0, 13, 7.1), (48, 29, 7.3), front, "north south", {"south": back})
    p.write()
    front, back, pole = R("benvenuti", 0, 0, 96, 32), R("benvenuti", 0, 32, 96, 64), R("benvenuti", 96, 0, 98, 32)
    p = Piece("striscione_benvenuti", "benvenuti", ao=False)
    p.box("asta_1", (0.4, 0, 7), (2, 46, 9), pole, ALL)
    p.box("asta_2", (46, 0, 7), (47.6, 46, 9), pole, ALL)
    p.box("telo", (1, 29, 7.8), (47, 45, 8.2), front, "north south", {"south": front})
    p.write()
    # the gangway: from the quay, at the side of whoever comes to it, up to the door of the ship, five blocks away
    floor, rail, cloth, dark, brass = R(P, 104, 0, 128, 32), R(P, 96, 32, 112, 48), R(P, 112, 32, 128, 48), R(P, 96, 48, 112, 64), R(P, 112, 48, 128, 64)
    p = Piece("passerella_nave", P, ao=False)
    near, rise = -64, 14.5  # the end on the quay, towards whoever uses it
    for k in range(20):  # the way up, in low steps: four pixels long, not a pixel high
        z = near + 4 * k
        y = 1 + rise * k / 19
        p.box("piano_%d" % k, (2, y - 1, z), (30, y, z + 4), floor, "up north south")
        p.box("fianco_a_%d" % k, (1, y - 2.4, z), (2.2, y + 0.8, z + 4), rail, ALL)
        p.box("fianco_b_%d" % k, (29.8, y - 2.4, z), (31, y + 0.8, z + 4), rail, ALL)
        p.box("telo_a_%d" % k, (1.4, y + 3, z), (1.8, y + 13, z + 4), cloth, "east west")
        p.box("telo_b_%d" % k, (30.2, y + 3, z), (30.6, y + 13, z + 4), cloth, "east west")
        p.box("corrimano_a_%d" % k, (1, y + 14.4, z), (2.2, y + 15.6, z + 4), brass, ALL)
        p.box("corrimano_b_%d" % k, (29.8, y + 14.4, z), (31, y + 15.6, z + 4), brass, ALL)
        if k % 5 == 2:
            p.box("montante_a_%d" % k, (1, y, z + 1.4), (2.2, y + 15, z + 2.6), rail, ALL)
            p.box("montante_b_%d" % k, (29.8, y, z + 1.4), (31, y + 15, z + 2.6), rail, ALL)
    for n, x in enumerate((2.2, 27.8)):
        p.box("ruota_%d" % n, (x, 0, near + 6.6), (x + 2, 2.4, near + 9), dark, ALL)
    p.write()


if __name__ == "__main__":
    textures()
    pieces()
