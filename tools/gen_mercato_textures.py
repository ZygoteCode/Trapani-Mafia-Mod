#!/usr/bin/env python3
"""
Textures of what is put up in the streets for a day and taken away (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 4.5, and the
events of the day, NC-17 and NC-19): the stalls of the Thursday market and their umbrellas, the calia e simenza of the feasts, the
newsstand, the kiosk, the huts of the Christmas market, the stage of a concert, the barriers of the road works. Drawn here pixel by
pixel, deterministic, for the models of tools/gen_mercato.py. No brands, no real names, no real papers.

    python tools/gen_mercato_textures.py
"""
import math

import gen_botteghe_textures as shops
from gen_arredi_textures import hexc, shade
from gen_interni_textures import Sheet

GOODS = ("frutta", "verdura", "formaggi", "olive", "dolciumi", "scarpe", "casalinghi", "giocattoli", "souvenir")
HUNG = ("abiti", "borse", "stoffe")
UMBRELLAS = {"bianco": ("#F1EDE2", "#E2DCCB"), "verde": ("#3F7A55", "#EFE9D8"), "rosso": ("#B5392F", "#EFE9D8"), "azzurro": ("#4F87AE", "#EFE9D8")}


# letters that three pixels cannot hold, or that need only one
WIDE = {"M": ["x...x", "xx.xx", "x.x.x", "x...x", "x...x"], "N": ["x..x", "xx.x", "x.xx", "x..x", "x..x"], "I": ["x"] * 5}


def sign(a, text, x0, x1, y, colour):
    """A word in the middle of a board."""
    glyphs = [WIDE.get(ch) or ["".join(shops.FONT[ch][3 * r:3 * r + 3]) for r in range(5)] for ch in text]
    x = x0 + (x1 - x0 - sum(len(g[0]) + 1 for g in glyphs) + 1) // 2
    for g in glyphs:
        for dy, row in enumerate(g):
            for dx, ch in enumerate(row):
                if ch == "x":
                    a.px(x + dx, y + dy, hexc(colour))
        x += len(g[0]) + 1


def ball(a, cx, cy, r, colour, light=1.2):
    """Something round seen from above, lit from the north-west."""
    for y in range(-3, 4):
        for x in range(-3, 4):
            d = math.hypot(x, y)
            if d <= r:
                a.px(cx + x, cy + y, shade(colour, light - 0.13 * d - 0.07 * (x + y)))


