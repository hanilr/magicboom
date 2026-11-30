package com.magicboom.entity;

import com.magicboom.spell.StatusEffectSpec;
import com.magicboom.spell.effect.SpellDamage;
import com.magicboom.spell.effect.StatusEffects;
import com.mojang.serialization.Codec;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Every projectile spell ({@code docs/registry.md} section 3). The spell's numbers are copied in
 * when it is fired; only the particle id is synced, because the client only draws the trail.
 *
 * <p>The projectile disappears when it hits a block or an entity, or once it has flown its range.
 * It never hits its owner, and it only hurts another player when that player may be harmed (PvP
 * on, not on the same team), following {@code docs/world.md} section 10.
 */
public class SpellProjectile extends Projectile {
    private static final EntityDataAccessor<String> PARTICLE =
            SynchedEntityData.defineId(SpellProjectile.class, EntityDataSerializers.STRING);

    private double damage;
    private double range;
    private double gravity;
    private double travelled;
    private List<StatusEffectSpec> effects = List.of();
    private int igniteTicks;
    private double armorPierce;

    private static final Codec<List<StatusEffectSpec>> EFFECTS_CODEC = StatusEffectSpec.CODEC.listOf();

    public SpellProjectile(EntityType<? extends SpellProjectile> type, Level level) {
        super(type, level);
    }

    /**
     * Sets up a freshly created projectile before it is added to the level.
     */
    public void configure(double damage, double range, double gravity, ResourceLocation particle,
                          List<StatusEffectSpec> effects, int igniteTicks, double armorPierce) {
        this.damage = damage;
        this.range = range;
        this.gravity = gravity;
        this.effects = List.copyOf(effects);
        this.igniteTicks = igniteTicks;
        this.armorPierce = armorPierce;
        this.entityData.set(PARTICLE, particle.toString());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PARTICLE, "");
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();

        if (!level().isClientSide()) {
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                onHit(hit);
                return;
            }
        } else {
            trail();
        }

        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        if (gravity != 0.0) {
            setDeltaMovement(motion.x, motion.y - gravity, motion.z);
        }
        travelled += motion.length();
        if (!level().isClientSide() && travelled >= range) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && target != getOwner();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        Entity owner = getOwner();
        boolean blockedByPvp = target instanceof Player player && !mayHarm(owner, player);
        if (!blockedByPvp) {
            hit(target, owner);
        }
        discard();
    }

    /**
     * Deals the damage, then fire and status effects. Armor counts in full unless the spell pierces
     * part of it, in which case the reduction is worked out here (as {@code shatter} does).
     */
    private void hit(Entity target, Entity owner) {
        ServerLevel level = (ServerLevel) level();
        if (damage > 0.0) {
            DamageSource source = SpellDamage.spell(level, this, owner);
            if (armorPierce > 0.0 && target instanceof LivingEntity living) {
                float reduced = SpellDamage.damageAfterPartialArmor(living, (float) damage, armorPierce, source);
                SpellDamage.deal(target, SpellDamage.armorPiercing(level, this, owner), reduced);
            } else {
                SpellDamage.deal(target, source, (float) damage);
            }
        }
        if (igniteTicks > 0) {
            target.igniteForTicks(igniteTicks);
        }
        if (target instanceof LivingEntity living && living.isAlive()) {
            StatusEffects.applyAll(effects, living, owner);
        }
    }

    /**
     * A player may only be hurt when the caster may harm them. Without a known caster (it logged
     * out, or the projectile was loaded from a saved chunk) the server's PvP setting decides, so a
     * logout never turns a bolt into a PvP bypass.
     */
    private boolean mayHarm(Entity owner, Player target) {
        if (owner instanceof ServerPlayer caster) {
            return caster.canHarmPlayer(target);
        }
        return target.getServer() != null && target.getServer().isPvpAllowed();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        discard();
    }

    private void trail() {
        ResourceLocation id = ResourceLocation.tryParse(entityData.get(PARTICLE));
        if (id != null && BuiltInRegistries.PARTICLE_TYPE.get(id) instanceof SimpleParticleType particle) {
            ParticleOptions options = particle;
            level().addParticle(options, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("damage", damage);
        tag.putDouble("range", range);
        tag.putDouble("gravity", gravity);
        tag.putDouble("travelled", travelled);
        tag.putString("particle", entityData.get(PARTICLE));
        tag.putInt("ignite_ticks", igniteTicks);
        tag.putDouble("armor_pierce", armorPierce);
        EFFECTS_CODEC.encodeStart(NbtOps.INSTANCE, effects).result().ifPresent(effectsTag -> tag.put("effects", effectsTag));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.getDouble("damage");
        range = tag.getDouble("range");
        gravity = tag.getDouble("gravity");
        travelled = tag.getDouble("travelled");
        entityData.set(PARTICLE, tag.getString("particle"));
        igniteTicks = tag.getInt("ignite_ticks");
        armorPierce = tag.getDouble("armor_pierce");
        effects = tag.contains("effects", Tag.TAG_LIST)
                ? EFFECTS_CODEC.parse(NbtOps.INSTANCE, tag.get("effects")).result().orElse(List.of())
                : List.of();
    }
}
