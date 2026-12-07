package com.magicboom.neoforge;

import com.magicboom.client.ConfigScreen;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Puts the settings button into NeoForge's mod list. Client only. */
final class MagicBoomNeoForgeConfigScreen {
    private MagicBoomNeoForgeConfigScreen() {
    }

    static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new ConfigScreen(parent));
    }
}
