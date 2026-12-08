package com.magicboom.block;

import com.magicboom.MagicBoom;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/**
 * Magic Boom blocks ({@code docs/registry.md} section 2). The wand tables have block items in
 * {@code ModItems}; the magic light and the Regnum portal have none.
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

    // Wood like the vanilla crafting table: same hardness, sound, and axe as the right tool.
    public static final RegistrySupplier<Block> WAND_CRAFTING_TABLE = BLOCKS.register("wand_crafting_table",
            () -> new WandCraftingTableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE).sound(ModSoundTypes.TABLE)));
    public static final RegistrySupplier<Block> WAND_REPAIR_TABLE = BLOCKS.register("wand_repair_table",
            () -> new WandRepairTableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE).sound(ModSoundTypes.TABLE)));

    public static final RegistrySupplier<Block> RUNE_TABLE = BLOCKS.register("rune_table",
            () -> new RuneTableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE).sound(ModSoundTypes.TABLE)));

    public static final RegistrySupplier<Block> RITUAL_STONE = BLOCKS.register("ritual_stone",
            () -> new RitualStoneBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.POLISHED_BLACKSTONE)));
    // The mega boss's egg: blast-proof, so the ritual's own crystals cannot destroy it, and it cannot be mined:
    // like the dragon's egg it is taken by letting it fall onto a torch.
    public static final RegistrySupplier<Block> CHIMERA_EGG = BLOCKS.register("chimera_egg",
            () -> new ChimeraEggBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OBSIDIAN).strength(-1.0F, 3600000.0F)
                    .noOcclusion().lightLevel(state -> 11)));
    public static final RegistrySupplier<Block> SPELL_PYLON = BLOCKS.register("spell_pylon",
            () -> new SpellPylonBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.POLISHED_BLACKSTONE).lightLevel(state -> 7)));

    // The open portal's surface: no item, no drops, unbreakable by hand like a nether portal, and
    // lit so the frame glows.
    public static final RegistrySupplier<Block> REGNUM_PORTAL = BLOCKS.register("regnum_portal",
            () -> new RegnumPortalBlock(BlockBehaviour.Properties.of()
                    .noCollission()
                    .noLootTable()
                    .strength(-1.0F)
                    .sound(net.minecraft.world.level.block.SoundType.GLASS)
                    .lightLevel(state -> 11)
                    .pushReaction(PushReaction.BLOCK)));

    // The quest board in a master's chamber: a dark oak board that reports quest progress.
    public static final RegistrySupplier<Block> QUEST_BOARD = BLOCKS.register("quest_board",
            () -> new QuestBoardBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).sound(ModSoundTypes.BOARD)));

    // The arena's altar, which starts a fight: unbreakable, no item drop, like the hub's machinery.
    public static final RegistrySupplier<Block> ARENA_ALTAR = BLOCKS.register("arena_altar",
            () -> new ArenaAltarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CRYING_OBSIDIAN)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .lightLevel(state -> 10).sound(ModSoundTypes.ALTAR)));

    // The dark altar of the forbidden district: unbreakable, no drop.
    public static final RegistrySupplier<Block> DARK_ALTAR = BLOCKS.register("dark_altar",
            () -> new DarkAltarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CRYING_OBSIDIAN)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .lightLevel(state -> state.getValue(DarkAltarBlock.CHARGED) ? 12 : 4).sound(ModSoundTypes.ALTAR)));

    // A rift pad in the arena floor from Aetheron's second phase: steps throw players elsewhere.
    public static final RegistrySupplier<Block> ARENA_RIFT = BLOCKS.register("arena_rift",
            () -> new ArenaRiftBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.PURPUR_BLOCK)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .lightLevel(state -> 12)));

    // A lava vent in the Ignis arena floor from Pyraxis's second phase: erupts every 8 s.
    public static final RegistrySupplier<Block> ARENA_VENT = BLOCKS.register("arena_vent",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.MAGMA_BLOCK)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .lightLevel(state -> 12)));

    // A quicksand patch in the Terra arena floor from Terramach's second phase: slows players near it.
    public static final RegistrySupplier<Block> ARENA_QUICKSAND = BLOCKS.register("arena_quicksand",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.SAND)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()));

    // A gust vent in the Aer arena floor from Zephyros's second phase: throws players near it outward.
    public static final RegistrySupplier<Block> ARENA_GUST = BLOCKS.register("arena_gust",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.QUARTZ_BLOCK)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()));

    // A flash lamp in the Lumen arena floor from Solara's second phase: blinds players near it.
    public static final RegistrySupplier<Block> ARENA_FLASH = BLOCKS.register("arena_flash",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.SEA_LANTERN)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()));

    // A shadow pool in the Umbra arena floor from Tenebris's second phase: drains the mana of players near it.
    public static final RegistrySupplier<Block> ARENA_SHADOW = BLOCKS.register("arena_shadow",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.SOUL_SOIL)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()));

    // The Regnum pools' liquid blocks (block/PoolKind): real fluids, with no item of their own.
    public static final RegistrySupplier<Block> MANA_POOL = poolBlock(PoolKind.MANA);
    public static final RegistrySupplier<Block> BLOOD_POOL = poolBlock(PoolKind.BLOOD);
    public static final RegistrySupplier<Block> LIFE_POOL = poolBlock(PoolKind.LIFE);
    public static final RegistrySupplier<Block> TIDE_POOL = poolBlock(PoolKind.TIDE);

    private static RegistrySupplier<Block> poolBlock(PoolKind kind) {
        return BLOCKS.register(kind.id(), () -> new ManaPoolBlock(kind, BlockBehaviour.Properties.of()
                .noCollission()
                .noLootTable()
                .replaceable()
                .liquid()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                .strength(100.0F)
                .sound(ModSoundTypes.POOL)
                .lightLevel(state -> 9)));
    }

    @SuppressWarnings("unchecked")
    static RegistrySupplier<net.minecraft.world.level.block.LiquidBlock> pool(PoolKind kind) {
        RegistrySupplier<Block> block = switch (kind) {
            case MANA -> MANA_POOL;
            case BLOOD -> BLOOD_POOL;
            case LIFE -> LIFE_POOL;
            case TIDE -> TIDE_POOL;
        };
        return (RegistrySupplier<net.minecraft.world.level.block.LiquidBlock>) (RegistrySupplier<?>) block;
    }

    // The pad of an ascent pylon on the Regnum's ground: stand on it and be carried up to the hub.
    public static final RegistrySupplier<Block> ASCENT_PAD = BLOCKS.register("ascent_pad",
            () -> new AscentPadBlock(BlockBehaviour.Properties.of()
                    .noOcclusion()
                    .noLootTable()
                    .strength(-1.0F, 3600000.0F)
                    .sound(ModSoundTypes.PAD)
                    .lightLevel(state -> 13)));
    // One cell of Obex's wall: solid, no item, no drops, and gone after its scheduled tick.
    /** The school's banner: a long cloth hung on a wall, shaped and supported like a ladder but not climbable. */
    public static final RegistrySupplier<Block> BANNER_ARCANUM = BLOCKS.register("banner_arcanum",
            () -> new net.minecraft.world.level.block.LadderBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(1.0F).noCollission().noOcclusion()
                            .sound(net.minecraft.world.level.block.SoundType.WOOL)) {
            });

    public static final RegistrySupplier<Block> FORCE_WALL = BLOCKS.register("force_wall",
            () -> new ForceWallBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)
                    .strength(0.5F)
                    .noLootTable()
                    .lightLevel(state -> 8)));
    // The school vault in a tower's basement, opened with the school key: unbreakable.
    public static final RegistrySupplier<Block> SCHOOL_VAULT = BLOCKS.register("school_vault",
            () -> new SchoolVaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.REINFORCED_DEEPSLATE)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .lightLevel(state -> 5).sound(ModSoundTypes.VAULT)));

    private ModBlocks() {
    }

    public static void init() {
        BLOCKS.register();
    }
}
