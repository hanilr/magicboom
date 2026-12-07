"""The Regnum craft uses: recipes, the five building blocks and the three talismans (placeholder art)."""
import json
import os
import struct
import zlib

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources')
ASSETS = os.path.join(RES, 'assets', 'magicboom')
DATA = os.path.join(RES, 'data', 'magicboom')


def write(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, indent=2)
        f.write('\n')


def recolor(source, target, tint, bricks=False):
    """Copies an 8-bit RGB(A) png with its channels scaled by tint, optionally with mortar lines."""
    b = open(source, 'rb').read()
    i, chunks = 8, []
    while i < len(b):
        n = struct.unpack('>I', b[i:i + 4])[0]
        chunks.append((b[i + 4:i + 8], b[i + 8:i + 8 + n]))
        i += 12 + n
    w, h, depth, ctype = struct.unpack('>IIBB', chunks[0][1][:10])
    assert depth == 8 and ctype in (2, 6), (source, depth, ctype)
    bpp = 4 if ctype == 6 else 3
    raw = zlib.decompress(b''.join(d for t, d in chunks if t == b'IDAT'))
    prev, out = bytearray(w * bpp), b''
    for y in range(h):
        start = y * (w * bpp + 1)
        f, row = raw[start], bytearray(raw[start + 1:start + 1 + w * bpp])
        for x in range(len(row)):
            a, u, c = row[x - bpp] if x >= bpp else 0, prev[x], prev[x - bpp] if x >= bpp else 0
            p = a + u - c
            pa, pb, pc = abs(p - a), abs(p - u), abs(p - c)
            paeth = a if pa <= pb and pa <= pc else u if pb <= pc else c
            row[x] = (row[x] + (0, a, u, (a + u) // 2, paeth)[f]) & 255
        prev = row
        new = bytearray(row)
        for x in range(w):
            mortar = bricks and (y % 8 == 7 or x % 16 == (7 if y % 16 < 8 else 15))
            for c in range(3):
                new[x * bpp + c] = min(255, int(row[x * bpp + c] * tint[c] * (0.6 if mortar else 1.0)))
        out += b'\0' + bytes(new)

    def chunk(t, d):
        return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))

    open(target, 'wb').write(b[:8] + chunk(b'IHDR', chunks[0][1]) + chunk(b'IDAT', zlib.compress(out)) + chunk(b'IEND', b''))


def item(name):
    return {'item': name if ':' in name else 'magicboom:' + name}


def shapeless(name, ingredients, result, count=1):
    write(os.path.join(DATA, 'recipe', name + '.json'), {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [item(i) for i in ingredients],
        'result': {'id': result if ':' in result else 'magicboom:' + result, 'count': count}})


# Boss materials become school crystals, which already go into a wand, a book or a uniform piece.
for school, material in (('arcanum', 'rune_fragment'), ('ignis', 'ember'), ('terra', 'living_root'),
                         ('aer', 'storm_feather'), ('lumen', 'light_shard'), ('umbra', 'umbral_ash')):
    shapeless(school + '_crystal', [material] + ['minecraft:amethyst_shard'] * 4, school + '_crystal')

# Pool water (the bucket comes back).
shapeless('potio_minor_from_pool', ['mana_pool_bucket'] + ['minecraft:glass_bottle'] * 3, 'potio_minor', 3)
shapeless('bone_meal_from_life_pool', ['life_pool_bucket'] + ['minecraft:wheat_seeds'] * 4, 'minecraft:bone_meal', 8)
shapeless('leather_from_blood_pool', ['blood_pool_bucket'] + ['minecraft:rotten_flesh'] * 4, 'minecraft:leather', 4)
shapeless('prismarine_from_tide_pool', ['tide_pool_bucket'] + ['minecraft:flint'] * 4, 'minecraft:prismarine_shard', 4)

# Building blocks.
textures = os.path.join(ASSETS, 'textures', 'block')
blocks = []
for sand in ('dread', 'umbral', 'blood', 'ghost'):
    name = sand + '_bricks'
    blocks.append(name)
    recolor(os.path.join(textures, sand + '_sand.png'), os.path.join(textures, name + '.png'), (1.1, 1.1, 1.1), True)
    write(os.path.join(DATA, 'recipe', name + '.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['##', '##'],
        'key': {'#': item(sand + '_sand')}, 'result': {'id': 'magicboom:' + name, 'count': 4}})
blocks.append('rune_lamp')
recolor(os.path.join(textures, 'ghost_sand.png'), os.path.join(textures, 'rune_lamp.png'), (1.0, 1.3, 1.8), True)
shapeless('rune_lamp', ['rune_fragment', 'minecraft:glowstone'], 'rune_lamp', 2)
for name in blocks:
    write(os.path.join(ASSETS, 'blockstates', name + '.json'), {'variants': {'': {'model': 'magicboom:block/' + name}}})
    write(os.path.join(ASSETS, 'models', 'block', name + '.json'),
          {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'magicboom:block/' + name}})
    write(os.path.join(ASSETS, 'models', 'item', name + '.json'), {'parent': 'magicboom:block/' + name})
    write(os.path.join(DATA, 'loot_table', 'blocks', name + '.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0,
                                              'entries': [{'type': 'minecraft:item', 'name': 'magicboom:' + name}],
                                              'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
pickaxe = os.path.join(RES, 'data', 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json')
tag = json.load(open(pickaxe, encoding='utf-8')) if os.path.exists(pickaxe) else {'values': []}
tag['values'] += [v for v in ('magicboom:' + n for n in blocks) if v not in tag['values']]
write(pickaxe, tag)

# Talismans.
icons = os.path.join(ASSETS, 'textures', 'item')
for name, material, tint in (('ember_talisman', 'ember', (1.6, 0.8, 0.5)), ('root_talisman', 'living_root', (0.7, 1.4, 0.6)),
                             ('light_talisman', 'light_shard', (1.5, 1.4, 0.8))):
    shapeless(name, [material, material, 'rune_fragment', 'minecraft:gold_ingot'], name)
    recolor(os.path.join(icons, 'rune_power.png'), os.path.join(icons, name + '.png'), tint)
    write(os.path.join(ASSETS, 'models', 'item', name + '.json'),
          {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'magicboom:item/' + name}})
    for slot in (('curios', 'tags', 'item', 'charm.json'), ('trinkets', 'tags', 'item', 'chest', 'necklace.json')):
        path = os.path.join(RES, 'data', *slot)
        worn = json.load(open(path, encoding='utf-8'))
        if 'magicboom:' + name not in worn['values']:
            worn['values'].append('magicboom:' + name)
            write(path, worn)

lang = os.path.join(ASSETS, 'lang', 'en_us.json')
text = open(lang, encoding='utf-8').read().rstrip()[:-1].rstrip()
known = json.loads(text + '}')
for key, value in (
        ('block.magicboom.dread_bricks', 'Dread Bricks'), ('block.magicboom.umbral_bricks', 'Umbral Bricks'),
        ('block.magicboom.blood_bricks', 'Blood Bricks'), ('block.magicboom.ghost_bricks', 'Ghost Bricks'),
        ('block.magicboom.rune_lamp', 'Rune Lamp'), ('item.magicboom.ember_talisman', 'Ember Talisman'),
        ('item.magicboom.root_talisman', 'Root Talisman'), ('item.magicboom.light_talisman', 'Light Talisman')):
    if key not in known:
        text += ',\n  %s: %s' % (json.dumps(key), json.dumps(value))
open(lang, 'w', encoding='utf-8', newline='\n').write(text + '\n}\n')
