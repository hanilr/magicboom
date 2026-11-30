package com.magicboom.block;

import com.magicboom.npc.GuardianService;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.spell.effect.GlideEffect;
import com.magicboom.world.RegnumHub;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A launch pad on the rim of the Regnum hub (owner decision, 2026-11-30): a player who knows
 * {@code Pervenire} and steps on it is thrown high and outward, away from the hub's center, already
 * gliding, to reach the islands. Anyone else is told where to learn the spell. Mobs are not
 * thrown.
 */
public final class LaunchPadBlock extends Block {
    public static final MapCodec<LaunchPadBlock> CODEC = simpleCodec(LaunchPadBlock::new);

    /**
     * Upward speed of a throw, in blocks per tick; about 85 blocks high. Three times the first
     * draft's 1.6 (owner request, 2026-12-01).
     */
    public static final double UP = 4.8;
    /** Outward speed of a throw, in blocks per tick; three times the first draft's 1.2. */
    public static final double OUT = 3.6;
    /** Ticks before the same player can be thrown or told again. */
    public static final int COOLDOWN_TICKS = 20;

    // Player id to the server tick count before which the pad ignores them. Server thread only.
    private static final Map<UUID, Integer> READY_AT = new HashMap<>();

    public LaunchPadBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && entity instanceof ServerPlayer player && !player.isSpectator()) {
            launch(player, pos);
        }
        super.stepOn(level, pos, state, entity);
    }

    /**
     * Throws the player off this pad if they know Pervenire, or tells them where to learn it.
     * Returns whether they were thrown. Does nothing during the player's cooldown.
     */
    public static boolean launch(ServerPlayer player, BlockPos pad) {
        int now = player.server.getTickCount();
        if (now < READY_AT.getOrDefault(player.getUUID(), 0)) {
            return false;
        }
        READY_AT.put(player.getUUID(), now + COOLDOWN_TICKS);
        if (!PlayerDataStore.get(player.serverLevel(), player.getUUID()).hasLearned(GuardianService.GLIDE)) {
            player.displayClientMessage(Component.translatable("message.magicboom.launch_pad.not_learned"), true);
            return false;
        }
        Vec3 out = outward(pad);
        player.setDeltaMovement(out.x * OUT, UP, out.z * OUT);
        player.hurtMarked = true;
        player.resetFallDistance();
        // The throw starts the glide itself, free of mana, so a step onto a pad never ends in the
        // void (owner decision, 2026-12-01).
        GlideEffect.start(player);
        ServerLevel level = player.serverLevel();
        level.playSound(null, pad, SoundEvents.BREEZE_JUMP, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.GUST, pad.getX() + 0.5, pad.getY() + 1.1, pad.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
        return true;
    }

    /**
     * The horizontal direction from the hub's center to the pad, so every throw leads away from
     * the plaza.
     */
    public static Vec3 outward(BlockPos pad) {
        Vec3 away = new Vec3(pad.getX() + 0.5 - (RegnumHub.CENTER.getX() + 0.5), 0.0, pad.getZ() + 0.5 - (RegnumHub.CENTER.getZ() + 0.5));
        return away.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : away.normalize();
    }

    /** Forgets every cooldown; called when the server stops. */
    public static void clearCooldowns() {
        READY_AT.clear();
    }
}
