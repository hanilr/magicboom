package com.magicboom.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Every black shrine the server has seen, stored once per world in the overworld
 * ({@code docs/tech.md} section 2.2). A shrine is added when its Keeper first ticks; structure
 * placement runs on worldgen threads, which must not touch saved data.
 */
public final class ShrineRegistry extends SavedData {
    private static final String FILE_ID = "magicboom_shrines";

    // No vanilla data fixer fits this file (see PlayerDataStore).
    private static final SavedData.Factory<ShrineRegistry> FACTORY =
            new SavedData.Factory<>(ShrineRegistry::new, ShrineRegistry::load, (DataFixTypes) null);

    private final Map<BlockPos, ShrineRecord> shrines = new LinkedHashMap<>();

    public static ShrineRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE_ID);
    }

    /**
     * Adds a shrine unless one with the same id is known, and returns the stored record.
     */
    public ShrineRecord registerIfAbsent(ShrineRecord record) {
        ShrineRecord known = shrines.get(record.id());
        if (known != null) {
            return known;
        }
        shrines.put(record.id(), record);
        setDirty();
        return record;
    }

    public Optional<ShrineRecord> find(BlockPos id) {
        return Optional.ofNullable(shrines.get(id));
    }

    /**
     * The standing shrine whose portal frame is the given one.
     */
    public Optional<ShrineRecord> findByFrame(PortalFrame.Frame frame) {
        return shrines.values().stream()
                .filter(record -> !record.collapsed() && record.portalFrame().equals(frame))
                .findFirst();
    }

    /**
     * Replaces a known shrine's record.
     */
    public void update(ShrineRecord record) {
        shrines.put(record.id(), record);
        setDirty();
    }

    public Collection<ShrineRecord> all() {
        return Collections.unmodifiableCollection(shrines.values());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        shrines.values().forEach(record -> list.add(record.save()));
        tag.put("shrines", list);
        return tag;
    }

    public static ShrineRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        ShrineRegistry registry = new ShrineRegistry();
        ListTag list = tag.getList("shrines", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ShrineRecord record = ShrineRecord.load(list.getCompound(i));
            registry.shrines.put(record.id(), record);
        }
        return registry;
    }
}
