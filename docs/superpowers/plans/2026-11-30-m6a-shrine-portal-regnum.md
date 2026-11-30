# M6a Shrine, Keeper, Portal, and Regnum Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The story loop from the overworld to the Regnum: a rare black shrine generates with the
Keeper at its altar; his dialogue teaches `Lux`, takes the portal materials, and builds the portal;
`Lux` cast into the frame opens it; the portal leads to the Regnum hub, and the hub's return gate
leads back.

**Architecture:** Player data grows to version 4 (Keeper fields, last portal). A world `SavedData`
(`world/ShrineRegistry`) remembers every shrine the server has seen. Pure classes hold the rules and
are unit tested: `world/ShrineLayout` (template offsets), `world/PortalFrame` (frame detection),
`npc/KeeperDialogue` (stage machine). The shrine is a custom `Structure` type that places one `.nbt`
template and handles its data markers (Keeper spawn, portal spot). The Regnum is a datapack
dimension; in M6a it is void with one hub island, placed from a template the first time anyone
arrives. Floating islands and the eight wand trees are **M6b**.

**Tech Stack:** Minecraft 1.21.1, Architectury (Fabric + NeoForge), Java 21, JUnit 5, GameTest,
Python 3 (template generator, no third-party packages).

**Spec:** `docs/world.md` §1–4, §12–13; `docs/dialogue.md` §1; `docs/systems.md` §6;
`docs/tech.md` §2.1–2.2, §4; `docs/registry.md` §2–4; `docs/balance.md` §5 (shrine bonus).

## Global Constraints

Everything in the earlier plans' Global Constraints still holds (comments never deleted, English
artifacts, numbers from data or config, payloads through `MagicBoomNetwork.sendToPlayer`, both
loaders' GameTests pass, never mutate shared state in a GameTest). Plus:

- Shrine: overworld only, very rare (about one per 2000×2000 blocks), on flat ground, away from
  villages. 9×9 footprint, 6 tall, palette and layout from `docs/world.md` §2.
- Keeper dialogue stages and lines exactly as `docs/dialogue.md` §1; all text in `en_us.json`.
- Portal materials: 14 polished blackstone, 4 crying obsidian, 1 amethyst shard.
- Portal frame: 5 wide × 6 tall, 3×4 interior, polished blackstone with crying obsidian corners.
- Accepting gives `Lux` (learning source `KEEPER`, grants learning XP) and +1 max mana once per
  player (`shrine_bonus_claimed`).
- Only players who joined the Keeper pass through a portal; every shrine portal arrives at the hub;
  the return gate sends a player back to the shrine portal they last entered.

## Decisions (implementer calls, stated to the owner)

1. **Scope split (owner, 2026-11-30):** M6a = shrine, Keeper, portal, void Regnum with the hub.
   M6b = floating-island generator and the eight wand trees.
2. **Templates are generated, not hand-built:** `tools/structures.py` writes `black_shrine.nbt` and
   `regnum_hub.nbt` (gzip NBT, written by a small built-in writer). They can be opened and edited
   later in a dev world with structure blocks; the generator stays the source until then.
