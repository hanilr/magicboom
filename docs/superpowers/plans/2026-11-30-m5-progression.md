# M5 Progression Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add wizard levels and XP, a pluggable learning API, and forbidden points (tracking, the
peaceful-creature penalty, and the daily dawn check), with the level shown beside the mana bar.

**Architecture:** Player data grows to version 3 (level, XP, daily cast XP, forbidden points, last
dawn check). Pure classes (`progression/WizardLevels`, `progression/ForbiddenTiers`) hold the rules
and are unit tested; thin services (`WizardXp`, `ForbiddenPoints`, `learning/Learning`) apply them to
a player, save, and sync. Kill XP and the peaceful penalty listen to Architectury's living hurt and
death events and only react to Magic Boom spell damage. The daily fight itself (dread enemies) is
not built here: the dawn check picks a tier and calls a hook that the forbidden milestone fills.

**Tech Stack:** Minecraft 1.21.1, Architectury (Fabric + NeoForge), Java 21, JUnit 5, GameTest.

**Spec:** `docs/design.md` §5, §8, §9; `docs/balance.md` §2 (XP, level table), §3 (forbidden points,
tiers); `docs/tech.md` §2.1 (player data), §4 (payloads), §5 (config), §6 (commands); owner decisions
below.

## Global Constraints

Everything in the earlier plans' Global Constraints still holds (comments never deleted, English
artifacts, numbers from data or config, payloads through `MagicBoomNetwork.sendToPlayer`, both
loaders' GameTests pass). Plus:

- Levels 1–20; XP to next level `100 + 50 × (level − 1)`; at the cap XP stops counting.
- Level table (`docs/balance.md` §2): max mana 10, 11, 11, 12, 12, … 20 — a bonus of
  `floor(level / 2)` over `base_max_mana`; mistype damage 1.0 (L1–2), 0.8 (3–4), 0.6 (5–6),
  0.4 (7–8), 0.2 (9+).
- XP: successful cast +1 (at most 100 per in-game day, overworld `dayTime / 24000`), spell kill +5,
  learning a new spell +20. Win forbidden fight +30, quest +50, discover school +100 are config
  values with no caller yet.
- A cast only earns XP when it succeeds (the effect did something).
- Forbidden tiers: 0 none, 1–2 tier 1, 3–4 tier 2, 5–7 tier 3, 8+ tier 4. Checked once per in-game
  day at dawn on overworld time.
- **Owner decisions (2026-11-30):**
  - Killing **any** mob with a spell gives +5 XP (players do not count).
  - Harming a **villager-type** creature with a spell adds forbidden points: the caster's first
    damaging spell hit on that creature +1, later hits on it +0, killing it with a spell +1 more.
    Villager-type = entity type tag `magicboom:peaceful` (villager, wandering trader, iron golem,
    allay), changeable by datapack.
  - Forbidden points are infrastructure only in M5: stored, raised by forbidden spells and the
    penalty, set by command, checked at dawn; the fight comes with the forbidden milestone.
  - The level shows beside the mana bar (level number and a thin XP line); a level-up shows a
    message and plays a sound.
  - Wands: a cast refused as `DISABLED` or `UNAVAILABLE` no longer counts as a failed cast.

## Decisions (implementer calls, stated to the owner)

1. The level table lives in the server config as `wizard_levels`: a list of rows
   `{ "xp_to_next", "max_mana_bonus", "mistype_damage" }`, one per level, defaults from the balance
   table; the level cap is the list length. `mistype_damage` (single value) is removed from the
   config; an old file's key is ignored.
2. XP values are config: `xp_cast` 1, `xp_spell_kill` 5, `xp_learn` 20, `xp_forbidden_win` 30,
   `xp_quest` 50, `xp_discover_school` 100, `daily_cast_xp_cap` 100.
3. `learning/LearningSource` is a record `(ResourceLocation id, boolean grantsXp)`; M5 has
   `COMMAND` (no XP). Keeper, masters, mage, and pact add their own constants later.
   `/magicboom learn` teaches without XP. Variant ids are refused by `learn` and left out of
   `learn all` (fixes the M4 known issue).
4. A "spell kill" is a death whose damage source is `magicboom:spell` or
   `magicboom:spell_armor_piercing` with a player attacker; burning after `fire_burst` or a fall
   after `force_push` does not count.
5. The "already penalized" mark is an entity tag `magicboom.harmed.<caster uuid>`, saved with the
   creature, so a relog does not reset it.
6. A player offline at dawn is checked when they next join (once, however many days passed).
7. The dawn hook `ForbiddenPoints.fightHook` is a `BiConsumer<ServerPlayer, Integer>` that only logs
   in M5.
8. `WizardLevelSyncPayload(level, xp, xpToNext)`; forbidden points are not synced yet (nothing shows
   them).
