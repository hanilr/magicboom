"""Writes everything data-driven about the eight wand plants (plant/WandPlant.java): placeholder
textures, block and item models, blockstates, loot tables, recipes, tags, the tree features the
saplings grow, and the English names. Standard library only.

    python tools/plant_assets.py          write every file
    python tools/plant_assets.py --check  fail if any file differs from what this script writes
"""
import json
import os
import random
import struct
import sys
import zlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources')
ASSETS = os.path.join(ROOT, 'assets', 'magicboom')
DATA = os.path.join(ROOT, 'data', 'magicboom')
MC_DATA = os.path.join(ROOT, 'data', 'minecraft')
LANG = os.path.join(ASSETS, 'lang', 'en_us.json')

# name: (kind, bark, wood, leaves)
PLANTS = {
    'stevia': ('bush', (0x5E, 0x7A, 0x34), (0xB8, 0xC9, 0x8A), (0x7F, 0xBF, 0x4F)),
    'genista': ('bush', (0x6E, 0x5A, 0x2E), (0xC9, 0xB0, 0x7A), (0xC9, 0xB1, 0x3A)),
    'atriplex': ('bush', (0x8A, 0x80, 0x70), (0xC4, 0xBC, 0xA8), (0x9C, 0xB0, 0xA0)),
    'celtis': ('tree', (0x7A, 0x6E, 0x62), (0xB5, 0x9A, 0x74), (0x4F, 0x7A, 0x35)),
    'fraxinus': ('tree', (0x9C, 0x9A, 0x8A), (0xD6, 0xC8, 0xA4), (0x6E, 0x9A, 0x45)),
    'photinia': ('bush', (0x5A, 0x3A, 0x2A), (0xA8, 0x6A, 0x50), (0xB0, 0x40, 0x2F)),
    'echinacea': ('flower', (0x4F, 0x7A, 0x35), (0xC9, 0xA0, 0xB8), (0xC7, 0x6B, 0xA8)),
    'vitex': ('tree', (0x4A, 0x3A, 0x4F), (0x8E, 0x74, 0x96), (0x7B, 0x5A, 0x9C)),
}

# Tree shapes: trunk placer, foliage placer, minimum size.
STRAIGHT = lambda base, a, b: {'type': 'minecraft:straight_trunk_placer', 'base_height': base, 'height_rand_a': a, 'height_rand_b': b}
FORKING = lambda base, a, b: {'type': 'minecraft:forking_trunk_placer', 'base_height': base, 'height_rand_a': a, 'height_rand_b': b}
FANCY = lambda base, a, b: {'type': 'minecraft:fancy_trunk_placer', 'base_height': base, 'height_rand_a': a, 'height_rand_b': b}
FOLIAGE = lambda kind, radius, offset, height: {'type': 'minecraft:' + kind, 'radius': radius, 'offset': offset, 'height': height}
TWO_LAYERS = {'type': 'minecraft:two_layers_feature_size', 'limit': 1, 'lower_size': 0, 'upper_size': 1}
SHAPES = {
    'stevia': (STRAIGHT(1, 0, 0), FOLIAGE('bush_foliage_placer', 1, 0, 1), TWO_LAYERS),
    'genista': (STRAIGHT(1, 1, 0), FOLIAGE('bush_foliage_placer', 1, 0, 2), TWO_LAYERS),
    'atriplex': (STRAIGHT(1, 1, 0), FOLIAGE('bush_foliage_placer', 2, 0, 2), TWO_LAYERS),
    # Bent like an azalea, so it looks branchy; a forking trunk this short can leave its base.
    'photinia': ({'type': 'minecraft:bending_trunk_placer', 'base_height': 3, 'height_rand_a': 1, 'height_rand_b': 0,
                  'min_height_for_leaves': 2, 'bend_length': {'type': 'minecraft:uniform', 'min_inclusive': 1, 'max_inclusive': 2}},
                 {'type': 'minecraft:random_spread_foliage_placer', 'radius': 2, 'offset': 0, 'foliage_height': 2,
                  'leaf_placement_attempts': 40}, TWO_LAYERS),
    'celtis': (FANCY(8, 4, 0), FOLIAGE('fancy_foliage_placer', 2, 4, 4),
               {'type': 'minecraft:two_layers_feature_size', 'limit': 0, 'lower_size': 0, 'upper_size': 0, 'min_clipped_height': 4}),
    'fraxinus': (STRAIGHT(7, 2, 0), FOLIAGE('blob_foliage_placer', 2, 0, 3), TWO_LAYERS),
    'vitex': (FORKING(5, 2, 2), {'type': 'minecraft:acacia_foliage_placer', 'radius': 2, 'offset': 0}, TWO_LAYERS),
}


