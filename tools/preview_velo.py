#!/usr/bin/env python3
"""
What the module of the addictions draws on the screen (ombre/client/Velo, Cinema), laid over a picture of the town: VeloTest writes the rectangles in build/pagine/velo.json.

    python -X utf8 tools/preview_velo.py out.png name [picture.png]
"""
import json
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
W, H, SCALE = 427, 240, 3  # a pixel of the interface is three of the screen


def main():
    with open(os.path.join(ROOT, "build", "pagine", "velo.json"), encoding="utf-8") as f:
        fills = json.load(f)[sys.argv[2]]
    base = Image.open(sys.argv[3]).convert("RGBA").resize((W * SCALE, H * SCALE), Image.LANCZOS) if len(sys.argv) > 3 else Image.new("RGBA", (W * SCALE, H * SCALE), (0, 0, 0, 255))
    for x0, y0, x1, y1, c in fills:
        if x1 > x0 and y1 > y0:
            base.alpha_composite(Image.new("RGBA", ((x1 - x0) * SCALE, (y1 - y0) * SCALE), (c >> 16 & 255, c >> 8 & 255, c & 255, c >> 24 & 255)), (x0 * SCALE, y0 * SCALE))
    base.convert("RGB").save(sys.argv[1])
    print(sys.argv[1], len(fills))


if __name__ == "__main__":
    main()