9. Commands: `level <players> set <level>` (XP reset to 0), `xp <players> add <amount>`,
   `forbidden <players> set <points>`, and `forbidden <players> get` is left out (YAGNI).

## Review Focus

1. A level-up at the cap or across several levels at once (a large XP grant) — level never passes
   the cap, max mana and the mistype damage follow the new level at once (test in Task 2/3).
2. The day boundary for the cast XP cap after sleeping — the new day resets the count (test in
   Task 3).
3. A villager hit twice then killed by spells — exactly 2 points; killed by a sword after a spell
   hit — 1 point (test in Task 4).
4. A save from M4 (data version 2) — loads at level 1, 0 XP, 0 points (test in Task 1).
5. A spell kill of a player — no kill XP (test in Task 4).

---

### Task 1: Player data version 3

**Files:** modify `data/PlayerData.java`, `data/PlayerDataStore.java`, `data/PlayerDataTest.java`,
`data/PlayerDataTestData.java`.

**Interfaces:** `PlayerData`: `wizardLevel()` (default 1), `wizardXp()`, `dailyCastXp()`,
`dailyCastXpDay()`, `forbiddenPoints()`, `lastForbiddenCheckDay()` (default −1);
`maxMana(baseMax, cap)` unchanged but callers pass the level bonus through a new
`maxMana(baseMax, levelBonus, cap)`. `PlayerDataStore` setters: `setWizard(level, xp, uuid…)`,
`setDailyCastXp(…, day, amount)`, `setForbiddenPoints(…)`, `setLastForbiddenCheckDay(…)`, each
marking dirty. NBT keys exactly as `docs/tech.md` §2.1. `CURRENT_DATA_VERSION = 3`.

- [ ] Unit tests: round trip of every new field; a version-2 tag loads with level 1, XP 0, points 0,
  check day −1; negative points or level < 1 in a tag are clamped.
- [ ] Fail, implement, pass `:common:test`. Commit `Store wizard level and forbidden points`.

### Task 2: Level rules and config

**Files:** create `progression/WizardLevels.java` (record `Row(int xpToNext, int maxManaBonus,
double mistypeDamage)` + codec); modify `config/ServerConfig.java` (fields from Decisions 1–2, remove
`mistypeDamage`, keep a short constructor for tests); tests `WizardLevelsTest`, `ServerConfigTest`.

**Interfaces:** `WizardLevels.add(int level, int xp, int amount, List<Row> table) : Result(level, xp,
levelsGained)`; `Row WizardLevels.row(int level, List<Row> table)` (clamped to the table);
`ServerConfig.wizardLevels()`, `levelCap()` = table size, `xpCast()`, `xpSpellKill()`, `xpLearn()`,
`xpForbiddenWin()`, `xpQuest()`, `xpDiscoverSchool()`, `dailyCastXpCap()`. Validation: table not
empty, `xp_to_next` > 0, bonuses ≥ 0, damage ≥ 0, XP values ≥ 0.

- [ ] Unit tests: default table equals `docs/balance.md` (row 1 = 100/0/1.0, row 4 = 250/2/0.8,
  row 20 bonus 10, damage 0.2); L1 + 99 XP stays L1 with 99; L1 + 100 → L2 with 0, 1 level gained;
  L1 + 1000 → L6 with 0, 5 levels gained (100+150+200+250+300); L19 + 5000 → L20 with 0 (XP stops
  at the cap); config round trip and missing keys → defaults; empty table rejected.
- [ ] Fail, implement, pass. Commit `Add wizard level rules`.

### Task 3: XP service, cast XP, mistype by level, learning API, commands, sync

**Files:** create `progression/WizardXp.java`, `learning/LearningSource.java`,
`learning/Learning.java`, `network/WizardLevelSyncPayload.java`; modify `spell/SpellCaster.java`
(success → `WizardXp.castSucceeded`; mistype damage from the level row), `mana/ManaService.java`
(max includes the level bonus; `refreshMax` on level change), `command/MagicBoomCommand.java`,
`book/BookSync.java` (send level on join), `MagicBoomNetwork`, `ClientNetwork`, `en_us.json`;
GameTests.

**Interfaces:** `WizardXp.grant(ServerPlayer, int amount) : int levelsGained` (saves, refreshes max
mana, syncs, on level-up shows `message.magicboom.level_up` and plays
`entity.player.levelup`); `WizardXp.castSucceeded(ServerPlayer)` (daily cap);
`Learning.learn(ServerPlayer, Spell, LearningSource) : boolean` (new → save, sync learned, XP when
`grantsXp`); `LearningSource.COMMAND`.

