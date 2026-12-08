package com.magicboom.quest;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A school's three trials and what they ask and give ({@code docs/world.md} section 5.3,
 * {@code docs/books.md} section 4), and the rules that move a player through them. Pure logic: it
 * works on ids and counts, and the master service does the inventory and world parts.
 *
 * <p>The Arcanum and Ignis chains exist so far (M7b, M8); the other schools come with their towers.
 */
public final class SchoolQuest {
    /** Arcanum's numbers; every other school sets its own (kills, casts, materials) in its chain. */
    /** School creatures to kill in the Trial of Entry. */
    public static final int ENTRY_KILLS = com.magicboom.config.Balance.i("SchoolQuest.ENTRY_KILLS", 10);
    /** Materials to bring for the Trial of Entry. */
    public static final int ENTRY_MATERIALS = com.magicboom.config.Balance.i("SchoolQuest.ENTRY_MATERIALS", 4);
    /** Casts of the basic spell in the Trial of Knowledge. */
    public static final int KNOWLEDGE_CASTS = com.magicboom.config.Balance.i("SchoolQuest.KNOWLEDGE_CASTS", 25);
    /** Materials to bring for the Trial of Knowledge. */
    public static final int KNOWLEDGE_MATERIALS = com.magicboom.config.Balance.i("SchoolQuest.KNOWLEDGE_MATERIALS", 8);

    /**
     * What one trial asks for and gives.
     *
     * @param kills     school creatures to kill (0 when not asked)
     * @param casts     casts of the basic spell (0 when not asked)
     * @param materials school materials to hand over (0 when not asked)
     * @param boss      the boss to defeat, when asked
     * @param spells    the spells it teaches
     * @param items     the items it gives (uniform pieces, the key)
     */
    public record Trial(int kills, int casts, int materials, Optional<ResourceLocation> boss,
                        List<ResourceLocation> spells, List<ResourceLocation> items, int deeds) {
        public Trial(int kills, int casts, int materials, Optional<ResourceLocation> boss,
                     List<ResourceLocation> spells, List<ResourceLocation> items) {
            this(kills, casts, materials, boss, spells, items, 0);
        }
    }

    /**
     * What a school asks besides the boss in its Trial of Mastery (owner decision, 2026-12-06):
     * a deed in the school's own spirit. Arcanum asks none.
     */
    public enum Deed {
        NONE, GATHER_LOGS, BURN_CREATURES, AIRBORNE_KILLS, BANISH_UNDEAD, SHADOW_KILLS
    }

    /** The school's deed. */
    public static Deed deed(SpellSchool school) {
        return switch (school) {
            case TERRA -> Deed.GATHER_LOGS;
            case IGNIS -> Deed.BURN_CREATURES;
            case AER -> Deed.AIRBORNE_KILLS;
            case LUMEN -> Deed.BANISH_UNDEAD;
            case UMBRA -> Deed.SHADOW_KILLS;
            default -> Deed.NONE;
        };
    }

    /** A deed done: counts during the Trial of Mastery, up to what it asks. */
    public static QuestProgress deed(Chain chain, QuestProgress progress) {
        if (progress.stage() != QuestStage.MASTERY) {
            return progress;
        }
        int needed = chain.trial(QuestStage.MASTERY).map(Trial::deeds).orElse(0);
        return new QuestProgress(progress.stage(), progress.kills(), progress.casts(), Math.min(needed, progress.deeds() + 1));
    }

    /**
     * Everything about one school's chain.
     *
     * @param material  the school material its trials ask for
     * @param basicSpell the spell the Trial of Knowledge counts
     * @param mobs      the entity type tag of its creatures, for the Trial of Entry
     */
    public record Chain(SpellSchool school, ResourceLocation material, ResourceLocation basicSpell,
                        ResourceLocation mobs, Map<QuestStage, Trial> trials) {
        public Optional<Trial> trial(QuestStage stage) {
            return Optional.ofNullable(trials.get(stage));
        }
    }

