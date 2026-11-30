# M2 Verbal Casting Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A player presses `~`, types an incantation, and the server casts one of the five v0.1
spells (`bolt`, `light`, `mend`, `ward`, `blink`) with mana, cooldowns, learning, feedback, and a
mana HUD, on both Fabric and NeoForge, in singleplayer and on a dedicated server.

**Architecture:** Decisions live in small pure classes (`CastCheck`, `ManaTracker`, `PlayerData`)
covered by JUnit; Minecraft-facing code (`SpellCaster`, `ManaService`, effects, client screens) is
thin and covered by GameTests. The client sends only `CastSpellPayload(text)`; the server validates,
casts, and answers with `SpellFeedbackPayload` and `ManaSyncPayload`. All registration, events, and
networking go through the Architectury API in `common/`; loader modules only add entrypoints.

**Tech Stack:** Minecraft 1.21.1, Java 21, Architectury API 13.0.12, Architectury Loom 1.7, Mojang
mappings + Parchment, JUnit 5, vanilla GameTest (Fabric `fabric-gametest-api-v1`, NeoForge
`RegisterGameTestsEvent`).

**Spec:** `docs/design.md` §1–2, §5; `docs/systems.md` §3–4, §8–9; `docs/tech.md` §1.1, §2.1, §3–7;
`docs/balance.md` §1 (rows 1, 8, 9, 11, 16), §2 level table, §6; `docs/world.md` §10;
`docs/roadmap.md` v0.1 and §3–4.

## Global Constraints

- Every comment that exists in a file is kept; outdated comments are reworded, never removed.
- All code, identifiers, comments, docs, commit messages, and lang keys are in English.
- No player-facing string in Java; every one goes through `assets/magicboom/lang/en_us.json`. The
  incantation (`display_name`) is the only exception and is never translated.
- No balance number in Java. Per-spell numbers come from the spell JSON; global numbers from
  `config/magicboom-server.json` (`ServerConfig`). Each value has exactly one source.
- Game logic lives in `common/`; `fabric/` and `neoforge/` only hold entrypoints and run configs.
- Server-authoritative: the client never decides whether a cast succeeds; feedback is always sent,
  including failures (`docs/tech.md` §4).
- Matching is case-insensitive, Latin letters A–Z only (`SpellRegistry.normalizeIncantation`).
- Verbal casting always casts at power `1.0`.
- Mistype damage is the wizard level 1 value, `1.0` HP, until wizard levels land in v0.2.
- Spells reach players only when PvP is enabled on the server (`docs/world.md` §10).
- `magic_light` is placed only into air and removes itself after the spell's `duration_ticks`.
- Placeholder textures are 16×16 PNG, flat fill, 1px darker border, hard pixels
  (`docs/roadmap.md` §3).
- Definition of Done (`docs/roadmap.md` §4): builds on both loaders, GameTests pass, works in
  singleplayer and on a dedicated server, no hardcoded player-facing text, committed.
- Commit message trailer: `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Decisions This Plan Makes (confirm before starting)

1. **Invalid characters** (anything outside A–Z after trimming) are rejected as `INVALID_INPUT`:
   no mana, no damage, feedback only. Only a well-formed unknown word counts as a mistype and hurts.
   The input box filters to letters, so this case only comes from a modified client.
2. **Successful casts show no chat/action-bar text**; the spell's sound, particles, and the mana bar
   are the feedback. Every failure shows an action-bar message.
3. **`magic_light` expiry uses a vanilla scheduled block tick**, which is saved with the chunk, so a
   crash cannot leave a permanent light. This replaces the world `SavedData` list in
   `docs/tech.md` §2.2 for `magic_light`; the doc is updated in Task 12.
4. **HUD default position is `above_hotbar`**, drawn one row above the vanilla experience bar.
5. **Live mana is kept in memory** (`ManaService`) and written to `PlayerData` on quit, on world
   save, and on server stop, never every tick (`docs/tech.md` §2.1 "written on change, not every
   tick"). Learned spells and cooldowns are written immediately, since they change rarely.

## Review Focus

1. **Mana set by command while the player is online** — `/magicboom mana` must change the live
   value, not only the saved file, or the next save overwrites it. Test in Task 9.
2. **Cooldown across relog and dimension change** — the end time is overworld game time, so it
   survives both. Test in Task 1 (persistence) and Task 3 (remaining-time math).
3. **Spell datapack reload while players are online** — a spell removed by `/reload` must make
   `learned_spells` entries harmless (lookup fails → `UNKNOWN`-style feedback, no crash). Test in
   Task 3.
4. **`bolt` fired at another player with PvP off** — no damage, projectile is removed. GameTest in
   Task 8.
5. **`blink` toward a wall at point-blank range** — the cast fails with `NO_TARGET` and costs
   nothing; the player is never placed inside a block. GameTest in Task 7.

---

## File Structure

```
common/src/main/java/com/magicboom/
├── MagicBoom.java                     modify: call the new init methods
├── MagicBoomClient.java               create: client-only init (keys, screens, HUD, renderers)
├── config/ServerConfig.java           modify: disabled_spells, mistype_damage
├── data/PlayerData.java               modify: learned_spells, cooldowns, data_version 2
├── data/PlayerDataStore.java          modify: learn/forget/setCooldown/reset
├── mana/ManaTracker.java              create: pure live mana + sync/save bookkeeping
├── mana/ManaService.java              create: server events → ManaTracker per player
├── spell/SpellCaster.java             create: single entry point for every cast
├── spell/SpellSounds.java             create: sound palette key → vanilla sound id
├── spell/SpellDataLoader.java         modify: reject unknown effect/sound/particle ids
├── spell/cast/CastResult.java         create: outcome enum
├── spell/cast/CastCheck.java          create: pure validation chain
├── spell/effect/SpellEffect.java      create: interface
├── spell/effect/SpellContext.java     create: record (caster, spell, power)
├── spell/effect/SpellEffects.java     create: id → effect map
├── spell/effect/HealEffect.java       create: magicboom:heal
├── spell/effect/WardEffect.java       create: magicboom:ward (+ expiry tracking)
├── spell/effect/TeleportEffect.java   create: magicboom:teleport
├── spell/effect/PlaceLightEffect.java create: magicboom:place_light
├── spell/effect/ProjectileDamageEffect.java create: magicboom:projectile_damage
├── block/ModBlocks.java, block/MagicLightBlock.java
├── entity/ModEntities.java, entity/SpellProjectile.java
├── particle/ModParticles.java         create: arcane, light, heal, shield, teleport
├── network/MagicBoomNetwork.java      create: payload registration
├── network/CastSpellPayload.java, SpellFeedbackPayload.java, ManaSyncPayload.java
├── command/MagicBoomCommand.java      create: /magicboom
├── client/CastKeys.java, CastScreen.java, ClientManaState.java, ManaHud.java,
│   ClientConfig.java, ClientConfigLoader.java, SpellProjectileRenderer.java, CastFeedback.java
└── gametest/MagicBoomGameTests.java   create: GameTests shared by both loaders

