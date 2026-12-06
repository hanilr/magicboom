"""What stands on each school island besides its tower (owner decision, 2026-12-06): a dormitory, a
storage house, a garden and an open plaza, each in its school's style. Placed by search: every
facility takes the first free spot in one of the four quadrants (the cross of the door's path and the
arena bridge's row stays open). Standard library only; used by structures.py.

The dormitory has bunks of wool, not beds: a bed explodes in the Regnum, where beds do not work.
"""
import math
import random

OPEN = 2          # |dx| or |dz| up to this stays free: the door's path and the bridge's row
REACH = 21.0      # how far from the tower's center a facility's corner may be

STYLE = {
    # wall, corner, roof slab, floor, accent concrete, wool, fence, lantern, ground
    'arcanum': dict(wall='deepslate_bricks', corner='purpur_pillar', roof='deepslate_brick_slab', floor='polished_blackstone_bricks',
                    wool='purple_wool', fence='deepslate_brick_wall', ground='moss_block', glass='purple_stained_glass_pane',
                    lamp='lantern', carpet='purple_carpet', pave='purple_concrete'),
    'ignis': dict(wall='red_terracotta', corner='polished_blackstone', roof='nether_brick_slab', floor='polished_blackstone_bricks',
                  wool='red_wool', fence='nether_brick_fence', ground='netherrack', glass='red_stained_glass_pane',
                  lamp='lantern', carpet='red_carpet', pave='red_concrete'),
    'terra': dict(wall='mossy_stone_bricks', corner='stripped_oak_log', roof='stone_brick_slab', floor='stone_bricks',
                  wool='green_wool', fence='oak_fence', ground='grass_block', glass='green_stained_glass_pane',
                  lamp='lantern', carpet='green_carpet', pave='green_concrete'),
    'aer': dict(wall='smooth_sandstone', corner='chiseled_quartz_block', roof='smooth_sandstone_slab', floor='quartz_bricks',
                wool='yellow_wool', fence='birch_fence', ground='grass_block', glass='yellow_stained_glass_pane',
                lamp='lantern', carpet='yellow_carpet', pave='yellow_concrete'),
    'lumen': dict(wall='smooth_quartz', corner='chiseled_quartz_block', roof='quartz_slab', floor='quartz_bricks',
                  wool='white_wool', fence='birch_fence', ground='grass_block', glass='white_stained_glass_pane',
                  lamp='lantern', carpet='white_carpet', pave='white_concrete'),
    'umbra': dict(wall='deepslate_bricks', corner='polished_blackstone', roof='deepslate_brick_slab', floor='polished_deepslate',
                  wool='black_wool', fence='deepslate_brick_wall', ground='soul_soil', glass='black_stained_glass_pane',
                  lamp='soul_lantern', carpet='black_carpet', pave='black_concrete'),
}

OPPOSITE = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


