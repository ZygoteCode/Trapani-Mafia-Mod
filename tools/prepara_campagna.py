#!/usr/bin/env python3
"""
The country of the province (phase 20 [PV-2]): the fields, the farms, the ruins, the dry-stone walls, the streams, the tanks, the trees, the wind turbines and the names
of the contrade, square by square, from the Carta Tecnica Regionale 1:10.000 of the Regione Siciliana, edition 2012-2013.

    python -P -E tools/prepara_campagna.py            city-data/ctr-10000/riquadri/r_<column>_<row>.json.gz

Source: SITR, "CTR ATA 2013 formato shapefile", https://www.sitr.regione.sicilia.it/download/download-carta-tecnica-regionale-10000/ata1213-shape/ (CC BY 4.0, written on that
page); the archives B, C, D, E, G, L in city-data/ctr-10000. RiquadriImporter reads what is written here. Coordinates in tenths of a block, x and z one after the other.
"""
import collections
import gzip
import json
import os
import re
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from scarica_altezze import DATA, ORIGIN_E, ORIGIN_N  # noqa: E402
from scarica_volumi_provincia import AROUND, SIDE, squares  # noqa: E402
from shapefile import Layer  # noqa: E402

SOURCE = os.path.join(DATA, "ctr-10000")
OUT = os.path.join(SOURCE, "riquadri")
FIELDS = {"G006": "vigneto", "G007": "oliveto", "G008": "frutteto", "G034": "agrumeto", "G009": "macchia", "G005": "orto", "G004": "giardino"}
WALLS = {"E004": "secco", "E001": "siepe", "E002": "recinto", "E003": "muro", "E005": "sostegno"}
TREES = {"G003": "", "G024": "quercus", "G022": "pinus", "G031": "eucalyptus"}
POINTS = {"D015": "pala_eolica", "D001": "traliccio", "D009": "sostegno", "C012": "pozzo", "C013": "sorgente", "B022": "croce", "C010": "abbeveratoio"}
# the words the names of the map are written small in, once the capitals are gone
SMALL = {"di", "del", "della", "delle", "dei", "degli", "dello", "da", "e", "a", "la", "le", "lo", "in", "al", "alla", "alle", "ai", "o"}
SHORT = {"c.da": "Contrada", "contrada": "Contrada", "c.zzo": "Cozzo", "c.": "Case", "m.te": "Monte", "p.gio": "Poggio", "pgio": "Poggio", "v.ne": "Vallone", "t.te": "Torrente", "f.na": "Fontana",
         "s.": "San", "s.ta": "Santa", "p.ta": "Punta", "mass.a": "Masseria", "b.glio": "Baglio", "abb.io": "Abbeveratoio"}


def name_of(words):
    """The words of a name of the map, as one would write them: "C.DA ZAFFARANA" is Contrada Zaffarana. None when it is not a name one can read."""
    text = " ".join(words).replace("`", "'")
    if "?" in text or "\ufffd" in text or not re.search("[A-Za-zÀ-ú]{3}", text) or re.search(r"\d", text) or len(text) > 34:
        return None
    out = []
    for w in text.split():
        low = w.lower()
        if low in SHORT:
            out.append(SHORT[low])
        elif re.match(r"c\.[a-z]{4}", low):
            out += ["Case", low[2:].capitalize()]
        elif low in SMALL and out:
            out.append(low)
        else:
            out.append("".join(p.capitalize() for p in re.split(r"(['\-(])", low)))
    # "Dell' Acqua", "D' Oro": the apostrophe holds on to what follows
    return re.sub(r"' ", "'", " ".join(out)).strip()


def names():
    """The names, put together from their words: each word has a place of its own on the map, a number that joins them and one that says which comes first."""
    layer = Layer(os.path.join(SOURCE, "L_Toponimi.zip"), "CTR_L_Toponimi_1_T")
    groups, alone = collections.defaultdict(list), []
    for (code, text, sheet, number, part, high), points in layer.inside(BOX, ("CODICE", "TESTO", "FOGLIO", "PROGRESSIV", "PARZIALE", "ALTEZ_SCAL")):
        if code in ("L001", "L002", "L003", "L006", "L007", "L008", "L009", "L010", "L011"):
            if int(part or 0) == 0:
                alone.append((sheet, int(number or 0), code, text, points[0][0], float(high or 2) * 10))
            else:
                groups[(code, sheet, number)].append((int(part), text, points[0][0]))
    # in some sheets every word is by itself: the next one goes on from where the last ends, or stands right under it
    alone.sort(key=lambda w: (w[0], w[1]))
    before = None
    for w in alone:
        sheet, number, code, text, at, high = w
        if before is not None and before[0] == sheet and before[2] == code and 0 < number - before[1] <= 2:
            across, down = at[0] - before[4][0], before[4][1] - at[1]
            along = (len(before[3]) + 1) * 0.72 * high
            if abs(down) < 0.4 * high and 0.5 * along < across < 1.7 * along or 0.8 * high < down < 2.6 * high and abs(across) < max(along, 3 * high):
                words = groups[before[6]]
                words.append((len(words) + 1, text, at))
                before = w + (before[6],)
                continue
        key = (code, sheet, "a%d" % number)
        groups[key].append((1, text, at))
        before = w + (key,)
    for (code, _, _), words in sorted(groups.items(), key=lambda g: g[0]):
        words.sort(key=lambda w: w[0])
        name = name_of([w[1] for w in words])
        if name is None or "(" in name or name in ("Contrada", "Casa", "Case", "Casello", "Piano", "San", "Santa", "Mare", "Rovine", "Ruderi", "Metano", "Cabina", "Sociale", "Impianto", "Villaggio", "Casale", "Baglio", "Masseria", "Passo", "Bivio") or name.startswith(("Frazione", "Mare ")):
            continue
        middle = np.mean([w[2] for w in words], axis=0)
        yield code, name, middle


