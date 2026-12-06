# M8 Aer — Design

Status: approved by the owner on 2026-12-06 ("onaylıyorum, M8'i bitirene kadar devam et"). Aer is the
fourth school, built like Terra (`2026-12-06-m8-terra-design.md`) and Ignis. Only what differs is
written here.

## Intent

Aer adds its six new spells, island, tower, bridge, the Master of Currents with three trials, two
fliers plus the Tempest Herald elite, the yellow uniform, `storm_feather`, and the arena with
Zephyros and gust zones, plus the artifact, school key, and tower vault.

## Placement

- The hub's yellow path runs south-east, the mirror of Ignis across the x axis. The island is
  centered on (55, 100, 95), radius 14; the diagonal bridge (laid block by block, like Ignis) runs
  from the hub path end (9, 100, 15) to the island's north-west rim (48, 100, 83). The tower door
  faces **south**; a yellow path leads from the landing down the island's west side and east along
  its south side to the door.
- The arena island is centered on (120, 100, 95), radius 18, joined to the school island's east rim
  by a 32-block bridge along x (70..101); its arch faces **west**; Zephyros appears on the east side.
- Hub version 7 places them. Plant islands keep clear as for the others.

## Spells (`docs/balance.md` §1; numbers are my calls, all verbal only)

`force_push` and `levitate` already exist.

| Id | Name | Effect | Numbers |
|---|---|---|---|
| `feather` | Penna | `self_status` slow falling | 10 s, 3 mana, 20 s |
| `frost` | Pruina | `projectile_damage` + slowness | 4 damage, slowness I 3 s, range 20, 4 mana, 5 s |
| `telekinesis` | Telekinesis | new `pull` | cone 10: pulls creatures and dropped items toward the caster, 5 mana, 8 s |
| `dash` | Lineola | new `dash` | a 6-block forward burst, 4 mana, 6 s |
| `water_walk` | Ambula | new `water_walk` | 10 s of walking on water, 5 mana, 30 s |
| `whirlwind` | Turbo | new `whirlwind` | radius 4: 8 damage once and a lift, 8 mana, 12 s (builder call: one hit, not two ticks) |

## Quests (`docs/books.md` §4)

| Trial | Asks for | Teaches | Gives |
|---|---|---|---|
| Entry | 10 Aer creatures, 4 `storm_feather` | `force_push`, `levitate`, `feather` | hood |
| Knowledge | 25 casts of `force_push` (Impelle), 8 `storm_feather` | `frost`, `telekinesis`, `dash` | robe |
| Mastery | defeat Zephyros | `water_walk`, `whirlwind` | leggings, boots, `school_key_aer` |

Master lines in `docs/dialogue.md`; the turned-in line is a new draft: "Good. The wind carries
you. Take what you have earned."

## Creatures

| Creature | Health | Behavior | Drop |
|---|---|---|---|
| Gale Wisp | 10 | flier, a wind gust (3 damage + knockback) from 14 blocks | 0–1 `storm_feather` (50%) |
| Storm Falcon | 10 | fast diving flier, melee 4 damage | 0–1 `storm_feather` (50%) |
| Tempest Herald (elite) | 30 | melee 6; Gust ring every 8 s: 4 damage + 5 blocks of knockback within 5 | 1–2 `storm_feather` |

Spawner: 6 within 32 blocks, 50% wisps / 50% falcons at 2 blocks up, one Herald in twenty.

## Arena and Zephyros

- Floor: smooth sandstone and quartz, yellow accents, same size; seal: yellow stained glass.
- **Hazard, gust zones:** with phase 2, four spots on the diagonals; every 8 s a gust pushes the
  players within 3 blocks 3 blocks toward the nearest wall.
- **Zephyros, the Screaming Gale:** 200 HP, 7 damage, knockback-immune, in `bosses`; walks the floor (builder call:
  no hovering) on a zombie model scaled ×1.7, yellow. Basic: a wind bolt (7) every
  2 s, 1.5 s in phase 3.
  - Phase 1 **Tornado pull** every 8 s: pulls every player inside 6 blocks toward him, 3 damage.
  - Phase 2 alternates it with **Lightning dash**: he dashes through the farthest player for 6
    damage.
  - Phase 3 rotates both and **Wind wall**: a line of gust that deals 4 and throws players aside.
- Rewards: 4 `storm_feather`, boss kill, `arena_aer` clear (+1 max mana first time), `artifact_aer`.
- **`artifact_aer`:** no fall damage while carried (hotbar or offhand).
- Uniform: +2% Aer power per piece; the full set gives slow falling (docs/world.md §5.2).
- Vault: gold book + 4–8 amethyst shards, key `school_key_aer`.

## Testing

As for Terra: unit tests for quest chain, site geometry, boss schedule; GameTests (both loaders) for
every spell, the quests, uniform, artifact (fall damage), spawner, elite, boss phases and abilities,
gust zones, arena credit, templates and placement, vault. Manual playtest by the owner on Fabric.
