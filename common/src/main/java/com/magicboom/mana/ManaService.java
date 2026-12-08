package com.magicboom.mana;

import com.magicboom.config.ServerConfig;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.network.ManaSyncPayload;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import com.magicboom.network.MagicBoomNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps every online player's live mana in memory and moves it between the saved data, the
 * regeneration rules, and the client.
 *
 * <p>Mana changes every tick while it regenerates, so it is written to {@link PlayerDataStore}
 * only when the player leaves, when the world saves, and when the server stops, never every tick
 * ({@code docs/tech.md} section 2.1). Everything runs on the server thread.
 */
public final class ManaService {
    private static final Map<UUID, ManaTracker> TRACKERS = new HashMap<>();

    private ManaService() {
    }

    /**
     * Registers the server events. Called once from mod initialization.
     */
    public static void init() {
        PlayerEvent.PLAYER_JOIN.register(player -> sync(player, tracker(player), player.server.getTickCount()));
        PlayerEvent.PLAYER_QUIT.register(player -> {
            ManaTracker tracker = TRACKERS.remove(player.getUUID());
            if (tracker != null) {
                save(player, tracker);
            }
        });
        TickEvent.SERVER_POST.register(ManaService::tickAll);
        LifecycleEvent.SERVER_LEVEL_SAVE.register(level -> {
            // Every dimension saves; the player file lives with the overworld, so once is enough.
            if (level.dimension() == Level.OVERWORLD) {
                saveAll(level.getServer());
            }
        });
        LifecycleEvent.SERVER_STOPPING.register(ManaService::saveAll);
        // An integrated server can be started again in the same game session; start clean.
        LifecycleEvent.SERVER_STOPPED.register(server -> TRACKERS.clear());
    }

    /**
     * Returns the player's current mana.
     */
    public static ManaPool get(ServerPlayer player) {
        return tracker(player).pool();
    }

    /**
     * Spends mana if the player can afford it. Returns false and changes nothing otherwise.
     */
    public static boolean spend(ServerPlayer player, double cost) {
        ManaTracker tracker = tracker(player);
        // One tick over the delay, so something paid every second never lets a drop back in between.
        double delay = ServerConfigLoader.get().manaRegenDelaySeconds();
        tracker.regenDelay(delay > 0 ? (int) Math.round(delay * ManaRegen.TICKS_PER_SECOND) + 1 : 0);
        return tracker.spend(cost);
    }

    /**
     * Sets the player's current mana. Values above the maximum become overcharge.
     */
    public static void set(ServerPlayer player, double current) {
        ManaTracker tracker = tracker(player);
        tracker.set(tracker.pool().withCurrent(current));
    }

    /**
     * Recomputes the player's maximum from the saved bonus, the wizard level, and the current
     * config, for example after a config reload or a level-up.
     */
    public static void refreshMax(ServerPlayer player) {
        ManaTracker tracker = tracker(player);
        tracker.set(tracker.pool().withMax(maxMana(player)));
    }

    /**
     * Like {@link #refreshMax}, but only touches the pool when the maximum really changed, so a
     * once-a-second check (the worn uniform) sends nothing most of the time.
     */
    public static void refreshMaxIfChanged(ServerPlayer player) {
        if (tracker(player).pool().max() != maxMana(player)) {
            refreshMax(player);
        }
    }

    /**
     * Drops the live value and reads it again from the saved data, after the data was replaced.
     */
    public static void reload(ServerPlayer player) {
        TRACKERS.remove(player.getUUID());
        tracker(player);
    }

    private static ManaTracker tracker(ServerPlayer player) {
        return TRACKERS.computeIfAbsent(player.getUUID(), id -> {
            PlayerData data = PlayerDataStore.get(player.serverLevel(), id);
            return new ManaTracker(new ManaPool(data.currentMana(), maxMana(player)));
        });
    }

    private static double maxMana(ServerPlayer player) {
        ServerConfig config = ServerConfigLoader.get();
        PlayerData data = PlayerDataStore.get(player.serverLevel(), player.getUUID());
        // The worn Arcanum uniform's set bonus counts like the level's bonus, under the same cap.
        int wornBonus = com.magicboom.item.SchoolUniform.maxManaBonus(player);
        return data.maxMana(config.baseMaxMana(), config.levelRow(data.wizardLevel()).maxManaBonus() + wornBonus, config.maxManaCap());
    }

    private static void tickAll(MinecraftServer server) {
        ManaRegen regen = ServerConfigLoader.get().manaRegen();
        long tick = server.getTickCount();
        ManaRegen surged = new ManaRegen(regen.regenPerSecond() * 2.0, regen.overchargeDrainPerSecond());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ManaTracker tracker = tracker(player);
            // Sleeping through the night restores mana to full (docs/design.md section 1).
            if (player.isSleepingLongEnough() && tracker.pool().current() < tracker.pool().max()) {
                tracker.set(tracker.pool().withCurrent(tracker.pool().max()));
            }
            tracker.tick(player.hasEffect(com.magicboom.spell.effect.ArcaneEffects.MANA_SURGE) ? surged : regen);
            if (tracker.needsSync(tick)) {
                sync(player, tracker, tick);
            }
            // The world writes its data before it says it is saving, so the file is kept at most a second behind.
            if (tick % ManaRegen.TICKS_PER_SECOND == 0) {
                save(player, tracker);
            }
        }
    }

    private static void sync(ServerPlayer player, ManaTracker tracker, long tick) {
        // The client's mana bar only ever shows what the server sends here.
        MagicBoomNetwork.sendToPlayer(player, new ManaSyncPayload(tracker.pool().current(), tracker.pool().max()));
        tracker.markSynced(tick);
    }

    private static void save(ServerPlayer player, ManaTracker tracker) {
        if (tracker.needsSave()) {
            PlayerDataStore.setCurrentMana(player.serverLevel(), player.getUUID(), tracker.pool().current());
            tracker.markSaved();
        }
    }

    private static void saveAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ManaTracker tracker = TRACKERS.get(player.getUUID());
            if (tracker != null) {
                save(player, tracker);
            }
        }
    }

    /**
     * Writes one player's live mana now, for callers that need the saved data to be current.
     */
    public static void saveNow(ServerPlayer player) {
        ManaTracker tracker = TRACKERS.get(player.getUUID());
        if (tracker != null) {
            save(player, tracker);
        }
    }
}
