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
import net.minecraft.world.damagesource.DamageSource;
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
 * Terramach, the Terra boss ({@code docs/world.md} section 11, {@code docs/combat.md} section 2; M8
 * design): a buried titan of stone (200 HP, 7 damage) who walks the floor and hurls boulders. His
 * phases follow {@link BossPhases}: Ground slam (6 damage and a hop within 5 blocks), Rock armor
 * ({@link #ARMOR_TICKS} ticks of {@link #ARMOR_REDUCTION} less damage taken), and Root prison (every
 * player inside is rooted for 2 s and takes 3 damage). Phase 2 opens the arena's quicksand.
 */
public class Terramach extends SchoolBoss {
    public static final float BOULDER_DAMAGE = com.magicboom.config.Balance.f("Terramach.BOULDER_DAMAGE", 7.0F);
    public static final float SLAM_DAMAGE = com.magicboom.config.Balance.f("Terramach.SLAM_DAMAGE", 6.0F);
    public static final double SLAM_RADIUS = com.magicboom.config.Balance.d("Terramach.SLAM_RADIUS", 5.0);
    public static final int ARMOR_TICKS = com.magicboom.config.Balance.i("Terramach.ARMOR_TICKS", 80);
    public static final float ARMOR_REDUCTION = com.magicboom.config.Balance.f("Terramach.ARMOR_REDUCTION", 0.7F);
    public static final float PRISON_DAMAGE = com.magicboom.config.Balance.f("Terramach.PRISON_DAMAGE", 3.0F);
    public static final int PRISON_TICKS = com.magicboom.config.Balance.i("Terramach.PRISON_TICKS", 40);
    private static final double BOULDER_SPEED = com.magicboom.config.Balance.d("Terramach.BOULDER_SPEED", 0.9);
    private static final ResourceLocation PARTICLE = ResourceLocation.withDefaultNamespace("crit");

    private int armorTicks;

    public Terramach(EntityType<? extends Terramach> type, Level level) {
        super(type, level, BossEvent.BossBarColor.GREEN);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected SpellSchool school() {
        return SpellSchool.TERRA;
    }

    @Override
    protected String bossKey() {
        return "terramach";
    }

    /** Whether his rock armor is up. */
    public boolean armored() {
        return armorTicks > 0;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, armored() ? amount * (1.0F - ARMOR_REDUCTION) : amount);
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
    protected void tickEffects() {
        if (armorTicks > 0) {
            armorTicks--;
            if (level() instanceof ServerLevel server && armorTicks % 10 == 0) {
                server.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.5, getZ(), 10, 0.8, 1.0, 0.8, 0.02);
            }
        }
    }

    @Override
    protected void basicAttack(LivingEntity target) {
        SpellProjectile boulder = new SpellProjectile(ModEntities.SPELL_PROJECTILE.get(), level());
        boulder.setOwner(this);
        boulder.setPos(getX(), getEyeY() - 0.1, getZ());
        boulder.configure(MagicBoom.id("bolt"), BOULDER_DAMAGE, REACH, 0.0, PARTICLE, List.of(), 0, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(boulder.position());
        boulder.shoot(aim.x, aim.y, aim.z, (float) BOULDER_SPEED, 1.0F);
        level().addFreshEntity(boulder);
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 0.5F);
    }

    @Override
    protected void triggerAbility(int phase, int count) {
        useAbility(BossPhases.terraAbilityFor(phase, count));
    }

    /** Uses one of his abilities now. */
    public void useAbility(BossPhases.TerraAbility ability) {
        switch (ability) {
            case GROUND_SLAM -> groundSlam();
            case ROCK_ARMOR -> {
                armorTicks = ARMOR_TICKS;
                playSound(SoundEvents.STONE_PLACE, 2.0F, 0.5F);
            }
            case ROOT_PRISON -> rootPrison();
        }
    }

    private void groundSlam() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (ServerPlayer player : players()) {
            if (player.distanceTo(this) <= SLAM_RADIUS
                    && SpellDamage.deal(player, SpellDamage.spell(server, this, this), SLAM_DAMAGE)) {
                player.push(0.0, 0.5, 0.0);
                player.hurtMarked = true;
            }
        }
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2.0 * i / 24.0;
            server.sendParticles(ParticleTypes.CRIT, getX() + Math.cos(angle) * SLAM_RADIUS, getY() + 0.3,
                    getZ() + Math.sin(angle) * SLAM_RADIUS, 3, 0.2, 0.1, 0.2, 0.03);
        }
        playSound(SoundEvents.IRON_GOLEM_DAMAGE, 2.0F, 0.5F);
    }

    private void rootPrison() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (ServerPlayer player : players()) {
            if (SpellDamage.deal(player, SpellDamage.spell(server, this, this), PRISON_DAMAGE)) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PRISON_TICKS, 9), this);
                server.sendParticles(ParticleTypes.COMPOSTER, player.getX(), player.getY() + 1.0, player.getZ(), 16, 0.4, 0.8, 0.4, 0.02);
            }
        }
        playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.6F);
    }
}
