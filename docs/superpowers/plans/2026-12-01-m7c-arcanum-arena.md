# M7c Arcanum Arena Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The Arcanum arena island with three waves, the Thread Weaver, and Aetheron; the artifact,
the school key and vault; the Trial of Mastery turn-in; the first-clear +1 max mana.

**Architecture:** Pure logic (`arena/ArenaFight` state machine, `entity/BossPhases` schedule) is
unit-tested; `arena/ArenaService` runs it on the server tick against an `arena/ArenaSite` (geometry,
like `SchoolSite`) and keeps its state in Regnum saved data. Entities, blocks, and items follow the
M7b patterns (`RuneConstruct`, `QuestBoardBlock`, `SchoolItems`). The arena is placed by hub
version 4.

**Tech Stack:** Java 21, Minecraft 1.21.1, Architectury (Fabric + NeoForge), GameTest, JUnit,
Python template/asset scripts.

**Spec:** `docs/superpowers/specs/2026-12-01-m7c-arcanum-arena-design.md`

## Global Constraints

- Code, docs, commits in English; never delete comment lines; logic in `common/`.
- Player-facing text only through `en_us.json`.
- Every new GameTest is declared in common and in both loader classes (`python tools/world_gametests.py`
  for `WorldGameTests`/`ArcanumGameTests`/`SchoolGameTests`; check how M7b added `SchoolGameTests`).
- Both `:fabric:runGametest` and `:neoforge:runGametest` pass, plus `:common:test`.
- Numbers from the spec: arena center (−160, 100, 0), island radius 18, floor radius 12, walls 3
  high, 6 pillars, arch east; waves 3/4/5 (60% construct); 3 s (60 ticks) pauses; failure after 10 s
  (200 ticks) empty; rest 10 min (12 000 ticks) or empty; Weaver 40 HP / 7 dmg, bind every 8 s for
  2 s (slowness amplifier 9, 40 ticks), pull 3 blocks, range 12, 5% island spawns, max 1 per site,
  drops 1–2 fragments; Aetheron 300 HP / 10 dmg, bolt every 40 ticks (30 in phase 3), phases at 66%
  and 33%, 2 s (40 ticks) invulnerable change, abilities every 160 ticks (100 in phase 3), barrage
  5 homing bolts × 4 dmg, swap + 10 dmg within 3 blocks, mirror 4 s (80 ticks); 4 fragments drop;
  artifact −10% cooldown; vault: gold spell book + 4–8 amethyst, once per player, key kept.

## Review Focus

1. A fighter who logs out mid-fight: the arena must fail after 200 ticks, not hang (ArenaFight test
   `failsWhenEmptyLongEnough`; ArenaService treats offline as absent).
2. Server restart mid-fight: tagged arena creatures removed on load, state idle (`ArenaService`
   load test via `ArenaData` round-trip with a running fight → loads idle).
