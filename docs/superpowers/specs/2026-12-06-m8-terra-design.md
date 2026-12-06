# M8 Terra — Design

Status: approved by the owner on 2026-12-06 ("onaylıyorum, M8'i bitirene kadar devam et"). Terra is
the third school; Aer, Lumen, and Umbra follow with the same shape. Forbidden wands/books and the
Umbra district stay out of M8 (owner choice, 2026-12-06).

## Intent

Terra is built exactly like Ignis (`docs/superpowers/specs/2026-12-02-m8-ignis-design.md`): its eight
spells, island, tower, bridge, Master of Roots with three trials, two creatures plus the Stone
Sentinel elite, the green uniform, `living_root`, the arena with Terramach and quicksand, the
artifact, the school key, and the tower vault. The generic M7/M8 code (`SchoolSite`, `SchoolQuest`,
`ArenaSite`, `ArenaTheme`, `SchoolBoss`, `BossPhases`, `SchoolSites`, `SchoolUniform`,
`SchoolArtifacts`) is reused; only what still names a school directly becomes data.

## Goals / non-goals / anti-goals

- Goals: everything above; Terra spells verbal only (like Ignis `nova`/`chain`/`meteor`).
- Non-goals: book/wand entries for the new spells, potions, hand-made art, advancements, forbidden
  content, the other schools.
- Anti-goals: no change to Arcanum or Ignis numbers; every existing test still passes; the Terra
  hazard (quicksand) never interferes with rift pads or lava vents; first clear and artifact once
  per player.

## Placement

- The hub's green path runs due east. The Terra island is centered on (110, 100, 0), radius 14,
  mirroring Arcanum; the bridge runs from the hub path end (17, 100, 0) to the island's west rim
  (95, 100, 0), 79 blocks, a template `bridge_terra`. The tower door faces **west**.
- The arena island is centered on (160, 100, 0), radius 18, joined by a 17-block bridge along x from
  (125, 100, 0) to (141, 100, 0); its arch faces **west**; Terramach appears on the east side.
- Hub version 6 places the Terra school, bridge, arena, and arena bridge on the next start of an
  older Regnum. Plant islands keep clear as for Ignis.

## Spells (`docs/balance.md` §1, numbers are my calls)

| Id | Name | Effect class | Numbers |
|---|---|---|---|
| `venom` | Pus | `projectile_damage` + poison | range 20, poison amp 1 for 6 s (~10 total), 5 mana, 8 s |
| `quake` | Tremo | `area_burst` | 6 damage, radius 8, knockback 2, 7 mana, 8 s |
| `barrier` | Obex | new `barrier` | 3×3 `force_wall` on the aimed ground, range 8, 5 s, 4 mana, 10 s |
| `thorns` | Spinae | new `thorns` | self, 8 s; an attacker takes 3 damage; 5 mana, 20 s |
| `lance` | Hasta | `beam` | 10 damage, range 28, 8 mana, 6 s |
| `crush` | Contere | new `target_damage_status` | 6 damage + pinned (slowness 9) 3 s, range 16, 7 mana, 12 s |
| `petrify` | Lapis | `non_boss_status` | slowness 9 + weakness 4 for 3 s, bosses immune, range 12, 8 mana, 16 s |
| `familiar` | Suetus | new `familiar` | a tamed wolf companion for 120 s, one per caster, 10 mana, 120 s |

`force_wall` is a block without an item that removes itself after its scheduled tick (5 s), so it
survives a restart with no bookkeeping; placement goes through the same permission check as
`magic_light`. `shatter` already exists.

## Quests (`docs/books.md` §4; each also gives +50 XP)

| Trial | Asks for | Teaches | Gives |
|---|---|---|---|
| Entry | 10 Terra creatures, 4 `living_root` | `shatter`, `venom`, `quake` | hood |
| Knowledge | 25 casts of `shatter`, 8 `living_root` | `barrier`, `thorns`, `lance` | robe |
| Mastery | defeat Terramach | `crush`, `petrify`, `familiar` | leggings, boots, `school_key_terra` |

Master `master_terra` (Master of Roots), lines in `docs/dialogue.md`; the turned-in line is a new
draft: "Good. The roots hold. Take what you have earned."

