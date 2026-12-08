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
    /** What an axe turns each log and wood into. */
    private static final Map<RegistrySupplier<Block>, RegistrySupplier<Block>> STRIPS = new java.util.LinkedHashMap<>();
    public static RegistrySupplier<Block> POTTED_ECHINACEA;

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
            RegistrySupplier<Block> planks = PLANKS.get(plant);
            block(id + "_stairs", () -> new net.minecraft.world.level.block.StairBlock(planks.get().defaultBlockState(),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_STAIRS)) {
            });
            block(id + "_slab", () -> new net.minecraft.world.level.block.SlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SLAB)));
            if (plant.hasWood()) {
                STRIPS.put(LOGS.get(plant), block("stripped_" + id + "_log",
                        () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG))));
                STRIPS.put(block(id + "_wood", () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WOOD))),
                        block("stripped_" + id + "_wood",
                                () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_WOOD))));
            }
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

    private static final Runnable POTTED_ECHINACEA_INIT = () -> {
        DeferredRegister<Block> pots = DeferredRegister.create(MagicBoom.MOD_ID, Registries.BLOCK);
        POTTED_ECHINACEA = pots.register("potted_echinacea", () -> new net.minecraft.world.level.block.FlowerPotBlock(ECHINACEA.get(),
                BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_CORNFLOWER)));
        pots.register();
    };

    private static dev.architectury.event.EventResult strip(net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand, net.minecraft.core.BlockPos pos) {
        net.minecraft.world.item.ItemStack axe = player.getItemInHand(hand);
        if (!(axe.getItem() instanceof net.minecraft.world.item.AxeItem)) {
            return dev.architectury.event.EventResult.pass();
        }
        net.minecraft.world.level.Level level = player.level();
        var state = level.getBlockState(pos);
        for (var entry : STRIPS.entrySet()) {
            if (state.is(entry.getKey().get()) && player.mayBuild()) {
                level.playSound(player, pos, net.minecraft.sounds.SoundEvents.AXE_STRIP, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
                if (!level.isClientSide()) {
                    level.setBlock(pos, entry.getValue().get().defaultBlockState()
                            .setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)), 11);
                    axe.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
                }
                return dev.architectury.event.EventResult.interruptTrue();
            }
        }
        return dev.architectury.event.EventResult.pass();
    }

    /** Fire spreads to the Regnum's wood as to oak. */
    private static void burnable() {
        net.minecraft.world.level.block.FireBlock fire = (net.minecraft.world.level.block.FireBlock) Blocks.FIRE;
        LOGS.values().forEach(log -> fire.setFlammable(log.get(), 5, 5));
        STRIPS.forEach((from, to) -> {
            fire.setFlammable(from.get(), 5, 5);
            fire.setFlammable(to.get(), 5, 5);
        });
        LEAVES.values().forEach(leaves -> fire.setFlammable(leaves.get(), 30, 60));
        PLANKS.values().forEach(planks -> fire.setFlammable(planks.get(), 5, 20));
    }

    public static void init() {
        BLOCKS.register();
        ITEMS.register();
        BLOCK_ITEMS.values().forEach(item -> CreativeTabRegistry.append(CreativeModeTabs.NATURAL_BLOCKS, item));
        BRANCHES.values().forEach(item -> CreativeTabRegistry.append(CreativeModeTabs.INGREDIENTS, item));
        POTTED_ECHINACEA_INIT.run();
        dev.architectury.event.events.common.InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, face) -> strip(player, hand, pos));
        LifecycleEvent.SETUP.register(ModPlants::burnable);
        // Burn times as for the vanilla wood they stand in for, once the items exist.
        LifecycleEvent.SETUP.register(() -> {
            LOGS.values().forEach(log -> FuelRegistry.register(300, log.get()));
            PLANKS.values().forEach(planks -> FuelRegistry.register(300, planks.get()));
            SAPLINGS.values().forEach(sapling -> FuelRegistry.register(100, sapling.get()));
            BRANCHES.values().forEach(branch -> FuelRegistry.register(100, branch.get()));
        });
    }
}