    private static final Chain ARCANUM = new Chain(
            SpellSchool.ARCANUM,
            MagicBoom.id("rune_fragment"),
            MagicBoom.id("bolt"),
            MagicBoom.id("school_mobs/arcanum"),
            Map.of(
                    QuestStage.ENTRY, new Trial(ENTRY_KILLS, 0, ENTRY_MATERIALS, Optional.empty(),
                            ids("bolt", "disarm", "unlock", "blink", "beam", "seeker"),
                            ids("uniform_arcanum_hood")),
                    QuestStage.KNOWLEDGE, new Trial(0, KNOWLEDGE_CASTS, KNOWLEDGE_MATERIALS, Optional.empty(),
                            ids("repair", "ricochet", "swarm", "mark", "confuse", "polymorph"),
                            ids("uniform_arcanum_robe")),
                    QuestStage.MASTERY, new Trial(0, 0, 0, Optional.of(MagicBoom.id("aetheron")),
                            ids("swap", "mirror_ward", "recall", "portal", "pocket", "enchant", "sentry"),
                            ids("uniform_arcanum_leggings", "uniform_arcanum_boots", "school_key_arcanum"))));

    private static final Chain IGNIS = new Chain(
            SpellSchool.IGNIS,
            MagicBoom.id("ember"),
            MagicBoom.id("fire_burst"),
            MagicBoom.id("school_mobs/ignis"),
            Map.of(
                    QuestStage.ENTRY, new Trial(20, 0, 4, Optional.empty(),
                            ids("fire_burst", "thunder"),
                            ids("uniform_ignis_hood")),
                    QuestStage.KNOWLEDGE, new Trial(0, 15, 8, Optional.empty(),
                            ids("nova"),
                            ids("uniform_ignis_robe")),
                    QuestStage.MASTERY, new Trial(0, 0, 0, Optional.of(MagicBoom.id("pyraxis")),
                            ids("chain", "meteor"),
                            ids("uniform_ignis_leggings", "uniform_ignis_boots", "school_key_ignis"), 6)));

    private static final Chain TERRA = new Chain(
            SpellSchool.TERRA,
            MagicBoom.id("living_root"),
            MagicBoom.id("shatter"),
            MagicBoom.id("school_mobs/terra"),
            Map.of(
                    QuestStage.ENTRY, new Trial(8, 0, 6, Optional.empty(),
                            ids("shatter", "venom", "quake"),
                            ids("uniform_terra_hood")),
                    QuestStage.KNOWLEDGE, new Trial(0, 20, 10, Optional.empty(),
                            ids("barrier", "thorns", "lance"),
                            ids("uniform_terra_robe")),
                    QuestStage.MASTERY, new Trial(0, 0, 0, Optional.of(MagicBoom.id("terramach")),
                            ids("crush", "petrify", "familiar"),
                            ids("uniform_terra_leggings", "uniform_terra_boots", "school_key_terra"), 12)));

    private static final Chain AER = new Chain(
            SpellSchool.AER,
            MagicBoom.id("storm_feather"),
            MagicBoom.id("force_push"),
            MagicBoom.id("school_mobs/aer"),
            Map.of(
                    QuestStage.ENTRY, new Trial(14, 0, 3, Optional.empty(),
                            ids("force_push", "levitate", "feather"),
                            ids("uniform_aer_hood")),
                    QuestStage.KNOWLEDGE, new Trial(0, 40, 6, Optional.empty(),
                            ids("frost", "telekinesis", "dash"),
                            ids("uniform_aer_robe")),
                    QuestStage.MASTERY, new Trial(0, 0, 0, Optional.of(MagicBoom.id("zephyros")),
                            ids("water_walk", "whirlwind"),
                            ids("uniform_aer_leggings", "uniform_aer_boots", "school_key_aer"), 5)));

    private static final Chain LUMEN = new Chain(
            SpellSchool.LUMEN,
            MagicBoom.id("light_shard"),
            MagicBoom.id("ward"),
            MagicBoom.id("school_mobs/lumen"),
            Map.of(
                    QuestStage.ENTRY, new Trial(6, 0, 8, Optional.empty(),
                            ids("ward", "mend", "cleanse"),
                            ids("uniform_lumen_hood")),
                    QuestStage.KNOWLEDGE, new Trial(0, 30, 12, Optional.empty(),
                            ids("reveal", "reflect", "night_eye", "dispel"),
                            ids("uniform_lumen_robe")),
                    QuestStage.MASTERY, new Trial(0, 0, 0, Optional.of(MagicBoom.id("solara")),
                            ids("aegis", "sanctuary", "last_stand"),
                            ids("uniform_lumen_leggings", "uniform_lumen_boots", "school_key_lumen"), 8)));

