# Magic Boom — Combat

Boss arenas, phase timing, and the damage economy.

---

## 1. Arena Template

All six school arenas share one layout, themed per school.

- **Shape:** circular, 25 blocks across, 3 block high walls.
- **Floor:** school material (basalt for Ignis, moss for Terra, and so on).
- **Pillars:** 6 pillars around the edge for cover.
- **Hazard:** one themed hazard in the center, active from phase 2.
- **Entrance:** a single arch opposite the boss spawn.
- **Spectator ledge:** a raised ring for players waiting.

### Hazards

| School | Hazard |
|---|---|
| Ignis | Lava vents that erupt every 8s |
| Terra | Quicksand patches that slow movement |
| Aer | Gust zones that push players toward the edge |
| Lumen | Bright flashes that briefly blind |
| Arcanum | Teleport pads that move players randomly |
| Umbra | Shadow pools that drain mana |

## 2. Boss Phases

Boss health is **200 HP** (`docs/world.md`; lowered from 300 by the owner after the M7c arena
playtest, 2026-12-01).

| Phase | Health range | Behavior |
|---|---|---|
| 1 | 100% – 66% | Basic attacks; uses its phase 1 ability every 8s |
| 2 | 66% – 33% | Adds the arena hazard; alternates its phase 1 and phase 2 abilities, one every 8s |
| 3 | 33% – 0% | Enraged: 25% faster attacks; rotates all three abilities, one every 5s |

- Phase transitions take **2 seconds** and are announced with a sound and a chat message.
- Bosses cannot be pushed or teleported.
- Bosses are immune to `dominate`, `polymorph`, `sleep`, `petrify`, `oblivion`, and `silence`.
- **Aetheron (M7c):** an arcane bolt (7) every 2 s, 1.5 s in phase 3. Arcane barrage: five homing
  bolts (3 each) spread over the players inside. Teleport swap: he trades places with the farthest
  player, then deals 7 to anyone within 3 blocks. Spell mirror: for 4 s spell damage aimed at him
  is not taken and the caster takes it instead; melee still hurts. He only accepts beneficial
  status effects and is put back at his spawn point if he leaves the arena. The rift pads (four, on
  the diagonals 4 blocks from the center) appear with phase 2 and go when the fight ends; a player
  is thrown at most once every 2 s.
- **Tenebris (M8):** a shadow bolt (7 damage) every 2 s, 1.5 s in phase 3. Shadow step: he steps
  behind the farthest player in reach (24 blocks) and strikes for 5. Fear aura: every player within
  8 blocks takes 3 damage and 3 s of slowness. Life drain: every player within 12 blocks takes 3 and
  he mends by what he took. Phase 2 opens the arena's shadow pools (1 mana drained a second within 2
  blocks). The Hollow Knight's Hollow cry (every 8 s, within 5) takes 4 health and 3 mana.
- **Solara (M8):** a light bolt (7 damage) every 2 s, 1.5 s in phase 3. Light spears: every player
  within 16 blocks takes 5 damage. Healing pulse: she mends 10 health. Blinding flash: every player
  within 10 blocks takes 2 damage and 3 s of blindness. Phase 2 opens the arena's flash lamps (3 s
  of blindness within 3 blocks every 8 s).
- **Zephyros (M8):** a wind bolt (7 damage) every 2 s, 1.5 s in phase 3. Tornado pull: every player
  within 6 blocks is dragged in and takes 3 damage. Lightning dash: he rushes through the farthest
  player in reach (6 damage) and lands behind them. Wind wall: every player within 9 blocks takes 4
  damage and is thrown aside. Phase 2 opens the arena's gust vents (a throw outward from the center
  every 8 s within 3 blocks).
- **Terramach (M8):** a thrown boulder (7 damage) every 2 s, 1.5 s in phase 3. Ground slam: 6
  damage and a hop within 5 blocks. Rock armor: 4 s of 70% less damage taken. Root prison: every
  player inside is rooted for 2 s and takes 3 damage. Phase 2 opens the arena's quicksand (slowness
  II for 2 s within 2 blocks, refreshed every 0.5 s).
