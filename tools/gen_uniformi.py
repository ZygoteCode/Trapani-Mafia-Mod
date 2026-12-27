#!/usr/bin/env python3
"""
What a player wears when they serve (phase 28 [FA-18, FA-27, FA-30, FA-49]): the sweatshirt of the civil service, the jacket and the trousers of the Protezione civile, the camouflage of the barracks with its boots, the overall of who
flies, the blouse of who sails. Drawn as the clothes of gen_vestiti: no emblem, no name, no real badge; the camouflage is a pattern of ours.

    python tools/gen_uniformi.py          textures, equipment files, item files; and reports/uniformi.png
"""
import math
import os

from PIL import Image

import gen_vestiti as v
from gen_vestiti import S, Foglio, ai_piedi, hexc, mul, pieghe, sopra, sotto

v.ASSETS = os.path.join(v.ROOT, "src", "features", "forze", "main", "resources", "assets", "trapani_mafia")
TRICOLORE = ("#2C8A4B", "#F2F0E8", "#C4342D")
SPOTS = ("#7E8560", "#5E6446", "#8F7E5A", "#3F4636")


def noise(x, y, seed):
    """Soft noise of ours: four corners of a grid, mixed."""
    def corner(i, j):
        n = math.sin(i * 127.1 + j * 311.7 + seed * 74.7) * 43758.5453
        return n - math.floor(n)
    i, j, u, w = math.floor(x), math.floor(y), x - math.floor(x), y - math.floor(y)
    u, w = u * u * (3 - 2 * u), w * w * (3 - 2 * w)
    return (corner(i, j) * (1 - u) + corner(i + 1, j) * u) * (1 - w) + (corner(i, j + 1) * (1 - u) + corner(i + 1, j + 1) * u) * w


def macchie(face, x, y):
    off = {"davanti": 0, "dietro": 40, "destra": 80, "sinistra": 120, "manica": 160, "polso": 160, "spalla": 200, "collo": 240}.get(face, 0)
    a, b, c = noise((x + off) / 7.0, y / 5.0, 1), noise((x + off) / 5.0, y / 4.0, 2), noise((x + off) / 3.6, y / 3.0, 3)
    return hexc(SPOTS[3] if c > 0.72 else SPOTS[1] if a > 0.56 else SPOTS[2] if b > 0.62 else SPOTS[0])


def tasca(c, x, y, x0, x1, y0, y1):
    """A pocket with its flap and its button."""
    if x0 <= x <= x1 and y0 <= y <= y1:
        if x in (x0, x1) or y in (y0, y1) or y == y0 + 3:
            return mul(c, 0.72)
        if y == y0 + 2 and x == (x0 + x1) // 2:
            return hexc("#2B2F26")
    return c


