#!/usr/bin/env python3
"""
The vehicles made of free faces (phase 15 [NC3-201...NC3-214]): bodies that curve, wheels with a shoulder and a sunken rim, glass by itself with something behind it. Generic, without brands: no front that recalls a maker.

    python -X utf8 -P -E tools/gen_mezzi.py [name...]     what the game reads (meshes/<name>.json, the textures, their lights and their indicators) and the project in art/blockbench/mezzi

Units of a sixteenth of a block; the drawings of the sides, of the front and of the roof are made at two pixels to the unit, thirty-two to the metre. The shapes are in mezzi_piccoli and mezzi_pesanti,
what they share in mezzi_comuni.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import mezzi_118 as soccorso  # noqa: E402
import mezzi_acqua as acqua  # noqa: E402
import mezzi_aria as aria  # noqa: E402
import mezzi_volo as volo  # noqa: E402
import mezzi_cava as cava  # noqa: E402
import mezzi_corazzati as corazzati  # noqa: E402
import mezzi_furgoni as furgoni  # noqa: E402
import mezzi_lavoro as lavoro  # noqa: E402
import mezzi_marina as marina  # noqa: E402
import mezzi_militari as militari  # noqa: E402
import mezzi_pesanti as pesanti  # noqa: E402
import mezzi_persone as persone  # noqa: E402
import mezzi_piccoli as piccoli  # noqa: E402
import mezzi_poligono as poligono  # noqa: E402
import mezzi_sangue as sangue  # noqa: E402
import mezzi_vvf as vvf  # noqa: E402
from blockbench_mcp import ROOT, Mcp  # noqa: E402
import gen_navi as navi  # noqa: E402
import sportelli  # noqa: E402
import gen_treno as treno  # noqa: E402
from gen_veicoli import COLOURS, OUT, lit  # noqa: E402

REDS = ["#C2201C", "#BA2420", "#C8281C", "#B41F1E"]
COLOURS = {**COLOURS, "pianale": ["#2E5E8C", "#A8442E", "#2E5E8C", "#A8442E"], **{name: REDS for name in ("autopompa", "autoscala", "autobottepompa", "autogru", "carro_soccorso", "mezzo_aeroportuale", "furgone_vvf", "fuoristrada_vvf")},
           "ambulanza": ["#E9661F", "#D8402A", "#1E8C7A", "#2A62B0"], "automedica": ["#E9661F"] * 4, "autoemoteca": ["#C02C36"] * 4,
           "camion_telonato": [None] * 4, "fuoristrada_telonato": [None] * 4, "blindato": [None] * 4, "cingolato": [None] * 4}
# the kinds of VehicleType: their sheets are beside those of the models of boxes, <name>_mesh_<k>.png, with those of the lamps and of the indicators
VEICOLI = {"utilitaria": piccoli.utilitaria, "motorino": piccoli.motorino, "bici": piccoli.bici, "monopattino": piccoli.monopattino, "motocarro": piccoli.motocarro, "fuoristrada": piccoli.fuoristrada,
           "trattore": piccoli.trattore, "autopompa": vvf.autopompa, "autoscala": vvf.autoscala, "autobottepompa": vvf.autobottepompa, "autogru": vvf.autogru,
           "carro_soccorso": vvf.carro_soccorso, "mezzo_aeroportuale": vvf.mezzo_aeroportuale, "furgone_vvf": vvf.furgone_vvf,
           "fuoristrada_vvf": vvf.fuoristrada_vvf, "autocarro": pesanti.autocarro, "cisterna": pesanti.cisterna, "pianale": cava.pianale, "autobus": persone.autobus, "minibus": persone.minibus, "corriera": persone.corriera, "ambulanza": soccorso.ambulanza, "autoemoteca": sangue.autoemoteca, "automedica": soccorso.automedica,
           "camion_telonato": militari.camion_telonato, "fuoristrada_telonato": militari.fuoristrada_telonato,
           "blindato": corazzati.blindato, "cingolato": corazzati.cingolato}
# the others: the feature they belong to, who makes them, the colours of their liveries; their sheets are textures/entity/mezzi/<name>_<k>.png
ALTRI = {"autobotte": ("vehicles", pesanti.autobotte, [None]), "carro_attrezzi": ("vehicles", pesanti.carro_attrezzi, [None]), "cestello": ("vehicles", pesanti.cestello, [None] * 2),
         "compattatore": ("vehicles", pesanti.compattatore, [None]), "camion_porto": ("events", pesanti.camion_porto, ["#2F5C9A", "#8C9196", "#A8342C"]),
         "furgone_traslochi": ("events", furgoni.furgone_traslochi, [None]), "furgone_traduzioni": ("events", furgoni.furgone_traduzioni, [None]), "furgone_corriere": ("events", furgoni.furgone_corriere, [None] * 4), "furgone_cinofili": ("ombre", furgoni.furgone_cinofili, [None]), "camper_prevenzione": ("ombre", furgoni.camper_prevenzione, [None]),
         "spazzatrice": ("vehicles", lavoro.spazzatrice, [None]), "escavatore": ("civic", lavoro.escavatore, [None]), "rullo": ("civic", lavoro.rullo, [None]),
         "traghetto": ("world", acqua.traghetto, [None]), "crociera": ("world", acqua.crociera, [None]), "aliscafo": ("world", acqua.aliscafo, [None]),
         "peschereccio": ("world", acqua.peschereccio, [None] * 4), "gozzo_regata": ("events", acqua.gozzo_regata, [None] * 4), "gozzo": ("arredi", acqua.gozzo, [None] * 4),
         "elicottero": ("provincia", aria.elicottero, [None] * 2), "anfibio": ("provincia", aria.anfibio, [None]), "aereo": ("world", aria.aereo, [None]), "caccia": ("world", aria.caccia, [None] * 3),
         "carrozza": ("world", aria.carrozza, [None]), "binario": ("world", aria.binario, [None]), "sbarra_ferrovia": ("world", aria.sbarra_ferrovia, [None]), "gommone": ("provincia", vvf.gommone, ["#C2201C"]),
         "pala_gommata": ("provincia", cava.pala_gommata, [None]), "tagliatrice_filo": ("provincia", cava.tagliatrice_filo, [None]), "barella": ("sanita", soccorso.barella, [None]),
         "zefira": ("forze", marina.zefira, [None]), "motovedetta": ("forze", marina.motovedetta, [None]), "gommone_fermo": ("forze", marina.gommone_fermo, [None]), "surf": ("forze", marina.surf, [None]),
         "tartaruga": ("forze", marina.tartaruga, [None]), "boa_persa": ("forze", marina.boa_persa, [None]),
         "stazione": ("forze", poligono.stazione, [None]), "battello": ("forze", marina.battello, [None]), "aeromodello": ("forze", poligono.aeromodello, [None] * 2),
         "elisoccorso": ("sanita", volo.elisoccorso, ["#E9661F", "#2A6246"]), "idroambulanza": ("sanita", volo.idroambulanza, ["#E9661F"])}
# those whose lit windows are glass like the others by day, and whose lamps are dark: what makes the picture of the lamps, and that of the day
GIORNO = {**{n: navi for n in ("traghetto", "crociera", "aliscafo", "peschereccio", "aereo", "caccia")}, "carrozza": treno}


def fatto(make, name, colour, k):
    """One of them in one of its liveries, with the doors that open (tools/sportelli.py)."""
    m = make(colour, k)
    if name in VEICOLI:
        sportelli.apri(m, name, m.swatch((40, 42, 46)))
    return m.trim()


def amber_only(image):
    """The pixels of the indicators, for when it has broken down (tools/gen_frecce.py)."""
    out = image.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            px[x, y] = (255, 168, 40, 255) if a > 0 and r > 200 and 110 <= g <= 175 and b < 90 else (0, 0, 0, 0)
    return out


def sheets(feature):
    return os.path.join(ROOT, "src", "features", feature, "client", "resources", "assets", "trapani_mafia", "textures", "entity", "mezzi")


if __name__ == "__main__":
    wanted = sys.argv[1:]
    mcp = Mcp()
    try:
        for name in [*VEICOLI, *ALTRI]:
            if wanted and name not in wanted:
                continue
            if name in VEICOLI:
                feature, make, colours, where = "vehicles", VEICOLI[name], COLOURS[name], os.path.join(OUT, name + "_mesh_%s.png")
            else:
                feature, make, colours = ALTRI[name]
                where = os.path.join(sheets(feature), name + "_%s.png")
                os.makedirs(os.path.dirname(where), exist_ok=True)
            all_ = [fatto(make, name, colour, k) for k, colour in enumerate(colours)]
            lights = (GIORNO[name].lit if name in GIORNO else lit)(all_[0].img)
            if name in GIORNO:
                for one in all_:
                    one.img = GIORNO[name].day(one.img)
            for k, one in enumerate(all_):
                if one.shelves != all_[0].shelves or len(one.quads) != len(all_[0].quads):
                    raise ValueError("%s: the livery %d is not laid out as the first: what it has not must be drawn with NIENTE" % (name, k))
                one.img.save(where % k)
            lights.save(where % "luci")
            if name in VEICOLI:
                amber_only(lights).save(where % "frecce")
            all_[0].write(feature, name)
            text = all_[0].project(mcp, "mezzi", name, [("%s_%d" % (name, k), one.img) for k, one in enumerate(all_)])
            if '"passed": true' not in text:
                print(text[:600])
    finally:
        mcp.close()
