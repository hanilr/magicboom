"""Writes the placeholder art and data for the Arcanum spells and school (docs/roadmap.md section 3):
the icons of the Marked, Confused, and Mirror Ward effects (M7a); the rune fragment, the Arcanum
uniform (item icons, armor layers, models, recipes), the Rune Construct, Mirror Wisp, and Master of
Threads skins, the quest board block, and the creatures' loot tables (M7b); the Arcanum artifact and
school key, the arena altar, rift pad, and school vault blocks, and the Thread Weaver and Aetheron
skins and loot tables (M7c). Standard library only;
the PNG writer is shared with tools/world_assets.py.

    python tools/arcanum_assets.py          write every file
    python tools/arcanum_assets.py --check  fail if any file is missing
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from world_assets import ROOT, png, keeper_pixels, write_json  # noqa: E402

DATA = os.path.join(ROOT, '..', '..', 'data', 'magicboom')

ARCANUM = (0x7B, 0x3F, 0xA0, 255)
ARCANUM_DARK = (0x4A, 0x22, 0x63, 255)
ARCANUM_LIGHT = (0xC9, 0x9C, 0xE8, 255)
PALE = (0xE8, 0xE0, 0xF4, 255)
STONE = (0x3A, 0x30, 0x48, 255)
STONE_DARK = (0x26, 0x1F, 0x30, 255)
GOLD = (0xF2, 0xC3, 0x00, 255)

UNIFORM_PIECES = [('hood', 'leather_helmet'), ('robe', 'leather_chestplate'),
                  ('leggings', 'leather_leggings'), ('boots', 'leather_boots')]


def marked_pixels():
    """A violet target ring with a bright center (18x18)."""
    pixels = {}
    for y in range(18):
        for x in range(18):
            d = ((x - 8.5) ** 2 + (y - 8.5) ** 2) ** 0.5
            if 6.0 <= d < 7.5:
                pixels[(x, y)] = ARCANUM
            elif 3.0 <= d < 4.0:
                pixels[(x, y)] = ARCANUM_LIGHT
            elif d < 1.5:
                pixels[(x, y)] = PALE
    return pixels


def confused_pixels():
    """Two arrows pointing at each other, one above the other (18x18)."""
    pixels = {}
    for x in range(3, 15):
        pixels[(x, 5)] = ARCANUM_LIGHT
        pixels[(x, 12)] = ARCANUM
    for i in range(3):
        pixels[(14 - i, 5 - i)] = ARCANUM_LIGHT
        pixels[(14 - i, 5 + i)] = ARCANUM_LIGHT
        pixels[(3 + i, 12 - i)] = ARCANUM
        pixels[(3 + i, 12 + i)] = ARCANUM
    return pixels


def mirror_ward_pixels():
    """A pale diamond pane with a violet frame (18x18)."""
    pixels = {}
    for y in range(18):
        for x in range(18):
            d = abs(x - 8.5) + abs(y - 8.5)
            if 7.0 <= d < 8.0:
                pixels[(x, y)] = ARCANUM
            elif d < 7.0:
                pixels[(x, y)] = PALE if (x + y) % 5 else ARCANUM_LIGHT
    return pixels


def rune_fragment_pixels():
    """A dark violet shard with a glowing rune line (16x16)."""
    pixels = {}
    for y in range(3, 14):
        half = min(y - 2, 14 - y, 4)
        for x in range(8 - half, 8 + half + 1):
            pixels[(x, y)] = ARCANUM_DARK if x in (8 - half, 8 + half) else ARCANUM
    for y in range(5, 12):
        pixels[(8, y)] = ARCANUM_LIGHT
    pixels[(7, 6)] = pixels[(9, 9)] = ARCANUM_LIGHT
    return pixels


def uniform_pixels(piece):
    """A simple purple silhouette of a hood, robe, leggings, or boots, with gold trim (16x16)."""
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
                pixels[(x, y)] = ARCANUM
    bottom = max(y for (_, y) in pixels)
    for (x, y) in list(pixels):
        if y == bottom:
            pixels[(x, y)] = GOLD
    if piece == 'hood':
        for x in range(6, 10):
            for y in range(6, 10):
                pixels[(x, y)] = ARCANUM_DARK
    return pixels


def armor_layer_pixels():
    """An armor layer (64x32): purple cloth everywhere the model reads, with darker seams."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            pixels[(x, y)] = ARCANUM_DARK if x % 8 == 0 or y % 8 == 0 else ARCANUM
    return pixels


