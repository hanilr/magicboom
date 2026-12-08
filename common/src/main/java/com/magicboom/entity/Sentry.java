package com.magicboom.entity;

import com.magicboom.MagicBoom;
import com.magicboom.spell.Spell;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The Vigil ({@code sentry}) turret ({@code docs/registry.md} section 3, summons). It stands where
 * it was placed, never moves, and once a second fires a spell projectile at the nearest hostile mob,
 * or the nearest mob hunting its caster, within its radius that it can see. It never aims at a
 * player. The projectiles belong to the caster, so kills count as the caster's spell kills. It
 * leaves when the spell's time runs out or its caster is gone.
 */
public class Sentry extends Mob {
    // Ticks between shots (one second).
    private static final int FIRE_INTERVAL = com.magicboom.config.Balance.i("Sentry.FIRE_INTERVAL", 20);
    private static final double SHOT_SPEED = com.magicboom.config.Balance.d("Sentry.SHOT_SPEED", 1.2);
    // A shot flies a little past the search radius, so a target at its edge is still reached.
    private static final double SHOT_RANGE_MARGIN = 4.0;
    private static final ResourceLocation SPELL = MagicBoom.id("sentry");

    private UUID owner;
    private double damage;
    private double radius;
    private int remainingTicks;

    public Sentry(EntityType<? extends Sentry> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, com.magicboom.config.Balance.d("Sentry.MAX_HEALTH", 10.0))
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    /**
     * Sets the turret up for its caster from the spell's numbers, already scaled by power.
     */
    public void arm(ServerPlayer caster, Spell spell, double damage, double radius) {
        this.owner = caster.getUUID();
        this.damage = damage;
        this.radius = radius;
        this.remainingTicks = spell.durationTicks();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || isDeadOrDying()) {
            return;
        }
        ServerPlayer caster = owner == null ? null : level().getServer().getPlayerList().getPlayer(owner);
        if (--remainingTicks <= 0 || caster == null || caster.level() != level()) {
            discard();
            return;
        }
        if (tickCount % FIRE_INTERVAL == 0) {
            target(caster).ifPresent(target -> fireAt(caster, target));
        }
    }

    /**
     * The closest mob within the radius that is hostile or hunts the caster, in plain view.
     */
    public Optional<LivingEntity> target(ServerPlayer caster) {
        List<Mob> mobs = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(radius),
                mob -> mob != this && mob.isAlive() && !(mob instanceof Sentry)
                        && (mob instanceof Enemy || mob.getTarget() == caster)
                        && mob.distanceTo(this) <= radius && hasLineOfSight(mob));
        return mobs.stream()
                .min(Comparator.comparingDouble(mob -> mob.distanceToSqr(this)))
                .map(LivingEntity.class::cast);
    }

    private void fireAt(ServerPlayer caster, LivingEntity target) {
        SpellProjectile shot = new SpellProjectile(ModEntities.SPELL_PROJECTILE.get(), level());
        shot.setOwner(caster);
        shot.setPos(getX(), getEyeY(), getZ());
        shot.configure(SPELL, damage, radius + SHOT_RANGE_MARGIN, 0.0, MagicBoom.id("arcane"), List.of(), 0, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(shot.position());
        shot.shoot(aim.x, aim.y, aim.z, (float) SHOT_SPEED, 0.0F);
        level().addFreshEntity(shot);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.SHULKER_SHOOT, SoundSource.PLAYERS, 0.6F, 1.4F);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity entity) {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity other) {
        return other instanceof Player player && player.getUUID().equals(owner) || super.isAlliedTo(other);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) {
            tag.putUUID("magicboom_owner", owner);
        }
        tag.putDouble("magicboom_damage", damage);
        tag.putDouble("magicboom_radius", radius);
        tag.putInt("magicboom_remaining", remainingTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("magicboom_owner") ? tag.getUUID("magicboom_owner") : null;
        damage = tag.getDouble("magicboom_damage");
        radius = tag.getDouble("magicboom_radius");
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
