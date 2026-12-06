package com.magicboom.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * The companion {@code familiar} (Suetus) summons: a tamed wolf that follows and defends its
 * caster, then fades. It saves its remaining life, so a restart neither keeps it forever nor
 * loses it early, and it goes at once when its owner is gone or in another dimension.
 */
public class Familiar extends Wolf {
    private int remainingTicks;

    public Familiar(EntityType<? extends Familiar> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Wolf.createAttributes();
    }

    /**
     * Binds the familiar to its caster for the given time.
     */
    public void bind(Player owner, int lifeTicks) {
        tame(owner);
        setHealth(getMaxHealth());
        this.remainingTicks = lifeTicks;
    }

    public UUID ownerId() {
        return getOwnerUUID();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || isDeadOrDying()) {
            return;
        }
        if (--remainingTicks <= 0 || getOwner() == null || getOwner().level() != level()) {
            discard();
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("magicboom_remaining", remainingTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        remainingTicks = tag.getInt("magicboom_remaining");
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
