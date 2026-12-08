package com.magicboom.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.phys.Vec3;

/**
 * The Thread Weaver, the Arcanum elite ({@code docs/world.md} section 11; M7c design): a robed rune
 * figure that walks up to its prey and strikes (30 HP, 6 damage; owner tuning, 2026-12-01). Its special ability, Thread bind,
 * every {@link #BIND_INTERVAL} ticks ties its target in place for {@link #BIND_TICKS} ticks (the
 * {@code bind} spell's slowness) and pulls them {@link #PULL_DISTANCE} blocks toward itself, when
 * they are within {@link #BIND_RANGE} blocks.
 */
public class ThreadWeaver extends Monster {
    public static final int BIND_INTERVAL = com.magicboom.config.Balance.i("ThreadWeaver.BIND_INTERVAL", 160);
    public static final int BIND_TICKS = com.magicboom.config.Balance.i("ThreadWeaver.BIND_TICKS", 40);
    public static final int BIND_AMPLIFIER = com.magicboom.config.Balance.i("ThreadWeaver.BIND_AMPLIFIER", 9);
    public static final double BIND_RANGE = com.magicboom.config.Balance.d("ThreadWeaver.BIND_RANGE", 12.0);
    public static final double PULL_DISTANCE = com.magicboom.config.Balance.d("ThreadWeaver.PULL_DISTANCE", 3.0);
    // The pull never brings the player nearer than this.
    private static final double PULL_CLOSEST = com.magicboom.config.Balance.d("ThreadWeaver.PULL_CLOSEST", 1.5);

    private int bindTimer = BIND_INTERVAL;

    public ThreadWeaver(EntityType<? extends ThreadWeaver> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.ARMOR, 2.0)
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
        if (--bindTimer > 0) {
            return;
        }
        bindTimer = BIND_INTERVAL;
        LivingEntity target = getTarget();
        if (target instanceof ServerPlayer player) {
            bind(player);
        }
    }

    /**
     * Thread bind: ties the player in place and pulls them toward the Weaver. Returns false, doing
     * nothing, when they are out of reach or a spectator. It only aims at its target, and mobs never
     * target creative players.
     */
    public boolean bind(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.level() != level()
                || player.distanceTo(this) > BIND_RANGE) {
            return false;
        }
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, BIND_TICKS, BIND_AMPLIFIER), this);
        Vec3 toWeaver = position().subtract(player.position());
        double flat = Math.sqrt(toWeaver.x * toWeaver.x + toWeaver.z * toWeaver.z);
        double pull = Math.min(PULL_DISTANCE, Math.max(0.0, flat - PULL_CLOSEST));
        if (pull > 0.0) {
            Vec3 step = new Vec3(toWeaver.x / flat * pull, 0.0, toWeaver.z / flat * pull);
            Vec3 to = player.position().add(step);
            if (level().noCollision(player, player.getBoundingBox().move(step))) {
                player.teleportTo(to.x, to.y, to.z);
            }
        }
        if (level() instanceof ServerLevel server) {
            Vec3 from = player.position();
            for (int i = 0; i <= 8; i++) {
                Vec3 at = from.lerp(position(), i / 8.0).add(0.0, 1.0, 0.0);
                server.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0.0);
            }
        }
        playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 1.2F);
        return true;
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
