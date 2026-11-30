# Book Spells Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the ten spells the spell books list but the game does not have yet, so every book
shows its full contents: `force_push`, `unlock`, `bind`, `levitate`, `fire_burst`, `shatter`,
`reveal`, `thunder`, `veil`, `cleanse`.

**Architecture:** Each spell is a JSON file plus, where no effect fits, a small stateless effect class
in `spell/effect/`. Shared targeting (entity in sight, cone, radius) lives in one helper. Every
effect that touches another player goes through one PvP gate. Book visibility needs no change:
entries appear once their spell loads.

**Spec:** `docs/balance.md` §1 rows 2, 4–7, 10, 12–15 and §6; `docs/design.md` §7 (mana, cooldown,
tags); `docs/books.md` §4 and `docs/world.md` §8 (schools); `docs/world.md` §10 (PvP);
`docs/systems.md` §4 (sounds); `docs/tech.md` §1.1.

## Global Constraints

Everything in the M2 and M3 plans' Global Constraints still holds. Plus:

- Numbers come from the docs exactly:

  | id | name | school | target | effect | range | duration | mana | cooldown | sound |
  |---|---|---|---|---|---|---|---|---|---|
  | force_push | Impelle | aer | cone | 2 dmg + 6 knockback | 8 | instant | 3 | 60 | wind_cast |
  | unlock | Resera | arcanum | target block | opens doors | 4 | instant | 2 | 100 | arcane_cast |
  | bind | Vincire | umbra | target | rooted | 16 | 40 | 4 | 160 | arcane_cast |
  | levitate | Subvolo | aer | target (or self) | lifts | 12 | 80 | 4 | 160 | wind_cast |
  | fire_burst | Erumpere | ignis | cone | 6 dmg + 3 s burn | 6 | 60 | 5 | 100 | fire_cast |
  | shatter | Comminuere | terra | target | 8 dmg, ignores 50% armor | 16 | instant | 5 | 120 | earth_cast |
  | reveal | Ostendo | lumen | area | mobs glow | radius 16 | 200 | 3 | 400 | light_cast |
  | thunder | Tonitru | ignis | target | 10 dmg + lightning visual | 24 | instant | 7 | 200 | lightning_cast |
  | veil | Velum | umbra | self | invisibility | self | 100 | 6 | 500 | dark_cast |
  | cleanse | Purga | lumen | self | removes harmful effects | self | instant | 3 | 300 | heal_cast |

- Another player is only affected (damage or status) when the caster may harm them
  (`ServerPlayer.canHarmPlayer`, PvP on). Area and cone spells never affect the caster.
- Damage, knockback, and range scale with power; durations do not (M2 convention).

## Decisions (implementer calls, stated to the owner)

1. `unlock` toggles doors, trapdoors, and fence gates (iron ones too) within reach; it never touches
   vanilla container lock codes. Respects `mayBuild` and spawn protection.
2. Cones are 60° wide (30° either side of the look direction).
3. `shatter`'s armor share goes in a new optional spell field `armor_pierce` (0–1, default 0).
4. `cleanse` with nothing harmful to remove returns `NO_TARGET` and costs nothing.
5. `levitate` lifts the targeted entity, or the caster when nothing is in range.
6. Damage from these spells uses the vanilla magic damage source (as bolt does); `shatter` computes
   its armor reduction itself with half the target's armor and then deals armor-bypassing damage.
7. Rooted (`bind`) is slowness amplifier 9 for 40 ticks; glowing (`reveal`), invisibility (`veil`)
   and levitation (`levitate`) are the vanilla effects, all in the spell JSON `status_effects`.

## Review Focus

1. A cone or area spell cast next to another player with PvP off — no damage, no status, no
   knockback on that player.
2. `unlock` on a door inside spawn protection or in adventure mode — refused, no cost.
3. `levitate` with nothing in range — the caster rises, the cast is not wasted.
4. `thunder`'s lightning is visual only — no fire, no damage to bystanders, no charged creepers.
5. `cleanse` removes harmful effects only (keeps a beneficial one like regeneration).

---

### Task 1: Spell schema `armor_pierce` and targeting helpers

**Files:** modify `spell/Spell.java` (+ field, validation 0–1), `SpellCodecTest`; create
`spell/effect/Targets.java` (entity in sight, cone members, radius members, PvP gate).

**Interfaces:** `double Spell.armorPierce()`; `Targets.entityInSight(ServerPlayer, double range) : Optional<LivingEntity>`;
`Targets.inCone(ServerPlayer, double range, double halfAngleDegrees) : List<LivingEntity>`;
`Targets.inRadius(ServerPlayer, double radius, Predicate<LivingEntity>) : List<LivingEntity>`;
`Targets.mayAffect(ServerPlayer caster, Entity target) : boolean`. Cone and radius never include the
caster; `mayAffect` is false for players the caster cannot harm.

- [ ] Unit tests for `armor_pierce` (default 0, 1.5 rejected); helpers are covered by Task 2–4
  GameTests. Commit `Add armor pierce and spell targeting helpers`.

### Task 2: Cone and target damage spells — force_push, fire_burst, shatter, thunder

**Effects:** `magicboom:cone_push` (damage + knockback), `magicboom:cone_fire` (damage + ignite for
`duration_ticks`), `magicboom:armor_piercing_strike`, `magicboom:lightning_strike` (visual-only bolt +
damage).

- [ ] GameTests first: push moves and hurts a villager ahead (−2 HP, knocked back ≥ 3 blocks) and
  ignores one behind; fire_burst sets an ahead villager on fire and −6 HP; shatter on an armored
  zombie does more than a full-armor hit and less than 8; thunder −10 HP, no fire blocks placed;
  a PvP-off player in the cone/line is untouched. Then JSON + effects + lang descriptions. Both
  loaders green. Commit `Add force_push, fire_burst, shatter, and thunder`.

### Task 3: Status spells — bind, levitate, reveal, veil, cleanse

**Effects:** `magicboom:target_status`, `magicboom:levitate`, `magicboom:area_status` (mobs only),
`magicboom:self_status`, `magicboom:cleanse`.

- [ ] GameTests first: bind gives the target slowness 9; levitate on nothing lifts the caster;
  reveal makes a mob in 16 glow and not one at 20; veil makes the caster invisible; cleanse removes
  poison and keeps regeneration, and with nothing harmful returns NO_TARGET with mana unchanged.
  Then JSON + effects + lang. Both loaders green. Commit `Add bind, levitate, reveal, veil, and cleanse`.

### Task 4: unlock

**Effect:** `magicboom:unlock` — block raycast within `range`; toggles a door, trapdoor, or fence gate
(iron included) if the caster `mayBuild` and `mayInteract`; otherwise `NO_TARGET`.

- [ ] GameTests first: opens a closed iron door; closes an open one; adventure mode → NO_TARGET and
  the door stays; a stone block → NO_TARGET. Then JSON + effect + lang. Commit `Add unlock`.

### Task 5: Close

- [ ] Every bundled book now shows all its entries (GameTest: netherite book visible entries = 15).
  Docs: `docs/tech.md` §1.1 `armor_pierce`; roadmap/README; local AGENTS.md. Full build, unit tests,
  both GameTest runs; owner manual check. Commit `Add the ten book spells`.
