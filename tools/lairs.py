"""The three rare overworld boss lairs: their templates, structure data, boss loot and the dragon's skin.

The boss is saved inside each template with its name, size, health and loot table, so the lairs are
plain jigsaw structures with no code of their own."""
import json
import os
import random

import structures as s
import struct
import zlib

from craft_assets import ASSETS, DATA, write

SIZE = 21
MID = SIZE // 2


def boss(entity, name, health, damage, scale, loot, above):
    attributes = [{'id': 'minecraft:generic.max_health', 'base': s.Double(health)},
                  {'id': 'minecraft:generic.scale', 'base': s.Double(scale)},
                  {'id': 'minecraft:generic.knockback_resistance', 'base': s.Double(1.0)},
                  {'id': 'minecraft:generic.follow_range', 'base': s.Double(40.0)}]
    if damage:
        attributes.append({'id': 'minecraft:generic.attack_damage', 'base': s.Double(damage)})
    return {'pos': [s.Double(MID + 0.5), s.Double(above), s.Double(MID + 0.5)], 'blockPos': [s.Int(MID), s.Int(above), s.Int(MID)],
            'nbt': {'id': 'magicboom:' + entity, 'PersistenceRequired': True, 'Health': s.Float(health),
                    'CustomName': json.dumps({'translate': 'entity.magicboom.' + name}),
                    'attributes': attributes, 'DeathLootTable': 'magicboom:lairs/' + loot}}


def lair(floor, accent, pillar, light):
    """A ring of broken pillars round a rough floor."""
    t = s.Template((SIZE, 12, SIZE))
    rng = random.Random(floor + accent)
    for x in range(SIZE):
        for z in range(SIZE):
            far = ((x - MID) ** 2 + (z - MID) ** 2) ** 0.5
            if far > MID + 0.4:
                continue
            t.set((x, 0, z), accent if rng.random() < 0.2 else floor)
            for y in range(1, 12):
                t.set((x, y, z), 'air')
    for dx, dz in ((9, 0), (-9, 0), (0, 9), (0, -9), (6, 6), (-6, 6), (6, -6), (-6, -6)):
        height = rng.randint(2, 6)
        for y in range(1, height + 1):
            t.set((MID + dx, y, MID + dz), pillar)
        t.set((MID + dx, height + 1, MID + dz), light)
    return t


def pool(rolls, entries):
    return {'rolls': rolls, 'entries': [
        {'type': 'minecraft:item', 'name': name, 'functions': [{'function': 'minecraft:set_count', 'count': count}]}
        for name, count in entries]}


LAIRS = (
    # id, boss entity, name key, health, damage, scale, template look, height of the boss, boss material, salt
    ('golem_ruin', 'stone_sentinel', 'elder_golem', 300.0, 14.0, 3.0,
     ('mossy_cobblestone', 'cracked_stone_bricks', 'mossy_stone_bricks', 'lantern'), 1, 'living_root', 51877301),
    ('dragon_roost', 'wild_dragon', 'wild_dragon', 250.0, 0.0, 1.0,
     ('blackstone', 'magma_block', 'basalt', 'shroomlight'), 6, 'ember', 51877302),
    ('beast_den', 'thorn_beast', 'ancient_beast', 280.0, 12.0, 4.0,
     ('moss_block', 'rooted_dirt', 'mangrove_roots', 'shroomlight'), 1, 'rune_fragment', 51877303),
)

lang = os.path.join(ASSETS, 'lang', 'en_us.json')
text = open(lang, encoding='utf-8').read().rstrip()[:-1].rstrip()
known = json.loads(text + '}')
for key, value in (('entity.magicboom.elder_golem', 'Elder Golem'), ('entity.magicboom.wild_dragon', 'Wild Dragon'),
                   ('entity.magicboom.ancient_beast', 'Ancient Beast')):
    if key not in known:
        text += ',\n  "%s": "%s"' % (key, value)
open(lang, 'w', encoding='utf-8', newline='\n').write(text + '\n}\n')

# Land only: on an ocean or a river the ruin would sit on the water.
write(os.path.join(DATA, 'tags', 'worldgen', 'biome', 'has_boss_lair.json'), {'values': ['minecraft:' + b for b in (
    'plains', 'sunflower_plains', 'snowy_plains', 'desert', 'forest', 'flower_forest', 'birch_forest', 'dark_forest',
    'taiga', 'snowy_taiga', 'savanna', 'savanna_plateau', 'jungle', 'badlands', 'meadow', 'windswept_hills',
    'old_growth_pine_taiga', 'old_growth_spruce_taiga', 'cherry_grove')]})

for lair_id, entity, name, health, damage, scale, look, above, material, salt in LAIRS:
    template = lair(*look)
    template.entities = [boss(entity, name, health, damage, scale, lair_id, above)]
    with open(os.path.join(s.OUT, lair_id + '.nbt'), 'wb') as f:
        f.write(s.nbt_bytes(template.to_nbt()))
    write(os.path.join(DATA, 'worldgen', 'template_pool', lair_id + '.json'), {
        'fallback': 'minecraft:empty', 'elements': [{'weight': 1, 'element': {
            'element_type': 'minecraft:single_pool_element', 'location': 'magicboom:' + lair_id,
            'processors': 'minecraft:empty', 'projection': 'rigid'}}]})
    write(os.path.join(DATA, 'worldgen', 'structure', lair_id + '.json'), {
        'type': 'minecraft:jigsaw', 'biomes': '#magicboom:has_boss_lair', 'step': 'surface_structures',
        'spawn_overrides': {}, 'terrain_adaptation': 'beard_thin', 'start_pool': 'magicboom:' + lair_id, 'size': 1,
        'start_height': {'absolute': 0}, 'project_start_to_heightmap': 'WORLD_SURFACE_WG',
        'max_distance_from_center': 80, 'use_expansion_hack': False})
    write(os.path.join(DATA, 'worldgen', 'structure_set', lair_id + '.json'), {
        'structures': [{'structure': 'magicboom:' + lair_id, 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'spacing': 90, 'separation': 45, 'salt': salt}})
    # The strong things drop only here and from the school bosses.
    write(os.path.join(DATA, 'loot_table', 'lairs', lair_id + '.json'), {'type': 'minecraft:entity', 'pools': [
        pool(1, [('magicboom:' + material, 6)]),
        pool(1, [('magicboom:diamond_spell_book', 1)]),
        pool(1, [('minecraft:diamond', 6)]),
        pool(1, [('minecraft:netherite_scrap', 2)]),
        pool(1, [('minecraft:totem_of_undying', 1)])]})

# The dragon's skin: dark red scales, with a paler wing membrane in the lower part of the sheet.
rng = random.Random(7)
rows = b''
for y in range(64):
    rows += bytes(1)
    for x in range(64):
        shade = rng.randint(-14, 14) - (24 if (x + y // 3 % 2 * 2) % 4 == 0 or y % 3 == 0 else 0)
        base = (150, 70, 45) if y >= 40 else (110, 30, 30)
        rows += bytes(max(0, min(255, c + shade)) for c in base)


def chunk(kind, data):
    return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))


entities = os.path.join(ASSETS, 'textures', 'entity')
os.makedirs(entities, exist_ok=True)
with open(os.path.join(entities, 'wild_dragon.png'), 'wb') as f:
    f.write(bytes((137, 80, 78, 71, 13, 10, 26, 10)) + chunk(b'IHDR', struct.pack('>IIBBBBB', 64, 64, 8, 2, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(rows)) + chunk(b'IEND', b''))
