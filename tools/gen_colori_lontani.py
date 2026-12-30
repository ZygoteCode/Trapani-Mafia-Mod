"""Il colore medio dei materiali delle case, per disegnarle da lontano oltre i pezzi di mondo caricati (fase 33, Lontane.java).

    python -X utf8 tools/gen_colori_lontani.py

Quelli della mod si misurano sui loro disegni; di quelli del gioco si scrive solo il numero, misurato sul gioco installato.
"""
import glob
import json
import os
import zipfile

from PIL import Image

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(HERE, "src/features/world/main/resources/data/trapani_mafia/city/colori_lontani.json")
GIOCO = ["smooth_stone", "cobblestone", "mossy_cobblestone", "stone_bricks", "polished_andesite", "spruce_planks", "coarse_dirt"]


def medio(im):
    im = im.convert("RGBA")
    px = [p for p in (im.get_flattened_data() if hasattr(im, "get_flattened_data") else im.getdata()) if p[3] > 127]
    return "%02X%02X%02X" % tuple(round((sum(p[k] ** 2.2 for p in px) / len(px)) ** (1 / 2.2)) for k in range(3))


def main():
    out = {}
    for f in sorted(glob.glob(os.path.join(HERE, "src/features/*/main/resources/assets/trapani_mafia/textures/block/materiali/*.png"))):
        out[os.path.splitext(os.path.basename(f))[0]] = medio(Image.open(f))
    for j in glob.glob(os.path.expanduser("~/.gradle/caches/fabric-loom/26.4/minecraft-client*.jar")):
        z = zipfile.ZipFile(j)
        for n in GIOCO + [c + "_" + k for c in ("white", "light_gray", "gray", "brown", "yellow", "orange", "red", "pink", "blue", "light_blue", "cyan", "green", "lime") for k in ("concrete", "terracotta")]:
            p = f"assets/minecraft/textures/block/{n}.png"
            if n not in out and p in z.namelist():
                out[n] = medio(Image.open(z.open(p)))
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("{\n" + ",\n".join(f'\t"{k}": "{v}"' for k, v in out.items()) + "\n}\n")
    print(len(out), "colori", {k: out[k] for k in ("intonaco_crema", "tufo", "pietra_erice", "coppi", "coppi_vecchi", "terrazza_guaina", "smooth_stone") if k in out})


if __name__ == "__main__":
    main()
