package com.magicboom.entity;

import com.magicboom.arena.ArenaService;
import com.magicboom.arena.ArenaSite;
import com.magicboom.spell.SpellSchool;
import com.magicboom.world.SchoolSites;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Shared plumbing for a school's arena boss ({@code docs/combat.md} section 2; M8 design): boss bar,
 * three phases with {@link BossPhases#PHASE_CHANGE_TICKS} of invulnerability between them, opening
 * the arena's phase-2 hazard, arena leash, save/load, effect filtering, and school allies.
 */
public abstract class SchoolBoss extends Monster {
    /** How far the boss bar shows without an arena (32 blocks). */
    protected static final double BAR_RANGE = 32.0;
    /** How far the boss looks for players without an arena, and how far its bolts fly. */
    protected static final double REACH = 24.0;

    private final ServerBossEvent bossEvent;
    private int phase = 1;
    private int phaseChange;
    private int abilityCount;
    private int abilityTimer = BossPhases.abilityInterval(1);
    private int boltTimer = BossPhases.boltInterval(1);
    private ArenaSite arena;
    private BlockPos home;

    protected SchoolBoss(EntityType<? extends SchoolBoss> type, Level level, BossEvent.BossBarColor barColor) {
        super(type, level);
        this.bossEvent = (ServerBossEvent) new ServerBossEvent(getDisplayName(), barColor, BossEvent.BossBarOverlay.NOTCHED_10)
                .setDarkenScreen(true);
        xpReward = 50;
    }

    protected abstract SpellSchool school();

    protected abstract String bossKey();

    protected abstract void basicAttack(LivingEntity target);

    protected abstract void triggerAbility(int phase, int count);

    protected double spawnHover() {
        return 0.0;
    }

    protected void tickEffects() {
    }

    @Override
    protected void registerGoals() {
        // With nobody to fight (a creative visitor is never a target) it still paces its ground.
        goalSelector.addGoal(6, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                setInterval(30);
                return getTarget() == null && !isNoGravity() && super.canUse();
            }
        });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    /** Ties the boss to an arena: it stays inside it and comes back to this spawn point. */
    public void setArena(ArenaSite site, BlockPos spawn) {
        this.arena = site;
        this.home = spawn.immutable();
        setPersistenceRequired();
    }

    public Optional<ArenaSite> arena() {
        return Optional.ofNullable(arena);
    }

    public Collection<ServerPlayer> bossBarPlayers() {
        return bossEvent.getPlayers();
    }

    public int phase() {
        return phase;
    }

    public boolean changingPhase() {
        return phaseChange > 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossTick();
    }

    /**
     * One tick of the boss fight: the phase, the phase change, the basic attack, the abilities, and
     * the boss bar. Runs from the AI step; GameTests call it directly.
     */
    public void bossTick() {
        bossEvent.setProgress(getHealth() / getMaxHealth());
        showBar();
        if (arena != null && home != null && !arena.inside(position())) {
            teleportTo(home.getX() + 0.5, home.getY() + spawnHover(), home.getZ() + 0.5);
        }
        tickEffects();
        int wanted = BossPhases.phase(getHealth(), getMaxHealth());
        if (wanted > phase) {
            phase = wanted;
            phaseChange = BossPhases.PHASE_CHANGE_TICKS;
            abilityCount = 0;
            abilityTimer = BossPhases.abilityInterval(phase);
            announce(phase);
            if (phase >= 2 && arena != null && level() instanceof ServerLevel server) {
                ArenaService.openHazards(server, arena);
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
                basicAttack(target);
            }
        }
        if (--abilityTimer <= 0) {
            abilityTimer = BossPhases.abilityInterval(phase);
            if (!players().isEmpty()) {
                triggerAbility(phase, abilityCount++);
            }
        }
    }

    /** The players the boss fights: those inside its arena, or near it without one. */
    protected List<ServerPlayer> players() {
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
        Component line = Component.translatable("message.magicboom." + bossKey() + ".phase" + newPhase);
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
        return super.hurt(source, amount);
    }

    /**
     * Shows the boss bar to the players at its arena (its island and ledge) or, without an arena,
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
            for (SpellSchool s : SpellSchool.values()) {
                if (s.getSerializedName().equals(tag.getString("arena"))) {
                    ArenaSite.of(s).ifPresent(site -> setArena(site, BlockPos.of(tag.getLong("home"))));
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
    public boolean canBeAffected(MobEffectInstance effect) {
        // Bosses shrug off control (docs/combat.md section 2); only harmless effects stay.
        return effect.getEffect().value().isBeneficial() && super.canBeAffected(effect);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return super.isAlliedTo(other) || other.getType().is(SchoolSites.creatures(school()));
    }

    // Voices from tools/sounds.py; a creature without one keeps the vanilla sound.
    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        net.minecraft.sounds.SoundEvent voice = com.magicboom.entity.ModSounds.voice(this, "ambient");
        return voice != null ? voice : super.getAmbientSound();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        net.minecraft.sounds.SoundEvent voice = com.magicboom.entity.ModSounds.voice(this, "hurt");
        return voice != null ? voice : super.getHurtSound(source);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        net.minecraft.sounds.SoundEvent voice = com.magicboom.entity.ModSounds.voice(this, "death");
        return voice != null ? voice : super.getDeathSound();
    }
}
