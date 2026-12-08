package com.magicboom.progression;

import com.magicboom.MagicBoom;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * The progression part of the server config ({@code docs/tech.md} section 5): the wizard level
 * table, the XP each activity gives, the daily cap on cast XP, and the forbidden point thresholds of
 * the four fight tiers. Its keys sit flat in {@code magicboom-server.json} beside the others.
 *
 * @param wizardLevels       one row per level; the level cap is the number of rows
 * @param xpCast             XP for a successful cast
 * @param xpSpellKill        XP for killing a mob with a spell
 * @param xpLearn            XP for learning a new spell from a source that grants it
 * @param xpForbiddenWin     XP for winning the daily forbidden fight
 * @param xpQuest            XP for completing a quest
 * @param xpDiscoverSchool   XP for discovering a school of magic
 * @param dailyCastXpCap     most cast XP a player earns in one in-game day
 * @param dailyKillXpCap     most spell kill XP a player earns in one in-game day
 * @param forbiddenFightTiers forbidden points at which tiers 1, 2, 3, ... start, ascending
 * @param schoolDiscoveryMaxMana max mana a player gains the first time they enter a school's tower
 * @param uniformPieceManaDiscount share of an Arcanum spell's mana cost each worn Arcanum uniform
 *                                 piece takes off
 * @param uniformSetMaxMana  max mana the full Arcanum uniform gives while all four pieces are worn
 * @param uniformPiecePowerBonus share of an Ignis spell's power each worn Ignis uniform piece adds
 */
public record ProgressionConfig(
        List<WizardLevels.Row> wizardLevels,
        int xpCast,
        int xpSpellKill,
        int xpLearn,
        int xpForbiddenWin,
        int xpQuest,
        int xpDiscoverSchool,
        int dailyCastXpCap,
        int dailyKillXpCap,
        List<Integer> forbiddenFightTiers,
        int schoolDiscoveryMaxMana,
        double uniformPieceManaDiscount,
        int uniformSetMaxMana,
        double uniformPiecePowerBonus
) {
    /**
     * Defaults from {@code docs/balance.md} sections 2, 3, and 5 and {@code docs/world.md} section 5.
     */
    public static final ProgressionConfig DEFAULTS = new ProgressionConfig(WizardLevels.DEFAULT_TABLE,
            1, 5, 20, 30, 50, 100, 100, 250, List.of(1, 3, 5, 8), 2, 0.02, 1, 0.02);

    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/config");

    // Like the other config keys: a missing or mistyped key falls back to its default, logged.
    public static final MapCodec<ProgressionConfig> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            WizardLevels.Row.CODEC.listOf().fieldOf("wizard_levels").orElse(ProgressionConfig::logInvalidField, DEFAULTS.wizardLevels())
                    .forGetter(ProgressionConfig::wizardLevels),
            intField("xp_cast", DEFAULTS.xpCast()).forGetter(ProgressionConfig::xpCast),
            intField("xp_spell_kill", DEFAULTS.xpSpellKill()).forGetter(ProgressionConfig::xpSpellKill),
            intField("xp_learn", DEFAULTS.xpLearn()).forGetter(ProgressionConfig::xpLearn),
            intField("xp_forbidden_win", DEFAULTS.xpForbiddenWin()).forGetter(ProgressionConfig::xpForbiddenWin),
            intField("xp_quest", DEFAULTS.xpQuest()).forGetter(ProgressionConfig::xpQuest),
            intField("xp_discover_school", DEFAULTS.xpDiscoverSchool()).forGetter(ProgressionConfig::xpDiscoverSchool),
            intField("daily_cast_xp_cap", DEFAULTS.dailyCastXpCap()).forGetter(ProgressionConfig::dailyCastXpCap),
            intField("daily_kill_xp_cap", DEFAULTS.dailyKillXpCap()).forGetter(ProgressionConfig::dailyKillXpCap),
            Codec.INT.listOf().fieldOf("forbidden_fight_tiers").orElse(ProgressionConfig::logInvalidField, DEFAULTS.forbiddenFightTiers())
                    .forGetter(ProgressionConfig::forbiddenFightTiers),
            intField("school_discovery_max_mana", DEFAULTS.schoolDiscoveryMaxMana()).forGetter(ProgressionConfig::schoolDiscoveryMaxMana),
            Codec.DOUBLE.fieldOf("uniform_piece_mana_discount").orElse(ProgressionConfig::logInvalidField, DEFAULTS.uniformPieceManaDiscount())
                    .forGetter(ProgressionConfig::uniformPieceManaDiscount),
            intField("uniform_set_max_mana", DEFAULTS.uniformSetMaxMana()).forGetter(ProgressionConfig::uniformSetMaxMana),
            Codec.DOUBLE.fieldOf("uniform_piece_power_bonus").orElse(ProgressionConfig::logInvalidField, DEFAULTS.uniformPiecePowerBonus())
                    .forGetter(ProgressionConfig::uniformPiecePowerBonus)
    ).apply(instance, ProgressionConfig::new));

    public ProgressionConfig {
        if (wizardLevels.isEmpty()) {
            throw new IllegalArgumentException("wizard_levels must have at least one row");
        }
        for (WizardLevels.Row row : wizardLevels) {
            if (row.xpToNext() <= 0 || row.maxManaBonus() < 0 || row.mistypeDamage() < 0.0) {
                throw new IllegalArgumentException("wizard_levels rows need xp_to_next > 0 and no negative values: " + row);
            }
        }
        if (xpCast < 0 || xpSpellKill < 0 || xpLearn < 0 || xpForbiddenWin < 0 || xpQuest < 0 || xpDiscoverSchool < 0
                || dailyCastXpCap < 0 || dailyKillXpCap < 0) {
            throw new IllegalArgumentException("XP values and daily XP caps must not be negative");
        }
        for (int i = 0; i < forbiddenFightTiers.size(); i++) {
            if (forbiddenFightTiers.get(i) < 1 || i > 0 && forbiddenFightTiers.get(i) <= forbiddenFightTiers.get(i - 1)) {
                throw new IllegalArgumentException("forbidden_fight_tiers must be positive and ascending: " + forbiddenFightTiers);
            }
        }
        if (schoolDiscoveryMaxMana < 0 || uniformSetMaxMana < 0 || uniformPieceManaDiscount < 0.0 || uniformPieceManaDiscount > 0.25
                || uniformPiecePowerBonus < 0.0 || uniformPiecePowerBonus > 0.25) {
            throw new IllegalArgumentException("school_discovery_max_mana and uniform_set_max_mana must not be negative, "
                    + "and uniform_piece_mana_discount and uniform_piece_power_bonus must be 0 to 0.25");
        }
        wizardLevels = List.copyOf(wizardLevels);
        forbiddenFightTiers = List.copyOf(forbiddenFightTiers);
    }

    private static MapCodec<Integer> intField(String name, int fallback) {
        return Codec.INT.fieldOf(name).orElse(ProgressionConfig::logInvalidField, fallback);
    }

    private static void logInvalidField(String message) {
        LOGGER.error("Invalid server config value, using its default: {}", message);
    }
}
