"""Writes the Regnum's world generation data (docs/world.md section 4): the six realm biomes, the
ground biomes (the Dread Depths and its three forests), the noise settings that make the ground,
the dimension, the biome tag, the ore, geode, lake and tree features, and the village, cave and
structure files. Standard library only.
    python tools/regnum_worldgen.py          write every file
    python tools/regnum_worldgen.py --check  fail if any file differs from what this script writes
"""
import json
import os
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'data', 'magicboom')

# --- The realms above the ground: name: (sky, fog, water, particle, probability, sound, temperature, humidity)
REALMS = {
    'ember_barrens': (0x3A1410, 0x5A2A18, 0xC8561E, 'minecraft:ash', 0.006, 'minecraft:block.fire.ambient', [0.25, 1.0], [-1.0, 0.0]),
    'verdant_hollows': (0x16301F, 0x24503A, 0x3F9A5A, 'minecraft:spore_blossom_air', 0.004, 'minecraft:block.cave_vines.pick_berries', [0.25, 1.0], [0.0, 1.0]),
    'gale_heights': (0x2A3A60, 0x4A6088, 0x7FB0E0, 'minecraft:cloud', 0.004, 'minecraft:block.amethyst_block.chime', [-1.0, -0.25], [-1.0, 0.0]),
    'radiant_meadows': (0x4A4470, 0x7A76A8, 0xE0D890, 'minecraft:end_rod', 0.003, 'minecraft:block.amethyst_block.chime', [-0.25, 0.25], [0.0, 1.0]),
    'arcane_reaches': (3809116, 2758208, 8077472, 'minecraft:witch', 0.004, 'minecraft:block.amethyst_block.chime', [-0.25, 0.25], [-1.0, 0.0]),
    'umbral_fens': (0x0C0818, 0x14102A, 0x3A2060, 'minecraft:soul', 0.005, 'minecraft:block.sculk_sensor.clicking', [-1.0, -0.25], [0.0, 1.0]),
}

# --- The ground: name: (sky, fog, water, particle, probability, weirdness range, trees, creatures)
# Creatures are (type, weight, min, max). Only the mod's own creatures spawn on the ground.
GROUND = {
    'dread_depths': (0x0A0610, 0x120A18, 0x2A1A3A, 'minecraft:white_ash', 0.01, [-0.6, 0.7],
                     [('blackwood', 'sparse'), ('bloodwood', 'sparse'), ('ghostwood', 'sparse')],
                     [('shade', 100, 1, 2), ('cinder_hound', 60, 1, 2), ('root_crawler', 80, 1, 2), ('thorn_beast', 40, 1, 1),
                      ('rune_construct', 30, 1, 1), ('grave_wisp', 50, 1, 1), ('ember_imp', 30, 1, 1), ('gale_wisp', 30, 1, 1),
                      ('mirror_wisp', 20, 1, 1)]),
    'black_forest': (0x050308, 0x0A0610, 0x1A1030, 'minecraft:sculk_soul', 0.012, [0.7, 2.0],
                     [('blackwood', 'forest')],
                     [('shade', 60, 1, 2), ('lurker', 100, 1, 2), ('grave_wisp', 60, 1, 2), ('hollow_knight', 25, 1, 1)]),
    'blood_forest': (0x1A0508, 0x2A0A0E, 0x5A1018, 'minecraft:crimson_spore', 0.012, [-1.1, -0.6],
                     [('bloodwood', 'forest')],
                     [('reaver', 100, 1, 2), ('cinder_hound', 60, 1, 2), ('ember_imp', 50, 1, 2), ('thorn_beast', 40, 1, 1)]),
    'ghost_forest': (0x141824, 0x2A3040, 0x506078, 'minecraft:white_ash', 0.02, [-2.0, -1.1],
                     [('ghostwood', 'forest')],
                     [('phantom', 100, 1, 2), ('mirror_wisp', 60, 1, 2), ('grave_wisp', 50, 1, 2), ('rune_construct', 30, 1, 1)]),
}

