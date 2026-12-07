"""The campus on each school island (owner decision, 2026-12-06): paved paths with lamp posts, a plaza,
a refectory, a dormitory, a storage house, a library, an infirmary, a training yard and a garden,
each in its school's style. Placed by search: every facility takes the free spot nearest the tower;
the cross of the door's path and the arena bridge's row stays open. Standard library only; used by
structures.py.

The dormitory and infirmary have bunks of wool, not beds: a bed explodes in the Regnum.
"""
import math
import random

OPEN = 2          # |dx| or |dz| up to this stays free: the door's path and the bridge's row
REACH = 41.5      # how far from the tower's center a facility's corner may be (the island is 44)

STYLE = {
    'arcanum': dict(wall='deepslate_bricks', corner='purpur_pillar', roof='deepslate_brick_slab', floor='polished_blackstone_bricks',
                    wool='purple_wool', fence='deepslate_brick_wall', ground='moss_block', glass='purple_stained_glass_pane',
                    lamp='lantern', carpet='purple_carpet', pave='purple_concrete', table='dark_oak', pale='amethyst_block'),
    'ignis': dict(wall='red_terracotta', corner='polished_blackstone', roof='nether_brick_slab', floor='polished_blackstone_bricks',
                  wool='red_wool', fence='nether_brick_fence', ground='netherrack', glass='red_stained_glass_pane',
                  lamp='lantern', carpet='red_carpet', pave='red_concrete', table='crimson', pale='magma_block'),
    'terra': dict(wall='mossy_stone_bricks', corner='stripped_oak_log', roof='stone_brick_slab', floor='stone_bricks',
                  wool='green_wool', fence='oak_fence', ground='grass_block', glass='green_stained_glass_pane',
                  lamp='lantern', carpet='green_carpet', pave='green_concrete', table='oak', pale='moss_block'),
    'aer': dict(wall='smooth_sandstone', corner='chiseled_quartz_block', roof='smooth_sandstone_slab', floor='quartz_bricks',
                wool='yellow_wool', fence='birch_fence', ground='grass_block', glass='yellow_stained_glass_pane',
                lamp='lantern', carpet='yellow_carpet', pave='yellow_concrete', table='birch', pale='white_concrete'),
    'lumen': dict(wall='smooth_quartz', corner='chiseled_quartz_block', roof='quartz_slab', floor='quartz_bricks',
                  wool='white_wool', fence='birch_fence', ground='grass_block', glass='white_stained_glass_pane',
                  lamp='lantern', carpet='white_carpet', pave='white_concrete', table='birch', pale='sea_lantern'),
    'umbra': dict(wall='deepslate_bricks', corner='polished_blackstone', roof='deepslate_brick_slab', floor='polished_deepslate',
                  wool='black_wool', fence='deepslate_brick_wall', ground='soul_soil', glass='black_stained_glass_pane',
                  lamp='soul_lantern', carpet='black_carpet', pave='black_concrete', table='dark_oak', pale='soul_soil'),
}

OPPOSITE = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}
NO_FENCE = {'north': 'false', 'south': 'false', 'east': 'false', 'west': 'false', 'waterlogged': 'false'}


def pillar(name):
    return {'axis': 'y'} if 'pillar' in name or 'log' in name else None


