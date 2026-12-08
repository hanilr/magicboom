# Magic Boom — Technical Design

Data formats, saved player data, code architecture, networking, and testing.

---

## 1. Data Formats

All game data is JSON, loaded from `data/magicboom/` in the mod jar and overridden by datapacks.
The spell JSON is the **only** source of per-spell numbers; the server config holds global values
(section 5).

### 1.1 Spell

```json
{
  "id": "magicboom:bolt",
  "display_name": "Pessulus",
  "effect": "magicboom:projectile_damage",
  "school": "arcanum",
  "tags": ["attack", "combat"],
  "forbidden": false,
  "forbidden_points": 0,
  "target": "projectile",
  "mana_cost": 2,
  "cooldown_ticks": 20,
  "damage": 4.0,
  "heal": 0.0,
  "absorb": 0.0,
  "range": 24.0,
  "duration_ticks": 0,
  "radius": 0.0,
  "knockback": 0.0,
  "status_effects": [],
  "sound": "arcane_cast",
  "projectile": {
    "speed": 1.2,
    "gravity": 0.0,
    "homing": false
  },
  "allowed_sources": ["verbal", "book", "wand"]
}
```

Field notes:

- `display_name` — the incantation the player types. It is the same in every language and is not
  translated; the description shown in GUIs uses the lang key `spell.magicboom.<id>.desc`. Wand-only
  variants omit it (`"display_name": null`) and cannot be cast verbally.
- `effect` — the ID of the effect class in `spell/effect/` that runs the spell. Many spells share an
  effect type (for example `projectile_damage`, `area_damage`, `apply_status`, `teleport`,
  `summon`); a new spell needs a new class only when no existing effect type fits.
- `status_effects` — status effects applied on hit, each
  `{ "id": "minecraft:slowness", "duration_ticks": 60, "amplifier": 0 }`.
- `target` — `projectile`, `raycast`, `target`, `area`, `ground`, `self`, `summon`.
- `cooldown_ticks` — 20 ticks = 1 second.
- `duration_ticks` — 0 for instant spells.
- `radius` — only used by `area` and `ground` spells.
- `absorb` — damage absorbed by protection spells such as `ward`; 0 when the spell does not absorb.
- `variant_of` — optional; the spell this one is a variant of. A variant counts as learned when its
  parent is learned and shares its parent's cooldown timer (the wand-only `bolt` variants).
- `projectile.ignite_ticks` — optional, default 0; how long a projectile sets what it hits on fire.
  A projectile also applies the spell's `status_effects` and `armor_pierce` to what it hits.
- `knockback` — knockback strength in blocks for spells that push their target; 0 when the spell
  does not push.
- `projectile` — only present for `projectile` spells.
- `armor_pierce` — optional share of the target's armor the spell ignores, 0 to 1 (default 0); used
  by `shatter` (0.5).
- `amount` — optional, default 0; a share or count that only some effects use: `repair` restores
  this share of the item's durability (0.25), and `mark` raises the damage its target takes by this
  share (0.3).
- `projectile.homing` — optional, default false; the projectile turns toward the nearest creature
  ahead of it (`seeker`).
- `projectile.count` and `projectile.spread` — optional, default 1 and 0; one cast fires `count`
  projectiles, each turned up to `spread` degrees at random (`swarm`: 5 and 6).
- `projectile.bounces` — optional, default 0; after a hit the projectile flies on to the nearest
  creature it has not hit yet, this many times (`ricochet`: 3).

### 1.2 Spell book

```json
{
  "id": "magicboom:iron_spell_book",
  "tier": 2,
  "power_range": [0.8, 1.0],
  "entries": [
    { "spell": "magicboom:bolt", "cast_level": "MAX" },
    { "spell": "magicboom:light", "cast_level": "LOWEST" },
    { "spell": "magicboom:force_push", "cast_level": "LOWEST" },
    { "spell": "magicboom:ward", "cast_level": "MAX" },
    { "spell": "magicboom:mend", "cast_level": "MAX" },
    { "spell": "magicboom:unlock", "cast_level": "LOWEST" }
  ]
}
```

`cast_level` is `MAX` or `LOWEST`.

Books live in `data/<namespace>/spell_books/<name>.json`; the book id is also the book item id. The
JSON is the only source of a book's power range and contents. An entry whose spell is not loaded
(or cannot be cast from a book) is hidden in game and shows up once the spell exists; a forbidden
spell in a book makes the whole file invalid.

