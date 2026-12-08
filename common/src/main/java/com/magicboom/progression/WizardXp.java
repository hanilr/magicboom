package com.magicboom.progression;

import com.magicboom.config.ServerConfig;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.mana.ManaService;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.network.WizardLevelSyncPayload;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Applies wizard XP to a player ({@code docs/balance.md} section 2): saves the new level and XP,
 * raises the maximum mana on a level-up, tells the player, and keeps the client's level display
 * current. The rules themselves are in {@link WizardLevels}.
 */
public final class WizardXp {
    // An in-game day is 24000 ticks of overworld day time; sleeping moves day time forward.
    private static final long TICKS_PER_DAY = 24000L;

    private WizardXp() {
    }

    /**
     * Sends the level to every player as they join.
     */
    public static void init() {
        PlayerEvent.PLAYER_JOIN.register(WizardXp::sync);
    }

    /**
     * Adds XP and returns how many levels it crossed.
     */
    public static int grant(ServerPlayer player, int amount) {
        if (amount <= 0) {
            return 0;
        }
        ServerConfig config = ServerConfigLoader.get();
        PlayerData data = PlayerDataStore.get(player.serverLevel(), player.getUUID());
        WizardLevels.Result result = WizardLevels.add(data.wizardLevel(), data.wizardXp(), amount,
                config.progression().wizardLevels());
        PlayerDataStore.setWizard(player.serverLevel(), player.getUUID(), result.level(), result.xp());
        if (result.levelsGained() > 0) {
            ManaService.refreshMax(player);
            player.sendSystemMessage(Component.translatable("message.magicboom.level_up", result.level()));
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.75F, 1.0F);
        }
        sync(player);
        return result.levelsGained();
    }

    /**
     * Sets the level directly (operator command), with no XP toward the next one.
     */
    public static void setLevel(ServerPlayer player, int level) {
        int capped = Math.clamp(level, 1, ServerConfigLoader.get().levelCap());
        PlayerDataStore.setWizard(player.serverLevel(), player.getUUID(), capped, 0);
        ManaService.refreshMax(player);
        sync(player);
    }

    /**
     * Gives the XP for a successful cast, up to the daily cap. The day is the overworld's, so the
     * Regnum, which has no day cycle, still follows it ({@code docs/balance.md} section 3).
     */
    public static void castSucceeded(ServerPlayer player) {
        ServerConfig config = ServerConfigLoader.get();
        PlayerData data = PlayerDataStore.get(player.serverLevel(), player.getUUID());
        long day = currentDay(player);
        int earned = data.dailyCastXpDay() == day ? data.dailyCastXp() : 0;
        int given = Math.min(config.xpCast(), config.dailyCastXpCap() - earned);
        if (given <= 0) {
            return;
        }
        PlayerDataStore.setDailyCastXp(player.serverLevel(), player.getUUID(), day, earned + given);
        grant(player, given);
    }

    /**
     * Gives the XP for a spell kill, up to its own daily cap.
     */
    public static void spellKill(ServerPlayer player) {
        ServerConfig config = ServerConfigLoader.get();
        long day = currentDay(player);
        int earned = PlayerDataStore.get(player.serverLevel(), player.getUUID()).dailyKillXp(day);
        int given = Math.min(config.xpSpellKill(), config.dailyKillXpCap() - earned);
        if (given <= 0) {
            return;
        }
        PlayerDataStore.setDailyKillXp(player.serverLevel(), player.getUUID(), day, earned + given);
        grant(player, given);
    }

    /**
     * The current in-game day number on overworld time.
     */
    public static long currentDay(ServerPlayer player) {
        return player.server.overworld().getDayTime() / TICKS_PER_DAY;
    }

    /**
     * Sends the player's level, XP, and the XP the next level needs (0 at the cap).
     */
    public static void sync(ServerPlayer player) {
        ServerConfig config = ServerConfigLoader.get();
        PlayerData data = PlayerDataStore.get(player.serverLevel(), player.getUUID());
        int toNext = data.wizardLevel() >= config.levelCap() ? 0 : config.levelRow(data.wizardLevel()).xpToNext();
        MagicBoomNetwork.sendToPlayer(player, new WizardLevelSyncPayload(data.wizardLevel(), data.wizardXp(), toNext));
    }
}
