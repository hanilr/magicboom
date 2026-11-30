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
 * They use the {@code magicboom:world_test} template, a 25x10x25 box with a stone floor at helper
 * y = 0, large enough for a shrine in every rotation with its portal. Each loader declares them in
 * its own thin class, like {@link MagicBoomGameTests}.
 *
 * <p>Shrines registered here are keyed by the test's own absolute positions, so concurrent tests
 * never share a record.
 */
public final class WorldGameTests {
    /** The helper position used as a test shrine's origin: the middle of the floor. */
    static final BlockPos SHRINE_ORIGIN = new BlockPos(12, 0, 12);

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

    static void fillPortal(ServerLevel level, PortalFrame.Frame frame) {
        BlockState surface = ModBlocks.REGNUM_PORTAL.get().defaultBlockState().setValue(RegnumPortalBlock.AXIS, frame.axis());
        for (BlockPos cell : frame.interior()) {
            level.setBlock(cell, surface, 2 | 16);
        }
    }

    static long portalBlocks(ServerLevel level, PortalFrame.Frame frame) {
        return frame.interior().stream().filter(pos -> level.getBlockState(pos).is(ModBlocks.REGNUM_PORTAL.get())).count();
    }

    public static void keeperIsInvulnerable(GameTestHelper helper) {
        KeeperEntity keeper = keeper(helper, new BlockPos(6, 1, 6));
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
        KeeperEntity keeper = keeper(helper, new BlockPos(6, 1, 6));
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

    public static void shrineRotatedClockwise(GameTestHelper helper) {
        placedShrineFollowsRotation(helper, Rotation.CLOCKWISE_90);
    }

    public static void shrineRotatedHalfway(GameTestHelper helper) {
        placedShrineFollowsRotation(helper, Rotation.CLOCKWISE_180);
    }

    private static void placedShrineFollowsRotation(GameTestHelper helper, Rotation rotation) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(SHRINE_ORIGIN);
        BlackShrinePiece piece = new BlackShrinePiece(level.getStructureManager(), origin, rotation);
        BoundingBox box = piece.getBoundingBox();
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), box,
                new ChunkPos(origin), origin);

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

    public static void portalBlockBreaksWithItsFrame(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PortalFrame.Frame frame = new PortalFrame.Frame(helper.absolutePos(new BlockPos(4, 1, 4)), Direction.Axis.Z);
        buildFrame(level, frame);
        fillPortal(level, frame);
        expect(helper, portalBlocks(level, frame) == 12, "the surface was not placed");

        level.setBlockAndUpdate(frame.at(2, 0), Blocks.AIR.defaultBlockState());

        expect(helper, portalBlocks(level, frame) == 0, "the surface outlived its frame: " + portalBlocks(level, frame) + " left");
        helper.succeed();
    }
}
