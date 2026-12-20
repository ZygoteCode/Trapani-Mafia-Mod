#!/usr/bin/env python3
"""
The music of the town (phase 16 [NC-89]): original pieces composed here, note by note, and played by instruments made from nothing, sample by sample:
the plucked string of a guitar and of a mandolin (Karplus-Strong), the reeds of an accordion, a tambourine, a double bass, a pad of strings, a bell,
a drum. No recording of anybody and no music of anybody.

    python -P -E tools/gen_musica.py [name...]

  tarantella      the feasts: 6/8 in A harmonic minor, accordion, mandolin, tambourine and bass, A A B A
  marina          the evening by the sea: a guitar that plays arpeggios in D minor, a soft accordion over it, the waves under
  notte           the night: four slow chords of strings, a bell now and then
  inseguimento    the chase: an ostinato of low strings in E (the mode of Sicilian songs, with the raised third), drums
  sigla_radio     the jingle of Radio Tramontana on the car radio

Written into the events feature (sounds/musica/*.ogg, mono, packed with ffmpeg) and into the shared sounds.json, streamed.
"""
import json
import os
import subprocess
import sys

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "events", "client", "resources", "assets", "trapani_mafia", "sounds", "musica")
TABLE = os.path.join(ROOT, "src", "features", "personaggi", "client", "resources", "assets", "trapani_mafia", "sounds.json")
RATE = 44100
NAMES = {"C": 0, "C#": 1, "Db": 1, "D": 2, "D#": 3, "Eb": 3, "E": 4, "F": 5, "F#": 6, "Gb": 6, "G": 7, "G#": 8, "Ab": 8, "A": 9, "A#": 10, "Bb": 10, "B": 11}


def hz(note):
    """The frequency of a note written as 'A4', 'G#3', 'Bb2'."""
    name, octave = note[:-1], int(note[-1])
    return 440.0 * 2 ** ((NAMES[name] + 12 * (octave + 1) - 69) / 12)


def t(seconds):
    return np.arange(int(seconds * RATE)) / RATE


def lowpass(x, cutoff):
    """A gentle one-pole low pass, twice."""
    a = np.exp(-2 * np.pi * cutoff / RATE)
    for _ in range(2):
        y = np.empty_like(x)
        acc = 0.0
        for i in range(len(x)):
            acc = (1 - a) * x[i] + a * acc
            y[i] = acc
        x = y
    return x


def lowpass_fast(x, cutoff):
    """The same low pass, by the frequencies (fast for long pieces)."""
    spectrum = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / RATE)
    spectrum *= 1 / (1 + (f / cutoff) ** 4)
    return np.fft.irfft(spectrum, len(x))


def envelope(n, attack, release, sustain=1.0, decay=0.0):
    e = np.full(n, sustain)
    a, r = max(1, int(attack * RATE)), max(1, int(release * RATE))
    e[:a] = np.linspace(0, 1, a)
    if decay > 0:
        d = int(decay * RATE)
        e[a:a + d] = np.linspace(1, sustain, len(e[a:a + d]))
    e[-r:] *= np.linspace(1, 0, len(e[-r:]))
    return e


def pluck(freq, seconds, bright=0.5, decay=0.996, seed=1):
    """A plucked string: noise in a delay line that loses its high notes at each turn."""
    n, period = int(seconds * RATE), max(2, int(RATE / freq))
    rng = np.random.default_rng(seed)
    line = rng.uniform(-1, 1, period)
    line = lowpass_fast(np.tile(line, 4), 800 + bright * 6000)[:period]
    out = np.empty(n)
    buf = line.copy()
    idx = 0
    for i in range(n):
        out[i] = buf[idx]
        nxt = (idx + 1) % period
        buf[idx] = decay * 0.5 * (buf[idx] + buf[nxt])
        idx = nxt
    return out * envelope(n, 0.002, 0.04)


def accordion(freq, seconds, loud=1.0):
    """The reeds of an accordion: two voices a little out of tune, rich of harmonics, the bellows that breathe."""
    x = t(seconds)
    wave = np.zeros_like(x)
    for detune in (0.0, 2.2):
        f = freq + detune
        for h in range(1, 9):
            wave += np.sin(2 * np.pi * f * h * x + 0.3 * h) / h ** 1.25
    wave *= 1 + 0.06 * np.sin(2 * np.pi * 5.2 * x)
    return wave * envelope(len(x), 0.03, 0.06, 0.85, 0.08) * loud * 0.16


