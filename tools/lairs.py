"""The three rare boss lairs of the Regnum: their templates, structure data, boss loot and the bosses' skins.

The boss is saved inside each template, so the lairs are plain jigsaw structures with no code of their own."""
import json
import os
import random

import structures as s
import struct
import zlib

from craft_assets import ASSETS, DATA, write

SIZE = 47
MID = SIZE // 2
HIGH = 20
WALL = 19  # the wall's radius


def boss(entity, above):
    at = (MID, above, MID - 6)
    return {'pos': [s.Double(at[0] + 0.5), s.Double(at[1]), s.Double(at[2] + 0.5)], 'blockPos': [s.Int(c) for c in at],
            'nbt': {'id': 'magicboom:' + entity, 'PersistenceRequired': True}}


def chest(t, x, y, z, facing):
    t.set((x, y, z), 'chest', {'facing': facing, 'type': 'single', 'waterlogged': 'false'},
          {'id': 'minecraft:chest', 'LootTable': 'magicboom:chests/boss_lair'})


def column(t, x, z, height, block, top=None):
    for y in range(1, height + 1):
        t.set((x, y, z), block)
    if top:
        t.set((x, height + 1, z), top)


def lair(look, rng):
    """A walled round court: ringed floor, crenellated wall with towers, a south gatehouse and the path to it."""
    floor, accent, wall, trim, tower, light = look
    t = s.Template((SIZE, HIGH, SIZE))
    for x in range(SIZE):
        for z in range(SIZE):
            dx, dz = x - MID, z - MID
            far = (dx * dx + dz * dz) ** 0.5
            path = abs(dx) <= 3 and dz > 0
            if far > WALL + 2.4 and not path:
                continue
            ring = int(far) in (7, 13)
            t.set((x, 0, z), trim if ring or (path and abs(dx) == 3) else accent if rng.random() < 0.18 else floor)
            for y in range(1, HIGH):
                t.set((x, y, z), 'air')
            if WALL - 0.6 <= far < WALL + 1.4 and not path:
                height = 7 - (rng.randint(1, 3) if rng.random() < 0.15 else 0)
                for y in range(1, height + 1):
                    t.set((x, y, z), trim if y in (1, 5) else accent if rng.random() < 0.12 else wall)
                if height == 7 and (x + z) % 2 == 0:
                    t.set((x, 8, z), wall)
    for dx, dz in ((0, -19), (19, 0), (-19, 0), (13, -13), (-13, -13), (13, 13), (-13, 13)):
        for ox in (-1, 0, 1):
            for oz in (-1, 0, 1):
                column(t, MID + dx + ox, MID + dz + oz, 10, trim if ox and oz else tower)
        t.set((MID + dx, 11, MID + dz), light)
    # The gate: two thick towers, an arch over a five-wide way, and lamp posts along the path.
    front = MID + WALL
    for side in (-1, 1):
        for ox in (3, 4, 5):
            for oz in (-1, 0, 1):
                column(t, MID + side * ox, front + oz, 11 if ox == 4 else 10, trim if ox != 4 else tower)
        t.set((MID + side * 4, 13, front), light)
        for z in range(front + 2, SIZE, 2):
            column(t, MID + side * 3, z, 2, trim, light)
    for x in range(MID - 2, MID + 3):
        for oz in (-1, 0, 1):
            for y in range(7 if abs(x - MID) < 2 else 6, 10):
                t.set((x, y, front + oz), wall)
        t.set((x, 10, front), trim)
    t.set((MID, 6, front), light)
    # An inner colonnade and a chest at either side.
    for dx, dz in ((10, 6), (-10, 6), (10, -4), (-10, -4), (6, 12), (-6, 12)):
        column(t, MID + dx, MID + dz, rng.randint(3, 6), tower, light)
    chest(t, MID - 16, 1, MID, 'east')
    chest(t, MID + 16, 1, MID, 'west')
    return t


