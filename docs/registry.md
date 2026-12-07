# Magic Boom — Registry

Every item, block, entity, and dimension the mod adds. All IDs use the `magicboom:` namespace.

---

## 1. Items

### Spell books (5)

| ID | Tier |
|---|---|
| `coal_spell_book` | 1 |
| `iron_spell_book` | 2 |
| `gold_spell_book` | 3 |
| `diamond_spell_book` | 4 |
| `netherite_spell_book` | 5 |

### Wands (112)

Pattern: `wand_<size>_<texture>_<color>`

- `size`: `mini`, `small`, `medium`, `large`
- `texture`: `thin`, `thick`, `branchy`, `smooth`
- `color`: `red`, `blue`, `green`, `yellow`, `white`, `black`, `purple`

Example: `wand_medium_branchy_purple`

### Potions (4)

| ID | Effect |
|---|---|
| `potio_minor` | 50% mana |
| `potio_maior` | 100% mana |
| `elixir` | 150% mana + faster regeneration |
| `potio_growth` | Permanent +1 max mana |

### Uniforms (24)

Pattern: `uniform_<school>_<piece>`

- `school`: `ignis`, `terra`, `aer`, `lumen`, `arcanum`, `umbra`
- `piece`: `hood`, `robe`, `leggings`, `boots`

Example: `uniform_lumen_robe`

### School materials (6)

`ember`, `living_root`, `storm_feather`, `light_shard`, `rune_fragment`, `umbral_ash`

### School artifacts (6)

Pattern: `artifact_<school>` — effects in `docs/combat.md`.

### School keys (6)

Pattern: `school_key_<school>` — opens the school's `school_vault`.

### Other items (2)

| ID | Purpose |
|---|---|
| `lore_book` | Written book in the black shrine chest describing the schools (for now a vanilla written book from the loot table) |
| `nether_star_fragment` | `potio_growth` ingredient; 1 nether star crafts into 4 |

### Wand plant branches (8)

Pattern: `<plant>_branch` for `stevia`, `genista`, `atriplex`, `celtis`, `fraxinus`, `photinia`,
`echinacea`, `vitex`; the wand crafting table's size and texture inputs.

### Spawn eggs (38)

Pattern: `<entity>_spawn_egg`, one for every mob, boss, NPC, and forbidden enemy below. Summons,
projectiles, and the spell portal have no egg.

### Block items (42)

Every block in section 2 has an item, except `regnum_portal`, `magic_light`, `force_wall`, and
`launch_pad`.

## 2. Blocks

| ID | Purpose |
|---|---|
| `wand_crafting_table` | Three-slot wand crafting |
| `wand_repair_table` | Wand repair with wand plant planks |
| `dark_altar` | Dark pact ritual |
| `quest_board` | Shows a master's quests and progress |
| `training_dummy` | Takes spell hits and shows the damage dealt |
| `school_vault` | Tower vault; opened with the school key |
| `arena_altar` | Starts an arena fight (M7c) |
| `arena_rift` | Arena hazard pad: throws a player across the floor (M7c) |
| `arena_vent` | Ignis arena hazard: erupts every 8 s from phase 2 on (M8) |
| `arena_quicksand` | Terra arena hazard: slows players near it from phase 2 on (M8) |
| `dark_altar` | Forbidden district altar: a wither rose charges it, a click opens the dark pact (M8) |
| `arena_shadow` | Umbra arena hazard: a shadow pool that drains 1 mana a second from players near it from phase 2 on (M8) |
| `arena_flash` | Lumen arena hazard: a flash lamp that blinds players near it every 8 s from phase 2 on (M8) |
| `arena_gust` | Aer arena hazard: a gust vent that throws players outward every 8 s from phase 2 on (M8) |
| `force_wall` | One cell of `barrier`'s wall; removes itself after its scheduled tick, no item (M8) |
| `magic_light` | Light placed by `light` (Lux); removes itself after 60s |
| `force_wall` | Wall placed by `barrier` (Obex); removes itself after 5s |
| `regnum_portal` | Portal surface block |
| `launch_pad` | Throws a player who knows `Pervenire` off the Regnum hub |
| `banner_ignis` | School banner |
| `banner_terra` | School banner |
| `banner_aer` | School banner |
| `banner_lumen` | School banner |
| `banner_arcanum` | School banner |
| `banner_umbra` | School banner |

