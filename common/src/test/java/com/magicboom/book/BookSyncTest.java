package com.magicboom.book;

import com.magicboom.MagicBoom;
import com.magicboom.network.BookDataSyncPayload;
import com.magicboom.network.LearnedSpellsSyncPayload;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.SpellTestData;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class BookSyncTest {
    @AfterEach
    void clear() {
        SpellRegistry.INSTANCE.replaceAll(List.of());
        SpellBookRegistry.INSTANCE.replaceAll(List.of());
    }

    private static <T> T roundTrip(StreamCodec<ByteBuf, T> codec, T value) {
        ByteBuf buffer = Unpooled.buffer();
        codec.encode(buffer, value);
        T decoded = codec.decode(buffer);
        assertEquals(0, buffer.readableBytes(), "every written byte is read back");
        return decoded;
    }

    @Test
    void bookDataSurvivesTheWire() {
        BookDataSyncPayload payload = new BookDataSyncPayload(List.of(new BookDataSyncPayload.Book(
                MagicBoom.id("coal_spell_book"), 1, 0.6, 1.0, List.of(
                        new BookDataSyncPayload.Entry(MagicBoom.id("bolt"), CastLevel.MAX, "Pessulus", 2, 20),
                        new BookDataSyncPayload.Entry(MagicBoom.id("light"), CastLevel.LOWEST, "Lux", 1, 40)))));
        assertEquals(payload, roundTrip(BookDataSyncPayload.STREAM_CODEC, payload));
    }

    @Test
    void learnedSpellsSurviveTheWire() {
        LearnedSpellsSyncPayload payload = new LearnedSpellsSyncPayload(List.of(MagicBoom.id("light"), MagicBoom.id("bolt")));
        assertEquals(payload, roundTrip(LearnedSpellsSyncPayload.STREAM_CODEC, payload));
    }

    @Test
    void snapshotSendsOnlyVisibleEntriesWithTheirNumbers() throws IOException {
        SpellRegistry.INSTANCE.replaceAll(List.of(SpellTestData.spell("bolt", "Pessulus"), SpellTestData.spell("light", "Lux")));
        SpellBookRegistry.INSTANCE.replaceAll(List.of(SpellBookTest.bundled("coal")));

        BookDataSyncPayload.Book coal = BookSync.snapshot().books().get(0);

        assertEquals(MagicBoom.id("coal_spell_book"), coal.id());
        assertEquals(1.0, coal.maxPower());
        // force_push is written in the book but not loaded, so the client never sees it.
        assertEquals(List.of(
                new BookDataSyncPayload.Entry(MagicBoom.id("bolt"), CastLevel.MAX, "Pessulus", 1, 20),
                new BookDataSyncPayload.Entry(MagicBoom.id("light"), CastLevel.LOWEST, "Lux", 1, 20)), coal.entries());
    }

    @Test
    void reloadingSpellsChangesTheRegistryVersion() {
        int before = SpellRegistry.INSTANCE.version();
        SpellRegistry.INSTANCE.replaceAll(List.of());
        assertNotEquals(before, SpellRegistry.INSTANCE.version());
    }
}
