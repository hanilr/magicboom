package com.magicboom.plant;

import com.magicboom.world.RegnumHub;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A sapling of one of the ground's woods ({@link ModDreadwood}): it roots only in soul sand and
 * soul soil, and grows only in the Regnum (like the wand plants' saplings).
 */
public final class DreadSaplingBlock extends SaplingBlock {
    public static final MapCodec<DreadSaplingBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            TreeGrower.CODEC.fieldOf("tree").forGetter(block -> block.treeGrower),
            propertiesCodec()).apply(instance, DreadSaplingBlock::new));

    public DreadSaplingBlock(TreeGrower grower, Properties properties) {
        super(grower, properties);
    }

    @Override
    public MapCodec<DreadSaplingBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(Blocks.SOUL_SAND) || state.getBlock() instanceof net.minecraft.world.level.block.SoulSandBlock || state.is(Blocks.SOUL_SOIL);
    }

    private static boolean growsIn(Level level) {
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
