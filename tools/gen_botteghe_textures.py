#!/usr/bin/env python3
"""
Textures of the shops, the bars, the offices, the school and the church (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, sections 3.1-3.6
and 3.8-3.10), drawn here pixel by pixel, deterministic, for the models of tools/gen_botteghe.py. No brands, no real names, no
cigarettes on show, no sacred images.

    python tools/gen_botteghe_textures.py
"""
import math

from gen_arredi_textures import hexc, shade
from gen_interni_textures import BOOKS, Sheet

BOTTLES = ["#7A3B1E", "#C9A24B", "#2F5E3A", "#8C2F2B", "#D8CDB2", "#4A6F8C", "#B5652F", "#3A2A1E"]


def bar():
    """
    64x64:
      (0,0)-(16,32)   the shelves behind the counter: bottles before a mirror     (16,0)-(32,32)  the refrigerator of the drinks
      (32,0)-(48,16)  the tubs of ice cream from above     (48,0)-(64,16)  arancine, rianata and pizzette behind their glass
      (32,16)-(48,32) the front of the ice cream counter   (48,16)-(64,32) the lids of the granita wells from above
      (0,32)-(12,44)  the till                             (16,32)-(32,48) panels of walnut      (32,32)-(48,48) steel
      (48,32)-(64,40) red skai   (48,40)-(64,48) chrome     (0,48)-(16,64)  coffee beans          (16,48)-(32,64) bent wood
      (32,48)-(48,64) Perlato marble                       (48,48)-(64,64) a pane of glass
    """
    a = Sheet(64, 64, 1961)
    walnut = hexc("#5E3F29")
    a.wood(0, 0, 16, 32, walnut)
    a.rim(0, 0, 16, 32, walnut)
    for y0 in (2, 10, 18, 25):
        for y in range(y0, y0 + 6):
            for x in range(1, 15):
                a.px(x, y, shade(hexc("#8FA6AA"), 0.82 if (x + y) % 11 else 1.1))
        x = 1
        while x < 14:
            c, high = hexc(a.rng.choice(BOTTLES)), a.rng.choice((3, 4, 4, 5))
            for y in range(y0 + 6 - high, y0 + 6):
                a.px(x, y, shade(c, 1.2))
                a.px(x + 1, y, shade(c, 0.78))
            a.px(x, y0 + 5 - high, shade(c, 0.9))
            if high > 3:
                a.px(x, y0 + 4, hexc("#E9E2CC"))
                a.px(x + 1, y0 + 4, hexc("#CFC6AC"))
            x += 2 if a.rng.random() < 0.7 else 3
        for x in range(1, 15):
            a.px(x, y0 + 6, shade(walnut, 1.25))
    white = hexc("#E6E8E6")
    a.flat(16, 0, 32, 32, white, 0.01)
    a.rim(16, 0, 32, 32, white, 1.03, 0.74)
    for x in range(17, 31):
        a.px(x, 1, hexc("#3F7FB5"))
        a.px(x, 2, hexc("#5B99C9"))
    a.flat(18, 4, 30, 30, "#2B3A42", 0.04)
    for y0 in (5, 11, 17, 23):
        for k, x in enumerate(range(18, 30, 2)):
            c = hexc(("#C9302C", "#E58A2C", "#E9D24A", "#4F9A4B", "#E9E9E4", "#7A3B1E")[(k + y0) % 6])
            for y in range(y0 + 1, y0 + 5):
                a.px(x, y, shade(c, 1.1))
                a.px(x + 1, y, shade(c, 0.75))
        for x in range(18, 30):
            a.px(x, y0 + 5, hexc("#A9B2B5"))
    for y in range(12, 20):
        a.px(17, y, hexc("#8C9498"))
    # the ice creams: two rows of three tubs
    a.flat(32, 0, 48, 16, "#C6CBCE", 0.02)
    flavours = ["#F2EDE0", "#7A4A2E", "#B7C98A", "#E58AA0", "#F0DC82", "#D9B48A"]
    for k, c in enumerate(flavours):
        x0, y0 = 33 + k % 3 * 5, 1 + k // 3 * 7
        for y in range(6):
            for x in range(4):
                wave = math.sin(x * 1.7 + y * 1.1 + k)
                a.px(x0 + x, y0 + y, shade(hexc(c), 1 + 0.07 * wave))
        a.px(x0 + 2, y0 + 1, hexc("#8C9498"))
    # the hot food: balls of rice, squares of rianata
    a.flat(48, 0, 64, 16, "#3A2E24", 0.04)
    for y0 in (1, 9):
        for x in range(48, 64):
            a.px(x, y0 + 6, hexc("#B9BEC0"))
        for k in range(4):
            cx = 50 + k * 4
            if (k + y0) % 2:
                for y in range(4):
                    for x in range(-1, 2):
                        if not (y == 0 and x != 0):
                            a.px(cx + x, y0 + 2 + y, shade(hexc("#C8862E"), 1.15 - 0.1 * (x + 1) - 0.05 * y))
            else:
                for x in range(-1, 3):
                    a.px(cx + x, y0 + 4, hexc("#B5432F") if x % 2 else hexc("#D9A24B"))
                    a.px(cx + x, y0 + 5, hexc("#D9B878"))
    a.flat(32, 16, 48, 32, "#F1EEE6", 0.012)
    for x in range(32, 48):
        a.px(x, 17, hexc("#E58AA0"))
        a.px(x, 30, hexc("#7FB08A"))
    a.lines([".pp.", "pwwp", "pwww", ".cc.", ".cc.", "..c."], 38, 20, {"p": "#E58AA0", "w": "#F6E9C9", "c": "#C99A5A"})
    a.flat(48, 16, 64, 32, "#BFC4C7", 0.02)
    for cx, cy in ((52, 20), (60, 20), (52, 28), (60, 28)):
        for y in range(-3, 4):
            for x in range(-3, 4):
                d = math.hypot(x, y)
                if d < 3.4:
                    a.px(cx + x, cy + y, hexc("#E4E8EA") if d < 2.6 else hexc("#7E8488"))
        a.px(cx, cy, hexc("#3A3D40"))
    a.flat(0, 32, 12, 44, "#4A4E54", 0.03)
    for x in range(2, 10):
        for y in (33, 34):
            a.px(x, y, hexc("#9FD0A8"))
    for y in range(36, 43, 2):
        for x in range(1, 11, 2):
            a.px(x, y, hexc("#D9D7CE") if x < 8 else hexc("#C9574A"))
    a.wood(16, 32, 32, 48, walnut)
    a.panel(17, 33, 24, 47, walnut)
    a.panel(24, 33, 31, 47, walnut)
    a.flat(32, 32, 48, 48, "#BCC1C4", 0.025)
    for y in range(32, 48):
        a.px(34, y, hexc("#E4E8EA"))
        a.px(43, y, hexc("#9AA0A4"))
    a.flat(48, 32, 64, 40, "#A12C28", 0.04)
    for x in range(48, 64):
        a.px(x, 33, hexc("#C44A42"))
    a.flat(48, 40, 64, 48, "#C9CED1", 0.02)
    for x in range(48, 64):
        a.px(x, 42, hexc("#F4F7F8"))
        a.px(x, 46, hexc("#83898D"))
    for y in range(48, 64):
        for x in range(16):
            a.px(x, y, shade(hexc("#4A2E1E"), 1.35 if (x * 3 + y * 5) % 7 == 0 else 0.75 if (x + y * 2) % 5 == 0 else 1.0))
    a.wood(16, 48, 32, 64, "#8A5A34")
    for y in range(48, 64):
        for x in range(32, 48):
            v = math.sin(x * 0.55 + 2.2 * math.sin(y * 0.4)) + math.sin(y * 0.7)
            a.px(x, y, shade(hexc("#DDD0B6"), 1 + 0.03 * v - (0.1 if abs(v) < 0.07 else 0)))
    for y in range(48, 64):
        for x in range(48, 64):
            edge = x in (48, 63) or y in (48, 63)
            a.px(x, y, (196, 202, 205, 255) if edge else (226, 240, 242, 130) if (x + y) % 19 in (0, 1) else (198, 220, 224, 70))
    a.save("bar")