def title(name):
    return name[0].upper() + name[1:]


def shade(color, factor):
    return tuple(max(0, min(255, int(c * factor))) for c in color) + (255,)


def png(size, pixels):
    rows = b''
    for y in range(size):
        rows += b'\x00' + b''.join(bytes(pixels.get((x, y), (0, 0, 0, 0))) for x in range(size))

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xFFFFFFFF)

    data = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', size, size, 8, 6, 0, 0, 0))
    return data + chunk(b'IDAT', zlib.compress(rows, 9)) + chunk(b'IEND', b'')


# --- Textures (16x16, hard pixels, seeded so the files never change) ----------------------------

def log_side(bark):
    rng = random.Random('side' + str(bark))
    return {(x, y): shade(bark, 0.8 if x % 4 == 0 else (1.1 if rng.random() < 0.15 else 1.0)) for x in range(16) for y in range(16)}


def log_top(bark, wood):
    pixels = {}
    for x in range(16):
        for y in range(16):
            ring = max(abs(x - 7.5), abs(y - 7.5))
            if ring > 6.5:
                pixels[(x, y)] = shade(bark, 1.0)
            else:
                pixels[(x, y)] = shade(wood, 0.85 if int(ring) % 2 == 0 else 1.0)
    return pixels


def planks(wood):
    rng = random.Random('planks' + str(wood))
    pixels = {}
    for x in range(16):
        for y in range(16):
            edge = y % 4 == 3 or (x == (0 if (y // 4) % 2 == 0 else 8))
            pixels[(x, y)] = shade(wood, 0.7 if edge else (0.95 if rng.random() < 0.2 else 1.0))
    return pixels


def leaves(color):
    rng = random.Random('leaves' + str(color))
    pixels = {}
    for x in range(16):
        for y in range(16):
            roll = rng.random()
            if roll < 0.12:
                continue  # a hole, as in vanilla leaves
            pixels[(x, y)] = shade(color, 0.75 if roll < 0.35 else (1.15 if roll > 0.9 else 1.0))
    return pixels


def sapling(bark, color):
    pixels = {}
    for y in range(8, 16):
        pixels[(7, y)] = shade(bark, 1.0)
    for x in range(4, 12):
        for y in range(2, 9):
            if (x - 7.5) ** 2 + (y - 5) ** 2 <= 12:
                pixels[(x, y)] = shade(color, 0.85 if (x + y) % 3 == 0 else 1.0)
    return pixels


def flower(stem, petals):
    pixels = {}
    for y in range(7, 16):
        pixels[(7, y)] = shade(stem, 1.0)
    pixels[(6, 11)] = shade(stem, 1.0)
    pixels[(8, 13)] = shade(stem, 1.0)
    for x in range(3, 13):
        for y in range(1, 8):
            d = (x - 7.5) ** 2 + (y - 4) ** 2
            if d <= 2.5:
                pixels[(x, y)] = (0xA0, 0x52, 0x2D, 255)
            elif d <= 12:
                pixels[(x, y)] = shade(petals, 0.85 if (x + y) % 2 == 0 else 1.0)
    return pixels


def branch(bark, color):
    pixels = {}
    for i in range(11):
        pixels[(3 + i, 13 - i)] = shade(bark, 1.0)
        pixels[(3 + i, 14 - i)] = shade(bark, 0.75)
    for leaf in [(9, 4), (10, 4), (9, 3), (6, 9), (5, 9), (5, 8)]:
        pixels[leaf] = shade(color, 1.0)
    return pixels


# --- File builders ------------------------------------------------------------------------------

def item(name):
    return 'magicboom:' + name


def simple_drop(name):
    return {'type': 'minecraft:block', 'pools': [{
        'rolls': 1, 'bonus_rolls': 0,
        'entries': [{'type': 'minecraft:item', 'name': item(name)}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}


SHEARS_OR_SILK = {'condition': 'minecraft:any_of', 'terms': [
    {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}},
    {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
        {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}},
]}


def leaves_loot(name):
    """Like oak leaves: the block with shears or silk touch; otherwise a sapling now and then, and
    a branch one time in ten."""
    return {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': item(name + '_leaves'), 'conditions': [SHEARS_OR_SILK]},
            {'type': 'minecraft:item', 'name': item(name + '_sapling'), 'conditions': [
                {'condition': 'minecraft:survives_explosion'},
                {'condition': 'minecraft:table_bonus', 'enchantment': 'minecraft:fortune', 'chances': [0.05, 0.0625, 0.083333336, 0.1]}]},
        ]}]},
        {'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': item(name + '_branch'), 'conditions': [
            {'condition': 'minecraft:survives_explosion'},
            {'condition': 'minecraft:random_chance', 'chance': 0.1}]}],
         'conditions': [{'condition': 'minecraft:inverted', 'term': SHEARS_OR_SILK}]},
    ]}


