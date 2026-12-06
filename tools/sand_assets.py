"""The ground's soul sands, one colour for each biome (owner decision, 2026-12-06): textures, models,
blockstates, loot tables, tags and names. Run: python tools/sand_assets.py"""
import json
import os
import random

import plant_assets as pa

SANDS = {  # name: (title, base colour, biome that uses it)
    'dread_sand': ('Dread Sand', (66, 78, 98), 'dread_depths'),
    'umbral_sand': ('Umbral Sand', (44, 30, 66), 'black_forest'),
    'blood_sand': ('Blood Sand', (110, 30, 38), 'blood_forest'),
    'ghost_sand': ('Ghost Sand', (176, 204, 208), 'ghost_forest'),
}
TAGS = os.path.join(pa.DATA, '..', 'minecraft', 'tags', 'block')


def texture(color, seed):
    rng = random.Random(seed)
    pixels = {}
    for y in range(16):
        for x in range(16):
            pixels[(x, y)] = pa.shade(color, 0.88 + 0.24 * rng.random())
    # Faint faces in the sand, like the souls trapped in vanilla soul sand: dark pairs of eyes and a mouth.
    for _ in range(5):
        fx, fy = rng.randint(1, 12), rng.randint(1, 12)
        for dx, dy in ((0, 0), (2, 0), (1, 2)):
            pixels[(fx + dx, fy + dy)] = pa.shade(color, 0.45)
    return pixels


def put(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, indent=2)
        f.write('\n')


def main():
    lang = {}
    for name, (title, color, _) in SANDS.items():
        path = os.path.join(pa.ASSETS, 'textures', 'block', name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'wb') as f:
            f.write(pa.png(16, texture(color, name)))
        tex = 'magicboom:block/' + name
        put(os.path.join(pa.ASSETS, 'models', 'block', name + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex}})
        put(os.path.join(pa.ASSETS, 'blockstates', name + '.json'), {'variants': {'': {'model': tex}}})
        put(os.path.join(pa.ASSETS, 'models', 'item', name + '.json'), {'parent': tex})
        put(os.path.join(pa.DATA, 'loot_table', 'blocks', name + '.json'), pa.simple_drop(name))
        lang['block.magicboom.' + name] = title
    values = ['magicboom:' + n for n in SANDS]
    for tag in ('mineable/shovel', 'soul_speed_blocks', 'soul_fire_base_blocks', 'snaps_goat_horn', 'sculk_replaceable'):
        if tag in ('snaps_goat_horn', 'sculk_replaceable'):
            continue
        put(os.path.join(TAGS, tag + '.json'), {'replace': False, 'values': values})
    existing = json.load(open(pa.LANG, encoding='utf-8'))
    existing.update(lang)
    with open(pa.LANG, 'w', encoding='utf-8', newline='\n') as f:
        f.write(json.dumps(existing, indent=2, ensure_ascii=False) + '\n')
    print('wrote the sands')


if __name__ == '__main__':
    main()
