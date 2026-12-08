package com.magicboom.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.magicboom.MagicBoom;
import com.magicboom.mana.ManaRegen;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerConfigTest {
    @Test
    void defaultsSurviveEncodingAndDecoding() {
        JsonElement json = ServerConfig.CODEC.encodeStart(JsonOps.INSTANCE, ServerConfig.DEFAULTS)
                .result()
                .orElseThrow();
        assertEquals(ServerConfig.DEFAULTS, ServerConfig.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow());
    }

    @Test
    void missingFieldsFallBackToDefaults() {
        JsonElement json = JsonParser.parseString("{}");
        assertEquals(ServerConfig.DEFAULTS, ServerConfig.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow());
    }

    @Test
    void everyFieldIsWrittenSoTheFileIsSelfDocumenting() {
        JsonElement json = ServerConfig.CODEC.encodeStart(JsonOps.INSTANCE, ServerConfig.DEFAULTS)
                .result()
                .orElseThrow();
        assertTrue(json.getAsJsonObject().has("base_max_mana"));
        assertTrue(json.getAsJsonObject().has("mana_regen_per_second"));
        assertTrue(json.getAsJsonObject().has("overcharge_drain_per_second"));
        assertTrue(json.getAsJsonObject().has("max_mana_cap"));
        assertTrue(json.getAsJsonObject().has("disabled_spells"));
        assertTrue(json.getAsJsonObject().has("wizard_levels"));
        assertTrue(json.getAsJsonObject().has("xp_cast"));
        assertTrue(json.getAsJsonObject().has("daily_cast_xp_cap"));
        assertTrue(json.getAsJsonObject().has("daily_kill_xp_cap"));
        assertTrue(json.getAsJsonObject().has("forbidden_fight_tiers"));
    }

    @Test
    void valuesAreReadFromTheFile() {
        JsonElement json = JsonParser.parseString("{\"base_max_mana\": 12.0, \"max_mana_cap\": 60.0}");
        ServerConfig config = ServerConfig.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow();
        assertEquals(12.0, config.baseMaxMana());
        assertEquals(60.0, config.maxManaCap());
        assertEquals(ServerConfig.DEFAULTS.manaRegenPerSecond(), config.manaRegenPerSecond());
    }

    @Test
    void manaRegenUsesTheConfiguredRates() {
        ServerConfig config = new ServerConfig(10.0, 2.0, 0.4, 45.0, List.of());
        assertEquals(new ManaRegen(2.0, 0.4), config.manaRegen());
    }

    @Test
    void negativeValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ServerConfig(-1.0, 1.0, 0.2, 45.0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ServerConfig(10.0, -1.0, 0.2, 45.0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ServerConfig(10.0, 1.0, -0.2, 45.0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ServerConfig(10.0, 1.0, 0.2, -45.0, List.of()));
    }

    @Test
    void disabledSpellsAreRead() {
        JsonElement json = JsonParser.parseString("{\"disabled_spells\": [\"magicboom:blink\"]}");
        ServerConfig config = ServerConfig.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow();
        assertTrue(config.isDisabled(MagicBoom.id("blink")));
        assertFalse(config.isDisabled(MagicBoom.id("bolt")));
    }

    @Test
    void mistypeDamageDefaultsToTheLevelOneValue() {
        assertEquals(1.0, ServerConfig.DEFAULTS.levelRow(1).mistypeDamage());
    }

    @Test
    void progressionDefaultsMatchTheBalance() {
        ServerConfig config = ServerConfig.DEFAULTS;
        assertEquals(20, config.levelCap());
        assertEquals(1, config.xpCast());
        assertEquals(5, config.xpSpellKill());
        assertEquals(20, config.xpLearn());
        assertEquals(30, config.xpForbiddenWin());
        assertEquals(50, config.xpQuest());
        assertEquals(100, config.xpDiscoverSchool());
        assertEquals(100, config.dailyCastXpCap());
        assertEquals(List.of(1, 3, 5, 8), config.forbiddenFightTiers());
    }

    @Test
    void negativeMistypeDamageIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new com.magicboom.progression.ProgressionConfig(
                List.of(new com.magicboom.progression.WizardLevels.Row(100, 0, -1.0)), 1, 5, 20, 30, 50, 100, 100, 250, List.of(1, 3, 5, 8), 2, 0.02, 1, 0.02));
    }

    @Test
    void missingKeysAreAddedAndTunedOnesKept() {
        com.google.gson.JsonObject json = new com.google.gson.JsonObject();
        json.addProperty("xp_cast", 7);
        List<String> added = ServerConfigLoader.addMissingKeys(json);
        assertEquals(7, json.get("xp_cast").getAsInt());
        assertEquals(250, json.get("daily_kill_xp_cap").getAsInt());
        assertEquals(false, added.contains("xp_cast"));
    }

    @Test
    void emptyLevelTableIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new com.magicboom.progression.ProgressionConfig(
                List.of(), 1, 5, 20, 30, 50, 100, 100, 250, List.of(1, 3, 5, 8), 2, 0.02, 1, 0.02));
    }

    @Test
    void schoolValuesDefaultToTheDocs() {
        assertEquals(2, ServerConfig.DEFAULTS.schoolDiscoveryMaxMana());
        assertEquals(0.02, ServerConfig.DEFAULTS.uniformPieceManaDiscount());
        assertEquals(1, ServerConfig.DEFAULTS.uniformSetMaxMana());
        assertEquals(0.02, ServerConfig.DEFAULTS.uniformPiecePowerBonus());
    }

    @Test
    void uniformPowerBonusIsBounded() {
        assertThrows(IllegalArgumentException.class, () -> new com.magicboom.progression.ProgressionConfig(
                com.magicboom.progression.ProgressionConfig.DEFAULTS.wizardLevels(), 1, 5, 20, 30, 50, 100, 100, 250, List.of(1, 3, 5, 8),
                2, 0.02, 1, 0.5));
    }

    @Test
    void uniformDiscountIsBounded() {
        assertThrows(IllegalArgumentException.class, () -> new com.magicboom.progression.ProgressionConfig(
                com.magicboom.progression.ProgressionConfig.DEFAULTS.wizardLevels(), 1, 5, 20, 30, 50, 100, 100, 250, List.of(1, 3, 5, 8),
                2, 0.5, 1, 0.02));
    }

    @Test
    void fightTiersMustAscend() {
        assertThrows(IllegalArgumentException.class, () -> new com.magicboom.progression.ProgressionConfig(
                com.magicboom.progression.ProgressionConfig.DEFAULTS.wizardLevels(), 1, 5, 20, 30, 50, 100, 100, 250, List.of(3, 1), 2, 0.02, 1, 0.02));
    }

    @Test
    void anOldMistypeKeyIsIgnored() {
        JsonElement json = JsonParser.parseString("{\"mistype_damage\": 0.5}");
        assertEquals(ServerConfig.DEFAULTS, ServerConfig.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow());
    }

    @Test
    void wandDefaultsMatchTheDesign() {
        ServerConfig config = ServerConfig.DEFAULTS;
        assertEquals(3, config.wandDurability());
        assertEquals(4, config.wandFailedCastsMin());
        assertEquals(6, config.wandFailedCastsMax());
        assertEquals(0.0, config.offhandBookBonus(MagicBoom.id("coal_spell_book")));
        assertEquals(0.05, config.offhandBookBonus(MagicBoom.id("iron_spell_book")));
        assertEquals(0.10, config.offhandBookBonus(MagicBoom.id("gold_spell_book")));
        assertEquals(0.15, config.offhandBookBonus(MagicBoom.id("diamond_spell_book")));
        assertEquals(0.20, config.offhandBookBonus(MagicBoom.id("netherite_spell_book")));
        assertEquals(0.0, config.offhandBookBonus(MagicBoom.id("unknown_book")));
    }

    @Test
    void wandKeysAreWritten() {
        JsonElement json = ServerConfig.CODEC.encodeStart(JsonOps.INSTANCE, ServerConfig.DEFAULTS).result().orElseThrow();
        assertTrue(json.getAsJsonObject().has("wand_durability"));
        assertTrue(json.getAsJsonObject().has("wand_failed_casts_min"));
        assertTrue(json.getAsJsonObject().has("wand_failed_casts_max"));
        assertTrue(json.getAsJsonObject().has("offhand_book_bonus"));
    }

    @Test
    void spellBlockDamageDefaultsOn() {
        assertTrue(ServerConfig.DEFAULTS.spellBlockDamage());
        JsonElement json = ServerConfig.CODEC.encodeStart(JsonOps.INSTANCE, ServerConfig.DEFAULTS).result().orElseThrow();
        assertTrue(json.getAsJsonObject().has("spell_block_damage"));
    }

    @Test
    void failedCastRangeMustBeOrdered() {
        assertThrows(IllegalArgumentException.class, () -> new ServerConfig(10.0, 1.0, 0.2, 45.0, List.of(),
                3, 6, 4, java.util.Map.of(), com.magicboom.progression.ProgressionConfig.DEFAULTS, true));
        assertThrows(IllegalArgumentException.class, () -> new ServerConfig(10.0, 1.0, 0.2, 45.0, List.of(),
                3, 0, 4, java.util.Map.of(), com.magicboom.progression.ProgressionConfig.DEFAULTS, true));
        assertThrows(IllegalArgumentException.class, () -> new ServerConfig(10.0, 1.0, 0.2, 45.0, List.of(),
                0, 4, 6, java.util.Map.of(), com.magicboom.progression.ProgressionConfig.DEFAULTS, true));
    }

    @Test
    void capBelowTheBaseMaximumIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ServerConfig(10.0, 1.0, 0.2, 5.0, List.of()));
    }

    @Test
    void wrongTypeFallsBackToTheDefault() {
        JsonElement json = JsonParser.parseString("{\"base_max_mana\": \"twelve\", \"max_mana_cap\": 60.0}");
        ServerConfig config = ServerConfig.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow();
        assertEquals(ServerConfig.DEFAULTS.baseMaxMana(), config.baseMaxMana());
        assertEquals(60.0, config.maxManaCap());
    }
}
