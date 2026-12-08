package com.magicboom.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
 * The Stone Sentinel, the Terra elite ({@code docs/world.md} section 11; M8 design): a heavy stone
 * figure that walks up to its prey and strikes (30 HP, 6 damage, 4 armor). Its special ability,
 * Stone slam, every {@link #SLAM_INTERVAL} ticks hurts every player within {@link #SLAM_RANGE}
 * blocks for {@link #SLAM_DAMAGE} damage and slows them for {@link #SLAM_SLOW_TICKS} ticks.
 */
public class StoneSentinel extends Monster {
    public static final int SLAM_INTERVAL = com.magicboom.config.Balance.i("StoneSentinel.SLAM_INTERVAL", 160);
    public static final double SLAM_RANGE = com.magicboom.config.Balance.d("StoneSentinel.SLAM_RANGE", 4.0);
    public static final float SLAM_DAMAGE = com.magicboom.config.Balance.f("StoneSentinel.SLAM_DAMAGE", 4.0F);
    public static final int SLAM_SLOW_TICKS = com.magicboom.config.Balance.i("StoneSentinel.SLAM_SLOW_TICKS", 60);

    private int slamTimer = SLAM_INTERVAL;

    public StoneSentinel(EntityType<? extends StoneSentinel> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (--slamTimer > 0) {
            return;
        }
        slamTimer = SLAM_INTERVAL;
        stoneSlam();
    }

    /**
     * A shock around the Sentinel: every player within {@link #SLAM_RANGE} blocks is hurt once and
     * slowed. Returns how many it hit; a spectator or a creative player is not hit.
     */
    public int stoneSlam() {
        if (!(level() instanceof ServerLevel server)) {
            return 0;
        }
        int hit = 0;
        // The server keeps the level's players in its own list; a level entity query does not
        // always see them (a GameTest mock player, for one).
        for (ServerPlayer player : server.players()) {
            if (!player.isAlive() || player.isSpectator() || player.distanceTo(this) > SLAM_RANGE) {
                continue;
            }
            if (!player.hurt(damageSources().mobAttack(this), SLAM_DAMAGE)) {
                continue;
            }
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLAM_SLOW_TICKS, 1), this);
            hit++;
        }
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2.0 * i / 24.0;
            double x = getX() + Math.cos(angle) * SLAM_RANGE;
            double z = getZ() + Math.sin(angle) * SLAM_RANGE;
            server.sendParticles(ParticleTypes.CRIT, x, getY() + 0.3, z, 2, 0.1, 0.1, 0.1, 0.0);
        }
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 0.6F);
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
