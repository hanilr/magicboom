package com.magicboom.world;

import com.magicboom.MagicBoom;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/**
 * Magic Boom structure types and piece types. Where structures generate is data
 * ({@code data/magicboom/worldgen/}).
 */
public final class ModStructures {
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(MagicBoom.MOD_ID, Registries.STRUCTURE_TYPE);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(MagicBoom.MOD_ID, Registries.STRUCTURE_PIECE);

    public static final RegistrySupplier<StructureType<BlackShrineStructure>> BLACK_SHRINE =
            TYPES.register("black_shrine", () -> () -> BlackShrineStructure.CODEC);
    public static final RegistrySupplier<StructurePieceType> BLACK_SHRINE_PIECE =
            PIECES.register("black_shrine", () -> (StructurePieceType) BlackShrinePiece::new);

    public static final RegistrySupplier<StructureType<PlantIslandStructure>> PLANT_ISLAND =
            TYPES.register("plant_island", () -> () -> PlantIslandStructure.CODEC);
    public static final RegistrySupplier<StructurePieceType> PLANT_ISLAND_PIECE =
            PIECES.register("plant_island", () -> (StructurePieceType) PlantIslandPiece::new);

    public static final RegistrySupplier<StructureType<WizardVillageStructure>> WIZARD_VILLAGE =
            TYPES.register("wizard_village", () -> () -> WizardVillageStructure.CODEC);
    public static final RegistrySupplier<StructurePieceType> WIZARD_VILLAGE_PIECE =
            PIECES.register("wizard_village", () -> (StructurePieceType) WizardVillagePiece::new);

    public static final RegistrySupplier<StructureType<CaveRuinStructure>> CAVE_RUIN =
            TYPES.register("cave_ruin", () -> () -> CaveRuinStructure.CODEC);
    public static final RegistrySupplier<StructurePieceType> CAVE_RUIN_PIECE =
            PIECES.register("cave_ruin", () -> (StructurePieceType) CaveRuinPiece::new);

    public static final RegistrySupplier<StructureType<AscentPylonStructure>> ASCENT_PYLON =
            TYPES.register("ascent_pylon", () -> () -> AscentPylonStructure.CODEC);
    public static final RegistrySupplier<StructurePieceType> ASCENT_PYLON_PIECE =
            PIECES.register("ascent_pylon", () -> (StructurePieceType) AscentPylonPiece::new);

    public static final RegistrySupplier<StructureType<MarauderCampStructure>> MARAUDER_CAMP =
            TYPES.register("marauder_camp", () -> () -> MarauderCampStructure.CODEC);
    public static final RegistrySupplier<StructurePieceType> MARAUDER_CAMP_PIECE =
            PIECES.register("marauder_camp", () -> (StructurePieceType) MarauderCampPiece::new);

    private ModStructures() {
    }

    public static void init() {
        TYPES.register();
        PIECES.register();
    }
}
