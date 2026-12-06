"""Writes the placeholder art and data for the Aer school (docs/roadmap.md section 3, M8): the
storm feather, the artifact and school key, the yellow uniform (item icons, armor layers, models, and
recipes), the creatures (skins, spawn egg models, and loot tables), the Gust Vent
block, and the Master of Currents' robe. Standard library only; the PNG writer is shared with
tools/world_assets.py.
    python tools/aer_assets.py          write every file
    python tools/aer_assets.py --check  fail if any file is missing
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from world_assets import ROOT, keeper_pixels, png, write_json  # noqa: E402

DATA = os.path.join(ROOT, '..', '..', 'data', 'magicboom')

YELLOW = (0xE0, 0xB8, 0x2E, 255)
YELLOW_DARK = (0x9A, 0x7B, 0x1A, 255)
YELLOW_LIGHT = (0xFF, 0xF0, 0x9E, 255)
BARK = (0x6B, 0x7B, 0x8C, 255)
BARK_DARK = (0x45, 0x52, 0x60, 255)
SAND = (0xE8, 0xEE, 0xF2, 255)
SAND_DARK = (0xB8, 0xC4, 0xCE, 255)
STONE = (0xB8, 0xC4, 0xCE, 255)
STONE_DARK = (0x7C, 0x8A, 0x96, 255)
MOSS = (0xF2, 0xE2, 0x6B, 255)
GOLD = (0xF2, 0xC3, 0x00, 255)

UNIFORM_PIECES = [('hood', 'leather_helmet'), ('robe', 'leather_chestplate'),
                  ('leggings', 'leather_leggings'), ('boots', 'leather_boots')]


def root_pixels():
    """A twisting storm feather: a bark curl with a yellow sprout (16x16)."""
    pixels = {}
    for i in range(3, 13):
        x = 3 + i - (1 if i % 3 == 0 else 0)
        for dx in (0, 1):
            pixels[(x + dx, 15 - i)] = BARK if dx == 0 else BARK_DARK
    for (x, y) in ((11, 3), (12, 2), (12, 3), (13, 2), (10, 4)):
        pixels[(x, y)] = YELLOW_LIGHT if (x + y) % 2 else YELLOW
    pixels[(5, 12)] = pixels[(4, 13)] = YELLOW
    return pixels


def artifact_pixels():
    """A yellow leaf in a golden ring (16x16)."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 5.5 <= d <= 7.0:
                pixels[(x, y)] = GOLD
            elif d < 5.5:
                pixels[(x, y)] = YELLOW_DARK
    leaf = {(7, 11), (8, 11), (7, 10), (8, 10), (6, 9), (7, 9), (8, 9), (9, 9), (6, 8), (7, 8), (8, 8), (9, 8),
            (6, 7), (7, 7), (8, 7), (9, 7), (7, 6), (8, 6), (7, 5), (8, 5), (8, 4)}
    for (x, y) in leaf:
        pixels[(x, y)] = YELLOW_LIGHT if x in (7, 8) else YELLOW
    return pixels


def key_pixels():
    """A yellow key with a round bow (16x16)."""
    pixels = {}
    for y in range(2, 8):
        for x in range(2, 8):
            if 1.5 <= ((x - 4.5) ** 2 + (y - 4.5) ** 2) ** 0.5 <= 3.0:
                pixels[(x, y)] = YELLOW_LIGHT
    for i in range(7, 14):
        pixels[(i, i)] = YELLOW
    pixels[(11, 13)] = pixels[(12, 14)] = pixels[(13, 11)] = pixels[(14, 12)] = YELLOW
    return pixels


