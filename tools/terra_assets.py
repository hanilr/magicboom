"""Writes the placeholder art and data for the Terra school (docs/roadmap.md section 3, M8): the
living root, the artifact and school key, the green uniform (item icons, armor layers, models, and
recipes), the creatures (skins, spawn egg models, and loot tables), the Force Wall and Quicksand
blocks, and the Master of Roots' robe. Standard library only; the PNG writer is shared with
tools/world_assets.py.
    python tools/terra_assets.py          write every file
    python tools/terra_assets.py --check  fail if any file is missing
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from world_assets import ROOT, keeper_pixels, png, write_json  # noqa: E402

DATA = os.path.join(ROOT, '..', '..', 'data', 'magicboom')

GREEN = (0x2E, 0x7D, 0x32, 255)
GREEN_DARK = (0x1B, 0x4D, 0x1F, 255)
GREEN_LIGHT = (0x81, 0xC7, 0x84, 255)
BARK = (0x6D, 0x4C, 0x2B, 255)
BARK_DARK = (0x4A, 0x32, 0x1B, 255)
SAND = (0xD8, 0xC2, 0x7A, 255)
SAND_DARK = (0xB0, 0x9A, 0x58, 255)
STONE = (0x7A, 0x7E, 0x72, 255)
STONE_DARK = (0x4E, 0x52, 0x48, 255)
MOSS = (0x5C, 0x8F, 0x3A, 255)
GOLD = (0xF2, 0xC3, 0x00, 255)

UNIFORM_PIECES = [('hood', 'leather_helmet'), ('robe', 'leather_chestplate'),
                  ('leggings', 'leather_leggings'), ('boots', 'leather_boots')]


def root_pixels():
    """A twisting living root: a bark curl with a green sprout (16x16)."""
    pixels = {}
    for i in range(3, 13):
        x = 3 + i - (1 if i % 3 == 0 else 0)
        for dx in (0, 1):
            pixels[(x + dx, 15 - i)] = BARK if dx == 0 else BARK_DARK
    for (x, y) in ((11, 3), (12, 2), (12, 3), (13, 2), (10, 4)):
        pixels[(x, y)] = GREEN_LIGHT if (x + y) % 2 else GREEN
    pixels[(5, 12)] = pixels[(4, 13)] = GREEN
    return pixels


def artifact_pixels():
    """A green leaf in a golden ring (16x16)."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 5.5 <= d <= 7.0:
                pixels[(x, y)] = GOLD
            elif d < 5.5:
                pixels[(x, y)] = GREEN_DARK
    leaf = {(7, 11), (8, 11), (7, 10), (8, 10), (6, 9), (7, 9), (8, 9), (9, 9), (6, 8), (7, 8), (8, 8), (9, 8),
            (6, 7), (7, 7), (8, 7), (9, 7), (7, 6), (8, 6), (7, 5), (8, 5), (8, 4)}
    for (x, y) in leaf:
        pixels[(x, y)] = GREEN_LIGHT if x in (7, 8) else GREEN
    return pixels


def key_pixels():
    """A green key with a round bow (16x16)."""
    pixels = {}
    for y in range(2, 8):
        for x in range(2, 8):
            if 1.5 <= ((x - 4.5) ** 2 + (y - 4.5) ** 2) ** 0.5 <= 3.0:
                pixels[(x, y)] = GREEN_LIGHT
    for i in range(7, 14):
        pixels[(i, i)] = GREEN
    pixels[(11, 13)] = pixels[(12, 14)] = pixels[(13, 11)] = pixels[(14, 12)] = GREEN
    return pixels


def uniform_pixels(piece):
    """A simple green silhouette of a hood, robe, leggings, or boots, with bark trim (16x16)."""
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
                pixels[(x, y)] = GREEN
    bottom = max(y for (_, y) in pixels)
    for (x, y) in list(pixels):
        if y == bottom:
            pixels[(x, y)] = BARK
    if piece == 'hood':
        for x in range(6, 10):
            for y in range(6, 10):
                pixels[(x, y)] = GREEN_DARK
    return pixels


