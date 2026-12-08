"""Synthesises the mod's own sounds (Ogg Vorbis, mono, 44.1 kHz) into assets/magicboom/sounds and
registers them in sounds.json. Needs numpy and soundfile (pip install numpy soundfile).
Seeded, so the files do not change between runs.
Running it overwrites the generated sounds: run ai_sounds.py afterwards."""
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


# --- A voice for every spell, creature, block family and machine -------------------------------------
import hashlib
import re

DATA = os.path.join(ROOT, '..', '..', 'data', 'magicboom')
JAVA = os.path.join(ROOT, '..', '..', '..', 'java', 'com', 'magicboom')


def unit(name, salt=''):
    """A repeatable number in 0..1 from a name."""
    return int(hashlib.sha256((salt + name).encode()).hexdigest()[:8], 16) / 0xFFFFFFFF


def tone(freq, seconds, wave='sine'):
    x = t(seconds)
    ph = 2 * np.pi * freq * x if np.isscalar(freq) else 2 * np.pi * np.cumsum(freq) / RATE
    if wave == 'saw':
        return 2 * ((ph / (2 * np.pi)) % 1.0) - 1
    if wave == 'square':
        return np.sign(np.sin(ph))
    return np.sin(ph)


def sweep(f0, f1, seconds):
    return np.linspace(f0, f1, int(RATE * seconds))


def school_voice(school, name, seconds, kind='cast'):
    """One sound in a school's style, its pitch, length and shape taken from the name, so every name
    sounds its own."""
    u1, u2, u3 = unit(name, 'a'), unit(name, 'b'), unit(name, 'c')
    n = int(RATE * seconds)
    x = t(seconds)
    base = 180 + 700 * u1
    rise = 1.0 + (u2 - 0.5) * 0.9  # the pitch ends above or below where it began
    if school == 'arcanum':
        fs = [base * r for r in (1, 1.5 + 0.3 * u2, 2 + u3, 3 + 0.5 * u1)]
        return bell(fs, seconds, 2.5 + 3 * u3, 0.003 * (1 + u2))
    if school == 'ignis':
        body = tone(sweep(base * 0.5, base * 0.5 * rise, seconds), seconds, 'saw') * 0.4
        crackle = lowpass(noise(seconds) * (rng.random(n) > 0.97), 3) * 5
        return (body + lowpass(noise(seconds), 8) * 0.5 + crackle) * env(n, 0.01, 2.0 + 3 * u3)
    if school == 'terra':
        thump = tone(sweep(40 + 80 * u1, 25 + 20 * u2, seconds), seconds) * env(n, 0.004, 4 + 6 * u3)
        grit = lowpass(noise(seconds), 10 + int(40 * u2)) * env(n, 0.002, 8 + 10 * u1) * 3
        return thump + grit
    if school == 'aer':
        band = lowpass(noise(seconds), 4 + int(6 * u1)) - lowpass(noise(seconds), 30 + int(30 * u2))
        whistle = tone(sweep(base * 2, base * 2 * rise, seconds), seconds) * 0.25
        return (band * 3 + whistle) * np.sin(np.pi * np.arange(n) / n) ** 1.3
    if school == 'lumen':
        fs = [base * 0.6 * r for r in (1, 1.25, 1.5, 2)]
        return bell(fs, seconds, 1.4 + 2 * u3, 0.002)
    # umbra
    d = tone(sweep(base * 0.25, base * 0.25 * rise, seconds), seconds, 'saw') * 0.5 + tone(base * 0.26, seconds) * 0.5
    return d * np.sin(np.pi * np.arange(n) / n) ** 1.5 * (0.7 + 0.3 * np.sin(2 * np.pi * (4 + 6 * u2) * x))


def spells():
    out = {}
    folder = os.path.join(DATA, 'spells')
    for fn in sorted(os.listdir(folder)):
        if fn.endswith('.json'):
            spell = json.load(open(os.path.join(folder, fn), encoding='utf8'))
            out[fn[:-5]] = spell['school']
    return out


