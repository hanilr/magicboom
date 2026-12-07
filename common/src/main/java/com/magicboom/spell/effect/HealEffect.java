package com.magicboom.spell.effect;

/**
 * {@code magicboom:heal}: restores the caster's health by the spell's {@code heal} value.
 */
public final class HealEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        if (context.caster().getHealth() >= context.caster().getMaxHealth()) {
            return false;
        }
        context.caster().heal((float) (context.scaled(context.spell().heal())
                * com.magicboom.item.SchoolArtifacts.healingMultiplier(context.caster())));
        return true;
    }
}