def felpa(face, x, y, w, h):
    c = hexc("#2F6FA8")
    mid = abs(x - w / 2 + 0.5)
    if face == "davanti":
        if y < 6 and mid < 6:
            c = mul(c, 0.78)
        elif 15 <= y <= 22:
            c = hexc("#F2F0E8") if y in (15, 22) or not (6 < x < w - 7 and (x * 3 + y * 5) % 7 < 3 and 17 <= y <= 20) else hexc("#2B4F86")  # the band, with something written that cannot be read
        elif 24 <= y <= 26:
            c = hexc(TRICOLORE[min(2, x * 3 // w)])
        elif 33 <= y and 7 < x < w - 8 and y in (33, 34):
            c = mul(c, 0.8)
    if face == "dietro" and 12 <= y <= 20 and 5 < x < w - 6:
        c = hexc("#F2F0E8") if (x // 2 + y // 3) % 3 else c
    if face == "polso" or y > h - 5 and face not in ("manica", "spalla", "collo"):
        c = mul(c, 0.8 if x % 2 else 0.92)
    return mul(c, pieghe(x, y, w, h, 0.07))


def giacca_protezione(face, x, y, w, h):
    yellow, blue, grey = hexc("#E8D22E"), hexc("#24406E"), hexc("#D5DADC")
    c = yellow
    if face in ("collo", "spalla") or face in ("davanti", "dietro") and y < 10:
        c = blue
    if face in ("davanti", "dietro", "destra", "sinistra") and (20 <= y <= 24 or 34 <= y <= 38) or face == "manica" and 22 <= y <= 26:
        c = grey if (x + y) % 4 else mul(grey, 1.1)
        if y in (20, 24, 34, 38, 22, 26):
            c = mul(blue, 1.2)
    if face == "davanti":
        if abs(x - w / 2 + 0.5) < 1:
            c = mul(blue, 0.7)
        c = tasca(c, x, y, 4, 12, 11, 18)
    if face == "dietro" and 12 <= y <= 17 and 5 < x < w - 6:
        c = blue if (x // 2) % 3 else c
    if face == "polso":
        c = blue
    return mul(c, pieghe(x, y, w, h, 0.06))


def pantaloni_protezione(face, x, y, w, h):
    c = hexc("#24406E")
    if 30 <= y <= 34:
        c = hexc("#D5DADC") if y not in (30, 34) else hexc("#E8D22E")
    if face in ("destra", "sinistra") and 12 <= y <= 22 and 3 <= x <= 12:
        c = mul(c, 0.82 if y in (12, 15, 22) or x in (3, 12) else 1.12)
    return mul(c, pieghe(x, y, w, h, 0.07))


def giacca_mimetica(face, x, y, w, h):
    c = macchie(face, x, y)
    if face == "davanti":
        mid = abs(x - w / 2 + 0.5)
        if y < 9 and 0 <= mid - (9 - y) * 0.8 < 3:
            c = mul(c, 0.78)
        elif mid < 1.6:
            c = mul(c, 0.84)
        c = tasca(tasca(c, x, y, 4, 12, 13, 21), x, y, w - 13, w - 5, 13, 21)
        c = tasca(tasca(c, x, y, 3, 12, 31, 41), x, y, w - 13, w - 4, 31, 41)
    if face == "polso" or face not in ("collo", "spalla", "manica") and y in (26, 27):
        c = mul(c, 0.72)
    return mul(c, pieghe(x, y, w, h, 0.05))


def pantaloni_mimetici(face, x, y, w, h):
    c = macchie("dietro" if face in ("destra", "dietro") else "davanti", x + (30 if face in ("destra", "sinistra") else 0), y + 13)
    if face in ("destra", "sinistra"):
        c = tasca(c, x, y, 3, 12, 14, 26)
    if y > 36:
        c = mul(c, 0.74)
    return mul(c, pieghe(x, y, w, h, 0.05))


def stivali_campo(face, x, up, w, h):
    if face == "suola" or up < 3:
        return hexc("#141414") if (x + up) % 4 else hexc("#26241F")
    c = hexc("#2C2824")
    if face == "davanti" and up > 6 and abs(x - w / 2 + 0.5) < 3.4:
        c = hexc("#8C8370") if up % 3 == 0 else hexc("#1C1A17")  # the laces
    if up > 24:
        c = mul(c, 1.3)
    return mul(c, 1.0 + (0.3 if x == 3 and up < 22 else 0))


def tuta_volo(face, x, y, w, h):
    c = hexc("#66704A")
    if face == "davanti":
        mid = x - w / 2 + 0.5
        if abs(mid) < 0.9:
            c = hexc("#C9B25A") if y % 2 else hexc("#8E7C3A")  # the zip
        elif 14 <= y <= 24 and abs(abs(mid) - (8 - (y - 14) * 0.28)) < 0.9:
            c = hexc("#C9B25A")
        c = tasca(c, x, y, 4, 11, 30, 40)
    if face == "manica" and 8 <= y <= 15 and 4 <= x <= 11:
        c = hexc(TRICOLORE[min(2, (x - 4) * 3 // 8)])
    if face not in ("collo", "spalla", "manica", "polso") and 25 <= y <= 27:
        c = hexc("#3E452E")
    if face == "polso":
        c = mul(c, 0.78)
    return mul(c, pieghe(x, y, w, h, 0.06))


def pantaloni_volo(face, x, y, w, h):
    c = hexc("#66704A")
    if face == "davanti" and 24 <= y <= 38 and 3 <= x <= 12:
        c = hexc("#B9C2BC") if (4 <= x <= 11 and 26 <= y <= 36) else hexc("#3E452E")  # the map under its clear plastic
        if 4 <= x <= 11 and 26 <= y <= 36 and (x + y * 2) % 7 == 0:
            c = hexc("#4A7A8C")
    if face in ("destra", "sinistra") and 14 <= y <= 24:
        c = tasca(c, x, y, 3, 12, 14, 24)
    return mul(c, pieghe(x, y, w, h, 0.06))


def casacca_marina(face, x, y, w, h):
    c, blue = hexc("#F2F1EC"), hexc("#27406B")
    mid = abs(x - w / 2 + 0.5)
    if face == "davanti" and y < 16 and 0 <= mid - (16 - y) * 0.55 < 4 or face in ("collo",) or face == "dietro" and y < 11:
        c = blue if (y + int(mid)) % 5 else c  # the sailor's collar, with its white lines
    if face == "davanti" and 16 <= y <= 24 and mid < 2.6 - (y - 16) * 0.1:
        c = hexc("#1E2F4E")
    if face == "davanti" and y < 13 and mid < (13 - y) * 0.5:
        c = blue if y % 4 < 2 else hexc("#F2F1EC")
    if face == "polso":
        c = blue
    return mul(c, pieghe(x, y, w, h, 0.05))


def operativo(stained):
    """The vest of who works outside (phase 29 [AR-36]): a dark green shell with its webbing, three pouches, an orange band; clean, or as it comes back from the exercise with paint. No number, no standard, no word."""
    drops = ((15, 14, 5.2), (11, 11, 2.6), (20, 11, 2.8), (19, 18, 3.2), (12, 18, 2.8), (7, 9, 1.4), (24, 8, 1.4), (25, 20, 1.2), (9, 23, 1.2), (15, 25, 1.6), (15, 28, 1.0))

    def paint(face, x, y, w, h):
        if face in ("manica", "polso"):
            return None
        base = hexc("#4E5540")
        mid = abs(x - w / 2 + 0.5)
        c = base if (x + y * 2) % 5 else mul(base, 0.93)
        if face in ("davanti", "dietro", "destra", "sinistra"):
            if y > 38:
                return None
            if y < 7 and mid > w / 2 - 4 or face in ("destra", "sinistra") and (y < 14 or 20 < y < 24 or 30 < y < 33):
                return None  # the arms are free, and at the sides there are only the straps
            if y % 6 in (0, 1) and y > 8:
                c = mul(base, 0.78)  # the webbing
            if 13 <= y <= 17 and face in ("davanti", "dietro"):
                c = hexc("#F07A1E") if y not in (13, 17) else hexc("#C45C10")
            if y in (37, 38):
                c = mul(base, 0.6)
        if face == "davanti":
            if y < 9 and mid < (9 - y) * 0.75:
                return None
            for x0 in (3, 12, 21):
                if x0 <= x <= x0 + 7 and 22 <= y <= 34:
                    c = mul(base, 1.18 if y < 27 else 1.05)
                    if x in (x0, x0 + 7) or y in (22, 34, 27):
                        c = mul(base, 0.66)
                    if y == 25 and x == x0 + 3:
                        c = hexc("#20241A")
        if face == "spalla":
            c = None if x % w > w * 0.55 else mul(base, 0.9)
            return c
        if face == "collo":
            return mul(base, 0.72)
        if stained and face == "davanti":
            for a, b, r in drops:
                if math.hypot(x - a, (y - b) * 0.92) <= r:
                    return mul(hexc("#4AA3DC"), 1.12 if (x + y) % 5 == 0 else 1)
            if x in (13, 14) and 20 <= y <= 30 or x == 19 and 20 <= y <= 27:
                return hexc("#3C93CC")
        if stained and face == "dietro" and math.hypot(x - 22, y - 24) < 3.4:
            return hexc("#4AA3DC")
        return mul(c, pieghe(x, y, w, h, 0.03))
    return paint


CAPI = {
    "felpa_servizio_civile": ("chest", sopra(felpa, neck=1.8)), "giacca_protezione": ("chest", sopra(giacca_protezione, neck=1.6)), "pantaloni_protezione": ("legs", sotto(pantaloni_protezione, belt="#1C1C1E")),
    "giacca_mimetica": ("chest", sopra(giacca_mimetica, neck=1.7)), "pantaloni_mimetici": ("legs", sotto(pantaloni_mimetici, belt="#3C4030")), "stivali_campo": ("feet", ai_piedi(stivali_campo, 7)),
    "tuta_volo": ("chest", sopra(tuta_volo, neck=1.7)), "pantaloni_volo": ("legs", sotto(pantaloni_volo, belt="#3E452E")), "casacca_marina": ("chest", sopra(casacca_marina, neck=2.0)),
    "giubbotto_operativo": ("chest", sopra(operativo(False), neck=2.0)), "giubbotto_operativo_macchiato": ("chest", sopra(operativo(True), neck=2.0)),
}
SOLO_ADDOSSO = {"giubbotto_operativo_macchiato"}  # not a thing of its own: how the other looks until it is washed
v.FORMA["stivali_campo"] = "stivale"
v.SAGOME["gilet"] = ["................", "...BBB....BBB...", "...BBBB..BBBB...", "...BBBBBBBBBB...", "...BBBBBBBBBB...", *["...BBBBBBBBBB..."] * 9, "................", "................"]
v.FORMA["giubbotto_operativo"] = v.FORMA["giubbotto_operativo_macchiato"] = "gilet"


def main():
    sheet = Image.new("RGBA", (len(CAPI) * 150 + 20, 210), (38, 46, 54, 255))
    for n, (name, (slot, draw)) in enumerate(CAPI.items()):
        f = Foglio(9300 + n)
        draw(f)
        layer = "humanoid_leggings" if slot == "legs" else "humanoid"
        v.write("textures/entity/equipment/%s/%s.png" % (layer, name), f.img)
        v.write("equipment/%s.json" % name, {"layers": {layer: [{"texture": "trapani_mafia:" + name}]}})
        icon = v.icona(name, slot, f)
        if name in SOLO_ADDOSSO:
            sheet.alpha_composite(v.fronte(slot, f).resize((96, 96), Image.NEAREST), (10 + n * 150 + 24, 10))
            continue
        v.write("textures/item/%s.png" % name, icon)
        v.write("models/item/%s.json" % name, {"parent": "minecraft:item/generated", "textures": {"layer0": "trapani_mafia:item/" + name}})
        v.write("items/%s.json" % name, {"model": {"type": "minecraft:model", "model": "trapani_mafia:item/" + name}})
        x = 10 + n * 150
        sheet.alpha_composite(v.fronte(slot, f).resize((96, 96), Image.NEAREST), (x + 24, 10)), sheet.alpha_composite(icon.resize((64, 64), Image.NEAREST), (x + 40, 132))
    out = os.path.join(v.ROOT, "reports", "uniformi.png")
    sheet.save(out)
    print(len(CAPI), "garments;", out)


if __name__ == "__main__":
    main()
