#!/usr/bin/env python3
"""
The first draft of the architectural pieces of Trapani (TF-8: windows, balconies, mouldings, what hangs on the fronts), with
the measures of docs/studi/TRAPANI_FEDELTA_VISIVA.md section 6.2: the boxes of each piece with their texture coordinates, as
Java block models that the Blockbench MCP imports (bbmodel_import_java_block) into art/blockbench/architettura. From there on
the .bbmodel is the source: it is checked, rendered, corrected and exported with the MCP like the rest of the furniture.

    python tools/gen_architettura.py            writes the pack art/blockbench/bozze (models and their textures)

Drawn facing north: the street is at z = 0 and beyond (negative), the room or the wall at z = 16. A piece in a wall (windows)
may stand out of it by a few pixels; a piece before a wall (balconies, mouldings) has the wall behind it, at z = 16.

There are tens of thousands of windows in the city, so every piece counts its faces: what the street cannot see is left out,
frames, curtains and wrought iron are drawn on planes, panes have one face only.
"""
import json
import math
import os
import shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, "art", "blockbench")
PACK = os.path.join(ART, "bozze", "assets", "trapani_mafia")
OUT = os.path.join(PACK, "models", "block", "architettura")
SIZES = {"finestra_verde": 64, "finestra_moderna_bianca": 64, "vetri": 64, "ferro_battuto": 64, "ferro_e_luce": 32, "vetrina": 64, "vetrocemento": 32,
         "balcone_moderno": 32, "pietra_cornice": 64, "impianti": 32, "tenda_sole_verde": 32, "ferri_attesa": 32, "stendibiancheria": 32, "volta": (32, 16), "volta_tufo": (32, 16), "volta_erice": (32, 16)}


class Paint:
    """A region of a texture (x0, y0, x1, y1 in its pixels): stretched over the face, or ({@code crop}) cut at sixteen pixels a block."""

    def __init__(self, texture, x0, y0, x1, y1, crop=False):
        self.texture, self.box, self.crop = texture, (x0, y0, x1, y1), crop

    def uv(self, w, h, flip=False):
        x0, y0, x1, y1 = self.box
        if self.crop:
            x1, y1 = min(x1, x0 + w), min(y1, y0 + h)
        if flip:
            x0, x1 = x1, x0
        wide, high = SIZES[self.texture] if isinstance(SIZES[self.texture], tuple) else (SIZES[self.texture],) * 2
        return [round(x0 * 16 / wide, 4), round(y0 * 16 / high, 4), round(x1 * 16 / wide, 4), round(y1 * 16 / high, 4)]


