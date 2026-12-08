package com.magicboom.gametest;

import com.magicboom.block.ModBlocks;
import com.magicboom.block.RegnumPortalBlock;
import com.magicboom.entity.ModEntities;
import com.magicboom.npc.KeeperEntity;
import com.magicboom.world.PortalFrame;
import com.magicboom.world.ShrineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import com.magicboom.MagicBoom;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.npc.KeeperDialogue;
import com.magicboom.npc.KeeperService;
import com.magicboom.npc.KeeperStage;
import com.magicboom.world.RegnumPortals;
import com.magicboom.world.ShrineRecord;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.magicboom.spell.SpellCaster;
import com.magicboom.spell.cast.CastResult;
import com.magicboom.world.PortalBuilder;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.phys.Vec3;
import com.magicboom.world.RegnumHub;
import com.magicboom.world.RegnumTravel;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import com.magicboom.plant.EchinaceaBlock;
import com.magicboom.plant.ModPlants;
import com.magicboom.plant.RegnumSaplingBlock;
import com.magicboom.plant.WandPlant;
import net.minecraft.world.item.Item;
import com.magicboom.spell.effect.GlideEffect;
import com.magicboom.npc.GuardianDialogue;
import com.magicboom.npc.GuardianService;
import com.magicboom.npc.IslandGuardianEntity;
import com.magicboom.world.BlackShrinePiece;
import com.magicboom.world.BlackShrineStructure;
import net.minecraft.core.registries.Registries;
import com.magicboom.world.ShrineLayout;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Optional;

import static com.magicboom.gametest.MagicBoomGameTests.SPAWN_PROTECTION_TICKS;
import static com.magicboom.gametest.MagicBoomGameTests.caster;
import static com.magicboom.gametest.MagicBoomGameTests.expect;
import static com.magicboom.gametest.MagicBoomGameTests.leave;

/**
 * GameTest bodies for the world milestone: the Keeper, the shrine, the portal, and the Regnum.
 * They use the {@code magicboom:world_test} template, a 25x24x25 box with a stone floor; like the
 * empty template it is placed one block up, so the floor is the helper y = 1 layer. It is large
 * enough for a shrine in every rotation with its portal. Each loader declares the tests in its own
 * thin class, like {@link MagicBoomGameTests}.
 *
 * <p>Shrines registered here are keyed by the test's own absolute positions, so concurrent tests
 * never share a record.
 */
public final class WorldGameTests {
    /** The helper position used as a test shrine's origin: the middle of the floor layer. */
    static final BlockPos SHRINE_ORIGIN = new BlockPos(12, 1, 12);

    private WorldGameTests() {
    }

    static KeeperEntity keeper(GameTestHelper helper, BlockPos relative) {
        KeeperEntity keeper = ModEntities.KEEPER.get().create(helper.getLevel());
        BlockPos pos = helper.absolutePos(relative);
        keeper.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(keeper);
        return keeper;
    }

