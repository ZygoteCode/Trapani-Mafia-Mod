#!/usr/bin/env python3
"""
Draws the monuments built by hand (TF-19) without the game, from the blocks MonumentsTest writes to build/monumenti.

    python tools/preview_monumenti.py                     every monument, into art/anteprime-monumenti/
    python tools/preview_monumenti.py colombaia 3         one monument, seen from side 0-3 (0 from the south-east,
                                                          1 north-east, 2 north-west, 3 south-west)
    python tools/preview_monumenti.py colombaia fronte W  its front as an architect draws it, from N, S, W or E

An axonometric view: every block is drawn as the boxes it is made of (slabs, stairs, low walls, bars) with the mean colour
of its texture (ours from the mod, the game's from a table). Enough to judge masses, openings and colours. A monument that
stands on its crag (build/monumenti/livelli.csv) is drawn on the real terrain round it, rock where it is steep.
"""
import csv
import math
import os
import re
import sys
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "build", "monumenti")
OUT = os.path.join(ROOT, "art", "anteprime-monumenti")
TEXTURES = [os.path.join(ROOT, "src", "features", f, "main", "resources", "assets", "trapani_mafia", "textures", "block") for f in ("world", "arredi")]
COLOURS = {
    "smooth_sandstone": "#E0D6AA", "cut_sandstone": "#D9CE9F", "sandstone_wall": "#DCCFA0", "bone_block": "#D9D4C0", "glass": "#8FB7C4", "iron_bars": "#6E7270", "terracotta": "#985E43",
    "spruce_planks": "#725430", "dark_oak_door": "#3F2A14", "spruce_door": "#5F4628", "dark_oak_planks": "#432B14", "polished_andesite": "#848785", "polished_diorite": "#C2C2C4",
    "smooth_stone": "#9E9E9E", "stone_bricks": "#7A7A7A", "lantern": "#F0B45A", "spruce": "#725430", "iron_block": "#8C9090", "bell": "#E0B84A",
    "lightning_rod": "#B5714F", "water": "#3F76E4", "ladder": "#7A5C34", "smooth_quartz": "#ECE6DF", "white_candle": "#F2EEE6", "stone": "#7D7D7D",
    "quadrante_ore": "#7FA08F", "quadrante_data": "#8FB0A0", "rosone": "#B9AE92", "urna_pietra": "#E4DCC6", "iron_chain": "#4A4D52", "quadrante_sole": "#D8C9A4", "quadrante_luna": "#B9B4A6", "statua_nicchia": "#ECE7DA", "aquila_pietra": "#E4DCC6",
    "polished_granite": "#9A6B59", "light_blue_stained_glass": "#6AA8D8", "cyan_stained_glass": "#4C8A99", "white_stained_glass": "#E8EEF0", "yellow_stained_glass": "#E5D24A",
    "dripstone_block": "#866B5C", "gravel": "#837F7E", "mossy_cobblestone": "#6E765E", "lily_pad": "#3C7A34", "dark_oak_planks": "#432B14", "dark_oak": "#432B14",
    "black_wool": "#1A1C22", "waxed_oxidized_copper_grate": "#4F8F78", "stripped_dark_oak_log": "#5A4630", "stripped_oak_log": "#B18F55", "azalea": "#65772F",
    "water_cauldron": "#4C5C7A", "short_grass": "#6F9A4A", "fontana_tritone": "#A48E6A", "fontana_saturno": "#DDD5C2", "statua_re": "#E4DCC6", "busto_pietra": "#E4DCC6",
    "rock": "#9A9384", "turf": "#8A9B5C", "coarse_dirt": "#77553B", "dirt_path": "#947A41", "jungle_log": "#6A5638", "oak_log": "#6D5533", "spruce_log": "#3A2510", "chiseled_stone_bricks": "#777677", "vine": "#4F7A34", "stone_brick_wall": "#7A7A7A", "cobblestone_wall": "#7F7F7F", "campfire": "#6B4A2A",
    "white_concrete": "#CFD5D6", "blue_concrete": "#2D2F8F", "spruce_fence": "#725430", "barrel": "#86643B", "red_terracotta": "#8F3D2F", "pink_terracotta": "#A24E4F",
    "calcite": "#DFE0DC", "purple_wool": "#7A2AAC", "yellow_carpet": "#F2C230", "cobblestone": "#7F7F7F", "grass_block": "#7C9A4E", "oak_leaves": "#4F7A34", "maiolica_verde": "#3F7F5A",
    "gray_concrete": "#36393D", "light_gray_concrete": "#7D7D73", "light_gray_concrete_powder": "#9A9A94", "sand": "#DBCFA3", "andesite": "#888889", "blackstone_slab": "#2A2328", "blackstone": "#2A2328", "light_blue_concrete": "#2389C6", "hopper": "#3E3E42", "black_concrete": "#080A0F", "yellow_concrete": "#F0AF15", "red_concrete": "#8E2020", "orange_concrete": "#E06100", "lime_concrete": "#5EA818",
    "sea_lantern": "#ACC7BE", "gray_stained_glass": "#3A4048", "blue_terracotta": "#4A3B5B", "dark_prismarine": "#335B4B", "cyan_terracotta": "#565B5B", "white_terracotta": "#D1B2A1", "orange_terracotta": "#A15325",
    "green_terracotta": "#4C532A", "lectern": "#B08A50", "cima_avvolta": "#C8B07A", "parabordo": "#2A2A2A", "rete_pesca": "#3E6D4F", "nassa": "#B99A5E", "cassetta_pesce": "#E8ECEC", "lampara": "#B98F3C",
    "white_wool": "#E9ECEC", "polished_blackstone_wall": "#35303A", "anvil": "#444444", "redstone_lamp": "#E8B060", "birch_planks": "#C0AF79", "bitta": "#2B2B2B",
    "pale_mulino": "#4A3A2C", "lanterna_a_muro": "#2F2C2A", "decorated_pot": "#8A5A45", "stripped_spruce_log": "#735935", "dark_oak_log": "#3C2E1A", "glass_pane": "#8FB7C4",
    "waxed_cut_copper": "#BF6A50", "carriola_sale": "#8C8374", "pala_sale": "#B99F74", "mucchio_sale": "#F1F0EA", "grindstone": "#8F8F8F", "packed_mud": "#8E6A50",
}
cache = {}


