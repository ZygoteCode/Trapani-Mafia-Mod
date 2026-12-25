"""
A face for who works in the background (phase 15 [NC3-225]): the players of the match, the referees, whoever is made of boxes and not of the citizens' model. The same layers the citizens are put together
from (tools/sarto.py: the eyes, the lines of the years, the beards, the hair in two layers), so that they look as if one hand had drawn them.

    head = volti.Volto(seed, female, "ctyae", skin, hair)      then   head.su(figure, "testa", (0, 30, 0), 6)
"""
import random

import sarto
from entita_bb import hexc

_LAYERS = None


def layers():
    global _LAYERS
    if _LAYERS is None:
        hair = sarto.hairs()
        _LAYERS = ({l.name: l.img for l in [sarto.corpo(), *sarto.faces(), *sarto.marks(), *sarto.beards(), *[h[0] for h in hair]]}, hair)
    return _LAYERS


class Volto:
    def __init__(self, seed, female=False, age="y", skin="#D39E76", hair="#33261E", beard=0.35, style=None):
        named, hair_ = layers()
        rng = random.Random(seed)
        who = "c" if age == "c" else "f" if female else "m"
        put = [named["corpo"], named[rng.choice([n for n, w, _ in sarto.FACES if w == who])]]
        if age in "ae":
            put.append(named["rughe_2" if age == "e" else "rughe_1"])
        if not female and age in "yae" and rng.random() < beard:
            put.append(named[rng.choice(["barba_ombra", "barba_ombra", "barba_baffetti", "barba_pizzetto", "barba_piena"])])
        sex = "f" if female else "m"
        names = [l.name for l, whom, parts in hair_ if sex in whom and not parts and "foulard" not in l.name]
        put.append(named["capelli_" + style if style else rng.choice(names)])
        self.img = sarto.dye(put, {"skin": hexc(skin), "hair": hexc(hair), "eyes": rng.choice(["#3A2818", "#4E3620", "#6A5A30", "#46683E", "#4A6C92"]), "lips": "#B85A56" if female else "#A8685A"})
        self.skin = hexc(skin)

    def lato(self, x0, back=False):
        """The paint of one of the two layers of the head, for the boxes of a Figure or of a Mesh; back turns it the other way."""
        px = self.img.load()
        at = {"up": (8, 0), "down": (16, 0), "right": (0, 8), "front": (8, 8), "left": (16, 8), "back": (24, 8)}
        swap = {"front": "back", "back": "front", "right": "left", "left": "right"}

        def paint(side, i, j, w, h):
            raw = w - 1 - i if side == "left" else i
            if back:
                side = swap.get(side, side)
                if side in ("up", "down"):
                    raw, j = w - 1 - raw, h - 1 - j
            u, v = at[side]
            c = px[x0 + u + min(7, raw * 8 // w), v + min(7, j * 8 // h)]
            return c[:3] if c[3] > 0 else (0, 0, 0, 0)  # nothing, but the side is there: every head has the same faces
        return paint

    def su(self, f, bone, at, size=8.0, back=False, nose=True):
        """Puts the head on a bone: at is the middle of its foot, size how large it is; the sheet is always that of eight pixels a side."""
        x, y, z = at
        less = -(8 - size) / 2
        k = size / 8
        f.box(bone, bone + "_testa", (x - 4, y + size / 2 - 4, z - 4), (8, 8, 8), self.lato(0, back), less)
        f.box(bone, bone + "_capelli", (x - 4, y + size / 2 - 4, z - 4), (8, 8, 8), self.lato(32, back), less + 0.42 * k)
        if nose:
            s = 1 if back else -1
            z0 = z + s * size / 2 - (0 if back else 1)
            f.box(bone, bone + "_naso", (x - 1, y + 2.4 * k, z0), (2, 2, 1), lambda side, i, j, w, h: tuple(min(255, round(v * {"up": 1.05, "down": 0.8, "right": 0.9, "left": 0.9}.get(side, 1.0))) for v in self.skin),
                  -(1 - k) * 0.5)
