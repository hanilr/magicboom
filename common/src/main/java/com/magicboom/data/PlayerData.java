package com.magicboom.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * One player's persistent Magic Boom state. The mana fields, learned spells, and spell cooldowns
 * exist so far; later milestones add the rest of the schema described in {@code docs/tech.md}
 * section 2.1.
 *
 * <p>Mutation goes through {@link PlayerDataStore}, which marks the save dirty, so the setters stay
 * package-private.
 */
public final class PlayerData {
    /**
     * Bumped whenever the stored layout changes, so old saves can be migrated on load.
     * Version 2 added {@code learned_spells} and {@code cooldowns}.
     */
    public static final int CURRENT_DATA_VERSION = 2;

    private static final String CURRENT_MANA = "current_mana";
    private static final String MAX_MANA_BONUS = "max_mana_bonus";
    private static final String DATA_VERSION = "data_version";
    private static final String LEARNED_SPELLS = "learned_spells";
    private static final String COOLDOWNS = "cooldowns";

    private double currentMana;
    private int maxManaBonus;
    private int dataVersion = CURRENT_DATA_VERSION;
    private final Set<ResourceLocation> learnedSpells = new LinkedHashSet<>();
    // Spell id to the overworld game time at which its cooldown ends, so cooldowns survive a relog.
    private final Map<ResourceLocation, Long> cooldownEnds = new HashMap<>();

    /**
     * Creates the data for a player who has never been seen before. A new player starts with a
     * full mana bar, so the first cast does not have to wait for regeneration.
     */
    static PlayerData newPlayer(double baseMax, double cap) {
        PlayerData data = new PlayerData();
        data.currentMana = data.maxMana(baseMax, cap);
        return data;
    }

    public double currentMana() {
        return currentMana;
    }

    void setCurrentMana(double value) {
        this.currentMana = Math.max(0.0, value);
    }

    public int maxManaBonus() {
        return maxManaBonus;
    }

    void setMaxManaBonus(int value) {
        this.maxManaBonus = Math.max(0, value);
    }

    public int dataVersion() {
        return dataVersion;
    }

    /**
     * Computes the maximum mana from the configured base value, the bonus stored in this data, and
     * the configured ceiling.
     */
    public double maxMana(double baseMax, double cap) {
        return Math.min(baseMax + maxManaBonus, cap);
    }

    public boolean hasLearned(ResourceLocation spellId) {
        return learnedSpells.contains(spellId);
    }

    public Set<ResourceLocation> learnedSpells() {
        return Collections.unmodifiableSet(learnedSpells);
    }

    /**
     * Adds a spell to the learned set. Returns whether the set changed.
     */
    boolean learn(ResourceLocation spellId) {
        return learnedSpells.add(spellId);
    }

    /**
     * Removes a spell from the learned set. Returns whether the set changed.
     */
    boolean forget(ResourceLocation spellId) {
        return learnedSpells.remove(spellId);
    }

    /**
     * Returns the game time at which the spell's cooldown ends, or 0 when it has none.
     */
    public long cooldownEnd(ResourceLocation spellId) {
        return cooldownEnds.getOrDefault(spellId, 0L);
    }

    void setCooldownEnd(ResourceLocation spellId, long gameTime) {
        cooldownEnds.put(spellId, gameTime);
    }

    /**
     * Drops every cooldown that has ended by the given game time, so the stored map stays small.
     */
    void clearExpiredCooldowns(long now) {
        cooldownEnds.values().removeIf(end -> end <= now);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble(CURRENT_MANA, currentMana);
        tag.putInt(MAX_MANA_BONUS, maxManaBonus);
        tag.putInt(DATA_VERSION, dataVersion);

        ListTag learned = new ListTag();
        learnedSpells.forEach(id -> learned.add(StringTag.valueOf(id.toString())));
        tag.put(LEARNED_SPELLS, learned);

        CompoundTag cooldowns = new CompoundTag();
        cooldownEnds.forEach((id, end) -> cooldowns.putLong(id.toString(), end));
        tag.put(COOLDOWNS, cooldowns);
        return tag;
    }

    static PlayerData load(CompoundTag tag) {
        PlayerData data = new PlayerData();
        data.currentMana = Math.max(0.0, tag.getDouble(CURRENT_MANA));
        data.maxManaBonus = Math.max(0, tag.getInt(MAX_MANA_BONUS));
        data.dataVersion = tag.contains(DATA_VERSION) ? tag.getInt(DATA_VERSION) : CURRENT_DATA_VERSION;

        // Ids that no longer parse can only come from a hand-edited save; they are skipped.
        ListTag learned = tag.getList(LEARNED_SPELLS, Tag.TAG_STRING);
        for (int i = 0; i < learned.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(learned.getString(i));
            if (id != null) {
                data.learnedSpells.add(id);
            }
        }
        CompoundTag cooldowns = tag.getCompound(COOLDOWNS);
        for (String key : cooldowns.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) {
                data.cooldownEnds.put(id, cooldowns.getLong(key));
            }
        }

        // Version 1 saves have no learned spells or cooldowns; the empty defaults above are their
        // migration, so the data is simply marked as current.
        if (data.dataVersion < CURRENT_DATA_VERSION) {
            data.dataVersion = CURRENT_DATA_VERSION;
        }
        return data;
    }
}
