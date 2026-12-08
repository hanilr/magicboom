package com.magicboom.data;

import com.magicboom.npc.KeeperStage;
import com.magicboom.quest.QuestProgress;
import com.magicboom.quest.QuestStage;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * One player's persistent Magic Boom state. The mana fields, learned spells, spell cooldowns,
 * wizard level and XP, forbidden points, and the Keeper progress exist so far; later milestones
 * add the rest of the schema described in {@code docs/tech.md} section 2.1.
 *
 * <p>Mutation goes through {@link PlayerDataStore}, which marks the save dirty, so the setters stay
 * package-private.
 */
public final class PlayerData {
    /**
     * Bumped whenever the stored layout changes, so old saves can be migrated on load.
     * Version 2 added {@code learned_spells} and {@code cooldowns}; version 3 added the wizard level,
     * XP, daily cast XP, forbidden points, and the last dawn check; version 4 added the Keeper
     * fields and the last portal; version 5 added the Sinus pocket; version 6 added the school
     * quests and the discovered schools; version 7 added the boss kills, the cleared areas, and
     * the opened vaults.
     */
    public static final int CURRENT_DATA_VERSION = 7;

    private static final String CURRENT_MANA = "current_mana";
    private static final String MAX_MANA_BONUS = "max_mana_bonus";
    private static final String GROWTH_POTIONS_USED = "growth_potions_used";
    private static final String DATA_VERSION = "data_version";
    private static final String LEARNED_SPELLS = "learned_spells";
    private static final String COOLDOWNS = "cooldowns";
    private static final String WIZARD_LEVEL = "wizard_level";
    private static final String WIZARD_XP = "wizard_xp";
    private static final String DAILY_CAST_XP = "daily_cast_xp";
    private static final String DAILY_CAST_XP_DAY = "daily_cast_xp_day";
    private static final String DAILY_KILL_XP = "daily_kill_xp";
    private static final String DAILY_KILL_XP_DAY = "daily_kill_xp_day";
    private static final String FORBIDDEN_POINTS = "forbidden_points";
    private static final String LAST_FORBIDDEN_CHECK_DAY = "last_forbidden_check_day";
    private static final String JOINED_KEEPER = "joined_keeper";
    private static final String KEEPER_STAGE = "keeper_stage";
    private static final String REFUSED_SHRINES = "refused_shrines";
    private static final String LAST_PORTAL = "last_portal";
    private static final String SHRINE_BONUS_CLAIMED = "shrine_bonus_claimed";
    private static final String DARK_LESSON = "dark_lesson";
    private static final String POCKET = "pocket";
    private static final String QUESTS = "quests";
    private static final String DISCOVERED_SCHOOLS = "discovered_schools";
    private static final String BOSS_KILLS = "boss_kills";
    private static final String CLEARED_AREAS = "cleared_areas";
    private static final String OPENED_VAULTS = "opened_vaults";

    private double currentMana;
    private int maxManaBonus;
    private int growthPotionsUsed;
    private int dataVersion = CURRENT_DATA_VERSION;
    private final Set<ResourceLocation> learnedSpells = new LinkedHashSet<>();
    // Spell id to the overworld game time at which its cooldown ends, so cooldowns survive a relog.
    private final Map<ResourceLocation, Long> cooldownEnds = new HashMap<>();
    private int wizardLevel = 1;
    // XP gathered toward the next level; it starts again at 0 after each level-up.
    private int wizardXp;
    // Cast XP earned on dailyCastXpDay, the in-game day the daily cap counts against.
    private int dailyCastXp;
    private long dailyCastXpDay = -1;
    // Spell kill XP, capped per in-game day like cast XP, so a mob farm is not endless XP.
    private int dailyKillXp;
    private long dailyKillXpDay = -1;
    private int forbiddenPoints;
    // The in-game day of the last dawn check; -1 before the first one.
    private long lastForbiddenCheckDay = -1;
    private boolean joinedKeeper;
    private KeeperStage keeperStage = KeeperStage.FIRST_MEETING;
    // Shrine ids (template origins) whose Keeper this player refused.
    private final Set<BlockPos> refusedShrines = new LinkedHashSet<>();
    // The shrine portal block the player last entered, where the hub's return gate sends them.
    private GlobalPos lastPortal;
    private boolean shrineBonusClaimed;
    // Whether the Keeper has taught this player the forbidden arts.
    private boolean darkLesson;
    // The Sinus pocket's items, as saved item tags with their slot; encoded and decoded by
    // spell/effect/PocketEffect, which has the registries that items need.
    private ListTag pocket = new ListTag();
    // Quest progress per school; a school missing here has not been started.
    private final Map<SpellSchool, QuestProgress> quests =
            new EnumMap<>(SpellSchool.class);
    // Schools whose tower the player has entered (+2 max mana each, once).
    private final Set<SpellSchool> discoveredSchools =
            EnumSet.noneOf(SpellSchool.class);
    // Bosses the player has helped defeat (entity type ids).
    private final Set<ResourceLocation> bossKills = new LinkedHashSet<>();
    // Arenas the player has cleared at least once (+1 max mana each, once), such as arena_arcanum.
    private final Set<String> clearedAreas = new LinkedHashSet<>();
    // Schools whose vault the player has opened with the school key (once each).
    private final Set<SpellSchool> openedVaults = EnumSet.noneOf(SpellSchool.class);

