"""Makes the mod's sounds with Stability AI's local Stable Audio 3 small models, replacing the
synthesised files of sounds.py (which still owns sounds.json: run it first when a sound is added,
then this). Powered by Stability AI.

Needs https://github.com/Stability-AI/stable-audio-3 in its own environment, and the licence of the
small-sfx and small-music models accepted on Hugging Face.

    python tools/ai_sounds.py [key prefix ...]
    python tools/ai_sounds.py --soften     only soften and level the files already there, once
"""
import json
import os
import sys
import zlib

import numpy as np
import soundfile as sf

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'magicboom')

SPELL_STYLE = '%s, fantasy game magic spell sound effect, clean, close, no music, no voice'
SPELLS = {
    'aegis': 'a bright golden energy shield snapping shut with a deep resonant ring',
    'barrier': 'a wall of solid energy rising from the ground with a heavy hum',
    'beam': 'a focused magic laser beam firing with an electric sustained hiss',
    'bind': 'magical chains whipping and tightening around a body',
    'blind': 'a muffled dark whoosh swallowing all light',
    'blink': 'an instant teleport, sharp air pop and short reverse whoosh',
    'blood_pact': 'a wet heartbeat and a dark ritual surge of power',
    'bolt': 'a quick arcane energy bolt shot, crisp zap and whoosh',
    'bolt_arcane': 'a shimmering violet energy bolt shot with crystalline sparkle',
    'bolt_fire': 'a fireball launching with a roaring burst of flame',
    'bolt_frost': 'a shard of ice shooting out with a freezing crackle',
    'bolt_light': 'a radiant bolt of light firing with a bright chime',
    'bolt_lightning': 'a small lightning bolt zapping with a sharp electric crack',
    'bolt_shadow': 'a dark shadow bolt whooshing with a low whispering rumble',
    'bolt_venom': 'a glob of acid spat forward with a wet sizzle',
    'chain': 'chain lightning jumping between targets, rapid electric arcs',
    'cleanse': 'a gentle purifying water shimmer with soft bells',
    'confuse': 'a dizzy warbling spiral of detuned chimes',
    'crush': 'a crushing force slamming down, stone cracking',
    'curse': 'an ominous low curse, dark rumble and hissing smoke',
    'dash': 'a very fast wind rush past the listener',
    'demon': 'a demon being summoned, deep infernal roar rising from fire',
    'disarm': 'a sharp metallic clang as a weapon is knocked away',
    'dispel': 'magic unravelling, glassy shimmer dissolving into air',
    'dominate': 'a heavy hypnotic pulse taking over a mind',
    'enchant': 'sparkling enchantment settling onto metal with a rising chime',
    'familiar': 'a spirit animal appearing with a soft magical puff and chime',
    'fear': 'a sudden terrifying dark swell with ghostly shrieks',
    'feather': 'a light airy flutter of feathers on a soft breeze',
    'fire_burst': 'an explosive burst of fire all around',
    'force_push': 'a powerful invisible shockwave pushing outward, deep thump and wind',
    'frost': 'ice spreading and freezing, crisp crackling frost',
    'glide': 'wings of wind opening, a long smooth air whoosh',
    'lance': 'a spear of energy thrusting forward with a piercing ring',
    'last_stand': 'a heroic heartbeat and a deep golden bell',
    'levitate': 'a rising eerie hum lifting something off the ground',
    'light': 'a small orb of light igniting with a warm soft chime',
    'mark': 'a magic rune being stamped, short ping and sizzle',
    'mend': 'a warm healing shimmer with gentle harp-like sparkles',
    'meteor': 'a meteor screaming down and exploding with a huge impact',
    'mirror_ward': 'a mirror shield forming with a glassy ringing',
    'night_eye': 'eyes opening in the dark, a soft mysterious shimmer',
    'nightmare': 'a distorted nightmare drone with distant whispers',
    'nova': 'a huge arcane explosion expanding outward',
    'oblivion': 'a void imploding into total silence, deep sub bass suck',
    'petrify': 'flesh turning to stone, grinding and cracking rock',
    'plague': 'a swarm of sickly bubbling and buzzing decay',
    'pocket': 'a small magical rift opening like a cloth bag, soft pop',
    'polymorph': 'a comical magic poof and a chicken cluck',
    'portal': 'a swirling portal tearing open with a deep whoosh',
    'quake': 'the ground shaking violently, rocks rumbling and splitting',
    'raise_dead': 'bones rattling and rising from earth with a hollow moan',
    'recall': 'a reverse whoosh pulling someone home with a distant bell',
    'reflect': 'a spell bouncing off glass with a bright ping',
    'repair': 'metal mending, small hammer taps and sparkles',
    'reveal': 'a sonar like magic pulse revealing hidden things',
    'ricochet': 'a magic bolt bouncing off stone with quick pings',
    'sanctuary': 'a holy dome of light humming like a soft choir pad',
    'seeker': 'a homing magic missile buzzing and curving through the air',
    'sentry': 'a crystal turret assembling with clicks and a charging hum',
    'shatter': 'a violent shattering of glass and crystal',
    'silence': 'a sudden muffling thud as all sound is sucked away',
    'siphon': 'energy being drained away with a slurping reverse hiss',
    'sleep': 'a soft drowsy music box shimmer fading down',
    'soul_drain': 'a ghostly soul being pulled out with a wailing suction',
    'soul_steal': 'a soul ripped away, sharp ghostly scream and dark thump',
    'spectral_wolf': 'a ghostly wolf howl with ethereal reverb',
    'swap': 'two quick opposite teleport whooshes crossing',
    'swarm': 'a swarm of angry insects rushing past',
    'telekinesis': 'a low wavering force field grabbing an object',
    'thorns': 'thorny vines bursting out, creaking wood and snaps',
    'thunder': 'a close thunder strike, loud crack and rolling rumble',
    'unlock': 'a magical lock clicking open with a small chime',
    'unmake': 'matter disintegrating into dust, tearing granular noise',
    'veil': 'a cloak of shadow wrapping around, soft cloth and air whisper',
    'venom': 'poison hissing and bubbling',
    'ward': 'a protective barrier forming with a warm hum',
    'water_walk': 'light magical footsteps splashing on calm water',
    'whirlwind': 'a roaring whirlwind spinning fast',
    'withering': 'plants and flesh withering, dry crackling decay',
}

