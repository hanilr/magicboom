package com.magicboom.item;

import com.magicboom.MagicBoom;
import com.magicboom.block.ModBlocks;
import com.magicboom.wand.WandColor;
import com.magicboom.wand.WandItem;
import com.magicboom.wand.WandSize;
import com.magicboom.wand.WandTexture;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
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

    public static final RegistrySupplier<Item> WAND_CRAFTING_TABLE = ITEMS.register("wand_crafting_table",
            () -> new BlockItem(ModBlocks.WAND_CRAFTING_TABLE.get(), new Item.Properties()));
    public static final RegistrySupplier<Item> WAND_REPAIR_TABLE = ITEMS.register("wand_repair_table",
            () -> new BlockItem(ModBlocks.WAND_REPAIR_TABLE.get(), new Item.Properties()));

    /**
     * All 112 wands, one per size, texture, and color ({@code docs/registry.md}).
     */
    public static final List<RegistrySupplier<Item>> WANDS = wands();

    /** The forbidden wand and the forbidden tome (M8, builder calls): both made with an echo shard and a wither rose. */
    public static final RegistrySupplier<Item> FORBIDDEN_WAND = ITEMS.register("forbidden_wand",
            () -> new com.magicboom.wand.ForbiddenWandItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistrySupplier<Item> FORBIDDEN_SPELL_BOOK = spellBook("forbidden_spell_book");
    /** What the creatures of the Regnum's ground sometimes drop; the wizards of its villages trade for it. */
    public static final RegistrySupplier<Item> POTIO_MINOR = potion("potio_minor", ManaPotionItem.Kind.MINOR);
    public static final RegistrySupplier<Item> POTIO_MAIOR = potion("potio_maior", ManaPotionItem.Kind.MAIOR);
    public static final RegistrySupplier<Item> ELIXIR = potion("elixir", ManaPotionItem.Kind.ELIXIR);
    public static final RegistrySupplier<Item> POTIO_GROWTH = potion("potio_growth", ManaPotionItem.Kind.GROWTH);
    public static final RegistrySupplier<Item> NETHER_STAR_FRAGMENT =
            ITEMS.register("nether_star_fragment", () -> new Item(new Item.Properties()));

    /** Only the icon of the advancements (one custom model data each); in no creative tab. */
    public static final RegistrySupplier<Item> ADVANCEMENT_ICON =
            ITEMS.register("advancement_icon", () -> new Item(new Item.Properties()));

    private static RegistrySupplier<Item> potion(String name, ManaPotionItem.Kind kind) {
        return ITEMS.register(name, () -> new ManaPotionItem(new Item.Properties().stacksTo(16), kind));
    }

    public static final RegistrySupplier<Item> GUIDE_BOOK =
            ITEMS.register("guide_book", () -> new GuideBookItem(new Item.Properties().stacksTo(1)));

    /** The six school crystals, in the order of the schools. */
    public static final List<RegistrySupplier<Item>> CRYSTALS = java.util.Arrays.stream(com.magicboom.spell.SpellSchool.values())
            .map(school -> ITEMS.register(school.getSerializedName() + "_crystal", () -> new Item(new Item.Properties())))
            .toList();

    public static java.util.Optional<com.magicboom.spell.SpellSchool> crystalSchool(Item item) {
        for (int i = 0; i < CRYSTALS.size(); i++) {
            if (CRYSTALS.get(i).get() == item) {
                return java.util.Optional.of(com.magicboom.spell.SpellSchool.values()[i]);
            }
        }
        return java.util.Optional.empty();
    }

    public static final RegistrySupplier<Item> RUNE_TABLE =
            ITEMS.register("rune_table", () -> new BlockItem(ModBlocks.RUNE_TABLE.get(), new Item.Properties()));
    /** The runes, in the order of {@link com.magicboom.rune.Rune}. */
    public static final List<RegistrySupplier<Item>> RUNES = java.util.Arrays.stream(com.magicboom.rune.Rune.values())
            .map(rune -> ITEMS.register("rune_" + rune.getSerializedName(), () -> new Item(new Item.Properties())))
            .toList();

    public static final RegistrySupplier<Item> RITUAL_STONE =
            ITEMS.register("ritual_stone", () -> new BlockItem(ModBlocks.RITUAL_STONE.get(), new Item.Properties()));
    public static final RegistrySupplier<Item> CHIMERA_EGG = ITEMS.register("chimera_egg", () -> new BlockItem(
            ModBlocks.CHIMERA_EGG.get(), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    public static final RegistrySupplier<Item> SPELL_PYLON =
            ITEMS.register("spell_pylon", () -> new BlockItem(ModBlocks.SPELL_PYLON.get(), new Item.Properties()));
    public static final RegistrySupplier<Item> HELPER_CHARM =
            ITEMS.register("helper_charm", () -> new HelperCharmItem(new Item.Properties().stacksTo(16)));

    public static final RegistrySupplier<Item> DREAD_ESSENCE = ITEMS.register("dread_essence", () -> new Item(new Item.Properties()));

    private ModItems() {
    }

    // Wands do not stack and have no vanilla durability; theirs lives in the wand component.
    private static List<RegistrySupplier<Item>> wands() {
        List<RegistrySupplier<Item>> wands = new ArrayList<>();
        for (WandSize size : WandSize.values()) {
            for (WandTexture texture : WandTexture.values()) {
                for (WandColor color : WandColor.values()) {
                    wands.add(ITEMS.register(WandItem.path(size, texture, color),
                            () -> new WandItem(new Item.Properties().stacksTo(1), size, texture, color)));
                }
            }
        }
        return List.copyOf(wands);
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
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, FORBIDDEN_SPELL_BOOK);
        CreativeTabRegistry.append(CreativeModeTabs.COMBAT, FORBIDDEN_WAND);
        CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, DREAD_ESSENCE);
        CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, NETHER_STAR_FRAGMENT);
        for (RegistrySupplier<Item> potion : java.util.List.of(POTIO_MINOR, POTIO_MAIOR, ELIXIR, POTIO_GROWTH)) {
            CreativeTabRegistry.append(CreativeModeTabs.FOOD_AND_DRINKS, potion);
        }
        // Wands are weapons first, so they sit in the Combat tab.
        WANDS.forEach(wand -> CreativeTabRegistry.append(CreativeModeTabs.COMBAT, wand));
        CreativeTabRegistry.append(CreativeModeTabs.FUNCTIONAL_BLOCKS, WAND_CRAFTING_TABLE);
        CreativeTabRegistry.append(CreativeModeTabs.FUNCTIONAL_BLOCKS, WAND_REPAIR_TABLE);
    }
}
