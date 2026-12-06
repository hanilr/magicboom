package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * {@code magicboom:whirlwind} ({@code whirlwind}, Turbo): everything around the caster takes the
 * spell's damage and is lifted into the air. The caster is never hit; nobody in range is a miss.
 */
public final class WhirlwindEffect implements SpellEffect {
    public static final double LIFT = 0.9;

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        List<LivingEntity> targets = Targets.inRadius(caster, context.scaled(context.spell().radius()),
                entity -> Targets.mayAffect(caster, entity));
        if (targets.isEmpty()) {
            return false;
        }
        DamageSource source = SpellDamage.spell(context.level(), caster, caster);
        for (LivingEntity target : targets) {
            SpellDamage.deal(target, source, (float) context.scaled(context.spell().damage()));
            if (!Targets.isBoss(target)) {
                target.setDeltaMovement(target.getDeltaMovement().x, LIFT, target.getDeltaMovement().z);
                target.hurtMarked = true;
            }
            context.landed(target);
        }
        return true;
    }
}
