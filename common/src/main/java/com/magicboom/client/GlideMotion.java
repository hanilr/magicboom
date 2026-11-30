package com.magicboom.client;

import com.magicboom.spell.effect.GlideEffect;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The client half of {@code Pervenire} ({@link GlideEffect}): while the local player glides in the
 * air, they keep the horizontal speed they had when the glide began, losing only 1% per tick
 * ({@link #RETAIN}) instead of vanilla's 9% air drag, so a throw from a launch pad carries them far.
 * The player moves on their own client, so this is where it has to happen.
 *
 * <p>It only carries momentum, never adds to it: the speed is held up to the "carried" speed, which
 * starts at the speed when the glide began and shrinks by {@link #RETAIN} each tick. Holding a
 * movement key in the air therefore steers but does not build up speed. It runs only on ticks in
 * which the player actually moved (not while the game is paused or the world is frozen).
 */
public final class GlideMotion {
    /** How much of the carried speed a glider keeps per tick, instead of vanilla's 0.91. */
    public static final double RETAIN = 0.99;
    private static final double VANILLA_DRAG = 0.91;

    // The speed the glide is still carrying, or a negative value when not gliding.
    private static double carried = -1.0;
    // The player tick seen last, so a paused game (no player tick) changes nothing.
    private static int lastTick = -1;

    private GlideMotion() {
    }

    public static void init() {
        ClientTickEvent.CLIENT_POST.register(minecraft -> apply(minecraft.player));
    }

    /**
     * The horizontal factor that undoes vanilla's drag down to {@link #RETAIN}.
     */
    public static double correction() {
        return RETAIN / VANILLA_DRAG;
    }

    /**
     * The horizontal speed after one gliding tick: vanilla's result eased back toward the carried
     * speed, never above it, and never below what vanilla gave.
     */
    public static double easedSpeed(double vanillaSpeed, double carriedSpeed) {
        return Math.max(vanillaSpeed, Math.min(vanillaSpeed * correction(), carriedSpeed));
    }

    private static void apply(LocalPlayer player) {
        boolean gliding = player != null && !player.onGround() && !player.isInWater() && !player.isFallFlying()
                && !player.getAbilities().flying && GlideEffect.isGliding(player);
        if (!gliding) {
            carried = -1.0;
            lastTick = -1;
            return;
        }
        if (player.tickCount == lastTick) {
            return;
        }
        lastTick = player.tickCount;
        Vec3 motion = player.getDeltaMovement();
        double speed = motion.horizontalDistance();
        if (carried < 0.0) {
            // The first gliding tick: what the player brings into the glide is what it carries.
            carried = speed / VANILLA_DRAG;
        }
        carried *= RETAIN;
        double eased = easedSpeed(speed, carried);
        if (speed > 1.0E-6 && eased > speed) {
            double factor = eased / speed;
            player.setDeltaMovement(motion.x * factor, motion.y, motion.z * factor);
        }
    }
}
