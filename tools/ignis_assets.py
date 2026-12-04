"""Writes the placeholder art and data for the Ignis school (docs/roadmap.md section 3, M8): the
ember, the artifact and school key, the crimson uniform (item icons, armor layers, models, and
recipes), the three creatures (skins, spawn egg models, and loot tables), and the Master of Embers'
robe. Standard library only; the PNG writer is shared with tools/world_assets.py.

    python tools/ignis_assets.py          write every file
    python tools/ignis_assets.py --check  fail if any file is missing
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from world_assets import ROOT, keeper_pixels, png, write_json  # noqa: E402

DATA = os.path.join(ROOT, '..', '..', 'data', 'magicboom')

CRIMSON = (0xB0, 0x1E, 0x23, 255)
CRIMSON_DARK = (0x5E, 0x14, 0x16, 255)
CRIMSON_LIGHT = (0xE8, 0x5A, 0x3C, 255)
EMBER_ORANGE = (0xF2, 0x8C, 0x28, 255)
EMBER_YELLOW = (0xFF, 0xD8, 0x6B, 255)
GOLD = (0xF2, 0xC3, 0x00, 255)
STONE = (0x3A, 0x30, 0x30, 255)
STONE_DARK = (0x24, 0x1C, 0x1C, 255)

UNIFORM_PIECES = [('hood', 'leather_helmet'), ('robe', 'leather_chestplate'),
                  ('leggings', 'leather_leggings'), ('boots', 'leather_boots')]


def ember_pixels():
    """A glowing ember shard: a red diamond with a bright core (16x16)."""
    pixels = {}
    for y in range(3, 14):
        half = min(y - 2, 14 - y, 4)
        for x in range(8 - half, 8 + half + 1):
            pixels[(x, y)] = CRIMSON_DARK if x in (8 - half, 8 + half) else CRIMSON
    for y in range(5, 12):
        for x in range(6, 11):
            if (x - 8) ** 2 + (y - 8) ** 2 <= 4:
                pixels[(x, y)] = EMBER_ORANGE
    pixels[(8, 7)] = pixels[(7, 8)] = pixels[(8, 9)] = EMBER_YELLOW
    return pixels


def artifact_pixels():
    """A crimson flame in a golden ring (16x16)."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 5.5 <= d <= 7.0:
                pixels[(x, y)] = GOLD
            elif d < 5.5:
                pixels[(x, y)] = CRIMSON_DARK
    # The flame: a teardrop from (7, 12) up to (8, 3).
    flame = {(7, 12), (8, 12), (7, 11), (8, 11), (7, 10), (8, 10), (9, 10),
             (6, 9), (7, 9), (8, 9), (9, 9), (6, 8), (7, 8), (8, 8), (9, 8),
             (7, 7), (8, 7), (9, 7), (7, 6), (8, 6), (8, 5), (8, 4), (8, 3)}
    for (x, y) in flame:
        pixels[(x, y)] = EMBER_ORANGE if y > 7 else EMBER_YELLOW
    return pixels


def key_pixels():
    """A crimson key with a round bow (16x16)."""
    pixels = {}
    for y in range(2, 8):
        for x in range(2, 8):
            if 1.5 <= ((x - 4.5) ** 2 + (y - 4.5) ** 2) ** 0.5 <= 3.0:
                pixels[(x, y)] = CRIMSON_LIGHT
    for i in range(7, 14):
        pixels[(i, i)] = CRIMSON
    pixels[(11, 13)] = pixels[(12, 14)] = pixels[(13, 11)] = pixels[(14, 12)] = CRIMSON
    return pixels


def uniform_pixels(piece):
    """A simple crimson silhouette of a hood, robe, leggings, or boots, with ember trim (16x16)."""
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
                pixels[(x, y)] = CRIMSON
    bottom = max(y for (_, y) in pixels)
    for (x, y) in list(pixels):
        if y == bottom:
            pixels[(x, y)] = EMBER_ORANGE
    if piece == 'hood':
        for x in range(6, 10):
            for y in range(6, 10):
                pixels[(x, y)] = CRIMSON_DARK
    return pixels


