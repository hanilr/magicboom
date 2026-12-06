package com.magicboom.spell.effect;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * {@code magicboom:aegis} ({@code aegis}, Immunis): the caster takes no damage for the spell's
 * duration (docs/balance.md section 1).
 */
public final class AegisEffect implements SpellEffect {
    // Player id to the game tick the immunity ends. Server thread only.
    private static final Map<UUID, Long> ACTIVE = new HashMap<>();

    public static void init() {
        EntityEvent.LIVING_HURT.register((victim, source, amount) ->
                victim instanceof ServerPlayer player && active(player) ? EventResult.interruptFalse() : EventResult.pass());
        LifecycleEvent.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    public static boolean active(LivingEntity entity) {
        Long end = ACTIVE.get(entity.getUUID());
        if (end == null) {
            return false;
        }
        if (entity.level().getGameTime() >= end) {
            ACTIVE.remove(entity.getUUID());
            return false;
        }
        return true;
    }

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ACTIVE.put(caster.getUUID(), caster.level().getGameTime() + context.spell().durationTicks());
        return true;
    }
}
