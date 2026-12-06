package com.magicboom.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * The chicken a mob becomes under Pullus ({@code polymorph}). It carries the whole saved mob and
 * turns back into it, where it stands, when the spell's time runs out. The saved mob travels with
 * the chicken through chunk unloads and restarts.
 *
 * <p>Killing the chicken kills the mob (owner decision, 2026-12-01): the mob comes back and dies
 * from the same damage at once, so its own loot drops and a spell kill counts as one. The chicken
 * itself drops nothing, gives no experience, lays no eggs, and cannot be bred. A chicken that holds
 * no mob (made by a command) vanishes.
 */
public class PolymorphChicken extends Chicken {
    private static final String ORIGINAL = "magicboom_original";
    private static final String REMAINING = "magicboom_remaining";

    private CompoundTag original;
    private int remainingTicks;

    public PolymorphChicken(EntityType<? extends PolymorphChicken> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    /**
     * Stores the mob this chicken stands in for and how long the change lasts.
     */
    public void hold(CompoundTag savedMob, int ticks) {
        this.original = savedMob.copy();
        this.remainingTicks = ticks;
    }

    /** The saved mob, for tests. */
    public Optional<CompoundTag> original() {
        return Optional.ofNullable(original).map(CompoundTag::copy);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || isRemoved() || isDeadOrDying()) {
            return;
        }
        // Chickens lay an egg when this reaches zero; a stand-in never does.
        eggTime = Integer.MAX_VALUE;
        if (original == null) {
            discard();
            return;
        }
        if (--remainingTicks <= 0) {
            restore().ifPresent(mob -> discard());
        }
    }

    /**
     * Puts the saved mob back into the level where the chicken stands, facing the same way.
     */
    private Optional<Entity> restore() {
        ServerLevel level = (ServerLevel) level();
        Optional<Entity> mob = EntityType.create(original, level);
        if (mob.isEmpty()) {
            return Optional.empty();
        }
        Entity entity = mob.get();
        entity.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
        if (!level.addFreshEntity(entity)) {
            return Optional.empty();
        }
        original = null;
        return mob;
    }

    @Override
    public void die(DamageSource source) {
        boolean wasAlive = !isRemoved() && !dead;
        super.die(source);
        if (!wasAlive || level().isClientSide() || original == null) {
            return;
        }
        restore().ifPresent(mob -> {
            if (mob instanceof LivingEntity living && living.isInvulnerableTo(source)) {
                // A mob that could not have been hurt by this survives its chicken.
                return;
            }
            if (mob instanceof LivingEntity living) {
                if (source.getEntity() instanceof Player player) {
                    living.setLastHurtByPlayer(player);
                }
                living.setHealth(0.0F);
                living.die(source);
            } else {
                mob.discard();
            }
        });
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (original != null) {
            tag.put(ORIGINAL, original.copy());
        }
        tag.putInt(REMAINING, remainingTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        original = tag.contains(ORIGINAL, Tag.TAG_COMPOUND) ? tag.getCompound(ORIGINAL) : null;
        remainingTicks = tag.getInt(REMAINING);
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
