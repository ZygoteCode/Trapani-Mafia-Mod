#!/usr/bin/env python3
"""
Writes the files of the building materials that come in families (TF-7, AR-16): block states, models, items, loot
tables, tags and names for the full block, the half slab, the stairs and the low wall. Run it again after changing
FAMILIES below; it rewrites the same files and adds only what is missing to the tags and to the three languages.

    python tools/gen_materiali_files.py

The classes of the blocks are registered in Materiali.java; the textures come from tools/gen_materiali_textures.py.
"""
import facce
import json
import math
import os
import shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WORLD = os.path.join(ROOT, "src", "features", "world", "main")
RES = os.path.join(WORLD, "resources")
ASSETS = os.path.join(RES, "assets", "trapani_mafia")
DATA = os.path.join(RES, "data", "trapani_mafia")
TAGS = os.path.join(RES, "data", "minecraft", "tags", "block")
MOD = "trapani_mafia:"
TEX = MOD + "block/materiali/"

# name: (pieces, {piece: (Italian, English, Sicilian)}); the pieces of a family with "tiles" have an axis, the way the channels run
FAMILIES = {
    "intonaco_ocra": ("varied", {
        "full": ("Intonaco ocra", "Ochre plaster", "Ntunacu ocra")}),
    "intonaco_crema": ("varied", {
        "full": ("Intonaco crema", "Cream plaster", "Ntunacu crema")}),
    "intonaco_rosa": ("varied", {
        "full": ("Intonaco rosa antico", "Old Pink Plaster", "Ntunacu rosa")}),
    "intonaco_bianco": ("varied", {
        "full": ("Intonaco bianco", "White plaster", "Ntunacu jancu")}),
    "intonaco_grigio": ("varied", {
        "full": ("Intonaco grigio", "Grey plaster", "Ntunacu griciu")}),
    "intonaco_paglierino": ("varied", {
        "full": ("Intonaco paglierino", "Straw Plaster", "Ntunacu culuri di pagghia")}),
    "intonaco_siena": ("varied", {
        "full": ("Intonaco terra di Siena", "Sienna Plaster", "Ntunacu terra di Siena")}),
    "intonaco_scrostato": ("full", {
        "full": ("Intonaco scrostato", "Peeling Plaster", "Ntunacu scurciatu")}),
    "graffiato_avana": ("full", {
        "full": ("Intonaco graffiato avana", "Tan Scratched Plaster", "Ntunacu raspatu avana")}),
    "graffiato_sabbia": ("full", {
        "full": ("Intonaco graffiato sabbia", "Sand Scratched Plaster", "Ntunacu raspatu rina")}),
    "graffiato_salvia": ("full", {
        "full": ("Intonaco graffiato salvia", "Sage Scratched Plaster", "Ntunacu raspatu sarvia")}),
    "bugnato_liscio": ("full", {
        "full": ("Bugnato liscio", "Smooth Ashlar", "Bugnatu lisciu")}),
    "pietra_grigia": ("full", {
        "full": ("Pietra grigia bocciardata", "Bush-hammered Grey Stone", "Petra griscia")}),
    "klinker": ("full", {
        "full": ("Klinker", "Klinker Tiles", "Klinker")}),
    "mattoni_rossi": ("full", {
        "full": ("Mattoni rossi a vista", "Fair-faced Red Bricks", "Mattuna russi")}),
    "travertino": ("full", {
        "full": ("Travertino rosato", "Pinkish Travertine", "Travirtinu rusatu")}),
    "fasce_ocra": ("full", {
        "full": ("Intonaco ocra a fasce", "Ochre Banded Plaster", "Ntunacu ocra a fasci")}),
    "piastrelle_facciata": ("full", {
        "full": ("Piastrelle di facciata", "Facade Tiles", "Maiuncheddi di facciata")}),
    "cemento_facciata": ("full", {
        "full": ("Cemento dipinto", "Painted Concrete", "Cimentu pittatu")}),
    "mattoni_forati": ("full", {
        "full": ("Mattoni forati", "Hollow Bricks", "Mattuna pirciati")}),
    "terrazza_cotto": ("terrace", {
        "full": ("Cotto da terrazza", "Terrace Terracotta", "Cottu di tirrazza"),
        "thin": ("Solaio di cotto da terrazza", "Thin Terrace Terracotta", "Sularu di cottu di tirrazza")}),
    "terrazza_guaina": ("terrace", {
        "full": ("Guaina argentata", "Silver Bitumen Sheet", "Guaina argintata"),
        "thin": ("Solaio con la guaina argentata", "Thin Silver Bitumen Sheet", "Sularu câ guaina argintata")}),
    "tramezzo": ("partition", {"full": ("Tramezzo intonacato", "Plastered Partition Wall", "Tramezzu ntunacatu")}),
    "pavimento_cementine_stella": ("pavement", {
        "full": ("Cementine a stella", "Star Cement Tiles", "Cimintini a stidda"),
        "thin": ("Solaio di cementine a stella", "Star Cement Tile Floor Slab", "Sularu di cimintini a stidda")}),
    "pavimento_cementine_fiore": ("pavement", {
        "full": ("Cementine a fiore", "Flower Cement Tiles", "Cimintini a ciuri"),
        "thin": ("Solaio di cementine a fiore", "Flower Cement Tile Floor Slab", "Sularu di cimintini a ciuri")}),
    "pavimento_cementine_scacchi": ("pavement", {
        "full": ("Cementine a scacchi", "Chequered Cement Tiles", "Cimintini a scacchi"),
        "thin": ("Solaio di cementine a scacchi", "Chequered Cement Tile Floor Slab", "Sularu di cimintini a scacchi")}),
    "pavimento_cementine_esagoni": ("pavement", {
        "full": ("Cementine a esagoni", "Hexagon Cement Tiles", "Cimintini a esàguni"),
        "thin": ("Solaio di cementine a esagoni", "Hexagon Cement Tile Floor Slab", "Sularu di cimintini a esàguni")}),
    "pavimento_graniglia": ("pavement", {
        "full": ("Marmette di graniglia", "Terrazzo Tiles", "Marmetti di granigghia"),
        "thin": ("Solaio di marmette di graniglia", "Terrazzo Tile Floor Slab", "Sularu di marmetti di granigghia")}),
    "pavimento_graniglia_rossa": ("pavement", {
        "full": ("Marmette di graniglia rossa", "Red Terrazzo Tiles", "Marmetti di granigghia russa"),
        "thin": ("Solaio di marmette rosse", "Red Terrazzo Tile Floor Slab", "Sularu di marmetti russi")}),
    "pavimento_ceramica": ("pavement", {
        "full": ("Mattonelle di ceramica", "Ceramic Tiles", "Maiuncheddi di ciràmica"),
        "thin": ("Solaio di mattonelle di ceramica", "Ceramic Tile Floor Slab", "Sularu di maiuncheddi")}),
    "pavimento_gres": ("pavement", {
        "full": ("Gres porcellanato", "Porcelain Stoneware", "Gres purcillanatu"),
        "thin": ("Solaio di gres porcellanato", "Porcelain Stoneware Floor Slab", "Sularu di gres")}),
    "pavimento_cotto": ("pavement", {
        "full": ("Pavimento di cotto", "Terracotta Floor", "Pavimentu di cottu"),
        "thin": ("Solaio di cotto", "Terracotta Floor Slab", "Sularu di cottu")}),
    "pavimento_marmo": ("pavement", {
        "full": ("Pavimento di Perlato di Sicilia", "Perlato Marble Floor", "Pavimentu di Pirlatu"),
        "thin": ("Solaio di Perlato di Sicilia", "Perlato Marble Floor Slab", "Sularu di Pirlatu")}),
    "pavimento_cemento": ("pavement", {
        "full": ("Battuto di cemento", "Concrete Floor", "Battutu di cimentu"),
        "thin": ("Solaio di cemento", "Concrete Floor Slab", "Sularu di cimentu")}),
    "marmo": ("full slab stairs", {
        "full": ("Perlato di Sicilia", "Perlato Marble", "Pirlatu di Sicilia"),
        "slab": ("Lastra di Perlato di Sicilia", "Perlato Marble Slab", "Balata di Pirlatu"),
        "stairs": ("Gradini di Perlato di Sicilia", "Perlato Marble Stairs", "Scaluna di Pirlatu")}),
    "graniglia": ("full slab stairs", {
        "full": ("Graniglia di marmo", "Terrazzo", "Granigghia di màrmuru"),
        "slab": ("Lastra di graniglia", "Terrazzo Slab", "Balata di granigghia"),
        "stairs": ("Gradini di graniglia", "Terrazzo Stairs", "Scaluna di granigghia")}),
    "cotto": ("full slab stairs", {
        "full": ("Cotto", "Terracotta Bricks", "Cottu"),
        "slab": ("Mezzo blocco di cotto", "Terracotta Brick Slab", "Menzu bloccu di cottu"),
        "stairs": ("Gradini di cotto con le alzate di maiolica", "Terracotta Stairs with Majolica Risers", "Scaluna di cottu cu li alzati di maiòlica")}),
    "porta_interna_avorio": ("door", {"full": ("Porta interna avorio", "Ivory Inner Door", "Porta di nternu avoriu")}),
    "porta_interna_noce": ("door", {"full": ("Porta interna di noce", "Walnut Inner Door", "Porta di nternu di nuci")}),
    "porta_caposcala": ("door", {"full": ("Porta d'ingresso dell'appartamento", "Flat Entrance Door", "Porta dâ casa")}),
    "solaio": ("floor", {
        "full": ("Solaio di graniglia", "Terrazzo Floor Slab", "Sularu di granigghia"),
        "lamp": ("Solaio con la lampada", "Floor Slab with Lamp", "Sularu câ lampa")}),
    "copertina": ("coping", {"full": ("Copertina del parapetto", "Parapet Coping", "Cupirtina dû parapettu")}),
    "rivestimento": ("lining", {"full": ("Rivestimento di muro", "Wall Lining", "Fòdira di muru")}),
    "cornicione": ("cornice", {"full": ("Cornicione", "Stone Cornice", "Curniciuni")}),
    "volta": ("cornice", {"full": ("Imposta di volta", "Springing of a Vault", "Nchianata di dammusu")}),
    "volta_tufo": ("cornice", {"full": ("Imposta di volta di tufo", "Tufa Vault Springing", "Nchianata di dammusu di tufu")}),
    "volta_erice": ("cornice", {"full": ("Imposta di volta di pietra", "Stone Vault Springing", "Nchianata di dammusu di petra")}),
    "cuneo": ("wedge", {"full": ("Cuneo di muro", "Wall Wedge", "Cugnu di muru")}),
    "porta_noce": ("door", {"full": ("Porta di noce", "Walnut Door", "Porta di nuci")}),
    "porta_verde": ("door", {"full": ("Porta di tavole verdi", "Green Plank Door", "Porta di tàvuli virdi")}),
    "porta_alluminio": ("door", {"full": ("Porta di alluminio e vetro", "Aluminium and Glass Door", "Porta di alluminiu e vitru")}),
    "conci_erice": ("full slab stairs", {
        "full": ("Conci di Erice", "Erice Ashlar", "Cantuna di Èrici"),
        "slab": ("Mezzo blocco di conci di Erice", "Erice Ashlar Slab", "Menzu bloccu di cantuna di Èrici"),
        "stairs": ("Gradini di conci di Erice", "Erice Ashlar Stairs", "Scaluna di cantuna di Èrici")}),
    "tufo": ("slab stairs wall", {
        "slab": ("Mezzo blocco di tufo", "Tufa Slab", "Menzu bloccu di tufu"),
        "stairs": ("Gradini di tufo", "Tufa Stairs", "Scaluna di tufu"),
        "wall": ("Muretto di tufo", "Tufa Wall", "Murettu di tufu")}),
    "parapetto_mura": ("capped", {
        "full": ("Parapetto delle Mura", "Sea Wall Parapet", "Parapettu di li Mura")}),
    "megaliti_erice": ("full", {
        "full": ("Massi delle mura di Erice", "Erice Megaliths", "Màzzari di li mura di Èrici")}),
    "pietra_erice": ("varied even slab stairs wall", {
        "full": ("Pietra di Erice", "Erice Stone", "Petra di Èrici"),
        "slab": ("Mezzo blocco di pietra di Erice", "Erice Stone Slab", "Menzu bloccu di petra di Èrici"),
        "stairs": ("Gradini di pietra di Erice", "Erice Stone Stairs", "Scaluna di petra di Èrici"),
        "wall": ("Muretto di pietra di Erice", "Erice Stone Wall", "Murettu di petra di Èrici")}),
    "maiolica_scacchi": ("full", {
        "full": ("Maiolica a scacchi", "Chequered Majolica", "Maiòlica a scacchi")}),
    "roccia_erice": ("full slab", {
        "full": ("Calcare di Monte Erice", "Monte Erice Limestone", "Petra di Munti Èrici"),
        "slab": ("Mezzo blocco di calcare di Monte Erice", "Monte Erice Limestone Slab", "Menzu bloccu di petra di Munti Èrici")}),
    "calcarenite": ("full slab", {
        "full": ("Calcarenite degli scogli", "Shore Calcarenite", "Petra di scogghiu"),
        "slab": ("Mezzo blocco di calcarenite", "Shore Calcarenite Slab", "Menzu bloccu di petra di scogghiu")}),
    "sale": ("full slab stairs", {
        "full": ("Sale marino", "Sea Salt", "Sali di mari"),
        "slab": ("Mezzo blocco di sale", "Sea Salt Slab", "Menzu bloccu di sali"),
        "stairs": ("Fianco del cumulo di sale", "Salt Heap Side", "Ciancu dû munzeddu di sali")}),
    "tronco_grigio": ("log", {"full": ("Tronco grigio di ficus", "Grey Ficus Log", "Truncu griciu di ficu")}),
    "corteccia_grigia": ("bark", {"full": ("Corteccia di ficus", "Ficus Bark", "Scorcia di ficu")}),
    "tronco_sottile": ("trunk", {"full": ("Fusto grigio di ficus", "Slim Grey Ficus Trunk", "Fustu griciu di ficu")}),
    "pilone_zincato": ("pylon", {"full": ("Fusto di pilone zincato", "Galvanised Pylon Shaft", "Fustu di piluni zincatu")}),
    "asfalto_tombino": ("full", {"full": ("Asfalto con il tombino", "Asphalt with Manhole", "Asfaltu cû tumminu")}),
    "asfalto_caditoia": ("full", {"full": ("Asfalto con la caditoia", "Asphalt with Gully", "Asfaltu câ caditura")}),
    "asfalto_rattoppo": ("full", {"full": ("Asfalto rattoppato", "Mended Asphalt", "Asfaltu arripizzatu")}),
    "asfalto_buca": ("full", {"full": ("Asfalto con una buca", "Asphalt with a Pothole", "Asfaltu cu na buca")}),
    "scavo": ("full", {"full": ("Scavo stradale", "Road Trench", "Scavu dâ strata")}),
    "pietrisco": ("full", {"full": ("Pietrisco della ferrovia", "Track Ballast", "Brìcciu dâ firruvìa")}),
    "asfalto_fresato": ("full", {"full": ("Asfalto fresato", "Milled Asphalt", "Asfaltu frisatu")}),
    "asfalto_fresco": ("full", {"full": ("Asfalto fresco", "Fresh Asphalt", "Asfaltu friscu")}),
    "pavimento_tattile": ("full", {"full": ("Pavimentazione tattile", "Tactile Paving", "Pavimentu tattili")}),
    "marciapiede_rosso": ("full slab", {
        "full": ("Mattonelle rosse del lungomare", "Seafront Red Pavers", "Mattunella russi dû lungumari"),
        "slab": ("Mezzo blocco di mattonelle rosse", "Seafront Red Paver Slab", "Menzu bloccu di mattunella russi")}),
    "formella_albero": ("capped", {
        "full": ("Formella dell'albero", "Tree Pit", "Furmedda di l'arvulu")}),
    "autobloccanti": ("full slab", {
        "full": ("Autobloccanti", "Interlocking Pavers", "Mattunella ncastrati"),
        "slab": ("Mezzo blocco di autobloccanti", "Interlocking Paver Slab", "Menzu bloccu di mattunella ncastrati")}),
    "lastre_banchina": ("full slab", {
        "full": ("Lastre della banchina", "Quay Slabs", "Balati dâ banchina"),
        "slab": ("Mezza lastra della banchina", "Quay Slab, Half", "Menza balata dâ banchina")}),
    "battuto": ("full slab", {
        "full": ("Battuto di cemento", "Yard Concrete", "Battutu di cimentu"),
        "slab": ("Mezzo blocco di battuto", "Yard Concrete Slab", "Menzu bloccu di battutu")}),
    "fango_salina": ("full slab", {
        "full": ("Fango delle saline", "Salt Pan Silt", "Fangu di li salini"),
        "slab": ("Fondo di vasca fredda", "Cold Basin Bottom", "Funnu di vasca fridda")}),
    "fango_rosa": ("full slab", {
        "full": ("Fango rosato delle saline", "Pink Salt Pan Silt", "Fangu rosa di li salini"),
        "slab": ("Fondo di vasca calda", "Warm Basin Bottom", "Funnu di vasca càura")}),
    "lamiera_rossa": ("full slab stairs", {
        "full": ("Lamiera rossa", "Red Sheet Metal", "Lanna russa"),
        "slab": ("Mezzo blocco di lamiera rossa", "Red Sheet Metal Slab", "Menzu bloccu di lanna russa"),
        "stairs": ("Falda di lamiera rossa", "Red Sheet Metal Stairs", "Pinnenti di lanna russa")}),
    "lamiera_verde": ("full slab stairs", {
        "full": ("Lamiera verde", "Green Sheet Metal", "Lanna virdi"),
        "slab": ("Mezzo blocco di lamiera verde", "Green Sheet Metal Slab", "Menzu bloccu di lanna virdi"),
        "stairs": ("Falda di lamiera verde", "Green Sheet Metal Stairs", "Pinnenti di lanna virdi")}),
    "cemento_vista": ("full slab stairs", {
        "full": ("Cemento a vista", "Bare Concrete", "Cimentu a vista"),
        "slab": ("Mezzo blocco di cemento a vista", "Bare Concrete Slab", "Menzu bloccu di cimentu a vista"),
        "stairs": ("Gradini di cemento a vista", "Bare Concrete Stairs", "Scaluna di cimentu a vista")}),
    "legno_bianco": ("full slab stairs", {
        "full": ("Legno verniciato bianco", "White Painted Boards", "Lignu pittatu jancu"),
        "slab": ("Mezzo blocco di legno bianco", "White Painted Slab", "Menzu bloccu di lignu jancu"),
        "stairs": ("Gradini di legno bianco", "White Painted Stairs", "Scaluna di lignu jancu")}),
    "legno_azzurro": ("full slab stairs", {
        "full": ("Legno verniciato azzurro", "Blue Painted Boards", "Lignu pittatu azzurru"),
        "slab": ("Mezzo blocco di legno azzurro", "Blue Painted Slab", "Menzu bloccu di lignu azzurru"),
        "stairs": ("Gradini di legno azzurro", "Blue Painted Stairs", "Scaluna di lignu azzurru")}),
    "legno_rosso": ("full slab stairs", {
        "full": ("Legno verniciato rosso", "Red Painted Boards", "Lignu pittatu russu"),
        "slab": ("Mezzo blocco di legno rosso", "Red Painted Slab", "Menzu bloccu di lignu russu"),
        "stairs": ("Gradini di legno rosso", "Red Painted Stairs", "Scaluna di lignu russu")}),
    "legno_verde": ("full slab stairs", {
        "full": ("Legno verniciato verde", "Green Painted Boards", "Lignu pittatu virdi"),
        "slab": ("Mezzo blocco di legno verde", "Green Painted Slab", "Menzu bloccu di lignu virdi"),
        "stairs": ("Gradini di legno verde", "Green Painted Stairs", "Scaluna di lignu virdi")}),
    "acciaio_bianco": ("full slab stairs", {
        "full": ("Lamiera navale bianco", "White Hull Plates", "Lanna di navi jancu"),
        "slab": ("Mezzo blocco di lamiera navale bianco", "White Hull Plate Slab", "Menzu bloccu di lanna jancu"),
        "stairs": ("Gradini di lamiera navale bianco", "White Hull Plate Stairs", "Scaluna di lanna jancu")}),
    "acciaio_blu": ("full slab stairs", {
        "full": ("Lamiera navale blu", "Navy Hull Plates", "Lanna di navi blu"),
        "slab": ("Mezzo blocco di lamiera navale blu", "Navy Hull Plate Slab", "Menzu bloccu di lanna blu"),
        "stairs": ("Gradini di lamiera navale blu", "Navy Hull Plate Stairs", "Scaluna di lanna blu")}),
    "coppi": ("tiles", {
        "full": ("Coppi", "Roof Tiles", "Canala"),
        "slab": ("Mezzo blocco di coppi", "Roof Tile Slab", "Menzu bloccu di canala"),
        "stairs": ("Falda di coppi", "Roof Tile Stairs", "Pinnenti di canala")}),
    "coppi_vecchi": ("tiles", {
        "full": ("Coppi vecchi", "Weathered Roof Tiles", "Canala vecchi"),
        "slab": ("Mezzo blocco di coppi vecchi", "Weathered Roof Tile Slab", "Menzu bloccu di canala vecchi"),
        "stairs": ("Falda di coppi vecchi", "Weathered Roof Tile Stairs", "Pinnenti di canala vecchi")}),
}
SUFFIX = {"full": "", "slab": "_lastra", "stairs": "_scala", "wall": "_muretto"}
LANGS = ("it_it", "en_us", "scn_it")
tagged = {"mineable/pickaxe": [], "mineable/axe": [], "slabs": [], "stairs": [], "walls": [], "wooden_doors": [], "doors": [], "mob_interactable_doors": []}
names = {lang: {} for lang in LANGS}


