package com.magicboom.book;

import com.magicboom.data.PlayerDataStore;
import com.magicboom.network.BookDataSyncPayload;
import com.magicboom.network.LearnedSpellsSyncPayload;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.network.WandDataSyncPayload;
import com.magicboom.wand.WandPart;
import com.magicboom.wand.WandParts;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps clients' copy of the books, the wand parts, and their learned spells current. Books and
 * wand parts go out on join and
 * after every datapack reload; the reload is noticed by the registries' version numbers, so no
 * loader-specific reload event is needed. Learned spells go out on join and whenever they change.
 */
public final class BookSync {
    // Registry versions last sent to everyone; -1 means nothing sent yet.
    private static int sentBookVersion = -1;
    private static int sentSpellVersion = -1;
    private static int sentWandVersion = -1;

    private BookSync() {
    }

    public static void init() {
        PlayerEvent.PLAYER_JOIN.register(player -> {
            MagicBoomNetwork.sendToPlayer(player, snapshot());
            MagicBoomNetwork.sendToPlayer(player, wandSnapshot());
            learnedChanged(player);
        });
        TickEvent.SERVER_POST.register(BookSync::sendAfterReload);
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            sentBookVersion = -1;
            sentSpellVersion = -1;
            sentWandVersion = -1;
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
                        spell.cooldownTicks(), Tuning.knobs(spell)));
            }
            books.add(new BookDataSyncPayload.Book(book.id(), book.tier(), book.minPower(), book.maxPower(), entries));
        }
        return new BookDataSyncPayload(books);
    }

    /**
     * The spell every loaded wand part grants, with its incantation for display.
     */
    public static WandDataSyncPayload wandSnapshot() {
        Map<String, WandDataSyncPayload.Part> parts = new LinkedHashMap<>();
        for (WandPart part : WandParts.INSTANCE.all()) {
            Optional<Spell> spell = SpellRegistry.INSTANCE.get(part.spell());
            String name = spell.flatMap(Spell::displayName).orElse("");
            ResourceLocation base = spell.map(Spell::baseId).orElse(part.spell());
            if (name.length() > WandDataSyncPayload.MAX_NAME_LENGTH) {
                name = name.substring(0, WandDataSyncPayload.MAX_NAME_LENGTH);
            }
            parts.put(part.key(), new WandDataSyncPayload.Part(part.spell(), base, name));
        }
        return new WandDataSyncPayload(parts);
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
        int wands = WandParts.INSTANCE.version();
        if (books == sentBookVersion && spells == sentSpellVersion && wands == sentWandVersion) {
            return;
        }
        sentBookVersion = books;
        sentSpellVersion = spells;
        sentWandVersion = wands;
        BookDataSyncPayload payload = snapshot();
        WandDataSyncPayload wandPayload = wandSnapshot();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            MagicBoomNetwork.sendToPlayer(player, payload);
            MagicBoomNetwork.sendToPlayer(player, wandPayload);
        }
    }
}
