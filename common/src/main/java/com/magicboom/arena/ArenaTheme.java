package com.magicboom.arena;

import com.magicboom.MagicBoom;
import com.magicboom.block.ModBlocks;
import com.magicboom.entity.ModEntities;
import com.magicboom.item.SchoolItems;
import com.magicboom.spell.SpellSchool;
import com.magicboom.world.SchoolSites;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * What each school's arena fights with ({@code docs/combat.md} section 1; M8 design): its wave
 * creatures, elite, boss, artifact, arch seal, and floor hazard from phase 2 on.
 */
public record ArenaTheme(
        SpellSchool school,
        List<SchoolSites.CreatureKind> waves,
        Supplier<? extends EntityType<? extends Mob>> elite,
        Supplier<? extends EntityType<? extends Mob>> boss,
        ResourceLocation bossId,
        Supplier<Item> artifact,
        Block seal,
        Hazard hazard,
        Supplier<Block> hazardBlock,
        Block floorRestore
) {
    /** Which phase-2 floor hazard an arena opens on its diagonal spots. */
    public enum Hazard { RIFTS, VENTS, QUICKSAND, GUSTS, FLASHES, SHADOWS }

    public static final ArenaTheme ARCANUM = new ArenaTheme(
            SpellSchool.ARCANUM,
            List.of(
                    new SchoolSites.CreatureKind(ModEntities.RUNE_CONSTRUCT.get(), 0.6, 0),
                    new SchoolSites.CreatureKind(ModEntities.MIRROR_WISP.get(), 0.4, 2)
            ),
            ModEntities.THREAD_WEAVER,
            ModEntities.AETHERON,
            MagicBoom.id("aetheron"),
            SchoolItems.ARTIFACT_ARCANUM,
            Blocks.PURPLE_STAINED_GLASS,
            Hazard.RIFTS,
            ModBlocks.ARENA_RIFT,
            Blocks.PURPUR_BLOCK
    );

    public static final ArenaTheme IGNIS = new ArenaTheme(
            SpellSchool.IGNIS,
            List.of(
                    new SchoolSites.CreatureKind(ModEntities.CINDER_HOUND.get(), 0.6, 0),
                    new SchoolSites.CreatureKind(ModEntities.EMBER_IMP.get(), 0.4, 2)
            ),
            ModEntities.FLAME_WARDEN,
            ModEntities.PYRAXIS,
            MagicBoom.id("pyraxis"),
            SchoolItems.ARTIFACT_IGNIS,
            Blocks.RED_STAINED_GLASS,
            Hazard.VENTS,
            ModBlocks.ARENA_VENT,
            Blocks.BASALT
    );

    public static final ArenaTheme TERRA = new ArenaTheme(
            SpellSchool.TERRA,
            List.of(
                    new SchoolSites.CreatureKind(ModEntities.ROOT_CRAWLER.get(), 0.6, 0),
                    new SchoolSites.CreatureKind(ModEntities.THORN_BEAST.get(), 0.4, 0)
            ),
            ModEntities.STONE_SENTINEL,
            ModEntities.TERRAMACH,
            MagicBoom.id("terramach"),
            SchoolItems.ARTIFACT_TERRA,
            Blocks.GREEN_STAINED_GLASS,
            Hazard.QUICKSAND,
            ModBlocks.ARENA_QUICKSAND,
            Blocks.MOSS_BLOCK
    );

    public static final ArenaTheme AER = new ArenaTheme(
            SpellSchool.AER,
            List.of(
                    new SchoolSites.CreatureKind(ModEntities.GALE_WISP.get(), 0.5, 2),
                    new SchoolSites.CreatureKind(ModEntities.STORM_FALCON.get(), 0.5, 2)
            ),
            ModEntities.TEMPEST_HERALD,
            ModEntities.ZEPHYROS,
            MagicBoom.id("zephyros"),
            SchoolItems.ARTIFACT_AER,
            Blocks.YELLOW_STAINED_GLASS,
            Hazard.GUSTS,
            ModBlocks.ARENA_GUST,
            Blocks.QUARTZ_BLOCK
    );

    public static final ArenaTheme LUMEN = new ArenaTheme(
            SpellSchool.LUMEN,
            List.of(
                    new SchoolSites.CreatureKind(ModEntities.RADIANT_MOTH.get(), 0.5, 2),
                    new SchoolSites.CreatureKind(ModEntities.DAWN_SENTINEL.get(), 0.5, 0)
            ),
            ModEntities.LIGHT_WARDEN,
            ModEntities.SOLARA,
            MagicBoom.id("solara"),
            SchoolItems.ARTIFACT_LUMEN,
            Blocks.WHITE_STAINED_GLASS,
            Hazard.FLASHES,
            ModBlocks.ARENA_FLASH,
            Blocks.CALCITE
    );

    public static final ArenaTheme UMBRA = new ArenaTheme(
            SpellSchool.UMBRA,
            List.of(
                    new SchoolSites.CreatureKind(ModEntities.SHADE.get(), 0.5, 0),
                    new SchoolSites.CreatureKind(ModEntities.GRAVE_WISP.get(), 0.5, 2)
            ),
            ModEntities.HOLLOW_KNIGHT,
            ModEntities.TENEBRIS,
            MagicBoom.id("tenebris"),
            SchoolItems.ARTIFACT_UMBRA,
            Blocks.BLACK_STAINED_GLASS,
            Hazard.SHADOWS,
            ModBlocks.ARENA_SHADOW,
            Blocks.SOUL_SOIL
    );

    public static Optional<ArenaTheme> of(SpellSchool school) {
        return switch (school) {
            case ARCANUM -> Optional.of(ARCANUM);
            case IGNIS -> Optional.of(IGNIS);
            case TERRA -> Optional.of(TERRA);
            case AER -> Optional.of(AER);
            case LUMEN -> Optional.of(LUMEN);
            case UMBRA -> Optional.of(UMBRA);
            default -> Optional.empty();
        };
    }

    /** Picks a wave creature from a roll in [0, 1). */
    public SchoolSites.CreatureKind pickWave(double roll) {
        double cumulative = 0.0;
        for (SchoolSites.CreatureKind kind : waves) {
            cumulative += kind.share();
            if (roll < cumulative) {
                return kind;
            }
        }
        return waves.get(waves.size() - 1);
    }

    /** Height above the floor for a flying wave creature (0 if none flies). */
    public int flyingHeight() {
        return waves.stream().mapToInt(SchoolSites.CreatureKind::height).max().orElse(0);
    }
}
