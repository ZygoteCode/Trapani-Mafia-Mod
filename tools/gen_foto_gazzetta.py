#!/usr/bin/env python3
"""
The photographs of the "Gazzetta della Falce" (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 5.3): the people of the mod posed in the city of the mod, taken without the
game with tools/preview_strada.py, then printed as a small local paper prints them, in black ink with the dots that show.

    python -P -E tools/gen_foto_gazzetta.py [name...]     reports/gazzetta/<name>.png in colour, textures/gui/gazzetta/<name>.png on the page

They need the pieces of city that CityPreviewTest writes (build/anteprime-citta) and the people of art/gazzetta/figuranti.json: citizens of a census, as Aspetto dresses them.
Which headline has which photograph is written in Foto.java. The bosses are the invented ones; no photograph goes with the day of the memory.
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageFilter, ImageOps  # noqa: E402
from gen_capi_provincia import CAPI  # noqa: E402
from preview_strada import Scene  # noqa: E402
from sarto import dye  # noqa: E402
import preview_citta as city  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LAYERS = os.path.join(ROOT, "src", "features", "residents", "client", "resources", "assets", "trapani_mafia", "textures", "entity", "cittadino", "strati")
BOSSES = os.path.join(ROOT, "src", "features", "personaggi", "main", "resources", "assets", "trapani_mafia", "textures", "entity", "personaggi")
PAGE = os.path.join(ROOT, "src", "features", "personaggi", "client", "resources", "assets", "trapani_mafia", "textures", "gui", "gazzetta")
COLOUR = os.path.join(ROOT, "reports", "gazzetta")
OPTIONAL = ("orecchie", "naso", "naso_grande", "naso_lungo", "chioma", "cotonatura", "crocchia", "coda", "trecce", "pancia", "pancia_giacca", "sciarpa", "cappuccio", "zaino", "borsa", "fondina", "gonna_davanti", "gonna_dietro")
SIZE = (160, 90)
INK, PAPER = np.array((46, 41, 40), np.float32), np.array((234, 226, 208), np.float32)
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16.0

with open(os.path.join(ROOT, "art", "gazzetta", "figuranti.json"), encoding="utf-8") as source:
    PEOPLE = json.load(source)
PAINTED = {}


def person(name, **more):
    """One of those who pose: hand, other, worn are things; poses the gestures and their moment."""
    p = PEOPLE[name]
    if name not in PAINTED:
        PAINTED[name] = dye([(Image.open(os.path.join(LAYERS, n + ".png")).convert("RGBA"), a, b) for n, a, b in p["layers"]], {k: p[k] for k in ("skin", "hair", "eyes", "lips")})
    return dict({"model": "personaggi/cittadino", "texture": PAINTED[name], "hide": [b for b in OPTIONAL if b not in p["parts"]], "scale": 0.9375 * p["scale"], "turn": {"right_arm": [6, 0, 4], "left_arm": [-4, 0, -4]}}, **more)


def boss(name, **more):
    """A boss of the province: the body of the citizens with a picture of its own."""
    parts = CAPI[name][3]
    return dict({"model": "personaggi/cittadino", "texture": Image.open(os.path.join(BOSSES, name + ".png")).convert("RGBA"), "scale": 0.9375,
                 "hide": [b for b in OPTIONAL if b not in parts and not (b.startswith("gonna") and "gonna" in parts)]}, **more)


def own(name, *poses, **more):
    """One of those who have a model of their own."""
    return dict({"model": "personaggi/" + name, "poses": [list(p) for p in poses], "scale": 1}, **more)


def vehicle(name, colour, *hide, **more):
    rest = {"utilitaria": ["taxi_sign"], "motocarro": ["venditore", "load", "ombrellone"]}.get(name, [])
    return dict({"model": "veicoli/" + name, "texture": "%s_%d" % (name, colour), "hide": [*rest, *hide], "scale": 1}, **more)


def p(*poses, **more):
    return dict(poses=[list(q) for q in poses], **more)


class Place:
    """A piece of the city and where the photographer stands."""
    made = {}

    def __init__(self, name, x, z, yaw, pitch=3.0, night=False, fov=42, tall=1.5, under=75):
        key = (name, night)
        if key not in Place.made:
            Place.made.clear()  # one at a time: they are large
            Place.made[key] = Scene(name, night)
        self.scene, self.yaw, self.pitch, self.fov = Place.made[key], yaw, pitch, fov
        self.eye = (x, self.ground(x, z, under) + tall, z)
        self.scene.figures = []
        if night:
            self.flash()

    def ground(self, x, z, under):
        """The height of what one stands on at a point, from a height down."""
        s = self.scene
        (x0, y0, z0), (h, d, w) = s.origin, s.blocks.shape
        i, k = math.floor(x) - x0, math.floor(z) - z0
        if not (0 <= i < w and 0 <= k < d):
            return under - 1.6
        for j in range(min(h - 1, math.floor(under) - y0), -1, -1):
            state = s.palette[s.blocks[j, k, i]]
            if s.empty[s.blocks[j, k, i]]:
                continue
            quads = s.view.quads(state, 0)
            top = 0.875 if "water" in state else max((max(c[1] for c in q[0]) for q in quads), default=0) / 16
            if top > 0:
                return y0 + j + min(top, 1)
        return under - 1.6

    def flash(self):
        """The flash of the photographer: what is within some steps is lit."""
        s = self.scene
        x0, y0, z0 = s.origin
        h, d, w = s.blocks.shape
        y, z, x = np.ogrid[:h, :d, :w]
        far = np.sqrt((x + x0 + 0.5 - self.eye[0]) ** 2 + (y + y0 + 0.5 - self.eye[1]) ** 2 + (z + z0 + 0.5 - self.eye[2]) ** 2)
        s.glow = np.maximum(s.glow, np.where(s.opaque, 0, np.clip(17 - far * 0.9, 0, 15))).astype(np.int8)

    def put(self, ahead, right, spec, turned=0.0, up=0.0):
        """Puts somebody some steps ahead and to the right of the camera, looking into it unless turned."""
        a = math.radians(self.yaw)
        x = self.eye[0] - math.sin(a) * ahead - math.cos(a) * right
        z = self.eye[2] + math.cos(a) * ahead - math.sin(a) * right
        self.scene.figures.append(dict(spec, at=[x, self.ground(x, z, self.eye[1] + 0.4) + up, z], yaw=self.yaw + 180 + turned))
        return self

    def shoot(self, size=(960, 540)):
        return self.scene.picture(self.eye, self.yaw, self.pitch, size, self.fov)


SHOTS = {}


def shot(function):
    SHOTS[function.__name__] = function
    return function


# ---------------------------------------------------------------- the life of the town

@shot
def lungomare():
    s = Place("lungomare", -14, -124, 62)
    return s.put(4.4, -1.1, person("nonno", worn="cappello_paglia", **p(("saluta_coppola", 0.75))), -24).put(5.2, 1.2, person("barista", **p(("mano_a_carciofo", 0.6))), 26)


@shot
def fardella():
    s = Place("fardella", 503, -111.9, 295)
    s.put(5, -1.6, person("negoziante_3", worn="elmetto_cantiere", hand="badile", **p(("spala", 0.1))), 40).put(5.4, -0.2, person("negoziante_1", worn="elmetto_cantiere", **p(("braccia_conserte", 0.5))), 10)
    return s.put(10, 2.6, vehicle("utilitaria", 1), 8).put(15.5, 2.4, vehicle("motocarro", 2), 4)


@shot
def granita():
    s = Place("corso", -407.9, 235, 126)
    return s.put(3.6, 0.7, person("barista", hand="bicchiere", **p(("nzu", 0.5))), 18).put(4.0, -0.9, person("ragazza", **p(("mano_a_carciofo", 0.7))), -42)


@shot
def parcheggi():
    s = Place("vitt", 355, -188.9, 268)
    s.put(9, -2.2, vehicle("utilitaria", 0, "driver"), 70).put(8.4, 2.8, vehicle("utilitaria", 3, "driver"), 112).put(13, 0.8, vehicle("motorino", 1, "driver"), 60)
    return s.put(4.4, 0.6, person("vigile", hand="penna", other="taccuino", worn="berretto_vigile", **p(("scrive", 0.6))), 30).put(4.6, -0.9, person("negoziante_1", **p(("mano_a_carciofo", 0.6))), -34)


@shot
def porto():
    s = Place("terminal", -127.1, 487.4, 105)
    for k, (who, more) in enumerate((("turista_1", dict(hand="trolley")), ("turista_2", dict(worn="cappello_paglia", hand="macchina_fotografica", **p(("fotografa", 0.9)))), ("ragazzo", dict(worn="cappellino_blu")), ("nonna", {}), ("negoziante_3", dict(hand="trolley")))):
        s.put(4.6 + k * 1.15, -1.3 + k * 0.62, person(who, **more), 60 if k != 1 else 0)
    return s


@shot
def pesce():
    s = Place("terminal", -105.3, 469.1, 80)
    return s.put(3.5, 0.1, person("pescatore", worn="berretto_lana", **p(("quanto_era_grande", 1.9))), 6).put(5.0, 1.5, person("nonno", worn="coppola", **p(("ride", 0.6))), 30).put(5.2, -1.5, person("negoziante_2", **p(("braccia_conserte", 0.4))), -28)


@shot
def scirocco():
    s = Place("corso", -433.9, 224.1, 86)
    return s.put(3.6, -0.7, person("nonna", hand="ventaglio", **p(("sventola", 0.2))), -12).put(3.9, 0.8, person("zu", worn="coppola", hand="ventaglio_carta", **p(("sventola", 0.5))), 16)


@shot
def banda():
    s = Place("corso", -523.9, 205, 126)
    s.put(4.4, -1.3, person("bandista_1", worn="berretto_banda", hand="tromba", **p(("tromba", 0.5))), -14).put(4.2, 0.1, person("bandista_2", worn="berretto_banda", hand="clarinetto", **p(("clarinetto", 0.5))), 4)
    return s.put(4.6, 1.6, person("bandista_3", worn="berretto_banda", hand="mazza", other="grancassa", **p(("grancassa", 0.2))), 20)


@shot
def musica():
    s = Place("piazza", 321.7, -75.3, 205, night=True)
    return s.put(4.0, -0.8, person("ragazzo", hand="tromba", **p(("tromba", 0.5))), -16).put(4.0, 0.8, person("ragazza", hand="clarinetto", **p(("clarinetto", 0.4))), 16)


@shot
def saline():
    s = Place("saline_mulino", 1848.9, 2421.3, 264)
    return s.put(4.6, -1.4, person("salinaro", worn="cappello_paglia", hand="cesto_sale", **p(("in_spalla", 0.5))), -30).put(5.4, 1.4, person("turista_2", hand="macchina_fotografica", **p(("fotografa", 0.9))), 120)


@shot
def calcio():
    s = Place("vitt", 358.4, -73.1, 208)
    return s.put(3.8, -1.0, person("ragazzo", worn="cappellino_rosso", **p(("applaude", 0.2))), -16).put(3.6, 0.2, person("negoziante_3", **p(("ride", 0.6))), 4).put(4.0, 1.4, person("nonno", worn="coppola", **p(("mano_a_carciofo", 0.6))), 26)


@shot
def comitato():
    s = Place("corso", -375.4, 239.7, 64)
    s.put(4.4, -1.8, person("negoziante_2", **p(("braccia_conserte", 0.3))), -14).put(4.0, -0.6, person("spalla_1", hand="opuscolo", **p(("mostra", 0.8))), -4)
    return s.put(4.1, 0.7, person("pasticcere", **p(("braccia_conserte", 0.7))), 6).put(4.6, 1.9, person("negoziante_1", **p(("braccia_conserte", 0.1))), 16)


@shot
def cannolo():
    s = Place("corso", -340.5, 253.6, 146)
    return s.put(3.4, 0.7, person("carabiniere", worn="berretto_carabiniere", hand="guantiera_dolci", **p(("ride", 0.5))), 22).put(3.6, -0.8, person("pasticcere", **p(("mano_a_carciofo", 0.6))), -36)


@shot
def volontari():
    s = Place("centro", -177.1, 359.3, 216)
    return s.put(3.8, -1.0, person("cooperativa_1", hand="pennello", **p(("dipinge", 0.3))), -70).put(3.7, 0.6, person("cooperativa_2", hand="opuscolo", **p(("porge", 1.0))), 10).put(5.2, 1.7, person("spalla_2", **p(("applaude", 0.1))), 30)


@shot
def tribunale():
    s = Place("tribunale", 168.4, 288.7, -27, 4, fov=52)
    s.put(4.6, -0.4, person("avvocata", hand="borsa_avvocato"), -4).put(4.9, 0.8, person("negoziante_1", **p(("stretta_di_mano", 0.8))), 8).put(4.9, -1.6, person("spalla_2", **p(("applaude", 0.2))), -14)
    for k, who in enumerate(("nonna", "ragazzo", "negoziante_2", "spalla_1", "zu", "cooperativa_1")):
        s.put(6.4 + 0.5 * (k % 2), -3.1 + k * 1.25, person(who, worn="coppola" if who == "zu" else None, **p(("applaude", 0.1 * k))), 10 - 4 * k)
    return s


@shot
def operazione():
    s = Place("governo", 114.3, -78.1, -28)
    s.put(3.7, 0.1, person("maresciallo", worn="berretto_carabiniere", hand="fascicolo"), 2).put(4.4, -1.4, person("carabiniera", worn="berretto_carabiniere", **p(("mani_dietro", 0.4))), -10)
    return s.put(4.4, 1.6, person("carabiniere", worn="berretto_carabiniere", **p(("mani_dietro", 1.2))), 14)


@shot
def sciopero():
    s = Place("fardella", 380.9, -100.3, 217)
    s.put(12, 2.8, vehicle("autobus", 0, "driver"), 12)
    return s.put(4.2, -1.1, person("autista", **p(("braccia_conserte", 0.3))), -12).put(4.2, 0.2, person("autista_2", **p(("braccia_conserte", 0.8))), 8)


@shot
def crociera():
    s = Place("corso", -531, 197, 83)
    return s.put(4.0, -0.9, person("turista_1", worn="cappello_paglia", hand="macchina_fotografica", **p(("fotografa", 1.0))), -16).put(3.8, 0.5, person("turista_2", hand="opuscolo", **p(("indica", 0.8))), 24).put(5.4, 1.8, person("ragazza", **p(("saluta", 0.6))), 10)


@shot
def natale():
    s = Place("natale", 304.6, -110.5, -53, 2, night=True)
    return s.put(3.8, -0.8, person("negoziante_2", hand="cono_calia", **p(("porge", 1.0))), -20).put(3.9, 0.7, person("nonno", worn="coppola", **p(("ride", 0.5))), 18)


@shot
def sagrato():
    s = Place("centro", -114.5, 357.3, -24)
    return s.put(3.7, 0.6, person("prete", **p(("stretta_di_mano", 0.9))), 30).put(3.8, -0.6, person("nonna", **p(("stretta_di_mano", 0.9))), -28).put(5.0, 1.8, person("nonno", **p(("mani_dietro", 0.4))), 16)


@shot
def vita_nuova():
    s = Place("stazione", 445.1, 89.2, 276)
    return s.put(3.6, 0.6, person("ragazzo", hand="trolley"), 50).put(3.7, -0.5, person("nonna", **p(("pizzica_guancia", 1.0))), -62)


# ---------------------------------------------------------------- the bosses

@shot
def gerlando():
    s = Place("centro", -166.7, 355.8, 292)
    return s.put(3.1, 0.0, own("zu_gerlando_coppolone", ("animation.zu_gerlando_coppolone.raddrizza", 0.9)), 8).put(4.6, 1.5, person("carabiniera", worn="berretto_carabiniere", hand="penna", other="taccuino", **p(("scrive", 0.5))), 30)


@shot
def saro():
    s = Place("lavori", 1028.8, -166.1, -89)
    return s.put(3.6, -0.5, own("compare_saro_ventilatore", ("stretta", 1.2)), -14).put(3.8, 1.0, person("negoziante_1", **p(("stretta_di_mano", 0.9))), 60)


@shot
def ninni():
    s = Place("centro", -82.3, 342.5, -25)
    s.put(3.2, -0.3, own("don_ninni_bustarella", ("busta", 1.3)), -8)
    return s.put(5.4, 1.2, person("negoziante_2", **p(("applaude", 0.1))), 14).put(5.6, 2.3, person("zu", worn="coppola", **p(("applaude", 0.2))), 20).put(5.5, -1.9, person("ragazza", **p(("ride", 0.6))), -16)


@shot
def concetta():
    s = Place("centro", -177.1, 359.3, 216)
    return s.put(3.3, -0.1, own("donna_concetta_cannolo", ("offre", 1.7)), -6).put(4.6, 1.5, person("pasticcere", **p(("nzu", 0.5))), 34)


@shot
def nene():
    s = Place("lavori", 1034.3, -186.1, -124)
    return s.put(3.4, 0, boss("mastro_nene_cazzuola", hand="cazzuola_oro", other="forbici_giganti", worn="elmetto_cantiere", **p(("inchino", 0.5))), 10)


@shot
def toto():
    s = Place("saline_mulino", 1846.4, 2458.7, 183)
    return s.put(3.4, 0.2, boss("don_toto_pala", hand="modellino_pala", **p(("soffia", 1.2))), 24)


@shot
def fofo():
    s = Place("terminal", -105.3, 469.1, 80)
    return s.put(3.5, 0, boss("capitan_fofo_stiva", worn="cappello_capitano", other="baule_aperto", **p(("baule", 0.8))), 12)


@shot
def ninu():
    s = Place("stazione", 486.8, 55.3, 328)
    return s.put(3.3, 0, boss("zu_ninu_modulo", hand="timbro", other="timbro", **p(("leva_occhiali", 0.9))), 8)


@shot
def peppi():
    s = Place("vitt", 363.2, -80.6, 140)
    return s.put(3.4, 0.1, boss("don_peppi_martelletto", hand="martelletto", **p(("aggiudicato", 0.35))), 14)


@shot
def melo():
    s = Place("torrearsa", -27.1, 172.1, 80)
    return s.put(3.3, 0, boss("compare_melo_sordina", worn="cuffie_antirumore", **p(("silenzio", 1.0))), 8)


@shot
def vice():
    s = Place("stazione", 497.1, 43.2, 331)
    return s.put(3.4, 0.2, boss("zio_vice_valigia", worn="cappello_viaggio", hand="trolley", **p(("guarda_orologio", 0.9))), 14)


def print_it(picture):
    """In black ink on the paper of a newspaper: few tones, made of dots."""
    grey = ImageOps.autocontrast(picture.convert("L"), cutoff=(1, 1)).resize(SIZE, Image.LANCZOS).filter(ImageFilter.UnsharpMask(1.2, 130, 2))
    light = np.asarray(grey, np.float32) / 255
    steps = 4
    dots = np.tile(BAYER, (SIZE[1] // 4 + 1, SIZE[0] // 4 + 1))[:SIZE[1], :SIZE[0]]
    level = np.clip(np.floor(light * steps + dots * 0.9 + 0.05), 0, steps) / steps
    page = INK + (PAPER - INK) * level[..., None]
    out = Image.fromarray(page.astype(np.uint8))
    return out


if __name__ == "__main__":
    for folder in (PAGE, COLOUR):
        os.makedirs(folder, exist_ok=True)
    city.TINTS["water"] = (63, 130, 190)
    for name in sys.argv[1:] or SHOTS:
        photo = SHOTS[name]().shoot()
        photo.save(os.path.join(COLOUR, name + ".png"))
        print_it(photo).save(os.path.join(PAGE, name + ".png"), optimize=True)
        print(name)
