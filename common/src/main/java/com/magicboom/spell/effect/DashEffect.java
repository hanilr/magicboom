package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * {@code magicboom:dash} ({@code dash}, Lineola): a burst of speed along the caster's look,
 * level-ish so it does not become a launch. The fall that follows does no damage.
 */
public final class DashEffect implements SpellEffect {
    public static final double SPEED = com.magicboom.config.Balance.d("DashEffect.SPEED", 1.8);

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        if (caster.isPassenger() || caster.getAbilities().flying) {
            return false;
        }
        Vec3 look = caster.getLookAngle();
        caster.setDeltaMovement(look.x * SPEED, Math.max(look.y * SPEED, 0.2), look.z * SPEED);
        caster.hurtMarked = true;
        caster.resetFallDistance();
        return true;
    }
}
