#!/usr/bin/env python3
"""
What the module of the addictions puts in the town (phase 30). A tin with nothing written on it, a paper bag, a knotted handkerchief, forgotten by a bench [DD-2, DD-5]: no brand, no colour nor shape of anything real. Then the things of who
helps. Every name on them is invented, but those of the public services.

    python -X utf8 tools/gen_ombre.py        the drafts in art/blockbench/bozze, then: python -X utf8 tools/blockbench_mcp.py porta ombre
"""
import os
import shutil

import gen_architettura as draft
from gen_architettura import PACK, Piece
from gen_campo import AT, M, slab
from gen_interni import ALL, R
from gen_interni_textures import Sheet
from gen_vendere import lettering

K, W = 8, "ombre_scritte"
draft.SIZES.update({W: (112 * K, 64 * K)})


def words():
    s = Sheet(112 * K, 64 * K, 30100)

    def tin(d, w, h):
        """Old tin: scratched, a dent, no word on it."""
        d.rectangle((0, 0, w, h), fill="#8F9A9C")
        for k in range(34):
            x, y, n = (k * 37 + 5) % 97 / 97 * w, (k * 59 + 13) % 89 / 89 * h, w * (0.04 + 0.05 * (k % 4))
            d.line((x, y, x + n, y + h * 0.02 * (k % 3 - 1)), fill="#A9B4B5" if k % 2 else "#76827F", width=3)
        d.ellipse((w * 0.58, h * 0.30, w * 0.82, h * 0.62), fill="#7E8A8A"), d.arc((w * 0.58, h * 0.30, w * 0.82, h * 0.62), 180, 320, fill="#C2CBCB", width=5)
        d.rectangle((0, 0, w - 1, h - 1), outline="#6A7574", width=max(4, int(w * 0.03)))
    lettering(s, 0, 0, 10 * K, 8 * K, tin)

    def paper(d, w, h):
        d.rectangle((0, 0, w, h), fill="#C9A877")
        for k in range(16):
            x, y = (k * 41 + 9) % 97 / 97 * w, (k * 67 + 3) % 89 / 89 * h
            d.line((x, y, x + w * 0.22, y + h * (0.05 + 0.03 * (k % 3)), x + w * 0.30, y - h * 0.06), fill="#B8925E" if k % 2 else "#D9BC90", width=4)
    lettering(s, 12 * K, 0, 10 * K, 10 * K, paper)

    def cloth(d, w, h):
        d.rectangle((0, 0, w, h), fill="#E9E5DA")
        for k in range(5):
            a = w * (0.06 + 0.2 * k)
            d.rectangle((a, 0, a + w * 0.055, h), fill="#7F97A8"), d.rectangle((0, a, w, a + h * 0.055), fill="#7F97A8")
        for k in range(5):
            for j in range(5):
                a, b = w * (0.06 + 0.2 * k), h * (0.06 + 0.2 * j)
                d.rectangle((a, b, a + w * 0.055, b + h * 0.055), fill="#5A7488")
    lettering(s, 24 * K, 0, 10 * K, 10 * K, cloth)
    s.save(W)


def wrappers():
    tin, paper, cloth = R(W, 0, 0, 10 * K, 8 * K), R(W, 12 * K, 0, 22 * K, 10 * K), R(W, 24 * K, 0, 34 * K, 10 * K)
    p = Piece("involucro_latta", M, W, ao=False)
    slab(p, "fondo", (5.0, 0, 5.8), (11.0, 1.7, 10.2), tin, ALL), slab(p, "coperchio", (4.8, 1.7, 5.6), (11.2, 2.5, 10.4), tin, ALL)
    p.box("elastico_su", (7.6, 2.5, 5.5), (8.3, 2.62, 10.5), AT["RED"], ALL), p.box("elastico_a", (7.6, 0, 5.46), (8.3, 2.6, 5.6), AT["RED"], ALL), p.box("elastico_b", (7.6, 0, 10.4), (8.3, 2.6, 10.54), AT["RED"], ALL)
    p.box("cerniera_a", (5.8, 1.2, 10.2), (6.8, 2.2, 10.5), AT["STEEL"], ALL), p.box("cerniera_b", (9.2, 1.2, 10.2), (10.2, 2.2, 10.5), AT["STEEL"], ALL)
    p.write()
    p = Piece("involucro_busta", M, W, ao=False)
    slab(p, "sacchetto", (5.4, 0, 6.3), (10.6, 4.6, 9.7), paper, ALL), slab(p, "pancia", (5.1, 0.3, 6.0), (10.9, 2.4, 10.0), paper, ALL), p.box("collo", (5.5, 4.6, 7.0), (10.5, 6.4, 9.0), paper, ALL)
    p.box("piega", (5.4, 5.3, 6.5), (10.6, 6.9, 7.1), paper, ALL, turn=("x", -22.5, (8, 6.9, 7.0))), p.box("piega_su", (5.45, 6.3, 6.9), (10.55, 6.9, 9.0), paper, ALL), p.box("angolo", (10.0, 5.6, 7.6), (11.3, 6.3, 8.8), paper, ALL, turn=("z", -22.5, (10.0, 5.6, 8)))
    p.write()
    p = Piece("involucro_fazzoletto", M, W, ao=False)
    slab(p, "fagotto", (5.2, 0, 5.4), (10.8, 3.0, 10.6), cloth, ALL), slab(p, "fianchi", (4.7, 0.5, 4.9), (11.3, 2.2, 11.1), cloth, ALL), slab(p, "gola", (6.6, 3.0, 6.7), (9.4, 3.6, 9.3), cloth, ALL), slab(p, "nodo", (7.2, 3.4, 7.2), (8.8, 4.6, 8.8), cloth, ALL)
    for k, (a, b, ax, deg, o) in enumerate((((4.6, 3.6, 7.5), (7.4, 4.3, 8.5), "z", -22.5, (7.4, 3.9, 8)), ((8.6, 3.6, 7.5), (11.4, 4.3, 8.5), "z", 22.5, (8.6, 3.9, 8)), ((7.5, 3.6, 4.8), (8.5, 4.3, 7.4), "x", 22.5, (8, 3.9, 7.4)), ((7.5, 3.6, 8.6), (8.5, 4.3, 11.2), "x", -22.5, (8, 3.9, 8.6)))):
        p.box("orecchia_%d" % k, a, b, cloth, ALL, turn=(ax, deg, o))
    p.write()


if __name__ == "__main__":
    draft.OUT = os.path.join(PACK, "models", "block", "ombre")
    shutil.rmtree(draft.OUT, ignore_errors=True)
    os.makedirs(draft.OUT, exist_ok=True)
    words()
    wrappers()
    print("drafts in", draft.OUT, len(os.listdir(draft.OUT)))
