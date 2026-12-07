package com.magicboom.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The dragon of the Regnum's rare roost: spits fire while it circles, breathes it, calls it down from
 * above, beats its wings and dives.
 */
public class WildDragon extends LairBoss {
    private int diving;

    public WildDragon(EntityType<? extends WildDragon> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 380.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.35)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // A saved entity without the NoGravity tag (the roost template) would otherwise load falling.
        setNoGravity(true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FlyingPathNavigation(this, level);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (diving > 0) {
            diving--;
            strike(position(), 6.0, 12.0F, victim -> victim.igniteForSeconds(3));
        } else if (target != null && target.isAlive()) {
            // It circles its prey low enough for a jumping sword to reach.
            double angle = tickCount * 0.03;
            moveControl.setWantedPosition(target.getX() + Math.cos(angle) * 6, target.getY() + 2, target.getZ() + Math.sin(angle) * 6, 1.0);
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (tickCount % (enraged() ? 25 : 45) == 0) {
                marked(target.position(), 15, 2.0, 7.0F, ParticleTypes.SMALL_FLAME, ParticleTypes.LAVA, SoundEvents.BLAZE_SHOOT,
                        victim -> victim.igniteForSeconds(3));
            }
        } else {
            double angle = tickCount * 0.02;
            moveControl.setWantedPosition(home().getX() + Math.cos(angle) * 9, home().getY() + 2, home().getZ() + Math.sin(angle) * 9, 0.6);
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
            // The breath: a line of fire reaching past the target.
            case 0 -> {
                Vec3 step = first.position().subtract(position()).multiply(1, 0, 1).normalize();
                for (int i = 1; i <= 7; i++) {
                    Vec3 at = new Vec3(getX(), first.getY(), getZ()).add(step.scale(i * 2.5));
                    marked(at, 12 + i * 3, 2.5, 11.0F, ParticleTypes.SMOKE, ParticleTypes.FLAME, SoundEvents.BLAZE_SHOOT,
                            victim -> victim.igniteForSeconds(5));
                }
            }
            case 1 -> victims.forEach(victim -> {
                for (int i = 0; i < 6; i++) {
                    Vec3 at = i == 0 ? victim.position() : victim.position().add(random.nextInt(11) - 5, 0, random.nextInt(11) - 5);
                    marked(at, 25 + i * 5, 2.5, 10.0F, ParticleTypes.FLAME, ParticleTypes.LAVA, SoundEvents.FIRECHARGE_USE,
                            hit -> hit.igniteForSeconds(3));
                }
            });
            case 2 -> {
                burst(ParticleTypes.CLOUD, position(), 80, 6.0);
                playSound(SoundEvents.ENDER_DRAGON_FLAP, 3.0F, 0.8F);
                strike(position(), 14.0, 6.0F, victim -> {
                    Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1).normalize();
                    victim.push(away.x * 1.8, 0.6, away.z * 1.8);
                    victim.hurtMarked = true;
                });
            }
            default -> {
                diving = 25;
                setDeltaMovement(first.position().subtract(position()).normalize().scale(1.4));
                playSound(SoundEvents.ENDER_DRAGON_GROWL, 3.0F, 1.2F);
            }
        }
    }
}
