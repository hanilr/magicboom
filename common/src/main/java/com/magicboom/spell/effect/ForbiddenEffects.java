package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import com.magicboom.entity.Familiar;
import com.magicboom.entity.ModEntities;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The forbidden spells that need code of their own ({@code docs/world.md} section 6): the others
 * ({@code curse}, {@code plague}, {@code nightmare}) are plain status spells. Numbers come from the
 * spell JSON, so a server can retune them.
 */
public final class ForbiddenEffects {
    private ForbiddenEffects() {
    }

    // --- Max-health changes that end by themselves -------------------------------------------------

    private record Shrink(ServerLevel level, LivingEntity entity, ResourceLocation id, long end) {
    }

    // Server thread only.
    private static final List<Shrink> SHRINKS = new ArrayList<>();
    private static int counter;

    public static void init() {
        TickEvent.SERVER_POST.register(server -> {
            if (SHRINKS.isEmpty() || server.getTickCount() % 10 != 0) {
                return;
            }
            SHRINKS.removeIf(shrink -> {
                boolean over = !shrink.entity().isAlive() || shrink.level().getGameTime() >= shrink.end();
                if (over) {
                    AttributeInstance health = shrink.entity().getAttribute(Attributes.MAX_HEALTH);
                    if (health != null) {
                        health.removeModifier(shrink.id());
                    }
                }
                return over;
            });
        });
        LifecycleEvent.SERVER_STOPPED.register(server -> SHRINKS.clear());
    }