class Grounds:
    def __init__(self, t, school, cx, fy, cz):
        self.t, self.school, self.cx, self.fy, self.cz = t, school, cx, fy, cz
        self.s = STYLE[school]
        self.rng = random.Random('grounds-' + school)
        self.taken = set()
        self.busy = {(x, z) for (x, y, z), b in t.blocks.items()
                     if fy < y <= fy + 6 and b[0] != 'minecraft:air'}

    # --- Searching ---------------------------------------------------------------------------
    def free(self, x0, x1, z0, z1):
        for x in (x0, x1):
            for z in (z0, z1):
                if math.hypot(x - self.cx, z - self.cz) > REACH:
                    return False
        if not ((x0 - self.cx) * (x1 - self.cx) > 0 and (z0 - self.cz) * (z1 - self.cz) > 0):
            return False
        if min(abs(x0 - self.cx), abs(x1 - self.cx)) <= OPEN or min(abs(z0 - self.cz), abs(z1 - self.cz)) <= OPEN:
            return False
        for x in range(x0 - 1, x1 + 2):
            for z in range(z0 - 1, z1 + 2):
                if (x, z) in self.taken or (x, z) in self.busy:
                    return False
        return True

    def find(self, w, d, swap=True):
        shapes = [(w, d)] + ([(d, w)] if swap and w != d else [])
        best = None
        for sx in (-1, 1):
            for sz in (-1, 1):
                for ww, dd in shapes:
                    for near_x in range(OPEN + 1, OPEN + 40):
                        for near_z in range(OPEN + 1, OPEN + 40):
                            if best is not None and near_x + near_z >= best[0]:
                                break
                            x0 = self.cx + near_x if sx > 0 else self.cx - near_x - ww + 1
                            z0 = self.cz + near_z if sz > 0 else self.cz - near_z - dd + 1
                            x1, z1 = x0 + ww - 1, z0 + dd - 1
                            if self.free(x0, x1, z0, z1):
                                best = (near_x + near_z, (x0, x1, z0, z1, sx, sz))
                                break
        return None if best is None else best[1]

    def claim(self, x0, x1, z0, z1):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                self.taken.add((x, z))

    # --- A building --------------------------------------------------------------------------
    def hut(self, spot, height=4):
        """Walls, floor, roof and a door facing the free row; returns a mapper from (u, v) (along the
        door wall, inward from it) to world coordinates, with the way people walk in."""
        x0, x1, z0, z1, sx, sz = spot
        t, s, fy = self.t, self.s, self.fy
        door_z = z0 if sz > 0 else z1
        inward = 1 if sz > 0 else -1
        door_x = (x0 + x1) // 2
        going = 'south' if sz > 0 else 'north'
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                edge = x in (x0, x1) or z in (z0, z1)
                corner = x in (x0, x1) and z in (z0, z1)
                t.set((x, fy, z), s['floor'])
                for y in range(fy + 1, fy + 1 + height):
                    if corner:
                        t.set((x, y, z), s['corner'], pillar(s['corner']))
                    elif edge:
                        along = (x - x0) if z in (z0, z1) else (z - z0)
                        window = y in (fy + 2, fy + 3) and along % 4 == 2 and not (z == door_z and abs(x - door_x) <= 1)
                        t.set((x, y, z), s['glass'] if window else s['wall'], dict(NO_FENCE) if window else None)
                    else:
                        t.set((x, y, z), 'air')
                t.set((x, fy + 1 + height, z), s['roof'], {'type': 'bottom', 'waterlogged': 'false'})
        for y, half in ((fy + 1, 'lower'), (fy + 2, 'upper')):
            t.set((door_x, y, door_z), 'dark_oak_door', {'facing': going, 'half': half, 'hinge': 'left', 'open': 'false', 'powered': 'false'})
        self.claim(x0, x1, z0, z1)

        def at(u, v):
            return (x0 + u, door_z + inward * v)
        return dict(at=at, w=x1 - x0 + 1, d=abs(z1 - z0) + 1, going=going, facing=OPPOSITE[going], height=height)

    def lamp(self, h, u, v):
        x, z = h['at'](u, v)
        self.t.set((x, self.fy + h['height'], z), self.s['lamp'], {'hanging': 'true', 'waterlogged': 'false'})

    def chest(self, h, u, v, up=0):
        x, z = h['at'](u, v)
        self.t.set((x, self.fy + 1 + up, z), 'chest', {'facing': h['facing'], 'type': 'single', 'waterlogged': 'false'},
                   {'id': 'minecraft:chest', 'LootTable': 'magicboom:chests/school_storage'})

    def barrel(self, h, u, v, up=0):
        x, z = h['at'](u, v)
        self.t.set((x, self.fy + 1 + up, z), 'barrel', {'facing': 'up', 'open': 'false'},
                   {'id': 'minecraft:barrel', 'LootTable': 'magicboom:chests/school_storage'})

    def bunk(self, h, u, v):
        """A bunk of two blocks along v: wool, then a white pillow, with a carpet on the wool."""
        s, t, fy = self.s, self.t, self.fy
        for dv, block in ((0, s['wool']), (1, 'white_wool')):
            x, z = h['at'](u, v + dv)
            t.set((x, fy + 1, z), block)
        x, z = h['at'](u, v)
        t.set((x, fy + 2, z), s['carpet'])

    def table(self, h, u0, u1, v):
        """A long table of slabs with a bench of stairs on each side, and candles."""
        t, fy, wood = self.t, self.fy, self.s['table']
        for u in range(u0, u1 + 1):
            x, z = h['at'](u, v)
            t.set((x, fy + 1, z), wood + '_slab', {'type': 'bottom', 'waterlogged': 'false'})
            for dv, toward in ((-1, h['going']), (1, h['facing'])):
                bx, bz = h['at'](u, v + dv)
                t.set((bx, fy + 1, bz), wood + '_stairs', {'facing': toward, 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
        for u in range(u0 + 1, u1, 3):
            x, z = h['at'](u, v)
            t.set((x, fy + 2, z), 'candle', {'candles': '1', 'lit': 'true', 'waterlogged': 'false'})

    # --- The facilities ----------------------------------------------------------------------
    def refectory(self):
        spot = self.find(17, 11)
        if spot is None:
            return False
        h = self.hut(spot, height=5)
        t, fy, w, d = self.t, self.fy, h['w'], h['d']
        for v in (3, 6):
            self.table(h, 2, w - 3, v)
            for u in range(3, w - 3, 4):
                self.lamp(h, u, v)
        # The kitchen along the back wall: ovens, a crafting table, a cauldron and food stores.
        back = d - 2
        for i, block in enumerate(['smoker', 'furnace', 'smoker', 'furnace']):
            x, z = h['at'](2 + i, back)
            t.set((x, fy + 1, z), block, {'facing': h['facing'], 'lit': 'false'})
        x, z = h['at'](7, back)
        t.set((x, fy + 1, z), 'crafting_table')
        x, z = h['at'](8, back)
        t.set((x, fy + 1, z), 'cauldron')
        for i in range(9, w - 2):
            self.chest(h, i, back)
        for i in range(2, w - 2, 2):
            x, z = h['at'](i, back - 1)
            if i % 4 == 0:
                t.set((x, fy + 1, z), 'hay_block', {'axis': 'y'})
            else:
                self.barrel(h, i, back - 1)
        # A serving counter between the tables and the kitchen.
        for u in range(2, w - 2):
            x, z = h['at'](u, back - 2)
            t.set((x, fy + 1, z), self.s['table'] + '_slab', {'type': 'bottom', 'waterlogged': 'false'})
        return True

    def dormitory(self):
        spot = self.find(15, 9)
        if spot is None:
            return False
        h = self.hut(spot)
        w, d = h['w'], h['d']
        for u in range(2, w - 2, 2):
            self.bunk(h, u, d - 4)
            if u + 1 < w - 2:
                self.chest(h, u + 1, d - 2)
        for u in range(2, w - 3, 4):
            self.bunk(h, u, 2)
        for u in range(3, w - 3, 4):
            self.lamp(h, u, d // 2)
        return True

    def storage(self):
        spot = self.find(12, 9)
        if spot is None:
            return False
        h = self.hut(spot)
        w, d = h['w'], h['d']
        for v in (2, 5):
            for u in range(2, w - 2):
                if u % 4 == 0:
                    continue
                # A chest under a barrel cannot be opened: the barrel carries the chest.
                self.barrel(h, u, v)
                self.chest(h, u, v, up=1)
        for u in range(1, w - 1):
            self.barrel(h, u, d - 2)
            self.barrel(h, u, d - 2, up=1)
        self.lamp(h, w // 2, d // 2)
        return True

    def library(self):
        spot = self.find(13, 10)
        if spot is None:
            return False
        h = self.hut(spot, height=5)
        t, fy, w, d = self.t, self.fy, h['w'], h['d']
        for u in range(1, w - 1):
            for up in range(1, 4):
                x, z = h['at'](u, d - 2)
                t.set((x, fy + up, z), 'bookshelf')
        for v in (2, 4, 6):
            for u in (2, 3, w - 4, w - 3):
                x, z = h['at'](u, v)
                t.set((x, fy + 1, z), 'bookshelf')
                t.set((x, fy + 2, z), 'bookshelf')
        x, z = h['at'](w // 2, 3)
        t.set((x, fy + 1, z), 'enchanting_table')
        for dx in (-2, 2):
            x, z = h['at'](w // 2 + dx, 3)
            t.set((x, fy + 1, z), 'lectern', {'facing': h['facing'], 'has_book': 'false', 'powered': 'false'})
        self.lamp(h, w // 2, 5)
        return True

    def infirmary(self):
        spot = self.find(11, 8)
        if spot is None:
            return False
        h = self.hut(spot)
        t, fy, w, d = self.t, self.fy, h['w'], h['d']
        for u in range(2, w - 2, 3):
            self.bunk(h, u, d - 4)
        for i, block in enumerate(['brewing_stand', 'cauldron', 'brewing_stand']):
            x, z = h['at'](2 + i * 2, 2)
            t.set((x, fy + 1, z), block, {'has_bottle_0': 'false', 'has_bottle_1': 'false', 'has_bottle_2': 'false'} if block == 'brewing_stand' else None)
        self.chest(h, w - 3, 2)
        self.lamp(h, w // 2, d // 2)
        return True

    def paved(self, spot):
        x0, x1, z0, z1, sx, sz = spot
        t, s, fy = self.t, self.s, self.fy
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                edge = x in (x0, x1) or z in (z0, z1)
                t.set((x, fy, z), s['pave'] if edge or (x + z) % 3 == 0 else s['floor'])
        self.claim(x0, x1, z0, z1)
        return (x0 + x1) // 2, (z0 + z1) // 2

    def yard(self):
        spot = self.find(19, 15)
        if spot is None:
            return False
        x0, x1, z0, z1, sx, sz = spot
        t, s, fy = self.t, self.s, self.fy
        mx, mz = self.paved(spot)
        far = z0 if sz < 0 else z1          # the wall away from the free row
        step = 1 if sz > 0 else -1
        for x in range(x0 + 3, x1 - 2, 3):
            t.set((x, fy + 1, far - step * 2), 'hay_block', {'axis': 'y'})
            t.set((x, fy + 2, far - step * 2), 'carved_pumpkin', {'facing': 'north' if sz > 0 else 'south'})
            t.set((x, fy + 1, far - step * 4), 'target', {'power': '0'})
        for x in (x0, x1):
            for z in (z0, z1):
                for y in (1, 2, 3):
                    t.set((x, fy + y, z), s['corner'], pillar(s['corner']))
                t.set((x, fy + 4, z), s['lamp'], {'hanging': 'false', 'waterlogged': 'false'})
        for y in range(1, 6):
            t.set((mx, fy + y, mz), s['corner'], pillar(s['corner']))
        t.set((mx, fy + 6, mz), s['pale'])
        return True

    def garden(self):
        spot = self.find(17, 15)
        if spot is None:
            return False
        school, t, fy, rng, s = self.school, self.t, self.fy, self.rng, self.s
        x0, x1, z0, z1, sx, sz = spot
        fence = set()
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                t.set((x, fy, z), s['ground'])
                if x in (x0, x1) or z in (z0, z1):
                    fence.add((x, z))
        gate = ((x0 + x1) // 2, z0 if sz > 0 else z1)
        wall = 'wall' in s['fence']
        for (x, z) in fence:
            if (x, z) == gate:
                continue
            around = {'north': (x, z - 1), 'south': (x, z + 1), 'east': (x + 1, z), 'west': (x - 1, z)}
            if wall:
                props = {d: ('low' if p in fence else 'none') for d, p in around.items()}
                props.update({'up': 'true', 'waterlogged': 'false'})
            else:
                props = {d: ('true' if p in fence else 'false') for d, p in around.items()}
                props['waterlogged'] = 'false'
            t.set((x, fy + 1, z), s['fence'], props)
        flora = {
            'arcanum': ['allium', 'azalea', 'flowering_azalea', 'purple_tulip', 'lilac'],
            'ignis': ['crimson_roots', 'crimson_fungus', 'warped_fungus', 'red_mushroom'],
            'terra': ['poppy', 'dandelion', 'fern', 'cornflower', 'red_tulip', 'sweet_berry_bush'],
            'aer': ['azure_bluet', 'oxeye_daisy', 'white_tulip', 'lily_of_the_valley', 'short_grass'],
            'lumen': ['oxeye_daisy', 'dandelion', 'white_tulip', 'azure_bluet', 'peony'],
            'umbra': ['wither_rose', 'warped_roots', 'dead_bush', 'blue_orchid'],
        }[school]
        mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
        for x in range(x0 + 1, x1):
            for z in range(z0 + 1, z1):
                if abs(x - mx) <= 1 or abs(z - mz) <= 1:
                    t.set((x, fy, z), s['pave'])           # two crossing paths
                    continue
                if school == 'terra':
                    if (z - z0) % 3 == 0:
                        t.set((x, fy, z), 'water', {'level': '0'})
                    else:
                        t.set((x, fy, z), 'farmland', {'moisture': '7'})
                        t.set((x, fy + 1, z), rng.choice(['wheat', 'carrots', 'potatoes']), {'age': '7'})
                    continue
                if rng.random() < 0.5:
                    kind = rng.choice(flora)
                    if kind in ('lilac', 'peony'):
                        t.set((x, fy + 1, z), kind, {'half': 'lower'})
                        t.set((x, fy + 2, z), kind, {'half': 'upper'})
                    else:
                        t.set((x, fy + 1, z), kind, {'age': '3'} if kind == 'sweet_berry_bush' else None)
        # The middle: a pool (or a fire pit for Ignis and Umbra) in a ring of stone.
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                ring = max(abs(dx), abs(dz))
                x, z = mx + dx, mz + dz
                t.set((x, fy + 1, z), 'air')
                if school in ('ignis', 'umbra'):
                    t.set((x, fy, z), 'blackstone' if ring == 2 else ('soul_sand' if school == 'umbra' else 'netherrack'))
                    if ring == 0:
                        t.set((x, fy + 1, z), 'soul_campfire' if school == 'umbra' else 'campfire',
                              {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
                elif ring == 2:
                    t.set((x, fy, z), s['floor'])
                else:
                    t.set((x, fy, z), 'water', {'level': '0'})
                    if ring == 1 and (dx + dz) % 2 == 0:
                        t.set((x, fy + 1, z), 'lily_pad')
        if school != 'ignis':
            log, leaves = {'arcanum': ('dark_oak_log', 'azalea_leaves'), 'terra': ('oak_log', 'oak_leaves'), 'aer': ('birch_log', 'cherry_leaves'),
                           'lumen': ('birch_log', 'birch_leaves'), 'umbra': ('dark_oak_log', 'dark_oak_leaves')}[school]
            tz = z0 + 2 if sz < 0 else z1 - 2
            for tx in (x0 + 3, x1 - 3):
                for y in range(fy + 1, fy + 5):
                    t.set((tx, y, tz), log, {'axis': 'y'})
                for dx in range(-2, 3):
                    for dz in range(-2, 3):
                        for y in (fy + 4, fy + 5):
                            if abs(dx) + abs(dz) < 4 and (tx + dx, y, tz + dz) not in t.blocks:
                                t.set((tx + dx, y, tz + dz), leaves, {'distance': '1', 'persistent': 'true', 'waterlogged': 'false'})
        self.claim(x0, x1, z0, z1)
        return True

    def plaza(self):
        spot = self.find(15, 15, swap=False)
        if spot is None:
            return False
        t, s, fy = self.t, self.s, self.fy
        mx, mz = self.paved(spot)
        school = self.school
        x0, x1, z0, z1, sx, sz = spot
        for x in (x0, x1):
            for z in (z0, z1):
                for y in (1, 2, 3, 4):
                    t.set((x, fy + y, z), s['corner'], pillar(s['corner']))
                t.set((x, fy + 5, z), s['lamp'], {'hanging': 'false', 'waterlogged': 'false'})
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                d = math.hypot(dx, dz)
                if d <= 3.3:
                    if d > 2.4:
                        t.set((mx + dx, fy, mz + dz), s['floor'])
                        t.set((mx + dx, fy + 1, mz + dz), s['wall'])
                    else:
                        t.set((mx + dx, fy, mz + dz), 'water', {'level': '0'})
        if school == 'arcanum':
            t.set((mx, fy + 1, mz), 'enchanting_table')
            t.set((mx, fy + 2, mz), 'purple_candle', {'candles': '4', 'lit': 'true', 'waterlogged': 'false'})
        elif school == 'ignis':
            t.set((mx, fy, mz), 'magma_block')
            t.set((mx, fy + 1, mz), 'campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
        elif school == 'terra':
            for y in range(1, 4):
                t.set((mx, fy + y, mz), 'oak_log', {'axis': 'y'})
            t.set((mx, fy + 4, mz), 'oak_leaves', {'distance': '1', 'persistent': 'true', 'waterlogged': 'false'})
        elif school == 'aer':
            for y in range(1, 6):
                t.set((mx, fy + y, mz), 'quartz_pillar', {'axis': 'y'})
            t.set((mx, fy + 6, mz), 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
        elif school == 'lumen':
            for y in range(1, 4):
                t.set((mx, fy + y, mz), 'smooth_quartz')
            t.set((mx, fy + 4, mz), 'sea_lantern')
        else:
            t.set((mx, fy + 1, mz), 'soul_campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
            for y in (2, 3):
                t.set((mx, fy + y, mz), 'polished_blackstone')
            t.set((mx, fy + 4, mz), 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})
        return True

    def paths(self):
        """Paved rows and columns through the island (3 wide), with lamp posts every ten blocks."""
        t, s, fy = self.t, self.s, self.fy
        r = int(REACH + 2)
        for x in range(self.cx - r, self.cx + r + 1):
            for z in range(self.cz - r, self.cz + r + 1):
                if math.hypot(x - self.cx, z - self.cz) > r:
                    continue
                if (abs(z - self.cz) <= 1 or abs(x - self.cx) <= 1) and (x, z) not in self.busy and (x, z) not in self.taken:
                    t.set((x, fy, z), s['pave'] if (x + z) % 5 else s['floor'])
        for off in range(10, r - 2, 10):
            for sign in (-1, 1):
                for x, z in ((self.cx + sign * off, self.cz + 2), (self.cx + 2, self.cz + sign * off)):
                    if (x, z) in self.busy or (x, z) in self.taken or math.hypot(x - self.cx, z - self.cz) > r - 1:
                        continue
                    t.set((x, fy + 1, z), s['corner'], pillar(s['corner']))
                    t.set((x, fy + 2, z), s['corner'], pillar(s['corner']))
                    t.set((x, fy + 3, z), s['lamp'], {'hanging': 'false', 'waterlogged': 'false'})


def build(t, school, cx, fy, cz):
    """Adds the campus; returns which facilities found a place."""
    g = Grounds(t, school, cx, fy, cz)
    result = {name: getattr(g, name)() for name in ('plaza', 'refectory', 'dormitory', 'library', 'storage', 'infirmary', 'yard', 'garden')}
    g.paths()
    return result
