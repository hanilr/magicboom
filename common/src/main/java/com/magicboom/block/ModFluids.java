package com.magicboom.block;

import com.magicboom.MagicBoom;
import dev.architectury.core.fluid.ArchitecturyFlowingFluid;
import dev.architectury.core.fluid.ArchitecturyFluidAttributes;
import dev.architectury.core.fluid.SimpleArchitecturyFluidAttributes;
import dev.architectury.core.item.ArchitecturyBucketItem;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;

import java.util.EnumMap;
import java.util.Map;

/**
 * The pools' liquids and their buckets. They look like water in another color and are in the
 * {@code minecraft:water} fluid tag, so they can be swum in.
 */
public final class ModFluids {
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.FLUID);
    private static final DeferredRegister<Item> BUCKET_ITEMS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.ITEM);

    public static final Map<PoolKind, RegistrySupplier<FlowingFluid>> SOURCE = new EnumMap<>(PoolKind.class);
    public static final Map<PoolKind, RegistrySupplier<FlowingFluid>> FLOWING = new EnumMap<>(PoolKind.class);
    public static final Map<PoolKind, RegistrySupplier<Item>> BUCKETS = new EnumMap<>(PoolKind.class);

    static {
        for (PoolKind kind : PoolKind.values()) {
            ArchitecturyFluidAttributes attributes = SimpleArchitecturyFluidAttributes
                    .ofSupplier(() -> FLOWING.get(kind), () -> SOURCE.get(kind))
                    .blockSupplier(() -> ModBlocks.pool(kind))
                    .bucketItemSupplier(() -> BUCKETS.get(kind))
                    .sourceTexture(ResourceLocation.withDefaultNamespace("block/water_still"))
                    .flowingTexture(ResourceLocation.withDefaultNamespace("block/water_flow"))
                    .overlayTexture(ResourceLocation.withDefaultNamespace("block/water_overlay"))
                    .color(kind.color())
                    .luminosity(9);
            SOURCE.put(kind, FLUIDS.register(kind.id(), () -> new ArchitecturyFlowingFluid.Source(attributes)));
            FLOWING.put(kind, FLUIDS.register(kind.id() + "_flowing", () -> new ArchitecturyFlowingFluid.Flowing(attributes)));
            BUCKETS.put(kind, BUCKET_ITEMS.register(kind.id() + "_bucket",
                    () -> new ArchitecturyBucketItem(SOURCE.get(kind), new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET))));
        }
    }

    private ModFluids() {
    }

    /** Must run before the blocks register: a liquid block asks for its fluid as it is made. */
    public static void init() {
        FLUIDS.register();
        BUCKET_ITEMS.register();
        BUCKETS.values().forEach(bucket -> CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, bucket));
    }
}
