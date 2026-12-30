#!/usr/bin/env python3
"""
Brings the furniture made in Blockbench into the mod (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 6).

    python tools/sync_arredi.py

For every Java block model exported by the Blockbench MCP into art/blockbench/export/block/arredi/<id>.json it writes,
in src/features/arredi/main/resources:
  assets/trapani_mafia/models/block/arredi/<id>.json   the model, its texture pointing at trapani_mafia:block/arredi/<id>
  assets/trapani_mafia/textures/block/arredi/<id>.png  the texture drawn by tools/gen_arredi_textures.py
  assets/trapani_mafia/blockstates/<id>.json           four horizontal facings (the model is drawn facing north)
  assets/trapani_mafia/items/<id>.json                 the item uses the block model
  data/trapani_mafia/loot_table/blocks/<id>.json       the block drops itself
Models whose texture is shared (ferro_e_luce...) keep the texture name written in the model. Every model has
minecraft:block/block as parent, so the item shows the piece in three quarters like a vanilla block.

Elements listed in GLOW get "light_emission": they stay bright at night (the glass of the lanterns, the LEDs of the
pharmacy cross), while the light they cast comes from the block's light level in ArrediFeature.

Pieces bigger than a block (MULTI) are drawn whole in one project, part 0 in the cell 0..16 and the others in the
cells east (x + 16) and above (y + 16) of it, as MultiArredoBlock places them. Every element belongs to the cell of
its centre: the script writes one model per part (<id>_<k>.json, moved back into 0..16), a blockstate with every
facing and part, a loot table that drops the piece from part 0 only, and an inventory model with the whole piece
scaled down to fit the item slot. The pieces that open and close have exports of their own for either state (LOOKS),
split the same way into <export>_<k>.json, and their blockstate has the open property too; a state drawn in more than
one way (shutters shut or left ajar) gives the game a weighted choice, made by the place where the piece stands.

Pieces in several paints (PAINTS) are drawn once, in the first of them: the others are models that only change the
texture of those. What stands inside the houses has its own list, tools/arredi_interni.py: from it come
the parts, the paints, what can be switched on (a click: the property "lit"), the windows that light up (WINDOWS), the names, and data/trapani_mafia/arredi/
interni.json, from which the mod registers those blocks. Railings (JOINED) are drawn whole, and split by the first word of their elements' names: "fronte"
always, "est" and "ovest" where the balcony ends. Pilasters (STAGES) have an export for each value of a property.
"""
import json
import os
import shutil
import subprocess
import sys
import tempfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arredi_interni as interni  # noqa: E402
import facce  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, "art", "blockbench")
RES = os.path.join(ROOT, "src", "features", "arredi", "main", "resources")
ASSETS = os.path.join(RES, "assets", "trapani_mafia")
FACINGS = {"north": 0, "east": 90, "south": 180, "west": 270}

# block id -> element name -> light_emission (0..15)
GLOW = {
    "lumino_votivo": {"vetro": 12},
    **{k + "_canale" + p: {"schermo": 12} for k in ("televisore", "tv_tubo") for p in ("", "_tg", "_meteo", "_partita", "_film", "_strada")},
    "frigo_bibite": {"corpo": 4},
    "distributore_automatico": {"vetrina": 11, "insegna": 13, "pannello": 6},
    "bacheca_parrocchia": {"lume": 12, "quadro": 3},
    "quadara": {"fuoco_a": 14, "fuoco_b": 14}, "presepe_paese": {"lume": 14, "finestra_0": 12, "finestra_1": 12, "finestra_2": 12, "finestra_3": 12}, "presepe_mare": {"lume": 14}, "presepe_pane": {"lume": 14, "bocca": 14},
    "pentolone_sagra": {"fiamma_a": 13, "fiamma_b": 13},
    "luminaria_palo": {"luci_%d" % k: 15 for k in range(4)},
    "luminaria_fila": {"lucine": 15},
    "luminaria_rosone": {"ruota_%d%d" % (x, y): 15 for x in range(3) for y in range(3)},
    "vetrina_tavola_calda": {"merce": 10},
    "forno_pane": {"bocca": 10},
    "candeliere_votivo": {"fiamma_%d%d" % (k, j): 15 for k in range(3) for j in range(4) if (j * 2 + k) % 4 != 3},
    "lanterna_a_muro": {"vetri": 15},
    "banchetto_calia": {"lucine": 15},
    "casetta_natale": {"ghirlanda": 13},
    "faro_palco": {"vetro": 15},
    "transenna": {"lampada": 13},
    "croce_farmacia": {"luci_ovest": 15, "luci_est": 15},
    "lampara": {"vetro": 15},
    "lampione_storico": {"vetri": 15},
    "lanterna_braccio": {"vetri": 15},
    "lampione_pastorale": {"lampada_p6": 15},
    "torre_faro": {"lampada_%d_p13" % k: 15 for k in range(6)},
    "lampione_moderno": {"vetro": 15},
    "quadrante_ore": {"faccia_%d%d" % (r, c): 11 for r in range(3) for c in range(3)},
    "quadrante_data": {"faccia_%d%d" % (r, c): 11 for r in range(3) for c in range(3)},
    "orologio_stazione": {"faccia": 11},
    "lampione_grande": {"vetri_centro": 15, "vetri_est": 15, "vetri_ovest": 15, "vetri_sud": 15, "vetri_nord": 15},
}

