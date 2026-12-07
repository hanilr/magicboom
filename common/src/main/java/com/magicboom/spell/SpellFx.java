package com.magicboom.spell;

import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.network.SpellFxPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The server's side of the spell effects: gathers what a cast landed on and tells the clients
 * nearby to draw it. Server thread only.
 */
public final class SpellFx {
    private static final double VIEW_DISTANCE = 96.0;
    private static final List<Integer> LANDED = new ArrayList<>();

    private SpellFx() {
    }

    /** Called before a spell's effect runs. */
    public static void begin() {
        LANDED.clear();
    }

    /** One creature the running spell landed on. */
    public static void landed(Entity target) {
        LANDED.add(target.getId());
    }

    /** Draws a cast that succeeded. */
    public static void cast(ServerPlayer caster, Spell spell, double power) {
        ServerLevel level = caster.serverLevel();
        Vec3 eye = caster.getEyePosition();
        double range = spell.range() > 0.0 ? spell.range() * power : 5.0;
        Vec3 to = level.clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(range)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, caster)).getLocation();
        int duration = spell.durationTicks();
        for (StatusEffectSpec effect : spell.statusEffects()) {
            duration = Math.max(duration, effect.durationTicks());
        }
        send(level, eye, new SpellFxPayload(spell.id(), false, caster.getId(), eye, to, List.copyOf(LANDED),
                (float) (spell.radius() * power), duration));
        LANDED.clear();
    }

    /** Draws a projectile landing; {@code target} is null when it hit a block. */
    public static void impact(ServerLevel level, ResourceLocation spell, Vec3 at, Entity target) {
        send(level, at, new SpellFxPayload(spell, true, -1, at, at, target == null ? List.of() : List.of(target.getId()), 0.0F, 0));
    }

    private static void send(ServerLevel level, Vec3 at, SpellFxPayload payload) {
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(at) <= VIEW_DISTANCE * VIEW_DISTANCE) {
                MagicBoomNetwork.sendToPlayer(player, payload);
            }
        }
    }
}
