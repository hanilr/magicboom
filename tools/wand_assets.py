"""Writes the placeholder wand art, the 112 wand item models, and the wand table block textures
(docs/roadmap.md section 3).

Each wand model has two layers: a stick whose length shows the size and whose look shows the
texture (16 PNGs, one per size and texture), and a white tip that the client tints with the wand's
color (4 PNGs, one per size). Each table is a wooden tile with a border and a center rune, in the
Arcanum color for crafting and the neutral color for repair. Standard library only.

    python tools/wand_assets.py          write every file
    python tools/wand_assets.py --check  fail if any file is missing
"""
import json
import os
import struct
import sys
import zlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'magicboom')
TEXTURES = os.path.join(ROOT, 'textures', 'item')
BLOCK_TEXTURES = os.path.join(ROOT, 'textures', 'block')
MODELS = os.path.join(ROOT, 'models', 'item')

SIZES = {'mini': 7, 'small': 9, 'medium': 11, 'large': 13}  # stick length in pixels
WOODS = ['thin', 'thick', 'branchy', 'smooth']
COLORS = ['red', 'blue', 'green', 'yellow', 'white', 'black', 'purple']

THIN = (0x9C, 0x6B, 0x3A, 255)
THICK = (0x6B, 0x44, 0x23, 255)
THICK_EDGE = (0x4A, 0x2E, 0x17, 255)
BRANCHY = (0x7A, 0x52, 0x30, 255)
TWIG = (0x5C, 0x8A, 0x3A, 255)
SMOOTH = (0xD2, 0xB4, 0x8C, 255)
SMOOTH_SHINE = (0xF0, 0xDE, 0xB4, 255)
TIP = (0xF5, 0xF5, 0xF5, 255)

PLANK = (0xA2, 0x82, 0x4E, 255)
PLANK_DARK = (0x7A, 0x60, 0x38, 255)
TABLES = {'wand_crafting_table': (0x7B, 0x3F, 0xA0, 255), 'wand_repair_table': (0x8A, 0x8A, 0x8A, 255)}


def png(path, pixels):
    """Writes a 16x16 RGBA PNG from a dict {(x, y): rgba}."""
    rows = b''
    for y in range(16):
        rows += b'\x00' + b''.join(bytes(pixels.get((x, y), (0, 0, 0, 0))) for x in range(16))

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xFFFFFFFF)

    data = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, 6, 0, 0, 0))
    data += chunk(b'IDAT', zlib.compress(rows, 9)) + chunk(b'IEND', b'')
    with open(path, 'wb') as f:
        f.write(data)


def stick(length, wood):
    """A diagonal stick from the bottom-left corner, as in the vanilla handheld items."""
    pixels = {}
    for i in range(length):
        x, y = 1 + i, 14 - i
        if wood == 'thin':
            pixels[(x, y)] = THIN
        elif wood == 'thick':
            pixels[(x, y)] = THICK
            pixels[(x + 1, y)] = THICK_EDGE
            pixels[(x, y - 1)] = THICK_EDGE
        elif wood == 'branchy':
            pixels[(x, y)] = BRANCHY
            if i % 3 == 2:
                pixels[(x - 1, y - 1)] = TWIG
        else:
            pixels[(x, y)] = SMOOTH_SHINE if i % 2 else SMOOTH
    return pixels


def tip(length):
    x, y = 1 + length, 14 - length
    return {(x, y): TIP, (min(x + 1, 15), y): TIP, (x, max(y - 1, 0)): TIP, (min(x + 1, 15), max(y - 1, 0)): TIP}


def table_face(rune, top):
    """A plank tile with a dark border; the top carries a diamond rune, the side a stripe."""
    pixels = {}
    for x in range(16):
        for y in range(16):
            edge = x in (0, 15) or y in (0, 15)
            pixels[(x, y)] = PLANK_DARK if edge or (not top and y in (5, 10)) else PLANK
    if top:
        for x in range(16):
            for y in range(16):
                if abs(x - 7.5) + abs(y - 7.5) in (4.0, 5.0):
                    pixels[(x, y)] = rune
    else:
        for x in range(3, 13):
            pixels[(x, 2)] = rune
    return pixels


def files():
    """Every generated file and the function that writes it."""
    out = {}
    for size, length in SIZES.items():
        for wood in WOODS:
            out[os.path.join(TEXTURES, f'wand_{size}_{wood}.png')] = lambda p, l=length, w=wood: png(p, stick(l, w))
        out[os.path.join(TEXTURES, f'wand_tip_{size}.png')] = lambda p, l=length: png(p, tip(l))
        for wood in WOODS:
            for color in COLORS:
                model = {
                    'parent': 'minecraft:item/handheld',
                    'textures': {
                        'layer0': f'magicboom:item/wand_{size}_{wood}',
                        'layer1': f'magicboom:item/wand_tip_{size}',
                    },
                }
                out[os.path.join(MODELS, f'wand_{size}_{wood}_{color}.json')] = lambda p, m=model: write_json(p, m)
    for table, rune in TABLES.items():
        out[os.path.join(BLOCK_TEXTURES, f'{table}_top.png')] = lambda p, r=rune: png(p, table_face(r, True))
        out[os.path.join(BLOCK_TEXTURES, f'{table}_side.png')] = lambda p, r=rune: png(p, table_face(r, False))
    return out


def write_json(path, value):
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, indent=2)
        f.write('\n')


def main():
    targets = files()
    if '--check' in sys.argv:
        missing = [path for path in targets if not os.path.exists(path)]
        for path in missing:
            print('missing', os.path.relpath(path))
        print(f'{len(targets) - len(missing)}/{len(targets)} wand asset files present')
        sys.exit(1 if missing else 0)
    for path, write in targets.items():
        write(path)
    print(f'wrote {len(targets)} wand asset files')


if __name__ == '__main__':
    main()
