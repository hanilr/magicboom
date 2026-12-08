package com.magicboom.config;

import com.magicboom.MagicBoom;
import com.magicboom.mana.ManaRegen;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.magicboom.progression.ProgressionConfig;
import com.magicboom.progression.WizardLevels;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

/**
 * Global values that are not tied to a single spell. Everything here is read from
 * {@code config/magicboom-server.json}; nothing is duplicated in the spell JSON.
 *
 * <p>Per-spell numbers (mana cost, cooldown, damage, range, duration, radius, forbidden points)
 * stay in {@code data/magicboom/spells/} and are tuned with datapacks.
 *
 * @param disabledSpells spells that can never be cast on this server, whatever the casting path
 * @param progression    wizard levels (the mistype damage per level replaced the single
 *                       mistype_damage value of v0.1), XP values, and forbidden fight tiers
 * @param wandDurability     durability points of a new wand, and the most a repair restores
 * @param wandFailedCastsMin fewest failed casts that cost a wand one point (rolled per wand)
 * @param wandFailedCastsMax most failed casts that cost a wand one point
 * @param offhandBookBonuses extra power share an offhand spell book gives a wand cast, by book id;
 *                           a book that is not listed gives nothing
 * @param spellBlockDamage   whether spells may break blocks ({@code docs/balance.md} section 6)
 */
