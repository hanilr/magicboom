package com.magicboom.entity;

import com.magicboom.spell.StatusEffectSpec;
import com.magicboom.spell.effect.MirrorWard;
import com.magicboom.spell.effect.SpellDamage;
import com.magicboom.spell.effect.StatusEffects;
import com.mojang.serialization.Codec;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Every projectile spell ({@code docs/registry.md} section 3). The spell's numbers are copied in
 * when it is fired; only the name of its look is synced, because the client only draws the trail.
 *
 * <p>The projectile disappears when it hits a block or an entity, or once it has flown its range.
 * It never hits its owner, and it only hurts another player when that player may be harmed (PvP
 * on, not on the same team), following {@code docs/world.md} section 10.
 *
 * <p>A homing projectile ({@code seeker}) turns a little each tick toward the nearest creature
 * ahead of it. A bouncing one ({@code ricochet}) flies on from each creature it hits to the nearest
 * one it has not hit yet, until its bounces are used up.
 */
public class SpellProjectile extends Projectile {
    private static final EntityDataAccessor<String> PARTICLE =
            SynchedEntityData.defineId(SpellProjectile.class, EntityDataSerializers.STRING);

    // How far a homing or bouncing projectile looks for its next creature, in blocks.
    private static final double SEARCH_RADIUS = com.magicboom.config.Balance.d("SpellProjectile.SEARCH_RADIUS", 8.0);
    // How much of the turn toward its creature a homing projectile makes each tick (0 to 1).
    private static final double HOMING_TURN = com.magicboom.config.Balance.d("SpellProjectile.HOMING_TURN", 0.25);
    // A homing projectile only turns toward creatures within this cone ahead of it (cosine of 60°).
    private static final double HOMING_MIN_COS = com.magicboom.config.Balance.d("SpellProjectile.HOMING_MIN_COS", 0.5);

    private double damage;
    private double range;
    private double gravity;
    private double travelled;
    private List<StatusEffectSpec> effects = List.of();
    private int igniteTicks;
    private double armorPierce;
    // The spell that fired this projectile, for Reddo; absent in projectiles saved before M7a.
    private Optional<ResourceLocation> spell = Optional.empty();
    private boolean homing;
    private int bounces;
    // Creatures this projectile has already hit; a bouncing projectile never hits one twice.
    // Saved with the projectile, so a reload does not let it hit one again.
    private final Set<UUID> alreadyHit = new HashSet<>();

    private static final Codec<List<StatusEffectSpec>> EFFECTS_CODEC = StatusEffectSpec.CODEC.listOf();

    public SpellProjectile(EntityType<? extends SpellProjectile> type, Level level) {
        super(type, level);
    }

    /**
     * Sets up a freshly created projectile before it is added to the level.
     */
    public void configure(ResourceLocation spell, double damage, double range, double gravity, ResourceLocation particle,
                          List<StatusEffectSpec> effects, int igniteTicks, double armorPierce) {
        this.spell = Optional.of(spell);
        this.damage = damage;
        this.range = range;
        this.gravity = gravity;
        this.effects = List.copyOf(effects);
        this.igniteTicks = igniteTicks;
        this.armorPierce = armorPierce;
        this.entityData.set(PARTICLE, look(spell, particle));
    }

    /** Which effect the client draws: the spell's own, or for creatures' bolts the one their particle names. */
    private static String look(ResourceLocation spell, ResourceLocation particle) {
        if (!spell.getPath().equals("bolt")) {
            return spell.getPath();
        }
        return switch (particle.getPath()) {
            case "flame", "ignis" -> "bolt_fire";
            case "snowflake" -> "bolt_frost";
            case "smoke", "soul" -> "bolt_shadow";
            case "end_rod" -> "bolt_light";
            case "electric_spark", "cloud" -> "bolt_lightning";
            case "composter" -> "bolt_venom";
            default -> "bolt";
        };
    }