def golem_decor(t, rng):
    # A foundry: a broken statue on a dais, anvils, furnaces and rubble.
    for x in range(MID - 4, MID + 5):
        for z in range(MID - 17, MID - 12):
            t.set((x, 1, z), 'polished_andesite')
    for dx in (-2, 2):
        column(t, MID + dx, MID - 16, 6, 'mossy_stone_bricks')
    for x in range(MID - 3, MID + 4):
        t.set((x, 7, MID - 16), 'chiseled_stone_bricks')
    column(t, MID, MID - 16, 9, 'cracked_stone_bricks', 'lantern')
    for dx, dz, block in ((-13, 5, 'anvil'), (-13, 7, 'blast_furnace'), (-12, 8, 'smithing_table'), (13, 5, 'anvil'),
                          (13, 7, 'furnace'), (12, 8, 'cauldron')):
        t.set((MID + dx, 1, MID + dz), block)
    for _ in range(80):
        dx, dz = rng.randint(-15, 15), rng.randint(-15, 15)
        if 9 < (dx * dx + dz * dz) ** 0.5 < 16 and abs(dx) > 3:
            t.set((MID + dx, 1, MID + dz), rng.choice(('cobblestone', 'mossy_cobblestone', 'chiseled_stone_bricks', 'gravel')))


def dragon_decor(t, rng):
    # A roost: lava channels in the floor, ribs of old prey, a hay nest, basalt spikes.
    for side in (-1, 1):
        for z in range(MID - 8, MID + 5):
            t.set((MID + side * 15, 0, z), 'lava')
    for z in range(MID - 2, MID + 11, 4):
        for side in (-1, 1):
            column(t, MID + side * 8, z, 4, 'bone_block')
            t.set((MID + side * 7, 5, z), 'bone_block')
            t.set((MID + side * 6, 6, z), 'bone_block')
    for dx in range(-5, 6):
        for dz in range(-5, 6):
            if 3.5 < (dx * dx + dz * dz) ** 0.5 <= 5.2:
                t.set((MID + dx, 1, MID - 11 + dz), 'hay_block')
    for dx, dz in ((0, 0), (2, 1), (-2, -1)):
        t.set((MID + dx, 1, MID - 13 + dz), 'crying_obsidian')
    for _ in range(30):
        dx, dz = rng.randint(-16, 16), rng.randint(-16, 16)
        if 11 < (dx * dx + dz * dz) ** 0.5 < 17 and 4 < abs(dx) < 14:
            column(t, MID + dx, MID + dz, rng.randint(1, 4), 'basalt')


def beast_decor(t, rng):
    # A den: a great hollow tree at the back, root arches, mushrooms, webs and bones.
    for dx in range(-4, 5):
        for dz in range(-3, 4):
            if 2.4 < (dx * dx + dz * dz) ** 0.5 <= 4 and not (abs(dx) <= 1 and dz > 0):
                column(t, MID + dx, MID - 15 + dz, rng.randint(9, 12), 'dark_oak_wood')
    for dx in range(-6, 7):
        for dz in range(-3, 4):
            for y in (12, 13, 14):
                if (dx / 6) ** 2 + (dz / 3.5) ** 2 + ((y - 13) / 2) ** 2 <= 1:
                    t.set((MID + dx, y, MID - 15 + dz), 'dark_oak_leaves',
                          {'persistent': 'true', 'distance': '1', 'waterlogged': 'false'})
    for z in (MID + 3, MID + 10):
        for side in (-1, 1):
            column(t, MID + side * 6, z, 5, 'mangrove_wood')
        for dx in range(-5, 6):
            t.set((MID + dx, 6, z), 'mangrove_wood')
    for _ in range(100):
        dx, dz = rng.randint(-16, 16), rng.randint(-16, 16)
        if 8 < (dx * dx + dz * dz) ** 0.5 < 17 and abs(dx) > 3:
            t.set((MID + dx, 1, MID + dz), rng.choice(('moss_carpet', 'moss_carpet', 'brown_mushroom_block', 'cobweb',
                                                       'bone_block', 'red_mushroom_block')))


