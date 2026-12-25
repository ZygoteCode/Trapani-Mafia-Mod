#!/usr/bin/env python3
"""
The wind (phase 14 [TF-25]): the washing on its racks, the flags, the little flags of a feast, the fronds of the palms, the reeds, the leaves of the trees. The blocks of the game stand still, so what moves is
the picture on them: some frames one under the other, with the .mcmeta that plays them. Nothing is drawn again: each picture is read, its first frame if it already has some, and bent.

    python tools/gen_vento.py [name...]  writes the frames in the place of the pictures (after any generator that draws them again), of all or of those named
    python tools/gen_vento.py --fermo    puts back the still pictures
"""
import glob
import json
import math
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
N = 8

# what, how it bends, how long a frame stays (ticks), whether one frame melts into the next; for a cloth the parts of the sheet that are cloth
PICTURES = {
    "verde/fronda_canarie": ("fronda", 4, False), "verde/fronda_dattero": ("fronda", 4, False), "verde/fronda_secca": ("fronda", 5, False),
    "colture/canna": ("canna", 4, False),
    "verde/foglie_olivo": ("foglie", 5, True), "verde/foglie_eritrina": ("foglie", 6, True), "verde/foglie_ficus": ("foglie", 7, True), "verde/foglie_oleandro": ("foglie", 6, True),
    "verde/foglie_palma": ("foglie", 5, True), "verde/foglie_agrumi": ("foglie", 7, True),
    "verde/foglie_eritrina_verde": ("foglie", 6, True), "verde/foglie_oleandro_verde": ("foglie", 6, True), "verde/foglie_agrumi_verdi": ("foglie", 7, True),
    "verde/foglie_agrumi_zagara": ("foglie", 7, True),
    "arredi/stendibiancheria": ("panno", 4, True, [(0, 4, 8, 16), (8, 8, 16, 16), (16, 0, 24, 8), (24, 0, 32, 8), (16, 8, 24, 16), (24, 8, 32, 16)]),
    "arredi/pista_colori": ("luci", 10, False),
    "arredi/bandierine": ("bandierine", 3, False), "arredi/striscione_scuola": ("panno", 5, True, [(0, 0, 128, 50)]), "arredi/striscione_grest": ("panno", 5, True, None),
}


def path(name):
    return next(iter(glob.glob(os.path.join(ROOT, "src", "features", "*", "*", "resources", "assets", "trapani_mafia", "textures", "block", *(name + ".png").split("/")))), None)


def still(p):
    """The picture without its frames."""
    im, meta = Image.open(p).convert("RGBA"), p + ".mcmeta"
    if os.path.exists(meta):
        a = json.load(open(meta, encoding="utf-8")).get("animation", {})
        im = im.crop((0, 0, a.get("width", im.width), a.get("height", min(im.width, im.height))))
    return np.asarray(im)


def lit(a, k):
    out = a.astype(float)
    out[..., :3] *= k[..., None]
    return np.clip(out, 0, 255).astype(np.uint8)


def frond(a, t):
    """Held at its left end: the farther along, the more it goes up and down."""
    h, w = a.shape[:2]
    out = np.zeros_like(a)
    for x in range(w):
        d = round(2.2 * math.sin(t - x * 0.03) * (x / w) ** 1.8)
        out[max(0, d):h + min(0, d), x] = a[max(0, -d):h - max(0, d), x]
    return out


def reed(a, t):
    h, w = a.shape[:2]
    out = np.zeros_like(a)
    for y in range(h):
        d = round(1.4 * math.sin(t - y * 0.05) * ((h - y) / h) ** 1.5)
        out[y, max(0, d):w + min(0, d)] = a[y, max(0, -d):w - max(0, d)]
    return out


def leaves(a, t):
    """The leaves turn and shine in waves, and come back to the same place on every side of the block."""
    h, w = a.shape[:2]
    y, x = np.mgrid[0:h, 0:w]
    wave = np.sin(t - 2 * math.pi * (x / w + y / h)) * 0.5 + np.sin(2 * t - 2 * math.pi * (2 * x / w - y / h)) * 0.3
    return lit(a, 1 + 0.13 * wave)


def cloth(a, t, parts):
    out = a.copy()
    for x0, y0, x1, y1 in parts or [(0, 0, a.shape[1], a.shape[0])]:
        y, x = np.mgrid[y0:y1, x0:x1]
        loose = 0.35 + 0.65 * (y - y0) / max(1, y1 - y0 - 1)  # held by its upper edge
        fold = np.sin(t - (x - x0) * 2 * math.pi / max(8, (x1 - x0) / 2) - (y - y0) * 0.12)
        out[y0:y1, x0:x1] = lit(a[y0:y1, x0:x1], 1 + 0.12 * fold * loose)
    return out


def pennants(a, t):
    """Each little flag by itself: its point swings, its upper edge stays on the string."""
    out = a.copy()
    out[0:16] = 0
    for y in range(0, 16):
        for x in range(a.shape[1]):
            if a[y, x, 3]:
                d = round(1.5 * math.sin(t + (x // 8) * 0.9) * (y / 11) ** 1.3)
                q = x + d
                if 0 <= q < a.shape[1] and q // 8 == x // 8:
                    out[y, q] = a[y, x]
    return out


def lights(a, t):
    """The floor of a dance: the four colours go round, one at a time brighter than the others."""
    n, half = round(t / (2 * math.pi) * N), a.shape[0] // 2
    cells = [a[:half, :half], a[:half, half:], a[half:, half:], a[half:, :half]]
    turned = [lit(cells[(k + n) % 4], np.full((half, half), 1.12 if (k + n) % 2 == 0 else 0.62)) for k in range(4)]
    return np.concatenate([np.concatenate([turned[0], turned[1]], 1), np.concatenate([turned[3], turned[2]], 1)], 0)


def main(argv):
    only = [a for a in argv if not a.startswith("--")]
    for name, what in PICTURES.items():
        if only and name not in only:
            continue
        p = path(name)
        if p is None:
            print("not there:", name)
            continue
        a, kind = still(p), what[0]
        if "--fermo" in argv:
            Image.fromarray(a).save(p, optimize=True)
            if os.path.exists(p + ".mcmeta"):
                os.remove(p + ".mcmeta")
            continue
        frames = []
        for k in range(N):
            t = 2 * math.pi * k / N
            frames.append(frond(a, t) if kind == "fronda" else reed(a, t) if kind == "canna" else leaves(a, t) if kind == "foglie" else pennants(a, t) if kind == "bandierine" else lights(a, t) if kind == "luci" else cloth(a, t, what[3]))
        Image.fromarray(np.concatenate(frames)).save(p, optimize=True)
        with open(p + ".mcmeta", "w", encoding="utf-8", newline="\n") as f:
            json.dump({"animation": {"width": a.shape[1], "height": a.shape[0], "frametime": what[1], "interpolate": what[2]}}, f)
        print("%-28s %3dx%d, %d frames" % (name, a.shape[1], a.shape[0], N))


if __name__ == "__main__":
    main(sys.argv[1:])