def armor_layer_pixels():
    """An armor layer (64x32): crimson cloth everywhere the model reads, with darker seams."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            pixels[(x, y)] = CRIMSON_DARK if x % 8 == 0 or y % 8 == 0 else CRIMSON
    return pixels


def imp_pixels():
    """The ghast layout (64x32): a small ember spirit with a dark, glowing core."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            pixels[(x, y)] = EMBER_ORANGE if (x + y) % 7 else EMBER_YELLOW
    for x in range(20, 28):
        for y in range(20, 26):
            pixels[(x, y)] = CRIMSON_DARK
    return pixels


def hound_pixels():
    """The wolf layout (64x32): ash-gray fur cracked with ember lines."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            crack = (x + 2 * y) % 13 == 0 or (x - y) % 17 == 0
            pixels[(x, y)] = EMBER_ORANGE if crack else (STONE_DARK if (x // 4 + y // 4) % 2 else STONE)
    return pixels


def warden_pixels():
    """The zombie layout (64x64) as a burning robe: crimson cloth with ember seams."""
    pixels = {}
    for y in range(64):
        for x in range(64):
            seam = (x + y) % 7 == 0 or (x - y) % 11 == 0
            pixels[(x, y)] = EMBER_ORANGE if seam else CRIMSON_DARK
    for x in (9, 10, 13, 14):
        pixels[(x, 12)] = EMBER_YELLOW
    return pixels


def creature_loot(name):
    """0-1 embers, half the time (docs/world.md section 11, drops)."""
    return {
        'type': 'minecraft:entity',
        'pools': [{
            'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': 'magicboom:ember'}],
            'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.5}],
        }],
        'random_sequence': 'magicboom:entities/' + name,
    }


def elite_loot(name):
    """1-2 embers, always (docs/world.md section 11, drops)."""
    return {
        'type': 'minecraft:entity',
        'pools': [{
            'rolls': 1,
            'entries': [{
                'type': 'minecraft:item',
                'name': 'magicboom:ember',
                'functions': [{'function': 'minecraft:set_count',
                               'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}}],
            }],
        }],
        'random_sequence': 'magicboom:entities/' + name,
    }


def boss_loot(name):
    """Four embers, always."""
    return {
        'type': 'minecraft:entity',
        'pools': [{
            'rolls': 1,
            'entries': [{
                'type': 'minecraft:item',
                'name': 'magicboom:ember',
                'functions': [{'function': 'minecraft:set_count', 'count': 4}],
            }],
        }],
        'random_sequence': 'magicboom:entities/' + name,
    }


def pyraxis_pixels():
    """The blaze layout (64x32): crimson core and bright ember rods."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            pixels[(x, y)] = EMBER_YELLOW if (x + y) % 5 == 0 else (EMBER_ORANGE if y >= 16 else CRIMSON)
    for x in (9, 10, 13, 14):
        pixels[(x, 12)] = EMBER_YELLOW
    return pixels


def item_model(name, parent='minecraft:item/generated'):
    return {'parent': parent, 'textures': {'layer0': 'magicboom:item/' + name}}


def uniform_recipe(piece, leather):
    return {
        'type': 'minecraft:crafting_shapeless',
        'category': 'equipment',
        'ingredients': [
            {'item': 'minecraft:' + leather},
            {'item': 'minecraft:red_wool'},
            {'item': 'minecraft:red_wool'},
            {'item': 'minecraft:amethyst_shard'},
        ],
        'result': {'id': 'magicboom:uniform_ignis_' + piece, 'count': 1},
    }


