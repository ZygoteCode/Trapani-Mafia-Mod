#!/usr/bin/env python3
"""
The sounds of the town that the game does not have: worked out here from nothing, sample by sample, and packed with ffmpeg as the game wants them (Ogg
Vorbis, one channel, so that they come from where they are). No recording of anybody and no music of anybody: only wood, skins, horns, water, iron.

    python -P -E tools/gen_suoni.py [name...]     the .ogg files in the feature they belong to, and sounds.json

The four cries of the gull (a recording of the US National Park Service, in the public domain) stay as they are: here only their entry is written.
"""
import json
import math
import os
import subprocess
import sys
import tempfile
import wave

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FEATURES = os.path.join(ROOT, "src", "features")
TABLE = os.path.join(FEATURES, "personaggi", "client", "resources", "assets", "trapani_mafia", "sounds.json")
RATE = 44100
MADE = {}


def sound(feature, *, group=None):
    """One sound: the feature whose folder it goes to, and the event it is a variant of."""
    def keep(function):
        MADE[function.__name__] = (feature, group or function.__name__, function)
        return function
    return keep


def rng(seed):
    return np.random.default_rng(seed)


def time(seconds):
    return np.arange(int(RATE * seconds)) / RATE


def noise(n, seed):
    return rng(seed).normal(0, 1, n)


def band(x, low, high):
    """What of a sound is between two pitches, with soft edges."""
    f = np.fft.rfftfreq(len(x), 1 / RATE)
    keep = 1 / (1 + (low / np.maximum(f, 1)) ** 8) / (1 + (f / high) ** 8)
    return np.fft.irfft(np.fft.rfft(x) * keep, len(x))


def ring(t, pitches, decays, gains):
    return sum(g * np.sin(2 * np.pi * p * t + k) * np.exp(-t / d) for k, (p, d, g) in enumerate(zip(pitches, decays, gains)))


def at(total, *parts):
    """Sounds laid one after the other, or one over the other: (second, samples)."""
    out = np.zeros(int(RATE * total))
    for start, x in parts:
        i = int(RATE * start)
        n = min(len(x), len(out) - i)
        out[i:i + n] += x[:n]
    return out


def room(x, seconds, amount, seed):
    """The walls of a street round a sound."""
    n = int(RATE * seconds)
    tail = noise(n, seed) * np.exp(-np.arange(n) / RATE / (seconds / 5))
    tail = band(np.r_[tail, np.zeros(8192)], 200, 5200)[:n]  # with silence after it, or the filter brings its beginning round to its end
    tail /= np.sqrt(np.sum(tail ** 2))
    size = len(x) + len(tail) - 1
    wet = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(tail, size), size)  # the same as np.convolve, a hundred times faster on what lasts seconds
    out = np.zeros(len(wet))
    out[:len(x)] = x
    return out + wet * amount


def soft(x, attack=0.002, release=0.02):
    n, m = int(RATE * attack), int(RATE * release)
    x = x.copy()
    x[:n] *= np.linspace(0, 1, n)
    x[-m:] *= np.linspace(1, 0, m)
    return x


# ---------------------------------------------------------------- the processions

def clack(seed, pitch):
    """A board that strikes a board: two knocks almost together, dry."""
    t = time(0.16)
    r = rng(seed)
    wood = ring(t, [pitch, pitch * 2.31, pitch * 3.87, pitch * 5.2], [0.022, 0.013, 0.008, 0.005], [1, 0.8, 0.5, 0.35])
    tap = band(noise(len(t), seed), 900, 7000) * np.exp(-t / 0.004)
    one = wood * r.uniform(0.9, 1.1) + tap * 0.5
    return at(0.3, (0, one), (0.021, one * 0.45))


@sound("events", group="ciaccula")
def ciaccula_1():
    return room(clack(11, 640), 0.7, 0.35, 12)


@sound("events", group="ciaccula")
def ciaccula_2():
    return room(clack(13, 690), 0.7, 0.35, 14)


def skin(seed, pitch, long, cloth=0.5):
    """A drum muffled with a cloth: the pitch falls as the skin comes to rest."""
    t = time(long)
    fall = pitch * (1 + 0.5 * np.exp(-t / 0.03))
    body = np.sin(2 * np.pi * np.cumsum(fall) / RATE) * np.exp(-t / (long * 0.22))
    second = np.sin(2 * np.pi * np.cumsum(fall * 1.59) / RATE) * np.exp(-t / (long * 0.1)) * 0.5
    snare = band(noise(len(t), seed), 1400, 5200) * np.exp(-t / 0.06) * 0.16 * (1 - cloth)
    stick = band(noise(len(t), seed + 1), 300, 2400) * np.exp(-t / 0.006) * 0.5
    return body + second + snare + stick


@sound("events", group="tamburo")
def tamburo_1():
    return room(skin(21, 104, 0.6), 0.9, 0.3, 22)


@sound("events", group="tamburo")
def tamburo_2():
    return room(skin(23, 99, 0.6), 0.9, 0.3, 24)


@sound("events", group="tamburo_rullo")
def rullo_1():
    r = rng(31)
    strokes = [(k * 0.047 + r.uniform(-0.004, 0.004), skin(300 + k, 128, 0.22, 0.2) * (0.16 + 0.05 * k * (1 if k < 12 else -0.3)) * r.uniform(0.85, 1.1)) for k in range(14)]
    return room(at(1.1, *strokes, (0.7, skin(40, 108, 0.5, 0.3))), 0.9, 0.3, 32)


# ---------------------------------------------------------------- the port

def horn(pitch, long, seed, reeds=(1.0,), breath=0.05, rise=0.12):
    """A horn blown by air: a saw of many partials that swells and dies, with the hiss of the air."""
    t = time(long + 0.5)
    r = rng(seed)
    out = np.zeros(len(t))
    for reed in reeds:
        p = pitch * reed * (1 - 0.03 * np.exp(-t / 0.08)) * (1 + 0.0016 * np.sin(2 * np.pi * 4.1 * t + r.uniform(0, 6)))
        turn = 2 * np.pi * np.cumsum(p) / RATE
        out += sum(np.sin(k * turn + r.uniform(0, 6)) / k ** 1.15 for k in range(1, 15))
    swell = np.clip(t / rise, 0, 1) ** 1.5 * np.clip((long + 0.45 - t) / 0.45, 0, 1)
    return (out / len(reeds) + band(noise(len(t), seed), 800, 6000) * breath) * swell


@sound("events", group="sirena_nave")
def sirena_nave_1():
    """The horn of a ferry that leaves: one long blast, as deep as the ship is large."""
    return room(band(horn(98, 3.2, 51, (1.0, 1.26), 0.04, 0.3), 50, 2600), 2.4, 0.5, 52)


@sound("events", group="tromba_barca")
def tromba_barca_1():
    return room(band(horn(294, 1.0, 53), 200, 4200), 1.6, 0.4, 54)


@sound("events", group="tromba_barca")
def tromba_barca_2():
    x = band(horn(350, 0.5, 55, (1.0, 1.02)), 220, 4600)
    return room(at(1.6, (0, x), (0.62, x)), 1.6, 0.4, 56)


# ---------------------------------------------------------------- the sky

def passing(long, seed, low, high, sharp, crackle=0.0):
    """Something that flies by far up: wind in many bands that goes down in pitch as it passes, swells and dies away; with a crackle when the engine is open."""
    t = time(long)
    x = t / long
    swell = np.exp(-((x - 0.42) / np.where(x < 0.42, 0.17, 0.24)) ** 2)
    out = np.zeros(len(t))
    for k in range(5):
        f = low * (high / low) ** (k / 4)
        out += band(noise(len(t), seed + k), f * 0.7, f * 1.35) * np.exp(-k * sharp) * (1 + 0.5 * np.sin(2 * np.pi * (0.31 + 0.17 * k) * t + k))
    whine = np.sin(2 * np.pi * np.cumsum(np.interp(x, [0, 0.36, 0.5, 1], [high * 2.1, high * 2.0, high * 1.5, high * 1.4])) / RATE) * 0.02
    if crackle:
        r = rng(seed + 9)
        bursts = np.interp(t, np.arange(0, long + 0.02, 0.011), r.uniform(0, 1, int((long + 0.02) / 0.011) + 1) ** 6)
        out += band(noise(len(t), seed + 8), 300, 2600) * bursts * crackle
    return (out + whine) * swell


@sound("world", group="aereo_lontano")
def aereo_lontano_1():
    return room(passing(12.0, 71, 70, 620, 0.55), 1.0, 0.2, 72)


@sound("world", group="caccia_lontano")
def caccia_lontano_1():
    return room(passing(8.5, 75, 60, 900, 0.3, 1.6), 2.2, 0.35, 76)


# ---------------------------------------------------------------- the salt pans

def grains(long, seed, how_many, low, high, quiet=3.0):
    """Many little crystals that break or fall, thicker at the beginning."""
    r = rng(seed)
    out = np.zeros(int(RATE * (long + 0.1)))
    for _ in range(how_many):
        start, pitch, decay = r.exponential(long / quiet), r.uniform(low, high), r.uniform(0.002, 0.009)
        if start > long:
            continue
        t = time(decay * 7)
        grain = np.sin(2 * np.pi * pitch * t + r.uniform(0, 6)) * np.exp(-t / decay) * r.uniform(0.2, 1) * math.exp(-start / long * 1.4)
        i = int(start * RATE)
        n = min(len(grain), len(out) - i)
        out[i:i + n] += grain[:n]
    return out


@sound("usi", group="salina_crosta")
def salina_crosta_1():
    t = time(0.5)
    blow = band(noise(len(t), 61), 500, 5200) * np.exp(-t / 0.03)
    return at(0.8, (0, blow * 0.8), (0.004, grains(0.45, 62, 170, 1800, 7600) * 0.5), (0.02, ring(time(0.12), [420, 910], [0.02, 0.012], [0.6, 0.4])))


@sound("usi", group="salina_crosta")
def salina_crosta_2():
    t = time(0.5)
    blow = band(noise(len(t), 63), 700, 6200) * np.exp(-t / 0.024)
    return at(0.8, (0, blow * 0.8), (0.004, grains(0.5, 64, 190, 2000, 8200) * 0.5), (0.02, ring(time(0.12), [470, 1030], [0.02, 0.012], [0.6, 0.4])))


@sound("usi", group="salina_palata")
def salina_palata_1():
    t = time(0.62)
    scrape = band(noise(len(t), 65), 1200, 8200) * np.sin(np.pi * np.clip(t / 0.5, 0, 1)) ** 2 * (0.7 + 0.3 * np.sin(2 * np.pi * 37 * t))
    return at(1.1, (0, scrape * 0.5), (0.46, grains(0.45, 66, 260, 1500, 6800, 2.2) * 0.35))


@sound("usi", group="salina_fango")
def salina_fango_1():
    t = time(0.5)
    suck = band(noise(len(t), 67), 90, 900) * np.exp(-((t - 0.1) / 0.09) ** 2)
    pop = np.sin(2 * np.pi * np.cumsum(150 + 260 * np.clip((t - 0.2) / 0.08, 0, 1)) / RATE) * np.exp(-((t - 0.25) / 0.035) ** 2)
    return suck + pop * 0.8


# ---------------------------------------------------------------- the cableway of Erice

@sound("world", group="funivia_rulli")
def funivia_rulli_1():
    """The grip of a cabin over the eight rollers of a pylon: eight thumps of rubber on steel, a ring of the arm, the cabin that sways after."""
    out = np.zeros(int(RATE * 1.4))
    for k in range(8):
        t = time(0.16)
        thump = np.sin(2 * np.pi * (96 + 6 * k) * t) * np.exp(-t / 0.035) + band(noise(len(t), 81 + k), 300, 2400) * np.exp(-t / 0.012) * 0.5
        i = int((0.05 + k * 0.052) * RATE)
        out[i:i + len(t)] += thump * (0.7 + 0.3 * math.sin(k))
    t = time(0.9)
    out[int(0.1 * RATE):int(0.1 * RATE) + len(t)] += ring(t, [910, 1370, 2210], [0.25, 0.18, 0.1], [0.12, 0.08, 0.05])
    t = time(0.7)
    creak = band(noise(len(t), 89), 500, 1500) * np.exp(-((t - 0.35) / 0.18) ** 2) * (0.6 + 0.4 * np.sin(2 * np.pi * 23 * t))
    out[int(0.6 * RATE):int(0.6 * RATE) + len(t)] += creak * 0.25
    return room(out, 1.4, 0.25, 90)


@sound("world", group="funivia_stazione")
def funivia_stazione_1():
    """The station while the rope runs: the drone of the motor, the tyres that push the cabins along, now and then the grip that lets go of the rope."""
    t = time(4.0)
    drone = 0.5 * np.sin(2 * np.pi * 50 * t) + 0.3 * np.sin(2 * np.pi * 100 * t + 1) + 0.15 * np.sin(2 * np.pi * 150 * t + 2)
    tyres = band(noise(len(t), 91), 250, 1300) * (0.55 + 0.45 * np.sin(2 * np.pi * 6.2 * t) ** 2)
    out = drone * 0.5 + tyres * 0.6
    for start in (0.9, 2.7):
        c = clack(92 + int(start * 10), 1500) if "clack" in globals() else ring(time(0.2), [1500, 2300], [0.03, 0.02], [0.6, 0.4])
        i = int(start * RATE)
        out[i:i + len(c)] += np.asarray(c)[:len(out) - i] * 0.8
    return room(out, 4.0, 0.3, 93)


@sound("world", group="funivia_porte")
def funivia_porte_1():
    """The two tones before the doors move, the hiss of the air, the leaves that slide and meet."""
    t = time(0.22)
    beep = np.sin(2 * np.pi * 880 * t) * np.sin(np.pi * t / 0.22)
    beep2 = np.sin(2 * np.pi * 660 * t) * np.sin(np.pi * t / 0.22)
    s = time(0.8)
    slide = band(noise(len(s), 95), 700, 5200) * np.sin(np.pi * np.clip(s / 0.7, 0, 1)) * 0.35 + band(noise(len(s), 96), 80, 400) * np.exp(-((s - 0.35) / 0.25) ** 2) * 0.4
    b = time(0.18)
    meet = np.sin(2 * np.pi * 140 * b) * np.exp(-b / 0.04) + band(noise(len(b), 97), 400, 3000) * np.exp(-b / 0.015) * 0.6
    return at(1.6, (0, beep * 0.4), (0.26, beep2 * 0.4), (0.55, slide), (1.25, meet * 0.8))


@sound("world", group="vento_quota")
def vento_quota_1():
    """The wind round a cabin high over the slope: a breath that swells and falls, a thin whistle at the seal of the doors."""
    t = time(7.0)
    swell = 0.55 + 0.45 * np.sin(2 * np.pi * 0.17 * t + 0.4) * np.sin(2 * np.pi * 0.07 * t + 1.1)
    breath = band(noise(len(t), 98), 150, 1600) * swell
    whistle = band(noise(len(t), 99), 1300, 1600) * (0.3 + 0.7 * np.clip(np.sin(2 * np.pi * 0.11 * t), 0, 1)) * 0.6
    return breath + whistle


# ---------------------------------------------------------------- the regional train

@sound("world", group="treno_tromba")
def treno_tromba_1():
    """The two tones of the horn of a diesel unit as it leaves a platform: high, then low."""
    high = band(horn(660, 0.55, 101, (1.0, 1.006)), 300, 6000)
    low = band(horn(494, 0.8, 102, (1.0, 1.004)), 250, 5000)
    return room(at(1.8, (0, high), (0.62, low)), 1.8, 0.35, 103)


@sound("vehicles", group="clacson_saluto")
def clacson_saluto_1():
    """The little toot of a car that greets the friends sitting outside the bar: two short taps of a car horn, a fifth apart."""
    a = band(horn(420, 0.09, 201, (1.0, 1.26), breath=0.01, rise=0.01), 300, 5200)
    b = band(horn(420, 0.13, 202, (1.0, 1.26), breath=0.01, rise=0.01), 300, 5200)
    return room(at(0.75, (0, a), (0.2, b)), 0.75, 0.12, 203)


@sound("vehicles", group="clacson_saluto")
def clacson_saluto_2():
    """The same greeting from another car: a little lower, one tap long."""
    a = band(horn(370, 0.22, 204, (1.0, 1.25), breath=0.01, rise=0.015), 280, 5000)
    return room(at(0.6, (0, a)), 0.6, 0.12, 205)


@sound("vehicles", group="clacson_pesante")
def clacson_pesante_1():
    """The air horn of a lorry (phase 19 [UL-42]): two brass trumpets of the roof, a minor third apart and low, that the compressor makes swell; the street answers."""
    a = band(horn(196, 0.55, 206, (1.0, 1.189, 1.5), breath=0.05, rise=0.05), 130, 3600)
    return room(at(1.5, (0, a)), 1.5, 0.22, 207)


@sound("vehicles", group="retromarcia")
def retromarcia_1():
    """The reversing beeper of the collection truck at its stops (phase 19 [UL-3]): three short beeps of a small electronic buzzer, near-square, a
    thousand and some cycles, a breath of street around them."""
    t = time(0.16)
    tone = np.sign(np.sin(2 * np.pi * 1180 * t)) * 0.55 + np.sin(2 * np.pi * 1180 * t) * 0.35
    beep = band(soft(tone * 0.5, 0.004, 0.012), 700, 6000)
    return room(at(1.5, (0, beep), (0.5, beep), (1.0, beep)), 1.5, 0.08, 241)


@sound("civic", group="fischio_tubi")
def fischio_tubi_1():
    """A dry tap (phase 19 [UL-5]): the air the pipes cough when the water is not there, a hiss that rises and breaks, two gulps, a last drip."""
    hiss = band(noise(int(RATE * 1.1), 251), 900, 4200) * np.linspace(0.2, 1.0, int(RATE * 1.1)) ** 2 * 0.35
    whistle = np.sin(2 * np.pi * np.cumsum(np.linspace(820, 1360, int(RATE * 0.9))) / RATE) * np.exp(-np.linspace(0, 3, int(RATE * 0.9))) * 0.18
    gulp = band(noise(int(RATE * 0.09), 252), 120, 900) * np.hanning(int(RATE * 0.09)) * 0.7
    drip = ring(time(0.25), (1650, 2300), (0.03, 0.02), (0.35, 0.15))
    return room(at(1.9, (0, soft(hiss)), (0.15, soft(whistle)), (1.15, gulp), (1.35, gulp), (1.7, drip)), 1.9, 0.18, 253)


@sound("civic", group="ronzio_lampione")
def ronzio_lampione_1():
    """A street lamp gone out (phase 19 [UL-33]): the hum of the ballast at a hundred cycles, its harmonics, and the click and fizz of the lamp trying to
    light and failing, twice."""
    t = time(2.4)
    hum = (np.sin(2 * np.pi * 100 * t) * 0.5 + np.sin(2 * np.pi * 200 * t) * 0.25 + np.sin(2 * np.pi * 300 * t) * 0.12) * 0.22
    hum = hum * (0.8 + 0.2 * np.sin(2 * np.pi * 0.7 * t))
    fizz = band(noise(int(RATE * 0.22), 261), 2500, 9000) * np.exp(-np.linspace(0, 6, int(RATE * 0.22))) * 0.4
    click = band(noise(int(RATE * 0.02), 262), 1500, 7000) * 0.6
    return room(at(2.4, (0, soft(hum, 0.05, 0.3)), (0.6, click), (0.62, fizz), (1.5, click), (1.52, fizz)), 2.4, 0.1, 263)


@sound("civic", group="motosega")
def motosega_1():
    """The chainsaw of the crew of the public gardens (phase 19 [UL-35]), heard from the street: the two-stroke idling, the throttle up as the chain bites a
    branch and slows in the wood, the idle again; the crack of the branch giving way."""
    t = time(3.2)
    rev = np.interp(t, [0, 0.5, 0.7, 2.2, 2.5, 3.2], [95, 95, 190, 160, 100, 95])
    phase = 2 * np.pi * np.cumsum(rev) / RATE
    engine = (np.sign(np.sin(phase)) * 0.35 + np.sin(2 * phase) * 0.2 + np.sin(3 * phase) * 0.12) * 0.3
    engine = band(engine + band(noise(len(t), 271), 300, 3000) * 0.06 * (rev / 190), 60, 6000)
    crack = band(noise(int(RATE * 0.12), 272), 400, 5000) * np.exp(-np.linspace(0, 5, int(RATE * 0.12))) * 0.6
    return room(at(3.2, (0, soft(engine, 0.05, 0.2)), (2.3, crack)), 3.2, 0.12, 273)


@sound("civic", group="martello_pneumatico")
def martello_pneumatico_1():
    """The jackhammer of the road works (phase 19 [UL-19]): bursts of quick hard blows, twenty-five a second, the hiss of the air between them, the
    asphalt cracking; two bursts and a pause."""
    t = time(2.6)
    blows = np.zeros(len(t))
    for start, length in ((0.0, 0.9), (1.25, 0.8)):
        for k in range(int(length * 25)):
            pos = int((start + k / 25) * RATE)
            n = int(RATE * 0.018)
            blows[pos:pos + n] += band(noise(n, 281 + k), 200, 5200) * np.exp(-np.linspace(0, 6, n)) * 0.7
    hiss = band(noise(len(t), 282), 2500, 9000) * 0.05
    crack = band(noise(int(RATE * 0.15), 283), 300, 4000) * np.exp(-np.linspace(0, 5, int(RATE * 0.15))) * 0.4
    return room(at(2.6, (0, blows + hiss), (0.95, crack)), 2.6, 0.08, 284)


@sound("civic", group="martello_cantiere")
def martello_cantiere_1():
    """The hammer of the building site (phase 19 [UL-38]): four blows of a mason's hammer on the tube clamps of a scaffold, the ring of the steel after
    each, then a pause; from up there, in the open air of the street."""
    out = np.zeros(int(RATE * 2.4))
    for k, start in enumerate((0.0, 0.42, 0.8, 1.22)):
        n = int(RATE * 0.5)
        s = np.arange(n) / RATE
        knock = band(noise(n, 330 + k), 300, 6000) * np.exp(-s / 0.012) * 0.8
        ring = (np.sin(2 * np.pi * 1780 * s) * 0.22 + np.sin(2 * np.pi * 2630 * s) * 0.12 + np.sin(2 * np.pi * 4110 * s) * 0.05) * np.exp(-s / 0.11)
        i = int(start * RATE)
        out[i:i + n] += (knock + ring) * (0.9 if k < 3 else 1.05)
    return room(out, 2.4, 0.06, 334)


@sound("civic", group="martello_cantiere")
def martello_cantiere_2():
    """Another moment of the hammer: two blows on wood, a board being nailed to the toe of the scaffold."""
    out = np.zeros(int(RATE * 1.6))
    for k, start in enumerate((0.0, 0.5)):
        n = int(RATE * 0.3)
        s = np.arange(n) / RATE
        knock = band(noise(n, 335 + k), 120, 3200) * np.exp(-s / 0.02) * 0.9 + np.sin(2 * np.pi * 240 * s) * np.exp(-s / 0.04) * 0.4
        i = int(start * RATE)
        out[i:i + n] += knock
    return room(out, 1.6, 0.06, 337)


@sound("personaggi", group="fischietto")
def fischietto_1():
    """The pea whistle of an officer at a crossing (phase 19 [UL-44]): two short blows and a long one, the pitch wavering as the ball turns inside."""
    t = time(1.35)
    out = np.zeros(len(t))
    for start, length in ((0.0, 0.16), (0.26, 0.16), (0.52, 0.62)):
        n = int(RATE * length)
        s = np.arange(n) / RATE
        ball = np.sin(2 * np.pi * 42 * s)
        phase = 2 * np.pi * np.cumsum(2850 + 90 * ball) / RATE
        tone = np.sin(phase) * 0.42 + np.sin(phase * 1.055) * 0.2 + np.sin(phase * 2.01) * 0.06
        env = np.minimum(1, s / 0.012) * np.minimum(1, (length - s) / 0.03) * (0.78 + 0.22 * ball)
        breath = band(noise(n, 371), 2500, 9500) * 0.08
        i = int(start * RATE)
        out[i:i + n] += (tone + breath) * env
    return room(out, 1.35, 0.07, 372)


@sound("civic", group="bitume_versato")
def bitume_versato_1():
    """Hot asphalt out of the bucket into a pothole (phase 19 [UL-43]): the scrape of the steel, the thick mass that slides and lands, the crackle of the
    grit and a breath of steam."""
    t = time(2.2)
    out = band(noise(len(t), 361), 300, 3200) * np.interp(t, (0, 0.15, 0.5, 1.5, 2.2), (0, 0.16, 0.3, 0.12, 0)) * 0.5
    for k, start in enumerate((0.45, 0.72, 0.98)):
        n = int(RATE * 0.22)
        i = int(start * RATE)
        out[i:i + n] += band(noise(n, 362 + k), 40, 420) * np.exp(-np.linspace(0, 6, n)) * 0.9
    steam = band(noise(len(t), 366), 3500, 9000) * np.interp(t, (0, 0.8, 1.1, 2.2), (0, 0, 0.09, 0)) * (0.7 + 0.3 * np.sin(2 * np.pi * 7 * t))
    return room(out + steam, 2.2, 0.05, 367)