    /**
     * Makes the projectile homing and gives it bounces; call after {@link #configure}.
     */
    public void configureFlight(boolean homing, int bounces) {
        this.homing = homing;
        this.bounces = bounces;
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
            if (homing) {
                motion = steer(motion);
            }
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
        // A Vigil sentry fires from inside its own body, so spell projectiles pass through sentries.
        return super.canHitEntity(target) && target != getOwner() && !(target instanceof Sentry)
                && (getOwner() == null || target.getRootVehicle() != getOwner().getRootVehicle())
                && !alreadyHit.contains(target.getUUID())
                // A turret's stray shot never costs its owner a villager.
                && !(target instanceof net.minecraft.world.entity.npc.AbstractVillager && spell.filter(id -> id.getPath().equals("sentry")).isPresent())
                // A creature's bolt (a Mirror Wisp's) passes through other hostile creatures.
                && !(getOwner() instanceof net.minecraft.world.entity.Mob && target instanceof net.minecraft.world.entity.monster.Enemy);
    }

    /**
     * Turns the flight part of the way toward the nearest creature ahead, keeping the speed.
     */
    private Vec3 steer(Vec3 motion) {
        double speed = motion.length();
        if (speed == 0.0) {
            return motion;
        }
        Vec3 heading = motion.normalize();
        Vec3 here = position();
        Optional<LivingEntity> target = nearestTarget(here, candidate -> {
            Vec3 toTarget = candidate.getBoundingBox().getCenter().subtract(here);
            return toTarget.lengthSqr() > 0.0 && toTarget.normalize().dot(heading) >= HOMING_MIN_COS;
        });
        if (target.isEmpty()) {
            return motion;
        }
        Vec3 wanted = target.get().getBoundingBox().getCenter().subtract(here).normalize();
        Vec3 turned = heading.add(wanted.subtract(heading).scale(HOMING_TURN)).normalize().scale(speed);
        setDeltaMovement(turned);
        hasImpulse = true;
        return turned;
    }

