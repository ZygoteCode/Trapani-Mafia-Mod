#!/usr/bin/env python3
"""
People of the previews dressed with the clothes of the shops (phase 22): takes the figures tools/preview_gente.py has written and lays over each the sheets of tools/gen_vestiti.py, where the game would
draw them over the body.

    python -P -E tools/preview_vestiti.py place "giacca_velluto,pantaloni_velluto,scarpe_cuoio;camicia_sarde,bermuda,sandali;..."      figures 0, 1, ... of build/anteprime-gente/<place>-figure.json
"""
import json
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHEETS = os.path.join(ROOT, "src", "features", "economy", "main", "resources", "assets", "trapani_mafia", "textures", "entity", "equipment")
OUT = os.path.join(ROOT, "build", "anteprime-gente")
S = 4


def flipped(limb):
    """The sheet of a limb of the other side: every face mirrored, the two sides changed about. 16 by 16 of the game."""
    out = Image.new("RGBA", limb.size, (0, 0, 0, 0))
    for (x, y, w, h), (tx, ty) in {(4, 0, 4, 4): (4, 0), (8, 0, 4, 4): (8, 0), (0, 4, 4, 12): (8, 4), (4, 4, 4, 12): (4, 4), (8, 4, 4, 12): (0, 4), (12, 4, 4, 12): (12, 4)}.items():
        out.paste(limb.crop((x * S, y * S, (x + w) * S, (y + h) * S)).transpose(Image.FLIP_LEFT_RIGHT), (tx * S, ty * S))
    return out


def dress(skin, clothes):
    big = skin.resize((skin.width * S, skin.height * S), Image.NEAREST)
    # the jackets and the trousers of the figure itself are taken off
    for box in ((16, 32, 40, 48), (40, 32, 56, 48), (48, 48, 64, 64), (0, 32, 16, 48), (0, 48, 16, 64)):
        big.paste((0, 0, 0, 0), tuple(v * S for v in box))
    for name in clothes:
        for layer in ("humanoid_leggings", "humanoid"):
            path = os.path.join(SHEETS, layer, name + ".png")
            if not os.path.exists(path):
                continue
            sheet = Image.open(path).convert("RGBA")
            for (x, y, w), places in {(16, 16, 24): [(16, 32, False)], (40, 16, 16): [(40, 32, False), (48, 48, True)], (0, 16, 16): [(0, 32, False), (0, 48, True)]}.items():
                part = sheet.crop((x * S, y * S, (x + w) * S, (y + 16) * S))
                for tx, ty, other in places:
                    big.alpha_composite(flipped(part) if other else part, (tx * S, ty * S))
    return big


def main():
    place, wanted = sys.argv[1:3]
    path = os.path.join(OUT, place + "-figure.json")
    with open(path, encoding="utf-8") as f:
        figures = json.load(f)
    for n, clothes in enumerate(wanted.split(";")):
        if n < len(figures) and clothes:
            figure = figures[n]
            name = os.path.join(OUT, "%s_vestito_%d.png" % (place, n))
            dress(Image.open(os.path.join(ROOT, figure["texture"])).convert("RGBA"), clothes.split(",")).save(name)
            figure["texture"] = os.path.relpath(name, ROOT).replace("\\", "/")
            figure["hide"] = sorted(set(figure.get("hide", [])) | {"gonna_davanti", "gonna_dietro", "pancia_giacca", "sciarpa", "cappuccio", "zaino", "borsa", "fondina"})
    with open(path, "w", encoding="utf-8") as f:
        json.dump(figures, f, indent=1)
    print(len(figures), "figures")


if __name__ == "__main__":
    main()
