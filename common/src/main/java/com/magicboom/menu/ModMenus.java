package com.magicboom.menu;

import com.magicboom.MagicBoom;
import dev.architectury.registry.menu.MenuRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;

/**
 * Menu types for the wand tables ({@code docs/systems.md} sections 1-2).
 */
public final class ModMenus {
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.MENU);

    public static final RegistrySupplier<MenuType<WandCraftingMenu>> WAND_CRAFTING =
            MENUS.register("wand_crafting_table", () -> MenuRegistry.of(WandCraftingMenu::new));
    public static final RegistrySupplier<MenuType<WandRepairMenu>> WAND_REPAIR =
            MENUS.register("wand_repair_table", () -> MenuRegistry.of(WandRepairMenu::new));

    private ModMenus() {
    }

    public static final RegistrySupplier<MenuType<AccessoryMenu>> ACCESSORIES =
            MENUS.register("accessories", () -> MenuRegistry.of(AccessoryMenu::new));

    public static void init() {
        MENUS.register();
    }
}