def bass(freq, seconds):
    x = t(seconds)
    wave = np.sin(2 * np.pi * freq * x) + 0.35 * np.sin(4 * np.pi * freq * x) + 0.12 * np.sin(6 * np.pi * freq * x)
    return wave * np.exp(-x * 3.2) * envelope(len(x), 0.004, 0.05) * 0.5


def pad(freqs, seconds, cutoff=1400):
    """Strings held long: saws a little out of tune, softened."""
    x = t(seconds)
    wave = np.zeros_like(x)
    for f in freqs:
        for detune in (-0.6, 0.0, 0.7):
            phase = (f + detune) * x
            wave += 2 * (phase - np.floor(phase + 0.5))
    wave = lowpass_fast(wave, cutoff)
    return wave * envelope(len(x), 0.6, 0.9) * 0.05 / max(1, len(freqs))


def bell(freq, seconds):
    x = t(seconds)
    partials = [(1.0, 1.0, 1.6), (2.76, 0.45, 2.6), (5.4, 0.25, 4.0), (8.9, 0.12, 6.0)]
    wave = sum(g * np.sin(2 * np.pi * freq * r * x) * np.exp(-x * d) for r, g, d in partials)
    return wave * envelope(len(x), 0.002, 0.2) * 0.22


def tambourine(seconds, loud=1.0, seed=3):
    rng = np.random.default_rng(seed)
    x = t(seconds)
    noise = rng.uniform(-1, 1, len(x))
    noise = noise - lowpass_fast(noise, 5500)
    jingles = sum(np.sin(2 * np.pi * f * x) for f in (6800, 8100, 9500)) * 0.15
    return (noise + jingles) * np.exp(-x * 26) * 0.35 * loud


def kick(seconds=0.35):
    x = t(seconds)
    f = 45 + 80 * np.exp(-x * 22)
    return np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-x * 9) * 0.8


def snare(seconds=0.25, seed=5):
    rng = np.random.default_rng(seed)
    x = t(seconds)
    noise = rng.uniform(-1, 1, len(x))
    return (noise * 0.6 + 0.4 * np.sin(2 * np.pi * 190 * x)) * np.exp(-x * 18) * 0.45


def place(track, sound, at):
    i = int(at * RATE)
    end = min(len(track), i + len(sound))
    if i < len(track):
        track[i:end] += sound[:end - i]


def reverb(x, seconds=1.6, wet=0.22, seed=9):
    rng = np.random.default_rng(seed)
    n = int(seconds * RATE)
    ir = rng.normal(0, 1, n) * np.exp(-np.arange(n) / RATE * 4.2)
    ir = lowpass_fast(ir, 5000)
    ir /= np.sqrt(np.sum(ir ** 2))
    size = 1 << int(np.ceil(np.log2(len(x) + n)))
    y = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(ir, size), size)[:len(x)]
    return x * (1 - wet) + y * wet * 0.6


def loop_tail(x, seconds=0.25):
    """The end fades into the beginning, so the piece goes round without a click."""
    n = int(seconds * RATE)
    fade = np.linspace(0, 1, n)
    x[:n] = x[:n] * fade + x[-n:] * (1 - fade)
    return x[:-n]


def master(x):
    x = x - np.mean(x)
    peak = np.max(np.abs(x))
    return np.tanh(x / peak * 1.15) * 0.85


# ------------------------------------------------------------------ the pieces