@sound("civic", group="escavatore")
def escavatore_1():
    """The mini excavator at work (phase 19 [UL-19]): the small diesel that labours when the bucket bites, the hiss of the hydraulics, the bucket that knocks."""
    t = time(4.0)
    load = 0.55 + 0.45 * np.clip(np.sin(2 * np.pi * (t - 0.4) / 4.0), 0, 1)
    f = 31 + 5 * load
    phase = 2 * np.pi * np.cumsum(f) / RATE
    engine = (np.sin(phase) + 0.7 * np.sin(2 * phase + 0.4) + 0.5 * np.sign(np.sin(3 * phase)) * 0.4 + 0.3 * np.sin(5 * phase)) * 0.22 * load
    rattle = band(noise(len(t), 401), 180, 1400) * (0.5 + 0.5 * np.sin(phase)) * 0.16 * load
    hydraulics = band(noise(len(t), 402), 1600, 5200) * 0.07 * (np.sin(2 * np.pi * t / 1.7) > 0.2)
    parts = [(0, engine + rattle + hydraulics)]
    for k, (start, gain) in enumerate(((0.9, 0.5), (2.6, 0.7), (2.78, 0.35))):
        n = int(RATE * 0.22)
        s = np.arange(n) / RATE
        parts.append((start, (np.sin(2 * np.pi * 340 * s) + 0.6 * np.sin(2 * np.pi * 905 * s) + band(noise(n, 410 + k), 300, 3500) * 1.2) * np.exp(-s * 26) * gain * 0.35))
    return room(at(4.0, *parts), 4.0, 0.07, 403)


@sound("civic", group="cicalino_retromarcia")
def cicalino_retromarcia_1():
    """The alarm of a machine that backs up: four beeps."""
    parts = []
    for k in range(4):
        n = int(RATE * 0.32)
        s = np.arange(n) / RATE
        env = np.minimum(1, np.minimum(s, 0.32 - s) / 0.012)
        parts.append((0.05 + 0.72 * k, (np.sin(2 * np.pi * 1240 * s) + 0.3 * np.sin(2 * np.pi * 2480 * s)) * env * 0.3))
    return room(at(3.0, *parts), 3.0, 0.08, 404)


@sound("civic", group="rullo_compressore")
def rullo_compressore_1():
    """The roller on the hot asphalt: the diesel, the drums that shake the ground, the grit under them."""
    t = time(4.0)
    phase = 2 * np.pi * 38 * t
    engine = (np.sin(phase) + 0.6 * np.sin(2 * phase) + 0.3 * np.sin(4 * phase + 0.6)) * 0.2
    shake = np.sin(2 * np.pi * 27 * t) * (0.6 + 0.4 * np.sin(2 * np.pi * 0.5 * t)) * 0.3
    grit = band(noise(len(t), 405), 700, 3800) * 0.1 * (0.6 + 0.4 * np.sin(2 * np.pi * 27 * t))
    return room(engine + shake + grit, 4.0, 0.06, 406)


@sound("civic", group="rullo_asfalto")
def rullo_asfalto_1():
    """The hand roller on fresh asphalt (phase 19 [UL-43]): the low rumble of the drum going there and back, the axle that squeaks at each turn."""
    t = time(2.6)
    push = np.abs(np.sin(2 * np.pi * t / 2.6))
    rumble = band(noise(len(t), 368), 45, 320) * push * 0.75
    grit = band(noise(len(t), 369), 900, 4200) * push * 0.1
    out = rumble + grit
    for k, start in enumerate((0.25, 0.95, 1.55, 2.2)):
        n = int(RATE * 0.12)
        s = np.arange(n) / RATE
        i = int(start * RATE)
        m = min(n, len(out) - i)
        out[i:i + m] += (np.sin(2 * np.pi * (1450 + 120 * (k % 2)) * s) * np.sin(np.pi * s / 0.12) * 0.07)[:m]
    return room(out, 2.6, 0.05, 370)


@sound("civic", group="sega_cantiere")
def sega_cantiere_1():
    """The disc saw of the building site cutting a board (phase 19 [UL-38]): the motor that winds up, the whine that drops as the blade bites into the wood,
    the dust, the motor that runs free again and stops."""
    t = time(3.2)
    pitch = np.interp(t, (0, 0.4, 0.8, 2.2, 2.5, 3.2), (300, 2900, 2300, 2150, 2900, 600))
    phase = 2 * np.pi * np.cumsum(pitch) / RATE
    motor = (np.sin(phase) * 0.18 + np.sin(phase * 2) * 0.08 + np.sin(phase * 3.02) * 0.04) * np.interp(t, (0, 0.2, 2.9, 3.2), (0, 1, 1, 0))
    cut = band(noise(len(t), 338), 900, 7000) * np.interp(t, (0, 0.8, 0.9, 2.2, 2.3, 3.2), (0, 0, 0.32, 0.36, 0, 0))
    return room(motor + cut, 3.2, 0.05, 339)


@sound("events", group="porte_autobus")
def porte_autobus_1():
    """The doors of a bus at a stop (phase 19 [UL-41]): the hiss of the air that lets them go, the leaves folding open with a rubber thump, the beep."""
    t = time(1.6)
    n = int(RATE * 0.55)
    hiss = band(noise(n, 351), 2500, 9500) * np.interp(np.arange(n), (0, n * 0.1, n), (0, 0.32, 0)) + band(noise(n, 352), 500, 2500) * 0.08 * np.exp(-np.linspace(0, 4, n))
    m = int(RATE * 0.14)
    thump = band(noise(m, 353), 60, 600) * np.exp(-np.linspace(0, 8, m)) * 0.7
    k = int(RATE * 0.22)
    beep = np.sin(2 * np.pi * 1320 * np.arange(k) / RATE) * 0.16 * np.minimum(1, np.arange(k) / 200) * np.minimum(1, (k - np.arange(k)) / 400)
    return room(at(1.6, (0, hiss), (0.42, thump), (0.75, beep)), 1.6, 0.05, 354)


@sound("events", group="annuncio_navetta")
def annuncio_navetta_1():
    """The chime of the announcements of the bus terminal (phase 19 [UL-31]): three soft tones going down, as before the words of a station."""
    t = time(2.0)
    out = np.zeros(len(t))
    for k, (start, f) in enumerate(((0.0, 988), (0.42, 784), (0.84, 659))):
        n = int(RATE * 1.0)
        s = np.arange(n) / RATE
        tone = (np.sin(2 * np.pi * f * s) * 0.5 + np.sin(2 * np.pi * f * 2 * s) * 0.12) * np.exp(-s / 0.45) * np.minimum(1, s / 0.01)
        i = int(start * RATE)
        out[i:i + n] += tone[:max(0, len(out) - i)] * 0.6
    return room(out, 2.0, 0.08, 340)


@sound("events", group="martelletto_asta")
def martelletto_asta_1():
    """The gavel of the auctioneer of the fish (phase 19 [UL-28]): two dry knocks of wood on wood, the second harder, a lot sold."""
    t = time(0.9)
    out = np.zeros(len(t))
    for start, loud in ((0.0, 0.5), (0.28, 0.9)):
        n = int(RATE * 0.09)
        s = np.arange(n) / RATE
        knock = (band(noise(n, 330 + int(start * 10)), 300, 3000) * 0.6 + np.sin(2 * np.pi * 820 * s) * 0.4) * np.exp(-s / 0.018)
        i = int(start * RATE)
        out[i:i + n] += knock * loud
    return room(out, 0.9, 0.05, 333)


@sound("events", group="carrello_casse")
def carrello_casse_1():
    """The trolley of the boxes on the paving of the old town (phase 19 [UL-12]): two small hard wheels jolting over the joints of the stones, the boxes
    shaking on it."""
    t = time(1.5)
    out = band(noise(len(t), 306), 120, 2500) * 0.08
    for k in range(12):
        i = int((0.08 + k * 0.11) * RATE)
        n = int(RATE * 0.05)
        out[i:i + n] += band(noise(n, 307 + k), 150, 3000) * np.exp(-np.linspace(0, 7, n)) * 0.5
    return room(out, 1.5, 0.05, 320)


@sound("events", group="cassetta_posta")
def cassetta_posta_1():
    """The letters into the letterbox of a door (phase 19 [UL-11]): the flap lifted, the paper that slides in and falls, the flap that claps back."""
    t = time(0.9)
    n = int(RATE * 0.25)
    slide = band(noise(n, 302), 900, 6000) * np.linspace(0.05, 0.18, n) * np.exp(-np.linspace(0, 2, n))
    m = int(RATE * 0.12)
    clap = (band(noise(m, 303), 200, 3500) * 0.6 + np.sin(2 * np.pi * 520 * np.arange(m) / RATE) * 0.25) * np.exp(-np.linspace(0, 9, m))
    k = int(RATE * 0.08)
    flop = band(noise(k, 304), 120, 1200) * np.exp(-np.linspace(0, 7, k)) * 0.35
    return room(at(0.9, (0.0, clap * 0.5), (0.1, slide), (0.38, flop), (0.55, clap)), 0.9, 0.04, 305)


@sound("events", group="citofono_corriere")
def citofono_corriere_1():
    """The intercom pressed by the courier (phase 19 [UL-9]): the buzz of the old apartment intercom, two pushes, the hum of the line between them."""
    t = time(1.6)
    out = np.zeros(len(t))
    for start, length in ((0.0, 0.45), (0.7, 0.6)):
        n = int(RATE * length)
        s = np.arange(n) / RATE
        buzz = np.sign(np.sin(2 * np.pi * 420 * s)) * 0.18 + np.sin(2 * np.pi * 840 * s) * 0.08
        env = np.minimum(1, s / 0.01) * np.minimum(1, (length - s) / 0.02)
        i = int(start * RATE)
        out[i:i + n] += band(buzz, 300, 3000) * env
    return room(out, 1.6, 0.04, 298)


@sound("events", group="portellone_corriere")
def portellone_corriere_1():
    """The side door of the van sliding on its rail and shutting (phase 19 [UL-9]): the roll of the little wheels, then the deep clunk of the lock."""
    t = time(1.4)
    n = int(RATE * 0.7)
    roll = band(noise(n, 299), 150, 1800) * np.linspace(0.15, 0.3, n)
    m = int(RATE * 0.3)
    clunk = (band(noise(m, 300), 50, 600) * 0.9 + np.sin(2 * np.pi * 90 * np.arange(m) / RATE) * 0.6) * np.exp(-np.linspace(0, 8, m))
    return room(at(1.4, (0, roll), (0.7, clunk)), 1.4, 0.05, 301)


@sound("vehicles", group="campanello_bici")
def campanello_bici_1():
    """The bell of a bike (phase 19 [UL-25]): two quick rings of the little dome, the strike and the bright ringing that fades, a touch of rattle."""
    t = time(1.1)
    out = np.zeros(len(t))
    for start in (0.0, 0.22):
        n = int(RATE * 0.8)
        s = np.arange(n) / RATE
        ring = (np.sin(2 * np.pi * 2960 * s) * 0.5 + np.sin(2 * np.pi * 4210 * s) * 0.25 + np.sin(2 * np.pi * 6120 * s) * 0.1) * np.exp(-s / 0.18)
        hit = band(noise(int(RATE * 0.012), 296), 2000, 9000) * 0.4
        i = int(start * RATE)
        out[i:i + n] += ring[:max(0, len(out) - i)] * 0.5
        out[i:i + len(hit)] += hit[:max(0, len(out) - i)]
    return room(out, 1.1, 0.05, 297)


@sound("vehicles", group="tamponamento")
def tamponamento_1():
    """The thud of a minor crash (phase 19 [UL-24]): a dull low blow of sheet metal and bumper, the crack of plastic, a little piece that falls and
    rattles on the asphalt; no glass breaking, nothing serious."""
    t = time(1.6)
    n = int(RATE * 0.35)
    thud = band(noise(n, 291), 40, 380) * np.exp(-np.linspace(0, 9, n)) * 1.1 + np.sin(2 * np.pi * 68 * time(0.35)) * np.exp(-np.linspace(0, 7, n)) * 0.6
    m = int(RATE * 0.09)
    crack = band(noise(m, 292), 700, 3600) * np.exp(-np.linspace(0, 6, m)) * 0.45
    bits = np.zeros(int(RATE * 0.5))
    for k, (start, f) in enumerate(((0.0, 2400), (0.13, 3100), (0.22, 2700), (0.29, 3500))):
        q = int(RATE * 0.03)
        i = int(start * RATE)
        bits[i:i + q] += np.sin(2 * np.pi * f * np.arange(q) / RATE) * np.exp(-np.linspace(0, 8, q)) * (0.16 - k * 0.03)
    return room(at(1.6, (0, thud), (0.02, crack), (0.55, bits)), 1.6, 0.06, 293)


@sound("vehicles", group="tamponamento")
def tamponamento_2():
    """Another thud of a minor crash: softer, the bumper that gives, a creak of metal, then nothing."""
    t = time(1.2)
    n = int(RATE * 0.4)
    thud = band(noise(n, 294), 35, 300) * np.exp(-np.linspace(0, 8, n)) * 1.0 + np.sin(2 * np.pi * 55 * time(0.4)) * np.exp(-np.linspace(0, 6, n)) * 0.7
    m = int(RATE * 0.3)
    creak = np.sin(2 * np.pi * (420 + 160 * np.linspace(0, 1, m)) * np.arange(m) / RATE) * np.exp(-np.linspace(0, 4, m)) * 0.08
    return room(at(1.2, (0, thud), (0.12, creak)), 1.2, 0.05, 295)


@sound("world", group="treno_passa")
def treno_passa_1():
    """A train that goes by: the engines that swell and fade, the beat of the wheels on the joints of the rails, two at a time."""
    t = time(5.0)
    swell = np.exp(-((t - 2.2) / 1.1) ** 2)
    engine = band(noise(len(t), 104), 60, 420) * swell + 0.4 * np.sin(2 * np.pi * 72 * t) * swell
    out = engine * 0.8
    for k in range(10):
        hit = time(0.12)
        clack = band(noise(len(hit), 105 + k), 200, 2600) * np.exp(-hit / 0.02) + np.sin(2 * np.pi * 140 * hit) * np.exp(-hit / 0.03)
        for start in (0.9 + k * 0.32, 0.98 + k * 0.32):
            i = int(start * RATE)
            out[i:i + len(clack)] += clack[:max(0, len(out) - i)] * 0.6 * math.exp(-((start - 2.2) / 1.2) ** 2)
    return room(out, 5.0, 0.2, 106)


# ---------------------------------------------------------------- the opera of July in the Villa

def voice(t, pitch_curve, vowel=(800, 1150, 2900), vibrato=5.6):
    """A singing voice on an 'a': a pulse at the pitch of the curve, with vibrato, through three formants."""
    f0 = pitch_curve * (1 + 0.012 * np.sin(2 * np.pi * vibrato * t))
    phase = np.cumsum(f0) / RATE
    pulse = sum(np.sin(2 * np.pi * k * phase) / k ** 1.2 for k in range(1, 18))
    out = np.zeros(len(t))
    for f, bw, g in zip(vowel, (90, 110, 180), (1.0, 0.7, 0.35)):
        out += band(pulse, f - bw * 2, f + bw * 2) * g
    return out


@sound("events", group="opera_aria")
def opera_aria_1():
    """A piece in three phrases: the strings hold the chords, the voice rises over them and comes down, the town claps at the end."""
    long = 26.0
    t = time(long)
    chords = [(220, 277.2, 329.6), (196, 246.9, 293.7), (174.6, 220, 261.6), (196, 246.9, 329.6)]  # A, G, F, G: ours
    strings = np.zeros(len(t))
    for k, chord in enumerate(chords * 2):
        s0, s1 = k * long / 8, (k + 1) * long / 8
        env = np.clip((t - s0) / 0.6, 0, 1) * np.clip((s1 - t) / 0.6, 0, 1)
        for f in chord:
            for h, g in ((1, 1.0), (2, 0.4), (3, 0.2)):
                strings += np.sin(2 * np.pi * f * h * t + h) * g * env * (1 + 0.05 * np.sin(2 * np.pi * 4.8 * t))
    strings = band(strings, 120, 3000) * 0.25
    notes = [440, 494, 523, 587, 659, 587, 523, 494, 440, 523, 659, 784, 740, 659, 587, 659]
    step = (long - 4) / len(notes)
    curve = np.full(len(t), 440.0)
    for k, n in enumerate(notes):
        a = int((1 + k * step) * RATE)
        curve[a:] = n
    curve = np.convolve(curve, np.ones(2000) / 2000, mode="same")  # the voice slides from note to note
    sing = voice(t, curve) * np.clip((t - 1) / 0.5, 0, 1) * np.clip((long - 3.2 - t) / 0.8, 0, 1)
    out = strings + sing * 0.55
    r = rng(201)
    clap = np.zeros(len(t))
    for _ in range(900):
        at_ = r.uniform(long - 3, long - 0.2)
        i = int(at_ * RATE)
        c = band(noise(400, int(at_ * 1000)), 800, 5000) * np.exp(-np.arange(400) / 60)
        clap[i:i + 400] += c[:max(0, len(clap) - i)] * r.uniform(0.2, 0.6)
    return room(out + clap * 0.5, long, 0.5, 202)


# ---------------------------------------------------------------- what the town sounds like: the sea on the walls, the mills, the stadium

@sound("world", group="onde_mura")
def onde_mura_1():
    """A wave of the maestrale against the Mura di Tramontana: the swell that comes, the blow on the stone, the spray that falls back."""
    t = time(4.0)
    come = band(noise(len(t), 301), 80, 900) * np.clip(t / 1.2, 0, 1) * np.exp(-np.clip(t - 1.2, 0, None) / 0.25)
    blow = band(noise(len(t), 302), 60, 2500) * np.exp(-np.clip(t - 1.2, 0, None) / 0.35) * (t >= 1.2)
    fall = band(noise(len(t), 303), 1500, 9000) * np.exp(-np.clip(t - 1.4, 0, None) / 0.9) * (t >= 1.4) * 0.5
    return room(come * 0.6 + blow * 1.2 + fall, 4.0, 0.3, 304)


@sound("world", group="mulino_pale")
def mulino_pale_1():
    """The sails of a mill of the salt pans in the wind: the wood of the shaft that creaks, the cloth that beats as each sail goes by."""
    t = time(5.0)
    creak = np.zeros(len(t))
    for k, start in enumerate((0.3, 2.6)):
        s = time(0.9)
        f = 180 + 60 * np.sin(2 * np.pi * 1.3 * s + k)
        c = np.sin(2 * np.pi * np.cumsum(f) / RATE) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 37 * s))) * np.sin(np.pi * s / 0.9)
        i = int(start * RATE)
        creak[i:i + len(c)] += band(c, 150, 2400) * 0.5
    swish = band(noise(len(t), 305), 200, 1500) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.8 * t) ** 8)
    return room(creak + swish * 0.5, 5.0, 0.25, 306)


@sound("world", group="stadio_cori")
def stadio_cori_1():
    """The stadium on a Sunday, from the streets round it: the roar of the stands, the hands that keep time, a chant without words."""
    t = time(8.0)
    roar = band(noise(len(t), 307), 150, 2200) * (0.6 + 0.4 * np.sin(2 * np.pi * 0.11 * t))
    claps = np.zeros(len(t))
    for k in range(int(8.0 / 0.5)):
        i = int(k * 0.5 * RATE)
        c = band(noise(1800, 308 + k), 600, 4000) * np.exp(-np.arange(1800) / 300)
        claps[i:i + 1800] += c[:max(0, len(claps) - i)]
    melody = np.full(len(t), 220.0)
    for k, n in enumerate((220, 220, 247, 262, 247, 220, 196, 220)):
        melody[int(k * RATE):] = n
    chant = sum(np.sin(2 * np.pi * h * np.cumsum(melody * (1 + 0.004 * r)) / RATE) / h for h in (1, 2, 3) for r in (-1, 0, 1))
    return room(roar * 0.7 + claps * 0.4 + band(chant, 150, 1800) * 0.35, 8.0, 0.6, 309)


# ---------------------------------------------------------------- the evening of the shops (phase 22)

@sound("usi", group="campanello_molla")
def campanello_molla_1():
    """The bell on a spring at the hatch of the baker: it is struck once and goes on trembling."""
    t = time(1.6)
    out = np.zeros(len(t))
    for k in range(7):
        u = np.maximum(0, t - k * 0.09)
        out += ring(u, [2210, 3370, 5120], [0.5, 0.3, 0.16], [1, 0.5, 0.25]) * (t >= k * 0.09) * 0.75 ** k
    return room(out + band(noise(len(t), 801), 2500, 9000) * np.exp(-t / 0.004) * 0.6, 0.8, 0.2, 802)


@sound("usi", group="scopa_strada")
def scopa_strada_1():
    """A straw broom on the paving: three strokes, the last one longer."""
    t = time(2.1)
    out = np.zeros(len(t))
    for start, long, loud in ((0.0, 0.42, 0.9), (0.62, 0.42, 1.0), (1.24, 0.7, 0.85)):
        u = (t - start) / long
        out += band(noise(len(t), 811 + int(start * 10)), 1400, 7800) * np.where((u > 0) & (u < 1), np.sin(np.pi * np.clip(u, 0, 1)) ** 1.6 * (0.7 + 0.3 * np.sin(2 * np.pi * 31 * t)), 0) * loud
    return room(out, 0.4, 0.2, 812)


@sound("usi", group="freccetta")
def freccetta_1():
    """A dart in the sisal: a dull tap, the shaft that quivers."""
    t = time(0.35)
    return band(noise(len(t), 821), 200, 2600) * np.exp(-t / 0.012) + ring(t, [190, 410], [0.03, 0.02], [1, 0.5]) + np.sin(2 * np.pi * 128 * t + 3 * np.sin(2 * np.pi * 37 * t)) * np.exp(-t / 0.07) * 0.25


@sound("usi", group="freccetta")
def freccetta_2():
    t = time(0.35)
    return band(noise(len(t), 823), 240, 3100) * np.exp(-t / 0.010) + ring(t, [214, 455], [0.028, 0.02], [1, 0.5]) + np.sin(2 * np.pi * 141 * t + 3 * np.sin(2 * np.pi * 41 * t)) * np.exp(-t / 0.06) * 0.25


@sound("usi", group="varco_allarme")
def varco_allarme_1():
    """The gate at the exit of a shop that has something against somebody: five beeps."""
    t = time(1.5)
    on = (t % 0.28 < 0.15) & (t < 1.36)
    return room(np.sin(2 * np.pi * 1960 * t) * on * 0.8 + np.sin(2 * np.pi * 2940 * t) * on * 0.3, 0.5, 0.25, 831)


@sound("usi", group="cassa_registratore")
def cassa_registratore_1():
    """An old till: the keys, the drawer, its bell, the coins."""
    t = time(1.2)
    out = sum(band(noise(len(t), 841 + k), 900, 5200) * np.exp(-np.maximum(0, t - s) / 0.012) * (t >= s) for k, s in enumerate((0.0, 0.11, 0.2)))
    u = np.maximum(0, t - 0.34)
    out = out + ring(u, [2640, 3960, 5280], [0.35, 0.2, 0.12], [1, 0.5, 0.3]) * (t >= 0.34)
    for k, s in enumerate((0.52, 0.58, 0.67, 0.71, 0.8)):
        v = np.maximum(0, t - s)
        out = out + ring(v, [4100 + 370 * k, 6400 + 210 * k], [0.05, 0.03], [0.4, 0.25]) * (t >= s)
    return room(out, 0.4, 0.15, 842)


def plucked(t, start, pitch, long, bright=0.5):
    """A string that is plucked: its harmonics, the high ones gone first."""
    u = np.maximum(0, t - start)
    return sum(np.sin(2 * np.pi * pitch * h * u) * np.exp(-u * (1.2 + h * 1.5) / long) * bright ** (h - 1) for h in range(1, 7)) * (t >= start)


def drum(t, start, seed, kind):
    u = np.maximum(0, t - start)
    on = t >= start
    if kind == "cassa":
        return np.sin(2 * np.pi * (52 * u + 5.4 * (1 - np.exp(-u / 0.035)))) * np.exp(-u / 0.13) * on
    if kind == "rullante":
        return (band(noise(len(t), seed), 900, 6500) * np.exp(-u / 0.07) * 0.6 + np.sin(2 * np.pi * 186 * u) * np.exp(-u / 0.05) * 0.5) * on
    return band(noise(len(t), seed), 6500, 14000) * np.exp(-u / 0.03) * 0.3 * on


