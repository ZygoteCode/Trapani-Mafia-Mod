#!/usr/bin/env python3
"""
The hazard lights of the vehicles (phase 16 [NC-71]): from the picture of the lights of each vehicle (tools/gen_veicoli.py writes <kind>_luci.png with only
what shines) only the amber of the indicators is kept, in <kind>_frecce.png; the game draws it blinking when the vehicle has broken down.

    python -E tools/gen_frecce.py
"""
import glob
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DIR = os.path.join(ROOT, "src", "features", "vehicles", "client", "resources", "assets", "trapani_mafia", "textures", "entity", "veicolo")


def amber(p):
    r, g, b, a = p
    return a > 0 and r > 200 and 110 <= g <= 175 and b < 90


for f in sorted(glob.glob(os.path.join(DIR, "*_luci.png"))):
    im = Image.open(f).convert("RGBA")
    out = Image.new("RGBA", im.size, (0, 0, 0, 0))
    src, dst = im.load(), out.load()
    n = 0
    for y in range(im.height):
        for x in range(im.width):
            if amber(src[x, y]):
                dst[x, y] = (255, 168, 40, 255)
                n += 1
    name = os.path.basename(f).replace("_luci.png", "_frecce.png")
    out.save(os.path.join(DIR, name))
    print(name, n, "pixels")
