package com.magicboom.entity;

import com.magicboom.item.ModItems;
import com.magicboom.world.VillageRaids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * The marauders ({@code docs/world.md} section 4.4): the cult that haunts the Regnum's wizard
 * villages. They live in camps on the ground, walk in patrols to a village, and in a raid come in
 * waves. Raiders sent to a village carry a rally point and walk to it when they have nothing to
 * fight.
 */
public abstract class DreadRaider extends Monster {
    @Nullable
    private BlockPos rally;

    protected DreadRaider(EntityType<? extends DreadRaider> type, Level level) {
        super(type, level);
    }

    /** Where this raider is headed when it has no target: the village it was sent to. */
    public void setRally(@Nullable BlockPos rally) {
        this.rally = rally;
    }

    @Nullable
    public BlockPos rally() {
        return rally;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (rally != null) {
            tag.putIntArray("Rally", new int[] {rally.getX(), rally.getY(), rally.getZ()});
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int[] at = tag.getIntArray("Rally");
        rally = at.length == 3 ? new BlockPos(at[0], at[1], at[2]) : null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        addAttackGoals();
        goalSelector.addGoal(5, new RallyGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, DreadRaider.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        // Raiders sent to a village also go for its wizards.
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, com.magicboom.npc.WizardVillagerEntity.class, 10, true, false,
                wizard -> rally != null));
    }

    protected abstract void addAttackGoals();

    /** Walks toward the rally point while nothing is being fought. */
    private static final class RallyGoal extends Goal {
        private final DreadRaider raider;

        RallyGoal(DreadRaider raider) {
            this.raider = raider;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            BlockPos rally = raider.rally;
            return rally != null && raider.getTarget() == null && rally.distSqr(raider.blockPosition()) > 36.0;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && !raider.getNavigation().isDone();
        }

        @Override
        public void start() {
            BlockPos rally = raider.rally;
            raider.getNavigation().moveTo(rally.getX() + 0.5, rally.getY(), rally.getZ() + 0.5, 1.0);
        }
    }

    /** A raider of the cult with an axe or a blade: the foot soldier. */
    public static class Marauder extends DreadRaider {
        public Marauder(EntityType<? extends Marauder> type, Level level) {
            super(type, level);
        }

        public static AttributeSupplier.Builder createAttributes() {
            return Mob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH, 24.0)
                    .add(Attributes.ATTACK_DAMAGE, 5.0)
                    .add(Attributes.MOVEMENT_SPEED, 0.3)
                    .add(Attributes.FOLLOW_RANGE, 28.0);
        }

        @Override
        protected void addAttackGoals() {
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        }

