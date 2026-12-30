"""Every drawing of a block has sides that sixteen divides. One that has not takes the small copies for the distance (mipmaps) away from all the others: the game says so once, in its log, and
every wall of the city shimmers from afar. This looks for them, adds clear rows and columns up to the next sixteen and moves what the models and the Blockbench projects take from them.

    python tools/sedici.py [fai]      without «fai» it only says which they are; to be run after a generator that draws a new one (FileDelGiocoTest finds them too)
"""
import base64
import glob
import io
import json
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def strani():
    out = []
    for p in glob.glob(os.path.join(ROOT, "src/**/assets/trapani_mafia/textures/block/**/*.png"), recursive=True):
        w, h = Image.open(p).size
        if (w % 16 or h % 16) and not os.path.exists(p + ".mcmeta"):
            out.append((p, w, h))
    return out


def dump(path, model, like):
    """Written as it was: with the same indentation."""
    lines = like.split("\n", 2)
    indent = len(lines[1]) - len(lines[1].lstrip()) if len(lines) > 1 else None
    tab = len(lines) > 1 and lines[1].startswith("\t")
    text = json.dumps(model, ensure_ascii=False, indent="\t" if tab else indent, separators=None if indent else (",", ":"))
    open(path, "w", encoding="utf-8", newline="\n").write(text + ("\n" if like.endswith("\n") else ""))


def piega(uv, fx, fy):
    return [round(uv[0] * fx, 5), round(uv[1] * fy, 5), round(uv[2] * fx, 5), round(uv[3] * fy, 5)]


def allarga(path, w, h):
    big = -(-w // 16) * 16, -(-h // 16) * 16
    img = Image.open(path).convert("RGBA")
    if big[0] % w == 0 and big[1] % h == 0 and big[0] // w == big[1] // h:  # a small square one: its points twice as large, nothing else changes
        out, fx, fy = img.resize(big, Image.NEAREST), 1, 1
    else:
        out, fx, fy = Image.new("RGBA", big, (0, 0, 0, 0)), w / big[0], h / big[1]
        out.paste(img, (0, 0))
    out.save(path)
    name = os.path.basename(path)[:-4]
    ref = "trapani_mafia:" + path.replace("\\", "/").split("/textures/")[1][:-4]
    models = projects = 0
    for p in glob.glob(os.path.join(ROOT, "src/**/assets/trapani_mafia/models/**/*.json"), recursive=True):
        text = open(p, encoding="utf-8").read()
        if '"%s"' % ref not in text or fx == fy == 1:
            continue
        m = json.loads(text)
        keys = {"#" + k for k, v in m["textures"].items() if v == ref}
        for e in m.get("elements", []):
            for f in e["faces"].values():
                if f["texture"] in keys:
                    f["uv"] = piega(f.get("uv", [0, 0, 16, 16]), fx, fy)
        dump(p, m, text)
        models += 1
    for p in glob.glob(os.path.join(ROOT, "art/**/*.bbmodel"), recursive=True):
        text = open(p, encoding="utf-8").read()
        if '"%s' % name not in text:
            continue
        m = json.loads(text)
        ids = [k for k, t in enumerate(m.get("textures", [])) if t["name"] in (name, name + ".png")]
        if not ids:
            continue
        for k in ids:
            png = io.BytesIO()
            out.save(png, "PNG")
            m["textures"][k] |= {"source": "data:image/png;base64," + base64.b64encode(png.getvalue()).decode(), "width": big[0], "height": big[1]}
        for e in m["elements"]:
            for f in e.get("faces", {}).values():
                if f.get("texture") in ids:
                    f["uv"] = piega(f["uv"], fx, fy)
        dump(p, m, text)
        projects += 1
    return big, models, projects


if __name__ == "__main__":
    for path, w, h in strani():
        what = os.path.relpath(path, ROOT).replace("\\", "/").split("/textures/")[1]
        print(what, (w, h), "->", *(allarga(path, w, h) if sys.argv[1:] == ["fai"] else ("da allargare",)))
