package com.magicboom.data;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/**
 * Entry point for reading and writing per-player Magic Boom data. Everything lives in a single
 * world-level file stored in the overworld, so any dimension can reach it through the server.
 *
 * <p>Every write goes through this class so the save is marked dirty exactly when the data
 * changes; vanilla then writes it to disk on its normal schedule.
 */
public final class PlayerDataStore {
    private static final String FILE_ID = "magicboom_players";

    // The vanilla data storage requires a data fixer type. Level data is the closest fit and the
    // saved file carries its own version, so the fixer is a no-op for data written by this mod.
    private static final SavedData.Factory<PlayerDataFile> FACTORY =
            new SavedData.Factory<>(PlayerDataFile::new, PlayerDataFile::load, DataFixTypes.LEVEL);

    private PlayerDataStore() {
    }

    /**
     * Returns the stored data for a player, creating an empty entry the first time the player is
     * seen. Treat the result as read-only and change values through this class.
     */
    public static PlayerData get(ServerLevel level, UUID playerId) {
        return file(level).get(playerId);
    }

    /**
     * Writes the player's current mana and marks the save dirty.
     */
    public static void setCurrentMana(ServerLevel level, UUID playerId, double value) {
        PlayerDataFile file = file(level);
        file.get(playerId).setCurrentMana(value);
        file.setDirty();
    }

    /**
     * Writes the player's maximum mana bonus and marks the save dirty.
     */
    public static void setMaxManaBonus(ServerLevel level, UUID playerId, int value) {
        PlayerDataFile file = file(level);
        file.get(playerId).setMaxManaBonus(value);
        file.setDirty();
    }

    private static PlayerDataFile file(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, FILE_ID);
    }
}
