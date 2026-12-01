package com.magicboom.entity;

import com.magicboom.spell.effect.Targets;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * One end of a Porta ({@code portal}) pair ({@code docs/registry.md} section 3). A creature that
 * steps into one end comes out of the other and must wait a moment (vanilla's portal cooldown)
 * before any portal takes it again, so it does not bounce straight back. Both ends close when the
 * spell's time runs out, or when the other end is gone.
 *
 * <p>Players and mobs travel; bosses, creatures that cannot be hurt, riders, and their mounts do
 * not, and nobody is sent while the exit has no room for their body or holds a liquid. The ends
 * only draw particles; there is no model.
 */
public class SpellPortal extends Entity {
    /** Ticks a creature waits after a trip before it can use a portal again (two seconds). */
    public static final int TRAVEL_COOLDOWN = 40;

    private UUID partner;
    private int remainingTicks;

    public SpellPortal(EntityType<? extends SpellPortal> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /**
     * Ties this end to the other one and sets how long both stay open.
     */
    public void link(SpellPortal other, int ticks) {
        this.partner = other.getUUID();
        this.remainingTicks = ticks;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.PORTAL, getRandomX(0.5), getRandomY(), getRandomZ(0.5),
                        (random.nextDouble() - 0.5) * 0.5, -random.nextDouble(), (random.nextDouble() - 0.5) * 0.5);
            }
            return;
        }
        ServerLevel level = (ServerLevel) level();
        Entity other = partner == null ? null : level.getEntity(partner);
        if (--remainingTicks <= 0 || !(other instanceof SpellPortal exit) || exit.isRemoved()) {
            discard();
            return;
        }
        List<LivingEntity> travellers = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox(),
                entity -> entity.isAlive() && !entity.isSpectator() && !entity.isOnPortalCooldown()
                        && !entity.isPassenger() && !entity.isVehicle() && !Targets.isFixed(entity));
        for (LivingEntity traveller : travellers) {
            send(traveller, exit);
        }
    }

    private void send(LivingEntity traveller, SpellPortal exit) {
        Vec3 out = exit.position();
        // The exit may have changed since the portal opened (a block or lava placed there), and a
        // big creature needs more room than a player: nobody is sent into a wall or a liquid.
        net.minecraft.world.phys.AABB body = traveller.getBoundingBox().move(out.subtract(traveller.position()));
        if (!level().noCollision(traveller, body) || level().containsAnyLiquid(body)) {
            return;
        }
        if (traveller instanceof ServerPlayer player) {
            player.teleportTo(out.x, out.y, out.z);
        } else {
            traveller.teleportTo(out.x, out.y, out.z);
        }
        traveller.resetFallDistance();
        traveller.setPortalCooldown(TRAVEL_COOLDOWN);
        level().playSound(null, out.x, out.y, out.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        partner = tag.hasUUID("partner") ? tag.getUUID("partner") : null;
        remainingTicks = tag.getInt("remaining");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (partner != null) {
            tag.putUUID("partner", partner);
        }
        tag.putInt("remaining", remainingTicks);
    }
}