def alimentari():
    """
    64x64:
      (0,0)-(16,32)   the bread on its shelves     (16,0)-(32,32) pasta, tomato, oil, tins     (32,0)-(48,32) drawers, exercise books, stamps
      (48,0)-(64,32)  the boxes of the chemist     (0,32)-(16,64) the old jars of majolica     (16,32)-(32,48) the mouth of the oven
      (32,32)-(48,48) the meat in its window       (48,32)-(64,48) bricks                      (16,48)-(32,64) loaves from above
      (32,48)-(48,64) the block of the butcher     (48,48)-(64,64) the counter of the chemist, its green cross
    """
    a = Sheet(64, 64, 1926)
    oak, walnut = hexc("#A67C50"), hexc("#5E3F29")
    a.wood(0, 0, 16, 32, oak)
    a.rim(0, 0, 16, 32, oak)
    for row, y0 in enumerate((2, 10, 18, 25)):
        a.flat(1, y0, 15, y0 + 6, shade(oak, 0.45), 0.05)
        for k in range(4 if row % 2 else 3):
            wide = 3 if row % 2 else 4
            x0 = 1 + k * (wide + (0 if row % 2 else 1))
            for y in range(2, 6):
                for x in range(wide):
                    if y == 2 and x in (0, wide - 1):
                        continue
                    a.px(x0 + x, y0 + y, shade(hexc("#C58A45"), 1.2 - 0.12 * (y - 2) + (0.15 if (x + y) % 3 == 0 else 0)))
        for x in range(1, 15):
            a.px(x, y0 + 6, shade(oak, 1.15))
    pale = hexc("#E6E4DC")
    a.flat(16, 0, 32, 32, pale, 0.01)
    a.rim(16, 0, 32, 32, pale, 1.02, 0.75)
    goods = [["#2F6C9E", "#C9302C", "#E9D24A"], ["#B8301F", "#B8301F", "#8C2F2B"], ["#6E7F3A", "#C9A24B", "#5E7A4B"], ["#E9E9E4", "#E58A2C", "#4F9A4B"]]
    for row, y0 in enumerate((2, 9, 17, 25)):
        a.flat(17, y0, 31, y0 + 6, shade(pale, 0.62), 0.03)
        for k, x in enumerate(range(17, 31, 2)):
            c, low = hexc(goods[row][k // 3]), (0 if row != 1 else 1)
            for y in range(1 + low, 6):
                a.px(x, y0 + y, shade(c, 1.12))
                a.px(x + 1, y0 + y, shade(c, 0.86))
            if row != 2:
                a.px(x, y0 + 3, hexc("#F4F1E6"))
                a.px(x + 1, y0 + 3, hexc("#F4F1E6"))
        for x in range(17, 31):
            a.px(x, y0 + 6, shade(pale, 1.03))
    a.wood(32, 0, 48, 32, walnut)
    a.rim(32, 0, 48, 32, walnut)
    for y0 in (2, 7, 12):
        for x0 in (33, 40):
            a.rim(x0, y0, x0 + 7, y0 + 5, walnut, 1.2, 0.6)
            a.px(x0 + 3, y0 + 2, hexc("#C9A44F"))
    a.flat(33, 18, 47, 30, shade(walnut, 0.5), 0.05)
    for k, c in enumerate(("#3F67A8", "#C9574A", "#5E9C6C", "#E5C45C", "#6B4C7A", "#3F67A8", "#C9574A")):
        for y in range(19, 24):
            a.px(33 + 2 * k, y, hexc(c))
            a.px(34 + 2 * k, y, shade(hexc(c), 0.75))
    for x in range(33, 47):
        a.px(x, 24, shade(walnut, 1.2))
        for y in range(26, 30):
            a.px(x, y, hexc("#E9E2CC") if (x // 3 + y // 2) % 2 else hexc("#B9C9D6"))
    a.flat(48, 0, 64, 32, "#F1F2EF", 0.008)
    a.rim(48, 0, 64, 32, "#F1F2EF", 1.01, 0.8)
    for y0 in (2, 8, 14, 20, 26):
        for x in range(49, 63):
            k = (x - 49) // 3
            c = hexc(("#FFFFFF", "#BFD9E8", "#E9C9C4", "#CDE3CB", "#F1E3B4")[(k + y0) % 5])
            for y in range(y0, y0 + 4):
                a.px(x, y, shade(c, 0.82 if (x - 49) % 3 == 2 else 0.98))
            a.px(x, y0 + 1, hexc("#1FAE4B") if k % 2 else hexc("#3F67A8"))
            a.px(x, y0 + 4, hexc("#C6CBCE"))
    # the jars of the old spice shops: white, blue and yellow
    a.wood(0, 32, 16, 64, walnut)
    a.rim(0, 32, 16, 64, walnut)
    for y0 in (34, 42, 50, 57):
        a.flat(1, y0, 15, y0 + 6, shade(walnut, 0.5), 0.05)
        for k, x in enumerate(range(1, 14, 3)):
            for y in range(1, 6):
                waist = y == 3
                for dx in range(0, 2 if waist else 3):
                    c = hexc("#F1ECDF") if y not in (2, 4) else hexc("#2C5BA6") if (k + y) % 3 else hexc("#E5B638")
                    a.px(x + dx, y0 + y, shade(c, (1.05, 0.95, 0.82)[dx]))
        for x in range(1, 15):
            a.px(x, y0 + 6, shade(walnut, 1.25))
    brick = [hexc(c) for c in ("#9C4A32", "#A9573C", "#8C4029")]

    def bricks(x0, y0, x1, y1):
        for y in range(y0, y1):
            for x in range(x0, x1):
                row = (y - y0) // 3
                joint = (y - y0) % 3 == 2 or (x - x0 + (3 if row % 2 else 0)) % 6 == 5
                a.px(x, y, shade(hexc("#CBB99A"), 0.95) if joint else shade(brick[(row * 2 + (x - x0 + (3 if row % 2 else 0)) // 6) % 3], a.rng.uniform(0.94, 1.06)))

    bricks(48, 32, 64, 48)
    bricks(16, 32, 32, 48)
    for y in range(32, 48):
        for x in range(16, 32):
            u, v = (x - 23.5) / 6.2, (46 - y) / 9.0
            d = u * u + max(0, v) ** 2
            if y < 47 and d < 1:
                deep = shade(hexc("#1E1410"), 1.0)
                ember = y > 42
                a.px(x, y, hexc(("#E0602A", "#F09A3A", "#B5432F")[(x * 3 + y) % 3]) if ember else deep)
            elif y < 47 and d < 1.35:
                a.px(x, y, hexc("#5A5C62"))
    a.flat(32, 32, 48, 48, "#E9E4DA", 0.02)
    for k, (x0, y0, w, h, c) in enumerate(((33, 34, 6, 4, "#B5473F"), (40, 34, 7, 3, "#C9685C"), (33, 40, 4, 6, "#A83C36"), (38, 41, 5, 4, "#D98A7A"), (44, 39, 3, 7, "#B5473F"))):
        for y in range(h):
            for x in range(w):
                a.px(x0 + x, y0 + y, hexc("#F1DCCF") if (x + 2 * y + k) % 5 == 0 else shade(hexc(c), 1.08 - 0.06 * y))
    for y in range(48, 64):
        for x in range(16, 32):
            a.px(x, y, shade(hexc("#8A6A3A"), 0.9 if (x + y) % 2 else 1.05))
    for cx, cy in ((20, 52), (27, 52), (19, 59), (27, 59)):
        for y in range(-3, 4):
            for x in range(-3, 4):
                d = (x / 3.2) ** 2 + (y / 2.6) ** 2
                if d < 1:
                    a.px(cx + x, cy + y, hexc("#E8C989") if abs(x - y) < 1 and d < 0.6 else shade(hexc("#C58A45"), 1.15 - 0.3 * d))
    for y in range(48, 64):
        for x in range(32, 48):
            ring = math.hypot(x - 40.5, y - 55.5)
            a.px(x, y, shade(hexc("#B08A5A"), 0.86 if int(ring) % 3 == 0 else 1.02))
    a.wood(48, 48, 64, 64, "#C9A77A", "x")
    a.rim(48, 48, 64, 64, "#C9A77A")
    a.flat(50, 51, 62, 61, "#F1F2EF", 0.01)
    for k in range(-3, 4):
        for t in (-1, 0):
            a.px(56 + k, 56 + t, hexc("#1FAE4B"))
            a.px(56 + t, 56 + k, hexc("#1FAE4B"))
    a.save("alimentari")


FRUIT = {"arance": ("#E8892B", "#4F7F43"), "limoni": ("#EFD54A", "#5E8A3A"), "pomodori": ("#C9302C", "#4F7F43"), "melanzane": ("#4A2A4E", "#5E8A3A")}


def frutta(name):
    """16x16, a crate of fruit from above: round things in rows, a leaf here and there."""
    fruit, leaf = (hexc(c) for c in FRUIT[name])
    a = Sheet(16, 16, 1934 + len(name))
    a.flat(0, 0, 16, 16, shade(fruit, 0.55), 0.06)
    for row, cy in enumerate((2, 6, 10, 14)):
        for cx in range(1 + row % 2 * 2, 17, 4):
            for y in range(-2, 3):
                for x in range(-2, 3):
                    d = math.hypot(x, y)
                    if d < 1.9:
                        a.px(cx + x, cy + y, shade(fruit, 1.2 - 0.14 * d - 0.07 * (x + y)))
    for x, y in ((3, 4), (4, 4), (11, 8), (12, 7), (6, 12)):
        a.px(x, y, leaf)
    a.save("frutta_" + name)


def vestiti():
    """
    64x64:
      (0,0)-(16,16)   clothes on their rail, cut out    (16,0)-(32,16) others          (32,0)-(48,32) shoes on their shelves
      (48,0)-(64,32)  the mirror of the barber over its shelf of bottles               (0,16)-(16,32) the board of the tools
      (16,16)-(32,32) coral and gold on blue velvet     (0,32)-(8,64) the dummy        (8,32)-(16,48) cloth of its dress
      (16,32)-(32,48) oxblood leather with its buttons  (32,32)-(48,48) books on a table from above     (48,32)-(64,48) the keys of the hotel
      (16,48)-(32,64) chrome and cast iron              (32,48)-(48,64) mats and weights                (48,48)-(64,64) a bale of cloth
    """
    a = Sheet(64, 64, 1968)
    for x0, dresses in ((0, ("#2F4F6F", "#C9BFA8", "#8A3A3C", "#3A332C", "#5E7A4B")), (16, ("#E9E4D8", "#C9574A", "#E9E4D8", "#3F67A8", "#D8B46A"))):
        for x in range(x0, x0 + 16):
            a.px(x, 1, hexc("#B9BEC0"))
        for k, c in enumerate(dresses):
            for y in range(2, 15 - k % 2):
                for x in range(3):
                    if y == 2 and x != 1:
                        continue
                    a.px(x0 + k * 3 + x, y, shade(hexc(c), (1.08, 0.97, 0.8)[x]))
    grey = hexc("#D8D2C4")
    a.flat(32, 0, 48, 32, grey, 0.015)
    a.rim(32, 0, 48, 32, grey, 1.04, 0.74)
    for y0 in (2, 8, 14, 20, 26):
        a.flat(33, y0, 47, y0 + 5, shade(grey, 0.66), 0.03)
        for k, x in enumerate(range(33, 46, 5)):
            c = hexc(("#3A2A1E", "#7A4A2E", "#8C2F2B", "#E9E9E4", "#2F4F6F")[(k + y0) % 5])
            for dx, dy in ((0, 4), (1, 4), (2, 4), (3, 4), (0, 3), (1, 3), (0, 2)):
                a.px(x + dx, y0 + dy, shade(c, 1.1 if dy < 4 else 0.9))
        for x in range(33, 47):
            a.px(x, y0 + 5, shade(grey, 1.05))
    wood = hexc("#6A4830")
    a.wood(48, 0, 64, 32, wood)
    a.rim(48, 0, 64, 32, wood)
    for y in range(2, 22):
        for x in range(50, 62):
            a.px(x, y, shade(hexc("#BCD0D5"), 1.14 if (x + y) % 17 in (0, 1, 2) else 1.02 - 0.006 * y))
    for x in range(49, 63):
        a.px(x, 26, hexc("#E7E4DC"))
        a.px(x, 27, shade(hexc("#E7E4DC"), 0.8))
    for x, c in ((50, "#5E9C6C"), (52, "#4A6F8C"), (54, "#C9A24B"), (57, "#E9E9E4"), (59, "#C9574A"), (61, "#3A332C")):
        for y in range(22, 26):
            a.px(x, y, hexc(c))
    board = hexc("#9AA0A4")
    for y in range(16, 32):
        for x in range(16):
            a.px(x, y, shade(board, 0.68 if x % 3 == 1 and y % 3 == 1 else 1.0))
    a.lines(["rr...", "rrss.", "..s..", "..s..", "..s.."], 1, 18, {"r": "#B5432F", "s": "#9A7048"})
    a.lines(["k.k", ".k.", ".k.", "b.b", "b.b"], 8, 18, {"k": "#4A4E52", "b": "#3F67A8"})
    a.lines(["sssssy", ".s.s.y"], 2, 26, {"s": "#D9DDDF", "y": "#C9A24B"})
    a.lines(["y", "y", "k", "k", "k"], 13, 24, {"y": "#E5C45C", "k": "#4A4E52"})
    velvet = hexc("#1F2A55")
    a.flat(16, 16, 32, 32, velvet, 0.06)
    for cx, cy in ((20, 20), (27, 20)):
        for t in range(16):
            w = t / 16 * 2 * math.pi
            a.px(int(round(cx + 2.4 * math.cos(w))), int(round(cy + 2.4 * math.sin(w))), hexc("#C8323C") if t % 2 else hexc("#E0555C"))
    a.lines(["g.g.g", ".ggg.", "..r.."], 21, 25, {"g": "#E0BE5C", "r": "#C8323C"})
    a.lines(["rrr", ".r."], 17, 28, {"r": "#C8323C"})
    a.lines(["g", "g"], 29, 27, {"g": "#E0BE5C"})
    for y in range(32, 64):
        for x in range(8):
            a.px(x, y, shade(hexc("#E6D9C4"), (0.86, 0.96, 1.03, 1.05, 1.04, 1.0, 0.94, 0.84)[x]))
    for y in range(32, 48):
        for x in range(8, 16):
            a.px(x, y, shade(hexc("#2C5BA6") if (x + y) % 4 else hexc("#F1ECDF"), 1.0 - 0.02 * (x - 8)))
    skai = hexc("#6E1F24")
    for y in range(32, 48):
        for x in range(16, 32):
            button = (x - 16) % 5 == 2 and (y - 32) % 5 == 2
            fold = (x - 16 + y - 32) % 5 == 4 or (x - 16 - (y - 32)) % 5 == 0
            a.px(x, y, hexc("#3A0E12") if button else shade(skai, 0.86 if fold else 1.1))
    a.wood(32, 32, 48, 48, "#A67C50", "x")
    for k, (x0, y0) in enumerate(((33, 33), (38, 34), (43, 33), (33, 41), (38, 40), (43, 42))):
        c = hexc(("#8C2F2B", "#2F4F6F", "#4B6B43", "#C9A24B", "#6B4C7A", "#B5652F")[k])
        a.flat(x0, y0, x0 + 4, y0 + 6, c, 0.02)
        for x in range(x0 + 1, x0 + 3):
            a.px(x, y0 + 2, hexc("#F1E9D2"))
        for y in range(y0, y0 + 6):
            a.px(x0, y, shade(c, 0.7))
    a.wood(48, 32, 64, 48, wood)
    a.rim(48, 32, 64, 48, wood)
    for y0 in range(34, 47, 4):
        for k, x0 in enumerate(range(50, 62, 4)):
            a.px(x0, y0, hexc("#C9A44F"))
            if (k + y0) % 5:
                a.px(x0, y0 + 1, hexc("#E0BE5C"))
                a.px(x0, y0 + 2, hexc("#B5432F"))
    a.flat(16, 48, 32, 56, "#C9CED1", 0.02)
    for x in range(16, 32):
        a.px(x, 50, hexc("#F4F7F8"))
    a.flat(16, 56, 32, 64, "#2B2C30", 0.08)
    a.flat(32, 48, 48, 64, "#2B2C30", 0.05)
    for y in range(48, 64):
        for x in range(32, 48):
            if (x - 32) % 8 in (3, 4) or (y - 48) % 8 in (3, 4):
                a.px(x, y, hexc("#3F67A8"))
    a.flat(48, 48, 64, 64, "#B5432F", 0.04)
    for x in range(48, 64):
        for y in (51, 55, 59, 63):
            a.px(x, y, hexc("#8C2F20"))
    a.save("vestiti")


FONT = {  # three by five, capitals only
    "A": ".x.x.xxxxx.xx.x", "C": ".xxx..x..x...xx", "E": "xxxx..xx.x..xxx", "G": ".xxx..x.xx.x.xx", "L": "x..x..x..x..xxx", "P": "xx.x.xxx.x..x..", "R": "xx.x.xxx.x.xx.x",
    "T": "xxx.x..x..x..x.", "U": "x.xx.xx.xx.xxxx", "I": "xxx.x..x..x.xxx", "'": ".x..x..........", "O": "xxxx.xx.xx.xxxx", "N": "xx.x.xx.xx.xx.x", "S": ".xxx...x...xxx.",
    "Z": "xxx..x.x.x..xxx", "B": "xx.x.xxx.x.xxx.", "Q": "xxxx.xx.xxxx..x", "V": "x.xx.xx.xx.x.x.", "D": "xx.x.xx.xx.xxx.", "1": ".x.xx..x..x.xxx", "2": "xx...x.x.x..xxx"}


def write(a, text, x, y, colour):
    for ch in text:
        glyph = FONT.get(ch)
        if glyph:
            for k, p in enumerate(glyph):
                if p == "x":
                    a.px(x + k % 3, y + k // 3, hexc(colour))
        x += 4


def ufficio():
    """
    128x64:
      (0,0)-(16,24)    the metal filing cabinet      (16,0)-(32,16)  files and folders on edge       (32,0)-(40,24)  the machine of the numbers
      (40,0)-(64,20)   the flags: (40,0)-(52,20) Italy, (52,0)-(64,20) Europe                        (64,0)-(96,16)  the board of the investigations
      (96,0)-(128,16)  the blackboard                (0,24)-(16,40)  the copier                       (16,16)-(32,32) files from above
      (32,24)-(48,40)  a newspaper, its front page   (48,20)-(60,36) the poster of the committee      (64,16)-(96,32) the page in the making
      (96,16)-(112,32) laminate, (112,16)-(128,32)   its edge and the grey of the metal                (0,40)-(112,48) the words of the courts
      (112,40)-(128,56) the bench of who waits       (0,48)-(16,64) green leather of a desk            (16,48)-(32,64) the cash machine
      (32,48)-(48,64)  mattress of the cell, the couch of the doctor                                   (48,48)-(64,64) chalk and globe colours
      (64,48)-(80,64)  concrete                      (80,48)-(96,64) water of the dispenser            (96,48)-(112,64) maps of a town
    """
    a = Sheet(128, 64, 1975)
    metal = hexc("#7B8576")
    a.flat(0, 0, 16, 24, metal, 0.025)
    a.rim(0, 0, 16, 24, metal)
    for y0 in (1, 7, 13, 18):
        a.rim(1, y0, 15, y0 + 5, metal, 1.14, 0.66)
        for x in range(6, 10):
            a.px(x, y0 + 2, hexc("#D9DDDF"))
        a.px(7, y0 + 1, hexc("#F1EEE4"))
        a.px(8, y0 + 1, hexc("#F1EEE4"))
    files = ["#C4A36E", "#B5432F", "#3F67A8", "#C4A36E", "#5E9C6C", "#E9E2CC", "#C4A36E", "#8A6A9A"]
    for k in range(8):
        for y in range(16):
            for dx in range(2):
                a.px(16 + 2 * k + dx, y, shade(hexc(files[k]), 1.06 if dx == 0 else 0.78))
        for y in (4, 5, 6):
            a.px(16 + 2 * k, y, hexc("#F4F1E6"))
    red = hexc("#B53A2F")
    a.flat(32, 0, 40, 24, red, 0.03)
    a.rim(32, 0, 40, 24, red)
    a.flat(33, 2, 39, 8, "#1B1D21", 0.03)
    a.lines(["f.f.", "fff.", "..f."], 34, 3, {"f": "#FF5A3C"})
    a.lines(["ff", ".f", ".f"], 37, 3, {"f": "#FF5A3C"})
    a.flat(34, 11, 38, 13, "#1B1D21", 0.02)
    a.flat(34, 13, 38, 17, "#F4F1E6", 0.01)
    for x0, italy in ((40, True), (52, False)):
        for y in range(20):
            for x in range(12):
                fold = (1.06, 1.0, 0.92, 0.86, 0.95, 1.03)[x % 6]
                if italy:
                    c = "#008C45" if x < 4 else "#F4F5F0" if x < 8 else "#CD212A"
                else:
                    star = math.hypot(x - 5.5, y - 9.5)
                    c = "#FFCC00" if 3.4 < star < 4.4 and (x + y) % 2 == 0 else "#003399"
                a.px(x0 + x, y, shade(hexc(c), fold))
    # the board of the investigations: photographs with no face, red threads
    a.flat(64, 0, 96, 16, "#B98A55", 0.07)
    a.rim(64, 0, 96, 16, "#6A4830", 1.2, 0.7)
    pins = [(68, 3), (78, 2), (89, 4), (71, 11), (82, 10), (91, 12)]
    for k, (x0, y0) in enumerate(pins):
        a.flat(x0 - 1, y0 - 1, x0 + 3, y0 + 3, "#F1EEE4", 0.01)
        a.px(x0, y0, hexc("#6E7476"))
        a.px(x0 + 1, y0, hexc("#6E7476"))
        a.px(x0, y0 + 1, hexc("#4A4E50"))
        a.px(x0 + 1, y0 + 1, hexc("#4A4E50"))
    for (x0, y0), (x1, y1) in ((pins[0], pins[4]), (pins[1], pins[4]), (pins[2], pins[4]), (pins[3], pins[4]), (pins[5], pins[4])):
        n = max(abs(x1 - x0), abs(y1 - y0))
        for t in range(n + 1):
            a.px(round(x0 + (x1 - x0) * t / n), round(y0 + (y1 - y0) * t / n), hexc("#C3272B"))
    slate = hexc("#2F3A36")
    a.flat(96, 0, 128, 16, slate, 0.06)
    a.rim(96, 0, 128, 16, "#8A6240", 1.15, 0.7)
    write(a, "OGGI", 99, 3, "#E9EDE9")
    for x in range(99, 118):
        a.px(x, 10, shade(hexc("#E9EDE9"), 0.8 if x % 3 else 1.0))
        if x % 4 != 1:
            a.px(x, 12, shade(hexc("#E9EDE9"), 0.75))
    a.lines([".ww.", "w..w", "w..w", ".ww."], 120, 4, {"w": "#E5C45C"})
    beige = hexc("#CFCABB")
    a.flat(0, 24, 16, 40, beige, 0.015)
    a.rim(0, 24, 16, 40, beige)
    a.flat(1, 25, 15, 28, "#4A4E54", 0.03)
    for x in (10, 12):
        a.px(x, 26, hexc("#5E9C6C"))
    for y in (31, 35):
        for x in range(2, 14):
            a.px(x, y, shade(beige, 0.7))
        for x in range(6, 10):
            a.px(x, y + 1, shade(beige, 0.6))
    for y in range(16, 32):
        for x in range(16, 32):
            k = (x - 16) // 8 + (y - 16) // 8 * 2
            c = hexc(("#C4A36E", "#E9E2CC", "#3F67A8", "#C4A36E")[k])
            a.px(x, y, shade(c, 0.74 if (x - 16) % 8 == 7 or (y - 16) % 8 == 7 else 1.0))
    paper = hexc("#E9E4D6")
    a.flat(32, 24, 48, 40, paper, 0.015)
    for x in range(33, 47):
        a.px(x, 25, hexc("#26282C"))
        a.px(x, 26, hexc("#26282C") if x % 3 else paper)
    for y in range(28, 34):
        for x in range(33, 40):
            a.px(x, y, shade(hexc("#8C8C84"), 1.2 if (x + y) % 4 else 0.7))
    for y in range(28, 39, 2):
        for x in range(41 if y < 34 else 33, 47):
            a.px(x, y, hexc("#8C8C84"))
    green = hexc("#2E8B57")
    a.flat(48, 20, 60, 36, "#F4F5F0", 0.008)
    for y in range(20, 25):
        for x in range(48, 60):
            a.px(x, y, green)
    a.lines(["..g..g..", ".gggggg.", "gggggggg", ".gggggg.", "..gggg..", "...gg..."], 50, 26, {"g": green})
    for x in range(50, 58):
        a.px(x, 34, hexc("#26282C"))
    a.flat(64, 16, 96, 32, "#F1F0EA", 0.01)
    a.rim(64, 16, 96, 32, "#9AA0A4", 1.15, 0.75)
    for x0 in (66, 81):
        a.flat(x0, 18, x0 + 13, 30, paper, 0.015)
        for y in range(19, 29, 2):
            for x in range(x0 + 1, x0 + 12):
                a.px(x, y, hexc("#8C8C84") if (x + y) % 6 else paper)
        a.flat(x0 + 1, 22, x0 + 6, 26, "#B9BEC0", 0.05)
    a.px(79, 20, hexc("#C9302C"))
    a.flat(96, 16, 112, 32, "#C9C5B8", 0.02)
    a.flat(112, 16, 128, 32, "#8E9498", 0.03)
    for x in range(112, 128):
        a.px(x, 18, hexc("#C6CBCE"))
    a.flat(0, 40, 112, 48, "#EAE6DC", 0.012)
    write(a, "LA LEGGE E' UGUALE PER TUTTI", 1, 42, "#2B2622")
    seat = hexc("#3E6B86")
    for y in range(40, 56):
        for x in range(112, 128):
            a.px(x, y, hexc("#8E9498") if (x - 112) % 8 == 7 else shade(seat, 1.08 - 0.012 * (y - 40)))
    a.flat(0, 48, 16, 64, "#3B5E43", 0.04)
    for x in range(1, 15):
        for y in (49, 62):
            a.px(x, y, hexc("#C9A44F"))
    for y in range(49, 63):
        for x in (1, 14):
            a.px(x, y, hexc("#C9A44F"))
    a.flat(16, 48, 32, 64, "#3F67A8", 0.03)
    a.flat(18, 50, 30, 55, "#BFD9E8", 0.02)
    for y in range(57, 62, 2):
        for x in range(19, 26, 2):
            a.px(x, y, hexc("#D9DDDF"))
    a.flat(27, 57, 30, 58, "#1B1D21", 0.0)
    a.flat(32, 48, 48, 64, "#C9D6D2", 0.02)
    for x in range(32, 48):
        a.px(x, 55, hexc("#A9B8B4"))
    for y in range(48, 64):
        for x in range(48, 64):
            a.px(x, y, hexc(("#3E7F97", "#3E7F97", "#6E9A5E", "#C9B47A")[int(2 + 1.9 * math.sin(x * 0.7 + 1.4 * math.sin(y * 0.6)))]))
    a.flat(64, 48, 80, 64, "#8E8C86", 0.05)
    for y in range(48, 64):
        for x in range(80, 96):
            a.px(x, y, (168, 206, 226, 190) if (x + y) % 9 else (226, 242, 250, 210))
    a.flat(96, 48, 112, 64, "#E9E2CC", 0.02)
    for k in range(16):
        a.px(96 + k, 48 + (k * 3 + 4) % 16, hexc("#C9302C"))
        a.px(96 + (k * 5 + 2) % 16, 48 + k, hexc("#3F67A8"))
        a.px(96 + k, 56, hexc("#C9A24B"))
        a.px(103, 48 + k, hexc("#C9A24B"))
    a.save("ufficio")


def chiesa():
    """32x32, what a church holds besides its altars: (0,0)-(8,8) flames, lit; (8,0)-(16,8) wax; (16,0)-(32,16) purple cloth; (0,8)-(16,16)
    black iron; (0,16)-(16,32) white flowers among leaves, cut out; (16,16)-(32,32) white marble."""
    a = Sheet(32, 32, 1649)
    for y in range(8):
        for x in range(8):
            a.px(x, y, hexc(("#FFF3C4", "#FFD873", "#FFB03A")[min(2, y // 3)]))
    a.flat(8, 0, 16, 8, "#F3E9D2", 0.02)
    for y in range(16):
        for x in range(16, 32):
            a.px(x, y, shade(hexc("#4B2E5A"), (1.15, 1.0, 0.82, 0.9)[x % 4]))
    a.flat(0, 8, 16, 16, "#2E2F33", 0.08)
    for k in range(34):
        x, y = a.rng.randrange(1, 15), a.rng.randrange(17, 31)
        a.px(x, y, shade(hexc("#4F7F43"), a.rng.uniform(0.8, 1.15)))
        a.px(x, y + 1 if y < 31 else y, shade(hexc("#3F6B38"), a.rng.uniform(0.85, 1.1)))
    for cx, cy in ((4, 20), (9, 18), (12, 22), (6, 25), (10, 26), (3, 28), (13, 28)):
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            if 0 <= cx + dx < 16 and 16 <= cy + dy < 32:
                a.px(cx + dx, cy + dy, hexc("#F6F4EC") if (dx, dy) != (0, 0) else hexc("#E5C45C"))
    for y in range(16, 32):
        for x in range(16, 32):
            v = math.sin(x * 0.6 + 1.9 * math.sin(y * 0.45))
            a.px(x, y, shade(hexc("#EDEAE2"), 1 + 0.02 * v - (0.08 if abs(v) < 0.09 else 0)))
    a.save("chiesa")


# ------------------------------------------------------------------ what is on the tables of Trapani
DISHES = ("pomodoro", "busiate", "cuscus")


def piatti(name):
    """
    16x16, a laid table: (0,0)-(8,8) a plate of white china from above, (8,0)-(16,8) what is in it: pasta with tomato, busiate
    with the pesto of Trapani (almonds, basil, tomato), cuscus golden of its fish broth; (0,8)-(8,16) the side of the food,
    (8,8)-(16,16) wine, and the green glass of its bottle.
    """
    a = Sheet(16, 16, 700 + sum(map(ord, name)))
    a.flat(0, 0, 8, 8, "#F4F1E8", 0.01)
    a.rim(0, 0, 8, 8, "#F4F1E8", 1.02, 0.82)
    for x in range(1, 7):
        a.px(x, 1, hexc("#2F5FA0")) if x % 2 else None
        a.px(x, 6, hexc("#2F5FA0")) if x % 2 == 0 else None
    food = {"pomodoro": ("#D9A23C", "#C9302C", "#E9C66A"), "busiate": ("#D8B25A", "#C4703F", "#7F9A3C"), "cuscus": ("#E3B650", "#F0D08A", "#C98A3A")}[name]
    for y in range(8):
        for x in range(8):
            if name == "busiate":
                c = food[0] if (x + y) % 3 else food[1]
                c = food[2] if a.rng.random() < 0.1 else c
            elif name == "cuscus":
                c = a.rng.choice((food[0], food[0], food[1], food[2]))
            else:
                c = food[0] if (x * 2 + y) % 5 in (0, 3) else food[1]
            a.px(8 + x, y, shade(hexc(c), a.rng.uniform(0.88, 1.12)))
            a.px(x, 8 + y, shade(hexc(c), a.rng.uniform(0.7, 0.9)))
    a.flat(8, 8, 12, 16, "#7A1F2A", 0.06)
    a.flat(12, 8, 16, 16, "#2F5E3A", 0.08)
    a.save("piatti_" + name)


def tavola():
    """
    64x64, the things of the kitchen and of the bar of Trapani:
      (0,0)-(16,16)    red terracotta, its glaze inside (16,0)-(32,16)     (32,0)-(48,16)  the steel of a pot
      (48,0)-(64,16)   golden semolina from above
      (0,16)-(32,24)   the swordfish, its back dark blue and its belly silver, from the side    (0,24)-(16,32)  its cut flesh
      (32,16)-(48,32)  crushed ice         (48,16)-(64,32)  the paper of the pastry shop with its ribbon, from above
      (0,32)-(16,48)   the first page of a newspaper, folded      (16,32)-(32,40) the steel of a sugar bowl, (16,40)-(32,48) napkins
      (32,32)-(48,40)  the side of the wrapped tray
    """
    a = Sheet(64, 64, 1907)
    clay = hexc("#B4623A")
    for y in range(16):
        for x in range(16):
            a.px(x, y, shade(clay, (1.1 if y % 5 == 0 else 0.97) * a.rng.uniform(0.95, 1.05)))
            a.px(16 + x, y, shade(hexc("#8E4526"), 1.15 - 0.03 * math.hypot(x - 7.5, y - 7.5) + a.rng.uniform(-0.03, 0.03)))
            a.px(32 + x, y, shade(hexc("#C4C9CC"), (1.12 if x % 7 == 2 else 0.94) * a.rng.uniform(0.98, 1.02)))
            a.px(48 + x, y, shade(hexc("#E3B650"), a.rng.uniform(0.82, 1.2)))
    for y in range(8):
        for x in range(32):
            c = "#2E4258" if y < 3 else "#5E7A90" if y < 5 else "#D5DDE0"
            a.px(x, 16 + y, shade(hexc(c), a.rng.uniform(0.93, 1.07)))
    for (x, y, c) in ((21, 19, "#F4F6F4"), (22, 19, "#16181C"), (21, 20, "#F4F6F4"), (22, 20, "#16181C"), (14, 20, "#33465A"), (14, 21, "#33465A"), (14, 22, "#8A9AA4")):
        a.px(x, y, hexc(c))
    a.flat(0, 24, 16, 32, "#E9B7A4", 0.04)
    for x in range(2, 14, 3):
        for y in range(25, 31):
            a.px(x + (y % 2), y, hexc("#F4D6C8"))
    a.flat(6, 26, 10, 30, "#9B2C2C", 0.06)
    for y in range(16):
        for x in range(16):
            a.px(32 + x, 16 + y, shade(hexc("#DDE9EE"), a.rng.choice((0.86, 1.0, 1.08, 1.12))))
    paper = hexc("#F2E9D6")
    a.flat(48, 16, 64, 32, paper, 0.015)
    for k in range(16):
        for d in (7, 8):
            a.px(48 + d, 16 + k, shade(hexc("#B5433A"), 1.1 if d == 7 else 0.85))
            a.px(48 + k, 16 + d, shade(hexc("#B5433A"), 1.1 if d == 7 else 0.85))
    for (x, y) in ((5, 6), (6, 5), (5, 5), (10, 6), (9, 5), (10, 5), (5, 10), (10, 10)):
        a.px(48 + x, 16 + y, hexc("#D8675C"))
    a.flat(32, 32, 48, 40, shade(paper, 0.94), 0.02)
    for k in range(8):
        a.px(39, 32 + k, hexc("#B5433A"))
        a.px(40, 32 + k, hexc("#8E322B"))
    a.flat(0, 32, 16, 48, "#EDE8DC", 0.015)
    for x in range(1, 15):
        a.px(x, 33, hexc("#2E2E33"))
        a.px(x, 34, hexc("#2E2E33")) if x % 3 else None
        for y in (37, 39, 41, 43, 45):
            a.px(x, y, hexc("#8C8A84")) if x not in (7, 8) and (x * 5 + y) % 7 else None
    for y in range(37, 42):
        for x in range(9, 15):
            a.px(x, y, shade(hexc("#9AA7AE"), a.rng.uniform(0.8, 1.15)))
    a.flat(16, 32, 32, 40, "#C9CED1", 0.04)
    a.flat(16, 40, 32, 48, "#F7F5EF", 0.015)
    for y in range(41, 48, 2):
        for x in range(16, 32):
            a.px(x, y, hexc("#DAD6CA"))
    a.save("tavola")


# ------------------------------------------------------------------ the goods in the shop windows
def stand(a, x, floor, rows, palette):
    """A little thing standing on the shelf: its drawing by hand, the last row on the floor."""
    a.lines(rows, x, floor - len(rows), palette)


SHIRT = ["...h...", "..h.h..", ".ss.ss.", "sssssss", "s.sss.s", "..sss..", "..sts..", "..sss..", "..sts..", "..sss.."]
DRESS = ["..h.h..", "..sss..", "..sts..", "..sss..", "...s...", "..sts..", ".sssss.", ".stsss.", "sssssts", "sssssss"]
BUST = ["..bb..", "..bb..", ".rbbr.", "bbrrbb", "bbbbbb", "bbbbbb", ".bbbb."]
CAKE = ["..rgo..", ".wwwww.", "wgwgwgw", "wwwwwww", "...s...", "...s...", "..sss.."]
CANNOLI = ["wccccw", "wdcdcw"]
LOAF = [".lll.", "lolol", "lllll"]
PINE = ["..g..", ".gdg.", "gdgdg", "dgdgd", "gdgdg", ".gdg.", "..d..", ".ggg."]
PLATE = ["..bbb..", ".bwwwb.", "bwyyywb", "bwyoywb", "bwyyywb", ".bwwwb.", "..bbb.."]
TELE = ["kkkkkkkkk", "kdddddddk", "kdlddddsk", "kldddddsk", "kddddddsk", "kkkkkkkkk", "..k...k.."]
RADIO = ["....a..", "...a...", "wwwwwww", "wggwoow", "wggwoow", "wwwwwww"]
TIN = ["ccc", "cwc", "ccc"]
PAINT = ["ttttt", "ccccc", "cwwwc", "cwwwc", "ccccc"]
HAMMER = ["kkkk.", ".kw..", "..w..", "..w..", "..w..", "..w.."]
SAW = ["....oo", "....oo", "sssss.", "sssss.", ".s.s.."]
CARD = ["wwwwwww", "wkkkkkw", "wwwwwww", "wkkk.kw", "wkk.kkw", "wwwwwww", "...k..."]
BOX = ["wwwww", "wwgww", "wgggw", "wwgww", "ccccc"]
FLASK = ["cc", "cc", "wc", "wc"]


def bottle(a, x, floor, colour, high):
    c = hexc(colour)
    for y in range(floor - high, floor):
        neck = y < floor - high + 3
        a.px(x, y, shade(c, 1.2 if not neck else 0.9))
        if not neck:
            a.px(x + 1, y, shade(c, 0.78))
    for dx in range(2):
        a.px(x + dx, floor - high // 2, hexc("#EFE7D2"))


def merce(name):
    """
    32x48, what is seen in a shop window, its ground transparent:
      (0,0)-(16,16)   what stands at the back   (0,16)-(16,32)  what lies in front   (0,32)-(16,48)  the cloth or the board under it
      (16,0)-(32,35)  what closes the window behind: the blinds of an office, the lace of a trattoria
    """
    a = Sheet(32, 48, 2300 + sum(map(ord, name)))
    rng, back, front = a.rng, 16, 32
    cloth = {"libri": "#A67C50", "vestiti": "#E9E4D8", "dolci": "#F2EFE6", "pane": "#B98B55", "fiori": "#6C8A58", "frutta": "#8E6B43", "gioielli": "#27406B",
             "bottiglie": "#7A5638", "farmacia": "#EEF2F0", "attrezzi": "#7F868B", "elettro": "#DADCDD", "tende": "#E3E0D8", "tendina": "#E9E1CF", "ceramiche": "#D9C9A6", "vera": "#EAE3D2"}[name]
    a.flat(0, 32, 16, 48, cloth, 0.03)
    if name == "vera":
        # nothing for sale is painted here: a shelf of glass, and behind it a cloth in folds
        for y in range(16):
            for x in range(16):
                a.px(x, y, shade(hexc("#BFD6CF" if y in (0, 15) else "#DCE9E4"), 1.06 if (x + y) % 9 < 2 else 0.98))
        for y in range(35):
            for x in range(16, 32):
                fold = (1.0, 0.95, 0.9, 0.96)[x % 4]
                a.px(x, y, shade(hexc("#D8CBAF"), fold * (1.06 - 0.004 * y) * (1 + rng.uniform(-0.015, 0.015))))
        a.save("merce_" + name)
        return
    if name == "libri":
        x = 1
        while x < 15:
            c, wide, high = hexc(rng.choice(BOOKS)), rng.choice((1, 2, 2)), rng.choice((8, 9, 10, 11))
            for k in range(min(wide, 15 - x)):
                for y in range(back - high, back):
                    a.px(x + k, y, shade(c, (1.14 if k == 0 else 0.82) if y not in (back - high + 2, back - 3) else 1.5))
            x += wide
        for k, x in enumerate((1, 6, 11)):
            c = hexc(("#8C2F2B", "#2F4F6F", "#C9A24B")[k])
            for y in range(front - 6, front):
                for dx in range(4):
                    a.px(x + dx, y, shade(c, 1.1 if y < front - 5 else 0.95))
            for dx in range(1, 3):
                a.px(x + dx, front - 4, hexc("#EFE7D2"))
    elif name == "vestiti":
        stand(a, 0, back, SHIRT, {"h": "#8A8F94", "s": "#4F7FA3", "t": "#DCE6EC"})
        stand(a, 8, back, DRESS, {"h": "#8A8F94", "s": "#B5433A", "t": "#E9C9C0"})
        for k, x in enumerate((1, 6, 11)):
            for j, c in enumerate((("#E9E4D8", "#5E8A55", "#C9A24B"), ("#2F4F6F", "#D8CDB2", "#8C2F2B"), ("#3A2A1E", "#3A2A1E"))[k]):
                for dx in range(4):
                    a.px(x + dx, front - 1 - j, shade(hexc(c), 1.1 if dx < 2 else 0.88))
    elif name == "dolci":
        stand(a, 0, back, CAKE, {"w": "#F4F1E6", "g": "#7FB56A", "r": "#C9302C", "o": "#E58A2C", "s": "#C4C9CC"})
        stand(a, 9, back - 2, CAKE, {"w": "#8A5A34", "g": "#F0E2BE", "r": "#F4F1E6", "o": "#F4F1E6", "s": "#C4C9CC"})
        for k, x in enumerate((1, 9)):
            stand(a, x, front, CANNOLI + CANNOLI, {"w": "#F6F2E4", "c": "#B4733A", "d": "#8F5626"})
    elif name == "pane":
        for k, x in enumerate((0, 5, 10)):
            stand(a, x, back, LOAF + LOAF, {"l": ("#C98A45", "#B87433", "#D29A58")[k], "o": "#E9C58C"})
            for dx in range(5):
                a.px(x + dx, back - 1, hexc("#8E6B43"))
        for k, x in enumerate((1, 6, 11)):
            stand(a, x, front, LOAF, {"l": ("#D29A58", "#C98A45", "#B87433")[k], "o": "#F0D6A4"})
    elif name == "fiori":
        for x in range(1, 15):
            for y in range(back - 11, back - 2):
                if rng.random() < 0.72 - abs(x - 8) * 0.03:
                    a.px(x, y, shade(hexc("#4C7A3E"), rng.uniform(0.75, 1.2)))
        for _ in range(17):
            a.px(rng.randrange(1, 15), back - rng.randrange(5, 12), hexc(rng.choice(("#E85A7A", "#F4F1E6", "#E9C23C", "#B05AC0", "#E5662C"))))
        for x in range(4, 12):
            for y in range(back - 3, back):
                a.px(x, y, shade(hexc("#B5652F"), 1.1 if x < 7 else 0.85))
        for k, x in enumerate((1, 6, 11)):
            stand(a, x, front, [".rgr", "grgg", "tttt", ".tt."], {"g": "#5E8A45", "r": ("#D8322C", "#F0A0B0", "#F4F1E6")[k], "t": "#B5652F"})
    elif name == "frutta":
        for y0, colours in ((back, ("#E58A2C", "#E9CF3E")), (front, ("#C9302C", "#5B2F55"))):
            for half in range(2):
                c = hexc(colours[half])
                for x in range(1 + 7 * half, 7 + 7 * half):
                    for y in range(y0 - 6, y0 - 2):
                        a.px(x, y, shade(c, (1.2, 0.86, 1.02)[(x + y * 2) % 3]))
                for x in range(half * 7 + 1, half * 7 + 8):
                    for y in range(y0 - 2, y0):
                        a.px(x, y, shade(hexc("#C9A069"), 1.08 if y == y0 - 2 else 0.8))
    elif name == "gioielli":
        for x, c in ((0, "#C8392F"), (6, "#D9B44A"), (11, "#C8392F")):
            stand(a, x - (1 if x == 11 else 0), back, BUST, {"b": "#31507F", "r": c})
        for x in range(1, 15):
            for y in (front - 3, front - 2, front - 1):
                a.px(x, y, shade(hexc("#31507F"), 1.15 if y == front - 3 else 0.85))
        for k, x in enumerate(range(2, 15, 2)):
            a.px(x, front - 3, hexc(("#D8453A", "#E9C864", "#F1B9A6")[k % 3]))
            a.px(x, front - 2 if k % 2 else front - 4, hexc(("#D8453A", "#E9C864", "#F1B9A6")[(k + 1) % 3]))
    elif name == "bottiglie":
        for k, x in enumerate(range(1, 15, 2)):
            bottle(a, x, back, BOTTLES[(k * 3) % len(BOTTLES)], 9 + (k * 5) % 4)
        for k, x in enumerate((0, 4, 8, 12)):
            stand(a, x, front, TIN if k % 2 else TIN + TIN, {"c": ("#C9302C", "#3F7FA5", "#D9A93A", "#5E8A45")[k], "w": "#F1EAD6"})
    elif name == "farmacia":
        for k, x in enumerate((0, 5, 10)):
            stand(a, x, back - 5, BOX, {"w": "#F4F6F4", "g": ("#2F9E54", "#C9302C", "#3F7FB5")[k], "c": "#C4D6CE"})
            stand(a, x, back, BOX, {"w": "#E9F1EC", "g": ("#3F7FB5", "#2F9E54", "#D9A93A")[k], "c": "#A9C4B6"})
        for k, x in enumerate((1, 4, 7, 10, 13)):
            stand(a, x, front, FLASK, {"c": ("#8C5A2B", "#3F7FB5", "#5E8A55", "#8C5A2B", "#C9302C")[k], "w": "#F1EAD6"})
    elif name == "attrezzi":
        stand(a, 1, back - 5, HAMMER, {"k": "#3A3D40", "w": "#B5803F"})
        stand(a, 8, back - 5, SAW, {"o": "#C9702C", "s": "#B9BEC2"})
        for k, x in enumerate((0, 5, 10)):
            stand(a, x, back, PAINT, {"t": "#C4C9CC", "c": ("#C9302C", "#3F7FA5", "#E9C23C")[k], "w": "#F1EAD6"})
        for k, x in enumerate((1, 5, 9, 13)):
            stand(a, x, front, [".ss.", "s..s", "yyyy", "ykky"][:4] if k % 2 == 0 else ["kk", "kk", "ss", "ss"], {"s": "#C4C9CC", "y": "#C9A44F", "k": "#3A3D40"})
    elif name == "elettro":
        stand(a, 0, back, TELE, {"k": "#26282B", "d": "#2F4A5E", "l": "#8FB6CC", "s": "#1E3242"})
        stand(a, 9, back, RADIO, {"a": "#C4C9CC", "w": "#C9702C", "g": "#3A2A1E", "o": "#EFE7D2"})
        for k, x in enumerate((1, 5, 9, 13)):
            stand(a, x, front, ["kk", "ds", "dd", "kk"], {"k": "#26282B", "d": ("#4F7FA3", "#5E8A55", "#B5433A", "#8A5A8E")[k], "s": "#CFE3EC"})
    elif name == "ceramiche":
        stand(a, 0, back, PINE, {"g": "#3F8A5E", "d": "#2C6A46"})
        stand(a, 5, back - 1, PLATE, {"b": "#2F5FA0", "w": "#F4F1E6", "y": "#E9C23C", "o": "#E5822C"})
        stand(a, 11, back, PINE, {"g": "#E9C23C", "d": "#C99A2C"})
        for k, x in enumerate((1, 6, 11)):
            stand(a, x, front, ["b.b.", "bwwb", "bywb", ".bb."], {"b": ("#2F5FA0", "#3F8A5E", "#C9572C")[k], "w": "#F4F1E6", "y": "#E9C23C"})
    elif name == "tende":
        for x in range(16, 32):
            if x % 4 == 3:
                continue
            for y in range(0, 35):
                a.px(x, y, shade(hexc("#E3E0D8"), (1.05, 0.97, 0.86)[x % 4] * (0.8 if y in (0, 34) else 1)))
    else:
        assert name == "tendina", name
        for x in range(16, 32):
            a.px(x, 12, hexc("#C9A44F"))
            a.px(x, 13, hexc("#8F6F2C"))
            for y in range(14, 35):
                hole = (x + y) % 6 == 0 and (x - y) % 6 == 0 or y in (30, 33) and x % 2 == 0
                if not hole:
                    a.px(x, y, shade(hexc("#F4F0E6"), 1.04 - 0.11 * (x % 4 == 3) - 0.04 * (x % 4 == 1)))
            if x % 3 == 0:
                a.clear(x, 34) if hasattr(a, "clear") else None
        stand(a, 1, front, CARD, {"w": "#F6F2E4", "k": "#6A4830"})
        bottle(a, 10, front, "#8FA23C", 8)
        bottle(a, 13, front, "#7A3B1E", 7)
    a.save("merce_" + name)


MERCI = ("libri", "vestiti", "dolci", "pane", "fiori", "frutta", "gioielli", "bottiglie", "farmacia", "attrezzi", "elettro", "ceramiche", "tende", "tendina", "vera")


if __name__ == "__main__":
    bar()
    alimentari()
    for fruit in FRUIT:
        frutta(fruit)
    vestiti()
    ufficio()
    chiesa()
    for dish in DISHES:
        piatti(dish)
    tavola()
    for name in MERCI:
        merce(name)
    print("done")