### 1.3 Wand

The 112 wand items are fixed (one per size, texture, and color); what each attribute means is
data. Each of the 15 attribute values has one part file,
`data/<namespace>/wand_parts/<kind>_<name>.json`:

```json
{
  "kind": "size",
  "name": "medium",
  "spell": "magicboom:fire_burst",
  "ingredient": "minecraft:oak_log",
  "power": 1.1,
  "cooldown_multiplier": 1.2
}
```

- `kind` — `size`, `texture`, or `color`; `name` must be one of that kind's values.
- `spell` — the spell the attribute grants. A wand's spells are its size, texture, and color parts'
  spells, in that order; the color's is the wand-only `bolt` variant (`docs/design.md`, section 4).
- `ingredient` — the wand crafting table input for this attribute: an item id, or `#namespace:path`
  for an item tag.
- `power`, `cooldown_multiplier` — optional, default 1.0, positive; only read from size parts.

Durability and the failed-cast threshold are server config (section 5), not part data. A wand
stack keeps its state in the `magicboom:wand` item component: durability, maximum, failed casts,
the rolled threshold, and the active slot.

### 1.4 Mob

```json
{
  "id": "magicboom:pyraxis",
  "type": "boss",
  "school": "ignis",
  "health": 300.0,
  "damage": 10.0,
  "abilities": ["fire_nova", "flame_trail", "meteor_rain"],
  "arena": "arena_ignis"
}
```

## 2. Saved Data

### 2.1 Player data

Stored per player on the server in a world-level `SavedData` keyed by player UUID. This is plain
vanilla code, so it works the same on both loaders.

```json
{
  "wizard_level": 5,
  "wizard_xp": 120,
  "max_mana_bonus": 2,
  "current_mana": 7.5,
  "data_version": 1,
  "learned_spells": ["magicboom:bolt", "magicboom:light"],
  "cooldowns": { "magicboom:bolt": 1234567 },
  "daily_cast_xp": 40,
  "daily_cast_xp_day": 42,
  "forbidden_points": 0,
  "discovered_schools": ["ignis"],
  "cleared_areas": ["arena_ignis"],
  "growth_potions_used": 1,
  "last_forbidden_check_day": 42,
  "joined_keeper": true,
  "keeper_stage": "portal_activated",
  "refused_shrines": [],
  "last_portal": { "dimension": "minecraft:overworld", "pos": [120, 64, -340] },
  "shrine_bonus_claimed": true,
  "quests": {
    "ignis": { "stage": "knowledge", "kills": 10, "casts": 12, "mastered": false }
  },
  "boss_kills": ["magicboom:pyraxis"],
  "active_forbidden_enemy": null,
  "last_stand_ready_at": 0,
  "pocket": []
}
```

Rules:

- Data is written on change, not every tick.
- Data survives death and dimension changes.
- `last_forbidden_check_day` prevents double checks on the same day.
- `cooldowns` stores the game time each cooldown ends, so cooldowns survive a relog.
- `data_version` allows migrating old saves when the format changes.
- Live mana changes every tick, so the server keeps it in memory and writes `current_mana` when the
  player leaves, when the world saves, and when the server stops.
- A player seen for the first time starts with a full mana bar.

Implemented so far (data version 7): `current_mana`, `max_mana_bonus`, `data_version`,
`learned_spells`, `cooldowns`, `wizard_level`, `wizard_xp` (XP toward the next level),
`daily_cast_xp`, `daily_cast_xp_day`, `forbidden_points`, `last_forbidden_check_day`,
`joined_keeper`, `keeper_stage` (the furthest dialogue stage reached), `refused_shrines` (shrine ids,
the template origins), `last_portal` (`dimension` and packed `pos`), `shrine_bonus_claimed`, and
`pocket` (the Sinus items as saved item tags with their `Slot`), `quests` (per school: `stage`
— `none`, `entry`, `knowledge`, `mastery`, `mastered` — `kills`, and `casts`), and
`discovered_schools`, `boss_kills` (entity ids), `cleared_areas` (arena ids such as `arena_arcanum`),
and `opened_vaults` (school names). The other fields arrive with their systems. Version 2 saves load at level 1 with no XP or points; version 3 saves load as not joined, at
`first_meeting`, with no portal and no bonus; version 4 saves load with an empty pocket; version 5
saves load with no quests and no discovered schools; version 6 saves load with no boss kills,
cleared areas, or opened vaults.

