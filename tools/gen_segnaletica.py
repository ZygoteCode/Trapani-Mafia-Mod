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

from PIL import Image, ImageDraw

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
         "striscia_bianca_rossa": (8, "rossa", ("Striscia bianca e rossa di strada", "White and Red Road Stripe", "Striscia janca e russa di strata")),
         "pista_ciclabile": (24, "ciclabile", ("Pista ciclabile", "Cycle Lane", "Pista pi biciclitti")),
         "simbolo_bici": (24, "bici", ("Simbolo della bicicletta", "Bicycle Marking", "Signu dâ bicicletta"))}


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


def bike(name, colour, seed):
    """The bicycle of the cycle lanes, white and a little worn, on nothing: drawn out for who sees it from a saddle, up is ahead."""
    n, rng = 16, random.Random(seed)
    big = Image.new("L", (16 * n, 16 * n))
    d = ImageDraw.Draw(big)

    def line(*pts, w=1.15):
        d.line([(x * n, y * n) for x, y in pts], fill=255, width=round(w * n), joint="curve")
    rear, front, foot, seat, head = (3.6, 11.3), (12.4, 11.3), (7.6, 11.6), (6.1, 5.6), (11.1, 5.2)
    for x, y in (rear, front):
        d.ellipse([(x - 3.5) * n, (y - 4.4) * n, (x + 3.5) * n, (y + 4.4) * n], outline=255, width=round(1.15 * n))
    line(rear, seat, head, front)
    line(rear, foot, head)
    line(foot, seat, (5.8, 3.2))
    line((4.0, 3.0), (7.6, 3.0), w=1.3)
    line(head, (10.7, 1.6), (13.4, 1.6), w=1.2)
    small = big.resize((16, 16), Image.BOX)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if small.getpixel((x, y)) > 118:
                f = rng.uniform(0.92, 1.03)
                img.putpixel((x, y), tuple(min(255, round(k * f)) for k in colour) + (255,))
    img.save(os.path.join(ASSETS, "textures", "block", "segnaletica", name + ".png"))


def lane(angle, place, sense=None):
    """The piece of the cycle lane through a block: twenty pixels of red between two white lines, and the bicycle over it for one sense or the other."""
    turn = math.radians(angle)
    beyond = (16 / max(math.cos(turn), math.sin(turn)) - 16) / 2
    middle = 8 + (2 * place - 7)
    spin = {"origin": [8, LOW, 8], "axis": "y", "angle": angle}
    out = [{"from": [round(middle + a, 3), LOW, round(-beyond, 3)], "to": [round(middle + b, 3), LOW, round(16 + beyond, 3)], "rotation": spin, "faces": {"up": {"uv": [u, 0, u + b - a, 16], "texture": "#" + t}}}
           for a, b, u, t in ((-12, -10, 0, "riga"), (-10, 0, 0, "rosso"), (0, 10, 6, "rosso"), (10, 12, 4, "riga"))]
    textures = {"particle": MOD + "block/segnaletica/ciclabile", "riga": MOD + "block/segnaletica/bianca", "rosso": MOD + "block/segnaletica/ciclabile"}
    if sense is not None:
        textures["bici"] = MOD + "block/segnaletica/bici"
        # the way of a piece is towards +z before it is turned (Righe.way): that is the bottom of the picture, unless it is turned over
        out.append({"from": [middle - 8, LOW + 0.1, 0], "to": [middle + 8, LOW + 0.1, 16], "rotation": spin | {"origin": [8, LOW, 8]}, "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#bici"} | ({"rotation": 180} if sense else {})}})
    return {"ambientocclusion": False, "textures": textures, "elements": out}


if __name__ == "__main__":
    paint("bianca", (226, 226, 220), 606)
    paint("ciclabile", (150, 66, 52), 610)
    bike("bici", (230, 230, 224), 611)
    paint("blu", (46, 104, 190), 607)
    paint("rossa", (124, 66, 62), 608)
    paint("gialla", (226, 178, 44), 609)
    count = 0
    for name, (width, colour, _) in KINDS.items():
        variants = {}
        if width == 24:
            for a in range(ANGLES):
                for p in range(PLACES):
                    for sense in ((True, False) if colour == "bici" else (None,)):
                        ref = "%s_%d_%d%s" % (colour, a, p, "" if sense is None else "_avanti" if sense else "_indietro")
                        write(os.path.join(ASSETS, "models", "block", "segnaletica", ref + ".json"), lane(a * 7.5, p, sense))
                        count += 1
                        for axis, y in (("z", 0), ("x", 90)):
                            variants["angolo=%d,asse=%s,posto=%d%s" % (a, axis, p, "" if sense is None else ",verso=%s" % str(sense).lower())] = {"model": MOD + "block/segnaletica/" + ref} | ({"y": y} if y else {})
            write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": variants})
            continue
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
