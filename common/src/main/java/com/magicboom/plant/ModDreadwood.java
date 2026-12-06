package com.magicboom.plant;

import com.magicboom.MagicBoom;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.fuel.FuelRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The three woods that grow only on the Regnum's ground ({@code docs/world.md} section 4.3): a log
 * and leaves each. They are raw material for the forbidden items to come. Assets, loot, and the
 * trees' features are written by {@code tools/dread_assets.py} and {@code tools/regnum_worldgen.py}.
 */
public final class ModDreadwood {
    /** The wood names, as in the block ids ({@code blackwood_log}). */
    public static final String[] WOODS = {"blackwood", "bloodwood", "ghostwood"};

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.ITEM);
    private static final Map<String, RegistrySupplier<Block>> LOGS = new LinkedHashMap<>();
    private static final Map<String, RegistrySupplier<Block>> LEAVES = new LinkedHashMap<>();
    private static final Map<String, RegistrySupplier<Block>> PLANKS = new LinkedHashMap<>();
    private static final Map<String, RegistrySupplier<Block>> SAPLINGS = new LinkedHashMap<>();
    private static final Map<String, RegistrySupplier<Item>> ITEM_OF = new LinkedHashMap<>();

    static {
        for (String wood : WOODS) {
            LOGS.put(wood, block(wood + "_log", () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_LOG).sound(com.magicboom.block.ModSoundTypes.DREAD_WOOD))));
            LEAVES.put(wood, block(wood + "_leaves", () -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_LEAVES))));
            PLANKS.put(wood, block(wood + "_planks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).sound(com.magicboom.block.ModSoundTypes.DREAD_WOOD))));
            net.minecraft.world.level.block.grower.TreeGrower grower = new net.minecraft.world.level.block.grower.TreeGrower(
                    MagicBoom.MOD_ID + ":" + wood, java.util.Optional.empty(),
                    java.util.Optional.of(net.minecraft.resources.ResourceKey.create(Registries.CONFIGURED_FEATURE, MagicBoom.id(wood + "_tree"))),
                    java.util.Optional.empty());
            SAPLINGS.put(wood, block(wood + "_sapling", () -> new DreadSaplingBlock(grower, BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_SAPLING))));
        }
    }

    /** The ground's soul sands, one for each biome ({@code tools/sand_assets.py}). */
    public static final java.util.List<String> SANDS = java.util.List.of("dread_sand", "umbral_sand", "blood_sand", "ghost_sand");

    static {
        for (String sand : SANDS) {
            block(sand, () -> new net.minecraft.world.level.block.SoulSandBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SOUL_SAND).sound(com.magicboom.block.ModSoundTypes.DREAD_SAND)));
        }
    }

    private ModDreadwood() {
    }

    public static Block log(String wood) {
        return LOGS.get(wood).get();
    }

    public static Block leaves(String wood) {
        return LEAVES.get(wood).get();
    }

    public static Block planks(String wood) {
        return PLANKS.get(wood).get();
    }

    public static Block sapling(String wood) {
        return SAPLINGS.get(wood).get();
    }

    private static RegistrySupplier<Block> block(String name, java.util.function.Supplier<Block> factory) {
        RegistrySupplier<Block> block = BLOCKS.register(name, factory);
        ITEM_OF.put(name, ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    public static void init() {
        BLOCKS.register();
        ITEMS.register();
        ITEM_OF.values().forEach(item -> CreativeTabRegistry.append(CreativeModeTabs.NATURAL_BLOCKS, item));
        LifecycleEvent.SETUP.register(() -> {
            LOGS.values().forEach(log -> FuelRegistry.register(300, log.get()));
            PLANKS.values().forEach(planks -> FuelRegistry.register(300, planks.get()));
            SAPLINGS.values().forEach(sapling -> FuelRegistry.register(100, sapling.get()));
        });
    }
}
