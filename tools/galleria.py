#!/usr/bin/env python3
"""
The proof sheet of the models (phase 15 [NC2-27, NC3-228]): one row for each piece, so that a family is judged at a glance and with the same light: at three quarters, from behind, all black (what is it?),
and as large as one sees it from two, from eight and from twenty-five blocks, with a person beside it.

    python -X utf8 tools/galleria.py out.png canestro nassa pallone_tondo      the names, or folder/name, of projects of Blockbench
    python -X utf8 tools/galleria.py out.png --prima HEAD utilitaria            and beside each the one of a commit, to see what has changed

The renders are those of the MCP of Blockbench; nothing is opened on the screen.
"""
import base64
import glob
import io
import json
import math
import os
import subprocess
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_mcp import ART, ROOT, Mcp  # noqa: E402

CELL, FAR = 230, (2, 8, 25)
BACK, INK = (92, 98, 104), (232, 236, 240)
PX = 1080 / (2 * math.tan(math.radians(35)))  # how many pixels a metre takes at a metre, with the view of the game on a screen of 1080 lines
ORDER = ("facce", "basket", "mezzi", "trampolieri", "statue", "portali")  # where there are two of a name, the one of free faces


def progetto(name):
    if "/" in name:
        return name
    found = [os.path.relpath(p, ART).replace("\\", "/")[:-8] for p in glob.glob(os.path.join(ART, "*", name + ".bbmodel"))]
    if not found:
        raise SystemExit("no project named " + name)
    return sorted(found, key=lambda p: ORDER.index(p.split("/")[0]) if p.split("/")[0] in ORDER else 9)[0]


def vista(mcp, project, view, size=460, ortho=True, light="outdoor"):
    _, content = mcp.tool("bbmodel_render", file=project + ".bbmodel", view=view, width=size, height=size, orthographic=ortho, transparent=True, lighting=light)
    for part in content:
        if part.get("type") == "image":
            img = Image.open(io.BytesIO(base64.b64decode(part["data"]))).convert("RGBA")
            return img.crop(img.getbbox() or (0, 0, 1, 1))
    raise SystemExit("no picture of " + project)


def alto(project):
    """How high a project is, in metres."""
    with open(os.path.join(ART, project + ".bbmodel"), encoding="utf-8") as f:
        m = json.load(f)
    ys = []
    for e in m.get("elements", []):
        if "vertices" in e:
            ys += [v[1] + e.get("origin", [0, 0, 0])[1] for v in e["vertices"].values()]
        elif "from" in e:
            ys += [e["from"][1], e["to"][1]]
    return max(0.05, (max(ys) - min(ys)) / 16)


def dentro(img, w, h):
    k = min(w / img.width, h / img.height)
    return img.resize((max(1, round(img.width * k)), max(1, round(img.height * k))), Image.LANCZOS)


def riga(mcp, name, person, before=None):
    project = progetto(name)
    three, behind, front = vista(mcp, project, "three-quarter", ortho=False), vista(mcp, project, "back", light="flat"), vista(mcp, project, "front", light="flat")  # without the shadow on the ground: it would be measured with the piece
    cells = [dentro(three, CELL - 20, CELL - 30), dentro(behind, CELL - 20, CELL - 30)]
    black = Image.new("RGBA", cells[0].size, (0, 0, 0, 0))
    black.paste((12, 12, 14, 255), (0, 0), cells[0].getchannel("A"))
    cells.append(black)
    high = alto(project)
    for blocks in FAR:
        scale = PX / blocks
        thing = front.resize((max(1, round(front.width / front.height * high * scale)), max(1, round(high * scale))), Image.LANCZOS)
        man = person.resize((max(1, round(person.width / person.height * 1.8 * scale)), max(1, round(1.8 * scale))), Image.LANCZOS)
        both = Image.new("RGBA", (thing.width + man.width + max(4, round(0.3 * scale)), max(thing.height, man.height)), (0, 0, 0, 0))
        both.alpha_composite(thing, (0, both.height - thing.height))
        both.alpha_composite(man, (both.width - man.width, both.height - man.height))
        if both.width > CELL - 10 or both.height > CELL - 24:  # nearer than the cell can show: the lower part of its middle, as large as it is
            left = max(0, min(both.width - (CELL - 10), (thing.width - (CELL - 10)) // 2))
            both = both.crop((left, max(0, both.height - (CELL - 24)), min(both.width, left + CELL - 10), both.height))
        cells.append(both)
    if before:
        old = "bozze/prima_" + os.path.basename(project)
        shown = subprocess.run(["git", "show", "%s:art/blockbench/%s.bbmodel" % (before, project)], cwd=ROOT, capture_output=True)
        if shown.returncode == 0:
            path = os.path.join(ART, old + ".bbmodel")
            with open(path, "wb") as f:
                f.write(shown.stdout)
            try:
                cells.append(dentro(vista(mcp, old, "three-quarter", ortho=False), CELL - 20, CELL - 30))
            finally:
                os.remove(path)
        else:
            cells.append(Image.new("RGBA", (1, 1), (0, 0, 0, 0)))
    return "%s, %.2f m" % (project, high), cells


def main(argv):
    out, before, names = argv[0], None, argv[1:]
    if "--prima" in names:
        k = names.index("--prima")
        before, names = names[k + 1], names[:k] + names[k + 2:]
    mcp = Mcp()
    try:
        person = vista(mcp, "personaggi/cittadino", "front", light="flat")
        rows = [riga(mcp, n, person, before) for n in names]
    finally:
        mcp.close()
    heads = ["tre quarti", "dietro", "tutto nero", "a 2 blocchi", "a 8 blocchi", "a 25 blocchi"] + (["prima"] if before else [])
    pic = Image.new("RGB", (CELL * len(heads), 20 + (CELL + 4) * len(rows)), BACK)
    d = ImageDraw.Draw(pic)
    font = ImageFont.load_default()
    for k, h in enumerate(heads):
        d.text((k * CELL + 8, 4), h, INK, font)
    for r, (title, cells) in enumerate(rows):
        y = 20 + r * (CELL + 4)
        d.rectangle((0, y, pic.width, y + CELL), (112, 118, 124) if r % 2 else (100, 106, 112))
        for k, c in enumerate(cells):
            pic.paste(c, (k * CELL + (CELL - c.width) // 2, y + CELL - 16 - c.height), c)
        d.text((8, y + CELL - 13), title, INK, font)
    pic.save(out)
    print(out, pic.size)


if __name__ == "__main__":
    main(sys.argv[1:])