def pool(rolls, entries):
    return {'rolls': rolls, 'entries': [
        {'type': 'minecraft:item', 'name': name, 'functions': [{'function': 'minecraft:set_count', 'count': count}]}
        for name, count in entries]}


LAIRS = (
    # id, boss, (floor, accent, wall, trim, tower, light), decoration, boss height, boss material
    ('golem_ruin', 'elder_golem', ('stone_bricks', 'cracked_stone_bricks', 'mossy_stone_bricks', 'polished_andesite',
                                   'deepslate_bricks', 'lantern'), golem_decor, 1, 'living_root'),
    ('dragon_roost', 'wild_dragon', ('blackstone', 'magma_block', 'polished_blackstone_bricks', 'polished_basalt',
                                     'nether_bricks', 'shroomlight'), dragon_decor, 3, 'ember'),
    ('beast_den', 'ancient_beast', ('moss_block', 'rooted_dirt', 'mossy_cobblestone', 'dark_oak_wood',
                                    'mangrove_roots', 'shroomlight'), beast_decor, 1, 'rune_fragment'),
)

lang = os.path.join(ASSETS, 'lang', 'en_us.json')
text = open(lang, encoding='utf-8').read().rstrip()[:-1].rstrip()
known = json.loads(text + '}')
for key, value in (('entity.magicboom.elder_golem', 'Elder Golem'), ('entity.magicboom.wild_dragon', 'Wild Dragon'),
                   ('entity.magicboom.ancient_beast', 'Ancient Beast')):
    if key not in known:
        text += ',\n  "%s": "%s"' % (key, value)
open(lang, 'w', encoding='utf-8', newline='\n').write(text + '\n}\n')

for lair_id, entity, look, decorate, above, material in LAIRS:
    rng = random.Random(lair_id)
    template = lair(look, rng)
    decorate(template, rng)
    template.entities = [boss(entity, above)]
    with open(os.path.join(s.OUT, lair_id + '.nbt'), 'wb') as f:
        f.write(s.nbt_bytes(template.to_nbt()))
    write(os.path.join(DATA, 'worldgen', 'template_pool', lair_id + '.json'), {
        'fallback': 'minecraft:empty', 'elements': [{'weight': 1, 'element': {
            'element_type': 'minecraft:single_pool_element', 'location': 'magicboom:' + lair_id,
            'processors': 'minecraft:empty', 'projection': 'rigid'}}]})
    write(os.path.join(DATA, 'worldgen', 'structure', lair_id + '.json'), {
        'type': 'minecraft:jigsaw', 'biomes': '#magicboom:ground', 'step': 'surface_structures',
        'spawn_overrides': {'monster': {'bounding_box': 'full', 'spawns': []}}, 'terrain_adaptation': 'beard_thin', 'start_pool': 'magicboom:' + lair_id, 'size': 1,
        'start_height': {'absolute': 0}, 'project_start_to_heightmap': 'WORLD_SURFACE_WG',
        'max_distance_from_center': 80, 'use_expansion_hack': False})
    # The strong things drop only here and from the school bosses.
    write(os.path.join(DATA, 'loot_table', 'entities', entity + '.json'), {'type': 'minecraft:entity', 'pools': [
        pool(1, [('magicboom:' + material, 6)]),
        pool(1, [('magicboom:diamond_spell_book', 1)]),
        pool(1, [('minecraft:diamond', 6)]),
        pool(1, [('minecraft:netherite_scrap', 2)]),
        pool(1, [('minecraft:totem_of_undying', 1)])]})

