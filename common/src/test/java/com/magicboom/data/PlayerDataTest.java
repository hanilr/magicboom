package com.magicboom.data;

import com.magicboom.MagicBoom;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    void learnedSpellsAndCooldownsSurviveSaveAndLoad() {
        PlayerData data = PlayerData.newPlayer(10.0, 45.0);
        data.learn(MagicBoom.id("light"));
        data.setCooldownEnd(MagicBoom.id("bolt"), 1234567L);

        PlayerData restored = PlayerData.load(data.save());

        assertTrue(restored.hasLearned(MagicBoom.id("light")));
        assertFalse(restored.hasLearned(MagicBoom.id("bolt")));
        assertEquals(1234567L, restored.cooldownEnd(MagicBoom.id("bolt")));
        assertEquals(0L, restored.cooldownEnd(MagicBoom.id("light")));
    }

    @Test
    void learnReportsWhetherAnythingChanged() {
        PlayerData data = PlayerData.newPlayer(10.0, 45.0);
        assertTrue(data.learn(MagicBoom.id("light")));
        assertFalse(data.learn(MagicBoom.id("light")));
        assertTrue(data.forget(MagicBoom.id("light")));
        assertFalse(data.forget(MagicBoom.id("light")));
    }

    @Test
    void expiredCooldownsAreDropped() {
        PlayerData data = PlayerData.newPlayer(10.0, 45.0);
        data.setCooldownEnd(MagicBoom.id("bolt"), 100L);
        data.setCooldownEnd(MagicBoom.id("ward"), 300L);

        data.clearExpiredCooldowns(200L);

        assertEquals(0L, data.cooldownEnd(MagicBoom.id("bolt")));
        assertEquals(300L, data.cooldownEnd(MagicBoom.id("ward")));
    }

    @Test
    void version1SaveLoadsWithEmptyListsAndIsUpgraded() {
        CompoundTag v1 = new CompoundTag();
        v1.putDouble("current_mana", 4.0);
        v1.putInt("data_version", 1);

        PlayerData data = PlayerData.load(v1);

        assertEquals(4.0, data.currentMana());
        assertTrue(data.learnedSpells().isEmpty());
        assertEquals(2, data.dataVersion());
    }

    @Test
    void malformedSpellIdsInSaveAreSkipped() {
        CompoundTag tag = new CompoundTag();
        ListTag learned = new ListTag();
        learned.add(StringTag.valueOf("Not A Id!"));
        learned.add(StringTag.valueOf("magicboom:light"));
        tag.put("learned_spells", learned);
        CompoundTag cooldowns = new CompoundTag();
        cooldowns.putLong("Bad Key!", 50L);
        cooldowns.putLong("magicboom:bolt", 60L);
        tag.put("cooldowns", cooldowns);

        PlayerData data = PlayerData.load(tag);

        assertEquals(Set.of(MagicBoom.id("light")), data.learnedSpells());
        assertEquals(60L, data.cooldownEnd(MagicBoom.id("bolt")));
    }

    @Test
    void emptyTagUsesDefaults() {
        PlayerData data = PlayerData.load(new CompoundTag());
        assertEquals(0.0, data.currentMana());
        assertEquals(0, data.maxManaBonus());
        assertEquals(PlayerData.CURRENT_DATA_VERSION, data.dataVersion());
    }
}
