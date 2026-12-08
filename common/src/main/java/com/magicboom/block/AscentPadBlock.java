package com.magicboom.block;

import com.magicboom.particle.ModParticles;
import com.magicboom.world.RegnumArrivals;
import com.magicboom.world.RegnumHub;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The pad of an ascent pylon on the Regnum's ground ({@code docs/world.md} section 4.3): the one
 * way up that is not building. A player who stands on it for {@link #CHARGE_TICKS} is carried to
 * the hub's arrival point.
 */
public final class AscentPadBlock extends Block {
    /** Three seconds on the pad. */
    public static final int CHARGE_TICKS = com.magicboom.config.Balance.i("AscentPadBlock.CHARGE_TICKS", 60);

    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
    /** Who is charging: the tick they stood on the pad since and the last tick they were seen on it. */
    private static final Map<UUID, int[]> CHARGING = new HashMap<>();

    public AscentPadBlock(Properties properties) {
        super(properties);
    }

    /** Whether a player who has stood on the pad this many ticks is carried up. */
    public static boolean charged(int ticks) {
        return ticks >= CHARGE_TICKS;
    }

    public static void clear() {
        CHARGING.clear();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }
        long now = level.getGameTime();
        int[] entry = CHARGING.get(player.getUUID());
        // A gap of more than a few ticks off the pad starts the charge again.
        if (entry == null || now - entry[1] > 5) {
            entry = new int[] {0, 0};
            CHARGING.put(player.getUUID(), entry);
        }
        entry[0]++;
        entry[1] = (int) now;
        if (entry[0] % 20 == 1) {
            level.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.0F, 0.6F + entry[0] / 100.0F);
        }
        serverLevel.sendParticles(ModParticles.ARCANE.get(), player.getX(), player.getY() + 0.2 + entry[0] / 30.0, player.getZ(), 3, 0.3, 0.1, 0.3, 0.02);
        if (charged(entry[0])) {
            CHARGING.remove(player.getUUID());
            ServerLevel regnum = serverLevel.getServer().getLevel(RegnumHub.REGNUM);
            if (regnum != null) {
                BlockPos arrival = RegnumArrivals.lift(regnum, player.getBlockX(), player.getBlockZ());
                level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.8F);
                player.teleportTo(regnum, arrival.getX() + 0.5, arrival.getY(), arrival.getZ() + 0.5, player.getYRot(), 0.0F);
                player.resetFallDistance();
                player.displayClientMessage(Component.translatable("message.magicboom.ascent"), true);
            }
        }
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(ModParticles.ARCANE.get(), pos.getX() + random.nextDouble(), pos.getY() + 0.2,
                pos.getZ() + random.nextDouble(), 0.0, 0.08, 0.0);
    }
}
