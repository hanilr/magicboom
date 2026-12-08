package com.magicboom.data;

import com.magicboom.config.ServerConfigLoader;
import com.magicboom.npc.KeeperStage;
import com.magicboom.quest.QuestProgress;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/**
 * Entry point for reading and writing per-player Magic Boom data. Everything lives in a single
 * world-level file stored in the overworld, so any dimension can reach it through the server.
 *
 * <p>Every write goes through this class so the save is marked dirty exactly when the data
 * changes; vanilla then writes it to disk on its normal schedule.
 */
public final class PlayerDataStore {
    private static final String FILE_ID = "magicboom_players";

    // The vanilla data storage takes an optional data fixer type. No vanilla fixer fits this file:
    // a real one such as LEVEL would run level.dat fixes on it after every Minecraft update. The
    // saved file carries its own version instead, so the fixer is left out (null). NeoForge patches
    // the vanilla storage to skip a null fixer, and Fabric API does the same with a mixin.
    private static final SavedData.Factory<PlayerDataFile> FACTORY =
            new SavedData.Factory<>(PlayerDataFile::new, PlayerDataFile::load, (DataFixTypes) null);

    private PlayerDataStore() {
    }

    /**
     * Returns the stored data for a player, creating a new entry with a full mana bar the first
     * time the player is seen. Treat the result as read-only and change values through this class.
     */
    public static PlayerData get(ServerLevel level, UUID playerId) {
        return file(level).get(playerId, ServerConfigLoader.get());
    }

    /**
     * Writes the player's current mana and marks the save dirty.
     */
    public static void setCurrentMana(ServerLevel level, UUID playerId, double value) {
        PlayerDataFile file = file(level);
        file.get(playerId, ServerConfigLoader.get()).setCurrentMana(value);
        file.setDirty();
    }

    /**
     * Writes the player's maximum mana bonus and marks the save dirty.
     */
    public static void drinkGrowthPotion(ServerLevel level, UUID playerId) {
        PlayerDataFile file = file(level);
        file.get(playerId, ServerConfigLoader.get()).drinkGrowthPotion();
        file.setDirty();
    }

    public static void setMaxManaBonus(ServerLevel level, UUID playerId, int value) {
        PlayerDataFile file = file(level);
        file.get(playerId, ServerConfigLoader.get()).setMaxManaBonus(value);
        file.setDirty();
    }

    /**
     * Adds a spell to the player's learned set. Returns whether anything changed; the save is
     * marked dirty only then.
     */
    public static boolean learn(ServerLevel level, UUID playerId, ResourceLocation spellId) {
        PlayerDataFile file = file(level);
        boolean changed = file.get(playerId, ServerConfigLoader.get()).learn(spellId);
        if (changed) {
            file.setDirty();
        }
        return changed;
    }

    /**
     * Removes a spell from the player's learned set. Returns whether anything changed; the save is
     * marked dirty only then.
     */
    public static boolean forget(ServerLevel level, UUID playerId, ResourceLocation spellId) {
        PlayerDataFile file = file(level);
        boolean changed = file.get(playerId, ServerConfigLoader.get()).forget(spellId);
        if (changed) {
            file.setDirty();
        }
        return changed;
    }

    /**
     * Starts a spell cooldown that ends at the given overworld game time and marks the save dirty.
     * Cooldowns that have already ended are dropped at the same time.
     */
    public static void setCooldownEnd(ServerLevel level, UUID playerId, ResourceLocation spellId, long gameTime) {
        PlayerDataFile file = file(level);
        PlayerData data = file.get(playerId, ServerConfigLoader.get());
        data.clearExpiredCooldowns(level.getServer().overworld().getGameTime());
        data.setCooldownEnd(spellId, gameTime);
        file.setDirty();
    }

    /**
     * Writes the player's wizard level and XP toward the next level, and marks the save dirty.
     */
    public static void setWizard(ServerLevel level, UUID playerId, int wizardLevel, int xp) {
        update(level, playerId, data -> data.setWizard(wizardLevel, xp));
    }

    /**
     * Writes the cast XP earned on the given in-game day, and marks the save dirty.
     */
    public static void setDailyCastXp(ServerLevel level, UUID playerId, long day, int amount) {
        update(level, playerId, data -> data.setDailyCastXp(day, amount));
    }

    public static void setDailyKillXp(ServerLevel level, UUID playerId, long day, int amount) {
        update(level, playerId, data -> data.setDailyKillXp(day, amount));
    }

