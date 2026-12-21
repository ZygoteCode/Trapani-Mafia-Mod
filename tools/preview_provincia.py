#!/usr/bin/env python3
"""
The «Provincia» app without the game (phase 20 [PV-1, 7, 10, 12, 39]): the map of the province with the roads of a day, the page of a comune, the bulletin, the
Consorzio, each on a phone of the measures of the game (tools/telefono.py); and the map alone, large, as a print. The day is the one ProvinciaAnteprimaTest has
written in build/anteprime-provincia; the drawing follows CartaProvincia and ProvinciaApp line by line.

    ./gradlew test --tests "*ProvinciaAnteprimaTest"
    python -P -E tools/preview_provincia.py [comune]     reports/provincia: telefono.png, carta.png
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from anteprima_telefono import fill, texts  # noqa: E402
from telefono import Telefono, affianca  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "src", "features", "core", "main", "resources", "data", "trapani_mafia", "comuni")
OUT = os.path.join(ROOT, "reports", "provincia")
STATE = os.path.join(ROOT, "build", "anteprime-provincia", "stato.json")
WEST, NORTH, SPAN, PW, PH = -44_500, -20_500, 97_000, 344, 264
FRAME = (6, 170, 92, 88)
INK, GREY, SOFT, HEAD, GOOD, BAD, GOLD, LINK = 0xFF20242B, 0xFF6A7480, 0xFF4A5260, 0xFF3E6B8A, 0xFF2E7D4F, 0xFFA33A2B, 0xFF8A6D3B, 0xFF2F5FA8
ZONES = {"citta": 0xE8B66B, "costa_nord": 0xB7CF9A, "golfo": 0xE3C9A0, "belice": 0xD9B8A2, "mazarese": 0xC9BFD9, "marsalese": 0xE6D58C, "isole": 0xA9D2C4}
PROBLEMS = ("ACQUA", "INCENDI", "STRADE", "SPOPOLAMENTO", "TURISMO")
K = "trapani_mafia.provincia."


def rgb(c):
    return c >> 16 & 255, c >> 8 & 255, c & 255


def indice(v):
    t = min(1, max(0, (v - 20) / 60))
    return int(214 if t < 0.5 else 214 - (t - 0.5) * 208), int(92 + t * 192 if t < 0.5 else 188 - (t - 0.5) * 24), int(78 + t * 40)


class Carta:
    """The map, at any size: {@code k} pixels of the picture for each of the phone's."""

    def __init__(self, data, k=1):
        self.k, self.map = k, json.load(open(os.path.join(DATA, "provincia.json"), encoding="utf-8"))
        self.data = data
        self.profiles = {}
        for name in data["comuni"]:
            with open(os.path.join(DATA, name + ".json"), encoding="utf-8") as f:
                p = json.load(f)
            self.profiles[p["istat"]] = p
        far = next(c for c in self.map["comuni"] if self.profiles[c["istat"]]["id"] == "pantelleria")
        xs = [v for r in far["anelli"] for v in r[0::2]]
        zs = [v for r in far["anelli"] for v in r[1::2]]
        self.island = ((min(xs) + max(xs)) / 2, (min(zs) + max(zs)) / 2, min((FRAME[2] - 14) / (max(xs) - min(xs)), (FRAME[3] - 20) / (max(zs) - min(zs))))

    def at(self, x, z, far=False):
        if far:
            return (FRAME[0] + FRAME[2] / 2 + (x - self.island[0]) * self.island[2]) * self.k, (FRAME[1] + FRAME[3] / 2 + 5 + (z - self.island[1]) * self.island[2]) * self.k
        return (x - WEST) * PW / SPAN * self.k, (z - NORTH) * PW / SPAN * self.k

    def ring(self, r, far):
        return [self.at(r[i], r[i + 1], far) for i in range(0, len(r), 2)]

    def road(self, r):
        n = self.map["nodi"]
        return [self.at(n[2 * r[0]], n[2 * r[0] + 1])] + self.ring(r[5], False) + [self.at(n[2 * r[1]], n[2 * r[1] + 1])]

    def draw(self, theme=None, names=False, size=None):
        s = 3
        big = Carta.__new__(Carta)
        big.__dict__.update(self.__dict__)
        big.k = self.k * s
        img = Image.new("RGB", (int(PW * big.k), int(PH * big.k)), rgb(0xBFD8E6))
        d = ImageDraw.Draw(img)
        f = [v * big.k for v in (FRAME[0], FRAME[1], FRAME[0] + FRAME[2], FRAME[1] + FRAME[3])]
        for r in big.map["vicini"]:
            d.polygon(big.ring(r, False), fill=rgb(0xDCDAD2))
        d.rectangle(f, fill=rgb(0xCFE3EE))
        for c in big.map["comuni"]:
            p = big.profiles[c["istat"]]
            colour = rgb(ZONES[p["zona"]]) if theme is None else indice(big.data["stato"]["paesi"][p["id"]]["indici"][PROBLEMS.index(theme)])
            for r in c["anelli"]:
                pts = big.ring(r, p["id"] == "pantelleria")
                d.polygon(pts, fill=colour)
        for c in big.map["comuni"]:
            for r in c["anelli"]:
                pts = big.ring(r, big.profiles[c["istat"]]["id"] == "pantelleria")
                d.line(pts + pts[:1], fill=(134, 140, 142), width=max(1, round(1.1 * big.k)), joint="curve")
        for r in big.map["ferrovia"]:
            d.line(big.ring(r, False), fill=(96, 104, 112), width=max(1, round(1.0 * big.k)))
        for r in big.map["strade"]:
            if r[2] != "tertiary":
                d.line(big.road(r), fill=rgb(0xD98A2B) if r[2] == "motorway" else (246, 246, 242), width=max(1, round((2.6 if r[2] == "motorway" else 1.4) * big.k)), joint="curve")
        for x in big.data["stato"]["chiusure"]:
            for e in big.data["tratte"][x["tratta"]]["archi"]:
                d.line(big.road(big.map["strade"][e]), fill=rgb(0xC02B22) if x["chiusa"] else rgb(0xF2B21B), width=round(4.8 * big.k), joint="curve")
        for c in big.map["comuni"]:
            x, y = big.at(*c["centro"], big.profiles[c["istat"]]["id"] == "pantelleria")
            for q, colour in ((3.1, rgb(0x3C4652)), (2.0, (255, 255, 255))):
                d.ellipse((x - q * big.k, y - q * big.k, x + q * big.k, y + q * big.k), fill=colour)
        d.rectangle(f, outline=rgb(0x6F8FA3), width=max(1, round(big.k)))
        img = img.resize((img.width // s, img.height // s), Image.LANCZOS)
        return img


def carta(data, lang, theme=None):
    """The map as a print, with the names."""
    k = 4.2
    c = Carta(data, k)
    m = c.draw(theme)
    side, top, foot = 60, 120, 110
    img = Image.new("RGB", (m.width + side * 2, m.height + top + foot), (244, 238, 222))
    img.paste(m, (side, top))
    d = ImageDraw.Draw(img)
    d.rectangle((side - 6, top - 6, side + m.width + 5, top + m.height + 5), outline=(60, 70, 82), width=3)
    fonts = {n: ImageFont.truetype("C:/Windows/Fonts/" + f, s) for n, (f, s) in {"title": ("georgiab.ttf", 46), "town": ("georgiab.ttf", 21), "small": ("georgia.ttf", 18), "tiny": ("georgia.ttf", 16)}.items()}
    d.text((side, 30), "La provincia di Trapani", fill=(40, 60, 80), font=fonts["title"])
    day = data["stato"]["giorno"]
    d.text((side + m.width, 52), "giorno %d della partita, bollettino delle strade" % day, fill=(110, 100, 84), font=fonts["small"], anchor="ra")
    shift = {"valderice": (10, 16), "erice": (12, -20), "trapani": (-12, 16, "ra"), "paceco": (12, 4), "vita": (12, -14), "gibellina": (-12, 4, "ra"), "santa_ninfa": (12, 6), "salaparuta": (-10, 12, "ra"), "poggioreale": (4, -28), "misiliscemi": (12, 2),
             "petrosino": (12, 0), "campobello_di_mazara": (-8, 14, "ra"), "favignana": (4, 12), "pantelleria": (-34, 14), "custonaci": (12, 2), "calatafimi_segesta": (-6, -30, "ma"), "castellammare_del_golfo": (10, 8), "castelvetrano": (12, 4)}
    for x in c.map["comuni"]:
        p = c.profiles[x["istat"]]
        px, py = c.at(*x["centro"], p["id"] == "pantelleria")
        dx, dy, *anchor = shift.get(p["id"], (12, -10))
        d.text((side + px + dx, top + py + dy), p["nome"], fill=(32, 36, 43), font=fonts["town"], anchor=(anchor or ["la"])[0], stroke_width=4, stroke_fill=(250, 246, 234))
    done = set()
    for q in data["stato"]["chiusure"]:
        t = data["tratte"][q["tratta"]]
        px, py = c.at(t["x"], t["z"])
        label = t["strada"]
        if label in done:
            continue
        done.add(label)
        box = d.textbbox((side + px + 14, top + py - 30), label, font=fonts["small"])
        d.rounded_rectangle((box[0] - 6, box[1] - 4, box[2] + 6, box[3] + 5), 5, fill=rgb(0xC02B22) if q["chiusa"] else rgb(0xE0A010))
        d.text((side + px + 14, top + py - 30), label, fill="white", font=fonts["small"])
    y = top + m.height + 22
    x = side
    for colour, text, wide in ((0xC02B22, "strada chiusa", 5), (0xF2B21B, "senso unico alternato", 5), (0xD98A2B, "autostrada", 3), (0x606870, "ferrovia", 2)):
        d.line((x, y + 10, x + 44, y + 10), fill=rgb(colour), width=wide * 2)
        d.text((x + 54, y), text, fill=(60, 64, 70), font=fonts["small"])
        x += 80 + d.textlength(text, font=fonts["small"])
    d.text((side, y + 40), "Confini, strade e ferrovia © OpenStreetMap contributors (ODbL). Chiusure e cantieri sono inventati dalla simulazione del gioco.", fill=(110, 100, 84), font=fonts["tiny"])
    img.save(os.path.join(OUT, "carta.png"))
    print("carta", img.size)


class App:
    def __init__(self, data):
        self.d, self.s, self.lang = data, data["stato"], texts()
        self.map = Carta(data)
        self.profiles = {p["id"]: p for p in self.map.profiles.values()}

    def t(self, key, *args):
        text = self.lang[key if key.startswith("trapani") else K + key]
        for n, a in enumerate(args, 1):
            text = text.replace("%%%d$s" % n, str(a))
        for a in args:
            text = text.replace("%s", str(a), 1)
        return text.replace("%%", "%")

    @staticmethod
    def quota(v):
        return ("%.1f%%" % (v / 10)).replace(".", ",")

    @staticmethod
    def soldi(v):
        return "{:,}.000 €".format(int(v)).replace(",", ".") if int(v) < 1000 else "{:,}.000 €".format(int(v)).replace(",", ".")

    def tratta(self, strada, da, a):
        return self.t("tratta", strada, da, a) if a else self.t("tratta_una", strada, da)

    def opera(self, voce, oggetto, comune):
        if voce == "strade":
            q = self.d["tratte"][oggetto]
            return self.t("opera.strade", self.tratta(q["strada"], q["da"], q["a"]))
        return self.t("opera.%s.%s" % (voce, oggetto), self.profiles[comune]["nome"])

    def fatto(self, f):
        town, d, kind = self.profiles[f["comune"]]["nome"], f["dati"], f["tipo"]
        key = "fatto." + kind
        if kind.startswith("strada"):
            road = self.tratta(*d[:3])
            town = "" if town in d[1:3] else " (" + town + ")"
            return self.t(key, road, town, *([self.t("causa." + d[3]), self.giorni(d[4])] if len(d) == 5 else [self.giorni(v) for v in d[3:]]))
        if kind.startswith("delibera"):
            return self.t(key, self.opera(d[0], d[1], f["comune"]), self.soldi(d[2]), *d[3:])
        if kind == "consorzio_eletto":
            return self.t(key, town, self.quota(int(d[0])))
        if kind == "ballottaggio":
            return self.t(key, town, d[0], self.quota(int(d[1])), d[2], self.quota(int(d[3])))
        if kind == "milo_intoppo":
            return self.t(key + "." + d[0])
        if kind == "milo_avanza":
            return self.t(key, d[0])
        if kind == "milo_collaudo":
            return self.t(key, self.giorni(d[0]))
        if kind in ("eletto", "rieletto"):
            return self.t(key + ("_ballottaggio" if d[2] == "1" else "") + ("_f" if d[4] == "1" else ""), town, d[0], self.quota(int(d[1])), d[3])
        gente = "trapani_mafia.demografia."
        if kind in ("nascita", "medico_arriva"):
            return self.t(key + ("_f" if d[-1] == "1" else ""), town, d[0])
        if kind in ("famiglia_parte", "famiglia_torna"):
            return self.t(key, town, d[0], self.t(gente + "meta." + d[1]))
        if kind in ("negozio_chiude", "negozio_apre"):
            return self.t(key, town, self.t(gente + "bottega." + d[0]))
        if kind in ("euro_presa", "euro_finita"):
            return self.t(key, town, self.t("trapani_mafia.rinascita.chi." + d[0]))
        if kind == "bilancio":
            return self.t(key + ("_su" if d[3] == "1" else ""), *(self.migliaia(v) for v in d[:3]))
        return self.t(key, town, *d)

    @staticmethod
    def migliaia(v):
        return "{:,}".format(int(v)).replace(",", ".")

    def quota_case(self, g, x, y, w, what, much):
        """A share of a hundred with its bar."""
        g.text(what, x, y, INK)
        n = self.t("trapani_mafia.gente.su_cento", round(much * 100))
        g.text(n, x + w - g.width(n), y, SOFT)
        g.fill(x, y + 10, x + w, y + 12, 0xFFD6DCE2)
        g.fill(x, y + 10, x + w * min(1, much), y + 12, 0xFFB98A5A)
        return y + 15

    def gente(self, g, x, y, w, name):
        """Who lives in a comune: ProvinciaApp.people."""
        key, v, q = "trapani_mafia.gente.", self.s["demografia"]["paesi"][name], self.d["comuni"][name]["gente"]
        day = lambda n: self.t("giorno.%d" % n)
        y = g.wrap(self.t(key + "titolo"), x, y + 2, w, HEAD, True)
        change = q["saldo"]
        y = g.wrap(self.t(key + ("meno" if change < 0 else "piu"), self.migliaia(v["abitanti"]), self.migliaia(abs(change))), x, y, w, BAD if change < 0 else GOOD)
        years = v["storia"] + [v["abitanti"]]
        least, most, high, wide = min(years), max(years), 26, w // len(years)
        low = least - max(1, (most - least) * 0.35)
        for k, n in enumerate(years):
            up = max(2, high * (n - low) / (most - low))
            g.fill(x + k * wide, y + 2 + high - up, x + k * wide + wide - 2, y + 2 + high, HEAD if k == len(years) - 1 else 0xFFA9BCC9)
        y += high + 5
        y = self.quota_case(g, x, y, w, self.t(key + "case"), v["case_"] / 1000)
        y = self.quota_case(g, x, y, w, self.t(key + "botteghe"), q["serrande"] / 1000)
        if q["seconde"] >= 150:
            y = self.quota_case(g, x, y, w, self.t(key + "seconde"), q["seconde"] / 1000)
        y = g.wrap(self.t(key + "scuola", q["alunni"], v["classi"]), x, y + 1, w, INK)
        if v["pluriclassi"]:
            y = g.wrap(self.t(key + ("pluriclasse" if v["pluriclassi"] == 1 else "pluriclassi"), v["pluriclassi"]), x, y, w, GOLD)
        if v["medici"] >= v["medici_dovuti"]:
            y = g.wrap(self.t(key + "medici", v["medici"]), x, y, w, INK)
        elif v["medici"]:
            y = g.wrap(self.t(key + "medici_pochi", v["medici"], v["medici_dovuti"]), x, y, w, GOLD)
        else:
            y = g.wrap(self.t(key + "medico_giorni", day(q["giorni"][0]), day(q["giorni"][1])), x, y, w, BAD)
        if "banca" in v:
            y = g.wrap(self.t(key + "banca", day(q["sportello"])), x, y, w, GOLD)
        if q["postaRidotta"]:
            y = g.wrap(self.t(key + "posta"), x, y, w, GOLD)
        return g.wrap(self.t(key + "farmacia", q["farmacia"]), x, y, w, SOFT) + 2

    def euro(self, g, x, y, w, name):
        """The houses for one euro: ProvinciaApp.euro."""
        key = "trapani_mafia.euro."
        y = g.wrap(self.t(key + "titolo"), x, y + 2, w, HEAD, True)
        y = g.wrap(self.t(key + "riaperte", 2), x, y, w, GOOD)
        for h in self.d["euro"][name]:
            start, ix, wide = y, x + 7, w - 7
            free = h["fase"] == "libera"
            y = g.wrap(self.t(key + "voce", h["via"], h["metri"]), ix, y, wide, INK, True)
            stage = self.t(key + "fase." + h["fase"], "500,00 €")
            if free:
                y = g.wrap(stage, ix, y, wide, GOLD)
            elif h["mia"]:
                y = g.wrap(self.t(key + "tua"), ix, y, wide, GOOD, True)
                y = g.wrap(self.t(key + "in_corso", stage, self.giorni(h["giorni"])), ix, y, wide, SOFT)
                for k in range(1, 6):
                    px = ix + (k - 1) * (wide // 5)
                    g.fill(px, y + 1, px + wide // 5 - 2, y + 5, GOOD if k < h["ordine"] else 0xFFC08A2E if k == h["ordine"] else 0xFFD6DCE2)
                y += 8
                y = g.wrap(self.t(key + "scade", self.giorni(h["scade"])), ix, y, wide, GREY)
            else:
                y = g.wrap(self.t(key + "di", self.t("trapani_mafia.rinascita.chi." + h["nome"])) + ": " + stage, ix, y, wide, SOFT)
            at = ix
            for words, colour in [("portami", LINK)] + ([("prendi", GOOD)] if free and h["via"] == self.d["euro"][name][1]["via"] else []) + ([("rinuncia", 0xFF9A7B73)] if h["mia"] else []):
                text = self.t(key + words)
                g.fill(at, y, at + g.width(text) + 8, y + 13, colour)
                g.text(text, at + 4, y + 3, 0xFFFFFFFF)
                at += g.width(text) + 12
            y += 15
            g.fill(x, start + 1, x + 3, y - 3, GOOD if h["mia"] else 0xFFE0B040 if free else 0xFFB9C0C6)
            y += 2
        return g.wrap(self.t(key + "regola"), x, y, w, GREY, italic=True) + 3

    def si_svuota(self, g, x, y, w):
        """The map by how many leave, and who loses and who gains: ProvinciaApp.leaving."""
        y = self.tabs(g, x, y, w, 0)
        mh = w * PH // PW
        g.paste(self.map.draw("SPOPOLAMENTO"), x, y, w, mh)
        y += mh + 3
        g.fill(x, y, x + w, y + 13, 0xFFE4E8EC)
        g.text(self.t("tema", self.t("problema.spopolamento")), x + 4, y + 3, INK)
        g.text("›", x + w - 9, y + 3, HEAD)
        y += 16
        for i in range(int(w)):
            r = indice(15 + 70 * i / w)
            g.fill(x + i, y, x + i + 1, y + 4, 0xFF000000 | r[0] << 16 | r[1] << 8 | r[2])
        g.text(self.t("tema.male"), x, y + 6, GREY)
        g.text(self.t("tema.bene"), x + w - g.width(self.t("tema.bene")), y + 6, GREY)
        y = g.wrap(self.t("trapani_mafia.gente.classifica"), x, y + 18, w, HEAD, True)
        rows = sorted(((100 * v["abitanti"] / v["storia"][0] - 100, self.profiles[k]["nome"]) for k, v in self.s["demografia"]["paesi"].items()))
        for change, town in rows[:6] + [r for r in rows[-3:] if r[0] > 0]:
            middle, wide = x + w - 58, min(34, abs(change) * 1.9)
            while g.width(town) > w - 98:  # as the game cuts it
                town = town[:-1]
            g.text(town, x, y, INK)
            much = ("%+.1f%%" % change).replace(".", ",")
            g.text(much, x + w - g.width(much), y, BAD if change < 0 else GOOD)
            g.fill(middle - wide if change < 0 else middle - 34, y + 2, middle if change < 0 else middle - 34 + wide, y + 7, 0xFFC9705E if change < 0 else 0xFF6FAE86)
            y += 11
        y = g.wrap(self.t("ultime"), x, y + 4, w, HEAD, True)
        return self.news(g, x, y, w, None, 5)

    def paese(self, name):
        """The page of a comune as far as its people."""
        def page(g, x, y, w):
            p, now = self.profiles[name], self.s["paesi"][name]
            y = g.wrap(self.t("indietro"), x, y, w, LINK, underline=True) + 2
            y = g.wrap(p["nome"], x, y, w, INK, True)
            y = g.wrap(self.t("testata", self.migliaia(self.s["demografia"]["paesi"][name]["abitanti"]), "%.0f" % p["kmq"], p["quota"]), x, y, w, GOLD) + 2
            for n, q in enumerate(PROBLEMS):
                v = now["indici"][n]
                if p["problemi"][q.lower()] == 0 and v > 60:
                    continue
                g.text(self.t("problema." + q.lower()), x, y, INK)
                g.fill(x + w - 72, y + 2, x + w, y + 7, 0xFFD6DCE2)
                r = indice(v)
                g.fill(x + w - 72, y + 2, x + w - 72 + 72 * v / 100, y + 7, 0xFF000000 | r[0] << 16 | r[1] << 8 | r[2])
                y += 11
            y = self.gente(g, x, y, w, name)
            if name in self.d.get("euro", {}):
                y = self.euro(g, x, y, w, name)
            y = g.wrap(self.t("oggi_qui"), x, y + 2, w, HEAD, True)
            return self.news(g, x, y, w, name, 4)
        return page

    def tabs(self, g, x, y, w, on):
        at = x
        for n, p in enumerate(("mappa", "strade", "orari", "agenda", "giornali", "consorzio", "comuni")):
            wide = g.width(self.t("pagina." + p)) + 7
            if at > x and at + wide > x + w:
                at, y = x, y + 15
            g.fill(at, y, at + wide, y + 13, HEAD if n == on else 0xFFD6DCE2)
            g.text(self.t("pagina." + p), at + 4, y + 3, 0xFFFFFFFF if n == on else INK)
            at += wide + 2
        return y + 17

    @staticmethod
    def durata(m):
        return "%d min" % m if m < 100 else "%d h %02d" % (m // 60, m % 60)

    def giorni(self, n):
        return self.t("giorno_uno") if int(n) == 1 else self.t("giorni", n)

    def volte(self, n):
        return self.t("volta_una") if n == 1 else self.t("volte", n)

    def news(self, g, x, y, w, comune, most):
        n = 0
        for f in self.s["fatti"]:
            if comune and f["comune"] != comune:
                continue
            ago = self.s["giorno"] - f["giorno"]
            when = self.t("oggi") if ago <= 0 else self.t("ieri") if ago == 1 else self.t("giorni_fa", ago)
            y = g.wrap([(when + " ", True), (self.fatto(f), False)], x, y, w, INK) + 2
            n += 1
            if n == most:
                break
        return y if n else g.wrap(self.t("niente"), x, y, w, GREY)

    def mappa(self, g, x, y, w):
        y = self.tabs(g, x, y, w, 0)
        mh = w * PH // PW
        g.paste(self.map.draw(), x, y, w, mh)
        px, py = self.map.at(1200, 300)
        g.fill(x + px * w / PW - 2, y + py * w / PW - 2, x + px * w / PW + 3, y + py * w / PW + 3, 0xFFFFFFFF)
        g.fill(x + px * w / PW - 1, y + py * w / PW - 1, x + px * w / PW + 2, y + py * w / PW + 2, 0xFF1E6FD0)
        y += mh + 3
        g.fill(x, y, x + w, y + 13, 0xFFE4E8EC)
        g.text(self.t("tema", self.t("tema.zone")), x + 4, y + 3, INK)
        g.text("›", x + w - 9, y + 3, HEAD)
        y += 16
        q = self.d["tempo"]
        rain = "asciutto" if q["pioggia"] == 0 else "pioggia" if q["pioggia"] < 10 else "pioggia_forte" if q["pioggia"] < 30 else "temporale"
        y = g.wrap(self.t("meteo", self.t("tempo", self.t("vento." + q["vento"].lower()), self.t("cielo." + rain), q["massima"])), x, y, w, SOFT) + 3
        y = g.wrap(self.t("ultime"), x, y, w, HEAD, True)
        return self.news(g, x, y, w, None, 6)

    def strade(self, g, x, y, w):
        y = self.tabs(g, x, y, w, 1)
        y = g.wrap(self.t("strade.titolo"), x, y, w, HEAD, True)
        for c in self.s["chiusure"]:
            q = self.d["tratte"][c["tratta"]]
            g.fill(x, y + 1, x + 3, y + 28, 0xFFC02B22 if c["chiusa"] else 0xFFF2B21B)
            y = g.wrap(self.tratta(q["strada"], q["da"], q["a"]), x + 7, y, w - 7, INK, True)
            y = g.wrap(self.t("strade.chiusa" if c["chiusa"] else "strade.alternata", self.t("causa." + c["causa"].lower()), self.profiles[q["comune"]]["nome"]), x + 7, y, w - 7, BAD if c["chiusa"] else GOLD)
            y = g.wrap(self.t("strade.fine_rinviata" if c["rinvii"] else "strade.fine", self.giorni(max(1, c["previsto"] - self.s["giorno"])), self.volte(c["rinvii"])), x + 7, y, w - 7, GREY) + 3
        y = g.wrap(self.t("strade.ritardi"), x, y + 2, w, HEAD, True)
        late = [(k, v) for k, v in self.d["ritardi"].items() if v["minuti"] >= 2]
        for k, v in late:
            y = g.wrap(self.t("strade.ritardo", self.profiles[k]["nome"], v["minuti"], v["colpa"]), x, y, w, INK)
        if not late:
            y = g.wrap(self.t("strade.nessun_ritardo"), x, y, w, GOOD)
        y = g.wrap(self.t("strade.peggiori"), x, y + 3, w, HEAD, True)
        for k, v in sorted(self.s["fondo"].items(), key=lambda e: e[1])[:4]:
            q = self.d["tratte"][k]
            y = g.wrap(self.t("strade.fondo", self.tratta(q["strada"], q["da"], q["a"]), v), x, y, w, INK)
        return g.wrap(self.t("strade.nota"), x, y + 3, w, GREY, italic=True)

    def orari(self, g, x, y, w, now=13 * 60 + 5, line="C5"):
        ora = lambda t: "%d:%02d" % (t // 60, t % 60)  # noqa: E731
        y = self.tabs(g, x, y, w, 2)
        y = g.wrap(self.t("orari.corriere", "Autolinee Poiana"), x, y, w, HEAD, True)
        milo = self.s["milo"]
        for l in self.d["corriere"]:
            instead = l["codice"].startswith("S")
            if instead and milo["stato"] == "APERTA":
                continue
            g.fill(x, y, x + 19, y + 10, 0xFFC08A2E if instead else 0xFF2F6B4F)
            g.centered(l["codice"], x + 10, y + 1, 0xFFFFFFFF)
            g.text(l["capolinea"], x + 23, y + 1, INK)
            y += 11
            left = [ora(t) for t in l["partenze"] if t >= now][:4]
            y = g.wrap("  ".join(left) if left else self.t("orari.finite"), x + 23, y, w - 23, SOFT if left else GREY)
            if l["codice"] == line:
                for q in l["tappe"]:
                    late = self.d["ritardi"][q["comune"]]["minuti"]
                    y = g.wrap(self.t("orari.tappa", self.profiles[q["comune"]]["nome"], self.durata(q["minuti"] + late), ("%.2f €" % (q["prezzo"] / 100)).replace(".", ",")), x + 23, y, w - 23, BAD if late >= 2 else INK)
            y += 2
        y = g.wrap(self.t("orari.treni"), x, y + 2, w, HEAD, True)
        y = g.wrap(self.t("orari.marsala", "  ".join(self.d["treni"])), x, y, w, INK)
        done = int(milo["fatto"] / 10)
        y = g.wrap(self.t("orari.milo." + milo["stato"].lower(), done, self.giorni(max(1, milo["apertura"] - self.s["giorno"]))), x, y, w, GOOD if milo["stato"] == "APERTA" else GOLD)
        if milo["stato"] == "LAVORI":
            g.fill(x, y + 1, x + w, y + 5, 0xFFD6DCE2)
            g.fill(x, y + 1, x + w * milo["fatto"] / 1000, y + 5, 0xFFC08A2E)
            y += 8
        y = g.wrap(self.t("orari.mare"), x, y + 3, w, HEAD, True)
        for c in self.d["mare"]:
            colour = {"parte": GOOD, "mare_grosso": BAD}.get(c["esito"], GREY)
            g.fill(x, y + 2, x + 5, y + 7, colour)
            y = g.wrap(self.t("orari.rotta", self.profiles[c["porto"]]["nome"], self.profiles[c["meta"]]["nome"], self.t("orari.mezzo." + c["mezzo"]), self.durata(c["minuti"])), x + 9, y, w - 9, INK)
            y = g.wrap(self.t("orari.esito." + c["esito"]), x + 9, y, w - 9, colour) + 1
        for k in ("favignana", "pantelleria"):
            left = self.s["scorte"].get(k, 6)
            y = g.wrap(self.t("orari.scorte_piene" if left >= 5 else "orari.scorte" if left else "orari.scorte_finite", self.profiles[k]["nome"], self.giorni(max(1, left))), x, y, w, GREY if left >= 5 else BAD)
        return g.wrap(self.t("orari.nota"), x, y + 3, w, GREY, italic=True)

    def agenda(self, g, x, y, w):
        y = self.tabs(g, x, y, w, 3)
        y = g.wrap(self.t("agenda.titolo"), x, y, w, HEAD, True)
        day = None
        for v in self.d["agenda"]:
            if v["giorno"] != day:
                day = v["giorno"]
                left = day - self.s["giorno"]
                when = self.t("giorno.%d" % (day % 7))
                when = self.t("agenda.oggi", when) if left == 0 else self.t("agenda.domani", when) if left == 1 else self.t("agenda.tra", when, left)
                y += 3
                g.fill(x, y + 9, x + w, y + 10, 0xFFD6DCE2)
                y = g.wrap(when, x, y, w, GOOD if left == 0 else GOLD, True) + 1
            g.fill(x, y + 2, x + 4, y + 6, 0xFF000000 | ZONES[self.profiles[v["comune"]]["zona"]])
            y = g.wrap(self.t("agenda." + v["tipo"], self.profiles[v["comune"]]["nome"], *v["dati"]), x + 8, y, w - 8, INK) + 1
        return y

    def consorzio(self, g, x, y, w):
        y = self.tabs(g, x, y, w, 5)
        d = self.s["consorzio"]
        y = g.wrap(self.t("consorzio.titolo"), x, y, w, HEAD, True)
        a = self.d["comuni"][d["presidente"]]["sindaco"]
        y = g.wrap(self.t("consorzio.presidente." + ("f" if a["donna"] else "m"), a["nome"] + " " + a["cognome"], self.profiles[d["presidente"]]["nome"], self.quota(d["voti"])), x, y, w, INK) + 2
        cx, cy, n = x + w // 2, y + 48, 0
        colours = (0xFF2F6FA8, 0xFFB0763A, 0xFF5B8C4A)
        for l, many in enumerate(d["seggi"]):
            for _ in range(many):
                q = math.pi * (1 - (n + 0.5) / 12)
                sx, sy = cx + round(math.cos(q) * 58), cy - round(math.sin(q) * 42)
                g.fill(sx - 5, sy - 4, sx + 5, sy + 5, colours[l])
                g.fill(sx - 4, sy - 5, sx + 4, sy + 6, colours[l])
                n += 1
        g.centered(self.t("consorzio.seggi", 12), cx, cy - 10, GREY)
        y = cy + 10
        for l, name in enumerate(("Costa e Isole", "Colline e Valli", "Strade Comuni")):
            g.fill(x, y + 1, x + 7, y + 8, colours[l])
            g.text("%s: %d" % (name, d["seggi"][l]), x + 11, y, INK)
            y += 11
        y = g.wrap(self.t("consorzio.casse"), x, y + 3, w, HEAD, True)
        for l, v in enumerate(("strade", "scuole", "ambiente")):
            text = self.soldi(d["casse"][l])
            g.text(self.t("consorzio.voce." + v), x, y, INK)
            g.text(text, x + w - g.width(text), y, GREY)
            g.fill(x, y + 10, x + w, y + 13, 0xFFD6DCE2)
            g.fill(x, y + 10, x + w * min(1, d["casse"][l] / 6000), y + 13, HEAD)
            y += 17
        y = g.wrap(self.t("consorzio.delibere"), x, y, w, HEAD, True)
        for q in d["delibere"][:4]:
            y = g.wrap(self.opera(q["voce"].lower(), q["oggetto"], q["comune"]), x, y, w, INK)
            y = g.wrap(self.t("consorzio.passa" if q["passa"] else "consorzio.respinta", self.soldi(q["costo"]), q["si"], q["no"], q["assenti"], self.quota(q["popolazione"])), x, y, w, GOOD if q["passa"] else BAD) + 3
        y = g.wrap(self.t("consorzio.prossima", self.giorni(self.d["prossimaConsorzio"] - self.s["giorno"])), x, y, w, GREY)
        return g.wrap(self.t("consorzio.nota"), x, y + 2, w, GREY, italic=True)

    def comune(self, name, council=False):
        def page(g, x, y, w):
            p, a, now = self.profiles[name], self.d["comuni"][name], self.s["paesi"][name]
            y = g.wrap(self.t("indietro"), x, y, w, LINK, underline=True) + 2
            y = g.wrap(p["nome"], x, y, w, INK, True)
            y = g.wrap(self.t("testata", "{:,}".format(p["abitanti"]).replace(",", "."), "%.0f" % p["kmq"], p["quota"]), x, y, w, GOLD)
            until = (p["patrono"]["ciclo"] - self.s["giorno"]) % 28
            date = self.t("data", p["patrono"]["giorno"], self.t("mese.%d" % p["patrono"]["mese"]))
            y = g.wrap(self.t("patrono_oggi" if until == 0 else "patrono", p["patrono"]["nome"], date, self.giorni(until)), x, y, w, GOOD if until == 0 else SOFT) + 2
            for n, q in enumerate(PROBLEMS):
                v = now["indici"][n]
                if p["problemi"][q.lower()] == 0 and v > 60:
                    continue
                g.text(self.t("problema." + q.lower()), x, y, INK)
                g.fill(x + w - 72, y + 2, x + w, y + 7, 0xFFD6DCE2)
                r = indice(v)
                g.fill(x + w - 72, y + 2, x + w - 72 + 72 * v / 100, y + 7, 0xFF000000 | r[0] << 16 | r[1] << 8 | r[2])
                y += 11
            if a.get("guaio"):
                y = g.wrap(self.t("guaio." + a["guaio"].lower()), x, y, w, BAD, True)
            m = a["sindaco"]
            sex = "f" if m["donna"] else "m"
            y = g.wrap(self.t("sindaco." + sex, m["nome"] + " " + m["cognome"], m["eta"]), x, y + 2, w, HEAD, True)
            y = g.wrap(self.t("trapani_mafia.sindaco.stile." + a["stile"].lower() + "." + sex), x, y, w, INK)
            y = g.wrap(self.t("sindaco.lista", a["liste"][a["lista"]]["nome"], sum(q["lista"] == a["lista"] for q in a["consiglio"]), len(a["consiglio"]), round(now["consenso"])), x, y, w, GREY)
            left = a["prossima"] - self.s["giorno"]
            if a["candidati"] and left <= 7:
                y = g.wrap(self.t("voto.campagna", self.giorni(left)), x, y, w, GOLD, True)
                for q in a["candidati"]:
                    who = q["persona"]
                    g.fill(x, y + 1, x + 4, y + 8, a["liste"][q["lista"]]["colore"] & 0xFFFFFFFF)
                    y = g.wrap(self.t("voto.uscente" if q["uscente"] else "voto.candidato", who["nome"] + " " + who["cognome"], a["liste"][q["lista"]]["nome"]), x + 8, y, w - 8, INK)
                    y = g.wrap(self.t("trapani_mafia.elezioni.slogan.%s.%d" % (q["programma"][0].lower(), who["eta"] % 3)), x + 8, y, w - 8, SOFT, italic=True)
            y = g.wrap(self.t("consiglio.chiudi" if council else "consiglio.apri"), x, y, w, LINK, underline=True)
            if council:
                y += 2
                for q in a["giunta"]:
                    who = q["persona"]
                    y = g.wrap(who["nome"] + " " + who["cognome"] + ": " + ", ".join(self.t("trapani_mafia.delega." + v.lower()) for v in q["deleghe"]), x, y, w, INK)
                size = min(9, w // len(a["consiglio"]))
                y += 3
                for n, q in enumerate(a["consiglio"]):
                    g.fill(x + n * size, y, x + n * size + size - 1, y + 8, a["liste"][q["lista"]]["colore"] & 0xFFFFFFFF)
                y += 11
                for l, party in enumerate(a["liste"]):
                    who = [q["persona"]["nome"] + " " + q["persona"]["cognome"] + (" (presiede il consiglio)" if q["presidente"] else "") for q in a["consiglio"] if q["lista"] == l]
                    if who:
                        g.fill(x, y + 1, x + 5, y + 8, party["colore"] & 0xFFFFFFFF)
                        y = g.wrap([(party["nome"] + ": ", True), (", ".join(who), False)], x + 8, y, w - 8, INK) + 1
                y = g.wrap(self.t("consiglio.nota"), x, y + 1, w, GREY, italic=True)
            y = g.wrap(self.t("oggi_qui"), x, y + 2, w, HEAD, True)
            return self.news(g, x, y, w, name, 3)
        return page


def main():
    os.makedirs(OUT, exist_ok=True)
    with open(STATE, encoding="utf-8") as f:
        data = json.load(f)
    app = App(data)
    busy = [k for k, v in data["comuni"].items() if v["candidati"]]
    town = sys.argv[1] if len(sys.argv) > 1 else max(busy, key=lambda k: app.profiles[k]["abitanti"]) if busy else "salemi"
    pages = [(app.mappa, False), (app.strade, False), (app.consorzio, False), (app.comune(town, True), True)]
    phones = []
    for draw, long in pages:
        p = Telefono(app.lang["trapani_mafia.phone.app.provincia"], HEAD, lungo=True)
        p.pagina(draw)
        phones.append(p)
    more = []
    for draw in (app.mappa, app.orari, app.agenda):
        p = Telefono(app.lang["trapani_mafia.phone.app.provincia"], HEAD, lungo=True, ora="13:05")
        p.pagina(draw)
        more.append(p)
    affianca(os.path.join(OUT, "telefono-orari.png"), more, "Le pagine Orari e Agenda dell'app Provincia, disegnate fuori dal gioco con gli stessi dati e le stesse misure: non sono schermate.")
    affianca(os.path.join(OUT, "telefono.png"), phones, "L'app Provincia disegnata fuori dal gioco con gli stessi dati e le stesse misure: non è una schermata. Le pagine lunghe sono mostrate per intero.")
    people = []
    for draw in (app.si_svuota, app.paese("salemi"), app.paese("vita"), app.paese("san_vito_lo_capo")):
        p = Telefono(app.lang["trapani_mafia.phone.app.provincia"], HEAD, lungo=True, ora="11:20")
        p.pagina(draw)
        people.append(p)
    affianca(os.path.join(OUT, "telefono-gente.png"), people, "Chi si svuota e chi cresce, e chi ci vive: pagine dell'app Provincia disegnate fuori dal gioco con gli stessi dati e le stesse misure, non sono schermate.")
    carta(data, app.lang)


if __name__ == "__main__":
    main()
