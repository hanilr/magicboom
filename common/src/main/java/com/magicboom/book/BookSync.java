package com.magicboom.book;

import com.magicboom.data.PlayerDataStore;
import com.magicboom.network.BookDataSyncPayload;
import com.magicboom.network.LearnedSpellsSyncPayload;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps clients' copy of the books and their learned spells current. Books go out on join and
 * after every datapack reload; the reload is noticed by the registries' version numbers, so no
 * loader-specific reload event is needed. Learned spells go out on join and whenever they change.
 */
public final class BookSync {
    // Registry versions last sent to everyone; -1 means nothing sent yet.
    private static int sentBookVersion = -1;
    private static int sentSpellVersion = -1;

    private BookSync() {
    }

    public static void init() {
        PlayerEvent.PLAYER_JOIN.register(player -> {
            MagicBoomNetwork.sendToPlayer(player, snapshot());
            learnedChanged(player);
        });
        TickEvent.SERVER_POST.register(BookSync::sendAfterReload);
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            sentBookVersion = -1;
            sentSpellVersion = -1;
        });
    }

    /**
     * What every book shows right now: visible entries only, with their spell's numbers.
     */
    public static BookDataSyncPayload snapshot() {
        List<BookDataSyncPayload.Book> books = new ArrayList<>();
        for (SpellBook book : SpellBookRegistry.INSTANCE.all()) {
            List<BookDataSyncPayload.Entry> entries = new ArrayList<>();
            for (BookEntry entry : book.visibleEntries(SpellRegistry.INSTANCE)) {
                Spell spell = SpellRegistry.INSTANCE.get(entry.spell()).orElseThrow();
                String name = spell.displayName().orElse(spell.id().getPath());
                if (name.length() > BookDataSyncPayload.MAX_NAME_LENGTH) {
                    name = name.substring(0, BookDataSyncPayload.MAX_NAME_LENGTH);
                }
                entries.add(new BookDataSyncPayload.Entry(entry.spell(), entry.castLevel(), name, spell.manaCost(),
                        spell.cooldownTicks()));
            }
            books.add(new BookDataSyncPayload.Book(book.id(), book.tier(), book.minPower(), book.maxPower(), entries));
        }
        return new BookDataSyncPayload(books);
    }

    /**
     * Sends the player's learned spells; call after anything changes them.
     */
    public static void learnedChanged(ServerPlayer player) {
        List<ResourceLocation> learned =
                List.copyOf(PlayerDataStore.get(player.serverLevel(), player.getUUID()).learnedSpells());
        MagicBoomNetwork.sendToPlayer(player, new LearnedSpellsSyncPayload(learned));
    }

    private static void sendAfterReload(MinecraftServer server) {
        int books = SpellBookRegistry.INSTANCE.version();
        int spells = SpellRegistry.INSTANCE.version();
        if (books == sentBookVersion && spells == sentSpellVersion) {
            return;
        }
        sentBookVersion = books;
        sentSpellVersion = spells;
        BookDataSyncPayload payload = snapshot();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            MagicBoomNetwork.sendToPlayer(player, payload);
        }
    }
}