BOX = (ORIGIN_E - 7 * SIDE, ORIGIN_N - 18 * SIDE, ORIGIN_E + 7 * SIDE, ORIGIN_N + 3 * SIDE)


def main():
    known = squares()
    out = {s: collections.defaultdict(list) for s in known}

    def dm(points):
        xy = np.empty((len(points), 2), dtype=np.int64)
        xy[:, 0] = np.round((points[:, 0] - ORIGIN_E) * 10)
        xy[:, 1] = np.round((ORIGIN_N - points[:, 1]) * 10)
        return xy

    def put(kind, value, xy):
        x0, z0, x1, z1 = xy[:, 0].min() / 10, xy[:, 1].min() / 10, xy[:, 0].max() / 10, xy[:, 1].max() / 10
        for c in range(int((x0 - AROUND) // SIDE), int((x1 + AROUND) // SIDE) + 1):
            for r in range(int((z0 - AROUND) // SIDE), int((z1 + AROUND) // SIDE) + 1):
                if (c, r) in out:
                    out[(c, r)][kind].append(value)

    def layer(archive, name, kind, codes):
        n = 0
        for (code,), parts in Layer(os.path.join(SOURCE, archive), name).inside(BOX, ("CODICE",)):
            if code not in codes:
                continue
            what = codes[code]
            if kind in ("alberi", "punti"):
                xy = dm(parts[0])
                put(kind, [what, int(xy[0, 0]), int(xy[0, 1])], xy)
            elif kind in ("muri", "acque", "filari"):
                for p in parts:
                    xy = dm(p)
                    put(kind, [what, xy.ravel().tolist()], xy)
            else:
                rings = [dm(p) for p in parts]
                put(kind, [what, [r.ravel().tolist() for r in rings]], rings[0])
            n += 1
        print(name, kind, n, flush=True)

    layer("G_Vegetazione.zip", "CTR_G_Vegetazione_2_A", "aree", FIELDS)
    layer("G_Vegetazione.zip", "CTR_G_Vegetazione_1_A", "aree", FIELDS)
    layer("G_Vegetazione.zip", "CTR_G_Vegetazione_1_S", "alberi", TREES)
    layer("G_Vegetazione.zip", "CTR_G_Vegetazione_1_L", "filari", {"G011": "", "G012": "cupressus", "G013": "olivo", "G014": ""})
    layer("B_Edificato.zip", "CTR_B_Edificato_1_A", "edifici", {"B0%02d" % k: "B0%02d" % k for k in (1, 2, 3, 4, 6, 7, 9, 10, 11, 21)})
    layer("B_Edificato.zip", "CTR_B_Edificato_1_L", "ruderi", {"B005": "rudere"})
    layer("B_Edificato.zip", "CTR_B_Edificato_1_S", "punti", POINTS)
    layer("C_Acque.zip", "CTR_C_Acque_1_A", "vasche", {"C010": "vasca", "C011": "piscina", "C009": "serbatoio"})
    layer("C_Acque.zip", "CTR_C_Acque_1_L", "acque", {"C001": "fiume", "C002": "torrente"})
    layer("C_Acque.zip", "CTR_C_Acque_1_S", "punti", POINTS)
    layer("D_TraspProdEnergia.zip", "CTR_D_TraspProdEnergia_1_S", "punti", POINTS)
    layer("D_TraspProdEnergia.zip", "CTR_D_TraspProdEnergia_2_S", "punti", POINTS)
    layer("D_TraspProdEnergia.zip", "CTR_D_TraspProdEnergia_1_A", "pannelli", {"D017": "pannelli"})
    layer("D_TraspProdEnergia.zip", "CTR_D_TraspProdEnergia_4_A", "aree", {"D018": "fotovoltaico"})
    layer("D_TraspProdEnergia.zip", "CTR_D_TraspProdEnergia_3_A", "aree", {"D006": "cava"})
    layer("E_ElemDivisoriSostegno.zip", "CTR_E_ElemDivisoriSostegno_1_L", "muri", WALLS)
    n = 0
    for code, name, at in names():
        xy = dm(at.reshape(1, 2))
        put("nomi", [code, name, int(xy[0, 0]), int(xy[0, 1])], xy)
        n += 1
    print("nomi", n)
    os.makedirs(OUT, exist_ok=True)
    total = 0
    for (c, r), what in sorted(out.items()):
        path = os.path.join(OUT, "r_%d_%d.json.gz" % (c, r))
        with gzip.GzipFile(path, "wb", 6, mtime=0) as f:
            f.write(json.dumps(what, ensure_ascii=False, separators=(",", ":")).encode("utf-8"))
        total += os.path.getsize(path)
        print((c, r), {k: len(v) for k, v in what.items()})
    print(len(out), "riquadri,", total // 1024, "kB")


if __name__ == "__main__":
    main()