def colour(state):
    name = state.split("[")[0].split(":")[1]
    if name not in cache:
        c = COLOURS.get(name)
        base = re.sub("_(stairs|slab|wall|scala|lastra|muretto)$", "", name)
        if c is None:
            c = COLOURS.get(base) or COLOURS.get("smooth_" + base)
        if c is None:
            files = [f + ".png" for f in (name, base)]
            for p in (os.path.join(top, n) for d in TEXTURES for top, _, found in os.walk(d) for n in files if n in found):
                if os.path.exists(p):
                    px = Image.open(p).convert("RGB").resize((1, 1), Image.BOX).getpixel((0, 0))
                    c = "#%02X%02X%02X" % px
                    break
        if c is None:
            c = "#FF00FF"
            print("colour unknown:", name)
        cache[name] = tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))
    return cache[name]


def parse(state):
    """The name of a block without its namespace, and its properties."""
    name, _, props = state.partition("[")
    return name.split(":")[1], dict(p.split("=") for p in props.rstrip("]").split(",") if "=" in p)


SIDES = {"north": (0, 0, 1, 0.5), "south": (0, 0.5, 1, 1), "west": (0, 0, 0.5, 1), "east": (0.5, 0, 1, 1)}
THIN = ("chain", "rod", "ladder", "candle", "lantern", "iron_bars", "fence", "flower", "grass", "vine")
shapes = {}


