#!/usr/bin/env python3
"""
Draws the leaves of the trees of Trapani (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-13, catalogue VE-01..VE-12), 16x16
pixel by pixel and always the same way (fixed seeds). The gaps between the leaves are transparent, so the game draws
the crowns cut out, as it draws its own leaves; the colours are fixed (no biome tint), the colours of Trapani.

    python tools/gen_verde_textures.py

Writes src/features/world/main/resources/assets/trapani_mafia/textures/block/verde/foglie_<name>.png:
  eritrina_verde, eritrina_potata, oleandro_verde, agrumi_verdi, agrumi_zagara: the same trees in the months without flowers, pruned, without fruit, in flower
  eritrina        the coral tree of the avenues (265 trees in OSM): light, sparse leaves and clusters of red flowers
  ficus           the great ficus of the Villa Margherita: dense, glossy, dark
  olivo           the olive: small leaves, green above and silver below
  palma           the fronds of the palms: leaflets in diagonal rows
  palma_secca     the dry fronds that hang under the crown of the Washingtonia, straw and brown
  oleandro        the oleander of the flower beds: narrow leaves and pink flowers
  pino            the needles of the stone pine and of the Aleppo pine
  agrumi          the orange and lemon trees of the gardens: dark leaves and fruit
  siepe           the hedges of pittosporum round the beds of the squares: small leaves, thick; siepe.png is the same with no gaps,
                  for the body of the low clipped hedge, whose files this tool writes too
"""
import json
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "world", "main", "resources", "assets", "trapani_mafia", "textures", "block", "verde")
CLEAR = (0, 0, 0, 0)


def hexc(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def shade(c, f):
    return (max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))), 255)


def save(img, name):
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, "foglie_" + name + ".png"))


def blobs(seed, cover, colours, size=(1, 2), light=None):
    """Clusters of leaves on a transparent ground until `cover` of the pixels are leaf; wraps at the edges so the
    texture tiles without seams. `light` is a colour for the upper-left pixel of a cluster (the sheen of the sun)."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), CLEAR)
    filled = 0
    while filled < cover * 256:
        cx, cy = rng.randrange(16), rng.randrange(16)
        r = rng.randint(*size)
        base = rng.choice(colours)
        for dy in range(-r, r + 1):
            for dx in range(-r, r + 1):
                if dx * dx + dy * dy > r * r + rng.random():
                    continue
                x, y = (cx + dx) % 16, (cy + dy) % 16
                if img.getpixel((x, y))[3] == 0:
                    filled += 1
                f = 1 + rng.uniform(-0.07, 0.07)
                c = light if light is not None and dx < 0 and dy < 0 else base
                img.putpixel((x, y), shade(c, f))
    return img, rng


def dots(img, rng, n, colours, pair=True):
    """Flowers or fruit: n small spots, each one or two pixels, on top of the leaves."""
    for _ in range(n):
        x, y = rng.randrange(16), rng.randrange(16)
        c = rng.choice(colours)
        img.putpixel((x, y), shade(c, 1 + rng.uniform(-0.06, 0.06)))
        if pair:
            img.putpixel(((x + 1) % 16, y), shade(c, 0.9))


def eritrina():
    img, rng = blobs(2701, 0.55, [hexc("#5E8E34"), hexc("#6FA03E"), hexc("#4F7C2C")], (1, 2), light=hexc("#8DBA55"))
    dots(img, rng, 9, [hexc("#C8281E"), hexc("#E2432F"), hexc("#A81C16")])
    save(img, "eritrina")


def eritrina_verde():
    """After the flowers: the leaves alone, a little tired."""
    img, _ = blobs(2701, 0.55, [hexc("#5E8E34"), hexc("#6FA03E"), hexc("#4F7C2C")], (1, 2), light=hexc("#8DBA55"))
    save(img, "eritrina_verde")


def eritrina_potata():
    """In the winter: the crown cut back, the grey twigs with their knots and the first few buds."""
    rng = random.Random(2711)
    img = Image.new("RGBA", (16, 16), CLEAR)
    bark = [hexc("#7C6E5C"), hexc("#8E7F6B"), hexc("#695C4B")]
    for x0, y0, dx, dy, n in ((2, 15, 0.45, -1, 13), (9, 15, -0.3, -1, 15), (14, 13, -0.6, -1, 11), (5, 8, 0.9, -0.6, 7), (10, 6, 0.8, -0.8, 5)):
        for k in range(n):
            x, y = int(x0 + dx * k) % 16, int(y0 + dy * k) % 16
            img.putpixel((x, y), shade(rng.choice(bark), 1 + rng.uniform(-0.08, 0.08)))
            if k == n - 1:  # the knot where it was cut
                img.putpixel(((x + 1) % 16, y), hexc("#C9B798"))
    dots(img, rng, 6, [hexc("#7FA647"), hexc("#94B65C")], pair=False)
    save(img, "eritrina_potata")


def ficus():
    img, _ = blobs(2702, 0.86, [hexc("#2D5A22"), hexc("#356628"), hexc("#25491C")], (1, 2), light=hexc("#5C8C3C"))
    save(img, "ficus")


def olivo():
    img, rng = blobs(2703, 0.66, [hexc("#7E8F64"), hexc("#6E7D58"), hexc("#8E9C74")], (0, 1), light=hexc("#B9C2A0"))
    for _ in range(18):  # the silver undersides
        x, y = rng.randrange(16), rng.randrange(16)
        if img.getpixel((x, y))[3]:
            img.putpixel((x, y), shade(hexc("#AEB898"), 1 + rng.uniform(-0.05, 0.05)))
    save(img, "olivo")


def fronds(seed, colours, cover):
    """Leaflets in diagonal rows from a rib: a frond seen from any side."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(16):
        for x in range(16):
            row = (x + y) % 4
            if row == 3 or rng.random() > cover:
                continue  # the gap between two leaflets
            c = colours[0] if row == 0 else colours[1] if row == 1 else colours[2]
            img.putpixel((x, y), shade(c, 1 + rng.uniform(-0.08, 0.08)))
    for y in range(16):  # the rib
        img.putpixel((7, y), shade(colours[0], 0.8))
    return img


