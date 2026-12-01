package com.magicboom.progression;

import com.magicboom.MagicBoom;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.spell.effect.SpellDamage;
import dev.architectury.event.EventResult;
import com.magicboom.entity.PolymorphChicken;
import dev.architectury.event.events.common.EntityEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * What spell damage earns or costs (owner decisions, 2026-11-30):
 * <ul>
 *     <li>killing any mob with a spell gives the spell kill XP; players do not count;</li>
 *     <li>the caster's first damaging spell hit on a villager-type creature (the
 *     {@code magicboom:peaceful} entity type tag) adds 1 forbidden point, and killing one with a
 *     spell adds 1 more.</li>
 * </ul>
 * Only damage whose type is a Magic Boom spell type counts, and only with a player behind it; a
 * burn or fall that follows a spell is not a spell kill.
 */
public final class SpellKills {
    /**
     * Villager-type creatures that must not be harmed with magic; a datapack can change the list.
     */
    public static final TagKey<EntityType<?>> PEACEFUL = TagKey.create(Registries.ENTITY_TYPE, MagicBoom.id("peaceful"));

    // Marks a creature already harmed by a caster; saved with the entity, so a relog keeps it.
    private static final String HARMED_TAG = "magicboom.harmed.";

    private SpellKills() {
    }

    public static void init() {
        EntityEvent.LIVING_DEATH.register(SpellKills::onDeath);
    }

    /**
     * Called by {@code SpellDamage.deal} after a spell hit that really hurt its target: the caster's
     * first such hit on a villager-type creature costs a point. A hit the target shrugged off (an
     * invulnerable villager, a hit during its invulnerability frames) never reaches here.
     */
    public static void spellHitLanded(Entity target, DamageSource source) {
        if (SpellDamage.isSpell(source) && source.getEntity() instanceof ServerPlayer caster
                && target.getType().is(PEACEFUL) && target.addTag(HARMED_TAG + caster.getStringUUID())) {
            ForbiddenPoints.add(caster, 1);
        }
    }

    private static EventResult onDeath(LivingEntity entity, DamageSource source) {
        if (entity.level().isClientSide() || !SpellDamage.isSpell(source)
                || !(source.getEntity() instanceof ServerPlayer caster) || !(entity instanceof Mob)
                // A Pullus chicken stands in for a mob; the mob's own death counts instead.
                || entity instanceof PolymorphChicken) {
            return EventResult.pass();
        }
        WizardXp.grant(caster, ServerConfigLoader.get().xpSpellKill());
        if (entity.getType().is(PEACEFUL)) {
            ForbiddenPoints.add(caster, 1);
        }
        return EventResult.pass();
    }
}
