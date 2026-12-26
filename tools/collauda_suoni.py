#!/usr/bin/env python3
"""
Looks at sounds instead of listening to them (phase 29 [AR-6]): for each file that is named, or for all those of a feature, how long it is, how high it goes, and a picture of its pitches over time.

    python -X utf8 tools/collauda_suoni.py out.png armi            every sound of a feature
    python -X utf8 tools/collauda_suoni.py out.png armi/colpo_tiro_1 forze/colpo_scuola

What the build checks is the same (SuoniArmiTest): none is too long, none touches the ceiling, none is silent.
"""
import glob
import os
import subprocess
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RATE = 44100


def heard(path):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", path, "-f", "s16le", "-ac", "1", "-ar", str(RATE), "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, "<i2").astype(np.float64) / 32768


def picture(x, w=300, h=120):
    size = 1024
    step = max(1, (len(x) - size) // w) if len(x) > size else 1
    x = np.pad(x, (0, max(0, size + step * w - len(x))))
    cols = [np.abs(np.fft.rfft(x[k * step:k * step + size] * np.hanning(size))) for k in range(w)]
    m = np.log10(np.array(cols).T + 1e-4)
    f = np.geomspace(50, 16000, h)[::-1]
    rows = np.clip((f / (RATE / size)).astype(int), 0, m.shape[0] - 1)
    v = np.clip((m[rows] + 2.4) / 4.2, 0, 1)
    rgb = np.stack([np.clip(v * 2.2, 0, 1) * 250, np.clip(v * 1.6 - 0.35, 0, 1) * 220, np.clip(0.35 + v * 0.4 - v * v * 0.6, 0, 1) * 180], -1)
    return Image.fromarray(rgb.astype(np.uint8))


def main():
    out, *names = sys.argv[1:]
    files = []
    for n in names:
        found = glob.glob(os.path.join(ROOT, "src", "features", "*", "client", "resources", "assets", "trapani_mafia", "sounds", *(n.split("/") if "/" in n else (n, "*")))) if "/" not in n else glob.glob(os.path.join(ROOT, "src", "features", "*", "client", "resources", "assets", "trapani_mafia", "sounds", *n.split("/")) + ".ogg")
        files += sorted(found)
    cols = 4
    sheet = Image.new("RGB", (cols * 316 + 16, -(-len(files) // cols) * 160 + 16), (24, 28, 34))
    pen, font = ImageDraw.Draw(sheet), ImageFont.truetype("C:/Windows/Fonts/arial.ttf", 13)
    for k, path in enumerate(files):
        x = heard(path)
        name = os.path.basename(path)[:-4]
        at = (16 + k % cols * 316, 16 + k // cols * 160)
        sheet.paste(picture(x), (at[0], at[1] + 18))
        line = "%s  %.2f s  picco %.2f" % (name, len(x) / RATE, np.max(np.abs(x)))
        pen.text(at, line, font=font, fill="#D9E2EC")
        print(line)
    sheet.save(out)
    print(out)


if __name__ == "__main__":
    main()
