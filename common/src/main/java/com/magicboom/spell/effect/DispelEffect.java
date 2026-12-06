package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;

/**
 * {@code magicboom:dispel} ({@code dispel}, Abigo): strips every status effect from the creature
 * the caster looks at. A target with no effect is a miss that costs nothing.
 */
public final class DispelEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        Optional<LivingEntity> target = Targets.entityInSight(caster, context.scaled(context.spell().range()))
                .filter(entity -> Targets.mayAffect(caster, entity) && !entity.getActiveEffects().isEmpty());
        target.ifPresent(entity -> {
            entity.removeAllEffects();
            context.landed(entity);
        });
        return target.isPresent();
    }
}
