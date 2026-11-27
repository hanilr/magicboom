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

- `school`: `ignis`, `terra`, `ventus`, `lumen`, `arcanum`, `umbra`
- `piece`: `hood`, `robe`, `leggings`, `boots`

Example: `uniform_lumen_robe`

## 2. Blocks

| ID | Purpose |
|---|---|
| `wand_crafting_table` | Three-slot wand crafting |
| `wand_repair_table` | Wand repair with wood planks |
| `dark_altar` | Dark pact ritual |
| `regnum_portal` | Portal surface block |
| `banner_ignis` | School banner |
| `banner_terra` | School banner |
| `banner_ventus` | School banner |
| `banner_lumen` | School banner |
| `banner_arcanum` | School banner |
| `banner_umbra` | School banner |

The shrine, towers, and arenas are built from vanilla blocks.

## 3. Entities

### Normal mobs (12)

| School | ID | Name |
|---|---|---|
| Ignis | `ember_imp` | Ember Imp |
| Ignis | `cinder_hound` | Cinder Hound |
| Terra | `root_crawler` | Root Crawler |
| Terra | `thorn_beast` | Thorn Beast |
| Ventus | `gale_wisp` | Gale Wisp |
| Ventus | `storm_falcon` | Storm Falcon |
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
| Ventus | `tempest_herald` | Tempest Herald |
| Lumen | `light_warden` | Light Warden |
| Arcanum | `thread_weaver` | Thread Weaver |
| Umbra | `hollow_knight` | Hollow Knight |

### Bosses (6)

| School | ID | Name |
|---|---|---|
| Ignis | `pyraxis` | Pyraxis, the Ashen King |
| Terra | `terramach` | Terramach, the Buried Titan |
| Ventus | `zephyros` | Zephyros, the Screaming Gale |
| Lumen | `solara` | Solara, the First Light |
| Arcanum | `aetheron` | Aetheron, the Unwritten |
| Umbra | `nox` | Nox, the Hollow Crown |

### NPCs (9)

| ID | Name | Role |
|---|---|---|
| `keeper` | The Keeper | Story, builds the portal |
| `master_ignis` | Master of Embers | Ignis quests |
| `master_terra` | Master of Roots | Terra quests |
| `master_ventus` | Master of Currents | Ventus quests |
| `master_lumen` | Master of Dawn | Lumen quests |
| `master_arcanum` | Master of Threads | Arcanum quests |
| `master_umbra` | Master of Ash | Umbra quests |
| `wandering_mage` | Wandering Mage | Trades potions and knowledge |
| `rogue_mage` | Rogue Mage | Hostile, drops a wand |

## 4. Dimension

| ID | Name |
|---|---|
| `magicboom:regnum` | Regnum Arcanum |

## 5. Totals

| Category | Count |
|---|---|
| Items | 145 |
| Blocks | 10 |
| Entities | 33 |
| Dimensions | 1 |

Item count: 5 books + 112 wands + 4 potions + 24 uniforms = 145.