# block id -> {dx, dy} of every part (east and up of part 0, in the model drawn facing north); keep in step with
# the offsets given to MultiArredoBlock in ArrediFeature
DIAL = [(dx, dy) for dy in range(3) for dx in range(3)]
MULTI = {
    "quadrante_ore": DIAL,
    "quadrante_data": DIAL,
    "quadrante_sole": DIAL,
    "quadrante_luna": DIAL,
    "rosone": DIAL,
    "orologio_stazione": [(0, 0), (1, 0), (0, 1), (1, 1)],
    "statua_nicchia": [(0, 0), (0, 1)],
    "fontana_saturno": [(0, k) for k in range(5)],
    "fontana_tritone": [(0, k) for k in range(4)],
    "statua_re": [(0, k) for k in range(4)],
    "busto_pietra": [(0, 0), (0, 1)],
    "lampione_storico": [(0, 0), (0, 1), (0, 2), (0, 3), (0, 4)],
    "lampione_moderno": [(0, 0), (0, 1), (0, 2), (0, 3), (0, 4), (0, 5), (0, 6), (0, 7)],
    "lampione_grande": [(0, k) for k in range(10)],
    "fontana_venere": [(0, k) for k in range(5)],
    "antenna_tetto": [(0, 0), (0, 1)],
    "panchina_villa": [(0, 0), (1, 0)],
    "persiana": [(0, 0), (0, 1)],
    "serranda": [(0, 0), (0, 1), (0, 2)],
    "portone_palazzo": [(0, 0), (1, 0), (0, 1), (1, 1), (0, 2), (1, 2)],
    "finestra": [(0, 0), (0, 1)],
    "portafinestra": [(0, 0), (0, 1), (0, 2)],
    "finestra_inferriata": [(0, 0), (0, 1)],
    "finestra_moderna": [(0, 0), (1, 0)],
    "portafinestra_moderna": [(0, 0), (1, 0), (0, 1), (1, 1)],
    "portafinestra_stretta": [(0, 0), (0, 1)],
    "stenditoio_terrazza": [(0, 0), (1, 0), (0, 1), (1, 1)],
}

# pieces that open and close, most of them of several blocks: model -> its exports closed and open, each with the weight of the game's choice
LOOKS = {
    "persiana": ([("persiana", 1)], [("persiana_aperta", 1)]),
    "paratoia": ([("paratoia", 1)], [("paratoia_aperta", 1)]),
    "serranda": ([("serranda", 1)], [("serranda_aperta", 1)]),
    "portone_palazzo": ([("portone_palazzo", 1)], [("portone_palazzo_aperto", 1)]),
    "finestra": ([("finestra", 3), ("finestra_accostata", 2)], [("finestra_aperta", 4), ("finestra_socchiusa", 1)]),
    "portafinestra": ([("portafinestra", 3), ("portafinestra_accostata", 2)], [("portafinestra_aperta", 1)]),
    "finestra_moderna": ([("finestra_moderna", 1)], [("finestra_moderna_aperta", 3), ("finestra_moderna_mezza", 2)]),
    "portafinestra_moderna": ([("portafinestra_moderna", 2), ("portafinestra_moderna_mezza", 1)], [("portafinestra_moderna_aperta", 1)]),
    "finestra_stretta": ([("finestra_stretta", 1)], [("finestra_stretta_aperta", 3), ("finestra_stretta_mezza", 2)]),
    "portafinestra_stretta": ([("portafinestra_stretta", 2), ("portafinestra_stretta_mezza", 1)], [("portafinestra_stretta_aperta", 1)]),
    # the washing: hung out, and taken in when it blows or rains
    "stendibiancheria": ([("stendibiancheria", 1)], [("stendibiancheria_vuoto", 1)]),
    "stenditoio_terrazza": ([("stenditoio_terrazza", 1)], [("stenditoio_terrazza_vuoto", 1)]),
    # the umbrella of a lido: rolled at night, open by day
    "ombrellone_lido": ([("ombrellone_lido_chiuso", 1)], [("ombrellone_lido", 1)]),
    # the curtain of beads before a door: hanging, and tied to a side
    "tenda_perline": ([("tenda_perline", 1)], [("tenda_perline_aperta", 1)]),
}

# the cell that takes every element within its reach, for the models with more than one look: the game chooses the look of
# each block by itself, so what changes must belong to one of them
HEART = {"finestra": (0, 1), "portafinestra": (0, 1), "finestra_moderna": (1, 0), "portafinestra_moderna": (1, 1), "portafinestra_stretta": (0, 1)}

# the export shown in the hand, where it is not the first of the closed ones
ICON = {"ombrellone_lido": "ombrellone_lido", "finestra": "finestra_aperta", "portafinestra": "portafinestra_aperta", "finestra_moderna": "finestra_moderna_aperta",
        "portafinestra_moderna": "portafinestra_moderna_mezza", "finestra_stretta": "finestra_stretta_aperta",
        "portafinestra_stretta": "portafinestra_stretta_mezza"}

# models in several paints: model -> (the stem of its texture, the paints); the block is <model>_<paint>, the drawing has the first
PAINTS = {
    "finestra": ("finestra", ["verde", "marrone", "grigia"]),
    "portafinestra": ("finestra", ["verde", "marrone", "grigia"]),
    "finestra_moderna": ("finestra_moderna", ["bianca", "marrone", "grigia"]),
    "portafinestra_moderna": ("finestra_moderna", ["bianca", "marrone", "grigia"]),
    "finestra_stretta": ("finestra_moderna", ["bianca", "marrone", "grigia"]),
    "portafinestra_stretta": ("finestra_moderna", ["bianca", "marrone", "grigia"]),
    "tenda_sole": ("tenda_sole", ["verde", "arancio", "azzurra", "rossa"]),
}

# what stands inside: its parts, paints and lights are in the catalogue
for _name, _piece in interni.PIECES.items():
    if "parts" in _piece:
        MULTI[_name] = _piece["parts"]
    if "paints" in _piece:
        PAINTS[_name] = _piece["paints"]

# the windows that light up in the evening (NC-15), with the property "lit": the panes turn warm and glow, the curtains and the
# goods too, and shutters that are down let the light out in thin lines between their slats
WINDOWS = {"finestra", "portafinestra", "finestra_moderna", "portafinestra_moderna", "finestra_stretta", "portafinestra_stretta", "finestra_inferriata", "finestra_scala",
           "vetrina_strada", "vetrina_strada_vera"}
GLOWING = (("vetromattoni", 13), ("tend", 12), ("merce", 11))

# railings that join along a balcony (RinghieraBlock)
JOINED = ["ringhiera_dritta", "ringhiera_moderna", "ringhiera_panciuta", "parapetto_muratura", "parapetto_vetro", "veranda_bassa", "veranda_alta"]