def palma():
    save(fronds(2704, [hexc("#4E7A2C"), hexc("#5E8E34"), hexc("#3E6522")], 0.9), "palma")


def palma_secca():
    save(fronds(2705, [hexc("#8A6A3A"), hexc("#A2844E"), hexc("#6E5230")], 0.92), "palma_secca")


def oleandro():
    img, rng = blobs(2706, 0.62, [hexc("#4E7A3A"), hexc("#5C8A44"), hexc("#41682F")], (0, 1), light=hexc("#79A65A"))
    dots(img, rng, 12, [hexc("#E07AA0"), hexc("#F2A6C2"), hexc("#C95C86")])
    save(img, "oleandro")


def oleandro_verde():
    img, _ = blobs(2706, 0.62, [hexc("#4E7A3A"), hexc("#5C8A44"), hexc("#41682F")], (0, 1), light=hexc("#79A65A"))
    save(img, "oleandro_verde")


def pino():
    rng = random.Random(2707)
    img = Image.new("RGBA", (16, 16), CLEAR)
    for _ in range(34):  # tufts of needles
        x, y = rng.randrange(16), rng.randrange(16)
        c = rng.choice([hexc("#2E4A26"), hexc("#3E5E30"), hexc("#26401F")])
        for k in range(rng.randint(2, 4)):
            img.putpixel(((x + k) % 16, (y - k) % 16), shade(c, 1 + rng.uniform(-0.08, 0.08)))
            img.putpixel(((x - k) % 16, (y - k) % 16), shade(c, 0.94))
    save(img, "pino")


def agrumi():
    img, rng = blobs(2708, 0.8, [hexc("#2F5E26"), hexc("#386C2C"), hexc("#295220")], (1, 2), light=hexc("#55893A"))
    dots(img, rng, 5, [hexc("#F08A1C"), hexc("#F2C230")])
    save(img, "agrumi")


def agrumi_verdi():
    """From June to October: the leaves, and the fruit still green among them."""
    img, rng = blobs(2708, 0.8, [hexc("#2F5E26"), hexc("#386C2C"), hexc("#295220")], (1, 2), light=hexc("#55893A"))
    dots(img, rng, 4, [hexc("#6E9A32")], pair=False)
    save(img, "agrumi_verdi")


def agrumi_zagara():
    """In April and May: the white flowers that one smells three streets away."""
    img, rng = blobs(2708, 0.8, [hexc("#37682B"), hexc("#427834"), hexc("#2F5E26")], (1, 2), light=hexc("#6B9E4A"))
    dots(img, rng, 13, [hexc("#F6F3E6"), hexc("#FFFDF4"), hexc("#EDE6CF")], pair=False)
    save(img, "agrumi_zagara")


