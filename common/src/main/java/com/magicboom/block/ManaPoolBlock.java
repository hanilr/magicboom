package com.magicboom.block;

import com.magicboom.mana.ManaPool;
import com.magicboom.mana.ManaService;
import com.magicboom.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block of one of the Regnum pools' liquids ({@link PoolKind}); the purple one is the mana pool ({@code docs/world.md} section 4.3). It
 * is a real fluid, so it can be swum in and bucketed; while a player is in the purple one their mana climbs past the
 * maximum as overcharge, which drains back by itself within a few seconds (see
 * {@code ManaRegen}).
 */
public final class ManaPoolBlock extends dev.architectury.core.block.ArchitecturyLiquidBlock {
    /** Mana added per tick while a player stands in the pool. */
    public static final double GAIN_PER_TICK = com.magicboom.config.Balance.d("ManaPoolBlock.GAIN_PER_TICK", 0.5);
    /** How far above the maximum the pool can push a player's mana. */
    public static final double OVERCHARGE = com.magicboom.config.Balance.d("ManaPoolBlock.OVERCHARGE", 5.0);

    /** The green, blue and red pools act once a second: a half heart, a food point, or this much mana gone. */
    public static final double DRAIN_PER_SECOND = com.magicboom.config.Balance.d("ManaPoolBlock.DRAIN_PER_SECOND", 5.0);

    private final PoolKind kind;

    public ManaPoolBlock(PoolKind kind, Properties properties) {
        super(ModFluids.SOURCE.get(kind), properties);
        this.kind = kind;
    }

    /** The mana a player has after a tick in the pool: more, but never past max + {@link #OVERCHARGE}. */
    public static double after(ManaPool pool) {
        return Math.max(pool.current(), Math.min(pool.current() + GAIN_PER_TICK, pool.max() + OVERCHARGE));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(entity instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }
        if (kind == PoolKind.MANA) {
            ManaService.set(player, after(ManaService.get(player)));
        } else if (pos.equals(player.blockPosition()) && player.tickCount % 20 == 0) {
            soak(player);
        }
    }

    /** One second in a colored pool. */
    public void soak(ServerPlayer player) {
        switch (kind) {
            case BLOOD -> ManaService.set(player, Math.max(0.0, ManaService.get(player).current() - DRAIN_PER_SECOND));
            case LIFE -> player.heal(1.0F);
            case TIDE -> player.getFoodData().eat(1, 0.5F);
            case MANA -> {
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(8) == 0) {
            level.addParticle(ModParticles.ARCANE.get(), pos.getX() + random.nextDouble(), pos.getY() + 0.9,
                    pos.getZ() + random.nextDouble(), 0.0, 0.03, 0.0);
        }
    }
}
