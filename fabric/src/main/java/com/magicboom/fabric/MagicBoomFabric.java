package com.magicboom.fabric;

import com.magicboom.MagicBoom;
import com.magicboom.world.BlockPermissions;
import net.fabricmc.api.ModInitializer;

/**
 * Fabric entry point. It only wires the loader to the shared code.
 */
public final class MagicBoomFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        MagicBoom.init();
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("trinkets")) {
            TrinketSlots.install();
        }
        // Spells that touch blocks ask Fabric's block events, where claim mods listen.
        BlockPermissions.install(new FabricBlockPermissions());
    }
}
