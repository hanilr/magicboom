package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * {@code magicboom:glide} ({@code glide}, Pervenire): the caster glides until they touch the
 * ground (owner decision, 2026-11-30). While gliding they fall slowly (vanilla slow falling) and
 * keep most of their horizontal speed instead of losing it to air drag, so a throw from a launch
 * pad carries them far.
 *
 * <p>The glide is the {@link #GLIDING} mob effect, with no end time, next to an endless slow
 * falling; both are synced to the client like any effect, which is where the drag is eased
 * ({@code client/GlideMotion}), since players move on their own client. The server ends the glide
 * on landing (after a short grace, so a glide cast on the ground lasts through a jump or a launch),
 * in water, when the player starts to fly, or when they ride something.
 */
public final class GlideEffect implements SpellEffect {
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.MOB_EFFECT);

    /** The glide marker effect; it does nothing by itself. */
    public static final RegistrySupplier<MobEffect> GLIDING = EFFECTS.register("gliding",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xC9E8F5) {
            });

    /** Ticks after casting during which standing on the ground does not end the glide. */
    public static final int GROUND_GRACE_TICKS = 10;

    // Player id to the server tick count at which the grace ends. Server thread only.
    private static final Map<UUID, Integer> GRACE_ENDS = new HashMap<>();
    // A slow falling potion the glide covered, given back on landing with the time it had left.
    private static final Map<UUID, MobEffectInstance> COVERED = new HashMap<>();

    public static void init() {
        EFFECTS.register();
        TickEvent.SERVER_POST.register(GlideEffect::checkGliders);
        LifecycleEvent.SERVER_STOPPED.register(server -> GRACE_ENDS.clear());
    }

    public static Holder<MobEffect> gliding() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(GLIDING.get());
    }

    public static boolean isGliding(Player player) {
        return player.hasEffect(gliding());
    }

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        if (caster.isPassenger() || caster.getAbilities().flying || caster.isFallFlying()) {
            return false;
        }
        start(caster);
        return true;
    }

    /**
     * Starts (or restarts) a glide.
     */
    public static void start(ServerPlayer player) {
        MobEffectInstance had = player.getEffect(MobEffects.SLOW_FALLING);
        if (had != null && !had.isInfiniteDuration()) {
            COVERED.put(player.getUUID(), new MobEffectInstance(had));
        }
        player.addEffect(new MobEffectInstance(gliding(), MobEffectInstance.INFINITE_DURATION, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
        player.resetFallDistance();
        GRACE_ENDS.put(player.getUUID(), player.server.getTickCount() + GROUND_GRACE_TICKS);
    }

    /**
     * Ends a glide: the marker and the endless slow falling go; a slow falling potion with an end
     * time is the player's own and stays.
     */
    public static void stop(ServerPlayer player) {
        player.removeEffect(gliding());
        MobEffectInstance slowFalling = player.getEffect(MobEffects.SLOW_FALLING);
        if (slowFalling != null && slowFalling.isInfiniteDuration()) {
            player.removeEffect(MobEffects.SLOW_FALLING);
        }
        MobEffectInstance covered = COVERED.remove(player.getUUID());
        if (covered != null) {
            player.addEffect(covered);
        }
        GRACE_ENDS.remove(player.getUUID());
    }

    /**
     * Whether a glide ends this tick: on the ground once the grace is over, in water, when flying
     * (elytra or creative), or when riding.
     */
    public static boolean shouldEnd(boolean onGround, boolean inGrace, boolean inWater, boolean flying, boolean riding) {
        return (onGround && !inGrace) || inWater || flying || riding;
    }

    private static void checkGliders(MinecraftServer server) {
        int now = server.getTickCount();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!isGliding(player)) {
                GRACE_ENDS.remove(player.getUUID());
                continue;
            }
            // A glider who relogged has no grace entry; the glide simply goes on until landing.
            boolean inGrace = now < GRACE_ENDS.getOrDefault(player.getUUID(), 0);
            if (shouldEnd(player.onGround(), inGrace, player.isInWater(), player.isFallFlying() || player.getAbilities().flying,
                    player.isPassenger())) {
                stop(player);
            }
        }
    }
}
