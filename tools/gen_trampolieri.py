#!/usr/bin/env python3
"""
The birds that wade in the salt pans of Trapani, made of free faces (phase 15 [BA E-70]): the flamingo made anew, and four of those one sees most in the reserve beside it, the little egret, the spoonbill,
the avocet, the black-winged stilt. All on the bones of the flamingo that was made of boxes, so that they walk, feed, sleep and fly with its clips; each with its own body, neck, legs and bill, drawn at 32
units to the metre and made smaller by the renderer (Specie.scala).

    python tools/gen_trampolieri.py                      the faces the game reads, the sheets, the projects through the MCP of Blockbench
    python tools/gen_trampolieri.py --foglio out.png     only a picture of the five
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ROOT, Mcp  # noqa: E402
from entita_bb import hexc, mix  # noqa: E402
from facce_bb import Cosa, foglio, quadrato  # noqa: E402
from gen_statue import lerp, smooth  # noqa: E402

SHEET = os.path.join(ROOT, "src", "features", "personaggi", "client", "resources", "assets", "trapani_mafia", "textures", "entity", "fauna", "nuovi")


class Uccello(Cosa):
    """A bird: what is drawn goes on the bone one says."""

    def __init__(self, seed, legs, neck):
        super().__init__(seed, 64, 64)
        self.shaded = False
        self.bones.clear()
        self.legs, self.neck = legs, neck
        hip, up = 22 * legs, 22 * legs - 22
        self.up, self.hip = up, hip
        self.bone("body", (0, 27 + up, 0))
        self.bone("tail", (0, 28 + up, 9), "body", (14, 0, 0))
        y = 28 + up
        above = "body"
        for k in range(4):
            self.bone("neck_%d" % (k + 1), (0, y, -6.5), above)
            above = "neck_%d" % (k + 1)
            y += 7 * neck
        self.top = y
        self.bone("head", (0, y, -6.5), above)
        self.bone("folded", (0, 27 + up, 0), "body")
        for side, s in (("right", 1), ("left", -1)):
            self.bone(side + "_wing", (4 * s, 29.5 + up, -5), "body")
            self.bone(side + "_tip", (14 * s, 29.5 + up, -5), side + "_wing")
            self.bone(side + "_leg", (2 * s, hip, 1))
            self.bone(side + "_shin", (2 * s, hip / 2, 1), side + "_leg")
            self.bone(side + "_foot", (2 * s, 0.5, 1), side + "_shin")
        self.on = "body"

    def su(self, bone):
        self.on = bone
        return self

    def quad(self, bone, group, points, uvs, inside=None, towards=None):
        super().quad(self.on, group, points, uvs, inside, towards)

    # ---------------------------------------------------------------- the parts

    def corpo(self, plume, breast=None, fat=1.0):
        u = self.up
        self.su("body").di(plume)
        path = [(0, 28.6 + u, 10.2, 1.0), (0, 28.0 + u, 8.2, 2.3), (0, 26.9 + u, 5, 3.7 * fat), (0, 26.2 + u, 1, 4.5 * fat), (0, 26.2 + u, -2.6, 4.4 * fat), (0, 27.0 + u, -5.4, 3.4 * fat), (0, 28.0 + u, -7.2, 2.0)]
        r = random.Random(5)
        rows = [[r.uniform(-0.08, 0.08) for _ in range(12)] for _ in path]
        self.tubo("corpo", path, sides=12, lit=lambda a, c: 0.62 + 0.3 * math.sin(math.tau * (c % 12 + 0.5) / 12) * -1 + rows[a][c % 12], flat=1.0)
        if breast:
            self.di(breast).tubo("petto", [(0, 26.4 + u, -4.6, 3.4 * fat), (0, 27.0 + u, -6.4, 2.7), (0, 27.8 + u, -7.6, 1.7)], sides=10, lit=0.7)
        self.su("tail").di(plume)
        for k in range(-2, 3):
            self.doppio("coda", [(k * 0.9 - 0.7, 28.4 + u, 9.0), (k * 0.9 + 0.7, 28.4 + u, 9.0), (k * 1.25 + 0.6, 28.0 + u, 13.4 - abs(k) * 0.5), (k * 1.25 - 0.6, 28.0 + u, 13.4 - abs(k) * 0.5)], [0.5, 0.5, 0.75, 0.75], 0.45)

    def collo(self, plume, thick=1.15, nape=None):
        y = 28 + self.up
        for k in range(4):
            self.su("neck_%d" % (k + 1)).di(plume)
            a, b = thick * (1.35 if k == 0 else 1.02 - 0.05 * k), thick * (1.0 - 0.05 * k)
            step = 7 * self.neck
            self.tubo("collo_%d" % (k + 1), [(0, y - 0.2, -6.5, a), (0, y + step * 0.5, -6.5, (a + b) / 2 * 0.98), (0, y + step + 0.1, -6.5, b)], sides=8, lit=lambda r, c: 0.66 + 0.1 * math.sin(c * 1.9 + r))
            self.palla("giunto", (0, y, -6.5), a * 1.02, 8, 5, lit=0.64)
            if nape and k > 0:  # the dark line behind it: the avocet
                self.di(nape).tubo("nuca", [(0, y - 0.2, -6.5 + b * 0.75, b * 0.7), (0, y + step + 0.1, -6.5 + b * 0.75, b * 0.68)], sides=6, lit=0.6)
            y += step

    def testa(self, plume, r=1.65, long=1.15, eye="occhio", cap=None):
        y = self.top + 0.9
        self.su("head").di(plume).palla("testa", (0, y, -7.0), r, 9, 6, (0.88, 0.95, long), 0.7)
        if cap:
            self.di(cap).palla("calotta", (0, y + r * 0.3, -6.8), r * 0.98, 9, 5, (0.86, 0.8, long * 0.98), 0.62)
        for s in (-1, 1):
            self.di("occhio").palla("occhio", (s * r * 0.78, y + r * 0.22, -7.0 - r * 0.42), r * 0.2, 5, 4, lit=0.9)
            self.di("nero").palla("pupilla", (s * r * 0.9, y + r * 0.22, -7.0 - r * 0.46), r * 0.11, 4, 3, lit=0.1)
        return y

    def zampe(self, leg, thigh, foot=None, thick=0.5, web=False):
        for side, s in (("right", 1), ("left", -1)):
            x = 2 * s
            self.su(side + "_leg").di(thigh).tubo("coscia", [(x, self.hip + 1.4, 1, 1.35), (x, self.hip - 1.4, 1, 1.0), (x, self.hip - 3.2 * self.legs, 1, thick * 1.05)], sides=7, lit=0.62)
            self.di(leg).tubo("gamba", [(x, self.hip - 2.8 * self.legs, 1, thick), (x, self.hip / 2, 1, thick * 0.92)], sides=6)
            self.su(side + "_shin").palla("ginocchio", (x, self.hip / 2, 1), thick * 1.7, 7, 5, lit=0.55)
            self.tubo("tarso", [(x, self.hip / 2, 1, thick * 0.9), (x, 0.5, 1, thick * 0.85)], sides=6)
            self.su(side + "_foot").di(foot or leg)
            tips = [(x + 2.1 * math.sin(a), 0.22, 1 - 3.6 * math.cos(a)) for a in (-0.62, 0.0, 0.62)]
            for t in tips:
                self.tubo("dito", [(x, 0.55, 1, thick * 0.7), (t[0], t[1], t[2], thick * 0.34)], sides=4)
            self.tubo("dito", [(x, 0.5, 1, thick * 0.6), (x, 0.25, 2.3, thick * 0.3)], sides=4)
            if web:
                for a, b in zip(tips, tips[1:]):
                    self.doppio("palma", [(x, 0.4, 0.7), a, b], 0.6, 0.45)

    def ali(self, paint, folded, dark):
        """paint(x, z): the colour of the open wing from above, x along it from 0 to 22, z from the leading edge 0 to 1 behind."""
        u = self.up
        up = self.region(24, 14, lambda i, j: paint(i * 22 / 23, j / 13), 0.03)
        low = self.region(24, 14, lambda i, j: mix(paint(i * 22 / 23, j / 13), hexc("#FFFFFF"), 0.12), 0.03)

        def edge(x):  # how deep it is, and where its leading edge runs
            t = x / 22
            return -1.0 - 1.4 * math.sin(math.pi * min(1, t * 1.1)) + 5.2 * max(0, t - 0.55) ** 1.5, (9.6 - 1.4 * t - 5.2 * t ** 3)
        for side, s in (("right", 1), ("left", -1)):
            for bone, x0, x1, n in ((side + "_wing", 0, 10, 4), (side + "_tip", 10, 22, 6)):
                self.su(bone)
                for k in range(n):
                    a, b = lerp(x0, x1, k / n), lerp(x0, x1, (k + 1) / n)
                    (za, da), (zb, db) = edge(a), edge(b)
                    for j in range(3):
                        p, q = j / 3, (j + 1) / 3
                        notch = 0.9 if j == 2 and bone.endswith("tip") else 0  # the fingers of the hand
                        pts = [(s * (4 + a), 29.5 + u + 0.7 * math.sin(math.pi * p) * (1 - a / 26), za - 5 + da * p), (s * (4 + b), 29.5 + u + 0.7 * math.sin(math.pi * p) * (1 - b / 26), zb - 5 + db * p),
                               (s * (4 + b), 29.5 + u + 0.7 * math.sin(math.pi * q) * (1 - b / 26), zb - 5 + db * q - notch), (s * (4 + a), 29.5 + u + 0.7 * math.sin(math.pi * q) * (1 - a / 26), za - 5 + da * q)]
                        uv = [(a / 22, p), (b / 22, p), (b / 22, q), (a / 22, q)]
                        for sheet, high in ((up, 9), (low, -9)):
                            self.quad("statua", "ala", [(x, y + (0.0 if high > 0 else -0.12), z) for x, y, z in pts], [sheet.at(*v) for v in uv], towards=(pts[0][0], pts[0][1] + high, pts[0][2] + 2))
            # the wing folded along the body: two skins of feathers and the dark points that cross over the tail
            self.su("folded").di(folded)
            self.tubo("ala_chiusa", [(s * 3.0, 28.6 + u, -5.4, 0.8), (s * 3.9, 28.0 + u, -3, 2.7), (s * 4.0, 27.6 + u, 1.5, 3.2), (s * 3.2, 27.9 + u, 6, 2.2), (s * 2.0, 28.6 + u, 9.6, 0.6)], sides=9, flat=0.36,
                      lit=lambda r, c: 0.6 + 0.16 * ((r + c) % 2))
            self.di(dark).tubo("remiganti", [(s * 3.7, 26.9 + u, 3.4, 1.0), (s * 2.7, 27.3 + u, 8, 1.1), (s * 1.0, 28.0 + u, 13.2, 0.25)], sides=6, flat=0.4, lit=0.55)

    def finito(self):
        return quadrato(self)


def bill(s, points, sides=6, stuff="becco"):
    s.di(stuff).tubo("becco", points, sides=sides, lit=0.6)


def fenicottero():
    s = Uccello(8701, 1.0, 1.0)
    s.mat("piuma", "#E9A79C", "#FFEDE6").mat("corallo", "#C8483C", "#F79A86").mat("nero", "#121214", "#3A3B40").mat("zampa", "#B5566A", "#F2A3AC").mat("becco", "#C98A94", "#F6D3D2").mat("occhio", "#C9A52C", "#FFF08A")
    plume, coral, black = hexc("#F7CFC6"), hexc("#EE6E5C"), hexc("#1C1C20")
    s.corpo("piuma")
    s.collo("piuma", 1.12)
    y = s.testa("piuma", 1.75)
    bill(s, [(0, y - 0.1, -8.6, 0.95), (0, y + 0.1, -10.2, 1.0), (0, y - 0.7, -11.6, 0.98)], 8)
    s.di("nero").tubo("punta", [(0, y - 0.7, -11.55, 1.0), (0, y - 1.9, -12.4, 0.8), (0, y - 3.0, -12.7, 0.3)], sides=8, lit=0.5)
    s.zampe("zampa", "piuma", thick=0.52, web=True)
    s.ali(lambda x, z: black if z > 0.62 - (0.4 if x > 11 else 0) else coral if z < 0.34 else mix(coral, plume, 0.45), "corallo", "nero")
    return s.finito()


def garzetta():
    """The little egret: all white, the black bill like a dagger, the yellow slippers; two long feathers from the nape."""
    s = Uccello(8702, 0.86, 0.82)
    s.mat("piuma", "#B9C4CC", "#FFFFFF", 0.015).mat("nero", "#141517", "#46494F").mat("becco", "#141517", "#3A3D42").mat("piede", "#B08A14", "#FFE05A").mat("occhio", "#C9B53C", "#FFF6A0").mat("redini", "#8FA3A0", "#C9D6CF")
    s.corpo("piuma", fat=0.86)
    s.collo("piuma", 0.98)
    y = s.testa("piuma", 1.5, 1.3)
    s.di("redini").tubo("redini", [(0, y, -8.2, 0.75), (0, y - 0.05, -9.2, 0.5)], sides=6)
    bill(s, [(0, y - 0.05, -9.0, 0.52), (0, y - 0.2, -11.6, 0.36), (0, y - 0.45, -14.6, 0.08)])
    s.di("piuma")
    for x in (-0.3, 0.3):
        s.tubo("ciuffo", [(x, y + 0.7, -5.8, 0.2), (x * 1.6, y - 0.2, -3.2, 0.16), (x * 2.4, y - 1.9, -1.2, 0.06)], sides=4, lit=0.8)
    s.su("body")
    for x in (-1.4, 0, 1.4):  # the fine plumes on its back
        s.tubo("aigrette", [(x, 30.2 + s.up, 2, 0.3), (x * 1.2, 29.6 + s.up, 8, 0.2), (x * 1.5, 28.0 + s.up, 13.5, 0.05)], sides=4, lit=0.85)
    s.zampe("nero", "piuma", "piede", 0.46)
    white = hexc("#F6F9FB")
    s.ali(lambda x, z: mix(white, hexc("#C3CED6"), 0.5 if z > 0.6 and int(x) % 3 == 0 else 0.15 * z), "piuma", "piuma")
    return s.finito()


def spatola():
    """The spoonbill: white, a band of ochre on its breast, the long bill flat as a spoon, black with a yellow end."""
    s = Uccello(8703, 0.82, 0.84)
    s.mat("piuma", "#BCC2C6", "#FFFFFF", 0.015).mat("ocra", "#D9A74E", "#FFE9B8").mat("nero", "#17181A", "#44474C").mat("becco", "#1A1B1E", "#4B4E54").mat("giallo", "#B98A16", "#FFDF6B").mat("occhio", "#9C2A1E", "#E8604A")
    s.corpo("piuma", "ocra")
    s.collo("piuma", 1.08)
    y = s.testa("piuma", 1.65, 1.2)
    # the bill: seen from above it opens at the end
    s.di("becco")
    wide = [(-8.6, 0.85), (-10.6, 0.62), (-13.4, 0.6), (-15.2, 1.0), (-16.6, 1.5), (-17.8, 1.35), (-18.5, 0.6)]
    for k, ((z0, w0), (z1, w1)) in enumerate(zip(wide, wide[1:])):
        s.di("becco" if k < 3 else "giallo" if k > 3 else "becco")
        y0, y1 = y - 0.1 - 0.12 * k, y - 0.1 - 0.12 * (k + 1)
        h0, h1 = 0.5 - 0.06 * k, 0.5 - 0.06 * (k + 1)
        top = [(-w0, y0 + h0 * 0.4, z0), (w0, y0 + h0 * 0.4, z0), (w1, y1 + h1 * 0.4, z1), (-w1, y1 + h1 * 0.4, z1)]
        low = [(-w0, y0 - h0 * 0.6, z0), (w0, y0 - h0 * 0.6, z0), (w1, y1 - h1 * 0.6, z1), (-w1, y1 - h1 * 0.6, z1)]
        mid = (0, (y0 + y1) / 2, (z0 + z1) / 2)
        s.quad("statua", "becco", top, [s.tone(0.62 + 0.1 * (k % 2), q) for q in range(4)], mid)
        s.quad("statua", "becco", low, [s.tone(0.35, q) for q in range(4)], mid)
        for a, b in ((0, 3), (1, 2)):
            s.quad("statua", "becco", [top[a], top[b], low[b], low[a]], [s.tone(0.5, q) for q in range(4)], mid)
    s.di("piuma")
    for x in (-0.5, 0, 0.5):
        s.tubo("ciuffo", [(x, y + 0.9, -5.8, 0.3), (x * 1.5, y + 0.2, -3.6, 0.24), (x * 2.2, y - 1.4, -2.0, 0.08)], sides=4, lit=0.75)
    s.zampe("nero", "piuma", thick=0.52)
    white = hexc("#F7F9FA")
    s.ali(lambda x, z: hexc("#2A2C30") if x > 19.5 and z > 0.5 else mix(white, hexc("#C6CED3"), 0.5 if z > 0.6 and int(x) % 3 == 0 else 0.12 * z), "piuma", "piuma")
    return s.finito()


def avocetta():
    """The avocet: white and black as if somebody had drawn it, blue-grey legs, the thin bill that turns up."""
    s = Uccello(8704, 0.8, 0.56)
    s.mat("piuma", "#BCC2C6", "#FFFFFF", 0.015).mat("nero", "#0F1012", "#3C3E44").mat("becco", "#0F1012", "#3A3C41").mat("zampa", "#5E7C94", "#B7D0E0").mat("occhio", "#5A2A1A", "#A85A3A")
    s.corpo("piuma")
    s.collo("piuma", 1.12, "nero")
    y = s.testa("piuma", 1.72, 1.15, cap="nero")
    bill(s, [(0, y - 0.1, -8.6, 0.42), (0, y - 0.45, -11.0, 0.3), (0, y - 0.35, -13.4, 0.2), (0, y + 0.5, -15.4, 0.12), (0, y + 1.5, -16.6, 0.04)], 5)
    s.zampe("zampa", "piuma", thick=0.44, web=True)
    white, black = hexc("#F7F9FA"), hexc("#17181B")
    s.ali(lambda x, z: black if x > 14 or 0.2 < z < 0.42 and x < 13 else white, "piuma", "nero")
    s.su("folded").di("nero")
    for side in (-1, 1):  # the black band along the folded wing
        s.tubo("banda", [(side * 3.9, 29.4 + s.up, -4.4, 0.3), (side * 4.75, 28.9 + s.up, 0, 0.75), (side * 4.1, 28.7 + s.up, 5, 0.6), (side * 2.6, 28.9 + s.up, 9, 0.2)], sides=6, flat=0.5, lit=0.5)
    return s.finito()


def cavaliere():
    """The black-winged stilt: black above, white below, the thin straight bill, and the longest pink legs of all."""
    s = Uccello(8705, 1.06, 0.48)
    s.mat("piuma", "#BCC2C6", "#FFFFFF", 0.015).mat("nero", "#0F1114", "#33404A").mat("becco", "#0F1012", "#3A3C41").mat("zampa", "#C2405E", "#FF9CB0").mat("occhio", "#8E1A18", "#F0564A")
    s.corpo("piuma", fat=0.84)
    s.collo("piuma", 1.0)
    y = s.testa("piuma", 1.6, 1.12, cap="nero")
    bill(s, [(0, y - 0.1, -8.4, 0.34), (0, y - 0.25, -11.4, 0.2), (0, y - 0.35, -14.6, 0.05)], 5)
    s.zampe("zampa", "piuma", thick=0.4)
    white, black = hexc("#F7F9FA"), hexc("#14181C")
    s.ali(lambda x, z: black, "nero", "nero")
    s.su("folded").di("nero").tubo("dorso", [(0, 29.6 + s.up, -5, 0.6), (0, 30.0 + s.up, -1, 1.9), (0, 29.6 + s.up, 4, 1.8), (0, 29.0 + s.up, 8, 0.6)], sides=8, flat=0.5, lit=0.45)
    return s.finito()


ALL = {"fenicottero": fenicottero, "garzetta": garzetta, "spatola": spatola, "avocetta": avocetta, "cavaliere_ditalia": cavaliere}


def main(argv):
    models = {n: f() for n, f in ALL.items()}
    if "--foglio" in argv:
        foglio(argv[argv.index("--foglio") + 1], models, 420, 5, -48, 8)
        return
    os.makedirs(SHEET, exist_ok=True)
    mcp = Mcp()
    try:
        for name, m in models.items():
            m.write("personaggi", name)
            m.img.save(os.path.join(SHEET, name + ".png"), optimize=True)
            m.project(mcp, "trampolieri", name, [(name, m.img)])
        young = models["fenicottero"].img.convert("RGBA")  # the first year they are grey
        px = young.load()
        for j in range(young.height):
            for i in range(young.width):
                r, g, b, a = px[i, j]
                v = int(0.3 * r + 0.45 * g + 0.25 * b)
                px[i, j] = tuple(int(lerp(q, w, 0.86)) for q, w in zip((r, g, b), (v, int(v * 0.96), int(v * 0.9)))) + (a,)
        young.save(os.path.join(SHEET, "fenicottero_giovane.png"), optimize=True)
    finally:
        mcp.close()


if __name__ == "__main__":
    main(sys.argv[1:])