# block id -> (property, its values): an export for each, <id>_<value>
STAGES = {"lesena": ("tratto", ["base", "fusto", "capitello"]), "pilastro_portico": ("tratto", ["base", "fusto", "capitello"]),
          "ponteggio": ("tratto", ["base", "fusto", "capitello"]), "ponteggio_telo": ("tratto", ["base", "fusto", "capitello"]),
          "fune_argano": ("tratto", ["base", "fusto", "capitello"])}

# the lamps of the traffic light: which are on in each of its states (the elements <lamp>_on and <lamp>_off of the model)
LAMPS = {"spento": set(), "rosso": {"rosso", "pedone_verde"}, "giallo": {"giallo", "pedone_rosso"}, "verde": {"verde", "pedone_rosso"}}

# the elements that glow when the board of a shop is lit
BOARD_LIGHTS = {"fronte_pannello": 15, "fronte_vetro": 15, "faccia": 14}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    free = data.get("facce") if isinstance(data, dict) else None
    text = json.dumps(data if free is None else {k: v for k, v in data.items() if k != "facce"}, ensure_ascii=False, indent=2)
    if free is not None:  # a face a line, or the file would have a line for every number
        text = text[:-2] + ',\n  "facce": [' + ",".join("\n    " + json.dumps(f, separators=(",", ":")) for f in free) + "\n  ]\n}"
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(text + "\n")


def textures_of(model):
    textures = {}
    for key, name in model.get("textures", {}).items():
        name = name.split(":")[-1].split("/")[-1]
        textures[key] = "trapani_mafia:block/arredi/" + name
        png = os.path.join(ART, "textures", name + ".png")
        if os.path.exists(png):
            dst = os.path.join(ASSETS, "textures", "block", "arredi", name + ".png")
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copyfile(png, dst)
    if textures:
        textures.setdefault("particle", next(iter(textures.values())))
    return textures


def doubles():
    """A name used twice in arredi_interni.py: the second would quietly take the place of the first, and its texture too."""
    import ast
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "arredi_interni.py"), encoding="utf-8") as f:
        tree = ast.parse(f.read())
    for node in ast.walk(tree):
        if isinstance(node, ast.Dict):
            keys = [k.value for k in node.keys if isinstance(k, ast.Constant)]
            twice = sorted({k for k in keys if keys.count(k) > 1}, key=str)
            if twice:
                raise SystemExit("arredi_interni.py: twice the same name: %s" % twice)


def project(name):
    """The Blockbench project a model comes from, under art/blockbench."""
    for folder in ("quotidiano", "ombre", "sedi", "architettura", "cancelli", "nave", "usci", "canali", "scalo", "velocita", "camposanto", "capannoni", "cava", "maiolica", "egadi", "agenzia", "vetrine", "sera", "quartiere", "compleanno", "officina", "giornate", "arredi", "interni", "botteghe", "mercato", "palasport", "soccorso", "fiocchi", "traslochi", "friggitoria", "cumuli", "operatore", "acqua", "pulizia", "potature", "cimitero", "ztl", "carburante", "bici", "corrieri", "posta", "industria", "quartieri", "cantiere", "lavori", "protezione", "paese", "estate", "filiere", "banchi", "marmo", "festa", "sagra", "casa", "commercio", "parrocchia", "oratorio", "presepi", "politica", "orto", "dispensa", "podere", "terra", "vendere", "sanita", "sanita_fuori", "sanita_strada", "sanita_cura", "sanita_piazza", "soccorsi", "pompieri", "caserma", "bosco", "ricerca", "mare", "esercitazioni", "prevenzione", "strada", "spiaggia", "monumenti", "palazzi", "forze", "campo", "cielo", "poligono", "tiro", "silvestro_pezzi"):
        if os.path.exists(os.path.join(ART, folder, name + ".bbmodel")):
            return folder + "/" + name + ".bbmodel"
    return "arredi/" + name + ".bbmodel"


def finish(model, name, elements, textures, faces=None):
    """The model of the game: without "elements" where a part of a big piece has nothing of its own to show. Where the piece has been made of free faces as well (tools/gen_facce.py) the game draws
    those, by the type written in it (FacceModel), and the boxes are for whoever cannot."""
    out = {}
    free = model.get("facce")
    if free is not None:
        out["fabric:type"] = "trapani_mafia:facce"
        textures = dict(textures, facce=PREFIX + free["foglio"])
        png = free["foglio"] + ".png"
        shutil.copyfile(os.path.join(ART, "textures", png), os.path.join(ASSETS, "textures", "block", "arredi", png))
    if "format_version" in model:
        out["format_version"] = model["format_version"]
    out["parent"] = "minecraft:block/block"
    out["credit"] = "Trapani Mafia Mod, made with Blockbench (art/blockbench/" + project(name) + ")"
    if "texture_size" in model:
        out["texture_size"] = model["texture_size"]
    if model.get("ambientocclusion") is False:
        out["ambientocclusion"] = False
    shown = {"#particle", "#facce"} | {face["texture"] for e in elements for face in e["faces"].values()}
    out["textures"] = {k: v for k, v in textures.items() if "#" + k in shown}
    if elements:
        out["elements"] = elements
    if free is not None:
        out["facce"] = [f[:21] for f in (free["facce"] if faces is None else faces)]
    return out


PREFIX = "trapani_mafia:block/arredi/"
written = {}  # what a model shows -> its name: parts alike are one file


def model_file(name, model):
    """Writes a model, or finds the one already written that shows the same."""
    key = json.dumps({k: v for k, v in model.items() if k != "credit"}, sort_keys=True)
    if key not in written:
        written[key] = name
        write(os.path.join(ASSETS, "models", "block", "arredi", name + ".json"), model)
    return PREFIX + written[key]


