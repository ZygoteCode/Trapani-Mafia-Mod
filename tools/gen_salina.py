#!/usr/bin/env python3
"""
The crust of a salting basin, as one who gathers it by hand sees it (docs/studi/CULTURA_SICILIANA.md, section 3): whole, in white plates with their
raised edges; broken by the shovel, its plates loose and tilted; and the "mamma caura", the hard rosy bottom that must not be touched.

    python -E tools/gen_salina.py                       the texture (art/blockbench/textures) and the drafts (.../bozze/.../block/palazzi)
    python -P -E tools/blockbench_mcp.py porta palazzi   takes them through the MCP: projects, checks, exports
    python -P -E tools/sync_arredi.py                   brings the exports into the mod
"""
import math
import os

from PIL import Image

from gen_palazzi import ALL, NOT_BACK, Pen, Piece, R, TEXTURES, draft, hexc, tint

draft.SIZES.update({"salina": (64, 64)})
S = "salina"
WHITE, SHADE, ROSE, MUD = "#F2F0EA", "#D6D6D4", "#D9B3A6", "#A98472"


def textures():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    pen = Pen(img, 911)
    # the crust: plates about a hand wide, their borders raised by the salt that keeps growing there
    seeds = [(pen.rng.uniform(0, 32), pen.rng.uniform(0, 32)) for _ in range(22)]
    for y in range(32):
        for x in range(32):
            near = sorted(math.hypot((x - a + 16) % 32 - 16, (y - b + 16) % 32 - 16) for a, b in seeds)
            edge = near[1] - near[0]
            f = 1.05 if edge < 1.1 else 0.93 if edge < 2 else 0.985 + 0.02 * ((x * 7 + y * 13) % 5 == 0)
            img.putpixel((x, y), tint(hexc(WHITE if edge >= 2 or edge < 1.1 else SHADE), min(1.06, f) * (1 + pen.rng.uniform(-0.015, 0.015))))
    # the edges of the plates, in layers
    for y in range(8):
        for x in range(32):
            img.putpixel((32 + x, y), tint(hexc(WHITE if y % 3 else SHADE), 1 + pen.rng.uniform(-0.04, 0.03)))
    # the bottom: rosy clay as hard as stone, wet, with some grains left on it
    for y in range(32):
        for x in range(32):
            wet = 0.5 + 0.5 * math.sin(x * 0.4 + math.sin(y * 0.5) * 1.4)
            c = hexc(ROSE if wet > 0.45 else MUD)
            f = 0.94 + 0.1 * wet + pen.rng.uniform(-0.025, 0.025)
            img.putpixel((x, 32 + y), tint(hexc(WHITE), 0.97) if pen.rng.random() < 0.035 else tint(c, f))
    # what is seen when the bottom has been broken: grey mud
    for y in range(16):
        for x in range(16):
            img.putpixel((32 + x, 32 + y), tint(hexc("#6E655C"), 0.9 + 0.2 * pen.rng.random()))
    img.save(os.path.join(TEXTURES, S + ".png"))


CRUST, EDGE, BOTTOM, MIRE = R(S, 0, 0, 16, 16), R(S, 32, 0, 48, 8), R(S, 0, 32, 16, 48), R(S, 32, 32, 48, 48)
OTHER = R(S, 16, 16, 32, 32)


def pieces():
    p = Piece("crosta_salina", S, ao=False)
    p.box("crosta", (0, 0, 0), (16, 1.6, 16), CRUST, ALL, {"north": EDGE, "south": EDGE, "east": EDGE, "west": EDGE})
    for k, (x, z, w, d) in enumerate(((2, 3, 3, 2), (9.5, 8, 2.4, 3), (4.6, 11.4, 2.6, 2))):
        p.box("grani_%d" % k, (x, 1.6, z), (x + w, 2.1, z + d), OTHER, "north south east west up")
    p.write()
    p = Piece("crosta_rotta", S, ao=False)
    p.box("fondo", (0, 0, 0), (16, 0.5, 16), BOTTOM, ALL)
    for k, (a, b, axis, angle) in enumerate((((0.4, 0.9, 0.5), (7.4, 2.4, 7), "x", 8), ((8.2, 0.8, 0.8), (15.4, 2.3, 8.2), "z", -9), ((0.8, 0.9, 8), (6.6, 2.4, 15.2), "z", 10), ((7.6, 1.2, 9), (15, 2.7, 15.4), "x", -7))):
        middle = ((a[0] + b[0]) / 2, a[1], (a[2] + b[2]) / 2)
        p.box("lastra_%d" % k, a, b, CRUST if k % 2 else OTHER, ALL, {s: EDGE for s in "north south east west".split()}, turn=(axis, angle, middle))
    p.write()
    p = Piece("mamma_caura", S, ao=False)
    p.box("fondo", (0, 0, 0), (16, 0.5, 16), BOTTOM, ALL)
    p.write()
    p = Piece("mamma_rotta", S, ao=False)
    p.box("fondo", (0, 0, 0), (16, 0.4, 16), BOTTOM, ALL)
    p.box("buca", (4, 0.42, 4.6), (12, 0.46, 11.6), MIRE, "up")
    for k, (x, z) in enumerate(((3, 4), (11.4, 5.2), (5, 11.4), (10.6, 11))):
        p.box("zolla_%d" % k, (x, 0.4, z), (x + 2.2, 1.6, z + 1.8), MIRE, "north south east west up", turn=("y", 20 * k - 30, (x + 1, 0.4, z + 1)))
    p.write()


if __name__ == "__main__":
    textures()
    pieces()