class Piece:
    def __init__(self, name, *textures, ao=True):
        self.name, self.textures, self.elements, self.ao = name, list(textures), [], ao

    def box(self, name, a, b, paint, faces="north south east west up down", other=None, flip="", cull="", turn=None, spin=""):
        """
        A box, or a plane where two of its coordinates are the same.

        @param other  the sides painted otherwise: side -> Paint
        @param flip   the sides whose paint is mirrored
        @param spin   the sides whose paint is upside down
        @param cull   the sides the game may leave out when a block like this one stands against them
        @param turn   (axis, angle, origin)
        """
        e = {"name": name, "from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b], "faces": {}}
        dx, dy, dz = b[0] - a[0], b[1] - a[1], b[2] - a[2]
        spans = {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}
        for side in faces.split():
            w, h = spans[side]
            if w <= 0 or h <= 0:
                raise SystemExit("%s: side %s of %s has no area" % (self.name, side, name))
            p = (other or {}).get(side, paint)
            if p.texture not in self.textures:
                raise SystemExit("%s: texture %s is not declared" % (self.name, p.texture))
            uv = p.uv(w, h, side in flip.split())
            if side in spin.split():
                uv = [uv[0], uv[3], uv[2], uv[1]]
            e["faces"][side] = {"uv": uv, "texture": "#%d" % self.textures.index(p.texture)}
            if side in cull.split():
                e["faces"][side]["cullface"] = side
        if turn:
            axis, angle, origin = turn
            e["rotation"] = {"origin": [round(v, 3) for v in origin], "axis": axis, "angle": round(angle, 2)}
        self.elements.append(e)

    def sposta(self, dx=0, dy=0, dz=0):
        """Moves all of it: a piece two cells deep goes from -16, towards whoever uses it, to 16, where its cells are."""
        for e in self.elements:
            for k, d in enumerate((dx, dy, dz)):
                e["from"][k], e["to"][k] = round(e["from"][k] + d, 3), round(e["to"][k] + d, 3)
                if "rotation" in e:
                    e["rotation"]["origin"][k] = round(e["rotation"]["origin"][k] + d, 3)
        return self

    def write(self):
        paint = os.path.join(PACK, "textures", "block", "arredi")
        os.makedirs(OUT, exist_ok=True)
        os.makedirs(paint, exist_ok=True)
        names = {}
        for k, texture in enumerate(self.textures):
            shutil.copyfile(os.path.join(ART, "textures", texture + ".png"), os.path.join(paint, texture + ".png"))
            names[str(k)] = "trapani_mafia:block/arredi/" + texture
        names["particle"] = names["0"]
        model = {"textures": names, "elements": self.elements}
        if not self.ao:
            model = {"ambientocclusion": False, **model}
        with open(os.path.join(OUT, self.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(model, f, indent=1)
            f.write("\n")
        print("%-30s %3d elements %4d faces" % (self.name, len(self.elements), sum(len(e["faces"]) for e in self.elements)))


# ------------------------------------------------------------------ the windows of the old houses
F = "finestra_verde"
LEAF, LONG_LEAF, EDGE = Paint(F, 0, 0, 8, 32), Paint(F, 8, 0, 16, 48), Paint(F, 1, 33, 2, 63)
SASH, LONG_SASH, CURTAIN = Paint(F, 16, 0, 32, 32), Paint(F, 32, 0, 48, 48), Paint(F, 16, 32, 32, 64)
JAMB, REVEAL = Paint(F, 48, 0, 56, 48, True), Paint(F, 56, 0, 64, 48, True)
STONE, UNDER = Paint(F, 32, 48, 64, 56, True), Paint(F, 32, 56, 64, 64, True)
PLASTER = Paint(F, 60, 0, 64, 8)  # the reveal is stone outside and plaster in the room
PANE, LONG_PANE = Paint("vetri", 16, 0, 32, 32), Paint("vetri", 0, 0, 16, 48)


def leaf(p, side, high, how):
    """
    A louvred leaf: {@code aperta} flat on the wall, {@code chiusa} over its half of the opening, {@code accostata} a hand
    ajar, {@code socchiusa} half open.
    """
    sx = side == "sx"
    paint = LEAF if high == 32 else LONG_LEAF
    y0, y1 = 0.6, high - 0.6
    if how == "aperta":
        a, b = ((-8.9, y0, -2.4), (-0.9, y1, -1.4)) if sx else ((16.9, y0, -2.4), (24.9, y1, -1.4))
        p.box("persiana_" + side, a, b, EDGE, "north east west up down", {"north": paint}, flip="" if sx else "north")
        return
    a, b = ((0.6, y0, 0.2), (8, y1, 1.2)) if sx else ((8, y0, 0.2), (15.4, y1, 1.2))
    angle = {"chiusa": 0, "accostata": 24, "socchiusa": 58}[how]
    hinge = (0.6 if sx else 15.4, high / 2, 0.2)
    p.box("persiana_" + side, a, b, EDGE, "north south east west up down" if angle else "north south", {"north": paint, "south": paint},
          flip="north" if sx else "south", turn=("y", angle if sx else -angle, hinge) if angle else None)


def surround(p, high, sill):
    """Jambs, lintel and little cornice of stone, standing a pixel out of the plaster; under them a sill, or a threshold."""
    # as deep as the wall: on the edge of a step they are the flank of the hole
    p.box("stipite_sx", (-2.6, 0, -1), (0.6, high, 16), JAMB, "north east west", {"east": REVEAL}, flip="east")
    p.box("stipite_dx", (15.4, 0, -1), (18.6, high, 16), JAMB, "north east west", {"west": REVEAL})
    p.box("architrave", (-2.6, high, -1), (18.6, high + 3, 0), STONE, "north east west")
    p.box("cimasa", (-3.6, high + 3, -2.6), (19.6, high + 4.6, 0), STONE, "north east west up down", {"down": UNDER})
    p.box("cielino", (0.6, high - 0.5, 0), (15.4, high - 0.5, 7), UNDER, "down")
    p.box("cielino_dentro", (0.6, high - 0.5, 7.6), (15.4, high - 0.5, 16), PLASTER, "down")
    if sill:
        p.box("davanzale", (-3.2, -1.6, -2.8), (19.2, 0.6, 16), STONE, "north east west up down", {"down": UNDER})
    else:
        p.box("soglia", (0.6, 0, -0.6), (15.4, 0.4, 16), STONE, "north up")


def glazing(p, high):
    """The glazed leaves shut in their frame, the panes a hair behind them, the curtains."""
    paint, pane = (SASH, PANE) if high == 32 else (LONG_SASH, LONG_PANE)
    low = 0.6 if high == 32 else 0.4
    p.box("telaio", (0.6, low, 7), (15.4, high - 0.5, 7), paint, "north south", flip="south")
    p.box("vetro", (0.6, low, 7.6), (15.4, high - 0.5, 7.6), pane, "north")
    p.box("tende", (0.6, low, 10), (15.4, high - 0.5, 10), CURTAIN, "north south")


def window(name, sx, dx):
    p = Piece(name, F, "vetri", ao=False)
    surround(p, 32, True)
    glazing(p, 32)
    leaf(p, "sx", 32, sx)
    leaf(p, "dx", 32, dx)
    p.write()


def french_window(name, sx, dx, through=False):
    """Open ({@code through}), its glazed leaves are turned into the room and one can walk out between the curtains."""
    p = Piece(name, F, "vetri", ao=False)
    surround(p, 48, False)
    if through:
        for side, x, half, look in (("sx", 1.3, (40, 0, 48, 48), "east"), ("dx", 14.7, (32, 0, 40, 48), "west")):
            p.box("anta_" + side, (x, 0.4, 7.6), (x, 47.5, 15.4), Paint(F, *half), "east west")
            p.box("anta_%s_vetro" % side, (x, 0.4, 7.6), (x, 47.5, 15.4), Paint("vetri", 0, 0, 8, 48), look)
        p.box("tende", (0.6, 0.4, 7.2), (15.4, 47.5, 7.2), CURTAIN, "north south")
    else:
        glazing(p, 48)
    leaf(p, "sx", 48, sx)
    leaf(p, "dx", 48, dx)
    p.write()


def grille():
    """The windows of the ground floor: the iron grille of the old town between its jambs."""
    p = Piece("finestra_inferriata", F, "vetri", "ferro_battuto", ao=False)
    surround(p, 32, True)
    glazing(p, 32)
    p.box("inferriata", (0.6, 0.6, 1.6), (15.4, 31.5, 1.6), Paint("ferro_battuto", 0, 0, 32, 64), "north south")
    p.write()


# ------------------------------------------------------------------ the windows of the flats
M = "finestra_moderna_bianca"
DOOR, WINDOW, NET = Paint(M, 32, 0, 64, 32), Paint(M, 0, 32, 32, 48), Paint(M, 0, 48, 32, 64)
TRAVERTINE, TRAVERTINE_UNDER = Paint(M, 32, 32, 64, 40, True), Paint(M, 32, 40, 64, 44, True)
CASE, METAL, FLANK, INSIDE = Paint(M, 32, 44, 64, 52), Paint(M, 33, 53, 47, 63), Paint(M, 48, 52, 64, 58), Paint(M, 48, 58, 64, 64)
DOOR_PANE, WINDOW_PANE = Paint("vetri", 32, 0, 64, 32), Paint("vetri", 32, 32, 64, 48)


def slats(rows):
    """The last rows of the roller shutter, down to the bar at its foot."""
    return Paint(M, 0, 32 - rows, 32, 32)


def flanks(p, wide, high):
    """The plaster of the room on the sides of the hole, behind the frame."""
    p.box("spalla_sx", (0.05, 0, 6.6), (0.05, high, 16), INSIDE, "east")
    p.box("spalla_dx", (wide - 0.05, 0, 6.6), (wide - 0.05, high, 16), INSIDE, "west")


def modern(name, door, shutter, through=False):
    """
    Two blocks wide: sliding panes in their aluminium frame, the box of the roller shutter over them; one block high over its
    sill of travertine, or two blocks down to the floor.

    @param shutter how many pixels of the shutter are down
    @param through one pane slid behind the other, the way out free
    """
    high = 32 if door else 16
    p = Piece(name, M, "vetri", ao=False)
    low, top = (0.4, 29.4) if door else (0.5, 13.5)
    if door:
        p.box("soglia", (0, 0.4, 0), (32, 0.4, 16), TRAVERTINE, "up")
    else:
        p.box("davanzale", (0, -1, -1.4), (32, 0.5, 16), TRAVERTINE, "north east west up down", {"down": TRAVERTINE_UNDER})
    p.box("cassonetto", (0, top, 2.4), (32, high, 16), CASE, "north south down", {"down": METAL})
    flanks(p, 32, top)
    # the flanks of the hole, seen only where the wall steps back beside it
    p.box("imbotte", (0, 0, 0), (32, high, 16), FLANK, "east west")
    down = max(shutter, 1.6)
    shut = low + down >= top - 0.2
    sides = "north south" if shutter > 1.6 else "north"
    p.box("telo", (0.2, low if shut else top - down, 3.8), (31.8, top, 3.8), slats(round(top - low) if shut else max(2, round(down))), sides)
    if through:
        p.box("montante", (0, low, 6), (1.6, top, 6), Paint(M, 32, 0, 33.6, 32), "north south")
        p.box("anta_dx", (15, low, 6), (32, top, 6), Paint(M, 47, 0, 64, 32), "north south", flip="north south")
        p.box("anta_sx", (14, low, 7.2), (31, top, 7.2), Paint(M, 32, 0, 49, 32), "north south")
        p.box("vetro", (15.6, low, 6.6), (31, top, 6.6), Paint("vetri", 48, 0, 64, 32), "north")
        p.box("tenda_dx", (19, low, 10), (32, top, 10), Paint(M, 0, 48, 12, 64), "north south")
        p.box("tenda_sx", (0.2, low, 10), (3.2, top, 10), Paint(M, 20, 48, 24, 64), "north south")
    else:
        p.box("ante", (0, low, 6), (32, top, 6), DOOR if door else WINDOW, "south" if shut else "north south", flip="south")
        if not shut:
            p.box("vetro", (0.8, low, 6.6), (31.2, top, 6.6), DOOR_PANE if door else WINDOW_PANE, "north")
        p.box("tende", (0.2, low, 10), (31.8, top, 10), NET, "south" if shut else "north south")
    p.write()


def narrow(name, door, shutter, through=False):
    """The same one block wide, a single pane: for the bathrooms, and for the walls whose steps leave no room for two."""
    high = 32 if door else 16
    p = Piece(name, M, "vetri", ao=False)
    low, top = (0.4, 29.4) if door else (0.5, 13.5)
    if door:
        p.box("soglia", (0, 0.4, 0), (16, 0.4, 16), TRAVERTINE, "up")
    else:
        p.box("davanzale", (0, -1, -1.4), (16, 0.5, 16), TRAVERTINE, "north east west up down", {"down": TRAVERTINE_UNDER})
    p.box("cassonetto", (0, top, 2.4), (16, high, 16), Paint(M, 32, 44, 48, 52), "north south down", {"down": METAL})
    flanks(p, 16, top)
    p.box("imbotte", (0, 0, 0), (16, high, 16), FLANK, "east west")
    down = max(shutter, 1.6)
    shut = low + down >= top - 0.2
    rows = round(top - low) if shut else max(2, round(down))
    p.box("telo", (0.2, low if shut else top - down, 3.8), (15.8, top, 3.8), Paint(M, 0, 32 - rows, 16, 32), "north south" if shutter > 1.6 else "north")
    sash, pane = (Paint(M, 32, 0, 48, 32), Paint("vetri", 32, 0, 48, 32)) if door else (Paint(M, 0, 32, 16, 48), Paint("vetri", 32, 32, 48, 48))
    if through:
        # turned into the room on its hinges
        p.box("anta", (15, low, 6), (15, top, 15.4), Paint(M, 32, 0, 42, 32), "east west")
        p.box("anta_vetro", (15, low, 6), (15, top, 15.4), Paint("vetri", 32, 0, 42, 32), "west")
        p.box("tenda", (0.2, low, 10), (3.4, top, 10), Paint(M, 20, 48, 24, 64), "north south")
    else:
        p.box("anta", (0, low, 6), (16, top, 6), sash, "south" if shut else "north south", flip="south")
        if not shut:
            p.box("vetro", (0.8, low, 6.6), (15.2, top, 6.6), pane, "north")
        p.box("tenda", (0.2, low, 10), (8, top, 10), Paint(M, 19, 48, 28, 64), "south" if shut else "north south")
    p.write()


def stairs_window():
    p = Piece("finestra_scala", "vetrocemento")
    glass, edge = Paint("vetrocemento", 0, 0, 16, 16), Paint("vetrocemento", 16, 0, 32, 16, True)
    p.box("vetromattoni", (1, 1, 3), (15, 15, 10), glass, "north south")
    p.box("cornice_basso", (0, 0, 1.6), (16, 1, 11.4), edge, "north south up")
    p.box("cornice_alto", (0, 15, 1.6), (16, 16, 11.4), edge, "north south down")
    p.box("cornice_sx", (0, 1, 1.6), (1, 15, 11.4), edge, "north south east")
    p.box("cornice_dx", (15, 1, 1.6), (16, 15, 11.4), edge, "north south west")
    p.box("imbotte", (0, 0, 0), (16, 16, 16), edge, "east west")
    p.write()


# ------------------------------------------------------------------ the balconies
B = "balcone_moderno"
WHITE, TILES, WIRED, PAINTED = Paint(B, 0, 0, 16, 16, True), Paint(B, 16, 0, 32, 16), Paint(B, 0, 16, 16, 32, True), Paint(B, 16, 16, 32, 32, True)
IRON = Paint("ferro_e_luce", 0, 0, 16, 16, True)
STRAIGHT, PLAIN, BELLY = (32, 0, 64, 32), (32, 8, 64, 32), (32, 32, 64, 64)


def slab():
    p = Piece("soletta_balcone", B)
    p.box("soletta", (0, 11, 0.4), (16, 16, 16), WHITE, "east west up down", {"up": TILES})
    p.box("frontalino", (0, 9.6, 0), (16, 16.4, 0.4), WHITE, "north south east west up down")
    p.write()


def railing(name, textures, front, side):
    """A railing in three pieces, by the first word of their names: {@code fronte} always, {@code ovest} and {@code est} where
    the balcony ends."""
    p = Piece(name, *textures)
    front(p)
    for end, sx in (("ovest", True), ("est", False)):
        side(p, end, sx)
    p.write()


def iron_side(p, end, sx, z, region, rail):
    """The side of an iron railing: its bars on a plane from {@code z} back to the wall, the handrail on them."""
    x = 0.5 if sx else 15.5
    x0, y0, x1, y1 = region
    p.box(end + "_bacchette", (x, 0, z), (x, 15, 16), Paint("ferro_battuto", x0, y0, x0 + (x1 - x0) * (16 - z) / 16, y1), "east west")
    a, b = (0, 1.2) if sx else (14.8, 16)
    p.box(end + "_corrimano", (a, 14.9, z + rail), (b, 15.9, 16), IRON, "east west up down")


def straight_iron():
    """Straight bars between flat rails, a band of rings under the handrail: the balconies of the nineteenth century and after."""
    def front(p):
        p.box("fronte_bacchette", (0, 0, 6.6), (16, 15, 6.6), Paint("ferro_battuto", *STRAIGHT), "north south")
        p.box("fronte_corrimano", (0, 14.9, 5.9), (16, 15.9, 7.3), IRON, "north south up down")

    railing("ringhiera_dritta", ["ferro_e_luce", "ferro_battuto"], front, lambda p, end, sx: iron_side(p, end, sx, 6.6, STRAIGHT, 0.7))


def modern_iron():
    """The same at the edge of the slabs of the flats, without ornament."""
    def front(p):
        p.box("fronte_bacchette", (0, 0.4, 1.2), (16, 15, 1.2), Paint("ferro_battuto", *PLAIN), "north south")
        p.box("fronte_corrimano", (0, 14.9, 0.5), (16, 15.7, 1.9), IRON, "north south up down")

    railing("ringhiera_moderna", ["ferro_e_luce", "ferro_battuto"], front, lambda p, end, sx: iron_side(p, end, sx, 1.2, PLAIN, 0.7))


# the profile of a goose breast from the slab up: distance from the wall's far side, height
GOOSE = [(6.2, 0.4), (3.6, 3.0), (3.0, 6.0), (4.6, 9.4), (6.3, 12.2), (6.6, 15.0)]


def bellied_iron():
    """The bellied railing of the baroque balconies, that left room for the skirts: its bars bent in five planes."""
    def front(p):
        lengths = [math.dist(GOOSE[k], GOOSE[k + 1]) for k in range(len(GOOSE) - 1)]
        whole, done = sum(lengths), 0
        x0, y0, x1, y1 = BELLY
        for k, length in enumerate(lengths):
            (z0, h0), (z1, h1) = GOOSE[k], GOOSE[k + 1]
            z, h = (z0 + z1) / 2, (h0 + h1) / 2
            angle = math.degrees(math.atan2(z1 - z0, h1 - h0))
            low, high = y1 - (y1 - y0) * done / whole, y1 - (y1 - y0) * (done + length) / whole
            p.box("fronte_petto_%d" % k, (0, h - length / 2, z), (16, h + length / 2, z), Paint("ferro_battuto", x0, high, x1, low), "north south",
                  turn=("x", angle, (8, h, z)))
            done += length
        p.box("fronte_base", (0, 0, 5.8), (16, 0.7, 6.8), IRON, "north south up")
        p.box("fronte_corrimano", (0, 14.9, 5.9), (16, 15.9, 7.3), IRON, "north south up down")

    railing("ringhiera_panciuta", ["ferro_e_luce", "ferro_battuto"], front, lambda p, end, sx: iron_side(p, end, sx, 6.6, BELLY, 0.7))


def masonry():
    def front(p):
        p.box("fronte_parapetto", (0, 0, 0.6), (16, 14, 2.8), WHITE, "north south")
        p.box("fronte_copertina", (0, 14, 0.2), (16, 15.2, 3.2), WHITE, "north south up down")

    def side(p, end, sx):
        a, b = (0, 2.2) if sx else (13.8, 16)
        p.box(end + "_parapetto", (a, 0, 0.6), (b, 14, 16), WHITE, "east west")
        p.box(end + "_copertina", (a if sx else a - 0.4, 14, 3.2), (b + 0.4 if sx else b, 15.2, 16), WHITE, "east west up down")

    railing("parapetto_muratura", [B], front, side)


def wired_glass():
    def front(p):
        p.box("fronte_corrimano", (0, 14.4, 1), (16, 15.6, 2.6), PAINTED, "north south up down")
        p.box("fronte_traversa", (0, 1, 1.2), (16, 2, 2.4), PAINTED, "north south up down")
        p.box("fronte_montante", (7.5, 0, 1.2), (8.5, 14.4, 2.4), PAINTED, "north south east west")
        p.box("fronte_vetro", (0, 2, 1.8), (16, 14.4, 1.8), WIRED, "north south")

    def side(p, end, sx):
        x = 0.5 if sx else 15.5
        a, b = (0, 1) if sx else (15, 16)
        p.box(end + "_corrimano", (a, 14.4, 2.6), (b, 15.6, 16), PAINTED, "east west up down")
        p.box(end + "_traversa", (a, 1, 2.4), (b, 2, 16), PAINTED, "east west up down")
        p.box(end + "_vetro", (x, 2, 2.4), (x, 14.4, 16), WIRED, "east west")

    railing("parapetto_vetro", [B], front, side)


# ------------------------------------------------------------------ the mouldings
C = "pietra_cornice"
LIGHT, DARK, SHAFT, CAPITAL = Paint(C, 0, 0, 16, 16, True), Paint(C, 16, 0, 32, 16, True), Paint(C, 32, 0, 48, 16), Paint(C, 48, 0, 64, 16)
DENTILS = Paint(C, 0, 16, 16, 24)


def pilaster():
    sides = "north east west"
    for part in ("base", "fusto", "capitello"):
        p = Piece("lesena_" + part, C)
        if part == "base":
            p.box("plinto", (2, 0, 12.8), (14, 4.6, 16), LIGHT, sides + " up")
            p.box("toro", (2.5, 4.6, 13.3), (13.5, 6.4, 16), LIGHT, sides + " up")
            p.box("fusto", (3, 6.4, 14), (13, 16, 16), LIGHT, sides, {"north": SHAFT})
        elif part == "fusto":
            p.box("fusto", (3, 0, 14), (13, 16, 16), LIGHT, sides, {"north": SHAFT})
        else:
            p.box("fusto", (3, 0, 14), (13, 5.6, 16), LIGHT, sides, {"north": SHAFT})
            p.box("collarino", (2.6, 5.6, 13.6), (13.4, 6.6, 16), LIGHT, sides + " down", {"down": DARK})
            p.box("campana", (2.2, 6.6, 13.2), (13.8, 12, 16), LIGHT, sides + " down", {"north": CAPITAL, "down": DARK})
            p.box("abaco", (1.4, 12, 12.4), (14.6, 14.4, 16), LIGHT, sides + " up down", {"down": DARK})
        p.write()


def string_course():
    p = Piece("marcapiano", C)
    p.box("listello", (0, 9.4, 14.8), (16, 12, 16), LIGHT, "north down", {"down": DARK})
    p.box("toro", (0, 12, 13.6), (16, 14.8, 16), LIGHT, "north up down", {"down": DARK})
    p.write()


def pediments():
    """Over the windows of the piano nobile, resting on their little cornice: one with two slopes, one in an arc."""
    sides = "north up down east west"
    p = Piece("timpano", C)
    p.box("base", (-5, 4.4, 12), (21, 6, 16), LIGHT, sides, {"down": DARK})
    p.box("campo_basso", (-1.5, 6, 14.2), (17.5, 7.7, 16), DARK, "north")
    p.box("campo_alto", (3, 7.7, 14.2), (13, 9.6, 16), DARK, "north")
    for side, x, angle in (("sx", 1.2, 22.5), ("dx", 14.8, -22.5)):
        p.box("falda_" + side, (x - 7.6, 8, 11.4), (x + 7.6, 9.8, 16), LIGHT, sides, {"down": DARK}, turn=("z", angle, (x, 8.9, 14)))
    p.write()
    p = Piece("timpano_curvo", C)
    p.box("base", (-5, 4.4, 12), (21, 6, 16), LIGHT, sides, {"down": DARK})
    p.box("campo_basso", (-2, 6, 14.2), (18, 8.2, 16), DARK, "north")
    p.box("campo_alto", (1.5, 8.2, 14.2), (14.5, 10, 16), DARK, "north")
    half, rise = 13.4, 5.4
    radius = (half * half + rise * rise) / (2 * rise)
    step = math.asin(half / radius) / 2
    for k, turn in enumerate((-1.5, -0.5, 0.5, 1.5)):
        a = turn * step
        x, y = 8 + radius * math.cos(step / 2) * math.sin(a), 6 + rise - radius + radius * math.cos(step / 2) * math.cos(a)
        reach = radius * math.sin(step / 2) + 0.35
        p.box("arco_%d" % k, (x - reach, y - 0.9, 11.4), (x + reach, y + 0.9, 16), LIGHT, sides, {"down": DARK}, turn=("z", -math.degrees(a), (x, y, 14)))
    p.write()


# the profile of the cornice from below: how high, how far out of the wall
PROFILE = [(0, 3, 2.4), (3, 6.4, 5), (6.4, 9, 8.6), (9, 13, 11), (13, 16, 13)]


def cornice():
    """Drawn as the stairs of the game are: the wall to the east; inner, a wall to the south too; outer, only a corner to the
    south-east. The second band is the row of dentils."""
    last = len(PROFILE) - 1
    for shape in ("", "_inner", "_outer"):
        p = Piece("cornicione" + shape, C)
        for k, (y0, y1, out) in enumerate(PROFILE):
            x = 16 - out
            front = {"west": DENTILS, "north": DENTILS} if k == 1 else {}
            tone = {"down": DARK, **front}
            top = " up" if k == last else ""
            if shape == "_outer":
                p.box("fascia_%d" % k, (x, y0, x), (16, y1, 16), LIGHT, "west north down" + top, tone)
            elif shape == "_inner":
                p.box("fascia_%d" % k, (x, y0, 0), (16, y1, x), LIGHT, "west down" + top, tone)
                p.box("fascia_sud_%d" % k, (0, y0, x), (16, y1, 16), LIGHT, "north down" + top, tone)
            else:
                p.box("fascia_%d" % k, (x, y0, 0), (16, y1, 16), LIGHT, "west north south down" + top, {"down": DARK, "west": DENTILS} if k == 1 else {"down": DARK},
                      cull="north south")
        p.write()


def vault():
    """The springing of a vault (IN-05), on the models of the stairs of the game like the cornice: a quarter of an ellipse from the moulding on the wall up to the ceiling, in bands two pixels high. Inner, where
    two walls meet, is the groin of a cloister vault; outer goes round a corner."""
    for stuff in ("volta", "volta_tufo", "volta_erice"):
        plaster, moulding = Paint(stuff, 0, 0, 16, 16, True), Paint(stuff, 16, 0, 32, 16, True)
        bands = [(0.0, 2.0, 1.8, moulding)]
        for k in range(7):
            y0, y1 = 2 + 2 * k, 4 + 2 * k
            bands.append((y0, y1, round(16 * (1 - math.sqrt(1 - ((y0 + y1) / 2 - 2) ** 2 / 14 ** 2)), 2), plaster))
        for shape in ("", "_inner", "_outer"):
            p = Piece(stuff + shape, stuff, ao=False)
            for k, (y0, y1, out, paint) in enumerate(bands):
                x = round(16 - max(0.4, out), 2)
                if shape == "_outer":
                    p.box("fascia_%d" % k, (x, y0, x), (16, y1, 16), paint, "west north down", {"down": plaster})
                elif shape == "_inner":
                    p.box("fascia_%d" % k, (x, y0, 0), (16, y1, x), paint, "west down", {"down": plaster})
                    p.box("fascia_sud_%d" % k, (0, y0, x), (16, y1, 16), paint, "north down", {"down": plaster})
                else:
                    p.box("fascia_%d" % k, (x, y0, 0), (16, y1, 16), paint, "west down", {"down": plaster})
            p.write()


# ------------------------------------------------------------------ what hangs on the fronts
def downpipe():
    zinc, rust = Paint("impianti", 0, 16, 16, 32, True), Paint("impianti", 16, 16, 32, 32, True)
    p = Piece("pluviale", "impianti")
    p.box("tubo", (6.6, 0, 12.4), (9.4, 16, 15.2), zinc, "north east west")
    p.box("collare", (6, 9, 12), (10, 10.4, 16), rust, "north east west up down")
    p.write()


def conditioner():
    i = "impianti"
    fan, case, rust = Paint(i, 2, 1, 14, 15), Paint(i, 16, 0, 32, 16, True), Paint(i, 16, 16, 32, 32, True)
    p = Piece("condizionatore", i)
    p.box("cassa", (1, 4, 7), (15, 14, 13.4), case)
    p.box("ventola", (1.4, 4.4, 6.8), (10.4, 13.6, 6.8), fan, "north")
    for side, x in (("sx", 3), ("dx", 12)):
        p.box("staffa_" + side, (x, 3.2, 7.4), (x + 1, 4, 16), rust, "north east west down")
        p.box("puntello_" + side, (x, 0.6, 15.2), (x + 1, 3.2, 16), rust, "north east west down")
    p.box("tubo", (13.4, 0, 14.6), (14.4, 8, 15.6), rust, "north east west down")
    p.write()


def waiting_bars():
    """The stub of a pillar on a roof that was to carry another storey, with its four bars."""
    t = "ferri_attesa"
    concrete, rust = Paint(t, 0, 0, 16, 16, True), Paint(t, 16, 0, 32, 16, True)
    p = Piece(t, t)
    p.box("pilastro", (4.5, 0, 4.5), (11.5, 7, 11.5), concrete, "north south east west up")
    for k, (x, z, axis, angle) in enumerate(((5.3, 5.3, "x", -5), (10, 5.3, "z", -7), (5.3, 10, "x", 8), (10, 10, "z", 3))):
        p.box("ferro_%d" % k, (x, 6.5, z), (x + 0.7, 17 - k * 0.9, z + 0.7), rust, "north south east west up", turn=(axis, angle, (x + 0.35, 7, z + 0.35)))
    p.write()


def clothes_line(bare=False):
    """Two poles and three cords on a terrace, the washing of the week on them: two blocks wide and two high. {@code bare}: taken in."""
    t = "stendibiancheria"
    iron, cord = Paint(t, 0, 0, 16, 4), Paint(t, 0, 4, 16, 8, True)
    p = Piece("stenditoio_terrazza" + ("_vuoto" if bare else ""), t, ao=False)
    for side, x in (("sx", 0.8), ("dx", 30.2)):
        p.box("palo_" + side, (x, 0, 7.4), (x + 1, 30, 8.4), iron, "north south east west up")
        p.box("traversa_" + side, (x, 28.4, 2), (x + 1, 29.4, 14), iron, "north south east west up down")
    wash = {"lenzuolo": (0, 8, 8, 16), "camicia": (8, 8, 16, 16), "rosa": (16, 0, 24, 8), "giallo": (24, 0, 32, 8), "canovaccio": (16, 8, 24, 16), "righe": (24, 8, 32, 16)}
    for k, (z, hung) in enumerate(((3, (("lenzuolo", 3, 16, 11), ("giallo", 18.5, 25, 18))), (8, (("camicia", 4.5, 11, 17.5), ("righe", 13, 24, 14), ("canovaccio", 25.5, 29.5, 21))),
                                   (13, (("rosa", 3.5, 10, 17), ("lenzuolo", 13.5, 28, 12))))):
        p.box("corda_%d" % k, (1.8, 29, z - 0.15), (30.2, 29.3, z + 0.15), cord, "north south up down")
        for name, x0, x1, y in () if bare else hung:
            p.box("%s_%d" % (name, k), (x0, y, z), (x1, 29.2, z), Paint(t, *wash[name]), "north south")
    p.write()


def rack_taken_in():
    """The rack under the windows of the vicoli with nothing on its cords: the brackets and the cords of the project that has the washing."""
    with open(os.path.join(ART, "export", "block", "arredi", "stendibiancheria.json"), encoding="utf-8") as f:
        model = json.load(f)
    model["elements"] = [e for e in model["elements"] if e["name"].startswith(("piastra", "staffa", "corda"))]
    model["textures"] = {k: "trapani_mafia:block/arredi/stendibiancheria" for k in model["textures"]}
    with open(os.path.join(OUT, "stendibiancheria_vuoto.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(model, f, indent=1)


def awning():
    """Two blocks wide: the striped cloth let down from the wall over the balcony, its valance, the arms."""
    t = "tenda_sole_verde"
    cloth, valance, iron = Paint(t, 0, 0, 32, 24), Paint(t, 0, 24, 32, 28), Paint(t, 0, 28, 32, 32, True)
    p = Piece("tenda_sole", t)
    p.box("rullo", (0, 10.6, 13.6), (32, 12.8, 16), iron, "north east west up down")
    p.box("telo", (0.4, 11.8, -9), (31.6, 11.8, 14.6), cloth, "up down", turn=("x", -22.5, (16, 11.8, 14.6)))
    p.box("balza", (0.4, -0.8, -7.2), (31.6, 2.9, -7.2), valance, "north south")
    p.box("braccio_sx", (1.4, 2.2, -7), (2, 3, 16), iron, "north east west down")
    p.box("braccio_dx", (30, 2.2, -7), (30.6, 3, 16), iron, "north east west down")
    p.write()


if __name__ == "__main__":
    shutil.rmtree(OUT, ignore_errors=True)
    window("finestra", "chiusa", "chiusa")
    window("finestra_accostata", "accostata", "accostata")
    window("finestra_aperta", "aperta", "aperta")
    window("finestra_socchiusa", "aperta", "socchiusa")
    french_window("portafinestra", "chiusa", "chiusa")
    french_window("portafinestra_accostata", "accostata", "accostata")
    french_window("portafinestra_aperta", "aperta", "aperta", True)
    grille()
    modern("finestra_moderna", False, 13)
    modern("finestra_moderna_aperta", False, 0)
    modern("finestra_moderna_mezza", False, 7)
    modern("portafinestra_moderna", True, 29)
    modern("portafinestra_moderna_mezza", True, 14)
    modern("portafinestra_moderna_aperta", True, 0, True)
    narrow("finestra_stretta", False, 13)
    narrow("finestra_stretta_aperta", False, 0)
    narrow("finestra_stretta_mezza", False, 7)
    narrow("portafinestra_stretta", True, 29)
    narrow("portafinestra_stretta_mezza", True, 14)
    narrow("portafinestra_stretta_aperta", True, 0, True)
    stairs_window()
    slab()
    straight_iron()
    modern_iron()
    bellied_iron()
    masonry()
    wired_glass()
    pilaster()
    string_course()
    pediments()
    cornice()
    vault()
    downpipe()
    conditioner()
    awning()
    waiting_bars()
    clothes_line()
    clothes_line(True)
    rack_taken_in()
    print("drafts in", OUT, len(os.listdir(OUT)))