# the school each creature belongs to; the keepers and guardians sound like Arcanum
CREATURES = {
    'rune_construct': 'arcanum', 'mirror_wisp': 'arcanum', 'thread_weaver': 'arcanum', 'aetheron': 'arcanum',
    'wild_dragon': 'ignis', 'elder_golem': 'terra', 'ancient_beast': 'terra', 'primordial_chimera': 'umbra', 'risen_dead': 'umbra', 'demon_servant': 'ignis', 'ember_imp': 'ignis', 'cinder_hound': 'ignis', 'flame_warden': 'ignis', 'pyraxis': 'ignis',
    'root_crawler': 'terra', 'thorn_beast': 'terra', 'stone_sentinel': 'terra', 'terramach': 'terra', 'familiar': 'terra', 'helper': 'arcanum',
    'gale_wisp': 'aer', 'storm_falcon': 'aer', 'tempest_herald': 'aer', 'zephyros': 'aer',
    'radiant_moth': 'lumen', 'dawn_sentinel': 'lumen', 'light_warden': 'lumen', 'solara': 'lumen',
    'shade': 'umbra', 'grave_wisp': 'umbra', 'hollow_knight': 'umbra', 'tenebris': 'umbra', 'dread_enemy': 'umbra',
    'keeper': 'arcanum', 'island_guardian': 'arcanum', 'wizard_villager': 'terra', 'sentry': 'arcanum', 'training_dummy': 'terra', 'polymorph_chicken': 'aer',
    'master_arcanum': 'arcanum', 'master_ignis': 'ignis', 'master_terra': 'terra', 'master_aer': 'aer',
    'master_lumen': 'lumen', 'master_umbra': 'umbra',
    'mooncalf': 'lumen', 'ember_boar': 'ignis', 'glimmerfowl': 'aer', 'magic_golem': 'arcanum',
    'marauder': 'ignis', 'hexer': 'umbra', 'warlord': 'ignis',
    'lurker': 'umbra', 'reaver': 'ignis', 'phantom': 'aer', 'ruin_warden': 'terra',
}
BOSSES = {'warlord', 'aetheron', 'pyraxis', 'terramach', 'zephyros', 'solara', 'tenebris'}
FAMILIES = {'dread_sand': 'umbra', 'dread_wood': 'umbra'}
MACHINES = {'altar': 'ignis', 'vault': 'arcanum', 'board': 'terra', 'pool': 'lumen', 'table': 'terra', 'pad': 'aer'}


# the lair bosses roar instead of speaking in a school's voice: name to the growl's pitch
LAIR_BOSSES = {'wild_dragon': 95, 'elder_golem': 55, 'ancient_beast': 75, 'primordial_chimera': 48}


def roar(pitch, seconds, falling=0.5):
    """A rasping, distorted growl over a sub-bass, with an echo behind it."""
    n = int(RATE * seconds)
    x = t(seconds)
    bend = sweep(pitch * 1.35, pitch * falling, seconds) * (1 + 0.06 * np.sin(2 * np.pi * 7 * x))
    throat = tone(bend, seconds, 'saw') + tone(bend * 1.51, seconds, 'saw') * 0.6 + tone(bend * 0.5, seconds) * 1.2
    rasp = 0.55 + 0.45 * np.sin(2 * np.pi * 31 * x + 3 * np.sin(2 * np.pi * 5 * x))
    breath = lowpass(noise(seconds), 12) * 3
    swell = np.minimum(1.0, np.arange(n) / (RATE * 0.12)) * np.minimum(1.0, (n - np.arange(n)) / (n * 0.5))
    voice = np.tanh((throat + breath) * rasp * 2.2) * swell
    out = np.concatenate([voice, np.zeros(int(RATE * 0.6))])
    for delay, gain in ((0.13, 0.4), (0.29, 0.25), (0.47, 0.15)):
        shift = int(RATE * delay)
        out[shift:shift + n] += lowpass(voice, 20) * gain
    return out


def creature_sounds():
    for name, school in CREATURES.items():
        if name in LAIR_BOSSES:
            pitch = LAIR_BOSSES[name]
            yield 'entity.%s.ambient' % name, roar(pitch, 2.4, 0.6)
            yield 'entity.%s.hurt' % name, roar(pitch * 1.6, 0.7, 0.8)
            yield 'entity.%s.death' % name, roar(pitch * 1.2, 4.5, 0.25)
            continue
        big = name in BOSSES
        scale = 0.6 if big else 1.0   # bosses sound lower and longer
        yield 'entity.%s.ambient' % name, school_voice(school, name + 'amb', (1.4 if big else 0.9)) * 0.5
        yield 'entity.%s.hurt' % name, school_voice(school, name + 'hurt', 0.35 * (1.4 if big else 1.0)) * 0.9
        yield 'entity.%s.death' % name, school_voice(school, name + 'death', 1.3 if big else 0.9) * 0.9