def boxes(state):
    """What a block fills, in boxes (x0, y0, z0, x1, y1, z1) of a unit cube, the lower ones first."""
    if state not in shapes:
        name, p = parse(state)
        if name.endswith(("_slab", "_lastra")) and p.get("type") != "double":
            r = [(0, 0.5, 0, 1, 1, 1) if p.get("type") == "top" else (0, 0, 0, 1, 0.5, 1)]
        elif name.endswith(("_stairs", "_scala")):
            x0, z0, x1, z1 = SIDES[p["facing"]]
            if p.get("shape", "straight").startswith("outer"):
                # only the quarter towards both ways up is high
                turn = {"north": "west", "west": "south", "south": "east", "east": "north"}
                other = turn[p["facing"]] if p["shape"] == "outer_left" else {v: k for k, v in turn.items()}[p["facing"]]
                q = SIDES[other]
                x0, z0, x1, z1 = max(x0, q[0]), max(z0, q[1]), min(x1, q[2]), min(z1, q[3])
            high = (x0, 0.5, z0, x1, 1, z1)
            r = [(0, 0, 0, 1, 0.5, 1), high] if p.get("half") != "top" else [(x0, 0, z0, x1, 0.5, z1), (0, 0.5, 0, 1, 1, 1)]
        elif name.endswith(("_wall", "_muretto")) and "up" in p or name == "iron_bars":
            w, h = (0.19, 0.88) if name != "iron_bars" else (0.06, 1)
            r = [(0.25, 0, 0.25, 0.75, 1, 0.75)] if p.get("up") == "true" else []
            for side, (x0, z0, x1, z1) in SIDES.items():
                if p.get(side, "none") not in ("none", "false"):
                    r.append((0.5 - w, 0, z0, 0.5 + w, h, z1) if side in ("north", "south") else (x0, 0, 0.5 - w, x1, h, 0.5 + w))
            r = r or [(0.35, 0, 0.35, 0.65, 1, 0.65)]
        elif name.endswith("_door") or name.endswith("_wall_sign") or name == "vine":
            side = {"north": "south", "south": "north", "west": "east", "east": "west"}.get(p.get("facing"), next((k for k, v in p.items() if v == "true"), "north"))
            r = [{"north": (0, 0, 0, 1, 1, 0.2), "south": (0, 0, 0.8, 1, 1, 1), "west": (0, 0, 0, 0.2, 1, 1), "east": (0.8, 0, 0, 1, 1, 1)}[side]]
        elif name.endswith(("_wall", "_muretto")) or any(t in name for t in THIN):
            r = [(0.32, 0, 0.32, 0.68, 1, 0.68)]
        else:
            r = [(0, 0, 0, 1, 1, 1)]
        shapes[state] = r
    return shapes[state]


def whole(state):
    return boxes(state) == [(0, 0, 0, 1, 1, 1)] and not any(t in state for t in ("glass", "statua", "aquila", "bell", "leaves"))


def crag(name, blocks):
    """The natural ground round a monument that follows its crag, from the terrain of the mod: rock on the steep sides."""
    levels = os.path.join(SRC, "livelli.csv")
    base = dict(csv.reader(open(levels, encoding="utf-8"), delimiter=";")).get(name) if os.path.exists(levels) else None
    if base is None:
        return {}
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import terreno
    t, base = terreno.Terrain(), int(base)
    xs, zs = [k[0] for k in blocks], [k[2] for k in blocks]
    built = {}
    for x, y, z in blocks:
        built[x, z] = min(y, built.get((x, z), y))
    ground = {(x, z): max(1, math.floor(t.at(x + 0.5, z + 0.5) + 0.5)) - base for x in range(min(xs) - 9, max(xs) + 10) for z in range(min(zs) - 9, max(zs) + 10)}
    low = min(min(k[1] for k in blocks), min(ground.values()))
    out = {}
    for (x, z), h in ground.items():
        if (x, z) in built:
            h = min(h, built[x, z] - 1)
        around = [ground.get(q, low) for q in ((x - 1, z), (x + 1, z), (x, z - 1), (x, z + 1))]
        steep = h - min(around) >= 2
        for y in range(max(low, min(around) - 1) if (x, z) not in built else low, h + 1):
            out[x, y, z] = "ground:rock" if steep or y < h else "ground:turf"
    return out


