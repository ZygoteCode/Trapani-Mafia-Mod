"""Le icone delle app del telefono (fase 33): una tessera colorata e un segno per ciascuna, al posto delle due o tre lettere di prima.
Disegnate qui, da zero, a otto volte la misura e poi ridotte: 144 x 144 punti, perche' restino nitide anche con l'interfaccia grande.

    python -X utf8 tools/gen_icone_telefono.py            scrive le icone nella mod
    python -X utf8 tools/gen_icone_telefono.py foglio X   fa anche il foglio con tutte, in X
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(HERE, "src/features/phone/client/resources/assets/trapani_mafia/textures/gui/telefono/app")
N, S = 144, 8  # la misura finale, e quante volte piu' grande si disegna una casella della griglia di 36
G = 36 * S
CARTA, INCHIOSTRO, ORO, ROSSO, VERDE, MARE = (252, 248, 238), (44, 52, 64), (247, 205, 92), (222, 82, 68), (120, 184, 92), (92, 172, 214)


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


class Foglio:
    """Un disegno su una griglia di 36 x 36."""

    def __init__(self):
        self.im = Image.new("RGBA", (G, G), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.im)

    def p(self, pts, c):
        self.d.polygon([(x * S, y * S) for x, y in pts], fill=c)

    def c(self, x, y, r, c):
        self.d.ellipse([(x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S], fill=c)

    def e(self, x0, y0, x1, y1, c):
        self.d.ellipse([x0 * S, y0 * S, x1 * S, y1 * S], fill=c)

    def r(self, x0, y0, x1, y1, c, rad=0.0):
        self.d.rounded_rectangle([x0 * S, y0 * S, x1 * S - 1, y1 * S - 1], radius=rad * S, fill=c)

    def l(self, pts, w, c):
        q = [(x * S, y * S) for x, y in pts]
        self.d.line(q, fill=c, width=round(w * S), joint="curve")
        for x, y in q:
            self.d.ellipse([x - w * S / 2, y - w * S / 2, x + w * S / 2, y + w * S / 2], fill=c)

    def anello(self, x, y, r, w, c, da=0, a=360):
        self.d.arc([(x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S], da, a, fill=c, width=round(w * S))

    def gira(self, deg, fa, cx=18, cy=18):
        """Disegna qualcosa e lo gira attorno a un punto."""
        altro = Foglio()
        fa(altro)
        self.im.alpha_composite(altro.im.rotate(-deg, Image.BICUBIC, center=(cx * S, cy * S)))
        self.d = ImageDraw.Draw(self.im)


def tessera(colore):
    """Il fondo: un quadrato dagli angoli tondi, piu' chiaro in alto."""
    base = Image.new("RGBA", (G, G))
    d = ImageDraw.Draw(base)
    su, giu = mix(colore, (255, 255, 255), 0.22), mix(colore, (0, 0, 0), 0.16)
    for y in range(G):
        d.line([(0, y), (G, y)], fill=mix(su, giu, y / G) + (255,))
    masc = Image.new("L", (G, G), 0)
    ImageDraw.Draw(masc).rounded_rectangle([0, 0, G - 1, G - 1], radius=8 * S, fill=255)
    base.putalpha(masc)
    luce = Image.new("RGBA", (G, G), (0, 0, 0, 0))
    ImageDraw.Draw(luce).rounded_rectangle([S // 2, S // 2, G - S // 2, G - S // 2], radius=round(7.5 * S), outline=(255, 255, 255, 70), width=S // 2 + 2)
    base.alpha_composite(luce)
    return base


SEGNI = {}


def app(nome, colore):
    def prende(f):
        SEGNI[nome] = (tuple(int(colore[i:i + 2], 16) for i in (0, 2, 4)), f)
        return f
    return prende


def busto(f, x, y, k, c):
    f.c(x, y, 3.6 * k, c)
    f.d.pieslice([(x - 6.4 * k) * S, (y + 4.6 * k) * S, (x + 6.4 * k) * S, (y + 17 * k) * S], 180, 360, fill=c)


def fumetto(f, x0, y0, x1, y1, c, a_destra=False):
    f.r(x0, y0, x1, y1, c, 4)
    f.p([(x1 - 8, y1 - 1), (x1 - 3, y1 - 1), (x1 - 3, y1 + 4.4)] if a_destra else [(x0 + 3, y1 - 1), (x0 + 8, y1 - 1), (x0 + 3, y1 + 4.4)], c)


@app("primi_passi", "4E8F5A")
def _(f):
    def orma(g, x, y):
        # una suola: la pianta larga, il fianco che rientra, il tacco
        g.p([(x - 3.9, y - 3), (x + 3.9, y - 3), (x + 2.9, y + 4), (x - 2.9, y + 4)], CARTA)
        g.e(x - 4, y - 9, x + 4, y + 1.4, CARTA)
        g.r(x - 2.9, y + 5.4, x + 2.9, y + 9.6, CARTA, 2.2)
        for k in range(3):
            g.l([(x - 2, y - 5.4 + k * 2.6), (x + 2, y - 5.4 + k * 2.6)], 0.9, (78, 143, 90))
    f.gira(-12, lambda g: orma(g, 11.6, 21.4), 11.6, 21.4)
    f.gira(12, lambda g: orma(g, 24.4, 14.6), 24.4, 14.6)


@app("giornate", "D9822B")
def _(f):
    for k in range(9):
        a = math.pi + k * math.pi / 8
        f.l([(18 + 11.4 * math.cos(a), 23 + 11.4 * math.sin(a)), (18 + 14.6 * math.cos(a), 23 + 14.6 * math.sin(a))], 1.7, CARTA)
    f.d.pieslice([9.4 * S, 14.4 * S, 26.6 * S, 31.6 * S], 180, 360, fill=ORO)
    f.l([(6, 25), (30, 25)], 1.9, CARTA)
    f.l([(10, 29), (26, 29)], 1.9, CARTA)


@app("messaggi", "2E9E5B")
def _(f):
    fumetto(f, 6, 7.5, 30, 24, CARTA)
    for k, w in enumerate((25, 25, 19)):
        f.l([(11, 12 + k * 3.9), (w, 12 + k * 3.9)], 1.5, (46, 158, 91))


@app("chat", "3E8F52")
def _(f):
    fumetto(f, 5, 6.5, 24, 19, (190, 226, 196))
    fumetto(f, 11, 13.5, 31, 26, CARTA, True)
    for k in range(3):
        f.c(16.4 + k * 4.6, 19.8, 1.45, (62, 143, 82))


@app("gruppi", "1F8A70")
def _(f):
    busto(f, 10, 13, 0.86, (176, 222, 208))
    busto(f, 26, 13, 0.86, (176, 222, 208))
    busto(f, 18, 14.4, 1.18, (31, 138, 112))
    busto(f, 18, 15.4, 1.04, CARTA)


@app("contatti", "3D7BD9")
def _(f):
    f.r(8, 6, 28, 30, CARTA, 2.4)
    f.r(8, 6, 11.2, 30, (196, 214, 244), 1.6)
    for k in range(4):
        f.r(6.4, 9.2 + k * 5.2, 9.6, 11 + k * 5.2, INCHIOSTRO, 0.8)
    busto(f, 19.8, 14, 0.82, (61, 123, 217))


@app("agenda", "7A4FB0")
def _(f):
    f.r(7, 8.5, 29, 29.5, CARTA, 2.6)
    f.r(7, 8.5, 29, 14.6, ROSSO, 2.6)
    f.r(7, 12, 29, 14.6, ROSSO)
    for x in (12.5, 23.5):
        f.r(x - 1, 5.6, x + 1, 11, INCHIOSTRO, 1)
    for j in range(3):
        for i in range(4):
            f.r(10 + i * 4.4, 17 + j * 4, 12.6 + i * 4.4, 19.4 + j * 4, ORO if (i, j) == (2, 1) else (206, 198, 218), 0.6)


@app("missioni", "E08E0B")
def _(f):
    f.e(9, 26, 27, 31.4, (0, 0, 0, 46))
    f.r(11.4, 5.5, 13.6, 29, CARTA, 1)
    f.p([(13.6, 7), (28.5, 11.6), (13.6, 17.4)], ROSSO)
    f.p([(13.6, 7), (28.5, 11.6), (13.6, 12.2)], mix(ROSSO, (255, 255, 255), 0.22))


@app("concorsi", "4F5A7C")
def _(f):
    f.r(8, 6, 25, 28, CARTA, 1.6)
    for k in range(4):
        f.l([(11.5, 11 + k * 3.6), (21.5 if k < 3 else 16, 11 + k * 3.6)], 1.3, (150, 158, 180))
    f.p([(21.6, 24), (20.4, 32), (23.8, 29.8), (27.2, 32), (26, 24)], ROSSO)
    f.c(23.8, 22.6, 4.7, ORO)
    f.c(23.8, 22.6, 2.7, mix(ORO, (255, 255, 255), 0.45))


@app("mare", "2F7F9C")
def _(f):
    f.p([(17.4, 5.4), (17.4, 20), (8.6, 20)], CARTA)
    f.p([(19.2, 8), (19.2, 20), (26.4, 20)], (214, 234, 242))
    f.p([(6.6, 21.6), (29.4, 21.6), (25.4, 26.4), (10.4, 26.4)], ROSSO)
    for j, y in enumerate((28, 31.4)):
        onda = [(4.5 + i * 0.5, y + 0.95 * math.sin(i * 0.5 * math.pi / 3 + j * 2)) for i in range(55)]
        f.l(onda, 1.5, CARTA)


@app("campagna", "6E8E3C")
def _(f):
    f.l([(8, 29), (15, 20), (26, 7)], 1.7, CARTA)
    for x, y, a in ((11, 19, -62), (16.4, 12.4, -58), (20, 23, 12), (24.4, 16.4, 8), (23, 7.4, -52), (28.4, 11, 6)):
        f.gira(a, lambda g, x=x, y=y: g.e(x - 5, y - 1.9, x + 5, y + 1.9, (206, 226, 160)), x, y)
    f.e(12.2, 23, 17.6, 30, (70, 62, 92))
    f.e(21.4, 24.6, 26.4, 31, (92, 82, 116))


@app("stagioni", "B5562F")
def _(f):
    f.c(17.4, 20.4, 10.4, (247, 160, 62))
    f.c(17.4, 20.4, 8.6, CARTA)
    for k in range(8):
        a0 = k * 45 + 4
        f.d.pieslice([(17.4 - 7.6) * S, (20.4 - 7.6) * S, (17.4 + 7.6) * S, (20.4 + 7.6) * S], a0, a0 + 37, fill=(250, 176, 84))
    f.c(17.4, 20.4, 1.2, CARTA)
    f.gira(-32, lambda g: g.e(19, 4.6, 31, 10, VERDE), 25, 7.3)
    f.l([(18, 10.4), (20.4, 8.8)], 1.3, (92, 70, 44))


@app("documenti", "7A6A3E")
def _(f):
    f.r(9, 6, 27, 20, CARTA, 1.6)
    busto(f, 14, 10.6, 0.5, (122, 106, 62))
    for k in range(3):
        f.l([(19, 9.4 + k * 2.7), (24.4, 9.4 + k * 2.7)], 1.1, (170, 158, 124))
    f.p([(5.6, 14), (13.4, 14), (15.6, 16.8), (30.4, 16.8), (30.4, 30), (5.6, 30)], ORO)
    f.r(5.6, 17, 30.4, 30, mix(ORO, (0, 0, 0), 0.08), 1.6)


@app("carte", "2C6E8C")
def _(f):
    f.gira(-13, lambda g: g.r(6, 11, 27, 25, (150, 206, 226), 2.2), 16, 18)
    f.gira(5, lambda g: (g.r(9, 12, 31, 27, CARTA, 2.2), g.r(9, 14.6, 31, 17.4, INCHIOSTRO), g.r(12, 20, 16.4, 23.4, ORO, 0.8), g.l([(20, 21), (27.4, 21)], 1.2, (160, 168, 178)), g.l([(20, 23.8), (25, 23.8)], 1.2, (160, 168, 178))), 20, 19)


@app("anticorpi", "3B7A57")
def _(f):
    scudo = [(18, 5), (29, 8.6), (28.4, 18.4), (25, 25.4), (18, 31), (11, 25.4), (7.6, 18.4), (7, 8.6)]
    f.p(scudo, CARTA)
    f.p([(18, 5), (18, 31), (11, 25.4), (7.6, 18.4), (7, 8.6)], (222, 236, 226))
    f.l([(12.6, 17.6), (16.8, 22), (23.8, 12.8)], 2.8, (59, 122, 87))


@app("caccia", "5E7F4A")
def _(f):
    def penna(g):
        g.p([(18, 4), (23, 10), (23.6, 18), (21, 25), (18, 28), (15, 25), (12.4, 18), (13, 10)], CARTA)
        g.p([(18, 4), (18, 28), (15, 25), (12.4, 18), (13, 10)], (196, 214, 178))
        for y in (12, 17, 22):
            g.l([(18, y), (22.6, y - 3)], 0.7, (94, 127, 74))
        g.l([(18, 7), (18, 33)], 1.1, (120, 84, 52))
    f.gira(34, penna)


@app("aiuto", "3F7F86")
def _(f):
    f.c(18, 18, 12.4, CARTA)
    for k in range(4):
        f.d.pieslice([5.6 * S, 5.6 * S, 30.4 * S, 30.4 * S], k * 90 + 24, k * 90 + 66, fill=ROSSO)
    buco = Image.new("L", (G, G), 255)
    ImageDraw.Draw(buco).ellipse([12.4 * S, 12.4 * S, 23.6 * S, 23.6 * S], fill=0)
    f.im.putalpha(Image.composite(f.im.getchannel("A"), Image.new("L", (G, G), 0), buco))
    f.d = ImageDraw.Draw(f.im)


@app("tempo", "5A62C8")
def _(f):
    f.p([(10.4, 8), (25.6, 8), (25.2, 12), (19.4, 18), (25.2, 24), (25.6, 28), (10.4, 28), (10.8, 24), (16.6, 18), (10.8, 12)], CARTA)
    f.p([(12.8, 12.4), (23.2, 12.4), (18.6, 17), (17.4, 17)], ORO)
    f.p([(12.4, 26.6), (18, 21.6), (23.6, 26.6)], ORO)
    f.r(8.6, 5.6, 27.4, 8.6, CARTA, 1.4)
    f.r(8.6, 27.4, 27.4, 30.4, CARTA, 1.4)


@app("portafoglio", "C28B2C")
def _(f):
    f.p([(9, 11), (24, 6), (27, 12)], (150, 196, 128))
    f.r(6, 10.5, 30, 28.5, CARTA, 3)
    f.r(6, 10.5, 30, 13.4, (226, 214, 190), 1.4)
    f.r(20.6, 16.4, 31.4, 23.4, (194, 139, 44), 2.6)
    f.c(24.6, 19.9, 1.9, ORO)


@app("mappa", "4C8C3F")
def _(f):
    for k, c in enumerate(((236, 228, 206), CARTA, (236, 228, 206))):
        x, d = 5.6 + k * 8.3, 2.4 if k % 2 == 0 else -2.4
        f.p([(x, 10 - d / 2), (x + 8.3, 10 + d / 2), (x + 8.3, 28 + d / 2), (x, 28 - d / 2)], c)
    f.l([(7, 25), (13, 21), (18, 24), (28.6, 17)], 1.6, (240, 170, 74))
    f.p([(5.6, 13), (13.9, 16), (10, 19.6), (5.6, 19)], (150, 204, 224))
    f.p([(17.2, 14.6), (26.8, 14.6), (22, 24.4)], ROSSO)
    f.c(22, 11.6, 5.4, ROSSO)
    f.c(22, 11.6, 2, CARTA)


@app("guida", "C79A3B")
def _(f):
    f.c(18, 18, 12.6, CARTA)
    f.anello(18, 18, 12.6, 1.5, (120, 86, 28))
    for k in range(4):
        a = k * math.pi / 2
        f.l([(18 + 10 * math.cos(a), 18 + 10 * math.sin(a)), (18 + 8.6 * math.cos(a), 18 + 8.6 * math.sin(a))], 1.2, (120, 86, 28))
    f.gira(38, lambda g: (g.p([(18, 8.6), (20.9, 18), (15.1, 18)], ROSSO), g.p([(18, 27.4), (20.9, 18), (15.1, 18)], INCHIOSTRO)))
    f.c(18, 18, 1.4, CARTA)


@app("notizie", "B23A48")
def _(f):
    f.r(10, 9, 31, 29, (222, 210, 196), 1.4)
    f.r(5.6, 6.6, 27.4, 29, CARTA, 1.4)
    f.r(8.2, 9.2, 24.8, 12.8, INCHIOSTRO, 0.4)
    f.r(8.2, 15, 16, 21.6, (178, 58, 72), 0.4)
    for k in range(3):
        f.l([(18.4, 15.8 + k * 2.6), (24.2, 15.8 + k * 2.6)], 1, (150, 146, 144))
    for k in range(2):
        f.l([(8.8, 24 + k * 2.6), (24.2, 24 + k * 2.6)], 1, (150, 146, 144))


@app("tele_drepano", "2C4F7C")
def _(f):
    f.l([(12, 4.6), (18, 10.4), (24, 4.6)], 1.5, CARTA)
    f.r(5.4, 10, 30.6, 28.4, CARTA, 3)
    f.r(8, 12.6, 25, 25.8, (60, 120, 176), 1.6)
    f.p([(14, 15.2), (21, 19.2), (14, 23.2)], CARTA)
    for k in range(2):
        f.c(27.8, 15 + k * 4.4, 1.05, ROSSO if k else INCHIOSTRO)
    f.r(10.4, 28.4, 13, 31, CARTA, 0.6)
    f.r(23, 28.4, 25.6, 31, CARTA, 0.6)


@app("immobiliare", "8B5E3C")
def _(f):
    f.r(24, 7.6, 27, 14, (206, 180, 154))
    f.p([(18, 5.4), (32, 17.6), (4, 17.6)], ROSSO)
    f.r(8, 16.6, 28, 30, CARTA, 0.8)
    f.r(15.4, 20.6, 20.6, 30, (139, 94, 60), 0.6)
    f.r(10.2, 20.2, 13.6, 24, MARE, 0.4)
    f.r(22.4, 20.2, 25.8, 24, MARE, 0.4)
    f.c(19.4, 25.6, 0.6, ORO)


@app("fascicolo", "2C3E70")
def _(f):
    f.r(17.1, 7, 18.9, 28, CARTA, 0.8)
    f.r(11.4, 27.6, 24.6, 30, CARTA, 1)
    f.l([(7.4, 11), (28.6, 11)], 1.6, CARTA)
    f.c(18, 7.6, 2, ORO)
    for x in (8.4, 27.6):
        f.l([(x, 11), (x - 4, 20)], 0.8, CARTA)
        f.l([(x, 11), (x + 4, 20)], 0.8, CARTA)
        f.d.pieslice([(x - 4.8) * S, 15 * S, (x + 4.8) * S, 25 * S], 0, 180, fill=ORO)


@app("indagine", "6B4A2B")
def _(f):
    f.gira(-45, lambda g: g.r(15.8, 24, 20.2, 37, CARTA, 1.6), 18, 18)
    f.c(16, 16, 9.8, CARTA)
    f.c(16, 16, 7.4, (168, 208, 222))
    f.d.arc([10.6 * S, 10.6 * S, 21.4 * S, 21.4 * S], 190, 262, fill=(255, 255, 255), width=round(1.5 * S))


@app("comune", "2E7D4F")
def _(f):
    f.r(17.3, 3.6, 18.5, 10, CARTA)
    f.p([(18.5, 3.8), (25, 5.6), (18.5, 7.6)], ROSSO)
    f.p([(18, 8.6), (30.4, 15), (5.6, 15)], CARTA)
    f.r(6.4, 15.6, 29.6, 17.4, CARTA)
    for k in range(4):
        f.r(8.4 + k * 5.5, 18.2, 11 + k * 5.5, 26, CARTA, 0.4)
    f.r(6.4, 26.6, 29.6, 28.4, CARTA)
    f.r(5, 28.8, 31, 31, CARTA, 0.4)


@app("viabilita", "1F4E9C")
def _(f):
    f.r(6.4, 26.6, 29.6, 30.4, (240, 122, 52), 1.4)
    f.p([(15.8, 5.4), (20.2, 5.4), (26.4, 27), (9.6, 27)], (240, 122, 52))
    f.p([(14.1, 11.4), (21.9, 11.4), (23.2, 16), (12.8, 16)], CARTA)
    f.p([(11.8, 19.6), (24.2, 19.6), (25.4, 23.8), (10.6, 23.8)], CARTA)


@app("piano_traffico", "2F5D9B")
def _(f):
    f.r(12, 4.6, 24, 27.6, INCHIOSTRO, 3)
    f.r(16.8, 27.4, 19.2, 32, INCHIOSTRO)
    for y, c in ((9, ROSSO), (16.1, ORO), (23.2, (96, 200, 110))):
        f.c(18, y, 2.9, c)
        f.p([(8, y - 1.6), (11.6, y - 1.6), (11.6, y + 1.8)], INCHIOSTRO)
        f.p([(28, y - 1.6), (24.4, y - 1.6), (24.4, y + 1.8)], INCHIOSTRO)


@app("taxi", "E8B923")
def _(f):
    f.r(13, 5.4, 23, 10, INCHIOSTRO, 1.2)
    f.p([(11.4, 11), (24.6, 11), (28, 18.6), (8, 18.6)], CARTA)
    f.p([(13, 12.8), (23, 12.8), (25.2, 18), (10.8, 18)], (120, 168, 190))
    f.r(6, 18, 30, 26.4, CARTA, 2.2)
    f.c(10, 21.8, 1.8, ORO)
    f.c(26, 21.8, 1.8, ORO)
    f.r(13.6, 21, 22.4, 23.4, INCHIOSTRO, 0.6)
    f.r(7.4, 25.6, 11.6, 30, INCHIOSTRO, 1)
    f.r(24.4, 25.6, 28.6, 30, INCHIOSTRO, 1)


@app("partenze", "1F5F8B")
def _(f):
    f.r(7.4, 5.4, 28.6, 28, CARTA, 3)
    f.r(11, 7.2, 25, 10, INCHIOSTRO, 0.8)
    f.r(12.4, 8, 20, 9.2, ORO)
    f.r(9.6, 11.6, 26.4, 20, (120, 178, 208), 1)
    f.r(17.6, 11.6, 18.4, 20, CARTA)
    f.c(11.6, 24, 1.6, ORO)
    f.c(24.4, 24, 1.6, ORO)
    f.r(15, 23, 21, 25, (160, 166, 174), 0.6)
    f.r(9, 27.4, 13, 31, INCHIOSTRO, 1)
    f.r(23, 27.4, 27, 31, INCHIOSTRO, 1)
    f.r(4.4, 12, 6.4, 17.6, CARTA, 0.8)
    f.r(29.6, 12, 31.6, 17.6, CARTA, 0.8)


@app("mezzi", "455A7A")
def _(f):
    for x in (9.8, 26.2):
        f.anello(x, 22.6, 6, 1.7, CARTA)
    f.l([(9.8, 22.6), (14.6, 13.4), (23.4, 13.4), (18, 22.6), (9.8, 22.6)], 1.5, ORO)
    f.l([(14.6, 13.4), (18, 22.6)], 1.5, ORO)
    f.l([(26.2, 22.6), (22.4, 10), (26, 9.2)], 1.5, CARTA)
    f.l([(13.8, 11), (14.8, 13.8)], 1.5, CARTA)
    f.l([(11.6, 10.8), (16.4, 10.8)], 1.9, CARTA)


@app("diario", "8B5E3C")
def _(f):
    f.r(8, 5.6, 26, 30, CARTA, 2)
    f.r(8, 5.6, 11.4, 30, (214, 192, 166), 1.4)
    for k in range(4):
        f.l([(14.4, 11 + k * 4), (23 if k != 3 else 19, 11 + k * 4)], 1.1, (170, 150, 130))
    f.p([(20.6, 5.6), (23.8, 5.6), (23.8, 11.6), (22.2, 10), (20.6, 11.6)], ROSSO)
    f.gira(38, lambda g: (g.r(25.4, 12, 28.6, 27, ORO, 0.4), g.p([(25.4, 27), (28.6, 27), (27, 31)], CARTA), g.p([(26.4, 29.4), (27.6, 29.4), (27, 31)], INCHIOSTRO), g.r(25.4, 10, 28.6, 12.4, ROSSO, 0.8)), 27, 21)


@app("pacchi", "B07A42")
def _(f):
    f.p([(18, 5.6), (30, 11.4), (18, 17.4), (6, 11.4)], (246, 226, 194))
    f.p([(6, 12.6), (17.4, 18.4), (17.4, 31), (6, 25)], CARTA)
    f.p([(30, 12.6), (18.6, 18.4), (18.6, 31), (30, 25)], (226, 202, 166))
    f.p([(11.4, 8.8), (14.2, 7.4), (26.2, 13.4), (23.4, 14.8)], ROSSO)
    f.p([(23.4, 16), (26.2, 14.6), (26.2, 19.4), (23.4, 20.8)], mix(ROSSO, (0, 0, 0), 0.14))


@app("memoria", "3A3A3A")
def _(f):
    alone = Image.new("RGBA", (G, G), (0, 0, 0, 0))
    ImageDraw.Draw(alone).ellipse([9 * S, 2 * S, 27 * S, 20 * S], fill=(255, 206, 110, 120))
    f.im.alpha_composite(alone.filter(ImageFilter.GaussianBlur(3 * S)))
    f.d = ImageDraw.Draw(f.im)
    f.r(14.4, 16, 21.6, 29.4, CARTA, 1)
    f.r(14.4, 16, 16.4, 29.4, (226, 220, 206), 0.8)
    f.l([(18, 13.6), (18, 16.4)], 0.8, INCHIOSTRO)
    f.p([(18, 5.4), (20.6, 10.4), (20.2, 13), (18, 14.4), (15.8, 13), (15.4, 10.4)], ORO)
    f.p([(18, 9), (19.3, 11.6), (18, 13.6), (16.7, 11.6)], CARTA)
    f.e(10.4, 28, 25.6, 31.6, (188, 182, 170))


@app("storia", "8A6D3B")
def _(f):
    f.anello(11.4, 14.4, 4.2, 1.6, CARTA)
    f.anello(24.6, 14.4, 4.2, 1.6, CARTA)
    f.r(13.6, 5, 22.4, 7.4, CARTA, 0.8)
    f.r(15.4, 7, 20.6, 12, CARTA)
    f.p([(15.4, 11), (20.6, 11), (26, 16), (25.4, 21.6), (20, 29), (16, 29), (10.6, 21.6), (10, 16)], CARTA)
    f.r(14.4, 28.6, 21.6, 31, CARTA, 0.6)
    f.p([(10.2, 17), (25.8, 17), (25.5, 20.4), (10.5, 20.4)], (176, 82, 48))
    for k in range(5):
        f.p([(11.4 + k * 2.8, 20), (12.8 + k * 2.8, 17.4), (14.2 + k * 2.8, 20)], CARTA)


@app("provincia", "2F6F8F")
def _(f):
    # la forma della provincia di Trapani, a grandi linee, con le Egadi
    f.p([(14.2, 7.2), (17, 6), (20.4, 9.4), (24, 7.8), (29.4, 10.4), (31.2, 15), (29.8, 20.6), (26.2, 23), (26.8, 27.6), (22, 30.2), (16.2, 27.4), (12.6, 24.4), (11, 18.4), (11.6, 13.4)], (232, 220, 178))
    f.p([(24, 7.8), (29.4, 10.4), (31.2, 15), (25, 15.4), (21.4, 12.4)], (200, 212, 146))
    for x, y, r in ((7.4, 14.6, 1.7), (7.6, 18.4, 1.3), (4.6, 12.4, 1.1)):
        f.c(x, y, r, (232, 220, 178))
    f.c(12.8, 13.2, 2.4, ROSSO)
    f.c(12.8, 13.2, 1, CARTA)


@app("pizzini", "6B5B45")
def _(f):
    f.gira(-9, lambda g: (g.p([(7, 9), (29, 9), (29, 27), (7, 27)], CARTA), g.p([(7, 9), (29, 9), (29, 15), (7, 15)], (238, 230, 212)), g.p([(7, 21), (29, 21), (29, 27), (7, 27)], (230, 220, 200)),
                          *[g.l([(10.4, y), (w, y)], 1.1, (120, 108, 92)) for y, w in ((12.2, 25), (18, 22), (24, 16))]))
    f.c(24.4, 23.6, 4.3, (170, 40, 40))
    f.c(24.4, 23.6, 2.5, (204, 72, 64))


@app("meteo", "4A90C2")
def _(f):
    for k in range(8):
        a = k * math.pi / 4
        f.l([(13.4 + 8.4 * math.cos(a), 12.6 + 8.4 * math.sin(a)), (13.4 + 10.6 * math.cos(a), 12.6 + 10.6 * math.sin(a))], 1.5, ORO)
    f.c(13.4, 12.6, 6.2, ORO)
    for x, y, r in ((14, 21.6, 4.4), (19.6, 18.6, 5.8), (25.4, 21.4, 4.6)):
        f.c(x, y, r, CARTA)
    f.r(13, 20.4, 26.6, 26, CARTA, 2.8)
    for x in (15.4, 20, 24.6):
        f.l([(x, 28.4), (x - 1, 31)], 1.4, (196, 226, 246))


def stella(f, x, y, r, c):
    f.p([(x + (r if k % 2 == 0 else r * 0.45) * math.sin(k * math.pi / 5), y - (r if k % 2 == 0 else r * 0.45) * math.cos(k * math.pi / 5)) for k in range(10)], c)


@app("stelle", "E0A526")
def _(f):
    stella(f, 18, 15.4, 10.4, CARTA)
    stella(f, 9.4, 27, 4.4, CARTA)
    stella(f, 26.6, 27, 4.4, CARTA)
    stella(f, 18, 28.6, 3.2, (250, 226, 160))


@app("universita", "6B4A8C")
def _(f):
    f.p([(10.4, 16), (25.6, 16), (25.6, 25), (18, 28.4), (10.4, 25)], (214, 200, 232))
    f.p([(18, 7), (32, 14), (18, 21), (4, 14)], CARTA)
    f.l([(28.4, 15.6), (28.4, 25)], 1.1, ORO)
    f.c(28.4, 26.4, 1.9, ORO)


@app("salute", "2A8E96")
def _(f):
    def cuore(c, k):
        pts = []
        for i in range(80):
            t = i * math.pi / 40
            pts.append((18 + k * 16 * math.sin(t) ** 3, 17.4 - k * (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t))))
        f.p(pts, c)
    cuore(CARTA, 0.86)
    f.l([(7.6, 17.6), (13, 17.6), (15.6, 12), (19.4, 23), (22, 17.6), (28.4, 17.6)], 1.8, ROSSO)


def icona(nome):
    colore, fa = SEGNI[nome]
    segno = Foglio()
    fa(segno)
    base = tessera(colore)
    # l'ombra del segno sulla tessera, appena sotto
    ombra = Image.new("RGBA", (G, G), (0, 0, 0, 0))
    ombra.putalpha(segno.im.getchannel("A").point(lambda v: v * 70 // 255))
    base.alpha_composite(ombra.filter(ImageFilter.GaussianBlur(S * 0.8)), (0, round(S * 1.1)))
    base.alpha_composite(segno.im)
    masc = Image.new("L", (G, G), 0)
    ImageDraw.Draw(masc).rounded_rectangle([0, 0, G - 1, G - 1], radius=8 * S, fill=255)
    a = base.getchannel("A")
    base.putalpha(Image.composite(a, Image.new("L", (G, G), 0), masc))
    return base.resize((N, N), Image.LANCZOS)


def main():
    os.makedirs(OUT, exist_ok=True)
    for nome in SEGNI:
        icona(nome).save(os.path.join(OUT, nome + ".png"), optimize=True)
        with open(os.path.join(OUT, nome + ".png.mcmeta"), "w", encoding="utf-8", newline="\n") as f:
            f.write('{\n\t"texture": {\n\t\t"blur": true,\n\t\t"clamp": true\n\t}\n}\n')
    print(len(SEGNI), "icone in", OUT[len(HERE) + 1:].replace(os.sep, "/"))
    if len(sys.argv) > 2 and sys.argv[1] == "foglio":
        col, k = 9, 132
        righe = (len(SEGNI) + col - 1) // col
        f = Image.new("RGB", (col * k + 20, righe * (k + 6) + 20), (34, 66, 92))
        d = ImageDraw.Draw(f)
        font = ImageFont.truetype("arial.ttf", 15)
        for i, nome in enumerate(SEGNI):
            x, y = 10 + i % col * k, 10 + i // col * (k + 6)
            grande = icona(nome).resize((104, 104), Image.LANCZOS)
            f.paste(grande, (x + 14, y + 4), grande)
            d.text((x + k / 2, y + 122), nome, font=font, fill=(255, 255, 255), anchor="mm")
        f.save(sys.argv[2], quality=92)
        print(sys.argv[2], f.size)


if __name__ == "__main__":
    main()
