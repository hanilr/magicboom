package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/**
 * {@code magicboom:recall} ({@code recall}, Revoca): sends the caster to where they would respawn:
 * their bed or respawn anchor, or the world spawn when they have none or it is gone. It works
 * across dimensions, so it also leads home from the Regnum (owner decision, 2026-12-01). Finding
 * the spot is vanilla's own respawn lookup, told not to use up an anchor's charge.
 */
public final class RecallEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        if (caster.isPassenger() || caster.isVehicle()) {
            return false;
        }
        // True keeps the anchor's charge: vanilla only spends one on a real respawn.
        DimensionTransition home = caster.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING);
        Vec3 spot = home.pos();
        caster.teleportTo(home.newLevel(), spot.x, spot.y, spot.z, home.yRot(), caster.getXRot());
        caster.resetFallDistance();
        return true;
    }
}
