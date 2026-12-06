# M8 Lumen — Design

Status: approved by the owner on 2026-12-06 ("onaylıyorum, M8'i bitirene kadar devam et"). Lumen is
the fifth school, built like Aer (`2026-12-06-m8-aer-design.md`), Terra and Ignis. Only what differs
is written here.

## Placement

- White path, south-west of the hub (the mirror of Aer across the z axis): island at (−55, 100, 95),
  radius 14, diagonal bridge from the hub path end (−9, 100, 15) to the north-east rim (−48, 100,
  83), laid block by block; door south, a white path round the island's east side.
- Arena at (−120, 100, 95), radius 18, west of the school; 32-block bridge (−101..−70); arch **east**
  (built from the Arcanum arena function); Solara appears on the west side. Hub version 8.

## Spells (`docs/balance.md`; all verbal only)

| Id | Name | Effect | Numbers |
|---|---|---|---|
| `reflect` | Recole | `mirror_ward` | 4 s, 6 mana, 25 s |
| `night_eye` | Oculus | `self_status` night vision | 60 s, 3 mana, 10 s |
| `dispel` | Abigo | new `dispel` | strips every effect from the aimed creature, range 12, 4 mana, 5 s |
| `aegis` | Immunis | new `aegis` | no damage for 2 s, 8 mana, 60 s |
| `sanctuary` | Templum | new `sanctuary` | radius 6, 10 s, non-boss hostiles pushed out, 9 mana, 30 s |
| `last_stand` | Asto | new `last_stand` | armed 60 s; the first lethal blow leaves 1 HP, 10 mana, 300 s |

## Quests (`docs/books.md` §4)

| Trial | Asks for | Teaches | Gives |
|---|---|---|---|
| Entry | 10 Lumen creatures, 4 `light_shard` | `ward`, `mend`, `cleanse` | hood |
| Knowledge | 25 casts of `ward` (Custodia), 8 `light_shard` | `reveal`, `reflect`, `night_eye`, `dispel` | robe |
| Mastery | defeat Solara | `aegis`, `sanctuary`, `last_stand` | leggings, boots, `school_key_lumen` |

## Creatures, boss, hazard

- Radiant Moth (10 HP flier, 3-damage light beam), Dawn Sentinel (18 HP, 4 melee + 2 s blindness),
  Light Warden (elite, 30 HP, Radiant pulse every 8 s: 4 damage + 3 s blindness within 5).
- Solara, the First Light (200 HP, 7 damage): Light spears (5 to every player within 16), Healing
  pulse (she mends 10), Blinding flash (2 damage + 3 s blindness within 10); same phase rotation.
- Hazard: flash lamps (`arena_flash`) from phase 2, blinding players within 3 blocks every 8 s.
- `artifact_lumen`: healing spells heal +20%. Uniform: +2% Lumen power per piece (so +2% healing);
  the full set regenerates its wearer out of combat.
- Vault: gold book + 4–8 amethyst shards, key `school_key_lumen`.