def flower_loot(name):
    """The flower itself with shears or silk touch; otherwise one branch instead of the flower, so
    placing and breaking a flower cannot make branches without end."""
    return {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': item(name), 'conditions': [SHEARS_OR_SILK]},
            {'type': 'minecraft:item', 'name': item(name + '_branch')},
        ]}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]},
    ]}


def state(name, properties=None):
    value = {'Name': item(name)}
    if properties:
        value['Properties'] = properties
    return {'type': 'minecraft:simple_state_provider', 'state': value}


def tree_feature(name):
    trunk, foliage, size = SHAPES[name]
    return {'type': 'minecraft:tree', 'config': {
        'ignore_vines': True, 'force_dirt': False,
        'dirt_provider': {'type': 'minecraft:simple_state_provider', 'state': {'Name': 'minecraft:dirt'}},
        'trunk_provider': state(name + '_log', {'axis': 'y'}),
        'trunk_placer': trunk,
        'foliage_provider': state(name + '_leaves', {'distance': '7', 'persistent': 'false', 'waterlogged': 'false'}),
        'foliage_placer': foliage,
        'minimum_size': size,
        'decorators': [],
    }}


def files():
    """Every (path, bytes) this script writes, plus the language entries."""
    out = {}
    lang = {}
    tags = {'logs': [], 'planks': [], 'leaves': [], 'saplings': [], 'small_flowers': [], 'axe': [], 'hoe': []}

    def put_json(path, value):
        out[path] = (json.dumps(value, indent=2) + '\n').encode('utf-8')

    def texture(kind, name, pixels):
        out[os.path.join(ASSETS, 'textures', kind, name + '.png')] = png(16, pixels)

    for name, (kind, bark, wood, color) in PLANTS.items():
        t = title(name)
        # Branch and planks: every plant.
        texture('item', name + '_branch', branch(bark, color))
        put_json(os.path.join(ASSETS, 'models', 'item', name + '_branch.json'),
                 {'parent': 'minecraft:item/handheld', 'textures': {'layer0': 'magicboom:item/' + name + '_branch'}})
        lang['item.magicboom.' + name + '_branch'] = t + ' Branch'
        texture('block', name + '_planks', planks(wood))
        put_json(os.path.join(ASSETS, 'models', 'block', name + '_planks.json'),
                 {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'magicboom:block/' + name + '_planks'}})
        put_json(os.path.join(ASSETS, 'blockstates', name + '_planks.json'), {'variants': {'': {'model': 'magicboom:block/' + name + '_planks'}}})
        put_json(os.path.join(ASSETS, 'models', 'item', name + '_planks.json'), {'parent': 'magicboom:block/' + name + '_planks'})
        put_json(os.path.join(DATA, 'loot_table', 'blocks', name + '_planks.json'), simple_drop(name + '_planks'))
        lang['block.magicboom.' + name + '_planks'] = t + ' Planks'
        tags['planks'].append(item(name + '_planks'))
        tags['axe'].append(item(name + '_planks'))

        if kind == 'flower':
            texture('block', name, flower(bark, color))
            put_json(os.path.join(ASSETS, 'models', 'block', name + '.json'),
                     {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': 'magicboom:block/' + name}})
            put_json(os.path.join(ASSETS, 'blockstates', name + '.json'), {'variants': {'': {'model': 'magicboom:block/' + name}}})
            put_json(os.path.join(ASSETS, 'models', 'item', name + '.json'),
                     {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'magicboom:block/' + name}})
            put_json(os.path.join(DATA, 'loot_table', 'blocks', name + '.json'), flower_loot(name))
            lang['block.magicboom.' + name] = t
            tags['small_flowers'].append(item(name))
            # Four branches make two planks: the flower has no log.
            put_json(os.path.join(DATA, 'recipe', name + '_planks.json'), {
                'type': 'minecraft:crafting_shaped', 'category': 'building', 'group': 'planks',
                'pattern': ['BB', 'BB'], 'key': {'B': {'item': item(name + '_branch')}},
                'result': {'id': item(name + '_planks'), 'count': 2}})
            continue

        # Log, leaves, sapling: trees and bushes.
        texture('block', name + '_log', log_side(bark))
        texture('block', name + '_log_top', log_top(bark, wood))
        texture('block', name + '_leaves', leaves(color))
        texture('block', name + '_sapling', sapling(bark, color))
        put_json(os.path.join(ASSETS, 'models', 'block', name + '_log.json'), {'parent': 'minecraft:block/cube_column', 'textures': {
            'end': 'magicboom:block/' + name + '_log_top', 'side': 'magicboom:block/' + name + '_log'}})
        put_json(os.path.join(ASSETS, 'models', 'block', name + '_log_horizontal.json'), {'parent': 'minecraft:block/cube_column_horizontal', 'textures': {
            'end': 'magicboom:block/' + name + '_log_top', 'side': 'magicboom:block/' + name + '_log'}})
        put_json(os.path.join(ASSETS, 'blockstates', name + '_log.json'), {'variants': {
            'axis=x': {'model': 'magicboom:block/' + name + '_log_horizontal', 'x': 90, 'y': 90},
            'axis=y': {'model': 'magicboom:block/' + name + '_log'},
            'axis=z': {'model': 'magicboom:block/' + name + '_log_horizontal', 'x': 90}}})
        put_json(os.path.join(ASSETS, 'models', 'item', name + '_log.json'), {'parent': 'magicboom:block/' + name + '_log'})
        put_json(os.path.join(ASSETS, 'models', 'block', name + '_leaves.json'), {'parent': 'minecraft:block/cube_all',
            'render_type': 'minecraft:cutout_mipped', 'textures': {'all': 'magicboom:block/' + name + '_leaves'}})
        put_json(os.path.join(ASSETS, 'blockstates', name + '_leaves.json'), {'variants': {'': {'model': 'magicboom:block/' + name + '_leaves'}}})
        put_json(os.path.join(ASSETS, 'models', 'item', name + '_leaves.json'), {'parent': 'magicboom:block/' + name + '_leaves'})
        put_json(os.path.join(ASSETS, 'models', 'block', name + '_sapling.json'), {'parent': 'minecraft:block/cross',
            'render_type': 'minecraft:cutout', 'textures': {'cross': 'magicboom:block/' + name + '_sapling'}})
        put_json(os.path.join(ASSETS, 'blockstates', name + '_sapling.json'), {'variants': {
            'stage=0': {'model': 'magicboom:block/' + name + '_sapling'}, 'stage=1': {'model': 'magicboom:block/' + name + '_sapling'}}})
        put_json(os.path.join(ASSETS, 'models', 'item', name + '_sapling.json'),
                 {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'magicboom:block/' + name + '_sapling'}})
        put_json(os.path.join(DATA, 'loot_table', 'blocks', name + '_log.json'), simple_drop(name + '_log'))
        put_json(os.path.join(DATA, 'loot_table', 'blocks', name + '_sapling.json'), simple_drop(name + '_sapling'))
        put_json(os.path.join(DATA, 'loot_table', 'blocks', name + '_leaves.json'), leaves_loot(name))
        put_json(os.path.join(DATA, 'worldgen', 'configured_feature', name + '.json'), tree_feature(name))
        put_json(os.path.join(DATA, 'recipe', name + '_planks.json'), {
            'type': 'minecraft:crafting_shapeless', 'category': 'building', 'group': 'planks',
            'ingredients': [{'item': item(name + '_log')}], 'result': {'id': item(name + '_planks'), 'count': 4}})
        put_json(os.path.join(DATA, 'recipe', name + '_branch.json'), {
            'type': 'minecraft:crafting_shaped', 'category': 'misc',
            'pattern': ['L', 'L'], 'key': {'L': {'item': item(name + '_log')}},
            'result': {'id': item(name + '_branch'), 'count': 4}})
        lang['block.magicboom.' + name + '_log'] = t + ' Log'
        lang['block.magicboom.' + name + '_leaves'] = t + ' Leaves'
        lang['block.magicboom.' + name + '_sapling'] = t + ' Sapling'
        tags['logs'].append(item(name + '_log'))
        tags['leaves'].append(item(name + '_leaves'))
        tags['saplings'].append(item(name + '_sapling'))
        tags['axe'].append(item(name + '_log'))
        tags['hoe'].append(item(name + '_leaves'))

    # The ground's woods (tools/dread_assets.py) are logs and leaves too.
    for wood in ('blackwood', 'bloodwood', 'ghostwood'):
        tags['logs'].append(item(wood + '_log'))
        tags['leaves'].append(item(wood + '_leaves'))
        tags['axe'].append(item(wood + '_log'))
        tags['hoe'].append(item(wood + '_leaves'))
        tags['axe'].append(item(wood + '_planks'))
        tags['dread_planks'] = tags.get('dread_planks', []) + [item(wood + '_planks')]
        tags['saplings'].append(item(wood + '_sapling'))
    def tag(path, values):
        put_json(path, {'replace': False, 'values': values})

    for kind in ('block', 'item'):
        base = os.path.join(MC_DATA, 'tags', kind)
        tag(os.path.join(base, 'logs_that_burn.json'), tags['logs'])
        tag(os.path.join(base, 'planks.json'), tags['planks'] + tags['dread_planks'])
        tag(os.path.join(base, 'leaves.json'), tags['leaves'])
        tag(os.path.join(base, 'saplings.json'), tags['saplings'])
        tag(os.path.join(base, 'small_flowers.json'), tags['small_flowers'])
    tag(os.path.join(MC_DATA, 'tags', 'block', 'mineable', 'hoe.json'), tags['hoe'])
    tag(os.path.join(DATA, 'tags', 'item', 'wand_planks.json'), tags['planks'])
    # The axe tag also lists the wand tables, which this script does not own.
    tag(os.path.join(MC_DATA, 'tags', 'block', 'mineable', 'axe.json'),
        ['magicboom:wand_crafting_table', 'magicboom:wand_repair_table'] + tags['axe'])
    return out, lang


def main():
    out, lang = files()
    existing = json.load(open(LANG, encoding='utf-8'))
    if '--check' in sys.argv:
        stale = [path for path, data in out.items() if not os.path.exists(path) or open(path, 'rb').read() != data]
        stale += ['lang: ' + key for key, value in lang.items() if existing.get(key) != value]
        for path in stale:
            print('out of date: ' + os.path.relpath(path) if not path.startswith('lang') else path)
        sys.exit(1 if stale else 0)
    for path, data in out.items():
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'wb') as f:
            f.write(data)
    existing.update(lang)
    with open(LANG, 'w', encoding='utf-8', newline='\n') as f:
        f.write(json.dumps(existing, indent=2, ensure_ascii=False) + '\n')
    print('wrote %d files and %d names' % (len(out), len(lang)))


if __name__ == '__main__':
    main()
