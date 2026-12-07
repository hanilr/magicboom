package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;

/**
 * {@code magicboom:lightning_strike} ({@code thunder}): calls lightning down on the entity the
 * caster looks at. The bolt is only a visual (no fire, no charged creepers, no bystanders hit), drawn by the
 * client; the spell's damage goes to the target alone.
 */
public final class LightningStrikeEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        Optional<LivingEntity> target = Targets.entityInSight(caster, context.scaled(context.spell().range()))
                .filter(entity -> Targets.mayAffect(caster, entity));
        if (target.isEmpty()) {
            return false;
        }
        LivingEntity victim = target.get();
        SpellDamage.deal(victim, SpellDamage.spell(context.level(), caster, caster), (float) context.scaled(context.spell().damage()));
        context.landed(victim);
        // The thunder the vanilla bolt entity used to play; the flash is the client's own.
        context.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER, net.minecraft.sounds.SoundSource.WEATHER, 4.0F, 1.0F);
        context.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_IMPACT, net.minecraft.sounds.SoundSource.WEATHER, 2.0F, 1.0F);
        return true;
    }
}
