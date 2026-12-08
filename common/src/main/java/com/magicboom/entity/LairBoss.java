package com.magicboom.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A boss of one of the Regnum's lairs: a boss bar, a turn of skills that comes faster once it is
 * below half health, telegraphed strikes that can be dodged, and a leash to its lair.
 */
public abstract class LairBoss extends Monster {
    private static final double SIGHT = com.magicboom.config.Balance.d("LairBoss.SIGHT", 40.0);
    private static final double LEASH = com.magicboom.config.Balance.d("LairBoss.LEASH", 34.0);
    private static final int CAST_EVENT = 90;
    private static final int CAST_TICKS = com.magicboom.config.Balance.i("LairBoss.CAST_TICKS", 30);

    private record Pending(int due, Runnable action) {
    }

    private final ServerBossEvent bar;
    private final List<Pending> pending = new ArrayList<>();
    private BlockPos home;
    private int skillTimer = 60;
    private int next;
    private int castSkill = -1;
    private int castStart = -CAST_TICKS;

    protected LairBoss(EntityType<? extends LairBoss> type, Level level, BossEvent.BossBarColor color) {
        super(type, level);
        bar = new ServerBossEvent(getDisplayName(), color, BossEvent.BossBarOverlay.PROGRESS);
        xpReward = 150;
        setPersistenceRequired();
    }

    public abstract int skillCount();

    /** Uses one skill on these victims. Server side; GameTests call it directly. */
    public abstract void useSkill(int skill, List<LivingEntity> victims);

    protected int skillDelay() {
        return enraged() ? 55 : 90;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id >= CAST_EVENT && id < CAST_EVENT + 10) {
            castSkill = id - CAST_EVENT;
            castStart = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** The skill being acted out at this age, or -1. Client side. */
    public int castSkill(float age) {
        return age - castStart < CAST_TICKS ? castSkill : -1;
    }

    /** 0 at rest, rising to 1 halfway through a skill. Client side. */
    public float castPose(float age) {
        float done = (age - castStart) / CAST_TICKS;
        return done >= 0 && done < 1 ? (float) Math.sin(done * Math.PI) : 0;
    }

    public boolean enraged() {
        return getHealth() < getMaxHealth() * 0.5F;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    protected BlockPos home() {
        return home != null ? home : blockPosition();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (home == null) {
            home = blockPosition();
        }
        bar.setProgress(getHealth() / getMaxHealth());
        if (home.distToCenterSqr(position()) > LEASH * LEASH) {
            teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        }
        for (Pending due : List.copyOf(pending)) {
            if (due.due() <= tickCount) {
                pending.remove(due);
                due.action().run();
            }
        }
        List<LivingEntity> victims = victims();
        if (!victims.isEmpty() && --skillTimer <= 0) {
            skillTimer = skillDelay();
            int skill = next++ % skillCount();
            // Tells the clients which skill to act out.
            level().broadcastEntityEvent(this, (byte) (CAST_EVENT + skill));
            playSound(getAmbientSound(), getSoundVolume(), 0.9F);
            useSkill(skill, victims);
        }
    }

    private List<LivingEntity> victims() {
        List<LivingEntity> victims = new ArrayList<>();
        for (ServerPlayer player : ((ServerLevel) level()).players()) {
            if (player.isAlive() && !player.isCreative() && !player.isSpectator() && player.distanceToSqr(this) <= SIGHT * SIGHT) {
                victims.add(player);
            }
        }
        return victims;
    }

    protected void after(int ticks, Runnable action) {
        pending.add(new Pending(tickCount + ticks, action));
    }

    protected void burst(ParticleOptions particle, Vec3 at, int count, double spread) {
        ((ServerLevel) level()).sendParticles(particle, at.x, at.y, at.z, count, spread, spread * 0.3, spread, 0.02);
    }

    /** Hurts every player within the radius of the spot; creatures of the lair are never hit. */
    protected void strike(Vec3 at, double radius, float damage, Consumer<LivingEntity> also) {
        for (Player victim : level().getEntitiesOfClass(Player.class, new AABB(at, at).inflate(radius),
                player -> player.isAlive() && player.position().distanceToSqr(at) <= radius * radius)) {
            if (victim.hurt(damageSources().mobAttack(this), damage)) {
                also.accept(victim);
            }
        }
    }

    /** A strike announced first: the spot smoulders for the delay, then hits whoever stayed. */
    protected void marked(Vec3 at, int delay, double radius, float damage, ParticleOptions warning, ParticleOptions hit,
                          SoundEvent sound, Consumer<LivingEntity> also) {
        burst(warning, at.add(0, 0.2, 0), 30, radius * 0.5);
        after(delay, () -> {
            burst(hit, at.add(0, 0.5, 0), 24, radius * 0.5);
            level().playSound(null, BlockPos.containing(at), sound, getSoundSource(), 1.5F, 0.8F);
            strike(at, radius, damage, also);
        });
    }

    protected void summon(EntityType<? extends Mob> type, int count, int most) {
        ServerLevel level = (ServerLevel) level();
        int there = level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(32), mob -> mob.getType() == type).size();
        for (int i = 0; i < Math.min(count, most - there); i++) {
            Mob mob = type.create(level);
            if (mob != null) {
                mob.moveTo(getX() + (i % 2 == 0 ? 3 : -3), getY(), getZ(), getYRot(), 0);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                level.addFreshEntity(mob);
            }
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.putLong("Home", home.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : null;
        bar.setName(getDisplayName());
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected float getSoundVolume() {
        return 4.0F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 140;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.voice(this, "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.voice(this, "hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.voice(this, "death");
    }
}