def mercato():
    """
    128x64:
      (0,0)-(16,16) pine boards   (16,0)-(32,16) the slats of a crate, gaps and all   (32,0)-(48,16) galvanised steel   (48,0)-(64,16) polystyrene
      (64,0)-(96,12) the board CALIA E SIMENZA   (96,0)-(128,12) a string of bulbs, nothing round it
      (0,16)-(80,32) five sacks from above: chickpeas, pumpkin seeds, peanuts, hazelnuts, sugared almonds   (80,16)-(96,32) paper cones
      (96,16)-(112,32) the grille of a loudspeaker   (112,16)-(128,32) black wood
      (0,32)-(32,42) a barrier, red and white   (32,32)-(48,48) a traffic cone   (48,32)-(80,64) the triangle of the road works
      (80,32)-(96,48) the floor of the stage   (96,32)-(112,48) its black cloth   (112,32)-(128,48) a lattice of aluminium
      (0,48)-(16,64) an amber lamp   (16,48)-(32,64) earth   (32,48)-(48,64) the scale of the fishmonger
    """
    a = Sheet(128, 64, 3101)
    pine = hexc("#C9A876")
    a.wood(0, 0, 16, 16, pine)
    for x in (5, 11):
        for y in range(16):
            a.px(x, y, shade(pine, 0.72))
    for y in range(16):
        for x in range(16, 32):
            if y % 5 != 4:
                a.px(x, y, shade(hexc("#D3B688"), (1.1 if y % 5 == 0 else 0.96) + a.rng.uniform(-0.04, 0.04)))
            elif x in (17, 24, 30):
                a.px(x, y, shade(hexc("#B5935F"), 0.9))
    a.flat(32, 0, 48, 16, "#AEB4B8", 0.03)
    for y in range(16):
        a.px(34, y, hexc("#D6DBDE"))
        a.px(45, y, hexc("#858C91"))
    white = hexc("#F1F1EC")
    a.flat(48, 0, 64, 16, white, 0.014)
    a.rim(48, 0, 64, 16, white, 1.03, 0.82)
    a.flat(64, 0, 96, 12, "#F0C24A", 0.02)
    a.rim(64, 0, 96, 12, "#C9902A", 1.1, 0.8)
    sign(a, "CALIA", 64, 96, 1, "#A12C28")
    sign(a, "SIMENZA", 64, 96, 6, "#2F5E3A")
    for x in range(96, 128):
        sag = round(2.2 - 2.2 * ((x - 112) / 16.0) ** 2)
        a.px(x, 1 + sag, hexc("#2E2E33"))
        if x % 4 == 1:
            c = hexc(("#FFE7A0", "#FF9A5A", "#FFD36B", "#FFB0A0")[x // 4 % 4])
            for dy, k in ((1, 1.0), (2, 1.08), (3, 0.9)):
                a.px(x, 1 + sag + dy, shade(c, k))
                a.px(x + 1, 1 + sag + dy, shade(c, k * 0.9))
    for k, (base, dark, size) in enumerate((("#D9B878", "#A98444", 1.0), ("#E9E0BE", "#A9AC7E", 0.8), ("#C99A5A", "#8E6230", 1.2), ("#A8693A", "#6E4020", 1.1), ("#F2E4E4", "#E39AA8", 1.1))):
        x0 = 16 * k
        a.flat(x0, 16, x0 + 16, 32, "#B59B6C", 0.05)  # the rolled edge of the sack
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if d < 6.9:
                    speck = a.rng.random()
                    c = hexc(base) if speck > 0.36 else hexc(dark)
                    a.px(x0 + x, 16 + y, shade(c, 1.12 - 0.02 * d - 0.012 * (x + y) + a.rng.uniform(-0.07, 0.07) * size))
                elif d < 7.8:
                    a.px(x0 + x, 16 + y, hexc("#8A7247"))
    a.flat(80, 16, 96, 32, "#8E6B43", 0.04)
    for row in range(2):
        for k in range(4):
            x0, y0 = 81 + 4 * k, 17 + 8 * row
            for y in range(6):
                for x in range(3):
                    if not (y > 3 and x != 1):
                        a.px(x0 + x, y0 + y, shade(hexc("#EFE2C4" if (k + row) % 2 else "#D9C49A"), (1.08, 0.98, 0.84)[x]))
            a.px(x0 + 1, y0, hexc("#C99A5A"))
    a.flat(96, 16, 112, 32, "#26282C", 0.05)
    for cx, cy, r in ((104, 20, 2.6), (104, 27, 4.4)):
        for y in range(-5, 6):
            for x in range(-5, 6):
                d = math.hypot(x, y)
                if d <= r:
                    a.px(cx + x, cy + y, shade(hexc("#4A4E55"), 1.2 if d > r - 1 else 0.6 if d < 1 else 0.85))
    a.flat(112, 16, 128, 32, "#2E2F33", 0.05)
    a.rim(112, 16, 128, 32, "#4A4C52", 1.2, 0.6)
    for y in range(10):
        for x in range(32):
            c = hexc("#C0332B") if (x + y) // 5 % 2 else hexc("#F0EEE8")
            a.px(x, 32 + y, shade(c, 1.06 if y == 0 else 0.8 if y == 9 else 1 + a.rng.uniform(-0.03, 0.03)))
    for y in range(16):
        half = 1.5 + y * 0.36
        for x in range(16):
            if abs(x - 7.5) <= half:
                c = hexc("#F0EEE8") if y in (4, 5, 6, 10, 11) else hexc("#E5662C")
                a.px(32 + x, 32 + y, shade(c, 1.12 - 0.03 * x))
    # the triangle: white, its red border, a man with a shovel and his heap
    for y in range(32):
        half = y * 0.5
        for x in range(32):
            d = half - abs(x - 15.5)
            if 2 <= y < 31 and d >= 0:
                edge = d < 3.2 or y > 27
                a.px(48 + x, 32 + y, shade(hexc("#C0332B" if edge else "#F4F2EC"), 1.0 + a.rng.uniform(-0.02, 0.02)))
    a.lines(["...kk.....", "...kk.....", "..kkk.....", ".kkkk.....", ".k.kkk....", ".k.kk.k...", "...kk..k..", "..kkkk..k.", "..k..k..kk", ".kk..kk.kk"], 57, 48, {"k": "#26282C"})
    for k in range(4):
        for x in range(57 + 8 - k, 57 + 11 - k // 2):
            a.px(x, 57 + k - 1 if k else 57, hexc("#26282C"))
    a.wood(80, 32, 96, 48, "#3F3A36", "x")
    for y in (35, 39, 43, 47):
        for x in range(80, 96):
            a.px(x, y, hexc("#26221F"))
    for y in range(32, 48):
        for x in range(96, 112):
            a.px(x, y, shade(hexc("#232428"), 1 + 0.35 * math.sin(x * 1.4) + a.rng.uniform(-0.04, 0.04)))
    alu = hexc("#C4C9CD")
    for y in range(16):
        for x in range(16):
            if x in (0, 1, 14, 15) or abs((x - 1) % 13 - (y % 13)) < 1 or abs((x - 1) % 13 - (12 - y % 13)) < 1:
                a.px(112 + x, 32 + y, shade(alu, 1.1 if x in (0, 14) else 0.85))
    a.flat(0, 48, 16, 64, "#F2A33C", 0.03)
    for y in range(48, 64, 3):
        for x in range(16):
            a.px(x, y, hexc("#FFD07A"))
    a.noise(16, 48, 32, 64, hexc("#8A6B4A"), 0.12, [hexc("#A58A66"), hexc("#6E5236"), hexc("#B5A587")], 0.2)
    a.flat(32, 48, 48, 64, "#C6CBCE", 0.02)
    for y in range(-6, 7):
        for x in range(-6, 7):
            d = math.hypot(x, y)
            if d <= 6:
                a.px(40 + x, 56 + y, hexc("#F4F2EC") if d < 5 else hexc("#8C9498"))
    for k in range(12):
        t = k * math.pi / 6
        a.px(round(40 + 4 * math.sin(t)), round(56 - 4 * math.cos(t)), hexc("#3A3D40"))
    for k in range(4):
        a.px(40 + k, 56 - k // 2, hexc("#C0332B"))
    a.save("mercato")


def merce_banco(name):
    """
    32x48, one for each trade of the market:
      (0,0)-(32,16)  the goods on the stall from above, in four crates by two   (0,16)-(32,22)  the same seen from the front, their tops against nothing
      (0,24)-(32,38) the cloth that hangs before it   (0,40)-(32,48)  price tags
    """
    a = Sheet(32, 48, 3200 + sum(map(ord, name)))
    rng = a.rng
    cloth = {"frutta": "#3F7A55", "verdura": "#4F8A4A", "formaggi": "#C9A24B", "olive": "#6B6A3A", "dolciumi": "#C4435A", "scarpe": "#4A5C78", "casalinghi": "#B5652F", "giocattoli": "#3D7BB5", "souvenir": "#2F6FA8"}[name]
    crates = {
        "frutta": ("#E58A2C", "#E9CF3E", "#C9302C", "#E9B4A0", "#8FB04A", "#5B2F55", "#E0A23C", "#D8573A"),
        "verdura": ("#7FA04A", "#5B2F55", "#C9302C", "#E5762C", "#EDE9D6", "#3F6B35", "#9CBF5A", "#B5C98A"),
        "formaggi": ("#EBDDB0", "#D9B25A", "#F4EFDF", "#C98A45", "#E9D08A", "#B5743A", "#F2E4BC", "#D9C49A"),
        "olive": ("#7A8A3A", "#3A2E3A", "#8C2F2B", "#A9AC5E", "#5E6B2E", "#C9A24B", "#2E2A26", "#94A04A"),
        "dolciumi": ("#E85A7A", "#F0E2BE", "#7A4A2E", "#E9C23C", "#8FC0D8", "#B05AC0", "#F4F1E6", "#C98A45"),
        "scarpe": ("#2E2A26", "#8C5A34", "#B5392F", "#EDEAE2", "#3F5A7A", "#C9A07A", "#4A4C52", "#E0D8C4"),
        "casalinghi": ("#C4C9CC", "#B5652F", "#E9E4D8", "#3F7FA5", "#D9A93A", "#8C9498", "#C0332B", "#F1EDE2"),
        "giocattoli": ("#E9C23C", "#3F7FB5", "#C9302C", "#5E9A55", "#E58A2C", "#B05AC0", "#F4F1E6", "#48B0B8"),
        # painted plates, coral, jars of salt, little boats, tiles, magnets
        "souvenir": ("#F4F1E6", "#D8483C", "#F7F7F2", "#3F7FB5", "#E9C23C", "#D8483C", "#4F9AA8", "#F1EDE2"),
    }[name]
    for k, tint in enumerate(crates):
        c, x0, y0 = hexc(tint), k % 4 * 8, k // 4 * 8
        a.flat(x0, y0, x0 + 8, y0 + 8, shade(c, 0.5), 0.05)
        a.rim(x0, y0, x0 + 8, y0 + 8, "#B5935F", 1.12, 0.72)
        if name in ("frutta", "dolciumi", "olive"):
            r = 1.1 if name == "olive" else 1.5
            step = 2 if name == "olive" else 3
            for cy in range(y0 + 2, y0 + 7, step):
                for cx in range(x0 + 2 + (cy // step) % 2, x0 + 7, step):
                    ball(a, cx, cy, r if cx < x0 + 6 else 1, c)
            a.rim(x0, y0, x0 + 8, y0 + 8, "#B5935F", 1.12, 0.72)
        elif name == "verdura":
            for _ in range(26):
                x, y = rng.randrange(1, 7), rng.randrange(1, 7)
                a.px(x0 + x, y0 + y, shade(c, rng.uniform(0.75, 1.3)))
            for _ in range(5):
                a.px(x0 + rng.randrange(1, 7), y0 + rng.randrange(1, 7), hexc("#4F8A3A"))
        elif name == "formaggi":
            for cy, cx, r in ((2, 2, 2.4), (5, 5, 2.4), (5, 1, 1.4), (1, 6, 1.4)):
                for y in range(1, 7):
                    for x in range(1, 7):
                        d = math.hypot(x - cx, y - cy)
                        if d <= r:
                            a.px(x0 + x, y0 + y, shade(c, 1.08 if d < r - 1 else 0.82))
        elif name == "scarpe":
            for side, cx in ((0, 1), (1, 4)):
                for y in range(1, 7):
                    wide = 2 if 1 < y < 6 else 1
                    for x in range(wide):
                        a.px(x0 + cx + x, y0 + y, shade(c, (1.15 if y < 4 else 0.85) - 0.1 * side))
                a.px(x0 + cx, y0 + 5, shade(c, 0.5))
        elif name == "souvenir":
            kind = k % 4
            if kind == 0:  # plates of ceramic, yellow and blue round the middle
                for cy, cx in ((2, 2), (5, 5), (2, 6), (6, 2)):
                    ball(a, cx, cy, 1.6, hexc("#F4F1E6"))
                    a.px(x0 + cx, y0 + cy, hexc("#2F6FA8" if cx < 4 else "#E0A23C")) if 0 < cx < 7 and 0 < cy < 7 else None
            elif kind == 1:  # coral on dark velvet
                a.flat(x0 + 1, y0 + 1, x0 + 7, y0 + 7, "#24283A", 0.04)
                for x, y in ((2, 6), (2, 5), (3, 4), (2, 3), (4, 3), (4, 2), (5, 5), (5, 4), (6, 3), (3, 2)):
                    a.px(x0 + x, y0 + y, shade(hexc("#D8483C"), rng.uniform(0.85, 1.2)))
            elif kind == 2:  # jars of salt with a cork
                for cx in (1, 4):
                    for y in range(1, 7):
                        for x in range(2):
                            a.px(x0 + cx + x, y0 + y, hexc("#B98B55") if y == 1 else shade(hexc("#F7F7F2"), 1.04 - 0.05 * x - 0.02 * y))
            else:  # painted tiles, and a little boat
                for y in range(1, 7):
                    for x in range(1, 7):
                        a.px(x0 + x, y0 + y, hexc(("#2F6FA8", "#F4F1E6", "#E9C23C")[(x // 2 + y // 2) % 3]))
        else:
            for _ in range(5):
                x, y, u, v = rng.randrange(1, 5), rng.randrange(1, 5), rng.randrange(2, 4), rng.randrange(2, 4)
                tone = hexc(rng.choice(crates))
                for dy in range(v):
                    for dx in range(u):
                        if x + dx < 7 and y + dy < 7:
                            a.px(x0 + x + dx, y0 + y + dy, shade(tone, 1.15 if dy == 0 or dx == 0 else 0.86))
        # from the front: the tops of the heaps
        for x in range(8):
            high = 2 + (x * 3 + k * 5) % 3 + (1 if 1 < x < 6 else 0)
            if k >= 4:
                for y in range(min(6, high)):
                    a.px(x0 + x, 21 - y, shade(c, 0.8 + 0.09 * y + rng.uniform(-0.05, 0.05)))
    c, pale = hexc(cloth), hexc("#EFE9D8")
    for y in range(24, 38):
        for x in range(32):
            stripe = c if x // 4 % 2 == 0 else pale
            a.px(x, y, shade(stripe, 1.02 + 0.07 * math.sin(x * 0.9) - 0.012 * (y - 24) + rng.uniform(-0.02, 0.02)))
    for x in range(32):
        a.px(x, 24, shade(c, 0.8))
    for k in range(4):
        a.flat(8 * k, 40, 8 * k + 7, 46, "#F4F1E6", 0.01)
        a.rim(8 * k, 40, 8 * k + 7, 46, "#C9302C" if k % 2 else "#2E2E33", 1, 1)
        shops.write(a, "1" if k % 2 else "2", 8 * k + 2, 40, "#C9302C")
    a.save("merce_banco_" + name)


def merce_appesa(name):
    """
    32x48, the stalls where the goods hang from a rail:
      (0,0)-(32,22)  what hangs, against nothing   (0,24)-(32,38)  the cloth of the table   (0,40)-(32,48)  what lies folded on it from above
    """
    a = Sheet(32, 48, 3300 + sum(map(ord, name)))
    rng = a.rng
    palette = {"abiti": ("#B5433A", "#3F6B8C", "#E9C23C", "#5E8A55", "#E9E4D8", "#7A4A78"), "borse": ("#7A4A2E", "#2E2A26", "#B5652F", "#C9A07A", "#8C2F2B", "#3F5A7A"),
               "stoffe": ("#C9A24B", "#8C2F2B", "#3F7A78", "#E0D8C4", "#4A5C8C", "#B5652F")}[name]
    if name == "abiti":
        for k in range(8):
            c, x0, long = hexc(palette[(k * 5) % 6]), 4 * k, 13 + (k * 7) % 8
            a.px(x0 + 2, 0, hexc("#8A8F94"))
            for y in range(1, 1 + long):
                wide = 2 if y < 3 else 4 if y < 5 or y > 12 else 3
                for x in range(wide):
                    a.px(x0 + (4 - wide) // 2 + x, y, shade(c, (1.14, 1.0, 0.9, 0.78)[x] * (1.1 if (y + k) % 6 == 0 and k % 3 == 0 else 1)))
    elif name == "borse":
        for k in range(5):
            c, x0, high = hexc(palette[k]), 1 + 6 * k, 6 + k % 2 * 2
            for y in range(1, 6):
                a.px(x0 + 1, y, shade(c, 0.8))
                a.px(x0 + 3, y, shade(c, 0.8))
            for y in range(6, 6 + high):
                for x in range(5):
                    a.px(x0 + x, y, shade(c, (1.15 if y == 6 else 0.98) - 0.05 * x))
            a.px(x0 + 2, 8, hexc("#D9B44A"))
    else:
        for k in range(4):
            c, other, x0 = hexc(palette[k]), hexc(palette[(k + 2) % 6]), 8 * k
            for y in range(1, 21):
                for x in range(7):
                    motif = (x + y) % 5 == 0 if k % 2 else y % 6 in (0, 1)
                    a.px(x0 + x, y, shade(other if motif else c, 1.05 + 0.08 * math.sin(x * 1.3) + rng.uniform(-0.02, 0.02)))
            for x in range(0, 7, 2):
                a.px(x0 + x, 21, shade(c, 0.8))
    c = hexc({"abiti": "#4A5C78", "borse": "#6B4C3A", "stoffe": "#8C2F2B"}[name])
    for y in range(24, 38):
        for x in range(32):
            a.px(x, y, shade(c, 1 + 0.1 * math.sin(x * 0.8) - 0.01 * (y - 24) + rng.uniform(-0.02, 0.02)))
    for k in range(4):
        for row in range(2):
            t = hexc(palette[(k * 2 + row) % 6])
            a.flat(8 * k, 40 + 4 * row, 8 * k + 7, 44 + 4 * row - 1, t, 0.04)
            a.rim(8 * k, 40 + 4 * row, 8 * k + 7, 44 + 4 * row - 1, t, 1.2, 0.75)
    a.save("merce_appesa_" + name)


def ombrellone(name):
    """64x32: (0,0)-(40,21) one of the four gores of the canopy, a triangle; (0,24)-(40,28) its valance; (48,0)-(64,32) the pole."""
    a = Sheet(64, 32, 3400 + sum(map(ord, name)))
    cloth, other = (hexc(c) for c in UMBRELLAS[name])
    for y in range(21):
        half = (y + 1) * 20 / 21.0
        for x in range(40):
            d = x + 0.5 - 20
            if abs(d) <= half:
                # two gores to a side, the seam down the middle
                gore = cloth if (d < 0) == (name != "bianco") else other
                a.px(x, y, shade(gore, 1.05 - 0.01 * y + (0.08 if abs(d) > half - 1 else 0) - (0.14 if abs(d) < 0.6 else 0) + a.rng.uniform(-0.02, 0.02)))
    for y in range(24, 28):
        for x in range(40):
            if y < 27 or x % 5 in (1, 2, 3):
                a.px(x, y, shade(cloth if x // 5 % 2 else other, 0.95))
    a.flat(48, 0, 64, 32, "#C9CED2", 0.03)
    for y in range(32):
        a.px(50, y, hexc("#EEF1F3"))
        a.px(60, y, hexc("#9AA0A4"))
    a.save("ombrellone_" + name)


def edicola():
    """
    64x64, the newsstand: (0,0)-(16,48) a green panel with its moulding   (16,0)-(48,24) papers and magazines hung in rows
      (48,0)-(64,24) more of them, a column   (16,24)-(48,32) the board GIORNALI   (16,32)-(48,48) the counter with the piles from above
      (48,24)-(64,40) the roof of sheet iron   (0,48)-(32,64) postcards   (32,48)-(64,64) a pane
    """
    a = Sheet(64, 64, 3501)
    green = hexc("#2F4B3A")
    a.flat(0, 0, 16, 48, green, 0.03)
    a.rim(0, 0, 16, 48, green, 1.35, 0.6)
    a.rim(2, 3, 14, 22, green, 0.65, 1.3)
    a.rim(2, 25, 14, 46, green, 0.65, 1.3)
    inks = ("#C0332B", "#2F4F6F", "#E9C23C", "#5E8A45", "#B05AC0", "#E5762C", "#26282C", "#48A0B0")
    for x0, x1 in ((16, 48), (48, 64)):
        a.flat(x0, 0, x1, 24, "#3A3D40", 0.04)
        for row in range(3):
            for k in range((x1 - x0) // 5):
                x, y = x0 + 1 + 5 * k, 1 + 8 * row
                paper = row == 0 and x0 == 16
                c = hexc("#EFEBDD") if paper else hexc(inks[(k * 3 + row * 5) % 8])
                for dy in range(7):
                    for dx in range(4):
                        a.px(x + dx, y + dy, shade(c, 1.05 if dx == 0 else 0.97))
                if paper:
                    for dx in range(4):
                        a.px(x + dx, y + 1, hexc("#26282C"))
                    for dy in (4, 6):
                        for dx in range(0, 4, 2):
                            a.px(x + dx, y + dy, hexc("#8A8F94"))
                    a.px(x + 1, y + 3, hexc("#8A8F94"))
                    a.px(x + 2, y + 3, hexc("#6B7075"))
                else:
                    for dx in range(4):
                        a.px(x + dx, y + 1, hexc("#F4F1E6"))
                    a.px(x + 1, y + 4, hexc("#EBC9A8"))
                    a.px(x + 2, y + 4, hexc("#D9AE88"))
    a.flat(16, 24, 48, 32, "#E9E0C4", 0.02)
    a.rim(16, 24, 48, 32, green, 1.2, 0.7)
    sign(a, "GIORNALI", 16, 48, 26, "#8C2F2B")
    a.flat(16, 32, 48, 48, "#6B5138", 0.04)
    for k in range(6):
        x, y, c = 17 + 5 * k, 34, hexc(inks[(k * 5) % 8])
        for dy in range(11):
            for dx in range(4):
                a.px(x + dx, y + dy, hexc("#EFEBDD") if k % 2 == 0 else shade(c, 1))
        for dx in range(4):
            a.px(x + dx, y + 1, hexc("#26282C") if k % 2 == 0 else hexc("#F4F1E6"))
    for y in range(24, 40):
        for x in range(48, 64):
            a.px(x, y, shade(hexc("#4A6A58"), 1.15 if x % 4 == 0 else 0.92 + a.rng.uniform(-0.03, 0.03)))
    a.flat(0, 48, 32, 64, "#8C9498", 0.04)
    for row in range(2):
        for k in range(6):
            x, y = 1 + 5 * k, 49 + 8 * row
            sea = ("#5E9DC8", "#E0A36A", "#6FA8D6", "#B5D0DA", "#E8875A", "#7FB0C8")[(k + row * 2) % 6]
            a.flat(x, y, x + 4, y + 6, sea, 0.04)
            for dx in range(4):
                a.px(x + dx, y + 4, hexc("#2C4E6E"))
                a.px(x + dx, y + 5, hexc("#F3E2A8"))
    for y in range(48, 64):
        for x in range(32, 64):
            a.px(x, y, hexc("#A8C2CB")[:3] + (90 if (x + y) % 13 else 130,))
    a.save("edicola")


def chiosco():
    """
    64x64, the kiosk of the drinks: (0,0)-(16,32) white boards   (16,0)-(48,16) the counter, lemons and all   (48,0)-(64,16) the top of it
      (16,16)-(48,24) the board GRANITA   (16,24)-(48,40) the shelf behind: bottles, cups   (0,32)-(16,48) the striped awning
      (48,16)-(64,40) the price list   (0,48)-(32,64) the roof of blue boards   (32,40)-(64,64) glass jars and lemons on the counter, nothing round them
    """
    a = Sheet(64, 64, 3502)
    white, blue = hexc("#F1EEE4"), hexc("#3F7FA5")
    a.wood(0, 0, 16, 32, white, spread=0.015)
    for x in range(0, 16, 4):
        for y in range(32):
            a.px(x, y, shade(white, 0.84))
    a.wood(16, 0, 48, 16, white, spread=0.015)
    for x in range(16, 48):
        a.px(x, 0, shade(blue, 1.1))
        a.px(x, 1, blue)
        a.px(x, 14, blue)
        a.px(x, 15, shade(blue, 0.8))
    for cx in (21, 32, 43):
        ball(a, cx, 8, 3, hexc("#E9CF3E"))
        a.px(cx + 2, 5, hexc("#5E8A45"))
        a.px(cx + 3, 4, hexc("#5E8A45"))
    a.flat(48, 0, 64, 16, "#C6CBCE", 0.02)
    a.rim(48, 0, 64, 16, "#C6CBCE", 1.1, 0.8)
    a.flat(16, 16, 48, 24, "#E9CF3E", 0.02)
    a.rim(16, 16, 48, 24, blue, 1.1, 0.8)
    sign(a, "GRANITA", 16, 48, 18, "#2F5E7A")
    a.flat(16, 24, 48, 40, "#D8D2C0", 0.02)
    for y in (31, 39):
        for x in range(16, 48):
            a.px(x, y, hexc("#8E6B43"))
    for k, x in enumerate(range(17, 47, 3)):
        c = hexc(("#E5762C", "#E9CF3E", "#5E9A55", "#C9302C", "#8A5A34")[k % 5])
        for y in range(26, 31):
            a.px(x, y, shade(c, 1.15))
            a.px(x + 1, y, shade(c, 0.85))
        for y in range(35, 39):
            a.px(x, y, hexc("#F4F2EC"))
            a.px(x + 1, y, hexc("#D0D4D6"))
    for y in range(32, 48):
        for x in range(16):
            a.px(x, y, shade(blue if x // 4 % 2 else white, 1.02 - 0.006 * (y - 32)))
    a.flat(48, 16, 64, 40, "#26323A", 0.03)
    a.rim(48, 16, 64, 40, "#8E6B43", 1.1, 0.8)
    for row in range(8):
        for x in range(50, 57 + row % 3):
            if (x + row) % 4:
                a.px(x, 19 + 2 * row, hexc("#E9E4D8"))
        a.px(61, 19 + 2 * row, hexc("#E9CF3E"))
    a.wood(0, 48, 32, 64, "#4F87AE")
    for x in range(0, 32, 5):
        for y in range(48, 64):
            a.px(x, y, hexc("#355F7E"))
    for k, (c, top) in enumerate((("#E9CF3E", "#C9302C"), ("#E58AA0", "#F4F1E6"), ("#8A5A34", "#F4F1E6"))):
        x0 = 34 + 7 * k
        for y in range(12):
            for x in range(5):
                a.px(x0 + x, 50 + y, shade(hexc(c), (1.25, 1.05, 0.98, 0.9, 0.8)[x]) if y > 2 else shade(hexc("#D8E4E8"), 1.0))
        for x in range(5):
            a.px(x0 + x, 49, hexc(top))
    for cx, cy in ((57, 60), (61, 60), (59, 57)):
        ball(a, cx, cy, 1.9, hexc("#E9CF3E"))
    a.save("chiosco")


def casetta():
    """
    64x64, the hut of the Christmas market: (0,0)-(32,16) boards   (32,0)-(64,16) shingles of the roof   (0,16)-(32,32) the goods on the counter from above
      (32,16)-(64,32) the goods that hang at the back: garlands, cribs, coral   (0,32)-(32,40) a garland with its lamps, nothing round it
      (32,32)-(64,40) the board NATALE   (0,40)-(16,56) red cloth   (16,40)-(32,56) the underside of the roof
    """
    a = Sheet(64, 64, 3503)
    larch = hexc("#A87C4F")
    a.wood(0, 0, 32, 16, larch, "x")
    for y in (3, 7, 11, 15):
        for x in range(32):
            a.px(x, y, shade(larch, 0.66))
    for y in range(16):
        for x in range(32, 64):
            edge = y % 4 == 3 or (x + y // 4 * 3) % 6 == 0
            a.px(x, y, shade(hexc("#6B4A32"), 0.62 if edge else 1.05 + a.rng.uniform(-0.1, 0.1)))
    a.flat(0, 16, 32, 32, "#8C2F2B", 0.03)
    for k in range(16):
        x, y = k % 8 * 4, 17 + k // 8 * 8
        c = ("#D8453A", "#E9C23C", "#F4F1E6", "#5E8A45", "#C98A45", "#E85A7A", "#E9E4D8", "#B5652F")[(k * 3) % 8]
        for dy in range(5):
            for dx in range(3):
                a.px(x + dx, y + dy, shade(hexc(c), 1.15 - 0.1 * dx - 0.03 * dy))
    a.flat(32, 16, 64, 32, "#4A3524", 0.05)
    for k in range(5):
        cx = 35 + 6 * k
        if k % 2 == 0:  # a star, a wreath, a star
            for d in range(-3, 4):
                a.px(cx + d, 22, hexc("#E9C23C"))
                a.px(cx, 22 + d, hexc("#E9C23C"))
            for d in (-1, 1):
                a.px(cx + d, 22 + d, hexc("#F4DE8A"))
                a.px(cx + d, 22 - d, hexc("#F4DE8A"))
        else:
            for t in range(16):
                a.px(round(cx + 2.6 * math.cos(t * math.pi / 8)), round(22 + 2.6 * math.sin(t * math.pi / 8)), hexc("#4C7A3E" if t % 4 else "#C9302C"))
        # under it a little crib of coral and silver
        for dx in range(-2, 3):
            a.px(cx + dx, 30, hexc("#C4C9CC"))
            if abs(dx) < 2:
                a.px(cx + dx, 29, hexc("#D8453A"))
        a.px(cx, 28, hexc("#E85A4A"))
    for x in range(32):
        sag = round(1.6 * math.sin(math.pi * (x % 16) / 15))
        for dy in range(2):
            a.px(x, 32 + sag + dy, shade(hexc("#3F6B35"), 1.2 if (x + dy) % 3 == 0 else 0.85))
        if x % 4 == 2:
            c = hexc(("#FFD36B", "#FF7A6A", "#9AD8FF", "#FFE7A0")[x // 4 % 4])
            a.px(x, 34 + sag, c)
            a.px(x, 35 + sag, shade(c, 0.9))
    a.flat(32, 32, 64, 40, "#8C2F2B", 0.02)
    a.rim(32, 32, 64, 40, "#C9A24B", 1.1, 0.8)
    sign(a, "NATALE", 32, 64, 34, "#F4E3B0")
    for y in range(40, 56):
        for x in range(16):
            a.px(x, y, shade(hexc("#A12C28"), 1 + 0.12 * math.sin(x * 1.1) - 0.01 * (y - 40)))
    a.wood(16, 40, 32, 56, shade(larch, 0.8))
    a.save("casetta")


def valigie():
    """16x32 for a suitcase: the shell with its ribs and the lock (0,0)-(16,16), its side (0,16)-(8,32), its top (8,16)-(16,24)."""
    for k, (name, colour) in enumerate((("rosso", "#B23A3A"), ("azzurro", "#3D7EA6"), ("grigio", "#8A9098"))):
        a = Sheet(16, 32, 3180 + k)
        a.flat(0, 0, 16, 16, colour, 0.02)
        for x in range(1, 15):
            for y in range(1, 15):
                if x % 3 == 0:
                    a.px(x, y, shade(hexc(colour), 0.8))
                elif x % 3 == 1:
                    a.px(x, y, shade(hexc(colour), 1.14))
        a.rim(0, 0, 16, 16, colour, 1.2, 0.66)
        for x in (7, 8):
            a.px(x, 1, hexc("#D8DCE0"))
        a.flat(0, 16, 8, 32, colour, 0.02)
        a.rim(0, 16, 8, 32, colour, 1.1, 0.74)
        for y in range(17, 31):
            a.px(3, y, hexc("#2E3036"))                     # the zip
            a.px(4, y, shade(hexc("#2E3036"), 1.5 if y % 2 else 1.0))
        a.flat(8, 16, 16, 24, colour, 0.02)
        a.rim(8, 16, 16, 24, colour, 1.16, 0.78)
        a.save("valigia_" + name)


if __name__ == "__main__":
    mercato()
    for trade in GOODS:
        merce_banco(trade)
    for trade in HUNG:
        merce_appesa(trade)
    for cloth in UMBRELLAS:
        ombrellone(cloth)
    edicola()
    chiosco()
    casetta()
    print("market textures written")
    valigie()
