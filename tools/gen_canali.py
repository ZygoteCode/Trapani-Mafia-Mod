#!/usr/bin/env python3
"""
What the televisions of Trapani show (phase 16 [NC3-130]): five still pictures, one for each kind of programme of «Tele Drepano» — the news with its desk, the weather with the sea and the wind, the match,
the film of the evening, a street with its lights —, on the flat television and on the old one with the tube. The game puts one in the place of the other on each one's screen (client Mostra).

    python tools/gen_canali.py                       draws the textures and writes the drafts (.../block/canali)
    python tools/blockbench_mcp.py porta canali      takes them through the MCP: project, checks, exports
"""
import math
import os

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_arredi_textures import hexc
from gen_interni import ALL, DARK, LYING, R, SIDES, UPRIGHT, W
from gen_interni_textures import Sheet
from gen_rifatti import shade

W_, H_ = 32, 20
CANALI = ("tg", "meteo", "partita", "film", "strada")
draft.SIZES.update({"canale_" + c: 32 for c in CANALI})


def tg(x, y):
    """The desk of the news: who reads it, the blue wall with a small map behind, the strip of the headlines."""
    if y > 16:
        return hexc("#C2303A") if x < 6 else hexc("#F2F2EE") if y > 17 and (x * 5 + y) % 7 else hexc("#1C2A44")
    if y > 12:
        return hexc("#2B3C5E") if y > 13 else hexc("#6F86B0")
    dx, dy = x - 11, y - 5
    if dx * dx + dy * dy < 7:
        return hexc("#3A2A20") if dy < -0.5 else hexc("#D9A982") if dy < 2 else hexc("#C08A62")
    if 7 <= x <= 15 and y >= 8:
        return hexc("#F0F0EC") if x == 11 and y < 11 else hexc("#22304E")
    if (x - 24) ** 2 / 30 + (y - 6) ** 2 / 9 < 1:
        return hexc("#7FB38A") if (x + y) % 3 else hexc("#9CC9A5")
    return shade(hexc("#1D4E8C"), 1.25 - 0.03 * y)


def meteo(x, y):
    """The west of Sicily with its sun, the islands, two arrows of wind."""
    if y > 17:
        return hexc("#F2C94C") if x % 8 < 5 and y == 18 else hexc("#17324E")
    if (x - 26) ** 2 + (y - 4) ** 2 < 8:
        return hexc("#FFD84A")
    if abs(math.hypot(x - 26, y - 4) - 4.2) < 0.55 and (x + y) % 2:
        return hexc("#FFE98A")
    coast = 13 + 2.2 * math.sin(y * 0.55) - (y > 9) * 1.5
    if x > coast:
        return hexc("#8DB56A") if (x * 3 + y) % 5 else hexc("#A7C987")
    if (x - 5) ** 2 + (y - 7) ** 2 < 2.4 or (x - 3) ** 2 + (y - 11) ** 2 < 2 or (x - 8) ** 2 + (y - 12) ** 2 < 1.6:
        return hexc("#8DB56A")
    if y in (4, 14) and 1 < x < 9 or (x, y) in ((8, 3), (8, 5), (8, 13), (8, 15)):
        return hexc("#F4F6F6")
    return shade(hexc("#2F7FB5"), 1.05 if (x + 2 * y) % 6 else 1.2)


