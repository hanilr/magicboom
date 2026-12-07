"""The pool liquids' buckets: the vanilla empty bucket with only the liquid drawn over it, shaded like the water bucket."""
import json
import os

from world_assets import ROOT, png

POOLS = {'mana_pool': (155, 77, 224), 'blood_pool': (200, 32, 42), 'life_pool': (60, 200, 90), 'tide_pool': (48, 140, 240)}
# The surface inside the vanilla bucket's rim: row: (first x, shade of each pixel, darker 3 to lighter 5).
SURFACE = {3: (4, '33444333'), 4: (3, '3455445443'), 5: (5, '344443')}
SHADES = {'3': 0.85, '4': 1.05, '5': 1.3}

for name, color in POOLS.items():
    pixels = {(x0 + i, y): tuple(min(255, int(c * SHADES[s])) for c in color) + (255,)
              for y, (x0, row) in SURFACE.items() for i, s in enumerate(row)}
    png(os.path.join(ROOT, 'textures', 'item', name + '_liquid.png'), (16, 16), pixels)
    old = os.path.join(ROOT, 'textures', 'item', name + '_bucket.png')
    if os.path.exists(old):
        os.remove(old)
    with open(os.path.join(ROOT, 'models', 'item', name + '_bucket.json'), 'w', newline='\n') as f:
        json.dump({'parent': 'minecraft:item/generated',
                   'textures': {'layer0': 'minecraft:item/bucket', 'layer1': 'magicboom:item/%s_liquid' % name}}, f, indent=2)
        f.write('\n')