def write(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(value, f, indent=2, ensure_ascii=False)
        f.write("\n")


def state(name, value):
    write(os.path.join(ASSETS, "blockstates", name + ".json"), value)


def model(name, value):
    write(os.path.join(ASSETS, "models", "block", "materiali", name + ".json"), value)


def item(name, of):
    write(os.path.join(ASSETS, "items", name + ".json"), {"model": {"type": "minecraft:model", "model": TEX + of}})


def loot(name, slab=False):
    entry = {"type": "minecraft:item"}
    pool = {}
    if slab:
        entry["modifier"] = [
            {"type": "minecraft:set_count", "condition": {"type": "minecraft:match_block", "blocks": MOD + name, "state": {"type": "double"}}, "count": 2},
            {"type": "minecraft:explosion_decay"}]
    else:
        pool["condition"] = {"type": "minecraft:survives_explosion"}
    entry["name"] = MOD + name
    pool.update({"entries": [entry], "rolls": 1})
    write(os.path.join(DATA, "loot_table", "blocks", name + ".json"), {"type": "minecraft:block", "pools": [pool], "random_sequence": MOD + "blocks/" + name})


def finish(name, label, kind=None):
    tagged["mineable/axe" if name.startswith(("legno_", "tronco_", "corteccia_", "porta_noce", "porta_verde", "porta_interna", "porta_caposcala")) else "mineable/pickaxe"].append(MOD + name)
    if kind:
        tagged[kind].append(MOD + name)
    for lang, text in zip(LANGS, label):
        names[lang]["block.trapani_mafia." + name] = text


STAIRS = {  # (facing, shape): (model, y) for the lower half, as in the game
    "east": {"straight": ("", 0), "inner_left": ("_inner", 270), "inner_right": ("_inner", 0), "outer_left": ("_outer", 270), "outer_right": ("_outer", 0)}}
TURN = {"east": 0, "south": 90, "west": 180, "north": 270}


def stairs(name, textures, lock):
    """Forty variants. With the tiles the texture turns with the stairs, so that the channels always run down the slope."""
    for shape in ("", "_inner", "_outer"):
        parent = {"": "stairs", "_inner": "inner_stairs", "_outer": "outer_stairs"}[shape]
        model(name + shape, {"parent": "minecraft:block/" + parent, "textures": textures})
    variants = {}
    for facing, turn in TURN.items():
        for half in ("bottom", "top"):
            for shape, (piece, y) in STAIRS["east"].items():
                # upside down the left and the right change places
                angle = (y + turn) % 360 if half == "bottom" else (turn + (90 if shape.endswith("right") else 0)) % 360
                v = {"model": TEX + name + piece}
                if lock and (angle or half == "top"):
                    v["uvlock"] = True
                if half == "top":
                    v["x"] = 180
                if angle:
                    v["y"] = angle
                variants["facing=%s,half=%s,shape=%s" % (facing, half, shape)] = v
    state(name, {"variants": variants})


# what the side of a wall that looks into a room wears: in step with Finitura
FINISHES = ["calce", "zoccolo", "banda", "piastrelle", "maiolica"]
SIDES = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def turned(name, y):
    return {"model": TEX + name, **({"y": y} if y else {})}


def house_wall(base, looks, weights):
    """The walls of the houses, side by side: each shows the stuff of the front, or where it looks into a room what rooms wear."""
    texture = TEX + base
    model(base + "_fondo", {"parent": TEX + "muro_fondo", "textures": {"fondo": texture}})
    parts = [{"apply": {"model": texture + "_fondo"}}]
    for e in looks:
        model(base + e + "_lato", {"parent": TEX + "muro_lato", "textures": {"lato": texture + e}})
    for side, y in SIDES:
        shown = [{**turned(base + e + "_lato", y), **({"weight": w} if len(looks) > 1 else {})} for e, w in zip(looks, weights)]
        parts.append({"when": {side: "false"}, "apply": shown if len(shown) > 1 else shown[0]})
        for wear in FINISHES:
            parts.append({"when": {side: "true", "interno": wear}, "apply": turned("interno_" + wear, y)})
    state(base, {"multipart": parts})


def partition(base, labels):
    """The wall between two rooms, a finish for each side."""
    parts = [{"apply": {"model": TEX + base + "_fondo"}}]
    model(base + "_fondo", {"parent": TEX + "muro_fondo", "textures": {"fondo": TEX + "interno_calce"}})
    for side, y in SIDES:
        for wear in FINISHES:
            parts.append({"when": {side: wear}, "apply": turned("interno_" + wear, y)})
    state(base, {"multipart": parts})
    model(base, {"parent": "minecraft:block/cube_all", "textures": {"all": TEX + "interno_zoccolo"}})
    item(base, base)
    loot(base)
    finish(base, labels["full"])


CEILINGS = ["intonaco", "travi", "cemento"]
LAMP = [{"from": [3, 6, 3], "to": [13, 8, 13], "light_emission": 15, "faces": {"down": {"uv": [3, 3, 13, 13], "texture": "#lamp"}, **{
    f: {"uv": [3, 0, 13, 2], "texture": "#side"} for f in ("north", "south", "east", "west")}}}]


def thin(name, textures, whole, label):
    """A floor half as thick over a low storey, plaster under it, a lamp set into the plaster where the room wants one."""
    model(name, {"parent": "minecraft:block/slab", "textures": textures})
    model(name + "_top", {"parent": "minecraft:block/slab_top", "textures": textures})
    model(name + "_lampada", {"parent": "minecraft:block/block", "textures": {**textures, "lamp": "minecraft:block/white_concrete", "particle": textures["top"]}, "elements": [
        {"from": [0, 8, 0], "to": [16, 16, 16], "faces": {"up": {"texture": "#top", "cullface": "up"}, "down": {"texture": "#bottom"}, **{
            f: {"uv": [0, 0, 16, 8], "texture": "#side", "cullface": f} for f in ("north", "south", "east", "west")}}}] + LAMP})
    variants = {}
    for lit in ("false", "true"):
        for kind, ending in (("bottom", ""), ("double", None), ("top", "_top" if lit == "false" else "_lampada")):
            variants["luce=%s,type=%s" % (lit, kind)] = {"model": whole if ending is None else TEX + name + ending}
    state(name, {"variants": variants})
    item(name, name)
    loot(name, True)
    finish(name, label, "slabs")


def pavement(base, labels):
    """A floor: its tiles, its edge, the ceiling of the room below."""
    variants = {}
    for ceiling in CEILINGS:
        name = base if ceiling == "intonaco" else base + "_" + ceiling
        model(name, {"parent": "minecraft:block/cube_bottom_top", "textures": {"bottom": TEX + "soffitto_" + ceiling, "side": TEX + "pavimento_lato", "top": TEX + base}})
        variants["soffitto=" + ceiling] = {"model": TEX + name}
    state(base, {"variants": variants})
    item(base, base)
    loot(base)
    finish(base, labels["full"])
    thin(base + "_lastra", {"bottom": TEX + "soffitto_intonaco", "side": TEX + "pavimento_lato", "top": TEX + base}, TEX + base, labels["thin"])


def terrace(base, labels):
    """A terrace: plaster under it, for it is the ceiling of the last storey."""
    textures = {"bottom": TEX + "soffitto_intonaco", "side": TEX + base, "top": TEX + base}
    model(base, {"parent": "minecraft:block/cube_bottom_top", "textures": textures})
    state(base, {"variants": {"": {"model": TEX + base}}})
    item(base, base)
    loot(base)
    finish(base, labels["full"])
    thin(base + "_lastra", textures, TEX + base, labels["thin"])


def masonry(base, pieces, labels):
    texture = TEX + base
    if "bark" in pieces:
        # the bark all round, for the roots and the limbs that are cut nowhere
        bark = TEX + "tronco_grigio"
        model(base, {"parent": "minecraft:block/cube_all", "textures": {"all": bark}})
        state(base, {"variants": {"": {"model": texture}}})
        item(base, base)
        loot(base)
        finish(base, labels["full"])
        return
    if "trunk" in pieces:
        # ten pixels thick: the trunk of a tree in a street is not a metre wide
        bark, end = TEX + "tronco_grigio", TEX + "tronco_grigio_testa"
        faces = {f: {"uv": [3, 0, 13, 16], "texture": "#side"} for f in ("north", "south", "east", "west")}
        faces |= {f: {"uv": [3, 3, 13, 13], "texture": "#end", "cullface": f} for f in ("up", "down")}
        state(base, {"variants": {"axis=x": {"model": texture, "x": 90, "y": 90}, "axis=y": {"model": texture}, "axis=z": {"model": texture, "x": 90}}})
        model(base, {"parent": "minecraft:block/block", "textures": {"particle": bark, "side": bark, "end": end}, "elements": [{"from": [3, 0, 3], "to": [13, 16, 13], "faces": faces}]})
        item(base, base)
        loot(base)
        finish(base, labels["full"])
        return
    if "pylon" in pieces:
        # a tube of steel fourteen pixels wide: three boxes make its section nearly round, with a ladder up one side
        faces = lambda x0, x1, z0, z1: {f: {"uv": [x0 if f in ("north", "south") else z0, 0, x1 if f in ("north", "south") else z1, 16], "texture": "#side"} for f in ("north", "south", "east", "west")} | {f: {"uv": [x0, z0, x1, z1], "texture": "#end"} for f in ("up", "down")}
        boxes = [((1, 4), (4, 12)), ((4, 12), (1, 4)), ((2.5, 13.5), (2.5, 13.5)), ((12, 15), (4, 12)), ((4, 12), (12, 15))]
        elements = [{"from": [x0, 0, z0], "to": [x1, 16, z1], "faces": faces(x0, x1, z0, z1)} for (x0, x1), (z0, z1) in boxes]
        for y in (2, 6, 10, 14):  # the rungs, on the side that looks south
            elements.append({"from": [5, y, 15], "to": [11, y + 1, 16.4], "faces": {f: {"uv": [0, 0, 6, 1], "texture": "#rung"} for f in ("north", "south", "east", "west", "up", "down")}})
        facce.separa({"elements": elements})
        state(base, {"variants": {"axis=x": {"model": texture, "x": 90, "y": 90}, "axis=y": {"model": texture}, "axis=z": {"model": texture, "x": 90}}})
        model(base, {"parent": "minecraft:block/block", "textures": {"particle": texture, "side": texture, "end": texture + "_testa", "rung": texture + "_piolo"}, "elements": elements})
        item(base, base)
        loot(base)
        finish(base, labels["full"])
        return
    if "log" in pieces:
        sides = {"end": texture + "_testa", "side": texture}
        state(base, {"variants": {"axis=x": {"model": texture + "_steso", "x": 90, "y": 90}, "axis=y": {"model": texture}, "axis=z": {"model": texture + "_steso", "x": 90}}})
        model(base, {"parent": "minecraft:block/cube_column", "textures": sides})
        model(base + "_steso", {"parent": "minecraft:block/cube_column_horizontal", "textures": sides})
        item(base, base)
        loot(base)
        finish(base, labels["full"])
        return
    if "full" in pieces or "capped" in pieces or "varied" in pieces:
        weights = (1, 1, 1) if "even" in pieces else (8, 3, 1)
        if base in HOUSE:
            house_wall(base, ("", "_b", "_c") if "varied" in pieces else ("",), weights)
        elif "varied" in pieces:
            # three squares that a wall takes by chance, so that nothing repeats along it
            state(base, {"variants": {"": [{"model": texture + e, "weight": w} for e, w in zip(("", "_b", "_c"), weights)]}})
            for ending in ("_b", "_c"):
                model(base + ending, {"parent": "minecraft:block/cube_all", "textures": {"all": texture + ending}})
        else:
            state(base, {"variants": {"": {"model": texture}}})
        if "capped" in pieces:
            model(base, {"parent": "minecraft:block/cube_bottom_top", "textures": {"bottom": texture + "_sopra", "side": texture, "top": texture + "_sopra"}})
        else:
            model(base, {"parent": "minecraft:block/cube_all", "textures": {"all": texture}})
        item(base, base)
        loot(base)
        finish(base, labels["full"])
    sides = {"bottom": texture, "side": texture, "top": texture}
    if "slab" in pieces:
        name = base + SUFFIX["slab"]
        state(name, {"variants": {"type=bottom": {"model": TEX + name}, "type=double": {"model": texture}, "type=top": {"model": TEX + name + "_top"}}})
        model(name, {"parent": "minecraft:block/slab", "textures": sides})
        model(name + "_top", {"parent": "minecraft:block/slab_top", "textures": sides})
        item(name, name)
        loot(name, True)
        finish(name, labels["slab"], "slabs")
    if "stairs" in pieces:
        name = base + SUFFIX["stairs"]
        stairs(name, {**sides, "side": TEX + "alzata_maiolica"} if base == "cotto" else sides, base != "cotto")
        item(name, name)
        loot(name)
        finish(name, labels["stairs"], "stairs")
    if "wall" in pieces:
        name = base + SUFFIX["wall"]
        parts = [{"apply": {"model": TEX + name + "_post"}, "when": {"up": "true"}}]
        for height in ("low", "tall"):
            for side, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
                apply = {"model": TEX + name + "_side" + ("_tall" if height == "tall" else ""), "uvlock": True}
                if y:
                    apply["y"] = y
                parts.append({"apply": apply, "when": {side: height}})
        state(name, {"multipart": parts})
        for piece, parent in (("_post", "template_wall_post"), ("_side", "template_wall_side"), ("_side_tall", "template_wall_side_tall"), ("_inventory", "wall_inventory")):
            model(name + piece, {"parent": "minecraft:block/" + parent, "textures": {"wall": texture}})
        item(name, name + "_inventory")
        loot(name)
        finish(name, labels["wall"], "walls")


def tile_box(y0, y1):
    """A piece of roof whose channels run north to south: the round ends to the north and to the south, the sides east and west."""
    v0, v1 = 16 - y1, 16 - y0
    faces = {
        "up": {"uv": [0, 0, 16, 16], "texture": "#top"}, "down": {"uv": [0, 0, 16, 16], "texture": "#bottom"},
        "north": {"uv": [0, v0, 16, v1], "texture": "#head", "cullface": "north"}, "south": {"uv": [0, v0, 16, v1], "texture": "#head", "cullface": "south"},
        "east": {"uv": [0, v0, 16, v1], "texture": "#side", "cullface": "east"}, "west": {"uv": [0, v0, 16, v1], "texture": "#side", "cullface": "west"}}
    if y1 == 16:
        faces["up"]["cullface"] = "up"
    if y0 == 0:
        faces["down"]["cullface"] = "down"
    return [{"from": [0, y0, 0], "to": [16, y1, 16], "faces": faces}]


def tiles(base, labels):
    textures = {"top": TEX + base, "head": TEX + base + "_testa", "side": TEX + base + "_fianco", "bottom": "minecraft:block/spruce_planks", "particle": TEX + base}
    slab = base + SUFFIX["slab"]
    model(base, {"parent": "minecraft:block/block", "textures": textures, "elements": tile_box(0, 16)})
    model(slab, {"parent": "minecraft:block/block", "textures": textures, "elements": tile_box(0, 8)})
    model(slab + "_top", {"parent": "minecraft:block/block", "textures": textures, "elements": tile_box(8, 16)})
    state(base, {"variants": {"axis=z": {"model": TEX + base}, "axis=x": {"model": TEX + base, "y": 90}}})
    variants = {}
    for kind, m in (("bottom", slab), ("double", base), ("top", slab + "_top")):
        for axis in ("x", "z"):
            variants["axis=%s,type=%s" % (axis, kind)] = {"model": TEX + m, **({"y": 90} if axis == "x" else {})}
    state(slab, {"variants": variants})
    for name in (base, slab):
        item(name, name)
        loot(name, name == slab)
    finish(base, labels["full"])
    finish(slab, labels["slab"], "slabs")
    name = base + SUFFIX["stairs"]
    stairs(name, {"top": TEX + base + "_traverso", "side": TEX + base + "_testa", "bottom": "minecraft:block/spruce_planks"}, False)
    item(name, name)
    loot(name)
    finish(name, labels["stairs"], "stairs")


def floor(base, labels):
    """The floor of the flats: terrazzo above, plaster below; and the same half slab with a lamp set into its plaster."""
    sides = {"bottom": TEX + base + "_sotto", "side": TEX + base + "_lato", "top": TEX + base}
    model(base, {"parent": "minecraft:block/slab", "textures": sides})
    model(base + "_top", {"parent": "minecraft:block/slab_top", "textures": sides})
    model(base + "_double", {"parent": "minecraft:block/cube_bottom_top", "textures": sides})
    state(base, {"variants": {"type=bottom": {"model": TEX + base}, "type=double": {"model": TEX + base + "_double"}, "type=top": {"model": TEX + base + "_top"}}})
    item(base, base)
    loot(base, True)
    finish(base, labels["full"], "slabs")
    lamp = base + "_lampada"
    glass = {"uv": [3, 3, 13, 13], "texture": "#lamp"}
    rim = {"uv": [3, 0, 13, 2], "texture": "#side"}
    model(lamp, {"parent": "minecraft:block/block", "textures": {**sides, "lamp": "minecraft:block/white_concrete", "particle": TEX + base}, "elements": [
        {"from": [0, 8, 0], "to": [16, 16, 16], "faces": {"up": {"texture": "#top", "cullface": "up"}, "down": {"texture": "#bottom"}, **{
            f: {"uv": [0, 0, 16, 8], "texture": "#side", "cullface": f} for f in ("north", "south", "east", "west")}}},
        {"from": [3, 6, 3], "to": [13, 8, 13], "light_emission": 15, "faces": {"down": glass, **{f: rim for f in ("north", "south", "east", "west")}}}]})
    state(lamp, {"variants": {"": {"model": TEX + lamp}}})
    item(lamp, lamp)
    loot(lamp)
    finish(lamp, labels["lamp"])


def coping(base, labels):
    """A slab of stone as thick as a hand, a shade out of line with the wall under it."""
    stone = TEX + "pietra_da_taglio"
    edge = {"uv": [0, 0, 16, 2], "texture": "#stone"}
    model(base, {"parent": "minecraft:block/block", "textures": {"stone": stone, "particle": stone}, "elements": [
        {"from": [0, 0, 0], "to": [16, 2, 16], "faces": {"up": {"texture": "#stone"}, "down": {"texture": "#stone", "cullface": "down"}, **{
            f: {**edge, "cullface": f} for f in ("north", "south", "east", "west")}}}]})
    state(base, {"variants": {"": {"model": TEX + base}}})
    item(base, base)
    loot(base)
    finish(base, labels["full"])


# the walls that have a lining: in step with RivestimentoBlock.Muro
LINED = ["intonaco_crema", "intonaco_ocra", "intonaco_paglierino", "intonaco_rosa", "intonaco_bianco", "intonaco_grigio", "intonaco_siena", "intonaco_scrostato",
         "graffiato_avana", "graffiato_sabbia", "graffiato_salvia", "klinker", "piastrelle_facciata", "cemento_facciata", "tufo", "pietra_erice", "conci_erice",
         "pietra_da_taglio", "pietra_grigia", "bugnato_liscio"]
# and those whose sides may look into a room (MuroBlock)
HOUSE = LINED + ["mattoni_forati"]


def lining(base, labels):
    """A sheet of the wall's own stuff against the block behind, one model for each wall."""
    sides = {f: {"uv": [0, 0, 2.8, 16], "texture": "#wall"} for f in ("east", "west")}
    ends = {f: {"uv": [0, 0, 16, 2.8], "texture": "#wall", "cullface": f} for f in ("up", "down")}
    model(base, {"parent": "minecraft:block/block", "textures": {"particle": "#wall"}, "elements": [
        {"from": [0, 0, 13.2], "to": [16, 16, 16], "faces": {"north": {"texture": "#wall"}, "south": {"texture": "#wall", "cullface": "south"}, **sides, **ends}}]})
    variants = {}
    for wall in LINED:
        model(base + "_" + wall, {"parent": TEX + base, "textures": {"wall": TEX + wall}})
        for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            variants["facing=%s,muro=%s" % (facing, wall)] = {"model": TEX + base + "_" + wall, **({"y": y} if y else {})}
    state(base, {"variants": variants})
    item(base, base + "_" + LINED[0])
    loot(base)
    finish(base, labels["full"])


# how a wall that runs askew closes the notch of its steps (CuneoBlock.FORMA): the length of the step in blocks and which of them it is, from the inner end
WEDGES = [(n, i) for n in range(1, 6) for i in range(n)]


def wedge(base, labels):
    """The notch between two steps of an askew wall, filled up to the line of the house: fifteen shapes and their mirrors, in the stuff of twenty walls. Drawn for a wall that looks north, with the house to the
    south of it; the depth grows towards the east."""
    variants = {}
    for k, (n, i) in enumerate(WEDGES):
        for mirror in (False, True):
            a, b = 16 * i / n, 16 * (i + 1) / n
            west, east = (b, a) if mirror else (a, b)
            long, turn, middle = 16 * math.sqrt(1 + 1 / n ** 2), math.degrees(math.atan(1 / n)) * (-1 if mirror else 1), 16 - (a + b) / 2
            r = lambda v: round(v, 4)  # noqa: E731
            elements = [{"from": [r(8 - long / 2), 0, r(middle)], "to": [r(8 + long / 2), 16, r(middle)], "rotation": {"origin": [8, 8, r(middle)], "axis": "y", "angle": r(turn)},
                         "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#wall"}}}]
            if west > 0.01:
                elements.append({"from": [0, 0, r(16 - west)], "to": [0, 16, 16], "faces": {"west": {"uv": [r(16 - west), 0, 16, 16], "texture": "#wall", "cullface": "west"}}})
            if east > 0.01:
                elements.append({"from": [16, 0, r(16 - east)], "to": [16, 16, 16], "faces": {"east": {"uv": [0, 0, r(east), 16], "texture": "#wall", "cullface": "east"}}})
            for s in range(4):
                deep = min(west + (east - west) * s / 4, west + (east - west) * (s + 1) / 4)  # never beyond the face
                if deep < 0.01:
                    continue
                elements.append({"from": [4 * s, 0, r(16 - deep)], "to": [4 * s + 4, 16, 16], "faces": {
                    "up": {"uv": [4 * s, r(16 - deep), 4 * s + 4, 16], "texture": "#wall", "cullface": "up"}, "down": {"uv": [4 * s, 0, 4 * s + 4, r(deep)], "texture": "#wall", "cullface": "down"}}})
            shape = "%s_%d%s" % (base, k, "s" if mirror else "")
            model(shape, {"parent": "minecraft:block/block", "textures": {"particle": "#wall"}, "elements": elements})
            for wall in LINED:
                model(shape + "_" + wall, {"parent": TEX + shape, "textures": {"wall": TEX + wall}})
                for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
                    variants["facing=%s,forma=%d,muro=%s,specchio=%s" % (facing, k, wall, "true" if mirror else "false")] = {"model": TEX + shape + "_" + wall, **({"y": y} if y else {})}
    path = os.path.join(ASSETS, "blockstates", base + ".json")
    with open(path, "w", encoding="utf-8", newline="\n") as f:  # two thousand four hundred of them: one to a line
        f.write('{"variants": {\n' + ",\n".join("%s: %s" % (json.dumps(k), json.dumps(v)) for k, v in variants.items()) + "\n}}\n")
    item(base, base + "_0_" + LINED[0])
    loot(base)
    finish(base, labels["full"])


