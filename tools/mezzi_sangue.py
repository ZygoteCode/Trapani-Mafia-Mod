"""
The mobile unit where one gives blood (phase 27 [OS-36]): a small white bus with a red wave along its sides, the windows covered but for a strip of light, the door in the middle with its step, the awning that opens over it, two armchairs
inside seen through the door. The association on its board is invented; the maker has no name. See gen_mezzi.
"""
import math

import caratteri
from entita_bb import hexc, mix, shade
from mesh_bb import Mesh
from mezzi_comuni import BLACK, PLASTIC, asta
from mezzi_persone import Autobus

SNOW, ROSE = (244, 243, 240), (246, 214, 212)


def goccia(u, v, cx, cy, r):
    """Whether a point is in a drop: round below, pointed above."""
    dx, dy = u - cx, v - cy
    return dx * dx + dy * dy < r * r if dy <= 0 else abs(dx) < r * max(0.0, 1 - dy / (2.1 * r)) ** 0.8


def autoemoteca(colour, k):
    m = Mesh(2751, 512, 768, 0.01)
    c = hexc(colour)
    light, ink = mix(c, (255, 255, 255), 0.55), hexc("#4A2024")
    m.bone("body", (0, 0, 0))
    wave = lambda z: 10.4 + 2.6 * math.sin((z + 44) / 88 * math.pi * 1.6 + 0.3)  # noqa: E731

    def paint(hand, z, y):
        if y < 6.0 or 16 <= y <= 35:
            return None
        return shade(c, 1.0) if y < wave(z) else light if y < wave(z) + 1.4 else None

    def front(a, y):
        x = abs(a)
        if x < 7 and 6.6 < y < 9.0:
            return BLACK if int(y * 2) % 2 else shade(PLASTIC, 1.2)
        if goccia(a, y, 0, 12.6, 1.7) and y < 16:
            return SNOW
        return None if y < 6 or y > 15 else shade(c, 1.03) if y < 14.2 else light

    def back(a, y):
        return None if y < 6 or y > 16 else SNOW if goccia(a, y, 0, 10.8, 2.0) and y < 15.4 else shade(c, 1.0) if y < 14.6 else light
    bus = Autobus(m, SNOW, [(0, -44.2), (6.6, -44.0), (12.0, -43.0), (15.2, -41.0), (16.7, -37.6)], [(16.8, 39.4), (15.6, 41.6), (12.8, 42.6), (6, 43.0), (0, 43.1)], 17.0, 4.0, 6, 37.8, (-28, 28), 5.2, (17, 34),
                  lambda hand, z: any(abs(z - p) < 1.0 for p in ((-24.5, 11.5, 25) if hand > 0 else (-24.5, -6.5, 10, 26))), [(-9, 9)], paint, front, back, (15.4, 15.8, 33.2), (12.6, 18.4, 33), (-36.8, 38.4),
                  rake=lambda y: max(0.0, y - 14) * 0.158, over=9)
    bus.shell.arches(bus.dark)
    red, steel = hexc("#B8343A"), m.swatch((206, 208, 210))
    fabric, side = m.region(20, 22, lambda i, j: shade(red, 0.78) if i in (0, 19) or j % 7 == 6 else shade(red, 1.04)), m.swatch(shade(red, 0.84))
    bus.seats([(-9, -2.0), (-9, 21.5)], 6.4, fabric, side, rail=steel)
    bus.poles([(4, -10.4), (4, 10.4)], steel, stop=())
    bus.cabin((-8.6, 17.0, -34.6), 3.9, -48, (-8.6, 12.2, -26.8), k, wall=(-19.6, -16, -4, 17), crew=2, dash=((15.4, -42.0), (17.4, -38.0), (14.2, -36.4), (8, -38.2)))
    bus.outside((6.4, 8.0), ((8.0, 3.0), (6.8, 3.2)), ((7.4, 15.4, 8.8, 13.0), (12.6, 15.8, 7.4, 17.4)), ((19.4, 25.4, -42.2), (3.0, 6.4), (16.2, 31.0, -38.4)), ((-9, 16.6, 8),))

    # -- the windows of the room are covered, but for a strip of light above; on the panels the words and the drop
    def words(big, small, wide, tall):
        a, b = caratteri.larga(big), caratteri.larga(small)

        def draw(i, j):
            if j == 0 or j == tall - 1:
                return ROSE
            if goccia(i, -j, 9, -(tall / 2 + 2), 5.0):
                return shade(red, 1.0 if i < 11 else 0.9)
            x = i - 20
            if caratteri.punto(big, x // 2, (j - 5) // 2) and x >= 0 and j >= 5 and (j - 5) // 2 < 7:
                return red
            if caratteri.punto(small, x, j - 25) and x >= 0:
                return ink
            return SNOW
        assert max(a * 2, b) + 20 <= wide, (big, a * 2 + 20, small, b + 20, wide)
        return draw
    big = m.region(150, 38, words("DONA SANGUE", "GOCCIA DI TRAPANI", 150, 38))
    short = m.region(54, 32, lambda i, j: ROSE if j in (0, 31) else red if goccia(i, -j, 27, -18, 7.2) and not goccia(i, -j, 24.6, -19.6, 2.0) else SNOW)
    for s, spans in ((1, ((36.6, 11.4, short),)), (-1, ((-24.0, 37.4, big),))):
        for a, b, sheet in spans:
            u, v = (a, b)
            m.flat("hull", "pannello", [(s * 17.34, 31.6, u), (s * 17.34, 31.6, v), (s * 17.34, 16.2, v), (s * 17.34, 16.2, u)], sheet, towards=(s * 999, 24, 0))
    # -- the awning on the side of the door: red and white stripes, a hanging edge, two legs
    stripes = m.region(64, 24, lambda i, j: shade(red, 1.04 if j % 2 else 1.0) if i // 4 % 2 == 0 else SNOW)
    under = m.region(16, 8, lambda i, j: shade(ROSE, 0.86))
    hem = m.region(64, 5, lambda i, j: (0, 0, 0, 0) if j > 2 + (1 if i % 4 in (1, 2) else 0) else shade(red, 0.94) if i // 4 % 2 == 0 else shade(SNOW, 0.96))
    x0, x1, ya, yb, za, zb = 16.8, 37.6, 38.4, 34.6, -20.0, 24.0
    m.flat("hull", "tenda", [(x0, ya, zb), (x0, ya, za), (x1, yb, za), (x1, yb, zb)], stripes, towards=(20, 999, 0))
    m.flat("hull", "tenda_sotto", [(x0, ya - 0.3, za), (x0, ya - 0.3, zb), (x1, yb - 0.3, zb), (x1, yb - 0.3, za)], under, towards=(20, -999, 0))
    m.flat("hull", "frangia", [(x1, yb, zb), (x1, yb, za), (x1, yb - 3.4, za), (x1, yb - 3.4, zb)], hem, towards=(999, 30, 0))
    m.flat("hull", "frangia", [(x1 - 0.05, yb, za), (x1 - 0.05, yb, zb), (x1 - 0.05, yb - 3.4, zb), (x1 - 0.05, yb - 3.4, za)], hem, towards=(-999, 30, 0))
    for z in (za + 0.8, zb - 0.8):
        asta(m, "hull", "gamba_tenda", [(x1 - 0.6, 0, z), (x1 - 0.6, yb - 0.2, z)], 0.45, steel, 5, True)
        asta(m, "hull", "braccio_tenda", [(x0, ya - 1.2, z), (x1 - 0.6, yb - 0.8, z)], 0.35, steel, 5, True)
    # -- the step before the door
    tread = m.region(20, 8, lambda i, j: shade((150, 152, 156), 0.8 if j % 3 == 0 else 1.0))
    m.flat("hull", "gradino", [(17.2, 3.4, 8), (17.2, 3.4, -8), (23.4, 3.4, -8), (23.4, 3.4, 8)], tread, towards=(20, 999, 0))
    m.flat("hull", "gradino", [(23.4, 3.4, 8), (23.4, 3.4, -8), (23.4, 0, -8), (23.4, 0, 8)], tread, towards=(999, 2, 0))
    for z, t in ((8, 999), (-8, -999)):
        m.flat("hull", "gradino", [(17.2, 3.4, z), (23.4, 3.4, z), (23.4, 0, z), (17.2, 0, z)], tread, towards=(20, 2, t))
    # -- the board on the edge of the roof, with the word
    text = "AUTOEMOTECA"
    wide = caratteri.larga(text)
    board = m.region(80, 13, lambda i, j: shade(red, 0.8) if j in (0, 12) or i in (0, 79) else SNOW if caratteri.punto(text, i - (80 - wide) // 2, j - 3) else red)
    rear = m.region(4, 4, shade(red, 0.8), 0)
    for s in (1, -1):
        a, b = (20, -18) if s > 0 else (-18, 20)
        m.flat("hull", "tabella", [(s * 14.4, 45.2, a), (s * 14.4, 45.2, b), (s * 15.0, 39.0, b), (s * 15.0, 39.0, a)], board, towards=(s * 999, 42, 1))
        m.flat("hull", "tabella", [(s * 14.2, 45.2, b), (s * 14.2, 45.2, a), (s * 14.8, 39.0, a), (s * 14.8, 39.0, b)], rear, towards=(0, 42, 1))
    bus.wheels(4.2, 2.3)
    return m
