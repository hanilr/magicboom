package com.magicboom.entity;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The walkers that belong to one ground forest or one cave ruin ({@code docs/world.md} section 4.3).
 * Each kind has its own health, damage and a curse its hits leave on a player.
 */
public abstract class ForestStalker extends Monster {
    protected ForestStalker(EntityType<? extends ForestStalker> type, Level level) {
        super(type, level);
    }

    protected static AttributeSupplier.Builder attributes(double health, double damage, double speed) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    protected abstract net.minecraft.sounds.SoundEvent ambient();

    protected abstract net.minecraft.sounds.SoundEvent hurt();

    protected abstract net.minecraft.sounds.SoundEvent death();

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return ambient();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return hurt();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return death();
    }

    /** What a hit leaves on the player (or heals in the stalker); nothing by default. */
    protected void afterHit(LivingEntity target, float damage) {
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            afterHit(living, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        }
        return hit;
    }

    /** The Black Forest's stalker: a hit blinds for 4 seconds. */
    public static final class Lurker extends ForestStalker {
        public Lurker(EntityType<? extends Lurker> type, Level level) {
            super(type, level);
        }

        @Override
        protected net.minecraft.sounds.SoundEvent ambient() {
            return ModSounds.LURKER_AMBIENT.get();
        }

        @Override
        protected net.minecraft.sounds.SoundEvent hurt() {
            return ModSounds.LURKER_HURT.get();
        }

        @Override
        protected net.minecraft.sounds.SoundEvent death() {
            return ModSounds.LURKER_DEATH.get();
        }

        public static AttributeSupplier.Builder createAttributes() {
            return attributes(26.0, 5.0, 0.27);
        }

        @Override
        protected void afterHit(LivingEntity target, float damage) {
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80));
        }
    }

    /** The Blood Forest's reaver: heals by what it deals. */
    public static final class Reaver extends ForestStalker {
        public Reaver(EntityType<? extends Reaver> type, Level level) {
            super(type, level);
        }

        @Override
        protected net.minecraft.sounds.SoundEvent ambient() {
            return ModSounds.REAVER_AMBIENT.get();
        }

        @Override
        protected net.minecraft.sounds.SoundEvent hurt() {
            return ModSounds.REAVER_HURT.get();
        }

        @Override
        protected net.minecraft.sounds.SoundEvent death() {
            return ModSounds.REAVER_DEATH.get();
        }

        public static AttributeSupplier.Builder createAttributes() {
            return attributes(30.0, 6.0, 0.3);
        }

        @Override
        protected void afterHit(LivingEntity target, float damage) {
            heal(damage * 0.5F);
        }
    }

    /** The Ghost Forest's phantom: a hit chills (slowness) for 5 seconds. */
    public static final class Phantom extends ForestStalker {
        public Phantom(EntityType<? extends Phantom> type, Level level) {
            super(type, level);
        }

        @Override
        protected net.minecraft.sounds.SoundEvent ambient() {
            return ModSounds.PHANTOM_AMBIENT.get();
        }

        @Override
        protected net.minecraft.sounds.SoundEvent hurt() {
            return ModSounds.PHANTOM_HURT.get();
        }

        @Override
        protected net.minecraft.sounds.SoundEvent death() {
            return ModSounds.PHANTOM_DEATH.get();
        }

        public static AttributeSupplier.Builder createAttributes() {
            return attributes(22.0, 4.0, 0.26);
        }

        @Override
        protected void afterHit(LivingEntity target, float damage) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
        }
    }

    /** What stands guard in a cave ruin: slow, heavy, and hard to knock back. */
    public static final class RuinWarden extends ForestStalker {
        public RuinWarden(EntityType<? extends RuinWarden> type, Level level) {
            super(type, level);
            setPersistenceRequired();
        }

        @Override
        protected net.minecraft.sounds.SoundEvent ambient() {
            return ModSounds.WARDEN_AMBIENT.get();
        }

        @Override
        protected net.minecraft.sounds.SoundEvent hurt() {
            return ModSounds.WARDEN_HURT.get();
        }

        @Override
        protected net.minecraft.sounds.SoundEvent death() {
            return ModSounds.WARDEN_DEATH.get();
        }

        public static AttributeSupplier.Builder createAttributes() {
            return attributes(70.0, 9.0, 0.22).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.ARMOR, 6.0);
        }

        @Override
        protected void afterHit(LivingEntity target, float damage) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120));
        }
    }
}