def painted(ref, stem, first, paint):
    """The model {@code ref} in another paint: a child of it that only changes the texture."""
    if paint == first:
        return ref
    name = ref[len(PREFIX):]
    with open(os.path.join(ASSETS, "models", "block", "arredi", name + ".json"), encoding="utf-8") as f:
        textures = json.load(f)["textures"]
    other = {k: PREFIX + stem + "_" + paint for k, v in textures.items() if v == PREFIX + stem + "_" + first}
    if "facce" in textures:  # the sheet of the faces is named after its paint too: telo_lido_chiuso_blu_facce
        sheet = textures["facce"][len(PREFIX):-len("_facce")]
        if not sheet.endswith("_" + first):
            raise SystemExit(name + ": the sheet " + sheet + " is not of the first paint, " + first)
        sheet = sheet[:-len(first)] + paint + "_facce"
        shutil.copyfile(os.path.join(ART, "textures", sheet + ".png"), os.path.join(ASSETS, "textures", "block", "arredi", sheet + ".png"))
        other["facce"] = PREFIX + sheet
    dst = os.path.join(ASSETS, "textures", "block", "arredi", stem + "_" + paint + ".png")
    shutil.copyfile(os.path.join(ART, "textures", stem + "_" + paint + ".png"), dst)
    return model_file(name + "_" + paint, {"parent": ref, "textures": other}) if other else ref


def paints(model_id):
    """The blocks made from a model: (block id, what turns a model of the drawing into that block's)."""
    if model_id not in PAINTS:
        return [(model_id, lambda ref: ref)]
    stem, colours = PAINTS[model_id]
    return [(model_id + "_" + c, lambda ref, c=c: painted(ref, stem, colours[0], c)) for c in colours]


def load(name, apart=True):
    with open(os.path.join(ART, "export", "block", "arredi", name + ".json"), encoding="utf-8") as f:
        model = json.load(f)
    if apart:
        facce.separa(model)  # not for the shapes one walks into: those are as they were drawn
        free = os.path.join(ART, "facce", name + ".facce.json")
        if os.path.exists(free):
            with open(free, encoding="utf-8") as f:
                model["facce"] = json.load(f)
    return model


def shapes(name):
    """The other shapes a piece comes in, <name>_1 and so on: heaps, boulders. The game chooses by the place."""
    found = [name]
    while os.path.exists(os.path.join(ART, "facce", "%s_%d.facce.json" % (name, len(found)))):
        found.append("%s_%d" % (name, len(found)))
    return found


def lighted(model):
    """The same window with somebody at home: see WINDOWS."""
    out = json.loads(json.dumps(model))
    keys = {v.split(":")[-1].split("/")[-1]: k for k, v in out["textures"].items() if k != "particle"}
    panes = keys.get("vetri")
    slits = []
    for e in out["elements"]:
        for word, light in GLOWING:
            if e["name"].startswith(word):
                e["light_emission"] = light
        if panes is not None and any(f["texture"] == "#" + panes for f in e["faces"].values()):
            e["light_emission"] = 15
            for f in e["faces"].values():
                f["texture"] = "#acceso"
        # a leaf that is shut, a blind that is down: the one in front, not the leaves folded back on the wall
        leaf = e["name"].startswith("persiana") and e["from"][2] > 0 or e["name"] == "telo"
        north = e["faces"].get("north")
        if leaf and north:
            z = min(e["from"][2], e["to"][2]) - 0.06
            slit = {"name": e["name"] + "_fessure", "from": [e["from"][0], e["from"][1], z], "to": [e["to"][0], e["to"][1], z], "light_emission": 11,
                    "faces": {"north": {"uv": north["uv"], "texture": "#fessure"}}}
            if "rotation" in e:
                slit["rotation"] = json.loads(json.dumps(e["rotation"]))
            slits.append(slit)
    out["elements"] += slits
    stem = next((k for k in keys if k.startswith("finestra")), "")
    out["textures"]["acceso"] = "trapani_mafia:block/arredi/vetri_accesi"
    out["textures"]["fessure"] = "trapani_mafia:block/arredi/" + ("fessure_avvolgibile" if "moderna" in stem else "fessure_persiana")
    return out


def item(block_id, ref):
    write(os.path.join(ASSETS, "items", block_id + ".json"), {"model": {"type": "minecraft:model", "model": ref}})


def glow(block_id, elements, lights=None):
    lights = GLOW.get(block_id, {}) if lights is None else lights
    for element in elements:
        if element.get("name") in lights:
            element["light_emission"] = lights[element["name"]]
    missing = set(lights) - {e.get("name") for e in elements}
    if missing:
        raise SystemExit(block_id + ": no element named " + ", ".join(sorted(missing)))


def moved(element, dx, dy, dz=0.0, scale=1.0, pivot=(0.0, 0.0, 0.0)):
    """The element scaled about pivot, then shifted by (dx, dy, dz)."""
    e = json.loads(json.dumps(element))

    def tr(p):
        return [round((p[0] - pivot[0]) * scale + pivot[0] + dx, 4),
                round((p[1] - pivot[1]) * scale + pivot[1] + dy, 4),
                round((p[2] - pivot[2]) * scale + pivot[2] + dz, 4)]

    e["from"] = tr(e["from"])
    e["to"] = tr(e["to"])
    if "rotation" in e and "origin" in e["rotation"]:
        e["rotation"]["origin"] = tr(e["rotation"]["origin"])
    return e


def loot(block_id, part_zero_only):
    """The loot table in the format of Minecraft 26.4: one "condition" object with a "type" (the old "conditions"
    list is ignored without a word, and a big piece would drop once for each of its parts)."""
    entry = {"type": "minecraft:item", "name": "trapani_mafia:" + block_id}
    if part_zero_only:
        entry["condition"] = {"type": "minecraft:match_block", "blocks": "trapani_mafia:" + block_id, "state": {"part": "0"}}
    write(os.path.join(RES, "data", "trapani_mafia", "loot_table", "blocks", block_id + ".json"), {
        "type": "minecraft:block",
        "pools": [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [entry], "rolls": 1}],
        "random_sequence": "trapani_mafia:blocks/" + block_id,
    })


def variant(ref, y):
    return {"model": ref, "y": y} if y else {"model": ref}