CREATURE_STYLE = '%s, %s, game creature sound effect, close, dry, no music'
MOODS = {
    'ambient': 'idle call, calm',
    'hurt': 'one short sharp cry of pain',
    'death': 'dying, a falling final cry',
}
CREATURES = {
    'rune_construct': 'a stone and crystal golem, grinding rock with a humming rune resonance',
    'mirror_wisp': 'a tiny floating glass spirit, high crystalline tinkling voice',
    'thread_weaver': 'a mysterious female sorceress creature, whispering breathy voice with taut strings',
    'aetheron': 'a huge arcane sorcerer boss, deep echoing otherworldly male voice',
    'wild_dragon': 'a huge dragon, thunderous roar',
    'elder_golem': 'a colossal ancient stone golem, very deep grinding boulder groan',
    'ancient_beast': 'a giant primeval beast, heavy guttural bellow',
    'primordial_chimera': 'a monstrous chimera with lion and serpent heads, layered roar and hiss',
    'risen_dead': 'an undead skeleton, dry bone rattle and hollow groan',
    'demon_servant': 'a small demon, raspy snarling voice',
    'ember_imp': 'a tiny fire imp, high mischievous chittering with crackling flame',
    'cinder_hound': 'a large demonic hound, low growl with burning embers crackling',
    'flame_warden': 'an armoured fire knight, deep grunt inside a helmet with roaring flame',
    'pyraxis': 'a gigantic fire demon boss, booming roar with an inferno',
    'root_crawler': 'a spider like creature made of roots, creaking wood and skittering legs',
    'thorn_beast': 'a wild boar covered in thorns, snorting grunt with rustling leaves',
    'stone_sentinel': 'a stone guardian statue, heavy rock grinding and thuds',
    'terramach': 'a mountain sized earth titan boss, rumbling quake like roar',
    'familiar': 'a small loyal spirit wolf, soft friendly bark',
    'helper': 'a small friendly magical servant, cheerful little hum',
    'gale_wisp': 'a small wind spirit, airy whistling voice',
    'storm_falcon': 'a falcon of storm, piercing bird of prey screech with static crackle',
    'tempest_herald': 'a storm spirit warrior, hollow windy voice with distant thunder',
    'zephyros': 'a colossal wind lord boss, howling gale voice with thunder',
    'radiant_moth': 'a large glowing moth, soft fluttering wings and faint chimes',
    'dawn_sentinel': 'a golden armoured guardian of light, noble grunt with a metallic ring',
    'light_warden': 'a radiant knight, resonant voice with bell like armour',
    'solara': 'a goddess of the sun boss, powerful ethereal female voice with a choir shimmer',
    'shade': 'a shadow ghost, cold breathy whisper moan',
    'grave_wisp': 'a graveyard spirit, thin eerie wail',
    'hollow_knight': 'an empty suit of armour, metal clanking with a hollow echoing groan',
    'tenebris': 'a lord of darkness boss, extremely deep menacing voice with void rumble',
    'dread_enemy': 'a horned dark hunter, menacing guttural snarl',
    'keeper': 'a very old wise wizard man, low thoughtful hum',
    'island_guardian': 'a kind old guardian man, warm gentle hum',
    'wizard_villager': 'a quirky villager wizard, nasal curious mumble',
    'sentry': 'a floating crystal turret, mechanical crystal clicks and charging hum',
    'training_dummy': 'a straw training dummy on a wooden post being struck, wooden creak and straw thud',
    'polymorph_chicken': 'a chicken, clucking',
    'master_arcanum': 'a mystical old wizard master, calm resonant hum with arcane shimmer',
    'master_ignis': 'a stern fire wizard master, gruff male voice with a small flame crackle',
    'master_terra': 'a slow earth wizard master, deep earthy hum',
    'master_aer': 'a light hearted air wizard master, breezy voice with wind',
    'master_lumen': 'a serene light priestess, soft warm female hum with a chime',
    'master_umbra': 'a secretive dark wizard, low whispering voice',
    'mooncalf': 'a gentle moon cow, soft high moo with sparkle',
    'ember_boar': 'a boar with burning bristles, snorting grunt with fire crackle',
    'glimmerfowl': 'a glittering magical bird, bright musical chirping',
    'magic_golem': 'an enchanted iron golem, heavy metal creak with magic hum',
    'marauder': 'a rough human raider, gruff aggressive grunt',
    'hexer': 'an evil witch, cackling raspy voice',
    'warlord': 'a huge brutal war chief, booming battle shout',
    'lurker': 'a forest stalker creature, wet clicking and low hiss',
    'reaver': 'a savage clawed monster, vicious snarl',
    'phantom': 'a flying phantom, shrill ghostly screech',
    'ruin_warden': 'an ancient ruin guardian, deep stony growl with echo',
}

