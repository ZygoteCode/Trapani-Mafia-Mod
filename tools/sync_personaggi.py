#!/usr/bin/env python3
"""
Brings the characters' accessories made in Blockbench into the mod (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, A-01...).

    python -P -E tools/sync_personaggi.py

For every item model exported by the Blockbench MCP into art/blockbench/export/item/<id>.json it writes, in
src/features/personaggi/main/resources/assets/trapani_mafia:
  models/item/<id>.json   the model, its texture pointing at trapani_mafia:item/<id>, with minecraft:block/block as
                          parent and the display of an accessory: centred in the item slot, on the head as it is
                          (Minecraft draws a head item 1.25 times the head: the model's 0..16 cube covers the head with
                          room around it, the cap sits on top of it)
  items/<id>.json         the item uses that model
The textures are drawn by tools/gen_personaggi_textures.py and by tools/gen_accessori.py, which has the displays of its own things.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import facce  # noqa: E402
from gen_accessori import DISPLAY as OTHERS  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
EXPORT = os.path.join(ROOT, "art", "blockbench", "export", "item")
ASSETS = os.path.join(ROOT, "src", "features", "personaggi", "main", "resources", "assets", "trapani_mafia")

# the accessories held in the hand: the display of Minecraft's item/generated, so a model drawn flat in the XY plane,
# like a sprite in relief, is held, dropped and framed as a flat item is
HELD = {
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}

DISPLAY = {
    **OTHERS,
    "sgombro": HELD,
    "giornale": HELD,
    "ventaglio": HELD,
    "coppola": {
        "gui": {"rotation": [30, 225, 0], "translation": [0, -4.5, 0], "scale": [0.8, 0.8, 0.8]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, -6, 0], "scale": [0.5, 0.5, 0.5]},
        "fixed": {"rotation": [0, 0, 0], "translation": [0, -6, 0], "scale": [0.8, 0.8, 0.8]},
        "head": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    },
}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def sync(item_id):
    with open(os.path.join(EXPORT, item_id + ".json"), encoding="utf-8") as f:
        model = json.load(f)
    facce.separa(model)
    texture = "trapani_mafia:item/" + item_id
    out = {"format_version": model.get("format_version", "26.3"), "parent": "minecraft:block/block",
           "credit": "Trapani Mafia Mod, made with Blockbench (art/blockbench/personaggi/" + item_id + ".bbmodel)"}
    if "texture_size" in model:
        out["texture_size"] = model["texture_size"]
    out["textures"] = {key: texture for key in model.get("textures", {})}
    out["textures"]["particle"] = texture
    out["elements"] = model["elements"]
    if item_id in DISPLAY:
        out["display"] = DISPLAY[item_id]
    write(os.path.join(ASSETS, "models", "item", item_id + ".json"), out)
    write(os.path.join(ASSETS, "items", item_id + ".json"),
          {"model": {"type": "minecraft:model", "model": "trapani_mafia:item/" + item_id}})
    return item_id


if __name__ == "__main__":
    # those that end so are of tools/gen_oggetti.py, those whose project is not in the folder of the accessories of tools/gen_armi.py
    done = [sync(f[:-5]) for f in sorted(os.listdir(EXPORT)) if f.endswith(".json") and not f.endswith("_in_mano.json") and os.path.exists(os.path.join(ROOT, "art", "blockbench", "personaggi", f[:-5] + ".bbmodel"))]
    print("synced:", ", ".join(done))