### Wand plant blocks (30)

For each of `stevia`, `genista`, `atriplex`, `celtis`, `fraxinus`, `photinia`, `vitex`:
`<plant>_log`, `<plant>_planks`, `<plant>_leaves`, `<plant>_sapling` (28); plus `echinacea` (a
flower) and `echinacea_planks`.

The shrine, towers, and arenas are built from vanilla blocks.

## 3. Entities

### Normal mobs (12)

| School | ID | Name |
|---|---|---|
| Ignis | `ember_imp` | Ember Imp |
| Ignis | `cinder_hound` | Cinder Hound |
| Terra | `root_crawler` | Root Crawler |
| Terra | `thorn_beast` | Thorn Beast |
| Aer | `gale_wisp` | Gale Wisp |
| Aer | `storm_falcon` | Storm Falcon |
| Lumen | `radiant_moth` | Radiant Moth |
| Lumen | `dawn_sentinel` | Dawn Sentinel |
| Arcanum | `rune_construct` | Rune Construct |
| Arcanum | `mirror_wisp` | Mirror Wisp |
| Umbra | `shade` | Shade |
| Umbra | `grave_wisp` | Grave Wisp |

### Elite mobs (6)

| School | ID | Name |
|---|---|---|
| Ignis | `flame_warden` | Flame Warden |
| Terra | `stone_sentinel` | Stone Sentinel |
| Aer | `tempest_herald` | Tempest Herald |
| Lumen | `light_warden` | Light Warden |
| Arcanum | `thread_weaver` | Thread Weaver |
| Umbra | `hollow_knight` | Hollow Knight |

### Bosses (6)

| School | ID | Name |
|---|---|---|
| Ignis | `pyraxis` | Pyraxis, the Ashen King |
| Terra | `terramach` | Terramach, the Buried Titan |
| Aer | `zephyros` | Zephyros, the Screaming Gale |
| Lumen | `solara` | Solara, the First Light |
| Arcanum | `aetheron` | Aetheron, the Unwritten |
| Umbra | `tenebris` | Tenebris, the Hollow Crown |

### NPCs (10)

| ID | Name | Role |
|---|---|---|
| `keeper` | The Keeper | Story, builds the portal |
| `island_guardian` | The Island Guardian | Teaches `Pervenire` on the Regnum hub |
| `master_ignis` | Master of Embers | Ignis quests |
| `master_terra` | Master of Roots | Terra quests |
| `master_aer` | Master of Currents | Aer quests |
| `master_lumen` | Master of Dawn | Lumen quests |
| `master_arcanum` | Master of Threads | Arcanum quests |
| `master_umbra` | Master of Ash | Umbra quests |
| `wandering_mage` | Wandering Mage | Trades potions and knowledge |
| `rogue_mage` | Rogue Mage | Hostile, drops a wand |

### Forbidden enemies (4)

| ID | Tier |
|---|---|
| `dread_shade` | 1 |
| `dread_stalker` | 2 |
| `dread_revenant` | 3 |
| `dread_lord` | 4 |

### Summons (5)

| ID | Spell |
|---|---|
| `undead_servant` | `raise_dead` |
| `demon_servant` | `demon` |
| `familiar` | `familiar` |
| `sentry` | `sentry` |
| `spectral_wolf` | `spectral_wolf` |

### Spell entities (3)

| ID | Purpose |
|---|---|
| `spell_projectile` | Every projectile spell; the spell ID decides its look and behavior |
| `spell_portal` | One end of the `portal` spell's portal pair |
| `polymorph_chicken` | The chicken a mob becomes under `polymorph`; it carries the saved mob |

## 3b. Effects, Components, and Tags

