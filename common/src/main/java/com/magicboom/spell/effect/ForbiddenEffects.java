package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import com.magicboom.entity.Familiar;
import com.magicboom.entity.ModEntities;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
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
            if (server.getTickCount() % 10 != 0) {
                return;
            }
            hold();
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
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            SHRINKS.clear();
            DOMINATED.clear();
            PLAGUES.clear();
        });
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
                context.landed(entity);
            });
            return target.isPresent();
        }
    }

    /**
     * {@code raise_dead} and {@code demon}: calls {@code absorb} servants (a {@link Familiar}'s mind
     * in a skeleton's or a demon's body) with {@code heal} health and {@code damage} attack for
     * {@code duration_ticks}. They are the caster's own, so a caster's earlier servants stay.
     */
    public static final class SummonServants implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            ServerPlayer caster = context.caster();
            int count = Math.max(1, (int) context.spell().absorb());
            for (int i = 0; i < count; i++) {
                Familiar servant = (context.spell().id().getPath().equals("demon") ? ModEntities.DEMON_SERVANT : ModEntities.RISEN_DEAD)
                        .get().create(context.level());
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

    private record Dominated(ServerLevel level, Mob mob, ServerPlayer caster, long end) {
    }

    private record Plague(ServerLevel level, ServerPlayer caster, java.util.Set<LivingEntity> sick, List<MobEffectInstance> effects, long end) {
    }

    private static final List<Dominated> DOMINATED = new ArrayList<>();
    private static final List<Plague> PLAGUES = new ArrayList<>();
    private static final int MOST_SICK = 40;

    private static void turn(Mob mob, ServerPlayer caster) {
        mob.setTarget(mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(16.0),
                        other -> other != mob && other != caster && other.isAlive() && other instanceof Enemy)
                .stream().min(Comparator.comparingDouble(other -> other.distanceToSqr(mob))).orElse(null));
    }

    /** Holds every dominated mob to its new side, and lets the plague leap to whoever stands near the sick. */
    private static void hold() {
        DOMINATED.removeIf(held -> {
            boolean over = !held.mob().isAlive() || held.level().getGameTime() >= held.end();
            if (over) {
                held.mob().setTarget(null);
            } else {
                turn(held.mob(), held.caster());
            }
            return over;
        });
        PLAGUES.removeIf(plague -> {
            long left = plague.end() - plague.level().getGameTime();
            if (left <= 0) {
                return true;
            }
            for (LivingEntity host : List.copyOf(plague.sick())) {
                if (!host.isAlive() || plague.sick().size() >= MOST_SICK) {
                    continue;
                }
                for (LivingEntity near : plague.level().getEntitiesOfClass(LivingEntity.class, host.getBoundingBox().inflate(3.0),
                        other -> other != plague.caster() && !plague.sick().contains(other) && Targets.mayAffect(plague.caster(), other))) {
                    plague.sick().add(near);
                    plague.effects().forEach(effect -> near.addEffect(new MobEffectInstance(effect.getEffect(),
                            (int) Math.min(effect.getDuration(), left), effect.getAmplifier())));
                }
            }
            return false;
        });
    }

    /** {@code plague}: sickens those around, then spreads from each of them while it lasts. */
    public static final class Pestilence implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            if (!new StatusEffects.InArea().apply(context)) {
                return false;
            }
            ServerPlayer caster = context.caster();
            java.util.Set<LivingEntity> sick = new java.util.HashSet<>(context.level().getEntitiesOfClass(LivingEntity.class,
                    caster.getBoundingBox().inflate(context.scaled(context.spell().radius())),
                    other -> other != caster && other.hasEffect(MobEffects.POISON)));
            List<MobEffectInstance> carried = sick.stream().findFirst()
                    .<List<MobEffectInstance>>map(first -> first.getActiveEffects().stream().map(MobEffectInstance::new).toList())
                    .orElse(List.of());
            PLAGUES.add(new Plague(context.level(), caster, sick, carried, context.level().getGameTime() + context.spell().durationTicks()));
            return true;
        }
    }

    /** {@code dominate}: a non-boss mob turns on the nearest other enemy for as long as the spell lasts. */
    public static final class Dominate implements SpellEffect {
        @Override
        public boolean apply(SpellContext context) {
            Optional<LivingEntity> found = aimed(context).filter(entity -> entity instanceof Mob && !Targets.isBoss(entity));
            if (found.isEmpty()) {
                return false;
            }
            Mob mob = (Mob) found.get();
            turn(mob, context.caster());
            DOMINATED.add(new Dominated(context.level(), mob, context.caster(), context.level().getGameTime() + context.spell().durationTicks()));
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
            return erased > 0;
        }
    }
}
