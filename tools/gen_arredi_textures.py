#!/usr/bin/env python3
"""
Textures of the Trapani furniture (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md), drawn here pixel by pixel, deterministic.

    python tools/gen_arredi_textures.py

Writes art/blockbench/textures/<id>.png (read by the Blockbench models in art/blockbench) and the same PNG into
src/features/arredi/main/resources/assets/trapani_mafia/textures/block/arredi/<id>.png once that folder exists.
Every texture is an atlas: each model maps its faces onto its regions. No external assets.
"""
import math
import os
import random
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, "art", "blockbench", "textures")
MOD = os.path.join(ROOT, "src", "features", "arredi", "main", "resources", "assets", "trapani_mafia", "textures", "block", "arredi")


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def shade(c, f):
    """Lighter (f > 1) or darker (f < 1) version of a colour."""
    return tuple(max(0, min(255, int(round(v * f)))) for v in c[:3]) + (c[3],)


class Atlas:
    def __init__(self, w, h, seed):
        self.img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.rng = random.Random(seed)

    def px(self, x, y, c):
        if 0 <= x < self.img.width and 0 <= y < self.img.height:
            self.img.putpixel((x, y), c)

    def noise(self, x0, y0, x1, y1, base, spread=0.08, specks=None, speck_rate=0.0):
        """Fill a region with a base colour and small random variations, plus rare specks."""
        for y in range(y0, y1):
            for x in range(x0, x1):
                c = shade(base, 1 + self.rng.uniform(-spread, spread))
                if specks and self.rng.random() < speck_rate:
                    c = self.rng.choice(specks)
                self.px(x, y, c)

    def save_entity(self, name):
        """A texture drawn by a renderer of the mod, not by a block model."""
        self.img.save(os.path.join(ART, name + ".png"))
        out = os.path.join(os.path.dirname(os.path.dirname(MOD)), "entity")
        os.makedirs(out, exist_ok=True)
        self.img.save(os.path.join(out, name + ".png"))

    def save(self, name):
        os.makedirs(ART, exist_ok=True)
        self.img.save(os.path.join(ART, name + ".png"))
        if os.path.isdir(os.path.dirname(os.path.dirname(MOD))):
            os.makedirs(MOD, exist_ok=True)
            self.img.save(os.path.join(MOD, name + ".png"))


def vaso_gerani():
    """
    32x32 atlas of the geranium pot (E-08):
      (0,0)-(16,8)    terracotta of the pot, darker towards the base (rows 6-7)
      (0,8)-(16,10)   the rim, lighter, with its top edge
      (16,0)-(24,8)   soil
      (24,0)-(32,8)   stems
      (0,12)-(16,24)  geranium leaves with the dark zonal ring of Pelargonium zonale
      (16,12)-(24,20) red umbels (#D2333A), (24,12)-(32,20) pink umbels (#E36D9D)
    """
    a = Atlas(32, 32, 1948)
    terracotta = hexc("#B9653F")
    a.noise(0, 0, 16, 8, terracotta, 0.07, [hexc("#A55634"), hexc("#C8754C")], 0.12)
    for x in range(16):
        a.px(x, 6, shade(terracotta, 0.86))
        a.px(x, 7, shade(terracotta, 0.78))
        a.px(x, 0, shade(terracotta, 1.06))
    rim = hexc("#C97852")
    a.noise(0, 8, 16, 10, rim, 0.05)
    for x in range(16):
        a.px(x, 8, shade(rim, 1.12))
    soil = hexc("#4A3426")
    a.noise(16, 0, 24, 8, soil, 0.10, [hexc("#34251B"), hexc("#5E4533"), hexc("#6B5A3E")], 0.18)
    stem = hexc("#3F6B30")
    a.noise(24, 0, 32, 8, stem, 0.06)
    for y in range(8):
        a.px(24 + (y % 3), y, shade(stem, 0.8))
        a.px(29 - (y % 2), y, shade(stem, 1.15))

    # leaves: round scalloped leaves, light centre, a darker horseshoe ring, darker edge
    leaf = hexc("#4C7A3A")
    a.noise(0, 12, 16, 24, shade(leaf, 0.78), 0.05)
    centres = [(3, 15), (9, 14), (13, 18), (5, 21), (11, 22), (1, 19), (8, 18)]
    for cx, cy in centres:
        r = 3 + a.rng.choice([0, 0, 1])
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                if not (0 <= x < 16 and 12 <= y < 24):
                    continue
                d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
                if d > r + 0.3:
                    continue
                if d > r - 0.7:
                    c = shade(leaf, 0.72)
                elif abs(d - r * 0.55) < 0.6 and y >= cy - 1:
                    c = hexc("#3A3F22")  # the zonal ring
                else:
                    c = shade(leaf, 1.0 + 0.18 * (1 - d / r) + a.rng.uniform(-0.04, 0.04))
                a.px(x, y, c)

    def umbels(x0, y0, base, light, dark, seed):
        """A cluster of five-petal florets, the way a geranium umbel looks from close."""
        r = random.Random(seed)
        a.noise(x0, y0, x0 + 8, y0 + 8, shade(base, 0.72), 0.06)
        for fx, fy in [(1, 1), (5, 1), (3, 3), (0, 5), (4, 5), (6, 4), (2, 6), (6, 7)]:
            for dx, dy in [(0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)]:
                x, y = x0 + fx + dx, y0 + fy + dy
                if x0 <= x < x0 + 8 and y0 <= y < y0 + 8:
                    a.px(x, y, light if (dx, dy) in [(0, -1), (-1, 0)] else base if (dx, dy) != (0, 0) else hexc("#E8C36A"))
            sx, sy = x0 + fx + 1, y0 + fy + 1
            if x0 <= sx < x0 + 8 and y0 <= sy < y0 + 8 and r.random() < 0.6:
                a.px(sx, sy, dark)

    umbels(16, 12, hexc("#D2333A"), hexc("#EC5A5E"), hexc("#A2232B"), 7)
    umbels(24, 12, hexc("#E36D9D"), hexc("#F29BC0"), hexc("#B84A78"), 8)
    a.save("vaso_gerani")