@sound("usi", group="band_pub")
def band_pub_1():
    """Sixteen bars of a guitar, a bass and brushes at a pub, a blues in E of our own; it goes round without a seam."""
    beat = 60 / 112
    long = beat * 4 * 12
    t = time(long)
    out = np.zeros(len(t))
    roots = [82.4, 82.4, 82.4, 82.4, 110, 110, 82.4, 82.4, 123.5, 110, 82.4, 123.5]
    for bar, root in enumerate(roots):
        s = bar * beat * 4
        for k, m in enumerate((1, 1.26, 1.5, 1.68, 1.78, 1.68, 1.5, 1.26)):  # the walking bass
            if k % 2 == 0:
                out += plucked(t, s + k * beat / 2, root * m / 2 * 1, 1.4, 0.35) * 0.9
            out += plucked(t, s + (k + (0.16 if k % 2 else 0)) * beat / 2, root * m * 2, 0.7, 0.62) * (0.34 if k % 2 else 0.5)
        for k in range(4):
            out += drum(t, s + k * beat, 850 + bar, "cassa" if k % 2 == 0 else "rullante") * (0.8 if k % 2 == 0 else 0.5)
            out += drum(t, s + k * beat, 870 + bar * 4 + k, "piatto") + drum(t, s + (k + 0.66) * beat, 930 + bar * 4 + k, "piatto") * 0.7
        for k, (when, m) in enumerate(((0.5, 6), (1.16, 7.1), (1.66, 6), (2.5, 5.05), (3.16, 4.75), (3.66, 4))[:6 if bar % 4 != 3 else 3]):  # the guitar that answers
            out += plucked(t, s + when * beat, root * m if root < 100 else root * m * 0.75, 0.9, 0.7) * 0.3 * (1 if bar % 2 else 0.5)
    return np.tanh(out * 0.5)


@sound("usi", group="disco_battito")
def disco_battito_1():
    """Eight bars at a hundred and twenty-four, four on the floor, heard from the sand: ours, and only what goes through the air."""
    beat = 60 / 124
    long = beat * 4 * 8
    t = time(long)
    out = np.zeros(len(t))
    for k in range(32):
        out += drum(t, k * beat, 0, "cassa") * 1.3
        out += drum(t, (k + 0.5) * beat, 1000 + k, "piatto") * 0.9
        if k % 2 == 1:
            out += drum(t, k * beat, 1100 + k, "rullante") * 0.45
    pump = 0.25 + 0.75 * np.clip((t % beat) / beat * 1.6, 0, 1)
    saw = lambda f: sum(np.sin(2 * np.pi * f * h * t) / h for h in range(1, 9))  # noqa: E731
    chords = [(220, 261.6, 329.6), (174.6, 220, 261.6), (261.6, 329.6, 392), (196, 246.9, 293.7)]
    for b in range(8):
        on = (t >= b * beat * 4) & (t < (b + 1) * beat * 4)
        c = chords[b % 4]
        out += np.where(on, saw(c[0] / 4) * 0.42 * pump, 0)
        pad = sum(saw(f) for f in c) * 0.07 * pump
        out += np.where(on, band(pad, 200, 2600), 0)
        for k in range(16):  # a little figure over it
            s = b * beat * 4 + k * beat / 4
            if k in (0, 3, 6, 8, 11, 14):
                out += plucked(t, s, c[(k * 5 + b) % 3] * 4, 0.35, 0.55) * 0.22
    return np.tanh(out * 0.55)


# ---------------------------------------------------------------- writing