### 2.2 World data

Stored once per world in `SavedData`:

- Every generated black shrine: position, collapsed or not, and its portal (built, activated).
  Implemented as `world/ShrineRegistry` (`magicboom_shrines.dat` in the overworld): origin,
  rotation, `collapsed`, and `portal` (`none`, `built`, `open`); the rest of the shape follows from
  `world/ShrineLayout`. A shrine is added when its Keeper first ticks, because structure placement
  runs on worldgen threads.
- Whether the Regnum hub has been placed and at which version (`magicboom_regnum.dat` in the
  Regnum: `hub_version`, 1 = M6a plaza and gate, 2 = M6b launch pads and Island Guardian,
  3 = M7b Arcanum school, 4 = M7c Arcanum arena and tower vault, 5 = M8 Ignis school and arena, 6 = M8 Terra school and arena, 7 = M8 Aer school and arena, 8 = M8 Lumen school and arena, 9 = M8 Umbra school and arena, 10 = forbidden district island).
  What is new since an older hub's
  version is placed when the server starts.
- Arena state: last clear time. Implemented as `arena/ArenaData` (`magicboom_arenas.dat` in the
  Regnum: `last_clear` per arena id). A running fight is not saved: after a restart the arena is
  resting (if cleared before) or idle, and the creatures of a stopped fight (entity tag
  `magicboom.arena.<packed center>`) are removed.
- Active temporary blocks (`force_wall`) with their expiry time, so they are cleaned up after a
  crash.

`magic_light` does not need this list: it removes itself through a vanilla scheduled block tick,
which is saved with the chunk and so survives a crash or restart.

## 3. Architecture

### 3.1 Toolchain

- **Multi-loader setup:** Architectury Loom with the Architectury API, which provides shared
  registration, networking, events, and menus for `common/`.
- **Mappings:** official Mojang mappings with Parchment.
- **Versions:** Minecraft 1.21.1, Java 21. Exact NeoForge, Fabric Loader, Fabric API, and
  Architectury versions are pinned in `gradle.properties` at milestone M0.
- **Config:** a small codec-based JSON config in `common/` (no extra dependency); the server config
  is synced to clients on join.
- **Structures:** shrine, towers, hub, and arenas are `.nbt` structure templates built in a dev
  world with structure blocks.
- **Dimension:** a datapack dimension JSON with a custom chunk generator for the floating islands;
  the hub and school islands are placed at fixed coordinates.

### 3.2 Packages

```
com.magicboom
├── MagicBoom.java              constants, mod id
├── api/                        public extension points
├── platform/                   loader abstraction (services)
├── spell/
│   ├── Spell.java              data record
│   ├── SpellTarget.java
│   ├── SpellSchool.java
│   ├── SpellSource.java
│   ├── StatusEffectSpec.java
│   ├── ProjectileSpec.java
│   ├── SpellRegistry.java
│   ├── SpellDataLoader.java    reload listener for data/magicboom/spells/
│   ├── SpellCaster.java        validation + execution
│   ├── SpellSounds.java        sound palette key → vanilla sound
│   ├── cast/                   CastCheck (pure validation chain), CastResult
│   └── effect/                 one class per spell behavior
├── mana/                       ManaPool, ManaRegen
├── book/                       SpellBook data, CastLevel, loader, registry, client sync
├── wand/                       WandItem, attributes, parts data, durability, recipe, repair
├── learning/                   LearnedSpells, LearningSource
├── progression/                WizardLevel, ForbiddenPoints
├── quest/                      school quests and progress
├── dialogue/                   dialogue stages and choices
├── command/                    /magicboom admin and debug commands
├── client/                     client only: cast key and screen, feedback, mana HUD, client config
├── particle/                   cast particle types (spell visuals: client/fx, one recipe per spell id)
├── gametest/                   GameTest bodies shared by both loaders
├── item/                       item registration, SpellBookItem, data components
├── block/                      block registration
├── entity/                     mobs, NPCs, bosses, spell entities (Pullus chicken, Porta ends, Vigil)
├── mixin/                      the few vanilla hooks no event covers (mark damage, lent enchantments,
│                               and, in mixin/client, the confused player's keys)
├── menu/                       wand crafting and repair table menus
├── network/                    payload definitions
├── data/                       saved player data, JSON loading, codecs
├── config/                     server and client config
└── world/                      shrine, portal, dimension, structures, BlockPermissions
```

