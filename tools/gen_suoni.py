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
    tail = band(tail, 200, 5200)
    tail /= np.sqrt(np.sum(tail ** 2))
    wet = np.convolve(x, tail)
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


# ---------------------------------------------------------------- writing

def pack(name, x, path):
    x = np.asarray(x, np.float64)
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
    """sounds.json: one event for each group, with its variants; what is heard from afar is streamed or not by its length."""
    out = {"gabbiano": {"subtitle": "subtitles.trapani_mafia.gabbiano", "sounds": ["trapani_mafia:fauna/gabbiano%d" % k for k in range(1, 5)]}}
    for name, (feature, group, _) in MADE.items():
        entry = out.setdefault(group, {"subtitle": "subtitles.trapani_mafia." + group, "sounds": []})
        reach = REACH.get(group)
        entry["sounds"].append("trapani_mafia:%s/%s" % (feature, name) if reach is None else {"name": "trapani_mafia:%s/%s" % (feature, name), "attenuation_distance": reach})
    with open(TABLE, "w", encoding="utf-8", newline="\n") as f:
        json.dump(out, f, ensure_ascii=False, indent=2)
        f.write("\n")


# from how far one hears it, in blocks, when it is more than sixteen
REACH = {"ciaccula": 40, "tamburo": 56, "tamburo_rullo": 56, "sirena_nave": 320, "tromba_barca": 140}

if __name__ == "__main__":
    wanted = sys.argv[1:] or list(MADE)
    for name in wanted:
        feature, _, make = MADE[name]
        path = os.path.join(FEATURES, feature, "client", "resources", "assets", "trapani_mafia", "sounds", feature, name + ".ogg")
        x = make()
        pack(name, x, path)
        print("%-16s %.2f s, %d bytes" % (name, len(x) / RATE, os.path.getsize(path)))
    table()
