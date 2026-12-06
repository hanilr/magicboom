package com.magicboom.spell.effect;

import com.magicboom.mana.ManaService;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * {@code magicboom:siphon} ({@code siphon}, Spoliare): takes mana from the player the caster looks
 * at, up to the spell's {@code absorb} value, and gives it to the caster. Any other target, or a
 * target with no mana, is a miss that costs nothing.
 */
public final class SiphonEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        Optional<ServerPlayer> target = Targets.entityInSight(caster, context.scaled(context.spell().range()))
                .filter(entity -> entity instanceof ServerPlayer && Targets.mayAffect(caster, entity))
                .map(entity -> (ServerPlayer) entity);
        if (target.isEmpty()) {
            return false;
        }
        double stolen = Math.min(context.spell().absorb(), ManaService.get(target.get()).current());
        if (stolen <= 0.0) {
            return false;
        }
        ManaService.set(target.get(), ManaService.get(target.get()).current() - stolen);
        ManaService.set(caster, ManaService.get(caster).current() + stolen);
        context.landed(target.get());
        return true;
    }
}
