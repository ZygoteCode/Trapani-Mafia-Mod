#!/usr/bin/env python3
"""
A sketch of an app of the phone, without the game: the frame of the phone, the bar with the name of the app and its lines, drawn from the Italian texts of
the mod (lang/it_it.json of the features) with sample values, the colours the app uses. A sketch, not a screenshot: it says so at the bottom.

    python -X utf8 -E tools/anteprima_telefono.py out.png "Title" key|arg1|arg2|#RRGGBB ...
"""
import glob
import json
import os
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def texts():
    out = {}
    for p in glob.glob(os.path.join(ROOT, "src", "features", "*", "main", "lang", "it_it.json")):
        with open(p, encoding="utf-8") as f:
            out.update(json.load(f))
    return out


def fill(text, args, lang):
    args = [lang.get(a, a) if a.startswith("trapani_mafia.") else a for a in args]
    for k, a in enumerate(args):
        text = text.replace("%" + str(k + 1) + "$s", a)
    for a in args:
        text = text.replace("%s", a, 1)
    return text


def wrap(draw, text, font, width):
    words, lines, line = text.split(), [], ""
    for w in words:
        test = (line + " " + w).strip()
        if draw.textlength(test, font=font) <= width:
            line = test
        else:
            lines.append(line)
            line = w
    if line:
        lines.append(line)
    return lines


def main():
    out, title, rows = sys.argv[1], sys.argv[2], sys.argv[3:]
    lang = texts()
    W, H, M = 520, 900, 36
    img = Image.new("RGB", (W + 80, H + 80), (40, 42, 48))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((40, 40, 40 + W, 40 + H), 48, fill=(18, 18, 20))
    d.rounded_rectangle((40 + 16, 40 + 60, 40 + W - 16, 40 + H - 60), 12, fill=(236, 238, 240))
    font = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 19)
    bold = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 22)
    small = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 14)
    x0, y = 40 + 16 + 22, 40 + 60 + 18
    d.rectangle((40 + 16, 40 + 60, 40 + W - 16, 40 + 60 + 56), fill=(31, 78, 156))
    d.text((x0, y), title, fill=(255, 255, 255), font=bold)
    y += 58
    head = rows[0].split("|")
    d.text((x0, y), fill(lang.get(head[0], head[0]), head[1:], lang), fill=(32, 36, 43), font=bold)
    y += 40
    for row in rows[1:]:
        parts = row.split("|")
        colour = tuple(int(parts[-1][i:i + 2], 16) for i in (1, 3, 5)) if parts[-1].startswith("#") else (46, 74, 107)
        args = parts[1:-1] if parts[-1].startswith("#") else parts[1:]
        d.rectangle((x0, y + 10, x0 + 6, y + 16), fill=colour)
        for line in wrap(d, fill(lang.get(parts[0], parts[0]), args, lang), font, W - 32 - 44 - 16):
            d.text((x0 + 16, y), line, fill=colour, font=font)
            y += 26
        y += 10
    d.text((40 + 28, 40 + H - 44), "Schema dell'app, disegnato dai testi del mod: non è una schermata del gioco.", fill=(150, 150, 156), font=small)
    img.save(out)
    print(out)


if __name__ == "__main__":
    main()