def construct_pixels():
    """The zombie layout (64x64): dark rune stone with glowing seams and two violet eyes."""
    pixels = {}
    for y in range(64):
        for x in range(64):
            seam = (x + 2 * y) % 11 == 0
            pixels[(x, y)] = ARCANUM_LIGHT if seam else (STONE_DARK if (x // 4 + y // 4) % 2 else STONE)
    for x in (9, 10, 13, 14):
        pixels[(x, 12)] = ARCANUM_LIGHT
    return pixels


def wisp_pixels():
    """The ghast layout (64x32): a pale lavender spirit with a violet core."""
    pixels = {}
    for y in range(32):
        for x in range(64):
            pixels[(x, y)] = PALE if (x + y) % 6 else ARCANUM_LIGHT
    for x in range(20, 28):
        for y in range(20, 26):
            pixels[(x, y)] = ARCANUM
    return pixels


def quest_board_pixels(side):
    """A dark oak board with pinned purple notes (16x16)."""
    pixels = {}
    wood = (0x4B, 0x33, 0x1F, 255)
    wood_dark = (0x33, 0x22, 0x14, 255)
    for y in range(16):
        for x in range(16):
            pixels[(x, y)] = wood_dark if x in (0, 15) or y in (0, 15) or y % 5 == 0 else wood
    if side:
        for x0, y0 in [(2, 2), (9, 3), (4, 9)]:
            for y in range(y0, y0 + 5):
                for x in range(x0, x0 + 5):
                    pixels[(x, y)] = PALE
            pixels[(x0 + 2, y0)] = ARCANUM
    return pixels


def item_model(name, parent='minecraft:item/generated'):
    return {'parent': parent, 'textures': {'layer0': 'magicboom:item/' + name}}


def uniform_recipe(piece, leather):
    return {
        'type': 'minecraft:crafting_shapeless',
        'category': 'equipment',
        'ingredients': [
            {'item': 'minecraft:' + leather},
            {'item': 'minecraft:purple_wool'},
            {'item': 'minecraft:purple_wool'},
            {'item': 'minecraft:amethyst_shard'},
        ],
        'result': {'id': 'magicboom:uniform_arcanum_' + piece, 'count': 1},
    }


def creature_loot(name):
    """0-1 rune fragments, half the time (docs/world.md section 11, drops)."""
    return {
        'type': 'minecraft:entity',
        'pools': [{
            'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': 'magicboom:rune_fragment'}],
            'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.5}],
        }],
        'random_sequence': 'magicboom:entities/' + name,
    }


def artifact_pixels():
    """A violet eye in a golden ring (16x16)."""
    pixels = {}
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 5.5 <= d <= 7.0:
                pixels[(x, y)] = GOLD
            elif d < 5.5:
                pixels[(x, y)] = ARCANUM_LIGHT if d < 2.0 else (ARCANUM if d < 4.0 else ARCANUM_DARK)
    return pixels


def key_pixels():
    """A violet key with a round bow (16x16)."""
    pixels = {}
    for y in range(2, 8):
        for x in range(2, 8):
            if 1.5 <= ((x - 4.5) ** 2 + (y - 4.5) ** 2) ** 0.5 <= 3.0:
                pixels[(x, y)] = ARCANUM_LIGHT
    for i in range(7, 14):
        pixels[(i, i)] = ARCANUM
    pixels[(11, 13)] = pixels[(12, 14)] = pixels[(13, 11)] = pixels[(14, 12)] = ARCANUM
    return pixels


def block_pixels(base, accent, pattern):
    """A 16x16 block face: the base color with an accent drawn where pattern(x, y) is true."""
    return {(x, y): accent if pattern(x, y) else base for y in range(16) for x in range(16)}


def robe_pixels(light):
    """The zombie layout (64x64) as a robed figure: violet cloth with pale rune threads."""
    pixels = {}
    for y in range(64):
        for x in range(64):
            thread = (x + y) % 7 == 0 or (x - y) % 9 == 0
            pixels[(x, y)] = (ARCANUM_LIGHT if light else PALE) if thread else (ARCANUM if light else ARCANUM_DARK)
    for x in (9, 10, 13, 14):
        pixels[(x, 12)] = GOLD
    return pixels


def fragments_loot(name, low, high):
    """A fixed or ranged number of rune fragments (docs/world.md section 11, drops)."""
    count = low if low == high else {'type': 'minecraft:uniform', 'min': low, 'max': high}
    return {
        'type': 'minecraft:entity',
        'pools': [{
            'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': 'magicboom:rune_fragment',
                         'functions': [{'function': 'minecraft:set_count', 'count': count}]}],
        }],
        'random_sequence': 'magicboom:entities/' + name,
    }