def door(base, labels):
    """Thirty-two variants, with the models of the doors of the game."""
    textures = {"bottom": TEX + base + "_sotto", "top": TEX + base + "_sopra"}
    variants = {}
    for part in ("bottom", "top"):
        for hinge in ("left", "right"):
            for ending in ("", "_open"):
                piece = "_%s_%s%s" % (part, hinge, ending)
                model(base + piece, {"parent": "minecraft:block/door" + piece, "textures": textures})
                for facing, turn in TURN.items():
                    angle = (turn + (0 if not ending else 90 if hinge == "left" else 270)) % 360
                    v = {"model": TEX + base + piece}
                    if angle:
                        v["y"] = angle
                    variants["facing=%s,half=%s,hinge=%s,open=%s" % (facing, "lower" if part == "bottom" else "upper", hinge, "true" if ending else "false")] = v
    state(base, {"variants": variants})
    model(base + "_inventario", {"parent": "minecraft:item/generated", "textures": {"layer0": TEX + base + "_sopra"}})
    item(base, base + "_inventario")
    write(os.path.join(DATA, "loot_table", "blocks", base + ".json"), {"type": "minecraft:block", "pools": [{
        "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "condition": {
            "type": "minecraft:match_block", "blocks": MOD + base, "state": {"half": "lower"}}, "name": MOD + base}], "rolls": 1}],
        "random_sequence": MOD + "blocks/" + base})
    finish(base, labels["full"], "doors" if base == "porta_alluminio" else "wooden_doors")
    tagged["mob_interactable_doors"].append(MOD + base)