# key -> (prompt, longest seconds)
OTHER = {
    'portal.ambient': ('a magic portal humming and swirling, seamless drone', 3.0),
    'portal.arrive': ('arriving through a magic portal, rising whoosh and sparkling chime', 1.5),
    'school.discover': ('a wondrous discovery fanfare of magical bells', 2.0),
    'quest.complete': ('a short triumphant magical success chime', 1.6),
    'interact.altar': ('a dark stone altar awakening, deep ritual boom and whispers', 2.0),
    'interact.vault': ('a heavy ancient vault unlocking, metal bolts and a stone door', 2.0),
    'interact.board': ('paper notes pinned on a wooden board, rustle and tap', 1.0),
    'interact.pool': ('dipping into a magical water pool, soft splash and shimmer', 1.2),
    'interact.table': ('using a wizard crafting table, wooden knocks and a small sparkle', 1.0),
    'interact.pad': ('a magic launch pad firing upward, springy energy whoosh', 1.2),
}
BLOCKS = {'dread_sand': 'dry dark soul sand, gritty crunch', 'dread_wood': 'old hollow cursed wood, dull knock and creak'}
ACTIONS = {'break': ('being broken apart', 0.7), 'step': ('a single footstep on it', 0.35), 'place': ('being set down', 0.5),
           'hit': ('one dull tap on it', 0.35), 'fall': ('a body landing on it', 0.5)}
MUSIC = {
    'music.regnum': 'Slow dreamy fantasy ambient music, celesta, harp and soft strings, floating islands, wonder, calm, 60 BPM',
    'music.regnum_dark': 'Dark mysterious fantasy ambient music, low strings, distant choir and deep drones, ominous, slow, 50 BPM',
}


def job(key, old_seconds):
    """The prompt and the longest length of one sound."""
    kind, name = key.split('.', 1)
    if kind == 'spell':
        return SPELL_STYLE % SPELLS[name], max(1.0, old_seconds + 0.4)
    if kind == 'entity':
        creature, mood = name.rsplit('.', 1)
        return CREATURE_STYLE % (CREATURES[creature], MOODS[mood]), {'ambient': 2.2, 'hurt': 0.9, 'death': 2.5}[mood]
    if kind == 'block':
        family, action = name.split('.')
        what, seconds = ACTIONS[action]
        return '%s, %s, foley sound effect, close, dry' % (BLOCKS[family], what), seconds
    if kind == 'music':
        return MUSIC[key], old_seconds
    return OTHER[key][0] + ', fantasy game sound effect', OTHER[key][1]


def trim(data, rate, seconds):
    """Cuts the silence before the sound, then the length, and fades the ends so nothing clicks."""
    loud = np.nonzero(np.abs(data) > 0.04 * np.max(np.abs(data)))[0]
    start = max(0, loud[0] - int(0.01 * rate)) if len(loud) else 0
    end = min(loud[-1] + int(0.15 * rate) if len(loud) else len(data), start + int(seconds * rate))
    data = data[start:end].copy()
    fade_in, fade_out = min(len(data), int(0.005 * rate)), min(len(data), int(0.12 * rate))
    data[:fade_in] *= np.linspace(0, 1, fade_in)
    data[-fade_out:] *= np.linspace(1, 0, fade_out)
    return soften(data, rate)


