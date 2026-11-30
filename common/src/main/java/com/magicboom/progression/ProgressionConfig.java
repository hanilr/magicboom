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
 * @param forbiddenFightTiers forbidden points at which tiers 1, 2, 3, ... start, ascending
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
        List<Integer> forbiddenFightTiers
) {
    /**
     * Defaults from {@code docs/balance.md} sections 2 and 3.
     */
    public static final ProgressionConfig DEFAULTS = new ProgressionConfig(WizardLevels.DEFAULT_TABLE,
            1, 5, 20, 30, 50, 100, 100, List.of(1, 3, 5, 8));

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
            Codec.INT.listOf().fieldOf("forbidden_fight_tiers").orElse(ProgressionConfig::logInvalidField, DEFAULTS.forbiddenFightTiers())
                    .forGetter(ProgressionConfig::forbiddenFightTiers)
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
                || dailyCastXpCap < 0) {
            throw new IllegalArgumentException("XP values and daily_cast_xp_cap must not be negative");
        }
        for (int i = 0; i < forbiddenFightTiers.size(); i++) {
            if (forbiddenFightTiers.get(i) < 1 || i > 0 && forbiddenFightTiers.get(i) <= forbiddenFightTiers.get(i - 1)) {
                throw new IllegalArgumentException("forbidden_fight_tiers must be positive and ascending: " + forbiddenFightTiers);
            }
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
