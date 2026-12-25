#!/usr/bin/env python3
"""
A farm in the fields (phase 25): the boards at its edge (for sale, to let, the call of the Comune, the name of who works it), the gate between two pillars of calcarenite, the shed of the tools, the crates
of grapes, olives and oranges, the well with its pump, the rig that drills it, the sluice of the irrigation, the net and the ladder under an olive, the bundles of what has been pruned, the brambles.

    python tools/gen_podere.py                    draws the textures and writes the drafts (.../block/podere)
    python tools/blockbench_mcp.py porta podere   takes them through the MCP: project, checks, exports
"""
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, SIDES, board, middle
from gen_rifatti import shade, smooth

T = "podere"
SIGNS = ("vendesi", "affittasi", "bando", "nome")
draft.SIZES.update({T: 64, **{"cartello_terra_" + k: 64 for k in SIGNS}})
FRUIT = {"vite": ("#4A2A5E", "#8FAE4A"), "olivo": ("#5E7A34", "#3A3048"), "agrumi": ("#EE8A1E", "#F6A93A")}


def textures():
    rng = random.Random(2550)
    s = Sheet(64, 64, 9050)
    for y in range(16):
        for x in range(16):
            joint = y % 8 == 7 or (x + (y // 8) * 5) % 11 == 10
            s.px(x, y, shade(hexc("#B99A6A" if joint else "#DCC08C"), 0.9 + rng.random() * 0.16))  # blocks of calcarenite
            s.px(16 + x, y, shade(hexc("#8A6A48"), (0.78 if x % 4 == 3 else 1.04) * (0.92 + rng.random() * 0.14)))  # old boards
            s.px(32 + x, y, shade(hexc("#A9A79E"), 0.88 + rng.random() * 0.18))  # concrete
            s.px(48 + x, y, shade(hexc("#C0633E"), (0.74 if y % 5 == 4 else 1.1 - 0.05 * (y % 5)) * (1.0 if (x + y // 5 * 3) % 6 else 0.8)))  # tiles
    for k, (a, b) in enumerate(FRUIT.values()):  # what is in the crates
        for y in range(16):
            for x in range(16):
                i, j = (x + (y // 4 % 2) * 2) % 4, y % 4
                c = b if (x // 4 * 7 + y // 4 * 5) % 6 == 0 else a
                s.px(k * 16 + x, 16 + y, shade(hexc(c), 1.32 if (i, j) == (1, 1) else 0.66 if i == 3 or j == 3 else 1.0))
    smooth(s, 48, 16, 56, 24, "#E3B62E", 1.1, 0.82)  # yellow plastic
    smooth(s, 56, 16, 64, 24, "#2F62A0", 1.1, 0.82)  # blue pump
    smooth(s, 48, 24, 56, 32, "#4A4F55", 1.12, 0.8)  # steel
    smooth(s, 56, 24, 64, 32, "#C43A2E", 1.1, 0.82)  # red paint
    for y in range(16):
        for x in range(16):
            s.px(x, 32 + y, shade(hexc("#3E7A44"), 0.9 + rng.random() * 0.2) if x % 2 == 0 or y % 2 == 0 else (0, 0, 0, 0))  # the net
            s.px(16 + x, 32 + y, shade(hexc(rng.choice(("#6E5236", "#8A6A44", "#57402A"))), 0.9 + rng.random() * 0.2) if (x + y // 3) % 3 else shade(hexc("#6E8A4A"), 0.9 + rng.random() * 0.2))  # twigs
            thorn = (x * 5 + y * 3) % 11 < 5
            s.px(32 + x, 32 + y, shade(hexc("#4A6A2E" if thorn else "#7A3E44"), 0.8 + rng.random() * 0.36) if thorn or (x + y * 2) % 9 == 0 else (0, 0, 0, 0))  # brambles
            s.px(48 + x, 32 + y, shade(hexc("#4E8AA6"), 0.92 + rng.random() * 0.18))  # water
    s.save(T)

    def sale(d):
        d.rectangle((0, 0, 255, 159), fill="#F2EBD6")
        middle(d, (0, 10, 256, 84), "VENDESI", BOLD, 54, "#B3271E")
        middle(d, (0, 88, 256, 146), "terreno agricolo", HAND, 27, "#2F3A44")

    def let(d):
        d.rectangle((0, 0, 255, 159), fill="#F2DB6A")
        middle(d, (0, 10, 256, 84), "AFFITTASI", BOLD, 46, "#2F3A44")
        middle(d, (0, 88, 256, 146), "chiedere al vicino", HAND, 26, "#2F3A44")

    def call(d):
        d.rectangle((0, 0, 255, 159), fill="#E9ECEF")
        d.rectangle((0, 0, 255, 40), fill="#2A5C8A")
        middle(d, (0, 2, 256, 40), "COMUNE", BOLD, 28, "#FFFFFF")
        middle(d, (0, 46, 256, 100), "TERRE INCOLTE", BOLD, 28, "#2F3A44")
        middle(d, (0, 104, 256, 150), "bando di assegnazione", HAND, 21, "#2A5C8A")

    def name(d):
        d.rounded_rectangle((0, 0, 255, 159), 12, fill="#8A6A48")
        d.rounded_rectangle((9, 9, 246, 150), 8, outline="#F2EBD6", width=5)
        middle(d, (0, 22, 256, 96), "PODERE", BOLD, 50, "#F2EBD6")
        d.line((50, 118, 206, 118), fill="#C8DB8A", width=6)
        for k in range(6):
            d.ellipse((56 + k * 25, 104 + (k % 2) * 16, 74 + k * 25, 114 + (k % 2) * 16), fill="#C8DB8A")
    for k, draw in enumerate((sale, let, call, name)):
        board("cartello_terra_" + SIGNS[k], draw, 9060 + k, 0.05 if k != 2 else 0.02, "#7C5232")


STONE, WOOD, CEMENT, TILES = R(T, 0, 0, 16, 16), R(T, 16, 0, 32, 16), R(T, 32, 0, 48, 16), R(T, 48, 0, 64, 16)
YELLOW, BLUE, STEEL, RED = R(T, 48, 16, 56, 24), R(T, 56, 16, 64, 24), R(T, 48, 24, 56, 32), R(T, 56, 24, 64, 32)


def signs():
    for k in SIGNS:
        c = "cartello_terra_" + k
        p = Piece(c, c, T)
        for n, x in enumerate((1.4, 13)):
            p.box("palo_%d" % n, (x, 0, 7.6), (x + 1.6, 23.4, 9.2), WOOD, SIDES + " up")
        p.box("tavola", (0.2, 11.6, 6.8), (15.8, 22, 7.6), WOOD, ALL, {"north": R(c, 0, 0, 64, 40)})
        p.write()


def gate():
    p = Piece("cancello_podere", T)
    for n, x in enumerate((0, 26)):
        p.box("pilastro_%d" % n, (x, 0, 5), (x + 6, 22, 11), STONE, SIDES)
        p.box("cappello_%d" % n, (x - 0.6 if n else x, 22, 4.4), (x + 6 if n else x + 6.6, 23.6, 11.6), CEMENT, ALL)
    for n, y in enumerate((2.4, 9, 15.6)):
        p.box("traversa_%d" % n, (6.2, y, 7.4), (25.8, y + 1.8, 8.6), WOOD, ALL)
    for n in range(6):
        p.box("doga_%d" % n, (7 + n * 3.2, 1.4, 6.8), (8.8 + n * 3.2, 18.4, 7.4), WOOD, ALL)
    p.box("catenaccio", (22.6, 10.4, 6.2), (26.4, 11.4, 6.8), STEEL, ALL)
    p.write()


def shed():
    p = Piece("casotto_attrezzi", T)
    p.box("muro", (1, 0, 2), (31, 27, 30), STONE, SIDES)
    p.box("porta", (6, 0, 1.4), (16, 22, 2), WOOD, SIDES + " up")
    p.box("architrave", (4.6, 22, 1.2), (17.4, 24.4, 2), WOOD, ALL)
    p.box("maniglia", (14, 10, 0.8), (15, 12.4, 1.4), STEEL, ALL)
    p.box("finestra", (21, 11, 1.5), (27, 18, 2), R(T, 48, 32, 64, 48), "north")
    p.box("davanzale", (20.4, 10, 1), (27.6, 11, 2), CEMENT, ALL)
    p.box("tetto_a", (0, 26.8, 0.4), (32, 28.2, 17), TILES, ALL, turn=("x", -12, (16, 27, 16)))
    p.box("tetto_b", (0, 26.8, 15), (32, 28.2, 31.6), TILES, ALL, turn=("x", 12, (16, 27, 16)))
    p.box("zappa_manico", (28.6, 0, 1), (29.4, 17, 1.8), WOOD, SIDES + " up", turn=("z", 8, (29, 0, 1.4)))
    p.box("zappa_ferro", (26, 16.4, 0.6), (29.4, 17.4, 2.2), STEEL, ALL, turn=("z", 8, (29, 0, 1.4)))
    p.sposta(dz=-16).write()


def crates():
    for k, name in enumerate(FRUIT):
        p = Piece("cassette_podere_" + name, T, ao=False)
        what = R(T, k * 16, 16, k * 16 + 16, 32)
        for n, (x, y, z, a) in enumerate(((0.6, 0, 1, 0), (0.6, 5, 1.2, 3), (0.8, 10, 1, -4), (8.4, 0, 1.4, -3), (8.4, 5, 1, 4))):
            t = ("y", a, (x + 3.5, y, z + 6.5))
            p.box("fondo_%d" % n, (x, y, z), (x + 7, y + 0.8, z + 13), YELLOW, SIDES + " down", turn=t)
            p.box("roba_%d" % n, (x + 0.6, y + 0.8, z + 0.6), (x + 6.4, y + 4.4, z + 12.4), what, SIDES + " up", turn=t)
            for m, (u, v, w, d) in enumerate(((0, 0, 7, 0.6), (0, 12.4, 7, 0.6), (0, 0.6, 0.6, 11.8), (6.4, 0.6, 0.6, 11.8))):
                p.box("bordo_%d%d" % (n, m), (x + u, y + 3.2, z + v), (x + u + w, y + 4.8, z + v + d), YELLOW, ALL, turn=t)
                p.box("lato_%d%d" % (n, m), (x + u, y + 0.8, z + v), (x + u + w, y + 1.8, z + v + d), YELLOW, SIDES, turn=t)
        p.write()


def water():
    p = Piece("pozzo_podere", T)
    p.box("vera", (1, 0, 1), (15, 9, 15), CEMENT, SIDES)
    p.box("orlo", (0.4, 9, 0.4), (15.6, 10.6, 15.6), CEMENT, ALL)
    p.box("coperchio", (3, 10.6, 3), (13, 11.4, 13), STEEL, SIDES + " up")
    p.box("tubo", (7, 11.4, 7), (9, 17, 9), BLUE, SIDES)
    p.box("gomito", (7, 17, 0), (9, 19, 9), BLUE, ALL)
    p.box("saracinesca", (6.4, 17.4, 2.6), (9.6, 21, 4.2), RED, ALL)
    p.box("palo", (12.6, 10.6, 12.6), (14, 26, 14), STEEL, SIDES + " up")
    p.box("quadro", (10.6, 18, 11.4), (15.4, 25, 13), CEMENT, ALL)
    p.box("spia", (12.4, 22, 11.1), (13.4, 23, 11.4), RED, ALL)
    p.write()

    p = Piece("trivella_pozzo", T)
    p.box("telaio", (2, 0, 2), (14, 3, 14), STEEL, ALL)
    p.box("motore", (3, 3, 8.6), (9, 12, 13.6), RED, ALL)
    p.box("scarico", (4, 12, 10), (5, 17, 11), STEEL, SIDES + " up")
    for k, (a, b) in enumerate(((3, 16), (16, 32), (32, 48), (48, 60))):
        p.box("albero_%d" % k, (6.6, a, 5.4), (9.4, b, 7.4), YELLOW, SIDES + (" up" if k == 3 else ""))
        p.box("asta_%d" % k, (7.3, a - 3 if k == 0 else a, 3.4), (8.7, min(b, 56), 4.8), STEEL, SIDES)
    p.box("testa", (5.6, 40, 2.6), (10.4, 46, 5.4), RED, ALL)
    for k, a in enumerate((14, -14)):
        p.box("puntone_%d" % k, (7.4, 3, 8), (8.6, 26, 9.2), STEEL, SIDES, turn=("z", a, (8, 28, 8)))
    p.box("fango", (1, 0, 0.2), (15, 0.6, 2), R(T, 16, 32, 32, 48), SIDES + " up")
    p.write()

    p = Piece("paratoia_consorzio", T)
    p.box("sponda_w", (0, 0, 0), (3, 7, 16), CEMENT, ALL)
    p.box("sponda_e", (13, 0, 0), (16, 7, 16), CEMENT, ALL)
    p.box("fondo", (3, 0, 0), (13, 1, 16), CEMENT, "up")
    p.box("acqua", (3, 1, 8.6), (13, 5, 16), R(T, 48, 32, 64, 48), "up north south")
    for n, x in enumerate((1.6, 13)):
        p.box("guida_%d" % n, (x, 7, 7), (x + 1.4, 18, 9), STEEL, ALL)
    p.box("traversa", (1.6, 18, 6.8), (14.4, 19.6, 9.2), STEEL, ALL)
    p.box("lama", (3, 1, 7.6), (13, 10.6, 8.4), BLUE, ALL)
    p.box("vite", (7.5, 10.6, 7.6), (8.5, 21, 8.4), STEEL, SIDES)
    p.box("volantino_a", (4.6, 21, 7.5), (11.4, 21.8, 8.5), RED, ALL)
    p.box("volantino_b", (7.5, 21, 4.6), (8.5, 21.8, 11.4), RED, ALL)
    p.write()


def work():
    p = Piece("telo_olive", T, ao=False)
    p.box("telo", (0, 0.1, 0), (32, 0.5, 32), R(T, 0, 32, 16, 48), "up")
    rng = random.Random(7)
    for k in range(22):
        x, z = 2 + rng.random() * 27, 2 + rng.random() * 27
        p.box("oliva_%d" % k, (x, 0.5, z), (x + 1.1, 1.5, z + 1.1), R(T, 16, 16, 32, 32), SIDES + " up")
    p.box("mucchio", (12, 0.5, 11), (20, 2.4, 19), R(T, 16, 16, 32, 32), SIDES + " up", turn=("y", 20, (16, 0, 15)))
    p.sposta(dz=-16).write()

    p = Piece("scala_raccolta", T, ao=False)
    for n, x in enumerate((3, 11.6)):
        p.box("montante_%d" % n, (x, 0, 3), (x + 1.4, 31, 4.6), WOOD, SIDES + " up", turn=("x", 14, (8, 0, 4)))
        p.box("gamba_%d" % n, (x + 0.2, 0, 13), (x + 1.2, 30, 14), WOOD, SIDES + " up", turn=("x", -6, (8, 0, 13)))
    for k in range(8):
        p.box("piolo_%d" % k, (4.4, 3 + k * 3.5, 3.3), (11.6, 4.1 + k * 3.5, 4.3), WOOD, ALL, turn=("x", 14, (8, 0, 4)))
    p.write()

    p = Piece("fascine_potatura", T, ao=False)
    twigs = R(T, 16, 32, 32, 48)
    for k, (x, y, z, a) in enumerate(((1, 0, 0, 0), (8.4, 0, 0.6, 4), (4.6, 5, 0.2, -5))):
        t = ("y", a, (x + 3, y, 8))
        p.box("fascina_%d" % k, (x, y, z), (x + 6, y + 5, z + 15), twigs, ALL, turn=t)
        p.box("legaccio_%d" % k, (x - 0.2, y - 0.1 if y else 0, z + 6.6), (x + 6.2, y + 5.2, z + 7.8), YELLOW, SIDES + " up", turn=t)
    p.write()

    p = Piece("rovi", T, ao=False)
    thorns = R(T, 32, 32, 48, 48)
    for k, (x, z, h, a) in enumerate(((5, 5, 11, 45), (5, 5, 11, -45), (11, 10, 13, 20), (11, 10, 13, -70), (8, 13, 8, 0), (3, 12, 7, 90))):
        p.box("ramo_%d" % k, (x - 6, 0, z), (x + 6, h, z + 0.02), thorns, "north south", turn=("y", a, (x, 0, z)))
    p.box("groviglio", (3, 0.4, 4), (13, 7, 13), thorns, SIDES + " up", turn=("y", 15, (8, 0, 8)))
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "podere")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (signs, gate, shed, crates, water, work):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
