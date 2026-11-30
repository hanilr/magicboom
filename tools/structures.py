"""Writes the structure templates of the world milestone as gzip NBT (docs/tech.md section 3.1):

    black_shrine.nbt   the overworld shrine (docs/world.md section 2)
    regnum_hub.nbt     the Regnum hub island (docs/world.md section 4)
    world_test.nbt     an empty 25x24x25 GameTest area with a stone floor (tall enough for a tree)

The numbers must match world/ShrineLayout.java and world/RegnumHub.java; GameTests check that
they do. The templates can later be opened and edited in a dev world with structure blocks; until
then this script is their source. Standard library only.

    python tools/structures.py          write every template
    python tools/structures.py --check  fail if a template differs from what this script writes
"""
import gzip
import io
import math
import os
import struct
import sys

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'data', 'magicboom', 'structure')
DATA_VERSION = 3955  # Minecraft 1.21.1


# --- NBT writer ---------------------------------------------------------------------------------

class Int(int):
    pass


def _name(out, name):
    data = name.encode('utf-8')
    out.write(struct.pack('>H', len(data)) + data)


def _tag_id(value):
    if isinstance(value, bool):
        return 1
    if isinstance(value, int):
        return 3
    if isinstance(value, str):
        return 8
    if isinstance(value, list):
        return 9
    if isinstance(value, dict):
        return 10
    raise TypeError(value)


def _payload(out, value):
    kind = _tag_id(value)
    if kind == 1:
        out.write(struct.pack('>b', 1 if value else 0))
    elif kind == 3:
        out.write(struct.pack('>i', value))
    elif kind == 8:
        _name(out, value)
    elif kind == 9:
        element = _tag_id(value[0]) if value else 0
        out.write(struct.pack('>bi', element, len(value)))
        for item in value:
            _payload(out, item)
    elif kind == 10:
        for key, item in value.items():
            out.write(struct.pack('>b', _tag_id(item)))
            _name(out, key)
            _payload(out, item)
        out.write(b'\x00')


def nbt_bytes(root):
    out = io.BytesIO()
    out.write(b'\x0a')
    _name(out, '')
    _payload(out, root)
    raw = out.getvalue()
    packed = io.BytesIO()
    with gzip.GzipFile(fileobj=packed, mode='wb', mtime=0) as f:
        f.write(raw)
    return packed.getvalue()


# --- Template builder ---------------------------------------------------------------------------

class Template:
    def __init__(self, size):
        self.size = size
        self.blocks = {}  # (x, y, z) -> (name, properties, nbt)

    def set(self, pos, name, properties=None, nbt=None):
        x, y, z = pos
        sx, sy, sz = self.size
        assert 0 <= x < sx and 0 <= y < sy and 0 <= z < sz, pos
        self.blocks[pos] = ('minecraft:' + name if ':' not in name else name, properties or {}, nbt)

    def fill(self, a, b, name, properties=None):
        for x in range(min(a[0], b[0]), max(a[0], b[0]) + 1):
            for y in range(min(a[1], b[1]), max(a[1], b[1]) + 1):
                for z in range(min(a[2], b[2]), max(a[2], b[2]) + 1):
                    self.set((x, y, z), name, properties)

    def marker(self, pos, metadata):
        self.set(pos, 'structure_block', {'mode': 'data'},
                 {'id': 'minecraft:structure_block', 'metadata': metadata, 'mode': 'DATA'})

    def to_nbt(self):
        palette = []
        index = {}
        blocks = []
        for pos in sorted(self.blocks, key=lambda p: (p[1], p[2], p[0])):
            name, properties, nbt = self.blocks[pos]
            key = (name, tuple(sorted(properties.items())))
            if key not in index:
                index[key] = len(palette)
                entry = {'Name': name}
                if properties:
                    entry['Properties'] = dict(sorted(properties.items()))
                palette.append(entry)
            block = {'pos': [Int(c) for c in pos], 'state': Int(index[key])}
            if nbt is not None:
                block['nbt'] = nbt
            blocks.append(block)
        return {
            'DataVersion': Int(DATA_VERSION),
            'size': [Int(c) for c in self.size],
            'palette': palette,
            'blocks': blocks,
            'entities': [],
        }


# --- Black shrine (ShrineLayout.java) -----------------------------------------------------------

SHRINE_SIZE = (9, 6, 9)
ALTAR = (4, 1, 3)
LECTERN = (4, 2, 3)
CHEST = (4, 1, 1)
KEEPER = (4, 1, 5)