def files():
    """Every file this script writes, as (path, writer)."""
    icon = lambda name: os.path.join(ROOT, 'textures', 'mob_effect', name + '.png')
    item_texture = lambda name: os.path.join(ROOT, 'textures', 'item', name + '.png')
    model = lambda name: os.path.join(ROOT, 'models', 'item', name + '.json')
    out = [
        (icon('marked'), lambda path: png(path, (18, 18), marked_pixels())),
        (icon('confused'), lambda path: png(path, (18, 18), confused_pixels())),
        (icon('mirror_ward'), lambda path: png(path, (18, 18), mirror_ward_pixels())),
        (item_texture('rune_fragment'), lambda path: png(path, (16, 16), rune_fragment_pixels())),
        (model('rune_fragment'), lambda path: write_json(path, item_model('rune_fragment'))),
        (os.path.join(ROOT, 'textures', 'models', 'armor', 'uniform_arcanum_layer_1.png'),
         lambda path: png(path, (64, 32), armor_layer_pixels())),
        (os.path.join(ROOT, 'textures', 'models', 'armor', 'uniform_arcanum_layer_2.png'),
         lambda path: png(path, (64, 32), armor_layer_pixels())),
        (os.path.join(ROOT, 'textures', 'entity', 'rune_construct.png'), lambda path: png(path, (64, 64), construct_pixels())),
        (os.path.join(ROOT, 'textures', 'entity', 'mirror_wisp.png'), lambda path: png(path, (64, 32), wisp_pixels())),
        (os.path.join(ROOT, 'textures', 'entity', 'master_arcanum.png'),
         lambda path: png(path, (64, 64), keeper_pixels(ARCANUM, GOLD))),
        (os.path.join(ROOT, 'textures', 'block', 'quest_board_front.png'), lambda path: png(path, (16, 16), quest_board_pixels(True))),
        (os.path.join(ROOT, 'textures', 'block', 'quest_board_side.png'), lambda path: png(path, (16, 16), quest_board_pixels(False))),
        (os.path.join(ROOT, 'models', 'block', 'quest_board.json'),
         lambda path: write_json(path, {'parent': 'minecraft:block/orientable', 'textures': {
             'front': 'magicboom:block/quest_board_front', 'side': 'magicboom:block/quest_board_side',
             'top': 'magicboom:block/quest_board_side'}})),
        (os.path.join(ROOT, 'blockstates', 'quest_board.json'),
         lambda path: write_json(path, {'variants': {
             'facing=north': {'model': 'magicboom:block/quest_board'},
             'facing=east': {'model': 'magicboom:block/quest_board', 'y': 90},
             'facing=south': {'model': 'magicboom:block/quest_board', 'y': 180},
             'facing=west': {'model': 'magicboom:block/quest_board', 'y': 270},
         }})),
        (model('quest_board'), lambda path: write_json(path, {'parent': 'magicboom:block/quest_board'})),
        (os.path.join(DATA, 'loot_table', 'blocks', 'quest_board.json'),
         lambda path: write_json(path, {'type': 'minecraft:block', 'pools': [{
             'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'magicboom:quest_board'}],
             'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
             'random_sequence': 'magicboom:blocks/quest_board'})),
    ]
    # M7c: the artifact and key, the arena and vault blocks, and the elite and boss.
    for name, pixels in (('artifact_arcanum', artifact_pixels), ('school_key_arcanum', key_pixels)):
        out.append((item_texture(name), lambda path, f=pixels: png(path, (16, 16), f())))
        out.append((model(name), lambda path, n=name: write_json(path, item_model(n))))
    blocks = {
        'arena_altar': block_pixels(STONE_DARK, ARCANUM_LIGHT, lambda x, y: x in (3, 12) or y in (3, 12)),
        'arena_rift': block_pixels(ARCANUM_DARK, PALE, lambda x, y: (x - y) % 5 == 0 or (x + y) % 5 == 0),
        'school_vault': block_pixels(STONE, GOLD, lambda x, y: x in (0, 15) or y in (0, 15) or (6 <= x <= 9 and 6 <= y <= 9)),
    }
    for name, pixels in blocks.items():
        out.append((os.path.join(ROOT, 'textures', 'block', name + '.png'), lambda path, p=pixels: png(path, (16, 16), p)))
        out.append((os.path.join(ROOT, 'models', 'block', name + '.json'),
                    lambda path, n=name: write_json(path, {'parent': 'minecraft:block/cube_all',
                                                           'textures': {'all': 'magicboom:block/' + n}})))
        out.append((os.path.join(ROOT, 'blockstates', name + '.json'),
                    lambda path, n=name: write_json(path, {'variants': {'': {'model': 'magicboom:block/' + n}}})))
    out.append((os.path.join(ROOT, 'textures', 'entity', 'thread_weaver.png'), lambda path: png(path, (64, 64), robe_pixels(False))))
    out.append((os.path.join(ROOT, 'textures', 'entity', 'aetheron.png'), lambda path: png(path, (64, 64), robe_pixels(True))))
    out.append((os.path.join(DATA, 'loot_table', 'entities', 'thread_weaver.json'),
                lambda path: write_json(path, fragments_loot('thread_weaver', 1, 2))))
    out.append((os.path.join(DATA, 'loot_table', 'entities', 'aetheron.json'),
                lambda path: write_json(path, fragments_loot('aetheron', 4, 4))))
    for egg in ('thread_weaver_spawn_egg', 'aetheron_spawn_egg'):
        out.append((model(egg), lambda path: write_json(path, {'parent': 'minecraft:item/template_spawn_egg'})))
    for creature in ('rune_construct', 'mirror_wisp'):
        out.append((os.path.join(DATA, 'loot_table', 'entities', creature + '.json'),
                    lambda path, c=creature: write_json(path, creature_loot(c))))
    for piece, leather in UNIFORM_PIECES:
        name = 'uniform_arcanum_' + piece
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
