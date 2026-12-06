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
                {'type': 'minecraft:item', 'name': 'minecraft:stick', 'conditions': [
                    {'condition': 'minecraft:survives_explosion'}, {'condition': 'minecraft:random_chance', 'chance': 0.05}]}]}]}]})
        LANG['block.magicboom.' + name + '_log'] = title + ' Log'
        LANG['block.magicboom.' + name + '_leaves'] = title + ' Leaves'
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
