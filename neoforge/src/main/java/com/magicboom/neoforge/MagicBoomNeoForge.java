package com.magicboom.neoforge;

import com.magicboom.MagicBoom;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * NeoForge entry point. It only wires the loader to the shared code.
 */
@Mod(MagicBoom.MOD_ID)
public final class MagicBoomNeoForge {
    public MagicBoomNeoForge(IEventBus modEventBus) {
        MagicBoom.init();
    }
}