- **Pyraxis (M8):** a fire bolt (7 damage + 2 s fire) every 2 s, 1.5 s in phase 3. Fire nova: 6
  damage + 3 s fire within 5 blocks. Flame trail: 3 s burning wake (2 damage + 1 s fire within 1.5
  blocks). Meteor rain: four strikes of 6 damage + 2 s fire in radius 2. Phase 2 opens the arena's
  lava vents (3 fire damage + 2 s fire within 2 blocks every 8 s).
- Each boss drops one **school artifact** on each player's first kill. The school key is a quest
  reward from the master, not a drop (`docs/world.md`, section 5.3).

### School artifacts

Worn in the offhand or carried in the hotbar; one active at a time.

| School | Artifact ID | Effect |
|---|---|---|
| Ignis | `artifact_ignis` | Fire spells ignite for +2s |
| Terra | `artifact_terra` | +2 armor while standing on natural blocks |
| Aer | `artifact_aer` | No fall damage |
| Lumen | `artifact_lumen` | Healing spells heal +20% |
| Arcanum | `artifact_arcanum` | Spell cooldowns −10% |
| Umbra | `artifact_umbra` | Forbidden spells cost −1 mana |

### Boss ability timing

| Boss | Phase 1 | Phase 2 | Phase 3 |
|---|---|---|---|
| Pyraxis | Fire nova (8s) | Flame trail (8s) | Meteor rain (8s) |
| Terramach | Ground slam (8s) | Rock armor (8s) | Root prison (8s) |
| Zephyros | Tornado pull (8s) | Lightning dash (8s) | Wind wall (8s) |
| Solara | Light spears (8s) | Healing pulse (8s) | Blinding flash (8s) |
| Aetheron | Arcane barrage (8s) | Teleport swap (8s) | Spell mirror (8s) |
| Tenebris | Shadow step (8s) | Fear aura (8s) | Life drain (8s) |

## 3. Damage Economy

### Reference points

| Weapon | Approximate sustained DPS |
|---|---|
| Iron sword | 6 |
| Diamond sword | 7 |
| Netherite sword | 9 |

### Design intent

Magic is **burst and utility**, not sustained damage.

- Spells deliver high damage in a single cast but are limited by mana and cooldowns.
- Sustained damage stays below melee; melee remains the reliable option.
- Magic wins through range, area damage, control, and mobility.

### Current numbers

Burst per cast and damage per mana:

| Spell | Damage | Mana | Damage per mana |
|---|---|---|---|
| `bolt` | 4 | 2 | 2.00 |
| `shatter` | 8 | 5 | 1.60 |
| `lance` | 10 | 6 | 1.67 |
| `beam` | 9 | 6 | 1.50 |
| `thunder` | 10 | 7 | 1.43 |
| `meteor` | 12 | 9 | 1.33 |
| `chain` | 18 (3 targets) | 7 | 2.57 |
| `nova` | 7 (area) | 7 | 1.00 |

### Problem (solved)

With mana regeneration at 1 per 3 seconds, `bolt` sustained only about **0.67 DPS** — far below
melee and unusable outside of burst moments.

### Adopted change

Mana regeneration is **1 mana per second** (previously 1 per 3 seconds).

Resulting sustained damage with `bolt` (2 mana, 1s cooldown):

| Caster state | Damage multiplier | Sustained DPS |
|---|---|---|
| Coal book | 1.0× | 2.0 |
| Gold book | 1.6× | 3.2 |
| Netherite book | 2.5× | 5.0 |
| Wizard level 20 | +10 max mana | burst capacity doubles |

This keeps magic below melee DPS while making it usable, and lets book tiers and max mana growth
matter.

### Other balance rules

- Cooldowns are per spell, not global.
- A failed cast (not enough mana, on cooldown, or no target) starts no cooldown and costs no mana.
- Mana is only spent when the spell actually fires.
- Power multipliers from books apply to damage, healing, shield size, and effect duration.
- Wand power and cooldown multipliers stack with the spell's own values.
- Area spells never damage the caster.
- Power stacking follows the formula in `docs/design.md`, section 3.
- A netherite sword (9 DPS) needs about 22 seconds of uninterrupted hits to kill a 200 HP boss;
  bosses are meant to be fought with a mix of melee, spells, and movement.