# Wood species of the ground: name: (title, bark, wood, leaves, trunk placer, foliage placer)
TREES = {
    'blackwood': ('Blackwood', (0x16, 0x14, 0x1C), (0x2A, 0x26, 0x34), (0x1E, 0x1A, 0x2A),
                  {'type': 'minecraft:straight_trunk_placer', 'base_height': 7, 'height_rand_a': 3, 'height_rand_b': 2},
                  {'type': 'minecraft:spruce_foliage_placer', 'radius': {'type': 'minecraft:uniform', 'min_inclusive': 2, 'max_inclusive': 3},
                   'offset': {'type': 'minecraft:uniform', 'min_inclusive': 0, 'max_inclusive': 2},
                   'trunk_height': {'type': 'minecraft:uniform', 'min_inclusive': 1, 'max_inclusive': 2}}),
    'bloodwood': ('Bloodwood', (0x5A, 0x10, 0x14), (0x8A, 0x1C, 0x22), (0xA8, 0x1C, 0x28),
                  {'type': 'minecraft:forking_trunk_placer', 'base_height': 4, 'height_rand_a': 2, 'height_rand_b': 2},
                  {'type': 'minecraft:acacia_foliage_placer', 'radius': 2, 'offset': 0}),
    'ghostwood': ('Ghostwood', (0xB8, 0xB8, 0xC4), (0xD8, 0xD8, 0xE4), (0xA8, 0xB4, 0xCC),
                  {'type': 'minecraft:straight_trunk_placer', 'base_height': 5, 'height_rand_a': 2, 'height_rand_b': 1},
                  {'type': 'minecraft:blob_foliage_placer', 'radius': 2, 'offset': 0, 'height': 3}),
}

# The ground's plants (vanilla blocks, tinted by the biome; the sands count as dirt for them, see tags/block/dirt.json):
# biome: {patch: (blocks with weights, tries, spread, one chunk in this many (0: every chunk), patches per chunk)}. Tall plants are written 'name*'.
PATCHES = {
    'dread_depths': {
        'grass': ([('short_grass', 10), ('tall_grass*', 3), ('fern', 4), ('dead_bush', 2)], 40, 7, 0, 2),
        'blooms': ([('allium', 3), ('blue_orchid', 2), ('cornflower', 2), ('lily_of_the_valley', 2)], 14, 5, 3, 0),
        'shrooms': ([('brown_mushroom', 3), ('red_mushroom', 1)], 12, 4, 4, 0),
        'bones': ([('bone_block', 1)], 3, 2, 14, 0)},
    'black_forest': {
        'grass': ([('fern', 10), ('large_fern*', 4), ('short_grass', 5)], 48, 7, 0, 3),
        'blooms': ([('lily_of_the_valley', 4), ('allium', 2)], 14, 5, 3, 0),
        'shrooms': ([('brown_mushroom', 4), ('red_mushroom', 2)], 24, 5, 2, 0),
        'bones': ([('bone_block', 1)], 3, 2, 18, 0)},
    'blood_forest': {
        'grass': ([('short_grass', 8), ('tall_grass*', 3), ('dead_bush', 2), ('fern', 3)], 40, 7, 0, 2),
        'blooms': ([('poppy', 4), ('red_tulip', 3), ('rose_bush*', 2), ('peony*', 2)], 16, 5, 2, 0),
        'shrooms': ([('red_mushroom', 4), ('brown_mushroom', 1)], 14, 4, 4, 0),
        'bones': ([('bone_block', 1)], 3, 2, 12, 0)},
    'ghost_forest': {
        'grass': ([('short_grass', 8), ('fern', 4), ('tall_grass*', 2)], 36, 7, 0, 2),
        'blooms': ([('lily_of_the_valley', 4), ('oxeye_daisy', 3), ('white_tulip', 2), ('azure_bluet', 3), ('lilac*', 2)], 18, 5, 2, 0),
        'shrooms': ([('brown_mushroom', 2)], 10, 4, 5, 0),
        'bones': ([('bone_block', 1)], 3, 2, 16, 0)},
}
ROCKS = {'dread_depths': 'blackstone', 'black_forest': 'deepslate', 'blood_forest': 'netherrack', 'ghost_forest': 'calcite'}
SANDS = ['dread_sand', 'umbral_sand', 'blood_sand', 'ghost_sand']
MOBS = [n for _, (_, _, _, _, _, _, _, mobs) in GROUND.items() for n, _, _, _ in mobs]

# The colored pool each forest has besides the purple mana pools (block/PoolKind).
POOLS = {'blood_forest': 'blood_pool', 'black_forest': 'life_pool', 'ghost_forest': 'tide_pool'}

