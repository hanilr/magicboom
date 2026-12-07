package com.magicboom.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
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

/** The golem of the ruined foundry: slams the ground, throws boulders, wakes constructs, hardens when hurt. */
public class ElderGolem extends LairBoss {
    public ElderGolem(EntityType<? extends ElderGolem> type, Level level) {
        super(type, level, BossEvent.BossBarColor.GREEN);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 450.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
                .add(Attributes.ATTACK_KNOCKBACK, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.STEP_HEIGHT, 1.5)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
    }

    @Override
    public int skillCount() {
        return 3;
    }

    @Override
    public void useSkill(int skill, List<LivingEntity> victims) {
        switch (skill) {
            // The slam: step out of the ring or be thrown into the air.
            case 0 -> marked(position(), 25, 8.0, 14.0F, ParticleTypes.CRIT, ParticleTypes.EXPLOSION, SoundEvents.ANVIL_LAND, victim -> {
                victim.push(0, 0.9, 0);
                victim.hurtMarked = true;
            });
            case 1 -> victims.forEach(victim -> {
                for (int i = 0; i < 3; i++) {
                    Vec3 at = i == 0 ? victim.position() : victim.position().add(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
                    marked(at, 22 + i * 8, 2.8, 12.0F, ParticleTypes.CAMPFIRE_COSY_SMOKE, ParticleTypes.EXPLOSION, SoundEvents.STONE_BREAK,
                            hit -> { });
                }
            });
            default -> summon(ModEntities.RUNE_CONSTRUCT.get(), 2, 4);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, enraged() ? amount * 0.6F : amount);
    }
}