def block_sounds():
    for family, school in FAMILIES.items():
        for kind, seconds in (('break', 0.35), ('step', 0.18), ('place', 0.25), ('hit', 0.2), ('fall', 0.3)):
            yield 'block.%s.%s' % (family, kind), school_voice(school, family + kind, seconds) * (0.4 if kind == 'step' else 0.8)


def machine_sounds():
    for name, school in MACHINES.items():
        yield 'interact.' + name, school_voice(school, 'machine' + name, 0.9)
    yield 'portal.ambient', norm(bell([392, 523], 3.0, 1.2, 0.01) * np.sin(np.pi * t(3.0) / 3.0)) * 0.6


def music(chords, scale, seed, bar=8.0):
    """A slow piece: soft pads moving through the chords, a sparse bell melody and a long echo."""
    own = np.random.default_rng(seed)
    order = chords * 3
    out = np.zeros(int(RATE * (bar * len(order) + 6)))

    def add(at, data):
        start = int(RATE * at)
        out[start:start + len(data)] += data[:len(out) - start]

    x = t(bar + 3)
    swell = np.sin(np.pi * x / (bar + 3)) ** 2
    for i, chord in enumerate(order):
        pad = sum(np.sin(2 * np.pi * f * x) + 0.5 * np.sin(2 * np.pi * f * 1.004 * x) + 0.15 * np.sin(2 * np.pi * f * 2 * x)
                  for f in chord)
        add(i * bar, pad * swell * 0.16 + np.sin(np.pi * chord[0] * x) * swell * 0.3)
        # The melody rests through the first round, so the piece fades in.
        if i >= len(chords):
            for beat in range(8):
                if own.random() < 0.45:
                    note = scale[own.integers(len(scale))]
                    add(i * bar + beat * bar / 8, bell([note, note * 2.01], 2.5, 1.8) * 0.12)
    for delay, gain in ((0.37, 0.35), (0.83, 0.2), (1.51, 0.1)):
        shift = int(RATE * delay)
        out[shift:] += out[:-shift].copy() * gain
    return out


def music_tracks():
    # A minor, F, C, G for the open sky; a lower, tenser turn for the dark lands.
    yield 'music.regnum', music([(220, 261.6, 329.6), (174.6, 220, 261.6), (130.8, 196, 329.6), (196, 246.9, 293.7)],
                                [440, 523.3, 587.3, 659.3, 784, 880], 11)
    yield 'music.regnum_dark', music([(110, 130.8, 164.8), (116.5, 138.6, 174.6), (98, 116.5, 146.8), (103.8, 123.5, 155.6)],
                                     [220, 233.1, 261.6, 329.6, 349.2, 415.3], 23)


def main():
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(ROOT, 'sounds.json')
    registry = json.load(open(path, encoding='utf8'))
    for key in [k for k in registry if k.startswith(('cast.', 'spell.', 'block.', 'interact.', 'music.'))  or k.startswith('entity.')]:
        registry.pop(key)
    for old in os.listdir(OUT):
        if old.startswith('cast_'):
            os.remove(os.path.join(OUT, old))

    def write(key, data):
        file = key.replace('.', '/')
        path = os.path.join(OUT, file + '.ogg')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        samples = norm(data).astype(np.float32)
        # In blocks: libsndfile crashes when a long Vorbis file is written in one piece.
        with sf.SoundFile(path, 'w', RATE, 1, format='OGG', subtype='VORBIS') as out:
            for start in range(0, len(samples), RATE):
                out.write(samples[start:start + RATE])
        registry[key] = {'sounds': [{'name': 'magicboom:' + file}], 'subtitle': 'subtitles.magicboom.' + key}

    count = 0
    for name, fn in SOUNDS.items():
        key = name.replace('_', '.', 1)
        write(key, fn())
        count += 1
    for name, school in spells().items():
        write('spell.' + name, school_voice(school, name, 0.5 + 0.9 * unit(name, 'len')))
        count += 1
    for key, data in music_tracks():
        write(key, data)
        registry[key]['sounds'][0]['stream'] = True
        count += 1
    for gen in (creature_sounds, block_sounds, machine_sounds):
        for key, data in gen():
            write(key, data)
            count += 1
    json.dump(registry, open(path, 'w', encoding='utf8', newline='\n'), indent=2)
    print('wrote %d sounds' % count)


if __name__ == '__main__':
    main()
