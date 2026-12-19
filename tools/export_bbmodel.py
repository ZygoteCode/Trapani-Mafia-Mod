#!/usr/bin/env python3
"""
Exports the vehicle models to Blockbench projects (.bbmodel, "Modded Entity" format, box UV) with the generated
textures embedded, so that they can be opened and refined in Blockbench.

    python tools/export_bbmodel.py

The boxes mirror VehicleModels.java (16 units = 1 block, front towards -Z). Blockbench uses y up with the ground
at 0, while the Java parts hang from a pivot at y = 24 with y down: a box (x, y, z, w, h, d) under a part at
(px, py, pz) becomes from = (px + x, -(py + y + h), pz + z), to = (px + x + w, -(py + y), pz + z + d).
Writes art/blockbench/<vehicle>.bbmodel.
"""
import base64
import json
import os
import uuid

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "features", "vehicles", "client", "resources", "assets", "trapani_mafia", "textures", "entity", "veicolo")
OUT = os.path.join(ROOT, "art", "blockbench")

DRIVER = lambda u, v, x, y, z: [("driver_head", (x, y, z), (-4, -20, -4, 8, 8, 8), (u, v)),
                                 ("driver_body", (x, y, z), (-4, -12, -2, 8, 10, 4), (u + 32, v))]

MODELS = {
    "motorino": (64, 64, [
        ("floor", (0, 0, 0), (-3, -6, -6, 6, 2, 14), (0, 0)),
        ("cowl", (0, 0, 0), (-4, -12, 4, 8, 7, 10), (0, 16)),
        ("seat", (0, 0, 0), (-3.5, -14, 3, 7, 2, 10), (0, 33)),
        ("shield", (0, 0, 0), (-4, -16, -8, 8, 12, 2), (40, 0)),
        ("column", (0, 0, 0), (-1, -24, -9, 2, 9, 2), (40, 14)),
        ("handlebar", (0, 0, 0), (-6, -25, -9, 12, 1, 1), (36, 26)),
        ("headlight", (0, 0, 0), (-1.5, -21, -10, 3, 2, 1), (48, 14)),
        ("front_wheel", (0, -3, -10), (-1, -3, -3, 2, 6, 6), (40, 30)),
        ("rear_wheel", (0, -3, 10), (-1, -3, -3, 2, 6, 6), (40, 30)),
    ] + DRIVER(0, 48, 0, -12, 4)),
    "utilitaria": (256, 128, [
        ("chassis", (0, 0, 0), (-14, -12, -26, 28, 8, 52), (0, 0)),
        ("cabin", (0, 0, 0), (-13, -26, -12, 26, 14, 30), (0, 60)),
        ("wheel_fl", (13, -4, -17), (-2, -4, -4, 4, 8, 8), (160, 0)),
        ("wheel_fr", (-13, -4, -17), (-2, -4, -4, 4, 8, 8), (160, 0)),
        ("wheel_rl", (13, -4, 17), (-2, -4, -4, 4, 8, 8), (160, 0)),
        ("wheel_rr", (-13, -4, 17), (-2, -4, -4, 4, 8, 8), (160, 0)),
        ("taxi_sign", (0, 0, 0), (-4, -29, -2, 8, 3, 4), (200, 0)),
    ] + DRIVER(160, 16, 6, -6, 2)),
    "motocarro": (128, 128, [
        ("cabin", (0, 0, 0), (-9, -24, -20, 18, 18, 14), (0, 0)),
        ("bed", (0, 0, 0), (-10, -9, -6, 20, 2, 24), (0, 32)),
        ("side_left", (0, 0, 0), (9, -14, -6, 1, 5, 24), (64, 0)),
        ("side_right", (0, 0, 0), (-10, -14, -6, 1, 5, 24), (64, 0)),
        ("tailgate", (0, 0, 0), (-10, -14, 17, 20, 5, 1), (64, 30)),
        ("chassis", (0, 0, 0), (-6, -7, -20, 12, 3, 38), (0, 64)),
        ("front_wheel", (0, -3, -16), (-1, -3, -3, 2, 6, 6), (110, 0)),
        ("wheel_rl", (8, -3, 12), (-1, -3, -3, 2, 6, 6), (110, 0)),
        ("wheel_rr", (-8, -3, 12), (-1, -3, -3, 2, 6, 6), (110, 0)),
    ] + DRIVER(0, 108, 0, -4, -12)),
    "autobus": (512, 256, [
        ("hull", (0, 0, 0), (-20, -44, -72, 40, 40, 144), (0, 0)),
        ("wheel_fl", (18, -6, -50), (-3, -6, -6, 6, 12, 12), (368, 0)),
        ("wheel_fr", (-18, -6, -50), (-3, -6, -6, 6, 12, 12), (368, 0)),
        ("wheel_rl", (18, -6, 50), (-3, -6, -6, 6, 12, 12), (368, 0)),
        ("wheel_rr", (-18, -6, 50), (-3, -6, -6, 6, 12, 12), (368, 0)),
    ] + DRIVER(368, 40, 12, -14, -62)),
}


def element(name, pivot, box, uv):
    px, py, pz = pivot
    x, y, z, w, h, d = box
    return {
        "name": name, "box_uv": True, "rescale": False, "locked": False, "render_order": "default",
        "allow_mirror_modeling": True,
        "from": [px + x, -(py + y + h), pz + z],
        "to": [px + x + w, -(py + y), pz + z + d],
        "autouv": 0, "color": 0,
        "origin": [px, -py, pz],
        "uv_offset": list(uv),
        "faces": {f: {"uv": [0, 0, 0, 0], "texture": 0} for f in ("north", "east", "south", "west", "up", "down")},
        "type": "cube", "uuid": str(uuid.uuid4()),
    }


def project(name, width, height, boxes):
    elements = [element(*b) for b in boxes]
    groups = {}
    for el, b in zip(elements, boxes):
        group = "wheels" if "wheel" in b[0] else "driver" if b[0].startswith("driver") else "body"
        groups.setdefault(group, []).append(el["uuid"])
    outliner = [{"name": g, "origin": [0, 0, 0], "color": 0, "uuid": str(uuid.uuid4()), "export": True, "mirror_uv": False,
                 "isOpen": True, "locked": False, "visibility": True, "autouv": 0, "children": children}
                for g, children in groups.items()]
    with open(os.path.join(TEX, f"{name}_0.png"), "rb") as f:
        png = base64.b64encode(f.read()).decode("ascii")
    texture = {"path": "", "name": f"{name}_0.png", "folder": "", "namespace": "trapani_mafia", "id": "0",
               "width": width, "height": height, "uv_width": width, "uv_height": height, "particle": False,
               "use_as_default": False, "layers_enabled": False, "render_mode": "default", "render_sides": "auto",
               "visible": True, "internal": True, "saved": True, "uuid": str(uuid.uuid4()),
               "source": "data:image/png;base64," + png}
    return {
        "meta": {"format_version": "4.10", "model_format": "modded_entity", "box_uv": True},
        "name": name, "model_identifier": name, "visible_box": [1, 1, 0],
        "resolution": {"width": width, "height": height},
        "elements": elements, "outliner": outliner, "textures": [texture],
    }


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, (w, h, boxes) in MODELS.items():
        with open(os.path.join(OUT, f"{name}.bbmodel"), "w", encoding="utf-8") as f:
            json.dump(project(name, w, h, boxes), f, indent=1)
    print(len(MODELS), "progetti Blockbench scritti in", OUT)


if __name__ == "__main__":
    main()