| ID | Kind | Purpose |
|---|---|---|
| `gliding` | Mob effect | Pervenire's glide |
| `marked` | Mob effect | `mark`: the bearer takes more damage |
| `confused` | Mob effect | `confuse`: a player's movement keys are reversed, a mob stumbles |
| `mirror_ward` | Mob effect | `mirror_ward`: the next spell that lands is cast back |
| `book_upgrade` | Recipe serializer | Shapeless recipe that keeps the old spell book's components |
| `water_bottle` | Recipe serializer | Shapeless recipe whose bottle must hold water (the potions) |
| `mana_surge` | Mob effect | The elixir: mana regenerates twice as fast for 10 s |
| `selected_spell` | Item component | A spell book's selected spell |
| `wand` | Item component | A wand's durability, failed casts, and active slot |
| `temporary_enchantment` | Item component | The enchantment `enchant` lent the item and when it ends |
| `peaceful` | Entity type tag | Villager-type creatures; harming them costs forbidden points |
| `bosses` | Entity type tag | Creatures spells cannot swap, polymorph, or confuse |
| `school_mobs/arcanum` | Entity type tag | The Arcanum creatures, for the Trial of Entry and the spawner |
| `school_mobs/ignis` | Entity type tag | The Ignis creatures, for the Trial of Entry and the spawner |
| `school_mobs/terra` | Entity type tag | The Terra creatures, for the Trial of Entry and the spawner |
| `school_mobs/umbra` | Entity type tag | The Umbra creatures, for the Trial of Entry and the spawner |
| `school_mobs/lumen` | Entity type tag | The Lumen creatures, for the Trial of Entry and the spawner |
| `school_mobs/aer` | Entity type tag | The Aer creatures, for the Trial of Entry and the spawner |
| `natural_ground` | Block tag | Blocks that count as natural ground for `artifact_terra` |
| `wand_planks` | Item tag | Planks the wand repair table accepts |

## 4. Dimension

| ID | Name |
|---|---|
| `magicboom:regnum` | Regnum Arcanum |

## 5. Totals

| Category | Count |
|---|---|
| Items | 293 |
| Blocks | 53 |
| Entities | 67 |
| Dimensions | 1 |

Item count: 5 books + 112 wands + 4 potions + 24 uniforms + 6 materials + 6 artifacts + 6 keys +
2 other + 8 branches + 38 spawn eggs + 42 block items = 253.

Block count: 22 + 30 wand plant blocks + `launch_pad` = 53.

Entity count: 12 normal + 6 elite + 6 bosses + 10 NPCs + 4 forbidden enemies + 5 summons + 3 spell
entities = 46.

Spells are data, not registry entries: the 73 roster spells plus the 7 wand-only `bolt` variants
(`docs/design.md`, section 4) are loaded from JSON.

## Sounds (owner decision, 2026-12-06)

Every spell (`spell.<name>`), creature (`entity.<name>.ambient|hurt|death`), the dread sands and dreadwood (`block.dread_sand.*`, `block.dread_wood.*`), the machines (`interact.*`), the portal (`portal.ambient`, `portal.arrive`) and the quest and school chimes have their own sound. They are synthesised by `python tools/sounds.py`, which writes the `.ogg` files, `sounds.json` and the subtitles; `ModSounds` registers whatever `sounds.json` lists. A game test checks that each spell and creature has a sound and a file.

## Textures (owner decisions, 2026-12-06)

All 77 block and 78 item textures are drawn from zero at 64×64 by `tools/art64.py` (with `art64_blocks.py` and `art64_items.py`; needs numpy and scipy): shapes, colour ramps with a cool shadow and a warm light, a light from the top left and, for items, a dark outline. Blocks are tileable and low in contrast (easy on the eyes). Run `python tools/art64.py` for everything, or with names for a few; `python tools/art64.py --sheet out.png --scale 3 name ...` makes a contact sheet to look at. The wand tip (`wand_tip_*`) is grey on purpose: the client tints it with the wand's colour.

Creature skins and the school uniform layers worn on the body are drawn from zero too, at 4× the vanilla layout (256×256 for the zombie and villager layouts, 256×128 for the ghast, wolf, blaze, spider, pig and chicken layouts and for the armor): `tools/mob_skins.py` and `tools/mob_skins2.py` (a style table per creature: material, glow, eyes, helm, body, arms, legs) and `tools/armor_skins.py` (layer 1: hood, robe with sleeves, boots; layer 2: waist and trousers; transparent where the face and hands show). The engine is `tools/mobart.py`. `python tools/mob_skins.py --preview out.png [names]` shows front views. `tools/hires.py` (a plain scaler) is no longer used.
