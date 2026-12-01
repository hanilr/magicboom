package com.magicboom.arena;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/**
 * The arenas' saved state ({@code docs/tech.md} section 2.2), in the Regnum's own data
 * ({@code magicboom_arenas.dat}): the game time of each arena's last clear. A fight in progress is
 * never saved; after a restart the arena is resting (when it was cleared before) or idle, and
 * {@link ArenaService} removes the creatures a stopped fight left behind.
 */
public final class ArenaData extends SavedData {
    public static final String FILE_ID = "magicboom_arenas";
    // No vanilla data fixer fits this file (see PlayerDataStore).
    static final SavedData.Factory<ArenaData> FACTORY =
            new SavedData.Factory<>(ArenaData::new, (tag, registries) -> read(tag), (DataFixTypes) null);

    // Arena id (arena_arcanum) to the game time of its last clear.
    private final Map<String, Long> lastClear = new HashMap<>();

    /** The game time of the arena's last clear, or -1 when it was never cleared. */
    public long lastClear(String arena) {
        return lastClear.getOrDefault(arena, -1L);
    }

    public void setLastClear(String arena, long time) {
        lastClear.put(arena, time);
        setDirty();
    }

    /** The fight an arena starts with when the server starts: resting after a clear, else idle. */
    public ArenaFight fightOnLoad(String arena) {
        long time = lastClear(arena);
        return time < 0 ? ArenaFight.IDLE : new ArenaFight(ArenaFight.Stage.RESTING, 0, -1, 0, time);
    }

    CompoundTag write(CompoundTag tag) {
        CompoundTag clears = new CompoundTag();
        lastClear.forEach(clears::putLong);
        tag.put("last_clear", clears);
        return tag;
    }

    static ArenaData read(CompoundTag tag) {
        ArenaData data = new ArenaData();
        CompoundTag clears = tag.getCompound("last_clear");
        for (String arena : clears.getAllKeys()) {
            data.lastClear.put(arena, clears.getLong(arena));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        return write(tag);
    }
}
