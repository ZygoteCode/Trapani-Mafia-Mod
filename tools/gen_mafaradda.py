#!/usr/bin/env python3
"""
The bowl where the couscous is worked, seen from above: the glazed clay, the semolina as flour and as grains, the hand, the water.

    python -P -E tools/gen_mafaradda.py [out.png]      textures/gui/cucina/mafaradda.png (320 x 256), and a larger one to look at

The sheet: the bowl 164 x 164 at 0,0 (its middle at 82,82); the flour 128 x 128 at 168,0 and the grains 128 x 128 at 168,128, to be laid over one another; the hand 44 x 60 at 0,168 (its
palm at 22,30); the lumps at 48,168 (10 x 9), 60,168 (8 x 7), 70,168 (6 x 6); a small bowl of water 34 x 34 at 84,168.
"""
import math
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "usi", "client", "resources", "assets", "trapani_mafia", "textures", "gui", "cucina", "mafaradda.png")
W, H = 320, 256


def shade(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c[:3])


def mix(a, b, t):
    return tuple(round(a[k] + (b[k] - a[k]) * t) for k in range(3))


def put(img, x, y, c, a=255):
    if 0 <= x < W and 0 <= y < H:
        img.putpixel((x, y), tuple(c[:3]) + (a,))


def bowl(img, rng):
    """Red clay outside, honey glaze inside, with the green and brown strokes that the potters give it."""
    clay, glaze, green, brown = (176, 92, 56), (226, 186, 112), (84, 128, 74), (134, 78, 42)
    cx, cy = 81.5, 81.5
    for y in range(164):
        for x in range(164):
            dx, dy = x - cx, y - cy
            d, a = math.hypot(dx, dy), math.atan2(dy, dx)
            light = -(dx + dy) / (d + 1e-6) / math.sqrt(2)  # from the top left
            if d > 81.5:
                continue
            if d > 80.2:
                c = shade(clay, 0.42)
            elif d > 75:  # the lip: round, so lit on one side
                c = shade(clay, 1.06 + 0.26 * light * math.cos((d - 77.6) / 2.6 * 1.2) - 0.1 * abs(d - 77.6) / 2.6)
            elif d > 74:
                c = shade(clay, 0.55)
            else:
                # the wall goes down to the bottom: dark where it turns away from the light, that is on the side of the lamp
                wall = max(0.0, (d - 56) / 18)
                c = shade(glaze, 1.0 - 0.34 * wall * light - 0.12 * wall)
                wave = 66 + 2.6 * math.sin(a * 11)
                if abs(d - wave) < 1.4:
                    c = mix(c, green, 0.72)
                if abs(d - 71.4) < 1.1:
                    c = mix(c, brown, 0.6)
                k = a * 11 / (2 * math.pi)
                if abs(d - 60.5) < 1.5 and abs(k - round(k)) < 0.1:
                    c = mix(c, brown, 0.66)
            put(img, x, y, shade(c, 1 + rng.uniform(-0.025, 0.025)))
    # the shine of the glaze
    for k in range(150):
        a = math.radians(205 + k * 0.32)
        for r, f in ((69.0, 0.5), (69.8, 0.3)):
            x, y = round(cx + math.cos(a) * r), round(cy + math.sin(a) * r)
            put(img, x, y, mix(img.getpixel((x, y)), (255, 250, 232), f))


def edge(x, y, rng_wave):
    """How far a point is inside the heap, which is not quite round."""
    dx, dy = x - 63.5, y - 63.5
    a = math.atan2(dy, dx)
    r = 57 + 2.2 * math.sin(a * 3 + rng_wave) + 1.4 * math.sin(a * 7 + rng_wave * 2)
    return r - math.hypot(dx, dy), dx, dy


