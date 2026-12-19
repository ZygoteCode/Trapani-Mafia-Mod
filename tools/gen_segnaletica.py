#!/usr/bin/env python3
"""
The paint of the streets (docs/studi/TRAPANI_FEDELTA_VISIVA.md, ST-06): lines twelve centimetres wide, white, blue and yellow, and the stripes
half a metre wide of the zebra crossings and of the stops, as a layer on the asphalt and no more as whole blocks of concrete.

    python -P -E tools/gen_segnaletica.py

A line goes where it goes, not along the blocks: each block says through which of eight places, and at which of twenty-four angles, it is
crossed (RigaBlock, Righe), and the pieces of one line touch. Writes textures, models, block states and the names, in
src/features/world/main.
"""
import json
import math
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WORLD = os.path.join(ROOT, "src", "features", "world", "main")
ASSETS = os.path.join(WORLD, "resources", "assets", "trapani_mafia")
MOD = "trapani_mafia:"
LOW = -1.8  # on the carriageway, two pixels under the pavements (StradaBlock)
ANGLES, PLACES = 12, 8  # of seven degrees and a half from 0 to 82.5; and the same turned by a right angle
# name: (width in pixels, paint, (Italian, English, Sicilian))
KINDS = {"riga_bianca": (2, "bianca", ("Riga bianca di strada", "White Road Line", "Riga janca di strata")), "riga_blu": (2, "blu", ("Riga blu dei parcheggi", "Blue Parking Line", "Riga blu dî parcheggi")),
         "riga_gialla": (2, "gialla", ("Riga gialla degli autobus", "Yellow Bus Line", "Riga giarna di l'autobus")),
         "striscia_bianca": (8, "bianca", ("Striscia bianca di strada", "White Road Stripe", "Striscia janca di strata")),
         "striscia_bianca_rossa": (8, "rossa", ("Striscia bianca e rossa di strada", "White and Red Road Stripe", "Striscia janca e russa di strata"))}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, separators=(",", ":"))
        f.write("\n")


def paint(name, colour, seed):
    """Worn paint: the asphalt shows through where the wheels pass."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            f = rng.uniform(0.9, 1.03)
            worn = rng.random() < 0.07
            img.putpixel((x, y), (0, 0, 0, 0) if worn else tuple(min(255, round(c * f)) for c in colour) + (255,))
    path = os.path.join(ASSETS, "textures", "block", "segnaletica", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def model(width, angle, place, red=False):
    """The piece of a line through a block: along z and then turned about the middle of the block, as long as the block is across there."""
    turn = math.radians(angle)
    beyond = (16 / max(math.cos(turn), math.sin(turn)) - 16) / 2
    middle = 8 + (2 * place - 7)
    strips = [(middle - width / 2, middle + width / 2, "riga")]
    if red:  # the gap up to the next stripe, filled with red
        strips.append((middle + width / 2, middle + width / 2 + 8, "rossa"))
    return {"ambientocclusion": False, "textures": {"particle": MOD + "block/segnaletica/bianca", "riga": MOD + "block/segnaletica/bianca"} | ({"rossa": MOD + "block/segnaletica/rossa"} if red else {}),
            "elements": [{"from": [round(x0, 3), LOW, round(-beyond, 3)], "to": [round(x1, 3), LOW, round(16 + beyond, 3)], "rotation": {"origin": [8, LOW, 8], "axis": "y", "angle": angle},
                          "faces": {"up": {"uv": [0, 0, round(x1 - x0, 3), 16], "texture": "#" + paint}}} for x0, x1, paint in strips]}


if __name__ == "__main__":
    paint("bianca", (226, 226, 220), 606)
    paint("blu", (46, 104, 190), 607)
    paint("rossa", (124, 66, 62), 608)
    paint("gialla", (226, 178, 44), 609)
    count = 0
    for name, (width, colour, _) in KINDS.items():
        variants = {}
        for a in range(ANGLES):
            for p in range(PLACES):
                base = "%s_%d_%d" % ("riga" if width < 4 else "striscia", a, p)
                ref = base if colour == "bianca" else "%s_%s" % (base, colour)
                path = os.path.join(ASSETS, "models", "block", "segnaletica", ref + ".json")
                write(path, model(width, a * 7.5, p, colour == "rossa") if colour in ("bianca", "rossa") else {"parent": MOD + "block/segnaletica/" + base, "textures": {"particle": MOD + "block/segnaletica/" + colour, "riga": MOD + "block/segnaletica/" + colour}})
                count += 1
                for axis, y in (("z", 0), ("x", 90)):
                    v = {"model": MOD + "block/segnaletica/" + ref}
                    if y:
                        v["y"] = y
                    variants["angolo=%d,asse=%s,posto=%d" % (a, axis, p)] = v
        write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": variants})
    for k, lang in enumerate(("it_it", "en_us", "scn_it")):
        path = os.path.join(WORLD, "lang", lang + ".json")
        with open(path, encoding="utf-8") as f:
            text = f.read().rstrip()
        table = json.loads(text)
        body = text[:-1].rstrip()
        for name, (_, _, names) in KINDS.items():
            key = "block.trapani_mafia." + name
            if key not in table:
                body += ',\n\t"%s": "%s"' % (key, names[k])
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(body + "\n}\n")
    print("models:", count)
