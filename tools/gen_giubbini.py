#!/usr/bin/env python3
"""
What one puts on in the places of the licences (phase 29 [AR-12, AR-25, AR-41]): the orange vest that one sees from afar, the grey jacket of who stands at the door of a bank. Drawn as the clothes of gen_vestiti; no writing, no badge.

    python tools/gen_giubbini.py          textures, equipment files, item files; and reports/giubbini.png
"""
import os

from PIL import Image

import gen_vestiti as v
from gen_vestiti import Foglio, hexc, mul, pieghe, sopra

v.ASSETS = os.path.join(v.ROOT, "src", "features", "armi", "main", "resources", "assets", "trapani_mafia")


def giubbino(face, x, y, w, h):
    """Orange, two bands that shine with their yellow edges, a zip, a square on the back for the badge of a team."""
    orange, silver, yellow = hexc("#F07A1E"), hexc("#DDE2E4"), hexc("#F2E13A")
    if face in ("manica", "polso"):
        return None
    c = orange
    if face in ("davanti", "dietro", "destra", "sinistra"):
        for y0 in (17, 30):
            if y0 <= y <= y0 + 6:
                c = yellow if y in (y0, y0 + 6) else silver if (x * 3 + y) % 5 else mul(silver, 1.12)
    if face == "davanti":
        mid = abs(x - w / 2 + 0.5)
        if y < 10 and mid < (10 - y) * 0.7:
            return None
        if mid < 1:
            c = mul(c, 0.55)
        elif 5 <= x <= 7 and y < 17:
            c = silver
        elif w - 8 <= x <= w - 6 and y < 17:
            c = silver
    if face == "dietro" and 5 <= y <= 13 and 8 <= x <= w - 9:
        c = hexc("#F6F3EA") if x not in (8, w - 9) and y not in (5, 13) else hexc("#3A3A3A")
    if face == "spalla":
        c = mul(orange, 1.05)
    return mul(c, pieghe(x, y, w, h, 0.05))


def giacca_guardia(face, x, y, w, h):
    """The jacket of who stands at the door of a bank (phase 29 [AR-41]): grey, coral on the shoulders and over the pocket, a belt; at the right hip the holster, shut, with nothing in it."""
    grey, coral, dark, hide = hexc("#68767F"), hexc("#D65C4A"), hexc("#34302E"), hexc("#3A3432")
    c = grey
    if face == "spalla":
        c = coral if 4 <= x <= 12 else grey
    if face == "davanti":
        mid = abs(x - w / 2 + 0.5)
        if y < 8 and mid < (8 - y) * 0.7:
            return None
        if y < 11 and 0 <= mid - (11 - y) * 0.55 < 3:
            c = mul(grey, 0.76)
        elif mid < 0.8:
            c = mul(grey, 0.6)
        elif y % 9 == 4 and 1 <= mid < 2.6 and y > 11:
            c = hexc("#D5DADC")
        if w * 0.62 < x < w * 0.88 and 13 <= y <= 20:
            c = mul(grey, 0.8) if y in (13, 20) else coral if y == 15 else c
    if face in ("davanti", "dietro", "destra", "sinistra"):
        if 34 <= y <= 37:
            c = dark if not (face == "davanti" and abs(x - w / 2 + 0.5) < 3) else hexc("#C9CCD0")
        if face == "destra" and 4 <= x <= 12 and 33 <= y <= 47:
            c = mul(hide, 1.5 if y in (38, 39) else 0.75 if x in (4, 12) else 1.15 if y < 42 else 1.0)
            if y == 41 and x == 8:
                c = hexc("#C9CCD0")
    if face == "polso":
        c = coral if y % 3 == 0 else grey
    return mul(c, pieghe(x, y, w, h, 0.06))


v.SAGOME["gilet"] = ["................", "...BBB....BBB...", "...BBBB..BBBB...", "...BBBBBBBBBB...", "...BBBBBBBBBB...", *["...BBBBBBBBBB..."] * 9, "................", "................"]
v.FORMA["giubbino_alta_visibilita"] = "gilet"
CAPI = {"giubbino_alta_visibilita": ("chest", sopra(giubbino, neck=1.9)), "giacca_guardia": ("chest", sopra(giacca_guardia, neck=1.8))}


def main():
    sheet = Image.new("RGBA", (len(CAPI) * 150 + 20, 210), (38, 46, 54, 255))
    for n, (name, (slot, draw)) in enumerate(CAPI.items()):
        f = Foglio(9400 + n)
        draw(f)
        layer = "humanoid_leggings" if slot == "legs" else "humanoid"
        v.write("textures/entity/equipment/%s/%s.png" % (layer, name), f.img)
        v.write("equipment/%s.json" % name, {"layers": {layer: [{"texture": "trapani_mafia:" + name}]}})
        icon = v.icona(name, slot, f)
        v.write("textures/item/%s.png" % name, icon)
        v.write("models/item/%s.json" % name, {"parent": "minecraft:item/generated", "textures": {"layer0": "trapani_mafia:item/" + name}})
        v.write("items/%s.json" % name, {"model": {"type": "minecraft:model", "model": "trapani_mafia:item/" + name}})
        x = 10 + n * 150
        sheet.alpha_composite(v.fronte(slot, f).resize((96, 96), Image.NEAREST), (x + 24, 10)), sheet.alpha_composite(icon.resize((64, 64), Image.NEAREST), (x + 40, 132))
    out = os.path.join(v.ROOT, "reports", "giubbini.png")
    sheet.save(out)
    print(len(CAPI), "garments;", out)


if __name__ == "__main__":
    main()
