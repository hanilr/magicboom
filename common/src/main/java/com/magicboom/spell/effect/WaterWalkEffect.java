package com.magicboom.spell.effect;

import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * {@code magicboom:water_walk} ({@code water_walk}, Ambula): for the spell's duration the caster
 * stands on the surface of water instead of sinking, until they sneak.
 */
public final class WaterWalkEffect implements SpellEffect {
    // Player id to the game tick the walk ends. Server thread only.
    private static final Map<UUID, Long> ACTIVE = new HashMap<>();

    public static void init() {
        TickEvent.SERVER_POST.register(server -> {
            if (ACTIVE.isEmpty()) {
                return;
            }
            long now = server.overworld().getGameTime();
            ACTIVE.entrySet().removeIf(entry -> {
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                if (player == null || now >= entry.getValue()) {
                    return true;
                }
                hold(player);
                return false;
            });
        });
        LifecycleEvent.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    public static boolean active(ServerPlayer player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ACTIVE.put(caster.getUUID(), caster.server.overworld().getGameTime() + context.spell().durationTicks());
        return true;
    }

    /** Puts a non-sneaking player standing in or just above a water surface on top of it. */
    public static void hold(ServerPlayer player) {
        if (player.isShiftKeyDown() || player.getAbilities().flying) {
            return;
        }
        BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.1, player.getZ());
        FluidState fluid = player.level().getFluidState(below);
        if (!fluid.is(FluidTags.WATER) || !player.level().getFluidState(below.above()).isEmpty()) {
            return;
        }
        double top = below.getY() + fluid.getHeight(player.level(), below);
        if (player.getY() > top + 0.6) {
            return;
        }
        player.setPos(player.getX(), top, player.getZ());
        player.setDeltaMovement(player.getDeltaMovement().x, 0.0, player.getDeltaMovement().z);
        player.setOnGround(true);
        player.resetFallDistance();
        player.hurtMarked = true;
    }
}
