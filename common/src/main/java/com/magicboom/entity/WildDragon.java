package com.magicboom.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.level.Level;

/**
 * The dragon of the overworld's rare roost. It flies and spits fire the way a ghast does; its size,
 * health and loot come from the roost template ({@code tools/lairs.py}).
 */
public class WildDragon extends Ghast {
    public WildDragon(EntityType<? extends WildDragon> type, Level level) {
        super(type, level);
        xpReward = 100;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        SoundEvent voice = ModSounds.voice(this, "ambient");
        return voice != null ? voice : SoundEvents.ENDER_DRAGON_GROWL;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        SoundEvent voice = ModSounds.voice(this, "hurt");
        return voice != null ? voice : SoundEvents.ENDER_DRAGON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        SoundEvent voice = ModSounds.voice(this, "death");
        return voice != null ? voice : SoundEvents.ENDER_DRAGON_DEATH;
    }
}
