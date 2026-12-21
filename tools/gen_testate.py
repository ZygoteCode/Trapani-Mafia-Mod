#!/usr/bin/env python3
"""
The mastheads of the six local papers of the province, all invented (phase 20 [PV-13]), and the one of the radio: the name in letters that suit it, a small drawing at each
side made of a few strokes of ink, as the papers of a small town had them cut in wood. Twice the size at which the game shows them, on nothing (the paper is under them).

    python -P -E tools/gen_testate.py            src/features/provincia/client: textures/gui/testate/<id>.png
    python -P -E tools/gen_testate.py out.png    and a sheet with all of them
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FONTS = os.path.join(ROOT, "src", "features", "arredi", "main", "resources", "assets", "trapani_mafia", "font")
OUT = os.path.join(ROOT, "src", "features", "provincia", "client", "resources", "assets", "trapani_mafia", "textures", "gui", "testate")
W, H, OVER = 576, 64, 4
INK = (38, 34, 32)


def pen(img):
    return ImageDraw.Draw(img)


def curve(d, points, colour, wide):
    d.line([(x * OVER, y * OVER) for x, y in points], fill=colour, width=int(wide * OVER), joint="curve")
    for x, y in points:
        r = wide * OVER / 2
        d.ellipse((x * OVER - r, y * OVER - r, x * OVER + r, y * OVER + r), fill=colour)


def shape(d, points, colour, edge=INK, wide=1.6):
    d.polygon([(x * OVER, y * OVER) for x, y in points], fill=colour)
    curve(d, points + points[:1], edge, wide)


def disc(d, x, y, r, colour, edge=INK, wide=1.4, ry=None):
    ry = ry or r
    d.ellipse(((x - r) * OVER, (y - ry) * OVER, (x + r) * OVER, (y + ry) * OVER), fill=colour, outline=edge, width=int(wide * OVER))


def marble(d, x):
    """A block of marble with its veins and the chisel."""
    shape(d, [(x, 22), (x + 12, 13), (x + 50, 13), (x + 38, 22)], (238, 230, 214))
    shape(d, [(x, 22), (x + 38, 22), (x + 38, 52), (x, 52)], (226, 214, 194))
    shape(d, [(x + 38, 22), (x + 50, 13), (x + 50, 43), (x + 38, 52)], (204, 190, 168))
    for k in range(3):
        curve(d, [(x + 3 + k * 11 + 3 * math.sin(t * 1.3 + k), 24 + t * 4.4) for t in range(7)], (150, 122, 92), 1.0)


def stacks(d, x):
    """The rocks that stand in the sea before Scopello, and one that looks at them."""
    for left, wide, high in ((x + 2, 16, 34), (x + 21, 12, 25), (x + 35, 15, 30)):
        shape(d, [(left, 52), (left + wide * 0.16, 52 - high * 0.62), (left + wide * 0.45, 52 - high), (left + wide * 0.74, 52 - high * 0.7), (left + wide, 52)], (190, 160, 124))
        curve(d, [(left + wide * 0.45, 52 - high + 3), (left + wide * 0.38, 40)], (120, 96, 72), 1.0)
    for k in range(2):
        curve(d, [(x - 3 + t * 4, 54 + k * 5 + 1.4 * math.sin(t * 1.6 + k)) for t in range(15)], (52, 110, 150), 1.6)
    disc(d, x + 9.5, 34, 2.6, (250, 248, 240))
    disc(d, x + 10.3, 34, 1.0, INK, INK, 0.4)


def onion(d, x):
    """The red onion, with a tear."""
    for k, (r, c) in enumerate(((17, (166, 48, 78)), (12, (196, 92, 118)), (7, (226, 160, 176)))):
        disc(d, x + 26, 38, r, c, INK if k == 0 else (130, 34, 60), 1.6 if k == 0 else 1.0, r * 0.86)
    curve(d, [(x + 26, 24), (x + 24, 16), (x + 27, 8)], (96, 130, 66), 2.6)
    curve(d, [(x + 27, 23), (x + 31, 15), (x + 37, 11)], (96, 130, 66), 2.4)
    for k in range(5):
        curve(d, [(x + 20 + k * 3, 52), (x + 18 + k * 4, 57)], (120, 100, 80), 1.0)
    shape(d, [(x + 48, 34), (x + 45, 40), (x + 48, 43), (x + 51, 40)], (110, 170, 206))


def prawn(d, x):
    """The red prawn with a newspaper under its claw."""
    body = []
    for t in range(20):
        a = math.radians(-20 + t * 11.5)
        body.append((x + 26 + 16 * math.cos(a), 32 + 15 * math.sin(a)))
    for k in range(len(body) - 1):
        curve(d, body[k:k + 2], (196, 54, 40), 10 - k * 0.36)
    for k in range(3, 17, 2):
        px, py = body[k]
        a = math.radians(-20 + k * 11.5)
        curve(d, [(px - 5 * math.cos(a), py - 5 * math.sin(a)), (px + 4 * math.cos(a), py + 4 * math.sin(a))], (138, 30, 26), 1.0)
    px, py = body[0]
    for k in range(3):
        curve(d, [(px, py - 2), (px + 6 + k * 4, py - 12 - k * 3), (px - 6 + k * 9, py - 22)], (170, 44, 34), 0.9)
    disc(d, px - 1, py - 3, 1.8, INK, INK, 0.4)
    px, py = body[-1]
    shape(d, [(px, py), (px - 9, py - 5), (px - 4, py + 1), (px - 10, py + 5)], (214, 84, 60), INK, 1.0)
    for k in range(4):
        qx, qy = body[6 + k * 2]
        curve(d, [(qx - 3, qy), (qx - 6, qy + 6 - k)], (150, 36, 30), 1.2)


def mill(d, x):
    """A mill of the salt pans, the white heaps, the lagoon in the evening."""
    disc(d, x + 40, 22, 8, (238, 160, 84), (206, 120, 60), 1.0)
    shape(d, [(x + 8, 50), (x + 11, 26), (x + 21, 26), (x + 24, 50)], (232, 224, 208))
    shape(d, [(x + 10, 26), (x + 16, 16), (x + 22, 26)], (166, 66, 46))
    for k in range(6):
        a = math.radians(k * 60 + 12)
        curve(d, [(x + 16, 24), (x + 16 + 15 * math.cos(a), 24 + 15 * math.sin(a))], (92, 70, 52), 1.3)
    for left, wide in ((x + 27, 12), (x + 38, 14)):
        shape(d, [(left, 50), (left + wide / 2, 40), (left + wide, 50)], (250, 250, 248), (150, 150, 150), 1.0)
    for k in range(2):
        curve(d, [(x + t * 4, 53 + k * 5) for t in range(14)], (206, 120, 90) if k else (110, 140, 160), 1.4)


def caper(d, x):
    """A sprig of the caper, its flower, and what it has to say."""
    curve(d, [(x + 4, 56), (x + 14, 44), (x + 20, 34), (x + 22, 22)], (88, 116, 62), 2.2)
    for px, py, r in ((x + 9, 44, 5.5), (x + 21, 42, 6), (x + 13, 33, 5.5), (x + 26, 31, 5)):
        disc(d, px, py, r, (118, 150, 84), (66, 92, 46), 1.1, r * 0.8)
    for px, py in ((x + 17, 26), (x + 25, 20)):
        disc(d, px, py, 3.2, (150, 172, 96), (66, 92, 46), 1.0)
    for k in range(4):
        a = math.radians(k * 90 + 40)
        disc(d, x + 22 + 4 * math.cos(a), 14 + 4 * math.sin(a), 3.4, (250, 244, 248), (170, 130, 160), 0.8)
    shape(d, [(x + 32, 10), (x + 54, 10), (x + 54, 26), (x + 41, 26), (x + 35, 32), (x + 36, 26), (x + 32, 26)], (252, 250, 244))
    for k in range(3):
        disc(d, x + 38 + k * 5, 18, 1.1, INK, INK, 0.3)


def prickly(d, x):
    """The prickly pear of the radio, with the waves it sends."""
    for px, py, r in ((x + 20, 44, 11), (x + 12, 28, 8.5), (x + 29, 29, 9)):
        disc(d, px, py, r, (112, 152, 84), INK, 1.4, r * 1.1)
        for k in range(5):
            curve(d, [(px - 4 + k * 2, py - 4 + (k * 3) % 7), (px - 3.4 + k * 2, py - 5 + (k * 3) % 7)], (240, 236, 200), 0.8)
    for px, py, c in ((x + 9, 18, (206, 72, 48)), (x + 16, 17, (232, 160, 50)), (x + 32, 18, (206, 72, 48))):
        disc(d, px, py, 3.6, c, INK, 1.0, 4.6)
    for k in range(3):
        r = 6 + k * 5
        curve(d, [(x + 38 + r * math.cos(math.radians(a)), 24 + r * math.sin(math.radians(a))) for a in range(-55, 56, 11)], (196, 84, 52), 1.6)


# id, the name, the font and its size, the drawing, the colour of the letters
HEADS = [("costa_nord", "Il Perlato Quotidiano", "lapide", 33, marble, (70, 58, 46)), ("golfo", "Il Faraglione Curioso", "corsivo", 40, stacks, (34, 74, 110)), ("belice", "La Cipolla del Mattino", "insegna", 36, onion, (124, 30, 58)),
         ("mazarese", "Il Gambero Informato", "segnaletica", 36, prawn, (150, 36, 28)), ("marsalese", "Lo Stagnone della Sera", "lapide", 31, mill, (112, 56, 44)), ("isole", "Il Cappero Parlante", "corsivo", 41, caper, (62, 92, 46)),
         ("radio", "Radio Ficodindia", "insegna", 38, prickly, (150, 58, 38))]


def head(name, text, font, size, draw, colour):
    img = Image.new("RGBA", (W * OVER, H * OVER), (0, 0, 0, 0))
    d = pen(img)
    draw(d, 6)
    side = Image.new("RGBA", img.size, (0, 0, 0, 0))
    draw(pen(side), 6)
    img.alpha_composite(side.transpose(Image.FLIP_LEFT_RIGHT))
    f = ImageFont.truetype(os.path.join(FONTS, font + ".ttf"), size * OVER)
    room = (W - 2 * 70) * OVER
    while d.textlength(text, font=f) > room:
        size -= 1
        f = ImageFont.truetype(os.path.join(FONTS, font + ".ttf"), size * OVER)
    d.text((W * OVER / 2, H * OVER / 2 + 2 * OVER), text, fill=colour, font=f, anchor="mm")
    return img.resize((W, H), Image.LANCZOS)


def main():
    os.makedirs(OUT, exist_ok=True)
    made = []
    for h in HEADS:
        img = head(*h)
        img.save(os.path.join(OUT, h[0] + ".png"))
        made.append(img)
    print(len(made), "testate")
    if len(sys.argv) > 1:
        sheet = Image.new("RGB", (W + 40, (H + 14) * len(made) + 20), (241, 233, 214))
        for k, img in enumerate(made):
            sheet.paste(img, (20, 14 + k * (H + 14)), img)
        sheet.save(sys.argv[1])


if __name__ == "__main__":
    main()