def flour(img, rng):
    """Fine semolina: soft, with the furrows of the fingers."""
    base = (240, 212, 142)
    for y in range(128):
        for x in range(128):
            d, dx, dy = edge(x, y, 0.7)
            if d < 0:
                continue
            a, r = math.atan2(dy, dx), math.hypot(dx, dy)
            ridge = math.sin(r * 0.52 - a * 2.0)  # a spiral, as the hand has gone
            c = shade(base, 1.0 + 0.055 * ridge - 0.0016 * (dx + dy) + rng.uniform(-0.03, 0.03))
            if d < 5:
                c = shade(c, 0.9 + 0.02 * d)
            put(img, 168 + x, y, c, 255 if d > 1.5 else 150)


def grains(img, rng):
    """The same heap turned into grains: each a small bead with its light and its shadow."""
    under = (196, 148, 66)
    for y in range(128):
        for x in range(128):
            d, dx, dy = edge(x, y, 2.1)
            if d >= 0:
                put(img, 168 + x, 128 + y, shade(under, 0.94 + rng.uniform(-0.05, 0.05)), 255 if d > 1.5 else 150)
    tones = ((246, 214, 128), (238, 200, 108), (252, 226, 152), (228, 184, 92))
    spots = []
    for _ in range(5200):
        x, y = rng.uniform(3, 125), rng.uniform(3, 125)
        if edge(x, y, 2.1)[0] > 1.5 and all((x - a) ** 2 + (y - b) ** 2 > 3.4 for a, b in spots[-260:]):
            spots.append((x, y))
    for x, y in sorted(spots, key=lambda s: s[1]):
        c = rng.choice(tones)
        x, y = round(x), round(y)
        for dx, dy, f in ((0, 0, 1.12), (1, 0, 1.0), (0, 1, 0.96), (1, 1, 0.78)):
            put(img, 168 + x + dx, 128 + y + dy, shade(c, f))


# ---------------------------------------------------------------------- the hand

def capsule(p, a, b, ra, rb):
    """Signed distance from a limb that goes from a to b and grows thinner."""
    ax, ay, bx, by = a[0], a[1], b[0], b[1]
    t = max(0.0, min(1.0, ((p[0] - ax) * (bx - ax) + (p[1] - ay) * (by - ay)) / ((bx - ax) ** 2 + (by - ay) ** 2)))
    return math.hypot(p[0] - ax - (bx - ax) * t, p[1] - ay - (by - ay) * t) - (ra + (rb - ra) * t)


FINGERS = [((15.5, 26), (9.5, 7.5), 3.5, 2.7), ((20.5, 24), (18, 3.6), 3.7, 2.8), ((25.6, 25), (27, 4.8), 3.5, 2.7), ((30, 28), (35, 11.5), 3.1, 2.4), ((14, 37), (3.6, 25.5), 3.9, 2.8)]


def skin(p):
    parts = [(capsule(p, a, b, ra, rb), k) for k, (a, b, ra, rb) in enumerate(FINGERS)]
    parts.append((capsule(p, (18.5, 31), (26.5, 32), 7.4, 7.2), 9))
    parts.append((capsule(p, (22, 34), (22.5, 44), 8.6, 6.6), 9))
    parts.append((capsule(p, (22.5, 42), (23, 62), 6.4, 7.0), 10))
    return min(parts)


