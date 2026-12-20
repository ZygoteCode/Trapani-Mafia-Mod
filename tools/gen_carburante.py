#!/usr/bin/env python3
"""
The fuel pump of the filling stations (phase 19 [UL-21]): no brand, no name — a white column with a green band, the dark display of the litres and the
euros, the nozzle in its holster on the side and the black hose hanging in a loop, on a little concrete island. Two blocks high. Textures and first drafts
as tools/gen_cumuli.py does.

    python tools/gen_carburante.py                  draws the textures and writes the draft (.../block/carburante)
    python tools/blockbench_mcp.py porta carburante takes it through the MCP: project, checks, exports
"""
import math
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc, shade
from gen_interni import ALL, R
from gen_interni_textures import Sheet

draft.OUT = os.path.join(PACK, "models", "block", "carburante")
TEXTURES = ("colonnina_corpo", "colonnina_display", "gomma_nera", "isola_cemento")
for texture in TEXTURES:
    draft.SIZES[texture] = 16


def textures():
    a = Sheet(16, 16, 4910)  # the white body, the green band low on it
    for y in range(16):
        for x in range(16):
            band = 10 <= y <= 12
            a.px(x, y, shade(hexc("#2E8B57") if band else hexc("#EEF0EF"), 1.0 + 0.03 * math.sin(x * 0.8) + a.rng.uniform(-0.02, 0.02)))
    a.save("colonnina_corpo")
    b = Sheet(16, 16, 4911)  # the display: two rows of green figures on black, no letters
    digits = {"0": "111101101101111", "1": "010110010010111", "2": "111001111100111", "3": "111001111001111", "4": "101101111001001",
              "5": "111100111001111", "6": "111100111101111", "7": "111001001001001", "8": "111101111101111", "9": "111101111001111"}
    for y in range(16):
        for x in range(16):
            b.px(x, y, hexc("#9AA2A8") if x in (0, 15) or y in (0, 15) else hexc("#14181A"))
    for row, text in ((2, "185"), (9, "420")):
        for k, ch in enumerate(text):
            for i, bit in enumerate(digits[ch]):
                if bit == "1":
                    b.px(2 + k * 4 + i % 3, row + i // 3, hexc("#7CF08A"))
    b.save("colonnina_display")
    c = Sheet(16, 16, 4912)
    for y in range(16):
        for x in range(16):
            c.px(x, y, shade(hexc("#1C1D20"), 1.0 + c.rng.uniform(-0.06, 0.06)))
    c.save("gomma_nera")
    d = Sheet(16, 16, 4913)
    for y in range(16):
        for x in range(16):
            d.px(x, y, shade(hexc("#B7B3AA") if (x // 4 + y // 4) % 2 else hexc("#C2BEB4"), 1.0 + d.rng.uniform(-0.04, 0.04)))
    d.save("isola_cemento")


BODY, DISPLAY, RUBBER, ISLAND = R("colonnina_corpo", 0, 0, 16, 16, False), R("colonnina_display", 0, 0, 16, 16, False), R("gomma_nera", 0, 0, 16, 16, True), \
    R("isola_cemento", 0, 0, 16, 16, True)


def pump():
    p = Piece("colonnina_carburante", "colonnina_corpo", "colonnina_display", "gomma_nera", "isola_cemento", ao=False)
    p.box("isola", (0.5, 0, 2), (15.5, 2, 14), ISLAND, ALL)
    p.box("corpo", (3, 2, 5), (13, 26, 11), BODY, ALL)
    p.box("display", (4, 18, 4.6), (12, 24, 5), DISPLAY, "north")
    p.box("tetto", (2.6, 26, 4.6), (13.4, 27.4, 11.4), BODY, ALL)
    p.box("fondina", (13, 11, 6.5), (14.4, 15, 9.5), RUBBER, ALL)
    p.box("pistola", (13.4, 12.5, 7.2), (15.2, 16.5, 8.8), RUBBER, ALL)
    p.box("tubo_su", (13.4, 16.5, 7.6), (14.2, 22, 8.4), RUBBER, ALL)
    p.box("tubo_giro", (13.6, 6, 7.6), (14.4, 12.5, 8.4), RUBBER, ALL)
    p.write()


if __name__ == "__main__":
    textures()
    shutil.rmtree(draft.OUT, ignore_errors=True)
    pump()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
