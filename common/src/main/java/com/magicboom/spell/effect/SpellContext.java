package com.magicboom.spell.effect;

import com.magicboom.spell.Spell;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Everything an effect needs for one cast.
 *
 * @param power multiplier for the spell's numbers; verbal casting always uses 1.0
 */
public record SpellContext(ServerPlayer caster, Spell spell, double power) {
    public ServerLevel level() {
        return caster.serverLevel();
    }

    /**
     * Applies the cast power to one of the spell's numbers.
     */
    public double scaled(double base) {
        return base * power;
    }

    /**
     * Reports that this spell landed on another entity (for Reddo, {@link MirrorWard}). Every effect
     * that hits, moves, or changes another entity calls it once per target.
     */
    public void landed(LivingEntity target) {
        if (target != caster) {
            // Forbidden magic cast at a player counts double (docs/world.md section 6).
            if (spell.forbidden() && target instanceof ServerPlayer) {
                com.magicboom.progression.ForbiddenPoints.add(caster, spell.forbiddenPoints());
            }
            MirrorWard.landed(target, caster, spell.id());
            com.magicboom.spell.SpellFx.landed(target);
        }
    }
}
