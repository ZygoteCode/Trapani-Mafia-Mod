#!/usr/bin/env python3
"""
Takes the folders of this computer out of the projects of Blockbench: its server writes in each of them the whole path of every picture, with the name of who works here, and the repository is public. What the
projects need is in them already (the pictures themselves, and their relative paths). blockbench_mcp.py calls it when it has finished; PercorsiTest looks at what is left.

    python tools/percorsi.py            all the projects
"""
import glob
import os
import re
import sys

ART = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "art", "blockbench")
WHOLE = re.compile(r'("path":\s*)"(?:[A-Za-z]:[\\/]|/)[^"]*"')


def pulisci(files):
    done = 0
    for path in files:
        with open(path, encoding="utf-8", newline="") as f:
            text = f.read()
        clean = WHOLE.sub(r'\1""', text)
        if clean != text:
            with open(path, "w", encoding="utf-8", newline="") as f:
                f.write(clean)
            done += 1
    return done


def recenti(since):
    """The projects written after a moment."""
    return [p for p in glob.glob(os.path.join(ART, "**", "*.bbmodel"), recursive=True) if os.path.getmtime(p) >= since]


if __name__ == "__main__":
    print(pulisci(sys.argv[1:] or glob.glob(os.path.join(ART, "**", "*.bbmodel"), recursive=True)), "projects cleaned")
