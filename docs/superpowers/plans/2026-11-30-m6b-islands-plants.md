# M6b Floating Islands, Wand Plants, and the Island Guardian Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fill the Regnum around the hub with small floating islands, each grown with one of the
eight wand plants; make wands from those plants; and give players a way across the void: the Island
Guardian on the hub teaches the glide spell `Pervenire`, launch pads on the hub's rim throw players
up, and falling into the void sends a player home with half health.

**Architecture:** Islands are a custom structure type (`magicboom:plant_island`) placed by a
`random_spread` structure set that the Regnum's flat void generator lists in its
`structure_overrides`; the piece builds the island shape in code and grows its species with that
plant's configured feature. Plants are data: log, wood-like stem, leaves, sapling, planks, and branch
per species, with vanilla tree/flower features in `worldgen/configured_feature/`. Wand parts switch
their `ingredient` to the branches (data only); the repair table takes the tag
`magicboom:wand_planks`. The Guardian reuses the Keeper's dialogue machinery (`OpenDialoguePayload`
with `npc = island_guardian`).

**Tech Stack:** Minecraft 1.21.1, Architectury (Fabric + NeoForge), Java 21, JUnit 5, GameTest,
Python 3 (asset and template generators).

**Spec:** owner decisions below; `docs/world.md` §4, §12; `docs/design.md` §4 (wand inputs);
`docs/systems.md` §2 (tables); `docs/known-issues.md` "Open work".

## Owner Decisions (2026-11-30)

- **Plants and inputs:** Stevia → mini (tiny sugar herb), Genista → small (little yellowish broom
  bush), Atriplex → medium (saltbush), Celtis → large (big hackberry tree), Fraxinus → thin
  (slender ash-family tree), Photinia → branchy (reddish branchy shrub), Echinacea → smooth (a
  flower), Vitex → thick, read as "rough" (purplish tree). The `thick` id stays.
- **Wand input:** each plant drops a `<name>_branch`; the crafting table takes branches instead of
  vanilla items, and the repair table takes the plants' planks.
- **Saplings** can be planted anywhere but grow only in the Regnum.
- **One species per island.**
- **Island Guardian** on the hub teaches the new glide spell **`Pervenire`**, which lasts until the
  caster touches the ground.
- **Launch pads** on the hub throw players up so they can glide to the islands.
- **Return:** through the return gate, or by jumping into the void: the player arrives at the
  shrine portal they came through with half health.

## Decisions (implementer calls, to confirm with the owner)

1. **`Pervenire`** (`magicboom:glide`): Aer school, self, mana 3, cooldown 10 s, tags
   `movement`, `mobility`. While it lasts the caster falls slowly (like slow falling) and keeps
   their horizontal speed instead of losing it to air drag, so a glide from a launch carries far.
   It ends on landing, in water, or on starting to fly (elytra, creative). Taught by the Guardian
   (learning source `ISLAND_GUARDIAN`, gives learn XP); `docs/design.md` gains it as spell 73.
2. **Island Guardian** (`island_guardian`): like the Keeper (invulnerable, still, persistent),
   standing on the hub plaza beside the arrival point. Dialogue: `greeting` → `offer` (Learn /
   Leave) → `taught`; later visits show `return`. Lines written in `docs/dialogue.md` §1b for the
   owner to approve. He is placed with the hub (a data marker in the hub template). Hubs placed by
   M6a worlds get him on the next server start (a one-time upgrade flag in the hub data).
3. **Launch pads** (`launch_pad` block, no item): six on the plaza rim, one at the end of each path
   stub. Stepping on one throws a player who knows `Pervenire` 14 blocks up and outward along the
   path (horizontal 1.2 blocks/tick); a player who does not is told to see the Guardian. Mobs are
   not thrown. Numbers are block-class constants listed in known issues.
4. **Void return:** in the Regnum, a player below y 0 is sent like the return gate (in front of the
   last shrine portal, or to spawn) with health set to half of max (or kept, if already lower). No
   fall damage on arrival. Creative and spectator players are left alone.
5. **Islands:** structure `magicboom:plant_island`, set `random_spread` spacing 7 chunks, separation
   3; never within 48 blocks of the hub center. Shape: a flat-topped, upside-down cone of stone and
   dirt with a grass top, radius 6–11, top at y 80–110. Species picked from the island's seed. Trees
   get 1–3 plants, bushes 3–6, Echinacea 8–14 flowers. Bridges are not built.
6. **Plants:** each species has log, stripped log, planks, leaves, and sapling (Echinacea: the flower
   and a "seed" sapling-like item that plants it, no log; its planks come from crafting its branch
   ×4). Branches drop from leaves (like sticks, 1 in 10) and from breaking the flower; 1 log crafts
   into 4 planks and 2 branches. Placeholder art in the school-free palette (red for Photinia, yellow
   for Genista, purple for Vitex, the rest greens and browns). Fuel values and tags (`logs`,
   `leaves`, `saplings`, `planks`, axe/hoe mineable) follow vanilla.
7. **Wand parts:** the eight `size_*` / `texture_*` files point at the branches. Existing wands keep
   working; only new crafts change.
8. **Saplings outside the Regnum:** placed and kept, but their random tick does nothing unless the
   level is the Regnum (bone meal also does nothing there).

## Review Focus

1. A glide that ends correctly: landing, water, elytra, a relog mid-air, death mid-air (tests).
2. A void fall with no last portal, and in creative (tests).
3. The hub upgrade for M6a worlds places the Guardian once, not on every start.
4. Islands never overlap the hub, and a species' plants all fit on its island.
5. A sapling planted in the overworld never grows, even with bone meal.

---

### Task 1: Plant blocks and items

Blocks, items, tags, loot tables, recipes, models, placeholder art (`tools/plant_assets.py`), lang;
sapling growth gated to the Regnum. GameTests: each log drops itself, leaves can drop a branch,
log → planks + branches recipe, overworld sapling never grows, Regnum-only growth rule unit tested.

### Task 2: Plant features and wand parts

`worldgen/configured_feature/` per species, sapling tree growers, wand part ingredients → branches,
`magicboom:wand_planks` tag on the repair table. GameTests: crafting a wand from branches, repairing
with each plank, vanilla logs no longer craft wands.

### Task 3: Floating islands

`world/PlantIslandStructure` + piece, structure set, the Regnum generator's `structure_overrides`.
GameTests: an island piece placed in the test area has a grass top, one species, and fits its box;
the hub-distance rule unit tested.

### Task 4: Pervenire

Spell JSON, `spell/effect/GlideEffect`, the glide state (ends on ground, water, flying, death),
lang. GameTests: horizontal speed kept, slow fall, ends on landing, ends in water.

### Task 5: Island Guardian, launch pads, void return

Entity, dialogue (shared with the Keeper's screen), hub template markers and launch pads, hub
upgrade flag, launch rule, void return in `RegnumTravel`. GameTests: Guardian teaches Pervenire,
launch pad throws a learned player and not others, void return with half health, creative ignored.
Manual: the full loop on Fabric.

### Task 6: Docs

`docs/world.md` §4, §7; `docs/design.md` (spell 73, wand inputs); `docs/balance.md`;
`docs/registry.md`; `docs/dialogue.md` §1b; `docs/systems.md`; `docs/known-issues.md`; `AGENTS.md`.
Full verification, fresh review, owner playtest.