def uniform_pixels(piece):
    """A simple yellow silhouette of a hood, robe, leggings, or boots, with bark trim (16x16)."""
    shapes = {
        'hood': [(4, 11, 3, 10), (3, 12, 6, 12)],
        'robe': [(3, 12, 3, 5), (5, 10, 5, 14), (2, 4, 5, 9), (11, 13, 5, 9)],
        'leggings': [(4, 11, 3, 5), (4, 7, 5, 14), (8, 11, 5, 14)],
        'boots': [(3, 6, 8, 13), (9, 12, 8, 13), (2, 6, 12, 13), (9, 13, 12, 13)],
    }
    pixels = {}
    for x0, x1, y0, y1 in shapes[piece]:
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                pixels[(x, y)] = YELLOW
    bottom = max(y for (_, y) in pixels)
    for (x, y) in list(pixels):
        if y == bottom:
            pixels[(x, y)] = BARK
    if piece == 'hood':
        for x in range(6, 10):
            for y in range(6, 10):
                pixels[(x, y)] = YELLOW_DARK
    return pixels


def armor_layer_pixels():
    """An armor layer (64x32): yellow cloth everywhere the model reads, with darker seams."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            pixels[(x, y)] = YELLOW_DARK if x % 8 == 0 or y % 8 == 0 else YELLOW
    return pixels


def wisp_pixels():
    """The spider layout (64x32): bark and moss with pale root lines."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            root = (x + 2 * y) % 11 == 0 or (x - y) % 13 == 0
            pixels[(x, y)] = YELLOW_LIGHT if root else (BARK_DARK if (x // 4 + y // 4) % 2 else BARK)
    return pixels


def falcon_pixels():
    """The pig layout (64x32): dark bark hide with thorn flecks."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            thorn = (x * 3 + y * 5) % 17 == 0
            pixels[(x, y)] = SAND if thorn else (YELLOW_DARK if (x // 4 + y // 4) % 2 else BARK_DARK)
    return pixels


def herald_pixels():
    """The zombie layout (64x64) as carved stone: gray blocks with moss seams."""
    pixels = {}
    for y in range(64):
        for x in range(64):
            seam = (x + y) % 9 == 0 or (x - y) % 13 == 0
            pixels[(x, y)] = MOSS if seam else (STONE if (x // 4 + y // 4) % 2 else STONE_DARK)
    for x in (9, 10, 13, 14):
        pixels[(x, 12)] = YELLOW_LIGHT
    return pixels


def zephyros_pixels():
    """The zombie layout (64x64) as a titan: dark stone, heavy moss, glowing yellow eyes."""
    pixels = {}
    for y in range(64):
        for x in range(64):
            moss = (x * 7 + y * 3) % 19 < 3
            pixels[(x, y)] = MOSS if moss else (STONE_DARK if (x // 8 + y // 8) % 2 else STONE)
    for x in (9, 10, 13, 14):
        pixels[(x, 12)] = YELLOW_LIGHT
    return pixels


def creature_loot(name):
    """0-1 storm feathers, half the time (docs/world.md section 11, drops)."""
    return {
        'type': 'minecraft:entity',
        'pools': [{
            'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': 'magicboom:storm_feather'}],
            'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.5}],
        }],
        'random_sequence': 'magicboom:entities/' + name,
    }


def elite_loot(name):
    """1-2 storm feathers, always (docs/world.md section 11, drops)."""
    return {
        'type': 'minecraft:entity',
        'pools': [{
            'rolls': 1,
            'entries': [{
                'type': 'minecraft:item',
                'name': 'magicboom:storm_feather',
                'functions': [{'function': 'minecraft:set_count',
                               'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}}],
            }],
        }],
        'random_sequence': 'magicboom:entities/' + name,
    }


def boss_loot(name):
    """Four storm feathers, always."""
    return {
        'type': 'minecraft:entity',
        'pools': [{
            'rolls': 1,
            'entries': [{
                'type': 'minecraft:item',
                'name': 'magicboom:storm_feather',
                'functions': [{'function': 'minecraft:set_count', 'count': 4}],
            }],
        }],
        'random_sequence': 'magicboom:entities/' + name,
    }


def item_model(name, parent='minecraft:item/generated'):
    return {'parent': parent, 'textures': {'layer0': 'magicboom:item/' + name}}


def uniform_recipe(piece, leather):
    return {
        'type': 'minecraft:crafting_shapeless',
        'category': 'equipment',
        'ingredients': [
            {'item': 'minecraft:' + leather},
            {'item': 'minecraft:yellow_wool'},
            {'item': 'minecraft:yellow_wool'},
            {'item': 'minecraft:amethyst_shard'},
        ],
        'result': {'id': 'magicboom:uniform_aer_' + piece, 'count': 1},
    }


def gust_pixels():
    """A pale vent grille with streaks of wind (16x16)."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            ripple = (x + y) % 5 == 0 or (x - y) % 7 == 0
            pixels[(x, y)] = SAND_DARK if ripple else SAND
    return pixels


def files():
    """Every file this script writes, as (path, writer)."""
    item_texture = lambda name: os.path.join(ROOT, 'textures', 'item', name + '.png')
    model = lambda name: os.path.join(ROOT, 'models', 'item', name + '.json')
    entity = lambda name: os.path.join(ROOT, 'textures', 'entity', name + '.png')
    out = [
        (item_texture('storm_feather'), lambda path: png(path, (16, 16), root_pixels())),
        (model('storm_feather'), lambda path: write_json(path, item_model('storm_feather'))),
        (item_texture('artifact_aer'), lambda path: png(path, (16, 16), artifact_pixels())),
        (model('artifact_aer'), lambda path: write_json(path, item_model('artifact_aer'))),
        (item_texture('school_key_aer'), lambda path: png(path, (16, 16), key_pixels())),
        (model('school_key_aer'), lambda path: write_json(path, item_model('school_key_aer'))),
        (os.path.join(ROOT, 'textures', 'models', 'armor', 'uniform_aer_layer_1.png'),
         lambda path: png(path, (64, 32), armor_layer_pixels())),
        (os.path.join(ROOT, 'textures', 'models', 'armor', 'uniform_aer_layer_2.png'),
         lambda path: png(path, (64, 32), armor_layer_pixels())),
        (entity('gale_wisp'), lambda path: png(path, (64, 32), wisp_pixels())),
        (entity('storm_falcon'), lambda path: png(path, (64, 32), falcon_pixels())),
        (entity('tempest_herald'), lambda path: png(path, (64, 64), herald_pixels())),
        (entity('zephyros'), lambda path: png(path, (64, 64), zephyros_pixels())),
        (entity('master_aer'), lambda path: png(path, (64, 64), keeper_pixels(YELLOW, BARK))),
    ]
    for block, pixels in (('arena_gust', gust_pixels),):
        out.append((os.path.join(ROOT, 'textures', 'block', block + '.png'),
                    lambda path, f=pixels: png(path, (16, 16), f())))
        out.append((os.path.join(ROOT, 'models', 'block', block + '.json'),
                    lambda path, b=block: write_json(path, {'parent': 'minecraft:block/cube_all',
                                                            'textures': {'all': 'magicboom:block/' + b}})))
        out.append((os.path.join(ROOT, 'blockstates', block + '.json'),
                    lambda path, b=block: write_json(path, {'variants': {'': {'model': 'magicboom:block/' + b}}})))
    for egg in ('gale_wisp_spawn_egg', 'storm_falcon_spawn_egg', 'tempest_herald_spawn_egg'):
        out.append((model(egg), lambda path: write_json(path, {'parent': 'minecraft:item/template_spawn_egg'})))
    for creature in ('gale_wisp', 'storm_falcon'):
        out.append((os.path.join(DATA, 'loot_table', 'entities', creature + '.json'),
                    lambda path, c=creature: write_json(path, creature_loot(c))))
    out.append((os.path.join(DATA, 'loot_table', 'entities', 'tempest_herald.json'),
                lambda path: write_json(path, elite_loot('tempest_herald'))))
    out.append((os.path.join(DATA, 'loot_table', 'entities', 'zephyros.json'),
                lambda path: write_json(path, boss_loot('zephyros'))))
    for piece, leather in UNIFORM_PIECES:
        name = 'uniform_aer_' + piece
        out.append((item_texture(name), lambda path, p=piece: png(path, (16, 16), uniform_pixels(p))))
        out.append((model(name), lambda path, n=name: write_json(path, item_model(n))))
        out.append((os.path.join(DATA, 'recipe', name + '.json'),
                    lambda path, p=piece, l=leather: write_json(path, uniform_recipe(p, l))))
    return out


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
