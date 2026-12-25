"""
Blocks made of free faces (phase 15 [NC3-204]): what tools/gen_facce.py draws with. A Cosa is a mesh in the coordinates of the pieces of furniture: sixteen to the block, the piece looks north, its first
cell goes from 0 to 16, the others are east, above and in front of it (z less than 0). It has as many stuffs as one wants, each a ramp from the deep to the light in one little sheet; how light a corner is
says how deep it lies, and the shade the game gives by the nearest of the six sides is made good, so that what is round looks round.

It writes art/blockbench/facce/<name>.facce.json (corners, places in the sheet, light, group), read by tools/sync_arredi.py, which puts the faces into the block models beside the old boxes; the sheet,
art/blockbench/textures/<sheet>_facce.png; and, through the MCP, the project art/blockbench/facce/<name>.bbmodel.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ART  # noqa: E402
from entita_bb import hexc, mix  # noqa: E402
from gen_statue import Statua, lerp, smooth  # noqa: E402
from mesh_bb import Mesh, cross, sub  # noqa: E402

STEPS = 24  # how many tones a stuff has


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


class Cosa(Statua):
    def __init__(self, seed, w=64, h=64):
        Mesh.__init__(self, seed, w, h)
        self.bone("statua", (0, 0, 0))
        self.stuffs, self.ramp, self.glow, self.lights, self.shaded = {}, None, 0, [], True

    # ---------------------------------------------------------------- stuffs

    def mat(self, name, deep, light, grain=0.03, high=6, paint=None):
        """A stuff: from its deepest tone to its lightest. paint(i, j, colour) may change a pixel: the grain of a wood, a stripe."""
        a, b = hexc(deep), hexc(light)

        def draw(i, j):
            c = mix(a, b, smooth(i / (STEPS - 1)))
            return paint(i, j, c) if paint else c
        ramp = self.region(STEPS, high, draw, grain)
        self.stuffs[name] = (ramp, [lum(mix(a, b, smooth(i / (STEPS - 1)))) for i in range(STEPS)])
        self.ramp, self.tones = self.stuffs[name]
        return self

    def di(self, name, glow=0):
        """From here on, of that stuff; glow is the light its faces give."""
        self.ramp, self.tones = self.stuffs[name]
        self.glow = glow
        return self

    def tone(self, lit, seed=0.0):
        return self.ramp.at(max(0.0, min(1.0, lit)), (seed * 0.618) % 1)

    def quad(self, bone, group, points, uvs, inside=None, towards=None):
        before = len(self.quads)
        Mesh.quad(self, bone, group, points, uvs, inside, towards)
        if len(self.quads) == before:
            return
        self.lights.append(self.glow)
        r = self.ramp
        if not self.shaded or r is None:
            return
        b, g, pts, places = self.quads[-1]
        n = cross(sub(pts[2], pts[0]), sub(pts[3], pts[1]))
        size = math.sqrt(sum(v * v for v in n))
        if size < 1e-9:
            return
        n = [v / size for v in n]
        want = 0.6 * n[0] ** 2 + 0.8 * n[2] ** 2 + (1.0 if n[1] > 0 else 0.5) * n[1] ** 2
        k = max(range(3), key=lambda q: abs(n[q]))
        gets = 0.6 if k == 0 else 0.8 if k == 2 else 1.0 if n[1] > 0 else 0.5
        f = want / gets
        out = []
        for u, v in places:
            if r.u <= u <= r.u + r.w and r.v <= v <= r.v + r.h:
                i = min(STEPS - 1, max(0, int(u - r.u)))
                goal = self.tones[i] * f
                j = min(range(STEPS), key=lambda q: abs(self.tones[q] - goal))
                u = min(r.u + r.w - 0.02, max(r.u + 0.02, u + j - i))
            out.append((u, v))
        self.quads[-1] = (b, g, pts, out)

    # ---------------------------------------------------------------- shapes

    def giro(self, group, at, profile, sides=12, folds=None, lit=0.66, caps=(False, False), turn=0.0):
        """Rings one over the other round (x, z): (y, half width, half depth[, dx, dz]); lit is a number or lit(row, column)."""
        return self.lathe(group, [p if len(p) > 2 else (p[0], p[1], p[1]) for p in profile], sides, at, folds, turn, lit if callable(lit) else (lambda r, c: lit), caps)

    def conca(self, group, at, profile, sides=12, lit=0.5):
        """The inside of a bowl: the same rings, seen from within."""
        rows = []
        for p in profile:
            y, rx, rz = (p + (p[1],))[:3] if len(p) < 3 else p[:3]
            rows.append([(at[0] + rx * math.cos(2 * math.pi * (k + 0.5) / sides), y, at[1] + rz * math.sin(2 * math.pi * (k + 0.5) / sides)) for k in range(sides)])
        for r in range(len(rows) - 1):
            mid = (at[0], (rows[r][0][1] + rows[r + 1][0][1]) / 2 + 3, at[1])
            for c in range(sides):
                d = (c + 1) % sides
                t = lit(r, c) if callable(lit) else lit
                self.quad("statua", group, [rows[r][c], rows[r][d], rows[r + 1][d], rows[r + 1][c]], [self.tone(t, q + c) for q in range(4)], towards=mid)
        return rows

    def disco(self, group, at, y, rx, rz=None, sides=12, up=True, lit=0.75, folds=0.0):
        """A round flat thing: the oil in a pan, the lid of a pot."""
        rz = rx if rz is None else rz
        ring = [(at[0] + rx * math.cos(2 * math.pi * (k + 0.5) / sides), y + folds * math.sin(3 * k), at[1] + rz * math.sin(2 * math.pi * (k + 0.5) / sides)) for k in range(sides)]
        self.lid(group, ring, up, lit)

    def palla(self, group, c, r, sides=10, rows=6, flat=(1, 1, 1), lit=0.66):
        """A ball; flat squashes it along x, y, z."""
        rings = []
        for i in range(rows + 1):
            v = -math.pi / 2 + math.pi * i / rows
            w = max(0.03, math.cos(v))
            rings.append([(c[0] + r * flat[0] * w * math.cos(2 * math.pi * (k + 0.5 * (i % 2)) / sides), c[1] + r * flat[1] * math.sin(v), c[2] + r * flat[2] * w * math.sin(2 * math.pi * (k + 0.5 * (i % 2)) / sides)) for k in range(sides)])
        for i in range(rows):
            for k in range(sides):
                q = (k + 1) % sides
                a, b = rings[i], rings[i + 1]
                shift = i % 2
                # rows half a step apart: two triangles each
                if shift:
                    three = [[a[k], a[q], b[q]], [a[k], b[q], b[k]]]
                else:
                    three = [[a[k], a[q], b[k]], [a[q], b[q], b[k]]]
                if i == 0:
                    three = three[1:] if not shift else three[1:]
                if i == rows - 1:
                    three = three[:1]
                for t in three:
                    self.quad("statua", group, t, [self.tone(lit(i, k) if callable(lit) else lit, k + q2) for q2 in range(3)], c)

    def tubo(self, group, path, r=0.4, sides=6, lit=0.66, flat=1.0):
        """A pipe through points (x, y, z[, radius])."""
        self.limb(group, [p if len(p) > 3 else (*p, r) for p in path], sides, lit if callable(lit) else (lambda a, b: lit), flat)

    def anello(self, group, c, big, r, axis="y", sides=14, tube=5, lit=0.66, big2=None, first=0.0, last=2 * math.pi):
        """A ring, or a piece of one; big2 makes it an oval."""
        big2 = big if big2 is None else big2
        whole = last - first > 2 * math.pi - 0.01
        n = sides if whole else sides + 1
        rows = []
        for k in range(n):
            t = first + (last - first) * k / sides
            ct, st = math.cos(t), math.sin(t)
            ring = []
            for j in range(tube):
                a = 2 * math.pi * (j + 0.5) / tube
                far, off = r * math.cos(a), r * math.sin(a)
                p = ((big + far) * ct, (big2 + far) * st, off)
                x, y, z = (p[0], p[2], p[1]) if axis == "y" else (p[2], p[0], p[1]) if axis == "x" else (p[0], p[1], p[2])
                ring.append((c[0] + x, c[1] + y, c[2] + z))
            rows.append(ring)
        for k in range(sides if whole else sides):
            a, b = rows[k], rows[(k + 1) % n]
            mid = tuple(sum(p[i] for p in a + b) / (2 * tube) for i in range(3))
            for j in range(tube):
                q = (j + 1) % tube
                self.quad("statua", group, [a[j], a[q], b[q], b[j]], [self.tone(lit, j + s) for s in range(4)], mid)

    def scatola(self, group, a, b, lit=0.7, edge=0.0, turn=None):
        """A box with its corners taken off by `edge`; turn is (axis, degrees, about)."""
        (x0, y0, z0), (x1, y1, z1) = a, b
        e = min(edge, (x1 - x0) / 2.01, (y1 - y0) / 2.01, (z1 - z0) / 2.01)
        mid = [(p + q) / 2 for p, q in zip(a, b)]

        def put(p):
            if not turn:
                return p
            axis, deg, o = turn
            c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
            x, y, z = p[0] - o[0], p[1] - o[1], p[2] - o[2]
            if axis == "x":
                y, z = y * c - z * s, y * s + z * c
            elif axis == "y":
                x, z = x * c + z * s, -x * s + z * c
            else:
                x, y = x * c - y * s, x * s + y * c
            return x + o[0], y + o[1], z + o[2]
        m = put(tuple(mid))
        faces = []
        lo, hi = (x0, y0, z0), (x1, y1, z1)
        for k in range(3):
            i, j = [q for q in range(3) if q != k]
            for side in (0, 1):
                pts = []
                for u, v in ((0, 0), (1, 0), (1, 1), (0, 1)):
                    p = [0, 0, 0]
                    p[k] = (lo, hi)[side][k]
                    p[i] = lo[i] + e if u == 0 else hi[i] - e
                    p[j] = lo[j] + e if v == 0 else hi[j] - e
                    pts.append(tuple(p))
                faces.append((pts, lit + (0.06 if k == 1 and side else 0)))
        if e > 0:
            for k in range(3):  # the twelve edges
                i, j = [q for q in range(3) if q != k]
                for si in (0, 1):
                    for sj in (0, 1):
                        pts = []
                        for end, first in ((0, 1), (1, 1), (1, 0), (0, 0)):
                            p = [0, 0, 0]
                            p[k] = lo[k] + e if end == 0 else hi[k] - e
                            p[i] = ((lo[i] + e, lo[i]) if si == 0 else (hi[i] - e, hi[i]))[first]
                            p[j] = ((lo[j], lo[j] + e) if sj == 0 else (hi[j], hi[j] - e))[first]
                            pts.append(tuple(p))
                        faces.append((pts, lit + 0.16))
            for sx in (0, 1):
                for sy in (0, 1):
                    for sz in (0, 1):
                        s = (sx, sy, sz)
                        pts = []
                        for k in range(3):
                            p = [lo[q] + e if s[q] == 0 else hi[q] - e for q in range(3)]
                            p[k] = lo[k] if s[k] == 0 else hi[k]
                            pts.append(tuple(p))
                        faces.append((pts, lit + 0.2))
        for pts, t in faces:
            self.quad("statua", group, [put(p) for p in pts], [self.tone(t, q) for q in range(len(pts))], m)

    def doppio(self, group, pts, lits, back=None):
        """A leaf, a cloth: seen from both sides."""
        pts = list(pts)
        n = cross(sub(pts[1], pts[0]), sub(pts[2], pts[0]))
        size = math.sqrt(sum(v * v for v in n)) or 1
        mid = [sum(p[k] for p in pts) / len(pts) for k in range(3)]
        for s in (1, -1):
            t = lits if s == 1 or back is None else back
            self.quad("statua", group, pts, [self.tone(t[q] if isinstance(t, (list, tuple)) else t, q) for q in range(len(pts))], towards=tuple(mid[k] + s * 5 * n[k] / size for k in range(3)))

    def foglia(self, group, base, way, out, long, wide, bend=0.25, lit=0.7):
        """A leaf from its stalk: way is where it points, out the side its upper face looks at; folded along its middle."""
        def unit(v):
            m = math.sqrt(sum(q * q for q in v)) or 1
            return [q / m for q in v]
        way = unit(way)
        out = unit([o - w * sum(a * b for a, b in zip(out, way)) for o, w in zip(out, way)])
        side = cross(way, out)
        mid = [base[k] + way[k] * long * 0.5 + out[k] * long * bend * 0.35 for k in range(3)]
        tip = [base[k] + way[k] * long - out[k] * long * bend * 0.3 for k in range(3)]
        for s in (-1, 1):
            edge = [mid[k] + side[k] * s * wide / 2 + out[k] * wide * 0.16 for k in range(3)]
            self.doppio(group, [base, edge, tip, mid] if s > 0 else [base, mid, tip, edge], [lit - 0.12, lit + 0.12, lit + 0.05, lit - 0.2] if s > 0 else [lit - 0.12, lit - 0.2, lit + 0.05, lit + 0.02], lit - 0.22)

    def pannello(self, group, pts, region, back=False):
        """A drawing on a flat quad: its corners from the upper left, clockwise as one looks at it."""
        uv = [region.at(0, 0), region.at(1, 0), region.at(1, 1), region.at(0, 1)]
        keep, self.shaded = self.shaded, False
        n = cross(sub(pts[1], pts[0]), sub(pts[3], pts[0]))
        size = math.sqrt(sum(v * v for v in n)) or 1
        mid = [sum(p[k] for p in pts) / 4 for k in range(3)]
        for s in (-1, 1) if back else (-1,):
            self.quad("statua", group, pts, uv, towards=tuple(mid[k] + s * 5 * n[k] / size for k in range(3)))
        self.shaded = keep

    # ---------------------------------------------------------------- what is written

    def scrivi(self, name, sheet):
        """The faces, in sixteenths of a block and of the sheet."""
        w, h = self.size
        rows = []
        for (_, group, pts, uvs), light in zip(self.quads, self.lights):
            rows.append([round(v, 3) for p in pts for v in p] + [round(v * 16 / s, 3) for p in uvs for v, s in zip(p, (w, h))] + [light, group])
        os.makedirs(os.path.join(ART, "facce"), exist_ok=True)
        with open(os.path.join(ART, "facce", name + ".facce.json"), "w", encoding="utf-8", newline="\n") as f:
            f.write('{"foglio": %s, "facce": [\n%s\n]}\n' % (json.dumps(sheet + "_facce"), ",\n".join(json.dumps(r, separators=(",", ":")) for r in rows)))
        self.img.save(os.path.join(ART, "textures", sheet + "_facce.png"), optimize=True)
        return len(rows)


def quadrato(m):
    """The sheet as the atlas of the game wants it: its sides powers of two."""
    w, h = m.size
    need = max(1, sum(s[1] for s in m.shelves))
    high = 16
    while high < need:
        high *= 2
    m.img, m.size = m.img.crop((0, 0, w, high)), (w, high)
    return m


def foglio(out, models, px=300, cols=7, turn=-32, up=20):
    """All of them in one picture, drawn here with the shades of the game."""
    from PIL import Image, ImageDraw
    pic = Image.new("RGB", (px * cols, (px + 16) * -(-len(models) // cols)), "#20242C")
    d = ImageDraw.Draw(pic)
    a, b = math.radians(turn), math.radians(up)
    for n, (name, m) in enumerate(models.items()):
        ox, oy = px * (n % cols), (px + 16) * (n // cols)

        def eye(p):
            x, y, z = p
            x, z = x * math.cos(a) - z * math.sin(a), x * math.sin(a) + z * math.cos(a)
            y, z = y * math.cos(b) + z * math.sin(b), z * math.cos(b) - y * math.sin(b)
            return x, y, z
        seen = []
        for (_, _, pts, uvs), light in zip(m.quads, m.lights):
            f = [eye(p) for p in pts]
            c = cross(sub(f[2], f[0]), sub(f[3], f[1]))
            if c[2] > 1e-6:
                continue
            w = cross(sub(pts[2], pts[0]), sub(pts[3], pts[1]))
            k = max(range(3), key=lambda q: abs(w[q]))
            shade = 1.0 if light else 0.6 if k == 0 else 0.8 if k == 2 else 1.0 if w[1] > 0 else 0.5
            u, v = sum(p[0] for p in uvs) / 4, sum(p[1] for p in uvs) / 4
            t = m.img.getpixel((min(m.size[0] - 1, int(u)), min(m.size[1] - 1, int(v))))
            seen.append((f, uvs, [min(255, int(q * shade)) for q in t[:3]]))
        xs, ys = [p[0] for f, _, _ in seen for p in f], [p[1] for f, _, _ in seen for p in f]
        k = min((px - 30) / max(1, max(xs) - min(xs)), (px - 30) / max(1, max(ys) - min(ys)))
        mx, my = (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2
        for f, uvs, colour in sorted(seen, key=lambda q: -sum(p[2] for p in q[0])):
            d.polygon([(ox + px / 2 + (p[0] - mx) * k, oy + px / 2 - (p[1] - my) * k) for p in f], fill=tuple(colour))
        d.text((ox + 6, oy + px + 1), "%s  %d" % (name, len(m.quads)), fill="#C9CED3")
    pic.save(out)
    print(out, pic.size)
