package com.magicboom.neoforge;

import com.magicboom.MagicBoom;
import com.magicboom.MagicBoomClient;
import com.magicboom.world.BlockPermissions;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * NeoForge entry point. It only wires the loader to the shared code.
 */
@Mod(MagicBoom.MOD_ID)
public final class MagicBoomNeoForge {
    public MagicBoomNeoForge(IEventBus modEventBus, net.neoforged.fml.ModContainer container) {
        MagicBoom.init();
        // Spells that touch blocks ask NeoForge's block events, where claim mods listen.
        BlockPermissions.install(new NeoForgeBlockPermissions());
        if (net.neoforged.fml.ModList.get().isLoaded("curios")) {
            CuriosSlots.install();
        }
        // Client-only setup must never load on a dedicated server.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MagicBoomClient.init();
            MagicBoomNeoForgeClient.init(modEventBus);
            MagicBoomNeoForgeConfigScreen.register(container);
        }
    }
}
