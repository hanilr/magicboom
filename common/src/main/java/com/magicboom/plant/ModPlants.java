package com.magicboom.plant;

import com.magicboom.MagicBoom;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.fuel.FuelRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * The blocks and items of the eight wand plants ({@link WandPlant}). Trees and bushes get a log,
 * planks, leaves, and a sapling; Echinacea is a flower with planks made from its branches. Every
 * plant drops a branch, the wand crafting table's input. Recipes, loot, tags, models, and the
 * features the saplings grow are data, written by {@code tools/plant_assets.py}.
 */
public final class ModPlants {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.ITEM);

    public static final Map<WandPlant, RegistrySupplier<Block>> LOGS = new EnumMap<>(WandPlant.class);
    public static final Map<WandPlant, RegistrySupplier<Block>> PLANKS = new EnumMap<>(WandPlant.class);
    public static final Map<WandPlant, RegistrySupplier<Block>> LEAVES = new EnumMap<>(WandPlant.class);
    public static final Map<WandPlant, RegistrySupplier<Block>> SAPLINGS = new EnumMap<>(WandPlant.class);
    public static final Map<WandPlant, RegistrySupplier<Item>> BRANCHES = new EnumMap<>(WandPlant.class);
    /** Every block item, in creative-tab order. */
    private static final Map<String, RegistrySupplier<Item>> BLOCK_ITEMS = new java.util.LinkedHashMap<>();

    public static final RegistrySupplier<Block> ECHINACEA;

    static {
        RegistrySupplier<Block> echinacea = null;
        for (WandPlant plant : WandPlant.values()) {
            String id = plant.id();
            if (plant.hasWood()) {
                LOGS.put(plant, block(id + "_log", () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG))));
                LEAVES.put(plant, block(id + "_leaves", () -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES))));
                TreeGrower grower = new TreeGrower(MagicBoom.MOD_ID + ":" + id, Optional.empty(), Optional.of(tree(plant)), Optional.empty());
                SAPLINGS.put(plant, block(id + "_sapling",
                        () -> new RegnumSaplingBlock(grower, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING))));
            } else {
                echinacea = block(id, () -> new EchinaceaBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CORNFLOWER)));
            }
            PLANKS.put(plant, block(id + "_planks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS))));
            BRANCHES.put(plant, ITEMS.register(id + "_branch", () -> new Item(new Item.Properties())));
        }
        ECHINACEA = echinacea;
    }

    private ModPlants() {
    }

    /** The configured feature a plant's sapling grows: {@code magicboom:<plant>}. */
    public static ResourceKey<ConfiguredFeature<?, ?>> tree(WandPlant plant) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, MagicBoom.id(plant.id()));
    }

    private static RegistrySupplier<Block> block(String name, java.util.function.Supplier<Block> factory) {
        RegistrySupplier<Block> block = BLOCKS.register(name, factory);
        BLOCK_ITEMS.put(name, ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    public static Item blockItem(String name) {
        return BLOCK_ITEMS.get(name).get();
    }

    public static void init() {
        BLOCKS.register();
        ITEMS.register();
        BLOCK_ITEMS.values().forEach(item -> CreativeTabRegistry.append(CreativeModeTabs.NATURAL_BLOCKS, item));
        BRANCHES.values().forEach(item -> CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, item));
        // Burn times as for the vanilla wood they stand in for, once the items exist.
        LifecycleEvent.SETUP.register(() -> {
            LOGS.values().forEach(log -> FuelRegistry.register(300, log.get()));
            PLANKS.values().forEach(planks -> FuelRegistry.register(300, planks.get()));
            SAPLINGS.values().forEach(sapling -> FuelRegistry.register(100, sapling.get()));
            BRANCHES.values().forEach(branch -> FuelRegistry.register(100, branch.get()));
        });
    }
}
