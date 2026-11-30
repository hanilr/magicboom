package com.magicboom.config;

import com.magicboom.MagicBoom;
import com.magicboom.mana.ManaRegen;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
 * @param mistypeDamage  damage a player takes for an unknown incantation; the wizard level 1 value
 *                       until wizard levels arrive in v0.2
 * @param wandDurability     durability points of a new wand, and the most a repair restores
 * @param wandFailedCastsMin fewest failed casts that cost a wand one point (rolled per wand)
 * @param wandFailedCastsMax most failed casts that cost a wand one point
 * @param offhandBookBonuses extra power share an offhand spell book gives a wand cast, by book id;
 *                           a book that is not listed gives nothing
 */
public record ServerConfig(
        double baseMaxMana,
        double manaRegenPerSecond,
        double overchargeDrainPerSecond,
        double maxManaCap,
        List<ResourceLocation> disabledSpells,
        double mistypeDamage,
        int wandDurability,
        int wandFailedCastsMin,
        int wandFailedCastsMax,
        Map<ResourceLocation, Double> offhandBookBonuses
) {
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
     * {@code docs/design.md} sections 1, 3, and 4 and {@code docs/tech.md} section 5.
     */
    public static final ServerConfig DEFAULTS = new ServerConfig(10.0, 1.0, 0.2, 45.0, List.of(), 1.0,
            3, 4, 6, DEFAULT_BOOK_BONUSES);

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
            Codec.DOUBLE.fieldOf("mistype_damage").orElse(ServerConfig::logInvalidField, DEFAULTS.mistypeDamage())
                    .forGetter(ServerConfig::mistypeDamage),
            Codec.INT.fieldOf("wand_durability").orElse(ServerConfig::logInvalidField, DEFAULTS.wandDurability())
                    .forGetter(ServerConfig::wandDurability),
            Codec.INT.fieldOf("wand_failed_casts_min").orElse(ServerConfig::logInvalidField, DEFAULTS.wandFailedCastsMin())
                    .forGetter(ServerConfig::wandFailedCastsMin),
            Codec.INT.fieldOf("wand_failed_casts_max").orElse(ServerConfig::logInvalidField, DEFAULTS.wandFailedCastsMax())
                    .forGetter(ServerConfig::wandFailedCastsMax),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.DOUBLE).fieldOf("offhand_book_bonus")
                    .orElse(ServerConfig::logInvalidField, DEFAULTS.offhandBookBonuses())
                    .forGetter(ServerConfig::offhandBookBonuses)
    ).apply(instance, ServerConfig::new));

    /**
     * A config with the default wand settings; the mana and casting values as given.
     */
    public ServerConfig(double baseMaxMana, double manaRegenPerSecond, double overchargeDrainPerSecond,
                        double maxManaCap, List<ResourceLocation> disabledSpells, double mistypeDamage) {
        this(baseMaxMana, manaRegenPerSecond, overchargeDrainPerSecond, maxManaCap, disabledSpells, mistypeDamage,
                3, 4, 6, DEFAULT_BOOK_BONUSES);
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
        if (mistypeDamage < 0.0) {
            throw new IllegalArgumentException("mistype_damage must not be negative: " + mistypeDamage);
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
