package com.magicboom.data;

import com.magicboom.MagicBoom;
import com.magicboom.config.ServerConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * World-level container that keeps every player's {@link PlayerData} in one save file, keyed by
 * player UUID (see {@code docs/tech.md} section 2.1). A single file means the data survives death
 * and dimension changes without extra bookkeeping.
 */
public final class PlayerDataFile extends SavedData {
    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/players");

    private static final String PLAYERS_KEY = "players";

    private final Map<UUID, PlayerData> players = new HashMap<>();

    /**
     * Returns the stored data for a player, creating a new entry with a full mana bar the first
     * time the player is seen. The config supplies the maximum used for that first fill.
     */
    public PlayerData get(UUID playerId, ServerConfig config) {
        PlayerData data = players.get(playerId);
        if (data == null) {
            data = PlayerData.newPlayer(config.baseMaxMana() + config.levelRow(1).maxManaBonus(), config.maxManaCap());
            players.put(playerId, data);
            setDirty();
        }
        return data;
    }

    /**
     * Replaces a player's entry with the data of a brand-new player. The caller marks the save
     * dirty.
     */
    PlayerData reset(UUID playerId, ServerConfig config) {
        PlayerData data = PlayerData.newPlayer(config.baseMaxMana() + config.levelRow(1).maxManaBonus(), config.maxManaCap());
        players.put(playerId, data);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag playersTag = new CompoundTag();
        players.forEach((playerId, data) -> playersTag.put(playerId.toString(), data.save()));
        tag.put(PLAYERS_KEY, playersTag);
        return tag;
    }

    /**
     * Reads the file back into a container. Called by the vanilla data storage when the world
     * loads, so it must never throw on a malformed entry.
     */
    public static PlayerDataFile load(CompoundTag tag, HolderLookup.Provider registries) {
        PlayerDataFile file = new PlayerDataFile();
        CompoundTag playersTag = tag.getCompound(PLAYERS_KEY);
        for (String key : playersTag.getAllKeys()) {
            try {
                file.players.put(UUID.fromString(key), PlayerData.load(playersTag.getCompound(key)));
            } catch (IllegalArgumentException exception) {
                // Only a hand-edited or corrupted save can contain a key that is not a UUID.
                LOGGER.warn("Skipping player entry with malformed UUID {}: {}", key, exception.getMessage());
            }
        }
        return file;
    }
}
