package com.magicboom;

import com.magicboom.client.ClientNetwork;

/**
 * Client-only entry point. Each loader calls it once on the physical client, after
 * {@link MagicBoom#init()}; nothing here may run on a dedicated server.
 */
public final class MagicBoomClient {
    private MagicBoomClient() {
    }

    public static void init() {
        ClientNetwork.init();
    }
}
