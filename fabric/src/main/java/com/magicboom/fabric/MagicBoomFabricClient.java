package com.magicboom.fabric;

import com.magicboom.MagicBoomClient;
import net.fabricmc.api.ClientModInitializer;

/**
 * Fabric client entry point. It only wires the loader to the shared client code.
 */
public final class MagicBoomFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MagicBoomClient.init();
    }
}
