package com.magicboom.item;

import com.magicboom.MagicBoom;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The Magic Boom page of the creative menu (owner decision, 2026-12-06): every item and block item the
 * mod adds, the wands last because there are so many. The items still sit in the vanilla tabs too.
 */
public final class ModCreativeTab {
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.CREATIVE_MODE_TAB);

    static {
        TABS.register("main", () -> CreativeTabRegistry.create(builder -> builder
                .title(Component.translatable("itemGroup.magicboom.main"))
                .icon(() -> new ItemStack(ModItems.WANDS.get(0).get()))
                .displayItems((parameters, output) -> {
                    java.util.List<Item> wands = new java.util.ArrayList<>();
                    for (Item item : BuiltInRegistries.ITEM) {
                        if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(MagicBoom.MOD_ID)) {
                            continue;
                        }
                        if (item instanceof com.magicboom.wand.WandItem && !(item instanceof com.magicboom.wand.ForbiddenWandItem)) {
                            wands.add(item);
                        } else {
                            output.accept(item);
                        }
                    }
                    wands.forEach(output::accept);
                })));
    }

    private ModCreativeTab() {
    }

    public static void init() {
        TABS.register();
    }
}