    private static final Chain UMBRA = new Chain(
            SpellSchool.UMBRA,
            MagicBoom.id("umbral_ash"),
            MagicBoom.id("bind"),
            MagicBoom.id("school_mobs/umbra"),
            Map.of(
                    QuestStage.ENTRY, new Trial(12, 0, 10, Optional.empty(),
                            ids("bind", "veil"),
                            ids("uniform_umbra_hood")),
                    QuestStage.KNOWLEDGE, new Trial(0, 35, 14, Optional.empty(),
                            ids("silence", "fear", "sleep"),
                            ids("uniform_umbra_robe")),
                    QuestStage.MASTERY, new Trial(0, 0, 0, Optional.of(MagicBoom.id("tenebris")),
                            ids("blind", "siphon", "spectral_wolf"),
                            ids("uniform_umbra_leggings", "uniform_umbra_boots", "school_key_umbra"), 6)));

    /**
     * Whether the hidden Umbra tower has revealed itself to a player: they have learned at least one
     * spell from every other school (docs/world.md section 5). Takes the schools of the spells the
     * player knows.
     */
    public static boolean umbraUnlocked(java.util.Set<SpellSchool> learnedSchools) {
        return java.util.Arrays.stream(SpellSchool.values())
                .filter(school -> school != SpellSchool.UMBRA)
                .allMatch(learnedSchools::contains);
    }

    private SchoolQuest() {
    }

    private static List<ResourceLocation> ids(String... paths) {
        return java.util.Arrays.stream(paths).map(MagicBoom::id).toList();
    }

    /**
     * The school's chain; empty for a school whose tower does not exist yet.
     */
    public static Optional<Chain> chain(SpellSchool school) {
        return switch (school) {
            case ARCANUM -> Optional.of(ARCANUM);
            case IGNIS -> Optional.of(IGNIS);
            case TERRA -> Optional.of(TERRA);
            case AER -> Optional.of(AER);
            case LUMEN -> Optional.of(LUMEN);
            case UMBRA -> Optional.of(UMBRA);
            default -> Optional.empty();
        };
    }

    /**
     * Meeting the master starts the Trial of Entry; any other stage stays as it is.
     */
    public static QuestProgress meet(QuestProgress progress) {
        return progress.stage() == QuestStage.NONE ? progress.startingAt(QuestStage.ENTRY) : progress;
    }

    /**
     * A school creature killed: counts during the Trial of Entry, up to what it asks.
     */
    public static QuestProgress kill(Chain chain, QuestProgress progress) {
        if (progress.stage() != QuestStage.ENTRY) {
            return progress;
        }
        int needed = chain.trial(QuestStage.ENTRY).map(Trial::kills).orElse(0);
        return new QuestProgress(progress.stage(), Math.min(needed, progress.kills() + 1), progress.casts(), progress.deeds());
    }

    /**
     * The basic spell cast: counts during the Trial of Knowledge, up to what it asks.
     */
    public static QuestProgress cast(Chain chain, QuestProgress progress) {
        if (progress.stage() != QuestStage.KNOWLEDGE) {
            return progress;
        }
        int needed = chain.trial(QuestStage.KNOWLEDGE).map(Trial::casts).orElse(0);
        return new QuestProgress(progress.stage(), progress.kills(), Math.min(needed, progress.casts() + 1), progress.deeds());
    }

    /**
     * Whether the current trial can be turned in: its kills and casts are done, the player holds
     * enough materials, and its boss (if any) has been defeated by them.
     */
    public static boolean ready(Chain chain, QuestProgress progress, int materialsHeld, boolean bossDefeated) {
        Optional<Trial> trial = chain.trial(progress.stage());
        if (trial.isEmpty()) {
            return false;
        }
        Trial t = trial.get();
        return progress.kills() >= t.kills() && progress.casts() >= t.casts() && progress.deeds() >= t.deeds() && materialsHeld >= t.materials()
                && (t.boss().isEmpty() || bossDefeated);
    }

    /**
     * The progress after turning in the current trial: the next stage with fresh counters.
     */
    public static QuestProgress turnIn(QuestProgress progress) {
        return progress.stage().next().map(progress::startingAt).orElse(progress);
    }
}