def cornice(base, labels):
    """The moulding of the palazzi: the states of the stairs of the game on three models made in Blockbench (art/blockbench/
    architettura), drawn as they hang under a roof; put on the ground they stand on their heads."""
    art = os.path.join(ROOT, "art", "blockbench")
    for piece in ("", "_inner", "_outer"):
        with open(os.path.join(art, "export", "block", "materiali", base + piece + ".json"), encoding="utf-8") as f:
            drawn = json.load(f)
        textures = {}
        for key, name in drawn["textures"].items():
            name = name.split("/")[-1]
            shutil.copyfile(os.path.join(art, "textures", name + ".png"), os.path.join(ASSETS, "textures", "block", "materiali", name + ".png"))
            textures[key] = TEX + name
        model(base + piece, {"parent": "minecraft:block/block", "credit": "Trapani Mafia Mod, made with Blockbench (art/blockbench/architettura/" + base + piece + ".bbmodel)",
                             "textures": textures, "elements": drawn["elements"]})
    variants = {}
    for facing, turn in TURN.items():
        for shape, (piece, y) in STAIRS["east"].items():
            for half in ("bottom", "top"):
                v = {"model": TEX + base + piece}
                if half == "bottom":
                    v["x"] = 180
                angle = (turn + (90 if shape.endswith("right") else 0) if half == "bottom" else y + turn) % 360
                if angle:
                    v["y"] = angle
                variants["facing=%s,half=%s,shape=%s" % (facing, half, shape)] = v
    state(base, {"variants": variants})
    item(base, base)
    loot(base)
    finish(base, labels["full"], "stairs")


