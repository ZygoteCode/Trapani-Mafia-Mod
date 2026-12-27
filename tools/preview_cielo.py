"""The show from the sea as one sees it from the walls (phase 31 [CB-41]): the shots are those of the game (build/anteprime/spettacolo.json, written by SilvestroNotteTest), the sparks fly as its particles do.

    python tools/preview_cielo.py out.png tick[,tick...]     several moments are put side by side, two in a row
    python tools/preview_cielo.py out.png tick su=street.png da=355,68.8,-117 yaw=180 pitch=-6 fov=54
                                                             over the sky of a picture of tools/preview_strada.py taken from there
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
W, H = 960, 540
BARGE = (200.5, 63.0, -489.5)  # silvestro/Barca


class Camera:
    """Where one looks from: the point, the yaw of the game (0 south, 90 west, 180 north), how many degrees down, the height of the view."""

    def __init__(self, at, yaw, pitch, fov):
        self.at, self.fov = at, fov
        y, p = math.radians(yaw), math.radians(pitch)
        self.ahead, self.right, self.c, self.s = (-math.sin(y), math.cos(y)), (-math.cos(y), -math.sin(y)), math.cos(p), math.sin(p)

    def seen(self, p):
        """From blocks round the barge to the picture."""
        x, y, z = p[..., 0] + BARGE[0] - self.at[0], p[..., 1] + BARGE[1] - self.at[1], p[..., 2] + BARGE[2] - self.at[2]
        far, side = x * self.ahead[0] + z * self.ahead[1], x * self.right[0] + z * self.right[1]
        depth, up = np.maximum(1e-3, far * self.c - y * self.s), y * self.c + far * self.s
        focal = H / 2 / math.tan(math.radians(self.fov) / 2)
        return W / 2 + focal * side / depth, H / 2 - focal * up / depth


CAMERA = Camera((200.5, 66.0, -299.5), 180, -13.5, 45)
UP = 26  # how long one climbs
RNG = np.random.default_rng(31)


def rgb(c):
    return np.array([(c >> 16 & 255) / 255, (c >> 8 & 255) / 255, (c & 255) / 255]) ** 1.6


def seen(p):
    return CAMERA.seen(p)


def ball(rng, many):
    k = np.arange(many)
    h = 1 - 2 * (k + 0.5) / max(1, many)
    a, w = k * 2.399963 + rng.random(many) * 0.2, np.sqrt(np.maximum(0, 1 - h * h))
    return np.stack([np.cos(a) * w, h, np.sin(a) * w], 1)


def sparks(t, rng):
    """The groups of sparks of a flower, as Fiori opens it: (velocities, life, gravity, drag, first colour, last colour, trail)."""
    wide, first, second, shape = t["largo"], t["colore"], t["altro"], t["forma"]
    v, thick = wide / 10, min(15, wide)
    if shape == "SFERA":
        return [(ball(rng, int(14 + thick * 14)) * v, 40, 0.13, 0.91, first, second, 2)]
    if shape == "DOPPIA":
        return [(ball(rng, int(12 + thick * 12)) * v, 42, 0.13, 0.91, first, first, 2), (ball(rng, int(8 + thick * 6)) * v * 0.5, 46, 0.13, 0.91, second, second, 1)]
    if shape == "CRISANTEMO":
        return [(ball(rng, int(8 + thick * 7)) * v, 43, 0.12, 0.915, first, second, 7)]
    if shape == "CREPITA":
        n = int(14 + thick * 11)
        return [(ball(rng, n) * v * (0.8 + rng.random((n, 1)) * 0.25), 38, 0.14, 0.91, first, 0xFFFFFF, 0)]
    if shape == "ANELLO":
        a, b, n = rng.random() * math.pi, (rng.random() - 0.5) * 1.4, int(14 + thick * 6)
        k = np.arange(n) * math.tau / n
        px, py, pz = np.cos(k), np.sin(k) * math.sin(b), np.sin(k) * math.cos(b)
        ring = np.stack([px * math.cos(a) - pz * math.sin(a), py, px * math.sin(a) + pz * math.cos(a)], 1)
        return [(ring * v, 37, 0.1, 0.91, first, first, 2), (ball(rng, int(n * 0.6)) * v * 0.35, 34, 0.13, 0.91, second, second, 1)]
    if shape == "SALICE":
        d = ball(rng, int(10 + thick * 7)) * v * np.array([0.95, 0.8, 0.95]) + np.array([0, 0.05, 0])
        return [(d, 72, 0.34, 0.94, 0xFFD98A, 0xB5702A, 12)]
    if shape == "PALMA":
        arms, out = 9 + int(rng.integers(4)), []
        a, lift = (np.arange(arms) + rng.random(arms) * 0.4) * math.tau / arms, 0.35 + rng.random(arms) * 0.5
        for n in range(5):
            u = v * (1.15 - 0.1 * n)
            out.append((np.stack([np.cos(a) * u, lift * u, np.sin(a) * u], 1), 50, 0.3, 0.93, 0xFFFFFF if n == 0 else first, second, 9))
        return out
    n = int(16 + thick * 12)  # rain
    a, u = rng.random(n) * math.tau, v * np.sqrt(rng.random(n))
    return [(np.stack([np.cos(a) * u, (rng.random(n) - 0.2) * v * 0.6, np.sin(a) * u], 1), 64, 0.28, 0.95, first, second, 0)]


def dots(buffer, p, colour, strong):
    x, y = seen(p)
    ix, iy = np.round(x).astype(int), np.round(y).astype(int)
    ok = (ix >= 0) & (ix < W) & (iy >= 0) & (iy < H)
    strong = np.broadcast_to(strong, ix.shape)[ok]
    np.add.at(buffer, (iy[ok], ix[ok]), colour[None, :] * strong[:, None])


def sky(shots, now):
    light, flash = np.zeros((H, W, 3)), np.zeros(3)
    for n, t in enumerate(shots):
        rng, at = np.random.default_rng(1000 + n), np.array([t["x"], t["y"], t["z"]])
        age = now - t["tick"]
        if -UP <= age < 0:  # it climbs, with a tail
            for k in range(10):
                u = max(0, (age + UP - k * 0.7) / UP)
                dots(light, (at * np.array([u, 1 - (1 - u) ** 2, u]))[None, :], rgb(0xFFD98A), 1.3 * (1 - k / 10))
            continue
        if age < 0:
            continue
        if age < 5:
            flash += rgb(t["colore"]) * (1 - age / 5) * t["largo"] / 16
        for vel, life, gravity, drag, first, last, tail in sparks(t, rng):
            lives = life + rng.integers(0, 12, len(vel))
            if age >= life + 12:
                continue
            p, q, path = np.zeros_like(vel), vel.copy(), [np.zeros_like(vel)]
            for _ in range(int(age)):
                q[:, 1] -= 0.04 * gravity
                p = p + q
                q *= drag
                path.append(p)
            alive, part = age < lives, min(1, age / life)
            colour = rgb(first) * (1 - part) + rgb(last) * part
            for k in range(min(tail + 1, len(path))):
                glow = np.clip((lives - age) / 14, 0, 1) * (1 - k / (tail + 1)) * (1.5 if k == 0 else 0.8)
                if tail == 0:
                    glow = glow * (rng.random(len(vel)) < 0.6)
                dots(light, (at + path[-1 - k])[alive], colour, glow[alive])
                if k and tail > 3:  # between one tick and the next
                    dots(light, (at + (path[-1 - k] + path[-k]) / 2)[alive], colour, glow[alive])
    return light, flash


def blur(a, r):
    """A soft glow: a Gaussian along the rows and then along the columns."""
    n = int(r * 3) + 1
    k = np.exp(-0.5 * (np.arange(-n, n + 1) / r) ** 2)
    k /= k.sum()
    for axis in (0, 1):
        pad = [(n, n) if i == axis else (0, 0) for i in range(3)]
        wide, out = np.pad(a, pad), np.zeros_like(a)
        for i, w in enumerate(k):
            out += w * (wide[i:i + a.shape[0]] if axis == 0 else wide[:, i:i + a.shape[1]])
        a = out
    return a


def frame(shots, now):
    light, flash = sky(shots, now)
    glow = light * 0.5 + blur(light, 1.0) * 1.5 + blur(light, 4) * 1.5 + blur(light, 18) * 3.2
    y = np.linspace(0, 1, H)[:, None, None]
    horizon = int(seen(np.array([[0.0, -1.0, -4000.0]]))[1][0])
    back = np.array([0.006, 0.01, 0.03]) * (1 - y) + np.array([0.022, 0.026, 0.055]) * y + flash * 0.022
    picture = np.broadcast_to(back, (H, W, 3)).copy()
    for _ in range(170):
        sx, sy = RNG.integers(0, W), int(RNG.integers(0, max(2, horizon - 20)))
        picture[sy, sx] += RNG.random() * 0.4
    picture += glow
    # the sea: what is above it, upside down, broken by the waves
    for row in range(horizon, H):
        d = (row - horizon) / max(1, H - horizon)
        src = int(horizon - 1 - (row - horizon) * (1.15 + d * 0.5))
        if src < 0:
            src = 0
        shift = int(round((3 + 16 * d) * math.sin(row * 0.9 + now * 0.2) + 5 * d * math.sin(row * 2.3)))
        picture[row] = np.roll(glow[src], shift, axis=0) * (0.5 - 0.2 * d) + np.array([0.004, 0.01, 0.024]) + flash * 0.012
    img = Image.fromarray((255 * np.clip(1 - np.exp(-1.35 * np.clip(picture, 0, None)), 0, 1) ** (1 / 1.5)).astype(np.uint8))
    d = ImageDraw.Draw(img)
    # the barge
    (x0, x1), (yb, _) = seen(np.array([[-9.0, 0, 0], [9.0, 0, 0]]))[0], seen(np.array([[0.0, -0.6, 0], [0, 0, 0]]))[1]
    d.rectangle((x0, yb - 5, x1, yb + 2), fill=(16, 13, 14)), d.rectangle((x0 + 5, yb - 9, x0 + 14, yb - 5), fill=(26, 22, 22))
    for k in range(4):
        d.rectangle((x0 + 22 + 8 * k, yb - 8, x0 + 27 + 8 * k, yb - 5), fill=(20, 17, 18))
    # the parapet of the walls, and who leans on it
    lit = tuple(int(c) for c in np.clip(18 + 90 * flash, 0, 90))
    d.rectangle((0, H - 52, W, H), fill=(13, 12, 17)), d.rectangle((0, H - 55, W, H - 51), fill=tuple(int(12 + c * 0.6) for c in lit))
    for k, (x, tall) in enumerate(((96, 1.0), (134, 0.94), (168, 0.62), (322, 1.02), (366, 0.96), (612, 1.0), (650, 0.6), (690, 0.98), (838, 1.03), (872, 0.95))):
        top = H - 55 - int(46 * tall)
        d.rectangle((x - 5, top, x + 5, top + 11), fill=(9, 8, 12)), d.rectangle((x - 9, top + 11, x + 9, H - 40), fill=(9, 8, 12)), d.line((x - 5, top, x + 5, top), fill=lit)
        if k in (3, 8):  # one films it
            d.rectangle((x + 8, top + 2, x + 12, top + 18), fill=(9, 8, 12)), d.rectangle((x + 9, top - 5, x + 17, top + 1), fill=(120, 150, 190))
    return img


def over(shots, now, street):
    """The same behind the houses and the people of a picture of a street at night: only where its sky is."""
    img = np.asarray(Image.open(street).convert("RGB").resize((W, H), Image.LANCZOS)).astype(float) / 255
    # the sky is the colour that hardly changes along a row, dark and blue
    row = np.median(img.reshape(H, W, 3), axis=1)
    top = np.stack([np.interp(np.arange(H), np.arange(0, H // 2), row[: H // 2, c]) for c in range(3)], 1)[:, None, :]
    clear = np.clip(1 - np.abs(img - top).sum(axis=2) * 9, 0, 1)
    clear[(img[..., 2] < img[..., 0] * 1.25) | (np.arange(H)[:, None] > H * 0.62)] = 0
    light, flash = sky(shots, now)
    glow = light * 0.6 + blur(light, 1.0) * 1.7 + blur(light, 4) * 1.8 + blur(light, 18) * 4
    base = -np.log(1 - np.clip(img, 0, 0.995) ** 1.5) / 1.35
    lit = base * (1 + flash * 1.4) + glow * clear[..., None] + flash * 0.02
    return Image.fromarray((255 * np.clip(1 - np.exp(-1.35 * lit), 0, 1) ** (1 / 1.5)).astype(np.uint8))


def main():
    global CAMERA, W, H
    out, when = sys.argv[1], [int(k) for k in sys.argv[2].split(",")]
    given = dict(a.split("=", 1) for a in sys.argv[3:])
    shots = json.load(open(os.path.join(ROOT, "build", "anteprime", "spettacolo.json"), encoding="utf-8"))
    if "su" in given:
        W, H = Image.open(given["su"]).size
        CAMERA = Camera([float(v) for v in given["da"].split(",")], float(given.get("yaw", 180)), float(given.get("pitch", 0)), float(given.get("fov", 70)))
        over(shots, when[0], given["su"]).save(out)
        print(out, os.path.getsize(out))
        return
    all_ = [frame(shots, t) for t in when]
    if len(all_) == 1:
        all_[0].save(out)
    else:
        w, h = W * 2 // 3, H * 2 // 3
        rows = (len(all_) + 1) // 2
        sheet = Image.new("RGB", (w * 2 + 6, rows * h + 6 * (rows - 1)), (8, 8, 12))
        for k, one in enumerate(all_):
            sheet.paste(one.resize((w, h), Image.LANCZOS), ((w + 6) * (k % 2), (h + 6) * (k // 2)))
        sheet.save(out)
    print(out, os.path.getsize(out))


if __name__ == "__main__":
    main()
