package com.magicboom.progression;

import com.magicboom.MagicBoom;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.item.ModItems;
import com.magicboom.quest.MasterService;
import com.magicboom.quest.QuestStage;
import com.magicboom.spell.SpellSchool;
import com.magicboom.world.RegnumHub;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * The mod's advancements ({@code docs/world.md} section 9). Each is an "impossible" advancement that
 * this class awards once a second from the player's saved state, so none needs its own trigger.
 */
public final class ModAdvancements {
    private ModAdvancements() {
    }

    public static void init() {
        TickEvent.SERVER_POST.register(server -> {
            if (server.getTickCount() % 20 == 0) {
                server.getPlayerList().getPlayers().forEach(ModAdvancements::check);
            }
        });
    }

    /** The advancements a player's state has earned, by name. */
    public static List<String> earned(ServerPlayer player) {
        PlayerData data = PlayerDataStore.get(player.serverLevel(), player.getUUID());
        List<String> names = new ArrayList<>();
        if (ModItems.SPELL_BOOKS.stream().anyMatch(book -> hasItem(player, book)) || hasItem(player, ModItems.FORBIDDEN_SPELL_BOOK)) {
            names.add("root");
        }
        if (player.level().dimension().equals(RegnumHub.REGNUM)) {
            names.add("beyond_the_veil");
        }
        if (data.joinedKeeper()) {
            names.add("apprentice");
        }
        int learned = data.learnedSpells().size();
        addIf(names, learned >= 1, "first_words");
        addIf(names, learned >= 10, "learned");
        addIf(names, learned >= 25, "adept");
        addIf(names, learned >= 50, "archivist");
        int discovered = 0;
        int mastered = 0;
        for (SpellSchool school : SpellSchool.values()) {
            if (com.magicboom.world.SchoolSite.of(school).isEmpty()) {
                continue;
            }
            if (data.hasDiscovered(school)) {
                discovered++;
            }
            if (MasterService.progress(player, school).stage() == QuestStage.MASTERED) {
                mastered++;
                names.add("master_" + school.getSerializedName());
            }
        }
        addIf(names, discovered >= 1, "scholar");
        addIf(names, discovered >= 6, "cartographer");
        addIf(names, mastered >= 6, "grandmaster");
        addIf(names, !data.bossKills().isEmpty(), "giant_slayer");
        addIf(names, data.wizardLevel() >= 20, "archmage");
        addIf(names, data.forbiddenPoints() >= 1, "forbidden_fruit");
        addIf(names, data.forbiddenPoints() >= 8, "marked");
        return names;
    }

    private static boolean hasItem(ServerPlayer player, RegistrySupplier<net.minecraft.world.item.Item> item) {
        return player.getInventory().countItem(item.get()) > 0;
    }

    private static void addIf(List<String> names, boolean condition, String name) {
        if (condition) {
            names.add(name);
        }
    }

    private static void check(ServerPlayer player) {
        for (String name : earned(player)) {
            AdvancementHolder holder = player.server.getAdvancements().get(MagicBoom.id(name));
            if (holder != null && !player.getAdvancements().getOrStartProgress(holder).isDone()) {
                player.getAdvancements().award(holder, "done");
            }
        }
    }
}