Principles:

- `spell/effect` classes are small and stateless.
- `SpellCaster` is the single entry point for every cast, regardless of source.
- Spell damage uses the `magicboom:spell` damage type, which armor reduces; only effects that do
  their own armor math (`shatter`) use `magicboom:spell_armor_piercing`.
- Spells that use or place blocks go through `world/BlockPermissions`: vanilla rules, then the
  loader's block events (Fabric `UseBlockCallback`; NeoForge `RightClickBlock` and
  `EntityPlaceEvent`), where land-claim mods refuse access.
- Loader-specific code lives in `fabric/` and `neoforge/` and only wires entrypoints and
  registrations.

## 4. Networking

### Client → server

| Payload | Purpose |
|---|---|
| `CastSpellPayload(spellName)` | Verbal casting |
| `SelectWandSpellPayload(slot, spellIndex)` | Radial menu selection |
| `SelectBookSpellPayload(hand, spellId)` | Book GUI selection |
| `DialogueChoicePayload(npcEntityId, option)` | Dialogue choices for the Keeper and the masters |

Book and wand casts use the vanilla item use (right-click), so they need no payload; the server
reads the selected spell from the item's data components.

### Server → client

| Payload | Purpose |
|---|---|
| `ManaSyncPayload(current, max)` | Mana bar |
| `SpellFeedbackPayload(result)` | Success, no mana, on cooldown, unknown spell |
| `WizardLevelSyncPayload(level, xp)` | Level display |
| `ForbiddenPointsSyncPayload(points)` | Forbidden counter |
| `LearnedSpellsSyncPayload(spellIds)` | Book GUI marks, radial menu |
| `BookDataSyncPayload(books)` | Visible book entries and their numbers, for the book GUI |
| `CooldownSyncPayload(spellId, endTick)` | Cooldown display |
| `OpenDialoguePayload(npcEntityId, npc, stage, options)` | Opens the dialogue screen (`npc` picks the language keys) |
| `QuestSyncPayload(school, stage, progress)` | Quest board and progress display |

Rules:

- The client never decides whether a cast succeeds.
- A payload is only sent to a player whose connection negotiated the Magic Boom channel; a client
  without the mod never receives one.
- The server validates: known spell, learned, mana, cooldown, durability, and item in hand.
- Feedback is always sent, including failures.

## 5. Config

Per-spell numbers (mana cost, cooldown, damage, range, duration, radius, forbidden points) are
**not** in the config; they live in the spell JSON and are tuned with datapacks.

The server config is `config/magicboom-server.json`. It is written with defaults on first start and
read once during mod initialization.

### Server

- Mana: `base_max_mana` (default 10), `mana_regen_per_second` (default 1),
  `overcharge_drain_per_second` (default 0.2), `max_mana_cap` (default 45).
- Potion restore ratios.
- Offhand book bonuses: `offhand_book_bonus`, a map from book id to the extra power share
  (defaults coal 0, iron 0.05, gold 0.10, diamond 0.15, netherite 0.20). Book power ranges live in
  the book JSON (section 1.2).
- Wand durability: `wand_durability` (default 3). Failed-cast threshold: `wand_failed_casts_min`
  and `wand_failed_casts_max` (default 4 and 6), rolled once per wand.
- Wizard levels: `wizard_levels`, one row per level
  (`{ "xp_to_next", "max_mana_bonus", "mistype_damage" }`, defaults from `docs/balance.md` §2); the
  level cap is the number of rows.
- XP values: `xp_cast` 1, `xp_spell_kill` 5, `xp_learn` 20, `xp_forbidden_win` 30, `xp_quest` 50,
  `xp_discover_school` 100; daily cast XP cap `daily_cast_xp_cap` 100; daily spell kill XP cap
  `daily_kill_xp_cap` 250.
- Daily fight tiers: `forbidden_fight_tiers`, the points at which tiers 1-4 start (default
  `[1, 3, 5, 8]`).
- Schools: `school_discovery_max_mana` (default 2), the max mana for entering a school's tower the
  first time; `uniform_piece_mana_discount` (default 0.02, at most 0.25), the share of an Arcanum
  spell's cost each worn Arcanum uniform piece takes off; `uniform_set_max_mana` (default 1), the
  max mana the full Arcanum set gives while worn; `uniform_piece_power_bonus` (default 0.02, at most
  0.25), the share of an Ignis spell's power each worn Ignis uniform piece adds.
