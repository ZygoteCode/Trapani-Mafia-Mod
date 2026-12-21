#!/usr/bin/env python3
"""
What grows in the open country takes a colour of its own from the game (phase 20 [PV-15]): white, that is as it is painted, and black where a fire has passed, then green again
(client: Bruciato). The models that gen_colture.py and gen_verde_textures.py write have no such mark: this puts it on every face of the wild plants, of the wheat, of the leaves
and of the bare earth. To be run after them; running it twice changes nothing.

    python tools/tinte_fuoco.py
"""
import glob
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODELS = os.path.join(ROOT, "src", "features", "world", "main", "resources", "assets", "trapani_mafia", "models", "block")
PLANTS = ("colture/lentisco", "colture/timo_", "colture/euforbia_", "colture/agave", "colture/ficodindia_", "colture/grano_", "colture/sulla_", "colture/canna", "verde/palma_nana")
# the plants of the game itself that have no such mark: the same pictures on the models of it that have one (the mod's own copy, in assets/minecraft)
GAME = {"short_dry_grass": "tinted_cross", "tall_dry_grass": "tinted_cross", "poppy": "tinted_cross", "dandelion": "tinted_cross", "oxeye_daisy": "tinted_cross", "allium": "tinted_cross", "coarse_dirt": "leaves"}
CUBES = ("verde/foglie_olivo", "verde/foglie_pino", "verde/foglie_agrumi", "verde/foglie_oleandro", "colture/terra_rossa", "colture/terra_bruna")


def main():
    done = 0
    for path in sorted(glob.glob(os.path.join(MODELS, "*", "*.json"))):
        name = os.path.relpath(path, MODELS).replace("\\", "/")[:-5]
        with open(path, encoding="utf-8") as f:
            text = f.read()
        model = json.loads(text)
        if name in CUBES and model.get("parent") == "minecraft:block/cube_all":
            model["parent"] = "minecraft:block/leaves"  # the same cube, that takes a colour
        elif any(name.startswith(p) for p in PLANTS):
            for e in model.get("elements", []):
                for face in e["faces"].values():
                    face["tintindex"] = 0
        else:
            continue
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(model, f, ensure_ascii=False, separators=(",", ":"))
        done += 1
    own = os.path.join(ROOT, "src", "features", "world", "main", "resources", "assets", "minecraft", "models", "block")
    os.makedirs(own, exist_ok=True)
    for name, parent in GAME.items():
        with open(os.path.join(own, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"parent": "minecraft:block/" + parent, "textures": {"cross" if parent == "tinted_cross" else "all": "minecraft:block/" + name}}, f)
        done += 1
    print(done, "models take the colour of the ground they stand on")


if __name__ == "__main__":
    main()