# the fruit trees one plants (phase 25): their greens, how thick they are, how large a leaf is, and what hangs among them: (name of the file, greens, cover, size, light, dots, how many, in pairs)
FRUTTETO = (
    ("limone", ("#3F7030", "#4C8038", "#356028"), 0.82, (1, 2), "#6B9E4A", ("#F6DC3E", "#E9C62A"), 8, True),
    ("mandorlo", ("#7FA05A", "#8DB066", "#6E9150"), 0.72, (1, 2), "#A9C67E", (), 0, False),
    ("mandorlo_fiore", ("#F7E4EA", "#FFF6F6", "#EFC4D2"), 0.66, (1, 1), "#FFFFFF", ("#C97A92", "#7A5A48"), 9, False),
    ("mandorlo_frutto", ("#7FA05A", "#8DB066", "#6E9150"), 0.72, (1, 2), "#A9C67E", ("#A89A6A", "#8E7B52"), 7, True),
    ("fico", ("#4E7E3A", "#5C8C45", "#447033"), 0.8, (2, 3), "#7CA85C", (), 0, False),
    ("fico_frutto", ("#4E7E3A", "#5C8C45", "#447033"), 0.8, (2, 3), "#7CA85C", ("#5A3A62", "#46304E"), 6, True),
    ("melograno", ("#4C8238", "#5B9245", "#3F7030"), 0.76, (1, 2), "#7CB05E", (), 0, False),
    ("melograno_fiore", ("#4C8238", "#5B9245", "#3F7030"), 0.76, (1, 2), "#7CB05E", ("#E4522E", "#F0703C"), 8, False),
    ("melograno_frutto", ("#4C8238", "#5B9245", "#3F7030"), 0.76, (1, 2), "#7CB05E", ("#C8402E", "#DE6A3A"), 5, True),
    ("nespolo", ("#3E6A36", "#4B7A41", "#335C2D"), 0.82, (2, 3), "#7FA06A", (), 0, False),
    ("nespolo_frutto", ("#3E6A36", "#4B7A41", "#335C2D"), 0.82, (2, 3), "#7FA06A", ("#F0A93A", "#F6C25A"), 8, True),
    ("gelso", ("#5E9A3E", "#6CAB48", "#528A36"), 0.84, (2, 3), "#8CC46A", (), 0, False),
    ("gelso_frutto", ("#5E9A3E", "#6CAB48", "#528A36"), 0.84, (2, 3), "#8CC46A", ("#3A1E33", "#6E2A44"), 9, False),
    ("rami", ("#8A7458", "#77634A", "#9A866A"), 0.26, (0, 1), None, (), 0, False),
)
NOMI = {
    "limone": ("Foglie di limone", "Lemon Leaves", "Fogghi di lumìa"), "mandorlo": ("Foglie di mandorlo", "Almond Leaves", "Fogghi di mènnula"), "mandorlo_fiore": ("Mandorlo in fiore", "Almond Blossom", "Mènnula n ciuri"),
    "mandorlo_frutto": ("Mandorlo con le mandorle", "Almond Leaves with Almonds", "Mènnula chî mènnuli"), "fico": ("Foglie di fico", "Fig Leaves", "Fogghi di ficu"), "fico_frutto": ("Fico con i fichi", "Fig Leaves with Figs", "Ficu chî ficu"),
    "melograno": ("Foglie di melograno", "Pomegranate Leaves", "Fogghi di granatu"), "melograno_fiore": ("Melograno in fiore", "Pomegranate Blossom", "Granatu n ciuri"),
    "melograno_frutto": ("Melograno con i frutti", "Pomegranate Leaves with Fruit", "Granatu chî granati"), "nespolo": ("Foglie di nespolo", "Loquat Leaves", "Fogghi di nèspula"),
    "nespolo_frutto": ("Nespolo con le nespole", "Loquat Leaves with Fruit", "Nèspulu chî nèspuli"), "gelso": ("Foglie di gelso", "Mulberry Leaves", "Fogghi di cèusu"),
    "gelso_frutto": ("Gelso con le more", "Mulberry Leaves with Fruit", "Cèusu chî ceusi"), "rami": ("Rami spogli", "Bare Branches", "Rami nudi"),
}