3. Spell mirror must not reflect a reflected hit forever (Aetheron reflects only damage whose
   attacker is a player, and the reflected hit's attacker is Aetheron) — GameTest
   `aetheronMirrorReflectsSpellDamage`.
4. Two players killing Aetheron: both get credit, artifact once each, fragments dropped once
   (GameTest `arenaClearCreditsEveryoneInside`).
5. Opening the vault twice / without key: second open refused, loot not duplicated
   (GameTest `vaultOpensOncePerPlayer`).

---

### Task 1: Player data v7, Mastery turn-in, artifact and key items

**Files:**
- Modify: `common/.../data/PlayerData.java`, `PlayerDataStore.java`, `quest/MasterService.java`,
  `spell/SpellCaster.java` (cooldown), `item/SchoolItems.java`, `en_us.json`, `docs/tech.md`
- Create: `common/.../item/SchoolArtifacts.java`
- Test: `SchoolGameTests` (`masteryTurnsInAfterAetheron`, `artifactShortensCooldown`), PlayerData
  unit test if one exists (else GameTest `playerDataV7RoundTrip`).

**Interfaces (produces):**
- `PlayerData.bossKills(): Set<ResourceLocation>`, `clearedAreas(): Set<String>`,
  `openedVaults(): Set<SpellSchool>`; `CURRENT_DATA_VERSION = 7`.
- `PlayerDataStore.addBossKill(level, uuid, id): boolean`, `addClearedArea(level, uuid, area): boolean`,
  `openVault(level, uuid, school): boolean` (each returns whether new).
- `SchoolItems.ARTIFACT_ARCANUM`, `SchoolItems.SCHOOL_KEY_ARCANUM` (stack size 1).
- `SchoolArtifacts.cooldownMultiplier(ServerPlayer): double` → 0.9 when `artifact_arcanum` is in
  the offhand or hotbar, else 1.0; applied in `SpellCaster.applySpell` on top of the wand multiplier.
- `MasterService.bossDefeated` → `data.bossKills().contains(boss)`.

- [ ] Write tests: turn-in refused at MASTERY without the kill, accepted after `addBossKill(aetheron)`
  (gives leggings, boots, key, seven spells, stage MASTERED); bolt cooldown with artifact in hotbar is
  `round(20 * 0.9)` ticks (check bolt's `cooldown_ticks`).
- [ ] Run, see them fail. Implement. Run `:common:test` + Fabric GameTests, pass. Commit.

### Task 2: Pure fight and boss schedule logic

**Files:**
- Create: `common/.../arena/ArenaFight.java`, `common/.../entity/BossPhases.java`
- Test: `common/src/test/java/com/magicboom/arena/ArenaFightTest.java`,
  `.../entity/BossPhasesTest.java`

**Interfaces (produces):**
- `ArenaFight` immutable record: `Stage { IDLE, WAVE, ELITE, BOSS, RESTING }`, `wave (1–3)`,
  `stageTick`, `emptyTicks`, `clearedAt`. Methods: `start(long now)`; `tick(long now, boolean anyoneInside,
  int creaturesLeft): Step` where `Step(ArenaFight next, Optional<Spawn> spawn, Event event)`,
  `Spawn { WAVE(n), ELITE, BOSS }` with `waveSize(n) = 2 + n`, `Event { NONE, FAILED, CLEARED }`;
  `bossKilled(long now)` → RESTING; `canStart(long now, boolean anyoneInside)` (IDLE, or RESTING
  and (empty or ≥ 12 000 ticks since clear)). Pause 60 ticks between a stage's last kill and the
  next spawn; failure after 200 consecutive empty ticks during WAVE/ELITE/BOSS.
- `BossPhases.phase(float health, float max): int` (1 above 66%, 2 above 33%, else 3);
  `Ability { BARRAGE, SWAP, MIRROR }`; `abilityFor(int phase, int count): Ability` (phase 1 always
  BARRAGE; phase 2 alternates BARRAGE/SWAP; phase 3 rotates BARRAGE/SWAP/MIRROR);
  `abilityInterval(phase)` 160/160/100; `boltInterval(phase)` 40/40/30.

- [ ] Write tests: `startsFirstWaveOfThree`, `nextWaveAfterPause`, `eliteAfterThirdWave`,
  `bossAfterElite`, `failsWhenEmptyLongEnough`, `briefAbsenceDoesNotFail`, `restLocksUntilEmptyOrTenMinutes`,
  `phaseThresholds`, `abilityRotation`.
- [ ] Fail, implement, pass, commit.

### Task 3: Arena site, templates, hub v4, vault placement

**Files:**
- Create: `common/.../arena/ArenaSite.java`
- Modify: `tools/structures.py` (`arena_arcanum`, `bridge_arena_arcanum`; school template basement
  gets `magicboom:school_vault` in place of the amethyst block), `world/RegnumHub.java` (version 4:
  place arena + bridge, and `setBlock` the vault in an existing tower), `world/PlantIslandLayout.java`
  (clear of arenas), `world/SchoolSites.java` (`isProtected` also covers arenas), `docs/world.md`
- Test: `WorldGameTests` (`arenaTemplateMatchesSite` — altar, arch, pillars, wall height checked by
  blocks like M7b's template test), unit test for `ArenaSite.inside`.

**Interfaces (produces):**
- `ArenaSite(SpellSchool school, BlockPos center, int islandRadius, int floorRadius, ResourceLocation template,
  BlockPos templateCenter, ResourceLocation bridgeTemplate, BlockPos bridgeOrigin, int bridgeLength)`;
  `ARCANUM` at (−160, 100, 0); `of(school)`; `inside(Vec3)` (horizontal distance ≤ 12 from center and
  floorY < y ≤ floorY + 3); `altar()` (floor + 1, just inside the east arch); `bossSpawn()` (west,
  9 blocks from center); `arch()` (list of arch opening positions); `riftSpots()` (4 positions 4
  blocks from center on the diagonals); `waveSpawns()` (west-half floor spots); `protects(BlockPos)`;
  `clearOf(x, z, radius, clearance)`; `area()` (AABB incl. ledge, for the boss bar/watchers).
- Constructor/`forTest(BlockPos center)` so GameTests lay a stand-in arena over the test area.

- [ ] Write the template test, run `python tools/structures.py`, implement ArenaSite, hub v4,
  protection, plant clearance; `python tools/structures.py --check` clean; GameTests pass; commit.

### Task 4: Blocks — altar, rift, vault

**Files:**
- Create: `block/ArenaAltarBlock.java`, `block/ArenaRiftBlock.java`, `block/SchoolVaultBlock.java`
- Modify: `block/ModBlocks.java`, `item/SchoolItems.java` (block items for creative), `en_us.json`,
  `tools/arcanum_assets.py` (block textures/models/blockstates), loot tables (none: unbreakable).
- Test: `SchoolGameTests` `vaultOpensOncePerPlayer`, `vaultRefusesWithoutKey`; `WorldGameTests`
  `riftMovesPlayerInsideArena` (stand-in arena).

**Interfaces:**
- Altar: `useWithoutItem` → `ArenaService.useAltar(ServerPlayer, BlockPos)` (Task 7; until then a
  static hook `ArenaAltarBlock.useHandler` set by ArenaService.init, like `SchoolMasterEntity.interactHandler`).
- Rift: `stepOn` → `ArenaService.rift(ServerPlayer)`; 40-tick per-player wait (entity tag time map
  in ArenaService).
- Vault: `useItemOn` with the school key → `SchoolVaultBlock.open(ServerPlayer, SpellSchool)`:
  `openVault` new → give `gold_spell_book` + 4–8 amethyst shards (drop when full); otherwise message.
  All three: strength −1, no loot.

- [ ] Tests, fail, implement, assets, pass, commit.

### Task 5: Thread Weaver

**Files:**
- Create: `entity/ThreadWeaver.java`, loot table `data/magicboom/loot_table/entities/thread_weaver.json`
  (1–2 rune fragments), tag `data/magicboom/tags/entity_type/elites.json`
- Modify: `entity/ModEntities.java`, `school_mobs/arcanum` tag (add weaver), `spell/effect/Targets.isFixed`
  (elites tag), `world/SchoolSites.keepCreatures` (5% weaver, max 1 alive in site area),
  `client/SchoolRenderers.java` + both loaders' renderer registration, spawn egg, `tools/arcanum_assets.py`,
  `en_us.json`
- Test: `SchoolGameTests` `weaverBindsAndPulls` (player 8 blocks away gets slowness 9 and moves ≥2
  blocks closer after the ability), `weaverIsFixed`.

**Interfaces:** `ThreadWeaver extends Monster`: 40 HP, 7 damage, `MeleeAttackGoal`, floats
(no gravity, slow hover like the wisp but walks the floor height); `bindTimer` 160 ticks;
`bind(ServerPlayer)` public for tests.

- [ ] Tests, fail, implement, pass, commit.

### Task 6: Aetheron

**Files:**
- Create: `entity/Aetheron.java`, loot table (4 rune fragments), renderer in `SchoolRenderers`
- Modify: `ModEntities`, `tags/entity_type/bosses.json` (add), loaders' renderers,
  `tools/arcanum_assets.py`, `en_us.json` (name, phase lines)
- Test: `SchoolGameTests` `aetheronPhaseChangeIsInvulnerable`, `aetheronMirrorReflectsSpellDamage`,
  `aetheronSwapTradesPlaces`, `aetheronBarrageFiresFive`.

**Interfaces:** `Aetheron extends Monster`: 300 HP, 10 damage, knockback resistance 1, no gravity
(hovers ~1 block over the floor), `ServerBossEvent` (purple, shown to players in `arena.area()`);
`setHome(BlockPos spawn, ArenaSite site)` (saved in NBT); if outside `site.inside` → back to home.
Uses `BossPhases`. `hurt`: during phase change → false; during mirror, damage of type
`magicboom:spell`/`spell_armor_piercing` whose attacker is a player → not taken, the attacker takes
the same amount as `SpellDamage.spell(level, this, this)`. Bolts are `SpellProjectile` owned by
Aetheron (10 dmg); barrage bolts use `configureFlight(true, 0)` — check that homing picks players for
a mob owner, else add an owner-aware target filter. Swap: farthest player inside the arena, swap
positions, then 10 spell damage to players within 3 blocks. Phase change: chat line + sound to
players inside; phase 2 → `ArenaService.openRifts(site)` (hook). Public methods `useAbility(Ability)`,
`phase()`, `mirroring()` for tests.

- [ ] Tests, fail, implement, pass, commit.

### Task 7: ArenaService — running fights

**Files:**
- Create: `arena/ArenaService.java`, `arena/ArenaData.java`
- Modify: `MagicBoom.java` (init), `en_us.json` (altar busy/resting/peaceful, fight start, wave,
  failed, cleared, first clear)
- Test: `WorldGameTests` on a stand-in arena: `altarStartsFightAndSealsArch`,
  `waveAdvancesWhenCreaturesDie`, `fightFailsWhenFighterLeaves`, `arenaClearCreditsEveryoneInside`
  (two mock players, kill Aetheron → both `bossKills`, `clearedAreas`, +1 max mana once, artifact
  once each, fragments on ground once), `altarRefusedInPeaceful`. `ArenaData` round-trip unit test
  (running → loads IDLE).

**Interfaces:** `useAltar(ServerPlayer, BlockPos)`, `rift(ServerPlayer)`, `openRifts(ArenaSite)`,
`fight(ArenaSite): ArenaFight` (tests), `tick(ServerLevel, ArenaSite)` (tests call directly with a
stand-in site; the server tick runs real sites in the Regnum). Spawned creatures get entity tag
`magicboom.arena.<school>`; leftovers with that tag and no running fight are discarded on load
(`EntityEvent.ADD` / first tick). Seal: purple stained glass in `arch()` while not IDLE/RESTING, air
after. Credit on Aetheron's death (`EntityEvent.LIVING_DEATH`, type aetheron, tag present).

- [ ] Tests, fail, implement, pass both loaders, commit.

### Task 8: Docs and wrap-up

- Modify: `docs/world.md`, `docs/combat.md`, `docs/registry.md`, `docs/tech.md`,
  `docs/known-issues.md` (constants list, potions missing from drops/vault, one artifact),
  `docs/roadmap.md` (M7c done after the owner's check), `AGENTS.md` status.
- [ ] Full test run (`:common:test`, both GameTests), fresh code review, fix, launch the Fabric dev
  client for the owner's playtest with a Turkish checklist.
