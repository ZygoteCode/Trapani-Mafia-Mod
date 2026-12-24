"""
What the vehicles made of free faces have in common (phase 15 [NC3-201, NC3-207, NC3-213]): the colours, wheels, bars, turned pieces, a body that is the same on both sides, a cabin with its glass,
people whose hands are on what they hold. Used by mezzi_piccoli, mezzi_pesanti, mezzi_persone, mezzi_furgoni, mezzi_lavoro and put together by gen_mezzi.

Units of a sixteenth of a block, the front towards -z, the right side at +x, the ground at 0; the drawings are made at two pixels to the unit, thirty-two to the metre.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import caratteri  # noqa: E402
import gen_veicoli as old  # noqa: E402
from entita_bb import hexc, mix, plain, shade  # noqa: E402,F401
from gen_veicoli import AMBER, CHROME, COLOURS, LAMP, RED, SPARK, STEEL, TREAD, TYRE, WHITE  # noqa: E402,F401
from mesh_bb import cross, dot, length, sub  # noqa: E402

D = 2  # pixels to the unit, in the drawings
PANE, SHINE = (34, 46, 52, 104), (150, 172, 180, 112)
BLACK, PLASTIC, INSIDE = (24, 25, 27), (46, 47, 50), (66, 67, 72)
CREAM = (198, 194, 184)
BLUE, BLUE_SPARK = (44, 96, 226, 254), (150, 196, 255, 254)
NIENTE = (0, 0, 0, 0)  # what one livery has and another has not: its place in the sheet stays, and nothing is seen
right = lambda p: p  # noqa: E731
left = lambda p: (-p[0], p[1], p[2])  # noqa: E731


def smooth(t):
    t = min(1.0, max(0.0, t))
    return t * t * (3 - 2 * t)


def between(a, b, t):
    return tuple(p + (q - p) * t for p, q in zip(a, b))


def unit(v):
    n = length(v) or 1
    return tuple(c / n for c in v)


def away(p, v, t):
    return tuple(a + b * t for a, b in zip(p, v))


def written(text, i, j, mirrored, width):
    """Whether a pixel is ink of a line that begins at the left of a drawing width pixels wide; mirrored for the side one reads from its end."""
    return caratteri.punto(text, width - 1 - i if mirrored else i, j)


def lettera(text, z, y, z0, y0, hand, px=2.0):
    """Whether the point z, y of a flank is ink of a line that begins at z0 (its lesser z) with its upper edge at y0, px pixels of the letters to the unit: read from the side one stands on."""
    i, j = math.floor((z - z0) * px), math.floor((y0 - y) * px)
    return 0 <= i < caratteri.larga(text) and written(text, i, j, hand > 0, caratteri.larga(text))


# ---------------------------------------------------------------- wheels

def road_wheel(m, bone, pivot, r, wide, parent="body", hub=(178, 182, 188), sides=16, key="wheel", drawn=None, tread=None, deep=0.9, rim=0.68):
    """A wheel that turns about its middle: the tread, a shoulder narrower than it, the rim sunk in, the disc drawn at three pixels to the unit. drawn(a, b) gives another disc: a, b from -1 to 1."""
    m.bone(bone, pivot, parent)
    x, y, z = pivot
    out = 1 if x > 0 else -1
    if key not in m.where:
        px = 26

        def disc(i, j):
            a, b = (i + 0.5) / px * 2 - 1, (j + 0.5) / px * 2 - 1
            if drawn:
                return drawn(a, b)
            far, turn = math.hypot(a, b), math.atan2(b, a)
            if far > 0.93:
                return shade(hub, 0.62)
            if far > 0.8:
                return shade(hub, 1.12)
            if far < 0.2:
                return shade(hub, 1.16 if far < 0.13 else 0.7)
            bolt = min(abs(math.remainder(turn - n * math.pi / 2, 2 * math.pi)) for n in range(4))
            if 0.27 < far < 0.4 and bolt < 0.3:
                return shade(hub, 0.5)
            hole = abs(math.remainder(turn - math.pi / 8, math.pi / 4))
            return BLACK if 0.5 < far < 0.72 and hole < 0.22 else shade(hub, 0.94 + 0.1 * (-b))
        m.where[key] = (m.region(48, 6, tread or (lambda i, j: shade(TREAD, 0.7) if (i + (j // 2) * 2) % 4 == 0 or j in (0, 5) else TYRE)), m.region(px, px, disc, 0), m.swatch(shade(TYRE, 1.12)), m.swatch(shade(TYRE, 0.8)),
                        m.swatch(shade(hub, 0.55)), m.swatch(BLACK))
    band, face, wall, dark, step, back = m.where[key]

    def ring(off, radius):
        return (x + out * off, y, z), (0, 0, radius), (0, radius, 0)
    half = wide / 2
    m.tube(bone, bone + "_battistrada", [ring(-half + 0.5, r), ring(half - 0.5, r)], sides, band)
    m.tube(bone, bone + "_spalla", [ring(half - 0.5, r), ring(half, r - 0.7), ring(half - 0.1, r * rim)], sides, wall)
    m.tube(bone, bone + "_spalla_dentro", [ring(-half, r - 0.8), ring(-half + 0.5, r)], sides, dark)
    # the step down to the rim is seen from outside: its faces look at the axis
    rows = [[(x + out * off, y + radius * math.sin(t), z + radius * math.cos(t)) for t in ((n + 0.5) * 2 * math.pi / sides for n in range(sides + 1))] for off, radius in ((half - 0.1, r * rim), (half - deep, r * (rim - 0.04)))]
    m.grid(bone, bone + "_gradino", rows, lambda p, q, c: step.middle(), towards=(x + out * (half - 0.5), y, z))
    m.disc(bone, bone + "_disco", ring(half - deep, r * (rim - 0.035)), sides, face, (x - out * half, y, z))
    m.disc(bone, bone + "_dietro", ring(-half, r - 0.8), 8, back, (x + out * half, y, z))


def moto_wheel(m, bone, pivot, r, wide, parent, hub=(178, 182, 188), sides=14, spokes=5):
    """The wheel of something on two wheels: a round tyre, and a rim one sees from both sides."""
    m.bone(bone, pivot, parent)
    x, y, z = pivot
    if "moto" not in m.where:
        px = 22

        def disc(i, j):
            a, b = (i + 0.5) / px * 2 - 1, (j + 0.5) / px * 2 - 1
            far, turn = math.hypot(a, b), math.atan2(b, a)
            if far > 0.98:
                return None
            if far > 0.8:
                return shade(hub, 1.1 if far < 0.92 else 0.75)
            if far < 0.24:
                return shade(hub, 0.66 if far < 0.12 else 1.05)
            return shade(hub, 1.0) if abs(math.remainder(turn - 0.3, 2 * math.pi / spokes)) < 0.3 - 0.12 * far else BLACK
        m.where["moto"] = (m.region(40, 5, lambda i, j: shade(TREAD, 0.7) if (i + abs(j - 2)) % 4 == 0 else TYRE), m.region(px, px, disc, 0), m.swatch(shade(TYRE, 1.12)))
    band, face, wall = m.where["moto"]
    ring = lambda off, radius: ((x + off, y, z), (0, 0, radius), (0, radius, 0))  # noqa: E731
    h = wide / 2
    m.tube(bone, bone + "_battistrada", [ring(-h * 0.6, r), ring(h * 0.6, r)], sides, band)
    for s in (1, -1):
        m.tube(bone, bone + "_spalla", [ring(s * h * 0.6, r), ring(s * h, r * 0.86), ring(s * h * 0.8, r * 0.7)], sides, wall)
        m.disc(bone, bone + "_disco", ring(s * h * 0.66, r * 0.72), sides, face, (x - s, y, z))


def ruota_raggi(m, bone, pivot, r, parent, tyre=0.55, sides=16):
    """The wheel of a bicycle: a thin round tyre, the rim, and the spokes on a picture one sees through."""
    m.bone(bone, pivot, parent)
    x, y, z = pivot
    if "raggi" not in m.where:
        px = 40

        def disc(i, j):
            a, b = (i + 0.5) / px * 2 - 1, (j + 0.5) / px * 2 - 1
            far, turn = math.hypot(a, b), math.atan2(b, a)
            if far > 1:
                return None
            if far > 0.9:
                return shade(CHROME, 0.86)
            if far < 0.1:
                return shade(CHROME, 0.7)
            return shade(CHROME, 0.8) if abs(math.remainder(turn, 2 * math.pi / 12)) * far < 0.026 else None
        m.where["raggi"] = (m.region(px, px, disc, 0), m.swatch(shade(TYRE, 1.05)), m.swatch(CHROME))
    face, wall, steel = m.where["raggi"]
    # the tyre: a ring of four sides
    around = [(t, math.cos(t), math.sin(t)) for t in ((n + 0.5) * 2 * math.pi / sides for n in range(sides + 1))]
    section = ((0, 1), (1, 0), (0, -1), (-1, 0), (0, 1))
    rows = [[(x + sx * tyre, y + (r - tyre + sr * tyre) * sn, z + (r - tyre + sr * tyre) * cs) for _, cs, sn in around] for sx, sr in section]
    for q in range(4):
        m.grid(bone, bone + "_gomma", rows[q:q + 2], lambda *_: wall.middle(), inside=lambda four: (x, *between((y, z), (sum(p[1] for p, _, _ in four) / 4, sum(p[2] for p, _, _ in four) / 4), (r - tyre) / max(0.1, math.hypot(sum(p[1] for p, _, _ in four) / 4 - y, sum(p[2] for p, _, _ in four) / 4 - z)))))
    for s in (1, -1):
        m.disc(bone, bone + "_raggi", ((x + s * 0.05, y, z), (0, 0, r - tyre * 1.6), (0, r - tyre * 1.6, 0)), 12, face, (x - s, y, z))
    m.tube(bone, bone + "_mozzo", [((x - 1.1, y, z), (0, 0, 0.5), (0, 0.5, 0)), ((x + 1.1, y, z), (0, 0, 0.5), (0, 0.5, 0))], 6, steel, (steel, steel))


# ---------------------------------------------------------------- bars and turned pieces

def cerchio(centre, axis, r, squash=1.0):
    """A ring for Mesh.tube: round an axis; squash makes it lower than wide."""
    axis = unit(axis)
    a = cross(axis, (0, 1, 0))
    a = unit(a) if length(a) > 0.05 else (1, 0, 0)
    b = cross(a, axis)
    return centre, tuple(r * v for v in a), tuple(r * squash * v for v in b)


def asta(m, bone, group, points, r, colour, sides=6, caps=True):
    """A round bar through some points; r is one number, or one for each of them."""
    points = [tuple(map(float, p)) for p in points]
    radii = r if isinstance(r, (list, tuple)) else [r] * len(points)
    rings, a = [], None
    for k, p in enumerate(points):
        back, on = points[max(0, k - 1)], points[min(len(points) - 1, k + 1)]
        ahead = unit(sub(on, back))
        if a is None:
            a = cross(ahead, (0, 1, 0))
            a = unit(a) if length(a) > 0.05 else (1, 0, 0)
        a = unit(away(a, ahead, -dot(a, ahead)))  # the same side all along: no twist
        b = cross(a, ahead)
        rings.append((p, tuple(radii[k] * v for v in a), tuple(radii[k] * v for v in b)))
    m.tube(bone, group, rings, sides, colour, (colour, colour) if caps else (None, None))


def tornio(m, bone, group, centre, axis, profile, sides, colour, caps=(None, None), hollow=False):
    """Something turned on a lathe about an axis: profile is (how far along it, radius) from one end to the other; hollow when it is the inside that one sees."""
    axis = unit(axis)
    rings = [cerchio(away(centre, axis, at), axis, max(r, 0.01)) for at, r in profile]
    if not hollow:
        m.tube(bone, group, rings, sides, colour, caps)
        return
    rows = [[tuple(c[k] + a[k] * math.cos(t) + b[k] * math.sin(t) for k in range(3)) for t in ((n + 0.5) * 2 * math.pi / sides for n in range(sides + 1))] for c, a, b in rings]
    for q in range(len(rows) - 1):
        m.grid(bone, group, rows[q:q + 2], lambda p, r, c, q=q: colour.at(c / sides, (q + r) / (len(rows) - 1)), towards=between(rings[q][0], rings[q + 1][0], 0.5))


def arco(centre, r, t0, t1, n):
    """Points z, y on a round about a centre (z, y), from an angle to another, in degrees: 0 behind (+z), 90 above."""
    return [(centre[0] + r * math.cos(math.radians(t)), centre[1] + r * math.sin(math.radians(t))) for t in (t0 + (t1 - t0) * k / n for k in range(n + 1))]


def parafango(m, bone, group, x, wide, centre, r, t0, t1, colour, inner, n=8, skirt=0.0, crown=0.3):
    """A mudguard: a strip over a wheel (x its middle, centre as z and y), a little higher in the middle, with its edges turned down by skirt."""
    outer = arco(centre, r, t0, t1, n)
    under = arco(centre, r - 0.25, t0, t1, n)
    top = arco(centre, r + crown, t0, t1, n)
    side = arco(centre, r - skirt, t0, t1, n)
    line = lambda pts, off: [(x + off, y, z) for z, y in pts]  # noqa: E731
    h, hub = wide / 2, (x, centre[1], centre[0])
    rows = [line(outer, h), line(top, 0), line(outer, -h)]
    if skirt:
        rows = [line(side, h + 0.1)] + rows + [line(side, -h - 0.1)]
    m.grid(bone, group, rows, lambda p, q, c: colour.at(c / n, q / (len(rows) - 1)), inside=hub)
    m.grid(bone, group, [line(under, h), line(under, -h)], lambda *_: inner.middle(), towards=hub)


def lastra(m, bone, group, rows, front, back, thick=0.5, edge=None, towards=(0, 0, -400)):
    """A plate that curves, with two skins and an edge: rows of points as one sees them from towards; front and back are pictures."""
    h, w = len(rows) - 1, len(rows[0]) - 1
    n = unit(sub(towards, rows[h // 2][w // 2]))
    behind = [[away(p, n, -thick) for p in row] for row in rows]
    m.grid(bone, group, rows, lambda p, r, c: front.at(c / w, r / h), towards=towards)
    m.grid(bone, group, behind, lambda p, r, c: back.at(c / w, r / h), towards=away(rows[h // 2][w // 2], n, -400))
    middle = away(rows[h // 2][w // 2], n, -thick / 2)
    paint = (edge or front).middle()
    for a, b in ((rows[0], behind[0]), (rows[-1], behind[-1]), ([r[0] for r in rows], [r[0] for r in behind]), ([r[-1] for r in rows], [r[-1] for r in behind])):
        m.grid(bone, group, [a, b], lambda *_: paint, inside=middle)


def sbarra(m, bone, group, a, b, w, h, paint, caps=True, up=(0, 1, 0)):
    """A square bar from a point to another: w across, h the other way; paint(side, i, j) over its length, sides 0 to 3, or one picture."""
    ahead = unit(sub(b, a))
    s = cross(ahead, up)
    s = unit(s) if length(s) > 0.05 else (1, 0, 0)
    u = cross(s, ahead)
    corner = lambda p, i, j: away(away(p, s, i * w / 2), u, j * h / 2)  # noqa: E731
    middle = between(a, b, 0.5)
    round_ = ((1, 1), (1, -1), (-1, -1), (-1, 1), (1, 1))
    for k in range(4):
        region = paint[k % len(paint)] if isinstance(paint, (list, tuple)) else paint
        m.quad(bone, group, [corner(a, *round_[k]), corner(a, *round_[k + 1]), corner(b, *round_[k + 1]), corner(b, *round_[k])], [region.at(0, 0), region.at(1, 0), region.at(1, 1), region.at(0, 1)], inside=middle)
    if caps:
        region = paint[0] if isinstance(paint, (list, tuple)) else paint
        for p in (a, b):
            m.quad(bone, group, [corner(p, *round_[k]) for k in range(4)], [region.at(0.5, 0.01 if p is a else 0.99)] * 4, inside=middle)


def cuscino(m, bone, name, x, w, y0, y1, z0, z1, fabric, side, lean=0.0, turned=False):
    """A cushion: rounded above and in front, leaning back; turned when it looks behind."""
    flip = (lambda z: z0 + z1 - z) if turned else (lambda z: z)
    prof = [(y0, z0), (y1 - 1, z0 + lean * 0.9), (y1, z0 + 0.8 + lean), (y1, z1 - 0.6 + lean), (y0, z1)]
    prof = [(y, flip(z)) for y, z in prof]
    middle = (x, (y0 + y1) / 2, flip((z0 + z1) / 2 + lean / 2))
    for r in range(4):
        (ya, za), (yb, zb) = prof[r], prof[r + 1]
        m.quad(bone, name, [(x - w, ya, za), (x + w, ya, za), (x + w, yb, zb), (x - w, yb, zb)], [fabric.at(0, 1), fabric.at(1, 1), fabric.at(1, 0), fabric.at(0, 0)] if r == 0 else [side.middle()] * 4, inside=middle)
    for s in (-1, 1):
        m.quad(bone, name, [(x + s * w, y, z) for y, z in (prof[0], prof[1], prof[3], prof[4])], [side.middle()] * 4, inside=middle)


def volante(m, at, r, parent, tilt=-28, colour=PLASTIC):
    """A steering wheel, seen from both sides: the bone volante, that turns about its own axis."""
    x, y, z = at
    m.bone("volante", at, parent, (tilt, 0, 0))
    m.bone("corona", at, "volante")
    rim = m.region(26, 26, lambda i, j: (28, 28, 31) if 10.4 < math.hypot(i - 12.5, j - 12.5) < 13 or abs(j - 13.5) < 1.6 and math.hypot(i - 12.5, j - 12.5) < 11 else shade(colour, 1.2) if math.hypot(i - 12.5, j - 13) < 3.6 else None, 0)
    for way in (1, -1):
        m.flat("corona", "volante_corona", [(x - r * way, y + r, z + way * 0.02), (x + r * way, y + r, z + way * 0.02), (x + r * way, y - r, z + way * 0.02), (x - r * way, y - r, z + way * 0.02)], rim, towards=(x, y, 400 * way))


def plancia(m, bone, w, points, colours, dials=None, at=34.5):
    """A dashboard as wide as w on both sides, through points (y, z) from the windscreen to the knees; the second strip has the instruments."""
    n = round(w * 4)
    face = m.region(n, 8, lambda i, j: (214, 220, 206) if (i - n * 0.69) ** 2 + (j - 3.5) ** 2 < 6 or (i - n * 0.83) ** 2 + (j - 3.5) ** 2 < 6 else (96, 160, 104) if n * 0.44 <= i <= n * 0.54 and 2 <= j <= 4 else shade(PLASTIC, 1.1 if j == 0 else 0.86), 0) if dials is None else dials
    rows = [[(x, y, z) for x in (-w, 0, w)] for y, z in points]
    for r in range(len(rows) - 1):
        region = face if r == 1 else colours[min(r, len(colours) - 1)]
        m.grid(bone, "cruscotto", rows[r:r + 2], lambda p, q, c, region=region: region.at(1 - c / 2, q), towards=(0, points[0][0] + 20, points[0][1] + 60))


def grips(at, r, tilt=-28, down=0.15):
    """Where the hands are on a steering wheel: at a quarter to three, a little over the middle."""
    x, y, z = at
    t = math.radians(tilt)
    high = -r * down
    return tuple((x + s * r * 0.96, y - high * math.cos(t), z - high * math.sin(t) + 0.4) for s in (1, -1))


def targa(m, bone, x, y, z, way, w=11, h=2.3, region=None):
    """A number plate that looks ahead (-1) or behind (1)."""
    if region is None:
        region = m.where.get("targa") or m.region(22, 6, lambda i, j: (40, 62, 140) if i < 2 or i > 19 else (40, 40, 44) if 1 < j < 5 and i % 3 != 0 and 3 < i < 18 and i not in (9, 10, 11) else WHITE, 0)
        m.where["targa"] = region
    m.flat(bone, "targa", [(x - way * w / 2, y + h / 2, z), (x + way * w / 2, y + h / 2, z), (x + way * w / 2, y - h / 2, z), (x - way * w / 2, y - h / 2, z)], region, towards=(x, y, 400 * way))


def specchio(m, bone, name, at, size, arm, dark, back=(150, 172, 184)):
    """A mirror in its shell (at its middle, looking behind), on the bar that begins at arm."""
    x, y, z = at
    w, h = size
    glass = m.where.setdefault("specchio", m.region(6, 8, lambda i, j: back if i + j < 7 else shade(back, 0.82), 0)) if "specchio" not in m.where else m.where["specchio"]
    m.tube(bone, name, [((x, y, z - 1.1), (w * 0.32, 0, 0), (0, h * 0.36, 0)), ((x, y, z - 0.5), (w / 2, 0, 0), (0, h / 2, 0)), ((x, y, z + 0.5), (w / 2, 0, 0), (0, h / 2, 0))], 8, dark, (dark, glass))
    if arm:
        asta(m, bone, name + "_braccio", [arm, (x, y + (h * 0.3 if arm[1] > y else -h * 0.3 if arm[1] < y - h / 2 else 0), z - 0.4)], 0.3, dark, 4, False)


# ---------------------------------------------------------------- who is on board

def gomito(a, b, l1, l2, pole):
    """Where a joint is between two points, for two lengths, on the side of pole."""
    d = sub(b, a)
    far = length(d)
    if far > (l1 + l2) * 0.995:
        k = far / (l1 + l2) * 1.006
        l1, l2 = l1 * k, l2 * k
    along = (l1 * l1 - l2 * l2 + far * far) / (2 * far)
    high = math.sqrt(max(0.0, l1 * l1 - along * along))
    d = unit(d)
    side = unit(away(pole, d, -dot(pole, d)))
    return away(away(a, d, along), side, high)


def arto(m, bone, name, a, b, w, paint, key=None):
    """A piece of an arm or of a leg, square as those of the people of the game: paint(j, n) is its colour along it, from a to b."""
    n = max(3, round(length(sub(b, a))))
    key = key or name
    if key not in m.where:
        m.where[key] = [m.region(math.ceil(w), n, lambda i, j, f=f: shade(paint(j, n), f)) for f in (1.0, 0.94, 0.9, 1.05)]
    sbarra(m, bone, name, a, b, w, w, m.where[key])


def mani(m, bone, at, holds, shirt, skin, wide=5, sleeve=0.55, elbows=0.35, w=3):
    """The arms of who sits with the hips at a point, from the shoulders to what the hands hold: (right, left), with the elbows down."""
    x, y, z = at
    for name, s, hold in (("destro", 1, holds[0]), ("sinistro", -1, holds[1])):
        if hold is None:
            continue
        shoulder = (x + s * (wide + 0.1), y + 7.6, z)
        elbow = gomito(shoulder, hold, 5.2, 5.4, (s * elbows, -1, 0.35))
        arto(m, bone, "%s_braccio_%s" % (bone, name), away(shoulder, unit(sub(elbow, shoulder)), -1.2), elbow, w, lambda j, n: shirt if j < n * (sleeve + 0.45) else shade(skin, 0.96), bone + "_braccio")
        arto(m, bone, "%s_avambraccio_%s" % (bone, name), away(elbow, unit(sub(hold, elbow)), -1.0), away(hold, unit(sub(hold, elbow)), 0.4), w - 0.3, lambda j, n: shade(skin, 0.98), bone + "_avambraccio")


def gambe(m, bone, at, feet, trousers, shoe=WHITE, pole=(0, 0.6, -1), wide=2.1, thigh=7.0, shin=7.6):
    """The legs, from the hips to the feet: (right, left), with the knees ahead."""
    x, y, z = at
    for name, s, foot in (("destra", 1, feet[0]), ("sinistra", -1, feet[1])):
        if foot is None:
            continue
        hip, ankle = (x + s * wide, y + 0.6, z), (foot[0], foot[1] + 1.4, foot[2] + 1.0)
        knee = gomito(hip, ankle, thigh, shin, (pole[0] + s * 0.25, pole[1], pole[2]))
        arto(m, bone, "%s_coscia_%s" % (bone, name), hip, away(knee, unit(sub(knee, hip)), 1.2), 3.4, lambda j, n: trousers, bone + "_coscia")
        arto(m, bone, "%s_stinco_%s" % (bone, name), knee, ankle, 3, lambda j, n: shade(trousers, 0.95), bone + "_stinco")
        m.box(bone, "%s_scarpa_%s" % (bone, name), (foot[0] - 1.5, foot[1], foot[2] - 2.6), (3, 2, 5), lambda side, i, j, w, h: shade(shoe, 0.8 if side == "down" or j == h - 1 and side != "up" else 1.0), like=bone + "_scarpa_destra" if s < 0 else None)


def persona(m, bone, at, holds=None, feet=None, parent="body", shins=(7.0, 7.6), elbows=0.35, skin="#CFA078", hair="#4A3A2E", shirt="#4A6C96", trousers=(58, 66, 96), shoe=WHITE, moustache=False, **more):
    """Who is on board, of boxes as all the people of the game are: the hips at a point, the hands on what they hold, the feet where they stand."""
    old.person(m, bone, at, skin, hair, shirt, parent=parent, moustache=moustache, arms=holds is None, **more)
    if holds:
        mani(m, bone, at, holds, hexc(shirt), hexc(skin), elbows=elbows)
        if bone == "driver":
            m.prese = holds
    if feet:
        gambe(m, bone, at, feet, trousers, shoe, thigh=shins[0], shin=shins[1])


# ---------------------------------------------------------------- a body that is the same on both sides

class Outline:
    """The plan of half a body, from the middle of the front, round the corner, along the side, to the middle of the back: points by their distance along it, and which way is out."""

    def __init__(self, points, side=11):
        self.points, self.side = points, side
        self.at = [0.0]
        for p, q in zip(points, points[1:]):
            self.at.append(self.at[-1] + math.dist(p, q))

    def place(self, s):
        for k in range(len(self.at) - 1):
            if s <= self.at[k + 1] or k == len(self.at) - 2:
                t = (s - self.at[k]) / (self.at[k + 1] - self.at[k])
                return between(self.points[k], self.points[k + 1], t)

    def out(self, s):
        (ax, az), (bx, bz) = self.place(max(0, s - 0.6)), self.place(min(self.at[-1], s + 0.6))
        dx, dz = bx - ax, bz - az
        n = math.hypot(dx, dz)
        return dz / n, -dx / n

    def where(self, z):
        """The distance at which the side passes a z."""
        k = min((k for k in range(len(self.points)) if self.points[k][0] > self.side), key=lambda k: abs(self.points[k][1] - z))
        return self.at[k]

    def along(self, z):
        """The same, between one point and the next: on the side."""
        for k in range(len(self.points) - 1):
            (ax, az), (bx, bz) = self.points[k], self.points[k + 1]
            if ax > self.side and bx > self.side and az <= z <= bz:
                return self.at[k] + (self.at[k + 1] - self.at[k]) * (z - az) / (bz - az)
        return self.where(z)


class Guscio:
    """
    The skin of a body: half a plan (nose, a side as wide as width(z) says, tail) raised from low to top(z), leaning in by lean(y); its front goes back by rake(y) and its back comes ahead by stern(y), less and less
    along the side for over units. The sides are cut round the wheels (axles, wheel the height of their middle, reach the radius of the cut).
    The drawings: fianco(hand, z, y), fronte(a, y), retro(a, y) give a colour, None for a window; a is how far one is from the middle along the skin, more than nothing on the right.
    """

    def __init__(self, m, nose, tail, width, low, top, lean=lambda y: 0.0, rake=lambda y: 0.0, stern=lambda y: 0.0, axles=(), wheel=4.2, reach=5.3, stops=(), over=14, bone="body", d=D, cuts=8, depth=4.6):
        self.m, self.low, self.lean, self.rake, self.stern, self.axles, self.wheel, self.reach, self.over, self.bone, self.d, self.depth = m, low, lean, rake, stern, axles, wheel, reach, over, bone, d, depth
        self.top = top if callable(top) else lambda z: top
        self.cuts = cuts
        zs = {round(c - reach * math.cos(n * math.pi / cuts), 4) for c in axles for n in range(cuts + 1)} | set(stops)
        z0, z1 = nose[-1][1], tail[0][1]
        self.plan = Outline(list(nose) + [(width(z), z) for z in sorted(zs) if z0 + 0.3 < z < z1 - 0.3] + list(tail), min(nose[-1][0], tail[0][0]) - 0.6)
        self.corner, self.last, self.z0, self.z1 = len(nose) - 1, len(self.plan.points) - len(tail), z0, z1
        self.high = max(self.top(z) for z in [p[1] for p in self.plan.points])
        self.wide = max(p[0] for p in self.plan.points)

    def bottom(self, z):
        for c in self.axles:
            if abs(z - c) < self.reach - 1e-6:
                return max(self.low, self.wheel + math.sqrt(self.reach ** 2 - (z - c) ** 2))
        return self.low

    def skin(self, s, y, off=0.0):
        x, z = self.plan.place(s)
        nx, nz = self.plan.out(s)
        go = off - self.lean(y)
        x, zz = (max(0.0, x + nx * go), z + nz * go) if x > 0.01 else (0.0, z + go * (1 if s > 1 else -1))
        zz += self.rake(y) * min(1.0, max(0.0, (self.z0 + self.over - z) / self.over)) - self.stern(y) * min(1.0, max(0.0, (z - self.z1 + self.over) / self.over))
        return x, y, zz

    def inner(self, four):
        """A point inside the body, near some of its corners."""
        n = len(four)
        y, z = sum(p[1] for p, _, _ in four) / n, sum(p[2] for p, _, _ in four) / n
        k = min(6, (self.z1 - self.z0) / 4)
        return 0, y, max(self.z0 + k + self.rake(y), min(self.z1 - k, z))

    def rows(self, levels, off=0.0, a=0, b=None, y0=None, y1=None):
        """Rows of points over the plan: levels go from 0, the lower edge, to 1, the upper one."""
        out = []
        for t in levels:
            row = []
            for s in self.plan.at[a:b]:
                z = self.plan.place(s)[1]
                low, high = self.bottom(z) if y0 is None else max(y0, self.bottom(z)), self.top(z) if y1 is None else y1
                row.append(self.skin(s, low + (high - low) * t, off))
            out.append(row)
        return out

    def walls(self, fianco, fronte, retro, levels=(0, 0.1, 0.3, 0.55, 0.8, 1), group="scocca", two=True, back=True):
        """The outer skin. two is whether each side has a drawing of its own, so that what is written can be read on both."""
        m, d, plan = self.m, self.d, self.plan
        tall = self.high - self.low
        h = math.ceil(tall * d)
        y_of = lambda j: self.high - (j + 0.5) / d  # noqa: E731
        v = lambda y: (self.high - y) / tall  # noqa: E731
        long_ = self.z1 - self.z0
        self.sides = [m.region(math.ceil(long_ * d), h, lambda i, j, hand=hand: fianco(hand, self.z0 + (i + 0.5) / d, y_of(j))) for hand in ((1, -1) if two else (1,))]
        reach, behind = plan.at[self.corner], plan.at[-1] - plan.at[self.last]
        self.face = m.region(math.ceil(reach * 2 * d), h, lambda i, j: fronte(reach - (i + 0.5) / d, y_of(j)))
        self.tail = m.region(math.ceil(behind * 2 * d), h, lambda i, j: retro((i + 0.5) / d - behind, y_of(j))) if back else None
        rows = self.rows(levels)
        for n, (hand, turn) in enumerate(((1, right), (-1, left))):
            side = self.sides[n % len(self.sides)]
            mine = [[turn(p) for p in row] for row in rows]
            m.grid(self.bone, group + "_fronte", [r[:self.corner + 1] for r in mine], lambda p, r, c: self.face.at(0.5 - hand * plan.at[c] / reach / 2, v(p[1])), self.inner)
            m.grid(self.bone, group + "_fianco", [r[self.corner:self.last + 1] for r in mine], lambda p, r, c: side.at((plan.points[self.corner + c][1] - self.z0) / long_, v(p[1])), self.inner)
            if back:
                m.grid(self.bone, group + "_dietro", [r[self.last:] for r in mine], lambda p, r, c: self.tail.at(0.5 + hand * (plan.at[-1] - plan.at[self.last + c]) / behind / 2, v(p[1])), self.inner)
        return rows

    def lining(self, colour, y0, y1, off=-0.7, z0=None, z1=None, group="fodera", bone=None, levels=(0, 1), window=None):
        """The skin one sees from inside, along the sides: colour(z, y), None where there is a window."""
        m, plan = self.m, self.plan
        z0, z1 = self.z0 if z0 is None else z0, self.z1 if z1 is None else z1
        region = m.region(math.ceil(z1 - z0), math.ceil(y1 - y0), lambda i, j: colour(z0 + i + 0.5, y1 - j - 0.5))
        at = [z0] + [z for _, z in plan.points[self.corner:self.last + 1] if z0 + 0.4 < z < z1 - 0.4] + [z1]
        for turn in (right, left):
            rows = [[turn(self.skin(plan.along(z), max(y0 + (y1 - y0) * t, min(y1, self.bottom(z))), off)) for z in at] for t in levels]
            m.grid(bone or self.bone, group, rows, lambda p, r, c: region.at((at[c] - z0) / (z1 - z0), (y1 - p[1]) / (y1 - y0)), towards=(0, (y0 + y1) / 2, (z0 + z1) / 2))

    def panes(self, bone, z0, z1, y0, y1, region, cuts=2, off=-0.3, group="vetro_fianco", tall=2, hands=(1, -1)):
        """The glass behind the windows of a side: one piece from z0 to z1."""
        zs = [z0 + (z1 - z0) * n / cuts for n in range(cuts + 1)]
        for hand in hands:
            turn = right if hand > 0 else left
            self.m.grid(bone, group, [[turn(self.skin(self.plan.along(z), y1 + (y0 - y1) * t / tall, off)) for z in zs] for t in range(tall + 1)], lambda p, r, c: region.at(c / cuts, r / tall), self.inner)

    def screen(self, bone, a, y0, y1, region, off=-0.3, cuts=3, tall=2, behind=False, group="parabrezza"):
        """The glass of the front, or of the back: as far as a from the middle, on both sides."""
        whole = self.plan.at[-1]
        at = [n * a / cuts for n in range(-cuts, cuts + 1)]
        point = lambda s, y: (right if s >= 0 else left)(self.skin(whole - abs(s) if behind else abs(s), y, off))  # noqa: E731
        self.m.grid(bone, group, [[point(s, y1 + (y0 - y1) * t / tall) for s in at] for t in range(tall + 1)], lambda p, r, c: region.at(c / (2 * cuts), r / tall), self.inner)

    def roof(self, region, steps=((0.93, 0.9, 1.0), (0.7, 1.7, 2.6), (0, 2.1, 3.4)), group="tetto"):
        """Closes the top: each step says how wide it still is, how much higher, how much shorter at both ends. region is a picture of the whole roof, or a swatch."""
        m = self.m
        ring = [self.skin(s, self.top(self.plan.place(s)[1])) for s in self.plan.at]
        n = len(ring)
        w0, w1 = min(p[2] for p in ring), max(p[2] for p in ring)
        flat = region.w <= 4
        for turn in (right, left):
            rows = [[turn(p) for p in ring]]
            for wide, up, short in steps:
                rows.append([turn((p[0] * wide, p[1] + up, p[2] + (short * (1 - 0.0) if k <= self.corner else -short if k >= self.last else 0) * (1 if k < self.corner or k > self.last else 0.5))) for k, p in enumerate(ring)])
            m.grid(self.bone, group, rows, (lambda *_: region.middle()) if flat else (lambda p, r, c: region.at((self.wide - p[0]) / (2 * self.wide), (w1 - p[2]) / (w1 - w0))), towards=(0, 9999, 0))
        return n

    def cofano(self, region, upto, bulge=0.75, group="cofano", behind=False, small=9):
        """The lid over the front as far back as upto, or over the back from upto on: from the edge of the side to the middle, a little higher there."""
        m, plan = self.m, self.plan
        k = plan.at.index(plan.where(upto))
        at = plan.at[k:] if behind else plan.at[:k + 1]
        points = [self.skin(s, self.top(plan.place(s)[1])) for s in at]
        z0, z1 = min(p[2] for p in points), max(p[2] for p in points)
        flat = region.w <= 4
        for turn in (right, left):
            lid = [[turn((x * (1 - u), y + bulge * (1 - (1 - u) ** 2) * min(1, x / small), z)) for u in (0, 0.45, 1)] for x, y, z in points]
            m.grid(self.bone, group, lid, (lambda *_: region.middle()) if flat else (lambda p, *_: region.at((self.wide - p[0]) / (2 * self.wide), (z1 - p[2]) / (z1 - z0))), towards=(0, 999, 0))

    def arches(self, dark, lip=None, wide=0.75, group="passaruota"):
        """Inside the cut of each wheel: the tunnel, its wall, and the lip that stands out a little."""
        m, plan, r = self.m, self.plan, self.reach
        for c in self.axles:
            curve = [(c - r * math.cos(n * math.pi / self.cuts), max(self.low, self.wheel + r * math.sin(n * math.pi / self.cuts))) for n in range(self.cuts + 1)]
            edge = [self.skin(plan.along(z), y) for z, y in curve]
            deep = max(p[0] for p in edge) - self.depth
            for turn in (right, left):
                m.grid(self.bone, group, [[turn(p) for p in edge], [turn((deep, p[1], p[2])) for p in edge]], lambda *_: dark.middle(), towards=(0, self.wheel, c))
                m.quad(self.bone, group, [turn((deep, y, z)) for y, z in ((self.low, c - r), (self.wheel + r, c - r), (self.wheel + r, c + r), (self.low, c + r))], [dark.middle()] * 4, inside=(0, self.wheel, c))
                if lip:
                    outer = []
                    for n in range(self.cuts + 1):
                        z, y = c - (r + wide) * math.cos(n * math.pi / self.cuts), max(self.low, self.wheel + (r + wide) * math.sin(n * math.pi / self.cuts))
                        outer.append((self.skin(plan.along(min(self.z1 - 0.1, max(self.z0 + 0.1, z))), y)[0] + 0.12, y, z))
                    m.grid(self.bone, "labbro", [[turn((p[0] + 0.45, p[1], p[2])) for p in edge], [turn(p) for p in outer]], lambda *_: lip.middle(), inside=(0, self.wheel, c))

    def patch(self, name, s0, s1, y0, y1, region, off=0.35, cuts=2, border=None, hands=(1, -1), bone=None, deep=-0.3):
        """Something that lies on the body and follows it round the corner: a lamp, a strip, a handle. The picture is the one of the right side."""
        bone, m = bone or self.bone, self.m
        for hand in hands:
            turn = right if hand > 0 else left
            cols = [s0 + (s1 - s0) * n / cuts for n in range(cuts + 1)]
            top, low = [turn(self.skin(s, y1, off)) for s in cols], [turn(self.skin(s, y0, off)) for s in cols]
            m.grid(bone, name, [top, low], lambda p, r, n: region.at(n / cuts, r), turn(self.skin((s0 + s1) / 2, (y0 + y1) / 2, -3)))
            if border:
                b, core = border.middle(), turn(self.skin((s0 + s1) / 2, (y0 + y1) / 2, off / 2))
                rim = [top, low, [top[0], low[0]], [top[-1], low[-1]]]
                rim_in = [[turn(self.skin(s, y1, deep)) for s in cols], [turn(self.skin(s, y0, deep)) for s in cols], [turn(self.skin(s0, y1, deep)), turn(self.skin(s0, y0, deep))], [turn(self.skin(s1, y1, deep)), turn(self.skin(s1, y0, deep))]]
                for one, two in zip(rim, rim_in):
                    m.grid(bone, name, [one, two], lambda *_: b, core)

    def bumper(self, s0, s1, profile, colour, cuts=8, group="paraurti", picture=None):
        """What goes round the front or the back: profile is (height, how far out) from its upper edge down; it dies into the body at the end that is not in the middle."""
        cols = [s0 + (s1 - s0) * q / cuts for q in range(cuts + 1)]
        ends = (s0 if s0 > 0.01 else None, s1 if s1 < self.plan.at[-1] - 0.01 else None)
        middle = sum(y for y, _ in profile) / len(profile)
        n = len(profile) - 1
        for turn in (right, left):
            self.m.grid(self.bone, group, [[turn(self.skin(s, y, off * (0.12 if s in ends else 1))) for s in cols] for y, off in profile], lambda p, r, q: picture.at(q / cuts, r / n) if picture else colour.middle(),
                        inside=lambda four: (0, middle, sum(p[2] for p, _, _ in four) / 4 * 0.8))

    def floor(self, y, region, up, x=None, z0=None, z1=None, group="pianale", bone=None):
        """A level floor inside the plan, that looks up or down."""
        x, z0, z1 = x or self.wide - 1.2, self.z0 if z0 is None else z0, self.z1 if z1 is None else z1
        self.m.flat(bone or self.bone, group, [(x, y, z0), (-x, y, z0), (-x, y, z1), (x, y, z1)], region, towards=(0, 999 if up else -999, 0))


class Abitacolo:
    """The cabin of a car over its body: the pillars and what is between them, a lining, the glass a finger behind, the windscreen and the back window that bow outwards, the roof. ahead(y) and astern(y) are where it begins and
    ends at a height, wide(y) half its width, side(z, y) the drawing of a side (None for a window)."""

    def __init__(self, m, colour, base, eaves, ahead, astern, wide, side, bows=(1.3, 0.8), levels=(0, 0.33, 0.66, 1), columns=(0, 0.3, 0.55, 0.8, 1), parent="body", inside=INSIDE):
        self.m, self.c, self.base, self.eaves, self.ahead, self.astern, self.wide, self.bows = m, colour, base, eaves, ahead, astern, wide, bows
        m.bone("cabin", (0, base, 0), parent)
        m.bone("vetri", (0, base, 0), parent)
        self.mid = (0, (base + eaves) / 2, (ahead(base) + astern(base)) / 2)
        z0, z1 = min(ahead(base), ahead(eaves)), max(astern(base), astern(eaves))
        w, h = math.ceil((z1 - z0) * D), math.ceil((eaves - base) * D)
        sheet = m.region(w, h, lambda i, j: side(z0 + (i + 0.5) / D, eaves - (j + 0.5) / D))
        lining = m.region(w // 2, h // 2, lambda i, j: None if side(z0 + i + 0.5, eaves - j - 0.5) is None else inside, 0)
        self.pane = m.region(40, 26, lambda i, j: SHINE if 34 < i * 1.2 + j < 40 else PANE, 0)
        ys = [base + (eaves - base) * t for t in levels]
        row = lambda y, off: [(wide(y) + off, y, ahead(y) + (astern(y) - ahead(y)) * t) for t in columns]  # noqa: E731
        at = lambda region: lambda p, *_: region.at((p[2] - z0) / (z1 - z0), (eaves - p[1]) / (eaves - base))  # noqa: E731
        n, k = len(levels) - 1, len(columns) - 1
        for turn in (right, left):
            m.grid("cabin", "montanti", [[turn(p) for p in row(y, 0)] for y in ys], at(sheet), inside=self.mid)
            m.grid("cabin", "montanti_dentro", [[turn(p) for p in row(y, -0.5)] for y in ys], at(lining), towards=self.mid)
            m.grid("vetri", "vetro_fianco", [[turn(p) for p in row(y, -0.25)] for y in ys], lambda p, r, q: self.pane.at(q / k, r / n), inside=self.mid)

    def screen(self, name, behind, wipers=(), top=None, frame=(2, 2, 4, 3), glass=True, dark=None):
        """The windscreen, or the back window: a frame of black rubber with the glass a finger behind."""
        m, z, away_, bulge = self.m, self.astern if behind else self.ahead, 1 if behind else -1, self.bows[1 if behind else 0]
        cols = (-1, -0.55, 0, 0.55, 1)
        mid = self.base + (self.eaves - self.base) * 0.48
        surface = lambda off: [[(u * self.wide(y), y, z(y) + (bulge * (1 - u * u) + off) * away_) for u in cols] for y in (self.eaves, mid, self.base)]  # noqa: E731
        w, h = round(self.wide(self.base) * 4), round((self.eaves - self.base) * 2.25)
        side, over, rim, low = frame

        def border(i, j):
            a, b = min(i, w - 1 - i), min(j, h - 1 - j)
            return shade(self.c, 0.98) if a < side or j < over else BLACK if a < rim or b < low else None
        picture = m.region(w, h, border)
        m.grid("cabin", name, surface(0), lambda p, r, q: picture.at((cols[q] + 1) / 2, r / 2), towards=(0, mid, 400 * away_))
        if glass:
            m.grid("vetri", name + "_vetro", surface(-0.25), lambda p, r, q: self.pane.at((cols[q] + 1) / 2, r / 2), towards=(0, mid, 400 * away_))
        for x, long_ in wipers:
            low_, up = self.base + 0.4, self.base + 1.9
            asta(m, "cabin", "tergi", [(x, low_, z(low_) + away_ * (bulge + 0.35)), (x + long_, up, z(up) + away_ * (bulge + 0.35))], [0.22, 0.14], dark, 4)

    def roof(self, region, rise=1.6, drop=0.45, ceiling=None):
        m, e = self.m, self.eaves
        z0, z1, w = self.ahead(e), self.astern(e), self.wide(e)
        crown = ((1, 0), (0.93, 0.47), (0.6, 0.84), (0, 1), (-0.6, 0.84), (-0.93, 0.47), (-1, 0))
        rows = []
        for t, low in ((0, 9), (0.1, drop), (0.5, 0), (0.9, drop), (1, 9)):
            bow = self.bows[0] if t == 0 else -self.bows[1] if t == 1 else 0
            rows.append([(u * w, e + max(0, up * rise - low * (up > 0)), z0 + (z1 - z0) * t - bow * (1 - u * u)) for u, up in crown])
        m.grid("cabin", "tetto", rows, lambda p, r, q: region.at((w - p[0]) / (2 * w), r / 4), towards=(0, 9999, 0))
        if ceiling:
            m.quad("cabin", "cielo", [(-w + 0.6, e + 0.05, z0 + 0.4), (w - 0.6, e + 0.05, z0 + 0.4), (w - 0.6, e + 0.05, z1 - 0.4), (0.6 - w, e + 0.05, z1 - 0.4)], [ceiling.middle()] * 4, towards=(0, 0, 0))


def fanale(m, key, w=20, h=15, eyes=1, amber=False, ring=CHROME):
    """The picture of a headlamp: one or two round eyes in a clear square with soft corners; with the indicator at its outer end when amber."""
    if key in m.where:
        return m.where[key]
    cut = w - 5 if amber else w

    def paint(i, j):
        if i >= cut:
            return AMBER if 0 < j < h - 1 and cut < i < w - 1 else shade(AMBER, 0.75)
        a, b = (i + 0.5) / cut * 2 - 1, (j + 0.5) / h * 2 - 1
        if abs(a) ** 6 + abs(b) ** 6 > 0.82:
            return shade(ring, 1.05 if b < 0 else 0.8)
        x = (a * cut / 2) if eyes == 1 else (abs(a) - 0.48) * cut / 2
        far = math.hypot(x, b * h / 2) / (min(cut / eyes, h) / 2)
        if far > 0.86:
            return (150, 156, 160) if b < 0.2 else (120, 126, 132)
        if far > 0.74:
            return (92, 96, 102)
        return SPARK if -0.4 * h / 2 < x < -0.1 * h and -0.5 < b < -0.2 else (236, 228, 196, 254) if i % 4 == 1 and b > -0.1 else LAMP
    m.where[key] = m.region(w, h, paint, 0)
    return m.where[key]


def posteriore(m, key, w=8, h=14):
    """The picture of a lamp behind: the indicator above, the red one, the white one for going back."""
    if key not in m.where:
        m.where[key] = m.region(w, h, lambda i, j: shade((150, 26, 24), 0.8) if i in (0, w - 1) or j in (0, h - 1) else AMBER if j < h * 0.28 else (238, 236, 228) if j > h * 0.72 else RED, 0)
    return m.where[key]


def carena(m, bone, group, sections, side, caps=(None, None), box=None):
    """A body through some cross sections, the same on both sides: each is (z, half its outline from below to above, as x and y). side is a picture of the whole flank (box says the z and y it spans: z0, z1, y0, y1), or a swatch;
    caps close the ends."""
    zs, ys = [z for z, _ in sections], [y for _, half in sections for _, y in half]
    z0, z1, y0, y1 = box or (min(zs), max(zs), min(ys), max(ys))
    small = side.w <= 4
    mid = [sum(y for _, y in half) / len(half) for _, half in sections]
    uv = (lambda *_: side.middle()) if small else (lambda p, *_: side.at((p[2] - z0) / (z1 - z0), (y1 - p[1]) / (y1 - y0)))
    for turn in (right, left):
        rows = [[turn((x, y, z)) for x, y in half] for z, half in sections]
        for r in range(len(rows) - 1):
            m.grid(bone, group, rows[r:r + 2], uv, inside=(0, (mid[r] + mid[r + 1]) / 2, (zs[r] + zs[r + 1]) / 2))
        for end, cap, way in ((0, caps[0], -1), (-1, caps[1], 1)):
            if cap:
                z, half = sections[end]
                low, high, w = min(y for _, y in half), max(y for _, y in half), max(x for x, _ in half)
                at = lambda p: cap.middle() if cap.w <= 4 else cap.at(0.5 - way * -p[0] / (2 * w) if way > 0 else 0.5 - p[0] / (2 * w), (high - p[1]) / (high - low))  # noqa: E731
                for a, b in zip(half, half[1:]):
                    four = [turn((a[0], a[1], z)), turn((b[0], b[1], z)), (0, b[1], z), (0, a[1], z)]
                    m.quad(bone, group, four, [at(p) for p in four], towards=(0, (low + high) / 2, z + 400 * way))


def ogiva(w0, y0, w1, y1, w2, y2, crown=0.2):
    """Half a rounded outline from three widths: below, at the widest, above; then to the middle."""
    return [(w0, y0), ((w0 + w1) / 2 + abs(w1 - w0) * 0.2, y0 + (y1 - y0) * 0.45), (w1, y1), ((w1 + w2) / 2 + abs(w1 - w2) * 0.18, y1 + (y2 - y1) * 0.6), (w2, y2), (0, y2 + crown)]


def palla(m, bone, group, centre, r, colour, sides=6, tall=1.0, light=None):
    """A little round thing: three rings of faces, the upper one in a lighter colour."""
    x, y, z = centre
    ring = lambda t, f: ((x, y + r * tall * t, z), (r * f, 0, 0), (0, 0, r * f))  # noqa: E731
    m.tube(bone, group, [ring(-0.75, 0.62), ring(0, 1.0)], sides, colour)
    m.tube(bone, group, [ring(0, 1.0), ring(0.72, 0.66)], sides, colour)
    m.disc(bone, group, ring(0.72, 0.66), sides, light or colour, (x, y - r, z))


def casco(m, bone, at, colour, open_=True, half=4.0, stripe=None, peak=True):
    """A helmet over the square head of who is on board: at is the middle of the neck, half how wide half the head is. open_ is that of who rides, that comes down over the ears; the other is that of who works."""
    x, y, z = at
    k = half / 4
    c = hexc(colour) if isinstance(colour, str) else colour
    w = half + 0.55 * k
    ring = lambda f, up: [(x + a * f, up, z + b * f) for a, b in ((w * 0.84, -w), (w, -w * 0.84), (w, w * 0.84), (w * 0.84, w), (-w * 0.84, w), (-w, w * 0.84), (-w, -w * 0.84), (-w * 0.84, -w))]  # noqa: E731
    skin = m.region(16, 10, lambda i, j: stripe if stripe and 6 < i < 9 else shade(c, 1.1 - 0.02 * j))
    edge = m.swatch(shade(c, 0.8))
    mid = (x, y + 4 * k, z)
    rows = [ring(0.6, y + 9.7 * k), ring(0.9, y + 9.1 * k), ring(1.0, y + 8.0 * k), ring(1.0, y + 5.1 * k)]
    m.grid(bone, bone + "_casco", [r + r[:1] for r in rows], lambda p, r, q: skin.at(0.5 + (p[0] - x) / (2 * w), r / 5), inside=mid)
    top = rows[0]
    for four in ((top[0], top[1], top[2], top[3]), (top[0], top[3], top[4], top[7]), (top[4], top[5], top[6], top[7])):
        m.quad(bone, bone + "_casco", four, [skin.at(0.5 + (p[0] - x) / (2 * w), 0) for p in four], towards=(x, y + 99, z))
    if open_:
        low = ring(1.0, y + 1.3 * k)[1:7]
        m.grid(bone, bone + "_casco", [rows[-1][1:7], low], lambda p, r, q: skin.at(0.5 + (p[0] - x) / (2 * w), 0.6 + r * 0.4), inside=mid)
    if peak:
        front = y + 5.6 * k
        m.quad(bone, bone + "_visiera", [(x - w * 0.8, front + 0.5 * k, z - w), (x + w * 0.8, front + 0.5 * k, z - w), (x + w * 0.62, front, z - w - 2.6 * k), (x - w * 0.62, front, z - w - 2.6 * k)], [edge.middle()] * 4, towards=(x, y + 99, z))
        m.quad(bone, bone + "_visiera", [(x - w * 0.8, front - 0.1 * k, z - w), (x + w * 0.8, front - 0.1 * k, z - w), (x + w * 0.62, front - 0.4 * k, z - w - 2.6 * k), (x - w * 0.62, front - 0.4 * k, z - w - 2.6 * k)], [edge.middle()] * 4, towards=(x, y - 99, z))
