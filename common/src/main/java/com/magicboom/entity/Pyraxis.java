package com.magicboom.entity;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import com.magicboom.spell.effect.SpellDamage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Pyraxis, the Ignis boss ({@code docs/world.md} section 11, {@code docs/combat.md} section 2; M8
 * design): a towering figure of living flame (200 HP, 7 damage) who walks the floor, keeps his
 * distance, and shoots fire bolts. His phases follow {@link BossPhases}: Fire nova (6 damage + 3 s
 * fire within 5 blocks), Flame trail (3 s burning wake: 2 damage + 1 s fire within 1.5 blocks), and
 * Meteor rain (four strikes of 6 damage + 2 s fire in radius 2). Phase 2 opens the arena's lava
 * vents.
 */
public class Pyraxis extends SchoolBoss {
    public static final float BOLT_DAMAGE = com.magicboom.config.Balance.f("Pyraxis.BOLT_DAMAGE", 7.0F);
    public static final int BOLT_FIRE_TICKS = com.magicboom.config.Balance.i("Pyraxis.BOLT_FIRE_TICKS", 40);
    public static final float NOVA_DAMAGE = com.magicboom.config.Balance.f("Pyraxis.NOVA_DAMAGE", 6.0F);
    public static final int NOVA_FIRE_TICKS = com.magicboom.config.Balance.i("Pyraxis.NOVA_FIRE_TICKS", 60);
    public static final double NOVA_RADIUS = com.magicboom.config.Balance.d("Pyraxis.NOVA_RADIUS", 5.0);
    public static final int TRAIL_TICKS = com.magicboom.config.Balance.i("Pyraxis.TRAIL_TICKS", 60);
    public static final float TRAIL_DAMAGE = com.magicboom.config.Balance.f("Pyraxis.TRAIL_DAMAGE", 2.0F);
    public static final int TRAIL_FIRE_TICKS = com.magicboom.config.Balance.i("Pyraxis.TRAIL_FIRE_TICKS", 20);
    public static final double TRAIL_RADIUS = com.magicboom.config.Balance.d("Pyraxis.TRAIL_RADIUS", 1.5);
    public static final int METEOR_COUNT = com.magicboom.config.Balance.i("Pyraxis.METEOR_COUNT", 4);
    public static final float METEOR_DAMAGE = com.magicboom.config.Balance.f("Pyraxis.METEOR_DAMAGE", 6.0F);
    public static final int METEOR_FIRE_TICKS = com.magicboom.config.Balance.i("Pyraxis.METEOR_FIRE_TICKS", 40);
    public static final double METEOR_RADIUS = com.magicboom.config.Balance.d("Pyraxis.METEOR_RADIUS", 2.0);
    private static final double BOLT_SPEED = com.magicboom.config.Balance.d("Pyraxis.BOLT_SPEED", 1.0);
    private static final double KEEP_DISTANCE = com.magicboom.config.Balance.d("Pyraxis.KEEP_DISTANCE", 6.0);

    private int trailTicks;

    public Pyraxis(EntityType<? extends Pyraxis> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected SpellSchool school() {
        return SpellSchool.IGNIS;
    }

    @Override
    protected String bossKey() {
        return "pyraxis";
    }

    public boolean trailing() {
        return trailTicks > 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            Vec3 away = position().subtract(target.position());
            Vec3 flat = new Vec3(away.x, 0.0, away.z);
            Vec3 spot = flat.lengthSqr() < 1.0E-4 ? position() : target.position().add(flat.normalize().scale(KEEP_DISTANCE));
            getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0);
        }
    }

    @Override
    protected void tickEffects() {
        if (trailTicks > 0) {
            trailTicks--;
            if (level() instanceof ServerLevel server && trailTicks % 4 == 0) {
                server.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), 8, 0.6, 0.2, 0.6, 0.02);
                for (ServerPlayer player : players()) {
                    if (player.distanceTo(this) <= TRAIL_RADIUS
                            && SpellDamage.deal(player, SpellDamage.spell(server, this, this), TRAIL_DAMAGE)) {
                        player.igniteForTicks(TRAIL_FIRE_TICKS);
                    }
                }
            }
        }
    }

    @Override
    protected void basicAttack(LivingEntity target) {
        SpellProjectile bolt = new SpellProjectile(ModEntities.SPELL_PROJECTILE.get(), level());
        bolt.setOwner(this);
        bolt.setPos(getX(), getEyeY() - 0.1, getZ());
        bolt.configure(MagicBoom.id("bolt"), BOLT_DAMAGE, REACH, 0.0, MagicBoom.id("ignis"), List.of(), BOLT_FIRE_TICKS, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(bolt.position());
        bolt.shoot(aim.x, aim.y, aim.z, (float) BOLT_SPEED, 1.0F);
        level().addFreshEntity(bolt);
        playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 0.85F);
    }

    @Override
    protected void triggerAbility(int phase, int count) {
        useAbility(BossPhases.ignisAbilityFor(phase, count));
    }

    /** Uses one of his abilities now. */
    public void useAbility(BossPhases.IgnisAbility ability) {
        switch (ability) {
            case FIRE_NOVA -> fireNova();
            case FLAME_TRAIL -> {
                trailTicks = TRAIL_TICKS;
                playSound(SoundEvents.BLAZE_AMBIENT, 2.0F, 0.8F);
            }
            case METEOR_RAIN -> meteorRain();
        }
    }

    private void fireNova() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (ServerPlayer player : players()) {
            if (player.distanceTo(this) <= NOVA_RADIUS
                    && SpellDamage.deal(player, SpellDamage.spell(server, this, this), NOVA_DAMAGE)) {
                player.igniteForTicks(NOVA_FIRE_TICKS);
            }
        }
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2.0 * i / 24.0;
            server.sendParticles(ParticleTypes.FLAME, getX() + Math.cos(angle) * NOVA_RADIUS, getY() + 0.6,
                    getZ() + Math.sin(angle) * NOVA_RADIUS, 3, 0.2, 0.2, 0.2, 0.03);
        }
        playSound(SoundEvents.BLAZE_SHOOT, 2.0F, 0.6F);
    }

    private void meteorRain() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        List<ServerPlayer> players = players();
        if (players.isEmpty()) {
            return;
        }
        List<Vec3> spots = new ArrayList<>();
        RandomSource random = getRandom();
        for (int i = 0; i < METEOR_COUNT; i++) {
            ServerPlayer target = players.get(i % players.size());
            double ox = (random.nextDouble() - 0.5) * 2.0;
            double oz = (random.nextDouble() - 0.5) * 2.0;
            spots.add(new Vec3(target.getX() + ox, target.getY(), target.getZ() + oz));
        }
        for (Vec3 spot : spots) {
            server.sendParticles(ParticleTypes.LAVA, spot.x, spot.y + 0.5, spot.z, 10, 0.6, 0.4, 0.6, 0.04);
            server.sendParticles(ParticleTypes.EXPLOSION, spot.x, spot.y + 0.5, spot.z, 2, 0.3, 0.2, 0.3, 0.0);
            for (ServerPlayer player : players) {
                if (player.position().distanceTo(spot) <= METEOR_RADIUS
                        && SpellDamage.deal(player, SpellDamage.spell(server, this, this), METEOR_DAMAGE)) {
                    player.igniteForTicks(METEOR_FIRE_TICKS);
                }
            }
        }
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 0.8F);
    }
}