def wheel(d, pt, s, hub, look):
    """The wheel of a mill (arredi, PaleMulinoRenderer), {look} the way it faces on the drawing: six arms, their lattices, the ropes."""
    x, y, z = hub[0] + 0.5 + look[0] * 0.81, hub[1] + 0.5, hub[2] + 0.5 + look[1] * 0.81
    ax, az = -look[1], look[0]

    def at(r, across, turn):
        a, b = r * math.sin(turn) + across * math.cos(turn), r * math.cos(turn) - across * math.sin(turn)
        return pt(x + ax * a, y + b, z + az * a)

    wood, width = (74, 58, 44), max(1, int(s / 7))
    for k in range(6):
        turn = math.radians(60 * k + 12)
        if k % 3 == 0:
            d.polygon([at(3.3, -0.55, turn), at(3.3, 1.0, turn), at(6.6, 1.25, turn), at(6.6, -0.65, turn)], fill=(233, 226, 208))
        for r in [1.4 + 0.63 * i for i in range(10)]:
            half = 0.62 + 0.72 * (r - 1.4) / 5.7
            d.line([at(r, -half, turn), at(r, half, turn)], fill=wood, width=width)
        for e in (-1, -0.5, 0.5, 1):
            d.line([at(1.4, 0.62 * e, turn), at(7.1, 1.34 * e, turn)], fill=wood, width=width)
        d.line([at(0, 0, turn), at(7.25, 0, turn)], fill=wood, width=2 * width)
        d.line([at(7.2, 0, turn), at(7.2, 0, turn + math.pi / 3)], fill=(120, 104, 78), width=1)


def draw(name, side, size=None):
    blocks = {}
    with open(os.path.join(SRC, name + ".csv"), encoding="utf-8") as f:
        for x, y, z, state in csv.reader(f, delimiter=";"):
            blocks[int(x), int(y), int(z)] = state
    blocks = {**crag(name, blocks), **blocks}
    xs, zs = [k[0] for k in blocks], [k[2] for k in blocks]
    cx, cz = (min(xs) + max(xs)) / 2, (min(zs) + max(zs)) / 2
    for _ in range(side):  # a quarter turn at a time, so the same painter serves the four sides
        blocks = {(round(-(z - cz) + cz), y, round((x - cx) + cx)): s for (x, y, z), s in blocks.items()}
    x0, z0, low = min(k[0] for k in blocks), min(k[2] for k in blocks), min(min(k[1] for k in blocks), 0)
    nx, nz, ny = max(k[0] for k in blocks) - x0 + 1, max(k[2] for k in blocks) - z0 + 1, max(k[1] for k in blocks) + 1
    s = size or max(5, min(20, int(1500 / (nx + nz))))
    h = s * 1.1
    hubs = [(q, state) for q, state in blocks.items() if "pale_mulino" in state]
    if hubs:
        ny = max(ny, max(q[1] for q, _ in hubs) + 9)
    im = Image.new("RGB", (int((nx + nz) * s * 0.87) + 40, int((nx + nz) * s * 0.5 + (ny - low) * h) + 60), (150, 190, 225))
    d = ImageDraw.Draw(im)

    def pt(x, y, z):
        return 20 + (x - z + nz) * s * 0.87, 30 + (x + z) * s * 0.5 + (ny - y) * h

    def shade(c, f):
        return tuple(max(0, min(255, int(v * f))) for v in c)

    def wheels():
        for (x, y, z), state in hubs:
            look = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}[parse(state)[1]["facing"]]
            for _ in range(side):
                look = (-look[1], look[0])
            yield (x - x0, y, z - z0), look

    for hub, look in wheels():
        if look[0] + look[1] < 0:
            wheel(d, pt, s, hub, look)  # behind the tower
    solid = {q for q, state in blocks.items() if whole(state)}
    for x, y, z in sorted(blocks, key=lambda k: (k[0] + k[2], k[1])):
        hidden = ((x, y + 1, z) in solid, (x + 1, y, z) in solid, (x, y, z + 1) in solid)
        if all(hidden):
            continue
        state = blocks[x, y, z]
        c, X, Z = colour(state), x - x0, z - z0
        for a0, b0, c0, a1, b1, c1 in boxes(state):
            for _ in range(side):
                a0, c0, a1, c1 = 1 - c1, a0, 1 - c0, a1
            lo, hi = y + b0, y + b1
            if not (hidden[0] and b1 == 1):
                d.polygon([pt(X + a0, hi, Z + c0), pt(X + a1, hi, Z + c0), pt(X + a1, hi, Z + c1), pt(X + a0, hi, Z + c1)], fill=shade(c, 1.08))
            if not (hidden[1] and a1 == 1):
                d.polygon([pt(X + a1, hi, Z + c0), pt(X + a1, lo, Z + c0), pt(X + a1, lo, Z + c1), pt(X + a1, hi, Z + c1)], fill=shade(c, 0.72))
            if not (hidden[2] and c1 == 1):
                d.polygon([pt(X + a0, hi, Z + c1), pt(X + a1, hi, Z + c1), pt(X + a1, lo, Z + c1), pt(X + a0, lo, Z + c1)], fill=shade(c, 0.9))
    for hub, look in wheels():
        if look[0] + look[1] > 0:
            wheel(d, pt, s, hub, look)
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, "%s-%d.png" % (name, side))
    im.save(path)
    print(path, im.size, len(blocks), "blocks")