    /** Changes an entity's max health by {@code amount} for {@code ticks}; the change is never saved. */
    static void changeMaxHealth(ServerLevel level, LivingEntity entity, double amount, int ticks) {
        AttributeInstance health = entity.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) {
            return;
        }
        ResourceLocation id = MagicBoom.id("forbidden_health_" + counter++);
        health.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        entity.setHealth(Math.min(entity.getHealth(), entity.getMaxHealth()));
        SHRINKS.add(new Shrink(level, entity, id, level.getGameTime() + ticks));
    }

    private static Optional<LivingEntity> aimed(SpellContext context) {
        return Targets.entityInSight(context.caster(), context.scaled(context.spell().range()))
                .filter(entity -> Targets.mayAffect(context.caster(), entity));
    }

    // --- Spells ----------------------------------------------------------------------------------

    /** {@code soul_drain}: damages the target and heals the caster by what it took. */
    public static final class SoulDrain implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            Optional<LivingEntity> target = aimed(context);
            target.ifPresent(entity -> {
                float before = entity.getHealth();
                DamageSource source = SpellDamage.spell(context.level(), context.caster(), context.caster());
                SpellDamage.deal(entity, source, (float) context.scaled(context.spell().damage()));
                context.caster().heal(Math.max(0.0F, before - Math.max(0.0F, entity.getHealth())));
                context.level().sendParticles(ParticleTypes.SOUL, entity.getX(), entity.getY() + 1.0, entity.getZ(), 12, 0.3, 0.6, 0.3, 0.05);
                context.landed(entity);
            });
            return target.isPresent();
        }
    }

    /**
     * {@code raise_dead} and {@code demon}: calls {@code absorb} servants ({@link Familiar} bodies,
     * no separate models yet) with {@code heal} health and {@code damage} attack for
     * {@code duration_ticks}. They are the caster's own, so a caster's earlier servants stay.
     */
    public static final class SummonServants implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            ServerPlayer caster = context.caster();
            int count = Math.max(1, (int) context.spell().absorb());
            for (int i = 0; i < count; i++) {
                Familiar servant = ModEntities.FAMILIAR.get().create(context.level());
                if (servant == null) {
                    return i > 0;
                }
                Vec3 spot = caster.position().add(caster.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(2.0))
                        .add((i - (count - 1) / 2.0) * 1.2, 0.0, 0.0);
                servant.moveTo(spot.x, spot.y, spot.z, caster.getYRot(), 0.0F);
                servant.bind(caster, context.spell().durationTicks());
                // After taming, which sets a wolf's own health.
                setBase(servant, Attributes.MAX_HEALTH, context.spell().heal());
                setBase(servant, Attributes.ATTACK_DAMAGE, context.spell().damage());
                servant.addEffect(new MobEffectInstance(MobEffects.GLOWING, context.spell().durationTicks(), 0, false, false));
                context.level().addFreshEntity(servant);
                context.level().sendParticles(ParticleTypes.SOUL, spot.x, spot.y + 0.5, spot.z, 16, 0.3, 0.5, 0.3, 0.04);
            }
            return true;
        }

        private static void setBase(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
            AttributeInstance instance = entity.getAttribute(attribute);
            if (instance != null && value > 0.0) {
                instance.setBaseValue(value);
            }
            entity.setHealth(entity.getMaxHealth());
        }
    }

    /** {@code dominate}: a non-boss mob turns on the nearest other enemy for a while. */
    public static final class Dominate implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            Optional<LivingEntity> found = aimed(context).filter(entity -> entity instanceof Mob && !Targets.isBoss(entity));
            if (found.isEmpty()) {
                return false;
            }
            Mob mob = (Mob) found.get();
            Optional<LivingEntity> victim = context.level().getEntitiesOfClass(LivingEntity.class,
                            mob.getBoundingBox().inflate(16.0),
                            other -> other != mob && other != context.caster() && other.isAlive() && other instanceof Enemy)
                    .stream().min(Comparator.comparingDouble(other -> other.distanceToSqr(mob)));
            mob.setTarget(victim.orElse(null));
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, context.spell().durationTicks(), 0, false, false));
            context.landed(mob);
            return true;
        }
    }

    /** {@code blood_pact}: pays 2 hearts for {@code absorb} mana and strength; refuses if that would kill. */
    public static final class BloodPact implements SpellEffect {
        public static final float COST = 4.0F;

        @Override
        public boolean apply(SpellContext context) {
            ServerPlayer caster = context.caster();
            if (caster.getHealth() <= COST) {
                return false;
            }
            caster.setHealth(caster.getHealth() - COST);
            com.magicboom.mana.ManaService.set(caster, com.magicboom.mana.ManaService.get(caster).current() + context.spell().absorb());
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, context.spell().durationTicks(), 0));
            context.level().sendParticles(ParticleTypes.DAMAGE_INDICATOR, caster.getX(), caster.getY() + 1.0, caster.getZ(), 8, 0.3, 0.5, 0.3, 0.1);
            return true;
        }
    }

    /** {@code oblivion}: kills a non-boss target below 20% health; any other target takes {@code damage}. */
    public static final class Oblivion implements SpellEffect {
        public static final float THRESHOLD = 0.2F;

        @Override
        public boolean apply(SpellContext context) {
            Optional<LivingEntity> target = aimed(context);
            target.ifPresent(entity -> {
                DamageSource source = SpellDamage.spell(context.level(), context.caster(), context.caster());
                boolean doomed = !Targets.isBoss(entity) && entity.getHealth() <= entity.getMaxHealth() * THRESHOLD;
                SpellDamage.deal(entity, source, doomed ? entity.getMaxHealth() * 100.0F : (float) context.scaled(context.spell().damage()));
                context.level().sendParticles(ParticleTypes.SQUID_INK, entity.getX(), entity.getY() + 1.0, entity.getZ(), 20, 0.3, 0.6, 0.3, 0.05);
                context.landed(entity);
            });
            return target.isPresent();
        }
    }

    /**
     * {@code soul_steal} and {@code withering}: lowers the target's max health by {@code absorb} for
     * {@code duration_ticks} (never below 2 health), and gives the caster {@code heal} extra max health.
     */
    public static final class StealHealth implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            Optional<LivingEntity> target = aimed(context);
            target.ifPresent(entity -> {
                double taken = Math.min(context.spell().absorb(), Math.max(0.0, entity.getMaxHealth() - 2.0));
                changeMaxHealth(context.level(), entity, -taken, context.spell().durationTicks());
                if (context.spell().heal() > 0.0 && taken > 0.0) {
                    changeMaxHealth(context.level(), context.caster(), Math.min(taken, context.spell().heal()), context.spell().durationTicks());
                }
                StatusEffects.apply(context, entity);
                context.level().sendParticles(ParticleTypes.SOUL, entity.getX(), entity.getY() + 1.0, entity.getZ(), 16, 0.3, 0.6, 0.3, 0.05);
                context.landed(entity);
            });
            return target.isPresent();
        }
    }

    /** {@code unmake}: erases the 3x3x3 of blocks around the block aimed at, where spells may break. */
    public static final class Unmake implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            ServerPlayer caster = context.caster();
            if (!com.magicboom.config.ServerConfigLoader.get().spellBlockDamage()) {
                return false;
            }
            Vec3 eye = caster.getEyePosition();
            BlockHitResult hit = context.level().clip(new ClipContext(eye,
                    eye.add(caster.getLookAngle().scale(context.scaled(context.spell().range()))),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
            if (hit.getType() != HitResult.Type.BLOCK) {
                return false;
            }
            int reach = (int) Math.max(1.0, Math.round(context.spell().radius()));
            int erased = 0;
            for (BlockPos pos : BlockPos.betweenClosed(hit.getBlockPos().offset(-reach, -reach, -reach), hit.getBlockPos().offset(reach, reach, reach))) {
                if (SpellBlocks.mayBreak(caster, pos)) {
                    context.level().removeBlock(pos, false);
                    erased++;
                }
            }
            if (erased > 0) {
                Vec3 center = Vec3.atCenterOf(hit.getBlockPos());
                context.level().sendParticles(ParticleTypes.SQUID_INK, center.x, center.y, center.z, 40, 1.0, 1.0, 1.0, 0.05);
            }
            return erased > 0;
        }
    }
}