# A lake fills origin..origin+15, and with a water-tagged fluid vanilla also reads the biomes there (for ice):
# without this shift that reaches chunks that are not generated yet and world generation crashes.
LAKE_SHIFT = {'type': 'minecraft:random_offset', 'xz_spread': -8, 'y_spread': 0}

ORES = {  # name: (ore, deepslate ore, size, count, lowest, highest)
    'redstone': ('redstone_ore', 'deepslate_redstone_ore', 8, 16, -64, 24),
    'lapis': ('lapis_ore', 'deepslate_lapis_ore', 7, 9, -64, 24),
    'gold': ('gold_ore', 'deepslate_gold_ore', 9, 12, -64, 24),
    'emerald': ('emerald_ore', 'deepslate_emerald_ore', 4, 8, -64, 30),
}

OUT = {}


def put(path, value):
    OUT[os.path.join(ROOT, path)] = (json.dumps(value, indent=2) + '\n').encode('utf-8')


def block(name, properties=None):
    state = {'Name': name}
    if properties:
        state['Properties'] = properties
    return state


# Grass and leaf tint of each biome (owner decision, 2026-12-07: lived-in biomes): name: (grass, foliage)
TINTS = {
    'ember_barrens': (0xA89A4A, 0x9A8A3A), 'verdant_hollows': (0x4FB05A, 0x3F9A4A), 'gale_heights': (0x8ED0B8, 0x78C0A8),
    'radiant_meadows': (0xC8D45A, 0xB4C84A), 'arcane_reaches': (0x6AA8A0, 0x5A9890), 'umbral_fens': (0x5A6A3A, 0x4A5A30),
    'dread_depths': (0x5E5A78, 0x4E4A68), 'black_forest': (0x3A5A56, 0x2E4A48),
    'blood_forest': (0x8A3A3A, 0x7A2A30), 'ghost_forest': (0xA8C4D8, 0x98B4CC),
}
def biome(sky, fog, water, particle, prob, sound='minecraft:block.amethyst_block.chime', tint=None):
    b = biome_base(sky, fog, water, particle, prob, sound)
    if tint:
        b['effects']['grass_color'], b['effects']['foliage_color'] = tint
    return b
def biome_base(sky, fog, water, particle, prob, sound):
    return {
        'has_precipitation': False, 'temperature': 0.5, 'downfall': 0.0,
        'effects': {
            'sky_color': sky, 'fog_color': fog, 'water_color': water, 'water_fog_color': fog,
            'particle': {'options': {'type': particle}, 'probability': prob},
            'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0},
            'additions_sound': {'sound': sound, 'tick_chance': 0.0111},
            'music': {'sound': 'minecraft:music.end', 'min_delay': 6000, 'max_delay': 24000, 'replace_current_music': True},
        },
        'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': [[] for _ in range(11)],
    }


def ground_biome(name, sky, fog, water, particle, prob, trees, mobs):
    b = biome(sky, fog, water, particle, prob, 'minecraft:ambient.soul_sand_valley.additions', TINTS[name])
    b['effects']['mood_sound']['sound'] = 'minecraft:ambient.soul_sand_valley.mood'
    b['effects']['music']['sound'] = 'minecraft:music.nether.soul_sand_valley'
    b['spawners'] = {'monster': [{'type': 'magicboom:' + n, 'weight': w, 'minCount': lo, 'maxCount': hi} for n, w, lo, hi in mobs]}
    # Spaced out: each creature's charge keeps others from piling up near it.
    b['spawn_costs'] = {'magicboom:' + n: {'energy_budget': 0.1, 'charge': 0.7} for n, _, _, _ in mobs}
    b['carvers'] = {'air': ['minecraft:cave', 'minecraft:cave_extra_underground', 'magicboom:canyon', 'magicboom:fissure']}
    b['spawners']['creature'] = [{'type': 'magicboom:' + n, 'weight': 10, 'minCount': 2, 'maxCount': 4} for n in ('mooncalf', 'ember_boar', 'glimmerfowl')]
    b['creature_spawn_probability'] = 0.07
    steps = b['features']
    steps[1] = ['magicboom:mana_lake'] + (['magicboom:%s_lake' % POOLS[name]] if name in POOLS else [])
    steps[3] = ['minecraft:fossil_lower']
    steps[6] = ['magicboom:ore_' + n for n in ORES] + ['magicboom:ore_obsidian']
    steps[7] = ['magicboom:deep_amethyst_geode']
    steps[2] = ['magicboom:rock_' + name]
    steps[9] = ['magicboom:%s_%s' % (tree, kind) for tree, kind in trees] + ['magicboom:%s_%s' % (name, patch) for patch in PATCHES[name]]
    return b


