package com.magicboom.data;

import net.minecraft.nbt.CompoundTag;

/**
 * One player's persistent Magic Boom state. Only the mana fields exist so far; later milestones
 * add the rest of the schema described in {@code docs/tech.md} section 2.1.
 *
 * <p>Mutation goes through {@link PlayerDataStore}, which marks the save dirty, so the setters stay
 * package-private.
 */
public final class PlayerData {
    /**
     * Bumped whenever the stored layout changes, so old saves can be migrated on load.
     */
    public static final int CURRENT_DATA_VERSION = 1;

    private static final String CURRENT_MANA = "current_mana";
    private static final String MAX_MANA_BONUS = "max_mana_bonus";
    private static final String DATA_VERSION = "data_version";

    private double currentMana;
    private int maxManaBonus;
    private int dataVersion = CURRENT_DATA_VERSION;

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

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble(CURRENT_MANA, currentMana);
        tag.putInt(MAX_MANA_BONUS, maxManaBonus);
        tag.putInt(DATA_VERSION, dataVersion);
        return tag;
    }

    static PlayerData load(CompoundTag tag) {
        PlayerData data = new PlayerData();
        data.currentMana = Math.max(0.0, tag.getDouble(CURRENT_MANA));
        data.maxManaBonus = Math.max(0, tag.getInt(MAX_MANA_BONUS));
        data.dataVersion = tag.contains(DATA_VERSION) ? tag.getInt(DATA_VERSION) : CURRENT_DATA_VERSION;
        return data;
    }
}