def armor_layer_pixels():
    """An armor layer (64x32): green cloth everywhere the model reads, with darker seams."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            pixels[(x, y)] = GREEN_DARK if x % 8 == 0 or y % 8 == 0 else GREEN
    return pixels


def crawler_pixels():
    """The spider layout (64x32): bark and moss with pale root lines."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            root = (x + 2 * y) % 11 == 0 or (x - y) % 13 == 0
            pixels[(x, y)] = GREEN_LIGHT if root else (BARK_DARK if (x // 4 + y // 4) % 2 else BARK)
    return pixels


def beast_pixels():
    """The pig layout (64x32): dark bark hide with thorn flecks."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            thorn = (x * 3 + y * 5) % 17 == 0
            pixels[(x, y)] = SAND if thorn else (GREEN_DARK if (x // 4 + y // 4) % 2 else BARK_DARK)
    return pixels


def sentinel_pixels():
    """The zombie layout (64x64) as carved stone: gray blocks with moss seams."""
    pixels = {}
    for y in range(64):
        for x in range(64):
            seam = (x + y) % 9 == 0 or (x - y) % 13 == 0
            pixels[(x, y)] = MOSS if seam else (STONE if (x // 4 + y // 4) % 2 else STONE_DARK)
    for x in (9, 10, 13, 14):
        pixels[(x, 12)] = GREEN_LIGHT
    return pixels


def terramach_pixels():
    """The zombie layout (64x64) as a titan: dark stone, heavy moss, glowing green eyes."""
    pixels = {}
    for y in range(64):
        for x in range(64):
            moss = (x * 7 + y * 3) % 19 < 3
            pixels[(x, y)] = MOSS if moss else (STONE_DARK if (x // 8 + y // 8) % 2 else STONE)
    for x in (9, 10, 13, 14):
        pixels[(x, 12)] = GREEN_LIGHT
    return pixels


def creature_loot(name):
    """0-1 living roots, half the time (docs/world.md section 11, drops)."""
    return {
        'type': 'minecraft:entity',
        'pools': [{
            'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': 'magicboom:living_root'}],
            'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.5}],
        }],
        'random_sequence': 'magicboom:entities/' + name,
    }


def elite_loot(name):
    """1-2 living roots, always (docs/world.md section 11, drops)."""
    return {
        'type': 'minecraft:entity',
        'pools': [{
            'rolls': 1,
            'entries': [{
                'type': 'minecraft:item',
                'name': 'magicboom:living_root',
                'functions': [{'function': 'minecraft:set_count',
                               'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}}],
            }],
        }],
        'random_sequence': 'magicboom:entities/' + name,
    }


def boss_loot(name):
    """Four living roots, always."""
    return {
        'type': 'minecraft:entity',
        'pools': [{
            'rolls': 1,
            'entries': [{
                'type': 'minecraft:item',
                'name': 'magicboom:living_root',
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
            {'item': 'minecraft:green_wool'},
            {'item': 'minecraft:green_wool'},
            {'item': 'minecraft:amethyst_shard'},
        ],
        'result': {'id': 'magicboom:uniform_terra_' + piece, 'count': 1},
    }


def wall_pixels():
    """A pale green force block with a rune frame (16x16)."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            border = x in (0, 15) or y in (0, 15)
            rune = 5 <= x <= 10 and 5 <= y <= 10 and (x in (5, 10) or y in (5, 10))
            pixels[(x, y)] = GREEN_LIGHT if border or rune else (0xA5, 0xD6, 0xA7, 255)
    return pixels


def quicksand_pixels():
    """Swirled sand with dark ripples (16x16)."""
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
        (item_texture('living_root'), lambda path: png(path, (16, 16), root_pixels())),
        (model('living_root'), lambda path: write_json(path, item_model('living_root'))),
        (item_texture('artifact_terra'), lambda path: png(path, (16, 16), artifact_pixels())),
        (model('artifact_terra'), lambda path: write_json(path, item_model('artifact_terra'))),
        (item_texture('school_key_terra'), lambda path: png(path, (16, 16), key_pixels())),
        (model('school_key_terra'), lambda path: write_json(path, item_model('school_key_terra'))),
        (os.path.join(ROOT, 'textures', 'models', 'armor', 'uniform_terra_layer_1.png'),
         lambda path: png(path, (64, 32), armor_layer_pixels())),
        (os.path.join(ROOT, 'textures', 'models', 'armor', 'uniform_terra_layer_2.png'),
         lambda path: png(path, (64, 32), armor_layer_pixels())),
        (entity('root_crawler'), lambda path: png(path, (64, 32), crawler_pixels())),
        (entity('thorn_beast'), lambda path: png(path, (64, 32), beast_pixels())),
        (entity('stone_sentinel'), lambda path: png(path, (64, 64), sentinel_pixels())),
        (entity('terramach'), lambda path: png(path, (64, 64), terramach_pixels())),
        (entity('master_terra'), lambda path: png(path, (64, 64), keeper_pixels(GREEN, BARK))),
    ]
    for block, pixels in (('force_wall', wall_pixels), ('arena_quicksand', quicksand_pixels)):
        out.append((os.path.join(ROOT, 'textures', 'block', block + '.png'),
                    lambda path, f=pixels: png(path, (16, 16), f())))
        out.append((os.path.join(ROOT, 'models', 'block', block + '.json'),
                    lambda path, b=block: write_json(path, {'parent': 'minecraft:block/cube_all',
                                                            'textures': {'all': 'magicboom:block/' + b}})))
        out.append((os.path.join(ROOT, 'blockstates', block + '.json'),
                    lambda path, b=block: write_json(path, {'variants': {'': {'model': 'magicboom:block/' + b}}})))
    for egg in ('root_crawler_spawn_egg', 'thorn_beast_spawn_egg', 'stone_sentinel_spawn_egg'):
        out.append((model(egg), lambda path: write_json(path, {'parent': 'minecraft:item/template_spawn_egg'})))
    for creature in ('root_crawler', 'thorn_beast'):
        out.append((os.path.join(DATA, 'loot_table', 'entities', creature + '.json'),
                    lambda path, c=creature: write_json(path, creature_loot(c))))
    out.append((os.path.join(DATA, 'loot_table', 'entities', 'stone_sentinel.json'),
                lambda path: write_json(path, elite_loot('stone_sentinel'))))
    out.append((os.path.join(DATA, 'loot_table', 'entities', 'terramach.json'),
                lambda path: write_json(path, boss_loot('terramach'))))
    for piece, leather in UNIFORM_PIECES:
        name = 'uniform_terra_' + piece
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
