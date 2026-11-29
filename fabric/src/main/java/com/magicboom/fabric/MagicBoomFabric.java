package com.magicboom.fabric;

import com.magicboom.MagicBoom;
import net.fabricmc.api.ModInitializer;

/**
 * Fabric entry point. It only wires the loader to the shared code.
 */
public final class MagicBoomFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        MagicBoom.init();
    }
}
