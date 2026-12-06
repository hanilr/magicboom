package com.magicboom.spell.effect;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * {@code magicboom:thorns} ({@code thorns}, Spinae): for {@code duration_ticks} every creature that
 * damages the caster takes the spell's {@code damage} back. Recasting refreshes it. The return
 * blow never triggers another return, so two thorned players cannot loop.
 */
public final class ThornsEffect implements SpellEffect {
    private record Thorns(long endsAt, float damage) {
    }

    // Player id to the thorns they wear. Server thread only.
    private static final Map<UUID, Thorns> ACTIVE = new HashMap<>();
    private static boolean returning;

    /**
     * Registers the damage hook. Called once from mod initialization.
     */
    public static void init() {
        EntityEvent.LIVING_HURT.register(ThornsEffect::onHurt);
        LifecycleEvent.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        long now = caster.server.overworld().getGameTime();
        ACTIVE.put(caster.getUUID(), new Thorns(now + context.spell().durationTicks(), (float) context.scaled(context.spell().damage())));
        return true;
    }

    private static EventResult onHurt(LivingEntity victim, DamageSource source, float amount) {
        if (returning || !(victim instanceof ServerPlayer player) || !(source.getEntity() instanceof LivingEntity attacker)
                || attacker == player) {
            return EventResult.pass();
        }
        Thorns thorns = ACTIVE.get(player.getUUID());
        if (thorns == null) {
            return EventResult.pass();
        }
        if (thorns.endsAt() <= player.server.overworld().getGameTime()) {
            ACTIVE.remove(player.getUUID());
            return EventResult.pass();
        }
        returning = true;
        try {
            ServerLevel level = player.serverLevel();
            SpellDamage.deal(attacker, SpellDamage.spell(level, player, player), thorns.damage());
        } finally {
            returning = false;
        }
        return EventResult.pass();
    }

    /**
     * Whether the player's thorns are running (for tests).
     */
    public static boolean active(ServerPlayer player) {
        Thorns thorns = ACTIVE.get(player.getUUID());
        return thorns != null && thorns.endsAt() > player.server.overworld().getGameTime();
    }
}