    /** Builds a frame of the right blocks, with nothing inside, at an absolute position. */
    static void buildFrame(ServerLevel level, PortalFrame.Frame frame) {
        for (PortalFrame.FrameBlock block : frame.frameBlocks()) {
            level.setBlockAndUpdate(block.pos(), block.cell() == PortalFrame.Cell.CORNER
                    ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                    : Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        }
    }

    static long portalBlocks(ServerLevel level, PortalFrame.Frame frame) {
        return frame.interior().stream().filter(pos -> level.getBlockState(pos).is(ModBlocks.REGNUM_PORTAL.get())).count();
    }

    public static void keeperIsInvulnerable(GameTestHelper helper) {
        KeeperEntity keeper = keeper(helper, new BlockPos(6, 2, 6));
        ServerPlayer player = caster(helper);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            player.attack(keeper);
            keeper.hurt(helper.getLevel().damageSources().magic(), 10.0F);
            expect(helper, keeper.getHealth() == keeper.getMaxHealth(), "the Keeper took damage: " + keeper.getHealth());
            expect(helper, keeper.isAlive(), "the Keeper died");
            leave(player);
            helper.succeed();
        });
    }

    public static void keeperRegistersItsShrine(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(SHRINE_ORIGIN);
        KeeperEntity keeper = keeper(helper, new BlockPos(6, 2, 6));
        keeper.setShrine(origin, Rotation.CLOCKWISE_90);
        helper.runAfterDelay(2, () -> {
            var record = ShrineRegistry.get(helper.getLevel().getServer()).find(origin);
            expect(helper, record.isPresent(), "the shrine was not registered");
            expect(helper, record.get().rotation() == Rotation.CLOCKWISE_90, "wrong rotation " + record.get().rotation());
            helper.succeed();
        });
    }

    public static void shrineTemplateMatchesLayout(GameTestHelper helper) {
        StructureTemplate template = helper.getLevel().getStructureManager().get(BlackShrinePiece.TEMPLATE).orElseThrow();
        StructurePlaceSettings settings = new StructurePlaceSettings();
        expect(helper, template.getSize().equals(new Vec3i(ShrineLayout.SIZE_X, ShrineLayout.SIZE_Y, ShrineLayout.SIZE_Z)),
                "template size " + template.getSize());
        expect(helper, positions(template, settings, Blocks.LECTERN).equals(List.of(ShrineLayout.LECTERN)), "lectern misplaced");
        expect(helper, positions(template, settings, Blocks.CHEST).equals(List.of(ShrineLayout.CHEST)), "chest misplaced");
        List<StructureTemplate.StructureBlockInfo> markers = template.filterBlocks(BlockPos.ZERO, settings, Blocks.STRUCTURE_BLOCK);
        expect(helper, markers.size() == 1 && markers.get(0).pos().equals(ShrineLayout.KEEPER)
                && BlackShrinePiece.KEEPER_MARKER.equals(markers.get(0).nbt().getString("metadata")), "Keeper marker misplaced");
        expect(helper, "magicboom:chests/black_shrine".equals(
                template.filterBlocks(BlockPos.ZERO, settings, Blocks.CHEST).get(0).nbt().getString("LootTable")), "chest has no loot table");
        helper.succeed();
    }

    private static List<BlockPos> positions(StructureTemplate template, StructurePlaceSettings settings, net.minecraft.world.level.block.Block block) {
        return template.filterBlocks(BlockPos.ZERO, settings, block).stream().map(StructureTemplate.StructureBlockInfo::pos).toList();
    }

    public static void shrineStructureIsRegistered(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        expect(helper, registries.registryOrThrow(Registries.STRUCTURE).get(BlackShrinePiece.TEMPLATE) instanceof BlackShrineStructure,
                "the black_shrine structure did not load");
        expect(helper, registries.registryOrThrow(Registries.STRUCTURE_SET).get(BlackShrinePiece.TEMPLATE) != null,
                "the black_shrine structure set did not load");
        expect(helper, helper.getLevel().getServer().reloadableRegistries().get()
                        .registryOrThrow(Registries.LOOT_TABLE).get(MagicBoom.id("chests/black_shrine")) != null,
                "the black_shrine loot table did not load");
        helper.succeed();
    }

    /**
     * Places a shrine the way world generation does: once per chunk its box touches, each time
     * limited to that chunk.
     */
    static BlackShrinePiece placeShrine(ServerLevel level, BlockPos origin, Rotation rotation) {
        BlackShrinePiece piece = new BlackShrinePiece(level.getStructureManager(), origin, rotation);
        BoundingBox box = piece.getBoundingBox();
        for (int chunkX = box.minX() >> 4; chunkX <= box.maxX() >> 4; chunkX++) {
            for (int chunkZ = box.minZ() >> 4; chunkZ <= box.maxZ() >> 4; chunkZ++) {
                ChunkPos chunk = new ChunkPos(chunkX, chunkZ);
                BoundingBox chunkBox = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                        chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ());
                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                        chunkBox, chunk, origin);
            }
        }
        return piece;
    }

    public static void shrineSpanningChunksHasOneKeeper(GameTestHelper helper) {
        // Turned halfway, the shrine reaches 8 blocks back from its origin on x and z. An origin 4
        // blocks into a chunk puts the box across chunk borders on both axes (4 chunks), wherever
        // the test area lies; such an origin always exists in the area's x and z 8-24.
        ServerLevel level = helper.getLevel();
        BlockPos corner = helper.absolutePos(new BlockPos(8, 1, 8));
        BlockPos origin = new BlockPos(corner.getX() + Math.floorMod(4 - corner.getX(), 16), corner.getY(),
                corner.getZ() + Math.floorMod(4 - corner.getZ(), 16));
        BlackShrinePiece piece = placeShrine(level, origin, Rotation.CLOCKWISE_180);
        BoundingBox box = piece.getBoundingBox();
        int chunks = ((box.maxX() >> 4) - (box.minX() >> 4) + 1) * ((box.maxZ() >> 4) - (box.minZ() >> 4) + 1);
        expect(helper, chunks == 4, "the shrine should span 4 chunks, spans " + chunks);
        List<KeeperEntity> keepers = level.getEntitiesOfClass(KeeperEntity.class, AABB.of(box).inflate(2));
        expect(helper, keepers.size() == 1, "expected one Keeper over " + chunks + " chunks, found " + keepers.size());
        helper.succeed();
    }

    public static void keeperOfCollapsedShrineFades(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.NONE);
        ShrineRegistry.get(helper.getLevel().getServer()).update(shrine.record().withCollapsed());
        helper.runAfterDelay(21, () -> {
            expect(helper, !shrine.keeper().isAlive(), "the Keeper of a fallen shrine is still there");
            helper.succeed();
        });
    }

    public static void shrineRotatedClockwise(GameTestHelper helper) {
        placedShrineFollowsRotation(helper, Rotation.CLOCKWISE_90);
    }

    public static void shrineRotatedHalfway(GameTestHelper helper) {
        placedShrineFollowsRotation(helper, Rotation.CLOCKWISE_180);
    }

    private static void placedShrineFollowsRotation(GameTestHelper helper, Rotation rotation) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(SHRINE_ORIGIN);
        BlackShrinePiece piece = placeShrine(level, origin, rotation);
        BoundingBox box = piece.getBoundingBox();

        expect(helper, box.equals(ShrineLayout.bounds(rotation, origin)), "piece box " + box + " differs from the layout");
        BlockPos lectern = ShrineLayout.transform(ShrineLayout.LECTERN, rotation, origin);
        expect(helper, level.getBlockState(lectern).is(Blocks.LECTERN), "no lectern at " + lectern);
        BlockPos chest = ShrineLayout.transform(ShrineLayout.CHEST, rotation, origin);
        expect(helper, level.getBlockEntity(chest) instanceof ChestBlockEntity, "no chest at " + chest);
        BlockPos keeperPos = ShrineLayout.transform(ShrineLayout.KEEPER, rotation, origin);
        expect(helper, level.getBlockState(keeperPos).isAir(), "the Keeper marker was left behind");
        List<KeeperEntity> keepers = level.getEntitiesOfClass(KeeperEntity.class, new AABB(keeperPos).inflate(0.5));
        expect(helper, keepers.size() == 1, "expected one Keeper at " + keeperPos + ", found " + keepers.size());
        expect(helper, keepers.get(0).shrineId().equals(Optional.of(origin)), "the Keeper names the wrong shrine");
        helper.runAfterDelay(2, () -> {
            var record = ShrineRegistry.get(level.getServer()).find(origin);
            expect(helper, record.isPresent() && record.get().rotation() == rotation, "the shrine was not registered with its rotation");
            helper.succeed();
        });
    }

    // --- Keeper dialogue ---

    /** A placed, unrotated shrine with its Keeper, registered in the shrine registry. */
    record TestShrine(KeeperEntity keeper, ShrineRecord record) {
    }

    static TestShrine shrine(GameTestHelper helper, KeeperDialogue.Portal portal) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(SHRINE_ORIGIN);
        BlackShrinePiece piece = placeShrine(level, origin, Rotation.NONE);
        KeeperEntity keeper = level.getEntitiesOfClass(KeeperEntity.class, new AABB(piece.getBoundingBox().getCenter()).inflate(8)).get(0);
        ShrineRegistry registry = ShrineRegistry.get(level.getServer());
        ShrineRecord record = keeper.shrine().orElseThrow().withPortal(portal);
        registry.update(record);
        return new TestShrine(keeper, record);
    }

    /** A survival player standing two blocks in front of the Keeper, with the given progress. */
    static ServerPlayer visitor(GameTestHelper helper, TestShrine shrine, boolean joined, KeeperStage stage) {
        ServerPlayer player = caster(helper);
        BlockPos pos = shrine.keeper().blockPosition().south(2);
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180.0F, 0.0F);
        PlayerDataStore.setKeeper(player.serverLevel(), player.getUUID(), joined, stage);
        return player;
    }

    static PlayerData data(ServerPlayer player) {
        return PlayerDataStore.get(player.serverLevel(), player.getUUID());
    }

    static void say(ServerPlayer player, TestShrine shrine, String option) {
        KeeperService.choose(player, shrine.keeper().getId(), option);
    }

    static boolean shown(ServerPlayer player, KeeperStage stage) {
        return KeeperService.openStage(player).equals(Optional.of(stage));
    }

    static void giveMaterials(ServerPlayer player, int... polishedBlackstoneStacks) {
        for (int count : polishedBlackstoneStacks) {
            player.getInventory().add(new ItemStack(Items.POLISHED_BLACKSTONE, count));
        }
        player.getInventory().add(new ItemStack(Items.CRYING_OBSIDIAN, 4));
        player.getInventory().add(new ItemStack(Items.AMETHYST_SHARD, 1));
    }

    public static void acceptTeachesLuxAndGivesBonus(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.NONE);
        ServerPlayer player = visitor(helper, shrine, false, KeeperStage.FIRST_MEETING);

        KeeperService.interact(player, shrine.keeper());
        expect(helper, shown(player, KeeperStage.FIRST_MEETING), "expected the first meeting");
        say(player, shrine, KeeperDialogue.CONTINUE);
        say(player, shrine, KeeperDialogue.CONTINUE);
        expect(helper, shown(player, KeeperStage.JOIN_OFFER), "expected the offer");
        say(player, shrine, KeeperDialogue.JOIN);

        expect(helper, shown(player, KeeperStage.ACCEPT), "expected the accept lines");
        expect(helper, data(player).joinedKeeper(), "the player did not join");
        expect(helper, data(player).hasLearned(MagicBoom.id("light")), "Lux was not taught");
        expect(helper, data(player).maxManaBonus() == 1, "bonus should be 1, was " + data(player).maxManaBonus());
        expect(helper, data(player).shrineBonusClaimed(), "the bonus was not marked as claimed");

        // Joining again (after an operator reset) gives no second bonus.
        PlayerDataStore.setKeeper(player.serverLevel(), player.getUUID(), false, KeeperStage.JOIN_OFFER);
        KeeperService.interact(player, shrine.keeper());
        say(player, shrine, KeeperDialogue.JOIN);
        expect(helper, data(player).maxManaBonus() == 1, "a second join gave a second bonus");
        leave(player);
        helper.succeed();
    }

    public static void refuseCollapsesShrineWithoutPortal(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.NONE);
        ServerPlayer player = visitor(helper, shrine, false, KeeperStage.JOIN_OFFER);
        ServerLevel level = helper.getLevel();

        // First the pupil with all six schools mastered: the Keeper asks his price, then teaches.
        ServerPlayer pupil = visitor(helper, shrine, true, KeeperStage.RETURN);
        for (com.magicboom.spell.SpellSchool school : com.magicboom.spell.SpellSchool.values()) {
            com.magicboom.data.PlayerDataStore.setQuest(level, pupil.getUUID(), school,
                    new com.magicboom.quest.QuestProgress(com.magicboom.quest.QuestStage.MASTERED, 0, 0));
        }
        KeeperService.interact(pupil, shrine.keeper());
        say(pupil, shrine, KeeperDialogue.CONTINUE);
        pupil.getInventory().add(new net.minecraft.world.item.ItemStack(com.magicboom.item.ModItems.DREAD_ESSENCE.get(), KeeperService.LESSON_PRICE));
        say(pupil, shrine, KeeperDialogue.GIVE);
        expect(helper, data(pupil).darkLesson(), "the lesson was not given");
        expect(helper, data(pupil).learnedSpells().stream().anyMatch(id -> com.magicboom.spell.SpellRegistry.INSTANCE.get(id)
                .orElseThrow().forbidden()), "the lesson teaches a first forbidden spell");
        expect(helper, pupil.getInventory().countItem(com.magicboom.item.ModItems.DREAD_ESSENCE.get()) == 0, "the price was not taken");
        leave(pupil);

        KeeperService.interact(player, shrine.keeper());
        say(player, shrine, KeeperDialogue.REFUSE);

        BlockPos lectern = ShrineLayout.transform(ShrineLayout.LECTERN, Rotation.NONE, shrine.record().origin());
        expect(helper, level.getBlockState(lectern).isAir(), "the shrine still stands");
        expect(helper, !shrine.keeper().isAlive(), "the Keeper is still there");
        expect(helper, ShrineRegistry.get(level.getServer()).find(shrine.record().id()).orElseThrow().collapsed(),
                "the shrine is not marked as collapsed");
        expect(helper, data(player).refusedShrines().contains(shrine.record().id()), "the refusal was not stored");
        expect(helper, !data(player).joinedKeeper(), "a refusing player joined");
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, AABB.of(shrine.record().bounds()).inflate(1));
        expect(helper, drops.stream().noneMatch(item -> item.getItem().is(Items.AMETHYST_SHARD)), "the chest's loot must vanish with the shrine");
        drops.forEach(ItemEntity::discard);
        leave(player);
        helper.succeed();
    }

    public static void refuseKeepsShrineWithPortal(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.BUILT);
        ServerPlayer player = visitor(helper, shrine, false, KeeperStage.JOIN_OFFER);

        KeeperService.interact(player, shrine.keeper());
        say(player, shrine, KeeperDialogue.REFUSE);

        BlockPos lectern = ShrineLayout.transform(ShrineLayout.LECTERN, Rotation.NONE, shrine.record().origin());
        expect(helper, helper.getLevel().getBlockState(lectern).is(Blocks.LECTERN), "the shrine collapsed despite its portal");
        expect(helper, shrine.keeper().isAlive(), "the Keeper left");
        KeeperService.interact(player, shrine.keeper());
        expect(helper, KeeperService.openStage(player).isEmpty(), "the Keeper still speaks to the refusing player");
        leave(player);
        helper.succeed();
    }

    public static void partialMaterialsTakeNothing(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.NONE);
        ServerPlayer player = visitor(helper, shrine, true, KeeperStage.TAUGHT);
        player.getInventory().add(new ItemStack(Items.POLISHED_BLACKSTONE, 14));
        player.getInventory().add(new ItemStack(Items.CRYING_OBSIDIAN, 3));
        player.getInventory().add(new ItemStack(Items.AMETHYST_SHARD, 1));

        KeeperService.interact(player, shrine.keeper());
        expect(helper, shown(player, KeeperStage.TAUGHT), "expected the material request");
        say(player, shrine, KeeperDialogue.GIVE);

        expect(helper, shown(player, KeeperStage.MATERIALS_PARTIAL), "expected the partial line");
        expect(helper, player.getInventory().countItem(Items.POLISHED_BLACKSTONE) == 14
                && player.getInventory().countItem(Items.CRYING_OBSIDIAN) == 3
                && player.getInventory().countItem(Items.AMETHYST_SHARD) == 1, "materials were taken");
        expect(helper, !PortalFrame.isFrameIntact(shrine.record().portalFrame(), pos -> RegnumPortals.cell(helper.getLevel(), pos)),
                "a frame was built");
        leave(player);
        helper.succeed();
    }

    public static void materialsAcrossStacksBuildPortal(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.NONE);
        ServerPlayer player = visitor(helper, shrine, true, KeeperStage.TAUGHT);
        giveMaterials(player, 10, 4);

        KeeperService.interact(player, shrine.keeper());
        say(player, shrine, KeeperDialogue.GIVE);

        expect(helper, shown(player, KeeperStage.MATERIALS_DELIVERED), "expected the delivery line");
        expect(helper, player.getInventory().countItem(Items.POLISHED_BLACKSTONE) == 0
                && player.getInventory().countItem(Items.CRYING_OBSIDIAN) == 0
                && player.getInventory().countItem(Items.AMETHYST_SHARD) == 0, "materials were not all taken");
        expect(helper, PortalFrame.isComplete(shrine.record().portalFrame(), pos -> RegnumPortals.cell(helper.getLevel(), pos)),
                "the frame was not built");
        expect(helper, ShrineRegistry.get(helper.getLevel().getServer()).find(shrine.record().id()).orElseThrow().portal()
                == KeeperDialogue.Portal.BUILT, "the shrine's portal is not marked as built");
        expect(helper, data(player).keeperStage() == KeeperStage.PORTAL_BUILT, "stage " + data(player).keeperStage());
        leave(player);
        helper.succeed();
    }

    public static void secondPlayerSkipsMaterialStagesWhenPortalBuilt(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.BUILT);
        ServerPlayer player = visitor(helper, shrine, false, KeeperStage.JOIN_OFFER);

        KeeperService.interact(player, shrine.keeper());
        say(player, shrine, KeeperDialogue.JOIN);
        say(player, shrine, KeeperDialogue.CONTINUE);

        expect(helper, shown(player, KeeperStage.PORTAL_BUILT), "expected the portal_built line, got " + KeeperService.openStage(player));
        expect(helper, data(player).keeperStage() == KeeperStage.PORTAL_BUILT, "stage " + data(player).keeperStage());
        leave(player);
        helper.succeed();
    }

    public static void lecternStartsTheDialogue(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.NONE);
        ServerPlayer player = visitor(helper, shrine, false, KeeperStage.FIRST_MEETING);

        boolean used = KeeperService.useLectern(player, shrine.record().lecternPos());

        expect(helper, used, "the lectern did not answer");
        expect(helper, shown(player, KeeperStage.FIRST_MEETING), "the Keeper did not speak");
        expect(helper, !KeeperService.useLectern(player, shrine.record().chestPos()), "the chest started the dialogue");
        leave(player);
        helper.succeed();
    }

    public static void choiceFromFarAwayIsIgnored(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.NONE);
        ServerPlayer player = visitor(helper, shrine, false, KeeperStage.JOIN_OFFER);

        KeeperService.interact(player, shrine.keeper());
        player.moveTo(player.getX() - 10.0, player.getY(), player.getZ());
        say(player, shrine, KeeperDialogue.JOIN);

        expect(helper, !data(player).joinedKeeper(), "a far-away choice was accepted");
        expect(helper, KeeperService.openStage(player).isEmpty(), "the screen was kept open");
        leave(player);
        helper.succeed();
    }

    public static void optionNotOfferedIsIgnored(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.NONE);
        ServerPlayer player = visitor(helper, shrine, false, KeeperStage.FIRST_MEETING);

        KeeperService.interact(player, shrine.keeper());
        say(player, shrine, KeeperDialogue.JOIN);

        expect(helper, !data(player).joinedKeeper(), "join was accepted on the first screen");
        expect(helper, shown(player, KeeperStage.FIRST_MEETING), "the screen changed");
        leave(player);
        helper.succeed();
    }

    public static void keeperCommandSetsStage(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        MagicBoomGameTests.command(player, "magicboom keeper @s stage taught");
        expect(helper, data(player).keeperStage() == KeeperStage.TAUGHT && data(player).joinedKeeper(), "stage taught not set");

        MagicBoomGameTests.command(player, "magicboom keeper @s reset");
        expect(helper, data(player).keeperStage() == KeeperStage.FIRST_MEETING && !data(player).joinedKeeper(), "reset failed");
        leave(player);
        helper.succeed();
    }

    // --- Opening the portal with Lux ---

    /** A player who knows Lux, standing in front of the frame and aiming at its bottom middle block. */
    static ServerPlayer luxCaster(GameTestHelper helper, PortalFrame.Frame frame) {
        ServerPlayer player = caster(helper, "light");
        BlockPos bottom = frame.at(2, 0);
        BlockPos stand = frame.axis() == Direction.Axis.X ? bottom.north(2) : bottom.west(2);
        player.moveTo(stand.getX() + 0.5, stand.getY() + 1.0, stand.getZ() + 0.5, 0.0F, 0.0F);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(bottom.getX() + 0.5, bottom.getY() + 1.0, bottom.getZ() + 0.5));
        return player;
    }

    static boolean frameIsOpen(GameTestHelper helper, PortalFrame.Frame frame) {
        return portalBlocks(helper.getLevel(), frame) == 12;
    }

    public static void luxOpensShrinePortal(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.BUILT);
        PortalFrame.Frame frame = shrine.record().portalFrame();
        PortalBuilder.build(helper.getLevel(), frame);
        ServerPlayer player = luxCaster(helper, frame);

        CastResult result = SpellCaster.castVerbal(player, "Lux");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, frameIsOpen(helper, frame), "the portal did not open: " + portalBlocks(helper.getLevel(), frame) + " blocks");
        expect(helper, helper.getLevel().getBlockState(frame.at(2, 2)).getValue(RegnumPortalBlock.AXIS) == frame.axis(),
                "the surface has the wrong axis");
        expect(helper, ShrineRegistry.get(helper.getLevel().getServer()).find(shrine.record().id()).orElseThrow().portal()
                == KeeperDialogue.Portal.OPEN, "the shrine is not marked open");
        leave(player);
        helper.succeed();
    }

    public static void luxThroughTheFrameMiddleOpens(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.BUILT);
        PortalFrame.Frame frame = shrine.record().portalFrame();
        PortalBuilder.build(helper.getLevel(), frame);
        ServerPlayer player = luxCaster(helper, frame);
        // Level, through the middle of the empty frame, at the shrine floor behind it.
        BlockPos middle = frame.at(2, 2);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(middle.getX() + 0.5, player.getEyeY(), middle.getZ() + 0.5));

        SpellCaster.castVerbal(player, "Lux");

        expect(helper, frameIsOpen(helper, frame), "aiming through the middle did not open the portal");
        leave(player);
        helper.succeed();
    }

    public static void playerFrameOnTheShrineSpotStaysClosed(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.NONE);
        PortalFrame.Frame frame = shrine.record().portalFrame();
        buildFrame(helper.getLevel(), frame);
        ServerPlayer player = luxCaster(helper, frame);

        SpellCaster.castVerbal(player, "Lux");

        expect(helper, portalBlocks(helper.getLevel(), frame) == 0, "a frame the Keeper never built opened");
        leave(player);
        helper.succeed();
    }

    public static void keeperWillNotBuildOnAPlayer(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.NONE);
        ServerPlayer player = visitor(helper, shrine, true, KeeperStage.TAUGHT);
        giveMaterials(player, 14);
        ServerPlayer bystander = caster(helper);
        BlockPos spot = shrine.record().portalFrame().at(2, 1);
        bystander.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);

        KeeperService.interact(player, shrine.keeper());
        say(player, shrine, KeeperDialogue.GIVE);

        expect(helper, player.getInventory().countItem(Items.POLISHED_BLACKSTONE) == 14, "materials were taken");
        expect(helper, shown(player, KeeperStage.TAUGHT), "expected the request again");
        expect(helper, ShrineRegistry.get(helper.getLevel().getServer()).find(shrine.record().id()).orElseThrow().portal()
                == KeeperDialogue.Portal.NONE, "the portal was built");
        leave(player);
        leave(bystander);
        helper.succeed();
    }

    public static void luxDoesNotOpenPlayerBuiltFrame(GameTestHelper helper) {
        PortalFrame.Frame frame = new PortalFrame.Frame(helper.absolutePos(new BlockPos(8, 1, 12)), Direction.Axis.X);
        buildFrame(helper.getLevel(), frame);
        ServerPlayer player = luxCaster(helper, frame);

        CastResult result = SpellCaster.castVerbal(player, "Lux");

        expect(helper, result == CastResult.SUCCESS, "Lux should still place its light, got " + result);
        expect(helper, portalBlocks(helper.getLevel(), frame) == 0, "a player-built frame opened");
        expect(helper, helper.getLevel().getBlockState(frame.at(2, 1)).is(ModBlocks.MAGIC_LIGHT.get()), "no light was placed");
        leave(player);
        helper.succeed();
    }

    public static void luxDoesNotOpenBrokenFrame(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.BUILT);
        PortalFrame.Frame frame = shrine.record().portalFrame();
        PortalBuilder.build(helper.getLevel(), frame);
        helper.getLevel().setBlockAndUpdate(frame.at(4, 5), Blocks.AIR.defaultBlockState());
        ServerPlayer player = luxCaster(helper, frame);

        SpellCaster.castVerbal(player, "Lux");

        expect(helper, portalBlocks(helper.getLevel(), frame) == 0, "a broken frame opened");
        leave(player);
        helper.succeed();
    }

    public static void luxIntoOpenPortalDoesNothing(GameTestHelper helper) {
        TestShrine shrine = shrine(helper, KeeperDialogue.Portal.OPEN);
        PortalFrame.Frame frame = shrine.record().portalFrame();
        PortalBuilder.build(helper.getLevel(), frame);
        RegnumPortals.fill(helper.getLevel(), frame);
        ServerPlayer player = luxCaster(helper, frame);

        CastResult result = SpellCaster.castVerbal(player, "Lux");

        expect(helper, result != CastResult.SUCCESS, "Lux into an open portal should do nothing, got " + result);
        expect(helper, frameIsOpen(helper, frame), "the open portal was damaged");
        leave(player);
        helper.succeed();
    }

    // --- The Regnum and the hub ---
    // The GameTest server only creates the three vanilla dimensions (datapack dimensions are not
    // added to it), so the trip into the Regnum itself is checked by hand; these tests cover the
    // hub's template and the travel rules that need no Regnum.

    public static void strangerCannotTravel(GameTestHelper helper) {
        ServerPlayer player = caster(helper);

        DimensionTransition trip = RegnumTravel.destination(helper.getLevel(), player, helper.absolutePos(new BlockPos(4, 2, 4)));

        expect(helper, trip == null, "a player who never joined the Keeper may travel");
        expect(helper, data(player).lastPortal().isEmpty(), "a refused trip stored a portal");
        leave(player);
        helper.succeed();
    }

    public static void otherEntitiesDoNotTravel(GameTestHelper helper) {
        var cow = helper.spawn(EntityType.COW, new BlockPos(4, 2, 4));
        expect(helper, RegnumTravel.destination(helper.getLevel(), cow, cow.blockPosition()) == null, "a cow may travel");
        helper.succeed();
    }

    public static void returnGateSendsBackToLastPortal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PortalFrame.Frame frame = new PortalFrame.Frame(helper.absolutePos(new BlockPos(8, 2, 12)), Direction.Axis.X);
        buildFrame(level, frame);
        RegnumPortals.fill(level, frame);
        ServerPlayer player = caster(helper);
        PlayerDataStore.setLastPortal(level, player.getUUID(), GlobalPos.of(Level.OVERWORLD, frame.at(2, 1)));

        DimensionTransition trip = RegnumTravel.leave(level, player);

        expect(helper, trip.newLevel() == level, "the gate does not lead back to the overworld");
        BlockPos exit = BlockPos.containing(trip.pos());
        expect(helper, exit.equals(frame.at(2, 1).north()) || exit.equals(frame.at(2, 1).south()),
                "the exit " + exit + " is not beside the portal at " + frame.at(2, 1));
        leave(player);
        helper.succeed();
    }

    public static void returnWithoutLastPortalGoesToSpawn(GameTestHelper helper) {
        ServerPlayer player = caster(helper);

        DimensionTransition trip = RegnumTravel.leave(helper.getLevel(), player);

        BlockPos spawn = helper.getLevel().getServer().overworld().getSharedSpawnPos();
        expect(helper, trip.newLevel().dimension() == Level.OVERWORLD, "the gate does not lead to the overworld");
        expect(helper, (int) Math.floor(trip.pos().x) == spawn.getX() && (int) Math.floor(trip.pos().z) == spawn.getZ(),
                "the gate does not lead to the world spawn: " + trip.pos());
        leave(player);
        helper.succeed();
    }

    public static void portalBlockBreaksWithItsFrame(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PortalFrame.Frame frame = new PortalFrame.Frame(helper.absolutePos(new BlockPos(4, 1, 4)), Direction.Axis.Z);
        buildFrame(level, frame);
        RegnumPortals.fill(level, frame);
        expect(helper, portalBlocks(level, frame) == 12, "the surface was not placed");

        level.setBlockAndUpdate(frame.at(2, 0), Blocks.AIR.defaultBlockState());

        expect(helper, portalBlocks(level, frame) == 0, "the surface outlived its frame: " + portalBlocks(level, frame) + " left");
        helper.succeed();
    }

    // --- Wand plants ---

    static List<ItemStack> drops(GameTestHelper helper, BlockState state) {
        return net.minecraft.world.level.block.Block.getDrops(state, helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 2)), null,
                null, ItemStack.EMPTY);
    }

    public static void plantBlocksDropThemselves(GameTestHelper helper) {
        for (WandPlant plant : WandPlant.values()) {
            List<Item> expected = new java.util.ArrayList<>(List.of(ModPlants.PLANKS.get(plant).get().asItem()));
            if (plant.hasWood()) {
                expected.add(ModPlants.LOGS.get(plant).get().asItem());
                expected.add(ModPlants.SAPLINGS.get(plant).get().asItem());
            }
            for (Item item : expected) {
                BlockState state = ((net.minecraft.world.item.BlockItem) item).getBlock().defaultBlockState();
                expect(helper, drops(helper, state).stream().anyMatch(stack -> stack.is(item)), item + " does not drop itself");
            }
        }
        List<ItemStack> byHand = drops(helper, ModPlants.ECHINACEA.get().defaultBlockState());
        expect(helper, byHand.size() == 1 && byHand.get(0).is(ModPlants.BRANCHES.get(WandPlant.ECHINACEA).get()),
                "Echinacea broken by hand should drop one branch only: " + byHand);
        List<ItemStack> sheared = net.minecraft.world.level.block.Block.getDrops(ModPlants.ECHINACEA.get().defaultBlockState(),
                helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 2)), null, null, new ItemStack(Items.SHEARS));
        expect(helper, sheared.size() == 1 && sheared.get(0).is(ModPlants.ECHINACEA.get().asItem()),
                "sheared Echinacea should drop the flower only: " + sheared);
        helper.succeed();
    }

    public static void leavesSometimesDropABranch(GameTestHelper helper) {
        for (WandPlant plant : WandPlant.values()) {
            if (!plant.hasWood()) {
                continue;
            }
            Item branch = ModPlants.BRANCHES.get(plant).get();
            BlockState leaves = ModPlants.LEAVES.get(plant).get().defaultBlockState();
            int branches = 0;
            for (int i = 0; i < 300; i++) {
                branches += (int) drops(helper, leaves).stream().filter(stack -> stack.is(branch)).count();
            }
            // One in ten: about 30 in 300 rolls; anything from 8 to 60 is fine.
            expect(helper, branches >= 8 && branches <= 60, plant.id() + " leaves dropped " + branches + " branches in 300 rolls");
        }
        helper.succeed();
    }

    static ItemStack craft(GameTestHelper helper, int width, int height, ItemStack... items) {
        var input = net.minecraft.world.item.crafting.CraftingInput.of(width, height, List.of(items));
        return helper.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    public static void logsCraftIntoPlanksAndBranches(GameTestHelper helper) {
        for (WandPlant plant : WandPlant.values()) {
            Item branch = ModPlants.BRANCHES.get(plant).get();
            Item planks = ModPlants.PLANKS.get(plant).get().asItem();
            if (plant.hasWood()) {
                ItemStack log = new ItemStack(ModPlants.LOGS.get(plant).get());
                ItemStack fromOne = craft(helper, 1, 1, log.copy());
                expect(helper, fromOne.is(planks) && fromOne.getCount() == 4, plant.id() + ": one log gave " + fromOne);
                ItemStack fromTwo = craft(helper, 1, 2, log.copy(), log.copy());
                expect(helper, fromTwo.is(branch) && fromTwo.getCount() == 4, plant.id() + ": two logs gave " + fromTwo);
            } else {
                ItemStack fromBranches = craft(helper, 2, 2, new ItemStack(branch), new ItemStack(branch), new ItemStack(branch), new ItemStack(branch));
                expect(helper, fromBranches.is(planks) && fromBranches.getCount() == 2, "four Echinacea branches gave " + fromBranches);
            }
        }
        helper.succeed();
    }

    public static void saplingOutsideTheRegnumNeverGrows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(6, 2, 6));
        level.setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
        RegnumSaplingBlock sapling = (RegnumSaplingBlock) ModPlants.SAPLINGS.get(WandPlant.FRAXINUS).get();
        level.setBlockAndUpdate(pos, sapling.defaultBlockState());

        expect(helper, !sapling.isValidBonemealTarget(level, pos, level.getBlockState(pos)), "bone meal works outside the Regnum");
        for (int i = 0; i < 4; i++) {
            sapling.advanceTree(level, pos, level.getBlockState(pos), level.getRandom());
            level.getBlockState(pos).randomTick(level, pos, level.getRandom());
        }
        expect(helper, level.getBlockState(pos).is(sapling), "the sapling grew outside the Regnum");
        expect(helper, !((EchinaceaBlock) ModPlants.ECHINACEA.get()).isValidBonemealTarget(level, pos, ModPlants.ECHINACEA.get().defaultBlockState()),
                "Echinacea takes bone meal outside the Regnum");
        helper.succeed();
    }

    static void featureGrows(GameTestHelper helper, WandPlant plant) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(12, 2, 12));
        level.setBlockAndUpdate(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOptional(ModPlants.tree(plant));
        expect(helper, feature.isPresent(), "no feature for " + plant.id());
        boolean placed = feature.get().place(level, level.getChunkSource().getGenerator(), level.getRandom(), pos);
        expect(helper, placed && level.getBlockState(pos).is(ModPlants.LOGS.get(plant).get()),
                plant.id() + " did not grow: placed " + placed + ", at the root " + level.getBlockState(pos) + ", above " + level.getBlockState(pos.above(9)));
        helper.succeed();
    }

    public static void steviaGrows(GameTestHelper helper) {
        featureGrows(helper, WandPlant.STEVIA);
    }

    public static void genistaGrows(GameTestHelper helper) {
        featureGrows(helper, WandPlant.GENISTA);
    }

    public static void atriplexGrows(GameTestHelper helper) {
        featureGrows(helper, WandPlant.ATRIPLEX);
    }

    public static void celtisGrows(GameTestHelper helper) {
        featureGrows(helper, WandPlant.CELTIS);
    }

    public static void fraxinusGrows(GameTestHelper helper) {
        featureGrows(helper, WandPlant.FRAXINUS);
    }

    public static void photiniaGrows(GameTestHelper helper) {
        featureGrows(helper, WandPlant.PHOTINIA);
    }

    public static void vitexGrows(GameTestHelper helper) {
        featureGrows(helper, WandPlant.VITEX);
    }

    public static void plantIslandStructureIsRegistered(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        expect(helper, registries.registryOrThrow(Registries.STRUCTURE).get(MagicBoom.id("plant_island")) instanceof com.magicboom.world.PlantIslandStructure,
                "the plant_island structure did not load");
        expect(helper, registries.registryOrThrow(Registries.STRUCTURE_SET).get(MagicBoom.id("plant_islands")) != null,
                "the plant_islands structure set did not load");
        helper.succeed();
    }

    /** The six realm biomes load, and every island terrain has a top that plants can root in. */
    public static void regnumRealmsAndTerrainsLoad(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (String realm : new String[] {"ember_barrens", "verdant_hollows", "gale_heights", "radiant_meadows", "arcane_reaches", "umbral_fens"}) {
            expect(helper, biomes.get(MagicBoom.id(realm)) != null, "the realm biome " + realm + " did not load");
            expect(helper, com.magicboom.world.IslandTerrain.forBiome(realm) != com.magicboom.world.IslandTerrain.MEADOW,
                    realm + " has no terrain of its own");
        }
        for (var terrain : com.magicboom.world.IslandTerrain.values()) {
            expect(helper, terrain.top().defaultBlockState().is(net.minecraft.tags.BlockTags.DIRT),
                    terrain + " has a top that plants cannot root in");
        }
        helper.succeed();
    }

    /** Every plant of an island's decor survives on that island's top, and the ground's sands carry grass, flowers and ferns. */
    public static void regnumLifeTakesRoot(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos spot = helper.absolutePos(new BlockPos(2, 2, 2));
        for (var terrain : com.magicboom.world.IslandTerrain.values()) {
            level.setBlock(spot.below(), terrain.top().defaultBlockState(), 3);
            for (var plant : terrain.decor()) {
                expect(helper, plant.defaultBlockState().canSurvive(level, spot), plant + " cannot root on the top of " + terrain);
            }
        }
        for (String sand : com.magicboom.plant.ModDreadwood.SANDS) {
            level.setBlock(spot.below(), net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(MagicBoom.id(sand)).defaultBlockState(), 3);
            for (var plant : new net.minecraft.world.level.block.Block[] {Blocks.SHORT_GRASS, Blocks.FERN, Blocks.ALLIUM, Blocks.POPPY,
                    Blocks.TALL_GRASS, Blocks.LILAC, Blocks.DEAD_BUSH}) {
                expect(helper, plant.defaultBlockState().canSurvive(level, spot), plant + " cannot root on " + sand);
            }
        }
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        for (String ground : new String[] {"dread_depths", "black_forest", "blood_forest", "ghost_forest"}) {
            var biome = biomes.get(MagicBoom.id(ground));
            expect(helper, biome != null && biome.getSpecialEffects().getGrassColorOverride().isPresent(), ground + " has no grass tint");
            expect(helper, biome.getGenerationSettings().features().size() > 9 && biome.getGenerationSettings().features().get(9).size() >= 5,
                    ground + " has no plants");
        }
        helper.succeed();
    }
    // --- Marauders, camps, raids (docs/world.md section 4.4) ---

    /** Builds a piece the way world generation does: once per chunk its box touches, each limited to that chunk. */
    private static void placePiece(ServerLevel level, net.minecraft.world.level.levelgen.structure.StructurePiece piece, BlockPos pivot) {
        BoundingBox box = piece.getBoundingBox();
        for (int chunkX = box.minX() >> 4; chunkX <= box.maxX() >> 4; chunkX++) {
            for (int chunkZ = box.minZ() >> 4; chunkZ <= box.maxZ() >> 4; chunkZ++) {
                ChunkPos chunk = new ChunkPos(chunkX, chunkZ);
                BoundingBox chunkBox = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                        chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ());
                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), chunkBox, chunk, pivot);
            }
        }
    }

    /** Keeps (or stops keeping) every chunk within the radius of the spot loaded, so entities placed there are not unloaded mid-test. */
    private static void forceChunks(ServerLevel level, BlockPos at, int radius, boolean forced) {
        for (int x = (at.getX() - radius) >> 4; x <= (at.getX() + radius) >> 4; x++) {
            for (int z = (at.getZ() - radius) >> 4; z <= (at.getZ() + radius) >> 4; z++) {
                level.setChunkForced(x, z, forced);
            }
        }
    }

    /** The marauders are tough in their own ways, and a hexer's hex hurts, weakens and slows. */
    public static void raidersHaveStatsAndHex(GameTestHelper helper) {
        var marauder = helper.spawnWithNoFreeWill(com.magicboom.entity.ModEntities.MARAUDER.get(), 2.5F, 2.0F, 2.5F);
        var hexer = helper.spawnWithNoFreeWill(com.magicboom.entity.ModEntities.HEXER.get(), 4.5F, 2.0F, 2.5F);
        var warlord = helper.spawnWithNoFreeWill(com.magicboom.entity.ModEntities.WARLORD.get(), 6.5F, 2.0F, 2.5F);
        expect(helper, marauder.getMaxHealth() == 24.0F && hexer.getMaxHealth() == 18.0F && warlord.getMaxHealth() == 70.0F, "raider health");
        expect(helper, warlord.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) == 8.0, "a warlord hits for 8");
        var cow = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, 4.5F, 2.0F, 5.5F);
        float before = cow.getHealth();
        hexer.hex(cow);
        expect(helper, cow.getHealth() < before, "the hex hurts");
        expect(helper, cow.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS) && cow.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN),
                "the hex weakens and slows");
        var ally = helper.spawnWithNoFreeWill(com.magicboom.entity.ModEntities.MARAUDER.get(), 7.5F, 2.0F, 2.5F);
        warlord.warCry();
        expect(helper, ally.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST), "the war cry strengthens raiders near the warlord");
        var plains = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME)
                .getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
        expect(helper, plains.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER).unwrap().stream()
                .anyMatch(spawn -> spawn.type == com.magicboom.entity.ModEntities.HEXER.get()), "hexers walk the overworld");
        // A school placed with the old storage: the chest comes out from under the barrel, contents kept.
        var site = com.magicboom.world.SchoolSite.of(com.magicboom.spell.SpellSchool.ARCANUM).orElseThrow();
        var upper = helper.getLevel().getStructureManager().getOrCreate(site.template())
                .filterBlocks(site.origin(), new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), Blocks.CHEST)
                .stream().filter(info -> info.nbt() != null).toList();
        var far = upper.stream().map(info -> info.pos()).toList();
        far.forEach(pos -> helper.getLevel().getChunk(pos));
        var top = far.get(0);
        for (var pos : far) {
            var template = helper.getLevel().getStructureManager().getOrCreate(site.template());
            if (template.filterBlocks(site.origin(), new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), Blocks.BARREL)
                    .stream().anyMatch(info -> info.pos().equals(pos.below()))) {
                top = pos;
                break;
            }
        }
        helper.getLevel().setBlockAndUpdate(top.below(), Blocks.CHEST.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(top, Blocks.BARREL.defaultBlockState());
        ((net.minecraft.world.Container) helper.getLevel().getBlockEntity(top.below())).setItem(0, new net.minecraft.world.item.ItemStack(Items.DIAMOND));
        com.magicboom.world.SchoolSites.restock(helper.getLevel(), site);
        expect(helper, helper.getLevel().getBlockState(top).is(Blocks.CHEST) && helper.getLevel().getBlockState(top.below()).is(Blocks.BARREL),
                "the chest stands on the barrel");
        expect(helper, ((net.minecraft.world.Container) helper.getLevel().getBlockEntity(top)).getItem(0).is(Items.DIAMOND), "what was in the chest stays in it");
        helper.getLevel().setBlockAndUpdate(top, Blocks.AIR.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(top.below(), Blocks.AIR.defaultBlockState());
        // Each lair's template loads its boss, with the size, health and loot written into it.
        // The chimera's egg between four end crystals brings the beast back.
        var eggAt = helper.absolutePos(new net.minecraft.core.BlockPos(4, 2, 4));
        var egg = com.magicboom.block.ModBlocks.CHIMERA_EGG.get();
        // Over a torch with air under it, the egg falls and comes loose as an item.
        var perch = eggAt.above(3);
        helper.getLevel().setBlockAndUpdate(eggAt.below(), Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(eggAt, Blocks.TORCH.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(perch, egg.defaultBlockState());
        expect(helper, egg.defaultBlockState().getDestroySpeed(helper.getLevel(), perch) < 0, "the egg cannot be mined");
        helper.getLevel().getBlockState(perch).tick(helper.getLevel(), perch, helper.getLevel().getRandom());
        var falling = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.FallingBlockEntity.class,
                new net.minecraft.world.phys.AABB(perch).inflate(1));
        expect(helper, helper.getLevel().getBlockState(perch).isAir() && falling.size() == 1, "the egg falls");
        for (int step = 0; step < 40 && falling.get(0).isAlive(); step++) {
            falling.get(0).tick();
        }
        var dropped = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(eggAt).inflate(1), item -> item.getItem().is(com.magicboom.item.ModItems.CHIMERA_EGG.get()));
        expect(helper, !dropped.isEmpty(), "the torch turns the falling egg into an item");
        dropped.forEach(net.minecraft.world.entity.Entity::discard);
        helper.getLevel().setBlockAndUpdate(eggAt, egg.defaultBlockState());
        for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            var at = eggAt.relative(side, 3);
            helper.getLevel().addFreshEntity(new net.minecraft.world.entity.boss.enderdragon.EndCrystal(
                    helper.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5));
        }
        for (int step = 0; step < 21; step++) {
            helper.getLevel().getBlockState(eggAt).tick(helper.getLevel(), eggAt, helper.getLevel().getRandom());
        }
        var woken = helper.getLevel().getEntitiesOfClass(com.magicboom.entity.PrimordialChimera.class,
                new net.minecraft.world.phys.AABB(eggAt).inflate(2));
        expect(helper, helper.getLevel().getBlockState(eggAt).isAir() && woken.size() == 1, "the egg hatches the chimera");
        woken.forEach(net.minecraft.world.entity.Entity::discard);
        for (String lair : new String[] {"golem_ruin", "dragon_roost", "beast_den", "chimera_citadel"}) {
            var template = helper.getLevel().getStructureManager().get(com.magicboom.MagicBoom.id(lair)).orElseThrow();
            var saved = template.save(new net.minecraft.nbt.CompoundTag()).getList("entities", 10).getCompound(0).getCompound("nbt");
            var made = net.minecraft.world.entity.EntityType.create(saved, helper.getLevel()).orElseThrow();
            expect(helper, made instanceof com.magicboom.entity.LairBoss boss && boss.getMaxHealth() >= 350.0F, lair + " holds its boss");
            // Every skill can be used without a hitch, and the boss drops its own loot.
            var lairBoss = (com.magicboom.entity.LairBoss) made;
            lairBoss.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5)));
            // The treasure is shut while the boss lives.
            var chestAt = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
            helper.getLevel().setBlockAndUpdate(chestAt, Blocks.CHEST.defaultBlockState());
            ((net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) helper.getLevel().getBlockEntity(chestAt))
                    .setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                            com.magicboom.MagicBoom.id("chests/boss_lair")));
            helper.getLevel().addFreshEntity(lairBoss);
            expect(helper, com.magicboom.world.LairChests.locked(helper.getLevel(), chestAt), lair + " keeps its chest shut");
            expect(helper, com.magicboom.world.LairChests.guarded(helper.getLevel(), chestAt.below()), lair + " keeps the floor under it");
            helper.getLevel().explode(null, chestAt.getX() + 1.5, chestAt.getY() + 0.5, chestAt.getZ() + 0.5, 2.0F,
                    net.minecraft.world.level.Level.ExplosionInteraction.TNT);
            expect(helper, helper.getLevel().getBlockState(chestAt).is(Blocks.CHEST), lair + " keeps its chest through a blast");
            lairBoss.discard();
            expect(helper, !com.magicboom.world.LairChests.locked(helper.getLevel(), chestAt), lair + " opens its chest once the boss is gone");
            helper.getLevel().setBlockAndUpdate(chestAt, Blocks.AIR.defaultBlockState());
            var prey = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, 4, 2, 4);
            for (int skill = 0; skill < lairBoss.skillCount(); skill++) {
                lairBoss.useSkill(skill, java.util.List.of(prey));
            }
            prey.discard();
            helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, lairBoss.getBoundingBox().inflate(8),
                    mob -> mob.getType() == com.magicboom.entity.ModEntities.RUNE_CONSTRUCT.get()
                            || mob.getType() == com.magicboom.entity.ModEntities.THORN_BEAST.get())
                    .forEach(net.minecraft.world.entity.Entity::discard);
            expect(helper, helper.getLevel().getServer().reloadableRegistries().getLootTable(lairBoss.getLootTable())
                    != net.minecraft.world.level.storage.loot.LootTable.EMPTY, lair + " drops its own loot");
            expect(helper, helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                    .containsKey(com.magicboom.MagicBoom.id(lair)), lair + " is a structure");
        }
        helper.succeed();
    }

    /** The camp and the village build without error: the camp has its fire, chest and guards; the village its roads, wall, lamps and stalls. */
    public static void campAndVillageBuild(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(4000, 100, 4000));
        BlockPos campGround = new BlockPos(base.getX(), 100, base.getZ());
        forceChunks(level, base, 120, true);
        placePiece(level, new com.magicboom.world.MarauderCampPiece(campGround, 12345L), campGround);
        expect(helper, level.getBlockState(campGround.above()).is(Blocks.SOUL_CAMPFIRE), "the camp has its fire");
        boolean chest = false;
        for (int dx = -3; dx <= 3 && !chest; dx++) {
            for (int dz = -12; dz <= -4 && !chest; dz++) {
                chest = level.getBlockState(campGround.offset(dx, 1, dz)).is(Blocks.CHEST);
            }
        }
        expect(helper, chest, "the warlord's tent holds a chest");
        var box = new net.minecraft.world.phys.AABB(campGround).inflate(15, 12, 15);
        expect(helper, !level.getEntitiesOfClass(com.magicboom.entity.DreadRaider.Warlord.class, box).isEmpty(), "a warlord guards the camp");
        expect(helper, level.getEntitiesOfClass(com.magicboom.entity.DreadRaider.Marauder.class, box).size() >= 2, "two marauders sit at the fire");
        expect(helper, !level.getEntitiesOfClass(com.magicboom.entity.DreadRaider.Hexer.class, box).isEmpty(), "a hexer watches from the tower");
        // One village of each size, side by side: each builds with its quest board, lamp posts, low wall, and a wizard for every house and the square.
        int spot = 0;
        var wizardChecks = new java.util.ArrayList<Runnable>();
        for (var size : com.magicboom.world.WizardVillageLayout.Size.values()) {
            long seed = 1;
            while (com.magicboom.world.WizardVillageLayout.roll(seed).size() != size) {
                seed++;
            }
            var layout = com.magicboom.world.WizardVillageLayout.roll(seed);
            BlockPos villageGround = new BlockPos(base.getX() + 100 + 90 * spot++, 100, base.getZ());
            forceChunks(level, villageGround, 50, true);
            placePiece(level, new com.magicboom.world.WizardVillagePiece(villageGround, seed), villageGround);
            expect(helper, level.getBlockState(villageGround.offset(-1, 1, 0)).is(com.magicboom.block.ModBlocks.QUEST_BOARD.get()), size + " village keeps its quest board");
            int lamps = 0;
            int walls = 0;
            int soil = 0;
            int gates = 0;
            int r = layout.radius();
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    lamps += level.getBlockState(villageGround.offset(dx, 3, dz)).is(Blocks.SOUL_LANTERN) ? 1 : 0;
                    walls += level.getBlockState(villageGround.offset(dx, 1, dz)).is(Blocks.COBBLESTONE_WALL) ? 1 : 0;
                    soil += level.getBlockState(villageGround.offset(dx, 0, dz)).is(Blocks.FARMLAND) ? 1 : 0;
                    gates += level.getBlockState(villageGround.offset(dx, 1, dz)).is(Blocks.DARK_OAK_FENCE_GATE) ? 1 : 0;
                }
            }
            expect(helper, lamps >= 3, size + " village has lamp posts, not " + lamps);
            expect(helper, soil >= 24, size + " village has a field, " + soil + " farmland");
            expect(helper, gates >= 1, size + " village has an animal pen");
            expect(helper, walls >= 8, size + " village has its low wall, not " + walls);
            // Entities in far chunks become visible a few ticks after placing, so wizards are counted later.
            var villageBox = new net.minecraft.world.phys.AABB(villageGround).inflate(r + 2, 12, r + 2);
            wizardChecks.add(() -> {
                int wizards = level.getEntitiesOfClass(com.magicboom.npc.WizardVillagerEntity.class, villageBox).size();
                expect(helper, wizards == layout.houses().size() + 1, size + " village has " + wizards + " wizards for " + layout.houses().size() + " houses");
            });
        }
        // The guards and wizards stay in the world after the test; clear them so they never meet another test.
        level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(base).inflate(500, 40, 100)).forEach(net.minecraft.world.entity.Entity::discard);
        forceChunks(level, base, 120, false);
        for (int k = 0; k < spot; k++) {
            forceChunks(level, new BlockPos(base.getX() + 100 + 90 * k, 100, base.getZ()), 50, false);
        }
        helper.succeedWhen(() -> wizardChecks.forEach(Runnable::run));
    }

    /** A raid runs three waves, each rallying to the village, and ends when the last falls. */
    public static void raidRunsThreeWaves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(4000, 100, 4200));
        BlockPos center = new BlockPos(base.getX(), 100, base.getZ());
        forceChunks(level, center, 60, true);
        for (int dx = -45; dx <= 45; dx++) {
            for (int dz = -45; dz <= 45; dz++) {
                level.setBlock(center.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 2);
                for (int up = 0; up < 6; up++) {
                    level.setBlock(center.offset(dx, up, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        // Entity sections of far chunks load a while after forcing; raiders spawned before that are not counted.
        helper.runAfterDelay(40, () -> {
            com.magicboom.world.VillageRaids.clear();
            var box = new net.minecraft.world.phys.AABB(center).inflate(50, 10, 50);
            int[][] expected = {{3, 0, 0}, {3, 2, 0}, {4, 2, 1}};
            // Two wizards stand in the village; only a marauder can hurt them.
        
            var wizards = new java.util.ArrayList<com.magicboom.npc.WizardVillagerEntity>();
            for (int i = 0; i < 2; i++) {
                var wizard = com.magicboom.entity.ModEntities.WIZARD_VILLAGER.get().create(level);
                wizard.setRole(com.magicboom.npc.WizardRole.ALCHEMIST);
                wizard.moveTo(center.getX() + 2.5 + i * 2, center.getY(), center.getZ() + 0.5);
                level.addFreshEntity(wizard);
                wizards.add(wizard);
            }
            expect(helper, !wizards.get(0).hurt(level.damageSources().generic(), 5.0F), "only a raider can hurt a wizard");
            net.minecraft.server.level.ServerPlayer hero = helper.makeMockServerPlayerInLevel();
            hero.moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
            com.magicboom.world.VillageRaids.start(level, center, 18, level.getGameTime());
            var killer = level.getEntitiesOfClass(com.magicboom.entity.DreadRaider.class, box).get(0);
            wizards.forEach(wizard -> expect(helper, wizard.hurt(level.damageSources().mobAttack(killer), 100.0F), "a raider can kill a wizard"));
            for (int wave = 1; wave <= 3; wave++) {
                expect(helper, com.magicboom.world.VillageRaids.waveAt(center) == wave, "wave " + wave + " is on");
                var raiders = level.getEntitiesOfClass(com.magicboom.entity.DreadRaider.class, box, net.minecraft.world.entity.LivingEntity::isAlive);
                int want = expected[wave - 1][0] + expected[wave - 1][1] + expected[wave - 1][2];
                // The raid's own count: a far chunk's entity query can miss a raider for a few ticks.
                int brought = com.magicboom.world.VillageRaids.spawnedAt(center);
                expect(helper, brought == want, "wave " + wave + " has " + want + " raiders, not " + brought);
                expect(helper, raiders.stream().allMatch(r -> center.equals(r.rally())), "every raider rallies to the village");
                expect(helper, com.magicboom.world.VillageRaids.underSiege(center), "the village is under siege");
                raiders.forEach(r -> r.kill());
                boolean over = com.magicboom.world.VillageRaids.tickRaidAt(level, center);
                over = com.magicboom.world.VillageRaids.tickRaidAt(level, center);
                expect(helper, over == (wave == 3), "the raid is over only after wave 3");
            }
            expect(helper, !com.magicboom.world.VillageRaids.underSiege(center), "the siege is lifted");
            expect(helper, level.getEntitiesOfClass(com.magicboom.npc.WizardVillagerEntity.class, box).stream().filter(net.minecraft.world.entity.LivingEntity::isAlive).count() == 0,
                    "the dead stay dead");
            expect(helper, hero.getInventory().items.stream().anyMatch(i -> i.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)), "the raid's reward is a totem of undying");
            expect(helper, hero.getInventory().items.stream().anyMatch(i -> i.getItem() instanceof com.magicboom.wand.WandItem), "and a random wand");
            var seller = com.magicboom.entity.ModEntities.WIZARD_VILLAGER.get().create(level);
            seller.setRole(com.magicboom.npc.WizardRole.ALCHEMIST);
            var offer = seller.getOffers().get(0);
            seller.discountFor(hero);
            expect(helper, offer.getCostA().getCount() < Math.max(2, offer.getBaseCostA().getCount()) && offer.getSpecialPriceDiff() < 0, "a rescuer pays less");
            com.magicboom.world.VillageRaids.clear();
            level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box).forEach(net.minecraft.world.entity.Entity::discard);
            forceChunks(level, center, 60, false);
            helper.succeed();
        });
    }

    /** The pools are water to swim in, a bucket takes them, and each color does its own thing. */
    public static void poolsAreSwimmableAndBucketed(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.setBlock(pos.offset(dx, -1, dz), Blocks.STONE);
                for (int up = 0; up < 3; up++) {
                    helper.setBlock(pos.offset(dx, up, dz), dx == 0 && dz == 0 ? ModBlocks.LIFE_POOL.get() : Blocks.STONE);
                }
            }
        }
        // The vanilla bucket takes it by right-click, as it takes water.
        net.minecraft.server.level.ServerPlayer dipper = helper.makeMockServerPlayerInLevel();
        BlockPos top = helper.absolutePos(pos.above(2));
        dipper.moveTo(top.getX() + 0.5, top.getY() + 1.0, top.getZ() + 0.5, 0.0F, 90.0F);
        dipper.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BUCKET));
        var used = net.minecraft.world.item.Items.BUCKET.use(helper.getLevel(), dipper, net.minecraft.world.InteractionHand.MAIN_HAND);
        var lifeBucket = com.magicboom.block.ModFluids.BUCKETS.get(com.magicboom.block.PoolKind.LIFE).get();
        expect(helper, used.getResult().consumesAction() && (used.getObject().is(lifeBucket)
                || dipper.getInventory().contains(new net.minecraft.world.item.ItemStack(lifeBucket))), "a vanilla bucket scoops the pool: " + used.getResult());
        helper.setBlock(pos.above(2), ModBlocks.LIFE_POOL.get());
        var cow = helper.spawn(net.minecraft.world.entity.EntityType.COW, pos);
        net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setHealth(10.0F);
        ((com.magicboom.block.ManaPoolBlock) ModBlocks.LIFE_POOL.get()).soak(player);
        expect(helper, player.getHealth() == 11.0F, "the green pool heals");
        player.getFoodData().setFoodLevel(10);
        ((com.magicboom.block.ManaPoolBlock) ModBlocks.TIDE_POOL.get()).soak(player);
        expect(helper, player.getFoodData().getFoodLevel() == 11, "the blue pool feeds");
        double bottom = cow.getY();
        // A cow's float goal only lifts it off the bottom in a liquid that can be swum in (water tag, or NeoForge's fluid type).
        helper.runAfterDelay(40, () -> {
            expect(helper, cow.getY() > bottom + 0.5, "the cow swims up, it is at " + (cow.getY() - bottom));
            cow.discard();
            BlockPos at = helper.absolutePos(pos);
            var state = helper.getLevel().getBlockState(at);
            var taken = ((net.minecraft.world.level.block.BucketPickup) state.getBlock()).pickupBlock(null, helper.getLevel(), at, state);
            expect(helper, taken.is(com.magicboom.block.ModFluids.BUCKETS.get(com.magicboom.block.PoolKind.LIFE).get()), "a bucket takes it, got " + taken);
            helper.succeed();
        });
    }

    /** Crying obsidian in the iron golem's shape under a jack o'lantern wakes a magic golem. */
    public static void cryingObsidianWakesAGolem(GameTestHelper helper) {
        BlockPos feet = new BlockPos(2, 2, 2);
        helper.setBlock(feet.below(), Blocks.STONE);
        for (BlockPos part : new BlockPos[] {feet, feet.above(), feet.above().east(), feet.above().west()}) {
            helper.setBlock(part, Blocks.CRYING_OBSIDIAN);
        }
        helper.setBlock(feet.above(2), Blocks.JACK_O_LANTERN);
        helper.assertBlockPresent(Blocks.AIR, feet);
        helper.assertEntityPresent(com.magicboom.entity.ModEntities.MAGIC_GOLEM.get());
        helper.killAllEntities();
        helper.succeed();
    }

    /** A wizard runs from a marauder. */
    public static void wizardsRunFromRaiders(GameTestHelper helper) {
        for (int x = 0; x <= 14; x++) {
            for (int z = 0; z <= 6; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        var wizard = helper.spawn(com.magicboom.entity.ModEntities.WIZARD_VILLAGER.get(), new BlockPos(4, 2, 3));
        var raider = helper.spawn(com.magicboom.entity.ModEntities.MARAUDER.get(), new BlockPos(1, 2, 3));
        raider.setNoAi(true);
        double before = wizard.distanceTo(raider);
        helper.succeedWhen(() -> {
            expect(helper, wizard.distanceTo(raider) > before + 1.0, "the wizard runs, " + wizard.distanceTo(raider));
            raider.discard();
            wizard.discard();
        });
    }

    /** A raider sent to a village picks its wizard as a target on its own. */
    public static void raidersHuntWizards(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            helper.setBlock(new BlockPos(x, 1, 1), Blocks.STONE);
        }
        var wizard = helper.spawn(com.magicboom.entity.ModEntities.WIZARD_VILLAGER.get(), new BlockPos(1, 2, 1));
        var raider = helper.spawn(com.magicboom.entity.ModEntities.MARAUDER.get(), new BlockPos(4, 2, 1));
        raider.setRally(wizard.blockPosition());
        helper.succeedWhen(() -> {
            expect(helper, raider.getTarget() == wizard, "the raider goes for the wizard");
            raider.discard();
            wizard.discard();
        });
    }

    /** When the players fall the raid ends, and the wizards it killed come back. */
    public static void raidEndsWhenPlayersFall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(4000, 100, 4400));
        BlockPos center = new BlockPos(base.getX(), 100, base.getZ());
        forceChunks(level, center, 60, true);
        for (int dx = -45; dx <= 45; dx++) {
            for (int dz = -45; dz <= 45; dz++) {
                level.setBlock(center.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 2);
                for (int up = 0; up < 6; up++) {
                    level.setBlock(center.offset(dx, up, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        com.magicboom.world.VillageRaids.clear();
        net.minecraft.server.level.ServerPlayer hero = helper.makeMockServerPlayerInLevel();
        hero.moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
        long now = level.getGameTime();
        com.magicboom.world.VillageRaids.start(level, center, 18, now);
        expect(helper, !com.magicboom.world.VillageRaids.tickRaidAt(level, center, now + 20), "a raid with a player standing goes on");
        hero.kill();
        expect(helper, !com.magicboom.world.VillageRaids.tickRaidAt(level, center, now + 40), "a moment after the fall it still goes on");
        expect(helper, com.magicboom.world.VillageRaids.tickRaidAt(level, center, now + 100), "the raid ends when the players have fallen");
        expect(helper, !com.magicboom.world.VillageRaids.underSiege(center), "and the siege is lifted");
        level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(center).inflate(50, 10, 50)).forEach(net.minecraft.world.entity.Entity::discard);
        forceChunks(level, center, 60, false);
        com.magicboom.world.VillageRaids.clear();
        helper.succeed();
    }

    /** Killing a camp's warlord leaves the omen on the killer; a raid's warlord does not. */
    public static void warlordDeathLeavesOmen(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
        var warlord = helper.spawnWithNoFreeWill(com.magicboom.entity.ModEntities.WARLORD.get(), 3.5F, 2.0F, 3.5F);
        expect(helper, !com.magicboom.world.VillageRaids.hasOmen(player), "no omen yet");
        warlord.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        expect(helper, com.magicboom.world.VillageRaids.hasOmen(player), "the camp's warlord leaves the omen");
        com.magicboom.world.VillageRaids.clear();
        var sent = helper.spawnWithNoFreeWill(com.magicboom.entity.ModEntities.WARLORD.get(), 5.5F, 2.0F, 3.5F);
        sent.setRally(helper.absolutePos(new BlockPos(1, 1, 1)));
        sent.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        expect(helper, !com.magicboom.world.VillageRaids.hasOmen(player), "a raid's warlord leaves no omen");
        helper.succeed();
    }

    public static void marauderCampStructureLoads(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        expect(helper, registries.registryOrThrow(Registries.STRUCTURE).get(MagicBoom.id("marauder_camp")) instanceof com.magicboom.world.MarauderCampStructure,
                "the marauder_camp structure did not load");
        expect(helper, registries.registryOrThrow(Registries.STRUCTURE_SET).get(MagicBoom.id("marauder_camps")) != null, "the marauder_camps set did not load");
        helper.succeed();
    }

    /** Each forest stalker's hit leaves its curse on a player; the reaver heals; the warden is the toughest. */
    public static void forestStalkersCurseTheirVictims(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2.0, 1.5)));
        var lurker = helper.spawnWithNoFreeWill(com.magicboom.entity.ModEntities.LURKER.get(), 3.5F, 2.0F, 3.5F);
        var reaver = helper.spawnWithNoFreeWill(com.magicboom.entity.ModEntities.REAVER.get(), 3.5F, 2.0F, 3.5F);
        var phantom = helper.spawnWithNoFreeWill(com.magicboom.entity.ModEntities.PHANTOM.get(), 3.5F, 2.0F, 3.5F);
        var warden = helper.spawnWithNoFreeWill(com.magicboom.entity.ModEntities.RUIN_WARDEN.get(), 3.5F, 2.0F, 3.5F);
        // Players are untouchable for a short while after they join.
        helper.runAfterDelay(com.magicboom.gametest.MagicBoomGameTests.SPAWN_PROTECTION_TICKS, () -> {
            lurker.doHurtTarget(player);
            expect(helper, player.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS), "the lurker's hit darkens");
            player.invulnerableTime = 0;
            phantom.doHurtTarget(player);
            expect(helper, player.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "the phantom's hit slows");
            player.invulnerableTime = 0;
            warden.doHurtTarget(player);
            expect(helper, player.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "the warden's hit weakens");
            player.invulnerableTime = 0;
            reaver.setHealth(5.0F);
            reaver.doHurtTarget(player);
            expect(helper, reaver.getHealth() > 5.0F, "the reaver heals by what it deals, health " + reaver.getHealth());
            expect(helper, warden.getMaxHealth() > reaver.getMaxHealth() && warden.getMaxHealth() > lurker.getMaxHealth()
                    && warden.getMaxHealth() > phantom.getMaxHealth(), "the warden is the toughest");
            helper.succeed();
        });
    }

    /** The advancements follow the player's state: spells learned, schools discovered and mastered. */
    public static void advancementsFollowThePlayersState(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        expect(helper, !com.magicboom.progression.ModAdvancements.earned(player).contains("scholar"), "a new player has not discovered a school");
        PlayerDataStore.discover(player.serverLevel(), player.getUUID(), com.magicboom.spell.SpellSchool.ARCANUM);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), com.magicboom.spell.SpellSchool.TERRA,
                new com.magicboom.quest.QuestProgress(com.magicboom.quest.QuestStage.MASTERED, 0, 0));
        PlayerDataStore.setForbiddenPoints(player.serverLevel(), player.getUUID(), 8);
        List<String> earned = com.magicboom.progression.ModAdvancements.earned(player);
        expect(helper, earned.contains("scholar") && earned.contains("master_terra") && earned.contains("marked") && earned.contains("forbidden_fruit"),
                "state earned " + earned);
        expect(helper, !earned.contains("grandmaster") && !earned.contains("cartographer") && !earned.contains("master_aer"), "not too many: " + earned);
        for (String name : List.of("root", "beyond_the_veil", "grandmaster", "master_umbra", "marked")) {
            expect(helper, helper.getLevel().getServer().getAdvancements().get(com.magicboom.MagicBoom.id(name)) != null, "the advancement " + name + " is not loaded");
        }
        leave(player);
        helper.succeed();
    }

    /** The training dummy outlives any hit, and a picked up one is the item that placed it. */
    public static void trainingDummyStands(GameTestHelper helper) {
        var dummy = helper.spawn(com.magicboom.entity.ModEntities.TRAINING_DUMMY.get(), new net.minecraft.core.BlockPos(1, 2, 1));
        dummy.hurt(helper.getLevel().damageSources().magic(), 1000.0F);
        expect(helper, dummy.getHealth() == dummy.getMaxHealth(), "the dummy lost health");
        var item = dummy.getPickResult();
        expect(helper, item != null && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).getPath()
                .equals("training_dummy"), "the dummy does not give its item back");
        helper.succeed();
    }

    /** Every spell, creature and dread block has a sound of its own, with its file, and the guide book names no command. */
    public static void everythingHasItsOwnSound(GameTestHelper helper) {
        java.util.function.Predicate<String> hasFile = key -> ModSoundsProbe.hasFile(key);
        for (com.magicboom.spell.Spell spell : com.magicboom.spell.SpellRegistry.INSTANCE.all()) {
            String key = "spell." + spell.id().getPath();
            expect(helper, com.magicboom.entity.ModSounds.get(key) != null && hasFile.test(key), "the spell has no sound: " + key);
        }
        for (var type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
            var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!id.getNamespace().equals(MagicBoom.MOD_ID) || id.getPath().startsWith("spell_")) {
                continue;
            }
            for (String kind : new String[] {"ambient", "hurt", "death"}) {
                String key = "entity." + id.getPath() + "." + kind;
                expect(helper, com.magicboom.entity.ModSounds.get(key) != null && hasFile.test(key), "the creature has no sound: " + key);
            }
        }
        for (String key : new String[] {"block.dread_sand.step", "block.dread_wood.break", "interact.altar", "portal.ambient", "portal.arrive", "quest.complete", "school.discover"}) {
            expect(helper, com.magicboom.entity.ModSounds.get(key) != null && hasFile.test(key), "no sound: " + key);
        }
        String page = net.minecraft.network.chat.Component.translatable("book.magicboom.guide.page3").getString();
        expect(helper, !page.contains("/magicboom"), "the guide book names a command");
        helper.succeed();
    }

    private static final class ModSoundsProbe {
        static boolean hasFile(String key) {
            return ModSoundsProbe.class.getResource("/assets/" + MagicBoom.MOD_ID + "/sounds/" + key.replace('.', '/') + ".ogg") != null;
        }
    }

    /** A fight's creature is hurt only by spells of the arena's school; and wands and books take Potency and Swiftness. */
    public static void arenaCreaturesTakeOnlyTheirSchoolsSpells(GameTestHelper helper) {
        com.magicboom.arena.ArenaSite arena = standInArena(helper);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = MagicBoomGameTests.casterAt(helper, 20.5, 12.5, 0.0F);
        com.magicboom.arena.ArenaService.start(player, arena);
        com.magicboom.arena.ArenaService.tick(level, arena, level.getGameTime());
        net.minecraft.world.entity.Mob target = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, arena.area(),
                mob -> com.magicboom.arena.ArenaService.belongsTo(mob, arena)).get(0);
        target.invulnerableTime = 0;
        expect(helper, !target.hurt(level.damageSources().playerAttack(player), 1.0F), "a blow hurt an arena creature");
        com.magicboom.spell.SpellSchool other = arena.school() == com.magicboom.spell.SpellSchool.TERRA
                ? com.magicboom.spell.SpellSchool.AER : com.magicboom.spell.SpellSchool.TERRA;
        expect(helper, !com.magicboom.spell.effect.SpellDamage.during(other,
                () -> target.hurt(com.magicboom.spell.effect.SpellDamage.spell(level, player, player), 1.0F)), "another school's spell hurt it");
        expect(helper, com.magicboom.spell.effect.SpellDamage.during(arena.school(),
                () -> target.hurt(com.magicboom.spell.effect.SpellDamage.spell(level, player, player), 1.0F)), "its own school's spell did not hurt it");
        target.discard();
        helper.succeed();
    }

    public static void wandsAndBooksTakeEnchantments(GameTestHelper helper) {
        ServerPlayer player = MagicBoomGameTests.casterAt(helper, 2.5, 2.5, 0.0F);
        var wand = new net.minecraft.world.item.ItemStack(com.magicboom.item.ModItems.WANDS.get(0).get());
        var book = new net.minecraft.world.item.ItemStack(com.magicboom.item.ModItems.COAL_SPELL_BOOK.get());
        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        for (var stack : java.util.List.of(wand, book)) {
            expect(helper, stack.isEnchantable() && stack.getItem().getEnchantmentValue() > 0, "not enchantable: " + stack);
            for (var key : java.util.List.of(com.magicboom.spell.CastEnchants.POTENCY, com.magicboom.spell.CastEnchants.SWIFTNESS)) {
                expect(helper, enchantments.getOrThrow(key).value().isSupportedItem(stack), key + " does not fit " + stack);
            }
            stack.enchant(enchantments.getOrThrow(com.magicboom.spell.CastEnchants.POTENCY), 2);
            stack.enchant(enchantments.getOrThrow(com.magicboom.spell.CastEnchants.SWIFTNESS), 3);
            expect(helper, Math.abs(com.magicboom.spell.CastEnchants.power(player, stack) - 1.2) < 1.0E-9, "Potency II is not +20% power");
            expect(helper, Math.abs(com.magicboom.spell.CastEnchants.cooldown(player, stack) - 0.76) < 1.0E-9, "Swiftness III is not -24% cooldown");
        }
        helper.succeed();
    }

    /** A school's realm is painted round it, and the Magic Boom creative page exists. */
    public static void realmBiomeIsPaintedRoundASchool(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(2, 2, 2));
        var ember = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, MagicBoom.id(
                com.magicboom.world.RealmBiomes.realm(com.magicboom.spell.SpellSchool.IGNIS)));
        expect(helper, com.magicboom.world.RealmBiomes.paint(level, center, 24, -64, ember) > 0, "nothing was painted");
        expect(helper, level.getBiome(center).is(ember), "the center is not the school's realm");
        expect(helper, level.getBiome(center.offset(16, 0, 0)).is(ember), "16 blocks off is not the realm");
        expect(helper, !level.getBiome(center.offset(60, 0, 0)).is(ember), "the realm spilled far past its radius");
        expect(helper, net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(MagicBoom.id("main")), "no Magic Boom creative page");
        helper.succeed();
    }

    /** A portal's arrival platform: a floor, a return portal, the Guardian, and a chest with a compass pointing at the Arcanum school. */
    public static void arrivalPlatformHoldsTheCompassChest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(12, 2, 12));
        com.magicboom.world.RegnumArrivals.build(level, center);
        com.magicboom.world.RegnumArrivals.giveCompassChest(level, center);
        expect(helper, level.getBlockState(center).is(Blocks.POLISHED_BLACKSTONE_BRICKS), "the platform floor");
        PortalFrame.Frame gate = com.magicboom.world.RegnumArrivals.gate(center);
        expect(helper, gate.interior().stream().allMatch(pos -> level.getBlockState(pos).is(ModBlocks.REGNUM_PORTAL.get())), "the return portal is open");
        expect(helper, !level.getEntitiesOfClass(com.magicboom.npc.IslandGuardianEntity.class, new net.minecraft.world.phys.AABB(center).inflate(8)).isEmpty(),
                "the Island Guardian stands on the platform");
        net.minecraft.world.Container chest = (net.minecraft.world.Container) level.getBlockEntity(center.offset(-3, 1, 2));
        net.minecraft.world.item.ItemStack compass = chest.getItem(13);
        expect(helper, compass.is(net.minecraft.world.item.Items.COMPASS), "the chest holds a compass");
        expect(helper, chest.getItem(11).is(net.minecraft.world.item.Items.WRITTEN_BOOK), "the chest holds the guide book");
        var tracker = compass.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
        expect(helper, tracker != null && tracker.target().isPresent()
                        && tracker.target().get().pos().equals(com.magicboom.world.SchoolSite.ARCANUM.center())
                        && tracker.target().get().dimension().equals(com.magicboom.world.RegnumHub.REGNUM),
                "the compass does not point at the Arcanum school in the Regnum");
        level.getEntitiesOfClass(com.magicboom.npc.IslandGuardianEntity.class, new net.minecraft.world.phys.AABB(center).inflate(8))
                .forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    /** The Regnum's ground: its biome spawns only the mod's creatures, its village and pool load, and the pool's mana rule holds. */
    public static void regnumGroundLoads(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var biome = registries.registryOrThrow(Registries.BIOME).get(MagicBoom.id("dread_depths"));
        expect(helper, biome != null, "the dread_depths biome did not load");
        var monsters = biome.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER).unwrap();
        expect(helper, !monsters.isEmpty(), "the ground spawns nothing");
        for (var spawn : monsters) {
            expect(helper, MagicBoom.MOD_ID.equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(spawn.type).getNamespace()),
                    "the ground spawns a creature that is not the mod's: " + spawn.type);
        }
        expect(helper, registries.registryOrThrow(Registries.STRUCTURE).get(MagicBoom.id("wizard_village")) instanceof com.magicboom.world.WizardVillageStructure,
                "the wizard_village structure did not load");
        expect(helper, registries.registryOrThrow(Registries.STRUCTURE_SET).get(MagicBoom.id("wizard_villages")) != null,
                "the wizard_villages structure set did not load");
        expect(helper, registries.registryOrThrow(Registries.PLACED_FEATURE).get(MagicBoom.id("mana_lake")) != null, "the mana lake did not load");
        for (String forest : new String[] {"black_forest", "blood_forest", "ghost_forest"}) {
            var woods = registries.registryOrThrow(Registries.BIOME).get(MagicBoom.id(forest));
            expect(helper, woods != null, "the biome " + forest + " did not load");
            for (var spawn : woods.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER).unwrap()) {
                expect(helper, MagicBoom.MOD_ID.equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(spawn.type).getNamespace()),
                        forest + " spawns a creature that is not the mod's: " + spawn.type);
            }
        }
        expect(helper, registries.registryOrThrow(Registries.STRUCTURE).get(MagicBoom.id("cave_ruin")) instanceof com.magicboom.world.CaveRuinStructure,
                "the cave_ruin structure did not load");
        for (String wood : com.magicboom.plant.ModDreadwood.WOODS) {
            expect(helper, registries.registryOrThrow(Registries.CONFIGURED_FEATURE).get(MagicBoom.id(wood + "_tree")) != null, wood + " has no tree");
            expect(helper, com.magicboom.plant.ModDreadwood.log(wood).defaultBlockState().is(net.minecraft.tags.BlockTags.LOGS), wood + " logs are not logs");
            expect(helper, com.magicboom.plant.ModDreadwood.leaves(wood).defaultBlockState().is(net.minecraft.tags.BlockTags.LEAVES), wood + " leaves are not leaves");
        }
        expect(helper, com.magicboom.entity.ModEntities.WIZARD_VILLAGER.get() != null, "no wizard villager");
        expect(helper, registries.registryOrThrow(Registries.STRUCTURE).get(MagicBoom.id("ascent_pylon")) instanceof com.magicboom.world.AscentPylonStructure,
                "the ascent_pylon structure did not load");
        expect(helper, !com.magicboom.block.AscentPadBlock.charged(com.magicboom.block.AscentPadBlock.CHARGE_TICKS - 1)
                && com.magicboom.block.AscentPadBlock.charged(com.magicboom.block.AscentPadBlock.CHARGE_TICKS), "the pad's charge time is off");
        expect(helper, com.magicboom.entity.ModEntities.LURKER.get() != null && com.magicboom.entity.ModEntities.REAVER.get() != null
                && com.magicboom.entity.ModEntities.PHANTOM.get() != null && com.magicboom.entity.ModEntities.RUIN_WARDEN.get() != null, "a forest creature is missing");
        for (var role : com.magicboom.npc.WizardRole.values()) {
            expect(helper, !role.offers().isEmpty(), role + " has nothing to trade");
        }
        for (String wood : com.magicboom.plant.ModDreadwood.WOODS) {
            expect(helper, com.magicboom.plant.ModDreadwood.planks(wood).defaultBlockState().is(net.minecraft.tags.BlockTags.PLANKS), wood + " planks are not planks");
            expect(helper, com.magicboom.plant.ModDreadwood.sapling(wood).defaultBlockState().is(net.minecraft.tags.BlockTags.SAPLINGS), wood + " saplings are not saplings");
        }
        expect(helper, com.magicboom.world.GroundEvents.dropsEssence(true, true, 20.0) && !com.magicboom.world.GroundEvents.dropsEssence(true, true, 90.0)
                && !com.magicboom.world.GroundEvents.dropsEssence(false, true, 20.0), "essence drops in the wrong places");
        expect(helper, ModBlocks.MANA_POOL.get().defaultBlockState().getCollisionShape(helper.getLevel(), BlockPos.ZERO).isEmpty(),
                "a mana pool can be stood on");
        double gained = com.magicboom.block.ManaPoolBlock.after(new com.magicboom.mana.ManaPool(10.0, 10.0));
        expect(helper, gained == 10.0 + com.magicboom.block.ManaPoolBlock.GAIN_PER_TICK, "the pool does not push mana past the maximum: " + gained);
        expect(helper, com.magicboom.block.ManaPoolBlock.after(new com.magicboom.mana.ManaPool(14.9, 10.0)) == 10.0 + com.magicboom.block.ManaPoolBlock.OVERCHARGE,
                "the pool pushes mana past its cap");
        expect(helper, com.magicboom.block.ManaPoolBlock.after(new com.magicboom.mana.ManaPool(30.0, 10.0)) == 30.0,
                "the pool lowers mana that is already higher");
        java.util.Set<Integer> kinds = new java.util.HashSet<>();
        for (long s = 0; s < 200; s++) {
            kinds.add(com.magicboom.world.WizardVillageLayout.roll(s).variant());
        }
        expect(helper, kinds.size() == com.magicboom.world.WizardVillageLayout.VARIANTS && kinds.size() >= 5, "villages come in " + kinds.size() + " kinds");
        java.util.Set<com.magicboom.world.WizardVillageLayout.Size> sizes = new java.util.HashSet<>();
        for (long s = 0; s < 400; s++) {
            var village = com.magicboom.world.WizardVillageLayout.roll(s);
            sizes.add(village.size());
            int houses = village.houses().size();
            expect(helper, houses >= village.size().minHouses() && houses <= village.size().maxHouses(),
                    "a " + village.size() + " village has " + houses + " houses");
            for (var house : village.houses()) {
                expect(helper, house.door().getStepX() * house.dx() <= 0 && house.door().getStepZ() * house.dz() <= 0,
                        "a house's door faces away from the square: " + house);
            }
        }
        expect(helper, sizes.size() == 4, "villages come in four sizes, saw " + sizes);
        helper.succeed();
    }

    // --- Pervenire ---

    public static void pervenireStartsAGlide(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "glide");
        player.moveTo(player.getX(), player.getY() + 6.0, player.getZ());
        player.setOnGround(false);

        CastResult result = SpellCaster.castVerbal(player, "Pervenire");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, GlideEffect.isGliding(player), "the player is not gliding");
        expect(helper, player.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "the player does not fall slowly");
        leave(player);
        helper.succeed();
    }

    public static void glideEndsOnLanding(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "glide");
        player.setOnGround(false);
        GlideEffect.start(player);
        helper.runAfterDelay(GlideEffect.GROUND_GRACE_TICKS / 2, () -> {
            player.setOnGround(true);
            expect(helper, GlideEffect.isGliding(player), "the glide ended inside the grace");
        });
        helper.runAfterDelay(GlideEffect.GROUND_GRACE_TICKS + 3, () -> {
            player.setOnGround(true);
            helper.runAfterDelay(2, () -> {
                expect(helper, !GlideEffect.isGliding(player), "the glide outlived the landing");
                expect(helper, !player.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "the slow falling outlived the glide");
                leave(player);
                helper.succeed();
            });
        });
    }

    public static void pervenireFailsWhileRiding(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "glide");
        var boat = helper.spawn(EntityType.BOAT, new BlockPos(1, 2, 6));
        player.startRiding(boat, true);

        CastResult result = SpellCaster.castVerbal(player, "Pervenire");

        expect(helper, result != CastResult.SUCCESS && !GlideEffect.isGliding(player), "a rider glides");
        player.stopRiding();
        leave(player);
        helper.succeed();
    }

    // --- Island Guardian, launch pads, void return ---

    public static void guardianTeachesPervenire(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        IslandGuardianEntity guardian = ModEntities.ISLAND_GUARDIAN.get().create(helper.getLevel());
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 6));
        guardian.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(guardian);

        GuardianService.interact(player, guardian);
        expect(helper, GuardianService.openStage(player).equals(Optional.of(GuardianDialogue.Stage.GREETING)), "no greeting");
        GuardianService.choose(player, guardian.getId(), GuardianDialogue.CONTINUE);
        GuardianService.choose(player, guardian.getId(), GuardianDialogue.LEARN);

        expect(helper, data(player).hasLearned(GuardianService.GLIDE), "Pervenire was not taught");
        expect(helper, GuardianService.openStage(player).equals(Optional.of(GuardianDialogue.Stage.TAUGHT)), "no thanks line");
        GuardianService.interact(player, guardian);
        expect(helper, GuardianService.openStage(player).equals(Optional.of(GuardianDialogue.Stage.RETURN)), "no return line");
        leave(player);
        helper.succeed();
    }

    public static void voidFallReturnsWithHalfHealth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PortalFrame.Frame frame = new PortalFrame.Frame(helper.absolutePos(new BlockPos(8, 2, 12)), Direction.Axis.X);
        buildFrame(level, frame);
        RegnumPortals.fill(level, frame);
        ServerPlayer player = caster(helper);
        PlayerDataStore.setLastPortal(level, player.getUUID(), GlobalPos.of(Level.OVERWORLD, frame.at(2, 1)));
        player.setHealth(20.0F);
        player.fallDistance = 200.0F;

        // The overworld stands in for the Regnum; the trip home is the same.
        RegnumTravel.returnFromVoid(level, player);

        expect(helper, player.getHealth() == 10.0F, "health should be half, is " + player.getHealth());
        expect(helper, player.fallDistance == 0.0F, "the fall was not forgiven");
        BlockPos at = player.blockPosition();
        expect(helper, at.equals(frame.at(2, 1).north()) || at.equals(frame.at(2, 1).south()), "not beside the portal: " + at);

        player.setHealth(6.0F);
        RegnumTravel.returnFromVoid(level, player);
        expect(helper, player.getHealth() == 6.0F, "a low health was raised to " + player.getHealth());
        expect(helper, !RegnumTravel.voidReturnApplies(-5.0, true), "creative players are caught by the void");
        expect(helper, !RegnumTravel.voidReturnApplies(5.0, false), "a player above the void is caught");
        expect(helper, !RegnumTravel.voidReturnApplies(-0.5, false), "a player on the ground is caught");
        expect(helper, RegnumTravel.voidReturnApplies(RegnumTravel.VOID_Y - 0.5, false), "a falling player is not caught");
        leave(player);
        helper.succeed();
    }

    /**
     * A stand-in Arcanum site laid over this test's floor: the island is the floor around the
     * middle (radius 17), and the tower the middle 11x11.
     */
    static com.magicboom.world.SchoolSite standInSite(GameTestHelper helper) {
        BlockPos center = helper.absolutePos(new BlockPos(12, 1, 12));
        com.magicboom.world.SchoolSite real = com.magicboom.world.SchoolSite.ARCANUM;
        return new com.magicboom.world.SchoolSite(real.school(), center, 17, real.template(), real.templateCenter(), real.levels(),
                real.door());
    }

    public static void masterIsPutInHisChamberOnce(GameTestHelper helper) {
        com.magicboom.world.SchoolSite site = standInSite(helper);
        helper.getLevel().setBlockAndUpdate(site.masterSpot().below(), Blocks.STONE.defaultBlockState());

        expect(helper, com.magicboom.world.SchoolSites.ensureMaster(helper.getLevel(), site), "the master should be put in his chamber");
        expect(helper, !com.magicboom.world.SchoolSites.ensureMaster(helper.getLevel(), site), "but only once");
        List<com.magicboom.npc.SchoolMasterEntity> masters = helper.getLevel().getEntitiesOfClass(com.magicboom.npc.SchoolMasterEntity.class, site.tower());
        expect(helper, masters.size() == 1 && masters.get(0).blockPosition().equals(site.masterSpot()), "one master, on his spot");
        masters.forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    public static void schoolSpawnerKeepsItsCapOutsideTheTower(GameTestHelper helper) {
        com.magicboom.world.SchoolSite site = standInSite(helper);
        ServerPlayer player = caster(helper);
        player.teleportTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1.0, 1.5)).x, site.floorY() + 1.0,
                helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1.0, 1.5)).z);

        int spawned = 0;
        for (int round = 0; round < 20; round++) {
            spawned += com.magicboom.world.SchoolSites.keepCreatures(helper.getLevel(), site, player);
        }
        List<net.minecraft.world.entity.Mob> creatures = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,
                player.getBoundingBox().inflate(com.magicboom.world.SchoolSites.COUNT_RADIUS),
                mob -> mob.getType().is(com.magicboom.world.SchoolSites.creatures(com.magicboom.spell.SpellSchool.ARCANUM)));
        expect(helper, spawned > 0, "the spawner should place creatures around a player on the island");
        expect(helper, creatures.size() == spawned && spawned <= com.magicboom.world.SchoolSites.CREATURE_CAP,
                "never more than the cap: spawned " + spawned + ", found " + creatures.size());
        expect(helper, creatures.stream().noneMatch(mob -> site.inTower(mob.getX(), mob.getY(), mob.getZ())), "nothing spawns in the tower");

        Vec3 inside = helper.absoluteVec(new Vec3(12.5, 1.0, 12.5));
        player.teleportTo(inside.x, site.floorY() + 1.0, inside.z);
        expect(helper, com.magicboom.world.SchoolSites.keepCreatures(helper.getLevel(), site, player) == 0, "nothing spawns for a player in the tower");
        creatures.forEach(net.minecraft.world.entity.Entity::discard);
        leave(player);
        helper.succeed();
    }

    // --- The arena (M7c) ----------------------------------------------------------------------

    /**
     * A stand-in arena laid over this test's floor: its center is one block west of the middle of
     * the 25×25 floor, so its arch (13 blocks east of the center) is on the test's east edge.
     */
    static com.magicboom.arena.ArenaSite standInArena(GameTestHelper helper) {
        com.magicboom.arena.ArenaSite real = com.magicboom.arena.ArenaSite.ARCANUM;
        BlockPos center = helper.absolutePos(new BlockPos(11, 1, 12));
        return new com.magicboom.arena.ArenaSite(real.school(), center, real.islandRadius(),
                real.template(), real.templateCenter(),
                new com.magicboom.world.Bridge(center.offset(1000, 0, 1000), center.offset(1001, 0, 1000),
                        null, null),
                real.archFacing());
    }

    public static void riftMovesPlayerInsideTheArena(GameTestHelper helper) {
        com.magicboom.arena.ArenaSite arena = standInArena(helper);
        ServerPlayer player = MagicBoomGameTests.casterAt(helper, 16.5, 16.5, 0.0F);
        net.minecraft.world.phys.Vec3 before = player.position();

        expect(helper, com.magicboom.arena.ArenaService.rift(player, arena), "the rift throws the player");

        expect(helper, arena.inside(player.position()), "the player lands inside the arena, at " + player.position());
        expect(helper, player.position().distanceTo(before) > 0.5, "the player was moved");
        expect(helper, !com.magicboom.arena.ArenaService.rift(player, arena), "a second rift right after does nothing");
        leave(player);
        helper.succeed();
    }

    private static long arenaCreatures(GameTestHelper helper, com.magicboom.arena.ArenaSite arena) {
        return helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, arena.area(),
                mob -> mob.isAlive() && com.magicboom.arena.ArenaService.belongsTo(mob, arena)).size();
    }

    private static void killArenaCreatures(GameTestHelper helper, com.magicboom.arena.ArenaSite arena, ServerPlayer killer) {
        for (net.minecraft.world.entity.Mob mob : helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, arena.area(),
                mob -> mob.isAlive() && com.magicboom.arena.ArenaService.belongsTo(mob, arena))) {
            com.magicboom.spell.effect.SpellDamage.during(arena.school(),
                    () -> mob.hurt(com.magicboom.spell.effect.SpellDamage.spell(helper.getLevel(), killer, killer), 10000.0F));
        }
    }

    public static void altarStartsFightAndSealsTheArch(GameTestHelper helper) {
        com.magicboom.arena.ArenaSite arena = standInArena(helper);
        ServerPlayer player = MagicBoomGameTests.casterAt(helper, 12.5, 12.5, 0.0F);

        expect(helper, com.magicboom.arena.ArenaService.start(player, arena), "the altar starts a fight");

        expect(helper, com.magicboom.arena.ArenaService.fight(arena).running(), "the fight is running");
        for (BlockPos arch : arena.arch()) {
            expect(helper, helper.getLevel().getBlockState(arch).is(Blocks.PURPLE_STAINED_GLASS), "the arch is sealed at " + arch);
        }
        expect(helper, !com.magicboom.arena.ArenaService.start(player, arena), "a running fight cannot start again");
        com.magicboom.arena.ArenaService.reset(helper.getLevel(), arena);
        expect(helper, helper.getLevel().getBlockState(arena.arch().get(0)).isAir(), "a reset opens the arch");
        leave(player);
        helper.succeed();
    }

    public static void waveAdvancesWhenItsCreaturesDie(GameTestHelper helper) {
        com.magicboom.arena.ArenaSite arena = standInArena(helper);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = MagicBoomGameTests.casterAt(helper, 20.5, 12.5, 0.0F);
        long now = level.getGameTime();
        com.magicboom.arena.ArenaService.start(player, arena);

        com.magicboom.arena.ArenaService.tick(level, arena, now);
        expect(helper, arenaCreatures(helper, arena) == 3, "the first wave is three, got " + arenaCreatures(helper, arena));
        killArenaCreatures(helper, arena, player);
        com.magicboom.arena.ArenaService.tick(level, arena, now + 1);
        expect(helper, arenaCreatures(helper, arena) == 0, "the next wave waits");
        com.magicboom.arena.ArenaService.tick(level, arena, now + 1 + com.magicboom.arena.ArenaFight.PAUSE_TICKS);
        expect(helper, arenaCreatures(helper, arena) == 4, "the second wave is four, got " + arenaCreatures(helper, arena));
        com.magicboom.arena.ArenaService.reset(level, arena);
        expect(helper, arenaCreatures(helper, arena) == 0, "a reset removes the arena's creatures");
        leave(player);
        helper.succeed();
    }

    public static void fightFailsWhenTheFighterLeaves(GameTestHelper helper) {
        com.magicboom.arena.ArenaSite arena = standInArena(helper);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = MagicBoomGameTests.casterAt(helper, 20.5, 12.5, 0.0F);
        long now = level.getGameTime();
        com.magicboom.arena.ArenaService.start(player, arena);
        com.magicboom.arena.ArenaService.tick(level, arena, now);
        player.teleportTo(player.getX() + 40.0, player.getY(), player.getZ());

        for (int t = 1; t <= com.magicboom.arena.ArenaFight.EMPTY_FAIL_TICKS; t++) {
            com.magicboom.arena.ArenaService.tick(level, arena, now + t);
        }

        expect(helper, com.magicboom.arena.ArenaService.fight(arena).stage() == com.magicboom.arena.ArenaFight.Stage.IDLE, "the fight failed");
        expect(helper, arenaCreatures(helper, arena) == 0, "its creatures are gone");
        expect(helper, level.getBlockState(arena.arch().get(0)).isAir(), "the arch is open again");
        leave(player);
        helper.succeed();
    }

    public static void arenaClearCreditsEveryoneInside(GameTestHelper helper) {
        com.magicboom.arena.ArenaSite arena = standInArena(helper);
        ServerLevel level = helper.getLevel();
        ServerPlayer first = MagicBoomGameTests.casterAt(helper, 20.5, 10.5, 0.0F);
        ServerPlayer second = MagicBoomGameTests.casterAt(helper, 20.5, 14.5, 0.0F);
        int firstBonus = PlayerDataStore.get(level, first.getUUID()).maxManaBonus();
        int secondBonus = PlayerDataStore.get(level, second.getUUID()).maxManaBonus();
        long now = level.getGameTime();

        for (int round = 0; round < 2; round++) {
            com.magicboom.arena.ArenaService.startBoss(level, arena, now);
            com.magicboom.arena.ArenaService.tick(level, arena, now);
            expect(helper, level.getEntitiesOfClass(com.magicboom.entity.Aetheron.class, arena.area(), net.minecraft.world.entity.LivingEntity::isAlive).size() == 1, "Aetheron appears in round " + round);
            killArenaCreatures(helper, arena, first);
            com.magicboom.arena.ArenaService.tick(level, arena, now + 1);
            expect(helper, com.magicboom.arena.ArenaService.fight(arena).stage() == com.magicboom.arena.ArenaFight.Stage.RESTING, "the arena is cleared");
            now += 2;
        }

        for (ServerPlayer player : List.of(first, second)) {
            com.magicboom.data.PlayerData data = PlayerDataStore.get(level, player.getUUID());
            expect(helper, data.bossKills().contains(com.magicboom.MagicBoom.id("aetheron")), "every fighter inside defeated Aetheron");
            expect(helper, data.clearedAreas().contains("arena_arcanum"), "every fighter inside cleared the arena");
            expect(helper, player.getInventory().countItem(com.magicboom.item.SchoolItems.ARTIFACT_ARCANUM.get()) == 1,
                    "the artifact comes once per player, had " + player.getInventory().countItem(com.magicboom.item.SchoolItems.ARTIFACT_ARCANUM.get()));
        }
        expect(helper, PlayerDataStore.get(level, first.getUUID()).maxManaBonus() == firstBonus + 1, "the first clear gives +1 max mana, once");
        expect(helper, PlayerDataStore.get(level, second.getUUID()).maxManaBonus() == secondBonus + 1, "for each player");
        long fragments = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, arena.area(),
                item -> item.getItem().is(com.magicboom.item.SchoolItems.RUNE_FRAGMENT.get())).stream().mapToInt(item -> item.getItem().getCount()).sum();
        expect(helper, fragments == 8, "each Aetheron drops 4 fragments, dropped " + fragments + " over two kills");
        com.magicboom.arena.ArenaService.reset(level, arena);
        leave(first);
        leave(second);
        helper.succeed();
    }

    public static void idleArenaClearsALeftoverSealAndRifts(GameTestHelper helper) {
        com.magicboom.arena.ArenaSite arena = standInArena(helper);
        ServerLevel level = helper.getLevel();
        for (BlockPos arch : arena.arch()) {
            level.setBlock(arch, Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_ALL);
        }
        level.setBlock(arena.riftSpots().get(0), ModBlocks.ARENA_RIFT.get().defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_ALL);

        com.magicboom.arena.ArenaService.cleanUp(level, arena);

        expect(helper, level.getBlockState(arena.arch().get(0)).isAir(), "a seal left by a stopped fight is opened");
        expect(helper, level.getBlockState(arena.riftSpots().get(0)).is(Blocks.PURPUR_BLOCK), "a rift pad left by a stopped fight is closed");
        helper.succeed();
    }

    public static void unloadedFightFailsInsteadOfClearing(GameTestHelper helper) {
        com.magicboom.arena.ArenaSite arena = standInArena(helper);
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();
        com.magicboom.arena.ArenaService.startBoss(level, arena, now);

        for (int t = 0; t < com.magicboom.arena.ArenaFight.EMPTY_FAIL_TICKS; t++) {
            com.magicboom.arena.ArenaService.tickUnloaded(arena);
            expect(helper, com.magicboom.arena.ArenaService.fight(arena).stage() != com.magicboom.arena.ArenaFight.Stage.RESTING,
                    "an unloaded arena is never cleared");
        }

        expect(helper, com.magicboom.arena.ArenaService.fight(arena).stage() == com.magicboom.arena.ArenaFight.Stage.IDLE,
                "a fight everyone left fails while its arena is unloaded");
        com.magicboom.arena.ArenaService.reset(level, arena);
        helper.succeed();
    }

    public static void escapedArenaCreatureIsBroughtBack(GameTestHelper helper) {
        com.magicboom.arena.ArenaSite arena = standInArena(helper);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = MagicBoomGameTests.casterAt(helper, 20.5, 12.5, 0.0F);
        long now = level.getGameTime();
        com.magicboom.arena.ArenaService.start(player, arena);
        com.magicboom.arena.ArenaService.tick(level, arena, now);
        net.minecraft.world.entity.Mob stray = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, arena.area(),
                mob -> com.magicboom.arena.ArenaService.belongsTo(mob, arena)).get(0);
        stray.teleportTo(arena.center().getX() + com.magicboom.arena.ArenaSite.FLOOR_RADIUS + 3.5, arena.floorY() + 2.0, arena.center().getZ() + 0.5);

        com.magicboom.arena.ArenaService.tick(level, arena, now + 1);

        expect(helper, arena.inside(stray.position()) || stray.getY() < arena.floorY() + 6.0, "a creature above the walls is sent back, at " + stray.position() + " floor " + arena.floorY() + " fly " + stray.isNoGravity());
        com.magicboom.arena.ArenaService.reset(level, arena);
        leave(player);
        helper.succeed();
    }
}
