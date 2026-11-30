package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Optional;

/**
 * {@code magicboom:armor_piercing_strike} ({@code shatter}): hits the entity the caster looks at.
 * The target's armor only counts for {@code 1 - armor_pierce} of its value; the reduction is worked
 * out here with vanilla's armor formula, and the result is dealt as armor-bypassing spell damage.
 */
public final class ArmorPiercingStrikeEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        Optional<LivingEntity> target = Targets.entityInSight(caster, context.scaled(context.spell().range()))
                .filter(entity -> Targets.mayAffect(caster, entity));
        if (target.isEmpty()) {
            return false;
        }
        LivingEntity victim = target.get();
        DamageSource source = SpellDamage.spell(context.level(), caster, caster);
        float armor = (float) (victim.getArmorValue() * (1.0 - context.spell().armorPierce()));
        float toughness = (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        float damage = CombatRules.getDamageAfterAbsorb(victim, (float) context.scaled(context.spell().damage()), source, armor, toughness);
        victim.hurt(SpellDamage.armorPiercing(context.level(), caster, caster), damage);
        return true;
    }
}
