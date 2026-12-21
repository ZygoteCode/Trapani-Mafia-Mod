#!/usr/bin/env python3
"""
The coaches between Trapani and the towns of the province (phase 20 [PV-6]). One table here makes the two files the game reads:

    data/trapani_mafia/comuni/corriere.json    the lines: the towns they touch and in how many minutes, the departures, the price
    city-data/atm/corriere.json                the same lines as rounds inside the city, for ./gradlew importBus: from the Terminal to the edge of the map and back

The firm is invented, «Autolinee Poiana» (no such firm was found on the web in December 2026), and so are the times: they follow what the studies say of the real
ones (three to six runs on working days, few on Sundays, some that skip the middle of the day in summer) without copying any. The minutes from town to town come from
the network of the roads (provincia.json) at the speeds of Mappa.java, a tenth more for the coach and two minutes a stop.

    python -P -E tools/gen_orari_corriere.py && ./gradlew importBus
"""
import heapq
import json
import math
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "src", "features", "core", "main", "resources", "data", "trapani_mafia", "comuni")
CITY = os.path.join(ROOT, "city-data", "atm", "corriere.json")
SPEED = {"motorway": 90, "trunk": 75, "primary": 48, "secondary": 45, "tertiary": 42}
FIRM = "Autolinee Poiana"

# how one leaves the city: the streets there and back, and in how many minutes one is at the edge of the map
START = ["@1200,478", "Via Ilio", "Via Ammiraglio Staiti"]
CENTRE = ["Via Trenta Gennaio", "Viale Regina Margherita", "Via Giovanbattista Fardella"]
WAYS = {
    "nord_est": (CENTRE + ["Via Argenteria", "Strada statale di Castellammare del Golfo", "Via Vespri", "@10950,-2745"], 24),
    "erice": (CENTRE + ["Via Argenteria", "Strada Provinciale 3 Ericina", "@6600,-1660"], 22),
    "autostrada": (["Via Virgilio", "Via Libica", "Scorrimento Villa Rosina", "Autostrada Alcamo-Trapani", "@11300,6560"], 22),
    "sud": (CENTRE + ["Via Marsala", "@3549,6797"], 17),
    # by the square of the railway station, for who has the ticket of the train
    "stazione": (["Via Trenta Gennaio", "Viale Regina Margherita", "Piazza Umberto I", "Via Giovanbattista Fardella", "Scorrimento Villa Rosina", "Autostrada Alcamo-Trapani", "@11300,6560"], 26),
}


def h(text):
    return [int(t.split(":")[0]) * 60 + int(t.split(":")[1]) for t in text.split()]


# code, where it ends, the towns in order, the way out, departures from the Terminal: working days in winter, in summer, Sundays and feasts
LINES = [
    ("C1", "San Vito Lo Capo", ["valderice", "custonaci", "san_vito_lo_capo"], "nord_est", h("6:35 9:00 12:20 14:10 17:30"), h("6:35 8:30 10:00 13:30 16:30 18:30"), h("8:30 17:30")),
    ("C2", "Buseto Palizzolo", ["valderice", "buseto_palizzolo"], "nord_est", h("6:30 12:35 14:16 17:50"), h("6:30 13:45 17:50"), h("9:05 18:05")),
    ("C3", "Castellammare", ["castellammare_del_golfo"], "autostrada", h("6:40 8:10 12:10 14:05 17:40 19:10"), h("6:40 8:10 9:50 14:05 17:40 19:40"), h("8:45 17:45 19:45")),
    ("C4", "Alcamo", ["calatafimi_segesta", "alcamo"], "autostrada", h("6:43 9:20 12:30 14:20 17:20 19:00"), h("6:43 9:20 14:20 17:20 19:00"), h("9:10 18:10")),
    ("C5", "Salemi", ["vita", "salemi"], "autostrada", h("6:46 9:40 14:00 17:45"), h("6:46 14:00 17:45"), h("9:30")),
    ("C6", "Partanna", ["santa_ninfa", "partanna"], "autostrada", h("6:25 12:40 14:25 18:00"), h("6:25 14:25 18:00"), h("18:20")),
    ("C7", "Poggioreale", ["gibellina", "salaparuta", "poggioreale"], "autostrada", h("6:20 14:30 17:55"), h("6:20 14:30"), []),
    ("C8", "Marsala", ["paceco", "misiliscemi", "marsala", "petrosino"], "sud", h("6:50 8:20 11:00 13:50 16:30 18:20"), h("6:50 8:20 14:10 18:20"), h("9:40 17:40")),
    ("C9", "Mazara", ["mazara_del_vallo", "campobello_di_mazara", "castelvetrano"], "sud", h("6:28 10:10 14:12 18:10"), h("6:28 14:12 18:10"), h("18:30")),
    # the coaches that stand in for the trains by Milo, shut since 2013 (phase 20 [PV-8])
    ("S1", "Palermo via Milo", ["calatafimi_segesta", "alcamo"], "stazione", h("5:40 7:55 12:25 15:35 18:45"), h("5:40 7:55 15:35 18:45"), h("8:00 18:30")),
    ("C10", "Erice vetta", ["erice"], "erice", h("7:10 10:20 13:40 17:10 19:30"), h("7:10 9:30 11:30 13:40 17:10 19:30 22:00"), h("10:00 15:00 18:40")),
]