    /**
     * Creates the data for a player who has never been seen before. A new player starts with a
     * full mana bar, so the first cast does not have to wait for regeneration.
     */
    static PlayerData newPlayer(double baseMax, double cap) {
        PlayerData data = new PlayerData();
        data.currentMana = data.maxMana(baseMax, cap);
        return data;
    }

    public double currentMana() {
        return currentMana;
    }

    void setCurrentMana(double value) {
        this.currentMana = Math.max(0.0, value);
    }

    public int growthPotionsUsed() {
        return growthPotionsUsed;
    }

    void drinkGrowthPotion() {
        growthPotionsUsed++;
    }

    public int maxManaBonus() {
        return maxManaBonus;
    }

    void setMaxManaBonus(int value) {
        this.maxManaBonus = Math.max(0, value);
    }

    public int dataVersion() {
        return dataVersion;
    }

    /**
     * Computes the maximum mana from the configured base value, the bonus stored in this data, and
     * the configured ceiling.
     */
    public double maxMana(double baseMax, double cap) {
        return maxMana(baseMax, 0, cap);
    }

    /**
     * Computes the maximum mana with the wizard level's bonus added ({@code docs/balance.md}
     * section 2), still under the configured ceiling.
     */
    public double maxMana(double baseMax, int levelBonus, double cap) {
        return Math.min(baseMax + maxManaBonus + growthPotionsUsed + levelBonus, cap);
    }

    public int wizardLevel() {
        return wizardLevel;
    }

    public int wizardXp() {
        return wizardXp;
    }

    void setWizard(int level, int xp) {
        this.wizardLevel = Math.max(1, level);
        this.wizardXp = Math.max(0, xp);
    }

    public int dailyCastXp() {
        return dailyCastXp;
    }

    public long dailyCastXpDay() {
        return dailyCastXpDay;
    }

    void setDailyCastXp(long day, int amount) {
        this.dailyCastXpDay = day;
        this.dailyCastXp = Math.max(0, amount);
    }

    public int dailyKillXp(long day) {
        return dailyKillXpDay == day ? dailyKillXp : 0;
    }

    void setDailyKillXp(long day, int amount) {
        this.dailyKillXpDay = day;
        this.dailyKillXp = Math.max(0, amount);
    }

    public int forbiddenPoints() {
        return forbiddenPoints;
    }

    void setForbiddenPoints(int points) {
        this.forbiddenPoints = Math.max(0, points);
    }

    public long lastForbiddenCheckDay() {
        return lastForbiddenCheckDay;
    }

    void setLastForbiddenCheckDay(long day) {
        this.lastForbiddenCheckDay = day;
    }

    public boolean joinedKeeper() {
        return joinedKeeper;
    }

    public KeeperStage keeperStage() {
        return keeperStage;
    }

    void setKeeper(boolean joined, KeeperStage stage) {
        this.joinedKeeper = joined;
        this.keeperStage = stage;
    }

    public Set<BlockPos> refusedShrines() {
        return Collections.unmodifiableSet(refusedShrines);
    }

