package com.magicboom.spell.effect;

import com.magicboom.item.SchoolArtifacts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * A short-range wave in front of the caster: {@code magicboom:cone_push} ({@code force_push}) and
 * {@code magicboom:cone_fire} ({@code fire_burst}). Every living thing in the cone the caster may
 * affect takes the spell's damage, then the variant's extra (a push or flames). The caster is never
 * hit; a cone with nobody in it costs nothing.
 */
public abstract class ConeEffect implements SpellEffect {
    /**
     * Half the cone's width: 30 degrees either side of where the caster looks.
     */
    public static final double HALF_ANGLE_DEGREES = 30.0;

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        List<LivingEntity> targets = Targets.inCone(caster, context.scaled(context.spell().range()), HALF_ANGLE_DEGREES)
                .stream()
                .filter(target -> Targets.mayAffect(caster, target))
                .toList();
        if (targets.isEmpty()) {
            return false;
        }
        DamageSource source = SpellDamage.spell(context.level(), caster, caster);
        for (LivingEntity target : targets) {
            if (context.spell().damage() > 0.0) {
                SpellDamage.deal(target, source, (float) context.scaled(context.spell().damage()));
            }
            afterHit(context, target);
            context.landed(target);
        }
        return true;
    }

    /**
     * What the variant does to each target after the damage.
     */
    protected abstract void afterHit(SpellContext context, LivingEntity target);

    /**
     * {@code magicboom:cone_push}: knocks each target back along the caster's look direction.
     */
    public static final class Push extends ConeEffect {
        /**
         * Converts the spell's knockback in blocks to vanilla knockback strength: a strength of 1
         * carries a standing mob about 7.5 blocks, most of it in the air before it lands.
         */
        public static final double STRENGTH_PER_BLOCK = 1.0 / 7.5;

        @Override
        protected void afterHit(SpellContext context, LivingEntity target) {
            double strength = context.scaled(context.spell().knockback()) * STRENGTH_PER_BLOCK;
            // Vanilla pushes away from the given direction, so the look vector is passed reversed.
            target.knockback(strength, -context.caster().getLookAngle().x, -context.caster().getLookAngle().z);
            target.hurtMarked = true;
        }
    }

    /**
     * {@code magicboom:cone_fire}: sets each target on fire for {@code duration_ticks}, plus the
     * Ignis artifact's extra burn when the caster carries it.
     */
    public static final class Fire extends ConeEffect {
        @Override
        protected void afterHit(SpellContext context, LivingEntity target) {
            target.igniteForTicks(context.spell().durationTicks()
                    + SchoolArtifacts.igniteBonus(context.caster()));
        }
    }
}
