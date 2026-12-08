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

import java.util.List;

/**
 * Solara, the First Light, the Lumen boss: 200 health, 7 damage, immune to knockback. A wind
 * bolt (7) every 2 s (1.5 s in phase 3) and the Lumen abilities (docs/combat.md section 1, M8).
 */
public class Solara extends SchoolBoss {
    public static final float BOLT_DAMAGE = com.magicboom.config.Balance.f("Solara.BOLT_DAMAGE", 7.0F);
    public static final double SPEAR_REACH = com.magicboom.config.Balance.d("Solara.SPEAR_REACH", 16.0);
    public static final float SPEAR_DAMAGE = com.magicboom.config.Balance.f("Solara.SPEAR_DAMAGE", 5.0F);
    public static final float HEAL_AMOUNT = com.magicboom.config.Balance.f("Solara.HEAL_AMOUNT", 10.0F);
    public static final double FLASH_RADIUS = com.magicboom.config.Balance.d("Solara.FLASH_RADIUS", 10.0);
    public static final float FLASH_DAMAGE = com.magicboom.config.Balance.f("Solara.FLASH_DAMAGE", 2.0F);
    public static final int FLASH_BLIND_TICKS = com.magicboom.config.Balance.i("Solara.FLASH_BLIND_TICKS", 60);
    private static final double BOLT_SPEED = com.magicboom.config.Balance.d("Solara.BOLT_SPEED", 1.0);
    private static final ResourceLocation PARTICLE = ResourceLocation.withDefaultNamespace("end_rod");

    public Solara(EntityType<? extends Solara> type, Level level) {
        super(type, level, BossEvent.BossBarColor.WHITE);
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
        return SpellSchool.LUMEN;
    }

    @Override
    protected String bossKey() {
        return "solara";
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
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 0.8F);
    }

    @Override
    protected void triggerAbility(int phase, int count) {
        useAbility(BossPhases.lumenAbilityFor(phase, count));
    }

    public void useAbility(BossPhases.LumenAbility ability) {
        switch (ability) {
            case LIGHT_SPEARS -> lightSpears();
            case HEALING_PULSE -> healingPulse();
            case BLINDING_FLASH -> blindingFlash();
        }
    }

    /** Spears of light strike every player within reach for 5 damage. */
    private void lightSpears() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (ServerPlayer player : players()) {
            if (player.distanceTo(this) > SPEAR_REACH
                    || !SpellDamage.deal(player, SpellDamage.spell(server, this, this), SPEAR_DAMAGE)) {
                continue;
            }
            server.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.2, 1.0, 0.2, 0.05);
        }
        playSound(SoundEvents.TRIDENT_THUNDER.value(), 2.0F, 1.6F);
    }

    /** Mends the boss for 10 health. */
    private void healingPulse() {
        heal(HEAL_AMOUNT);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART, getX(), getY() + 2.0, getZ(), 12, 0.6, 0.8, 0.6, 0.02);
        }
        playSound(SoundEvents.BEACON_POWER_SELECT, 2.0F, 1.2F);
    }

    /** A flash hurts (2) and blinds (3 s) every player within 10 blocks. */
    private void blindingFlash() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (ServerPlayer player : players()) {
            if (player.distanceTo(this) > FLASH_RADIUS
                    || !SpellDamage.deal(player, SpellDamage.spell(server, this, this), FLASH_DAMAGE)) {
                continue;
            }
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, FLASH_BLIND_TICKS, 0), this);
        }
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * 2.0 * i / 32.0;
            server.sendParticles(ParticleTypes.END_ROD, getX() + Math.cos(angle) * 4.0, getY() + 1.5,
                    getZ() + Math.sin(angle) * 4.0, 3, 0.2, 0.5, 0.2, 0.1);
        }
        playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 1.5F);
    }
}