## Creatures (tuned like Ignis: 18 HP walkers, 30 HP elite)

| Creature | Health | Behavior | Drop |
|---|---|---|---|
| Root Crawler | 18 | melee, 4 damage + 2 s slowness | 0–1 `living_root` (50%) |
| Thorn Beast | 18 | keeps distance and spits thorns (3 damage + 2 s poison) from 14 blocks | 0–1 `living_root` (50%) |
| Stone Sentinel (elite) | 30 | melee 6; Stone slam every 8 s: 4 damage + 3 s slowness within 4 blocks | 1–2 `living_root` |

Spawner: up to 6 within 32 blocks, 60% Root Crawlers / 40% Thorn Beasts, one Sentinel in twenty.

## Arena and Terramach

- Floor moss and stone, same size and walls as the others. Seal: green stained glass.
- Waves 3/4/5 (60% crawlers, 40% beasts), then one Stone Sentinel, then Terramach.
- **Hazard, quicksand:** with phase 2, four `quicksand` spots on the diagonals; a player within 2
  blocks gets slowness 2 for 2 s, refreshed every 10 ticks. They go when the fight ends.
- **Terramach, the Buried Titan:** 200 HP, 7 damage, knockback-immune, in `magicboom:bosses`, walks
  the floor on an iron-golem-like model (a zombie scaled ×2 with a stone texture if no golem
  renderer fits). Basic attack: a thrown boulder (7 damage) every 2 s, 1.5 s in phase 3.
  - Phase 1 **Ground slam** every 8 s: 1 s warning, 6 damage + 1 block upward knock within 5.
  - Phase 2 alternates Ground slam and **Rock armor**: 4 s of 70% less damage taken.
  - Phase 3 rotates slam, armor, and **Root prison** every 5 s: each player inside is rooted
    (slowness 9) 2 s and takes 3 damage.
  - Phase changes take 2 s of invulnerability, as for the other bosses.
- Rewards: 4 `living_root`, boss kill, `arena_terra` clear (+1 max mana first time),
  `artifact_terra` on first kill.
- **`artifact_terra`:** +2 armor while its carrier stands on natural ground (a block in the new
  tag `magicboom:natural_ground`: dirt, stone, sand, logs, leaves, grass).
- Vault: `school_vault` in the basement, `school_key_terra`, gold book + 4–8 amethyst shards.

## Items, blocks, entities

- Items: `living_root`, `artifact_terra`, `school_key_terra`, four `uniform_terra_*` (leather piece +
  2 green wool + 1 amethyst shard), spawn eggs for the three creatures, the master, and Terramach.
  Uniform: +2% Terra power per piece (existing config key), full set = poison immunity.
- Blocks: `force_wall`, `arena_quicksand` (neither has an item).
- Entities: `root_crawler`, `thorn_beast`, `stone_sentinel`, `terramach`, `master_terra`, `familiar`,
  plus the boulder (reuses the spell projectile).
- Tags: `school_mobs/terra`; `stone_sentinel` joins `elites`, `terramach` joins `bosses`.

## Testing

Unit: the quest chain, site geometry (arch west, altar, boss spawn), Terramach's schedule per phase.
GameTests (both loaders): each new spell, thorns damage, force_wall removal tick, familiar
expiry, uniform power and poison immunity, the artifact's armor on/off ground, the master from
greeting to Mastery, the spawner mix, placement/discovery/protection on a stand-in site, the arena
fight (waves, sentinel, quicksand from phase 2, Terramach phases and abilities, credit, artifact
once, vault once with the Terra key). Both runGametest tasks and `:common:test` must pass.
Manual playtest by the owner on Fabric.

## Calls made by the builder (for the owner to check)

1. Terra sits due east on the hub's green path; the arena east of it.
2. The eight spell numbers above, all verbal only.
3. Creature numbers; the Thorn Beast as a ranged walker.
4. Terramach's abilities and numbers; quicksand as the hazard.
5. `artifact_terra` "natural ground" defined by a tag.
6. The familiar is a custom wolf-based entity so it expires and saves its remaining life.