def front(name, side, s=14):
    """The first block met by whoever looks from a side, darker the further back it lies, with a line where the depth changes."""
    best = {}
    with open(os.path.join(SRC, name + ".csv"), encoding="utf-8") as f:
        for x, y, z, state in csv.reader(f, delimiter=";"):
            x, y, z = int(x), int(y), int(z)
            a, d = {"N": (-x, z), "S": (x, -z), "W": (z, x), "E": (-z, -x)}[side]
            if (a, y) not in best or d < best[a, y][0]:
                best[a, y] = (d, state)
    lo, hi, top, low = min(k[0] for k in best), max(k[0] for k in best), max(k[1] for k in best), min(0, min(k[1] for k in best))
    near = min(v[0] for v in best.values())
    s = max(5, min(s, 1500 // (hi - lo + 1)))
    im = Image.new("RGB", ((hi - lo + 1) * s + 20, (top - low + 1) * s + 20), (150, 190, 225))
    d = ImageDraw.Draw(im)
    for (a, y), (depth, state) in best.items():
        c = colour(state)
        f = max(0.45, 1.05 - 0.035 * (depth - near))
        x0, y0 = 10 + (a - lo) * s, 10 + (top - y) * s
        box = [x0, y0, x0 + s - 1, y0 + s - 1]
        if state.split("[")[0].endswith(("_slab", "_lastra")):
            box[1 if "bottom" in state else 3] = y0 + s // 2
        if any(t in state for t in ("bars", "chain", "rod", "ladder")):
            box = [x0 + s // 3, y0, x0 + 2 * s // 3, y0 + s - 1]
        fill = tuple(max(0, min(255, int(v * f))) for v in c)
        if "_stairs" in state or "_scala" in state:
            d.rectangle([x0, y0, x0 + s - 1, y0 + s // 2] if "half=top" in state else [x0, y0 + s // 2, x0 + s - 1, y0 + s - 1], fill=fill)
            face = state.split("facing=")[1].split(",")[0]
            right = {"N": "west", "S": "east", "W": "south", "E": "north"}[side]
            left = {"N": "east", "S": "west", "W": "north", "E": "south"}[side]
            if face in (left, right):
                d.rectangle([x0 + (s // 2 if face == right else 0), y0, x0 + (s - 1 if face == right else s // 2), y0 + s - 1], fill=fill)
            else:
                d.rectangle(box, fill=fill)
        else:
            d.rectangle(box, fill=fill)
        for q, line in (((a - 1, y), [x0, y0, x0, y0 + s - 1]), ((a, y + 1), [x0, y0, x0 + s - 1, y0])):
            if q in best and abs(best[q][0] - depth) >= 1:
                d.line(line, fill=(60, 50, 40))
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, "%s-fronte-%s.png" % (name, side))
    im.save(path)
    print(path, im.size)


if __name__ == "__main__":
    if len(sys.argv) > 3 and sys.argv[2] == "fronte":
        front(sys.argv[1], sys.argv[3].upper())
    elif len(sys.argv) > 1:
        draw(sys.argv[1], int(sys.argv[2]) if len(sys.argv) > 2 else 0)
    else:
        for f in sorted(os.listdir(SRC)):
            draw(f[:-4], 0)
