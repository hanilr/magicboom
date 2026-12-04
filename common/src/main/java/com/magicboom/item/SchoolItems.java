package com.magicboom.item;

import com.magicboom.MagicBoom;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The items of the schools of magic ({@code docs/registry.md} section 1): school materials,
 * uniforms, artifacts, and keys. The Arcanum (M7b) and Ignis (M8) ones exist so far.
 *
 * <p>A uniform piece has the armor points and durability of the matching leather piece
 * ({@code docs/world.md} section 5.2); its bonuses are in {@link SchoolUniform}.
 */
public final class SchoolItems {
    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.ARMOR_MATERIAL);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.ITEM);

    // Leather's numbers: defense per piece, enchantability, and durability multiplier.
    private static final Map<ArmorItem.Type, Integer> LEATHER_DEFENSE = leatherDefense();
    private static final int LEATHER_ENCHANTABILITY = 15;
    private static final int LEATHER_DURABILITY = 5;

    public static final RegistrySupplier<ArmorMaterial> ARCANUM_UNIFORM = MATERIALS.register("uniform_arcanum",
            () -> new ArmorMaterial(LEATHER_DEFENSE, LEATHER_ENCHANTABILITY, SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.LEATHER), List.of(new ArmorMaterial.Layer(MagicBoom.id("uniform_arcanum"))),
                    0.0F, 0.0F));

    public static final RegistrySupplier<ArmorMaterial> IGNIS_UNIFORM = MATERIALS.register("uniform_ignis",
            () -> new ArmorMaterial(LEATHER_DEFENSE, LEATHER_ENCHANTABILITY, SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.LEATHER), List.of(new ArmorMaterial.Layer(MagicBoom.id("uniform_ignis"))),
                    0.0F, 0.0F));

    /** The Arcanum school material, dropped by its creatures. */
    public static final RegistrySupplier<Item> RUNE_FRAGMENT = ITEMS.register("rune_fragment", () -> new Item(new Item.Properties()));

    /** The Ignis school material, dropped by its creatures. */
    public static final RegistrySupplier<Item> EMBER = ITEMS.register("ember", () -> new Item(new Item.Properties()));

    /** The Arcanum artifact, Aetheron's first-kill reward: spell cooldowns −10% (see {@link SchoolArtifacts}). */
    public static final RegistrySupplier<Item> ARTIFACT_ARCANUM = ITEMS.register("artifact_arcanum",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** The Arcanum school key, the Trial of Mastery's reward: opens the tower's vault. */
    public static final RegistrySupplier<Item> SCHOOL_KEY_ARCANUM = ITEMS.register("school_key_arcanum",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));

    /** The Ignis artifact, Pyraxis' first-kill reward: spells burn their targets 2 s longer. */
    public static final RegistrySupplier<Item> ARTIFACT_IGNIS = ITEMS.register("artifact_ignis",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** The Ignis school key, the Trial of Mastery's reward: opens the tower's vault. */
    public static final RegistrySupplier<Item> SCHOOL_KEY_IGNIS = ITEMS.register("school_key_ignis",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));

    public static final RegistrySupplier<Item> ARCANUM_HOOD = uniform("uniform_arcanum_hood", ArmorItem.Type.HELMET, ARCANUM_UNIFORM);
    public static final RegistrySupplier<Item> ARCANUM_ROBE = uniform("uniform_arcanum_robe", ArmorItem.Type.CHESTPLATE, ARCANUM_UNIFORM);
    public static final RegistrySupplier<Item> ARCANUM_LEGGINGS = uniform("uniform_arcanum_leggings", ArmorItem.Type.LEGGINGS, ARCANUM_UNIFORM);
    public static final RegistrySupplier<Item> ARCANUM_BOOTS = uniform("uniform_arcanum_boots", ArmorItem.Type.BOOTS, ARCANUM_UNIFORM);

    public static final RegistrySupplier<Item> IGNIS_HOOD = uniform("uniform_ignis_hood", ArmorItem.Type.HELMET, IGNIS_UNIFORM);
    public static final RegistrySupplier<Item> IGNIS_ROBE = uniform("uniform_ignis_robe", ArmorItem.Type.CHESTPLATE, IGNIS_UNIFORM);
    public static final RegistrySupplier<Item> IGNIS_LEGGINGS = uniform("uniform_ignis_leggings", ArmorItem.Type.LEGGINGS, IGNIS_UNIFORM);
    public static final RegistrySupplier<Item> IGNIS_BOOTS = uniform("uniform_ignis_boots", ArmorItem.Type.BOOTS, IGNIS_UNIFORM);

    public static final RegistrySupplier<Item> QUEST_BOARD = ITEMS.register("quest_board",
            () -> new net.minecraft.world.item.BlockItem(com.magicboom.block.ModBlocks.QUEST_BOARD.get(), new Item.Properties()));

    public static final RegistrySupplier<Item> RUNE_CONSTRUCT_SPAWN_EGG = ITEMS.register("rune_construct_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.RUNE_CONSTRUCT,
                    0x3A3048, 0xC99CE8, new Item.Properties()));
    public static final RegistrySupplier<Item> MIRROR_WISP_SPAWN_EGG = ITEMS.register("mirror_wisp_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.MIRROR_WISP,
                    0xE8E0F4, 0x7B3FA0, new Item.Properties()));

    public static final RegistrySupplier<Item> THREAD_WEAVER_SPAWN_EGG = ITEMS.register("thread_weaver_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.THREAD_WEAVER,
                    0x4A2263, 0xE8E0F4, new Item.Properties()));

    public static final RegistrySupplier<Item> EMBER_IMP_SPAWN_EGG = ITEMS.register("ember_imp_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.EMBER_IMP,
                    0xB01E23, 0xF28C28, new Item.Properties()));
    public static final RegistrySupplier<Item> CINDER_HOUND_SPAWN_EGG = ITEMS.register("cinder_hound_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.CINDER_HOUND,
                    0x5E1416, 0xF28C28, new Item.Properties()));
    public static final RegistrySupplier<Item> FLAME_WARDEN_SPAWN_EGG = ITEMS.register("flame_warden_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.FLAME_WARDEN,
                    0xB01E23, 0xFFD86B, new Item.Properties()));

    public static final RegistrySupplier<Item> AETHERON_SPAWN_EGG = ITEMS.register("aetheron_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.AETHERON,
                    0xE8E0F4, 0x7B3FA0, new Item.Properties()));

    /** The four Arcanum uniform pieces, hood to boots. */
    public static final List<RegistrySupplier<Item>> ARCANUM_UNIFORM_PIECES = List.of(ARCANUM_HOOD, ARCANUM_ROBE, ARCANUM_LEGGINGS, ARCANUM_BOOTS);

    /** The four Ignis uniform pieces, hood to boots. */
    public static final List<RegistrySupplier<Item>> IGNIS_UNIFORM_PIECES = List.of(IGNIS_HOOD, IGNIS_ROBE, IGNIS_LEGGINGS, IGNIS_BOOTS);

    private SchoolItems() {
    }

    private static Map<ArmorItem.Type, Integer> leatherDefense() {
        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.HELMET, 1);
        defense.put(ArmorItem.Type.CHESTPLATE, 3);
        defense.put(ArmorItem.Type.LEGGINGS, 2);
        defense.put(ArmorItem.Type.BOOTS, 1);
        defense.put(ArmorItem.Type.BODY, 3);
        return defense;
    }

    private static RegistrySupplier<Item> uniform(String name, ArmorItem.Type type, RegistrySupplier<ArmorMaterial> material) {
        return ITEMS.register(name, () -> new ArmorItem(material, type,
                new Item.Properties().durability(type.getDurability(LEATHER_DURABILITY))));
    }

    public static void init() {
        MATERIALS.register();
        ITEMS.register();
        CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, RUNE_FRAGMENT);
        CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, EMBER);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, ARTIFACT_ARCANUM);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, ARTIFACT_IGNIS);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, SCHOOL_KEY_ARCANUM);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, SCHOOL_KEY_IGNIS);
        ARCANUM_UNIFORM_PIECES.forEach(piece -> CreativeTabRegistry.append(CreativeModeTabs.COMBAT, piece));
        IGNIS_UNIFORM_PIECES.forEach(piece -> CreativeTabRegistry.append(CreativeModeTabs.COMBAT, piece));
        CreativeTabRegistry.append(CreativeModeTabs.FUNCTIONAL_BLOCKS, QUEST_BOARD);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, RUNE_CONSTRUCT_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, MIRROR_WISP_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, THREAD_WEAVER_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, EMBER_IMP_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, CINDER_HOUND_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, FLAME_WARDEN_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, AETHERON_SPAWN_EGG);
    }
}
