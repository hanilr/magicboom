package com.magicboom.rune;

import com.magicboom.MagicBoom;
import com.magicboom.spell.Spell;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Which rune each player has set into which spell, saved with the world in its own file so the
 * player data format does not change. Variants share their parent spell's rune.
 */
public final class RuneStore extends SavedData {
    private static final String NAME = MagicBoom.MOD_ID + "_runes";

    private final Map<UUID, Map<ResourceLocation, Rune>> runes = new HashMap<>();

    private static RuneStore of(ServerPlayer player) {
        return player.server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(RuneStore::new, RuneStore::load, DataFixTypes.LEVEL), NAME);
    }

    /** The rune in the spell, or null. */
    public static Rune get(ServerPlayer player, ResourceLocation spell) {
        return of(player).runes.getOrDefault(player.getUUID(), Map.of()).get(spell);
    }

    public static void set(ServerPlayer player, ResourceLocation spell, Rune rune) {
        RuneStore store = of(player);
        store.runes.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).put(spell, rune);
        store.setDirty();
    }

    /** The multiplier a rune of this kind gives the spell, or 1 without it. */
    public static double multiplier(ServerPlayer player, Spell spell, Rune kind) {
        if (get(player, spell.baseId()) != kind) {
            return 1.0;
        }
        return switch (kind) {
            case POWER -> Rune.POWER_MULTIPLIER;
            case REACH -> Rune.REACH_MULTIPLIER;
            case THRIFT -> Rune.THRIFT_MULTIPLIER;
            case HASTE -> Rune.HASTE_MULTIPLIER;
            case CHAIN -> 1.0;
        };
    }

    private static RuneStore load(CompoundTag tag, HolderLookup.Provider registries) {
        RuneStore store = new RuneStore();
        for (String player : tag.getAllKeys()) {
            CompoundTag spells = tag.getCompound(player);
            Map<ResourceLocation, Rune> set = new HashMap<>();
            for (String spell : spells.getAllKeys()) {
                ResourceLocation id = ResourceLocation.tryParse(spell);
                for (Rune rune : Rune.values()) {
                    if (id != null && rune.getSerializedName().equals(spells.getString(spell))) {
                        set.put(id, rune);
                    }
                }
            }
            try {
                store.runes.put(UUID.fromString(player), set);
            } catch (IllegalArgumentException exception) {
                // Not a player entry; leave it out.
            }
        }
        return store;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        runes.forEach((player, set) -> {
            CompoundTag spells = new CompoundTag();
            set.forEach((spell, rune) -> spells.putString(spell.toString(), rune.getSerializedName()));
            tag.put(player.toString(), spells);
        });
        return tag;
    }
}
