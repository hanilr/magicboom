package com.magicboom.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The mega boss of the citadel: golem, dragon and beast in one body. It fights with the skills of all
 * three, adds a cataclysm of its own, and bursts into a fiercer shape at two thirds and one third health.
 */
public class PrimordialChimera extends LairBoss {
    private int charging;
    private int phase;

    public PrimordialChimera(EntityType<? extends PrimordialChimera> type, Level level) {
        super(type, level, BossEvent.BossBarColor.YELLOW);
        xpReward = 600;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.ARMOR, 16.0)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 22.0)
                .add(Attributes.ATTACK_KNOCKBACK, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.STEP_HEIGHT, 2.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
    }

    @Override
    protected int skillDelay() {
        return 70 - phase * 18;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (charging > 0) {
            charging--;
            strike(position(), 6.0, 24.0F, victim -> toss(victim, 1.0));
        }
        int now = getHealth() > getMaxHealth() * 0.66F ? 0 : getHealth() > getMaxHealth() * 0.33F ? 1 : 2;
        if (now > phase) {
            transform();
        }
        phase = Math.max(phase, now);
        if (tickCount % 4 == 0) {
            ParticleOptions aura = phase == 0 ? ParticleTypes.CRIT : phase == 1 ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME;
            burst(aura, position().add(0, 3, 0), 6 + phase * 6, 3.0);
        }
    }

    private void transform() {
        playSound(SoundEvents.ENDER_DRAGON_GROWL, 5.0F, 0.5F);
        burst(ParticleTypes.EXPLOSION_EMITTER, position().add(0, 2, 0), 3, 2.0);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level());
        if (bolt != null) {
            bolt.moveTo(position());
            bolt.setVisualOnly(true);
            level().addFreshEntity(bolt);
        }
        strike(position(), 12.0, 10.0F, victim -> toss(victim, 0.8));
    }

    private void toss(LivingEntity victim, double up) {
        Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1).normalize();
        victim.push(away.x * 1.4, up, away.z * 1.4);
        victim.hurtMarked = true;
    }

    @Override
    public int skillCount() {
        return 7;
    }

    @Override
    public void useSkill(int skill, List<LivingEntity> victims) {
        LivingEntity first = victims.get(random.nextInt(victims.size()));
        switch (skill) {
            // The golem's slam, and a ring that runs out after it.
            case 0 -> {
                marked(position(), 22, 10.0, 22.0F, ParticleTypes.CRIT, ParticleTypes.EXPLOSION, SoundEvents.ANVIL_LAND,
                        victim -> toss(victim, 1.0));
                ring(18.0, 40, 18.0F);
            }
            // The dragon's breath: three lines of fire.
            case 1 -> {
                Vec3 aim = first.position().subtract(position()).multiply(1, 0, 1).normalize();
                for (float turn : new float[] {-0.5F, 0.0F, 0.5F}) {
                    Vec3 step = aim.yRot(turn);
                    for (int i = 2; i <= 9; i++) {
                        Vec3 at = new Vec3(getX(), first.getY(), getZ()).add(step.scale(i * 2.8));
                        marked(at, 14 + i * 3, 2.5, 16.0F, ParticleTypes.SMOKE, ParticleTypes.FLAME, SoundEvents.BLAZE_SHOOT,
                                victim -> victim.igniteForSeconds(6));
                    }
                }
            }
            // The beast's charge.
            case 2 -> {
                Vec3 line = first.position().subtract(position()).multiply(1, 0, 1).normalize();
                playSound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.5F);
                after(15, () -> {
                    charging = 20;
                    setDeltaMovement(line.x * 2.2, 0.35, line.z * 2.2);
                });
            }
            // Boulders and fire from above on everyone.
            case 3 -> victims.forEach(victim -> {
                for (int i = 0; i < 8; i++) {
                    Vec3 at = i == 0 ? victim.position() : victim.position().add(random.nextInt(13) - 6, 0, random.nextInt(13) - 6);
                    marked(at, 22 + i * 4, 3.0, 16.0F, ParticleTypes.FLAME, ParticleTypes.EXPLOSION, SoundEvents.GENERIC_EXPLODE.value(),
                            hit -> hit.igniteForSeconds(3));
                }
            });
            // Roots that grip, then spores.
            case 4 -> {
                victims.forEach(victim -> marked(victim.position(), 18, 3.0, 10.0F, ParticleTypes.COMPOSTER, ParticleTypes.CRIT,
                        SoundEvents.ROOTS_BREAK, hit -> hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 4))));
                marked(position(), 40, 12.0, 8.0F, ParticleTypes.SPORE_BLOSSOM_AIR, ParticleTypes.SNEEZE, SoundEvents.PUFFER_FISH_BLOW_UP,
                        hit -> {
                            hit.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 1));
                            hit.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0));
                        });
            }
            // The howl: its servants answer and it heals a little.
            case 5 -> {
                playSound(SoundEvents.RAVAGER_ROAR, 5.0F, 0.4F);
                heal(getMaxHealth() * 0.03F);
                summon(ModEntities.RUNE_CONSTRUCT.get(), 2, 3);
                summon(ModEntities.THORN_BEAST.get(), 2, 3);
            }
            // The cataclysm: rings that sweep outward; run through the gap after each one.
            default -> {
                playSound(SoundEvents.WITHER_SPAWN, 3.0F, 0.6F);
                for (int i = 1; i <= 5; i++) {
                    ring(i * 5.0, 25 + i * 12, 20.0F);
                }
            }
        }
    }

    private void ring(double radius, int delay, float damage) {
        ServerLevel level = (ServerLevel) level();
        Vec3 center = position();
        for (int i = 0; i < 48; i++) {
            double angle = i * Math.PI / 24;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x + Math.cos(angle) * radius, center.y + 0.2,
                    center.z + Math.sin(angle) * radius, 2, 0.2, 0.1, 0.2, 0.01);
        }
        after(delay, () -> {
            for (int i = 0; i < 24; i++) {
                double angle = i * Math.PI / 12;
                burst(ParticleTypes.EXPLOSION, center.add(Math.cos(angle) * radius, 0.5, Math.sin(angle) * radius), 1, 0.3);
            }
            playSound(SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
            level.players().stream().filter(player -> Math.abs(Math.sqrt(player.distanceToSqr(center)) - radius) < 1.8)
                    .forEach(player -> player.hurt(damageSources().mobAttack(this), damage));
        });
    }
}
