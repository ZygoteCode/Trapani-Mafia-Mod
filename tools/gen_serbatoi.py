#!/usr/bin/env python3
"""
The tanks of the homes and the autoclave (phase 19 [UL-5, UL-6]): what one buys at the hardware shop when the water goes by turns. The small blue tank of
half a cubic metre; the white one of a cubic metre, as tall as a man; the big horizontal one of two cubic metres on its two cradles; the autoclave, the
pump that fills the tank faster from a weak mains, with its red pressure vessel and the gauge one reads the pressure on. Polyethylene with its ribs, no
brand. Round things are three boxes, one over the other a little narrower, as the other round pieces of the mod. Textures and first drafts as
tools/gen_cumuli.py does.

    python tools/gen_serbatoi.py                    draws the textures and writes the drafts (.../block/acqua)
    python tools/blockbench_mcp.py porta acqua      takes them through the MCP: projects, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "acqua")
TEXTURES = ("polietilene_blu", "polietilene_bianco", "zinco_tubi", "autoclave_motore", "vaso_espansione", "manometro", "culla_cemento")
for texture in TEXTURES:
    draft.SIZES[texture] = 16


def textures():
    for name, base, seed in (("polietilene_blu", "#2F6DB5", 4410), ("polietilene_bianco", "#E6ECEF", 4411)):
        a = Sheet(16, 16, seed)  # the ribs of the moulded plastic, a band every four pixels
        for y in range(16):
            for x in range(16):
                rib = 1.08 if y % 4 == 0 else 0.94 if y % 4 == 1 else 1.0
                a.px(x, y, shade(hexc(base), rib * (1 + 0.02 * math.sin(x * 0.9)) * (1 + a.rng.uniform(-0.02, 0.02))))
        a.save(name)
    b = Sheet(16, 16, 4412)  # galvanised pipes
    for y in range(16):
        for x in range(16):
            b.px(x, y, shade(hexc("#A7ADB2"), 1.0 + 0.06 * math.sin(y * 1.3) + b.rng.uniform(-0.03, 0.03)))
    b.save("zinco_tubi")
    c = Sheet(16, 16, 4413)  # the motor of the pump: blue enamel with the cooling fins
    for y in range(16):
        for x in range(16):
            c.px(x, y, shade(hexc("#24508F"), 0.86 if x % 3 == 0 else 1.0))
    c.save("autoclave_motore")
    d = Sheet(16, 16, 4414)  # the red pressure vessel
    for y in range(16):
        for x in range(16):
            d.px(x, y, shade(hexc("#B8312C"), 1.0 + 0.05 * math.cos(x * 0.4) + d.rng.uniform(-0.02, 0.02)))
    d.save("vaso_espansione")
    e = Sheet(16, 16, 4415)  # the gauge: a white dial, the black ticks, the red needle, the steel rim
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            e.px(x, y, hexc("#8E959A") if r > 7 else hexc("#F4F4EE") if r < 6.3 else hexc("#1E1E20"))
    for k in range(7):
        a = math.radians(225 - k * 45)
        e.px(round(7.5 + 5.2 * math.cos(a)), round(7.5 - 5.2 * math.sin(a)), hexc("#1E1E20"))
    for t in range(5):
        e.px(7 + t // 2, 7 - t, hexc("#C8302C"))
    e.save("manometro")
    f = Sheet(16, 16, 4416)
    for y in range(16):
        for x in range(16):
            f.px(x, y, shade(hexc("#B9B4AA"), 1.0 + f.rng.uniform(-0.05, 0.05)))
    f.save("culla_cemento")


BLUE, WHITE, ZINC, MOTOR, VESSEL, GAUGE, CRADLE = (R(t, 0, 0, 16, 16, True) for t in TEXTURES)
GAUGE = R("manometro", 0, 0, 16, 16, False)


def upright(p, name, cx, cz, d, y0, y1, paint):
    """Something round standing up: three boxes, the middle one the widest."""
    a, b = round(d * 0.43, 2), round(d * 0.14, 2)
    for k, (w, h) in enumerate(((d, d - a), (d - b, d - b), (d - a, d))):
        p.box("%s_%d" % (name, k), (cx - w / 2, y0, cz - h / 2), (cx + w / 2, y1, cz + h / 2), paint, ALL)


def lying(p, name, x0, x1, cy, cz, d, paint):
    """Something round lying along x."""
    a, b = round(d * 0.43, 2), round(d * 0.14, 2)
    for k, (h, w) in enumerate(((d, d - a), (d - b, d - b), (d - a, d))):
        p.box("%s_%d" % (name, k), (x0, cy - h / 2, cz - w / 2), (x1, cy + h / 2, cz + w / 2), paint, ALL)


def small():
    p = Piece("serbatoio_piccolo", "polietilene_blu", "polietilene_bianco", "zinco_tubi", ao=False)
    upright(p, "corpo", 8, 8, 13, 0, 13, BLUE)
    upright(p, "coperchio", 8, 8, 8, 13, 14.4, WHITE)
    p.box("uscita", (13.6, 1.5, 7.3), (16, 2.9, 8.7), ZINC, ALL)
    p.write()


def medium():
    p = Piece("serbatoio_medio", "polietilene_bianco", "polietilene_blu", "zinco_tubi", ao=False)
    upright(p, "corpo", 8, 8, 15, 0, 23, WHITE)
    for k, y in enumerate((6, 12, 18)):  # the moulded hoops
        p.box("cerchio_%d" % k, (0.3, y, 3.3), (15.7, y + 0.8, 12.7), WHITE, ALL)
        p.box("cerchio_b_%d" % k, (3.3, y, 0.3), (12.7, y + 0.8, 15.7), WHITE, ALL)
    upright(p, "coperchio", 8, 8, 9, 23, 24.6, BLUE)
    p.box("entrata", (7.3, 20, 15), (8.7, 21.4, 16), ZINC, ALL)
    p.box("uscita", (15, 1.5, 7.3), (16, 2.9, 8.7), ZINC, ALL)
    p.write()


def big():
    p = Piece("serbatoio_grande", "polietilene_bianco", "polietilene_blu", "zinco_tubi", "culla_cemento", ao=False)
    for k, x in enumerate((5, 23)):  # the two cradles
        p.box("culla_%d" % k, (x, 0, 2), (x + 4, 4, 14), CRADLE, ALL)
    lying(p, "corpo", 1, 31, 10.5, 8, 15, WHITE)
    for k, x in enumerate((8, 16, 24)):
        p.box("cerchio_%d" % k, (x, 4.6, 0.2), (x + 0.8, 16.4, 15.8), WHITE, ALL)
        p.box("cerchio_alto_%d" % k, (x, 2.7, 2.6), (x + 0.8, 18.3, 13.4), WHITE, ALL)
    upright(p, "boccaporto", 16, 8, 7, 17.9, 19.2, BLUE)
    p.box("uscita", (0, 4.5, 7.3), (1, 5.9, 8.7), ZINC, ALL)
    p.write()


def autoclave():
    p = Piece("autoclave", "autoclave_motore", "vaso_espansione", "zinco_tubi", "manometro", "culla_cemento", ao=False)
    p.box("basamento", (1, 0, 2), (15, 1, 14), CRADLE, ALL)
    lying(p, "motore", 2, 9, 4.6, 8, 7, MOTOR)
    p.box("pompa", (9, 1, 5.5), (12.5, 7, 10.5), MOTOR, ALL)
    upright(p, "vaso", 11.5, 4.8, 6, 1, 12, VESSEL)
    p.box("tubo_su", (10, 7, 7.3), (11.4, 13, 8.7), ZINC, ALL)
    p.box("tubo_via", (11.4, 11.6, 7.3), (16, 13, 8.7), ZINC, ALL)
    p.box("manometro", (9.6, 13, 6.9), (11.8, 15.2, 7.4), GAUGE, "north")
    p.box("manometro_cassa", (9.6, 13, 7.4), (11.8, 15.2, 8.6), ZINC, "south east west up down")
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    small()
    medium()
    big()
    autoclave()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
