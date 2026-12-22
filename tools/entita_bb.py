"""
Entities made through the Blockbench MCP: bones, boxes and clips become a project of art/blockbench, the server exports the geometry, and
geometry and clips are written as one Java class for the mod, so the projects and the game never differ. Used by tools/gen_fauna.py,
tools/gen_capi.py and tools/gen_cittadino.py.

A figure is a dictionary:
    size    the texture, (w, h)
    bones   name: (parent or None, pivot[, turn in degrees])
    boxes   (bone, name, from, size, uv[, swell]); a name ending in _left has its texture mirrored
    clips   name: (length in seconds, {bone or bone/channel: [(time, (x, y, z)), ...]}[, anything else]); the channel is rotation when it
            is not said, or position, or scale; the values are in the signs of Blockbench
    once    the names of the clips that are played once (none when it is not there)

The figures face north (-z), feet at 0, their right side at +x: sixteen pixels to the block unless the renderer says otherwise.
"""
import base64
import io
import os
import random
import re

from PIL import Image

from blockbench_mcp import ART


def hexc(h):
    h = h.lstrip("#")
    return tuple(int(h[k:k + 2], 16) for k in (0, 2, 4))


def shade(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c[:3])


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


NOTHING, WHOLE = (0.001,) * 3, (1, 1, 1)  # the size of a bone that is not there, and of one that is


# ---------------------------------------------------------------- painters: paint(side, i, j, w, h) gives a colour, None where there is nothing

def tones(**colours):
    """The colours of a picture made of letters."""
    return {k: hexc(v) if isinstance(v, str) else v for k, v in colours.items()}


def plain(colour, up=1.06, down=0.8, back=0.96):
    c = hexc(colour) if isinstance(colour, str) else colour
    return lambda side, i, j, w, h: shade(c, {"up": up, "down": down, "back": back}.get(side, 1.0))


def drawn(palette, every=None, **faces):
    """The faces that have a picture made of letters, a string a row; every is the colour of the others, nothing when it is not said."""
    colours, rest = tones(**palette), hexc(every) if isinstance(every, str) else every
    return lambda side, i, j, w, h: colours.get(faces[side][j][i]) if side in faces else rest


# ---------------------------------------------------------------- keys of the clips

def pose(base, **changes):
    """The keys of a clip: those of the pose one starts from, with some bones that do something else; bone__scale is bone/scale."""
    out = {k: [(0, v)] if isinstance(v, tuple) else list(v) for k, v in base.items()}
    for k, v in changes.items():
        out[k.replace("__", "/")] = [(0, v)] if isinstance(v, tuple) else list(v)
    return out


def wave(length, step, low, high):
    """Keys that go from low to high and back, one every step seconds, and end where they began."""
    n = round(length / step)
    n -= n % 2
    return [(round(length * k / n, 3), high if k % 2 else low) for k in range(n + 1)]


def walk(length, leg, roll=0.0, bob=0.0, twist=0.0, arm=0.0, arms=("right_arm", "left_arm"), more=None):
    """Two steps, as turns to add to whatever the figure is doing."""
    half, quarter = length / 2, length / 4
    out = {"right_leg": [(0, (leg, 0, 0)), (half, (-leg, 0, 0)), (length, (leg, 0, 0))], "left_leg": [(0, (-leg, 0, 0)), (half, (leg, 0, 0)), (length, (-leg, 0, 0))],
           "body": [(0, (0, twist, 0)), (quarter, (0, 0, roll)), (half, (0, -twist, 0)), (half + quarter, (0, 0, -roll)), (length, (0, twist, 0))],
           "body/position": [(0, (0, 0, 0)), (quarter, (0, bob, 0)), (half, (0, 0, 0)), (half + quarter, (0, bob, 0)), (length, (0, 0, 0))]}
    for a in arms:
        s = -arm if a == "right_arm" else arm
        out[a] = [(0, (s, 0, 0)), (half, (-s, 0, 0)), (length, (s, 0, 0))]
    out.update(more or {})
    return out


