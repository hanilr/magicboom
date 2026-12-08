package com.magicboom.entity;

import com.magicboom.config.ServerConfigLoader;
import com.magicboom.progression.ForbiddenPoints;
import com.magicboom.progression.WizardXp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * The enemy of the daily forbidden fight ({@code docs/balance.md} section 3). One entity serves all
 * four tiers: {@link #setTier} sets its health and damage (30/4, 60/6, 100/8, 160/11). It hunts only
 * the player it was sent for. Killing it takes a forbidden point and gives XP; dying to it adds a
 * point. Escaping changes nothing, and it stays in the world until the next dawn, so fights never
 * pile up behind a player who keeps fleeing.
 */
public class DreadEnemy extends Monster {
    public static final int[] HEALTH = {0, 30, 60, 100, 160};
    public static final int[] DAMAGE = {0, 4, 6, 8, 11};

    private UUID owner;
    private int tier = 1;
    // The in-game day it was sent on; the maximum for one that was not sent (spawn egg), which never leaves.
    private long day = Long.MAX_VALUE;

    public DreadEnemy(EntityType<? extends DreadEnemy> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH[1])
                .add(Attributes.ATTACK_DAMAGE, DAMAGE[1])
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    /** Sends the enemy after a player at the given tier (1 to 4). */
    public void send(ServerPlayer player, int tier) {
        this.owner = player.getUUID();
        this.tier = Math.max(1, Math.min(4, tier));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH[this.tier]);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DAMAGE[this.tier]);
        setHealth(getMaxHealth());
        day = WizardXp.currentDay(player);
        setTarget(player);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (com.magicboom.progression.GameDay.of(getServer()) > day) {
            discard();
        }
    }

    public int tier() {
        return tier;
    }

    public UUID owner() {
        return owner;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, ServerPlayer.class, 0, true, false,
                target -> owner != null && owner.equals(target.getUUID())));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide() || owner == null) {
            return;
        }
        Entity killer = source.getEntity();
        if (killer instanceof ServerPlayer player && owner.equals(player.getUUID())) {
            ForbiddenPoints.set(player, Math.max(0, ForbiddenPoints.get(player) - 1));
            WizardXp.grant(player, ServerConfigLoader.get().xpForbiddenWin());
            player.sendSystemMessage(Component.translatable("message.magicboom.dread.won"));
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living && !living.isAlive() && living instanceof ServerPlayer player
                && owner != null && owner.equals(player.getUUID())) {
            ForbiddenPoints.add(player, 1);
        }
        return hit;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Tier", tier);
        tag.putLong("Day", day);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        tier = Math.max(1, Math.min(4, tag.getInt("Tier")));
        day = tag.contains("Day") ? tag.getLong("Day") : Long.MAX_VALUE;
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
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
