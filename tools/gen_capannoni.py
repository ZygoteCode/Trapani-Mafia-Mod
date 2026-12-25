#!/usr/bin/env python3
"""
The sheds of the industrial zones, in three ways (phase 19 [UL-30]): the big door that goes up in sections, a row of it with its portholes; the door of sheet iron that slides along its rail; the iron window of small panes of the old workshops;
the skylight on the roof; the gate of the yard that slides behind the wall, and its rail on the ground. Tiles of one block, that the generator puts side by side. Facing north, with their back to the wall at z = 16.

    python tools/gen_capannoni.py                      draws the textures and writes the drafts (.../block/capannoni)
    python tools/blockbench_mcp.py porta capannoni     takes them through the MCP: projects, checks, exports
"""
import os

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_interni import ALL, R, SIDES
from gen_interni_textures import Sheet
from gen_rifatti import shade, smooth
from gen_arredi_textures import hexc

N = "capannoni"
draft.SIZES.update({N: 128})
COLOURS = {"grigio": "#8E979E", "blu": "#2F5F96", "verde": "#3E7A57"}
PANEL = {c: R(N, 32 * k, 0, 32 * k + 32, 32) for k, c in enumerate(COLOURS)}
PORT = {c: R(N, 32 * k, 32, 32 * k + 32, 64) for k, c in enumerate(COLOURS)}
RIBS = {c: R(N, 32 * k, 64, 32 * k + 32, 96) for k, c in enumerate(("verde", "ruggine"))}
PANES = R(N, 64, 64, 96, 96)
STEEL, DARK, RUBBER, MILK, RED, WHITE = (R(N, 96 + 16 * (k % 2), 16 * (k // 2), 112 + 16 * (k % 2), 16 * (k // 2) + 16, True) for k in range(6))


def textures():
    s = Sheet(128, 128, 6230)
    for k, (c, col) in enumerate(COLOURS.items()):
        for y in range(32):
            for x in range(32):
                f = 1.0 + s.rng.uniform(-0.02, 0.02)
                m = y % 8
                f *= 0.62 if m == 0 else 1.16 if m == 1 else 0.96 if m == 7 else 1.0
                s.px(32 * k + x, y, shade(hexc(col), f))
                px, py = x % 16 - 7.5, y - 15.5
                d = max(abs(px) / 5.6, abs(py) / 4.4)
                g = shade(hexc(col), f) if d > 1.18 else hexc("#1C1E20") if d > 1 else shade(hexc("#7FA3B8"), 1.3 if (x + y) % 9 < 2 else 0.95)
                s.px(32 * k + x, 32 + y, g)
    for k, col in enumerate(("#4C7F63", "#8A5434")):
        for y in range(32):
            for x in range(32):
                m = x % 4
                f = (0.72, 1.0, 1.18, 0.96)[m] + s.rng.uniform(-0.03, 0.03)
                c = shade(hexc(col), f)
                if k == 1 and s.rng.random() < 0.16:
                    c = shade(hexc("#A8683C"), f)
                if y in (0, 31) or k == 0 and y > 27 and s.rng.random() < 0.3:
                    c = shade(hexc("#6B4128"), f) if k == 0 and y > 27 else shade(c, 0.8)
                s.px(32 * k + x, 64 + y, c)
    for y in range(32):
        for x in range(32):
            bar = x in (0, 31) or y in (0, 31) or x % 8 == 0 or y % 11 == 0
            cell = (x // 8 * 7 + y // 11 * 5) % 11
            glass = shade(hexc("#6F8C94"), 1.25 if (x + 2 * y) % 13 < 3 else 0.92) if cell not in (3, 8) else shade(hexc("#B9BDB4"), 0.95) if cell == 3 else shade(hexc("#20272A"), 1.0)
            s.px(64 + x, 64 + y, hexc("#3B3F3D") if bar else glass)
    smooth(s, 96, 0, 112, 16, "#A3ABB0", 1.14, 0.84)
    smooth(s, 112, 0, 128, 16, "#2E3236", 1.2, 0.85)
    smooth(s, 96, 16, 112, 32, "#17181A", 1.2, 0.85)
    smooth(s, 112, 16, 128, 32, "#D9E4E2", 1.06, 0.92)
    smooth(s, 96, 32, 112, 48, "#B5342A", 1.14, 0.84)
    smooth(s, 112, 32, 128, 48, "#ECEDEA", 1.04, 0.92)
    s.save(N)


def tile(name, face, deep=1.6):
    p = Piece(name, N)
    p.box("pannello", (0, 0, 16 - deep), (16, 16, 16), face, "north up down east west", {"east": STEEL, "west": STEEL, "up": STEEL, "down": RUBBER})
    p.write()


def rail():
    """The rail a sheet-iron door hangs from, with a wheel, over the topmost row."""
    p = Piece("rotaia_portone", N)
    p.box("rotaia", (0, 3, 13), (16, 5, 14.4), STEEL, ALL)
    p.box("canalina", (0, 5, 12.4), (16, 6, 16), DARK, ALL)
    p.box("carrello", (6, 0, 13.2), (10, 4.4, 14.2), DARK, "north east west down")
    p.box("staffa", (7.2, 3, 14.4), (8.8, 6, 16), STEEL, "north east west down up")
    p.write()


def window():
    p = Piece("finestra_ferro", N)
    p.box("telaio", (0, 0, 12.4), (16, 16, 13.4), PANES, "north south")
    p.box("dentro", (0, 0, 15.4), (16, 16, 16), DARK, "north")
    for n, a, b in (("o", (0, 0, 13.4), (0.5, 16, 15.4)), ("e", (15.5, 0, 13.4), (16, 16, 15.4)), ("su", (0, 15.5, 13.4), (16, 16, 15.4)), ("giu", (0, 0, 13.4), (16, 0.5, 15.4))):
        p.box("spalla_" + n, a, b, STEEL, ALL)
    p.write()


def skylight():
    """A dome of milky plastic on its kerb, over the works."""
    p = Piece("lucernario", N)
    p.box("cordolo", (1, 0, 1), (15, 3, 15), STEEL, SIDES)
    p.box("cupola", (1.4, 3, 1.4), (14.6, 5, 14.6), MILK, SIDES + " up")
    p.box("cupola_alta", (3.6, 5, 3.6), (12.4, 6.4, 12.4), MILK, SIDES + " up")
    p.write()


def gate():
    """What one sees of a sliding gate that is open: its end, with the wheel, behind the pillar; the rail across the way in."""
    p = Piece("cancello_scorrevole", N)
    p.box("binario", (0, 0, 7.4), (16, 0.4, 8.6), STEEL, "up north south")
    p.box("traversa_giu", (7, 1.6, 7), (16, 3.4, 9), DARK, ALL)
    p.box("traversa_su", (7, 26, 7), (16, 27.6, 9), DARK, ALL)
    p.box("montante", (7, 3.4, 7), (8.6, 26, 9), DARK, SIDES)
    for k in range(3):
        p.box("sbarra_%d" % k, (10 + 2.2 * k, 3.4, 7.5), (10.9 + 2.2 * k, 30, 8.4), DARK, SIDES + " up")
    p.box("ruota", (11, 0.3, 7.3), (13, 2.2, 8.7), STEEL, SIDES + " down")
    p.box("targa", (9.4, 16, 6.7), (15.4, 20, 7), RED, "north east west up down")
    p.box("targa_riga", (10, 17.4, 6.66), (14.8, 18.6, 6.7), WHITE, "north")
    p.write()
    p = Piece("binario_cancello", N)
    p.box("binario", (0, 0, 7.4), (16, 0.4, 8.6), STEEL, "up north south")
    p.write()


def main():
    textures()
    draft.OUT = os.path.join(PACK, "models", "block", N)
    os.makedirs(draft.OUT, exist_ok=True)
    for c in COLOURS:
        tile("portellone_" + c, PANEL[c])
        tile("portellone_oblo_" + c, PORT[c])
    tile("scorrevole_verde", RIBS["verde"], 2.4)
    tile("scorrevole_ruggine", RIBS["ruggine"], 2.4)
    rail()
    window()
    skylight()
    gate()


if __name__ == "__main__":
    main()