class Skin:
    """
    The texture of a figure, painted face by face on the box layout of the game. Of the faces "right" and "left", i runs along the body,
    from behind to the front; of "up" and "down", i = 0 is the right end (the outer end of a wing, on both sides, the left ones being
    mirrored) and the last j is the front; of "front", i = 0 is the figure's right, that is the left of whoever looks at it.
    """

    def __init__(self, seed, w, h, grain=0.03):
        self.img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.rng = random.Random(seed)
        self.grain = grain

    def box(self, at, size, paint):
        """paint(side, i, j, w, h) gives the colour of the pixel i, j of a side, None where there is nothing; a fourth number is how much it covers (glass)."""
        (u, v), (w, h, d) = at, size
        for side, x, y, sw, sh in (("up", u + d, v, w, d), ("down", u + d + w, v, w, d), ("right", u, v + d, d, h), ("front", u + d, v + d, w, h), ("left", u + d + w, v + d, d, h),
                                   ("back", u + 2 * d + w, v + d, w, h)):
            for j in range(sh):
                for i in range(sw):
                    c = paint(side, sw - 1 - i if side == "left" else i, j, sw, sh)
                    if c is not None:
                        self.img.putpixel((x + i, y + j), shade(c, 1 + self.rng.uniform(-self.grain, self.grain)) + (c[3] if len(c) > 3 else 255,))


