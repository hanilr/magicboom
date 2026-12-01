package com.magicboom.spell.effect;

import com.magicboom.entity.ModEntities;
import com.magicboom.entity.Sentry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * {@code magicboom:sentry} ({@code sentry}, Vigil): places a {@link Sentry} turret on the ground the
 * caster aims at within {@code range}. It shoots {@code damage} at hostile mobs within
 * {@code radius} for {@code duration_ticks}. No ground in reach, or no room for the turret, is a
 * miss that costs nothing.
 */
public final class SentryEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        EntityType<Sentry> type = ModEntities.SENTRY.get();
        Optional<Vec3> spot = Targets.groundSpot(caster, context.scaled(context.spell().range()),
                type.getWidth(), type.getHeight());
        if (spot.isEmpty()) {
            return false;
        }
        Sentry sentry = type.create(context.level());
        if (sentry == null) {
            return false;
        }
        sentry.moveTo(spot.get().x, spot.get().y, spot.get().z, caster.getYRot(), 0.0F);
        sentry.arm(caster, context.spell(), context.scaled(context.spell().damage()), context.scaled(context.spell().radius()));
        context.level().addFreshEntity(sentry);
        return true;
    }
}
