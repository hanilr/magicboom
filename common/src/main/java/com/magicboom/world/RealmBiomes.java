package com.magicboom.world;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;

import java.util.ArrayList;
import java.util.List;

/**
 * Each school stands in its own realm (owner decision, 2026-12-06): the biome around a school is set
 * to the realm that belongs to it, so its sky, fog, weather and creatures are its own. The noise that
 * lays out the realms cannot put a particular one at a particular place, so the biome is painted over
 * a disc round the school when it is placed.
 */
public final class RealmBiomes {
    /** How far from the school's center the realm reaches (the arena and the district lie within). */
    public static final int RADIUS = 130;
    /** The realms only exist above this height; below it is the ground. */
    public static final int MIN_Y = 64;

    private RealmBiomes() {
    }

    public static String realm(SpellSchool school) {
        return switch (school) {
            case IGNIS -> "ember_barrens";
            case TERRA -> "verdant_hollows";
            case AER -> "gale_heights";
            case LUMEN -> "radiant_meadows";
            case UMBRA -> "umbral_fens";
            default -> "arcane_reaches";
        };
    }

    /** Paints the school's realm over its surroundings, from {@link #MIN_Y} up. */
    public static void paint(ServerLevel level, SchoolSite site) {
        paint(level, site.center(), RADIUS, MIN_Y, ResourceKey.create(Registries.BIOME, MagicBoom.id(realm(site.school()))));
    }

    /** Sets the biome of every cell within the radius (flat distance) and at or above minY; returns the cells changed. */
    public static int paint(ServerLevel level, BlockPos center, int radius, int minY, ResourceKey<Biome> biome) {
        Holder<Biome> holder = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biome);
        List<ChunkAccess> changed = new ArrayList<>();
        int changes = 0;
        for (int cx = (center.getX() - radius) >> 4; cx <= (center.getX() + radius) >> 4; cx++) {
            for (int cz = (center.getZ() - radius) >> 4; cz <= (center.getZ() + radius) >> 4; cz++) {
                ChunkAccess chunk = level.getChunk(cx, cz);
                boolean touched = false;
                for (int index = 0; index < chunk.getSectionsCount(); index++) {
                    LevelChunkSection section = chunk.getSection(index);
                    int baseY = chunk.getSectionYFromSectionIndex(index) << 4;
                    if (baseY + 15 < minY) {
                        continue;
                    }
                    @SuppressWarnings("unchecked")
                    PalettedContainer<Holder<Biome>> biomes = (PalettedContainer<Holder<Biome>>) section.getBiomes();
                    for (int qx = 0; qx < 4; qx++) {
                        for (int qz = 0; qz < 4; qz++) {
                            double dx = (cx << 4) + qx * 4 + 2 - (center.getX() + 0.5);
                            double dz = (cz << 4) + qz * 4 + 2 - (center.getZ() + 0.5);
                            if (dx * dx + dz * dz > (double) radius * radius) {
                                continue;
                            }
                            for (int qy = 0; qy < 4; qy++) {
                                if (baseY + qy * 4 + 2 >= minY && !biomes.get(qx, qy, qz).equals(holder)) {
                                    biomes.getAndSetUnchecked(qx, qy, qz, holder);
                                    touched = true;
                                    changes++;
                                }
                            }
                        }
                    }
                }
                if (touched) {
                    chunk.setUnsaved(true);
                    changed.add(chunk);
                }
            }
        }
        level.getChunkSource().chunkMap.resendBiomesForChunks(changed);
        return changes;
    }
}
