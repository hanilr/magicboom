# M7b Arcanum School Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The first school a player can join: the Arcanum island and tower west of the hub, reached
by a bridge; the Master of Threads with the three Arcanum quests, which teach the M7a spells; the
two Arcanum creatures and their drop, `rune_fragment`; discovering the school; the Arcanum uniform.
The arena, Thread Weaver, Aetheron, artifact, vault, and key are M7c, so the Trial of Mastery can be
given but not finished yet.

**Architecture:** The island, tower, and bridge are templates from `tools/structures.py`, placed
once like the hub (hub version 3 places them; an older hub gets them on the next server start).
Quests are a pure state machine (`quest/`) over per-player quest data (player data version 6), run
by a master service that reuses the dialogue screen and payloads. Masters are one `SchoolMaster`
entity class with a school; only `master_arcanum` is registered now. Creatures spawn from a small
server-side spawner around players on the school island and bridge, never in the tower.

**Spec:** `docs/world.md` §5 (schools, tower layout, uniforms, quests, materials), §11 (mobs, drops,
spawning); `docs/books.md` §4 (Arcanum groups); `docs/dialogue.md` §2 (`master_arcanum`);
`docs/balance.md` §2 (quest XP 50, discovery XP 100) and §5 (+2 max mana per school, Arcanum set
+1 max mana); `docs/registry.md`.

## Global Constraints

Everything in the earlier plans' Global Constraints still holds. Plus:

- Numbers from the docs: normal mob 20 HP, 4 damage; drop 0–1 `rune_fragment` (50%); quests
  Entry = kill 10 Arcanum creatures + bring 4 fragments, Knowledge = cast `Pessulus` 25 times (any
  source; wand `bolt` variants count) + bring 8, Mastery = defeat Aetheron (M7c); each quest +50
  XP; discovery +2 max mana and +100 XP once; uniform piece −2% Arcanum mana cost, full set +1 max
  mana; uniform = leather armor points and durability.
- Rewards (`docs/books.md` §4, `docs/world.md` §5.3): Entry teaches `bolt`, `disarm`, `unlock`,
  `blink`, `beam`, `seeker` and gives the hood; Knowledge teaches `repair`, `ricochet`, `swarm`,
  `mark`, `confuse`, `polymorph` and gives the robe; Mastery (M7c) teaches the rest and gives
  leggings, boots, and the key. Spells already known are skipped; learning gives the usual XP.
- Quest progress only counts while that quest is active (kills before the Entry quest do not).

## Owner Decisions (2026-12-01)

1. The tower is reached by a **bridge** from the hub's purple (west) path; the hub's launch pads
   stay as they are.
2. **Rune Construct** is a slow, heavy melee rune golem; **Mirror Wisp** is a small flying spirit
   that shoots 4-damage arcane bolts from range.

## Implementer Calls (stated to the owner)

1. Layout: the Arcanum island is centered on (−110, 100, 0), radius 14, an upside-down cone like the
   hub; the bridge is 3 wide, purple and deepslate, at the plaza's height from the end of the purple
   path (x −17) to the island's rim, with low walls. Plant islands never generate within 40 blocks of
   the island or along the bridge (worlds that already generated islands there get the tower placed
   over them).
2. Tower: 11×11, six levels per `docs/world.md` §5.1 (vault room left empty until M7c, entrance hall
   with banners and braziers, study hall with lecterns and bookshelves, training room with target
   blocks, master's chamber with the master and the `quest_board`, roof with a purple beacon beam).
   `training_dummy` and `school_vault` come later.
3. The master talks through the existing dialogue screen: his line for the current quest, plus
   "Turn in" when its requirements are met (the materials are taken from the inventory then). A
   short draft line each for "not yet", "turned in", and the pending Mastery quest goes into
   `docs/dialogue.md` for the owner to approve.
4. `quest_board`: right-click shows the player's Arcanum quest and progress in chat.
5. Discovery: the first time a player stands inside the tower, +2 max mana, +100 XP, and a message.
6. Spawning: every 5 s, for each player on the island or bridge (outside the tower), keep up to 6
   Arcanum creatures within 32 blocks, spawning 16–28 blocks from the player on the island top or
   bridge; 60/40 Construct/Wisp.
7. Mob-owned spell projectiles hurt players whatever the PvP setting (PvP is about players).
8. Placeholder looks: Rune Construct on the zombie model, Mirror Wisp on a small ghast model, the
   master on the villager model, all flat purple textures; uniform armor textures in purple.
9. Player data version 6: `quests` (per school: stage, kills, casts) and `discovered_schools`.

## Review Focus

1. Quest turn-in: materials taken exactly once, never more than needed, nothing lost when the
   inventory is full (rewards that do not fit are dropped at the player's feet).
2. Progress cannot be farmed or carried: kills/casts only during their quest, and two players'
   progress never mixes.
3. Placement: the tower, island, and bridge are placed exactly once per world, also on an upgraded
   M6b hub; no plant island overlaps them in new worlds.
4. Spawner: never inside the tower or on the hub, never above the cap, no spawns in a Regnum with no
   players there.
5. Uniform bonuses: the mana discount only for Arcanum spells, the +1 max mana only while all four
   pieces are worn, and it goes away cleanly when one comes off.

---

### Task 1: Data and quest logic

`quest/SchoolQuest` (pure: stages, requirements, rewards per school, from the docs), player data
v6, store methods. Unit tests: stage order, progress counts only in the right stage, turn-in needs
both parts, v5 saves migrate.

### Task 2: Items and uniform

`rune_fragment`, the four Arcanum uniform pieces (armor material, recipes, textures), uniform
bonuses (mana discount in the cast check, +1 max mana while the full set is worn). GameTests.

### Task 3: Creatures

`rune_construct`, `mirror_wisp` (attributes, AI, Wisp's bolt), loot tables, renderers, the entity
type tag `magicboom:school_mobs/arcanum`, the spawner. GameTests: construct attacks, wisp shoots a
player with PvP off, drop, spawner cap and tower exclusion.

### Task 4: Island, tower, bridge, master

Templates in `tools/structures.py`, hub version 3, plant island exclusion, `master_arcanum` entity,
`quest_board` block, discovery. GameTests: templates match the layout, master marker spawns one
master, discovery once.

### Task 5: Master dialogue and quests

Master service and dialogue stages, kill and cast counting, turn-in, rewards, lang lines, draft
dialogue. GameTests: Entry from greeting to turn-in (kills, fragments, spells, hood, XP), Knowledge
casts count only in Knowledge, Mastery cannot be turned in without Aetheron.

### Task 6: Close

Docs, known issues, AGENTS.md, memory; full build, unit tests, both GameTest runs; fresh review and
fixes; owner playtest on Fabric.
