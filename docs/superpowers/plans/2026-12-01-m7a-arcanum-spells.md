# M7a Arcanum Spells Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the fifteen Arcanum spells the school will teach but the game does not have yet, so
the M7b quests can teach real spells: `beam`, `seeker`, `repair`, `ricochet`, `swarm`, `mark`,
`confuse`, `polymorph`, `swap`, `mirror_ward`, `recall`, `portal`, `pocket`, `enchant`, `sentry`.

**Architecture:** As with the book spells: one JSON file per spell plus a small effect class where no
existing effect fits. New here: the project's first mixins (one shared config for both loaders),
three marker mob effects (`marked`, `confused`, `mirror_ward`), three entities (`polymorph_chicken`,
`spell_portal`, `sentry`), one hook every effect calls when a spell lands on another entity
(`SpellHits`, for Reddo), and a per-player pocket inventory (player data version 5).

**Spec:** `docs/balance.md` §1 rows 21, 25, 34, 47, 48, 51, 52, 55, 56, 59, 61–64, 66 and §6;
`docs/design.md` §7 (mana, cooldown, tags); `docs/combat.md` §2 (bosses cannot be teleported or
polymorphed); `docs/world.md` §10 (PvP, polymorph has no effect on players); `docs/tech.md` §1.1.

## Global Constraints

Everything in the earlier plans' Global Constraints still holds (comments preserved, English
artifacts, numbers in JSON or config, localization only, thin loader code). Plus:

- Numbers come from the docs exactly:

  | id | name | target | effect | range | duration | mana | cooldown |
  |---|---|---|---|---|---|---|---|
  | beam | Trabs | raycast | 9 dmg to every creature on the line | 24 | instant | 6 | 160 |
  | seeker | Cupitor | homing projectile | 6 dmg | 30 | instant | 5 | 140 |
  | repair | Refectio | held item | restores 25% durability | self | instant | 5 | 600 |
  | ricochet | Resilire | projectile | 5 dmg, 3 bounces | 20 | instant | 5 | 160 |
  | swarm | Examen | volley | 3 dmg × 5 projectiles | 16 | instant | 6 | 200 |
  | mark | Nota | target | +30% damage taken | 24 | 200 | 2 | 120 |
  | confuse | Perturbo | target | reversed controls | 12 | 100 | 4 | 240 |
  | polymorph | Pullus | target | chicken form | 12 | 160 | 6 | 500 |
  | swap | Res | target | swaps places | 20 | instant | 4 | 200 |
  | mirror_ward | Reddo | self | copies the next incoming spell | self | 200 | 6 | 500 |
  | recall | Revoca | self | teleports to the respawn point | self | instant | 8 | 1200 |
  | portal | Porta | ground | two-way portal pair | 16 | 600 | 9 | 900 |
  | pocket | Sinus | self | 9-slot storage | self | 600 | 4 | 600 |
  | enchant | Capio | held item | random level 1 enchantment | self | 1200 | 6 | 800 |
  | sentry | Vigil | ground | turret, 3 dmg per shot | 6 | 600 | 8 | 1200 |

  All are school `arcanum`, sources `["verbal"]` (no book or wand lists them), sound from the table
  in `docs/balance.md` (`arcane_cast`, `teleport_cast` for swap/recall/portal, `summon_cast` for
  sentry), particle `magicboom:arcane`.
- Damage, range, and amounts scale with power; durations do not (M2 convention).
- Another player is only affected when `Targets.mayAffect` allows it (PvP on). Polymorph never
  affects players (`docs/world.md` §10).
- Entities in the new tag `magicboom:bosses` (vanilla: ender dragon, wither, warden, elder guardian;
  the school bosses join it in M7c) cannot be swapped, polymorphed, or confused
  (`docs/combat.md` §2).

## Owner Decisions (2026-12-01)

1. **Reddo** (`mirror_ward`): the next spell that lands on the caster within 10 s still lands, and
   the same spell is cast back at whoever cast it, for free, at power 1. One copy per cast of
   Reddo. (Recole, later, blocks instead.)
2. **Revoca** (`recall`) works across dimensions: from the Regnum it takes the caster to their bed
   or respawn anchor in the overworld (world spawn when they have none or it is gone).
3. **Perturbo** (`confuse`): on a player (PvP on) forward/back and left/right are swapped for 5 s; a
   mob loses its target and stumbles in random directions for 5 s.
4. **Pullus** (`polymorph`): killing the chicken kills the original mob (its own loot, spell-kill XP
   and penalties when a spell did it). Named and tamed mobs are not affected.

## Implementer Calls (stated to the owner)

1. Mixins: one common `magicboom.mixins.json` listed by both loaders; used for mark's damage bonus,
   the confused player's input, and refusing temporary enchantments in the anvil, grindstone, and
   enchanting table.
2. New optional spell field `amount` (a share or count an effect needs: repair 0.25, mark 0.3).
   New optional projectile fields `count` (default 1), `spread` (degrees, default 0), and `bounces`
   (default 0); `homing` (already in the schema) now works.
