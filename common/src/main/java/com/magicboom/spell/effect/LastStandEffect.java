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
 * {@code magicboom:last_stand} ({@code last_stand}, Asto): arms the caster for the spell's
 * duration; the first blow that would kill them instead leaves them at 1 health and ends the spell.
 */
public final class LastStandEffect implements SpellEffect {
    // Player id to the game tick the stand ends. Server thread only.
    private static final Map<UUID, Long> ARMED = new HashMap<>();
    private static boolean saving;

    public static void init() {
        EntityEvent.LIVING_HURT.register(LastStandEffect::onHurt);
        LifecycleEvent.SERVER_STOPPED.register(server -> ARMED.clear());
    }

    public static boolean armed(LivingEntity entity) {
        Long end = ARMED.get(entity.getUUID());
        if (end == null) {
            return false;
        }
        if (entity.level().getGameTime() >= end) {
            ARMED.remove(entity.getUUID());
            return false;
        }
        return true;
    }

    private static EventResult onHurt(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (saving || !(victim instanceof ServerPlayer player) || !armed(player)
                || amount < player.getHealth() + player.getAbsorptionAmount()) {
            return EventResult.pass();
        }
        ARMED.remove(player.getUUID());
        saving = true;
        try {
            player.setHealth(1.0F);
            player.setAbsorptionAmount(0.0F);
        } finally {
            saving = false;
        }
        return EventResult.interruptFalse();
    }

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ARMED.put(caster.getUUID(), caster.level().getGameTime() + context.spell().durationTicks());
        return true;
    }
}
