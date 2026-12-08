package com.magicboom.entity;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import com.magicboom.spell.effect.SpellDamage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

import java.util.List;

/**
 * Tenebris, the Hollow Crown, the Umbra boss: 200 health, 7 damage, immune to knockback. A wind
 * bolt (7) every 2 s (1.5 s in phase 3) and the Umbra abilities (docs/combat.md section 1, M8).
 */
public class Tenebris extends SchoolBoss {
    public static final float BOLT_DAMAGE = com.magicboom.config.Balance.f("Tenebris.BOLT_DAMAGE", 7.0F);
    public static final double STEP_REACH = com.magicboom.config.Balance.d("Tenebris.STEP_REACH", 24.0);
    public static final float STEP_DAMAGE = com.magicboom.config.Balance.f("Tenebris.STEP_DAMAGE", 5.0F);
    public static final double FEAR_RADIUS = com.magicboom.config.Balance.d("Tenebris.FEAR_RADIUS", 8.0);
    public static final float FEAR_DAMAGE = com.magicboom.config.Balance.f("Tenebris.FEAR_DAMAGE", 3.0F);
    public static final int FEAR_SLOW_TICKS = com.magicboom.config.Balance.i("Tenebris.FEAR_SLOW_TICKS", 60);
    public static final double DRAIN_RADIUS = com.magicboom.config.Balance.d("Tenebris.DRAIN_RADIUS", 12.0);
    public static final float DRAIN_DAMAGE = com.magicboom.config.Balance.f("Tenebris.DRAIN_DAMAGE", 3.0F);
    private static final double BOLT_SPEED = com.magicboom.config.Balance.d("Tenebris.BOLT_SPEED", 1.0);
    private static final ResourceLocation PARTICLE = ResourceLocation.withDefaultNamespace("soul");

    public Tenebris(EntityType<? extends Tenebris> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected SpellSchool school() {
        return SpellSchool.UMBRA;
    }

    @Override
    protected String bossKey() {
        return "tenebris";
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            getNavigation().moveTo(target, 1.0);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    protected void basicAttack(LivingEntity target) {
        SpellProjectile bolt = new SpellProjectile(ModEntities.SPELL_PROJECTILE.get(), level());
        bolt.setOwner(this);
        bolt.setPos(getX(), getEyeY() - 0.1, getZ());
        bolt.configure(MagicBoom.id("bolt"), BOLT_DAMAGE, REACH, 0.0, PARTICLE, List.of(), 0, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(bolt.position());
        bolt.shoot(aim.x, aim.y, aim.z, (float) BOLT_SPEED, 1.0F);
        level().addFreshEntity(bolt);
        playSound(SoundEvents.SOUL_ESCAPE.value(), 1.5F, 0.8F);
    }

    @Override
    protected void triggerAbility(int phase, int count) {
        useAbility(BossPhases.umbraAbilityFor(phase, count));
    }

    public void useAbility(BossPhases.UmbraAbility ability) {
        switch (ability) {
            case SHADOW_STEP -> shadowStep();
            case FEAR_AURA -> fearAura();
            case LIFE_DRAIN -> lifeDrain();
        }
    }

    /** Steps through the shadows behind the farthest player in reach and strikes them for 5. */
    private void shadowStep() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        players().stream()
                .filter(player -> player.distanceTo(this) <= STEP_REACH)
                .max(Comparator.comparingDouble(player -> player.distanceTo(this)))
                .ifPresent(player -> {
                    Vec3 behind = player.position().subtract(player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(2.0));
                    server.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.5, getZ(), 30, 0.4, 0.8, 0.4, 0.05);
                    SpellDamage.deal(player, SpellDamage.spell(server, this, this), STEP_DAMAGE);
                    teleportTo(behind.x, player.getY(), behind.z);
                    server.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.5, getZ(), 30, 0.4, 0.8, 0.4, 0.05);
                });
        playSound(SoundEvents.ENDERMAN_TELEPORT, 2.0F, 0.6F);
    }

    /** Dread hurts (3) and slows (3 s) every player within 8 blocks. */
    private void fearAura() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (ServerPlayer player : players()) {
            if (player.distanceTo(this) > FEAR_RADIUS
                    || !SpellDamage.deal(player, SpellDamage.spell(server, this, this), FEAR_DAMAGE)) {
                continue;
            }
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FEAR_SLOW_TICKS, 1), this);
        }
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * 2.0 * i / 32.0;
            server.sendParticles(ParticleTypes.SOUL, getX() + Math.cos(angle) * 4.0, getY() + 1.0,
                    getZ() + Math.sin(angle) * 4.0, 2, 0.2, 0.5, 0.2, 0.02);
        }
        playSound(SoundEvents.WARDEN_ROAR, 2.0F, 0.8F);
    }

    /** Drains 3 health from every player within 12 blocks and mends the boss by what it took. */
    private void lifeDrain() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (ServerPlayer player : players()) {
            if (player.distanceTo(this) > DRAIN_RADIUS
                    || !SpellDamage.deal(player, SpellDamage.spell(server, this, this), DRAIN_DAMAGE)) {
                continue;
            }
            heal(DRAIN_DAMAGE);
            server.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1.0, player.getZ(), 12, 0.3, 0.6, 0.3, 0.05);
        }
        playSound(SoundEvents.SOUL_ESCAPE.value(), 2.0F, 0.5F);
    }
}
