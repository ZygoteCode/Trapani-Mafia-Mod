#!/usr/bin/env python3
"""
A picture of some figures, dressed and with their things in their hands, without starting the game: on a plain floor, with the light of the
day. The figures are those of tools/figure_bb.py.

    python -P -E tools/preview_figure.py list.json out.png [width height]     the list: {"figures": [...], "eye": [x, y, z], "yaw": 0, "pitch": 5, "fov": 40}
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import figure_bb  # noqa: E402
from preview_strada import Scene  # noqa: E402

SUN = np.array((0.35, 0.85, -0.4)) / np.linalg.norm((0.35, 0.85, -0.4))


def picture(figures, eye, yaw=0.0, pitch=0.0, size=(1280, 720), fov=45, sky=(150, 170, 190), floor=(118, 112, 104), water=False, haze=30.0):
    """The figures seen from a point: yaw 0 looks south (towards +z), as in the game. With water the floor is the sea: it hides what is under it, and ripples; haze is how far it goes."""
    width, height = size
    f = height / 2 / math.tan(math.radians(fov) / 2)
    yaw, pitch = math.radians(yaw), math.radians(pitch)
    ahead = np.array([-math.sin(yaw) * math.cos(pitch), -math.sin(pitch), math.cos(yaw) * math.cos(pitch)])
    right = np.array([-math.cos(yaw), 0.0, -math.sin(yaw)])
    up = np.cross(right, ahead)
    eye = np.array(eye, np.float64)
    canvas = np.broadcast_to(np.array(sky, np.float32), (height, width, 3)).copy()
    depth, veils = np.full((height, width), np.inf, np.float32), []
    # the floor, darker where it is far, with the shadow of who stands on it
    u, v = (np.arange(width) + 0.5 - width / 2) / f, (height / 2 - np.arange(height) - 0.5) / f
    ray = ahead + u[None, :, None] * right + v[:, None, None] * up
    down = ray[..., 1] < -1e-4
    away = np.where(down, -eye[1] / np.where(down, ray[..., 1], -1), np.inf)
    ground = eye[[0, 2]] + ray[..., [0, 2]] * np.where(down, away, 0)[..., None]
    shade = np.ones((height, width))
    for spec in figures:
        x, _, z = spec["at"]
        if "shadow" in spec:  # of something long: half its width and half its length
            turn, (wide, long_) = math.radians(spec.get("yaw", 0)), spec["shadow"]
            dx, dz = ground[..., 0] - x, ground[..., 1] - z
            across, along = dx * math.cos(turn) + dz * math.sin(turn), dz * math.cos(turn) - dx * math.sin(turn)
            far = np.hypot(np.maximum(np.abs(across) - wide, 0), np.maximum(np.abs(along) - long_, 0))
        else:
            far = np.hypot(ground[..., 0] - x, ground[..., 1] - z)
        shade = np.minimum(shade, np.clip(0.62 + far * 0.9, 0, 1))
    mist = np.clip(away / haze, 0, 1)[..., None]
    if water:
        depth = np.where(down, away, np.inf).astype(np.float32)
        wave = np.sin(ground[..., 0] * 0.9 + np.sin(ground[..., 1] * 0.35) * 2) * np.sin(ground[..., 1] * 1.7 + np.sin(ground[..., 0] * 0.21) * 3)
        shade = shade * (1 + 0.09 * np.round(wave * 2) / 2 * np.clip(1 - away / (haze * 0.7), 0, 1))
    canvas = np.where(down[..., None], np.array(floor) * shade[..., None] * (1 - mist) + np.array(sky) * mist, canvas).astype(np.float32)
    for spec in figures:
        for c, uv, texture in figure_bb.faces(spec):
            n = np.cross(c[1] - c[0], c[2] - c[0]) if len(c) == 3 else np.cross(c[3] - c[0], c[1] - c[0])
            size_of = np.linalg.norm(n)
            p = c - eye
            if len(c) == 3 and np.dot(n, p[0]) > 0:
                n = -n  # the game draws both sides of what is made of free faces
            if size_of < 1e-12 or np.dot(n, p[0]) >= 0:
                continue
            n = n / size_of
            box = Scene.bounds(np.stack([p @ right, p @ up, p @ ahead], 1), f, width, height)
            if box is not None:
                light = np.full(3, 0.6 + 0.45 * max(0.0, float(n @ SUN)) + 0.06 * abs(n[0]))
                Scene.fill(canvas, depth, veils, box, p, n, uv, 0, texture, None, light, right, up, ahead, f, width, height, np.array(sky, np.float32), max(200, haze * 2.2))
    for near, (a, b, c0, e0), colour, alpha, where in sorted(veils, key=lambda v: -v[0]):  # the glass, from the farthest
        part = canvas[a:b, c0:e0]
        part += (colour - part) * (alpha * (where < depth[a:b, c0:e0] + 1e-3))[..., None]
    return Image.fromarray(np.clip(canvas, 0, 255).astype(np.uint8))


if __name__ == "__main__":
    if len(sys.argv) < 3:
        print(__doc__)
        sys.exit()
    with open(sys.argv[1], encoding="utf-8") as source:
        scene = json.load(source)
    wide = (int(sys.argv[3]), int(sys.argv[4])) if len(sys.argv) > 4 else (1280, 720)
    picture(scene["figures"], scene["eye"], scene.get("yaw", 0), scene.get("pitch", 0), wide, scene.get("fov", 45)).save(sys.argv[2])
    print(sys.argv[2])