def treasure(name, weight, lo=1, hi=1):
    return {'type': 'minecraft:item', 'name': name, 'weight': weight,
            'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]}


# The lair chests: far richer than a school's; the diamond spell book stays the boss's own drop.
write(os.path.join(DATA, 'loot_table', 'chests', 'boss_lair.json'), {'type': 'minecraft:chest', 'pools': [
    {'rolls': {'type': 'minecraft:uniform', 'min': 5, 'max': 8}, 'bonus_rolls': 0, 'entries': [
        treasure('minecraft:diamond', 10, 2, 5), treasure('minecraft:emerald', 8, 4, 10), treasure('minecraft:gold_ingot', 10, 5, 12),
        treasure('minecraft:golden_apple', 6, 1, 3), treasure('minecraft:experience_bottle', 8, 6, 16),
        treasure('minecraft:netherite_scrap', 3, 1, 2), treasure('magicboom:dread_essence', 6, 3, 8)]},
    {'rolls': 1, 'bonus_rolls': 0, 'entries': [
        treasure('minecraft:enchanted_golden_apple', 1), treasure('minecraft:netherite_upgrade_smithing_template', 2),
        treasure('minecraft:totem_of_undying', 2), treasure('minecraft:diamond_block', 3)]}]})


# One set for all three, so two lairs can never be built on the same spot.
write(os.path.join(DATA, 'worldgen', 'structure_set', 'boss_lairs.json'), {
    'structures': [{'structure': 'magicboom:' + lair[0], 'weight': 1} for lair in LAIRS],
    'placement': {'type': 'minecraft:random_spread', 'spacing': 34, 'separation': 14, 'salt': 51877301,
                  'exclusion_zone': {'other_set': 'magicboom:wizard_villages', 'chunk_count': 5}}})


def chunk(kind, data):
    return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))


def png(path, pixels):
    rows = b''.join(bytes(1) + bytes(c for p in row for c in p) for row in pixels)
    with open(path, 'wb') as f:
        f.write(bytes((137, 80, 78, 71, 13, 10, 26, 10)) + chunk(b'IHDR', struct.pack('>IIBBBBB', 128, 128, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(rows)) + chunk(b'IEND', b''))


def skin(name, base, second, glow, regions, head, rng):
    """A mottled 128x128 sheet; regions repaint boxes (u, v, w, h, colour), the eyes go on the head's front face."""
    pixels = []
    for y in range(128):
        row = []
        for x in range(128):
            colour = second if (x // 3 * 7 + y // 3 * 13) % 11 < 3 else base
            shade = rng.randint(-12, 12) - (18 if y % 5 == 0 and x % 7 > 1 else 0)
            row.append(tuple(max(0, min(255, c + shade)) for c in colour) + (255,))
        pixels.append(row)
    for u, v, w, h, colour in regions:
        for y in range(v, min(128, v + h)):
            for x in range(u, min(128, u + w)):
                shade = rng.randint(-14, 14)
                pixels[y][x] = tuple(max(0, min(255, c + shade)) for c in colour) + (255,)
    eyes = [[(0, 0, 0, 0)] * 128 for _ in range(128)]
    w, d = head
    for x in (d + 1, d + 2, d + w - 3, d + w - 2):
        for y in (d + 2, d + 3):
            pixels[y][x] = eyes[y][x] = glow + (255,)
    png(os.path.join(ASSETS, 'textures', 'entity', name + '.png'), pixels)
    png(os.path.join(ASSETS, 'textures', 'entity', name + '_eyes.png'), eyes)


rng = random.Random(7)
# Golem: grey stone with moss, an amber core, teal crystals on its back.
skin('elder_golem', (112, 112, 104), (82, 104, 62), (255, 180, 50),
     ((70, 32, 14, 7, (255, 160, 40)), (48, 60, 16, 12, (80, 220, 200))), (8, 8), rng)
# Dragon: dark red scales, bone horns and spines, an orange wing membrane.
skin('wild_dragon', (58, 14, 18), (24, 10, 14), (255, 110, 10),
     ((56, 32, 20, 8, (214, 200, 170)), (0, 104, 72, 24, (130, 36, 24))), (8, 8), rng)
# Beast: dark brown hide with violet patches, ivory horns, tusks and thorns.
skin('ancient_beast', (74, 52, 38), (68, 40, 78), (190, 255, 80),
     ((72, 0, 24, 10, (216, 204, 170)),), (12, 9), rng)
