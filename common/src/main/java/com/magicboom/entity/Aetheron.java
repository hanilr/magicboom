package com.magicboom.entity;

import com.magicboom.MagicBoom;
import com.magicboom.arena.ArenaService;
import com.magicboom.arena.ArenaSite;
import com.magicboom.spell.SpellSchool;
import com.magicboom.spell.effect.SpellDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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
public class Aetheron extends Monster {
    /** How long the spell mirror holds (4 s). */
    public static final int MIRROR_TICKS = 80;
    public static final float BOLT_DAMAGE = 7.0F;
    public static final float BARRAGE_DAMAGE = 3.0F;
    public static final int BARRAGE_BOLTS = 5;
    public static final float BURST_DAMAGE = 7.0F;
    public static final double BURST_RADIUS = 3.0;
    // How far his boss bar shows without an arena (docs: 32 blocks from the arena's center).
    private static final double BAR_RANGE = 32.0;
    // How far he looks for players without an arena, and how far his bolts fly.
    private static final double REACH = 24.0;
    private static final double BOLT_SPEED = 1.0;
    // The distance he keeps from his target, and how high he hovers over the floor.
    private static final double KEEP_DISTANCE = 6.0;
    private static final double HOVER = 1.5;

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(getDisplayName(),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10).setDarkenScreen(true);
    private int phase = 1;
    private int phaseChange;
    private int abilityCount;
    private int abilityTimer = BossPhases.abilityInterval(1);
    private int boltTimer = BossPhases.boltInterval(1);
    private int mirrorTicks;
    private ArenaSite arena;
    private BlockPos home;

    public Aetheron(EntityType<? extends Aetheron> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 10, true);
        setNoGravity(true);
        xpReward = 50;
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
    protected void registerGoals() {
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    /** Ties him to an arena: he stays inside it and comes back to this spawn point. */
    public void setArena(ArenaSite site, BlockPos spawn) {
        this.arena = site;
        this.home = spawn.immutable();
        setPersistenceRequired();
    }

    public Optional<ArenaSite> arena() {
        return Optional.ofNullable(arena);
    }

    public java.util.Collection<ServerPlayer> bossBarPlayers() {
        return bossEvent.getPlayers();
    }

    public int phase() {
        return phase;
    }

    public boolean changingPhase() {
        return phaseChange > 0;
    }

    public boolean mirroring() {
        return mirrorTicks > 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossTick();
        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            Vec3 away = position().subtract(target.position());
            Vec3 flat = new Vec3(away.x, 0.0, away.z);
            Vec3 spot = flat.lengthSqr() < 1.0E-4 ? position() : target.position().add(flat.normalize().scale(KEEP_DISTANCE));
            double y = arena != null ? arena.floorY() + 1 + HOVER : target.getY() + HOVER;
            moveControl.setWantedPosition(spot.x, y, spot.z, 1.0);
        }
    }

    /**
     * One tick of his fight: the phase, the phase change, the mirror, the bolt and the abilities,
     * and the boss bar. Runs from the AI step; GameTests call it directly.
     */
    public void bossTick() {
        bossEvent.setProgress(getHealth() / getMaxHealth());
        showBar();
        if (arena != null && home != null && !arena.inside(position())) {
            teleportTo(home.getX() + 0.5, home.getY() + HOVER, home.getZ() + 0.5);
        }
        if (mirrorTicks > 0) {
            mirrorTicks--;
            if (level() instanceof ServerLevel server && mirrorTicks % 4 == 0) {
                server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 6, 0.6, 0.8, 0.6, 0.01);
            }
        }
        int wanted = BossPhases.phase(getHealth(), getMaxHealth());
        if (wanted > phase) {
            phase = wanted;
            phaseChange = BossPhases.PHASE_CHANGE_TICKS;
            abilityCount = 0;
            abilityTimer = BossPhases.abilityInterval(phase);
            announce(phase);
            if (phase >= 2 && arena != null && level() instanceof ServerLevel server) {
                ArenaService.openRifts(server, arena);
            }
        }
        if (phaseChange > 0) {
            phaseChange--;
            return;
        }
        LivingEntity target = getTarget();
        if (--boltTimer <= 0) {
            boltTimer = BossPhases.boltInterval(phase);
            if (target != null && target.isAlive() && hasLineOfSight(target)) {
                shoot(target, BOLT_DAMAGE, false);
            }
        }
        if (--abilityTimer <= 0) {
            abilityTimer = BossPhases.abilityInterval(phase);
            if (!players().isEmpty()) {
                useAbility(BossPhases.abilityFor(phase, abilityCount++));
            }
        }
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

    /** The players he fights: those inside his arena, or near him without one. */
    private List<ServerPlayer> players() {
        if (!(level() instanceof ServerLevel server)) {
            return List.of();
        }
        return server.players().stream()
                .filter(player -> player.isAlive() && !player.isSpectator())
                .filter(player -> arena != null ? arena.inside(player.position()) : player.distanceTo(this) <= REACH)
                .toList();
    }

    private void announce(int newPhase) {
        playSound(SoundEvents.WITHER_AMBIENT, 3.0F, 0.6F);
        Component line = Component.translatable("message.magicboom.aetheron.phase" + newPhase);
        if (level() instanceof ServerLevel server) {
            server.players().stream()
                    .filter(player -> arena != null ? arena.area().contains(player.position()) : player.distanceTo(this) <= REACH)
                    .forEach(player -> player.sendSystemMessage(line));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (changingPhase() || isInvulnerableTo(source)) {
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

    /**
     * Shows the boss bar to the players at his arena (its island and ledge) or, without an arena,
     * within {@link #BAR_RANGE} blocks, and hides it from everyone else.
     */
    private void showBar() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (ServerPlayer player : server.players()) {
            boolean near = arena != null ? arena.area().contains(player.position()) : player.distanceTo(this) <= BAR_RANGE;
            if (near) {
                bossEvent.addPlayer(player);
            } else {
                bossEvent.removePlayer(player);
            }
        }
        for (ServerPlayer player : List.copyOf(bossEvent.getPlayers())) {
            if (player.level() != level() || player.isRemoved()) {
                bossEvent.removePlayer(player);
            }
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("phase", phase);
        if (arena != null && home != null) {
            tag.putString("arena", arena.school().getSerializedName());
            tag.putLong("home", home.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        phase = Math.max(1, tag.getInt("phase"));
        if (tag.contains("home")) {
            for (SpellSchool school : SpellSchool.values()) {
                if (school.getSerializedName().equals(tag.getString("arena"))) {
                    ArenaSite.of(school).ifPresent(site -> setArena(site, BlockPos.of(tag.getLong("home"))));
                }
            }
        }
        if (hasCustomName()) {
            bossEvent.setName(getDisplayName());
        }
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        bossEvent.setName(getDisplayName());
    }

    @Override
    public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance effect) {
        // Bosses shrug off control (docs/combat.md section 2); only harmless effects stay.
        return effect.getEffect().value().isBeneficial() && super.canBeAffected(effect);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return super.isAlliedTo(other) || other.getType().is(com.magicboom.world.SchoolSites.creatures(SpellSchool.ARCANUM));
    }
}
