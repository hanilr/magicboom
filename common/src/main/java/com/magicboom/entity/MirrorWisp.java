package com.magicboom.entity;

import com.magicboom.MagicBoom;
import net.minecraft.core.BlockPos;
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
 * The Mirror Wisp, an Arcanum creature ({@code docs/world.md} section 11; owner decision,
 * 2026-12-01): a small flying spirit that keeps its distance and shoots arcane bolts (10 HP; owner tuning, 2026-12-01: one netherite bolt; each
 * bolt deals its attack damage, 4). It floats, so it takes no fall damage.
 */
public class MirrorWisp extends Monster implements RangedAttackMob {
    // Ticks between bolts, and the range it shoots from.
    private static final int ATTACK_INTERVAL = com.magicboom.config.Balance.i("MirrorWisp.ATTACK_INTERVAL", 40);
    private static final float ATTACK_RANGE = com.magicboom.config.Balance.f("MirrorWisp.ATTACK_RANGE", 16.0F);
    private static final double BOLT_SPEED = com.magicboom.config.Balance.d("MirrorWisp.BOLT_SPEED", 1.0);
    private static final double BOLT_RANGE = com.magicboom.config.Balance.d("MirrorWisp.BOLT_RANGE", 24.0);

    public MirrorWisp(EntityType<? extends MirrorWisp> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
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

    /**
     * Shoots an arcane bolt at the target's middle; the wisp owns it, so it hurts players whatever
     * the PvP setting.
     */
    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        SpellProjectile bolt = new SpellProjectile(ModEntities.SPELL_PROJECTILE.get(), level());
        bolt.setOwner(this);
        bolt.setPos(getX(), getEyeY() - 0.1, getZ());
        bolt.configure(MagicBoom.id("bolt"), getAttributeValue(Attributes.ATTACK_DAMAGE), BOLT_RANGE, 0.0,
                MagicBoom.id("arcane"), List.of(), 0, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(bolt.position());
        bolt.shoot(aim.x, aim.y, aim.z, (float) BOLT_SPEED, 1.0F);
        level().addFreshEntity(bolt);
        playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 0.8F, 1.6F);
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
