"""Writes the placeholder art for the world milestone (docs/roadmap.md section 3): the Regnum portal
surface, the Keeper's skin, and the Gliding effect icon, plus the portal's block models and
blockstate. Standard library only.

    python tools/world_assets.py          write every file
    python tools/world_assets.py --check  fail if any file is missing
"""
import json
import os
import struct
import sys
import zlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'magicboom')

PORTAL = (0x3A, 0x14, 0x5C, 190)
PORTAL_LIGHT = (0x7B, 0x3F, 0xA0, 210)
PORTAL_SPARK = (0xC9, 0x9C, 0xE8, 230)

ROBE = (0x24, 0x1E, 0x2C, 255)
ROBE_TRIM = (0x7B, 0x3F, 0xA0, 255)
SKIN = (0xB8, 0x9A, 0x86, 255)
EYES = (0xC9, 0x9C, 0xE8, 255)

GUARDIAN_ROBE = (0xD8, 0xE4, 0xEC, 255)
GUARDIAN_TRIM = (0xF2, 0xC3, 0x00, 255)
WIZARD_ROBE = (0x4A, 0x2A, 0x6E, 255)
WIZARD_TRIM = (0xC9, 0x9C, 0xE8, 255)


def polish(pixels):
    """Gives flat creature paint some life: fixed per-pixel grain, a lit top and a dark underside on
    every run of opaque pixels, and a dark rim where paint meets nothing. Glowing pixels stay bright."""
    out = {}
    pixels = {k: (tuple(v) + (255,) if len(v) == 3 else tuple(v)) for k, v in pixels.items()}
    for (x, y), c in pixels.items():
        if c[3] == 0 or sum(c[:3]) > 600:
            out[(x, y)] = c
            continue
        h = ((x * 73856093) ^ (y * 19349663)) & 0xFF
        f = 0.94 + 0.12 * (h / 255.0)
        above = pixels.get((x, y - 1))
        below = pixels.get((x, y + 1))
        if above is None or above[3] == 0:
            f *= 1.12
        if below is None or below[3] == 0:
            f *= 0.8
        out[(x, y)] = tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)
    return out


def png(path, size, pixels, fill=(0, 0, 0, 0)):
    """Writes a square RGBA PNG from a dict {(x, y): rgba}."""
    width, height = size
    if os.sep + 'entity' + os.sep in path and 'wizard_' not in path:
        pixels = polish(pixels)
    rows = b''
    for y in range(height):
        rows += b'\x00' + b''.join(bytes(pixels.get((x, y), fill)) for x in range(width))

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xFFFFFFFF)

    data = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0))
    data += chunk(b'IDAT', zlib.compress(rows, 9)) + chunk(b'IEND', b'')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(data)


def portal_pixels():
    """A dark violet pane with a lighter diagonal band and a few sparks."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            band = (x + y) % 8
            pixels[(x, y)] = PORTAL_LIGHT if band in (0, 1) else PORTAL
    for spark in [(3, 5), (11, 2), (7, 12), (13, 10), (1, 14)]:
        pixels[spark] = PORTAL_SPARK
    return pixels


def keeper_pixels(robe=ROBE, trim=ROBE_TRIM, **style):
    """The villager texture layout (tools/npc_art.py): a shaded robe with folds and trim, a face with
    eyes and brows, and by default a hat in a darker robe color, dark hair and a belt. The Keeper
    wears a dark robe with violet trim; every master wears their school's colors."""
    import npc_art
    style.setdefault('hair', (0x3A, 0x2A, 0x22, 255))
    style.setdefault('hat', npc_art.shade(robe, 0.7))
    style.setdefault('belt', npc_art.shade(trim, 0.8))
    style.setdefault('seed', 'master')
    return npc_art.villager_skin(robe, trim, skin=SKIN, eyes=EYES, **style)


def launch_pad_top():
    """Polished blackstone with a violet border and an upward arrow."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            border = x in (0, 15) or y in (0, 15)
            pixels[(x, y)] = (0x7B, 0x3F, 0xA0, 255) if border else (0x2E, 0x28, 0x34, 255)
    for y in range(4, 13):
        pixels[(7, y)] = pixels[(8, y)] = (0xC9, 0x9C, 0xE8, 255)
    for i in range(4):
        pixels[(7 - i, 4 + i)] = pixels[(8 + i, 4 + i)] = (0xC9, 0x9C, 0xE8, 255)
    return pixels


def launch_pad_side():
    """Polished blackstone with a violet top edge."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            pixels[(x, y)] = (0x7B, 0x3F, 0xA0, 255) if y < 2 else (0x2E, 0x28, 0x34, 255)
    return pixels