    /**
     * The closest living creature around a point that this projectile could hit and may harm, in
     * plain view of that point, and that passes the filter.
     */
    private Optional<LivingEntity> nearestTarget(Vec3 from, Predicate<LivingEntity> filter) {
        Entity owner = getOwner();
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(SEARCH_RADIUS),
                        candidate -> candidate.isAlive() && !candidate.isSpectator() && canHitEntity(candidate)
                                && !(candidate instanceof Player player && !mayHarm(owner, player))
                                && candidate.getBoundingBox().getCenter().distanceTo(from) <= SEARCH_RADIUS
                                && clearPath(from, candidate.getBoundingBox().getCenter())
                                && filter.test(candidate))
                .stream()
                .min(Comparator.comparingDouble(candidate -> candidate.getBoundingBox().getCenter().distanceToSqr(from)));
    }

    private boolean clearPath(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() == HitResult.Type.MISS;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        Entity owner = getOwner();
        boolean blockedByPvp = target instanceof Player player && !mayHarm(owner, player);
        if (!blockedByPvp) {
            hit(target, owner);
            com.magicboom.spell.SpellFx.impact((ServerLevel) level(), com.magicboom.MagicBoom.id(entityData.get(PARTICLE)),
                    result.getLocation(), target);
            alreadyHit.add(target.getUUID());
            if (bounces > 0 && bounceFrom(target)) {
                return;
            }
        }
        discard();
    }

    /**
     * Sends the projectile on from the creature it just hit to the nearest one it has not hit,
     * with a fresh range. Returns false when there is none.
     */
    private boolean bounceFrom(Entity hitTarget) {
        Vec3 from = hitTarget.getBoundingBox().getCenter();
        Optional<LivingEntity> next = nearestTarget(from, candidate -> candidate != hitTarget);
        if (next.isEmpty()) {
            return false;
        }
        bounces--;
        double speed = getDeltaMovement().length();
        Vec3 direction = next.get().getBoundingBox().getCenter().subtract(from).normalize();
        setPos(from.x, from.y, from.z);
        setDeltaMovement(direction.scale(speed));
        hasImpulse = true;
        travelled = 0.0;
        return true;
    }

    /**
     * Deals the damage, then fire and status effects. Armor counts in full unless the spell pierces
     * part of it, in which case the reduction is worked out here (as {@code shatter} does).
     */
    private void hit(Entity target, Entity owner) {
        com.magicboom.spell.Spell cast = spell.flatMap(com.magicboom.spell.SpellRegistry.INSTANCE::get).orElse(null);
        SpellDamage.during(cast, () -> {
            hitNow(target, owner);
            return null;
        });
    }

    private void hitNow(Entity target, Entity owner) {
        ServerLevel level = (ServerLevel) level();
        boolean landed = true;
        if (damage > 0.0) {
            DamageSource source = SpellDamage.spell(level, this, owner);
            if (armorPierce > 0.0 && target instanceof LivingEntity living) {
                float reduced = SpellDamage.damageAfterPartialArmor(living, (float) damage, armorPierce, source);
                landed = SpellDamage.deal(target, SpellDamage.armorPiercing(level, this, owner), reduced);
            } else {
                landed = SpellDamage.deal(target, source, (float) damage);
            }
        }
        if (landed && igniteTicks > 0) {
            target.igniteForTicks(igniteTicks);
        }
        if (landed && target instanceof LivingEntity living && living.isAlive()) {
            StatusEffects.applyAll(effects, living, owner);
        }
        if (target instanceof LivingEntity living) {
            spell.ifPresent(id -> MirrorWard.landed(living, owner, id));
        }
    }

    /**
     * A player may only be hurt when the caster may harm them. Without a known caster (it logged
     * out, or the projectile was loaded from a saved chunk) the server's PvP setting decides, so a
     * logout never turns a bolt into a PvP bypass. A creature's bolt always may.
     */
    private boolean mayHarm(Entity owner, Player target) {
        if (owner instanceof ServerPlayer caster) {
            return caster.canHarmPlayer(target);
        }
        // A creature's bolt (a Mirror Wisp's): PvP rules are about players, so it always may.
        if (owner instanceof LivingEntity) {
            return true;
        }
        return target.getServer() != null && target.getServer().isPvpAllowed();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level() instanceof ServerLevel server) {
            com.magicboom.spell.SpellFx.impact(server, com.magicboom.MagicBoom.id(entityData.get(PARTICLE)), result.getLocation(), null);
        }
        discard();
    }

    private void trail() {
        com.magicboom.spell.FxHooks.projectile.accept(this, entityData.get(PARTICLE));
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
        spell.ifPresent(id -> tag.putString("spell", id.toString()));
        tag.putBoolean("homing", homing);
        tag.putInt("bounces", bounces);
        net.minecraft.nbt.ListTag hits = new net.minecraft.nbt.ListTag();
        alreadyHit.forEach(id -> hits.add(net.minecraft.nbt.NbtUtils.createUUID(id)));
        tag.put("already_hit", hits);
        EFFECTS_CODEC.encodeStart(NbtOps.INSTANCE, effects).result().ifPresent(effectsTag -> tag.put("effects", effectsTag));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.getDouble("damage");
        range = tag.getDouble("range");
        gravity = tag.getDouble("gravity");
        travelled = tag.getDouble("travelled");
        // Projectiles saved by older versions hold a namespaced particle id.
        String saved = tag.getString("particle");
        entityData.set(PARTICLE, saved.substring(saved.indexOf(':') + 1));
        igniteTicks = tag.getInt("ignite_ticks");
        armorPierce = tag.getDouble("armor_pierce");
        spell = tag.contains("spell", Tag.TAG_STRING) ? Optional.ofNullable(ResourceLocation.tryParse(tag.getString("spell"))) : Optional.empty();
        homing = tag.getBoolean("homing");
        bounces = tag.getInt("bounces");
        alreadyHit.clear();
        tag.getList("already_hit", Tag.TAG_INT_ARRAY).forEach(id -> alreadyHit.add(net.minecraft.nbt.NbtUtils.loadUUID(id)));
        effects = tag.contains("effects", Tag.TAG_LIST)
                ? EFFECTS_CODEC.parse(NbtOps.INSTANCE, tag.get("effects")).result().orElse(List.of())
                : List.of();
    }
}