    /**
     * Writes the player's forbidden points (never below 0), and marks the save dirty.
     */
    public static void setForbiddenPoints(ServerLevel level, UUID playerId, int points) {
        update(level, playerId, data -> data.setForbiddenPoints(points));
    }

    /**
     * Writes the in-game day of the player's last dawn check, and marks the save dirty.
     */
    public static void setLastForbiddenCheckDay(ServerLevel level, UUID playerId, long day) {
        update(level, playerId, data -> data.setLastForbiddenCheckDay(day));
    }

    /**
     * Writes whether the player joined the Keeper and how far the dialogue went, and marks the save
     * dirty.
     */
    public static void setKeeper(ServerLevel level, UUID playerId, boolean joined, KeeperStage stage) {
        update(level, playerId, data -> data.setKeeper(joined, stage));
    }

    /**
     * Remembers that the player refused the Keeper of the given shrine, and marks the save dirty.
     */
    /** Marks the Keeper's forbidden lesson as given, and marks the save dirty. */
    public static void learnDarkLesson(ServerLevel level, UUID playerId) {
        update(level, playerId, PlayerData::learnDarkLesson);
    }

    public static void addRefusedShrine(ServerLevel level, UUID playerId, BlockPos shrineId) {
        update(level, playerId, data -> data.addRefusedShrine(shrineId));
    }

    /**
     * Forgets every refusal of the player, and marks the save dirty.
     */
    public static void clearRefusedShrines(ServerLevel level, UUID playerId) {
        update(level, playerId, PlayerData::clearRefusedShrines);
    }

    /**
     * Writes the shrine portal the player last entered, and marks the save dirty.
     */
    public static void setLastPortal(ServerLevel level, UUID playerId, GlobalPos pos) {
        update(level, playerId, data -> data.setLastPortal(pos));
    }

    /**
     * Writes whether the player already received the shrine's max mana bonus, and marks the save
     * dirty.
     */
    public static void setShrineBonusClaimed(ServerLevel level, UUID playerId, boolean claimed) {
        update(level, playerId, data -> data.setShrineBonusClaimed(claimed));
    }

    /**
     * Writes the player's Sinus pocket items (saved item tags), and marks the save dirty.
     */
    public static void setPocket(ServerLevel level, UUID playerId, net.minecraft.nbt.ListTag items) {
        update(level, playerId, data -> data.setPocket(items));
    }

    /**
     * Writes the player's progress in a school's quest chain, and marks the save dirty.
     */
    public static void setQuest(ServerLevel level, UUID playerId, SpellSchool school,
                                QuestProgress progress) {
        update(level, playerId, data -> data.setQuest(school, progress));
    }

    /**
     * Marks a school discovered and marks the save dirty. Returns whether it was new.
     */
    public static boolean discover(ServerLevel level, UUID playerId, SpellSchool school) {
        boolean[] added = new boolean[1];
        update(level, playerId, data -> added[0] = data.discover(school));
        return added[0];
    }

    /**
     * Records a defeated boss and marks the save dirty. Returns whether it was new.
     */
    public static boolean addBossKill(ServerLevel level, UUID playerId, ResourceLocation boss) {
        boolean[] added = new boolean[1];
        update(level, playerId, data -> added[0] = data.addBossKill(boss));
        return added[0];
    }

    /**
     * Records a cleared arena and marks the save dirty. Returns whether it was new.
     */
    public static boolean addClearedArea(ServerLevel level, UUID playerId, String area) {
        boolean[] added = new boolean[1];
        update(level, playerId, data -> added[0] = data.addClearedArea(area));
        return added[0];
    }

    /**
     * Records an opened school vault and marks the save dirty. Returns whether it was new.
     */
    public static boolean openVault(ServerLevel level, UUID playerId, SpellSchool school) {
        boolean[] added = new boolean[1];
        update(level, playerId, data -> added[0] = data.openVault(school));
        return added[0];
    }

    private static void update(ServerLevel level, UUID playerId, java.util.function.Consumer<PlayerData> change) {
        PlayerDataFile file = file(level);
        change.accept(file.get(playerId, ServerConfigLoader.get()));
        file.setDirty();
    }

    /**
     * Replaces all of the player's Magic Boom data with a fresh entry, as if the player had never
     * been seen, and marks the save dirty.
     */
    public static void reset(ServerLevel level, UUID playerId) {
        PlayerDataFile file = file(level);
        file.reset(playerId, ServerConfigLoader.get());
        file.setDirty();
    }

    private static PlayerDataFile file(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, FILE_ID);
    }
}
