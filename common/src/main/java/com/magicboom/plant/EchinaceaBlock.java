package com.magicboom.plant;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Echinacea, the one wand plant that is a flower. It has no sapling; instead, like a tall vanilla
 * flower, bone meal makes it drop another of itself, and like the saplings only in the Regnum.
 */
public final class EchinaceaBlock extends FlowerBlock implements BonemealableBlock {
    public static final MapCodec<EchinaceaBlock> CODEC = simpleCodec(EchinaceaBlock::new);

    public EchinaceaBlock(Properties properties) {
        super(MobEffects.REGENERATION, 8.0F, properties);
    }

    @Override
    public MapCodec<EchinaceaBlock> codec() {
        return CODEC;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return level instanceof Level realLevel && RegnumSaplingBlock.growsIn(realLevel);
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        popResource(level, pos, new ItemStack(this));
    }
}
