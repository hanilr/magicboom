# M8 Umbra — Design

Status: approved by the owner on 2026-12-06 ("onaylıyorum, M8'i bitirene kadar devam et"). Umbra is
the sixth and last M8 school, built like Lumen (`2026-12-06-m8-lumen-design.md`). Only what differs
is written here. The forbidden district, the dark pact ritual, the daily forbidden fight tiers'
content, and forbidden wands and books stay out (owner choice).

## Placement

- Black path, north-west of the hub (the mirror of Ignis across the z axis): island at (−55, 100,
  −95), radius 14, diagonal bridge from (−9, 100, −15) to the south-east rim (−48, 100, −83); door
  south. Arena at (−120, 100, −95), arch east, 32-block bridge (−101..−70). Hub version 9.
- The tower is not hidden; its master refuses to speak until the player has learned at least one
  spell of every other school (builder call).

## Spells (`docs/balance.md`; all verbal only)

| Id | Name | Effect | Numbers |
|---|---|---|---|
| `silence` | Quies | new `silence` (`HoldEffect`) | non-boss mob held 5 s, range 16, 5 mana, 5 s |
| `fear` | Timor | new `fear` | non-boss mobs within 10 forget their target and flee, 6 mana, 5 s |
| `sleep` | Sopor | new `sleep` (`HoldEffect`) | non-boss mob held 10 s or until hurt, range 12, 6 mana, 10 s |
| `blind` | Caecus | `target_status` | blindness 6 s, range 16, 5 mana, 6 s |
| `siphon` | Spoliare | new `siphon` | takes 3 mana from the aimed player, range 16, 2 mana, 10 s |
| `spectral_wolf` | Lupus | `familiar` | a wolf for 30 s, 8 mana, 30 s |

`bind` and `veil` already exist.

## Quests (`docs/books.md` §4)

| Trial | Asks for | Teaches | Gives |
|---|---|---|---|
| Entry | 10 Umbra creatures, 4 `umbral_ash` | `bind`, `veil` | hood |
| Knowledge | 25 casts of `bind` (Vincire), 8 `umbral_ash` | `silence`, `fear`, `sleep` | robe |
| Mastery | defeat Tenebris | `blind`, `siphon`, `spectral_wolf` | leggings, boots, `school_key_umbra` |

## Creatures, boss, hazard

- Shade (18 HP, 4 melee, drains 2 mana a hit), Grave Wisp (10 HP flier, 3-damage shadow bolt),
  Hollow Knight (elite, 30 HP, Hollow cry every 8 s: 4 damage + 3 mana within 5).
- Tenebris, the Hollow Crown (200 HP, 7 damage): Shadow step (behind the farthest player, 5
  damage), Fear aura (3 damage + 3 s slowness within 8), Life drain (3 from each player within 12,
  mends by it).
- Hazard: shadow pools (`arena_shadow`) from phase 2, draining 1 mana a second within 2 blocks.
- `artifact_umbra`: forbidden spells cost 1 less mana. Uniform: +2% Umbra power per piece; the full
  set forgives one forbidden point at the daily check. No forbidden spell exists yet in M8.
- Vault: gold book + 4–8 amethyst shards, key `school_key_umbra`.
