package com.magicboom.client;

import com.magicboom.network.BookDataSyncPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The client's copy of the books and learned spells, as last sent by the server. Only the book
 * screen reads it.
 */
public final class ClientBookData {
    private static Map<ResourceLocation, BookDataSyncPayload.Book> books = Map.of();
    private static Set<ResourceLocation> learned = Set.of();

    private ClientBookData() {
    }

    public static void updateBooks(BookDataSyncPayload payload) {
        books = payload.books().stream().collect(Collectors.toUnmodifiableMap(BookDataSyncPayload.Book::id, Function.identity()));
    }

    public static void updateLearned(List<ResourceLocation> spells) {
        learned = Set.copyOf(spells);
    }

    public static Optional<BookDataSyncPayload.Book> book(ResourceLocation id) {
        return Optional.ofNullable(books.get(id));
    }

    public static boolean hasLearned(ResourceLocation spell) {
        return learned.contains(spell);
    }

    /**
     * Forgets everything when leaving a world or server.
     */
    public static void reset() {
        books = Map.of();
        learned = Set.of();
    }
}
