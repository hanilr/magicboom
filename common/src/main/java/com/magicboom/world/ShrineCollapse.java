package com.magicboom.world;

import com.magicboom.npc.KeeperEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * A refused shrine falling apart ({@code docs/world.md} section 1): every block in its box is
 * removed with break particles and no drops, the chest's contents (its loot, rolled now if it was
 * never opened) fall to the ground, and the Keeper fades away.
 */
public final class ShrineCollapse {
    private ShrineCollapse() {
    }

    public static void collapse(ServerLevel level, ShrineRecord shrine, KeeperEntity keeper, ServerPlayer refuser) {
        BoundingBox box = shrine.bounds();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof RandomizableContainerBlockEntity lootContainer) {
                lootContainer.unpackLootTable(refuser);
            }
            if (blockEntity instanceof Container container) {
                Containers.dropContents(level, pos, container);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) {
                level.levelEvent(2001, pos, Block.getId(state));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        if (keeper != null) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, keeper.getX(), keeper.getY() + 1.0, keeper.getZ(), 30, 0.3, 0.6, 0.3, 0.02);
            keeper.discard();
        }
        BlockPos middle = BlockPos.containing(box.getCenter().getX(), box.minY(), box.getCenter().getZ());
        level.playSound(null, middle, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.5F, 0.6F);
        level.playSound(null, middle, SoundEvents.DEEPSLATE_BRICKS_BREAK, SoundSource.BLOCKS, 1.5F, 0.6F);
        ShrineRegistry.get(level.getServer()).update(shrine.withCollapsed());
    }
}
