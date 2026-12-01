package com.magicboom.spell.effect;

import com.magicboom.entity.ModEntities;
import com.magicboom.entity.SpellPortal;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * {@code magicboom:portal} ({@code portal}, Porta): opens a pair of {@link SpellPortal} ends, one at
 * the caster's feet and one on the ground they aim at within {@code range}, for
 * {@code duration_ticks}. The caster starts on the travel cooldown, so they are not sent through
 * the moment it opens. A spot closer than two blocks, with no ground in reach, or without room for a
 * player is a miss that costs nothing.
 */
public final class PortalEffect implements SpellEffect {
    private static final double MIN_DISTANCE = 2.0;
    private static final double PLAYER_WIDTH = 0.6;
    private static final double PLAYER_HEIGHT = 1.8;

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        Optional<Vec3> far = Targets.groundSpot(caster, context.scaled(context.spell().range()), PLAYER_WIDTH, PLAYER_HEIGHT)
                .filter(spot -> spot.distanceTo(caster.position()) >= MIN_DISTANCE);
        if (far.isEmpty()) {
            return false;
        }
        SpellPortal near = ModEntities.SPELL_PORTAL.get().create(context.level());
        SpellPortal away = ModEntities.SPELL_PORTAL.get().create(context.level());
        if (near == null || away == null) {
            return false;
        }
        near.moveTo(caster.getX(), caster.getY(), caster.getZ());
        away.moveTo(far.get().x, far.get().y, far.get().z);
        near.link(away, context.spell().durationTicks());
        away.link(near, context.spell().durationTicks());
        context.level().addFreshEntity(near);
        context.level().addFreshEntity(away);
        caster.setPortalCooldown(SpellPortal.TRAVEL_COOLDOWN);
        return true;
    }
}
