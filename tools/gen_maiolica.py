#!/usr/bin/env python3
"""
The painted tiles of the old quarter of Mazara (phase 20 [PV-4]): the name of an alley on four tiles with a blue border, and pictures of sixteen tiles hung on the walls like paintings: a fish, a
boat, a palm, a sun, a pomegranate. All drawn here; none copies a real one.

    python tools/gen_maiolica.py                     draws the textures and writes the drafts (.../block/maiolica)
    python tools/blockbench_mcp.py porta maiolica    takes them through the MCP: projects, checks, exports
"""
import math
import os
import shutil

from PIL import Image, ImageDraw

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import R
from gen_interni_textures import Sheet
from gen_rifatti import shade

FIGURE = ("pesce", "barca", "palma", "sole", "melograno")
NAME = "targa_maiolica"
draft.SIZES.update({NAME: (64, 32), **{"maiolica_" + n: 64 for n in FIGURE}})
CREAM, BLUE, DEEP, YELLOW, GREEN, RUST, SKY = "#F4EBD8", "#2B62A8", "#173E78", "#E3A92E", "#3F8552", "#B4512C", "#8FBBD8"
K = 8


def glaze(name, draw, w, h, seed, tiles):
    """Drawn eight times as large, made smaller; then the joints between the tiles, the crazing, a chip here and there."""
    big = Image.new("RGB", (w * K, h * K), CREAM)
    draw(ImageDraw.Draw(big), w * K, h * K)
    small = big.resize((w, h), Image.LANCZOS)
    s = Sheet(w, h, seed)
    for y in range(h):
        for x in range(w):
            r, g, b = small.getpixel((x, y))
            f = 1 + s.rng.uniform(-0.025, 0.025) + 0.02 * math.sin(x * 0.7 + y * 0.4)
            if x % tiles == 0 or y % tiles == 0:
                f *= 0.74
            elif x % tiles == 1 or y % tiles == 1:
                f *= 1.07  # the light on the edge of the glaze
            s.px(x, y, shade((r, g, b), f))
    for _ in range(4):
        x, y = s.rng.randrange(2, w - 3), s.rng.randrange(2, h - 3)
        s.px(x, y, hexc("#A98A66")), s.px(x + 1, y, hexc("#B99A74"))
    s.save(name)


