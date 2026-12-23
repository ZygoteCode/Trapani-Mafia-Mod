#!/usr/bin/env python3
"""
The clothes one wears (phase 22 [CO-18, CO-19]): sixteen garments drawn from nothing, four times as fine as the armour of the game, on the same unwrapped shapes; for each the sheet of the figure and the
icon, which is the garment itself seen from the front. No brand, no writing.

    python tools/gen_vestiti.py          textures, equipment files, item files; and reports/vestiti.png, all of them seen from the front
"""
import json
import math
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "features", "economy", "main", "resources", "assets", "trapani_mafia")
S = 4  # pixels of the sheet for one of the game
BODY, ARM, LEG = (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4)


def hexc(c):
    return tuple(int(c[k:k + 2], 16) for k in (1, 3, 5))


def mul(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3])


def mix(a, b, t):
    return tuple(int(a[k] * (1 - t) + b[k] * t) for k in range(3))


class Foglio:
    def __init__(self, seed):
        self.img = Image.new("RGBA", (64 * S, 32 * S), (0, 0, 0, 0))
        self.rng = random.Random(seed)

    def scatola(self, box, colour):
        """Paints a box: {@code colour(face, x, y, w, h)} gives the colour of a pixel or None; x from the left as one looks at that face, y from above."""
        u, v, w, h, d = box
        faces = {"su": (u + d, v, w, d), "giu": (u + d + w, v, w, d), "destra": (u, v + d, d, h), "davanti": (u + d, v + d, w, h), "sinistra": (u + d + w, v + d, d, h), "dietro": (u + 2 * d + w, v + d, w, h)}
        light = {"su": 1.08, "giu": 0.7, "destra": 0.93, "davanti": 1.0, "sinistra": 0.93, "dietro": 0.95}
        for face, (x0, y0, fw, fh) in faces.items():
            for y in range(fh * S):
                for x in range(fw * S):
                    c = colour(face, x, y, fw * S, fh * S)
                    if c is not None:
                        k = light[face] * self.rng.uniform(0.975, 1.025)
                        self.img.putpixel((x0 * S + x, y0 * S + y), mul(c, k) + (255,))

    def davanti(self, box):
        u, v, w, h, d = box
        return self.img.crop(((u + d) * S, (v + d) * S, (u + d + w) * S, (v + d + h) * S))


def pieghe(x, y, w, h, deep=0.10):
    """The folds of a cloth: soft, slanting, deeper towards the waist."""
    return 1 + deep * math.sin(x * 0.55 + y * 0.13) * (0.35 + 0.65 * y / h) - 0.05 * (x < 1 or x > w - 2)