def partita(x, y):
    """The pitch from the stand: its stripes, the area, who runs in maroon and who in white, the box with the score."""
    if y < 3 and x < 13:
        return hexc("#7B1E2E") if x < 5 else hexc("#F2F2EE") if x < 8 else hexc("#24508C")
    if y < 4:
        return hexc("#6E7A84") if (x + y) % 2 else hexc("#A98A6A")
    white = y == 11 or abs(math.hypot((x - 16) / 1.6, y - 11) - 3.2) < 0.45 or x in (1, 30) and 6 < y < 17 or y in (6, 16) and (x < 7 or x > 24)
    for px, py, c in ((9, 9, "#7B1E2E"), (14, 13, "#7B1E2E"), (20, 8, "#7B1E2E"), (12, 7, "#F4F4F0"), (22, 13, "#F4F4F0"), (18, 15, "#F4F4F0")):
        if x == px and y in (py, py + 1):
            return hexc(c)
    if (x, y) == (16, 12):
        return hexc("#FFFFFF")
    return hexc("#DDEBD8") if white else shade(hexc("#3C8A45"), 1.12 if (x // 4) % 2 else 0.96)


def film(x, y):
    """The film of the evening: black bands, a balcony at sunset, two who have not made peace yet."""
    if y < 3 or y > 16:
        return (10, 10, 12)
    for px, c in ((10, "#1A1A22"), (21, "#2A1A26")):
        if (x - px) ** 2 + (y - 8) ** 2 < 3 or abs(x - px) < 2.6 and y > 9:
            return hexc(c)
    if y == 13:
        return hexc("#1A1418")
    return shade(hexc("#E08A4A"), 1.2 - 0.05 * y) if y < 12 else hexc("#5A3A5E")


def strada(x, y):
    """A street with its houses and the lights of a feast across it: the quarters, the markets, the long nights."""
    arch = 4 + 2.4 * abs(math.sin(x * math.pi / 11))
    if abs(y - arch) < 0.6:
        return hexc(("#FFD84A", "#E8543C", "#6FD08A", "#F6F2E0")[x % 4])
    if y > 14:
        return hexc("#8C8478") if (x + y) % 4 else hexc("#A39A8C")
    house = x < 10 or x > 21
    if house:
        return hexc("#3E6B52") if x % 4 in (1, 2) and y in (8, 9, 12, 13) else hexc("#D9B98A") if x < 10 else hexc("#D0A894")
    for px, c in ((13, "#A8443A"), (16, "#4A6C96"), (19, "#E4E2DA")):
        if x in (px, px + 1) and 11 < y < 16:
            return hexc("#D9A982") if y == 12 else hexc(c)
    return shade(hexc("#26356A"), 1.3 - 0.03 * y)


def textures():
    for k, name in enumerate(CANALI):
        s = Sheet(32, 32, 8300 + k)
        for y in range(H_):
            for x in range(W_):
                c = globals()[name](x, y)
                line = 0.93 if y % 2 else 1.0  # the lines of the screen
                s.px(x, y, shade(c, line * (1.0 + s.rng.uniform(-0.02, 0.02))))
        for y in range(20, 32):
            for x in range(32):
                s.px(x, y, (16, 17, 20))
        s.save("canale_" + name)


def main():
    textures()
    draft.OUT = os.path.join(PACK, "models", "block", "canali")
    os.makedirs(draft.OUT, exist_ok=True)
    first, black = "canale_tg", R("canale_tg", 4, 22, 20, 30, True)
    p = Piece("televisore_canale", W, first, ao=False)
    p.box("mobile", (0, 0.6, 6), (16, 7, 16), UPRIGHT, "north east west up", {"north": R(W, 32, 48, 48, 58), "up": LYING})
    p.box("zoccolo", (0.6, 0, 7), (15.4, 0.6, 16), DARK, "north east west")
    p.box("piede", (5.4, 7, 10.4), (10.6, 7.5, 13.6), black, SIDES + " up")
    p.box("collo", (7.2, 7.5, 12), (8.8, 9, 12.8), black, SIDES)
    p.box("cornice", (0, 8.6, 11), (16, 18, 12), black, ALL)
    p.box("schermo", (0.4, 9, 10.96), (15.6, 17.6, 10.96), R(first, 0, 0, W_, H_), "north")
    p.write()
    p = Piece("tv_tubo_canale", W, first, ao=False)
    p.box("mobile", (0.6, 2, 5), (15.4, 7.6, 16), UPRIGHT, "north east west up down", {"north": R(W, 48, 24, 64, 32), "up": LYING})
    for k, px in enumerate((1.2, 13.2)):
        for j, z in enumerate((5.8, 13.8)):
            p.box("gamba_%d%d" % (k, j), (px, 0, z), (px + 1.4, 2, z + 1.4), DARK, SIDES)
    p.box("televisore", (2, 7.6, 6), (14, 16.8, 14.6), UPRIGHT, "north east west up south", {"north": black})
    p.box("schermo", (2.6, 8.4, 5.96), (11.6, 16, 5.96), R(first, 5, 0, 28, H_), "north")
    for k in range(3):
        p.box("manopola_%d" % k, (12.2, 14.4 - 2 * k, 5.6), (13.4, 15.4 - 2 * k, 6), R(W, 32, 48, 34, 50), "north east west up down")
    p.box("antenna_1", (7.6, 16.8, 10), (8, 23, 10.4), black, SIDES, turn=("z", 28, (7.8, 16.8, 10.2)))
    p.box("antenna_2", (8, 16.8, 10), (8.4, 23, 10.4), black, SIDES, turn=("z", -28, (8.2, 16.8, 10.2)))
    p.write()


if __name__ == "__main__":
    main()