def black_shrine():
    t = Template(SHRINE_SIZE)
    # Clear the whole volume first, so terrain inside the shrine is removed.
    t.fill((0, 1, 0), (8, 5, 8), 'air')
    # Floor: blackstone brick border, deepslate tile inside.
    t.fill((0, 0, 0), (8, 0, 8), 'polished_blackstone_bricks')
    t.fill((1, 0, 1), (7, 0, 7), 'deepslate_tiles')
    # Back wall and low side walls; the +z side is open.
    t.fill((1, 1, 0), (7, 3, 0), 'polished_blackstone_bricks')
    t.fill((0, 1, 1), (0, 2, 7), 'polished_blackstone_bricks')
    t.fill((8, 1, 1), (8, 2, 7), 'polished_blackstone_bricks')
    # Roof of slabs with a 3x3 opening in the middle.
    t.fill((0, 5, 0), (8, 5, 8), 'polished_blackstone_brick_slab', {'type': 'bottom', 'waterlogged': 'false'})
    t.fill((3, 5, 3), (5, 5, 5), 'air')
    # Corner pillars with crying obsidian caps.
    for x in (0, 8):
        for z in (0, 8):
            t.fill((x, 1, z), (x, 4, z), 'polished_blackstone')
            t.set((x, 5, z), 'crying_obsidian')
    # Altar with its lectern, the chest behind it, the Keeper in front.
    t.set(ALTAR, 'polished_blackstone')
    t.set(LECTERN, 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    t.set(CHEST, 'chest', {'facing': 'south', 'type': 'single', 'waterlogged': 'false'},
          {'id': 'minecraft:chest', 'LootTable': 'magicboom:chests/black_shrine'})
    t.marker(KEEPER, 'magicboom:keeper')
    return t


# --- Regnum hub (RegnumHub.java) ----------------------------------------------------------------

HUB_SIZE = (33, 14, 33)
HUB_CENTER = (16, 6, 16)  # the floor block under the arrival point
HUB_RADIUS = 12
GATE_BOTTOM_LEFT = (14, 6, 8)  # the return gate spans x 14-18 at z 8
GUARDIAN = (19, 7, 16)  # the Island Guardian, three blocks east of the arrival point
PAD_STEP = 15  # launch pads sit at the end of each path, this far from the center
PATHS = ['red', 'green', 'yellow', 'white', 'purple', 'black']  # ignis, terra, aer, lumen, arcanum, umbra


def regnum_hub():
    t = Template(HUB_SIZE)
    cx, fy, cz = HUB_CENTER
    # The island: a plaza and an upside-down cone of blackstone under it.
    for depth, radius in enumerate([HUB_RADIUS, 11, 9, 7, 5, 3, 1]):
        y = fy - depth
        for x in range(HUB_SIZE[0]):
            for z in range(HUB_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d <= radius + 0.5:
                    if depth == 0:
                        block = 'deepslate_tiles' if d > HUB_RADIUS - 1.5 else 'polished_blackstone_bricks'
                    else:
                        block = 'blackstone'
                    t.set((x, y, z), block)
    t.set((cx, fy, cz), 'amethyst_block')
    # Six paths to the schools, 3 wide, from the plaza's rim to the template's edge, skipping the
    # gate's side (north).
    for i, color in enumerate(PATHS):
        angle = math.radians(30 + 60 * i)
        dx, dz = math.sin(angle), -math.cos(angle)
        for step in range(HUB_RADIUS - 1, 17):
            for side in (-1, 0, 1):
                x = round(cx + dx * step + dz * side)
                z = round(cz + dz * step - dx * side)
                if 0 <= x < HUB_SIZE[0] and 0 <= z < HUB_SIZE[2]:
                    t.set((x, fy, z), color + '_concrete')
    # A launch pad at the end of each path.
    for i in range(len(PATHS)):
        angle = math.radians(30 + 60 * i)
        x = round(cx + math.sin(angle) * PAD_STEP)
        z = round(cz - math.cos(angle) * PAD_STEP)
        t.set((x, fy, z), 'magicboom:launch_pad')
    t.marker(GUARDIAN, 'magicboom:island_guardian')
    # Lantern posts between the paths.
    for i in range(6):
        angle = math.radians(60 * i)
        x = round(cx + math.sin(angle) * (HUB_RADIUS - 2))
        z = round(cz - math.cos(angle) * (HUB_RADIUS - 2))
        if angle == 0:
            continue  # the gate stands there
        t.set((x, fy + 1, z), 'polished_blackstone')
        t.set((x, fy + 2, z), 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # The return gate: a full frame with an open surface.
    gx, gy, gz = GATE_BOTTOM_LEFT
    for along in range(5):
        for up in range(6):
            pos = (gx + along, gy + up, gz)
            edge_column = along in (0, 4)
            edge_row = up in (0, 5)
            if edge_column and edge_row:
                t.set(pos, 'crying_obsidian')
            elif edge_column or edge_row:
                t.set(pos, 'polished_blackstone')
            else:
                t.set(pos, 'magicboom:regnum_portal', {'axis': 'x'})
    return t


# --- GameTest area ------------------------------------------------------------------------------

def world_test():
    t = Template((25, 24, 25))
    t.fill((0, 0, 0), (24, 0, 24), 'stone')
    t.fill((0, 1, 0), (24, 23, 24), 'air')
    return t


TEMPLATES = {'black_shrine': black_shrine, 'regnum_hub': regnum_hub, 'world_test': world_test}


def main():
    check = '--check' in sys.argv
    failed = False
    for name, build in TEMPLATES.items():
        path = os.path.join(OUT, name + '.nbt')
        data = nbt_bytes(build().to_nbt())
        if check:
            if not os.path.exists(path) or open(path, 'rb').read() != data:
                print('out of date: ' + os.path.relpath(path))
                failed = True
        else:
            with open(path, 'wb') as f:
                f.write(data)
    if check:
        sys.exit(1 if failed else 0)
    print('wrote %d templates' % len(TEMPLATES))


if __name__ == '__main__':
    main()
