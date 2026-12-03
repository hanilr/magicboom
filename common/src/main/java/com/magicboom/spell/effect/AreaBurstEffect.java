package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * {@code magicboom:area_burst} ({@code nova}): every living thing around the caster that the caster
 * may affect takes the spell's damage and is thrown away from the caster ({@code docs/balance.md}
 * section 1). The caster is never hit; a burst with nobody in range costs nothing.
 */
public final class AreaBurstEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        List<LivingEntity> targets = Targets.inRadius(caster, context.scaled(context.spell().radius()),
                entity -> Targets.mayAffect(caster, entity));
        if (targets.isEmpty()) {
            return false;
        }
        DamageSource source = SpellDamage.spell(context.level(), caster, caster);
        double strength = context.scaled(context.spell().knockback()) * ConeEffect.Push.STRENGTH_PER_BLOCK;
        for (LivingEntity target : targets) {
            if (context.spell().damage() > 0.0) {
                SpellDamage.deal(target, source, (float) context.scaled(context.spell().damage()));
            }
            pushAway(caster, target, strength);
            context.landed(target);
        }
        return true;
    }

    // Vanilla knockback pushes away from the direction it is given, so the direction from the
    // caster to the target is passed reversed.
    private static void pushAway(ServerPlayer caster, LivingEntity target, double strength) {
        Vec3 away = target.position().subtract(caster.position());
        if (away.lengthSqr() < 1.0E-4 || strength <= 0.0) {
            return;
        }
        away = away.normalize();
        target.knockback(strength, -away.x, -away.z);
        target.hurtMarked = true;
    }
}
