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
 * Zephyros, the Screaming Gale, the Aer boss: 200 health, 7 damage, immune to knockback. A wind
 * bolt (7) every 2 s (1.5 s in phase 3) and the Aer abilities (docs/combat.md section 1, M8).
 */
public class Zephyros extends SchoolBoss {
    public static final float BOLT_DAMAGE = com.magicboom.config.Balance.f("Zephyros.BOLT_DAMAGE", 7.0F);
    public static final double PULL_RADIUS = com.magicboom.config.Balance.d("Zephyros.PULL_RADIUS", 6.0);
    public static final float PULL_DAMAGE = com.magicboom.config.Balance.f("Zephyros.PULL_DAMAGE", 3.0F);
    public static final float DASH_DAMAGE = com.magicboom.config.Balance.f("Zephyros.DASH_DAMAGE", 6.0F);
    public static final double DASH_REACH = com.magicboom.config.Balance.d("Zephyros.DASH_REACH", 24.0);
    public static final float WALL_DAMAGE = com.magicboom.config.Balance.f("Zephyros.WALL_DAMAGE", 4.0F);
    public static final double WALL_RADIUS = com.magicboom.config.Balance.d("Zephyros.WALL_RADIUS", 9.0);
    private static final double BOLT_SPEED = com.magicboom.config.Balance.d("Zephyros.BOLT_SPEED", 1.0);
    private static final ResourceLocation PARTICLE = ResourceLocation.withDefaultNamespace("cloud");

    public Zephyros(EntityType<? extends Zephyros> type, Level level) {
        super(type, level, BossEvent.BossBarColor.YELLOW);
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
        return SpellSchool.AER;
    }

    @Override
    protected String bossKey() {
        return "zephyros";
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
        playSound(SoundEvents.BREEZE_SHOOT, 1.5F, 0.8F);
    }

    @Override
    protected void triggerAbility(int phase, int count) {
        useAbility(BossPhases.aerAbilityFor(phase, count));
    }

    public void useAbility(BossPhases.AerAbility ability) {
        switch (ability) {
            case TORNADO_PULL -> tornadoPull();
            case LIGHTNING_DASH -> lightningDash();
            case WIND_WALL -> windWall();
        }
    }

    private void tornadoPull() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (ServerPlayer player : players()) {
            if (player.distanceTo(this) > PULL_RADIUS
                    || !SpellDamage.deal(player, SpellDamage.spell(server, this, this), PULL_DAMAGE)) {
                continue;
            }
            Vec3 toward = position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize().scale(1.2);
            player.setDeltaMovement(toward.x, 0.3, toward.z);
            player.hurtMarked = true;
        }
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2.0 * i / 24.0;
            server.sendParticles(ParticleTypes.CLOUD, getX() + Math.cos(angle) * PULL_RADIUS, getY() + 0.5,
                    getZ() + Math.sin(angle) * PULL_RADIUS, 2, 0.1, 0.3, 0.1, 0.0);
        }
        playSound(SoundEvents.BREEZE_INHALE, 2.0F, 0.7F);
    }

    /** Rushes through the farthest player in reach: hurts them and lands on the far side. */
    private void lightningDash() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        players().stream()
                .filter(player -> player.distanceTo(this) <= DASH_REACH)
                .max(Comparator.comparingDouble(player -> player.distanceTo(this)))
                .ifPresent(player -> {
                    Vec3 line = player.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
                    Vec3 land = player.position().add(line.scale(2.0));
                    server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.5, getZ(), 30, 0.4, 0.8, 0.4, 0.2);
                    SpellDamage.deal(player, SpellDamage.spell(server, this, this), DASH_DAMAGE);
                    teleportTo(land.x, player.getY(), land.z);
                    server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.5, getZ(), 30, 0.4, 0.8, 0.4, 0.2);
                });
        playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5F, 1.4F);
    }

    /** A wall of wind: every player within reach is hurt and thrown aside. */
    private void windWall() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (ServerPlayer player : players()) {
            if (player.distanceTo(this) > WALL_RADIUS
                    || !SpellDamage.deal(player, SpellDamage.spell(server, this, this), WALL_DAMAGE)) {
                continue;
            }
            Vec3 away = player.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize().scale(1.5);
            player.setDeltaMovement(away.x, 0.35, away.z);
            player.hurtMarked = true;
        }
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * 2.0 * i / 32.0;
            server.sendParticles(ParticleTypes.CLOUD, getX() + Math.cos(angle) * 3.0, getY() + 1.0,
                    getZ() + Math.sin(angle) * 3.0, 3, 0.2, 0.5, 0.2, 0.15);
        }
        playSound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2.0F, 0.6F);
    }
}