def gliding_pixels():
    """The Gliding effect icon (18x18): a pale feather on a diagonal."""
    pixels = {}
    for i in range(14):
        pixels[(2 + i, 15 - i)] = (0xE8, 0xF4, 0xFA, 255)
        for w in range(1, 3):
            if 3 < i < 13:
                pixels[(2 + i - w, 15 - i - w)] = (0xC9, 0xE8, 0xF5, 255)
                pixels[(2 + i + w, 15 - i + w)] = (0xA8, 0xD4, 0xEA, 255)
    return pixels


def write_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, indent=2)
        f.write('\n')


MANA = (0x6A, 0x2C, 0xB8, 170)
MANA_LIGHT = (0x9A, 0x5C, 0xE0, 185)
MANA_SPARK = (0xE4, 0xC8, 0xFF, 220)


def mana_pool_pixels():
    """Purple liquid with lighter ripples and a few bright motes."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            ripple = (x * 2 + y * 3 + (x * y) % 5) % 9
            pixels[(x, y)] = MANA_LIGHT if ripple in (0, 1, 2) else MANA
    for spark in [(2, 3), (9, 1), (6, 9), (13, 7), (4, 14), (11, 12)]:
        pixels[spark] = MANA_SPARK
    return pixels


ASCENT = (0x14, 0x10, 0x20, 255)
ASCENT_RUNE = (0x9A, 0x5C, 0xE0, 255)
ASCENT_GLOW = (0xE4, 0xC8, 0xFF, 255)


def ascent_pad_pixels():
    """A dark slab with a glowing rune ring and a bright middle."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if r < 1.8:
                pixels[(x, y)] = ASCENT_GLOW
            elif 4.6 < r < 5.8 or 6.6 < d < 7.6 and (x + y) % 2 == 0:
                pixels[(x, y)] = ASCENT_RUNE
            else:
                pixels[(x, y)] = ASCENT
    return pixels


WIZARD_ROLES = {
    # role: (robe, trim, extra style)
    'elder': ((0x3A, 0x22, 0x5A, 255), (0xE0, 0xB8, 0x4A, 255),
              dict(beard=(0xE8, 0xE8, 0xEC, 255), hair=(0xE8, 0xE8, 0xEC, 255), hat=(0x2A, 0x16, 0x44, 255), belt=(0xE0, 0xB8, 0x4A, 255))),
    'alchemist': ((0x2F, 0x5A, 0x3C, 255), (0xC8, 0xE0, 0x8A, 255),
                  dict(hair=(0x5A, 0x3A, 0x22, 255), hat=None, belt=(0x4A, 0x32, 0x20, 255))),
    'woodwright': ((0x6A, 0x4A, 0x2E, 255), (0xB8, 0x9A, 0x6A, 255),
                   dict(beard=(0x5A, 0x3A, 0x22, 255), hair=(0x5A, 0x3A, 0x22, 255), hat=(0x3A, 0x2A, 0x1C, 255), belt=(0x2A, 0x1E, 0x14, 255))),
    'scribe': ((0x2A, 0x3A, 0x6A, 255), (0xC8, 0xD0, 0xE0, 255),
               dict(hair=(0x9A, 0x9A, 0xA4, 255), hat=None, belt=(0xC8, 0xD0, 0xE0, 255))),
    'wanderer': ((0x4A, 0x6A, 0x6A, 255), (0xE0, 0xC0, 0x7A, 255),
                 dict(beard=(0x8A, 0x6A, 0x42, 255), hair=(0x8A, 0x6A, 0x42, 255), hat=(0x3A, 0x4A, 0x4A, 255), belt=(0x7A, 0x5A, 0x32, 255))),
}


def wizard_files():
    import npc_art
    return [(os.path.join(ROOT, 'textures', 'entity', 'wizard_' + role + '.png'),
             (lambda role_: lambda path: png(path, (64, 64), npc_art.villager_skin(
                 WIZARD_ROLES[role_][0], WIZARD_ROLES[role_][1], skin=SKIN, eyes=EYES, seed='wizard' + role_, **WIZARD_ROLES[role_][2])))(role))
            for role in WIZARD_ROLES]


