package com.magicboom.item;

import com.magicboom.MagicBoom;
import com.magicboom.block.ModBlocks;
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
            () -> new ArmorMaterial(defense(0), 15, SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.LEATHER), List.of(new ArmorMaterial.Layer(MagicBoom.id("uniform_arcanum"), "", true)),
                    0.0F, 0.00F));

    public static final RegistrySupplier<ArmorMaterial> IGNIS_UNIFORM = MATERIALS.register("uniform_ignis",
            () -> new ArmorMaterial(defense(4), 23, SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.LEATHER), List.of(new ArmorMaterial.Layer(MagicBoom.id("uniform_ignis"), "", true)),
                    1.0F, 0.00F));

    public static final RegistrySupplier<ArmorMaterial> TERRA_UNIFORM = MATERIALS.register("uniform_terra",
            () -> new ArmorMaterial(defense(1), 17, SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.LEATHER), List.of(new ArmorMaterial.Layer(MagicBoom.id("uniform_terra"), "", true)),
                    0.0F, 0.00F));

    public static final RegistrySupplier<ArmorMaterial> AER_UNIFORM = MATERIALS.register("uniform_aer",
            () -> new ArmorMaterial(defense(2), 19, SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.LEATHER), List.of(new ArmorMaterial.Layer(MagicBoom.id("uniform_aer"), "", true)),
                    0.0F, 0.00F));
    public static final RegistrySupplier<ArmorMaterial> LUMEN_UNIFORM = MATERIALS.register("uniform_lumen",
            () -> new ArmorMaterial(defense(3), 21, SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.LEATHER), List.of(new ArmorMaterial.Layer(MagicBoom.id("uniform_lumen"), "", true)),
                    0.5F, 0.00F));
    public static final RegistrySupplier<ArmorMaterial> UMBRA_UNIFORM = MATERIALS.register("uniform_umbra",
            () -> new ArmorMaterial(defense(5), 25, SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.LEATHER), List.of(new ArmorMaterial.Layer(MagicBoom.id("uniform_umbra"), "", true)),
                    2.0F, 0.10F));
    /** The Umbra school material, dropped by its creatures. */
    public static final RegistrySupplier<Item> UMBRAL_ASH = ITEMS.register("umbral_ash", () -> new Item(new Item.Properties()));
    /** The Umbra artifact, Tenebris's first-kill reward: forbidden spells cost 1 less mana (see {@link SchoolArtifacts}). */
    public static final RegistrySupplier<Item> ARTIFACT_UMBRA = ITEMS.register("artifact_umbra",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** The Umbra school key, the Trial of Mastery's reward: opens the tower's vault. */
    public static final RegistrySupplier<Item> SCHOOL_KEY_UMBRA = ITEMS.register("school_key_umbra",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistrySupplier<Item> UMBRA_HOOD = uniform("uniform_umbra_hood", ArmorItem.Type.HELMET, UMBRA_UNIFORM);
    public static final RegistrySupplier<Item> UMBRA_ROBE = uniform("uniform_umbra_robe", ArmorItem.Type.CHESTPLATE, UMBRA_UNIFORM);
    public static final RegistrySupplier<Item> UMBRA_LEGGINGS = uniform("uniform_umbra_leggings", ArmorItem.Type.LEGGINGS, UMBRA_UNIFORM);
    public static final RegistrySupplier<Item> UMBRA_BOOTS = uniform("uniform_umbra_boots", ArmorItem.Type.BOOTS, UMBRA_UNIFORM);
    public static final RegistrySupplier<Item> SHADE_SPAWN_EGG = ITEMS.register("shade_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.SHADE,
                    0x1B1B26, 0x6A4C93, new Item.Properties()));
    public static final RegistrySupplier<Item> MARAUDER_SPAWN_EGG = ITEMS.register("marauder_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.MARAUDER,
                    0x3A2A26, 0xB03A2A, new Item.Properties()));
    public static final RegistrySupplier<Item> MOONCALF_SPAWN_EGG = ITEMS.register("mooncalf_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.MOONCALF,
                    0x2C3464, 0xD2DCFF, new Item.Properties()));
    public static final RegistrySupplier<Item> EMBER_BOAR_SPAWN_EGG = ITEMS.register("ember_boar_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.EMBER_BOAR,
                    0x342220, 0xE8601C, new Item.Properties()));
    public static final RegistrySupplier<Item> GLIMMERFOWL_SPAWN_EGG = ITEMS.register("glimmerfowl_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.GLIMMERFOWL,
                    0x28A0A0, 0xF0BE3C, new Item.Properties()));
    public static final RegistrySupplier<Item> MAGIC_GOLEM_SPAWN_EGG = ITEMS.register("magic_golem_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.MAGIC_GOLEM,
                    0x180E28, 0xD678FF, new Item.Properties()));
    public static final RegistrySupplier<Item> HEXER_SPAWN_EGG = ITEMS.register("hexer_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.HEXER,
                    0x2E1E44, 0xC060E0, new Item.Properties()));
    public static final RegistrySupplier<Item> WARLORD_SPAWN_EGG = ITEMS.register("warlord_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.WARLORD,
                    0x2A1A1A, 0xFF7828, new Item.Properties()));
    public static final RegistrySupplier<Item> GRAVE_WISP_SPAWN_EGG = ITEMS.register("grave_wisp_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.GRAVE_WISP,
                    0x3A3A4A, 0x8FD3C8, new Item.Properties()));
    public static final RegistrySupplier<Item> HOLLOW_KNIGHT_SPAWN_EGG = ITEMS.register("hollow_knight_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.HOLLOW_KNIGHT,
                    0x101018, 0x7B3FA0, new Item.Properties()));
    /** The Lumen school material, dropped by its creatures. */
    public static final RegistrySupplier<Item> LIGHT_SHARD = ITEMS.register("light_shard", () -> new Item(new Item.Properties()));
    /** The Lumen artifact, Solara's first-kill reward: healing spells heal 20% more (see {@link SchoolArtifacts}). */
    public static final RegistrySupplier<Item> ARTIFACT_LUMEN = ITEMS.register("artifact_lumen",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** The Lumen school key, the Trial of Mastery's reward: opens the tower's vault. */
    public static final RegistrySupplier<Item> SCHOOL_KEY_LUMEN = ITEMS.register("school_key_lumen",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistrySupplier<Item> LUMEN_HOOD = uniform("uniform_lumen_hood", ArmorItem.Type.HELMET, LUMEN_UNIFORM);
    public static final RegistrySupplier<Item> LUMEN_ROBE = uniform("uniform_lumen_robe", ArmorItem.Type.CHESTPLATE, LUMEN_UNIFORM);
    public static final RegistrySupplier<Item> LUMEN_LEGGINGS = uniform("uniform_lumen_leggings", ArmorItem.Type.LEGGINGS, LUMEN_UNIFORM);
    public static final RegistrySupplier<Item> LUMEN_BOOTS = uniform("uniform_lumen_boots", ArmorItem.Type.BOOTS, LUMEN_UNIFORM);
    public static final RegistrySupplier<Item> RADIANT_MOTH_SPAWN_EGG = ITEMS.register("radiant_moth_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.RADIANT_MOTH,
                    0xFFF8E1, 0xFFD54F, new Item.Properties()));
    public static final RegistrySupplier<Item> DAWN_SENTINEL_SPAWN_EGG = ITEMS.register("dawn_sentinel_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.DAWN_SENTINEL,
                    0xF5F5F5, 0xE0B84A, new Item.Properties()));
    public static final RegistrySupplier<Item> LIGHT_WARDEN_SPAWN_EGG = ITEMS.register("light_warden_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.LIGHT_WARDEN,
                    0xFFFFFF, 0xFFC107, new Item.Properties()));
    /** The Aer school material, dropped by its creatures. */
    public static final RegistrySupplier<Item> STORM_FEATHER = ITEMS.register("storm_feather", () -> new Item(new Item.Properties()));
    /** The Aer artifact, Zephyros's first-kill reward: no fall damage while carried (see {@link SchoolArtifacts}). */
    public static final RegistrySupplier<Item> ARTIFACT_AER = ITEMS.register("artifact_aer",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** The Aer school key, the Trial of Mastery's reward: opens the tower's vault. */
    public static final RegistrySupplier<Item> SCHOOL_KEY_AER = ITEMS.register("school_key_aer",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistrySupplier<Item> AER_HOOD = uniform("uniform_aer_hood", ArmorItem.Type.HELMET, AER_UNIFORM);
    public static final RegistrySupplier<Item> AER_ROBE = uniform("uniform_aer_robe", ArmorItem.Type.CHESTPLATE, AER_UNIFORM);
    public static final RegistrySupplier<Item> AER_LEGGINGS = uniform("uniform_aer_leggings", ArmorItem.Type.LEGGINGS, AER_UNIFORM);
    public static final RegistrySupplier<Item> AER_BOOTS = uniform("uniform_aer_boots", ArmorItem.Type.BOOTS, AER_UNIFORM);
    public static final RegistrySupplier<Item> GALE_WISP_SPAWN_EGG = ITEMS.register("gale_wisp_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.GALE_WISP,
                    0xF2E26B, 0xFFFFFF, new Item.Properties()));
    public static final RegistrySupplier<Item> STORM_FALCON_SPAWN_EGG = ITEMS.register("storm_falcon_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.STORM_FALCON,
                    0xC9A227, 0x6B7B8C, new Item.Properties()));
    public static final RegistrySupplier<Item> TEMPEST_HERALD_SPAWN_EGG = ITEMS.register("tempest_herald_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.TEMPEST_HERALD,
                    0xE8D56B, 0x4A5F7A, new Item.Properties()));
    /** The Terra school material, dropped by its creatures. */
    public static final RegistrySupplier<Item> LIVING_ROOT = ITEMS.register("living_root", () -> new Item(new Item.Properties()));

    /** The Terra artifact, Terramach's first-kill reward: +2 armor on natural ground (see {@link SchoolArtifacts}). */
    public static final RegistrySupplier<Item> ARTIFACT_TERRA = ITEMS.register("artifact_terra",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** The Terra school key, the Trial of Mastery's reward: opens the tower's vault. */
    public static final RegistrySupplier<Item> SCHOOL_KEY_TERRA = ITEMS.register("school_key_terra",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));

    public static final RegistrySupplier<Item> TERRA_HOOD = uniform("uniform_terra_hood", ArmorItem.Type.HELMET, TERRA_UNIFORM);
    public static final RegistrySupplier<Item> TERRA_ROBE = uniform("uniform_terra_robe", ArmorItem.Type.CHESTPLATE, TERRA_UNIFORM);
    public static final RegistrySupplier<Item> TERRA_LEGGINGS = uniform("uniform_terra_leggings", ArmorItem.Type.LEGGINGS, TERRA_UNIFORM);
    public static final RegistrySupplier<Item> TERRA_BOOTS = uniform("uniform_terra_boots", ArmorItem.Type.BOOTS, TERRA_UNIFORM);

    public static final RegistrySupplier<Item> ROOT_CRAWLER_SPAWN_EGG = ITEMS.register("root_crawler_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.ROOT_CRAWLER,
                    0x2E7D32, 0x8D6E3F, new Item.Properties()));
    public static final RegistrySupplier<Item> THORN_BEAST_SPAWN_EGG = ITEMS.register("thorn_beast_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.THORN_BEAST,
                    0x1B5E20, 0xC5E1A5, new Item.Properties()));
    public static final RegistrySupplier<Item> STONE_SENTINEL_SPAWN_EGG = ITEMS.register("stone_sentinel_spawn_egg",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.STONE_SENTINEL,
                    0x6B6F63, 0x2E7D32, new Item.Properties()));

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

    /** The four Terra uniform pieces, hood to boots. */
    public static final List<RegistrySupplier<Item>> TERRA_UNIFORM_PIECES = List.of(TERRA_HOOD, TERRA_ROBE, TERRA_LEGGINGS, TERRA_BOOTS);

    /** The four Aer uniform pieces, hood to boots. */
    public static final List<RegistrySupplier<Item>> AER_UNIFORM_PIECES = List.of(AER_HOOD, AER_ROBE, AER_LEGGINGS, AER_BOOTS);

    /** The four Lumen uniform pieces, hood to boots. */
    public static final List<RegistrySupplier<Item>> LUMEN_UNIFORM_PIECES = List.of(LUMEN_HOOD, LUMEN_ROBE, LUMEN_LEGGINGS, LUMEN_BOOTS);

    /** The four Umbra uniform pieces, hood to boots. */
    public static final List<RegistrySupplier<Item>> UMBRA_UNIFORM_PIECES = List.of(UMBRA_HOOD, UMBRA_ROBE, UMBRA_LEGGINGS, UMBRA_BOOTS);

    /** The forbidden armor, the six uniforms made one: netherite's numbers (see {@link ForbiddenArmor}). */
    public static final RegistrySupplier<ArmorMaterial> FORBIDDEN_UNIFORM = MATERIALS.register("uniform_forbidden",
            () -> new ArmorMaterial(Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8, ArmorItem.Type.LEGGINGS, 6,
                    ArmorItem.Type.BOOTS, 3, ArmorItem.Type.BODY, 11), 20, SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.of(com.magicboom.item.ModItems.DREAD_ESSENCE.get()),
                    List.of(new ArmorMaterial.Layer(MagicBoom.id("uniform_forbidden"))), 3.0F, 0.1F));
    /** Hood to boots. */
    public static final List<RegistrySupplier<Item>> FORBIDDEN_PIECES = List.of(
            forbidden("uniform_forbidden_hood", ArmorItem.Type.HELMET), forbidden("uniform_forbidden_robe", ArmorItem.Type.CHESTPLATE),
            forbidden("uniform_forbidden_leggings", ArmorItem.Type.LEGGINGS), forbidden("uniform_forbidden_boots", ArmorItem.Type.BOOTS));

    private static RegistrySupplier<Item> forbidden(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new ArmorItem(FORBIDDEN_UNIFORM, type, new Item.Properties()
                .durability(type.getDurability(37)).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));
    }

    /** Arena and effect blocks as items, for builders ({@code /give}); on no creative tab. */
    static {
        for (var entry : Map.of("arena_altar", ModBlocks.ARENA_ALTAR, "arena_rift", ModBlocks.ARENA_RIFT, "arena_vent", ModBlocks.ARENA_VENT,
                "arena_quicksand", ModBlocks.ARENA_QUICKSAND, "arena_gust", ModBlocks.ARENA_GUST, "arena_flash", ModBlocks.ARENA_FLASH,
                "arena_shadow", ModBlocks.ARENA_SHADOW, "force_wall", ModBlocks.FORCE_WALL, "school_vault", ModBlocks.SCHOOL_VAULT).entrySet()) {
            ITEMS.register(entry.getKey(), () -> new net.minecraft.world.item.BlockItem(entry.getValue().get(), new Item.Properties()));
        }
    }

    private static final RegistrySupplier<Item> BANNER_ARCANUM = ITEMS.register("banner_arcanum",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.BANNER_ARCANUM.get(), new Item.Properties()));

    /** Placed like a spawn egg; punched while sneaking, it comes back. */
    private static final RegistrySupplier<Item> TRAINING_DUMMY = ITEMS.register("training_dummy",
            () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(com.magicboom.entity.ModEntities.TRAINING_DUMMY,
                    0xFFFFFF, 0xFFFFFF, new Item.Properties()));

    private static final List<RegistrySupplier<Item>> EXTRA_EGGS = List.of(
            egg("keeper", com.magicboom.entity.ModEntities.KEEPER, 0x1B1030, 0xB070E0),
            egg("island_guardian", com.magicboom.entity.ModEntities.ISLAND_GUARDIAN, 0x3A6A4A, 0xE0D080),
            egg("sentry", com.magicboom.entity.ModEntities.SENTRY, 0x5A3080, 0xD0A0FF),
            egg("polymorph_chicken", com.magicboom.entity.ModEntities.POLYMORPH_CHICKEN, 0xE8E8E8, 0x9040C0));

    private static RegistrySupplier<Item> egg(String name,
            RegistrySupplier<? extends net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> type, int back, int spots) {
        return ITEMS.register(name + "_spawn_egg", () -> new dev.architectury.core.item.ArchitecturySpawnEggItem(type, back, spots,
                new Item.Properties()));
    }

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

    // The schools' uniforms grow stronger in the order the masters hand them out (owner decision,
    // 2026-12-06): Arcanum is leather, Umbra is better than diamond. Index = place in the chain.
    private static final int[][] DEFENSE = {{1, 2, 3, 1, 3}, {1, 3, 4, 2, 4}, {2, 4, 5, 2, 5}, {2, 5, 6, 2, 6}, {3, 6, 7, 3, 7}, {3, 7, 9, 3, 9}};
    private static final int[] DURABILITY = {5, 9, 15, 22, 30, 38};

    private static Map<ArmorItem.Type, Integer> defense(int tier) {
        int[] d = DEFENSE[tier];
        Map<ArmorItem.Type, Integer> defense = new java.util.EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, d[0]);
        defense.put(ArmorItem.Type.LEGGINGS, d[1]);
        defense.put(ArmorItem.Type.CHESTPLATE, d[2]);
        defense.put(ArmorItem.Type.HELMET, d[3]);
        defense.put(ArmorItem.Type.BODY, d[4]);
        return defense;
    }

    private static int tier(String name) {
        for (String school : new String[] {"arcanum", "terra", "aer", "lumen", "ignis", "umbra"}) {
            if (name.contains("_" + school)) {
                return java.util.List.of("arcanum", "terra", "aer", "lumen", "ignis", "umbra").indexOf(school);
            }
        }
        return 0;
    }

    private static RegistrySupplier<Item> uniform(String name, ArmorItem.Type type, RegistrySupplier<ArmorMaterial> material) {
        return ITEMS.register(name, () -> new ArmorItem(material, type,
                new Item.Properties().durability(type.getDurability(DURABILITY[tier(name)]))));
    }

    public static void init() {
        MATERIALS.register();
        ITEMS.register();
        CreativeTabRegistry.append(CreativeModeTabs.FUNCTIONAL_BLOCKS, TRAINING_DUMMY);
        CreativeTabRegistry.append(CreativeModeTabs.FUNCTIONAL_BLOCKS, BANNER_ARCANUM);
        EXTRA_EGGS.forEach(egg -> CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, egg));
        FORBIDDEN_PIECES.forEach(piece -> CreativeTabRegistry.append(CreativeModeTabs.COMBAT, piece));
        CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, RUNE_FRAGMENT);
        CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, EMBER);
        CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, LIVING_ROOT);
        CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, STORM_FEATHER);
        CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, LIGHT_SHARD);
        CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, UMBRAL_ASH);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, ARTIFACT_UMBRA);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, SCHOOL_KEY_UMBRA);
        UMBRA_UNIFORM_PIECES.forEach(piece -> CreativeTabRegistry.append(CreativeModeTabs.COMBAT, piece));
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, SHADE_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, MOONCALF_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, EMBER_BOAR_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, GLIMMERFOWL_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, MAGIC_GOLEM_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, MARAUDER_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, HEXER_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, WARLORD_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, GRAVE_WISP_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, HOLLOW_KNIGHT_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, ARTIFACT_LUMEN);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, SCHOOL_KEY_LUMEN);
        LUMEN_UNIFORM_PIECES.forEach(piece -> CreativeTabRegistry.append(CreativeModeTabs.COMBAT, piece));
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, RADIANT_MOTH_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, DAWN_SENTINEL_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, LIGHT_WARDEN_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, ARTIFACT_AER);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, SCHOOL_KEY_AER);
        AER_UNIFORM_PIECES.forEach(piece -> CreativeTabRegistry.append(CreativeModeTabs.COMBAT, piece));
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, GALE_WISP_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, STORM_FALCON_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, TEMPEST_HERALD_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, ARTIFACT_TERRA);
        CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, SCHOOL_KEY_TERRA);
        TERRA_UNIFORM_PIECES.forEach(piece -> CreativeTabRegistry.append(CreativeModeTabs.COMBAT, piece));
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, ROOT_CRAWLER_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, THORN_BEAST_SPAWN_EGG);
        CreativeTabRegistry.append(CreativeModeTabs.SPAWN_EGGS, STONE_SENTINEL_SPAWN_EGG);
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
