#!/usr/bin/env python3
"""
The six local papers and the council live on the phone, without the game (phase 20 [PV-13, PV-32]): the front pages as GiornaleZonaScreen draws them (308 by 228, the letters of
the game, the mastheads of tools/gen_testate.py), and two pages of the «Provincia» app, the news-stand and a council in session. The day is the one ProvinciaAnteprimaTest has written.

    ./gradlew test --rerun --tests "*ProvinciaAnteprimaTest"
    python -P -E tools/preview_giornali.py          reports/provincia: giornali.png, consiglio.png
"""
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from preview_provincia import BAD, GOLD, GOOD, GREY, HEAD, INK, OUT, SOFT, STATE, App  # noqa: E402
from telefono import SCALE, Grafica, Telefono, affianca  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
HEADS = os.path.join(ROOT, "src", "features", "provincia", "client", "resources", "assets", "trapani_mafia", "textures", "gui", "testate")
W, H = 308, 238
PAPER, FOLD, DARK, PALE, BOX = 0xFFF1E9D6, 0xFFE4DAC2, 0xFF2B2725, 0xFF736A60, 0xFFE9DFC8


def paper(app, name, data):
    g = Grafica(W + 6, H + 6, 0)
    g.fill(3, 3, W + 3, H + 3, 0x60000000)
    g.fill(0, 0, W, H, PAPER)
    g.fill(W // 2, 0, W // 2 + 1, H, FOLD)
    page, x, right, bottom = data["pagina"], 10, W - 10, H - 7
    # the masthead keeps its own fineness: it is put on afterwards, over the enlarged page
    day = app.s["giorno"]
    date = app.t("trapani_mafia.testate.data", app.t("giorno.%d" % (day % 7)), day + 1)
    g.fill(x, 39, right, 40, DARK)
    g.text(date, (W - g.width(date)) // 2, 42, PALE)
    g.fill(x, 52, right, 53, DARK)

    def lines(text, x0, y, w, colour, bold=False, italic=False):
        for line in g.split(text, w, bold):
            if y + 9 > bottom:
                break
            g.text(line, x0, y, colour, bold, italic)
            y += 9
        return y
    at = lines(page["titolo"], x, 58, right - x, DARK, bold=True) + 3
    at = lines(page["commento"], x, at, right - x, PALE, italic=True) + 5
    g.fill(x, at - 2, right, at - 1, PALE)
    at += 2
    column = (right - x - 10) // 2
    left = lines(app.t("trapani_mafia.testate.altre"), x, at, column, DARK, bold=True) + 2
    for news in page["altre"]:
        if left + len(g.split(news, column)) * 9 <= bottom:
            left = lines(news, x, left, column, DARK) + 4
    bx = x + column + 10
    high, answers = 6 + len(g.split(page["domanda"], column - 8, True)) * 9, []
    for a in page["risposte"]:  # whole, or not at all
        more = 3 + len(g.split(a, column - 8)) * 9
        if at + high + more <= bottom + 2:
            high += more
            answers.append(a)
    g.fill(bx, at - 1, bx + column, min(bottom, at + high), BOX)
    cy = lines(page["domanda"], bx + 4, at + 3, column - 8, DARK, bold=True) + 2
    for a in answers:
        cy = lines(a, bx + 4, cy, column - 8, PALE) + 3
    big = g.img.resize((g.img.width * SCALE, g.img.height * SCALE), Image.NEAREST)
    head = Image.open(os.path.join(HEADS, name + ".png")).convert("RGBA").resize((288 * SCALE, 32 * SCALE), Image.LANCZOS)
    big.alpha_composite(head, (10 * SCALE, 5 * SCALE))
    return big


def stand(app):
    """The news-stand on the phone."""
    def page(g, x, y, w):
        y = app.tabs(g, x, y, w, 4)
        y = g.wrap(app.t("giornali.titolo"), x, y, w, HEAD, True) + 2
        for name, data in app.d["giornali"].items():
            high, title = w * 64 // 576, data["pagina"]["titolo"]
            tall = len(g.split(title, w - 8)) * 10
            g.fill(x, y, x + w, y + high + tall + 9, PAPER)
            g.fill(x, y + high + 3, x + w, y + high + 4, 0xFF9A8F7C)
            g.paste(Image.open(os.path.join(HEADS, name + ".png")), x + 1, y + 2, w - 2, high)
            g.wrap(title, x + 4, y + high + 7, w - 8, INK)
            y += high + tall + 13
        return g.wrap(app.t("giornali.nota"), x, y, w, GREY, italic=True)
    return page


def session(app, town, live=2):
    """The council of a town, live: so many points voted already."""
    def page(g, x, y, w):
        a, q, key = app.d["comuni"][town], app.s["paesi"][town]["seduta"], "trapani_mafia.seduta."
        y = g.wrap(app.t("indietro"), x, y, w, 0xFF2F5FA8, underline=True) + 2
        y = g.wrap(app.profiles[town]["nome"], x, y, w, INK, True) + 2
        y = g.wrap(app.t(key + "titolo"), x, y, w, HEAD, True)
        y = g.wrap(app.t(key + "diretta", q["presenti"], len(a["consiglio"])), x, y, w, BAD, True)

        def says(who, words, y):
            c = a["consiglio"][who]
            party = a["liste"][c["lista"]]
            g.fill(x + 2, y + 1, x + 4, y + 9, party["colore"] & 0xFFFFFFFF)
            return g.wrap(app.t(key + "dice", c["persona"]["cognome"], party["nome"], app.t(key + words)), x + 8, y, w - 8, SOFT)
        for k, p in enumerate(q["punti"]):
            what = app.t(key + p["tipo"] if p["tipo"].startswith("curiosita") else key + "punto." + p["tipo"])
            if k == live:
                y = g.wrap(app.t(key + "si_discute", what), x, y + 1, w, GOLD)
                return says(p["pro"], "pro.%d" % p["vocePro"], y)
            y = g.wrap(what, x, y + 1, w, INK)
            y = says(p["pro"], "pro.%d" % p["vocePro"], y)
            y = says(p["contro"], "contro.%d" % p["voceContro"], y)
            ok = p["si"] > p["no"]
            y = g.wrap(app.t(key + ("approvato" if ok else "respinto"), p["si"], p["no"], p["astenuti"]), x, y, w, GOOD if ok else BAD) + 2
        return y
    return page


def main():
    with open(STATE, encoding="utf-8") as f:
        data = json.load(f)
    app = App(data)
    pages = [paper(app, name, d) for name, d in data["giornali"].items()]
    # two by three, a little askew as on the table of a bar
    gap, w, h = 46, max(p.width for p in pages), max(p.height for p in pages)
    table = Image.new("RGB", (w * 2 + gap * 3, h * 3 + gap * 4), (96, 70, 48))
    grain = Image.effect_noise(table.size, 26).convert("L").resize((table.width, 40)).resize(table.size)
    table = Image.composite(table, Image.new("RGB", table.size, (120, 88, 60)), grain)
    for k, p in enumerate(pages):
        turned = p.rotate((1.3, -1.1, -0.8, 1.5, 1.0, -1.4)[k], Image.BICUBIC, expand=True)
        table.paste(turned, (gap + (k % 2) * (w + gap) - 8, gap + (k // 2) * (h + gap) - 8), turned)
    table.save(os.path.join(OUT, "giornali.png"))
    print(table.size)
    sat = [(k, v["seduta"]) for k, v in data["stato"]["paesi"].items() if v.get("seduta") and v["seduta"]["punti"]]
    town = max(sat, key=lambda e: (e[1]["giorno"], len(e[1]["punti"]), len(data["comuni"][e[0]]["consiglio"])))[0]
    phones = []
    for draw, title in ((stand(app), "13:05"), (session(app, town), "19:20")):
        p = Telefono(app.lang["trapani_mafia.phone.app.provincia"], HEAD, lungo=True, ora=title)
        p.pagina(draw)
        phones.append(p)
    affianca(os.path.join(OUT, "consiglio.png"), phones, "L'edicola e la diretta di un consiglio comunale nell'app Provincia, disegnate fuori dal gioco: persone, liste e testate inventate.")


if __name__ == "__main__":
    main()