def network():
    with open(os.path.join(DATA, "provincia.json"), encoding="utf-8") as f:
        o = json.load(f)
    nodes, near = o["nodi"], [[] for _ in range(len(o["nodi"]) // 2)]
    for a, b, kind, _, metres, _ in o["strade"]:
        near[a].append((b, metres / 1000 / SPEED[kind] * 60, metres))
        near[b].append((a, metres / 1000 / SPEED[kind] * 60, metres))
    centre = {c["istat"]: c["centro"] for c in o["comuni"]}

    def go(p, q):
        def node(x):
            return min((i for i in range(len(near)) if near[i]), key=lambda i: math.hypot(nodes[2 * i] - x[0], nodes[2 * i + 1] - x[1]))
        a, b = node(p), node(q)
        best, queue = {a: (0, 0)}, [(0, 0, a)]
        while queue:
            t, m, u = heapq.heappop(queue)
            if u == b:
                return t, m
            if t > best[u][0]:
                continue
            for v, dt, dm in near[u]:
                if v not in best or t + dt < best[v][0]:
                    best[v] = (t + dt, m + dm)
                    heapq.heappush(queue, (t + dt, m + dm, v))
        raise ValueError("no road")
    return centre, go


def main():
    centre, go = network()
    codes = {}
    for name in os.listdir(DATA):
        with open(os.path.join(DATA, name), encoding="utf-8") as f:
            p = json.load(f)
        if "istat" in p:
            codes[p["id"]] = p["istat"]
    lines, city = [], []
    for code, end, towns, way, winter, summer, sunday in LINES:
        at, minutes, metres, stops = codes["trapani"], 0, 0, []
        for t in towns:
            dt, dm = go(centre[at], centre[codes[t]])
            minutes, metres, at = minutes + dt * 1.1 + 2, metres + dm, codes[t]
            # fares by the kilometre, to the ten cents
            stops.append({"comune": t, "minuti": round(minutes), "km": round(metres / 1000), "prezzo": round((130 + metres / 1000 * 8.5) / 10) * 10})
        steps, edge = WAYS[way]
        lines.append({"codice": code, "capolinea": end, "tappe": stops, "giro": 2 * edge, "partenze": {"inverno": winter, "estate": summer, "festivo": sunday}})
        back = [s for s in reversed(steps) if not s.startswith("@")]
        times = {kind: {"andata": t, "ritorno": [v + edge for v in t]} for kind, t in (("feriale_inverno", winter), ("feriale_estate", summer), ("festivo", sunday)) if t}
        city.append({"linea": code, "capolinea": ["Trapani", end], "mezzo": "pullman", "solo_estate": False, "solo_inverno": False, "fonte": "corriera inventata dei paesi: tools/gen_orari_corriere.py",
                     "passi": START + steps + back + ["Via Ammiraglio Staiti", "Via Ilio", "@1200,478"], "orari": times})
        print(code, end, [(s["comune"], s["minuti"], s["km"], s["prezzo"]) for s in stops], len(winter), len(summer), len(sunday))
    with open(os.path.join(DATA, "corriere.json"), "w", encoding="utf-8", newline="\n") as f:
        f.write('{"_": "Le corriere dei paesi: compagnia, orari e prezzi inventati (tools/gen_orari_corriere.py). Minuti dalla mezzanotte; prezzi in centesimi; giro: i minuti dal Terminal al bordo della mappa e ritorno.",\n"azienda": "%s",\n"linee": [\n' % FIRM)
        f.write(",\n".join(json.dumps(x, ensure_ascii=False) for x in lines) + "\n]}\n")
    with open(CITY, "w", encoding="utf-8", newline="\n") as f:
        f.write('{"_": "Le corriere dei paesi dentro la citta\', per ./gradlew importBus. Scritto da tools/gen_orari_corriere.py: non modificare a mano.",\n"linee": [\n' + ",\n".join(json.dumps(x, ensure_ascii=False) for x in city) + "\n]}\n")


if __name__ == "__main__":
    main()
