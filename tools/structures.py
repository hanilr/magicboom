"""Writes the structure templates of the world milestone as gzip NBT (docs/tech.md section 3.1):

    black_shrine.nbt        the overworld shrine (docs/world.md section 2)
    school_arcanum.nbt      the Arcanum island and tower (docs/world.md section 5.1)
    arena_arcanum.nbt       the Arcanum arena (docs/combat.md section 1)
    bridge_arena_arcanum.nbt the bridge from the Arcanum school to its arena
    school_ignis.nbt        the Ignis island and tower (M8)
    arena_ignis.nbt         the Ignis arena (M8)
    bridge_arena_ignis.nbt  the bridge from the Ignis school to its arena
    school_terra.nbt        the Terra island and tower (M8)
    bridge_terra.nbt        the bridge from the hub to the Terra island
    arena_terra.nbt         the Terra arena (M8)
    bridge_arena_terra.nbt  the bridge from the Terra school to its arena
    school_aer.nbt          the Aer island and tower (M8)
    arena_aer.nbt           the Aer arena (M8)
    bridge_arena_aer.nbt    the bridge from the Aer school to its arena
    school_lumen.nbt        the Lumen island and tower (M8)
    arena_lumen.nbt         the Lumen arena (M8)
    bridge_arena_lumen.nbt  the bridge from the Lumen school to its arena
    forbidden_district.nbt  the hidden island with the dark altar (M8)
    bridge_district.nbt     the bridge to it, laid when Umbra is mastered
    school_umbra.nbt        the Umbra island and tower (M8)
    arena_umbra.nbt         the Umbra arena (M8)
    bridge_arena_umbra.nbt  the bridge from the Umbra school to its arena
    world_test.nbt          an empty 25x24x25 GameTest area with a stone floor (tall enough for a tree)

The numbers must match world/ShrineLayout.java, world/RegnumHub.java, world/SchoolSite.java, and
arena/ArenaSite.java; GameTests check that they do. The templates can later be opened and edited in
a dev world with structure blocks; until then this script is their source. The diagonal Ignis school
bridge has no template: SchoolSites lays it along its segment. Standard library only.

    python tools/structures.py          write every template
    python tools/structures.py --check  fail if a template differs from what this script writes
"""
import gzip
import school_grounds as _grounds
import io
import math
import random
import os
import struct
import sys

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'data', 'magicboom', 'structure')
DATA_VERSION = 3955  # Minecraft 1.21.1


# --- NBT writer ---------------------------------------------------------------------------------

class Int(int):
    pass


class Float(float):
    pass


class Double(float):
    pass


def _name(out, name):
    data = name.encode('utf-8')
    out.write(struct.pack('>H', len(data)) + data)


def _tag_id(value):
    if isinstance(value, bool):
        return 1
    if isinstance(value, Float):
        return 5
    if isinstance(value, Double):
        return 6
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
    elif kind == 5:
        out.write(struct.pack('>f', value))
    elif kind == 6:
        out.write(struct.pack('>d', value))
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
            'entities': getattr(self, 'entities', []),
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
PATHS = ['red', 'green', 'yellow', 'white', 'purple', 'black']  # ignis, terra, aer, lumen, arcanum, umbra


# --- Arcanum school (SchoolSite.java) -----------------------------------------------------------

SCHOOL_SIZE = (91, 31, 91)
SCHOOL_CENTER = (45, 8, 45)  # the island's middle floor block, under the tower's center
SCHOOL_RADIUS = 44
TOWER_HALF = 5
LEVEL_HEIGHT = 5
LEVELS = 4  # Arcanum: ground and three floors; the roof is on top of them
MASTER_LEVEL = 3
# Levels per school (SchoolSite.java): the master's chamber is always the top floor.
SCHOOL_LEVELS = {'arcanum': 4, 'ignis': 3, 'terra': 5, 'aer': 6, 'lumen': 4, 'umbra': 5}
BRIDGE_SIZE = (79, 3, 5)  # from the island's rim (x -95) to the end of the hub's purple path (x -17)

TOWER_WALL = 'deepslate_bricks'
TOWER_CORNER = ('purpur_pillar', {'axis': 'y'})
TOWER_FLOOR = 'polished_blackstone_bricks'


def _stair_run(level):
    """The five steps of the staircase that climbs from this level to the next, as (dx, dz, facing).
    Each level's run follows the next wall, starting one block from the corner (the landing), so the
    stairs spiral up the tower. Level -1 is the basement's run up to the ground floor."""
    runs = {
        -1: [(-4, 3 - i, 'north') for i in range(5)],
        0: [(-3 + i, -4, 'east') for i in range(5)],
        1: [(4, -3 + i, 'south') for i in range(5)],
        2: [(3 - i, 4, 'west') for i in range(5)],
        3: [(-4, 3 - i, 'north') for i in range(5)],
    }
    return runs[level % 4 if level >= 0 else -1]


