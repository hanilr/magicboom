"""The shaped and stripped woods of the wand plants, and the potted echinacea. Stairs and slab
blockstates are copied from vanilla oak, so the dev game's client jar must be in the Gradle cache.

    python tools/wood_assets.py

Run it after plant_assets.py, which rewrites the planks recipes and tags this one adds to.
"""
import json
import os
import zipfile

from plant_assets import ASSETS, DATA, LANG, MC_DATA, PLANTS, log_top, png, shade, simple_drop, title

JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/1.21.1/minecraft-client.jar')


def put(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(value if isinstance(value, bytes) else (json.dumps(value, indent=2) + '\n').encode('utf-8'))


def tag(path, values):
    old = json.load(open(path))['values'] if os.path.exists(path) else []
    put(path, {'values': old + [v for v in values if v not in old]})


def block(name, model, state=None, loot=None, item_parent=None):
    if model is not None:
        put(f'{ASSETS}/models/block/{name}.json', model)
    put(f'{ASSETS}/blockstates/{name}.json', state or {'variants': {'': {'model': 'magicboom:block/' + name}}})
    put(f'{ASSETS}/models/item/{name}.json', {'parent': item_parent or 'magicboom:block/' + name})
    put(f'{DATA}/loot_table/blocks/{name}.json', loot or simple_drop(name))


def recipe(name, pattern, key, count):
    put(f'{DATA}/recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern,
                                       'key': {k: {'item': 'magicboom:' + v} for k, v in key.items()},
                                       'result': {'id': 'magicboom:' + name, 'count': count}})


def main():
    jar = zipfile.ZipFile(JAR)
    vanilla = lambda kind: jar.read(f'assets/minecraft/blockstates/oak_{kind}.json').decode()
    lang = {}
    stairs, slabs, logs = [], [], []
    for name, (kind, bark, wood, _) in PLANTS.items():
        t, planks = title(name), f'magicboom:block/{name}_planks'
        faces = {'bottom': planks, 'top': planks, 'side': planks}
        for part, suffix in (('stairs', 'stairs'), ('inner_stairs', 'stairs_inner'), ('outer_stairs', 'stairs_outer')):
            full = name + '_' + suffix
            put(f'{ASSETS}/models/block/{full}.json', {'parent': 'minecraft:block/' + part, 'textures': faces})
        state = vanilla('stairs').replace('minecraft:block/oak_', f'magicboom:block/{name}_')
        block(name + '_stairs', None, json.loads(state))
        put(f'{ASSETS}/models/block/{name}_slab_top.json', {'parent': 'minecraft:block/slab_top', 'textures': faces})
        state = vanilla('slab').replace('minecraft:block/oak_slab', f'magicboom:block/{name}_slab').replace(
            'minecraft:block/oak_planks', planks)
        loot = simple_drop(name + '_slab')
        loot['pools'][0]['entries'][0]['functions'] = [{'function': 'minecraft:set_count', 'count': 2, 'conditions': [
            {'condition': 'minecraft:block_state_property', 'block': f'magicboom:{name}_slab', 'properties': {'type': 'double'}}]}]
        block(name + '_slab', {'parent': 'minecraft:block/slab', 'textures': faces}, json.loads(state), loot)
        recipe(name + '_stairs', ['#  ', '## ', '###'], {'#': name + '_planks'}, 4)
        recipe(name + '_slab', ['###'], {'#': name + '_planks'}, 6)
        stairs.append(f'magicboom:{name}_stairs')
        slabs.append(f'magicboom:{name}_slab')
        lang[f'block.magicboom.{name}_stairs'] = t + ' Stairs'
        lang[f'block.magicboom.{name}_slab'] = t + ' Slab'
        if kind == 'flower':
            continue
        side = {(x, y): shade(wood, 0.88 if x % 5 == 2 else 1.04 if (x * 7 + y) % 23 == 0 else 0.97) for x in range(16) for y in range(16)}
        put(f'{ASSETS}/textures/block/stripped_{name}_log.png', png(16, side))
        put(f'{ASSETS}/textures/block/stripped_{name}_log_top.png', png(16, log_top(tuple(int(c * 0.9) for c in wood), wood)))
        axis = lambda n: {'variants': {'axis=y': {'model': 'magicboom:block/' + n}, 'axis=z': {'model': 'magicboom:block/' + n, 'x': 90},
                                       'axis=x': {'model': 'magicboom:block/' + n, 'x': 90, 'y': 90}}}
        for full, end, around in ((name + '_wood', f'{name}_log', f'{name}_log'),
                                  (f'stripped_{name}_log', f'stripped_{name}_log_top', f'stripped_{name}_log'),
                                  (f'stripped_{name}_wood', f'stripped_{name}_log', f'stripped_{name}_log')):
            block(full, {'parent': 'minecraft:block/cube_column', 'textures': {'end': 'magicboom:block/' + end,
                                                                              'side': 'magicboom:block/' + around}}, axis(full))
        recipe(name + '_wood', ['##', '##'], {'#': name + '_log'}, 3)
        recipe(f'stripped_{name}_wood', ['##', '##'], {'#': f'stripped_{name}_log'}, 3)
        lang[f'block.magicboom.{name}_wood'] = t + ' Wood'
        lang[f'block.magicboom.stripped_{name}_log'] = 'Stripped ' + t + ' Log'
        lang[f'block.magicboom.stripped_{name}_wood'] = 'Stripped ' + t + ' Wood'
        mine = [f'magicboom:{name}_wood', f'magicboom:stripped_{name}_log', f'magicboom:stripped_{name}_wood']
        logs += mine
        # Planks come from any of the four.
        path = f'{DATA}/recipe/{name}_planks.json'
        if os.path.exists(path):
            data = json.load(open(path))
            if data.get('type') == 'minecraft:crafting_shapeless':
                data['ingredients'] = [[{'item': i} for i in [f'magicboom:{name}_log'] + mine]]
                put(path, data)
            else:
                print('check by hand:', path)

    put(f'{ASSETS}/models/block/potted_echinacea.json', {'parent': 'minecraft:block/flower_pot_cross', 'render_type': 'minecraft:cutout',
                                                         'textures': {'plant': 'magicboom:block/echinacea'}})
    put(f'{ASSETS}/blockstates/potted_echinacea.json', {'variants': {'': {'model': 'magicboom:block/potted_echinacea'}}})
    put(f'{DATA}/loot_table/blocks/potted_echinacea.json', {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': n}],
         'conditions': [{'condition': 'minecraft:survives_explosion'}]} for n in ('minecraft:flower_pot', 'magicboom:echinacea')]})
    lang['block.magicboom.potted_echinacea'] = 'Potted Echinacea'

    for kind in ('item', 'block'):
        for name, values in (('stairs', stairs), ('wooden_stairs', stairs), ('slabs', slabs), ('wooden_slabs', slabs),
                             ('logs_that_burn', logs)):
            tag(f'{MC_DATA}/tags/{kind}/{name}.json', values)
    tag(f'{MC_DATA}/tags/block/mineable/axe.json', stairs + slabs + logs)
    tag(f'{MC_DATA}/tags/block/flower_pots.json', ['magicboom:potted_echinacea'])
    text = open(LANG, encoding='utf-8', newline='').read()
    new = ''.join(f'"{k}": "{v}",\n  ' for k, v in lang.items() if f'"{k}"' not in text)
    open(LANG, 'w', encoding='utf-8', newline='').write(text.replace('"container.magicboom.accessories":',
                                                                    new + '"container.magicboom.accessories":'))
    json.loads(open(LANG, encoding='utf-8').read())


main()