def climate(noise, scale, amplitude=2.5):
    return {'type': 'minecraft:mul', 'argument1': amplitude, 'argument2': {
        'type': 'minecraft:flat_cache', 'argument': {'type': 'minecraft:noise', 'noise': noise, 'xz_scale': scale, 'y_scale': 0.0}}}


def ground_density():
    # Solid below a rolling surface around y 16; slow noise lifts mountains by up to about 30 blocks.
    gradient = {'type': 'minecraft:y_clamped_gradient', 'from_y': -64, 'to_y': 96, 'from_value': 1.5, 'to_value': -1.5}
    bumps = {'type': 'minecraft:mul', 'argument1': 0.3, 'argument2': {
        'type': 'minecraft:noise', 'noise': 'minecraft:surface', 'xz_scale': 0.5, 'y_scale': 0.0}}
    mountains = {'type': 'minecraft:mul', 'argument1': 0.55, 'argument2': {'type': 'minecraft:clamp', 'min': 0.0, 'max': 1.0, 'input': {
        'type': 'minecraft:noise', 'noise': 'minecraft:continentalness', 'xz_scale': 0.35, 'y_scale': 0.0}}}
    top = {'type': 'minecraft:add', 'argument1': gradient, 'argument2': {'type': 'minecraft:add', 'argument1': bumps, 'argument2': mountains}}
    return {'type': 'minecraft:interpolated', 'argument': top}


def ore_feature(ore, deepslate_ore, size):
    def target(tag, name):
        return {'target': {'predicate_type': 'minecraft:tag_match', 'tag': tag}, 'state': block('minecraft:' + name)}
    return {'type': 'minecraft:ore', 'config': {'size': size, 'discard_chance_on_air_exposure': 0.0, 'targets': [
        target('minecraft:stone_ore_replaceables', ore), target('minecraft:deepslate_ore_replaceables', deepslate_ore)]}}


def placed(feature, *placement):
    return {'feature': feature, 'placement': list(placement)}


def tree_feature(name):
    _, _, _, _, trunk, foliage = TREES[name]
    return {'type': 'minecraft:tree', 'config': {
        'ignore_vines': True, 'force_dirt': False,
        'dirt_provider': {'type': 'minecraft:simple_state_provider', 'state': block('minecraft:soul_soil')},
        'trunk_provider': {'type': 'minecraft:simple_state_provider', 'state': block('magicboom:%s_log' % name, {'axis': 'y'})},
        'trunk_placer': trunk,
        'foliage_provider': {'type': 'minecraft:simple_state_provider',
                             'state': block('magicboom:%s_leaves' % name, {'distance': '7', 'persistent': 'false', 'waterlogged': 'false'})},
        'foliage_placer': foliage,
        'minimum_size': {'type': 'minecraft:two_layers_feature_size', 'limit': 1, 'lower_size': 0, 'upper_size': 1},
        'decorators': [],
    }}


