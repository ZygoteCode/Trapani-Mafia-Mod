#!/usr/bin/env python3
"""
The day of five citizens of the town as strips (phase 19 [UL-45]): from midnight to midnight, what each does by colour, the ways between by their means
(on foot, by moped, by car, by the bus of a real line), the minutes on the way, those in a queue, the stops. The days are those of the generated census,
written by GiornataCittadinoTest (TRAPANI_GIORNATE); the same strips are in the diary of the phone.

    python -P -E tools/grafico_giornata.py          reports/mobilita: giornata-trapanesi.png
"""
import json
import os

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SOURCE = os.path.join(ROOT, "build", "anteprime-giornata", "giornate.json")
REPORT = os.path.join(ROOT, "reports", "mobilita")
WHAT = {"SLEEP": ("dorme", "#2B3A5C"), "HOME": ("a casa", "#8FA3C4"), "LUNCH": ("a pranzo", "#C9A15A"), "WORK": ("lavoro", "#3E7F6B"), "SCHOOL": ("scuola", "#3E7F6B"),
        "FISHING": ("a pesca", "#2F6F9E"), "BAR": ("bar", "#B8683C"), "PASSEGGIATA": ("a passeggio", "#D98FA0"), "CHURCH": ("chiesa", "#7D6BA8"), "MARKET": ("spesa", "#A8B04E"),
        "VISIT": ("in visita", "#C27BB0"), "RESTAURANT": ("trattoria", "#B8683C")}
MEANS = {"A_PIEDI": ("a piedi", "#4A4A4A"), "AUTOBUS": ("autobus", "#1E88E5"), "MOTORINO": ("motorino", "#F2A33A"), "AUTO": ("auto", "#D0392B"), "PASSAGGIO": ("un passaggio", "#8E5BB5")}
JOBS = {"PANETTIERE": "panettiere", "STUDENTE": "studente", "IMPIEGATO": "impiegato", "PESCATORE": "pescatore", "PENSIONATO": "in pensione"}
INK, GREY, PAPER = "#20242B", "#6B7380", "#F7F4EC"


def font(size, bold=False):
    for name in (("segoeuib.ttf", "arialbd.ttf") if bold else ("segoeui.ttf", "arial.ttf")):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            pass
    return ImageFont.load_default()


def clock(m):
    return "%d:%02d" % (m // 60 % 24, m % 60)


def main():
    with open(SOURCE, encoding="utf-8") as f:
        people = json.load(f)
    os.makedirs(REPORT, exist_ok=True)
    left, right, row, head = 210, 40, 150, 120
    width = 1500
    height = head + row * len(people) + 110
    img = Image.new("RGB", (width, height), PAPER)
    d = ImageDraw.Draw(img)
    x = lambda m: left + (width - left - right) * m / 1440  # noqa: E731
    d.text((left, 24), "La giornata di cinque trapanesi, un martedì d'inverno", fill=INK, font=font(30, True))
    d.text((left, 64), "Sotto ogni striscia i viaggi: mezzo, minuti (di cui in coda), linea dell'autobus. Censimento e orari del gioco, linee vere.", fill=GREY, font=font(17))
    for h in range(0, 25, 3):
        d.line([(x(h * 60), head - 8), (x(h * 60), height - 104)], fill="#DDD8CA")
        d.text((x(h * 60), head - 28), "%d" % h, fill=GREY, font=font(15), anchor="ma")
    for k, p in enumerate(people):
        y = head + k * row + 10
        d.text((24, y + 2), p["nome"], fill=INK, font=font(22, True))
        d.text((24, y + 30), "%s, %d anni" % (JOBS.get(p["mestiere"], p["mestiere"].lower()), p["eta"]), fill=GREY, font=font(16))
        travel = sum(q[1] - q[0] for q in p["pezzi"] if q[3])
        queue, stops = sum(q[5] for q in p["pezzi"]), sum(q[9] for q in p["pezzi"])
        d.text((24, y + 52), "%d min in viaggio, %d in coda" % (travel, queue), fill=GREY, font=font(14))
        if stops:
            d.text((24, y + 70), "%d fermate" % stops, fill=GREY, font=font(14))
        lanes, texts = [-1e9] * 4, []
        for a, b, what, means, metres, wait, line, up, down, n in p["pezzi"]:
            if not means:
                name, colour = WHAT.get(what, (what.lower(), "#999999"))
                d.rectangle([x(a), y, x(b) - 1, y + 44], fill=colour)
                w = d.textlength(name, font=font(15))
                if x(b) - x(a) > w + 10:
                    d.text(((x(a) + x(b)) / 2, y + 22), name, fill="#FFFFFF", font=font(15), anchor="mm")
            else:
                name, colour = MEANS[means]
                d.rectangle([x(a), y - 4, max(x(a) + 3, x(b) - 1), y + 48], fill=colour)
                text = "%s %s%s, %d'%s" % (clock(a), name, " " + line if line else "", b - a, " (%d)" % wait if wait else "")
                low = next(i for i in range(4) if x(a) > lanes[i] + 8 or i == 3)
                lanes[low] = x(a) + 4 + d.textlength(text, font=font(14, True))
                d.line([(x(a) + 1, y + 48), (x(a) + 1, y + 74 + 19 * low)], fill=colour, width=2)
                texts.append((x(a) + 5, y + 57 + 19 * low, text, colour))
        for tx, ty, text, colour in texts:
            d.rectangle([tx - 2, ty + 1, tx + d.textlength(text, font=font(14, True)) + 2, ty + 18], fill=PAPER)
            d.text((tx, ty), text, fill=colour, font=font(14, True))
    y = height - 78
    cx = 24
    for name, colour in list(MEANS.values()):
        d.rectangle([cx, y, cx + 20, y + 20], fill=colour)
        d.text((cx + 28, y + 10), name, fill=INK, font=font(16), anchor="lm")
        cx += 60 + d.textlength(name, font=font(16))
    seen = []
    for w in WHAT.values():
        if w[0] not in seen:
            seen.append(w[0])
    cx, y = 24, height - 44
    for name, colour in {n: c for n, c in WHAT.values()}.items():
        d.rectangle([cx, y, cx + 20, y + 20], fill=colour)
        d.text((cx + 26, y + 10), name, fill=INK, font=font(15), anchor="lm")
        cx += 46 + d.textlength(name, font=font(15))
    out = os.path.join(REPORT, "giornata-trapanesi.png")
    img.save(out)
    print(out)


if __name__ == "__main__":
    main()