def pack(name, x, path):
    x = np.asarray(x, np.float64)
    if name not in LOOPS:  # a loop has no beginning and no end to soften
        x = soft(x)
    x = x / np.max(np.abs(x)) * 0.89
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with tempfile.TemporaryDirectory() as folder:
        raw = os.path.join(folder, name + ".wav")
        with wave.open(raw, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes((x * 32767).astype("<i2").tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", raw, "-c:a", "libvorbis", "-q:a", "4", "-ac", "1", path], check=True)


def table():
    """sounds.json: one event for each group, with its variants; what is heard from afar is streamed or not by its length. The entries other tools write
    (the music of tools/gen_musica.py) stay as they are."""
    try:
        with open(TABLE, encoding="utf-8") as f:
            out = json.load(f)
    except (OSError, ValueError):
        out = {}
    for group in {g for _, g, _ in MADE.values()}:
        out.pop(group, None)
    out["gabbiano"] = {"subtitle": "subtitles.trapani_mafia.gabbiano", "sounds": ["trapani_mafia:fauna/gabbiano%d" % k for k in range(1, 5)]}
    for name, (feature, group, _) in MADE.items():
        entry = out.setdefault(group, {"subtitle": "subtitles.trapani_mafia." + group, "sounds": []})
        reach = REACH.get(group)
        entry["sounds"].append("trapani_mafia:%s/%s" % (feature, name) if reach is None else {"name": "trapani_mafia:%s/%s" % (feature, name), "attenuation_distance": reach})
    with open(TABLE, "w", encoding="utf-8", newline="\n") as f:
        json.dump(out, f, ensure_ascii=False, indent=2)
        f.write("\n")


# ---------------------------------------------------------------- the engines (phase 16), loops the game plays on and on

LOOPS = {"band_pub_1", "disco_battito_1", "motore_motorino_1", "motore_monopattino_1", "motore_utilitaria_1", "motore_motocarro_1", "motore_autobus_1", "motore_trattore_1", "motore_blindato_1", "motore_cingolato_1", "motore_modellino_1"}


def engine(seconds, firing, harmonics, rough, low, high, seed, beat=0.0, clatter=0.0):
    """An engine that turns over at a pace: a whole number of firings in the loop, so it joins with itself; the harmonics of the exhaust, the noise of
    the intake made periodic by the filter, a beat on each firing (beat 0 even, 1 a clear putt-putt) and, for the diesel, the clatter of the injectors."""
    n = int(RATE * seconds)
    t = np.arange(n) / RATE
    f = round(firing * seconds) / seconds
    tone = sum(g * np.sin(2 * np.pi * f * h * t + 0.7 * h) for h, g in harmonics)
    pulse = (0.5 + 0.5 * np.cos(2 * np.pi * f * t)) ** 3
    air = band(noise(n, seed), low, high)
    air /= np.max(np.abs(air))
    out = tone / np.max(np.abs(tone)) * (1 - beat + beat * pulse) + rough * air * (1 - 0.5 * beat + 0.5 * beat * pulse)
    if clatter:
        tick = (0.5 + 0.5 * np.cos(2 * np.pi * 4 * f * t)) ** 12
        out += clatter * band(noise(n, seed + 1), 1800, 6500) / 3 * tick
    return out


@sound("vehicles", group="motore_motorino")
def motore_motorino_1():
    """The scooter: a two-stroke that buzzes, the odd harmonics strong, a hiss of air."""
    return engine(1.0, 96, [(1, 1.0), (2, 0.45), (3, 0.62), (4, 0.22), (5, 0.38), (7, 0.18)], 0.28, 700, 5200, 401, beat=0.25)


@sound("provincia", group="radio_ficodindia")
def radio_ficodindia_1():
    """The jingle of «Radio Ficodindia» (phase 20 [PV-13]): the dial that finds the station through the hiss, then five notes plucked in thirds as on a mandolin, the
    last one held with its tremolo, a tambourine on the beat; the voice of a small loudspeaker."""
    t = time(3.4)
    out = np.zeros(len(t))
    # the hiss of the dial, with a whistle that slides on to the station
    n = int(RATE * 0.7)
    s = np.arange(n) / RATE
    hiss = band(noise(n, 611), 700, 5200) * 0.28 * np.exp(-(s - 0.25) ** 2 / 0.06)
    slide = np.sin(2 * np.pi * np.cumsum(1500 - 1300 * np.minimum(1, s / 0.55)) / RATE) * 0.07 * np.minimum(1, (0.7 - s) / 0.1)
    out[:n] += hiss + slide
    # the tune: E G A, down to E, up and held
    for k, (start, f, long) in enumerate(((0.75, 659.3, 0.5), (0.98, 784.0, 0.5), (1.21, 880.0, 0.6), (1.6, 784.0, 0.45), (1.83, 987.8, 1.4))):
        for g, loud in ((f, 1.0), (f * 0.8, 0.55)):
            strokes = [0.0] if k < 4 else [j * 0.085 for j in range(13)]
            for j, late in enumerate(strokes):
                m = int(RATE * min(long, 0.55))
                q = np.arange(m) / RATE
                pluck = sum(np.sin(2 * np.pi * g * h * q) * np.exp(-q * (5 + 3.4 * h)) / h ** 1.15 for h in range(1, 8))
                i = int((start + late) * RATE)
                part = pluck * loud * 0.22 * (1 if k < 4 else 0.62 * (1 - j / 17))
                out[i:i + m] += part[:max(0, len(out) - i)]
    # the tambourine
    for start in (0.75, 1.21, 1.6, 1.83, 2.29):
        m = int(RATE * 0.16)
        q = np.arange(m) / RATE
        i = int(start * RATE)
        out[i:i + m] += band(noise(m, 620 + int(start * 10)), 4200, 9500) * np.exp(-q / 0.035) * 0.2
    return room(band(out, 220, 7000), 0.7, 0.06, 612)


@sound("vehicles", group="motore_monopattino")
def motore_monopattino_1():
    """The electric scooter: the thin whine of a small motor in the wheel, the rubber on the ground."""
    return engine(2.0, 236, [(1, 0.8), (2, 1.0), (3, 0.24), (4, 0.3), (6, 0.08)], 0.22, 300, 2600, 407) * 0.5


@sound("vehicles", group="motore_utilitaria")
def motore_utilitaria_1():
    """The small car: a four-cylinder that hums round, low, even."""
    return engine(1.0, 34, [(1, 1.0), (2, 0.6), (3, 0.3), (4, 0.22), (6, 0.1)], 0.16, 90, 1200, 402, beat=0.15)


@sound("vehicles", group="motore_motocarro")
def motore_motocarro_1():
    """The three-wheeler of the street vendor: one cylinder, the putt-putt that everybody in Sicily knows."""
    return engine(1.0, 22, [(1, 1.0), (2, 0.7), (3, 0.5), (5, 0.3), (8, 0.12)], 0.3, 300, 3800, 403, beat=0.75)


@sound("vehicles", group="motore_autobus")
def motore_autobus_1():
    """The city bus: a diesel that rumbles low, with the clatter of the injectors over it."""
    return engine(2.0, 19, [(1, 1.0), (2, 0.85), (3, 0.5), (4, 0.4), (6, 0.18)], 0.3, 50, 650, 404, beat=0.3, clatter=0.35)


@sound("vehicles", group="motore_trattore")
def motore_trattore_1():
    """The tractor of the vineyards: an old diesel of three cylinders that thumps slowly, each blow apart, with the rattle of its injectors."""
    return engine(2.0, 13, [(1, 1.0), (2, 0.9), (3, 0.62), (4, 0.36), (6, 0.24), (9, 0.1)], 0.34, 60, 900, 417, beat=0.86, clatter=0.55)


@sound("vehicles", group="motore_blindato")
def motore_blindato_1():
    """The heavy wheeled one (phase 28 [FA-42]): a big slow diesel shut in a box, its hum in the sheets, the turbine a thin whistle over it."""
    base = engine(2.0, 16, [(1, 1.0), (2, 0.95), (3, 0.55), (4, 0.46), (6, 0.3), (8, 0.14)], 0.3, 45, 560, 431, beat=0.35, clatter=0.3)
    t = np.arange(len(base)) / RATE
    return base + 0.035 * np.sin(2 * np.pi * 1310 * t) * (1 + 0.3 * np.sin(2 * np.pi * 2 * t)) + 0.05 * np.sin(2 * np.pi * 88 * t)


@sound("vehicles", group="motore_cingolato")
def motore_cingolato_1():
    """The tracked one (phase 28 [FA-44]): the same diesel, deeper, and over it the links that fall one after the other on the wheels, and now and then the squeak of a pin that wants oil."""
    base = engine(2.0, 14, [(1, 1.0), (2, 0.9), (3, 0.6), (4, 0.42), (6, 0.24)], 0.32, 45, 520, 433, beat=0.45, clatter=0.25)
    n = len(base)
    t = np.arange(n) / RATE
    clank = np.zeros(n)
    m = int(RATE * 0.11)
    q = np.arange(m) / RATE
    for k in range(18):  # nine links a second, none quite as the one before
        i = int(k / 18 * n)
        hit = (sum(np.sin(2 * np.pi * f * (1 + 0.03 * ((k * 7) % 5 - 2)) * q) * np.exp(-q * d) * g for f, d, g in ((430, 60, 0.5), (1120, 85, 0.32), (2270, 120, 0.16))) + band(noise(m, 440 + k), 500, 4200) * np.exp(-q / 0.012) * 0.5) * (0.75 + 0.25 * ((k * 5) % 4) / 3)
        clank[(i + np.arange(m)) % n] += hit
    squeak = np.zeros(n)
    for start, f, long in ((0.32, 1720, 0.16), (1.28, 1910, 0.12), (1.52, 1660, 0.2)):
        w = int(RATE * long)
        q = np.arange(w) / RATE
        i = int(start * RATE)
        squeak[(i + np.arange(w)) % n] += np.sin(2 * np.pi * np.cumsum(f * (1 + 0.09 * np.sin(np.pi * q / long))) / RATE) * np.sin(np.pi * q / long) ** 2 * 0.16
    return base * 0.8 + clank * 0.5 + squeak + 0 * t


@sound("personaggi", group="campanaccio")
def campanaccio_1():
    """The bell of a ewe: a box of beaten sheet, a clank that dies at once, and a second lighter knock."""
    return cowbell(0)


@sound("personaggi", group="campanaccio")
def campanaccio_2():
    return cowbell(1)


@sound("personaggi", group="campanaccio")
def campanaccio_3():
    return cowbell(2)


@sound("personaggi", group="abbaio")
def abbaio_1():
    """The dog of the sheepfold: two deep barks, the second a little higher."""
    return bark((0.0, 0.34), 205)


@sound("personaggi", group="abbaio")
def abbaio_2():
    return bark((0.0, 0.27, 0.62), 190)


def whimper(seed, notes):
    """A dog that is afraid: some short high tones that slide down, through the nose. {@code notes} are (when, how high, how long)."""
    n = int(RATE * (max(a + c for a, _, c in notes) + 0.25))
    t, out, rng = np.arange(n) / RATE, np.zeros(n), np.random.default_rng(seed)
    for at, high, long in notes:
        u = (t - at) / long
        inside = (u >= 0) & (u <= 1)
        pitch = high * (1.12 - 0.34 * np.clip(u, 0, 1) + 0.03 * np.sin(2 * np.pi * 7 * t))
        phase = 2 * np.pi * np.cumsum(pitch) / RATE
        voice = np.sin(phase) + 0.42 * np.sin(2 * phase + 0.4) + 0.12 * np.sin(3 * phase)
        out += np.where(inside, np.sin(np.pi * np.clip(u, 0, 1)) ** 0.7 * voice, 0)
    out += 0.02 * rng.normal(size=n) * np.abs(out)
    return out / np.max(np.abs(out)) * 0.6


@sound("silvestro", group="guaito")
def guaito_1():
    """The dog in the corner (phase 31): made from nothing."""
    return whimper(3391, ((0.02, 880, 0.3), (0.44, 980, 0.22), (0.78, 820, 0.42)))


@sound("silvestro", group="guaito")
def guaito_2():
    return whimper(3392, ((0.02, 1010, 0.2), (0.3, 930, 0.5)))


@sound("provincia", group="sacco_sabbia")
def sacco_sabbia_1():
    """A sandbag that lands on another: a dull thud, and the sand that settles in the jute."""
    return sandbag(0)


@sound("provincia", group="sacco_sabbia")
def sacco_sabbia_2():
    return sandbag(1)


def sandbag(k):
    t = time(0.42)
    thud = np.sin(2 * np.pi * np.cumsum(92 - 8 * k + 60 * np.exp(-t * 60)) / RATE) * np.exp(-t * 24) * np.minimum(1, t * 500)
    settle = band(noise(len(t), 701 + k), 900, 4200) * np.minimum(1, t * 90) * np.exp(-t * (11 + 3 * k))
    return thud + 0.42 * settle + 0.5 * band(noise(len(t), 711 + k), 120, 520) * np.exp(-t * 30)


@sound("provincia", group="ruote_acqua")
def ruote_acqua_1():
    """Wheels through a street under water: the wave that opens before them, and the drops that fall back."""
    return wade(0)


@sound("provincia", group="ruote_acqua")
def ruote_acqua_2():
    return wade(1)


def wade(k):
    t = time(1.0)
    swell = np.sin(np.pi * np.minimum(1, t / (0.62 + 0.12 * k))) ** 1.4 * np.exp(-np.maximum(0, t - 0.35) * 3)
    wave = band(noise(len(t), 721 + k), 260, 2600) * swell
    drops = np.zeros(len(t))
    r = rng(731 + k)
    for start in np.sort(r.uniform(0.2, 0.9, 16)):
        u = np.maximum(0, t - start)
        drops += (t >= start) * np.sin(2 * np.pi * (r.uniform(900, 2100) + 900 * u) * u) * np.exp(-u * 60) * r.uniform(0.1, 0.35)
    return wave + drops


@sound("provincia", group="fuoco_crepitio")
def fuoco_crepitio_1():
    """Dry grass and bushes that burn: a low breath that comes and goes, and over it the snaps, near and far."""
    return blaze(0)


@sound("provincia", group="fuoco_crepitio")
def fuoco_crepitio_2():
    return blaze(1)


def blaze(k):
    t = time(2.4)
    r = rng(761 + k)
    breath = band(noise(len(t), 771 + k), 90, 620) * (0.6 + 0.25 * np.sin(2 * np.pi * 0.8 * t + k) + 0.15 * np.sin(2 * np.pi * 2.3 * t))
    snaps = np.zeros(len(t))
    for start in np.sort(r.uniform(0, 2.3, 46)):
        u = np.maximum(0, t - start)
        snaps += (t >= start) * band(noise(len(t), int(start * 9000) + k), 1400, 7200) * np.exp(-u * r.uniform(170, 520)) * r.uniform(0.4, 2.6)
    edge = np.minimum(1, np.minimum(t, 2.4 - t) * 8)
    return (0.55 * breath + snaps) * edge


@sound("provincia", group="flabello_colpo")
def flabello_colpo_1():
    """The beater comes down flat on the grass: rubber on the ground, the sparks that hiss."""
    return beat(0)


@sound("provincia", group="flabello_colpo")
def flabello_colpo_2():
    return beat(1)


@sound("provincia", group="calcinacci")
def calcinacci_1():
    """A bucket of rubble: pieces of tufa and tile that knock on each other, the dust behind them."""
    return rubble(0, 0.7, 16)


@sound("provincia", group="calcinacci")
def calcinacci_2():
    return rubble(1, 0.7, 18)


@sound("provincia", group="calcinacci_cassone")
def calcinacci_cassone_1():
    """A bucket emptied into the skip: the same pieces on the iron, that rings under them."""
    return rubble(2, 1.3, 34, 1)


@sound("provincia", group="calcinacci_cassone")
def calcinacci_cassone_2():
    return rubble(3, 1.3, 38, 1)


def rubble(k, long, many, iron=0):
    t = time(long)
    r = rng(811 + k)
    out = band(noise(len(t), 821 + k), 300, 2600) * np.exp(-((t - long * 0.3) / (long * 0.28)) ** 2) * 0.35
    for start in np.sort(r.beta(1.6, 2.6, many)) * long * 0.8:
        u = np.maximum(0, t - start)
        on, pitch, loud = t >= start, r.uniform(420, 1900), r.uniform(0.3, 1.2)
        # a stone: a short thud with a note of its own; on the iron a longer one, lower
        out += on * loud * (0.7 * band(noise(len(t), int(start * 8000) + 31 * k), 500, 5200) * np.exp(-u * 95) + 0.45 * np.sin(2 * np.pi * pitch * u) * np.exp(-u * 70))
        if iron:
            for n, partial in enumerate((1, 2.31, 3.87)):
                out += on * loud * 0.16 / (n + 1) * np.sin(2 * np.pi * (168 + 14 * k) * partial * u) * np.exp(-u * (9 + 5 * n))
    return out * np.minimum(1, (long - t) * 14)


def beat(k):
    t = time(0.36)
    slap = band(noise(len(t), 781 + k), 180, 1500) * np.exp(-t * 34) * np.minimum(1, t * 900)
    hiss = 0.35 * band(noise(len(t), 791 + k), 3000, 8000) * np.minimum(1, t * 60) * np.exp(-t * 13)
    return slap + hiss + 0.6 * np.sin(2 * np.pi * (120 - 10 * k) * t) * np.exp(-t * 40)


@sound("provincia", group="elicottero_aib")
def elicottero_aib_1():
    """The blades of a light helicopter: a soft thump eighteen times a second, the whine of the turbine over it."""
    t = time(1.0)
    beat_ = 18.0
    phase = (t * beat_) % 1
    thump = np.exp(-phase * 7) * (np.sin(2 * np.pi * 74 * t) + 0.6 * band(noise(len(t), 801), 90, 420))
    whine = 0.12 * np.sin(2 * np.pi * 1180 * t) + 0.07 * np.sin(2 * np.pi * 2360 * t) + 0.12 * band(noise(len(t), 802), 900, 3600)
    edge = np.minimum(1, np.minimum(t, 1.0 - t) * 14)
    return (thump + whine) * edge


@sound("provincia", group="anfibio_aib")
def anfibio_aib_1():
    """Two turboprops low over the hill: the drone of the propellers a little out of step."""
    t = time(1.8)
    drone = sum(g * np.sin(2 * np.pi * h * 46 * t) + 0.8 * g * np.sin(2 * np.pi * h * 47.3 * t) for h, g in ((1, 1.0), (2, 0.8), (3, 0.55), (4, 0.3), (6, 0.2), (8, 0.1)))
    air = 0.5 * band(noise(len(t), 811), 200, 1800)
    edge = np.minimum(1, np.minimum(t, 1.8 - t) * 5)
    return (drone + air) * edge


@sound("provincia", group="lancio_acqua")
def lancio_acqua_1():
    """Tons of water that fall on a hill: a rush, the blow, the rain that follows."""
    t = time(2.6)
    rush = band(noise(len(t), 821), 500, 5200) * np.minimum(1, t * 2.4) * np.exp(-np.maximum(0, t - 0.9) * 2.4)
    blow = 1.4 * band(noise(len(t), 822), 60, 500) * np.exp(-np.abs(t - 0.95) * 7)
    rain = 0.35 * band(noise(len(t), 823), 1800, 8000) * np.clip((t - 1.0) * 3, 0, 1) * np.exp(-np.maximum(0, t - 1.2) * 1.9)
    return rush + blow + rain


@sound("events", group="organo_concerto")
def organo_concerto_1():
    """An organ in a big church, a slow piece in four voices in a minor key, written for this: no music of anybody."""
    return organ(((50, 62, 65, 69), (50, 62, 67, 70), (45, 61, 64, 69), (50, 62, 65, 69), (46, 62, 65, 74), (43, 62, 67, 70), (45, 61, 64, 73), (38, 62, 66, 69)), 831, (0, 2, 3, 5, 3, 2, -1, 0))


@sound("events", group="organo_concerto")
def organo_concerto_2():
    """The same organ, for Advent: brighter, with the small pipes."""
    return organ(((48, 60, 64, 67), (53, 60, 65, 69), (55, 59, 62, 67), (48, 60, 64, 72), (45, 60, 64, 69), (50, 62, 65, 69), (55, 59, 65, 71), (48, 60, 64, 72)), 832, (4, 5, 7, 4, 0, 2, -1, 0), True)


def organ(chords, seed, tune, bright=False):
    step = 2.6
    t = time(step * len(chords) + 3)
    out = np.zeros(len(t))
    stops = ((1, 1.0), (2, 0.55), (3, 0.16), (4, 0.34), (6, 0.12), (8, 0.16)) if bright else ((0.5, 0.35), (1, 1.0), (2, 0.42), (3, 0.1), (4, 0.16))

    def pipe(note, start, long, loud):
        a, b = int(start * RATE), int(min(len(t), (start + long + 0.12) * RATE))
        u = np.arange(b - a) / RATE
        f = 440 * 2 ** ((note - 69) / 12)
        body = np.minimum(1, u / 0.07) * np.minimum(1, np.maximum(0, long + 0.1 - u) / 0.1)
        waver = 0.0016 * np.sin(2 * np.pi * 4.6 * u + note)
        x = sum(g * np.sin(2 * np.pi * f * h * (u + waver / 5) + h) for h, g in stops if f * h < 7000)
        breath = 0.05 * np.random.default_rng(seed + note + a).normal(0, 1, len(u)) * np.exp(-u * 22)
        out[a:b] += loud * body * (x + breath)
    for n, chord in enumerate(chords):
        for k, note in enumerate(chord):
            pipe(note, n * step, step, 0.5 if k == 0 else 0.26)
        for j in range(4):  # above, a voice that walks
            pipe(chord[3] + (12 if bright else 0) + (0, 2, tune[n] % 5, -1)[j] * (1 if j else 0), n * step + j * step / 4, step / 4, 0.3)
    tail = np.random.default_rng(seed).normal(0, 1, int(RATE * 2.6)) * np.exp(-np.arange(int(RATE * 2.6)) / RATE * 2.3)  # the stone vaults
    tail = band(tail, 90, 3600)
    n = len(out) + len(tail)
    wet = np.fft.irfft(np.fft.rfft(out, n) * np.fft.rfft(tail, n), n)[:len(out)]
    x = out / np.max(np.abs(out)) + 0.75 * wet / np.max(np.abs(wet))
    return x * np.minimum(1, (t[-1] - t) / 1.5)


@sound("vehicles", group="sirena_pompieri")
def sirena_pompieri_1():
    """The two notes of the fire brigade, one after the other, from a horn: it goes round without a seam."""
    t = time(2.4)
    note = np.where((t % 1.2) < 0.6, 392.0, 523.3)
    note = np.convolve(note, np.ones(int(RATE * 0.02)) / int(RATE * 0.02), "same")
    phase = 2 * np.pi * np.cumsum(note) / RATE
    horn = sum(g * np.sin(h * phase + h * 0.3) for h, g in ((1, 1.0), (2, 0.72), (3, 0.6), (4, 0.34), (5, 0.26), (7, 0.12)))
    breath = 0.05 * band(noise(len(t), 881), 600, 4000)
    edge = np.minimum(1, np.minimum(t, t[-1] - t) / 0.012)
    return (np.tanh(horn * 0.9) + breath) * edge


@sound("provincia", group="miagolio")
def miagolio_1():
    return meow(0.75, 620, 0)


@sound("provincia", group="miagolio")
def miagolio_2():
    return meow(1.05, 540, 1)


def meow(long, low, k):
    """A voice that opens and closes again: the pitch goes up and comes down, the mouth with it."""
    t = time(long)
    u = t / long
    pitch = low * (1 + 0.5 * np.sin(np.pi * np.minimum(1, u * 1.15)) - 0.18 * u) * (1 + 0.012 * np.sin(2 * np.pi * 7 * t))
    phase = 2 * np.pi * np.cumsum(pitch) / RATE
    mouth = np.sin(np.pi * np.minimum(1, u * 1.05)) ** 0.7
    voice = sum(g * np.sin(h * phase) * (mouth ** p) for h, g, p in ((1, 1.0, 0.2), (2, 0.8, 0.8), (3, 0.62, 1.4), (4, 0.3, 2.0), (5, 0.18, 2.6)))
    breath = 0.05 * band(noise(len(t), 911 + k), 1200, 5200) * mouth
    return (voice + breath) * np.minimum(1, t / 0.05) * np.minimum(1, (long - t) / 0.16)


@sound("vehicles", group="gong_caserma")
def gong_caserma_1():
    """The three strokes that call the crew down."""
    t = time(2.6)
    out = np.zeros(len(t))
    for n, (start, base) in enumerate(((0.0, 311), (0.42, 392), (0.84, 466))):
        u = np.maximum(0, t - start)
        out += (t >= start) * sum(g * np.sin(2 * np.pi * base * r * u) * np.exp(-u * d) for r, g, d in ((1, 1.0, 2.2), (2.0, 0.5, 3.6), (2.98, 0.32, 5.2), (4.2, 0.16, 8)))
    return out


@sound("vehicles", group="braccio_idraulico")
def braccio_idraulico_1():
    """The oil that moves a ladder or a crane (phase 26 [VF-5]): the pump that takes the load, its whine, the valve that lets go at the end."""
    t = time(3.0)
    load = np.interp(t, [0, 0.35, 2.4, 2.7, 3.0], [0.2, 1.0, 0.95, 0.3, 0.1])
    pump = 2 * np.pi * np.cumsum(118 + 46 * load) / RATE
    motor = (np.sin(pump) * 0.5 + np.sin(2.02 * pump) * 0.35 + np.sin(5 * pump) * 0.14) * (0.4 + 0.6 * load)
    whine = np.sin(2 * np.pi * np.cumsum(620 + 210 * load + 8 * np.sin(2 * np.pi * 5.5 * t)) / RATE) * 0.16 * load
    oil = band(noise(len(t), 921), 900, 4200) * 0.10 * load
    valve = band(noise(len(t), 922), 1800, 7000) * np.where(t > 2.45, np.exp(-(t - 2.45) * 9), 0) * 0.5
    return soft(motor + whine + oil + valve, 0.08, 0.12)


@sound("provincia")
def filo_diamantato_1():
    """A wire set with diamonds that saws rock (phase 20 [PV-23]): the motor low, the whine that goes up and down with the load, the hiss of the beads, the water that runs down."""
    t = time(5.0)
    load = 0.75 + 0.12 * np.sin(2 * np.pi * 0.6 * t) + 0.08 * np.sin(2 * np.pi * 1.7 * t + 1)
    turn = 2 * np.pi * np.cumsum(74 + 5 * load) / RATE
    motor = np.sin(turn) * 0.34 + np.sin(2 * turn) * 0.24 + np.sin(4.02 * turn) * 0.12
    whine = sum(g * np.sin(2 * np.pi * np.cumsum(880 * r * (0.94 + 0.08 * load) + 6 * np.sin(2 * np.pi * 7 * t)) / RATE) for r, g in ((1, 0.12), (1.51, 0.07), (2.03, 0.05)))
    hiss = band(noise(len(t), 951), 2200, 8200) * (0.16 + 0.12 * np.maximum(0, np.sin(2 * np.pi * 23 * t))) * load
    water = band(noise(len(t), 952), 500, 1700) * 0.10
    return soft(motor + whine + hiss + water, 0.35, 0.35)


@sound("provincia")
def spruzzo_parete_1():
    """A short jet of a hose on a wall of stone: the hiss, the blow on the rock, the drops that run down."""
    t = time(0.9)
    jet = band(noise(len(t), 955), 1500, 7500) * np.interp(t, [0, 0.05, 0.3, 0.42, 0.9], [0, 1, 0.9, 0.12, 0])
    blow = band(noise(len(t), 956), 240, 1200) * np.interp(t, [0, 0.08, 0.34, 0.5, 0.9], [0, 0.8, 0.7, 0.2, 0])
    drops = band(noise(len(t), 957), 2600, 9000) * (np.sin(2 * np.pi * 31 * t * (1 + 0.4 * t)) > 0.86) * np.interp(t, [0, 0.3, 0.5, 0.9], [0, 0.2, 0.7, 0])
    return soft(jet * 0.6 + blow * 0.7 + drops, 0.02, 0.12)


def shear(seed, base):
    """The shears on the sheet of a car: the pump on the ground that strains, the steel that groans, and lets go."""
    t = time(2.4)
    strain = np.interp(t, [0, 0.3, 1.7, 1.75, 2.4], [0.3, 0.7, 1.0, 0.25, 0.2])
    pump = 2 * np.pi * np.cumsum(86 - 22 * strain) / RATE
    unit = (np.sign(np.sin(pump)) * 0.22 + np.sin(3 * pump) * 0.14) * 0.8
    creak = sum(g * np.sin(2 * np.pi * np.cumsum(base * r * (1 + 0.05 * np.sin(2 * np.pi * (3.1 + r) * t) - 0.12 * strain)) / RATE) for r, g in ((1, 0.5), (1.62, 0.34), (2.71, 0.24), (4.13, 0.12)))
    groan = creak * np.where(t < 1.7, np.clip((t - 0.3) * 1.3, 0, 1), 0) * (0.55 + 0.45 * np.sign(np.sin(2 * np.pi * 27 * t * (1 + 0.2 * t))))
    snap = ring(np.maximum(0, t - 1.7), [base * 2.2, base * 3.9, base * 6.1], [0.05, 0.03, 0.02], [0.9, 0.6, 0.4]) * (t >= 1.7) + band(noise(len(t), seed), 900, 8000) * np.where(t >= 1.7, np.exp(-(t - 1.7) * 60), 0) * 0.8
    return room(soft(band(unit, 40, 1800) + groan * 0.5 + snap, 0.03, 0.2), 0.8, 0.12, seed + 1)


@sound("provincia", group="cesoia_morsa")
def cesoia_morsa_1():
    return shear(931, 310)


@sound("provincia", group="cesoia_morsa")
def cesoia_morsa_2():
    return shear(941, 268)


@sound("provincia")
def allarme_aria():
    """The whistle of a bottle that is running out (phase 26 [VF-21]): a small bell struck without a pause, thin and high."""
    t = time(1.5)
    strokes = np.floor(t * 17)
    u = t - strokes / 17
    bell = ring(u, [2350, 3820, 5240, 7010], [0.10, 0.06, 0.05, 0.03], [1.0, 0.7, 0.5, 0.3])
    return soft(bell * (0.85 + 0.15 * np.sin(strokes * 2.4)), 0.01, 0.12)


def outboard(seed, pitch):
    """An outboard motor: the beats of the engine, the hum of the screw under water, the wash."""
    t = time(1.5)
    beat = np.zeros(len(t))
    for k, (n, g) in enumerate(((1, 1.0), (2, 0.62), (3, 0.42), (4, 0.3), (6, 0.16), (9, 0.08))):
        beat += g * np.sin(2 * np.pi * pitch * n * t + 0.7 * k + 0.35 * np.sin(2 * np.pi * 5.2 * t))
    beat = np.tanh(beat * 1.3) * (0.82 + 0.18 * np.sin(2 * np.pi * pitch / 4 * t))
    wash = band(noise(len(t), seed), 250, 2600) * (0.7 + 0.3 * band(noise(len(t), seed + 1), 2, 9))
    return soft(band(beat, 50, 2200) * 0.8 + wash * 0.5, 0.12, 0.25)


@sound("provincia", group="fuoribordo")
def fuoribordo_1():
    return outboard(981, 88)


@sound("provincia", group="fuoribordo")
def fuoribordo_2():
    return outboard(991, 91)


@sound("provincia", group="getto_acqua")
def getto_acqua_1():
    """The jet of a hose: the hiss at the nozzle, the drops farther off, the pump under it."""
    t = time(1.1)
    hiss = band(noise(len(t), 961), 1400, 9000) * 0.7 + band(noise(len(t), 962), 300, 1500) * 0.55
    drops = band(noise(len(t), 963), 2500, 8000) * np.clip(band(noise(len(t), 964), 6, 40) * 1.4, 0, 1)
    return soft(hiss + drops + 0.12 * np.sin(2 * np.pi * 96 * t), 0.05, 0.18)


@sound("provincia", group="getto_acqua")
def getto_acqua_2():
    t = time(1.1)
    hiss = band(noise(len(t), 971), 1200, 8200) * 0.72 + band(noise(len(t), 972), 280, 1400) * 0.6
    drops = band(noise(len(t), 973), 2200, 7600) * np.clip(band(noise(len(t), 974), 6, 40) * 1.4, 0, 1)
    return soft(hiss + drops + 0.12 * np.sin(2 * np.pi * 92 * t), 0.05, 0.18)


@sound("provincia")
def respiro_maschera():
    """A breath behind a mask: the valve that opens, the air drawn in, dry and near; a pause; the air let out through the flap."""
    t = time(3.0)
    inn = np.where(t < 1.25, np.sin(np.pi * np.clip(t / 1.25, 0, 1)) ** 0.7, 0)
    out = np.where((t > 1.55) & (t < 2.8), np.sin(np.pi * np.clip((t - 1.55) / 1.25, 0, 1)) ** 0.8, 0)
    draw = band(noise(len(t), 981), 700, 4200) * inn * 0.8 + band(noise(len(t), 982), 1800, 2600) * inn * 0.5
    let = band(noise(len(t), 983), 160, 1500) * out
    flap = 0.25 * np.sign(np.sin(2 * np.pi * 47 * t)) * np.where((t > 1.55) & (t < 1.8), np.exp(-(t - 1.55) * 14), 0)
    click = band(noise(len(t), 984), 1500, 7000) * np.where(t < 0.06, 1, 0) * 0.6
    return soft(draw + let + flap + click, 0.01, 0.1)


def bark(starts, low):
    t = time(starts[-1] + 0.4)
    out = np.zeros(len(t))
    for n, start in enumerate(starts):
        u = np.maximum(0, t - start)
        pitch = low * (1 + 0.06 * n) * (1 + 0.9 * np.exp(-u * 26) + 0.25 * np.sin(np.minimum(np.pi, u * 22)))
        phase = 2 * np.pi * np.cumsum(pitch) / RATE
        throat = sum(g * np.sin(h * phase) for h, g in ((1, 0.7), (2, 1.0), (3, 0.9), (4, 0.55), (5, 0.4), (7, 0.2)))
        body = np.minimum(1, u * 160) * np.exp(-np.maximum(0, u - 0.05) * 17) * (t >= start)
        out += body * (throat + 0.9 * band(noise(len(t), 631 + n), 500, 2600))
    return out


def cowbell(k):
    base = (612, 548, 690)[k]
    t = time(0.7)
    out = np.zeros(len(t))
    for start, loud in ((0.0, 1.0), ((0.16, 0.21, 0.13)[k], 0.45)):
        u = np.maximum(0, t - start)
        ring = sum(g * np.sin(2 * np.pi * base * r * u) * np.exp(-u * d) for r, g, d in ((1, 1.0, 13), (1.47, 0.8, 17), (2.09, 0.5, 24), (2.93, 0.4, 32), (4.1, 0.25, 44)))
        out += loud * ring * (t >= start) + loud * 0.3 * band(noise(len(t), 611 + k), 1500, 6000) * np.exp(-u * 90) * (t >= start)
    return out


# ---------------------------------------------------------------- the health service (phase 27)

@sound("vehicles", group="sirena_ambulanza")
def sirena_ambulanza_1():
    """The two notes of the ambulances, farther apart than those of the fire brigade; it goes round without a seam."""
    t = time(2.4)
    note = np.where((t % 1.2) < 0.6, 392.0, 659.3)
    note = np.convolve(note, np.ones(int(RATE * 0.02)) / int(RATE * 0.02), "same")
    phase = 2 * np.pi * np.cumsum(note) / RATE
    horn_ = sum(g * np.sin(h * phase + h * 0.4) for h, g in ((1, 1.0), (2, 0.6), (3, 0.66), (4, 0.24), (5, 0.3), (7, 0.1)))
    breath = 0.05 * band(noise(len(t), 2711), 600, 4000)
    edge = np.minimum(1, np.minimum(t, t[-1] - t) / 0.012)
    return (np.tanh(horn_ * 0.85) + breath) * edge


@sound("sanita")
def respiro_affannato():
    """Somebody who breathes badly, heard from inside: in through the mouth, out in two goes."""
    t = time(3.2)
    draw = np.sin(np.pi * np.clip(t / 1.1, 0, 1)) ** 0.8 * (t < 1.1)
    let = np.sin(np.pi * np.clip((t - 1.35) / 1.2, 0, 1)) ** 0.7 * ((t > 1.35) & (t < 2.55)) * (1 - 0.4 * np.clip(np.sin(2 * np.pi * 1.7 * (t - 1.35)), 0, 1))
    return soft(band(noise(len(t), 2721), 900, 3600) * draw * 0.7 + band(noise(len(t), 2722), 260, 1700) * let, 0.02, 0.2)


@sound("sanita")
def battito():
    """A heart, two beats and a rest."""
    t = time(1.0)
    out = np.zeros(len(t))
    for start, low, loud in ((0.02, 58, 1.0), (0.3, 72, 0.6)):
        u = np.maximum(0, t - start)
        out += loud * np.sin(2 * np.pi * low * u * (1 + 0.5 * np.exp(-u * 30))) * np.exp(-u * 17) * (t >= start)
    return soft(out + 0.05 * band(out, 90, 300), 0.004, 0.1)


@sound("sanita")
def bip_monitor():
    """The machine by the bed: one soft note."""
    t = time(0.22)
    return soft(np.sin(2 * np.pi * 880 * t) * 0.8 + 0.2 * np.sin(2 * np.pi * 1760 * t), 0.008, 0.07)


@sound("sanita")
def portelloni():
    """The two doors behind an ambulance: the latch, one, then the other."""
    t = time(0.9)
    out = np.zeros(len(t))
    for start, low, k in ((0.0, 210, 0), (0.12, 96, 1), (0.42, 88, 2)):
        u = np.maximum(0, t - start)
        out += (t >= start) * ((np.sin(2 * np.pi * low * u) + 0.5 * np.sin(2 * np.pi * low * 2.7 * u)) * np.exp(-u * (30 if k == 0 else 15)) * (0.4 if k == 0 else 1) + 0.6 * band(noise(len(t), 2731 + k), 300, 3000) * np.exp(-u * 34))
    return soft(out, 0.002, 0.1)


@sound("sanita")
def ruote_barella():
    """Four small wheels on a pavement: the joints of the slabs go by."""
    t = time(1.6)
    hum = band(noise(len(t), 2741), 180, 900) * 0.4 + band(noise(len(t), 2742), 1200, 3000) * 0.14
    out = hum * (0.8 + 0.2 * np.sin(2 * np.pi * 5 * t))
    for n in range(8):
        for off in (0.0, 0.055):
            u = np.maximum(0, t - 0.2 * n - off)
            out += (t >= 0.2 * n + off) * 0.8 * band(noise(len(t), 2750 + n), 250, 1800) * np.exp(-u * 60)
    return soft(out, 0.04, 0.1)


@sound("sanita")
def radio_soccorso():
    """The radio of the ambulance: two notes, a voice one does not make out, the click of who lets go."""
    t = time(1.9)
    beep = np.where(t < 0.09, np.sin(2 * np.pi * 1050 * t), 0) + np.where((t > 0.12) & (t < 0.21), np.sin(2 * np.pi * 1400 * t), 0)
    word = np.clip(np.sin(2 * np.pi * 3.7 * t + 1.1 * np.sin(2 * np.pi * 1.3 * t)), 0, 1) * ((t > 0.36) & (t < 1.7))
    throat = np.sign(np.sin(2 * np.pi * np.cumsum(128 + 26 * np.sin(2 * np.pi * 2.1 * t)) / RATE)) * 0.3 + band(noise(len(t), 2761), 500, 2400) * 0.3
    hiss = band(noise(len(t), 2762), 900, 3600) * 0.1 * (t > 0.25)
    click = band(noise(len(t), 2763), 1500, 6000) * np.exp(-np.maximum(0, t - 1.74) * 90) * (t > 1.74)
    return soft(band(0.5 * beep + word * throat + hiss + click, 400, 3000), 0.004, 0.08)


@sound("sanita")
def chiamata_numero():
    """The next number: two notes going down, like a door-bell that is not in a hurry."""
    t = time(1.3)
    out = sum((t >= at_) * np.exp(-np.maximum(0, t - at_) * 4.4) * (np.sin(2 * np.pi * f * np.maximum(0, t - at_)) + 0.3 * np.sin(2 * np.pi * 2 * f * np.maximum(0, t - at_))) for at_, f in ((0.0, 784.0), (0.34, 622.3)))
    return soft(out, 0.004, 0.2)


@sound("sanita")
def ronzio_esame():
    """The plate is taken: a click behind the glass, a buzz of a second, a click."""
    t = time(1.8)
    buzz = ((t > 0.35) & (t < 1.35)) * (np.sin(2 * np.pi * 100 * t) + 0.6 * np.sin(2 * np.pi * 300 * t) + 0.3 * np.sin(2 * np.pi * 500 * t)) * 0.5
    tick = sum((t >= a) * band(noise(len(t), 2771 + k), 900, 5000) * np.exp(-np.maximum(0, t - a) * 80) for k, a in enumerate((0.3, 1.36)))
    return soft(buzz + tick, 0.01, 0.12)


@sound("sanita")
def anello_tac():
    """The ring that turns: a wind that comes and goes, a hum under it; it goes round without a seam."""
    t = time(3.0)
    turn = 0.62 + 0.38 * np.sin(2 * np.pi * t / 1.0)
    wind = band(noise(len(t), 2781), 240, 1500) * turn * 0.7
    hum = 0.3 * np.sin(2 * np.pi * 120 * t) + 0.14 * np.sin(2 * np.pi * 240 * t) + 0.1 * np.sin(2 * np.pi * 1.0 * t) * np.sin(2 * np.pi * 420 * t)
    edge = np.minimum(1, np.minimum(t, t[-1] - t) / 0.05)
    return (wind + hum) * edge


@sound("sanita")
def vagito():
    """Somebody who has just come: two short cries."""
    t = time(1.5)
    out = np.zeros(len(t))
    for start, long_ in ((0.02, 0.5), (0.72, 0.62)):
        u = np.clip((t - start) / long_, 0, 1)
        pitch = 430 + 150 * np.sin(np.pi * u) + 12 * np.sin(2 * np.pi * 21 * t)
        phase = 2 * np.pi * np.cumsum(pitch) / RATE
        swell = np.sin(np.pi * u) ** 0.6 * ((t >= start) & (t <= start + long_))
        out += swell * sum(g * np.sin(h * phase) for h, g in ((1, 0.8), (2, 1.0), (3, 0.7), (4, 0.3), (6, 0.15)))
    return soft(np.tanh(out * 0.7) * 0.7 + 0.03 * band(noise(len(t), 2791), 1000, 4000), 0.01, 0.1)


@sound("sanita")
def pale_elicottero():
    """The blades of a helicopter that stands or passes: eighteen beats a second over the turbine; it goes round without a seam."""
    t = time(2.0)
    beat = 0.35 + 0.65 * np.clip(np.sin(2 * np.pi * 18 * t), 0, 1) ** 2.2
    wash = band(noise(len(t), 2801), 60, 900) * beat * 1.1 + band(noise(len(t), 2802), 900, 3200) * beat * 0.35
    engine = 0.16 * np.sin(2 * np.pi * 1240 * t + 0.6 * np.sin(2 * np.pi * 36 * t)) + 0.1 * np.sin(2 * np.pi * 2480 * t) + 0.3 * np.sin(2 * np.pi * 54 * t) * beat
    edge = np.minimum(1, np.minimum(t, t[-1] - t) / 0.02)
    return (wash + engine) * edge


# ---------------------------------------------------------------- the barracks heard from the street (phase 28 [FA-3, FA-4]): the calls are tunes of ours on the notes a bugle has, not the real ones

def brass(pitch, long, seed, bright=1.0, tongue=0.03):
    """A note of a brass instrument: the lips begin a little flat, the louder it is the more partials it has, a slow tremble when it is held."""
    t = time(long + 0.12)
    r = rng(seed)
    swell = np.clip(t / tongue, 0, 1) ** 1.4 * np.clip((long + 0.1 - t) / 0.1, 0, 1) * (0.86 + 0.14 * np.exp(-t / 0.18))
    p = pitch * (1 - 0.035 * np.exp(-t / 0.022)) * (1 + 0.0035 * np.sin(2 * np.pi * 5.3 * t + r.uniform(0, 6)) * np.clip((t - 0.25) / 0.4, 0, 1))
    turn = 2 * np.pi * np.cumsum(p) / RATE
    out = np.zeros(len(t))
    for k in range(1, 15):
        if pitch * k < 9000:
            out += np.sin(k * turn) * np.exp(-(k - 1) * (0.42 - 0.2 * bright * swell)) * (0.75 if k == 1 else 1)
    air = band(noise(len(t), seed), 900, 5200) * 0.012 * (1 + 3 * np.exp(-t / 0.03))
    return (out + air) * swell


BUGLE = 116.54  # the note whose partials a bugle plays: the third is an F, the fourth a B flat


def call(tune, beat, seed, hold=0.92, bright=1.0):
    """A call: (partial, beats), 0 a rest; the yard round it."""
    parts, now = [], 0.0
    for k, (partial, beats) in enumerate(tune):
        if partial:
            parts.append((now, brass(BUGLE * partial, beats * beat * hold, seed + k, bright)))
        now += beats * beat
    return room(at(now + 0.4, *parts), 2.2, 0.5, seed + 90)


@sound("forze")
def squillo_sveglia():
    """Get up: quick, up and down the partials, twice."""
    return call([(4, 0.5), (4, 0.25), (5, 0.25), (6, 0.5), (5, 0.5), (4, 0.5), (5, 0.25), (6, 0.25), (8, 1), (6, 0.5), (8, 0.25), (6, 0.25), (5, 0.5), (4, 0.5), (3, 0.5), (4, 0.25), (5, 0.25), (4, 1.4)], 0.44, 2811, 0.8)


@sound("forze")
def squillo_alzabandiera():
    """The flag goes up: slow and open."""
    return call([(3, 1), (4, 1.5), (5, 0.5), (6, 2), (5, 0.75), (4, 0.25), (6, 1), (8, 2), (6, 1), (5, 1), (6, 0.5), (5, 0.5), (4, 3)], 0.56, 2831)


@sound("forze")
def squillo_adunata():
    """Fall in: short notes in threes, whoever is late runs."""
    return call([(6, 0.33), (6, 0.33), (6, 0.34), (4, 0.5), (6, 0.33), (6, 0.33), (6, 0.34), (5, 0.5), (4, 0.33), (5, 0.33), (6, 0.34), (8, 0.5), (6, 0.5), (4, 0.33), (4, 0.33), (4, 0.34), (6, 1.4)], 0.46, 2851, 0.74)


@sound("forze")
def squillo_ammainabandiera():
    """The flag comes down: the same way, backwards, and softer."""
    return call([(6, 1.5), (5, 0.5), (4, 2), (5, 1), (6, 1), (5, 0.5), (4, 0.5), (3, 2), (4, 1), (5, 0.5), (4, 0.5), (3, 1), (4, 3)], 0.6, 2871, 0.94, 0.7)


@sound("forze")
def squillo_silenzio():
    """Lights out: long notes that go down, one by one."""
    return call([(5, 2), (4, 1), (3, 1), (4, 3), (0, 0.5), (4, 1), (5, 1), (4, 1), (3, 3), (0, 0.5), (3, 1), (2, 1), (3, 1), (4, 4)], 0.68, 2891, 0.96, 0.5)


def boots(steps, pace, seed, many=16):
    """Many boots that fall together, or nearly."""
    r = rng(seed)
    t = time(0.22)
    parts = []
    for k in range(steps):
        for n in range(many // 4):
            thud = band(noise(len(t), seed + k * 31 + n), 60, 420) * np.exp(-t / 0.035) + 0.35 * band(noise(len(t), seed + k * 37 + n), 900, 3600) * np.exp(-t / 0.012)
            parts.append((k * pace + r.uniform(0, 0.028), thud * r.uniform(0.7, 1)))
    return at(steps * pace + 0.3, *parts)


def shout(pitch, long, seed, vowel=(620, 1050)):
    """A voice across a yard: no words in it, only that somebody calls."""
    t = time(long)
    r = rng(seed)
    p = pitch * (1 + 0.12 * np.exp(-t / 0.05) - 0.1 * t / long) * (1 + 0.01 * np.sin(2 * np.pi * 6 * t))
    turn = 2 * np.pi * np.cumsum(p) / RATE
    raw = sum(np.sin(k * turn + r.uniform(0, 6)) / k ** 0.9 for k in range(1, 26))
    out = sum(band(raw, f * 0.82, f * 1.2) * g for f, g in zip((*vowel, 2500), (1, 0.7, 0.22)))
    return (out + 0.05 * band(noise(len(t), seed), 700, 3400)) * np.sin(np.pi * np.clip(t / long, 0, 1)) ** 0.5


@sound("forze")
def caserma_passo():
    """A squad that marches on the other side of the wall, and who gives the time."""
    pace = 0.52
    voices = [(k * pace * 2 + 0.02, shout(150 if k % 2 == 0 else 134, 0.26 if k % 2 == 0 else 0.34, 2910 + k, (640, 1080) if k % 2 == 0 else (470, 880)) * 0.55) for k in range(5)]
    return room(at(5.8, (0, boots(11, pace, 2921)), *voices), 1.6, 0.55, 2941)


@sound("forze")
def caserma_motore():
    """A heavy engine that starts on the third try, warms up, and is switched off."""
    t = time(7.4)
    crank = np.where((t > 0.1) & (t < 1.5), 1, 0) * (0.6 + 0.4 * np.sin(2 * np.pi * 7 * t)) * band(noise(len(t), 2951), 90, 700) * 0.7
    speed = np.interp(t, [0, 1.4, 1.7, 2.3, 3.2, 4.2, 4.9, 6.3, 7.0, 7.4], [0, 0, 46, 62, 34, 36, 58, 34, 14, 6])
    turn = 2 * np.pi * np.cumsum(speed) / RATE
    body = sum(np.sin(k * turn + k) / k ** 0.8 for k in (1, 2, 3, 4, 6, 8)) * (0.7 + 0.3 * np.sin(turn / 2))
    clatter = band(noise(len(t), 2952), 700, 2600) * np.clip(np.sin(turn), 0, 1) ** 3 * 0.5
    loud = np.interp(t, [0, 1.4, 1.7, 6.4, 7.2, 7.4], [0, 0, 1, 0.9, 0.2, 0])
    return room(band((body + clatter) * loud + crank, 30, 2800), 1.2, 0.35, 2953)


@sound("forze")
def caserma_fischio():
    """A whistle: a long one, a short one."""
    def blow(long, seed):
        t = time(long)
        f = 2350 + 60 * np.sin(2 * np.pi * 34 * t)
        return (np.sin(2 * np.pi * np.cumsum(f) / RATE) + 0.3 * np.sin(4 * np.pi * np.cumsum(f) / RATE)) * (0.62 + 0.38 * np.sin(2 * np.pi * 34 * t)) * np.minimum(1, np.minimum(t, long - t) / 0.02) + 0.1 * band(noise(len(t), seed), 1800, 6000)
    return room(at(1.5, (0, blow(0.62, 2961)), (0.86, blow(0.24, 2962))), 1.4, 0.5, 2963)


@sound("forze")
def colpo_scuola():
    """One of the dry cracks of the training ground (phase 28 [FA-23]): white noise that is over at once, and what the bank of earth gives back. Nothing measured from anything real."""
    t = time(0.7)
    crack = band(noise(len(t), 3011), 700, 7600) * np.exp(-t / 0.012) + 0.5 * band(noise(len(t), 3012), 160, 900) * np.exp(-t / 0.05)
    back = np.zeros(len(t))
    i = int(0.16 * RATE)
    back[i:] = band(noise(len(t) - i, 3013), 300, 2400) * np.exp(-t[:len(t) - i] / 0.09) * 0.16
    return room(crack + back, 0.7, 0.18, 3014)


@sound("forze")
def vernice_sbuffo():
    """The toy that throws little balls of paint (phase 29 [AR-39]): a puff of air through a plastic tube, a cork that pops; nothing of a shot."""
    t = time(0.32)
    puff = band(noise(len(t), 3301), 500, 3600) * np.clip(t / 0.004, 0, 1) * np.exp(-t / 0.045)
    cork = np.sin(2 * np.pi * (330 * t + 620 * 0.03 * (1 - np.exp(-t / 0.03)))) * np.exp(-t / 0.028) * 0.8
    spring = np.sin(2 * np.pi * 1240 * t) * np.exp(-np.clip(t - 0.05, 0, None) / 0.02) * (t >= 0.05) * 0.1
    return room(puff * 0.7 + cork + spring, 0.3, 0.08, 3302)


@sound("forze")
def vernice_schizzo():
    """A ball of paint that opens (phase 29 [AR-39]): a slap that is wet, some drops after it."""
    t = time(0.55)
    slap = band(noise(len(t), 3311), 240, 2600) * np.clip(t / 0.003, 0, 1) * np.exp(-t / 0.035)
    wet = band(noise(len(t), 3312), 700, 5200) * np.exp(-t / 0.09) * (0.5 + 0.5 * np.sin(2 * np.pi * 46 * t)) * 0.45
    out = slap + wet
    for k, (o, f) in enumerate(((0.16, 900), (0.24, 1180), (0.33, 760), (0.42, 1020))):
        d = np.clip(t - o, 0, None)
        out += np.sin(2 * np.pi * (f * d + 900 * d * d)) * np.exp(-d / 0.018) * (t >= o) * (0.24 - 0.04 * k)
    return room(out, 0.3, 0.1, 3313)


@sound("forze")
def tonfo_legno():
    """A piece of turned wood that falls in the sand (phase 29 [AR-38]): a dull knock, the sand that gives way, one small turn over."""
    t = time(0.7)
    knock = (np.sin(2 * np.pi * 118 * t) + 0.5 * np.sin(2 * np.pi * 246 * t)) * np.exp(-t / 0.055)
    sand = band(noise(len(t), 3321), 260, 2200) * np.clip(t / 0.006, 0, 1) * np.exp(-t / 0.07) * 0.6
    roll = np.zeros(len(t))
    i = int(0.24 * RATE)
    roll[i:] = (np.sin(2 * np.pi * 170 * t[:len(t) - i]) * 0.3 + band(noise(len(t) - i, 3322), 300, 1600) * 0.35) * np.exp(-t[:len(t) - i] / 0.04)
    return room(knock + sand + roll, 0.4, 0.1, 3323)


@sound("forze")
def colpi_lontani():
    """The same from some hundred blocks: five pops, one after the other without a rhythm, that the wind carries."""
    def pop(seed, loud):
        t = time(0.5)
        return band(noise(len(t), seed), 180, 1300) * np.exp(-t / 0.05) * loud
    return room(at(4.2, *((s, pop(3020 + k, g)) for k, (s, g) in enumerate(((0.05, 0.8), (0.9, 1.0), (1.35, 0.7), (2.4, 0.9), (3.1, 0.75))))), 1.8, 0.6, 3026)


@sound("forze")
def tiro_mezzo():
    """The tube of the tracked one when it is aimed at a plywood shape (phase 28 [FA-47]): a thump that is felt in the chest, a puff, the iron that settles."""
    t = time(1.6)
    f = 74 * np.exp(-t / 0.22) + 34
    thump = np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / 0.2) * np.minimum(1, t / 0.003)
    puff = band(noise(len(t), 3031), 120, 1500) * np.exp(-t / 0.11) * 0.7
    iron = np.zeros(len(t))
    i = int(0.34 * RATE)
    q = t[:len(t) - i]
    iron[i:] = (np.sin(2 * np.pi * 420 * q) + 0.6 * np.sin(2 * np.pi * 965 * q)) * np.exp(-q / 0.07) * 0.16
    return room(thump + puff + iron, 1.3, 0.35, 3032)


@sound("forze")
def bersaglio_legno():
    """A plywood shape that is hit and goes down on its back."""
    t = time(1.1)
    hit = band(noise(len(t), 3041), 250, 3200) * np.exp(-t / 0.03) + ring(t, [196, 328, 515], [0.06, 0.05, 0.03], [1, 0.7, 0.4])
    fall = np.zeros(len(t))
    i = int(0.52 * RATE)
    q = t[:len(t) - i]
    fall[i:] = band(noise(len(t) - i, 3042), 120, 1400) * np.exp(-q / 0.06) * 0.8 + ring(q, [142, 251], [0.08, 0.06], [0.8, 0.5])
    return room(hit * 0.8 + fall, 0.9, 0.25, 3043)


@sound("forze", group="motore_modellino")
def motore_modellino_1():
    """The engine of a model aeroplane (phase 28 [FA-46]): a wasp in a jar, a hundred and fifty beats a second, a thin silencer, a flutter."""
    return engine(1.0, 150, [(1, 1.0), (2, 0.8), (3, 0.62), (4, 0.4), (5, 0.28), (7, 0.16)], 0.22, 400, 5200, 3051, beat=0.12)


@sound("forze")
def caserma_ferro():
    """Something of iron put down on concrete, and a second one."""
    t = time(0.9)
    one = ring(t, [410, 987, 1630, 2480, 3390], [0.22, 0.14, 0.1, 0.06, 0.04], [1, 0.7, 0.55, 0.4, 0.25]) + band(noise(len(t), 2971), 300, 5000) * np.exp(-t / 0.01)
    two = ring(t, [365, 902, 1475, 2210], [0.2, 0.12, 0.09, 0.05], [1, 0.7, 0.5, 0.3]) + band(noise(len(t), 2972), 300, 5000) * np.exp(-t / 0.01)
    return room(at(1.6, (0, one), (0.42, two * 0.7)), 1.1, 0.45, 2973)


@sound("forze")
def caserma_fanfara():
    """The band that practises behind the sheds, far off: eight bars of a run of ours, twice, with a mistake in the second."""
    beat = 0.2
    lead = [(6, 1), (6, 1), (8, 1), (6, 1), (5, 1), (4, 1), (5, 2), (6, 1), (5, 1), (4, 1), (3, 1), (4, 2), (0, 2), (6, 1), (6, 1), (8, 1), (6, 1), (5, 1), (6, 1), (4, 2), (3, 1), (4, 1), (5, 1), (4, 1), (4, 3)]
    parts, now = [], 0.0
    for k, (partial, beats) in enumerate(lead):
        if partial:
            wrong = 1.06 if k == 20 else 1
            for n, (ratio, gain) in enumerate(((1, 1), (0.75, 0.6), (0.5, 0.7))):
                parts.append((now + 0.006 * n, brass(BUGLE * 2 * partial * ratio * wrong / 1.5, beats * beat * 0.8, 3000 + k * 3 + n, 0.8) * gain))
        now += beats * beat
    for k in range(int(now / beat / 2)):
        parts.append((k * beat * 2, skin(3100 + k, 92, 0.3, 0.7) * 0.8))
    return band(room(at(now + 0.5, *parts), 2.6, 0.9, 3190), 120, 2600)


def tune(notes, beat, seed, voices, hold=0.86, key=1.0):
    """A tune of our own for some brass together: {@code notes} (semitones over a B flat, beats), None a rest; {@code voices} (semitones above or below, how loud, how bright, how far behind)."""
    parts, now = [], 0.0
    for k, (note, beats) in enumerate(notes):
        if note is not None:
            for n, (shift, gain, bright, late) in enumerate(voices):
                other = shift[k % len(shift)] if isinstance(shift, tuple) else shift
                parts.append((now + late, brass(233.08 * key * 2 ** ((note + other) / 12), beats * beat * hold, seed + 7 * k + n, bright) * gain))
        now += beats * beat
    return parts, now


def under(pattern, bars, beat, seed, gain, key=1.0):
    """The low brass that gives the step: a note to a beat."""
    parts = []
    for k in range(bars * 4):
        note = pattern[(k // 4) % len(pattern)] + (0 if k % 2 == 0 else 7)
        parts.append((k * beat, brass(58.27 * 2 * key * 2 ** (note / 12), beat * 0.62, seed + k, 0.66, 0.018) * gain))
    return parts


# three tunes made for the game: nothing of the march everybody knows, nor of any other
RUN = [(0, 1), (0, 0.5), (4, 0.5), (7, 1), (4, 1), (9, 1), (7, 1), (4, 2), (2, 1), (2, 0.5), (5, 0.5), (9, 1), (5, 1), (7, 1.5), (5, 0.5), (4, 2), (0, 1), (4, 0.5), (7, 0.5), (12, 1), (9, 1), (7, 1), (9, 0.5), (7, 0.5), (5, 2), (4, 1), (2, 1), (5, 0.5), (4, 0.5), (2, 1), (0, 3), (None, 1),
       (7, 0.5), (7, 0.5), (9, 1), (7, 0.5), (5, 0.5), (4, 1), (5, 0.5), (5, 0.5), (7, 1), (4, 2), (7, 0.5), (9, 0.5), (11, 1), (12, 1), (11, 0.5), (9, 0.5), (7, 3), (None, 1)]
SQUARE = [(7, 1.5), (4, 0.5), (0, 2), (4, 1), (5, 1), (7, 2), (9, 1.5), (7, 0.5), (5, 1), (4, 1), (2, 3), (None, 1), (5, 1.5), (4, 0.5), (2, 2), (4, 1), (5, 1), (9, 2), (7, 1), (9, 1), (11, 1), (9, 1), (12, 3), (None, 1),
          (12, 1.5), (9, 0.5), (7, 2), (5, 1), (4, 1), (2, 2), (4, 1), (7, 1), (5, 1), (2, 1), (0, 4)]
GOODBYE = [(0, 0.5), (0, 0.5), (0, 1), (4, 1), (7, 1), (12, 2), (9, 2), (7, 0.5), (7, 0.5), (7, 1), (5, 1), (4, 1), (2, 4), (4, 0.5), (4, 0.5), (4, 1), (5, 1), (7, 1), (9, 2), (12, 2), (11, 1), (9, 1), (7, 1), (11, 1), (12, 4)]


@sound("forze")
def fanfara_corsa():
    """The band at a run: a hundred and eighty steps a minute, forty-eight of them, and it goes round without a seam."""
    beat = 1 / 3
    lead, long = tune(RUN, beat, 3200, ((0, 1, 1, 0), (-12, 0.4, 0.8, 0.008), ((-3, -5, -4), 0.5, 0.8, 0.012)), 0.8)
    low = under((0, 0, 5, 0, 7, 5, 0, 7), 12, beat, 3500, 0.62)
    steps = [(k * beat, boots(1, beat, 3600 + k, 12) * 0.4) for k in range(48)]
    x = room(at(16.0, *lead, *low, *steps), 1.4, 0.34, 3690)
    n = int(RATE * 16)
    y = x[:n].copy()
    tail = x[n:]
    y[:len(tail)] += tail  # what rings on goes over the beginning: the next turn takes it up
    return y


@sound("forze")
def fanfara_piazza():
    """The band standing before the palace: broad, in three voices."""
    beat = 0.46
    lead, long = tune(SQUARE, beat, 3700, ((0, 1, 1, 0), (-12, 0.42, 0.9, 0.01), ((-3, -4, -5), 0.55, 0.8, 0.014)), 0.9)
    low = under((0, 0, 7, 7, 5, 5, 0, 0, 5, 2, 7, 0), 12, beat, 3900, 0.55)
    return room(at(long + 0.6, *lead, *low[:int(long / beat)]), 2.2, 0.42, 3990)


@sound("forze")
def fanfara_saluto():
    """The piece it leaves with, quick and bright."""
    beat = 0.4
    lead, long = tune(GOODBYE, beat, 4000, ((0, 1, 1, 0), (-12, 0.42, 0.9, 0.01), ((-5, -3, -4), 0.55, 0.85, 0.012)), 0.84)
    low = under((0, 5, 0, 7, 0, 5, 7, 0), 10, beat, 4200, 0.58)
    return room(at(long + 0.5, *lead, *low[:int(long / beat)]), 2.0, 0.4, 4290)


@sound("forze")
def cerimonia_corona():
    """What the band of the town plays while the wreath is carried: slow, low, a muffled drum under it."""
    beat = 0.76
    notes = [(-5, 1), (-3, 1), (0, 2), (-1, 1), (-3, 1), (-5, 2), (-3, 1), (0, 1), (2, 1.5), (0, 0.5), (0, 3)]
    lead, long = tune(notes, beat, 4300, ((0, 0.8, 0.5, 0), (-12, 0.6, 0.5, 0.02), ((-4, -3, -5), 0.5, 0.45, 0.02)), 0.96)
    drums = [(k * beat * 2, skin(4400 + k, 86, 0.7, 0.9) * 1.1) for k in range(int(long / beat / 2))]
    return room(at(long + 0.6, *lead, *drums), 2.8, 0.5, 4490)


@sound("forze")
def cerimonia_silenzio():
    """The bugle for the fallen, alone: a tune of ours, that does not finish on the note one waits for."""
    return call([(3, 1), (4, 2), (3, 0.75), (4, 0.25), (5, 2.5), (4, 0.75), (5, 0.25), (6, 2), (5, 1), (4, 1), (3, 3)], 0.54, 4501, 0.98, 0.62)


@sound("forze")
def giuramento_grido():
    """A hundred who shout the same two words together: no word can be told, only that they are two."""
    r = rng(4601)
    parts = []
    for k in range(22):
        low, late = r.uniform(118, 190), r.uniform(0, 0.05)
        parts.append((late, shout(low, 0.2, 4610 + k, (r.uniform(420, 520), 900)) * 0.4))
        parts.append((0.24 + late, shout(low * 1.18, 0.34, 4640 + k, (r.uniform(560, 660), 1080)) * 0.55))
        parts.append((0.6 + late, shout(low * 0.96, 0.5, 4670 + k, (r.uniform(430, 500), 860)) * 0.5))
    return room(at(1.5, *parts), 2.4, 0.7, 4699)


@sound("forze")
def applausi_piazza():
    """Fifty who clap in the open: each hand at its own pace, more, then fewer."""
    r = rng(4701)
    t = time(0.05)
    parts = []
    for k in range(48):
        pace, now, pitch = r.uniform(0.19, 0.31), r.uniform(0, 0.7), r.uniform(700, 1500)
        ends = r.uniform(3.4, 6.4)
        clap = band(noise(len(t), 4710 + k), pitch, pitch * 3.2) * np.exp(-t / 0.007) * r.uniform(0.5, 1)
        while now < ends:
            parts.append((now, clap * r.uniform(0.6, 1) * min(1, (now + 0.2) / 0.8) * min(1, (ends - now) / 0.9 + 0.1)))
            now += pace * r.uniform(0.9, 1.12)
    return room(at(6.8, *parts), 1.3, 0.35, 4799)


# from how far one hears it, in blocks, when it is more than sixteen
@sound("forze")
def sirena_allerta():
    """The siren of the town for a red alert: it climbs, holds, comes down, and once more. It says «indoors», it does not frighten."""
    t = time(9.2)
    note = np.interp(t, [0, 1.6, 3.1, 4.5, 4.7, 6.3, 7.6, 9.2], [165, 415, 415, 185, 185, 415, 415, 150])
    phase = 2 * np.pi * np.cumsum(note) / RATE
    horn = sum(g * np.sin(h * phase + h * 0.4) for h, g in ((1, 1.0), (2, 0.5), (3, 0.42), (4, 0.2), (5, 0.16), (6, 0.08)))
    loud = np.interp(t, [0, 0.5, 3.6, 4.6, 5.2, 7.9, 9.2], [0, 0.85, 1, 0.45, 0.9, 1, 0])
    return room(band(np.tanh(horn * 0.8), 120, 3000) * loud, 3.4, 0.62, 4801)


@sound("forze")
def colpo_lontano():
    """One low thud, miles away, in the afternoon: the glasses in the sideboard hardly notice. Nothing else is heard of it."""
    t = time(2.8)
    low = np.sin(2 * np.pi * (34 * t + 1.6 * (1 - np.exp(-t / 0.09)))) * np.exp(-t / 0.42)
    air = band(noise(len(t), 4811), 28, 150) * np.exp(-t / 0.62)
    return room((low + 0.8 * air) * np.clip(t / 0.03, 0, 1), 4.2, 0.8, 4812) * 0.8


@sound("forze")
def pompa_idrovora():
    """The pump at work: a small diesel that never changes its mind, and the water that goes away down a hose. It goes round without a seam."""
    t = time(4.0)
    turn = 2 * np.pi * 27 * t  # a whole number of turns in the four seconds
    engine = sum(np.sin(k * turn + k * 0.7) / k ** 0.85 for k in (1, 2, 3, 4, 6, 8)) * (0.8 + 0.2 * np.sin(turn / 2))
    clack = band(noise(len(t), 4821), 800, 2600) * np.clip(np.sin(turn), 0, 1) ** 4 * 0.5
    water = band(noise(len(t), 4822), 500, 3800) * (0.3 + 0.08 * np.sin(2 * np.pi * 1.5 * t))
    return band(engine + clack, 40, 2600) * 0.7 + water


@sound("forze", group="pattuglia_passa")
def pattuglia_passa_1():
    """Seven small jets go by over the sea: the tear of the air first, then the note that drops."""
    return room(passing(4.6, 4901, 96, 1500, 0.3, 1.9), 2.6, 0.42, 4902)


@sound("forze", group="pattuglia_passa")
def pattuglia_passa_2():
    return room(passing(5.4, 4911, 84, 1250, 0.36, 1.7), 2.8, 0.45, 4912)


@sound("forze")
def vetri_tremano():
    """The panes of an old window when a jet goes over: loose in their putty, a flutter of little knocks that swells and stops."""
    r = rng(4921)
    out, now = [], 0.0
    while now < 2.6:
        loud = math.sin(math.pi * now / 2.6) ** 1.5
        t = time(0.07)
        pitch = r.uniform(2100, 3600)
        knock = (np.sin(2 * np.pi * pitch * t) * np.exp(-t / 0.011) + 0.5 * np.sin(2 * np.pi * pitch * 1.52 * t) * np.exp(-t / 0.006) + band(noise(len(t), int(now * 1000)), 1200, 6000) * np.exp(-t / 0.004) * 0.7) * r.uniform(0.4, 1) * loud
        out.append((now, knock))
        now += r.uniform(0.026, 0.044)
    t = time(2.6)
    return room(at(2.7, *out, (0, band(noise(len(t), 4922), 40, 130) * np.sin(np.pi * t / 2.6) ** 2 * 0.5)), 0.7, 0.18, 4923)


# ---------------------------------------------------------------- the module of who has a licence (phase 29 [AR-6]): thuds, never bangs, out of noise and nothing else

def thud(seed, low, body, crack, long, wall):
    """A shot as the game has it: something heavy and dull that is over at once, a dry edge on it, what the walls or the hills give back. Nothing here was measured or recorded."""
    t = time(long)
    f = low * (1 + 1.1 * np.exp(-t / 0.016))
    deep = np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / body)
    puff = band(noise(len(t), seed), 110, 1100) * np.exp(-t / (body * 0.8)) * 0.8
    edge = band(noise(len(t), seed + 1), 1200, 5200) * np.exp(-t / 0.007) * crack
    return room(deep * 0.9 + puff + edge, wall, 0.2, seed + 2)


@sound("armi", group="colpo_tiro")
def colpo_tiro_1():
    return thud(2920, 128, 0.045, 0.75, 0.4, 0.5)


@sound("armi", group="colpo_tiro")
def colpo_tiro_2():
    return thud(2923, 121, 0.048, 0.7, 0.4, 0.5)


@sound("armi", group="colpo_tiro")
def colpo_tiro_3():
    return thud(2926, 134, 0.043, 0.78, 0.4, 0.5)


@sound("armi", group="colpo_caccia")
def colpo_caccia_1():
    return thud(2930, 78, 0.095, 0.6, 0.7, 1.2)


@sound("armi", group="colpo_caccia")
def colpo_caccia_2():
    return thud(2933, 73, 0.1, 0.55, 0.7, 1.2)


@sound("armi", group="colpo_caccia")
def colpo_caccia_3():
    return thud(2936, 82, 0.09, 0.62, 0.7, 1.2)


def far(seed, low, k):
    """The same from behind a hill, or through a pair of earmuffs: only what is deep of it."""
    t = time(0.9)
    x = band(noise(len(t), seed), 60, 420) * np.exp(-t / 0.09) + 0.7 * np.sin(2 * np.pi * low * t) * np.exp(-t / 0.08)
    return room(band(np.r_[np.zeros(2048), x, np.zeros(8192)], 40, 520)[1800:2048 + len(x)], 1.4, 0.5 + 0.1 * k, seed + 1)


@sound("armi", group="colpo_ovattato")
def colpo_ovattato_1():
    return far(2940, 74, 0)


@sound("armi", group="colpo_ovattato")
def colpo_ovattato_2():
    return far(2942, 68, 1)


@sound("armi", group="colpo_ovattato")
def colpo_ovattato_3():
    return far(2944, 81, 2)


def click(t, start, pitch, long, seed, loud=1.0):
    """Two pieces of steel that meet."""
    q = np.maximum(0, t - start)
    on = t >= start
    return (ring(q, [pitch, pitch * 1.62, pitch * 2.7, pitch * 4.1], [long, long * 0.7, long * 0.45, long * 0.3], [0.6, 0.5, 0.35, 0.2]) + band(noise(len(t), seed), 1500, 9000) * np.exp(-q / 0.004) * 0.7) * on * loud


@sound("armi")
def sicura_clic():
    """The safety that goes on by itself: one small click, and a smaller one."""
    t = time(0.22)
    return click(t, 0.005, 1900, 0.014, 2950) + click(t, 0.075, 2500, 0.01, 2951, 0.55)


@sound("armi")
def colpo_a_vuoto():
    """There is nothing in it: the spring, and that is all."""
    t = time(0.25)
    return click(t, 0.005, 1240, 0.02, 2952) + band(noise(len(t), 2953), 300, 900) * np.exp(-t / 0.02) * 0.4


@sound("armi")
def bascula_apre():
    """The two barrels go down on their hinge."""
    t = time(0.55)
    slide = band(noise(len(t), 2954), 500, 2600) * np.where((t > 0.05) & (t < 0.24), np.sin(np.pi * (t - 0.05) / 0.19), 0) * 0.28
    return click(t, 0.01, 1050, 0.018, 2955) + slide + click(t, 0.25, 620, 0.04, 2956, 0.9)


@sound("armi")
def bascula_chiude():
    """And they come up again: one full clack."""
    t = time(0.5)
    slide = band(noise(len(t), 2957), 500, 2400) * np.where(t < 0.14, np.sin(np.pi * t / 0.14), 0) * 0.25
    return slide + click(t, 0.14, 540, 0.05, 2958, 1.1) + click(t, 0.165, 1400, 0.016, 2959, 0.6)


@sound("armi")
def colpo_infila():
    """One slides in."""
    t = time(0.26)
    return band(noise(len(t), 2960), 700, 3200) * np.where(t < 0.09, np.sin(np.pi * t / 0.09), 0) * 0.3 + click(t, 0.095, 860, 0.018, 2961, 0.8)


@sound("armi")
def caricatore_via():
    t = time(0.34)
    return click(t, 0.005, 1500, 0.012, 2962, 0.7) + band(noise(len(t), 2963), 600, 2800) * np.where((t > 0.03) & (t < 0.17), np.sin(np.pi * (t - 0.03) / 0.14), 0) * 0.3


@sound("armi")
def caricatore_dentro():
    t = time(0.36)
    return band(noise(len(t), 2964), 600, 2800) * np.where(t < 0.12, np.sin(np.pi * t / 0.12), 0) * 0.3 + click(t, 0.125, 760, 0.03, 2965) + click(t, 0.21, 1700, 0.012, 2966, 0.5)


@sound("armi")
def bossolo_cade():
    """An empty one on the ground: three little jumps."""
    t = time(0.7)
    return sum(click(t, s, p, 0.05, 2967 + k, g) for k, (s, p, g) in enumerate(((0.01, 3300, 1.0), (0.17, 3520, 0.6), (0.27, 3400, 0.35), (0.33, 3600, 0.2))))


@sound("armi")
def custodia_scatti():
    """The two latches of a case, one after the other."""
    t = time(0.62)
    return click(t, 0.01, 980, 0.02, 2972) + click(t, 0.3, 1040, 0.02, 2973, 0.95) + band(noise(len(t), 2974), 200, 900) * np.where(t > 0.36, np.exp(-(t - 0.36) / 0.05), 0) * 0.3


@sound("armi")
def timbro_ufficio():
    """A rubber stamp: the arm comes down on the pad, then on the paper, the wood of the desk under it."""
    t = time(0.75)
    x = np.zeros(len(t))
    for at, low, loud in ((0.05, 210, 0.5), (0.38, 120, 1.0)):
        k = np.where(t >= at, t - at, 0)
        on = (t >= at).astype(float)
        x = x + on * loud * (np.sin(2 * np.pi * (low + 60 * np.exp(-k / 0.012)) * k) * np.exp(-k / 0.045) + 0.5 * band(noise(len(t), 2981 + int(at * 100)), 300, 2400) * np.exp(-k / 0.012))
    return x + click(t, 0.47, 640, 0.02, 2983, 0.22)


@sound("armi")
def corda_arco():
    """The string of a toy bow let go (phase 29 [AR-46]): one low note that shakes and dies, the wood behind it, a breath of air."""
    t = time(0.42)
    pitch = 142 + 26 * np.exp(-t / 0.03)
    note = np.sin(2 * np.pi * np.cumsum(pitch) / RATE) * np.exp(-t / 0.075) + 0.42 * np.sin(4 * np.pi * np.cumsum(pitch) / RATE) * np.exp(-t / 0.04)
    air = band(noise(len(t), 2941), 700, 3600) * np.exp(-((t - 0.06) / 0.045) ** 2) * 0.34
    return note * np.clip(t / 0.002, 0, 1) + click(t, 0.003, 420, 0.016, 2942, 0.5) + air


@sound("armi")
def ventosa_paglia():
    """A rubber cup that sticks: a hollow little kiss, and the rustle of the straw under it."""
    t = time(0.36)
    k = np.clip(t - 0.012, 0, None)
    pop = np.sin(2 * np.pi * (240 * k + 520 * 0.02 * (1 - np.exp(-k / 0.02)))) * np.exp(-k / 0.032) * (t >= 0.012)
    straw = band(noise(len(t), 2943), 1800, 6400) * (np.exp(-((t - 0.03) / 0.018) ** 2) * 0.5 + np.exp(-((t - 0.11) / 0.05) ** 2) * 0.16)
    return pop + straw + band(noise(len(t), 2944), 150, 600) * np.exp(-t / 0.02) * 0.5


@sound("armi")
def foglio_esame():
    """A sheet of paper laid on a desk and smoothed with a hand."""
    t = time(0.9)
    rustle = band(noise(len(t), 2985), 1400, 7200) * (np.exp(-((t - 0.12) / 0.05) ** 2) * 0.8 + np.exp(-((t - 0.26) / 0.07) ** 2) * 0.5 + 0.28 * np.exp(-((t - 0.58) / 0.14) ** 2))
    return rustle * (0.75 + 0.25 * np.sin(2 * np.pi * 31 * t))


@sound("armi")
def tono_visita():
    """The note of the hearing test: soft, pure, no beginning and no end one could call sudden."""
    t = time(0.9)
    swell = np.clip(t / 0.09, 0, 1) * np.clip((0.86 - t) / 0.16, 0, 1)
    return np.sin(2 * np.pi * 988 * t) * swell * 0.8 + np.sin(2 * np.pi * 1976 * t) * swell * 0.05


@sound("armi")
def macchina_piattelli():
    """The arm of the trap lets go: a spring, a clack of iron, the clay that whistles off."""
    t = time(0.7)
    spring = np.sin(2 * np.pi * (180 + 520 * np.exp(-t / 0.03)) * t) * np.exp(-t / 0.06) * 0.7
    whirr = band(noise(len(t), 2995), 900, 3600) * np.exp(-((t - 0.12) / 0.10) ** 2) * (0.6 + 0.4 * np.sin(2 * np.pi * 46 * t)) * 0.6
    return click(t, 0.01, 420, 0.05, 2996) + spring + whirr


@sound("armi")
def piattello_rotto():
    """A clay in the air that is dust: one dry crack, many small ones after it."""
    t = time(0.85)
    x = band(noise(len(t), 2997), 1200, 6800) * np.exp(-t / 0.035)
    rng = np.random.default_rng(2998)
    for _ in range(22):
        x = x + click(t, 0.02 + rng.random() ** 1.6 * 0.6, 1600 + rng.random() * 2600, 0.012, 2999, 0.10 + 0.22 * rng.random())
    return x


# ---- the voices of the country (phase 29 [AR-23]): whistles worked out from nothing, near enough to know who it is

def fischiata(t, start, long, pitches, loud=1.0, harsh=0.0, seed=0, flutter=0.0):
    """A whistled note: its pitches one after the other along its length, soft at both ends; harsh puts breath in it, flutter makes it tremble."""
    k = np.clip((t - start) / long, 0, 1)
    on = (t >= start) & (t <= start + long)
    pitch = np.interp(k, np.linspace(0, 1, len(pitches)), pitches) * (1 + 0.02 * flutter * np.sin(2 * np.pi * 27 * t))
    wave_ = np.sin(2 * np.pi * np.cumsum(pitch) / RATE)
    wave_ = wave_ + 0.16 * np.sin(4 * np.pi * np.cumsum(pitch) / RATE)
    if harsh:
        wave_ = wave_ * (1 - harsh) + harsh * band(noise(len(t), 3100 + seed), min(pitches) * 0.7, max(pitches) * 1.7) * 1.4
    return np.where(on, wave_ * np.sin(np.pi * k) ** 0.6 * loud, 0)


def aperto(x, seed=0):
    """Out of doors: a little of it comes back from the hill."""
    return at(len(x) / RATE + 0.5, (0, x), (0.19, band(x, 300, 3000) * 0.10), (0.36, band(x, 300, 2200) * 0.05))


@sound("armi")
def verso_quaglia():
    """Three notes, the first long and the other two quick, twice over: whoever has heard it once in the wheat knows it."""
    t = time(1.7)
    return aperto(sum(fischiata(t, o + a, d, p, g) for o in (0.05, 0.95) for a, d, p, g in ((0, 0.10, (1750, 2150, 1900), 0.8), (0.21, 0.06, (2000, 2300), 0.9), (0.30, 0.11, (2350, 2550, 2000), 1.0))))


@sound("armi")
def verso_tordo():
    """The song thrush says each thing two or three times, as if one had not listened."""
    t = time(2.3)
    x = np.zeros(len(t))
    for o in (0.03, 0.30, 0.57):
        x += fischiata(t, o, 0.09, (2500, 3200)) + fischiata(t, o + 0.10, 0.08, (2900, 2300), 0.8)
    for o in (0.98, 1.22):
        x += fischiata(t, o, 0.16, (3500, 2700, 3300), 0.8, flutter=1)
    for o in (1.58, 1.76, 1.94):
        x += fischiata(t, o, 0.07, (2100, 3700), 0.9)
    return aperto(x)


@sound("armi")
def verso_merlo():
    """The alarm of the blackbird: it goes off like a handful of coins."""
    t = time(1.3)
    return aperto(sum(fischiata(t, 0.03 + 0.105 * k - 0.0022 * k * k, 0.055, (2100 + 170 * k, 2900 + 160 * k, 2300 + 150 * k), 0.7 + 0.03 * k, 0.12, k) for k in range(11)))


@sound("armi")
def verso_colombaccio():
    """Five soft notes from the top of a pine, the second longer."""
    t = time(2.4)
    return aperto(sum(fischiata(t, a, d, p, g, 0.10, k) for k, (a, d, p, g) in enumerate(((0.05, 0.24, (440, 470, 440), 0.7), (0.40, 0.46, (490, 540, 500), 1.0), (0.98, 0.30, (470, 480, 450), 0.8), (1.45, 0.22, (480, 500), 0.8), (1.76, 0.30, (470, 440), 0.7)))))


@sound("armi")
def verso_gazza():
    """A rattle shaken by somebody who is cross."""
    t = time(1.1)
    x = band(noise(len(t), 3120), 1700, 5200) * np.clip(np.sin(2 * np.pi * 13.5 * t), 0, 1) ** 1.4
    return aperto(x * np.clip(t / 0.05, 0, 1) * np.clip((0.95 - t) / 0.2, 0, 1) + sum(fischiata(t, 0.02 + k / 13.5, 0.045, (2600, 2100), 0.35, 0.4, k) for k in range(12)))


@sound("armi")
def verso_coturnice():
    """From the stones: a chuckle that hurries."""
    t = time(1.7)
    return aperto(sum(fischiata(t, 0.04 + 0.21 * k - 0.006 * k * k, 0.11, (1250, 1750 + 30 * k, 1300), 0.8, 0.34, k) for k in range(8)))


@sound("armi")
def verso_gheppio():
    """Kli, kli, kli, kli: all on one side of the sky."""
    t = time(1.5)
    return aperto(sum(fischiata(t, 0.03 + 0.15 * k, 0.09, (3100, 3700, 2900), 0.85, 0.14, k) for k in range(8)))


@sound("armi")
def verso_poiana():
    """The buzzard mews like a cat that is very far up."""
    t = time(1.6)
    return aperto(fischiata(t, 0.05, 1.05, (2000, 2750, 2500, 2100, 1750), 1.0, 0.10, 1, 1))


@sound("armi")
def verso_barbagianni():
    """A long hoarse breath in the dark. It is only an owl."""
    t = time(1.7)
    swell = np.clip(t / 0.25, 0, 1) * np.clip((1.35 - t) / 0.18, 0, 1)
    return aperto(band(noise(len(t), 3130), 1500, 4600) * swell * (0.75 + 0.25 * np.sin(2 * np.pi * 34 * t)) * 0.8 + fischiata(t, 0.1, 1.2, (1900, 2300, 2100), 0.25, 0.5, 2, 2))


@sound("armi")
def verso_upupa():
    """Up, up, up."""
    t = time(1.2)
    return aperto(sum(fischiata(t, 0.05 + 0.2 * k, 0.095, (505, 540, 500), 1.0, 0.05, k) for k in range(3)))


@sound("armi")
def verso_cardellino():
    """Small bells dropped down a stair."""
    t, r = time(1.7), np.random.default_rng(3140)
    return aperto(sum(fischiata(t, 0.03 + 0.085 * k, 0.05 + 0.02 * r.random(), (3600 + 1900 * r.random(), 3400 + 2200 * r.random()), 0.5 + 0.5 * r.random()) for k in range(17)))


@sound("armi")
def verso_pettirosso():
    """Silver water, falling, with a stop in the middle."""
    t, r = time(2.1), np.random.default_rng(3150)
    x = sum(fischiata(t, 0.03 + 0.06 * k, 0.055, (5600 - 160 * k + 300 * r.random(), 5000 - 150 * k), 0.75) for k in range(14))
    return aperto(x + sum(fischiata(t, 1.15 + 0.10 * k, 0.09, (3300 + 900 * r.random(), 4300 - 180 * k), 0.8, flutter=1) for k in range(7)))


@sound("armi")
def verso_cinghiale():
    """Somebody large who is busy with the roots."""
    t = time(1.5)
    x = np.zeros(len(t))
    for k, (o, long, low) in enumerate(((0.04, 0.22, 92), (0.36, 0.16, 104), (0.62, 0.34, 84), (1.1, 0.2, 98))):
        q = np.clip((t - o) / long, 0, 1)
        on = ((t >= o) & (t <= o + long)).astype(float)
        x += on * np.sin(np.pi * q) ** 0.7 * band(noise(len(t), 3160 + k), 90, 900) * (0.4 + 0.6 * np.clip(np.sin(2 * np.pi * low / 3.2 * t), 0, 1))
    return x


@sound("armi", group="frullo_ali")
def frullo_ali_1():
    """Wings that go off all at once, close by."""
    t = time(1.0)
    beat_ = np.clip(np.sin(2 * np.pi * (17 * t - 3.2 * t * t)), 0, 1) ** 0.8
    return band(noise(len(t), 3170), 260, 2600) * beat_ * np.exp(-t / 0.42) * np.clip(t / 0.012, 0, 1) + band(noise(len(t), 3171), 90, 340) * beat_ * np.exp(-t / 0.3) * 0.6


@sound("armi", group="frullo_ali")
def frullo_ali_2():
    t = time(0.9)
    beat_ = np.clip(np.sin(2 * np.pi * (12.5 * t - 1.5 * t * t)), 0, 1) ** 0.6
    return band(noise(len(t), 3172), 220, 2100) * beat_ * np.exp(-t / 0.38) + sum(click(t, 0.02 + 0.085 * k, 900 - 60 * k, 0.014, 3173 + k, 0.5 * 0.8 ** k) for k in range(5))


@sound("armi", group="fruscio_macchia")
def fruscio_macchia_1():
    """Something has gone through the lentisk."""
    t = time(0.9)
    x = band(noise(len(t), 3180), 1500, 7400) * (np.exp(-((t - 0.1) / 0.07) ** 2) + 0.7 * np.exp(-((t - 0.32) / 0.08) ** 2) + 0.4 * np.exp(-((t - 0.58) / 0.1) ** 2))
    return x * (0.7 + 0.3 * np.sin(2 * np.pi * 21 * t)) + click(t, 0.12, 1800, 0.012, 3181, 0.5) + click(t, 0.36, 1500, 0.012, 3182, 0.35)


@sound("armi")
def richiamo_elettronico():
    """What a quail says, out of a box: three beats, the same again, through a tin throat with a hum under it. Nobody is taken in who listens twice."""
    one = verso_quaglia()
    n = int(RATE * 1.35)
    one = np.r_[one, np.zeros(max(0, n - len(one)))][:n]
    x = np.r_[one, one]
    t = np.arange(len(x)) / RATE
    x = np.round(np.tanh(1.8 * x / np.max(np.abs(x))) * 22) / 22  # few steps: cheap electronics
    return band(x, 900, 4200) + 0.05 * np.sin(2 * np.pi * 100 * t) * np.clip(t / 0.05, 0, 1) + click(t, 0.0, 1400, 0.01, 3250, 0.25)


def corno(notes, seed, pitch=174.6):
    """The horn of a drive (phase 29 [AR-27]), made out of nothing: a tube of brass blown by lips, brighter the harder one blows, and the valley that gives it back. notes: (when, how long, which partial)."""
    total = max(o + long for o, long, _ in notes) + 0.35
    t = time(total)
    r = rng(seed)
    out = np.zeros(len(t))
    for o, long, k in notes:
        q = np.clip((t - o) / long, 0, 1)
        on = ((t >= o) & (t <= o + long)).astype(float)
        blow = np.clip((t - o) / 0.07, 0, 1) * np.clip((o + long - t) / 0.12, 0, 1) * (0.82 + 0.18 * np.sin(np.pi * q))
        p = pitch * k * (1 - 0.035 * np.exp(-np.clip(t - o, 0, None) / 0.035)) * (1 + 0.003 * np.sin(2 * np.pi * 5.2 * t + r.uniform(0, 6)))
        turn = 2 * np.pi * np.cumsum(p) / RATE
        out += on * sum(np.sin(n * turn) * np.clip(blow, 0, 1) ** (0.8 + 0.34 * n) / n ** 0.82 for n in range(1, 11)) + on * band(noise(len(t), seed + 7), 500, 2600) * blow * 0.05
    return room(band(out, 130, 3600), 1.0, 0.45, seed + 9)


@sound("armi")
def corno_inizio():
    """It begins: one long note, and one above it."""
    return corno([(0.02, 1.0, 2), (1.08, 0.9, 3)], 3201)[:int(RATE * 2.9)]


@sound("armi")
def corno_fine():
    """It is over: three notes that come down. Whoever has something loaded opens it."""
    return corno([(0.02, 0.6, 3), (0.68, 0.6, 3), (1.34, 0.95, 2)], 3202)[:int(RATE * 3.0)]


@sound("armi")
def corno_ferma():
    """Everybody still: short and short and short."""
    return corno([(0.02 + 0.26 * k, 0.19, 3) for k in range(5)], 3203)[:int(RATE * 2.2)]


@sound("armi", group="cane_annusa")
def cane_annusa_1():
    """A nose at work along the ground."""
    t = time(1.1)
    x = np.zeros(len(t))
    for k, o in enumerate((0.03, 0.17, 0.3, 0.43, 0.66, 0.79, 0.92)):
        x += band(noise(len(t), 3210 + k), 900, 5200) * np.exp(-((t - o - 0.035) / 0.026) ** 2) * (0.7 + 0.3 * (k % 2))
    return x


@sound("armi", group="cane_ansima")
def cane_ansima_1():
    """A dog that has run and is happy about it."""
    t = time(1.5)
    x = np.zeros(len(t))
    for k in range(7):
        o = 0.05 + 0.2 * k
        x += band(noise(len(t), 3220 + k), 380 if k % 2 else 620, 2300 if k % 2 else 3300) * np.exp(-((t - o - 0.05) / 0.042) ** 2) * (0.75 if k % 2 else 1.0)
    return x


@sound("armi")
def fischio_cane():
    """The whistle of horn: two notes, the second one goes up."""
    t = time(0.85)
    x = np.zeros(len(t))
    for o, long, a, b in ((0.02, 0.24, 2150, 2230), (0.34, 0.4, 2150, 3050)):
        q = np.clip((t - o) / long, 0, 1)
        on = ((t >= o) & (t <= o + long)).astype(float)
        p = a + (b - a) * q ** 1.6
        x += on * np.sin(np.pi * np.clip(q * 1.02, 0, 1)) ** 0.35 * (np.sin(2 * np.pi * np.cumsum(p) / RATE) + 0.18 * np.sin(4 * np.pi * np.cumsum(p) / RATE) + band(noise(len(t), 3230), 1800, 6400) * 0.12)
    return room(x, 0.5, 0.3, 3231)[:int(RATE * 1.3)]


@sound("armi")
def termos_versa():
    """Coffee poured in the lid of a flask, in the cold."""
    t = time(1.2)
    x = band(noise(len(t), 3240), 420, 2600) * np.clip(t / 0.08, 0, 1) * np.clip((0.95 - t) / 0.2, 0, 1) * (0.7 + 0.3 * np.sin(2 * np.pi * 17 * t + 2 * np.sin(2 * np.pi * 3 * t)))
    for k in range(9):
        o = 0.08 + 0.095 * k
        x += np.sin(2 * np.pi * (520 + 46 * k + 260 * np.clip(t - o, 0, 1)) * t) * np.exp(-np.clip(t - o, 0, None) / 0.03) * (t >= o) * 0.3
    return x + click(t, 1.0, 2100, 0.02, 3241, 0.5)


# ---------------------------------------------------------------- the module of the addictions (phase 30): cloth, breath, a hum; never a tool

def tremito(long, seed, bursts):
    """A telephone that shakes on a hard floor: a small motor, the case that rattles against the tiles."""
    t = time(long)
    on = sum(((t >= a) & (t < b)).astype(float) * np.clip((t - a) / 0.02, 0, 1) * np.clip((b - t) / 0.04, 0, 1) for a, b in bursts)
    motor = np.sign(np.sin(2 * np.pi * 152 * t)) * 0.4 + np.sin(2 * np.pi * 304 * t) * 0.3
    rattle = band(noise(len(t), seed), 900, 4200) * np.clip(np.sin(2 * np.pi * 76 * t), 0, 1) ** 3
    return band(motor, 120, 1800) * on * 0.55 + rattle * on * 0.5


def tonfo(t, when, seed):
    """Something heavy that sits down for good."""
    k = np.clip(t - when, 0, None)
    return (t >= when) * (np.sin(2 * np.pi * (52 + 30 * np.exp(-k / 0.03)) * k) * np.exp(-k / 0.19) + 0.22 * band(noise(len(t), seed), 60, 420) * np.exp(-k / 0.07))


def stoffa(t, a, b, seed):
    q = np.clip((t - a) / (b - a), 0, 1)
    return band(noise(len(t), seed), 500, 3400) * np.sin(np.pi * q) ** 1.4 * (0.6 + 0.4 * np.sin(2 * np.pi * 9 * t + np.sin(2 * np.pi * 3 * t)))


@sound("ombre")
def stacco_nero():
    """The short shot: a sleeve, a breath in, a thud, and somebody is ringing."""
    t = time(2.3)
    breath = band(noise(len(t), 30101), 420, 1700) * np.exp(-((t - 0.86) / 0.17) ** 2) * 0.55
    return stoffa(t, 0.02, 0.62, 30100) * 0.5 + breath + tonfo(t, 1.24, 30102) * 1.5 + at(2.3, (0.2, tremito(1.0, 30103, ((0, 0.42), (0.6, 0.96))) * 0.14))


@sound("ombre")
def stacco_nero_lungo():
    """The long one: the same, with more silence in it."""
    t = time(4.4)
    breaths = sum(band(noise(len(t), 30111 + k), 380, 1600) * np.exp(-((t - c) / w) ** 2) * g for k, (c, w, g) in enumerate(((0.95, 0.24, 0.35), (1.9, 0.2, 0.6))))
    return stoffa(t, 0.05, 0.9, 30110) * 0.45 + stoffa(t, 1.2, 1.7, 30113) * 0.3 + breaths + tonfo(t, 2.62, 30114) * 1.5 + at(4.4, (0.5, tremito(3.2, 30115, ((0, 0.5), (0.7, 1.2), (2.2, 2.7), (2.9, 3.2))) * 0.13))


@sound("ombre")
def ruota_domande():
    """A wooden wheel with a leather tongue: it clicks fast, then slower, then one time more than one thought."""
    long = 2.9
    t = time(long)
    x, o, step, k = np.zeros(len(t)), 0.04, 0.052, 0
    while o < long - 0.12:
        g = t - o
        on = g >= 0
        x += np.where(on, np.exp(-np.clip(g, 0, 1) / 0.009) * np.sin(2 * np.pi * (1180 + 90 * (k % 3)) * g) + 0.5 * np.exp(-np.clip(g, 0, 1) / 0.03) * np.sin(2 * np.pi * 310 * g), 0) * (0.55 + 0.25 * (k % 2))
        o, step, k = o + step, step * 1.115, k + 1
    return x + band(noise(len(t), 30281), 200, 900) * np.clip(1 - t / 2.4, 0, 1) * 0.05


@sound("ombre")
def telefono_a_terra():
    """It shakes on the tiles, twice, and stops."""
    return room(tremito(1.7, 30120, ((0.02, 0.55), (0.85, 1.4))), 0.4, 0.2, 30121)[:int(RATE * 2.0)]


def largo(t, long):
    """In and out, so that one follows the other without a seam."""
    return np.sin(np.pi * np.clip(t / long, 0, 1)) ** 0.7


@sound("ombre")
def velo_calma():
    """Everything far away, as with one's head under water."""
    t = time(8)
    hum = np.sin(2 * np.pi * 73 * t) + 0.7 * np.sin(2 * np.pi * 73.6 * t + 1) + 0.4 * np.sin(2 * np.pi * 110 * t)
    return (hum * 0.5 + band(noise(len(t), 30130), 50, 260) * (1.1 + 0.4 * np.sin(2 * np.pi * 0.21 * t))) * largo(t, 8)


@sound("ombre")
def velo_sveglia():
    """A heart that goes too fast, a thin whistle over it."""
    t = time(8)
    x = np.zeros(len(t))
    for k in range(17):
        for o, g, p in ((0.0, 1.0, 58), (0.17, 0.6, 74)):
            a = 0.15 + 0.455 * k + o
            q = np.clip(t - a, 0, None)
            x += (t >= a) * g * np.sin(2 * np.pi * (p + 24 * np.exp(-q / 0.02)) * q) * np.exp(-q / 0.06)
    return (x + 0.035 * np.sin(2 * np.pi * 3150 * t) * (0.7 + 0.3 * np.sin(2 * np.pi * 0.5 * t)) + 0.12 * band(noise(len(t), 30131), 1800, 5200)) * largo(t, 8)


@sound("ombre")
def velo_visione():
    """Glass that is struck backwards, in no order."""
    x = np.zeros(int(RATE * 8))
    r = rng(30140)
    for k in range(13):
        t = time(1.6)
        p = 330 * 2 ** (r.integers(0, 19) / 12) * r.uniform(0.985, 1.015)
        one = ring(t, [p, p * 2.76, p * 5.4], [0.5, 0.22, 0.1], [1, 0.35, 0.12])[::-1] * np.clip((1.6 - t) / 0.05, 0, 1)
        i = int(RATE * (0.15 + 0.5 * k))
        x[i:i + len(one)] += one[:len(x) - i] * r.uniform(0.4, 0.9)
    t = time(8)
    return room(x, 1.4, 0.7, 30141)[:len(t)] * largo(t, 8)


@sound("ombre")
def velo_crollo():
    """The fall: a low wind that comes from nowhere, a whistle in one's ears."""
    t = time(8)
    wind = band(noise(len(t), 30150), 70, 340) * (1 + 0.55 * np.sin(2 * np.pi * 0.17 * t + 0.6))
    return (wind * 1.1 + 0.05 * np.sin(2 * np.pi * 4180 * t) + 0.24 * np.sin(2 * np.pi * 41 * t)) * largo(t, 8)


@sound("ombre")
def linea_squilla():
    """The tone one hears while it rings at the other end, and somebody who picks up."""
    t = time(2.2)
    tone = band(np.sin(2 * np.pi * 425 * t) + 0.1 * np.sin(2 * np.pi * 850 * t), 300, 3400) * np.clip(t / 0.01, 0, 1) * np.clip((1.1 - t) / 0.02, 0, 1)
    return tone * 0.6 + click(t, 1.62, 1300, 0.014, 30160, 0.5) + band(noise(len(t), 30161), 300, 3000) * (t > 1.63) * 0.03


@sound("ombre")
def linea_voce():
    """A voice that is in no hurry, through a wire: how it goes up and down, not one word of it."""
    t = time(3.1)
    out = np.zeros(len(t))
    vowels = {"a": (760, 1240, 2500), "e": (480, 1850, 2550), "o": (480, 900, 2500), "i": (320, 2200, 2950), "u": (340, 760, 2350)}
    pitch = 176 + 16 * np.sin(2 * np.pi * 0.62 * t + 0.4) - 14 * t / 3.1 + 2.2 * np.sin(2 * np.pi * 5.1 * t)
    phase = 2 * np.pi * np.cumsum(pitch) / RATE
    source = sum(np.sin(h * phase) / h ** 1.15 for h in range(1, 18))
    for k, (a, long, v) in enumerate(((0.06, 0.20, "o"), (0.27, 0.16, "a"), (0.44, 0.24, "e"), (0.80, 0.17, "i"), (0.98, 0.15, "o"), (1.14, 0.26, "a"), (1.62, 0.14, "u"), (1.77, 0.18, "e"), (1.96, 0.16, "a"), (2.13, 0.17, "i"), (2.31, 0.42, "a"))):
        q = np.clip((t - a) / long, 0, 1)
        on = np.sin(np.pi * q) ** 0.6 * ((t > a) & (t < a + long))
        out += on * sum(band(source, f - 90, f + 90) * g for f, g in zip(vowels[v], (1.0, 0.55, 0.25)))
        out += band(noise(len(t), 30170 + k), 1500, 3300) * np.exp(-((t - a) / 0.018) ** 2) * 0.12
    return band(out, 280, 3400) + band(noise(len(t), 30190), 300, 3000) * 0.015


# ---------------------------------------------------------------- the last night of the year (phase 31 [CB-9]): paper that bursts, whistles, sparks that fry, a square that counts. Nothing recorded, nothing measured

def scoppio(seed, low, body, dry, long, wall, wet):
    """A bang as one hears it in a street, five sizes of it: the small ones all edge and over at once, the large ones deep, with a tail that comes back from the houses."""
    t = time(long)
    f = low * (1 + 1.6 * np.exp(-t / 0.012))
    deep = np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / body)
    puff = band(noise(len(t), seed), max(90, low * 0.9), 1600) * np.exp(-t / (body * 0.7)) * 0.9
    edge = band(noise(len(t), seed + 1), 1500, 8500) * np.exp(-t / 0.0045) * dry
    x = np.tanh((deep + puff + edge) * 1.3)
    out = room(x, wall, wet, seed + 2)
    for k, late in enumerate((0.085, 0.19, 0.34)):  # the houses opposite, one after the other
        i = int(RATE * late)
        back = band(np.r_[x, np.zeros(4096)], 80, 1500 - 350 * k)[:len(x)] * wet * (0.42 - 0.11 * k)
        n = min(len(back), len(out) - i)
        if n > 0:
            out[i:i + n] += back[:n]
    return out


@sound("silvestro", group="botto_1")
def botto_1_1():
    return scoppio(3101, 620, 0.008, 1.3, 0.12, 0.22, 0.12)


@sound("silvestro", group="botto_1")
def botto_1_2():
    return scoppio(3104, 700, 0.007, 1.25, 0.12, 0.22, 0.12)


@sound("silvestro", group="botto_1")
def botto_1_3():
    return scoppio(3107, 560, 0.009, 1.2, 0.12, 0.24, 0.12)


@sound("silvestro", group="botto_2")
def botto_2_1():
    return scoppio(3111, 260, 0.026, 1.15, 0.3, 0.6, 0.2)


@sound("silvestro", group="botto_2")
def botto_2_2():
    return scoppio(3114, 238, 0.028, 1.1, 0.3, 0.6, 0.2)


@sound("silvestro", group="botto_2")
def botto_2_3():
    return scoppio(3117, 284, 0.025, 1.2, 0.3, 0.6, 0.2)


@sound("silvestro", group="botto_3")
def botto_3_1():
    return scoppio(3121, 158, 0.05, 1.0, 0.5, 1.1, 0.27)


@sound("silvestro", group="botto_3")
def botto_3_2():
    return scoppio(3124, 146, 0.054, 0.95, 0.5, 1.1, 0.27)


@sound("silvestro", group="botto_4")
def botto_4_1():
    return scoppio(3131, 104, 0.085, 0.85, 0.8, 1.7, 0.34)


@sound("silvestro", group="botto_4")
def botto_4_2():
    return scoppio(3134, 96, 0.09, 0.8, 0.8, 1.7, 0.34)


@sound("silvestro", group="botto_5")
def botto_5_1():
    return scoppio(3141, 68, 0.14, 0.75, 1.2, 2.4, 0.42)


@sound("silvestro", group="botto_5")
def botto_5_2():
    return scoppio(3144, 63, 0.15, 0.7, 1.2, 2.4, 0.42)


def di_la(seed, low, long):
    """One that goes off some streets away: no edge left, only what is deep, and the air it has come through."""
    t = time(0.8)
    x = band(noise(len(t), seed), 50, 300) * np.exp(-t / 0.11) + 0.8 * np.sin(2 * np.pi * low * t) * np.exp(-t / 0.1)
    return room(band(np.r_[np.zeros(2048), x, np.zeros(8192)], 35, 420)[1800:2048 + len(x)], long, 0.6, seed + 1)


@sound("silvestro", group="botto_lontano")
def botto_lontano_1():
    return di_la(3151, 66, 1.6)


@sound("silvestro", group="botto_lontano")
def botto_lontano_2():
    return di_la(3153, 58, 1.8)


@sound("silvestro", group="botto_lontano")
def botto_lontano_3():
    return di_la(3155, 74, 1.5)


@sound("silvestro", group="botto_lontano")
def botto_lontano_4():
    return at(2.4, (0, di_la(3157, 62, 1.5)), (0.42, di_la(3159, 70, 1.4) * 0.6))


def lontananza(seed, many):
    """The whole town at midnight, heard from a window that is shut: a rumble that never stops, and out of it now one, now another."""
    long, r = 9.0, rng(seed)
    t = time(long)
    out = band(noise(len(t), seed), 30, 170) * (0.35 + 0.12 * np.sin(2 * np.pi * t / 4.5)) * 0.8
    one = [di_la(seed + 10 + k, 52 + 7 * k, 1.3) for k in range(4)]
    crack = [scoppio(seed + 40 + 3 * k, 420, 0.012, 0.6, 0.14, 0.5, 0.3) for k in range(3)]
    for start in np.sort(r.uniform(0, long, many)):
        x = one[r.integers(4)] * r.uniform(0.25, 1.0) if r.random() < 0.7 else band(np.r_[crack[r.integers(3)], np.zeros(2048)], 150, 1500) * r.uniform(0.05, 0.2)
        i = int(start * RATE)
        out += np.roll(np.r_[x, np.zeros(max(0, len(out) - len(x)))][:len(out)], i)  # what goes over the end is at the beginning: it joins with itself
    return out


@sound("silvestro", group="rombo_festa")
def rombo_festa_1():
    return lontananza(3200, 46)


@sound("silvestro", group="rombo_rado")
def rombo_rado_1():
    return lontananza(3260, 11)


@sound("silvestro", group="tonfo_tubo")
def tonfo_tubo_1():
    """What leaves the box: a cough of cardboard."""
    t = time(0.3)
    return room(np.sin(2 * np.pi * np.cumsum(120 * (1 + 0.8 * np.exp(-t / 0.02))) / RATE) * np.exp(-t / 0.05) + band(noise(len(t), 3301), 200, 1400) * np.exp(-t / 0.03) * 0.7, 0.4, 0.15, 3302)


@sound("silvestro", group="tonfo_tubo")
def tonfo_tubo_2():
    t = time(0.3)
    return room(np.sin(2 * np.pi * np.cumsum(104 * (1 + 0.8 * np.exp(-t / 0.02))) / RATE) * np.exp(-t / 0.055) + band(noise(len(t), 3303), 180, 1200) * np.exp(-t / 0.035) * 0.7, 0.4, 0.15, 3304)


def sibila(seed, a, b, long):
    """A whistle that climbs, with the paper that trembles in it, and the air behind."""
    t = time(long)
    q = t / long
    f = a + (b - a) * q ** 0.8 + 45 * np.sin(2 * np.pi * 23 * t)
    tone = np.sin(2 * np.pi * np.cumsum(f) / RATE) + 0.35 * np.sin(4 * np.pi * np.cumsum(f) / RATE)
    return (tone * 0.5 * np.minimum(1, q * 9) + band(noise(len(t), seed), 900, 6000) * 0.3 * np.exp(-t / (long * 0.5))) * (1 - q) ** 0.45


@sound("silvestro", group="sibilo_razzo")
def sibilo_razzo_1():
    return room(sibila(3311, 1500, 3300, 1.1), 0.5, 0.1, 3312)


@sound("silvestro", group="sibilo_razzo")
def sibilo_razzo_2():
    return room(sibila(3313, 1750, 3700, 0.95), 0.5, 0.1, 3314)


def frigge(seed, long, many, low, high, air):
    """Sparks: so many tiny clicks that they are one sound; it goes round and joins with itself."""
    n, r = int(RATE * long), rng(seed)
    out = np.zeros(n)
    one = np.exp(-np.arange(140) / 26.0)
    for i in r.integers(0, n, many):
        k = (i + np.arange(140)) % n
        out[k] += one * r.normal(0, 1) * r.uniform(0.3, 1.0) * np.cos(np.arange(140) * r.uniform(0.6, 1.9))
    hiss = np.fft.irfft(np.fft.rfft(r.normal(0, 1, n)) * (1 / (1 + (low / np.maximum(np.fft.rfftfreq(n, 1 / RATE), 1)) ** 6) / (1 + (np.fft.rfftfreq(n, 1 / RATE) / high) ** 6)), n)
    return out / np.max(np.abs(out)) + air * hiss / np.max(np.abs(hiss))


@sound("silvestro", group="sfrigolio")
def sfrigolio_1():
    return frigge(3321, 2.0, 900, 3500, 12000, 0.25)


@sound("silvestro", group="getto_fontana")
def getto_fontana_1():
    return frigge(3322, 2.0, 520, 900, 6500, 0.75)


@sound("silvestro", group="miccia_botto")
def miccia_botto_1():
    return frigge(3323, 1.2, 160, 2200, 8000, 0.5)


def cielo(seed, many, long):
    """Little stars that crackle as they fall."""
    r = rng(seed)
    out = np.zeros(int(RATE * (long + 0.3)))
    for s in np.sort(r.beta(1.6, 2.6, many)) * long:
        x = scoppio(seed + int(s * 1000), r.uniform(700, 1500), 0.005, 1.2, 0.05, 0.12, 0.1) * r.uniform(0.2, 1.0)
        i = int(s * RATE)
        m = min(len(x), len(out) - i)
        out[i:i + m] += x[:m]
    return room(out, 0.9, 0.22, seed + 1)


@sound("silvestro", group="crepitio_cielo")
def crepitio_cielo_1():
    return cielo(3331, 60, 1.3)


@sound("silvestro", group="crepitio_cielo")
def crepitio_cielo_2():
    return cielo(3337, 44, 1.1)


@sound("silvestro")
def schiocco_carta():
    """The tube one pulls: a pop, and all that paper in the air."""
    t = time(1.3)
    rustle = band(noise(len(t), 3341), 2500, 9000) * np.exp(-t / 0.35) * np.minimum(1, t / 0.05) * (0.5 + 0.5 * np.abs(np.sin(2 * np.pi * 9 * t + np.sin(31 * t)))) * 0.22
    return at(1.4, (0, scoppio(3342, 480, 0.012, 1.1, 0.16, 0.3, 0.14)), (0.02, rustle))


@sound("silvestro")
def tappo_spumante():
    """A cork: round, with nothing dry in it, and what comes after it."""
    t = time(1.5)
    pop = np.sin(2 * np.pi * np.cumsum(430 + 520 * np.minimum(1, t / 0.018)) / RATE) * np.exp(-t / 0.016)
    fizz = band(noise(len(t), 3351), 3500, 11000) * np.minimum(1, np.maximum(0, t - 0.03) / 0.05) * np.exp(-np.maximum(0, t - 0.08) / 0.45) * 0.2
    return room(pop + fizz + band(noise(len(t), 3352), 300, 1500) * np.exp(-t / 0.008) * 0.35, 0.4, 0.12, 3353)


def calici(seed, pitches):
    t = time(1.1)
    return sum(np.r_[np.zeros(int(RATE * late)), ring(t, [p, p * 2.71, p * 5.1], [0.28, 0.14, 0.06], [1, 0.4, 0.18]) * loud][:len(t)] for p, late, loud in pitches) + band(noise(len(t), seed), 4000, 12000) * np.exp(-t / 0.003) * 0.4


@sound("silvestro", group="calici")
def calici_1():
    return calici(3361, ((2210, 0, 1), (2480, 0.012, 0.7)))


@sound("silvestro", group="calici")
def calici_2():
    return calici(3362, ((1980, 0, 1), (2630, 0.02, 0.8), (2310, 0.16, 0.5)))


FORMANTS = {"a": (760, 1240, 2500), "e": (480, 1850, 2550), "i": (320, 2200, 2950), "o": (480, 900, 2500), "u": (340, 760, 2350)}


def folla(seed, vowels, long, people, rise=0.0, spread=0.05):
    """Many people who say the same thing, each a little before or after, each with their own voice: one hears a square, not one word of anybody."""
    t, r = time(long), rng(seed)
    out = np.zeros(len(t))
    for _ in range(people):
        pitch = r.choice([118, 132, 146, 196, 214, 236, 262]) * r.uniform(0.94, 1.06) * (1 + rise * t / long + 0.012 * np.sin(2 * np.pi * r.uniform(4.5, 6) * t + r.uniform(0, 6)))
        source = sum(np.sin(h * 2 * np.pi * np.cumsum(pitch) / RATE + h) / h ** 1.2 for h in range(1, 14))
        late = r.uniform(0, spread)
        for k, v in enumerate(vowels):
            a, b = late + long * 0.86 * k / len(vowels), late + long * 0.86 * (k + 0.86) / len(vowels)
            on = np.clip((t - a) / 0.03, 0, 1) * np.clip((b - t) / 0.06, 0, 1)
            if on.any():
                out += on * sum(band(source, f - 95, f + 95) * g for f, g in zip(FORMANTS[v], (1.0, 0.5, 0.22))) * r.uniform(0.5, 1.0)
    return out / np.max(np.abs(out))


@sound("silvestro", group="conto_folla")
def conto_folla_1():
    return room(folla(3371, "ei", 0.72, 9), 1.2, 0.3, 3372)


@sound("silvestro", group="conto_folla")
def conto_folla_2():
    return room(folla(3373, "ue", 0.72, 9), 1.2, 0.3, 3374)


@sound("silvestro", group="conto_folla")
def conto_folla_3():
    return room(folla(3375, "oe", 0.72, 9), 1.2, 0.3, 3376)


@sound("silvestro")
def auguri_folla():
    """Midnight in the square: one long shout, hands, whistles."""
    long = 5.5
    t = time(long)
    shout = folla(3381, "e", 2.2, 9, 0.12, 0.25)
    more = folla(3382, "aui", 2.4, 8, 0.05, 0.6)
    roar = band(noise(len(t), 3383), 250, 2600) * np.minimum(1, t / 0.25) * np.exp(-np.maximum(0, t - 1.2) / 1.7)
    claps, r = np.zeros(len(t)), rng(3384)
    for s in r.uniform(0.7, long - 0.1, 240):
        i, c = int(s * RATE), band(noise(900, int(s * 5000)), 700, 4500) * np.exp(-np.arange(900) / 170) * r.uniform(0.2, 0.7)
        claps[i:i + 900] += c[:max(0, len(claps) - i)]
    whistle = sum(np.r_[np.zeros(int(RATE * s)), sibila(3385 + k, 1500 + 300 * k, 2600 + 200 * k, 0.5) * 0.28, np.zeros(len(t))][:len(t)] for k, s in enumerate((0.9, 1.9, 3.1)))
    return room(at(long, (0, shout), (1.7, more * 0.8)) + roar * 0.35 + claps * np.exp(-np.maximum(0, t - 3.6) / 0.9) * 0.55 + whistle, 1.6, 0.25, 3389)


@sound("silvestro", group="soffiatore")
def soffiatore_1():
    """The thing with which leaves and paper are blown together: a small engine, and all that air."""
    n = int(RATE * 2.0)
    t = np.arange(n) / RATE
    air = np.fft.irfft(np.fft.rfft(noise(n, 3392)) * (1 / (1 + (420 / np.maximum(np.fft.rfftfreq(n, 1 / RATE), 1)) ** 4) / (1 + (np.fft.rfftfreq(n, 1 / RATE) / 4600) ** 4)), n)
    return engine(2.0, 118, [(1, 1.0), (2, 0.6), (3, 0.5), (4, 0.3), (6, 0.2)], 0.2, 600, 4000, 3393, beat=0.2) * 0.45 + air / np.max(np.abs(air)) * 0.6


@sound("silvestro")
def filo_acqua():
    """A hot wire in a bucket."""
    t = time(0.7)
    return band(noise(len(t), 3395), 2500, 9000) * np.exp(-t / 0.12) * np.minimum(1, t / 0.01) + ring(t, [900, 1400], [0.03, 0.02], [0.3, 0.2])


VERSI = {"quaglia": 70, "tordo": 80, "merlo": 60, "colombaccio": 80, "gazza": 80, "coturnice": 90, "gheppio": 110, "poiana": 160, "barbagianni": 90, "upupa": 100, "cardellino": 48, "pettirosso": 44, "cinghiale": 48}
REACH = {**{"verso_" + n: far for n, far in VERSI.items()}, "frullo_ali": 34, "fruscio_macchia": 20, "corno_inizio": 340, "corno_fine": 340, "corno_ferma": 340, "richiamo_elettronico": 110, "cane_annusa": 14, "cane_ansima": 14, "fischio_cane": 120, "termos_versa": 12, "macchina_piattelli": 60, "piattello_rotto": 90, "colpo_tiro": 56, "colpo_caccia": 96, "colpo_ovattato": 40, "pattuglia_passa": 60, "colpo_scuola": 90, "vernice_sbuffo": 46, "vernice_schizzo": 34, "tonfo_legno": 40, "colpi_lontani": 40, "tiro_mezzo": 200, "bersaglio_legno": 120, "motore_modellino": 110, "vetri_tremano": 14, "sirena_allerta": 260, "colpo_lontano": 420, "pompa_idrovora": 34, "giuramento_grido": 90, "applausi_piazza": 60, **{"fanfara_" + n: 96 for n in ("corsa", "piazza", "saluto")}, "cerimonia_corona": 72, "cerimonia_silenzio": 84, **{"squillo_" + n: 190 for n in ("sveglia", "alzabandiera", "adunata", "ammainabandiera", "silenzio")}, **{"caserma_" + n: 120 for n in ("passo", "motore", "fischio", "ferro", "fanfara")}, "sirena_ambulanza": 110, "pale_elicottero": 160, "ruote_barella": 20, "portelloni": 28, "band_pub": 40, "disco_battito": 64, "scopa_strada": 20, "clacson_pesante": 48, "braccio_idraulico": 40, "cesoia_morsa": 32, "sirena_pompieri": 110, "gong_caserma": 48, "organo_concerto": 52, "campanaccio": 40, "fuoco_crepitio": 60, "elicottero_aib": 400, "anfibio_aib": 500, "lancio_acqua": 200, "motore_autobus": 36, "motore_blindato": 44, "motore_cingolato": 56, "motore_trattore": 44, "motore_utilitaria": 24, "motore_motorino": 28, "motore_motocarro": 28, "clacson_saluto": 48, "onde_mura": 40, "mulino_pale": 32, "stadio_cori": 320, "opera_aria": 150, "treno_tromba": 260, "treno_passa": 64, "funivia_rulli": 48, "funivia_stazione": 28, "funivia_porte": 14, "vento_quota": 8, "ciaccula": 40, "tamburo": 56, "tamburo_rullo": 56, "sirena_nave": 320, "tromba_barca": 140}

REACH.update({"botto_1": 24, "botto_2": 48, "botto_3": 72, "botto_4": 96, "botto_5": 128, "botto_lontano": 64, "rombo_festa": 32, "rombo_rado": 32, "tonfo_tubo": 40, "sibilo_razzo": 56, "sfrigolio": 12, "getto_fontana": 24, "miccia_botto": 12, "crepitio_cielo": 72,
              "conto_folla": 90, "auguri_folla": 90, "soffiatore": 40})
LOOPS.update({"rombo_festa_1", "rombo_rado_1", "sfrigolio_1", "getto_fontana_1", "miccia_botto_1", "soffiatore_1"})

# ---------------------------------------------------------------- the life of every day (phase 32)

@sound("quotidiano", group="biglietto_coda")
def biglietto_coda_1():
    """The machine of the numbers: a little motor, a blade, the paper that comes away."""
    t = time(0.34)
    motor = band(noise(len(t), 3401), 500, 2600) * (0.6 + 0.4 * np.sign(np.sin(2 * np.pi * 46 * t))) * np.where(t < 0.26, 1, 0) * 0.35
    paper = band(noise(int(RATE * 0.12), 3402), 2200, 8200) * np.exp(-time(0.12) / 0.03)
    return room(at(0.6, (0, soft(motor, 0.01, 0.02)), (0.27, clack(3403, 1500) * 0.4), (0.4, paper * 0.7)), 0.3, 0.12, 3404)


@sound("quotidiano", group="campanello_coda")
def campanello_coda_1():
    """Two notes of an electric gong, a third apart: the second lower, as in every office."""
    def note(pitch, seed):
        t = time(1.1)
        return ring(t, (pitch, pitch * 2.0, pitch * 3.01), (0.42, 0.2, 0.09), (1, 0.3, 0.12)) + 0.02 * noise(len(t), seed) * np.exp(-t / 0.01)
    return room(at(1.8, (0, note(659.3, 3411)), (0.42, note(523.3, 3412))), 0.7, 0.2, 3413)


@sound("quotidiano", group="bussa_porta")
def bussa_porta_1():
    """Knuckles on a front door: three, the last a little later."""
    def knock(seed, pitch):
        t = time(0.2)
        return ring(t, (pitch, pitch * 1.9, pitch * 3.3), (0.05, 0.026, 0.012), (1, 0.5, 0.25)) + band(noise(len(t), seed), 300, 2400) * np.exp(-t / 0.008) * 0.6
    return room(at(1.0, (0, knock(3421, 142)), (0.2, knock(3422, 138) * 0.9), (0.46, knock(3423, 146))), 0.5, 0.24, 3424)


@sound("quotidiano", group="ah_strada")
def ah_strada_1():
    """The light comes back: some twenty people along a street, each with their own voice, all with the same vowel."""
    r, long = rng(3451), 1.9
    out = np.zeros(int(RATE * long))
    for k in range(22):
        t = time(r.uniform(0.6, 1.1))
        pitch = r.choice((118, 132, 176, 205, 232, 262)) * r.uniform(0.94, 1.06) * (1 + 0.22 * np.exp(-((t - 0.16) / 0.13) ** 2) - 0.18 * t)
        phase = 2 * np.pi * np.cumsum(pitch) / RATE
        voice = sum(np.sin(n * phase) / n ** 0.8 * np.exp(-((n * 190 - f) / w) ** 2) for n in range(1, 16) for f, w in ((760, 260), (1220, 300), (2600, 500)))
        voice = voice * np.minimum(1, t / 0.06) * np.exp(-np.maximum(0, t - 0.35) / 0.16) + band(noise(len(t), 3460 + k), 600, 3000) * 0.05 * np.exp(-t / 0.3)
        i = int(RATE * r.uniform(0, 0.34))
        out[i:i + len(voice)] += voice[:len(out) - i] * r.uniform(0.25, 1)
    return room(out, 1.1, 0.4, 3452)


@sound("quotidiano", group="scatto_cabina")
def scatto_cabina_1():
    """The lamp of the booth: a click, a pop, and the little whistle while it gets ready again."""
    t = time(0.9)
    whistle = np.sin(2 * np.pi * np.cumsum(2600 + 2900 * t / 0.9) / RATE) * np.minimum(1, t / 0.2) * np.exp(-t / 0.6) * 0.05
    pop = band(noise(int(RATE * 0.08), 3441), 300, 5200) * np.exp(-time(0.08) / 0.012)
    return room(at(1.1, (0, clack(3442, 1900) * 0.4), (0.03, pop), (0.08, whistle)), 0.3, 0.14, 3443)


# ---------------------------------------------------------------- the matches one plays (phase 32)

def bounce(seed, pitch, long=0.16, dull=900, slap=0.5):
    """A ball full of air against something: its own low note that falls, and the slap of its skin."""
    t = time(long)
    fall = pitch * (1 + 0.5 * np.exp(-t / 0.012))
    body = np.sin(2 * np.pi * np.cumsum(fall) / RATE) * np.exp(-t / (long * 0.28))
    return body + slap * band(noise(len(t), seed), 200, dull) * np.exp(-t / 0.009)


@sound("quotidiano", group="palla_terra")
def palla_terra_1():
    """A ball of the basket on the asphalt."""
    return room(bounce(3501, 92, 0.2, 1500, 0.8), 0.25, 0.1, 3502)


@sound("quotidiano", group="palla_terra")
def palla_terra_2():
    return room(bounce(3503, 86, 0.22, 1300, 0.7), 0.25, 0.1, 3504)


@sound("quotidiano", group="palla_ferro")
def palla_ferro_1():
    """On the ring: iron that sings, and the pole that shakes after it."""
    t = time(0.9)
    iron = ring(t, (412, 688, 1130, 1790), (0.32, 0.2, 0.12, 0.05), (1, 0.6, 0.4, 0.2))
    return room(iron * 0.8 + np.pad(bounce(3505, 104, 0.16, 1200, 0.5), (0, len(t) - int(RATE * 0.16)))[:len(t)], 0.5, 0.12, 3506)


@sound("quotidiano", group="palla_tabellone")
def palla_tabellone_1():
    """On the board: a dull knock on wood, big as a table."""
    t = time(0.42)
    wood = ring(t, (128, 236, 371), (0.09, 0.06, 0.03), (1, 0.6, 0.3))
    return room(wood + band(noise(len(t), 3507), 200, 1700) * np.exp(-t / 0.012) * 0.7, 0.3, 0.12, 3508)


@sound("quotidiano", group="retina")
def retina_1():
    """Nothing but the net: the best sound there is."""
    t = time(0.5)
    shape = np.minimum(1, t / 0.03) * np.exp(-t / 0.11)
    return room(band(noise(len(t), 3509), 1500, 7200) * shape * (0.7 + 0.3 * np.sin(2 * np.pi * 31 * t)), 0.3, 0.1, 3510)


@sound("quotidiano", group="tocco_volley")
def tocco_volley_1():
    """A volleyball on the forearms."""
    return room(bounce(3511, 168, 0.13, 2600, 1.1), 0.22, 0.08, 3512)


@sound("quotidiano", group="tocco_volley")
def tocco_volley_2():
    return room(bounce(3513, 186, 0.12, 3000, 1.3), 0.22, 0.08, 3514)


@sound("quotidiano", group="colpo_racchetta")
def colpo_racchetta_1():
    """The strings, a little out of tune, and the felt."""
    t = time(0.26)
    strings = ring(t, (548, 1094, 1660), (0.05, 0.03, 0.015), (1, 0.5, 0.2))
    return room(strings * 0.7 + bounce(3515, 240, 0.26, 3600, 1.2) * 0.8, 0.28, 0.1, 3516)


@sound("quotidiano", group="colpo_padel")
def colpo_padel_1():
    """The solid racket: a dry pop."""
    t = time(0.18)
    return room(ring(t, (760, 1240), (0.02, 0.012), (1, 0.6)) + band(noise(len(t), 3517), 500, 4200) * np.exp(-t / 0.007), 0.26, 0.12, 3518)


@sound("quotidiano", group="palla_vetro")
def palla_vetro_1():
    """On the glass of the padel, which gives and gives back."""
    t = time(0.6)
    glass = ring(t, (196, 322, 1480), (0.16, 0.12, 0.03), (1, 0.7, 0.16))
    return room(glass * 0.8 + band(noise(len(t), 3519), 300, 2600) * np.exp(-t / 0.01) * 0.6, 0.4, 0.14, 3520)


@sound("quotidiano", group="palla_rete")
def palla_rete_1():
    """Into the net: the rustle of the cords, and a sigh."""
    t = time(0.4)
    return room(band(noise(len(t), 3521), 400, 3000) * np.minimum(1, t / 0.02) * np.exp(-t / 0.09), 0.25, 0.08, 3522)


@sound("quotidiano", group="calcio_palla")
def calcio_palla_1():
    """The foot on the leather."""
    return room(bounce(3523, 118, 0.18, 1900, 1.3), 0.3, 0.1, 3524)


@sound("quotidiano", group="calcio_palla")
def calcio_palla_2():
    return room(bounce(3525, 104, 0.2, 1600, 1.2), 0.3, 0.1, 3526)


@sound("quotidiano", group="boccia_boccia")
def boccia_boccia_1():
    """One bowl against another: two stones that know each other."""
    t = time(0.3)
    return room(ring(t, (1420, 2310, 3170), (0.03, 0.018, 0.01), (1, 0.6, 0.3)) + band(noise(len(t), 3527), 900, 5200) * np.exp(-t / 0.004) * 0.7, 0.3, 0.12, 3528)


@sound("quotidiano", group="boccia_terra")
def boccia_terra_1():
    """A bowl put down on beaten earth, and rolling on it."""
    t = time(1.5)
    roll = band(noise(len(t), 3529), 90, 620) * np.minimum(1, t / 0.08) * np.exp(-t / 0.7) * (0.75 + 0.25 * np.sin(2 * np.pi * 7 * t))
    return room(roll * 0.8 + np.pad(bounce(3530, 74, 0.2, 600, 0.5), (0, len(t) - int(RATE * 0.2)))[:len(t)], 0.25, 0.06, 3531)


def sung(notes, step, seed, vowel, breath=0.03, low=1.0):
    """A man who is no singer: note after note, sliding from one to the next."""
    long = step * len(notes) + 0.25
    t = time(long)
    curve = np.full(len(t), float(notes[0]))
    for k, n in enumerate(notes):
        curve[int(k * step * RATE):] = n
    curve = np.convolve(np.pad(curve, 1500, mode="edge"), np.ones(3001) / 3001, mode="valid")[:len(t)] * low
    out = voice(t, curve, vowel, 5.1) + breath * band(noise(len(t), seed), 500, 3400)
    return out * np.minimum(1, t / 0.05) * np.minimum(1, np.maximum(0, long - t) / 0.22)


@sound("quotidiano", group="cialoma_voce")
def cialoma_voce_1():
    """The one who gives the time to the net: a line that goes up and comes down, on an open vowel. The tune is ours."""
    line = np.concatenate([sung((146.8, 174.6, 196.0), 0.42, 3541, (760, 1180, 2600)), sung((196.0, 174.6, 164.8, 146.8), 0.36, 3542, (560, 980, 2500))])
    return room(line, 0.9, 0.28, 3543)


@sound("quotidiano", group="cialoma_coro")
def cialoma_coro_1():
    """The answer: eight men, not all on the note, and the breath of the pull at the end."""
    r, long = rng(3544), 1.35
    out = np.zeros(int(RATE * long))
    for k in range(8):
        part = sung((146.8, 110.0), 0.34, 3545 + k, ((520, 900, 2400), (620, 1050, 2500))[k % 2], 0.05, r.uniform(0.985, 1.015) * (0.5 if k % 4 == 3 else 1.0))
        i = int(RATE * r.uniform(0, 0.05))
        part = part[:len(out) - i]
        out[i:i + len(part)] += part * r.uniform(0.6, 1)
    t = time(0.4)
    out[int(RATE * 0.75):int(RATE * 0.75) + len(t)] += band(noise(len(t), 3560), 300, 2200) * np.minimum(1, t / 0.05) * np.exp(-t / 0.12) * 1.4
    return room(out, 1.0, 0.3, 3561)


@sound("quotidiano", group="voga")
def voga_1():
    """The word of the helmsman, in two breaths: the second falls on the oars."""
    first, second = sung((196.0,), 0.2, 3571, (480, 860, 2400)), sung((233.1, 146.8), 0.16, 3572, (780, 1240, 2600))
    return room(at(0.95, (0, first * 0.8), (0.22, second * 1.2)), 0.6, 0.2, 3573)


@sound("quotidiano", group="fusa")
def fusa_1():
    """A cat that is pleased: twenty-five small breaths of the throat a second, in and out."""
    long = 2.6
    t = time(long)
    rate = 25 * (1 + 0.05 * np.sin(2 * np.pi * 0.4 * t))
    beat = 0.5 + 0.5 * np.sin(2 * np.pi * np.cumsum(rate) / RATE)
    breath = 0.62 + 0.38 * np.sin(2 * np.pi * t / 1.3)
    low = band(noise(len(t), 3751), 40, 260) + 0.35 * band(noise(len(t), 3752), 260, 900)
    return low * beat ** 2.2 * breath * np.minimum(1, t / 0.25) * np.minimum(1, (long - t) / 0.3)


@sound("quotidiano", group="tappo_serbatoio")
def tappo_serbatoio_1():
    """The cap of a tank: two turns of a thread, and the breath of what was shut in."""
    turn = lambda seed: band(noise(int(RATE * 0.09), seed), 900, 5200) * np.hanning(int(RATE * 0.09))
    breath = band(noise(int(RATE * 0.22), 3703), 400, 2600) * np.exp(-time(0.22) / 0.07) * 0.5
    return room(at(0.62, (0, turn(3701)), (0.13, turn(3702) * 0.8), (0.27, breath)), 0.2, 0.1, 3704)


@sound("quotidiano", group="erogatore_pompa")
def erogatore_pompa_1():
    """The nozzle on its hook: a knock of metal with a spring behind it."""
    t = time(0.3)
    ring = sum(a * np.sin(2 * np.pi * f * t) * np.exp(-t / d) for f, a, d in ((412, 0.9, 0.05), (987, 0.5, 0.035), (1730, 0.35, 0.028), (2610, 0.2, 0.02)))
    return room(ring + 0.5 * band(noise(len(t), 3711), 500, 5200) * np.exp(-t / 0.012), 0.3, 0.14, 3712)


@sound("quotidiano", group="eroga_pompa")
def eroga_pompa_1():
    """The litres that run: the hum of the motor, the wheel that counts, the pipe that breathes. It joins with the next."""
    long = 0.62
    t = time(long)
    hum = 0.35 * np.sin(2 * np.pi * 98 * t) + 0.2 * np.sin(2 * np.pi * 196 * t) + 0.08 * np.sin(2 * np.pi * 294 * t)
    flow = 0.22 * band(noise(len(t), 3721), 300, 1900) * (1 + 0.25 * np.sin(2 * np.pi * 9.7 * t))
    ticks = np.zeros(len(t))
    for k in range(8):
        i = int(RATE * (0.02 + k * 0.077))
        x = band(noise(int(RATE * 0.012), 3730 + k), 1800, 7200) * np.exp(-time(0.012) / 0.003) * 0.35
        ticks[i:i + len(x)] += x[:len(ticks) - i]
    return (hum + flow + ticks) * np.minimum(1, t / 0.05) * np.minimum(1, (long - t) / 0.05)


@sound("quotidiano", group="scatto_erogatore")
def scatto_erogatore_1():
    """The click of the nozzle that has had enough."""
    t = time(0.16)
    return room(sum(a * np.sin(2 * np.pi * f * t) * np.exp(-t / d) for f, a, d in ((1240, 0.8, 0.012), (2380, 0.5, 0.009), (620, 0.6, 0.02))) + band(noise(len(t), 3741), 900, 8000) * np.exp(-t / 0.004), 0.18, 0.12, 3742)


def reed(pitch, long):
    """An accordion on a note: two reeds a little apart, that beat."""
    t = time(long)
    out = sum(np.sin(2 * np.pi * pitch * k * f * t) / k ** 1.1 for k in range(1, 9) for f in (0.9965, 1.0035))
    return out * np.minimum(1, t / 0.03) * np.minimum(1, np.maximum(0, long - t) / 0.05)


@sound("quotidiano", group="valzer")
def valzer_1():
    """A waltz of ours for an accordion that has seen many Fridays: twenty-four bars of three beats, each of eleven ticks, so that the steps fall on the one."""
    beat = 11 / 20
    chords = "C C G G G G C C F F C C G G C C A A D D G G C C".split()
    bass = {"C": (65.4, (261.6, 329.6, 392.0)), "G": (98.0, (246.9, 293.7, 392.0)), "F": (87.3, (261.6, 349.2, 440.0)), "A": (110.0, (277.2, 329.6, 440.0)), "D": (73.4, (293.7, 370.0, 440.0))}
    tune = [(523.3, 2), (587.3, 1), (659.3, 3), (587.3, 2), (523.3, 1), (493.9, 3), (587.3, 2), (659.3, 1), (698.5, 3), (659.3, 2), (587.3, 1), (523.3, 3), (698.5, 2), (784.0, 1), (880.0, 3), (784.0, 2), (698.5, 1), (659.3, 3),
            (587.3, 1), (659.3, 1), (698.5, 1), (587.3, 3), (523.3, 2), (587.3, 1), (523.3, 3), (554.4, 2), (659.3, 1), (880.0, 3), (740.0, 2), (659.3, 1), (587.3, 3), (698.5, 1), (587.3, 1), (493.9, 1), (587.3, 3), (523.3, 2), (392.0, 1), (523.3, 3)]
    out = np.zeros(int(RATE * (len(chords) * 3 * beat + 1.2)))

    def put(x, when, much):
        i = int(when * RATE)
        x = x[:max(0, len(out) - i)]
        out[i:i + len(x)] += x * much
    for bar, name in enumerate(chords):
        low, chord = bass[name]
        put(reed(low * 2, beat * 0.85), bar * 3 * beat, 0.34)
        for k in (1, 2):
            for f in chord:
                put(reed(f, beat * 0.42), (bar * 3 + k) * beat, 0.085)
    at_ = 0
    for pitch, beats in tune:
        put(reed(pitch, beats * beat * 0.95), at_ * beat, 0.24)
        at_ += beats
    assert at_ == len(chords) * 3, at_
    return room(band(out, 60, 5200), 0.8, 0.2, 3580)


@sound("quotidiano", group="tamburo_prova")
def tamburo_prova_1():
    """A small drum struck in a room."""
    return room(skin(3581, 168, 0.22, 0.4), 0.35, 0.16, 3582)


def laugh(seed, pitch, times, quick):
    """Somebody who laughs: so many short breaths on a vowel, each lower than the one before."""
    r = rng(seed)
    long = times * quick + 0.3
    out = np.zeros(int(RATE * long))
    for k in range(times):
        t = time(quick * 0.8)
        f0 = pitch * (1.08 - 0.05 * k) * (1 + 0.1 * np.exp(-t / 0.03))
        x = voice(t, f0 * np.ones(len(t)), (720, 1250, 2700), 6) * np.minimum(1, t / 0.012) * np.exp(-t / (quick * 0.35)) + 0.12 * band(noise(len(t), seed * 7 + k), 700, 4200) * np.exp(-t / 0.05)
        i = int(RATE * (k * quick + r.uniform(0, 0.012)))
        x = x[:len(out) - i]
        out[i:i + len(x)] += x * (1 - 0.09 * k)
    return out


@sound("quotidiano", group="risatina")
def risatina_1():
    """A child behind a corner who cannot keep it in."""
    return room(laugh(3583, 392, 5, 0.13), 0.4, 0.2, 3584)


@sound("quotidiano", group="risate_sala")
def risate_sala_1():
    """A small hall that laughs: some fifteen people, one of them always too late."""
    r, long = rng(3585), 2.4
    out = np.zeros(int(RATE * long))
    for k in range(15):
        x = laugh(3590 + k, r.choice((118, 132, 176, 205, 233, 262, 311)) * r.uniform(0.95, 1.05), int(r.integers(4, 8)) if hasattr(r, "integers") else r.randint(4, 7), r.uniform(0.13, 0.19))
        i = int(RATE * (r.uniform(0, 0.4) if k else 1.0))
        x = x[:len(out) - i]
        out[i:i + len(x)] += x * r.uniform(0.35, 1)
    return room(out, 1.2, 0.4, 3606)


@sound("quotidiano", group="tosse_sala")
def tosse_sala_1():
    """A line that has not come off: a chair, and somebody who coughs."""
    def cough(seed, pitch):
        t = time(0.24)
        return (band(noise(len(t), seed), 260, 2600) + 0.4 * voice(t, pitch * np.ones(len(t)), (600, 1000, 2400), 0)) * np.minimum(1, t / 0.008) * np.exp(-t / 0.06)
    creak = band(noise(int(RATE * 0.35), 3611), 180, 900) * np.hanning(int(RATE * 0.35)) * 0.5
    return room(at(1.7, (0, creak), (0.6, cough(3612, 122)), (0.92, cough(3613, 112) * 0.7)), 1.0, 0.4, 3614)


@sound("quotidiano", group="attimo")
def attimo_1():
    """The moment has come: a soft tick, for who looks at the ball and not at the ring."""
    t = time(0.07)
    return ring(t, (1180, 2360), (0.02, 0.01), (1, 0.3)) * 0.6


@sound("quotidiano", group="tatami")
def tatami_1():
    """Somebody who knows how to fall, on the mat."""
    t = time(0.6)
    return room(band(noise(len(t), 3533), 40, 420) * np.exp(-t / 0.07) + band(noise(len(t), 3534), 300, 1900) * np.exp(-t / 0.02) * 0.5, 0.4, 0.12, 3535)


if __name__ == "__main__":
    wanted = sys.argv[1:] or list(MADE)
    for name in wanted:
        feature, _, make = MADE[name]
        path = os.path.join(FEATURES, feature, "client", "resources", "assets", "trapani_mafia", "sounds", feature, name + ".ogg")
        x = make()
        pack(name, x, path)
        print("%-16s %.2f s, %d bytes" % (name, len(x) / RATE, os.path.getsize(path)))
    table()
