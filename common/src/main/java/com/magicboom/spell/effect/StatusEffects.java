package com.magicboom.spell.effect;

import com.magicboom.spell.StatusEffectSpec;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The status effect spells: {@code target_status} ({@code bind}), {@code levitate},
 * {@code area_status} ({@code reveal}), {@code self_status} ({@code veil}), and {@code cleanse}.
 * The effects to apply come from the spell's {@code status_effects}; nothing is hardcoded here.
 */
public final class StatusEffects {
    private StatusEffects() {
    }

    /**
     * Gives the entity every status effect the spell lists. Ids are checked when spells load, so an
     * unknown one here is skipped.
     */
    static void apply(SpellContext context, LivingEntity target) {
        for (StatusEffectSpec spec : context.spell().statusEffects()) {
            lookup(spec).ifPresent(effect ->
                    target.addEffect(new MobEffectInstance(effect, spec.durationTicks(), spec.amplifier(), false, false, true), context.caster()));
        }
        context.landed(target);
    }

    /**
     * Gives the entity the listed status effects, credited to the source (the caster, or empty for
     * a projectile whose caster is gone). Used by spell projectiles, which carry their own copy.
     */
    public static void applyAll(List<StatusEffectSpec> specs, LivingEntity target, net.minecraft.world.entity.Entity source) {
        for (StatusEffectSpec spec : specs) {
            lookup(spec).ifPresent(effect ->
                    target.addEffect(new MobEffectInstance(effect, spec.durationTicks(), spec.amplifier(), false, false, true), source));
        }
    }

    static Optional<Holder.Reference<MobEffect>> lookup(StatusEffectSpec spec) {
        return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT, spec.id()));
    }

    /**
     * Whether a status effect id names a registered effect, for the spell loader.
     */
    public static boolean exists(StatusEffectSpec spec) {
        return lookup(spec).isPresent();
    }

    /**
     * {@code magicboom:target_status}: the entity the caster looks at gets the spell's effects.
     */
    public static final class OnTarget implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            ServerPlayer caster = context.caster();
            Optional<LivingEntity> target = Targets.entityInSight(caster, context.scaled(context.spell().range()))
                    .filter(entity -> Targets.mayAffect(caster, entity));
            target.ifPresent(entity -> StatusEffects.apply(context, entity));
            return target.isPresent();
        }
    }

    /**
     * {@code magicboom:confuse} ({@code confuse}, Perturbo): like {@code target_status}, but bosses
     * are not affected.
     */
    public static final class OnNonBoss implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            ServerPlayer caster = context.caster();
            Optional<LivingEntity> target = Targets.entityInSight(caster, context.scaled(context.spell().range()))
                    .filter(entity -> Targets.mayAffect(caster, entity) && !Targets.isBoss(entity));
            target.ifPresent(entity -> StatusEffects.apply(context, entity));
            return target.isPresent();
        }
    }

    /**
     * {@code magicboom:target_damage_status} ({@code crush}, Contere): the entity the caster looks at
     * takes the spell's damage and gets its effects. A miss costs nothing.
     */
    public static final class DamageAndStatus implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            ServerPlayer caster = context.caster();
            Optional<LivingEntity> target = Targets.entityInSight(caster, context.scaled(context.spell().range()))
                    .filter(entity -> Targets.mayAffect(caster, entity));
            target.ifPresent(entity -> {
                SpellDamage.deal(entity, SpellDamage.spell(context.level(), caster, caster), (float) context.scaled(context.spell().damage()));
                StatusEffects.apply(context, entity);
            });
            return target.isPresent();
        }
    }

    /**
     * {@code magicboom:levitate}: the entity the caster looks at, or the caster when nothing is in
     * reach ({@code docs/design.md} section 7: "lifts the target or the caster"). Aiming at a player
     * the caster may not affect is a miss, not a reason to lift the caster.
     */
    public static final class Levitate implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            ServerPlayer caster = context.caster();
            Optional<LivingEntity> aimed = Targets.entityInSight(caster, context.scaled(context.spell().range()),
                    entity -> entity.getRootVehicle() != caster.getRootVehicle());
            if (aimed.isPresent() && !Targets.mayAffect(caster, aimed.get())) {
                return false;
            }
            StatusEffects.apply(context, aimed.orElse(caster));
            return true;
        }
    }

    /**
     * {@code magicboom:area_status}: every mob within {@code radius} of the caster gets the spell's
     * effects. Players are not mobs, so they are left alone.
     */
    public static final class InArea implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            ServerPlayer caster = context.caster();
            List<LivingEntity> targets = Targets.inRadius(caster, context.scaled(context.spell().radius()),
                    entity -> entity instanceof Mob && Targets.mayAffect(caster, entity));
            targets.forEach(entity -> StatusEffects.apply(context, entity));
            // An area spell is cast even when nobody stands in it.
            return true;
        }
    }

    /**
     * {@code magicboom:self_status}: the caster gets the spell's effects.
     */
    public static final class OnSelf implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            StatusEffects.apply(context, context.caster());
            return true;
        }
    }

    /**
     * {@code magicboom:cleanse}: removes every harmful effect from the caster and keeps the rest.
     * With nothing harmful to remove the spell finds no target and costs nothing.
     */
    public static final class Cleanse implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            List<Holder<MobEffect>> harmful = new ArrayList<>();
            for (MobEffectInstance instance : context.caster().getActiveEffects()) {
                if (instance.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                    harmful.add(instance.getEffect());
                }
            }
            harmful.forEach(context.caster()::removeEffect);
            return !harmful.isEmpty();
        }
    }
}