def files():
    """Every file this script writes, as (path, writer)."""
    portal_texture = 'magicboom:block/regnum_portal'
    model = lambda parent: {
        'parent': parent,
        'render_type': 'minecraft:translucent',
        'textures': {'particle': portal_texture, 'portal': portal_texture},
    }
    return [
        (os.path.join(ROOT, 'textures', 'block', 'regnum_portal.png'),
         lambda path: png(path, (16, 16), portal_pixels())),
        (os.path.join(ROOT, 'textures', 'entity', 'keeper.png'),
         lambda path: png(path, (64, 64), keeper_pixels())),
        (os.path.join(ROOT, 'textures', 'entity', 'island_guardian.png'),
         lambda path: png(path, (64, 64), keeper_pixels(GUARDIAN_ROBE, GUARDIAN_TRIM))),
        *wizard_files(),
        (os.path.join(ROOT, 'textures', 'block', 'launch_pad_top.png'),
         lambda path: png(path, (16, 16), launch_pad_top())),
        (os.path.join(ROOT, 'textures', 'block', 'launch_pad_side.png'),
         lambda path: png(path, (16, 16), launch_pad_side())),
        (os.path.join(ROOT, 'models', 'block', 'launch_pad.json'),
         lambda path: write_json(path, {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
             'top': 'magicboom:block/launch_pad_top', 'side': 'magicboom:block/launch_pad_side',
             'bottom': 'minecraft:block/polished_blackstone'}})),
        (os.path.join(ROOT, 'blockstates', 'launch_pad.json'),
         lambda path: write_json(path, {'variants': {'': {'model': 'magicboom:block/launch_pad'}}})),
        (os.path.join(ROOT, 'textures', 'block', 'mana_pool.png'),
         lambda path: png(path, (16, 16), mana_pool_pixels())),
        (os.path.join(ROOT, 'models', 'block', 'mana_pool.json'),
         lambda path: write_json(path, {
             'render_type': 'minecraft:translucent',
             'textures': {'all': 'magicboom:block/mana_pool', 'particle': 'magicboom:block/mana_pool'},
             'elements': [{'from': [0, 0, 0], 'to': [16, 14, 16], 'faces': {
                 'down': {'texture': '#all', 'cullface': 'down'},
                 'up': {'texture': '#all'},
                 'north': {'texture': '#all', 'cullface': 'north'},
                 'south': {'texture': '#all', 'cullface': 'south'},
                 'west': {'texture': '#all', 'cullface': 'west'},
                 'east': {'texture': '#all', 'cullface': 'east'}}}]})),
        (os.path.join(ROOT, 'blockstates', 'mana_pool.json'),
         lambda path: write_json(path, {'variants': {'': {'model': 'magicboom:block/mana_pool'}}})),
        (os.path.join(ROOT, 'textures', 'block', 'ascent_pad.png'),
         lambda path: png(path, (16, 16), ascent_pad_pixels())),
        (os.path.join(ROOT, 'models', 'block', 'ascent_pad.json'),
         lambda path: write_json(path, {'textures': {'all': 'magicboom:block/ascent_pad', 'particle': 'magicboom:block/ascent_pad'},
             'elements': [{'from': [0, 0, 0], 'to': [16, 2, 16], 'faces': {
                 d: {'texture': '#all', 'cullface': d} if d == 'down' else {'texture': '#all'} for d in ('down', 'up', 'north', 'south', 'west', 'east')}}]})),
        (os.path.join(ROOT, 'blockstates', 'ascent_pad.json'),
         lambda path: write_json(path, {'variants': {'': {'model': 'magicboom:block/ascent_pad'}}})),
        (os.path.join(ROOT, 'textures', 'mob_effect', 'gliding.png'),
         lambda path: png(path, (18, 18), gliding_pixels())),
        (os.path.join(ROOT, 'models', 'block', 'regnum_portal_ns.json'),
         lambda path: write_json(path, model('minecraft:block/nether_portal_ns'))),
        (os.path.join(ROOT, 'models', 'block', 'regnum_portal_ew.json'),
         lambda path: write_json(path, model('minecraft:block/nether_portal_ew'))),
        (os.path.join(ROOT, 'blockstates', 'regnum_portal.json'),
         lambda path: write_json(path, {'variants': {
             'axis=x': {'model': 'magicboom:block/regnum_portal_ns'},
             'axis=z': {'model': 'magicboom:block/regnum_portal_ew'},
         }})),
    ]


def main():
    if '--check' in sys.argv:
        missing = [path for path, _ in files() if not os.path.exists(path)]
        for path in missing:
            print('missing: ' + os.path.relpath(path))
        sys.exit(1 if missing else 0)
    for path, writer in files():
        writer(path)
    print('wrote %d files' % len(files()))


if __name__ == '__main__':
    main()
