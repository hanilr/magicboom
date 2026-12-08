package com.magicboom.entity;

/**
 * A school boss's phases and ability schedule ({@code docs/combat.md} section 2), as pure logic:
 * phase 1 from 66% health up uses its first ability every 8 s; phase 2 from 33% alternates the first
 * two; phase 3, enraged, rotates all three every 5 s and attacks 25% faster.
 */
public final class BossPhases {
    /** A phase change takes this long, and the boss cannot be hurt meanwhile (2 s). */
    public static final int PHASE_CHANGE_TICKS = com.magicboom.config.Balance.i("BossPhases.PHASE_CHANGE_TICKS", 40);

    /** Aetheron's three abilities, in phase order. */
    public enum Ability { BARRAGE, SWAP, MIRROR }

    /** Pyraxis's three abilities, in phase order. */
    public enum IgnisAbility { FIRE_NOVA, FLAME_TRAIL, METEOR_RAIN }

    /** Terramach's abilities in phase order: slam first, then the armor joins, then the prison. */
    public enum TerraAbility { GROUND_SLAM, ROCK_ARMOR, ROOT_PRISON }

    /** Zephyros's abilities in phase order: the pull first, then the dash joins, then the wall. */
    public enum AerAbility { TORNADO_PULL, LIGHTNING_DASH, WIND_WALL }

    /** Solara's abilities in phase order: spears first, then the healing pulse joins, then the flash. */
    public enum LumenAbility { LIGHT_SPEARS, HEALING_PULSE, BLINDING_FLASH }

    /** Tenebris's abilities in phase order: the step first, then the fear joins, then the drain. */
    public enum UmbraAbility { SHADOW_STEP, FEAR_AURA, LIFE_DRAIN }

    private BossPhases() {
    }

    /** The phase for the boss's health: 1, 2, or 3. */
    public static int phase(float health, float max) {
        float share = health / max;
        if (share >= 0.66F) {
            return 1;
        }
        return share >= 0.33F ? 2 : 3;
    }

    /** The ability used the {@code count}-th time (from 0) in a phase. */
    public static Ability abilityFor(int phase, int count) {
        return abilityFor(Ability.values(), phase, count);
    }

    /** Pyraxis's ability used the {@code count}-th time (from 0) in a phase. */
    public static IgnisAbility ignisAbilityFor(int phase, int count) {
        return abilityFor(IgnisAbility.values(), phase, count);
    }

    /** Picks the {@code count}-th ability for {@code phase} from an ordered ability list. */
    public static UmbraAbility umbraAbilityFor(int phase, int count) {
        return abilityFor(UmbraAbility.values(), phase, count);
    }

    public static LumenAbility lumenAbilityFor(int phase, int count) {
        return abilityFor(LumenAbility.values(), phase, count);
    }

    public static AerAbility aerAbilityFor(int phase, int count) {
        return abilityFor(AerAbility.values(), phase, count);
    }

    public static TerraAbility terraAbilityFor(int phase, int count) {
        return abilityFor(TerraAbility.values(), phase, count);
    }

    public static <T> T abilityFor(T[] all, int phase, int count) {
        int known = Math.max(1, Math.min(phase, all.length));
        return all[Math.floorMod(count, known)];
    }

    /** Ticks between abilities: 8 s, or 5 s in phase 3. */
    public static int abilityInterval(int phase) {
        return phase >= 3 ? 100 : 160;
    }

    /** Ticks between basic attacks: 2 s, 25% faster in phase 3. */
    public static int boltInterval(int phase) {
        return phase >= 3 ? 30 : 40;
    }
}