- Disabled spells list: `disabled_spells` (default empty), a list of spell IDs.
- Mistype damage comes from the player's row in `wizard_levels`; the single `mistype_damage` key of
  v0.1 is no longer read.
- `spell_block_damage` (default true).
- PvP behaviour.

### Client

The client config is `config/magicboom-client.json`, written with defaults on first start.

- HUD position: `hud_position` (default `beside_hotbar`, a short bar right of the hotbar; also
  `top_left`, `top_center`, `bottom_left`, `bottom_center`, and `above_hotbar`). `above_hotbar`
  draws over the experience bar, which hearts and absorption rows crowd in survival.
- Particle density.
- Sound volume.

Keybinds live in the vanilla controls menu.

## 6. Commands

All under `/magicboom`, permission level 2 (operators). Implemented: `learn`, `forget`, `mana`,
`level`, `xp`, `forbidden`, `keeper`, `reset`, and `reload`; `quest` arrives with its system. `learn` gives no
XP and refuses wand-only variants, which come with their parent spell.

| Command | Purpose |
|---|---|
| `learn <player> <spell\|all>` | Teach a spell |
| `forget <player> <spell\|all>` | Remove a learned spell |
| `mana <player> set <amount>` | Set current mana |
| `level <player> set <level>` | Set wizard level |
| `xp <player> add <amount>` | Give wizard XP |
| `forbidden <player> set <points>` | Set forbidden points |
| `keeper <player> stage <stage>` | Set the Keeper dialogue stage (from `accept` on, except `refuse`, also marks the player as joined) |
| `keeper <player> reset` | Start the Keeper dialogue over (not joined, no refused shrines; the shrine bonus stays claimed) |
| `quest <player> <school> set <stage>` | Set quest progress |
| `reset <player>` | Reset all Magic Boom player data |
| `reload` | Reload spell JSON and config |

## 7. Testing

### Unit tests

- Spell name matching: case-insensitivity, Latin letters only, unknown names.
- Mana spend and regeneration.
- Cooldown handling.
- Book power multiplier and `LOWEST`/`MAX` resolution.
- Wand power and cooldown multipliers.
- Power stacking formula (`docs/design.md`, section 3).
- Forbidden point outcomes: kill, escape, and death.

### GameTests

- Cast every spell and assert its effect.
- Open the book GUI and select a spell.
- Open the wand radial menu and switch spells.
- Lose durability on failed casts and repair at the repair table.
- Craft a wand for every size, texture, and color combination.
- Learn a spell and confirm it persists after a relog.
- Trigger the forbidden daily check at dawn.

GameTest limits: the GameTest server only creates the three vanilla dimensions (datapack
dimensions are not added), so the trip into the Regnum is a manual check; the hub template and the
travel rules that need no Regnum are GameTests. World tests use the `magicboom:world_test` template
(25×24×25) and live in `gametest/WorldGameTests`; `tools/world_gametests.py` writes the two loader
classes that declare them.

### Manual checks

- Shrine → dialogue → portal → Regnum loop.
- Each school quest chain.
- Each boss fight.
- Multiplayer: two clients, PvP on and off.

## Book tuning

The `magicboom:book_tuning` item component keeps, per spell id, the power, range and duration
percents of a gold or better book (`book/Tuning`). The client sends `magicboom:tune_book_spell`
(hand, spell, settings); the server clamps the numbers and saves them.

## Forbidden armor and accessories

- Items `uniform_forbidden_hood|robe|leggings|boots` (material `uniform_forbidden`); components
  `ability_on` (per piece), `ability_resting` (out of mana until full) and `wings_open` (robe, while flying).
- Payloads: `toggle_armor` (slot), `armor_drain` (mana lost over the last second, for the HUD),
  `open_accessories`, `tune_armor`, `armor_costs`; components `ability_strength`, `ability_climb`.
- Menu `accessories`, item tag `magicboom:accessories`; the slots are saved under
  `magicboom:accessories` in the player's data.
- `advancement_icon` is a hidden item, one custom model data per advancement.

## Balance file and creature bodies

`config/Balance` reads `config/magicboom-balance.json`, falling back to the default given at each
use, and writes the file on server stop. Creature models are plain data (`client/CreatureDesigns`,
generated) built into one `HierarchicalModel` (`client/CreatureBody`). `tools/wood_assets.py` writes
the shaped and stripped wood assets.
