package com.magicboom.network;

import com.magicboom.MagicBoom;
import com.magicboom.book.CastLevel;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Server to client: what every spell book shows, for the selection screen. The client has no
 * datapack data of its own, so the server sends the visible entries with the numbers the screen
 * displays.
 */
public record BookDataSyncPayload(List<Book> books) implements CustomPacketPayload {
    public static final Type<BookDataSyncPayload> TYPE = new Type<>(MagicBoom.id("book_data_sync"));

    /**
     * Longest incantation or spell name sent; longer data is cut, never rejected.
     */
    public static final int MAX_NAME_LENGTH = 64;

    /**
     * One visible book entry and the spell numbers shown next to it.
     */
    public record Entry(ResourceLocation spell, CastLevel castLevel, String displayName, int manaCost, int cooldownTicks, int knobs) {
        public Entry(ResourceLocation spell, CastLevel castLevel, String displayName, int manaCost, int cooldownTicks) {
            this(spell, castLevel, displayName, manaCost, cooldownTicks, 0);
        }

        private static final StreamCodec<ByteBuf, CastLevel> LEVEL_CODEC =
                ByteBufCodecs.BOOL.map(max -> max ? CastLevel.MAX : CastLevel.LOWEST, level -> level == CastLevel.MAX);

        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Entry::spell,
                LEVEL_CODEC, Entry::castLevel,
                ByteBufCodecs.stringUtf8(MAX_NAME_LENGTH), Entry::displayName,
                ByteBufCodecs.VAR_INT, Entry::manaCost,
                ByteBufCodecs.VAR_INT, Entry::cooldownTicks,
                ByteBufCodecs.VAR_INT, Entry::knobs,
                Entry::new);
    }

    /**
     * One book: its id (the same as its item id), tier, power range, and visible entries.
     */
    public record Book(ResourceLocation id, int tier, double minPower, double maxPower, List<Entry> entries) {
        public static final StreamCodec<ByteBuf, Book> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Book::id,
                ByteBufCodecs.VAR_INT, Book::tier,
                ByteBufCodecs.DOUBLE, Book::minPower,
                ByteBufCodecs.DOUBLE, Book::maxPower,
                Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), Book::entries,
                Book::new);

        /**
         * The power multiplier an entry is cast at, as shown on screen.
         */
        public double power(CastLevel level) {
            return level == CastLevel.MAX ? maxPower : minPower;
        }
    }

    public static final StreamCodec<ByteBuf, BookDataSyncPayload> STREAM_CODEC =
            Book.STREAM_CODEC.apply(ByteBufCodecs.list()).map(BookDataSyncPayload::new, BookDataSyncPayload::books);

    @Override
    public Type<BookDataSyncPayload> type() {
        return TYPE;
    }
}
