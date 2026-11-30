package com.magicboom.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * The wizard level rules ({@code docs/balance.md} section 2): how XP turns into levels, and what
 * each level gives. The table itself is server config; this class only reads it, so the rules are
 * unit tested.
 */
public final class WizardLevels {
    /**
     * One level's row.
     *
     * @param xpToNext      XP needed to reach the next level; unused on the last row
     * @param maxManaBonus  maximum mana added on top of {@code base_max_mana}
     * @param mistypeDamage health lost for an unknown incantation at this level
     */
    public record Row(int xpToNext, int maxManaBonus, double mistypeDamage) {
        public static final Codec<Row> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("xp_to_next").forGetter(Row::xpToNext),
                Codec.INT.fieldOf("max_mana_bonus").forGetter(Row::maxManaBonus),
                Codec.DOUBLE.fieldOf("mistype_damage").forGetter(Row::mistypeDamage)
        ).apply(instance, Row::new));
    }

    /**
     * The result of adding XP.
     *
     * @param levelsGained how many levels the grant crossed; 0 when none
     */
    public record Result(int level, int xp, int levelsGained) {
    }

    /**
     * Levels 1-20 from the balance table: XP to next {@code 100 + 50 × (level − 1)}, a mana bonus of
     * half the level rounded down, and mistype damage falling by 0.2 every two levels to 0.2.
     */
    public static final List<Row> DEFAULT_TABLE = defaultTable();

    private static final int DEFAULT_LEVELS = 20;

    private WizardLevels() {
    }

    private static List<Row> defaultTable() {
        List<Row> rows = new ArrayList<>();
        for (int level = 1; level <= DEFAULT_LEVELS; level++) {
            double mistype = Math.max(0.2, Math.round((1.0 - 0.2 * Math.max(0, (level - 1) / 2)) * 10.0) / 10.0);
            rows.add(new Row(100 + 50 * (level - 1), level / 2, mistype));
        }
        return List.copyOf(rows);
    }

    /**
     * The row for a level, clamped into the table.
     */
    public static Row row(int level, List<Row> table) {
        return table.get(Math.clamp(level, 1, table.size()) - 1);
    }

    /**
     * Adds XP to a level and its XP toward the next one. The level never passes the last row; at the
     * cap the XP stays 0.
     */
    public static Result add(int level, int xp, int amount, List<Row> table) {
        int cap = table.size();
        int current = Math.clamp(level, 1, cap);
        if (current >= cap) {
            return new Result(cap, 0, 0);
        }
        long total = (long) Math.max(0, xp) + Math.max(0, amount);
        int gained = 0;
        while (current < cap && total >= row(current, table).xpToNext()) {
            total -= row(current, table).xpToNext();
            current++;
            gained++;
        }
        return new Result(current, current >= cap ? 0 : (int) total, gained);
    }
}