class Figure:
    """A figure put together box by box, each painted where it is made: the sheet finds the room for them by itself."""

    def __init__(self, seed, w, h, grain=0.03):
        self.skin, self.size = Skin(seed, w, h, grain), (w, h)
        self.bones, self.boxes, self.clips = {}, [], {}
        self.hidden = []
        self.shelves = []  # (top, height, how far it is full)
        self.where = {}

    def bone(self, name, pivot, parent=None, turn=None):
        self.bones[name] = (parent, pivot) if turn is None else (parent, pivot, turn)
        return name

    def room(self, w, h):
        """The first shelf where a piece of w x h fits without wasting much, or a new one."""
        for k, (top, high, full) in enumerate(self.shelves):
            if h <= high and full + w <= self.size[0] and (high - h) <= max(2, high // 3):
                self.shelves[k] = (top, high, full + w)
                return full, top
        top = sum(s[1] for s in self.shelves)
        if top + h > self.size[1] or w > self.size[0]:
            raise ValueError("the sheet is full: %d x %d more" % (w, h))
        self.shelves.append((top, h, w))
        return 0, top

    def box(self, bone, name, at, size, paint=None, swell=0, like=None):
        """A box of a bone: at is its lower corner of the left back... that is the least x, y and z; like gives it the texture of another."""
        if like:
            uv = self.where[like]
        else:
            w, h, d = size
            uv = self.room(2 * (w + d), h + d)
            self.skin.box(uv, size, paint if callable(paint) else (lambda side, i, j, sw, sh: paint))
        self.where[name] = uv
        self.boxes.append((bone, name, at, size, uv, swell))

    def pair(self, bone, name, at, size, paint, swell=0):
        """A box on the right side and its mirror on the left one, of the bones right_... and left_..."""
        (x, y, z), w = at, size[0]
        self.box("right_" + bone if "right_" + bone in self.bones else bone, name + "_right", at, size, paint, swell)
        self.box("left_" + bone if "left_" + bone in self.bones else bone, name + "_left", (-x - w, y, z), size, None, swell, like=name + "_right")

    def clip(self, name, length, keys, adds=False):
        """A clip; one that does not only add to the others hides what is hidden as a rule, when it does not show it itself."""
        if not adds:
            for bone in self.hidden:
                keys.setdefault(bone + "/scale", [(0, (0.001,) * 3)])
        self.clips[name] = (length, keys)

    def dictionary(self):
        return {"size": self.size, "bones": self.bones, "boxes": self.boxes, "clips": self.clips}


def png(image):
    out = io.BytesIO()
    image.save(out, "PNG")
    return "data:image/png;base64," + base64.b64encode(out.getvalue()).decode()


def channel(name):
    """(bone, channel) of a key of a clip."""
    bone, _, what = name.partition("/")
    return bone, what or "rotation"


def build(mcp, folder, name, figure, skins, model, extra=None):
    """
    The project of a figure: its bones in order, its boxes, its textures (name, picture), its clips. extra(clip) gives more operations for a
    clip. Gives back the geometry that the server exports, as the body of createBodyLayer.
    """
    file, (tw, th) = folder + "/" + name + ".bbmodel", figure["size"]
    os.makedirs(os.path.join(ART, folder), exist_ok=True)
    mcp.tool("bbmodel_create", file=file, format="modded_entity", name=name, box_uv=True, resolution={"width": tw, "height": th}, overwrite=True)
    ops = [{"op": "add_texture", "name": n + ".png", "source": png(s), "width": tw, "height": th} for n, s in skins]
    for bone, (parent, pivot, *turn) in figure["bones"].items():
        ops.append({"op": "add_group", "name": bone, "origin": list(pivot), "rotation": list(turn[0]) if turn else [0, 0, 0], **({"parent": parent} if parent else {})})
    for bone, box, at, size, uv, *swell in figure["boxes"]:
        ops.append({"op": "add_cube", "name": box, "from": list(at), "to": [a + s for a, s in zip(at, size)], "parent": bone, "uv_offset": list(uv), "mirror_uv": box.endswith("_left"),
                    "texture": skins[0][0] + ".png", **({"inflate": swell[0]} if swell and swell[0] else {})})
    for clip, (length, bones, *_) in figure["clips"].items():
        ops.append({"op": "add_animation", "name": clip, "length": length, "loop": "once" if clip in figure.get("once", ()) else "loop"})
        for key, keys in bones.items():
            bone, what = channel(key)
            for time, value in keys:
                ops.append({"op": "set_keyframe", "animation": clip, "bone": bone, "channel": what, "time": time, "value": [round(v, 3) for v in value],
                            "interpolation": "catmullrom" if len(keys) > 2 and what == "rotation" else "linear"})
        ops += extra(clip) if extra else []
    for k in range(0, len(ops), 400):
        mcp.tool("bbmodel_edit", file=file, operations=ops[k:k + 400])
    text, _ = mcp.tool("bbmodel_validate", file=file, gates=["outliner", "unlisted_nodes", "degenerate", "mirror"], mirror_x=0)
    found = re.search(r'"errors": (\d+),\s*"warnings": (\d+)', text)
    print(name, "checks: errors %s, warnings %s" % found.groups())
    mcp.tool("bbmodel_export_modded_entity", file=file, model_name=model, output="export/entity/" + model + ".java", overwrite=True)
    return exported(model)


def exported(model):
    """The geometry of a figure as the server exported it last: for who makes again only some of a family."""
    with open(os.path.join(ART, "export", "entity", model + ".java"), encoding="utf-8") as f:
        return re.search(r"createBodyLayer\(\) \{\n(.*?)\n\t\}", f.read(), re.S).group(1)


# ---------------------------------------------------------------- what the mod reads

def geometry(name, code):
    """The body of createBodyLayer as the server exports it, in the code style of the mod."""
    code = code.replace("MeshDefinition meshdefinition = new MeshDefinition();", "MeshDefinition mesh = new MeshDefinition();").replace("PartDefinition partdefinition = meshdefinition.getRoot();", "PartDefinition root = mesh.getRoot();")
    code = code.replace("partdefinition.", "root.").replace("meshdefinition", "mesh")
    code = code.replace(", new CubeDeformation(0.0F)", "").replace("\n\t\t.texOffs", "\n\t\t\t\t.texOffs")
    code = re.sub(r"(-?\d+)\.0F", r"\1f", code)
    code = re.sub(r"(\d)F\b", r"\1f", code)
    code = re.sub(r"\b(\w+?)_(\w)(\w*)(?= = |\.addOr)", lambda m: m.group(1) + m.group(2).upper() + m.group(3), code)
    used = set(re.findall(r"(\w+)\.addOrReplaceChild", code))
    code = re.sub(r"PartDefinition (\w+) = (?!mesh)", lambda m: m.group(0) if m.group(1) in used else "", code)
    lines = [line for line in code.split("\n") if line.strip()]
    return "\tpublic static LayerDefinition %s() {\n%s\n\t}\n" % (name, "\n".join(lines))


def number(v):
    return ("%g" % round(v, 3)) + "f"


def clips(name, figure):
    """The clips, in the signs of the game: there the turns about x and y go the other way round than in Blockbench, and so does x."""
    out = []
    for clip, (length, bones, *_) in figure["clips"].items():
        parts = []
        for key, keys in bones.items():
            bone, what = channel(key)
            if what == "rotation":
                curve = len(keys) > 2
                parts.append("\t\t\t.addAnimation(\"%s\", turn(%s, %s))" % (bone, "true" if curve else "false", ", ".join("key(%s, %s, %s, %s)" % tuple(number(v + 0.0) for v in (t, -x, -y, z)) for t, (x, y, z) in keys)))
            else:
                sign = -1 if what == "position" else 1
                parts.append("\t\t\t.addAnimation(\"%s\", %s(%s))" % (bone, "shift" if what == "position" else "size", ", ".join("new float[] {%s, %s, %s, %s}" % tuple(number(v + 0.0) for v in (t, sign * x, y, z)) for t, (x, y, z) in keys)))
        out.append("\tpublic static final AnimationDefinition %s_%s = AnimationDefinition.Builder.withLength(%s)%s\n%s.build();" % (name, clip.upper(), number(length), "" if clip in figure.get("once", ()) else ".looping()", "\n".join(parts)))
    return "\n".join(out) + "\n"


TURN = '''	private static Keyframe key(float time, float x, float y, float z) {
		return new Keyframe(time, KeyframeAnimations.degreeVec(x, y, z), AnimationChannel.Interpolations.LINEAR);
	}

	/** The turns of a bone in a clip, along a curve or held. */
	private static AnimationChannel turn(boolean curve, Keyframe... keys) {
		if (curve) {
			for (int k = 0; k < keys.length; k++) {
				keys[k] = new Keyframe(keys[k].timestamp(), keys[k].postTarget(), AnimationChannel.Interpolations.CATMULLROM);
			}
		}
		return new AnimationChannel(AnimationChannel.Targets.ROTATION, keys);
	}

'''
SHIFT = '''	/** The way a bone goes in a clip: time, x, y, z, in pixels. */
	private static AnimationChannel shift(float[]... keys) {
		Keyframe[] out = new Keyframe[keys.length];
		for (int k = 0; k < keys.length; k++) {
			out[k] = new Keyframe(keys[k][0], KeyframeAnimations.posVec(keys[k][1], keys[k][2], keys[k][3]), AnimationChannel.Interpolations.LINEAR);
		}
		return new AnimationChannel(AnimationChannel.Targets.POSITION, out);
	}

'''
SIZE = '''	/** How large a bone is in a clip, next to nothing when it is not there: time, x, y, z. */
	private static AnimationChannel size(float[]... keys) {
		Keyframe[] out = new Keyframe[keys.length];
		for (int k = 0; k < keys.length; k++) {
			out[k] = new Keyframe(keys[k][0], KeyframeAnimations.scaleVec(keys[k][1], keys[k][2], keys[k][3]), AnimationChannel.Interpolations.LINEAR);
		}
		return new AnimationChannel(AnimationChannel.Targets.SCALE, out);
	}

'''


def java(package, name, doc, body, layers=True):
    """A Java class with geometry and clips, its imports and the helpers it needs."""
    imports = ["animation.AnimationChannel", "animation.AnimationDefinition", "animation.Keyframe", "animation.KeyframeAnimations"]
    if layers:
        imports += ["model.geom.PartPose"] + (["model.geom.builders.CubeDeformation"] if "CubeDeformation" in body else []) + ["model.geom.builders.CubeListBuilder", "model.geom.builders.LayerDefinition",
                                                                                                                         "model.geom.builders.MeshDefinition", "model.geom.builders.PartDefinition"]
    doc = "\n".join(" * " + line for line in doc.strip().split("\n"))
    return ("package %s;\n\n%s\n\n/**\n%s\n */\npublic final class %s {\n\tprivate %s() {\n\t}\n\n" % (package, "\n".join("import net.minecraft.client.%s;" % i for i in imports), doc, name, name)
            + TURN + (SHIFT if "shift(" in body else "") + (SIZE if "size(" in body else "") + body + "}\n")


def shape(package, name, doc, body):
    """A Java class with geometry alone."""
    imports = ["PartPose"] + (["builders.CubeDeformation"] if "CubeDeformation" in body else []) + ["builders.CubeListBuilder", "builders.LayerDefinition", "builders.MeshDefinition", "builders.PartDefinition"]
    doc = "\n".join(" * " + line for line in doc.strip().split("\n"))
    return "package %s;\n\n%s\n\n/**\n%s\n */\npublic final class %s {\n\tprivate %s() {\n\t}\n\n%s}\n" % (package, "\n".join("import net.minecraft.client.model.geom.%s;" % i for i in imports), doc, name, name, body)


def sheet(mcp, out, shots, size=420, cols=5, paper=(58, 60, 66)):
    """A sheet of pictures of the projects: (file, clip, time, view[, the box the camera looks at])."""
    rows = (len(shots) + cols - 1) // cols
    page = Image.new("RGB", (size * cols, size * rows), paper)
    for k, (file, clip, time, view) in enumerate(shots):
        _, pictures = mcp.tool("bbmodel_contact_sheet", file=file + ".bbmodel", views=[view], size=size, lighting="outdoor", **({"clip": clip, "time": time} if clip else {}))
        picture = Image.open(io.BytesIO(base64.b64decode(pictures[0]["data"]))).convert("RGBA").resize((size, size))
        page.paste(picture, (k % cols * size, k // cols * size), picture)
    page.save(out)
    print(out)
