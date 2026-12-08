package com.magicboom.entity;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import com.magicboom.spell.effect.SpellDamage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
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

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Aetheron, the Unwritten, the Arcanum boss ({@code docs/world.md} section 11, {@code docs/combat.md}
 * section 2; M7c design): a floating figure of runes (200 HP, 7 damage; owner tuning, 2026-12-01) who keeps his distance and
 * shoots arcane bolts, every {@link BossPhases#boltInterval} ticks. His phases follow
 * {@link BossPhases}: Arcane barrage (five homing bolts spread over the players), Teleport swap
 * (he trades places with the farthest player, then bursts at whoever is close), and Spell mirror
 * (for {@link #MIRROR_TICKS} ticks spell damage aimed at him is sent back to its caster; melee still
 * hurts). A phase change takes {@link BossPhases#PHASE_CHANGE_TICKS} ticks in which he cannot be
 * hurt; the second phase opens the arena's rift pads.
 *
 * <p>He belongs to an arena (set when the arena spawns him) and is put back at his spawn point
 * whenever he is outside it. Without an arena (a spawn egg) he fights wherever he is.
 */
public class Aetheron extends SchoolBoss {
    /** How long the spell mirror holds (4 s). */
    public static final int MIRROR_TICKS = com.magicboom.config.Balance.i("Aetheron.MIRROR_TICKS", 80);
    public static final float BOLT_DAMAGE = com.magicboom.config.Balance.f("Aetheron.BOLT_DAMAGE", 7.0F);
    public static final float BARRAGE_DAMAGE = com.magicboom.config.Balance.f("Aetheron.BARRAGE_DAMAGE", 3.0F);
    public static final int BARRAGE_BOLTS = com.magicboom.config.Balance.i("Aetheron.BARRAGE_BOLTS", 5);
    public static final float BURST_DAMAGE = com.magicboom.config.Balance.f("Aetheron.BURST_DAMAGE", 7.0F);
    public static final double BURST_RADIUS = com.magicboom.config.Balance.d("Aetheron.BURST_RADIUS", 3.0);
    private static final double BOLT_SPEED = com.magicboom.config.Balance.d("Aetheron.BOLT_SPEED", 1.0);
    // The distance he keeps from his target, and how high he hovers over the floor.
    private static final double KEEP_DISTANCE = com.magicboom.config.Balance.d("Aetheron.KEEP_DISTANCE", 6.0);
    private static final double HOVER = com.magicboom.config.Balance.d("Aetheron.HOVER", 1.5);

    private int mirrorTicks;

    public Aetheron(EntityType<? extends Aetheron> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE);
        moveControl = new FlyingMoveControl(this, 10, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.FLYING_SPEED, 0.4)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected SpellSchool school() {
        return SpellSchool.ARCANUM;
    }

    @Override
    protected String bossKey() {
        return "aetheron";
    }

    @Override
    protected double spawnHover() {
        return HOVER;
    }

    public boolean mirroring() {
        return mirrorTicks > 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            Vec3 away = position().subtract(target.position());
            Vec3 flat = new Vec3(away.x, 0.0, away.z);
            Vec3 spot = flat.lengthSqr() < 1.0E-4 ? position() : target.position().add(flat.normalize().scale(KEEP_DISTANCE));
            double y = arena().map(site -> site.floorY() + 1 + HOVER).orElse(target.getY() + HOVER);
            moveControl.setWantedPosition(spot.x, y, spot.z, 1.0);
        } else if (tickCount % 60 == 0) {
            // Nobody to fight: it drifts about where it hovers.
            moveControl.setWantedPosition(getX() + random.nextInt(9) - 4, getY(), getZ() + random.nextInt(9) - 4, 0.6);
        }
    }

    @Override
    protected void tickEffects() {
        if (mirrorTicks > 0) {
            mirrorTicks--;
            if (level() instanceof ServerLevel server && mirrorTicks % 4 == 0) {
                server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 6, 0.6, 0.8, 0.6, 0.01);
            }
        }
    }

    @Override
    protected void basicAttack(LivingEntity target) {
        shoot(target, BOLT_DAMAGE, false);
    }

    @Override
    protected void triggerAbility(int phase, int count) {
        useAbility(BossPhases.abilityFor(phase, count));
    }

    /** Uses one of his abilities now. */
    public void useAbility(BossPhases.Ability ability) {
        switch (ability) {
            case BARRAGE -> barrage();
            case SWAP -> swap();
            case MIRROR -> {
                mirrorTicks = MIRROR_TICKS;
                playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 2.0F, 0.8F);
            }
        }
    }

    private void barrage() {
        List<ServerPlayer> players = players();
        if (players.isEmpty()) {
            return;
        }
        for (int i = 0; i < BARRAGE_BOLTS; i++) {
            shoot(players.get(i % players.size()), BARRAGE_DAMAGE, true);
        }
        playSound(SoundEvents.EVOKER_CAST_SPELL, 2.0F, 0.7F);
    }

    private void swap() {
        List<ServerPlayer> players = players();
        Optional<ServerPlayer> farthest = players.stream().max(Comparator.comparingDouble(this::distanceToSqr));
        farthest.ifPresent(this::swapWith);
    }

    /**
     * Trades places with the player, then strikes every player within {@link #BURST_RADIUS}
     * blocks of his new spot.
     */
    public void swapWith(ServerPlayer player) {
        Vec3 mine = position();
        Vec3 theirs = player.position();
        player.teleportTo(mine.x, mine.y, mine.z);
        teleportTo(theirs.x, theirs.y, theirs.z);
        playSound(SoundEvents.ENDERMAN_TELEPORT, 2.0F, 0.6F);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.0, getZ(), 40, 1.0, 1.0, 1.0, 0.1);
            for (ServerPlayer near : players()) {
                if (near != player && near.distanceTo(this) <= BURST_RADIUS) {
                    SpellDamage.deal(near, SpellDamage.spell(server, this, this), BURST_DAMAGE);
                }
            }
        }
    }

    private void shoot(LivingEntity target, float damage, boolean homing) {
        SpellProjectile bolt = new SpellProjectile(ModEntities.SPELL_PROJECTILE.get(), level());
        bolt.setOwner(this);
        bolt.setPos(getX(), getEyeY() - 0.1, getZ());
        bolt.configure(MagicBoom.id("bolt"), damage, REACH, 0.0, MagicBoom.id("arcane"), List.of(), 0, 0.0);
        if (homing) {
            bolt.configureFlight(true, 0);
        }
        Vec3 aim = target.getBoundingBox().getCenter().subtract(bolt.position());
        bolt.shoot(aim.x, aim.y, aim.z, (float) BOLT_SPEED, homing ? 12.0F : 1.0F);
        level().addFreshEntity(bolt);
        playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 1.0F, 0.9F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (changingPhase() && !source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL) || isInvulnerableTo(source)) {
            return false;
        }
        if (mirroring() && SpellDamage.isSpell(source) && source.getEntity() instanceof ServerPlayer caster
                && level() instanceof ServerLevel server) {
            // The reflected hit's attacker is Aetheron, so it is never reflected again.
            SpellDamage.deal(caster, SpellDamage.spell(server, this, this), amount);
            return false;
        }
        return super.hurt(source, amount);
    }
}