def whole(model_id, name, lights=None, ending="", lit=False, every=False):
    """The model of a piece of one block; with every, the models of all the shapes it comes in."""
    model = lighted(load(name)) if lit else load(name)
    ending += "_acceso" if lit else ""
    elements = model.get("elements", [])
    glow(model_id, elements, lights)
    bright(model_id, model, lights)
    refs = [model_file(name + ending, finish(model, name, elements, textures_of(model)))]
    for other in shapes(name)[1:]:
        with open(os.path.join(ART, "facce", other + ".facce.json"), encoding="utf-8") as f:
            refs.append(model_file(other + ending, finish(dict(model, facce=json.load(f)), name, elements, textures_of(model))))
    return refs if every and len(refs) > 1 else refs[0]


def bright(block_id, model, lights=None):
    """The faces of the groups that glow, as {@code glow} does with the boxes: by the same names."""
    lights = GLOW.get(block_id, {}) if lights is None else lights
    for f in model["facce"]["facce"] if "facce" in model else ():
        f[20] = lights.get(f[21], f[20])


def sync_switched(model_id, switch):
    """What a click turns on and off: another export when lit (a television), or the same with some elements that glow (a lamp)."""
    off = whole(model_id, model_id, {}, "" if isinstance(switch, str) else "_spento")
    on = whole(model_id, switch, {}) if isinstance(switch, str) else whole(model_id, model_id, switch)
    for block_id, paint in paints(model_id):
        write(os.path.join(ASSETS, "blockstates", block_id + ".json"), {"variants": {
            "facing=" + f + ",lit=" + lit: variant(paint(ref), y) for f, y in FACINGS.items() for lit, ref in (("false", off), ("true", on))}})
        item(block_id, paint(on))
        loot(block_id, False)


# what hangs from a hand when a citizen, or a player, carries it: upright, the handle in the hand
HELD = {"valigia": {"thirdperson_righthand": {"rotation": [90, 0, 0], "translation": [0, 0, -6], "scale": [0.75, 0.75, 0.75]},
                    "thirdperson_lefthand": {"rotation": [90, 0, 0], "translation": [0, 0, -6], "scale": [0.75, 0.75, 0.75]},
                    "firstperson_righthand": {"rotation": [0, 20, 0], "translation": [0, -2, 0], "scale": [0.5, 0.5, 0.5]},
                    "firstperson_lefthand": {"rotation": [0, 20, 0], "translation": [0, -2, 0], "scale": [0.5, 0.5, 0.5]}}}


def sync_single(model_id):
    closed, opened = LOOKS.get(model_id, ([(model_id, 1)], None))

    def drawn(looks, lit=False):
        refs = []
        for name, weight in looks:
            made = whole(model_id, name, lit=lit, every=True)
            refs += [(made, weight)] if isinstance(made, str) else [(ref, weight) for ref in made]
        return refs[0][0] if len(refs) == 1 else refs

    states = [("", closed)] if opened is None else [(",open=false", closed), (",open=true", opened)]
    if model_id in WINDOWS:
        states = [(name + ",lit=" + word, drawn(looks, lit)) for name, looks in states for word, lit in (("false", False), ("true", True))]
    else:
        states = [(name, drawn(looks)) for name, looks in states]
    hand = whole(model_id, ICON.get(model_id, model_id))
    for block_id, paint in paints(model_id):
        write(os.path.join(ASSETS, "blockstates", block_id + ".json"),
              {"variants": {"facing=" + f + name: turned(refs, y, paint) for f, y in FACINGS.items() for name, refs in states}})
        ref = paint(hand)
        if model_id in HELD:
            ref = model_file(block_id + "_in_mano", {"parent": ref, "display": HELD[model_id]})
        item(block_id, ref)
        loot(block_id, False)


