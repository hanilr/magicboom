package com.magicboom.block;

import com.magicboom.MagicBoom;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/**
 * Magic Boom blocks ({@code docs/registry.md} section 2). None of them has an item yet.
 */
public final class ModBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.BLOCK);

    public static final RegistrySupplier<Block> MAGIC_LIGHT = BLOCKS.register("magic_light",
            () -> new MagicLightBlock(BlockBehaviour.Properties.of()
                    .replaceable()
                    .noCollission()
                    .noLootTable()
                    .instabreak()
                    .lightLevel(state -> 15)
                    .pushReaction(PushReaction.DESTROY)));

    private ModBlocks() {
    }

    public static void init() {
        BLOCKS.register();
    }
}