3. Homing turn rate, the homing and ricochet search radii (8 blocks), and Pullus' revert rules are
   Java constants (noted in known issues, like the cone angle).
4. `repair` works on any vanilla damageable item in the main hand, but not on wands (the repair
   table with plant planks stays the only way to fix a wand). An undamaged item is no target.
5. `enchant` picks a level 1 enchantment from `#minecraft:in_enchanting_table` that fits the held
   item and does not clash with its enchantments; an item that already holds a temporary one, or
   for which none fits, is no target. The temporary mark is the `magicboom:temporary_enchantment`
   component (enchantment + overworld end time); it is stripped when expired (checked on the
   player's tick), when the item is dropped, and on join.
6. `pocket` opens a one-row chest screen on the player's own 9 stacks (player data version 5,
   `pocket` list); every change is written straight back, so nothing can be duplicated; the screen
   is closed when the 30 s run out.
7. `portal`: one end at the caster's feet, the other on the aimed block top within 16 (same
   dimension, room for a player). Players and mobs (not bosses) stepping in move to the other end,
   then wait 2 s before they can use it again. Visual: portal particles only, no model.
8. `sentry`: a stationary, gravity-free entity (10 HP) on the aimed block within 6 that shoots a
   3-damage spell projectile, owned by the caster, at the nearest hostile mob (or a mob targeting
   the caster) within 16 every second for 30 s. It never targets players. Placeholder renderer: a
   floating, turning amethyst cluster.
9. Reddo's copy is cast on the next server tick (never inside the hit), facing the attacker; self
   spells never "land", so they are never copied.

## Review Focus

1. Reddo loops: two players with Reddo, PvP on — exactly one copy each, then it stops.
2. Pullus: no item loss or duplication of the original mob (chunk unload while a chicken, server
   restart, chicken killed by a non-spell); named/tamed/boss/player refused at no cost.
3. Capio: the temporary enchantment never survives past 60 s in a player's inventory, a drop, or a
   relog, and cannot be locked in through an anvil, grindstone, or enchanting table.
4. Sinus: closing early, dying, logging out, or the 30 s end never lose or duplicate items.
5. Res and Porta respect PvP, bosses, riders, and never put anyone inside blocks.

---

### Task 1: Groundwork

**Files:** common mixin config + both loader manifests; `spell/Spell.java` (`amount`),
`spell/ProjectileSpec.java` (`count`, `spread`, `bounces`); `entity/SpellProjectile.java` (carries
its spell id); `spell/effect/SpellHits.java` (called by every effect that lands on another entity);
`spell/effect/ArcaneEffects.java` (the three marker effects); tag `magicboom:bosses`.

- [ ] Unit tests for the new codec fields (defaults; negative count/bounces rejected). The mixin
  config loads on both loaders (GameTest runs start). Commit `Add groundwork for the Arcanum spells`.

### Task 2: Projectile and line spells — beam, seeker, ricochet, swarm

- [ ] GameTests first: beam hurts two villagers on one line by 9 each and stops at a wall; seeker
  turns toward a zombie off to the side; ricochet hits three zombies in turn; swarm fires five
  projectiles; a PvP-off player is untouched. Then effects + JSON + lang. Commit.

### Task 3: Target spells — mark, confuse, swap, polymorph

- [ ] GameTests first: a marked zombie takes 30% more from a bolt; a confused zombie has no target;
  swap exchanges caster and zombie positions and refuses a boss-tagged mob; polymorph turns a
  zombie into a chicken that reverts after 160 ticks with the zombie's equipment and health;
  killing the chicken kills the zombie; named mobs and players are refused. Client input inversion
  is checked by hand. Then effects, `polymorph_chicken` entity (+ renderer), mixins, JSON, lang.
  Commit.

### Task 4: Self spells — repair, recall, enchant, pocket

- [ ] GameTests first: repair restores 25% of a damaged sword and refuses a wand and a full sword;
  recall moves the caster to their set respawn point (same level in the test server); enchant adds
  one level 1 enchantment and it is gone after 1200 ticks and when dropped; pocket keeps items
  across two casts. Then effects, component, player data v5, menu, mixins, JSON, lang. Commit.

### Task 5: Reddo, Porta, Vigil

- [ ] GameTests first: a bolt from A at B (PvP batch) hurts B and a copy then hurts A, once;
  a zombie walking into a portal end comes out at the other; a sentry shoots a nearby zombie and
  leaves after 600 ticks, and ignores a player. Then effects, `spell_portal` and `sentry` entities
  (+ renderers), JSON, lang. Commit.

### Task 6: Close

- [ ] Docs: `docs/tech.md` §1.1 (new fields), `docs/registry.md` (new entities, effects, tag,
  component), `docs/balance.md` §6 details, known issues, local AGENTS.md, memory. Full build,
  unit tests, both GameTest runs; fresh code review and fixes; owner manual check on Fabric.
