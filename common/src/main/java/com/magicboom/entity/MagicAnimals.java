package com.magicboom.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.Level;

/** The Regnum's three passive creatures: vanilla farm animals' ways in a magical coat. */
public final class MagicAnimals {
    private MagicAnimals() {
    }

    static net.minecraft.sounds.SoundEvent voice(net.minecraft.world.entity.Entity entity, String kind, net.minecraft.sounds.SoundEvent fallback) {
        net.minecraft.sounds.SoundEvent voice = ModSounds.voice(entity, kind);
        return voice != null ? voice : fallback;
    }

    public static final class Mooncalf extends Cow {
        public Mooncalf(EntityType<? extends Mooncalf> type, Level level) {
            super(type, level);
        }

        @Override
        public Cow getBreedOffspring(ServerLevel level, AgeableMob partner) {
            return ModEntities.MOONCALF.get().create(level);
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return MagicAnimals.voice(this, "ambient", super.getAmbientSound());
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
            return MagicAnimals.voice(this, "hurt", super.getHurtSound(source));
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getDeathSound() {
            return MagicAnimals.voice(this, "death", super.getDeathSound());
        }
    }

    public static final class EmberBoar extends Pig {
        public EmberBoar(EntityType<? extends EmberBoar> type, Level level) {
            super(type, level);
        }

        @Override
        public Pig getBreedOffspring(ServerLevel level, AgeableMob partner) {
            return ModEntities.EMBER_BOAR.get().create(level);
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return MagicAnimals.voice(this, "ambient", super.getAmbientSound());
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
            return MagicAnimals.voice(this, "hurt", super.getHurtSound(source));
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getDeathSound() {
            return MagicAnimals.voice(this, "death", super.getDeathSound());
        }
    }

    public static final class Glimmerfowl extends Chicken {
        public Glimmerfowl(EntityType<? extends Glimmerfowl> type, Level level) {
            super(type, level);
        }

        @Override
        public Chicken getBreedOffspring(ServerLevel level, AgeableMob partner) {
            return ModEntities.GLIMMERFOWL.get().create(level);
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return MagicAnimals.voice(this, "ambient", super.getAmbientSound());
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
            return MagicAnimals.voice(this, "hurt", super.getHurtSound(source));
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getDeathSound() {
            return MagicAnimals.voice(this, "death", super.getDeathSound());
        }
    }
}
