#!/usr/bin/env python3
"""
The profiles of the twenty-five comuni of the Libero Consorzio of Trapani (phase 20 [PV-1]), one file each in the data of the core: who lives there, where, the
patron saint and the day of the cycle its feast falls on, the trades, how heavy the real problems are, how one gets there. Whatever is about a town in the game reads
these files, so that no town has rules of its own in the code.

People: ISTAT, estimate at the 1st of January 2026, and km2, as tuttitalia.it gives them; ISTAT codes from comuni-italiani.it, the same as in OpenStreetMap;
heights, patrons, trades from the studies (docs/studi/PROVINCIA_AGRO_ERICINO.md, PROVINCIA_SUD_OVEST.md, PROVINCIA_EST_BELICE.md), that have their sources. The
weights of the problems (0 none, 3 heavy) are choices of the game made on what the studies tell, not measures.

    python -P -E tools/gen_comuni.py
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "core", "main", "resources", "data", "trapani_mafia", "comuni")
AE, SO, EB = "docs/studi/PROVINCIA_AGRO_ERICINO.md", "docs/studi/PROVINCIA_SUD_OVEST.md", "docs/studi/PROVINCIA_EST_BELICE.md"
LISTS = ["https://www.tuttitalia.it/sicilia/provincia-di-trapani/54-comuni/popolazione/", "https://www.comuni-italiani.it/081/index.html"]

# id, name, ISTAT, the people (one, many), inhabitants, km2, height, size of the area, coast, island,
# patron (name, day, month, day of the cycle[, note]), style, trades, problems (water, fire, roads, people leaving, crowds in summer), how one goes (means, minutes), study
TOWNS = [
    ("trapani", "Trapani", "081021", "trapanese", "trapanesi", 54636, 180.61, 3, "citta", True, False, ("Sant'Alberto", 7, 8, 16), "falce", ["sale", "pesce", "turismo", "vino"], (2, 1, 2, 1, 2), ("", 0),
     "docs/studi/TRAPANI.md"),
    ("erice", "Erice", "081008", "ericino", "ericini", 25573, 47.33, 751, "B", True, False, ("Madonna di Custonaci", 26, 8, 18, "l'ultimo mercoledì di agosto"), "pietra_e_nebbia", ["turismo", "ceramica", "vino"],
     (2, 2, 1, 1, 2), ("cableway", 10), AE),
    ("valderice", "Valderice", "081022", "valdericino", "valdericini", 11239, 52.96, 240, "B", True, False, ("Cristo Re", 22, 11, 24, "l'ultima domenica dell'anno liturgico"), "pendio", ["marmo", "olio", "vino", "pesce"],
     (2, 2, 1, 0, 1), ("bus", 25), AE),
    ("paceco", "Paceco", "081013", "pacecoto", "pacecoti", 10544, 58.0, 36, "B", True, False, ("Santa Caterina d'Alessandria", 25, 11, 25), "baglio_e_pianura", ["aglio", "melone", "sale", "olio", "vino"], (2, 1, 1, 0, 0), ("train", 7), AE),
    ("misiliscemi", "Misiliscemi", "081025", "misilese", "misilesi", 8446, 92.53, 23, "C", True, False, ("San Giuseppe", 19, 3, 3), "baglio_e_pianura", ["sale", "olio", "vino", "ortaggi"], (3, 1, 2, 0, 1), ("bus", 25), AE),
    ("custonaci", "Custonaci", "081007", "custonacese", "custonacesi", 5234, 69.91, 186, "C", True, False, ("Madonna di Custonaci", 26, 8, 18, "l'ultimo mercoledì di agosto"), "marmo_bianco", ["marmo", "turismo", "olio"],
     (2, 3, 1, 1, 2), ("bus", 50), AE),
    ("buseto_palizzolo", "Buseto Palizzolo", "081002", "busetano", "busetani", 2727, 72.81, 249, "C", False, False, ("Madonna del Carmelo", 16, 7, 14), "bagli_sparsi", ["olio", "vino", "formaggio"], (2, 3, 2, 2, 0), ("bus", 40), AE),
    ("san_vito_lo_capo", "San Vito Lo Capo", "081020", "sanvitese", "sanvitesi", 4865, 60.13, 6, "B", True, False, ("San Vito", 15, 6, 12), "bianco_sul_mare", ["turismo", "olio", "pesce"], (2, 3, 1, 0, 3), ("bus", 85), AE),
    ("favignana", "Favignana", "081009", "favignanese", "favignanesi", 4540, 38.35, 6, "B", True, True, ("Santissimo Crocifisso", 14, 9, 19), "tufo_e_mare", ["turismo", "pesce", "vino"], (3, 1, 0, 1, 3), ("hydrofoil", 35), AE),
    ("marsala", "Marsala", "081011", "marsalese", "marsalesi", 79521, 243.51, 3, "A", True, False, ("Madonna della Cava", 19, 1, 0), "barocco_chiaro", ["vino", "sale", "ortaggi", "turismo"], (2, 1, 2, 0, 2), ("train", 35), SO),
    ("petrosino", "Petrosino", "081024", "petrosileno", "petrosileni", 7883, 45.28, 16, "C", True, False, ("Madonna delle Grazie", 31, 5, 12), "baglio_e_pianura", ["ortaggi", "vino", "formaggio"], (2, 1, 1, 0, 1), ("train", 49), SO),
    ("mazara_del_vallo", "Mazara del Vallo", "081012", "mazarese", "mazaresi", 50070, 274.76, 8, "A", True, False, ("San Vito", 15, 6, 12), "porto_canale_e_kasbah", ["pesce", "vino", "olio", "agrumi"], (2, 1, 1, 1, 1), ("train", 60), SO),
    ("campobello_di_mazara", "Campobello di Mazara", "081004", "campobellese", "campobellesi", 11121, 65.83, 110, "B", True, False, ("San Vito", 15, 6, 12), "corso_dritto", ["olio", "pesce", "turismo"], (2, 1, 1, 1, 2), ("train", 74), SO),
    ("castelvetrano", "Castelvetrano", "081006", "castelvetranese", "castelvetranesi", 29357, 207.7, 190, "A", True, False, ("San Giovanni Battista", 24, 6, 13), "piazze_e_templi", ["olio", "vino", "grano", "turismo"], (2, 1, 2, 2, 2), ("train", 90), SO),
    ("pantelleria", "Pantelleria", "081014", "pantesco", "panteschi", 7150, 84.25, 9, "B", True, True, ("San Fortunato", 16, 10, 21), "dammusi_neri", ["vino", "capperi", "turismo"], (2, 2, 1, 1, 2), ("ferry", 450), SO),
    ("alcamo", "Alcamo", "081001", "alcamese", "alcamesi", 44661, 130.89, 256, "A", True, False, ("Madonna dei Miracoli", 21, 6, 13), "castello_e_corso", ["vino", "olio", "melone", "marmo", "grano"], (2, 2, 2, 1, 1), ("bus", 55), EB),
    ("castellammare_del_golfo", "Castellammare del Golfo", "081005", "castellammarese", "castellammaresi", 14635, 127.35, 26, "B", True, False, ("Madonna del Soccorso", 21, 8, 15), "castello_sul_mare", ["turismo", "pesce", "vino"],
     (2, 3, 1, 0, 3), ("bus", 56), EB),
    ("calatafimi_segesta", "Calatafimi-Segesta", "081003", "calatafimese", "calatafimesi", 5955, 154.86, 338, "C", False, False, ("Santissimo Crocifisso", 3, 5, 11), "borgo_di_collina", ["vino", "olio", "agrumi", "turismo"], (2, 2, 2, 2, 1), ("bus", 43), EB),
    ("vita", "Vita", "081023", "vitese", "vitesi", 1710, 9.1, 480, "C", False, False, ("San Vito", 15, 6, 12), "borgo_di_collina", ["vino", "olio"], (2, 1, 2, 3, 0), ("bus", 43), EB),
    ("salemi", "Salemi", "081018", "salemitano", "salemitani", 9719, 182.42, 446, "B", False, False, ("San Nicola di Bari", 6, 12, 25), "castello_in_collina", ["vino", "grano", "olio", "agrumi"], (2, 2, 2, 2, 1), ("bus", 50), EB),
    ("gibellina", "Gibellina", "081010", "gibellinese", "gibellinesi", 3636, 46.57, 233, "B", False, False, ("San Rocco", 16, 8, 17), "citta_d_arte", ["melone", "grano", "vino", "formaggio"], (2, 1, 1, 2, 1), ("bus", 59), EB),
    ("santa_ninfa", "Santa Ninfa", "081019", "santaninfese", "santaninfesi", 4713, 62.98, 475, "B", False, False, ("Santa Ninfa", 12, 11, 24), "pianta_radiale", ["olio", "vino"], (2, 2, 1, 2, 0), ("bus", 66), EB),
    ("partanna", "Partanna", "081015", "partannese", "partannesi", 9835, 82.73, 424, "B", False, False, ("San Vito", 15, 6, 12), "castello_e_camarro", ["olio", "formaggio", "ortaggi"], (2, 1, 1, 2, 0), ("bus", 75), EB),
    ("poggioreale", "Poggioreale", "081016", "poggiorealese", "poggiorealesi", 1272, 37.46, 189, "C", False, False, ("Sant'Antonio di Padova", 13, 6, 12), "paese_ricostruito", ["formaggio", "melone", "olio", "grano"], (2, 1, 3, 3, 0), ("bus", 75), EB),
    ("salaparuta", "Salaparuta", "081017", "salaparutano", "salaparutani", 1560, 41.42, 171, "C", False, False, ("San Giuseppe", 19, 3, 3), "paese_ricostruito", ["vino", "olio", "grano"], (2, 1, 2, 3, 0), ("bus", 79), EB),
]
# the zones of the local papers and of the assembly of the Consorzio
ZONES = {"citta": ["trapani"], "costa_nord": ["erice", "valderice", "paceco", "misiliscemi", "custonaci", "buseto_palizzolo", "san_vito_lo_capo"], "golfo": ["alcamo", "castellammare_del_golfo", "calatafimi_segesta"],
         "belice": ["vita", "salemi", "gibellina", "santa_ninfa", "partanna", "poggioreale", "salaparuta"], "mazarese": ["mazara_del_vallo", "campobello_di_mazara", "castelvetrano"], "marsalese": ["marsala", "petrosino"],
         "isole": ["favignana", "pantelleria"]}
# how far from the town hall the old houses go, in metres (0: the town was built again after the war or the earthquake), and whether they are of the Middle Ages
OLD = {"marsala": (430, False), "mazara_del_vallo": (430, True), "alcamo": (470, True), "castelvetrano": (420, False), "castellammare_del_golfo": (300, False), "salemi": (330, True), "san_vito_lo_capo": (190, False), "favignana": (260, False),
       "pantelleria": (170, False), "calatafimi_segesta": (300, True), "partanna": (330, True), "santa_ninfa": (230, False), "vita": (170, False), "custonaci": (190, False), "buseto_palizzolo": (130, False), "campobello_di_mazara": (330, False),
       "erice": (0, True), "valderice": (150, False), "paceco": (260, False), "petrosino": (0, False), "misiliscemi": (0, False), "gibellina": (0, False), "poggioreale": (0, False), "salaparuta": (0, False), "trapani": (0, False)}
PROBLEMS = ("acqua", "incendi", "strade", "spopolamento", "turismo")


def main():
    os.makedirs(OUT, exist_ok=True)
    zone = {c: z for z, cs in ZONES.items() for c in cs}
    for (key, name, istat, one, many, people, km2, height, size, coast, island, patron, style, trades, weights, trip, study) in TOWNS:
        saint = {"nome": patron[0], "giorno": patron[1], "mese": patron[2], "ciclo": patron[3]}
        if len(patron) > 4:
            saint["nota"] = patron[4]
        data = {"id": key, "nome": name, "istat": istat, "abitante": [one, many], "abitanti": people, "kmq": km2, "quota": height, "taglia": size, "zona": zone[key], "costa": coast, "isola": island, "patrono": saint, "stile": style, "centro_antico": {"raggio": OLD[key][0], "medievale": OLD[key][1]},
                "filiere": trades, "problemi": dict(zip(PROBLEMS, weights)), "viaggio": {"mezzo": trip[0], "minuti": trip[1]}, "fonti": [study] + LISTS}
        with open(os.path.join(OUT, key + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=1)
            f.write("\n")
    print(len(TOWNS), "comuni,", sum(t[5] for t in TOWNS), "abitanti")


if __name__ == "__main__":
    main()
