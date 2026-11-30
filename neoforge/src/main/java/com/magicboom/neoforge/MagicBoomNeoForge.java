package com.magicboom.neoforge;

import com.magicboom.MagicBoom;
import com.magicboom.MagicBoomClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * NeoForge entry point. It only wires the loader to the shared code.
 */
@Mod(MagicBoom.MOD_ID)
public final class MagicBoomNeoForge {
    public MagicBoomNeoForge(IEventBus modEventBus) {
        MagicBoom.init();
        // Client-only setup must never load on a dedicated server.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MagicBoomClient.init();
        }
    }
}