common/src/main/resources/
├── assets/magicboom/lang/en_us.json           modify
├── assets/magicboom/blockstates/magic_light.json, models/block/magic_light.json,
│   textures/block/magic_light.png
├── assets/magicboom/particles/{arcane,light,heal,shield,teleport}.json
├── data/magicboom/damage_type/mistype.json
├── data/minecraft/tags/damage_type/bypasses_armor.json   (adds magicboom:mistype, replace=false)
└── data/magicboom/structure/empty.nbt                     GameTest template

fabric/  MagicBoomFabricClient.java, fabric.mod.json (client + fabric-gametest entrypoints),
         build.gradle (gametest run)
neoforge/ MagicBoomNeoForge.java (client init, RegisterGameTestsEvent), build.gradle (gametest run)
```

---

### Task 1: Learned spells and cooldowns in player data

**Files:**
- Modify: `common/src/main/java/com/magicboom/data/PlayerData.java`, `PlayerDataStore.java`
- Test: `common/src/test/java/com/magicboom/data/PlayerDataTest.java`

**Interfaces:**
- Produces (on `PlayerData`):
  - `CURRENT_DATA_VERSION = 2`
  - `boolean hasLearned(ResourceLocation spellId)`, `Set<ResourceLocation> learnedSpells()` (unmodifiable)
  - `long cooldownEnd(ResourceLocation spellId)` — `0` when none
  - package-private `boolean learn(ResourceLocation)`, `boolean forget(ResourceLocation)`,
    `void setCooldownEnd(ResourceLocation, long gameTime)`, `void clearExpiredCooldowns(long now)`
- Produces (on `PlayerDataStore`, each marks dirty):
  `boolean learn(ServerLevel, UUID, ResourceLocation)`, `boolean forget(ServerLevel, UUID, ResourceLocation)`,
  `void setCooldownEnd(ServerLevel, UUID, ResourceLocation, long)`, `void reset(ServerLevel, UUID)`
  (`reset` replaces the entry with `PlayerData.newPlayer(...)`).
- NBT keys: `learned_spells` (ListTag of strings), `cooldowns` (CompoundTag id → long).

- [ ] **Step 1: Write the failing tests**

```java
@Test void learnedSpellsAndCooldownsSurviveSaveAndLoad() {
    PlayerData data = PlayerData.newPlayer(10.0, 45.0);
    data.learn(MagicBoom.id("light"));
    data.setCooldownEnd(MagicBoom.id("bolt"), 1234567L);
    PlayerData restored = PlayerData.load(data.save());
    assertTrue(restored.hasLearned(MagicBoom.id("light")));
    assertFalse(restored.hasLearned(MagicBoom.id("bolt")));
    assertEquals(1234567L, restored.cooldownEnd(MagicBoom.id("bolt")));
    assertEquals(0L, restored.cooldownEnd(MagicBoom.id("light")));
}
@Test void learnReportsWhetherAnythingChanged() {
    PlayerData data = PlayerData.newPlayer(10.0, 45.0);
    assertTrue(data.learn(MagicBoom.id("light")));
    assertFalse(data.learn(MagicBoom.id("light")));
    assertTrue(data.forget(MagicBoom.id("light")));
    assertFalse(data.forget(MagicBoom.id("light")));
}
@Test void expiredCooldownsAreDropped() {
    PlayerData data = PlayerData.newPlayer(10.0, 45.0);
    data.setCooldownEnd(MagicBoom.id("bolt"), 100L);
    data.setCooldownEnd(MagicBoom.id("ward"), 300L);
    data.clearExpiredCooldowns(200L);
    assertEquals(0L, data.cooldownEnd(MagicBoom.id("bolt")));
    assertEquals(300L, data.cooldownEnd(MagicBoom.id("ward")));
}
@Test void version1SaveLoadsWithEmptyListsAndIsUpgraded() {
    CompoundTag v1 = new CompoundTag();
    v1.putDouble("current_mana", 4.0);
    v1.putInt("data_version", 1);
    PlayerData data = PlayerData.load(v1);
    assertEquals(4.0, data.currentMana());
    assertTrue(data.learnedSpells().isEmpty());
    assertEquals(2, data.dataVersion());
}
@Test void malformedSpellIdsInSaveAreSkipped() { /* learned_spells contains "Not A Id!" and "magicboom:light"; only light is loaded */ }
```

- [ ] **Step 2: Run** `./gradlew :common:test --tests com.magicboom.data.PlayerDataTest` — expect compile failure.
- [ ] **Step 3: Implement** the interfaces above. `load` parses ids with `ResourceLocation.tryParse`
  and skips `null`; any loaded `data_version` below 2 is set to 2 (nothing to migrate besides
  defaults). `save` writes exactly what is stored; `SpellCaster` calls `clearExpiredCooldowns`
  before it sets a new cooldown, so the map stays small.
- [ ] **Step 4: Run the tests** — expect PASS (all `PlayerDataTest`).
- [ ] **Step 5: Commit** `Add learned spells and cooldowns to player data`.

---

### Task 2: Server config keys for disabled spells and mistype damage

**Files:**
- Modify: `common/src/main/java/com/magicboom/config/ServerConfig.java`
- Test: `common/src/test/java/com/magicboom/config/ServerConfigTest.java`

**Interfaces:**
- Produces: record components appended in this order:
  `List<ResourceLocation> disabledSpells` (key `disabled_spells`, default `List.of()`),
  `double mistypeDamage` (key `mistype_damage`, default `1.0`, must not be negative).
  `boolean isDisabled(ResourceLocation spellId)`.
  `DEFAULTS = new ServerConfig(10.0, 1.0, 0.2, 45.0, List.of(), 1.0)`.

- [ ] **Step 1: Write the failing tests** — extend `everyFieldIsWrittenSoTheFileIsSelfDocumenting`
  with `disabled_spells` and `mistype_damage`; add:

```java
@Test void disabledSpellsAreRead() {
    JsonElement json = JsonParser.parseString("{\"disabled_spells\": [\"magicboom:blink\"]}");
    ServerConfig config = ServerConfig.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow();
    assertTrue(config.isDisabled(MagicBoom.id("blink")));
    assertFalse(config.isDisabled(MagicBoom.id("bolt")));
}
@Test void negativeMistypeDamageIsRejected() {
    assertThrows(IllegalArgumentException.class,
            () -> new ServerConfig(10.0, 1.0, 0.2, 45.0, List.of(), -1.0));
}
```
  Update every existing `new ServerConfig(...)` call in the tests to the six-argument form.
- [ ] **Step 2: Run** `./gradlew :common:test --tests com.magicboom.config.ServerConfigTest` — expect compile failure.
- [ ] **Step 3: Implement.** `disabledSpells` is copied with `List.copyOf`. Use the same
  `orElse(ServerConfig::logInvalidField, default)` pattern as the existing keys. Update the class
  Javadoc and `docs/tech.md` §5 server list with both keys.
- [ ] **Step 4: Run the tests** — expect PASS.
- [ ] **Step 5: Commit** `Add disabled spells and mistype damage to the server config`.

---

### Task 3: Pure cast validation

**Files:**
- Create: `common/src/main/java/com/magicboom/spell/cast/CastResult.java`, `CastCheck.java`
- Test: `common/src/test/java/com/magicboom/spell/cast/CastCheckTest.java`

**Interfaces:**
- Produces:
  - `enum CastResult { SUCCESS, INVALID_INPUT, MISTYPE, DISABLED, NOT_LEARNED, ON_COOLDOWN, NO_MANA, NO_TARGET }`
    implementing `StringRepresentable` (serialized lowercase); lang key
    `"message.magicboom.cast." + getSerializedName()`.
  - `record CastCheck.Outcome(CastResult result, Optional<Spell> spell, int cooldownSeconds)`
  - `static CastCheck.Outcome CastCheck.verbal(String typed, SpellRegistry registry, PlayerData data, ManaPool mana, ServerConfig config, long now)`
  - `static int CastCheck.secondsRemaining(long cooldownEnd, long now)` — ceiling of ticks / 20, `0` when expired.
- Order (first failing check wins): normalize → `INVALID_INPUT`; lookup → `MISTYPE`;
  `config.isDisabled` → `DISABLED`; `!castableFrom(VERBAL)` → `MISTYPE`; `!hasLearned` →
  `NOT_LEARNED`; `cooldownEnd > now` → `ON_COOLDOWN`; `!mana.canSpend(manaCost)` → `NO_MANA`;
  otherwise `SUCCESS`. `NO_TARGET` is never returned here; `SpellCaster` uses it when an effect
  finds nothing.

- [ ] **Step 1: Write the failing tests** (build spells with `SpellTestData`; build player data
  with `PlayerData.load(tag)` from a `CompoundTag` holding `learned_spells` and `cooldowns`, since the
  mutators are package-private):

```java
@Test void lettersOnlyOtherwiseInvalid()      // "Lux!" → INVALID_INPUT, "" → INVALID_INPUT
@Test void unknownWordIsAMistype()           // "Nox" → MISTYPE
@Test void disabledBeatsNotLearned()         // light disabled + not learned → DISABLED
@Test void notLearned()                      // "lux" not learned → NOT_LEARNED, spell present in outcome
@Test void onCooldownReportsSecondsRoundedUp() // end=1000, now=979 → ON_COOLDOWN, cooldownSeconds 2
@Test void cooldownEndingThisTickIsReady()   // end=1000, now=1000 → SUCCESS
@Test void notEnoughMana()                   // pool 0.5/10, cost 1 → NO_MANA
@Test void success()                         // "  LUX " learned, mana full → SUCCESS
@Test void learnedSpellRemovedByReloadIsAMistype() // learned magicboom:gone, registry lacks it, typed "Abiit" → MISTYPE
@Test void secondsRemaining()                // (1000,1000)→0, (1000,999)→1, (1000,980)→1, (1000,979)→2
```
- [ ] **Step 2: Run** `./gradlew :common:test --tests com.magicboom.spell.cast.CastCheckTest` — expect compile failure.
- [ ] **Step 3: Implement** `CastResult` and `CastCheck`.
- [ ] **Step 4: Run the tests** — expect PASS.
- [ ] **Step 5: Commit** `Add the verbal cast validation chain`.

---

### Task 4: Live mana tracking

**Files:**
- Create: `common/src/main/java/com/magicboom/mana/ManaTracker.java`, `ManaService.java`
- Modify: `common/src/main/java/com/magicboom/MagicBoom.java`
- Test: `common/src/test/java/com/magicboom/mana/ManaTrackerTest.java`

**Interfaces:**
- Produces `ManaTracker` (pure, one per online player):
  `ManaTracker(ManaPool start)`, `ManaPool pool()`, `void tick(ManaRegen regen)`,
  `void set(ManaPool pool)`, `boolean spend(double cost)` (false and unchanged when unaffordable),
  `boolean needsSync(long tick)`, `void markSynced(long tick)`, `boolean needsSave()`, `void markSaved()`.
  Sync rule: needed when `max` changed, or `|current − lastSent| ≥ 0.1`, but at most once per
  `SYNC_INTERVAL_TICKS = 5`; a spend or `set` forces the next `needsSync` true regardless of interval.
- Produces `ManaService` (server, static):
  `void init()` (registers events), `ManaPool get(ServerPlayer)`, `boolean spend(ServerPlayer, double)`,
  `void set(ServerPlayer, double current)`, `void refreshMax(ServerPlayer)`.
  Events: `PlayerEvent.PLAYER_JOIN` → load from `PlayerDataStore` with
  `max = data.maxMana(config.baseMaxMana(), config.maxManaCap())`, send sync;
  `TickEvent.SERVER_POST` → for each online player: sleep restore
  (`player.isSleepingLongEnough()` → full), `tick(config.manaRegen())`, send `ManaSyncPayload` when
  `needsSync`; `PlayerEvent.PLAYER_QUIT` → save + forget tracker;
  `LifecycleEvent.SERVER_LEVEL_SAVE` (overworld only) and `LifecycleEvent.SERVER_STOPPING` → save all.
  Sending is a no-op until Task 5 adds the payload; keep a `sync(ServerPlayer)` method for it.

- [ ] **Step 1: Write the failing tests**

```java
@Test void regeneratesOneManaPerSecond()        // empty(10), 20 ticks of ManaRegen(1.0, 0.2) → current 1.0 (±1e-9)
@Test void spendFailsWithoutChangingThePool()   // 0.5/10 spend(1) → false, current 0.5
@Test void spendForcesASync()                   // markSynced(0); spend(1) → needsSync(1) true
@Test void smallDriftDoesNotSync()              // markSynced(0); one tick regen (0.05) → needsSync(5) false
@Test void driftSyncsAtMostEveryFiveTicks()     // after 2 ticks (0.1) → needsSync(2) false, needsSync(5) true
@Test void maxChangeSyncs()                     // set(pool.withMax(12)) → needsSync true
@Test void anyChangeNeedsSave()                 // full pool: needsSave false; spend → true; markSaved → false
```
- [ ] **Step 2: Run** `./gradlew :common:test --tests com.magicboom.mana.ManaTrackerTest` — expect compile failure.
- [ ] **Step 3: Implement `ManaTracker`**, then `ManaService`, and call `ManaService.init()` from
  `MagicBoom.init()`.
- [ ] **Step 4: Run the tests** — expect PASS; then `./gradlew build` and start
  `./gradlew :fabric:runServer`: log shows `Loaded 5 spells.` and `Done`, no exceptions.
- [ ] **Step 5: Commit** `Track live mana on the server`.

---

### Task 5: Networking and client entrypoints

**Files:**
- Create: `common/src/main/java/com/magicboom/network/{MagicBoomNetwork,CastSpellPayload,SpellFeedbackPayload,ManaSyncPayload}.java`,
  `common/src/main/java/com/magicboom/MagicBoomClient.java`,
  `fabric/src/main/java/com/magicboom/fabric/MagicBoomFabricClient.java`
- Modify: `fabric/src/main/resources/fabric.mod.json` (`"client"` entrypoint),
  `neoforge/src/main/java/com/magicboom/neoforge/MagicBoomNeoForge.java`
  (`if (FMLEnvironment.dist == Dist.CLIENT) MagicBoomClient.init();`), `ManaService.sync`
- Test: `common/src/test/java/com/magicboom/network/PayloadCodecTest.java`

**Interfaces:**
- Produces:
  - `record CastSpellPayload(String text)` — `TYPE = new Type<>(MagicBoom.id("cast_spell"))`,
    `STREAM_CODEC` uses `ByteBufCodecs.stringUtf8(MAX_LENGTH)` with `MAX_LENGTH = 32`.
  - `record SpellFeedbackPayload(CastResult result, String spellName, int cooldownSeconds)` — id `spell_feedback`.
    `spellName` is the incantation (or the typed text for `MISTYPE`/`INVALID_INPUT`, trimmed to 32).
  - `record ManaSyncPayload(double current, double max)` — id `mana_sync`.
  - Each `STREAM_CODEC` is a `StreamCodec<ByteBuf, T>` (accepted as `? super RegistryFriendlyByteBuf`).
  - `MagicBoomNetwork.init()` (common): C2S receiver for `CastSpellPayload` →
    `context.queue(() -> SpellCaster.castVerbal((ServerPlayer) context.getPlayer(), payload.text()))`
    (add `SpellCaster.castVerbal` as a stub returning `CastResult.MISTYPE` until Task 6); on a dedicated server
    (`Platform.getEnvironment() == Env.SERVER`) `NetworkManager.registerS2CPayloadType` for the two S2C types.
  - `MagicBoomNetwork.initClient()` (client): S2C receivers →
    `ClientManaState.update(current, max)` and `CastFeedback.show(payload)` (stubs until Tasks 10–11).
  - `MagicBoomClient.init()` calls `MagicBoomNetwork.initClient()`.

- [ ] **Step 1: Write the failing test** — encode then decode each payload through
  `Unpooled.buffer()` and assert equality; a 33-letter `CastSpellPayload` throws on encode.
- [ ] **Step 2: Run** `./gradlew :common:test --tests com.magicboom.network.PayloadCodecTest` — expect compile failure.
- [ ] **Step 3: Implement** payloads, registration, both client entrypoints; make `ManaService.sync`
  send `ManaSyncPayload`.
- [ ] **Step 4: Verify** tests PASS; `./gradlew build`; `:fabric:runServer` and `:neoforge:runServer`
  start cleanly; `:fabric:runClient` reaches the title screen and joins a singleplayer world
  without a networking error in the log.
- [ ] **Step 5: Commit** `Add cast, feedback, and mana sync payloads`.

---

### Task 6: GameTest setup and the cast pipeline with `mend`

**Files:**
- Create: `common/src/main/java/com/magicboom/gametest/MagicBoomGameTests.java`,
  `common/src/main/resources/data/magicboom/structure/empty.nbt` (3×3×3 air template),
  `spell/SpellCaster.java` (replace the stub), `spell/SpellSounds.java`,
  `spell/effect/{SpellEffect,SpellContext,SpellEffects,HealEffect}.java`,
  `particle/ModParticles.java`, `assets/magicboom/particles/*.json`,
  `data/magicboom/damage_type/mistype.json`, `data/minecraft/tags/damage_type/bypasses_armor.json`
- Modify: `spell/SpellDataLoader.java`, `fabric.mod.json` (`"fabric-gametest"` entrypoint),
  `fabric/build.gradle`, `neoforge/build.gradle`, `MagicBoomNeoForge.java`, `MagicBoomClient.java`,
  `en_us.json`
- Test: `common/src/test/java/com/magicboom/spell/SpellSoundsTest.java`, GameTests

**Interfaces:**
- Produces:
  - `interface SpellEffect { boolean apply(SpellContext context); }` — `false` means "found nothing",
    which `SpellCaster` turns into `NO_TARGET` with no cost.
  - `record SpellContext(ServerPlayer caster, Spell spell, double power)`; `double scaled(double base)` = `base * power`.
  - `SpellEffects.get(ResourceLocation) : Optional<SpellEffect>`; `SpellEffects.ids() : Set<ResourceLocation>`.
    Registered here: `magicboom:heal`. Later tasks add `ward`, `teleport`, `place_light`, `projectile_damage`.
  - `SpellSounds.resolve(String key) : Optional<ResourceLocation>` — exactly the 14 keys and vanilla ids
    of `docs/systems.md` §4; `SpellSounds.FAIL = "fail"`.
  - `ModParticles.init()`; particle ids `arcane, light, heal, shield, teleport` as
    `SimpleParticleType` (always-visible `false`); client providers use `SpellParticle.Provider::new`
    via `ParticleProviderRegistry.register`. Particle JSONs reuse vanilla sprites
    (`minecraft:effect_0` … `effect_7` — check `assets/minecraft/particles/effect.json` for the list).
  - `CastResult SpellCaster.castVerbal(ServerPlayer player, String typed)` — returns the final
    result so GameTests can assert it; ignores spectators and dead players (returns `INVALID_INPUT`,
    sends nothing); runs `CastCheck.verbal`; on `MISTYPE` hurts the player for
    `config.mistypeDamage()` with damage type `magicboom:mistype`; on `SUCCESS` calls the effect —
    if it returns `false`, result becomes `NO_TARGET`; otherwise spend mana via `ManaService.spend`,
    set cooldown end `overworld.getGameTime() + cooldownTicks` via `PlayerDataStore`, play the spell
    sound at the caster for everyone, spawn `particle` around the caster; always sends
    `SpellFeedbackPayload`.
  - `SpellDataLoader` additionally skips (with one error line each) a spell whose `effect` is not in
    `SpellEffects.ids()`, whose `sound` does not resolve, or whose `particle` is not a registered
    `SimpleParticleType`. Until Tasks 7–8 land, spells with missing effects are skipped — expected.
  - GameTests: `@GameTest(template = "magicboom:empty")` methods in `MagicBoomGameTests`; Fabric lists
    the class under the `fabric-gametest` entrypoint; NeoForge registers it in `RegisterGameTestsEvent`.
    Each loader gets a `gametest` Loom run that starts a headless GameTest server and exits non-zero
    on failure (Fabric: `-Dfabric-api.gametest`; NeoForge: `neoforge.enabledGameTestNamespaces=magicboom`
    with the NeoForge GameTest server mode). Document the two commands in `README.md`.
  - Lang: `death.attack.magicboom.mistype`, `death.attack.magicboom.mistype.player`, and
    `message.magicboom.cast.<result>` for every non-success result.

- [ ] **Step 1: Write the failing unit test** `SpellSoundsTest`: all 14 palette keys resolve to the
  documented ids (e.g. `"heal_cast"` → `minecraft:block.beacon.activate`), `"nope"` is empty, and
  every bundled spell's `sound` resolves.
- [ ] **Step 2: Write the failing GameTests** (mock player from `helper.makeMockServerPlayerInLevel()`,
  spell learned through `PlayerDataStore.learn`):
  - `mendHealsALearnedCaster` — health 10 → cast `"Emenda"` → health 14, mana 10 → 5, cooldown set.
  - `mistypeHurtsAndCostsNothing` — `"Emendo"` → health −1.0, mana unchanged.
  - `notLearnedCostsNothing` — unlearned `"Emenda"` → health and mana unchanged.
  - `cooldownBlocksSecondCast` — two casts in the same tick → second leaves mana at 5.
- [ ] **Step 3: Run** `./gradlew :common:test` (expect SpellSoundsTest compile failure) and the Fabric
  gametest run (expect the four GameTests to fail or not compile).
- [ ] **Step 4: Implement** everything listed in Interfaces.
- [ ] **Step 5: Verify** `./gradlew build` PASS, both gametest runs PASS with 4 tests each,
  `:fabric:runServer` log shows `Loaded 1 spells.` plus four "Skipping spell file" errors naming the
  missing effects (removed by Task 8).
- [ ] **Step 6: Commit** `Add the spell caster, GameTests, and the mend effect`.

---

### Task 7: `ward` and `blink`

**Files:**
- Create: `spell/effect/WardEffect.java`, `spell/effect/TeleportEffect.java`
- Modify: `spell/effect/SpellEffects.java`, `gametest/MagicBoomGameTests.java`

**Interfaces:**
- Consumes: `SpellEffect`, `SpellContext`, `SpellEffects` (Task 6).
- `WardEffect` (`magicboom:ward`): adds a **transient** `Attributes.MAX_ABSORPTION` modifier
  `magicboom:ward` of `+absorb`, raises `absorptionAmount` by `absorb`, and records the expiry
  (`gameTime + durationTicks`) in an in-memory map; a `TickEvent.SERVER_POST` handler removes the
  modifier when expired (vanilla then clamps leftover absorption). Recasting refreshes, never stacks.
  Always returns `true`.
- `TeleportEffect` (`magicboom:teleport`): walks the look vector from the eye in 0.25-block steps up
  to `range`, stopping before the first block hit; takes the farthest step whose standing box
  (`player.getBoundingBox()` moved to that foot position) is collision-free per
  `level.noCollision`. Returns `false` if that point is under 1 block from the start. Teleports with
  `teleportTo`, resets fall distance, plays the spell sound at the origin and destination.

- [ ] **Step 1: Write the failing GameTests**
  - `wardAbsorbsThenExpires` — cast `"Custodia"` → absorption 10; after `durationTicks` (80) +1 ticks → 0.
  - `wardRecastDoesNotStack` — two casts with the cooldown cleared between → absorption 10.
  - `blinkMovesForward` — open floor, facing +X → x increases by 7.5–8.0, y unchanged.
  - `blinkStopsBeforeAWall` — wall 4 blocks ahead → x increase < 4, player box not inside a block.
  - `blinkIntoAdjacentWallFails` — wall directly ahead → position unchanged, mana unchanged,
    `castVerbal` returns `NO_TARGET`.
- [ ] **Step 2: Run** the Fabric gametest run — expect the five to fail.
- [ ] **Step 3: Implement** both effects and register them.
- [ ] **Step 4: Run** both loaders' gametest runs — expect all PASS.
- [ ] **Step 5: Commit** `Add the ward and blink effects`.

---

### Task 8: `light` and `bolt`

**Files:**
- Create: `block/ModBlocks.java`, `block/MagicLightBlock.java`, `entity/ModEntities.java`,
  `entity/SpellProjectile.java`, `client/SpellProjectileRenderer.java`,
  `spell/effect/PlaceLightEffect.java`, `spell/effect/ProjectileDamageEffect.java`,
  `assets/magicboom/blockstates/magic_light.json`, `models/block/magic_light.json`,
  `textures/block/magic_light.png`
- Modify: `SpellEffects.java`, `MagicBoom.java`, `MagicBoomClient.java`, `en_us.json`
  (`block.magicboom.magic_light`, `entity.magicboom.spell_projectile`), GameTests

**Interfaces:**
- `ModBlocks.MAGIC_LIGHT : RegistrySupplier<Block>` via `DeferredRegister.create(MOD_ID, Registries.BLOCK)`.
  `MagicLightBlock`: light level 15, no collision, `RenderShape.INVISIBLE`, `replaceable`, no loot,
  drops nothing, client `animateTick` spawns one `magicboom:light` particle; `tick(...)` removes itself.
  The placer calls `level.scheduleTick(pos, block, durationTicks)`. No block item.
- `PlaceLightEffect` (`magicboom:place_light`): block raycast from the eye (`ClipContext`, `range`);
  target = hit block pos offset by the hit face. Returns `false` on a miss, when the target is not
  air, or when `!level.mayInteract(player, target)`.
- `ModEntities.SPELL_PROJECTILE : RegistrySupplier<EntityType<SpellProjectile>>`, size 0.25×0.25,
  `MobCategory.MISC`, `clientTrackingRange(4)`, `updateInterval(10)`.
  `SpellProjectile extends Projectile`: fields `damage`, `range`, `gravity`, start position;
  synched `PARTICLE` (String id) drives a client particle trail. Discards after travelling `range`
  blocks, on block hit, or after hitting an entity. Never hits its owner. A `Player` target takes
  no damage unless `server.isPvpAllowed()`. Damage source `damageSources().indirectMagic(this, owner)`.
  Renderer draws nothing (trail only).
- `ProjectileDamageEffect` (`magicboom:projectile_damage`): spawns the projectile at the eye with
  `projectile.speed`, `projectile.gravity`, `scaled(damage)`, `range`; always returns `true`.

- [ ] **Step 1: Write the failing GameTests**
  - `lightPlacesAndExpires` — use a spell copy with `duration_ticks` 20 built from the bundled JSON
    (adjust the `JsonObject` before parsing); cast at a floor 3 blocks ahead → `magic_light` above
    it; after 21 ticks → air.
  - `lightMissFails` — aiming at nothing in range → `NO_TARGET`, no mana spent.
  - `lightNeedsAir` — target space holds a torch → `NO_TARGET`, torch kept.
  - `boltDamagesAMob` — zombie 5 blocks ahead → loses 4 HP within 20 ticks.
  - `boltIgnoresPlayersWithoutPvp` — PvP off, second mock player ahead → health unchanged, projectile gone.
  - `boltExpiresAtRange` — nothing ahead → no `SpellProjectile` left after `range / speed + 5` ticks.
- [ ] **Step 2: Run** the Fabric gametest run — expect failures.
- [ ] **Step 3: Implement**; draw the placeholder texture (16×16, Lumen `#F5F5F5` fill, 1px darker
  border, center rune) with a throwaway script outside the repo.
- [ ] **Step 4: Verify** both gametest runs PASS; `:fabric:runServer` logs `Loaded 5 spells.` with no
  "Skipping" lines.
- [ ] **Step 5: Commit** `Add the light and bolt effects`.

---

### Task 9: `/magicboom` commands

**Files:**
- Create: `common/src/main/java/com/magicboom/command/MagicBoomCommand.java`
- Modify: `MagicBoom.java` (`CommandRegistrationEvent.EVENT`), `en_us.json`, GameTests

**Interfaces:**
- Permission level 2 for the whole tree. Sub-commands from `docs/tech.md` §6 that have a system in v0.1:
  - `learn <players> (<spell>|all)` / `forget <players> (<spell>|all)` — `<spell>` is a
    `ResourceLocationArgument` with suggestions from `SpellRegistry.INSTANCE.all()`; an unknown id
    fails with a translated error.
  - `mana <players> set <amount>` — `DoubleArgumentType.doubleArg(0)`; goes through `ManaService.set`.
  - `reset <players>` — `PlayerDataStore.reset` then `ManaService` reload of that player.
  - `reload` — `ServerConfigLoader.load()`, then the same datapack reload as vanilla `/reload`
    (`server.reloadResources(server.getPackRepository().getSelectedIds())`), then `ManaService.refreshMax` for everyone.
  - `level`, `forbidden`, `quest` are left out until their systems exist (v0.2+).
- Lang keys: `commands.magicboom.<sub>.success` (+ `.failed` where relevant), using `%s` arguments.

- [ ] **Step 1: Write the failing GameTests** (run commands with
  `server.getCommands().performPrefixedCommand(source, ...)` from a level-2 source):
  - `learnAllThenCast` — `learn @p all` then cast `"Lux"` succeeds.
  - `manaSetChangesLiveValue` — online player, `mana <p> set 3` → `ManaService.get(p).current()` is 3
    and stays 3 after a forced world save and reload of the tracker.
  - `forgetBlocksCasting` — after `forget`, `castVerbal(p, "Emenda")` returns `NOT_LEARNED`.
  - `resetRestoresFullMana` — spend, `reset` → mana 10, no learned spells.
- [ ] **Step 2: Run** the Fabric gametest run — expect failures.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Verify** both gametest runs PASS.
- [ ] **Step 5: Commit** `Add the magicboom admin commands`.

---

### Task 10: Cast key, input screen, and feedback

**Files:**
- Create: `client/CastKeys.java`, `client/CastScreen.java`, `client/CastFeedback.java`
- Modify: `MagicBoomClient.java`, `en_us.json`

**Interfaces:**
- `CastKeys.CAST = new KeyMapping("key.magicboom.cast", GLFW.GLFW_KEY_GRAVE_ACCENT, "key.categories.magicboom")`
  registered with `KeyMappingRegistry.register`; `ClientTickEvent.CLIENT_POST` opens `CastScreen`
  while `consumeClick()` and no screen is open.
- `CastScreen extends Screen`: `isPauseScreen()` returns `false`; one `EditBox`, max length
  `CastSpellPayload.MAX_LENGTH`, filter accepts only `[A-Za-z]*` (so the `` ` `` that opened it is
  dropped); Enter sends `CastSpellPayload` when non-empty and closes; Esc closes. Title key
  `screen.magicboom.cast`, hint `screen.magicboom.cast.hint`.
- `CastFeedback.show(SpellFeedbackPayload)`: `SUCCESS` → `ClientManaState.markSpent()` only; every
  other result → `Minecraft.getInstance().gui.setOverlayMessage(Component.translatable(key, spellName, cooldownSeconds), false)`
  and plays the `fail` palette sound locally — except `MISTYPE`, whose hurt sound already plays.

- [ ] **Step 1: Manual check plan written into the task log** (client UI has no GameTest):
  open with `~` while walking — movement continues (no pause); typed digits/spaces do not appear;
  Esc closes; empty Enter sends nothing; `"lux"` without learning shows the not-learned message;
  after `/magicboom learn @s all` it casts; second cast shows the cooldown seconds.
- [ ] **Step 2: Implement.**
- [ ] **Step 3: Run the manual checks** on `:fabric:runClient` and `:neoforge:runClient`; record results.
- [ ] **Step 4: Commit** `Add the cast key, input screen, and feedback`.

---

### Task 11: Client config and mana HUD

**Files:**
- Create: `client/ClientConfig.java`, `client/ClientConfigLoader.java`, `client/ClientManaState.java`,
  `client/ManaHud.java`
- Modify: `MagicBoomClient.java`
- Test: `common/src/test/java/com/magicboom/client/ClientConfigTest.java`, `ClientManaStateTest.java`

**Interfaces:**
- `record ClientConfig(HudPosition hudPosition)`; `enum HudPosition { TOP_LEFT, TOP_CENTER, BOTTOM_LEFT, BOTTOM_CENTER, ABOVE_HOTBAR }`
  serialized lowercase; default `ABOVE_HOTBAR`; file `config/magicboom-client.json`, same
  write-defaults/log-invalid behaviour as `ServerConfigLoader`. (Particle density and sound volume
  from `docs/tech.md` §5 wait until something uses them.)
- `ClientManaState` (pure, static state with a `reset()` for tests):
  `update(double current, double max)`, `markSpent()` (records `Util.getMillis()`-style time passed in),
  `float alpha(long nowMillis)` — `1` for 3000 ms after the last spend, then linear fade to `0`
  over 500 ms; `double fill()` = `min(current, max) / max` (0 when max is 0);
  `double overchargeFill()` = `max(0, current − max) / max`.
- `ManaHud`: `ClientGuiEvent.RENDER_HUD`; draws nothing when `alpha == 0`; 182×5 bar like the
  experience bar, blue fill, overcharge as a lighter segment past the end of the bar; position from
  `ClientConfig`.

- [ ] **Step 1: Write the failing tests** — config defaults/round trip/unknown position falls back;
  alpha at 0, 2999, 3250, 3500, 4000 ms after a spend = 1, 1, 0.5, 0, 0; fill and overcharge fill
  for (5,10), (12,10), (0,0).
- [ ] **Step 2: Run** `./gradlew :common:test` — expect compile failure.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Verify** tests PASS; in `:fabric:runClient` the bar appears on a cast, fades 3 s later,
  and respects each `hud_position` value.
- [ ] **Step 5: Commit** `Add the client config and mana HUD`.

---

### Task 12: Docs and milestone close

**Files:**
- Modify: `docs/tech.md` (§2.1 implemented fields, §2.2 `magic_light` via scheduled ticks, §3.2
  package tree: `client/`, `particle/`, `gametest/`, `spell/cast/`; §5 new keys; §6 commands
  available in v0.1), `docs/design.md` §1 (new players start with full mana; overcharge is kept
  when the maximum changes), `docs/roadmap.md` (M2 done), `README.md` (status, gametest commands),
  `AGENTS.md` (local only: status, single `## Status` heading, commit list, "Where to start M3").

- [ ] **Step 1: Run the full Definition of Done:** `./gradlew build`, both gametest runs, then
  manual checks: singleplayer on each loader; dedicated server + client on each loader (cast all
  five spells, relog and confirm learned spells and a running cooldown persist).
- [ ] **Step 2: Update the docs** listed above.
- [ ] **Step 3: Commit** `Close milestone M2`.