    void addRefusedShrine(BlockPos shrineId) {
        refusedShrines.add(shrineId.immutable());
    }

    void clearRefusedShrines() {
        refusedShrines.clear();
    }

    public Optional<GlobalPos> lastPortal() {
        return Optional.ofNullable(lastPortal);
    }

    void setLastPortal(GlobalPos pos) {
        this.lastPortal = pos;
    }

    /**
     * The player's progress in a school's quest chain; not started when never met.
     */
    public QuestProgress quest(SpellSchool school) {
        return quests.getOrDefault(school, QuestProgress.NOT_STARTED);
    }

    void setQuest(SpellSchool school, QuestProgress progress) {
        quests.put(school, progress);
    }

    public boolean hasDiscovered(SpellSchool school) {
        return discoveredSchools.contains(school);
    }

    /**
     * Marks the school discovered. Returns whether it was new.
     */
    boolean discover(SpellSchool school) {
        return discoveredSchools.add(school);
    }

    public Set<ResourceLocation> bossKills() {
        return Collections.unmodifiableSet(bossKills);
    }

    /**
     * Records a defeated boss. Returns whether it was the first time.
     */
    boolean addBossKill(ResourceLocation boss) {
        return bossKills.add(boss);
    }

    public Set<String> clearedAreas() {
        return Collections.unmodifiableSet(clearedAreas);
    }

    /**
     * Records a cleared arena. Returns whether it was the first time.
     */
    boolean addClearedArea(String area) {
        return clearedAreas.add(area);
    }

    public boolean hasOpenedVault(SpellSchool school) {
        return openedVaults.contains(school);
    }

    /**
     * Records an opened school vault. Returns whether it was the first time.
     */
    boolean openVault(SpellSchool school) {
        return openedVaults.add(school);
    }

    /**
     * A copy of the saved pocket items (Sinus).
     */
    public ListTag pocket() {
        return pocket.copy();
    }

    void setPocket(ListTag items) {
        this.pocket = items.copy();
    }

    public boolean darkLesson() {
        return darkLesson;
    }

    public void learnDarkLesson() {
        this.darkLesson = true;
    }

    public boolean shrineBonusClaimed() {
        return shrineBonusClaimed;
    }

    void setShrineBonusClaimed(boolean claimed) {
        this.shrineBonusClaimed = claimed;
    }

    public boolean hasLearned(ResourceLocation spellId) {
        return learnedSpells.contains(spellId);
    }

    public Set<ResourceLocation> learnedSpells() {
        return Collections.unmodifiableSet(learnedSpells);
    }

    /**
     * Adds a spell to the learned set. Returns whether the set changed.
     */
    boolean learn(ResourceLocation spellId) {
        return learnedSpells.add(spellId);
    }

    /**
     * Removes a spell from the learned set. Returns whether the set changed.
     */
    boolean forget(ResourceLocation spellId) {
        return learnedSpells.remove(spellId);
    }

    /**
     * Returns the game time at which the spell's cooldown ends, or 0 when it has none.
     */
    public long cooldownEnd(ResourceLocation spellId) {
        return cooldownEnds.getOrDefault(spellId, 0L);
    }

    void setCooldownEnd(ResourceLocation spellId, long gameTime) {
        cooldownEnds.put(spellId, gameTime);
    }