def vent_pixels():
    """A cracked basalt vent glowing with lava (16x16)."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            border = x in (0, 15) or y in (0, 15)
            core = 5 <= x <= 10 and 5 <= y <= 10
            if core:
                pixels[(x, y)] = EMBER_YELLOW if (6 <= x <= 9 and 6 <= y <= 9) else EMBER_ORANGE
            elif border:
                pixels[(x, y)] = STONE_DARK
            else:
                pixels[(x, y)] = EMBER_ORANGE if (x == y or x + y == 15) and 2 <= x <= 13 else STONE
    return pixels


def files():
    """Every file this script writes, as (path, writer)."""
    item_texture = lambda name: os.path.join(ROOT, 'textures', 'item', name + '.png')
    model = lambda name: os.path.join(ROOT, 'models', 'item', name + '.json')
    out = [
        (item_texture('ember'), lambda path: png(path, (16, 16), ember_pixels())),
        (model('ember'), lambda path: write_json(path, item_model('ember'))),
        (item_texture('artifact_ignis'), lambda path: png(path, (16, 16), artifact_pixels())),
        (model('artifact_ignis'), lambda path: write_json(path, item_model('artifact_ignis'))),
        (item_texture('school_key_ignis'), lambda path: png(path, (16, 16), key_pixels())),
        (model('school_key_ignis'), lambda path: write_json(path, item_model('school_key_ignis'))),
        (os.path.join(ROOT, 'textures', 'models', 'armor', 'uniform_ignis_layer_1.png'),
         lambda path: png(path, (64, 32), armor_layer_pixels())),
        (os.path.join(ROOT, 'textures', 'models', 'armor', 'uniform_ignis_layer_2.png'),
         lambda path: png(path, (64, 32), armor_layer_pixels())),
        (os.path.join(ROOT, 'textures', 'entity', 'ember_imp.png'), lambda path: png(path, (64, 32), imp_pixels())),
        (os.path.join(ROOT, 'textures', 'entity', 'cinder_hound.png'), lambda path: png(path, (64, 32), hound_pixels())),
        (os.path.join(ROOT, 'textures', 'entity', 'flame_warden.png'), lambda path: png(path, (64, 64), warden_pixels())),
        (os.path.join(ROOT, 'textures', 'entity', 'pyraxis.png'), lambda path: png(path, (64, 32), pyraxis_pixels())),
        (os.path.join(ROOT, 'textures', 'entity', 'master_ignis.png'),
         lambda path: png(path, (64, 64), keeper_pixels(CRIMSON, EMBER_ORANGE))),
        (os.path.join(ROOT, 'textures', 'block', 'arena_vent.png'), lambda path: png(path, (16, 16), vent_pixels())),
        (os.path.join(ROOT, 'models', 'block', 'arena_vent.json'),
         lambda path: write_json(path, {'parent': 'minecraft:block/cube_all',
                                        'textures': {'all': 'magicboom:block/arena_vent'}})),
        (os.path.join(ROOT, 'blockstates', 'arena_vent.json'),
         lambda path: write_json(path, {'variants': {'': {'model': 'magicboom:block/arena_vent'}}})),
    ]
    for egg in ('ember_imp_spawn_egg', 'cinder_hound_spawn_egg', 'flame_warden_spawn_egg'):
        out.append((model(egg), lambda path: write_json(path, {'parent': 'minecraft:item/template_spawn_egg'})))
    for creature in ('ember_imp', 'cinder_hound'):
        out.append((os.path.join(DATA, 'loot_table', 'entities', creature + '.json'),
                    lambda path, c=creature: write_json(path, creature_loot(c))))
    out.append((os.path.join(DATA, 'loot_table', 'entities', 'flame_warden.json'),
                lambda path: write_json(path, elite_loot('flame_warden'))))
    out.append((os.path.join(DATA, 'loot_table', 'entities', 'pyraxis.json'),
                lambda path: write_json(path, boss_loot('pyraxis'))))
    for piece, leather in UNIFORM_PIECES:
        name = 'uniform_ignis_' + piece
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
