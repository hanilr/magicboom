package com.magicboom.block;

import com.magicboom.mana.ManaPool;
import com.magicboom.mana.ManaService;
import com.magicboom.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.Direction;

/**
 * A block of the purple liquid in the Regnum's mana pools ({@code docs/world.md} section 4.3). It
 * has no collision, so a player wades in; while they stand in it their mana climbs past the
 * maximum as overcharge, which drains back by itself within a few seconds (see
 * {@code ManaRegen}).
 */
public final class ManaPoolBlock extends Block {
    /** Mana added per tick while a player stands in the pool. */
    public static final double GAIN_PER_TICK = 0.5;
    /** How far above the maximum the pool can push a player's mana. */
    public static final double OVERCHARGE = 5.0;

    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 14.0, 16.0);

    public ManaPoolBlock(Properties properties) {
        super(properties);
    }

    /** The mana a player has after a tick in the pool: more, but never past max + {@link #OVERCHARGE}. */
    public static double after(ManaPool pool) {
        return Math.max(pool.current(), Math.min(pool.current() + GAIN_PER_TICK, pool.max() + OVERCHARGE));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction direction) {
        return adjacent.is(this);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof ServerPlayer player && !player.isSpectator()) {
            ManaService.set(player, after(ManaService.get(player)));
        }
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(8) == 0) {
            level.addParticle(ModParticles.ARCANE.get(), pos.getX() + random.nextDouble(), pos.getY() + 0.9,
                    pos.getZ() + random.nextDouble(), 0.0, 0.03, 0.0);
        }
    }
}
