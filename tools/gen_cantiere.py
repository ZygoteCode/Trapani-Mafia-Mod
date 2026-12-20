#!/usr/bin/env python3
"""
The building site of a front (phase 19 [UL-38]): the scaffold of galvanised tubes with its steel planks, the guard rails and the toe boards, the green net of
an ordinary site or the printed cloth of a restoration (a generic front drawn on it, no name); the hoist on its flag arm at the top, its rope and the black
bucket; the concrete mixer on the pavement. Textures and first drafts as tools/gen_industria.py does; drawn facing north, the street at z = 0.

  ponteggio, ponteggio_telo     tratto base (the posts on their plates, the way under free), fusto, capitello (the guard rail over the eaves)
  argano_ponteggio              the winch on its post, the arm reaching out over the next cell
  fune_argano                   tratto base (the bucket on its hook), fusto (the rope), capitello (the rope under the arm)
  betoniera                     the orange drum tipped on its stand, two wheels, the motor

    python tools/gen_cantiere.py                    draws the textures and writes the draft (.../block/cantiere)
    python tools/blockbench_mcp.py porta cantiere   takes it through the MCP: project, checks, exports
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "cantiere")
for name, size in (("tubi_ponteggio", 16), ("tavole_ponteggio", 16), ("rete_ponteggio", 32), ("telo_ponteggio", 32), ("argano_motore", 16), ("betoniera", 32)):
    draft.SIZES[name] = size


def textures():
    t = Sheet(16, 16, 5380)  # galvanised steel: pale grey, a little speckled, the clamps darker
    for y in range(16):
        for x in range(16):
            t.px(x, y, shade(hexc("#AEB4B8"), 1.0 + t.rng.uniform(-0.07, 0.07) - (0.18 if y in (0, 15) else 0)))
    t.save("tubi_ponteggio")
    p = Sheet(16, 16, 5381)  # the steel planks, with their rows of holes
    for y in range(16):
        for x in range(16):
            c = shade(hexc("#8E9498"), 1.0 + p.rng.uniform(-0.05, 0.05))
            if x % 4 == 2 and y % 3 == 1:
                c = hexc("#3A3E42")
            if x in (0, 15):
                c = shade(c, 0.8)
            p.px(x, y, c)
    p.save("tavole_ponteggio")
    n = Sheet(32, 32, 5382)  # the green net: threads, holes one sees through
    for y in range(32):
        for x in range(32):
            if x % 3 == 0 or y % 3 == 0:
                n.px(x, y, shade(hexc("#3F8F4A"), 1.0 + n.rng.uniform(-0.08, 0.08)))
            else:
                n.px(x, y, (0, 0, 0, 0))
    n.save("rete_ponteggio")
    c = Sheet(32, 32, 5383)  # the printed cloth of a restoration: a pale front of stone, one tall window to a block, its frame and sill, the joints
    for y in range(32):
        for x in range(32):
            col = shade(hexc("#E9DFC8"), 1.0 + c.rng.uniform(-0.025, 0.025))
            if y % 8 == 0 or (x + (y // 8) * 8) % 16 == 0:
                col = shade(col, 0.93)  # the joints of the ashlar, drawn faintly
            if 9 <= x <= 22 and 6 <= y <= 27:  # the window, its frame
                inner = 11 <= x <= 20 and 8 <= y <= 25
                col = (hexc("#8FA4AE") if (x + y) % 7 else hexc("#B8C8CE")) if inner else hexc("#B5A688")
            if 8 <= x <= 23 and 27 <= y <= 28:
                col = hexc("#A89878")  # the sill
            c.px(x, y, col)
    c.save("telo_ponteggio")
    m = Sheet(16, 16, 5384)  # the winch: orange box, black drum and grey cable
    for y in range(16):
        for x in range(16):
            col = hexc("#E07A1E") if y < 10 else hexc("#2A2A2C")
            if y >= 10 and x % 2 == 0:
                col = hexc("#6A6E72")
            m.px(x, y, shade(col, 1.0 + m.rng.uniform(-0.05, 0.05)))
    m.save("argano_motore")
    b = Sheet(32, 32, 5385)  # the mixer: the glossy orange drum with its spiral fins (top), the grey frame and the black tyre (bottom)
    for y in range(32):
        for x in range(32):
            if y < 16:
                gloss = 1.16 if 3 <= y <= 5 else 1.0 - 0.02 * abs(y - 4)
                col = shade(hexc("#F26A12"), gloss + b.rng.uniform(-0.02, 0.02))
                if y in (8, 9):
                    col = shade(hexc("#F26A12"), 0.8)  # the ring round the middle of the drum
                if y in (0, 15):
                    col = shade(col, 0.72)
            elif y < 24:
                col = shade(hexc("#6C7276"), 1.0 + b.rng.uniform(-0.05, 0.05))
            else:
                col = shade(hexc("#1E1E20"), 1.0 + b.rng.uniform(-0.05, 0.05))
            b.px(x, y, col)
    b.save("betoniera")


TUBE, PLANK = R("tubi_ponteggio", 0, 0, 16, 16, True), R("tavole_ponteggio", 0, 0, 16, 16, True)
NET, CLOTH = R("rete_ponteggio", 0, 0, 32, 32, False), R("telo_ponteggio", 0, 0, 32, 32, False)
WINCH, DRUM = R("argano_motore", 0, 0, 16, 10, False), R("argano_motore", 0, 10, 16, 16, False)
MIX_DRUM, MIX_FRAME, MIX_TYRE = R("betoniera", 0, 0, 32, 16, False), R("betoniera", 0, 16, 32, 24, True), R("betoniera", 0, 24, 32, 32, True)


def scaffold(name, skin, cover):
    for part in ("base", "fusto", "capitello"):
        p = Piece(name + "_" + part, "tubi_ponteggio", "tavole_ponteggio", skin)
        for post, (x0, z0) in (("montante_fuori", (0, 1)), ("montante_dentro", (0, 13.8))):
            p.box(post, (x0, 0, z0), (x0 + 1.2, 16, z0 + 1.2), TUBE, "north south east west")
        if part == "base":
            p.box("basetta_fuori", (-1, 0, 0), (2.2, 0.4, 3.2), TUBE, "north south east west up")
            p.box("basetta_dentro", (-1, 0, 12.8), (2.2, 0.4, 16), TUBE, "north south east west up")
            p.box("corrente_fuori", (0, 13, 1), (16, 14.2, 2.2), TUBE, "north south up down")
            p.box("corrente_dentro", (0, 13, 13.8), (16, 14.2, 15), TUBE, "north south up down")
            p.box("traverso", (0, 13, 2.2), (1.2, 14.2, 13.8), TUBE, "east west up down")
        else:
            p.box("tavolato", (0, 0, 2.2), (16, 0.8, 13.8), PLANK, "up down north south")
            p.box("corrente_fuori", (0, 0, 1), (16, 1.2, 2.2), TUBE, "north south up down")
            p.box("corrente_dentro", (0, 0, 13.8), (16, 1.2, 15), TUBE, "north south up down")
            p.box("fermapiede", (0, 0.8, 2.2), (16, 3.4, 2.6), PLANK, "north south up")
            p.box("parapetto_basso", (0, 7.4, 0.6), (16, 8.4, 1.4), TUBE, "north south up down")
            p.box("parapetto_alto", (0, 14.6, 0.6), (16, 15.6, 1.4), TUBE, "north south up down")
            # the diagonal of the bay, on the outer face
            p.box("diagonale", (-3.3, 7.4, 0.4), (19.3, 8.6, 1.0), TUBE, "north south up down", turn=("z", 45, (8, 8, 0.7)))
            if part == "fusto":
                p.box("copertura", (0, 0, 0.2), (16, 16, 0.2), cover, "north south")
            else:
                p.box("copertura", (0, 0, 0.2), (16, 8, 0.2), cover, "north south")
        p.write()


def hoist():
    p = Piece("argano_ponteggio", "tubi_ponteggio", "argano_motore")
    p.box("palo", (6.8, 0, 6.8), (9.2, 24, 9.2), TUBE, "north south east west up")
    p.box("bandiera", (7.2, 21, -11), (8.8, 22.6, 9), TUBE, "north south east west up down")
    p.box("puntone", (7.4, 12, -2.4), (8.6, 13.2, 7), TUBE, "east west up down", turn=("x", -45, (8, 16, 2)))
    p.box("carrucola", (7, 19.4, -11), (9, 21, -9), DRUM, "north south east west down")
    p.box("motore", (4.4, 6, 9.2), (11.6, 14, 15.6), WINCH, "north south east west up")
    p.box("tamburo", (5, 3.6, 9.6), (11, 6, 15), DRUM, "north south east west down")
    p.box("fune_palo", (7.7, 6, 9.4), (8.3, 20.4, 10), DRUM, "north south east west")
    p.box("fune_braccio", (7.7, 20.4, -10), (8.3, 21, 10), DRUM, "north south east west down")
    p.write()


def rope():
    for part in ("base", "fusto", "capitello"):
        p = Piece("fune_argano_" + part, "tubi_ponteggio", "argano_motore")
        if part == "base":
            p.box("fune", (7.6, 9, 5.6), (8.4, 16, 6.4), DRUM, "north south east west")
            p.box("gancio", (7.2, 7.4, 5.4), (8.8, 9, 6.6), TUBE, "north south east west down")
            p.box("secchio", (4.4, 1, 2.8), (11.6, 7, 10), DRUM, "north south east west up down")
            p.box("manico", (7.6, 7, 3), (8.4, 7.6, 9.8), TUBE, "north south up down")
        elif part == "fusto":
            p.box("fune", (7.6, 0, 5.6), (8.4, 16, 6.4), DRUM, "north south east west")
        else:
            # up into the pulley of the arm, whose underside is at 3.4 pixels of this block
            p.box("fune", (7.6, 0, 5.6), (8.4, 3.4, 6.4), DRUM, "north south east west")
        p.write()


def mixer():
    p = Piece("betoniera", "betoniera", "tubi_ponteggio")
    p.box("telaio", (3, 3, 4), (13, 5, 12), MIX_FRAME, ALL)
    p.box("gamba", (7, 0, 3), (9, 3, 5), MIX_FRAME, "north south east west")
    p.box("asse", (1.2, 1.6, 9.4), (14.8, 2.6, 10.4), TUBE, "north south up down")
    for side, x, out in (("sx", 0.8, -0.4), ("dx", 13.8, 1.4)):
        p.box("ruota_" + side, (x, 0, 7.8), (x + 1.4, 4.4, 12.2), MIX_TYRE, ALL)
        p.box("mozzo_" + side, (x + out, 1.4, 9.2), (x + out + 0.4, 3, 10.8), MIX_FRAME, "north south east west up down")
    p.box("motore", (10, 5, 9), (14, 9, 13), MIX_FRAME, ALL)
    tilt = ("x", -22.5, (8, 9, 8))
    p.box("fondo", (4.6, 4.6, 4.6), (11.4, 5.4, 11.4), MIX_DRUM, "north south east west down", turn=tilt)
    p.box("tamburo", (3.6, 5.4, 3.6), (12.4, 12.6, 12.4), MIX_DRUM, "north south east west up", turn=tilt)
    p.box("spalla", (4.4, 12.6, 4.4), (11.6, 14, 11.6), MIX_DRUM, "north south east west up", turn=tilt)
    p.box("bocca", (5.4, 14, 5.4), (10.6, 15.6, 10.6), MIX_DRUM, "north south east west up", {"up": MIX_TYRE}, turn=tilt)
    p.box("manubrio", (4, 6, 13.4), (12, 7, 15.4), TUBE, "north south east west up down")
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    scaffold("ponteggio", "rete_ponteggio", NET)
    scaffold("ponteggio_telo", "telo_ponteggio", CLOTH)
    hoist()
    rope()
    mixer()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