def frutteto():
    for k, (name, greens, cover, size, light, fruit, many, pair) in enumerate(FRUTTETO):
        # a tree is the same tree in flower, with its fruit and without
        seed = 2740 + [n for n, *_ in FRUTTETO].index(name.split("_")[0] if name.split("_")[0] in ("mandorlo", "fico", "melograno", "nespolo", "gelso") else name)
        img, rng = blobs(seed, cover, [hexc(c) for c in greens], size, light=hexc(light) if light else None)
        if fruit:
            dots(img, rng, many, [hexc(c) for c in fruit], pair=pair)
        save(img, name)
    assets = os.path.dirname(os.path.dirname(os.path.dirname(OUT)))
    for name, *_ in FRUTTETO:
        tex = "trapani_mafia:block/verde/foglie_" + name
        for path, data in (("models/block/verde/", {"parent": "minecraft:block/cube_all", "textures": {"all": tex}}), ("blockstates/", {"variants": {"": {"model": tex}}}),
                           ("items/", {"model": {"type": "minecraft:model", "model": tex}})):
            with open(os.path.join(assets, path + "foglie_" + name + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump(data, f, indent=2)
                f.write("\n")
    for k, lang in enumerate(("it_it", "en_us", "scn_it")):
        path = os.path.join(ROOT, "src", "features", "world", "main", "lang", lang + ".json")
        with open(path, encoding="utf-8") as f:
            text = f.read().rstrip()
        known, text = json.loads(text), text[:-1].rstrip()
        for name, said in NOMI.items():
            if "block.trapani_mafia.foglie_" + name not in known:
                text += ',\n\t"block.trapani_mafia.foglie_%s": "%s"' % (name, said[k])
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(text + "\n}\n")


def siepe():
    img, _ = blobs(2709, 0.9, [hexc("#4A6E2F"), hexc("#567C38"), hexc("#3D5E27")], (0, 1), light=hexc("#7C9E50"))
    save(img, "siepe")
    full = Image.new("RGBA", (16, 16), hexc("#2E4A1E"))
    full.alpha_composite(img)
    full.save(os.path.join(OUT, "siepe.png"))
    # clipped eleven pixels high, with the leaves that stand out of the cut on its sides and on its top
    side, high, out = "#foglie", 11, 0.7
    body = {"from": [0, 0, 0], "to": [16, high, 16], "faces": {f: {"uv": [0, 16 - high, 16, 16], "texture": "#siepe"} for f in ("north", "south", "east", "west")}
            | {"up": {"uv": [0, 0, 16, 16], "texture": "#siepe"}, "down": {"uv": [0, 0, 16, 16], "texture": "#siepe", "cullface": "down"}}}
    shell = [{"from": [0, high + out, 0], "to": [16, high + out, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": side}}},
             {"from": [0, 0, -out], "to": [16, high + out, -out], "faces": {"north": {"uv": [0, 4, 16, 16], "texture": side}}},
             {"from": [0, 0, 16 + out], "to": [16, high + out, 16 + out], "faces": {"south": {"uv": [0, 4, 16, 16], "texture": side}}},
             {"from": [-out, 0, 0], "to": [-out, high + out, 16], "faces": {"west": {"uv": [0, 4, 16, 16], "texture": side}}},
             {"from": [16 + out, 0, 0], "to": [16 + out, high + out, 16], "faces": {"east": {"uv": [0, 4, 16, 16], "texture": side}}}]
    tex = "trapani_mafia:block/verde/"
    models = {"foglie_siepe": {"parent": "minecraft:block/cube_all", "textures": {"all": tex + "foglie_siepe"}},
              "siepe": {"parent": "minecraft:block/block", "textures": {"particle": tex + "siepe", "siepe": tex + "siepe", "foglie": tex + "foglie_siepe"}, "elements": [body] + shell}}
    assets = os.path.dirname(os.path.dirname(os.path.dirname(OUT)))
    for name, model in models.items():
        for path, data in (("models/block/verde/", model), ("blockstates/", {"variants": {"": {"model": tex + name}}}), ("items/", {"model": {"type": "minecraft:model", "model": tex + name}})):
            with open(os.path.join(assets, path + name + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump(data, f, indent=2)
                f.write("\n")
    names = {"foglie_siepe": ("Foglie di pittosforo", "Pittosporum Leaves", "Fogghi di pittosforu"), "siepe": ("Siepe potata", "Clipped Hedge", "Siepi putata")}
    for k, lang in enumerate(("it_it", "en_us", "scn_it")):
        path = os.path.join(ROOT, "src", "features", "world", "main", "lang", lang + ".json")
        with open(path, encoding="utf-8") as f:
            text = f.read().rstrip()
        known, text = json.loads(text), text[:-1].rstrip()
        for name, said in names.items():
            if "block.trapani_mafia." + name not in known:
                text += ',\n\t"block.trapani_mafia.%s": "%s"' % (name, said[k])
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(text + "\n}\n")


def di_stagione():
    """The files of the leaves that a season shows in the place of others (world/Stagioni): never in the ground, always in the hand of who builds."""
    assets = os.path.dirname(os.path.dirname(os.path.dirname(OUT)))
    for name in ("foglie_eritrina_verde", "foglie_eritrina_potata", "foglie_oleandro_verde", "foglie_agrumi_verdi", "foglie_agrumi_zagara"):
        tex = "trapani_mafia:block/verde/" + name
        for path, data in (("models/block/verde/", {"parent": "minecraft:block/cube_all", "textures": {"all": tex}}), ("blockstates/", {"variants": {"": {"model": tex}}}),
                           ("items/", {"model": {"type": "minecraft:model", "model": tex}})):
            with open(os.path.join(assets, path + name + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump(data, f, indent=2)
                f.write("\n")


if __name__ == "__main__":
    for draw in (eritrina, eritrina_verde, eritrina_potata, ficus, olivo, palma, palma_secca, oleandro, oleandro_verde, pino, agrumi, agrumi_verdi, agrumi_zagara, siepe, di_stagione, frutteto):
        draw()
    print("leaves written to", OUT)
