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
| Ventus | Gust zones that push players toward the edge |
| Lumen | Bright flashes that briefly blind |
| Arcanum | Teleport pads that move players randomly |
| Umbra | Shadow pools that drain mana |

## 2. Boss Phases

| Phase | Health range | Behavior |
|---|---|---|
| 1 | 100% – 66% | Basic attacks, one ability every 8s |
| 2 | 66% – 33% | Adds the arena hazard, two abilities every 8s |
| 3 | 33% – 0% | Enraged: faster attacks, all three abilities |

- Phase transitions take **2 seconds** and are announced with a sound and a chat message.
- Bosses cannot be pushed or teleported.
- Bosses are immune to `dominate`, `polymorph`, `sleep`, `petrify`, and `oblivion`.
- Each boss drops one **school artifact** and a school chest key on first kill.

### Boss ability timing

| Boss | Phase 1 | Phase 2 | Phase 3 |
|---|---|---|---|
| Pyraxis | Fire nova (8s) | Flame trail (8s) | Meteor rain (8s) |
| Terramach | Ground slam (8s) | Rock armor (8s) | Root prison (8s) |
| Zephyros | Tornado pull (8s) | Lightning dash (8s) | Wind wall (8s) |
| Solara | Light spears (8s) | Healing pulse (8s) | Blinding flash (8s) |
| Aetheron | Arcane barrage (8s) | Teleport swap (8s) | Spell mirror (8s) |
| Nox | Shadow step (8s) | Fear aura (8s) | Life drain (8s) |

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
| Coal book | 0.8× | 1.6 |
| Gold book | 1.3× | 2.6 |
| Netherite book | 2.0× | 4.0 |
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
