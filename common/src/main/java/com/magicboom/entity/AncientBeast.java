package com.magicboom.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The horned beast of the den: charges, grips with roots, breathes spores, and howls for its young. */
public class AncientBeast extends LairBoss {
    private int charging;

    public AncientBeast(EntityType<? extends AncientBeast> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 420.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 13.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.STEP_HEIGHT, 1.5)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (charging > 0) {
            charging--;
            strike(position(), 3.5, 16.0F, victim -> {
                victim.push(0, 0.7, 0);
                victim.hurtMarked = true;
            });
        }
    }

    @Override
    public int skillCount() {
        return 4;
    }

    @Override
    public void useSkill(int skill, List<LivingEntity> victims) {
        LivingEntity first = victims.get(random.nextInt(victims.size()));
        switch (skill) {
            // The charge: it paws the ground, then runs the line it chose.
            case 0 -> {
                Vec3 line = first.position().subtract(position()).multiply(1, 0, 1).normalize();
                playSound(SoundEvents.RAVAGER_ROAR, 2.0F, 0.7F);
                burst(ParticleTypes.POOF, position(), 30, 1.5);
                after(15, () -> {
                    charging = 18;
                    setDeltaMovement(line.x * 1.8, 0.3, line.z * 1.8);
                });
            }
            case 1 -> victims.forEach(victim -> marked(victim.position(), 20, 2.5, 8.0F, ParticleTypes.COMPOSTER, ParticleTypes.CRIT,
                    SoundEvents.ROOTS_BREAK, hit -> hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 5))));
            case 2 -> marked(position(), 20, 9.0, 4.0F, ParticleTypes.SPORE_BLOSSOM_AIR, ParticleTypes.SNEEZE, SoundEvents.PUFFER_FISH_BLOW_UP,
                    hit -> {
                        hit.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
                        hit.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0));
                    });
            default -> {
                playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.5F);
                heal(getMaxHealth() * 0.04F);
                summon(ModEntities.THORN_BEAST.get(), 2, 3);
            }
        }
    }
}
