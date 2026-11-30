package com.magicboom.data;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerDataTest {
    @Test
    void survivesSaveAndLoad() {
        PlayerData original = PlayerData.load(new CompoundTag());
        original.setCurrentMana(7.5);
        original.setMaxManaBonus(2);

        PlayerData restored = PlayerData.load(original.save());

        assertEquals(7.5, restored.currentMana());
        assertEquals(2, restored.maxManaBonus());
        assertEquals(PlayerData.CURRENT_DATA_VERSION, restored.dataVersion());
        assertEquals(12.0, restored.maxMana(10.0, 45.0));
    }

    @Test
    void maximumIsCappedByTheConfig() {
        PlayerData data = PlayerData.load(new CompoundTag());
        data.setMaxManaBonus(40);
        assertEquals(45.0, data.maxMana(10.0, 45.0));
    }

    @Test
    void newPlayerStartsWithAFullManaBar() {
        PlayerData data = PlayerData.newPlayer(10.0, 45.0);
        assertEquals(10.0, data.currentMana());
        assertEquals(0, data.maxManaBonus());
    }

    @Test
    void newPlayerManaRespectsTheCap() {
        assertEquals(8.0, PlayerData.newPlayer(10.0, 8.0).currentMana());
    }

    @Test
    void emptyTagUsesDefaults() {
        PlayerData data = PlayerData.load(new CompoundTag());
        assertEquals(0.0, data.currentMana());
        assertEquals(0, data.maxManaBonus());
        assertEquals(PlayerData.CURRENT_DATA_VERSION, data.dataVersion());
    }
}