    /**
     * Drops every cooldown that has ended by the given game time, so the stored map stays small.
     */
    void clearExpiredCooldowns(long now) {
        cooldownEnds.values().removeIf(end -> end <= now);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble(CURRENT_MANA, currentMana);
        tag.putInt(MAX_MANA_BONUS, maxManaBonus);
        tag.putInt(GROWTH_POTIONS_USED, growthPotionsUsed);
        tag.putInt(DATA_VERSION, dataVersion);

        ListTag learned = new ListTag();
        learnedSpells.forEach(id -> learned.add(StringTag.valueOf(id.toString())));
        tag.put(LEARNED_SPELLS, learned);

        CompoundTag cooldowns = new CompoundTag();
        cooldownEnds.forEach((id, end) -> cooldowns.putLong(id.toString(), end));
        tag.put(COOLDOWNS, cooldowns);

        tag.putInt(WIZARD_LEVEL, wizardLevel);
        tag.putInt(WIZARD_XP, wizardXp);
        tag.putInt(DAILY_CAST_XP, dailyCastXp);
        tag.putLong(DAILY_CAST_XP_DAY, dailyCastXpDay);
        tag.putInt(DAILY_KILL_XP, dailyKillXp);
        tag.putLong(DAILY_KILL_XP_DAY, dailyKillXpDay);
        tag.putInt(FORBIDDEN_POINTS, forbiddenPoints);
        tag.putLong(LAST_FORBIDDEN_CHECK_DAY, lastForbiddenCheckDay);

        tag.putBoolean(JOINED_KEEPER, joinedKeeper);
        tag.putString(KEEPER_STAGE, keeperStage.serializedName());
        ListTag refused = new ListTag();
        refusedShrines.forEach(pos -> refused.add(LongTag.valueOf(pos.asLong())));
        tag.put(REFUSED_SHRINES, refused);
        if (lastPortal != null) {
            CompoundTag portal = new CompoundTag();
            portal.putString("dimension", lastPortal.dimension().location().toString());
            portal.putLong("pos", lastPortal.pos().asLong());
            tag.put(LAST_PORTAL, portal);
        }
        tag.putBoolean(SHRINE_BONUS_CLAIMED, shrineBonusClaimed);
        tag.putBoolean(DARK_LESSON, darkLesson);
        tag.put(POCKET, pocket.copy());
        CompoundTag questsTag = new CompoundTag();
        quests.forEach((school, progress) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("stage", progress.stage().serializedName());
            entry.putInt("kills", progress.kills());
            entry.putInt("casts", progress.casts());
            entry.putInt("deeds", progress.deeds());
            questsTag.put(school.getSerializedName(), entry);
        });
        tag.put(QUESTS, questsTag);
        ListTag discovered = new ListTag();
        discoveredSchools.forEach(school -> discovered.add(StringTag.valueOf(school.getSerializedName())));
        tag.put(DISCOVERED_SCHOOLS, discovered);
        ListTag bosses = new ListTag();
        bossKills.forEach(id -> bosses.add(StringTag.valueOf(id.toString())));
        tag.put(BOSS_KILLS, bosses);
        ListTag areas = new ListTag();
        clearedAreas.forEach(area -> areas.add(StringTag.valueOf(area)));
        tag.put(CLEARED_AREAS, areas);
        ListTag vaults = new ListTag();
        openedVaults.forEach(school -> vaults.add(StringTag.valueOf(school.getSerializedName())));
        tag.put(OPENED_VAULTS, vaults);
        return tag;
    }

    static PlayerData load(CompoundTag tag) {
        PlayerData data = new PlayerData();
        data.currentMana = Math.max(0.0, tag.getDouble(CURRENT_MANA));
        data.maxManaBonus = Math.max(0, tag.getInt(MAX_MANA_BONUS));
        data.growthPotionsUsed = Math.max(0, tag.getInt(GROWTH_POTIONS_USED));
        data.dataVersion = tag.contains(DATA_VERSION) ? tag.getInt(DATA_VERSION) : CURRENT_DATA_VERSION;

        // Ids that no longer parse can only come from a hand-edited save; they are skipped.
        ListTag learned = tag.getList(LEARNED_SPELLS, Tag.TAG_STRING);
        for (int i = 0; i < learned.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(learned.getString(i));
            if (id != null) {
                data.learnedSpells.add(id);
            }
        }
        CompoundTag cooldowns = tag.getCompound(COOLDOWNS);
        for (String key : cooldowns.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) {
                data.cooldownEnds.put(id, cooldowns.getLong(key));
            }
        }

        // Older saves lack these keys; the defaults (level 1, no XP, no points, never checked) are
        // their migration.
        data.wizardLevel = tag.contains(WIZARD_LEVEL) ? Math.max(1, tag.getInt(WIZARD_LEVEL)) : 1;
        data.wizardXp = Math.max(0, tag.getInt(WIZARD_XP));
        data.dailyCastXp = Math.max(0, tag.getInt(DAILY_CAST_XP));
        data.dailyCastXpDay = tag.contains(DAILY_CAST_XP_DAY) ? tag.getLong(DAILY_CAST_XP_DAY) : -1;
        data.dailyKillXp = Math.max(0, tag.getInt(DAILY_KILL_XP));
        data.dailyKillXpDay = tag.contains(DAILY_KILL_XP_DAY) ? tag.getLong(DAILY_KILL_XP_DAY) : -1;
        data.forbiddenPoints = Math.max(0, tag.getInt(FORBIDDEN_POINTS));
        data.lastForbiddenCheckDay = tag.contains(LAST_FORBIDDEN_CHECK_DAY) ? tag.getLong(LAST_FORBIDDEN_CHECK_DAY) : -1;

        // Version 3 and older saves lack the Keeper fields; not joined, first meeting, and no portal
        // are their migration.
        data.joinedKeeper = tag.getBoolean(JOINED_KEEPER);
        data.keeperStage = KeeperStage.byName(tag.getString(KEEPER_STAGE));
        ListTag refused = tag.getList(REFUSED_SHRINES, Tag.TAG_LONG);
        for (int i = 0; i < refused.size(); i++) {
            data.refusedShrines.add(BlockPos.of(((LongTag) refused.get(i)).getAsLong()));
        }
        CompoundTag portal = tag.getCompound(LAST_PORTAL);
        ResourceLocation portalDimension = ResourceLocation.tryParse(portal.getString("dimension"));
        if (portal.contains("pos") && portalDimension != null) {
            data.lastPortal = GlobalPos.of(ResourceKey.create(Registries.DIMENSION, portalDimension), BlockPos.of(portal.getLong("pos")));
        }
        data.shrineBonusClaimed = tag.getBoolean(SHRINE_BONUS_CLAIMED);
        data.darkLesson = tag.getBoolean(DARK_LESSON);
        // Version 4 and older saves have no pocket; an empty one is their migration.
        data.pocket = tag.getList(POCKET, Tag.TAG_COMPOUND).copy();
        // Version 5 and older saves have no quests and no discovered schools; none is their
        // migration. Unknown school names (a hand-edited save) are skipped.
        CompoundTag questsTag = tag.getCompound(QUESTS);
        for (SpellSchool school : SpellSchool.values()) {
            if (questsTag.contains(school.getSerializedName(), Tag.TAG_COMPOUND)) {
                CompoundTag entry = questsTag.getCompound(school.getSerializedName());
                data.quests.put(school, new QuestProgress(
                        QuestStage.byName(entry.getString("stage")), entry.getInt("kills"), entry.getInt("casts"), entry.getInt("deeds")));
            }
        }
        ListTag discovered = tag.getList(DISCOVERED_SCHOOLS, Tag.TAG_STRING);
        for (int i = 0; i < discovered.size(); i++) {
            for (SpellSchool school : SpellSchool.values()) {
                if (school.getSerializedName().equals(discovered.getString(i))) {
                    data.discoveredSchools.add(school);
                }
            }
        }
        // Version 6 and older saves have no boss kills, cleared areas, or opened vaults; none is
        // their migration.
        ListTag bosses = tag.getList(BOSS_KILLS, Tag.TAG_STRING);
        for (int i = 0; i < bosses.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(bosses.getString(i));
            if (id != null) {
                data.bossKills.add(id);
            }
        }
        ListTag areas = tag.getList(CLEARED_AREAS, Tag.TAG_STRING);
        for (int i = 0; i < areas.size(); i++) {
            data.clearedAreas.add(areas.getString(i));
        }
        ListTag vaults = tag.getList(OPENED_VAULTS, Tag.TAG_STRING);
        for (int i = 0; i < vaults.size(); i++) {
            for (SpellSchool school : SpellSchool.values()) {
                if (school.getSerializedName().equals(vaults.getString(i))) {
                    data.openedVaults.add(school);
                }
            }
        }

        // Version 1 saves have no learned spells or cooldowns, and version 2 saves no progression;
        // the defaults above are their migration, so the data is simply marked as current.
        if (data.dataVersion < CURRENT_DATA_VERSION) {
            data.dataVersion = CURRENT_DATA_VERSION;
        }
        return data;
    }
}
