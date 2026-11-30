package com.magicboom.network;

import com.magicboom.spell.SpellCaster;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.server.level.ServerPlayer;

/**
 * Registers the Magic Boom payloads on the common side. The client registers its receivers in
 * {@code client/ClientNetwork}, so this class never loads client-only code.
 */
public final class MagicBoomNetwork {
    private MagicBoomNetwork() {
    }

    public static void init() {
        // The only thing a client can ask for is a verbal cast; the server checks everything else.
        NetworkManager.registerReceiver(NetworkManager.c2s(), CastSpellPayload.TYPE, CastSpellPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        SpellCaster.castVerbal(player, payload.text());
                    }
                }));

        // A dedicated server has no client receivers, so the server-to-client types are declared
        // here; on a client they are declared by the receivers in ClientNetwork.
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(SpellFeedbackPayload.TYPE, SpellFeedbackPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(ManaSyncPayload.TYPE, ManaSyncPayload.STREAM_CODEC);
        }
    }
}
