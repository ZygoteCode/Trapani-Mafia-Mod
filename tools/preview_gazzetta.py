#!/usr/bin/env python3
"""
The inside pages of the Gazzetta della Falce without the game (phase 32 [NC3-129]), drawn as GazzettaScreen draws them, from what VociTest has written.

    ./gradlew test --tests "*VociTest*"                       build/pagine/gazzettino.txt
    python -P -E tools/preview_gazzetta.py 9 out.png          the pages of that day, one beside the other
"""
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from telefono import Grafica, ROOT  # noqa: E402

W, H, MARGIN = 308, 224, 10
PAPER, FOLD, INK, GREY = 0xFFF1E9D6, 0xFFE4DAC2, 0xFF2B2725, 0xFF736A60
NAMES = ["Cronaca e paesi", "Sport", "Tempo e appuntamenti"]
DAYS = ["lunedì", "martedì", "mercoledì", "giovedì", "venerdì", "sabato", "domenica"]
ALERT = [0xFF3E8F52, 0xFFE8C22E, 0xFFE07B2C, 0xFFC2352B]


def sky(g, x, y, of):
    rain, wind = int(of[2]), int(of[3])
    g.fill(x, y, x + 69, y + 52, 0xFFC4D0DA if rain >= 2 else 0xFFEBCFA0 if wind == 1 else 0xFFBFE0F0)
    g.fill(x, y + 49, x + 69, y + 52, ALERT[int(of[5])])
    if rain < 28:
        g.fill(x + 30, y + 13, x + 42, y + 25, 0xFFF4C542), g.fill(x + 28, y + 15, x + 44, y + 23, 0xFFF4C542)
    if rain >= 2 or wind == 2:
        cloud = 0xFF5E6B7A if rain >= 28 else 0xFF8C9BA8 if rain >= 2 else 0xFFF4F7FA
        g.fill(x + 22, y + 21, x + 52, y + 28, cloud), g.fill(x + 28, y + 17, x + 46, y + 22, cloud)
    for k in range(0 if rain < 2 else 5 if rain >= 28 else 3):
        g.fill(x + 26 + k * 5, y + 30 + k % 2 * 2, x + 27 + k * 5, y + 35 + k % 2 * 2, 0xFF3A6FB4)
    for k in range(2 if wind else 0):
        g.fill(x + 5, y + 30 + k * 4, x + 17 - k * 4, y + 31 + k * 4, 0xFF4A7FA8)
    g.text(DAYS[int(of[1])], x + 4, y + 3, INK)
    g.text(of[4] + "°", x + 65 - g.width(of[4] + "°"), y + 38, INK)


def page(lines, which, many):
    g = Grafica(W + 8, H + 8, 0xFF3A4A56)
    g.fill(3, 3, W + 3, H + 3, 0xFF2C3841), g.fill(0, 0, W, H, PAPER), g.fill(W // 2, 0, W // 2 + 1, H, FOLD)
    x, right, bottom = MARGIN, W - MARGIN, H - 14
    g.text(NAMES[which], x, 9, INK, bold=True)
    g.text("Gazzetta della Falce", right - g.width("Gazzetta della Falce"), 9, GREY)
    g.fill(x, 20, right, 21, INK)
    top, day, news = 26, 0, []
    for l in lines:
        if l.startswith("@cielo|"):
            sky(g, x + day * 73, top, l.split("|"))
            day += 1
        else:
            news.append(l)
    top += 58 if day else 0
    column = (right - x - 10) // 2
    a = b = top
    for l in news:
        rows = g.split(l, column)
        first = a <= b
        y = a if first else b
        if y + len(rows) * 9 > bottom:
            continue
        left = x if first else x + column + 10
        for r in rows:
            g.text(r, left, y, INK)
            y += 9
        g.fill(left, y + 3, left + 24, y + 4, GREY)
        if first:
            a = y + 8
        else:
            b = y + 8
    foot = "‹ %d/%d%s" % (which + 2, many + 1, " ›" if which < many - 1 else "")
    g.text(foot, right - g.width(foot), H - 11, GREY)
    return g.img.resize((g.img.width * 3, g.img.height * 3), Image.NEAREST)


if __name__ == "__main__":
    day, out = sys.argv[1:3]
    pages, now = [], None
    for l in open(os.path.join(ROOT, "build", "pagine", "gazzettino.txt"), encoding="utf-8").read().split("\n"):
        if l.startswith("# "):
            now = [] if l[2:] == day else None
            if now is not None:
                pages.append(now)
        elif now is not None and l:
            now.append(l)
    done = [page(p, k, len(pages)) for k, p in enumerate(pages)]
    sheet = Image.new("RGB", (sum(i.width for i in done) + 24 * (len(done) + 1), done[0].height + 48), (58, 74, 86))
    x = 24
    for i in done:
        sheet.paste(i.convert("RGB"), (x, 24))
        x += i.width + 24
    sheet.save(out)
    print(out, sheet.size)
