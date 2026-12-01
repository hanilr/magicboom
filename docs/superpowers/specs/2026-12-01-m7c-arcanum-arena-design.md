# M7c Arcanum Arena — Design

Status: draft for the owner's approval (2026-12-01).

## Intent

M7c finishes the first school. A player who reached the Trial of Mastery can now fight Aetheron in
the Arcanum arena, turn the trial in, open the school vault with the school key, and wear the
Arcanum artifact. Everything is built so the five other schools can reuse it (arena template,
fight controller, boss base) when their towers come.

## Goals

- The Arcanum arena: its own floating island, three waves of school creatures, the Thread Weaver,
  then Aetheron with three phases (`docs/combat.md` §1–2, `docs/world.md` §11).
- The Thread Weaver elite: in the arena and, rarely, on the school island.
- Aetheron, the Unwritten: 300 HP, three phases, arcane barrage, teleport swap, spell mirror.
- Rewards: `artifact_arcanum`, 4 `rune_fragment`, first-clear +1 max mana, boss kill credit.
- The Trial of Mastery turn-in (remaining spells, leggings, boots, `school_key_arcanum`).
- `school_vault` in the tower basement, opened with the key.
- Player data version 7: `boss_kills`, `cleared_areas`, `opened_vaults`.

## Non-goals

- The other five arenas, elites, and bosses.
- Potions (`potio_minor`, `potio_growth`) in drops and the vault; they come with the potion
  milestone.
- `training_dummy`, `banner_arcanum`, advancements.
- Hand-made art: entities and items use placeholder models and textures.

## Anti-goals

- A player walking past the arena must never be pulled into a fight.
- A fight must never stay stuck: if every fighter dies or leaves, the arena goes back to idle and
  its creatures vanish.
- Nobody farms the first-clear mana or the artifact: both are once per player.

## Approach (owner decision, 2026-12-01: option A)

The arena stands on its own floating island west of the Arcanum island, joined to it by a short
bridge. A fight starts only when a player right-clicks the arena's altar. Considered and rejected: a
cave arena under the school island (the island's cone would need rebuilding and the spectator ledge
barely fits) and a fight that starts on entering the arch (anyone looking in would start it).

## The arena

- **Place:** island centered on (−160, 100, 0), radius 18; the school island's west rim is at
  x −124. A 3-wide bridge (same style as the hub bridge) runs from the school island's rim to the
  arena island's east rim (x −142). Plant islands keep 24 blocks clear of the arena island and this
  bridge too. Placed once with the school, through the versioned hub (hub version 4); an older
  Regnum gets it on the next server start.
- **Shape** (`docs/combat.md` §1): circular floor 25 across (radius 12) of purpur and amethyst, 3
  block high walls, 6 pillars just inside the wall for cover, one arch in the east wall facing the
  bridge. Aetheron appears on the west side, opposite the arch.
- **Spectator ledge:** a walkway on top of the wall, reached by stairs outside the arch. A player on
  the ledge is not "inside" the arena (no credit, no waves aimed at them).
- **Altar:** a new block `arena_altar` just inside the arch. Right-clicking it while the arena is
  idle starts the fight. It shows a short message when the arena is busy or resting.
- **Inside** means: within radius 12 of the center, between the floor and the top of the wall.
- **Seal:** while a fight runs the arch is filled with purple stained glass, so creatures stay in
  and latecomers watch from the ledge. It opens again when the fight ends either way.
- **Protection:** the arena island, its bridge, and the altar are protected like the school site
  (no breaking outside creative).
- **Hazard (phase 2 onward):** four teleport pads (a new block `arena_rift`, placed around the
  center when phase 2 begins, removed when the fight ends). A player stepping on one is moved to a
  random free spot on the arena floor, with a 2 s per-player wait.

## The fight

States: idle → waves (1, 2, 3) → elite → boss → cleared (or failed).

- **Waves:** 3, then 4, then 5 creatures (60% Rune Construct, 40% Mirror Wisp), spawned along the
  west half of the floor. The next wave comes 3 s after the last creature of the current one dies.
- **Elite:** one Thread Weaver, 3 s after wave 3.
- **Boss:** Aetheron, 3 s after the Weaver dies, with a boss bar shown to everyone within 32 blocks
  of the center.
- **Failure:** when no living, non-spectator player is inside for 10 s (all died or left), every
  arena creature is removed, the pads and the seal go, and the arena is idle again.
- **Clear:** when Aetheron dies, every player inside at that moment gets the credit (`docs/world.md`
  §13): his id in `boss_kills`, `arena_arcanum` in `cleared_areas` (first time: +1 max mana and a
  message), and, on their first Aetheron kill, `artifact_arcanum` straight into their inventory
  (dropped at their feet if full). Aetheron drops 4 `rune_fragment` on the ground once.
- **Rest:** after a clear the altar stays locked for 10 minutes, or until the arena is empty
  (`docs/world.md` §13, "resets 10 minutes after its last clear, or when it is empty").
- **Kill XP:** the creatures, the Weaver, and Aetheron give the normal spell-kill XP; the clear
  itself gives the quest XP through the turn-in, nothing extra.