- [ ] GameTests: `successfulCastGivesXp`, `failedCastGivesNoXp`, `castXpStopsAtTheDailyCap`
  (99 + 2 casts → 100), `castXpCapResetsNextDay` (set day time +24000), `levelUpRaisesMaxMana`
  (grant 100 → L2, `ManaService.get(player).max()` = 11), `mistypeDamageFollowsLevel`
  (level 5 → 0.6), `learnSourceWithXpGrantsTwenty`, `commandLearnGrantsNoXp`,
  `learnRefusesVariants`, `levelCommandSetsLevel`.
- [ ] Unit test: `PayloadCodecTest` for `WizardLevelSyncPayload`.
- [ ] Fail, implement, pass both loaders. Commit `Grant wizard XP and level up`.

### Task 4: Kill XP and the peaceful penalty

**Files:** create `progression/SpellKills.java` (event wiring), `progression/ForbiddenPoints.java`,
`data/magicboom/tags/entity_type/peaceful.json`; modify `MagicBoom.init`, `spell/SpellCaster.java`
(forbidden spell success → `ForbiddenPoints.add(player, spell.forbiddenPoints())`); GameTests.

**Interfaces:** `ForbiddenPoints.add(ServerPlayer, int)`, `set(ServerPlayer, int)` (never below 0);
`SpellDamage.isSpell(DamageSource) : boolean`.

- [ ] GameTests: `spellKillGivesFiveXp` (zombie at 1 HP, bolt), `swordKillGivesNoXp`,
  `spellKillOfAPlayerGivesNoXp` (own batch, PvP on), `villagerHitTwiceThenKilledCostsTwo`,
  `villagerFirstHitCostsOne`, `swordKillAfterSpellHitCostsOne`, `cowKillCostsNothing`,
  `forbiddenSpellAddsItsPoints` (a test spell JSON with `forbidden: true` loaded through the
  registry in the test).
- [ ] Fail, implement, pass both loaders. Commit `Reward spell kills and punish harming villagers`.

### Task 5: Dawn check and the forbidden command

**Files:** create `progression/ForbiddenTiers.java` (pure); modify `progression/ForbiddenPoints.java`
(server tick + join check), `command/MagicBoomCommand.java`, config (`forbidden_fight_tiers`
thresholds `[1, 3, 5, 8]`); tests `ForbiddenTiersTest`; GameTests.

**Interfaces:** `ForbiddenTiers.tier(int points, List<Integer> thresholds) : int` (0 = none);
`ForbiddenPoints.checkDawn(ServerPlayer, long day)` (once per day; calls `fightHook` when tier > 0).

- [ ] Unit tests: 0→0, 1→1, 2→1, 3→2, 4→2, 5→3, 7→3, 8→4, 100→4; thresholds must ascend.
- [ ] GameTests: `dawnCheckRunsOncePerDay` (hook called once for two checks on one day, again next
  day), `dawnCheckSkipsZeroPoints`, `forbiddenCommandSetsPoints`.
- [ ] Fail, implement, pass. Commit `Check forbidden points at dawn`.

### Task 6: Level HUD

**Files:** create `client/ClientWizardState.java`; modify `client/ManaHud.java`,
`client/HudLayout.java` (+ level label position), `ClientNetwork`, `MagicBoomClient` (reset on quit);
tests `HudLayoutTest`, `ClientWizardStateTest`.

The label `Lv N` (lang `hud.magicboom.level`) sits left of the bar for `LEFT`-side positions and
right otherwise; a 1-px XP line under the bar fills `xp / xpToNext`; both fade with the bar.

- [ ] Unit tests: label position for each `HudPosition` stays on screen; XP fill 0, 0.5, 1, and at
  the cap (xpToNext 0) → full.
- [ ] Fail, implement, pass. Commit `Show the wizard level beside the mana bar`.

### Task 7: Wand failures the player cannot avoid

**Files:** modify `spell/SpellCaster.java` (`castWand`), `docs/known-issues.md`; GameTests.

- [ ] GameTests: `disabledSpellDoesNotWearTheWand` (config with `bolt` disabled through a test
  override of `ServerConfigLoader`), `missingPartDoesNotWearTheWand` (empty `WandParts` for the test,
  restored after).
- [ ] Fail, implement, pass. Commit `Do not wear wands for disabled or missing spells`.

### Task 8: Docs

**Files:** `docs/tech.md` §2.1 (implemented fields, version 3), §5, §6; `docs/balance.md` §2–3
(peaceful penalty, spell kill definition); `docs/design.md` §5, §8, §9; `docs/known-issues.md`;
`AGENTS.md` (local).

- [ ] Full verification: `./gradlew :common:test :fabric:runGametest :neoforge:runGametest`.
  Commit `Document progression`.
- [ ] Fresh whole-branch review, fix findings, then the owner's manual playtest on Fabric.