def hand(img, ox, oy):
    flesh, cuff = (222, 168, 128), (236, 238, 240)
    for y in range(60):
        for x in range(44):
            p = (x + 0.5, y + 0.5)
            d, part = skin(p)
            if d > 0.9:
                continue
            sleeve = y >= 52
            base = cuff if sleeve else flesh
            if d > -0.1:
                put(img, ox + x, oy + y, (86, 52, 38) if not sleeve else (92, 98, 108))
                continue
            gx, gy = skin((p[0] + 0.6, p[1]))[0] - skin((p[0] - 0.6, p[1]))[0], skin((p[0], p[1] + 0.6))[0] - skin((p[0], p[1] - 0.6))[0]
            round_ = max(0.0, 1 + d / 4)  # 1 at the border, 0 in the middle
            f = 1.04 - 0.17 * round_ * (gx + gy) / 1.2
            others = sorted(capsule(p, a, b, ra, rb) for a, b, ra, rb in FINGERS)
            if not sleeve and part < 9 and others[1] < 0.5:
                f *= 0.8  # where two fingers touch
            c = shade(base, f)
            if y == 52:
                c = shade(cuff, 0.7)
            put(img, ox + x, oy + y, c)
    for a, b, ra, rb in FINGERS:  # the nails, the knuckles
        n = math.hypot(b[0] - a[0], b[1] - a[1])
        ux, uy = (b[0] - a[0]) / n, (b[1] - a[1]) / n
        for s in (-0.8, 0.2, 1.1):
            for w in (-0.9, 0, 0.9):
                put(img, ox + int(b[0] + ux * s - uy * w), oy + int(b[1] + uy * s + ux * w), (246, 206, 180) if w <= 0 else (232, 186, 158))
        kx, ky = a[0] + (b[0] - a[0]) * 0.46, a[1] + (b[1] - a[1]) * 0.46
        for w in (-1, 0, 1):
            put(img, ox + int(kx - uy * w), oy + int(ky + ux * w), shade(flesh, 0.84))
    # a ring of gold: whoever does this has been doing it for years
    for x in range(22, 30):
        for y in range(15, 17):
            if capsule((x + 0.5, y + 0.5), *FINGERS[2]) < -0.2:
                put(img, ox + x, oy + y, (244, 206, 96) if y == 15 else (196, 150, 52))


def lump(img, ox, oy, w, h, rng):
    for y in range(h):
        for x in range(w):
            dx, dy = (x + 0.5 - w / 2) / (w / 2), (y + 0.5 - h / 2) / (h / 2)
            d = math.hypot(dx, dy) * (1 + 0.1 * math.sin(math.atan2(dy, dx) * 5))
            if d <= 1:
                c = shade((236, 206, 146), 1.1 - 0.22 * (dx + dy)) if d < 0.78 else (150, 108, 56)
                put(img, ox + x, oy + y, shade(c, 1 + rng.uniform(-0.03, 0.03)))


def water(img, ox, oy):
    """A small bowl, white and blue, for the water and the salt."""
    for y in range(34):
        for x in range(34):
            dx, dy = x - 16.5, y - 16.5
            d, a = math.hypot(dx, dy), math.atan2(dy, dx)
            light = -(dx + dy) / (d + 1e-6) / math.sqrt(2)
            if d > 16.6:
                continue
            if d > 15.6:
                c = (70, 82, 104)
            elif d > 12.4:
                c = shade((240, 240, 232), 1 + 0.1 * light)
                k = a * 8 / (2 * math.pi)
                if abs(k - round(k)) < 0.2 and 13 < d < 15.2:
                    c = (64, 104, 168)
            elif d > 11.6:
                c = (150, 160, 176)
            else:
                c = shade((134, 192, 216), 1 - 0.12 * light + 0.05 * math.sin(d * 1.3))
            put(img, ox + x, oy + y, c)
    for x, y in ((10, 11), (11, 10), (12, 10), (13, 9), (21, 22), (22, 21)):
        put(img, ox + x, oy + y, (236, 248, 252))


def main():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    rng = random.Random(20)
    bowl(img, rng)
    flour(img, rng)
    grains(img, rng)
    hand(img, 0, 168)
    for k, (x, w, h) in enumerate(((48, 10, 9), (60, 8, 7), (70, 6, 6))):
        lump(img, x, 168, w, h, random.Random(k))
    water(img, 84, 168)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    img.save(OUT)
    print(OUT)
    if len(sys.argv) > 1:
        back = Image.new("RGBA", (W, H), (52, 60, 66, 255))
        back.alpha_composite(img)
        back.resize((W * 3, H * 3), Image.NEAREST).convert("RGB").save(sys.argv[1])


if __name__ == "__main__":
    main()
