package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * {@code magicboom:ward}: gives the caster {@code absorb} points of absorption for
 * {@code duration_ticks}.
 *
 * <p>Vanilla caps absorption at the {@code max_absorption} attribute, so the ward raises that cap
 * with a transient modifier (never saved) and removes it when the ward ends; vanilla then trims any
 * absorption left above the cap. Casting again refreshes the ward instead of stacking it.
 */
public final class WardEffect implements SpellEffect {
    private static final ResourceLocation MODIFIER_ID = MagicBoom.id("ward");

    // Player id to the overworld game time at which the ward ends. Server thread only.
    private static final Map<UUID, Long> WARD_ENDS = new HashMap<>();
    // Per player: what is left of the ward's own share, and the absorption last seen.
    private static final Map<UUID, float[]> SHARES = new HashMap<>();

    /**
     * Registers the tick that ends wards. Called once from mod initialization.
     */
    public static void init() {
        TickEvent.SERVER_POST.register(WardEffect::endExpiredWards);
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            WARD_ENDS.clear();
            SHARES.clear();
        });
    }

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        AttributeInstance cap = caster.getAttribute(Attributes.MAX_ABSORPTION);
        if (cap == null) {
            return false;
        }
        double absorb = context.scaled(context.spell().absorb());

        // A running ward is taken off first, so a recast replaces it instead of adding to it.
        removeWard(caster, cap);
        cap.addTransientModifier(new AttributeModifier(MODIFIER_ID, absorb, AttributeModifier.Operation.ADD_VALUE));
        caster.setAbsorptionAmount((float) (caster.getAbsorptionAmount() + absorb));
        SHARES.put(caster.getUUID(), new float[] {(float) absorb, caster.getAbsorptionAmount()});

        long now = caster.server.overworld().getGameTime();
        WARD_ENDS.put(caster.getUUID(), now + context.spell().durationTicks());
        return true;
    }

    /** Damage eats the ward first, so absorption from elsewhere (a golden apple) is left alone. */
    private static void wear(ServerPlayer player) {
        float[] share = SHARES.get(player.getUUID());
        if (share != null) {
            float now = player.getAbsorptionAmount();
            share[0] = Math.max(0.0F, share[0] - Math.max(0.0F, share[1] - now));
            share[1] = now;
        }
    }

    private static void endExpiredWards(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        Iterator<Map.Entry<UUID, Long>> entries = WARD_ENDS.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<UUID, Long> entry = entries.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player != null) {
                wear(player);
            }
            if (player == null) {
                // The modifier was transient, so a player who left has nothing to clean up.
                entries.remove();
            } else if (entry.getValue() <= now) {
                AttributeInstance cap = player.getAttribute(Attributes.MAX_ABSORPTION);
                if (cap != null) {
                    removeWard(player, cap);
                }
                entries.remove();
            }
        }
    }

    /**
     * Takes the ward's share of absorption and its cap raise off the player, if a ward is running.
     */
    private static void removeWard(ServerPlayer player, AttributeInstance cap) {
        AttributeModifier ward = cap.getModifier(MODIFIER_ID);
        if (ward == null) {
            return;
        }
        wear(player);
        float[] share = SHARES.remove(player.getUUID());
        double mine = share == null ? ward.amount() : share[0];
        float remaining = (float) Math.max(0.0, player.getAbsorptionAmount() - mine);
        cap.removeModifier(MODIFIER_ID);
        player.setAbsorptionAmount(Math.min(remaining, (float) cap.getValue()));
    }
}