3. **The shrine is a custom structure type** (`magicboom:black_shrine`), not a jigsaw: it checks
   flatness (the 9×9 footprint's corner and center heights differ by at most 2, no water), picks a
   random rotation, and handles the template's data markers. Placement: `structure_set` with
   `random_spread` spacing 125 chunks, separation 50, and an exclusion zone of 10 chunks around
   villages. Biomes: tag `magicboom:has_structure/black_shrine` (overworld land biomes, no oceans,
   rivers, or caves).
4. **The portal spot is part of the shrine:** the template has a `portal` data marker 3 blocks in
   front of the shrine's open side; the Keeper builds the frame there, facing the altar. It
   overwrites what stands in the frame's 5×6 area except unbreakable blocks and block entities
   (refused with a line from the Keeper).
5. **Only shrine portals open.** `Lux` opens a frame only when it is a registered shrine's portal;
   a player-built frame stays inert (one portal per shrine, the story cannot be skipped).
6. **The Keeper** is an invulnerable, persistent, non-pushable `PathfinderMob` that only looks at
   nearby players. He keeps his shrine id in his own NBT. Placeholder look: the villager model with
   a flat dark texture.
7. **The shrine registry** is overworld `SavedData`: shrine id (the template origin) → origin,
   bounding box, Keeper position, portal origin and axis, `collapsed`, `portal_built`,
   `portal_open`. The Keeper registers his shrine on his first server tick (structure placement runs
   on worldgen threads and must not touch `SavedData`).
8. **Refusing** adds the shrine to the player's `refused_shrines`. Without a portal, the shrine
   collapses for everyone: its blocks are removed with break particles and no drops, the chest is
   kept as a dropped item stack of its contents, and the Keeper vanishes. With a portal it stays,
   and the Keeper answers that player with nothing but a silent head shake (no screen).
9. **The Keeper builds instantly** with particles and the `block.respawn_anchor.charge` sound; a
   progressive build adds restart edge cases for little gain.
10. **Regnum dimension** (`data/magicboom/dimension/regnum.json`): a flat generator with no layers
    (void) and one biome `magicboom:regnum` (no precipitation, violet fog and sky colors, no mob
    spawns). Dimension type `magicboom:regnum`: fixed time 13000 (dusk), skylight, no ceiling, bed
    and respawn anchor do not work. The true dark violet sky needs client sky effects; M6a uses the
    vanilla overworld effects with the biome's violet colors (known issue).
11. **Hub** at fixed coordinates (center 0, 100, 0): a round plaza of radius 12 with six short path
    stubs (one per school, colored by the school palette), the return gate, and an arrival marker.
    Placed by `RegnumHub.ensurePlaced` before the first teleport, remembered in Regnum `SavedData`.
12. **Travel:** standing in a `regnum_portal` block for 1 second (players only; other entities do
    not pass) sends a joined player to the hub arrival point and stores `last_portal`. A player who
    has not joined gets an action-bar line and a small push back. The return gate sends a player to
    one block in front of `last_portal`; without one, to the overworld spawn. (As built: the
    vanilla portal cooldown applies; the exit beside the portal already stops bouncing.)
13. **Player data version 4:** `joined_keeper`, `keeper_stage`, `refused_shrines`, `last_portal`,
    `shrine_bonus_claimed` (names from `docs/tech.md` §2.1). Version 3 saves load with stage
    `first_meeting`, not joined, no bonus.
14. **Payloads:** `OpenDialoguePayload(npcEntityId, stage, options)` and
    `DialogueChoicePayload(npcEntityId, option)` (`docs/tech.md` §4). The server checks that the
    player is within 6 blocks of that Keeper and that the option is one it offered.
15. **Loot** (`chests/black_shrine`): the coal spell book, 2–4 amethyst shards, and the lore book
    as a vanilla written book with translated pages. `potio_minor` does not exist yet (known issue).
16. **Commands:** `/magicboom keeper <players> stage <stage>` and `keeper <players> reset` (for
    tests and operators). Finding a shrine uses vanilla `/locate structure magicboom:black_shrine`.
17. **Advancements, the ruined shrine, the Wandering Mage, and the shrine map** are not in M6a.

## Review Focus

1. A second player at a shrine whose portal is already built or open — the dialogue skips the
   material stages and ends at `portal_built` / `portal_activated` (test in Task 5).
2. Materials split across stacks, or one short — consumed only when all are there, never partly
   (test in Task 5).
3. A refusal near a built portal — shrine stays, portal works for others (test in Task 5).
4. `Lux` into a player-built frame, into a broken shrine frame, and into the shrine frame — only the
   last opens (test in Task 6).
5. Teleporting through the portal and back, relog in the Regnum, death in the Regnum (respawn in
   the overworld) (tests in Task 7, manual playtest).
6. A rotated shrine — Keeper, chest, and portal spot all follow the rotation (test in Task 4).

---

### Task 1: Player data version 4

**Files:** modify `data/PlayerData.java`, `data/PlayerDataStore.java`, tests `PlayerDataTest`,
`PlayerDataTestData`; create `npc/KeeperStage.java` (enum with codec, lowercase names from
`docs/dialogue.md`).

**Interfaces:** `PlayerData`: `joinedKeeper()`, `keeperStage()`, `refusedShrines()` (set of
`BlockPos`), `lastPortal()` (`Optional<GlobalPos>`), `shrineBonusClaimed()`. `PlayerDataStore`
setters, each marking dirty. `CURRENT_DATA_VERSION = 4`.

- [ ] Unit tests: round trip of every new field; a version-3 tag loads with `first_meeting`, not
  joined, no refused shrines, no last portal, bonus unclaimed; an unknown stage name falls back to
  `first_meeting`.
- [ ] Fail, implement, pass `:common:test`. Commit `Store the Keeper stage and last portal`.

### Task 2: Pure rules — layout, frame, dialogue

**Files:** create `world/ShrineLayout.java`, `world/PortalFrame.java`, `npc/KeeperDialogue.java`;
tests `ShrineLayoutTest`, `PortalFrameTest`, `KeeperDialogueTest`.

**Interfaces:**
- `ShrineLayout`: template-relative constants (size, altar, lectern, chest, Keeper, portal origin)
  and `BlockPos transform(BlockPos local, Rotation, BlockPos origin)`.
- `PortalFrame.find(BlockPos inside, Function<BlockPos, BlockState> world) : Optional<Frame>` where
  `Frame(BlockPos bottomLeft, Direction.Axis axis)` and `interior()` lists the 12 interior cells;
  `PortalFrame.frameBlocks(BlockPos origin, Axis)` lists the 18 frame cells and the block for each.
  Interior cells count as empty when air, `magic_light`, or `regnum_portal`.
- `KeeperDialogue.open(stage, ShrineState, boolean refusedHere) : View(stage, options)` and
  `KeeperDialogue.choose(stage, option, ShrineState, boolean hasMaterials) : Outcome(nextStage,
  Action)` where `Action` is `NONE`, `TEACH_LUX`, `COLLAPSE_OR_SHUN`, `TAKE_MATERIALS_AND_BUILD`,
  `CLOSE`. Options: `continue`, `join`, `refuse`, `give`, `leave`.

- [ ] Unit tests: every rotation maps the four corners inside the 9×9 box; frame found from each of
  the 12 interior cells on both axes; a missing corner, a wrong corner block, or a blocked interior
  → empty; every dialogue transition in `docs/dialogue.md` §1 including partial materials, a built
  or open portal skipping the material stages, `return` after `portal_activated`, and a refused
  player getting no view.
- [ ] Fail, implement, pass. Commit `Add shrine layout, portal frame, and Keeper dialogue rules`.

### Task 3: Blocks, Keeper entity, registry data

**Files:** create `block/RegnumPortalBlock.java`, `npc/KeeperEntity.java`,
`world/ShrineRegistry.java` (SavedData), `world/ShrineRecord.java`; modify `block/ModBlocks.java`,
`entity/ModEntities.java` (+ attributes), `MagicBoomClient` (Keeper renderer, portal render layer),
loader entry points where attributes need loader wiring, assets (blockstate, models, placeholder
textures `regnum_portal.png`, `keeper.png`), `en_us.json`; GameTests.

**Interfaces:** `ShrineRegistry.get(MinecraftServer)`, `register(ShrineRecord)`, `find(BlockPos id)`,
`findByPortal(BlockPos frameOrigin)`, `update(...)`; `KeeperEntity.shrineId()`.
`RegnumPortalBlock` has an `axis` property, no collision, no item, breaks when its frame breaks
(`updateShape` checks `PortalFrame`).

- [ ] GameTests: `keeperIsInvulnerable` (hurt by player and by `bolt` → health unchanged),
  `keeperRegistersItsShrine`, `portalBlockBreaksWithItsFrame`.
- [ ] Fail, implement, pass both loaders. Commit `Add the Keeper and the Regnum portal block`.

### Task 4: Shrine structure and loot

**Files:** create `tools/structures.py` (shrine part), `data/magicboom/structure/black_shrine.nbt`,
`world/BlackShrineStructure.java`, `world/BlackShrinePiece.java`, `world/ModStructures.java`
(structure type + piece type registers), worldgen JSON (`worldgen/structure/black_shrine.json`,
`worldgen/structure_set/black_shrine.json`, `tags/worldgen/biome/has_structure/black_shrine.json`),
`loot_table/chests/black_shrine.json`; modify `MagicBoom.init`, `en_us.json` (lore book pages);
GameTests.

- [ ] GameTests: `shrineTemplateMatchesLayout` (load the template, its markers and chest sit where
  `ShrineLayout` says), `rotatedShrinePlacesKeeperAndPortalSpot` (place the piece with each rotation
  into the test area; Keeper at the transformed spot with the right shrine id and portal origin),
  `shrineChestHasLootTable`.
- [ ] Manual check: `/locate structure magicboom:black_shrine` finds one in a new world.
- [ ] Fail, implement, pass both loaders. Commit `Generate the black shrine`.

### Task 5: Keeper dialogue

**Files:** create `npc/KeeperService.java` (server side of the dialogue),
`network/OpenDialoguePayload.java`, `network/DialogueChoicePayload.java`,
`client/KeeperScreen.java`, `learning/LearningSource.java` (+ `KEEPER`); modify
`MagicBoomNetwork`, `ClientNetwork`, `command/MagicBoomCommand.java`, `en_us.json`; GameTests.

**Interfaces:** `KeeperService.interact(ServerPlayer, KeeperEntity)`,
`KeeperService.choose(ServerPlayer, int entityId, String option)`,
`KeeperService.takeMaterials(Inventory) : boolean` (all or nothing),
`ShrineCollapse.collapse(ServerLevel, ShrineRecord)`, `PortalBuilder.build(ServerLevel,
ShrineRecord) : boolean`.

The screen shows the Keeper's name, the stage's lines with `{player}` filled in, and one button per
option; it does not pause the game and closes when the player walks more than 6 blocks away.

- [ ] GameTests: `acceptTeachesLuxAndGivesBonus` (once: a second accept gives no second bonus),
  `refuseCollapsesShrineWithoutPortal`, `refuseKeepsShrineWithPortal`,
  `partialMaterialsTakeNothing`, `materialsAcrossStacksBuildPortal` (frame blocks match
  `PortalFrame.frameBlocks`), `secondPlayerSkipsMaterialStagesWhenPortalBuilt`,
  `choiceFromFarAwayIsIgnored`, `optionNotOfferedIsIgnored`, `keeperCommandSetsStage`.
- [ ] Unit test: `PayloadCodecTest` for both payloads.
- [ ] Fail, implement, pass both loaders. Commit `Add the Keeper dialogue`.

### Task 6: Opening the portal with Lux

**Files:** create `world/RegnumPortals.java`; modify `spell/effect/PlaceLightEffect.java` (before
placing the light: if the target is inside a registered shrine's complete, empty frame, open it
instead; the cast succeeds), `world/ShrineRegistry` (`portal_open`); GameTests.

- [ ] GameTests: `luxOpensShrinePortal` (12 portal blocks with the frame's axis),
  `luxDoesNotOpenPlayerBuiltFrame`, `luxDoesNotOpenBrokenFrame`, `luxStillPlacesLightElsewhere`,
  `luxIntoOpenPortalDoesNothing`.
- [ ] Fail, implement, pass both loaders. Commit `Open the shrine portal with Lux`.

### Task 7: The Regnum and the hub

**Files:** create `data/magicboom/dimension/regnum.json`, `dimension_type/regnum.json`,
`worldgen/biome/regnum.json`, `tools/structures.py` (hub part), `structure/regnum_hub.nbt`,
`world/RegnumHub.java`, `world/RegnumTravel.java`, `world/ModDimensions.java` (keys); modify
`block/RegnumPortalBlock.java` (travel on entry), `en_us.json` (dimension name, travel lines);
GameTests.

**Interfaces:** `RegnumHub.ensurePlaced(ServerLevel regnum) : BlockPos arrival`;
`RegnumTravel.enter(ServerPlayer, BlockPos portalPos)` and `RegnumTravel.leave(ServerPlayer)`.

- [ ] GameTests: `joinedPlayerTravelsToHub` (dimension is `magicboom:regnum`, standing on the
  plaza, `last_portal` stored), `strangerCannotTravel`, `returnGateSendsBackToLastPortal`,
  `returnWithoutLastPortalGoesToSpawn`, `hubIsPlacedOnce`.
- [ ] Manual check: sky and fog colors, no rain, no mobs on the hub, death in the Regnum respawns in
  the overworld.
- [ ] Fail, implement, pass both loaders. Commit `Add the Regnum and its hub`.

### Task 8: Docs

**Files:** `docs/tech.md` §2.1 (version 4), §2.2, §4, §6; `docs/world.md` §2–4 (portal spot,
only shrine portals open, collapse details); `docs/registry.md`; `docs/roadmap.md` (M6a/M6b);
`docs/known-issues.md` (violet sky effects, missing `potio_minor`, the M6b work); `AGENTS.md`
(local).

- [ ] Full verification: `./gradlew :common:test :fabric:runGametest :neoforge:runGametest`.
  Commit `Document the shrine, portal, and Regnum`.
- [ ] Fresh whole-branch review, fix findings, then the owner's manual playtest on Fabric.
