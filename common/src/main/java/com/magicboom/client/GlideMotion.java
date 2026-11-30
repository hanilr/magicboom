package com.magicboom.client;

import com.magicboom.spell.effect.GlideEffect;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The client half of {@code Pervenire} ({@link GlideEffect}): while the local player glides in the
 * air, the vanilla air drag on their horizontal speed (×0.91 per tick) is eased to ×{@link #RETAIN},
 * so they carry their speed a long way. The player moves on their own client, so this is where it
 * has to happen.
 */
public final class GlideMotion {
    /** How much horizontal speed a glider keeps per tick, instead of vanilla's 0.91. */
    public static final double RETAIN = 0.99;
    private static final double VANILLA_DRAG = 0.91;

    private GlideMotion() {
    }

    public static void init() {
        ClientTickEvent.CLIENT_POST.register(minecraft -> apply(minecraft.player));
    }

    /**
     * The horizontal factor to apply after vanilla's drag, so the total per tick is {@link #RETAIN}.
     */
    public static double correction() {
        return RETAIN / VANILLA_DRAG;
    }

    private static void apply(LocalPlayer player) {
        if (player == null || player.onGround() || player.isInWater() || player.isFallFlying() || player.getAbilities().flying
                || !GlideEffect.isGliding(player)) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        double factor = correction();
        player.setDeltaMovement(motion.x * factor, motion.y, motion.z * factor);
    }
}
