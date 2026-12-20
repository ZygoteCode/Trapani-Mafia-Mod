#!/usr/bin/env python3
"""
The bus at the stop at the busy hour, without the game (phase 16: «a bordo con corridoio, posti in piedi e salita animata»): the city bus stopped in
the bus lane by the pole, somebody halfway up the two steps of the middle door, two waiting on the pavement, the seats taken and four on their feet in
the aisle with a hand on the rail. Seen from the pavement, and from the back of the aisle. The street is the one CityPreviewTest wrote
(build/anteprime-citta/fermata); bus, people and gestures are the Blockbench projects of the mod, placed where VehicleType and Passeggeri put them.

    python -P -E tools/preview_autobus.py            reports/autobus: autobus-fermata.png, autobus-a-bordo.png and the postcard
"""
import json
import math
import os
import random
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_aspetti  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "anteprime-autobus")
REPORT = os.path.join(ROOT, "reports", "autobus")
# the bus in the lane, heading east, the middle door before the pole; VehicleType.AUTOBUS: x to the driver's left, z forward
BUS, Y = (1374.2, -207.4), 65
SEATS = [(0.7, 2.4), (-0.7, 2.4), (0.7, 0.6), (-0.7, 0.6), (0.7, -1.2), (-0.7, -1.2), (0.7, -3.0), (-0.7, -3.0)]
STANDS = [(0.06, 2.0), (-0.06, 1.2), (0.06, 0.3), (-0.06, -0.5), (0.06, -1.7), (-0.06, -2.5)]
FLOOR, HIPS, CUSHION = 0.44, 0.58, 0.2


def world(x, z):
    """A place of the bus in the street: forward is east, the left of the driver is north."""
    return BUS[0] + z, BUS[1] - x


def step(t):
    """Passeggeri.onTheStep: along evenly, up in two eased steps."""
    s = t * 2
    whole = math.floor(s)
    part = s - whole
    return (whole + part * part * (3 - 2 * part)) / 2


def citizen(rng, index, n, female, age, weather, **more):
    skin, parts = gen_aspetti.one(rng, index, female, age, weather)
    path = os.path.join(OUT, "pelle_%d.png" % n)
    skin.save(path)
    size = (0.92 if female else 0.98) if age != "c" else 0.7
    return dict({"model": "personaggi/cittadino", "texture": os.path.relpath(path, ROOT).replace("\\", "/"),
                 "hide": gen_aspetti.hidden(parts) + (["right_arm_slim"] if female else []), "scale": 0.9375 * size}, **more)


def figures():
    index = gen_aspetti.everything()
    gen_aspetti.HAIR_CACHE.extend(gen_aspetti.hairs())
    rng = random.Random(81)
    out = [{"model": "veicoli/autobus", "texture": "autobus_0", "at": [BUS[0], Y, BUS[1]], "yaw": 270}]
    sitting = {"right_leg": [-82, 8, 0], "left_leg": [-82, -8, 0], "right_arm": [-24, 0, 0], "left_arm": [-24, 0, 0]}
    n = 0
    for k, (x, z) in enumerate(SEATS):
        if k in (1, 6, 7):
            continue  # the back row is free: who gets on at the next stops will sit there
        wx, wz = world(x, z)
        out.append(citizen(rng, index, n, rng.random() < 0.5, rng.choice("yae"), "m", at=[wx, Y + 0.55 + CUSHION - HIPS, wz], yaw=270, turn=sitting))
        n += 1
    for x, z in STANDS[:4]:
        wx, wz = world(x, z)
        out.append(citizen(rng, index, n, rng.random() < 0.5, rng.choice("ya"), "m", at=[wx, Y + FLOOR, wz], yaw=270, poses=[["regge", rng.random() * 3]]))
        n += 1
    # halfway up the steps of the middle door, from the pavement to the floor
    outside, inside = world(-(2.6 / 2 + 0.9), -0.2), world(-(2.6 / 2 - 0.45), -0.2)
    t = 0.6
    out.append(citizen(rng, index, n, True, "e", "m", at=[outside[0] + (inside[0] - outside[0]) * t, Y + FLOOR * step(t), outside[1] + (inside[1] - outside[1]) * t], yaw=180,
                       turn={"right_leg": [-26, 0, 0], "left_leg": [14, 0, 0]}))
    n += 1
    # who waits at the pole
    out.append(citizen(rng, index, n, False, "y", "m", at=[1371.6, Y, -204.7], yaw=180, poses=[["telefono", 0.8]]))
    out.append(citizen(rng, index, n + 1, True, "a", "m", at=[1370.4, Y, -204.6], yaw=200))
    return out


def shoot(spec, name, eye, yaw, pitch, size=("1280", "720")):
    shot = os.path.join(REPORT, name)
    subprocess.run([sys.executable, "-P", "-E", os.path.join(ROOT, "tools", "preview_strada.py"), "fermata", *("%.2f" % v for v in eye), str(yaw), str(pitch), "giorno", shot,
                    *size, "figure=" + spec], check=True)
    return shot


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(REPORT, exist_ok=True)
    spec = os.path.join(OUT, "figure.json")
    with open(spec, "w", encoding="utf-8") as f:
        json.dump(figures(), f, indent=1)
    stop = shoot(spec, "autobus-fermata.png", (1364.6, Y + 1.66, -205.1), 262, 7)
    rear = world(-0.1, -4.15)
    shoot(spec, "autobus-a-bordo.png", (rear[0], Y + FLOOR + 1.72, rear[1]), 270, -3)
    card = os.path.join(REPORT, "cartolina-autobus.png")
    subprocess.run([sys.executable, "-X", "utf8", "-E", os.path.join(ROOT, "tools", "cartolina_anteprima.py"), stop, card, "Saluti da Trapani", "La fermata, all'ora di punta"],
                   check=True)
    print(card)


if __name__ == "__main__":
    main()
