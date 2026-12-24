#!/usr/bin/env python3
"""
What the fire brigade trains on (phase 26 [VF-30, VF-42]): the mock plane of the airport of Birgi, a tube of steel with a wing, an engine and a tail, black with old smoke; and the pieces of the course one runs round the tower.

    python tools/gen_esercitazioni.py                         draws the textures and writes the drafts (.../block/esercitazioni)
    python tools/blockbench_mcp.py porta esercitazioni        takes them through the MCP: project, checks, exports
"""
import math
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, SIDES, board, middle
from gen_rifatti import shade, smooth, tondo

E, SIGN = "esercitazioni", "sagoma_scritta"
draft.SIZES.update({E: 64, SIGN: 64})
TAN = math.tan(math.radians(22.5))


def q(col, row):
    return R(E, 16 * col, 16 * row, 16 * col + 16, 16 * row + 16)


STEEL, RUST, SOOT, DARK = (q(k, 0) for k in range(4))
YELLOW, WOOD, RUBBER, RED = (q(k, 1) for k in range(4))
GRATE, WHITE, ROPE, SAND = (q(k, 2) for k in range(4))


def textures():
    rng = random.Random(2730)
    s = Sheet(64, 64, 9800)
    smooth(s, 0, 0, 16, 16, "#8E969C", 1.08, 0.84, spread=0.03)
    smooth(s, 48, 0, 64, 16, "#2C2F34", 1.12, 0.86, spread=0.02)
    smooth(s, 16, 16, 32, 32, "#B98A55", 1.08, 0.88, spread=0.05)
    smooth(s, 48, 16, 64, 32, "#C2201C", 1.08, 0.84)
    smooth(s, 16, 32, 32, 48, "#F0EFE8", 1.03, 0.9)
    smooth(s, 48, 32, 64, 48, "#CDB98A", 1.06, 0.9, spread=0.06)
    for y in range(16):
        for x in range(16):
            stain = rng.random()
            s.px(16 + x, y, shade(hexc("#8A5A3A" if stain < 0.42 else "#7D858B" if stain < 0.8 else "#6B4630"), 0.86 + rng.random() * 0.22))  # rust over the steel
            up = (15 - y) / 15
            s.px(32 + x, y, shade(hexc("#33302E"), 0.62 + 0.5 * (rng.random() * 0.5 + (0.4 if (x * 3 + y) % 7 == 0 else 0)) + 0.1 * up))  # smoke of many times
            s.px(x, 16 + y, hexc("#E9BE28") if ((x + y) // 4) % 2 else hexc("#26272B"))
            s.px(32 + x, 16 + y, shade(hexc("#2B2C30"), 0.8 if y % 4 == 3 else 1.1))
            s.px(x, 32 + y, hexc("#6E767C") if x % 4 == 0 or y % 4 == 0 else (0, 0, 0, 0))
            s.px(32 + x, 32 + y, shade(hexc("#D8CBA8"), 0.76 if (x + y) % 4 == 0 else 1.02))
    for x in range(64):
        for y in range(48, 64):
            s.px(x, y, hexc("#808080"))
    s.save(E)

    def words(d):
        d.rectangle((0, 0, 255, 63), fill="#8E969C")
        middle(d, (0, 0, 256, 64), "ESERCITAZIONI", BOLD, 30, "#C2201C")
        d.rectangle((0, 64, 255, 127), fill="#8E969C")
        middle(d, (0, 64, 256, 128), "VIGILI DEL FUOCO", BOLD, 26, "#2C2F34")
    board(SIGN, words, 9801, 0.06, "#8E969C")


def tube(p, name, x0, x1, cy, cz, r, paint, faces="north south up down", ends=""):
    """A round thing that lies along x: four boxes, eight sides."""
    half = r * TAN
    for k, (dy, dz, turn) in enumerate(((r, half, 0), (half, r, 0), (r, half, 45), (half, r, 45))):
        off = 0.02 if turn else 0
        here = {"up": ("up", "down"), "side": ("north", "south")}
        sides = [f for f in faces.split() if f in (here["up"] if dy > dz else here["side"])] if True else []
        shown = " ".join(sides + ends.split())
        if shown:
            p.box("%s_%d" % (name, k), (x0 + off, cy - dy, cz - dz), (x1 - off, cy + dy, cz + dz), paint, shown, turn=("x", turn, ((x0 + x1) / 2, cy, cz)) if turn else None)


def plane():
    """Five metres of plane: one goes round it, one aims at it, it never burns away."""
    p = Piece("sagoma_aereo", E, SIGN)
    cy, cz, r = 24, 30, 15
    tube(p, "fusoliera_a", 14, 40, cy, cz, r, STEEL)
    tube(p, "fusoliera_b", 40, 64, cy, cz, r, RUST)
    # the nose, in three steps, and the glass that is not there any more
    tube(p, "muso_a", 8, 14, cy - 0.6, cz, 13.4, STEEL, ends="west")
    tube(p, "muso_b", 3.4, 8, cy - 1.4, cz, 10.6, STEEL, ends="west")
    tube(p, "muso_c", 0.6, 3.4, cy - 2.2, cz, 6.6, DARK, ends="west")
    p.box("cabina", (7.6, 30, 24), (13.6, 35.6, 36), DARK, "west north south up")
    # the tail goes up
    tube(p, "coda_a", 64, 71, cy + 1.6, cz, 12.4, RUST, ends="east")
    tube(p, "coda_b", 71, 77, cy + 3.4, cz, 8.8, RUST, ends="east")
    p.box("deriva", (65, 36, 29), (78, 59, 31), STEEL, ALL)
    p.box("deriva_bordo", (62.6, 36, 29.2), (66.4, 52, 30.8), RUST, ALL, turn=("z", -14, (66, 36, 30)))
    for k, z in enumerate((14, 31)):
        p.box("piano_coda_%d" % k, (68, 30, z), (77, 31.6, z + 15), STEEL, ALL)
    # what one sees of the inside: the door, the holes of the windows, the smoke over them
    front = cz - r - 0.03
    p.box("porta", (18, 13, front), (26, 31, front + 0.1), SOOT, "north")
    for side, z in (("north", front), ("south", cz + r - 0.07)):
        for k in range(5):
            x = 30 + 6.4 * k
            p.box("finestrino_%s_%d" % (side, k), (x, 24, z), (x + 3.4, 29, z + 0.1), DARK, side)
            if k % 2 == 0:
                p.box("fumo_%s_%d" % (side, k), (x - 0.8, 29, z + (0.01 if side == "south" else -0.01)), (x + 4.4, 30.3, z + 0.1), SOOT, side)
    p.box("scritta", (30, 15.6, front - 0.02), (60, 22, front + 0.08), R(SIGN, 0, 0, 64, 16), "north")
    # the wing towards us, with its engine
    p.box("ala", (30, 12.6, 1), (50, 15.4, 18), STEEL, ALL)
    p.box("ala_bordo", (27.4, 13, 1.2), (31, 15, 17.8), RUST, ALL)
    tube(p, "motore", 25, 43, 6.8, 7.4, 5.2, STEEL, ends="west east")
    tube(p, "motore_bocca", 24.6, 25.4, 6.8, 7.4, 4.2, SOOT, ends="west")
    p.box("pilone", (32, 11, 6.4), (42, 13, 8.4), DARK, SIDES)
    # the cradles and the pan with the grate, that keeps the burning fuel of the drill
    for k, x in enumerate((20, 56)):
        for m, z in enumerate((18, 39)):
            p.box("gamba_%d%d" % (k, m), (x, 0, z), (x + 2.4, 13, z + 2.4), DARK, SIDES)
        p.box("sella_%d" % k, (x - 0.4, 8.6, 17), (x + 2.8, 11, 43), YELLOW, ALL)
    p.box("vasca", (12, 0, 16), (45, 0.7, 44), DARK, "north south west up")
    p.box("vasca_b", (45, 0, 16), (68, 0.7, 44), DARK, "north south east up")
    p.box("grata", (13, 1.1, 17), (44, 1.12, 43), GRATE, "up")
    p.box("grata_b", (45, 1.1, 17), (67, 1.12, 43), GRATE, "up")
    draft_shift(p, 32)


def draft_shift(p, by):
    """The cells go away from who looks: what is drawn from 0 on is moved to where they are."""
    from gen_pompieri import deep
    deep(p, by)


def hurdle():
    """The wall one goes over, with its rope."""
    p = Piece("muro_percorso", E)
    p.box("piede_a", (1, 0, 2), (3, 1.6, 14), DARK, ALL)
    p.box("piede_b", (29, 0, 2), (31, 1.6, 14), DARK, ALL)
    for k, x in enumerate((1.4, 29)):
        p.box("montante_%d" % k, (x, 1.6, 6.8), (x + 1.6, 21, 9.2), DARK, SIDES + " up")
    for n in range(4):
        p.box("tavola_%d" % n, (2.6, 1.8 + 4.8 * n, 7.2), (29.4, 6.2 + 4.8 * n, 8.8), WOOD if n % 2 else RED, ALL)
    p.box("bordo", (1.2, 21, 6.6), (30.8, 21.8, 9.4), YELLOW, ALL)
    p.write()


def beam():
    """The beam one walks on, and the bags of sand to carry."""
    p = Piece("trave_percorso", E)
    p.box("trave", (0, 6.6, 6), (32, 9, 10), WOOD, ALL)
    p.box("riga", (0, 9.01, 7.4), (32, 9.02, 8.6), YELLOW, "up")
    for k, x in enumerate((3, 26)):
        p.box("cavalletto_%d" % k, (x, 0, 4), (x + 2.6, 6.6, 12), DARK, SIDES)
        p.box("piede_%d" % k, (x - 0.6, 0, 2.6), (x + 3.2, 1, 13.4), DARK, ALL)
    p.write()
    p = Piece("sacchi_percorso", E)
    for k, (x, y, z, turn) in enumerate(((1.4, 0, 3, 6), (8.4, 0, 3.4, -8), (4.8, 4, 3.2, 4))):
        p.box("sacco_%d" % k, (x, y, z), (x + 6.4, y + 4.1, z + 9.6), SAND, ALL, turn=("y", turn, (x + 3, y, z + 5)))
        p.box("legaccio_%d" % k, (x + 2.2, y + 1, z - 1), (x + 4, y + 3, z), ROPE, ALL, turn=("y", turn, (x + 3, y, z + 5)))
    p.write()


def dummy():
    """The dummy one drags to safety: a boiler suit filled with sand."""
    p = Piece("manichino_percorso", E)
    p.box("busto", (10, 0, 5), (20, 4.6, 11), RED, ALL)
    p.box("fascia", (13, 4.61, 5), (15, 4.7, 11), WHITE, "up")
    p.box("testa", (20.4, 0.2, 5.4), (25.4, 5, 10.6), SAND, ALL)
    for k, z in enumerate((5, 8.2)):
        p.box("gamba_%d" % k, (0.6, 0, z), (10, 3, z + 2.8), DARK, ALL, turn=("y", 5 if k else -5, (10, 0, z + 1.4)))
    for k, z in enumerate((2, 11.2)):
        p.box("braccio_%d" % k, (11, 0, z), (19.4, 2.4, z + 2.8), RED, ALL, turn=("y", -14 if k else 14, (19, 0, z + 1.4)))
    p.box("imbracatura", (16, 4.62, 4.8), (17, 5.2, 11.2), YELLOW, ALL)
    p.write()


def bell():
    """The bell at the end of the course: one rings it and the time stops."""
    p = Piece("campana_percorso", E)
    p.box("base", (3, 0, 4), (13, 1, 12), DARK, ALL)
    p.box("palo", (7.2, 1, 9), (8.8, 27, 10.6), YELLOW, SIDES + " up")
    p.box("braccio", (7.4, 24, 3.4), (8.6, 25.4, 9), YELLOW, ALL)
    tondo(p, "campana", 8, 5.2, 2.4, 19, 23.6, STEEL, (E, 0, 0))
    tondo(p, "bocca", 8, 5.2, 3.1, 18, 19.2, RUST, (E, 0, 0))
    p.box("batacchio", (7.6, 15.6, 4.8), (8.4, 19, 5.6), DARK, SIDES + " down")
    p.box("cordino", (7.8, 9, 5), (8.2, 15.6, 5.4), ROPE, SIDES)
    p.write()


def fires():
    """What burns in the yard for who learns to put it out: a pan of oil on its stove, a box with the current on, a pile of pallets. The flames are of the game."""
    p = Piece("padella_prova", E)
    for k, (x, z) in enumerate(((2, 2), (12.6, 2), (2, 12.6), (12.6, 12.6))):
        p.box("gamba_%d" % k, (x, 0, z), (x + 1.4, 8.4, z + 1.4), DARK, SIDES)
    p.box("piano", (1.2, 8.4, 1.2), (14.8, 9.6, 14.8), STEEL, ALL)
    p.box("traversa", (2.6, 3, 2.4), (13.4, 3.8, 3.2), DARK, ALL)
    p.box("bombola", (5, 0, 7), (10, 6.4, 12), RED, ALL)
    p.box("bombola_collo", (6.6, 6.4, 8.6), (8.4, 7.6, 10.4), STEEL, SIDES)
    tondo(p, "fornello", 8, 8, 3.4, 9.6, 10.6, DARK, (E, 48, 0))
    tondo(p, "padella", 8, 8, 5.2, 10.6, 12.4, STEEL, (E, 32, 0))
    p.box("olio", (4.4, 12.2, 4.4), (11.6, 12.42, 11.6), SOOT, "up")
    p.box("manico", (7.2, 11.4, -3.6), (8.8, 12.4, 3), DARK, ALL)
    p.write()
    p = Piece("quadro_prova", E)
    p.box("base", (2, 0, 5), (14, 1.4, 13), DARK, ALL)
    for k, x in enumerate((3.4, 11.4)):
        p.box("palo_%d" % k, (x, 1.4, 9), (x + 1.2, 12, 10.2), STEEL, SIDES)
    p.box("cassa", (2, 9, 7), (14, 27, 12), STEEL, ALL)
    p.box("fondo", (2.8, 9.8, 6.9), (13.2, 26.2, 7), DARK, "north")
    for row in range(3):
        for col in range(4):
            x, y = 3.8 + 2.3 * col, 21.6 - 5 * row
            p.box("interruttore_%d%d" % (row, col), (x, y, 6.2), (x + 1.5, y + 3, 7), WHITE if (row + col) % 3 else RED, "north up down west east")
    p.box("sportello", (13.6, 9, 0.4), (14.4, 27, 7), YELLOW, ALL, turn=("y", -22.5, (14, 18, 7)))
    p.box("cavi", (6, 1.4, 9.2), (10, 9, 10), RUBBER, SIDES)
    p.write()
    p = Piece("catasta_prova", E)
    p.box("vasca", (0.6, 0, 0.6), (15.4, 1.6, 15.4), DARK, ALL)
    for layer in range(5):
        y = 1.6 + 2.2 * layer
        for k in range(4):
            a = 1.6 + 3.7 * k
            lo, hi = ((a, y, 1.4), (a + 1.9, y + 2.2, 14.6)) if layer % 2 else ((1.4, y, a), (14.6, y + 2.2, a + 1.9))
            p.box("legno_%d%d" % (layer, k), lo, hi, WOOD if (layer + k) % 3 else SOOT, ALL)
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", E)
    shutil.rmtree(draft.OUT, ignore_errors=True)
    textures()
    for what in (plane, hurdle, beam, dummy, bell, fires):
        what()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