def split(model_id, model, parts, name, source=None):
    """One model per part (<name>_<k>.json): every element goes to the part whose cell holds its centre, or,
    for the leaves of an open shutter that lie beyond the piece, to the nearest part within a cell and a half. The third
    number of a part counts the cells towards whoever uses the piece: the foot of a bed."""
    parts = [tuple(p) + (0,) * (3 - len(p)) for p in parts]
    textures = textures_of(model)
    elements = model.get("elements", [])
    glow(model_id, elements)
    bright(model_id, model)
    by_part = {k: [] for k in range(len(parts))}
    faces = {k: [] for k in range(len(parts))}
    for f in model["facce"]["facce"] if "facce" in model else ():  # a face goes where its middle is, or to the part nearest to it
        mid = [sum(f[i:12:3]) / 4 for i in range(3)]
        k = min(range(len(parts)), key=lambda q: sum((mid[i] - 8 - 16 * parts[q][i] * (-1 if i == 2 else 1)) ** 2 for i in range(3)))
        dx, dy, dz = -16 * parts[k][0], -16 * parts[k][1], 16 * parts[k][2]
        faces[k].append([round(v + (dx, dy, dz)[i % 3], 3) if i < 12 else v for i, v in enumerate(f)])
    for element in elements:
        cx = (element["from"][0] + element["to"][0]) / 2.0
        cy = (element["from"][1] + element["to"][1]) / 2.0
        cz = (element["from"][2] + element["to"][2]) / 2.0
        cell = (int(cx // 16), int(cy // 16), -int(cz // 16) if any(p[2] for p in parts) else 0)
        heart = HEART.get(model_id)
        told = element["name"].rsplit("_p", 1)
        if len(told) == 2 and told[1].isdigit():
            cell = parts[int(told[1])]  # the name says the part, for what is drawn turned and stands elsewhere than its box
        elif heart and all(-16 <= element[c][i] - 16 * heart[i] <= 32 for c in ("from", "to") for i in (0, 1)):
            cell = heart + (0,)
        elif cell not in parts:
            near = min(parts, key=lambda c: (abs(cell[0] - c[0]) + abs(cell[1] - c[1]) + abs(cell[2] - c[2]), abs(cx - (16 * c[0] + 8)) + abs(cy - (16 * c[1] + 8))))
            if abs(cx - (16 * near[0] + 8)) > 24 or abs(cy - (16 * near[1] + 8)) > 24:
                raise SystemExit(model_id + ": element " + str(element.get("name")) + " is in cell " + str(cell)
                                 + ", too far from the piece")
            cell = near
        by_part[parts.index(cell)].append(moved(element, -16 * cell[0], -16 * cell[1], 16 * cell[2]))
    refs = []
    for k, part_elements in by_part.items():
        for e in part_elements:
            for corner in ("from", "to"):
                e[corner] = [-16 if -16.3 < v < -16 else 32 if 32 < v < 32.3 else v for v in e[corner]]  # the hundredths of facce.separa
                if any(v < -16 or v > 32 for v in e[corner]):
                    raise SystemExit(name + ": element " + str(e.get("name")) + " goes past -16..32 in part " + str(k))
        facce.rientra(part_elements)
        refs.append(model_file(name + "_" + str(k), finish(model, source or name, part_elements, textures, faces[k])))
    return refs


def state_of(model_id, looks, parts, lit=False):
    """The models of one state, part by part: a name, or (name, weight) pairs where the piece has more than one look. Only one
    part may change from look to look, for the game chooses block by block."""
    refs = [split(model_id, lighted(load(name)) if lit else load(name), parts, name + ("_acceso" if lit else "")) for name, _ in looks]
    out, changing = [], 0
    for k in range(len(parts)):
        here = [r[k] for r in refs]
        if len(set(here)) == 1:
            out.append(here[0])
        else:
            changing += 1
            out.append([(ref, weight) for ref, (_, weight) in zip(here, looks)])
    if changing > 1:
        raise SystemExit(model_id + ": more than one part changes between " + ", ".join(n for n, _ in looks))
    return out


def turned(ref, y, paint):
    """A variant of a blockstate, or the list of those among which the game chooses."""
    if isinstance(ref, str):
        return variant(paint(ref), y)
    return [dict(variant(paint(r), y), weight=w) for r, w in ref]


def sync_multi(model_id, model, parts):
    closed, opened = LOOKS.get(model_id, ([(model_id, 1)], None))
    states = [(",open=false", closed), (",open=true", opened)] if opened else [("", closed)]
    if model_id in WINDOWS:
        states = [(name + ",lit=" + word, state_of(model_id, looks, parts, lit)) for name, looks in states for word, lit in (("false", False), ("true", True))]
    else:
        states = [(name, state_of(model_id, looks, parts)) for name, looks in states]

    # the whole piece for the item slot: centred on the middle of the cell, at most 48 units on its long side
    icon = ICON.get(model_id, model_id)
    model = load(icon)
    textures = textures_of(model)
    elements = model.get("elements", [])
    glow(model_id, elements)
    lo = [min(min(e["from"][i], e["to"][i]) for e in elements) for i in range(3)]
    hi = [max(max(e["from"][i], e["to"][i]) for e in elements) for i in range(3)]
    size = max(hi[i] - lo[i] for i in range(3))
    scale = min(1.0, 48.0 / size)
    centre = [(lo[i] + hi[i]) / 2.0 for i in range(3)]
    bright(model_id, model)
    small = [[round((v - centre[i % 3]) * scale + 8, 3) if i < 12 else v for i, v in enumerate(f)] for f in model["facce"]["facce"]] if "facce" in model else None
    inventory = finish(model, icon, [moved(e, 8 - centre[0], 8 - centre[1], 8 - centre[2], scale, centre) for e in elements], textures, small)
    if facce.separa(inventory):  # made smaller, two faces a hundredth apart are one again
        for e in inventory["elements"]:
            for end in ("from", "to"):
                e[end] = [min(32, max(-16, v)) for v in e[end]]
        facce.rientra(inventory["elements"])
    gui = round(min(0.625, 0.625 * 16.0 / (size * scale)) * 1.25, 3)
    inventory["display"] = {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [gui, gui, gui]}}
    hand = model_file(model_id + "_inventario", inventory)

    for block_id, paint in paints(model_id):
        variants = {}
        for k in range(len(parts)):
            for f, y in FACINGS.items():
                for name, refs in states:
                    variants["facing=" + f + name + ",part=" + str(k)] = turned(refs[k], y, paint)
        write(os.path.join(ASSETS, "blockstates", block_id + ".json"), {"variants": variants})
        item(block_id, paint(hand))
        loot(block_id, True)


def sync_joined(block_id, model):
    """A railing: its front, and its sides where the balcony ends."""
    textures = textures_of(model)
    elements = model.get("elements", [])
    refs = {}
    for piece in ("fronte", "ovest", "est"):
        mine = [e for e in elements if e["name"].split("_")[0] == piece]
        if not mine:
            raise SystemExit(block_id + ": no element named " + piece)
        refs[piece] = model_file(block_id + "_" + piece, finish(model, block_id, mine, textures))
    cases = []
    for f, y in FACINGS.items():
        cases.append({"when": {"facing": f}, "apply": variant(refs["fronte"], y)})
        for end in ("ovest", "est"):
            cases.append({"when": {"facing": f, end: "true"}, "apply": variant(refs[end], y)})
    write(os.path.join(ASSETS, "blockstates", block_id + ".json"), {"multipart": cases})
    item(block_id, model_file(block_id, finish(model, block_id, elements, textures)))
    loot(block_id, False)


def sync_stages(block_id):
    prop, values = STAGES[block_id]
    variants = {}
    for value in values:
        name = block_id + "_" + value
        model = load(name)
        ref = model_file(name, finish(model, name, model.get("elements", []), textures_of(model)))
        for f, y in FACINGS.items():
            variants["facing=" + f + "," + prop + "=" + value] = variant(ref, y)
    write(os.path.join(ASSETS, "blockstates", block_id + ".json"), {"variants": variants})
    item(block_id, ref)
    loot(block_id, False)


def sync_board(model_id):
    """The board of a shop: a metre of it, its heads where it ends, lit or not."""
    model = load(model_id)
    textures = textures_of(model)
    refs = {}
    for piece in ("fronte", "ovest", "est"):
        mine = [e for e in model["elements"] if e["name"].split("_")[0] == piece]
        refs[piece] = model_file(model_id + "_" + piece, finish(model, model_id, mine, textures))
        if piece == "fronte":
            bright = [dict(e, light_emission=BOARD_LIGHTS[e["name"]]) if e["name"] in BOARD_LIGHTS else e for e in mine]
            refs["acceso"] = model_file(model_id + "_fronte_acceso", finish(model, model_id, bright, textures))
    hand = model_file(model_id, finish(model, model_id, model["elements"], textures))
    for block_id, paint in paints(model_id):
        cases = []
        for f, y in FACINGS.items():
            cases.append({"when": {"facing": f, "lit": "false"}, "apply": variant(paint(refs["fronte"]), y)})
            cases.append({"when": {"facing": f, "lit": "true"}, "apply": variant(paint(refs["acceso"]), y)})
            for end in ("ovest", "est"):
                cases.append({"when": {"facing": f, end: "true"}, "apply": variant(paint(refs[end]), y)})
        write(os.path.join(ASSETS, "blockstates", block_id + ".json"), {"multipart": cases})
        item(block_id, paint(hand))
        loot(block_id, False)


def sync_parapet(model_id):
    """A parapet that goes on to its four sides: the pillar where it stands, and towards each side that goes on the pipes, drawn to the north."""
    model = load(model_id)
    textures = textures_of(model)
    refs = {piece: model_file(model_id + "_" + piece, finish(model, model_id, [e for e in model["elements"] if e["name"].split("_")[0] == piece], textures)) for piece in ("pilastro", "tubo")}
    hand = model_file(model_id, finish(model, model_id, model["elements"], textures))
    cases = [{"when": {"pilastro": "true"}, "apply": variant(refs["pilastro"], 0)}]
    cases += [{"when": {f: "true"}, "apply": variant(refs["tubo"], y)} for f, y in FACINGS.items()]
    write(os.path.join(ASSETS, "blockstates", model_id + ".json"), {"multipart": cases})
    item(model_id, hand)
    loot(model_id, False)


def sync_bed(model_id):
    """A flower bed as large as one likes: the earth everywhere, the kerb, drawn to the north, on the sides where it does not go on."""
    model = load(model_id)
    textures = textures_of(model)
    refs = {piece: model_file(model_id + "_" + piece, finish(model, model_id, [e for e in model["elements"] if e["name"].split("_")[0] == piece], textures)) for piece in ("terra", "bordo")}
    hand = model_file(model_id, finish(model, model_id, model["elements"], textures))
    cases = [{"apply": variant(refs["terra"], 0)}] + [{"when": {f: "false"}, "apply": variant(refs["bordo"], y)} for f, y in FACINGS.items()]
    write(os.path.join(ASSETS, "blockstates", model_id + ".json"), {"multipart": cases})
    item(model_id, hand)
    loot(model_id, False)


def sync_lamps(model_id, parts):
    """The traffic light: the same piece with other lamps on."""
    model = load(model_id)
    states = {}
    for state, lit in LAMPS.items():
        mine = []
        for e in model["elements"]:
            words = e["name"].split("_")
            way = next((w for w in ("on", "off") if w in words), None)
            lamp = e["name"].split("_" + way)[0] if way else None
            if way is None or (way == "on") == (lamp in lit):
                mine.append(dict(e, light_emission=15) if way == "on" else e)
        states[state] = split(model_id, dict(model, elements=mine), parts, model_id + "_" + state, model_id)
    variants = {"facing=" + f + ",luce=" + state + ",part=" + str(k): variant(refs[k], y)
                for k in range(len(parts)) for f, y in FACINGS.items() for state, refs in states.items()}
    sync_multi(model_id, dict(model), parts)  # for the piece in the hand and its loot
    write(os.path.join(ASSETS, "blockstates", model_id + ".json"), {"variants": variants})


def sync_number(model_id):
    """The number of a house: the tile, and a digit for each of its places, which are others when the digits are one, two or three."""
    model = load(model_id)
    textures = textures_of(model)

    def ref(names, name):
        return model_file(name, finish(model, model_id, [e for e in model["elements"] if e["name"] in names], textures))
    tile = ref({"fondo"}, model_id + "_fondo")
    digit = {(count, place, n): ref({"cifra_%d%d_%d" % (count, place, n)}, "%s_%d%d_%d" % (model_id, count, place, n))
             for count in (1, 2, 3) for place in range(count) for n in range(10)}
    some, tens = "|".join(str(n) for n in range(1, 10)), "|".join(str(n) for n in range(10))
    cases = []
    for f, y in FACINGS.items():
        cases.append({"when": {"facing": f}, "apply": variant(tile, y)})
        for n in range(10):
            d = str(n)
            cases.append({"when": {"facing": f, "centinaia": "0", "decine": "10", "unita": d}, "apply": variant(digit[1, 0, n], y)})
            cases.append({"when": {"facing": f, "centinaia": "0", "decine": d}, "apply": variant(digit[2, 0, n], y)})
            cases.append({"when": {"facing": f, "centinaia": "0", "decine": tens, "unita": d}, "apply": variant(digit[2, 1, n], y)})
            if n:
                cases.append({"when": {"facing": f, "centinaia": d}, "apply": variant(digit[3, 0, n], y)})
            cases.append({"when": {"facing": f, "centinaia": some, "decine": d}, "apply": variant(digit[3, 1, n], y)})
            cases.append({"when": {"facing": f, "centinaia": some, "unita": d}, "apply": variant(digit[3, 2, n], y)})
    write(os.path.join(ASSETS, "blockstates", model_id + ".json"), {"multipart": cases})
    item(model_id, ref({"fondo", "cifra_20_1", "cifra_21_2"}, model_id))
    loot(model_id, False)


def sync(model_id):
    model = load(model_id)
    switch, made = (interni.PIECES.get(model_id, {}).get(k) for k in ("switch", "made"))
    if made == "balaustra":
        sync_parapet(model_id)
    elif made == "aiuola":
        sync_bed(model_id)
    elif made == "insegna":
        sync_board(model_id)
    elif made == "bandiera":
        sync_switched(model_id, {"faccia": BOARD_LIGHTS["faccia"]})
    elif made == "semaforo":
        sync_lamps(model_id, MULTI[model_id])
    elif made == "civico":
        sync_number(model_id)
    elif switch:
        sync_switched(model_id, switch)
    elif model_id in MULTI:
        sync_multi(model_id, model, MULTI[model_id])
    elif model_id in JOINED:
        sync_joined(model_id, model)
    else:
        sync_single(model_id)
    return model_id


def boxes(name, piece):
    """The shape of each cell of a piece: the box round what its model has there, or the one the catalogue gives."""
    parts = [tuple(p) + (0,) * (3 - len(p)) for p in piece.get("parts", [(0, 0, 0)])]
    given = piece.get("shape")
    if given and isinstance(given[0], list):
        return given
    solid = [given[:3] + given[3:]] if given else [
        [min(e["from"][i], e["to"][i]) for i in range(3)] + [max(e["from"][i], e["to"][i]) for i in range(3)]
        for e in load(name, False)["elements"] if piece.get("soft") or min(abs(e["from"][i] - e["to"][i]) for i in range(3)) > 0.2]
    out = []
    tall = max(p[1] for p in parts)
    for dx, dy, dz in parts:
        if (dx, dy) in piece.get("voids", {}):  # a cell one goes through: nothing in it but a strip up there
            out.append(piece["voids"][(dx, dy)])
            continue
        cell = [16 * dx, 16 * dy, -16 * dz]
        # what stands a little higher than its last cell is still of that cell, as the fences of the game are
        top = 24 if dy == tall else 16
        inside = []
        for b in solid:
            lo = [max(b[i] - cell[i], 0) for i in range(3)]
            hi = [min(b[3 + i] - cell[i], top if i == 1 else 16) for i in range(3)]
            if all(hi[i] - lo[i] > 0.15 for i in range(3)):
                inside.append(lo + hi)
        if not inside:
            inside = [[0, 0, 0, 16, 16, 16]]
        out.append([round(f(b[i] for b in inside), 2) for f, r in ((min, range(3)), (max, range(3, 6))) for i in r])
    return out


def catalogue():
    """The list of the pieces of the inside, for the mod and for the generator, and their names."""
    pieces = []
    words = [{}, {}, {}]
    for name, piece in interni.PIECES.items():
        for block_id, paint in interni.blocks(name):
            entry = {"id": block_id, "sound": piece["sound"], "hard": piece.get("hard", 1), "parts": [list(p) for p in piece.get("parts", [(0, 0, 0)])], "boxes": boxes(name, piece)}
            for key in ("light", "seat"):
                if key in piece:
                    entry[key] = piece[key]
            if "switch" in piece:
                entry["switch"] = True
            if name in WINDOWS:
                entry["window"] = True
            for key in ("soft", "walk", "hidden"):
                if piece.get(key):
                    entry[key] = True
            if "made" in piece:
                entry["made"] = piece["made"]
            if "text" in piece:
                strip = piece["text"]
                entry["text"] = {"part": strip.get("part", 0), "at": list(strip["at"]), "size": list(strip["size"]), "ink": strip["ink"], "font": strip["font"]}
                if strip.get("bright"):
                    entry["text"]["bright"] = True
                if strip.get("words"):
                    entry["text"]["words"] = list(strip["words"])
                if "back" in strip:
                    entry["text"]["back"] = strip["back"]
            pieces.append(entry)
            for k, word in enumerate(interni.names(name, paint)):
                words[k]["block.trapani_mafia." + block_id] = word
    path = os.path.join(RES, "data", "trapani_mafia", "arredi", "interni.json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write('{"pieces": [\n' + ",\n".join("  " + json.dumps(p) for p in pieces) + "\n]}\n")
    for lang, entries in zip(("it_it", "en_us", "scn_it"), words):
        path = os.path.join(os.path.dirname(RES), "lang", lang + ".json")
        with open(path, encoding="utf-8") as f:
            text = f.read().rstrip()
        known = json.loads(text)
        for key, word in entries.items():
            if key in known and known[key] != word:
                text = text.replace(json.dumps(key) + ": " + json.dumps(known[key], ensure_ascii=False), json.dumps(key) + ": " + json.dumps(word, ensure_ascii=False))
        more = [(k, v) for k, v in entries.items() if k not in known]
        if more:
            text = text[:-1].rstrip() + "," + "".join("\n\t%s: %s," % (json.dumps(k), json.dumps(v, ensure_ascii=False)) for k, v in more)[:-1] + "\n}"
        json.loads(text)
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(text + "\n")
    return len(pieces)