- **Saved state** (`docs/tech.md` §2.2): the arena's state and last clear time are saved in the
  Regnum world data. A server stop mid-fight loads as failed: leftover arena creatures (tagged) are
  removed when their chunk loads and the arena starts idle.
- **Peaceful:** the altar refuses to start a fight.

## The Thread Weaver (elite)

- 40 HP, 7 damage (`docs/world.md` §11), a floating robed construct that fights at mid range.
- **Basic attack:** melee, 7 damage.
- **Special ability, Thread bind** (every 8 s): ties the nearest player within 12 blocks in place
  for 2 s (the same effect as the `bind` spell) and pulls them 3 blocks toward itself.
- Cannot be swapped, polymorphed, or confused (`magicboom:bosses`-style tag `magicboom:elites`,
  also honored by `Targets.isFixed`).
- Drops 1–2 `rune_fragment`.
- **On the island:** 5% of the school spawner's new creatures are Thread Weavers (at most one alive
  per site). It counts as a school creature for the Trial of Entry.

## Aetheron, the Unwritten (boss)

- 300 HP, 10 damage (`docs/world.md` §11), a floating figure of runes; knockback-immune, tagged
  `magicboom:bosses` (cannot be pushed, teleported, swapped, polymorphed, or confused).
- **Basic attack:** an arcane bolt every 2 s at his target (10 damage, the Mirror Wisp's projectile);
  in phase 3 every 1.5 s (25% faster).
- **Phases** (`docs/combat.md` §2): 1 at 100–66%, 2 at 66–33%, 3 below 33%. A phase change takes
  2 s in which he cannot be hurt, with a sound and a chat line to the players inside.
  - Phase 1: Arcane barrage every 8 s.
  - Phase 2: alternates Arcane barrage and Teleport swap, one every 8 s; the rift pads appear.
  - Phase 3: rotates all three, one every 5 s.
- **Arcane barrage:** five homing bolts (4 damage each, like `seeker`) spread across the players
  inside.
- **Teleport swap:** he trades places with the player farthest from him, then strikes the nearest
  player with a 10-damage arcane burst if they are within 3 blocks.
- **Spell mirror:** for 4 s a visible ward: spell damage aimed at him is not taken and the
  projectile or effect is sent back to its caster (the `mirror_ward` logic). Melee still hurts him.
- He never leaves the arena: if he is ever outside it (knocked, glitched), he is put back at his
  spawn point.

## Items and blocks

- **`artifact_arcanum`** (`docs/combat.md`): spell cooldowns −10% while it is in the offhand or the
  hotbar. Stacks to 1. "One artifact active at a time" is kept for later (only one exists).
- **`school_key_arcanum`:** stacks to 1; a Mastery turn-in reward.
- **`school_vault`** (block, in the tower basement, placed by the hub upgrade): right-click with the
  school's key opens it once per player (`opened_vaults`); the key is kept. Each opening gives that
  player their own loot: a gold spell book and 4–8 amethyst shards (potions later). Without the key,
  or opened before, it shows a message.
- **`arena_altar`**, **`arena_rift`:** see the arena.

## Quest turn-in

- The Trial of Mastery is ready when `boss_kills` holds Aetheron (`SchoolQuest.ready`'s
  `bossDefeated`), whichever stage the player killed him in. Turning it in gives the seven remaining
  spells, the leggings, the boots, and the key, +50 XP, and marks the school mastered.
- The master's "turned in" line stays the M7b draft unless the owner changes it.

## Player data version 7

`boss_kills` (entity ids), `cleared_areas` (`arena_arcanum`), `opened_vaults` (school names).
Version 6 saves load with all three empty.

## Testing

- Unit tests: the fight state machine (pure: wave sizes, transitions, failure, rest), Aetheron's
  phase and ability schedule (pure), the Mastery ready check.
- GameTests on a stand-in arena laid over the test area (the GameTest server never loads far
  chunks): altar starts a fight, waves advance when creatures die, failure when the fighter leaves,
  clear credit (+1 max mana once, artifact once), the Weaver's bind, Aetheron's phase changes and
  spell mirror, the vault opening once with the key, the artifact's cooldown cut, the turn-in.
- Template numbers checked against `tools/structures.py` as in M7b.
- Manual playtest by the owner on Fabric.

## Calls made by the builder (for the owner to check)

1. Arena island at (−160, 100, 0), bridge from the school island.
2. Altar inside the arch starts the fight; the arch is sealed during it.
3. Wave sizes 3/4/5; 3 s pauses; failure after 10 s with nobody inside.
4. The Weaver's "Thread bind" and its 5% island spawn (one alive at a time).
5. Aetheron's abilities as described; 2 s invulnerable phase change.
6. The artifact goes straight to the inventory; the 4 fragments drop once.
7. Vault: once per player, key kept, gold book + 4–8 amethyst for now.
8. Aetheron counts for the Mastery whenever he was killed, even before the trial.
9. All the numbers above are Java constants, listed in `docs/known-issues.md`, as in M7b.