def house_walls():
    """The two pieces every wall of a house is made of, and the finishes of its inner sides; then the walls that have no family."""
    whole = {"from": [0, 0, 0], "to": [16, 16, 16]}
    model("muro_lato", {"parent": "minecraft:block/block", "textures": {"particle": "#lato"}, "elements": [
        {**whole, "faces": {"north": {"texture": "#lato", "cullface": "north"}}}]})
    model("muro_fondo", {"parent": "minecraft:block/block", "textures": {"particle": "#fondo"}, "elements": [
        {**whole, "faces": {"up": {"texture": "#fondo", "cullface": "up"}, "down": {"texture": "#fondo", "cullface": "down"}}}]})
    for wear in FINISHES:
        model("interno_" + wear, {"parent": TEX + "muro_lato", "textures": {"lato": TEX + "interno_" + wear}})
    for base in HOUSE:
        if base not in FAMILIES or not set(FAMILIES[base][0].split()) & {"full", "varied"}:
            house_wall(base, ("",), (1,))


def main():
    house_walls()
    for base, (pieces, labels) in FAMILIES.items():
        if pieces == "tiles":
            tiles(base, labels)
        elif pieces in ("floor", "coping", "door", "cornice", "lining", "wedge", "partition", "pavement", "terrace"):
            globals()[pieces](base, labels)
        else:
            masonry(base, pieces.split(), labels)
    streets()
    for tag, values in tagged.items():
        path = os.path.join(TAGS, *(tag + ".json").split("/"))
        t = json.load(open(path, encoding="utf-8")) if os.path.exists(path) else {"replace": False, "values": []}
        t["values"] += [v for v in values if v not in t["values"]]
        write(path, t)
    for lang, entries in names.items():
        path = os.path.join(WORLD, "lang", lang + ".json")
        with open(path, encoding="utf-8") as f:
            text = f.read().rstrip()
        known = json.loads(text)
        more = [(k, v) for k, v in entries.items() if k not in known]
        if more:
            # the file keeps its order and its tabs: the new names go at the end
            text = text[:-1].rstrip() + "," + "".join('\n\t%s: %s,' % (json.dumps(k), json.dumps(v, ensure_ascii=False)) for k, v in more)[:-1] + "\n}"
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text + "\n")
            json.loads(text)
        print(lang, "+%d names" % len(more))
    print("blocks:", len(tagged["mineable/pickaxe"]))


