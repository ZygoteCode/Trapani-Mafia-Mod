#!/usr/bin/env python3
"""
Drives the Blockbench MCP (jasonjgardner/blockbench-mcp-plugin, the headless stdio server registered for this project) from a
script, so that dozens of models go through it in one run with the same tools one calls by hand: import of a Java block model
into a .bbmodel project, validation, contact sheets, export.

    python tools/blockbench_mcp.py strumenti                       the tools the server offers, with their arguments
    python tools/blockbench_mcp.py porta interni [name ...]        from the drafts of art/blockbench/bozze to projects and exports
    python tools/blockbench_mcp.py foglio interni out.png name ... a contact sheet of some projects

The server is found where the user's configuration has it (BLOCKBENCH_MCP overrides the path of its index.ts). Paths are relative
to art/blockbench, its workspace.
"""
import glob
import json
import os
import queue
import shutil
import subprocess
import sys
import threading
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import percorsi  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, "art", "blockbench")
SERVER = os.environ.get("BLOCKBENCH_MCP") or os.path.join(os.path.dirname(ROOT), "strumenti-esterni", "blockbench-mcp", "repo", "headless", "index.ts")


class Mcp:
    """A client of the server: one JSON message a line, each way."""

    def __init__(self):
        self.begun = time.time() - 1
        bun = shutil.which("bun")
        if not bun or not os.path.exists(SERVER):
            raise SystemExit("the Blockbench MCP server is not here: " + SERVER)
        self.process = subprocess.Popen([bun, "run", SERVER, "--root", ART, "--no-web-links"], stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)
        self.answers, self.number = queue.Queue(), 0
        threading.Thread(target=self.listen, daemon=True).start()
        self.ask("initialize", {"protocolVersion": "2025-03-26", "capabilities": {}, "clientInfo": {"name": "trapani-mafia-tools", "version": "1"}})
        self.send({"jsonrpc": "2.0", "method": "notifications/initialized"})

    def listen(self):
        for line in self.process.stdout:
            line = line.strip()
            if line:
                try:
                    self.answers.put(json.loads(line))
                except ValueError:
                    pass

    def send(self, message):
        self.process.stdin.write((json.dumps(message) + "\n").encode("utf-8"))
        self.process.stdin.flush()

    def ask(self, method, params, wait=120):
        self.number += 1
        self.send({"jsonrpc": "2.0", "id": self.number, "method": method, "params": params})
        while True:
            answer = self.answers.get(timeout=wait)
            if answer.get("id") == self.number:
                if "error" in answer:
                    raise RuntimeError(method + ": " + json.dumps(answer["error"])[:600])
                return answer["result"]

    def tool(self, name, /, **arguments):
        """Calls a tool: (its text, its pictures)."""
        result = self.ask("tools/call", {"name": name, "arguments": arguments})
        text = "\n".join(c.get("text", "") for c in result.get("content", []) if c.get("type") == "text")
        if result.get("isError"):
            raise RuntimeError(name + " " + json.dumps(arguments)[:200] + ": " + text[:800])
        return text, [c for c in result.get("content", []) if c.get("type") == "image"]

    def close(self):
        self.process.terminate()
        percorsi.pulisci(percorsi.recenti(self.begun))  # it writes in each project the folders of this computer


def tools(mcp, only):
    for t in mcp.ask("tools/list", {})["tools"]:
        if not only or any(o in t["name"] for o in only):
            print("==", t["name"], "\n  ", t.get("description", "")[:700].replace("\n", " "), "\n  ", json.dumps(t["inputSchema"].get("properties", {}))[:3000])


def names_of(folder, names, where):
    """The models asked for, or all those of a folder."""
    return names or sorted(os.path.splitext(os.path.basename(f))[0] for f in glob.glob(where))


def carry(mcp, folder, names):
    """Draft -> project -> checks -> export, model by model; what the checks find is said, what the server refuses stops the run."""
    drafts = os.path.join(ART, "bozze", "assets", "trapani_mafia", "models", "block", folder)
    names = names_of(folder, names, os.path.join(drafts, "*.json"))
    for name in names:
        project = folder + "/" + name + ".bbmodel"
        mcp.tool("bbmodel_import_java_block", model="bozze/assets/trapani_mafia/models/block/" + folder + "/" + name + ".json", output=project, resource_packs=["bozze"],
                 resolve_parents=False, overwrite=True)
        text, _ = mcp.tool("bbmodel_validate", file=project, gates=["outliner", "unlisted_nodes", "degenerate", "block_limits"])
        try:
            found = json.loads(text)
        except ValueError:
            found = {}
        bad = [v for v in found.get("violations", found.get("issues", []))] if isinstance(found, dict) else []
        if bad or found.get("ok") is False or found.get("passed") is False:
            print(name + ":", json.dumps(bad or found)[:400])
        # the cornice is a building material, the palms are trees, the rest is furniture: each has its own tool that brings it into the mod
        kind = "materiali" if name.startswith(("cornicione", "volta")) else folder if folder in ("palme", "colture") else "arredi"
        mcp.tool("bbmodel_export_java_block", file=project, output="export/block/" + kind + "/" + name + ".json", export_groups=False, export_pivots=False, overwrite=True)
    print("through the MCP:", len(names), "models into", folder)


def sheet(mcp, folder, out, names, view="three-quarter", size=300, columns=8):
    """One picture of each project on a single sheet, with its name under it."""
    import base64
    import io

    from PIL import Image, ImageDraw
    names = names_of(folder, names, os.path.join(ART, folder, "*.bbmodel"))
    rows = (len(names) + columns - 1) // columns
    paper = Image.new("RGB", (columns * size, rows * (size + 16)), (58, 60, 66))
    pen = ImageDraw.Draw(paper)
    for k, name in enumerate(names):
        _, pictures = mcp.tool("bbmodel_contact_sheet", file=folder + "/" + name + ".bbmodel", views=[view], size=size, lighting="studio")
        picture = Image.open(io.BytesIO(base64.b64decode(pictures[0]["data"]))).convert("RGBA").resize((size, size))
        x, y = k % columns * size, k // columns * (size + 16)
        paper.paste(picture, (x, y), picture)
        pen.text((x + 6, y + size + 1), name, fill=(235, 235, 230))
    paper.save(out)
    print(out, paper.size)


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    if len(sys.argv) < 2:
        raise SystemExit(__doc__)
    mcp = Mcp()
    try:
        if sys.argv[1] == "strumenti":
            tools(mcp, sys.argv[2:])
        elif sys.argv[1] == "porta":
            carry(mcp, sys.argv[2], sys.argv[3:])
        elif sys.argv[1] == "foglio":
            sheet(mcp, sys.argv[2], sys.argv[3], sys.argv[4:])
        else:
            raise SystemExit(__doc__)
    finally:
        mcp.close()