# --- Each school's own rooms on floors 1 and 2 (owner decision, 2026-12-06) ----------------------
def _flavor(t, school, cx, fy, cz, levels):
    """Replaces the study hall and training room that every tower started with by rooms of the
    school's own: clears floors 1 and 2 (but not the stairs' columns), then furnishes them."""
    def stair_columns(level):
        cols = {(dx, dz) for dx, dz, _ in _stair_run(level)}
        cols |= {(dx, dz) for dx, dz, _ in _stair_run(level - 1)}
        return cols
    def furnish(level, items, surface=None):
        floor = fy + LEVEL_HEIGHT * level
        keep = stair_columns(level)
        for dx in range(-TOWER_HALF + 1, TOWER_HALF):
            for dz in range(-TOWER_HALF + 1, TOWER_HALF):
                if (dx, dz) in keep:
                    continue
                for up in range(1, LEVEL_HEIGHT):
                    t.set((cx + dx, floor + up, cz + dz), 'air')
        for dx, dz, dy, name, props in items:
            if (dx, dz) not in keep:
                t.set((cx + dx, floor + dy, cz + dz), name, props)
        for dx, dz, name, props in surface or []:
            if (dx, dz) not in keep and (abs(dx) != 2 or abs(dz) != 2):
                t.set((cx + dx, floor, cz + dz), name, props)
    def facing(f):
        return {'facing': f}
    def row(dz, xs, dy, name, props=None):
        return [(x, dz, dy, name, props) for x in xs]
    if school == 'ignis':
        # Floor 1: the forge. Floor 2: the ember pit, a ring of lava cauldrons round a shroomlight hearth.
        furnish(1, row(3, range(-3, 4, 2), 1, 'blast_furnace', {'facing': 'north', 'lit': 'false'})
                + row(-3, (-3, 3), 1, 'anvil', {'facing': 'east'}) + row(-3, (-1, 1), 1, 'smithing_table')
                + [(0, 0, 1, 'lava_cauldron', None), (-3, 0, 1, 'grindstone', {'face': 'floor', 'facing': 'east'}),
                   (3, 0, 1, 'grindstone', {'face': 'floor', 'facing': 'west'})],
                [(dx, dz, 'blackstone', {}) for dx in range(-3, 4) for dz in range(-3, 4) if (dx + dz) % 2 == 0])
        # Three levels only: floor 2 is the master's chamber, so the training room's targets go.
        for dz in (-2, 0, 2):
            t.set((cx - TOWER_HALF + 1, fy + 2 * LEVEL_HEIGHT + 2, cz + dz), 'air')
    elif school == 'terra':
        # Floor 1: the greenhouse. Floor 2: the stalls, hay and fences for the beasts the school keeps.
        furnish(1, [(dx, dz, 1, 'azalea', None) for dx, dz in ((-3, 3), (3, 3), (-3, -3))]
                + [(dx, dz, 1, 'flowering_azalea', None) for dx, dz in ((3, -3), (0, 3))]
                + [(dx, dz, 1, 'fern', None) for dx in (-2, 2) for dz in (-2, 1)]
                + [(0, 0, 1, 'oak_leaves', {'persistent': 'true', 'distance': '7', 'waterlogged': 'false'})],
                [(dx, dz, 'moss_block', {}) for dx in range(-3, 4) for dz in range(-3, 4) if abs(dx) + abs(dz) > 1])
        furnish(2, [(dx, dz, 1, 'hay_block', {'axis': 'y'}) for dx, dz in ((-3, 3), (-3, -3), (3, 3))]
                + [(dx, dz, 1, 'oak_fence', {'east': 'false', 'north': 'false', 'south': 'false', 'west': 'false', 'waterlogged': 'false'}) for dx, dz in ((-3, 1), (-3, -1), (3, 1), (1, 3), (-1, 3))]
                + [(0, 0, 1, 'composter', {'level': '4'}), (2, -3, 1, 'barrel', {'facing': 'up', 'open': 'false'})],
                [(dx, dz, 'coarse_dirt', {}) for dx in range(-3, 4) for dz in range(-3, 4) if (dx * 3 + dz) % 3 == 0])
    elif school == 'aer':
        # Floor 1: the wind gallery, open and airy. Floor 2: the roost, perches and feathered banners.
        furnish(1, [(dx, dz, 1, 'white_stained_glass_pane', {'east': 'false', 'north': 'false', 'south': 'false', 'west': 'false', 'waterlogged': 'false'}) for dx, dz in ((-3, -3), (3, 3), (-3, 3))]
                + [(0, 0, 1, 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'}),
                   (0, 3, 1, 'bamboo_block', None), (0, 3, 2, 'bamboo_block', None), (0, 3, 3, 'yellow_banner', {'rotation': '0'})]
                + [(dx, -3, 1, 'yellow_carpet', None) for dx in (-2, -1, 0, 1, 2)],
                [(dx, dz, 'smooth_sandstone', {}) for dx in range(-3, 4) for dz in range(-3, 4) if abs(dx) == abs(dz)])
        furnish(2, [(dx, dz, 1, 'jungle_fence', {'east': 'false', 'north': 'false', 'south': 'false', 'west': 'false', 'waterlogged': 'false'}) for dx, dz in ((-3, 3), (3, 3), (3, -3), (-3, -3))]
                + [(dx, dz, 2, 'jungle_fence', {'east': 'false', 'north': 'false', 'south': 'false', 'west': 'false', 'waterlogged': 'false'}) for dx, dz in ((-3, 3), (3, 3), (3, -3), (-3, -3))]
                + [(0, -3, 1, 'white_wool', None), (1, -3, 1, 'white_wool', None), (-1, -3, 1, 'white_wool', None)]
                + [(0, 3, 1, 'target', {'power': '0'})],
                [(dx, dz, 'white_wool', {}) for dx in (-1, 0, 1) for dz in (-1, 0, 1)])
    elif school == 'lumen':
        # Floor 1: the chapel, pews facing an altar. Floor 2: the infirmary, beds and a candle-lit table.
        pews = [(dx, dz, 1, 'quartz_stairs', {'facing': 'north', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'}) for dx in (-3, -2, 2, 3) for dz in (0, 2)]
        furnish(1, pews + [(0, -3, 1, 'quartz_slab', {'type': 'bottom', 'waterlogged': 'false'}), (0, -3, 2, 'white_candle', {'candles': '4', 'lit': 'true', 'waterlogged': 'false'}),
                           (-1, -3, 1, 'lantern', {'hanging': 'false', 'waterlogged': 'false'}), (1, -3, 1, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})],
                [(0, dz, 'white_carpet', {}) for dz in range(-3, 4)] and [(0, dz, 'smooth_quartz', {}) for dz in range(-3, 4)])
        furnish(2, [(-3, 2, 1, 'white_bed', {'facing': 'south', 'occupied': 'false', 'part': 'foot'}), (-3, 3, 1, 'white_bed', {'facing': 'south', 'occupied': 'false', 'part': 'head'})]
                + [(3, 0, 1, 'brewing_stand', {'has_bottle_0': 'false', 'has_bottle_1': 'false', 'has_bottle_2': 'false'}), (2, 0, 1, 'white_candle', {'candles': '2', 'lit': 'true', 'waterlogged': 'false'}),
                   (3, 2, 1, 'cauldron', None), (3, -2, 1, 'flower_pot', None)],
                [(dx, dz, 'smooth_quartz', {}) for dx in range(-3, 4) for dz in range(-3, 4) if (dx + dz) % 2 == 0])
    elif school == 'umbra':
        # Floor 1: the crypt, sarcophagi of deepslate with soul fire. Floor 2: the cells, iron bars and chains.
        furnish(1, [(dx, dz, 1, 'deepslate_brick_slab', {'type': 'bottom', 'waterlogged': 'false'}) for dx in (-3, -2) for dz in (-3, -2, -1)]
                + [(dx, dz, 1, 'deepslate_brick_slab', {'type': 'bottom', 'waterlogged': 'false'}) for dx in (2, 3) for dz in (1, 2, 3)]
                + [(0, 0, 1, 'soul_campfire', {'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false', 'facing': 'north'}),
                   (-3, 3, 1, 'skeleton_skull', {'rotation': '4'}), (3, -3, 1, 'wither_skeleton_skull', {'rotation': '12'}),
                   (0, 3, 1, 'black_candle', {'candles': '3', 'lit': 'true', 'waterlogged': 'false'})],
                [(dx, dz, 'sculk', {}) for dx in range(-3, 4) for dz in range(-3, 4) if (dx * 5 + dz * 3) % 4 == 0])
        furnish(2, [(dx, -3, dy, 'iron_bars', {'east': 'false', 'north': 'false', 'south': 'false', 'west': 'false', 'waterlogged': 'false'}) for dx in (-2, -1, 1, 2) for dy in (1, 2)]
                + [(dx, 3, dy, 'iron_bars', {'east': 'false', 'north': 'false', 'south': 'false', 'west': 'false', 'waterlogged': 'false'}) for dx in (-2, -1, 1, 2) for dy in (1, 2)]
                + [(0, 0, 1, 'cauldron', None), (2, 0, 1, 'black_candle', {'candles': '2', 'lit': 'true', 'waterlogged': 'false'})],
                [(dx, dz, 'polished_blackstone', {}) for dx in range(-3, 4) for dz in range(-3, 4) if (dx + dz) % 2 == 1])

    if levels > 4 and school == 'terra':
        # Floor 3: the canopy loft, moss and hanging blossoms under the roots of the school.
        furnish(3, [(dx, dz, 1, 'moss_carpet', None) for dx in range(-3, 4) for dz in (-3, 3)]
                + [(dx, dz, 1, 'flowering_azalea', None) for dx, dz in ((-3, 0), (3, 0), (0, -3))]
                + [(0, 0, 1, 'bee_nest', {'facing': 'south', 'honey_level': '0'}), (0, 3, 1, 'beehive', {'facing': 'north', 'honey_level': '0'})],
                [(dx, dz, 'rooted_dirt', {}) for dx in range(-3, 4) for dz in range(-3, 4) if abs(dx) + abs(dz) == 3])
    if school == 'aer':
        # Floor 3: the observatory. Floor 4: the bell loft, note blocks hung like wind chimes.
        furnish(3, [(0, 0, 1, 'cartography_table', None), (-3, 0, 1, 'lectern', {'facing': 'east', 'has_book': 'false', 'powered': 'false'}),
                    (3, 0, 1, 'lectern', {'facing': 'west', 'has_book': 'false', 'powered': 'false'})]
                + [(dx, dz, 1, 'glass_pane', {'east': 'false', 'north': 'false', 'south': 'false', 'west': 'false', 'waterlogged': 'false'}) for dx, dz in ((-3, -3), (3, -3), (3, 3))],
                [(dx, dz, 'light_gray_concrete', {}) for dx in range(-3, 4) for dz in range(-3, 4) if abs(dx) == 3 or abs(dz) == 3])
        furnish(4, [(dx, dz, 3, 'chain', {'axis': 'y', 'waterlogged': 'false'}) for dx, dz in ((-2, -2), (2, -2), (-2, 2), (0, 0))]
                + [(dx, dz, 2, 'note_block', {'instrument': 'chime', 'note': '12', 'powered': 'false'}) for dx, dz in ((-2, -2), (2, -2), (-2, 2), (0, 0))],
                [(dx, dz, 'bamboo_planks', {}) for dx in range(-3, 4) for dz in range(-3, 4) if (dx + dz) % 2 == 0])
    if school == 'umbra':
        # Floor 3: the ossuary, bone blocks and skulls under a ring of soul lanterns.
        furnish(3, [(dx, dz, 1, 'bone_block', {'axis': 'y'}) for dx, dz in ((-3, -3), (3, -3), (-3, 3), (3, 3))]
                + [(dx, dz, 2, 'skeleton_skull', {'rotation': '8'}) for dx, dz in ((-3, -3), (3, -3), (-3, 3), (3, 3))]
                + [(dx, 0, 1, 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'}) for dx in (-3, 3)]
                + [(0, 0, 1, 'cauldron', None)],
                [(dx, dz, 'bone_block', {'axis': 'y'}) for dx in range(-3, 4) for dz in range(-3, 4) if abs(dx) == abs(dz) and dx != 0])


# --- Each school's own silhouette (owner decision, 2026-12-06) -----------------------------------
SCHOOL_EXTRA_HEIGHT = {'arcanum': 8, 'ignis': 8, 'terra': 10, 'aer': 16, 'lumen': 12, 'umbra': 14}


def _exterior(t, school, cx, fy, cz, levels):
    """Builds what makes a tower's outline its school's own, outside the 11x11 shell and above the
    roof: the shell, stairs, floors and the beacon's column stay as they are."""
    roof = LEVEL_HEIGHT * levels  # y above fy of the roof floor
    door_east = school == 'arcanum'
    rng = random.Random('tower-' + school)

    def clear_path(dx, dz):
        """The way from the island's rim to the door is kept free."""
        return (dx >= 5 and abs(dz) <= 2) if door_east else (dz >= 5 and abs(dx) <= 2)

    def put(dx, dy, dz, name, props=None):
        x, y, z = cx + dx, fy + dy, cz + dz
        if 0 <= x < t.size[0] and 0 <= y < t.size[1] and 0 <= z < t.size[2] and not (dy <= 4 and clear_path(dx, dz)):
            t.set((x, y, z), name, props)

    def column(dx, dz, y0, y1, name, props=None):
        for y in range(y0, y1 + 1):
            put(dx, y, dz, name, props)

    def disc(r, dy, name, props=None, hole=0, inner=0):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                d = math.hypot(dx, dz)
                if inner <= d <= r + 0.3 and not (abs(dx) <= hole and abs(dz) <= hole):
                    put(dx, dy, dz, name, props)

    def ring(r, dy, name, props=None):
        disc(r, dy, name, props, inner=r - 0.9)

    leaf = {'persistent': 'true', 'distance': '7', 'waterlogged': 'false'}
    wall = {'east': 'none', 'north': 'none', 'south': 'none', 'up': 'true', 'waterlogged': 'false', 'west': 'none'}
    if school == 'arcanum':
        # A stepped plinth of deepslate tiles round the foot, four pinnacles at the corners, each crowned with amethyst, and crystals floating round the roof.
        for j, half in ((1, 8), (2, 7), (3, 6)):
            for dx in range(-half, half + 1):
                for dz in range(-half, half + 1):
                    if max(abs(dx), abs(dz)) > 5:
                        put(dx, j, dz, 'deepslate_tiles' if (dx + dz) % 2 else 'polished_deepslate')
        for sx in (-1, 1):
            for sz in (-1, 1):
                column(6 * sx, 6 * sz, 4, roof + 4, 'deepslate_bricks')
                put(6 * sx, roof + 5, 6 * sz, 'amethyst_block')
                put(6 * sx, roof + 6, 6 * sz, 'amethyst_cluster', {'facing': 'up', 'waterlogged': 'false'})
        for k in range(6):
            a = k * math.pi / 3
            dx, dz = round(8 * math.cos(a)), round(8 * math.sin(a))
            put(dx, roof + 6 + (k % 2) * 2, dz, 'amethyst_block')
            put(dx, roof + 7 + (k % 2) * 2, dz, 'budding_amethyst')
    elif school == 'ignis':
        # A volcano's fort: a sloped base of blackstone round the tower, four corner turrets with
        # embers on top, and a crown of chimneys on the roof.
        for j, half in ((1, 8), (2, 8), (3, 7), (4, 7), (5, 6)):
            for dx in range(-half, half + 1):
                for dz in range(-half, half + 1):
                    if max(abs(dx), abs(dz)) > 5 and not (half == 8 and abs(dx) == 8 and abs(dz) == 8):
                        put(dx, j, dz, 'blackstone' if (dx + dz + j) % 3 else 'gilded_blackstone')
        for sx in (-1, 1):
            for sz in (-1, 1):
                for ox in (-1, 0, 1):
                    for oz in (-1, 0, 1):
                        if abs(ox) == 1 or abs(oz) == 1:
                            column(9 * sx + ox, 9 * sz + oz, 1, roof - 2, 'red_nether_bricks')
                column(9 * sx, 9 * sz, 1, roof - 2, 'magma_block')
                put(9 * sx, roof - 1, 9 * sz, 'shroomlight')
        for dx, dz in ((-4, -4), (4, -4), (-4, 4), (4, 4)):
            column(dx, dz, roof + 1, roof + 3, 'red_nether_bricks')
            put(dx, roof + 4, dz, 'campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'true', 'waterlogged': 'false'})
    elif school == 'terra':
        # A great tree: roots spreading over the island, a bark-stripped trunk, and a canopy of leaves.
        for k, (rx, rz) in enumerate(((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1))):
            if (rx, rz) == (0, 1):
                continue  # the door's way
            for step in range(6, 11):
                drop = max(0, (step - 6) // 2)
                dx, dz = rx * step, rz * step
                put(dx, 1 - drop + 1, dz, 'mangrove_roots')
                put(dx, 1 - drop, dz, 'muddy_mangrove_roots', {'axis': 'y'})
        for dx in range(-5, 6):
            for dz in range(-5, 6):
                if max(abs(dx), abs(dz)) == 6 and abs(dx) + abs(dz) >= 9:
                    column(dx, dz, 1, roof + 1, 'stripped_oak_log', {'axis': 'y'})
        for dx in range(-9, 10):
            for dz in range(-9, 10):
                for dy in range(2, 8):
                    d = math.hypot(dx, dz) / 9.0
                    h = (dy - 2 - 2.5) / 3.5
                    if d * d + h * h <= 1.0 and not (abs(dx) <= 1 and abs(dz) <= 1):
                        if rng.random() < 0.93:
                            put(dx, roof + dy, dz, 'oak_leaves' if (dx + dz + dy) % 5 else 'azalea_leaves', leaf)
        for dx, dz in ((-5, -5), (5, 5), (-5, 5), (5, -5), (0, -7)):
            column(dx, dz, roof + 1, roof + 1, 'cherry_leaves', {'persistent': 'true', 'distance': '7', 'waterlogged': 'false'})
    elif school == 'aer':
        # A slender needle: a balcony on every level, a lightning mast, and rings of glass round it.
        for level in range(1, levels):
            y = LEVEL_HEIGHT * level
            for dx in range(-2, 3):
                for dz in (6, 7):
                    pass
            for sx, sz in ((1, 0), (-1, 0), (0, -1)):
                for along in range(-2, 3):
                    for out in (6, 7):
                        px = sx * out if sx else along
                        pz = sz * out if sz else along
                        put(px, y, pz, 'smooth_sandstone' if out == 6 else 'cut_sandstone_slab', {'type': 'top', 'waterlogged': 'false'} if out == 7 else None)
                        if out == 7:
                            put(px, y + 1, pz, 'birch_fence', {'east': 'false', 'north': 'false', 'south': 'false', 'west': 'false', 'waterlogged': 'false'})
        column(0, 0, roof + 3, roof + 10, 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
        for k, r in enumerate((4, 5, 4)):
            ring(r, roof + 6 + k * 3, 'white_stained_glass' if k % 2 == 0 else 'light_blue_stained_glass')
        for sx in (-1, 1):
            for sz in (-1, 1):
                column(6 * sx, 6 * sz, 1, roof + 2, 'birch_planks')
                put(6 * sx, roof + 3, 6 * sz, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
    elif school == 'lumen':
        # A cathedral: flying pillars along the sides, pinnacles at the corners, a halo of light above.
        for side in (-1, 1):
            for z in (-3, 0, 3):
                column(6 * side, z, 1, roof + 2, 'quartz_pillar', {'axis': 'y'})
                put(6 * side, roof + 3, z, 'quartz_slab', {'type': 'bottom', 'waterlogged': 'false'})
        for sx in (-1, 1):
            for sz in (-1, 1):
                column(6 * sx, 6 * sz, 1, roof + 6, 'quartz_pillar', {'axis': 'y'})
                put(6 * sx, roof + 7, 6 * sz, 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
        ring(7, roof + 9, 'sea_lantern')
        # The nave: a gabled hall against the north wall, with tall windows and a pitched roof.
        for dx in range(-4, 5):
            for dz in range(-12, -5):
                for dy in range(1, 9):
                    edge = abs(dx) == 4 or dz in (-12, -6)
                    if edge:
                        window = dy in (3, 4, 5) and dx % 2 == 0 and abs(dx) < 4
                        put(dx, dy, dz, 'white_stained_glass' if window else 'quartz_bricks')
                    elif dy == 8:
                        put(dx, dy, dz, 'quartz_slab', {'type': 'bottom', 'waterlogged': 'false'})
        for k in range(5):
            for dz in range(-12, -5):
                put(-4 + k, 9 + k, dz, 'smooth_quartz_stairs', {'facing': 'east', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
                put(4 - k, 9 + k, dz, 'smooth_quartz_stairs', {'facing': 'west', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
        for dz in (-5, 5):
            for dx in range(-2, 3):
                put(dx, roof + 1, dz, 'white_stained_glass', None)
    elif school == 'umbra':
        # A broken, thorned keep: spikes of obsidian and amethyst round it, rubble in its crown, a dead crater at its foot.
        for k in range(14):
            a = rng.random() * math.tau
            r = rng.randint(7, 12)
            dx, dz = round(r * math.cos(a)), round(r * math.sin(a))
            if clear_path(dx, dz):
                continue
            h = rng.randint(4, 12)
            for y in range(1, h + 1):
                shift = y // 4
                put(dx + (shift if dx > 0 else -shift), y, dz, 'obsidian' if y < h else 'crying_obsidian')
            put(dx, h + 1, dz, 'amethyst_cluster', {'facing': 'up', 'waterlogged': 'false'})
        disc(7, 0, 'soul_soil', inner=6)
        for k in range(40):
            a = rng.random() * math.tau
            r = rng.uniform(6.0, 8.5)
            dx, dz = round(r * math.cos(a)), round(r * math.sin(a))
            if clear_path(dx, dz) or max(abs(dx), abs(dz)) <= 5:
                continue
            column(dx, dz, 1, rng.randint(2, 7), 'deepslate' if k % 3 else 'blackstone')
        for k in range(10):
            dx, dz = rng.randint(-5, 5), rng.randint(-5, 5)
            if max(abs(dx), abs(dz)) == 5:
                put(dx, roof + 1, dz, 'air')
        for dx, dz in ((-5, -5), (5, -5), (-5, 5), (5, 5)):
            column(dx, dz, roof + 2, roof + 5, 'deepslate_brick_wall', wall)
            put(dx, roof + 6, dz, 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})


def school_arcanum():
    levels = SCHOOL_LEVELS['arcanum']
    master_level = levels - 1
    size = (SCHOOL_SIZE[0], SCHOOL_CENTER[1] + LEVEL_HEIGHT * levels + 3 + SCHOOL_EXTRA_HEIGHT['arcanum'], SCHOOL_SIZE[2])
    t = Template(size)
    cx, fy, cz = SCHOOL_CENTER
    top = size[1] - 1
    # The island: an upside-down cone of blackstone with a deepslate rim, and clear air above it,
    # so whatever stood there before (a floating plant island) is gone.
    radii = [SCHOOL_RADIUS, 42, 39, 35, 30, 24, 17, 10, 5]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(SCHOOL_SIZE[0]):
            for z in range(SCHOOL_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d <= radius + 0.5:
                    if depth == 0:
                        block = 'deepslate_tiles' if d > SCHOOL_RADIUS - 1.5 else 'polished_blackstone_bricks'
                    else:
                        block = 'blackstone'
                    t.set((x, y, z), block)
                    if depth == 0:
                        for above in range(fy + 1, top + 1):
                            t.set((x, above, z), 'air')
    # A purple path from the rim (east, toward the bridge) to the tower door.
    for x in range(cx + TOWER_HALF + 1, SCHOOL_SIZE[0]):
        for z in (cz - 1, cz, cz + 1):
            if math.hypot(x - cx, z - cz) <= SCHOOL_RADIUS + 0.5:
                t.set((x, fy, z), 'purple_concrete')
    # The tower shell: basement under the island top, ground and three floors, and the roof floor.
    bottom = fy - LEVEL_HEIGHT
    roof = fy + LEVEL_HEIGHT * levels
    for y in range(bottom, roof + 1):
        for dx in range(-TOWER_HALF, TOWER_HALF + 1):
            for dz in range(-TOWER_HALF, TOWER_HALF + 1):
                pos = (cx + dx, y, cz + dz)
                edge = abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF
                corner = abs(dx) == TOWER_HALF and abs(dz) == TOWER_HALF
                is_floor = (y - bottom) % LEVEL_HEIGHT == 0
                if corner:
                    t.set(pos, *TOWER_CORNER)
                elif edge:
                    # Purple glass windows in the middle of each wall, one level up from each floor.
                    window = (y - bottom) % LEVEL_HEIGHT == 2 and max(abs(dx), abs(dz)) == TOWER_HALF \
                        and min(abs(dx), abs(dz)) <= 1 and y > fy
                    t.set(pos, 'purple_stained_glass' if window else TOWER_WALL)
                elif is_floor:
                    t.set(pos, TOWER_FLOOR)
                else:
                    t.set(pos, 'air')
    # Lights set into every floor, away from the stairs.
    for level in range(-1, levels + 1):
        y = fy + LEVEL_HEIGHT * level
        for dx, dz in [(-2, 2), (2, -2), (2, 2)]:
            t.set((cx + dx, y, cz + dz), 'pearlescent_froglight', {'axis': 'y'})
    # The spiral staircase: each run climbs one level along the next wall, one block per step, so
    # it is walked without jumping. Its fifth step takes the place of a floor block above, and the
    # floor above is opened over the first four.
    for level in range(-1, levels):
        base = fy + LEVEL_HEIGHT * level
        for step, (dx, dz, facing) in enumerate(_stair_run(level)):
            t.set((cx + dx, base + 1 + step, cz + dz), 'deepslate_brick_stairs',
                  {'facing': facing, 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
            if step < 4:
                t.set((cx + dx, base + LEVEL_HEIGHT, cz + dz), 'air')
    # The door in the east wall, toward the bridge. A wooden door: players open it, the school's
    # creatures cannot.
    for y, half in ((fy + 1, 'lower'), (fy + 2, 'upper')):
        t.set((cx + TOWER_HALF, y, cz), 'dark_oak_door',
              {'facing': 'west', 'half': half, 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    # Basement: the vault room, with the school vault the school key opens (M7c).
    t.set((cx, fy - LEVEL_HEIGHT + 1, cz), 'magicboom:school_vault')
    # Ground floor: the entrance hall, with two braziers and the school's banners.
    g = fy + 1
    t.set((cx + 3, g, cz - 3), 'soul_campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx + 3, g, cz + 3), 'soul_campfire', {'facing': 'south', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz - 1), 'magicboom:banner_arcanum', {'facing': 'east'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz + 1), 'magicboom:banner_arcanum', {'facing': 'east'})
    # Floor 1: the study hall, with bookshelves along the south wall and two lecterns.
    s = fy + LEVEL_HEIGHT + 1
    for dx in range(-3, 4):
        for up in range(2):
            t.set((cx + dx, s + up, cz + TOWER_HALF - 1), 'bookshelf')
    t.set((cx, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    t.set((cx - 2, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    # Floor 2: the training room, with target blocks on the west wall.
    r = fy + 2 * LEVEL_HEIGHT + 1
    for dz in (-2, 0, 2):
        t.set((cx - TOWER_HALF + 1, r + 1, cz + dz), 'target', {'power': '0'})
    # Floor 3: the master's chamber, with the master and the quest board.
    m = fy + master_level * LEVEL_HEIGHT + 1
    t.marker((cx, m, cz), 'magicboom:master_arcanum')
    t.set((cx + 1, m, cz - TOWER_HALF + 1), 'magicboom:quest_board', {'facing': 'south'})
    # Roof: a parapet, and a purple beacon beam from the middle.
    p = roof + 1
    for dx in range(-TOWER_HALF, TOWER_HALF + 1):
        for dz in range(-TOWER_HALF, TOWER_HALF + 1):
            if abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF:
                t.set((cx + dx, p, cz + dz), 'deepslate_brick_wall',
                      {'east': 'none', 'north': 'none', 'south': 'none', 'up': 'true', 'waterlogged': 'false', 'west': 'none'})
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            t.set((cx + dx, roof, cz + dz), 'iron_block')
    t.set((cx, p, cz), 'beacon')
    t.set((cx, p + 1, cz), 'purple_stained_glass')
    _exterior(t, 'arcanum', cx, fy, cz, levels)
    _grounds.build(t, 'arcanum', cx, fy, cz)
    return t


# --- Ignis school (SchoolSite.java) -------------------------------------------------------------

IGNIS_TOWER_WALL = 'red_terracotta'
IGNIS_TOWER_BAND = 'red_concrete'
IGNIS_TOWER_CORNER = 'polished_blackstone'
IGNIS_TOWER_FLOOR = 'polished_blackstone_bricks'


def school_ignis():
    levels = SCHOOL_LEVELS['ignis']
    master_level = levels - 1
    size = (SCHOOL_SIZE[0], SCHOOL_CENTER[1] + LEVEL_HEIGHT * levels + 3 + SCHOOL_EXTRA_HEIGHT['ignis'], SCHOOL_SIZE[2])
    """The Ignis island and tower (docs/world.md section 5.1, M8): the same six-level 11x11 tower
    as Arcanum, in crimson. Its south door ends the short red path from the diagonal bridge's
    landing on the south-west rim; the roof's beacon beam is red."""
    t = Template(size)
    cx, fy, cz = SCHOOL_CENTER
    top = size[1] - 1
    # The island: an upside-down cone of blackstone with a deepslate rim, and clear air above it,
    # so whatever stood there before (a floating plant island) is gone.
    radii = [SCHOOL_RADIUS, 42, 39, 35, 30, 24, 17, 10, 5]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(SCHOOL_SIZE[0]):
            for z in range(SCHOOL_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d <= radius + 0.5:
                    if depth == 0:
                        block = 'deepslate_tiles' if d > SCHOOL_RADIUS - 1.5 else 'polished_blackstone_bricks'
                    else:
                        block = 'blackstone'
                    t.set((x, y, z), block)
                    if depth == 0:
                        for above in range(fy + 1, top + 1):
                            t.set((x, above, z), 'air')
    # The short red path from the bridge's landing on the south-west rim (8, 27) to the tower's
    # south door: a 3-wide run south from the door, then west to the landing.
    for x in range(cx - 1, cx + 2):
        for z in range(cz + TOWER_HALF + 1, 28):
            t.set((x, fy, z), 'red_concrete')
    for x in range(8, cx + 2):
        for z in range(25, 28):
            t.set((x, fy, z), 'red_concrete')
    # The tower shell: basement under the island top, ground and three floors, and the roof floor.
    bottom = fy - LEVEL_HEIGHT
    roof = fy + LEVEL_HEIGHT * levels
    for y in range(bottom, roof + 1):
        for dx in range(-TOWER_HALF, TOWER_HALF + 1):
            for dz in range(-TOWER_HALF, TOWER_HALF + 1):
                pos = (cx + dx, y, cz + dz)
                edge = abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF
                corner = abs(dx) == TOWER_HALF and abs(dz) == TOWER_HALF
                is_floor = (y - bottom) % LEVEL_HEIGHT == 0
                if corner:
                    t.set(pos, IGNIS_TOWER_CORNER)
                elif edge:
                    # Red glass windows in the middle of each wall, one level up from each floor,
                    # with a red concrete band under them.
                    middle = max(abs(dx), abs(dz)) == TOWER_HALF and min(abs(dx), abs(dz)) <= 1 and y > fy
                    window = (y - bottom) % LEVEL_HEIGHT == 2 and middle
                    band = (y - bottom) % LEVEL_HEIGHT == 1 and middle
                    block = IGNIS_TOWER_WALL
                    if window:
                        block = 'red_stained_glass'
                    elif band:
                        block = IGNIS_TOWER_BAND
                    t.set(pos, block)
                elif is_floor:
                    t.set(pos, IGNIS_TOWER_FLOOR)
                else:
                    t.set(pos, 'air')
    # Magma-block accents set into the north wall, one pair per level.
    for level in range(-1, levels):
        y = fy + LEVEL_HEIGHT * level + 1
        for dx in (-2, 2):
            t.set((cx + dx, y, cz - TOWER_HALF), 'magma_block')
    # Lights set into every floor, away from the stairs.
    for level in range(-1, levels + 1):
        y = fy + LEVEL_HEIGHT * level
        for dx, dz in [(-2, 2), (2, -2), (2, 2)]:
            t.set((cx + dx, y, cz + dz), 'shroomlight')
    # The spiral staircase: each run climbs one level along the next wall, one block per step, so
    # it is walked without jumping. Its fifth step takes the place of a floor block above, and the
    # floor above is opened over the first four.
    for level in range(-1, levels):
        base = fy + LEVEL_HEIGHT * level
        for step, (dx, dz, facing) in enumerate(_stair_run(level)):
            t.set((cx + dx, base + 1 + step, cz + dz), 'deepslate_brick_stairs',
                  {'facing': facing, 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
            if step < 4:
                t.set((cx + dx, base + LEVEL_HEIGHT, cz + dz), 'air')
    # The door in the south wall, toward the red path and the bridge. A wooden door: players open
    # it, the school's creatures cannot.
    for y, half in ((fy + 1, 'lower'), (fy + 2, 'upper')):
        t.set((cx, y, cz + TOWER_HALF), 'dark_oak_door',
              {'facing': 'north', 'half': half, 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    # Basement: the vault room, with the school vault the school key opens.
    t.set((cx, fy - LEVEL_HEIGHT + 1, cz), 'magicboom:school_vault')
    # Ground floor: the entrance hall, with two braziers and the school's banners.
    g = fy + 1
    t.set((cx + 3, g, cz - 3), 'campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx + 3, g, cz + 3), 'campfire', {'facing': 'south', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz - 1), 'red_wall_banner', {'facing': 'east'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz + 1), 'red_wall_banner', {'facing': 'east'})
    # Floor 1: the study hall, with bookshelves along the south wall and two lecterns.
    s = fy + LEVEL_HEIGHT + 1
    for dx in range(-3, 4):
        for up in range(2):
            t.set((cx + dx, s + up, cz + TOWER_HALF - 1), 'bookshelf')
    t.set((cx, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    t.set((cx - 2, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    # Floor 2: the training room, with target blocks on the west wall.
    r = fy + 2 * LEVEL_HEIGHT + 1
    for dz in (-2, 0, 2):
        t.set((cx - TOWER_HALF + 1, r + 1, cz + dz), 'target', {'power': '0'})
    # Floor 3: the master's chamber, with the master and the quest board.
    m = fy + master_level * LEVEL_HEIGHT + 1
    t.marker((cx, m, cz), 'magicboom:master_ignis')
    t.set((cx + 1, m, cz - TOWER_HALF + 1), 'magicboom:quest_board', {'facing': 'south'})
    # Roof: a parapet, and a red beacon beam from the middle.
    p = roof + 1
    for dx in range(-TOWER_HALF, TOWER_HALF + 1):
        for dz in range(-TOWER_HALF, TOWER_HALF + 1):
            if abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF:
                t.set((cx + dx, p, cz + dz), 'red_nether_brick_wall',
                      {'east': 'none', 'north': 'none', 'south': 'none', 'up': 'true', 'waterlogged': 'false', 'west': 'none'})
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            t.set((cx + dx, roof, cz + dz), 'iron_block')
    t.set((cx, p, cz), 'beacon')
    t.set((cx, p + 1, cz), 'red_stained_glass')
    _flavor(t, 'ignis', cx, fy, cz, levels)
    _exterior(t, 'ignis', cx, fy, cz, levels)
    _grounds.build(t, 'ignis', cx, fy, cz)
    return t


def _bridge(length, middle='purple_concrete', side='deepslate_tiles', wall='polished_deepslate'):
    """A 3-wide bridge running along x: deck, low walls, and a soul lantern every eight blocks."""
    t = Template((length, 3, 5))
    for x in range(length):
        # The deck: the school's color down the middle, its side material on either side.
        t.set((x, 0, 2), middle)
        t.set((x, 0, 1), side)
        t.set((x, 0, 3), side)
        for z in (1, 2, 3):
            t.set((x, 1, z), 'air')
            t.set((x, 2, z), 'air')
        # Low walls on both sides, with a soul lantern every eight blocks.
        for z in (0, 4):
            t.set((x, 0, z), wall)
            t.set((x, 1, z), wall)
            if x % 8 == 4:
                t.set((x, 2, z), 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})
    return t


# --- Arcanum arena (ArenaSite.java) ------------------------------------------------------------

ARENA_SIZE = (37, 14, 37)
ARENA_CENTER = (18, 8, 18)  # the arena floor's middle block
ARENA_ISLAND_RADIUS = 18
ARENA_FLOOR_RADIUS = 12
ARENA_WALL_OUTER = 15
ARENA_WALL_HEIGHT = 3
ARENA_BRIDGE_LENGTH = 8  # from the arena island's rim (x -141) to the school island's (x -125)


def arena_arcanum():
    """The Arcanum arena (docs/combat.md section 1): a round floor 25 across inside walls three
    high whose top is the spectators' ledge, six pillars for cover, one arch east toward the bridge
    with the altar just inside it, and stairs up to the ledge beside the arch."""
    t = Template(ARENA_SIZE)
    cx, fy, cz = ARENA_CENTER
    top = ARENA_SIZE[1] - 1
    radii = [ARENA_ISLAND_RADIUS, 17, 16, 14, 12, 10, 8, 5, 2]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(ARENA_SIZE[0]):
            for z in range(ARENA_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d > radius + 0.5:
                    continue
                if depth > 0:
                    t.set((x, y, z), 'blackstone')
                    continue
                if d > ARENA_WALL_OUTER:
                    floor = 'deepslate_tiles'
                elif d > ARENA_FLOOR_RADIUS + 0.5:
                    floor = 'polished_deepslate'
                elif abs(d - 6) < 0.5:
                    floor = 'amethyst_block'
                else:
                    floor = 'purpur_block'
                t.set((x, y, z), floor)
                for above in range(fy + 1, top + 1):
                    t.set((x, above, z), 'air')
                # The wall ring: deepslate bricks up to the ledge, the top course polished.
                if ARENA_FLOOR_RADIUS + 0.5 < d <= ARENA_WALL_OUTER:
                    for up in range(1, ARENA_WALL_HEIGHT + 1):
                        t.set((x, fy + up, z), 'polished_deepslate' if up == ARENA_WALL_HEIGHT else 'deepslate_bricks')
    # Lights set into the floor ring.
    for dx, dz in [(0, 6), (0, -6), (-6, 0)]:
        t.set((cx + dx, fy, cz + dz), 'pearlescent_froglight', {'axis': 'y'})
    # The arch: a 3-wide, 2-high opening through the east wall; the top course is its lintel.
    for x in range(cx + ARENA_FLOOR_RADIUS + 1, cx + ARENA_WALL_OUTER + 1):
        for dz in (-1, 0, 1):
            for up in (1, 2):
                t.set((x, fy + up, cz + dz), 'air')
            t.set((x, fy, cz + dz), 'purple_concrete')
    # Six pillars for cover, away from the arch, each with a soul lantern on top.
    for angle in (30, 90, 150, 210, 270, 330):
        r = math.radians(angle)
        px, pz = cx + round(math.cos(r) * 9), cz + round(math.sin(r) * 9)
        for up in range(1, ARENA_WALL_HEIGHT + 1):
            t.set((px, fy + up, pz), 'purpur_pillar', {'axis': 'y'})
        t.set((px, fy + ARENA_WALL_HEIGHT + 1, pz), 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # The altar, on the floor just inside the arch.
    t.set((cx + ARENA_FLOOR_RADIUS - 1, fy + 1, cz), 'magicboom:arena_altar')
    # Stairs up to the ledge outside the wall, south of the arch, climbing south.
    for step in range(ARENA_WALL_HEIGHT):
        t.set((cx + ARENA_WALL_OUTER, fy + 1 + step, cz + 2 + step), 'deepslate_brick_stairs',
              {'facing': 'south', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
    return t


def bridge_arena_arcanum():
    return _bridge(ARENA_BRIDGE_LENGTH)


# --- Ignis arena (ArenaSite.java) --------------------------------------------------------------

ARENA_IGNIS_BRIDGE_LENGTH = 23  # from the school island's east rim (x 70) to the arena's west rim (x 101)


def arena_ignis():
    """The Ignis arena (docs/combat.md section 1, M8): the same round floor, walls, ledge, pillars,
    altar, and stairs as Arcanum, in basalt and deepslate with red accents. Its single arch faces
    west, toward the bridge, so the altar is just inside the west opening and the boss appears on
    the east side."""
    t = Template(ARENA_SIZE)
    cx, fy, cz = ARENA_CENTER
    top = ARENA_SIZE[1] - 1
    radii = [ARENA_ISLAND_RADIUS, 17, 16, 14, 12, 10, 8, 5, 2]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(ARENA_SIZE[0]):
            for z in range(ARENA_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d > radius + 0.5:
                    continue
                if depth > 0:
                    t.set((x, y, z), 'blackstone')
                    continue
                if d > ARENA_WALL_OUTER:
                    floor = 'deepslate_tiles'
                elif d > ARENA_FLOOR_RADIUS + 0.5:
                    floor = 'polished_blackstone'
                elif abs(d - 6) < 0.5:
                    floor = 'red_concrete'
                else:
                    floor = 'basalt'
                t.set((x, y, z), floor)
                for above in range(fy + 1, top + 1):
                    t.set((x, above, z), 'air')
                # The wall ring: deepslate bricks up to the ledge, the top course polished.
                if ARENA_FLOOR_RADIUS + 0.5 < d <= ARENA_WALL_OUTER:
                    for up in range(1, ARENA_WALL_HEIGHT + 1):
                        t.set((x, fy + up, z), 'polished_blackstone' if up == ARENA_WALL_HEIGHT else 'deepslate_bricks')
    # Lights set into the floor ring, away from the arch.
    for dx, dz in [(0, 6), (0, -6), (6, 0)]:
        t.set((cx + dx, fy, cz + dz), 'shroomlight')
    # The arch: a 3-wide, 2-high opening through the west wall; the top course is its lintel.
    for x in range(cx - ARENA_WALL_OUTER, cx - ARENA_FLOOR_RADIUS):
        for dz in (-1, 0, 1):
            for up in (1, 2):
                t.set((x, fy + up, cz + dz), 'air')
            t.set((x, fy, cz + dz), 'red_concrete')
    # Six pillars for cover, away from the arch, each with a soul lantern on top.
    for angle in (30, 90, 150, 210, 270, 330):
        r = math.radians(angle)
        px, pz = cx + round(math.cos(r) * 9), cz + round(math.sin(r) * 9)
        for up in range(1, ARENA_WALL_HEIGHT + 1):
            t.set((px, fy + up, pz), 'polished_blackstone')
        t.set((px, fy + ARENA_WALL_HEIGHT + 1, pz), 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # The altar, on the floor just inside the arch.
    t.set((cx - ARENA_FLOOR_RADIUS + 1, fy + 1, cz), 'magicboom:arena_altar')
    # Stairs up to the ledge outside the wall, south of the arch, climbing south.
    for step in range(ARENA_WALL_HEIGHT):
        t.set((cx - ARENA_WALL_OUTER, fy + 1 + step, cz + 2 + step), 'deepslate_brick_stairs',
              {'facing': 'south', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
    return t


def bridge_arena_ignis():
    return _bridge(ARENA_IGNIS_BRIDGE_LENGTH, middle='red_concrete', side='blackstone', wall='polished_blackstone')


# --- Terra (SchoolSite.java, ArenaSite.java) ----------------------------------------------------
TERRA_TOWER_WALL = 'mossy_stone_bricks'
TERRA_TOWER_BAND = 'green_concrete'
TERRA_TOWER_CORNER = 'stripped_oak_log'
TERRA_TOWER_FLOOR = 'stone_bricks'
TERRA_BRIDGE_LENGTH = 79  # from the hub's green path end (x 17) to the island's west rim (x 95)
TERRA_ARENA_BRIDGE_LENGTH = 8  # from the school island's east rim (x 125) to the arena's west rim (x 141)


def school_terra():
    levels = SCHOOL_LEVELS['terra']
    master_level = levels - 1
    size = (SCHOOL_SIZE[0], SCHOOL_CENTER[1] + LEVEL_HEIGHT * levels + 3 + SCHOOL_EXTRA_HEIGHT['terra'], SCHOOL_SIZE[2])
    """The Terra island and tower (docs/world.md section 5.1, M8): the same six-level 11x11 tower as
    Arcanum, in moss and stone. Its south door ends the green path from the bridge's landing on the
    west rim; the roof's beacon beam is green."""
    t = Template(size)
    cx, fy, cz = SCHOOL_CENTER
    top = size[1] - 1
    # The island: an upside-down cone of stone with a mossy rim, and clear air above it,
    # so whatever stood there before (a floating plant island) is gone.
    radii = [SCHOOL_RADIUS, 42, 39, 35, 30, 24, 17, 10, 5]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(SCHOOL_SIZE[0]):
            for z in range(SCHOOL_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d <= radius + 0.5:
                    if depth == 0:
                        block = 'mossy_cobblestone' if d > SCHOOL_RADIUS - 1.5 else 'grass_block'
                    else:
                        block = 'stone'
                    t.set((x, y, z), block)
                    if depth == 0:
                        for above in range(fy + 1, top + 1):
                            t.set((x, above, z), 'air')
    # The green path from the bridge's landing on the west rim (1, 15) to the tower's south door:
    # a 3-wide run down the rim's inside, then east along the south side to the door.
    for x in range(1, 4):
        for z in range(14, 24):
            if math.hypot(x - cx, z - cz) <= SCHOOL_RADIUS + 0.5:
                t.set((x, fy, z), 'green_concrete')
    for x in range(3, cx + 2):
        for z in range(21, 24):
            if math.hypot(x - cx, z - cz) <= SCHOOL_RADIUS + 0.5:
                t.set((x, fy, z), 'green_concrete')
    # The tower shell: basement under the island top, ground and three floors, and the roof floor.
    bottom = fy - LEVEL_HEIGHT
    roof = fy + LEVEL_HEIGHT * levels
    for y in range(bottom, roof + 1):
        for dx in range(-TOWER_HALF, TOWER_HALF + 1):
            for dz in range(-TOWER_HALF, TOWER_HALF + 1):
                pos = (cx + dx, y, cz + dz)
                edge = abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF
                corner = abs(dx) == TOWER_HALF and abs(dz) == TOWER_HALF
                is_floor = (y - bottom) % LEVEL_HEIGHT == 0
                if corner:
                    t.set(pos, TERRA_TOWER_CORNER)
                elif edge:
                    # Red glass windows in the middle of each wall, one level up from each floor,
                    # with a green concrete band under them.
                    middle = max(abs(dx), abs(dz)) == TOWER_HALF and min(abs(dx), abs(dz)) <= 1 and y > fy
                    window = (y - bottom) % LEVEL_HEIGHT == 2 and middle
                    band = (y - bottom) % LEVEL_HEIGHT == 1 and middle
                    block = TERRA_TOWER_WALL
                    if window:
                        block = 'green_stained_glass'
                    elif band:
                        block = TERRA_TOWER_BAND
                    t.set(pos, block)
                elif is_floor:
                    t.set(pos, TERRA_TOWER_FLOOR)
                else:
                    t.set(pos, 'air')
    # Moss-block accents set into the north wall, one pair per level.
    for level in range(-1, levels):
        y = fy + LEVEL_HEIGHT * level + 1
        for dx in (-2, 2):
            t.set((cx + dx, y, cz - TOWER_HALF), 'moss_block')
    # Lights set into every floor, away from the stairs.
    for level in range(-1, levels + 1):
        y = fy + LEVEL_HEIGHT * level
        for dx, dz in [(-2, 2), (2, -2), (2, 2)]:
            t.set((cx + dx, y, cz + dz), 'shroomlight')
    # The spiral staircase: each run climbs one level along the next wall, one block per step, so
    # it is walked without jumping. Its fifth step takes the place of a floor block above, and the
    # floor above is opened over the first four.
    for level in range(-1, levels):
        base = fy + LEVEL_HEIGHT * level
        for step, (dx, dz, facing) in enumerate(_stair_run(level)):
            t.set((cx + dx, base + 1 + step, cz + dz), 'deepslate_brick_stairs',
                  {'facing': facing, 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
            if step < 4:
                t.set((cx + dx, base + LEVEL_HEIGHT, cz + dz), 'air')
    # The door in the south wall, toward the green path and the bridge. A wooden door: players open
    # it, the school's creatures cannot.
    for y, half in ((fy + 1, 'lower'), (fy + 2, 'upper')):
        t.set((cx, y, cz + TOWER_HALF), 'oak_door',
              {'facing': 'north', 'half': half, 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    # Basement: the vault room, with the school vault the school key opens.
    t.set((cx, fy - LEVEL_HEIGHT + 1, cz), 'magicboom:school_vault')
    # Ground floor: the entrance hall, with two braziers and the school's banners.
    g = fy + 1
    t.set((cx + 3, g, cz - 3), 'campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx + 3, g, cz + 3), 'campfire', {'facing': 'south', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz - 1), 'green_wall_banner', {'facing': 'east'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz + 1), 'green_wall_banner', {'facing': 'east'})
    # Floor 1: the study hall, with bookshelves along the south wall and two lecterns.
    s = fy + LEVEL_HEIGHT + 1
    for dx in range(-3, 4):
        for up in range(2):
            t.set((cx + dx, s + up, cz + TOWER_HALF - 1), 'bookshelf')
    t.set((cx, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    t.set((cx - 2, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    # Floor 2: the training room, with target blocks on the west wall.
    r = fy + 2 * LEVEL_HEIGHT + 1
    for dz in (-2, 0, 2):
        t.set((cx - TOWER_HALF + 1, r + 1, cz + dz), 'target', {'power': '0'})
    # Floor 3: the master's chamber, with the master and the quest board.
    m = fy + master_level * LEVEL_HEIGHT + 1
    t.marker((cx, m, cz), 'magicboom:master_terra')
    t.set((cx + 1, m, cz - TOWER_HALF + 1), 'magicboom:quest_board', {'facing': 'south'})
    # Roof: a parapet, and a green beacon beam from the middle.
    p = roof + 1
    for dx in range(-TOWER_HALF, TOWER_HALF + 1):
        for dz in range(-TOWER_HALF, TOWER_HALF + 1):
            if abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF:
                t.set((cx + dx, p, cz + dz), 'mossy_stone_brick_wall',
                      {'east': 'none', 'north': 'none', 'south': 'none', 'up': 'true', 'waterlogged': 'false', 'west': 'none'})
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            t.set((cx + dx, roof, cz + dz), 'iron_block')
    t.set((cx, p, cz), 'beacon')
    t.set((cx, p + 1, cz), 'green_stained_glass')
    _flavor(t, 'terra', cx, fy, cz, levels)
    _exterior(t, 'terra', cx, fy, cz, levels)
    _grounds.build(t, 'terra', cx, fy, cz)
    return t


def arena_terra():
    """The Terra arena (docs/combat.md section 1, M8): the same round floor, walls, ledge, pillars,
    altar, and stairs as the others, in moss and stone with green accents. Its single arch faces
    west, toward the bridge, so the altar is just inside the west opening and the boss appears on
    the east side."""
    t = Template(ARENA_SIZE)
    cx, fy, cz = ARENA_CENTER
    top = ARENA_SIZE[1] - 1
    radii = [ARENA_ISLAND_RADIUS, 17, 16, 14, 12, 10, 8, 5, 2]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(ARENA_SIZE[0]):
            for z in range(ARENA_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d > radius + 0.5:
                    continue
                if depth > 0:
                    t.set((x, y, z), 'stone')
                    continue
                if d > ARENA_WALL_OUTER:
                    floor = 'mossy_cobblestone'
                elif d > ARENA_FLOOR_RADIUS + 0.5:
                    floor = 'stone_bricks'
                elif abs(d - 6) < 0.5:
                    floor = 'green_concrete'
                else:
                    floor = 'moss_block'
                t.set((x, y, z), floor)
                for above in range(fy + 1, top + 1):
                    t.set((x, above, z), 'air')
                # The wall ring: deepslate bricks up to the ledge, the top course polished.
                if ARENA_FLOOR_RADIUS + 0.5 < d <= ARENA_WALL_OUTER:
                    for up in range(1, ARENA_WALL_HEIGHT + 1):
                        t.set((x, fy + up, z), 'stone_bricks' if up == ARENA_WALL_HEIGHT else 'mossy_stone_bricks')
    # Lights set into the floor ring, away from the arch.
    for dx, dz in [(0, 6), (0, -6), (6, 0)]:
        t.set((cx + dx, fy, cz + dz), 'shroomlight')
    # The arch: a 3-wide, 2-high opening through the west wall; the top course is its lintel.
    for x in range(cx - ARENA_WALL_OUTER, cx - ARENA_FLOOR_RADIUS):
        for dz in (-1, 0, 1):
            for up in (1, 2):
                t.set((x, fy + up, cz + dz), 'air')
            t.set((x, fy, cz + dz), 'green_concrete')
    # Six pillars for cover, away from the arch, each with a soul lantern on top.
    for angle in (30, 90, 150, 210, 270, 330):
        r = math.radians(angle)
        px, pz = cx + round(math.cos(r) * 9), cz + round(math.sin(r) * 9)
        for up in range(1, ARENA_WALL_HEIGHT + 1):
            t.set((px, fy + up, pz), 'stone_bricks')
        t.set((px, fy + ARENA_WALL_HEIGHT + 1, pz), 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # The altar, on the floor just inside the arch.
    t.set((cx - ARENA_FLOOR_RADIUS + 1, fy + 1, cz), 'magicboom:arena_altar')
    # Stairs up to the ledge outside the wall, south of the arch, climbing south.
    for step in range(ARENA_WALL_HEIGHT):
        t.set((cx - ARENA_WALL_OUTER, fy + 1 + step, cz + 2 + step), 'stone_brick_stairs',
              {'facing': 'south', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
    return t


def bridge_arena_terra():
    return _bridge(TERRA_ARENA_BRIDGE_LENGTH, middle='green_concrete', side='mossy_stone_bricks', wall='mossy_cobblestone')


# --- Aer (SchoolSite.java, ArenaSite.java) ------------------------------------------------------
AER_TOWER_WALL = 'smooth_sandstone'
AER_TOWER_BAND = 'yellow_concrete'
AER_TOWER_CORNER = 'chiseled_quartz_block'
AER_TOWER_FLOOR = 'quartz_bricks'
ARENA_AER_BRIDGE_LENGTH = 23  # from the school island's east rim (x 70) to the arena's west rim (x 101)


def school_aer():
    levels = SCHOOL_LEVELS['aer']
    master_level = levels - 1
    size = (SCHOOL_SIZE[0], SCHOOL_CENTER[1] + LEVEL_HEIGHT * levels + 3 + SCHOOL_EXTRA_HEIGHT['aer'], SCHOOL_SIZE[2])
    """The Aer island and tower (docs/world.md section 5.1, M8): the same six-level 11x11 tower as
    Arcanum, in sandstone and quartz. Its south door ends the yellow path from the diagonal
    bridge's landing on the north-west rim; the roof's beacon beam is yellow."""
    t = Template(size)
    cx, fy, cz = SCHOOL_CENTER
    top = size[1] - 1
    # The island: an upside-down cone of blackstone with a deepslate rim, and clear air above it,
    # so whatever stood there before (a floating plant island) is gone.
    radii = [SCHOOL_RADIUS, 42, 39, 35, 30, 24, 17, 10, 5]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(SCHOOL_SIZE[0]):
            for z in range(SCHOOL_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d <= radius + 0.5:
                    if depth == 0:
                        block = 'cut_sandstone' if d > SCHOOL_RADIUS - 1.5 else 'quartz_bricks'
                    else:
                        block = 'sandstone'
                    t.set((x, y, z), block)
                    if depth == 0:
                        for above in range(fy + 1, top + 1):
                            t.set((x, above, z), 'air')
    # The yellow path from the bridge's landing on the north-west rim (8, 3) to the tower's south
    # door: a 3-wide run down the island's west side, then east along its south side to the door.
    for x in range(7, 10):
        for z in range(3, 25):
            if math.hypot(x - cx, z - cz) <= SCHOOL_RADIUS + 0.5:
                t.set((x, fy, z), 'yellow_concrete')
    for x in range(7, cx + 2):
        for z in range(22, 25):
            if math.hypot(x - cx, z - cz) <= SCHOOL_RADIUS + 0.5:
                t.set((x, fy, z), 'yellow_concrete')
    for x in range(cx - 1, cx + 2):
        for z in range(cz + TOWER_HALF + 1, 22):
            t.set((x, fy, z), 'yellow_concrete')
    # The tower shell: basement under the island top, ground and three floors, and the roof floor.
    bottom = fy - LEVEL_HEIGHT
    roof = fy + LEVEL_HEIGHT * levels
    for y in range(bottom, roof + 1):
        for dx in range(-TOWER_HALF, TOWER_HALF + 1):
            for dz in range(-TOWER_HALF, TOWER_HALF + 1):
                pos = (cx + dx, y, cz + dz)
                edge = abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF
                corner = abs(dx) == TOWER_HALF and abs(dz) == TOWER_HALF
                is_floor = (y - bottom) % LEVEL_HEIGHT == 0
                if corner:
                    t.set(pos, AER_TOWER_CORNER)
                elif edge:
                    # Red glass windows in the middle of each wall, one level up from each floor,
                    # with a red concrete band under them.
                    middle = max(abs(dx), abs(dz)) == TOWER_HALF and min(abs(dx), abs(dz)) <= 1 and y > fy
                    window = (y - bottom) % LEVEL_HEIGHT == 2 and middle
                    band = (y - bottom) % LEVEL_HEIGHT == 1 and middle
                    block = AER_TOWER_WALL
                    if window:
                        block = 'yellow_stained_glass'
                    elif band:
                        block = AER_TOWER_BAND
                    t.set(pos, block)
                elif is_floor:
                    t.set(pos, AER_TOWER_FLOOR)
                else:
                    t.set(pos, 'air')
    # Gold-block accents set into the north wall, one pair per level.
    for level in range(-1, levels):
        y = fy + LEVEL_HEIGHT * level + 1
        for dx in (-2, 2):
            t.set((cx + dx, y, cz - TOWER_HALF), 'gold_block')
    # Lights set into every floor, away from the stairs.
    for level in range(-1, levels + 1):
        y = fy + LEVEL_HEIGHT * level
        for dx, dz in [(-2, 2), (2, -2), (2, 2)]:
            t.set((cx + dx, y, cz + dz), 'shroomlight')
    # The spiral staircase: each run climbs one level along the next wall, one block per step, so
    # it is walked without jumping. Its fifth step takes the place of a floor block above, and the
    # floor above is opened over the first four.
    for level in range(-1, levels):
        base = fy + LEVEL_HEIGHT * level
        for step, (dx, dz, facing) in enumerate(_stair_run(level)):
            t.set((cx + dx, base + 1 + step, cz + dz), 'deepslate_brick_stairs',
                  {'facing': facing, 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
            if step < 4:
                t.set((cx + dx, base + LEVEL_HEIGHT, cz + dz), 'air')
    # The door in the south wall, toward the red path and the bridge. A wooden door: players open
    # it, the school's creatures cannot.
    for y, half in ((fy + 1, 'lower'), (fy + 2, 'upper')):
        t.set((cx, y, cz + TOWER_HALF), 'birch_door',
              {'facing': 'north', 'half': half, 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    # Basement: the vault room, with the school vault the school key opens.
    t.set((cx, fy - LEVEL_HEIGHT + 1, cz), 'magicboom:school_vault')
    # Ground floor: the entrance hall, with two braziers and the school's banners.
    g = fy + 1
    t.set((cx + 3, g, cz - 3), 'campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx + 3, g, cz + 3), 'campfire', {'facing': 'south', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz - 1), 'yellow_wall_banner', {'facing': 'east'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz + 1), 'yellow_wall_banner', {'facing': 'east'})
    # Floor 1: the study hall, with bookshelves along the south wall and two lecterns.
    s = fy + LEVEL_HEIGHT + 1
    for dx in range(-3, 4):
        for up in range(2):
            t.set((cx + dx, s + up, cz + TOWER_HALF - 1), 'bookshelf')
    t.set((cx, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    t.set((cx - 2, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    # Floor 2: the training room, with target blocks on the west wall.
    r = fy + 2 * LEVEL_HEIGHT + 1
    for dz in (-2, 0, 2):
        t.set((cx - TOWER_HALF + 1, r + 1, cz + dz), 'target', {'power': '0'})
    # Floor 3: the master's chamber, with the master and the quest board.
    m = fy + master_level * LEVEL_HEIGHT + 1
    t.marker((cx, m, cz), 'magicboom:master_aer')
    t.set((cx + 1, m, cz - TOWER_HALF + 1), 'magicboom:quest_board', {'facing': 'south'})
    # Roof: a parapet, and a yellow beacon beam from the middle.
    p = roof + 1
    for dx in range(-TOWER_HALF, TOWER_HALF + 1):
        for dz in range(-TOWER_HALF, TOWER_HALF + 1):
            if abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF:
                t.set((cx + dx, p, cz + dz), 'sandstone_wall',
                      {'east': 'none', 'north': 'none', 'south': 'none', 'up': 'true', 'waterlogged': 'false', 'west': 'none'})
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            t.set((cx + dx, roof, cz + dz), 'iron_block')
    t.set((cx, p, cz), 'beacon')
    t.set((cx, p + 1, cz), 'yellow_stained_glass')
    _flavor(t, 'aer', cx, fy, cz, levels)
    _exterior(t, 'aer', cx, fy, cz, levels)
    _grounds.build(t, 'aer', cx, fy, cz)
    return t


def arena_aer():
    """The Aer arena (docs/combat.md section 1, M8): the same round floor, walls, ledge, pillars,
    altar, and stairs as the others, in quartz and sandstone with yellow accents. Its single arch
    faces west, toward the bridge, so the altar is just inside the west opening and the boss
    appears on the east side."""
    t = Template(ARENA_SIZE)
    cx, fy, cz = ARENA_CENTER
    top = ARENA_SIZE[1] - 1
    radii = [ARENA_ISLAND_RADIUS, 17, 16, 14, 12, 10, 8, 5, 2]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(ARENA_SIZE[0]):
            for z in range(ARENA_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d > radius + 0.5:
                    continue
                if depth > 0:
                    t.set((x, y, z), 'sandstone')
                    continue
                if d > ARENA_WALL_OUTER:
                    floor = 'cut_sandstone'
                elif d > ARENA_FLOOR_RADIUS + 0.5:
                    floor = 'quartz_bricks'
                elif abs(d - 6) < 0.5:
                    floor = 'yellow_concrete'
                else:
                    floor = 'quartz_block'
                t.set((x, y, z), floor)
                for above in range(fy + 1, top + 1):
                    t.set((x, above, z), 'air')
                # The wall ring: deepslate bricks up to the ledge, the top course polished.
                if ARENA_FLOOR_RADIUS + 0.5 < d <= ARENA_WALL_OUTER:
                    for up in range(1, ARENA_WALL_HEIGHT + 1):
                        t.set((x, fy + up, z), 'quartz_bricks' if up == ARENA_WALL_HEIGHT else 'smooth_sandstone')
    # Lights set into the floor ring, away from the arch.
    for dx, dz in [(0, 6), (0, -6), (6, 0)]:
        t.set((cx + dx, fy, cz + dz), 'shroomlight')
    # The arch: a 3-wide, 2-high opening through the west wall; the top course is its lintel.
    for x in range(cx - ARENA_WALL_OUTER, cx - ARENA_FLOOR_RADIUS):
        for dz in (-1, 0, 1):
            for up in (1, 2):
                t.set((x, fy + up, cz + dz), 'air')
            t.set((x, fy, cz + dz), 'yellow_concrete')
    # Six pillars for cover, away from the arch, each with a soul lantern on top.
    for angle in (30, 90, 150, 210, 270, 330):
        r = math.radians(angle)
        px, pz = cx + round(math.cos(r) * 9), cz + round(math.sin(r) * 9)
        for up in range(1, ARENA_WALL_HEIGHT + 1):
            t.set((px, fy + up, pz), 'quartz_bricks')
        t.set((px, fy + ARENA_WALL_HEIGHT + 1, pz), 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # The altar, on the floor just inside the arch.
    t.set((cx - ARENA_FLOOR_RADIUS + 1, fy + 1, cz), 'magicboom:arena_altar')
    # Stairs up to the ledge outside the wall, south of the arch, climbing south.
    for step in range(ARENA_WALL_HEIGHT):
        t.set((cx - ARENA_WALL_OUTER, fy + 1 + step, cz + 2 + step), 'quartz_stairs',
              {'facing': 'south', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
    return t


def bridge_arena_aer():
    return _bridge(ARENA_AER_BRIDGE_LENGTH, middle='yellow_concrete', side='sandstone', wall='quartz_bricks')


# --- Lumen (SchoolSite.java, ArenaSite.java) -----------------------------------------------------
LUMEN_TOWER_WALL = 'smooth_quartz'
LUMEN_TOWER_BAND = 'white_concrete'
LUMEN_TOWER_CORNER = 'chiseled_quartz_block'
LUMEN_TOWER_FLOOR = 'quartz_bricks'
ARENA_LUMEN_BRIDGE_LENGTH = 23  # from the school island's west rim (x -70) to the arena's east rim (x -101)


def school_lumen():
    levels = SCHOOL_LEVELS['lumen']
    master_level = levels - 1
    size = (SCHOOL_SIZE[0], SCHOOL_CENTER[1] + LEVEL_HEIGHT * levels + 3 + SCHOOL_EXTRA_HEIGHT['lumen'], SCHOOL_SIZE[2])
    """The Lumen island and tower (docs/world.md section 5.1, M8): the same six-level 11x11 tower as
    Arcanum, in quartz and calcite. Its south door ends the white path from the diagonal bridge's
    landing on the north-east rim; the roof's beacon beam is white."""
    t = Template(size)
    cx, fy, cz = SCHOOL_CENTER
    top = size[1] - 1
    # The island: an upside-down cone of blackstone with a deepslate rim, and clear air above it,
    # so whatever stood there before (a floating plant island) is gone.
    radii = [SCHOOL_RADIUS, 42, 39, 35, 30, 24, 17, 10, 5]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(SCHOOL_SIZE[0]):
            for z in range(SCHOOL_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d <= radius + 0.5:
                    if depth == 0:
                        block = 'smooth_quartz' if d > SCHOOL_RADIUS - 1.5 else 'quartz_bricks'
                    else:
                        block = 'calcite'
                    t.set((x, y, z), block)
                    if depth == 0:
                        for above in range(fy + 1, top + 1):
                            t.set((x, above, z), 'air')
    # The white path from the bridge's landing on the north-east rim (22, 3) to the tower's south
    # door: a 3-wide run down the island's east side, then west along its south side to the door.
    for x in range(21, 24):
        for z in range(3, 25):
            if math.hypot(x - cx, z - cz) <= SCHOOL_RADIUS + 0.5:
                t.set((x, fy, z), 'white_concrete')
    for x in range(cx - 1, 24):
        for z in range(22, 25):
            if math.hypot(x - cx, z - cz) <= SCHOOL_RADIUS + 0.5:
                t.set((x, fy, z), 'white_concrete')
    for x in range(cx - 1, cx + 2):
        for z in range(cz + TOWER_HALF + 1, 22):
            t.set((x, fy, z), 'white_concrete')
    # The tower shell: basement under the island top, ground and three floors, and the roof floor.
    bottom = fy - LEVEL_HEIGHT
    roof = fy + LEVEL_HEIGHT * levels
    for y in range(bottom, roof + 1):
        for dx in range(-TOWER_HALF, TOWER_HALF + 1):
            for dz in range(-TOWER_HALF, TOWER_HALF + 1):
                pos = (cx + dx, y, cz + dz)
                edge = abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF
                corner = abs(dx) == TOWER_HALF and abs(dz) == TOWER_HALF
                is_floor = (y - bottom) % LEVEL_HEIGHT == 0
                if corner:
                    t.set(pos, LUMEN_TOWER_CORNER)
                elif edge:
                    # Red glass windows in the middle of each wall, one level up from each floor,
                    # with a red concrete band under them.
                    middle = max(abs(dx), abs(dz)) == TOWER_HALF and min(abs(dx), abs(dz)) <= 1 and y > fy
                    window = (y - bottom) % LEVEL_HEIGHT == 2 and middle
                    band = (y - bottom) % LEVEL_HEIGHT == 1 and middle
                    block = LUMEN_TOWER_WALL
                    if window:
                        block = 'white_stained_glass'
                    elif band:
                        block = LUMEN_TOWER_BAND
                    t.set(pos, block)
                elif is_floor:
                    t.set(pos, LUMEN_TOWER_FLOOR)
                else:
                    t.set(pos, 'air')
    # Sea-lantern accents set into the north wall, one pair per level.
    for level in range(-1, levels):
        y = fy + LEVEL_HEIGHT * level + 1
        for dx in (-2, 2):
            t.set((cx + dx, y, cz - TOWER_HALF), 'sea_lantern')
    # Lights set into every floor, away from the stairs.
    for level in range(-1, levels + 1):
        y = fy + LEVEL_HEIGHT * level
        for dx, dz in [(-2, 2), (2, -2), (2, 2)]:
            t.set((cx + dx, y, cz + dz), 'shroomlight')
    # The spiral staircase: each run climbs one level along the next wall, one block per step, so
    # it is walked without jumping. Its fifth step takes the place of a floor block above, and the
    # floor above is opened over the first four.
    for level in range(-1, levels):
        base = fy + LEVEL_HEIGHT * level
        for step, (dx, dz, facing) in enumerate(_stair_run(level)):
            t.set((cx + dx, base + 1 + step, cz + dz), 'deepslate_brick_stairs',
                  {'facing': facing, 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
            if step < 4:
                t.set((cx + dx, base + LEVEL_HEIGHT, cz + dz), 'air')
    # The door in the south wall, toward the red path and the bridge. A wooden door: players open
    # it, the school's creatures cannot.
    for y, half in ((fy + 1, 'lower'), (fy + 2, 'upper')):
        t.set((cx, y, cz + TOWER_HALF), 'birch_door',
              {'facing': 'north', 'half': half, 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    # Basement: the vault room, with the school vault the school key opens.
    t.set((cx, fy - LEVEL_HEIGHT + 1, cz), 'magicboom:school_vault')
    # Ground floor: the entrance hall, with two braziers and the school's banners.
    g = fy + 1
    t.set((cx + 3, g, cz - 3), 'campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx + 3, g, cz + 3), 'campfire', {'facing': 'south', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz - 1), 'white_wall_banner', {'facing': 'east'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz + 1), 'white_wall_banner', {'facing': 'east'})
    # Floor 1: the study hall, with bookshelves along the south wall and two lecterns.
    s = fy + LEVEL_HEIGHT + 1
    for dx in range(-3, 4):
        for up in range(2):
            t.set((cx + dx, s + up, cz + TOWER_HALF - 1), 'bookshelf')
    t.set((cx, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    t.set((cx - 2, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    # Floor 2: the training room, with target blocks on the west wall.
    r = fy + 2 * LEVEL_HEIGHT + 1
    for dz in (-2, 0, 2):
        t.set((cx - TOWER_HALF + 1, r + 1, cz + dz), 'target', {'power': '0'})
    # Floor 3: the master's chamber, with the master and the quest board.
    m = fy + master_level * LEVEL_HEIGHT + 1
    t.marker((cx, m, cz), 'magicboom:master_lumen')
    t.set((cx + 1, m, cz - TOWER_HALF + 1), 'magicboom:quest_board', {'facing': 'south'})
    # Roof: a parapet, and a white beacon beam from the middle.
    p = roof + 1
    for dx in range(-TOWER_HALF, TOWER_HALF + 1):
        for dz in range(-TOWER_HALF, TOWER_HALF + 1):
            if abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF:
                t.set((cx + dx, p, cz + dz), 'quartz_wall',
                      {'east': 'none', 'north': 'none', 'south': 'none', 'up': 'true', 'waterlogged': 'false', 'west': 'none'})
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            t.set((cx + dx, roof, cz + dz), 'iron_block')
    t.set((cx, p, cz), 'beacon')
    t.set((cx, p + 1, cz), 'white_stained_glass')
    _flavor(t, 'lumen', cx, fy, cz, levels)
    _exterior(t, 'lumen', cx, fy, cz, levels)
    _grounds.build(t, 'lumen', cx, fy, cz)
    return t


def arena_lumen():
    """The Lumen arena (docs/combat.md section 1, M8): the same round floor, walls, ledge, pillars,
    altar, and stairs as Arcanum, in quartz and calcite with white accents. Its single arch faces
    east, toward the bridge, so the altar is just inside the east opening and the boss appears on
    the west side."""
    t = Template(ARENA_SIZE)
    cx, fy, cz = ARENA_CENTER
    top = ARENA_SIZE[1] - 1
    radii = [ARENA_ISLAND_RADIUS, 17, 16, 14, 12, 10, 8, 5, 2]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(ARENA_SIZE[0]):
            for z in range(ARENA_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d > radius + 0.5:
                    continue
                if depth > 0:
                    t.set((x, y, z), 'blackstone')
                    continue
                if d > ARENA_WALL_OUTER:
                    floor = 'deepslate_tiles'
                elif d > ARENA_FLOOR_RADIUS + 0.5:
                    floor = 'smooth_quartz'
                elif abs(d - 6) < 0.5:
                    floor = 'white_concrete'
                else:
                    floor = 'calcite'
                t.set((x, y, z), floor)
                for above in range(fy + 1, top + 1):
                    t.set((x, above, z), 'air')
                # The wall ring: deepslate bricks up to the ledge, the top course polished.
                if ARENA_FLOOR_RADIUS + 0.5 < d <= ARENA_WALL_OUTER:
                    for up in range(1, ARENA_WALL_HEIGHT + 1):
                        t.set((x, fy + up, z), 'smooth_quartz' if up == ARENA_WALL_HEIGHT else 'quartz_bricks')
    # Lights set into the floor ring.
    for dx, dz in [(0, 6), (0, -6), (-6, 0)]:
        t.set((cx + dx, fy, cz + dz), 'pearlescent_froglight', {'axis': 'y'})
    # The arch: a 3-wide, 2-high opening through the east wall; the top course is its lintel.
    for x in range(cx + ARENA_FLOOR_RADIUS + 1, cx + ARENA_WALL_OUTER + 1):
        for dz in (-1, 0, 1):
            for up in (1, 2):
                t.set((x, fy + up, cz + dz), 'air')
            t.set((x, fy, cz + dz), 'white_concrete')
    # Six pillars for cover, away from the arch, each with a soul lantern on top.
    for angle in (30, 90, 150, 210, 270, 330):
        r = math.radians(angle)
        px, pz = cx + round(math.cos(r) * 9), cz + round(math.sin(r) * 9)
        for up in range(1, ARENA_WALL_HEIGHT + 1):
            t.set((px, fy + up, pz), 'quartz_pillar', {'axis': 'y'})
        t.set((px, fy + ARENA_WALL_HEIGHT + 1, pz), 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # The altar, on the floor just inside the arch.
    t.set((cx + ARENA_FLOOR_RADIUS - 1, fy + 1, cz), 'magicboom:arena_altar')
    # Stairs up to the ledge outside the wall, south of the arch, climbing south.
    for step in range(ARENA_WALL_HEIGHT):
        t.set((cx + ARENA_WALL_OUTER, fy + 1 + step, cz + 2 + step), 'quartz_stairs',
              {'facing': 'south', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
    return t


def bridge_arena_lumen():
    return _bridge(ARENA_LUMEN_BRIDGE_LENGTH, middle='white_concrete', side='calcite', wall='quartz_bricks')


# --- Umbra (SchoolSite.java, ArenaSite.java) -----------------------------------------------------
UMBRA_TOWER_WALL = 'deepslate_bricks'
UMBRA_TOWER_BAND = 'black_concrete'
UMBRA_TOWER_CORNER = 'polished_blackstone'
UMBRA_TOWER_FLOOR = 'polished_deepslate'
ARENA_UMBRA_BRIDGE_LENGTH = 23  # from the school island's west rim (x -70) to the arena's east rim (x -101)


def school_umbra():
    levels = SCHOOL_LEVELS['umbra']
    master_level = levels - 1
    size = (SCHOOL_SIZE[0], SCHOOL_CENTER[1] + LEVEL_HEIGHT * levels + 3 + SCHOOL_EXTRA_HEIGHT['umbra'], SCHOOL_SIZE[2])
    """The Umbra island and tower (docs/world.md section 5.1, M8): the same six-level 11x11 tower as
    Arcanum, in deepslate and blackstone. Its south door ends the black path from the diagonal
    bridge's landing on the south-east rim; the roof's beacon beam is violet."""
    t = Template(size)
    cx, fy, cz = SCHOOL_CENTER
    top = size[1] - 1
    # The island: an upside-down cone of blackstone with a deepslate rim, and clear air above it,
    # so whatever stood there before (a floating plant island) is gone.
    radii = [SCHOOL_RADIUS, 42, 39, 35, 30, 24, 17, 10, 5]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(SCHOOL_SIZE[0]):
            for z in range(SCHOOL_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d <= radius + 0.5:
                    if depth == 0:
                        block = 'deepslate_tiles' if d > SCHOOL_RADIUS - 1.5 else 'polished_deepslate'
                    else:
                        block = 'blackstone'
                    t.set((x, y, z), block)
                    if depth == 0:
                        for above in range(fy + 1, top + 1):
                            t.set((x, above, z), 'air')
    # The black path from the bridge's landing on the south-east rim (22, 27) to the tower's south
    # door: a 3-wide run south from the door, then east to the landing.
    for x in range(cx - 1, cx + 2):
        for z in range(cz + TOWER_HALF + 1, 28):
            t.set((x, fy, z), 'black_concrete')
    for x in range(cx - 1, 23):
        for z in range(25, 28):
            t.set((x, fy, z), 'black_concrete')
    # The tower shell: basement under the island top, ground and three floors, and the roof floor.
    bottom = fy - LEVEL_HEIGHT
    roof = fy + LEVEL_HEIGHT * levels
    for y in range(bottom, roof + 1):
        for dx in range(-TOWER_HALF, TOWER_HALF + 1):
            for dz in range(-TOWER_HALF, TOWER_HALF + 1):
                pos = (cx + dx, y, cz + dz)
                edge = abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF
                corner = abs(dx) == TOWER_HALF and abs(dz) == TOWER_HALF
                is_floor = (y - bottom) % LEVEL_HEIGHT == 0
                if corner:
                    t.set(pos, UMBRA_TOWER_CORNER)
                elif edge:
                    # Red glass windows in the middle of each wall, one level up from each floor,
                    # with a red concrete band under them.
                    middle = max(abs(dx), abs(dz)) == TOWER_HALF and min(abs(dx), abs(dz)) <= 1 and y > fy
                    window = (y - bottom) % LEVEL_HEIGHT == 2 and middle
                    band = (y - bottom) % LEVEL_HEIGHT == 1 and middle
                    block = UMBRA_TOWER_WALL
                    if window:
                        block = 'purple_stained_glass'
                    elif band:
                        block = UMBRA_TOWER_BAND
                    t.set(pos, block)
                elif is_floor:
                    t.set(pos, UMBRA_TOWER_FLOOR)
                else:
                    t.set(pos, 'air')
    # Crying-obsidian accents set into the north wall, one pair per level.
    for level in range(-1, levels):
        y = fy + LEVEL_HEIGHT * level + 1
        for dx in (-2, 2):
            t.set((cx + dx, y, cz - TOWER_HALF), 'crying_obsidian')
    # Lights set into every floor, away from the stairs.
    for level in range(-1, levels + 1):
        y = fy + LEVEL_HEIGHT * level
        for dx, dz in [(-2, 2), (2, -2), (2, 2)]:
            t.set((cx + dx, y, cz + dz), 'shroomlight')
    # The spiral staircase: each run climbs one level along the next wall, one block per step, so
    # it is walked without jumping. Its fifth step takes the place of a floor block above, and the
    # floor above is opened over the first four.
    for level in range(-1, levels):
        base = fy + LEVEL_HEIGHT * level
        for step, (dx, dz, facing) in enumerate(_stair_run(level)):
            t.set((cx + dx, base + 1 + step, cz + dz), 'deepslate_brick_stairs',
                  {'facing': facing, 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
            if step < 4:
                t.set((cx + dx, base + LEVEL_HEIGHT, cz + dz), 'air')
    # The door in the south wall, toward the red path and the bridge. A wooden door: players open
    # it, the school's creatures cannot.
    for y, half in ((fy + 1, 'lower'), (fy + 2, 'upper')):
        t.set((cx, y, cz + TOWER_HALF), 'crimson_door',
              {'facing': 'north', 'half': half, 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    # Basement: the vault room, with the school vault the school key opens.
    t.set((cx, fy - LEVEL_HEIGHT + 1, cz), 'magicboom:school_vault')
    # Ground floor: the entrance hall, with two braziers and the school's banners.
    g = fy + 1
    t.set((cx + 3, g, cz - 3), 'campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx + 3, g, cz + 3), 'campfire', {'facing': 'south', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz - 1), 'black_wall_banner', {'facing': 'east'})
    t.set((cx - TOWER_HALF + 1, g + 2, cz + 1), 'black_wall_banner', {'facing': 'east'})
    # Floor 1: the study hall, with bookshelves along the south wall and two lecterns.
    s = fy + LEVEL_HEIGHT + 1
    for dx in range(-3, 4):
        for up in range(2):
            t.set((cx + dx, s + up, cz + TOWER_HALF - 1), 'bookshelf')
    t.set((cx, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    t.set((cx - 2, s, cz - 1), 'lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    # Floor 2: the training room, with target blocks on the west wall.
    r = fy + 2 * LEVEL_HEIGHT + 1
    for dz in (-2, 0, 2):
        t.set((cx - TOWER_HALF + 1, r + 1, cz + dz), 'target', {'power': '0'})
    # Floor 3: the master's chamber, with the master and the quest board.
    m = fy + master_level * LEVEL_HEIGHT + 1
    t.marker((cx, m, cz), 'magicboom:master_umbra')
    t.set((cx + 1, m, cz - TOWER_HALF + 1), 'magicboom:quest_board', {'facing': 'south'})
    # Roof: a parapet, and a violet beacon beam from the middle.
    p = roof + 1
    for dx in range(-TOWER_HALF, TOWER_HALF + 1):
        for dz in range(-TOWER_HALF, TOWER_HALF + 1):
            if abs(dx) == TOWER_HALF or abs(dz) == TOWER_HALF:
                t.set((cx + dx, p, cz + dz), 'blackstone_wall',
                      {'east': 'none', 'north': 'none', 'south': 'none', 'up': 'true', 'waterlogged': 'false', 'west': 'none'})
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            t.set((cx + dx, roof, cz + dz), 'iron_block')
    t.set((cx, p, cz), 'beacon')
    t.set((cx, p + 1, cz), 'purple_stained_glass')
    _flavor(t, 'umbra', cx, fy, cz, levels)
    _exterior(t, 'umbra', cx, fy, cz, levels)
    _grounds.build(t, 'umbra', cx, fy, cz)
    return t


def arena_umbra():
    """The Umbra arena (docs/combat.md section 1, M8): the same round floor, walls, ledge, pillars,
    altar, and stairs as Arcanum, in blackstone and soul soil with black accents. Its single arch
    faces east, toward the bridge, so the altar is just inside the east opening and the boss
    appears on the west side."""
    t = Template(ARENA_SIZE)
    cx, fy, cz = ARENA_CENTER
    top = ARENA_SIZE[1] - 1
    radii = [ARENA_ISLAND_RADIUS, 17, 16, 14, 12, 10, 8, 5, 2]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(ARENA_SIZE[0]):
            for z in range(ARENA_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d > radius + 0.5:
                    continue
                if depth > 0:
                    t.set((x, y, z), 'blackstone')
                    continue
                if d > ARENA_WALL_OUTER:
                    floor = 'deepslate_tiles'
                elif d > ARENA_FLOOR_RADIUS + 0.5:
                    floor = 'polished_blackstone'
                elif abs(d - 6) < 0.5:
                    floor = 'black_concrete'
                else:
                    floor = 'soul_soil'
                t.set((x, y, z), floor)
                for above in range(fy + 1, top + 1):
                    t.set((x, above, z), 'air')
                # The wall ring: deepslate bricks up to the ledge, the top course polished.
                if ARENA_FLOOR_RADIUS + 0.5 < d <= ARENA_WALL_OUTER:
                    for up in range(1, ARENA_WALL_HEIGHT + 1):
                        t.set((x, fy + up, z), 'polished_blackstone' if up == ARENA_WALL_HEIGHT else 'deepslate_bricks')
    # Lights set into the floor ring.
    for dx, dz in [(0, 6), (0, -6), (-6, 0)]:
        t.set((cx + dx, fy, cz + dz), 'pearlescent_froglight', {'axis': 'y'})
    # The arch: a 3-wide, 2-high opening through the east wall; the top course is its lintel.
    for x in range(cx + ARENA_FLOOR_RADIUS + 1, cx + ARENA_WALL_OUTER + 1):
        for dz in (-1, 0, 1):
            for up in (1, 2):
                t.set((x, fy + up, cz + dz), 'air')
            t.set((x, fy, cz + dz), 'black_concrete')
    # Six pillars for cover, away from the arch, each with a soul lantern on top.
    for angle in (30, 90, 150, 210, 270, 330):
        r = math.radians(angle)
        px, pz = cx + round(math.cos(r) * 9), cz + round(math.sin(r) * 9)
        for up in range(1, ARENA_WALL_HEIGHT + 1):
            t.set((px, fy + up, pz), 'polished_blackstone')
        t.set((px, fy + ARENA_WALL_HEIGHT + 1, pz), 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # The altar, on the floor just inside the arch.
    t.set((cx + ARENA_FLOOR_RADIUS - 1, fy + 1, cz), 'magicboom:arena_altar')
    # Stairs up to the ledge outside the wall, south of the arch, climbing south.
    for step in range(ARENA_WALL_HEIGHT):
        t.set((cx + ARENA_WALL_OUTER, fy + 1 + step, cz + 2 + step), 'deepslate_brick_stairs',
              {'facing': 'south', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
    return t


def bridge_arena_umbra():
    return _bridge(ARENA_UMBRA_BRIDGE_LENGTH, middle='black_concrete', side='blackstone', wall='polished_blackstone')


# --- Forbidden district (ForbiddenDistrict.java) -------------------------------------------------
DISTRICT_SIZE = (21, 10, 21)
DISTRICT_CENTER = (10, 6, 10)  # the platform's middle block, on the island's top
DISTRICT_RADIUS = 10
DISTRICT_BRIDGE_LENGTH = 20  # from the Umbra school's east rim (x -40) to the district's west rim (x -6)


def forbidden_district():
    """The hidden island of the dark pact (docs/world.md section 6): a round blackstone island with
    soul-soil patches, wither roses, and in the middle the 3x3 polished blackstone platform with the
    dark altar and a soul torch on each platform corner."""
    t = Template(DISTRICT_SIZE)
    cx, fy, cz = DISTRICT_CENTER
    radii = [DISTRICT_RADIUS, 9, 8, 6, 4, 2]
    for depth, radius in enumerate(radii):
        y = fy - depth
        for x in range(DISTRICT_SIZE[0]):
            for z in range(DISTRICT_SIZE[2]):
                d = math.hypot(x - cx, z - cz)
                if d <= radius:
                    if depth == 0:
                        block = 'soul_soil' if (x * 7 + z * 3) % 11 == 0 else ('deepslate_bricks' if d > radius - 1.5 else 'blackstone')
                    else:
                        block = 'blackstone' if depth == 1 else 'deepslate'
                    t.set((x, y, z), block)
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            t.set((cx + dx, fy, cz + dz), 'polished_blackstone')
    t.set((cx, fy + 1, cz), 'magicboom:dark_altar', {'charged': 'false'})
    for dx in (-1, 1):
        for dz in (-1, 1):
            t.set((cx + dx, fy + 1, cz + dz), 'soul_torch')
    for x, z in ((4, 10), (16, 7), (7, 16), (13, 15), (10, 3), (15, 11)):
        t.set((x, fy + 1, z), 'wither_rose')
    return t


def bridge_district():
    return _bridge(DISTRICT_BRIDGE_LENGTH, middle='black_concrete', side='blackstone', wall='polished_blackstone')


# --- GameTest area ------------------------------------------------------------------------------

def world_test():
    t = Template((25, 24, 25))
    t.fill((0, 0, 0), (24, 0, 24), 'stone')
    t.fill((0, 1, 0), (24, 23, 24), 'air')
    return t


TEMPLATES = {'black_shrine': black_shrine, 'school_arcanum': school_arcanum,
             'arena_arcanum': arena_arcanum,
             'bridge_arena_arcanum': bridge_arena_arcanum, 'school_ignis': school_ignis,
             'arena_ignis': arena_ignis, 'bridge_arena_ignis': bridge_arena_ignis,
             'forbidden_district': forbidden_district, 'bridge_district': bridge_district,
             'school_umbra': school_umbra, 'arena_umbra': arena_umbra, 'bridge_arena_umbra': bridge_arena_umbra,
             'school_lumen': school_lumen, 'arena_lumen': arena_lumen, 'bridge_arena_lumen': bridge_arena_lumen,
             'school_aer': school_aer, 'arena_aer': arena_aer, 'bridge_arena_aer': bridge_arena_aer,
             'school_terra': school_terra, 'arena_terra': arena_terra,
             'bridge_arena_terra': bridge_arena_terra, 'world_test': world_test}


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
