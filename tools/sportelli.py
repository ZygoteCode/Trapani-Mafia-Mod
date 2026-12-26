"""
The doors of the vehicles made of free faces (leftover of the fifteenth phase): cut out of the finished body along the lines that are drawn on it, so that they can turn on their hinges when somebody gets in
or out (client Sportelli). A door is what of some groups of faces lies on one side of the vehicle and within some planes; the glass that is in it goes with it, in a bone of its own, for glass is drawn after
the rest. Where the sheet has been cut there is its thickness, on the door and on the body.

Bones: sportello_sx and sportello_dx, hinged at their front edge, open outwards; anta_a_N and anta_b_N, the leaves of a bus, hinged at the front or at the back edge, fold inwards. Their glass: vetri_<name>.
"""
from mesh_bb import cross, dot, length, sub

EPS = 1e-6


def taglia(poly, n, d):
    """A polygon [(point, uv)] cut by the plane n·p = d: what is within (n·p >= d), and what is not."""
    side = [dot(n, p) - d for p, _ in poly]
    if min(side) > -EPS:
        return poly, []
    if max(side) < EPS:
        return [], poly
    within, out = [], []
    for k, (p, uv) in enumerate(poly):
        q, uw = poly[(k + 1) % len(poly)]
        a, b = side[k], side[(k + 1) % len(poly)]
        (within if a >= -EPS else out).append((p, uv))
        if abs(a) <= EPS:
            out.append((p, uv))
        if a > EPS and b < -EPS or a < -EPS and b > EPS:
            t = a / (a - b)
            cut = tuple(u + (v - u) * t for u, v in zip(p, q)), tuple(u + (v - u) * t for u, v in zip(uv, uw))
            within.append(cut)
            out.append(cut)
    return within, out


def facce(poly):
    """A convex polygon as faces of four corners, or of three with the last one twice."""
    ring = [v for k, v in enumerate(poly) if max(abs(a - b) for a, b in zip(v[0], poly[k - 1][0])) > 1e-5]
    out = []
    k = 1
    while k < len(ring) - 1:
        four = [ring[0], ring[k], ring[k + 1], ring[k + 2]] if k + 2 < len(ring) else [ring[0], ring[k], ring[k + 1], ring[k + 1]]
        if length(cross(sub(four[2][0], four[0][0]), sub(four[3][0], four[1][0]))) > 2e-3:  # a sliver is nothing to see
            out.append(four)
        k += 2 if k + 2 < len(ring) else 1
    return out


def stacca(m, name, parent, pivot, hand, xmin, groups, planes, thick, colour, sheets):
    """Cuts a door out: groups are those it is made of, sheets those of them that are the sheet itself, planes (n, d) what it is within."""
    keep, rims, made = [], [], {name: 0, "vetri_" + name: 0}
    for bone, group, points, uvs in m.quads:
        if group not in groups or min(p[0] * hand for p in points) < xmin:
            keep.append((bone, group, points, uvs))
            continue
        within, rest = list(zip(points, uvs)), []
        if points[2] == points[3]:
            within = within[:3]
        for n, d in planes:
            within, out = taglia(within, n, d)
            if out:
                rest.append(out)
            if not within:
                break
        if not within:
            keep.append((bone, group, points, uvs))
            continue
        for poly in rest:
            keep += [(bone, group, [p for p, _ in f], [u for _, u in f]) for f in facce(poly)]
        door = "vetri_" + name if bone == "vetri" else name
        for f in facce(within):
            keep.append((door, group, [p for p, _ in f], [u for _, u in f]))
            made[door] += 1
        if group in sheets:
            for k in range(len(within)):
                (p, _), (q, _) = within[k], within[(k + 1) % len(within)]
                for n, d in planes:
                    if abs(dot(n, p) - d) < 1e-5 and abs(dot(n, q) - d) < 1e-5 and max(abs(a - b) for a, b in zip(p, q)) > 1e-4:
                        rims.append((n, p, q, bone))
    if not made[name]:
        raise SystemExit("%s: nothing cut" % name)
    m.quads = keep
    m.bone(name, pivot, parent)
    if made["vetri_" + name]:
        m.bone("vetri_" + name, pivot, parent)
    uv = [colour.middle()] * 4
    for n, p, q, bone in rims:
        inner = [(a[0] - hand * thick, a[1], a[2]) for a in (q, p)]
        mid = tuple((a + b) / 2 for a, b in zip(p, inner[0]))
        for where, way in ((name, -1), (bone, 1)):
            m.quad(where, "spessore", [p, q, *inner], uv, towards=tuple(c + way * 50 * v for c, v in zip(mid, n)))
    return made