def fiore(x, y, step, petals, heart, ground):
    """Small flowers in a pattern that is moved by half on every other row."""
    row = y // step
    cx, cy = (x + (row % 2) * step // 2) % step - step // 2, y % step - step // 2
    r = math.hypot(cx, cy)
    if r < 1.2:
        return heart
    if r < 3.2 and (abs(cx) < 1.6 or abs(cy) < 1.6):
        return petals
    if r < 4.2 and cx > 1 and cy > 1:
        return hexc("#5E8A4E")
    return ground


def sarda(x, y, ground):
    """A sardine every so often, one row to the right and one to the left."""
    row = y // 8
    left = row % 2
    a = (x + left * 9) % 18
    a = 17 - a if left else a
    b = y % 8 - 4
    if 2 <= a <= 11 and abs(b) <= 1.9 - abs(a - 6.5) * 0.27:
        return hexc("#2C3E50") if b < -0.5 else hexc("#C9D6DE") if a != 3 else hexc("#1A1A1A")
    if 12 <= a <= 14 and abs(b) <= a - 11:
        return hexc("#3D5266")
    return ground


# ------------------------------------------------------------------ over the chest

def sopra(paint, sleeve=12, neck=2.2, open_to=0, hem=12):
    """The body and the sleeves: {@code sleeve} how long, {@code neck} how wide the opening for the neck, {@code open_to} how far down it is open in front, {@code hem} where it ends."""
    def draw(f):
        def body(face, x, y, w, h):
            if face == "giu":
                return None
            if face == "su":
                mid = math.hypot((x - w / 2 + 0.5) / S, (y - h / 2 + 0.5) / S)
                return None if mid < neck else paint("collo", x, y, w, h)
            if y >= hem * S:
                return None
            if face == "davanti":
                deep = neck * S * 0.55 + open_to * S
                if abs(x - w / 2 + 0.5) < neck * S * (1 - y / max(1, deep)):
                    return None
            return paint(face, x, y, w, h)

        def arm(face, x, y, w, h):
            if face == "giu":
                return None
            if face == "su":
                return paint("spalla", x, y, w, h)
            return None if y >= sleeve * S else paint("manica" if y < sleeve * S - 3 else "polso", x, y, w, h)
        f.scatola(BODY, body)
        f.scatola(ARM, arm)
    return draw


def bottoni(face, x, y, w, every=9, colour="#EDE6D2"):
    return face == "davanti" and abs(x - w // 2) <= 0 and y % every == 5 and hexc(colour) or None


def camicia_lino(face, x, y, w, h):
    c = hexc("#F1ECDF")
    if face == "polso" or face == "davanti" and abs(x - w // 2) in (3, 4):
        c = mul(c, 0.9)
    if face == "davanti" and y < 9 and 0 <= abs(x - w / 2 + 0.5) - (9 - y) * 0.9 < 3:
        c = mul(c, 0.86)  # the collar
    if face == "davanti" and w * 0.62 < x < w * 0.86 and 13 <= y <= 21:
        c = mul(c, 0.93 if y > 13 else 0.8)  # the pocket
    return bottoni(face, x, y, w, 9, "#B9A680") or mul(c, pieghe(x, y, w, h, 0.05) * (0.96 if (x + y) % 3 == 0 else 1))


def maglia_righe(face, x, y, w, h):
    edge = face == "davanti" and y < 5 or face == "polso"
    c = hexc("#27406B") if edge or y % 8 < 3 and face not in ("collo", "spalla") else hexc("#F4F1E8")
    return mul(c, pieghe(x, y, w, h, 0.07))


def camicia_sarde(face, x, y, w, h):
    c = sarda(x, y + 3, hexc("#F2C14E"))
    if face == "davanti" and y < 9 and 0 <= abs(x - w / 2 + 0.5) - (9 - y) * 0.9 < 3:
        c = hexc("#D9A233")
    return bottoni(face, x, y, w) or mul(c, pieghe(x, y, w, h, 0.05))


def giacca_velluto(face, x, y, w, h):
    c = mul(hexc("#6B4A2F"), 1.12 if x % 3 == 0 else 0.94)
    if face == "davanti":
        mid = abs(x - w / 2 + 0.5)
        if y < 26 and mid < (26 - y) * 0.30 + 1:
            c = hexc("#E9E2D0") if mid > 1.6 or y < 3 else hexc("#7A2230")  # the shirt and the tie
        elif y < 30 and mid < (30 - y) * 0.36 + 3:
            c = mul(hexc("#5A3D26"), 1.05)  # the lapels
        elif mid < 0.6:
            c = hexc("#3F2A19")
        elif y in (32, 40) and 1 < mid < 3:
            c = hexc("#2A1C10")
        elif y == 36 and mid > 7:
            c = hexc("#4A321F")
    if face in ("manica",) and 21 <= y <= 30 and 3 <= x <= 12:
        c = hexc("#8A6844")  # the patch on the elbow
    return mul(c, pieghe(x, y, w, h, 0.05))


def maglione_lana(face, x, y, w, h):
    c = hexc("#3F6B57")
    if y > h - 7 and face in ("davanti", "dietro", "destra", "sinistra") or face == "polso" or face == "davanti" and y < 5:
        return mul(c, 0.82 if x % 2 else 1.0)
    k = 1.0
    for centre in (w * 0.25, w * 0.5, w * 0.75) if w > 20 else (w * 0.5,):  # the cables
        a = x - centre
        if abs(a) < 3:
            k = 1.2 - 0.12 * abs(a - 2 * math.sin(y * 0.6))
    return mul(c, k * (0.94 if (x + y) % 2 else 1.03))


def impermeabile(face, x, y, w, h):
    c = hexc("#F0C22B")
    if face == "davanti" and abs(x - w / 2 + 0.5) < 1:
        c = hexc("#C2951A")
    if face == "davanti" and y in (10, 22, 34) and abs(x - w / 2 + 0.5) < 5:
        c = hexc("#8C5A2B")  # the toggles
    if face in ("davanti", "dietro") and (y == 27 and abs(x - w / 2 + 0.5) > 6) or y > h - 3:
        c = mul(c, 0.8)
    return mul(c, pieghe(x, y, w, h, 0.09) * (1.16 if (x * 2 + y) % 29 < 2 else 1))


def camicetta_fiori(face, x, y, w, h):
    c = fiore(x + (5 if face == "dietro" else 0), y, 9, hexc("#E8637A"), hexc("#F6D365"), hexc("#F7F3EC"))
    if face == "polso" or face == "davanti" and y < 3:
        c = hexc("#E8637A")
    return mul(c, pieghe(x, y, w, h, 0.06))


# ------------------------------------------------------------------ from the waist down

def sotto(paint, length=12, belt=None):
    def draw(f):
        def leg(face, x, y, w, h):
            return None if face in ("su", "giu") or y >= length * S else paint(face, x, y, w, h)

        def waist(face, x, y, w, h):
            if face in ("su", "giu") or y < 9.6 * S:
                return None
            if belt and y < 10.6 * S:
                return hexc("#D8B65A") if face == "davanti" and abs(x - w / 2 + 0.5) < 3 else hexc(belt)
            return paint(face, x, y - int(9.6 * S), w, h)
        f.scatola(LEG, leg)
        f.scatola(BODY, waist)
    return draw


def jeans(face, x, y, w, h):
    c = mix(hexc("#2F4C78"), hexc("#7F9CC4"), max(0, 0.55 - abs(x - w / 2) / w * 1.6) * (0.9 if 8 < y < 34 else 0.3))
    if face in ("destra", "sinistra") and x == w // 2:
        c = hexc("#C98A3C")
    if y > h - 4 and y % 3 == 0:
        c = mul(c, 1.3)
    return mul(c, (1.05 if (x + y) % 3 else 0.93) * pieghe(x, y, w, h, 0.05))


def pantaloni_lino(face, x, y, w, h):
    return mul(hexc("#D9C9A6"), pieghe(x, y, w, h, 0.09) * (0.88 if face == "davanti" and x == w // 2 else 1))


def pantaloni_velluto(face, x, y, w, h):
    return mul(hexc("#5B4634"), (1.14 if x % 3 == 0 else 0.93) * pieghe(x, y, w, h, 0.04))


def gonna_fiori(face, x, y, w, h):
    c = fiore(x, y, 10, hexc("#F3E9D2"), hexc("#F6D365"), hexc("#2E6E8E"))
    return mul(c, 1 + 0.13 * math.sin(x * 1.1) * min(1, y / 12) - (0.15 if y > 9 * S - 3 else 0))


def bermuda(face, x, y, w, h):
    a, b = x % 10 < 3, y % 10 < 3
    c = hexc("#E9DFC6" if not a and not b else "#C46A4A" if a and b else "#D9A98C")
    return mul(c, pieghe(x, y, w, h, 0.05))


# ------------------------------------------------------------------ on the feet

def ai_piedi(paint, height):
    def draw(f):
        def foot(face, x, y, w, h):
            if face == "su":
                return None
            if face == "giu":
                return paint("suola", x, y, w, h)
            up = h - 1 - y  # from the ground
            return paint(face, x, up, w, h) if up < height * S else None
        f.scatola(LEG, foot)
    return draw


def scarpe_cuoio(face, x, up, w, h):
    if face == "suola" or up < 2:
        return hexc("#2B1B10")
    c = hexc("#6A3B1E")
    if face == "davanti" and 6 <= up <= 11 and abs(x - w / 2 + 0.5) < 3 and up % 2 == 0:
        return hexc("#22150C")
    return mul(c, 1.25 - 0.03 * up + (0.2 if face == "davanti" and up == 5 else 0))


def sandali(face, x, up, w, h):
    if face == "suola" or up < 2:
        return hexc("#7A5632")
    if up in (4, 5) or face == "davanti" and abs(x - w / 2 + 0.5) < 1.5 and up < 8 or up in (9, 10) and face != "davanti":
        return hexc("#A8703C")
    return None


def scarpe_ginnastica(face, x, up, w, h):
    if face == "suola" or up < 3:
        return hexc("#F4F4F0") if up != 1 else hexc("#C7352F")
    c = hexc("#EDEDE8")
    if face in ("destra", "sinistra") and (x - up) % 7 < 2 and up < 10:
        c = hexc("#C7352F")
    if face == "davanti" and up > 5 and up % 3 == 0 and abs(x - w / 2 + 0.5) < 4:
        c = hexc("#9AA0A6")
    return c


def stivali_gomma(face, x, up, w, h):
    if face == "suola" or up < 2:
        return hexc("#1E2A22")
    c = hexc("#2F6B4A")
    if up > 26:
        c = hexc("#E9E2C8")
    return mul(c, 1.0 + (0.35 if x == 3 and up < 25 else 0) - 0.004 * up)


CAPI = {  # id: (slot, how it is drawn)
    "camicia_lino": ("chest", sopra(camicia_lino, neck=1.8)), "maglia_righe": ("chest", sopra(maglia_righe, sleeve=11, neck=2.4)), "camicia_sarde": ("chest", sopra(camicia_sarde, sleeve=5, neck=1.8)),
    "giacca_velluto": ("chest", sopra(giacca_velluto, neck=1.6)), "maglione_lana": ("chest", sopra(maglione_lana, neck=1.7)), "impermeabile": ("chest", sopra(impermeabile, neck=1.7)), "camicetta_fiori": ("chest", sopra(camicetta_fiori, sleeve=4, neck=2.5, open_to=0.4)),
    "jeans": ("legs", sotto(jeans, belt="#5A3A20")), "pantaloni_lino": ("legs", sotto(pantaloni_lino, belt="#8A6A42")), "pantaloni_velluto": ("legs", sotto(pantaloni_velluto, belt="#2E2118")), "gonna_fiori": ("legs", sotto(gonna_fiori, 9)), "bermuda": ("legs", sotto(bermuda, 7)),
    "scarpe_cuoio": ("feet", ai_piedi(scarpe_cuoio, 3)), "sandali": ("feet", ai_piedi(sandali, 3)), "scarpe_ginnastica": ("feet", ai_piedi(scarpe_ginnastica, 3.4)), "stivali_gomma": ("feet", ai_piedi(stivali_gomma, 7.5)),
}


def fronte(slot, f):
    """The garment seen from the front, as it is worn, on nobody."""
    out = Image.new("RGBA", (16 * S, 16 * S), (0, 0, 0, 0))
    if slot == "chest":
        arm = f.davanti(ARM)
        out.alpha_composite(arm, (0, 2 * S)), out.alpha_composite(f.davanti(BODY), (4 * S, 2 * S)), out.alpha_composite(arm.transpose(Image.FLIP_LEFT_RIGHT), (12 * S, 2 * S))
    elif slot == "legs":
        leg = f.davanti(LEG)
        out.alpha_composite(f.davanti(BODY).crop((0, int(9.6 * S), 8 * S, 12 * S)), (4 * S, S)), out.alpha_composite(leg, (4 * S, 3 * S + 1)), out.alpha_composite(leg.transpose(Image.FLIP_LEFT_RIGHT), (8 * S, 3 * S + 1))
    else:  # the two shoes from the side, larger
        u, v, w, h, d = LEG
        side = f.img.crop((u * S, (v + d + h - 8) * S, (u + d) * S, (v + d + h) * S)).resize((8 * S, 16 * S), Image.NEAREST)
        out.alpha_composite(side, (0, 0)), out.alpha_composite(side, (8 * S, 0))
    return out


# the shapes of the icons: B the body, M the sleeves, G the legs, V the waist, S the sole, C the shoe
SAGOME = {
    "lunga": ["................", "....BBB..BBB....", "...BBBBBBBBBB...", "..MBBBBBBBBBBM..", ".MMBBBBBBBBBBMM.", ".MMBBBBBBBBBBMM.", ".MM.BBBBBBBB.MM.", ".MM.BBBBBBBB.MM.", ".MM.BBBBBBBB.MM.", ".MM.BBBBBBBB.MM.", ".MM.BBBBBBBB.MM.",
              ".MM.BBBBBBBB.MM.", "....BBBBBBBB....", "....BBBBBBBB....", "................", "................"],
    "corta": ["................", "....BBB..BBB....", "...BBBBBBBBBB...", "..MBBBBBBBBBBM..", ".MMBBBBBBBBBBMM.", "MMMBBBBBBBBBBMMM", ".MM.BBBBBBBB.MM.", "....BBBBBBBB....", "....BBBBBBBB....", "....BBBBBBBB....", "....BBBBBBBB....",
              "....BBBBBBBB....", "....BBBBBBBB....", "....BBBBBBBB....", "................", "................"],
    "pantaloni": ["................", "...VVVVVVVVVV...", "...GGGGGGGGGG...", "...GGGGGGGGGG...", "...GGGGGGGGGG...", "...GGGG..GGGG...", "...GGGG..GGGG...", "..GGGGG..GGGGG..", "..GGGG....GGGG..", "..GGGG....GGGG..", "..GGGG....GGGG..",
                  "..GGGG....GGGG..", "..GGGG....GGGG..", "..GGGG....GGGG..", "................", "................"],
    "bermuda": ["................", "................", "...VVVVVVVVVV...", "...GGGGGGGGGG...", "...GGGGGGGGGG...", "..GGGGGGGGGGGG..", "..GGGGGGGGGGGG..", "..GGGGG..GGGGG..", "..GGGGG..GGGGG..", ".GGGGGG..GGGGGG.", ".GGGGGG..GGGGGG.",
                "................", "................", "................", "................", "................"],
    "gonna": ["................", "................", "....VVVVVVVV....", "....GGGGGGGG....", "...GGGGGGGGGG...", "...GGGGGGGGGG...", "..GGGGGGGGGGGG..", "..GGGGGGGGGGGG..", "..GGGGGGGGGGGG..", ".GGGGGGGGGGGGGG.", ".GGGGGGGGGGGGGG.",
              ".GGGGGGGGGGGGGG.", "................", "................", "................", "................"],
    "scarpa": ["................", "................", "................", "................", "................", ".CCCC...........", ".CCCCC..........", ".CCCCCC.CC......", ".CCCCCCCCCCC....", ".CCCCCCCCCCCCC..", ".CCCCCCCCCCCCCC.", ".CCCCCCCCCCCCCC.",
               ".SSSSSSSSSSSSSS.", "................", "................", "................"],
    "sandalo": ["................", "................", "................", "................", "................", "..CC............", "..CC......C.....", "..CCCC...CCC....", "..C..CC.CC.CC...", "..C...CCC...CC..", "..C...CC.....CC.", ".SSSSSSSSSSSSSS.",
                ".SSSSSSSSSSSSSS.", "................", "................", "................"],
    "stivale": ["................", "...VVVVVV.......", "...CCCCCC.......", "...CCCCCC.......", "...CCCCCC.......", "...CCCCCC.......", "...CCCCCC.......", "...CCCCCC.......", "...CCCCCCC......", "...CCCCCCCCC....", "...CCCCCCCCCCC..", "...CCCCCCCCCCC..",
                "...SSSSSSSSSSS..", "................", "................", "................"],
}
FORMA = {"camicia_sarde": "corta", "camicetta_fiori": "corta", "gonna_fiori": "gonna", "bermuda": "bermuda", "sandali": "sandalo", "stivali_gomma": "stivale"}


def icona(name, slot, f):
    """Sixteen pixels: the shape of the thing filled with its own cloth, a dark edge as every thing of the game has."""
    shape = SAGOME[FORMA.get(name, {"chest": "lunga", "legs": "pantaloni", "feet": "scarpa"}[slot])]
    whole, u, v, w, h, d = fronte(slot, f), *LEG
    shoe = f.img.crop((u * S, (v + d) * S, (u + d) * S, (v + d + h) * S))
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    solid = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and shape[y][x] != "."  # noqa: E731

    def average(img, x0, y0, x1, y1):
        box = img.crop((max(0, int(x0)), max(0, int(y0)), min(img.width, max(int(x0) + 1, math.ceil(x1))), min(img.height, max(int(y0) + 1, math.ceil(y1)))))
        seen = [p for p in box.getdata() if p[3] > 0]
        return tuple(sum(p[k] for p in seen) // len(seen) for k in range(3)) if seen else None

    last = (120, 110, 100)
    for y in range(16):
        for x in range(16):
            if not solid(x, y):
                continue
            kind = shape[y][x]
            if kind in "BM":
                c = average(whole, (x + (0 if kind == "B" else 0)) * S, (y + 1) * S, (x + 1) * S, (y + 2) * S)
            elif kind in "GV":
                part = 1.2 * S if kind == "V" else (3.4 + (y - 2) * 0.85) * S
                c = average(whole, (4 + (x - 2) * 8 / 12) * S, part, (4 + (x - 1) * 8 / 12) * S, part + 0.8 * S)
            else:
                up = 12 - y  # from the sole
                c = average(shoe, (x % 4) * S, (12 - up * (0.72 if FORMA.get(name) == "stivale" else 0.42) - 0.5) * S, (x % 4 + 1) * S, (12 - up * 0.42) * S)
                c = {"sandali": hexc("#A8703C") if kind == "C" else hexc("#7A5632")}.get(name, c)
            if kind == "V" and name == "stivali_gomma":
                c = hexc("#E9E2C8")
            c = c or last
            last = c
            k = 1.12 if not solid(x, y - 1) else 0.78 if not solid(x, y + 1) else 0.9 if not solid(x + 1, y) else 1
            out.putpixel((x, y), mul(c, k) + (255,))
    for y in range(16):
        for x in range(16):
            if not solid(x, y) and any(solid(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out.putpixel((x, y), (44, 32, 26, 255))
    return out


def write(path, data):
    path = os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if isinstance(data, Image.Image):
        data.save(path)
    else:
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")


def main():
    sheet = Image.new("RGBA", (8 * 150 + 20, 2 * 190 + 20), (38, 46, 54, 255))
    for n, (name, (slot, draw)) in enumerate(CAPI.items()):
        f = Foglio(9100 + n)
        draw(f)
        layer = "humanoid_leggings" if slot == "legs" else "humanoid"
        write("textures/entity/equipment/%s/%s.png" % (layer, name), f.img)
        write("equipment/%s.json" % name, {"layers": {layer: [{"texture": "trapani_mafia:" + name}]}})
        icon = icona(name, slot, f)
        write("textures/item/%s.png" % name, icon)
        write("models/item/%s.json" % name, {"parent": "minecraft:item/generated", "textures": {"layer0": "trapani_mafia:item/" + name}})
        write("items/%s.json" % name, {"model": {"type": "minecraft:model", "model": "trapani_mafia:item/" + name}})
        x, y = 10 + n % 8 * 150, 10 + n // 8 * 190
        sheet.alpha_composite(fronte(slot, f).resize((96, 96), Image.NEAREST), (x + 24, y))
        sheet.alpha_composite(icon.resize((64, 64), Image.NEAREST), (x + 40, y + 122))
    out = os.path.join(ROOT, "reports", "vestiti.png")
    sheet.save(out)
    print(len(CAPI), "garments;", out)


if __name__ == "__main__":
    main()