def tarantella():
    eighth = 0.13
    bars_a = ["E5 - C5 D5 C5 B4", "A4 - B4 C5 - A4", "G#4 - B4 E5 - D5", "C5 B4 A4 A4 - -",
              "D5 - F5 A5 - F5", "E5 - C5 A4 - C5", "B4 - G#4 E4 - G#4", "A4 - - A4 - -"]
    bars_b = ["G5 - E5 C5 - E5", "G5 - E5 C5 - D5", "F5 - D5 B4 - D5", "E5 - C5 G4 - -",
              "A5 - F5 D5 - F5", "E5 - C5 A4 - C5", "B4 - D5 G#4 - B4", "A4 - - - - -"]
    chords_a = ["A2", "A2", "E2", "A2", "D2", "A2", "E2", "A2"]
    chords_b = ["C3", "C3", "G2", "C3", "D2", "A2", "E2", "A2"]
    triads = {"A2": ["A3", "C4", "E4"], "E2": ["G#3", "B3", "E4"], "D2": ["D4", "F4", "A4"], "C3": ["C4", "E4", "G4"], "G2": ["G3", "B3", "D4", "F4"]}
    fifths = {"A2": "E2", "E2": "B1", "D2": "A2", "C3": "G2", "G2": "D2"}
    form = [("intro", None, chords_a[:2])] + [("a", bars_a, chords_a), ("a", bars_a, chords_a), ("b", bars_b, chords_b), ("a", bars_a, chords_a)]
    total = sum(len(c) for _, _, c in form) * 6 * eighth + 1.0
    track = np.zeros(int(total * RATE))
    now = 0.0
    seed = 10
    for part, melody, chords in form:
        for k, chord in enumerate(chords):
            start = now + k * 6 * eighth
            place(track, bass(hz(chord), eighth * 2.6), start)
            place(track, bass(hz(fifths[chord]), eighth * 2.6), start + 3 * eighth)
            for step in range(6):
                accent = 1.0 if step in (0, 3) else 0.55
                place(track, tambourine(0.18, accent, seed + step), start + step * eighth)
                if step in (1, 2, 4, 5):
                    for i, note in enumerate(triads[chord]):
                        place(track, pluck(hz(note), eighth * 1.6, 0.7, 0.993, seed + i + step) * 0.22, start + step * eighth + i * 0.006)
            if melody is not None:
                notes = melody[k].split()
                for step, note in enumerate(notes):
                    if note == "-":
                        continue
                    hold = 1
                    while step + hold < 6 and notes[step + hold] == "-":
                        hold += 1
                    place(track, accordion(hz(note), eighth * hold * 0.95, 1.0 if part == "a" else 0.9), start + step * eighth)
                    # the mandolin doubles the tune an octave up, in tremolo
                    for r in range(hold * 2):
                        place(track, pluck(hz(note) * 2, eighth * 0.6, 0.85, 0.99, seed + r) * 0.07, start + step * eighth + r * eighth / 2)
            seed += 7
        now += len(chords) * 6 * eighth
    return master(reverb(loop_tail(track[:int((now + 0.25) * RATE)]), 1.2, 0.16))


def marina():
    eighth = 0.42
    progression = [("D3", ["D3", "A3", "D4", "F4", "A4", "F4", "D4", "A3"]), ("Bb2", ["Bb2", "F3", "Bb3", "D4", "F4", "D4", "Bb3", "F3"]),
                   ("G2", ["G2", "D3", "G3", "Bb3", "D4", "Bb3", "G3", "D3"]), ("A2", ["A2", "E3", "A3", "C#4", "E4", "C#4", "A3", "E3"])]
    tune = ["A4", "F4", "G4", "D4", "F4", "D4", "E4", "C#4", "A4", "Bb4", "G4", "A4", "F4", "G4", "E4", "D4"]
    bars = 8
    track = np.zeros(int((bars * 8 * eighth + 3) * RATE))
    rng = np.random.default_rng(21)
    for b in range(bars):
        root, arp = progression[b % 4]
        start = b * 8 * eighth
        for i, note in enumerate(arp):
            place(track, pluck(hz(note), eighth * 3, 0.45, 0.997, 30 + b * 8 + i) * 0.32, start + i * eighth)
        place(track, pad([hz(root) * 2, hz(arp[3]), hz(arp[4])], 8 * eighth + 0.8, 1100), start)
        if b >= 4:
            for j in range(2):
                place(track, accordion(hz(tune[(b - 4) * 4 + j * 2]), eighth * 3.6, 0.55), start + j * 4 * eighth)
                place(track, accordion(hz(tune[(b - 4) * 4 + j * 2 + 1]), eighth * 0.9, 0.5), start + j * 4 * eighth + 3 * eighth)
    # the sea under it all: slow waves of filtered noise
    x = t(len(track) / RATE)
    waves = lowpass_fast(rng.normal(0, 1, len(track)), 600) * (0.5 + 0.5 * np.sin(2 * np.pi * x / 7.5) ** 2) * 0.12
    track += waves
    return master(reverb(loop_tail(track[:int(bars * 8 * eighth * RATE) + int(0.5 * RATE)], 0.5), 2.2, 0.28))


