package com.magicboom.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The light placed by {@code light} (Lux). It has no shape, no collision, and no drops; it glows at
 * full brightness, shows a few sparkles, and removes itself when its scheduled tick fires.
 *
 * <p>The placer schedules that tick with the spell's duration. Scheduled ticks are saved with the
 * chunk, so a light never outlives its duration, even across a crash or restart.
 */
public final class MagicLightBlock extends Block {
    public static final MapCodec<MagicLightBlock> CODEC = simpleCodec(MagicLightBlock::new);

    public MagicLightBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.removeBlock(pos, false);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        com.magicboom.spell.FxHooks.light.accept(pos);
    }
}