def files():
    for name, (sky, fog, water, particle, prob, sound, t, h) in REALMS.items():
        put('worldgen/biome/%s.json' % name, biome(sky, fog, water, particle, prob, sound, TINTS[name]))
    for name, (sky, fog, water, particle, prob, _, trees, mobs) in GROUND.items():
        put('worldgen/biome/%s.json' % name, ground_biome(name, sky, fog, water, particle, prob, trees, mobs))

    put('worldgen/noise_settings/regnum.json', {
        'sea_level': 0, 'disable_mob_generation': False, 'aquifers_enabled': False, 'ore_veins_enabled': False,
        'legacy_random_source': False,
        'default_block': block('minecraft:deepslate'), 'default_fluid': block('minecraft:air'),
        'noise': {'min_y': -64, 'height': 384, 'size_horizontal': 1, 'size_vertical': 1},
        'noise_router': {
            'barrier': 0, 'fluid_level_floodedness': 0, 'fluid_level_spread': 0, 'lava': 0,
            'temperature': climate('minecraft:temperature', 0.2),
            'vegetation': climate('minecraft:vegetation', 0.2),
            'continents': climate('minecraft:continentalness', 1.0, 1.5), 'erosion': 0,
            'depth': {'type': 'minecraft:y_clamped_gradient', 'from_y': 56, 'to_y': 76, 'from_value': 1.0, 'to_value': -1.0},
            # Weirdness picks the forests on the ground.
            'ridges': climate('minecraft:ridge', 0.25, 1.5),
            'initial_density_without_jaggedness': 0, 'final_density': ground_density(),
            'vein_toggle': 0, 'vein_ridged': 0, 'vein_gap': 0,
        },
        'spawn_target': [],
        'surface_rule': {'type': 'minecraft:sequence', 'sequence': [
            {'type': 'minecraft:condition', 'if_true': {'type': 'minecraft:vertical_gradient', 'random_name': 'minecraft:bedrock_floor',
                                                         'true_at_and_below': {'above_bottom': 0}, 'false_at_and_above': {'above_bottom': 5}},
             'then_run': {'type': 'minecraft:block', 'result_state': block('minecraft:bedrock')}},
            {'type': 'minecraft:condition', 'if_true': {'type': 'minecraft:stone_depth', 'offset': 0, 'surface_type': 'floor',
                                                         'add_surface_depth': False, 'secondary_depth_range': 0},
             'then_run': {'type': 'minecraft:sequence', 'sequence': [
                 # Each ground biome has its own colour of soul sand (tools/sand_assets.py).
                 {'type': 'minecraft:condition', 'if_true': {'type': 'minecraft:biome', 'biome_is': ['magicboom:' + biome]},
                  'then_run': {'type': 'minecraft:block', 'result_state': block('magicboom:' + sand)}}
                 for sand, biome in (('dread_sand', 'dread_depths'), ('umbral_sand', 'black_forest'),
                                     ('blood_sand', 'blood_forest'), ('ghost_sand', 'ghost_forest'))
             ] + [{'type': 'minecraft:condition', 'if_true': {'type': 'minecraft:biome', 'biome_is': ['magicboom:barren_wastes']},
                   'then_run': {'type': 'minecraft:block', 'result_state': block('minecraft:coarse_dirt')}},
                  {'type': 'minecraft:block', 'result_state': block('minecraft:soul_sand')}]}},
            {'type': 'minecraft:condition', 'if_true': {'type': 'minecraft:stone_depth', 'offset': 0, 'surface_type': 'floor',
                                                         'add_surface_depth': True, 'secondary_depth_range': 0},
             'then_run': {'type': 'minecraft:block', 'result_state': block('minecraft:soul_soil')}},
        ]},
    })

    # Bare land: no trees, no plants, no pools; only coarse dirt, rocks and the cracks the carvers cut.
    name, (sky, fog, water, particle, prob, _, trees, mobs) = 'dread_depths', GROUND['dread_depths']
    bare = ground_biome(name, sky, fog, water, particle, prob, trees, mobs[:3])
    bare['features'][1] = []
    bare['features'][9] = []
    put('worldgen/biome/barren_wastes.json', bare)

    # Ravines that open the surface: wide canyons and thin deep fissures.
    for carver, probability, y_scale, width in (('canyon', 0.02, 3.0, 6.0), ('fissure', 0.035, 6.0, 2.0)):
        put('worldgen/configured_carver/%s.json' % carver, {'type': 'minecraft:canyon', 'config': {
            'probability': probability,
            'y': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': 52}, 'max_inclusive': {'absolute': 68}},
            'yScale': y_scale, 'lava_level': {'above_bottom': 8}, 'replaceable': '#magicboom:carvable',
            'vertical_rotation': {'type': 'minecraft:uniform', 'min_inclusive': -0.125, 'max_exclusive': 0.125},
            'shape': {'distance_factor': {'type': 'minecraft:uniform', 'min_inclusive': 0.75, 'max_exclusive': 1.0},
                      'thickness': {'type': 'minecraft:trapezoid', 'min': 0.0, 'max': width, 'plateau': width / 3},
                      'width_smoothness': 3, 'horizontal_radius_factor': {'type': 'minecraft:uniform', 'min_inclusive': 0.75, 'max_exclusive': 1.0},
                      'vertical_radius_default_factor': 1.0, 'vertical_radius_center_factor': 0.0}}})
    put('tags/block/carvable.json', {'values': ['minecraft:deepslate', 'minecraft:soul_sand', 'minecraft:soul_soil', 'minecraft:coarse_dirt']
                                     + ['magicboom:' + n for n in SANDS]})

    entries = [{'biome': 'magicboom:barren_wastes', 'parameters': {
        'temperature': [-2.0, 2.0], 'humidity': [-2.0, 2.0], 'continentalness': [0.7, 2.0], 'erosion': 0, 'weirdness': [-2.0, 2.0],
        'depth': [0.5, 1.0], 'offset': 0}}]
    for name, (*_, t, h) in REALMS.items():
        entries.append({'biome': 'magicboom:' + name, 'parameters': {
            'temperature': t, 'humidity': h, 'continentalness': [-2.0, 2.0], 'erosion': 0, 'weirdness': [-2.0, 2.0],
            'depth': [-1.0, 0.0], 'offset': 0}})
    for name, (_, _, _, _, _, weird, _, _) in GROUND.items():
        entries.append({'biome': 'magicboom:' + name, 'parameters': {
            'temperature': [-2.0, 2.0], 'humidity': [-2.0, 2.0], 'continentalness': [-2.0, 0.7], 'erosion': 0, 'weirdness': weird,
            'depth': [0.5, 1.0], 'offset': 0}})
    put('dimension/regnum.json', {'type': 'magicboom:regnum', 'generator': {
        'type': 'minecraft:noise', 'settings': 'magicboom:regnum',
        'biome_source': {'type': 'minecraft:multi_noise', 'biomes': entries}}})

    # The islands' realms (the old single biome stays for worlds made before the realms), and the ground.
    put('tags/worldgen/biome/regnum.json', {'values': ['magicboom:regnum'] + ['magicboom:' + n for n in REALMS]})
    put('tags/worldgen/biome/ground.json', {'values': ['magicboom:' + n for n in GROUND] + ['magicboom:barren_wastes']})

    # Features: ores (more of them than vanilla), deep geodes, mana lakes, obsidian, trees.
    for name, (ore, deep, size, count, low, high) in ORES.items():
        put('worldgen/configured_feature/ore_%s.json' % name, ore_feature(ore, deep, size))
        put('worldgen/placed_feature/ore_%s.json' % name, placed(
            'magicboom:ore_' + name, {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
            {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': low}, 'max_inclusive': {'absolute': high}}},
            {'type': 'minecraft:biome'}))
    put('worldgen/configured_feature/ore_obsidian.json', ore_feature('obsidian', 'obsidian', 7))
    put('worldgen/placed_feature/ore_obsidian.json', placed(
        'magicboom:ore_obsidian', {'type': 'minecraft:count', 'count': 8}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': -64}, 'max_inclusive': {'absolute': 24}}},
        {'type': 'minecraft:biome'}))
    # Geodes only deep down: vanilla's reach y 30, which would break through the ground's surface.
    put('worldgen/placed_feature/deep_amethyst_geode.json', placed(
        'minecraft:amethyst_geode', {'type': 'minecraft:rarity_filter', 'chance': 16}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': -58}, 'max_inclusive': {'absolute': -16}}},
        {'type': 'minecraft:biome'}))
    put('worldgen/configured_feature/mana_lake.json', {'type': 'minecraft:lake', 'config': {
        'fluid': {'type': 'minecraft:simple_state_provider', 'state': block('magicboom:mana_pool', {'level': '0'})},
        'barrier': {'type': 'minecraft:simple_state_provider', 'state': block('minecraft:soul_soil')}}})
    put('worldgen/placed_feature/mana_lake.json', placed(
        'magicboom:mana_lake', {'type': 'minecraft:rarity_filter', 'chance': 5}, {'type': 'minecraft:in_square'}, LAKE_SHIFT,
        {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}, {'type': 'minecraft:biome'}))
    for pool in POOLS.values():
        put('worldgen/configured_feature/%s_lake.json' % pool, {'type': 'minecraft:lake', 'config': {
            'fluid': {'type': 'minecraft:simple_state_provider', 'state': block('magicboom:' + pool, {'level': '0'})},
            'barrier': {'type': 'minecraft:simple_state_provider', 'state': block('minecraft:soul_soil')}}})
        put('worldgen/placed_feature/%s_lake.json' % pool, placed(
            'magicboom:%s_lake' % pool, {'type': 'minecraft:rarity_filter', 'chance': 5}, {'type': 'minecraft:in_square'}, LAKE_SHIFT,
            {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}, {'type': 'minecraft:biome'}))
    on_soul_sand = {'type': 'minecraft:block_predicate_filter', 'predicate': {
        'type': 'minecraft:matching_blocks', 'blocks': ['minecraft:soul_sand', 'magicboom:dread_sand', 'magicboom:umbral_sand',
                                                      'magicboom:blood_sand', 'magicboom:ghost_sand'], 'offset': [0, -1, 0]}}
    for name in TREES:
        put('worldgen/configured_feature/%s_tree.json' % name, tree_feature(name))
        for kind, mods in (('forest', [{'type': 'minecraft:count', 'count': 9}]),
                           ('sparse', [{'type': 'minecraft:rarity_filter', 'chance': 4}])):
            put('worldgen/placed_feature/%s_%s.json' % (name, kind), placed(
                'magicboom:%s_tree' % name, *mods, {'type': 'minecraft:in_square'},
                {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}, on_soul_sand, {'type': 'minecraft:biome'}))

    # Life on the ground: grass, flowers, mushrooms, boulders and bones in each ground biome.
    def plant(name):
        tall = name.endswith('*')
        return block('minecraft:' + name.rstrip('*'), {'half': 'lower'} if tall else None)
    for biome_name, patches in PATCHES.items():
        for patch, (plants, tries, spread, chance, count) in patches.items():
            plants = [(n, w) for n, w in plants if w]
            if patch == 'bones':
                provider = {'type': 'minecraft:simple_state_provider', 'state': block('minecraft:bone_block', {'axis': 'y'})}
            else:
                provider = {'type': 'minecraft:weighted_state_provider', 'entries': [{'weight': w, 'data': plant(n)} for n, w in plants]}
            put('worldgen/configured_feature/%s_%s.json' % (biome_name, patch), {'type': 'minecraft:random_patch', 'config': {
                'tries': tries, 'xz_spread': spread, 'y_spread': 3, 'feature': {
                    'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': provider}},
                    'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [
                        {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'},
                        {'type': 'minecraft:matching_block_tag', 'tag': 'minecraft:dirt', 'offset': [0, -1, 0]}]}}]}}})
            mods = ([{'type': 'minecraft:rarity_filter', 'chance': chance}] if chance else [{'type': 'minecraft:count', 'count': count}])
            put('worldgen/placed_feature/%s_%s.json' % (biome_name, patch), placed(
                'magicboom:%s_%s' % (biome_name, patch), *mods, {'type': 'minecraft:in_square'},
                {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'}, {'type': 'minecraft:biome'}))
        put('worldgen/configured_feature/rock_%s.json' % biome_name, {'type': 'minecraft:forest_rock', 'config': {
            'state': block('minecraft:' + ROCKS[biome_name])}})
        put('worldgen/placed_feature/rock_%s.json' % biome_name, placed(
            'magicboom:rock_' + biome_name, {'type': 'minecraft:count', 'count': 1}, {'type': 'minecraft:in_square'},
            {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'}, {'type': 'minecraft:rarity_filter', 'chance': 3}, {'type': 'minecraft:biome'}))
    # The ground sands count as dirt, so grass, flowers, ferns and mushrooms root in them.
    put('../minecraft/tags/block/dirt.json', {'replace': False, 'values': ['magicboom:' + n for n in SANDS]})
    # Structures.
    put('worldgen/structure/plant_island.json', {
        'type': 'magicboom:plant_island', 'biomes': '#magicboom:regnum', 'step': 'surface_structures',
        'terrain_adaptation': 'none', 'spawn_overrides': {}})
    put('worldgen/structure/wizard_village.json', {
        'type': 'magicboom:wizard_village', 'biomes': '#magicboom:ground', 'step': 'surface_structures',
        'terrain_adaptation': 'none', 'spawn_overrides': {'monster': {'bounding_box': 'full', 'spawns': []}}})
    put('worldgen/structure_set/wizard_villages.json', {
        'structures': [{'structure': 'magicboom:wizard_village', 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'salt': 731905228, 'spacing': 40, 'separation': 12}})
    put('worldgen/structure/ascent_pylon.json', {
        'type': 'magicboom:ascent_pylon', 'biomes': '#magicboom:ground', 'step': 'surface_structures',
        'terrain_adaptation': 'none', 'spawn_overrides': {'monster': {'bounding_box': 'full', 'spawns': []}}})
    put('worldgen/structure_set/ascent_pylons.json', {
        'structures': [{'structure': 'magicboom:ascent_pylon', 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'salt': 918275634, 'spacing': 26, 'separation': 10}})
    put('worldgen/structure/cave_ruin.json', {
        'type': 'magicboom:cave_ruin', 'biomes': '#magicboom:ground', 'step': 'underground_structures',
        'terrain_adaptation': 'none', 'spawn_overrides': {}})
    put('worldgen/structure_set/cave_ruins.json', {
        'structures': [{'structure': 'magicboom:cave_ruin', 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'salt': 220981347, 'spacing': 9, 'separation': 4}})

    # The marauders' camps (docs/world.md section 4.4): the cult's headquarters; only the guards it was built with; nothing hostile spawns inside.
    put('worldgen/structure/marauder_camp.json', {
        'type': 'magicboom:marauder_camp', 'biomes': '#magicboom:ground', 'step': 'surface_structures',
        'terrain_adaptation': 'none', 'spawn_overrides': {'monster': {'bounding_box': 'full', 'spawns': []}}})
    put('worldgen/structure_set/marauder_camps.json', {
        'structures': [{'structure': 'magicboom:marauder_camp', 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'salt': 482915307, 'spacing': 64, 'separation': 24,
                      'exclusion_zone': {'other_set': 'magicboom:wizard_villages', 'chunk_count': 4}}})
    def spoils(name, weight, lo=1, hi=1):
        return {'type': 'minecraft:item', 'name': name, 'weight': weight,
                'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]}
    put('loot_table/chests/marauder_camp.json', {'type': 'minecraft:chest', 'pools': [
        {'rolls': {'type': 'minecraft:uniform', 'min': 4, 'max': 7}, 'bonus_rolls': 0, 'entries': [
            spoils('magicboom:dread_essence', 12, 2, 5), spoils('minecraft:gold_ingot', 10, 2, 6), spoils('minecraft:emerald', 8, 1, 4),
            spoils('minecraft:iron_ingot', 8, 2, 6), spoils('minecraft:redstone', 6, 3, 9), spoils('minecraft:lapis_lazuli', 6, 3, 8),
            spoils('minecraft:amethyst_shard', 6, 2, 6), spoils('minecraft:obsidian', 4, 1, 3), spoils('minecraft:soul_lantern', 4),
            spoils('minecraft:book', 4, 1, 2), spoils('minecraft:golden_apple', 2), spoils('minecraft:diamond', 1)]}]})
    # What the cave ruins' chests hold: the wands' materials, mostly.
    def item(name, weight, lo=1, hi=1):
        return {'type': 'minecraft:item', 'name': name, 'weight': weight,
                'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]}
    put('loot_table/chests/regnum_ruin.json', {'type': 'minecraft:chest', 'pools': [
        {'rolls': {'type': 'minecraft:uniform', 'min': 3, 'max': 6}, 'bonus_rolls': 0, 'entries': [
            item('minecraft:redstone', 10, 3, 9), item('minecraft:lapis_lazuli', 8, 2, 7), item('minecraft:gold_ingot', 8, 1, 4),
            item('minecraft:emerald', 5, 1, 3), item('minecraft:bone_meal', 8, 2, 8), item('minecraft:obsidian', 6, 1, 3),
            item('minecraft:amethyst_shard', 8, 2, 6), item('minecraft:soul_lantern', 4), item('minecraft:book', 4, 1, 2),
            item('minecraft:diamond', 1)]}]})
    return OUT


def main():
    out = files()
    if '--check' in sys.argv:
        stale = [p for p, data in out.items() if not os.path.exists(p) or open(p, 'rb').read() != data]
        for p in stale:
            print('out of date: ' + os.path.relpath(p))
        sys.exit(1 if stale else 0)
    for path, data in out.items():
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'wb') as f:
            f.write(data)
    print('wrote %d files' % len(out))


if __name__ == '__main__':
    main()
