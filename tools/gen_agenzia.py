#!/usr/bin/env python3
"""
The window of an estate agency (phase 21 [CI-37]): a glass case on the wall with nine photos of homes, their prices, one of them sold and never taken down.

    python tools/gen_agenzia.py                     draws the texture and writes the draft (.../block/agenzia)
    python tools/blockbench_mcp.py porta agenzia    takes it through the MCP: project, checks, export
"""
import os
import random
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_interni import ALL, R
from gen_paese import BOLD, SIDES, board, middle, scribble

N = "vetrina_annunci"
draft.SIZES.update({N: (128, 128)})
SKY = ("#9CC9E6", "#BFDDEB", "#F0C48C", "#A8D3EC", "#8FB9DC")
WALLS = ("#E9DEC4", "#D9A46A", "#E6C9A8", "#F2EDE0", "#C98E72", "#DCCB92")


def photo(d, x, y, rng, sold):
    w, h = 138, 96
    d.rectangle((x - 5, y - 5, x + w + 5, y + h + 45), fill="#FBF8F0")
    d.rectangle((x, y, x + w, y + h), fill=rng.choice(SKY))
    wall, left, top, right = rng.choice(WALLS), x + rng.randint(12, 34), y + rng.randint(18, 40), x + w - rng.randint(10, 32)
    d.rectangle((left, top, right, y + h), fill=wall)
    if rng.random() < 0.5:
        d.polygon([(left - 6, top), (right + 6, top), (right - 14, top - 16), (left + 14, top - 16)], fill="#A9502F")
    for k in range(3):
        cx = left + (right - left) * (k + 0.5) / 3
        for row in range(2):
            t = top + 9 + row * 34
            if row == 1 and k == 1:
                d.rectangle((cx - 9, t, cx + 9, y + h), fill="#4C3424")
            else:
                d.rectangle((cx - 7, t, cx + 7, t + 19), fill="#46606C")
                d.rectangle((cx - 12, t, cx - 8, t + 19), fill="#3E6B4E"), d.rectangle((cx + 8, t, cx + 12, t + 19), fill="#3E6B4E")
    d.rectangle((x, y + h - 6, x + w, y + h), fill="#8C8578")
    scribble(d, x + 2, y + h + 8, x + w - 52, "#5A5650", 9, rng.randint(1, 40))
    scribble(d, x + 2, y + h + 23, x + w - 70, "#8A867E", 8, rng.randint(1, 40))
    d.rectangle((x + w - 46, y + h + 8, x + w, y + h + 32), fill="#C2201F")
    scribble(d, x + w - 41, y + h + 13, x + w - 4, "#FFF6E8", 13, rng.randint(1, 40))
    if sold:
        d.line((x - 2, y + h - 12, x + w + 2, y + 12), fill="#C2201F", width=15)


def window(d):
    rng = random.Random(3712)
    d.rectangle((0, 0, 511, 511), fill="#23405C")
    d.rectangle((16, 58, 495, 495), fill="#DDE6E8")
    middle(d, (0, 4, 511, 56), "CASE  ·  VENDITE  ·  AFFITTI", BOLD, 30, "#FFFFFF")
    for r in range(3):
        for c in range(3):
            photo(d, 28 + c * 158, 66 + r * 145, rng, r == 1 and c == 2)


if __name__ == "__main__":
    board(N, window, 7780, 0.015, "#23405C", (128, 128))
    shutil.rmtree(os.path.join(PACK, "models", "block", "agenzia"), ignore_errors=True)
    draft.OUT = os.path.join(PACK, "models", "block", "agenzia")
    frame = R(N, 0, 0, 14, 3)
    p = Piece(N, N, ao=False)
    p.box("cassa", (0.2, 8, 14.2), (15.8, 25, 16), frame, SIDES + " up down", {"north": R(N, 0, 0, 128, 128)})
    p.box("bordo_alto", (0, 25, 13.8), (16, 25.8, 16), frame, SIDES + " up down")
    p.box("bordo_basso", (0, 7.2, 13.8), (16, 8, 16), frame, SIDES + " up down")
    p.box("faretto", (5, 25.8, 12.4), (11, 26.8, 14), frame, ALL)
    p.write()
