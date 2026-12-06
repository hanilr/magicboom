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


def png(path, size, pixels, fill=(0, 0, 0, 0)):
    """Writes a square RGBA PNG from a dict {(x, y): rgba}."""
    width, height = size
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


def keeper_pixels(robe=ROBE, trim=ROBE_TRIM):
    """The villager texture layout: a robe everywhere, a pale face, glowing eyes, and a trim along
    the robe's lower edge. The Keeper wears a dark robe with violet trim."""
    pixels = {}
    for y in range(64):
        for x in range(64):
            pixels[(x, y)] = robe
    # Head box (uv 0, 0; 8 x 10 x 8): the front face is x 8-15, y 8-17.
    for y in range(8, 18):
        for x in range(8, 16):
            pixels[(x, y)] = SKIN
    pixels[(9, 12)] = EYES
    pixels[(14, 12)] = EYES
    # Nose (uv 24, 0).
    for y in range(2, 6):
        for x in range(24, 26):
            pixels[(x, y)] = SKIN
    # Robe trim: the bottom rows of the body and the robe layer.
    for x in range(16, 40):
        pixels[(x, 37)] = trim
    for x in range(0, 24):
        pixels[(x, 55)] = trim
    return pixels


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
        (os.path.join(ROOT, 'textures', 'entity', 'wizard_villager.png'),
         lambda path: png(path, (64, 64), keeper_pixels(WIZARD_ROBE, WIZARD_TRIM))),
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
