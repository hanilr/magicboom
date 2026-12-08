"""The creatures' own bodies: one description each, from which both the Java model data
(client/CreatureDesigns.java) and the textures are written, so shapes and skins always agree.
Standard library only.

    python tools/creature_models.py

Coordinates are in pixels (16 to a block), y up from the ground, the front toward -z. Parts are
animated by their names: head, arm_*, leg_*, wing_*, tail*, orbit*, cape*.
"""
import os
import random
import struct
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, '..', 'common', 'src', 'main', 'resources', 'assets', 'magicboom', 'textures', 'entity', 'creature')
JAVA = os.path.join(HERE, '..', 'common', 'src', 'main', 'java', 'com', 'magicboom', 'client', 'CreatureDesigns.java')
SHEET = 256


def rgb(text):
    return tuple(int(text[i:i + 2], 16) for i in (0, 2, 4))


class Creature:
    def __init__(self, name, base, trim, glow, shadow):
        self.name, self.shadow = name, shadow
        self.colors = {'base': rgb(base), 'trim': rgb(trim), 'glow': rgb(glow), 'dark': tuple(c // 3 for c in rgb(base)),
                       'light': tuple(min(255, int(c * 1.4) + 20) for c in rgb(base))}
        self.parts = []

    def part(self, name, pivot, rot=(0, 0, 0), parent=None):
        assert name not in [p['name'] for p in self.parts], (self.name, name, 'would replace a part of the same name')
        part = {'name': name, 'parent': parent, 'pivot': pivot, 'rot': rot, 'boxes': []}
        self.parts.append(part)
        return part

    def box(self, part, x, y, z, w, h, d, color='base', eyes=False, bands=None, inflate=0.0):
        part['boxes'].append({'at': (x, y, z), 'size': (w, h, d), 'color': color, 'eyes': eyes, 'bands': bands, 'inflate': inflate})


# --- Body kinds ---------------------------------------------------------------------------------

def biped(c, height, bulk=1.0, robe=False, helmet=None, horns=0, crown=False, pauldrons=False, cape=False, weapon=None,
          halo=False, shards=0, floating=False):
    """A humanoid of this many pixels: head about a quarter, legs a little over a third."""
    head = max(7, round(height * 0.23))
    legs = round(height * 0.38)
    torso = height - head - legs
    tw, td = max(7, round(head * 1.15 * bulk)), max(4, round(head * 0.55 * bulk))
    arm = max(3, round(head * 0.4 * bulk))
    leg = max(3, round(tw * 0.42))
    top = legs + torso

    body = c.part('body', (0, top, 0))
    c.box(body, -tw // 2, legs + torso // 3, -td // 2, tw, torso - torso // 3, td, bands='trim')
    c.box(body, -(tw - 2) // 2, legs, -(td - 1) // 2, tw - 2, torso // 3, td - 1, 'dark')
    c.box(body, -1, legs + torso // 2, -td // 2 - 1, 2, 3, 1, 'glow')
    h = c.part('head', (0, top, 0))
    c.box(h, -head // 2, top, -head // 2, head, head, head, 'base' if helmet else 'light', eyes=True)
    if helmet:
        c.box(h, -head // 2, top + head - 3, -head // 2, head, 3, head, helmet, inflate=0.7)
        c.box(h, -head // 2, top, 0, head, head - 3, head // 2, helmet, inflate=0.5)
    for i in range(horns):
        s = -1 if i % 2 == 0 else 1
        rise = i // 2 * 3
        horn = c.part('horn%d' % i, (s * head // 2, top + head - 2 - rise, 0), (0, 0, s * 25), 'head')
        c.box(horn, s * head // 2 - 1, top + head - 3 - rise, -1, 2, head // 2 + 2, 2, 'trim')
    if crown:
        for i, x in enumerate((-head // 2, -1, head // 2 - 2)):
            c.box(h, x, top + head, -head // 2, 2, 4 if i == 1 else 3, 2, 'glow')
            c.box(h, x, top + head, head // 2 - 2, 2, 3, 2, 'trim')
    if halo:
        ring = c.part('orbit_halo', (0, top + head + 3, 0))
        r = head // 2 + 2
        for x, z, w, d in ((-r, -r, 2 * r, 1), (-r, r - 1, 2 * r, 1), (-r, -r + 1, 1, 2 * r - 2), (r - 1, -r + 1, 1, 2 * r - 2)):
            c.box(ring, x, top + head + 3, z, w, 1, d, 'glow')
    for s, tag in ((-1, 'r'), (1, 'l')):
        x = s * (tw // 2) - (arm if s < 0 else 0)
        limb = c.part('arm_' + tag, (s * (tw // 2 + arm // 2), top - 2, 0))
        length = torso + legs // 4
        c.box(limb, x, top - length, -arm // 2, arm, length, arm, bands='trim')
        c.box(limb, x, top - length - 2, -arm // 2, arm, 3, arm, 'dark', inflate=0.4)
        if pauldrons:
            c.box(limb, x - 1, top - 3, -arm // 2 - 1, arm + 2, 4, arm + 2, 'trim')
            c.box(limb, x + arm // 2 - 1, top + 1, -1, 2, 3, 2, 'glow')
        hand = top - length
        if weapon == 'sword' and s < 0:
            c.box(limb, x + arm // 2, hand - 1, -arm // 2 - 3, 1, 2, 4, 'trim')
            c.box(limb, x + arm // 2, hand - 1, -arm // 2 - 3 - height // 2, 1, 3, height // 2, 'light', bands='glow')
        if weapon == 'staff' and s < 0:
            c.box(limb, x + arm // 2, hand - legs // 2, -arm // 2 - 2, 2, height * 2 // 3, 2, 'dark')
            c.box(limb, x + arm // 2 - 1, hand - legs // 2 + height * 2 // 3, -arm // 2 - 3, 4, 4, 4, 'glow')
        if weapon == 'spear' and s < 0:
            c.box(limb, x + arm // 2, 1, -arm // 2 - 2, 1, height, 1, 'trim')
            c.box(limb, x + arm // 2 - 1, height + 1, -arm // 2 - 3, 3, 6, 3, 'glow')
        if weapon == 'fists':
            c.box(limb, x - 1, hand - 5, -arm // 2 - 1, arm + 2, 6, arm + 2, 'base', bands='glow')
    if robe or floating:
        skirt = c.part('cape_low' if floating else 'skirt', (0, legs, 0))
        c.box(skirt, -tw // 2, legs * 2 // 3, -td // 2 - 1, tw, legs - legs * 2 // 3, td + 2, bands='trim')
        c.box(skirt, -tw // 2 - 1, legs // 3, -td // 2 - 1, tw + 2, legs // 3, td + 2, 'base')
        low = 1 if robe else legs // 6
        c.box(skirt, -tw // 2 - 2, low, -td // 2 - 2, tw + 4, legs // 3 - low, td + 4, 'dark', bands='trim')
    else:
        for s, tag in ((-1, 'r'), (1, 'l')):
            x = -leg if s < 0 else 0
            limb = c.part('leg_' + tag, (s * leg // 2, legs, 0))
            c.box(limb, x, 0, -leg // 2, leg, legs, leg, bands='trim')
            c.box(limb, x, 0, -leg // 2 - 1, leg, 3, leg + 1, 'dark', inflate=0.3)
    if cape:
        cloth = c.part('cape', (0, top, td // 2 + 1), (8, 0, 0))
        c.box(cloth, -tw // 2 - 1, legs // 3, td // 2 + 1, tw + 2, top - legs // 3, 1, 'trim', bands='glow')
    for i in range(shards):
        shard = c.part('orbit%d' % i, (0, legs + torso // 2, 0), (0, i * 360 // shards, 0))
        c.box(shard, tw // 2 + arm + 3, legs + torso // 2 + (i % 2) * 6 - 3, -1, 2, 5, 2, 'glow')


def wisp(c, size, style):
    mid = size // 2
    body = c.part('body', (0, mid, 0))
    core = size * 5 // 8
    low = mid - core // 2
    head = c.part('head', (0, mid, 0))
    c.box(head, -core // 2, low, -core // 2, core, core, core, 'base', eyes=True, bands='trim')
    c.box(body, -core // 4, low + core, -core // 4, core // 2, 2, core // 2, 'trim')
    if style == 'mirror':
        for i in range(4):
            pane = c.part('orbit%d' % i, (0, mid, 0), (0, i * 90, 0))
            c.box(pane, core // 2 + 2, mid - 3, -2, 1, 7, 5, 'light', bands='glow')
    elif style == 'imp':
        for s, tag in ((-1, 'r'), (1, 'l')):
            c.box(head, s * core // 2 - 1, low + core - 1, -1, 2, 4, 2, 'dark')
            wing = c.part('wing_' + tag, (s * core // 2, mid, core // 4))
            c.box(wing, s * core // 2 - (6 if s < 0 else 0), mid - 3, core // 4, 6, 5, 1, 'trim', bands='glow')
        tail = c.part('tail', (0, low, core // 2))
        c.box(tail, -1, low - 3, core // 2, 1, 4, 1, 'dark')
        c.box(tail, -2, low - 5, core // 2 - 1, 3, 3, 3, 'glow')
    elif style == 'grave':
        c.box(head, -core // 2, low - 2, -core // 2, core, 2, core, 'light')
        for i in range(5):
            tail = c.part('tail%d' % i, (-core // 2 + 1 + i * core // 5, low - 2, (i % 2) * 2 - 1))
            c.box(tail, -core // 2 + i * core // 5, low - 5 - i % 3 * 2, (i % 2) * 2 - 1, 2, 3 + i % 3 * 2, 2, 'dark', bands='glow')
    else:  # gale: rings of wind
        for i, (r, y) in enumerate(((core // 2 + 3, mid + 1), (core // 2 + 1, low - 2), (core // 2 - 2, low - 5))):
            ring = c.part('orbit_ring%d' % i, (0, y, 0), (0, i * 30, 0))
            for x, z, w, d in ((-r, -r, 2 * r - 2, 1), (-r + 2, r - 1, 2 * r - 2, 1), (-r, -r + 3, 1, 2 * r - 3), (r - 1, -r, 1, 2 * r - 3)):
                c.box(ring, x, y, z, w, 1, d, 'light' if i % 2 else 'glow')


def quadruped(c, height, length, spikes, mane=False):
    leg = height * 2 // 5
    thick = height - leg
    width = max(6, length * 2 // 5)
    body = c.part('body', (0, leg + thick // 2, 0))
    c.box(body, -width // 2, leg, -length // 2, width, thick, length, bands='trim')
    head = c.part('head', (0, leg + thick - 2, -length // 2))
    c.box(head, -width // 2 + 1, leg + thick // 3, -length // 2 - 6, width - 2, width - 2, 6, 'base', eyes=True)
    c.box(head, -2, leg + thick // 3, -length // 2 - 9, 4, 3, 3, 'dark')
    for s in (-1, 1):
        c.box(head, s * (width // 2 - 2) - 1, leg + thick // 3 + width - 2, -length // 2 - 3, 2, 3, 2, 'trim')
    if mane:
        c.box(body, -width // 2 - 1, leg + 1, -length // 2 - 1, width + 2, thick, 5, 'glow')
    for i, (x, z) in enumerate(((-width // 2, -length // 2), (width // 2 - 3, -length // 2), (-width // 2, length // 2 - 3),
                                (width // 2 - 3, length // 2 - 3))):
        limb = c.part('leg_%s%d' % ('r' if x < 0 else 'l', i // 2), (x + 1, leg, z + 1))
        c.box(limb, x, 0, z, 3, leg, 3, 'dark', bands='trim')
    for i in range(spikes):
        z = -length // 2 + 2 + i * (length - 4) // max(1, spikes - 1)
        c.box(body, -1, leg + thick, z, 2, 3 + (i % 2) * 2, 2, 'glow' if i % 2 else 'trim')
    tail = c.part('tail', (0, leg + thick - 2, length // 2), (-20, 0, 0))
    c.box(tail, -1, leg + thick - 3, length // 2, 2, 2, 7, 'dark')
    c.box(tail, -2, leg + thick - 4, length // 2 + 7, 4, 4, 3, 'glow')


def crawler(c):
    body = c.part('body', (0, 5, 0))
    c.box(body, -5, 3, -2, 10, 6, 10, 'base', bands='trim')
    for x, y, z, h in ((-3, 9, 1, 3), (1, 9, 4, 4), (2, 9, -1, 2)):
        c.box(body, x, y, z, 2, h, 2, 'trim')
        c.box(body, x - 1, y + h, z - 1, 4, 2, 4, 'glow')
    head = c.part('head', (0, 6, -2))
    c.box(head, -4, 3, -8, 8, 6, 6, 'base', eyes=True)
    for s in (-1, 1):
        c.box(head, s * 2 - 1, 1, -9, 1, 3, 2, 'light')
    for i in range(3):
        for s, tag in ((-1, 'r'), (1, 'l')):
            z = -2 + i * 4
            limb = c.part('leg_%s%d' % (tag, i), (s * 5, 6, z), (0, s * (i - 1) * -25, s * 20))
            c.box(limb, 5 if s > 0 else -13, 5, z - 1, 8, 2, 2, 'trim')
            c.box(limb, 11 if s > 0 else -13, 0, z - 1, 2, 6, 2, 'dark')


def bird(c):
    body = c.part('body', (0, 6, 0))
    c.box(body, -3, 3, -4, 6, 6, 9, bands='trim')
    head = c.part('head', (0, 8, -4))
    c.box(head, -2, 7, -8, 5, 5, 5, 'light', eyes=True)
    c.box(head, -1, 8, -11, 2, 2, 3, 'glow')
    c.box(head, -1, 12, -6, 1, 3, 3, 'glow')
    for s, tag in ((-1, 'r'), (1, 'l')):
        wing = c.part('wing_' + tag, (s * 3, 8, 0))
        c.box(wing, 3 if s > 0 else -12, 7, -3, 9, 1, 6, 'base', bands='trim')
        c.box(wing, 12 if s > 0 else -18, 7, -2, 6, 1, 4, 'glow')
        c.box(body, s * 2 - 1, 0, 0, 1, 3, 1, 'glow')
    tail = c.part('tail', (0, 7, 5), (-15, 0, 0))
    c.box(tail, -3, 6, 5, 6, 1, 6, 'trim', bands='glow')


def moth(c):
    body = c.part('body', (0, 7, 0))
    c.box(body, -2, 4, -2, 4, 5, 8, 'base', bands='trim')
    head = c.part('head', (0, 8, -2))
    c.box(head, -3, 6, -6, 6, 5, 4, 'light', eyes=True)
    for s, tag in ((-1, 'r'), (1, 'l')):
        c.box(head, s * 2 - 1, 11, -5, 1, 4, 1, 'dark')
        c.box(head, s * 3 - 1, 14, -5, 2, 2, 1, 'glow')
        wing = c.part('wing_' + tag, (s * 2, 8, 0))
        c.box(wing, 2 if s > 0 else -13, 8, -5, 11, 1, 8, 'light', bands='glow')
        c.box(wing, 2 if s > 0 else -10, 7, 3, 8, 1, 6, 'trim', bands='glow')


def turret(c):
    base = c.part('skirt', (0, 3, 0))
    c.box(base, -5, 0, -5, 10, 2, 10, 'dark', bands='trim')
    c.box(base, -2, 2, -2, 4, 3, 4, 'trim')
    head = c.part('head', (0, 10, 0))
    c.box(head, -4, 6, -4, 8, 8, 8, 'base', eyes=True, bands='trim')
    c.box(head, -1, 8, -6, 2, 2, 2, 'glow')
    for i in range(3):
        shard = c.part('orbit%d' % i, (0, 10, 0), (0, i * 120, 0))
        c.box(shard, 6, 7 + i, -1, 2, 6, 2, 'glow')


def dummy(c):
    base = c.part('skirt', (0, 1, 0))
    c.box(base, -6, 0, -6, 12, 1, 12, 'dark')
    c.box(base, -1, 1, -1, 2, 10, 2, 'dark')
    body = c.part('body', (0, 11, 0))
    c.box(body, -5, 11, -3, 10, 12, 6, bands='trim')
    c.box(body, -2, 15, -4, 4, 4, 1, 'glow')
    c.box(body, -9, 19, -1, 18, 2, 2, 'dark')
    head = c.part('head', (0, 23, 0))
    c.box(head, -4, 23, -4, 8, 8, 8, 'light', eyes=True)


# --- The creatures -------------------------------------------------------------------------------

def creatures():
    out = []

    def new(name, base, trim, glow, shadow):
        c = Creature(name, base, trim, glow, shadow)
        out.append(c)
        return c

    biped(new('rune_construct', '5a4a80', '2c2048', 'c890ff', 0.6), 33, 1.35, pauldrons=True, weapon='fists', shards=3)
    biped(new('thread_weaver', '6a2c78', 'd8b8ff', 'ff7ae8', 0.6), 35, 0.85, robe=True, helmet='dark', shards=5)
    biped(new('aetheron', '36185c', 'd8b040', 'b060ff', 0.9), 48, 1.1, robe=True, horns=2, crown=True, pauldrons=True, cape=True,
          weapon='staff', shards=4, halo=True)
    wisp(new('mirror_wisp', '9898c8', 'd8d8ff', 'b0e0ff', 0.25), 13, 'mirror')
    wisp(new('ember_imp', 'a03818', '501808', 'ffb030', 0.25), 13, 'imp')
    quadruped(new('cinder_hound', '3a2420', 'a0381c', 'ff8a20', 0.5), 14, 14, 4, mane=True)
    biped(new('flame_warden', '4a1c14', 'c04818', 'ffa828', 0.6), 35, 1.2, helmet='trim', horns=2, pauldrons=True, weapon='sword')
    biped(new('pyraxis', '2c100c', 'c8501c', 'ffc040', 1.0), 48, 1.3, horns=4, crown=True, pauldrons=True, cape=True,
          weapon='fists', shards=6)
    crawler(new('root_crawler', '5a4428', '7a6038', '78d040', 0.6))
    quadruped(new('thorn_beast', '4c5a2c', '7a5a34', 'a8e048', 0.6), 15, 15, 6)
    biped(new('stone_sentinel', '78746c', '4c5844', '90e060', 0.7), 37, 1.4, pauldrons=True, weapon='fists')
    biped(new('terramach', '6a5c48', '3c5428', 'b0f040', 1.1), 57, 1.5, horns=2, pauldrons=True, crown=True, weapon='fists', shards=4)
    wisp(new('gale_wisp', 'b8d8e0', 'e8f8ff', '80e0ff', 0.25), 13, 'gale')
    bird(new('storm_falcon', '4c6c90', 'c8d8e8', 'ffe860', 0.3))
    biped(new('tempest_herald', '4a6488', 'd8e8f0', '90f0ff', 0.6), 35, 0.9, floating=True, helmet='trim', cape=True,
          weapon='spear', shards=3)
    biped(new('zephyros', '5878a8', 'f0f8ff', 'a0f8ff', 0.9), 51, 1.0, floating=True, crown=True, horns=4, cape=True,
          weapon='staff', shards=8, halo=True)
    moth(new('radiant_moth', 'f0e0a0', 'c89840', 'fff8d0', 0.25))
    biped(new('dawn_sentinel', 'e0d8c0', 'c89830', 'fff0a0', 0.6), 31, 1.0, helmet='trim', pauldrons=True, weapon='spear')
    biped(new('light_warden', 'f0e8d0', 'd0a030', 'ffffc0', 0.6), 35, 1.2, helmet='trim', pauldrons=True, cape=True,
          weapon='sword', halo=True)
    biped(new('solara', 'fff0c8', 'e0a828', 'ffffe0', 0.9), 51, 1.05, robe=True, crown=True, pauldrons=True, cape=True,
          weapon='staff', shards=8, halo=True)
    biped(new('dread_enemy', '1c1418', '6a1428', 'ff2848', 0.6), 31, 1.1, horns=4, pauldrons=True, cape=True, weapon='sword', shards=2)
    biped(new('shade', '181426', '302850', '60e8d8', 0.6), 31, 0.85, floating=True, helmet='dark', shards=2)
    wisp(new('grave_wisp', '283a38', '587068', '70ffc0', 0.25), 13, 'grave')
    biped(new('hollow_knight', '3c3c48', '20202c', '48d8e8', 0.6), 35, 1.25, helmet='base', horns=2, pauldrons=True, cape=True,
          weapon='sword')
    biped(new('tenebris', '120c1c', '482868', 'c040ff', 0.9), 51, 1.1, floating=True, crown=True, horns=4, pauldrons=True, cape=True,
          weapon='staff', shards=6)
    turret(new('sentry', '5a3888', '2c1c48', 'd8a8ff', 0.4))
    dummy(new('training_dummy', 'b09060', '785830', 'd83838', 0.4))
    return out


# --- Textures and Java --------------------------------------------------------------------------

def png(path, w, h, px):
    rows = b''.join(b'\x00' + b''.join(bytes(px.get((x, y), (0, 0, 0, 0))) for x in range(w)) for y in range(h))

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xFFFFFFFF)

    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(rows, 9)) + chunk(b'IEND', b''))


def paint(c):
    skin, glow = {}, {}
    rng = random.Random(c.name)
    u = v = shelf = 0
    boxes = sorted((b for p in c.parts for b in p['boxes']), key=lambda b: -(b['size'][1] + b['size'][2]))
    for b in boxes:
        w, h, d = b['size']
        assert min(w, h, d) > 0, (c.name, b['size'])
        bw, bh = 2 * (w + d), h + d
        if u + bw > SHEET:
            u, v, shelf = 0, v + shelf, 0
        assert v + bh <= SHEET, c.name + ' does not fit its sheet'
        b['uv'] = (u, v)
        faces = (('top', u + d, v, w, d, 1.18), ('bottom', u + d + w, v, w, d, 0.62), ('side', u, v + d, d, h, 0.84),
                 ('front', u + d, v + d, w, h, 1.0), ('side', u + d + w, v + d, d, h, 0.84), ('back', u + 2 * d + w, v + d, w, h, 0.76))
        for face, fx, fy, fw, fh, light in faces:
            for y in range(fh):
                for x in range(fw):
                    name = b['color']
                    if b['bands'] and face not in ('top', 'bottom') and fh > 3 and y == fh - 2:
                        name = b['bands']
                    k = light * (1.0 + rng.uniform(-0.09, 0.09))
                    if name != 'glow':
                        if x == 0 or y == fh - 1:
                            k *= 0.8
                        elif y == 0 or x == fw - 1:
                            k *= 1.1
                        k *= 1.08 - 0.16 * y / max(1, fh - 1)
                    pixel = tuple(max(0, min(255, int(ch * k))) for ch in c.colors[name]) + (255,)
                    skin[(fx + x, fy + y)] = pixel
                    if name == 'glow':
                        glow[(fx + x, fy + y)] = pixel
        if b['eyes']:
            ex, ey, size = u + d, v + d + max(1, h * 2 // 5), max(1, w // 4)
            for left in (max(1, w // 8), w - max(1, w // 8) - size):
                for x in range(size):
                    for y in range(max(1, size - 1)):
                        eye = tuple(min(255, ch + (60 if x == 0 and y == 0 else 0)) for ch in c.colors['glow']) + (255,)
                        skin[(ex + left + x, ey + y)] = glow[(ex + left + x, ey + y)] = eye
                    skin[(ex + left + x, ey - 1)] = (10, 6, 14, 255)
        u += bw
        shelf = max(shelf, bh)
    png(os.path.join(ASSETS, c.name + '.png'), SHEET, SHEET, skin)
    png(os.path.join(ASSETS, c.name + '_glow.png'), SHEET, SHEET, glow)


def num(value):
    return '%sF' % round(float(value), 2)


def java(all_creatures):
    out = ['package com.magicboom.client;', '', 'import java.util.Map;', '', 'import static com.magicboom.client.CreatureBody.box;',
           'import static com.magicboom.client.CreatureBody.part;', '',
           '/** Written by tools/creature_models.py; change the creatures there. */', 'final class CreatureDesigns {',
           '    private CreatureDesigns() {', '    }', '']
    for c in all_creatures:
        pivots = {}
        out.append('    private static CreatureBody.Design %s() {' % c.name)
        out.append('        return new CreatureBody.Design("%s", %s,' % (c.name, num(c.shadow)))
        lines = []
        for p in c.parts:
            # Model space: y down, the ground at 24; pivots relative to the parent's.
            here = (p['pivot'][0], 24 - p['pivot'][1], p['pivot'][2])
            pivots[p['name']] = here
            rel = [a - b for a, b in zip(here, pivots.get(p['parent'], (0, 0, 0)))]
            boxes = []
            for b in p['boxes']:
                (x, y, z), (w, h, d) = b['at'], b['size']
                boxes.append('box(%d, %d, %s, %s, %s, %d, %d, %d, %s)' % (
                    b['uv'][0], b['uv'][1], num(x - p['pivot'][0]), num(p['pivot'][1] - y - h), num(z - p['pivot'][2]), w, h, d,
                    num(b['inflate'])))
            lines.append('                part("%s", %s, %s, %s, %s, %s, %s, %s%s)' % (
                p['name'], '"%s"' % p['parent'] if p['parent'] else 'null', num(rel[0]), num(rel[1]), num(rel[2]),
                num(p['rot'][0]), num(p['rot'][1]), num(p['rot'][2]), ''.join(',\n                        ' + b for b in boxes)))
        out.append(',\n'.join(lines) + ');')
        out.append('    }')
        out.append('')
    out.append('    static final Map<String, CreatureBody.Design> ALL = Map.ofEntries(')
    out.append(',\n'.join('            Map.entry("%s", %s())' % (c.name, c.name) for c in all_creatures) + ');')
    out.append('}')
    with open(JAVA, 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(out) + '\n')


if __name__ == '__main__':
    everyone = creatures()
    for creature in everyone:
        paint(creature)
    java(everyone)
    print('drew', len(everyone), 'creatures')
