#!/usr/bin/env python3
"""
The «Piano traffico» app without the game (phase 19 [UL-46]): the frame of the phone, the six measures with what they bring or cost, two of them ticked, what the
model says of the package zone by zone, the votes one may expect, the button that brings it to the council. The texts are those of the mod, the numbers those
of PianoTraffico (PianoTrafficoTest, TRAPANI_PIANO). A sketch, not a screenshot: it says so at the bottom.

    python -P -E tools/preview_piano.py          reports/mobilita: piano-app.png
"""
import json
import os
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from anteprima_telefono import fill, texts, wrap  # noqa: E402
from mappa_piano import REPORT, SOURCE, signed  # noqa: E402

MEASURES = {"ZTL_SERA": 900, "SOSTA_CARA": 2200, "NAVETTA": -2400, "CICLABILE": -1800, "SCUOLE": -400, "ZONA_30": -700}
INK, GREY, GOOD, BAD, BLUE = "#20242B", "#6B7380", "#2E7D4F", "#A33A2B", "#2E5FA8"


def euro(v):
    return "%s%s €" % ("+" if v >= 0 else "−", ("{:,.0f}".format(abs(v))).replace(",", "."))


def main():
    lang = texts()
    with open(os.path.join(SOURCE, "piani.json"), encoding="utf-8") as f:
        plans = json.load(f)
    today, plan = plans[0]["zone"], plans[3]
    P = "trapani_mafia.piano."
    W, H = 560, 820
    img = Image.new("RGB", (W + 80, H + 80), (40, 42, 48))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((40, 40, 40 + W, 40 + H), 48, fill=(18, 18, 20))
    d.rounded_rectangle((56, 100, 40 + W - 16, 40 + H - 60), 12, fill=(236, 238, 240))
    d.rectangle((56, 100, 40 + W - 16, 146), fill=BLUE)
    font, bold, small = (ImageFont.truetype("C:/Windows/Fonts/%s.ttf" % n, s) for n, s in (("segoeui", 17), ("segoeuib", 19), ("segoeui", 14)))
    d.text((78, 110), lang["trapani_mafia.phone.app.piano_traffico"], fill="white", font=bold)
    x, w, y = 78, W - 76, 158

    def say(text, colour, f=font, wide=w, at=None):
        nonlocal y
        for line in wrap(d, text, f, wide):
            d.text((at or x, y), line, fill=colour, font=f)
            y += 24
    say(lang[P + "titolo"], INK, bold)
    say(fill(lang[P + "in_vigore"], [lang[P + "nessuno"]], lang), GREY)
    y += 8
    for m, cents in MEASURES.items():
        on = m in plan["misure"]
        d.rectangle((x, y + 4, x + 17, y + 21), outline=BLUE if on else GREY, width=2)
        if on:
            d.rectangle((x + 5, y + 9, x + 12, y + 16), fill=BLUE)
        cost = euro(cents)
        d.text((x + w, y), cost, fill=GOOD if cents >= 0 else BAD, font=font, anchor="ra")
        say(lang[P + "misura." + m.lower()], INK, font, w - 40 - d.textlength(cost, font=font), x + 28)
        y += 5
    y += 8
    for z, (cars, minutes, _, shops, esteem, _) in plan["zone"].items():
        d.text((x, y), lang[P + "zona." + z.lower()], fill=INK, font=bold)
        was = today[z]
        d.text((x + w, y), ("%.1f′" % minutes).replace(".", ","), fill=GOOD if minutes < was[1] - 0.05 else BAD if minutes > was[1] + 0.05 else GREY, font=font, anchor="ra")
        y += 27
        d.rectangle((x, y, x + w * 0.9 * was[0] / 1100, y + 8), fill="#D5D0C4")
        d.rectangle((x, y + 2, x + w * 0.9 * cars / 1100, y + 6), fill=GOOD if cars <= was[0] else BAD)
        y += 11
        say(fill(lang[P + "zona_riga"], [signed(shops) + "%", signed(esteem)], lang), "#4A5260" if esteem >= -0.5 else BAD)
        y += 5
    say(fill(lang[P + "conti"], [euro(plan["cents"] / 100)], lang), GOOD if plan["cents"] >= 0 else BAD)
    say(fill(lang[P + "previsione"], [str(plan["voti"]), "24", "13"], lang), GOOD if plan["voti"] >= 13 else BAD)
    y += 8
    d.rounded_rectangle((x, y, x + w, y + 38), 5, fill=BLUE)
    d.text((x + w / 2, y + 18), lang[P + "porta"], fill="white", font=bold, anchor="mm")
    d.text((40 + W // 2, 40 + H - 36), "schizzo dell'app con i testi del mod, non uno screenshot", fill=(150, 150, 156), font=small, anchor="ma")
    os.makedirs(REPORT, exist_ok=True)
    out = os.path.join(REPORT, "piano-app.png")
    img.save(out)
    print(out, "bottom", y + 38, "of", 40 + H - 60)


if __name__ == "__main__":
    main()
