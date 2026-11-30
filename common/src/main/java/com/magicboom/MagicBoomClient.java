package com.magicboom;

import com.magicboom.client.ClientNetwork;
import com.magicboom.client.ClientParticles;

/**
 * Client-only entry point. Each loader calls it once on the physical client, after
 * {@link MagicBoom#init()}; nothing here may run on a dedicated server.
 */
public final class MagicBoomClient {
    private MagicBoomClient() {
    }

    public static void init() {
        ClientNetwork.init();
        ClientParticles.init();
    }
}
