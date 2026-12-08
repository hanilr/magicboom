package com.magicboom.entity;

import com.magicboom.MagicBoom;
import com.magicboom.spell.StatusEffectSpec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Thorn Beast, a Terra creature ({@code docs/world.md} section 11, M8): a boar-like walker that
 * keeps its distance and spits thorns (18 HP). Each thorn deals 3 damage and poisons its target
 * for 2 s.
 */
public class ThornBeast extends Monster implements RangedAttackMob {
    public static final float THORN_DAMAGE = com.magicboom.config.Balance.f("ThornBeast.THORN_DAMAGE", 3.0F);
    public static final int POISON_TICKS = com.magicboom.config.Balance.i("ThornBeast.POISON_TICKS", 40);
    private static final int ATTACK_INTERVAL = com.magicboom.config.Balance.i("ThornBeast.ATTACK_INTERVAL", 40);
    private static final float ATTACK_RANGE = com.magicboom.config.Balance.f("ThornBeast.ATTACK_RANGE", 14.0F);
    private static final double THORN_SPEED = com.magicboom.config.Balance.d("ThornBeast.THORN_SPEED", 1.1);
    private static final ResourceLocation PARTICLE = ResourceLocation.withDefaultNamespace("composter");
    private static final ResourceLocation POISON = ResourceLocation.withDefaultNamespace("poison");

    public ThornBeast(EntityType<? extends ThornBeast> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 18.0)
                .add(Attributes.ATTACK_DAMAGE, THORN_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, ATTACK_INTERVAL, ATTACK_RANGE));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /**
     * Spits a thorn at the target's middle; the beast owns it, so it hurts players whatever the
     * PvP setting.
     */
    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        SpellProjectile thorn = new SpellProjectile(ModEntities.SPELL_PROJECTILE.get(), level());
        thorn.setOwner(this);
        thorn.setPos(getX(), getEyeY() - 0.1, getZ());
        thorn.configure(MagicBoom.id("bolt"), getAttributeValue(Attributes.ATTACK_DAMAGE), ATTACK_RANGE + 4.0, 0.0,
                PARTICLE, List.of(new StatusEffectSpec(POISON, POISON_TICKS, 0)), 0, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(thorn.position());
        thorn.shoot(aim.x, aim.y, aim.z, (float) THORN_SPEED, 1.0F);
        level().addFreshEntity(thorn);
        playSound(SoundEvents.LLAMA_SPIT, 0.8F, 1.0F);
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