def dentro(z0, z1, y0, y1, slope=None):
    """The planes of a door between two z and two heights; slope (height, z, rise): from that height the front edge leans back with the pillar of the windscreen."""
    out = [((0, 0, 1), z0), ((0, 0, -1), -z1), ((0, 1, 0), y0), ((0, -1, 0), -y1)]
    if slope:
        y, z, k = slope
        out.append(((0, -k, 1), z - k * y))
    return out


# name -> the doors of a vehicle: (z from and to, y from and to, how far from the middle they are, the hinge, groups, sheets, the lean of the front edge)
PORTE = {
    "utilitaria": ((-10.6, 5.2), (5.5, 24.9), 11.0, 13.9, ("scocca", "maniglia", "pannello", "montanti", "montanti_dentro", "vetro_fianco", "specchio_destro", "specchio_sinistro"), ("scocca", "montanti"), (13.3, -10.4, 0.59)),
    "motocarro": ((-17.2, -7.2), (6.4, 24.6), 5.0, 9.8, ("scocca_fianco", "vetro_fianco"), ("scocca_fianco",), None),
    "fuoristrada": ((-22.6, -0.6), (9.8, 30.4), 11.3, 14.2, ("scocca_fianco", "maniglia", "pannello", "montanti", "montanti_dentro", "vetro_fianco", "specchio_destro", "specchio_sinistro", "specchio_destro_braccio", "specchio_sinistro_braccio"),
                    ("scocca_fianco", "montanti"), (20.4, -22.2, 0.64)),
}
PORTE["fuoristrada_vvf"] = PORTE["fuoristrada_telonato"] = PORTE["fuoristrada"]
PORTE["automedica"] = ((-19.6, -3.0), (8.6, 28.4)) + PORTE["fuoristrada"][2:6] + ((18.2, -19.2, 0.7),)
# the cabs of the lorries and of the vans: the z from and to, the y from and to, half the width
CABINE = {"autocarro": ((-56, -42), (12, 55), 19.4), "cisterna": ((-56, -42), (12, 52), 19.4), "pianale": ((-56, -42), (12, 55), 19.4), "furgone_vvf": ((-44, -28.4), (7.8, 35.2), 16.6),
          "ambulanza": ((-44, -28.4), (7.8, 35.2), 16.6)}
# the buses: their doors on the right, the y from and to, half the width
AUTOBUS = {"autobus": ([(-67.2, -58.0), (-4, 14)], (5.6, 39.0), 20.0), "minibus": ([(-9, 9)], (5.0, 35.4), 17.0), "corriera": ([(-73.4, -60.6)], (5.6, 44.4), 20.0)}


def apri(m, name, colour):
    """Cuts the doors of a vehicle, when it has some that open. colour is that of the edges of the sheet."""
    if name in PORTE:
        (z0, z1), (y0, y1), xmin, hinge, groups, sheets, slope = PORTE[name]
        for side, hand in (("sx", -1), ("dx", 1)):
            stacca(m, "sportello_" + side, "body", (hand * hinge, y0, z0), hand, xmin, groups, dentro(z0, z1, y0, y1, slope), 1.0, colour, sheets)
    elif name in CABINE or getattr(m, "porte", None):
        (z0, z1), (y0, y1), half = CABINE[name] if name in CABINE else m.porte
        for side, hand in (("sx", -1), ("dx", 1)):
            stacca(m, "sportello_" + side, "body", (hand * half, y0, z0), hand, half * 0.8, ("cabina_fianco", "scocca_fianco", "pannello", "finestrino", "vetro_fianco", "fodera"), dentro(z0, z1, y0, y1), 1.2, colour,
                   ("cabina_fianco", "scocca_fianco"))
    elif name in AUTOBUS:
        doors, (y0, y1), half = AUTOBUS[name]
        k = 0
        for a, b in doors:
            n = max(1, round((b - a) / 9))
            for q in range(n):
                z0, z1 = a + (b - a) * q / n, a + (b - a) * (q + 1) / n
                back = q % 2 == 1  # the second leaf folds the other way
                stacca(m, "anta_%s_%d" % ("b" if back else "a", k), "body", (half - 0.4, y0, z1 if back else z0), 1, half * 0.8, ("scocca_fianco", "vetro_porta", "vetro_fianco", "fodera"), dentro(z0, z1, y0, y1), 0.8,
                       colour, ("scocca_fianco",))
                k += 1
