#!/usr/bin/env python3
"""
What flies over the fires of the summer (phase 20 [PV-15], phase 26 [VF-14]): the light helicopter with its bucket on a rope and the amphibious plane that scoops up the sea,
generic both, no name and no badge; and the pictures of the fire itself: the flames in eight frames, the puffs of the smoke. Drawn here pixel by pixel; bones, boxes and exports
through the Blockbench MCP (art/blockbench/aib), geometry written into the mod as it comes out (AibMesh.java).

    python -P -E tools/gen_aib.py              pictures, projects, AibMesh.java
    python -P -E tools/gen_aib.py out.png      and a sheet of the two

Eight pixels to the metre, facing north (the front at -z); the pivot of the helicopter is under its rotor, the plane's in the middle of its hull.
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import entita_bb  # noqa: E402
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402
from entita_bb import Figure, hexc, shade  # noqa: E402
from PIL import Image  # noqa: E402

FEATURE = os.path.join(ROOT, "src", "features", "provincia", "client")
OUT = os.path.join(FEATURE, "resources", "assets", "trapani_mafia", "textures", "entity", "fuoco")
MESH = os.path.join(FEATURE, "java", "it", "trapanimafia", "provincia", "client", "fuoco", "AibMesh.java")
WHITE, RED, YELLOW, DARK, STEEL, GLASS, ORANGE = (238, 238, 234), hexc("#C2352B"), hexc("#F0B92A"), (52, 55, 60), (158, 164, 170), (74, 98, 116), hexc("#E8722A")


def body_paint(base, band, lo, hi):
    """Sheet metal with a band along it."""
    def paint(side, i, j, w, h):
        if side in ("right", "left") and lo <= j < hi:
            return band
        return shade(base, {"up": 1.05, "down": 0.68, "front": 0.98, "back": 0.9}.get(side, 1.0) * (0.92 if j == h - 1 else 1.0))
    return paint


def elicottero():
    """A light helicopter, ten metres: a round cabin with much glass, the engine behind the mast, the thin tail with its fin, the skids; under it the orange bucket on its rope."""
    f = Figure(3301, 512, 256, 0.012)
    f.bone("body", (0, 0, 0))

    def cabin(side, i, j, w, h):
        if side == "front":
            return GLASS if j < h - 5 and 1 < i < w - 2 and i != w // 2 else shade(WHITE, 0.98)
        if side in ("right", "left"):
            front = i if side == "left" else w - 1 - i
            if 2 < j < 10 and (2 < front < 11 or 13 < front < 22):
                return shade(GLASS, 1.25 if (front + j) % 9 in (3, 4) else 1.0)
            if 11 <= j < 14:
                return RED
            return shade(WHITE, 0.98 if front not in (12, 23) else 0.8)
        return shade(WHITE, 1.04 if side == "up" else 0.66)
    f.box("body", "cabina", (-7, -10, -20), (14, 17, 28), cabin)
    f.box("body", "muso", (-6, -10, -25), (12, 11, 5), lambda side, i, j, w, h: GLASS if side in ("front", "up") and j < 6 and 0 < i < w - 1 else shade(WHITE, 0.95))
    f.box("body", "pancia", (-5, -12, -18), (10, 2, 26), lambda side, i, j, w, h: shade(WHITE, 0.72))
    f.box("body", "motore", (-5, 7, -8), (10, 6, 20), body_paint(WHITE, RED, 2, 4))
    f.box("body", "scarico", (-2, 9, 12), (4, 3, 4), lambda side, i, j, w, h: (30, 30, 32) if side == "back" else (90, 92, 96))
    f.box("body", "raccordo", (-4, -5, 8), (8, 11, 12), body_paint(WHITE, RED, 5, 8))
    f.box("body", "trave_coda", (-2, 0, 20), (4, 5, 34), body_paint(WHITE, RED, 1, 3))
    f.box("body", "deriva", (-0.5, 0, 50), (1, 16, 8), lambda side, i, j, w, h: RED if j < 7 else WHITE)
    f.box("body", "deriva_sotto", (-0.5, -6, 50), (1, 6, 5), lambda *_: WHITE)
    f.box("body", "piano_coda", (-9, 2, 42), (18, 1, 5), lambda side, i, j, w, h: WHITE if 2 < i < w - 3 else RED)
    f.box("body", "albero", (-1, 13, -1), (2, 5, 2), lambda *_: STEEL)
    for s in (1, -1):
        name = "destro" if s > 0 else "sinistro"
        f.box("body", "pattino_" + name, (s * 9 - 0.5, -18, -20), (1, 1, 34), lambda *_: DARK)
        for k, z in enumerate((-10, 4)):
            f.box("body", "gamba_%s_%d" % (name, k), (s * 9 - 0.5 if s > 0 else -9.5, -17, z), (1, 6, 1), lambda *_: DARK)
            f.box("body", "traversa_%s_%d" % (name, k), (4 if s > 0 else -9, -12, z), (5, 1, 1), lambda *_: DARK)
    f.box("body", "luce", (-1, 13, 6), (2, 1, 2), lambda *_: (240, 60, 50, 254))
    f.bone("rotore", (0, 18, 0), "body")
    for k, turn in enumerate(((44, 3), (3, 44))):
        f.box("rotore", "pala_%d" % k, (-turn[0], 18, -turn[1] / 2) if k == 0 else (-turn[0] / 2, 18, -turn[1]), (2 * turn[0], 1, 3) if k == 0 else (3, 1, 2 * turn[1]), lambda side, i, j, w, h: YELLOW if (i < 3 or i >= w - 3) and w > h or (j < 3 or j >= h - 3) and h > w else (62, 64, 68))
    f.box("rotore", "mozzo", (-2, 17, -2), (4, 3, 4), lambda *_: STEEL)
    f.bone("rotore_coda", (2, 10, 54), "body")
    f.box("rotore_coda", "pala_coda", (2, 3, 53), (1, 14, 2), lambda side, i, j, w, h: YELLOW if j < 2 or j >= h - 2 else (62, 64, 68))
    f.bone("cavo", (0, -12, 0), "body")
    f.box("cavo", "fune", (-0.5, -76, -0.5), (1, 64, 1), lambda *_: (44, 44, 46))
    f.box("cavo", "benna", (-5, -88, -5), (10, 11, 10), lambda side, i, j, w, h: (96, 150, 190) if side == "up" else shade(ORANGE, 1.1 if j == 0 else 0.86 if j % 4 == 3 else 1.0))
    f.box("cavo", "maniglia", (-5, -77, -0.5), (10, 1, 1), lambda *_: STEEL)
    return f


def anfibio():
    """The plane that drinks from the sea, twenty metres long: a hull like a boat, the straight wing on top of it with the two engines, the small floats at its ends, the high tail;
    yellow, with red ends that are seen from far off."""
    f = Figure(3302, 1024, 512, 0.012)
    f.bone("body", (0, 0, 0))

    def hull(side, i, j, w, h):
        if side in ("right", "left"):
            if j >= h - 7:
                return shade(RED, 1.0 if j != h - 7 else 0.85)
            if j == 5 and i % 9 in (3, 4):
                return GLASS
            return shade(YELLOW, 1.02 if j < 4 else 0.97)
        return shade(YELLOW, 1.05) if side == "up" else shade(RED, 0.72) if side == "down" else YELLOW
    f.box("body", "scafo", (-10, -12, -48), (20, 26, 84), hull)
    f.box("body", "prua", (-8, -10, -62), (16, 20, 14), lambda side, i, j, w, h: shade(RED, 0.95) if j >= h - 7 and side != "up" else YELLOW)
    f.box("body", "punta", (-5, -7, -70), (10, 13, 8), lambda side, i, j, w, h: shade(RED, 0.95) if j >= h - 5 and side != "up" else shade(YELLOW, 0.97))
    f.box("body", "cabina", (-8, 14, -46), (16, 6, 16), lambda side, i, j, w, h: GLASS if side in ("front", "right", "left") and 0 < j < 5 and i % 5 != 4 else YELLOW)
    f.box("body", "chiglia", (-5, -16, -44), (10, 4, 60), lambda side, i, j, w, h: shade(RED, 0.7 if side == "down" else 0.9))
    f.box("body", "scafo_coda", (-7, -4, 36), (14, 18, 22), lambda side, i, j, w, h: shade(YELLOW, 1.04 if side == "up" else 0.7 if side == "down" else 0.98))
    f.box("body", "coda", (-4, 2, 58), (8, 12, 24), lambda side, i, j, w, h: shade(YELLOW, 1.04 if side == "up" else 0.7 if side == "down" else 0.98))
    f.box("body", "deriva", (-1.5, 14, 60), (3, 30, 20), lambda side, i, j, w, h: RED if j < 12 else shade(YELLOW, 0.98))
    f.box("body", "piano_coda", (-38, 32, 62), (76, 2, 13), lambda side, i, j, w, h: RED if (i < 12 or i >= w - 12) and side in ("up", "down") else shade(YELLOW, 1.03 if side == "up" else 0.75))
    # the wing, one straight piece on the back of the hull
    f.box("body", "ala", (-112, 20, -20), (224, 3, 24), lambda side, i, j, w, h: RED if side in ("up", "down") and (i < 26 or i >= w - 26) else shade(YELLOW, 1.04 if side == "up" else 0.74 if side == "down" else 0.9))
    for s in (1, -1):
        name = "destro" if s > 0 else "sinistro"
        f.box("body", "motore_" + name, (s * 34 - 5, 16, -38), (10, 10, 32), lambda side, i, j, w, h: DARK if side == "front" and math.hypot(i - 4.5, j - 4.5) < 4 else shade(YELLOW, 1.03 if side == "up" else 0.72 if side == "down" else 0.95))
        f.box("body", "galleggiante_" + name, (s * 92 - 3, 6, -20), (6, 6, 22), lambda side, i, j, w, h: shade(RED, 0.8 if side == "down" else 1.0))
        f.box("body", "montante_" + name, (s * 92 - 1, 12, -14), (2, 8, 8), lambda *_: STEEL)
        f.bone("elica_" + name, (s * 34, 21, -39), "body")
        f.box("elica_" + name, "pale_v_" + name, (s * 34 - 1, 8, -39.5), (2, 26, 1), lambda side, i, j, w, h: YELLOW if j < 2 or j >= h - 2 else (58, 60, 64))
        f.box("elica_" + name, "pale_o_" + name, (s * 34 - 13, 20, -39.5), (26, 2, 1), lambda side, i, j, w, h: YELLOW if i < 2 or i >= w - 2 else (58, 60, 64))
        f.box("elica_" + name, "ogiva_" + name, (s * 34 - 1.5, 19.5, -42), (3, 3, 4), lambda *_: RED)
        f.box("body", "luce_" + name, (112 if s > 0 else -113, 21, -16), (1, 1, 2), lambda *_, s=s: (70, 220, 110, 254) if s > 0 else (240, 60, 50, 254))
    return f


def flames():
    """Eight frames of a tongue of fire, thirty-two pixels by forty-eight, side by side: white at the root, then yellow, orange, red, with sparks that come off the top."""
    rng = random.Random(77)
    sheet = Image.new("RGBA", (32 * 8, 48))
    lobes = [(rng.uniform(0, math.tau), rng.uniform(0.7, 1.4), rng.uniform(5, 26), rng.uniform(3.2, 6.2), rng.uniform(22, 44)) for _ in range(6)]
    for frame in range(8):
        for y in range(48):
            for x in range(32):
                up = 47 - y  # from the ground
                heat = 0.0
                for phase, speed, cx, wide, high in lobes:
                    beat = math.sin(math.tau * frame / 8 * (1 if speed < 1 else 2) + phase)
                    h = high * (0.82 + 0.18 * beat)
                    if up < h:
                        sway = 2.6 * math.sin(math.tau * frame / 8 + phase + up * 0.16) * up / h
                        w = wide * (1 - (up / h) ** 1.5) + 0.4
                        heat = max(heat, (1 - abs(x - cx - sway) / w) * (1.15 - 0.75 * up / h))
                if heat <= 0.05:
                    if rng.random() < 0.004 and up > 20:
                        sheet.putpixel((frame * 32 + x, y), (255, 190, 80, 255))
                    continue
                c = (255, 246, 196) if heat > 0.82 else (255, 212, 84) if heat > 0.58 else (252, 150, 38) if heat > 0.32 else (214, 74, 24) if heat > 0.14 else (150, 40, 22)
                sheet.putpixel((frame * 32 + x, y), c + (255,))
    return sheet


def puffs():
    """Four puffs of smoke, thirty-two pixels a side, side by side: round, uneven, thin at the edge."""
    sheet = Image.new("RGBA", (32 * 4, 32))
    for k in range(4):
        rng = random.Random(500 + k)
        balls = [(16 + rng.uniform(-6, 6), 16 + rng.uniform(-6, 6), rng.uniform(5, 9)) for _ in range(9)]
        for y in range(32):
            for x in range(32):
                much = 0.0
                light = 0.0
                for bx, by, r in balls:
                    d = math.hypot(x - bx, y - by) / r
                    if d < 1:
                        much += (1 - d * d) * 0.75
                        light = max(light, 1 - math.hypot(x - bx + r * 0.35, y - by + r * 0.4) / r)
                edge = max(0, 1 - (math.hypot(x - 16, y - 16) / 15.8) ** 2) ** 1.3
                a = min(1, much) * edge
                if a > 0.06:
                    g = 150 + int(70 * max(0, light)) + rng.randint(-5, 5)
                    sheet.putpixel((k * 32 + x, y), (g, g, g, int(min(1, a * 1.25) * 215)))
    return sheet


DOC = """What flies over the fires, as the Blockbench MCP exports it from art/blockbench/aib, eight pixels to the metre. Written by tools/gen_aib.py: change it there."""

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.dirname(MESH), exist_ok=True)
    os.makedirs(os.path.join(ART, "textures"), exist_ok=True)
    flames().save(os.path.join(OUT, "fiamme.png"))
    puffs().save(os.path.join(OUT, "fumo.png"))
    mcp = Mcp()
    try:
        bodies = []
        for name, make in (("elicottero", elicottero), ("anfibio", anfibio)):
            f = make()
            f.skin.img.save(os.path.join(OUT, name + ".png"))
            code = entita_bb.build(mcp, "aib", name, f.dictionary(), [(name, f.skin.img)], name.capitalize() + "Model")
            bodies.append(entita_bb.geometry(name, code))
            print(name, len(f.boxes), "boxes, sheet full up to", sum(s[1] for s in f.shelves), "of", f.size[1])
        with open(MESH, "w", encoding="utf-8", newline="\n") as out:
            out.write(entita_bb.shape("it.trapanimafia.provincia.client.fuoco", "AibMesh", DOC, "\n".join(bodies)))
        print(MESH)
        if len(sys.argv) > 1:
            entita_bb.sheet(mcp, sys.argv[1], [("aib/" + n, None, 0, v) for n in ("elicottero", "anfibio") for v in ("three-quarter", "left", "front")], cols=3, size=640)
    finally:
        mcp.close()
