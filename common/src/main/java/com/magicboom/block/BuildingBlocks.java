package com.magicboom.block;

import com.magicboom.MagicBoom;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.List;

/** Decoration made from the Regnum's materials: bricks of the four dread sands and the rune lamp. */
public final class BuildingBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.ITEM);

    private BuildingBlocks() {
    }

    public static void init() {
        List<RegistrySupplier<Item>> items = java.util.stream.Stream
                .of("dread_bricks", "umbral_bricks", "blood_bricks", "ghost_bricks", "rune_lamp")
                .<RegistrySupplier<Item>>map(name -> {
                    RegistrySupplier<Block> block = BLOCKS.register(name, () -> new Block(name.equals("rune_lamp")
                            ? BlockBehaviour.Properties.ofFullCopy(Blocks.SEA_LANTERN)
                            : BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)));
                    return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
                })
                .toList();
        BLOCKS.register();
        ITEMS.register();
        items.forEach(item -> CreativeTabRegistry.append(CreativeModeTabs.BUILDING_BLOCKS, item));
    }
}
