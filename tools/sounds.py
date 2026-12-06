"""Synthesises the mod's own sounds (Ogg Vorbis, mono, 44.1 kHz) into assets/magicboom/sounds and
registers them in sounds.json. Needs numpy and soundfile (pip install numpy soundfile).
Seeded, so the files do not change between runs."""
import json
import os

import numpy as np
import soundfile as sf

RATE = 44100
ROOT = os.path.join(os.path.dirname(__file__), '..', 'common', 'src', 'main', 'resources', 'assets', 'magicboom')
OUT = os.path.join(ROOT, 'sounds')
rng = np.random.default_rng(7)


def t(seconds):
    return np.linspace(0, seconds, int(RATE * seconds), endpoint=False)


def env(n, attack=0.01, decay=3.0):
    x = np.arange(n) / RATE
    a = np.minimum(1.0, x / attack) if attack > 0 else 1.0
    return a * np.exp(-decay * x)


def lowpass(x, k):
    """A moving-average low pass of width k."""
    return np.convolve(x, np.ones(k) / k, mode='same')


def bell(freqs, seconds, decay=3.0, detune=0.0):
    x = t(seconds)
    s = sum(np.sin(2 * np.pi * f * x) / (i + 1) + np.sin(2 * np.pi * f * (1 + detune) * x) * 0.3 / (i + 1)
            for i, f in enumerate(freqs))
    return s * env(len(x), 0.005, decay)


def noise(seconds):
    return rng.standard_normal(int(RATE * seconds))


def norm(x, peak=0.8):
    return x / (np.max(np.abs(x)) + 1e-9) * peak


SOUNDS = {}


def sound(name):
    def deco(fn):
        SOUNDS[name] = fn
        return fn
    return deco


@sound('cast_arcanum')
def _():
    return bell([880, 1318, 1760, 2349], 0.9, 4.0, 0.004) * 0.8


@sound('cast_ignis')
def _():
    x = t(0.7)
    crackle = noise(0.7) * (rng.random(len(x)) > 0.985)
    rumble = lowpass(noise(0.7), 40) * 6
    return norm((rumble * env(len(x), 0.02, 4.0) + lowpass(crackle, 3) * 8) * env(len(x), 0.01, 3.0))


@sound('cast_terra')
def _():
    x = t(0.6)
    thump = np.sin(2 * np.pi * (70 - 30 * x) * x) * env(len(x), 0.003, 9.0)
    knock = lowpass(noise(0.6), 25) * env(len(x), 0.002, 25.0) * 3
    return norm(thump + knock)


@sound('cast_aer')
def _():
    n = int(RATE * 0.8)
    x = np.arange(n) / RATE
    band = lowpass(noise(0.8), 6) - lowpass(noise(0.8), 40)
    sweep = np.sin(np.pi * x / 0.8) ** 2
    return norm(band * sweep)


@sound('cast_lumen')
def _():
    return norm(bell([523, 659, 784, 1047], 1.4, 2.2, 0.002))


@sound('cast_umbra')
def _():
    x = t(1.0)
    drone = np.sin(2 * np.pi * 55 * x) + np.sin(2 * np.pi * 55.8 * x) + 0.4 * np.sin(2 * np.pi * 110.5 * x)
    swell = np.sin(np.pi * x / 1.0) ** 1.5
    return norm(drone * swell * (0.7 + 0.3 * np.sin(2 * np.pi * 7 * x)))


@sound('portal_arrive')
def _():
    x = t(1.5)
    chirp = np.sin(2 * np.pi * (200 * x + 500 * x * x))
    shimmer = bell([1568, 2093, 2637], 1.5, 2.5, 0.006)
    return norm(chirp * np.sin(np.pi * x / 1.5) * 0.7 + shimmer * 0.5)


@sound('school_discover')
def _():
    parts = [bell([f, 2 * f], 0.9, 3.0) for f in (392, 494, 587, 784)]
    out = np.zeros(int(RATE * 2.0))
    for i, p in enumerate(parts):
        s = int(RATE * 0.18 * i)
        out[s:s + len(p)] += p
    return norm(out)


@sound('quest_complete')
def _():
    parts = [bell([f, 3 * f], 0.8, 3.5) for f in (523, 659, 784)]
    out = np.zeros(int(RATE * 1.6))
    for i, p in enumerate(parts):
        s = int(RATE * 0.14 * i)
        out[s:s + len(p)] += p
    return norm(out)


def main():
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(ROOT, 'sounds.json')
    registry = json.load(open(path, encoding='utf8'))
    for name, fn in SOUNDS.items():
        sf.write(os.path.join(OUT, name + '.ogg'), fn().astype(np.float32), RATE, format='OGG', subtype='VORBIS')
        key = name.replace('_', '.', 1)
        registry[key] = {'sounds': [{'name': 'magicboom:' + name}], 'subtitle': 'subtitles.magicboom.' + key}
    json.dump(registry, open(path, 'w', encoding='utf8', newline='\n'), indent=2)
    print('wrote %d sounds' % len(SOUNDS))


if __name__ == '__main__':
    main()
