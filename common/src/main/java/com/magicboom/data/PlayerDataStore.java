package com.magicboom.data;

import com.magicboom.config.ServerConfigLoader;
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

    // The vanilla data storage takes an optional data fixer type. No vanilla fixer fits this file:
    // a real one such as LEVEL would run level.dat fixes on it after every Minecraft update. The
    // saved file carries its own version instead, so the fixer is left out (null). NeoForge patches
    // the vanilla storage to skip a null fixer, and Fabric API does the same with a mixin.
    private static final SavedData.Factory<PlayerDataFile> FACTORY =
            new SavedData.Factory<>(PlayerDataFile::new, PlayerDataFile::load, (DataFixTypes) null);

    private PlayerDataStore() {
    }

    /**
     * Returns the stored data for a player, creating a new entry with a full mana bar the first
     * time the player is seen. Treat the result as read-only and change values through this class.
     */
    public static PlayerData get(ServerLevel level, UUID playerId) {
        return file(level).get(playerId, ServerConfigLoader.get());
    }

    /**
     * Writes the player's current mana and marks the save dirty.
     */
    public static void setCurrentMana(ServerLevel level, UUID playerId, double value) {
        PlayerDataFile file = file(level);
        file.get(playerId, ServerConfigLoader.get()).setCurrentMana(value);
        file.setDirty();
    }

    /**
     * Writes the player's maximum mana bonus and marks the save dirty.
     */
    public static void setMaxManaBonus(ServerLevel level, UUID playerId, int value) {
        PlayerDataFile file = file(level);
        file.get(playerId, ServerConfigLoader.get()).setMaxManaBonus(value);
        file.setDirty();
    }

    private static PlayerDataFile file(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, FILE_ID);
    }
}