def a_weight(f):
    """How strongly the ear hears each frequency (A weighting)."""
    f2 = f ** 2
    return 1.2589 * 12194 ** 2 * f2 ** 2 / ((f2 + 20.6 ** 2) * np.sqrt((f2 + 107.7 ** 2) * (f2 + 737.9 ** 2)) * (f2 + 12194 ** 2))


def average(x, width):
    """The mean of the width samples around each one."""
    left = width // 2
    total = np.concatenate(([0.0], np.cumsum(np.pad(x, (left, width - left - 1), mode='edge'))))
    return (total[width:] - total[:-width]) / width


def soften(data, rate, loudness=-18.0):
    """Takes the sting out and makes every sound as loud as the others: piercing tones are pulled down
    to their surroundings, the highs are turned down, and the loudest tenth of a second is set to one
    level as the ear hears it."""
    size = len(data) + rate // 10  # padding, so the filter does not wrap the end around to the start
    spectrum = np.fft.rfft(data, size)
    f = np.fft.rfftfreq(size, 1 / rate)
    magnitude = np.abs(spectrum)
    width = max(3, int(300 * size / rate))
    around = average(magnitude, width)
    ceiling = np.where(f > 1500, 3.0 * around, np.inf)
    spectrum *= np.minimum(1.0, ceiling / (magnitude + 1e-12))
    gain = np.interp(f, [0, 40, 80, 2000, 3500, 5500, 8000, 11000, 16000, rate / 2],
                     [-30, -12, 0, 0, -6, -8, -11, -18, -36, -40])
    spectrum *= 10 ** (gain / 20)
    # A sound that is mostly hiss still stings: keep the sharp band to a third of its energy.
    sharp = (f > 2500) & (f < 9000)
    energy = np.abs(spectrum) ** 2
    band, rest = energy[sharp].sum(), energy[~sharp].sum()
    if band > 0.5 * rest:
        spectrum[sharp] *= max(0.3, np.sqrt(0.5 * rest / band))
    out = np.fft.irfft(spectrum, size)[:len(data)]
    heard = np.fft.irfft(np.fft.rfft(out) * a_weight(np.fft.rfftfreq(len(out), 1 / rate)), len(out))
    window = max(1, min(len(out), rate // 10))
    level = np.sqrt(max(average(heard ** 2, window).max(), 0.0))
    out = out * min(10 ** (loudness / 20) / (level + 1e-9), 0.7 / (np.max(np.abs(out)) + 1e-9))
    fade = min(len(out), int(0.005 * rate))
    out[-fade:] *= np.linspace(1, 0, fade)
    return out


def write(path, data, rate):
    # In blocks: libsndfile crashes when a long Vorbis file is written in one piece.
    with sf.SoundFile(path, 'w', rate, 1, format='OGG', subtype='VORBIS') as out:
        for start in range(0, len(data), rate):
            out.write(data[start:start + rate])


def main(prefixes):
    if prefixes == ['--soften']:
        registry = json.load(open(os.path.join(ROOT, 'sounds.json'), encoding='utf8'))
        for key, entry in registry.items():
            path = os.path.join(ROOT, 'sounds', entry['sounds'][0]['name'].split(':')[1] + '.ogg')
            data, rate = sf.read(path)
            write(path, soften(data, rate, -24.0 if key.startswith('music.') else -18.0).astype(np.float32), rate)
        return
    from stable_audio_3 import StableAudioModel

    registry = json.load(open(os.path.join(ROOT, 'sounds.json'), encoding='utf8'))
    keys = [k for k in registry if not prefixes or k.startswith(tuple(prefixes))]
    paths = {k: os.path.join(ROOT, 'sounds', registry[k]['sounds'][0]['name'].split(':')[1] + '.ogg') for k in keys}
    # Every key must have a prompt before the long run starts.
    jobs = {k: job(k, sf.info(paths[k]).duration) for k in keys}
    models = {}
    for number, key in enumerate(keys, 1):
        name = 'small-music' if key.startswith('music.') else 'small-sfx'
        if name not in models:
            models[name] = StableAudioModel.from_pretrained(name)
        model = models[name]
        prompt, seconds = jobs[key]
        music = name == 'small-music'
        audio = model.generate(prompt=prompt, duration=seconds if music else max(2.0, seconds + 0.5),
                               seed=zlib.crc32(key.encode()) & 0x7FFFFFFF)
        data = audio[0].float().cpu().numpy().mean(axis=0)  # mono, so the game can place it in the world
        rate = model.model.sample_rate
        data = trim(data, rate, seconds)
        if music:
            data = data * 0.5  # music sits under the effects
        write(paths[key], data.astype(np.float32), rate)
        print('%d/%d %s' % (number, len(keys), key), flush=True)


if __name__ == '__main__':
    main(sys.argv[1:])
