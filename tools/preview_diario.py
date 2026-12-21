#!/usr/bin/env python3
"""
The page of a citizen's day in the diary of the phone, without the game (phase 19 [UL-45]): the frame of the phone, the strip from midnight to midnight with
the ways by their means, the hand of now, the ways one by one with the texts of the mod. The day is that of a resident of the generated census
(GiornataCittadinoTest, TRAPANI_GIORNATE). A sketch, not a screenshot: it says so at the bottom.

    python -P -E tools/preview_diario.py [name]          reports/mobilita: diario-giornata.png
"""
import json
import os
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from anteprima_telefono import fill, texts, wrap  # noqa: E402
from grafico_giornata import JOBS, MEANS, REPORT, SOURCE, WHAT, clock  # noqa: E402

NOW = 13 * 60 + 5


def main():
    lang = texts()
    with open(SOURCE, encoding="utf-8") as f:
        people = json.load(f)
    who = next((p for p in people if p["nome"] == (sys.argv[1] if len(sys.argv) > 1 else "Rosalia")), people[-1])
    W, H = 560, 940
    img = Image.new("RGB", (W + 80, H + 80), (40, 42, 48))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((40, 40, 40 + W, 40 + H), 48, fill=(18, 18, 20))
    d.rounded_rectangle((56, 100, 40 + W - 16, 40 + H - 60), 12, fill=(236, 238, 240))
    d.rectangle((56, 100, 40 + W - 16, 146), fill="#8B5E3C")
    font, bold, small = (ImageFont.truetype("C:/Windows/Fonts/%s.ttf" % n, s) for n, s in (("segoeui", 18), ("segoeuib", 20), ("segoeui", 14)))
    d.text((78, 110), lang["trapani_mafia.phone.app.diario"], fill="white", font=bold)
    x, w, y = 78, W - 76, 164
    d.text((x, y), fill(lang["trapani_mafia.giornata.titolo"], [who["nome"]], lang), fill="#4A5260", font=bold)
    y += 28
    d.text((x, y), fill(lang["trapani_mafia.giornata.chi"], [JOBS[who["mestiere"]].capitalize(), str(who["eta"])], lang), fill="#6B7380", font=font)
    y += 34
    for a, b, what, means, *_ in who["pezzi"]:
        l, r = x + w * a / 1440, max(x + w * a / 1440 + 2, x + w * b / 1440)
        if means:
            d.rectangle((l, y, r, y + 34), fill=MEANS[means][1])
        else:
            d.rectangle((l, y + 5, r - 1, y + 29), fill=WHAT[what][1])
    for h in range(0, 25, 6):
        at = min(x + w - 2, x + w * h / 24)
        d.line((at, y + 34, at, y + 41), fill="#6B7380", width=2)
        d.text((min(max(at, x + 6), x + w - 8), y + 43), str(h), fill="#6B7380", font=small, anchor="ma")
    at = x + w * NOW / 1440
    d.line((at, y - 6, at, y + 38), fill="#20242B", width=3)
    y += 74
    travel = queue = metres = stops = 0
    for a, b, what, means, m, wait, line, up, down, n in who["pezzi"]:
        if not means:
            continue
        travel, queue, metres, stops = travel + b - a, queue + wait, metres + m, stops + n
        how = fill(lang["trapani_mafia.giornata.bus"], [line, up, down, str(n)], lang) if means == "AUTOBUS" else lang["trapani_mafia.giornata.mezzo." + means.lower()]
        text = fill(lang["trapani_mafia.giornata.viaggio_coda" if wait else "trapani_mafia.giornata.viaggio"], [clock(a), lang["trapani_mafia.activity." + what.lower()], how, str(b - a), str(wait)], lang)
        d.rectangle((x, y + 6, x + 8, y + 18), fill=MEANS[means][1])
        for l in wrap(d, text, font, w - 20):
            d.text((x + 18, y), l, fill="#20242B", font=font)
            y += 25
        y += 6
    y += 6
    for l in wrap(d, fill(lang["trapani_mafia.giornata.conto"], [str(travel), str(queue), ("%.1f" % (metres / 1000)).replace(".", ","), str(stops)], lang), font, w):
        d.text((x, y), l, fill="#6B7380", font=font)
        y += 25
    d.text((40 + W // 2, 40 + H - 36), "schizzo dell'app con i testi del mod, non uno screenshot", fill=(150, 150, 156), font=small, anchor="ma")
    os.makedirs(REPORT, exist_ok=True)
    out = os.path.join(REPORT, "diario-giornata.png")
    img.save(out)
    print(out)


if __name__ == "__main__":
    main()
