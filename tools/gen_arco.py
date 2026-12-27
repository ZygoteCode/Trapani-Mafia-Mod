#!/usr/bin/env python3
"""
The bow of the workshop of the young (phase 29 [AR-46]): a toy of painted wood with a wrapped grip, at rest, half drawn and drawn, and its arrow with three feathers and a red rubber cup where a point would be. Boxes painted here, made into
projects, checked and exported through the Blockbench MCP (art/blockbench/arco), then into the mod with the way they are held.

    python -X utf8 -P -E tools/gen_arco.py

The arrow looks north, in half sixteenths (unit 0.5): the middle of the hand is at (16, 16, 16). Icons are those of tools/gen_item_textures.py.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ROOT, Mcp  # noqa: E402
import facce  # noqa: E402
from entita_bb import hexc, shade  # noqa: E402
from gen_armi import held, one, wood, write  # noqa: E402
from oggetto_bb import Thing  # noqa: E402

ASSETS = os.path.join(ROOT, "src", "features", "armi", "main", "resources", "assets", "trapani_mafia")
RED, YELLOW, BLUE, CREAM, PINE, STRING = hexc("#D2402F"), hexc("#F0B93A"), hexc("#3F78B8"), hexc("#EFE6D0"), hexc("#B98A52"), hexc("#F4F1E6")


def bands(side, i, j, w, h):
    """The limb: bright wood, two painted rings near its end."""
    c = wood(PINE, 3, 1.06)(side, i, j, w, h)
    if side in ("front", "back", "right", "left") and h > 6:
        if j in (1, 2):
            return shade(RED, 1.0 if side != "back" else 0.9)
        if j == 4:
            return shade(YELLOW, 1.0)
    return c


def grip(side, i, j, w, h):
    """String wound round where the hand goes: blue and cream."""
    return shade(BLUE if (j + (i // 2)) % 4 < 3 else CREAM, 1.12 if side in ("front", "up") else 0.86 if side in ("back", "down") else 1.0)


def stave(t, name, a, b, wide, paint, like=None):
    """A stretch of a limb from a point to another of the plane across the hand: (height, depth)."""
    (ya, za), (yb, zb) = a, b
    long_, lean = math.hypot(yb - ya, zb - za), math.degrees(math.atan2(zb - za, yb - ya))
    y, z = (ya + yb) / 2, (za + zb) / 2
    t.box(name, (16 - wide / 2, y - long_ / 2 - 0.25, z - 0.9), (wide, long_ + 0.5, 1.8), paint, turn=(lean, 0, 0, (16, y, z)), like=like)


def bow(name, seed, limb, nock):
    """limb: the four points of the upper half; nock: how far back the string is drawn, None at rest."""
    t = Thing(name, seed, 128, unit=0.5)
    t.box("impugnatura", (14.9, 10.6, 13.3), (2.2, 10.8, 2.6), grip)
    for k, wide in enumerate((2.0, 1.8, 1.5)):
        stave(t, "su_%d" % k, limb[k], limb[k + 1], wide, bands if k == 2 else wood(PINE, k, 1.05))
        # the lower half is the upper one seen in a mirror
        (ya, za), (yb, zb) = limb[k], limb[k + 1]
        stave(t, "giu_%d" % k, (32 - yb, zb), (32 - ya, za), wide, (lambda s, i, j, w, h: bands(s, i, h - 1 - j, w, h)) if k == 2 else wood(PINE, k + 4, 1.05))
    tip, thin = limb[3], lambda *_: STRING
    if nock is None:
        t.box("corda", (15.8, 32 - tip[0], tip[1] - 0.2), (0.4, 2 * tip[0] - 32, 0.4), thin), t.box("segno", (15.7, 15.2, tip[1] - 0.3), (0.6, 1.6, 0.6), lambda *_: RED)
        return t
    for k, end in enumerate((tip, (32 - tip[0], tip[1]))):
        long_, lean = math.hypot(end[0] - 16, end[1] - nock), math.degrees(math.atan2(end[1] - nock, end[0] - 16))
        y, z = (end[0] + 16) / 2, (end[1] + nock) / 2
        t.box("corda_%d" % k, (15.8, y - long_ / 2, z - 0.2), (0.4, long_, 0.4), thin, turn=(lean, 0, 0, (16, y, z)))
    arrow(t, nock, -4.4)
    return t


def arrow(t, back, swing=0.0):
    """Its tail at (16, 16, back), looking north: the wooden shaft, three feathers, the rubber cup. swing turns it a little about its tail, as it lies beside the grip."""
    turn, long_ = (0, swing, 0, (16, 16, back)), 30
    t.box("asta", (15.6, 15.6, back - long_), (0.8, 0.8, long_), lambda side, i, j, w, h: shade(PINE, 1.2 if side == "up" else 0.8 if side == "down" else 1.0), turn=turn)
    t.box("cocca", (15.5, 15.5, back - 0.9), (1, 1, 1.4), lambda *_: RED, turn=turn)
    for k, c in enumerate((RED, YELLOW, YELLOW)):
        feather = lambda side, i, j, w, h, c=c: shade(c, 0.86 if (i + j) % 3 == 0 else 1.06)  # noqa: E731
        t.box("penna_%d" % k, (15.9, 16.3, back - 8), (0.2, 2.2, 6), feather, turn=(0, swing, (0, 120, 240)[k], (16, 16, back)))
    for k, (r, z, deep) in enumerate(((0.9, 1.6, 1.8), (1.5, 0.6, 1.2), (2.0, -0.5, 1.2))):  # the cup opens towards what it is shot at
        t.box("ventosa_%d" % k, (16 - r, 16 - r, back - long_ - deep + z), (2 * r, 2 * r, deep), lambda side, i, j, w, h: shade(RED, 0.72 if side == "front" and 0 < i < w - 1 and 0 < j < h - 1 else 1.14 if side == "up" else 0.94), turn=turn)


def freccia_ventosa():
    t = Thing("freccia_ventosa_in_mano", 2952, 64, unit=0.5)
    arrow(t, 31)
    return t


REST = ((21.0, 14.6), (28.0, 15.4), (34.0, 17.6), (38.6, 21.0))
HALF = ((21.0, 14.6), (27.8, 15.7), (33.4, 18.6), (37.2, 22.7))
FULL = ((21.0, 14.6), (27.5, 16.0), (32.4, 19.6), (35.4, 24.6))
MADE = {"arco_laboratorio_in_mano": lambda: bow("arco_laboratorio_in_mano", 2949, REST, None), "arco_laboratorio_mezzo": lambda: bow("arco_laboratorio_mezzo", 2950, HALF, 29.0), "arco_laboratorio_tirato": lambda: bow("arco_laboratorio_tirato", 2951, FULL, 36.0),
        "freccia_ventosa_in_mano": freccia_ventosa}


# ---------------------------------------------------------------- how it is held

def about(axis, degrees):
    a, (x, y) = math.radians(degrees), {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]
    m = [[1.0 if r == c else 0.0 for c in range(3)] for r in range(3)]
    m[x][x] = m[y][y] = math.cos(a)
    m[x][y], m[y][x] = -math.sin(a), math.sin(a)
    return m


def times(*ms):
    out = ms[0]
    for m in ms[1:]:
        out = [[sum(out[r][k] * m[k][c] for k in range(3)) for c in range(3)] for r in range(3)]
    return out


def drawn(turned, moved, size):
    """The display that shows the model as asked for (turns, sixteenths) while the game turns the hand of who draws a bow (FirstPersonHandsAndItemsRenderer, BOW): that turn taken back."""
    game = times(about("x", -13.935), about("y", 35.3), about("z", -9.785), about("y", -45))
    back = [list(c) for c in zip(*game)]
    want = times(about("x", turned[0]), about("y", turned[1]), about("z", turned[2]))
    m = times(back, want)
    angles = (math.degrees(math.atan2(-m[1][2], m[2][2])), math.degrees(math.asin(max(-1, min(1, m[0][2])))), math.degrees(math.atan2(-m[0][1], m[0][0])))
    shift = [moved[0] + 0.2785682 * 16, moved[1] - 0.18344387 * 16, moved[2] - 0.19731531 * 16]
    return tuple(round(a, 2) for a in angles), tuple(round(sum(back[r][k] * shift[k] for k in range(3)), 3) for r in range(3)), size


THIRD = ((-6, -8, 0), (0.2, 1.8, -1.4), 0.82)
HELD = {"arco_laboratorio_in_mano": held(THIRD, ((-4, 12, 10), (0.4, 3.4, -1.6), 0.6)), "arco_laboratorio_mezzo": held(THIRD, drawn((0, 5, 16), (-5.6, 5.4, -4.6), 0.64)), "arco_laboratorio_tirato": held(THIRD, drawn((0, 3, 16), (-7.2, 6.0, -5.2), 0.64)),
        "freccia_ventosa_in_mano": held(((0, 0, 0), (0, 2, 0), 0.7), ((0, 20, 0), (0.6, 3.0, -1.0), 0.7), ground=1.0)}


def into_the_mod(name):
    with open(os.path.join(ROOT, "art", "blockbench", "export", "item", name + ".json"), encoding="utf-8") as f:
        m = json.load(f)
    texture = "trapani_mafia:item/" + name
    out = {"format_version": m.get("format_version", "26.3"), "parent": "minecraft:block/block", "credit": "Trapani Mafia Mod, made with Blockbench (art/blockbench/arco/" + name + ".bbmodel)"}
    if "texture_size" in m:
        out["texture_size"] = m["texture_size"]
    out["textures"] = {**{key: texture for key in m.get("textures", {})}, "particle": texture}
    facce.separa(m)  # no two drawings on the same plane
    out["elements"], out["display"] = m["elements"], HELD[name]
    write(os.path.join(ASSETS, "models", "item", name + ".json"), out)


def main():
    os.makedirs(os.path.join(ASSETS, "textures", "item"), exist_ok=True)
    mcp = Mcp()
    try:
        for name, make in MADE.items():
            t = make()
            t.carry(mcp, "arco")
            t.img.save(os.path.join(ASSETS, "textures", "item", name + ".png"))
            into_the_mod(name)
    finally:
        mcp.close()
    for name in ("arco_laboratorio", "freccia_ventosa"):  # the flat ones of the windows
        write(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "trapani_mafia:item/" + name}})
    icon = lambda name, else_: {"model": {"type": "minecraft:select", "property": "minecraft:display_context", "cases": [{"when": ["gui", "on_shelf"], "model": one(name)}], "fallback": else_}}  # noqa: E731
    write(os.path.join(ASSETS, "items", "arco_laboratorio.json"), icon("arco_laboratorio", {"type": "minecraft:condition", "property": "minecraft:using_item", "on_false": one("arco_laboratorio_in_mano"), "on_true": {
        "type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "scale": 0.05, "entries": [{"threshold": 0.5, "model": one("arco_laboratorio_tirato")}], "fallback": one("arco_laboratorio_mezzo")}}))
    write(os.path.join(ASSETS, "items", "freccia_ventosa.json"), icon("freccia_ventosa", one("freccia_ventosa_in_mano")))
    print(len(MADE), "through the MCP")


if __name__ == "__main__":
    main()
