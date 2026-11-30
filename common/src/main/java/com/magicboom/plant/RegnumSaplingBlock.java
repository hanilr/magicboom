package com.magicboom.plant;

import com.magicboom.world.RegnumHub;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A wand plant's sapling. It can be planted anywhere, but it grows, by itself or with bone meal,
 * only in the Regnum (owner decision, 2026-11-30); elsewhere it stays a sapling.
 */
public final class RegnumSaplingBlock extends SaplingBlock {
    public static final MapCodec<RegnumSaplingBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            TreeGrower.CODEC.fieldOf("tree").forGetter(block -> block.treeGrower),
            propertiesCodec()).apply(instance, RegnumSaplingBlock::new));

    public RegnumSaplingBlock(TreeGrower grower, Properties properties) {
        super(grower, properties);
    }

    @Override
    public MapCodec<RegnumSaplingBlock> codec() {
        return CODEC;
    }

    public static boolean growsIn(Level level) {
        return level.dimension() == RegnumHub.REGNUM;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (growsIn(level)) {
            super.randomTick(state, level, pos, random);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return level instanceof Level realLevel && growsIn(realLevel);
    }

    @Override
    public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (growsIn(level)) {
            super.advanceTree(level, pos, state, random);
        }
    }
}