def notte():
    chords = [["A2", "E3", "A3", "C4"], ["F2", "C3", "F3", "A3"], ["C3", "G3", "C4", "E4"], ["G2", "D3", "G3", "B3"]]
    bells = [(1.5, "E5"), (5.5, "C5"), (9.0, "A4"), (13.5, "B4"), (17.5, "E5"), (21.0, "G5"), (25.5, "A4"), (29.0, "E5")]
    length = 4.0
    track = np.zeros(int((len(chords) * 2 * length + 3) * RATE))
    for k in range(len(chords) * 2):
        place(track, pad([hz(n) for n in chords[k % 4]], length + 1.2, 900), k * length)
        place(track, bass(hz(chords[k % 4][0]), 2.5) * 0.6, k * length)
    for at, note in bells:
        place(track, bell(hz(note), 3.5), at)
    return master(reverb(loop_tail(track[:int(len(chords) * 2 * length * RATE) + int(0.6 * RATE)], 0.6), 2.8, 0.34))


def inseguimento():
    sixteenth = 0.1
    riff = ["E2", "E2", "F2", "E2", "G#2", "E2", "F2", "E2", "E2", "E2", "F2", "E2", "A2", "G#2", "F2", "E2"]
    stabs = [["E3", "G#3", "B3"], ["F3", "A3", "C4"], ["E3", "G#3", "B3"], ["D3", "F3", "A3"]]
    bars = 8
    track = np.zeros(int((bars * 16 * sixteenth + 2) * RATE))
    for b in range(bars):
        start = b * 16 * sixteenth
        for i, note in enumerate(riff):
            x = t(sixteenth * 1.1)
            f = hz(note)
            phase = f * x
            saw = 2 * (phase - np.floor(phase + 0.5))
            place(track, lowpass_fast(saw, 900) * np.exp(-x * 14) * 0.35, start + i * sixteenth)
        for q in range(4):
            place(track, kick(), start + q * 4 * sixteenth)
            if q in (1, 3):
                place(track, snare(), start + q * 4 * sixteenth)
        place(track, pad([hz(n) for n in stabs[b % 4]], 16 * sixteenth * 0.9, 1800) * 2.2, start)
        if b >= 4:
            for i in (0, 6, 10):
                place(track, accordion(hz(riff[i]) * 4, sixteenth * 2.5, 0.6), start + i * sixteenth)
    return master(reverb(loop_tail(track[:int(bars * 16 * sixteenth * RATE) + int(0.25 * RATE)]), 0.9, 0.12))


def sigla_radio():
    track = np.zeros(int(3.4 * RATE))
    for i, note in enumerate(["A4", "C5", "E5", "A5"]):
        place(track, accordion(hz(note), 0.32 if i < 3 else 1.4, 1.0), i * 0.18)
        place(track, pluck(hz(note) * 2, 0.5, 0.8, 0.99, 40 + i) * 0.2, i * 0.18)
    place(track, tambourine(0.4, 1.2, 50), 0.54)
    place(track, bass(hz("A2"), 1.2), 0.54)
    place(track, bell(hz("E6"), 2.0) * 0.5, 0.56)
    return master(reverb(track, 1.4, 0.2))


PIECES = {"tarantella": tarantella, "marina": marina, "notte": notte, "inseguimento": inseguimento, "sigla_radio": sigla_radio}


def pack(name, x):
    os.makedirs(OUT, exist_ok=True)
    wav = os.path.join(OUT, name + ".wav")
    pcm = (np.clip(x, -1, 1) * 32767).astype("<i2")
    import wave
    with wave.open(wav, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(pcm.tobytes())
    ogg = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "5", "-ac", "1", ogg], check=True)
    os.remove(wav)
    print(name, "%.1f s" % (len(x) / RATE), os.path.getsize(ogg) // 1024, "KB")


def table():
    with open(TABLE, encoding="utf-8") as f:
        data = json.load(f)
    for name in PIECES:
        data["musica_" + name] = {"category": "music" if name != "sigla_radio" else "record", "sounds": [{"name": "trapani_mafia:musica/" + name, "stream": True}]}
    with open(TABLE, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


if __name__ == "__main__":
    for name in sys.argv[1:] or PIECES:
        pack(name, PIECES[name]())
    table()