def sedia_impagliata():
    """
    32x32 atlas of the rush-seat chair (I-54), chestnut and straw:
      (0,0)-(16,16)   chestnut with its grain, running vertically (legs, posts)
      (16,0)-(32,16)  the woven straw of the seat, a diagonal twill of golden rushes
      (0,16)-(16,24)  chestnut with the grain running across (rails, back slats)
      (16,16)-(32,24) the darker end grain of the turned legs
    """
    a = Atlas(32, 32, 1890)
    wood = hexc("#6B4226")
    for y in range(16):
        for x in range(16):
            stripe = 0.88 if (x * 3 + (y // 5)) % 7 == 0 else 1.0
            a.px(x, y, shade(wood, stripe * (1 + a.rng.uniform(-0.06, 0.06))))
    for y in range(16, 24):
        for x in range(16):
            stripe = 0.86 if (y * 5 + (x // 6)) % 6 == 0 else 1.0
            a.px(x, y, shade(wood, 1.04 * stripe * (1 + a.rng.uniform(-0.05, 0.05))))
    straw = hexc("#C9A65A")
    for y in range(16):
        for x in range(16, 32):
            band = ((x - 16) + y) // 2 % 2
            light = 1.12 if band == 0 else 0.86
            if ((x - 16) - y) % 4 == 0:
                light *= 0.82  # the twist between two rushes
            a.px(x, y, shade(straw, light * (1 + a.rng.uniform(-0.05, 0.05))))
    a.noise(16, 16, 32, 24, shade(wood, 0.72), 0.07)
    for x in range(16, 32):
        a.px(x, 16 + (x % 3), shade(wood, 0.6))
    a.save("sedia_impagliata")


def tavolino_bar():
    """
    32x32 atlas of the bar table (I-10): a round top of white marble, a cast-iron column and foot:
      (0,0)-(16,16)   white marble with grey veins (top)
      (16,0)-(32,4)   marble edge (the thin side of the top)
      (16,4)-(32,16)  cast iron, black with a dull sheen
    """
    a = Atlas(32, 32, 1907)
    marble = hexc("#ECEBE6")
    a.noise(0, 0, 16, 16, marble, 0.025)
    vx = 2.0
    for y in range(16):
        vx += a.rng.uniform(-0.6, 0.9)
        for dx in (0, 1):
            x = int(vx) + dx
            if 0 <= x < 16:
                a.px(x, y, hexc("#A5A49E") if dx == 0 else hexc("#C9C8C2"))
    vy = 11.0
    for x in range(16):
        vy += a.rng.uniform(-0.7, 0.5)
        y = int(vy)
        if 0 <= y < 16:
            a.px(x, y, hexc("#B4B3AD"))
    a.noise(16, 0, 32, 4, shade(marble, 0.94), 0.03)
    for x in range(16, 32):
        a.px(x, 3, shade(marble, 0.82))
    iron = hexc("#2B2B2D")
    a.noise(16, 4, 32, 16, iron, 0.12)
    for y in range(4, 16):
        a.px(17, y, hexc("#4A4A4E"))
        a.px(25, y, hexc("#424246"))
    a.save("tavolino_bar")


def perlato(a, x0, y0, x1, y1):
    """Perlato di Sicilia, the beige marble of Custonaci: warm cream with small darker fossil flecks."""
    base = hexc("#DCCFB4")
    a.noise(x0, y0, x1, y1, base, 0.03, [hexc("#C9B999"), hexc("#E8DDC6"), hexc("#BFAE8C")], 0.16)


def bancone_bar():
    """
    32x32 atlas of the bar counter (I-01):
      (0,0)-(16,8)    walnut, grain across
      (0,8)-(16,16)   a raised walnut panel: lighter field, bevelled darker frame
      (16,0)-(32,6)   Perlato di Sicilia (top), (16,6)-(32,8) its polished edge
      (16,8)-(32,12)  brushed stainless steel (kick plate), (16,12)-(32,14) brass (foot rail)
      (0,16)-(16,32)  the barman's side: dark shelves with white cups and glasses
    """
    a = Atlas(32, 32, 1950)
    walnut = hexc("#5A3A24")
    for y in range(8):
        for x in range(16):
            stripe = 0.86 if (y * 4 + x // 5) % 7 == 0 else 1.0
            a.px(x, y, shade(walnut, stripe * (1 + a.rng.uniform(-0.05, 0.05))))
    for y in range(8, 16):
        for x in range(16):
            edge = x in (0, 15) or y in (8, 15)
            bevel = x in (1, 14) or y in (9, 14)
            f = 0.72 if edge else 0.86 if bevel else 1.12
            a.px(x, y, shade(walnut, f * (1 + a.rng.uniform(-0.04, 0.04))))
    perlato(a, 16, 0, 32, 6)
    a.noise(16, 6, 32, 8, shade(hexc("#DCCFB4"), 0.93), 0.02)
    for x in range(16, 32):
        a.px(x, 6, shade(hexc("#DCCFB4"), 1.05))
    steel = hexc("#A9ADB1")
    for y in range(8, 12):
        for x in range(16, 32):
            a.px(x, y, shade(steel, (1.06 if (x + y) % 3 == 0 else 0.97) * (1 + a.rng.uniform(-0.02, 0.02))))
    brass = hexc("#B58D3D")
    for y in range(12, 14):
        for x in range(16, 32):
            a.px(x, y, shade(brass, 1.18 if y == 12 else 0.9))
    shelf = hexc("#3B2A1E")
    a.noise(0, 16, 16, 32, shade(shelf, 0.85), 0.05)
    for row in (19, 25, 31):
        for x in range(16):
            a.px(x, row, shade(walnut, 1.05))
    for row_top in (16, 22, 28):
        for cx in range(1, 16, 3):
            # a cup (white, with a saucer) or a glass (pale, see-through look)
            if (cx + row_top) % 2 == 0:
                for dx in range(2):
                    for dy in range(1, 3):
                        a.px(cx + dx, row_top + dy, hexc("#F2F0EA"))
                a.px(cx - 1 if cx > 0 else cx, row_top + 2, hexc("#E4E1D8"))
            else:
                for dy in range(0, 3):
                    a.px(cx, row_top + dy, hexc("#BFD8DC"))
                    a.px(cx + 1, row_top + dy, hexc("#9FC0C6"))
    a.save("bancone_bar")


def macchina_caffe_leva():
    """
    32x32 atlas of the lever espresso machine (I-02), two groups, no brand:
      (0,0)-(16,8)    polished steel body with reflections
      (0,8)-(16,12)   the red enamel band (#A8322D), (0,12)-(16,14) brass trim
      (16,0)-(32,8)   brass of the boiler dome, (16,8)-(32,12) black bakelite of the handles
      (16,12)-(32,16) the drip tray grid, (0,14)-(16,16) the gauge: a white face with a black needle
    """
    a = Atlas(32, 32, 1948)
    steel = hexc("#B8BCC0")
    for y in range(8):
        for x in range(16):
            f = 1.18 if x in (3, 4) else 0.86 if x in (11, 12) else 1.0
            a.px(x, y, shade(steel, f * (1 + a.rng.uniform(-0.02, 0.02))))
    red = hexc("#A8322D")
    for y in range(8, 12):
        for x in range(16):
            a.px(x, y, shade(red, (1.15 if y == 8 else 0.9 if y == 11 else 1.0) * (1 + a.rng.uniform(-0.03, 0.03))))
    brass = hexc("#A8741F")
    for y in range(12, 14):
        for x in range(16):
            a.px(x, y, shade(brass, 1.3 if y == 12 else 0.9))
    for y in range(8):
        for x in range(16, 32):
            # polished brass: a bright streak, warm mid-tones, darker on the far side
            f = 1.45 if (x - 16) in (4, 5) and y < 6 else 1.2 if (x - 16) in (3, 6) else 0.78 if (x - 16) > 11 else 1.0
            a.px(x, y, shade(brass, f * (1 + a.rng.uniform(-0.03, 0.03))))
    a.noise(16, 8, 32, 12, hexc("#1E1C1B"), 0.15)
    for y in range(12, 16):
        for x in range(16, 32):
            a.px(x, y, hexc("#6E7276") if (x + y) % 2 == 0 else hexc("#3A3D40"))
    for y in range(14, 16):
        for x in range(16):
            a.px(x, y, hexc("#EFEDE6"))
    a.px(7, 14, hexc("#111111"))
    a.px(8, 15, hexc("#111111"))
    a.save("macchina_caffe_leva")


def vetrina_dolci():
    """
    32x32 atlas of the pastry display (I-04):
      (0,0)-(16,8)    pale glass (semi-transparent, a light streak), (0,8)-(16,12) stainless steel frame
      (16,0)-(32,8)   cannoli: golden shells with ricotta at the ends, candied orange and pistachio
      (16,8)-(32,16)  cassatelle and almond pastries on a white tray
      (0,12)-(16,16)  perlato base, (0,16)-(16,24) the white tray seen from above
    """
    a = Atlas(32, 32, 1931)
    for y in range(8):
        for x in range(16):
            streak = (x - y) in (2, 3, 9)
            a.px(x, y, (226, 240, 242, 120 if streak else 64))
    steel = hexc("#A9ADB1")
    a.noise(0, 8, 16, 12, steel, 0.03)
    perlato(a, 0, 12, 16, 16)
    a.noise(0, 16, 16, 24, hexc("#F4F2EC"), 0.02)
    a.noise(16, 0, 32, 16, hexc("#F4F2EC"), 0.02)
    shell = hexc("#C68A3E")
    for row in (1, 4):
        for cx in (16, 23):
            for x in range(cx, cx + 7):
                a.px(x, row, shade(shell, 1.1))
                a.px(x, row + 1, shade(shell, 0.9))
            a.px(cx, row, hexc("#F3EEDC"))
            a.px(cx, row + 1, hexc("#F3EEDC"))
            a.px(cx + 6, row, hexc("#F3EEDC"))
            a.px(cx + 6, row + 1, hexc("#F3EEDC"))
            a.px(cx, row - 1 if row > 0 else row, hexc("#93B05A"))
            a.px(cx + 6, row - 1 if row > 0 else row, hexc("#C46A2B"))
    for cx, cy in [(17, 9), (21, 9), (25, 9), (29, 9), (18, 13), (22, 13), (26, 13)]:
        # cassatelle: half-moons dusted with sugar; almond pastries: round, with a cherry
        if cx % 2 == 1:
            for x in range(cx, cx + 3):
                a.px(x, cy, hexc("#E9D4A6"))
                a.px(x, cy + 1, hexc("#D8B57A"))
            a.px(cx + 1, cy - 1, hexc("#F6F1E4"))
        else:
            for x in range(cx, cx + 2):
                for y in range(cy, cy + 2):
                    a.px(x, y, hexc("#E2C48E"))
            a.px(cx, cy, hexc("#B3222B"))
    a.save("vetrina_dolci")


def ferro_e_luce():
    """
    32x32 atlas shared by the lamps of the old town (E-01 lampione_storico, E-02 lanterna_a_muro):
      (0,0)-(16,16)   wrought iron, almost black with a dull warm sheen and hammer marks
      (16,0)-(32,16)  the lantern glass, warm light (#F7D98A) brighter in the middle, with the lead lines
      (0,16)-(16,32)  the cast-iron base and shaft of the lamp post: fluted, dark green-black
    """
    a = Atlas(32, 32, 1898)
    iron = hexc("#2E2B28")
    a.noise(0, 0, 16, 16, iron, 0.14, [hexc("#45403A"), hexc("#1E1C1A")], 0.12)
    for x in range(16):
        a.px(x, 0, hexc("#4E4840"))
    glass = hexc("#F7D98A")
    for y in range(16):
        for x in range(16, 32):
            d = ((x - 23.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            a.px(x, y, shade(glass, 1.12 - d * 0.025))
    for y in range(16):
        a.px(16, y, hexc("#3A3530"))
        a.px(31, y, hexc("#3A3530"))
        a.px(23 + (y // 8) * 0, y, shade(glass, 0.92))
    for x in range(16, 32):
        a.px(x, 0, hexc("#3A3530"))
        a.px(x, 15, hexc("#3A3530"))
        a.px(x, 7, shade(glass, 0.9))
    shaft = hexc("#23302A")
    for y in range(16, 32):
        for x in range(16):
            flute = 1.25 if x % 4 == 1 else 0.8 if x % 4 == 3 else 1.0
            a.px(x, y, shade(shaft, flute * (1 + a.rng.uniform(-0.05, 0.05))))
    a.save("ferro_e_luce")


def croce_farmacia():
    """
    32x32 atlas of the pharmacy cross (E-38): a green LED panel (dots on a darker green), its dark rim, the grey
    metal of the bracket.
      (0,0)-(16,16)   the LED face, (16,0)-(32,4) the green edge, (16,4)-(32,12) the grey bracket
    """
    a = Atlas(32, 32, 1934)
    green = hexc("#159A47")
    for y in range(16):
        for x in range(16):
            led = (x % 2 == 1 and y % 2 == 1)
            a.px(x, y, hexc("#7CF0A4") if led else shade(green, 1 + a.rng.uniform(-0.04, 0.04)))
    for x in range(16):
        a.px(x, 0, hexc("#0B6B30"))
        a.px(x, 15, hexc("#0B6B30"))
        a.px(0, x, hexc("#0B6B30"))
        a.px(15, x, hexc("#0B6B30"))
    a.noise(16, 0, 32, 4, hexc("#0E7A38"), 0.05)
    a.noise(16, 4, 32, 12, hexc("#8A9096"), 0.05)
    a.save("croce_farmacia")


def pescheria():
    """
    32x32 atlas shared by the fish counter (I-20) and the fish crate (E-48):
      (0,0)-(16,16)   crushed ice with the catch laid on it: swordfish slices, red mullets, prawns
      (16,0)-(32,8)   brushed stainless steel, (16,8)-(32,12) white polystyrene, (16,12)-(32,16) a red mullet seen from the side
      (0,16)-(16,24)  crushed ice alone
    """
    a = Atlas(32, 32, 1917)
    ice = hexc("#DDEFF5")
    a.noise(0, 0, 16, 16, ice, 0.06, [hexc("#FFFFFF"), hexc("#C3DEE8")], 0.2)
    a.noise(0, 16, 16, 24, ice, 0.06, [hexc("#FFFFFF"), hexc("#C3DEE8")], 0.2)
    # swordfish slices: round, silver skin, pale flesh with the darker ring
    for cx, cy in [(3, 3), (3, 8)]:
        for y in range(cy - 2, cy + 2):
            for x in range(cx - 2, cx + 3):
                edge = y in (cy - 2, cy + 1) or x in (cx - 2, cx + 2)
                a.px(x, y, hexc("#8FA3B0") if edge else hexc("#E8D9CF"))
        a.px(cx, cy - 1, hexc("#C9A9A0"))
    # red mullets: small red fish lying diagonally, pale belly
    for x0, y0 in [(8, 2), (10, 5), (8, 8)]:
        for i in range(5):
            a.px(x0 + i, y0 + (i // 3), hexc("#D2563E"))
            a.px(x0 + i, y0 + 1 + (i // 3), hexc("#F0B49A"))
        a.px(x0 + 4, y0 + 1, hexc("#1A1A1A"))
    # prawns: curled, coral red
    for x0, y0 in [(2, 12), (6, 12), (10, 12), (13, 11)]:
        for dx, dy in [(0, 0), (1, 0), (2, 1), (2, 2), (1, 2)]:
            a.px(x0 + dx, y0 + dy, hexc("#E07A5F"))
        a.px(x0, y0 + 1, hexc("#F2A58C"))
    steel = hexc("#A9ADB1")
    for y in range(8):
        for x in range(16, 32):
            a.px(x, y, shade(steel, (1.06 if (x + 2 * y) % 5 == 0 else 0.98) * (1 + a.rng.uniform(-0.02, 0.02))))
    a.noise(16, 8, 32, 12, hexc("#F1F1EC"), 0.03, [hexc("#E2E2DC")], 0.15)
    a.noise(16, 12, 32, 16, hexc("#F0B49A"), 0.04)
    for x in range(17, 31):
        a.px(x, 12, hexc("#D2563E"))
        a.px(x, 13, hexc("#C84A33"))
    a.px(30, 13, hexc("#1A1A1A"))
    a.save("pescheria")


def bitta():
    """
    16x16 atlas of the cast-iron bollard (E-50): black iron with rust where the ropes rub.
    """
    a = Atlas(16, 16, 1902)
    a.noise(0, 0, 16, 16, hexc("#2A2928"), 0.12, [hexc("#8A4B2E"), hexc("#6B3A24"), hexc("#3A3836")], 0.18)
    for x in range(16):
        a.px(x, 5, hexc("#8A4B2E"))
        a.px(x, 6, hexc("#7A4228") if x % 3 else hexc("#2A2928"))
    a.save("bitta")


def panchina_villa():
    """
    32x32 atlas of the bench of the Villa (E-06): green cast iron and chestnut slats.
      (0,0)-(16,16)   cast iron painted green, worn on the edges
      (16,0)-(32,16)  chestnut slats, the grain running along them (u), weathered at the ends
    """
    a = Atlas(32, 32, 1906)
    iron = hexc("#2F4A3A")
    a.noise(0, 0, 16, 16, iron, 0.1, [hexc("#46664F"), hexc("#22352A")], 0.14)
    for x in range(16):
        a.px(x, 0, hexc("#557A5E"))
    for y in range(0, 16, 5):
        a.px(y % 16, y, hexc("#5C5A50"))  # a few chips of the paint, the iron under it
    wood = hexc("#8A5A33")
    for y in range(16):
        for x in range(16, 32):
            grain = 0.86 if (y * 7 + (x // 5)) % 5 == 0 else 1.0
            a.px(x, y, shade(wood, grain * (1 + a.rng.uniform(-0.05, 0.05))))
    for y in range(16):
        a.px(16, y, shade(wood, 0.78))
        a.px(31, y, shade(wood, 0.8))
    a.save("panchina_villa")


def pietra_balcone():
    """
    32x32 atlas of the balcony slab and its corbels (E-21): the calcarenite (tufo) of the old town, honey-coloured and
    porous, and the Perlato di Sicilia of the slab's edge.
      (0,0)-(16,16)   calcarenite with its pores
      (16,0)-(32,16)  Perlato di Sicilia
      (0,16)-(16,24)  calcarenite in shadow (the underside of the slab, the carved corbels)
    """
    a = Atlas(32, 32, 1912)
    tufo = hexc("#D4BC8E")
    a.noise(0, 0, 16, 16, tufo, 0.06, [hexc("#B59E72"), hexc("#E2CFA5"), hexc("#A88F63")], 0.16)
    perlato(a, 16, 0, 32, 16)
    a.noise(0, 16, 16, 24, shade(tufo, 0.84), 0.06, [hexc("#9C855C"), hexc("#B8A07A")], 0.16)
    a.save("pietra_balcone")


def persiana():
    """
    32x32 atlas of the louvred shutter (E-23), in the green of the old town's persiane:
      (0,0)-(16,16)   the louvres: a slat every 2 pixels, lit on top, in shadow underneath
      (16,0)-(32,16)  the frame of the leaf, plain painted wood
      (0,16)-(16,24)  the iron hinges and the latch
    """
    a = Atlas(32, 32, 1923)
    green = hexc("#3F6B4A")
    for y in range(16):
        for x in range(16):
            f = 1.16 if y % 2 == 0 else 0.72
            a.px(x, y, shade(green, f * (1 + a.rng.uniform(-0.04, 0.04))))
    a.noise(16, 0, 32, 16, shade(green, 0.94), 0.05, [shade(green, 1.1), hexc("#6E8C73")], 0.08)
    a.noise(0, 16, 16, 24, hexc("#2B2A28"), 0.1, [hexc("#5A3A26")], 0.15)
    a.save("persiana")


def serranda():
    """
    32x32 atlas of the shop's rolling shutter (E-26), galvanised steel:
      (0,0)-(16,16)   the slats of the shutter, a rib every 2 pixels
      (16,0)-(32,16)  the guides and the roller box, plain darker steel with rivets
      (0,16)-(16,24)  the bottom bar with the lock
    """
    a = Atlas(32, 32, 1926)
    zinc = hexc("#9EA3A6")
    for y in range(16):
        for x in range(16):
            f = 1.12 if y % 2 == 0 else 0.84
            a.px(x, y, shade(zinc, f * (1 + a.rng.uniform(-0.03, 0.03))))
    a.noise(16, 0, 32, 16, hexc("#7D8285"), 0.05, [hexc("#8E9396")], 0.1)
    for y in range(2, 16, 4):
        a.px(18, y, hexc("#5F6467"))
        a.px(29, y, hexc("#5F6467"))
    a.noise(0, 16, 16, 24, hexc("#6E7376"), 0.05)
    for y in range(18, 22):
        a.px(7, y, hexc("#2A2C2E"))
        a.px(8, y, hexc("#2A2C2E"))
    a.px(7, 19, hexc("#C9A33A"))
    a.save("serranda")


def portone():
    """
    32x32 atlas of the palace door (E-24), dark walnut with brass:
      (0,0)-(16,16)   one block of a leaf: the stiles and rails of the frame, a row of brass studs on the rails
      (16,0)-(32,16)  a raised panel, lit on the top and left bevels, in shadow on the bottom and right
      (0,16)-(8,24)   polished brass (studs, knocker, handles)
      (8,16)-(16,24)  the end grain of the leaf's edge
    """
    a = Atlas(32, 32, 1924)
    walnut = hexc("#4A2E1E")
    for y in range(16):
        for x in range(16):
            grain = 0.9 if (x * 5 + y // 4) % 7 == 0 else 1.0
            a.px(x, y, shade(walnut, grain * (1 + a.rng.uniform(-0.05, 0.05))))
    for y in range(16):
        for x in (0, 1, 14, 15):
            a.px(x, y, shade(walnut, 1.12))
    for x in range(16):
        a.px(x, 15, shade(walnut, 1.1))
        a.px(x, 14, shade(walnut, 0.8))
    for x in (3, 8, 13):
        a.px(x, 15, hexc("#C9A33A"))
    for y in range(16):
        for x in range(16, 32):
            u, v = x - 16, y
            f = 1.0
            if u < 2 or v < 2:
                f = 1.18
            if u > 13 or v > 13:
                f = 0.72
            grain = 0.92 if (u * 3 + v // 5) % 6 == 0 else 1.0
            a.px(x, y, shade(walnut, f * grain * (1 + a.rng.uniform(-0.04, 0.04))))
    a.noise(0, 16, 8, 24, hexc("#B8902F"), 0.08, [hexc("#E2C25A"), hexc("#8A6A22")], 0.2)
    a.noise(8, 16, 16, 24, shade(walnut, 0.8), 0.06)
    a.save("portone")


def acciaio_lampione():
    """
    32x32 atlas of the modern street lamp of the new city (E-04), galvanised steel:
      (0,0)-(16,16)   the pole, galvanised grey with faint vertical streaks
      (16,0)-(32,8)   the lamp head housing, dark grey
      (16,8)-(32,16)  the glass under the head, warm white light
    """
    a = Atlas(32, 32, 1931)
    steel = hexc("#A7ADB1")
    for y in range(16):
        for x in range(16):
            streak = 0.93 if x % 5 == 2 else 1.0
            a.px(x, y, shade(steel, streak * (1 + a.rng.uniform(-0.03, 0.03))))
    a.noise(16, 0, 32, 8, hexc("#4A4F54"), 0.05)
    for y in range(8, 16):
        for x in range(16, 32):
            d = abs(x - 23.5) / 8 + abs(y - 11.5) / 4
            a.px(x, y, shade(hexc("#F4EBD0"), 1.06 - 0.08 * d))
    a.save("acciaio_lampione")


def serbatoio_tetto():
    """
    32x32 atlas of the rooftop water tank of the Sicilian terraces (E-32), white plastic weathered by the sun:
      (0,0)-(16,16)   the side, with the moulded horizontal ribs and the grime that runs down from them
      (16,0)-(32,16)  the top, with the round screw lid in the middle
      (0,16)-(16,32)  the galvanised iron of the frame the tank stands on, with rust at the joints
      (16,16)-(32,24) the grey pipe of the inlet and the float valve
    """
    a = Atlas(32, 32, 1963)
    white = hexc("#ECEBE6")
    a.noise(0, 0, 16, 16, white, 0.03, [hexc("#D9D7CF"), hexc("#F5F4EF")], 0.08)
    for y in (2, 6, 10, 14):
        for x in range(16):
            a.px(x, y, shade(white, 0.86))  # the shadow under a rib
            a.px(x, y - 1, shade(white, 1.04))
    for x in range(16):  # the grime that runs down under the ribs
        if a.rng.random() < 0.35:
            for y in range(3, 3 + a.rng.randint(1, 3)):
                a.px(x, y, shade(white, 0.9))
    a.noise(16, 0, 32, 16, white, 0.025, [hexc("#E0DED6")], 0.05)
    for y in range(16):
        for x in range(16, 32):
            d = ((x - 23.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 3.6:
                a.px(x, y, shade(hexc("#3C78B4"), 1.08 - d * 0.04))  # the blue screw lid
            elif d < 4.4:
                a.px(x, y, shade(white, 0.8))
            elif 6.6 < d < 7.4:
                a.px(x, y, shade(white, 0.9))  # the rim of the top
    iron = hexc("#9FA3A2")
    a.noise(0, 16, 16, 32, iron, 0.07, [hexc("#8C6B4A"), hexc("#B7BBBA")], 0.08)
    for x in range(16):
        a.px(x, 16, shade(iron, 1.12))
        a.px(x, 31, shade(iron, 0.8))
    a.noise(16, 16, 32, 24, hexc("#7E8280"), 0.06)
    for x in range(16, 32):
        a.px(x, 16, hexc("#9A9E9C"))
    a.save("serbatoio_tetto")


def antenna_tetto():
    """
    32x32 atlas of the rooftop aerial (E-33): the forest of aerials of the terraces of Trapani
      (0,0)-(16,8)    the galvanised steel of the mast, with the clamps
      (0,8)-(16,16)   the aluminium of the Yagi elements, brighter where the sun catches them
      (16,0)-(32,16)  the white satellite dish, shaded towards the rim, with its dark edge
      (16,16)-(32,24) the black plastic of the LNB and the cable clamps
    """
    a = Atlas(32, 32, 1977)
    steel = hexc("#9EA3A6")
    a.noise(0, 0, 16, 8, steel, 0.06, [hexc("#8A6F55")], 0.04)
    for x in range(0, 16, 4):
        for y in range(8):
            a.px(x, y, shade(steel, 0.85))  # the clamps along the mast
    alu = hexc("#C9CDD0")
    a.noise(0, 8, 16, 16, alu, 0.05)
    for x in range(16):
        a.px(x, 8, shade(alu, 1.12))
    dish = hexc("#E8E8E4")
    for y in range(16):
        for x in range(16, 32):
            d = ((x - 23.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d > 7.2:
                a.px(x, y, shade(dish, 0.62))  # the rim
            else:
                a.px(x, y, shade(dish, 1.04 - d * 0.03 + a.rng.uniform(-0.02, 0.02)))
    a.noise(16, 16, 32, 24, hexc("#2A2A2C"), 0.1)
    a.save("antenna_tetto")


def fontana_venere():
    """
    The three materials of the fountain of the Venere Anadiomene in Piazza Mercato del Pesce (TF-19), each a texture of
    its own, so that every face simply starts at its corner:
      fontana_ghisa.png (32x32)   the dark cast iron of the pedestal, the basins and the statue, with the green of the
                                  weather in the hollows and the worn edges a little lighter
      fontana_pietra.png (32x32)  the pale stone of the steps, with the stains that run down from the basins
      fontana_mascherone.png (16x16) the water of the basins (top half) and the lion's mask (bottom half)
    """
    a = Atlas(32, 32, 1874)
    iron = hexc("#39423F")
    a.noise(0, 0, 32, 32, iron, 0.10, [hexc("#465650"), hexc("#2A302E"), hexc("#4C625C")], 0.08)
    for x in range(32):
        a.px(x, 0, shade(iron, 1.35))  # the worn upper edge of every piece
        if a.rng.random() < 0.12:  # here and there rain has drawn a green line down the iron
            for y in range(1, a.rng.randint(3, 8)):
                a.px(x, y, shade(hexc("#48625B"), a.rng.uniform(0.88, 1.02)))
    for y in range(32):
        a.px(0, y, shade(iron, 1.18))
    a.save("fontana_ghisa")
    a = Atlas(32, 32, 1875)
    stone = hexc("#CFC8B8")
    a.noise(0, 0, 32, 32, stone, 0.05, [hexc("#B9B09C"), hexc("#E0DBCE"), hexc("#A9A08C")], 0.08)
    for x in range(32):
        a.px(x, 0, shade(stone, 1.1))
        if a.rng.random() < 0.18:
            for y in range(1, a.rng.randint(3, 9)):
                a.px(x, y, shade(hexc("#B08F63"), a.rng.uniform(0.95, 1.1)))  # rust from the iron above
    a.save("fontana_pietra")
    a = Atlas(16, 16, 1876)
    a.noise(0, 0, 16, 8, hexc("#5E8E93"), 0.06, [hexc("#86B4B6"), hexc("#4A757B")], 0.16)
    mask, dark, light = hexc("#46524E"), hexc("#1F2523"), hexc("#6F857E")
    rows = ["..mmmmm.", ".mllllm.", "mldlldlm", "mlldllll"[:8], "mmlddlmm", ".mldddm.", ".mmddmm.", "..mmmm.."]
    a.noise(0, 8, 16, 16, mask, 0.08)
    for y, row in enumerate(rows):  # the lion's mask: mane, brow, eyes, the open mouth the water comes from
        for x, c in enumerate(row):
            a.px(x, 8 + y, {"m": mask, "l": light, "d": dark, ".": shade(mask, 0.8)}[c])
    a.save("fontana_mascherone")


def stendibiancheria():
    """
    32x32 atlas of the clothes rack under the windows of the vicoli (E-34) and its washing:
      (0,0)-(16,4)    the black iron of the brackets
      (0,4)-(16,8)    the white plastic cord
      (0,8)-(8,16)    a white sheet with the faint pattern of the hem
      (8,8)-(16,16)   a light blue shirt with its buttons
      (16,0)-(24,8)   a pink towel with a darker stripe, (24,0)-(32,8) a yellow one
      (16,8)-(24,16)  a red and white checked dish cloth, (24,8)-(32,16) a blue and white striped beach towel
    """
    a = Atlas(32, 32, 1981)
    a.noise(0, 0, 16, 4, hexc("#2B2926"), 0.08)
    a.noise(0, 4, 16, 8, hexc("#E9E7E1"), 0.03)
    white = hexc("#F1EFEA")
    a.noise(0, 8, 8, 16, white, 0.025)
    for x in range(8):
        a.px(x, 14, shade(white, 0.92))
    blue = hexc("#9CC3E2")
    a.noise(8, 8, 16, 16, blue, 0.04)
    for y in (10, 12, 14):
        a.px(12, y, hexc("#F4F4F4"))
    pink = hexc("#E6A3B4")
    a.noise(16, 0, 24, 8, pink, 0.04)
    for x in range(16, 24):
        a.px(x, 6, shade(pink, 0.82))
    yellow = hexc("#EDCF5B")
    a.noise(24, 0, 32, 8, yellow, 0.04)
    for x in range(24, 32):
        a.px(x, 1, shade(yellow, 0.85))
    for y in range(8, 16):
        for x in range(16, 24):
            a.px(x, y, hexc("#C8333A") if (x // 2 + y // 2) % 2 == 0 else hexc("#F2EEE8"))
    for y in range(8, 16):
        for x in range(24, 32):
            a.px(x, y, hexc("#2F5FA8") if (x // 2) % 2 == 0 else hexc("#F2EEE8"))
    a.save("stendibiancheria")


def pietra_ornato():
    """48x48, the pale stone of statues, urns, the eagle and the rings of the dials (TF-19): fine grain, the grey of the
    rain in streaks, a lighter worn edge along the top and the left of every piece, since each face starts at the corner."""
    a = Atlas(48, 48, 1672)
    stone = hexc("#DDD5C2")
    a.noise(0, 0, 48, 48, stone, 0.035, [hexc("#CBC1AA"), hexc("#EAE4D6"), hexc("#B9AF99")], 0.07)
    for x in range(48):
        a.px(x, 0, shade(stone, 1.08))
        if a.rng.random() < 0.14:
            for y in range(1, a.rng.randint(4, 14)):
                a.px(x, y, shade(hexc("#AFA793"), a.rng.uniform(0.95, 1.08)))
    for y in range(48):
        a.px(0, y, shade(stone, 1.05))
    a.save("pietra_ornato")


def disc(a, radius, colour):
    """Fills a round face: colour(dx, dy, r, degrees clockwise from the top) for every pixel inside the radius."""
    n = a.img.width
    for y in range(n):
        for x in range(n):
            dx, dy = x + 0.5 - n / 2, y + 0.5 - n / 2
            r = math.hypot(dx, dy)
            if r <= radius:
                a.px(x, y, colour(dx, dy, r, math.degrees(math.atan2(dx, -dy)) % 360))


def off(angle, count):
    """How far, in degrees, an angle is from the nearest of ``count`` marks round the dial."""
    step = 360.0 / count
    return abs((angle + step / 2) % step - step / 2)


def quadranti():
    """
    The four dials, 48x48, round on a clear ground; the hands and the moon are moved by the game (QuadranteRenderer):
      quadrante_ore.png   Palazzo Senatorio, the hours: verdigris enamel, twelve dark bars (the quarters wider), the minutes
      quadrante_data.png  Palazzo Senatorio, the date: the same enamel with thirty-one marks
      quadrante_sole.png  Torre dell'Orologio, the sun (1596): carved stone with twenty-four hours, lead inlays, a sun with
                          its rays in the middle and a border of blue stone
      quadrante_luna.png  Torre dell'Orologio, the moon: the same stone, twenty-nine marks, the round hole of the phases
    """
    enamel, ink, pale = hexc("#8FB3A4"), hexc("#26332F"), hexc("#C9DACB")
    for name, count, seed in (("quadrante_ore", 12, 1827), ("quadrante_data", 31, 1828)):
        a = Atlas(48, 48, seed)

        def face(dx, dy, r, t, a=a, count=count):
            f = 1 + a.rng.uniform(-0.03, 0.03)
            if r > 19.4:
                return shade(hexc("#6F8F82"), f)
            if 17.6 < r <= 19.2 and off(t, 60 if count == 12 else 31) * r * math.pi / 180 < 0.5:
                return ink
            if count == 12 and 11.6 < r <= 16.6 and off(t, 12) * r * math.pi / 180 < (1.25 if off(t, 4) < 12 else 0.7):
                return shade(ink, f)
            if count == 31 and 13.2 < r <= 16.6 and off(t, 31) * r * math.pi / 180 < 0.55:
                return shade(ink, f)
            if 10.2 < r <= 11.0 or 16.8 < r <= 17.5:
                return shade(hexc("#5F7F73"), f)
            if r <= 10.2:
                return shade(pale if r > 4 else enamel, f)
            return shade(enamel, f)

        disc(a, 21.6, face)
        a.save(name)
    stone, lead, blue, gold = hexc("#D6CCB4"), hexc("#5C5A55"), hexc("#7C93A6"), hexc("#C79A45")
    for name, count, seed in (("quadrante_sole", 24, 1596), ("quadrante_luna", 29, 1597)):
        a = Atlas(48, 48, seed)

        def carved(dx, dy, r, t, a=a, count=count):
            f = 1 + a.rng.uniform(-0.045, 0.045)
            if r > 20.6:
                return shade(blue, f)
            if 16.4 < r <= 19.6 and off(t, count) * r * math.pi / 180 < (0.95 if count == 24 and off(t, 4) < 8 else 0.55):
                return shade(lead, f)
            if 19.8 < r <= 20.6 or 15.3 < r <= 16.1:
                return shade(stone, 0.72 * f)
            if count == 24:
                ray = off(t, 12) * r * math.pi / 180
                if r <= 4.6:
                    return shade(gold, (1.12 if dy < 0 else 0.95) * f)
                if r <= 13.5 and ray < (13.5 - r) * 0.22:
                    return shade(gold, 0.9 * f)
                if 13.8 < r <= 14.5 and off(t, 12) < 6:
                    return shade(lead, f)
            else:
                if r <= 6.4:
                    return hexc("#15161C")  # the hole where the moon shows
                if r <= 7.6:
                    return shade(stone, 0.66 * f)
                if 10.4 < r <= 12.2 and off(t, 8) * r * math.pi / 180 < 1.3:
                    return shade(lead, 1.1 * f)
            return shade(stone, f)

        disc(a, 22.4, carved)
        a.save(name)
    a = Atlas(32, 32, 1598)
    # the hands: black iron (0,0)-(16,16), gilded iron (16,0)-(32,16); the moon, eight phases of 8x8 in two rows below
    a.noise(0, 0, 16, 16, hexc("#23272A"), 0.12, [hexc("#3A4145")], 0.1)
    a.noise(16, 0, 32, 16, hexc("#C79A45"), 0.1, [hexc("#E6C172"), hexc("#A67B2E")], 0.12)
    for phase in range(8):
        ox, oy = (phase % 4) * 8, 16 + (phase // 4) * 8
        for y in range(8):
            for x in range(8):
                dx, dy = x - 3.5, y - 3.5
                if math.hypot(dx, dy) > 3.9:
                    continue
                edge = math.sqrt(max(0, 3.9 ** 2 - dy * dy))
                k = math.cos(math.radians(45 * phase)) * edge  # phase 0 is the full moon, 4 the new one
                lit = dx < k if phase <= 4 else dx > -k  # it wanes from the right, then waxes from the right
                a.px(ox + x, oy + y, shade(hexc("#E9E6D6"), 1 + a.rng.uniform(-0.08, 0.04)) if lit and phase != 4 else hexc("#2A2C38"))
    a.save_entity("lancette")


def rosone():
    """48x48, the rose window of the Annunziata and of Sant'Agostino (TF-19): twelve little columns round a boss carry
    arches that cross each other; behind them dark blue glass, a ring of small openings outside."""
    a = Atlas(48, 48, 1315)
    stone, glass = hexc("#D3C7AB"), hexc("#26365A")

    def carved(dx, dy, r, t):
        f = 1 + a.rng.uniform(-0.04, 0.04)
        arc = math.pi / 180 * r
        if r <= 3.2:
            return shade(stone, 1.08 * f)
        if r <= 13.2:
            if off(t, 12) * arc < 0.75:
                return shade(stone, (1.1 if dx < 0 else 0.92) * f)  # a column
            return shade(glass, (0.8 + 0.5 * r / 13) * f)
        if r <= 15.6:  # the heads of the arches, pointed between two columns
            return shade(glass, f) if off(t + 15, 12) * arc < (15.6 - r) * 1.1 else shade(stone, f)
        if r <= 19.6:
            if abs(r - 17.6) < 1.0 and off(t, 24) * arc < 0.8:
                return shade(glass, 0.8 * f)
            return shade(stone, (0.86 if off(t + 7.5, 24) * arc < 0.5 else 1.02) * f)
        return shade(stone, (0.78 if r < 20.4 else 0.95 if off(t, 48) * arc < 0.7 else 1.04) * f)

    disc(a, 22.8, carved)
    a.save("rosone")


def pietra_marina():
    """48x48, the stone of the Fontana del Tritone (TF-19): ochre and grey, eaten by the water, with the green of the
    weeds towards the foot of every piece."""
    a = Atlas(48, 48, 1890)
    stone = hexc("#A48E6A")
    a.noise(0, 0, 48, 48, stone, 0.06, [hexc("#95825F"), hexc("#B5A17B"), hexc("#8A7A5E")], 0.16)
    for _ in range(46):  # the holes of the stone
        x, y = a.rng.randrange(48), a.rng.randrange(1, 48)
        a.px(x, y, shade(stone, 0.7))
        if a.rng.random() < 0.5:
            a.px(x + 1, y, shade(stone, 0.8))
    for x in range(48):
        a.px(x, 0, shade(stone, 1.1))
        if a.rng.random() < 0.1:
            for y in range(1, a.rng.randint(3, 7)):
                a.px(x, y, shade(hexc("#8C8560"), a.rng.uniform(0.95, 1.05)))
    a.save("pietra_marina")


def salina():
    """
    32x32 atlas of the tools of the salt pans (E-66, E-67, E-68):
      (0,0)-(16,16)   planks weathered grey by the salt, the grain upright, (16,0)-(24,16) iron with rust,
      (24,0)-(32,16)  the pale wood of the handles, (0,16)-(16,32) wet planks with a green line and the crust over it,
      (16,16)-(32,32) salt
    """
    a = Atlas(32, 32, 1966)
    planks = [hexc("#8C8374"), hexc("#7D7567"), hexc("#968C7B"), hexc("#857B6C")]
    for x in range(16):
        for y in range(16):
            c = shade(planks[x // 4], (0.7 if x % 4 == 3 else 1) * (1 + a.rng.uniform(-0.07, 0.07)))
            a.px(x, y, c)
            wet = shade(planks[x // 4], (0.62 if x % 4 == 3 else 0.82) * (1 + a.rng.uniform(-0.07, 0.07)))
            a.px(x, 16 + y, hexc("#6F7B58") if y == 8 and a.rng.random() < 0.8 else shade(hexc("#E9E6DC"), 0.97) if 5 <= y <= 7 and a.rng.random() < 0.75 - 0.2 * (7 - y) else wet)
    a.noise(16, 0, 24, 16, hexc("#5B5754"), 0.1, [hexc("#8A4B2E"), hexc("#75412A")], 0.25)
    for y in range(16):
        for x in range(24, 32):
            a.px(x, y, shade(hexc("#B99F74"), (0.9 if x % 3 == 0 else 1) * (1 + a.rng.uniform(-0.05, 0.05))))
    a.noise(16, 16, 32, 32, hexc("#F1F0EA"), 0.03, [hexc("#FFFFFF"), hexc("#DAD9D2"), hexc("#E8E1D8")], 0.25)
    a.save("salina")


def pale_mulino():
    """
    256x128, the sails of the mills of the salt pans (E-69), drawn as flat lattices seen through:
      (0,0)-(44,92) and again at (44,0)    the bare lattice, narrow at the hub (below) and wide at the tip (above)
      (88,0)-(132,92) and again at (132,0) the same with its canvas set on the outer half
      (176,0)-(208,120) the wood of the arms, (208,0)-(240,32) the iron of the hub, (208,32)-(240,64) the rope
    """
    a = Atlas(256, 128, 1969)
    wood, dark = hexc("#5A4634"), hexc("#3E2F22")
    canvas = hexc("#E9E2D0")
    for variant in range(2):
        for copy in range(2):
            x0 = variant * 88 + copy * 44
            for y in range(92):
                part = (91 - y) / 91  # 0 at the hub, 1 at the tip
                half = 10 + 11.5 * part
                for k in range(44):
                    x = 43 - k if copy else k  # the back is the front seen from behind
                    d = k - 21.5
                    if abs(d) > half:
                        continue
                    lines = [v / 4 * half for v in (-4, -2, 0, 2, 4)]
                    upright = min(abs(d - v) for v in lines) < 0.62 or half - abs(d) < 1.05
                    across = y % 10 in (0, 1) and y % 10 == 0 or y in (90, 91)
                    if upright or across:
                        a.px(x0 + x, y, shade(wood if upright else dark, 1 + a.rng.uniform(-0.1, 0.1)))
                    elif variant and 8 < y < 62 and d > -half * 0.5:
                        fold = 1 - 0.1 * ((k + y // 7) % 6 == 0) + 0.04 * (y % 10 == 5)
                        a.px(x0 + x, y, shade(canvas, fold * (1 + a.rng.uniform(-0.025, 0.025))))
    for y in range(120):
        for x in range(176, 208):
            a.px(x, y, shade(wood, (0.85 if x % 4 == 0 else 1) * (1 + a.rng.uniform(-0.08, 0.08))))
    a.noise(208, 0, 240, 32, hexc("#3B3937"), 0.1, [hexc("#7A4228")], 0.12)
    a.noise(208, 32, 240, 64, hexc("#8D7B5C"), 0.12)
    a.save_entity("pale_mulino")


def porto():
    """
    64x64 atlas of the gear of the quays (E-51 to E-56):
      (0,0)-(16,16)   hemp rope, its strands slanting      (16,0)-(32,16)  blue nylon rope
      (32,0)-(48,16)  the rubber of a tyre, its tread      (48,0)-(64,16)  the inside of the tyre, dark
      (0,16)-(16,32)  rush of the fish traps, woven and seen through between the ribs
      (16,16)-(32,32) the rim and the ribs of the traps    (32,16)-(48,32) green net in a heap
      (48,16)-(64,32) the same with its orange floats and the line of leads
      (0,32)-(16,48)  rusty iron of the anchor             (16,32)-(32,48) brass        (32,32)-(48,48) lit glass
      (48,32)-(64,48) old painted wood, blue               (0,48)-(16,64)  cork of the floats
    """
    a = Atlas(64, 64, 1957)
    for x0, tone in ((0, hexc("#C8B07A")), (16, hexc("#3F6FA8"))):
        for y in range(16):
            for x in range(16):
                k = (x + y) % 4
                a.px(x0 + x, y, shade(tone, (1.08 if k == 0 else 0.98 if k < 3 else 0.72) * (1 + a.rng.uniform(-0.05, 0.05))))
    for y in range(16):
        for x in range(16):
            tread = (x + (y // 4) * 2) % 4 == 0 or y % 8 == 0
            a.px(32 + x, y, shade(hexc("#2E2E2F"), (0.6 if tread else 1) * (1 + a.rng.uniform(-0.08, 0.08))))
            a.px(48 + x, y, shade(hexc("#1B1B1C"), 1 + a.rng.uniform(-0.1, 0.1)))
    for y in range(16):
        for x in range(16):
            rib, hoop = x % 4 == 0, y % 4 in (0, 1)
            if rib or hoop or (x + y) % 2 == 0:
                over = (x // 4 + y // 4) % 2 == 0
                a.px(x, 16 + y, shade(hexc("#B99A5E"), (1.06 if rib and over or hoop and not over else 0.84) * (1 + a.rng.uniform(-0.07, 0.07))))
            a.px(16 + x, 16 + y, shade(hexc("#9C7F4A"), (0.78 if y % 3 == 0 else 1) * (1 + a.rng.uniform(-0.07, 0.07))))
            mesh = (x + y) % 3 == 0 or (x - y) % 3 == 0
            f = (1.12 if mesh else 0.68) * (1 + a.rng.uniform(-0.08, 0.08))
            a.px(32 + x, 16 + y, shade(hexc("#3E6D4F"), f))
            a.px(48 + x, 16 + y, shade(hexc("#3E6D4F"), f))
    for k in range(5):
        x, y = 49 + (k * 3) % 13, 17 + k * 3
        for dy in range(2):
            for dx in range(3):
                a.px(x + dx, y + dy, shade(hexc("#E27B2E"), (1.12 if dy == 0 else 0.86) * (1 + a.rng.uniform(-0.04, 0.04))))
    a.noise(0, 32, 16, 48, hexc("#5E4A40"), 0.14, [hexc("#8A4B2E"), hexc("#9C5A36"), hexc("#3F3835")], 0.4)
    a.noise(16, 32, 32, 48, hexc("#B98F3C"), 0.08, [hexc("#D6B057"), hexc("#8F6C2A")], 0.2)
    a.noise(32, 32, 48, 48, hexc("#FFE9A8"), 0.04, [hexc("#FFF6D8")], 0.3)
    for y in range(16):
        for x in range(16):
            a.px(48 + x, 32 + y, shade(hexc("#4E86B8"), (0.78 if y % 5 == 0 else 1) * (1 + a.rng.uniform(-0.05, 0.05))))
    a.noise(0, 48, 16, 64, hexc("#B8875A"), 0.1, [hexc("#9A6C44")], 0.2)
    a.save("porto")


# the four gozzi of the harbour (E-57): hull, stripe, bottom, inside
GOZZI = {
    "azzurro": ("#F2F0E8", "#2F77B5", "#A63A2C", "#8FBFD8"),
    "rosso": ("#B23A2E", "#F2F0E8", "#2C3F55", "#E8DCC0"),
    "verde": ("#F2F0E8", "#2F7A55", "#7A3426", "#B9D8C4"),
    "giallo": ("#E3B83A", "#25598A", "#A63A2C", "#EFE7D2"),
}


def gozzo():
    """
    128x128 for each colour, the sheet of art/blockbench/arredi/gozzo.bbmodel:
      (0,0)-(128,28)   the planks of the hull: the gunwale, two painted strakes, the stripe, the bottom under the water
      (0,32)-(128,56)  the boards of the bottom and of the inside
      (0,64)-(128,96)  the bare wood of the thwarts, of the stems and of the oars
      (0,96)-(64,128)  the gunwale and the deck forward, varnished
    """
    for k, (name, tones) in enumerate(GOZZI.items()):
        a = Atlas(128, 128, 1950 + k)
        hull, stripe, bottom, inside = (hexc(t) for t in tones)
        wood, varnish = hexc("#A9855A"), hexc("#7E5432")
        for y in range(28):
            for x in range(128):
                row = y % 14
                tone = stripe if row in (2, 3) else bottom if row >= 10 else hull
                f = 0.8 if row in (5, 8) else 0.72 if x % 23 == 11 and row not in (2, 3) else 1
                if a.rng.random() < 0.03:
                    f *= 0.84  # the paint scraped off
                a.px(x, y, shade(tone, f * (1 + a.rng.uniform(-0.035, 0.035))))
        for y in range(32, 56):
            for x in range(128):
                f = 0.76 if y % 5 == 1 else 0.82 if x % 12 == 0 else 1
                a.px(x, y, shade(inside, f * (1 + a.rng.uniform(-0.045, 0.045))))
        for y in range(64, 96):
            for x in range(128):
                a.px(x, y, shade(wood, (0.84 if y % 4 == 3 else 1) * (1 + a.rng.uniform(-0.07, 0.07))))
        for y in range(96, 128):
            for x in range(64):
                a.px(x, y, shade(varnish, (0.8 if y % 4 == 0 else 1) * (1 + a.rng.uniform(-0.06, 0.06))))
        a.save_entity("gozzo_" + name)
        icon(name, hull, stripe, bottom, varnish)


def icon(name, hull, stripe, bottom, wood):
    """The gozzo in the hand, 32x32, seen from the side: its two pointed ends, the stripe, the bottom."""
    a = Atlas(32, 32, 1980)
    for x in range(32):
        end = min(x, 31 - x)
        top = 13 - (2 if end < 2 else 1 if end < 5 else 0)
        low = 22 - (6 if end == 0 else 4 if end == 1 else 3 if end == 2 else 2 if end == 3 else 1 if end < 6 else 0)
        for y in range(top, low + 1):
            row = y - top
            c = wood if row == 0 or end == 0 else stripe if row == 1 else bottom if y >= 20 else hull
            a.px(x, y, shade(c, (0.8 if y == low else 0.9 if row % 3 == 2 and c is hull else 1) * (1 + a.rng.uniform(-0.03, 0.03))))
    for k in range(17):  # an oar across it
        a.px(8 + k, 24 - k, hexc("#A9855A"))
        a.px(9 + k, 24 - k, hexc("#7E6242"))
    out = os.path.join(os.path.dirname(os.path.dirname(MOD)), "item")
    os.makedirs(out, exist_ok=True)
    a.img.save(os.path.join(out, "gozzo_" + name + ".png"))


SHUTTER_PAINT = {"verde": "#3E5A44", "marrone": "#5A3F2C", "grigia": "#6E765F"}
FRAME_PAINT = {"bianca": ("#E8E6DF", "#DDD6C4"), "marrone": ("#5C4636", "#8A6A4A"), "grigia": ("#9A9D9B", "#B7BAB6")}


def finestra(name):
    """
    64x64 atlas of the windows of the old houses (AR-01, AR-11, E-23), one for each paint of the shutters. Frames and
    curtains are drawn on planes, cut out around them, so that a window costs the game a few faces:
      (0,0)-(8,32)     a louvred leaf of the window
      (8,0)-(16,48)    a louvred leaf of the French window
      (0,32)-(16,64)   the edges and the back of the leaves (beside the French leaf down to row 48)
      (16,0)-(32,32)   the glazed leaves of the window in their frame: the panes are holes
      (32,0)-(48,48)   the glazed leaves of the French window, a panel of wood at their foot
      (16,32)-(32,64)  the curtains of white cotton, drawn to the sides under a scalloped valance
      (48,0)-(56,48)   the dressed stone of a jamb, (56,0)-(60,48) its reveal in shadow, (60,0)-(64,48) the same inside, plastered
      (32,48)-(64,56)  the stone of lintel, cornice and sill, (32,56)-(64,64) their undersides
    """
    a = Atlas(64, 64, 1700 + len(name))
    paint = hexc(SHUTTER_PAINT[name])

    def leaf(x0, high, rails):
        for y in range(high):
            for x in range(8):
                rail = y in (0, high - 1) or any(r <= y <= r + 1 for r in rails)
                if x in (0, 7) or rail:
                    f = 1.08 if x == 0 or y == 0 or any(y == r for r in rails) else 0.84
                else:
                    f = 1.2 if y % 2 == 0 else 0.62
                a.px(x0 + x, y, shade(paint, f * (1 + a.rng.uniform(-0.035, 0.035))))
        for y in (3, high // 2 + 2, high - 5):
            a.px(x0, y, hexc("#2B2A28"))  # the hinges

    a.noise(0, 32, 16, 64, shade(paint, 0.88), 0.04)
    leaf(0, 32, (15,))
    leaf(8, 48, (15, 31))

    wood = hexc("#E9E5D8") if name != "marrone" else hexc("#6E4E36")

    def sashes(x0, high, bars, panel):
        for y in range(high):
            for x in range(16):
                outer = x in (0, 15) or y in (0, high - 1)
                stile = x in (1, 14, 7, 8) or y in (1, high - 2)
                bar = y in bars
                board = y >= high - panel
                if not (outer or stile or bar or board):
                    continue
                f = 0.86 if outer else 1.04 if x in (1, 8) or y == 1 or bar else 0.95
                if board and not (outer or x in (1, 14, 7, 8)):
                    edge = x in (2, 9) or y == high - panel
                    f = 1.08 if edge else 0.8 if x in (6, 13) or y == high - 3 else 0.93
                a.px(x0 + x, y, shade(wood, f * (1 + a.rng.uniform(-0.02, 0.02))))
        for y in (high // 2, high // 2 + 1):
            a.px(x0 + 8, y, hexc("#B58E3C"))  # the handle of the bolt

    sashes(16, 32, (10,), 0)
    sashes(32, 48, (11, 23), 10)

    cotton = hexc("#F4F1E8")
    for y in range(32):
        for x in range(16):
            side = min(x, 15 - x)
            valance = y < 4 or y == 4 and x % 4 in (1, 2)
            if not (valance or side < 4 and not (side == 3 and 17 <= y <= 23)):
                continue
            fold = (0.97 if x % 4 in (1, 2) else 0.87) if valance else (1.02, 0.9, 1.0, 0.93)[side]
            c = shade(cotton, fold * (1 + a.rng.uniform(-0.015, 0.015)))
            if not valance and 19 <= y <= 20:
                c = shade(hexc("#C9B48A"), fold)  # the ties
            a.px(16 + x, 32 + y, c)

    stone = hexc("#DCD0B5")
    for x0, f in ((48, 1.0), (56, 0.8)):
        a.noise(x0, 0, x0 + 8, 48, shade(stone, f), 0.03, [shade(stone, 0.92 * f), shade(stone, 1.05 * f)], 0.12)
        for y in (9, 21, 32, 43):  # the joints between one stone and the next
            for x in range(8):
                a.px(x0 + x, y, shade(stone, 0.84 * f))
    a.noise(60, 0, 64, 48, hexc("#E9E4D8"), 0.012)  # behind the frame the reveal is of the room: plaster
    a.noise(32, 48, 64, 56, stone, 0.03, [shade(stone, 0.92), shade(stone, 1.05)], 0.12)
    a.noise(32, 56, 64, 64, shade(stone, 0.76), 0.03, [shade(stone, 0.7)], 0.1)
    a.save("finestra_" + name)


def vetri():
    """
    64x64, the panes of every window of the city, half transparent: the dark of the room behind them, the pale sky towards the
    top, two slanting bands of light.
      (0,0)-(16,48)    the French window and the shop window, (16,0)-(32,32) the window
      (32,0)-(64,32)   the sliding doors of the flats, (32,32)-(64,48) their windows
    """
    a = Atlas(64, 64, 1850)
    dark, sky, light = hexc("#5F7A84"), hexc("#A8C2CB"), hexc("#E4EEF0")

    def pane(x0, y0, x1, y1):
        high, wide = y1 - y0, x1 - x0
        for y in range(high):
            for x in range(wide):
                k = max(0.0, 1 - y / (high * 0.7))
                c = tuple(int(dark[i] + (sky[i] - dark[i]) * k) for i in range(3))
                alpha = int(84 + 44 * k)
                d = (x * 2 + y) % 44
                if 12 <= d <= 16 or d in (20, 21):
                    c, alpha = light, 104
                a.px(x0 + x, y0 + y, c[:3] + (alpha,))

    pane(0, 0, 16, 64)
    pane(16, 0, 32, 64)
    pane(32, 0, 64, 32)
    pane(32, 32, 64, 64)
    a.save("vetri")


def vetri_accesi():
    """64x64, laid out as {@code vetri}: the same panes with the lamp on behind them, warm, brighter towards the top."""
    a = Atlas(64, 64, 1851)
    high, low, gleam = hexc("#FFE2A6"), hexc("#F2A85A"), hexc("#FFF3D2")

    def pane(x0, y0, x1, y1):
        for y in range(y1 - y0):
            for x in range(x1 - x0):
                k = 1 - y / (y1 - y0)
                c = tuple(int(low[i] + (high[i] - low[i]) * k) for i in range(3))
                alpha = int(122 + 50 * k)
                d = (x * 2 + y) % 44
                if 12 <= d <= 16 or d in (20, 21):
                    c, alpha = gleam, alpha - 24
                a.px(x0 + x, y0 + y, c[:3] + (alpha,))

    pane(0, 0, 16, 64)
    pane(16, 0, 32, 64)
    pane(32, 0, 64, 32)
    pane(32, 32, 64, 64)
    a.save("vetri_accesi")


def fessure():
    """
    What is seen of a lamp through shutters that are down: thin warm lines where their own drawing has the gaps between the slats
    (so that one lies on the other), nothing elsewhere. One for the louvres, one for the rolling blinds of the flats.
    """
    for name, source, box, every in (("fessure_persiana", "finestra_verde", (0, 0, 16, 48), 1), ("fessure_avvolgibile", "finestra_moderna_bianca", (0, 0, 32, 32), 2)):
        drawn = Image.open(os.path.join(ART, source + ".png")).convert("RGBA")
        a = Atlas(64, 64, 1852)
        x0, y0, x1, y1 = box
        grey = lambda x, y: sum(drawn.getpixel((x, y))[:3]) / 3
        rows = [sum(grey(x, y) for x in range(x0, x1)) / (x1 - x0) for y in range(y0, y1)]
        line = 0
        for k, row in enumerate(rows):
            # darker than the rows over and under it: a gap
            if k in (0, len(rows) - 1) or not (row < rows[k - 1] - 1.5 and row <= rows[k + 1] + 0.5):
                continue
            line += 1
            if line % every:
                continue
            for x in range(x0, x1):
                around = sorted(grey(u, y0 + k) for u in range(x0, x1))
                if grey(x, y0 + k) <= around[int(len(around) * 0.72)] and a.rng.random() < 0.93:
                    a.px(x, y0 + k, shade(hexc("#DDA055"), 0.9 + 0.16 * a.rng.random())[:3] + (255,))
        a.save(name)


def ferro_battuto():
    """
    64x64 at thirty-two pixels a block, wrought iron on planes, everything else cut out:
      (0,0)-(32,64)    the grille of a window, two blocks high: upright bars through flat ones
      (32,0)-(64,32)   a block of straight railing, a band of rings under the handrail
      (32,32)-(64,64)  a block of bellied railing, a scroll on every other bar
    """
    a = Atlas(64, 64, 1772)
    iron = hexc("#302D2A")  # the iron of ferro_e_luce, for the handrails over these bars

    def bar(x, y, f=1.0):
        a.px(x, y, shade(iron, f * (1 + a.rng.uniform(-0.08, 0.1))))

    for y in range(64):
        for x in range(32):
            if x % 5 == 1:
                bar(x, y, 1.35)
            elif y % 11 in (5, 6):
                bar(x, y, 1.15 if y % 11 == 5 else 0.8)
    for x in range(32):
        for y in (2, 3, 8, 9, 29, 30):  # the two rails over and under the rings, and the one at the foot
            bar(32 + x, y, 1.3 if y in (2, 8, 29) else 0.85)
        if x % 4 == 1:
            for y in range(10, 32):
                bar(32 + x, y, 1.3)
        u = x % 8
        for y in range(4, 8):
            if (u in (2, 5) and y in (5, 6)) or (u in (3, 4) and y in (4, 7)):
                bar(32 + x, y, 1.2)
            if u in (0,):
                bar(32 + x, y, 1.1)
    for x in range(32):
        u = x % 8
        for y in range(32):
            if x % 4 == 1:
                bar(32 + x, 32 + y, 1.3)
            # the scroll about the middle bar of every quarter
            if 12 <= y <= 18 and u != 5 and u != 1:
                d = ((u - 5 if u > 1 else u + 3) ** 2 + (y - 15) ** 2) ** 0.5
                if 2.2 <= d < 3.3:
                    bar(32 + x, 32 + y, 1.15)
        for y in (30, 31):
            bar(32 + x, 32 + y, 1.2 if y == 30 else 0.85)
    a.save("ferro_battuto")


def finestra_moderna(name):
    """
    64x64 atlas of the windows of the blocks of flats (AR-11, AR-12), one for each finish of the frames:
      (0,0)-(32,32)    the roller shutter, a slat every two pixels, the bar at its foot
      (32,0)-(64,32)   the sliding panes of a door, two blocks by two: frames only, the panes are holes
      (0,32)-(32,48)   those of a window, two blocks by one
      (0,48)-(32,64)   the net curtains behind them, in close folds
      (32,32)-(64,40)  the travertine of sill and threshold, (32,40)-(64,44) its underside
      (32,44)-(64,52)  the box of the shutter
      (32,52)-(48,64)  the plain metal of the frame
      (48,52)-(64,58)  the plaster of the flanks of the hole, (48,58)-(64,64) that of the room
    """
    a = Atlas(64, 64, 1960 + len(name))
    frame, slat = (hexc(c) for c in FRAME_PAINT[name])
    for y in range(32):
        for x in range(32):
            foot = y >= 30
            f = (0.9 if y == 30 else 0.72) if foot else (1.07 if y % 2 == 0 else 0.8)
            if not foot and x % 11 == 5 and a.rng.random() < 0.25:
                f *= 0.93  # the streaks of the rain
            a.px(x, y, shade(slat, f * (1 + a.rng.uniform(-0.02, 0.02))))

    def panes(x0, y0, high):
        for y in range(high):
            for x in range(32):
                outer = x in (0, 31) or y in (0, high - 1)
                stile = x in (1, 30, 15, 16) or y in (1, high - 2)
                if outer or stile:
                    f = 0.84 if outer else 1.05 if x in (1, 16) or y == 1 else 0.94
                    a.px(x0 + x, y0 + y, shade(frame, f * (1 + a.rng.uniform(-0.012, 0.012))))
        for y in (high // 2 - 1, high // 2):
            a.px(x0 + 15, y0 + y, hexc("#3A3C3C"))

    panes(32, 0, 32)
    panes(0, 32, 16)
    net = hexc("#EFECE4")
    for y in range(16):
        for x in range(32):
            if 12 <= x <= 18:  # they do not meet
                continue
            f = (0.86, 0.94, 1.02, 1.0, 0.92)[x % 5]
            a.px(x, 48 + y, shade(net, f * (1 + a.rng.uniform(-0.012, 0.012))))
    travertine = hexc("#DDD2BC")
    a.noise(32, 32, 64, 40, travertine, 0.03, [shade(travertine, 0.88)], 0.1)
    a.noise(32, 40, 64, 44, shade(travertine, 0.72), 0.03)
    for y in range(44, 52):
        for x in range(32, 64):
            a.px(x, y, shade(frame, (1.06 if y == 44 else 0.8 if y == 51 else 0.97) * (1 + a.rng.uniform(-0.012, 0.012))))
    a.noise(32, 52, 48, 64, shade(frame, 0.94), 0.015)
    a.noise(48, 52, 64, 58, hexc("#D9D4C7"), 0.015)
    a.noise(48, 58, 64, 64, hexc("#EDE8DD"), 0.012)
    a.save("finestra_moderna_" + name)


def vetrina():
    """
    64x64 atlas of the shop windows (AR-11):
      (0,0)-(16,16)    the bronze aluminium of the frame
      (16,0)-(32,16)   the green marble of the base
      (32,0)-(48,16)   the board over the window, cream enamel with its border
      (0,16)-(16,64)   the frame on its plane, the pane a hole
      (16,16)-(32,32)  the shelf behind it with the goods, seen as blots of colour
    """
    a = Atlas(64, 64, 1964)
    metal = hexc("#6A5440")
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(metal, (1.12 if x % 8 == 0 else 0.96) * (1 + a.rng.uniform(-0.03, 0.03))))
    marble = hexc("#4F6656")
    a.noise(16, 0, 32, 16, marble, 0.08, [hexc("#5F7867"), hexc("#43574A"), hexc("#7C9082")], 0.22)
    board = hexc("#EDE3CB")
    a.noise(32, 0, 48, 16, board, 0.015)
    for x in range(32, 48):
        a.px(x, 1, hexc("#9B4A3A"))
        a.px(x, 14, hexc("#9B4A3A"))
    for y in range(16, 64):
        for x in range(16):
            if x in (0, 15) or y in (16, 17, 49, 50):
                a.px(x, y, shade(metal, (1.14 if x == 0 or y in (16, 49) else 0.86) * (1 + a.rng.uniform(-0.03, 0.03))))
    a.noise(16, 16, 32, 32, hexc("#B79A72"), 0.05)
    goods = [hexc(c) for c in ("#B5433A", "#E0B34A", "#4F7FA3", "#EDE6D6", "#5E8A55", "#8A5A8E")]
    for shelf in (20, 26, 31):
        for x in range(17, 31, 2):
            c = a.rng.choice(goods)
            for dy in range(1, 4 + a.rng.randrange(2)):
                a.px(x, shelf - dy, c)
                a.px(x + 1, shelf - dy, shade(c, 0.85))
        for x in range(16, 32):
            a.px(x, shelf, hexc("#7A5E40"))
    a.save("vetrina")


def vetrocemento():
    """16x16: four glass bricks in their mortar, greenish, with the bevel that catches the light (the windows of the stairs)."""
    a = Atlas(32, 32, 1957)
    for y in range(16):
        for x in range(16):
            u, v = x % 8, y % 8
            if u == 7 or v == 7:
                a.px(x, y, hexc("#B9B6AC"))
            elif u in (0, 6) or v in (0, 6):
                a.px(x, y, shade(hexc("#9DB8AE"), 1.12 if u == 0 or v == 0 else 0.82))
            else:
                a.px(x, y, shade(hexc("#B8CFC6"), 1 + 0.1 * ((u + v) % 3 - 1) * 0.5 + a.rng.uniform(-0.02, 0.02)))
    a.noise(16, 0, 32, 16, hexc("#C4C1B6"), 0.02)
    a.save("vetrocemento")


def pietra_cornice():
    """
    64x64 atlas of the mouldings (AR-03, AR-04, AR-05):
      (0,0)-(16,16)    dressed stone in the light
      (16,0)-(32,16)   the same in shadow, for what hangs under it
      (32,0)-(48,16)   the shaft of a pilaster, with its sunk panel
      (48,0)-(64,16)   a capital: leaves and little volutes
      (0,16)-(16,24)   a row of dentils under the corona of a cornice
    """
    a = Atlas(64, 64, 1671)
    stone = hexc("#DDD2B8")
    a.noise(0, 0, 64, 64, stone, 0.025, [shade(stone, 0.93)], 0.1)
    a.noise(16, 0, 32, 16, shade(stone, 0.84), 0.025, [shade(stone, 0.78)], 0.1)
    for y in range(16):
        for x in range(16):
            f = 0.8 if x == 3 else 1.07 if x == 12 else 0.96 if 4 <= x <= 11 else 1.0
            a.px(32 + x, y, shade(stone, f * (1 + a.rng.uniform(-0.02, 0.02))))
    for y in range(16):
        for x in range(16):
            leaf = abs((x % 5) - 2) + (y % 8) * 0.5
            f = 1.08 if leaf < 1.6 else 0.94 if leaf < 3 else 0.76
            if y < 4:
                f = 1.06 if (x in (1, 2, 13, 14) and y in (1, 2)) else 0.9
            a.px(48 + x, y, shade(stone, f * (1 + a.rng.uniform(-0.02, 0.02))))
    for y in range(8):
        for x in range(16):
            tooth = x % 4 < 2
            f = (1.04 if x % 4 == 0 else 0.97) if tooth and y < 6 else 0.6
            a.px(x, 16 + y, shade(stone, f * (1 + a.rng.uniform(-0.02, 0.02))))
    a.save("pietra_cornice")


def balcone_moderno():
    """
    32x32 atlas of the balconies of the flats (AR-13):
      (0,0)-(16,16)    the edge of the slab and the masonry parapet, painted white, a drip stain here and there
      (16,0)-(32,16)   the tiles of the floor, klinker
      (0,16)-(16,32)   the wired glass of the parapets of the sixties, yellowish
      (16,16)-(32,32)  the painted iron of posts and handrails
    """
    a = Atlas(32, 32, 1965)
    white = hexc("#EAE6DB")
    a.noise(0, 0, 16, 16, white, 0.015)
    for x in range(16):  # grey under the coping, where the rain runs
        a.px(x, 0, shade(white, 0.93))
        a.px(x, 1, shade(white, 0.96 + a.rng.uniform(-0.02, 0.02)))
    for y in range(16):
        for x in range(16):
            joint = x % 8 == 7 or y % 8 == 7
            a.px(16 + x, y, shade(hexc("#A4644A"), 0.78 if joint else 1 + a.rng.uniform(-0.05, 0.05)))
    for y in range(16):
        for x in range(16):
            wire = x % 4 == 0 or y % 4 == 0
            c = shade(hexc("#D9CE9C"), 0.82 if wire else 1 + a.rng.uniform(-0.03, 0.03))
            a.px(x, 16 + y, tuple(c[:3]) + (214 if wire else 150,))
    a.noise(16, 16, 32, 32, hexc("#4A4D4C"), 0.08, [hexc("#6A4634")], 0.06)
    a.save("balcone_moderno")


def impianti():
    """
    32x32 atlas of what hangs on the fronts (AR-19, the air conditioners):
      (0,0)-(16,16)    the fan of an air conditioner behind its grille
      (16,0)-(32,16)   its white case with the slots, stained
      (0,16)-(16,32)   the zinc of a downpipe, with the light along it
      (16,16)-(32,32)  its rusty collars
    """
    a = Atlas(32, 32, 1988)
    case = hexc("#E2DFD5")
    a.noise(0, 0, 16, 16, case, 0.02)
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 6.6:
                ring = int(d * 1.5) % 2 == 0
                a.px(x, y, shade(hexc("#3A3E40"), 1.5 if ring else 0.8))
            if d < 1.6:
                a.px(x, y, hexc("#8E9396"))
    a.noise(16, 0, 32, 16, case, 0.02, [hexc("#C9B79A")], 0.05)
    for y in range(3, 14, 2):
        for x in range(18, 30):
            a.px(x, y, shade(case, 0.72))
    zinc = hexc("#A9A08E")
    for y in range(16):
        for x in range(16):
            f = (0.78, 1.1, 0.96, 0.82)[x % 4]
            a.px(x, 16 + y, shade(zinc, f * (1 + a.rng.uniform(-0.03, 0.03))))
    a.noise(16, 16, 32, 32, hexc("#7E6A52"), 0.1, [hexc("#8A4B2E")], 0.2)
    a.save("impianti")


def ferri_attesa():
    """32x32: raw concrete with the marks of the boards (0,0)-(16,16), the rusty ribbed bars that wait for another storey (16,0)-(32,16)."""
    a = Atlas(32, 32, 1974)
    grey = hexc("#A7A39A")
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(grey, (0.9 if y % 5 == 4 else 1.0) * (1 + a.rng.uniform(-0.05, 0.05))))
    rust = hexc("#8A4A2C")
    for y in range(16):
        for x in range(16, 32):
            a.px(x, y, shade(rust, (1.14 if y % 3 == 0 else 0.92) * (1 + a.rng.uniform(-0.08, 0.08))))
    a.save("ferri_attesa")


def tenda_sole(name, colour):
    """32x32: the striped cloth of the awnings, four pixels a stripe, faded; its valance below, the iron of the arms."""
    a = Atlas(32, 32, 1975 + len(name))
    cloth, pale = hexc(colour), hexc("#EFE6CF") if name != "rossa" else shade(hexc(colour), 0.93)  # that of the bars is red all over
    for y in range(24):
        for x in range(32):
            c = cloth if x // 4 % 2 == 0 else pale
            a.px(x, y, shade(c, (1.04 - 0.004 * y) * (1 + a.rng.uniform(-0.02, 0.02))))
    for y in range(24, 28):
        for x in range(32):
            c = cloth if x // 4 % 2 == 0 else pale
            if y < 27 or x % 4 in (1, 2):
                a.px(x, y, shade(c, 0.9))
    a.noise(0, 28, 32, 32, hexc("#8E9290"), 0.06)
    a.save("tenda_sole_" + name)


def volta():
    """32x16: (0,0)-(16,16) the plaster of a vault, whitewashed year after year; (16,0)-(32,16) the moulding it springs from, its edge picked out in ochre."""
    a = Atlas(32, 16, 1741)
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(hexc("#F1EDE3"), 1 + 0.012 * math.sin(x * 0.9 + y * 0.6) + a.rng.uniform(-0.012, 0.012)))
            band = hexc("#C9A35C") if y % 4 == 1 else hexc("#EDE4D0")  # the moulding is two pixels high: cream over ochre
            a.px(16 + x, y, shade(band, 1 + a.rng.uniform(-0.02, 0.02)))
    a.save("volta")
    # the same of stone, for the ways that go under the houses: the blocks of the wall, the edge of the arch a shade darker
    from PIL import Image
    base = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src", "features", "world", "main", "resources", "assets", "trapani_mafia", "textures", "block", "materiali")
    for name, stone in (("volta_tufo", "tufo"), ("volta_erice", "pietra_erice")):
        a, wall = Atlas(32, 16, 1742), Image.open(os.path.join(base, stone + ".png")).convert("RGB").resize((16, 16), Image.BOX)
        for y in range(16):
            for x in range(16):
                c = (*wall.getpixel((x, y)), 255)
                a.px(x, y, c)
                a.px(16 + x, y, shade(c, 0.82 if y % 4 == 3 else 0.94))
        a.save(name)


if __name__ == "__main__":
    volta()
    for shutters in SHUTTER_PAINT:
        finestra(shutters)
    for frames in FRAME_PAINT:
        finestra_moderna(frames)
    vetri()
    vetri_accesi()
    fessure()
    ferro_battuto()
    vetrina()
    vetrocemento()
    pietra_cornice()
    balcone_moderno()
    impianti()
    ferri_attesa()
    for cloth, colour in (("verde", "#4E7A5A"), ("arancio", "#D98545"), ("azzurra", "#5E8FB0"), ("rossa", "#B5303A")):
        tenda_sole(cloth, colour)
    porto()
    gozzo()
    salina()
    pale_mulino()
    pietra_marina()
    pietra_ornato()
    quadranti()
    rosone()
    fontana_venere()
    stendibiancheria()
    antenna_tetto()
    serbatoio_tetto()
    acciaio_lampione()
    portone()
    persiana()
    serranda()
    pietra_balcone()
    panchina_villa()
    croce_farmacia()
    pescheria()
    bitta()
    ferro_e_luce()
    vaso_gerani()
    sedia_impagliata()
    tavolino_bar()
    bancone_bar()
    macchina_caffe_leva()
    vetrina_dolci()
    print("textures written to", ART)