class Grounds:
    def __init__(self, t, school, cx, fy, cz):
        self.t, self.school, self.cx, self.fy, self.cz = t, school, cx, fy, cz
        self.s = STYLE[school]
        self.rng = random.Random('grounds-' + school)
        self.taken = set()

    # --- Searching ---------------------------------------------------------------------------
    def free(self, x0, x1, z0, z1):
        for x in range(x0 - 1, x1 + 2):
            for z in range(z0 - 1, z1 + 2):
                if (x, z) in self.taken:
                    return False
                for y in range(self.fy + 1, self.fy + 6):
                    block = self.t.blocks.get((x, y, z))
                    if block is not None and block[0] != 'minecraft:air':
                        return False
        for x in (x0, x1):
            for z in (z0, z1):
                if math.hypot(x - self.cx, z - self.cz) > REACH:
                    return False
        return all(abs(x - self.cx) > OPEN for x in (x0, x1)) and all(abs(z - self.cz) > OPEN for z in (z0, z1)) \
            and (x0 - self.cx) * (x1 - self.cx) > 0 and (z0 - self.cz) * (z1 - self.cz) > 0

    def find(self, w, d, swap=True):
        """The first free footprint of w (x) by d (z), as (x0, x1, z0, z1, sx, sz)."""
        shapes = [(w, d)] + ([(d, w)] if swap and w != d else [])
        for sx, sz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            for ww, dd in shapes:
                for near_x in range(OPEN + 1, OPEN + 16):
                    for near_z in range(OPEN + 1, OPEN + 16):
                        x0 = self.cx + near_x * sx if sx > 0 else self.cx - near_x - ww + 1
                        z0 = self.cz + near_z * sz if sz > 0 else self.cz - near_z - dd + 1
                        x1, z1 = x0 + ww - 1, z0 + dd - 1
                        if self.free(x0, x1, z0, z1):
                            return x0, x1, z0, z1, sx, sz
        return None

    def claim(self, x0, x1, z0, z1):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                self.taken.add((x, z))

    # --- Pieces ------------------------------------------------------------------------------
    def hut(self, spot, name):
        x0, x1, z0, z1, sx, sz = spot
        t, s, fy = self.t, self.s, self.fy
        # The door faces the free row (z = center) through the wall nearest it.
        door_z = z0 if sz > 0 else z1
        door_x = (x0 + x1) // 2
        going = 'south' if sz > 0 else 'north'      # the way a person walks in
        back = z1 if sz > 0 else z0
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                edge = x in (x0, x1) or z in (z0, z1)
                corner = x in (x0, x1) and z in (z0, z1)
                t.set((x, fy, z), s['floor'])
                for y in range(fy + 1, fy + 4):
                    if corner:
                        t.set((x, y, z), s['corner'], {'axis': 'y'} if 'pillar' in s['corner'] or 'log' in s['corner'] else None)
                    elif edge:
                        window = y == fy + 2 and ((x in (x0, x1) and (z - z0) in (2,)) or (z == back and abs(x - door_x) == 1))
                        t.set((x, y, z), s['glass'] if window else s['wall'],
                              {'east': 'false', 'north': 'false', 'south': 'false', 'west': 'false', 'waterlogged': 'false'} if window else None)
                    else:
                        t.set((x, y, z), 'air')
                t.set((x, fy + 4, z), s['roof'], {'type': 'bottom', 'waterlogged': 'false'})
        for y, half in ((fy + 1, 'lower'), (fy + 2, 'upper')):
            t.set((door_x, y, door_z), 'dark_oak_door', {'facing': going, 'half': half, 'hinge': 'left', 'open': 'false', 'powered': 'false'})
        t.set((door_x, fy + 3, (z0 + z1) // 2), s['lamp'], {'hanging': 'true', 'waterlogged': 'false'})
        # A lamp over the door on the outside, so the way in is lit at night.
        outside_z = door_z - 1 if sz > 0 else door_z + 1
        t.set((door_x + 1, fy + 3, outside_z), 'lantern', {'hanging': 'false', 'waterlogged': 'false'}) if False else None
        self.claim(x0, x1, z0, z1)
        return dict(x0=x0, x1=x1, z0=z0, z1=z1, back=back, going=going, door_x=door_x, sz=sz)

    def dormitory(self):
        spot = self.find(8, 6)
        if spot is None:
            return False
        h = self.hut(spot, 'dormitory')
        t, s, fy = self.t, self.s, self.fy
        inward = 1 if h['sz'] > 0 else -1           # from the door toward the back wall
        facing = OPPOSITE[h['going']]               # toward the door
        for x in range(h['x0'] + 1, h['x1'] ):
            if (x - h['x0']) % 2 == 1:
                # A bunk along the back: wool at the foot, white wool for the pillow, carpet on top.
                for step, block in ((1, s['wool']), (2, 'white_wool')):
                    t.set((x, fy + 1, h['back'] - inward * step), block)
                t.set((x, fy + 2, h['back'] - inward * 1), s['carpet'])
            else:
                t.set((x, fy + 1, h['back'] - inward), 'chest', {'facing': facing, 'type': 'single', 'waterlogged': 'false'})
        # A desk and shelves by the door.
        t.set((h['x1'] - 1, fy + 1, h['back'] - inward * 3), 'bookshelf')
        t.set((h['x0'] + 1, fy + 1, h['back'] - inward * 3), 'bookshelf')
        return True

    def storage(self):
        spot = self.find(6, 5)
        if spot is None:
            return False
        h = self.hut(spot, 'storage')
        t, fy = self.t, self.fy
        inward = 1 if h['sz'] > 0 else -1
        facing = OPPOSITE[h['going']]
        for x in range(h['x0'] + 1, h['x1']):
            t.set((x, fy + 1, h['back'] - inward), 'chest', {'facing': facing, 'type': 'single', 'waterlogged': 'false'})
            t.set((x, fy + 2, h['back'] - inward), 'barrel', {'facing': 'up', 'open': 'false'})
        for z in range(min(h['z0'], h['z1']) + 1, max(h['z0'], h['z1'])):
            if abs(z - h['back']) >= 2:
                t.set((h['x0'] + 1, fy + 1, z), 'barrel', {'facing': 'up', 'open': 'false'})
        return True

    def fenced(self, spot, ground, gate_toward):
        x0, x1, z0, z1, sx, sz = spot
        t, s, fy = self.t, self.s, self.fy
        fence = set()
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                t.set((x, fy, z), ground)
                if x in (x0, x1) or z in (z0, z1):
                    fence.add((x, z))
        gate_z = z0 if sz > 0 else z1
        gate = ((x0 + x1) // 2, gate_z)
        wall = 'wall' in s['fence']
        for (x, z) in fence:
            if (x, z) == gate:
                if not wall:
                    t.set((x, fy + 1, z), s['fence'].replace('fence', 'fence_gate'),
                          {'facing': 'south', 'in_wall': 'false', 'open': 'false', 'powered': 'false'})
                continue
            around = {'north': (x, z - 1), 'south': (x, z + 1), 'east': (x + 1, z), 'west': (x - 1, z)}
            if wall:
                props = {d: ('low' if p in fence or p == gate else 'none') for d, p in around.items()}
                props.update({'up': 'true', 'waterlogged': 'false'})
            else:
                props = {d: ('true' if p in fence or p == gate else 'false') for d, p in around.items()}
                props['waterlogged'] = 'false'
            t.set((x, fy + 1, z), s['fence'], props)
        self.claim(x0, x1, z0, z1)
        return [(x, z) for x in range(x0 + 1, x1) for z in range(z0 + 1, z1) if (x, z) != gate]

    def garden(self):
        spot = self.find(7, 7)
        if spot is None:
            return False
        school, t, fy, rng = self.school, self.t, self.fy, self.rng
        ground = {'arcanum': 'moss_block', 'ignis': 'netherrack', 'terra': 'grass_block', 'aer': 'grass_block',
                  'lumen': 'grass_block', 'umbra': 'soul_soil'}[school]
        cells = self.fenced(spot, ground, None)
        flora = {
            'arcanum': ['allium', 'azalea', 'flowering_azalea', 'purple_tulip', 'amethyst_cluster'],
            'ignis': ['crimson_roots', 'crimson_fungus', 'warped_fungus', 'red_mushroom'],
            'terra': ['poppy', 'dandelion', 'fern', 'cornflower', 'red_tulip', 'sweet_berry_bush'],
            'aer': ['azure_bluet', 'oxeye_daisy', 'white_tulip', 'lily_of_the_valley', 'short_grass'],
            'lumen': ['oxeye_daisy', 'dandelion', 'white_tulip', 'azure_bluet'],
            'umbra': ['wither_rose', 'warped_roots', 'dead_bush', 'blue_orchid'],
        }[school]
        if school == 'terra':
            # A little farm: crops in rows with a water channel between them.
            for (x, z) in cells:
                row = (z - spot[2]) % 3
                if row == 2:
                    t.set((x, fy, z), 'water', {'level': '0'})
                else:
                    t.set((x, fy, z), 'farmland', {'moisture': '7'})
                    t.set((x, fy + 1, z), rng.choice(['wheat', 'carrots', 'potatoes']), {'age': '7'})
        else:
            for (x, z) in cells:
                roll = rng.random()
                if roll < 0.55:
                    kind = rng.choice(flora)
                    props = {'age': '3'} if kind == 'sweet_berry_bush' else None
                    t.set((x, fy + 1, z), kind, props)
        # A small pond or brazier in the middle, by school.
        mx, mz = (spot[0] + spot[1]) // 2, (spot[2] + spot[3]) // 2
        if school in ('arcanum', 'aer', 'lumen'):
            t.set((mx, fy, mz), 'water', {'level': '0'})
            t.set((mx, fy + 1, mz), 'lily_pad')
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                t.set((mx + dx, fy + 1, mz + dz), 'air')
        elif school == 'ignis':
            t.set((mx, fy, mz), 'soul_sand')
            t.set((mx, fy + 1, mz), 'nether_wart', {'age': '3'})
            t.set((mx + 1, fy + 1, mz), 'campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
        elif school == 'umbra':
            t.set((mx, fy + 1, mz), 'soul_campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
        elif school == 'terra':
            t.set((mx, fy + 1, mz), 'scarecrow' if False else 'hay_block')
            t.set((mx, fy + 2, mz), 'carved_pumpkin', {'facing': 'south'})
        # A small tree in a corner for the schools that grow one.
        if school in ('terra', 'lumen', 'aer', 'umbra'):
            tx, tz = spot[0] + 1, spot[2] + 1
            log, leaves = {'terra': ('oak_log', 'oak_leaves'), 'lumen': ('birch_log', 'birch_leaves'),
                           'aer': ('birch_log', 'cherry_leaves'), 'umbra': ('dark_oak_log', 'azalea_leaves')}[school]
            for y in range(fy + 1, fy + 4):
                t.set((tx, y, tz), log, {'axis': 'y'})
            for dx in range(-1, 2):
                for dz in range(-1, 2):
                    for y in (fy + 3, fy + 4):
                        if (dx, dz) != (0, 0) or y == fy + 4:
                            if abs(dx) + abs(dz) < 3 and (tx + dx, y, tz + dz) not in t.blocks:
                                t.set((tx + dx, y, tz + dz), leaves, {'distance': '1', 'persistent': 'true', 'waterlogged': 'false'})
        return True

    def plaza(self):
        spot = self.find(7, 7, swap=False)
        if spot is None:
            return False
        t, s, fy = self.t, self.s, self.fy
        x0, x1, z0, z1, sx, sz = spot
        mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                ring = max(abs(x - mx), abs(z - mz))
                t.set((x, fy, z), s['pave'] if ring == 3 or (x + z) % 2 else s['floor'])
        # Posts with lamps at the four corners.
        for x in (x0, x1):
            for z in (z0, z1):
                for y in (1, 2, 3):
                    t.set((x, fy + y, z), s['corner'], {'axis': 'y'} if 'pillar' in s['corner'] or 'log' in s['corner'] else None)
                t.set((x, fy + 4, z), s['lamp'], {'hanging': 'false', 'waterlogged': 'false'})
        school = self.school
        if school == 'arcanum':
            t.set((mx, fy + 1, mz), 'enchanting_table')
            for dx, dz in ((2, 0), (-2, 0), (0, 2), (0, -2)):
                t.set((mx + dx, fy + 1, mz + dz), 'amethyst_block')
                t.set((mx + dx, fy + 2, mz + dz), 'purple_candle', {'candles': '3', 'lit': 'true', 'waterlogged': 'false'})
        elif school == 'ignis':
            t.set((mx, fy, mz), 'netherrack')
            t.set((mx, fy + 1, mz), 'campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                t.set((mx + dx, fy + 1, mz + dz), 'polished_blackstone_brick_stairs',
                      {'facing': {(1, 0): 'west', (-1, 0): 'east', (0, 1): 'north', (0, -1): 'south'}[(dx, dz)], 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
        elif school == 'terra':
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    t.set((mx + dx, fy + 1, mz + dz), 'cobblestone' if (dx, dz) != (0, 0) else 'water', {'level': '0'} if (dx, dz) == (0, 0) else None)
            t.set((mx, fy, mz), 'water', {'level': '0'})
            for dx, dz in ((1, 1), (-1, -1)):
                for y in (2, 3):
                    t.set((mx + dx, fy + y, mz + dz), s['fence'], {'north': 'false', 'south': 'false', 'east': 'false', 'west': 'false', 'waterlogged': 'false'})
            t.set((mx, fy + 4, mz), s['roof'], {'type': 'bottom', 'waterlogged': 'false'})
        elif school == 'aer':
            for y in range(1, 5):
                t.set((mx, fy + y, mz), 'quartz_pillar', {'axis': 'y'})
            t.set((mx, fy + 5, mz), 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                t.set((mx + dx, fy + 4, mz + dz), 'white_banner' if False else 'white_wool')
                t.set((mx + dx, fy + 3, mz + dz), 'bell', {'attachment': 'ceiling', 'facing': 'north', 'powered': 'false'})
        elif school == 'lumen':
            for dx in (-2, -1, 0, 1, 2):
                for dz in (-2, -1, 0, 1, 2):
                    if max(abs(dx), abs(dz)) == 2:
                        t.set((mx + dx, fy, mz + dz), 'sea_lantern')
            t.set((mx, fy + 1, mz), 'smooth_quartz')
            t.set((mx, fy + 2, mz), 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
        else:
            t.set((mx, fy + 1, mz), 'soul_campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
            for dx, dz in ((2, 0), (-2, 0), (0, 2), (0, -2)):
                t.set((mx + dx, fy + 1, mz + dz), 'polished_blackstone')
                t.set((mx + dx, fy + 2, mz + dz), 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})
        self.claim(x0, x1, z0, z1)
        return True


def build(t, school, cx, fy, cz):
    """Adds the dormitory, storage house, garden and plaza; returns which of them found a place."""
    g = Grounds(t, school, cx, fy, cz)
    return {name: getattr(g, name)() for name in ('dormitory', 'storage', 'garden', 'plaza')}
