#!/usr/bin/env python3
"""
Texture generator for the Trapani Mafia vehicles (motorino, utilitaria, motocarro), four paint colours each.

    python tools/gen_vehicle_textures.py

The boxes and texture offsets mirror VehicleModels.java: every box is painted face by face with the standard
Minecraft cube UV layout (top and bottom on the first row, then the four sides). Writes
src/features/vehicles/client/resources/assets/trapani_mafia/textures/entity/veicolo/<type>_<n>.png and
reports/vehicles-preview.png. Everything is drawn here; no external assets.
"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "vehicles", "client", "resources", "assets", "trapani_mafia", "textures", "entity", "veicolo")
PREVIEW = os.path.join(ROOT, "reports", "vehicles-preview.png")

BLACK = (28, 28, 30)
TYRE = (36, 36, 38)
HUB = (150, 152, 158)
CHROME = (190, 194, 200)
GLASS = (150, 196, 222)
GLASS_DARK = (96, 140, 170)
LIGHT = (250, 244, 200)
TAIL = (196, 40, 36)
SEAT = (60, 44, 36)
WOOD = (150, 108, 64)
PLATE = (236, 236, 236)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


def faces(u, v, w, h, d):
    """Rectangles (x, y, w, h) of the six faces of a box at texture offset (u, v)."""
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "side_a": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "side_b": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }


def fill(img, rect, color):
    x, y, w, h = rect
    ImageDraw.Draw(img).rectangle([x, y, x + w - 1, y + h - 1], fill=color + (255,))


def box(img, u, v, w, h, d, color, deco=None):
    f = faces(u, v, w, h, d)
    fill(img, f["up"], shade(color, 1.12))
    fill(img, f["down"], shade(color, 0.6))
    for side in ("side_a", "side_b", "front", "back"):
        fill(img, f[side], shade(color, 0.95 if side in ("front", "back") else 0.88))
    if deco:
        deco(img, f)
    return f


def inset(rect, l, t, r, b):
    x, y, w, h = rect
    return (x + l, y + t, max(1, w - l - r), max(1, h - t - b))


def wheel(img, u, v, w, h, d):
    def deco(im, f):
        for side in ("side_a", "side_b"):
            x, y, ww, hh = f[side]
            fill(im, (x + ww // 4, y + hh // 4, max(1, ww // 2), max(1, hh // 2)), HUB)
    box(img, u, v, w, h, d, TYRE, deco)


SKINS = [(232, 190, 150), (206, 160, 118), (176, 126, 88)]
SHIRTS = [(70, 90, 140), (180, 60, 50), (230, 230, 225), (60, 110, 70)]


def driver(img, u, v, k):
    """Head (8x8x8) at (u, v) and torso (8x10x4) at (u + 32, v) of the city driver."""
    skin = SKINS[k % len(SKINS)]
    hair = (50, 36, 28) if k % 2 == 0 else (90, 90, 92)

    def head_deco(im, f):
        fill(im, f["up"], hair)
        for side in ("side_a", "side_b", "back"):
            x, y, w, h = f[side]
            fill(im, (x, y, w, 3), hair)
        x, y, w, h = f["front"]
        fill(im, (x, y, w, 2), hair)
        fill(im, (x + 1, y + 3, 2, 1), (40, 40, 40))
        fill(im, (x + 5, y + 3, 2, 1), (40, 40, 40))
        fill(im, (x + 3, y + 6, 2, 1), shade(skin, 0.75))
    box(img, u, v, 8, 8, 8, skin, head_deco)
    box(img, u + 32, v, 8, 10, 4, SHIRTS[k % len(SHIRTS)])


# ------------------------------------------------------------------ motorino (64x64)

def motorino(color):
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    box(img, 0, 0, 6, 2, 14, (70, 72, 76))                     # floorboard
    box(img, 0, 16, 8, 7, 10, color, lambda im, f: fill(im, inset(f["back"], 2, 1, 2, 4), TAIL))   # rear cowl, tail light
    box(img, 0, 33, 7, 2, 10, SEAT)                             # seat
    box(img, 40, 0, 8, 12, 2, color, lambda im, f: fill(im, inset(f["front"], 3, 1, 3, 9), CHROME))  # leg shield, badge
    box(img, 40, 14, 2, 9, 2, CHROME)                           # steering column
    box(img, 36, 26, 12, 1, 1, BLACK)                           # handlebar
    box(img, 48, 14, 3, 2, 1, LIGHT)                            # headlight
    wheel(img, 40, 30, 2, 6, 6)
    driver(img, 0, 48, sum(color) % 7)
    return img


# ------------------------------------------------------------------ utilitaria (256x128)

def utilitaria(color):
    img = Image.new("RGBA", (256, 128), (0, 0, 0, 0))

    def chassis_deco(im, f):
        fx, fy, fw, fh = f["front"]
        fill(im, (fx + 2, fy + 2, 5, 3), LIGHT)                 # headlights
        fill(im, (fx + fw - 7, fy + 2, 5, 3), LIGHT)
        fill(im, (fx + 9, fy + 3, fw - 18, 2), (50, 50, 54))    # grille
        fill(im, (fx, fy + fh - 2, fw, 2), (60, 60, 64))        # bumper
        bx, by, bw, bh = f["back"]
        fill(im, (bx + 2, by + 2, 4, 3), TAIL)                  # tail lights
        fill(im, (bx + bw - 6, by + 2, 4, 3), TAIL)
        fill(im, (bx + bw // 2 - 4, by + 4, 8, 3), PLATE)       # plate
        fill(im, (bx, by + bh - 2, bw, 2), (60, 60, 64))
        for side in ("side_a", "side_b"):
            sx, sy, sw, sh = f[side]
            fill(im, (sx, sy + sh - 2, sw, 2), (60, 60, 64))    # sill
            fill(im, (sx + 18, sy + 1, 1, sh - 3), shade(color, 0.7))  # door lines
            fill(im, (sx + 32, sy + 1, 1, sh - 3), shade(color, 0.7))

    def cabin_deco(im, f):
        fill(im, inset(f["front"], 2, 1, 2, 2), GLASS)          # windscreen
        fill(im, inset(f["back"], 3, 1, 3, 3), GLASS_DARK)      # rear window
        for side in ("side_a", "side_b"):
            sx, sy, sw, sh = f[side]
            fill(im, (sx + 2, sy + 1, sw // 2 - 3, sh - 3), GLASS)
            fill(im, (sx + sw // 2 + 1, sy + 1, sw // 2 - 3, sh - 3), GLASS)
        ux, uy, uw, uh = f["up"]
        fill(im, (ux + 2, uy + 2, uw - 4, 1), shade(color, 0.8))  # roof edge

    box(img, 0, 0, 28, 8, 52, color, chassis_deco)
    box(img, 0, 60, 26, 14, 30, color, cabin_deco)
    wheel(img, 160, 0, 4, 8, 8)
    driver(img, 160, 16, sum(color) % 7)

    def sign_deco(im, f):
        for side in ("front", "back", "side_a", "side_b"):
            sx, sy, sw, sh = f[side]
            fill(im, (sx, sy + 1, sw, 1), (40, 40, 44))          # dark band with the lettering

    box(img, 200, 0, 8, 3, 4, (250, 214, 64), sign_deco)        # taxi roof light (shown only on taxis)
    return img


# ------------------------------------------------------------------ motocarro (128x128)

def motocarro(color):
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))

    def cabin_deco(im, f):
        fx, fy, fw, fh = f["front"]
        fill(im, (fx + 2, fy + 2, fw - 4, 8), GLASS)            # windscreen
        fill(im, (fx + fw // 2 - 2, fy + 12, 4, 3), LIGHT)      # single headlight
        for side in ("side_a", "side_b"):
            sx, sy, sw, sh = f[side]
            fill(im, (sx + 2, sy + 2, sw - 4, 7), GLASS)        # door windows
        bx, by, bw, bh = f["back"]
        fill(im, (bx + 3, by + 2, bw - 6, 5), GLASS_DARK)

    box(img, 0, 0, 18, 18, 14, color, cabin_deco)
    box(img, 0, 32, 20, 2, 24, WOOD, lambda im, f: [fill(im, (f["up"][0], f["up"][1] + k, f["up"][2], 1), shade(WOOD, 0.75))
                                                    for k in range(3, f["up"][3], 4)])
    box(img, 64, 0, 1, 5, 24, color)                            # sides
    box(img, 64, 30, 20, 5, 1, color, lambda im, f: fill(im, inset(f["back"], 7, 1, 7, 1), PLATE))
    box(img, 0, 64, 12, 3, 38, (64, 64, 68))                    # chassis
    wheel(img, 110, 0, 2, 6, 6)
    driver(img, 0, 108, sum(color) % 7)
    # the load of a street vendor: four kinds of crate, the fruit on top, and the loudspeaker
    fruits = [((206, 52, 40), (232, 84, 60)), ((236, 142, 40), (250, 176, 72)), ((92, 52, 110), (128, 76, 146)), ((236, 210, 70), (120, 160, 70))]
    for k, (fruit, light) in enumerate(fruits):
        def crate(im, f, fruit=fruit, light=light):
            x, y, w, h = f["up"]
            for j in range(h):
                for i in range(w):
                    im.putpixel((x + i, y + j), (shade(WOOD, 0.9) if i in (0, w - 1) or j in (0, h - 1) else light if (i + 2 * j) % 3 == 0 else fruit if (i + j) % 2 else shade(fruit, 0.86)) + (255,))
            for side in ("side_a", "side_b", "front", "back"):
                x, y, w, h = f[side]
                fill(im, (x, y + 2, w, 1), shade(fruit, 0.6))
        box(img, 100, 40 + 10 * k, 8, 4, 6, WOOD, crate)

    def horn(im, f):
        x, y, w, h = f["front"]
        fill(im, (x, y, w, h), (70, 70, 74))
        fill(im, (x + 1, y + 1, w - 2, h - 2), (30, 30, 32))
    box(img, 100, 100, 4, 4, 5, (188, 190, 194), horn)
    box(img, 100, 110, 2, 1, 2, (60, 60, 64))
    return img


# ------------------------------------------------------------------ autobus (512x256)

def autobus(color):
    img = Image.new("RGBA", (512, 256), (0, 0, 0, 0))
    stripe = (40, 80, 150) if color != (40, 80, 150) else (230, 230, 230)

    def hull_deco(im, f):
        for side in ("side_a", "side_b"):
            x, y, w, h = f[side]
            fill(im, (x, y + 30, w, 4), stripe)                 # livery stripe
            for k in range(4, w - 12, 18):                      # windows
                fill(im, (x + k, y + 8, 14, 16), GLASS)
            fill(im, (x + 8, y + 8, 12, 30), GLASS_DARK)        # doors
            fill(im, (x + w // 2, y + 8, 12, 30), GLASS_DARK)
        x, y, w, h = f["front"]
        fill(im, (x + 2, y + 2, w - 4, 6), (30, 30, 30))       # destination display
        fill(im, (x + 6, y + 3, w - 12, 4), (240, 150, 40))
        fill(im, (x + 2, y + 10, w - 4, 16), GLASS)            # windscreen
        fill(im, (x + 3, y + 30, 6, 3), LIGHT)
        fill(im, (x + w - 9, y + 30, 6, 3), LIGHT)
        bx, by, bw, bh = f["back"]
        fill(im, (bx + 4, by + 8, bw - 8, 12), GLASS_DARK)
        fill(im, (bx + 3, by + 30, 5, 3), TAIL)
        fill(im, (bx + bw - 8, by + 30, 5, 3), TAIL)
        ux, uy, uw, uh = f["up"]
        fill(im, (ux + 6, uy + 20, uw - 12, 30), shade(color, 0.85))   # roof units

    box(img, 0, 0, 40, 40, 144, color, hull_deco)
    wheel(img, 368, 0, 6, 12, 12)
    driver(img, 368, 40, sum(color) % 7)
    return img


COLORS = {
    "motorino": [(200, 54, 46), (111, 168, 220), (143, 209, 181), (242, 226, 182)],
    "utilitaria": [(179, 38, 30), (232, 232, 230), (46, 95, 168), (227, 178, 60)],
    "motocarro": [(127, 178, 216), (196, 50, 44), (78, 138, 74), (226, 214, 180)],
    "autobus": [(236, 236, 232), (232, 128, 40), (70, 140, 80), (40, 80, 150)],
}
MAKERS = {"motorino": motorino, "utilitaria": utilitaria, "motocarro": motocarro, "autobus": autobus}


def main():
    os.makedirs(OUT, exist_ok=True)
    tiles = []
    for kind, colors in COLORS.items():
        for i, c in enumerate(colors):
            img = MAKERS[kind](c)
            img.save(os.path.join(OUT, f"{kind}_{i}.png"))
            tiles.append(img)
    w = sum(t.width for t in tiles) + 8 * (len(tiles) + 1)
    h = max(t.height for t in tiles) + 16
    sheet = Image.new("RGBA", (w, h), (44, 48, 56, 255))
    x = 8
    for t in tiles:
        sheet.alpha_composite(t, (x, 8))
        x += t.width + 8
    os.makedirs(os.path.dirname(PREVIEW), exist_ok=True)
    sheet.save(PREVIEW)
    print(len(tiles), "texture veicolo scritte")


if __name__ == "__main__":
    main()
