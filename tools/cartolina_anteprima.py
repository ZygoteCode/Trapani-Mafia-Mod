#!/usr/bin/env python3
"""
A postcard from a preview: any picture drawn without the game (tools/preview_strada.py, preview_citta.py, a Blockbench render) becomes a postcard of
Trapani to show what is being made, with the white border of printed cards, the greeting in the old italic, a stamp with the sickle of the town and
the round postmark of the day. For the owner's eyes, never shipped in the mod.

    python -E tools/cartolina_anteprima.py in.png out.png "Saluti dal campetto" ["Trapani, Fontanelle"] [20.12.2026]
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FONTS = os.path.join(ROOT, "src", "features", "arredi", "main", "resources", "assets", "trapani_mafia", "font")
PAPER = (246, 243, 234)
INK = (34, 52, 92)


def font(name, size):
    path = os.path.join(FONTS, name)
    return ImageFont.truetype(path, size) if os.path.exists(path) else ImageFont.load_default()


def stamp(size, value="€ 1,20"):
    """A stamp: a coral frame with perforated edges, the sickle of Drepanon over the sea, the name and the value."""
    w, h = size, int(size * 1.22)
    s = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(s)
    d.rectangle([0, 0, w - 1, h - 1], fill=PAPER)
    r = max(2, size // 22)
    for x in range(r, w, r * 3):  # the teeth of the perforation
        d.ellipse([x - r, -r, x + r, r], fill=(0, 0, 0, 0))
        d.ellipse([x - r, h - 1 - r, x + r, h - 1 + r], fill=(0, 0, 0, 0))
    for y in range(r, h, r * 3):
        d.ellipse([-r, y - r, r, y + r], fill=(0, 0, 0, 0))
        d.ellipse([w - 1 - r, y - r, w - 1 + r, y + r], fill=(0, 0, 0, 0))
    m = size // 8
    d.rectangle([m, m, w - m, h - m], fill=(214, 96, 74))
    d.rectangle([m + 2, m + 2, w - m - 2, int(h * 0.62)], fill=(118, 172, 206))  # the sky over the sea
    d.rectangle([m + 2, int(h * 0.62), w - m - 2, h - m - 2], fill=(46, 104, 150))
    cx, cy, rad = w // 2, int(h * 0.48), size * 0.28
    d.arc([cx - rad, cy - rad, cx + rad, cy + rad], 200, 340, fill=PAPER, width=max(2, size // 12))  # the sickle: the shape of the town on the sea
    d.line([cx - rad * 0.93, cy + rad * 0.36, cx - rad * 0.55, cy + rad * 0.95], fill=(120, 80, 50), width=max(2, size // 14))
    small = font("corsivo.ttf", max(8, size // 6))
    d.text((m + 4, h - m - size // 4 - 2), "Trapani", font=small, fill=PAPER)
    d.text((w - m - size // 2 - 2, m + 3), value, font=font("corsivo.ttf", max(7, size // 8)), fill=PAPER)
    return s


def postmark(size, place, date):
    """The round postmark of the office, with the waves of the cancellation."""
    p = Image.new("RGBA", (size * 2, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(p)
    ink = INK + (190,)
    d.ellipse([2, 2, size - 2, size - 2], outline=ink, width=max(2, size // 24))
    f = font("corsivo.ttf", max(8, size // 7))
    d.text((size * 0.2, size * 0.3), place.upper()[:14], font=f, fill=ink)
    d.text((size * 0.22, size * 0.52), date, font=f, fill=ink)
    for k in range(4):  # the waves
        y = size * 0.28 + k * size * 0.14
        pts = [(size + x, y + math.sin(x / (size * 0.12)) * size * 0.04) for x in range(0, size, 3)]
        d.line(pts, fill=ink, width=max(1, size // 30))
    return p


def card(src, out, greeting, place="Trapani", date="20.12.2026"):
    picture = Image.open(src).convert("RGB")
    w = 1400
    h = int(w * 9 / 15)
    # the picture cut to the shape of a postcard, from its middle
    pw, ph = picture.size
    scale = max(w / pw, h / ph)
    picture = picture.resize((int(pw * scale), int(ph * scale)), Image.LANCZOS)
    left, top = (picture.width - w) // 2, (picture.height - h) // 2
    picture = picture.crop((left, top, left + w, top + h))
    border = 26
    img = Image.new("RGB", (w + border * 2, h + border * 2), PAPER)
    img.paste(picture, (border, border))
    d = ImageDraw.Draw(img)
    # the greeting, in the italic of the old cards, with its shadow
    big = font("corsivo.ttf", 64)
    d.text((border + 34, border + 26), greeting, font=big, fill=(30, 40, 60))
    d.text((border + 31, border + 23), greeting, font=big, fill=(252, 247, 232))
    sub = font("corsivo.ttf", 30)
    d.text((border + 37, border + 104), place, font=sub, fill=(30, 40, 60))
    d.text((border + 35, border + 102), place, font=sub, fill=(252, 247, 232))
    s = stamp(120)
    img.paste(s, (img.width - border - s.width - 26, border + 22), s)
    pm = postmark(120, place.split(",")[0], date)
    img.paste(pm, (img.width - border - s.width - 26 - 150, border + 40), pm)
    # the printed card is a little soft at the edges, and its corners are round
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, img.width - 1, img.height - 1], radius=22, fill=255)
    shadowed = Image.new("RGB", (img.width + 30, img.height + 30), (226, 222, 212))
    shadow = Image.new("L", shadowed.size, 0)
    ImageDraw.Draw(shadow).rounded_rectangle([18, 20, img.width + 12, img.height + 14], radius=22, fill=110)
    shadowed.paste((150, 146, 138), (0, 0), shadow.filter(ImageFilter.GaussianBlur(9)))
    shadowed.paste(img, (8, 8), mask)
    shadowed.save(out)
    print(out, shadowed.size)


if __name__ == "__main__":
    if len(sys.argv) < 4:
        raise SystemExit(__doc__)
    card(sys.argv[1], sys.argv[2], sys.argv[3], *sys.argv[4:6])
