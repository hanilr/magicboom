package com.magicboom.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One cell of the wall {@code barrier} (Obex) raises. The spell schedules a tick for it, and the
 * tick removes it, so a wall disappears on time even across a server restart and needs no
 * bookkeeping. It has no item.
 */
public final class ForceWallBlock extends Block {
    public static final MapCodec<ForceWallBlock> CODEC = simpleCodec(ForceWallBlock::new);

    public ForceWallBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.removeBlock(pos, false);
    }
}
