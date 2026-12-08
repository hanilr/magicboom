package com.magicboom.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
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
 * The Light Herald, the Lumen elite: 30 health, 6 melee damage, and every 8 seconds a Radiant pulse
 * that hurts (4) and dazzles (3 s of blindness) every player within 5 blocks (docs/world.md section 5.3, M8).
 */
public class LightWarden extends Monster {
    public static final int PULSE_INTERVAL = com.magicboom.config.Balance.i("LightWarden.PULSE_INTERVAL", 160);
    public static final double PULSE_RANGE = com.magicboom.config.Balance.d("LightWarden.PULSE_RANGE", 5.0);
    public static final float PULSE_DAMAGE = com.magicboom.config.Balance.f("LightWarden.PULSE_DAMAGE", 4.0F);
    public static final int PULSE_BLIND_TICKS = com.magicboom.config.Balance.i("LightWarden.PULSE_BLIND_TICKS", 60);
    private int pulseTimer = PULSE_INTERVAL;

    public LightWarden(EntityType<? extends LightWarden> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (--pulseTimer > 0) {
            return;
        }
        pulseTimer = PULSE_INTERVAL;
        radiantPulse();
    }

    /** Hurts and throws back every player within the ring's range; returns how many it hit. */
    public int radiantPulse() {
        if (!(level() instanceof ServerLevel server)) {
            return 0;
        }
        int hit = 0;
        for (ServerPlayer player : server.players()) {
            if (!player.isAlive() || player.isSpectator() || player.distanceTo(this) > PULSE_RANGE) {
                continue;
            }
            if (!player.hurt(damageSources().mobAttack(this), PULSE_DAMAGE)) {
                continue;
            }
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, PULSE_BLIND_TICKS, 0), this);
            hit++;
        }
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2.0 * i / 24.0;
            server.sendParticles(ParticleTypes.END_ROD, getX() + Math.cos(angle) * PULSE_RANGE, getY() + 0.5,
                    getZ() + Math.sin(angle) * PULSE_RANGE, 2, 0.1, 0.1, 0.1, 0.0);
        }
        playSound(SoundEvents.BEACON_ACTIVATE, 1.0F, 0.8F);
        return hit;
    }

    // Voices from tools/sounds.py; a creature without one keeps the vanilla sound.
    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        net.minecraft.sounds.SoundEvent voice = com.magicboom.entity.ModSounds.voice(this, "ambient");
        return voice != null ? voice : super.getAmbientSound();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        net.minecraft.sounds.SoundEvent voice = com.magicboom.entity.ModSounds.voice(this, "hurt");
        return voice != null ? voice : super.getHurtSound(source);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        net.minecraft.sounds.SoundEvent voice = com.magicboom.entity.ModSounds.voice(this, "death");
        return voice != null ? voice : super.getDeathSound();
    }
}