def main():
    doubles()
    folder = os.path.join(ART, "export", "block", "arredi")
    others = {name for looks in LOOKS.values() for state in looks for name, _ in state} - set(LOOKS)
    others |= {block + "_" + value for block, (_, values) in STAGES.items() for value in values}
    others |= {p["switch"] for p in interni.PIECES.values() if isinstance(p.get("switch"), str)}
    done = [sync(f[:-5]) for f in sorted(os.listdir(folder)) if f.endswith(".json") and f[:-5] not in others]
    for block in STAGES:
        sync_stages(block)
        done.append(block)
    print("synced:", len(done), "models;", catalogue(), "pieces of the inside")
    print("models:", len(written))


if __name__ == "__main__":
    # the models are written again from nothing: a piece that cannot be cut stops here, and those of before come back
    models = os.path.join(ASSETS, "models", "block", "arredi")
    before = os.path.join(tempfile.mkdtemp(prefix="arredi-"), "arredi")
    if os.path.isdir(models):
        shutil.move(models, before)
    try:
        main()
    except BaseException:
        shutil.rmtree(models, ignore_errors=True)
        shutil.move(before, models)
        raise
    shutil.rmtree(os.path.dirname(before), ignore_errors=True)
    # what comes after every generator: drawings with sides that sixteen divides, no face that nobody sees
    here = os.path.dirname(os.path.abspath(__file__))
    subprocess.run([sys.executable, "-X", "utf8", os.path.join(here, "sedici.py"), "fai"], check=True)
    subprocess.run([sys.executable, "-P", "-E", os.path.join(here, "facce_nascoste.py")], check=True)
