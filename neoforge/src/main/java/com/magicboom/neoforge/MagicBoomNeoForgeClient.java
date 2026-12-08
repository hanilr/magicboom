package com.magicboom.neoforge;

import com.magicboom.client.WandCraftingScreen;
import com.magicboom.client.WandRepairScreen;
import com.magicboom.menu.ModMenus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * NeoForge client wiring that must wait for NeoForge's own events. The menu types are not
 * registered yet when the mod is constructed, so their screens are tied up when NeoForge asks for
 * them. Keep this list in step with {@code MagicBoomClient.registerMenuScreens()}, which Fabric uses.
 */
final class MagicBoomNeoForgeClient {
    private MagicBoomNeoForgeClient() {
    }

    static void init(IEventBus modEventBus) {
        modEventBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModMenus.WAND_CRAFTING.get(), WandCraftingScreen::new);
            event.register(ModMenus.WAND_REPAIR.get(), WandRepairScreen::new);
            event.register(ModMenus.ACCESSORIES.get(), com.magicboom.client.AccessoryScreen::new);
        });
    }
}
