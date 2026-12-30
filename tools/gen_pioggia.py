"""La pioggia che cade: fili sottili, lunghi e chiari, al posto delle strisce azzurre del gioco (fase 33). Disegnata qui, da zero.

    python -X utf8 tools/gen_pioggia.py
"""
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(HERE, "src/features/world/main/resources/assets/minecraft/textures/environment/rain.png")
W, H = 64, 256  # quattro blocchi di cielo, un blocco di larghezza
COLORE = (198, 209, 221)


def main():
    rng = random.Random(1861)
    im = Image.new("RGBA", (W, H), COLORE + (0,))
    px = im.load()
    libere = list(range(W))
    rng.shuffle(libere)
    for k in range(34):
        x, y0, lungo = libere[k], rng.randrange(H), rng.randint(16, 46)
        forte = rng.randint(70, 150)
        for i in range(lungo):
            # si accende piano e finisce di colpo, come una goccia che corre
            a = int(forte * ((i + 1) / lungo) ** 1.4)
            y = (y0 + i) % H
            px[x, y] = COLORE + (max(px[x, y][3], a),)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    im.save(OUT, optimize=True)
    print("pioggia:", OUT[len(HERE) + 1:].replace(os.sep, "/"))


if __name__ == "__main__":
    main()
