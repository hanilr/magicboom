"""Writes the art, models, blockstates, loot tables and English names of the ground's three woods
(world/regnum_worldgen.py lists them): a log and leaves each. Standard library only. The tags that
make them logs and leaves are written by tools/plant_assets.py.
    python tools/dread_assets.py          write every file
    python tools/dread_assets.py --check  fail if any file differs from what this script writes
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import plant_assets as pa
import regnum_worldgen as rw

OUT = {}
LANG = {}


def put(path, value):
    OUT[path] = (json.dumps(value, indent=2) + '\n').encode('utf-8')


def essence_pixels():
    pixels = {}
    outline = (0x1A, 0x10, 0x2A, 255)
    for y in range(2, 14):
        half = 5 - abs(y - 8) * 5 // 6
        for x in range(8 - half, 8 + half):
            d = abs(x - 7.5) / max(half, 1)
            pixels[(x, y)] = (0x7A, 0x3A, 0xC0, 255) if d > 0.55 else (0xB8, 0x6A, 0xF0, 255) if d > 0.25 else (0xF0, 0xD8, 0xFF, 255)
    for (x, y) in list(pixels):
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in pixels:
                pixels[(x + dx, y + dy)] = outline
    return pixels


def files():
    for name, (title, bark, wood, color, _, _) in rw.TREES.items():
        OUT[os.path.join(pa.ASSETS, 'textures', 'block', name + '_log.png')] = pa.png(16, pa.log_side(bark))
        OUT[os.path.join(pa.ASSETS, 'textures', 'block', name + '_log_top.png')] = pa.png(16, pa.log_top(bark, wood))
        OUT[os.path.join(pa.ASSETS, 'textures', 'block', name + '_leaves.png')] = pa.png(16, pa.leaves(color))
        tex = 'magicboom:block/' + name
        put(os.path.join(pa.ASSETS, 'models', 'block', name + '_log.json'), {
            'parent': 'minecraft:block/cube_column', 'textures': {'end': tex + '_log_top', 'side': tex + '_log'}})
        put(os.path.join(pa.ASSETS, 'models', 'block', name + '_log_horizontal.json'), {
            'parent': 'minecraft:block/cube_column_horizontal', 'textures': {'end': tex + '_log_top', 'side': tex + '_log'}})
        put(os.path.join(pa.ASSETS, 'blockstates', name + '_log.json'), {'variants': {
            'axis=x': {'model': tex + '_log_horizontal', 'x': 90, 'y': 90},
            'axis=y': {'model': tex + '_log'},
            'axis=z': {'model': tex + '_log_horizontal', 'x': 90}}})
        put(os.path.join(pa.ASSETS, 'models', 'item', name + '_log.json'), {'parent': tex + '_log'})
        put(os.path.join(pa.ASSETS, 'models', 'block', name + '_leaves.json'), {
            'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:cutout_mipped', 'textures': {'all': tex + '_leaves'}})
        put(os.path.join(pa.ASSETS, 'blockstates', name + '_leaves.json'), {'variants': {'': {'model': tex + '_leaves'}}})
        put(os.path.join(pa.ASSETS, 'models', 'item', name + '_leaves.json'), {'parent': tex + '_leaves'})
        put(os.path.join(pa.DATA, 'loot_table', 'blocks', name + '_log.json'), pa.simple_drop(name + '_log'))
        # Leaves: themselves with shears or silk touch; otherwise a stick now and then.
        put(os.path.join(pa.DATA, 'loot_table', 'blocks', name + '_leaves.json'), {'type': 'minecraft:block', 'pools': [{
            'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
                {'type': 'minecraft:item', 'name': pa.item(name + '_leaves'), 'conditions': [pa.SHEARS_OR_SILK]},
                {'type': 'minecraft:item', 'name': pa.item(name + '_sapling'), 'conditions': [
                    {'condition': 'minecraft:survives_explosion'}, {'condition': 'minecraft:random_chance', 'chance': 0.06}]},
                {'type': 'minecraft:item', 'name': 'minecraft:stick', 'conditions': [
                    {'condition': 'minecraft:survives_explosion'}, {'condition': 'minecraft:random_chance', 'chance': 0.05}]}]}]}]})
        OUT[os.path.join(pa.ASSETS, 'textures', 'block', name + '_planks.png')] = pa.png(16, pa.planks(wood))
        put(os.path.join(pa.ASSETS, 'models', 'block', name + '_planks.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex + '_planks'}})
        put(os.path.join(pa.ASSETS, 'blockstates', name + '_planks.json'), {'variants': {'': {'model': tex + '_planks'}}})
        put(os.path.join(pa.ASSETS, 'models', 'item', name + '_planks.json'), {'parent': tex + '_planks'})
        put(os.path.join(pa.DATA, 'loot_table', 'blocks', name + '_planks.json'), pa.simple_drop(name + '_planks'))
        OUT[os.path.join(pa.ASSETS, 'textures', 'block', name + '_sapling.png')] = pa.png(16, pa.sapling(bark, color))
        put(os.path.join(pa.ASSETS, 'models', 'block', name + '_sapling.json'), {
            'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': tex + '_sapling'}})
        put(os.path.join(pa.ASSETS, 'blockstates', name + '_sapling.json'), {'variants': {'': {'model': tex + '_sapling'}}})
        put(os.path.join(pa.ASSETS, 'models', 'item', name + '_sapling.json'), {
            'parent': 'minecraft:item/generated', 'textures': {'layer0': tex + '_sapling'}})
        put(os.path.join(pa.DATA, 'loot_table', 'blocks', name + '_sapling.json'), pa.simple_drop(name + '_sapling'))
        put(os.path.join(pa.DATA, 'recipe', name + '_planks.json'), {
            'type': 'minecraft:crafting_shapeless', 'category': 'building',
            'ingredients': [{'item': pa.item(name + '_log')}], 'result': {'id': pa.item(name + '_planks'), 'count': 4}})
        LANG['block.magicboom.' + name + '_planks'] = title + ' Planks'
        LANG['block.magicboom.' + name + '_sapling'] = title + ' Sapling'
        LANG['block.magicboom.' + name + '_log'] = title + ' Log'
        LANG['block.magicboom.' + name + '_leaves'] = title + ' Leaves'
    # Dread essence: a violet-black flame in a shard.
    OUT[os.path.join(pa.ASSETS, 'textures', 'item', 'dread_essence.png')] = pa.png(16, essence_pixels())
    put(os.path.join(pa.ASSETS, 'models', 'item', 'dread_essence.json'), {
        'parent': 'minecraft:item/generated', 'textures': {'layer0': 'magicboom:item/dread_essence'}})
    LANG['item.magicboom.dread_essence'] = 'Dread Essence'
    return OUT, LANG


def main():
    out, lang = files()
    existing = json.load(open(pa.LANG, encoding='utf-8'))
    if '--check' in sys.argv:
        stale = [p for p, data in out.items() if not os.path.exists(p) or open(p, 'rb').read() != data]
        stale += ['lang: ' + k for k, v in lang.items() if existing.get(k) != v]
        for p in stale:
            print('out of date: ' + p)
        sys.exit(1 if stale else 0)
    for path, data in out.items():
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'wb') as f:
            f.write(data)
    existing.update(lang)
    with open(pa.LANG, 'w', encoding='utf-8', newline='\n') as f:
        f.write(json.dumps(existing, indent=2, ensure_ascii=False) + '\n')
    print('wrote %d files and %d names' % (len(out), len(lang)))


if __name__ == '__main__':
    main()
