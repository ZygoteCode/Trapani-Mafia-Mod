#!/usr/bin/env python3
"""
The marble works of Custonaci (phase 20 [PV-23]): the blocks as they come from the quarry, with the marks of the drill, the gang saw with its blades in a block, the slabs on their rack, the
easel where one looks at them one at a time (a clean one, one with veins, a cracked one), the skip of the pieces, the board of what one has to wear, the sign. The stone is the Perlato: ivory,
with its shells. No firm, no brand.

    python tools/gen_marmo.py                    draws the textures and writes the drafts (.../block/marmo)
    python tools/blockbench_mcp.py porta marmo   takes them through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_paese import BOLD, HAND, NARROW, board, middle
from gen_rifatti import SIDES, shade, smooth

M, K = "marmo_blocco", "marmo_macchine"
LASTRE = ("perfetta", "venata", "crepata")
draft.SIZES.update({M: 64, K: 64, "insegna_segheria": (128, 64), "cartello_dpi": 64, **{"lastra_" + n: 64 for n in LASTRE}})


def perlato(s, x0, y0, x1, y1, light=1.0, shells=1.0):
    """Ivory with a wide slow cloud in it and the small shells that give it its name: rings, never single dots."""
    c = hexc("#E9DDC4")
    for y in range(y0, y1):
        for x in range(x0, x1):
            cloud = 0.03 * math.sin(x * 0.21 + y * 0.13) + 0.025 * math.sin(x * 0.07 - y * 0.19 + 2)
            s.px(x, y, shade(c, light * (1 + cloud + s.rng.uniform(-0.008, 0.008))))
    for _ in range(int((x1 - x0) * (y1 - y0) / 190 * shells)):
        x, y = s.rng.randrange(x0, max(x0 + 1, x1 - 4)), s.rng.randrange(y0, max(y0 + 1, y1 - 3))
        for dx, dy, k in ((1, 0, "#F8F1E0"), (2, 0, "#F8F1E0"), (0, 1, "#F8F1E0"), (3, 1, "#C9B48E"), (1, 2, "#C9B48E"), (2, 2, "#C9B48E"), (1, 1, "#DCCBA8"), (2, 1, "#DCCBA8")):
            if x + dx < x1 and y + dy < y1:
                s.px(x + dx, y + dy, hexc(k))


def textures():
    s = Sheet(64, 64, 7500)
    perlato(s, 0, 0, 32, 32)  # a face cut by the wire, smooth
    perlato(s, 32, 0, 64, 32, 0.95)  # a face that was broken along the holes of the drill
    for x in range(35, 64, 7):
        for y in range(32):
            s.px(x, y, shade(hexc("#C9B48E"), 0.92)), s.px(x + 1 if x < 63 else x, y, shade(hexc("#F4EAD4"), 1.0))
    perlato(s, 0, 32, 32, 64, 1.06)  # above, in the light
    for k, y in enumerate((40, 41, 52)):  # the number of the block in red paint is a stroke, not a name
        for x in range(6, 14):
            if k < 2 or x % 3:
                s.px(x, y, hexc("#B8453A"))
    perlato(s, 32, 32, 64, 64, 0.9, 2.2)  # what is broken
    s.save(M)

    s = Sheet(64, 64, 7510)
    smooth(s, 0, 0, 32, 32, "#3E6FA0", stains=((5, 8, 3, 12, 0.94), (20, 3, 4, 10, 1.05), (12, 22, 6, 5, 0.95)))  # the blue of the frame
    for y in range(8):
        for x in range(32):
            s.px(32 + x, y, hexc("#E2B02C") if (x + y) // 4 % 2 else hexc("#2C2E32"))  # the edge one keeps away from
    smooth(s, 32, 8, 48, 24, "#B9BFC4", 1.12, 0.86)  # steel
    smooth(s, 48, 8, 64, 24, "#4A4D52")  # rubber and iron
    for y in range(8):  # the blades: bright and dark by turns
        for x in range(32):
            s.px(32 + x, 24 + y, shade(hexc("#C9CFD4" if x % 4 < 2 else "#5C6268"), 1.05 - 0.02 * y))
    smooth(s, 0, 32, 32, 48, "#A9793F", stains=((0, 4, 32, 1, 0.8), (0, 9, 32, 1, 0.8), (0, 14, 32, 1, 0.8)))  # the boards the slabs stand on
    smooth(s, 32, 32, 48, 48, "#B8453A")  # the red of the buttons and of the skip
    smooth(s, 48, 32, 64, 48, "#C9D4D8", 1.05, 0.95)  # the water with the dust of the stone
    s.save(K)

    for name in LASTRE:
        s = Sheet(64, 64, 7520 + len(name))
        perlato(s, 0, 0, 60, 56, 1.06, 0.8)
        if name == "venata":  # two veins that wander, golden, with a pale edge: that is worth more, not less
            for phase, slope, y0 in ((0.4, 0.42, 6), (2.1, 0.3, 26)):
                for x in range(60):
                    y = y0 + x * slope + 3.4 * math.sin(x * 0.17 + phase) + 1.3 * math.sin(x * 0.51)
                    for d, k in ((-1, "#F6EEDC"), (0, "#C08A4A"), (1, "#A8743A"), (2, "#D9BC90")):
                        if 0 <= int(y) + d < 56:
                            s.px(x, int(y) + d, hexc(k))
        if name == "crepata":  # a crack from the top edge, that branches: thin, dark, with corners
            x, y = 38.0, 0
            while y < 56:
                for d in (0, 1):
                    s.px(min(59, int(x) + d), y, hexc("#4A3E30" if d == 0 else "#8A7656"))
                if 20 <= y <= 36:
                    s.px(min(59, int(x) + (y - 20)), min(55, y), hexc("#5C4E3C"))
                x += (-1.7 if y % 9 < 5 else 1.1) * 0.55
                y += 1
            for dx in range(7):  # and a corner that has gone
                for dy in range(7 - dx):
                    s.px(59 - dx, dy, hexc("#8E8068"))
        for x in range(60):  # the polished edge
            s.px(x, 56, hexc("#FBF6EA")), s.px(x, 57, hexc("#CDBB98")), s.px(x, 58, hexc("#CDBB98"))
        s.save("lastra_" + name)

    def works(d):
        d.rounded_rectangle((0, 0, 479, 207), 10, fill="#2F5478")
        d.rounded_rectangle((8, 8, 471, 199), 8, outline="#E9DDC4", width=5)
        middle(d, (8, 14, 471, 98), "MARMI", BOLD, 72, "#F6EFDF")
        d.line((60, 106, 419, 106), fill="#E9DDC4", width=3)
        middle(d, (8, 106, 471, 152), "segheria e lavorazione", HAND, 34, "#F6EFDF")
        middle(d, (8, 150, 471, 194), "Perlato di Sicilia", NARROW, 30, "#E9DDC4")
    board("insegna_segheria", works, 7530, 0.03, "#5E7E9A", (128, 64))

    def wear(d):
        d.rectangle((0, 0, 255, 255), fill="#F4F1E8")
        d.rectangle((0, 0, 255, 46), fill="#1F5FA8")
        middle(d, (0, 0, 255, 46), "OBBLIGATORI", BOLD, 30, "#FFFFFF")
        for k, (x, y, text) in enumerate(((66, 100, "casco"), (190, 100, "guanti"), (66, 196, "cuffie"), (190, 196, "scarpe"))):
            d.ellipse((x - 34, y - 38, x + 34, y + 30), fill="#1F5FA8")
            if k == 0:
                d.pieslice((x - 22, y - 26, x + 22, y + 22), 180, 360, fill="#FFFFFF"), d.rectangle((x - 27, y - 3, x + 27, y + 3), fill="#FFFFFF")
            elif k == 1:
                d.rounded_rectangle((x - 13, y - 12, x + 13, y + 20), 5, fill="#FFFFFF"), [d.rounded_rectangle((x - 13 + 7 * n, y - 26, x - 8 + 7 * n, y - 4), 2, fill="#FFFFFF") for n in range(4)]
            elif k == 2:
                d.arc((x - 20, y - 28, x + 20, y + 14), 180, 360, fill="#FFFFFF", width=6), [d.rounded_rectangle((x + s * 20 - 7, y - 10, x + s * 20 + 7, y + 14), 4, fill="#FFFFFF") for s in (-1, 1)]
            else:
                d.rectangle((x - 16, y - 24, x + 2, y + 14), fill="#FFFFFF"), d.rounded_rectangle((x - 16, y, x + 22, y + 14), 6, fill="#FFFFFF")
            middle(d, (x - 50, y + 30, x + 50, y + 54), text, NARROW, 22, "#1F3C5C")
    board("cartello_dpi", wear, 7540, 0.02, "#8A8780", (64, 64))


CUT, DRILL, TOP, ROUGH = R(M, 0, 0, 32, 32), R(M, 32, 0, 64, 32), R(M, 0, 32, 32, 64), R(M, 32, 32, 64, 64)
BLUE, HAZARD, STEEL, IRON, BLADES = R(K, 0, 0, 32, 32, True), R(K, 32, 0, 64, 8, True), R(K, 32, 8, 48, 24, True), R(K, 48, 8, 64, 24, True), R(K, 32, 24, 64, 32)
PLANK, RED, WET = R(K, 0, 32, 32, 48, True), R(K, 32, 32, 48, 48, True), R(K, 48, 32, 64, 48, True)


def quarter(name, x0, y0, x1, y1, z0, z1, p, faces, paints):
    p.box(name, (x0, y0, z0), (x1, y1, z1), CUT, faces, paints)


def block():
    """A block of the quarry: two metres by two, cut by the wire on two sides and broken along the holes on the others, on two beams."""
    p = Piece("blocco_marmo", M, K, ao=False)
    for cx in range(2):
        for cz in range(2):
            x0, x1, z1, z0 = (0.6, 16) if cx == 0 else (16, 31.2), None, 15.4 - 16 * cz, None
            a, b = x0
            back = 0 if cz == 0 else -15.2
            top = "up " + ("west " if cx == 0 else "east ") + ("south" if cz == 0 else "north")
            u = 0 if cx == 0 else 16
            p.box("sasso_%d%d_basso" % (cx, cz), (a, 1.6, back), (b, 16, z1 if cz == 0 else 0), CUT, top.replace("up ", ""), {"west": R(M, 32, 16, 48, 32), "east": R(M, 48, 16, 64, 32), "south": R(M, u, 16, u + 16, 32), "north": R(M, u, 16, u + 16, 32)})
            p.box("sasso_%d%d_alto" % (cx, cz), (a, 16, back), (b, 26.4, z1 if cz == 0 else 0), CUT, top, {"west": R(M, 32, 0, 48, 16), "east": R(M, 48, 0, 64, 16), "south": R(M, u, 0, u + 16, 16), "north": R(M, u, 0, u + 16, 16), "up": R(M, u, 32 + 16 * cz, u + 16, 48 + 16 * cz)})
    for k, z in enumerate((9, -9)):
        for n in range(2):
            p.box("trave_%d%d" % (k, n), (n * 16 + (0 if n else -0.4), 0, z), (16 + n * 16 - (0.0 if n == 0 else -0.4), 1.6, z + 3), PLANK, "north south up" + (" west" if n == 0 else " east"))
    p.write()


def saw():
    """The gang saw: four posts, the frame with its blades that goes to and fro, a block half cut under it, the water, the board with the red button."""
    p = Piece("telaio_multilame", K, M, ao=False)
    for k, (x, z) in enumerate(((0.5, 12.5), (44.5, 12.5), (0.5, -15.5), (44.5, -15.5))):
        for n in range(3):
            p.box("montante_%d_%d" % (k, n), (x, 16 * n, z), (x + 3, 16 * n + (16 if n < 2 else 10), z + 3), BLUE, SIDES + (" up" if n == 2 else ""))
        p.box("piastra_%d" % k, (x - 0.5, 0, z - 0.5), (x + 3.5, 1, z + 3.5), IRON, SIDES + " up")
    for k, z in enumerate((12.9, -15.1)):
        for n in range(3):
            a, b = 3.5 if n == 0 else n * 16, 44.5 if n == 2 else n * 16 + 16
            p.box("trave_%d_%d" % (k, n), (a, 38, z), (b, 41, z + 2.2), BLUE, "north south up down")
            p.box("riparo_%d_%d" % (k, n), (a, 8, z + 0.8), (b, 10, z + 1.4), HAZARD, "north south up down")
    for n in range(3):
        a, b = 6 if n == 0 else n * 16, 42 if n == 2 else n * 16 + 16
        for k, z in enumerate((8, 4, 0, -4, -8, -12)):
            p.box("lama_%d_%d" % (n, k), (a, 21, z), (b, 26, z + 0.4), BLADES, "north south up down")
    for k, x in enumerate((5, 41)):
        p.box("telaio_%d_a" % k, (x, 20, -13), (x + 2, 27, 0), STEEL, ALL)
        p.box("telaio_%d_b" % k, (x, 20, 0), (x + 2, 27, 10), STEEL, ALL)
        for n, z in enumerate((-12.6, 8)):
            p.box("tirante_%d_%d" % (k, n), (x + 0.5, 27, z), (x + 1.5, 38, z + 1), STEEL, SIDES)
    for n in range(3):  # the block, already cut from above into slabs
        a, b = 9 if n == 0 else n * 16, 39 if n == 2 else n * 16 + 16
        for k, (z0, z1) in enumerate(((0, 9.6), (-13.2, 0))):
            p.box("sasso_%d_%d" % (n, k), (a, 2.4, z0), (b, 16, z1), CUT, "up" + (" west" if n == 0 else " east" if n == 2 else "") + (" south" if k == 0 else " north"))
        for k, z in enumerate((8.6, 4.6, 0.6, -3.4, -7.4, -11.4)):
            p.box("lastra_%d_%d" % (n, k), (a, 16, z - 2.6), (b, 22, z - 0.4), CUT, "north south up" + (" west" if n == 0 else " east" if n == 2 else ""))
        p.box("vasca_%d" % n, (n * 16 + (4 if n == 0 else 0), 0, -14.4), (n * 16 + (12 if n == 2 else 16), 1.2, 11.6), WET, "up north south" + (" west" if n == 0 else " east" if n == 2 else ""))
    p.box("quadro", (45, 17, 15.5), (47.6, 24, 16), IRON, ALL)
    p.box("pulsante", (45.8, 19, 16), (46.9, 20.2, 16.5) if False else (46.9, 20.2, 16.4), RED, ALL)
    p.write()


def easel(name, slab=None):
    """Where a slab is looked at: two sloping feet with rubber, and on them the slab, a hand thick, that leans back."""
    p = Piece(name, *((K, "lastra_" + slab) if slab else (K,)), ao=False)
    for k, x in enumerate((4, 26)):
        p.box("piede_%d" % k, (x, 0, 3), (x + 2, 1.6, 14), BLUE, ALL)
        p.box("schiena_%d_a" % k, (x + 0.2, 1.6, 10.6), (x + 1.8, 16, 12), BLUE, SIDES)
        p.box("schiena_%d_b" % k, (x + 0.2, 16, 10.6), (x + 1.8, 27, 12), BLUE, SIDES + " up")
        p.box("gomma_%d" % k, (x, 1.6, 5.6), (x + 2, 2.6, 10.6), IRON, SIDES + " up")
    p.box("mensola_0", (3, 2.6, 7), (16, 3.4, 10.4), IRON, "north south up down west")
    p.box("mensola_1", (16, 2.6, 7), (29, 3.4, 10.4), IRON, "north south up down east")
    if slab:
        t = "lastra_" + slab
        edge = R(t, 0, 56, 60, 59)
        for cx in range(2):
            for cy in range(2):
                x0, x1, y0, y1 = (1, 16) if cx == 0 else (16, 31), None, (3.4, 17.4) if cy == 0 else (17.4, 31.4), None
                a, b = x0
                lo, hi = y0
                u, v = 30 * (1 - cx), 28 * (1 - cy)
                p.box("lastra_%d%d" % (cx, cy), (a, lo, 8.6), (b, hi, 10.2), edge, "north south" + (" west" if cx == 0 else " east") + (" up" if cy else " down"), {"north": R(t, u, v, u + 30, v + 28), "south": R(t, 30 - u, v, 60 - u, v + 28)})
    p.write()


def rack():
    """Slabs that wait on their edge, six in a row, on a rack with its iron stakes."""
    p = Piece("rastrelliera_lastre", K, M, "lastra_perfetta", "lastra_venata", ao=False)
    for n in range(2):
        p.box("base_%d" % n, (n * 16, 0, 1), (16 + n * 16, 2.4, 15), PLANK, "north south up" + (" west" if n == 0 else " east"))
    for k, z in enumerate((2.6, 5, 7.4, 9.8, 12.2)):
        t = "lastra_venata" if k % 3 == 1 else "lastra_perfetta"
        for cx in range(2):
            for cy in range(2):
                a, b = (1.4, 16) if cx == 0 else (16, 30.6)
                lo, hi = (2.4, 16) if cy == 0 else (16, 25.6 - k % 2)
                u, v = 30 * (1 - cx), 28 * (1 - cy)
                p.box("lastra_%d_%d%d" % (k, cx, cy), (a, lo, z), (b, hi, z + 1.2), R(t, 0, 56, 60, 59), "north south" + (" west" if cx == 0 else " east") + (" up" if cy else ""), {"north": R(t, u, v, u + 30, v + 28), "south": R(t, 30 - u, v, 60 - u, v + 28)})
    for k, x in enumerate((3, 27.6)):
        for n, z in enumerate((1.2, 13.8)):
            p.box("palo_%d%d_a" % (k, n), (x, 2.4, z), (x + 1.2, 16, z + 1), STEEL, SIDES)
            p.box("palo_%d%d_b" % (k, n), (x, 16, z), (x + 1.2, 29, z + 1), STEEL, SIDES + " up")
    p.write()


def skip():
    """What did not come out well: the skip with the broken pieces, that become gravel and mosaics."""
    p = Piece("cassone_scarti", K, M, ao=False)
    for n in range(2):
        a, b = n * 16 + (1 if n == 0 else 0), n * 16 + (15 if n else 16)
        end = " west" if n == 0 else " east"
        p.box("fondo_%d" % n, (a, 1.4, 1.4), (b, 2.4, 14.6), RED, "down north south" + end)
        p.box("davanti_%d" % n, (a, 2.4, 1), (b, 12, 2), RED, "north south up" + end)
        p.box("dietro_%d" % n, (a, 2.4, 14), (b, 12, 15), RED, "north south up" + end)
        p.box("bordo_%d" % n, (a, 10.4, 0.6), (b, 11.4, 1), HAZARD, "north up down" + end)
        p.box("dentro_%d" % n, (a + (1 if n == 0 else 0), 9, 2), (b - (1 if n else 0), 9.4, 14), ROUGH, "up")
    p.box("testa_a", (1, 2.4, 2), (2, 12, 14), RED, "east west up")
    p.box("testa_b", (30, 2.4, 2), (31, 12, 14), RED, "east west up")
    for k, (x, z, w, d, h, a) in enumerate(((4, 4, 7, 5, 3.4, 17), (12, 7, 6, 5, 4.6, -24), (19, 3.4, 7, 6, 2.8, 31), (24, 8.4, 4.4, 4, 4, 12), (8, 9.6, 5, 3.6, 2.6, -11))):
        p.box("pezzo_%d" % k, (x, 9.4, z), (x + w, 9.4 + h, z + d), ROUGH, SIDES + " up", turn=("y", a, (x + w / 2, 9, z + d / 2)))
    for k, x in enumerate((3, 26)):
        p.box("piede_%d" % k, (x, 0, 2.4), (x + 3, 1.4, 13.6), IRON, SIDES)
    p.write()


def signs():
    t = "insegna_segheria"
    p = Piece(t, t, ao=False)
    back = R(t, 0, 54, 120, 64, True)
    for k, x in enumerate((3, 27.6)):
        p.box("palo_%d_a" % k, (x, 0, 7.4), (x + 1.4, 16, 8.8), back, SIDES)
        p.box("palo_%d_b" % k, (x, 16, 7.4), (x + 1.4, 30, 8.8), back, SIDES + " up")
    for k in range(2):
        p.box("tavola_%d" % k, (1 + k * 15, 16.4, 6.7), (16 + k * 15, 29.4, 7.4), R(t, 60 - k * 60, 0, 120 - k * 60, 52), "north south up down" + (" west" if k == 0 else " east"), {s: back for s in ("south", "up", "down", "west", "east")})
    p.write()
    t = "cartello_dpi"
    p = Piece(t, t, K, ao=False)
    p.box("palo_a", (7.3, 0, 8), (8.7, 16, 9.4), STEEL, SIDES)
    p.box("palo_b", (7.3, 16, 8), (8.7, 30, 9.4), STEEL, SIDES + " up")
    p.box("tavola", (1, 16.4, 7.3), (15, 30, 8), R(t, 0, 0, 64, 62), ALL, {s: STEEL for s in ("south", "up", "down", "west", "east")})
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(os.path.join(PACK, "models", "block", "marmo"), ignore_errors=True)
    draft.OUT = os.path.join(PACK, "models", "block", "marmo")
    block()
    saw()
    easel("cavalletto_vuoto")
    easel("cavalletto_lastra", "perfetta")
    rack()
    skip()
    signs()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
