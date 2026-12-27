#!/usr/bin/env python3
"""
Paint on the goggles as the game draws it (forze/client/Schizzi), over a picture of the field: SchizziTest writes the shapes in build/anteprime-vernice/schizzo.json.

    python -X utf8 tools/preview_schizzo.py picture.png out.png [age 0..1]
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def main():
    base = Image.open(sys.argv[1]).convert("RGBA")
    age = float(sys.argv[3]) if len(sys.argv) > 3 else 0.25
    w, h = base.size
    scale = 3  # a pixel of the interface, as it is on a screen of this size
    gw, gh = w // scale, h // scale
    over = Image.new("RGBA", (gw, gh), (0, 0, 0, 0))
    d = ImageDraw.Draw(over)
    colour = (0x54, 0xAA, 0xE0, int(205 * min(1, (1 - age) * 1.8)))
    with open(os.path.join(ROOT, "build", "anteprime-vernice", "schizzo.json"), encoding="utf-8") as f:
        shapes = json.load(f)
    unit = gh / 100
    for (sx, sy), drops in zip(((62, 34), (30, 62)), shapes):
        for g in drops:
            cx, cy, r = gw * sx / 100 + g["x"] * unit, gh * sy / 100 + g["y"] * unit, g["r"] * unit
            step = max(1, round(r / 5))
            y = int(-r)
            while y < r:
                half = math.sqrt(max(0, r * r - (y + step / 2) ** 2))
                if half >= 0.5:
                    d.rectangle((int(cx - half), int(cy + y), int(cx + half) - 1, int(cy + y + step) - 1), fill=colour)
                y += step
            if g["cola"]:
                half = max(1, r * 0.16)
                d.rectangle((int(cx - half), int(cy + r * 0.7), int(cx + half) - 1, int(cy + r * (1 + 2.6 * min(1, age * 1.6)))), fill=colour)
    base.alpha_composite(over.resize((gw * scale, gh * scale), Image.NEAREST))
    base.convert("RGB").save(sys.argv[2])
    print(sys.argv[2])


if __name__ == "__main__":
    main()