# the pavings of the streets (StradaBlock): whole, two pixels lower where cars go, and the three pieces of a slope
STREETS = ["lastre_grigie", "basole", "basole_diagonale", "asfalto", "asfalto_tombino", "asfalto_caditoia", "asfalto_rattoppo", "asfalto_buca", "scavo", "pietrisco", "asfalto_fresato", "asfalto_fresco", "pavimento_tattile",
           "marciapiede", "marciapiede_rosso", "cordolo", "riquadri_erice", "ciottoli", "autobloccanti", "lastre_banchina"]


def streets():
    for name in STREETS:
        texture = TEX + name
        heights = [4, 8, 12, 14]
        state(name, {"variants": {"altezza=%d" % k: {"model": texture + ("_%d" % heights[k] if k < 4 else "")} for k in range(5)}})
        for high in heights:
            sides = {f: {"uv": [0, 16 - high, 16, 16], "texture": "#all", "cullface": f} for f in ("north", "south", "east", "west")}
            model(name + "_%d" % high, {"parent": "minecraft:block/block", "textures": {"particle": texture, "all": texture}, "elements": [
                {"from": [0, 0, 0], "to": [16, high, 16], "faces": sides | {"up": {"uv": [0, 0, 16, 16], "texture": "#all"}, "down": {"uv": [0, 0, 16, 16], "texture": "#all", "cullface": "down"}}}]})


if __name__ == "__main__":
    main()
