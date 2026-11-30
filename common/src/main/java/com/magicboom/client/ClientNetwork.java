package com.magicboom.client;

import com.magicboom.network.ManaSyncPayload;
import com.magicboom.network.SpellFeedbackPayload;
import dev.architectury.networking.NetworkManager;

/**
 * Client receivers for the server-to-client payloads.
 */
public final class ClientNetwork {
    private ClientNetwork() {
    }

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.s2c(), ManaSyncPayload.TYPE, ManaSyncPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> ClientManaState.update(payload.current(), payload.max())));
        NetworkManager.registerReceiver(NetworkManager.s2c(), SpellFeedbackPayload.TYPE, SpellFeedbackPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> CastFeedback.show(payload)));
    }
}