        @Override
        protected SoundEvent getAmbientSound() {
            SoundEvent voice = ModSounds.voice(this, "ambient");
            return voice != null ? voice : SoundEvents.PILLAGER_AMBIENT;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            SoundEvent voice = ModSounds.voice(this, "hurt");
            return voice != null ? voice : SoundEvents.PILLAGER_HURT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            SoundEvent voice = ModSounds.voice(this, "death");
            return voice != null ? voice : SoundEvents.PILLAGER_DEATH;
        }
    }

    /** A caster of the cult: stays back and hexes a target in sight, weakening and slowing it. */
    public static class Hexer extends DreadRaider {
        public static final float HEX_DAMAGE = com.magicboom.config.Balance.f("DreadRaider.HEX_DAMAGE", 4.0F);
        public static final double HEX_RANGE = com.magicboom.config.Balance.d("DreadRaider.HEX_RANGE", 14.0);
        public static final int HEX_COOLDOWN = com.magicboom.config.Balance.i("DreadRaider.HEX_COOLDOWN", 50);
        private int cooldown;

        public Hexer(EntityType<? extends Hexer> type, Level level) {
            super(type, level);
        }

        public static AttributeSupplier.Builder createAttributes() {
            return Mob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH, 18.0)
                    .add(Attributes.ATTACK_DAMAGE, 2.0)
                    .add(Attributes.MOVEMENT_SPEED, 0.27)
                    .add(Attributes.FOLLOW_RANGE, 28.0);
        }

        @Override
        protected void addAttackGoals() {
            goalSelector.addGoal(2, new HexGoal(this));
        }

        /** The hex: a bolt of soul fire that hurts, weakens and slows. Server side. */
        public void hex(LivingEntity target) {
            target.hurt(damageSources().indirectMagic(this, this), HEX_DAMAGE);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 1.0F);
            if (level() instanceof ServerLevel server) {
                com.magicboom.spell.SpellFx.impact(server, com.magicboom.MagicBoom.id("bolt_shadow"),
                        target.position().add(0.0, target.getBbHeight() * 0.5, 0.0), target);
            }
            if (level() instanceof ServerLevel server) {
                var from = getEyePosition();
                var to = target.getEyePosition();
                for (int i = 0; i <= 12; i++) {
                    var at = from.lerp(to, i / 12.0);
                    server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }

        @Override
        protected SoundEvent getAmbientSound() {
            SoundEvent voice = ModSounds.voice(this, "ambient");
            return voice != null ? voice : SoundEvents.EVOKER_AMBIENT;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            SoundEvent voice = ModSounds.voice(this, "hurt");
            return voice != null ? voice : SoundEvents.EVOKER_HURT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            SoundEvent voice = ModSounds.voice(this, "death");
            return voice != null ? voice : SoundEvents.EVOKER_DEATH;
        }

        private static final class HexGoal extends Goal {
            private final Hexer hexer;

            HexGoal(Hexer hexer) {
                this.hexer = hexer;
                setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
            }

            @Override
            public boolean canUse() {
                LivingEntity target = hexer.getTarget();
                return target != null && target.isAlive();
            }

            // The synced aggressive flag raises the arms on the client.
            @Override
            public void start() {
                hexer.setAggressive(true);
            }

            @Override
            public void stop() {
                hexer.setAggressive(false);
            }

            @Override
            public void tick() {
                LivingEntity target = hexer.getTarget();
                if (target == null) {
                    return;
                }
                hexer.getLookControl().setLookAt(target, 30.0F, 30.0F);
                double distance = hexer.distanceToSqr(target);
                boolean sees = hexer.getSensing().hasLineOfSight(target);
                if (distance > 100.0 || !sees) {
                    hexer.getNavigation().moveTo(target, 1.0);
                } else {
                    hexer.getNavigation().stop();
                }
                if (hexer.cooldown > 0) {
                    hexer.cooldown--;
                } else if (sees && distance <= HEX_RANGE * HEX_RANGE) {
                    hexer.hex(target);
                    hexer.cooldown = HEX_COOLDOWN;
                }
            }
        }
    }

    /**
     * The captain of a camp or a raid's last wave: tough, hits hard, and every ten seconds cries
     * for war, strengthening the raiders near it. Killing a camp's warlord leaves the killer with
     * the dread omen, which calls a raid on the next village the killer enters.
     */
    public static class Warlord extends DreadRaider {
        public static final int WAR_CRY_INTERVAL = com.magicboom.config.Balance.i("DreadRaider.WAR_CRY_INTERVAL", 200);
        public static final double WAR_CRY_RANGE = com.magicboom.config.Balance.d("DreadRaider.WAR_CRY_RANGE", 12.0);

        public Warlord(EntityType<? extends Warlord> type, Level level) {
            super(type, level);
        }

        public static AttributeSupplier.Builder createAttributes() {
            return Mob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH, 70.0)
                    .add(Attributes.ARMOR, 6.0)
                    .add(Attributes.ATTACK_DAMAGE, 8.0)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                    .add(Attributes.MOVEMENT_SPEED, 0.28)
                    .add(Attributes.FOLLOW_RANGE, 32.0);
        }

        @Override
        protected void addAttackGoals() {
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        }

        /** The cry: strength and speed for every raider in range, and a burst of embers. */
        public void warCry() {
            for (DreadRaider ally : level().getEntitiesOfClass(DreadRaider.class, getBoundingBox().inflate(WAR_CRY_RANGE))) {
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0));
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
            }
            playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 0.8F);
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1.0, getZ(), 20, 0.8, 0.8, 0.8, 0.02);
            }
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!level().isClientSide() && getTarget() != null && tickCount % WAR_CRY_INTERVAL == 0) {
                warCry();
            }
        }

        @Override
        public void die(DamageSource source) {
            super.die(source);
            // A warlord of a camp (not one sent to a raid) marks whoever brings it down.
            if (!level().isClientSide() && rally() == null && getKillCredit() instanceof ServerPlayer killer) {
                VillageRaids.grantOmen(killer);
            }
        }

        @Override
        protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
            super.dropCustomDeathLoot(level, source, recentlyHit);
            spawnAtLocation(new ItemStack(ModItems.DREAD_ESSENCE.get(), 2 + random.nextInt(3)));
        }

        @Override
        protected SoundEvent getAmbientSound() {
            SoundEvent voice = ModSounds.voice(this, "ambient");
            return voice != null ? voice : SoundEvents.VINDICATOR_AMBIENT;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            SoundEvent voice = ModSounds.voice(this, "hurt");
            return voice != null ? voice : SoundEvents.VINDICATOR_HURT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            SoundEvent voice = ModSounds.voice(this, "death");
            return voice != null ? voice : SoundEvents.VINDICATOR_DEATH;
        }
    }
}
