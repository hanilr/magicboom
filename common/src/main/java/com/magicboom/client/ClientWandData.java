package com.magicboom.client;

import com.magicboom.network.WandDataSyncPayload;

import java.util.Map;
import java.util.Optional;

/**
 * The client's copy of the wand parts' spells, as last sent by the server. The wand tooltip and
 * the radial menu read it.
 */
public final class ClientWandData {
    private static Map<String, WandDataSyncPayload.Part> parts = Map.of();

    private ClientWandData() {
    }

    public static void update(WandDataSyncPayload payload) {
        parts = payload.parts();
    }

    public static Optional<WandDataSyncPayload.Part> part(String key) {
        return Optional.ofNullable(parts.get(key));
    }

    /**
     * Forgets everything when leaving a world or server.
     */
    public static void reset() {
        parts = Map.of();
    }
}
