package com.magicboom.item;

import com.magicboom.MagicBoom;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * Magic Boom items ({@code docs/registry.md} section 1).
 */
public final class ModItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.ITEM);

    public static final RegistrySupplier<Item> COAL_SPELL_BOOK = spellBook("coal_spell_book");
    public static final RegistrySupplier<Item> IRON_SPELL_BOOK = spellBook("iron_spell_book");
    public static final RegistrySupplier<Item> GOLD_SPELL_BOOK = spellBook("gold_spell_book");
    public static final RegistrySupplier<Item> DIAMOND_SPELL_BOOK = spellBook("diamond_spell_book");
    public static final RegistrySupplier<Item> NETHERITE_SPELL_BOOK = spellBook("netherite_spell_book");

    /**
     * The five spell books from coal to netherite.
     */
    public static final List<RegistrySupplier<Item>> SPELL_BOOKS =
            List.of(COAL_SPELL_BOOK, IRON_SPELL_BOOK, GOLD_SPELL_BOOK, DIAMOND_SPELL_BOOK, NETHERITE_SPELL_BOOK);

    private ModItems() {
    }

    // Books have no durability and do not stack (docs/design.md section 3). The item id is also
    // the id of the book JSON that holds its contents.
    private static RegistrySupplier<Item> spellBook(String name) {
        return ITEMS.register(name, () -> new SpellBookItem(new Item.Properties().stacksTo(1), MagicBoom.id(name)));
    }

    public static void init() {
        ITEMS.register();
        // Listed in the vanilla Tools & Utilities tab, next to the other utility items.
        SPELL_BOOKS.forEach(book -> CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, book));
    }
}