public record ServerConfig(
        double baseMaxMana,
        double manaRegenPerSecond,
        double overchargeDrainPerSecond,
        double maxManaCap,
        List<ResourceLocation> disabledSpells,
        int wandDurability,
        int wandFailedCastsMin,
        int wandFailedCastsMax,
        Map<ResourceLocation, Double> offhandBookBonuses,
        ProgressionConfig progression,
        boolean spellBlockDamage,
        ForbiddenArmorConfig forbiddenArmor,
        double manaRegenDelaySeconds
) {
    /** The shape before the forbidden armor group, with its defaults. */
    public ServerConfig(double baseMaxMana, double manaRegenPerSecond, double overchargeDrainPerSecond, double maxManaCap,
                        List<ResourceLocation> disabledSpells, int wandDurability, int wandFailedCastsMin, int wandFailedCastsMax,
                        Map<ResourceLocation, Double> offhandBookBonuses, ProgressionConfig progression, boolean spellBlockDamage) {
        this(baseMaxMana, manaRegenPerSecond, overchargeDrainPerSecond, maxManaCap, disabledSpells, wandDurability, wandFailedCastsMin,
                wandFailedCastsMax, offhandBookBonuses, progression, spellBlockDamage, ForbiddenArmorConfig.DEFAULTS, 1.0);
    }

    /**
     * Offhand book bonuses from {@code docs/design.md} section 3.
     */
    private static final Map<ResourceLocation, Double> DEFAULT_BOOK_BONUSES = Map.of(
            MagicBoom.id("coal_spell_book"), 0.0,
            MagicBoom.id("iron_spell_book"), 0.05,
            MagicBoom.id("gold_spell_book"), 0.10,
            MagicBoom.id("diamond_spell_book"), 0.15,
            MagicBoom.id("netherite_spell_book"), 0.20);

    /**
     * Values used when the file is missing or a field is absent. The defaults match
     * {@code docs/design.md} sections 1, 3, and 4, {@code docs/balance.md} sections 2 and 3, and
     * {@code docs/tech.md} section 5.
     */
    public static final ServerConfig DEFAULTS = new ServerConfig(10.0, 1.0, 0.2, 45.0, List.of(),
            3, 4, 6, DEFAULT_BOOK_BONUSES, ProgressionConfig.DEFAULTS, true, ForbiddenArmorConfig.DEFAULTS, 1.0);

    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/config");

    public static final Codec<ServerConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            // fieldOf plus orElse decodes a missing key as the default but still writes every key,
            // so the generated file is self-documenting. A key with a value of the wrong type also
            // falls back to its default, and the problem is logged instead of passing silently.
            Codec.DOUBLE.fieldOf("base_max_mana").orElse(ServerConfig::logInvalidField, DEFAULTS.baseMaxMana())
                    .forGetter(ServerConfig::baseMaxMana),
            Codec.DOUBLE.fieldOf("mana_regen_per_second").orElse(ServerConfig::logInvalidField, DEFAULTS.manaRegenPerSecond())
                    .forGetter(ServerConfig::manaRegenPerSecond),
            Codec.DOUBLE.fieldOf("overcharge_drain_per_second").orElse(ServerConfig::logInvalidField, DEFAULTS.overchargeDrainPerSecond())
                    .forGetter(ServerConfig::overchargeDrainPerSecond),
            Codec.DOUBLE.fieldOf("max_mana_cap").orElse(ServerConfig::logInvalidField, DEFAULTS.maxManaCap())
                    .forGetter(ServerConfig::maxManaCap),
            ResourceLocation.CODEC.listOf().fieldOf("disabled_spells")
                    .orElse(ServerConfig::logInvalidField, DEFAULTS.disabledSpells())
                    .forGetter(ServerConfig::disabledSpells),
            Codec.INT.fieldOf("wand_durability").orElse(ServerConfig::logInvalidField, DEFAULTS.wandDurability())
                    .forGetter(ServerConfig::wandDurability),
            Codec.INT.fieldOf("wand_failed_casts_min").orElse(ServerConfig::logInvalidField, DEFAULTS.wandFailedCastsMin())
                    .forGetter(ServerConfig::wandFailedCastsMin),
            Codec.INT.fieldOf("wand_failed_casts_max").orElse(ServerConfig::logInvalidField, DEFAULTS.wandFailedCastsMax())
                    .forGetter(ServerConfig::wandFailedCastsMax),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.DOUBLE).fieldOf("offhand_book_bonus")
                    .orElse(ServerConfig::logInvalidField, DEFAULTS.offhandBookBonuses())
                    .forGetter(ServerConfig::offhandBookBonuses),
            ProgressionConfig.MAP_CODEC.forGetter(ServerConfig::progression),
            Codec.BOOL.fieldOf("spell_block_damage").orElse(ServerConfig::logInvalidField, DEFAULTS.spellBlockDamage())
                    .forGetter(ServerConfig::spellBlockDamage),
            ForbiddenArmorConfig.CODEC.fieldOf("forbidden_armor").orElse(ServerConfig::logInvalidField, ForbiddenArmorConfig.DEFAULTS)
                    .forGetter(ServerConfig::forbiddenArmor),
            Codec.DOUBLE.fieldOf("mana_regen_delay_seconds").orElse(ServerConfig::logInvalidField, 1.0)
                    .forGetter(ServerConfig::manaRegenDelaySeconds)
    ).apply(instance, ServerConfig::new));

    /**
     * A config with the default wand and progression settings; the mana and casting values as given.
     */
    public ServerConfig(double baseMaxMana, double manaRegenPerSecond, double overchargeDrainPerSecond,
                        double maxManaCap, List<ResourceLocation> disabledSpells) {
        this(baseMaxMana, manaRegenPerSecond, overchargeDrainPerSecond, maxManaCap, disabledSpells,
                3, 4, 6, DEFAULT_BOOK_BONUSES, ProgressionConfig.DEFAULTS, true, ForbiddenArmorConfig.DEFAULTS, 1.0);
    }

    public ServerConfig {
        if (baseMaxMana < 0.0) {
            throw new IllegalArgumentException("base_max_mana must not be negative: " + baseMaxMana);
        }
        if (manaRegenPerSecond < 0.0) {
            throw new IllegalArgumentException("mana_regen_per_second must not be negative: " + manaRegenPerSecond);
        }
        if (overchargeDrainPerSecond < 0.0) {
            throw new IllegalArgumentException(
                    "overcharge_drain_per_second must not be negative: " + overchargeDrainPerSecond);
        }
        if (maxManaCap < 0.0) {
            throw new IllegalArgumentException("max_mana_cap must not be negative: " + maxManaCap);
        }
        if (maxManaCap < baseMaxMana) {
            throw new IllegalArgumentException(
                    "max_mana_cap (" + maxManaCap + ") must not be below base_max_mana (" + baseMaxMana + ")");
        }
        if (wandDurability < 1) {
            throw new IllegalArgumentException("wand_durability must be at least 1: " + wandDurability);
        }
        if (wandFailedCastsMin < 1 || wandFailedCastsMax < wandFailedCastsMin) {
            throw new IllegalArgumentException("wand_failed_casts_min (" + wandFailedCastsMin
                    + ") must be at least 1 and not above wand_failed_casts_max (" + wandFailedCastsMax + ")");
        }
        if (offhandBookBonuses.values().stream().anyMatch(bonus -> bonus < 0.0)) {
            throw new IllegalArgumentException("offhand_book_bonus values must not be negative: " + offhandBookBonuses);
        }
        disabledSpells = List.copyOf(disabledSpells);
        offhandBookBonuses = Map.copyOf(offhandBookBonuses);
    }

    /**
     * The level table row for a wizard level, clamped into the table.
     */
    public WizardLevels.Row levelRow(int level) {
        return WizardLevels.row(level, progression.wizardLevels());
    }

    public int levelCap() {
        return progression.wizardLevels().size();
    }

    public int xpCast() {
        return progression.xpCast();
    }

    public int xpSpellKill() {
        return progression.xpSpellKill();
    }

    public int xpLearn() {
        return progression.xpLearn();
    }

    public int xpForbiddenWin() {
        return progression.xpForbiddenWin();
    }

    public int xpQuest() {
        return progression.xpQuest();
    }

    public int xpDiscoverSchool() {
        return progression.xpDiscoverSchool();
    }

    public int dailyCastXpCap() {
        return progression.dailyCastXpCap();
    }

    public int dailyKillXpCap() {
        return progression.dailyKillXpCap();
    }

    public List<Integer> forbiddenFightTiers() {
        return progression.forbiddenFightTiers();
    }

    public int schoolDiscoveryMaxMana() {
        return progression.schoolDiscoveryMaxMana();
    }

    public double uniformPieceManaDiscount() {
        return progression.uniformPieceManaDiscount();
    }

    public int uniformSetMaxMana() {
        return progression.uniformSetMaxMana();
    }

    public double uniformPiecePowerBonus() {
        return progression.uniformPiecePowerBonus();
    }

    /**
     * The extra power share the given book gives a wand cast from the offhand; 0 when unlisted.
     */
    public double offhandBookBonus(ResourceLocation bookId) {
        return offhandBookBonuses.getOrDefault(bookId, 0.0);
    }

    /**
     * Returns whether the server owner turned the spell off.
     */
    public boolean isDisabled(ResourceLocation spellId) {
        return disabledSpells.contains(spellId);
    }

    private static void logInvalidField(String message) {
        LOGGER.error("Invalid server config value, using its default: {}", message);
    }

    /**
     * Builds the regeneration rules from this config.
     */
    public ManaRegen manaRegen() {
        return new ManaRegen(manaRegenPerSecond, overchargeDrainPerSecond);
    }
}