def border(d, w, h, a=BLUE, b=YELLOW):
    d.rectangle((0, 0, w - 1, h - 1), outline=a, width=3 * K)
    n = 14
    for k in range(n):
        for y in (1.5 * K, h - 1.5 * K):
            x = (k + 0.5) * w / n
            d.ellipse((x - K * 0.9, y - K * 0.9, x + K * 0.9, y + K * 0.9), fill=b)
        for x in (1.5 * K, w - 1.5 * K):
            y = (k + 0.5) * h / n
            d.ellipse((x - K * 0.9, y - K * 0.9, x + K * 0.9, y + K * 0.9), fill=b)
    d.rectangle((3.4 * K, 3.4 * K, w - 3.4 * K, h - 3.4 * K), outline=DEEP, width=K // 2)


def plaque(d, w, h):
    d.rectangle((0, 0, w - 1, h - 1), outline=BLUE, width=int(2.2 * K))
    d.rectangle((2.8 * K, 2.8 * K, w - 2.8 * K, h - 2.8 * K), outline=YELLOW, width=K // 2)
    for x in (4.6 * K, w - 4.6 * K):  # a flower on each side, the name goes between
        for a in range(6):
            t = a * math.pi / 3
            d.ellipse((x + 1.5 * K * math.cos(t) - K, h / 2 + 1.5 * K * math.sin(t) - K, x + 1.5 * K * math.cos(t) + K, h / 2 + 1.5 * K * math.sin(t) + K), fill=BLUE)
        d.ellipse((x - K * 0.8, h / 2 - K * 0.8, x + K * 0.8, h / 2 + K * 0.8), fill=YELLOW)


def pesce(d, w, h):
    border(d, w, h)
    for k in range(5):
        y = h * (0.24 + 0.14 * k)
        d.line([(x, y + 1.2 * K * math.sin(x / (3.2 * K) + k)) for x in range(5 * K, w - 5 * K, K)], fill=SKY, width=K // 2 + 1)
    d.polygon([(12 * K, 32 * K), (22 * K, 22 * K), (38 * K, 21 * K), (47 * K, 31 * K), (38 * K, 41 * K), (22 * K, 42 * K)], fill=BLUE)
    d.polygon([(45 * K, 31 * K), (55 * K, 22 * K), (52 * K, 32 * K), (55 * K, 42 * K)], fill=DEEP)
    d.polygon([(26 * K, 22 * K), (34 * K, 13 * K), (37 * K, 21 * K)], fill=YELLOW), d.polygon([(27 * K, 42 * K), (33 * K, 49 * K), (36 * K, 41 * K)], fill=YELLOW)
    for r in range(3):
        for c in range(4):
            x, y = (24 + 5 * c + 2.5 * (r % 2)) * K, (26 + 5 * r) * K
            d.arc((x - 2.4 * K, y - 2.4 * K, x + 2.4 * K, y + 2.4 * K), -70, 70, fill=CREAM, width=K // 2 + 1)
    d.ellipse((16 * K, 28 * K, 20 * K, 32 * K), fill=CREAM), d.ellipse((17.4 * K, 29.4 * K, 19 * K, 31 * K), fill=DEEP)


def barca(d, w, h):
    border(d, w, h, GREEN)
    d.ellipse((42 * K, 9 * K, 53 * K, 20 * K), fill=YELLOW)
    d.polygon([(31 * K, 10 * K), (31 * K, 38 * K), (12 * K, 38 * K)], fill=RUST), d.polygon([(33 * K, 14 * K), (33 * K, 38 * K), (48 * K, 38 * K)], fill=YELLOW)
    d.line((32 * K, 8 * K, 32 * K, 42 * K), fill=DEEP, width=K)
    d.polygon([(10 * K, 41 * K), (54 * K, 41 * K), (47 * K, 50 * K), (18 * K, 50 * K)], fill=BLUE), d.line((12 * K, 44 * K, 52 * K, 44 * K), fill=CREAM, width=K)
    for k in range(3):
        d.line([(x, (51 + 3 * k) * K + K * math.sin(x / (2.4 * K) + k)) for x in range(5 * K, w - 5 * K, K)], fill=(BLUE, SKY, BLUE)[k], width=K)


def palma(d, w, h):
    border(d, w, h, BLUE, GREEN)
    d.polygon([(30 * K, 54 * K), (31 * K, 26 * K), (34 * K, 26 * K), (36 * K, 54 * K)], fill=RUST)
    for k in range(7):
        d.line((30.4 * K, (29 + 3.6 * k) * K, 35.4 * K, (30.4 + 3.6 * k) * K), fill=DEEP, width=K // 2 + 1)
    for t in (-170, -145, -118, -90, -62, -35, -10):
        a = math.radians(t)
        end = (32.5 * K + 21 * K * math.cos(a), 26 * K + 17 * K * math.sin(a) + 9 * K * abs(math.cos(a)))
        mid = (32.5 * K + 12 * K * math.cos(a), 26 * K + 15 * K * math.sin(a))
        d.line([(32.5 * K, 26 * K), mid, end], fill=GREEN, width=int(2.4 * K), joint="curve")
    for x in (29, 36):
        d.ellipse((x * K - 2 * K, 26 * K, x * K + 2 * K, 30 * K), fill=YELLOW)
    d.arc((8 * K, 48 * K, 56 * K, 66 * K), 200, 340, fill=GREEN, width=2 * K)


def sole(d, w, h):
    border(d, w, h, BLUE)
    cx = cy = 32 * K
    for k in range(16):
        a = k * math.pi / 8
        r = (25 if k % 2 == 0 else 20) * K
        d.polygon([(cx + 12 * K * math.cos(a - 0.17), cy + 12 * K * math.sin(a - 0.17)), (cx + r * math.cos(a), cy + r * math.sin(a)), (cx + 12 * K * math.cos(a + 0.17), cy + 12 * K * math.sin(a + 0.17))], fill=YELLOW if k % 2 == 0 else RUST)
    d.ellipse((cx - 13 * K, cy - 13 * K, cx + 13 * K, cy + 13 * K), fill=YELLOW, outline=RUST, width=K)
    for s in (-1, 1):
        d.ellipse((cx + s * 5 * K - 1.6 * K, cy - 4 * K, cx + s * 5 * K + 1.6 * K, cy - 1 * K), fill=DEEP)
    d.line((cx, cy - 2 * K, cx - K, cy + 3 * K), fill=RUST, width=K), d.arc((cx - 6 * K, cy - 2 * K, cx + 6 * K, cy + 8 * K), 25, 155, fill=RUST, width=K)


def melograno(d, w, h):
    border(d, w, h, GREEN)
    for x, y, r in ((24, 28, 9), (41, 37, 9)):
        d.line((32 * K, 54 * K, x * K, y * K), fill=GREEN, width=K)
        d.ellipse(((x - r) * K, (y - r) * K, (x + r) * K, (y + r) * K), fill=RUST)
        d.polygon([((x - 3) * K, (y - r + 1) * K), ((x - 4) * K, (y - r - 4) * K), (x * K, (y - r - 1) * K), ((x + 4) * K, (y - r - 4) * K), ((x + 3) * K, (y - r + 1) * K)], fill=YELLOW)
        d.ellipse(((x - 4) * K, (y - 3) * K, (x + 4) * K, (y + 6) * K), fill=CREAM)
        for k in range(7):
            a = k * 2 * math.pi / 6
            q = 2.6 if k < 6 else 0
            d.ellipse(((x + q * math.cos(a) - 0.9) * K, (y + 1.5 + q * math.sin(a) - 0.9) * K, (x + q * math.cos(a) + 0.9) * K, (y + 1.5 + q * math.sin(a) + 0.9) * K), fill="#8E1F2E")
    for x, y, t in ((14, 42, 30), (19, 48, 60), (47, 20, 200), (50, 27, 160), (34, 18, 260)):
        a = math.radians(t)
        d.polygon([(x * K, y * K), ((x + 4 * math.cos(a + 0.7)) * K, (y + 4 * math.sin(a + 0.7)) * K), ((x + 9 * math.cos(a)) * K, (y + 9 * math.sin(a)) * K), ((x + 4 * math.cos(a - 0.7)) * K, (y + 4 * math.sin(a - 0.7)) * K)], fill=GREEN)


if __name__ == "__main__":
    glaze(NAME, plaque, 64, 32, 8400, 32)
    for k, n in enumerate(FIGURE):
        glaze("maiolica_" + n, globals()[n], 64, 64, 8410 + k, 16)
    shutil.rmtree(os.path.join(PACK, "models", "block", "maiolica"), ignore_errors=True)
    draft.OUT = os.path.join(PACK, "models", "block", "maiolica")
    edge = R(NAME, 0, 0, 64, 1)
    p = Piece("targa_maiolica", NAME, ao=False)
    p.box("mattonelle", (1, 4.5, 15.3), (15, 11.5, 16), edge, "north east west up down", {"north": R(NAME, 0, 0, 64, 32)})
    p.write()
    t = "maiolica_" + FIGURE[0]
    p = Piece("quadro_maiolica", t, ao=False)
    p.box("quadro", (1, 1, 15.2), (15, 15, 16), R(t, 0, 0, 64, 1), "north east west up down", {"north": R(t, 0, 0, 64, 64)})
    p.write()
