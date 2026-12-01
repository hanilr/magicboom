package com.magicboom.data;

import com.magicboom.MagicBoom;
import com.magicboom.npc.KeeperStage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerDataTest {
    private static final ResourceKey<net.minecraft.world.level.Level> OVERWORLD =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.withDefaultNamespace("overworld"));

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
        assertEquals(PlayerData.CURRENT_DATA_VERSION, data.dataVersion());
    }

    @Test
    void progressionSurvivesSaveAndLoad() {
        PlayerData data = PlayerData.newPlayer(10.0, 45.0);
        data.setWizard(5, 120);
        data.setDailyCastXp(42, 40);
        data.setForbiddenPoints(3);
        data.setLastForbiddenCheckDay(41);

        PlayerData restored = PlayerData.load(data.save());

        assertEquals(5, restored.wizardLevel());
        assertEquals(120, restored.wizardXp());
        assertEquals(42, restored.dailyCastXpDay());
        assertEquals(40, restored.dailyCastXp());
        assertEquals(3, restored.forbiddenPoints());
        assertEquals(41, restored.lastForbiddenCheckDay());
    }

    @Test
    void version2SaveStartsAtLevelOne() {
        CompoundTag v2 = new CompoundTag();
        v2.putDouble("current_mana", 6.0);
        v2.putInt("data_version", 2);

        PlayerData data = PlayerData.load(v2);

        assertEquals(1, data.wizardLevel());
        assertEquals(0, data.wizardXp());
        assertEquals(0, data.forbiddenPoints());
        assertEquals(-1, data.lastForbiddenCheckDay());
        assertEquals(PlayerData.CURRENT_DATA_VERSION, data.dataVersion());
    }

    @Test
    void badProgressionValuesAreClamped() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("wizard_level", 0);
        tag.putInt("wizard_xp", -5);
        tag.putInt("forbidden_points", -2);

        PlayerData data = PlayerData.load(tag);

        assertEquals(1, data.wizardLevel());
        assertEquals(0, data.wizardXp());
        assertEquals(0, data.forbiddenPoints());
    }

    @Test
    void levelBonusRaisesTheMaximum() {
        PlayerData data = PlayerData.newPlayer(10.0, 45.0);
        data.setMaxManaBonus(2);
        assertEquals(15.0, data.maxMana(10.0, 3, 45.0));
        assertEquals(14.0, data.maxMana(10.0, 3, 14.0));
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
    void keeperFieldsSurviveSaveAndLoad() {
        PlayerData data = PlayerData.newPlayer(10.0, 45.0);
        data.setKeeper(true, KeeperStage.PORTAL_BUILT);
        data.addRefusedShrine(new BlockPos(1, 64, -3));
        data.setLastPortal(GlobalPos.of(OVERWORLD, new BlockPos(120, 64, -340)));
        data.setShrineBonusClaimed(true);

        PlayerData restored = PlayerData.load(data.save());

        assertTrue(restored.joinedKeeper());
        assertEquals(KeeperStage.PORTAL_BUILT, restored.keeperStage());
        assertEquals(Set.of(new BlockPos(1, 64, -3)), restored.refusedShrines());
        assertEquals(Optional.of(GlobalPos.of(OVERWORLD, new BlockPos(120, 64, -340))), restored.lastPortal());
        assertTrue(restored.shrineBonusClaimed());
    }

    @Test
    void versionThreeSaveLoadsWithoutKeeperProgress() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("data_version", 3);
        tag.putInt("wizard_level", 4);

        PlayerData data = PlayerData.load(tag);

        assertEquals(PlayerData.CURRENT_DATA_VERSION, data.dataVersion());
        assertEquals(4, data.wizardLevel());
        assertFalse(data.joinedKeeper());
        assertEquals(KeeperStage.FIRST_MEETING, data.keeperStage());
        assertTrue(data.refusedShrines().isEmpty());
        assertTrue(data.lastPortal().isEmpty());
        assertFalse(data.shrineBonusClaimed());
    }

    @Test
    void unknownKeeperStageFallsBackToFirstMeeting() {
        CompoundTag tag = new CompoundTag();
        tag.putString("keeper_stage", "dancing");
        assertEquals(KeeperStage.FIRST_MEETING, PlayerData.load(tag).keeperStage());
    }

    @Test
    void pocketSurvivesSaveAndLoad() {
        PlayerData original = PlayerData.load(new CompoundTag());
        CompoundTag item = new CompoundTag();
        item.putString("id", "minecraft:stone");
        item.putByte("Slot", (byte) 3);
        ListTag pocket = new ListTag();
        pocket.add(item);
        original.setPocket(pocket);

        PlayerData restored = PlayerData.load(original.save());

        assertEquals(pocket, restored.pocket());
    }

    @Test
    void version4SaveHasAnEmptyPocket() {
        CompoundTag v4 = new CompoundTag();
        v4.putInt("data_version", 4);
        PlayerData data = PlayerData.load(v4);
        assertTrue(data.pocket().isEmpty());
        assertEquals(PlayerData.CURRENT_DATA_VERSION, data.dataVersion());
    }

    @Test
    void questsAndDiscoveriesSurviveSaveAndLoad() {
        PlayerData original = PlayerData.load(new CompoundTag());
        original.setQuest(com.magicboom.spell.SpellSchool.ARCANUM,
                new com.magicboom.quest.QuestProgress(com.magicboom.quest.QuestStage.ENTRY, 7, 0));
        assertTrue(original.discover(com.magicboom.spell.SpellSchool.ARCANUM));
        assertFalse(original.discover(com.magicboom.spell.SpellSchool.ARCANUM));

        PlayerData restored = PlayerData.load(original.save());

        assertEquals(new com.magicboom.quest.QuestProgress(com.magicboom.quest.QuestStage.ENTRY, 7, 0),
                restored.quest(com.magicboom.spell.SpellSchool.ARCANUM));
        assertEquals(com.magicboom.quest.QuestProgress.NOT_STARTED, restored.quest(com.magicboom.spell.SpellSchool.IGNIS));
        assertTrue(restored.hasDiscovered(com.magicboom.spell.SpellSchool.ARCANUM));
        assertFalse(restored.hasDiscovered(com.magicboom.spell.SpellSchool.IGNIS));
    }

    @Test
    void version5SaveHasNoQuests() {
        CompoundTag v5 = new CompoundTag();
        v5.putInt("data_version", 5);
        PlayerData data = PlayerData.load(v5);
        assertEquals(com.magicboom.quest.QuestProgress.NOT_STARTED, data.quest(com.magicboom.spell.SpellSchool.ARCANUM));
        assertFalse(data.hasDiscovered(com.magicboom.spell.SpellSchool.ARCANUM));
        assertEquals(PlayerData.CURRENT_DATA_VERSION, data.dataVersion());
    }

    @Test
    void bossKillsAreasAndVaultsSurviveSaveAndLoad() {
        PlayerData original = PlayerData.newPlayer(10.0, 40.0);
        assertTrue(original.addBossKill(MagicBoom.id("aetheron")));
        assertFalse(original.addBossKill(MagicBoom.id("aetheron")));
        assertTrue(original.addClearedArea("arena_arcanum"));
        assertFalse(original.addClearedArea("arena_arcanum"));
        assertTrue(original.openVault(com.magicboom.spell.SpellSchool.ARCANUM));
        assertFalse(original.openVault(com.magicboom.spell.SpellSchool.ARCANUM));

        PlayerData restored = PlayerData.load(original.save());

        assertEquals(Set.of(MagicBoom.id("aetheron")), restored.bossKills());
        assertEquals(Set.of("arena_arcanum"), restored.clearedAreas());
        assertTrue(restored.hasOpenedVault(com.magicboom.spell.SpellSchool.ARCANUM));
        assertFalse(restored.hasOpenedVault(com.magicboom.spell.SpellSchool.IGNIS));
    }

    @Test
    void version6SaveHasNoBossKillsAreasOrVaults() {
        CompoundTag v6 = new CompoundTag();
        v6.putInt("data_version", 6);
        PlayerData data = PlayerData.load(v6);
        assertTrue(data.bossKills().isEmpty());
        assertTrue(data.clearedAreas().isEmpty());
        assertFalse(data.hasOpenedVault(com.magicboom.spell.SpellSchool.ARCANUM));
        assertEquals(7, data.dataVersion());
    }

    @Test
    void emptyTagUsesDefaults() {
        PlayerData data = PlayerData.load(new CompoundTag());
        assertEquals(0.0, data.currentMana());
        assertEquals(0, data.maxManaBonus());
        assertEquals(PlayerData.CURRENT_DATA_VERSION, data.dataVersion());
    }
}
