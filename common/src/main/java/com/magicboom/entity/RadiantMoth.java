package com.magicboom.entity;

import com.magicboom.MagicBoom;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Gale Wisp, a normal Aer creature: a small flier that blows a beam bolt (3 damage) from afar
 * (docs/world.md section 5.3, M8).
 */
public class RadiantMoth extends Monster implements RangedAttackMob {
    public static final float BEAM_DAMAGE = com.magicboom.config.Balance.f("RadiantMoth.BEAM_DAMAGE", 3.0F);
    private static final int ATTACK_INTERVAL = com.magicboom.config.Balance.i("RadiantMoth.ATTACK_INTERVAL", 40);
    private static final float ATTACK_RANGE = com.magicboom.config.Balance.f("RadiantMoth.ATTACK_RANGE", 14.0F);
    private static final double BEAM_SPEED = com.magicboom.config.Balance.d("RadiantMoth.BEAM_SPEED", 1.0);
    private static final ResourceLocation END_ROD = ResourceLocation.withDefaultNamespace("end_rod");

    public RadiantMoth(EntityType<? extends RadiantMoth> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.ATTACK_DAMAGE, BEAM_DAMAGE)
                .add(Attributes.FLYING_SPEED, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, ATTACK_INTERVAL, ATTACK_RANGE));
        goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        SpellProjectile beam = new SpellProjectile(ModEntities.SPELL_PROJECTILE.get(), level());
        beam.setOwner(this);
        beam.setPos(getX(), getEyeY() - 0.1, getZ());
        beam.configure(MagicBoom.id("bolt"), getAttributeValue(Attributes.ATTACK_DAMAGE), ATTACK_RANGE + 4.0, 0.0,
                END_ROD, List.of(), 0, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(beam.position());
        beam.shoot(aim.x, aim.y, aim.z, (float) BEAM_SPEED, 1.0F);
        level().addFreshEntity(beam);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.2F);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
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
